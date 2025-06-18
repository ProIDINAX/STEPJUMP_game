package com.example.myappy2

import com.example.myappy2.model.Enemy
import kotlin.random.Random

class EnemyManager {
    private val enemies = mutableListOf<Enemy>()
    private var nextEnemyId = 0
    private var lastSpawnTime = 0L
    private val spawnInterval = Random.nextLong(3000, 7000) // 3-7 секунд
    private var nextSpawnInterval = spawnInterval
    
    fun update(deltaTime: Float, screenWidth: Float, currentTime: Long, visibleAreaTop: Float, visibleAreaBottom: Float) {
        // Обновляем существующих врагов
        enemies.forEach { enemy ->
            enemy.update(deltaTime, screenWidth, currentTime)
        }
        
        // Удаляем неактивных врагов
        enemies.removeAll { !it.isActive }
        
        // Спавним новых врагов
        if (currentTime - lastSpawnTime > nextSpawnInterval) {
            spawnEnemy(screenWidth, visibleAreaTop, visibleAreaBottom)
            lastSpawnTime = currentTime
            nextSpawnInterval = Random.nextLong(3000, 7000) // Новый случайный интервал
        }
    }
    
    private fun spawnEnemy(screenWidth: Float, visibleAreaTop: Float, visibleAreaBottom: Float) {
        // Враги появляются преимущественно в верхней половине экрана
        val half = (visibleAreaTop + visibleAreaBottom) / 2f
        val enemyY = Random.nextFloat() * (half - visibleAreaTop) + visibleAreaTop
        val enemySpeed = (Random.nextFloat() * 3f + 1f) * 50f // Скорость от 50 до 200 (в 50 раз быстрее)
        
        val enemy = Enemy(
            id = nextEnemyId++,
            x = -Enemy.SIZE, // Начинаем за левым краем
            y = enemyY,
            speed = enemySpeed
        )
        
        enemies.add(enemy)
    }
    
    fun getActiveEnemies(): List<Enemy> = enemies.filter { it.isActive }
    
    fun checkCollisionWithPlayer(playerX: Float, playerY: Float, playerSize: Float, offsetY: Float): Boolean {
        val ENEMY_HITBOX_RATIO = 0.5f
        val PLAYER_HITBOX_RATIO = 0.5f
        val enemyHitboxSize = Enemy.SIZE * ENEMY_HITBOX_RATIO
        val enemyHitboxOffset = (Enemy.SIZE - enemyHitboxSize) / 2
        val playerHitboxSize = playerSize * PLAYER_HITBOX_RATIO
        val playerHitboxOffset = (playerSize - playerHitboxSize) / 2

        val playerBounds = android.graphics.RectF(
            playerX + playerHitboxOffset,
            playerY + playerHitboxOffset,
            playerX + playerSize - playerHitboxOffset,
            playerY + playerSize - playerHitboxOffset
        )
        return enemies.any { enemy ->
            enemy.isActive && android.graphics.RectF.intersects(
                playerBounds,
                android.graphics.RectF(
                    enemy.x + enemyHitboxOffset,
                    enemy.y + offsetY + enemyHitboxOffset,
                    enemy.x + Enemy.SIZE - enemyHitboxOffset,
                    enemy.y + offsetY + Enemy.SIZE - enemyHitboxOffset
                )
            )
        }
    }
    
    fun clear() {
        enemies.clear()
        lastSpawnTime = 0L
    }
} 