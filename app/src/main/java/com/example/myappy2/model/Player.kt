package com.example.myappy2.model

data class Player(
    val x: Float = 0f,
    val y: Float = 0f,
    val direction: Direction = Direction.UP,
    val isWalking: Boolean = false,
    val walkFrame: Int = 0,
    val isAlive: Boolean = true,
    val jumpScale: Float = 1.0f,
    val isJumping: Boolean = false,
    val jumpStartTime: Long = 0L
) {
    companion object {
        const val WALK_ANIMATION_SPEED = 75L // мс между кадрами анимации
        const val WALK_FRAMES_COUNT = 2
        const val JUMP_ANIMATION_DURATION = 300L // 300мс на анимацию прыжка
        const val JUMP_SCALE_MAX = 1.3f // Максимальное увеличение при прыжке
    }
} 