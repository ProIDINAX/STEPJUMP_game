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
        SLOW_DOWN("Замедление", 50, "Временно замедляет игру"),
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
                    in 0..34 -> BONUS            // 35% шанс
                    in 35..49 -> SPEED_UP        // 15% шанс
                    in 50..64 -> SLOW_DOWN       // 15% шанс
                    in 65..74 -> JUMP            // 10% шанс
                    in 75..84 -> EXTRA_LIFE      // 10% шанс
                    in 85..89 -> FLY             // 5% шанс (редкий!)
                    else -> INSTANT_DEATH        // 10% шанс
                }
            }
            
            /**
             * Получить случайный тип стикера исключая FLY (после того как он уже был сгенерирован)
             */
            fun getRandomTypeExcludingFly(): StickerType {
                val random = (0..99).random()
                return when (random) {
                    in 0..36 -> BONUS            // 37% шанс
                    in 37..52 -> SPEED_UP        // 16% шанс
                    in 53..68 -> SLOW_DOWN       // 16% шанс
                    in 69..79 -> JUMP            // 11% шанс
                    in 80..89 -> EXTRA_LIFE      // 10% шанс
                    else -> INSTANT_DEATH        // 10% шанс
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
            StickerType.SLOW_DOWN -> StickerEffect(scoreChange = type.scoreValue, speedMultiplier = 0.7f, duration = 5000L)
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
    val enableFlyMode: Boolean = false
) 