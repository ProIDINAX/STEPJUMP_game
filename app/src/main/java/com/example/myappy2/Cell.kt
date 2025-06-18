package com.example.myappy2

data class Cell(
    val isPlatform: Boolean, // true, если это платформа, false — пустая клетка
    var y: Float = 0f,
    val isFinalPlatform: Boolean = false,
    val platformType: Int = 0 // 0=обычная, 1=красная, 2=зелёная
)