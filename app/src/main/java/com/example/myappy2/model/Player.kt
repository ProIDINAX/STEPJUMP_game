package com.example.myappy2.model

data class Player(
    val x: Float = 0f,
    val y: Float = 0f,
    val direction: Direction = Direction.UP,
    val isWalking: Boolean = false,
    val walkFrame: Int = 0,
    val isAlive: Boolean = true
) {
    companion object {
        const val WALK_ANIMATION_SPEED = 75L // мс между кадрами анимации
        const val WALK_FRAMES_COUNT = 2
    }
} 