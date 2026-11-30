package com.harian.app.presentation.alarm

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.harian.app.data.local.entity.AlarmEntity
import com.harian.app.data.prefs.SettingsRepository
import com.harian.app.data.repository.AlarmRepository
import com.harian.app.services.AlarmScheduler
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import javax.inject.Inject

data class AlarmUiState(
    val alarms: List<AlarmEntity> = emptyList(),
    val message: String? = null,
    val defaultSnooze: Int = 5
)

@HiltViewModel
class AlarmViewModel @Inject constructor(
    private val repo: AlarmRepository,
    private val settings: SettingsRepository,
    @ApplicationContext private val context: Context
) : ViewModel() {

    private val _state = MutableStateFlow(AlarmUiState())
    val state: StateFlow<AlarmUiState> = _state

    init {
        repo.observeAll().onEach { alarms ->
            _state.value = _state.value.copy(alarms = alarms)
        }.launchIn(viewModelScope)
        viewModelScope.launch {
            _state.value = _state.value.copy(defaultSnooze = settings.snoozeDefault.first())
        }
    }

    fun save(
        id: Long?,
        hour: Int,
        minute: Int,
        label: String,
        repeatDays: List<Int>,
        ringtoneUri: String?,
        snoozeMinutes: Int
    ) {
        viewModelScope.launch {
            if (hour !in 0..23 || minute !in 0..59) {
                _state.value = _state.value.copy(message = "Jam atau menit tidak valid.")
                return@launch
            }
            val entity = AlarmEntity(
                id = id ?: 0,
                hour = hour,
                minute = minute,
                label = label.trim(),
                enabled = true,
                repeatDays = repeatDays.sorted(),
                ringtoneUri = ringtoneUri,
                snoozeMinutes = snoozeMinutes.coerceIn(1, 60)
            )
            if (id == null) repo.insert(entity) else repo.update(entity)
            val saved = if (id == null) {
                // Ambil alarm terakhir yang cocok untuk penjadwalan.
                repo.observeAll().first().firstOrNull { it.hour == hour && it.minute == minute }
            } else {
                repo.getById(id)
            }
            if (saved != null) AlarmScheduler.schedule(context, saved)
            _state.value = _state.value.copy(message = "Alarm disimpan.")
        }
    }

    fun setEnabled(alarm: AlarmEntity, enabled: Boolean) {
        viewModelScope.launch {
            repo.update(alarm.copy(enabled = enabled))
            if (enabled) AlarmScheduler.schedule(context, alarm.copy(enabled = true))
            else AlarmScheduler.cancel(context, alarm.id)
        }
    }

    fun delete(alarm: AlarmEntity) {
        viewModelScope.launch {
            repo.delete(alarm.id)
            AlarmScheduler.cancel(context, alarm.id)
            _state.value = _state.value.copy(message = "Alarm dihapus.")
        }
    }

    fun clearMessage() {
        _state.value = _state.value.copy(message = null)
    }
}
