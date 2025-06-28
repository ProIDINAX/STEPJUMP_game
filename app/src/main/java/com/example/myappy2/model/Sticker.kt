package com.example.myappy2.model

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
        val scoreValue: Int,
        val description: String
    ) {
        // Бонусные стикеры
        BONUS("Бонус", 10, "Дает дополнительные очки"),
        EXTRA_LIFE("Жизнь", 0, "Дает дополнительную жизнь"),
        
        // Особые эффекты  
        SPEED_UP("Ускорение", 50, "Временно ускоряет игру"),
        WEED("Трава", 50, "Замедление с эффектом травы"),
        JUMP("Прыжок", 0, "Одноразовый свободный прыжок"),
        FLY("Полет", 0, "Левитация до конца уровня"),
        
        // Негативные стикеры
        INSTANT_DEATH("Смерть", 0, "Мгновенная смерть");
        
        companion object {
            /**
             * Получить случайный тип стикера с весами вероятности
             */
            fun getRandomType(): StickerType {
                val random = (0..99).random()
                return when (random) {
                    in 0..37 -> BONUS            // 38% шанс
                    in 38..57 -> SPEED_UP        // 20% шанс (увеличено)
                    in 58..62 -> WEED            // 5% шанс
                    in 63..74 -> JUMP            // 12% шанс
                    in 75..83 -> EXTRA_LIFE      // 9% шанс (уменьшено)
                    in 84..88 -> FLY             // 5% шанс (редкий!)
                    else -> INSTANT_DEATH        // 13% шанс (увеличено)
                }
            }
            
            /**
             * Получить случайный тип стикера исключая FLY (после того как он уже был сгенерирован)
             */
            fun getRandomTypeExcludingFly(): StickerType {
                val random = (0..99).random()
                return when (random) {
                    in 0..39 -> BONUS            // 40% шанс
                    in 40..60 -> SPEED_UP        // 21% шанс (увеличено)
                    in 61..65 -> WEED            // 5% шанс
                    in 66..78 -> JUMP            // 13% шанс
                    in 79..87 -> EXTRA_LIFE      // 9% шанс (уменьшено)
                    else -> INSTANT_DEATH        // 13% шанс (увеличено)
                }
            }
        }
    }
    
    /**
     * Применить эффект стикера
     */
    fun applyEffect(): StickerEffect {
        return when (type) {
            StickerType.BONUS -> StickerEffect(scoreChange = type.scoreValue)
            StickerType.EXTRA_LIFE -> StickerEffect(livesChange = 1)
            StickerType.SPEED_UP -> StickerEffect(scoreChange = type.scoreValue, speedMultiplier = 1.5f, duration = 5000L)
            StickerType.WEED -> StickerEffect(scoreChange = type.scoreValue, speedMultiplier = 0.7f, duration = 5000L, enableWeedMode = true)
            StickerType.JUMP -> StickerEffect(enableJumpMode = true)
            StickerType.FLY -> StickerEffect(enableFlyMode = true)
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
    val instantDeath: Boolean = false,
    val enableJumpMode: Boolean = false,
    val enableFlyMode: Boolean = false,
    val enableWeedMode: Boolean = false
) 