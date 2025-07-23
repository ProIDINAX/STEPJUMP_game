package com.example.myappy2

import android.content.Context
import android.graphics.Canvas

/**
 * Базовый абстрактный класс для всех игровых систем
 * Обеспечивает единообразный интерфейс для инициализации, обновления и отрисовки
 */
abstract class SystemManager(protected val context: Context) {
    
    /**
     * Флаг активности системы
     */
    protected var isActive: Boolean = false
    
    /**
     * Флаг инициализации системы
     */
    protected var isInitialized: Boolean = false
    
    /**
     * Инициализация системы
     * Вызывается один раз при создании
     */
    open fun initialize() {
        isInitialized = true
        android.util.Log.d("SystemManager", "${this::class.simpleName} инициализирован")
    }
    
    /**
     * Активация системы
     */
    open fun activate() {
        if (!isInitialized) {
            initialize()
        }
        isActive = true
        android.util.Log.d("SystemManager", "${this::class.simpleName} активирован")
    }
    
    /**
     * Деактивация системы
     */
    open fun deactivate() {
        isActive = false
        android.util.Log.d("SystemManager", "${this::class.simpleName} деактивирован")
    }
    
    /**
     * Обновление логики системы
     * Вызывается каждый кадр
     * @param deltaTime время с предыдущего кадра в миллисекундах
     */
    open fun update(deltaTime: Long) {
        // Базовая реализация - пустая
    }
    
    /**
     * Отрисовка системы
     * Вызывается каждый кадр
     * @param canvas канвас для рисования
     * @param gameView ссылка на GameView для доступа к игровым данным
     */
    open fun render(canvas: Canvas, gameView: GameView) {
        // Базовая реализация - пустая
    }
    
    /**
     * Пауза системы
     */
    open fun pause() {
        android.util.Log.d("SystemManager", "${this::class.simpleName} поставлен на паузу")
    }
    
    /**
     * Возобновление работы системы
     */
    open fun resume() {
        android.util.Log.d("SystemManager", "${this::class.simpleName} возобновлен")
    }
    
    /**
     * Освобождение ресурсов системы
     */
    open fun dispose() {
        isActive = false
        isInitialized = false
        android.util.Log.d("SystemManager", "${this::class.simpleName} освобожден")
    }
    
    /**
     * Проверка активности системы
     */
    fun isSystemActive(): Boolean = isActive && isInitialized
    
    /**
     * Проверка инициализации системы
     */
    fun isSystemInitialized(): Boolean = isInitialized
} 