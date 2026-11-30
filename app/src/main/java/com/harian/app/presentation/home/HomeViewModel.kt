package com.harian.app.presentation.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.harian.app.core.util.Formatters
import com.harian.app.data.local.entity.ActivityEntity
import com.harian.app.data.local.entity.PrayerCacheEntity
import com.harian.app.data.local.entity.SavingGoalEntity
import com.harian.app.data.local.entity.TransactionEntity
import com.harian.app.data.local.entity.TransactionType
import com.harian.app.data.prayer.PrayerApi
import com.harian.app.data.prefs.SettingsRepository
import com.harian.app.data.repository.ActivityRepository
import com.harian.app.data.repository.FinanceRepository
import com.harian.app.data.repository.PrayerRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime
import javax.inject.Inject

data class HomeUiState(
    val userName: String = "Pengguna",
    val is24Hour: Boolean = true,
    val now: LocalDateTime = LocalDateTime.now(),
    val nextActivity: ActivityEntity? = null,
    val todayActivities: List<ActivityEntity> = emptyList(),
    val prayerCache: PrayerCacheEntity? = null,
    val prayerLocation: String = "",
    val totalBalance: Long = 0,
    val incomeThisMonth: Long = 0,
    val expenseThisMonth: Long = 0,
    val last7Days: List<Pair<Long, Long>> = emptyList(),
    val topGoal: SavingGoalEntity? = null
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val settings: SettingsRepository,
    private val activityRepo: ActivityRepository,
    private val financeRepo: FinanceRepository,
    private val prayerRepo: PrayerRepository
) : ViewModel() {

    private val _state = MutableStateFlow(HomeUiState())
    val state: StateFlow<HomeUiState> = _state

    init {
        viewModelScope.launch {
            val name = settings.userName.first()
            val h24 = settings.is24Hour.first()
            _state.value = _state.value.copy(userName = name, is24Hour = h24)
        }
        settings.userName.onEach { _state.value = _state.value.copy(userName = it) }.launchIn(viewModelScope)
        settings.is24Hour.onEach { _state.value = _state.value.copy(is24Hour = it) }.launchIn(viewModelScope)

        activityRepo.observeUpcoming(LocalDate.now().toEpochDay())
            .onEach { list ->
                val today = LocalDate.now().toEpochDay()
                val todayList = list.filter { it.dateEpochDay == today }
                val next = list.firstOrNull { !it.done }
                _state.value = _state.value.copy(nextActivity = next, todayActivities = todayList)
            }.launchIn(viewModelScope)

        financeRepo.observeTransactions().onEach { txs ->
            _state.value = _state.value.copy(
                totalBalance = computeBalance(txs),
                incomeThisMonth = sumMonth(txs, TransactionType.PEMASUKAN),
                expenseThisMonth = sumMonth(txs, TransactionType.PENGELUARAN),
                last7Days = last7Days(txs)
            )
        }.launchIn(viewModelScope)

        financeRepo.observeGoals().onEach { goals ->
            _state.value = _state.value.copy(topGoal = goals.firstOrNull())
        }.launchIn(viewModelScope)

        prayerRepo.observeSettings().onEach { s ->
            if (s != null) {
                _state.value = _state.value.copy(
                    prayerLocation = if (s.latitude != null) "Lokasi GPS" else "${s.city}, ${s.country}"
                )
            }
        }.launchIn(viewModelScope)

        prayerRepo.observeCache().onEach { caches ->
            val today = LocalDate.now().toEpochDay()
            _state.value = _state.value.copy(prayerCache = caches.firstOrNull { it.dateEpochDay == today } ?: caches.firstOrNull())
        }.launchIn(viewModelScope)

        // Jam & countdown diperbarui tiap 30 detik.
        viewModelScope.launch {
            while (true) {
                kotlinx.coroutines.delay(30_000)
                _state.value = _state.value.copy(now = LocalDateTime.now())
            }
        }
    }

    private fun computeBalance(txs: List<TransactionEntity>): Long =
        txs.fold(0L) { acc, tx -> if (tx.type == TransactionType.PEMASUKAN) acc + tx.amount else acc - tx.amount }

    private fun sumMonth(txs: List<TransactionEntity>, type: TransactionType): Long {
        val now = LocalDate.now()
        return txs.filter { it.type == type && LocalDate.ofEpochDay(it.dateEpochDay).let { d -> d.year == now.year && d.month == now.month } }
            .sumOf { it.amount }
    }

    private fun last7Days(txs: List<TransactionEntity>): List<Pair<Long, Long>> {
        val today = LocalDate.now()
        return (6 downTo 0).map { offset ->
            val day = today.minusDays(offset.toLong()).toEpochDay()
            val income = txs.filter { it.dateEpochDay == day && it.type == TransactionType.PEMASUKAN }.sumOf { it.amount }
            val expense = txs.filter { it.dateEpochDay == day && it.type == TransactionType.PENGELUARAN }.sumOf { it.amount }
            income to expense
        }
    }

    fun nextPrayer(): Triple<String, String, Long>? {
        val cache = _state.value.prayerCache ?: return null
        return PrayerApi.nextPrayer(cache, LocalDateTime.now())
    }
}
