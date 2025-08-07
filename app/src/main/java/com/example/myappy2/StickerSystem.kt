package com.example.myappy2

import android.content.Context
import android.graphics.*
import android.media.MediaPlayer
import android.os.Handler
import com.example.myappy2.model.StickerEffect
import kotlin.math.*
import kotlin.random.Random

/**
 * Система управления стикерами и их эффектами
 */
interface BombExplosionListener {
    fun onBombExploded(row: Int, col: Int, isPlayerOnBomb: Boolean)
}

interface BioEffectListener {
    fun onBioEffectActivated()
}

interface WeedEffectListener {
    fun onWeedEffectActivated()
}

interface FlyEffectListener {
    fun onFlyEffectActivated()
    fun onFlyEffectStopped()
}

class StickerSystem(context: Context, private val handler: Handler) : SystemManager(context) {
    
    private var bombExplosionListener: BombExplosionListener? = null
    private var bioEffectListener: BioEffectListener? = null
    private var weedEffectListener: WeedEffectListener? = null
    private var flyEffectListener: FlyEffectListener? = null
    
    fun setBombExplosionListener(listener: BombExplosionListener) {
        bombExplosionListener = listener
    }
    
    fun setBioEffectListener(listener: BioEffectListener) {
        bioEffectListener = listener
    }
    
    fun setWeedEffectListener(listener: WeedEffectListener) {
        weedEffectListener = listener
    }
    
    fun setFlyEffectListener(listener: FlyEffectListener) {
        flyEffectListener = listener
    }
    
    // === АКТИВНЫЕ ЭФФЕКТЫ ===
    private var activeStickerEffects = mutableListOf<ActiveStickerEffect>()
    
    // === FLY ЭФФЕКТ ===
    private var isFlyModeActive = false
    private var flyMusicPlayer: MediaPlayer? = null
    private var hasFlyGenerated = false
    private var flyStartTime = 0L
    private val flyScrollSpeedMultiplier = 6f
    private var flyFixedX = 0f
    private var flyFixedY = 0f
    private var shouldActivateFly = false
    
    // === WEED ЭФФЕКТ ===
    private var isWeedModeActive = false
    private var weedStartTime = 0L
    private var weedDuration = 0L
    private var weedOverlayBitmap: Bitmap? = null
    private var weedOverlayAlpha = 0f
    private var weedMaxAlpha = 0.2f
    private var isWeedFadingIn = false
    private var isWeedFadingOut = false
    private var weedFadeStartTime = 0L
    private val weedFadeInDuration = 1000L
    private val weedFadeOutDuration = 3000L
    private val weedRotationDuration = 13000L
    private var weedSoundPlayer: MediaPlayer? = null
    private var weedRotationAngle = 0f
    private val weedRotationSpeed = 10f
    
    // === ZOOM ЭФФЕКТ ===
    private var isZoomModeActive = false
    private var zoomStartTime = 0L
    private var zoomEndTime = 0L
    private val zoomDuration = 18000L
    private var zoomScale = 1f
    private val zoomMinScale = 0.6f
    private var zoomCenterX = 0f
    private var zoomCenterY = 0f
    private var zoomPhase = 0
    private var zoomReturnScale = 0.7f
    private var isZoomReturningFromDeath = false
    private var zoomDeathReturnStartTime = 0L
    private var zoomDeathReturnStartScale = 1f // Добавляем начальный масштаб для возврата
    private val zoomDeathReturnDuration = 500L // Быстрый возврат за 500мс
    
    // === PSILO ЭФФЕКТ ===
    private var isPsiloModeActive = false
    private var psiloStartTime = 0L
    private val psiloDuration = 8000L
    private val psiloFadeInDuration = 1000L
    private val psiloFadeOutDuration = 1000L
    private var psiloIntensity = 0f
    private var psiloMusicPlayer: MediaPlayer? = null
    private var psiloInvulnerabilityActive = false // Флаг неуязвимости
    
    // === ALCO ЭФФЕКТ ===
    private var isAlcoModeActive = false
    private var alcoStartTime = 0L
    private val alcoDuration = 13000L
    private val alcoFadeInDuration = 1000L
    private val alcoFadeOutDuration = 1000L
    private var alcoIntensity = 0f
    private var alcoMusicPlayer: MediaPlayer? = null
    private var alcoPulsePhase = 0f
    
    // === BIO ЭФФЕКТ ===
    private var isBioEffectActive = false
    private var bioEffectStartTime = 0L
    private var bioEffectDuration = 2000L
    private var bioParticles = mutableListOf<BioParticle>()
    private val maxBioParticles = 50
    private var bioParticleSpawnTimer = 0L
    
    // === BOMB ЭФФЕКТ ===
    private var activeBombs = mutableListOf<BombData>()
    private val bombExplosionDelay = 3000L
    private var bombExplosionParticles = mutableListOf<BombExplosionParticle>()
    private var isBombExplosionActive = false
    private var bombExplosionStartTime = 0L
    private val bombExplosionDuration = 2000L
    private var bombExplosionCenterX = 0f
    private var bombExplosionCenterY = 0f
    
    // === DICE POPUP ===
    private var dicePopupText: String? = null
    private var dicePopupStartTime: Long = 0L
    private val dicePopupDuration = 800L
    private val dicePopupFadeDuration = 150L
    private var pendingDiceEffect: StickerEffect? = null
    private var pendingDicePopupText: String? = null
    private val diceSoundDelay = 800L
    
    // === СОСТОЯНИЕ МУЗЫКИ ===
    private var wasFlyMusicPlaying = false
    private var wasWeedMusicPlaying = false
    private var wasPsiloMusicPlaying = false
    private var wasAlcoMusicPlaying = false
    private var flyMusicPosition = 0
    private var weedMusicPosition = 0
    private var psiloMusicPosition = 0
    private var alcoMusicPosition = 0
    
    // === ОТСЛЕЖИВАНИЕ СТИКЕРОВ ===
    private var lastWeedStickerRow = -1
    private var lastPsiloStickerRow = -1
    private var lastAlcoStickerRow = -1
    
    // === КЛАССЫ ДАННЫХ ===
    
    /**
     * Активный эффект стикера
     */
    data class ActiveStickerEffect(
        val speedMultiplier: Float,
        val endTime: Long
    )
    
    /**
     * Данные бомбы
     */
    data class BombData(
        val row: Int,
        val col: Int,
        val activationTime: Long,
        val explosionTime: Long,
        var isActive: Boolean = true
    )
    
    /**
     * Частица взрыва бомбы (огненная)
     */
    data class BombExplosionParticle(
        var x: Float,
        var y: Float,
        var velocityX: Float,
        var velocityY: Float,
        var alpha: Float = 1f,
        var scale: Float = 1f,
        var color: Int = Color.rgb(255, 165, 0),
        var lifeTime: Float = 0f,
        var maxLifeTime: Float = (0.8f + Math.random() * 0.8f).toFloat(), // Уменьшили время жизни
        var gravity: Float = -50f, // Отрицательная гравитация - частицы поднимаются вверх
        var flickerPhase: Float = 0f // Фаза мерцания для огненного эффекта
    ) {
        fun update(deltaTime: Float) {
            // Огненные частицы разлетаются во все стороны
            velocityY += gravity * deltaTime
            velocityX += (kotlin.random.Random.nextFloat() - 0.5f) * 15f * deltaTime // Небольшое случайное движение
            
            x += velocityX * deltaTime
            y += velocityY * deltaTime
            lifeTime += deltaTime
            
            // Мерцание огня
            flickerPhase += deltaTime * 15f
            val flicker = 0.7f + 0.3f * kotlin.math.sin(flickerPhase)
            
            val lifeProgress = lifeTime / maxLifeTime
            if (lifeProgress > 0.5f) {
                val fadeProgress = (lifeProgress - 0.5f) / 0.5f
                alpha = (1f - fadeProgress).coerceIn(0f, 1f) * flicker
            } else {
                alpha = flicker
            }
            
            // Постепенное уменьшение размера
            scale = (1f - lifeProgress * 0.5f).coerceIn(0.1f, 1f)
            
            // Замедление движения
            velocityX *= 0.95f
            velocityY *= 0.95f
        }
        
        fun isActive(): Boolean = alpha > 0f && scale > 0.1f && lifeTime < maxLifeTime
    }
    
    /**
     * Частица BIO эффекта
     */
    data class BioParticle(
        var x: Float,
        var y: Float,
        var vx: Float,
        var vy: Float,
        var alpha: Float,
        var size: Float,
        var life: Float,
        var maxLife: Float
    ) {
        fun update(deltaTime: Float) {
            x += vx * deltaTime
            y += vy * deltaTime
            life -= deltaTime * 1000f
            alpha = (life / maxLife).coerceIn(0f, 1f)
            size *= 0.99f
        }
        
        fun isDead(): Boolean = life <= 0f
    }
    
    // === МЕТОДЫ УПРАВЛЕНИЯ ===
    
    override fun initialize() {
        super.initialize()
        android.util.Log.d("StickerSystem", "Система стикеров инициализирована")
    }
    
    override fun update(deltaTime: Long) {
        if (!isActive) return
        
        updateWeedMode()
        updateZoomMode()
        updatePsiloMode()
        updateAlcoMode()
        updateBioEffect(deltaTime / 1000f)
        updateBombs()
        updateBombExplosions(deltaTime / 1000f)
        updateDicePopup()
        updateActiveStickerEffects()
    }
    
    override fun render(canvas: Canvas, gameView: GameView) {
        if (!isActive) return
        
        renderBioParticles(canvas)
        renderBombExplosionParticles(canvas)
        renderDicePopup(canvas, gameView)
    }
    
    // === МЕТОДЫ ЭФФЕКТОВ ===
    
    private fun updateWeedMode() {
        if (!isWeedModeActive) return
        
        val currentTime = System.currentTimeMillis()
        
        // ПЛАВНОЕ ПОСТОЯННОЕ вращение фона (10 градусов в секунду)
        val elapsed = currentTime - weedStartTime
        weedRotationAngle = (elapsed / 1000f) * 10f // 10 градусов в секунду = полный оборот за 36 сек
        
        // Логика fade-in и fade-out
        if (isWeedFadingIn) {
            val fadeElapsed = currentTime - weedFadeStartTime
            val progress = (fadeElapsed / weedFadeInDuration.toFloat()).coerceIn(0f, 1f)
            weedOverlayAlpha = weedMaxAlpha * progress
            
            if (progress >= 1f) {
                isWeedFadingIn = false
                // После fade-in остаемся на максимальной прозрачности
                weedOverlayAlpha = weedMaxAlpha
            }
        } else if (isWeedFadingOut) {
            val fadeElapsed = currentTime - weedFadeStartTime
            val progress = (fadeElapsed / weedFadeOutDuration.toFloat()).coerceIn(0f, 1f)
            weedOverlayAlpha = weedMaxAlpha * (1f - progress)
            
            if (progress >= 1f) {
                stopWeedMode()
            }
        } else {
            // В промежуточном состоянии (между fade-in и fade-out) остаемся на максимальной прозрачности
            weedOverlayAlpha = weedMaxAlpha
        }
    }
    
    private fun updateZoomReturnAnimation() {
        val currentTime = System.currentTimeMillis()
        val elapsed = currentTime - zoomDeathReturnStartTime
        val progress = (elapsed / zoomDeathReturnDuration.toFloat()).coerceIn(0f, 1f)
        // Более плавная анимация возврата
        val easeOut = 1f - (1f - progress) * (1f - progress) * (1f - progress)
        
        zoomScale = zoomDeathReturnStartScale + (1f - zoomDeathReturnStartScale) * easeOut
        
        if (progress >= 1f) {
            isZoomReturningFromDeath = false
            isZoomModeActive = false
            zoomScale = 1f
            zoomPhase = 0
        }
    }
    
    private fun updateZoomMode() {
        if (!isZoomModeActive && !isZoomReturningFromDeath) {
            return
        }
        
        val currentTime = System.currentTimeMillis()
        
        if (isZoomReturningFromDeath) {
            updateZoomReturnAnimation()
            return // ВАЖНО: выходим здесь, не выполняем обычную логику ZOOM
        }
        
        // Обычная логика ZOOM (только если НЕ возвращаемся от смерти)
        val totalElapsedTime = currentTime - zoomStartTime
        val progress = (totalElapsedTime / zoomDuration.toFloat()).coerceIn(0f, 1f)
        
        if (progress < 0.4f && zoomPhase == 0) {
            val zoomProgress = progress / 0.4f
            val easeIn = 1f - (1f - zoomProgress) * (1f - zoomProgress)
            val targetScale = zoomMinScale
            val startScale = if (zoomScale > 1f) 1f else zoomScale
            zoomScale = startScale - (startScale - targetScale) * easeIn
        } else if (progress >= 0.4f && progress < 1f) {
            zoomPhase = 1
            val zoomProgress = (progress - 0.4f) / 0.6f
            val easeOut = zoomProgress * zoomProgress
            zoomScale = zoomMinScale + (1.0f - zoomMinScale) * easeOut
        } else if (progress >= 1f) {
            isZoomModeActive = false
            zoomScale = 1f
            zoomPhase = 0
        }
    }
    
    private fun updatePsiloMode() {
        if (!isPsiloModeActive) return
        
        val currentTime = System.currentTimeMillis()
        val elapsed = currentTime - psiloStartTime
        val totalDuration = psiloDuration + psiloFadeInDuration + psiloFadeOutDuration
        
        when {
            elapsed < psiloFadeInDuration -> {
                psiloIntensity = elapsed / psiloFadeInDuration.toFloat()
            }
            elapsed < psiloDuration + psiloFadeInDuration -> {
                psiloIntensity = 1f
            }
            elapsed < totalDuration -> {
                val fadeProgress = (elapsed - psiloDuration - psiloFadeInDuration) / psiloFadeOutDuration.toFloat()
                psiloIntensity = 1f - fadeProgress
            }
            else -> {
                stopPsiloMode()
            }
        }
    }
    
    private fun updateAlcoMode() {
        if (!isAlcoModeActive) return
        
        val currentTime = System.currentTimeMillis()
        val elapsed = currentTime - alcoStartTime
        val totalDuration = alcoDuration + alcoFadeInDuration + alcoFadeOutDuration
        
        when {
            elapsed < alcoFadeInDuration -> {
                alcoIntensity = elapsed / alcoFadeInDuration.toFloat()
            }
            elapsed < alcoDuration + alcoFadeInDuration -> {
                alcoIntensity = 1f
            }
            elapsed < totalDuration -> {
                val fadeProgress = (elapsed - alcoDuration - alcoFadeInDuration) / alcoFadeOutDuration.toFloat()
                alcoIntensity = 1f - fadeProgress
            }
            else -> {
                stopAlcoMode()
            }
        }
        
        // Обновление пульсации
        alcoPulsePhase = (currentTime / 1000f) % (2f * PI.toFloat())
    }
    
    private fun updateBioEffect(deltaTime: Float) {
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
            // Создать новую частицу (реализация зависит от GameView)
            bioParticleSpawnTimer = currentTime
        }
    }
    
    private fun updateBombExplosions(deltaTime: Float) {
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
    
    private fun updateDicePopup() {
        // Проверяем, нужно ли активировать отложенный эффект DICE
        pendingDiceEffect?.let { effect ->
            val elapsed = System.currentTimeMillis() - dicePopupStartTime
            if (elapsed >= diceSoundDelay) {
                // Активируем отложенный эффект
                // Здесь должен быть вызов GameView для применения эффекта
                pendingDiceEffect = null
            }
        }
    }
    
    private fun updateActiveStickerEffects() {
        val currentTime = System.currentTimeMillis()
        activeStickerEffects.removeAll { it.endTime < currentTime }
    }
    
    // === МЕТОДЫ РЕНДЕРИНГА ===
    
    private fun renderBioParticles(canvas: Canvas) {
        if (!isBioEffectActive || bioParticles.isEmpty()) return
        
        val paint = Paint().apply {
            color = Color.GREEN // Простой зелёный цвет
            isAntiAlias = true
        }
        
        bioParticles.forEach { particle ->
            paint.alpha = (particle.alpha * 255).toInt() // Простая прозрачность
            canvas.drawCircle(particle.x, particle.y, particle.size, paint)
        }
    }
    
    private fun renderBombExplosionParticles(canvas: Canvas) {
        if (!isBombExplosionActive || bombExplosionParticles.isEmpty()) {
            return
        }
        
        val paint = Paint().apply {
            isAntiAlias = true
        }
        
        bombExplosionParticles.forEach { particle ->
            paint.color = particle.color
            paint.alpha = (particle.alpha * 255).toInt()
            val size = particle.scale * 6f // Уменьшили размер для более мелких частиц
            canvas.drawCircle(particle.x, particle.y, size, paint)
        }
    }
    
    private fun renderDicePopup(canvas: Canvas, gameView: GameView) {
        dicePopupText?.let { text ->
            val elapsed = System.currentTimeMillis() - dicePopupStartTime
            if (elapsed < dicePopupDuration) {
                val alpha = when {
                    elapsed < dicePopupFadeDuration -> (elapsed.toFloat() / dicePopupFadeDuration)
                    elapsed > dicePopupDuration - dicePopupFadeDuration -> 
                        ((dicePopupDuration - elapsed).toFloat() / dicePopupFadeDuration)
                    else -> 1f
                }.coerceIn(0f, 1f)
                
                val scale = when {
                    elapsed < dicePopupFadeDuration -> 1.5f - (elapsed.toFloat() / dicePopupFadeDuration) * 0.3f
                    else -> 1.2f
                }
                
                val paint = Paint().apply {
                    color = Color.WHITE
                    textSize = 96f * scale
                    textAlign = Paint.Align.CENTER
                    isFakeBoldText = true
                    isAntiAlias = true
                    this.alpha = (alpha * 200).toInt()
                    setShadowLayer(8f, 0f, 0f, Color.BLACK)
                }
                
                // Получаем размеры экрана от GameView
                val screenWidth = gameView.width
                val screenHeight = gameView.height
                canvas.drawText(text, screenWidth / 2f, screenHeight / 2f, paint)
            } else {
                dicePopupText = null
            }
        }
    }
    
    // === МЕТОДЫ АКТИВАЦИИ ЭФФЕКТОВ ===
    
    fun activateFlyMode() {
        if (isFlyModeActive) return
        
        isFlyModeActive = true
        flyStartTime = System.currentTimeMillis()
        
        // Уведомляем GameView о необходимости запустить FLY режим
        flyEffectListener?.onFlyEffectActivated()
        
        try {
            flyMusicPlayer = MediaPlayer.create(context, R.raw.fly_music).apply {
                isLooping = true
                start()
            }
        } catch (e: Exception) {
            android.util.Log.e("StickerSystem", "Ошибка воспроизведения музыки FLY: ${e.message}")
        }
    }
    
    fun stopFlyMode() {
        if (!isFlyModeActive) return
        
        isFlyModeActive = false
        
        // Уведомляем GameView о необходимости остановить FLY режим
        flyEffectListener?.onFlyEffectStopped()
        
        flyMusicPlayer?.let {
            try {
                it.stop()
                it.release()
            } catch (e: Exception) {
                android.util.Log.e("StickerSystem", "Ошибка остановки музыки FLY: ${e.message}")
            }
        }
        flyMusicPlayer = null
    }
    
    /**
     * Останавливает FLY режим без вызова callback (для прямого вызова из GameView)
     */
    fun stopFlyModeDirect() {
        if (!isFlyModeActive) return
        
        isFlyModeActive = false
        
        // НЕ вызываем callback, чтобы избежать бесконечного цикла
        
        flyMusicPlayer?.let {
            try {
                it.stop()
                it.release()
            } catch (e: Exception) {
                android.util.Log.e("StickerSystem", "Ошибка остановки музыки FLY: ${e.message}")
            }
        }
        flyMusicPlayer = null
    }
    
    fun activateWeedMode() {
        android.util.Log.e("StickerSystem", "🌿 WEED АКТИВАЦИЯ ВЫЗВАНА!")
        if (isWeedModeActive) {
            android.util.Log.e("StickerSystem", "🌿 WEED УЖЕ АКТИВЕН!")
            return
        }
        
        android.util.Log.e("StickerSystem", "🌿 WEED АКТИВИРУЕТСЯ!")
        isWeedModeActive = true
        weedStartTime = System.currentTimeMillis()
        isWeedFadingIn = true
        weedFadeStartTime = System.currentTimeMillis()
        weedDuration = 15000L // Устанавливаем базовую длительность
        
        // Уведомляем GameView о необходимости загрузить WEED фон
        weedEffectListener?.onWeedEffectActivated()
        
        try {
            weedSoundPlayer = MediaPlayer.create(context, R.raw.weed_music).apply {
                setOnCompletionListener {
                    // Когда музыка заканчивается, запускаем fade-out
                    if (isWeedModeActive) {
                        isWeedFadingOut = true
                        weedFadeStartTime = System.currentTimeMillis()
                    }
                }
                start()
            }
            weedDuration = weedSoundPlayer?.duration?.toLong() ?: 10000L
        } catch (e: Exception) {
            android.util.Log.e("StickerSystem", "Ошибка воспроизведения музыки WEED: ${e.message}")
            weedDuration = 10000L
        }
    }
    
    fun activatePsiloMode() {
        val currentTime = System.currentTimeMillis()
        
        if (isPsiloModeActive) {
            // Если эффект уже активен, продлеваем время
            psiloStartTime = currentTime
            android.util.Log.d("StickerSystem", "🍄 Продлен стикер PSILO - время эффекта увеличено!")
            // НЕ создаём новый MediaPlayer если музыка уже играет
            return
        } else {
            // Начинаем новый эффект
            isPsiloModeActive = true
            psiloStartTime = currentTime
            psiloIntensity = 0f
            psiloInvulnerabilityActive = true
            android.util.Log.d("StickerSystem", "🍄 Активирован стикер PSILO - анаглиф эффект + неуязвимость + бомбермен!")
        }
        
        // Останавливаем предыдущий проигрыватель если есть
        psiloMusicPlayer?.let {
            try {
                it.stop()
                it.release()
            } catch (e: Exception) {
                android.util.Log.e("StickerSystem", "Ошибка остановки предыдущей музыки PSILO: ${e.message}")
            }
        }
        
        try {
            psiloMusicPlayer = MediaPlayer.create(context, R.raw.psilo_music).apply {
                isLooping = true
                start()
            }
        } catch (e: Exception) {
            android.util.Log.e("StickerSystem", "Ошибка воспроизведения музыки PSILO: ${e.message}")
        }
    }
    
    fun activateAlcoMode() {
        val currentTime = System.currentTimeMillis()
        
        if (isAlcoModeActive) {
            // Если эффект уже активен, продлеваем время
            alcoStartTime = currentTime
            android.util.Log.d("StickerSystem", "🍺 Продлен стикер ALCO - время неуязвимости увеличено!")
            // НЕ создаём новый MediaPlayer если музыка уже играет
            return
        } else {
            // Начинаем новый эффект
            isAlcoModeActive = true
            alcoStartTime = currentTime
            alcoIntensity = 0f
            alcoPulsePhase = 0f
            android.util.Log.d("StickerSystem", "🍺 Активирован стикер ALCO - неуязвимость на 15 секунд!")
        }
        
        // Останавливаем предыдущий проигрыватель если есть
        alcoMusicPlayer?.let {
            try {
                it.stop()
                it.release()
            } catch (e: Exception) {
                android.util.Log.e("StickerSystem", "Ошибка остановки предыдущей музыки ALCO: ${e.message}")
            }
        }
        
        try {
            alcoMusicPlayer = MediaPlayer.create(context, R.raw.alco_music).apply {
                isLooping = true
                start()
            }
        } catch (e: Exception) {
            android.util.Log.e("StickerSystem", "Ошибка воспроизведения музыки ALCO: ${e.message}")
        }
    }
    
    private fun stopWeedMode() {
        isWeedModeActive = false
        isWeedFadingIn = false
        isWeedFadingOut = false
        weedOverlayAlpha = 0f
        weedRotationAngle = 0f
        
        weedSoundPlayer?.let {
            try {
                it.stop()
                it.release()
            } catch (e: Exception) {
                android.util.Log.e("StickerSystem", "Ошибка остановки музыки WEED: ${e.message}")
            }
        }
        weedSoundPlayer = null
    }
    
    fun stopPsiloMode() {
        isPsiloModeActive = false
        psiloIntensity = 0f
        psiloInvulnerabilityActive = false
        
        psiloMusicPlayer?.let {
            try {
                it.stop()
                it.release()
            } catch (e: Exception) {
                android.util.Log.e("StickerSystem", "Ошибка остановки музыки PSILO: ${e.message}")
            }
        }
        psiloMusicPlayer = null
        
        android.util.Log.d("StickerSystem", "PSILO режим остановлен - неуязвимость деактивирована")
    }
    
    private fun stopAlcoMode() {
        isAlcoModeActive = false
        alcoIntensity = 0f
        alcoPulsePhase = 0f
        
        alcoMusicPlayer?.let {
            try {
                it.stop()
                it.release()
            } catch (e: Exception) {
                android.util.Log.e("StickerSystem", "Ошибка остановки музыки ALCO: ${e.message}")
            }
        }
        alcoMusicPlayer = null
        
        android.util.Log.d("StickerSystem", "ALCO режим остановлен")
    }
    
    fun activateZoomMode() {
        android.util.Log.e("StickerSystem", "🔍 ZOOM АКТИВАЦИЯ ВЫЗВАНА!")
        val currentTime = System.currentTimeMillis()
        
        if (isZoomModeActive && zoomPhase == 0 && zoomScale <= zoomMinScale + 0.01f) {
            // Если эффект уже активен и находится в фазе отдаления, продлеваем время
            zoomStartTime = currentTime
    
            return
        }
        
        // Начинаем новый эффект
        isZoomModeActive = true
        zoomStartTime = currentTime
        zoomEndTime = currentTime + zoomDuration
        zoomScale = 1f
        zoomPhase = 0
        isZoomReturningFromDeath = false
    }
    
    fun activateBioEffect() {
        android.util.Log.e("StickerSystem", "☢️ BIO АКТИВАЦИЯ ВЫЗВАНА!")
        isBioEffectActive = true
        bioEffectStartTime = System.currentTimeMillis()
        bioEffectDuration = 2500L // КОРОТКОЕ время эффекта (2.5 сек)
        bioParticles.clear() // Очищаем старые частицы
        
        // Создаём едва заметные мелкие частицы по экрану
        createScreenWideBioEffect()
        
        // Уведомляем GameView о необходимости убить врагов
        bioEffectListener?.onBioEffectActivated()
        
        android.util.Log.d("StickerSystem", "☢️ Активирован эффект BIO - едва заметный дым + убийство врагов!")
    }
    
    private fun createScreenWideBioEffect() {
        val screenParticleCount = 80 // БОЛЬШЕ частиц для заметного туманчика
        
        for (i in 0 until screenParticleCount) {
            val particle = BioParticle(
                x = kotlin.random.Random.nextFloat() * 1200f, // Случайная позиция по ширине экрана
                y = kotlin.random.Random.nextFloat() * 2000f, // Случайная позиция по высоте экрана
                vx = (kotlin.random.Random.nextFloat() - 0.5f) * 8f, // ОЧЕНЬ МЕДЛЕННОЕ движение
                vy = -2f - kotlin.random.Random.nextFloat() * 6f, // ОЧЕНЬ МЕДЛЕННО вверх
                alpha = 0.2f + kotlin.random.Random.nextFloat() * 0.3f, // ЗАМЕТНЫЕ (20-50% прозрачности)
                size = 2f + kotlin.random.Random.nextFloat() * 4f, // МЕЛКИЕ частицы (2-6 пикселей)
                life = 2500f + kotlin.random.Random.nextFloat() * 2000f, // ДОЛЬШЕ жизнь (2.5-4.5 сек)
                maxLife = 4500f
            )
            
            bioParticles.add(particle)
        }
        
        android.util.Log.d("StickerSystem", "☢️ Создано ${screenParticleCount} мелких частиц туманчика по экрану")
    }
    
    fun createBioParticlesAroundEnemy(enemyX: Float, enemyY: Float) {
        val particleCount = 18 // УВЕЛИЧИВАЕМ количество для более плотного облачка
        // ПРАВИЛЬНО ЦЕНТРИРУЕМ на враге (Enemy.SIZE = 150f)
        val centerX = enemyX + 150f / 2f 
        val centerY = enemyY + 150f / 2f 
        
        // КОМПАКТНОЕ расстояние разлета - плотное облачко
        val maxDistance = 35f
        
        for (i in 0 until particleCount) {
            val angle = (i * 360f / particleCount) * (Math.PI / 180f)
            val distance = 5f + kotlin.random.Random.nextFloat() * maxDistance
            
            val particleX = centerX + (distance * kotlin.math.cos(angle)).toFloat()
            val particleY = centerY + (distance * kotlin.math.sin(angle)).toFloat()
            
            val speed = 25f + kotlin.random.Random.nextFloat() * 40f // БЫСТРЫЕ частицы (25-65)
            val vx = (kotlin.math.cos(angle) * speed).toFloat()
            val vy = (kotlin.math.sin(angle) * speed).toFloat()
            
            val particle = BioParticle(
                x = particleX,
                y = particleY,
                vx = vx,
                vy = vy,
                alpha = 0.9f, // ПОВЫШАЕМ прозрачность для более видимого эффекта
                size = 8f + kotlin.random.Random.nextFloat() * 12f, // УВЕЛИЧИВАЕМ размер (8-20px)
                life = 1000f + kotlin.random.Random.nextFloat() * 1500f, // УВЕЛИЧИВАЕМ время жизни (1-2.5 сек)
                maxLife = 2500f
            )
            
            bioParticles.add(particle)
        }
        
        android.util.Log.d("StickerSystem", "☢️ Создано ${particleCount} уплотнённых облачков BIO в центре врага")
    }
    
    fun activateBombMode(playerRow: Int, playerCol: Int) {
        android.util.Log.e("StickerSystem", "💣 BOMB АКТИВАЦИЯ ВЫЗВАНА!")
        android.util.Log.e("StickerSystem", "💣 ШАГ 1: Начинаем создание звука")
        
        // ЗВУКОВОЙ СИГНАЛ ДЛЯ ОТЛАДКИ
        try {
            android.util.Log.e("StickerSystem", "💣 ШАГ 2: Создаём MediaPlayer")
            val mediaPlayer = android.media.MediaPlayer.create(context, R.raw.bomb_active)
            android.util.Log.e("StickerSystem", "💣 ШАГ 3: MediaPlayer создан = ${mediaPlayer != null}")
            mediaPlayer?.start()
            android.util.Log.e("StickerSystem", "💣 ШАГ 4: Звук запущен")
            mediaPlayer?.setOnCompletionListener { it.release() }
        } catch (e: Exception) {
            android.util.Log.e("StickerSystem", "💣 ОШИБКА ЗВУКА: ${e.message}")
        }
        android.util.Log.e("StickerSystem", "💣 ШАГ 5: Получаем время")
        val currentTime = System.currentTimeMillis()
        val explosionTime = currentTime + bombExplosionDelay
        android.util.Log.e("StickerSystem", "💣 ШАГ 6: Время получено: $currentTime")
        
        // Создаем бомбу на текущей позиции игрока
        android.util.Log.e("StickerSystem", "💣 ШАГ 7: Создаём BombData")
        val bombData = BombData(
            row = playerRow,
            col = playerCol,
            activationTime = currentTime,
            explosionTime = explosionTime
        )
        android.util.Log.e("StickerSystem", "💣 ШАГ 8: BombData создан")
        
        activeBombs.add(bombData)
        android.util.Log.e("StickerSystem", "💣 ШАГ 9: БОМБА ДОБАВЛЕНА В СПИСОК! Позиция [$playerRow, $playerCol], взрыв через ${bombExplosionDelay}мс!")
    }
    
    private fun updateBombs() {
        if (activeBombs.isNotEmpty()) {
            android.util.Log.e("StickerSystem", "💣 updateBombs: проверяем ${activeBombs.size} бомб")
        }
        val currentTime = System.currentTimeMillis()
        val bombsToRemove = mutableListOf<BombData>()
        
        for (bomb in activeBombs) {
            val timeLeft = bomb.explosionTime - currentTime
            android.util.Log.e("StickerSystem", "💣 Бомба [${bomb.row}, ${bomb.col}]: осталось ${timeLeft}мс, isActive=${bomb.isActive}")
            
            if (currentTime >= bomb.explosionTime && bomb.isActive) {
                // Время взрыва наступило
                android.util.Log.e("StickerSystem", "💣 ВРЕМЯ ВЗРЫВА! Взрываем бомбу [${bomb.row}, ${bomb.col}]")
                explodeBomb(bomb)
                bombsToRemove.add(bomb)
            }
        }
        
        // Удаляем взорвавшиеся бомбы
        if (bombsToRemove.isNotEmpty()) {
            android.util.Log.e("StickerSystem", "💣 Удаляем ${bombsToRemove.size} взорвавшихся бомб")
        }
        activeBombs.removeAll(bombsToRemove)
    }
    
    private fun explodeBomb(bomb: BombData) {
        bomb.isActive = false
        android.util.Log.d("StickerSystem", "💥 БОМБА ВЗОРВАЛАСЬ на позиции [${bomb.row}, ${bomb.col}]!")
        
        // Уведомляем GameView о взрыве
        bombExplosionListener?.onBombExploded(bomb.row, bomb.col, false) // GameView сам проверит игрока
    }
    
    fun stopZoomMode() {
        if (isZoomModeActive) {
            // Немедленный возврат без анимации
            isZoomModeActive = false
            isZoomReturningFromDeath = false
            zoomScale = 1f
            zoomPhase = 0
            zoomEndTime = 0L
            zoomDeathReturnStartScale = 1f
        }
    }
    
    // === ГЕТТЕРЫ ДЛЯ GAMEVIEW ===
    
    fun isFlyActive(): Boolean = isFlyModeActive
    fun isWeedActive(): Boolean = isWeedModeActive
    fun isZoomActive(): Boolean = isZoomModeActive || isZoomReturningFromDeath
    fun isPsiloActive(): Boolean = isPsiloModeActive
    fun isPsiloInvulnerabilityActive(): Boolean = psiloInvulnerabilityActive
    fun isAlcoActive(): Boolean = isAlcoModeActive
    fun isBioActive(): Boolean = isBioEffectActive
    
    fun getZoomScale(): Float = zoomScale
    fun getZoomPhase(): Int = zoomPhase
    fun getPsiloIntensity(): Float = psiloIntensity
    fun getAlcoIntensity(): Float = alcoIntensity
    fun getWeedOverlayAlpha(): Float = weedOverlayAlpha
    fun getWeedRotationAngle(): Float = weedRotationAngle
    fun getActiveBombs(): List<BombData> = activeBombs
    fun clearBombs() {
        activeBombs.clear()
        android.util.Log.d("StickerSystem", "💣 Все активные бомбы очищены")
    }
    
    override fun pause() {
        super.pause()
        
        // Сохраняем состояние музыки
        wasFlyMusicPlaying = flyMusicPlayer?.isPlaying ?: false
        wasWeedMusicPlaying = weedSoundPlayer?.isPlaying ?: false
        wasPsiloMusicPlaying = psiloMusicPlayer?.isPlaying ?: false
        wasAlcoMusicPlaying = alcoMusicPlayer?.isPlaying ?: false
        
        // Сохраняем позиции
        flyMusicPosition = flyMusicPlayer?.currentPosition ?: 0
        weedMusicPosition = weedSoundPlayer?.currentPosition ?: 0
        psiloMusicPosition = psiloMusicPlayer?.currentPosition ?: 0
        alcoMusicPosition = alcoMusicPlayer?.currentPosition ?: 0
        
        // Останавливаем музыку
        flyMusicPlayer?.pause()
        weedSoundPlayer?.pause()
        psiloMusicPlayer?.pause()
        alcoMusicPlayer?.pause()
    }
    
    override fun resume() {
        super.resume()
        
        // Восстанавливаем музыку
        if (wasFlyMusicPlaying) {
            flyMusicPlayer?.seekTo(flyMusicPosition)
            flyMusicPlayer?.start()
        }
        if (wasWeedMusicPlaying) {
            weedSoundPlayer?.seekTo(weedMusicPosition)
            weedSoundPlayer?.start()
        }
        if (wasPsiloMusicPlaying) {
            psiloMusicPlayer?.seekTo(psiloMusicPosition)
            psiloMusicPlayer?.start()
        }
        if (wasAlcoMusicPlaying) {
            alcoMusicPlayer?.seekTo(alcoMusicPosition)
            alcoMusicPlayer?.start()
        }
    }
    
    /**
     * Создаёт эффект взрыва бомбы в указанной позиции
     */
    fun createBombExplosion(row: Int, col: Int, leftOffset: Float, cellSize: Float, offsetY: Float) {
        // Вычисляем центр взрыва в пикселях
        bombExplosionCenterX = leftOffset + col * cellSize + cellSize / 2
        bombExplosionCenterY = row * cellSize + offsetY + cellSize / 2
        
        // Очищаем старые частицы
        bombExplosionParticles.clear()
        
        // Создаем частицы взрыва - огненный эффект
        val particleCount = 80 // Еще больше мелких частиц
        val explosionRadius = cellSize * 0.6f // Увеличили радиус взрыва
        
        for (i in 0 until particleCount) {
            // Случайная позиция в компактной области
            val randomAngle = kotlin.random.Random.nextFloat() * 2f * kotlin.math.PI.toFloat()
            val distance = kotlin.random.Random.nextFloat() * explosionRadius
            
            val particleX = bombExplosionCenterX + (distance * kotlin.math.cos(randomAngle)).toFloat()
            val particleY = bombExplosionCenterY + (distance * kotlin.math.sin(randomAngle)).toFloat()
            
            // Огненные частицы разлетаются во все стороны
            val speed = 60f + kotlin.random.Random.nextFloat() * 100f // 60-160 пикселей в секунду
            val velocityX = (kotlin.math.cos(randomAngle) * speed).toFloat()
            val velocityY = (kotlin.math.sin(randomAngle) * speed).toFloat()
            
            // Огненные цвета (красный, оранжевый, желтый, белый)
            val colors = listOf(
                Color.rgb(255, 50, 50),   // Ярко-красный
                Color.rgb(255, 100, 50),  // Красно-оранжевый
                Color.rgb(255, 165, 0),   // Оранжевый
                Color.rgb(255, 200, 100), // Светло-оранжевый
                Color.rgb(255, 255, 150)  // Светло-желтый
            )
            val color = colors[kotlin.random.Random.nextInt(colors.size)]
            
            val particle = BombExplosionParticle(
                x = particleX,
                y = particleY,
                velocityX = velocityX,
                velocityY = velocityY,
                alpha = 1f,
                scale = 0.2f + kotlin.random.Random.nextFloat() * 0.4f, // Еще мельче частицы 0.2-0.6
                color = color,
                lifeTime = 0f,
                maxLifeTime = (0.6f + kotlin.random.Random.nextFloat() * 0.6f).toFloat(), // 0.6-1.2 секунды
                gravity = 15f + kotlin.random.Random.nextFloat() * 10f, // Слабая гравитация - частицы медленно падают вниз по экрану
                flickerPhase = kotlin.random.Random.nextFloat() * kotlin.math.PI.toFloat() * 2f // Случайная фаза мерцания
            )
            
            bombExplosionParticles.add(particle)
        }
        
        // Активируем эффект взрыва
        isBombExplosionActive = true
        bombExplosionStartTime = System.currentTimeMillis()
        
        android.util.Log.d("StickerSystem", "💥 Создан эффект взрыва бомбы на позиции [$row, $col] с ${particleCount} частицами")
    }
    
    override fun dispose() {
        super.dispose()
        
        // Освобождаем все MediaPlayer
        flyMusicPlayer?.release()
        weedSoundPlayer?.release()
        psiloMusicPlayer?.release()
        alcoMusicPlayer?.release()
        
        // Очищаем списки
        activeStickerEffects.clear()
        activeBombs.clear()
        bombExplosionParticles.clear()
        bioParticles.clear()
        
        // Освобождаем bitmap
        weedOverlayBitmap?.recycle()
        
        android.util.Log.d("StickerSystem", "Система стикеров освобождена")
    }

    fun reset() {
        // Останавливаем все эффекты
        if (isFlyModeActive) stopFlyMode()
        if (isWeedModeActive) stopWeedMode()
        if (isPsiloModeActive) stopPsiloMode()
        if (isAlcoModeActive) stopAlcoMode()
        if (isZoomModeActive || isZoomReturningFromDeath) {
            // НЕ сбрасываем ZOOM если идет возврат от смерти
            if (!isZoomReturningFromDeath) {
                isZoomModeActive = false
                isZoomReturningFromDeath = false
                zoomScale = 1f
                zoomPhase = 0
                zoomEndTime = 0L
                zoomDeathReturnStartScale = 1f
            }
        }
        // Очищаем все состояния
        bioEffectStartTime = 0L
        bombExplosionParticles.clear()
        
        android.util.Log.d("StickerSystem", "Все стикер эффекты сброшены")
    }
    
    /**
     * Сохраняет состояние PSILO музыки при паузе
     */
    fun savePsiloMusicState() {
        wasPsiloMusicPlaying = psiloMusicPlayer?.isPlaying == true
        if (wasPsiloMusicPlaying) {
            psiloMusicPosition = psiloMusicPlayer?.currentPosition ?: 0
            android.util.Log.d("StickerSystem", "🎵 Сохранена позиция музыки PSILO: ${psiloMusicPosition}мс")
        }
    }
    
    /**
     * Восстанавливает состояние PSILO музыки после паузы
     */
    fun restorePsiloMusicState() {
        if (wasPsiloMusicPlaying) {
            try {
                if (psiloMusicPlayer == null) {
                    psiloMusicPlayer = MediaPlayer.create(context, R.raw.psilo_music)
                    psiloMusicPlayer?.apply {
                        isLooping = true
                        seekTo(psiloMusicPosition)
                    }
                }
                psiloMusicPlayer?.start()
                android.util.Log.d("StickerSystem", "🎵 Восстановлена музыка PSILO с позиции ${psiloMusicPosition}мс")
            } catch (e: Exception) {
                android.util.Log.e("StickerSystem", "Ошибка восстановления музыки PSILO: ${e.message}")
            }
        }
    }

    /**
     * Ищет платформу для приземления из FLY по координатам x, y
     * Возвращает пару (row, col) для приземления
     */
    fun landFromFlyMode(
        x: Float,
        y: Float,
        board: Array<Array<Cell>>,
        rows: Int,
        cols: Int,
        leftOffset: Float,
        offsetY: Float,
        cellSize: Float
    ): Pair<Int, Int> {
        val col = ((x - leftOffset) / cellSize).toInt().coerceIn(0, cols - 1)
        val row = ((y - offsetY) / cellSize).toInt()
        var targetRow = row
        var foundPlatform = false
        for (r in row until rows) {
            val cell = board.getOrNull(r)?.getOrNull(col)
            if (cell?.isPlatform == true) {
                targetRow = r
                foundPlatform = true
                break
            }
        }
        if (!foundPlatform) {
            for (searchRadius in 1..2) {
                val searchCols = listOf(col - searchRadius, col + searchRadius).filter { it in 0 until cols }
                for (searchCol in searchCols) {
                    for (r in row until rows) {
                        val cell = board.getOrNull(r)?.getOrNull(searchCol)
                        if (cell?.isPlatform == true) {
                            targetRow = r
                            foundPlatform = true
                            return targetRow to searchCol
                        }
                    }
                    if (foundPlatform) break
                }
                if (foundPlatform) break
            }
        } else {
            return targetRow to col
        }
        // Если не нашли — ставим на последнюю строку
        return (rows - 1) to col.coerceIn(0, cols - 1)
    }
    
    /**
     * Активирует неуязвимость PSILO
     */
    fun activatePsiloInvulnerability() {
        psiloInvulnerabilityActive = true
        android.util.Log.d("StickerSystem", "🍄 Активирована неуязвимость PSILO")
    }
    
    /**
     * Деактивирует неуязвимость PSILO
     */
    fun deactivatePsiloInvulnerability() {
        psiloInvulnerabilityActive = false
        android.util.Log.d("StickerSystem", "🍄 Деактивирована неуязвимость PSILO")
    }
} 