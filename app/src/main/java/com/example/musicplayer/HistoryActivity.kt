package com.example.musicplayer

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import com.example.musicplayer.databinding.ActivityHistoryBinding
import com.example.musicplayer.databinding.ItemTrackBinding

// Экран «Недавно прослушанное»
class HistoryActivity : AppCompatActivity() {

    private var _binding: ActivityHistoryBinding? = null
    private val binding get() = _binding!!

    private val history by lazy { HistoryStore(this) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        _binding = ActivityHistoryBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.buttonBack.setOnClickListener { finish() }
        binding.buttonClear.setOnClickListener {
            history.clear()
            showHistory()
        }

        showHistory()
    }

    // Рисует список последних песен
    private fun showHistory() {
        binding.listContainer.removeAllViews()
        val indices = history.recentIndices()

        for (index in indices) {
            val track = Library.tracks[index]
            val item = ItemTrackBinding.inflate(layoutInflater, binding.listContainer, false)
            item.textTitle.setText(track.titleRes)
            item.textArtist.setText(track.artistRes)
            item.imageCover.setImageResource(track.coverRes)
            item.imageCover.clipToOutline = true
            item.buttonStar.isVisible = false // в истории звёздочка не нужна

            item.root.setOnClickListener {
                setResult(RESULT_OK, Intent().putExtra(Library.EXTRA_INDEX, index))
                finish()
            }
            binding.listContainer.addView(item.root)
        }

        // Если история пуста, показываем подсказку и прячем кнопку очистки
        binding.textEmpty.isVisible = indices.isEmpty()
        binding.buttonClear.isVisible = indices.isNotEmpty()
    }

    override fun onDestroy() {
        super.onDestroy()
        _binding = null
    }
}
