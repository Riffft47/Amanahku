package com.harian.app.presentation.alarm

import android.app.AlarmManager
import android.content.Intent
import android.media.RingtoneManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.harian.app.data.local.entity.AlarmEntity
import com.harian.app.services.AlarmScheduler
import com.harian.app.ui.components.EmptyState
import com.harian.app.ui.components.HarianCard

private val DAY_LABELS = listOf("Sen", "Sel", "Rab", "Kam", "Jum", "Sab", "Min")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlarmScreen(onBack: () -> Unit, viewModel: AlarmViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsState()
    var showDialog by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<AlarmEntity?>(null) }
    val context = LocalContext.current

    val canExact = remember {
        Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
            (context.getSystemService(android.content.Context.ALARM_SERVICE) as AlarmManager).canScheduleExactAlarms()
    }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(onClick = { editing = null; showDialog = true }) {
                Icon(Icons.Filled.Add, contentDescription = "Tambah alarm")
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali") }
                Text("Alarm", style = MaterialTheme.typography.headlineMedium)
            }
            if (!canExact) {
                HarianCard {
                    Text("Izin alarm presisi belum diberikan. Alarm akan tetap berbunyi tetapi mungkin tidak tepat waktu. Aktifkan di Pengaturan sistem.", style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.height(8.dp))
                    Button(onClick = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            context.startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                                data = android.net.Uri.parse("package:${context.packageName}")
                            })
                        }
                    }) { Text("Aktifkan izin alarm presisi") }
                }
            }
            val next = state.alarms.filter { it.enabled }.minWithOrNull(
                compareBy({ AlarmScheduler.nextTrigger(it) ?: Long.MAX_VALUE })
            )
            if (next != null) {
                HarianCard(title = "Alarm berikutnya") {
                    Text("%02d:%02d — ${AlarmScheduler.describeNext(next)}".format(next.hour, next.minute), style = MaterialTheme.typography.titleMedium)
                    if (next.label.isNotBlank()) Text(next.label, style = MaterialTheme.typography.bodyMedium)
                }
            }
            if (state.alarms.isEmpty()) {
                EmptyState("Belum ada alarm. Tekan + untuk membuat alarm pertama.")
            } else {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    state.alarms.forEach { alarm ->
                        HarianCard {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("%02d:%02d".format(alarm.hour, alarm.minute), style = MaterialTheme.typography.headlineMedium)
                                    if (alarm.label.isNotBlank()) Text(alarm.label, style = MaterialTheme.typography.bodyMedium)
                                    Text(
                                        if (alarm.repeatDays.isEmpty()) "Sekali · ${AlarmScheduler.describeNext(alarm)}"
                                        else alarm.repeatDays.joinToString(", ") { DAY_LABELS[it - 1] } + " · ${AlarmScheduler.describeNext(alarm)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text("Snooze: ${alarm.snoozeMinutes} menit", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Switch(checked = alarm.enabled, onCheckedChange = { viewModel.setEnabled(alarm, it) })
                                IconButton(onClick = { editing = alarm; showDialog = true }) {
                                    Icon(Icons.Filled.Edit, contentDescription = "Edit")
                                }
                                IconButton(onClick = { viewModel.delete(alarm) }) {
                                    Icon(Icons.Filled.Delete, contentDescription = "Hapus")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDialog) {
        AlarmDialog(
            initial = editing,
            defaultSnooze = state.defaultSnooze,
            onDismiss = { showDialog = false },
            onSave = { hour, minute, label, days, ringtone, snooze ->
                viewModel.save(editing?.id, hour, minute, label, days, ringtone, snooze)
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AlarmDialog(
    initial: AlarmEntity?,
    defaultSnooze: Int,
    onDismiss: () -> Unit,
    onSave: (Int, Int, String, List<Int>, String?, Int) -> Unit
) {
    val timeState = rememberTimePickerState(
        initialHour = initial?.hour ?: 7,
        initialMinute = initial?.minute ?: 0,
        is24Hour = true
    )
    var label by remember { mutableStateOf(initial?.label ?: "") }
    var days by remember { mutableStateOf(initial?.repeatDays ?: emptyList<Int>()) }
    var ringtone by remember { mutableStateOf(initial?.ringtoneUri) }
    var snooze by remember { mutableStateOf((initial?.snoozeMinutes ?: defaultSnooze).toString()) }

    val ringtoneLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == android.app.Activity.RESULT_OK) {
            ringtone = result.data?.getStringExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Tambah Alarm" else "Edit Alarm") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                TimePicker(state = timeState)
                OutlinedTextField(value = label, onValueChange = { label = it }, label = { Text("Label") }, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                Text("Pengulangan", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    DAY_LABELS.forEachIndexed { index, dayLabel ->
                        val day = index + 1
                        androidx.compose.material3.FilterChip(
                            selected = day in days,
                            onClick = {
                                days = if (day in days) days - day else days + day
                            },
                            label = { Text(dayLabel) }
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Button(onClick = {
                    ringtoneLauncher.launch(Intent(RingtoneManager.ACTION_RINGTONE_PICKER).apply {
                        putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_ALARM)
                        putExtra(RingtoneManager.EXTRA_RINGTONE_TITLE, "Pilih nada alarm")
                        putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, ringtone?.let { android.net.Uri.parse(it) })
                    })
                }, modifier = Modifier.fillMaxWidth()) {
                    Text(if (ringtone == null) "Pilih nada alarm (default)" else "Nada alarm dipilih")
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = snooze, onValueChange = { snooze = it.filter(Char::isDigit).take(2) }, label = { Text("Durasi snooze (menit)") }, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(onClick = {
                onSave(timeState.hour, timeState.minute, label, days, ringtone, snooze.toIntOrNull() ?: 5)
            }) { Text("Simpan") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } }
    )
}
