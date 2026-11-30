package com.harian.app.presentation.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.harian.app.core.theme.ThemeMode
import com.harian.app.data.backup.BackupRepository
import com.harian.app.data.prefs.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SettingsUiState(
    val userName: String = "Pengguna",
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val is24Hour: Boolean = true,
    val notificationsEnabled: Boolean = true,
    val snoozeDefault: Int = 5,
    val message: String? = null
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settings: SettingsRepository,
    private val backup: BackupRepository
) : ViewModel() {

    private val _state = MutableStateFlow(SettingsUiState())
    val state: StateFlow<SettingsUiState> = _state

    init {
        combine(
            settings.userName, settings.themeMode, settings.is24Hour,
            settings.notificationsEnabled, settings.snoozeDefault
        ) { name, theme, h24, notif, snooze ->
            SettingsUiState(name, theme, h24, notif, snooze)
        }.onEach { _state.value = it.copy(message = _state.value.message) }.launchIn(viewModelScope)
    }

    fun setTheme(mode: ThemeMode) = viewModelScope.launch { settings.setTheme(mode) }
    fun setUserName(name: String) = viewModelScope.launch { settings.setUserName(name.ifBlank { "Pengguna" }) }
    fun set24Hour(value: Boolean) = viewModelScope.launch { settings.set24Hour(value) }
    fun setNotifications(value: Boolean) = viewModelScope.launch { settings.setNotificationsEnabled(value) }
    fun setSnooze(minutes: Int) = viewModelScope.launch { settings.setSnoozeDefault(minutes.coerceIn(1, 60)) }

    suspend fun buildBackup(): String = backup.export()

    fun restore(raw: String) {
        viewModelScope.launch {
            val result = backup.restore(raw)
            _state.value = _state.value.copy(
                message = if (result.isSuccess) "Data berhasil dipulihkan." else "Restore gagal: ${result.exceptionOrNull()?.message}"
            )
        }
    }

    fun wipe() {
        viewModelScope.launch {
            backup.wipeAll()
            _state.value = _state.value.copy(message = "Semua data lokal telah dihapus.")
        }
    }

    fun clearMessage() {
        _state.value = _state.value.copy(message = null)
    }
}
