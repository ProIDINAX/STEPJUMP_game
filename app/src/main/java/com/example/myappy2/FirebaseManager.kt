package com.example.myappy2

import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.tasks.await

data class HighScore(
    val playerName: String = "",
    val score: Int = 0,
    val timestamp: Long = System.currentTimeMillis(),
    val id: String = ""
)

class FirebaseManager {
    private val db = FirebaseFirestore.getInstance()
    private val collectionName = "high_scores"
    private val PREFS_NAME = "PlayerPrefs"
    private val KEY_LAST_PLAYER_NAME = "last_player_name"
    
    /**
     * Сохраняет новый рекорд
     */
    suspend fun saveHighScore(score: Int, playerName: String = "Player"): Boolean {
        return try {
            val highScore = HighScore(
                playerName = playerName,
                score = score,
                timestamp = System.currentTimeMillis()
            )
            
            db.collection(collectionName)
                .add(highScore)
                .await()
            
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }
    
    /**
     * Получает топ рекордов
     */
    suspend fun getTopScores(limit: Int = 10): List<HighScore> {
        return try {
            val snapshot = db.collection(collectionName)
                .orderBy("score", Query.Direction.DESCENDING)
                .limit(limit.toLong())
                .get()
                .await()
            
            snapshot.documents.mapNotNull { doc ->
                doc.toObject(HighScore::class.java)?.copy(id = doc.id)
            }
        } catch (e: Exception) {
            e.printStackTrace()
            emptyList()
        }
    }
    
    /**
     * Проверяет, является ли счет рекордом
     */
    suspend fun isHighScore(score: Int): Boolean {
        return try {
            val topScore = db.collection(collectionName)
                .orderBy("score", Query.Direction.DESCENDING)
                .limit(1)
                .get()
                .await()
            
            if (topScore.isEmpty) {
                true // Если нет рекордов, то любой счет - рекорд
            } else {
                val currentTopScore = topScore.documents.first().toObject(HighScore::class.java)?.score ?: 0
                score > currentTopScore
            }
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }
    
    /**
     * Проверяет, попадает ли счет в топ-10
     */
    suspend fun isTop10Score(score: Int): Boolean {
        return try {
            val top10Scores = db.collection(collectionName)
                .orderBy("score", Query.Direction.DESCENDING)
                .limit(10)
                .get()
                .await()
            
            if (top10Scores.isEmpty) {
                true // Если нет рекордов, то любой счет попадает в топ-10
            } else {
                // Если в топ-10 меньше 10 записей, то любой счет попадает
                if (top10Scores.size() < 10) {
                    true
                } else {
                    // Проверяем, больше ли счет чем 10-й результат
                    val tenthScore = top10Scores.documents.last().toObject(HighScore::class.java)?.score ?: 0
                    score >= tenthScore
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }
    
    /**
     * Сохраняет последнее имя игрока в SharedPreferences
     */
    fun saveLastPlayerName(context: android.content.Context, playerName: String) {
        val prefs = context.getSharedPreferences(PREFS_NAME, android.content.Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_LAST_PLAYER_NAME, playerName).apply()
    }
    
    /**
     * Получает последнее имя игрока из SharedPreferences
     */
    fun getLastPlayerName(context: android.content.Context): String {
        val prefs = context.getSharedPreferences(PREFS_NAME, android.content.Context.MODE_PRIVATE)
        return prefs.getString(KEY_LAST_PLAYER_NAME, "Player") ?: "Player"
    }

    /**
     * Удаляет все рекорды из коллекции high_scores
     */
    suspend fun deleteAllHighScores(): Boolean {
        return try {
            val snapshot = db.collection(collectionName).get().await()
            for (doc in snapshot.documents) {
                doc.reference.delete().await()
            }
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }
} 