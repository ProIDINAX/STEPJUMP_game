package com.example.myappy2.model

import android.graphics.RectF

data class Enemy(
    val id: Int,
    var x: Float,
    var y: Float,
    val speed: Float = 100f,
    var isActive: Boolean = true,
    var animationFrame: Int = 0,
    var lastAnimationTime: Long = 0L
) {
    companion object {
        const val SIZE = 256f // Размер врага увеличен в 4 раза
        const val ANIMATION_SPEED = 200L // мс между кадрами анимации
        const val ANIMATION_FRAMES = 3
    }
    
    fun update(deltaTime: Float, screenWidth: Float, currentTime: Long) {
        if (isActive) {
            x += speed * deltaTime
            
            // Обновляем анимацию
            if (currentTime - lastAnimationTime > ANIMATION_SPEED) {
                animationFrame = (animationFrame + 1) % ANIMATION_FRAMES
                lastAnimationTime = currentTime
            }
            
            // Если враг ушёл за правый край - деактивируем
            if (x > screenWidth + SIZE) {
                isActive = false
            }
        }
    }
    
    fun getBounds(): RectF {
        return RectF(x, y, x + SIZE, y + SIZE)
    }
} 