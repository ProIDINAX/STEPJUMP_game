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
} 