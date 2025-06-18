package com.example.myappy2

data class Cell(
    val isPlatform: Boolean, // true, если это платформа, false — пустая клетка
    var y: Float = 0f,
    val isFinalPlatform: Boolean = false
)