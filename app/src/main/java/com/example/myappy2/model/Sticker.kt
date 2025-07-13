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
        BIO("Bio", 5, "Отключает врагов на время"),
        BOMB("Бомба", 0, "Взрывает платформу через 3 секунды");
        
        companion object {
            /**
             * Получить случайный тип стикера с весами вероятности
             */
            fun getRandomType(): StickerType {
                val random = (0..99).random()
                return when (random) {
                    in 0..14 -> BONUS            // 15% шанс (уменьшено)
                    in 15..29 -> FRUIT           // 15% шанс (уменьшено)
                    in 30..47 -> SPEED_UP        // 18% шанс (уменьшено)
                    in 48..57 -> INSTANT_DEATH   // 10% шанс (уменьшено)
                    in 58..65 -> BIO            // 8% шанс (уменьшено)
                    in 66..71 -> EXTRA_LIFE      // 6% шанс (уменьшено)
                    in 72..75 -> FLY             // 4% шанс (уменьшено)
                    in 76..79 -> WEED            // 4% шанс (уменьшено)
                    in 80..81 -> ZOOM            // 2% шанс (уменьшено)
                    in 82..91 -> BOMB            // 10% шанс (увеличено!)
                    else -> JUMP                 // 8% шанс (fallback)
                }
            }
            
            /**
             * Получить случайный тип стикера исключая FLY (после того как он уже был сгенерирован)
             */
            fun getRandomTypeExcludingFly(): StickerType {
                val random = (0..99).random()
                return when (random) {
                    in 0..16 -> BONUS            // 17% шанс (уменьшено)
                    in 17..33 -> FRUIT           // 17% шанс (уменьшено)
                    in 34..52 -> SPEED_UP        // 19% шанс (уменьшено)
                    in 53..63 -> INSTANT_DEATH   // 11% шанс (уменьшено)
                    in 64..71 -> JUMP            // 8% шанс (уменьшено)
                    in 72..79 -> BIO            // 8% шанс (уменьшено)
                    in 80..81 -> ZOOM            // 2% шанс (уменьшено)
                    in 82..83 -> EXTRA_LIFE      // 2% шанс (уменьшено)
                    in 84..93 -> BOMB            // 10% шанс (увеличено!)
                    else -> WEED                 // 6% шанс (fallback)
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
            StickerType.BOMB -> StickerEffect(scoreChange = type.scoreValue, enableBombMode = true)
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
    val disableEnemySpawn: Boolean = false,
    val enableBombMode: Boolean = false
) 