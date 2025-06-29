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
                    in 0..18 -> BONUS            // 19% шанс (поделили с FRUIT)
                    in 19..37 -> FRUIT           // 19% шанс (новый)
                    in 38..57 -> SPEED_UP        // 20% шанс
                    in 58..69 -> INSTANT_DEATH   // 12% шанс (увеличено)
                    in 70..79 -> BIO            // 10% шанс (увеличено)
                    in 80..86 -> EXTRA_LIFE      // 7% шанс (уменьшено)
                    in 87..91 -> FLY             // 5% шанс (редкий!)
                    in 92..96 -> WEED            // 5% шанс
                    else -> JUMP                 // 3% шанс (97-99)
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
                    in 94..99 -> EXTRA_LIFE      // 6% шанс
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
            StickerType.SPEED_UP -> StickerEffect(scoreChange = type.scoreValue, speedMultiplier = 2.0f, duration = 5000L)
            StickerType.WEED -> StickerEffect(scoreChange = type.scoreValue, speedMultiplier = 0.7f, duration = 5000L, enableWeedMode = true)
            StickerType.JUMP -> StickerEffect(scoreChange = type.scoreValue, enableJumpMode = true)
            StickerType.FLY -> StickerEffect(scoreChange = type.scoreValue, enableFlyMode = true)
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
    val disableEnemySpawn: Boolean = false
) 