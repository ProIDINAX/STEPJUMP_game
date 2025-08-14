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
        ALCO("Алко", 5, "Неуязвимость на 15 секунд"),
        DICE("Кубик", 5, "Случайный эффект"),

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
                in 0..10 -> StickerType.BONUS            // 11% шанс
                in 11..21 -> StickerType.FRUIT           // 11% шанс
                in 22..37 -> StickerType.SPEED_UP        // 16% шанс
                in 38..47 -> StickerType.INSTANT_DEATH   // 10% шанс
                in 48..55 -> StickerType.BIO            // 8% шанс
                in 56..61 -> StickerType.EXTRA_LIFE      // 6% шанс
                in 62..65 -> StickerType.FLY             // 4% шанс
                in 66..69 -> StickerType.WEED            // 4% шанс
                in 70..71 -> StickerType.ZOOM            // 2% шанс
                in 72..75 -> StickerType.PSILO           // 4% шанс
                in 76..78 -> StickerType.ALCO            // 3% шанс
                in 79..81 -> StickerType.DICE            // 3% шанс
                in 82..92 -> StickerType.BOMB            // 11% шанс
                in 93..93 -> StickerType.CAT             // 1% шанс
                in 94..95 -> if (canGenerateCash) StickerType.CASH else StickerType.JUMP  // 2% шанс CASH (с ограничениями)
                in 96..99 -> if (canGenerateLuck) StickerType.LUCK else StickerType.JUMP  // 4% шанс LUCK (с ограничениями)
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
                in 0..12 -> StickerType.BONUS            // 13% шанс
                in 13..25 -> StickerType.FRUIT           // 13% шанс
                in 26..42 -> StickerType.SPEED_UP        // 17% шанс
                in 43..53 -> StickerType.INSTANT_DEATH   // 11% шанс
                in 54..61 -> StickerType.JUMP            // 8% шанс
                in 62..69 -> StickerType.BIO            // 8% шанс
                in 70..71 -> StickerType.ZOOM            // 2% шанс
                in 72..75 -> StickerType.PSILO           // 4% шанс
                in 76..78 -> StickerType.ALCO            // 3% шанс
                in 79..81 -> StickerType.DICE            // 3% шанс
                in 82..83 -> StickerType.EXTRA_LIFE      // 2% шанс
                in 84..94 -> StickerType.BOMB            // 11% шанс
                in 95..95 -> StickerType.CAT             // 1% шанс
                in 96..97 -> if (canGenerateCash) StickerType.CASH else StickerType.WEED  // 2% шанс CASH (с ограничениями)
                in 98..99 -> if (canGenerateLuck) StickerType.LUCK else StickerType.WEED  // 2% шанс LUCK (с ограничениями)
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
        
        /**
         * Получить случайный тип стикера для DICE (исключая смерть)
         */
        fun getRandomTypeForDice(): StickerType {
            val availableTypes = listOf(
                StickerType.BONUS,
                StickerType.FRUIT,
                StickerType.EXTRA_LIFE,
                StickerType.SPEED_UP,
                StickerType.WEED,
                StickerType.JUMP,
                StickerType.FLY,
                StickerType.ZOOM,
                StickerType.PSILO,
                StickerType.ALCO,
                StickerType.BIO,
                StickerType.BOMB,
                StickerType.CAT,
                StickerType.CASH,
                StickerType.LUCK
            )
            return availableTypes.random()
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
            StickerType.ALCO -> StickerEffect(scoreChange = type.scoreValue, enableAlcoMode = true, duration = 15000L)
            StickerType.DICE -> StickerEffect(scoreChange = type.scoreValue, enableDiceMode = true)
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
    val enablePsiloMode: Boolean = false,
    val enableAlcoMode: Boolean = false,
    val enableDiceMode: Boolean = false
) 