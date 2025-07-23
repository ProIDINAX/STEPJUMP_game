package com.example.myappy2

import android.content.Context
import android.graphics.Canvas
import android.util.Log
import android.view.MotionEvent
import kotlin.math.hypot

/**
 * Система обработки пользовательского ввода
 * Централизует логику касаний, свайпов и игровых контролов
 */
class InputHandler(context: Context) : SystemManager(context) {
    
    // === ТИПЫ ВВОДА ===
    enum class InputType {
        TOUCH_CONTROLS,  // Кнопки управления
        SWIPE_CONTROLS,  // Свайп управление
        HYBRID_CONTROLS  // Комбинированное управление
    }
    
    enum class InputAction {
        MOVE_UP,
        MOVE_DOWN,
        MOVE_LEFT,
        MOVE_RIGHT,
        JUMP,
        PAUSE,
        RESUME,
        RESTART,
        BACK,
        UNKNOWN
    }
    
    // === НАСТРОЙКИ ===
    private var inputType = InputType.HYBRID_CONTROLS
    private var useSwipeControls = true
    private var canJumpOverGaps = false
    
    // === РАЗМЕРЫ ЭКРАНА ===
    private var screenWidth = 0
    private var screenHeight = 0
    
    // === КНОПКИ УПРАВЛЕНИЯ ===
    private val controlRadius = 80f
    private var controlCenterX = 0f
    private var controlCenterY = 0f
    private var jumpButtonX = 0f
    private var jumpButtonY = 0f
    
    // === СОСТОЯНИЕ ВВОДА ===
    private var lastTappedDirection: InputAction? = null
    private var tapTime = 0L
    private var lastTapTime = 0L
    private var isFirstTap = true
    private val tapTimeout = 50L
    private var isProcessingTap = false
    
    // === ДАБЛ И ТРОЙНОЙ ТАП ===
    private var lastTapTimeForJump = 0L
    private val doubleTapTimeout = 200L
    private var tapCount = 0
    private var firstTapTime = 0L
    private val tripleTapTimeout = 400L
    
    // === СВАЙП ДЕТЕКТОР ===
    private lateinit var swipeDetector: SwipeDetector
    
    // === КОЛБЭКИ ===
    interface InputListener {
        fun onInputAction(action: InputAction)
        fun onMovementInput(action: InputAction)
        fun onJumpInput()
        fun onPauseToggle()
        fun onGameRestart()
        fun onGameExit()
        fun onFlyModeStop() // Для тройного тапа
    }
    
    private var inputListener: InputListener? = null
    
    override fun initialize() {
        super.initialize()
        
        // Загружаем настройки управления
        val prefs = context.getSharedPreferences("game_settings", Context.MODE_PRIVATE)
        useSwipeControls = prefs.getBoolean("use_swipe_controls", true)
        canJumpOverGaps = prefs.getBoolean("can_jump_over_gaps", false)
        
        // Инициализируем свайп детектор
        swipeDetector = SwipeDetector { direction, length ->
            handleSwipe(direction, length)
        }
        
        Log.d("InputHandler", "Система ввода инициализирована: swipe=$useSwipeControls, jump=$canJumpOverGaps")
    }
    
    /**
     * Устанавливает размеры экрана и вычисляет позиции кнопок
     */
    fun setScreenSize(width: Int, height: Int) {
        screenWidth = width
        screenHeight = height
        
        // Позиции кнопок управления (правый нижний угол)
        controlCenterX = width - width / 4f
        controlCenterY = height - 300f
        
        // Позиция кнопки прыжка (левый нижний угол)
        jumpButtonX = width / 4f
        jumpButtonY = height - 200f
        
        Log.d("InputHandler", "Размеры экрана установлены: ${width}x${height}")
        Log.d("InputHandler", "Контролы: center=(${controlCenterX}, ${controlCenterY}), jump=(${jumpButtonX}, ${jumpButtonY})")
    }
    
    /**
     * Устанавливает слушателя событий ввода
     */
    fun setInputListener(listener: InputListener) {
        inputListener = listener
        Log.d("InputHandler", "Установлен слушатель ввода")
    }
    
    /**
     * Обработка касаний экрана
     */
    fun handleTouchEvent(event: MotionEvent): Boolean {
        if (!isActive) return false
        
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                return handleTouchDown(event.x, event.y)
            }
            MotionEvent.ACTION_MOVE -> {
                if (useSwipeControls) {
                    swipeDetector.onTouchEvent(event)
                }
                return true
            }
            MotionEvent.ACTION_UP -> {
                if (useSwipeControls) {
                    swipeDetector.onTouchEvent(event)
                }
                return true
            }
        }
        
        return false
    }
    
    /**
     * Обработка нажатия на экран
     */
    private fun handleTouchDown(x: Float, y: Float): Boolean {
        if (isProcessingTap) return true
        
        val currentTime = System.currentTimeMillis()
        
        // Проверяем тайм-аут между нажатиями
        if (currentTime - lastTapTime < tapTimeout) return true
        
        isProcessingTap = true
        lastTapTime = currentTime
        
        // Определяем тип нажатия
        val action = detectTouchAction(x, y)
        
        when (action) {
            InputAction.MOVE_UP, InputAction.MOVE_DOWN, 
            InputAction.MOVE_LEFT, InputAction.MOVE_RIGHT -> {
                handleMovementTouch(action)
            }
            InputAction.JUMP -> {
                handleJumpTouch(currentTime)
            }
            InputAction.PAUSE -> {
                inputListener?.onPauseToggle()
            }
            else -> {
                // Общие касания экрана (пауза, рестарт и т.д.)
                handleGeneralTouch(x, y, currentTime)
            }
        }
        
        isProcessingTap = false
        return true
    }
    
    /**
     * Определяет действие по координатам касания
     */
    private fun detectTouchAction(x: Float, y: Float): InputAction {
        // Проверяем кнопки управления движением
        val distanceUp = hypot(x - controlCenterX, y - (controlCenterY - controlRadius * 2))
        val distanceDown = hypot(x - controlCenterX, y - (controlCenterY + controlRadius * 2))
        val distanceLeft = hypot(x - (controlCenterX - controlRadius * 2), y - controlCenterY)
        val distanceRight = hypot(x - (controlCenterX + controlRadius * 2), y - controlCenterY)
        val distanceJump = hypot(x - jumpButtonX, y - jumpButtonY)
        
        return when {
            distanceUp <= controlRadius -> InputAction.MOVE_UP
            distanceDown <= controlRadius -> InputAction.MOVE_DOWN
            distanceLeft <= controlRadius -> InputAction.MOVE_LEFT
            distanceRight <= controlRadius -> InputAction.MOVE_RIGHT
            distanceJump <= controlRadius * 1.5f -> InputAction.JUMP
            else -> InputAction.UNKNOWN
        }
    }
    
    /**
     * Обработка касаний кнопок движения
     */
    private fun handleMovementTouch(action: InputAction) {
        if (lastTappedDirection == action && !isFirstTap) {
            // Повторное нажатие той же кнопки - выполняем движение
            inputListener?.onMovementInput(action)
        } else {
            // Первое нажатие - поворачиваем игрока
            lastTappedDirection = action
            isFirstTap = false
            inputListener?.onInputAction(action)
        }
    }
    
    /**
     * Обработка касаний кнопки прыжка
     */
    private fun handleJumpTouch(currentTime: Long) {
        // Проверяем дабл-тап для прыжка
        if (currentTime - lastTapTimeForJump < doubleTapTimeout) {
            // Дабл-тап - обычный прыжок
            inputListener?.onJumpInput()
            lastTapTimeForJump = 0L // Сбрасываем для предотвращения тройного тапа
        } else {
            lastTapTimeForJump = currentTime
        }
    }
    
    /**
     * Обработка общих касаний экрана
     */
    private fun handleGeneralTouch(x: Float, y: Float, currentTime: Long) {
        // Проверяем тройной тап для остановки FLY
        checkTripleTap(currentTime)
        
        // Обычное касание экрана
        inputListener?.onInputAction(InputAction.PAUSE)
    }
    
    /**
     * Проверка тройного тапа
     */
    private fun checkTripleTap(currentTime: Long) {
        if (tapCount == 0 || currentTime - firstTapTime > tripleTapTimeout) {
            // Первый тап или тайм-аут
            tapCount = 1
            firstTapTime = currentTime
        } else {
            tapCount++
            if (tapCount >= 3) {
                // ТРОЙНОЙ ТАП ОБНАРУЖЕН
                Log.d("InputHandler", "🚫 ТРОЙНОЙ ТАП ОБНАРУЖЕН - ОСТАНАВЛИВАЕМ FLY!")
                inputListener?.onFlyModeStop()
                tapCount = 0 // Сбрасываем счетчик
            }
        }
    }
    
    /**
     * Обработка свайпов
     */
    private fun handleSwipe(direction: SwipeDetector.SwipeDirection, length: SwipeDetector.SwipeLength) {
        if (!useSwipeControls || !isActive) return
        
        Log.d("InputHandler", "🔄 Свайп обнаружен: $direction, длина: $length")
        
        val action = when (direction) {
            SwipeDetector.SwipeDirection.UP -> InputAction.MOVE_UP
            SwipeDetector.SwipeDirection.DOWN -> InputAction.MOVE_DOWN
            SwipeDetector.SwipeDirection.LEFT -> InputAction.MOVE_LEFT
            SwipeDetector.SwipeDirection.RIGHT -> InputAction.MOVE_RIGHT
        }
        
        // Длинный свайп = движение, короткий = поворот
        if (length == SwipeDetector.SwipeLength.LONG) {
            inputListener?.onMovementInput(action)
        } else {
            inputListener?.onInputAction(action)
        }
    }
    
    /**
     * Обработка нажатий аппаратных кнопок
     */
    fun handleKeyPress(keyCode: Int): Boolean {
        if (!isActive) return false
        
        return when (keyCode) {
            android.view.KeyEvent.KEYCODE_BACK -> {
                inputListener?.onGameExit()
                true
            }
            android.view.KeyEvent.KEYCODE_MENU -> {
                inputListener?.onPauseToggle()
                true
            }
            android.view.KeyEvent.KEYCODE_ENTER,
            android.view.KeyEvent.KEYCODE_SPACE -> {
                inputListener?.onJumpInput()
                true
            }
            // Стрелки клавиатуры (для эмулятора/внешней клавиатуры)
            android.view.KeyEvent.KEYCODE_DPAD_UP -> {
                inputListener?.onInputAction(InputAction.MOVE_UP)
                true
            }
            android.view.KeyEvent.KEYCODE_DPAD_DOWN -> {
                inputListener?.onInputAction(InputAction.MOVE_DOWN)
                true
            }
            android.view.KeyEvent.KEYCODE_DPAD_LEFT -> {
                inputListener?.onInputAction(InputAction.MOVE_LEFT)
                true
            }
            android.view.KeyEvent.KEYCODE_DPAD_RIGHT -> {
                inputListener?.onInputAction(InputAction.MOVE_RIGHT)
                true
            }
            else -> false
        }
    }
    
    /**
     * Отрисовывает контролы на экране (опционально)
     */
    override fun render(canvas: Canvas, gameView: GameView) {
        if (!isActive || inputType == InputType.SWIPE_CONTROLS) return
        
        // Здесь можно добавить отрисовку кнопок управления
        // пока что оставляем пустым
    }
    
    // === НАСТРОЙКИ ===
    
    fun setInputType(type: InputType) {
        inputType = type
        Log.d("InputHandler", "Тип ввода изменен на: $type")
    }
    
    fun setUseSwipeControls(enabled: Boolean) {
        useSwipeControls = enabled
        Log.d("InputHandler", "Свайп контролы: $enabled")
    }
    
    fun setCanJumpOverGaps(enabled: Boolean) {
        canJumpOverGaps = enabled
        Log.d("InputHandler", "Прыжки через пустоту: $enabled")
    }
    
    fun resetInputState() {
        lastTappedDirection = null
        isFirstTap = true
        tapCount = 0
        lastTapTime = 0L
        lastTapTimeForJump = 0L
        firstTapTime = 0L
        isProcessingTap = false
        Log.d("InputHandler", "Состояние ввода сброшено")
    }
    
    // === ГЕТТЕРЫ ===
    
    fun getInputType(): InputType = inputType
    fun isUsingSwipeControls(): Boolean = useSwipeControls
    fun canJumpOverGaps(): Boolean = canJumpOverGaps
    fun getControlRadius(): Float = controlRadius
    fun getControlCenter(): Pair<Float, Float> = Pair(controlCenterX, controlCenterY)
    fun getJumpButtonPosition(): Pair<Float, Float> = Pair(jumpButtonX, jumpButtonY)
    fun getLastTappedDirection(): InputAction? = lastTappedDirection
    
    // === ВСПОМОГАТЕЛЬНЫЕ МЕТОДЫ ===
    
    /**
     * Проверяет, находится ли точка в пределах кнопки
     */
    fun isPointInButton(x: Float, y: Float, buttonX: Float, buttonY: Float, radius: Float = controlRadius): Boolean {
        return hypot(x - buttonX, y - buttonY) <= radius
    }
    
    /**
     * Возвращает ближайшую кнопку к указанной точке
     */
    fun getNearestControl(x: Float, y: Float): InputAction {
        val distances = mapOf(
            InputAction.MOVE_UP to hypot(x - controlCenterX, y - (controlCenterY - controlRadius * 2)),
            InputAction.MOVE_DOWN to hypot(x - controlCenterX, y - (controlCenterY + controlRadius * 2)),
            InputAction.MOVE_LEFT to hypot(x - (controlCenterX - controlRadius * 2), y - controlCenterY),
            InputAction.MOVE_RIGHT to hypot(x - (controlCenterX + controlRadius * 2), y - controlCenterY),
            InputAction.JUMP to hypot(x - jumpButtonX, y - jumpButtonY)
        )
        
        return distances.minByOrNull { it.value }?.key ?: InputAction.UNKNOWN
    }
    
    /**
     * Создает отчет о состоянии ввода
     */
    fun getInputReport(): String {
        val report = StringBuilder()
        
        report.appendLine("📱 СОСТОЯНИЕ СИСТЕМЫ ВВОДА")
        report.appendLine("============================")
        report.appendLine("Тип ввода: $inputType")
        report.appendLine("Свайп контролы: $useSwipeControls")
        report.appendLine("Прыжки через пустоту: $canJumpOverGaps")
        report.appendLine("Экран: ${screenWidth}x${screenHeight}")
        report.appendLine("Центр контролов: ($controlCenterX, $controlCenterY)")
        report.appendLine("Кнопка прыжка: ($jumpButtonX, $jumpButtonY)")
        report.appendLine("Последнее направление: $lastTappedDirection")
        report.appendLine("Обработка тапа: $isProcessingTap")
        report.appendLine("Система активна: $isActive")
        
        return report.toString()
    }
    
    override fun dispose() {
        super.dispose()
        
        inputListener = null
        resetInputState()
        
        Log.d("InputHandler", "Система ввода освобождена")
    }
} 