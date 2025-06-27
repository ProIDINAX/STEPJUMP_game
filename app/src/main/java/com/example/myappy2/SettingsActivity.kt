package com.example.myappy2

import android.content.Context
import android.os.Bundle
import android.widget.Button
import android.widget.Switch
import android.widget.SeekBar
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class SettingsActivity : AppCompatActivity() {

    companion object {
        const val PREFS_NAME = "GameSettings"
        const val KEY_JUMP_OVER_GAPS = "jump_over_gaps"
        const val KEY_SWIPE_CONTROLS = "swipe_controls"
        const val KEY_BACKGROUND_TYPE = "background_type"
        const val KEY_PARALLAX_SPEED = "parallax_speed"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_settings)

        val switchJumpOverGaps = findViewById<Switch>(R.id.switchJumpOverGaps)
        val switchSwipeControls = findViewById<Switch>(R.id.switchSwipeControls)
        val switchBackgroundType = findViewById<Switch>(R.id.switchBackgroundType)
        val seekBarParallaxSpeed = findViewById<SeekBar>(R.id.seekBarParallaxSpeed)
        val textParallaxValue = findViewById<TextView>(R.id.textParallaxValue)
        val buttonBack = findViewById<Button>(R.id.buttonBack)

        // Загружаем сохраненные настройки
        val prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        switchJumpOverGaps.isChecked = prefs.getBoolean(KEY_JUMP_OVER_GAPS, false)
        switchSwipeControls.isChecked = prefs.getBoolean(KEY_SWIPE_CONTROLS, false)
        switchBackgroundType.isChecked = prefs.getBoolean(KEY_BACKGROUND_TYPE, true) // По умолчанию используем PNG фоны
        
        val parallaxSpeed = prefs.getInt(KEY_PARALLAX_SPEED, 30)
        seekBarParallaxSpeed.progress = parallaxSpeed
        textParallaxValue.text = "${parallaxSpeed}%"

        // Сохраняем настройки при изменении
        switchJumpOverGaps.setOnCheckedChangeListener { _, isChecked ->
            prefs.edit().putBoolean(KEY_JUMP_OVER_GAPS, isChecked).apply()
        }
        
        switchSwipeControls.setOnCheckedChangeListener { _, isChecked ->
            prefs.edit().putBoolean(KEY_SWIPE_CONTROLS, isChecked).apply()
        }
        
        switchBackgroundType.setOnCheckedChangeListener { _, isChecked ->
            prefs.edit().putBoolean(KEY_BACKGROUND_TYPE, isChecked).apply()
        }
        
        seekBarParallaxSpeed.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                textParallaxValue.text = "${progress}%"
            }
            
            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            
            override fun onStopTrackingTouch(seekBar: SeekBar?) {
                prefs.edit().putInt(KEY_PARALLAX_SPEED, seekBar?.progress ?: 30).apply()
            }
        })

        // Кнопка "Назад"
        buttonBack.setOnClickListener {
            finish()
        }
    }
} 