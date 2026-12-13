package com.example.musicplayer

import android.content.Context

// Общий список треков для всех экранов
object Library {

    // Название «посылки» с номером песни, которую экраны отправляют на главный
    const val EXTRA_INDEX = "track_index"

    val tracks = listOf(
        Track(R.string.track_morning, R.string.artist_name, R.raw.morning, R.drawable.cover_morning),
        Track(R.string.track_walk, R.string.artist_name, R.raw.walk, R.drawable.cover_walk),
        Track(R.string.track_stars, R.string.artist_name, R.raw.stars, R.drawable.cover_stars)
    )

    // Ключ трека — имя его файла в res/raw (например "morning")
    fun keyOf(context: Context, track: Track): String =
        context.applicationContext.resources.getResourceEntryName(track.audioRes)
}

// Хранит избранные треки в памяти телефона (SharedPreferences),
// поэтому они остаются после закрытия приложения
class FavoritesStore(context: Context) {

    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences("favorites", Context.MODE_PRIVATE)

    private fun load(): MutableSet<String> =
        (prefs.getStringSet(KEY, emptySet()) ?: emptySet()).toMutableSet()

    fun isFavorite(track: Track): Boolean = Library.keyOf(appContext, track) in load()

    // Добавляет трек в избранное или убирает его. Возвращает true, если трек теперь в избранном
    fun toggle(track: Track): Boolean {
        val set = load()
        val key = Library.keyOf(appContext, track)
        val isNowFavorite = set.add(key)
        if (!isNowFavorite) set.remove(key)
        prefs.edit().putStringSet(KEY, set).apply()
        return isNowFavorite
    }

    private companion object {
        const val KEY = "favorite_tracks"
    }
}
