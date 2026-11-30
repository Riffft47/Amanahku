package com.harian.app.presentation.settings

import android.Manifest
import android.content.Intent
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.harian.app.core.theme.ThemeMode
import com.harian.app.ui.components.HarianCard
import com.harian.app.ui.components.SectionTitle
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(onBack: () -> Unit, viewModel: SettingsViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsState()
    val context = LocalContext.current
    var nameDraft by remember(state.userName) { mutableStateOf(state.userName) }
    var snoozeDraft by remember(state.snoozeDefault) { mutableStateOf(state.snoozeDefault.toString()) }
    var confirmWipe by remember { mutableStateOf(false) }

    val versionName = remember {
        runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName
        }.getOrNull() ?: "1.0.0"
    }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            CoroutineScope(Dispatchers.IO).launch {
                val content = viewModel.buildBackup()
                withContext(Dispatchers.Main) {
                    runCatching {
                        context.contentResolver.openOutputStream(uri)?.use { it.write(content.toByteArray()) }
                    }
                }
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            CoroutineScope(Dispatchers.IO).launch {
                val raw = runCatching {
                    context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                }.getOrNull()
                if (raw != null) viewModel.restore(raw)
            }
        }
    }

    Scaffold { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali") }
                Text("Pengaturan", style = MaterialTheme.typography.headlineMedium)
            }

            SectionTitle("Profil")
            HarianCard {
                OutlinedTextField(
                    value = nameDraft,
                    onValueChange = { nameDraft = it },
                    label = { Text("Nama pengguna") },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                Button(onClick = { viewModel.setUserName(nameDraft) }) { Text("Simpan nama") }
            }

            SectionTitle("Tema aplikasi")
            HarianCard {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = state.themeMode == ThemeMode.SYSTEM, onClick = { viewModel.setTheme(ThemeMode.SYSTEM) }, label = { Text("System") })
                    FilterChip(selected = state.themeMode == ThemeMode.LIGHT, onClick = { viewModel.setTheme(ThemeMode.LIGHT) }, label = { Text("Light") })
                    FilterChip(selected = state.themeMode == ThemeMode.DARK, onClick = { viewModel.setTheme(ThemeMode.DARK) }, label = { Text("Dark") })
                }
            }

            SectionTitle("Preferensi")
            HarianCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Format 24 jam", modifier = Modifier.weight(1f))
                    Switch(checked = state.is24Hour, onCheckedChange = viewModel::set24Hour)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Notifikasi", modifier = Modifier.weight(1f))
                    Switch(checked = state.notificationsEnabled, onCheckedChange = viewModel::setNotifications)
                }
                OutlinedTextField(
                    value = snoozeDraft,
                    onValueChange = { snoozeDraft = it.filter(Char::isDigit).take(2) },
                    label = { Text("Durasi snooze alarm default (menit)") },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                Button(onClick = { viewModel.setSnooze(snoozeDraft.toIntOrNull() ?: 5) }) { Text("Simpan snooze") }
                Spacer(Modifier.height(8.dp))
                Spacer(Modifier.height(8.dp))
                Text("Bahasa", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = true, onClick = { }, label = { Text("Indonesia") })
                    FilterChip(selected = false, onClick = { }, enabled = false, label = { Text("English (segera)") })
                }
                Text("Mata uang", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = true, onClick = { }, label = { Text("Rupiah (IDR)") })
                }
                Text(
                    "Bahasa dan mata uang mengikuti pengaturan sistem perangkat; format angka memakai id-ID.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            SectionTitle("Izin aplikasi")
            HarianCard {
                val notifLauncher = rememberLauncherForActivityResult(
                    ActivityResultContracts.RequestPermission()
                ) { }
                Text(
                    "Notifikasi dibutuhkan untuk pengingat kegiatan, alarm, dan jadwal sholat. Alarm presisi membutuhkan izin khusus di Android 12+.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(8.dp))
                Button(onClick = { notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }, modifier = Modifier.fillMaxWidth()) {
                    Text("Izinkan notifikasi")
                }
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            runCatching {
                                context.startActivity(
                                    Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                                        data = android.net.Uri.parse("package:${context.packageName}")
                                    }
                                )
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Izinkan alarm presisi") }
            }

            SectionTitle("Data")
            HarianCard {
                Button(onClick = { exportLauncher.launch("harian-backup.json") }, modifier = Modifier.fillMaxWidth()) {
                    Text("Backup data (JSON)")
                }
                Spacer(Modifier.height(8.dp))
                Button(onClick = { importLauncher.launch(arrayOf("application/json")) }, modifier = Modifier.fillMaxWidth()) {
                    Text("Restore data")
                }
                Spacer(Modifier.height(8.dp))
                Button(onClick = { confirmWipe = true }, modifier = Modifier.fillMaxWidth()) {
                    Text("Hapus semua data lokal")
                }
            }

            SectionTitle("Tentang")
            HarianCard {
                Text("HARIAN", style = MaterialTheme.typography.titleMedium)
                Text("Your Life, Organized.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                Text("Versi $versionName", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("Aplikasi all-in-one offline-first: kegiatan, alarm, jadwal sholat, musik, keuangan, dan catatan.", style = MaterialTheme.typography.bodySmall)
                Text("Jadwal sholat: API Aladhan (aladhan.com) dengan cache lokal.", style = MaterialTheme.typography.bodySmall)
            }
            Spacer(Modifier.height(16.dp))
        }
    }

    if (confirmWipe) {
        AlertDialog(
            onDismissRequest = { confirmWipe = false },
            title = { Text("Hapus semua data?") },
            text = { Text("Tindakan ini menghapus permanen seluruh kegiatan, transaksi, catatan, alarm, dan playlist dari perangkat. Tidak dapat dibatalkan.") },
            confirmButton = {
                Button(onClick = { viewModel.wipe(); confirmWipe = false }) { Text("Hapus") }
            },
            dismissButton = { TextButton(onClick = { confirmWipe = false }) { Text("Batal") } }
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
