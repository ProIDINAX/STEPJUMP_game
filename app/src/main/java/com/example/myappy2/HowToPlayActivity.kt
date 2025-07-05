package com.example.myappy2

import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.res.ResourcesCompat
import com.example.myappy2.databinding.ActivityHowToPlayBinding

class HowToPlayActivity : AppCompatActivity() {
    
    private lateinit var binding: ActivityHowToPlayBinding
    private lateinit var localizationManager: LocalizationManager
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // Инициализируем менеджер локализации
        localizationManager = LocalizationManager(this)
        
        binding = ActivityHowToPlayBinding.inflate(layoutInflater)
        setContentView(binding.root)
        
        // Включаем immersive fullscreen режим
        window.decorView.systemUiVisibility = (
            View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
            or View.SYSTEM_UI_FLAG_FULLSCREEN
            or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
            or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
            or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
            or View.SYSTEM_UI_FLAG_LAYOUT_STABLE
        )
        
        // Устанавливаем кастомный шрифт
        val typeface = ResourcesCompat.getFont(this, R.font.myfont)
        binding.titleText.typeface = typeface
        binding.backButton.typeface = typeface
        
        // Обновляем тексты
        updateTexts()
        
        // Обработчик кнопки "Назад"
        binding.backButton.setOnClickListener {
            finish()
        }
    }
    
    private fun updateTexts() {
        binding.titleText.text = localizationManager.getString("how_to_play_title")
        binding.backButton.text = localizationManager.getString("back")
        
        // Формируем текст с правилами игры
        val rulesText = buildString {
            appendLine(localizationManager.getString("rules_intro"))
            appendLine()
            appendLine(localizationManager.getString("rules_goal"))
            appendLine()
            appendLine(localizationManager.getString("rules_controls"))
            appendLine()
            appendLine(localizationManager.getString("rules_platforms"))
            appendLine()
            appendLine(localizationManager.getString("rules_stickers"))
            appendLine()
            appendLine(localizationManager.getString("rules_boss"))
            appendLine()
            appendLine(localizationManager.getString("rules_tips"))
        }
        
        binding.rulesText.text = rulesText
    }
    
    override fun onBackPressed() {
        finish()
    }
} 