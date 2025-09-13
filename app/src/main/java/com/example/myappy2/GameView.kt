package com.example.myappy2

import android.content.Context
import android.graphics.*
import android.graphics.BlurMaskFilter
import android.os.Handler
import android.util.AttributeSet
import android.util.Log
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import kotlin.math.*
import kotlin.math.PI
import kotlin.math.cos
import kotlin.random.Random
import android.media.MediaPlayer
import android.media.SoundPool
import androidx.core.content.res.ResourcesCompat
import android.app.AlertDialog

import com.example.myappy2.Cell
import com.example.myappy2.model.Enemy
import com.example.myappy2.model.Sticker
import com.example.myappy2.model.StickerEffect
import com.example.myappy2.model.Boss
import com.example.myappy2.SettingsActivity

class GameView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr), View.OnTouchListener {

    interface GameOverListener {
        fun onGameOver(score: Int, isVictory: Boolean = false)
    }

    interface ControlsListener {
        fun onControlsEnableChanged(enabled: Boolean)
    }

    // private lateinit var platformBitmap: Bitmap
    private lateinit var playerBitmap: Bitmap
    private lateinit var playerWalkBitmap1: Bitmap // Первый спрайт анимации шага
    private lateinit var playerWalkBitmap2: Bitmap // Второй спрайт анимации шага
    private lateinit var platformBitmap: Bitmap
    private lateinit var platformBitmapRed: Bitmap
    private lateinit var platformBitmapGreen: Bitmap
    private lateinit var platformBitmaps: Array<Bitmap>
    private var cellSize = 64f // Размер одной клетки
    private var cols = 6      // Ширина уровня = 6
    private val rows = 150  // Длина уровня = 150
    private val paint = Paint()
    private lateinit var player: Player
    private lateinit var board: Array<Array<Cell>>
    private var offsetY = 0f
    private var scrollSpeed = 1f
    private var targetScrollSpeed = 1f // Целевая скорость скроллинга
    private var baseScrollSpeed = 1f // Базовая скорость скролла из настроек
    private val scrollDeceleration = 0.05f // Скорость замедления
    
    // Переменные для ускорения скролла при приближении к верхней границе
    private val upperScrollAcceleration = 2.5f // Максимальное ускорение скролла (2.5x)
    private val upperScrollThreshold = 100f // Расстояние от верхней границы для активации ускорения (в пикселях)
    private val upperScrollDecayDistance = 200f // Расстояние для плавного затухания ускорения
    private val finalAreaSize = 5 // Количество строк в финальной области
    private val controlRadius = 80f // Размер всех кнопок одинаковый
    private var lastTappedDirection: Player.Direction? = null
    private var tapTime = 0L
    private var lastTapTime = 0L
    private var isFirstTap = true
    private val tapTimeout = 50L // Уменьшено с 200L до 50L для лучшей отзывчивости
    private var isProcessingTap = false // Флаг для предотвращения множественных нажатий
    
    // Новые переменные
    private var score = 0
    private var lastLifeBonusScore = 0 // Последний счёт при котором давали жизнь
    private var isGameOver = false
    private var gameOverAlpha = 0f
    private val gameOverPaint = Paint().apply {
        color = Color.WHITE
        textSize = 100f
        textAlign = Paint.Align.CENTER
        isAntiAlias = true
    }
    private val scorePaint = Paint().apply {
        color = Color.WHITE
        textSize = 50f
        textAlign = Paint.Align.LEFT
        isAntiAlias = true
    }

    // Добавим переменные для позиции игрока на сетке
    private val visibleRows = 4
    private var playerRow = visibleRows - 1
    private var playerCol = 3

    private var width = 0
    private var height = 0
    private var gameOverListener: GameOverListener? = null
    private var controlsListener: ControlsListener? = null
    private var leftOffset = 0f
    private var isGameActive = false
    private val handler = Handler()
    private var lives = 3 // Количество жизней
    private var deathRow = 0 // Строка, на которой произошла смерть
    private var deathCol = 0 // Колонка, на которой произошла смерть

    private var currentLevel = 1 // Внутренний счетчик уровней (включая босс-уровни)
    private var displayLevel = 1 // Номер для отображения (только обычные уровни) // Текущий уровень
    private var isLevelComplete = false // Флаг завершения уровня
    private var levelCompleteTime = 0L // Время завершения уровня
    private val levelTransitionDelay = 2000L // Задержка перед следующим уровнем

    private var canJumpOverGaps = false // Флаг для режима прыжков через пустоты
    private var useSwipeControls = false // Флаг для свайп управления
    private var isInvulnerabilityEnabled = false // Флаг неуязвимости (враги и instant death)
    private var hasJumpSticker = false // Флаг для одноразового стикера прыжка
    private var jumpStickerMessageStartTime = 0L // Время активации стикера для мигания
    private val jumpStickerMessageBlinkInterval = 500L // Интервал мигания в мс
    
    // Переменные для стикера БОМБА
    private var activeBombs = mutableListOf<BombData>() // Список активных бомб
    private val bombExplosionDelay = 3000L // Задержка взрыва бомбы (3 секунды)
    
    // Переменные для эффекта взрыва бомбы
    private var bombExplosionParticles = mutableListOf<BombExplosionParticle>() // Частицы взрыва бомбы
    private var isBombExplosionActive = false // Флаг активного взрыва
    private var bombExplosionStartTime = 0L // Время начала взрыва
    private val bombExplosionDuration = 2000L // Длительность эффекта взрыва (2 секунды)
    private var bombExplosionCenterX = 0f // Центр взрыва X
    private var bombExplosionCenterY = 0f // Центр взрыва Y
    
    // Переменные для стикера FLY
    // isFlyModeActive убран - используем stickerSystem.isFlyActive()
    private var bossMusicPlayer: MediaPlayer? = null // Плеер для музыки босса
    private var bossMusicPosition: Int = 0 // Позиция воспроизведения музыки босса
    // Используем SoundPool для SFX босса (MediaPlayer оставляем для фоновой музыки)
    private var hasFlyGenerated = false // Флаг, что стикер FLY уже сгенерирован на этом уровне
    private var flyStartTime = 0L // Время начала полета
    private val flyScrollSpeedMultiplier = 6f // Ускорение скроллинга во время полета
    private var flyFixedX = 0f // Фиксированная X позиция в режиме полета
    private var flyFixedY = 0f // Фиксированная Y позиция в режиме полета
    private var shouldActivateFly = false // Флаг для активации FLY после перемещения
    
    // === НОВЫЕ МОДУЛЬНЫЕ СИСТЕМЫ ===
    private lateinit var stickerSystem: StickerSystem
    private lateinit var gameRenderer: GameRenderer
    private lateinit var inputHandler: InputHandler
    
    // === ОТЛАДОЧНЫЕ ПЕРЕМЕННЫЕ ===
    private var debugStickerCount = 0 // Счётчик активации стикеров
    
    // ZOOM переменные перенесены в StickerSystem
    
    // Переменные для PSILO эффекта (анаглиф)
    // isPsiloModeActive перенесено в StickerSystem
    // psiloStartTime перенесено в StickerSystem
    // psiloDuration перенесено в StickerSystem
    // psiloFadeInDuration перенесено в StickerSystem
    // psiloFadeOutDuration перенесено в StickerSystem
    // psiloIntensity перенесено в StickerSystem
    // psiloMusicPlayer перенесено в StickerSystem
    
    // Переменные для ALCO эффекта (неуязвимость)
    // isAlcoModeActive перенесено в StickerSystem
    // alcoStartTime перенесено в StickerSystem
    private val alcoDuration = 13000L // Длительность ALCO эффекта (13 секунд основного + 2 секунды fade = 15 секунд общей)
    private val alcoFadeInDuration = 1000L // Длительность плавного входа (1 секунда)
    private val alcoFadeOutDuration = 1000L // Длительность плавного выхода (1 секунда)
    // alcoIntensity перенесено в StickerSystem
    private var alcoMusicPlayer: MediaPlayer? = null // Плеер для музыки ALCO
    private var alcoPulsePhase = 0f // Фаза пульсации ALCO эффекта (0.0 - 1.0)
    
    // Переменная для отступа между платформами (решает проблему наложения на устройствах с высокой DPI)
    private var platformSpacing = 0f
    
    // Переменные для отслеживания позиций стикеров WEED, PSILO и ALCO
    private var lastWeedStickerRow = -1 // Последняя строка стикера WEED (-1 = не было)
    private var lastPsiloStickerRow = -1 // Последняя строка стикера PSILO (-1 = не было)
    private var lastAlcoStickerRow = -1 // Последняя строка стикера ALCO (-1 = не было)
    
    // Переменные для новой системы генерации платформ
    private val islandMinSize = 2 // Минимальный размер островка
    private val islandMaxSize = 4 // Максимальный размер островка
    private val islandMinGap = 3 // Минимальный промежуток между островками
    private val islandMaxGap = 6 // Максимальный промежуток между островками
    
    // Переменные для отслеживания состояния музыки при паузе
    private var wasWeedMusicPlaying = false // Музыка WEED играла до паузы
    // wasPsiloMusicPlaying и wasFlyMusicPlaying перенесено в StickerSystem
    private var wasAlcoMusicPlaying = false // Музыка ALCO играла до паузы
    
    // Переменные для сохранения позиций музыки при паузе
    private var weedMusicPosition = 0 // Позиция музыки WEED в миллисекундах
    // psiloMusicPosition и flyMusicPosition перенесено в StickerSystem
    private var alcoMusicPosition = 0 // Позиция музыки ALCO в миллисекундах
    

    // ZOOM переменные перенесены в StickerSystem
    
    // Переменные для анимации переноса персонажа в финише
    private var isPlayerTransferActive = false // Флаг анимации переноса
    private var playerTransferStartTime = 0L // Время начала переноса
    private val playerTransferDuration = 3000L // Длительность плавного перемещения с анимацией ходьбы (3 сек)
    private var playerStartY = 0f // Начальная Y позиция для анимации
    private var playerTargetY = 0f // Целевая Y позиция (за верхней границей)
    // private var isScrollStopped = false // Больше не нужен - убран в пользу автофиниша на строке 5
    
    // Переменные для автоматического завершения уровня через STAGE END
    private var isAutoCompleteActive = false // Флаг автоматического завершения
    private var autoCompleteStartTime = 0L // Время начала автозавершения
    private var autoWalkStartTime = 0L // Время начала автоматической ходьбы
    private val autoWalkDuration = 2000L // Длительность автоматической ходьбы вверх (2 сек)
    private var isPlayerTransferCompleted = false // Флаг завершения перемещения персонажа
    private var isScoreAnimationStarted = false // Флаг запуска анимации очков
    private var isAutoCompleteFinished = false // Флаг полного завершения автозавершения
    
    // Переменные для анимации прибавления очков
    private var scoreAnimationActive = false // Флаг активной анимации очков
    private var scoreAnimationStartTime = 0L // Время начала анимации очков
    private var initialScore = 0 // Начальный счёт для анимации
    private var targetScore = 0 // Целевой счёт для анимации
    private var currentAnimatedScore = 0 // Текущий анимированный счёт
    private var visualScore = 0 // Визуальный счетчик для отображения

    // --- DICE popup ---
    private var dicePopupText: String? = null
    private var dicePopupStartTime: Long = 0L
    private val dicePopupDuration = 800L // мс, сколько держится сообщение
    private val dicePopupFadeDuration = 150L // мс, время появления/исчезновения
    
    // Переменные для синхронизации DICE с звуком
    private var pendingDiceEffect: StickerEffect? = null
    private var pendingDicePopupText: String? = null
    private val diceSoundDelay = 800L // мс, задержка после звука DICE

    private var scorePlayer: MediaPlayer? = null // Плеер для звука очков
    
    private lateinit var swipeDetector: SwipeDetector
    
    // Переменные для дабл-тапа
    private var lastTapTimeForJump = 0L
    private val doubleTapTimeout = 200L // Уменьшено с 300L до 200L для более быстрого дабл-тапа
    
    // Переменные для тройного тапа (остановка FLY)
    private var tapCount = 0 // Счетчик тапов
    private var firstTapTime = 0L // Время первого тапа
    private val tripleTapTimeout = 400L // Уменьшено с 500L до 400L для более быстрого тройного тапа
    


    // Добавляем переменные для паузы
    var isPaused = false
    private val pausePaint = Paint().apply {
        color = Color.WHITE
        textSize = 100f
        textAlign = Paint.Align.CENTER
        isFakeBoldText = true
        isAntiAlias = true
    }

    // Менеджер врагов
    private val enemyManager = EnemyManager()
    private var lastUpdateTime = System.currentTimeMillis()
    private lateinit var enemyBitmap1: Bitmap
    private lateinit var enemyBitmap2: Bitmap
    private lateinit var enemyBitmap3: Bitmap

    // Переменные для босса
    private var boss: Boss? = null
    private var isBossLevel = false
    private var bossLevelNumber = 3 // Босс на 3-м уровне (после 2-го)
    
    /**
     * Проверяет, является ли уровень уровнем с боссом
     * Боссы появляются между обычными уровнями: после 2-го, 4-го, 6-го, 8-го...
     * Босс-уровни не имеют номера и вставляются между обычными уровнями
     */
    private fun isBossLevel(level: Int): Boolean {
        // Босс-уровни появляются только после 6-го уровня
        // Уровни: 1, 2, 3, 4, 5, 6, БОСС, 7, 8, 9, 10, 11, 12, БОСС, 13...
        return level % 6 == 0 && level > 0
    }
    
    /**
     * Создает босса с анимацией появления сверху
     */
    private fun createBoss() {
        // Позиционируем босса относительно игрока
        val bossTargetX = player.x - Boss.SIZE / 2f // Центрируем относительно игрока по X
        val bossStartY = player.y - height.toFloat() // Начинаем за верхним краем экрана относительно игрока
        val bossTargetY = player.y - height * 0.3f // Целевая позиция в верхней части экрана
        
        // Фиксируем позиции для плавной анимации
        bossIntroStartY = bossStartY
        bossIntroTargetY = bossTargetY
        
        boss = Boss(
            id = 1,
            x = bossTargetX,
            y = bossStartY, // Начинаем за верхним краем экрана
            health = 100,
            maxHealth = 100,
            phase = Boss.BossPhase.INTRO
        )
        bossProjectiles.clear()
        
        // Запускаем анимацию появления
        isBossIntroActive = true
        bossIntroStartTime = System.currentTimeMillis()
    }
    
    /**
     * Сбрасывает позицию босса при респауне, сохраняя его здоровье
     */
    private fun resetBossPosition() {
        boss?.let { currentBoss ->
            // Сохраняем текущее здоровье босса
            val currentHealth = currentBoss.health
            val currentMaxHealth = currentBoss.maxHealth
            
            // Позиционируем босса относительно игрока
            val bossTargetX = player.x - Boss.SIZE / 2f // Центрируем относительно игрока по X
            val bossStartY = player.y - height.toFloat() // Начинаем за верхним краем экрана относительно игрока
            val bossTargetY = player.y - height * 0.3f // Целевая позиция в верхней части экрана
            
            // Фиксируем позиции для плавной анимации
            bossIntroStartY = bossStartY
            bossIntroTargetY = bossTargetY
            
            // Сбрасываем позицию босса
            currentBoss.x = bossTargetX
            currentBoss.y = bossStartY
            
            // Восстанавливаем здоровье
            currentBoss.health = currentHealth
            currentBoss.maxHealth = currentMaxHealth
            
            // Сбрасываем фазу на INTRO для анимации появления
            currentBoss.phase = Boss.BossPhase.INTRO
            
            // Очищаем пули босса
            bossProjectiles.clear()
            
            // Запускаем анимацию появления
            isBossIntroActive = true
            bossIntroStartTime = System.currentTimeMillis()
        }
    }
    
    private lateinit var bossBitmap: Bitmap
    private lateinit var bossBitmaps: Array<Bitmap> // Массив спрайтов босса для анимации
    private var bossProjectiles = mutableListOf<BossProjectile>()
    private var lastBossAttackTime = 0L
    
    // Анимация появления босса
    private var isBossIntroActive = false
    private var bossIntroStartTime = 0L
    private val bossIntroDuration = 2000L // 2 секунды на появление
    private var bossIntroStartY = 0f // Фиксированная начальная позиция Y
    private var bossIntroTargetY = 0f // Фиксированная конечная позиция Y
    
    // Анимация смерти босса
    private var isBossDeathActive = false
    private var bossDeathStartTime = 0L
    private val bossDeathDuration = 15000L // 15 секунд на смерть (увеличили для большего времени показа VICTORY)
    private var bossDeathPhase = BossDeathPhase.STOPPING // Фаза смерти босса
    private var bossDeathParticles = mutableListOf<BossDeathParticle>() // Частицы взрыва
    private var jetParticles = mutableListOf<JetParticle>() // Частицы реактивной струи
    private var bossVictoryTextAlpha = 0f // Прозрачность текста "ПОБЕДА!"
    private var bossDeathShake = 0f // Тряска экрана
    private var bossDeathBonus = 0 // Бонусные очки за босса
    
    // Фазы смерти босса
    enum class BossDeathPhase {
        STOPPING,    // Босс останавливается
        GLOWING,     // Босс светится
        EXPLODING,   // Босс взрывается
        VICTORY,     // Показываем текст VICTORY
        FINISHED     // Анимация завершена
    }
    
    // Класс для частиц взрыва босса
    data class BossDeathParticle(
        var x: Float,
        var y: Float,
        var velocityX: Float,
        var velocityY: Float,
        var alpha: Float = 1f,
        var scale: Float = 1f,
        var color: Int = Color.YELLOW,
        var lifeTime: Float = 0f, // Время жизни частицы
        var maxLifeTime: Float = (4f + Math.random() * 6f).toFloat(), // 4-10 секунд жизни
        var gravity: Float = 50f // Гравитация для реалистичности
    ) {
        fun update(deltaTime: Float) {
            // Применяем гравитацию
            velocityY += gravity * deltaTime
            
            // Обновляем позицию
            x += velocityX * deltaTime
            y += velocityY * deltaTime
            lifeTime += deltaTime
            
            // Плавное исчезновение в конце жизни
            val lifeProgress = lifeTime / maxLifeTime
            if (lifeProgress > 0.8f) {
                val fadeProgress = (lifeProgress - 0.8f) / 0.2f // 0.8-1.0 -> 0.0-1.0
                alpha = (1f - fadeProgress).coerceIn(0f, 1f)
            }
            
            // Медленное уменьшение размера
            scale -= 0.05f * deltaTime
            
            // Добавляем небольшое замедление для реалистичности
            velocityX *= 0.995f
            velocityY *= 0.995f
        }
        
        fun isActive(): Boolean = alpha > 0f && scale > 0f && lifeTime < maxLifeTime
    }

    // Простой класс для снарядов босса
    data class BossProjectile(
        val id: Int,
        var x: Float,
        var y: Float,
        var velocityX: Float,
        var velocityY: Float,
        var isActive: Boolean = true
    ) {
        companion object {
            const val SIZE = 32f
        }
        
        fun update(deltaTime: Float) {
            if (!isActive) return
            x += velocityX * deltaTime
            y += velocityY * deltaTime
        }
        
        fun getBounds(): RectF {
            return RectF(x, y, x + SIZE, y + SIZE)
        }
    }
    
    // Класс для данных бомбы
    data class BombData(
        val row: Int,
        val col: Int,
        val activationTime: Long,
        val explosionTime: Long,
        var isActive: Boolean = true
    )
    
    // Класс для частиц взрыва бомбы
    data class BombExplosionParticle(
        var x: Float,
        var y: Float,
        var velocityX: Float,
        var velocityY: Float,
        var alpha: Float = 1f,
        var scale: Float = 1f,
        var color: Int = Color.rgb(255, 165, 0), // Оранжевый цвет
        var lifeTime: Float = 0f,
        var maxLifeTime: Float = (1.5f + Math.random() * 1.5f).toFloat(), // 1.5-3 секунды жизни
        var gravity: Float = 30f // Гравитация для реалистичности
    ) {
        fun update(deltaTime: Float) {
            // Применяем гравитацию
            velocityY += gravity * deltaTime
            
            // Обновляем позицию
            x += velocityX * deltaTime
            y += velocityY * deltaTime
            lifeTime += deltaTime
            
            // Плавное исчезновение в конце жизни
            val lifeProgress = lifeTime / maxLifeTime
            if (lifeProgress > 0.7f) {
                val fadeProgress = (lifeProgress - 0.7f) / 0.3f // 0.7-1.0 -> 0.0-1.0
                alpha = (1f - fadeProgress).coerceIn(0f, 1f)
            }
            
            // Медленное уменьшение размера
            scale -= 0.1f * deltaTime
            
            // Добавляем небольшое замедление для реалистичности
            velocityX *= 0.99f
            velocityY *= 0.99f
        }
        
        fun isActive(): Boolean = alpha > 0f && scale > 0f && lifeTime < maxLifeTime
    }
    // Добавляем переменные для интро уровня
    private var showLevelIntro = false
    private var levelIntroTime = 0L
    private val levelIntroDuration = 2000L // 2 секунды
    private val showDebugHitboxes = false // Отключить отображение хитбоксов

    // 1. Переменные для анимации шторки
    private var curtainProgress = 0f // 0..1
    private var isCurtainActive = false
    private val curtainDuration = 1000L // 1 секунда
    private var isCurtainScheduled = false // Шторка запланирована к запуску
    private var isLevelTransitionStarted = false // Переход на следующий уровень уже начался
    // Убрали оверрайд длительности шторки — шторка всегда идёт стандартное время
    private var curtainStartTime = 0L
    private val curtainPaint = Paint().apply {
        color = Color.BLACK
        style = Paint.Style.FILL
    }

    // 1. Переменные для анимации шторки смерти
    private var isDeathCurtainActive = false
    private var deathCurtainProgress = 0f
    private var deathCurtainStartTime = 0L
    private val deathCurtainDuration = 1000L // 1 секунда
    private var isBlackScreenActive = false // Флаг для черного экрана
    private var blackScreenStartTime = 0L // Время начала черного экрана
    private val blackScreenDuration = 500L // 500мс черного экрана

    // Переменная minReachedRow удалена - очки теперь начисляются за платформы

    private var isDeathAnimationActive = false // Флаг анимации смерти (вращение)
    private var deathAnimationStartTime = 0L
    private val deathAnimationDuration = 1500L // 1.5 секунды
    private var isPlayerVisible = false // 🎮 НОВАЯ ПЕРЕМЕННАЯ: контроль видимости игрока (изначально скрыт до инициализации)

    // --- Переменные для стартовой анимации ---
    private var isStartCurtainActive = false
    private var startCurtainProgress = 0f
    private val startCurtainDuration = 1000L // 1 секунда
    private var startCurtainStartTime = 0L
    private var isStartIntroActive = false
    private var startIntroTime = 0L
    private val startIntroDuration = 2000L // 2 секунды
    private var startSoundPlayed = false

    private var mediaPlayer: MediaPlayer? = null

    private var jumpPlayer: MediaPlayer? = null
    private var jumpLongPlayer: MediaPlayer? = null // Плеер для звука длинного прыжка
    private var deadPlayer: MediaPlayer? = null

    private var isDeadSoundPlayed = false

    private var enemySpawnPlayer: MediaPlayer? = null
    private var gameSoundPool: SoundPool? = null // Пул звуков для игры
    private var stickerSoundId: Int = 0 // ID обычного звука стикера
    private var bioStickerSoundId: Int = 0 // ID звука BIO стикера
    private var bonusStickerSoundId: Int = 0 // ID звука BONUS стикера
    private var fruitStickerSoundId: Int = 0 // ID звука FRUIT стикера
    private var weedStickerSoundId: Int = 0 // ID звука WEED стикера
    private var flyStickerSoundId: Int = 0 // ID звука FLY стикера
    private var speedStickerSoundId: Int = 0 // ID звука SPEED стикера
    private var lifeStickerSoundId: Int = 0 // ID звука LIFE стикера
    private var catStickerSoundId: Int = 0 // ID звука CAT стикера
    private var cashStickerSoundId: Int = 0 // ID звука CASH стикера
    private var luckStickerSoundId: Int = 0 // ID звука LUCK стикера
    private var diceStickerSoundId: Int = 0 // ID звука DICE стикера
    private var jumpSoundId: Int = 0 // ID звука прыжка
    private var jumpLongSoundId: Int = 0 // ID звука длинного прыжка
    private var scoreSoundId: Int = 0 // ID звука очков
    private var enemySoundId: Int = 0 // ID звука врага
    private var deadSoundId: Int = 0 // ID звука смерти
    private var bossBoomSoundId: Int = 0 // ID звука взрыва босса
    private var deadBossSoundId: Int = 0 // ID звука смерти босса (длинный)
    private var hitBossSoundId: Int = 0 // ID звука попадания по боссу
    private var bossShootSoundId: Int = 0 // ID звука стрельбы босса
    private var isBossBoomSoundPlayed = false // Флаг для однократного воспроизведения звука взрыва босса
    private var pauseInSoundId: Int = 0 // ID звука входа в паузу
    private var pauseOutSoundId: Int = 0 // ID звука выхода из паузы
    private var bombActiveSoundId: Int = 0 // ID звука активации бомбы
    private var bombExplosionSoundId: Int = 0 // ID звука взрыва бомбы
    private var victorySoundId: Int = 0 // ID звука прохождения уровня
    private var victoryStreamId: Int = 0 // Текущий streamId victory для остановки
    private var victorySoundDurationMs: Long = 1000L // Длительность victory по умолчанию (для расчёта момента старта)
    private var victoryPlayer: MediaPlayer? = null // Проигрыватель VICTORY для точного завершения
    private var fireworkSoundId: Int = 0 // ID звука залпа салюта

    // --- Переменные для салюта при победе ---
    private var isVictoryFireworksActive = false
    private var fireworksEndTime = 0L
    private var fireworksNextSpawnTime = 0L
    private var fireworksLastUpdateTime = 0L
    private var fireworksBurstsPerSecond = 0f
    private var fireworksParticlesPerBurst = 0
    private val fireworksParticles = mutableListOf<FireworkParticle>()

    // Частица салюта
    private data class TrailPoint(
        var x: Float,
        var y: Float
    )
     private data class FireworkParticle(
         var x: Float,
         var y: Float,
         var vx: Float,
         var vy: Float,
         var life: Float,
         var maxLife: Float,
         var size: Float,
         var color: Int,
         var lastTrailLifeMs: Float = 0f,
         var trail: MutableList<TrailPoint> = mutableListOf()
     ) {
         fun update(dtSec: Float) {
             x += vx * dtSec
             y += vy * dtSec
             // Легкая гравитация вниз
             vy += 100f * dtSec
             val newLife = (life + dtSec * 1000f).coerceAtMost(maxLife)
             // Записываем точку шлейфа примерно каждые 30мс
             if (newLife - lastTrailLifeMs >= 30f) {
                 trail.add(TrailPoint(x, y))
                 lastTrailLifeMs = newLife
                 if (trail.size > 10) trail.removeAt(0)
             }
             life = newLife
         }
         fun alpha(): Int {
             val t = (life / maxLife).coerceIn(0f, 1f)
             // Ярче дольше: используем 1 - t^2 вместо линейного затухания
             val aFactor = (1f - t * t).coerceIn(0f, 1f)
             val a = (255f * aFactor).toInt().coerceIn(0, 255)
             return a
         }
         fun isAlive(): Boolean = life < maxLife
     }

    private fun startVictoryFireworks() {
        val now = System.currentTimeMillis()
        // Количество ЗАЛПОВ зависит от счёта; плотность залпа фиксирована (слегка ниже частота)
        val factor = (score.coerceIn(0, 5000) / 5000f).coerceIn(0f, 1f)
        fireworksBurstsPerSecond = (1.2f + 3.8f * factor) // 1.2..5.0 залпов/с (чуть ниже исходной 1.5..6.0)
        fireworksParticlesPerBurst = 60 // прежняя плотность частиц
        isVictoryFireworksActive = true
        fireworksEndTime = now + victorySoundDurationMs
        fireworksNextSpawnTime = now
        fireworksLastUpdateTime = now
        fireworksParticles.clear()
    }

    private fun stopVictoryFireworks() {
        isVictoryFireworksActive = false
        fireworksParticles.clear()
    }
    private fun playFireworkSound(playbackRate: Float = 0.8f, volume: Float = 0.8f) {
        try {
            if (gameSoundPool == null || fireworkSoundId <= 0) {
                initGameSoundPool()
            }
            if (fireworkSoundId > 0) {
                gameSoundPool?.play(fireworkSoundId, volume, volume, 1, 0, playbackRate)
            }
        } catch (_: Exception) { }
    }

    private fun spawnFireworkBurstAt(cx: Float, cy: Float) {
        val baseSpeed = 200f + Random.nextFloat() * 200f
        // Огненная палитра: красный -> оранжевый -> жёлтый
        val hueBase = when (Random.nextInt(4)) {
            0 -> Random.nextInt(0, 16)       // красные 0..15
            1 -> Random.nextInt(350, 361)    // красные 350..360
            2 -> Random.nextInt(16, 36)      // оранжевые 16..35
            else -> Random.nextInt(36, 61)   // жёлтые 36..60
        }
        repeat(fireworksParticlesPerBurst) {
            val angle = Random.nextFloat() * (Math.PI * 2).toFloat()
            val speed = baseSpeed * (0.6f + Random.nextFloat() * 0.8f)
            val vx = cos(angle) * speed
            val vy = sin(angle) * speed
            val maxLife = 700f + Random.nextFloat() * 800f // 0.7..1.5с
            val size = 6f + Random.nextFloat() * 5f // крупнее частицы
            val hue = (hueBase + Random.nextInt(-8, 9)).let { if (it < 0) it + 360 else if (it > 360) it - 360 else it }
            val color = Color.HSVToColor(floatArrayOf(hue.toFloat(), 1.0f, 1.0f)) // максимально яркие, насыщенные
            fireworksParticles.add(
                FireworkParticle(
                    x = cx,
                    y = cy,
                    vx = vx,
                    vy = vy,
                    life = 0f,
                    maxLife = maxLife,
                    size = size,
                    color = color
                )
            )
        }
        // Ограничим общий пул частиц для производительности
        if (fireworksParticles.size > 900) {
            fireworksParticles.subList(0, fireworksParticles.size - 900).clear()
        }
    }

    private fun spawnFireworkBurst() {
        // Играем звук залпа с пониженной громкостью и тоном
        playFireworkSound(playbackRate = 0.8f, volume = 0.8f)
        // Позиция залпа
        val cx = (leftOffset + cellSize / 2f) + Random.nextFloat() * (cols * cellSize - cellSize)
        val cy = (height * 0.2f + Random.nextFloat() * (height * 0.6f)).toFloat()
        // Основной залп
        spawnFireworkBurstAt(cx, cy)
        // Вероятность двойного залпа (в том же месте) через короткую задержку
        if (Random.nextFloat() < 0.3f) {
            val secondDelay = Random.nextInt(60, 141).toLong() // 60..140 мс
            postDelayed({
                playFireworkSound(playbackRate = 0.78f, volume = 0.8f)
                spawnFireworkBurstAt(cx, cy)
            }, secondDelay)
        }
    }

    private fun updateVictoryFireworks() {
        if (!isVictoryFireworksActive) return
        val now = System.currentTimeMillis()
        val dtSec = ((now - fireworksLastUpdateTime).coerceAtMost(100L)).toFloat() / 1000f
        fireworksLastUpdateTime = now
        // Спавним залпы до конца проигрывания VICTORY
        if (now <= fireworksEndTime) {
            val intervalMs = (1000f / fireworksBurstsPerSecond).toLong().coerceAtLeast(80L)
            while (now >= fireworksNextSpawnTime) {
                spawnFireworkBurst()
                // Небольшой естественный джиттер интервалов (±20% от базового интервала, минимум ±10мс)
                val jitter = (intervalMs * 0.2f).toLong().coerceAtLeast(10L)
                val offset = Random.nextInt((-jitter).toInt(), (jitter + 1).toInt()).toLong()
                fireworksNextSpawnTime += intervalMs + offset
            }
        }
        // Обновляем частицы
        fireworksParticles.forEach { it.update(dtSec) }
        fireworksParticles.removeAll { !it.isAlive() }
        // Если звук закончился и частиц больше нет — завершаем эффект
        if (now > fireworksEndTime && fireworksParticles.isEmpty()) {
            isVictoryFireworksActive = false
        }
    }

    private fun drawVictoryFireworks(canvas: Canvas) {
        if (!isVictoryFireworksActive && fireworksParticles.isEmpty()) return
        val corePaint = Paint(Paint.ANTI_ALIAS_FLAG)
        val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
        }
        val centerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
        }
        fireworksParticles.forEach { fp ->
            val a = fp.alpha()
            // Шлейф: рисуем от старых к новым точкам с уменьшением размера и альфы
            if (fp.trail.isNotEmpty()) {
                val n = fp.trail.size
                fp.trail.forEachIndexed { index, tp ->
                    val k = (index + 1f) / n
                    val trailAlpha = (a * k * 0.5f).toInt().coerceIn(0, 255)
                    // Мягкий шлейф со свечением
                    glowPaint.color = fp.color
                    glowPaint.alpha = trailAlpha
                    glowPaint.maskFilter = BlurMaskFilter(fp.size * (1.1f + 0.6f * k), BlurMaskFilter.Blur.NORMAL)
                    canvas.drawCircle(tp.x, tp.y, fp.size * (1.0f + 0.6f * k), glowPaint)

                    corePaint.color = fp.color
                    corePaint.alpha = (trailAlpha * 0.9f).toInt().coerceIn(0, 255)
                    corePaint.maskFilter = null
                    canvas.drawCircle(tp.x, tp.y, fp.size * (0.6f * k), corePaint)
                }
            }
            // Мягкое внешнее свечение тёплого оттенка
            glowPaint.color = fp.color
            glowPaint.alpha = (a * 0.5f).toInt().coerceIn(0, 255)
            glowPaint.maskFilter = BlurMaskFilter(fp.size * 1.4f, BlurMaskFilter.Blur.NORMAL)
            canvas.drawCircle(fp.x, fp.y, fp.size * 1.8f, glowPaint)

            // Основной яркий цветной диск
            corePaint.color = fp.color
            corePaint.alpha = a
            corePaint.maskFilter = null
            canvas.drawCircle(fp.x, fp.y, fp.size, corePaint)

            // Сверхяркое белое ядро
            centerPaint.alpha = (a * 0.9f).toInt().coerceIn(0, 255)
            canvas.drawCircle(fp.x, fp.y, fp.size * 0.45f, centerPaint)
        }
    }
    private var justRespawned = false // Флаг для контроля применения замедления после респауна
    private var respawnProtectionFrames = 0 // Защита от мгновенной смерти после респауна
    private val respawnProtectionDuration = 30 // 30 кадров защиты (0.5 секунды при 60 FPS)
    private var customTypeface: Typeface? = null // Русский шрифт
    private var customTypefaceEn: Typeface? = null // Английский шрифт
    private lateinit var localizationManager: LocalizationManager
    // --- Переменные для иконок стикеров ---
    private lateinit var stickerScoreIcon: Bitmap
    private lateinit var stickerLifeIcon: Bitmap  
    private lateinit var stickerSpeedUpIcon: Bitmap
    private lateinit var stickerWeedIcon: Bitmap
    private lateinit var stickerPenaltyIcon: Bitmap
    private lateinit var stickerDeathIcon: Bitmap
    private lateinit var stickerJumpIcon: Bitmap
    private lateinit var stickerFlyIcon: Bitmap
    private lateinit var stickerBioIcon: Bitmap
    private lateinit var stickerZoomIcon: Bitmap
    private lateinit var stickerBombIcon: Bitmap
    private lateinit var stickerFruitIcon: Bitmap
    private lateinit var stickerCatIcon: Bitmap
    private lateinit var stickerCashIcon: Bitmap
    private lateinit var stickerLuckIcon1: Bitmap
    private lateinit var stickerLuckIcon2: Bitmap
    private lateinit var stickerPsiloIcon: Bitmap
    private lateinit var stickerAlcoIcon: Bitmap
    private lateinit var stickerDiceIcon: Bitmap
    // Кешируем часто используемые объекты для отрисовки
    private val tmpRect = RectF()
    private val stageEndPaint: Paint by lazy {
        Paint().apply {
            color = Color.BLACK
            textSize = cellSize * 0.22f
            textAlign = Paint.Align.CENTER
            isFakeBoldText = true
            typeface = customTypefaceEn
        }
    }
    private var stageEndOverlayBitmap: Bitmap? = null
    private var stageEndOverlayCols: Int = -1
    private var stageEndOverlayCellSize: Float = -1f

    private lateinit var stickerFruitIcons: Array<Bitmap> // Массив иконок фруктов
    private var fruitIconIndex = 0 // Текущий индекс иконки фрукта
    private lateinit var stickerDeathIcons: Array<Bitmap> // Массив иконок смерти
    private var deathIconIndex = 0 // Текущий индекс иконки смерти
    private var luckIconIndex = 0 // Текущий индекс иконки удачи

    // --- Переменные для экрана GAME OVER ---
    private var isGameOverScreenActive = false
    private var gameOverStartTime = 0L
    private var gameOverPlayer: MediaPlayer? = null
    private var gameOverSoundPlayed = false

    // --- Переменные для системы стикеров ---
    private val stickerPaint = Paint().apply {
        textAlign = Paint.Align.CENTER
        isAntiAlias = true
        isFakeBoldText = true
    }
    private var activeStickerEffects = mutableListOf<ActiveStickerEffect>()
    
    // Класс для активных эффектов стикеров
    private data class ActiveStickerEffect(
        val speedMultiplier: Float,
        val endTime: Long
    )
    // --- Переменные для эффекта WEED (новый overlay-подход) ---
    private var isWeedModeActive = false // Флаг активного эффекта травы
    private var isLandingFromFly = false // Флаг приземления из FLY режима
    private var weedStartTime = 0L // Время начала эффекта
    private var weedDuration = 0L // Длительность эффекта (определяется длительностью музыки)
    private var weedOverlayBitmap: Bitmap? = null // WEED фон как оверлей
    private var weedOverlayAlpha = 0f // Прозрачность WEED оверлея (0..1)
    private var weedMaxAlpha = 0.2f // Максимальная прозрачность WEED (20% - полупрозрачный)
    private var isWeedFadingIn = false // Флаг плавного появления
    private var isWeedFadingOut = false // Флаг плавного исчезновения
    private var weedFadeStartTime = 0L // Время начала fade-эффекта
    private val weedFadeInDuration = 1000L // Длительность fade-in (1 секунда)
    private val weedFadeOutDuration = 3000L // Длительность fade-out (3 секунды)
    private val weedRotationDuration = 13000L // Длительность вращения (12 секунд)
    private var weedSoundPlayer: MediaPlayer? = null // Плеер для звука травы
    // --- Переменные для эффекта BIO стикера ---
    private var isBioEffectActive = false // Флаг активного эффекта BIO
    private var bioEffectStartTime = 0L // Время начала эффекта
    private var bioEffectDuration = 2000L // Длительность эффекта (2 секунды)
    private var bioParticles = mutableListOf<BioParticle>() // Список частиц зеленого пара
    private val maxBioParticles = 50 // Максимальное количество частиц
    private var bioParticleSpawnTimer = 0L // Таймер для создания новых частиц
    // Класс для частиц зеленого пара
    private data class BioParticle(
        var x: Float,
        var y: Float,
        var vx: Float, // Скорость по X
        var vy: Float, // Скорость по Y
        var alpha: Float, // Прозрачность
        var size: Float, // Размер частицы
        var life: Float, // Время жизни
        var maxLife: Float // Максимальное время жизни
    ) {
        fun update(deltaTime: Float) {
            x += vx * deltaTime
            y += vy * deltaTime
            life -= deltaTime * 1000f // Уменьшаем время жизни в миллисекундах
            alpha = (life / maxLife).coerceIn(0f, 1f) // Прозрачность зависит от оставшегося времени жизни
            size *= 0.99f // Постепенно уменьшаем размер
        }
        
        fun isDead(): Boolean = life <= 0f
    }
    
    // Старые Dissolve переменные больше не используются
    
    // --- Переменные для вращения WEED фона ---
    private var weedRotationAngle = 0f // Текущий угол поворота WEED фона
    private val weedRotationSpeed = 10f // Скорость вращения (градусов в секунду)

    // --- Переменные для системы фонов ---
    private var currentBackgroundBitmap: Bitmap? = null
    private var nextBackgroundBitmap: Bitmap? = null
    private var backgroundOffsetY: Float = 0f
    private var backgroundScrollSpeed = 0.3f // Параллакс-скорость (загружается из настроек)
    private var useStaticBackgrounds = false // Использовать PNG файлы вместо генерируемых
    
    // Переменные для плавного перехода фонов
    private var isBackgroundTransition = false
    private var transitionStartTime = 0L
    private val transitionDuration = 2000L // 2 секунды на переход
    private var transitionAlpha = 0f // 0..1, прозрачность нового фона
    
    enum class BackgroundType {
		EARTH_SURFACE,  // земная поверхность с высоты птичьего полета
		EARTH_SURFACE2, // земная поверхность 2
		EARTH_SURFACE3, // земная поверхность 3
		EARTH_SURFACE4, // земная поверхность 4
		CLOUDS,         // облака
		CLOUDS2,        // облака 2
		CLOUDS3,        // облака 3
		CLOUDS4,        // облака 4
		SPACE,          // космос 1
		SPACE2,         // космос 2
		SPACE3,         // космос 3
		SPACE4,         // космос 4
		WEED            // эффект травы
    }
    
    // Логика определения фона по уровню
    private fun getBackgroundForLevel(level: Int): BackgroundType {
        return when (level) {
			1 -> BackgroundType.EARTH_SURFACE   // Уровень 1: background_earth.png
			2 -> BackgroundType.EARTH_SURFACE2  // Уровень 2: background_earth2.png
			3 -> BackgroundType.EARTH_SURFACE3  // Уровень 3: background_earth3.png
			4 -> BackgroundType.EARTH_SURFACE4  // Уровень 4: background_earth4.png
			5 -> BackgroundType.CLOUDS          // Уровень 5: background_clouds.png
			6 -> BackgroundType.CLOUDS2         // Уровень 6: background_clouds2.png
			7 -> BackgroundType.CLOUDS3         // Уровень 7: background_clouds3.png
			8 -> BackgroundType.CLOUDS4         // Уровень 8: background_clouds4.png
			9 -> BackgroundType.SPACE           // Уровень 9: background_space.png
			10 -> BackgroundType.SPACE2         // Уровень 10: background_space2.png
			11 -> BackgroundType.SPACE3         // Уровень 11: background_space3.png
			12 -> BackgroundType.SPACE4         // Уровень 12: background_space4.png
            else -> {
				// Уровень 13+ - циклично чередуем все фоны
				val backgrounds = listOf(
					BackgroundType.EARTH_SURFACE,
					BackgroundType.EARTH_SURFACE2,
					BackgroundType.EARTH_SURFACE3,
					BackgroundType.EARTH_SURFACE4,
					BackgroundType.CLOUDS,
					BackgroundType.CLOUDS2,
					BackgroundType.CLOUDS3,
					BackgroundType.CLOUDS4,
					BackgroundType.SPACE,
					BackgroundType.SPACE2,
					BackgroundType.SPACE3,
					BackgroundType.SPACE4
				)
                backgrounds[(level - 1) % backgrounds.size]
            }
        }
    }
    
    /**
     * Создает фон в зависимости от типа (статический или процедурный)
     */
    private fun createBackground(type: BackgroundType): Bitmap {
        if (width <= 0 || height <= 0) {
            // Fallback для случая, когда размеры еще не определены
            android.util.Log.w("GameView", "createBackground: неправильные размеры width=$width, height=$height")
            return Bitmap.createBitmap(100, 100, Bitmap.Config.RGB_565)
        }
        

        
        return if (useStaticBackgrounds) {

            loadStaticBackground(type)
        } else {

            when (type) {
                BackgroundType.WEED -> {
                    // ИСПРАВЛЕНИЕ: WEED фон должен быть КВАДРАТНЫМ для вращения
                    val size = maxOf(width, height) // Квадрат по большей стороне экрана
                    createWeedBackground(size, size)
                }
                else -> {
                    // Для остальных фонов - обычная логика скроллинга
                    val bgHeight = height * 2 // Высота фона для зацикливания
					when (type) {
						BackgroundType.EARTH_SURFACE -> createEarthSurfaceBackground(width, bgHeight)
						BackgroundType.EARTH_SURFACE2 -> createEarthSurfaceBackground(width, bgHeight)
						BackgroundType.EARTH_SURFACE3 -> createEarthSurfaceBackground(width, bgHeight)
						BackgroundType.EARTH_SURFACE4 -> createEarthSurfaceBackground(width, bgHeight)
						BackgroundType.CLOUDS -> createCloudsBackground(width, bgHeight)
						BackgroundType.CLOUDS2 -> createCloudsBackground(width, bgHeight)
						BackgroundType.CLOUDS3 -> createCloudsBackground(width, bgHeight)
						BackgroundType.CLOUDS4 -> createCloudsBackground(width, bgHeight)
						BackgroundType.SPACE -> createSpaceBackground(width, bgHeight)
						BackgroundType.SPACE2 -> createSpace2Background(width, bgHeight)
						BackgroundType.SPACE3 -> createSpace2Background(width, bgHeight)
						BackgroundType.SPACE4 -> createSpace2Background(width, bgHeight)
						else -> createEarthSurfaceBackground(width, bgHeight) // Fallback
					}
                }
            }
        }
    }
    
    /**
     * Загружает статический фон из ресурсов PNG
     */
    private fun loadStaticBackground(type: BackgroundType): Bitmap {
        val resourceId = when (type) {
			BackgroundType.EARTH_SURFACE -> R.drawable.background_earth
			BackgroundType.EARTH_SURFACE2 -> R.drawable.background_earth2
			BackgroundType.EARTH_SURFACE3 -> R.drawable.background_earth3
			BackgroundType.EARTH_SURFACE4 -> R.drawable.background_earth4
			BackgroundType.CLOUDS -> R.drawable.background_clouds
			BackgroundType.CLOUDS2 -> R.drawable.background_clouds2
			BackgroundType.CLOUDS3 -> R.drawable.background_clouds3
			BackgroundType.CLOUDS4 -> R.drawable.background_clouds4
			BackgroundType.SPACE -> R.drawable.background_space
			BackgroundType.SPACE2 -> R.drawable.background_space2
			BackgroundType.SPACE3 -> R.drawable.background_space3
			BackgroundType.SPACE4 -> R.drawable.background_space4
			BackgroundType.WEED -> R.drawable.background_weed
        }
        

        
        return try {
            val originalBitmap = BitmapFactory.decodeResource(resources, resourceId)

            
            // ИСПРАВЛЕНИЕ: Разная логика для WEED фона и обычных фонов
            if (type == BackgroundType.WEED) {
                // Для WEED фона - просто возвращаем оригинал (квадратный 1000x1000)
                // Масштабирование будет происходить при отрисовке

                originalBitmap
            } else {
                // Для обычных фонов - старая логика скроллинга
                android.util.Log.d("GameView", "📏 Экран: ${width}x${height}, нужно: ${width}x${height * 2}")
                android.util.Log.d("GameView", "📏 PNG: ${originalBitmap.width}x${originalBitmap.height}")
                
                // Умное масштабирование с сохранением пропорций
                val needsResizing = originalBitmap.width != width || originalBitmap.height < height * 2
                
                if (needsResizing) {
                    android.util.Log.d("GameView", "🔄 Умное масштабирование с сохранением пропорций")
                    
                    // Вычисляем коэффициенты масштабирования для ширины и высоты
                    val scaleX = width.toFloat() / originalBitmap.width.toFloat()
                    val scaleY = (height * 2).toFloat() / originalBitmap.height.toFloat()
                    
                    // Используем меньший коэффициент для сохранения пропорций
                    val scale = minOf(scaleX, scaleY)
                    
                    val scaledWidth = (originalBitmap.width * scale).toInt()
                    val scaledHeight = (originalBitmap.height * scale).toInt()
                    
                    android.util.Log.d("GameView", "📐 Масштабируем: ${originalBitmap.width}x${originalBitmap.height} -> ${scaledWidth}x${scaledHeight} (scale=$scale)")
                    
                    // Создаем масштабированную версию изображения
                    val scaledBitmap = Bitmap.createScaledBitmap(originalBitmap, scaledWidth, scaledHeight, true)
                    
                    // Если нужно - создаем финальный bitmap нужного размера с повторением
                    if (scaledWidth < width || scaledHeight < height * 2) {
                        android.util.Log.d("GameView", "🔁 Создаем мозаику для заполнения экрана")
                        val finalBitmap = createTiledBackground(scaledBitmap, width, height * 2)
                        scaledBitmap.recycle()
                        originalBitmap.recycle()
                        finalBitmap
                    } else {
                        originalBitmap.recycle()
                        scaledBitmap
                    }
                } else {
                    android.util.Log.d("GameView", "✅ PNG имеет правильный размер - изменения не нужны")
                    originalBitmap
                }
            }
        } catch (e: Exception) {
            android.util.Log.e("GameView", "❌ ОШИБКА загрузки PNG фона $resourceId: ${e.message}")
            // Fallback на процедурный фон
            return when (type) {
                BackgroundType.WEED -> {
                    // Для WEED - квадратный фон
                    val size = maxOf(width, height)
                    createWeedBackground(size, size)
                }
                else -> {
                    // Для остальных - обычная логика скроллинга
                    val bgHeight = height * 2
					when (type) {
						BackgroundType.EARTH_SURFACE -> createEarthSurfaceBackground(width, bgHeight)
						BackgroundType.EARTH_SURFACE2 -> createEarthSurfaceBackground(width, bgHeight)
						BackgroundType.EARTH_SURFACE3 -> createEarthSurfaceBackground(width, bgHeight)
						BackgroundType.EARTH_SURFACE4 -> createEarthSurfaceBackground(width, bgHeight)
						BackgroundType.CLOUDS -> createCloudsBackground(width, bgHeight)
						BackgroundType.CLOUDS2 -> createCloudsBackground(width, bgHeight)
						BackgroundType.CLOUDS3 -> createCloudsBackground(width, bgHeight)
						BackgroundType.CLOUDS4 -> createCloudsBackground(width, bgHeight)
						BackgroundType.SPACE -> createSpaceBackground(width, bgHeight)
						BackgroundType.SPACE2 -> createSpace2Background(width, bgHeight)
						BackgroundType.SPACE3 -> createSpace2Background(width, bgHeight)
						BackgroundType.SPACE4 -> createSpace2Background(width, bgHeight)
						else -> createEarthSurfaceBackground(width, bgHeight)
					}
                }
            }
        }
    }
    
    /**
     * Создает мозаичный фон из исходного изображения БЕЗ обрезания тайлов
     */
    private fun createTiledBackground(sourceBitmap: Bitmap, targetWidth: Int, targetHeight: Int): Bitmap {
        val sourceWidth = sourceBitmap.width
        val sourceHeight = sourceBitmap.height
        
        // ИСПРАВЛЕНИЕ: Мозаика только по высоте, ширина = ширина экрана
        val tilesY = (targetHeight / sourceHeight.toFloat()).toInt() + 2 // +2 для запаса по высоте
        val actualWidth = targetWidth // Ширина точно по экрану
        val actualHeight = tilesY * sourceHeight // Высота = количество тайлов * высота тайла
        
        android.util.Log.d("GameView", "🔧 Создаем мозаику: 1x${tilesY} тайлов, размер: ${actualWidth}x${actualHeight}")
        
        val finalBitmap = Bitmap.createBitmap(actualWidth, actualHeight, Bitmap.Config.RGB_565)
        val canvas = Canvas(finalBitmap)
        
        // Масштабируем исходное изображение по ширине экрана
        val scaledSourceWidth = targetWidth.toFloat()
        val scaledSourceHeight = (sourceHeight * targetWidth / sourceWidth).toFloat()
        
        // Создаем масштабированную версию исходного изображения
        val scaledSourceBitmap = Bitmap.createScaledBitmap(sourceBitmap, targetWidth, scaledSourceHeight.toInt(), true)
        
        // Заполняем пространство ПОЛНЫМИ тайлами только по высоте
        for (tileY in 0 until tilesY) {
            val y = tileY * scaledSourceHeight
            
            // Рисуем ПОЛНЫЙ тайл по ширине экрана
            val dstRect = android.graphics.RectF(0f, y, scaledSourceWidth, y + scaledSourceHeight)
            canvas.drawBitmap(scaledSourceBitmap, null, dstRect, null)
        }
        
        // Освобождаем временный bitmap
        scaledSourceBitmap.recycle()
        
        android.util.Log.d("GameView", "✅ Мозаичный фон создан: ${actualWidth}x${actualHeight} (вместо ${targetWidth}x${targetHeight})")
        return finalBitmap
    }

    /**
     * Создает фон "земная поверхность с высоты птичьего полета" (приглушенный)
     */
    private fun createEarthSurfaceBackground(w: Int, h: Int): Bitmap {
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.RGB_565)
        val canvas = Canvas(bitmap)
        
        // Приглушенный земной градиент
        val skyPaint = Paint().apply {
            shader = LinearGradient(
                0f, 0f, 0f, h.toFloat(),
                Color.parseColor("#1a2f1a"), // Темно-зеленый
                Color.parseColor("#2d4a2d"), // Зеленый потемнее
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), skyPaint)
        
        // Добавляем едва заметные "поля" - очень темные
        val fieldPaint = Paint().apply { 
            color = Color.parseColor("#2a2a20")
            alpha = 30 // Очень слабые
        }
        
        repeat(8) { // Меньше элементов
            val rectW = (w * 0.15f + Math.random() * w * 0.4f).toFloat()
            val rectH = (30 + Math.random() * 60).toFloat()
            val x = (Math.random() * (w - rectW)).toFloat()
            val y = (Math.random() * h).toFloat()
            canvas.drawRect(x, y, x + rectW, y + rectH, fieldPaint)
        }
        
        return bitmap
    }
    
    /**
     * Создает фон "облака" (приглушенный)
     */
    private fun createCloudsBackground(w: Int, h: Int): Bitmap {
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.RGB_565)
        val canvas = Canvas(bitmap)
        
        // Приглушенный небесный градиент
        val skyPaint = Paint().apply {
            shader = LinearGradient(
                0f, 0f, 0f, h.toFloat(),
                Color.parseColor("#1a1a2f"), // Темно-синий
                Color.parseColor("#2a2a4a"), // Синий потемнее
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), skyPaint)
        
        // Рисуем приглушенные облака
        val cloudPaint = Paint().apply {
            color = Color.parseColor("#3a3a45")
            alpha = 80 // Более заметные облака
        }
        
        repeat(6) { // Меньше облаков
            val cloudSize = (60 + Math.random() * 80).toFloat()
            val x = (Math.random() * w).toFloat()
            val y = (Math.random() * h).toFloat()
            
            // Рисуем облако как несколько кругов
            canvas.drawCircle(x, y, cloudSize, cloudPaint)
            canvas.drawCircle(x + cloudSize * 0.7f, y, cloudSize * 0.8f, cloudPaint)
            canvas.drawCircle(x - cloudSize * 0.5f, y, cloudSize * 0.6f, cloudPaint)
        }
        
        return bitmap
    }
    
    /**
     * Создает фон "звездное небо" (приглушенный)
     */
    private fun createSpaceBackground(w: Int, h: Int): Bitmap {
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.RGB_565)
        val canvas = Canvas(bitmap)
        
        // Приглушенный космический градиент
        val spacePaint = Paint().apply {
            shader = LinearGradient(
                0f, 0f, 0f, h.toFloat(),
                Color.parseColor("#0f0f18"), // Темно-фиолетовый
                Color.parseColor("#1a1a2a"), // Темно-синий
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), spacePaint)
        
        // Рисуем приглушенные звезды
        val starPaint = Paint()
        repeat(150) { // Больше звезд
            val brightness = (40 + Math.random() * 80).toInt() // Ярче
            starPaint.color = Color.argb(255, brightness, brightness, brightness)
            
            val x = (Math.random() * w).toFloat()
            val y = (Math.random() * h).toFloat()
            val size = (1 + Math.random() * 3).toFloat() // Больше размер
            
            canvas.drawCircle(x, y, size, starPaint)
        }
        
        // Добавляем несколько более ярких звезд
        starPaint.color = Color.parseColor("#999999") // Светло-серые
        repeat(20) { // Больше ярких звезд
            val x = (Math.random() * w).toFloat()
            val y = (Math.random() * h).toFloat()
            canvas.drawCircle(x, y, 3f, starPaint) // Больше размер
        }
        
        return bitmap
    }
    
    /**
     * Создает второй космический фон (альтернативный дизайн)
     */
    private fun createSpace2Background(w: Int, h: Int): Bitmap {
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.RGB_565)
        val canvas = Canvas(bitmap)
        
        // Более яркий космический градиент (фиолетово-синий)
        val spacePaint = Paint().apply {
            shader = LinearGradient(
                0f, 0f, 0f, h.toFloat(),
                Color.parseColor("#1a0f2e"), // Темно-фиолетовый
                Color.parseColor("#2a1a4a"), // Фиолетово-синий
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), spacePaint)
        
        // Рисуем больше и ярче звезд
        val starPaint = Paint()
        repeat(200) { // Больше звезд чем в первом космосе
            val brightness = (60 + Math.random() * 100).toInt() // Ярче
            starPaint.color = Color.argb(255, brightness, brightness, brightness + 20) // Слегка голубоватые
            
            val x = (Math.random() * w).toFloat()
            val y = (Math.random() * h).toFloat()
            val size = (1 + Math.random() * 4).toFloat() // Больше размер
            
            canvas.drawCircle(x, y, size, starPaint)
        }
        
        // Добавляем крупные яркие звезды
        starPaint.color = Color.parseColor("#CCCCFF") // Голубовато-белые
        repeat(15) {
            val x = (Math.random() * w).toFloat()
            val y = (Math.random() * h).toFloat()
            canvas.drawCircle(x, y, 5f, starPaint) // Крупные звезды
        }
        
        // Добавляем несколько "туманностей" (размытые пятна)
        val nebulaPaint = Paint().apply {
            color = Color.parseColor("#4a2a6a")
            alpha = 60
        }
        repeat(3) {
            val x = (Math.random() * w).toFloat()
            val y = (Math.random() * h).toFloat()
            val size = (80 + Math.random() * 120).toFloat()
            canvas.drawCircle(x, y, size, nebulaPaint)
        }
        
        return bitmap
    }
    /**
     * Создает фон "эффект травы" (зеленоватый психоделический)
     */
    private fun createWeedBackground(w: Int, h: Int): Bitmap {
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        
        // Создаем радиальный психоделический фон от центра
        val centerX = w / 2f
        val centerY = h / 2f
        val maxRadius = sqrt((centerX * centerX + centerY * centerY).toDouble()).toFloat()
        
        // Основной радиальный градиент
        val radialPaint = Paint().apply {
            shader = RadialGradient(
                centerX, centerY, maxRadius,
                intArrayOf(
                    Color.parseColor("#0a1a0a"), // Очень темно-зеленый в центре
                    Color.parseColor("#1a4a1a"), // Зеленый
                    Color.parseColor("#2a6a2a"), // Светло-зеленый
                    Color.parseColor("#0f3f0f")  // Темно-зеленый по краям
                ),
                floatArrayOf(0f, 0.3f, 0.7f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), radialPaint)
        
        // Добавляем концентрические круги для гипнотического эффекта
        val ringPaint = Paint().apply {
            style = Paint.Style.STROKE
            strokeWidth = 3f
            alpha = 60
        }
        
        for (i in 1..12) {
            val radius = (i * maxRadius / 12f)
            val hue = (120f + i * 15f) % 360f // Оттенки зеленого
            ringPaint.color = Color.HSVToColor(floatArrayOf(hue, 0.7f, 0.6f))
            canvas.drawCircle(centerX, centerY, radius, ringPaint)
        }
        
        // Добавляем спиральные узоры
        val spiralPaint = Paint().apply {
            style = Paint.Style.STROKE
            strokeWidth = 2f
            alpha = 80
        }
        
        for (spiral in 0..2) {
            val spiralPath = Path()
            val spiralOffset = spiral * 120f // Смещение для каждой спирали
            var isFirst = true
            
            for (angle in 0..720 step 5) {
                val radians = Math.toRadians((angle + spiralOffset).toDouble())
                val r = (angle / 720f) * maxRadius * 0.7f
                val x = centerX + (r * cos(radians)).toFloat()
                val y = centerY + (r * sin(radians)).toFloat()
                
                if (isFirst) {
                    spiralPath.moveTo(x, y)
                    isFirst = false
                } else {
                    spiralPath.lineTo(x, y)
                }
            }
            
            spiralPaint.color = Color.parseColor("#4a8a4a")
            canvas.drawPath(spiralPath, spiralPaint)
        }
        
        // Добавляем "дымку" - полупрозрачные разноцветные круги
        val smokePaint = Paint()
        val colors = arrayOf(
            Color.parseColor("#2a8a2a"), // Ярко-зеленый
            Color.parseColor("#3a7a3a"), // Зеленый
            Color.parseColor("#4a6a4a"), // Тусклый зеленый
            Color.parseColor("#5a5a2a"), // Желто-зеленый
        )
        
        repeat(20) {
            val x = (Math.random() * w).toFloat()
            val y = (Math.random() * h).toFloat()
            val size = (40 + Math.random() * 120).toFloat()
            val colorIndex = (Math.random() * colors.size).toInt()
            
            smokePaint.apply {
                color = colors[colorIndex]
                alpha = (60 + Math.random() * 80).toInt()
            }
            canvas.drawCircle(x, y, size, smokePaint)
        }
        
        // Добавляем звездочки/искры для магического эффекта
        val sparkPaint = Paint().apply {
            color = Color.parseColor("#8aff8a")
            alpha = 180
        }
        
        repeat(30) {
            val x = (Math.random() * w).toFloat()
            val y = (Math.random() * h).toFloat()
            val size = (2 + Math.random() * 6).toFloat()
            
            // Рисуем звездочку как два пересекающихся отрезка
            canvas.drawLine(x - size, y, x + size, y, sparkPaint)
            canvas.drawLine(x, y - size, x, y + size, sparkPaint)
            canvas.drawLine(x - size*0.7f, y - size*0.7f, x + size*0.7f, y + size*0.7f, sparkPaint)
            canvas.drawLine(x - size*0.7f, y + size*0.7f, x + size*0.7f, y - size*0.7f, sparkPaint)
        }
        
        return bitmap
    }

    /**
     * Проверяет и начисляет жизни за каждую тысячу очков
     */
    private fun checkScoreLifeBonus() {
        val currentThousands = score / 1000
        val lastThousands = lastLifeBonusScore / 1000
        
        if (currentThousands > lastThousands) {
            val bonusLives = currentThousands - lastThousands
            lives += bonusLives.toInt()
            lastLifeBonusScore = currentThousands * 1000
            
            android.util.Log.d("GameView", "🎉 БОНУС ЖИЗНИ! Набрано ${currentThousands * 1000} очков. Добавлено жизней: $bonusLives. Всего жизней: $lives")
            
            // Тройной звук score.wav
            playTripleScoreSound()
        }
    }
    /**
     * Воспроизводит тройной звук score.wav для бонуса жизни
     */
    private fun playTripleScoreSound() {
        try {
            // Первый звук
            val scorePlayer1 = MediaPlayer.create(context, R.raw.score)
            scorePlayer1?.apply {
                setOnCompletionListener { it.release() }
                start()
            }
            
            // Второй звук с задержкой 200мс
            handler.postDelayed({
                try {
                    val scorePlayer2 = MediaPlayer.create(context, R.raw.score)
                    scorePlayer2?.apply {
                        setOnCompletionListener { it.release() }
                        start()
                    }
                } catch (e: Exception) {
                    android.util.Log.e("GameView", "Ошибка воспроизведения второго звука score.wav: ${e.message}")
                }
            }, 200)
            
            // Третий звук с задержкой 400мс
            handler.postDelayed({
                try {
                    val scorePlayer3 = MediaPlayer.create(context, R.raw.score)
                    scorePlayer3?.apply {
                        setOnCompletionListener { it.release() }
                        start()
                    }
                } catch (e: Exception) {
                    android.util.Log.e("GameView", "Ошибка воспроизведения третьего звука score.wav: ${e.message}")
                }
            }, 400)
            
        } catch (e: Exception) {
            android.util.Log.e("GameView", "Ошибка воспроизведения тройного звука score.wav: ${e.message}")
        }
    }
    init {
        // Устанавливаем флаг чтобы экран не гас во время игры
        keepScreenOn = true
        
        // Загружаем настройки
        val prefs = context.getSharedPreferences(SettingsActivity.PREFS_NAME, Context.MODE_PRIVATE)
        canJumpOverGaps = prefs.getBoolean(SettingsActivity.KEY_JUMP_OVER_GAPS, false)
        useSwipeControls = prefs.getBoolean(SettingsActivity.KEY_SWIPE_CONTROLS, true) // По умолчанию включены свайпы
        useStaticBackgrounds = prefs.getBoolean(SettingsActivity.KEY_BACKGROUND_TYPE, true) // По умолчанию используем PNG фоны
        
        // Неуязвимость (секретные настройки)
        isInvulnerabilityEnabled = prefs.getBoolean(DeveloperActivity.KEY_INVULNERABILITY, false)
        
        android.util.Log.d("GameView", "🔧 НАСТРОЙКИ ЗАГРУЖЕНЫ: useSwipeControls=$useSwipeControls")
        
        // Загружаем скорость параллакса (от 0 до 100%, по умолчанию 30%)
        val parallaxPercent = prefs.getInt(SettingsActivity.KEY_PARALLAX_SPEED, 30)
        backgroundScrollSpeed = parallaxPercent / 100f

        // Загружаем скорость скролла (от 0 до 200%, по умолчанию 100%)
        val scrollSpeedPercent = prefs.getInt(SettingsActivity.KEY_SCROLL_SPEED, 100)
        baseScrollSpeed = scrollSpeedPercent / 100f
        scrollSpeed = baseScrollSpeed
        targetScrollSpeed = baseScrollSpeed

        // Сначала создаём игрока
        player = Player(0f, 0f).apply {
            // Устанавливаем начальные значения для поворота
            currentRotation = 0f
            targetRotation = 0f
            direction = Player.Direction.UP
        }

        // Затем загружаем ресурсы после создания игрока
        try {
            platformBitmap = BitmapFactory.decodeResource(resources, R.drawable.platform)
            platformBitmapRed = BitmapFactory.decodeResource(resources, R.drawable.platform_red)
            platformBitmapGreen = BitmapFactory.decodeResource(resources, R.drawable.platform_green)
            cellSize = platformBitmap.width.toFloat()
            platformBitmaps = arrayOf(platformBitmap, platformBitmapRed, platformBitmapGreen)
        } catch (e: Exception) {
            cellSize = 64f
        }

        try {
            playerBitmap = BitmapFactory.decodeResource(resources, R.drawable.player_arrow)
            playerWalkBitmap1 = BitmapFactory.decodeResource(resources, R.drawable.player_arrow_walk1)
            playerWalkBitmap2 = BitmapFactory.decodeResource(resources, R.drawable.player_arrow_walk2)
            Log.d("GameView", "Спрайты загружены: основной=${playerBitmap != null}, шаг1=${playerWalkBitmap1 != null}, шаг2=${playerWalkBitmap2 != null}")
        } catch (e: Exception) {
            Log.e("GameView", "Ошибка загрузки спрайтов: ${e.message}")
            // Если нет спрайтов — создаем простые квадраты разных цветов
            playerBitmap = Bitmap.createBitmap(50, 50, Bitmap.Config.ARGB_8888).apply {
                Canvas(this).drawRect(0f, 0f, 50f, 50f, Paint().apply { color = Color.YELLOW })
            }
            playerWalkBitmap1 = Bitmap.createBitmap(50, 50, Bitmap.Config.ARGB_8888).apply {
                Canvas(this).drawRect(0f, 0f, 50f, 50f, Paint().apply { color = Color.YELLOW })
                Canvas(this).drawCircle(15f, 25f, 10f, Paint().apply { color = Color.RED })
            }
            playerWalkBitmap2 = Bitmap.createBitmap(50, 50, Bitmap.Config.ARGB_8888).apply {
                Canvas(this).drawRect(0f, 0f, 50f, 50f, Paint().apply { color = Color.YELLOW })
                Canvas(this).drawCircle(35f, 25f, 10f, Paint().apply { color = Color.RED })
            }
        }

        // Загружаем спрайты врагов
        try {
            enemyBitmap1 = BitmapFactory.decodeResource(resources, R.drawable.enemy1)
            enemyBitmap2 = BitmapFactory.decodeResource(resources, R.drawable.enemy2)
            enemyBitmap3 = BitmapFactory.decodeResource(resources, R.drawable.enemy3)
            Log.d("GameView", "Спрайты врагов загружены: enemy1=${enemyBitmap1 != null}, enemy2=${enemyBitmap2 != null}, enemy3=${enemyBitmap3 != null}")
        } catch (e: Exception) {
            Log.e("GameView", "Ошибка загрузки спрайтов врагов: ${e.message}")
            // Fallback - создаем простые цветные круги
            enemyBitmap1 = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888).apply {
                Canvas(this).drawCircle(32f, 32f, 30f, Paint().apply { color = Color.RED })
            }
            enemyBitmap2 = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888).apply {
                Canvas(this).drawCircle(32f, 32f, 30f, Paint().apply { color = Color.MAGENTA })
            }
            enemyBitmap3 = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888).apply {
                Canvas(this).drawCircle(32f, 32f, 30f, Paint().apply { color = Color.GREEN })
            }
        }

        // Загружаем спрайты босса для анимации
        try {
            // Загружаем все 9 спрайтов босса
            bossBitmaps = arrayOf(
                BitmapFactory.decodeResource(resources, R.drawable.enemy_boss),
                BitmapFactory.decodeResource(resources, R.drawable.enemy_boss1),
                BitmapFactory.decodeResource(resources, R.drawable.enemy_boss2),
                BitmapFactory.decodeResource(resources, R.drawable.enemy_boss3),
                BitmapFactory.decodeResource(resources, R.drawable.enemy_boss4),
                BitmapFactory.decodeResource(resources, R.drawable.enemy_boss5),
                BitmapFactory.decodeResource(resources, R.drawable.enemy_boss6),
                BitmapFactory.decodeResource(resources, R.drawable.enemy_boss7),
                BitmapFactory.decodeResource(resources, R.drawable.enemy_boss8)
            )
            // Устанавливаем основной спрайт как первый
            bossBitmap = bossBitmaps[0]
            Log.d("GameView", "Спрайты босса загружены: ${bossBitmaps.size} кадров")
        } catch (e: Exception) {
            Log.e("GameView", "Ошибка загрузки спрайтов босса: ${e.message}")
            // Fallback - создаем большой красный круг для босса
            val fallbackBitmap = Bitmap.createBitmap(256, 256, Bitmap.Config.ARGB_8888).apply {
                Canvas(this).drawCircle(128f, 128f, 120f, Paint().apply { color = Color.RED })
                Canvas(this).drawCircle(128f, 128f, 100f, Paint().apply { color = Color.rgb(139, 0, 0) }) // DarkRed
                Canvas(this).drawCircle(128f, 128f, 80f, Paint().apply { color = Color.rgb(128, 0, 0) }) // Maroon
            }
            bossBitmaps = Array(9) { fallbackBitmap }
            bossBitmap = fallbackBitmap
        }

        paint.isAntiAlias = true
        paint.style = Paint.Style.FILL
        setOnTouchListener(this)

        enemyManager.onEnemySpawn = { onEnemySpawn() }

        customTypeface = ResourcesCompat.getFont(context, R.font.myfont) // Русский шрифт
        customTypefaceEn = ResourcesCompat.getFont(context, R.font.myfont_en) // Английский шрифт
        
        android.util.Log.d("GameView", "Загружены шрифты: customTypeface=${customTypeface != null}, customTypefaceEn=${customTypefaceEn != null}")
        
        // Инициализируем менеджер локализации
        localizationManager = LocalizationManager(context)
        
        // Загружаем иконки стикеров
        loadStickerIcons()
        
        // Инициализируем детектор свайпов
        swipeDetector = SwipeDetector { direction, length ->
            handleSwipe(direction, length)
        }
        
        // Инициализируем звуки
        initGameSoundPool()
        
        // === ИНИЦИАЛИЗИРУЕМ НОВЫЕ СИСТЕМЫ ===
        initializeSystems()
    }
    /**
     * Инициализирует новые модульные системы
     */
    private fun initializeSystems() {
        try {
            // Инициализируем системы в правильном порядке
            stickerSystem = StickerSystem(context, handler)
            gameRenderer = GameRenderer(context)
            inputHandler = InputHandler(context)
            
            // Устанавливаем listener для взрывов бомб
                    stickerSystem.setBombExplosionListener(object : BombExplosionListener {
            override fun onBombExploded(row: Int, col: Int, isPlayerOnBomb: Boolean) {
                explodeBomb(BombData(row, col, 0L, 0L))
            }
        })
        
        stickerSystem.setBioEffectListener(object : BioEffectListener {
            override fun onBioEffectActivated() {
                // Убиваем всех активных врагов
                val activeEnemies = enemyManager.getActiveEnemies()
                for (enemy in activeEnemies) {
                    // Создаем частицы пара вокруг каждого врага
                    stickerSystem.createBioParticlesAroundEnemy(enemy.x, enemy.y + offsetY)
                    // Деактивируем врага
                    enemy.isActive = false
                }
            }
        })
        
        stickerSystem.setWeedEffectListener(object : WeedEffectListener {
            override fun onWeedEffectActivated() {
                // Создаем WEED оверлей, если еще не создан
                if (weedOverlayBitmap == null && width > 0 && height > 0) {
                    weedOverlayBitmap = loadWeedPngBackground()
                }
            }
        })
        
        stickerSystem.setFlyEffectListener(object : FlyEffectListener {
            override fun onFlyEffectActivated() {
                // Вызываем метод активации FLY из GameView (который устанавливает позицию)
                activateFlyMode()
            }
            
            override fun onFlyEffectStopped() {
                // НЕ вызываем stopFlyMode() здесь - это создает бесконечный цикл!
                // stopFlyMode() вызывается напрямую из handleTouch() при тройном тапе
                android.util.Log.d("GameView", "🔥 onFlyEffectStopped callback получен - игнорируем")
            }
        })
            
            // Запускаем инициализацию систем
            stickerSystem.initialize()
        stickerSystem.activate()
        android.util.Log.e("GameView", "🔥 STICKEYSYSTEM АКТИВИРОВАН!")
            gameRenderer.initialize(width, height)
            inputHandler.initialize()
            
            // Передаём битмапы в GameRenderer
            if (::playerBitmap.isInitialized && ::enemyBitmap1.isInitialized) {
                gameRenderer.setBitmaps(playerBitmap, playerWalkBitmap1, playerWalkBitmap2,
                                       enemyBitmap1, enemyBitmap2, enemyBitmap3, platformBitmaps)
            }
            
            android.util.Log.d("GameView", "✅ Все новые системы инициализированы успешно")
        } catch (e: Exception) {
            android.util.Log.e("GameView", "❌ Ошибка инициализации новых систем: ${e.message}")
        }
    }
    /**
     * Загружает иконки стикеров из ресурсов или создает заглушки
     */
    private fun loadStickerIcons() {
        try {
            // Пытаемся загрузить PNG иконки из drawable
            stickerScoreIcon = tryLoadIcon(R.drawable.sticker_bonus) ?: createPlaceholderIcon(Color.GREEN)
            stickerLifeIcon = tryLoadIcon(R.drawable.sticker_life) ?: createPlaceholderIcon(Color.RED)
            stickerSpeedUpIcon = tryLoadIcon(R.drawable.sticker_speed_up) ?: createPlaceholderIcon(Color.BLUE)
            stickerWeedIcon = tryLoadIcon(R.drawable.sticker_weed) ?: createPlaceholderIcon(Color.GREEN)
            stickerPenaltyIcon = tryLoadIcon(R.drawable.sticker_penalty) ?: createPlaceholderIcon(Color.MAGENTA)
            stickerDeathIcon = tryLoadIcon(R.drawable.sticker_death) ?: createPlaceholderIcon(Color.BLACK)
            stickerJumpIcon = tryLoadIcon(R.drawable.sticker_jump) ?: createPlaceholderIcon(Color.YELLOW)
            stickerFlyIcon = tryLoadIcon(R.drawable.sticker_fly) ?: createPlaceholderIcon(Color.CYAN)
            stickerBioIcon = tryLoadIcon(R.drawable.sticker_bio) ?: createPlaceholderIcon(Color.LTGRAY)
            stickerZoomIcon = tryLoadIcon(R.drawable.sticker_zoom) ?: createPlaceholderIcon(Color.MAGENTA)
            stickerBombIcon = tryLoadIcon(R.drawable.sticker_bomb) ?: createPlaceholderIcon(Color.RED)
            stickerFruitIcon = tryLoadIcon(R.drawable.sticker_fruit) ?: createPlaceholderIcon(Color.GREEN)
            stickerCatIcon = tryLoadIcon(R.drawable.sticker_cat) ?: createPlaceholderIcon(Color.rgb(255, 165, 0))
                    stickerCashIcon = tryLoadIcon(R.drawable.sticker_cash) ?: createPlaceholderIcon(Color.rgb(255, 215, 0))
        stickerLuckIcon1 = tryLoadIcon(R.drawable.sticker_luck1) ?: createPlaceholderIcon(Color.rgb(255, 20, 147))
        stickerLuckIcon2 = tryLoadIcon(R.drawable.sticker_luck2) ?: createPlaceholderIcon(Color.rgb(255, 20, 147))
        stickerPsiloIcon = tryLoadIcon(R.drawable.sticker_psilo) ?: createPlaceholderIcon(Color.rgb(128, 0, 128))
        stickerAlcoIcon = tryLoadIcon(R.drawable.sticker_alco) ?: createPlaceholderIcon(Color.rgb(255, 140, 0))
        stickerDiceIcon = tryLoadIcon(R.drawable.sticker_dice) ?: createPlaceholderIcon(Color.rgb(255, 255, 255))

            
            // Загружаем все иконки фруктов
            stickerFruitIcons = arrayOf(
                tryLoadIcon(R.drawable.sticker_fruit) ?: createPlaceholderIcon(Color.GREEN),
                tryLoadIcon(R.drawable.sticker_fruit1) ?: createPlaceholderIcon(Color.YELLOW),
                tryLoadIcon(R.drawable.sticker_fruit2) ?: createPlaceholderIcon(Color.RED),
                tryLoadIcon(R.drawable.sticker_fruit3) ?: createPlaceholderIcon(Color.BLUE)
            )
            
            // Загружаем все иконки смерти
            stickerDeathIcons = arrayOf(
                tryLoadIcon(R.drawable.sticker_death) ?: createPlaceholderIcon(Color.BLACK),
                tryLoadIcon(R.drawable.sticker_death1) ?: createPlaceholderIcon(Color.DKGRAY),
                tryLoadIcon(R.drawable.sticker_death2) ?: createPlaceholderIcon(Color.RED),
                tryLoadIcon(R.drawable.sticker_death3) ?: createPlaceholderIcon(Color.MAGENTA)
            )
        } catch (e: Exception) {
            // Fallback на заглушки при любой ошибке
            val defaultIcon = createPlaceholderIcon(Color.GRAY)
            stickerScoreIcon = defaultIcon
            stickerLifeIcon = defaultIcon
            stickerSpeedUpIcon = defaultIcon
            stickerWeedIcon = defaultIcon
            stickerPenaltyIcon = defaultIcon
            stickerDeathIcon = defaultIcon
            stickerJumpIcon = defaultIcon
            stickerFlyIcon = defaultIcon
            stickerBioIcon = defaultIcon
            stickerZoomIcon = defaultIcon
            stickerBombIcon = defaultIcon
            stickerFruitIcon = defaultIcon
            stickerCatIcon = defaultIcon
                    stickerCashIcon = defaultIcon
        stickerLuckIcon1 = defaultIcon
        stickerLuckIcon2 = defaultIcon
        stickerPsiloIcon = defaultIcon
        stickerAlcoIcon = defaultIcon
        stickerDiceIcon = defaultIcon

            stickerFruitIcons = arrayOf(defaultIcon, defaultIcon, defaultIcon, defaultIcon)
            stickerDeathIcons = arrayOf(defaultIcon, defaultIcon, defaultIcon, defaultIcon)
        }
    }
    
    /**
     * Пытается загрузить иконку из ресурсов, возвращает null при ошибке
     */
    private fun tryLoadIcon(resourceId: Int): Bitmap? {
        return try {
            BitmapFactory.decodeResource(resources, resourceId)
        } catch (e: Exception) {
            null // Файл не найден
        }
    }
    

    
    /**
     * Создает иконку-заглушку указанного цвета
     */
    private fun createPlaceholderIcon(color: Int): Bitmap {
        val size = 48
        return Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888).apply {
            Canvas(this).apply {
                drawColor(Color.TRANSPARENT)
                val paint = Paint().apply {
                    this.color = color
                    style = Paint.Style.FILL
                    strokeWidth = 3f
                }
                // Рисуем простую иконку - квадрат с рамкой
                drawRect(4f, 4f, size - 4f, size - 4f, paint)
                paint.apply {
                    this.color = Color.WHITE
                    style = Paint.Style.STROKE
                    strokeWidth = 2f
                }
                drawRect(4f, 4f, size - 4f, size - 4f, paint)
            }
        }
    }
    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        width = w
        height = h
        // Увеличиваем размер клетки для уменьшения щелей, но не больше экрана
        cellSize = minOf(width / cols.toFloat(), (width * 0.9f) / cols.toFloat())
        leftOffset = (width - cols * cellSize) / 2f
        
        // Вычисляем отступ между платформами в зависимости от плотности пикселей
        val displayMetrics = context.resources.displayMetrics
        val density = displayMetrics.density
        platformSpacing = if (density > 3.0f) 3.0f else if (density > 2.0f) 2.5f else if (density > 1.5f) 2.0f else 1.0f
        
        android.util.Log.d("GameView", "🔧 Плотность экрана: $density, отступ платформ: $platformSpacing")
        
        initializeBoard(cellSize)

        // Применяем настройку glow частиц из Preferences
        try {
            val prefs = context.getSharedPreferences(SettingsActivity.PREFS_NAME, Context.MODE_PRIVATE)
            val enableGlow = prefs.getBoolean(SettingsActivity.KEY_ENABLE_GLOW, true)
            gameRenderer.setJetGlowEnabled(enableGlow)
        } catch (_: Exception) {}
        
        // Инициализируем фон после определения размеров
        initializeBackground()
    }
    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        
        // 0. ПРИНУДИТЕЛЬНАЯ ОЧИСТКА CANVAS для устранения артефактов
        canvas.drawColor(Color.BLACK) // Заливаем весь Canvas черным цветом
        
        // 1. Фон (НЕ масштабиру)
        drawBackground(canvas)
        
        // 2. PSILO психоделическая вуаль (между фоном и уровнем)
        // Если ZOOM не активен — рисуем оверлей здесь (как раньше)
        if (!stickerSystem.isZoomActive() && stickerSystem.isPsiloActive() && stickerSystem.getPsiloIntensity() > 0f) {
            drawPsiloOverlay(canvas)
        }
        
        // 3. ALCO золотистый оверлей (между фоном и уровнем)
        if (stickerSystem.isAlcoActive() && stickerSystem.getAlcoIntensity() > 0f) {
            drawAlcoOverlay(canvas)
        }
        
        if (!::board.isInitialized) return

        // 4. Масштабируем только игровое поле (используем StickerSystem)
        if (stickerSystem.isZoomActive()) {
            canvas.save()
            canvas.scale(stickerSystem.getZoomScale(), stickerSystem.getZoomScale(), width / 2f, height / 2f)

            // При активном ZOOM — рисуем PSILO оверлей внутри масштабируемого блока,
            // чтобы визуально эффект ZOOM был заметен одновременно с PSILO
            if (stickerSystem.isPsiloActive() && stickerSystem.getPsiloIntensity() > 0f) {
                drawPsiloOverlay(canvas)
            }
        }

        // УБИРАЕМ повторное вычисление leftOffset - используем из onSizeChanged

        // Отрисовка платформ (расширенная область для эффекта ZOOM) — только видимый диапазон строк
        val extraRows = if (stickerSystem.isZoomActive()) (height / cellSize).toInt() else 0
        val firstVisibleRow = max(0, floor((-offsetY - extraRows * cellSize) / cellSize).toInt())
        val lastVisibleRow = min(rows - 1, ceil(((height - offsetY) + extraRows * cellSize) / cellSize).toInt())
        for (i in 0 until cols) {
            var j = firstVisibleRow
            while (j <= lastVisibleRow) {
                val y = j * cellSize + offsetY
                if (board[j][i].isPlatform) {
                    val isPlayerHere = (i == playerCol && j == playerRow)
                    val bmp = if (isPlayerHere) platformBitmap else platformBitmaps[board[j][i].platformType.coerceIn(0, 2)]
                    val platformSize = cellSize - platformSpacing * 2
                    tmpRect.set(
                        leftOffset + i * cellSize + platformSpacing,
                        y + platformSpacing,
                        leftOffset + i * cellSize + platformSpacing + platformSize,
                        y + platformSpacing + platformSize
                    )
                    canvas.drawBitmap(bmp, null, tmpRect, null)
                    // Стикер на платформе
                    board[j][i].sticker?.let { sticker ->
                        if (!sticker.isCollected) {
                            drawSticker(canvas, sticker, leftOffset + i * cellSize, y)
                        }
                    }
                }
                j++
            }
        }

        // Рисуем повторяемый оверлей "STAGE END" в финальной зоне (ряды 0..13)
        if (stageEndOverlayBitmap == null || stageEndOverlayCols != cols || stageEndOverlayCellSize != cellSize) {
            stageEndOverlayBitmap?.recycle()
            val bmpW = (cellSize * cols).toInt()
            val bmpH = (cellSize * 14).toInt()
            val overlay = Bitmap.createBitmap(bmpW, bmpH, Bitmap.Config.ARGB_8888)
            val c = Canvas(overlay)
            for (iCol in 0 until cols) {
                for (jRow in 0..13) {
                    val centerX = iCol * cellSize + cellSize / 2f
                    val stageY = jRow * cellSize + cellSize * 0.4f
                    val endY = jRow * cellSize + cellSize * 0.7f
                    c.drawText("STAGE", centerX, stageY, stageEndPaint)
                    c.drawText("END", centerX, endY, stageEndPaint)
                }
            }
            stageEndOverlayBitmap = overlay
            stageEndOverlayCols = cols
            stageEndOverlayCellSize = cellSize
        }
        stageEndOverlayBitmap?.let { overlay ->
            val topY = offsetY
            tmpRect.set(leftOffset, topY, leftOffset + cols * cellSize, topY + 14 * cellSize)
            val src = Rect(0, 0, overlay.width, overlay.height)
            canvas.drawBitmap(overlay, src, tmpRect, null)
        }

        // Если интро — рисуем только уровень и надпись, не рисуем игрока и врагов
        if (showLevelIntro) {
            val introPaint = Paint().apply {
                color = Color.YELLOW
                textSize = localizationManager.getTextSize(90f)
                textAlign = Paint.Align.CENTER
                isFakeBoldText = true
                isAntiAlias = true
                typeface = localizationManager.getTypeface() ?: customTypefaceEn
            }
            val introText = if (isBossLevel) {
                localizationManager.getString("boss")
            } else {
                "${localizationManager.getString("level")} $displayLevel"
            }
            canvas.drawText(introText, width / 2f, height / 2f, introPaint)
            if (stickerSystem.isZoomActive()) canvas.restore()
            return
        }

        // Отрисовка игрока
        gameRenderer.drawPlayer(canvas, player, isPlayerVisible, jetParticles)

        // Отрисовка врагов (ОТКЛЮЧЕНО в режиме FLY и автозавершении)
        if (!stickerSystem.isFlyActive() && !isAutoCompleteActive) {
            drawEnemies(canvas)
        }

        // Отрисовка всех эффектов стикерной системы (BIO, бомбы, DICE и др.)
        stickerSystem.render(canvas, this)

        // Отрисовка босса (только на уровне босса)
        if (isBossLevel && boss != null && !isAutoCompleteActive) {
            drawBoss(canvas)
        }
        
        // Восстанавливаем канвас после отрисовки игрового поля
        if (stickerSystem.isZoomActive()) {
            canvas.restore()
        }

        // 4. Строка состояния (ПОСЛЕ масштабирования - поверх уровня)
        gameRenderer.drawStatusBar(canvas, score, visualScore, lives, displayLevel, 
                                  isBossLevel, isGameActive, scoreAnimationActive,
                                  canJumpOverGaps, hasJumpSticker, stickerSystem.isFlyActive(),
                                  width, height)

        // 4. UI и оверлеи (НЕ масштабируем)
        
        // Отрисовка сообщения об активном режиме левитации
        if (stickerSystem.isFlyActive()) {
            val flyPaint = Paint().apply {
                color = Color.CYAN
                textSize = 48f
                textAlign = Paint.Align.CENTER
                isFakeBoldText = true
                isAntiAlias = true
            }
            // УБРАНА надпись "AUTO FLYING TO FINISH" - лишняя информация
        }

        // --- 🔧 ИСПРАВЛЕНО: ПОСТОЯННЫЕ СКРОЛЛЯЩИЕСЯ НАДПИСИ ---
        if (isGameActive && !isLevelComplete) {
            // Надписи: используем кэшированные битмапы вместо drawText каждый кадр
            drawStageLabelsBitmap(canvas)
        }

        // Отрисовка сообщения о паузе
        gameRenderer.drawPauseScreen(canvas, isPaused, width, height)
        
        // DEBUG: Отображение информации о врагах
        if (showDebugHitboxes) {
            // Отладочная информация отключена
            // val activeEnemies = enemyManager.getActiveEnemies()
            // val debugPaint = Paint().apply {
            //     color = Color.WHITE
            //     textSize = 30f
            //     textAlign = Paint.Align.LEFT
            // }
            // canvas.drawText("Врагов: ${activeEnemies.size}", 20f, 100f, debugPaint)
            // canvas.drawText("Игрок: (${player.x.toInt()}, ${player.y.toInt()})", 20f, 140f, debugPaint)
            // 
            // activeEnemies.forEachIndexed { index, enemy ->
            //     if (index < 3) { // Показываем только первых 3 врагов
            //         canvas.drawText("Враг $index: (${enemy.x.toInt()}, ${(enemy.y + offsetY).toInt()})", 20f, 180f + index * 40f, debugPaint)
            //     }
            // }
        }

        // Эффект шторки смерти (слева и справа)
        if (isDeathCurtainActive || deathCurtainProgress > 0f) {
            gameRenderer.drawHorizontalCurtain(canvas, deathCurtainProgress, width, height)
        }

        // --- СТАРТОВАЯ ШТОРКА ---
        if (isStartCurtainActive || startCurtainProgress > 0f) {
            gameRenderer.drawHorizontalCurtain(canvas, startCurtainProgress, width, height)
        }
        // --- СТАРТОВОЕ ИНТРО ---
        if (isStartIntroActive) {
            // Рисуем уровень (без игрока и врагов)
            for (i in 0 until cols) {
                for (j in 0 until rows) {
                    val y = j * cellSize + offsetY
                    if (y + cellSize >= 0 && y <= height) {
                        if (board[j][i].isPlatform) {
                            val bmp = platformBitmaps[board[j][i].platformType.coerceIn(0, 2)]
                            // Добавляем отступ и уменьшаем размер для предотвращения наложения на устройствах с высокой DPI
                            val platformSize = cellSize - platformSpacing * 2
                            val destRect = RectF(
                                leftOffset + i * cellSize + platformSpacing,
                                y + platformSpacing,
                                leftOffset + i * cellSize + platformSpacing + platformSize,
                                y + platformSpacing + platformSize
                            )
                            canvas.drawBitmap(bmp, null, destRect, null)
                        }
                    }
                }
            }
            // Надписи во время интро
            drawStageLabelsBitmap(canvas)
        }
        
        // --- ЧЕРНЫЙ ЭКРАН ПОСЛЕ СМЕРТИ ---
        if (isBlackScreenActive) {
            val blackPaint = Paint().apply {
                color = Color.BLACK
                style = Paint.Style.FILL
            }
            canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), blackPaint)
        }
        
        // --- 🎲 DICE POPUP ---
        dicePopupText?.let { text ->
            val elapsed = System.currentTimeMillis() - dicePopupStartTime
            if (elapsed < dicePopupDuration) {
                val alpha = when {
                    elapsed < dicePopupFadeDuration -> (elapsed.toFloat() / dicePopupFadeDuration)
                    elapsed > dicePopupDuration - dicePopupFadeDuration -> ((dicePopupDuration - elapsed).toFloat() / dicePopupFadeDuration)
                    else -> 1f
                }.coerceIn(0f, 1f)
                
                // Эффект "выпрыгивания" - масштаб в начале больше, потом уменьшается
                val scale = when {
                    elapsed < dicePopupFadeDuration -> 1.5f - (elapsed.toFloat() / dicePopupFadeDuration) * 0.3f // От 1.5 до 1.2
                    else -> 1.2f
                }
                
                val paint = Paint().apply {
                    color = Color.WHITE
                    textSize = localizationManager.getTextSize(96f) * scale
                    textAlign = Paint.Align.CENTER
                    isFakeBoldText = true
                    isAntiAlias = true
                    typeface = localizationManager.getTypeface() ?: customTypefaceEn
                    this.alpha = (alpha * 200).toInt()
                    setShadowLayer(8f, 0f, 0f, Color.BLACK)
                }
                canvas.drawText(text, width / 2f, height / 2f, paint)
            } else {
                dicePopupText = null
            }
        }
        
        // --- 🎮 ЭКРАН GAME OVER ---
        gameRenderer.drawGameOverScreen(canvas, isGameOverScreenActive, score, width, height)

        // --- 🎆 САЛЮТ ПОБЕДЫ (поверх игрового мира, под шторкой) ---
        drawVictoryFireworks(canvas)

        // 🎭 ОТРИСОВКА ШТОРКИ ЗАВЕРШЕНИЯ УРОВНЯ - В САМОМ КОНЦЕ, ПОВЕРХ ВСЕГО!
        if (isLevelComplete) {
            if (isCurtainActive || curtainProgress > 0f) {
                android.util.Log.d("GameView", "🎭 РИСУЕМ КОМБИНИРОВАННУЮ ШТОРКУ: curtainProgress=$curtainProgress")
                gameRenderer.drawCombinedCurtain(canvas, curtainProgress, width, height)
            }
        }

        // УДАЛЕН ДУБЛИРУЮЩИЙ ВЫЗОВ drawBackground(canvas) - он был причиной проблемы!
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                if (isPaused) {
                    // Тап по экрану во время паузы - снимаем паузу
                    resumeGame()
                    return true
                } else if (isGameOver) {
                    restart()
                    return true
                }
            }
        }
        return true
    }

    private fun handleTouch(event: MotionEvent) {
        if (isProcessingTap || isGameOver) return // Игнорируем нажатия, если игра окончена
        
        val currentTime = System.currentTimeMillis()
        
        // Проверяем тройной тап для остановки FLY ПЕРЕД всем остальным
        if (stickerSystem.isFlyActive()) {
            if (tapCount == 0 || currentTime - firstTapTime > tripleTapTimeout) {
                // Первый тап или тайм-аут
                tapCount = 1
                firstTapTime = currentTime
            } else {
                tapCount++
                if (tapCount >= 3) {
                    // ТРОЙНОЙ ТАП ОБНАРУЖЕН - ОСТАНАВЛИВАЕМ FLY!
                    android.util.Log.d("GameView", "🔥 ТРОЙНОЙ ТАП: player.x=${player.x}, player.y=${player.y}, playerRow=$playerRow, playerCol=$playerCol")
                    stopFlyMode() // Вызываем метод из GameView (не из StickerSystem!)
                    android.util.Log.d("GameView", "🔥 ПОСЛЕ stopFlyMode: player.x=${player.x}, player.y=${player.y}, playerRow=$playerRow, playerCol=$playerCol")
                    tapCount = 0 // Сбрасываем счетчик
                    return // Блокируем дальнейшую обработку
                }
            }
        }
        
        if (currentTime - lastTapTime < tapTimeout) return // Игнорируем нажатия, если не прошло достаточно времени
        
        isProcessingTap = true
        lastTapTime = currentTime

        for (i in 0 until event.pointerCount) {
            val x = event.getX(i)
            val y = event.getY(i)

            // Координаты центра джойстика
            val centerX = width - width / 4f
            val centerY = height - 300f

            // Расстояния до каждой кнопки
            val distanceUp = hypot(x - centerX, y - (centerY - controlRadius * 2))
            val distanceDown = hypot(x - centerX, y - (centerY + controlRadius * 2))
            val distanceLeft = hypot(x - (centerX - controlRadius * 2), y - centerY)
            val distanceRight = hypot(x - (centerX + controlRadius * 2), y - centerY)
            val distanceJump = hypot(x - (width / 4f), y - (height - 200f))

            when {
                distanceUp <= controlRadius -> {
                    if (lastTappedDirection == Player.Direction.UP && !isFirstTap) {
                        // Движение вверх по платформе (БЛОКИРОВАНО в FLY режиме)
                        if (!stickerSystem.isFlyActive()) {
                        val newRow = playerRow - 1
                        if (newRow >= 0 && board.getOrNull(newRow)?.getOrNull(playerCol)?.isPlatform == true) {
                            playerRow = newRow
                            updatePlayerPosition()
                            }
                        }
                    } else {
                        player.turnUp()
                        lastTappedDirection = Player.Direction.UP
                        isFirstTap = false
                    }
                }
                distanceDown <= controlRadius -> {
                    if (lastTappedDirection == Player.Direction.DOWN && !isFirstTap) {
                        // Движение вниз по платформе (БЛОКИРОВАНО в FLY режиме)
                        if (!stickerSystem.isFlyActive()) {
                        val newRow = playerRow + 1
                        if (newRow < rows && board.getOrNull(newRow)?.getOrNull(playerCol)?.isPlatform == true) {
                            playerRow = newRow
                            updatePlayerPosition()
                            }
                        }
                    } else {
                        player.turnDown()
                        lastTappedDirection = Player.Direction.DOWN
                        isFirstTap = false
                    }
                }
                distanceLeft <= controlRadius -> {
                    if (lastTappedDirection == Player.Direction.LEFT && !isFirstTap) {
                        // Движение влево по платформе (БЛОКИРОВАНО в FLY режиме)
                        if (!stickerSystem.isFlyActive()) {
                        val newCol = playerCol - 1
                        if (newCol >= 0 && board.getOrNull(playerRow)?.getOrNull(newCol)?.isPlatform == true) {
                            playerCol = newCol
                            updatePlayerPosition()
                            }
                        }
                    } else {
                        player.turnLeft()
                        lastTappedDirection = Player.Direction.LEFT
                        isFirstTap = false
                    }
                }
                distanceRight <= controlRadius -> {
                    if (lastTappedDirection == Player.Direction.RIGHT && !isFirstTap) {
                        // Движение вправо по платформе (БЛОКИРОВАНО в FLY режиме)
                        if (!stickerSystem.isFlyActive()) {
                        val newCol = playerCol + 1
                        if (newCol < cols && board.getOrNull(playerRow)?.getOrNull(newCol)?.isPlatform == true) {
                            playerCol = newCol
                            updatePlayerPosition()
                            }
                        }
                    } else {
                        player.turnRight()
                        lastTappedDirection = Player.Direction.RIGHT
                        isFirstTap = false
                    }
                }
                distanceJump <= controlRadius * 1.5f -> { // Увеличиваем радиус проверки для кнопки прыжка
                    // Прыжок на 2 клетки по направлению взгляда (БЛОКИРОВАН в FLY режиме)
                    if (!stickerSystem.isFlyActive()) {
                    var jumpRow = playerRow
                    var jumpCol = playerCol
                    when (player.direction) {
                        Player.Direction.UP -> jumpRow -= 2
                        Player.Direction.DOWN -> jumpRow += 2
                        Player.Direction.LEFT -> jumpCol -= 2
                        Player.Direction.RIGHT -> jumpCol += 2
                    }
                    if (jumpRow in 0 until rows && jumpCol in 0 until cols &&
                        (canJumpOverGaps || board.getOrNull(jumpRow)?.getOrNull(jumpCol)?.isPlatform == true)) {
                        playerRow = jumpRow
                        playerCol = jumpCol
                        player.isWalking = false // Отключаем анимацию после прыжка
                        player.walkFrame = 0
                        updatePlayerPosition()
                        }
                    }
                }
            }
        }
        
        // Сбрасываем флаг обработки нажатия сразу для лучшей отзывчивости
        isProcessingTap = false
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        post {
            initializeBoard(cellSize)
            post(gameLoop)
        }
    }

    private val gameLoop = object : Runnable {
        override fun run() {
            update()
            invalidate()
            postDelayed(this, 16)
        }
    }
    private fun update() {
        // Во время анимации смерти freeze всего, кроме вращения игрока
        if (isDeathAnimationActive) {
            player.update(System.currentTimeMillis())
            // Проверяем, не закончилась ли анимация смерти
            val elapsed = System.currentTimeMillis() - deathAnimationStartTime
            if (elapsed >= deathAnimationDuration) {
                isDeathAnimationActive = false
                isPlayerVisible = false
                isDeathCurtainActive = true
                deathCurtainStartTime = System.currentTimeMillis()
                deathCurtainProgress = 0f
                android.util.Log.d("GameView", "Анимация смерти завершена, запускаем шторку")
            }
            return
        }
        // Во время анимации шторки смерти freeze всего
        if (isDeathCurtainActive) {
            val elapsed = System.currentTimeMillis() - deathCurtainStartTime
            deathCurtainProgress = min(1f, elapsed.toFloat() / deathCurtainDuration)
            if (deathCurtainProgress >= 1f) {
                isDeathCurtainActive = false
                // Активируем черный экран
                isBlackScreenActive = true
                blackScreenStartTime = System.currentTimeMillis()
            }
            return
        }
        
        // Во время черного экрана
        if (isBlackScreenActive) {
            val elapsed = System.currentTimeMillis() - blackScreenStartTime
            if (elapsed >= blackScreenDuration) {
                isBlackScreenActive = false
                // На босс-уровне: при нуле жизней — GAME OVER, иначе — полный рестарт; на обычном — респаун
                if (isBossLevel) {
                    if (lives <= 0) {
                        respawnPlayer()
                    } else {
                        restartCurrentLevel()
                    }
                } else {
                    // Запускаем респаун после черного экрана
                    respawnPlayer()
                }
            }
            return
        }

        if (!isGameActive || isPaused) {
            // Если игра не активна или на паузе, только обновляем анимации, которые должны продолжаться
            if (isDeathCurtainActive) {
                val elapsed = System.currentTimeMillis() - deathCurtainStartTime
                deathCurtainProgress = min(1f, elapsed.toFloat() / deathCurtainDuration)
                if (deathCurtainProgress >= 1f) {
                    isDeathCurtainActive = false
                    isBlackScreenActive = true
                    blackScreenStartTime = System.currentTimeMillis()
                    android.util.Log.d("GameView", "Шторка смерти завершена, запускаем черный экран")
                }
            }
            if (isBlackScreenActive) {
                val elapsed = System.currentTimeMillis() - blackScreenStartTime
                if (elapsed >= blackScreenDuration) {
                    isBlackScreenActive = false
                    if (isBossLevel) {
                        restartCurrentLevel()
                        android.util.Log.d("GameView", "Черный экран завершен, рестарт уровня (босс)")
                    } else {
                        respawnPlayer()
                        android.util.Log.d("GameView", "Черный экран завершен, запускаем респаун")
                    }
                }
            }
            return
        }
        
        // Обновляем фоновые эффекты
        updateBackgroundTransition()
        updateBackgroundScroll()
        
        player.update(System.currentTimeMillis())
        
        // Проверяем активацию FLY после завершения движения
        if (shouldActivateFly && !player.isMoving) {
            shouldActivateFly = false
            stickerSystem.activateFlyMode()
        }
        
        // Обновляем врагов (ОТКЛЮЧЕНО в режиме FLY) 
        val currentTime = System.currentTimeMillis()
        
        // Обновляем эффекты стикеров и проверяем столкновения (БЛОКИРОВАНО во время автозавершения)
        if (!isAutoCompleteActive) {
            stickerSystem.update(currentTime - lastUpdateTime) // Обновляем все эффекты стикеров
            // updateBombs() // Обновляем бомбы - перенесено в stickerSystem.update()
            
            // Обновляем фазу пульсации ALCO эффекта
            alcoPulsePhase = (currentTime / 1000f) % (2f * kotlin.math.PI.toFloat())

            // Старая updateDissolveTransition больше не используется
            checkStickerCollisions()
        }
        
        // Проверку STAGE END перенесли в конец update() после обновления позиций
        val deltaTime = (currentTime - lastUpdateTime) / 1000f // Конвертируем в секунды
        lastUpdateTime = currentTime
        
        // BIO эффект и частицы взрыва бомбы обновляются в stickerSystem.update()
        
        // Обновляем врагов и проверяем столкновения (ОТКЛЮЧЕНО в FLY и автозавершении)
        if (!stickerSystem.isFlyActive() && !isAutoCompleteActive) {
            val visibleAreaTop = -offsetY
            val visibleAreaBottom = visibleAreaTop + height
            enemyManager.update(deltaTime, width.toFloat(), currentTime, visibleAreaTop, visibleAreaBottom)
            // Проверка столкновения с врагами (только в обычном режиме)
            if (enemyManager.checkCollisionWithPlayer(player.x, player.y, player.size, offsetY)) {
                if (!isLevelComplete && !stickerSystem.isAlcoActive() && !stickerSystem.isPsiloInvulnerabilityActive() && !isInvulnerabilityEnabled) {
                    activeBombs.clear()
                    gameOver()
                    return
                }
            }
        }
        
        // Обновляем босса и его снаряды (только на уровне босса)
        if (isBossLevel && boss != null && !isAutoCompleteActive) {
            updateBoss(deltaTime, currentTime)
        }
        
        // Обновляем анимацию смерти босса
        if (isBossDeathActive) {
            updateBossDeathAnimation(deltaTime, currentTime)
        }
        
        // Обновляем частицы реактивной струи
        updateJetParticles(deltaTime)
        // Обновляем салют победы, если активен
        updateVictoryFireworks()
        
        // Запрашиваем перерисовку, если игрок вращается, двигается или мертв
        if (player.isRotating || player.isMoving || player.isDead) {
            invalidate()
        }
        
        if (player.isDead) {
            return
        }

        // Проверяем завершение уровня
        if (isLevelComplete) {
            // Продолжаем обновлять анимацию смерти босса, чтобы надпись ПОБЕДА показывалась
            if (isBossDeathActive) {
                updateBossDeathAnimation(deltaTime, currentTime)
            }
            // Если шторка не активна и не запланирована — запускаем
            if (!isCurtainActive && !isCurtainScheduled) {
                startCurtainWithVictorySync()
            }
            // Обновляем анимацию шторки через updateCurtainAnimation() - НЕ ДУБЛИРУЕМ КОД!
            // УБИРАЕМ ранний выход: ниже находится блок обновления анимации шторки
            // ГАРАНТИЯ: обновим прогресс шторки прямо здесь, если она активна
            if (isCurtainActive) {
                val elapsed = System.currentTimeMillis() - curtainStartTime
                curtainProgress = min(1f, elapsed.toFloat() / curtainDuration)
                android.util.Log.d("GameView", "🎭 АНИМАЦИЯ ШТОРКИ (в isLevelComplete): elapsed=${elapsed}ms, progress=$curtainProgress")
                invalidate()
                if (curtainProgress >= 1f) {
                    android.util.Log.d("GameView", "🎭 ШТОРКА ЗАВЕРШЕНА (в isLevelComplete)! Отключаем автозавершение и запускаем следующий уровень")
                    isCurtainActive = false
                    stopVictorySound()
                    isAutoCompleteActive = false
                    isCurtainScheduled = false
                    isLevelTransitionStarted = true
                    android.util.Log.d("GameView", "🚀 ВЫЗЫВАЕМ startNextLevel()")
                    startNextLevel()
                    android.util.Log.d("GameView", "✅ startNextLevel() завершен")
                }
            }
        }

        // Проверяем, не достигли ли мы финальной области (кроме режима левитации)
        if (!stickerSystem.isFlyActive() && playerRow <= finalAreaSize) {
            if (!justRespawned) {
            // Рассчитываем коэффициент замедления в зависимости от расстояния до конца
            val slowdownFactor = playerRow.toFloat() / finalAreaSize.toFloat()
                targetScrollSpeed = baseScrollSpeed * slowdownFactor
            } else {
                // После респауна не замедляем скролл, пока игрок не выйдет из финальной области
                targetScrollSpeed = baseScrollSpeed
            }
        }

        // Обновляем эффекты стикеров (БЛОКИРОВАНО во время автозавершения)
        if (!isAutoCompleteActive) {
            updateStickerEffects()
        }

        // Применяем ускорение скролла при приближении к верхней границе (только на обычных уровнях)
        // Делаем это ПОСЛЕ эффектов стикеров, чтобы ускорение применялось к уже модифицированной скорости
        if (!stickerSystem.isFlyActive() && !isBossLevel && !isAutoCompleteActive) {
            justRespawned = false // Как только игрок вышел из финальной области — разрешаем замедление
            
            val accelerationMultiplier = calculateUpperScrollAcceleration()
            targetScrollSpeed *= accelerationMultiplier
        }

        // Плавно изменяем скорость скроллинга (БЛОКИРОВАНО во время автозавершения)
        if (!isAutoCompleteActive && scrollSpeed != targetScrollSpeed) {
            val oldScrollSpeed = scrollSpeed
            if (scrollSpeed > targetScrollSpeed) {
                scrollSpeed = max(targetScrollSpeed, scrollSpeed - scrollDeceleration)
            } else {
                scrollSpeed = min(targetScrollSpeed, scrollSpeed + scrollDeceleration)
            }
            android.util.Log.d("GameView", "Плавное изменение скорости: $oldScrollSpeed -> $scrollSpeed (цель: $targetScrollSpeed)")
        }

        // Скроллинг уровня (БЛОКИРОВАНО во время автозавершения)
        val oldOffsetY = offsetY
        if (!isAutoCompleteActive && scrollSpeed > 0) {
            offsetY += scrollSpeed
            android.util.Log.d("GameView", "Скроллинг: offsetY = $offsetY, playerRow = $playerRow, scrollSpeed = $scrollSpeed")
            
            // Обновляем параллакс-скроллинг фона
            updateBackgroundScroll()
        }
        
        // Проверяем, пересекли ли мы границу клетки (БЛОКИРОВАНО во время автозавершения)
        if (!isAutoCompleteActive && offsetY >= cellSize) {
            offsetY -= cellSize
            android.util.Log.d("GameView", "Пересекли границу клетки! offsetY сброшен до $offsetY")
            
            if (!stickerSystem.isFlyActive()) {
                val oldPlayerRow = playerRow
                // При скроллинге игрок "поднимается" по уровню - playerRow уменьшается!
                playerRow--
                android.util.Log.d("GameView", "playerRow изменился: $oldPlayerRow -> $playerRow")
                
                // ОТКЛЮЧЕН старый автофиниш на строке 10 - теперь используется только STAGE END
                // if (playerRow <= 10 && !isPlayerTransferActive) {
                //     android.util.Log.d("GameView", "АВТОФИНИШ: Достигли строки 10, запускаем анимацию переноса")
                //     startPlayerTransfer()
                //     return
                // }
                
                // Вычисляем расширенные границы для проверки смерти
                val effectiveRows = if (stickerSystem.isZoomActive()) {
                    val zoomMultiplier = 1f / stickerSystem.getZoomScale()
                    (rows * zoomMultiplier).toInt().coerceAtMost(rows * 2)
                } else rows
                
                if (playerRow < 0) {
                    // Если по какой-то причине ушли ниже 0 - Game Over
                    android.util.Log.d("GameView", "playerRow < 0, вызываем gameOver()")
                                    if (!isLevelComplete) {
                    activeBombs.clear() // Очищаем активные бомбы при падении ниже 0
                    // НЕ очищаем частицы взрыва - даем им время отобразиться
                    gameOver()
                    return
                }
                }
                // Обновляем позицию только при переходе через границу клетки
                // НЕ обновляем позицию во время приземления из FLY!
                if (!player.isMoving && !isLandingFromFly) {
                    updatePlayerPosition()
                }
            } else {
                // В режиме полета персонаж "поднимается" относительно уровня, но его визуальная позиция остается фиксированной
                playerRow--
                
                // В режиме FLY НЕ корректируем flyFixedY - персонаж должен зависать на месте!
                // flyFixedY остается неизменной до момента активации автозавершения
                
                // УБИРАЕМ СТАРУЮ ЛОГИКУ АВТОФИНИША FLY - теперь используется только STAGE END
                // if (playerRow <= 10 && !isPlayerTransferActive) {
                //     isFlyModeActive = false
                //     stopFlyMusic()
                //     controlsListener?.onControlsEnableChanged(true)
                //     targetScrollSpeed = 1f // Сбрасываем скорость
                //     android.util.Log.d("GameView", "FLY АВТОФИНИШ: Достигли строки 10, запускаем анимацию переноса")
                //     startPlayerTransfer()
                //     return
                // }
            }
            
            // Убрано начисление очков за строки - теперь очки начисляются за каждую платформу
        } else if (!isAutoCompleteActive && !isCurtainActive && !isPlayerTransferActive && (offsetY - oldOffsetY).absoluteValue > 0.01f && !player.isMoving && !stickerSystem.isFlyActive()) {
            // Плавно обновляем Y-координату игрока при скроллинге (НЕ в режиме полета, автозавершении, анимации переноса и анимации шторки)
            val oldY = player.y
            player.y = playerRow * cellSize + offsetY + (cellSize - player.size) / 2
            android.util.Log.d("GameView", "🔧 КОРРЕКЦИЯ ПОЗИЦИИ ИГРОКА: oldY=$oldY -> newY=${player.y}, playerRow=$playerRow, offsetY=$offsetY")
        }
        
        // В режиме полета фиксируем позицию персонажа (зависание)
        // НЕ фиксируем позицию во время приземления из FLY!
        if (stickerSystem.isFlyActive() && !isLandingFromFly) {
            player.x = flyFixedX
            player.y = flyFixedY
        }

        // Флаг isLandingFromFly сбрасывается в updatePlayerPosition() после установки позиции

        // СНАЧАЛА проверяем STAGE END - ВАЖНО делать это ДО ВСЕХ проверок смерти!
        checkStageEndPlatform()
        
        // Плавное перемещение персонажа с анимацией ходьбы (ОБЯЗАТЕЛЬНО ПЕРЕД автозавершением!)
        if (isPlayerTransferActive) {
            val elapsed = System.currentTimeMillis() - playerTransferStartTime
            val progress = min(1f, elapsed.toFloat() / playerTransferDuration)
            
            android.util.Log.d("GameView", "🎬 Плавное перемещение: progress=$progress, elapsed=${elapsed}ms, playerY=${player.y}")
            
            // Плавно перемещаем персонажа вверх
            player.y = lerp(playerStartY, playerTargetY, progress)
            
            // Обновляем анимацию ходьбы каждые 200мс для плавности
            if (elapsed > 0 && (elapsed / 200L) > ((elapsed - 16) / 200L)) {
                // Циклично меняем кадры анимации: 0 -> 1 -> 2 -> 1 -> 0...
                player.walkFrame = when (player.walkFrame) {
                    0 -> 1
                    1 -> 2
                    2 -> 1
                    else -> 1
                }
                android.util.Log.d("GameView", "🚶 Обновление анимации ходьбы, frame=${player.walkFrame}")
            }
            
            // Завершаем анимацию, когда персонаж полностью скрылся за верхней границей экрана
            if (player.y + player.size <= 0) {
                // Персонаж полностью скрылся за верхней границей - переходим к фазе анимации очков
                android.util.Log.d("GameView", "✅ ПЕРСОНАЖ СКРЫЛСЯ ЗА ВЕРХНЕЙ ГРАНИЦЕЙ! Позиция: x=${player.x}, y=${player.y}")
                android.util.Log.d("GameView", "✅ Переходим к анимации очков. FLY=${stickerSystem.isFlyActive()}, playerRow=$playerRow, playerCol=$playerCol")
                isPlayerTransferActive = false
                isPlayerTransferCompleted = true // УСТАНАВЛИВАЕМ ФЛАГ ЗАВЕРШЕНИЯ
                isPlayerVisible = false // После ухода за границу скрываем игрока до следующего уровня
                player.isWalking = false
                player.isMoving = false
                // НЕ вызываем completeLevel() - переходим к фазе анимации очков
            }
            return
        }
        
        if (isAutoCompleteActive) {
            android.util.Log.d("GameView", "🔄 ВЫЗЫВАЕМ updateAutoComplete: isPlayerTransferActive=$isPlayerTransferActive, scoreAnimationActive=$scoreAnimationActive, transferCompleted=$isPlayerTransferCompleted, scoreStarted=$isScoreAnimationStarted")
            updateAutoComplete()
            return
        }

        // Проверка выхода за пределы экрана (БЛОКИРОВАНО во время автозавершения, FLY, анимации переноса и шторки)
        // Во время ZOOM расширяем физические границы экрана пропорционально масштабу
        val screenUpperBound = if (stickerSystem.isZoomActive()) {
            // Расширяем границы пропорционально тому, насколько камера отдаляется
            // При zoomScale = 0.5 камера показывает в 2 раза больше области
            val expandedBound = height * (1f / stickerSystem.getZoomScale() - 1f) / 2f
            -expandedBound
        } else 0f
        
        val screenLowerBound = if (stickerSystem.isZoomActive()) {
            // Расширяем границы пропорционально тому, насколько камера отдаляется
            val expandedBound = height * (1f / stickerSystem.getZoomScale() - 1f) / 2f
            height + expandedBound
        } else height.toFloat()
        
        if (!stickerSystem.isFlyActive() && !isPlayerTransferActive && !isAutoCompleteActive && !isCurtainActive && !isLevelComplete && 
            (player.x < leftOffset || player.x + player.size > leftOffset + cols * cellSize ||
             player.y < screenUpperBound || player.y + player.size > screenLowerBound)) {
            android.util.Log.d("GameView", "Смерть от выхода за границы экрана: x=${player.x}, y=${player.y}, границы: $screenUpperBound..$screenLowerBound, ZOOM: ${stickerSystem.isZoomActive()}")
            activeBombs.clear() // Очищаем активные бомбы при смерти от выхода за границы
            // НЕ очищаем частицы взрыва - даем им время отобразиться
            gameOver()
            return
        }

        // Проверка столкновения с платформами (БЛОКИРОВАНО во время автозавершения, FLY и шторки завершения)
        if (!stickerSystem.isFlyActive() && !isAutoCompleteActive && !isCurtainActive && !isLevelComplete) {
            val currentCell = board.getOrNull(playerRow)?.getOrNull(playerCol)
            if (currentCell == null || !currentCell.isPlatform) {
                // Проверяем защиту от мгновенной смерти после респауна
                if (respawnProtectionFrames > 0) {
                    respawnProtectionFrames--
                    return
                }
                
                // Дополнительная защита во время ZOOM эффекта - ищем ближайшую безопасную позицию
                if (stickerSystem.isZoomActive()) {
                    var safeRow = playerRow
                    var safeCol = playerCol
                    var found = false
                    
                    // Увеличиваем радиус поиска во время фазы возврата (отката камеры)
                    val searchRadius = if (stickerSystem.getZoomPhase() == 1) 8 else 5
                    
                    // Ищем платформу в увеличенном радиусе во время ZOOM
                    for (rowOffset in -searchRadius..searchRadius) {
                        for (colOffset in -searchRadius..searchRadius) {
                            val testRow = playerRow + rowOffset
                            val testCol = playerCol + colOffset
                            if (testRow in 0 until rows && testCol in 0 until cols && 
                                board[testRow][testCol].isPlatform) {
                                safeRow = testRow
                                safeCol = testCol
                                found = true
                                break
                            }
                        }
                        if (found) break
                    }
                    
                    if (found) {
                        playerRow = safeRow
                        playerCol = safeCol
                        updatePlayerPosition()
                        android.util.Log.d("GameView", "🔍 ZOOM: Игрок спасен от падения, перемещен на ($safeCol, $safeRow), фаза: ${stickerSystem.getZoomPhase()}")
                        return
                    }
                }
                
                android.util.Log.d("GameView", "Смерть от отсутствия платформы: playerRow=$playerRow, playerCol=$playerCol, cell=$currentCell")
                        activeBombs.clear() // Очищаем активные бомбы при падении игрока
        // НЕ очищаем частицы взрыва - даем им время отобразиться
        gameOver()
                return
            }
        }
        
        // Старая проверка автоматического завершения больше не нужна - используем автофиниш на строке 5

        // Проверка финиша теперь выполняется ВНУТРИ логики скроллинга

        // Автозавершение уже проверено выше

        // Анимация переноса обрабатывается выше, до проверки isAutoCompleteActive

        // Анимация шторки
        if (isCurtainActive) {
            val elapsed = System.currentTimeMillis() - curtainStartTime
            curtainProgress = min(1f, elapsed.toFloat() / curtainDuration)
            android.util.Log.d("GameView", "🎭 АНИМАЦИЯ ШТОРКИ: elapsed=${elapsed}ms, progress=$curtainProgress")
            invalidate() // Принудительная перерисовка для анимации шторки
            if (curtainProgress >= 1f) {
                android.util.Log.d("GameView", "🎭 ШТОРКА ЗАВЕРШЕНА! Отключаем автозавершение и запускаем следующий уровень")
                isCurtainActive = false
                stopVictorySound()
                isAutoCompleteActive = false // ОТКЛЮЧАЕМ АВТОЗАВЕРШЕНИЕ ТОЛЬКО ЗДЕСЬ!
                isCurtainScheduled = false
                isLevelTransitionStarted = true // ПОМЕЧАЕМ ЧТО ПЕРЕХОД НАЧАЛСЯ
                android.util.Log.d("GameView", "🚀 ВЫЗЫВАЕМ startNextLevel()")
                startNextLevel()
                android.util.Log.d("GameView", "✅ startNextLevel() завершен")
            }
        }
    }
    /**
     * Отрисовывает босса и его снаряды
     */
    private fun drawBoss(canvas: Canvas) {
        boss?.let { boss ->
            // Применяем тряску экрана во время смерти босса
            val shakeOffsetX = if (isBossDeathActive) (Math.random() * bossDeathShake - bossDeathShake / 2).toFloat() else 0f
            val shakeOffsetY = if (isBossDeathActive) (Math.random() * bossDeathShake - bossDeathShake / 2).toFloat() else 0f
            
            android.util.Log.d("GameView", "🎨 Отрисовка босса: позиция (${boss.x}, ${boss.y}), фаза ${boss.phase}, кадр ${boss.animationFrame}, движется вниз: ${boss.isMovingDown}")
            
            // Отрисовываем босса во всех фазах кроме EXPLODING и FINISHED
            if (!isBossDeathActive || bossDeathPhase == BossDeathPhase.GLOWING || bossDeathPhase == BossDeathPhase.STOPPING) {
                // Отрисовываем анимированного босса с плавным переходом к планированию
                if (::bossBitmaps.isInitialized) {
                    val frameToShow = if (boss.isMovingDown) 0 else boss.animationFrame
                    if (frameToShow < bossBitmaps.size) {
                        // Плавный переход между обычной анимацией и планированием
                        if (boss.planningTransition > 0f && boss.planningTransition < 1f) {
                            // Интерполируем между обычным кадром и кадром планирования
                            val normalFrame = boss.animationFrame
                            val planningFrame = 0
                            val interpolatedFrame = (normalFrame * (1f - boss.planningTransition) + planningFrame * boss.planningTransition).toInt()
                            
                            val finalFrame = interpolatedFrame.coerceIn(0, bossBitmaps.size - 1)
                            canvas.drawBitmap(bossBitmaps[finalFrame], boss.x + shakeOffsetX, boss.y + shakeOffsetY, null)
                        } else {
                            // Обычная отрисовка
                            canvas.drawBitmap(bossBitmaps[frameToShow], boss.x + shakeOffsetX, boss.y + shakeOffsetY, null)
                        }
                    } else {
                        // Fallback на основной спрайт
                        canvas.drawBitmap(bossBitmap, boss.x + shakeOffsetX, boss.y + shakeOffsetY, null)
                    }
                } else {
                    // Fallback на основной спрайт
                    canvas.drawBitmap(bossBitmap, boss.x + shakeOffsetX, boss.y + shakeOffsetY, null)
                }
                
                // Добавляем эффект свечения только в фазе GLOWING
                if (isBossDeathActive && bossDeathPhase == BossDeathPhase.GLOWING) {
                    val glowPaint = Paint().apply {
                        color = Color.YELLOW
                        alpha = (bossVictoryTextAlpha * 150).toInt()
                        style = Paint.Style.FILL
                        maskFilter = BlurMaskFilter(30f, BlurMaskFilter.Blur.NORMAL)
                    }
                    canvas.drawCircle(boss.x + Boss.SIZE / 2f, boss.y + Boss.SIZE / 2f, Boss.SIZE * 0.9f, glowPaint)
                }
            }
            
            // Отрисовываем снаряды босса — огненные шары с шлейфом
            bossProjectiles.forEach { projectile ->
                if (projectile.isActive) {
                    val cx = projectile.x + BossProjectile.SIZE / 2f
                    val cy = projectile.y + BossProjectile.SIZE / 2f
                    val radius = BossProjectile.SIZE / 2f

                    // Мягкое внешнее свечение (голубой оттенок, чуть мощнее)
                    val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.argb(170, 80, 160, 255)
                        style = Paint.Style.FILL
                        maskFilter = BlurMaskFilter(26f, BlurMaskFilter.Blur.NORMAL)
                    }
                    canvas.drawCircle(cx, cy, radius + 10f, glowPaint)

                    // Основной шар с радиальным градиентом (бело-голубое ядро → сине-голубой край)
                    val mainPaint = Paint(Paint.ANTI_ALIAS_FLAG)
                    val mainShader = RadialGradient(
                        cx,
                        cy,
                        radius,
                        intArrayOf(
                            Color.rgb(230, 245, 255), // бело-голубое ядро
                            Color.rgb(120, 200, 255), // светло-голубой
                            Color.rgb(20, 80, 210)    // насыщенный синий край
                        ),
                        floatArrayOf(0f, 0.6f, 1f),
                        Shader.TileMode.CLAMP
                    )
                    mainPaint.shader = mainShader
                    canvas.drawCircle(cx, cy, radius, mainPaint)

                    // Длинный, более яркий огненный шлейф вдоль обратного направления скорости
                    val dirX = -projectile.velocityX
                    val dirY = -projectile.velocityY
                    val len = kotlin.math.sqrt((dirX * dirX + dirY * dirY).toDouble()).toFloat()
                    if (len > 0.001f) {
                        val nx = dirX / len
                        val ny = dirY / len
                        // Длина хвоста зависит от скорости (но в разумных пределах)
                        val tailLength = (50f + len * 0.15f).coerceIn(70f, 140f)
                        val tailEndX = cx + nx * tailLength
                        val tailEndY = cy + ny * tailLength

                        // Центральная «линия-пламя» с линейным градиентом (голубая)
                        val tailLinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            style = Paint.Style.STROKE
                            strokeCap = Paint.Cap.ROUND
                            strokeWidth = radius * 1.35f
                            shader = LinearGradient(
                                cx, cy, tailEndX, tailEndY,
                                intArrayOf(
                                    Color.argb(235, 210, 235, 255), // почти белый-голубой у ядра
                                    Color.argb(0, 30, 120, 255)      // прозрачный синий к концу хвоста
                                ),
                                floatArrayOf(0f, 1f),
                                Shader.TileMode.CLAMP
                            )
                        }
                        canvas.drawLine(cx, cy, tailEndX, tailEndY, tailLinePaint)

                        // Сегменты шлейфа (голубые искры/клубы) поверх линии
                        val tailSteps = 9
                        for (i in 1..tailSteps) {
                            val t = i / tailSteps.toFloat()
                            val tx = cx + nx * tailLength * t
                            val ty = cy + ny * tailLength * t
                            val falloff = (1f - t)
                            val segAlpha = (220f * falloff).toInt().coerceAtLeast(0)
                            val segRadius = radius * (0.8f * falloff + 0.14f)
                            val segPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                                color = Color.argb(
                                    segAlpha,
                                    (60 + 40 * falloff).toInt(),
                                    (160 + 70 * falloff).toInt().coerceAtMost(255),
                                    255
                                )
                                style = Paint.Style.FILL
                                maskFilter = BlurMaskFilter(14f * (0.6f * falloff + 0.3f), BlurMaskFilter.Blur.NORMAL)
                            }
                            canvas.drawCircle(tx, ty, segRadius, segPaint)
                        }
                    }

                    // Яркая белая точка-ядро в центре
                    val corePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.WHITE
                        alpha = 200
                        style = Paint.Style.FILL
                    }
                    canvas.drawCircle(cx, cy, 4f, corePaint)
                }
            }
            
            // Отрисовываем полоску здоровья босса только если не в анимации смерти
            if (!isBossDeathActive) {
            val healthBarWidth = 200f
            val healthBarHeight = 20f
            val healthBarX = boss.x + (Boss.SIZE - healthBarWidth) / 2f
            val healthBarY = boss.y - 30f
            
            // Фон полоски здоровья
            val healthBarBgPaint = Paint().apply {
                color = Color.DKGRAY
                style = Paint.Style.FILL
            }
            canvas.drawRect(healthBarX, healthBarY, healthBarX + healthBarWidth, healthBarY + healthBarHeight, healthBarBgPaint)
            
            // Полоска здоровья
            val healthBarPaint = Paint().apply {
                color = when {
                    boss.getHealthPercentage() > 0.6f -> Color.GREEN
                    boss.getHealthPercentage() > 0.3f -> Color.YELLOW
                    else -> Color.RED
                }
                style = Paint.Style.FILL
            }
            val currentHealthWidth = healthBarWidth * boss.getHealthPercentage()
            canvas.drawRect(healthBarX, healthBarY, healthBarX + currentHealthWidth, healthBarY + healthBarHeight, healthBarPaint)

            // Черная окантовка вокруг полоски здоровья (3px)
            val healthBarBorderPaint = Paint().apply {
                color = Color.BLACK
                style = Paint.Style.STROKE
                strokeWidth = 3f
                isAntiAlias = true
            }
            canvas.drawRect(healthBarX, healthBarY, healthBarX + healthBarWidth, healthBarY + healthBarHeight, healthBarBorderPaint)
            }
            
            // DEBUG: рисуем хитбокс босса
            if (showDebugHitboxes) {
                val bossHitboxWidth = 300f
                val bossHitboxHeight = 200f
                val bossHitboxOffsetX = (Boss.SIZE - bossHitboxWidth) / 2 // Центрируем хитбокс
                val bossHitboxOffsetY = (Boss.SIZE - bossHitboxHeight) / 2 - 120f // Поднимаем хитбокс на 120 пикселей
                val bossHitboxRect = RectF(
                    boss.x + bossHitboxOffsetX,
                    boss.y + bossHitboxOffsetY,
                    boss.x + bossHitboxOffsetX + bossHitboxWidth,
                    boss.y + bossHitboxOffsetY + bossHitboxHeight
                )
                val bossDebugPaint = Paint().apply {
                    color = Color.argb(120, 255, 0, 0) // Красный полупрозрачный
                    style = Paint.Style.STROKE
                    strokeWidth = 4f
                }
                canvas.drawRect(bossHitboxRect, bossDebugPaint)
                
                // Хитбоксы снарядов
                bossProjectiles.forEach { projectile ->
                    if (projectile.isActive) {
                        val projectileHitboxRect = RectF(projectile.x, projectile.y, projectile.x + BossProjectile.SIZE, projectile.y + BossProjectile.SIZE)
                        val projectileDebugPaint = Paint().apply {
                            color = Color.argb(120, 0, 255, 255) // Голубой полупрозрачный
                            style = Paint.Style.STROKE
                            strokeWidth = 2f
                        }
                        canvas.drawRect(projectileHitboxRect, projectileDebugPaint)
                    }
                }
            }
            
            // Отрисовываем частицы взрыва босса
            if (isBossDeathActive) {
                bossDeathParticles.forEach { particle ->
                    // Основная частица
                    val particlePaint = Paint().apply {
                        color = particle.color
                        alpha = (particle.alpha * 255).toInt()
                        style = Paint.Style.FILL
                    }
                    val radius = 12f * particle.scale
                    canvas.drawCircle(particle.x, particle.y, radius, particlePaint)
                    
                    // Светящийся ореол
                    val glowPaint = Paint().apply {
                        color = particle.color
                        alpha = (particle.alpha * 100).toInt() // Полупрозрачный ореол
                        style = Paint.Style.FILL
                        maskFilter = BlurMaskFilter(radius * 0.8f, BlurMaskFilter.Blur.NORMAL)
                    }
                    canvas.drawCircle(particle.x, particle.y, radius * 1.5f, glowPaint)
                    
                    // Дополнительная яркая точка в центре
                    val centerPaint = Paint().apply {
                        color = Color.WHITE
                        alpha = (particle.alpha * 200).toInt()
                        style = Paint.Style.FILL
                    }
                    canvas.drawCircle(particle.x, particle.y, radius * 0.3f, centerPaint)
                }
                
                // Отрисовываем текст "ПОБЕДА!" в фазах VICTORY и FINISHED
                if ((bossDeathPhase == BossDeathPhase.VICTORY || bossDeathPhase == BossDeathPhase.FINISHED) && bossVictoryTextAlpha > 0f) {
                    // Краска для черной тени
                    val victoryShadowPaint = Paint().apply {
                        color = Color.BLACK
                        alpha = (bossVictoryTextAlpha * 255).toInt()
                        textSize = localizationManager.getTextSize(90f)
                        textAlign = Paint.Align.CENTER
                        isFakeBoldText = true
                        isAntiAlias = true
                        typeface = localizationManager.getTypeface() ?: customTypefaceEn
                        setShadowLayer(4f, 2f, 2f, Color.BLACK) // Черная тень с размытием
                    }
                    
                    // Краска для основного текста
                    val victoryPaint = Paint().apply {
                        color = Color.YELLOW
                        alpha = (bossVictoryTextAlpha * 255).toInt()
                        textSize = localizationManager.getTextSize(90f)
                        textAlign = Paint.Align.CENTER
                        isFakeBoldText = true
                        isAntiAlias = true
                        typeface = localizationManager.getTypeface() ?: customTypefaceEn
                    }
                    
                    // Рисуем тень
                    canvas.drawText(localizationManager.getString("victory"), width / 2f, height / 2f, victoryShadowPaint)
                    // Рисуем основной текст поверх тени
                    canvas.drawText(localizationManager.getString("victory"), width / 2f, height / 2f, victoryPaint)
                }
            }
        }
    }

    private fun drawEnemies(canvas: Canvas) {
        if (!::enemyBitmap1.isInitialized || !::enemyBitmap2.isInitialized || !::enemyBitmap3.isInitialized) return
        val activeEnemies = enemyManager.getActiveEnemies()
        for (enemy in activeEnemies) {
            val adjustedY = enemy.y + offsetY
            if (adjustedY + Enemy.SIZE >= 0 && adjustedY <= height) {
                val currentSprite = when (enemy.animationFrame) {
                    0 -> enemyBitmap1
                    1 -> enemyBitmap2
                    2 -> enemyBitmap3
                    else -> enemyBitmap1
                }
                val spriteSize = currentSprite.width.toFloat()
                val spriteOffset = (Enemy.SIZE - spriteSize) / 2
                
                // Если враг движется справа налево - отзеркаливаем спрайт
                if (enemy.direction == Enemy.Direction.LEFT) {
                    canvas.save()
                    // Устанавливаем точку поворота в центре спрайта
                    val centerX = enemy.x + Enemy.SIZE / 2
                    val centerY = adjustedY + Enemy.SIZE / 2
                    canvas.scale(-1f, 1f, centerX, centerY) // Отзеркаливаем по горизонтали
                    canvas.drawBitmap(
                        currentSprite,
                        enemy.x + spriteOffset,
                        adjustedY + spriteOffset,
                        null
                    )
                    canvas.restore()
                } else {
                    // Обычная отрисовка для врагов, движущихся слева направо
                    canvas.drawBitmap(
                        currentSprite,
                        enemy.x + spriteOffset,
                        adjustedY + spriteOffset,
                        null
                    )
                }

                // DEBUG: рисуем хитбокс врага
                if (showDebugHitboxes) {
                    val ENEMY_HITBOX_WIDTH = 125f
                    val ENEMY_HITBOX_HEIGHT = 112f
                    val ENEMY_HITBOX_OFFSET_UP = 63f // Поднимаем хитбокс на 63 пикселя вверх
                    val enemyHitboxOffsetX = (Enemy.SIZE - ENEMY_HITBOX_WIDTH) / 2
                    val enemyHitboxOffsetY = (Enemy.SIZE - ENEMY_HITBOX_HEIGHT) / 2
                    val hitboxRect = RectF(
                        enemy.x + enemyHitboxOffsetX,
                        adjustedY + enemyHitboxOffsetY - ENEMY_HITBOX_OFFSET_UP,
                        enemy.x + enemyHitboxOffsetX + ENEMY_HITBOX_WIDTH,
                        adjustedY + enemyHitboxOffsetY + ENEMY_HITBOX_HEIGHT - ENEMY_HITBOX_OFFSET_UP
                    )
                    val debugPaint = Paint().apply {
                        color = Color.argb(120, 255, 120, 0)
                        style = Paint.Style.STROKE
                        strokeWidth = 4f
                    }
                    canvas.drawRect(hitboxRect, debugPaint)
                }
            }
        }
    }
    // Методы drawBioParticles и drawBombExplosionParticles удалены -
    // теперь используется stickerSystem.render()
    // Кэш битмапов для надписей STAGE / GOOD LUCK
    private var stageBitmap: Bitmap? = null
    private var luckBitmap: Bitmap? = null
    private var stageBitmapLevel: Int = -1

    private fun drawStageLabelsBitmap(canvas: Canvas) {
        // 🎯 ИЗМЕНЕНО: Привязываем к концу текущего уровня вместо всего игрового поля
        val actualEndRow = findActualEndRow() // Находим реальную последнюю строку с платформами
        val bottomY = actualEndRow * cellSize + offsetY + cellSize + 120f // +20 пикселей ниже

        val stageText = if (isBossLevel) {
            localizationManager.getString("boss")
        } else {
            "${localizationManager.getString("stage")} %03d".format(displayLevel)
        }

        // Подготовка/обновление битмапов при смене уровня/языка/ширины
        val needRecreate = stageBitmap == null || stageBitmapLevel != displayLevel || stageBitmap?.width != width
        if (needRecreate) {
            stageBitmap?.recycle(); luckBitmap?.recycle()
            val stageTextSize = localizationManager.getTextSize(56f)
            val padding = 24
            val paintMain = Paint().apply {
                color = Color.YELLOW
                this.textSize = stageTextSize
                textAlign = Paint.Align.CENTER
                isFakeBoldText = true
                isAntiAlias = true
                typeface = localizationManager.getTypeface() ?: customTypefaceEn
            }
            val paintShadow = Paint(paintMain).apply {
                color = Color.BLACK
                setShadowLayer(4f, 2f, 2f, Color.BLACK)
            }
            val luckMain = Paint(paintMain).apply { color = Color.RED }
            val luckShadow = Paint(luckMain).apply {
                color = Color.BLACK
                setShadowLayer(4f, 2f, 2f, Color.BLACK)
            }

            // Stage bitmap
            val metrics = Paint.FontMetrics()
            paintMain.getFontMetrics(metrics)
            val textHeight = (metrics.bottom - metrics.top).toInt()
            val bmpH = textHeight + padding * 2
            stageBitmap = Bitmap.createBitmap(width, bmpH, Bitmap.Config.ARGB_8888)
            Canvas(stageBitmap!!).apply {
                drawText(stageText, width / 2f, padding - metrics.top, paintShadow)
                drawText(stageText, width / 2f, padding - metrics.top, paintMain)
            }

            // Luck bitmap
            val luckText = localizationManager.getString("good_luck")
            luckBitmap = Bitmap.createBitmap(width, bmpH, Bitmap.Config.ARGB_8888)
            Canvas(luckBitmap!!).apply {
                drawText(luckText, width / 2f, padding - metrics.top, luckShadow)
                drawText(luckText, width / 2f, padding - metrics.top, luckMain)
            }
            stageBitmapLevel = displayLevel
        }

        // Рисуем битмапы
        stageBitmap?.let { canvas.drawBitmap(it, 0f, bottomY - it.height, null) }
        luckBitmap?.let { canvas.drawBitmap(it, 0f, bottomY + 136f - it.height, null) }
    }

    // 🔍 Находит реальную последнюю строку с платформами в текущем уровне
    private fun findActualEndRow(): Int {
        for (row in rows - 1 downTo 0) {
            for (col in 0 until cols) {
                if (board[row][col].isPlatform) {
                    return row
                }
            }
        }
        return rows - 1 // Если ничего не найдено, возвращаем максимум
    }

    private fun gameOver() {
        android.util.Log.d("GameView", "🔥 GAME OVER вызван! FLY=${stickerSystem.isFlyActive()}, playerRow=$playerRow, playerCol=$playerCol, autoComplete=$isAutoCompleteActive, lives=$lives, isLevelComplete=$isLevelComplete")
        if (!player.isDead && !isDeathAnimationActive && !isLevelComplete) {
            // 🎮 СКРЫВАЕМ КНОПКИ УПРАВЛЕНИЯ при смерти!
            controlsListener?.onControlsEnableChanged(false)
            
            // Останавливаем режим левитации при смерти
            if (stickerSystem.isFlyActive()) {
                stickerSystem.stopFlyMode()
                // Музыка FLY останавливается автоматически в stopFlyMode()
                // Управление уже отключено в начале gameOver, не возвращаем
                targetScrollSpeed = baseScrollSpeed
                android.util.Log.d("GameView", "Режим левитации отключен - игрок умер")
            }
            
            // Останавливаем режим WEED при смерти
            if (isWeedModeActive || isWeedFadingOut) {
                isWeedModeActive = false
                isWeedFadingIn = false
                isWeedFadingOut = false
                weedOverlayAlpha = 0f
                weedRotationAngle = 0f
                stopWeedSound()
                android.util.Log.d("GameView", "🌿 Режим WEED отключен - игрок умер")
            }
            
            // Останавливаем музыку PSILO при смерти
        stickerSystem.stopPsiloMode()
            
            // Музыка FLY останавливается автоматически в stopFlyMode() выше
            
            // Быстрый возврат ZOOM при смерти
            stickerSystem.stopZoomMode()

            // Останавливаем музыку ALCO при смерти
            try { stopAlcoMusic() } catch (_: Exception) {}
            // На всякий случай глушим всю музыку стикеров
            try { stickerSystem.fadeOutAllStickerMusics(200) } catch (_: Exception) {}
            
            // Останавливаем музыку босса при смерти
            if (isBossLevel) {
                stopBossMusic()
            }
            
            // 🔧 ИСПРАВЛЕНИЕ БАГА: Списываем жизнь только один раз и не уходим ниже 0
            lives = maxOf(0, lives - 1)
            android.util.Log.d("GameView", "💔 Жизнь списана, осталось: $lives")
            
            player.isDead = true
            player.deathRotation = 0f
            deathRow = playerRow
            deathCol = playerCol
            isDeathAnimationActive = true
            deathAnimationStartTime = System.currentTimeMillis()
            // --- Звук смерти ---
            if (!isDeadSoundPlayed) {
                try {
                    gameSoundPool?.play(deadSoundId, 1f, 1f, 1, 0, 1f)
                    isDeadSoundPlayed = true
                } catch (e: Exception) {}
            }
            // Анимация смерти будет завершена в методе update() по времени
            android.util.Log.d("GameView", "Анимация смерти запущена, длительность: ${deathAnimationDuration}мс")
        } else {
            android.util.Log.d("GameView", "Игрок уже мертв, анимация смерти активна или уровень завершен, gameOver() пропущен")
        }
    }
    private fun respawnPlayer() {
        // На босс-уровнях: при наличии жизней — полный рестарт, при нуле — экран GAME OVER
        if (isBossLevel) {
            if (lives > 0) {
                restartCurrentLevel()
                return
            }
            // если жизней нет, продолжаем в ветку GAME OVER ниже
        }
        if (lives > 0) {
            // 🎮 НОВАЯ ЛОГИКА: Мини-интро при респауне как в начале уровня
            startRespawnIntro()
            isDeadSoundPlayed = false // сбрасываем для следующей смерти
        } else {
            // 🎮 НОВАЯ ЛОГИКА: Если жизней нет, показываем GAME OVER экран
            isGameOverScreenActive = true
            gameOverStartTime = System.currentTimeMillis()
            isGameActive = false
            isGameOver = true
            
            // Останавливаем музыку уровня при game over
            if (isBossLevel) {
                stopBossMusic()
                android.util.Log.d("GameView", "🎵 Музыка босса остановлена при game over")
            } else {
                // Останавливаем обычную музыку уровня безопасно
                try {
                    mediaPlayer?.apply {
                        if (isPlaying) stop()
                        release()
                        mediaPlayer = null
                    }
                } catch (e: Exception) {
                    android.util.Log.e("GameView", "Ошибка остановки mediaPlayer: ", e)
                }
                android.util.Log.d("GameView", "🎵 Музыка уровня остановлена при game over")
            }
            
            // Полностью очищаем эффект WEED при game over
            if (isWeedModeActive || isWeedFadingOut || isWeedFadingIn) {
                isWeedModeActive = false
                isWeedFadingIn = false
                isWeedFadingOut = false
                weedOverlayAlpha = 0f
                weedRotationAngle = 0f
                stopWeedSound()
                android.util.Log.d("GameView", "🌿 Режим WEED очищен при game over")
            }
            
            // Останавливаем музыку PSILO при game over
        stickerSystem.stopPsiloMode()
            android.util.Log.d("GameView", "🎵 Музыка PSILO остановлена при game over")
            
            // Музыка FLY останавливается автоматически в stopFlyMode() выше
            android.util.Log.d("GameView", "🎵 Музыка FLY остановлена при game over")
            
            // Воспроизводим звук game_over
            if (!gameOverSoundPlayed) {
                try {
                    gameOverPlayer?.release()
                    gameOverPlayer = MediaPlayer.create(context, R.raw.game_over)
                    gameOverPlayer?.setOnCompletionListener { 
                        // По окончании звука переходим в главное меню
                        gameOverListener?.onGameOver(score, false)
                    }
                    gameOverPlayer?.start()
                    gameOverSoundPlayed = true
                    android.util.Log.d("GameView", "Музыка GAME OVER запущена")
                } catch (e: Exception) {
                    android.util.Log.e("GameView", "Ошибка воспроизведения музыки GAME OVER: ${e.message}")
                    // Если звук не удалось воспроизвести, переходим в меню через 3 секунды
                    handler.postDelayed({
                        gameOverListener?.onGameOver(score, false)
                    }, 3000L)
                }
            }
            
            isDeadSoundPlayed = false // сбрасываем для следующей смерти
        }
    }
    // 🎮 НОВАЯ ФУНКЦИЯ: Мини-интро при респауне
    private fun startRespawnIntro() {
        stickerSystem.reset() // Централизованный сброс всех эффектов
        
        // Определяем безопасную позицию для респауна
        var safeRow = deathRow
        var safeCol = deathCol
        
        // Если место смерти небезопасно, ищем ближайшую безопасную позицию
        if (deathRow >= rows || deathCol >= cols || deathRow < 5) {
            safeRow = minOf(rows - 6, maxOf(5, deathRow)) // Минимум 5 строк от начала
            safeCol = cols / 2 // По центру
        }
        
        // На босс-уровнях НЕ создаем безопасную зону из 3 рядов
        if (isBossLevel) {
            // Ищем ближайшую существующую платформу вокруг места смерти
            var targetRow = minOf(rows - 1, maxOf(0, safeRow))
            var targetCol = minOf(cols - 1, maxOf(0, safeCol))
            var found = board[targetRow][targetCol].isPlatform
            if (!found) {
                val searchRadius = 8
                outer@ for (rowOffset in -searchRadius..searchRadius) {
                    for (colOffset in -searchRadius..searchRadius) {
                        val testRow = targetRow + rowOffset
                        val testCol = targetCol + colOffset
                        if (testRow in 0 until rows && testCol in 0 until cols && board[testRow][testCol].isPlatform) {
                            targetRow = testRow
                            targetCol = testCol
                            found = true
                            break@outer
                        }
                    }
                }
            }
            // Резервный вариант — ищем вверх по тому же столбцу
            if (!found) {
                for (testRow in targetRow downTo 0) {
                    if (board[testRow][targetCol].isPlatform) {
                        targetRow = testRow
                        found = true
                        break
                    }
                }
            }
            playerRow = targetRow
            playerCol = targetCol
        } else {
        // 🏗️ Создаем 3 безопасных платформ ДО места смерти (новая схема)
        val safeStartRow = maxOf(0, safeRow - 3) // 3 строки безопасности перед местом смерти
        
        // 🧹 УДАЛЯЕМ ВСЕ СТАРЫЕ ПЛАТФОРМЫ НИЖЕ безопасной зоны
        for (lineRow in safeRow until rows) {
            for (col in 0 until cols) {
                board[lineRow][col] = Cell(false, lineRow * cellSize) // Пустые клетки
            }
        }
        
        // Создаем стартовую зону по новой схеме (как в initializeBoard)
        // Создаем 3 полностью заполненных ряда безопасности
        for (lineRow in safeStartRow until safeRow) {
            for (col in 0 until cols) {
                board[lineRow][col] = Cell(true, lineRow * cellSize, platformType = 0)
            }
        }
        
        // 📍 Устанавливаем игрока на последней из 3 безопасных платформ
        playerRow = safeRow - 1 // На последней безопасной строке перед местом смерти
        playerCol = cols / 2
        }
        offsetY = (height / 2f) - (playerRow * cellSize) // Центрируем на игроке
        
        // 🎯 СРАЗУ перемещаем игрока на новое место!
        val newStartX = leftOffset + playerCol * cellSize + (cellSize - 48f) / 2
        val newStartY = playerRow * cellSize + offsetY + (cellSize - 48f) / 2
        player.x = newStartX
        player.y = newStartY
        
        // 🎵 Воспроизводим музыку старта (пропускаем интро на босс-уровнях)
        if (isBossLevel) {
            // На босс-уровнях сразу запускаем босс-музыку
            bossMusicPosition = 0 // Сбрасываем позицию при респауне
            startBossMusic()
            android.util.Log.d("GameView", "🎵 Босс-музыка запущена сразу после респауна")
        } else {
            // На обычных уровнях воспроизводим интро-звук
        try {
            mediaPlayer?.release()
            mediaPlayer = MediaPlayer.create(context, R.raw.start).apply {
                setOnCompletionListener { 
                    it.release()
                }
                start()
            }
        } catch (e: Exception) {}
        }
        
        // 🎬 Запускаем интро-последовательность
        isStartIntroActive = true
        startIntroTime = System.currentTimeMillis()
        isGameActive = false // Пока интро не закончится
        scrollSpeed = 0f // Отключаем скролл на время интро
        
        // Очищаем врагов и сбрасываем состояния
        enemyManager.clear()
        activeBombs.clear() // Очищаем активные бомбы при респауне
        bombExplosionParticles.clear() // Очищаем частицы взрыва
        isBombExplosionActive = false
        
        // Сбрасываем позицию босса при респауне, сохраняя его здоровье
        if (isBossLevel) {
            android.util.Log.d("GameView", "🎮 Сбрасываем позицию босса при респауне для уровня $currentLevel")
            resetBossPosition()
            // Сбрасываем позицию музыки при респауне
            bossMusicPosition = 0
        }
        
        player.isDead = false
        player.deathRotation = 0f
        // 👻 ПОКАЗЫВАЕМ игрока при респауне!
        isPlayerVisible = true
        justRespawned = true
        respawnProtectionFrames = respawnProtectionDuration
        
        // Очищаем активные эффекты стикеров
        activeStickerEffects.clear()
        hasJumpSticker = false // Сбрасываем стикер прыжка
        jumpStickerMessageStartTime = 0L // Сбрасываем время сообщения
        targetScrollSpeed = baseScrollSpeed
        scrollSpeed = baseScrollSpeed
        
        // Сбрасываем экраны смерти
        isDeathCurtainActive = false
        deathCurtainProgress = 0f
        isBlackScreenActive = false
        
        // Сбрасываем состояние управления при респауне
        isFirstTap = true
        lastTappedDirection = null
        
        invalidate()
        
        // ⏰ Через паузу (как в startGameIntro) запускаем игру
        handler.postDelayed({
            isStartIntroActive = false
            isGameActive = true
            scrollSpeed = baseScrollSpeed
            targetScrollSpeed = baseScrollSpeed
            
            // Создаем игрока и ставим в правильную позицию
            val startX = leftOffset + playerCol * cellSize + (cellSize - 48f) / 2 // 48f = player.size
            val startY = playerRow * cellSize + offsetY + (cellSize - 48f) / 2
            player = Player(startX, startY)
            player.turnUp()
            
            updatePlayerPosition()
            startGameLoop()
            invalidate()
            
            // 🎮 ПОКАЗЫВАЕМ КНОПКИ УПРАВЛЕНИЯ после создания игрока (только если не используются свайпы)!
            controlsListener?.onControlsEnableChanged(!useSwipeControls)
        }, startIntroDuration) // 2 секунды как в оригинале
    }

    fun restart() {
        stickerSystem.reset() // Централизованный сброс всех эффектов
        isGameOver = false
        score = 0
        lastLifeBonusScore = 0 // Сбрасываем счётчик бонусных жизней
        // minReachedRow удалена
        isFirstTap = true
        lastTappedDirection = null
        isProcessingTap = false
        respawnProtectionFrames = 0 // Сбрасываем защиту
        enemyManager.clear()
        stickerSystem.clearBombs() // Очищаем активные бомбы при перезапуске
        bombExplosionParticles.clear() // Очищаем частицы взрыва
        isBombExplosionActive = false
        lastUpdateTime = System.currentTimeMillis()
        
        initializeBoard(cellSize)
    }

    fun setGameOverListener(listener: GameOverListener) {
        gameOverListener = listener
    }

    fun setControlsListener(listener: ControlsListener) {
        controlsListener = listener
    }

    /**
     * Обновляет настройки игры без перезапуска
     */
    fun updateSettings() {
        val prefs = context.getSharedPreferences(SettingsActivity.PREFS_NAME, Context.MODE_PRIVATE)
        canJumpOverGaps = prefs.getBoolean(SettingsActivity.KEY_JUMP_OVER_GAPS, false)
        val newUseSwipeControls = prefs.getBoolean(SettingsActivity.KEY_SWIPE_CONTROLS, true) // По умолчанию включены свайпы
        // Неуязвимость (секретные настройки)
        isInvulnerabilityEnabled = prefs.getBoolean(DeveloperActivity.KEY_INVULNERABILITY, false)
        
        if (newUseSwipeControls != useSwipeControls) {
            useSwipeControls = newUseSwipeControls
            // Обновляем видимость кнопок только если игра активна
            if (isGameActive) {
                controlsListener?.onControlsEnableChanged(!useSwipeControls)
            }
        }
        
        // Обновляем скорость скролла
        val scrollSpeedPercent = prefs.getInt(SettingsActivity.KEY_SCROLL_SPEED, 100)
        baseScrollSpeed = scrollSpeedPercent / 100f
        // Обновляем текущую скорость только если она равна базовой (не изменена эффектами)
        if (targetScrollSpeed == baseScrollSpeed || targetScrollSpeed == 1f) {
            targetScrollSpeed = baseScrollSpeed
            scrollSpeed = baseScrollSpeed
        }
    }

    fun resetGame() {
        stickerSystem.reset() // Централизованный сброс всех эффектов
        score = 0
        lastLifeBonusScore = 0 // Сбрасываем счётчик бонусных жизней
        // minReachedRow удалена
        isGameOver = false
        lives = 3
        
        // Читаем отладочную настройку стартового уровня
        val prefs = context.getSharedPreferences(SettingsActivity.PREFS_NAME, Context.MODE_PRIVATE)
        val debugStartLevel = prefs.getInt(SettingsActivity.KEY_DEBUG_START_LEVEL, 1)
        currentLevel = debugStartLevel
        android.util.Log.d("GameView", "🎯 Отладочный стартовый уровень (reset): $currentLevel")
        
        isLevelComplete = false
        isFirstTap = true
        lastTappedDirection = null
        respawnProtectionFrames = 0 // Сбрасываем защиту
        player = Player(0f, 0f)
        // 👻 СКРЫВАЕМ игрока до правильного позиционирования!
        isPlayerVisible = false
        playerRow = rows - 1
        playerCol = cols / 2
        offsetY = (height / 2f) - (playerRow * cellSize)
        scrollSpeed = baseScrollSpeed
        targetScrollSpeed = baseScrollSpeed
        enemyManager.clear()
        activeBombs.clear() // Очищаем активные бомбы при сбросе игры
        bombExplosionParticles.clear() // Очищаем частицы взрыва
        isBombExplosionActive = false
        lastUpdateTime = System.currentTimeMillis()
        
        // Сбрасываем экран GAME OVER
        isGameOverScreenActive = false
        gameOverSoundPlayed = false
        gameOverPlayer?.release()
        gameOverPlayer = null
        
        // Сбрасываем автозавершение через STAGE END
        isAutoCompleteActive = false
        scoreAnimationActive = false // Сбрасываем анимацию очков
        visualScore = score // Синхронизируем визуальный счетчик
        scorePlayer?.release()
        scorePlayer = null
        
        initializeBoard(cellSize)
        
        // Сбрасываем фон на первый уровень
        if (width > 0 && height > 0) {
            initializeBackground()
        }
        
        invalidate()
    }

    private fun startGameLoop() {
        handler.post(object : Runnable {
            override fun run() {
                if (!isAttachedToWindow) return // Не выполнять, если View уничтожена
                if (isGameActive && !isPaused) {
                    update()
                    invalidate()
                    handler.postDelayed(this, 16) // ~60 FPS
                } else if (isPaused) {
                    // Если игра на паузе, но цикл все еще активен, просто перерисовываем экран
                    invalidate()
                    handler.postDelayed(this, 16) // ~60 FPS
                } else if (isDeathAnimationActive || isDeathCurtainActive || isBlackScreenActive) {
                    // Если идет анимация смерти, обновляем только анимацию
                    update()
                    invalidate()
                    handler.postDelayed(this, 16) // ~60 FPS
                }
            }
        })
    }

    fun startGameIntro() {
        // 🎮 СКРЫВАЕМ КНОПКИ УПРАВЛЕНИЯ в начале игры!
        controlsListener?.onControlsEnableChanged(false)
        
        // Читаем отладочную настройку стартового уровня
        val prefs = context.getSharedPreferences(SettingsActivity.PREFS_NAME, Context.MODE_PRIVATE)
        val debugStartLevel = prefs.getInt(SettingsActivity.KEY_DEBUG_START_LEVEL, 1)
        currentLevel = debugStartLevel
        displayLevel = 1 // Сброс отображаемого номера уровня при старте новой игры
        android.util.Log.d("GameView", "🎯 Отладочный стартовый уровень: $currentLevel")
        
        // Проверяем, является ли это уровнем босса
        isBossLevel = isBossLevel(currentLevel)
        android.util.Log.d("GameView", "🔍 Проверка босса в startGameIntro: currentLevel=$currentLevel, isBossLevel=$isBossLevel")
        
        // НЕ создаем босса здесь - создадим его ПОСЛЕ позиционирования игрока
            boss = null
            bossProjectiles.clear()
        
        // ПОЛНАЯ ОЧИСТКА всех состояний перед стартом
        stopAllSounds() // Останавливаем ВСЕ звуки
        
        // Инициализируем SoundPool для игровых звуков
        initGameSoundPool()
        
        // Очищаем WEED оверлей
        weedOverlayBitmap?.recycle()
        weedOverlayBitmap = null
        
        // Сбрасываем вращение WEED фона
        weedRotationAngle = 0f
        
        // Сбрасываем все флаги анимаций
        isPlayerTransferActive = false
        isCurtainActive = false
        curtainProgress = 0f
        
        // Сбрасываем состояние игры
        score = 0
        lastLifeBonusScore = 0 // Сбрасываем счётчик бонусных жизней
        // minReachedRow удалена
        isGameOver = false
        isGameOverScreenActive = false // Сбрасываем экран GAME OVER
        gameOverSoundPlayed = false // Сбрасываем флаг музыки GAME OVER
        gameOverPlayer?.release() // Останавливаем музыку GAME OVER
        gameOverPlayer = null
        isGameActive = false // Активируем только после интро
        
        // Сбрасываем состояние управления для нового старта игры
        isFirstTap = true
        lastTappedDirection = null
        // 👻 СКРЫВАЕМ игрока до создания и позиционирования!
        isPlayerVisible = false
        playerRow = rows - 1
        playerCol = cols / 2
        offsetY = (height / 2f) - (playerRow * cellSize)
        scrollSpeed = 0f // Отключаем скролл на время интро
        targetScrollSpeed = baseScrollSpeed // Устанавливаем нормальную целевую скорость
        isDeathCurtainActive = false
        deathCurtainProgress = 0f
        justRespawned = false
        // Генерируем уровень только сейчас!
        initializeBoard(cellSize)
        
        // Инициализируем фон для нового старта
        if (width > 0 && height > 0) {
            initializeBackground()
        }
        
        isStartIntroActive = true
        startIntroTime = System.currentTimeMillis()
        startSoundPlayed = false
        invalidate()
        // Воспроизводим звук старта (пропускаем интро на босс-уровнях)
        if (isBossLevel) {
            // На босс-уровнях сразу запускаем босс-музыку
            bossMusicPosition = 0 // Сбрасываем позицию при старте игры
            startBossMusic()
            android.util.Log.d("GameView", "🎵 Босс-музыка запущена сразу при старте игры")
            startSoundPlayed = true
        } else {
            // На обычных уровнях воспроизводим интро-звук
        try {
            mediaPlayer?.release()
            mediaPlayer = MediaPlayer.create(context, R.raw.start).apply {
                setOnCompletionListener { 
                    it.release()
                }
                start()
            }
            startSoundPlayed = true
        } catch (e: Exception) {}
        }
        // Через паузу запускаем игру
        handler.postDelayed({
            isStartIntroActive = false
            isGameActive = true
            scrollSpeed = baseScrollSpeed
            targetScrollSpeed = baseScrollSpeed
            justRespawned = true
            
            // Ставим игрока
            val startX = leftOffset + playerCol * cellSize + (cellSize - player.size) / 2
            val startY = playerRow * cellSize + offsetY + (cellSize - player.size) / 2
            player = Player(startX, startY)
            player.turnUp()
            
            // 👻 ПОКАЗЫВАЕМ игрока ТОЛЬКО после создания и позиционирования!
            isPlayerVisible = true
            
            // Создаем босса ПОСЛЕ создания игрока, если это уровень с боссом
            if (isBossLevel) {
                android.util.Log.d("GameView", "🎮 Создаем босса ПОСЛЕ создания игрока для уровня $currentLevel")
                createBoss()
            }
            
            if (board[playerRow][playerCol].isPlatform) {
                updatePlayerPosition()
                invalidate()
                startGameLoop()
            }
            
            // 🎮 ПОКАЗЫВАЕМ КНОПКИ УПРАВЛЕНИЯ после создания игрока (только если не используются свайпы)!
            controlsListener?.onControlsEnableChanged(!useSwipeControls)
        }, startIntroDuration)
    }
    fun handleDirectionButton(direction: Player.Direction) {
        if (isProcessingTap || isGameOver || isDeathAnimationActive || isDeathCurtainActive || isBlackScreenActive || player.isMoving || stickerSystem.isFlyActive() || isAutoCompleteActive) return // Блокируем в режиме полета, автозавершения и смерти

        
        val currentTime = System.currentTimeMillis()
        if (currentTime - lastTapTime < tapTimeout) return
        
        isProcessingTap = true
        lastTapTime = currentTime
        
        android.util.Log.d("GameView", "Направление: $direction, lastTapped: $lastTappedDirection, isFirstTap: $isFirstTap")

        if (lastTappedDirection == direction && !isFirstTap) {
            // Второе нажатие в том же направлении - движение по платформе
            when (direction) {
                Player.Direction.UP -> {
                    val newRow = playerRow - 1
                    if (newRow >= 0 && board.getOrNull(newRow)?.getOrNull(playerCol)?.isPlatform == true) {
                        playerRow = newRow
                        updatePlayerPosition()
                    }
                }
                Player.Direction.DOWN -> {
                    val newRow = playerRow + 1
                    if (newRow < rows && board.getOrNull(newRow)?.getOrNull(playerCol)?.isPlatform == true) {
                        playerRow = newRow
                        updatePlayerPosition()
                    }
                }
                Player.Direction.LEFT -> {
                    val newCol = playerCol - 1
                    if (newCol >= 0 && board.getOrNull(playerRow)?.getOrNull(newCol)?.isPlatform == true) {
                        playerCol = newCol
                        updatePlayerPosition()
                    }
                }
                Player.Direction.RIGHT -> {
                    val newCol = playerCol + 1
                    if (newCol < cols && board.getOrNull(playerRow)?.getOrNull(newCol)?.isPlatform == true) {
                        playerCol = newCol
                        updatePlayerPosition()
                    }
                }
            }
        } else {
            // Первое нажатие или смена направления - только поворот
            when (direction) {
                Player.Direction.UP -> player.turnUp()
                Player.Direction.DOWN -> player.turnDown()
                Player.Direction.LEFT -> player.turnLeft()
                Player.Direction.RIGHT -> player.turnRight()
            }
            lastTappedDirection = direction
            isFirstTap = false
        }
        
        // Сбрасываем флаг обработки нажатия сразу для лучшей отзывчивости
        isProcessingTap = false
    }

    /**
     * Создает частицы реактивной струи
     */
    private fun createJetParticles() {
        if (!stickerSystem.isFlyActive()) return
        
        // Позиция реактивной струи (под персонажем, чуть дальше)
        val jetX = player.x + player.size / 2f
        val jetY = player.y + player.size + 20f
        
        // Создаем несколько частиц с разными параметрами
        for (i in 0..2) {
            val particle = JetParticle(
                x = jetX + (Math.random() * 20f - 10f).toFloat(), // Случайное смещение по X
                y = jetY,
                velocityX = (Math.random() * 100f - 50f).toFloat(), // Случайная скорость по X
                velocityY = 200f + (Math.random() * 100f).toFloat(), // Скорость вниз
                alpha = 1f,
                scale = 0.5f + (Math.random() * 1f).toFloat(),
                life = 300f + (Math.random() * 200f).toFloat(), // Жизнь 300-500мс
                maxLife = 500f
            )
            jetParticles.add(particle)
        }
    }
    
    /**
     * Обновляет частицы реактивной струи
     */
    private fun updateJetParticles(deltaTime: Float) {
        if (stickerSystem.isFlyActive()) {
            // Создаем новые частицы
            createJetParticles()
        }
        
        // Обновляем существующие частицы
        jetParticles.forEach { particle ->
            particle.update(deltaTime)
        }
        
        // Удаляем неактивные частицы
        jetParticles.removeAll { !it.isActive() }
    }
    
    /**
     * Запускает анимацию прыжка
     */
    private fun startJumpAnimation() {
        player = player.copy(
            jumpAnimationActive = true,
            jumpAnimationStartTime = System.currentTimeMillis()
        )
    }
    fun handleJumpButton() {
        if (isProcessingTap || isGameOver || isDeathAnimationActive || isDeathCurtainActive || isBlackScreenActive || player.isMoving || stickerSystem.isFlyActive() || isAutoCompleteActive) return // Блокируем в режиме полета, автозавершения и смерти

        val currentTime = System.currentTimeMillis()
        if (currentTime - lastTapTime < tapTimeout) return
        isProcessingTap = true
        lastTapTime = currentTime
        

        
        // Определяем направление прыжка
        val (rowDelta, colDelta) = when (player.direction) {
            Player.Direction.UP -> Pair(-1, 0)
            Player.Direction.DOWN -> Pair(1, 0)
            Player.Direction.LEFT -> Pair(0, -1)
            Player.Direction.RIGHT -> Pair(0, 1)
        }
        var jumpRow = playerRow
        var jumpCol = playerCol
        var targetRow = playerRow
        var targetCol = playerCol
        // Проверяем режим свободного прыжка (настройки, стикер или WEED эффект)
        val jumpModeActive = canJumpOverGaps || hasJumpSticker || stickerSystem.isWeedActive()
        
        android.util.Log.d("GameView", "Прыжок: canJumpOverGaps=$canJumpOverGaps, hasJumpSticker=$hasJumpSticker, isWeedModeActive=${stickerSystem.isWeedActive()}, jumpModeActive=$jumpModeActive")
        
        // Ищем следующую платформу в направлении прыжка
        if (jumpModeActive) {
            // Режим свободного прыжка - сначала проверяем обычный прыжок на 2 клетки
            val normalJumpRow = playerRow + rowDelta * 2
            val normalJumpCol = playerCol + colDelta * 2
            
            if (normalJumpRow in 0 until rows && normalJumpCol in 0 until cols && 
                board[normalJumpRow][normalJumpCol].isPlatform) {
                // Обычный прыжок на 2 клетки возможен
                targetRow = normalJumpRow
                targetCol = normalJumpCol
                val jumpSource = when {
                    stickerSystem.isWeedActive() -> "WEED эффект"
                    hasJumpSticker -> "стикер JUMP"
                    canJumpOverGaps -> "настройки"
                    else -> "неизвестно"
                }
                android.util.Log.d("GameView", "Режим длинных прыжков ($jumpSource): выполняем обычный прыжок на 2 клетки")
            } else {
                // Ищем первую платформу дальше 2 клеток
                var searchRow = playerRow + rowDelta * 3 // Начинаем с 3-й клетки
                var searchCol = playerCol + colDelta * 3
                while (searchRow in 0 until rows && searchCol in 0 until cols) {
                    if (board[searchRow][searchCol].isPlatform) {
                        targetRow = searchRow
                        targetCol = searchCol
                        val jumpSource = when {
                            stickerSystem.isWeedActive() -> "WEED эффект"
                            hasJumpSticker -> "стикер JUMP"
                            canJumpOverGaps -> "настройки"
                            else -> "неизвестно"
                        }
                        android.util.Log.d("GameView", "Режим длинных прыжков ($jumpSource): найдена платформа на расстоянии ${kotlin.math.abs(targetRow - playerRow) + kotlin.math.abs(targetCol - playerCol)} клеток")
                        break
                    }
                    searchRow += rowDelta
                    searchCol += colDelta
                }
            }
        } else {
            // Обычный прыжок - только на 2 клетки
            targetRow = playerRow + rowDelta * 2
            targetCol = playerCol + colDelta * 2
        }
        // Проверяем возможность прыжка
        if (targetRow in 0 until rows && targetCol in 0 until cols &&
            (jumpModeActive || board[targetRow][targetCol].isPlatform)) {
            
            // Дополнительная проверка безопасности во время ZOOM эффекта
            if (stickerSystem.isZoomActive() && !jumpModeActive) {
                // Во время ZOOM проверяем, что целевая позиция действительно безопасна
                if (!board[targetRow][targetCol].isPlatform) {
                    android.util.Log.d("GameView", "🔍 ZOOM: Прыжок заблокирован - целевая позиция небезопасна, фаза: ${stickerSystem.getZoomPhase()}")
                    postDelayed({ isProcessingTap = false }, tapTimeout)
                    return
                }
            }
            

            
            // Вычисляем дистанцию прыжка
            val jumpDistance = kotlin.math.abs(targetRow - playerRow) + kotlin.math.abs(targetCol - playerCol)
            
            playerRow = targetRow
            playerCol = targetCol
            player.isWalking = false
            player.walkFrame = 0
            updatePlayerPosition()
            
            // Запускаем анимацию прыжка
            startJumpAnimation()
            
            // Стикер прыжка отключается только при "длинном" прыжке (более 2 клеток)
            if (hasJumpSticker && jumpDistance > 2) {
                hasJumpSticker = false
                android.util.Log.d("GameView", "Стикер JUMP использован при длинном прыжке (дистанция: $jumpDistance) и отключен!")
            } else if (hasJumpSticker) {
                android.util.Log.d("GameView", "Короткий прыжок (дистанция: $jumpDistance ≤ 2) - стикер JUMP остается активным")
            }
            
            // Логируем использование WEED эффекта для прыжков
            if (stickerSystem.isWeedActive() && jumpDistance > 2) {
                android.util.Log.d("GameView", "🌿 WEED эффект обеспечил длинный прыжок (дистанция: $jumpDistance) - эффект продолжает действовать!")
            } else if (stickerSystem.isWeedActive()) {
                android.util.Log.d("GameView", "🌿 WEED эффект активен - выполнен обычный прыжок (дистанция: $jumpDistance)")
            }
            
            // --- Звук прыжка (обычный или длинный в зависимости от дистанции) ---
            try {
                // Проверяем и переинициализируем звуки при необходимости
                if (gameSoundPool == null || jumpSoundId <= 0 || jumpLongSoundId <= 0) {
                    android.util.Log.d("GameView", "🔊 Переинициализация звуков перед воспроизведением прыжка")
                    initGameSoundPool()
                }
                
                if (jumpDistance > 2) {
                    // Длинный прыжок - используем jump_long.wav
                    gameSoundPool?.play(jumpLongSoundId, 1f, 1f, 1, 0, 1f)
                    android.util.Log.d("GameView", "Воспроизведен звук длинного прыжка через SoundPool (дистанция: $jumpDistance)")
                } else {
                    // Обычный прыжок - используем jump.wav
                    gameSoundPool?.play(jumpSoundId, 1f, 1f, 1, 0, 1f)
                    android.util.Log.d("GameView", "Воспроизведен звук обычного прыжка через SoundPool (дистанция: $jumpDistance)")
                }
            } catch (e: Exception) {
                android.util.Log.e("GameView", "Ошибка воспроизведения звука прыжка: ${e.message}")
                // При ошибке пытаемся переинициализировать звуки
                initGameSoundPool()
            }
        }
        // Сбрасываем флаг обработки нажатия сразу для лучшей отзывчивости
        isProcessingTap = false
    }

    /**
     * Частица реактивной струи
     */
    data class JetParticle(
        var x: Float,
        var y: Float,
        var velocityX: Float,
        var velocityY: Float,
        var alpha: Float,
        var scale: Float,
        var life: Float,
        var maxLife: Float
    ) {
        fun update(deltaTime: Float) {
            x += velocityX * deltaTime
            y += velocityY * deltaTime
            life -= deltaTime * 1000f // Уменьшаем жизнь в миллисекундах
            alpha = (life / maxLife).coerceIn(0f, 1f)
        }
        
        fun isActive(): Boolean = life > 0f
    }

    data class Player(
        var x: Float,
        var y: Float,
        var direction: Direction = Direction.RIGHT,
        var isJumping: Boolean = false,
        var isDead: Boolean = false,
        var deathRotation: Float = 0f,
        var currentRotation: Float = 0f,
        var targetRotation: Float = 0f,
        var isRotating: Boolean = false,
        var rotationStartTime: Long = 0L,
        val rotationDuration: Long = 200L, // Длительность анимации поворота в миллисекундах
        // Добавляем параметры для плавного движения
        var startX: Float = 0f,
        var startY: Float = 0f,
        var targetX: Float = 0f,
        var targetY: Float = 0f,
        var isMoving: Boolean = false,
        var moveStartTime: Long = 0L,
        val moveDuration: Long = 300L, // Длительность анимации движения в миллисекундах
        // Добавляем параметры для анимации шагов
        var isWalking: Boolean = false,
        var walkFrame: Int = 0,
        var walkStartTime: Long = 0L, // Время начала анимации
        val walkDuration: Long = 500L, // Длительность всей анимации (пол секунды)
        // Добавляем параметры для анимации прыжка
        var jumpScale: Float = 1.0f,
        var jumpAnimationActive: Boolean = false,
        var jumpAnimationStartTime: Long = 0L,
        // Добавляем параметры для анимации FLY
        var flyScale: Float = 1.0f,
        var flyAnimationActive: Boolean = false,
        var flyAnimationStartTime: Long = 0L
    ) {
        enum class Direction {
            UP, DOWN, LEFT, RIGHT
        }

        val size = 48f // Размер игрока
        
        companion object {
            const val JUMP_ANIMATION_DURATION = 300L // 300мс на анимацию прыжка
            const val JUMP_SCALE_MAX = 1.3f // Максимальное увеличение при прыжке
            const val FLY_ANIMATION_DURATION = 500L // 500мс на цикл анимации FLY
            const val FLY_SCALE_MAX = 1.2f // Максимальное увеличение в режиме FLY
        }

        fun update(currentTime: Long) {
            // Обновление поворота
            if (isRotating) {
                val rotationProgress = (currentTime - rotationStartTime) / rotationDuration.toFloat()
                if (rotationProgress >= 1f) {
                    currentRotation = targetRotation
                    isRotating = false
                } else {
                    currentRotation = lerp(currentRotation, targetRotation, rotationProgress)
                }
            }

            // Обновление движения
            if (isMoving) {
                val moveTime = currentTime - moveStartTime
                Log.d("GameView", "Движение: moveTime=$moveTime, moveDuration=$moveDuration")
                
                if (moveTime >= moveDuration) {
                    // Движение завершено
                    x = targetX
                    y = targetY
                    isMoving = false
                    isWalking = false // Отключаем анимацию ходьбы
                    walkFrame = 0
                } else {
                    // Продолжаем движение
                    val progress = moveTime / moveDuration.toFloat()
                    x = lerp(startX, targetX, progress)
                    y = lerp(startY, targetY, progress)
                    
                    // Обновляем кадр анимации каждые 150мс
                    val walkTime = moveTime % 150
                    if (walkTime < 75) {
                        walkFrame = 1
                    } else {
                        walkFrame = 2
                    }
                    Log.d("GameView", "Смена кадра на: $walkFrame")
                }
            }

            // Обновление анимации прыжка
            if (jumpAnimationActive) {
                val elapsed = currentTime - jumpAnimationStartTime
                val progress = (elapsed.toFloat() / JUMP_ANIMATION_DURATION).coerceIn(0f, 1f)
                
                // Плавное увеличение и уменьшение масштаба
                jumpScale = 1.0f + (JUMP_SCALE_MAX - 1.0f) * kotlin.math.sin(progress * Math.PI).toFloat()
                
                if (progress >= 1f) {
                    // Анимация завершена
                    jumpAnimationActive = false
                    jumpScale = 1.0f
                }
            }
            
            // Обновление анимации FLY (циклическая анимация)
            if (flyAnimationActive) {
                val elapsed = currentTime - flyAnimationStartTime
                val progress = (elapsed.toFloat() / FLY_ANIMATION_DURATION).coerceIn(0f, 1f)
                
                // Циклическое увеличение и уменьшение масштаба
                flyScale = 1.0f + (FLY_SCALE_MAX - 1.0f) * kotlin.math.sin(progress * Math.PI * 2).toFloat()
            }
            
            // Обновление анимации смерти
            if (isDead) {
                deathRotation += 5f
                if (deathRotation >= 360f) {
                    deathRotation = 0f
                }
            }
        }

        fun turnUp() {
            if (direction != Direction.UP) {
                direction = Direction.UP
                targetRotation = 0f
                startRotation()
            }
        }

        fun turnDown() {
            if (direction != Direction.DOWN) {
                direction = Direction.DOWN
                targetRotation = 180f
                startRotation()
            }
        }

        fun turnLeft() {
            if (direction != Direction.LEFT) {
                direction = Direction.LEFT
                targetRotation = 270f
                startRotation()
            }
        }

        fun turnRight() {
            if (direction != Direction.RIGHT) {
                direction = Direction.RIGHT
                targetRotation = 90f
                startRotation()
            }
        }

        private fun startRotation() {
            isRotating = true
            rotationStartTime = System.currentTimeMillis()
            // Нормализуем углы для кратчайшего поворота
            while (targetRotation - currentRotation > 180) targetRotation -= 360
            while (targetRotation - currentRotation < -180) targetRotation += 360
        }


    }
    private fun initializeBoard(cellSize: Float) {
        this.cellSize = cellSize
        
        // Сбрасываем отслеживание позиций стикеров WEED и PSILO для нового уровня
        lastWeedStickerRow = -1
        lastPsiloStickerRow = -1
        
        // Проверяем, является ли это уровень с боссом
        val isBossLevelNow = isBossLevel(currentLevel)
        
        board = Array(rows) { row ->
            Array(cols) { col ->
                when {
                    // Финальная область (строки 0-13) - чередующиеся платформы: 1 фиолетовая, 1 зеленая, 1 красная (снизу вверх)
                    row in 0..13 -> {
                        val platformType = when (row) {
                            0 -> 1   // Красная (строка 0) - самый верх
                            1 -> 2   // Зеленая (строка 1)
                            2 -> 0   // Фиолетовая (строка 2)
                            3 -> 1   // Красная (строка 3)
                            4 -> 2   // Зеленая (строка 4)
                            5 -> 0   // Фиолетовая (строка 5)
                            6 -> 1   // Красная (строка 6)
                            7 -> 2   // Зеленая (строка 7)
                            8 -> 0   // Фиолетовая (строка 8)
                            9 -> 1   // Красная (строка 9)
                            10 -> 2  // Зеленая (строка 10)
                            11 -> 0  // Фиолетовая (строка 11)
                            12 -> 1  // Красная (строка 12)
                            13 -> 0  // Фиолетовая (строка 13) - самый низ
                            else -> 0 // На всякий случай
                        }
                        Cell(true, row * cellSize, isFinalPlatform = true, platformType = platformType)
                    }
                    // Уровень с боссом - сплошные зеленые платформы
                    isBossLevelNow -> Cell(true, row * cellSize, platformType = 2) // 2 = green
                    // Остальные платформы
                    else -> Cell(false, row * cellSize, platformType = 0)
                }
            }
        }

        // Для уровней с боссами не генерируем дополнительные платформы - они уже сплошные
        if (!isBossLevelNow) {
            android.util.Log.d("GameView", "🎲 Генерируем обычный уровень $currentLevel")
            
            // Генерируем платформы с проверкой проходимости
            var attempts = 0
            val maxAttempts = 10
            var isLevelValid = false

            while (!isLevelValid && attempts < maxAttempts) {
                attempts++
                android.util.Log.d("GameView", "🎲 Попытка генерации уровня #$attempts")
                
                // Очищаем предыдущую генерацию, НЕ ТРОГАЯ финальную область (строки 0-13)
                for (row in 14 until rows) {
                    for (col in 0 until cols) {
                        board[row][col] = Cell(false, row * cellSize, platformType = 0)
                    }
                }

            // Генерируем платформы по всему основному уровню (от финальной области до стартовой зоны)
            for (row in 14 until rows - 3) {
                val platformCount = (2..4).random() // Уменьшаем количество платформ для разряженности
                val positions = (0 until cols).toMutableList()
                positions.shuffle()
                // Определяем цвет для всей линии (чередуем: красная, зеленая, красная, зеленая...)
                val lineType = if ((row - 14) % 2 == 0) 1 else 2 // 1=red, 2=green
                for (i in 0 until platformCount) {
                    if (positions.isNotEmpty()) {
                        val col = positions.removeAt(0)
                        board[row][col] = Cell(true, row * cellSize, platformType = lineType)
                    }
                }
            }

            // Гарантированные платформы в конце уровня
            // Линия 149 (rows - 1): 4 платформы по центру
            val centerStart = (cols / 2) - 2
            for (col in centerStart until centerStart + 4) {
                if (col in 0 until cols) {
                    board[rows - 1][col] = Cell(true, (rows - 1) * cellSize, platformType = 0)
                }
            }
            
            // Линия 148 (rows - 2): 4 платформы по центру
            for (col in centerStart until centerStart + 4) {
                if (col in 0 until cols) {
                    board[rows - 2][col] = Cell(true, (rows - 2) * cellSize, platformType = 0)
                }
            }
            
            // Линия 147 (rows - 3): полностью заполнена
            for (col in 0 until cols) {
                board[rows - 3][col] = Cell(true, (rows - 3) * cellSize, platformType = 0)
            }
            


            // Проверяем проходимость
            isLevelValid = isLevelPassable()
            android.util.Log.d("GameView", "🎲 Результат проверки проходимости: ${if (isLevelValid) "✅ ПРОХОДИМ" else "❌ НЕПРОХОДИМ"}")
        }

        // Если не удалось создать проходимый уровень, создаем базовый проходимый уровень
        if (!isLevelValid) {
            android.util.Log.d("GameView", "⚠️ Не удалось создать проходимый уровень за $maxAttempts попыток, создаем базовый уровень")
            createBasicPassableLevel()
        } else {
            android.util.Log.d("GameView", "✅ Уровень успешно сгенерирован за $attempts попыток")
        }
        } // Закрываем блок для обычных уровней

        // Генерируем стикеры на платформах (только для обычных уровней)
        if (!isBossLevelNow) {
            generateStickers()
        } else {
            generateBioStickersForBossLevel()
        }

        // Устанавливаем начальную позицию игрока
        playerRow = rows - 1
        playerCol = cols / 2
        offsetY = (height / 2f) - (playerRow * cellSize)
        updatePlayerPosition()
    }

    /**
     * Генерирует платформы с системой островков и динамической плотностью
     */
    private fun generateIslandPlatforms() {
        android.util.Log.d("GameView", "🏝️ Генерируем платформы с системой островков")
        var currentRow = 14 // Начинаем после финальной области
        while (currentRow < rows - 3) { // Останавливаемся перед стартовой зоной
            // Определяем зону и её параметры (игрок движется снизу вверх)
            val zone = when {
                currentRow in 14..50 -> "начальная" // Игрок начинает здесь (низ уровня)
                currentRow in 51..120 -> "средняя" // Середина уровня
                else -> "конечная" // Ближе к финальной области (верх уровня)
            }
            val (islandSize, gapSize) = when (zone) {
                "начальная" -> ((3..4).random() to (0..1).random())
                "средняя" -> ((2..3).random() to (0..1).random())
                else -> ((2..3).random() to (0..1).random())
            }
            createPlatformIsland(currentRow, islandSize)
            currentRow += islandSize + gapSize
        }
        android.util.Log.d("GameView", "🏝️ Генерация островков завершена")
    }

    /**
     * Создает островок платформ в указанной строке
     */
    private fun createPlatformIsland(row: Int, size: Int) {
        for (islandRow in row until minOf(row + size, rows - 3)) {
            val platformCount = when {
                islandRow in 14..50 -> (4..5).random() // Больше платформ в начале (где игрок стартует)
                islandRow in 51..120 -> (3..4).random() // Среднее количество в середине
                else -> (2..3).random() // Меньше платформ ближе к финалу
            }
            val positions = (0 until cols).toMutableList()
            positions.shuffle()
            for (i in 0 until platformCount) {
                if (positions.isNotEmpty()) {
                    val col = positions.removeAt(0)
                    val type = (1..2).random()
                    board[islandRow][col] = Cell(true, islandRow * cellSize, platformType = type)
                }
            }
        }
    }

    /**
     * Проверяет проходимость уровня
     * 
     * Алгоритм:
     * 1. Проходим по каждой строке уровня снизу вверх (игрок движется вверх)
     * 2. Для каждой строки ищем хотя бы одну платформу
     * 3. Для каждой найденной платформы проверяем возможность прыжка на предыдущую строку (вверх)
     * 4. Прыжок возможен, если в предыдущей строке есть платформа на расстоянии ≤ 2 клетки
     * 5. Если хотя бы одна платформа в строке позволяет прыжок - строка проходима
     * 6. Если ни одна платформа в строке не позволяет прыжок - уровень непроходим
     * 
     * @return true если уровень проходим, false если есть непроходимые участки
     */
    private fun isLevelPassable(): Boolean {
        // Проходим по каждой строке уровня снизу вверх (игрок движется вверх)
        for (row in (rows - 2) downTo 1) {
            var hasValidJump = false // Флаг: найдена ли платформа с возможностью прыжка в этой строке
            
            // Проверяем каждую колонку в текущей строке
            for (col in 0 until cols) {
                // Если в этой позиции есть платформа
                if (board[row][col].isPlatform) {
                    val previousRow = row - 1 // Предыдущая строка (куда прыгаем вверх)
                    
                    // Проверяем, что предыдущая строка существует
                    if (previousRow >= 0) {
                        // Проверяем все возможные позиции приземления в предыдущей строке
                        for (landingCol in 0 until cols) {
                            // Если в позиции приземления есть платформа
                            if (board[previousRow][landingCol].isPlatform) {
                                // Проверяем горизонтальное расстояние между платформами
                                val horizontalDistance = abs(col - landingCol)
                                
                                // Максимальное расстояние для прыжка - 2 клетки
                                if (horizontalDistance <= 2) {
                                    hasValidJump = true // Найдена платформа с возможностью прыжка
                                    break // Выходим из цикла проверки позиций приземления
                                }
                            }
                        }
                    }
                }
                
                // Если уже найдена платформа с возможностью прыжка, можно не проверять остальные
                if (hasValidJump) break
            }
            
            // Если в текущей строке нет ни одной платформы с возможностью прыжка
            if (!hasValidJump) {
                android.util.Log.d("GameView", "❌ Уровень непроходим: строка $row не имеет платформ с возможностью прыжка вверх")
                return false // Уровень непроходим
            }
        }
        
        android.util.Log.d("GameView", "✅ Уровень проходим: все строки имеют платформы с возможностью прыжка вверх")
        return true // Все строки проходимы
    }

    /**
     * Создает базовый проходимый уровень в виде лестницы
     * 
     * Используется как fallback, когда случайная генерация не смогла создать проходимый уровень.
     * 
     * Алгоритм лестницы с пропусками:
     * - Начинаем со строки 14 (после финальной области 0-13)
     * - В каждой строке создаем 2 платформы подряд
     * - Позиция платформ сдвигается на 1 клетку вправо каждые 2 строки
     * - Каждая вторая строка остается пустой (пропуск)
     * - Это создает более динамичную и интересную лестницу
     * 
     * Пример лестницы с пропусками (P = платформа, . = пусто):
     * Строка 14: . . P P . . .  (платформы в позициях 0,1)
     * Строка 15: . . . . . . .  (пустая строка)
     * Строка 16: . P P . . . .  (платформы в позициях 1,2)
     * Строка 17: . . . . . . .  (пустая строка)
     * Строка 18: P P . . . . .  (платформы в позициях 2,3)
     * и т.д.
     */
    private fun createBasicPassableLevel() {
        android.util.Log.d("GameView", "🔄 Создаем базовый проходимый уровень (лестница)")
        
        // Создаем простой проходимый уровень с лестницей платформ с пропусками
        // НЕ ТРОГАЕМ финальную область (строки 0-13) и стартовую зону (последние 3 строки)
        for (row in 14 until rows - 3) {
            for (col in 0 until cols) {
                // Определяем, является ли это строкой с платформами (каждая вторая строка)
                val isPlatformRow = (row - 14) % 2 == 0
                
                if (isPlatformRow) {
                    // Создаем платформы в виде лестницы с пропусками
                    // Платформы сдвигаются на 1 клетку вправо каждые 2 строки
                    val platformStart = (row - 14) / 2
                    val platformEnd = platformStart + 2
                    
                    if (col >= platformStart && col < platformEnd) {
                        board[row][col] = Cell(true, row * cellSize)
                    } else {
                        board[row][col] = Cell(false, row * cellSize)
                    }
                } else {
                    // Пустая строка (пропуск)
                    board[row][col] = Cell(false, row * cellSize)
                }
            }
        }
        
        android.util.Log.d("GameView", "✅ Базовый проходимый уровень создан (лестница)")
    }
    /**
     * Генерирует стикеры на случайных платформах
     */
         private fun generateStickers() {
         val stickerChance = 35 // 35% шанс появления стикера на платформе
         var flyGenerated = false // Флаг для отслеживания генерации FLY стикера
         var extraLifeCount = 0 // Счетчик сгенерированных стикеров EXTRA_LIFE
         val maxExtraLifeStickers = 1 // Максимальное количество стикеров EXTRA_LIFE на уровне
         var lastWeedRow = -10 // Последняя строка с WEED стикером (начинаем с -10 чтобы первый мог появиться)
         val minWeedDistance = 8 // Минимальное расстояние между WEED стикерами (в строках)
         var lastExtraLifeRow = -10 // Последняя строка с EXTRA_LIFE стикером
         val minExtraLifeDistance = 10 // Минимальное расстояние между EXTRA_LIFE стикерами (в строках)
         var lastAlcoRow = -10 // Последняя строка с ALCO стикером
         val minAlcoDistance = 8 // Минимальное расстояние между ALCO стикерами (в строках)
         
         // Отслеживаем последние стикеры для избежания повторений
         var lastStickerType: Sticker.StickerType? = null
         var lastStickerRow = -10
         val minStickerDistance = 3 // Минимальное расстояние между одинаковыми стикерами (в строках)
         
         // Генерируем стикеры только на обычных платформах (не в финальной области)
         for (row in 5 until rows - 5) { // Избегаем начало (5 строк) и конец уровня (5 строк)
             for (col in 0 until cols) {
                 val cell = board[row][col]
                 if (cell.isPlatform && !cell.isFinalPlatform && (0..99).random() < stickerChance) {
                     // FLY стикер может появиться только во второй трети уровня (строки 50-100)
                     val isSecondThird = row in 50..100
                     
                     // Выбираем тип стикера с учетом ограничений
                     var stickerType = if (flyGenerated || !isSecondThird) {
                         Sticker.getRandomTypeExcludingFly(row)
                     } else {
                         Sticker.getRandomType(row)
                     }
                     
                     // Логируем генерацию редких стикеров для отладки
                     if (stickerType == Sticker.StickerType.CASH || stickerType == Sticker.StickerType.LUCK) {
                         android.util.Log.d("GameView", "🎯 Сгенерирован редкий стикер $stickerType на уровне $currentLevel в позиции [$row, $col]")
                     }
                     
                     // Проверяем ограничение на EXTRA_LIFE стикеры
                     if (stickerType == Sticker.StickerType.EXTRA_LIFE && extraLifeCount >= maxExtraLifeStickers) {
                         // Заменяем EXTRA_LIFE на BONUS если лимит достигнут
                         stickerType = Sticker.StickerType.BONUS
                         android.util.Log.d("GameView", "EXTRA_LIFE заменен на BONUS - достигнут лимит $maxExtraLifeStickers стикеров LIFE на уровне")
                     }
                     
                     // Проверяем расстояние для EXTRA_LIFE стикеров - они не должны быть слишком близко
                     if (stickerType == Sticker.StickerType.EXTRA_LIFE && (row - lastExtraLifeRow) < minExtraLifeDistance) {
                         // Заменяем EXTRA_LIFE на BONUS если слишком близко к предыдущему EXTRA_LIFE
                         stickerType = Sticker.StickerType.BONUS
                         android.util.Log.d("GameView", "❤️ EXTRA_LIFE заменен на BONUS - слишком близко к предыдущему EXTRA_LIFE (расстояние: ${row - lastExtraLifeRow} < $minExtraLifeDistance)")
                     }
                     
                     // Проверяем расстояние для WEED стикеров - они не должны быть слишком близко
                     if (stickerType == Sticker.StickerType.WEED && (row - lastWeedRow) < minWeedDistance) {
                         // Заменяем WEED на BONUS если слишком близко к предыдущему WEED
                         stickerType = Sticker.StickerType.BONUS
                         android.util.Log.d("GameView", "🌿 WEED заменен на BONUS - слишком близко к предыдущему WEED (расстояние: ${row - lastWeedRow} < $minWeedDistance)")
                     }
                     
                     // Проверяем расстояние для ALCO стикеров - они не должны быть слишком близко
                     if (stickerType == Sticker.StickerType.ALCO && (row - lastAlcoRow) < minAlcoDistance) {
                         // Заменяем ALCO на BONUS если слишком близко к предыдущему ALCO
                         stickerType = Sticker.StickerType.BONUS
                         android.util.Log.d("GameView", "🍺 ALCO заменен на BONUS - слишком близко к предыдущему ALCO (расстояние: ${row - lastAlcoRow} < $minAlcoDistance)")
                     }
                     
                     // Проверяем расстояние между WEED, PSILO и ALCO стикерами - они не должны быть ближе 10 строк друг от друга
                     if (stickerType == Sticker.StickerType.WEED && lastPsiloStickerRow != -1 && (row - lastPsiloStickerRow).absoluteValue < 10) {
                         // Заменяем WEED на BONUS если слишком близко к PSILO
                         stickerType = Sticker.StickerType.BONUS
                         android.util.Log.d("GameView", "🌿 WEED заменен на BONUS - слишком близко к PSILO (расстояние: ${(row - lastPsiloStickerRow).absoluteValue} < 10)")
                     }
                     
                     if (stickerType == Sticker.StickerType.WEED && lastAlcoStickerRow != -1 && (row - lastAlcoStickerRow).absoluteValue < 10) {
                         // Заменяем WEED на BONUS если слишком близко к ALCO
                         stickerType = Sticker.StickerType.BONUS
                         android.util.Log.d("GameView", "🌿 WEED заменен на BONUS - слишком близко к ALCO (расстояние: ${(row - lastAlcoStickerRow).absoluteValue} < 10)")
                     }
                     
                     if (stickerType == Sticker.StickerType.PSILO && lastWeedStickerRow != -1 && (row - lastWeedStickerRow).absoluteValue < 10) {
                         // Заменяем PSILO на BONUS если слишком близко к WEED
                         stickerType = Sticker.StickerType.BONUS
                         android.util.Log.d("GameView", "🍄 PSILO заменен на BONUS - слишком близко к WEED (расстояние: ${(row - lastWeedStickerRow).absoluteValue} < 10)")
                     }
                     
                     if (stickerType == Sticker.StickerType.PSILO && lastAlcoStickerRow != -1 && (row - lastAlcoStickerRow).absoluteValue < 10) {
                         // Заменяем PSILO на BONUS если слишком близко к ALCO
                         stickerType = Sticker.StickerType.BONUS
                         android.util.Log.d("GameView", "🍄 PSILO заменен на BONUS - слишком близко к ALCO (расстояние: ${(row - lastAlcoStickerRow).absoluteValue} < 10)")
                     }
                     
                     if (stickerType == Sticker.StickerType.ALCO && lastWeedStickerRow != -1 && (row - lastWeedStickerRow).absoluteValue < 10) {
                         // Заменяем ALCO на BONUS если слишком близко к WEED
                         stickerType = Sticker.StickerType.BONUS
                         android.util.Log.d("GameView", "🍺 ALCO заменен на BONUS - слишком близко к WEED (расстояние: ${(row - lastWeedStickerRow).absoluteValue} < 10)")
                     }
                     
                     if (stickerType == Sticker.StickerType.ALCO && lastPsiloStickerRow != -1 && (row - lastPsiloStickerRow).absoluteValue < 10) {
                         // Заменяем ALCO на BONUS если слишком близко к PSILO
                         stickerType = Sticker.StickerType.BONUS
                         android.util.Log.d("GameView", "🍺 ALCO заменен на BONUS - слишком близко к PSILO (расстояние: ${(row - lastPsiloStickerRow).absoluteValue} < 10)")
                     }
                     
                     // Проверяем расстояние для одинаковых стикеров - они не должны быть слишком близко
                     if (lastStickerType != null && stickerType == lastStickerType && (row - lastStickerRow) < minStickerDistance) {
                         // Заменяем повторяющийся стикер на BONUS если слишком близко к предыдущему
                         stickerType = Sticker.StickerType.BONUS
                         android.util.Log.d("GameView", "🔄 $stickerType заменен на BONUS - слишком близко к предыдущему $lastStickerType (расстояние: ${row - lastStickerRow} < $minStickerDistance)")
                     }
                     
                     // Отмечаем если сгенерирован FLY стикер
                     if (stickerType == Sticker.StickerType.FLY) {
                         flyGenerated = true
                         android.util.Log.d("GameView", "✈️ Сгенерирован стикер FLY на уровне $currentLevel в позиции [$row, $col] (строки 50-100, вторая треть)")
                     }
                     
                     // Считаем количество EXTRA_LIFE стикеров
                     if (stickerType == Sticker.StickerType.EXTRA_LIFE) {
                         extraLifeCount++
                         lastExtraLifeRow = row
                         android.util.Log.d("GameView", "❤️ Сгенерирован EXTRA_LIFE стикер #$extraLifeCount на уровне $currentLevel в позиции [$row, $col] (дистанция от предыдущего: ${if (lastExtraLifeRow == row) "первый" else row - lastExtraLifeRow})")
                     }
                     
                     // Обновляем позицию последнего WEED стикера
                     if (stickerType == Sticker.StickerType.WEED) {
                         val distanceFromPrevious = if (lastWeedRow == -10) "первый" else "${row - lastWeedRow}"
                         lastWeedRow = row
                         lastWeedStickerRow = row // Обновляем глобальную переменную
                         android.util.Log.d("GameView", "🌿 Сгенерирован WEED стикер на уровне $currentLevel в позиции [$row, $col] (дистанция от предыдущего: $distanceFromPrevious)")
                     }
                     
                     // Обновляем позицию последнего PSILO стикера
                     if (stickerType == Sticker.StickerType.PSILO) {
                         lastPsiloStickerRow = row // Обновляем глобальную переменную
                         android.util.Log.d("GameView", "🍄 Сгенерирован PSILO стикер на уровне $currentLevel в позиции [$row, $col]")
                     }
                     
                     // Обновляем позицию последнего ALCO стикера
                     if (stickerType == Sticker.StickerType.ALCO) {
                         val distanceFromPrevious = if (lastAlcoRow == -10) "первый" else "${row - lastAlcoRow}"
                         lastAlcoRow = row
                         lastAlcoStickerRow = row // Обновляем глобальную переменную
                         android.util.Log.d("GameView", "🍺 Сгенерирован ALCO стикер на уровне $currentLevel в позиции [$row, $col] (дистанция от предыдущего: $distanceFromPrevious)")
                     }
                     
                     // Обновляем отслеживание последних стикеров
                     lastStickerType = stickerType
                     lastStickerRow = row
                     
                     val stickerX = leftOffset + col * cellSize + cellSize / 2
                     val stickerY = row * cellSize + cellSize / 2
                     
                     val sticker = Sticker(
                         type = stickerType,
                         x = stickerX,
                         y = stickerY,
                         isCollected = false,
                         fruitIconIndex = if (stickerType == Sticker.StickerType.FRUIT) {
                             (fruitIconIndex++) % 4 // Выбираем иконку по порядку для FRUIT
                         } else 0,
                         deathIconIndex = if (stickerType == Sticker.StickerType.INSTANT_DEATH) {
                             (deathIconIndex++) % 4 // Выбираем иконку по порядку для DEATH
                         } else 0,
                         luckIconIndex = if (stickerType == Sticker.StickerType.LUCK) {
                             (luckIconIndex++) % 2 // Выбираем иконку по порядку для LUCK (0 или 1)
                         } else 0
                     )
                     
                     // Добавляем стикер к клетке
                     board[row][col] = cell.copy(sticker = sticker)
                 }
             }
         }
     }
     /**
      * Отрисовывает стикер на платформе
      */
     private fun drawSticker(canvas: Canvas, sticker: Sticker, platformX: Float, platformY: Float) {
         val centerX = platformX + cellSize / 2f // Центр платформы по X
         val centerY = platformY + cellSize / 2f // Центр платформы по Y
         
         // Размер стикера - 60% от размера клетки
         val stickerSize = cellSize * 0.6f
         
         // Настройки для текста (fallback и подписи)
         val iconPaint = Paint().apply {
             color = Color.BLACK
             style = Paint.Style.FILL
             textAlign = Paint.Align.CENTER
             isAntiAlias = true
             isFakeBoldText = true
             textSize = stickerSize * 0.85f // Увеличено с 0.75f до 0.85f
         }
         
         val labelPaint = Paint().apply {
             color = Color.BLACK
             style = Paint.Style.FILL
             textAlign = Paint.Align.CENTER
             isAntiAlias = true
             isFakeBoldText = false
             textSize = cellSize * 0.15f // Увеличено с 0.12f до 0.15f
             typeface = customTypeface
         }
         
         // Позиции для иконки и текста
         val iconY = centerY - cellSize * 0.08f // Иконка чуть выше центра (уменьшил смещение)
         val labelY = centerY + cellSize * 0.18f + 35f // Подпись ниже иконки + 35 пикселей
         
         // Функция для отрисовки PNG иконки или fallback на текст
         fun drawIconOrFallback(icon: Bitmap?, fallbackText: String, label: String) {
             if (::stickerScoreIcon.isInitialized && icon != null) {
                 // Отрисовка PNG иконки (максимальный размер 1f)
                 val iconSize = stickerSize * 1f // Было 0.95f, стало 1f (максимум)
                 val iconLeft = centerX - iconSize / 2
                 val iconTop = iconY - iconSize / 2 // Убрал лишний сдвиг
                 
                 val destRect = RectF(iconLeft, iconTop, iconLeft + iconSize, iconTop + iconSize)
                 canvas.drawBitmap(icon, null, destRect, null)
             } else {
                 // Fallback на текстовый символ (максимальный размер)
                 canvas.drawText(fallbackText, centerX, iconY, iconPaint)
             }
             // Всегда рисуем подпись (размер не меняем)
             canvas.drawText(label, centerX, labelY, labelPaint)
         }
         
         // Рисуем иконку и подпись в зависимости от типа стикера
         when (sticker.type) {
             Sticker.StickerType.BONUS -> {
                 drawIconOrFallback(stickerScoreIcon, "+", "BONUS")
             }
             Sticker.StickerType.EXTRA_LIFE -> {
                 drawIconOrFallback(stickerLifeIcon, "♥", "LIFE")
             }
             Sticker.StickerType.SPEED_UP -> {
                 drawIconOrFallback(stickerSpeedUpIcon, "▲", "FAST")
             }
             Sticker.StickerType.WEED -> {
                 drawIconOrFallback(stickerWeedIcon, "🌿", "WEED")
             }
             Sticker.StickerType.JUMP -> {
                 drawIconOrFallback(stickerJumpIcon, "↗", "JUMP")
             }
             Sticker.StickerType.FLY -> {
                 drawIconOrFallback(stickerFlyIcon, "✈", "FLY")
             }
             Sticker.StickerType.INSTANT_DEATH -> {
                 // Используем сохраненный индекс иконки для этого стикера
                 val currentDeathIcon = stickerDeathIcons[sticker.deathIconIndex]
                 drawIconOrFallback(currentDeathIcon, "✕", "DEATH")
             }
             Sticker.StickerType.BIO -> {
                 drawIconOrFallback(stickerBioIcon, "☢", "BIO")
             }
             Sticker.StickerType.ZOOM -> {
                 drawIconOrFallback(stickerZoomIcon, "🔍", "ZOOM")
             }
                         Sticker.StickerType.FRUIT -> {
                // Используем сохраненный индекс иконки для этого стикера
                val currentFruitIcon = stickerFruitIcons[sticker.fruitIconIndex]
                drawIconOrFallback(currentFruitIcon, "🍎", "FRUIT")
            }
            Sticker.StickerType.BOMB -> {
                drawIconOrFallback(stickerBombIcon, "💣", "BOMB")
            }
            Sticker.StickerType.CAT -> {
                drawIconOrFallback(stickerCatIcon, "🐱", "CAT")
            }
            Sticker.StickerType.CASH -> {
                drawIconOrFallback(stickerCashIcon, "💰", "CASH")
            }
            Sticker.StickerType.LUCK -> {
                // Используем сохраненный индекс иконки для этого стикера
                val currentLuckIcon = if (sticker.luckIconIndex == 0) stickerLuckIcon1 else stickerLuckIcon2
                drawIconOrFallback(currentLuckIcon, "🍀", "LUCK")
            }
            Sticker.StickerType.PSILO -> {
                drawIconOrFallback(stickerPsiloIcon, "🍄", "PSILO")
            }
            Sticker.StickerType.ALCO -> {
                drawIconOrFallback(stickerAlcoIcon, "🍺", "ALCO")
            }
            Sticker.StickerType.DICE -> {
                drawIconOrFallback(stickerDiceIcon, "🎲", "DICE")
            }

         }
     }

     /**
      * Проверяет столкновение игрока со стикерами и применяет их эффекты
      */
     private fun checkStickerCollisions() {
         val currentCell = board.getOrNull(playerRow)?.getOrNull(playerCol)
         currentCell?.sticker?.let { sticker ->
             if (!sticker.isCollected) {
                 // Воспроизводим звук подбора стикера
                playStickerSound(sticker.type)
                 
                 // Применяем эффект стикера
                 val effect = sticker.applyEffect()
         
                 applyStickerEffect(effect)
                 
                 // Помечаем стикер как собранный
                 board[playerRow][playerCol] = currentCell.copy(
                     sticker = sticker.copy(isCollected = true)
                 )
             }
         }
     }

     /**
      * Проверяет наступание на финальную платформу STAGE END
      */
     private fun checkStageEndPlatform() {
         if (isAutoCompleteActive || isCurtainActive || isLevelComplete) return // Уже активно автозавершение, анимация шторки или уровень завершен
         
         // В FLY режиме определяем текущую клетку по визуальной позиции
         val checkRow: Int
         val checkCol: Int
         
         if (stickerSystem.isFlyActive()) {
             // В FLY режиме определяем клетку под центром персонажа
             val playerCenterX = player.x + player.size / 2
             val playerCenterY = player.y + player.size / 2
             checkRow = ((playerCenterY - offsetY) / cellSize).toInt()
             checkCol = ((playerCenterX - leftOffset) / cellSize).toInt()
     
         } else {
             // В обычном режиме используем логическую позицию
             checkRow = playerRow
             checkCol = playerCol
         }
         
         // Проверяем валидность координат
         if (checkRow < 0 || checkRow >= rows || checkCol < 0 || checkCol >= cols) {
             android.util.Log.d("GameView", "STAGE END: координаты вне границ - checkRow=$checkRow, checkCol=$checkCol")
             return
         }
         
         val currentCell = board.getOrNull(checkRow)?.getOrNull(checkCol)
 
         
         if (currentCell?.isFinalPlatform == true) {
             android.util.Log.d("GameView", "🎯 ОБНАРУЖЕНА STAGE END ПЛАТФОРМА! Запускаем автозавершение")
             // Персонаж наступил на платформу STAGE END
             
             // Если активен FLY режим - отключаем его
             if (stickerSystem.isFlyActive()) {
                 stickerSystem.stopFlyMode()
                 // Музыка FLY останавливается автоматически в stopFlyMode()
                 // НЕ ВКЛЮЧАЕМ кнопки принудительно - автокомплит сам отключит управление
                 targetScrollSpeed = baseScrollSpeed
                 android.util.Log.d("GameView", "FLY режим отключен при достижении STAGE END")
             }
             
             // Запускаем автоматическое завершение уровня
             startAutoComplete()
         }
     }

     /**
      * Применяет эффект стикера к игре
      */
     private fun applyStickerEffect(effect: com.example.myappy2.model.StickerEffect) {
         debugStickerCount++
         android.util.Log.e("GameView", "🎯 ПРИМЕНЯЕТСЯ ЭФФЕКТ СТИКЕРА #$debugStickerCount: enableWeedMode=${effect.enableWeedMode}, enableZoomMode=${effect.enableZoomMode}, enableBombMode=${effect.enableBombMode}, disableEnemySpawn=${effect.disableEnemySpawn}, enableAlcoMode=${effect.enableAlcoMode}")
         
         // Изменение очков
         if (effect.scoreChange != 0) {
             score = maxOf(0, score + effect.scoreChange)
            
            // Если это уровень с боссом, наносим урон боссу за стикер
            if (isBossLevel) {
                boss?.let { currentBoss ->
                    // Определяем урон в зависимости от типа стикера
                    val damage = if (effect.disableEnemySpawn) {
                        10 // BIO стикер наносит 10 урона
                    } else {
                        1 // Остальные стикеры наносят 1 урон
                    }
                    currentBoss.takeDamage(damage)
                    android.util.Log.d("GameView", "💥 Стикер нанес урон боссу! Урон: $damage, Здоровье: ${currentBoss.health}/${currentBoss.maxHealth}")
                }
            }
            
             checkScoreLifeBonus() // Проверяем бонус жизни за тысячи очков
         }
         
         // Изменение жизней
         if (effect.livesChange != 0) {
             lives = maxOf(0, lives + effect.livesChange)
         }
         
         // Мгновенная смерть
         if (effect.instantDeath) {
             if (stickerSystem.isAlcoActive() || isInvulnerabilityEnabled) {
                 android.util.Log.d("GameView", "🛡 Неуязвимость активна — мгновенная смерть проигнорирована!")
                 return
             } else if (stickerSystem.isPsiloInvulnerabilityActive()) {
                 android.util.Log.d("GameView", "🍄 PSILO неуязвимость активна — мгновенная смерть проигнорирована!")
                 return
             }
             activeBombs.clear() // Очищаем активные бомбы при мгновенной смерти
             bombExplosionParticles.clear() // Очищаем частицы взрыва
             isBombExplosionActive = false
             gameOver()
             return
         }
         
         // Активация режима свободного прыжка
         if (effect.enableJumpMode) {
             hasJumpSticker = true
             jumpStickerMessageStartTime = System.currentTimeMillis()
             android.util.Log.d("GameView", "Активирован стикер JUMP - теперь доступен свободный прыжок!")
             // Показываем сообщение игроку
             showJumpModeMessage()
         }
         
         // Активация режима левитации - активируем сразу после подбора стикера
         if (effect.enableFlyMode) {
             // Ждем завершения текущего движения, затем активируем FLY
             if (!player.isMoving) {
                 // Персонаж уже стоит на месте - активируем FLY немедленно
                 stickerSystem.activateFlyMode()
             } else {
                 // Персонаж еще движется - установим флаг для активации после остановки
                 shouldActivateFly = true
             }
         }
         
         // Активация режима WEED
         if (effect.enableWeedMode) {
            stickerSystem.activateWeedMode()
         }
         
                 // Активация режима масштабирования (ZOOM)
        if (effect.enableZoomMode) {
            stickerSystem.activateZoomMode()
        }
        
        // Активация PSILO режима
        if (effect.enablePsiloMode) {
            stickerSystem.activatePsiloMode()
        }
        
        // Активация ALCO режима (неуязвимость)
        if (effect.enableAlcoMode) {
            stickerSystem.activateAlcoMode()
        }
        
        // Активация DICE режима (случайный эффект)
        if (effect.enableDiceMode) {
            activateDiceMode()
        }
        


         // Временные эффекты скорости
         if (effect.duration > 0 && effect.speedMultiplier != 1.0f) {
             val endTime = System.currentTimeMillis() + effect.duration
             activeStickerEffects.add(ActiveStickerEffect(effect.speedMultiplier, endTime))
         }

                 // Отключение генерации врагов и активация эффекта BIO
        if (effect.disableEnemySpawn) {
            enemyManager.disableSpawning(effect.duration)
            stickerSystem.activateBioEffect() // Активируем эффект зеленого пара
            
            // Воспроизводим звук попадания по боссу для BIO стикера
            if (isBossLevel && boss != null) {
                playBossHitSound()
            }
        }
        
        // Активация режима БОМБА
        if (effect.enableBombMode) {
            stickerSystem.activateBombMode(playerRow, playerCol)
        }
     }

         /**
     * Показывает сообщение об активации режима прыжка
     */
    private fun showJumpModeMessage() {
         // Можно добавить визуальное уведомление или звук
         android.util.Log.d("GameView", "Сообщение: Активирован режим свободного прыжка!")
         // TODO: Добавить визуальное уведомление на экране
     }
     
     /**
      * Получает локализованное название стикера для DICE
      */
     private fun getLocalizedStickerName(stickerType: Sticker.StickerType): String {
         return when (stickerType) {
             Sticker.StickerType.BONUS -> localizationManager.getString("sticker_bonus")
             Sticker.StickerType.FRUIT -> localizationManager.getString("sticker_fruit")
             Sticker.StickerType.EXTRA_LIFE -> localizationManager.getString("sticker_life")
             Sticker.StickerType.CAT -> localizationManager.getString("sticker_cat")
             Sticker.StickerType.CASH -> localizationManager.getString("sticker_cash")
             Sticker.StickerType.LUCK -> localizationManager.getString("sticker_luck")
             Sticker.StickerType.SPEED_UP -> localizationManager.getString("sticker_speed")
             Sticker.StickerType.WEED -> localizationManager.getString("sticker_weed")
             Sticker.StickerType.JUMP -> localizationManager.getString("sticker_jump")
             Sticker.StickerType.FLY -> localizationManager.getString("sticker_fly")
             Sticker.StickerType.ZOOM -> localizationManager.getString("sticker_zoom")
             Sticker.StickerType.PSILO -> localizationManager.getString("sticker_psilo")
             Sticker.StickerType.ALCO -> localizationManager.getString("sticker_alco")
             Sticker.StickerType.BIO -> localizationManager.getString("sticker_bio")
             Sticker.StickerType.BOMB -> localizationManager.getString("sticker_bomb")
             else -> stickerType.displayName.uppercase() // Fallback для неизвестных типов
         }
     }
     
     /**
      * Активирует режим левитации
      */
     private fun activateFlyMode() {
        // Убрали isFlyModeActive - теперь используем stickerSystem.isFlyActive()
         flyStartTime = System.currentTimeMillis()
         
         // Фиксируем текущую позицию персонажа для зависания
         flyFixedX = player.x
         flyFixedY = player.y
         
         // Отключаем управление
         controlsListener?.onControlsEnableChanged(false)
         
         // Поворачиваем персонажа лицом вверх
         player.direction = Player.Direction.UP
         player.targetRotation = 0f
         player.currentRotation = 0f
         player.isMoving = false // Останавливаем любое движение
         player.isWalking = false
         
         // Запускаем анимацию FLY
         player = player.copy(
             flyAnimationActive = true,
             flyAnimationStartTime = System.currentTimeMillis()
         )
         
 
         // Музыка полета запускается в StickerSystem автоматически
     }

         /**
     * Активирует режим БОМБА
     */
    private fun activateBombMode() {
        val currentTime = System.currentTimeMillis()
        val explosionTime = currentTime + bombExplosionDelay
        
        // Создаем бомбу на текущей позиции игрока
        val bombData = BombData(
            row = playerRow,
            col = playerCol,
            activationTime = currentTime,
            explosionTime = explosionTime
        )
        
        activeBombs.add(bombData)
        android.util.Log.d("GameView", "💣 Активирована БОМБА на позиции [$playerRow, $playerCol] - взрыв через ${bombExplosionDelay}мс!")
        
        // Воспроизводим звук активации бомбы
        if (gameSoundPool != null && bombActiveSoundId > 0) {
            gameSoundPool?.play(bombActiveSoundId, 1f, 1f, 1, 0, 1f)
            android.util.Log.d("GameView", "💣 Звук активации бомбы воспроизведен")
        }
    }
    
    /**
     * Обновляет состояние бомб и проверяет взрывы
     */
    private fun updateBombs() {
        val currentTime = System.currentTimeMillis()
        val bombsToRemove = mutableListOf<BombData>()
        
        for (bomb in activeBombs) {
            if (currentTime >= bomb.explosionTime && bomb.isActive) {
                // Время взрыва наступило
                explodeBomb(bomb)
                bombsToRemove.add(bomb)
            }
        }
        
        // Удаляем взорвавшиеся бомбы
        activeBombs.removeAll(bombsToRemove)
    }
    
    /**
     * Взрывает бомбу
     */
    private fun explodeBomb(bomb: BombData) {
        bomb.isActive = false
        
        // Проверяем, стоит ли игрок на этой платформе
        val isPlayerOnBomb = (playerRow == bomb.row && playerCol == bomb.col)
        
        // Уничтожаем платформу
        if (bomb.row in 0 until rows && bomb.col in 0 until cols) {
            board[bomb.row][bomb.col] = Cell(false, bomb.row * cellSize)
            android.util.Log.d("GameView", "💥 БОМБА ВЗОРВАЛАСЬ! Платформа [$bomb.row, $bomb.col] уничтожена")
        }
        
        // Создаем эффект взрыва
                        stickerSystem.createBombExplosion(bomb.row, bomb.col, leftOffset, cellSize, offsetY)
        
        // Воспроизводим звук взрыва
        if (gameSoundPool != null && bombExplosionSoundId > 0) {
            gameSoundPool?.play(bombExplosionSoundId, 1f, 1f, 1, 0, 1f)
            android.util.Log.d("GameView", "💥 Звук взрыва бомбы воспроизведен")
        }
        
        // Если игрок стоит на взорвавшейся платформе - он погибает
        if (isPlayerOnBomb) {
            android.util.Log.d("GameView", "💥 ИГРОК ПОГИБ ОТ ВЗРЫВА БОМБЫ!")
            activeBombs.clear() // Очищаем активные бомбы при смерти от взрыва
            // НЕ очищаем частицы взрыва сразу - даем им время отобразиться
            // Они будут очищены автоматически через bombExplosionDuration
            gameOver()
        }
    }
    
    // activateZoomMode() перенесен в StickerSystem
    

    
    /**
     * Активирует режим ALCO (неуязвимость)
     */
    /**
     * Активирует режим DICE (случайный эффект)
     */
    private fun activateDiceMode() {
        android.util.Log.d("GameView", "🎲 Активирован стикер DICE - выбираем случайный эффект!")
        
        // Получаем случайный тип стикера (кроме смерти)
        val randomStickerType = Sticker.getRandomTypeForDice()
        
        // Создаем эффект для выбранного стикера
        val randomSticker = Sticker(randomStickerType, 0f, 0f)
        val randomEffect = randomSticker.applyEffect()
        
        android.util.Log.d("GameView", "🎲 DICE выбрал: ${randomStickerType.displayName}")
        
        // Сохраняем эффект и текст для применения после звука
        pendingDiceEffect = randomEffect
        pendingDicePopupText = getLocalizedStickerName(randomStickerType)
        
        // Звук DICE будет проигран в playStickerSound, а эффект применен с задержкой
    }
    // updateZoomMode() перенесен в StickerSystem
    // Метод updatePsiloMode удален - теперь используется stickerSystem.update()
    

     
     /**
      * Останавливает режим левитации (по тройному тапу)
      */
     private fun stopFlyMode() {
        if (!stickerSystem.isFlyActive()) return
         
        android.util.Log.d("GameView", "🔥 stopFlyMode НАЧАЛО: player.x=${player.x}, player.y=${player.y}, playerRow=$playerRow, playerCol=$playerCol")
         
        // Флаг для предотвращения перезаписи позиции в updatePlayerPosition
        isLandingFromFly = true
         
         // Определяем текущую позицию игрока в сетке (используем текущие координаты, а не место взлёта)
         val currentCol = ((player.x - leftOffset) / cellSize).toInt().coerceIn(0, cols - 1)
         val currentRow = ((player.y - offsetY) / cellSize).toInt()
         
         android.util.Log.d("GameView", "🎯 Текущая позиция: col=$currentCol, row=$currentRow, playerX=${player.x}, playerY=${player.y}")
         
         // Ищем ближайшую платформу ВНИЗ от текущей позиции
         var targetRow = currentRow
         var foundPlatform = false
         
         // Ищем платформу в той же колонке, начиная с текущей строки и идя вниз
         for (row in currentRow until rows) {
             val cell = board.getOrNull(row)?.getOrNull(currentCol)
             if (cell?.isPlatform == true) {
                 targetRow = row
                 foundPlatform = true
                 android.util.Log.d("GameView", "🎯 НАЙДЕНА ПЛАТФОРМА НА СТРОКЕ $row в колонке $currentCol")
                 break
             }
         }
         
         // Если в той же колонке нет платформы, ищем в соседних колонках
         if (!foundPlatform) {
             android.util.Log.d("GameView", "🔍 В колонке $currentCol нет платформ, ищем в соседних...")
             
             for (searchRadius in 1..2) { // Ищем в радиусе 2 колонки
                 val searchCols = listOf(currentCol - searchRadius, currentCol + searchRadius).filter { it in 0 until cols }
                 
                 for (searchCol in searchCols) {
                     for (row in currentRow until rows) {
                         val cell = board.getOrNull(row)?.getOrNull(searchCol)
                         if (cell?.isPlatform == true) {
                             targetRow = row
                             foundPlatform = true
                             android.util.Log.d("GameView", "🎯 НАЙДЕНА ПЛАТФОРМА НА СТРОКЕ $row в колонке $searchCol (радиус $searchRadius)")
                             // Обновляем целевую колонку
                             playerCol = searchCol
                             break
                         }
                     }
                     if (foundPlatform) break
                 }
                 if (foundPlatform) break
             }
         } else {
             playerCol = currentCol // Остаемся в той же колонке
         }
         
         // Если всё равно не нашли платформу, ставим на последнюю строку (безопасная зона)
         if (!foundPlatform) {
             android.util.Log.d("GameView", "⚠️ НЕ НАЙДЕНО ПЛАТФОР! Устанавливаем на последнюю строку как запасной вариант")
             targetRow = rows - 1
             playerCol = currentCol.coerceIn(0, cols - 1)
         }
         
         // Устанавливаем новую позицию игрока
         playerRow = targetRow
         android.util.Log.d("GameView", "🎯 ПРИЗЕМЛЕНИЕ: playerRow=$playerRow, playerCol=$playerCol")
         
         // СНАЧАЛА устанавливаем позицию игрока, ПОТОМ обновляем состояние
         val newX = leftOffset + playerCol * cellSize + (cellSize - player.size) / 2
         val newY = playerRow * cellSize + offsetY + (cellSize - player.size) / 2
         
         // Устанавливаем позицию игрока сразу без анимации
         player = player.copy(
             x = newX,
             y = newY,
             isMoving = false,
             isWalking = false,
             flyAnimationActive = false,
             flyScale = 1.0f
         )
         
         android.util.Log.d("GameView", "🎯 Позиция игрока установлена: x=$newX, y=$newY")
         
         // Режим полета отключен в StickerSystem через callback
         
         // Музыка полета останавливается в StickerSystem автоматически
         
         // Восстанавливаем обычную скорость скроллинга
         targetScrollSpeed = baseScrollSpeed
         
         // Восстанавливаем управление (учитываем настройку сенсорных режимов)
         if (!useSwipeControls) {
             controlsListener?.onControlsEnableChanged(true)
         } else {
             controlsListener?.onControlsEnableChanged(false) // В сенсорных режимах кнопки отключены
         }
         
         // Очищаем частицы реактивной струи
         jetParticles.clear()
         
         // НЕ сбрасываем флаг приземления сразу - он нужен для предотвращения перезаписи позиции
         // Флаг будет сброшен в следующем кадре update()
         
         // Останавливаем FLY режим в StickerSystem без callback
         stickerSystem.stopFlyModeDirect()
         
         android.util.Log.d("GameView", "🔥 stopFlyMode КОНЕЦ: player.x=${player.x}, player.y=${player.y}, playerRow=$playerRow, playerCol=$playerCol")
         

     }
    /**
     * Запускает музыку ALCO
     */
    private fun startAlcoMusic() {
        try {
            // Останавливаем предыдущую музыку ALCO
            stopAlcoMusic()
            
            // Сбрасываем позицию при новом запуске
            alcoMusicPosition = 0
            
            alcoMusicPlayer = MediaPlayer.create(context, R.raw.alco_music)
            alcoMusicPlayer?.apply {
                isLooping = true // Зацикливаем музыку до конца эффекта
                start()
                android.util.Log.d("GameView", "Музыка ALCO запущена с начала")
            }
        } catch (e: Exception) {
            android.util.Log.e("GameView", "Ошибка запуска музыки ALCO: ${e.message}")
        }
    }
    /**
     * Останавливает музыку ALCO
     */
    private fun stopAlcoMusic() {
        try {
            alcoMusicPlayer?.apply {
                if (isPlaying) {
                    stop()
                }
                release()
            }
            alcoMusicPlayer = null
            // НЕ сбрасываем позицию при остановке - она нужна для возобновления
            android.util.Log.d("GameView", "Музыка ALCO остановлена")
        } catch (e: Exception) {
            android.util.Log.e("GameView", "Ошибка остановки музыки ALCO: ${e.message}")
        }
    }
    
    /**
     * Запускает музыку босса
     */
    private fun startBossMusic() {
        startBossMusicWithPosition(0) // Запускаем с начала
    }
    
    private fun startBossMusicWithPosition(position: Int) {
        try {
            // Проверяем, не играет ли уже музыка босса
            if (bossMusicPlayer?.isPlaying == true) {
                android.util.Log.d("GameView", "Музыка босса уже играет, пропускаем запуск")
                return
            }
            
            // Останавливаем предыдущую музыку босса
            stopBossMusic()
            
            // Создаем новый плеер для музыки босса
            bossMusicPlayer = MediaPlayer.create(context, R.raw.boss_music)
            bossMusicPlayer?.apply {
                isLooping = true // Зацикливаем музыку до конца уровня
                seekTo(position) // Устанавливаем позицию воспроизведения
                start()
                android.util.Log.d("GameView", "Музыка босса запущена с позиции ${position}мс")
            } ?: run {
                android.util.Log.e("GameView", "Не удалось создать MediaPlayer для музыки босса")
            }
        } catch (e: Exception) {
            android.util.Log.e("GameView", "Ошибка запуска музыки босса: ${e.message}")
        }
    }
    
    /**
     * Останавливает музыку босса
     */
    private fun stopBossMusic() {
        try {
            bossMusicPlayer?.apply {
                if (isPlaying) {
                    stop()
                }
                release()
            }
            bossMusicPlayer = null
            bossMusicPosition = 0 // Сбрасываем позицию при остановке
            android.util.Log.d("GameView", "Музыка босса остановлена")
        } catch (e: Exception) {
            android.util.Log.e("GameView", "Ошибка остановки музыки босса: ${e.message}")
            // Принудительно обнуляем плеер при ошибке
            bossMusicPlayer = null
            bossMusicPosition = 0
        }
    }
    
    /**
     * Воспроизводит звук попадания по боссу
     */
    private fun playBossHitSound() {
        try {
            if (gameSoundPool != null && hitBossSoundId > 0) {
                gameSoundPool?.play(hitBossSoundId, 1f, 1f, 1, 0, 1f)
            }
        } catch (e: Exception) {
            // Игнорируем ошибку звука
        }
    }
    
    /**
     * Воспроизводит звук смерти босса
     */
    private fun playBossDeadSound() {
        try {
            if (gameSoundPool != null && deadBossSoundId > 0) {
                gameSoundPool?.play(deadBossSoundId, 1f, 1f, 1, 0, 1f)
            }
        } catch (_: Exception) { }
    }
    
    /**
     * Воспроизводит звук стрельбы босса
     */
    private fun playBossShootSound() {
        try {
            if (gameSoundPool != null && bossShootSoundId > 0) {
                gameSoundPool?.play(bossShootSoundId, 1f, 1f, 1, 0, 1f)
            }
        } catch (_: Exception) { }
     }
     
     /**
      * Воспроизводит звук прохождения уровня
      */
     private fun playVictorySound() {
         try {
             // Используем MediaPlayer, чтобы дождаться точного окончания по onCompletion
             try { victoryPlayer?.release() } catch (_: Exception) {}
             victoryPlayer = MediaPlayer.create(context, R.raw.victory).apply {
                 // Немного увеличиваем громкость победного трека (до максимума дорожки)
                 try { setVolume(1.0f, 1.0f) } catch (_: Exception) {}
                 setOnCompletionListener {
                     try { it.release() } catch (_: Exception) {}
                     victoryPlayer = null
                     if (!isCurtainActive) {
                         android.util.Log.d("GameView", "🏁 VICTORY завершён — запускаем шторку")
                         startCurtainWithVictorySync()
                     }
                 }
                 start()
             }
             victorySoundDurationMs = (victoryPlayer?.duration?.toLong() ?: victorySoundDurationMs).coerceAtLeast(500L)
             android.util.Log.d("GameView", "🏆 VICTORY запущен через MediaPlayer, длительность=${victorySoundDurationMs}мс")
         } catch (e: Exception) {
             android.util.Log.e("GameView", "❌ ОШИБКА VICTORY (MediaPlayer): ${e.message}")
             // Фоллбэк на SoundPool
             try {
                 if (gameSoundPool != null && victorySoundId > 0) {
                     victoryStreamId = gameSoundPool?.play(victorySoundId, 1f, 1f, 1, 0, 1f) ?: 0
                     android.util.Log.d("GameView", "🏆 VICTORY запущен через SoundPool (fallback)")
                 }
             } catch (_: Exception) { }
         }
     }

     private fun stopVictorySound() {
         try {
             if (victoryStreamId != 0) {
                 gameSoundPool?.stop(victoryStreamId)
                 victoryStreamId = 0
                 android.util.Log.d("GameView", "🏆 Victory (SoundPool) остановлен по завершению шторки")
             }
         } catch (_: Exception) {}
         try {
             victoryPlayer?.apply {
                 if (isPlaying) stop()
                 release()
             }
         } catch (_: Exception) {}
         victoryPlayer = null
     }
     
     /**
      * Глушит музыку и эффекты, чтобы victory звучал один
      */
     private fun stopAllGameplaySounds() {
         try { stopBossMusic() } catch (_: Exception) {}
         try { stickerSystem.fadeOutAllStickerMusics(300) } catch (_: Exception) {}
         try { stickerSystem.stopPsiloMode() } catch (_: Exception) {}
         // Новые SFX (прыжки, враги) не запускаются во время шторки
     }
     
     /**
      * Запускает шторку и планирует проигрывание victory синхронно с её закрытием
      */
     private fun startCurtainWithVictorySync() {
         if (isCurtainActive) return
         // Запускаем шторку прямо сейчас; сбрасываем флаг запланированности
         isCurtainScheduled = false
         isCurtainActive = true
         curtainStartTime = System.currentTimeMillis()
         curtainProgress = 0f
         isPlayerVisible = false
         // Останавливаем салют при начале шторки
         stopVictoryFireworks()
         // УБИРАЕМ ДУБЛИРУЮЩИЙ FALLBACK - он уже есть в startVictoryThenCurtainSync()
     }

     /**
      * Стартует victory СЕЙЧАС, а шторку — с такой задержкой, чтобы закрытие совпало с концом victory
      */
     private fun startVictoryThenCurtainSync() {
         // Замораживаем геймплей до появления шторки
         isAutoCompleteActive = true
         targetScrollSpeed = 0f
         scrollSpeed = 0f
         isProcessingTap = true
          stopAllGameplaySounds()
          // Уточнить длительность, затем проиграть
          if (victorySoundDurationMs <= 0L || victorySoundDurationMs == 1000L) {
              try {
                  MediaPlayer.create(context, R.raw.victory)?.let { mp ->
                      victorySoundDurationMs = mp.duration.toLong().coerceAtLeast(300L)
                      mp.release()
                  }
              } catch (_: Exception) { }
          }
          // Запускаем салют с учётом актуальной длительности VICTORY
          startVictoryFireworks()
          playVictorySound()
          // Вычисляем задержку до старта шторки
          val delayForCurtainStart = victorySoundDurationMs
          // Сразу помечаем, что шторка запланирована, чтобы авто-логика её не запустила раньше времени
          isCurtainScheduled = true
          if (delayForCurtainStart == 0L) {
              startCurtainWithVictorySync()
          } else {
              postDelayed({ startCurtainWithVictorySync() }, delayForCurtainStart)
              android.util.Log.d("GameView", "🎭 Шторка стартует через ${delayForCurtainStart}мс после окончания victory")
          }
          // Жесткая страховка: если к концу мелодии шторка ещё не запущена — запускаем её принудительно
          postDelayed({
              if (!isCurtainActive) {
                  android.util.Log.w("GameView", "⏱ Fallback: шторка не запущена к концу victory, запускаем принудительно")
                  startCurtainWithVictorySync()
              }
          }, victorySoundDurationMs + 300L)
     }
     
     /**
      * Запускает victory с такой задержкой, чтобы он закончился вместе с закрытием шторок
      */
     private fun scheduleVictoryToEndWithCurtain() {
         try {
             // Уточняем длительность victory один раз
             if (victorySoundDurationMs <= 0L || victorySoundDurationMs == 1000L) {
                 try {
                     MediaPlayer.create(context, R.raw.victory)?.let { mp ->
                         victorySoundDurationMs = mp.duration.toLong().coerceAtLeast(300L)
                         mp.release()
                     }
                 } catch (_: Exception) { }
             }
             val delay = (curtainDuration - victorySoundDurationMs).coerceAtLeast(0L)
             postDelayed({ playVictorySound() }, delay)
             android.util.Log.d("GameView", "🏆 Victory будет запущен через ${delay}мс, чтобы закончиться с шторкой")
         } catch (_: Exception) { }
     }
     
     /**
      * Активирует режим WEED (новый overlay-подход)
      */
     private fun activateWeedMode() {
         isWeedModeActive = true
         weedStartTime = System.currentTimeMillis()
         
         // Создаем WEED оверлей, если еще не создан
         if (weedOverlayBitmap == null && width > 0 && height > 0) {
             weedOverlayBitmap = loadWeedPngBackground()
             android.util.Log.d("GameView", "🌿 WEED оверлей создан из PNG файла")
         }
         
         // Определяем длительность эффекта по длительности музыки
         weedDuration = getWeedMusicDuration()
         
         // Начинаем fade-in эффект
         startWeedFadeIn()
         
         // Воспроизводим звук травы ОДИН РАЗ (без зацикливания)
         playWeedSound()
         
         android.util.Log.d("GameView", "🌿 Активирован стикер WEED! Длительность: ${weedDuration}ms (${weedDuration/1000}с) + ДЛИННЫЕ ПРЫЖКИ")
     }
     
     /**
      * Деактивирует режим WEED (новый overlay-подход)
      */
     private fun deactivateWeedMode() {
         if (!isWeedModeActive) return
         
         // Начинаем fade-out эффект
         startWeedFadeOut()
         
         android.util.Log.d("GameView", "🌿 Начинаем завершение эффекта WEED с fade-out (звук продолжает играть)")
     }
     
     /**
      * Обновляет эффект WEED (новый overlay-подход)
      */
     // Метод updateWeedMode удален - теперь используется stickerSystem.update()
     
     /**
      * Загружает PNG файл для WEED оверлея
      */
     private fun loadWeedPngBackground(): Bitmap {
         return try {
             val originalBitmap = BitmapFactory.decodeResource(resources, R.drawable.background_weed)
             android.util.Log.d("GameView", "✅ WEED PNG загружен: ${originalBitmap.width}x${originalBitmap.height}")
             
             // WEED PNG файл должен остаться в оригинальном размере для правильного вращения
             // Не масштабируем его - просто возвращаем как есть
             originalBitmap
         } catch (e: Exception) {
             android.util.Log.e("GameView", "❌ ОШИБКА загрузки WEED PNG: ${e.message}")
             // Fallback на процедурный фон
             val size = maxOf(width, height)
             createWeedBackground(size, size)
         }
     }

     /**
      * Начинает fade-in эффект для WEED оверлея
      */
     private fun startWeedFadeIn() {
         isWeedFadingIn = true
         isWeedFadingOut = false
         weedFadeStartTime = System.currentTimeMillis()
         weedOverlayAlpha = 0f
         android.util.Log.d("GameView", "🌿 Начинаем fade-in WEED оверлея")
     }
     
     /**
      * Начинает fade-out эффект для WEED оверлея
      */
     private fun startWeedFadeOut() {
         isWeedFadingIn = false
         isWeedFadingOut = true
         weedFadeStartTime = System.currentTimeMillis()
         android.util.Log.d("GameView", "🌿 Начинаем fade-out WEED оверлея")
     }
     
     /**
      * Обновляет fade-эффекты WEED оверлея
      */
     private fun updateWeedFade() {
         if (!isWeedFadingIn && !isWeedFadingOut) return
         
         val elapsed = System.currentTimeMillis() - weedFadeStartTime
         
         if (isWeedFadingIn) {
             val progress = (elapsed.toFloat() / weedFadeInDuration).coerceIn(0f, 1f)
             weedOverlayAlpha = progress * weedMaxAlpha // До максимальной полупрозрачности (60%)
             if (progress >= 1f) {
                 isWeedFadingIn = false
                 weedOverlayAlpha = weedMaxAlpha
                 android.util.Log.d("GameView", "✅ WEED fade-in завершен (альфа: ${weedMaxAlpha})")
             }
         } else if (isWeedFadingOut) {
             val progress = (elapsed.toFloat() / weedFadeOutDuration).coerceIn(0f, 1f)
             weedOverlayAlpha = weedMaxAlpha * (1f - progress) // От максимальной до 0
             if (progress >= 1f) {
                 isWeedFadingOut = false
                 weedOverlayAlpha = 0f
                 isWeedModeActive = false
                 weedRotationAngle = 0f
                 // Теперь останавливаем звук только когда fade-out полностью завершен
                 stopWeedSound()
                 android.util.Log.d("GameView", "✅ WEED fade-out завершен, эффект полностью отключен, звук остановлен")
             }
         }
     }
     /**
      * Воспроизводит звук травы ОДИН РАЗ
      */
         private fun playWeedSound() {
        try {
            weedSoundPlayer?.release()
            
            // Сбрасываем позицию при новом запуске
            weedMusicPosition = 0
            
            weedSoundPlayer = MediaPlayer.create(context, R.raw.weed_music)
            weedSoundPlayer?.apply {
                isLooping = false // Играем ОДИН раз без зацикливания
                start()
                android.util.Log.d("GameView", "🌿 Звук WEED запущен (один раз, ${duration}мс)")
            }
        } catch (e: Exception) {
            android.util.Log.e("GameView", "Ошибка воспроизведения звука WEED: ${e.message}")
        }
    }
     
     /**
      * Получает длительность музыки WEED
      */
     private fun getWeedMusicDuration(): Long {
         return try {
                             val tempPlayer = MediaPlayer.create(context, R.raw.weed_music)
             val duration = tempPlayer?.duration?.toLong() ?: 16000L // По умолчанию 16 секунд
             tempPlayer?.release()
             android.util.Log.d("GameView", "🎵 Длительность музыки WEED: ${duration}мс (${duration/1000}с)")
             duration
         } catch (e: Exception) {
             android.util.Log.e("GameView", "Ошибка получения длительности WEED музыки: ${e.message}")
             16000L // По умолчанию 16 секунд (1 + 12 + 3)
         }
     }
     
         /**
     * Останавливает звук травы
     */
    private fun stopWeedSound() {
        try {
            weedSoundPlayer?.apply {
                if (isPlaying) {
                    stop()
                }
                release()
            }
            weedSoundPlayer = null
            // НЕ сбрасываем позицию при остановке - она нужна для возобновления
            android.util.Log.d("GameView", "🌿 Звук WEED остановлен")
        } catch (e: Exception) {
            android.util.Log.e("GameView", "Ошибка остановки звука WEED: ${e.message}")
        }
    }

    /**
     * Активирует эффект BIO стикера - убивает всех врагов с эффектом зеленого пара
     */
    private fun activateBioEffect() {
        isBioEffectActive = true
        bioEffectStartTime = System.currentTimeMillis()
        bioParticles.clear() // Очищаем старые частицы
        
        // Убиваем всех активных врагов
        val activeEnemies = enemyManager.getActiveEnemies()
        for (enemy in activeEnemies) {
            // Создаем частицы пара вокруг каждого врага
            createBioParticlesAroundEnemy(enemy)
            // Деактивируем врага
            enemy.isActive = false
        }
        
        android.util.Log.d("GameView", "☢️ Активирован эффект BIO - убито ${activeEnemies.size} врагов с эффектом зеленого пара!")
    }

    /**
     * Создает частицы зеленого пара вокруг врага
     */
    private fun createBioParticlesAroundEnemy(enemy: Enemy) {
        val particleCount = 15 // Количество частиц на врага
        val centerX = enemy.x + Enemy.SIZE / 2
        val centerY = enemy.y + offsetY + Enemy.SIZE / 2
        
        // Максимальное расстояние разлета - компактное облако
        val maxDistance = 30f // Ограничиваем разлет до 30 пикселей от центра
        
        for (i in 0 until particleCount) {
            val angle = (i * 360f / particleCount) * (Math.PI / 180f)
            val distance = 5f + Random.nextFloat() * maxDistance // Случайное расстояние от центра (5 до 35 пикселей)
            
            val particleX = centerX + (distance * kotlin.math.cos(angle)).toFloat()
            val particleY = centerY + (distance * kotlin.math.sin(angle)).toFloat()
            
            // Очень медленная скорость частицы для компактного облака
            val speed = 5f + Random.nextFloat() * 15f // Скорость 5-20 (очень медленно)
            val vx = (kotlin.math.cos(angle) * speed).toFloat()
            val vy = (kotlin.math.sin(angle) * speed).toFloat()
            
            val particle = BioParticle(
                x = particleX,
                y = particleY,
                vx = vx,
                vy = vy,
                alpha = 1f,
                size = 8f + Random.nextFloat() * 12f, // Размер 8-20
                life = 1000f + Random.nextFloat() * 2000f, // Время жизни 1-3 секунды
                maxLife = 3000f
            )
            
            bioParticles.add(particle)
        }
    }

    /**
     * Обновляет частицы зеленого пара
     */
    // Методы updateBioParticles, createRandomBioParticle и updateBombExplosionParticles удалены -
    // теперь используется stickerSystem.update()
    /**
     * Создает эффект взрыва бомбы
     */
    private fun createBombExplosionEffect(row: Int, col: Int) {
        // Вычисляем центр взрыва в пикселях
        bombExplosionCenterX = leftOffset + col * cellSize + cellSize / 2
        bombExplosionCenterY = row * cellSize + offsetY + cellSize / 2
        
        // Очищаем старые частицы
        bombExplosionParticles.clear()
        
        // Создаем частицы взрыва - более компактное огненное облачко
        val particleCount = 25 // Уменьшили количество частиц
        val explosionRadius = cellSize * 0.4f // Уменьшили радиус взрыва (40% от размера клетки)
        
        for (i in 0 until particleCount) {
            val angle = (i * 360f / particleCount) * (Math.PI / 180f)
            val distance = Random.nextFloat() * explosionRadius
            
            val particleX = bombExplosionCenterX + (distance * kotlin.math.cos(angle)).toFloat()
            val particleY = bombExplosionCenterY + (distance * kotlin.math.sin(angle)).toFloat()
            
            // Уменьшили скорость разлета частиц для более компактного облачка
            val speed = 50f + Random.nextFloat() * 100f // 50-150 пикселей в секунду
            val velocityX = (kotlin.math.cos(angle) * speed).toFloat()
            val velocityY = (kotlin.math.sin(angle) * speed).toFloat()
            
            // Случайный цвет частицы (оранжевый, красный, желтый)
            val colors = listOf(Color.rgb(255, 165, 0), Color.RED, Color.YELLOW)
            val color = colors[Random.nextInt(colors.size)]
            
            val particle = BombExplosionParticle(
                x = particleX,
                y = particleY,
                velocityX = velocityX,
                velocityY = velocityY,
                alpha = 1f,
                scale = 1f + Random.nextFloat() * 0.3f, // 1.0-1.3 (уменьшили размер)
                color = color,
                lifeTime = 0f,
                maxLifeTime = (1.0f + Random.nextFloat() * 1.0f).toFloat(), // 1.0-2.0 секунды (уменьшили время жизни)
                gravity = 20f + Random.nextFloat() * 15f // 20-35 (уменьшили гравитацию)
            )
            
            bombExplosionParticles.add(particle)
        }
        
        // Активируем эффект взрыва
        isBombExplosionActive = true
        bombExplosionStartTime = System.currentTimeMillis()
        
        android.util.Log.d("GameView", "💥 Создан эффект взрыва бомбы на позиции [$row, $col] с ${particleCount} частицами")
    }
     // Старые Dissolve функции удалены - теперь используется overlay-подход

     /**
      * Запускает автоматическое завершение уровня через STAGE END
      */
     private fun startAutoComplete() {
         isAutoCompleteActive = true
         autoCompleteStartTime = System.currentTimeMillis()
         autoWalkStartTime = System.currentTimeMillis()
         
         // ПОЛНАЯ БЛОКИРОВКА игрового процесса во время автозавершения
         controlsListener?.onControlsEnableChanged(false)
         
         // ОСТАНАВЛИВАЕМ СКРОЛЛИНГ во время автозавершения
         targetScrollSpeed = 0f
         scrollSpeed = 0f
         android.util.Log.d("GameView", "АВТОЗАВЕРШЕНИЕ: Скроллинг остановлен")
         
         // Останавливаем и удаляем всех врагов
         enemyManager.clear()
         android.util.Log.d("GameView", "АВТОЗАВЕРШЕНИЕ: Все враги удалены")
         
         // УБЕЖДАЕМСЯ что персонаж ВИДИМ и НЕ двигается
         player.isMoving = false
         player.isWalking = false
         isPlayerVisible = true
         android.util.Log.d("GameView", "АВТОЗАВЕРШЕНИЕ: Персонаж зафиксирован на позиции (${player.x}, ${player.y})")
         
         // Поворачиваем персонажа вверх и начинаем автоматическую ходьбу
         player.direction = Player.Direction.UP
         player.targetRotation = 0f
         player.currentRotation = 0f
         
         android.util.Log.d("GameView", "Начато автоматическое завершение уровня через STAGE END. Игровой процесс заблокирован.")
     }

     /**
      * Обновляет автоматическое завершение уровня
      */
     private fun updateAutoComplete() {
         // БЛОКИРУЕМ повторное выполнение после завершения
         if (isAutoCompleteFinished) {
             android.util.Log.d("GameView", "🔄 updateAutoComplete ЗАБЛОКИРОВАН: уже завершен")
             return
         }
         
         val currentTime = System.currentTimeMillis()
         val autoWalkElapsed = currentTime - autoWalkStartTime
         
         android.util.Log.d("GameView", "🔄 updateAutoComplete НАЧАЛО: elapsed=${autoWalkElapsed}ms, scoreAnimation=$scoreAnimationActive, playerTransfer=$isPlayerTransferActive, transferCompleted=$isPlayerTransferCompleted, scoreStarted=$isScoreAnimationStarted")
         
         // ФАЗА 2-3 ОБЪЕДИНЕННАЯ: Плавное перемещение с анимацией ходьбы за верхнюю границу (3 секунды)
         if (!isPlayerTransferActive && !isPlayerTransferCompleted) {
             android.util.Log.d("GameView", "📍 ФАЗА 2-3: Запускаем плавное перемещение вверх с анимацией ходьбы")
             startPlayerTransfer()
             return
         }
         
         // ФАЗА 4: Анимация переноса завершена, запускаем анимацию очков (ТОЛЬКО ОДИН РАЗ)
         if (isPlayerTransferCompleted && !isScoreAnimationStarted) {
             android.util.Log.d("GameView", "📍 ФАЗА 4: Запускаем анимацию очков")
             // Запускаем визуальное прибавление 250 очков
             initialScore = score // Фиксируем начальную сумму
             targetScore = score + 250 // Целевой счёт (показываем как будет после бонуса)
             visualScore = score // Инициализируем визуальный счетчик текущими очками
             scoreAnimationActive = true
             isScoreAnimationStarted = true // ОТМЕЧАЕМ ЧТО АНИМАЦИЯ УЖЕ ЗАПУЩЕНА
             scoreAnimationStartTime = System.currentTimeMillis()
             
             android.util.Log.d("GameView", "Начинаем визуальную анимацию очков: $initialScore → $targetScore (НЕ меняем реальный счет)")
             return
         }
         
         // ФАЗА 4 продолжение: Обновляем анимацию очков
         if (scoreAnimationActive) {
             android.util.Log.d("GameView", "📍 ФАЗА 4: Обновляем анимацию очков (visualScore=$visualScore, target=$targetScore)")
             updateScoreAnimation()
             return
         }
         
         // ФАЗА 5: Все анимации завершены, запускаем переход к следующему уровню
         if (isScoreAnimationStarted && !scoreAnimationActive) {
             android.util.Log.d("GameView", "📍 ФАЗА 5: Анимации завершены, запускаем completeLevel() и ОТКЛЮЧАЕМ updateAutoComplete")
             isPlayerTransferCompleted = false
             isScoreAnimationStarted = false
             isAutoCompleteActive = false // ОТКЛЮЧАЕМ updateAutoComplete - шторка будет управляться отдельно
             isAutoCompleteFinished = true // НА ВСЯКИЙ СЛУЧАЙ

             // Фикс: закрепляем реальные очки после визуальной анимации
             if (score < visualScore) {
                 score = visualScore
                 checkScoreLifeBonus() // Проверяем бонус жизни за тысячи очков
                 android.util.Log.d("GameView", "✅ Закрепили очки после анимации: score=$score")
             }

             completeLevel()
             invalidate() // Принудительная перерисовка после завершения анимаций
             return
         }
     }
     
     /**
      * Обновляет анимацию прибавления очков
      */
     private fun updateScoreAnimation() {
         val currentTime = System.currentTimeMillis()
         val elapsed = currentTime - scoreAnimationStartTime
         
         android.util.Log.d("GameView", "🎯 updateScoreAnimation: elapsed=${elapsed}ms, visualScore=$visualScore, target=$targetScore")
         
         // Проверяем, достигли ли мы цели
         if (visualScore >= targetScore) {
             // Анимация завершена
             scoreAnimationActive = false
             visualScore = targetScore // Убеждаемся что визуальный счёт точный
             android.util.Log.d("GameView", "✅ Анимация прибавления очков ЗАВЕРШЕНА! scoreAnimationActive=false")
             android.util.Log.d("GameView", "✅ СОСТОЯНИЕ ПЕРЕХОДА К ФАЗЕ 5: isScoreAnimationStarted=$isScoreAnimationStarted, scoreAnimationActive=$scoreAnimationActive")
             return
         }
         
         // УПРОЩЕННАЯ ЛОГИКА: прибавляем очки каждые 50мс для быстрой анимации
         if (elapsed > 0 && elapsed % 50 < 16) { // Каждые 50мс (16мс это примерно один фрейм)
             visualScore += minOf(10, targetScore - visualScore) // Прибавляем по 10 очков для быстроты
             android.util.Log.d("GameView", "💰 Прибавляем очки: visualScore теперь $visualScore (цель: $targetScore)")
             
             // Воспроизводим звук score.wav через SoundPool
             try {
                 // Проверяем и переинициализируем звуки при необходимости
                 if (gameSoundPool == null || scoreSoundId <= 0) {
                     android.util.Log.d("GameView", "🔊 Переинициализация звуков перед воспроизведением очков")
                     initGameSoundPool()
                 }
                 
                 gameSoundPool?.play(scoreSoundId, 1f, 1f, 1, 0, 1f)
             } catch (e: Exception) {
                 android.util.Log.e("GameView", "Ошибка воспроизведения звука score: ${e.message}")
                 // При ошибке пытаемся переинициализировать звуки
                 initGameSoundPool()
             }
         }
     }



     /**
      * Запускает плавное перемещение персонажа вверх с анимацией ходьбы (3 секунды)
      */
     private fun startPlayerTransfer() {
         android.util.Log.d("GameView", "🚀 ЗАПУСК ПЛАВНОГО ПЕРЕМЕЩЕНИЯ С АНИМАЦИЕЙ ХОДЬБЫ")
         isPlayerTransferActive = true
         playerTransferStartTime = System.currentTimeMillis()
         playerStartY = player.y
         playerTargetY = -player.size // За верхней границей экрана
         
         // Включаем анимацию ходьбы
         player.isWalking = true
         player.isMoving = true
         
         // ВОЗОБНОВЛЯЕМ СКРОЛЛИНГ для анимации переноса
         targetScrollSpeed = baseScrollSpeed
         scrollSpeed = baseScrollSpeed
         android.util.Log.d("GameView", "Плавное перемещение: скроллинг возобновлен, анимация ходьбы включена")
         
         android.util.Log.d("GameView", "Начинаем плавное перемещение персонажа: ${playerStartY} -> ${playerTargetY} за 3 секунды")
     }
     
         /**
     * Проверяет и переинициализирует звуки при необходимости
     */
    private fun checkAndReinitializeSounds() {
        try {
            // Проверяем, загружены ли звуки в SoundPool
            val soundsLoaded = listOf(
                stickerSoundId, bioStickerSoundId, jumpSoundId, jumpLongSoundId,
                scoreSoundId, enemySoundId, deadSoundId
            ).all { it > 0 }
            
            // Если звуки не загружены или SoundPool не инициализирован, переинициализируем
            if (!soundsLoaded || gameSoundPool == null) {
                android.util.Log.d("GameView", "🔊 Переинициализация звуков после паузы")
                initGameSoundPool()
            } else {
                android.util.Log.d("GameView", "🔊 Звуки в порядке, переинициализация не требуется")
            }
        } catch (e: Exception) {
            android.util.Log.e("GameView", "Ошибка проверки звуков: ${e.message}")
            // Принудительно переинициализируем при ошибке
            initGameSoundPool()
        }
    }
    /**
     * Инициализирует SoundPool для игровых звуков
     */
    private fun initGameSoundPool() {
        try {
            gameSoundPool?.release()
            gameSoundPool = SoundPool.Builder()
                .setMaxStreams(8) // Максимум 8 одновременных звуков
                .setAudioAttributes(android.media.AudioAttributes.Builder()
                    .setUsage(android.media.AudioAttributes.USAGE_GAME)
                    .setContentType(android.media.AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build())
                .build()
            
            // Загружаем звуки
            stickerSoundId = gameSoundPool?.load(context, R.raw.sticker, 1) ?: 0
            bioStickerSoundId = gameSoundPool?.load(context, R.raw.bio, 1) ?: 0
            bonusStickerSoundId = gameSoundPool?.load(context, R.raw.bonus, 1) ?: 0
            fruitStickerSoundId = gameSoundPool?.load(context, R.raw.fruit, 1) ?: 0
            weedStickerSoundId = gameSoundPool?.load(context, R.raw.weed, 1) ?: 0
            flyStickerSoundId = gameSoundPool?.load(context, R.raw.fly, 1) ?: 0
            speedStickerSoundId = gameSoundPool?.load(context, R.raw.speed, 1) ?: 0
            lifeStickerSoundId = gameSoundPool?.load(context, R.raw.life, 1) ?: 0
            catStickerSoundId = gameSoundPool?.load(context, R.raw.cat, 1) ?: 0
            cashStickerSoundId = gameSoundPool?.load(context, R.raw.cash, 1) ?: 0
            luckStickerSoundId = gameSoundPool?.load(context, R.raw.sticker, 1) ?: 0 // Пока используем стандартный звук
            diceStickerSoundId = gameSoundPool?.load(context, R.raw.dice, 1) ?: 0
            jumpSoundId = gameSoundPool?.load(context, R.raw.jump, 1) ?: 0
            jumpLongSoundId = gameSoundPool?.load(context, R.raw.jump_long, 1) ?: 0
            scoreSoundId = gameSoundPool?.load(context, R.raw.score, 1) ?: 0
            enemySoundId = gameSoundPool?.load(context, R.raw.enemy, 1) ?: 0
            deadSoundId = gameSoundPool?.load(context, R.raw.dead, 1) ?: 0
            bossBoomSoundId = gameSoundPool?.load(context, R.raw.boom_boss, 1) ?: 0
            deadBossSoundId = gameSoundPool?.load(context, R.raw.dead_boss, 1) ?: 0
            hitBossSoundId = gameSoundPool?.load(context, R.raw.hit_boss, 1) ?: 0
            bossShootSoundId = gameSoundPool?.load(context, R.raw.shoot_boss, 1) ?: 0
                    pauseInSoundId = gameSoundPool?.load(context, R.raw.sounds_pause_in, 1) ?: 0
        pauseOutSoundId = gameSoundPool?.load(context, R.raw.sounds_pause_out, 1) ?: 0
        bombActiveSoundId = gameSoundPool?.load(context, R.raw.bomb_active, 1) ?: 0
        bombExplosionSoundId = gameSoundPool?.load(context, R.raw.bomb, 1) ?: 0
        victorySoundId = gameSoundPool?.load(context, R.raw.victory, 1) ?: 0
        fireworkSoundId = gameSoundPool?.load(context, R.raw.firework, 1) ?: 0
            
            // Проверяем успешность загрузки каждого звука
            val soundStatus = mapOf(
                "sticker" to stickerSoundId,
                "bio" to bioStickerSoundId,
                "bonus" to bonusStickerSoundId,
                "fruit" to fruitStickerSoundId,
                "weed" to weedStickerSoundId,
                "fly" to flyStickerSoundId,
                "speed" to speedStickerSoundId,
                "life" to lifeStickerSoundId,
                "cat" to catStickerSoundId,
                "cash" to cashStickerSoundId,
                "luck" to luckStickerSoundId,
                "dice" to diceStickerSoundId,
                "jump" to jumpSoundId,
                "jumpLong" to jumpLongSoundId,
                "score" to scoreSoundId,
                "enemy" to enemySoundId,
                "dead" to deadSoundId,
                "bossBoom" to bossBoomSoundId,
                "deadBoss" to deadBossSoundId,
                "pauseIn" to pauseInSoundId,
                "pauseOut" to pauseOutSoundId,
                "victory" to victorySoundId,
                "firework" to fireworkSoundId
            )
            
            android.util.Log.d("GameView", "SoundPool инициализирован: stickerId=$stickerSoundId, bioId=$bioStickerSoundId, bonusId=$bonusStickerSoundId, fruitId=$fruitStickerSoundId, weedId=$weedStickerSoundId, flyId=$flyStickerSoundId, speedId=$speedStickerSoundId, lifeId=$lifeStickerSoundId, catId=$catStickerSoundId, cashId=$cashStickerSoundId, luckId=$luckStickerSoundId, diceId=$diceStickerSoundId, jumpId=$jumpSoundId, scoreId=$scoreSoundId, enemyId=$enemySoundId, deadId=$deadSoundId, bossBoomId=$bossBoomSoundId, deadBossId=$deadBossSoundId, pauseInId=$pauseInSoundId, pauseOutId=$pauseOutSoundId, victoryId=$victorySoundId, fireworkId=$fireworkSoundId")
            
            // Логируем статус каждого звука
            soundStatus.forEach { (name, id) ->
                if (id > 0) {
                    android.util.Log.d("GameView", "✅ Звук $name загружен успешно (ID: $id)")
                } else {
                    android.util.Log.e("GameView", "❌ ОШИБКА загрузки звука $name (ID: $id)")
                }
            }
        } catch (e: Exception) {
            android.util.Log.e("GameView", "Ошибка инициализации SoundPool: ${e.message}")
        }
     }
     
         /**
     * Воспроизводит звук подбора стикера
     */
    private fun playStickerSound(stickerType: Sticker.StickerType? = null) {
        try {
            // Проверяем и переинициализируем звуки при необходимости
            if (gameSoundPool == null || bioStickerSoundId <= 0 || bonusStickerSoundId <= 0 || fruitStickerSoundId <= 0 || weedStickerSoundId <= 0 || flyStickerSoundId <= 0 || speedStickerSoundId <= 0 || lifeStickerSoundId <= 0 || catStickerSoundId <= 0 || cashStickerSoundId <= 0 || luckStickerSoundId <= 0 || stickerSoundId <= 0) {
                android.util.Log.d("GameView", "🔊 Переинициализация звуков перед воспроизведением стикера")
                initGameSoundPool()
            }
            
            // Сначала всегда воспроизводим стандартный звук стикера
            if (stickerSoundId > 0) {
                gameSoundPool?.play(stickerSoundId, 1f, 1f, 1, 0, 1f)
                android.util.Log.d("GameView", "Стандартный звук стикера воспроизведен через SoundPool (ID: $stickerSoundId)")
            } else {
                android.util.Log.e("GameView", "ОШИБКА: stickerSoundId = $stickerSoundId, стандартный звук не воспроизведен")
            }
            
            // Затем воспроизводим специфичный звук для определенных стикеров
            when (stickerType) {
                Sticker.StickerType.BIO -> {
                    if (bioStickerSoundId > 0) {
                        // Задержка для воспроизведения после стандартного звука
                        handler.postDelayed({
                            gameSoundPool?.play(bioStickerSoundId, 1f, 1f, 1, 0, 1f)
                            android.util.Log.d("GameView", "Звук BIO стикера воспроизведен через SoundPool (ID: $bioStickerSoundId)")
                        }, 200) // Задержка 200мс
                    } else {
                        android.util.Log.e("GameView", "ОШИБКА: bioStickerSoundId = $bioStickerSoundId, звук BIO не воспроизведен")
                    }
                }
                Sticker.StickerType.BONUS -> {
                    if (bonusStickerSoundId > 0) {
                        // Задержка для воспроизведения после стандартного звука
                        handler.postDelayed({
                            gameSoundPool?.play(bonusStickerSoundId, 1f, 1f, 1, 0, 1f)
                            android.util.Log.d("GameView", "Звук BONUS стикера воспроизведен через SoundPool (ID: $bonusStickerSoundId)")
                        }, 200) // Задержка 200мс
                    } else {
                        android.util.Log.e("GameView", "ОШИБКА: bonusStickerSoundId = $bonusStickerSoundId, звук BONUS не воспроизведен")
                    }
                }
                Sticker.StickerType.FRUIT -> {
                    if (fruitStickerSoundId > 0) {
                        // Задержка для воспроизведения после стандартного звука
                        handler.postDelayed({
                            gameSoundPool?.play(fruitStickerSoundId, 1f, 1f, 1, 0, 1f)
                            android.util.Log.d("GameView", "Звук FRUIT стикера воспроизведен через SoundPool (ID: $fruitStickerSoundId)")
                        }, 200) // Задержка 200мс
                    } else {
                        android.util.Log.e("GameView", "ОШИБКА: fruitStickerSoundId = $fruitStickerSoundId, звук FRUIT не воспроизведен")
                    }
                }
                Sticker.StickerType.WEED -> {
                    if (weedStickerSoundId > 0) {
                        // Задержка для воспроизведения после стандартного звука
                        handler.postDelayed({
                            gameSoundPool?.play(weedStickerSoundId, 1f, 1f, 1, 0, 1f)
                            android.util.Log.d("GameView", "Звук WEED стикера воспроизведен через SoundPool (ID: $weedStickerSoundId)")
                        }, 200) // Задержка 200мс
                    } else {
                        android.util.Log.e("GameView", "ОШИБКА: weedStickerSoundId = $weedStickerSoundId, звук WEED не воспроизведен")
                    }
                }
                Sticker.StickerType.FLY -> {
                    if (flyStickerSoundId > 0) {
                        // Задержка для воспроизведения после стандартного звука
                        handler.postDelayed({
                            gameSoundPool?.play(flyStickerSoundId, 1f, 1f, 1, 0, 1f)
                            android.util.Log.d("GameView", "Звук FLY стикера воспроизведен через SoundPool (ID: $flyStickerSoundId)")
                        }, 200) // Задержка 200мс
                    } else {
                        android.util.Log.e("GameView", "ОШИБКА: flyStickerSoundId = $flyStickerSoundId, звук FLY не воспроизведен")
                    }
                }
                Sticker.StickerType.SPEED_UP -> {
                    if (speedStickerSoundId > 0) {
                        // Задержка для воспроизведения после стандартного звука
                        handler.postDelayed({
                            gameSoundPool?.play(speedStickerSoundId, 1f, 1f, 1, 0, 1f)
                            android.util.Log.d("GameView", "Звук SPEED стикера воспроизведен через SoundPool (ID: $speedStickerSoundId)")
                        }, 200) // Задержка 200мс
                    } else {
                        android.util.Log.e("GameView", "ОШИБКА: speedStickerSoundId = $speedStickerSoundId, звук SPEED не воспроизведен")
                    }
                }
                Sticker.StickerType.EXTRA_LIFE -> {
                    if (lifeStickerSoundId > 0) {
                        // Задержка для воспроизведения после стандартного звука
                        handler.postDelayed({
                            gameSoundPool?.play(lifeStickerSoundId, 1f, 1f, 1, 0, 1f)
                            android.util.Log.d("GameView", "Звук LIFE стикера воспроизведен через SoundPool (ID: $lifeStickerSoundId)")
                        }, 200) // Задержка 200мс
                    } else {
                        android.util.Log.e("GameView", "ОШИБКА: lifeStickerSoundId = $lifeStickerSoundId, звук LIFE не воспроизведен")
                    }
                }
                Sticker.StickerType.CAT -> {
                    if (catStickerSoundId > 0) {
                        // Задержка для воспроизведения после стандартного звука
                        handler.postDelayed({
                            gameSoundPool?.play(catStickerSoundId, 1f, 1f, 1, 0, 1f)
                            android.util.Log.d("GameView", "Звук CAT стикера воспроизведен через SoundPool (ID: $catStickerSoundId)")
                        }, 200) // Задержка 200мс
                    } else {
                        android.util.Log.e("GameView", "ОШИБКА: catStickerSoundId = $catStickerSoundId, звук CAT не воспроизведен")
                    }
                }
                Sticker.StickerType.CASH -> {
                    if (cashStickerSoundId > 0) {
                        // Задержка для воспроизведения после стандартного звука
                        handler.postDelayed({
                            gameSoundPool?.play(cashStickerSoundId, 1f, 1f, 1, 0, 1f)
                            android.util.Log.d("GameView", "Звук CASH стикера воспроизведен через SoundPool (ID: $cashStickerSoundId)")
                        }, 200) // Задержка 200мс
                    } else {
                        android.util.Log.e("GameView", "ОШИБКА: cashStickerSoundId = $cashStickerSoundId, звук CASH не воспроизведен")
                    }
                }
                Sticker.StickerType.LUCK -> {
                    if (luckStickerSoundId > 0) {
                        // Задержка для воспроизведения после стандартного звука
                        handler.postDelayed({
                            gameSoundPool?.play(luckStickerSoundId, 1f, 1f, 1, 0, 1f)
                            android.util.Log.d("GameView", "Звук LUCK стикера воспроизведен через SoundPool (ID: $luckStickerSoundId)")
                        }, 200) // Задержка 200мс
                    } else {
                        android.util.Log.e("GameView", "ОШИБКА: luckStickerSoundId = $luckStickerSoundId, звук LUCK не воспроизведен")
                    }
                }
                Sticker.StickerType.ZOOM -> {
                    // Для ZOOM стикера используем стандартный звук стикера
                    android.util.Log.d("GameView", "Звук ZOOM стикера воспроизведен (стандартный звук)")
                }
                Sticker.StickerType.BOMB -> {
                    // Для БОМБА стикера используем стандартный звук стикера
                    android.util.Log.d("GameView", "Звук BOMB стикера воспроизведен (стандартный звук)")
                }
                Sticker.StickerType.DICE -> {
                    if (diceStickerSoundId > 0) {
                        // Задержка для воспроизведения после стандартного звука
                        handler.postDelayed({
                            gameSoundPool?.play(diceStickerSoundId, 1f, 1f, 1, 0, 1f)
                            android.util.Log.d("GameView", "Звук DICE стикера воспроизведен через SoundPool (ID: $diceStickerSoundId)")
                            
                            // После звука DICE применяем эффект и показываем popup
                            handler.postDelayed({
                                pendingDiceEffect?.let { effect ->
                                    applyStickerEffect(effect)
                                    android.util.Log.d("GameView", "🎲 Применен эффект DICE после звука")
                                }
                                
                                pendingDicePopupText?.let { text ->
                                    dicePopupText = text
                                    dicePopupStartTime = System.currentTimeMillis()
                                    android.util.Log.d("GameView", "🎲 Показан popup DICE: $text")
                                }
                                
                                // Очищаем pending данные
                                pendingDiceEffect = null
                                pendingDicePopupText = null
                            }, diceSoundDelay)
                        }, 200) // Задержка 200мс
                    } else {
                        android.util.Log.e("GameView", "ОШИБКА: diceStickerSoundId = $diceStickerSoundId, звук DICE не воспроизведен")
                    }
                }
                else -> {
                    // Для остальных стикеров воспроизводится только стандартный звук
                    android.util.Log.d("GameView", "Для стикера типа $stickerType воспроизводится только стандартный звук")
                }
            }
         } catch (e: Exception) {
             android.util.Log.e("GameView", "Ошибка воспроизведения звука стикера: ${e.message}")
             // При ошибке пытаемся переинициализировать звуки
             initGameSoundPool()
         }
     }

     /**
      * Обновляет активные эффекты стикеров
      */
     private fun updateStickerEffects() {
         val currentTime = System.currentTimeMillis()
         activeStickerEffects.removeAll { it.endTime <= currentTime }
         
         // Базовая скорость
         var baseSpeed = baseScrollSpeed
         
         // В режиме полета увеличиваем базовую скорость в 5 раз
        if (stickerSystem.isFlyActive()) {
             baseSpeed = flyScrollSpeedMultiplier
         }
         
         // Применяем активные эффекты стикеров к скорости скроллинга
         var totalSpeedMultiplier = 1.0f
         for (effect in activeStickerEffects) {
             totalSpeedMultiplier *= effect.speedMultiplier
         }
         
         // Применяем к целевой скорости
         val newTargetSpeed = baseSpeed * totalSpeedMultiplier
         android.util.Log.d("GameView", "updateStickerEffects: устанавливаем targetScrollSpeed = $newTargetSpeed")
         targetScrollSpeed = newTargetSpeed
     }

     private fun updatePlayerPosition() {
        // Проверяем инициализацию доски
        if (!::board.isInitialized) {
            android.util.Log.w("GameView", "updatePlayerPosition: доска не инициализирована")
            return
        }
        
        // Проверяем безопасность позиции
        if (playerRow < 0 || playerRow >= rows || playerCol < 0 || playerCol >= cols) {
            android.util.Log.w("GameView", "updatePlayerPosition: позиция вне границ ($playerCol, $playerRow), границы: $cols x $rows")
            // Возвращаем на безопасную позицию в пределах границ
            playerRow = minOf(maxOf(0, playerRow), rows - 1)
            playerCol = minOf(maxOf(0, playerCol), cols - 1)
        }
        
        // Проверяем наличие платформы (пропускаем проверку при приземлении из FLY)
        if (!board[playerRow][playerCol].isPlatform && !isLandingFromFly) {
            // Если позиция небезопасна, ищем ближайшую безопасную позицию
            var safeRow = playerRow
            var safeCol = playerCol
            
            // Увеличиваем радиус поиска во время ZOOM эффекта для предотвращения падения
            val searchRadius = if (stickerSystem.isZoomActive()) {
                if (stickerSystem.getZoomPhase() == 1) 8 else 5 // Больший радиус во время фазы возврата
            } else 3
            
            // Ищем платформу в увеличенном радиусе во время ZOOM
            var found = false
            for (rowOffset in -searchRadius..searchRadius) {
                for (colOffset in -searchRadius..searchRadius) {
                    val testRow = playerRow + rowOffset
                    val testCol = playerCol + colOffset
                    if (testRow in 0 until rows && testCol in 0 until cols && 
                        board[testRow][testCol].isPlatform) {
                        safeRow = testRow
                        safeCol = testCol
                        found = true
                        break
                    }
                }
                if (found) break
            }
            
            if (found) {
                playerRow = safeRow
                playerCol = safeCol
                android.util.Log.d("GameView", "Игрок перемещен на безопасную позицию ($safeCol, $safeRow)")
            } else {
                android.util.Log.e("GameView", "Не найдена безопасная позиция для игрока!")
                return
            }
        }
        
        // Убрано начисление очков за строки - теперь очки начисляются за каждую платформу
        val newX = leftOffset + playerCol * cellSize + (cellSize - player.size) / 2
        val newY = playerRow * cellSize + offsetY + (cellSize - player.size) / 2
        // Начинаем движение только если не двигаемся
        if (!player.isMoving) {
            player.startX = player.x
            player.startY = player.y
            player.targetX = newX
            player.targetY = newY
            player.isMoving = true
            player.isWalking = true
            player.moveStartTime = System.currentTimeMillis()
            player.walkFrame = 1
            
            // Во время ZOOM эффекта корректируем позицию, но сохраняем анимацию
            if (stickerSystem.isZoomActive()) {
                player.targetX = newX
                player.targetY = newY
                // НЕ отключаем движение - сохраняем анимацию
            }
            

            // Фиксируем платформу под игроком как фиолетовую и начисляем очки
            if (board[playerRow][playerCol].isPlatform && board[playerRow][playerCol].platformType != 0) {
                board[playerRow][playerCol] = board[playerRow][playerCol].copy(platformType = 0)
                score += 1 // Начисляем 1 очко за каждую закрашенную платформу
                android.util.Log.d("GameView", "💎 Платформа закрашена! Очки: +1, общий счёт: $score")
                
                // PSILO бомбермен эффект - создаем стикер BOMB на платформе
                if (stickerSystem.isPsiloActive()) {
                    val bombSticker = Sticker(
                        type = Sticker.StickerType.BOMB,
                        x = leftOffset + playerCol * cellSize + cellSize / 2,
                        y = playerRow * cellSize + offsetY + cellSize / 2,
                        isCollected = false
                    )
                    board[playerRow][playerCol] = board[playerRow][playerCol].copy(sticker = bombSticker)
                    android.util.Log.d("GameView", "💣 PSILO бомбермен: создан стикер BOMB на платформе [$playerRow, $playerCol]!")
                }
                
                // Если это уровень с боссом, наносим урон боссу
                if (isBossLevel) {
                    boss?.let { currentBoss ->
                        currentBoss.takeDamage(1) // 1 урон за платформу
                        // НЕ воспроизводим звук для урона 1 очко
                        android.util.Log.d("GameView", "💥 Урон боссу! Здоровье: ${currentBoss.health}/${currentBoss.maxHealth}")
                    }
                }
                
                checkScoreLifeBonus() // Проверяем бонус жизни за тысячи очков
            }
        }
        
        // Сбрасываем флаг приземления из FLY после установки позиции
        if (isLandingFromFly) {
            isLandingFromFly = false
            android.util.Log.d("GameView", "🎯 Флаг isLandingFromFly сброшен в updatePlayerPosition()")
        }
    }

    private fun moveTo(col: Int, row: Int, cellSize: Float) {
        if (!::board.isInitialized) return
        if (row >= rows || col >= cols) return
        playerCol = col
        playerRow = row
        updatePlayerPosition()
        player.direction = Player.Direction.UP
    }
    private fun moveLeft() {
        if (playerCol > 0) {
            playerCol--
            player.direction = Player.Direction.LEFT
            updatePlayerPosition()
        }
    }

    private fun moveRight() {
        if (playerCol < cols - 1) {
            playerCol++
            player.direction = Player.Direction.RIGHT
            updatePlayerPosition()
        }
    }

    private fun moveUp() {
        if (playerRow > 0) {
            playerRow--
            player.direction = Player.Direction.UP
            updatePlayerPosition()
        }
    }

    private fun moveDown() {
        if (playerRow < rows - 1) {
            playerRow++
            player.direction = Player.Direction.DOWN
            updatePlayerPosition()
        }
    }
    override fun onTouch(v: View?, event: MotionEvent?): Boolean {
        event?.let { 
            // Блокируем ввод во время смерти/шторки/черного экрана
            if (isDeathAnimationActive || isDeathCurtainActive || isBlackScreenActive) {
                return true
            }
            // Проверяем паузу ПЕРЕД всем остальным
            if (event.action == MotionEvent.ACTION_DOWN && isPaused) {
                resumeGame()
                return true
            }
            
            if (useSwipeControls && isGameActive) {
                // Проверяем тройной тап для остановки FLY ПЕРЕД обработкой свайпов (только если не в FLY)
                if (event.action == MotionEvent.ACTION_DOWN) {
                    val currentTime = System.currentTimeMillis()
                    
                    // Логика тройного тапа для остановки FLY
                    if (stickerSystem.isFlyActive()) {
                        if (tapCount == 0 || currentTime - firstTapTime > tripleTapTimeout) {
                            // Первый тап или тайм-аут
                            tapCount = 1
                            firstTapTime = currentTime
                        } else {
                            tapCount++
                            if (tapCount >= 3) {
                                // ТРОЙНОЙ ТАП ОБНАРУЖЕН - ОСТАНАВЛИВАЕМ FLY!
                                stopFlyMode() // Вызываем метод из GameView (не из StickerSystem!)
                                tapCount = 0 // Сбрасываем счетчик
                                return true // Блокируем дальнейшую обработку
                            }
                        }
                    }
                    
                    // Проверяем дабл-тап для прыжка ПЕРЕД обработкой свайпов (только если не в FLY)
                    if (!stickerSystem.isFlyActive()) {
                        android.util.Log.d("GameView", "ACTION_DOWN, время с последнего тапа: ${currentTime - lastTapTimeForJump}ms")
                        
                        if (currentTime - lastTapTimeForJump < doubleTapTimeout && lastTapTimeForJump > 0) {
                            // Дабл-тап обнаружен - прыгаем!
                            android.util.Log.d("GameView", "ДАБЛ-ТАП ОБНАРУЖЕН - ПРЫЖОК!")
                            handleJumpButton()
                            lastTapTimeForJump = 0L // Сбрасываем
                            return true // НЕ передаем в SwipeDetector при дабл-тапе
                        } else {
                            lastTapTimeForJump = currentTime
                            android.util.Log.d("GameView", "Первый тап зафиксирован")
                        }
                    }
                }
                
                // Передаем события в SwipeDetector только если не было дабл-тапа
                val swipeHandled = swipeDetector.onTouchEvent(it)
                
                // Если во время возможного дабл-тапа произошел свайп - игнорируем его
                if (swipeHandled && event.action == MotionEvent.ACTION_UP) {
                    val timeSinceFirstTap = System.currentTimeMillis() - lastTapTimeForJump
                    if (timeSinceFirstTap < doubleTapTimeout && lastTapTimeForJump > 0) {
                        android.util.Log.d("GameView", "Свайп во время ожидания дабл-тапа проигнорирован")
                        return true // Игнорируем свайп в период ожидания дабл-тапа
                    }
                }
                return true
            }
            // Fallback на обычные касания (кнопки)
            handleTouch(it)
        }
        return true
    }



    /**
     * Обрабатывает свайпы пользователя
     * Логика: свайп = точно как кнопка направления, дабл-тап = прыжок
     */
    private fun handleSwipe(direction: SwipeDetector.SwipeDirection, length: SwipeDetector.SwipeLength) {
        try {
            if (!isGameActive || isPaused || isDeathAnimationActive || isDeathCurtainActive || isBlackScreenActive || stickerSystem.isFlyActive() || isAutoCompleteActive) return // Блокируем в режиме полета, автозавершения и смерти
            
            // Преобразуем направление свайпа в направление игрока
            val swipeDirection = when (direction) {
                SwipeDetector.SwipeDirection.UP -> Player.Direction.UP
                SwipeDetector.SwipeDirection.DOWN -> Player.Direction.DOWN
                SwipeDetector.SwipeDirection.LEFT -> Player.Direction.LEFT
                SwipeDetector.SwipeDirection.RIGHT -> Player.Direction.RIGHT
            }
            
            android.util.Log.d("GameView", "СВАЙП ОБРАБАТЫВАЕТСЯ: $direction -> $swipeDirection")
            
            // Свайп работает ТОЧНО как кнопка направления
            handleDirectionButton(swipeDirection)
        } catch (e: Exception) {
            android.util.Log.e("GameView", "Ошибка обработки свайпа: ${e.message}")
        }
    }

    private fun completeLevel() {
        android.util.Log.d("GameView", "🏁 COMPLETE LEVEL вызван! isLevelComplete=$isLevelComplete")
        if (!isLevelComplete) {
            android.util.Log.d("GameView", "🏁 Завершаем уровень $currentLevel")
            isLevelComplete = true
            levelCompleteTime = System.currentTimeMillis()
            // Стартуем победную мелодию сейчас, шторку — так, чтобы закрылась ровно к её окончанию
            startVictoryThenCurtainSync()
        }
    }

    private fun startNextLevel() {
        android.util.Log.d("GameView", "🚀 === НАЧАЛО startNextLevel() ===")
        try {
            Sticker.resetRareStickerCounters() // Сброс счетчиков редких стикеров
            // Сброс счетчиков иконок стикеров
            fruitIconIndex = 0
            deathIconIndex = 0
            luckIconIndex = 0
            android.util.Log.d("GameView", "🆕 START NEXT LEVEL вызван! Переходим на уровень ${currentLevel + 1}")
        currentLevel++
        
        // Обновляем номер для отображения (только для обычных уровней)
        if (!isBossLevel(currentLevel)) {
            displayLevel++
        }
        
        isLevelComplete = false
        isProcessingTap = false
        isLevelTransitionStarted = false // Сбрасываем флаг перехода для нового уровня
        
        // Устанавливаем фон для нового уровня сразу (без перехода)
        val newBackgroundType = getBackgroundForLevel(currentLevel)
        // Создаем и устанавливаем новый фон мгновенно
        currentBackgroundBitmap?.recycle()
        currentBackgroundBitmap = createBackground(newBackgroundType)
        backgroundOffsetY = 0f
        // Сбрасываем состояние переходов
        isBackgroundTransition = false
        transitionAlpha = 0f
        android.util.Log.d("GameView", "🎨 Фон установлен для уровня $currentLevel: $newBackgroundType")
        
        // ПОЛНАЯ ОЧИСТКА всех стикеров и эффектов
        hasJumpSticker = false
        jumpStickerMessageStartTime = 0L
        
        // ПОЛНАЯ ОЧИСТКА режима полета
        if (stickerSystem.isFlyActive()) {
            stickerSystem.stopFlyMode()
            android.util.Log.d("GameView", "FLY режим принудительно отключен при переходе на новый уровень")
        }
        hasFlyGenerated = false // Сбрасываем флаг генерации FLY для нового уровня
        shouldActivateFly = false
        
        // Очищаем все активные эффекты стикеров
        activeStickerEffects.clear()
        activeBombs.clear() // Очищаем активные бомбы при переходе на новый уровень
        bombExplosionParticles.clear() // Очищаем частицы взрыва
        isBombExplosionActive = false
        
        // Очищаем все стикер эффекты через StickerSystem
        stickerSystem.reset()
        
        // Сбрасываем анимации и флаги
        isPlayerTransferActive = false
        isCurtainActive = false
        curtainProgress = 0f
        
        // Сбрасываем автозавершение через STAGE END
        isAutoCompleteActive = false
        isPlayerTransferCompleted = false
        isScoreAnimationStarted = false
        isAutoCompleteFinished = false // РАЗБЛОКИРУЕМ для нового уровня
        scoreAnimationActive = false // Сбрасываем анимацию очков
        visualScore = score // Синхронизируем визуальный счетчик с реальным
        try {
            scorePlayer?.release()
        } catch (_: Exception) {}
        scorePlayer = null
        
        // Сбрасываем анимацию смерти босса
        isBossDeathActive = false
        bossDeathParticles.clear()
        bossVictoryTextAlpha = 0f
        bossDeathShake = 0f
        
        // Сбрасываем позицию игрока
        playerRow = rows - 1
        playerCol = cols / 2
        // minReachedRow удалена - больше не нужна
        
        // Сбрасываем состояние управления для нового уровня
        isFirstTap = true
        lastTappedDirection = null
        
        // Сбрасываем скорость скроллинга
        scrollSpeed = baseScrollSpeed
        targetScrollSpeed = baseScrollSpeed
        
        // Проверяем, является ли это уровнем босса
        isBossLevel = isBossLevel(currentLevel)
        android.util.Log.d("GameView", "🔍 Проверка босса: currentLevel=$currentLevel, isBossLevel=$isBossLevel")
        android.util.Log.d("GameView", "🔍 ДО создания босса: boss=${boss != null}")
        
        // Останавливаем босс-музыку перед переходом на новый уровень
        stopBossMusic()
        
        if (isBossLevel) {
            android.util.Log.d("GameView", "🎮 Создаем босса в startNextLevel для уровня $currentLevel")
            createBoss()
        } else {
            // Обычный уровень - очищаем босса
            boss = null
            bossProjectiles.clear()
            android.util.Log.d("GameView", "🎮 Босс очищен для обычного уровня")
        }
        
        // Генерируем новый уровень
        initializeBoard(cellSize)
        
        // Правильно устанавливаем позицию игрока
        offsetY = (height / 2f) - (playerRow * cellSize)
        
        // Пересоздаем игрока с правильными координатами
        val startX = leftOffset + playerCol * cellSize + (cellSize - 48f) / 2 // 48f = player.size
        val startY = playerRow * cellSize + offsetY + (cellSize - 48f) / 2
        player = Player(startX, startY)
        player.turnUp()
        player.isDead = false
        player.deathRotation = 0f
        player.isMoving = false
        player.isWalking = false
        player.walkFrame = 0
        isPlayerVisible = true // ПОКАЗЫВАЕМ игрока в новом уровне!
        
        // Возвращаем управление для нового уровня - УЧИТЫВАЕМ НАСТРОЙКУ СВАЙПОВ
        if (!useSwipeControls) {
            controlsListener?.onControlsEnableChanged(true)
        } else {
            controlsListener?.onControlsEnableChanged(false)
        }
        
        // Воспроизводим музыку старта нового уровня (пропускаем интро на босс-уровнях)
        if (isBossLevel) {
            // На босс-уровнях сразу запускаем босс-музыку
            bossMusicPosition = 0 // Сбрасываем позицию для нового уровня
            startBossMusic()
            android.util.Log.d("GameView", "🎵 Босс-музыка запущена сразу для нового уровня $currentLevel")
        } else {
            // На обычных уровнях воспроизводим интро-звук
            try {
                mediaPlayer?.release()
                mediaPlayer = MediaPlayer.create(context, R.raw.start).apply {
                    setOnCompletionListener { 
                        try {
                            it.release()
                        } catch (_: Exception) {}
                    }
                    start()
                }
                android.util.Log.d("GameView", "Музыка start.wav воспроизведена для нового уровня $currentLevel")
            } catch (e: Exception) {
                android.util.Log.e("GameView", "Ошибка воспроизведения музыки start.wav: ${e.message}")
            }
        }
        
        android.util.Log.d("GameView", "Новый уровень $currentLevel запущен, игрок на позиции ($playerCol, $playerRow)")
        android.util.Log.d("GameView", "✅ === КОНЕЦ startNextLevel() ===")
        } catch (e: Exception) {
            android.util.Log.e("GameView", "❌ ОШИБКА в startNextLevel(): ${e.message}")
            e.printStackTrace()
        }
    }
    
    // Полный рестарт текущего уровня (без увеличения currentLevel)
    private fun restartCurrentLevel() {
        try {
            android.util.Log.d("GameView", "🔁 РЕСТАРТ ТЕКУЩЕГО УРОВНЯ: $currentLevel (босс=${isBossLevel(currentLevel)})")
            // Сбрасываем счетчики редких стикеров и иконок
            Sticker.resetRareStickerCounters()
            fruitIconIndex = 0
            deathIconIndex = 0
            luckIconIndex = 0
            
            // Снимаем флаги
            isLevelComplete = false
            isProcessingTap = false
            isLevelTransitionStarted = false
            isGameOver = false
            isGameOverScreenActive = false
            isDeathAnimationActive = false
            isDeadSoundPlayed = false
            // Сбрасываем шторку и черный экран
            isDeathCurtainActive = false
            deathCurtainProgress = 0f
            isBlackScreenActive = false
            gameOverSoundPlayed = false
            
            // Музыка и звуки
            try { mediaPlayer?.release(); mediaPlayer = null } catch (_: Exception) {}
            stopBossMusic()
            stopAllGameplaySounds()
            
            // Очистка эффектов
            hasJumpSticker = false
            jumpStickerMessageStartTime = 0L
            if (stickerSystem.isFlyActive()) {
                stickerSystem.stopFlyMode()
            }
            hasFlyGenerated = false
            shouldActivateFly = false
            activeStickerEffects.clear()
            activeBombs.clear()
            bombExplosionParticles.clear()
            isBombExplosionActive = false
            stickerSystem.reset()
            
            // Сбрасываем анимации/флаги
            isPlayerTransferActive = false
            isCurtainActive = false
            curtainProgress = 0f
            isAutoCompleteActive = false
            isPlayerTransferCompleted = false
            isScoreAnimationStarted = false
            isAutoCompleteFinished = false
            scoreAnimationActive = false
            visualScore = score
            try { scorePlayer?.release() } catch (_: Exception) {}
            scorePlayer = null
            
            // Сброс визуальных эффектов босса
            isBossDeathActive = false
            bossDeathParticles.clear()
            bossVictoryTextAlpha = 0f
            bossDeathShake = 0f
            
            // Позиция игрока в старт
            playerRow = rows - 1
            playerCol = cols / 2
            isFirstTap = true
            lastTappedDirection = null
            scrollSpeed = baseScrollSpeed
            targetScrollSpeed = baseScrollSpeed
            
            // Флаг босса на основании текущего номера
            isBossLevel = isBossLevel(currentLevel)
            boss = null
            bossProjectiles.clear()
            
            // Фон текущего уровня
            val bgType = getBackgroundForLevel(currentLevel)
            currentBackgroundBitmap?.recycle()
            currentBackgroundBitmap = createBackground(bgType)
            backgroundOffsetY = 0f
            isBackgroundTransition = false
            transitionAlpha = 0f
            
            // Генерация поля
            initializeBoard(cellSize)
            offsetY = (height / 2f) - (playerRow * cellSize)
            
            // Пересоздаем игрока
            val startX = leftOffset + playerCol * cellSize + (cellSize - 48f) / 2
            val startY = playerRow * cellSize + offsetY + (cellSize - 48f) / 2
            player = Player(startX, startY)
            player.turnUp()
            player.isDead = false
            player.deathRotation = 0f
            player.isMoving = false
            player.isWalking = false
            player.walkFrame = 0
            isPlayerVisible = true
            
            // Если это босс-уровень — создаем босса ПОСЛЕ создания игрока
            if (isBossLevel) {
                android.util.Log.d("GameView", "🎮 Создаем босса при рестарте уровня $currentLevel")
                createBoss()
            }

            // Управление
            controlsListener?.onControlsEnableChanged(!useSwipeControls)
            
            // Музыка старта
            if (isBossLevel) {
                bossMusicPosition = 0
                startBossMusic()
            } else {
                try {
                    mediaPlayer?.release()
                    mediaPlayer = MediaPlayer.create(context, R.raw.start).apply {
                        setOnCompletionListener { 
                            try { it.release() } catch (_: Exception) {}
                        }
                        start()
                    }
                } catch (_: Exception) {}
            }
            
            // Активируем игру и цикл
            isGameActive = true
            startGameLoop()
            
            invalidate()
            android.util.Log.d("GameView", "✅ Рестарт уровня завершен: $currentLevel")
        } catch (e: Exception) {
            android.util.Log.e("GameView", "❌ ОШИБКА в restartCurrentLevel(): ${e.message}")
            e.printStackTrace()
        }
    }
    fun pauseGame() {
        // Разрешаем паузу в любом состоянии игры, кроме уже поставленной на паузу
        if (!isPaused) {
            isPaused = true
            android.util.Log.d("GameView", "Игра поставлена на паузу: isGameActive=$isGameActive, isGameOver=$isGameOver, isStartIntroActive=$isStartIntroActive, isDeathAnimationActive=$isDeathAnimationActive")
            
            // Воспроизводим звук входа в паузу
            if (pauseInSoundId > 0) {
                gameSoundPool?.play(pauseInSoundId, 1f, 1f, 1, 0, 1f)
                android.util.Log.d("GameView", "🔊 Звук входа в паузу воспроизведен (ID: $pauseInSoundId)")
            } else {
                android.util.Log.e("GameView", "❌ ОШИБКА: pauseInSoundId = $pauseInSoundId, звук входа в паузу не воспроизведен")
            }
            
            // Останавливаем звук start.wav если он воспроизводится
            try {
                mediaPlayer?.apply {
                    if (isPlaying) stop()
                    release()
                    mediaPlayer = null
                }
            } catch (_: Exception) {}
            
            // Ставим на паузу музыку босса, если она играет
            if (isBossLevel && boss != null && bossMusicPlayer != null) {
                try {
                    bossMusicPlayer?.apply {
                        if (isPlaying) {
                            bossMusicPosition = currentPosition // Сохраняем позицию
                            pause()
                            android.util.Log.d("GameView", "Музыка босса поставлена на паузу на позиции ${bossMusicPosition}мс")
                        }
                    }
                } catch (e: Exception) {
                    android.util.Log.e("GameView", "Ошибка паузы музыки босса: ${e.message}")
                }
            }
            
            stopAllSounds() // Останавливаем звуки при паузе
            
            // Сохраняем состояние музыки PSILO
            stickerSystem.savePsiloMusicState()
            stickerSystem.stopPsiloMode()
            
            // Управление музыкой FLY теперь полностью в StickerSystem
            // Вызываем pause() у StickerSystem для корректной обработки музыки FLY
            stickerSystem.pause()
            
            // Сохраняем состояние музыки WEED и останавливаем её
            wasWeedMusicPlaying = isWeedModeActive
            if (wasWeedMusicPlaying) {
                weedMusicPosition = weedSoundPlayer?.currentPosition ?: 0
                android.util.Log.d("GameView", "🎵 Сохранена позиция музыки WEED: ${weedMusicPosition}мс")
            }
            stopWeedSound()
            
            // Сохраняем состояние музыки ALCO и останавливаем её
            wasAlcoMusicPlaying = alcoMusicPlayer?.isPlaying == true
            if (wasAlcoMusicPlaying) {
                alcoMusicPosition = alcoMusicPlayer?.currentPosition ?: 0
                android.util.Log.d("GameView", "🎵 Сохранена позиция музыки ALCO: ${alcoMusicPosition}мс")
            }
            stopAlcoMusic()
            
            handler.removeCallbacksAndMessages(null) // Останавливаем все задачи
            // НЕ очищаем бомбы при паузе - они должны продолжать отсчет времени
            invalidate()
        }
    }
    fun resumeGame() {
        if (isPaused) {
            isPaused = false
            android.util.Log.d("GameView", "Игра возобновлена: isGameActive=$isGameActive, isGameOver=$isGameOver, isStartIntroActive=$isStartIntroActive, isDeathAnimationActive=$isDeathAnimationActive")
            // Сбрасываем таймер кадра, чтобы исключить время паузы из deltaTime
            lastUpdateTime = System.currentTimeMillis()
            
            // Воспроизводим звук выхода из паузы
            if (pauseOutSoundId > 0) {
                gameSoundPool?.play(pauseOutSoundId, 1f, 1f, 1, 0, 1f)
                android.util.Log.d("GameView", "🔊 Звук выхода из паузы воспроизведен (ID: $pauseOutSoundId)")
            } else {
                android.util.Log.e("GameView", "❌ ОШИБКА: pauseOutSoundId = $pauseOutSoundId, звук выхода из паузы не воспроизведен")
            }
            
            // Проверяем и переинициализируем звуки при возобновлении игры
            checkAndReinitializeSounds()
            
            // Если это босс-уровень — продолжаем музыку босса с того же места
            if (isBossLevel && boss != null) {
                if (bossMusicPlayer != null) {
                    try {
                        // Проверяем, что плеер готов к воспроизведению
                        if (!bossMusicPlayer!!.isPlaying) {
                            // Дополнительная проверка состояния плеера
                            try {
                                bossMusicPlayer!!.start()
                                android.util.Log.d("GameView", "Музыка босса возобновлена после паузы с позиции ${bossMusicPosition}мс")
                            } catch (startException: Exception) {
                                android.util.Log.e("GameView", "Ошибка start() музыки босса: ${startException.message}")
                                // Если start() не работает, пересоздаем плеер с сохранением позиции
                                startBossMusicWithPosition(bossMusicPosition)
                            }
                        } else {
                            android.util.Log.d("GameView", "Музыка босса уже играет, возобновление не требуется")
                        }
                    } catch (e: Exception) {
                        android.util.Log.e("GameView", "Ошибка возобновления музыки босса: ${e.message}")
                        // Если не удалось возобновить, пересоздаем плеер с сохранением позиции
                        try {
                            startBossMusicWithPosition(bossMusicPosition)
                        } catch (e2: Exception) {
                            android.util.Log.e("GameView", "Ошибка пересоздания музыки босса: ${e2.message}")
                        }
                    }
                } else {
                    // Если это уровень босса, но плеер не создан, создаем его с сохранением позиции
                    android.util.Log.d("GameView", "Создаем плеер для музыки босса при возобновлении с позиции ${bossMusicPosition}мс")
                    startBossMusicWithPosition(bossMusicPosition)
                }
            }
            
                        // Восстанавливаем музыку PSILO
            stickerSystem.restorePsiloMusicState()
            
            // Восстанавливаем музыку FLY через StickerSystem
            stickerSystem.resume()
        
        // Восстанавливаем музыку ALCO если она играла до паузы
            if (wasAlcoMusicPlaying) {
                try {
                    if (alcoMusicPlayer == null) {
                        // Пересоздаем плеер если он был уничтожен
                        alcoMusicPlayer = MediaPlayer.create(context, R.raw.alco_music)
                        alcoMusicPlayer?.apply {
                            isLooping = true
                            seekTo(alcoMusicPosition) // Устанавливаем сохраненную позицию
                        }
                    }
                    alcoMusicPlayer?.start()
                    android.util.Log.d("GameView", "🎵 Музыка ALCO возобновлена после паузы с позиции ${alcoMusicPosition}мс")
                } catch (e: Exception) {
                    android.util.Log.e("GameView", "Ошибка возобновления музыки ALCO: ${e.message}")
                }
            }
            
            // Если пауза была во время стартового интро (start.wav), дозавершаем интро и стартуем уровень
            if (isStartIntroActive && !isGameOver && !isGameActive) {
                val now = System.currentTimeMillis()
                val elapsed = now - startIntroTime
                val remaining = if (elapsed >= startIntroDuration) 0L else (startIntroDuration - elapsed)
                android.util.Log.d("GameView", "Возобновление во время интро: elapsed=${elapsed}мс, remaining=${remaining}мс")

                handler.postDelayed({
                    if (isStartIntroActive && !isGameActive) {
                        isStartIntroActive = false
                        isGameActive = true
                        scrollSpeed = baseScrollSpeed
                        targetScrollSpeed = baseScrollSpeed
                        justRespawned = true

                        val startX = leftOffset + playerCol * cellSize + (cellSize - player.size) / 2
                        val startY = playerRow * cellSize + offsetY + (cellSize - player.size) / 2
                        player = Player(startX, startY)
                        player.turnUp()
                        isPlayerVisible = true

                        if (isBossLevel && boss == null) {
                            createBoss()
                        }

                        try {
                            if (board[playerRow][playerCol].isPlatform) {
                                updatePlayerPosition()
                            }
                        } catch (_: Exception) {}

                        startGameLoop()
                        controlsListener?.onControlsEnableChanged(!useSwipeControls)
                        invalidate()
                        android.util.Log.d("GameView", "Интро завершено после паузы, уровень запущен")
                    }
                }, remaining)
                return
            }
            
            // Специальная обработка для паузы во время анимации смерти
            if (isDeathAnimationActive) {
                android.util.Log.d("GameView", "Пауза во время анимации смерти - продолжаем анимацию")
                // Продолжаем анимацию смерти, не прерывая её
                startGameLoop()
                android.util.Log.d("GameView", "Анимация смерти продолжается")
            } else if (isDeathCurtainActive || isBlackScreenActive) {
                // Если уже идет шторка или черный экран, просто продолжаем
                startGameLoop()
                android.util.Log.d("GameView", "Продолжаем анимацию смерти (шторка/черный экран)")
            } else if (isGameActive && !isGameOver) {
                // Обычное возобновление игры
                startGameLoop()
                android.util.Log.d("GameView", "Игровой цикл перезапущен")
            } else {
                android.util.Log.d("GameView", "Игровой цикл НЕ перезапущен: isGameActive=$isGameActive, isGameOver=$isGameOver")
            }
            
            invalidate()
        }
    }
    fun exitToMenu() {
        android.util.Log.d("GameView", "Выход в меню: очищаем все состояния")
        
        // Останавливаем все игровые процессы
        isGameActive = false
        isPaused = false
        isStartIntroActive = false
        isGameOver = false
        isGameOverScreenActive = false
        
        // Останавливаем все звуки и музыку
        try {
            mediaPlayer?.apply {
                if (isPlaying) stop()
                release()
                mediaPlayer = null
                android.util.Log.d("GameView", "🎵 Обычная музыка уровня остановлена при выходе в меню")
            }
        } catch (e: Exception) {
            android.util.Log.e("GameView", "Ошибка остановки обычной музыки: ${e.message}")
        }
        
        // Останавливаем музыку GAME OVER
        try {
            gameOverPlayer?.apply {
                if (isPlaying) stop()
                release()
                gameOverPlayer = null
            }
            gameOverSoundPlayed = false
            android.util.Log.d("GameView", "🎵 Музыка GAME OVER остановлена при выходе в меню")
        } catch (e: Exception) {
            android.util.Log.e("GameView", "Ошибка остановки музыки GAME OVER: ${e.message}")
        }
        
        stopAllSounds()
        stopBossMusic()
        stickerSystem.stopPsiloMode() // Останавливаем музыку PSILO при выходе в меню
        stickerSystem.stopFlyMode() // Останавливаем музыку FLY при выходе в меню
        stopWeedSound() // Останавливаем музыку WEED при выходе в меню
        stopAlcoMusic() // Останавливаем музыку ALCO при выходе в меню
        android.util.Log.d("GameView", "🎵 Музыка босса остановлена при выходе в меню")
        android.util.Log.d("GameView", "🎵 Музыка PSILO остановлена при выходе в меню")
        android.util.Log.d("GameView", "🎵 Музыка FLY остановлена при выходе в меню")
        android.util.Log.d("GameView", "🎵 Музыка WEED остановлена при выходе в меню")
        android.util.Log.d("GameView", "🎵 Музыка ALCO остановлена при выходе в меню")
        
        // Очищаем все анимации и эффекты
        isDeathAnimationActive = false
        isDeathCurtainActive = false
        isBlackScreenActive = false
        isPlayerVisible = false
        
        // Останавливаем все задачи
        handler.removeCallbacksAndMessages(null)
        
        invalidate()
    }
    /**
     * Обрабатывает нажатие кнопки "Назад" во время игры
     * @param onExitToMenu callback для выхода в главное меню
     */
    fun handleBackButton(onExitToMenu: () -> Unit) {
        when {
            isStartIntroActive -> {
                // Если идет интро, показываем диалог подтверждения выхода
                AlertDialog.Builder(context)
                    .setTitle(context.getString(R.string.confirm_exit_title))
                    .setMessage(context.getString(R.string.confirm_exit_message))
                    .setPositiveButton(context.getString(R.string.exit)) { _: android.content.DialogInterface, _: Int ->
                        isStartIntroActive = false
                        try {
                            mediaPlayer?.apply {
                                if (isPlaying) stop()
                                release()
                                mediaPlayer = null
                            }
                        } catch (_: Exception) {}
                        stopAllSounds()
                        stopBossMusic()
                        stickerSystem.stopPsiloMode() // Останавливаем музыку PSILO при выходе
                        stickerSystem.stopFlyMode() // Останавливаем музыку FLY при выходе
                        stopWeedSound() // Останавливаем музыку WEED при выходе
                        stopAlcoMusic() // Останавливаем музыку ALCO при выходе
                        onExitToMenu()
                    }
                    .setNegativeButton(context.getString(R.string.stay)) { dialog: android.content.DialogInterface, _: Int ->
                        dialog.dismiss()
                    }
                    .setCancelable(false)
                    .show()
            }
            isGameOverScreenActive -> {
                // Если показывается экран GAME OVER, показываем диалог подтверждения выхода
                AlertDialog.Builder(context)
                    .setTitle(context.getString(R.string.confirm_exit_title))
                    .setMessage(context.getString(R.string.confirm_exit_message))
                    .setPositiveButton(context.getString(R.string.exit)) { _: android.content.DialogInterface, _: Int ->
                        exitToMenu()
                        onExitToMenu()
                    }
                    .setNegativeButton(context.getString(R.string.stay)) { dialog: android.content.DialogInterface, _: Int ->
                        dialog.dismiss()
                    }
                    .setCancelable(false)
                    .show()
            }
            isPaused -> {
                // Если игра уже на паузе, второе нажатие "Назад" = показываем диалог подтверждения выхода
                AlertDialog.Builder(context)
                    .setTitle(context.getString(R.string.confirm_exit_title))
                    .setMessage(context.getString(R.string.confirm_exit_message))
                    .setPositiveButton(context.getString(R.string.exit)) { _: android.content.DialogInterface, _: Int ->
                        exitToMenu()
                        onExitToMenu()
                    }
                    .setNegativeButton(context.getString(R.string.stay)) { dialog: android.content.DialogInterface, _: Int ->
                        dialog.dismiss()
                    }
                    .setCancelable(false)
                    .show()
            }
            isGameActive && !isGameOver -> {
                // Если игра активна, первое нажатие "Назад" = пауза
                pauseGame()
            }
            else -> {
                // В других случаях - выход в меню
                onExitToMenu()
            }
        }
    }
    /**
     * Обновляет босса и его снаряды
     */
    private fun updateBoss(deltaTime: Float, currentTime: Long) {
        boss?.let { boss ->
            // Обновляем анимацию появления босса
            if (isBossIntroActive) {
                val elapsed = currentTime - bossIntroStartTime
                val progress = min(1f, elapsed.toFloat() / bossIntroDuration)
                
                // Используем фиксированные позиции для плавной анимации
                val bossTargetX = player.x - Boss.SIZE / 2f // X позиция всегда центрирована относительно игрока
                
                // Плавно перемещаем босса сверху вниз
                boss.x = bossTargetX
                boss.y = lerp(bossIntroStartY, bossIntroTargetY, progress)
                
                // Логируем каждые 500мс для отладки
                if (elapsed % 500 < 16) { // Примерно каждые 500мс
                    android.util.Log.d("GameView", "🎮 Анимация босса: elapsed=${elapsed}ms, progress=$progress, позиция (${boss.x}, ${boss.y})")
                }
                
                if (progress >= 1f) {
                    // Анимация завершена
                    isBossIntroActive = false
                    boss.phase = Boss.BossPhase.PHASE_1 // Переходим к первой фазе
                    android.util.Log.d("GameView", "🎮 Анимация появления босса завершена, переходим к фазе 1, финальная позиция (${boss.x}, ${boss.y})")
                }
                return // Не обновляем босса во время анимации появления
            }
            
            // Обновляем босса
            boss.update(deltaTime, width.toFloat(), height.toFloat(), player.x, player.y, currentTime)
            
            // Инициализируем таймер атаки при переходе в фазу 3
            if (boss.health <= 30 && boss.phase == Boss.BossPhase.PHASE_3 && lastBossAttackTime == 0L) {
                lastBossAttackTime = currentTime
            }
            
            // ПРОСТАЯ ЛОГИКА: Если здоровье ≤ 30, стреляем веером каждые 2 секунды
            if (boss.health <= 30 && lastBossAttackTime + 2000 < currentTime && !isBossDeathActive) {
                performBossAttack(boss)
                lastBossAttackTime = currentTime
            }
            // Если здоровье > 30, используем обычную логику атак
            else if (boss.health > 30 && boss.canAttack() && !isBossDeathActive) {
                performBossAttack(boss)
                boss.resetAttackTimer()
            }
            
            // Обновляем снаряды босса
            bossProjectiles.forEach { projectile ->
                projectile.update(deltaTime)
            }
            
            // Удаляем неактивные снаряды
            bossProjectiles.removeAll { !it.isActive }
            

            
            // Проверяем столкновения снарядов с игроком
            // НЕ проверяем столкновения если босс мертв или в процессе смерти
            if (boss.phase != Boss.BossPhase.DEFEATED && !isBossDeathActive) {
                bossProjectiles.forEach { projectile ->
                    if (projectile.isActive && checkCollision(player.x, player.y, player.size, projectile.x, projectile.y, BossProjectile.SIZE)) {
                        android.util.Log.d("GameView", "💀 СТОЛКНОВЕНИЕ С СНАРЯДОМ БОССА!")
                        if (!isLevelComplete && !isInvulnerabilityEnabled) {
                            activeBombs.clear() // Очищаем активные бомбы при столкновении с снарядом босса
                            bombExplosionParticles.clear() // Очищаем частицы взрыва
                            isBombExplosionActive = false
                            gameOver()
                            return
                        }
                    }
                }
            }
            

            
            // Проверяем столкновение игрока с боссом (используем правильный хитбокс)
            // НЕ проверяем столкновения если босс мертв или в процессе смерти
            if (boss.phase != Boss.BossPhase.DEFEATED && !isBossDeathActive) {
                val bossHitboxWidth = 300f
                val bossHitboxHeight = 200f
                val bossHitboxOffsetX = (Boss.SIZE - bossHitboxWidth) / 2f
                val bossHitboxOffsetY = (Boss.SIZE - bossHitboxHeight) / 2f - 120f // Поднимаем хитбокс на 120 пикселей
                val bossHitboxX = boss.x + bossHitboxOffsetX
                val bossHitboxY = boss.y + bossHitboxOffsetY
                
                if (checkCollision(player.x, player.y, player.size, bossHitboxX, bossHitboxY, bossHitboxWidth)) {
                    android.util.Log.d("GameView", "💀 СТОЛКНОВЕНИЕ С БОССОМ!")
                    if (!isLevelComplete && !isInvulnerabilityEnabled) {
                        activeBombs.clear() // Очищаем активные бомбы при столкновении с боссом
                        bombExplosionParticles.clear() // Очищаем частицы взрыва
                        isBombExplosionActive = false
                        gameOver()
                        return
                    }
                }
            }
            
            // Проверяем победу над боссом
            if (boss.phase == Boss.BossPhase.DEFEATED && !isBossDeathActive && !isLevelComplete) {
                android.util.Log.d("GameView", "🎉 БОСС ПОБЕЖДЕН! Запускаем анимацию смерти")
                startBossDeathAnimation()
            }
        }
    }
    


    /**
     * Запускает анимацию смерти босса
     */
    private fun startBossDeathAnimation() {
        isBossDeathActive = true
        isBossBoomSoundPlayed = false // сбрасываем флаг для звука взрыва босса
        bossDeathStartTime = System.currentTimeMillis()
        bossDeathPhase = BossDeathPhase.STOPPING
        bossDeathParticles.clear()
        bossVictoryTextAlpha = 0f
        bossDeathShake = 0f
        bossDeathBonus = 500 // Бонус за победу над боссом
        
        // Останавливаем движение босса
        boss?.let { currentBoss ->
            currentBoss.isActive = false
        }
        
        // Деактивируем все снаряды босса
        bossProjectiles.forEach { projectile ->
            projectile.isActive = false
        }
        
        // Воспроизводим звук смерти босса (через SoundPool)
        playBossDeadSound()
        
        android.util.Log.d("GameView", "💀 Анимация смерти босса запущена")
    }
    
    /**
     * Обновляет анимацию смерти босса
     */
    private fun updateBossDeathAnimation(deltaTime: Float, currentTime: Long) {
        if (!isBossDeathActive) return
        
        val elapsed = currentTime - bossDeathStartTime
        val progress = elapsed.toFloat() / bossDeathDuration
        
        when (bossDeathPhase) {
            BossDeathPhase.STOPPING -> {
                // Фаза 1: Босс останавливается (0-0.1)
                if (progress >= 0.1f) {
                    bossDeathPhase = BossDeathPhase.GLOWING
                    android.util.Log.d("GameView", "💀 Фаза GLOWING началась")
                }
            }
            BossDeathPhase.GLOWING -> {
                // Фаза 2: Босс светится (0.1-0.2)
                if (progress >= 0.2f) {
                    bossDeathPhase = BossDeathPhase.EXPLODING
                    createBossExplosion()
                    android.util.Log.d("GameView", "💀 Фаза EXPLODING началась")
                }
            }
            BossDeathPhase.EXPLODING -> {
                // Фаза 3: Босс взрывается (0.2-0.5)
                if (!isBossBoomSoundPlayed) {
                    try {
                        gameSoundPool?.play(bossBoomSoundId, 1f, 1f, 1, 0, 1f)
                        isBossBoomSoundPlayed = true
                        android.util.Log.d("GameView", "💥 Звук взрыва босса воспроизведен через SoundPool")
                    } catch (e: Exception) {
                        android.util.Log.e("GameView", "Ошибка воспроизведения звука взрыва босса: ", e)
                    }
                }
                bossDeathShake = (1f - (progress - 0.2f) / 0.3f).coerceIn(0f, 1f) * 10f
                
                // Обновляем частицы
                bossDeathParticles.forEach { particle ->
                    particle.update(deltaTime)
                }
                bossDeathParticles.removeAll { !it.isActive() }
                
                if (progress >= 0.5f) {
                    bossDeathPhase = BossDeathPhase.VICTORY
                    android.util.Log.d("GameView", "💀 Фаза VICTORY началась")
                    // Как только появилась надпись ПОБЕДА — запускаем мелодию победы и синхронизацию со шторкой
                    if (!isLevelComplete) {
                        // Замораживаем геймплей до шторок
                        isAutoCompleteActive = true
                        targetScrollSpeed = 0f
                        scrollSpeed = 0f
                        isProcessingTap = true
                         isLevelComplete = true
                         levelCompleteTime = System.currentTimeMillis()
                         startVictoryThenCurtainSync()
                    }
                }
            }
            BossDeathPhase.VICTORY -> {
                // Фаза 4: Показываем текст "VICTORY" (0.5-0.6) - 1.5 секунды показа
                bossVictoryTextAlpha = ((progress - 0.5f) / 0.1f).coerceIn(0f, 1f)
                if (progress >= 0.6f) {
                    bossDeathPhase = BossDeathPhase.FINISHED
                    android.util.Log.d("GameView", "💀 Фаза FINISHED началась")
                }
            }
            BossDeathPhase.FINISHED -> {
                // Фаза 5: Пауза для наслаждения победой (0.6-1.0)
                if (progress >= 1.0f) {
                    // Анимация завершена
                    isBossDeathActive = false
                    score += bossDeathBonus
                    // Полностью удаляем босса после завершения анимации
                    boss = null
                    bossProjectiles.clear()
                    android.util.Log.d("GameView", "💀 Анимация смерти босса завершена, бонус: +$bossDeathBonus, босс удален")
                    // На этой фазе больше ничего не запускаем — переход к шторке уже инициирован в начале VICTORY
                }
            }
        }
    }
    
    /**
     * Создает эффект взрыва босса
     */
    private fun createBossExplosion() {
        boss?.let { currentBoss ->
            val centerX = currentBoss.x + Boss.SIZE / 2f
            val centerY = currentBoss.y + Boss.SIZE / 2f
            
            // Создаем МАССИВНЫЙ взрыв с розовыми и красными частицами
            for (i in 0 until 200) { // Увеличили количество частиц до 200!
                val angle = (i * 1.8f) * (Math.PI / 180f) // 1.8 градуса между частицами (360/200)
                val speed = (600..1500).random().toFloat() // Увеличили скорость до 1500!
                val particle = BossDeathParticle(
                    x = centerX,
                    y = centerY,
                    velocityX = (kotlin.math.sin(angle) * speed).toFloat(),
                    velocityY = (kotlin.math.cos(angle) * speed).toFloat(),
                    alpha = 1f,
                    scale = (1.5f + Math.random() * 3f).toFloat(), // Увеличили размер до 4.5
                    color = when (i % 6) {
                        0 -> Color.rgb(255, 20, 147) // Deep Pink
                        1 -> Color.rgb(255, 105, 180) // Hot Pink
                        2 -> Color.rgb(255, 0, 255) // Magenta
                        3 -> Color.rgb(255, 0, 0) // Red
                        4 -> Color.rgb(220, 20, 60) // Crimson
                        else -> Color.rgb(255, 192, 203) // Light Pink
                    },
                    gravity = (30f + Math.random() * 50f).toFloat() // Случайная гравитация для разнообразия
                )
                bossDeathParticles.add(particle)
            }
            
            // Дополнительные частицы с случайными направлениями для хаотичности
            for (i in 0 until 150) {
                val randomAngle = (Math.random() * 2 * Math.PI).toFloat()
                val speed = (800..2000).random().toFloat() // Еще более быстрые частицы
                val particle = BossDeathParticle(
                    x = centerX,
                    y = centerY,
                    velocityX = (kotlin.math.sin(randomAngle) * speed).toFloat(),
                    velocityY = (kotlin.math.cos(randomAngle) * speed).toFloat(),
                    alpha = 1f,
                    scale = (0.8f + Math.random() * 2.2f).toFloat(),
                    color = when ((i + 50) % 5) {
                        0 -> Color.rgb(255, 0, 0) // Red
                        1 -> Color.rgb(255, 20, 147) // Deep Pink
                        2 -> Color.rgb(220, 20, 60) // Crimson
                        3 -> Color.rgb(255, 105, 180) // Hot Pink
                        else -> Color.rgb(255, 0, 255) // Magenta
                    },
                    gravity = (20f + Math.random() * 80f).toFloat() // Разная гравитация
                )
                bossDeathParticles.add(particle)
            }
        }
    }
    
    /**
     * Выполняет атаку босса
     */
    private fun performBossAttack(boss: Boss) {
        playBossShootSound()
        
        // Если здоровье ≤ 30, ВСЕГДА используем веерный выстрел
        if (boss.health <= 30) {
            // Веерный выстрел из центра спрайта босса
            val bossCenterX = boss.x + Boss.SIZE / 2f
            val bossCenterY = boss.y + Boss.SIZE / 2f

            for (i in 0..4) {
                val angle = (i - 2) * 0.3f // -0.6 до 0.6 радиан
                val projectile = BossProjectile(
                    id = (System.currentTimeMillis() % Int.MAX_VALUE).toInt() + i,
                    x = bossCenterX - BossProjectile.SIZE / 2f,
                    y = bossCenterY - BossProjectile.SIZE / 2f,
                    velocityX = sin(angle) * 200f,
                    velocityY = cos(angle) * 200f + 100f
                )
                android.util.Log.d("GameView", "🎯 ВЕЕРНЫЙ СНАРЯД $i: угол ${angle}рад, скорость (${projectile.velocityX}, ${projectile.velocityY})")
                bossProjectiles.add(projectile)
            }
            return
        }
        
        when (boss.phase) {
            Boss.BossPhase.PHASE_1 -> {
                // Одиночный выстрел в игрока из центра спрайта босса
                val bossCenterX = boss.x + Boss.SIZE / 2f
                val bossCenterY = boss.y + Boss.SIZE / 2f
                val projectileX = bossCenterX - BossProjectile.SIZE / 2f
                val projectileY = bossCenterY - BossProjectile.SIZE / 2f
                val projectile = BossProjectile(
                    id = (System.currentTimeMillis() % Int.MAX_VALUE).toInt(),
                    x = projectileX,
                    y = projectileY,
                    velocityX = (player.x - bossCenterX) * 0.5f,
                    velocityY = (player.y - bossCenterY) * 0.5f + 100f
                )
                android.util.Log.d("GameView", "🎯 Снаряд создан: позиция (${projectile.x}, ${projectile.y}), скорость (${projectile.velocityX}, ${projectile.velocityY})")
                bossProjectiles.add(projectile)
            }
            Boss.BossPhase.PHASE_2 -> {
                // Двойной выстрел из центра спрайта босса
                val bossCenterX = boss.x + Boss.SIZE / 2f
                val bossCenterY = boss.y + Boss.SIZE / 2f
                val projectile1 = BossProjectile(
                    id = (System.currentTimeMillis() % Int.MAX_VALUE).toInt(),
                    x = bossCenterX - BossProjectile.SIZE / 2f - 20f,
                    y = bossCenterY - BossProjectile.SIZE / 2f,
                    velocityX = (player.x - bossCenterX) * 0.4f,
                    velocityY = (player.y - bossCenterY) * 0.4f + 100f
                )
                val projectile2 = BossProjectile(
                    id = (System.currentTimeMillis() % Int.MAX_VALUE).toInt() + 1,
                    x = bossCenterX - BossProjectile.SIZE / 2f + 20f,
                    y = bossCenterY - BossProjectile.SIZE / 2f,
                    velocityX = (player.x - bossCenterX) * 0.6f,
                    velocityY = (player.y - bossCenterY) * 0.6f + 100f
                )
                android.util.Log.d("GameView", "🎯 Двойной выстрел: снаряд1 (${projectile1.x}, ${projectile1.y}), снаряд2 (${projectile2.x}, ${projectile2.y})")
                bossProjectiles.add(projectile1)
                bossProjectiles.add(projectile2)
            }
            Boss.BossPhase.PHASE_3 -> {
                // Эта логика больше не используется - веерные выстрелы обрабатываются выше
                // Оставляем пустым для совместимости
            }
            else -> {} // INTRO и DEFEATED не атакуют
        }
    }
    
    /**
     * Проверяет столкновение между двумя объектами
     */
    private fun checkCollision(x1: Float, y1: Float, size1: Float, x2: Float, y2: Float, size2: Float): Boolean {
        return x1 < x2 + size2 && x1 + size1 > x2 && y1 < y2 + size2 && y1 + size1 > y2
    }
    /**
     * Останавливает все звуки игры
     */
    fun stopAllSounds() {
        try {
            // Останавливаем все MediaPlayer'ы
            mediaPlayer?.apply {
                if (isPlaying) stop()
                release()
                mediaPlayer = null
            }
            
            jumpPlayer?.apply {
                if (isPlaying) stop()
                release()
                jumpPlayer = null
            }
            
            jumpLongPlayer?.apply {
                if (isPlaying) stop()
                release()
                jumpLongPlayer = null
            }
            
            gameOverPlayer?.apply {
                if (isPlaying) stop()
                release()
                gameOverPlayer = null
            }
            
            enemySpawnPlayer?.apply {
                if (isPlaying) stop()
                release()
                enemySpawnPlayer = null
            }
            
            // Музыка FLY управляется через StickerSystem
            
            gameSoundPool?.apply {
                release()
                gameSoundPool = null
            }
            
            weedSoundPlayer?.apply {
                if (isPlaying) stop()
                release()
                weedSoundPlayer = null
            }
            
            scorePlayer?.apply {
                if (isPlaying) stop()
                release()
                scorePlayer = null
            }
            
            bossMusicPlayer?.apply {
                if (isPlaying) stop()
                release()
                bossMusicPlayer = null
            }
            
            // НЕ останавливаем bossHitPlayer в stopAllSounds - он должен доиграть до конца
            // bossHitPlayer?.apply {
            //     if (isPlaying) stop()
            //     release()
            //     bossHitPlayer = null
            // }
            
            // НЕ освобождаем bossDeadPlayer в stopAllSounds - он может быть нужен для анимации смерти босса
            // bossDeadPlayer?.apply {
            //     if (isPlaying) stop()
            //     release()
            //     bossDeadPlayer = null
            // }
            
            // Ранее освобождали MediaPlayer bossShoot — теперь стрельба босса через SoundPool
            
            // НЕ ОСВОБОЖДАЕМ ресурсы фонов в stopAllSounds - только звуки!
            // Фоны должны сохраняться между паузами игры
            
            android.util.Log.d("GameView", "Все звуки остановлены")
        } catch (e: Exception) {
            android.util.Log.e("GameView", "Ошибка остановки звуков: ${e.message}")
        }
    }

    // Для обратного вызова при спавне врага
    fun onEnemySpawn() {
        try {
            gameSoundPool?.play(enemySoundId, 1f, 1f, 1, 0, 1f)
        } catch (e: Exception) {}
    }

    companion object {
        private fun <T> Array<out T>.getOrNull(index: Int): T? =
            if (index in indices) get(index) else null
            
        private fun lerp(start: Float, end: Float, fraction: Float): Float {
            return start + (end - start) * fraction
        }
    }

    /**
     * Инициализирует фон для текущего уровня
     */
    private fun initializeBackground() {
        android.util.Log.d("GameView", "🔄 initializeBackground для уровня $currentLevel")
        
        val backgroundType = getBackgroundForLevel(currentLevel)
        
        // Полная очистка старых фонов
        currentBackgroundBitmap?.recycle() 
        currentBackgroundBitmap = null
        nextBackgroundBitmap?.recycle()
        nextBackgroundBitmap = null
        
        // Сбрасываем состояние переходов
        isBackgroundTransition = false
        transitionAlpha = 0f
        
        // Создаем новый фон
        currentBackgroundBitmap = createBackground(backgroundType)
        backgroundOffsetY = 0f
        
        android.util.Log.d("GameView", "✅ Фон создан: ${currentBackgroundBitmap != null}")
    }
    /**
     * Запускает плавный переход на новый фон
     */
    private fun startBackgroundTransition(newType: BackgroundType) {
        if (isBackgroundTransition) return // Уже идет переход
        
        nextBackgroundBitmap?.recycle() // Освобождаем предыдущий новый фон
        nextBackgroundBitmap = createBackground(newType)
        
        isBackgroundTransition = true
        transitionStartTime = System.currentTimeMillis()
        transitionAlpha = 0f
        
        android.util.Log.d("GameView", "Начат переход фона на: $newType")
    }
    /**
     * Обновляет анимацию перехода фонов
     */
    private fun updateBackgroundTransition() {
        if (!isBackgroundTransition) return
        
        val elapsed = System.currentTimeMillis() - transitionStartTime
        transitionAlpha = (elapsed.toFloat() / transitionDuration).coerceIn(0f, 1f)
        
        if (transitionAlpha >= 1f) {
            // Переход завершен
            currentBackgroundBitmap?.recycle()
            currentBackgroundBitmap = nextBackgroundBitmap
            nextBackgroundBitmap = null
            isBackgroundTransition = false
            transitionAlpha = 0f
            
            android.util.Log.d("GameView", "Переход фона завершен")
        }
    }
    /**
     * Обновляет скроллинг фона
     */
    private fun updateBackgroundScroll() {
        val oldOffset = backgroundOffsetY
        // ИСПРАВЛЕНИЕ: ПРОТИВОПОЛОЖНЫЙ скроллинг фона (в противоположном направлении от платформ)
        backgroundOffsetY -= scrollSpeed * backgroundScrollSpeed
        
        // Цикличность для бесшовного скроллинга
        currentBackgroundBitmap?.let { bg ->
            val bgHeight = bg.height.toFloat()
            
            // ИСПРАВЛЕНИЕ: Правильная логика сброса для противоположного направления скроллинга
            // Когда фон уходит вниз (backgroundOffsetY становится отрицательным), 
            // нужно сбросить его вверх, чтобы он появился сверху
            if (backgroundOffsetY <= -bgHeight) {
                backgroundOffsetY += bgHeight
                android.util.Log.d("GameView", "🔄 Фон прокрутился вниз, сброс offset: $oldOffset -> $backgroundOffsetY")
            }
            // Дополнительная проверка для случаев, когда offset становится слишком большим
            if (backgroundOffsetY > 0) {
                backgroundOffsetY -= bgHeight
                android.util.Log.d("GameView", "🔄 Фон прокрутился вверх, сброс offset: $oldOffset -> $backgroundOffsetY")
            }
        }
    }
    /**
     * Отрисовывает фон с поддержкой WEED overlay и параллакс-скроллинга
     */
    private fun drawBackground(canvas: Canvas) {
        if (width <= 0 || height <= 0) return
        
        // Сначала рисуем ОБЫЧНЫЙ фон с параллакс-скроллингом (он всегда есть)
        currentBackgroundBitmap?.let { bg ->
            val bgHeight = bg.height.toFloat()
            val bgWidth = bg.width.toFloat()
            
            // ИСПРАВЛЕНИЕ: Правильная нормализация offset для отрицательных значений
            // Используем формулу, которая работает как для положительных, так и для отрицательных значений
            val normalizedOffsetY = ((backgroundOffsetY % bgHeight) + bgHeight) % bgHeight
            
            // Вычисляем видимую область фона
            val visibleHeight = height.toFloat()
            
            // Рисуем видимую часть фона
            val srcRect = Rect(0, normalizedOffsetY.toInt(), bgWidth.toInt(), 
                             (normalizedOffsetY + visibleHeight).toInt())
            val dstRect = Rect(0, 0, width, height)
            
            // Если видимая область выходит за пределы фона, рисуем дополнительную часть
            if (normalizedOffsetY + visibleHeight > bgHeight) {
                // Рисуем основную часть
                val mainSrcRect = Rect(0, normalizedOffsetY.toInt(), bgWidth.toInt(), bgHeight.toInt())
                val mainDstRect = Rect(0, 0, width, (bgHeight - normalizedOffsetY).toInt())
                canvas.drawBitmap(bg, mainSrcRect, mainDstRect, null)
                
                // Рисуем дополнительную часть сверху (зацикливание)
                val extraHeight = (normalizedOffsetY + visibleHeight - bgHeight).toInt()
                val extraSrcRect = Rect(0, 0, bgWidth.toInt(), extraHeight)
                val extraDstRect = Rect(0, (bgHeight - normalizedOffsetY).toInt(), width, height)
                canvas.drawBitmap(bg, extraSrcRect, extraDstRect, null)
            } else {
                // Рисуем обычную видимую область
                canvas.drawBitmap(bg, srcRect, dstRect, null)
            }
        }
        
        // ПОВЕРХ обычного фона рисуем WEED оверлей (если активен и видим)
        if (stickerSystem.isWeedActive() && stickerSystem.getWeedOverlayAlpha() > 0f) {
            weedOverlayBitmap?.let { weedBg ->
                val overlayPaint = Paint().apply {
                    alpha = (stickerSystem.getWeedOverlayAlpha() * 255).toInt().coerceIn(0, 255)
                    isAntiAlias = true
                }
                drawRotatingWeedBackground(canvas, weedBg, overlayPaint)
            }
        }
        

    }
    
    // Старая функция drawDissolveBackground удалена - больше не используется
    
    /**
     * Рисует психоделическую вуаль с красно-голубым градиентом между фоном и уровнем
     */
    private fun drawPsiloOverlay(canvas: Canvas) {
        val alpha = (stickerSystem.getPsiloIntensity() * 120).toInt().coerceIn(0, 120)
        val paint = Paint().apply {
            this.alpha = alpha
            isAntiAlias = true
        }

        // Если активен ZOOM, вычисляем прямоугольник в координатах ДО масштабирования,
        // который полностью покрывает экран ПОСЛЕ масштабирования (центр масштабирования — середина экрана)
        val scale = if (stickerSystem.isZoomActive()) stickerSystem.getZoomScale() else 1f
        val (left, top, right, bottom) = if (scale < 1f) {
            val visibleWidth = width / scale
            val visibleHeight = height / scale
            val l = (width - visibleWidth) / 2f
            val t = (height - visibleHeight) / 2f
            val r = l + visibleWidth
            val b = t + visibleHeight
            listOf(l, t, r, b)
        } else {
            listOf(0f, 0f, width.toFloat(), height.toFloat())
        }

        // Вертикальный градиент в границах рассчитанного прямоугольника
        val shader = LinearGradient(
            0f, top, 0f, bottom,
            intArrayOf(Color.RED, Color.CYAN, Color.MAGENTA, Color.BLUE),
            floatArrayOf(0f, 0.4f, 0.7f, 1f),
            Shader.TileMode.CLAMP
        )
        paint.shader = shader
        canvas.drawRect(left, top, right, bottom, paint)
    }
    /**
     * Рисует ALCO эффект с волновыми искажениями и сильной пульсацией
     */
    private fun drawAlcoOverlay(canvas: Canvas) {
        val baseAlpha = (stickerSystem.getAlcoIntensity() * 180).toInt().coerceIn(0, 180) // Сильно увеличена прозрачность
        
        // Агрессивная пульсация
        val pulseIntensity = 0.2f + 0.8f * (0.5f + 0.5f * kotlin.math.sin(alcoPulsePhase * 3 * kotlin.math.PI.toFloat()))
        val alpha = (baseAlpha * pulseIntensity).toInt().coerceIn(0, 180)
        
        // Вычисляем центр экрана в начале
        val centerX = width / 2f
        val centerY = height / 2f
        
        // Создаем эффект "жидкого стекла" с сильными волновыми искажениями
        val matrix = Matrix()
        val waveIntensity = 40f * stickerSystem.getAlcoIntensity() // Сильно увеличена сила волн
        val distortionAmount = waveIntensity * 0.004f // Увеличена сила искажений
        
        // Применяем более сложные синусоидальные искажения по обеим осям
        matrix.setSkew(
            kotlin.math.sin(alcoPulsePhase * 2 * kotlin.math.PI.toFloat()) * distortionAmount * 1.5f,
            kotlin.math.cos(alcoPulsePhase * 3 * kotlin.math.PI.toFloat()) * distortionAmount * 1.2f
        )
        
        // Добавляем более сильное вращение для эффекта "покачивания"
        val rotationAngle = kotlin.math.sin(alcoPulsePhase * 5 * kotlin.math.PI.toFloat()) * 3f
        matrix.postRotate(rotationAngle, centerX, centerY)
        
        // Основной золотистый оверлей с сильным размытием
        val mainPaint = Paint().apply {
            this.alpha = alpha
            isAntiAlias = true
            maskFilter = BlurMaskFilter(12f, BlurMaskFilter.Blur.NORMAL) // Сильное размытие
        }
        
        // Золотистый радиальный градиент от центра
        val radius = kotlin.math.sqrt((width * width + height * height).toFloat()) / 2f
        
        val mainShader = RadialGradient(
            centerX, centerY, radius,
            intArrayOf(
                Color.argb(alpha, 255, 215, 0), // Золотистый в центре
                Color.argb(alpha, 255, 165, 0), // Оранжевый
                Color.argb(alpha, 255, 140, 0), // Темно-оранжевый
                Color.argb(alpha, 255, 100, 0), // Еще темнее
                Color.TRANSPARENT // Прозрачный по краям
            ),
            floatArrayOf(0f, 0.2f, 0.5f, 0.8f, 1f),
            Shader.TileMode.CLAMP
        )
        mainPaint.shader = mainShader
        
        // Применяем искажения через Paint вместо canvas.concat для избежания конфликтов с ZOOM
        val distortedPaint = Paint().apply {
            this.alpha = alpha
            isAntiAlias = true
            maskFilter = BlurMaskFilter(12f, BlurMaskFilter.Blur.NORMAL)
            shader = mainShader
        }
        
        // Рисуем основной оверлей
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), distortedPaint)
        
        // Дополнительная виньетка без искажений canvas
        val vignettePaint = Paint().apply {
            this.alpha = (alpha * 0.8f).toInt().coerceIn(0, 100)
            isAntiAlias = true
            maskFilter = BlurMaskFilter(8f, BlurMaskFilter.Blur.NORMAL)
        }
        
        val vignetteShader = RadialGradient(
            centerX, centerY, radius * 0.6f,
            intArrayOf(Color.TRANSPARENT, Color.argb(alpha, 139, 69, 19)), // Коричневый по краям
            floatArrayOf(0f, 1f),
            Shader.TileMode.CLAMP
        )
        vignettePaint.shader = vignetteShader
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), vignettePaint)
        
        // Пульсирующие светящиеся рамки
        val glowPaint = Paint().apply {
            color = Color.argb((alpha * 0.7f).toInt(), 255, 215, 0)
            style = Paint.Style.STROKE
            strokeWidth = 6f
            maskFilter = BlurMaskFilter(8f, BlurMaskFilter.Blur.NORMAL)
        }
        
        val glowAlpha = (alpha * pulseIntensity * 0.8f).toInt().coerceIn(0, 100)
        glowPaint.alpha = glowAlpha
        
        // Рисуем несколько рамок с разными размерами для эффекта глубины
        canvas.drawRect(10f, 10f, width - 10f, height - 10f, glowPaint)
        canvas.drawRect(20f, 20f, width - 20f, height - 20f, glowPaint)
        canvas.drawRect(30f, 30f, width - 30f, height - 30f, glowPaint)
        
        // Убираем волнистые линии - они не нужны
    }
    
    /**
     * Отрисовывает вращающийся WEED фон вокруг центра экрана
     */
    private fun drawRotatingWeedBackground(canvas: Canvas, weedBg: Bitmap, paint: Paint) {
        // Сохраняем состояние canvas
        canvas.save()
        
        // Центр экрана
        val centerX = width / 2f
        val centerY = height / 2f
        
        // Перемещаем точку вращения в центр экрана
        canvas.translate(centerX, centerY)
        
        // Поворачиваем canvas
        canvas.rotate(stickerSystem.getWeedRotationAngle())
        
        // ИСПРАВЛЕНИЕ: Правильное масштабирование для квадратного фона
        // Вычисляем диагональ экрана для полного покрытия при вращении
        val diagonal = kotlin.math.sqrt((width * width + height * height).toFloat())
        
        // Для квадратного фона нужно растянуть его до размера диагонали
        // чтобы он покрывал весь экран при любом угле поворота
        val finalSize = diagonal * 1.1f // Небольшой запас для избежания пустых углов
        
        // Рисуем ОДИН экземпляр фона по центру экрана
        // Canvas уже сдвинут в центр, поэтому рисуем от -size/2 до +size/2
        val left = -finalSize / 2
        val top = -finalSize / 2
        val right = finalSize / 2
        val bottom = finalSize / 2
        
        val destRect = RectF(left, top, right, bottom)
        
        // Рисуем весь bitmap в квадратную область
        // Это растянет квадратный фон (1000x1000) в нужный размер
        canvas.drawBitmap(weedBg, null, destRect, paint)
        
        // Восстанавливаем состояние canvas
        canvas.restore()
    }

    /**
     * Публичная функция для смены фона по запросу (например, от стикеров)
     */
    fun changeBackgroundTo(backgroundType: BackgroundType) {
        startBackgroundTransition(backgroundType)
        android.util.Log.d("GameView", "Смена фона запрошена извне на: $backgroundType")
    }
    
    /**
     * Мгновенно меняет фон без анимации перехода (для эффектов типа WEED)
     */
    private fun changeBackgroundInstantly(backgroundType: BackgroundType) {
        // Останавливаем любой текущий переход
        isBackgroundTransition = false
        transitionAlpha = 0f
        
        // Освобождаем старые фоны
        currentBackgroundBitmap?.recycle()
        nextBackgroundBitmap?.recycle()
        nextBackgroundBitmap = null
        
        // Создаем новый фон и устанавливаем как текущий
        currentBackgroundBitmap = createBackground(backgroundType)
        
        android.util.Log.d("GameView", "🌿 Фон мгновенно изменен на: $backgroundType")
    }
    
    /**
     * Получить текущий тип фона для уровня (для внешнего использования)
     */
    fun getCurrentBackgroundType(): BackgroundType {
        return getBackgroundForLevel(currentLevel)
    }
    
    /**
     * Обновляет настройки фона (вызывается при изменении в настройках)
     */
    fun refreshBackgroundSettings() {
        val prefs = context.getSharedPreferences(SettingsActivity.PREFS_NAME, Context.MODE_PRIVATE)
        val newUseStaticBackgrounds = prefs.getBoolean(SettingsActivity.KEY_BACKGROUND_TYPE, true)
        val newParallaxSpeed = prefs.getInt(SettingsActivity.KEY_PARALLAX_SPEED, 30) / 100f
        
        android.util.Log.d("GameView", "🔄 Обновление настроек фона: static=$newUseStaticBackgrounds, parallax=${newParallaxSpeed}")
        
        // Если тип фона изменился, пересоздаем текущий фон
        if (newUseStaticBackgrounds != useStaticBackgrounds) {
            useStaticBackgrounds = newUseStaticBackgrounds
            initializeBackground() // Пересоздаем фон с новым типом
        }
        
        backgroundScrollSpeed = newParallaxSpeed
        
        // Обновляем локализацию
        localizationManager = LocalizationManager(context)
    }
    
    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        // Останавливаем игровой цикл
        isGameActive = false
        isPaused = false
        // Останавливаем все звуки
        stopAllSounds()
        // Удаляем все pending callbacks
        handler.removeCallbacksAndMessages(null)
    }
    /**
     * Генерирует BIO-стикеры на случайных платформах для уровня с боссом
     */
    private fun generateBioStickersForBossLevel() {
        val bioStickerCount = 12 // Количество BIO-стикеров
        val possiblePositions = mutableListOf<Pair<Int, Int>>()
        // BIO-стикеры не должны появляться в финальной зоне (0..13) и на старте (последняя строка)
        for (row in 14 until rows - 1) {
            for (col in 0 until cols) {
                val cell = board[row][col]
                if (cell.isPlatform && !cell.isFinalPlatform) {
                    possiblePositions.add(row to col)
                }
            }
        }
        possiblePositions.shuffle()
        for (i in 0 until minOf(bioStickerCount, possiblePositions.size)) {
            val (row, col) = possiblePositions[i]
            val stickerX = leftOffset + col * cellSize + cellSize / 2
            val stickerY = row * cellSize + cellSize / 2
            val sticker = Sticker(
                type = Sticker.StickerType.BIO,
                x = stickerX,
                y = stickerY,
                isCollected = false
            )
            board[row][col] = board[row][col].copy(sticker = sticker)
        }
    }
    
    /**
     * Рассчитывает множитель ускорения скролла при приближении к верхней границе экрана
     * @return Множитель скорости (1.0 = нормальная скорость, 2.5 = максимальное ускорение)
     */
    private fun calculateUpperScrollAcceleration(): Float {
        // Рассчитываем расстояние от персонажа до верхней границы экрана
        val distanceToTop = player.y
        
        // Если персонаж далеко от верхней границы - ускорения нет
        if (distanceToTop > upperScrollThreshold + upperScrollDecayDistance) {
            return 1.0f
        }
        
        // Если персонаж очень близко к верхней границе - максимальное ускорение
        if (distanceToTop <= upperScrollThreshold) {
            return upperScrollAcceleration
        }
        
        // Плавное ускорение между порогом и зоной затухания
        val accelerationRange = upperScrollDecayDistance
        val distanceInRange = distanceToTop - upperScrollThreshold
        val accelerationFactor = 1.0f - (distanceInRange / accelerationRange)
        
        // Интерполируем между нормальной скоростью (1.0) и максимальным ускорением
        val multiplier = 1.0f + (upperScrollAcceleration - 1.0f) * accelerationFactor
        
        android.util.Log.d("GameView", "🚀 Ускорение скролла: расстояние до верха=${distanceToTop}px, множитель=${multiplier}x")
        
        return multiplier
    }
    

}