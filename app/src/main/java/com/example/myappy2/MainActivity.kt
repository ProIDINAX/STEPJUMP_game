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
    // 🎮 Убрали gameOverPlayer - теперь звук проигрывается в GameView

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

        // 🎮 ИСПРАВЛЕНО: Устанавливаем шрифт myfont_menu для заголовка из плиток
        val titleTypeface = ResourcesCompat.getFont(this, R.font.myfont_menu)
        // Буквы заголовка STEP&JUMP
        findViewById<android.widget.TextView>(R.id.letter_S)?.typeface = titleTypeface
        findViewById<android.widget.TextView>(R.id.letter_T)?.typeface = titleTypeface
        findViewById<android.widget.TextView>(R.id.letter_E)?.typeface = titleTypeface
        findViewById<android.widget.TextView>(R.id.letter_P)?.typeface = titleTypeface
        findViewById<android.widget.TextView>(R.id.letter_ampersand)?.typeface = titleTypeface
        findViewById<android.widget.TextView>(R.id.letter_J)?.typeface = titleTypeface
        findViewById<android.widget.TextView>(R.id.letter_U)?.typeface = titleTypeface
        findViewById<android.widget.TextView>(R.id.letter_M)?.typeface = titleTypeface
        findViewById<android.widget.TextView>(R.id.letter_P2)?.typeface = titleTypeface
        
        // Кнопки меню остаются с шрифтом myfont
        val menuTypeface = ResourcesCompat.getFont(this, R.font.myfont)
        binding.startButton.typeface = menuTypeface
        binding.recordsButton.typeface = menuTypeface
        binding.buttonSettings.typeface = menuTypeface
        binding.exitButton.typeface = menuTypeface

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

        // 🎮 НОВАЯ ЛОГИКА: Простой обработчик окончания игры без диалогов
        gameView.setGameOverListener(object : GameView.GameOverListener {
            override fun onGameOver(score: Int, isVictory: Boolean) {
                // Автоматически возвращаемся в главное меню
                binding.root.findViewById<View>(R.id.gameControls).visibility = View.GONE
                binding.root.findViewById<View>(R.id.menuLayout).visibility = View.VISIBLE
                binding.root.findViewById<View>(R.id.gameView).visibility = View.GONE
                
                // Сбрасываем игру для следующего запуска
                gameView.resetGame()
                
                // Показываем Toast с результатом (опционально)
                if (isVictory) {
                    Toast.makeText(this@MainActivity, "Победа! Счет: $score", Toast.LENGTH_LONG).show()
                } else {
                    Toast.makeText(this@MainActivity, "Игра окончена. Счет: $score", Toast.LENGTH_LONG).show()
                }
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
                    // После закрытия шторок показываем черный экран на 500мс
                    val blackScreenView = object : View(this@MainActivity) {
                        val paint = Paint().apply { color = 0xFF000000.toInt() }
                        override fun onDraw(canvas: android.graphics.Canvas) {
                            canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint)
                        }
                    }
                    blackScreenView.layoutParams = android.widget.FrameLayout.LayoutParams(
                        android.widget.FrameLayout.LayoutParams.MATCH_PARENT,
                        android.widget.FrameLayout.LayoutParams.MATCH_PARENT
                    )
                    (findViewById<android.widget.FrameLayout>(android.R.id.content)).addView(blackScreenView)
                    
                    // Удаляем шторку
                    (findViewById<android.widget.FrameLayout>(android.R.id.content)).removeView(curtainView)
                    
                    // Через 500мс удаляем черный экран и запускаем игру
                    handler.postDelayed({
                        (findViewById<android.widget.FrameLayout>(android.R.id.content)).removeView(blackScreenView)
                        onEnd()
                    }, 500L)
                }
            }
        }
        handler.post(runnable)
    }
}