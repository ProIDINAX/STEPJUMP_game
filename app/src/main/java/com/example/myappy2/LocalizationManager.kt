package com.example.myappy2

import android.content.Context
import android.content.SharedPreferences
import android.content.res.Configuration
import android.graphics.Typeface
import androidx.core.content.res.ResourcesCompat
import java.util.Locale

class LocalizationManager(private val context: Context) {
    
    companion object {
        const val PREFS_NAME = "GameSettings"
        const val KEY_LANGUAGE = "game_language"
        const val LANG_RUSSIAN = "ru"
        const val LANG_ENGLISH = "en"
    }
    
    private val prefs: SharedPreferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    
    // Получить текущий язык
    fun getCurrentLanguage(): String {
        return prefs.getString(KEY_LANGUAGE, LANG_RUSSIAN) ?: LANG_RUSSIAN
    }
    
    // Установить язык
    fun setLanguage(language: String) {
        prefs.edit().putString(KEY_LANGUAGE, language).apply()
        updateAppLocale(language)
    }
    
    // Обновить локаль приложения для системных строк (кнопки меню и т.д.)
    private fun updateAppLocale(language: String) {
        val locale = when (language) {
            LANG_ENGLISH -> Locale.ENGLISH
            LANG_RUSSIAN -> Locale("ru")
            else -> Locale("ru")
        }
        
        val config = Configuration(context.resources.configuration)
        config.setLocale(locale)
        context.resources.updateConfiguration(config, context.resources.displayMetrics)
    }
    
    // Применить текущую локаль (вызывается при запуске)
    fun applyCurrentLocale() {
        updateAppLocale(getCurrentLanguage())
    }
    
    // Проверка на русский язык
    fun isRussian(): Boolean = getCurrentLanguage() == LANG_RUSSIAN
    
    // Получить правильный шрифт в зависимости от языка
    fun getTypeface(): Typeface? {
        return if (isRussian()) {
            try {
                ResourcesCompat.getFont(context, R.font.myfont)
            } catch (e: Exception) {
                null
            }
        } else {
            try {
                ResourcesCompat.getFont(context, R.font.myfont_en)
            } catch (e: Exception) {
                null
            }
        }
    }
    
    // Получить правильный размер шрифта в зависимости от языка
    fun getTextSize(baseSize: Float): Float {
        return if (isRussian()) {
            baseSize * 0.85f // Уменьшаем русский шрифт на 15%
        } else {
            baseSize // Английский шрифт оставляем как есть
        }
    }
    
    // Словарь переводов для игровых элементов
    private val translations = mapOf(
        // Кнопки главного меню
        "start_game" to mapOf(LANG_RUSSIAN to "НАЧАТЬ ИГРУ", LANG_ENGLISH to "START GAME"),
        "records" to mapOf(LANG_RUSSIAN to "РЕКОРДЫ", LANG_ENGLISH to "RECORDS"),
        "settings" to mapOf(LANG_RUSSIAN to "НАСТРОЙКИ", LANG_ENGLISH to "SETTINGS"),
        "how_to_play" to mapOf(LANG_RUSSIAN to "КАК ИГРАТЬ", LANG_ENGLISH to "HOW TO PLAY"),
        "exit" to mapOf(LANG_RUSSIAN to "ВЫХОД", LANG_ENGLISH to "EXIT"),
        
        // Строка состояния игры
        "stage" to mapOf(LANG_RUSSIAN to "ЭТАП", LANG_ENGLISH to "STAGE"),
        "boss" to mapOf(LANG_RUSSIAN to "БОСС", LANG_ENGLISH to "BOSS"),
        "victory" to mapOf(LANG_RUSSIAN to "ПОБЕДА!", LANG_ENGLISH to "VICTORY!"),
        "life" to mapOf(LANG_RUSSIAN to "ЖИЗНИ", LANG_ENGLISH to "LIFE"),
        "score" to mapOf(LANG_RUSSIAN to "СЧЕТ", LANG_ENGLISH to "SCORE"),
        
        // Игровые сообщения
        "pause" to mapOf(LANG_RUSSIAN to "ПАУЗА", LANG_ENGLISH to "PAUSE"),
        "tap_to_continue" to mapOf(LANG_RUSSIAN to "Тап по экрану - продолжить", LANG_ENGLISH to "Tap screen to continue"),
        "back_to_exit" to mapOf(LANG_RUSSIAN to "'Назад' еще раз - выход в меню", LANG_ENGLISH to "Back again to exit to menu"),
        "game_over" to mapOf(LANG_RUSSIAN to "ИГРА ОКОНЧЕНА", LANG_ENGLISH to "GAME OVER"),
        "score_label" to mapOf(LANG_RUSSIAN to "Счет:", LANG_ENGLISH to "Score:"),
        "level" to mapOf(LANG_RUSSIAN to "Уровень", LANG_ENGLISH to "Level"),
        "good_luck" to mapOf(LANG_RUSSIAN to "Удачи!", LANG_ENGLISH to "GooD LUCK!"),
        "super_jump" to mapOf(LANG_RUSSIAN to "У ВАС СУПЕР-ПРЫЖОК!", LANG_ENGLISH to "YOU HAVE SUPER-JUMP!"),
        "stage_end" to mapOf(LANG_RUSSIAN to "ЭТАП", LANG_ENGLISH to "STAGE"),
        "end" to mapOf(LANG_RUSSIAN to "КОНЕЦ", LANG_ENGLISH to "END"),
        
        // Toast сообщения
        "records_unavailable" to mapOf(LANG_RUSSIAN to "Рекорды пока недоступны", LANG_ENGLISH to "Records not available yet"),
        "game_ended" to mapOf(LANG_RUSSIAN to "Игра окончена. Счет:", LANG_ENGLISH to "Game Over. Score:")
    )
    
    // Получить перевод по ключу
    fun getString(key: String): String {
        val currentLang = getCurrentLanguage()
        // Сначала ищем во внутреннем словаре
        translations[key]?.get(currentLang)?.let { return it }
        // Если не нашли — ищем в ресурсах Android
        val resId = context.resources.getIdentifier(key, "string", context.packageName)
        return if (resId != 0) context.getString(resId) else key
    }
    
    // Получить перевод с параметрами (например, "Уровень 1")
    fun getString(key: String, vararg args: Any): String {
        val currentLang = getCurrentLanguage()
        // Сначала ищем во внутреннем словаре
        val template = translations[key]?.get(currentLang)
            ?: run {
                val resId = context.resources.getIdentifier(key, "string", context.packageName)
                if (resId != 0) context.getString(resId) else key
            }
        return if (args.isNotEmpty()) String.format(template, *args) else template
    }
} 