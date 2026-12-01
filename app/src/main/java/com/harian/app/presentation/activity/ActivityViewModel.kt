package com.harian.app.presentation.activity

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.harian.app.data.local.entity.ActivityCategory
import com.harian.app.data.local.entity.ActivityEntity
import com.harian.app.data.local.entity.ActivityPriority
import com.harian.app.data.local.entity.RepeatType
import com.harian.app.data.repository.ActivityRepository
import com.harian.app.services.ActivityScheduler
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

data class ActivityUiState(
    val selectedDay: Long = LocalDate.now().toEpochDay(),
    val all: List<ActivityEntity> = emptyList(),
    val dayList: List<ActivityEntity> = emptyList(),
    val categoryFilter: ActivityCategory? = null,
    val statusFilter: String = "SEMUA", // SEMUA, AKTIF, SELESAI
    val message: String? = null
)

@HiltViewModel
class ActivityViewModel @Inject constructor(
    private val repo: ActivityRepository,
    @ApplicationContext private val context: Context
) : ViewModel() {

    private val _state = MutableStateFlow(ActivityUiState())
    val state: StateFlow<ActivityUiState> = _state

    init {
        repo.observeAll().onEach { all ->
            _state.value = _state.value.copy(all = all)
            refreshDay()
        }.launchIn(viewModelScope)
    }

    private fun refreshDay() {
        val s = _state.value
        var list = s.all.filter { it.dateEpochDay == s.selectedDay }
        if (s.categoryFilter != null) list = list.filter { it.category == s.categoryFilter }
        list = when (s.statusFilter) {
            "AKTIF" -> list.filter { !it.done }
            "SELESAI" -> list.filter { it.done }
            else -> list
        }
        _state.value = s.copy(dayList = list.sortedBy { it.startMinute })
    }

    fun selectDay(day: Long) {
        _state.value = _state.value.copy(selectedDay = day)
        refreshDay()
    }

    fun setCategoryFilter(category: ActivityCategory?) {
        _state.value = _state.value.copy(categoryFilter = category)
        refreshDay()
    }

    fun setStatusFilter(status: String) {
        _state.value = _state.value.copy(statusFilter = status)
        refreshDay()
    }

    fun save(
        id: Long?,
        title: String,
        description: String,
        dateEpochDay: Long,
        startMinute: Int,
        endMinute: Int,
        category: ActivityCategory,
        priority: ActivityPriority,
        reminderMinutesBefore: Int,
        repeatType: RepeatType
    ) {
        viewModelScope.launch {
            if (title.isBlank()) {
                _state.value = _state.value.copy(message = "Judul tidak boleh kosong.")
                return@launch
            }
            if (endMinute <= startMinute) {
                _state.value = _state.value.copy(message = "Jam selesai harus setelah jam mulai.")
                return@launch
            }
            val entity = ActivityEntity(
                id = id ?: 0,
                title = title.trim(),
                description = description.trim(),
                dateEpochDay = dateEpochDay,
                startMinute = startMinute,
                endMinute = endMinute,
                category = category,
                priority = priority,
                done = if (id != null) repo.getById(id)?.done ?: false else false,
                reminderMinutesBefore = reminderMinutesBefore,
                repeatType = repeatType
            )
            val savedId = if (id == null) repo.insert(entity) else {
                repo.update(entity)
                id
            }
            if (reminderMinutesBefore >= 0) {
                val trigger = ActivityScheduler.triggerFor(dateEpochDay, startMinute, reminderMinutesBefore)
                if (trigger > System.currentTimeMillis()) {
                    ActivityScheduler.schedule(context, savedId, trigger)
                }
            } else {
                ActivityScheduler.cancel(context, savedId)
            }
            ActivityScheduler.ensureRepeating(context)
            _state.value = _state.value.copy(message = "Kegiatan disimpan.")
        }
    }

    fun toggleDone(id: Long) {
        viewModelScope.launch {
            val item = repo.getById(id) ?: return@launch
            val updated = item.copy(done = !item.done)
            repo.update(updated)
            if (updated.done) {
                ActivityScheduler.cancel(context, id)
            } else if (updated.reminderMinutesBefore >= 0) {
                val trigger = ActivityScheduler.triggerFor(
                    updated.dateEpochDay, updated.startMinute, updated.reminderMinutesBefore
                )
                if (trigger > System.currentTimeMillis()) ActivityScheduler.schedule(context, id, trigger)
            }
        }
    }

    fun delete(id: Long) {
        viewModelScope.launch {
            repo.delete(id)
            ActivityScheduler.cancel(context, id)
            _state.value = _state.value.copy(message = "Kegiatan dihapus.")
        }
    }

    fun clearMessage() {
        _state.value = _state.value.copy(message = null)
    }
}
