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

    // Константы для настройки чувствительности - более строгие для избежания ложных срабатываний
    companion object {
        private const val MIN_SWIPE_DISTANCE = 50f     // Увеличиваем минимальную дистанцию
        private const val MIN_SWIPE_TIME = 50L         // Минимальное время свайпа (мс)
        private const val MAX_SWIPE_TIME = 1000L       // Максимальное время свайпа (мс)
        private const val MAX_TAP_DISTANCE = 30f       // Максимальное движение для тапа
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
                val swipeTime = endTime - startTime
                
                // Вычисляем дистанцию и направление
                val deltaX = endX - startX
                val deltaY = endY - startY
                val distance = sqrt(deltaX * deltaX + deltaY * deltaY)
                
                // Проверяем не слишком ли это быстро/медленно для свайпа
                if (swipeTime < MIN_SWIPE_TIME) {
                    android.util.Log.d("SwipeDetector", "Движение слишком быстрое: ${swipeTime}мс < ${MIN_SWIPE_TIME}мс (вероятно тап)")
                    return false
                }
                
                if (swipeTime > MAX_SWIPE_TIME) {
                    android.util.Log.d("SwipeDetector", "Движение слишком медленное: ${swipeTime}мс > ${MAX_SWIPE_TIME}мс")
                    return false
                }
                
                // Если движение очень маленькое - это тап, не свайп
                if (distance < MAX_TAP_DISTANCE) {
                    android.util.Log.d("SwipeDetector", "Движение слишком маленькое для свайпа: $distance < $MAX_TAP_DISTANCE (это тап)")
                    return false
                }
                
                // Проверяем минимальную дистанцию свайпа
                if (distance < MIN_SWIPE_DISTANCE) {
                    android.util.Log.d("SwipeDetector", "Свайп недостаточно длинный: $distance < $MIN_SWIPE_DISTANCE")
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
                android.util.Log.d("SwipeDetector", "Валидный свайп: $direction, дистанция: $distance, время: ${swipeTime}мс")
                onSwipe(direction, length)
                return true
            }
        }
        return false
    }

    /**
     * Определяет направление свайпа на основе дельт координат - требует четкое направление
     */
    private fun getSwipeDirection(deltaX: Float, deltaY: Float): SwipeDirection? {
        val absDeltaX = abs(deltaX)
        val absDeltaY = abs(deltaY)
        
        // Требуем чтобы одно направление было явно доминирующим (в 1.5 раза больше)
        val directionRatio = 1.5f
        
        // Определяем основное направление с проверкой четкости
        return when {
            absDeltaX > absDeltaY * directionRatio -> {
                // Четкий горизонтальный свайп
                if (deltaX > 0) SwipeDirection.RIGHT else SwipeDirection.LEFT
            }
            absDeltaY > absDeltaX * directionRatio -> {
                // Четкий вертикальный свайп
                if (deltaY > 0) SwipeDirection.DOWN else SwipeDirection.UP
            }
            else -> {
                // Слишком диагональный свайп - не принимаем
                android.util.Log.d("SwipeDetector", "Свайп слишком диагональный: X=$absDeltaX, Y=$absDeltaY")
                null
            }
        }
    }
} 