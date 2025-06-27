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
    private var lastLifeBonusScore = 0 // Последний счёт при котором давали жизнь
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
    private var lives = 3 // Количество жизней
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
    
    // Переменные для стикера FLY
    private var isFlyModeActive = false // Флаг режима левитации
    private var flyMusicPlayer: MediaPlayer? = null // Плеер для музыки полета
    private var hasFlyGenerated = false // Флаг, что стикер FLY уже сгенерирован на этом уровне
    private var flyStartTime = 0L // Время начала полета
    private val flyScrollSpeedMultiplier = 6f // Ускорение скроллинга во время полета
    private var flyFixedX = 0f // Фиксированная X позиция в режиме полета
    private var flyFixedY = 0f // Фиксированная Y позиция в режиме полета
    private var shouldActivateFly = false // Флаг для активации FLY после перемещения
    
    // Переменные для анимации переноса персонажа в финише
    private var isPlayerTransferActive = false // Флаг анимации переноса
    private var playerTransferStartTime = 0L // Время начала переноса
    private val playerTransferDuration = 3000L // Длительность плавного перемещения с анимацией ходьбы (3 сек)
    private var playerStartY = 0f // Начальная Y позиция для анимации
    private var playerTargetY = 0f // Целевая Y позиция (за верхней границей)
    // private var isScrollStopped = false // Больше не нужен - убран в пользу автофиниша на строке 5
    
    // Переменные для автоматического завершения уровня через STAGE END
    private var isAutoCompleteActive = false // Флаг автоматического завершения
    private var autoCompleteStartTime = 0L // Время начала автозавершения
    private var autoWalkStartTime = 0L // Время начала автоматической ходьбы
    private val autoWalkDuration = 2000L // Длительность автоматической ходьбы вверх (2 сек)
    private var isPlayerTransferCompleted = false // Флаг завершения перемещения персонажа
    private var isScoreAnimationStarted = false // Флаг запуска анимации очков
    private var isAutoCompleteFinished = false // Флаг полного завершения автозавершения
    
    // Переменные для анимации прибавления очков
    private var scoreAnimationActive = false // Флаг активной анимации очков
    private var scoreAnimationStartTime = 0L // Время начала анимации очков
    private var initialScore = 0 // Начальный счёт для анимации
    private var targetScore = 0 // Целевой счёт для анимации  
    private var currentAnimatedScore = 0 // Текущий анимированный счёт
    private var visualScore = 0 // Визуальный счетчик для отображения

    private var scorePlayer: MediaPlayer? = null // Плеер для звука очков
    
    private lateinit var swipeDetector: SwipeDetector
    
    // Переменные для дабл-тапа
    private var lastTapTimeForJump = 0L
    private val doubleTapTimeout = 300L // Максимальное время между тапами для дабл-тапа
    
    // Переменные для тройного тапа (остановка FLY)
    private var tapCount = 0 // Счетчик тапов
    private var firstTapTime = 0L // Время первого тапа
    private val tripleTapTimeout = 500L // Максимальное время для тройного тапа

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

    // Переменная minReachedRow удалена - очки теперь начисляются за платформы

    private var isDeathAnimationActive = false // Флаг анимации смерти (вращение)
    private var deathAnimationStartTime = 0L
    private val deathAnimationDuration = 1500L // 1.5 секунды
    private var isPlayerVisible = false // 🎮 НОВАЯ ПЕРЕМЕННАЯ: контроль видимости игрока (изначально скрыт до инициализации)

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
    private var jumpLongPlayer: MediaPlayer? = null // Плеер для звука длинного прыжка
    private var deadPlayer: MediaPlayer? = null

    private var isDeadSoundPlayed = false

    private var enemySpawnPlayer: MediaPlayer? = null
    private var stickerPlayer: MediaPlayer? = null // Плеер для звука подбора стикера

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
    private lateinit var stickerFlyIcon: Bitmap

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

    // --- Переменные для системы фонов ---
    private var currentBackgroundBitmap: Bitmap? = null
    private var nextBackgroundBitmap: Bitmap? = null
    private var backgroundOffsetY: Float = 0f
    private var backgroundScrollSpeed = 0.3f // Параллакс-скорость (загружается из настроек)
    private var useStaticBackgrounds = false // Использовать PNG файлы вместо генерируемых
    
    // Переменные для плавного перехода фонов
    private var isBackgroundTransition = false
    private var transitionStartTime = 0L
    private val transitionDuration = 2000L // 2 секунды на переход
    private var transitionAlpha = 0f // 0..1, прозрачность нового фона
    
    enum class BackgroundType {
        EARTH_SURFACE,  // земная поверхность с высоты птичьего полета
        EARTH_SURFACE2, // земная поверхность 2
        CLOUDS,         // облака
        CLOUDS2,        // облака 2
        SPACE,          // космос 1
        SPACE2          // космос 2
    }
    
    // Логика определения фона по уровню
    private fun getBackgroundForLevel(level: Int): BackgroundType {
        return when (level) {
            1 -> BackgroundType.EARTH_SURFACE  // Уровень 1: background_earth.png
            2 -> BackgroundType.EARTH_SURFACE2 // Уровень 2: background_earth2.png
            3 -> BackgroundType.CLOUDS         // Уровень 3: background_clouds.png
            4 -> BackgroundType.CLOUDS2        // Уровень 4: background_clouds2.png
            5 -> BackgroundType.SPACE          // Уровень 5: background_space.png
            6 -> BackgroundType.SPACE2         // Уровень 6: background_space2.png
            else -> {
                // Уровень 7+ - циклично чередуем все фоны
                val backgrounds = listOf(
                    BackgroundType.EARTH_SURFACE, 
                    BackgroundType.EARTH_SURFACE2,
                    BackgroundType.CLOUDS, 
                    BackgroundType.CLOUDS2,
                    BackgroundType.SPACE, 
                    BackgroundType.SPACE2
                )
                backgrounds[(level - 1) % backgrounds.size]
            }
        }
    }
    
    /**
     * Создает фон в зависимости от типа (статический или процедурный)
     */
    private fun createBackground(type: BackgroundType): Bitmap {
        if (width <= 0 || height <= 0) {
            // Fallback для случая, когда размеры еще не определены
            android.util.Log.w("GameView", "createBackground: неправильные размеры width=$width, height=$height")
            return Bitmap.createBitmap(100, 100, Bitmap.Config.RGB_565)
        }
        
        android.util.Log.d("GameView", "🎨 createBackground: type=$type, useStaticBackgrounds=$useStaticBackgrounds")
        
        return if (useStaticBackgrounds) {
            android.util.Log.d("GameView", "📁 Загружаем статический PNG фон")
            loadStaticBackground(type)
        } else {
            android.util.Log.d("GameView", "⚙️ Создаем процедурный фон")
            val bgHeight = height * 2 // Высота фона для зацикливания
            when (type) {
                BackgroundType.EARTH_SURFACE -> createEarthSurfaceBackground(width, bgHeight)
                BackgroundType.EARTH_SURFACE2 -> createEarthSurfaceBackground(width, bgHeight) // Используем тот же
                BackgroundType.CLOUDS -> createCloudsBackground(width, bgHeight)
                BackgroundType.CLOUDS2 -> createCloudsBackground(width, bgHeight) // Используем тот же
                BackgroundType.SPACE -> createSpaceBackground(width, bgHeight)
                BackgroundType.SPACE2 -> createSpace2Background(width, bgHeight)
            }
        }
    }
    
    /**
     * Загружает статический фон из ресурсов PNG
     */
    private fun loadStaticBackground(type: BackgroundType): Bitmap {
        val resourceId = when (type) {
            BackgroundType.EARTH_SURFACE -> R.drawable.background_earth
            BackgroundType.EARTH_SURFACE2 -> R.drawable.background_earth2
            BackgroundType.CLOUDS -> R.drawable.background_clouds
            BackgroundType.CLOUDS2 -> R.drawable.background_clouds2
            BackgroundType.SPACE -> R.drawable.background_space
            BackgroundType.SPACE2 -> R.drawable.background_space2
        }
        
        android.util.Log.d("GameView", "📁 Загружаем PNG: $resourceId для типа $type")
        
        return try {
            val originalBitmap = BitmapFactory.decodeResource(resources, resourceId)
            android.util.Log.d("GameView", "✅ PNG загружен: ${originalBitmap.width}x${originalBitmap.height}")
            
            // Добавляем подробное логирование размеров
            android.util.Log.d("GameView", "📏 Экран: ${width}x${height}, нужно: ${width}x${height * 2}")
            android.util.Log.d("GameView", "📏 PNG: ${originalBitmap.width}x${originalBitmap.height}")
            
            // Умное масштабирование с сохранением пропорций
            val needsResizing = originalBitmap.width != width || originalBitmap.height < height * 2
            
            if (needsResizing) {
                android.util.Log.d("GameView", "🔄 Умное масштабирование с сохранением пропорций")
                
                // Вычисляем коэффициенты масштабирования для ширины и высоты
                val scaleX = width.toFloat() / originalBitmap.width.toFloat()
                val scaleY = (height * 2).toFloat() / originalBitmap.height.toFloat()
                
                // Используем меньший коэффициент для сохранения пропорций
                val scale = minOf(scaleX, scaleY)
                
                val scaledWidth = (originalBitmap.width * scale).toInt()
                val scaledHeight = (originalBitmap.height * scale).toInt()
                
                android.util.Log.d("GameView", "📐 Масштабируем: ${originalBitmap.width}x${originalBitmap.height} -> ${scaledWidth}x${scaledHeight} (scale=$scale)")
                
                // Создаем масштабированную версию с сохранением пропорций
                val scaledBitmap = Bitmap.createScaledBitmap(originalBitmap, scaledWidth, scaledHeight, true)
                
                // Если нужно - создаем финальный bitmap нужного размера с повторением
                if (scaledWidth < width || scaledHeight < height * 2) {
                    android.util.Log.d("GameView", "🔁 Создаем мозаику для заполнения экрана")
                    val finalBitmap = createTiledBackground(scaledBitmap, width, height * 2)
                    scaledBitmap.recycle()
                    originalBitmap.recycle()
                    finalBitmap
                } else {
                    originalBitmap.recycle()
                    scaledBitmap
                }
            } else {
                android.util.Log.d("GameView", "✅ PNG имеет правильный размер - изменения не нужны")
                originalBitmap
            }
        } catch (e: Exception) {
            android.util.Log.e("GameView", "❌ ОШИБКА загрузки PNG фона $resourceId: ${e.message}")
            // Fallback на процедурный фон
            val bgHeight = height * 2
            return when (type) {
                BackgroundType.EARTH_SURFACE -> createEarthSurfaceBackground(width, bgHeight)
                BackgroundType.EARTH_SURFACE2 -> createEarthSurfaceBackground(width, bgHeight)
                BackgroundType.CLOUDS -> createCloudsBackground(width, bgHeight)
                BackgroundType.CLOUDS2 -> createCloudsBackground(width, bgHeight)
                BackgroundType.SPACE -> createSpaceBackground(width, bgHeight)
                BackgroundType.SPACE2 -> createSpace2Background(width, bgHeight)
            }
        }
    }
    
    /**
     * Создает мозаичный фон из исходного изображения
     */
    private fun createTiledBackground(sourceBitmap: Bitmap, targetWidth: Int, targetHeight: Int): Bitmap {
        val finalBitmap = Bitmap.createBitmap(targetWidth, targetHeight, Bitmap.Config.RGB_565)
        val canvas = Canvas(finalBitmap)
        
        val sourceWidth = sourceBitmap.width
        val sourceHeight = sourceBitmap.height
        
        // Заполняем пространство повторением изображения
        var y = 0f
        while (y < targetHeight) {
            var x = 0f
            while (x < targetWidth) {
                // Вычисляем размер текущего фрагмента (может быть обрезан у краев)
                val fragmentWidth = minOf(sourceWidth.toFloat(), targetWidth - x)
                val fragmentHeight = minOf(sourceHeight.toFloat(), targetHeight - y)
                
                // Рисуем фрагмент
                val srcRect = android.graphics.Rect(0, 0, fragmentWidth.toInt(), fragmentHeight.toInt())
                val dstRect = android.graphics.RectF(x, y, x + fragmentWidth, y + fragmentHeight)
                canvas.drawBitmap(sourceBitmap, srcRect, dstRect, null)
                
                x += sourceWidth
            }
            y += sourceHeight
        }
        
        android.util.Log.d("GameView", "✅ Мозаичный фон создан: ${targetWidth}x${targetHeight}")
        return finalBitmap
    }

    /**
     * Создает фон "земная поверхность с высоты птичьего полета" (приглушенный)
     */
    private fun createEarthSurfaceBackground(w: Int, h: Int): Bitmap {
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.RGB_565)
        val canvas = Canvas(bitmap)
        
        // Приглушенный земной градиент
        val skyPaint = Paint().apply {
            shader = LinearGradient(
                0f, 0f, 0f, h.toFloat(),
                Color.parseColor("#1a2f1a"), // Темно-зеленый
                Color.parseColor("#2d4a2d"), // Зеленый потемнее
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), skyPaint)
        
        // Добавляем едва заметные "поля" - очень темные
        val fieldPaint = Paint().apply { 
            color = Color.parseColor("#2a2a20")
            alpha = 30 // Очень слабые
        }
        
        repeat(8) { // Меньше элементов
            val rectW = (w * 0.15f + Math.random() * w * 0.4f).toFloat()
            val rectH = (30 + Math.random() * 60).toFloat()
            val x = (Math.random() * (w - rectW)).toFloat()
            val y = (Math.random() * h).toFloat()
            canvas.drawRect(x, y, x + rectW, y + rectH, fieldPaint)
        }
        
        return bitmap
    }
    
    /**
     * Создает фон "облака" (приглушенный)
     */
    private fun createCloudsBackground(w: Int, h: Int): Bitmap {
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.RGB_565)
        val canvas = Canvas(bitmap)
        
        // Приглушенный небесный градиент
        val skyPaint = Paint().apply {
            shader = LinearGradient(
                0f, 0f, 0f, h.toFloat(),
                Color.parseColor("#1a1a2f"), // Темно-синий
                Color.parseColor("#2a2a4a"), // Синий потемнее
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), skyPaint)
        
        // Рисуем приглушенные облака
        val cloudPaint = Paint().apply {
            color = Color.parseColor("#3a3a45")
            alpha = 80 // Более заметные облака
        }
        
        repeat(6) { // Меньше облаков
            val cloudSize = (60 + Math.random() * 80).toFloat()
            val x = (Math.random() * w).toFloat()
            val y = (Math.random() * h).toFloat()
            
            // Рисуем облако как несколько кругов
            canvas.drawCircle(x, y, cloudSize, cloudPaint)
            canvas.drawCircle(x + cloudSize * 0.7f, y, cloudSize * 0.8f, cloudPaint)
            canvas.drawCircle(x - cloudSize * 0.5f, y, cloudSize * 0.6f, cloudPaint)
        }
        
        return bitmap
    }
    
    /**
     * Создает фон "звездное небо" (приглушенный)
     */
    private fun createSpaceBackground(w: Int, h: Int): Bitmap {
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.RGB_565)
        val canvas = Canvas(bitmap)
        
        // Приглушенный космический градиент
        val spacePaint = Paint().apply {
            shader = LinearGradient(
                0f, 0f, 0f, h.toFloat(),
                Color.parseColor("#0f0f18"), // Темно-фиолетовый
                Color.parseColor("#1a1a2a"), // Темно-синий
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), spacePaint)
        
        // Рисуем приглушенные звезды
        val starPaint = Paint()
        repeat(150) { // Больше звезд
            val brightness = (40 + Math.random() * 80).toInt() // Ярче
            starPaint.color = Color.argb(255, brightness, brightness, brightness)
            
            val x = (Math.random() * w).toFloat()
            val y = (Math.random() * h).toFloat()
            val size = (1 + Math.random() * 3).toFloat() // Больше размер
            
            canvas.drawCircle(x, y, size, starPaint)
        }
        
        // Добавляем несколько более ярких звезд
        starPaint.color = Color.parseColor("#999999") // Светло-серые
        repeat(20) { // Больше ярких звезд
            val x = (Math.random() * w).toFloat()
            val y = (Math.random() * h).toFloat()
            canvas.drawCircle(x, y, 3f, starPaint) // Больше размер
        }
        
        return bitmap
    }
    
    /**
     * Создает второй космический фон (альтернативный дизайн)
     */
    /**
     * Проверяет и начисляет жизни за каждую тысячу очков
     */
    private fun checkScoreLifeBonus() {
        val currentThousands = score / 1000
        val lastThousands = lastLifeBonusScore / 1000
        
        if (currentThousands > lastThousands) {
            val bonusLives = currentThousands - lastThousands
            lives += bonusLives.toInt()
            lastLifeBonusScore = currentThousands * 1000
            
            android.util.Log.d("GameView", "🎉 БОНУС ЖИЗНИ! Набрано ${currentThousands * 1000} очков. Добавлено жизней: $bonusLives. Всего жизней: $lives")
            
            // Тройной звук score.wav
            playTripleScoreSound()
        }
    }
    
    /**
     * Воспроизводит тройной звук score.wav для бонуса жизни
     */
    private fun playTripleScoreSound() {
        try {
            // Первый звук
            val scorePlayer1 = MediaPlayer.create(context, R.raw.score)
            scorePlayer1?.apply {
                setOnCompletionListener { it.release() }
                start()
            }
            
            // Второй звук с задержкой 200мс
            handler.postDelayed({
                try {
                    val scorePlayer2 = MediaPlayer.create(context, R.raw.score)
                    scorePlayer2?.apply {
                        setOnCompletionListener { it.release() }
                        start()
                    }
                } catch (e: Exception) {
                    android.util.Log.e("GameView", "Ошибка воспроизведения второго звука score.wav: ${e.message}")
                }
            }, 200)
            
            // Третий звук с задержкой 400мс
            handler.postDelayed({
                try {
                    val scorePlayer3 = MediaPlayer.create(context, R.raw.score)
                    scorePlayer3?.apply {
                        setOnCompletionListener { it.release() }
                        start()
                    }
                } catch (e: Exception) {
                    android.util.Log.e("GameView", "Ошибка воспроизведения третьего звука score.wav: ${e.message}")
                }
            }, 400)
            
        } catch (e: Exception) {
            android.util.Log.e("GameView", "Ошибка воспроизведения тройного звука score.wav: ${e.message}")
        }
    }

    private fun createSpace2Background(w: Int, h: Int): Bitmap {
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.RGB_565)
        val canvas = Canvas(bitmap)
        
        // Более яркий космический градиент (фиолетово-синий)
        val spacePaint = Paint().apply {
            shader = LinearGradient(
                0f, 0f, 0f, h.toFloat(),
                Color.parseColor("#1a0f2e"), // Темно-фиолетовый
                Color.parseColor("#2a1a4a"), // Фиолетово-синий
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), spacePaint)
        
        // Рисуем больше и ярче звезд
        val starPaint = Paint()
        repeat(200) { // Больше звезд чем в первом космосе
            val brightness = (60 + Math.random() * 100).toInt() // Ярче
            starPaint.color = Color.argb(255, brightness, brightness, brightness + 20) // Слегка голубоватые
            
            val x = (Math.random() * w).toFloat()
            val y = (Math.random() * h).toFloat()
            val size = (1 + Math.random() * 4).toFloat() // Больше размер
            
            canvas.drawCircle(x, y, size, starPaint)
        }
        
        // Добавляем крупные яркие звезды
        starPaint.color = Color.parseColor("#CCCCFF") // Голубовато-белые
        repeat(15) {
            val x = (Math.random() * w).toFloat()
            val y = (Math.random() * h).toFloat()
            canvas.drawCircle(x, y, 5f, starPaint) // Крупные звезды
        }
        
        // Добавляем несколько "туманностей" (размытые пятна)
        val nebulaPaint = Paint().apply {
            color = Color.parseColor("#4a2a6a")
            alpha = 60
        }
        repeat(3) {
            val x = (Math.random() * w).toFloat()
            val y = (Math.random() * h).toFloat()
            val size = (80 + Math.random() * 120).toFloat()
            canvas.drawCircle(x, y, size, nebulaPaint)
        }
        
        return bitmap
    }

    init {
        // Загружаем настройки
        val prefs = context.getSharedPreferences(SettingsActivity.PREFS_NAME, Context.MODE_PRIVATE)
        canJumpOverGaps = prefs.getBoolean(SettingsActivity.KEY_JUMP_OVER_GAPS, false)
        useSwipeControls = prefs.getBoolean(SettingsActivity.KEY_SWIPE_CONTROLS, false)
        useStaticBackgrounds = prefs.getBoolean(SettingsActivity.KEY_BACKGROUND_TYPE, true) // По умолчанию используем PNG фоны
        
        // Загружаем скорость параллакса (от 0 до 100%, по умолчанию 30%)
        val parallaxPercent = prefs.getInt(SettingsActivity.KEY_PARALLAX_SPEED, 30)
        backgroundScrollSpeed = parallaxPercent / 100f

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
            stickerFlyIcon = tryLoadIcon(R.drawable.sticker_fly) ?: createPlaceholderIcon(Color.CYAN)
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
            stickerFlyIcon = defaultIcon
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
        // Увеличиваем размер клетки для уменьшения щелей, но не больше экрана
        cellSize = minOf(width / cols.toFloat(), (width * 0.9f) / cols.toFloat())
        leftOffset = (width - cols * cellSize) / 2f
        initializeBoard(cellSize)
        
        // Инициализируем фон после определения размеров
        initializeBackground()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        
        // Отрисовка приглушенного фона ПЕРВЫМ делом
        drawBackground(canvas)
        
        if (!::board.isInitialized) return

        // УБИРАЕМ повторное вычисление leftOffset - используем из onSizeChanged

        // Отрисовка платформ
        for (i in 0 until cols) {
            for (j in 0 until rows) {
                val y = j * cellSize + offsetY
                if (y + cellSize >= 0 && y <= height) {
                    if (board[j][i].isPlatform) {
                        val isPlayerHere = (i == playerCol && j == playerRow)
                        val bmp = if (isPlayerHere) platformBitmap else platformBitmaps[board[j][i].platformType.coerceIn(0, 2)]
                        canvas.drawBitmap(bmp, leftOffset + i * cellSize, y, null)
                        
                        // Отрисовка "STAGE END" в каждой клетке финальной области (расширенная до 14 рядов)
                        if (j in 0..13) {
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

        // Отрисовка врагов (ОТКЛЮЧЕНО в режиме FLY и автозавершении)
        if (!isFlyModeActive && !isAutoCompleteActive) {
            drawEnemies(canvas)
        }

        // Отрисовка текущего уровня и статистики только если игра активна
        if (isGameActive) {
            // Рисуем чёрный фон для строки состояния
            val statusBarHeight = 80f
            val statusBarPaint = Paint().apply {
                color = Color.BLACK
                style = Paint.Style.FILL
            }
            canvas.drawRect(0f, 0f, width.toFloat(), statusBarHeight, statusBarPaint)

            // Жёлтый жирный текст для строки состояния
            val statusPaint = Paint().apply {
                color = Color.YELLOW
                textSize = 40f
                textAlign = Paint.Align.LEFT
                isFakeBoldText = true
                isAntiAlias = true
                typeface = customTypeface
            }
            
            // Во время автозавершения показываем визуальный счетчик, иначе реальные очки
            val displayScore = if (scoreAnimationActive) visualScore else score
            
            // Разделяем на три блока с фиксированным форматированием для избежания "прыжков"
            val stageText = "STAGE: $currentLevel"
            val lifeText = "LIFE: %d".format(lives)  
            val scoreText = "SCORE: $displayScore"
            
            // Вычисляем позиции для равномерного распределения
            val textY = 60f
            val leftMargin = 20f
            val rightMargin = 20f
            val availableWidth = width - leftMargin - rightMargin
            
            // Рисуем три блока с фиксированными позициями
            canvas.drawText(stageText, leftMargin, textY, statusPaint)
            canvas.drawText(lifeText, leftMargin + availableWidth * 0.35f, textY, statusPaint)
            canvas.drawText(scoreText, leftMargin + availableWidth * 0.65f, textY, statusPaint)

            // --- ОТЛАДОЧНЫЙ ВЫВОД СКОРОСТИ ---
            val debugPaint = Paint().apply {
                color = Color.CYAN
                textSize = 36f
                textAlign = Paint.Align.LEFT
                isAntiAlias = true
            }
            canvas.drawText("speed: %.3f".format(scrollSpeed), 16f, height - 24f, debugPaint)

            // Отрисовка универсального индикатора режима длинных прыжков
            if (canJumpOverGaps || hasJumpSticker) {
                // Моргающий эффект: надпись появляется и исчезает раз в 500 мс
                val blink = ((System.currentTimeMillis() / 500) % 2 == 0L)
                if (blink) {
                    val textX = width / 2f
                    val textY = 150f
                    
                    // Сначала рисуем тень (черным цветом, смещение +2 пикселя вправо и вниз)
                    val shadowPaint = Paint().apply {
                        color = Color.BLACK
                        textSize = 48f
                        textAlign = Paint.Align.CENTER
                        isFakeBoldText = true
                        isAntiAlias = true
                        typeface = customTypeface
                    }
                    canvas.drawText("YOU HAVE SUPER-JUMP!", textX + 2f, textY + 2f, shadowPaint)
                    
                    // Затем рисуем основной текст поверх тени
                    val jumpModePaint = Paint().apply {
                        // Цвет зависит от источника: желтый для настроек, зеленый для стикера
                        color = if (hasJumpSticker) Color.GREEN else Color.YELLOW
                        textSize = 48f
                        textAlign = Paint.Align.CENTER
                        isFakeBoldText = true
                        isAntiAlias = true
                        typeface = customTypeface
                    }
                    canvas.drawText("YOU HAVE SUPER-JUMP!", textX, textY, jumpModePaint)
                }
            }
        }
        
        // Отрисовка сообщения об активном режиме левитации
        if (isFlyModeActive) {
            val flyPaint = Paint().apply {
                color = Color.CYAN
                textSize = 48f
                textAlign = Paint.Align.CENTER
                isFakeBoldText = true
                isAntiAlias = true
            }
            // УБРАНА надпись "AUTO FLYING TO FINISH" - лишняя информация
        }

        // --- 🔧 ИСПРАВЛЕНО: ПОСТОЯННЫЕ СКРОЛЛЯЩИЕСЯ НАДПИСИ ---
        if (isGameActive && !isLevelComplete) {
            // Надписи во время игры (НЕ во время завершения уровня!)
            drawStageLabels(canvas)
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
            // Надписи во время интро
            drawStageLabels(canvas)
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

        // 🎭 ОТРИСОВКА ШТОРКИ ЗАВЕРШЕНИЯ УРОВНЯ - В САМОМ КОНЦЕ, ПОВЕРХ ВСЕГО!
        if (isLevelComplete) {
            if (isCurtainActive || curtainProgress > 0f) {
                // ВЕРТИКАЛЬНАЯ ШТОРКА (сверху и снизу)
                val curtainHeight = (height / 2f) * curtainProgress
                android.util.Log.d("GameView", "🎭 РИСУЕМ ВЕРТИКАЛЬНУЮ ШТОРКУ: curtainProgress=$curtainProgress, curtainHeight=$curtainHeight")
                // Верхняя шторка
                canvas.drawRect(0f, 0f, width.toFloat(), curtainHeight, curtainPaint)
                // Нижняя шторка
                canvas.drawRect(0f, height - curtainHeight, width.toFloat(), height.toFloat(), curtainPaint)
            }
        }

        // УДАЛЕН ДУБЛИРУЮЩИЙ ВЫЗОВ drawBackground(canvas) - он был причиной проблемы!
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
        
        // Проверяем тройной тап для остановки FLY ПЕРЕД всем остальным
        if (isFlyModeActive) {
            if (tapCount == 0 || currentTime - firstTapTime > tripleTapTimeout) {
                // Первый тап или тайм-аут
                tapCount = 1
                firstTapTime = currentTime
            } else {
                tapCount++
                if (tapCount >= 3) {
                    // ТРОЙНОЙ ТАП ОБНАРУЖЕН - ОСТАНАВЛИВАЕМ FLY!
                    android.util.Log.d("GameView", "🚫 ТРОЙНОЙ ТАП В КНОПКАХ ОБНАРУЖЕН - ОСТАНАВЛИВАЕМ FLY!")
                    stopFlyMode()
                    tapCount = 0 // Сбрасываем счетчик
                    return // Блокируем дальнейшую обработку
                }
            }
        }
        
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
        
        // Обновляем фоновые эффекты
        updateBackgroundTransition()
        updateBackgroundScroll()
        
        player.update(System.currentTimeMillis())
        
        // Проверяем активацию FLY после завершения движения
        if (shouldActivateFly && !player.isMoving) {
            shouldActivateFly = false
            activateFlyMode()
        }
        
        // Обновляем стикеры и проверяем столкновения (БЛОКИРОВАНО во время автозавершения)
        if (!isAutoCompleteActive) {
            updateStickerEffects()
            checkStickerCollisions()
        }
        
        // Проверку STAGE END перенесли в конец update() после обновления позиций
        
        // Обновляем врагов (ОТКЛЮЧЕНО в режиме FLY)
        val currentTime = System.currentTimeMillis()
        val deltaTime = (currentTime - lastUpdateTime) / 1000f // Конвертируем в секунды
        lastUpdateTime = currentTime
        
        // Обновляем врагов и проверяем столкновения (ОТКЛЮЧЕНО в FLY и автозавершении)
        if (!isFlyModeActive && !isAutoCompleteActive) {
            val visibleAreaTop = -offsetY
            val visibleAreaBottom = visibleAreaTop + height
            enemyManager.update(deltaTime, width.toFloat(), currentTime, visibleAreaTop, visibleAreaBottom)
            
            // Проверка столкновения с врагами (только в обычном режиме)
            if (enemyManager.checkCollisionWithPlayer(player.x, player.y, player.size, offsetY)) {
                gameOver()
                return
            }
        }
        
        // Запрашиваем перерисовку, если игрок вращается, двигается или мертв
        if (player.isRotating || player.isMoving || player.isDead) {
            invalidate()
        }
        
        if (player.isDead) {
            return
        }

        // Проверяем завершение уровня - НО НЕ БЛОКИРУЕМ если шторка активна!
        if (isLevelComplete && !isCurtainActive) {
            if (System.currentTimeMillis() - levelCompleteTime >= levelTransitionDelay) {
                startNextLevel()
            }
            return
        }

        // Проверяем, не достигли ли мы финальной области (кроме режима левитации)
        if (!isFlyModeActive && playerRow <= finalAreaSize) {
            if (!justRespawned) {
            // Рассчитываем коэффициент замедления в зависимости от расстояния до конца
            val slowdownFactor = playerRow.toFloat() / finalAreaSize.toFloat()
                targetScrollSpeed = 1f * slowdownFactor
            } else {
                // После респауна не замедляем скролл, пока игрок не выйдет из финальной области
                targetScrollSpeed = 1f
            }
        } else if (!isFlyModeActive) {
            justRespawned = false // Как только игрок вышел из финальной области — разрешаем замедление
        }

        // Плавно изменяем скорость скроллинга (БЛОКИРОВАНО во время автозавершения)
        if (!isAutoCompleteActive && scrollSpeed != targetScrollSpeed) {
            val oldScrollSpeed = scrollSpeed
            if (scrollSpeed > targetScrollSpeed) {
                scrollSpeed = max(targetScrollSpeed, scrollSpeed - scrollDeceleration)
            } else {
                scrollSpeed = min(targetScrollSpeed, scrollSpeed + scrollDeceleration)
            }
            android.util.Log.d("GameView", "Плавное изменение скорости: $oldScrollSpeed -> $scrollSpeed (цель: $targetScrollSpeed)")
        }

        // Скроллинг уровня (БЛОКИРОВАНО во время автозавершения)
        val oldOffsetY = offsetY
        if (!isAutoCompleteActive && scrollSpeed > 0) {
            offsetY += scrollSpeed
            android.util.Log.d("GameView", "Скроллинг: offsetY = $offsetY, playerRow = $playerRow, scrollSpeed = $scrollSpeed")
            
            // Обновляем параллакс-скроллинг фона
            updateBackgroundScroll()
        }
        
        // Проверяем, пересекли ли мы границу клетки (БЛОКИРОВАНО во время автозавершения)
        if (!isAutoCompleteActive && offsetY >= cellSize) {
            offsetY -= cellSize
            android.util.Log.d("GameView", "Пересекли границу клетки! offsetY сброшен до $offsetY")
            
            if (!isFlyModeActive) {
                val oldPlayerRow = playerRow
                // При скроллинге игрок "поднимается" по уровню - playerRow уменьшается!
                playerRow--
                android.util.Log.d("GameView", "playerRow изменился: $oldPlayerRow -> $playerRow")
                
                // ОТКЛЮЧЕН старый автофиниш на строке 10 - теперь используется только STAGE END
                // if (playerRow <= 10 && !isPlayerTransferActive) {
                //     android.util.Log.d("GameView", "АВТОФИНИШ: Достигли строки 10, запускаем анимацию переноса")
                //     startPlayerTransfer()
                //     return
                // }
                
                if (playerRow < 0) {
                    // Если по какой-то причине ушли ниже 0 - Game Over
                    android.util.Log.d("GameView", "playerRow < 0, вызываем gameOver()")
                    gameOver()
                    return
                }
                // Обновляем позицию только при переходе через границу клетки
                if (!player.isMoving) {
                    updatePlayerPosition()
                }
            } else {
                // В режиме полета персонаж "поднимается" относительно уровня, но его визуальная позиция остается фиксированной
                playerRow--
                android.util.Log.d("GameView", "FLY: логическая позиция поднялась на строку $playerRow (визуально персонаж остается на месте)")
                
                // В режиме FLY НЕ корректируем flyFixedY - персонаж должен зависать на месте!
                // flyFixedY остается неизменной до момента активации автозавершения
                
                // УБИРАЕМ СТАРУЮ ЛОГИКУ АВТОФИНИША FLY - теперь используется только STAGE END
                // if (playerRow <= 10 && !isPlayerTransferActive) {
                //     isFlyModeActive = false
                //     stopFlyMusic()
                //     controlsListener?.onControlsEnableChanged(true)
                //     targetScrollSpeed = 1f // Сбрасываем скорость
                //     android.util.Log.d("GameView", "FLY АВТОФИНИШ: Достигли строки 10, запускаем анимацию переноса")
                //     startPlayerTransfer()
                //     return
                // }
            }
            
            // Убрано начисление очков за строки - теперь очки начисляются за каждую платформу
        } else if (!isAutoCompleteActive && !isCurtainActive && !isPlayerTransferActive && (offsetY - oldOffsetY).absoluteValue > 0.01f && !player.isMoving && !isFlyModeActive) {
            // Плавно обновляем Y-координату игрока при скроллинге (НЕ в режиме полета, автозавершении, анимации переноса и анимации шторки)
            val oldY = player.y
            player.y = playerRow * cellSize + offsetY + (cellSize - player.size) / 2
            android.util.Log.d("GameView", "🔧 КОРРЕКЦИЯ ПОЗИЦИИ ИГРОКА: oldY=$oldY -> newY=${player.y}, playerRow=$playerRow, offsetY=$offsetY")
        }
        
        // В режиме полета фиксируем позицию персонажа (зависание)
        if (isFlyModeActive) {
            player.x = flyFixedX
            player.y = flyFixedY
        }

        // СНАЧАЛА проверяем STAGE END - ВАЖНО делать это ДО ВСЕХ проверок смерти!
        checkStageEndPlatform()
        
        // Плавное перемещение персонажа с анимацией ходьбы (ОБЯЗАТЕЛЬНО ПЕРЕД автозавершением!)
        if (isPlayerTransferActive) {
            val elapsed = System.currentTimeMillis() - playerTransferStartTime
            val progress = min(1f, elapsed.toFloat() / playerTransferDuration)
            
            android.util.Log.d("GameView", "🎬 Плавное перемещение: progress=$progress, elapsed=${elapsed}ms, playerY=${player.y}")
            
            // Плавно перемещаем персонажа вверх
            player.y = lerp(playerStartY, playerTargetY, progress)
            
            // Обновляем анимацию ходьбы каждые 200мс для плавности
            if (elapsed > 0 && (elapsed / 200L) > ((elapsed - 16) / 200L)) {
                // Циклично меняем кадры анимации: 0 -> 1 -> 2 -> 1 -> 0...
                player.walkFrame = when (player.walkFrame) {
                    0 -> 1
                    1 -> 2
                    2 -> 1
                    else -> 1
                }
                android.util.Log.d("GameView", "🚶 Обновление анимации ходьбы, frame=${player.walkFrame}")
            }
            
            // Завершаем анимацию, когда персонаж полностью скрылся за верхней границей экрана
            if (player.y + player.size <= 0) {
                // Персонаж полностью скрылся за верхней границей - переходим к фазе анимации очков
                android.util.Log.d("GameView", "✅ ПЕРСОНАЖ СКРЫЛСЯ ЗА ВЕРХНЕЙ ГРАНИЦЕЙ! Позиция: x=${player.x}, y=${player.y}")
                android.util.Log.d("GameView", "✅ Переходим к анимации очков. FLY=$isFlyModeActive, playerRow=$playerRow, playerCol=$playerCol")
                isPlayerTransferActive = false
                isPlayerTransferCompleted = true // УСТАНАВЛИВАЕМ ФЛАГ ЗАВЕРШЕНИЯ
                player.isWalking = false
                player.isMoving = false
                // НЕ вызываем completeLevel() - переходим к фазе анимации очков
            }
            return
        }
        
        if (isAutoCompleteActive) {
            android.util.Log.d("GameView", "🔄 ВЫЗЫВАЕМ updateAutoComplete: isPlayerTransferActive=$isPlayerTransferActive, scoreAnimationActive=$scoreAnimationActive, transferCompleted=$isPlayerTransferCompleted, scoreStarted=$isScoreAnimationStarted")
            updateAutoComplete()
            return
        }

        // Проверка выхода за пределы экрана (БЛОКИРОВАНО во время автозавершения, FLY, анимации переноса и шторки)
        if (!isFlyModeActive && !isPlayerTransferActive && !isAutoCompleteActive && !isCurtainActive && (player.x < leftOffset || player.x + player.size > leftOffset + cols * cellSize ||
            player.y < 0 || player.y + player.size > height)) {
            android.util.Log.d("GameView", "Смерть от выхода за границы экрана: x=${player.x}, y=${player.y}")
            gameOver()
            return
        }

        // Проверка столкновения с платформами (БЛОКИРОВАНО во время автозавершения, FLY и шторки завершения)
        if (!isFlyModeActive && !isAutoCompleteActive && !isCurtainActive) {
            val currentCell = board.getOrNull(playerRow)?.getOrNull(playerCol)
            if (currentCell == null || !currentCell.isPlatform) {
                // Проверяем защиту от мгновенной смерти после респауна
                if (respawnProtectionFrames > 0) {
                    respawnProtectionFrames--
                    return
                }
                android.util.Log.d("GameView", "Смерть от отсутствия платформы: playerRow=$playerRow, playerCol=$playerCol, cell=$currentCell")
                gameOver()
                return
            }
        }
        
        // Старая проверка автоматического завершения больше не нужна - используем автофиниш на строке 5

        // Проверка финиша теперь выполняется ВНУТРИ логики скроллинга

        // Автозавершение уже проверено выше

        // Анимация переноса обрабатывается выше, до проверки isAutoCompleteActive

        // Анимация шторки
        if (isCurtainActive) {
            val elapsed = System.currentTimeMillis() - curtainStartTime
            curtainProgress = min(1f, elapsed.toFloat() / curtainDuration)
            android.util.Log.d("GameView", "🎭 АНИМАЦИЯ ШТОРКИ: elapsed=${elapsed}ms, progress=$curtainProgress")
            invalidate() // Принудительная перерисовка для анимации шторки
            if (curtainProgress >= 1f) {
                android.util.Log.d("GameView", "🎭 ШТОРКА ЗАВЕРШЕНА! Отключаем автозавершение и запускаем следующий уровень")
                isCurtainActive = false
                isAutoCompleteActive = false // ОТКЛЮЧАЕМ АВТОЗАВЕРШЕНИЕ ТОЛЬКО ЗДЕСЬ!
                startNextLevel()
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
                
                // Если враг движется справа налево - отзеркаливаем спрайт
                if (enemy.direction == Enemy.Direction.LEFT) {
                    canvas.save()
                    // Устанавливаем точку поворота в центре спрайта
                    val centerX = enemy.x + Enemy.SIZE / 2
                    val centerY = adjustedY + Enemy.SIZE / 2
                    canvas.scale(-1f, 1f, centerX, centerY) // Отзеркаливаем по горизонтали
                    canvas.drawBitmap(
                        currentSprite,
                        enemy.x + spriteOffset,
                        adjustedY + spriteOffset,
                        null
                    )
                    canvas.restore()
                } else {
                    // Обычная отрисовка для врагов, движущихся слева направо
                    canvas.drawBitmap(
                        currentSprite,
                        enemy.x + spriteOffset,
                        adjustedY + spriteOffset,
                        null
                    )
                }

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

    // 🏷️ Отрисовка надписей STAGE и GOOD LUCK
    private fun drawStageLabels(canvas: Canvas) {
        // 🎯 ИЗМЕНЕНО: Привязываем к концу текущего уровня вместо всего игрового поля
        val actualEndRow = findActualEndRow() // Находим реальную последнюю строку с платформами
        val bottomY = actualEndRow * cellSize + offsetY + cellSize + 120f // +20 пикселей ниже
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
        canvas.drawText("GooD LUCK!", width / 2f, bottomY + 136f, luckPaint) // Опущено на 80 пикселей ниже (56 + 80 = 136)
    }

    // 🔍 Находит реальную последнюю строку с платформами в текущем уровне
    private fun findActualEndRow(): Int {
        for (row in rows - 1 downTo 0) {
            for (col in 0 until cols) {
                if (board[row][col].isPlatform) {
                    return row
                }
            }
        }
        return rows - 1 // Если ничего не найдено, возвращаем максимум
    }

    private fun gameOver() {
        android.util.Log.d("GameView", "🔥 GAME OVER вызван! FLY=$isFlyModeActive, playerRow=$playerRow, playerCol=$playerCol, autoComplete=$isAutoCompleteActive")
        if (!player.isDead) {
            // 🎮 СКРЫВАЕМ КНОПКИ УПРАВЛЕНИЯ при смерти!
            controlsListener?.onControlsEnableChanged(false)
            
            // Останавливаем режим левитации при смерти
            if (isFlyModeActive) {
                isFlyModeActive = false
                stopFlyMusic()
                // Управление уже отключено в начале gameOver, не возвращаем
                targetScrollSpeed = 1f
                android.util.Log.d("GameView", "Режим левитации отключен - игрок умер")
            }
            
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
        
        // 🏗️ Создаем 5 безопасных платформ ДО места смерти
        val safeStartRow = maxOf(0, safeRow - 5) // 5 строк безопасности перед местом смерти
        
        // 🧹 УДАЛЯЕМ ВСЕ СТАРЫЕ ПЛАТФОРМЫ НИЖЕ безопасной зоны
        for (lineRow in safeRow until rows) {
            for (col in 0 until cols) {
                board[lineRow][col] = Cell(false, lineRow * cellSize) // Пустые клетки
            }
        }
        
        // Создаем 5 полных строк платформ перед местом смерти
        for (lineRow in safeStartRow until safeRow) {
            for (col in 0 until cols) {
                board[lineRow][col] = Cell(true, lineRow * cellSize, platformType = 0) // Обычные платформы
            }
        }
        
        // 📍 Устанавливаем игрока на последней из 5 безопасных платформ
        playerRow = safeRow - 1 // На последней безопасной строке перед местом смерти
        playerCol = cols / 2
        offsetY = (height / 2f) - (playerRow * cellSize) // Центрируем на игроке
        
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
        lastLifeBonusScore = 0 // Сбрасываем счётчик бонусных жизней
        // minReachedRow удалена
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
        lastLifeBonusScore = 0 // Сбрасываем счётчик бонусных жизней
        // minReachedRow удалена
        isGameOver = false
        lives = 3
        currentLevel = 1
        isLevelComplete = false
        respawnProtectionFrames = 0 // Сбрасываем защиту
        player = Player(0f, 0f)
        // 👻 СКРЫВАЕМ игрока до правильного позиционирования!
        isPlayerVisible = false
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
        
        // ПОЛНАЯ ОЧИСТКА режима полета
        if (isFlyModeActive) {
            isFlyModeActive = false
            stopFlyMusic()
            android.util.Log.d("GameView", "FLY режим принудительно отключен при сбросе игры")
        }
        hasFlyGenerated = false
        shouldActivateFly = false
        
        // Сбрасываем все флаги анимаций
        isPlayerTransferActive = false
        isCurtainActive = false
        curtainProgress = 0f
        
        // 🎮 Сбрасываем экран GAME OVER
        isGameOverScreenActive = false
        gameOverSoundPlayed = false
        gameOverPlayer?.release()
        gameOverPlayer = null
        
        // Сбрасываем автозавершение через STAGE END
        isAutoCompleteActive = false
        scoreAnimationActive = false // Сбрасываем анимацию очков
        visualScore = score // Синхронизируем визуальный счетчик
        scorePlayer?.release()
        scorePlayer = null
        
        initializeBoard(cellSize)
        
        // Сбрасываем фон на первый уровень
        if (width > 0 && height > 0) {
            initializeBackground()
        }
        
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
        
        // ПОЛНАЯ ОЧИСТКА всех состояний перед стартом
        stopAllSounds() // Останавливаем ВСЕ звуки
        
        // ПОЛНАЯ ОЧИСТКА режима полета
        if (isFlyModeActive) {
            isFlyModeActive = false
            stopFlyMusic()
            android.util.Log.d("GameView", "FLY режим принудительно отключен в startGameIntro")
        }
        hasFlyGenerated = false
        shouldActivateFly = false
        
        // Очищаем все активные эффекты стикеров
        activeStickerEffects.clear()
        hasJumpSticker = false
        jumpStickerMessageStartTime = 0L
        
        // Сбрасываем все флаги анимаций
        isPlayerTransferActive = false
        isCurtainActive = false
        curtainProgress = 0f
        
        // Сбрасываем автозавершение через STAGE END
        isAutoCompleteActive = false
        scoreAnimationActive = false // Сбрасываем анимацию очков
        visualScore = 0 // Сбрасываем визуальный счетчик
        scorePlayer?.release()
        scorePlayer = null
        
        // Сбрасываем состояние игры
        score = 0
        lastLifeBonusScore = 0 // Сбрасываем счётчик бонусных жизней
        // minReachedRow удалена
        isGameOver = false
        isGameActive = false // Активируем только после интро
        // 👻 СКРЫВАЕМ игрока до создания и позиционирования!
        isPlayerVisible = false
        playerRow = rows - 1
        playerCol = cols / 2
        offsetY = (height / 2f) - (playerRow * cellSize)
        scrollSpeed = 0f // Отключаем скролл на время интро
        targetScrollSpeed = 1f // Устанавливаем нормальную целевую скорость
        isDeathCurtainActive = false
        deathCurtainProgress = 0f
        justRespawned = false
        // Генерируем уровень только сейчас!
        initializeBoard(cellSize)
        
        // Инициализируем фон для нового старта
        if (width > 0 && height > 0) {
            initializeBackground()
        }
        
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
            
            // 👻 ПОКАЗЫВАЕМ игрока ТОЛЬКО после создания и позиционирования!
            isPlayerVisible = true
            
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
        if (isProcessingTap || isGameOver || player.isMoving || isFlyModeActive || isAutoCompleteActive) return // Блокируем в режиме полета и автозавершения
        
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
        if (isProcessingTap || isGameOver || player.isMoving || isFlyModeActive || isAutoCompleteActive) return // Блокируем в режиме полета и автозавершения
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
            // Режим свободного прыжка - сначала проверяем обычный прыжок на 2 клетки
            val normalJumpRow = playerRow + rowDelta * 2
            val normalJumpCol = playerCol + colDelta * 2
            
            if (normalJumpRow in 0 until rows && normalJumpCol in 0 until cols && 
                board[normalJumpRow][normalJumpCol].isPlatform) {
                // Обычный прыжок на 2 клетки возможен
                targetRow = normalJumpRow
                targetCol = normalJumpCol
                android.util.Log.d("GameView", "Режим длинных прыжков: выполняем обычный прыжок на 2 клетки")
            } else {
                // Ищем первую платформу дальше 2 клеток
                var searchRow = playerRow + rowDelta * 3 // Начинаем с 3-й клетки
                var searchCol = playerCol + colDelta * 3
                while (searchRow in 0 until rows && searchCol in 0 until cols) {
                    if (board[searchRow][searchCol].isPlatform) {
                        targetRow = searchRow
                        targetCol = searchCol
                        android.util.Log.d("GameView", "Режим длинных прыжков: найдена платформа на расстоянии ${kotlin.math.abs(targetRow - playerRow) + kotlin.math.abs(targetCol - playerCol)} клеток")
                        break
                    }
                    searchRow += rowDelta
                    searchCol += colDelta
                }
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
            
            // --- Звук прыжка (обычный или длинный в зависимости от дистанции) ---
            try {
                if (jumpDistance > 2) {
                    // Длинный прыжок - используем jump_long.wav
                    jumpLongPlayer?.release()
                    jumpLongPlayer = MediaPlayer.create(context, R.raw.jump_long)
                    jumpLongPlayer?.start()
                    android.util.Log.d("GameView", "Воспроизведен звук длинного прыжка (дистанция: $jumpDistance)")
                } else {
                    // Обычный прыжок - используем jump.wav
                    jumpPlayer?.release()
                    jumpPlayer = MediaPlayer.create(context, R.raw.jump)
                    jumpPlayer?.start()
                    android.util.Log.d("GameView", "Воспроизведен звук обычного прыжка (дистанция: $jumpDistance)")
                }
            } catch (e: Exception) {
                android.util.Log.e("GameView", "Ошибка воспроизведения звука прыжка: ${e.message}")
            }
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
                    // Финальная область (строки 0-13) - все клетки заполнены фиолетовыми платформами БЕЗ дыр
                    row in 0..13 -> Cell(true, row * cellSize, isFinalPlatform = true, platformType = 0)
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
            // Очищаем предыдущую генерацию, НЕ ТРОГАЯ финальную область (строки 0-13)
            for (row in 14 until rows) {
                for (col in 0 until cols) {
                    board[row][col] = Cell(false, row * cellSize, platformType = 0)
                }
            }

            // Генерируем платформы, начиная ПОСЛЕ финальной области
            for (row in 14 until rows) {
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
        // Создаем простой проходимый уровень с лестницей платформ (НЕ ТРОГАЯ финальную область 0-13)
        for (row in 14 until rows) {
            for (col in 0 until cols) {
                // Создаем платформы в виде лестницы
                if (col >= (row - 14) && col < (row - 14) + 3) {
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
         val stickerChance = 25 // 25% шанс появления стикера на платформе
         var flyGenerated = false // Флаг для отслеживания генерации FLY стикера
         var extraLifeCount = 0 // Счетчик сгенерированных стикеров EXTRA_LIFE
         val maxExtraLifeStickers = 2 // Максимальное количество стикеров EXTRA_LIFE на уровне
         
         // Генерируем стикеры только на обычных платформах (не в финальной области)
         for (row in 5 until rows - 5) { // Избегаем начало (5 строк) и конец уровня (5 строк)
             for (col in 0 until cols) {
                 val cell = board[row][col]
                 if (cell.isPlatform && !cell.isFinalPlatform && (0..99).random() < stickerChance) {
                     // FLY стикер может появиться только в первой половине уровня (строки 75-145)
                     val isFirstHalf = row >= 75
                     
                     // Выбираем тип стикера с учетом ограничений
                     var stickerType = if (flyGenerated || !isFirstHalf) {
                         Sticker.StickerType.getRandomTypeExcludingFly()
                     } else {
                         Sticker.StickerType.getRandomType()
                     }
                     
                     // Проверяем ограничение на EXTRA_LIFE стикеры
                     if (stickerType == Sticker.StickerType.EXTRA_LIFE && extraLifeCount >= maxExtraLifeStickers) {
                         // Заменяем EXTRA_LIFE на BONUS если лимит достигнут
                         stickerType = Sticker.StickerType.BONUS
                         android.util.Log.d("GameView", "EXTRA_LIFE заменен на BONUS - достигнут лимит $maxExtraLifeStickers стикеров LIFE на уровне")
                     }
                     
                     // Отмечаем если сгенерирован FLY стикер
                     if (stickerType == Sticker.StickerType.FLY) {
                         flyGenerated = true
                         android.util.Log.d("GameView", "✈️ Сгенерирован стикер FLY на уровне $currentLevel в позиции [$row, $col] (строки 75-145, первая половина)")
                     }
                     
                     // Считаем количество EXTRA_LIFE стикеров
                     if (stickerType == Sticker.StickerType.EXTRA_LIFE) {
                         extraLifeCount++
                         android.util.Log.d("GameView", "Сгенерирован EXTRA_LIFE стикер #$extraLifeCount на уровне $currentLevel в позиции [$row, $col]")
                     }
                     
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
         val centerX = platformX + cellSize / 2f // Центр платформы по X
         val centerY = platformY + cellSize / 2f // Центр платформы по Y
         
         // Размер стикера - 60% от размера клетки
         val stickerSize = cellSize * 0.6f
         
         // Настройки для текста (fallback и подписи)
         val iconPaint = Paint().apply {
             color = Color.BLACK
             style = Paint.Style.FILL
             textAlign = Paint.Align.CENTER
             isAntiAlias = true
             isFakeBoldText = true
             textSize = stickerSize * 0.85f // Увеличено с 0.75f до 0.85f
         }
         
         val labelPaint = Paint().apply {
             color = Color.BLACK
             style = Paint.Style.FILL
             textAlign = Paint.Align.CENTER
             isAntiAlias = true
             isFakeBoldText = false
             textSize = cellSize * 0.15f // Увеличено с 0.12f до 0.15f
             typeface = customTypeface
         }
         
         // Позиции для иконки и текста
         val iconY = centerY - cellSize * 0.08f // Иконка чуть выше центра (уменьшил смещение)
         val labelY = centerY + cellSize * 0.18f + 35f // Подпись ниже иконки + 35 пикселей
         
         // Функция для отрисовки PNG иконки или fallback на текст
         fun drawIconOrFallback(icon: Bitmap?, fallbackText: String, label: String) {
             if (::stickerScoreIcon.isInitialized && icon != null) {
                 // Отрисовка PNG иконки (максимальный размер 1f)
                 val iconSize = stickerSize * 1f // Было 0.95f, стало 1f (максимум)
                 val iconLeft = centerX - iconSize / 2
                 val iconTop = iconY - iconSize / 2 // Убрал лишний сдвиг
                 
                 val destRect = RectF(iconLeft, iconTop, iconLeft + iconSize, iconTop + iconSize)
                 canvas.drawBitmap(icon, null, destRect, null)
             } else {
                 // Fallback на текстовый символ (максимальный размер)
                 canvas.drawText(fallbackText, centerX, iconY, iconPaint)
             }
             // Всегда рисуем подпись (размер не меняем)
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
             Sticker.StickerType.FLY -> {
                 drawIconOrFallback(stickerFlyIcon, "✈", "FLY")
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
                 // Воспроизводим звук подбора стикера
                 playStickerSound()
                 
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
      * Проверяет наступание на финальную платформу STAGE END
      */
     private fun checkStageEndPlatform() {
         if (isAutoCompleteActive || isCurtainActive || isLevelComplete) return // Уже активно автозавершение, анимация шторки или уровень завершен
         
         // В FLY режиме определяем текущую клетку по визуальной позиции
         val checkRow: Int
         val checkCol: Int
         
         if (isFlyModeActive) {
             // В FLY режиме определяем клетку под центром персонажа
             val playerCenterX = player.x + player.size / 2
             val playerCenterY = player.y + player.size / 2
             checkRow = ((playerCenterY - offsetY) / cellSize).toInt()
             checkCol = ((playerCenterX - leftOffset) / cellSize).toInt()
             android.util.Log.d("GameView", "FLY позиция: player.x=${player.x}, player.y=${player.y}, center=($playerCenterX, $playerCenterY)")
         } else {
             // В обычном режиме используем логическую позицию
             checkRow = playerRow
             checkCol = playerCol
         }
         
         // Проверяем валидность координат
         if (checkRow < 0 || checkRow >= rows || checkCol < 0 || checkCol >= cols) {
             android.util.Log.d("GameView", "STAGE END: координаты вне границ - checkRow=$checkRow, checkCol=$checkCol")
             return
         }
         
         val currentCell = board.getOrNull(checkRow)?.getOrNull(checkCol)
         android.util.Log.d("GameView", "Проверка STAGE END: checkRow=$checkRow, checkCol=$checkCol, isFinalPlatform=${currentCell?.isFinalPlatform}, FLY=$isFlyModeActive")
         
         if (currentCell?.isFinalPlatform == true) {
             android.util.Log.d("GameView", "🎯 ОБНАРУЖЕНА STAGE END ПЛАТФОРМА! Запускаем автозавершение")
             // Персонаж наступил на платформу STAGE END
             
             // Если активен FLY режим - отключаем его
             if (isFlyModeActive) {
                 isFlyModeActive = false
                 stopFlyMusic()
                 // НЕ ВКЛЮЧАЕМ кнопки принудительно - автокомплит сам отключит управление
                 targetScrollSpeed = 1f
                 android.util.Log.d("GameView", "FLY режим отключен при достижении STAGE END")
             }
             
             // Запускаем автоматическое завершение уровня
             startAutoComplete()
         }
     }

     /**
      * Применяет эффект стикера к игре
      */
     private fun applyStickerEffect(effect: com.example.myappy2.model.StickerEffect) {
         // Изменение очков
         if (effect.scoreChange != 0) {
             score = maxOf(0, score + effect.scoreChange)
             checkScoreLifeBonus() // Проверяем бонус жизни за тысячи очков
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
         
         // Активация режима левитации - активируем сразу после подбора стикера
         if (effect.enableFlyMode) {
             // Ждем завершения текущего движения, затем активируем FLY
             if (!player.isMoving) {
                 // Персонаж уже стоит на месте - активируем FLY немедленно
                 activateFlyMode()
             } else {
                 // Персонаж еще движется - установим флаг для активации после остановки
                 shouldActivateFly = true
             }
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
      * Активирует режим левитации
      */
     private fun activateFlyMode() {
         isFlyModeActive = true
         flyStartTime = System.currentTimeMillis()
         
         // Фиксируем текущую позицию персонажа для зависания
         flyFixedX = player.x
         flyFixedY = player.y
         
         // Отключаем управление
         controlsListener?.onControlsEnableChanged(false)
         
         // Поворачиваем персонажа лицом вверх
         player.direction = Player.Direction.UP
         player.targetRotation = 0f
         player.currentRotation = 0f
         player.isMoving = false // Останавливаем любое движение
         player.isWalking = false
         
         android.util.Log.d("GameView", "Активирован стикер FLY - зависание на позиции ($flyFixedX, $flyFixedY)!")
         startFlyMusic()
     }

     /**
      * Останавливает режим левитации (по тройному тапу)
      */
     private fun stopFlyMode() {
         if (!isFlyModeActive) return
         
         android.util.Log.d("GameView", "🚫 ОСТАНОВКА FLY РЕЖИМА! Ищем ближайшую платформу для приземления")
         
         // Определяем текущую позицию игрока в сетке
         val currentCol = ((player.x - leftOffset) / cellSize).toInt().coerceIn(0, cols - 1)
         val currentRow = ((player.y - offsetY) / cellSize).toInt()
         
         android.util.Log.d("GameView", "🎯 Текущая позиция: col=$currentCol, row=$currentRow, playerX=${player.x}, playerY=${player.y}")
         
         // Ищем ближайшую платформу ВНИЗ от текущей позиции
         var targetRow = currentRow
         var foundPlatform = false
         
         // Ищем платформу в той же колонке, начиная с текущей строки и идя вниз
         for (row in currentRow until rows) {
             val cell = board.getOrNull(row)?.getOrNull(currentCol)
             if (cell?.isPlatform == true) {
                 targetRow = row
                 foundPlatform = true
                 android.util.Log.d("GameView", "🎯 НАЙДЕНА ПЛАТФОРМА НА СТРОКЕ $row в колонке $currentCol")
                 break
             }
         }
         
         // Если в той же колонке нет платформы, ищем в соседних колонках
         if (!foundPlatform) {
             android.util.Log.d("GameView", "🔍 В колонке $currentCol нет платформ, ищем в соседних...")
             
             for (searchRadius in 1..2) { // Ищем в радиусе 2 колонки
                 val searchCols = listOf(currentCol - searchRadius, currentCol + searchRadius).filter { it in 0 until cols }
                 
                 for (searchCol in searchCols) {
                     for (row in currentRow until rows) {
                         val cell = board.getOrNull(row)?.getOrNull(searchCol)
                         if (cell?.isPlatform == true) {
                             targetRow = row
                             foundPlatform = true
                             android.util.Log.d("GameView", "🎯 НАЙДЕНА ПЛАТФОРМА НА СТРОКЕ $row в колонке $searchCol (радиус $searchRadius)")
                             // Обновляем целевую колонку
                             playerCol = searchCol
                             break
                         }
                     }
                     if (foundPlatform) break
                 }
                 if (foundPlatform) break
             }
         } else {
             playerCol = currentCol // Остаемся в той же колонке
         }
         
         // Если всё равно не нашли платформу, ставим на последнюю строку (безопасная зона)
         if (!foundPlatform) {
             android.util.Log.d("GameView", "⚠️ НЕ НАЙДЕНО ПЛАТФОРМ! Устанавливаем на последнюю строку как запасной вариант")
             targetRow = rows - 1
             playerCol = currentCol.coerceIn(0, cols - 1)
         }
         
         // Устанавливаем новую позицию игрока
         playerRow = targetRow
         android.util.Log.d("GameView", "🎯 ПРИЗЕМЛЕНИЕ: playerRow=$playerRow, playerCol=$playerCol")
         
         // Отключаем режим полета
         isFlyModeActive = false
         
         // Останавливаем музыку полета
         stopFlyMusic()
         
         // Восстанавливаем обычную скорость скроллинга
         targetScrollSpeed = 1f
         
         // Пересчитываем позицию игрока согласно новой строке/колонке
         updatePlayerPosition()
         
         // Восстанавливаем управление (учитываем настройку свайпов)
         if (!useSwipeControls) {
             controlsListener?.onControlsEnableChanged(true)
         } else {
             controlsListener?.onControlsEnableChanged(false) // В свайп-режиме кнопки отключены
         }
         
         // Сбрасываем состояние движения
         player.isMoving = false
         player.isWalking = false
         
         android.util.Log.d("GameView", "✅ FLY ОСТАНОВЛЕН! Игрок приземлился на позицию ($playerCol, $playerRow) координаты (${player.x}, ${player.y})")
     }

     /**
      * Запускает музыку полета
      */
     private fun startFlyMusic() {
         try {
             // Останавливаем предыдущую музыку полета
             stopFlyMusic()
             
             flyMusicPlayer = MediaPlayer.create(context, R.raw.fly)
             flyMusicPlayer?.apply {
                 isLooping = true // Зацикливаем музыку до конца уровня
                 start()
                 android.util.Log.d("GameView", "Музыка полета запущена")
             }
         } catch (e: Exception) {
             android.util.Log.e("GameView", "Ошибка запуска музыки полета: ${e.message}")
         }
     }
     
     /**
      * Останавливает музыку полета
      */
     private fun stopFlyMusic() {
         try {
             flyMusicPlayer?.apply {
                 if (isPlaying) {
                     stop()
                 }
                 release()
             }
             flyMusicPlayer = null
             android.util.Log.d("GameView", "Музыка полета остановлена")
         } catch (e: Exception) {
             android.util.Log.e("GameView", "Ошибка остановки музыки полета: ${e.message}")
         }
     }
     
     /**
      * Запускает автоматическое завершение уровня через STAGE END
      */
     private fun startAutoComplete() {
         isAutoCompleteActive = true
         autoCompleteStartTime = System.currentTimeMillis()
         autoWalkStartTime = System.currentTimeMillis()
         
         // ПОЛНАЯ БЛОКИРОВКА игрового процесса во время автозавершения
         controlsListener?.onControlsEnableChanged(false)
         
         // ОСТАНАВЛИВАЕМ СКРОЛЛИНГ во время автозавершения
         targetScrollSpeed = 0f
         scrollSpeed = 0f
         android.util.Log.d("GameView", "АВТОЗАВЕРШЕНИЕ: Скроллинг остановлен")
         
         // Останавливаем и удаляем всех врагов
         enemyManager.clear()
         android.util.Log.d("GameView", "АВТОЗАВЕРШЕНИЕ: Все враги удалены")
         
         // УБЕЖДАЕМСЯ что персонаж ВИДИМ и НЕ двигается
         player.isMoving = false
         player.isWalking = false
         isPlayerVisible = true
         android.util.Log.d("GameView", "АВТОЗАВЕРШЕНИЕ: Персонаж зафиксирован на позиции (${player.x}, ${player.y})")
         
         // Поворачиваем персонажа вверх и начинаем автоматическую ходьбу
         player.direction = Player.Direction.UP
         player.targetRotation = 0f
         player.currentRotation = 0f
         
         android.util.Log.d("GameView", "Начато автоматическое завершение уровня через STAGE END. Игровой процесс заблокирован.")
     }

     /**
      * Обновляет автоматическое завершение уровня
      */
     private fun updateAutoComplete() {
         // БЛОКИРУЕМ повторное выполнение после завершения
         if (isAutoCompleteFinished) {
             android.util.Log.d("GameView", "🔄 updateAutoComplete ЗАБЛОКИРОВАН: уже завершен")
             return
         }
         
         val currentTime = System.currentTimeMillis()
         val autoWalkElapsed = currentTime - autoWalkStartTime
         
         android.util.Log.d("GameView", "🔄 updateAutoComplete НАЧАЛО: elapsed=${autoWalkElapsed}ms, scoreAnimation=$scoreAnimationActive, playerTransfer=$isPlayerTransferActive, transferCompleted=$isPlayerTransferCompleted, scoreStarted=$isScoreAnimationStarted")
         
         // ФАЗА 2-3 ОБЪЕДИНЕННАЯ: Плавное перемещение с анимацией ходьбы за верхнюю границу (3 секунды)
         if (!isPlayerTransferActive && !isPlayerTransferCompleted) {
             android.util.Log.d("GameView", "📍 ФАЗА 2-3: Запускаем плавное перемещение вверх с анимацией ходьбы")
             startPlayerTransfer()
             return
         }
         
         // ФАЗА 4: Анимация переноса завершена, запускаем анимацию очков (ТОЛЬКО ОДИН РАЗ)
         if (isPlayerTransferCompleted && !isScoreAnimationStarted) {
             android.util.Log.d("GameView", "📍 ФАЗА 4: Запускаем анимацию очков")
             // Запускаем визуальное прибавление 250 очков
             initialScore = score // Фиксируем начальную сумму
             targetScore = score + 250 // Целевой счёт (показываем как будет после бонуса)
             visualScore = score // Инициализируем визуальный счетчик текущими очками
             scoreAnimationActive = true
             isScoreAnimationStarted = true // ОТМЕЧАЕМ ЧТО АНИМАЦИЯ УЖЕ ЗАПУЩЕНА
             scoreAnimationStartTime = System.currentTimeMillis()
             
             android.util.Log.d("GameView", "Начинаем визуальную анимацию очков: $initialScore → $targetScore (НЕ меняем реальный счет)")
             return
         }
         
         // ФАЗА 4 продолжение: Обновляем анимацию очков
         if (scoreAnimationActive) {
             android.util.Log.d("GameView", "📍 ФАЗА 4: Обновляем анимацию очков (visualScore=$visualScore, target=$targetScore)")
             updateScoreAnimation()
             return
         }
         
                 // ФАЗА 5: Все анимации завершены, запускаем переход к следующему уровню
        if (isScoreAnimationStarted && !scoreAnimationActive) {
            android.util.Log.d("GameView", "📍 ФАЗА 5: Анимации завершены, запускаем completeLevel() и ОТКЛЮЧАЕМ updateAutoComplete")
            isPlayerTransferCompleted = false
            isScoreAnimationStarted = false
            isAutoCompleteActive = false // ОТКЛЮЧАЕМ updateAutoComplete - шторка будет управляться отдельно
            isAutoCompleteFinished = true // НА ВСЯКИЙ СЛУЧАЙ
            completeLevel()
            invalidate() // Принудительная перерисовка после завершения анимаций
            return
        }
     }
     
     /**
      * Обновляет анимацию прибавления очков
      */
     private fun updateScoreAnimation() {
         val currentTime = System.currentTimeMillis()
         val elapsed = currentTime - scoreAnimationStartTime
         
         android.util.Log.d("GameView", "🎯 updateScoreAnimation: elapsed=${elapsed}ms, visualScore=$visualScore, target=$targetScore")
         
         // Проверяем, достигли ли мы цели
         if (visualScore >= targetScore) {
             // Анимация завершена
             scoreAnimationActive = false
             visualScore = targetScore // Убеждаемся что визуальный счёт точный
             android.util.Log.d("GameView", "✅ Анимация прибавления очков ЗАВЕРШЕНА! scoreAnimationActive=false")
             android.util.Log.d("GameView", "✅ СОСТОЯНИЕ ПЕРЕХОДА К ФАЗЕ 5: isScoreAnimationStarted=$isScoreAnimationStarted, scoreAnimationActive=$scoreAnimationActive")
             return
         }
         
         // УПРОЩЕННАЯ ЛОГИКА: прибавляем очки каждые 50мс для быстрой анимации
         if (elapsed > 0 && elapsed % 50 < 16) { // Каждые 50мс (16мс это примерно один фрейм)
             visualScore += minOf(10, targetScore - visualScore) // Прибавляем по 10 очков для быстроты
             android.util.Log.d("GameView", "💰 Прибавляем очки: visualScore теперь $visualScore (цель: $targetScore)")
             
             // Воспроизводим звук score.wav БЕЗ остановки предыдущего
             try {
                 val newScorePlayer = MediaPlayer.create(context, R.raw.score)
                 newScorePlayer?.apply {
                     setOnCompletionListener { it.release() } // Освобождаем после завершения
                     start()
                 }
             } catch (e: Exception) {
                 android.util.Log.e("GameView", "Ошибка воспроизведения звука score: ${e.message}")
             }
         }
     }



     /**
      * Запускает плавное перемещение персонажа вверх с анимацией ходьбы (3 секунды)
      */
     private fun startPlayerTransfer() {
         android.util.Log.d("GameView", "🚀 ЗАПУСК ПЛАВНОГО ПЕРЕМЕЩЕНИЯ С АНИМАЦИЕЙ ХОДЬБЫ")
         isPlayerTransferActive = true
         playerTransferStartTime = System.currentTimeMillis()
         playerStartY = player.y
         playerTargetY = -player.size // За верхней границей экрана
         
         // Включаем анимацию ходьбы
         player.isWalking = true
         player.isMoving = true
         
         // ВОЗОБНОВЛЯЕМ СКРОЛЛИНГ для анимации переноса
         targetScrollSpeed = 1f
         scrollSpeed = 1f
         android.util.Log.d("GameView", "Плавное перемещение: скроллинг возобновлен, анимация ходьбы включена")
         
         android.util.Log.d("GameView", "Начинаем плавное перемещение персонажа: ${playerStartY} -> ${playerTargetY} за 3 секунды")
     }
     
     /**
      * Воспроизводит звук подбора стикера
      */
     private fun playStickerSound() {
         try {
             stickerPlayer?.release()
             stickerPlayer = MediaPlayer.create(context, R.raw.sticker)
             stickerPlayer?.start()
             android.util.Log.d("GameView", "Звук стикера воспроизведен")
         } catch (e: Exception) {
             android.util.Log.e("GameView", "Ошибка воспроизведения звука стикера: ${e.message}")
         }
     }

     /**
      * Обновляет активные эффекты стикеров
      */
     private fun updateStickerEffects() {
         val currentTime = System.currentTimeMillis()
         activeStickerEffects.removeAll { it.endTime <= currentTime }
         
         // Базовая скорость
         var baseSpeed = 1f
         
         // В режиме полета увеличиваем базовую скорость в 5 раз
         if (isFlyModeActive) {
             baseSpeed = flyScrollSpeedMultiplier
         }
         
         // Применяем активные эффекты стикеров к скорости скроллинга
         var totalSpeedMultiplier = 1.0f
         for (effect in activeStickerEffects) {
             totalSpeedMultiplier *= effect.speedMultiplier
         }
         
         // Применяем к целевой скорости
         val newTargetSpeed = baseSpeed * totalSpeedMultiplier
         android.util.Log.d("GameView", "updateStickerEffects: устанавливаем targetScrollSpeed = $newTargetSpeed")
         targetScrollSpeed = newTargetSpeed
     }

     private fun updatePlayerPosition() {
        // Проверяем инициализацию доски
        if (!::board.isInitialized) {
            android.util.Log.w("GameView", "updatePlayerPosition: доска не инициализирована")
            return
        }
        
        // Проверяем безопасность позиции
        if (playerRow < 0 || playerRow >= rows || playerCol < 0 || playerCol >= cols) {
            android.util.Log.w("GameView", "updatePlayerPosition: позиция вне границ ($playerCol, $playerRow)")
            // Возвращаем на безопасную позицию
            playerRow = minOf(maxOf(0, playerRow), rows - 1)
            playerCol = minOf(maxOf(0, playerCol), cols - 1)
        }
        
        // Проверяем наличие платформы
        if (!board[playerRow][playerCol].isPlatform) {
            // Если позиция небезопасна, ищем ближайшую безопасную позицию
            var safeRow = playerRow
            var safeCol = playerCol
            
            // Ищем платформу в радиусе 3 клеток
            var found = false
            for (rowOffset in -3..3) {
                for (colOffset in -3..3) {
                    val testRow = playerRow + rowOffset
                    val testCol = playerCol + colOffset
                    if (testRow in 0 until rows && testCol in 0 until cols && 
                        board[testRow][testCol].isPlatform) {
                        safeRow = testRow
                        safeCol = testCol
                        found = true
                        break
                    }
                }
                if (found) break
            }
            
            if (found) {
                playerRow = safeRow
                playerCol = safeCol
                android.util.Log.d("GameView", "Игрок перемещен на безопасную позицию ($safeCol, $safeRow)")
            } else {
                android.util.Log.e("GameView", "Не найдена безопасная позиция для игрока!")
                return
            }
        }
        
        // Убрано начисление очков за строки - теперь очки начисляются за каждую платформу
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
            // Фиксируем платформу под игроком как фиолетовую и начисляем очки
            if (board[playerRow][playerCol].isPlatform && board[playerRow][playerCol].platformType != 0) {
                board[playerRow][playerCol] = board[playerRow][playerCol].copy(platformType = 0)
                score += 1 // Начисляем 1 очко за каждую закрашенную платформу
                android.util.Log.d("GameView", "💎 Платформа закрашена! Очки: +1, общий счёт: $score")
                checkScoreLifeBonus() // Проверяем бонус жизни за тысячи очков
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
                // Проверяем тройной тап для остановки FLY ПЕРЕД всем остальным
                if (event.action == MotionEvent.ACTION_DOWN) {
                    val currentTime = System.currentTimeMillis()
                    
                    // Логика тройного тапа для остановки FLY
                    if (isFlyModeActive) {
                        if (tapCount == 0 || currentTime - firstTapTime > tripleTapTimeout) {
                            // Первый тап или тайм-аут
                            tapCount = 1
                            firstTapTime = currentTime
                        } else {
                            tapCount++
                            if (tapCount >= 3) {
                                // ТРОЙНОЙ ТАП ОБНАРУЖЕН - ОСТАНАВЛИВАЕМ FLY!
                                android.util.Log.d("GameView", "🚫 ТРОЙНОЙ ТАП ОБНАРУЖЕН - ОСТАНАВЛИВАЕМ FLY!")
                                stopFlyMode()
                                tapCount = 0 // Сбрасываем счетчик
                                return true // Блокируем дальнейшую обработку
                            }
                        }
                    }
                    
                    // Проверяем дабл-тап для прыжка ПЕРЕД обработкой свайпов (только если не в FLY)
                    if (!isFlyModeActive) {
                        android.util.Log.d("GameView", "ACTION_DOWN, время с последнего тапа: ${currentTime - lastTapTimeForJump}ms")
                        
                        if (currentTime - lastTapTimeForJump < doubleTapTimeout && lastTapTimeForJump > 0) {
                            // Дабл-тап обнаружен - прыгаем!
                            android.util.Log.d("GameView", "ДАБЛ-ТАП ОБНАРУЖЕН - ПРЫЖОК!")
                            handleJumpButton()
                            lastTapTimeForJump = 0L // Сбрасываем
                            return true // НЕ передаем в SwipeDetector при дабл-тапе
                        } else {
                            lastTapTimeForJump = currentTime
                            android.util.Log.d("GameView", "Первый тап зафиксирован")
                        }
                    }
                }
                
                // Передаем события в SwipeDetector только если не было дабл-тапа
                val swipeHandled = swipeDetector.onTouchEvent(it)
                
                // Если во время возможного дабл-тапа произошел свайп - игнорируем его
                if (swipeHandled && event.action == MotionEvent.ACTION_UP) {
                    val timeSinceFirstTap = System.currentTimeMillis() - lastTapTimeForJump
                    if (timeSinceFirstTap < doubleTapTimeout && lastTapTimeForJump > 0) {
                        android.util.Log.d("GameView", "Свайп во время ожидания дабл-тапа проигнорирован")
                        return true // Игнорируем свайп в период ожидания дабл-тапа
                    }
                }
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
            if (!isGameActive || isPaused || isFlyModeActive || isAutoCompleteActive) return // Блокируем в режиме полета и автозавершения
            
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
        android.util.Log.d("GameView", "🏁 COMPLETE LEVEL вызван! isLevelComplete=$isLevelComplete")
        if (!isLevelComplete) {
            android.util.Log.d("GameView", "🏁 Завершаем уровень $currentLevel")
            isLevelComplete = true
            levelCompleteTime = System.currentTimeMillis()
            isProcessingTap = true
            score += 250 // Было 450, стало 250
            
            // ПОЛНАЯ ОЧИСТКА режима левитации
            if (isFlyModeActive) {
                isFlyModeActive = false
                stopFlyMusic()
                // НЕ ВОЗВРАЩАЕМ управление принудительно - будет восстановлено в startNextLevel
                // Возвращаем нормальную скорость
                targetScrollSpeed = 1f
                scrollSpeed = 1f // Принудительно сбрасываем текущую скорость
                android.util.Log.d("GameView", "Режим левитации отключен - уровень завершен")
            }
            shouldActivateFly = false
            
            // Останавливаем скроллинг для стабильности
            scrollSpeed = 0f
            targetScrollSpeed = 0f
            
            // Запускаем анимацию шторки
            android.util.Log.d("GameView", "🎭 ЗАПУСКАЕМ АНИМАЦИЮ ШТОРКИ: isCurtainActive=true, curtainProgress=0f")
            isCurtainActive = true
            curtainStartTime = System.currentTimeMillis()
            curtainProgress = 0f
            isPlayerVisible = false // Скрываем игрока во время шторки
            
            android.util.Log.d("GameView", "Уровень $currentLevel завершен, запущена анимация шторки: isLevelComplete=$isLevelComplete")
            android.util.Log.d("GameView", "🎭 СОСТОЯНИЕ ШТОРКИ: isCurtainActive=$isCurtainActive, curtainStartTime=$curtainStartTime, curtainDuration=$curtainDuration")
        }
    }

    private fun startNextLevel() {
        android.util.Log.d("GameView", "🆕 START NEXT LEVEL вызван! Переходим на уровень ${currentLevel + 1}")
        currentLevel++
        isLevelComplete = false
        isProcessingTap = false
        
        // Устанавливаем фон для нового уровня сразу (без перехода)
        val newBackgroundType = getBackgroundForLevel(currentLevel)
        // Создаем и устанавливаем новый фон мгновенно
        currentBackgroundBitmap?.recycle()
        currentBackgroundBitmap = createBackground(newBackgroundType)
        backgroundOffsetY = 0f
        // Сбрасываем состояние переходов
        isBackgroundTransition = false
        transitionAlpha = 0f
        android.util.Log.d("GameView", "🎨 Фон установлен для уровня $currentLevel: $newBackgroundType")
        
        // ПОЛНАЯ ОЧИСТКА всех стикеров и эффектов
        hasJumpSticker = false
        jumpStickerMessageStartTime = 0L
        
        // ПОЛНАЯ ОЧИСТКА режима полета
        if (isFlyModeActive) {
            isFlyModeActive = false
            stopFlyMusic()
            android.util.Log.d("GameView", "FLY режим принудительно отключен при переходе на новый уровень")
        }
        hasFlyGenerated = false // Сбрасываем флаг генерации FLY для нового уровня
        shouldActivateFly = false
        
        // Очищаем все активные эффекты стикеров
        activeStickerEffects.clear()
        
        // Сбрасываем анимации и флаги
        isPlayerTransferActive = false
        isCurtainActive = false
        curtainProgress = 0f
        
        // Сбрасываем автозавершение через STAGE END
        isAutoCompleteActive = false
        isPlayerTransferCompleted = false
        isScoreAnimationStarted = false
        isAutoCompleteFinished = false // РАЗБЛОКИРУЕМ для нового уровня
        scoreAnimationActive = false // Сбрасываем анимацию очков
        visualScore = score // Синхронизируем визуальный счетчик с реальным
        scorePlayer?.release()
        scorePlayer = null
        
        // Сбрасываем позицию игрока
        playerRow = rows - 1
        playerCol = cols / 2
        // minReachedRow удалена - больше не нужна
        
        // Сбрасываем скорость скроллинга
        scrollSpeed = 1f
        targetScrollSpeed = 1f
        
        // Генерируем новый уровень
        initializeBoard(cellSize)
        
        // Правильно устанавливаем позицию игрока
        offsetY = (height / 2f) - (playerRow * cellSize)
        
        // Пересоздаем игрока с правильными координатами
        val startX = leftOffset + playerCol * cellSize + (cellSize - 48f) / 2 // 48f = player.size
        val startY = playerRow * cellSize + offsetY + (cellSize - 48f) / 2
        player = Player(startX, startY)
        player.turnUp()
        player.isDead = false
        player.deathRotation = 0f
        player.isMoving = false
        player.isWalking = false
        player.walkFrame = 0
        isPlayerVisible = true // ПОКАЗЫВАЕМ игрока в новом уровне!
        
        // Возвращаем управление для нового уровня - УЧИТЫВАЕМ НАСТРОЙКУ СВАЙПОВ
        if (!useSwipeControls) {
            controlsListener?.onControlsEnableChanged(true)
        } else {
            controlsListener?.onControlsEnableChanged(false)
        }
        
        // Воспроизводим музыку старта нового уровня
        try {
            mediaPlayer?.release()
            mediaPlayer = MediaPlayer.create(context, R.raw.start)
            mediaPlayer?.apply {
                setOnCompletionListener { it.release() } // Освобождаем после завершения
                start()
            }
            android.util.Log.d("GameView", "Музыка start.wav воспроизведена для нового уровня $currentLevel")
        } catch (e: Exception) {
            android.util.Log.e("GameView", "Ошибка воспроизведения музыки start.wav: ${e.message}")
        }
        
        android.util.Log.d("GameView", "Новый уровень $currentLevel запущен, игрок на позиции ($playerCol, $playerRow)")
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
            
            jumpLongPlayer?.apply {
                if (isPlaying) stop()
                release()
                jumpLongPlayer = null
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
            
            flyMusicPlayer?.apply {
                if (isPlaying) stop()
                release()
                flyMusicPlayer = null
            }
            
            stickerPlayer?.apply {
                if (isPlaying) stop()
                release()
                stickerPlayer = null
            }
            
            scorePlayer?.apply {
                if (isPlaying) stop()
                release()
                scorePlayer = null
            }
            
            // НЕ ОСВОБОЖДАЕМ ресурсы фонов в stopAllSounds - только звуки!
            // Фоны должны сохраняться между паузами игры
            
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

    /**
     * Инициализирует фон для текущего уровня
     */
    private fun initializeBackground() {
        android.util.Log.d("GameView", "🔄 initializeBackground для уровня $currentLevel")
        
        val backgroundType = getBackgroundForLevel(currentLevel)
        
        // Полная очистка старых фонов
        currentBackgroundBitmap?.recycle() 
        currentBackgroundBitmap = null
        nextBackgroundBitmap?.recycle()
        nextBackgroundBitmap = null
        
        // Сбрасываем состояние переходов
        isBackgroundTransition = false
        transitionAlpha = 0f
        
        // Создаем новый фон
        currentBackgroundBitmap = createBackground(backgroundType)
        backgroundOffsetY = 0f
        
        android.util.Log.d("GameView", "✅ Фон создан: ${currentBackgroundBitmap != null}")
    }
    
    /**
     * Запускает плавный переход на новый фон
     */
    private fun startBackgroundTransition(newType: BackgroundType) {
        if (isBackgroundTransition) return // Уже идет переход
        
        nextBackgroundBitmap?.recycle() // Освобождаем предыдущий новый фон
        nextBackgroundBitmap = createBackground(newType)
        
        isBackgroundTransition = true
        transitionStartTime = System.currentTimeMillis()
        transitionAlpha = 0f
        
        android.util.Log.d("GameView", "Начат переход фона на: $newType")
    }
    
    /**
     * Обновляет анимацию перехода фонов
     */
    private fun updateBackgroundTransition() {
        if (!isBackgroundTransition) return
        
        val elapsed = System.currentTimeMillis() - transitionStartTime
        transitionAlpha = (elapsed.toFloat() / transitionDuration).coerceIn(0f, 1f)
        
        if (transitionAlpha >= 1f) {
            // Переход завершен
            currentBackgroundBitmap?.recycle()
            currentBackgroundBitmap = nextBackgroundBitmap
            nextBackgroundBitmap = null
            isBackgroundTransition = false
            transitionAlpha = 0f
            
            android.util.Log.d("GameView", "Переход фона завершен")
        }
    }
    
    /**
     * Обновляет скроллинг фона
     */
    private fun updateBackgroundScroll() {
        val oldOffset = backgroundOffsetY
        // ПОПУТНЫЙ скроллинг фона (в том же направлении что и платформы)
        backgroundOffsetY += scrollSpeed * backgroundScrollSpeed
        
        // Цикличность для бесшовного скроллинга
        currentBackgroundBitmap?.let { bg ->
            val bgHeight = bg.height.toFloat()
            
            // Обрабатываем прокрутку в обе стороны с полной высотой фона
            if (backgroundOffsetY <= -bgHeight) {
                backgroundOffsetY += bgHeight
                android.util.Log.d("GameView", "🔄 Фон прокрутился назад, сброс offset: $oldOffset -> $backgroundOffsetY")
            }
            if (backgroundOffsetY >= bgHeight) {
                backgroundOffsetY -= bgHeight
                android.util.Log.d("GameView", "🔄 Фон прокрутился вперед, сброс offset: $oldOffset -> $backgroundOffsetY")
            }
        }
    }
    
    /**
     * Отрисовывает фон с поддержкой переходов и параллакс-скроллинга
     */
    private fun drawBackground(canvas: Canvas) {
        if (width <= 0 || height <= 0) return
        
        currentBackgroundBitmap?.let { bg ->
            val bgHeight = bg.height.toFloat()
            val screenHeight = height.toFloat()
            
            // Нормализуем offset для правильного зацикливания
            val normalizedOffset = backgroundOffsetY % bgHeight
            
            // Всегда рисуем два экземпляра фона для полного покрытия экрана
            val firstY = normalizedOffset
            val secondY = normalizedOffset - bgHeight
            
            // Рисуем первый экземпляр фона
            val firstDestRect = Rect(0, firstY.toInt(), width, (firstY + bgHeight).toInt())
            canvas.drawBitmap(bg, null, firstDestRect, null)
            
            // Рисуем второй экземпляр фона для зацикливания
            val secondDestRect = Rect(0, secondY.toInt(), width, (secondY + bgHeight).toInt())  
            canvas.drawBitmap(bg, null, secondDestRect, null)
        }
    }

    /**
     * Публичная функция для смены фона по запросу (например, от стикеров)
     */
    fun changeBackgroundTo(backgroundType: BackgroundType) {
        startBackgroundTransition(backgroundType)
        android.util.Log.d("GameView", "Смена фона запрошена извне на: $backgroundType")
    }
    
    /**
     * Получить текущий тип фона для уровня (для внешнего использования)
     */
    fun getCurrentBackgroundType(): BackgroundType {
        return getBackgroundForLevel(currentLevel)
    }
    
    /**
     * Обновляет настройки фона (вызывается при изменении в настройках)
     */
    fun refreshBackgroundSettings() {
        val prefs = context.getSharedPreferences(SettingsActivity.PREFS_NAME, Context.MODE_PRIVATE)
        val newUseStaticBackgrounds = prefs.getBoolean(SettingsActivity.KEY_BACKGROUND_TYPE, true)
        val newParallaxSpeed = prefs.getInt(SettingsActivity.KEY_PARALLAX_SPEED, 30) / 100f
        
        android.util.Log.d("GameView", "🔄 Обновление настроек фона: static=$newUseStaticBackgrounds, parallax=${newParallaxSpeed}")
        
        // Если тип фона изменился, пересоздаем текущий фон
        if (newUseStaticBackgrounds != useStaticBackgrounds) {
            useStaticBackgrounds = newUseStaticBackgrounds
            initializeBackground() // Пересоздаем фон с новым типом
        }
        
        backgroundScrollSpeed = newParallaxSpeed
    }
}