package com.example.musicplayer

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.example.musicplayer.databinding.ActivityAllSongsBinding
import com.example.musicplayer.databinding.ItemTrackBinding

// Экран со списком всех песен
class AllSongsActivity : AppCompatActivity() {

    private var _binding: ActivityAllSongsBinding? = null
    private val binding get() = _binding!!

    private val favorites by lazy { FavoritesStore(this) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        _binding = ActivityAllSongsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.buttonBack.setOnClickListener { finish() }

        Library.tracks.forEachIndexed { index, track ->
            val item = ItemTrackBinding.inflate(layoutInflater, binding.listContainer, false)
            item.textTitle.setText(track.titleRes)
            item.textArtist.setText(track.artistRes)
            item.imageCover.setImageResource(track.coverRes)
            item.imageCover.clipToOutline = true
            updateStar(item, track)

            // Нажатие на песню — вернуться на главный экран и включить её
            item.root.setOnClickListener {
                setResult(RESULT_OK, Intent().putExtra(Library.EXTRA_INDEX, index))
                finish()
            }
            // Нажатие на звёздочку — добавить в избранное или убрать
            item.buttonStar.setOnClickListener {
                favorites.toggle(track)
                updateStar(item, track)
            }
            binding.listContainer.addView(item.root)
        }
    }

    private fun updateStar(item: ItemTrackBinding, track: Track) {
        val isFavorite = favorites.isFavorite(track)
        item.buttonStar.setImageResource(
            if (isFavorite) R.drawable.ic_star_filled else R.drawable.ic_star
        )
        item.buttonStar.contentDescription =
            getString(if (isFavorite) R.string.remove_favorite else R.string.add_favorite)
    }

    override fun onDestroy() {
        super.onDestroy()
        _binding = null
    }
}
