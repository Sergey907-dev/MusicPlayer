package com.example.musicplayer

import android.content.Intent
import android.content.res.ColorStateList
import android.media.MediaPlayer
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.PopupMenu
import android.widget.SeekBar
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import com.example.musicplayer.databinding.ActivityMainBinding

class MainActivity : AppCompatActivity() {

    // ViewBinding с backing property
    private var _binding: ActivityMainBinding? = null
    private val binding get() = _binding!!

    // Список треков (общий для всех экранов)
    private val tracks = Library.tracks

    // Избранное, настройки и история, сохранённые в памяти телефона
    private val favorites by lazy { FavoritesStore(this) }
    private val settings by lazy { SettingsStore(this) }
    private val history by lazy { HistoryStore(this) }

    private var player: MediaPlayer? = null
    private var currentIndex = 0
    private var isRepeatOn = false

    // Когда на экране со списком (избранное, все песни, история) выбрали песню, включаем её
    private val trackPickerLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            val index = result.data?.getIntExtra(Library.EXTRA_INDEX, -1) ?: -1
            if (result.resultCode == RESULT_OK && index in tracks.indices) playTrack(index)
        }

    // Раз в полсекунды обновляет полосу прокрутки и время
    private val handler = Handler(Looper.getMainLooper())
    private val progressUpdater = object : Runnable {
        override fun run() {
            updateProgress()
            checkSleepTimer()
            handler.postDelayed(this, 500)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        _binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Обрезаем картинку обложки по скруглённым углам фона
        binding.imageCover.clipToOutline = true

        // Восстанавливаем состояние после поворота экрана
        currentIndex = savedInstanceState?.getInt(KEY_INDEX) ?: 0
        isRepeatOn = savedInstanceState?.getBoolean(KEY_REPEAT) ?: settings.repeatByDefault
        loadTrack(currentIndex)
        player?.seekTo(savedInstanceState?.getInt(KEY_POSITION) ?: 0)
        if (savedInstanceState?.getBoolean(KEY_PLAYING) == true) startPlayer()

        updateRepeatButton()
        updatePlayState()
        updateProgress()
        setupListeners()
        handler.post(progressUpdater)
    }

    override fun onResume() {
        super.onResume()
        // Песню могли убрать из избранного на другом экране
        updateFavoriteButton()
    }

    private fun setupListeners() {
        binding.buttonPlay.setOnClickListener { togglePlay() }
        binding.buttonNext.setOnClickListener { changeTrack(1) }
        binding.buttonPrevious.setOnClickListener { changeTrack(-1) }

        binding.buttonRepeat.setOnClickListener {
            isRepeatOn = !isRepeatOn
            player?.isLooping = isRepeatOn
            updateRepeatButton()
        }

        // Звёздочка: добавить текущую песню в избранное или убрать
        binding.buttonStar.setOnClickListener {
            favorites.toggle(tracks[currentIndex])
            updateFavoriteButton()
        }

        // Открыть экран со списком избранных песен
        binding.buttonFavorites.setOnClickListener {
            trackPickerLauncher.launch(Intent(this, FavoritesActivity::class.java))
        }

        // Меню с остальными экранами
        binding.buttonMenu.setOnClickListener { showMenu() }

        // Переход на экран автора с помощью явного Intent
        binding.buttonAbout.setOnClickListener {
            startActivity(Intent(this, AboutActivity::class.java))
        }

        // Перемотка пальцем по полосе
        binding.seekBar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                if (fromUser) {
                    player?.seekTo(progress)
                    binding.textCurrentTime.text = formatTime(progress)
                }
            }

            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })
    }

    // Загружает трек по номеру в списке
    private fun loadTrack(index: Int) {
        player?.release()
        val track = tracks[index]
        player = MediaPlayer.create(this, track.audioRes).apply {
            isLooping = isRepeatOn
            // Когда трек закончился: включаем следующий или останавливаемся (зависит от настроек)
            setOnCompletionListener {
                if (settings.autoplayNext) {
                    changeTrack(1, autoPlay = true)
                } else {
                    player?.seekTo(0)
                    updatePlayState()
                    updateProgress()
                }
            }
        }

        binding.textTitle.setText(track.titleRes)
        binding.textArtist.setText(track.artistRes)
        binding.imageCover.setImageResource(track.coverRes)
        binding.seekBar.max = player?.duration ?: 0
        binding.textTotalTime.text = formatTime(player?.duration ?: 0)
        updateFavoriteButton()
    }

    // Запускает воспроизведение и записывает песню в историю прослушивания
    private fun startPlayer() {
        player?.start()
        history.add(tracks[currentIndex])
    }

    // Включает песню, выбранную на одном из экранов со списком
    private fun playTrack(index: Int) {
        currentIndex = index
        loadTrack(currentIndex)
        startPlayer()
        updatePlayState()
        updateProgress()
    }

    private fun togglePlay() {
        val current = player ?: return
        if (current.isPlaying) current.pause() else startPlayer()
        updatePlayState()
    }

    // step = 1 — следующий трек, step = -1 — предыдущий
    private fun changeTrack(step: Int, autoPlay: Boolean = player?.isPlaying == true) {
        currentIndex = (currentIndex + step + tracks.size) % tracks.size
        loadTrack(currentIndex)
        if (autoPlay) startPlayer()
        updatePlayState()
        updateProgress()
    }

    // Меняет иконку, фон кнопки и видимость надписи в зависимости от того, играет ли музыка
    private fun updatePlayState() {
        val isPlaying = player?.isPlaying == true

        binding.buttonPlay.setImageResource(if (isPlaying) R.drawable.ic_pause else R.drawable.ic_play)
        binding.buttonPlay.setBackgroundResource(
            if (isPlaying) R.drawable.bg_button_play_active else R.drawable.bg_button_play
        )
        binding.buttonPlay.contentDescription =
            getString(if (isPlaying) R.string.pause else R.string.play)
        binding.textStatus.isVisible = isPlaying
    }

    // Таймер сна: когда время вышло, останавливаем музыку
    private fun checkSleepTimer() {
        val endTime = settings.sleepEndTime
        if (endTime == 0L || System.currentTimeMillis() < endTime) return

        settings.stopSleepTimer()
        if (player?.isPlaying == true) {
            player?.pause()
            updatePlayState()
            Toast.makeText(this, R.string.sleep_fired, Toast.LENGTH_LONG).show()
        }
    }

    // Выпадающее меню: все песни, история, настройки
    private fun showMenu() {
        val popup = PopupMenu(this, binding.buttonMenu)
        popup.menuInflater.inflate(R.menu.main_menu, popup.menu)
        popup.setOnMenuItemClickListener { item ->
            when (item.itemId) {
                R.id.menu_all_songs ->
                    trackPickerLauncher.launch(Intent(this, AllSongsActivity::class.java))
                R.id.menu_history ->
                    trackPickerLauncher.launch(Intent(this, HistoryActivity::class.java))
                R.id.menu_settings ->
                    startActivity(Intent(this, SettingsActivity::class.java))
            }
            true
        }
        popup.show()
    }

    // Закрашенная звёздочка — песня в избранном
    private fun updateFavoriteButton() {
        val isFavorite = favorites.isFavorite(tracks[currentIndex])
        binding.buttonStar.setImageResource(
            if (isFavorite) R.drawable.ic_star_filled else R.drawable.ic_star
        )
        binding.buttonStar.contentDescription =
            getString(if (isFavorite) R.string.remove_favorite else R.string.add_favorite)
    }

    // Иконка повтора становится оранжевой, когда повтор включён
    private fun updateRepeatButton() {
        val color = if (isRepeatOn) R.color.accent else R.color.text_secondary
        binding.buttonRepeat.imageTintList =
            ColorStateList.valueOf(ContextCompat.getColor(this, color))
        binding.buttonRepeat.contentDescription =
            getString(if (isRepeatOn) R.string.repeat_on else R.string.repeat_off)
    }

    private fun updateProgress() {
        val position = player?.currentPosition ?: 0
        binding.seekBar.progress = position
        binding.textCurrentTime.text = formatTime(position)
    }

    // Переводит миллисекунды в вид 0:25
    private fun formatTime(millis: Int): String {
        val seconds = millis / 1000
        return getString(R.string.time_format, seconds / 60, seconds % 60)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt(KEY_INDEX, currentIndex)
        outState.putBoolean(KEY_REPEAT, isRepeatOn)
        outState.putInt(KEY_POSITION, player?.currentPosition ?: 0)
        outState.putBoolean(KEY_PLAYING, player?.isPlaying == true)
    }

    override fun onDestroy() {
        super.onDestroy()
        handler.removeCallbacks(progressUpdater)
        player?.release()
        player = null
        _binding = null
    }

    private companion object {
        const val KEY_INDEX = "index"
        const val KEY_REPEAT = "repeat"
        const val KEY_POSITION = "position"
        const val KEY_PLAYING = "playing"
    }
}
