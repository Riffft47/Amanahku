package com.harian.app.presentation.finance

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.harian.app.core.util.Formatters
import com.harian.app.data.local.entity.SavingGoalEntity
import com.harian.app.data.local.entity.TransactionEntity
import com.harian.app.data.local.entity.TransactionType
import com.harian.app.ui.components.EmptyState
import com.harian.app.ui.components.HarianCard
import com.harian.app.ui.components.SectionHeader
import com.harian.app.ui.components.SectionTitle
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FinanceScreen(viewModel: FinanceViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsState()
    var tab by remember { mutableStateOf(0) }
    var showTxDialog by remember { mutableStateOf(false) }
    var showGoalDialog by remember { mutableStateOf(false) }
    var savingTarget by remember { mutableStateOf<SavingGoalEntity?>(null) }
    val context = LocalContext.current

    val csvLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { stream ->
                    stream.write(viewModel.buildCsv().toByteArray())
                }
            }
        }
    }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(onClick = {
                if (tab == 1) showGoalDialog = true else showTxDialog = true
            }) { Icon(Icons.Filled.Add, contentDescription = "Tambah") }
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            TabRow(
                selectedTabIndex = tab,
                containerColor = MaterialTheme.colorScheme.background,
                contentColor = MaterialTheme.colorScheme.primary,
                divider = {}
            ) {
                Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Transaksi") })
                Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Tabungan") })
            }
            if (tab == 0) {
                TransactionsTab(
                    state = state,
                    onQuery = viewModel::setQuery,
                    onType = viewModel::setTypeFilter,
                    onCategory = viewModel::setCategoryFilter,
                    onRange = viewModel::setRangeFilter,
                    onDelete = viewModel::deleteTransaction,
                    onExport = { csvLauncher.launch("harian-transaksi.csv") }
                )
            } else {
                SavingsTab(
                    goals = state.goals,
                    entriesFor = viewModel::entriesFor,
                    onAddSaving = { goal -> savingTarget = goal },
                    onDelete = viewModel::deleteGoal
                )
            }
        }
    }

    if (showTxDialog) {
        TransactionDialog(onDismiss = { showTxDialog = false }, onSave = { type, amount, category, date, desc ->
            viewModel.saveTransaction(null, type, amount, category, date, desc)
            showTxDialog = false
        })
    }
    if (showGoalDialog) {
        GoalDialog(onDismiss = { showGoalDialog = false }, onSave = { name, target, deadline ->
            viewModel.saveGoal(null, name, target, deadline)
            showGoalDialog = false
        })
    }
    savingTarget?.let { goal ->
        SavingDialog(
            goal = goal,
            onDismiss = { savingTarget = null },
            onConfirm = { amount, withdraw ->
                viewModel.addSaving(goal, amount, withdraw)
                savingTarget = null
            }
        )
    }
    state.message?.let { msg ->
        AlertDialog(
            onDismissRequest = viewModel::clearMessage,
            confirmButton = { TextButton(onClick = viewModel::clearMessage) { Text("OK") } },
            text = { Text(msg) }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TransactionsTab(
    state: FinanceUiState,
    onQuery: (String) -> Unit,
    onType: (TransactionType?) -> Unit,
    onCategory: (String?) -> Unit,
    onRange: (RangeFilter) -> Unit,
    onDelete: (Long) -> Unit,
    onExport: () -> Unit
) {
    val categories = (EXPENSE_CATEGORIES + INCOME_CATEGORIES).distinct()
    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
        SectionHeader(title = "Keuangan", subtitle = "Saldo, transaksi, dan tabungan")
        Spacer(Modifier.height(8.dp))
        HarianCard {
            Text("Total saldo", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(Formatters.rupiah(state.balance), style = MaterialTheme.typography.headlineMedium)
            Spacer(Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Column {
                    Text("Pemasukan bulan ini", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(Formatters.rupiah(state.income), style = MaterialTheme.typography.titleMedium, color = Color(0xFF34D399))
                }
                Column {
                    Text("Pengeluaran bulan ini", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(Formatters.rupiah(state.expense), style = MaterialTheme.typography.titleMedium, color = Color(0xFFF87171))
                }
            }
            Spacer(Modifier.height(12.dp))
            MonthlyChart(state.filtered)
        }

        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = state.query,
            onValueChange = onQuery,
            label = { Text("Cari transaksi") },
            modifier = Modifier.fillMaxWidth()
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(vertical = 8.dp)) {
            item { FilterChip(selected = state.typeFilter == null, onClick = { onType(null) }, label = { Text("Semua") }) }
            item { FilterChip(selected = state.typeFilter == TransactionType.PEMASUKAN, onClick = { onType(TransactionType.PEMASUKAN) }, label = { Text("Pemasukan") }) }
            item { FilterChip(selected = state.typeFilter == TransactionType.PENGELUARAN, onClick = { onType(TransactionType.PENGELUARAN) }, label = { Text("Pengeluaran") }) }
        }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
            items(RangeFilter.entries.size) { index ->
                val range = RangeFilter.entries[index]
                FilterChip(
                    selected = state.rangeFilter == range,
                    onClick = { onRange(range) },
                    label = { Text(range.label) }
                )
            }
        }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item { FilterChip(selected = state.categoryFilter == null, onClick = { onCategory(null) }, label = { Text("Semua kategori") }) }
            items(categories) { cat ->
                FilterChip(selected = state.categoryFilter == cat, onClick = { onCategory(cat) }, label = { Text(cat) })
            }
        }
        Spacer(Modifier.height(8.dp))
        TextButton(onClick = onExport) { Text("Export CSV") }

        SectionTitle("Transaksi terbaru")
        if (state.filtered.isEmpty()) {
            EmptyState("Belum ada transaksi tercatat. Tekan + untuk menambah transaksi.")
        } else {
            state.filtered.take(100).forEach { tx ->
                TransactionRow(tx, onDelete)
            }
        }
    }
}

@Composable
private fun TransactionRow(tx: TransactionEntity, onDelete: (Long) -> Unit) {
    HarianCard(modifier = Modifier.padding(vertical = 4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(tx.category, style = MaterialTheme.typography.titleSmall)
                Text(
                    Formatters.dateShort(tx.dateEpochDay) + if (tx.description.isNotBlank()) " · ${tx.description}" else "",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                (if (tx.type == TransactionType.PEMASUKAN) "+" else "-") + Formatters.rupiah(tx.amount),
                style = MaterialTheme.typography.titleMedium,
                color = if (tx.type == TransactionType.PEMASUKAN) Color(0xFF34D399) else Color(0xFFF87171)
            )
            IconButton(onClick = { onDelete(tx.id) }) {
                Icon(Icons.Filled.Delete, contentDescription = "Hapus")
            }
        }
    }
}

@Composable
private fun MonthlyChart(transactions: List<TransactionEntity>) {
    val now = LocalDate.now()
    val monthly = remember(transactions) {
        (0..5).map { offset ->
            val month = now.minusMonths(offset.toLong())
            val income = transactions.filter {
                it.type == TransactionType.PEMASUKAN && LocalDate.ofEpochDay(it.dateEpochDay).let { d ->
                    d.year == month.year && d.month == month.month
                }
            }.sumOf { it.amount }
            val expense = transactions.filter {
                it.type == TransactionType.PENGELUARAN && LocalDate.ofEpochDay(it.dateEpochDay).let { d ->
                    d.year == month.year && d.month == month.month
                }
            }.sumOf { it.amount }
            month.month.name.take(3) to (income to expense)
        }.reversed()
    }
    val max = (monthly.maxOfOrNull { maxOf(it.second.first, it.second.second) } ?: 1L).toFloat().coerceAtLeast(1f)
    Canvas(modifier = Modifier.fillMaxWidth().height(90.dp)) {
        val slot = size.width / (monthly.size * 2)
        monthly.forEachIndexed { index, (_, values) ->
            val incomeH = (values.first / max) * size.height
            val expenseH = (values.second / max) * size.height
            val x = index * slot * 2
            drawRect(Color(0xFF34D399), Offset(x, size.height - incomeH), androidx.compose.ui.geometry.Size(slot * 0.8f, incomeH))
            drawRect(Color(0xFFF87171), Offset(x + slot, size.height - expenseH), androidx.compose.ui.geometry.Size(slot * 0.8f, expenseH))
        }
    }
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        monthly.forEach { (label, _) ->
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun SavingsTab(
    goals: List<SavingGoalEntity>,
    entriesFor: (Long) -> List<com.harian.app.data.local.entity.SavingEntryEntity>,
    onAddSaving: (SavingGoalEntity) -> Unit,
    onDelete: (SavingGoalEntity) -> Unit
) {
    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        if (goals.isEmpty()) {
            EmptyState("Belum ada target tabungan. Tekan + untuk membuat target pertama.")
        }
        goals.forEach { goal ->
            HarianCard(modifier = Modifier.padding(vertical = 4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(goal.name, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                    IconButton(onClick = { onDelete(goal) }) { Icon(Icons.Filled.Delete, contentDescription = "Hapus") }
                }
                Text(
                    "${Formatters.rupiah(goal.current)} / ${Formatters.rupiah(goal.target)}",
                    style = MaterialTheme.typography.bodyMedium
                )
                goal.deadlineEpochDay?.let {
                    Text("Deadline: ${Formatters.dateShort(it)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Spacer(Modifier.height(8.dp))
                val progress = if (goal.target > 0) (goal.current.toFloat() / goal.target).coerceIn(0f, 1f) else 0f
                LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth())
                Text("${(progress * 100).toInt()}% tercapai", style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.height(8.dp))
                Button(onClick = { onAddSaving(goal) }) { Text("Tambah / kurangi tabungan") }
                val entries = entriesFor(goal.id)
                if (entries.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    Text("Riwayat setoran", style = MaterialTheme.typography.labelLarge)
                    entries.take(5).forEach { entry ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(Formatters.dateShort(entry.dateEpochDay), style = MaterialTheme.typography.bodySmall)
                            Text(
                                (if (entry.amount >= 0) "+" else "-") + Formatters.rupiah(kotlin.math.abs(entry.amount)),
                                style = MaterialTheme.typography.bodySmall,
                                color = if (entry.amount >= 0) Color(0xFF34D399) else Color(0xFFF87171)
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TransactionDialog(
    onDismiss: () -> Unit,
    onSave: (TransactionType, String, String, Long, String) -> Unit
) {
    var type by remember { mutableStateOf(TransactionType.PENGELUARAN) }
    var amount by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Makanan") }
    val categories = if (type == TransactionType.PEMASUKAN) INCOME_CATEGORIES else EXPENSE_CATEGORIES

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Tambah Transaksi") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = type == TransactionType.PENGELUARAN, onClick = { type = TransactionType.PENGELUARAN; category = "Makanan" }, label = { Text("Pengeluaran") })
                    FilterChip(selected = type == TransactionType.PEMASUKAN, onClick = { type = TransactionType.PEMASUKAN; category = "Gaji" }, label = { Text("Pemasukan") })
                }
                OutlinedTextField(
                    value = amount,
                    onValueChange = { amount = it.filter(Char::isDigit).take(12) },
                    label = { Text("Nominal (Rp)") },
                    isError = amount.isNotEmpty() && (amount.toLongOrNull() ?: 0) <= 0,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("Kategori") }, modifier = Modifier.fillMaxWidth())
                LazyRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    items(categories) { c ->
                        FilterChip(selected = category == c, onClick = { category = c }, label = { Text(c) })
                    }
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Deskripsi") }, modifier = Modifier.fillMaxWidth())
                Text("Tanggal: hari ini", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
        confirmButton = {
            Button(onClick = {
                onSave(type, amount, category, LocalDate.now().toEpochDay(), description)
            }) { Text("Simpan") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } }
    )
}

@Composable
private fun GoalDialog(onDismiss: () -> Unit, onSave: (String, String, Long?) -> Unit) {
    var name by remember { mutableStateOf("") }
    var target by remember { mutableStateOf("") }
    var days by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Target Tabungan") },
        text = {
            Column {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Nama target") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(
                    value = target,
                    onValueChange = { target = it.filter(Char::isDigit).take(12) },
                    label = { Text("Target nominal (Rp)") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = days,
                    onValueChange = { days = it.filter(Char::isDigit).take(4) },
                    label = { Text("Deadline dalam berapa hari? (opsional)") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = {
                val deadline = days.toLongOrNull()?.let { LocalDate.now().plusDays(it).toEpochDay() }
                onSave(name, target, deadline)
            }) { Text("Simpan") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } }
    )
}

@Composable
private fun SavingDialog(
    goal: SavingGoalEntity,
    onDismiss: () -> Unit,
    onConfirm: (String, Boolean) -> Unit
) {
    var amount by remember { mutableStateOf("") }
    var withdraw by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(goal.name) },
        text = {
            Column {
                Text("Saldo saat ini: ${Formatters.rupiah(goal.current)}", style = MaterialTheme.typography.bodyMedium)
                OutlinedTextField(
                    value = amount,
                    onValueChange = { amount = it.filter(Char::isDigit).take(12) },
                    label = { Text("Nominal (Rp)") },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = !withdraw, onClick = { withdraw = false }, label = { Text("Setor") })
                    FilterChip(selected = withdraw, onClick = { withdraw = true }, label = { Text("Tarik") })
                }
            }
        },
        confirmButton = { Button(onClick = { onConfirm(amount, withdraw) }) { Text("Simpan") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } }
    )
}
