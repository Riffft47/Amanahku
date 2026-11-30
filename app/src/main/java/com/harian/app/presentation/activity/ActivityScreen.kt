package com.harian.app.presentation.activity

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.harian.app.core.util.Formatters
import com.harian.app.data.local.entity.ActivityCategory
import com.harian.app.data.local.entity.ActivityEntity
import com.harian.app.data.local.entity.ActivityPriority
import com.harian.app.data.local.entity.RepeatType
import com.harian.app.ui.components.EmptyState
import com.harian.app.ui.components.HarianCard
import com.harian.app.ui.components.SectionTitle
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ActivityScreen(viewModel: ActivityViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsState()
    var showDialog by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<ActivityEntity?>(null) }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(onClick = { editing = null; showDialog = true }) {
                Icon(Icons.Filled.Add, contentDescription = "Tambah kegiatan")
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("Kegiatan Harian", style = MaterialTheme.typography.headlineMedium)
            CalendarStrip(selectedDay = state.selectedDay, onSelect = viewModel::selectDay)
            Text(Formatters.date(state.selectedDay), style = MaterialTheme.typography.titleMedium)

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = state.statusFilter == "SEMUA",
                    onClick = { viewModel.setStatusFilter("SEMUA") },
                    label = { Text("Semua") }
                )
                FilterChip(
                    selected = state.statusFilter == "AKTIF",
                    onClick = { viewModel.setStatusFilter("AKTIF") },
                    label = { Text("Aktif") }
                )
                FilterChip(
                    selected = state.statusFilter == "SELESAI",
                    onClick = { viewModel.setStatusFilter("SELESAI") },
                    label = { Text("Selesai") }
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = state.categoryFilter == null,
                    onClick = { viewModel.setCategoryFilter(null) },
                    label = { Text("Semua kategori") }
                )
                ActivityCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = state.categoryFilter == cat,
                        onClick = { viewModel.setCategoryFilter(cat) },
                        label = { Text(cat.name.lowercase().replaceFirstChar { it.uppercase() }) }
                    )
                }
            }

            val doneCount = state.dayList.count { it.done }
            val total = state.dayList.size
            Text(
                if (total == 0) "Tidak ada kegiatan hari ini."
                else "Produktivitas: $doneCount dari $total selesai",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (state.dayList.isEmpty()) {
                EmptyState("Belum ada kegiatan pada tanggal ini. Tekan + untuk menambah.")
            } else {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    state.dayList.forEach { item ->
                        ActivityRow(
                            item = item,
                            onToggle = { viewModel.toggleDone(item.id) },
                            onEdit = { editing = item; showDialog = true },
                            onDelete = { viewModel.delete(item.id) }
                        )
                    }
                }
            }
        }
    }

    if (showDialog) {
        ActivityDialog(
            initial = editing,
            defaultDay = state.selectedDay,
            onDismiss = { showDialog = false },
            onSave = { title, desc, day, start, end, cat, prio, reminder, repeat ->
                viewModel.save(editing?.id, title, desc, day, start, end, cat, prio, reminder, repeat)
                showDialog = false
            }
        )
    }
    state.message?.let { msg ->
        AlertDialog(
            onDismissRequest = { viewModel.clearMessage() },
            confirmButton = { TextButton(onClick = { viewModel.clearMessage() }) { Text("OK") } },
            text = { Text(msg) }
        )
    }
}

@Composable
private fun CalendarStrip(selectedDay: Long, onSelect: (Long) -> Unit) {
    val today = LocalDate.now()
    val days = remember { (-15..15).map { today.plusDays(it.toLong()) } }
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(days) { date ->
            val epoch = date.toEpochDay()
            val selected = epoch == selectedDay
            Box(
                modifier = Modifier.size(56.dp)
                    .clip(CircleShape)
                    .background(if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant)
                    .clickable { onSelect(epoch) },
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        date.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale("id")),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        date.dayOfMonth.toString(),
                        style = MaterialTheme.typography.titleMedium,
                        color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@Composable
private fun ActivityRow(item: ActivityEntity, onToggle: () -> Unit, onEdit: () -> Unit, onDelete: () -> Unit) {
    HarianCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = item.done, onCheckedChange = { onToggle() })
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    item.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (item.done) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
                )
                Text(
                    "${Formatters.timeFromMinutes(item.startMinute, true)} - ${Formatters.timeFromMinutes(item.endMinute, true)} · ${item.category.name} · ${item.priority.name}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (item.description.isNotBlank()) {
                    Text(item.description, style = MaterialTheme.typography.bodyMedium)
                }
                if (item.done) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Selesai", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
            IconButton(onClick = onEdit) { Icon(Icons.Filled.Edit, contentDescription = "Edit") }
            IconButton(onClick = onDelete) { Icon(Icons.Filled.Delete, contentDescription = "Hapus") }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ActivityDialog(
    initial: ActivityEntity?,
    defaultDay: Long,
    onDismiss: () -> Unit,
    onSave: (String, String, Long, Int, Int, ActivityCategory, ActivityPriority, Int, RepeatType) -> Unit
) {
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var desc by remember { mutableStateOf(initial?.description ?: "") }
    var startHour by remember { mutableStateOf(((initial?.startMinute ?: 540) / 60).toString()) }
    var startMin by remember { mutableStateOf(((initial?.startMinute ?: 540) % 60).toString()) }
    var endHour by remember { mutableStateOf(((initial?.endMinute ?: 600) / 60).toString()) }
    var endMin by remember { mutableStateOf(((initial?.endMinute ?: 600) % 60).toString()) }
    var category by remember { mutableStateOf(initial?.category ?: ActivityCategory.LAINNYA) }
    var priority by remember { mutableStateOf(initial?.priority ?: ActivityPriority.SEDANG) }
    var reminder by remember { mutableStateOf((initial?.reminderMinutesBefore ?: 15).toString()) }
    var repeat by remember { mutableStateOf(initial?.repeatType ?: RepeatType.TIDAK) }
    var catExpanded by remember { mutableStateOf(false) }
    var prioExpanded by remember { mutableStateOf(false) }
    var repeatExpanded by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Tambah Kegiatan" else "Edit Kegiatan") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Judul") }, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Deskripsi") }, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = startHour, onValueChange = { startHour = it.filter(Char::isDigit).take(2) }, label = { Text("Jam mulai") }, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = startMin, onValueChange = { startMin = it.filter(Char::isDigit).take(2) }, label = { Text("Menit") }, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = endHour, onValueChange = { endHour = it.filter(Char::isDigit).take(2) }, label = { Text("Jam selesai") }, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = endMin, onValueChange = { endMin = it.filter(Char::isDigit).take(2) }, label = { Text("Menit") }, modifier = Modifier.weight(1f))
                }
                Spacer(Modifier.height(8.dp))
                ExposedDropdownMenuBox(expanded = catExpanded, onExpandedChange = { catExpanded = !catExpanded }) {
                    OutlinedTextField(value = category.name, onValueChange = {}, readOnly = true, label = { Text("Kategori") }, trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = catExpanded) }, modifier = Modifier.menuAnchor().fillMaxWidth())
                    ExposedDropdownMenu(expanded = catExpanded, onDismissRequest = { catExpanded = false }) {
                        ActivityCategory.entries.forEach { cat ->
                            DropdownMenuItem(text = { Text(cat.name) }, onClick = { category = cat; catExpanded = false })
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                ExposedDropdownMenuBox(expanded = prioExpanded, onExpandedChange = { prioExpanded = !prioExpanded }) {
                    OutlinedTextField(value = priority.name, onValueChange = {}, readOnly = true, label = { Text("Prioritas") }, trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = prioExpanded) }, modifier = Modifier.menuAnchor().fillMaxWidth())
                    ExposedDropdownMenu(expanded = prioExpanded, onDismissRequest = { prioExpanded = false }) {
                        ActivityPriority.entries.forEach { p ->
                            DropdownMenuItem(text = { Text(p.name) }, onClick = { priority = p; prioExpanded = false })
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                ExposedDropdownMenuBox(expanded = repeatExpanded, onExpandedChange = { repeatExpanded = !repeatExpanded }) {
                    OutlinedTextField(value = repeat.name, onValueChange = {}, readOnly = true, label = { Text("Pengulangan") }, trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = repeatExpanded) }, modifier = Modifier.menuAnchor().fillMaxWidth())
                    ExposedDropdownMenu(expanded = repeatExpanded, onDismissRequest = { repeatExpanded = false }) {
                        RepeatType.entries.forEach { r ->
                            DropdownMenuItem(text = { Text(r.name) }, onClick = { repeat = r; repeatExpanded = false })
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = reminder, onValueChange = { reminder = it.filter(Char::isDigit).take(3) }, label = { Text("Pengingat (menit sebelum, -1 = mati)") }, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(onClick = {
                val s = (startHour.toIntOrNull() ?: 0) * 60 + (startMin.toIntOrNull() ?: 0)
                val e = (endHour.toIntOrNull() ?: 0) * 60 + (endMin.toIntOrNull() ?: 0)
                val rem = reminder.toIntOrNull() ?: -1
                onSave(title, desc, defaultDay, s, e, category, priority, rem, repeat)
            }) { Text("Simpan") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } }
    )
}
