package com.example.myappy2

import android.content.Context
import android.graphics.*
import android.graphics.BlurMaskFilter
import androidx.core.content.res.ResourcesCompat
import com.example.myappy2.model.Boss
import com.example.myappy2.model.Enemy
import com.example.myappy2.model.Sticker
import com.example.myappy2.GameView.JetParticle
import com.example.myappy2.GameView.Player

/**
 * Централизованная система отрисовки игры
 * Отвечает за рендеринг всех визуальных элементов
 */
class GameRenderer(private val context: Context) {

    // Paint объекты для различных элементов
    private lateinit var paint: Paint
    private lateinit var gameOverPaint: Paint
    private lateinit var scorePaint: Paint
    private lateinit var pausePaint: Paint
    private lateinit var curtainPaint: Paint
    private lateinit var stickerPaint: Paint
    private lateinit var iconPaint: Paint
    private lateinit var labelPaint: Paint
    // Кеши для частиц реактивной струи и матрицы игрока
    private val jetParticlePaint: Paint = Paint().apply { isAntiAlias = true }
    private val jetGlowPaint: Paint = Paint().apply { isAntiAlias = true }
    private val playerMatrix: Matrix = Matrix()
    private val hitboxDebugPaint: Paint = Paint().apply {
        color = Color.argb(120, 0, 120, 255)
        style = Paint.Style.STROKE
        strokeWidth = 4f
    }
    private var enableJetGlow: Boolean = true
    
    // Bitmap ресурсы (будут переданы из GameView)
    private var playerBitmap: Bitmap? = null
    private var playerWalkBitmap1: Bitmap? = null
    private var playerWalkBitmap2: Bitmap? = null
    private var enemyBitmap1: Bitmap? = null
    private var enemyBitmap2: Bitmap? = null  
    private var enemyBitmap3: Bitmap? = null
    private var platformBitmaps: Array<Bitmap>? = null
    
    // Флаги и настройки
    private var showDebugHitboxes = false
    private var width = 0
    private var height = 0
    
    // Шрифты и локализация
    private lateinit var customTypefaceEn: Typeface
    private lateinit var localizationManager: LocalizationManager
    
    /**
     * Инициализация всех ресурсов отрисовки
     */
    fun initialize(width: Int, height: Int) {
        this.width = width
        this.height = height
        
        // Инициализируем шрифты и локализацию
        customTypefaceEn = ResourcesCompat.getFont(context, R.font.myfont_en)!!
        localizationManager = LocalizationManager(context)
        
        initializePaints()
        // Bitmap'ы будут инициализированы позже через передачу ссылок
    }
    
    /**
     * Инициализация Paint объектов
     */
    private fun initializePaints() {
        paint = Paint()
        
        gameOverPaint = Paint().apply {
            color = Color.WHITE
            textSize = 100f
            textAlign = Paint.Align.CENTER
            isAntiAlias = true
        }
        
        scorePaint = Paint().apply {
            color = Color.WHITE
            textSize = 50f
            textAlign = Paint.Align.LEFT
            isAntiAlias = true
        }
        
        pausePaint = Paint().apply {
            color = Color.WHITE
            textSize = 100f
            textAlign = Paint.Align.CENTER
            isFakeBoldText = true
            isAntiAlias = true
        }
        
        curtainPaint = Paint().apply {
            color = Color.BLACK
            style = Paint.Style.FILL
        }
        
        stickerPaint = Paint().apply {
            textAlign = Paint.Align.CENTER
            isAntiAlias = true
            isFakeBoldText = true
        }
        
        iconPaint = Paint().apply {
            color = Color.WHITE
            textAlign = Paint.Align.CENTER
            isAntiAlias = true
            isFakeBoldText = true
        }
        
        labelPaint = Paint().apply {
            color = Color.WHITE
            textAlign = Paint.Align.CENTER
            isAntiAlias = true
        }
    }
    
    /**
     * Основной метод отрисовки
     */
    fun render(canvas: Canvas, gameView: GameView) {
        // Этот метод будет расширяться по мере переноса логики отрисовки
    }
    
    /**
     * Отрисовывает горизонтальную шторку (слева и справа)
     */
    fun drawHorizontalCurtain(canvas: Canvas, progress: Float, screenWidth: Int, screenHeight: Int) {
        if (progress > 0f) {
            val curtainWidth = (screenWidth / 2f) * progress
            // Левая шторка
            canvas.drawRect(0f, 0f, curtainWidth, screenHeight.toFloat(), curtainPaint)
            // Правая шторка
            canvas.drawRect(screenWidth - curtainWidth, 0f, screenWidth.toFloat(), screenHeight.toFloat(), curtainPaint)
        }
    }
    
    /**
     * Отрисовывает вертикальную шторку (сверху и снизу)
     */
    fun drawVerticalCurtain(canvas: Canvas, progress: Float, screenWidth: Int, screenHeight: Int) {
        if (progress > 0f) {
            val curtainHeight = (screenHeight / 2f) * progress
            // Верхняя шторка
            canvas.drawRect(0f, 0f, screenWidth.toFloat(), curtainHeight, curtainPaint)
            // Нижняя шторка
            canvas.drawRect(0f, screenHeight - curtainHeight, screenWidth.toFloat(), screenHeight.toFloat(), curtainPaint)
        }
    }
    
    /**
     * Отрисовывает комбинированную шторку (вертикальная + горизонтальная)
     */
    fun drawCombinedCurtain(canvas: Canvas, progress: Float, screenWidth: Int, screenHeight: Int) {
        if (progress > 0f) {
            drawVerticalCurtain(canvas, progress, screenWidth, screenHeight)
            drawHorizontalCurtain(canvas, progress, screenWidth, screenHeight)
        }
    }
    
    /**
     * Отрисовывает статус-бар игры
     */
    fun drawStatusBar(canvas: Canvas, score: Int, visualScore: Int, lives: Int, displayLevel: Int, 
                     isBossLevel: Boolean, isGameActive: Boolean, scoreAnimationActive: Boolean,
                     canJumpOverGaps: Boolean, hasJumpSticker: Boolean, isFlyActive: Boolean,
                     screenWidth: Int, screenHeight: Int) {
        
        if (!isGameActive) return
        
        val statusBarHeight = 80f
        val statusBarPaint = Paint().apply {
            color = Color.BLACK
            style = Paint.Style.FILL
        }
        canvas.drawRect(0f, 0f, screenWidth.toFloat(), statusBarHeight, statusBarPaint)

        val statusPaint = Paint().apply {
            color = Color.YELLOW
            textSize = localizationManager.getTextSize(48f)
            textAlign = Paint.Align.LEFT
            isFakeBoldText = true
            isAntiAlias = true
            typeface = localizationManager.getTypeface() ?: customTypefaceEn
        }
        
        val displayScore = if (scoreAnimationActive) visualScore else score
        val stageText = if (isBossLevel) {
            "${localizationManager.getString("boss")}"
        } else {
            "${localizationManager.getString("stage")}: $displayLevel"
        }
        val lifeText = "${localizationManager.getString("life")}: $lives"
        val scoreText = "${localizationManager.getString("score")}: $displayScore"
        val textY = 60f
        val leftMargin = 20f
        val rightMargin = 20f
        
        // Проверяем, нужно ли показать моргающую надпись супер-прыжка
        val showSuperJumpMessage = (canJumpOverGaps || hasJumpSticker) && !isBossLevel && !isFlyActive
        val blink = ((System.currentTimeMillis() / 500) % 2 == 0L)
        
        if (showSuperJumpMessage && blink) {
            // Моргающая надпись супер-прыжка в строке состояния
            val superJumpPaint = Paint().apply {
                color = Color.WHITE
                textSize = localizationManager.getTextSize(48f)
                textAlign = Paint.Align.CENTER
                isFakeBoldText = true
                isAntiAlias = true
                typeface = localizationManager.getTypeface() ?: customTypefaceEn
            }
            canvas.drawText(localizationManager.getString("super_jump"), screenWidth / 2f, textY, superJumpPaint)
        } else {
            // Обычная информация в строке состояния
            statusPaint.textAlign = Paint.Align.LEFT
            canvas.drawText(stageText, leftMargin, textY, statusPaint)
            statusPaint.textAlign = Paint.Align.CENTER
            canvas.drawText(lifeText, screenWidth / 2f, textY, statusPaint)
            statusPaint.textAlign = Paint.Align.RIGHT
            canvas.drawText(scoreText, screenWidth - rightMargin, textY, statusPaint)
        }
    }
    
    /**
     * Отрисовывает экран паузы
     */
    fun drawPauseScreen(canvas: Canvas, isPaused: Boolean, screenWidth: Int, screenHeight: Int) {
        if (!isPaused) return
        
        // Полупрозрачный черный фон
        paint.color = Color.argb(128, 0, 0, 0)
        canvas.drawRect(0f, 0f, screenWidth.toFloat(), screenHeight.toFloat(), paint)
        
        // Устанавливаем правильный шрифт для паузы
        pausePaint.typeface = localizationManager.getTypeface() ?: customTypefaceEn
        
        // Текст "ПАУЗА"
        canvas.drawText(localizationManager.getString("pause"), screenWidth / 2f, screenHeight / 2f - 100f, pausePaint)
        
        // Подсказка
        val hintPaint = Paint().apply {
            color = Color.WHITE
            textSize = localizationManager.getTextSize(40f)
            textAlign = Paint.Align.CENTER
            typeface = localizationManager.getTypeface() ?: customTypefaceEn
        }
        canvas.drawText(localizationManager.getString("tap_to_continue"), screenWidth / 2f, screenHeight / 2f + 50f, hintPaint)
        canvas.drawText(localizationManager.getString("back_to_exit"), screenWidth / 2f, screenHeight / 2f + 100f, hintPaint)
    }
    
    /**
     * Отрисовывает экран Game Over
     */
    fun drawGameOverScreen(canvas: Canvas, isGameOverScreenActive: Boolean, score: Int, screenWidth: Int, screenHeight: Int) {
        if (!isGameOverScreenActive) return
        
        // Черный фон
        val blackPaint = Paint().apply {
            color = Color.BLACK
            style = Paint.Style.FILL
        }
        canvas.drawRect(0f, 0f, screenWidth.toFloat(), screenHeight.toFloat(), blackPaint)
        
        // Текст "GAME OVER" зеленым цветом с кастомным шрифтом
        gameOverPaint.apply {
            color = Color.GREEN
            textSize = localizationManager.getTextSize(64f)
            textAlign = Paint.Align.CENTER
            isFakeBoldText = true
            isAntiAlias = true
            typeface = localizationManager.getTypeface() ?: customTypefaceEn
        }
        canvas.drawText(localizationManager.getString("game_over"), screenWidth / 2f, screenHeight / 2f, gameOverPaint)
        
        // Дополнительно показываем итоговый счет под GAME OVER
        scorePaint.apply {
            color = Color.WHITE
            textSize = localizationManager.getTextSize(48f)
            textAlign = Paint.Align.CENTER
            isAntiAlias = true
            typeface = localizationManager.getTypeface() ?: customTypefaceEn
        }
        canvas.drawText("${localizationManager.getString("score_label")} $score", screenWidth / 2f, screenHeight / 2f + 120f, scorePaint)
    }
    
    /**
     * Устанавливает bitmap ресурсы для отрисовки
     */
    fun setBitmaps(playerBitmap: Bitmap, playerWalkBitmap1: Bitmap, playerWalkBitmap2: Bitmap,
                   enemyBitmap1: Bitmap, enemyBitmap2: Bitmap, enemyBitmap3: Bitmap,
                   platformBitmaps: Array<Bitmap>) {
        this.playerBitmap = playerBitmap
        this.playerWalkBitmap1 = playerWalkBitmap1
        this.playerWalkBitmap2 = playerWalkBitmap2
        this.enemyBitmap1 = enemyBitmap1
        this.enemyBitmap2 = enemyBitmap2
        this.enemyBitmap3 = enemyBitmap3
        this.platformBitmaps = platformBitmaps
    }
    
    /**
     * Отрисовывает игрока
     */
    fun drawPlayer(canvas: Canvas, player: Player, isPlayerVisible: Boolean, 
                   jetParticles: List<JetParticle>) {
        val playerBmp = playerBitmap ?: return
        
        // 🎮 НЕ РИСУЕМ игрока если он скрыт!
        if (!isPlayerVisible) return

        playerMatrix.reset()
        playerMatrix.postTranslate(-playerBmp.width / 2f, -playerBmp.height / 2f)
        // Добавляем масштабирование для анимации прыжка и FLY
        val totalScale = player.jumpScale * player.flyScale
        playerMatrix.postScale(totalScale, totalScale)
        
        canvas.save()
        canvas.translate(player.x + player.size / 2, player.y + player.size / 2)
        if (player.isDead) {
            canvas.rotate(player.deathRotation)
        } else {
            canvas.rotate(player.currentRotation)
        }
        val currentSprite = when {
            !player.isWalking || player.walkFrame == 0 -> playerBmp
            player.walkFrame == 1 -> playerWalkBitmap1 ?: playerBmp
            player.walkFrame == 2 -> playerWalkBitmap2 ?: playerBmp
            else -> playerBmp
        }
        canvas.drawBitmap(currentSprite, playerMatrix, null)
        canvas.restore()

        // Отрисовываем частицы реактивной струи
        jetParticles.forEach { particle ->
            val radius = 8f * particle.scale
            // Основная частица
            jetParticlePaint.color = Color.argb((particle.alpha * 255).toInt(), 255, 200, 0)
            jetParticlePaint.style = Paint.Style.FILL
            canvas.drawCircle(particle.x, particle.y, radius, jetParticlePaint)
            // Светящийся ореол (фиксированный blur для избежания аллокаций)
            if (enableJetGlow) {
                jetGlowPaint.color = Color.argb((particle.alpha * 100).toInt(), 255, 150, 0)
                jetGlowPaint.style = Paint.Style.FILL
                canvas.drawCircle(particle.x, particle.y, radius * 2f, jetGlowPaint)
            }
        }
        
        // DEBUG: рисуем хитбокс игрока (с учетом масштаба прыжка)
        if (showDebugHitboxes) {
            val PLAYER_HITBOX_WIDTH = 90f * player.jumpScale
            val PLAYER_HITBOX_HEIGHT = 90f * player.jumpScale
            val playerHitboxOffsetX = (player.size * player.jumpScale - PLAYER_HITBOX_WIDTH) / 2
            val playerHitboxOffsetY = (player.size * player.jumpScale - PLAYER_HITBOX_HEIGHT) / 2
            val hitboxRect = RectF(
                player.x + playerHitboxOffsetX,
                player.y + playerHitboxOffsetY,
                player.x + playerHitboxOffsetX + PLAYER_HITBOX_WIDTH,
                player.y + playerHitboxOffsetY + PLAYER_HITBOX_HEIGHT
            )
            canvas.drawRect(hitboxRect, hitboxDebugPaint)
        }
    }

    /**
     * Устанавливает флаг отображения отладочных хитбоксов
     */
    fun setDebugHitboxes(show: Boolean) {
        showDebugHitboxes = show
    }

    fun setJetGlowEnabled(enabled: Boolean) {
        enableJetGlow = enabled
    }
} 