package com.example.myappy2.model

/**
 * Класс для представления стикеров на платформах
 */
data class Sticker(
    val type: StickerType,
    val x: Float,
    val y: Float,
    val isCollected: Boolean = false,
    val fruitIconIndex: Int = 0, // Индекс иконки для FRUIT стикеров
    val deathIconIndex: Int = 0 // Индекс иконки для DEATH стикеров
) {
    
    enum class StickerType(
        val displayName: String,
        val scoreValue: Int,
        val description: String
    ) {
        // Бонусные стикеры
        BONUS("Бонус", 10, "Дает дополнительные очки"),
        FRUIT("Фрукт", 5, "Дает небольшие очки"),
        EXTRA_LIFE("Жизнь", 5, "Дает дополнительную жизнь"),
        
        // Особые эффекты  
        SPEED_UP("Ускорение", 5, "Временно ускоряет игру"),
        WEED("Трава", -10, "Замедление с эффектом травы"),
        JUMP("Прыжок", 5, "Одноразовый свободный прыжок"),
        FLY("Полет", 5, "Левитация до конца уровня"),
        ZOOM("Зум", 5, "Временно уменьшает масштаб для обзора"),
        
        // Негативные стикеры
        INSTANT_DEATH("Смерть", 0, "Мгновенная смерть"),
        BIO("Bio", 5, "Отключает врагов на время");
        
        companion object {
            /**
             * Получить случайный тип стикера с весами вероятности
             */
            fun getRandomType(): StickerType {
                val random = (0..99).random()
                return when (random) {
                    in 0..20 -> BONUS            // 21% шанс
                    in 21..40 -> FRUIT           // 20% шанс
                    in 41..55 -> SPEED_UP        // 15% шанс
                    in 56..65 -> INSTANT_DEATH   // 10% шанс
                    in 66..73 -> BIO            // 8% шанс
                    in 74..78 -> EXTRA_LIFE      // 5% шанс
                    in 79..81 -> FLY             // 3% шанс (редкий!)
                    in 82..84 -> WEED            // 3% шанс
                    in 85..89 -> ZOOM            // 5% шанс (снижено до разумных пределов)
                    else -> JUMP                 // 15% шанс (90-99)
                }
            }
            
            /**
             * Получить случайный тип стикера исключая FLY (после того как он уже был сгенерирован)
             */
            fun getRandomTypeExcludingFly(): StickerType {
                val random = (0..99).random()
                return when (random) {
                    in 0..22 -> BONUS            // 23% шанс
                    in 23..42 -> FRUIT           // 20% шанс
                    in 43..57 -> SPEED_UP        // 15% шанс
                    in 58..67 -> INSTANT_DEATH   // 10% шанс
                    in 68..75 -> BIO            // 8% шанс
                    in 76..80 -> EXTRA_LIFE      // 5% шанс
                    in 81..83 -> WEED            // 3% шанс
                    in 84..88 -> ZOOM            // 5% шанс (снижено до разумных пределов)
                    in 89..99 -> JUMP            // 11% шанс
                    else -> BONUS                // fallback на BONUS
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
            StickerType.FRUIT -> StickerEffect(scoreChange = type.scoreValue)
            StickerType.EXTRA_LIFE -> StickerEffect(scoreChange = type.scoreValue, livesChange = 1)
            StickerType.SPEED_UP -> StickerEffect(scoreChange = type.scoreValue, speedMultiplier = 1.7f, duration = 5000L)
            StickerType.WEED -> StickerEffect(scoreChange = type.scoreValue, speedMultiplier = 0.7f, duration = 5000L, enableWeedMode = true)
            StickerType.JUMP -> StickerEffect(scoreChange = type.scoreValue, enableJumpMode = true)
            StickerType.FLY -> StickerEffect(scoreChange = type.scoreValue, enableFlyMode = true)
            StickerType.ZOOM -> StickerEffect(scoreChange = type.scoreValue, enableZoomMode = true, duration = 8000L)
            StickerType.INSTANT_DEATH -> StickerEffect(instantDeath = true)
            StickerType.BIO -> StickerEffect(scoreChange = type.scoreValue, disableEnemySpawn = true, duration = 15000L)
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
    val enableZoomMode: Boolean = false,
    val enableWeedMode: Boolean = false,
    val disableEnemySpawn: Boolean = false
) 