package com.harian.app.presentation.prayer

import android.Manifest
import android.content.pm.PackageManager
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
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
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
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import android.content.Context
import android.location.LocationManager
import com.harian.app.core.util.Formatters
import com.harian.app.data.prayer.PrayerApi
import com.harian.app.ui.components.HarianCard
import com.harian.app.ui.components.SectionTitle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrayerScreen(onBack: () -> Unit, viewModel: PrayerViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsState()
    val context = LocalContext.current
    var showSettings by remember { mutableStateOf(false) }

    fun requestLocation() {
        try {
            val manager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
            val providers = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)
            val location = providers.firstNotNullOfOrNull { manager.getLastKnownLocation(it) }
            if (location != null) {
                viewModel.setLocation(location.latitude, location.longitude)
            }
        } catch (_: SecurityException) {
            // Izin ditolak.
        }
    }

    val locationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        if (result.values.any { it }) requestLocation()
    }

    Scaffold { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali") }
                Text("Jadwal Sholat", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.weight(1f))
                IconButton(onClick = { viewModel.refresh() }) { Icon(Icons.Filled.Refresh, contentDescription = "Refresh") }
            }
            if (state.loading) CircularProgressIndicator()

            val cache = state.today
            if (cache == null) {
                HarianCard {
                    Text("Jadwal belum tersedia. Periksa koneksi lalu tekan refresh, atau gunakan lokasi manual di pengaturan.", style = MaterialTheme.typography.bodyMedium)
                }
            } else {
                val next = PrayerApi.nextPrayer(cache, state.now)
                HarianCard(title = "Berikutnya") {
                    if (next != null) {
                        Text("${next.first} · ${next.second}", style = MaterialTheme.typography.headlineMedium)
                        Text("Countdown: ${Formatters.countdown(next.third)}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    val loc = if (state.settings.latitude != null) "Koordinat GPS" else "${state.settings.city}, ${state.settings.country}"
                    Text(loc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("Sumber: API Aladhan · Metode: ${PrayerApi.METHODS[state.settings.method] ?: state.settings.method}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                HarianCard(title = "Jadwal hari ini") {
                    PrayerApi.timesOf(cache).forEach { (name, time) ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(name, style = MaterialTheme.typography.bodyLarge)
                            Text(time, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = {
                    if (ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
                        requestLocation()
                    } else {
                        locationLauncher.launch(arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION))
                    }
                }) { Text("Deteksi lokasi") }
                Button(onClick = { showSettings = true }) { Text("Pengaturan") }
            }

            SectionTitle("Kalender jadwal (cache)")
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                state.history.forEach { item ->
                    HarianCard {
                        Text(Formatters.dateShort(item.dateEpochDay), style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Subuh ${item.fajr} · Dzuhur ${item.dhuhr} · Ashar ${item.asr} · Maghrib ${item.maghrib} · Isya ${item.isha}",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        }
    }

    if (showSettings) {
        PrayerSettingsDialog(
            initial = state.settings,
            onDismiss = { showSettings = false },
            onSave = { viewModel.updateSettings(it); showSettings = false }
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
private fun PrayerSettingsDialog(
    initial: com.harian.app.data.local.entity.PrayerSettingsEntity,
    onDismiss: () -> Unit,
    onSave: (com.harian.app.data.local.entity.PrayerSettingsEntity) -> Unit
) {
    var method by remember { mutableStateOf(initial.method) }
    var city by remember { mutableStateOf(initial.city) }
    var country by remember { mutableStateOf(initial.country) }
    var notif by remember { mutableStateOf(initial.notificationsEnabled) }
    var adzan by remember { mutableStateOf(initial.adzanEnabled) }
    var silent by remember { mutableStateOf(initial.silentMode) }
    var volume by remember { mutableStateOf(initial.volume) }
    var expanded by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Pengaturan Sholat") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = !expanded }) {
                    OutlinedTextField(
                        value = PrayerApi.METHODS[method] ?: method.toString(),
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Metode perhitungan") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                        modifier = Modifier.menuAnchor().fillMaxWidth()
                    )
                    ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                        PrayerApi.METHODS.forEach { (code, name) ->
                            androidx.compose.material3.DropdownMenuItem(
                                text = { Text(name) },
                                onClick = { method = code; expanded = false }
                            )
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = city, onValueChange = { city = it }, label = { Text("Kota (manual)") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = country, onValueChange = { country = it }, label = { Text("Negara (manual)") }, modifier = Modifier.fillMaxWidth())
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Notifikasi setiap waktu", modifier = Modifier.weight(1f))
                    Switch(checked = notif, onCheckedChange = { notif = it })
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Suara adzan", modifier = Modifier.weight(1f))
                    Switch(checked = adzan, onCheckedChange = { adzan = it })
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Mode tanpa suara", modifier = Modifier.weight(1f))
                    Switch(checked = silent, onCheckedChange = { silent = it })
                }
                Text("Volume: ${(volume * 100).toInt()}%")
                Slider(value = volume, onValueChange = { volume = it })
            }
        },
        confirmButton = {
            Button(onClick = {
                onSave(initial.copy(method = method, city = city, country = country, notificationsEnabled = notif, adzanEnabled = adzan, silentMode = silent, volume = volume))
            }) { Text("Simpan") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } }
    )
}
