package com.example.myappy2

import com.example.myappy2.model.Enemy
import kotlin.random.Random

class EnemyManager {
    private val enemies = mutableListOf<Enemy>()
    private var nextEnemyId = 0
    private var lastSpawnTime = 0L
    private val spawnInterval = Random.nextLong(6000, 14000) // 6-14 секунд
    private var nextSpawnInterval = spawnInterval
    private var spawnDisabledUntil: Long = 0L // Время до которого спавн выключен
    var onEnemySpawn: (() -> Unit)? = null
    
    fun update(deltaTime: Float, screenWidth: Float, currentTime: Long, visibleAreaTop: Float, visibleAreaBottom: Float) {
        // Обновляем существующих врагов
        enemies.forEach { enemy ->
            enemy.update(deltaTime, screenWidth, currentTime)
        }
        
        // Удаляем неактивных врагов
        enemies.removeAll { !it.isActive }
        
        // Спавним новых врагов (если не отключено BIO стикером)
        if (currentTime >= spawnDisabledUntil && currentTime - lastSpawnTime > nextSpawnInterval) {
            spawnEnemy(screenWidth, visibleAreaTop, visibleAreaBottom)
            lastSpawnTime = currentTime
            nextSpawnInterval = Random.nextLong(6000, 14000) // Новый случайный интервал
        }
    }
    
    private fun spawnEnemy(screenWidth: Float, visibleAreaTop: Float, visibleAreaBottom: Float) {
        // Враги появляются преимущественно в верхней половине экрана
        val half = (visibleAreaTop + visibleAreaBottom) / 2f
        val enemyY = Random.nextFloat() * (half - visibleAreaTop) + visibleAreaTop
        val enemySpeed = (Random.nextFloat() * 3f + 1f) * 50f // Скорость от 50 до 200 (в 50 раз быстрее)
        
        // Случайно выбираем направление движения
        val direction = if (Random.nextBoolean()) Enemy.Direction.RIGHT else Enemy.Direction.LEFT
        
        // Позиция зависит от направления
        val enemyX = when (direction) {
            Enemy.Direction.RIGHT -> -Enemy.SIZE // Появляемся слева, движемся направо
            Enemy.Direction.LEFT -> screenWidth   // Появляемся справа, движемся налево
        }
        
        val enemy = Enemy(
            id = nextEnemyId++,
            x = enemyX,
            y = enemyY,
            speed = enemySpeed,
            direction = direction
        )
        
        enemies.add(enemy)
        onEnemySpawn?.invoke()
    }
    
    fun getActiveEnemies(): List<Enemy> = enemies.filter { it.isActive }
    
    fun checkCollisionWithPlayer(playerX: Float, playerY: Float, playerSize: Float, offsetY: Float): Boolean {
        val ENEMY_HITBOX_WIDTH = 125f
        val ENEMY_HITBOX_HEIGHT = 112f
        val ENEMY_HITBOX_OFFSET_UP = 63f // Поднимаем хитбокс на 63 пикселя вверх
        val PLAYER_HITBOX_WIDTH = 90f
        val PLAYER_HITBOX_HEIGHT = 90f
        val enemyHitboxOffsetX = (Enemy.SIZE - ENEMY_HITBOX_WIDTH) / 2
        val enemyHitboxOffsetY = (Enemy.SIZE - ENEMY_HITBOX_HEIGHT) / 2
        val playerHitboxOffsetX = (playerSize - PLAYER_HITBOX_WIDTH) / 2
        val playerHitboxOffsetY = (playerSize - PLAYER_HITBOX_HEIGHT) / 2

        val playerBounds = android.graphics.RectF(
            playerX + playerHitboxOffsetX,
            playerY + playerHitboxOffsetY,
            playerX + playerHitboxOffsetX + PLAYER_HITBOX_WIDTH,
            playerY + playerHitboxOffsetY + PLAYER_HITBOX_HEIGHT
        )
        
        for (enemy in enemies) {
            if (enemy.isActive) {
                val enemyBounds = android.graphics.RectF(
                    enemy.x + enemyHitboxOffsetX,
                    enemy.y + offsetY + enemyHitboxOffsetY - ENEMY_HITBOX_OFFSET_UP,
                    enemy.x + enemyHitboxOffsetX + ENEMY_HITBOX_WIDTH,
                    enemy.y + offsetY + enemyHitboxOffsetY + ENEMY_HITBOX_HEIGHT - ENEMY_HITBOX_OFFSET_UP
                )
                
                if (android.graphics.RectF.intersects(playerBounds, enemyBounds)) {
                    android.util.Log.d("EnemyManager", "💥 СТОЛКНОВЕНИЕ! Игрок: (${playerBounds.left}, ${playerBounds.top}, ${playerBounds.right}, ${playerBounds.bottom}) Враг: (${enemyBounds.left}, ${enemyBounds.top}, ${enemyBounds.right}, ${enemyBounds.bottom})")
                    return true
                }
            }
        }
        return false
    }
    
    fun clear() {
        enemies.clear()
        lastSpawnTime = 0L
    }
    
    fun removeEnemiesAt(col: Int, row: Int, offsetY: Float) {
        val cellSize = Enemy.SIZE // предполагаем, что размер клетки равен размеру врага
        val xMin = col * cellSize
        val xMax = xMin + cellSize
        val yMin = row * cellSize + offsetY
        val yMax = yMin + cellSize
        enemies.removeAll { enemy ->
            enemy.x + Enemy.SIZE > xMin && enemy.x < xMax &&
            enemy.y + offsetY + Enemy.SIZE > yMin && enemy.y + offsetY < yMax
        }
    }
    
    fun disableSpawning(durationMs: Long) {
        spawnDisabledUntil = System.currentTimeMillis() + durationMs
    }
} 