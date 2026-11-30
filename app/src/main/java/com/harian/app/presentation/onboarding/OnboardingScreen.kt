package com.harian.app.presentation.onboarding

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import com.harian.app.data.prefs.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Inject

private data class Feature(val title: String, val desc: String)

private val FEATURES = listOf(
    Feature("Kegiatan Harian", "Atur jadwal, pengingat, dan checklist aktivitasmu dalam satu kalender."),
    Feature("Alarm & Sholat", "Alarm presisi dengan snooze dan jadwal sholat akurat dari API Aladhan."),
    Feature("Keuangan & Tabungan", "Catat pemasukan, pengeluaran, dan capai target tabungan dengan grafik."),
    Feature("Musik & Catatan", "Putar musik offline dari perangkat dan simpan catatan penting secara otomatis.")
)

@Composable
fun OnboardingScreen(onFinished: () -> Unit) {
    val context = LocalContext.current
    val viewModel: OnboardingViewModel = hiltViewModel()
    var notifGranted by remember { mutableStateOf(false) }
    var locationGranted by remember { mutableStateOf(false) }

    val notifLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> notifGranted = granted }

    val locationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result -> locationGranted = result.values.any { it } }

    Column(
        modifier = Modifier.fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Spacer(Modifier.height(24.dp))
        Text("Selamat datang di HARIAN", style = MaterialTheme.typography.headlineLarge)
        Text("Your Life, Organized.", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
        Text(
            "Satu aplikasi untuk kegiatan, alarm, ibadah, musik, catatan, dan keuangan. Semua data tersimpan lokal di perangkatmu.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        FEATURES.forEach { f ->
            Column {
                Text(f.title, style = MaterialTheme.typography.titleMedium)
                Text(f.desc, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Spacer(Modifier.height(8.dp))
        Text("Izin yang kami butuhkan", style = MaterialTheme.typography.titleLarge)
        Text(
            "Notifikasi: untuk pengingat kegiatan, alarm, dan jadwal sholat. Lokasi (opsional): untuk jadwal sholat yang lebih akurat. Kamu dapat melewatinya dan mengatur manual nanti.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        OutlinedButton(
            onClick = {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    notifGranted = true
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(if (notifGranted) "Notifikasi: Diizinkan" else "Izinkan Notifikasi")
        }
        OutlinedButton(
            onClick = {
                locationLauncher.launch(arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION))
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(if (locationGranted) "Lokasi: Diizinkan" else "Izinkan Lokasi (opsional)")
        }
        Spacer(Modifier.height(8.dp))
        Button(
            onClick = {
                CoroutineScope(Dispatchers.IO).launch {
                    viewModel.complete()
                }
                onFinished()
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text("Mulai") }
        Text(
            "Dengan menekan Mulai, kamu menyetujui penyimpanan data secara lokal di perangkat ini.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@dagger.hilt.android.lifecycle.HiltViewModel
class OnboardingViewModel @Inject constructor(
    private val settings: SettingsRepository
) : androidx.lifecycle.ViewModel() {
    suspend fun complete() = settings.setOnboardingDone(true)
}
