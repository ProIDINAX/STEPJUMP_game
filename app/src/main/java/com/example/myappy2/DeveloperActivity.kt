package com.example.myappy2

import android.content.Context
import android.os.Bundle
import android.widget.Button
import android.widget.SeekBar
import android.widget.Switch
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import android.widget.Toast
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class DeveloperActivity : AppCompatActivity() {
    companion object {
        const val PREFS_NAME = "GameSettings"
        const val KEY_JUMP_OVER_GAPS = "jump_over_gaps"
        const val KEY_DEBUG_START_LEVEL = "debug_start_level"
        const val KEY_INVULNERABILITY = "invulnerability"
    }

    private val firebaseManager = FirebaseManager()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_developer)

        val switchJumpOverGaps = findViewById<Switch>(R.id.switchJumpOverGaps)
        val seekBarStartLevel = findViewById<SeekBar>(R.id.seekBarStartLevel)
        val textStartLevelValue = findViewById<TextView>(R.id.textStartLevelValue)
        val buttonBack = findViewById<Button>(R.id.buttonBack)
        val buttonDeleteAllScores = findViewById<Button>(R.id.buttonDeleteAllScores)
        val seekBarScrollSpeed = findViewById<SeekBar>(R.id.seekBarScrollSpeed)
        val textScrollValue = findViewById<TextView>(R.id.textScrollValue)
        val switchInvulnerability = findViewById<Switch>(R.id.switchInvulnerability)

        val prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        switchJumpOverGaps.isChecked = prefs.getBoolean(KEY_JUMP_OVER_GAPS, false)
        val startLevel = prefs.getInt(KEY_DEBUG_START_LEVEL, 1)
        seekBarStartLevel.progress = startLevel - 1
        textStartLevelValue.text = "$startLevel"

        // Скорость скролла (0-200%)
        val scrollSpeed = prefs.getInt(SettingsActivity.KEY_SCROLL_SPEED, 100)
        seekBarScrollSpeed.progress = scrollSpeed
        textScrollValue.text = "${scrollSpeed}%"

        // Неуязвимость (враги и instant death)
        switchInvulnerability.isChecked = prefs.getBoolean(KEY_INVULNERABILITY, false)

        switchJumpOverGaps.setOnCheckedChangeListener { _, isChecked ->
            prefs.edit().putBoolean(KEY_JUMP_OVER_GAPS, isChecked).apply()
        }
        switchInvulnerability.setOnCheckedChangeListener { _, isChecked ->
            prefs.edit().putBoolean(KEY_INVULNERABILITY, isChecked).apply()
        }
        seekBarStartLevel.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                val level = progress + 1
                textStartLevelValue.text = "$level"
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {
                val level = (seekBar?.progress ?: 0) + 1
                prefs.edit().putInt(KEY_DEBUG_START_LEVEL, level).apply()
            }
        })

        seekBarScrollSpeed.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                textScrollValue.text = "${progress}%"
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {
                prefs.edit().putInt(SettingsActivity.KEY_SCROLL_SPEED, seekBar?.progress ?: 100).apply()
            }
        })
        buttonBack.setOnClickListener { finish() }

        buttonDeleteAllScores.setOnClickListener {
            CoroutineScope(Dispatchers.Main).launch {
                val result = firebaseManager.deleteAllHighScores()
                if (result) {
                    Toast.makeText(this@DeveloperActivity, "Все рекорды удалены!", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(this@DeveloperActivity, "Ошибка при удалении!", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }
} 