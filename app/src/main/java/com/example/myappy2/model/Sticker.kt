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
        ZOOM("Зум", 5, "Эффект масштабирования камеры"),
        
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
                    in 0..17 -> BONUS            // 18% шанс (поделили с FRUIT)
                    in 18..35 -> FRUIT           // 18% шанс (новый)
                    in 36..55 -> SPEED_UP        // 20% шанс
                    in 56..67 -> INSTANT_DEATH   // 12% шанс (увеличено)
                    in 68..77 -> BIO            // 10% шанс (увеличено)
                    in 78..84 -> EXTRA_LIFE      // 7% шанс (уменьшено)
                    in 85..89 -> FLY             // 5% шанс (редкий!)
                    in 90..94 -> WEED            // 5% шанс
                    in 95..97 -> ZOOM            // 3% шанс (редкий!)
                    else -> JUMP                 // 2% шанс (98-99)
                }
            }
            
            /**
             * Получить случайный тип стикера исключая FLY (после того как он уже был сгенерирован)
             */
            fun getRandomTypeExcludingFly(): StickerType {
                val random = (0..99).random()
                return when (random) {
                    in 0..19 -> BONUS            // 20% шанс (поделили с FRUIT)
                    in 20..39 -> FRUIT           // 20% шанс (новый)
                    in 40..60 -> SPEED_UP        // 21% шанс
                    in 61..73 -> INSTANT_DEATH   // 13% шанс
                    in 74..83 -> JUMP            // 10% шанс
                    in 84..93 -> BIO            // 10% шанс
                    in 94..96 -> ZOOM            // 3% шанс
                    in 97..99 -> EXTRA_LIFE      // 3% шанс
                    else -> WEED                 // 0% шанс (fallback)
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
            StickerType.ZOOM -> StickerEffect(scoreChange = type.scoreValue, enableZoomMode = true, duration = 5000L)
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
    val enableWeedMode: Boolean = false,
    val enableZoomMode: Boolean = false,
    val disableEnemySpawn: Boolean = false
) 