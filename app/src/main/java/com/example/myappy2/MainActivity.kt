package com.example.myappy2

import android.content.Context
import android.content.Intent
import android.graphics.Paint
import android.media.MediaPlayer
import android.os.Bundle
import android.os.Handler
import android.view.View
import android.widget.Button
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import android.app.AlertDialog
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView

import androidx.appcompat.app.AppCompatActivity
import com.example.myappy2.databinding.ActivityMainBinding
import com.example.myappy2.GameView.Player
import android.graphics.Typeface
import androidx.core.content.res.ResourcesCompat
import com.example.myappy2.R
import android.widget.GridLayout
import android.widget.FrameLayout
import com.google.firebase.FirebaseApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {
    
    private lateinit var localizationManager: LocalizationManager
    private lateinit var binding: ActivityMainBinding
    private lateinit var gameView: GameView
    // 🎮 Убрали gameOverPlayer - теперь звук проигрывается в GameView
    private var menuMusicPlayer: MediaPlayer? = null
    private var buttonSoundPlayer: MediaPlayer? = null
    private val firebaseManager = FirebaseManager()
    
    // Переменные для сохранения состояния игры
    private var wasGameActive = false
    private var wasGamePaused = false
    
    companion object {
        private const val SETTINGS_REQUEST_CODE = 1001
        private const val PREFS_NAME = "game_state"
        private const val KEY_WAS_GAME_ACTIVE = "was_game_active"
        private const val KEY_WAS_GAME_PAUSED = "was_game_paused"
    }
    
    // 🔊 Функция для воспроизведения звука нажатия кнопки меню
    private fun playButtonSound() {
        try {
            buttonSoundPlayer?.release()
            buttonSoundPlayer = MediaPlayer.create(this, R.raw.button)
            buttonSoundPlayer?.start()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    // 🎯 Функция для создания эффекта "опускания" кнопки
    private fun addButtonPressEffect(button: Button, onClickAction: () -> Unit) {
        button.setOnTouchListener { view, event ->
            when (event.action) {
                android.view.MotionEvent.ACTION_DOWN -> {
                    // Эффект "опускания" - уменьшаем и сдвигаем вниз
                    view.animate()
                        .scaleX(0.95f)
                        .scaleY(0.95f)
                        .translationY(8f)
                        .setDuration(100)
                        .start()
                    playButtonSound()
                    true
                }
                android.view.MotionEvent.ACTION_UP, android.view.MotionEvent.ACTION_CANCEL -> {
                    // Возвращаем в исходное состояние
                    view.animate()
                        .scaleX(1f)
                        .scaleY(1f)
                        .translationY(0f)
                        .setDuration(100)
                        .withEndAction {
                            // Вызываем действие кнопки после анимации
                            if (event.action == android.view.MotionEvent.ACTION_UP) {
                                onClickAction()
                            }
                        }
                        .start()
                    true
                }
                else -> false
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        // Применяем основную тему после лаунчер-темы с чёрным фоном
        setTheme(R.style.Theme_MyAppy2)
        super.onCreate(savedInstanceState)
        
        // Инициализируем Firebase
        FirebaseApp.initializeApp(this)
        
        // Инициализируем менеджер локализации
        localizationManager = LocalizationManager(this)
        // Применяем сохраненную локаль для Android строковых ресурсов
        localizationManager.applyCurrentLocale()
        
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Сбрасываем флаг активной игры при холодном старте процесса
        if (savedInstanceState == null) {
            clearGameState()
        }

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

        // Настройка кнопок меню с эффектами нажатия
        addButtonPressEffect(binding.startButton) {
            // 🎵 Останавливаем музыку меню при запуске игры
            stopMenuMusic()
            
            // Очищаем предыдущее состояние игры при начале новой игры
            clearGameState()
            
            // Сначала запускаем анимацию шторок поверх меню
            animateStartCurtain {
                // После шторок скрываем меню, показываем GameView и запускаем интро
            binding.root.findViewById<View>(R.id.menuLayout).visibility = View.GONE
            // 🎮 НЕ показываем кнопки сразу! GameView сам их покажет через слушатель
            binding.root.findViewById<View>(R.id.gameView).visibility = View.VISIBLE
                gameView.startGameIntro()
            }
        }

        addButtonPressEffect(binding.recordsButton) {
            val intent = android.content.Intent(this, HighScoreActivity::class.java)
            startActivity(intent)
        }

        addButtonPressEffect(binding.exitButton) {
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
        val jumpTypeface = ResourcesCompat.getFont(this, R.font.myfont_en)
        binding.gameControls.btnJump.typeface = jumpTypeface

        // 🎮 Создаем сетку 6x14 плиток с заголовком STEP&JUMP
        createTitleGrid()
        
        // Кнопки меню остаются с шрифтом myfont
        val menuTypeface = ResourcesCompat.getFont(this, R.font.myfont)
        binding.startButton.typeface = menuTypeface
        binding.recordsButton.typeface = menuTypeface
        binding.buttonSettings.typeface = menuTypeface
        binding.buttonHowToPlay.typeface = menuTypeface
        binding.exitButton.typeface = menuTypeface
        
        // Обновляем тексты кнопок в соответствии с текущим языком
        updateMenuButtonTexts()

        // Обработка кнопки "Назад"
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (gameView.visibility == View.VISIBLE) {
                    // Передаем обработку кнопки "Назад" в GameView
                    gameView.handleBackButton {
                        // Callback для выхода в меню из GameView
                            gameView.visibility = View.GONE
                            binding.root.findViewById<View>(R.id.menuLayout).visibility = View.VISIBLE
                            binding.root.findViewById<View>(R.id.gameControls).visibility = View.GONE
                            // Очищаем сохраненное состояние игры
                            clearGameState()
                            // 🎵 Запускаем музыку меню при возврате
                            startMenuMusic()
                        }
                } else {
                    // В главном меню игнорируем нажатие кнопки "Назад"
                    // Приложение закрывается только по нажатию кнопки "ВЫХОД"
                    // Можно добавить Toast для информирования пользователя
                    Toast.makeText(this@MainActivity, "Нажмите кнопку ВЫХОД для закрытия приложения", Toast.LENGTH_SHORT).show()
                }
            }
        })

        // 🎮 НОВАЯ ЛОГИКА: Простой обработчик окончания игры без диалогов
        gameView.setGameOverListener(object : GameView.GameOverListener {
            override fun onGameOver(score: Int, isVictory: Boolean) {
                // Сохраняем рекорд в Firebase
                CoroutineScope(Dispatchers.Main).launch {
                    try {
                        val isTop10Score = firebaseManager.isTop10Score(score)
                        if (isTop10Score) {
                            // Если это топ-10 результат, показываем диалог для ввода имени
                            showPlayerNameDialog(score) { playerName ->
                                CoroutineScope(Dispatchers.Main).launch {
                                    try {
                                        // Сохраняем имя игрока для будущего использования
                                        firebaseManager.saveLastPlayerName(this@MainActivity, playerName)
                                        firebaseManager.saveHighScore(score, playerName)
                                        val isHighScore = firebaseManager.isHighScore(score)
                                        if (isHighScore) {
                                        Toast.makeText(this@MainActivity, 
                                            "${localizationManager.getString("new_record")} $score", Toast.LENGTH_LONG).show()
                                        }
                                    } catch (e: Exception) {
                                        e.printStackTrace()
                                    }
                                }
                            }
                        } else {
                            // Если не топ-10, сохраняем с последним введенным именем
                            val lastPlayerName = firebaseManager.getLastPlayerName(this@MainActivity)
                            firebaseManager.saveHighScore(score, lastPlayerName)
                        }
                        
                    } catch (e: Exception) {
                        // Если ошибка с Firebase, просто логируем
                        e.printStackTrace()
                    }
                }
                
                // Автоматически возвращаемся в главное меню
                binding.root.findViewById<View>(R.id.gameControls).visibility = View.GONE
                binding.root.findViewById<View>(R.id.menuLayout).visibility = View.VISIBLE
                binding.root.findViewById<View>(R.id.gameView).visibility = View.GONE
                
                // Сбрасываем игру для следующего запуска
                gameView.resetGame()
                
                // Очищаем сохраненное состояние игры
                clearGameState()
                
                // 🎵 Запускаем музыку меню при возврате после game over
                startMenuMusic()
                
                // Показываем Toast с результатом (опционально)
                // Убрали тосты о победе и завершении игры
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
        addButtonPressEffect(buttonSettings) {
            val settingsIntent = Intent(this, SettingsActivity::class.java)
            startActivityForResult(settingsIntent, SETTINGS_REQUEST_CODE)
        }

        val buttonHowToPlay = findViewById<Button>(R.id.buttonHowToPlay)
        addButtonPressEffect(buttonHowToPlay) {
            val howToPlayIntent = Intent(this, HowToPlayActivity::class.java)
            startActivity(howToPlayIntent)
        }
        
        // Удалён код временной кнопки testDialogButton

        // 🎵 Запускаем фоновую музыку меню
        startMenuMusic()

        // В onCreate инициализация:
        binding.buttonHowToPlay.text = localizationManager.getString("how_to_play")
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        
        if (requestCode == SETTINGS_REQUEST_CODE) {
            // Обновляем настройки в GameView когда возвращаемся из настроек
            gameView.updateSettings()
            gameView.refreshBackgroundSettings() // Обновляем настройки фона и локализацию
            
            // Просто обновляем тексты кнопок меню
            updateMenuButtonTexts()
        }
    }

    /**
     * Обновляет тексты кнопок главного меню при смене языка
     */
    private fun updateMenuButtonTexts() {
        // Обновляем LocalizationManager чтобы он подхватил новый язык
        localizationManager = LocalizationManager(this)
        
        // Используем LocalizationManager для получения строк
        binding.startButton.text = localizationManager.getString("start_game")
        binding.recordsButton.text = localizationManager.getString("records") 
        binding.buttonSettings.text = localizationManager.getString("settings")
        binding.buttonHowToPlay.text = localizationManager.getString("how_to_play")
        binding.exitButton.text = localizationManager.getString("exit")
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
        val titleTypeface = ResourcesCompat.getFont(this, R.font.myfont_en)
        
        // Улучшенное масштабирование плиток для разных экранов
        val screenWidth = resources.displayMetrics.widthPixels
        val screenHeight = resources.displayMetrics.heightPixels
        
        // Оставляем минимальные отступы по краям и между сеткой и кнопками
        val availableWidth = (screenWidth * 0.98f).toInt() // 98% ширины экрана (максимально большая сетка)
        val availableHeight = (screenHeight * 0.68f).toInt() // 68% высоты экрана (место для кнопок)
        
        val tileSizePx = maxOf(60, minOf(availableWidth / 6, availableHeight / 13)) + 50 // Минимум 60px + 50px увеличение, подгоняем под экран
        
        // Определяем позиции букв в сетке 6x13 (ряды 2-4)
        // STEP в ряду 2 (индекс 1), начиная с колонки 1
        val stepRow = 1
        val stepCols = arrayOf(1, 2, 3, 4) // S T E P
        val stepLetters = arrayOf("S", "T", "E", "P")
        
        // & в ряду 3 (индекс 2), на границе 3-4 плитки (между колонками 2 и 3)
        val ampRow = 2
        
        // JUMP в ряду 4 (индекс 3), начиная с колонки 1  
        val jumpRow = 3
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
                
                // & размещается отдельно поверх сетки
                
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
                    textView.textSize = (tileSizePx * 0.75f) / resources.displayMetrics.density // Увеличено в 1.5 раза (было 0.5f)
                    textView.setTextColor(android.graphics.Color.parseColor("#ccff00"))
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
                
                // Добавляем небольшие отступы между плитками для лучшего вида
                val marginPx = 2 // 2 пикселя между плитками
                params.setMargins(marginPx, marginPx, marginPx, marginPx)
                
                frameLayout.layoutParams = params
                
                gridLayout.addView(frameLayout)
            }
        }
        
        // Добавляем знак "&" точно между плитками 2 и 3 в ряду 3
        val ampTextView = android.widget.TextView(this)
        ampTextView.text = "&"
        ampTextView.textSize = (tileSizePx * 0.6f) / resources.displayMetrics.density // Увеличено в 1.5 раза (было 0.4f)
        ampTextView.setTextColor(android.graphics.Color.parseColor("#ccff00"))
        ampTextView.typeface = titleTypeface
        ampTextView.gravity = android.view.Gravity.CENTER
        
        // Позиционируем точно между плитками ОТНОСИТЕЛЬНО центрированной сетки
        val ampParams = FrameLayout.LayoutParams(tileSizePx, tileSizePx)
        
        // Вычисляем смещение центрированной сетки
        val gridWidth = tileSizePx * 6
        val gridOffsetX = (screenWidth - gridWidth) / 2
        
        ampParams.leftMargin = gridOffsetX + (tileSizePx * 2.5f).toInt() // Между колонками 2 и 3
        ampParams.topMargin = (tileSizePx * ampRow) + ((screenHeight - (tileSizePx * 13)) / 2) + 20 // Опускаем на 20 пикселей
        ampTextView.layoutParams = ampParams
        
        // Добавляем поверх сетки
        val menuContainer = findViewById<FrameLayout>(R.id.menuLayout)
        menuContainer.addView(ampTextView)
    }
    
    // 🎵 Методы управления фоновой музыкой меню
    private fun startMenuMusic() {
        try {
            // Останавливаем предыдущий проигрыватель, если есть
            stopMenuMusic()
            
            // Создаем новый проигрыватель для game_over_mix
            menuMusicPlayer = MediaPlayer.create(this, R.raw.game_over_mix)
            menuMusicPlayer?.apply {
                isLooping = true // Зацикливаем музыку
                start()
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
    
    private fun stopMenuMusic() {
        try {
            menuMusicPlayer?.apply {
                if (isPlaying) {
                    stop()
                }
                release()
            }
            menuMusicPlayer = null
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
    
    override fun onPause() {
        super.onPause()
        // Останавливаем музыку меню при сворачивании приложения
        stopMenuMusic()
        
        // Сохраняем состояние игры перед паузой
        wasGameActive = gameView.visibility == View.VISIBLE
        wasGamePaused = gameView.isPaused
        
        android.util.Log.d("MainActivity", "onPause: wasGameActive=$wasGameActive, wasGamePaused=$wasGamePaused")
        
        // Сохраняем состояние в SharedPreferences
        val prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putBoolean(KEY_WAS_GAME_ACTIVE, wasGameActive)
            .putBoolean(KEY_WAS_GAME_PAUSED, wasGamePaused)
            .apply()
        
        // Автоматически ставим игру на паузу при сворачивании (например, при нажатии кнопки питания)
        if (gameView.visibility == View.VISIBLE) {
            gameView.pauseGame()
        }
    }
    
    override fun onResume() {
        super.onResume()
        
        // Восстанавливаем состояние игры из SharedPreferences
        val prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        wasGameActive = prefs.getBoolean(KEY_WAS_GAME_ACTIVE, false)
        wasGamePaused = prefs.getBoolean(KEY_WAS_GAME_PAUSED, false)
        
        android.util.Log.d("MainActivity", "onResume: wasGameActive=$wasGameActive, wasGamePaused=$wasGamePaused")
        
        // Если игра была активна, восстанавливаем её состояние
        if (wasGameActive) {
            android.util.Log.d("MainActivity", "Восстанавливаем состояние игры")
            // Показываем игру и скрываем меню
            binding.root.findViewById<View>(R.id.menuLayout).visibility = View.GONE
            binding.root.findViewById<View>(R.id.gameView).visibility = View.VISIBLE
            
            // Игра была поставлена на паузу в onPause, поэтому всегда возобновляем её
            gameView.resumeGame()
        } else {
            // Возобновляем музыку меню если мы в меню
            if (binding.root.findViewById<View>(R.id.menuLayout).visibility == View.VISIBLE) {
                startMenuMusic()
            }
        }
        
        // Обновляем тексты кнопок при возвращении в приложение (например, после смены языка)
        updateButtonTexts()
    }
    
    private fun updateButtonTexts() {
        binding.startButton.text = localizationManager.getString("start_game")
        binding.recordsButton.text = localizationManager.getString("records")
        binding.buttonSettings.text = localizationManager.getString("settings")
        binding.buttonHowToPlay.text = localizationManager.getString("how_to_play")
        binding.exitButton.text = localizationManager.getString("exit")
    }
    
    override fun onDestroy() {
        super.onDestroy()
        // Освобождаем ресурсы при уничтожении активности
        stopMenuMusic()
        buttonSoundPlayer?.release()
        buttonSoundPlayer = null
        gameView.stopAllSounds()
    }

    /**
     * Очищает сохраненное состояние игры
     */
    private fun clearGameState() {
        android.util.Log.d("MainActivity", "Очищаем сохраненное состояние игры")
        val prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putBoolean(KEY_WAS_GAME_ACTIVE, false)
            .putBoolean(KEY_WAS_GAME_PAUSED, false)
            .apply()
        wasGameActive = false
        wasGamePaused = false
    }

    /**
     * Показывает диалог для ввода имени игрока
     */
    private fun showPlayerNameDialog(score: Int, onNameEntered: (String) -> Unit) {
        val lastPlayerName = firebaseManager.getLastPlayerName(this)
        val editText = EditText(this).apply {
            hint = localizationManager.getString("enter_name")
            setText(lastPlayerName)
        }

        val label = TextView(this).apply {
            text = localizationManager.getString("player_name_label")
            textSize = 16f
            setPadding(0, 0, 0, 8)
        }

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(50, 20, 50, 20)
            addView(label)
            addView(editText)
        }

        AlertDialog.Builder(this)
            .setTitle("${localizationManager.getString("new_record_dialog_title", score)}")
            .setView(layout)
            .setPositiveButton(localizationManager.getString("save")) { _, _ ->
                val playerName = editText.text.toString().takeIf { it.isNotBlank() } ?: localizationManager.getString("default_player_name")
                onNameEntered(playerName)
            }
            .setNegativeButton(localizationManager.getString("cancel")) { _, _ ->
                // Не сохраняем рекорд
            }
            .setCancelable(false)
            .show()
    }
}