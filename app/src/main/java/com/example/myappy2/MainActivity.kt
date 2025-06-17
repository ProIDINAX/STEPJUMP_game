package com.example.myappy2

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.example.myappy2.databinding.ActivityMainBinding
import com.example.myappy2.GameView.Player

class MainActivity : AppCompatActivity() {
    private lateinit var binding: ActivityMainBinding
    private lateinit var gameView: GameView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        gameView = binding.gameView

        // Настройка кнопок меню
        binding.startButton.setOnClickListener {
            binding.root.findViewById<View>(R.id.menuLayout).visibility = View.GONE
            binding.root.findViewById<View>(R.id.gameControls).visibility = View.VISIBLE
            binding.root.findViewById<View>(R.id.gameView).visibility = View.VISIBLE
            gameView.startGame()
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
                        gameView.startGame()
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
}