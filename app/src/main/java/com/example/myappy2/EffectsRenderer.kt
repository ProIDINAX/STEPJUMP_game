package com.example.myappy2

import android.content.Context
import android.graphics.*
import android.util.Log
import kotlin.math.*
import kotlin.random.Random

/**
 * Система управления визуальными эффектами и анимациями
 * Отвечает за частицы, взрывы, анимации переходов и другие эффекты
 */
class EffectsRenderer(context: Context) : SystemManager(context) {
    
    // === ЧАСТИЦЫ ВЗРЫВА БОССА ===
    private var bossDeathParticles = mutableListOf<BossDeathParticle>()
    private var jetParticles = mutableListOf<JetParticle>()
    private var isBossDeathEffectActive = false
    
    // === ЧАСТИЦЫ ВЗРЫВА БОМБЫ ===
    private var bombExplosionParticles = mutableListOf<BombExplosionParticle>()
    private var isBombExplosionActive = false
    private var bombExplosionStartTime = 0L
    private val bombExplosionDuration = 2000L
    private var bombExplosionCenterX = 0f
    private var bombExplosionCenterY = 0f
    
    // === ЧАСТИЦЫ BIO ЭФФЕКТА ===
    private var bioParticles = mutableListOf<BioParticle>()
    private var isBioEffectActive = false
    private var bioEffectStartTime = 0L
    private var bioEffectDuration = 2000L
    private val maxBioParticles = 50
    private var bioParticleSpawnTimer = 0L
    
    // === АНИМАЦИЯ ШТОРКИ ===
    private var curtainProgress = 0f // 0..1
    private var isCurtainActive = false
    private val curtainDuration = 1000L // 1 секунда
    private var curtainStartTime = 0L
    private val curtainPaint = Paint().apply {
        color = Color.BLACK
        style = Paint.Style.FILL
    }
    
    // === АНИМАЦИЯ ШТОРКИ СМЕРТИ ===
    private var isDeathCurtainActive = false
    private var deathCurtainProgress = 0f
    private var deathCurtainStartTime = 0L
    private val deathCurtainDuration = 1000L
    
    // === СТАРТОВАЯ ШТОРКА ===
    private var isStartCurtainActive = false
    private var startCurtainProgress = 0f
    private val startCurtainDuration = 1000L
    private var startCurtainStartTime = 0L
    
    // === ЧЕРНЫЙ ЭКРАН ===
    private var isBlackScreenActive = false
    private var blackScreenStartTime = 0L
    private val blackScreenDuration = 500L
    
    // === АНИМАЦИЯ СМЕРТИ ИГРОКА ===
    private var isDeathAnimationActive = false
    private var deathAnimationStartTime = 0L
    private val deathAnimationDuration = 1500L
    
    // === ТРЯСКА ЭКРАНА ===
    private var screenShakeIntensity = 0f
    private var screenShakeStartTime = 0L
    private var screenShakeDuration = 0L
    
    // === PAINT ОБЪЕКТЫ ===
    private val particlePaint = Paint().apply {
        isAntiAlias = true
    }
    
    private val blackPaint = Paint().apply {
        color = Color.BLACK
        style = Paint.Style.FILL
    }
    
    // === РАЗМЕРЫ ЭКРАНА ===
    private var screenWidth = 0
    private var screenHeight = 0
    
    /**
     * Классы данных для частиц
     */
    
    /**
     * Частица взрыва босса
     */
    data class BossDeathParticle(
        var x: Float,
        var y: Float,
        var velocityX: Float,
        var velocityY: Float,
        var alpha: Float = 1f,
        var scale: Float = 1f,
        var color: Int = Color.YELLOW,
        var lifeTime: Float = 0f,
        var maxLifeTime: Float = (4f + Math.random() * 6f).toFloat(),
        var gravity: Float = 50f
    ) {
        fun update(deltaTime: Float) {
            // Применяем гравитацию
            velocityY += gravity * deltaTime
            
            // Обновляем позицию
            x += velocityX * deltaTime
            y += velocityY * deltaTime
            lifeTime += deltaTime
            
            // Плавное исчезновение в конце жизни
            val lifeProgress = lifeTime / maxLifeTime
            if (lifeProgress > 0.8f) {
                val fadeProgress = (lifeProgress - 0.8f) / 0.2f
                alpha = (1f - fadeProgress).coerceIn(0f, 1f)
            }
            
            // Медленное уменьшение размера
            scale -= 0.05f * deltaTime
            
            // Добавляем небольшое замедление для реалистичности
            velocityX *= 0.995f
            velocityY *= 0.995f
        }
        
        fun isActive(): Boolean = alpha > 0f && scale > 0f && lifeTime < maxLifeTime
    }
    
    /**
     * Частица реактивной струи
     */
    data class JetParticle(
        var x: Float,
        var y: Float,
        var velocityX: Float,
        var velocityY: Float,
        var alpha: Float = 1f,
        var scale: Float = 1f,
        var color: Int = Color.rgb(255, 140, 0), // Оранжевый
        var lifeTime: Float = 0f,
        var maxLifeTime: Float = (0.5f + Math.random() * 1f).toFloat() // 0.5-1.5 секунды
    ) {
        fun update(deltaTime: Float) {
            x += velocityX * deltaTime
            y += velocityY * deltaTime
            lifeTime += deltaTime
            
            val lifeProgress = lifeTime / maxLifeTime
            alpha = (1f - lifeProgress).coerceIn(0f, 1f)
            scale = (1f - lifeProgress * 0.5f).coerceIn(0f, 1f)
            
            // Расширение струи
            velocityX *= 1.02f
            velocityY *= 1.02f
        }
        
        fun isActive(): Boolean = alpha > 0f && lifeTime < maxLifeTime
    }
    
    /**
     * Частица взрыва бомбы
     */
    data class BombExplosionParticle(
        var x: Float,
        var y: Float,
        var velocityX: Float,
        var velocityY: Float,
        var alpha: Float = 1f,
        var scale: Float = 1f,
        var color: Int = Color.rgb(255, 165, 0), // Оранжевый цвет
        var lifeTime: Float = 0f,
        var maxLifeTime: Float = (1.5f + Math.random() * 1.5f).toFloat(), // 1.5-3 секунды жизни
        var gravity: Float = 30f // Гравитация для реалистичности
    ) {
        fun update(deltaTime: Float) {
            // Применяем гравитацию
            velocityY += gravity * deltaTime
            
            // Обновляем позицию
            x += velocityX * deltaTime
            y += velocityY * deltaTime
            lifeTime += deltaTime
            
            // Плавное исчезновение в конце жизни
            val lifeProgress = lifeTime / maxLifeTime
            if (lifeProgress > 0.7f) {
                val fadeProgress = (lifeProgress - 0.7f) / 0.3f // 0.7-1.0 -> 0.0-1.0
                alpha = (1f - fadeProgress).coerceIn(0f, 1f)
            }
            
            // Медленное уменьшение размера
            scale -= 0.1f * deltaTime
            
            // Добавляем небольшое замедление для реалистичности
            velocityX *= 0.99f
            velocityY *= 0.99f
        }
        
        fun isActive(): Boolean = alpha > 0f && scale > 0f && lifeTime < maxLifeTime
    }
    
    /**
     * Частица BIO эффекта
     */
    data class BioParticle(
        var x: Float,
        var y: Float,
        var vx: Float, // Скорость по X
        var vy: Float, // Скорость по Y
        var alpha: Float, // Прозрачность
        var size: Float, // Размер частицы
        var life: Float, // Время жизни
        var maxLife: Float // Максимальное время жизни
    ) {
        fun update(deltaTime: Float) {
            x += vx * deltaTime
            y += vy * deltaTime
            life -= deltaTime * 1000f // Уменьшаем время жизни в миллисекундах
            alpha = (life / maxLife).coerceIn(0f, 1f) // Прозрачность зависит от оставшегося времени жизни
            size *= 0.99f // Постепенно уменьшаем размер
        }
        
        fun isDead(): Boolean = life <= 0f
    }
    
    override fun initialize() {
        super.initialize()
        Log.d("EffectsRenderer", "Система эффектов инициализирована")
    }
    
    /**
     * Устанавливает размеры экрана
     */
    fun setScreenSize(width: Int, height: Int) {
        screenWidth = width
        screenHeight = height
        Log.d("EffectsRenderer", "Размеры экрана установлены: ${width}x${height}")
    }
    
    override fun update(deltaTime: Long) {
        if (!isActive) return
        
        val deltaSeconds = deltaTime / 1000f
        
        updateBossDeathParticles(deltaSeconds)
        updateBombExplosionParticles(deltaSeconds)
        updateBioParticles(deltaSeconds)
        updateCurtainAnimations()
        updateScreenShake()
    }
    
    override fun render(canvas: Canvas, gameView: GameView) {
        if (!isActive) return
        
        // Применяем тряску экрана
        if (screenShakeIntensity > 0f) {
            val shakeX = (Random.nextFloat() - 0.5f) * screenShakeIntensity * 2f
            val shakeY = (Random.nextFloat() - 0.5f) * screenShakeIntensity * 2f
            canvas.translate(shakeX, shakeY)
        }
        
        // Рендерим частицы
        renderBossDeathParticles(canvas)
        renderJetParticles(canvas)
        renderBombExplosionParticles(canvas)
        renderBioParticles(canvas)
        
        // Восстанавливаем канвас после тряски
        if (screenShakeIntensity > 0f) {
            canvas.translate(0f, 0f) // Сброс трансформации
        }
        
        // Рендерим оверлеи (шторки, черный экран)
        renderCurtains(canvas)
        renderBlackScreen(canvas)
    }
    
    // === УПРАВЛЕНИЕ ЧАСТИЦАМИ ===
    
    /**
     * Создает взрыв босса в указанной точке
     */
    fun createBossDeathExplosion(centerX: Float, centerY: Float, particleCount: Int = 100) {
        bossDeathParticles.clear()
        
        for (i in 0 until particleCount) {
            val angle = Random.nextFloat() * 2f * PI.toFloat()
            val speed = 50f + Random.nextFloat() * 150f
            
            val particle = BossDeathParticle(
                x = centerX + Random.nextFloat() * 40f - 20f,
                y = centerY + Random.nextFloat() * 40f - 20f,
                velocityX = cos(angle) * speed,
                velocityY = sin(angle) * speed,
                color = when (Random.nextInt(4)) {
                    0 -> Color.YELLOW
                    1 -> Color.RED
                    2 -> Color.rgb(255, 165, 0) // Оранжевый
                    else -> Color.WHITE
                },
                scale = 0.5f + Random.nextFloat() * 1.5f
            )
            bossDeathParticles.add(particle)
        }
        
        isBossDeathEffectActive = true
        
        // Добавляем тряску экрана
        startScreenShake(15f, 2000L)
        
        Log.d("EffectsRenderer", "Создан взрыв босса в точке ($centerX, $centerY) с $particleCount частицами")
    }
    
    /**
     * Создает взрыв бомбы в указанной точке
     */
    fun createBombExplosion(centerX: Float, centerY: Float, particleCount: Int = 50) {
        bombExplosionParticles.clear()
        bombExplosionCenterX = centerX
        bombExplosionCenterY = centerY
        
        for (i in 0 until particleCount) {
            val angle = Random.nextFloat() * 2f * PI.toFloat()
            val speed = 30f + Random.nextFloat() * 100f
            
            val particle = BombExplosionParticle(
                x = centerX + Random.nextFloat() * 20f - 10f,
                y = centerY + Random.nextFloat() * 20f - 10f,
                velocityX = cos(angle) * speed,
                velocityY = sin(angle) * speed,
                color = when (Random.nextInt(3)) {
                    0 -> Color.rgb(255, 165, 0) // Оранжевый
                    1 -> Color.RED
                    else -> Color.YELLOW
                },
                scale = 0.3f + Random.nextFloat() * 1.0f
            )
            bombExplosionParticles.add(particle)
        }
        
        isBombExplosionActive = true
        bombExplosionStartTime = System.currentTimeMillis()
        
        // Добавляем небольшую тряску экрана
        startScreenShake(8f, 800L)
        
        Log.d("EffectsRenderer", "Создан взрыв бомбы в точке ($centerX, $centerY) с $particleCount частицами")
    }
    
    /**
     * Создает BIO эффект в указанной точке
     */
    fun createBioEffect(centerX: Float, centerY: Float) {
        bioParticles.clear()
        isBioEffectActive = true
        bioEffectStartTime = System.currentTimeMillis()
        
        // Создаем начальные частицы
        for (i in 0 until 20) {
            addBioParticle(centerX, centerY)
        }
        
        Log.d("EffectsRenderer", "Создан BIO эффект в точке ($centerX, $centerY)")
    }
    
    /**
     * Добавляет частицу BIO эффекта
     */
    private fun addBioParticle(centerX: Float, centerY: Float) {
        if (bioParticles.size >= maxBioParticles) return
        
        val angle = Random.nextFloat() * 2f * PI.toFloat()
        val speed = 20f + Random.nextFloat() * 40f
        val life = 1000f + Random.nextFloat() * 2000f // 1-3 секунды жизни
        
        val particle = BioParticle(
            x = centerX + Random.nextFloat() * 30f - 15f,
            y = centerY + Random.nextFloat() * 30f - 15f,
            vx = cos(angle) * speed,
            vy = sin(angle) * speed - 30f, // Небольшая тяга вверх
            alpha = 0.7f + Random.nextFloat() * 0.3f,
            size = 3f + Random.nextFloat() * 8f,
            life = life,
            maxLife = life
        )
        
        bioParticles.add(particle)
    }
    
    // === ОБНОВЛЕНИЕ ЧАСТИЦ ===
    
    private fun updateBossDeathParticles(deltaTime: Float) {
        if (!isBossDeathEffectActive) return
        
        bossDeathParticles.removeAll { particle ->
            particle.update(deltaTime)
            !particle.isActive()
        }
        
        // Деактивируем эффект, если частиц не осталось
        if (bossDeathParticles.isEmpty()) {
            isBossDeathEffectActive = false
        }
    }
    
    private fun updateBombExplosionParticles(deltaTime: Float) {
        if (!isBombExplosionActive) return
        
        val currentTime = System.currentTimeMillis()
        if (currentTime - bombExplosionStartTime > bombExplosionDuration) {
            isBombExplosionActive = false
            bombExplosionParticles.clear()
            return
        }
        
        bombExplosionParticles.removeAll { particle ->
            particle.update(deltaTime)
            !particle.isActive()
        }
    }
    
    private fun updateBioParticles(deltaTime: Float) {
        if (!isBioEffectActive) return
        
        val currentTime = System.currentTimeMillis()
        if (currentTime - bioEffectStartTime > bioEffectDuration) {
            isBioEffectActive = false
            bioParticles.clear()
            return
        }
        
        // Обновляем существующие частицы
        bioParticles.removeAll { particle ->
            particle.update(deltaTime)
            particle.isDead()
        }
        
        // Создаем новые частицы
        if (bioParticles.size < maxBioParticles && currentTime - bioParticleSpawnTimer > 50) {
            // Позиция создания новых частиц может быть передана извне
            bioParticleSpawnTimer = currentTime
        }
    }
    
    // === АНИМАЦИИ ШТОРОК ===
    
    private fun updateCurtainAnimations() {
        val currentTime = System.currentTimeMillis()
        
        // Обновляем обычную шторку
        if (isCurtainActive) {
            val elapsed = currentTime - curtainStartTime
            curtainProgress = min(1f, elapsed.toFloat() / curtainDuration)
            if (curtainProgress >= 1f) {
                isCurtainActive = false
            }
        }
        
        // Обновляем шторку смерти
        if (isDeathCurtainActive) {
            val elapsed = currentTime - deathCurtainStartTime
            deathCurtainProgress = min(1f, elapsed.toFloat() / deathCurtainDuration)
            if (deathCurtainProgress >= 1f) {
                isDeathCurtainActive = false
            }
        }
        
        // Обновляем стартовую шторку
        if (isStartCurtainActive) {
            val elapsed = currentTime - startCurtainStartTime
            startCurtainProgress = min(1f, elapsed.toFloat() / startCurtainDuration)
            if (startCurtainProgress >= 1f) {
                isStartCurtainActive = false
            }
        }
    }
    
    private fun updateScreenShake() {
        if (screenShakeIntensity <= 0f) return
        
        val currentTime = System.currentTimeMillis()
        val elapsed = currentTime - screenShakeStartTime
        
        if (elapsed >= screenShakeDuration) {
            screenShakeIntensity = 0f
        } else {
            // Плавно уменьшаем интенсивность тряски
            val progress = elapsed.toFloat() / screenShakeDuration
            val initialIntensity = screenShakeIntensity
            screenShakeIntensity = initialIntensity * (1f - progress)
        }
    }
    
    // === РЕНДЕРИНГ ЧАСТИЦ ===
    
    private fun renderBossDeathParticles(canvas: Canvas) {
        if (!isBossDeathEffectActive || bossDeathParticles.isEmpty()) return
        
        bossDeathParticles.forEach { particle ->
            particlePaint.color = particle.color
            particlePaint.alpha = (particle.alpha * 255).toInt()
            val size = particle.scale * 12f
            canvas.drawCircle(particle.x, particle.y, size, particlePaint)
        }
    }
    
    private fun renderJetParticles(canvas: Canvas) {
        if (jetParticles.isEmpty()) return
        
        jetParticles.forEach { particle ->
            particlePaint.color = particle.color
            particlePaint.alpha = (particle.alpha * 255).toInt()
            val size = particle.scale * 8f
            canvas.drawCircle(particle.x, particle.y, size, particlePaint)
        }
    }
    
    private fun renderBombExplosionParticles(canvas: Canvas) {
        if (!isBombExplosionActive || bombExplosionParticles.isEmpty()) return
        
        bombExplosionParticles.forEach { particle ->
            particlePaint.color = particle.color
            particlePaint.alpha = (particle.alpha * 255).toInt()
            val size = particle.scale * 8f
            canvas.drawCircle(particle.x, particle.y, size, particlePaint)
        }
    }
    
    private fun renderBioParticles(canvas: Canvas) {
        if (!isBioEffectActive || bioParticles.isEmpty()) return
        
        particlePaint.color = Color.GREEN
        
        bioParticles.forEach { particle ->
            particlePaint.alpha = (particle.alpha * 150).toInt()
            canvas.drawCircle(particle.x, particle.y, particle.size, particlePaint)
        }
    }
    
    // === РЕНДЕРИНГ ОВЕРЛЕЕВ ===
    
    private fun renderCurtains(canvas: Canvas) {
        // Эффект шторки завершения уровня (вертикальная)
        if (isCurtainActive && curtainProgress > 0f) {
            val curtainHeight = (screenHeight / 2f) * curtainProgress
            // Верхняя шторка
            canvas.drawRect(0f, 0f, screenWidth.toFloat(), curtainHeight, curtainPaint)
            // Нижняя шторка
            canvas.drawRect(0f, screenHeight - curtainHeight, screenWidth.toFloat(), screenHeight.toFloat(), curtainPaint)
            
            // Горизонтальная шторка (слева и справа)
            val curtainWidth = (screenWidth / 2f) * curtainProgress
            // Левая шторка
            canvas.drawRect(0f, 0f, curtainWidth, screenHeight.toFloat(), curtainPaint)
            // Правая шторка
            canvas.drawRect(screenWidth - curtainWidth, 0f, screenWidth.toFloat(), screenHeight.toFloat(), curtainPaint)
        }
        
        // Эффект шторки смерти (слева и справа)
        if (isDeathCurtainActive && deathCurtainProgress > 0f) {
            val curtainWidth = (screenWidth / 2f) * deathCurtainProgress
            // Левая шторка
            canvas.drawRect(0f, 0f, curtainWidth, screenHeight.toFloat(), curtainPaint)
            // Правая шторка
            canvas.drawRect(screenWidth - curtainWidth, 0f, screenWidth.toFloat(), screenHeight.toFloat(), curtainPaint)
        }
        
        // Стартовая шторка
        if (isStartCurtainActive && startCurtainProgress > 0f) {
            val curtainWidth = (screenWidth / 2f) * startCurtainProgress
            canvas.drawRect(0f, 0f, curtainWidth, screenHeight.toFloat(), curtainPaint)
            canvas.drawRect(screenWidth - curtainWidth, 0f, screenWidth.toFloat(), screenHeight.toFloat(), curtainPaint)
        }
    }
    
    private fun renderBlackScreen(canvas: Canvas) {
        if (isBlackScreenActive) {
            canvas.drawRect(0f, 0f, screenWidth.toFloat(), screenHeight.toFloat(), blackPaint)
        }
    }
    
    // === УПРАВЛЕНИЕ АНИМАЦИЯМИ ===
    
    /**
     * Запускает анимацию шторки
     */
    fun startCurtainAnimation() {
        isCurtainActive = true
        curtainStartTime = System.currentTimeMillis()
        curtainProgress = 0f
        Log.d("EffectsRenderer", "Запущена анимация шторки")
    }
    
    /**
     * Запускает анимацию шторки смерти
     */
    fun startDeathCurtain() {
        isDeathCurtainActive = true
        deathCurtainStartTime = System.currentTimeMillis()
        deathCurtainProgress = 0f
        Log.d("EffectsRenderer", "Запущена анимация шторки смерти")
    }
    
    /**
     * Запускает стартовую анимацию шторки
     */
    fun startStartCurtain() {
        isStartCurtainActive = true
        startCurtainStartTime = System.currentTimeMillis()
        startCurtainProgress = 0f
        Log.d("EffectsRenderer", "Запущена стартовая анимация шторки")
    }
    
    /**
     * Активирует черный экран
     */
    fun activateBlackScreen() {
        isBlackScreenActive = true
        blackScreenStartTime = System.currentTimeMillis()
        Log.d("EffectsRenderer", "Активирован черный экран")
    }
    
    /**
     * Деактивирует черный экран
     */
    fun deactivateBlackScreen() {
        isBlackScreenActive = false
        Log.d("EffectsRenderer", "Деактивирован черный экран")
    }
    
    /**
     * Запускает тряску экрана
     */
    fun startScreenShake(intensity: Float, duration: Long) {
        screenShakeIntensity = intensity
        screenShakeStartTime = System.currentTimeMillis()
        screenShakeDuration = duration
        Log.d("EffectsRenderer", "Запущена тряска экрана: интенсивность=$intensity, длительность=${duration}мс")
    }
    
    /**
     * Останавливает тряску экрана
     */
    fun stopScreenShake() {
        screenShakeIntensity = 0f
        Log.d("EffectsRenderer", "Остановлена тряска экрана")
    }
    
    // === ГЕТТЕРЫ ===
    
    fun isCurtainActive(): Boolean = isCurtainActive
    fun isDeathCurtainActive(): Boolean = isDeathCurtainActive
    fun isStartCurtainActive(): Boolean = isStartCurtainActive
    fun isBlackScreenActive(): Boolean = isBlackScreenActive
    fun isBossDeathEffectActive(): Boolean = isBossDeathEffectActive
    fun isBombExplosionActive(): Boolean = isBombExplosionActive
    fun isBioEffectActive(): Boolean = isBioEffectActive
    
    fun getCurtainProgress(): Float = curtainProgress
    fun getDeathCurtainProgress(): Float = deathCurtainProgress
    fun getStartCurtainProgress(): Float = startCurtainProgress
    fun getScreenShakeIntensity(): Float = screenShakeIntensity
    
    override fun dispose() {
        super.dispose()
        
        // Очищаем все списки частиц
        bossDeathParticles.clear()
        jetParticles.clear()
        bombExplosionParticles.clear()
        bioParticles.clear()
        
        Log.d("EffectsRenderer", "Система эффектов освобождена")
    }
} 