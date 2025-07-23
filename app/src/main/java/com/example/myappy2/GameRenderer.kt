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
    
    /**
     * Инициализация всех ресурсов отрисовки
     */
    fun initialize(width: Int, height: Int) {
        this.width = width
        this.height = height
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
     * Устанавливает флаг отображения отладочных хитбоксов
     */
    fun setDebugHitboxes(show: Boolean) {
        showDebugHitboxes = show
    }
} 