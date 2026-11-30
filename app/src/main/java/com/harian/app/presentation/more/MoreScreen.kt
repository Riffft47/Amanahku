package com.harian.app.presentation.more

import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Mosque
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.harian.app.ui.components.HarianCard
import com.harian.app.ui.components.SectionTitle

@Composable
fun MoreScreen(
    onOpenAlarm: () -> Unit,
    onOpenPrayer: () -> Unit,
    onOpenNotes: () -> Unit,
    onOpenSettings: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text("Lainnya", style = MaterialTheme.typography.headlineMedium)
        Text(
            "Alat bantu harian lainnya dalam HARIAN.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(4.dp))
        SectionTitle("Menu")
        MoreItem("Alarm", "Alarm presisi dengan snooze dan pengulangan", Icons.Filled.Alarm, onOpenAlarm)
        MoreItem("Jadwal Sholat", "Jadwal lima waktu, countdown, dan pengingat", Icons.Filled.Mosque, onOpenPrayer)
        MoreItem("Catatan", "Catatan dengan autosave dan kategori", Icons.Filled.EditNote, onOpenNotes)
        MoreItem("Pengaturan", "Tema, profil, backup, dan restore", Icons.Filled.Settings, onOpenSettings)
        Spacer(Modifier.height(8.dp))
        HarianCard {
            Text("HARIAN · Your Life, Organized.", style = MaterialTheme.typography.titleSmall)
            Text(
                "Semua data tersimpan lokal di perangkat. Tidak ada data yang dikirim ke server tanpa persetujuanmu.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun MoreItem(title: String, subtitle: String, icon: ImageVector, onClick: () -> Unit) {
    HarianCard(modifier = Modifier.clickable(onClick = onClick)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.padding(horizontal = 8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
