package com.example.musicplayer

// Один трек: название, исполнитель и сам звуковой файл из папки res/raw
data class Track(
    val titleRes: Int,
    val artistRes: Int,
    val audioRes: Int,
    val coverRes: Int
)
