package com.example.musicplayer

import android.content.Context

// Настройки приложения. Хранятся в памяти телефона и не пропадают после закрытия
class SettingsStore(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences("settings", Context.MODE_PRIVATE)

    // Переходить ли к следующей песне, когда текущая закончилась
    var autoplayNext: Boolean
        get() = prefs.getBoolean(KEY_AUTOPLAY, true)
        set(value) = prefs.edit().putBoolean(KEY_AUTOPLAY, value).apply()

    // Включать ли повтор песни при запуске приложения
    var repeatByDefault: Boolean
        get() = prefs.getBoolean(KEY_REPEAT, false)
        set(value) = prefs.edit().putBoolean(KEY_REPEAT, value).apply()

    // Выбранное время таймера сна в минутах (0 — таймер выключен)
    val sleepMinutes: Int
        get() = prefs.getInt(KEY_SLEEP_MINUTES, 0)

    // Момент, когда нужно остановить музыку (в миллисекундах), 0 — таймер не запущен
    val sleepEndTime: Long
        get() = prefs.getLong(KEY_SLEEP_END, 0L)

    fun startSleepTimer(minutes: Int) {
        if (minutes <= 0) {
            stopSleepTimer()
            return
        }
        prefs.edit()
            .putInt(KEY_SLEEP_MINUTES, minutes)
            .putLong(KEY_SLEEP_END, System.currentTimeMillis() + minutes * 60_000L)
            .apply()
    }

    fun stopSleepTimer() {
        prefs.edit().putInt(KEY_SLEEP_MINUTES, 0).putLong(KEY_SLEEP_END, 0L).apply()
    }

    // Сколько миллисекунд осталось до остановки музыки
    fun remainingMillis(): Long = (sleepEndTime - System.currentTimeMillis()).coerceAtLeast(0L)

    private companion object {
        const val KEY_AUTOPLAY = "autoplay_next"
        const val KEY_REPEAT = "repeat_by_default"
        const val KEY_SLEEP_MINUTES = "sleep_minutes"
        const val KEY_SLEEP_END = "sleep_end_time"
    }
}

// История прослушивания: последние песни, которые включали (новые сверху)
class HistoryStore(context: Context) {

    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences("history", Context.MODE_PRIVATE)

    // Ключи песен через запятую, самая свежая первая
    private fun load(): MutableList<String> =
        (prefs.getString(KEY, "") ?: "").split(",").filter { it.isNotEmpty() }.toMutableList()

    private fun save(list: List<String>) {
        prefs.edit().putString(KEY, list.joinToString(",")).apply()
    }

    // Запоминает, что песню включили: она встаёт на первое место
    fun add(track: Track) {
        val key = Library.keyOf(appContext, track)
        val list = load()
        list.remove(key)
        list.add(0, key)
        while (list.size > MAX_SIZE) list.removeAt(list.lastIndex)
        save(list)
    }

    // Номера песен в общем списке, от самой свежей к самой старой
    fun recentIndices(): List<Int> = load().mapNotNull { key ->
        Library.tracks.indexOfFirst { Library.keyOf(appContext, it) == key }.takeIf { it >= 0 }
    }

    fun clear() = save(emptyList())

    private companion object {
        const val KEY = "recent_tracks"
        const val MAX_SIZE = 10
    }
}
