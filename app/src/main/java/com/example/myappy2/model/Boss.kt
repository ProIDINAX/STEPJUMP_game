package com.example.myappy2.model

import android.graphics.RectF
import kotlin.math.sin
import kotlin.math.cos

data class Boss(
    val id: Int,
    var x: Float,
    var y: Float,
    var health: Int = 100,
    var maxHealth: Int = 100,
    var phase: BossPhase = BossPhase.INTRO,
    var phaseTimer: Long = 0L,
    var attackTimer: Long = 0L,
    var isActive: Boolean = true,
    var animationFrame: Int = 0,
    var lastAnimationTime: Long = 0L,
    var targetX: Float = 0f,
    var targetY: Float = 0f,
    var movementPattern: MovementPattern = MovementPattern.HOVER,
    var lastY: Float = 0f, // Предыдущая позиция Y для определения направления
    var isMovingDown: Boolean = false // Флаг движения вниз
) {
    
    enum class BossPhase {
        INTRO,      // Вступление - босс появляется
        PHASE_1,    // Фаза 1 - одиночные выстрелы
        PHASE_2,    // Фаза 2 - двойные выстрелы  
        PHASE_3,    // Фаза 3 - веерные выстрелы
        DEFEATED    // Побежден
    }
    
    enum class MovementPattern {
        HOVER,      // Парение на месте
        CIRCLE,     // Движение по кругу
        ZIGZAG,     // Зигзагообразное движение
        CHASE       // Преследование игрока
    }
    
    companion object {
        const val SIZE = 512f // Размер босса увеличен в 8 раз
        const val ANIMATION_SPEED = 100L // мс между кадрами анимации (быстрее для 9 кадров)
        const val ANIMATION_FRAMES = 9 // 9 кадров анимации
        const val PHASE_1_HEALTH = 100
        const val PHASE_2_HEALTH = 60
        const val PHASE_3_HEALTH = 20
        const val ATTACK_INTERVAL_PHASE_1 = 2000L // 2 секунды
        const val ATTACK_INTERVAL_PHASE_2 = 1500L // 1.5 секунды
        const val ATTACK_INTERVAL_PHASE_3 = 1000L // 1 секунда
        const val MOVEMENT_SPEED = 50f
    }
    
    fun update(deltaTime: Float, screenWidth: Float, screenHeight: Float, playerX: Float, playerY: Float, currentTime: Long) {
        if (!isActive || phase == BossPhase.DEFEATED) return
        
        // Не обновляем босса во время анимации появления
        if (phase == BossPhase.INTRO) return
        
        // Определяем направление движения
        isMovingDown = y > lastY
        lastY = y
        
        // Обновляем анимацию только если не движемся вниз
        if (currentTime - lastAnimationTime > ANIMATION_SPEED && !isMovingDown) {
            animationFrame = (animationFrame + 1) % ANIMATION_FRAMES
            lastAnimationTime = currentTime
        }
        
        // Обновляем фазу в зависимости от здоровья
        updatePhase()
        
        // Движение босса
        updateMovement(deltaTime, screenWidth, screenHeight, playerX, playerY)
        
        // Принудительно ограничиваем позицию босса в пределах экрана
        x = x.coerceIn(0f, screenWidth - SIZE)
        y = y.coerceIn(50f, screenHeight * 0.4f)
        
        // Обновляем таймеры
        phaseTimer += (deltaTime * 1000).toLong()
        attackTimer += (deltaTime * 1000).toLong()
    }
    
    private fun updatePhase() {
        when {
            health <= 0 -> phase = BossPhase.DEFEATED
            health <= PHASE_3_HEALTH && phase != BossPhase.PHASE_3 -> {
                phase = BossPhase.PHASE_3
                phaseTimer = 0L
                attackTimer = 0L
                // В последней фазе - агрессивное преследование
                movementPattern = MovementPattern.CHASE
            }
            health <= PHASE_2_HEALTH && phase != BossPhase.PHASE_2 -> {
                phase = BossPhase.PHASE_2
                phaseTimer = 0L
                attackTimer = 0L
                // Во второй фазе - зигзагообразное движение
                movementPattern = MovementPattern.ZIGZAG
            }
            health <= PHASE_1_HEALTH && phase == BossPhase.INTRO -> {
                phase = BossPhase.PHASE_1
                phaseTimer = 0L
                attackTimer = 0L
                // В первой фазе - круговое движение
                movementPattern = MovementPattern.CIRCLE
            }
        }
    }
    
    private fun updateMovement(deltaTime: Float, screenWidth: Float, screenHeight: Float, playerX: Float, playerY: Float) {
        when (movementPattern) {
            MovementPattern.HOVER -> {
                // Легкое покачивание на месте по всей ширине экрана
                val time = phaseTimer / 1000f
                val minX = 0f // Левый край экрана
                val maxX = screenWidth - SIZE // Правый край экрана (с учетом размера босса)
                val centerX = (minX + maxX) / 2f // Центр между границами
                val amplitudeX = (maxX - minX) / 2f // Амплитуда движения по X
                x = centerX + sin(time * 0.5f) * amplitudeX
                y = screenHeight * 0.2f + cos(time * 0.3f) * 30f
            }
            MovementPattern.CIRCLE -> {
                // Движение по кругу по всей ширине экрана
                val time = phaseTimer / 1000f
                val minX = 0f
                val maxX = screenWidth - SIZE
                val centerX = (minX + maxX) / 2f
                val radiusX = (maxX - minX) / 2f
                val radiusY = 100f
                x = centerX + cos(time * 0.8f) * radiusX
                y = screenHeight * 0.2f + sin(time * 0.8f) * radiusY
            }
            MovementPattern.ZIGZAG -> {
                // Зигзагообразное движение по всей ширине экрана
                val time = phaseTimer / 1000f
                val minX = 0f
                val maxX = screenWidth - SIZE
                val centerX = (minX + maxX) / 2f
                val amplitudeX = (maxX - minX) / 2f
                x = centerX + sin(time * 1.2f) * amplitudeX
                y = screenHeight * 0.2f + cos(time * 0.6f) * 50f
            }
            MovementPattern.CHASE -> {
                // Преследование игрока (но не слишком близко)
                val targetX = playerX.coerceIn(SIZE/2, screenWidth - SIZE/2)
                val targetY = (playerY - 200f).coerceIn(50f, screenHeight * 0.4f)
                
                val dx = targetX - x
                val dy = targetY - y
                val distance = kotlin.math.sqrt(dx * dx + dy * dy)
                
                if (distance > 10f) {
                    x += (dx / distance) * MOVEMENT_SPEED * deltaTime
                    y += (dy / distance) * MOVEMENT_SPEED * deltaTime
                }
            }
        }
    }
    
    fun canAttack(): Boolean {
        return when (phase) {
            BossPhase.PHASE_1 -> attackTimer >= ATTACK_INTERVAL_PHASE_1
            BossPhase.PHASE_2 -> attackTimer >= ATTACK_INTERVAL_PHASE_2
            BossPhase.PHASE_3 -> attackTimer >= ATTACK_INTERVAL_PHASE_3
            else -> false
        }
    }
    
    fun resetAttackTimer() {
        attackTimer = 0L
    }
    
    fun takeDamage(damage: Int) {
        health = (health - damage).coerceAtLeast(0)
    }
    
    fun getBounds(): RectF {
        return RectF(x, y, x + SIZE, y + SIZE)
    }
    
    fun getHealthPercentage(): Float {
        return health.toFloat() / maxHealth.toFloat()
    }
} 