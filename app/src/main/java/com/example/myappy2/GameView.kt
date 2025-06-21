package com.example.myappy2

import android.content.Context
import android.graphics.*
import android.os.Handler
import android.util.AttributeSet
import android.util.Log
import android.view.MotionEvent
import android.view.View
import kotlin.math.*
import kotlin.math.PI
import kotlin.math.cos
import android.media.MediaPlayer
import androidx.core.content.res.ResourcesCompat

import com.example.myappy2.Cell
import com.example.myappy2.model.Enemy
import com.example.myappy2.model.Sticker

class GameView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr), View.OnTouchListener {

    interface GameOverListener {
        fun onGameOver(score: Int, isVictory: Boolean = false)
    }

    interface ControlsListener {
        fun onControlsEnableChanged(enabled: Boolean)
    }

    // private lateinit var platformBitmap: Bitmap
    private lateinit var playerBitmap: Bitmap
    private lateinit var playerWalkBitmap1: Bitmap // Первый спрайт анимации шага
    private lateinit var playerWalkBitmap2: Bitmap // Второй спрайт анимации шага
    private lateinit var platformBitmap: Bitmap
    private lateinit var platformBitmapRed: Bitmap
    private lateinit var platformBitmapGreen: Bitmap
    private lateinit var platformBitmaps: Array<Bitmap>
    private var cellSize = 64f // Размер одной клетки
    private var cols = 6      // Ширина уровня = 6
    private val rows = 150  // Длина уровня = 150
    private val paint = Paint()
    private lateinit var player: Player
    private lateinit var board: Array<Array<Cell>>
    private var offsetY = 0f
    private var scrollSpeed = 1f
    private var targetScrollSpeed = 1f // Целевая скорость скроллинга
    private val scrollDeceleration = 0.05f // Скорость замедления
    private val finalAreaSize = 5 // Количество строк в финальной области
    private val controlRadius = 80f // Размер всех кнопок одинаковый
    private var lastTappedDirection: Player.Direction? = null
    private var tapTime = 0L
    private var lastTapTime = 0L
    private var isFirstTap = true
    private val tapTimeout = 200L // Минимальное время между нажатиями в миллисекундах
    private var isProcessingTap = false // Флаг для предотвращения множественных нажатий
    
    // Новые переменные
    private var score = 0
    private var isGameOver = false
    private var gameOverAlpha = 0f
    private val gameOverPaint = Paint().apply {
        color = Color.WHITE
        textSize = 100f
        textAlign = Paint.Align.CENTER
        isAntiAlias = true
    }
    private val scorePaint = Paint().apply {
        color = Color.WHITE
        textSize = 50f
        textAlign = Paint.Align.LEFT
        isAntiAlias = true
    }

    // Добавим переменные для позиции игрока на сетке
    private val visibleRows = 4
    private var playerRow = visibleRows - 1
    private var playerCol = 3

    private var width = 0
    private var height = 0
    private var gameOverListener: GameOverListener? = null
    private var controlsListener: ControlsListener? = null
    private var leftOffset = 0f
    private var isGameActive = false
    private val handler = Handler()
    private var lives = 5 // Количество жизней
    private var deathRow = 0 // Строка, на которой произошла смерть
    private var deathCol = 0 // Колонка, на которой произошла смерть

    private var currentLevel = 1 // Текущий уровень
    private var isLevelComplete = false // Флаг завершения уровня
    private var levelCompleteTime = 0L // Время завершения уровня
    private val levelTransitionDelay = 2000L // Задержка перед следующим уровнем

    private var canJumpOverGaps = false // Флаг для режима прыжков через пустоты
    private var useSwipeControls = false // Флаг для сенсорного управления
    private var hasJumpSticker = false // Флаг для одноразового стикера прыжка
    private var jumpStickerMessageStartTime = 0L // Время активации стикера для мигания
    private val jumpStickerMessageBlinkInterval = 500L // Интервал мигания в мс
    private lateinit var swipeDetector: SwipeDetector
    
    // Переменные для дабл-тапа
    private var lastTapTimeForJump = 0L
    private val doubleTapTimeout = 300L // Максимальное время между тапами для дабл-тапа

    // Добавляем переменные для паузы
    private var isPaused = false
    private val pausePaint = Paint().apply {
        color = Color.WHITE
        textSize = 100f
        textAlign = Paint.Align.CENTER
        isFakeBoldText = true
    }

    // Менеджер врагов
    private val enemyManager = EnemyManager()
    private var lastUpdateTime = System.currentTimeMillis()
    private lateinit var enemyBitmap1: Bitmap
    private lateinit var enemyBitmap2: Bitmap
    private lateinit var enemyBitmap3: Bitmap

    // Добавляем переменные для интро уровня
    private var showLevelIntro = false
    private var levelIntroTime = 0L
    private val levelIntroDuration = 2000L // 2 секунды

    private val showDebugHitboxes = false // Включить отображение хитбоксов

    // 1. Переменные для анимации шторки
    private var curtainProgress = 0f // 0..1
    private var isCurtainActive = false
    private val curtainDuration = 1000L // 1 секунда
    private var curtainStartTime = 0L
    private val curtainPaint = Paint().apply {
        color = Color.BLACK
        style = Paint.Style.FILL
    }

    // 1. Переменные для анимации шторки смерти
    private var isDeathCurtainActive = false
    private var deathCurtainProgress = 0f
    private var deathCurtainStartTime = 0L
    private val deathCurtainDuration = 1000L // 1 секунда
    private var isBlackScreenActive = false // Флаг для черного экрана
    private var blackScreenStartTime = 0L // Время начала черного экрана
    private val blackScreenDuration = 500L // 500мс черного экрана

    private var minReachedRow = rows // Для контроля начисления очков за строки

    private var isDeathAnimationActive = false // Флаг анимации смерти (вращение)
    private var deathAnimationStartTime = 0L
    private val deathAnimationDuration = 1500L // 1.5 секунды
    private var isPlayerVisible = true // 🎮 НОВАЯ ПЕРЕМЕННАЯ: контроль видимости игрока

    // --- Переменные для стартовой анимации ---
    private var isStartCurtainActive = false
    private var startCurtainProgress = 0f
    private val startCurtainDuration = 1000L // 1 секунда
    private var startCurtainStartTime = 0L
    private var isStartIntroActive = false
    private var startIntroTime = 0L
    private val startIntroDuration = 2000L // 2 секунды
    private var startSoundPlayed = false
    private var mediaPlayer: MediaPlayer? = null

    private var jumpPlayer: MediaPlayer? = null
    private var deadPlayer: MediaPlayer? = null

    private var isDeadSoundPlayed = false

    private var enemySpawnPlayer: MediaPlayer? = null

    private var justRespawned = false // Флаг для контроля применения замедления после респауна
    private var respawnProtectionFrames = 0 // Защита от мгновенной смерти после респауна
    private val respawnProtectionDuration = 30 // 30 кадров защиты (0.5 секунды при 60 FPS)

    private var customTypeface: Typeface? = null

    // --- Переменные для иконок стикеров ---
    private lateinit var stickerScoreIcon: Bitmap
    private lateinit var stickerLifeIcon: Bitmap  
    private lateinit var stickerSpeedUpIcon: Bitmap
    private lateinit var stickerSpeedDownIcon: Bitmap
    private lateinit var stickerPenaltyIcon: Bitmap
    private lateinit var stickerDeathIcon: Bitmap
    private lateinit var stickerJumpIcon: Bitmap

    // --- Переменные для экрана GAME OVER ---
    private var isGameOverScreenActive = false
    private var gameOverStartTime = 0L
    private var gameOverPlayer: MediaPlayer? = null
    private var gameOverSoundPlayed = false

    // --- Переменные для системы стикеров ---
    private val stickerPaint = Paint().apply {
        textAlign = Paint.Align.CENTER
        isAntiAlias = true
        isFakeBoldText = true
    }
    private var activeStickerEffects = mutableListOf<ActiveStickerEffect>()
    
    // Класс для активных эффектов стикеров
    private data class ActiveStickerEffect(
        val speedMultiplier: Float,
        val endTime: Long
    )

    init {
        // Загружаем настройки
        val prefs = context.getSharedPreferences(SettingsActivity.PREFS_NAME, Context.MODE_PRIVATE)
        canJumpOverGaps = prefs.getBoolean(SettingsActivity.KEY_JUMP_OVER_GAPS, false)
        useSwipeControls = prefs.getBoolean(SettingsActivity.KEY_SWIPE_CONTROLS, false)

        // Сначала создаём игрока
        player = Player(0f, 0f).apply {
            // Устанавливаем начальные значения для поворота
            currentRotation = 0f
            targetRotation = 0f
            direction = Player.Direction.UP
        }

        // Затем загружаем ресурсы после создания игрока
        try {
            platformBitmap = BitmapFactory.decodeResource(resources, R.drawable.platform)
            platformBitmapRed = BitmapFactory.decodeResource(resources, R.drawable.platform_red)
            platformBitmapGreen = BitmapFactory.decodeResource(resources, R.drawable.platform_green)
            cellSize = platformBitmap.width.toFloat()
            platformBitmaps = arrayOf(platformBitmap, platformBitmapRed, platformBitmapGreen)
        } catch (e: Exception) {
            cellSize = 64f
        }

        try {
            playerBitmap = BitmapFactory.decodeResource(resources, R.drawable.player_arrow)
            playerWalkBitmap1 = BitmapFactory.decodeResource(resources, R.drawable.player_arrow_walk1)
            playerWalkBitmap2 = BitmapFactory.decodeResource(resources, R.drawable.player_arrow_walk2)
            Log.d("GameView", "Спрайты загружены: основной=${playerBitmap != null}, шаг1=${playerWalkBitmap1 != null}, шаг2=${playerWalkBitmap2 != null}")
        } catch (e: Exception) {
            Log.e("GameView", "Ошибка загрузки спрайтов: ${e.message}")
            // Если нет спрайтов — создаем простые квадраты разных цветов
            playerBitmap = Bitmap.createBitmap(50, 50, Bitmap.Config.ARGB_8888).apply {
                Canvas(this).drawRect(0f, 0f, 50f, 50f, Paint().apply { color = Color.YELLOW })
            }
            playerWalkBitmap1 = Bitmap.createBitmap(50, 50, Bitmap.Config.ARGB_8888).apply {
                Canvas(this).drawRect(0f, 0f, 50f, 50f, Paint().apply { color = Color.YELLOW })
                Canvas(this).drawCircle(15f, 25f, 10f, Paint().apply { color = Color.RED })
            }
            playerWalkBitmap2 = Bitmap.createBitmap(50, 50, Bitmap.Config.ARGB_8888).apply {
                Canvas(this).drawRect(0f, 0f, 50f, 50f, Paint().apply { color = Color.YELLOW })
                Canvas(this).drawCircle(35f, 25f, 10f, Paint().apply { color = Color.RED })
            }
        }

        // Загружаем спрайты врагов
        try {
            enemyBitmap1 = BitmapFactory.decodeResource(resources, R.drawable.enemy1)
            enemyBitmap2 = BitmapFactory.decodeResource(resources, R.drawable.enemy2)
            enemyBitmap3 = BitmapFactory.decodeResource(resources, R.drawable.enemy3)
            Log.d("GameView", "Спрайты врагов загружены: enemy1=${enemyBitmap1 != null}, enemy2=${enemyBitmap2 != null}, enemy3=${enemyBitmap3 != null}")
        } catch (e: Exception) {
            Log.e("GameView", "Ошибка загрузки спрайтов врагов: ${e.message}")
            // Fallback - создаем простые цветные круги
            enemyBitmap1 = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888).apply {
                Canvas(this).drawCircle(32f, 32f, 30f, Paint().apply { color = Color.RED })
            }
            enemyBitmap2 = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888).apply {
                Canvas(this).drawCircle(32f, 32f, 30f, Paint().apply { color = Color.MAGENTA })
            }
            enemyBitmap3 = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888).apply {
                Canvas(this).drawCircle(32f, 32f, 30f, Paint().apply { color = Color.GREEN })
            }
        }

        paint.isAntiAlias = true
        paint.style = Paint.Style.FILL
        setOnTouchListener(this)

        enemyManager.onEnemySpawn = { onEnemySpawn() }

        customTypeface = ResourcesCompat.getFont(context, R.font.myfont)
        
        // Загружаем иконки стикеров
        loadStickerIcons()
        
        // Инициализируем детектор свайпов
        swipeDetector = SwipeDetector { direction, length ->
            handleSwipe(direction, length)
        }
    }
    
    /**
     * Загружает иконки стикеров из ресурсов или создает заглушки
     */
    private fun loadStickerIcons() {
        try {
            // Пытаемся загрузить PNG иконки из drawable
            stickerScoreIcon = tryLoadIcon(R.drawable.sticker_bonus) ?: createPlaceholderIcon(Color.GREEN)
            stickerLifeIcon = tryLoadIcon(R.drawable.sticker_life) ?: createPlaceholderIcon(Color.RED)
            stickerSpeedUpIcon = tryLoadIcon(R.drawable.sticker_speed_up) ?: createPlaceholderIcon(Color.BLUE)
            stickerSpeedDownIcon = tryLoadIcon(R.drawable.sticker_speed_down) ?: createPlaceholderIcon(Color.CYAN)
            stickerPenaltyIcon = tryLoadIcon(R.drawable.sticker_penalty) ?: createPlaceholderIcon(Color.MAGENTA)
            stickerDeathIcon = tryLoadIcon(R.drawable.sticker_death) ?: createPlaceholderIcon(Color.BLACK)
            stickerJumpIcon = tryLoadIcon(R.drawable.sticker_jump) ?: createPlaceholderIcon(Color.YELLOW)
        } catch (e: Exception) {
            // Fallback на заглушки при любой ошибке
            val defaultIcon = createPlaceholderIcon(Color.GRAY)
            stickerScoreIcon = defaultIcon
            stickerLifeIcon = defaultIcon
            stickerSpeedUpIcon = defaultIcon
            stickerSpeedDownIcon = defaultIcon
            stickerPenaltyIcon = defaultIcon
            stickerDeathIcon = defaultIcon
            stickerJumpIcon = defaultIcon
        }
    }
    
    /**
     * Пытается загрузить иконку из ресурсов, возвращает null при ошибке
     */
    private fun tryLoadIcon(resourceId: Int): Bitmap? {
        return try {
            BitmapFactory.decodeResource(resources, resourceId)
        } catch (e: Exception) {
            null // Файл не найден
        }
    }
    
    /**
     * Создает иконку-заглушку указанного цвета
     */
    private fun createPlaceholderIcon(color: Int): Bitmap {
        val size = 48
        return Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888).apply {
            Canvas(this).apply {
                drawColor(Color.TRANSPARENT)
                val paint = Paint().apply {
                    this.color = color
                    style = Paint.Style.FILL
                    strokeWidth = 3f
                }
                // Рисуем простую иконку - квадрат с рамкой
                drawRect(4f, 4f, size - 4f, size - 4f, paint)
                paint.apply {
                    this.color = Color.WHITE
                    style = Paint.Style.STROKE
                    strokeWidth = 2f
                }
                drawRect(4f, 4f, size - 4f, size - 4f, paint)
            }
        }
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        width = w
        height = h
        cellSize = width / cols.toFloat()
        leftOffset = (width - cols * cellSize) / 2
        initializeBoard(cellSize)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        canvas.drawColor(Color.BLACK)
        if (!::board.isInitialized) return

        // Вычисляем отступ слева для центрирования уровня
        val totalWidth = cols * cellSize
        leftOffset = (width - totalWidth) / 2

        // Отрисовка платформ
        for (i in 0 until cols) {
            for (j in 0 until rows) {
                val y = j * cellSize + offsetY
                if (y + cellSize >= 0 && y <= height) {
                    if (board[j][i].isPlatform) {
                        val isPlayerHere = (i == playerCol && j == playerRow)
                        val bmp = if (isPlayerHere) platformBitmap else platformBitmaps[board[j][i].platformType.coerceIn(0, 2)]
                        canvas.drawBitmap(bmp, leftOffset + i * cellSize, y, null)
                        
                        // Отрисовка "STAGE END" в каждой клетке финальной области
                        if (j in 0..4) {
                            val stageEndPaint = Paint().apply {
                                color = Color.BLACK
                                textSize = cellSize * 0.25f // Уменьшаем размер текста
                                textAlign = Paint.Align.CENTER
                                isFakeBoldText = true
                            }
                            
                            // Рисуем "STAGE" и "END" с небольшим отступом друг от друга
                            val centerX = leftOffset + i * cellSize + cellSize / 2
                            val stageY = y + cellSize * 0.4f // Позиция для "STAGE"
                            val endY = y + cellSize * 0.7f   // Позиция для "END"
                            
                            canvas.drawText("STAGE", centerX, stageY, stageEndPaint)
                            canvas.drawText("END", centerX, endY, stageEndPaint)
                        }

                        // Отрисовка стикера на платформе
                        board[j][i].sticker?.let { sticker ->
                            if (!sticker.isCollected) {
                                drawSticker(canvas, sticker, leftOffset + i * cellSize, y)
                            }
                        }
                    }
                }
            }
        }

        // Если интро — рисуем только уровень и надпись, не рисуем игрока и врагов
        if (showLevelIntro) {
            val introPaint = Paint().apply {
                color = Color.YELLOW
                textSize = 90f
                textAlign = Paint.Align.CENTER
                isFakeBoldText = true
                isAntiAlias = true
            }
            canvas.drawText("Уровень $currentLevel", width / 2f, height / 2f, introPaint)
            return
        }

        // Отрисовка игрока
        drawPlayer(canvas)

        // Отрисовка врагов
        drawEnemies(canvas)

        // Отрисовка текущего уровня и статистики только если игра активна
        if (isGameActive) {
            // Рисуем чёрный фон для строки состояния
            val statusBarHeight = 80f
            val statusBarPaint = Paint().apply {
                color = Color.BLACK
                style = Paint.Style.FILL
            }
            canvas.drawRect(0f, 0f, width.toFloat(), statusBarHeight, statusBarPaint)

            // Жёлтый жирный текст
            val statusPaint = Paint().apply {
                color = Color.YELLOW
                textSize = 40f
                textAlign = Paint.Align.CENTER
                isFakeBoldText = true
                isAntiAlias = true
                typeface = customTypeface
            }
            val statusText = "Уровень: $currentLevel   Жизни: $lives   Очки: $score"
            canvas.drawText(statusText, width / 2f, 60f, statusPaint)

            // --- ОТЛАДОЧНЫЙ ВЫВОД СКОРОСТИ ---
            val debugPaint = Paint().apply {
                color = Color.CYAN
                textSize = 36f
                textAlign = Paint.Align.LEFT
                isAntiAlias = true
            }
            canvas.drawText("speed: %.3f".format(scrollSpeed), 16f, height - 24f, debugPaint)

            // Отрисовка индикатора режима прыжков через пустоты
            if (canJumpOverGaps) {
                val superJumpPaint = Paint().apply {
                    color = Color.YELLOW
                    textSize = 48f
                    textAlign = Paint.Align.CENTER
                    isFakeBoldText = true
                    isAntiAlias = true
                }
                // Моргающий эффект: надпись появляется и исчезает раз в 500 мс
                val blink = ((System.currentTimeMillis() / 500) % 2 == 0L)
                if (blink) {
                    canvas.drawText("YOU HAVE SUPER-JUMP!", width / 2f, 150f, superJumpPaint)
                }
            }
            
            // Отрисовка индикатора стикера прыжка
            if (hasJumpSticker) {
                val jumpStickerPaint = Paint().apply {
                    color = Color.GREEN
                    textSize = 48f
                    textAlign = Paint.Align.CENTER
                    isFakeBoldText = true
                    isAntiAlias = true
                }
                // Моргающий эффект для стикера: надпись появляется и исчезает раз в 500 мс
                val currentTime = System.currentTimeMillis()
                val blink = ((currentTime / jumpStickerMessageBlinkInterval) % 2 == 0L)
                if (blink) {
                    val yPosition = if (canJumpOverGaps) 210f else 150f // Смещаем вниз если есть SUPER-JUMP
                    canvas.drawText("YOU HAVE SUPERJUMP", width / 2f, yPosition, jumpStickerPaint)
                }
            }
        }

        // Отрисовка сообщения о завершении уровня
        if (isLevelComplete) {
            canvas.drawText(
                "Уровень ${currentLevel - 1} пройден!",
                width / 2f,
                height / 2f,
                pausePaint
            )
            // Эффект шторки
            if (isCurtainActive || curtainProgress > 0f) {
                val curtainHeight = (height / 2f) * curtainProgress
                // Верхняя шторка
                canvas.drawRect(0f, 0f, width.toFloat(), curtainHeight, curtainPaint)
                // Нижняя шторка
                canvas.drawRect(0f, height - curtainHeight, width.toFloat(), height.toFloat(), curtainPaint)
            }
        }

        // Отрисовка сообщения о паузе
        if (isPaused) {
            // Полупрозрачный черный фон
            paint.color = Color.argb(128, 0, 0, 0)
            canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint)
            
            // Текст "ПАУЗА"
            canvas.drawText("ПАУЗА", width / 2f, height / 2f - 100f, pausePaint)
            
            // Подсказка
            val hintPaint = Paint().apply {
                color = Color.WHITE
                textSize = 40f
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText("Нажмите 'Назад' для продолжения", width / 2f, height / 2f + 50f, hintPaint)
            canvas.drawText("или 'Меню' для выхода", width / 2f, height / 2f + 100f, hintPaint)
        }

        // Эффект шторки смерти (слева и справа)
        if (isDeathCurtainActive || deathCurtainProgress > 0f) {
            val curtainWidth = (width / 2f) * deathCurtainProgress
            // Левая шторка
            canvas.drawRect(0f, 0f, curtainWidth, height.toFloat(), curtainPaint)
            // Правая шторка
            canvas.drawRect(width - curtainWidth, 0f, width.toFloat(), height.toFloat(), curtainPaint)
        }

        // --- СТАРТОВАЯ ШТОРКА ---
        if (isStartCurtainActive || startCurtainProgress > 0f) {
            val curtainWidth = (width / 2f) * startCurtainProgress
            canvas.drawRect(0f, 0f, curtainWidth, height.toFloat(), curtainPaint)
            canvas.drawRect(width - curtainWidth, 0f, width.toFloat(), height.toFloat(), curtainPaint)
        }
        // --- СТАРТОВОЕ ИНТРО ---
        if (isStartIntroActive) {
            // Рисуем уровень (без игрока и врагов)
            for (i in 0 until cols) {
                for (j in 0 until rows) {
                    val y = j * cellSize + offsetY
                    if (y + cellSize >= 0 && y <= height) {
                        if (board[j][i].isPlatform) {
                            val bmp = platformBitmaps[board[j][i].platformType.coerceIn(0, 2)]
                            canvas.drawBitmap(bmp, leftOffset + i * cellSize, y, null)
                        }
                    }
                }
            }
            // Надписи под нижними платформами
            val bottomY = (rows - 1) * cellSize + offsetY + cellSize + 100f
            val stagePaint = Paint().apply {
                color = Color.YELLOW
                textSize = 56f
                textAlign = Paint.Align.CENTER
                isFakeBoldText = true
                isAntiAlias = true
                typeface = customTypeface
            }
            val luckPaint = Paint().apply {
                color = Color.RED
                textSize = 43f
                textAlign = Paint.Align.CENTER
                isFakeBoldText = true
                isAntiAlias = true
                typeface = customTypeface
            }
            val stageText = "STAGE %03d".format(currentLevel)
            canvas.drawText(stageText, width / 2f, bottomY, stagePaint)
            canvas.drawText("GOOD LUCK!", width / 2f, bottomY + 70f, luckPaint)
        }
        
        // --- 🔧 ИСПРАВЛЕНО: ПОСТОЯННЫЕ СКРОЛЛЯЩИЕСЯ НАДПИСИ ---
        if (isGameActive) {
            val bottomY = (rows - 1) * cellSize + offsetY + cellSize + 100f
            val stagePaint = Paint().apply {
                color = Color.YELLOW
                textSize = 56f
                textAlign = Paint.Align.CENTER
                isFakeBoldText = true
                isAntiAlias = true
                typeface = customTypeface
            }
            val luckPaint = Paint().apply {
                color = Color.RED
                textSize = 43f
                textAlign = Paint.Align.CENTER
                isFakeBoldText = true
                isAntiAlias = true
                typeface = customTypeface
            }
            val stageText = "STAGE %03d".format(currentLevel)
            canvas.drawText(stageText, width / 2f, bottomY, stagePaint)
            canvas.drawText("GOOD LUCK!", width / 2f, bottomY + 70f, luckPaint)
        }
        
        // --- ЧЕРНЫЙ ЭКРАН ПОСЛЕ СМЕРТИ ---
        if (isBlackScreenActive) {
            val blackPaint = Paint().apply {
                color = Color.BLACK
                style = Paint.Style.FILL
            }
            canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), blackPaint)
        }
        
        // --- 🎮 ЭКРАН GAME OVER ---
        if (isGameOverScreenActive) {
            // Черный фон
            val blackPaint = Paint().apply {
                color = Color.BLACK
                style = Paint.Style.FILL
            }
            canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), blackPaint)
            
            // Текст "GAME OVER" зеленым цветом с кастомным шрифтом
            val gameOverPaint = Paint().apply {
                color = Color.GREEN
                textSize = 48f
                textAlign = Paint.Align.CENTER
                isFakeBoldText = true
                isAntiAlias = true
                typeface = customTypeface
            }
            canvas.drawText("GAME OVER", width / 2f, height / 2f, gameOverPaint)
            
            // Дополнительно показываем итоговый счет под GAME OVER
            val scorePaint = Paint().apply {
                color = Color.WHITE
                textSize = 48f
                textAlign = Paint.Align.CENTER
                isAntiAlias = true
                typeface = customTypeface
            }
            canvas.drawText("Счет: $score", width / 2f, height / 2f + 120f, scorePaint)
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                if (isGameOver) {
                    restart()
                }
            }
        }
        return true
    }

    private fun handleTouch(event: MotionEvent) {
        if (isProcessingTap || isGameOver) return // Игнорируем нажатия, если игра окончена
        
        val currentTime = System.currentTimeMillis()
        if (currentTime - lastTapTime < tapTimeout) return // Игнорируем нажатия, если не прошло достаточно времени
        
        isProcessingTap = true
        lastTapTime = currentTime

        for (i in 0 until event.pointerCount) {
            val x = event.getX(i)
            val y = event.getY(i)

            // Координаты центра джойстика
            val centerX = width - width / 4f
            val centerY = height - 300f

            // Расстояния до каждой кнопки
            val distanceUp = hypot(x - centerX, y - (centerY - controlRadius * 2))
            val distanceDown = hypot(x - centerX, y - (centerY + controlRadius * 2))
            val distanceLeft = hypot(x - (centerX - controlRadius * 2), y - centerY)
            val distanceRight = hypot(x - (centerX + controlRadius * 2), y - centerY)
            val distanceJump = hypot(x - (width / 4f), y - (height - 200f))

            when {
                distanceUp <= controlRadius -> {
                    if (lastTappedDirection == Player.Direction.UP && !isFirstTap) {
                        // Движение вверх по платформе
                        val newRow = playerRow - 1
                        if (newRow >= 0 && board.getOrNull(newRow)?.getOrNull(playerCol)?.isPlatform == true) {
                            playerRow = newRow
                            updatePlayerPosition()
                        }
                    } else {
                        player.turnUp()
                        lastTappedDirection = Player.Direction.UP
                        isFirstTap = false
                    }
                }
                distanceDown <= controlRadius -> {
                    if (lastTappedDirection == Player.Direction.DOWN && !isFirstTap) {
                        // Движение вниз по платформе
                        val newRow = playerRow + 1
                        if (newRow < rows && board.getOrNull(newRow)?.getOrNull(playerCol)?.isPlatform == true) {
                            playerRow = newRow
                            updatePlayerPosition()
                        }
                    } else {
                        player.turnDown()
                        lastTappedDirection = Player.Direction.DOWN
                        isFirstTap = false
                    }
                }
                distanceLeft <= controlRadius -> {
                    if (lastTappedDirection == Player.Direction.LEFT && !isFirstTap) {
                        // Движение влево по платформе
                        val newCol = playerCol - 1
                        if (newCol >= 0 && board.getOrNull(playerRow)?.getOrNull(newCol)?.isPlatform == true) {
                            playerCol = newCol
                            updatePlayerPosition()
                        }
                    } else {
                        player.turnLeft()
                        lastTappedDirection = Player.Direction.LEFT
                        isFirstTap = false
                    }
                }
                distanceRight <= controlRadius -> {
                    if (lastTappedDirection == Player.Direction.RIGHT && !isFirstTap) {
                        // Движение вправо по платформе
                        val newCol = playerCol + 1
                        if (newCol < cols && board.getOrNull(playerRow)?.getOrNull(newCol)?.isPlatform == true) {
                            playerCol = newCol
                            updatePlayerPosition()
                        }
                    } else {
                        player.turnRight()
                        lastTappedDirection = Player.Direction.RIGHT
                        isFirstTap = false
                    }
                }
                distanceJump <= controlRadius * 1.5f -> { // Увеличиваем радиус проверки для кнопки прыжка
                    // Прыжок на 2 клетки по направлению взгляда
                    var jumpRow = playerRow
                    var jumpCol = playerCol
                    when (player.direction) {
                        Player.Direction.UP -> jumpRow -= 2
                        Player.Direction.DOWN -> jumpRow += 2
                        Player.Direction.LEFT -> jumpCol -= 2
                        Player.Direction.RIGHT -> jumpCol += 2
                    }
                    if (jumpRow in 0 until rows && jumpCol in 0 until cols &&
                        (canJumpOverGaps || board.getOrNull(jumpRow)?.getOrNull(jumpCol)?.isPlatform == true)) {
                        playerRow = jumpRow
                        playerCol = jumpCol
                        player.isWalking = false // Отключаем анимацию после прыжка
                        player.walkFrame = 0
                        updatePlayerPosition()
                    }
                }
            }
        }
        
        // Сбрасываем флаг обработки нажатия через небольшую задержку
        postDelayed({ isProcessingTap = false }, tapTimeout)
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        post {
            initializeBoard(cellSize)
            post(gameLoop)
        }
    }

    private val gameLoop = object : Runnable {
        override fun run() {
            update()
            invalidate()
            postDelayed(this, 16)
        }
    }

    private fun update() {
        // Во время анимации смерти freeze всего, кроме вращения игрока
        if (isDeathAnimationActive) {
            player.update(System.currentTimeMillis())
            return
        }
        // Во время анимации шторки смерти freeze всего
        if (isDeathCurtainActive) {
            val elapsed = System.currentTimeMillis() - deathCurtainStartTime
            deathCurtainProgress = min(1f, elapsed.toFloat() / deathCurtainDuration)
            if (deathCurtainProgress >= 1f) {
                isDeathCurtainActive = false
                // Активируем черный экран
                isBlackScreenActive = true
                blackScreenStartTime = System.currentTimeMillis()
            }
            return
        }
        
        // Во время черного экрана
        if (isBlackScreenActive) {
            val elapsed = System.currentTimeMillis() - blackScreenStartTime
            if (elapsed >= blackScreenDuration) {
                isBlackScreenActive = false
                // Запускаем респаун после черного экрана
                respawnPlayer()
            }
            return
        }

        if (!isGameActive || isPaused) return
        
        player.update(System.currentTimeMillis())
        
        // Обновляем стикеры и проверяем столкновения
        updateStickerEffects()
        checkStickerCollisions()
        
        // Обновляем врагов
        val currentTime = System.currentTimeMillis()
        val deltaTime = (currentTime - lastUpdateTime) / 1000f // Конвертируем в секунды
        lastUpdateTime = currentTime
        
        val visibleAreaTop = -offsetY
        val visibleAreaBottom = visibleAreaTop + height
        enemyManager.update(deltaTime, width.toFloat(), currentTime, visibleAreaTop, visibleAreaBottom)
        
        // Проверка столкновения с врагами
        if (enemyManager.checkCollisionWithPlayer(player.x, player.y, player.size, offsetY)) {
            gameOver()
            return
        }
        
        // Запрашиваем перерисовку, если игрок вращается, двигается или мертв
        if (player.isRotating || player.isMoving || player.isDead) {
            invalidate()
        }
        
        if (player.isDead) {
            return
        }

        // Проверяем завершение уровня
        if (isLevelComplete) {
            if (System.currentTimeMillis() - levelCompleteTime >= levelTransitionDelay) {
                startNextLevel()
            }
            return
        }

        // Проверяем, не достигли ли мы финальной области
        if (playerRow <= finalAreaSize) {
            if (!justRespawned) {
            // Рассчитываем коэффициент замедления в зависимости от расстояния до конца
            val slowdownFactor = playerRow.toFloat() / finalAreaSize.toFloat()
                targetScrollSpeed = 1f * slowdownFactor
            } else {
                // После респауна не замедляем скролл, пока игрок не выйдет из финальной области
                targetScrollSpeed = 1f
            }
        } else {
            justRespawned = false // Как только игрок вышел из финальной области — разрешаем замедление
        }

        // Плавно изменяем скорость скроллинга
        if (scrollSpeed != targetScrollSpeed) {
            if (scrollSpeed > targetScrollSpeed) {
                scrollSpeed = max(targetScrollSpeed, scrollSpeed - scrollDeceleration)
            } else {
                scrollSpeed = min(targetScrollSpeed, scrollSpeed + scrollDeceleration)
            }
        }

        // Скроллинг уровня
        val oldOffsetY = offsetY
        if (scrollSpeed > 0) {
            offsetY += scrollSpeed
        }
        
        // Проверяем, пересекли ли мы границу клетки
        if (offsetY >= cellSize) {
            offsetY -= cellSize
            playerRow++
            if (playerRow >= rows) {
                gameOver()
                return
            }
            // Обновляем позицию только при переходе через границу клетки
            if (!player.isMoving) {
                updatePlayerPosition()
            }
            // Начисляем очки только за новую минимальную строку
            if (playerRow < minReachedRow) {
                score += 1
                minReachedRow = playerRow
            }
        } else if ((offsetY - oldOffsetY).absoluteValue > 0.01f && !player.isMoving) {
            // Плавно обновляем Y-координату игрока при скроллинге
            player.y = playerRow * cellSize + offsetY + (cellSize - player.size) / 2
        }

        // Проверка выхода за пределы экрана
        if (player.x < leftOffset || player.x + player.size > leftOffset + cols * cellSize ||
            player.y < 0 || player.y + player.size > height) {
            gameOver()
            return
        }

        // Проверка столкновения с платформами
        val currentCell = board.getOrNull(playerRow)?.getOrNull(playerCol)
        if (currentCell == null || !currentCell.isPlatform) {
            // Проверяем защиту от мгновенной смерти после респауна
            if (respawnProtectionFrames > 0) {
                respawnProtectionFrames--
                return
            }
            gameOver()
            return
        }

        // Проверка достижения финальной области
        if (playerRow <= 1) { // Достигли 0 или 1 строки
            completeLevel()
            return
        }

        // Анимация шторки
        if (isCurtainActive) {
            val elapsed = System.currentTimeMillis() - curtainStartTime
            curtainProgress = min(1f, elapsed.toFloat() / curtainDuration)
            if (curtainProgress >= 1f) {
                isCurtainActive = false
            }
        }
    }

    private fun drawPlayer(canvas: Canvas) {
        if (!::playerBitmap.isInitialized) return
        
        // 🎮 НЕ РИСУЕМ игрока если он скрыт!
        if (!isPlayerVisible) return

        val matrix = Matrix()
        matrix.postTranslate(-playerBitmap.width / 2f, -playerBitmap.height / 2f)
            canvas.save()
            canvas.translate(player.x + player.size / 2, player.y + player.size / 2)
        if (player.isDead) {
            canvas.rotate(player.deathRotation)
        } else {
            canvas.rotate(player.currentRotation)
        }
        val currentSprite = when {
            !player.isWalking || player.walkFrame == 0 -> playerBitmap
            player.walkFrame == 1 -> playerWalkBitmap1
            player.walkFrame == 2 -> playerWalkBitmap2
            else -> playerBitmap
        }
        canvas.drawBitmap(currentSprite, matrix, null)
            canvas.restore()

        // DEBUG: рисуем хитбокс игрока
        if (showDebugHitboxes) {
            val PLAYER_HITBOX_RATIO = 0.5f
            val playerHitboxSize = player.size * PLAYER_HITBOX_RATIO
            val playerHitboxOffset = (player.size - playerHitboxSize) / 2
            val hitboxRect = RectF(
                player.x + playerHitboxOffset,
                player.y + playerHitboxOffset,
                player.x + player.size - playerHitboxOffset,
                player.y + player.size - playerHitboxOffset
            )
            val debugPaint = Paint().apply {
                color = Color.argb(120, 0, 120, 255)
                style = Paint.Style.STROKE
                strokeWidth = 4f
        }
            canvas.drawRect(hitboxRect, debugPaint)
        }
    }

    private fun drawEnemies(canvas: Canvas) {
        if (!::enemyBitmap1.isInitialized || !::enemyBitmap2.isInitialized || !::enemyBitmap3.isInitialized) return
        val activeEnemies = enemyManager.getActiveEnemies()
        for (enemy in activeEnemies) {
            val adjustedY = enemy.y + offsetY
            if (adjustedY + Enemy.SIZE >= 0 && adjustedY <= height) {
                val currentSprite = when (enemy.animationFrame) {
                    0 -> enemyBitmap1
                    1 -> enemyBitmap2
                    2 -> enemyBitmap3
                    else -> enemyBitmap1
                }
                val spriteSize = currentSprite.width.toFloat()
                val spriteOffset = (Enemy.SIZE - spriteSize) / 2
                canvas.drawBitmap(
                    currentSprite,
                    enemy.x + spriteOffset,
                    adjustedY + spriteOffset,
                    null
                )

                // DEBUG: рисуем хитбокс врага
                if (showDebugHitboxes) {
                    val ENEMY_HITBOX_RATIO = 0.5f
                    val enemyHitboxSize = Enemy.SIZE * ENEMY_HITBOX_RATIO
                    val enemyHitboxOffset = (Enemy.SIZE - enemyHitboxSize) / 2
                    val hitboxRect = RectF(
                        enemy.x + enemyHitboxOffset,
                        adjustedY + enemyHitboxOffset,
                        enemy.x + Enemy.SIZE - enemyHitboxOffset,
                        adjustedY + Enemy.SIZE - enemyHitboxOffset
                    )
                    val debugPaint = Paint().apply {
                        color = Color.argb(120, 255, 120, 0)
                        style = Paint.Style.STROKE
                        strokeWidth = 4f
                    }
                    canvas.drawRect(hitboxRect, debugPaint)
                }
            }
        }
    }

    private fun gameOver() {
        if (!player.isDead) {
            // 🎮 СКРЫВАЕМ КНОПКИ УПРАВЛЕНИЯ при смерти!
            controlsListener?.onControlsEnableChanged(false)
            
            // 🔧 ИСПРАВЛЕНИЕ БАГА: Списываем жизнь сразу при смерти!
            lives--
            
            player.isDead = true
            player.deathRotation = 0f
            deathRow = playerRow
            deathCol = playerCol
            isDeathAnimationActive = true
            deathAnimationStartTime = System.currentTimeMillis()
            // --- Звук смерти ---
            if (!isDeadSoundPlayed) {
                try {
                    deadPlayer?.release()
                    deadPlayer = MediaPlayer.create(context, R.raw.dead)
                    deadPlayer?.setOnCompletionListener {
                        it.release()
                        isDeadSoundPlayed = false
                    }
                    deadPlayer?.start()
                    isDeadSoundPlayed = true
                } catch (e: Exception) {}
            }
            // НЕ запускаем шторку сразу!
            handler.postDelayed({
                isDeathAnimationActive = false
                // 💀 СКРЫВАЕМ игрока после анимации смерти!
                isPlayerVisible = false
                isDeathCurtainActive = true
                deathCurtainStartTime = System.currentTimeMillis()
                deathCurtainProgress = 0f
            }, deathAnimationDuration)
        }
    }

    private fun respawnPlayer() {
        if (lives > 0) {
            // 🎮 НОВАЯ ЛОГИКА: Мини-интро при респауне как в начале уровня
            startRespawnIntro()
            isDeadSoundPlayed = false // сбрасываем для следующей смерти
        } else {
            // 🎮 НОВАЯ ЛОГИКА: Если жизней нет, показываем GAME OVER экран
            isGameOverScreenActive = true
            gameOverStartTime = System.currentTimeMillis()
            isGameActive = false
            isGameOver = true
            
            // Воспроизводим звук game_over
            if (!gameOverSoundPlayed) {
                try {
                    gameOverPlayer?.release()
                    gameOverPlayer = MediaPlayer.create(context, R.raw.game_over)
                    gameOverPlayer?.setOnCompletionListener { 
                        // По окончании звука переходим в главное меню
                        gameOverListener?.onGameOver(score, false)
                    }
                    gameOverPlayer?.start()
                    gameOverSoundPlayed = true
                } catch (e: Exception) {
                    // Если звук не удалось воспроизвести, переходим в меню через 3 секунды
                    handler.postDelayed({
                        gameOverListener?.onGameOver(score, false)
                    }, 3000L)
                }
            }
            
            isDeadSoundPlayed = false // сбрасываем для следующей смерти
        }
    }

    // 🎮 НОВАЯ ФУНКЦИЯ: Мини-интро при респауне
    private fun startRespawnIntro() {
        // Определяем безопасную позицию для респауна
        var safeRow = deathRow
        var safeCol = deathCol
        
        // Если место смерти небезопасно, ищем ближайшую безопасную позицию
        if (deathRow >= rows || deathCol >= cols || deathRow < 5) {
            safeRow = minOf(rows - 6, maxOf(5, deathRow)) // Минимум 5 строк от начала
            safeCol = cols / 2 // По центру
        }
        
        // 🏗️ Создаем 5 заполненных платформами линий вокруг места респауна
        for (lineOffset in 0..4) {
            val lineRow = safeRow + lineOffset
            if (lineRow < rows) {
                for (col in 0 until cols) {
                    board[lineRow][col] = Cell(true, lineRow * cellSize, platformType = 0) // Обычные платформы
                }
            }
        }
        
        // 🧹 Убираем лишние платформы ниже наших 5 линий  
        for (lineRow in (safeRow + 5) until rows) {
            for (col in 0 until cols) {
                board[lineRow][col] = Cell(false, lineRow * cellSize) // Пустые клетки
            }
        }
        
        // 📍 Устанавливаем игрока как при старте
        playerRow = safeRow + 4 // На последней из 5 платформ
        playerCol = cols / 2
        offsetY = (height / 2f) - (playerRow * cellSize) // Как при первом старте
        
        // 🎯 СРАЗУ перемещаем игрока на новое место!
        val newStartX = leftOffset + playerCol * cellSize + (cellSize - 48f) / 2
        val newStartY = playerRow * cellSize + offsetY + (cellSize - 48f) / 2
        player.x = newStartX
        player.y = newStartY
        
        // 🎵 Воспроизводим музыку старта
        try {
            mediaPlayer?.release()
            mediaPlayer = MediaPlayer.create(context, R.raw.start)
            mediaPlayer?.start()
        } catch (e: Exception) {}
        
        // 🎬 Запускаем интро-последовательность
        isStartIntroActive = true
        startIntroTime = System.currentTimeMillis()
        isGameActive = false // Пока интро не закончится
        scrollSpeed = 0f // Отключаем скролл на время интро
        
        // Очищаем врагов и сбрасываем состояния
        enemyManager.clear()
        player.isDead = false
        player.deathRotation = 0f
        // 👻 ПОКАЗЫВАЕМ игрока при респауне!
        isPlayerVisible = true
        justRespawned = true
        respawnProtectionFrames = respawnProtectionDuration
        
        // Очищаем активные эффекты стикеров
        activeStickerEffects.clear()
        hasJumpSticker = false // Сбрасываем стикер прыжка
        jumpStickerMessageStartTime = 0L // Сбрасываем время сообщения
        targetScrollSpeed = 1f
        scrollSpeed = 1f
        
        // Сбрасываем экраны смерти
        isDeathCurtainActive = false
        deathCurtainProgress = 0f
        isBlackScreenActive = false
        
        invalidate()
        
        // ⏰ Через паузу (как в startGameIntro) запускаем игру
        handler.postDelayed({
            isStartIntroActive = false
            isGameActive = true
            scrollSpeed = 1f
            targetScrollSpeed = 1f
            
            // Создаем игрока и ставим в правильную позицию
            val startX = leftOffset + playerCol * cellSize + (cellSize - 48f) / 2 // 48f = player.size
            val startY = playerRow * cellSize + offsetY + (cellSize - 48f) / 2
            player = Player(startX, startY)
            player.turnUp()
            
            updatePlayerPosition()
            startGameLoop()
            invalidate()
            
            // 🎮 ПОКАЗЫВАЕМ КНОПКИ УПРАВЛЕНИЯ после создания игрока (только если не используются свайпы)!
            controlsListener?.onControlsEnableChanged(!useSwipeControls)
        }, startIntroDuration) // 2 секунды как в оригинале
    }

    fun restart() {
        isGameOver = false
        score = 0
        minReachedRow = rows
        isFirstTap = true
        isProcessingTap = false
        respawnProtectionFrames = 0 // Сбрасываем защиту
        enemyManager.clear()
        lastUpdateTime = System.currentTimeMillis()
        initializeBoard(cellSize)
    }

    fun setGameOverListener(listener: GameOverListener) {
        gameOverListener = listener
    }

    fun setControlsListener(listener: ControlsListener) {
        controlsListener = listener
    }

    /**
     * Обновляет настройки игры без перезапуска
     */
    fun updateSettings() {
        val prefs = context.getSharedPreferences(SettingsActivity.PREFS_NAME, Context.MODE_PRIVATE)
        canJumpOverGaps = prefs.getBoolean(SettingsActivity.KEY_JUMP_OVER_GAPS, false)
        val newUseSwipeControls = prefs.getBoolean(SettingsActivity.KEY_SWIPE_CONTROLS, false)
        
        if (newUseSwipeControls != useSwipeControls) {
            useSwipeControls = newUseSwipeControls
            // Обновляем видимость кнопок только если игра активна
            if (isGameActive) {
                controlsListener?.onControlsEnableChanged(!useSwipeControls)
            }
        }
    }

    fun resetGame() {
        score = 0
        minReachedRow = rows
        isGameOver = false
        lives = 5
        currentLevel = 1
        isLevelComplete = false
        respawnProtectionFrames = 0 // Сбрасываем защиту
        player = Player(0f, 0f)
        // 👻 СБРАСЫВАЕМ видимость игрока!
        isPlayerVisible = true
        playerRow = rows - 1
        playerCol = cols / 2
        offsetY = (height / 2f) - (playerRow * cellSize)
        scrollSpeed = 1f
        targetScrollSpeed = 1f
        enemyManager.clear()
        lastUpdateTime = System.currentTimeMillis()
        
        // Очищаем активные эффекты стикеров
        activeStickerEffects.clear()
        hasJumpSticker = false // Сбрасываем стикер прыжка
        jumpStickerMessageStartTime = 0L // Сбрасываем время сообщения
        
        // 🎮 Сбрасываем экран GAME OVER
        isGameOverScreenActive = false
        gameOverSoundPlayed = false
        gameOverPlayer?.release()
        gameOverPlayer = null
        
        initializeBoard(cellSize)
        invalidate()
    }

    private fun startGameLoop() {
        handler.post(object : Runnable {
            override fun run() {
                if (isGameActive) {
                    update()
                    invalidate()
                    handler.postDelayed(this, 16) // ~60 FPS
                }
            }
        })
    }

    fun startGameIntro() {
        // 🎮 СКРЫВАЕМ КНОПКИ УПРАВЛЕНИЯ в начале игры!
        controlsListener?.onControlsEnableChanged(false)
        
        // Сбрасываем состояние игры
        score = 0
        minReachedRow = rows
        isGameOver = false
        isGameActive = false // Активируем только после интро
        // 👻 ПОКАЗЫВАЕМ игрока при первом старте!
        isPlayerVisible = true
        playerRow = rows - 1
        playerCol = cols / 2
        offsetY = (height / 2f) - (playerRow * cellSize)
        scrollSpeed = 0f // Отключаем скролл на время интро
        isDeathCurtainActive = false
        deathCurtainProgress = 0f
        justRespawned = false
        // Генерируем уровень только сейчас!
        initializeBoard(cellSize)
        isStartIntroActive = true
        startIntroTime = System.currentTimeMillis()
        startSoundPlayed = false
        invalidate()
        // Воспроизводим звук старта
        try {
            mediaPlayer?.release()
            mediaPlayer = MediaPlayer.create(context, R.raw.start)
            mediaPlayer?.start()
            startSoundPlayed = true
        } catch (e: Exception) {}
        // Через паузу запускаем игру
        handler.postDelayed({
            isStartIntroActive = false
            isGameActive = true
            scrollSpeed = 1f
            targetScrollSpeed = 1f
            justRespawned = true
            
            // Ставим игрока
            val startX = leftOffset + playerCol * cellSize + (cellSize - player.size) / 2
            val startY = playerRow * cellSize + offsetY + (cellSize - player.size) / 2
            player = Player(startX, startY)
            player.turnUp()
            if (board[playerRow][playerCol].isPlatform) {
                updatePlayerPosition()
                invalidate()
                startGameLoop()
            }
            
            // 🎮 ПОКАЗЫВАЕМ КНОПКИ УПРАВЛЕНИЯ после создания игрока (только если не используются свайпы)!
            controlsListener?.onControlsEnableChanged(!useSwipeControls)
        }, startIntroDuration)
    }

    fun handleDirectionButton(direction: Player.Direction) {
        if (isProcessingTap || isGameOver || player.isMoving) return // Блокируем если игрок движется
        
        val currentTime = System.currentTimeMillis()
        if (currentTime - lastTapTime < tapTimeout) return
        
        isProcessingTap = true
        lastTapTime = currentTime
        
        android.util.Log.d("GameView", "Направление: $direction, lastTapped: $lastTappedDirection, isFirstTap: $isFirstTap")

        if (lastTappedDirection == direction && !isFirstTap) {
            // Второе нажатие в том же направлении - движение по платформе
            when (direction) {
                Player.Direction.UP -> {
                    val newRow = playerRow - 1
                    if (newRow >= 0 && board.getOrNull(newRow)?.getOrNull(playerCol)?.isPlatform == true) {
                        playerRow = newRow
                        updatePlayerPosition()
                    }
                }
                Player.Direction.DOWN -> {
                    val newRow = playerRow + 1
                    if (newRow < rows && board.getOrNull(newRow)?.getOrNull(playerCol)?.isPlatform == true) {
                        playerRow = newRow
                        updatePlayerPosition()
                    }
                }
                Player.Direction.LEFT -> {
                    val newCol = playerCol - 1
                    if (newCol >= 0 && board.getOrNull(playerRow)?.getOrNull(newCol)?.isPlatform == true) {
                        playerCol = newCol
                        updatePlayerPosition()
                    }
                }
                Player.Direction.RIGHT -> {
                    val newCol = playerCol + 1
                    if (newCol < cols && board.getOrNull(playerRow)?.getOrNull(newCol)?.isPlatform == true) {
                        playerCol = newCol
                        updatePlayerPosition()
                    }
                }
            }
        } else {
            // Первое нажатие или смена направления - только поворот
            when (direction) {
                Player.Direction.UP -> player.turnUp()
                Player.Direction.DOWN -> player.turnDown()
                Player.Direction.LEFT -> player.turnLeft()
                Player.Direction.RIGHT -> player.turnRight()
            }
            lastTappedDirection = direction
            isFirstTap = false
        }
        
        postDelayed({ isProcessingTap = false }, tapTimeout)
    }

    fun handleJumpButton() {
        if (isProcessingTap || isGameOver || player.isMoving) return // Блокируем если игрок движется
        val currentTime = System.currentTimeMillis()
        if (currentTime - lastTapTime < tapTimeout) return
        isProcessingTap = true
        lastTapTime = currentTime
        // Определяем направление прыжка
        val (rowDelta, colDelta) = when (player.direction) {
            Player.Direction.UP -> Pair(-1, 0)
            Player.Direction.DOWN -> Pair(1, 0)
            Player.Direction.LEFT -> Pair(0, -1)
            Player.Direction.RIGHT -> Pair(0, 1)
        }
        var jumpRow = playerRow
        var jumpCol = playerCol
        var targetRow = playerRow
        var targetCol = playerCol
        // Проверяем режим свободного прыжка (настройки или стикер)
        val jumpModeActive = canJumpOverGaps || hasJumpSticker
        
        android.util.Log.d("GameView", "Прыжок: canJumpOverGaps=$canJumpOverGaps, hasJumpSticker=$hasJumpSticker, jumpModeActive=$jumpModeActive")
        
        // Ищем следующую платформу в направлении прыжка
        if (jumpModeActive) {
            // Режим свободного прыжка - ищем первую платформу в направлении
            var searchRow = playerRow + rowDelta
            var searchCol = playerCol + colDelta
            while (searchRow in 0 until rows && searchCol in 0 until cols) {
                if (board[searchRow][searchCol].isPlatform) {
                    targetRow = searchRow
                    targetCol = searchCol
                    break
                }
                searchRow += rowDelta
                searchCol += colDelta
            }
        } else {
            // Обычный прыжок - только на 2 клетки
            targetRow = playerRow + rowDelta * 2
            targetCol = playerCol + colDelta * 2
        }
        // Проверяем возможность прыжка
        if (targetRow in 0 until rows && targetCol in 0 until cols &&
            (jumpModeActive || board[targetRow][targetCol].isPlatform)) {
            
            // Вычисляем дистанцию прыжка
            val jumpDistance = kotlin.math.abs(targetRow - playerRow) + kotlin.math.abs(targetCol - playerCol)
            
            playerRow = targetRow
            playerCol = targetCol
            player.isWalking = false
            player.walkFrame = 0
            updatePlayerPosition()
            
            // Стикер прыжка отключается только при "длинном" прыжке (более 2 клеток)
            if (hasJumpSticker && jumpDistance > 2) {
                hasJumpSticker = false
                android.util.Log.d("GameView", "Стикер JUMP использован при длинном прыжке (дистанция: $jumpDistance) и отключен!")
            } else if (hasJumpSticker) {
                android.util.Log.d("GameView", "Короткий прыжок (дистанция: $jumpDistance ≤ 2) - стикер JUMP остается активным")
            }
            
            // --- Звук прыжка ---
            try {
                jumpPlayer?.release()
                jumpPlayer = MediaPlayer.create(context, R.raw.jump)
                jumpPlayer?.start()
            } catch (e: Exception) {}
        }
        postDelayed({ isProcessingTap = false }, tapTimeout)
    }

    data class Player(
        var x: Float,
        var y: Float,
        var direction: Direction = Direction.RIGHT,
        var isJumping: Boolean = false,
        var isDead: Boolean = false,
        var deathRotation: Float = 0f,
        var currentRotation: Float = 0f,
        var targetRotation: Float = 0f,
        var isRotating: Boolean = false,
        var rotationStartTime: Long = 0L,
        val rotationDuration: Long = 200L, // Длительность анимации поворота в миллисекундах
        // Добавляем параметры для плавного движения
        var startX: Float = 0f,
        var startY: Float = 0f,
        var targetX: Float = 0f,
        var targetY: Float = 0f,
        var isMoving: Boolean = false,
        var moveStartTime: Long = 0L,
        val moveDuration: Long = 300L, // Длительность анимации движения в миллисекундах
        // Добавляем параметры для анимации шагов
        var isWalking: Boolean = false,
        var walkFrame: Int = 0,
        var walkStartTime: Long = 0L, // Время начала анимации
        val walkDuration: Long = 500L // Длительность всей анимации (пол секунды)
    ) {
        enum class Direction {
            UP, DOWN, LEFT, RIGHT
        }

        val size = 48f // Размер игрока

        fun update(currentTime: Long) {
            // Обновление поворота
            if (isRotating) {
                val rotationProgress = (currentTime - rotationStartTime) / rotationDuration.toFloat()
                if (rotationProgress >= 1f) {
                    currentRotation = targetRotation
                    isRotating = false
                } else {
                    currentRotation = lerp(currentRotation, targetRotation, rotationProgress)
                }
            }

            // Обновление движения
            if (isMoving) {
                val moveTime = currentTime - moveStartTime
                Log.d("GameView", "Движение: moveTime=$moveTime, moveDuration=$moveDuration")
                
                if (moveTime >= moveDuration) {
                    // Движение завершено
                    x = targetX
                    y = targetY
                    isMoving = false
                    isWalking = false // Отключаем анимацию ходьбы
                    walkFrame = 0
                } else {
                    // Продолжаем движение
                    val progress = moveTime / moveDuration.toFloat()
                    x = lerp(startX, targetX, progress)
                    y = lerp(startY, targetY, progress)
                    
                    // Обновляем кадр анимации каждые 150мс
                    val walkTime = moveTime % 150
                    if (walkTime < 75) {
                        walkFrame = 1
                    } else {
                        walkFrame = 2
                    }
                    Log.d("GameView", "Смена кадра на: $walkFrame")
                }
            }

            // Обновление анимации смерти
            if (isDead) {
                deathRotation += 5f
                if (deathRotation >= 360f) {
                    deathRotation = 0f
                }
            }
        }

        fun turnUp() {
            if (direction != Direction.UP) {
                direction = Direction.UP
                targetRotation = 0f
                startRotation()
            }
        }

        fun turnDown() {
            if (direction != Direction.DOWN) {
                direction = Direction.DOWN
                targetRotation = 180f
                startRotation()
            }
        }

        fun turnLeft() {
            if (direction != Direction.LEFT) {
                direction = Direction.LEFT
                targetRotation = 270f
                startRotation()
            }
        }

        fun turnRight() {
            if (direction != Direction.RIGHT) {
                direction = Direction.RIGHT
                targetRotation = 90f
                startRotation()
            }
        }

        private fun startRotation() {
            isRotating = true
            rotationStartTime = System.currentTimeMillis()
            // Нормализуем углы для кратчайшего поворота
            while (targetRotation - currentRotation > 180) targetRotation -= 360
            while (targetRotation - currentRotation < -180) targetRotation += 360
        }
    }

    private fun initializeBoard(cellSize: Float) {
        this.cellSize = cellSize
        board = Array(rows) { row ->
            Array(cols) { col ->
                when {
                    // Финальная область (строки 0-4) - все клетки заполнены обычными платформами
                    row in 0..4 -> Cell(true, row * cellSize, isFinalPlatform = true, platformType = 0)
                    // Остальные платформы
                    else -> Cell(false, row * cellSize, platformType = 0)
                }
            }
        }

        // Генерируем платформы с проверкой проходимости
        var attempts = 0
        val maxAttempts = 10
        var isLevelValid = false

        while (!isLevelValid && attempts < maxAttempts) {
            // Очищаем предыдущую генерацию, НЕ ТРОГАЯ финальную область
            for (row in 5 until rows) {
                for (col in 0 until cols) {
                    board[row][col] = Cell(false, row * cellSize, platformType = 0)
                }
            }

            // Генерируем платформы, начиная ПОСЛЕ финальной области
            for (row in 5 until rows) {
                val platformCount = (2..4).random()
                val positions = (0 until cols).toMutableList()
                positions.shuffle()
                for (i in 0 until platformCount) {
                    if (positions.isNotEmpty()) {
                        val col = positions.removeAt(0)
                        // Для последних 5 строк (конец уровня) используем только обычные платформы
                        val isFinal = row >= rows - 5
                        val type = if (isFinal) 0 else (1..2).random() // 1=red, 2=green
                        board[row][col] = if (isFinal) Cell(true, row * cellSize, platformType = 0) else Cell(true, row * cellSize, platformType = type)
                    }
                }
            }

            // Гарантированные платформы в конце уровня
            for (row in rows - 5 until rows) {
                for (col in 0 until cols) {
                    board[row][col] = Cell(true, row * cellSize, platformType = 0)
                }
            }

            // Проверяем проходимость
            isLevelValid = isLevelPassable()
            attempts++
        }

        // Если не удалось создать проходимый уровень, создаем базовый проходимый уровень
        if (!isLevelValid) {
            createBasicPassableLevel()
        }

        // Генерируем стикеры на платформах
        generateStickers()

        // Устанавливаем начальную позицию игрока
        playerRow = rows - 1
        playerCol = cols / 2
        offsetY = (height / 2f) - (playerRow * cellSize)
        updatePlayerPosition()
    }

    private fun isLevelPassable(): Boolean {
        // Проверяем каждую строку, кроме последней
        for (row in 0 until rows - 1) {
            var hasValidJump = false
            
            // Проверяем каждую платформу в текущей строке
            for (col in 0 until cols) {
                if (board[row][col].isPlatform) {
                    // Проверяем возможность прыжка в следующую строку
                    val nextRow = row + 1
                    if (nextRow < rows) {
                        // Проверяем все возможные позиции приземления
                        for (landingCol in 0 until cols) {
                            if (board[nextRow][landingCol].isPlatform) {
                                // Проверяем, что расстояние между платформами не превышает 2 клетки
                                if (abs(col - landingCol) <= 2) {
                                    hasValidJump = true
                                    break
                                }
                            }
                        }
                    }
                }
                if (hasValidJump) break
            }
            
            // Если нет возможности перепрыгнуть на следующую строку, уровень непроходим
            if (!hasValidJump) return false
        }
        
        return true
    }

    private fun createBasicPassableLevel() {
        // Создаем простой проходимый уровень с лестницей платформ
        for (row in 0 until rows) {
            for (col in 0 until cols) {
                // Создаем платформы в виде лестницы
                if (col >= row && col < row + 3) {
                    board[row][col] = Cell(true, row * cellSize)
                } else {
                    board[row][col] = Cell(false, row * cellSize)
                }
            }
        }
    }

    /**
     * Генерирует стикеры на случайных платформах
     */
    private fun generateStickers() {
        val stickerChance = 15 // 15% шанс появления стикера на платформе
        
        // Генерируем стикеры только на обычных платформах (не в финальной области)
        for (row in 10 until rows - 10) { // Избегаем начала и конца уровня
            for (col in 0 until cols) {
                val cell = board[row][col]
                if (cell.isPlatform && !cell.isFinalPlatform && (0..99).random() < stickerChance) {
                    val stickerType = Sticker.StickerType.getRandomType()
                    val stickerX = leftOffset + col * cellSize + cellSize / 2
                    val stickerY = row * cellSize + cellSize / 2
                    
                    val sticker = Sticker(
                        type = stickerType,
                        x = stickerX,
                        y = stickerY,
                        isCollected = false
                    )
                    
                    // Добавляем стикер к клетке
                    board[row][col] = cell.copy(sticker = sticker)
                }
            }
                 }
     }

     /**
      * Отрисовывает стикер на платформе
      */
     private fun drawSticker(canvas: Canvas, sticker: Sticker, platformX: Float, platformY: Float) {
         val centerX = platformX + cellSize / 2
         val centerY = platformY + cellSize / 2
         
         // Размер стикера - 60% от размера клетки
         val stickerSize = cellSize * 0.6f
         
         // Настройки для текста (fallback и подписи)
         val iconPaint = Paint().apply {
             color = Color.BLACK
             style = Paint.Style.FILL
             textAlign = Paint.Align.CENTER
             isAntiAlias = true
             isFakeBoldText = true
             textSize = stickerSize * 0.5f
         }
         
         val labelPaint = Paint().apply {
             color = Color.BLACK
             style = Paint.Style.FILL
             textAlign = Paint.Align.CENTER
             isAntiAlias = true
             isFakeBoldText = false
             textSize = cellSize * 0.12f
             typeface = customTypeface
         }
         
         // Позиции для иконки и текста
         val iconY = centerY - cellSize * 0.1f // Иконка чуть выше центра
         val labelY = centerY + cellSize * 0.2f // Подпись ниже иконки
         
         // Функция для отрисовки PNG иконки или fallback на текст
         fun drawIconOrFallback(icon: Bitmap?, fallbackText: String, label: String) {
             if (::stickerScoreIcon.isInitialized && icon != null) {
                 // Отрисовка PNG иконки
                 val iconSize = stickerSize * 0.8f
                 val iconLeft = centerX - iconSize / 2
                 val iconTop = iconY - iconSize / 2 - iconPaint.textSize / 3
                 
                 val destRect = RectF(iconLeft, iconTop, iconLeft + iconSize, iconTop + iconSize)
                 canvas.drawBitmap(icon, null, destRect, null)
             } else {
                 // Fallback на текстовый символ
                 canvas.drawText(fallbackText, centerX, iconY, iconPaint)
             }
             // Всегда рисуем подпись
             canvas.drawText(label, centerX, labelY, labelPaint)
         }
         
         // Рисуем иконку и подпись в зависимости от типа стикера
         when (sticker.type) {
             Sticker.StickerType.BONUS -> {
                 drawIconOrFallback(stickerScoreIcon, "+", "BONUS")
             }
             Sticker.StickerType.EXTRA_LIFE -> {
                 drawIconOrFallback(stickerLifeIcon, "♥", "LIFE")
             }
             Sticker.StickerType.SPEED_UP -> {
                 drawIconOrFallback(stickerSpeedUpIcon, "▲", "FAST")
             }
             Sticker.StickerType.SLOW_DOWN -> {
                 drawIconOrFallback(stickerSpeedDownIcon, "▼", "SLOW")
             }
             Sticker.StickerType.JUMP -> {
                 drawIconOrFallback(stickerJumpIcon, "↗", "JUMP")
             }
             Sticker.StickerType.INSTANT_DEATH -> {
                 drawIconOrFallback(stickerDeathIcon, "✕", "DEATH")
             }
         }
     }

     /**
      * Проверяет столкновение игрока со стикерами и применяет их эффекты
      */
     private fun checkStickerCollisions() {
         val currentCell = board.getOrNull(playerRow)?.getOrNull(playerCol)
         currentCell?.sticker?.let { sticker ->
             if (!sticker.isCollected) {
                 // Применяем эффект стикера
                 val effect = sticker.applyEffect()
                 applyStickerEffect(effect)
                 
                 // Помечаем стикер как собранный
                 board[playerRow][playerCol] = currentCell.copy(
                     sticker = sticker.copy(isCollected = true)
                 )
             }
         }
     }

     /**
      * Применяет эффект стикера к игре
      */
     private fun applyStickerEffect(effect: com.example.myappy2.model.StickerEffect) {
         // Изменение очков
         if (effect.scoreChange != 0) {
             score = maxOf(0, score + effect.scoreChange)
         }
         
         // Изменение жизней
         if (effect.livesChange != 0) {
             lives = maxOf(0, lives + effect.livesChange)
         }
         
         // Мгновенная смерть
         if (effect.instantDeath) {
             gameOver()
             return
         }
         
         // Активация режима свободного прыжка
         if (effect.enableJumpMode) {
             hasJumpSticker = true
             jumpStickerMessageStartTime = System.currentTimeMillis()
             android.util.Log.d("GameView", "Активирован стикер JUMP - теперь доступен свободный прыжок!")
             // Показываем сообщение игроку
             showJumpModeMessage()
         }
         
         // Временные эффекты скорости
         if (effect.duration > 0 && effect.speedMultiplier != 1.0f) {
             val endTime = System.currentTimeMillis() + effect.duration
             activeStickerEffects.add(ActiveStickerEffect(effect.speedMultiplier, endTime))
         }
     }

     /**
      * Показывает сообщение об активации режима прыжка
      */
     private fun showJumpModeMessage() {
         // Можно добавить визуальное уведомление или звук
         android.util.Log.d("GameView", "Сообщение: Активирован режим свободного прыжка!")
         // TODO: Добавить визуальное уведомление на экране
     }

     /**
      * Обновляет активные эффекты стикеров
      */
     private fun updateStickerEffects() {
         val currentTime = System.currentTimeMillis()
         activeStickerEffects.removeAll { it.endTime <= currentTime }
         
         // Применяем активные эффекты к скорости скроллинга
         var totalSpeedMultiplier = 1.0f
         for (effect in activeStickerEffects) {
             totalSpeedMultiplier *= effect.speedMultiplier
         }
         
         // Применяем к целевой скорости
         if (activeStickerEffects.isNotEmpty()) {
             targetScrollSpeed = 1f * totalSpeedMultiplier
         } else {
             targetScrollSpeed = 1f
         }
     }

     private fun updatePlayerPosition() {
        // Проверяем безопасность позиции
        if (playerRow < 0 || playerRow >= rows || playerCol < 0 || playerCol >= cols || 
            !board[playerRow][playerCol].isPlatform) {
            // Если позиция небезопасна, ищем ближайшую безопасную позицию
            var safeRow = playerRow
            var safeCol = playerCol
            
            // Ищем платформу в радиусе 3 клеток
            for (rowOffset in -3..3) {
                for (colOffset in -3..3) {
                    val testRow = playerRow + rowOffset
                    val testCol = playerCol + colOffset
                    if (testRow in 0 until rows && testCol in 0 until cols && 
                        board[testRow][testCol].isPlatform) {
                        safeRow = testRow
                        safeCol = testCol
                        break
                    }
                }
            }
            
            playerRow = safeRow
            playerCol = safeCol
        }
        
        // Начисляем очки за новую минимальную строку
        if (playerRow < minReachedRow) {
            score += 1
            minReachedRow = playerRow
        }
        val newX = leftOffset + playerCol * cellSize + (cellSize - player.size) / 2
        val newY = playerRow * cellSize + offsetY + (cellSize - player.size) / 2
        // Начинаем движение только если не двигаемся
        if (!player.isMoving) {
            player.startX = player.x
            player.startY = player.y
            player.targetX = newX
            player.targetY = newY
            player.isMoving = true
            player.isWalking = true
            player.moveStartTime = System.currentTimeMillis()
            player.walkFrame = 1
            // Фиксируем платформу под игроком как фиолетовую
            if (board[playerRow][playerCol].isPlatform && board[playerRow][playerCol].platformType != 0) {
                board[playerRow][playerCol] = board[playerRow][playerCol].copy(platformType = 0)
            }
        }
    }

    private fun moveTo(col: Int, row: Int, cellSize: Float) {
        if (!::board.isInitialized) return
        if (row >= rows || col >= cols) return
        playerCol = col
        playerRow = row
        updatePlayerPosition()
        player.direction = Player.Direction.UP
    }

    private fun moveLeft() {
        if (playerCol > 0) {
            playerCol--
            player.direction = Player.Direction.LEFT
            updatePlayerPosition()
        }
    }

    private fun moveRight() {
        if (playerCol < cols - 1) {
            playerCol++
            player.direction = Player.Direction.RIGHT
            updatePlayerPosition()
        }
    }

    private fun moveUp() {
        if (playerRow > 0) {
            playerRow--
            player.direction = Player.Direction.UP
            updatePlayerPosition()
        }
    }

    private fun moveDown() {
        if (playerRow < rows - 1) {
            playerRow++
            player.direction = Player.Direction.DOWN
            updatePlayerPosition()
        }
    }

    override fun onTouch(v: View?, event: MotionEvent?): Boolean {
        event?.let { 
            if (useSwipeControls && isGameActive) {
                // Проверяем дабл-тап для прыжка ПЕРЕД обработкой свайпов
                if (event.action == MotionEvent.ACTION_DOWN) {
                    val currentTime = System.currentTimeMillis()
                    android.util.Log.d("GameView", "ACTION_DOWN, время с последнего тапа: ${currentTime - lastTapTimeForJump}ms")
                    
                    if (currentTime - lastTapTimeForJump < doubleTapTimeout && lastTapTimeForJump > 0) {
                        // Дабл-тап обнаружен - прыгаем!
                        android.util.Log.d("GameView", "ДАБЛ-ТАП ОБНАРУЖЕН - ПРЫЖОК!")
                        handleJumpButton()
                        lastTapTimeForJump = 0L // Сбрасываем
                        return true
                    } else {
                        lastTapTimeForJump = currentTime
                        android.util.Log.d("GameView", "Первый тап зафиксирован")
                    }
                }
                
                // Всегда передаем события в SwipeDetector, но он не блокирует дабл-тап
                swipeDetector.onTouchEvent(it)
                return true
            }
            // Fallback на обычные касания (кнопки)
            handleTouch(it)
        }
        return true
    }

    /**
     * Обрабатывает свайпы пользователя
     * Логика: свайп = точно как кнопка направления, дабл-тап = прыжок
     */
    private fun handleSwipe(direction: SwipeDetector.SwipeDirection, length: SwipeDetector.SwipeLength) {
        try {
            if (!isGameActive || isPaused) return
            
            // Преобразуем направление свайпа в направление игрока
            val swipeDirection = when (direction) {
                SwipeDetector.SwipeDirection.UP -> Player.Direction.UP
                SwipeDetector.SwipeDirection.DOWN -> Player.Direction.DOWN
                SwipeDetector.SwipeDirection.LEFT -> Player.Direction.LEFT
                SwipeDetector.SwipeDirection.RIGHT -> Player.Direction.RIGHT
            }
            
            android.util.Log.d("GameView", "СВАЙП ОБРАБАТЫВАЕТСЯ: $direction -> $swipeDirection")
            
            // Свайп работает ТОЧНО как кнопка направления
            handleDirectionButton(swipeDirection)
        } catch (e: Exception) {
            android.util.Log.e("GameView", "Ошибка обработки свайпа: ${e.message}")
        }
    }

    private fun completeLevel() {
        if (!isLevelComplete) {
            isLevelComplete = true
            levelCompleteTime = System.currentTimeMillis()
            isProcessingTap = true
            score += 450 // Было 1000, стало 450
            // Запускаем анимацию шторки
            isCurtainActive = true
            curtainStartTime = System.currentTimeMillis()
            curtainProgress = 0f
        }
    }

    private fun startNextLevel() {
        currentLevel++
        isLevelComplete = false
        isProcessingTap = false
        // Сбрасываем позицию игрока
        playerRow = rows - 1
        playerCol = cols / 2
        // Сбрасываем скорость скроллинга
        scrollSpeed = 1f
        targetScrollSpeed = 1f
        // Обновляем уровень
        initializeBoard(cellSize)
        // Обновляем позицию игрока
        offsetY = (height / 2f) - (playerRow * cellSize)
        updatePlayerPosition()
    }

    fun pauseGame() {
        if (isGameActive && !isGameOver && !isPaused) {
            isPaused = true
            stopAllSounds() // Останавливаем звуки при паузе
            invalidate()
        }
    }

    fun resumeGame() {
        isPaused = false
        invalidate()
    }

    fun exitToMenu() {
        isGameActive = false
        isPaused = false
        stopAllSounds()
        invalidate()
    }
    
    /**
     * Останавливает все звуки игры
     */
    fun stopAllSounds() {
        try {
            // Останавливаем все MediaPlayer'ы
            mediaPlayer?.apply {
                if (isPlaying) stop()
                release()
                mediaPlayer = null
            }
            
            jumpPlayer?.apply {
                if (isPlaying) stop()
                release()
                jumpPlayer = null
            }
            
            gameOverPlayer?.apply {
                if (isPlaying) stop()
                release()
                gameOverPlayer = null
            }
            
            enemySpawnPlayer?.apply {
                if (isPlaying) stop()
                release()
                enemySpawnPlayer = null
            }
            
            android.util.Log.d("GameView", "Все звуки остановлены")
        } catch (e: Exception) {
            android.util.Log.e("GameView", "Ошибка остановки звуков: ${e.message}")
        }
    }

    // Для обратного вызова при спавне врага
    fun onEnemySpawn() {
        try {
            enemySpawnPlayer?.release()
            enemySpawnPlayer = MediaPlayer.create(context, R.raw.enemy)
            enemySpawnPlayer?.start()
        } catch (e: Exception) {}
    }

    companion object {
        private fun <T> Array<out T>.getOrNull(index: Int): T? =
            if (index in indices) get(index) else null
            
        private fun lerp(start: Float, end: Float, fraction: Float): Float {
            return start + (end - start) * fraction
        }
    }
}