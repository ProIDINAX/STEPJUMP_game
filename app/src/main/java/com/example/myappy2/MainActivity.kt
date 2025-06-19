package com.example.myappy2

import android.content.Intent
import android.graphics.Paint
import android.media.MediaPlayer
import android.os.Bundle
import android.os.Handler
import android.view.View
import android.widget.Button
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.example.myappy2.databinding.ActivityMainBinding
import com.example.myappy2.GameView.Player
import android.graphics.Typeface
import androidx.core.content.res.ResourcesCompat
import com.example.myappy2.R

class MainActivity : AppCompatActivity() {
    private lateinit var binding: ActivityMainBinding
    private lateinit var gameView: GameView
    private var gameOverPlayer: MediaPlayer? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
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

        gameView = binding.gameView

        // Настройка кнопок меню
        binding.startButton.setOnClickListener {
            // Сначала запускаем анимацию шторок поверх меню
            animateStartCurtain {
                // После шторок скрываем меню, показываем GameView и запускаем интро
                binding.root.findViewById<View>(R.id.menuLayout).visibility = View.GONE
                binding.root.findViewById<View>(R.id.gameControls).visibility = View.VISIBLE
                binding.root.findViewById<View>(R.id.gameView).visibility = View.VISIBLE
                gameView.startGameIntro()
            }
        }

        binding.recordsButton.setOnClickListener {
            Toast.makeText(this, "Рекорды пока недоступны", Toast.LENGTH_SHORT).show()
        }

        binding.exitButton.setOnClickListener {
            finish()
        }

        // Настройка кнопок управления
        binding.gameControls.btnUp.setOnClickListener {
            gameView.handleDirectionButton(Player.Direction.UP)
        }

        binding.gameControls.btnDown.setOnClickListener {
            gameView.handleDirectionButton(Player.Direction.DOWN)
        }

        binding.gameControls.btnLeft.setOnClickListener {
            gameView.handleDirectionButton(Player.Direction.LEFT)
        }

        binding.gameControls.btnRight.setOnClickListener {
            gameView.handleDirectionButton(Player.Direction.RIGHT)
        }

        binding.gameControls.btnJump.setOnClickListener {
            gameView.handleJumpButton()
        }

        // Устанавливаем кастомный шрифт для кнопки прыжка
        val jumpTypeface = ResourcesCompat.getFont(this, R.font.myfont)
        binding.gameControls.btnJump.typeface = jumpTypeface

        // Обработка кнопки "Назад"
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (gameView.visibility == View.VISIBLE) {
                    // Показываем диалог паузы
                    AlertDialog.Builder(this@MainActivity)
                        .setTitle("Пауза")
                        .setMessage("Выберите действие")
                        .setPositiveButton("Продолжить") { _, _ ->
                            gameView.resumeGame()
                        }
                        .setNegativeButton("В меню") { _, _ ->
                            gameView.exitToMenu()
                            gameView.visibility = View.GONE
                            binding.root.findViewById<View>(R.id.menuLayout).visibility = View.VISIBLE
                            binding.root.findViewById<View>(R.id.gameControls).visibility = View.GONE
                        }
                        .setCancelable(false)
                        .show()
                    
                    // Ставим игру на паузу
                    gameView.pauseGame()
                } else {
                    finish()
                }
            }
        })

        // Настройка обработчика окончания игры
        gameView.setGameOverListener(object : GameView.GameOverListener {
            override fun onGameOver(score: Int, isVictory: Boolean) {
                // --- Звук game_over ---
                try {
                    gameOverPlayer?.release()
                    gameOverPlayer = MediaPlayer.create(this@MainActivity, R.raw.game_over)
                    gameOverPlayer?.start()
                } catch (e: Exception) {}
                binding.root.findViewById<View>(R.id.gameControls).visibility = View.GONE
                binding.root.findViewById<View>(R.id.menuLayout).visibility = View.VISIBLE
                binding.root.findViewById<View>(R.id.gameView).visibility = View.GONE
                
                AlertDialog.Builder(this@MainActivity)
                    .setTitle(if (isVictory) "Победа!" else "Игра окончена")
                    .setMessage(if (isVictory) 
                        "Поздравляем! Вы прошли уровень!\nВаш счет: $score" 
                    else 
                        "Ваш счет: $score")
                    .setPositiveButton("Играть снова") { _, _ ->
                        binding.root.findViewById<View>(R.id.menuLayout).visibility = View.GONE
                        binding.root.findViewById<View>(R.id.gameControls).visibility = View.VISIBLE
                        binding.root.findViewById<View>(R.id.gameView).visibility = View.VISIBLE
                        gameView.startGameIntro()
                    }
                    .setNegativeButton("Выход") { _, _ ->
                        finish()
                    }
                    .setCancelable(false)
                    .show()
            }
        })

        val buttonSettings = findViewById<Button>(R.id.buttonSettings)
        buttonSettings.setOnClickListener {
            startActivity(Intent(this, SettingsActivity::class.java))
        }
    }

    private fun animateStartCurtain(onEnd: () -> Unit) {
        val curtainView = object : View(this) {
            var progress = 0f
            val duration = 1000L
            val paint = Paint().apply { color = 0xFF000000.toInt() }
            var startTime = 0L
            override fun onDraw(canvas: android.graphics.Canvas) {
                val w = width.toFloat()
                val h = height.toFloat()
                val curtainWidth = (w / 2f) * progress
                canvas.drawRect(0f, 0f, curtainWidth, h, paint)
                canvas.drawRect(w - curtainWidth, 0f, w, h, paint)
            }
        }
        curtainView.layoutParams = android.widget.FrameLayout.LayoutParams(
            android.widget.FrameLayout.LayoutParams.MATCH_PARENT,
            android.widget.FrameLayout.LayoutParams.MATCH_PARENT
        )
        (findViewById<android.widget.FrameLayout>(android.R.id.content)).addView(curtainView)
        curtainView.startTime = System.currentTimeMillis()
        val handler = android.os.Handler()
        val runnable = object : Runnable {
            override fun run() {
                val elapsed = System.currentTimeMillis() - curtainView.startTime
                curtainView.progress = minOf(1f, elapsed / 1000f)
                curtainView.invalidate()
                if (curtainView.progress < 1f) {
                    handler.postDelayed(this, 16)
                } else {
                    (findViewById<android.widget.FrameLayout>(android.R.id.content)).removeView(curtainView)
                    onEnd()
                }
            }
        }
        handler.post(runnable)
    }
}