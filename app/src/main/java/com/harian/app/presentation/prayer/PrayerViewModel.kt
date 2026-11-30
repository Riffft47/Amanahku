package com.harian.app.presentation.prayer

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.harian.app.data.local.entity.PrayerCacheEntity
import com.harian.app.data.local.entity.PrayerSettingsEntity
import com.harian.app.data.prayer.PrayerApi
import com.harian.app.data.repository.PrayerRepository
import com.harian.app.workers.PrayerWorker
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime
import javax.inject.Inject

data class PrayerUiState(
    val settings: PrayerSettingsEntity = PrayerSettingsEntity(),
    val today: PrayerCacheEntity? = null,
    val history: List<PrayerCacheEntity> = emptyList(),
    val loading: Boolean = false,
    val message: String? = null,
    val now: LocalDateTime = LocalDateTime.now()
)

@HiltViewModel
class PrayerViewModel @Inject constructor(
    private val repo: PrayerRepository,
    @ApplicationContext private val context: Context
) : ViewModel() {

    private val _state = MutableStateFlow(PrayerUiState())
    val state: StateFlow<PrayerUiState> = _state

    init {
        repo.observeSettings().onEach { s ->
            if (s != null) _state.value = _state.value.copy(settings = s)
        }.launchIn(viewModelScope)
        repo.observeCache().onEach { caches ->
            val today = LocalDate.now().toEpochDay()
            _state.value = _state.value.copy(
                today = caches.firstOrNull { it.dateEpochDay == today } ?: caches.firstOrNull(),
                history = caches
            )
        }.launchIn(viewModelScope)
        viewModelScope.launch {
            while (true) {
                kotlinx.coroutines.delay(30_000)
                _state.value = _state.value.copy(now = LocalDateTime.now())
            }
        }
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            _state.value = _state.value.copy(loading = true, message = null)
            val s = repo.getSettings() ?: PrayerSettingsEntity()
            val fetched = PrayerApi.fetch(s.method, s.city, s.country, s.latitude, s.longitude)
            if (fetched != null) {
                repo.saveCache(fetched)
                _state.value = _state.value.copy(loading = false, message = "Jadwal diperbarui.")
            } else {
                _state.value = _state.value.copy(loading = false, message = "Gagal memuat (offline?). Menampilkan cache terakhir.")
            }
            com.harian.app.services.PrayerAlarmScheduler.scheduleFromCache(context)
            PrayerWorker.schedule(context)
        }
    }

    fun updateSettings(settings: PrayerSettingsEntity) {
        viewModelScope.launch {
            repo.saveSettings(settings)
            _state.value = _state.value.copy(message = "Pengaturan sholat disimpan.")
            refresh()
        }
    }

    fun setLocation(lat: Double, lon: Double) {
        viewModelScope.launch {
            val s = repo.getSettings() ?: PrayerSettingsEntity()
            repo.saveSettings(s.copy(latitude = lat, longitude = lon))
            refresh()
        }
    }

    fun clearMessage() {
        _state.value = _state.value.copy(message = null)
    }
}
