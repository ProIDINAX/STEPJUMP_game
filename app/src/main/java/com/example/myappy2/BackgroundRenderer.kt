package com.example.myappy2

import android.content.Context
import android.graphics.*
import android.util.Log
import kotlin.math.*
import kotlin.random.Random

/**
 * Система управления фонами игры
 * Отвечает за генерацию, переходы и отрисовку фонов
 */
class BackgroundRenderer(context: Context) : SystemManager(context) {
    
    // === ФОНЫ ===
    private var currentBackgroundBitmap: Bitmap? = null
    private var nextBackgroundBitmap: Bitmap? = null
    private var backgroundOffsetY: Float = 0f
    private var backgroundScrollSpeed = 0.3f
    private var useStaticBackgrounds = false
    
    // === ПЕРЕХОДЫ ===
    private var isBackgroundTransition = false
    private var transitionStartTime = 0L
    private val transitionDuration = 2000L // 2 секунды на переход
    private var transitionAlpha = 0f // 0..1, прозрачность нового фона
    
    // === РАЗМЕРЫ ===
    private var screenWidth = 0
    private var screenHeight = 0
    
    // === PAINT ===
    private val backgroundPaint = Paint().apply {
        isAntiAlias = true
    }
    
    /**
     * Типы фонов
     */
    enum class BackgroundType {
		EARTH_SURFACE,  // земная поверхность с высоты птичьего полета
		EARTH_SURFACE2, // земная поверхность 2
		EARTH_SURFACE3, // земная поверхность 3
		EARTH_SURFACE4, // земная поверхность 4
		CLOUDS,         // облака
		CLOUDS2,        // облака 2
		CLOUDS3,        // облака 3
		CLOUDS4,        // облака 4
		SPACE,          // космос 1
		SPACE2,         // космос 2
		SPACE3,         // космос 3
		SPACE4,         // космос 4
		WEED            // эффект травы
    }
    
    override fun initialize() {
        super.initialize()
        
        // Загружаем настройки фонов
        val prefs = context.getSharedPreferences("game_settings", Context.MODE_PRIVATE)
        useStaticBackgrounds = prefs.getBoolean("use_static_backgrounds", true)
        
        // Загружаем скорость параллакса (от 0 до 100%, по умолчанию 30%)
        val parallaxPercent = prefs.getInt("parallax_speed", 30)
        backgroundScrollSpeed = parallaxPercent / 100f
        
        Log.d("BackgroundRenderer", "Система фонов инициализирована: static=$useStaticBackgrounds, speed=$backgroundScrollSpeed")
    }
    
    /**
     * Устанавливает размеры экрана
     */
    fun setScreenSize(width: Int, height: Int) {
        screenWidth = width
        screenHeight = height
        Log.d("BackgroundRenderer", "Размеры экрана установлены: ${width}x${height}")
    }
    
    /**
     * Определяет тип фона для уровня
     */
    fun getBackgroundForLevel(level: Int): BackgroundType {
        return when (level) {
        1 -> BackgroundType.EARTH_SURFACE   // Уровень 1: background_earth.png
        2 -> BackgroundType.EARTH_SURFACE2  // Уровень 2: background_earth2.png
        3 -> BackgroundType.EARTH_SURFACE3  // Уровень 3: background_earth3.png
        4 -> BackgroundType.EARTH_SURFACE4  // Уровень 4: background_earth4.png
        5 -> BackgroundType.CLOUDS          // Уровень 5: background_clouds.png
        6 -> BackgroundType.CLOUDS2         // Уровень 6: background_clouds2.png
        7 -> BackgroundType.CLOUDS3         // Уровень 7: background_clouds3.png
        8 -> BackgroundType.CLOUDS4         // Уровень 8: background_clouds4.png
        9 -> BackgroundType.SPACE           // Уровень 9: background_space.png
        10 -> BackgroundType.SPACE2         // Уровень 10: background_space2.png
        11 -> BackgroundType.SPACE3         // Уровень 11: background_space3.png
        12 -> BackgroundType.SPACE4         // Уровень 12: background_space4.png
            else -> {
            // Уровень 13+ - циклично чередуем все фоны
            val backgrounds = listOf(
                BackgroundType.EARTH_SURFACE,
                BackgroundType.EARTH_SURFACE2,
                BackgroundType.EARTH_SURFACE3,
                BackgroundType.EARTH_SURFACE4,
                BackgroundType.CLOUDS,
                BackgroundType.CLOUDS2,
                BackgroundType.CLOUDS3,
                BackgroundType.CLOUDS4,
                BackgroundType.SPACE,
                BackgroundType.SPACE2,
                BackgroundType.SPACE3,
                BackgroundType.SPACE4
            )
                backgrounds[(level - 1) % backgrounds.size]
            }
        }
    }
    
    /**
     * Устанавливает фон для уровня
     */
    fun setBackgroundForLevel(level: Int) {
        val backgroundType = getBackgroundForLevel(level)
        setBackground(backgroundType)
    }
    
    /**
     * Устанавливает конкретный тип фона
     */
    fun setBackground(type: BackgroundType) {
        if (screenWidth <= 0 || screenHeight <= 0) {
            Log.w("BackgroundRenderer", "Попытка установить фон при неинициализированных размерах экрана")
            return
        }
        
        val newBackground = createBackground(type)
        
        if (currentBackgroundBitmap != null && isActive) {
            // Запускаем плавный переход
            nextBackgroundBitmap = newBackground
            startBackgroundTransition()
        } else {
            // Первый фон или система неактивна - устанавливаем сразу
            currentBackgroundBitmap?.recycle()
            currentBackgroundBitmap = newBackground
            backgroundOffsetY = 0f
        }
        
        Log.d("BackgroundRenderer", "Фон установлен: $type")
    }
    
    /**
     * Устанавливает WEED фон для эффекта стикера
     */
    fun setWeedBackground() {
        setBackground(BackgroundType.WEED)
    }
    
    /**
     * Запускает плавный переход между фонами
     */
    private fun startBackgroundTransition() {
        isBackgroundTransition = true
        transitionStartTime = System.currentTimeMillis()
        transitionAlpha = 0f
        Log.d("BackgroundRenderer", "Запущен переход фона")
    }
    
    /**
     * Обновляет переход фонов
     */
    private fun updateBackgroundTransition() {
        if (!isBackgroundTransition) return
        
        val elapsed = System.currentTimeMillis() - transitionStartTime
        val progress = (elapsed / transitionDuration.toFloat()).coerceIn(0f, 1f)
        
        // Используем ease-in-out для плавности
        transitionAlpha = if (progress < 0.5f) {
            2f * progress * progress
        } else {
            1f - 2f * (1f - progress) * (1f - progress)
        }
        
        if (progress >= 1f) {
            // Переход завершен
            currentBackgroundBitmap?.recycle()
            currentBackgroundBitmap = nextBackgroundBitmap
            nextBackgroundBitmap = null
            isBackgroundTransition = false
            transitionAlpha = 0f
            backgroundOffsetY = 0f // Сбрасываем смещение для нового фона
            Log.d("BackgroundRenderer", "Переход фона завершен")
        }
    }
    
    /**
     * Обновляет скроллинг фона
     */
    private fun updateBackgroundScroll() {
        currentBackgroundBitmap?.let { background ->
            backgroundOffsetY += backgroundScrollSpeed
            
            // Зацикливаем фон по высоте
            if (backgroundOffsetY >= background.height / 2f) {
                backgroundOffsetY = 0f
            }
        }
    }
    
    override fun update(deltaTime: Long) {
        if (!isActive) return
        
        updateBackgroundTransition()
        updateBackgroundScroll()
    }
    
    override fun render(canvas: Canvas, gameView: GameView) {
        if (!isActive || screenWidth <= 0 || screenHeight <= 0) return
        
        // Рисуем текущий фон
        currentBackgroundBitmap?.let { background ->
            drawScrollingBackground(canvas, background, backgroundOffsetY)
        }
        
        // Рисуем переходящий фон поверх
        if (isBackgroundTransition && nextBackgroundBitmap != null) {
            backgroundPaint.alpha = (transitionAlpha * 255).toInt()
            drawScrollingBackground(canvas, nextBackgroundBitmap!!, 0f, backgroundPaint)
            backgroundPaint.alpha = 255 // Восстанавливаем альфу
        }
    }
    
    /**
     * Отрисовывает зацикленный фон
     */
    private fun drawScrollingBackground(canvas: Canvas, background: Bitmap, offsetY: Float, paint: Paint? = null) {
        val usePaint = paint ?: backgroundPaint
        
        // Рисуем фон с учетом зацикливания
        val firstY = -offsetY
        val secondY = firstY + background.height
        
        // Первый экземпляр фона
        val firstRect = RectF(0f, firstY, screenWidth.toFloat(), firstY + background.height)
        canvas.drawBitmap(background, null, firstRect, usePaint)
        
        // Второй экземпляр для зацикливания (если виден)
        if (secondY < screenHeight) {
            val secondRect = RectF(0f, secondY, screenWidth.toFloat(), secondY + background.height)
            canvas.drawBitmap(background, null, secondRect, usePaint)
        }
        
        // Третий экземпляр (если нужен при быстром скроллинге)
        if (secondY + background.height < screenHeight) {
            val thirdY = secondY + background.height
            val thirdRect = RectF(0f, thirdY, screenWidth.toFloat(), thirdY + background.height)
            canvas.drawBitmap(background, null, thirdRect, usePaint)
        }
    }
    
    /**
     * Создает фон в зависимости от типа
     */
    private fun createBackground(type: BackgroundType): Bitmap {
        return if (useStaticBackgrounds) {
            loadStaticBackground(type)
        } else {
            createProceduralBackground(type)
        }
    }
    
    /**
     * Загружает статический фон из ресурсов PNG
     */
    private fun loadStaticBackground(type: BackgroundType): Bitmap {
        val resourceId = when (type) {
            BackgroundType.EARTH_SURFACE -> R.drawable.background_earth
            BackgroundType.EARTH_SURFACE2 -> R.drawable.background_earth2
            BackgroundType.EARTH_SURFACE3 -> R.drawable.background_earth3
            BackgroundType.EARTH_SURFACE4 -> R.drawable.background_earth4
            BackgroundType.CLOUDS -> R.drawable.background_clouds
            BackgroundType.CLOUDS2 -> R.drawable.background_clouds2
            BackgroundType.CLOUDS3 -> R.drawable.background_clouds3
            BackgroundType.CLOUDS4 -> R.drawable.background_clouds4
            BackgroundType.SPACE -> R.drawable.background_space
            BackgroundType.SPACE2 -> R.drawable.background_space2
            BackgroundType.SPACE3 -> R.drawable.background_space3
            BackgroundType.SPACE4 -> R.drawable.background_space4
            BackgroundType.WEED -> R.drawable.background_weed
        }
        
        return try {
            val originalBitmap = BitmapFactory.decodeResource(context.resources, resourceId)
            
            // Для WEED фона - возвращаем как есть (квадратный)
            if (type == BackgroundType.WEED) {
                originalBitmap
            } else {
                // Для обычных фонов - масштабируем под экран
                scaleBackgroundToScreen(originalBitmap)
            }
        } catch (e: Exception) {
            Log.e("BackgroundRenderer", "Ошибка загрузки PNG фона $resourceId: ${e.message}")
            // Fallback на процедурный фон
            createProceduralBackground(type)
        }
    }
    
    /**
     * Масштабирует фон под размеры экрана
     */
    private fun scaleBackgroundToScreen(originalBitmap: Bitmap): Bitmap {
        val needHeight = screenHeight * 2 // Двойная высота для зацикливания
        
        // Умное масштабирование с сохранением пропорций
        val scaleX = screenWidth.toFloat() / originalBitmap.width.toFloat()
        val scaleY = needHeight.toFloat() / originalBitmap.height.toFloat()
        val scale = maxOf(scaleX, scaleY) // Используем больший коэффициент для покрытия всего экрана
        
        val scaledWidth = (originalBitmap.width * scale).toInt()
        val scaledHeight = (originalBitmap.height * scale).toInt()
        
        val scaledBitmap = Bitmap.createScaledBitmap(originalBitmap, scaledWidth, scaledHeight, true)
        originalBitmap.recycle()
        
        // Если нужно - создаем финальный bitmap нужного размера с повторением
        return if (scaledWidth < screenWidth || scaledHeight < needHeight) {
            createTiledBackground(scaledBitmap, screenWidth, needHeight)
        } else {
            // Обрезаем до нужного размера
            val finalBitmap = Bitmap.createBitmap(scaledBitmap, 0, 0, screenWidth, minOf(scaledHeight, needHeight))
            if (scaledBitmap != finalBitmap) scaledBitmap.recycle()
            finalBitmap
        }
    }
    
    /**
     * Создает мозаичный фон из исходного изображения
     */
    private fun createTiledBackground(sourceBitmap: Bitmap, targetWidth: Int, targetHeight: Int): Bitmap {
        val tilesX = (targetWidth / sourceBitmap.width.toFloat()).toInt() + 1
        val tilesY = (targetHeight / sourceBitmap.height.toFloat()).toInt() + 1
        
        val finalBitmap = Bitmap.createBitmap(targetWidth, targetHeight, Bitmap.Config.RGB_565)
        val canvas = Canvas(finalBitmap)
        
        for (tileX in 0 until tilesX) {
            for (tileY in 0 until tilesY) {
                val x = tileX * sourceBitmap.width.toFloat()
                val y = tileY * sourceBitmap.height.toFloat()
                
                // Не рисуем тайлы, которые полностью за пределами
                if (x < targetWidth && y < targetHeight) {
                    canvas.drawBitmap(sourceBitmap, x, y, null)
                }
            }
        }
        
        sourceBitmap.recycle()
        return finalBitmap
    }
    
    /**
     * Создает процедурный фон
     */
    private fun createProceduralBackground(type: BackgroundType): Bitmap {
        val bgHeight = screenHeight * 2 // Двойная высота для зацикливания
        
        return when (type) {
            BackgroundType.WEED -> {
                // Для WEED - квадратный фон
                val size = maxOf(screenWidth, screenHeight)
                createWeedBackground(size, size)
            }
            BackgroundType.EARTH_SURFACE -> createEarthSurfaceBackground(screenWidth, bgHeight)
            BackgroundType.EARTH_SURFACE2 -> createEarthSurfaceBackground(screenWidth, bgHeight)
            BackgroundType.EARTH_SURFACE3 -> createEarthSurfaceBackground(screenWidth, bgHeight)
            BackgroundType.EARTH_SURFACE4 -> createEarthSurfaceBackground(screenWidth, bgHeight)
            BackgroundType.CLOUDS -> createCloudsBackground(screenWidth, bgHeight)
            BackgroundType.CLOUDS2 -> createCloudsBackground(screenWidth, bgHeight)
            BackgroundType.CLOUDS3 -> createCloudsBackground(screenWidth, bgHeight)
            BackgroundType.CLOUDS4 -> createCloudsBackground(screenWidth, bgHeight)
            BackgroundType.SPACE -> createSpaceBackground(screenWidth, bgHeight)
            BackgroundType.SPACE2 -> createSpace2Background(screenWidth, bgHeight)
            BackgroundType.SPACE3 -> createSpace2Background(screenWidth, bgHeight)
            BackgroundType.SPACE4 -> createSpace2Background(screenWidth, bgHeight)
        }
    }
    
    /**
     * Создает фон "земная поверхность"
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
        
        // Добавляем едва заметные "поля"
        val fieldPaint = Paint().apply { 
            color = Color.parseColor("#2a2a20")
            alpha = 30
        }
        
        repeat(8) {
            val rectW = (w * 0.15f + Math.random() * w * 0.4f).toFloat()
            val rectH = (30 + Math.random() * 60).toFloat()
            val x = (Math.random() * (w - rectW)).toFloat()
            val y = (Math.random() * h).toFloat()
            canvas.drawRect(x, y, x + rectW, y + rectH, fieldPaint)
        }
        
        return bitmap
    }
    
    /**
     * Создает фон "облака"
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
            alpha = 80
        }
        
        repeat(6) {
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
     * Создает фон "звездное небо"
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
        repeat(150) {
            val brightness = (40 + Math.random() * 80).toInt()
            starPaint.color = Color.argb(255, brightness, brightness, brightness)
            
            val x = (Math.random() * w).toFloat()
            val y = (Math.random() * h).toFloat()
            val size = (1 + Math.random() * 3).toFloat()
            
            canvas.drawCircle(x, y, size, starPaint)
        }
        
        // Добавляем несколько более ярких звезд
        starPaint.color = Color.parseColor("#999999")
        repeat(20) {
            val x = (Math.random() * w).toFloat()
            val y = (Math.random() * h).toFloat()
            canvas.drawCircle(x, y, 3f, starPaint)
        }
        
        return bitmap
    }
    
    /**
     * Создает второй космический фон
     */
    private fun createSpace2Background(w: Int, h: Int): Bitmap {
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.RGB_565)
        val canvas = Canvas(bitmap)
        
        // Более яркий космический градиент
        val spacePaint = Paint().apply {
            shader = LinearGradient(
                0f, 0f, 0f, h.toFloat(),
                Color.parseColor("#1a0f2e"), // Темно-фиолетовый
                Color.parseColor("#2a1a4a"), // Фиолетово-синий
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), spacePaint)
        
        // Больше и ярче звезд
        val starPaint = Paint()
        repeat(200) {
            val brightness = (60 + Math.random() * 100).toInt()
            starPaint.color = Color.argb(255, brightness, brightness, brightness + 20)
            
            val x = (Math.random() * w).toFloat()
            val y = (Math.random() * h).toFloat()
            val size = (1 + Math.random() * 4).toFloat()
            
            canvas.drawCircle(x, y, size, starPaint)
        }
        
        // Крупные яркие звезды
        starPaint.color = Color.parseColor("#CCCCFF")
        repeat(15) {
            val x = (Math.random() * w).toFloat()
            val y = (Math.random() * h).toFloat()
            canvas.drawCircle(x, y, 5f, starPaint)
        }
        
        // Туманности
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
    
    /**
     * Создает фон "эффект травы"
     */
    private fun createWeedBackground(w: Int, h: Int): Bitmap {
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        
        // Создаем радиальный психоделический фон от центра
        val centerX = w / 2f
        val centerY = h / 2f
        val maxRadius = sqrt((centerX * centerX + centerY * centerY).toDouble()).toFloat()
        
        // Основной радиальный градиент
        val radialPaint = Paint().apply {
            shader = RadialGradient(
                centerX, centerY, maxRadius,
                intArrayOf(
                    Color.parseColor("#0a1a0a"), // Очень темно-зеленый в центре
                    Color.parseColor("#1a4a1a"), // Зеленый
                    Color.parseColor("#2a6a2a"), // Светло-зеленый
                    Color.parseColor("#0f3f0f")  // Темно-зеленый по краям
                ),
                floatArrayOf(0f, 0.3f, 0.7f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), radialPaint)
        
        // Добавляем концентрические круги для гипнотического эффекта
        val ringPaint = Paint().apply {
            style = Paint.Style.STROKE
            strokeWidth = 3f
            alpha = 60
        }
        
        for (i in 1..12) {
            val radius = (i * maxRadius / 12f)
            val hue = (120f + i * 15f) % 360f // Оттенки зеленого
            ringPaint.color = Color.HSVToColor(floatArrayOf(hue, 0.7f, 0.6f))
            canvas.drawCircle(centerX, centerY, radius, ringPaint)
        }
        
        // Добавляем спиральные узоры
        val spiralPaint = Paint().apply {
            style = Paint.Style.STROKE
            strokeWidth = 2f
            alpha = 80
        }
        
        for (spiral in 0..2) {
            val spiralPath = Path()
            val spiralOffset = spiral * 120f
            var isFirst = true
            
            for (angle in 0..720 step 5) {
                val radians = Math.toRadians((angle + spiralOffset).toDouble())
                val r = (angle / 720f) * maxRadius * 0.7f
                val x = centerX + (r * cos(radians)).toFloat()
                val y = centerY + (r * sin(radians)).toFloat()
                
                if (isFirst) {
                    spiralPath.moveTo(x, y)
                    isFirst = false
                } else {
                    spiralPath.lineTo(x, y)
                }
            }
            
            spiralPaint.color = Color.parseColor("#4a8a4a")
            canvas.drawPath(spiralPath, spiralPaint)
        }
        
        return bitmap
    }
    
    // === НАСТРОЙКИ ===
    
    fun setBackgroundScrollSpeed(speed: Float) {
        backgroundScrollSpeed = speed.coerceIn(0f, 1f)
        Log.d("BackgroundRenderer", "Скорость скроллинга фона установлена: $backgroundScrollSpeed")
    }
    
    fun setUseStaticBackgrounds(useStatic: Boolean) {
        useStaticBackgrounds = useStatic
        Log.d("BackgroundRenderer", "Использование статических фонов: $useStaticBackgrounds")
    }
    
    // === ГЕТТЕРЫ ===
    
    fun getCurrentBackground(): Bitmap? = currentBackgroundBitmap
    fun getBackgroundScrollSpeed(): Float = backgroundScrollSpeed
    fun isUsingStaticBackgrounds(): Boolean = useStaticBackgrounds
    fun isTransitioning(): Boolean = isBackgroundTransition
    
    override fun dispose() {
        super.dispose()
        
        currentBackgroundBitmap?.recycle()
        nextBackgroundBitmap?.recycle()
        currentBackgroundBitmap = null
        nextBackgroundBitmap = null
        
        Log.d("BackgroundRenderer", "Система фонов освобождена")
    }
} 