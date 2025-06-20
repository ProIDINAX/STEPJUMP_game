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
import android.widget.GridLayout
import android.widget.FrameLayout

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
            // 🎮 НЕ показываем кнопки сразу! GameView сам их покажет через слушатель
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

        // 🎮 Создаем сетку 6x14 плиток с заголовком STEP&JUMP
        createTitleGrid()
        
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

        // 🎮 НОВАЯ ЛОГИКА: Обработчик состояния кнопок управления
        gameView.setControlsListener(object : GameView.ControlsListener {
            override fun onControlsEnableChanged(enabled: Boolean) {
                runOnUiThread {
                    if (enabled) {
                        showGameControls()
                    } else {
                        hideGameControls()
                    }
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

    // 🎮 НОВЫЕ МЕТОДЫ: Управление видимостью кнопок управления
    fun hideGameControls() {
        val controlsView = binding.gameControls.root
        if (controlsView.visibility == View.VISIBLE) {
            controlsView.animate()
                .alpha(0f)
                .setDuration(300)
                .withEndAction {
                    controlsView.visibility = View.INVISIBLE
                    controlsView.isEnabled = false
                }
                .start()
        }
    }

    fun showGameControls() {
        val controlsView = binding.gameControls.root
        if (controlsView.visibility != View.VISIBLE) {
            controlsView.visibility = View.VISIBLE
            controlsView.alpha = 0f
            controlsView.isEnabled = true
            controlsView.animate()
                .alpha(1f)
                .setDuration(300)
                .start()
        }
    }

    private fun createTitleGrid() {
        val gridLayout = findViewById<GridLayout>(R.id.titleGrid)
        val titleTypeface = ResourcesCompat.getFont(this, R.font.myfont_menu)
        
        // Размер одной плитки (~160x160 пикселей)
        val screenWidth = resources.displayMetrics.widthPixels
        val screenHeight = resources.displayMetrics.heightPixels
        val tileSizePx = minOf(screenWidth / 6, screenHeight / 13) // Подгоняем под экран
        
        // Определяем позиции букв в сетке 6x13 (по макету)
        // STEP в ряду 4 (индекс 3), начиная с колонки 1
        val stepRow = 3
        val stepCols = arrayOf(1, 2, 3, 4) // S T E P
        val stepLetters = arrayOf("S", "T", "E", "P")
        
        // & в ряду 6 (индекс 5), колонка 2 (по центру)  
        val ampRow = 5
        val ampCol = 2
        
        // JUMP в ряду 8 (индекс 7), начиная с колонки 1  
        val jumpRow = 7
        val jumpCols = arrayOf(1, 2, 3, 4) // J U M P
        val jumpLetters = arrayOf("J", "U", "M", "P")
        
        // Создаем все 78 плиток (6 колонок x 13 рядов)
        for (row in 0 until 13) {
            for (col in 0 until 6) {
                val frameLayout = FrameLayout(this)
                
                // Создаем плитку (фон)
                val imageView = android.widget.ImageView(this)
                imageView.setImageResource(R.drawable.platform)
                imageView.scaleType = android.widget.ImageView.ScaleType.FIT_XY
                imageView.layoutParams = FrameLayout.LayoutParams(tileSizePx, tileSizePx)
                
                frameLayout.addView(imageView)
                
                // Добавляем букву если нужно
                var letterText = ""
                
                // Проверяем STEP
                if (row == stepRow && col in stepCols) {
                    val index = stepCols.indexOf(col)
                    if (index >= 0) letterText = stepLetters[index]
                }
                
                // Проверяем &
                if (row == ampRow && col == ampCol) {
                    letterText = "&"
                }
                
                // Проверяем JUMP
                if (row == jumpRow && col in jumpCols) {
                    val index = jumpCols.indexOf(col)
                    if (index >= 0) letterText = jumpLetters[index]
                }
                
                // Если есть буква - добавляем TextView
                if (letterText.isNotEmpty()) {
                    val textView = android.widget.TextView(this)
                    textView.text = letterText
                    // Размер текста пропорционален размеру плитки
                    textView.textSize = (tileSizePx * 0.4f) / resources.displayMetrics.density // ~40% от размера плитки
                    textView.setTextColor(android.graphics.Color.WHITE)
                    textView.typeface = titleTypeface
                    textView.gravity = android.view.Gravity.CENTER
                    textView.layoutParams = FrameLayout.LayoutParams(
                        FrameLayout.LayoutParams.MATCH_PARENT,
                        FrameLayout.LayoutParams.MATCH_PARENT
                    )
                    
                    frameLayout.addView(textView)
                }
                
                // Настраиваем параметры GridLayout
                val params = GridLayout.LayoutParams()
                params.width = tileSizePx
                params.height = tileSizePx
                params.rowSpec = GridLayout.spec(row)
                params.columnSpec = GridLayout.spec(col)
                frameLayout.layoutParams = params
                
                gridLayout.addView(frameLayout)
            }
        }
    }
}