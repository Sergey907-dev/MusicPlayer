package com.example.musicplayer

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import com.example.musicplayer.databinding.ActivityFavoritesBinding
import com.example.musicplayer.databinding.ItemTrackBinding

// Экран со списком избранных песен
class FavoritesActivity : AppCompatActivity() {

    private var _binding: ActivityFavoritesBinding? = null
    private val binding get() = _binding!!

    private val favorites by lazy { FavoritesStore(this) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        _binding = ActivityFavoritesBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Кнопка «Назад» закрывает экран и возвращает на главный
        binding.buttonBack.setOnClickListener { finish() }

        showFavorites()
    }

    // Заново рисует список избранных песен
    private fun showFavorites() {
        binding.listContainer.removeAllViews()
        var count = 0

        Library.tracks.forEachIndexed { index, track ->
            if (!favorites.isFavorite(track)) return@forEachIndexed
            count++

            val item = ItemTrackBinding.inflate(layoutInflater, binding.listContainer, false)
            item.textTitle.setText(track.titleRes)
            item.textArtist.setText(track.artistRes)
            item.imageCover.setImageResource(track.coverRes)
            item.imageCover.clipToOutline = true

            // Нажатие на песню — вернуться на главный экран и включить её
            item.root.setOnClickListener {
                setResult(RESULT_OK, Intent().putExtra(Library.EXTRA_INDEX, index))
                finish()
            }
            // Нажатие на звёздочку — убрать песню из избранного
            item.buttonStar.setOnClickListener {
                favorites.toggle(track)
                showFavorites()
            }
            binding.listContainer.addView(item.root)
        }

        // Если список пуст, показываем подсказку
        binding.textEmpty.isVisible = count == 0
    }

    override fun onDestroy() {
        super.onDestroy()
        _binding = null
    }
}
