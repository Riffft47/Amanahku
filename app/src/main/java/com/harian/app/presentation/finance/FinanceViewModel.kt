package com.harian.app.presentation.finance

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.harian.app.data.local.entity.SavingEntryEntity
import com.harian.app.data.local.entity.SavingGoalEntity
import com.harian.app.data.local.entity.TransactionEntity
import com.harian.app.data.local.entity.TransactionType
import com.harian.app.data.repository.FinanceRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

data class FinanceUiState(
    val transactions: List<TransactionEntity> = emptyList(),
    val filtered: List<TransactionEntity> = emptyList(),
    val goals: List<SavingGoalEntity> = emptyList(),
    val entries: List<SavingEntryEntity> = emptyList(),
    val balance: Long = 0,
    val income: Long = 0,
    val expense: Long = 0,
    val query: String = "",
    val typeFilter: TransactionType? = null,
    val categoryFilter: String? = null,
    val rangeFilter: RangeFilter = RangeFilter.SEMUA,
    val message: String? = null
)

enum class RangeFilter(val label: String) {
    SEMUA("Semua"),
    BULAN_INI("Bulan ini"),
    TIGA_BULAN("3 bulan"),
    TAHUN_INI("Tahun ini")
}

val EXPENSE_CATEGORIES = listOf("Makanan", "Transportasi", "Belanja", "Pendidikan", "Hiburan", "Tagihan", "Lainnya")
val INCOME_CATEGORIES = listOf("Gaji", "Bonus", "Lainnya")

@HiltViewModel
class FinanceViewModel @Inject constructor(
    private val repo: FinanceRepository
) : ViewModel() {

    private val _state = MutableStateFlow(FinanceUiState())
    val state: StateFlow<FinanceUiState> = _state

    init {
        combine(repo.observeTransactions(), repo.observeGoals()) { txs, goals ->
            txs to goals
        }.onEach { (txs, goals) ->
            _state.value = _state.value.copy(
                transactions = txs,
                goals = goals,
                balance = computeBalance(txs),
                income = sum(txs, TransactionType.PEMASUKAN),
                expense = sum(txs, TransactionType.PENGELUARAN)
            )
            applyFilter()
        }.launchIn(viewModelScope)

        viewModelScope.launch {
            _state.value = _state.value.copy(entries = repo.entriesOnce())
        }
    }

    private fun computeBalance(txs: List<TransactionEntity>): Long =
        txs.fold(0L) { acc, tx -> if (tx.type == TransactionType.PEMASUKAN) acc + tx.amount else acc - tx.amount }

    private fun sum(txs: List<TransactionEntity>, type: TransactionType): Long {
        val now = LocalDate.now()
        return txs.filter {
            it.type == type && LocalDate.ofEpochDay(it.dateEpochDay).let { d -> d.year == now.year && d.month == now.month }
        }.sumOf { it.amount }
    }

    private fun applyFilter() {
        val s = _state.value
        var list = s.transactions
        if (s.typeFilter != null) list = list.filter { it.type == s.typeFilter }
        if (s.categoryFilter != null) list = list.filter { it.category == s.categoryFilter }
        if (s.query.isNotBlank()) {
            val q = s.query.lowercase()
            list = list.filter { it.description.lowercase().contains(q) || it.category.lowercase().contains(q) }
        }
        val today = LocalDate.now()
        list = when (s.rangeFilter) {
            RangeFilter.SEMUA -> list
            RangeFilter.BULAN_INI -> list.filter {
                LocalDate.ofEpochDay(it.dateEpochDay).let { d -> d.year == today.year && d.month == today.month }
            }
            RangeFilter.TIGA_BULAN -> list.filter {
                it.dateEpochDay >= today.minusMonths(2).withDayOfMonth(1).toEpochDay()
            }
            RangeFilter.TAHUN_INI -> list.filter {
                LocalDate.ofEpochDay(it.dateEpochDay).year == today.year
            }
        }
        _state.value = s.copy(filtered = list)
    }

    fun setQuery(q: String) {
        _state.value = _state.value.copy(query = q)
        applyFilter()
    }

    fun setTypeFilter(type: TransactionType?) {
        _state.value = _state.value.copy(typeFilter = type)
        applyFilter()
    }

    fun setRangeFilter(range: RangeFilter) {
        _state.value = _state.value.copy(rangeFilter = range)
        applyFilter()
    }

    fun setCategoryFilter(category: String?) {
        _state.value = _state.value.copy(categoryFilter = category)
        applyFilter()
    }

    fun saveTransaction(id: Long?, type: TransactionType, amountText: String, category: String, dateEpochDay: Long, description: String) {
        viewModelScope.launch {
            val amount = amountText.filter(Char::isDigit).toLongOrNull()
            if (amount == null || amount <= 0) {
                _state.value = _state.value.copy(message = "Nominal harus berupa angka lebih dari 0.")
                return@launch
            }
            if (category.isBlank()) {
                _state.value = _state.value.copy(message = "Kategori wajib dipilih.")
                return@launch
            }
            val entity = TransactionEntity(
                id = id ?: 0,
                type = type,
                amount = amount,
                category = category,
                dateEpochDay = dateEpochDay,
                description = description.trim()
            )
            if (id == null) repo.insertTransaction(entity) else repo.updateTransaction(entity)
            _state.value = _state.value.copy(message = "Transaksi disimpan.")
        }
    }

    fun deleteTransaction(id: Long) {
        viewModelScope.launch { repo.deleteTransaction(id) }
    }

    fun saveGoal(id: Long?, name: String, targetText: String, deadlineEpochDay: Long?) {
        viewModelScope.launch {
            val target = targetText.filter(Char::isDigit).toLongOrNull()
            if (name.isBlank() || target == null || target <= 0) {
                _state.value = _state.value.copy(message = "Nama target dan nominal target wajib diisi (lebih dari 0).")
                return@launch
            }
            val existing = id?.let { repo.getGoal(it) }
            val entity = SavingGoalEntity(
                id = id ?: 0,
                name = name.trim(),
                target = target,
                current = existing?.current ?: 0,
                deadlineEpochDay = deadlineEpochDay
            )
            if (id == null) repo.insertGoal(entity) else repo.updateGoal(entity)
            _state.value = _state.value.copy(message = "Target tabungan disimpan.")
        }
    }

    fun addSaving(goal: SavingGoalEntity, amountText: String, withdraw: Boolean) {
        viewModelScope.launch {
            val amount = amountText.filter(Char::isDigit).toLongOrNull()
            if (amount == null || amount <= 0) {
                _state.value = _state.value.copy(message = "Nominal setoran harus lebih dari 0.")
                return@launch
            }
            if (withdraw && amount > goal.current) {
                _state.value = _state.value.copy(message = "Saldo tabungan tidak mencukupi.")
                return@launch
            }
            val signed = if (withdraw) -amount else amount
            repo.insertEntry(
                SavingEntryEntity(
                    goalId = goal.id,
                    amount = signed,
                    dateEpochDay = LocalDate.now().toEpochDay(),
                    note = if (withdraw) "Penarikan" else "Setoran"
                )
            )
            repo.updateGoal(goal.copy(current = (goal.current + signed).coerceAtLeast(0)))
            _state.value = _state.value.copy(entries = repo.entriesOnce(), message = "Tabungan diperbarui.")
        }
    }

    fun deleteGoal(goal: SavingGoalEntity) {
        viewModelScope.launch {
            repo.deleteGoal(goal.id)
            _state.value = _state.value.copy(message = "Target tabungan dihapus.")
        }
    }

    fun entriesFor(goalId: Long): List<SavingEntryEntity> =
        _state.value.entries.filter { it.goalId == goalId }

    fun buildCsv(): String {
        val sb = StringBuilder()
        sb.append("Tanggal;Tipe;Kategori;Nominal;Deskripsi\n")
        _state.value.transactions.sortedBy { it.dateEpochDay }.forEach { tx ->
            sb.append(LocalDate.ofEpochDay(tx.dateEpochDay)).append(';')
                .append(tx.type.name).append(';')
                .append(tx.category).append(';')
                .append(tx.amount).append(';')
                .append(tx.description.replace(";", ",")).append('\n')
        }
        return sb.toString()
    }

    fun clearMessage() {
        _state.value = _state.value.copy(message = null)
    }
}
