package com.example.musicplayer

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.example.musicplayer.databinding.ActivitySettingsBinding

// Экран настроек
class SettingsActivity : AppCompatActivity() {

    private var _binding: ActivitySettingsBinding? = null
    private val binding get() = _binding!!

    private val settings by lazy { SettingsStore(this) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        _binding = ActivitySettingsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.buttonBack.setOnClickListener { finish() }

        // Если время таймера уже прошло, сбрасываем его
        if (settings.sleepEndTime != 0L && settings.remainingMillis() == 0L) {
            settings.stopSleepTimer()
        }

        // Переключатели: показываем сохранённое значение и запоминаем новое
        binding.switchAutoplay.isChecked = settings.autoplayNext
        binding.switchAutoplay.setOnCheckedChangeListener { _, isChecked ->
            settings.autoplayNext = isChecked
        }

        binding.switchRepeat.isChecked = settings.repeatByDefault
        binding.switchRepeat.setOnCheckedChangeListener { _, isChecked ->
            settings.repeatByDefault = isChecked
        }

        // Таймер сна: выбор времени запускает отсчёт
        binding.radioGroupTimer.check(idForMinutes(settings.sleepMinutes))
        binding.radioGroupTimer.setOnCheckedChangeListener { _, checkedId ->
            settings.startSleepTimer(minutesForId(checkedId))
            updateTimerStatus()
        }
        updateTimerStatus()
    }

    private fun minutesForId(id: Int): Int = when (id) {
        R.id.radio5 -> 5
        R.id.radio15 -> 15
        R.id.radio30 -> 30
        R.id.radio60 -> 60
        else -> 0
    }

    private fun idForMinutes(minutes: Int): Int = when (minutes) {
        5 -> R.id.radio5
        15 -> R.id.radio15
        30 -> R.id.radio30
        60 -> R.id.radio60
        else -> R.id.radioOff
    }

    // Показывает, через сколько минут музыка остановится
    private fun updateTimerStatus() {
        val remaining = settings.remainingMillis()
        binding.textSleepStatus.text = if (remaining > 0) {
            getString(R.string.sleep_status_on, ((remaining + 59_999) / 60_000).toInt())
        } else {
            getString(R.string.sleep_status_off)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        _binding = null
    }
}
