package com.example.myappy2.model

import android.graphics.Color

/**
 * Класс для представления стикеров на платформах
 */
data class Sticker(
    val type: StickerType,
    val x: Float,
    val y: Float,
    val isCollected: Boolean = false
) {
    
    enum class StickerType(
        val displayName: String,
        val color: Int,
        val symbol: String,
        val scoreValue: Int,
        val description: String
    ) {
        // Бонусные стикеры
        SCORE_BONUS("Очки", Color.YELLOW, "+", 100, "Дает дополнительные очки"),
        EXTRA_LIFE("Жизнь", Color.RED, "♥", 0, "Дает дополнительную жизнь"),
        
        // Особые эффекты  
        SPEED_UP("Ускорение", Color.CYAN, "↑", 50, "Временно ускоряет игру"),
        SLOW_DOWN("Замедление", Color.BLUE, "↓", 50, "Временно замедляет игру"),
        
        // Негативные стикеры
        SCORE_PENALTY("Штраф", Color.MAGENTA, "-", -50, "Отнимает очки"),
        INSTANT_DEATH("Смерть", Color.BLACK, "☠", 0, "Мгновенная смерть");
        
        companion object {
            /**
             * Получить случайный тип стикера с весами вероятности
             */
            fun getRandomType(): StickerType {
                val random = (0..99).random()
                return when (random) {
                    in 0..35 -> SCORE_BONUS      // 36% шанс
                    in 36..50 -> SPEED_UP        // 15% шанс  
                    in 51..65 -> SLOW_DOWN       // 15% шанс
                    in 66..75 -> SCORE_PENALTY   // 10% шанс
                    in 76..85 -> EXTRA_LIFE      // 10% шанс
                    else -> INSTANT_DEATH        // 14% шанс
                }
            }
        }
    }
    
    /**
     * Применить эффект стикера
     */
    fun applyEffect(): StickerEffect {
        return when (type) {
            StickerType.SCORE_BONUS -> StickerEffect(scoreChange = type.scoreValue)
            StickerType.EXTRA_LIFE -> StickerEffect(livesChange = 1)
            StickerType.SPEED_UP -> StickerEffect(scoreChange = type.scoreValue, speedMultiplier = 1.5f, duration = 5000L)
            StickerType.SLOW_DOWN -> StickerEffect(scoreChange = type.scoreValue, speedMultiplier = 0.7f, duration = 5000L)
            StickerType.SCORE_PENALTY -> StickerEffect(scoreChange = type.scoreValue)
            StickerType.INSTANT_DEATH -> StickerEffect(instantDeath = true)
        }
    }
}

/**
 * Эффект от применения стикера
 */
data class StickerEffect(
    val scoreChange: Int = 0,
    val livesChange: Int = 0,
    val speedMultiplier: Float = 1.0f,
    val duration: Long = 0L,
    val instantDeath: Boolean = false
) 