package com.example.myappy2

import android.content.Context
import android.graphics.*
import android.graphics.BlurMaskFilter
import androidx.core.content.res.ResourcesCompat
import com.example.myappy2.model.Boss
import com.example.myappy2.model.Enemy
import com.example.myappy2.model.Player
import com.example.myappy2.model.Sticker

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
    
    // Bitmap ресурсы
    private lateinit var playerBitmap: Bitmap
    private lateinit var playerWalkBitmap1: Bitmap
    private lateinit var playerWalkBitmap2: Bitmap
    private lateinit var enemyBitmap1: Bitmap
    private lateinit var enemyBitmap2: Bitmap  
    private lateinit var enemyBitmap3: Bitmap
    private lateinit var platformBitmaps: Array<Bitmap>
    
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
    fun drawHorizontalCurtain(canvas: Canvas, progress: Float) {
        if (progress > 0f) {
            val curtainWidth = (width / 2f) * progress
            // Левая шторка
            canvas.drawRect(0f, 0f, curtainWidth, height.toFloat(), curtainPaint)
            // Правая шторка
            canvas.drawRect(width - curtainWidth, 0f, width.toFloat(), height.toFloat(), curtainPaint)
        }
    }
    
    /**
     * Отрисовывает вертикальную шторку (сверху и снизу)
     */
    fun drawVerticalCurtain(canvas: Canvas, progress: Float) {
        if (progress > 0f) {
            val curtainHeight = (height / 2f) * progress
            // Верхняя шторка
            canvas.drawRect(0f, 0f, width.toFloat(), curtainHeight, curtainPaint)
            // Нижняя шторка
            canvas.drawRect(0f, height - curtainHeight, width.toFloat(), height.toFloat(), curtainPaint)
        }
    }
    
    /**
     * Отрисовывает комбинированную шторку (вертикальная + горизонтальная)
     */
    fun drawCombinedCurtain(canvas: Canvas, progress: Float) {
        if (progress > 0f) {
            drawVerticalCurtain(canvas, progress)
            drawHorizontalCurtain(canvas, progress)
        }
    }
    
    /**
     * Отрисовывает статус-бар игры
     */
    fun drawStatusBar(canvas: Canvas, score: Int, visualScore: Int, lives: Int, displayLevel: Int, 
                     isBossLevel: Boolean, isGameActive: Boolean, scoreAnimationActive: Boolean,
                     canJumpOverGaps: Boolean, hasJumpSticker: Boolean, isFlyActive: Boolean) {
        
        if (!isGameActive) return
        
        val statusBarHeight = 80f
        val statusBarPaint = Paint().apply {
            color = Color.BLACK
            style = Paint.Style.FILL
        }
        canvas.drawRect(0f, 0f, width.toFloat(), statusBarHeight, statusBarPaint)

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
            canvas.drawText(localizationManager.getString("super_jump"), width / 2f, textY, superJumpPaint)
        } else {
            // Обычная информация в строке состояния
            statusPaint.textAlign = Paint.Align.LEFT
            canvas.drawText(stageText, leftMargin, textY, statusPaint)
            statusPaint.textAlign = Paint.Align.CENTER
            canvas.drawText(lifeText, width / 2f, textY, statusPaint)
            statusPaint.textAlign = Paint.Align.RIGHT
            canvas.drawText(scoreText, width - rightMargin, textY, statusPaint)
        }
    }
    
    /**
     * Отрисовывает экран паузы
     */
    fun drawPauseScreen(canvas: Canvas, isPaused: Boolean) {
        if (!isPaused) return
        
        // Полупрозрачный черный фон
        paint.color = Color.argb(128, 0, 0, 0)
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint)
        
        // Устанавливаем правильный шрифт для паузы
        pausePaint.typeface = localizationManager.getTypeface() ?: customTypefaceEn
        
        // Текст "ПАУЗА"
        canvas.drawText(localizationManager.getString("pause"), width / 2f, height / 2f - 100f, pausePaint)
        
        // Подсказка
        val hintPaint = Paint().apply {
            color = Color.WHITE
            textSize = localizationManager.getTextSize(40f)
            textAlign = Paint.Align.CENTER
            typeface = localizationManager.getTypeface() ?: customTypefaceEn
        }
        canvas.drawText(localizationManager.getString("tap_to_continue"), width / 2f, height / 2f + 50f, hintPaint)
        canvas.drawText(localizationManager.getString("back_to_exit"), width / 2f, height / 2f + 100f, hintPaint)
    }
    
    /**
     * Отрисовывает экран Game Over
     */
    fun drawGameOverScreen(canvas: Canvas, isGameOverScreenActive: Boolean, score: Int) {
        if (!isGameOverScreenActive) return
        
        // Черный фон
        val blackPaint = Paint().apply {
            color = Color.BLACK
            style = Paint.Style.FILL
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), blackPaint)
        
        // Текст "GAME OVER" зеленым цветом с кастомным шрифтом
        gameOverPaint.apply {
            color = Color.GREEN
            textSize = localizationManager.getTextSize(64f)
            textAlign = Paint.Align.CENTER
            isFakeBoldText = true
            isAntiAlias = true
            typeface = localizationManager.getTypeface() ?: customTypefaceEn
        }
        canvas.drawText(localizationManager.getString("game_over"), width / 2f, height / 2f, gameOverPaint)
        
        // Дополнительно показываем итоговый счет под GAME OVER
        scorePaint.apply {
            color = Color.WHITE
            textSize = localizationManager.getTextSize(48f)
            textAlign = Paint.Align.CENTER
            isAntiAlias = true
            typeface = localizationManager.getTypeface() ?: customTypefaceEn
        }
        canvas.drawText("${localizationManager.getString("score_label")} $score", width / 2f, height / 2f + 120f, scorePaint)
    }

    /**
     * Устанавливает флаг отображения отладочных хитбоксов
     */
    fun setDebugHitboxes(show: Boolean) {
        showDebugHitboxes = show
    }
} 