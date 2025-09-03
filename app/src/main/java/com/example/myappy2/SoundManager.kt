package com.example.myappy2

import android.content.Context
import android.graphics.Canvas
import android.media.MediaPlayer
import android.media.SoundPool
import android.media.AudioAttributes
import android.util.Log

/**
 * Система управления звуками игры
 * Централизует все звуковые эффекты и музыку
 */
class SoundManager(context: Context) : SystemManager(context) {
    
    // === SOUND POOL ===
    private var gameSoundPool: SoundPool? = null
    
    // === SOUND IDS ===
    private var stickerSoundId: Int = 0
    private var bioStickerSoundId: Int = 0
    private var bonusStickerSoundId: Int = 0
    private var fruitStickerSoundId: Int = 0
    private var weedStickerSoundId: Int = 0
    private var flyStickerSoundId: Int = 0
    private var speedStickerSoundId: Int = 0
    private var lifeStickerSoundId: Int = 0
    private var catStickerSoundId: Int = 0
    private var cashStickerSoundId: Int = 0
    private var luckStickerSoundId: Int = 0
    private var diceStickerSoundId: Int = 0
    private var jumpSoundId: Int = 0
    private var jumpLongSoundId: Int = 0
    private var scoreSoundId: Int = 0
    private var enemySoundId: Int = 0
    private var deadSoundId: Int = 0
    private var bossBoomSoundId: Int = 0
    private var pauseInSoundId: Int = 0
    private var pauseOutSoundId: Int = 0
    private var bombActiveSoundId: Int = 0
    private var bombExplosionSoundId: Int = 0
    private var victorySoundId: Int = 0
    
    // === MEDIA PLAYERS ===
    private var jumpPlayer: MediaPlayer? = null
    private var jumpLongPlayer: MediaPlayer? = null
    private var deadPlayer: MediaPlayer? = null
    private var enemySpawnPlayer: MediaPlayer? = null
    private var scorePlayer: MediaPlayer? = null
    private var gameOverPlayer: MediaPlayer? = null
    private var startPlayer: MediaPlayer? = null
    
    // === BOSS SOUNDS ===
    private var bossHitPlayer: MediaPlayer? = null
    private var bossDeadPlayer: MediaPlayer? = null
    private var bossShootPlayer: MediaPlayer? = null
    
    // === FLAGS ===
    private var isDeadSoundPlayed = false
    private var isBossBoomSoundPlayed = false
    private var gameOverSoundPlayed = false
    private var startSoundPlayed = false
    
    // === VOLUME SETTINGS ===
    private var masterVolume = 1.0f
    private var effectsVolume = 1.0f
    private var musicVolume = 1.0f
    
    override fun initialize() {
        super.initialize()
        initSoundPool()
        loadSounds()
        Log.d("SoundManager", "Звуковая система инициализирована")
    }
    
    /**
     * Инициализация SoundPool
     */
    private fun initSoundPool() {
        try {
            val audioAttributes = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            
            gameSoundPool = SoundPool.Builder()
                .setMaxStreams(10) // Максимум 10 одновременных звуков
                .setAudioAttributes(audioAttributes)
                .build()
            
            Log.d("SoundManager", "SoundPool инициализирован")
        } catch (e: Exception) {
            Log.e("SoundManager", "Ошибка инициализации SoundPool: ${e.message}")
        }
    }
    
    /**
     * Загрузка всех звуков
     */
    private fun loadSounds() {
        gameSoundPool?.let { pool ->
            try {
                // Загружаем звуки стикеров
                stickerSoundId = pool.load(context, R.raw.sticker, 1)
                bioStickerSoundId = pool.load(context, R.raw.bio, 1)
                bonusStickerSoundId = pool.load(context, R.raw.bonus, 1)
                fruitStickerSoundId = pool.load(context, R.raw.fruit, 1)
                weedStickerSoundId = pool.load(context, R.raw.weed, 1)
                flyStickerSoundId = pool.load(context, R.raw.fly, 1)
                speedStickerSoundId = pool.load(context, R.raw.speed, 1)
                lifeStickerSoundId = pool.load(context, R.raw.life, 1)
                catStickerSoundId = pool.load(context, R.raw.cat, 1)
                cashStickerSoundId = pool.load(context, R.raw.sticker, 1) // Используем стандартный звук
                luckStickerSoundId = pool.load(context, R.raw.sticker, 1) // Используем стандартный звук
                diceStickerSoundId = pool.load(context, R.raw.dice, 1)
                
                // Загружаем игровые звуки
                jumpSoundId = pool.load(context, R.raw.jump, 1)
                jumpLongSoundId = pool.load(context, R.raw.jump_long, 1)
                scoreSoundId = pool.load(context, R.raw.score, 1)
                enemySoundId = pool.load(context, R.raw.enemy, 1)
                deadSoundId = pool.load(context, R.raw.dead, 1)
                bossBoomSoundId = pool.load(context, R.raw.boom_boss, 1)
                pauseInSoundId = pool.load(context, R.raw.sounds_pause_in, 1)
                pauseOutSoundId = pool.load(context, R.raw.sounds_pause_out, 1)
                bombActiveSoundId = pool.load(context, R.raw.bomb_active, 1)
                bombExplosionSoundId = pool.load(context, R.raw.bomb, 1)
                victorySoundId = pool.load(context, R.raw.victory, 1)
                
                Log.d("SoundManager", "Все звуки загружены в SoundPool")
            } catch (e: Exception) {
                Log.e("SoundManager", "Ошибка загрузки звуков: ${e.message}")
            }
        }
    }
    
    // === МЕТОДЫ ВОСПРОИЗВЕДЕНИЯ СТИКЕРОВ ===
    
    fun playStickerSound(stickerType: String) {
        val soundId = when (stickerType) {
            "BIO" -> bioStickerSoundId
            "BONUS", "SCORE" -> bonusStickerSoundId
            "FRUIT" -> fruitStickerSoundId
            "WEED" -> weedStickerSoundId
            "FLY" -> flyStickerSoundId
            "SPEED_UP", "SPEED_DOWN" -> speedStickerSoundId
            "LIFE" -> lifeStickerSoundId
            "CAT" -> catStickerSoundId
            "CASH" -> cashStickerSoundId
            "LUCK" -> luckStickerSoundId
            "DICE" -> diceStickerSoundId
            else -> stickerSoundId // Стандартный звук стикера
        }
        
        playSound(soundId)
    }
    
    // === МЕТОДЫ ВОСПРОИЗВЕДЕНИЯ ИГРОВЫХ ЗВУКОВ ===
    
    fun playJumpSound() {
        playSound(jumpSoundId)
    }
    
    fun playJumpLongSound() {
        playSound(jumpLongSoundId)
    }
    
    fun playScoreSound() {
        playSound(scoreSoundId)
    }
    
    fun playEnemySound() {
        playSound(enemySoundId)
    }
    
    fun playDeadSound() {
        if (!isDeadSoundPlayed) {
            playSound(deadSoundId)
            isDeadSoundPlayed = true
        }
    }
    
    fun playBossBoomSound() {
        if (!isBossBoomSoundPlayed) {
            playSound(bossBoomSoundId)
            isBossBoomSoundPlayed = true
        }
    }
    
    fun playPauseInSound() {
        playSound(pauseInSoundId)
    }
    
    fun playPauseOutSound() {
        playSound(pauseOutSoundId)
    }
    
    fun playBombActiveSound() {
        playSound(bombActiveSoundId)
    }
    
    fun playBombExplosionSound() {
        playSound(bombExplosionSoundId)
    }
    
    fun playVictorySound() {
        playSound(victorySoundId)
    }
    
    // === МЕТОДЫ МЕДИАПЛЕЙЕРОВ ===
    
    fun playGameOverSound() {
        if (!gameOverSoundPlayed) {
            try {
                gameOverPlayer = MediaPlayer.create(context, R.raw.game_over).apply {
                    setOnCompletionListener { 
                        it.release() 
                        gameOverPlayer = null
                    }
                    start()
                }
                gameOverSoundPlayed = true
                Log.d("SoundManager", "Звук Game Over воспроизведен")
            } catch (e: Exception) {
                Log.e("SoundManager", "Ошибка воспроизведения Game Over: ${e.message}")
            }
        }
    }
    
    fun playStartSound() {
        if (!startSoundPlayed) {
            try {
                startPlayer = MediaPlayer.create(context, R.raw.start).apply {
                    setOnCompletionListener { 
                        it.release() 
                        startPlayer = null
                    }
                    start()
                }
                startSoundPlayed = true
                Log.d("SoundManager", "Стартовый звук воспроизведен")
            } catch (e: Exception) {
                Log.e("SoundManager", "Ошибка воспроизведения стартового звука: ${e.message}")
            }
        }
    }
    
    fun playBossHitSound() {
        try {
            bossHitPlayer?.release() // Освобождаем предыдущий, если есть
            bossHitPlayer = MediaPlayer.create(context, R.raw.hit_boss).apply {
                setOnCompletionListener { 
                    it.release() 
                    bossHitPlayer = null
                }
                start()
            }
        } catch (e: Exception) {
            Log.e("SoundManager", "Ошибка воспроизведения звука попадания по боссу: ${e.message}")
        }
    }
    
    fun playBossDeadSound() {
        try {
            bossDeadPlayer?.release() // Освобождаем предыдущий, если есть
            bossDeadPlayer = MediaPlayer.create(context, R.raw.dead_boss).apply {
                setOnCompletionListener { 
                    it.release() 
                    bossDeadPlayer = null
                }
                start()
            }
        } catch (e: Exception) {
            Log.e("SoundManager", "Ошибка воспроизведения звука смерти босса: ${e.message}")
        }
    }
    
    fun playBossShootSound() {
        try {
            bossShootPlayer?.release() // Освобождаем предыдущий, если есть
            bossShootPlayer = MediaPlayer.create(context, R.raw.shoot_boss).apply {
                setOnCompletionListener { 
                    it.release() 
                    bossShootPlayer = null
                }
                start()
            }
        } catch (e: Exception) {
            Log.e("SoundManager", "Ошибка воспроизведения звука стрельбы босса: ${e.message}")
        }
    }
    
    /**
     * Воспроизводит тройной звук очков для бонуса жизни
     */
    fun playTripleScoreSound() {
        try {
            // Первый звук
            playScoreSound()
            
            // Второй звук с задержкой 200мс
            android.os.Handler().postDelayed({ playScoreSound() }, 200)
            
            // Третий звук с задержкой 400мс
            android.os.Handler().postDelayed({ playScoreSound() }, 400)
            
        } catch (e: Exception) {
            Log.e("SoundManager", "Ошибка воспроизведения тройного звука очков: ${e.message}")
        }
    }
    
    // === ВСПОМОГАТЕЛЬНЫЕ МЕТОДЫ ===
    
    /**
     * Базовый метод воспроизведения звука через SoundPool
     */
    private fun playSound(soundId: Int, volume: Float = effectsVolume) {
        gameSoundPool?.let { pool ->
            try {
                val finalVolume = volume * masterVolume
                pool.play(soundId, finalVolume, finalVolume, 1, 0, 1.0f)
            } catch (e: Exception) {
                Log.e("SoundManager", "Ошибка воспроизведения звука ID $soundId: ${e.message}")
            }
        }
    }
    
    // === УПРАВЛЕНИЕ ГРОМКОСТЬЮ ===
    
    fun setMasterVolume(volume: Float) {
        masterVolume = volume.coerceIn(0f, 1f)
        Log.d("SoundManager", "Общая громкость установлена: $masterVolume")
    }
    
    fun setEffectsVolume(volume: Float) {
        effectsVolume = volume.coerceIn(0f, 1f)
        Log.d("SoundManager", "Громкость эффектов установлена: $effectsVolume")
    }
    
    fun setMusicVolume(volume: Float) {
        musicVolume = volume.coerceIn(0f, 1f)
        Log.d("SoundManager", "Громкость музыки установлена: $musicVolume")
    }
    
    // === СБРОС ФЛАГОВ ===
    
    fun resetSoundFlags() {
        isDeadSoundPlayed = false
        isBossBoomSoundPlayed = false
        gameOverSoundPlayed = false
        startSoundPlayed = false
        Log.d("SoundManager", "Флаги звуков сброшены")
    }
    
    fun resetDeadSoundFlag() {
        isDeadSoundPlayed = false
    }
    
    fun resetBossBoomSoundFlag() {
        isBossBoomSoundPlayed = false
    }
    
    fun resetGameOverSoundFlag() {
        gameOverSoundPlayed = false
    }
    
    fun resetStartSoundFlag() {
        startSoundPlayed = false
    }
    
    // === УПРАВЛЕНИЕ ЖИЗНЕННЫМ ЦИКЛОМ ===
    
    override fun pause() {
        super.pause()
        
        // Приостанавливаем все MediaPlayer
        jumpPlayer?.pause()
        jumpLongPlayer?.pause()
        deadPlayer?.pause()
        enemySpawnPlayer?.pause()
        scorePlayer?.pause()
        gameOverPlayer?.pause()
        startPlayer?.pause()
        bossHitPlayer?.pause()
        bossDeadPlayer?.pause()
        bossShootPlayer?.pause()
        
        Log.d("SoundManager", "Звуковая система приостановлена")
    }
    
    override fun resume() {
        super.resume()
        
        // Примечание: MediaPlayer обычно не нужно восстанавливать, 
        // так как звуки в игре короткие и одноразовые
        
        Log.d("SoundManager", "Звуковая система возобновлена")
    }
    
    override fun dispose() {
        super.dispose()
        
        // Освобождаем SoundPool
        gameSoundPool?.release()
        gameSoundPool = null
        
        // Освобождаем все MediaPlayer
        jumpPlayer?.release()
        jumpLongPlayer?.release()
        deadPlayer?.release()
        enemySpawnPlayer?.release()
        scorePlayer?.release()
        gameOverPlayer?.release()
        startPlayer?.release()
        bossHitPlayer?.release()
        bossDeadPlayer?.release()
        bossShootPlayer?.release()
        
        // Обнуляем ссылки
        jumpPlayer = null
        jumpLongPlayer = null
        deadPlayer = null
        enemySpawnPlayer = null
        scorePlayer = null
        gameOverPlayer = null
        startPlayer = null
        bossHitPlayer = null
        bossDeadPlayer = null
        bossShootPlayer = null
        
        Log.d("SoundManager", "Звуковая система освобождена")
    }
    
    // === ГЕТТЕРЫ ===
    
    fun getMasterVolume(): Float = masterVolume
    fun getEffectsVolume(): Float = effectsVolume
    fun getMusicVolume(): Float = musicVolume
    
    fun isDeadSoundPlayed(): Boolean = isDeadSoundPlayed
    fun isBossBoomSoundPlayed(): Boolean = isBossBoomSoundPlayed
    fun isGameOverSoundPlayed(): Boolean = gameOverSoundPlayed
    fun isStartSoundPlayed(): Boolean = startSoundPlayed
} 