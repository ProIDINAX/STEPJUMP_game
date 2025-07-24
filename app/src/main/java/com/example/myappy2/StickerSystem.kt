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
class StickerSystem(context: Context, private val handler: Handler) : SystemManager(context) {
    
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
    private val zoomDeathReturnDuration = 1000L
    
    // === PSILO ЭФФЕКТ ===
    private var isPsiloModeActive = false
    private var psiloStartTime = 0L
    private val psiloDuration = 8000L
    private val psiloFadeInDuration = 1000L
    private val psiloFadeOutDuration = 1000L
    private var psiloIntensity = 0f
    private var psiloMusicPlayer: MediaPlayer? = null
    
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
     * Частица взрыва бомбы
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
        var maxLifeTime: Float = (1.5f + Math.random() * 1.5f).toFloat(),
        var gravity: Float = 30f
    ) {
        fun update(deltaTime: Float) {
            velocityY += gravity * deltaTime
            x += velocityX * deltaTime
            y += velocityY * deltaTime
            lifeTime += deltaTime
            
            val lifeProgress = lifeTime / maxLifeTime
            if (lifeProgress > 0.7f) {
                val fadeProgress = (lifeProgress - 0.7f) / 0.3f
                alpha = (1f - fadeProgress).coerceIn(0f, 1f)
            }
            
            scale -= 0.1f * deltaTime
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
        
        // Обновление вращения фона
        if (currentTime - weedStartTime < weedRotationDuration) {
            val elapsed = currentTime - weedStartTime
            weedRotationAngle = (elapsed / weedRotationDuration.toFloat()) * 360f * 2f
        }
        
        // Логика fade-in и fade-out
        if (isWeedFadingIn) {
            val elapsed = currentTime - weedFadeStartTime
            val progress = (elapsed / weedFadeInDuration.toFloat()).coerceIn(0f, 1f)
            weedOverlayAlpha = weedMaxAlpha * progress
            
            if (progress >= 1f) {
                isWeedFadingIn = false
            }
        } else if (isWeedFadingOut) {
            val elapsed = currentTime - weedFadeStartTime
            val progress = (elapsed / weedFadeOutDuration.toFloat()).coerceIn(0f, 1f)
            weedOverlayAlpha = weedMaxAlpha * (1f - progress)
            
            if (progress >= 1f) {
                stopWeedMode()
            }
        }
    }
    
    private fun updateZoomMode() {
        if (!isZoomModeActive && !isZoomReturningFromDeath) return
        
        val currentTime = System.currentTimeMillis()
        
        if (isZoomReturningFromDeath) {
            val elapsed = currentTime - zoomDeathReturnStartTime
            val progress = (elapsed / zoomDeathReturnDuration.toFloat()).coerceIn(0f, 1f)
            val easeOut = 1f - (1f - progress) * (1f - progress)
            
            val startScale = zoomScale
            zoomScale = startScale + (1f - startScale) * easeOut
            
            if (progress >= 1f) {
                isZoomReturningFromDeath = false
                isZoomModeActive = false
                zoomScale = 1f
                zoomPhase = 0
            }
        } else {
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
            color = Color.GREEN
            alpha = 150
        }
        
        bioParticles.forEach { particle ->
            paint.alpha = (particle.alpha * 150).toInt()
            canvas.drawCircle(particle.x, particle.y, particle.size, paint)
        }
    }
    
    private fun renderBombExplosionParticles(canvas: Canvas) {
        if (!isBombExplosionActive || bombExplosionParticles.isEmpty()) {
            return
        }
        

        
        val paint = Paint()
        
        bombExplosionParticles.forEach { particle ->
            paint.color = particle.color
            paint.alpha = (particle.alpha * 255).toInt()
            val size = particle.scale * 8f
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
        
        try {
            flyMusicPlayer = MediaPlayer.create(context, R.raw.fly_music).apply {
                isLooping = true
                start()
            }
        } catch (e: Exception) {
            android.util.Log.e("StickerSystem", "Ошибка воспроизведения музыки FLY: ${e.message}")
        }
        
        android.util.Log.d("StickerSystem", "FLY режим активирован")
    }
    
    fun stopFlyMode() {
        if (!isFlyModeActive) return
        
        isFlyModeActive = false
        flyMusicPlayer?.let {
            try {
                it.stop()
                it.release()
            } catch (e: Exception) {
                android.util.Log.e("StickerSystem", "Ошибка остановки музыки FLY: ${e.message}")
            }
        }
        flyMusicPlayer = null
        
        android.util.Log.d("StickerSystem", "FLY режим остановлен")
    }
    
    fun activateWeedMode() {
        if (isWeedModeActive) return
        
        isWeedModeActive = true
        weedStartTime = System.currentTimeMillis()
        isWeedFadingIn = true
        weedFadeStartTime = System.currentTimeMillis()
        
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
        
        android.util.Log.d("StickerSystem", "WEED режим активирован")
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
            android.util.Log.d("StickerSystem", "🍄 Активирован стикер PSILO - анаглиф эффект запущен!")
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
        
        android.util.Log.d("StickerSystem", "WEED режим остановлен")
    }
    
    private fun stopPsiloMode() {
        isPsiloModeActive = false
        psiloIntensity = 0f
        
        psiloMusicPlayer?.let {
            try {
                it.stop()
                it.release()
            } catch (e: Exception) {
                android.util.Log.e("StickerSystem", "Ошибка остановки музыки PSILO: ${e.message}")
            }
        }
        psiloMusicPlayer = null
        
        android.util.Log.d("StickerSystem", "PSILO режим остановлен")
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
        val currentTime = System.currentTimeMillis()
        
        if (isZoomModeActive && zoomPhase == 0 && zoomScale <= zoomMinScale + 0.01f) {
            // Если эффект уже активен и находится в фазе отдаления, продлеваем время
            zoomStartTime = currentTime
            android.util.Log.d("StickerSystem", "🔍 Продлен стикер ZOOM - время эффекта увеличено!")
            return
        }
        
        // Начинаем новый эффект
        isZoomModeActive = true
        zoomStartTime = currentTime
        zoomEndTime = currentTime + zoomDuration
        zoomScale = 1f
        zoomPhase = 0
        isZoomReturningFromDeath = false
        
        android.util.Log.d("StickerSystem", "🔍 Активирован стикер ZOOM - масштабирование на 18 секунд!")
    }
    
    fun stopZoomMode() {
        if (isZoomModeActive) {
            isZoomReturningFromDeath = true
            zoomDeathReturnStartTime = System.currentTimeMillis()
            android.util.Log.d("StickerSystem", "🔍 ZOOM быстрый возврат при смерти")
        }
    }
    
    // === ГЕТТЕРЫ ДЛЯ GAMEVIEW ===
    
    fun isFlyActive(): Boolean = isFlyModeActive
    fun isWeedActive(): Boolean = isWeedModeActive
    fun isZoomActive(): Boolean = isZoomModeActive || isZoomReturningFromDeath
    fun isPsiloActive(): Boolean = isPsiloModeActive
    fun isAlcoActive(): Boolean = isAlcoModeActive
    fun isBioActive(): Boolean = isBioEffectActive
    
    fun getZoomScale(): Float = zoomScale
    fun getPsiloIntensity(): Float = psiloIntensity
    fun getAlcoIntensity(): Float = alcoIntensity
    fun getWeedOverlayAlpha(): Float = weedOverlayAlpha
    fun getWeedRotationAngle(): Float = weedRotationAngle
    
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
        
        // Создаем частицы взрыва - более компактное огненное облачко
        val particleCount = 25 // Уменьшили количество частиц
        val explosionRadius = cellSize * 0.4f // Уменьшили радиус взрыва (40% от размера клетки)
        
        for (i in 0 until particleCount) {
            val angle = (i * 360f / particleCount) * (Math.PI / 180f)
            val distance = kotlin.random.Random.nextFloat() * explosionRadius
            
            val particleX = bombExplosionCenterX + (distance * kotlin.math.cos(angle)).toFloat()
            val particleY = bombExplosionCenterY + (distance * kotlin.math.sin(angle)).toFloat()
            
            // Уменьшили скорость разлета частиц для более компактного облачка
            val speed = 50f + kotlin.random.Random.nextFloat() * 100f // 50-150 пикселей в секунду
            val velocityX = (kotlin.math.cos(angle) * speed).toFloat()
            val velocityY = (kotlin.math.sin(angle) * speed).toFloat()
            
            // Случайный цвет частицы (оранжевый, красный, желтый)
            val colors = listOf(Color.rgb(255, 165, 0), Color.RED, Color.YELLOW)
            val color = colors[kotlin.random.Random.nextInt(colors.size)]
            
            val particle = BombExplosionParticle(
                x = particleX,
                y = particleY,
                velocityX = velocityX,
                velocityY = velocityY,
                alpha = 1f,
                scale = 1f + kotlin.random.Random.nextFloat() * 0.3f, // 1.0-1.3 (уменьшили размер)
                color = color,
                lifeTime = 0f,
                maxLifeTime = (1.0f + kotlin.random.Random.nextFloat() * 1.0f).toFloat(), // 1.0-2.0 секунды (уменьшили время жизни)
                gravity = 20f + kotlin.random.Random.nextFloat() * 15f // 20-35 (уменьшили гравитацию)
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
        // Zoom эффект пока не в StickerSystem
        
        // Очищаем все состояния
        bioEffectStartTime = 0L
        bombExplosionParticles.clear()
        
        android.util.Log.d("StickerSystem", "Все стикер эффекты сброшены")
    }
} 