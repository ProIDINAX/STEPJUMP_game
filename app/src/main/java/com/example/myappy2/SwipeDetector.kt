package com.example.myappy2

import android.view.MotionEvent
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.sqrt

/**
 * Детектор свайпов для сенсорного управления
 */
class SwipeDetector(
    private val onSwipe: (SwipeDirection, SwipeLength) -> Unit
) {

    // Константы для настройки чувствительности (максимально мягкие)
    companion object {
        private const val MIN_SWIPE_DISTANCE = 5f      // Очень маленькая дистанция
        private const val NORMAL_SWIPE_THRESHOLD = 60f  // Не используется
        private const val MAX_OFF_PATH = 100f          // Не используется
    }

    enum class SwipeDirection {
        UP, DOWN, LEFT, RIGHT
    }

    enum class SwipeLength {
        SHORT, LONG
    }

    private var startX = 0f
    private var startY = 0f
    private var startTime = 0L

    /**
     * Обрабатывает события касания
     * @return true если событие обработано, false иначе
     */
    fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.action) {
            MotionEvent.ACTION_DOWN -> {
                startX = event.x
                startY = event.y
                startTime = System.currentTimeMillis()
                return true
            }
            
            MotionEvent.ACTION_UP -> {
                val endX = event.x
                val endY = event.y
                val endTime = System.currentTimeMillis()
                
                // Вычисляем дистанцию и направление
                val deltaX = endX - startX
                val deltaY = endY - startY
                val distance = sqrt(deltaX * deltaX + deltaY * deltaY)
                
                // Проверяем минимальную дистанцию
                if (distance < MIN_SWIPE_DISTANCE) {
                    android.util.Log.d("SwipeDetector", "Свайп слишком короткий: $distance < $MIN_SWIPE_DISTANCE")
                    return false
                }
                
                // Определяем направление свайпа
                val direction = getSwipeDirection(deltaX, deltaY)
                if (direction == null) {
                    android.util.Log.d("SwipeDetector", "Свайп слишком диагональный: deltaX=$deltaX, deltaY=$deltaY")
                    return false // Слишком диагональный свайп
                }
                
                // Все свайпы считаются короткими (для поворота/шага)
                val length = SwipeLength.SHORT
                
                // Вызываем callback
                android.util.Log.d("SwipeDetector", "Свайп: $direction, дистанция: $distance")
                onSwipe(direction, length)
                return true
            }
        }
        return false
    }

    /**
     * Определяет направление свайпа на основе дельт координат (максимально простая логика)
     */
    private fun getSwipeDirection(deltaX: Float, deltaY: Float): SwipeDirection? {
        val absDeltaX = abs(deltaX)
        val absDeltaY = abs(deltaY)
        
        // Принимаем ЛЮБОЕ направление - никаких проверок диагональности!
        
        // Определяем основное направление
        return when {
            absDeltaX > absDeltaY -> {
                // Горизонтальный свайп
                if (deltaX > 0) SwipeDirection.RIGHT else SwipeDirection.LEFT
            }
            else -> {
                // Вертикальный свайп
                if (deltaY > 0) SwipeDirection.DOWN else SwipeDirection.UP
            }
        }
    }
} 