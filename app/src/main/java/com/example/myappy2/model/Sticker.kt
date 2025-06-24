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
                    in 0..29 -> BONUS            // 30% шанс
                    in 30..39 -> SPEED_UP        // 10% шанс
                    in 40..49 -> SLOW_DOWN       // 10% шанс
                    in 50..59 -> JUMP            // 10% шанс
                    in 60..69 -> EXTRA_LIFE      // 10% шанс
                    in 70..89 -> FLY             // 20% шанс (для тестирования!)
                    else -> INSTANT_DEATH        // 10% шанс
                }
            }
            
            /**
             * Получить случайный тип стикера исключая FLY (после того как он уже был сгенерирован)
             */
            fun getRandomTypeExcludingFly(): StickerType {
                val random = (0..99).random()
                return when (random) {
                    in 0..35 -> BONUS            // 36% шанс
                    in 36..51 -> SPEED_UP        // 16% шанс (увеличен)
                    in 52..67 -> SLOW_DOWN       // 16% шанс (увеличен)
                    in 68..77 -> JUMP            // 10% шанс (увеличен)
                    in 78..87 -> EXTRA_LIFE      // 10% шанс (увеличен)
                    else -> INSTANT_DEATH        // 12% шанс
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