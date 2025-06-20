package com.example.myappy2

import com.example.myappy2.model.Sticker

data class Cell(
    val isPlatform: Boolean, // true, если это платформа, false — пустая клетка
    var y: Float = 0f,
    val isFinalPlatform: Boolean = false,
    val platformType: Int = 0, // 0=обычная, 1=красная, 2=зелёная
    var sticker: Sticker? = null // Стикер на этой клетке (если есть)
)