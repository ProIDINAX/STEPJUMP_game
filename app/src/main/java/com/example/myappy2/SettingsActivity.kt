package com.example.myappy2

import android.content.Context
import android.os.Bundle
import android.widget.Button
import android.widget.Switch
import androidx.appcompat.app.AppCompatActivity

class SettingsActivity : AppCompatActivity() {

    companion object {
        const val PREFS_NAME = "GameSettings"
        const val KEY_JUMP_OVER_GAPS = "jump_over_gaps"
        const val KEY_SWIPE_CONTROLS = "swipe_controls"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_settings)

        val switchJumpOverGaps = findViewById<Switch>(R.id.switchJumpOverGaps)
        val switchSwipeControls = findViewById<Switch>(R.id.switchSwipeControls)
        val buttonBack = findViewById<Button>(R.id.buttonBack)

        // Загружаем сохраненные настройки
        val prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        switchJumpOverGaps.isChecked = prefs.getBoolean(KEY_JUMP_OVER_GAPS, false)
        switchSwipeControls.isChecked = prefs.getBoolean(KEY_SWIPE_CONTROLS, false)

        // Сохраняем настройки при изменении
        switchJumpOverGaps.setOnCheckedChangeListener { _, isChecked ->
            prefs.edit().putBoolean(KEY_JUMP_OVER_GAPS, isChecked).apply()
        }
        
        switchSwipeControls.setOnCheckedChangeListener { _, isChecked ->
            prefs.edit().putBoolean(KEY_SWIPE_CONTROLS, isChecked).apply()
        }

        // Кнопка "Назад"
        buttonBack.setOnClickListener {
            finish()
        }
    }
} 