package com.example.myappy2

import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class HighScoreActivity : AppCompatActivity() {
    
    private lateinit var recyclerView: RecyclerView
    private lateinit var adapter: HighScoreAdapter
    private lateinit var titleText: TextView
    private lateinit var backButton: Button
    private lateinit var refreshButton: Button
    private lateinit var loadingIndicator: android.widget.ProgressBar
    private val firebaseManager = FirebaseManager()
    private lateinit var localizationManager: LocalizationManager
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_high_score)
        
        // Инициализируем локализацию
        localizationManager = LocalizationManager(this)
        
        // Находим views
        recyclerView = findViewById(R.id.recyclerView)
        titleText = findViewById(R.id.titleText)
        backButton = findViewById(R.id.backButton)
        refreshButton = findViewById(R.id.refreshButton)
        loadingIndicator = findViewById(R.id.loadingIndicator)
        
        // Настраиваем RecyclerView
        adapter = HighScoreAdapter()
        recyclerView.layoutManager = LinearLayoutManager(this)
        recyclerView.adapter = adapter
        
        // Обновляем тексты
        updateTexts()
        
        // Загружаем рекорды
        loadHighScores()
        
        // Настраиваем кнопки
        backButton.setOnClickListener {
            finish()
        }
        
        refreshButton.setOnClickListener {
            loadHighScores()
        }
    }
    
    private fun updateTexts() {
        titleText.text = localizationManager.getString("records")
        backButton.text = localizationManager.getString("back")
        refreshButton.text = localizationManager.getString("refresh")
    }
    
    private fun loadHighScores() {
        CoroutineScope(Dispatchers.Main).launch {
            try {
                // Показываем индикатор загрузки
                loadingIndicator.visibility = android.view.View.VISIBLE
                recyclerView.visibility = android.view.View.GONE
                
                val scores = withContext(Dispatchers.IO) {
                    firebaseManager.getTopScores(10)
                }
                
                // Скрываем индикатор и показываем список
                loadingIndicator.visibility = android.view.View.GONE
                recyclerView.visibility = android.view.View.VISIBLE
                
                if (scores.isEmpty()) {
                    Toast.makeText(this@HighScoreActivity, 
                        "Пока нет рекордов", Toast.LENGTH_SHORT).show()
                }
                
                adapter.updateScores(scores)
            } catch (e: Exception) {
                // Скрываем индикатор при ошибке
                loadingIndicator.visibility = android.view.View.GONE
                recyclerView.visibility = android.view.View.VISIBLE
                
                Toast.makeText(this@HighScoreActivity, 
                    "Ошибка загрузки рекордов: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }
} 