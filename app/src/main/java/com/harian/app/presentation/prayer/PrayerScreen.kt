package com.harian.app.presentation.prayer

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.LocationManager
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import com.harian.app.core.theme.Positive
import com.harian.app.core.util.Formatters
import com.harian.app.data.local.entity.PrayerSettingsEntity
import com.harian.app.data.prayer.PrayerApi
import com.harian.app.ui.components.AccentCard
import com.harian.app.ui.components.HarianCard
import com.harian.app.ui.components.HarianTopBar
import com.harian.app.ui.components.SectionHeader

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrayerScreen(onBack: () -> Unit, viewModel: PrayerViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsState()
    val context = LocalContext.current
    var showSettings by remember { mutableStateOf(false) }

    fun readLocation() {
        try {
            val manager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
            val providers = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)
            val location = providers.firstNotNullOfOrNull { manager.getLastKnownLocation(it) }
            if (location != null) viewModel.setLocation(location.latitude, location.longitude)
        } catch (_: SecurityException) {
            // Izin lokasi ditolak.
        }
    }

    val locationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result -> if (result.values.any { it }) readLocation() }

    fun requestLocation() {
        val granted = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) readLocation()
        else locationLauncher.launch(
            arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION)
        )
    }

    Scaffold(containerColor = MaterialTheme.colorScheme.background) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            HarianTopBar(
                title = "Jadwal Sholat",
                subtitle = if (state.settings.latitude != null) "Lokasi GPS" else "${state.settings.city}, ${state.settings.country}",
                onBack = onBack,
                actions = {
                    IconButton(onClick = { viewModel.refresh() }) {
                        Icon(Icons.Filled.Refresh, contentDescription = "Muat ulang")
                    }
                    IconButton(onClick = { showSettings = true }) {
                        Icon(Icons.Filled.Settings, contentDescription = "Pengaturan sholat")
                    }
                }
            )

            if (state.loading) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(8.dp))
                    Text("Memuat jadwal…", style = MaterialTheme.typography.bodySmall)
                }
            }

            val cache = state.today
            if (cache == null) {
                HarianCard {
                    Text(
                        "Jadwal belum tersedia. Sambungkan internet lalu tekan muat ulang — atau atur kota manual pada pengaturan.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                val next = PrayerApi.nextPrayer(cache, state.now)
                AccentCard {
                    if (next != null) {
                        Text("Berikutnya", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(next.first, style = MaterialTheme.typography.headlineLarge)
                            Spacer(Modifier.width(8.dp))
                            Text(next.second, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                        }
                        Spacer(Modifier.height(10.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f))
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Text(
                                "− " + Formatters.countdown(next.third),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Text(
                        "Metode: ${PrayerApi.METHODS[state.settings.method] ?: state.settings.method} · Sumber: API Aladhan",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (state.settings.adzanEnabled && !state.settings.silentMode) {
                        Spacer(Modifier.height(6.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.VolumeUp, contentDescription = null, tint = Positive, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Azan otomatis aktif saat masuk waktu", style = MaterialTheme.typography.labelSmall, color = Positive)
                        }
                    }
                }

                SectionHeader(title = "Hari ini", subtitle = Formatters.date(cache.dateEpochDay))
                HarianCard(contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = 8.dp, horizontal = 16.dp)) {
                    val nextName = next?.first
                    listOf(
                        "Subuh" to cache.fajr,
                        "Dzuhur" to cache.dhuhr,
                        "Ashar" to cache.asr,
                        "Maghrib" to cache.maghrib,
                        "Isya" to cache.isha
                    ).forEach { (name, time) ->
                        val isNext = name == nextName
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (isNext) MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                if (isNext) {
                                    Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.primary)
                                } else {
                                    Box(
                                        modifier = Modifier.size(6.dp).clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f))
                                    )
                                }
                            }
                            Spacer(Modifier.width(12.dp))
                            Text(
                                name,
                                style = MaterialTheme.typography.bodyLarge,
                                color = if (isNext) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                time,
                                style = MaterialTheme.typography.titleMedium,
                                color = if (isNext) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                Spacer(Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = { requestLocation() }, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Filled.LocationOn, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Lokasi GPS")
                    }
                    Button(onClick = { showSettings = true }, modifier = Modifier.weight(1f)) {
                        Text("Pengaturan azan")
                    }
                }

                SectionHeader(title = "Kalender jadwal", subtitle = "Tersimpan offline (cache)")
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    state.history.forEach { item ->
                        HarianCard(contentPadding = androidx.compose.foundation.layout.PaddingValues(14.dp)) {
                            Text(Formatters.dateShort(item.dateEpochDay), style = MaterialTheme.typography.titleSmall)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "Subuh ${item.fajr} · Dzuhur ${item.dhuhr} · Ashar ${item.asr} · Maghrib ${item.maghrib} · Isya ${item.isha}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Spacer(Modifier.height(20.dp))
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
    initial: PrayerSettingsEntity,
    onDismiss: () -> Unit,
    onSave: (PrayerSettingsEntity) -> Unit
) {
    var method by remember { mutableStateOf(initial.method) }
    var city by remember { mutableStateOf(initial.city) }
    var country by remember { mutableStateOf(initial.country) }
    var notif by remember { mutableStateOf(initial.notificationsEnabled) }
    var adzan by remember { mutableStateOf(initial.adzanEnabled) }
    var silent by remember { mutableStateOf(initial.silentMode) }
    var volume by remember { mutableStateOf(initial.volume) }
    var azanUri by remember { mutableStateOf(initial.azanSoundUri) }
    var duration by remember { mutableStateOf(initial.azanDurationSeconds) }
    var expanded by remember { mutableStateOf(false) }

    val context = LocalContext.current
    var preview by remember { mutableStateOf<MediaPlayer?>(null) }

    DisposableEffect(Unit) {
        onDispose {
            runCatching { preview?.release() }
        }
    }

    fun stopPreview() {
        runCatching { preview?.stop() }
        runCatching { preview?.release() }
        preview = null
    }

    fun playPreview() {
        stopPreview()
        runCatching {
            val uri = azanUri?.let { android.net.Uri.parse(it) }
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            preview = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                setDataSource(context, uri)
                setVolume(volume, volume)
                prepare()
                start()
            }
        }
    }

    val ringtoneLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == android.app.Activity.RESULT_OK) {
            result.data?.getStringExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI)?.let { azanUri = it }
        }
    }

    AlertDialog(
        onDismissRequest = { stopPreview(); onDismiss() },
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
                        modifier = Modifier.menuAnchor().fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    )
                    ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                        PrayerApi.METHODS.forEach { (code, name) ->
                            DropdownMenuItem(text = { Text(name) }, onClick = { method = code; expanded = false })
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = city, onValueChange = { city = it },
                    label = { Text("Kota (manual)") },
                    modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)
                )
                OutlinedTextField(
                    value = country, onValueChange = { country = it },
                    label = { Text("Negara (manual)") },
                    modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)
                )
                Spacer(Modifier.height(12.dp))
                Text("Pengingat", style = MaterialTheme.typography.labelLarge)
                ToggleRow("Notifikasi tiap waktu sholat", notif) { notif = it }
                ToggleRow("Putar suara azan", adzan) { adzan = it }
                ToggleRow("Mode tanpa suara", silent) { silent = it }

                Spacer(Modifier.height(8.dp))
                Text("Nada azan", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            ringtoneLauncher.launch(
                                Intent(RingtoneManager.ACTION_RINGTONE_PICKER).apply {
                                    putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_ALARM)
                                    putExtra(RingtoneManager.EXTRA_RINGTONE_TITLE, "Pilih nada azan")
                                    putExtra(
                                        RingtoneManager.EXTRA_RINGTONE_EXISTING_URI,
                                        azanUri?.let { android.net.Uri.parse(it) }
                                    )
                                }
                            )
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(if (azanUri == null) "Nada bawaan" else "Nada dipilih", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    OutlinedButton(onClick = { playPreview() }) { Text("Dengar") }
                }
                Spacer(Modifier.height(8.dp))
                Text("Volume azan: ${(volume * 100).toInt()}%", style = MaterialTheme.typography.labelMedium)
                Slider(value = volume, onValueChange = { volume = it })
                Text("Durasi azan: $duration detik", style = MaterialTheme.typography.labelMedium)
                Slider(
                    value = duration.toFloat(),
                    onValueChange = { duration = it.toInt() },
                    valueRange = 30f..300f,
                    steps = 8
                )
            }
        },
        confirmButton = {
            Button(onClick = {
                stopPreview()
                onSave(
                    initial.copy(
                        method = method,
                        city = city,
                        country = country,
                        notificationsEnabled = notif,
                        adzanEnabled = adzan,
                        silentMode = silent,
                        volume = volume,
                        azanSoundUri = azanUri,
                        azanDurationSeconds = duration
                    )
                )
            }) { Text("Simpan") }
        },
        dismissButton = { TextButton(onClick = { stopPreview(); onDismiss() }) { Text("Batal") } }
    )
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
