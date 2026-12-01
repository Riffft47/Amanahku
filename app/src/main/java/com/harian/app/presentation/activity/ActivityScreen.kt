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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.harian.app.core.util.Formatters
import com.harian.app.data.local.entity.ActivityCategory
import com.harian.app.data.local.entity.ActivityEntity
import com.harian.app.data.local.entity.ActivityPriority
import com.harian.app.data.local.entity.RepeatType
import com.harian.app.ui.components.EmptyState
import com.harian.app.ui.components.HarianCard
import com.harian.app.ui.components.SectionHeader
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

private val REMINDER_PRESETS = listOf(
    -1 to "Tanpa",
    0 to "Tepat waktu",
    5 to "5 mnt",
    10 to "10 mnt",
    15 to "15 mnt",
    30 to "30 mnt",
    60 to "1 jam"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ActivityScreen(viewModel: ActivityViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsState()
    var showDialog by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<ActivityEntity?>(null) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { editing = null; showDialog = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) { Icon(Icons.Filled.Add, contentDescription = "Tambah kegiatan") }
        }
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Spacer(Modifier.height(8.dp))
            SectionHeader(title = "Kegiatan", subtitle = "Atur jadwal, ingatkan diri sendiri")
            CalendarStrip(selectedDay = state.selectedDay, onSelect = viewModel::selectDay)

            val done = state.dayList.count { it.done }
            val total = state.dayList.size
            val progress = if (total == 0) 0f else done.toFloat() / total
            HarianCard(contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(Formatters.date(state.selectedDay), style = MaterialTheme.typography.titleMedium)
                        Text(
                            if (total == 0) "Belum ada kegiatan" else "$done dari $total selesai",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text("${(progress * 100).toInt()}%", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary)
                }
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                item {
                    FilterChip(
                        selected = state.statusFilter == "SEMUA",
                        onClick = { viewModel.setStatusFilter("SEMUA") },
                        label = { Text("Semua") }
                    )
                }
                item {
                    FilterChip(
                        selected = state.statusFilter == "AKTIF",
                        onClick = { viewModel.setStatusFilter("AKTIF") },
                        label = { Text("Belum") }
                    )
                }
                item {
                    FilterChip(
                        selected = state.statusFilter == "SELESAI",
                        onClick = { viewModel.setStatusFilter("SELESAI") },
                        label = { Text("Selesai") }
                    )
                }
                items(ActivityCategory.entries.toList()) { cat ->
                    FilterChip(
                        selected = state.categoryFilter == cat,
                        onClick = {
                            viewModel.setCategoryFilter(if (state.categoryFilter == cat) null else cat)
                        },
                        label = { Text(cat.label()) }
                    )
                }
            }

            if (state.dayList.isEmpty()) {
                EmptyState(
                    title = "Hari ini kosong",
                    message = "Tekan tombol + untuk menambah kegiatan, lalu pilih pengingat agar alarm berbunyi.",
                    icon = Icons.Outlined.TaskAlt
                )
            } else {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    state.dayList.forEach { item ->
                        ActivityRow(
                            item = item,
                            onToggle = { viewModel.toggleDone(item.id) },
                            onEdit = { editing = item; showDialog = true },
                            onDelete = { viewModel.delete(item.id) }
                        )
                    }
                    Spacer(Modifier.height(80.dp))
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

private fun ActivityCategory.label(): String = when (this) {
    ActivityCategory.PRIBADI -> "Pribadi"
    ActivityCategory.SEKOLAH -> "Sekolah"
    ActivityCategory.KERJA -> "Kerja"
    ActivityCategory.IBADAH -> "Ibadah"
    ActivityCategory.OLAHRAGA -> "Olahraga"
    ActivityCategory.LAINNYA -> "Lainnya"
}

@Composable
private fun CalendarStrip(selectedDay: Long, onSelect: (Long) -> Unit) {
    val today = LocalDate.now()
    val days = remember { (-7..21).map { today.plusDays(it.toLong()) } }
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(days) { date ->
            val epoch = date.toEpochDay()
            val selected = epoch == selectedDay
            val isToday = epoch == today.toEpochDay()
            Box(
                modifier = Modifier
                    .size(width = 52.dp, height = 64.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(
                        if (selected) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.surface
                    )
                    .clickable { onSelect(epoch) },
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        date.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale("id")),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (selected) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.75f)
                        else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        date.dayOfMonth.toString(),
                        style = MaterialTheme.typography.titleLarge,
                        color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                    )
                    if (isToday) {
                        Spacer(Modifier.height(3.dp))
                        Box(
                            modifier = Modifier
                                .size(5.dp)
                                .clip(CircleShape)
                                .background(
                                    if (selected) MaterialTheme.colorScheme.onPrimary
                                    else MaterialTheme.colorScheme.primary
                                )
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ActivityRow(item: ActivityEntity, onToggle: () -> Unit, onEdit: () -> Unit, onDelete: () -> Unit) {
    HarianCard(onClick = onEdit, contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            // Checklist
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(
                        if (item.done) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.surfaceVariant
                    )
                    .clickable(onClick = onToggle),
                contentAlignment = Alignment.Center
            ) {
                if (item.done) {
                    Icon(Icons.Filled.Check, contentDescription = "Selesai", modifier = Modifier.size(15.dp), tint = MaterialTheme.colorScheme.onPrimary)
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    item.title,
                    style = MaterialTheme.typography.titleMedium,
                    textDecoration = if (item.done) TextDecoration.LineThrough else null,
                    color = if (item.done) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    "${Formatters.timeFromMinutes(item.startMinute, true)}–${Formatters.timeFromMinutes(item.endMinute, true)} · ${item.category.label()}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (item.reminderMinutesBefore >= 0 && !item.done) {
                    Spacer(Modifier.height(5.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Outlined.NotificationsActive,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            if (item.reminderMinutesBefore == 0) "Alarm tepat waktu"
                            else "Alarm ${item.reminderMinutesBefore} menit sebelum",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                if (item.description.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(item.description, style = MaterialTheme.typography.bodySmall, maxLines = 2)
                }
            }
            Column {
                IconButton(onClick = onEdit) {
                    Icon(Icons.Filled.Edit, contentDescription = "Edit", modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Filled.Delete, contentDescription = "Hapus", modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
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
    var start by remember { mutableStateOf(initial?.startMinute ?: 540) }
    var end by remember { mutableStateOf(initial?.endMinute ?: 600) }
    var category by remember { mutableStateOf(initial?.category ?: ActivityCategory.PRIBADI) }
    var priority by remember { mutableStateOf(initial?.priority ?: ActivityPriority.SEDANG) }
    var reminder by remember { mutableStateOf(initial?.reminderMinutesBefore ?: 15) }
    var repeat by remember { mutableStateOf(initial?.repeatType ?: RepeatType.TIDAK) }
    var catExpanded by remember { mutableStateOf(false) }
    var repeatExpanded by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Tambah Kegiatan" else "Edit Kegiatan") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Judul kegiatan") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = desc,
                    onValueChange = { desc = it },
                    label = { Text("Deskripsi (opsional)") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                )
                Spacer(Modifier.height(12.dp))
                Text("Waktu", style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TimeField("Mulai", start) { start = it }
                    TimeField("Selesai", end) { end = it }
                }
                Spacer(Modifier.height(12.dp))
                Text("Pengingat (alarm & notifikasi)", style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(REMINDER_PRESETS.toList()) { (minutes, label) ->
                        FilterChip(
                            selected = reminder == minutes,
                            onClick = { reminder = minutes },
                            label = { Text(label) }
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                ExposedDropdownMenuBox(expanded = catExpanded, onExpandedChange = { catExpanded = !catExpanded }) {
                    OutlinedTextField(
                        value = category.label(),
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Kategori") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = catExpanded) },
                        modifier = Modifier.menuAnchor().fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    )
                    ExposedDropdownMenu(expanded = catExpanded, onDismissRequest = { catExpanded = false }) {
                        ActivityCategory.entries.forEach { cat ->
                            DropdownMenuItem(text = { Text(cat.label()) }, onClick = { category = cat; catExpanded = false })
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text("Prioritas", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ActivityPriority.entries.forEach { p ->
                        FilterChip(
                            selected = priority == p,
                            onClick = { priority = p },
                            label = { Text(p.name.lowercase().replaceFirstChar { it.uppercase() }) }
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                ExposedDropdownMenuBox(expanded = repeatExpanded, onExpandedChange = { repeatExpanded = !repeatExpanded }) {
                    OutlinedTextField(
                        value = repeat.name.lowercase().replaceFirstChar { it.uppercase() },
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Ulangi") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = repeatExpanded) },
                        modifier = Modifier.menuAnchor().fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    )
                    ExposedDropdownMenu(expanded = repeatExpanded, onDismissRequest = { repeatExpanded = false }) {
                        RepeatType.entries.forEach { r ->
                            DropdownMenuItem(
                                text = { Text(r.name.lowercase().replaceFirstChar { it.uppercase() }) },
                                onClick = { repeat = r; repeatExpanded = false }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { onSave(title, desc, defaultDay, start, end, category, priority, reminder, repeat) }) {
                Text("Simpan")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } }
    )
}

@Composable
private fun TimeField(label: String, minutes: Int, onChange: (Int) -> Unit) {
    var hour by remember(minutes) { mutableStateOf((minutes / 60).toString().padStart(2, '0')) }
    var minute by remember(minutes) { mutableStateOf((minutes % 60).toString().padStart(2, '0')) }
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.width(8.dp))
        OutlinedTextField(
            value = hour,
            onValueChange = { value ->
                hour = value.filter(Char::isDigit).take(2)
                val h = hour.toIntOrNull() ?: 0
                onChange((h.coerceIn(0, 23)) * 60 + (minute.toIntOrNull() ?: 0))
            },
            singleLine = true,
            modifier = Modifier.width(64.dp),
            shape = RoundedCornerShape(10.dp)
        )
        Text(":", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.width(4.dp))
        OutlinedTextField(
            value = minute,
            onValueChange = { value ->
                minute = value.filter(Char::isDigit).take(2)
                val m = minute.toIntOrNull() ?: 0
                onChange((hour.toIntOrNull() ?: 0) * 60 + m.coerceIn(0, 59))
            },
            singleLine = true,
            modifier = Modifier.width(64.dp),
            shape = RoundedCornerShape(10.dp)
        )
    }
}
