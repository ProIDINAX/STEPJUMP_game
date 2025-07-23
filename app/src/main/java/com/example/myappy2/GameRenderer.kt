package com.example.myappy2

import android.content.Context
import android.graphics.*
import android.util.Log
import androidx.core.content.res.ResourcesCompat
import kotlin.math.*

/**
 * Централизованная система отрисовки игры
 * Координирует работу всех систем рендеринга и обеспечивает единую точку входа для отрисовки
 */
class GameRenderer(context: Context) : SystemManager(context) {
    
    // === РАЗМЕРЫ ЭКРАНА ===
    private var screenWidth = 0
    private var screenHeight = 0
    
    // === PAINT ОБЪЕКТЫ ===
    private val gamePaint = Paint().apply {
        isAntiAlias = true
        style = Paint.Style.FILL
    }
    
    private val statusBarPaint = Paint().apply {
        color = Color.BLACK
        style = Paint.Style.FILL
    }
    
    private val statusTextPaint = Paint().apply {
        color = Color.YELLOW
        textSize = 48f
        textAlign = Paint.Align.LEFT
        isFakeBoldText = true
        isAntiAlias = true
    }
    
    private val pausePaint = Paint().apply {
        color = Color.WHITE
        textSize = 100f
        textAlign = Paint.Align.CENTER
        isFakeBoldText = true
        isAntiAlias = true
    }
    
    private val gameOverPaint = Paint().apply {
        color = Color.GREEN
        textSize = 64f
        textAlign = Paint.Align.CENTER
        isFakeBoldText = true
        isAntiAlias = true
    }
    
    private val levelIntroPaint = Paint().apply {
        color = Color.YELLOW
        textSize = 90f
        textAlign = Paint.Align.CENTER
        isFakeBoldText = true
        isAntiAlias = true
    }
    
    private val stageEndPaint = Paint().apply {
        color = Color.BLACK
        textAlign = Paint.Align.CENTER
        isFakeBoldText = true
        isAntiAlias = true
    }
    
    // === ШРИФТЫ ===
    private var customTypeface: Typeface? = null
    private var customTypefaceEn: Typeface? = null
    private lateinit var localizationManager: LocalizationManager
    
    // === БИТМАПЫ ===
    private lateinit var playerBitmap: Bitmap
    private lateinit var playerWalkBitmap1: Bitmap
    private lateinit var playerWalkBitmap2: Bitmap
    private lateinit var platformBitmap: Bitmap
    private lateinit var platformBitmapRed: Bitmap
    private lateinit var platformBitmapGreen: Bitmap
    private lateinit var platformBitmaps: Array<Bitmap>
    private lateinit var enemyBitmap1: Bitmap
    private lateinit var enemyBitmap2: Bitmap
    private lateinit var enemyBitmap3: Bitmap
    private lateinit var bossBitmaps: Array<Bitmap>
    
    // === СТИКЕР ИКОНКИ ===
    private lateinit var stickerIcons: Map<String, Bitmap>
    
    // === НАСТРОЙКИ ОТРИСОВКИ ===
    private var cellSize = 64f
    private var platformSpacing = 0f
    private val cols = 6
    private val rows = 150
    private var leftOffset = 0f
    private val showDebugHitboxes = false
    
    // === ССЫЛКИ НА ДРУГИЕ СИСТЕМЫ ===
    private var backgroundRenderer: BackgroundRenderer? = null
    private var effectsRenderer: EffectsRenderer? = null
    private var stickerSystem: StickerSystem? = null
    
    override fun initialize() {
        super.initialize()
        
        // Инициализируем шрифты
        customTypeface = ResourcesCompat.getFont(context, R.font.myfont)
        customTypefaceEn = ResourcesCompat.getFont(context, R.font.myfont_en)
        localizationManager = LocalizationManager(context)
        
        // Загружаем битмапы
        loadGameBitmaps()
        loadStickerIcons()
        
        // Настраиваем Paint объекты с правильными шрифтами
        setupPaintFonts()
        
        Log.d("GameRenderer", "Система рендеринга инициализирована")
    }
    
    /**
     * Устанавливает размеры экрана и вычисляет параметры отрисовки
     */
    fun setScreenSize(width: Int, height: Int) {
        screenWidth = width
        screenHeight = height
        
        // Вычисляем размер клетки и отступы
        cellSize = minOf(width / cols.toFloat(), (width * 0.9f) / cols.toFloat())
        leftOffset = (width - cols * cellSize) / 2f
        
        // Вычисляем отступ между платформами в зависимости от плотности пикселей
        val displayMetrics = context.resources.displayMetrics
        val density = displayMetrics.density
        platformSpacing = if (density > 3.0f) 3.0f else if (density > 2.0f) 2.5f else if (density > 1.5f) 2.0f else 1.0f
        
        // Обновляем размеры текста
        statusTextPaint.textSize = localizationManager.getTextSize(48f)
        pausePaint.textSize = localizationManager.getTextSize(100f)
        gameOverPaint.textSize = localizationManager.getTextSize(64f)
        levelIntroPaint.textSize = localizationManager.getTextSize(90f)
        
        Log.d("GameRenderer", "Размеры экрана установлены: ${width}x${height}, cellSize=$cellSize")
    }
    
    /**
     * Подключает другие системы рендеринга
     */
    fun connectSystems(
        backgroundRenderer: BackgroundRenderer,
        effectsRenderer: EffectsRenderer,
        stickerSystem: StickerSystem
    ) {
        this.backgroundRenderer = backgroundRenderer
        this.effectsRenderer = effectsRenderer
        this.stickerSystem = stickerSystem
        Log.d("GameRenderer", "Системы рендеринга подключены")
    }
    
    /**
     * Основной метод отрисовки игры (упрощенная версия)
     */
    fun renderGame(canvas: Canvas) {
        if (!isActive) return
        
        // Пока что только демонстрация структуры
        // Полная реализация будет добавлена после интеграции с GameView
        
        Log.d("GameRenderer", "Рендеринг игры (упрощенная версия)")
    }
    
    /**
     * Отрисовывает фоновые эффекты (PSILO, ALCO, WEED) - УПРОЩЕНО
     */
    fun renderBackgroundOverlays(canvas: Canvas) {
        // PSILO психоделическая вуаль
        val psiloIntensity = stickerSystem?.getPsiloIntensity() ?: 0f
        if (psiloIntensity > 0f) {
            renderPsiloOverlay(canvas, psiloIntensity)
        }
        
        // ALCO золотистый оверлей
        val alcoIntensity = stickerSystem?.getAlcoIntensity() ?: 0f
        if (alcoIntensity > 0f) {
            renderAlcoOverlay(canvas, alcoIntensity)
        }
        
        // WEED вращающийся фон
        val weedAlpha = stickerSystem?.getWeedOverlayAlpha() ?: 0f
        if (weedAlpha > 0f) {
            val weedAngle = stickerSystem?.getWeedRotationAngle() ?: 0f
            renderWeedOverlay(canvas, weedAlpha, weedAngle)
        }
    }
    
    // === УПРОЩЕННЫЕ МЕТОДЫ - БУДУТ РЕАЛИЗОВАНЫ ПОСЛЕ ИНТЕГРАЦИИ ===
    
    /**
     * Демонстрационный метод отрисовки простого статус бара
     */
    fun renderSimpleStatusBar(canvas: Canvas, score: Int, lives: Int, level: Int) {
        val statusBarHeight = 80f
        
        // Фон строки состояния
        canvas.drawRect(0f, 0f, screenWidth.toFloat(), statusBarHeight, statusBarPaint)
        
        // Настраиваем paint для текста
        statusTextPaint.apply {
            typeface = localizationManager.getTypeface() ?: customTypefaceEn
            textSize = 48f
            color = Color.YELLOW
        }
        
        val textY = 60f
        val leftMargin = 20f
        val rightMargin = 20f
        
        // Отрисовываем информацию
        statusTextPaint.textAlign = Paint.Align.LEFT
        canvas.drawText("Уровень: $level", leftMargin, textY, statusTextPaint)
        
        statusTextPaint.textAlign = Paint.Align.CENTER
        canvas.drawText("Жизни: $lives", screenWidth / 2f, textY, statusTextPaint)
        
        statusTextPaint.textAlign = Paint.Align.RIGHT
        canvas.drawText("Очки: $score", screenWidth - rightMargin, textY, statusTextPaint)
    }
    
    // === ВСПОМОГАТЕЛЬНЫЕ МЕТОДЫ ОТРИСОВКИ ===
    
    // === ВСПОМОГАТЕЛЬНЫЕ МЕТОДЫ ===
    
    /**
     * Простая демонстрация отрисовки текста
     */
    fun renderDemoText(canvas: Canvas, text: String) {
        statusTextPaint.apply {
            color = Color.WHITE
            textSize = 72f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(text, screenWidth / 2f, screenHeight / 2f, statusTextPaint)
    }
    
    // === МЕТОДЫ БУДУТ РЕАЛИЗОВАНЫ ПОСЛЕ ИНТЕГРАЦИИ ===
    
    /**
     * Демонстрационный метод отрисовки паузы
     */
    fun renderSimplePause(canvas: Canvas) {
        // Полупрозрачный черный фон
        gamePaint.apply {
            color = Color.argb(128, 0, 0, 0)
            style = Paint.Style.FILL
        }
        canvas.drawRect(0f, 0f, screenWidth.toFloat(), screenHeight.toFloat(), gamePaint)
        
        // Настраиваем текст паузы
        pausePaint.apply {
            typeface = localizationManager.getTypeface() ?: customTypefaceEn
            textSize = 100f
        }
        
        // Текст "ПАУЗА"
        canvas.drawText("ПАУЗА", screenWidth / 2f, screenHeight / 2f, pausePaint)
    }
    
    // === ЭФФЕКТЫ ОВЕРЛЕИ ===
    
    private fun renderPsiloOverlay(canvas: Canvas, intensity: Float) {
        // Психоделический эффект PSILO
        val currentTime = System.currentTimeMillis()
        val wavePhase = (currentTime / 100f) % (2f * PI.toFloat())
        
        // Создаем радужный эффект
        for (i in 0 until 10) {
            val alpha = (intensity * 30 * (1f - i / 10f)).toInt().coerceIn(0, 255)
            val hue = (wavePhase * 180f / PI.toFloat() + i * 36f) % 360f
            val color = Color.HSVToColor(alpha, floatArrayOf(hue, 0.8f, 1f))
            
            gamePaint.apply {
                this.color = color
                style = Paint.Style.FILL
            }
            
            val offset = sin(wavePhase + i * 0.5f) * 20f * intensity
            canvas.drawRect(
                0f + offset,
                i * screenHeight / 10f,
                screenWidth.toFloat() + offset,
                (i + 1) * screenHeight / 10f,
                gamePaint
            )
        }
    }
    
    private fun renderAlcoOverlay(canvas: Canvas, intensity: Float) {
        // Золотистый пульсирующий эффект ALCO
        val currentTime = System.currentTimeMillis()
        val pulsePhase = (currentTime / 1000f) % (2f * PI.toFloat())
        val pulse = (sin(pulsePhase) * 0.5f + 0.5f) * intensity
        
        val alpha = (pulse * 60).toInt().coerceIn(0, 255)
        val color = Color.argb(alpha, 255, 215, 0) // Золотой цвет
        
        gamePaint.apply {
            this.color = color
            style = Paint.Style.FILL
        }
        
        canvas.drawRect(0f, 0f, screenWidth.toFloat(), screenHeight.toFloat(), gamePaint)
    }
    
    private fun renderWeedOverlay(canvas: Canvas, alpha: Float, rotationAngle: Float) {
        // Вращающийся зеленоватый эффект WEED
        // Здесь может быть специальный фон или паттерн
        val overlayAlpha = (alpha * 50).toInt().coerceIn(0, 255)
        val color = Color.argb(overlayAlpha, 0, 128, 0) // Зеленый оверлей
        
        canvas.save()
        canvas.rotate(rotationAngle, screenWidth / 2f, screenHeight / 2f)
        
        gamePaint.apply {
            this.color = color
            style = Paint.Style.FILL
        }
        
        canvas.drawRect(0f, 0f, screenWidth.toFloat(), screenHeight.toFloat(), gamePaint)
        canvas.restore()
    }
    
    // === ИНИЦИАЛИЗАЦИЯ РЕСУРСОВ ===
    
    private fun loadGameBitmaps() {
        try {
            // Игрок
            playerBitmap = BitmapFactory.decodeResource(context.resources, R.drawable.player_arrow)
            playerWalkBitmap1 = BitmapFactory.decodeResource(context.resources, R.drawable.player_arrow_walk1)
            playerWalkBitmap2 = BitmapFactory.decodeResource(context.resources, R.drawable.player_arrow_walk2)
            
            // Платформы
            platformBitmap = BitmapFactory.decodeResource(context.resources, R.drawable.platform)
            platformBitmapRed = BitmapFactory.decodeResource(context.resources, R.drawable.platform_red)
            platformBitmapGreen = BitmapFactory.decodeResource(context.resources, R.drawable.platform_green)
            platformBitmaps = arrayOf(platformBitmap, platformBitmapRed, platformBitmapGreen)
            
            // Враги
            enemyBitmap1 = BitmapFactory.decodeResource(context.resources, R.drawable.enemy1)
            enemyBitmap2 = BitmapFactory.decodeResource(context.resources, R.drawable.enemy2)
            enemyBitmap3 = BitmapFactory.decodeResource(context.resources, R.drawable.enemy3)
            
            // Босс
            bossBitmaps = arrayOf(
                BitmapFactory.decodeResource(context.resources, R.drawable.enemy_boss),
                BitmapFactory.decodeResource(context.resources, R.drawable.enemy_boss1),
                BitmapFactory.decodeResource(context.resources, R.drawable.enemy_boss2),
                BitmapFactory.decodeResource(context.resources, R.drawable.enemy_boss3),
                BitmapFactory.decodeResource(context.resources, R.drawable.enemy_boss4),
                BitmapFactory.decodeResource(context.resources, R.drawable.enemy_boss5),
                BitmapFactory.decodeResource(context.resources, R.drawable.enemy_boss6),
                BitmapFactory.decodeResource(context.resources, R.drawable.enemy_boss7),
                BitmapFactory.decodeResource(context.resources, R.drawable.enemy_boss8)
            )
            
            Log.d("GameRenderer", "Игровые битмапы загружены успешно")
        } catch (e: Exception) {
            Log.e("GameRenderer", "Ошибка загрузки битмапов: ${e.message}")
            createFallbackBitmaps()
        }
    }
    
    private fun loadStickerIcons() {
        val icons = mutableMapOf<String, Bitmap>()
        
        try {
            icons["BONUS"] = tryLoadIcon(R.drawable.sticker_bonus) ?: createPlaceholderIcon(Color.GREEN)
            icons["LIFE"] = tryLoadIcon(R.drawable.sticker_life) ?: createPlaceholderIcon(Color.RED)
            icons["SPEED_UP"] = tryLoadIcon(R.drawable.sticker_speed_up) ?: createPlaceholderIcon(Color.BLUE)
            icons["WEED"] = tryLoadIcon(R.drawable.sticker_weed) ?: createPlaceholderIcon(Color.GREEN)
            icons["PENALTY"] = tryLoadIcon(R.drawable.sticker_penalty) ?: createPlaceholderIcon(Color.MAGENTA)
            icons["DEATH"] = tryLoadIcon(R.drawable.sticker_death) ?: createPlaceholderIcon(Color.BLACK)
            icons["JUMP"] = tryLoadIcon(R.drawable.sticker_jump) ?: createPlaceholderIcon(Color.YELLOW)
            icons["FLY"] = tryLoadIcon(R.drawable.sticker_fly) ?: createPlaceholderIcon(Color.CYAN)
            icons["BIO"] = tryLoadIcon(R.drawable.sticker_bio) ?: createPlaceholderIcon(Color.LTGRAY)
            icons["ZOOM"] = tryLoadIcon(R.drawable.sticker_zoom) ?: createPlaceholderIcon(Color.MAGENTA)
            icons["BOMB"] = tryLoadIcon(R.drawable.sticker_bomb) ?: createPlaceholderIcon(Color.RED)
            icons["FRUIT"] = tryLoadIcon(R.drawable.sticker_fruit) ?: createPlaceholderIcon(Color.GREEN)
            icons["CAT"] = tryLoadIcon(R.drawable.sticker_cat) ?: createPlaceholderIcon(Color.rgb(255, 165, 0))
            icons["CASH"] = tryLoadIcon(R.drawable.sticker_cash) ?: createPlaceholderIcon(Color.rgb(255, 215, 0))
            icons["LUCK"] = tryLoadIcon(R.drawable.sticker_luck1) ?: createPlaceholderIcon(Color.rgb(255, 20, 147))
            icons["PSILO"] = tryLoadIcon(R.drawable.sticker_psilo) ?: createPlaceholderIcon(Color.rgb(128, 0, 128))
            icons["ALCO"] = tryLoadIcon(R.drawable.sticker_alco) ?: createPlaceholderIcon(Color.rgb(255, 140, 0))
            icons["DICE"] = tryLoadIcon(R.drawable.sticker_dice) ?: createPlaceholderIcon(Color.WHITE)
            
            stickerIcons = icons
            Log.d("GameRenderer", "Иконки стикеров загружены: ${icons.size} штук")
        } catch (e: Exception) {
            Log.e("GameRenderer", "Ошибка загрузки иконок стикеров: ${e.message}")
            stickerIcons = emptyMap()
        }
    }
    
    private fun tryLoadIcon(resourceId: Int): Bitmap? {
        return try {
            BitmapFactory.decodeResource(context.resources, resourceId)
        } catch (e: Exception) {
            null
        }
    }
    
    private fun createPlaceholderIcon(color: Int): Bitmap {
        val size = 48
        return Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888).apply {
            Canvas(this).apply {
                drawColor(Color.TRANSPARENT)
                val paint = Paint().apply {
                    this.color = color
                    style = Paint.Style.FILL
                }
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
    
    private fun createFallbackBitmaps() {
        // Создаем простые заглушки если загрузка не удалась
        val size = 64
        val fallbackBitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888).apply {
            Canvas(this).drawRect(0f, 0f, size.toFloat(), size.toFloat(), Paint().apply { color = Color.GRAY })
        }
        
        playerBitmap = fallbackBitmap
        playerWalkBitmap1 = fallbackBitmap
        playerWalkBitmap2 = fallbackBitmap
        platformBitmap = fallbackBitmap
        platformBitmapRed = fallbackBitmap
        platformBitmapGreen = fallbackBitmap
        platformBitmaps = arrayOf(fallbackBitmap, fallbackBitmap, fallbackBitmap)
        enemyBitmap1 = fallbackBitmap
        enemyBitmap2 = fallbackBitmap
        enemyBitmap3 = fallbackBitmap
        bossBitmaps = Array(9) { fallbackBitmap }
        
        Log.w("GameRenderer", "Использованы fallback битмапы")
    }
    
    private fun setupPaintFonts() {
        val typeface = localizationManager.getTypeface() ?: customTypefaceEn
        
        statusTextPaint.typeface = typeface
        pausePaint.typeface = typeface
        gameOverPaint.typeface = typeface
        levelIntroPaint.typeface = typeface
        stageEndPaint.typeface = customTypefaceEn // Всегда английский для STAGE END
    }
    
    override fun dispose() {
        super.dispose()
        
        // Освобождаем битмапы (если они не из ресурсов)
        stickerIcons.values.forEach { bitmap ->
            // Не освобождаем ресурсные битмапы, только созданные программно
            if (bitmap.isRecycled.not()) {
                // bitmap.recycle() // Осторожно с этим - может вызвать проблемы
            }
        }
        
        Log.d("GameRenderer", "Система рендеринга освобождена")
    }
} 