package com.example.myappy2.model

data class GameState(
    val level: Int = 1,
    val score: Int = 0,
    val isGameOver: Boolean = false,
    val isPaused: Boolean = false,
    val isGameWon: Boolean = false
) 