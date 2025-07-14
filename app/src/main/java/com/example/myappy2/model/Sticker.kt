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
    val deathIconIndex: Int = 0, // Индекс иконки для DEATH стикеров
    val luckIconIndex: Int = 0 // Индекс иконки для LUCK стикеров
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
        CAT("Кот", 50, "Дает много очков"),
        CASH("Деньги", 100, "Дает очень много очков"),
        LUCK("Удача", 20, "Дает очки и жизнь"),
        
        // Особые эффекты  
        SPEED_UP("Ускорение", 5, "Временно ускоряет игру"),
        WEED("Трава", -10, "Замедление с эффектом травы"),
        JUMP("Прыжок", 5, "Одноразовый свободный прыжок"),
        FLY("Полет", 5, "Левитация до конца уровня"),
        ZOOM("Зум", 5, "Эффект масштабирования камеры"),
        PSILO("Псило", 5, "Анаглиф 3D эффект"),

        // Негативные стикеры
        INSTANT_DEATH("Смерть", -1, "Мгновенная смерть"),
        BOMB("Бомба", -5, "Взрывает платформы вокруг"),
        BIO("Био", 0, "Убивает всех врагов зеленым паром")
    }
    
    companion object {
        // Счетчики для редких стикеров
        private var cashStickersGenerated = 0
        private var luckStickersGenerated = 0
        
        /**
         * Получить случайный тип стикера с весами вероятности
         */
        fun getRandomType(currentRow: Int = -1): StickerType {
            val random = (0..99).random()
            
            // Проверяем ограничения для редких стикеров
            val canGenerateCash = cashStickersGenerated < 1
            val canGenerateLuck = luckStickersGenerated < 1
            
            return when (random) {
                in 0..12 -> StickerType.BONUS            // 13% шанс
                in 13..25 -> StickerType.FRUIT           // 13% шанс
                in 26..42 -> StickerType.SPEED_UP        // 17% шанс
                in 43..52 -> StickerType.INSTANT_DEATH   // 10% шанс
                in 53..60 -> StickerType.BIO            // 8% шанс
                in 61..66 -> StickerType.EXTRA_LIFE      // 6% шанс
                in 67..70 -> StickerType.FLY             // 4% шанс
                in 71..74 -> StickerType.WEED            // 4% шанс
                in 75..76 -> StickerType.ZOOM            // 2% шанс
                in 77..80 -> StickerType.PSILO           // 4% шанс (как WEED)
                in 79..88 -> StickerType.BOMB            // 10% шанс
                in 89..89 -> StickerType.CAT             // 1% шанс
                in 90..94 -> if (canGenerateCash) StickerType.CASH else StickerType.JUMP  // 5% шанс CASH (с ограничениями)
                in 95..99 -> if (canGenerateLuck) StickerType.LUCK else StickerType.JUMP  // 5% шанс LUCK (с ограничениями)
                else -> StickerType.JUMP                 // 0% шанс (fallback)
            }.also { stickerType ->
                // Обновляем счетчики и позиции для редких стикеров
                when (stickerType) {
                    StickerType.CASH -> {
                        cashStickersGenerated++
                        android.util.Log.d("Sticker", "💰 CASH стикер сгенерирован! Счетчик: $cashStickersGenerated")
                    }
                    StickerType.LUCK -> {
                        luckStickersGenerated++
                        android.util.Log.d("Sticker", "🍀 LUCK стикер сгенерирован! Счетчик: $luckStickersGenerated")
                    }
                    else -> {}
                }
            }
        }
        
        /**
         * Получить случайный тип стикера исключая FLY (после того как он уже был сгенерирован)
         */
        fun getRandomTypeExcludingFly(currentRow: Int = -1): StickerType {
            val random = (0..99).random()
            
            // Проверяем ограничения для редких стикеров
            val canGenerateCash = cashStickersGenerated < 1
            val canGenerateLuck = luckStickersGenerated < 1
            
            return when (random) {
                in 0..14 -> StickerType.BONUS            // 15% шанс
                in 15..29 -> StickerType.FRUIT           // 15% шанс
                in 30..47 -> StickerType.SPEED_UP        // 18% шанс
                in 48..58 -> StickerType.INSTANT_DEATH   // 11% шанс
                in 59..66 -> StickerType.JUMP            // 8% шанс
                in 67..74 -> StickerType.BIO            // 8% шанс
                in 75..76 -> StickerType.ZOOM            // 2% шанс
                in 77..80 -> StickerType.PSILO           // 4% шанс (как WEED)
                in 79..80 -> StickerType.EXTRA_LIFE      // 2% шанс
                in 81..90 -> StickerType.BOMB            // 10% шанс
                in 91..91 -> StickerType.CAT             // 1% шанс
                in 92..96 -> if (canGenerateCash) StickerType.CASH else StickerType.WEED  // 5% шанс CASH (с ограничениями)
                in 97..99 -> if (canGenerateLuck) StickerType.LUCK else StickerType.WEED  // 5% шанс LUCK (с ограничениями)
                else -> StickerType.WEED                 // 0% шанс (fallback)
            }.also { stickerType ->
                // Обновляем счетчики и позиции для редких стикеров
                when (stickerType) {
                    StickerType.CASH -> {
                        cashStickersGenerated++
                        android.util.Log.d("Sticker", "💰 CASH стикер сгенерирован! Счетчик: $cashStickersGenerated")
                    }
                    StickerType.LUCK -> {
                        luckStickersGenerated++
                        android.util.Log.d("Sticker", "🍀 LUCK стикер сгенерирован! Счетчик: $luckStickersGenerated")
                    }
                    else -> {}
                }
            }
        }
        
        /**
         * Сбросить счетчики редких стикеров (вызывается при начале нового уровня)
         */
        fun resetRareStickerCounters() {
            cashStickersGenerated = 0
            luckStickersGenerated = 0
            android.util.Log.d("Sticker", "🔄 Счетчики редких стикеров сброшены: CASH=$cashStickersGenerated, LUCK=$luckStickersGenerated")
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
            StickerType.CAT -> StickerEffect(scoreChange = type.scoreValue)
            StickerType.CASH -> StickerEffect(scoreChange = type.scoreValue)
            StickerType.LUCK -> StickerEffect(scoreChange = type.scoreValue, livesChange = 1)
            StickerType.PSILO -> StickerEffect(scoreChange = type.scoreValue, enablePsiloMode = true, duration = 10000L)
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
    val enableBombMode: Boolean = false,
    val enablePsiloMode: Boolean = false
) 