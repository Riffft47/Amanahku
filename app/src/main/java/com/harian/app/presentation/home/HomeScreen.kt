package com.harian.app.presentation.home

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.harian.app.core.util.Formatters
import com.harian.app.ui.components.HarianCard
import com.harian.app.ui.components.SectionTitle

@Composable
fun HomeScreen(
    onOpenActivity: () -> Unit,
    onOpenFinance: () -> Unit,
    onOpenMusic: () -> Unit,
    onOpenAlarm: () -> Unit,
    onOpenPrayer: () -> Unit,
    onOpenNotes: () -> Unit,
    viewModel: HomeViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsState()
    val now = state.now
    val greeting = Formatters.greeting(now.hour)

    Column(
        modifier = Modifier.fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(greeting, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(state.userName, style = MaterialTheme.typography.headlineMedium)
                Text(Formatters.date(now.toLocalDate().toEpochDay()), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onOpenPrayer) {
                    Icon(Icons.Filled.Notifications, contentDescription = "Notifikasi")
                }
                Box(
                    modifier = Modifier.size(40.dp).clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        state.userName.take(1).uppercase(),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                }
                Spacer(Modifier.width(8.dp))
            }
        }

        HarianCard {
            Text(
                Formatters.time(now.hour, now.minute, state.is24Hour),
                style = MaterialTheme.typography.displayMedium,
                color = MaterialTheme.colorScheme.primary
            )
            Text(Formatters.date(now.toLocalDate().toEpochDay()), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        SectionTitle("Kegiatan berikutnya")
        HarianCard {
            val next = state.nextActivity
            if (next == null) {
                Text("Tidak ada kegiatan mendatang.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                Text(next.title, style = MaterialTheme.typography.titleMedium)
                Text(
                    "${Formatters.dateShort(next.dateEpochDay)} · ${Formatters.timeFromMinutes(next.startMinute, state.is24Hour)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(if (next.done) "Selesai" else "Belum selesai", style = MaterialTheme.typography.bodySmall)
            }
            Spacer(Modifier.height(8.dp))
            OutlinedButton(onClick = onOpenActivity) { Text("Lihat semua kegiatan") }
        }

        SectionTitle("Jadwal Sholat")
        HarianCard {
            val next = viewModel.nextPrayer()
            if (next == null) {
                Text("Jadwal belum tersedia. Buka halaman Jadwal Sholat untuk memuat.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                Text("Berikutnya: ${next.first} · ${next.second}", style = MaterialTheme.typography.titleMedium)
                Text("Countdown: ${Formatters.countdown(next.third)}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (state.prayerLocation.isNotBlank()) {
                    Text(state.prayerLocation, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                state.prayerCache?.let { cache ->
                    Spacer(Modifier.height(8.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        listOf(
                            "Subuh" to cache.fajr,
                            "Dzuhur" to cache.dhuhr,
                            "Ashar" to cache.asr,
                            "Maghrib" to cache.maghrib,
                            "Isya" to cache.isha
                        ).forEach { (name, time) ->
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(name, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(time, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            OutlinedButton(onClick = onOpenPrayer) { Text("Buka jadwal sholat") }
        }

        SectionTitle("Keuangan")
        HarianCard {
            Text("Total saldo", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(Formatters.rupiah(state.totalBalance), style = MaterialTheme.typography.headlineMedium)
            Text(
                "Pemasukan: ${Formatters.rupiah(state.incomeThisMonth)} · Pengeluaran: ${Formatters.rupiah(state.expenseThisMonth)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(8.dp))
            MiniBarChart(state.last7Days)
            Spacer(Modifier.height(8.dp))
            OutlinedButton(onClick = onOpenFinance) { Text("Buka keuangan") }
        }

        SectionTitle("Tabungan")
        HarianCard {
            val goal = state.topGoal
            if (goal == null) {
                Text("Belum ada target tabungan.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                Text(goal.name, style = MaterialTheme.typography.titleMedium)
                Text("${Formatters.rupiah(goal.current)} dari ${Formatters.rupiah(goal.target)}", style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(8.dp))
                val progress = if (goal.target > 0) (goal.current.toFloat() / goal.target).coerceIn(0f, 1f) else 0f
                LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth())
                Text("${(progress * 100).toInt()}%", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(Modifier.height(8.dp))
            OutlinedButton(onClick = onOpenFinance) { Text("Kelola tabungan") }
        }

        SectionTitle("Aksi cepat")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            QuickAction("Catatan", Icons.Filled.EditNote, onOpenNotes)
            QuickAction("Kegiatan", Icons.Filled.TaskAlt, onOpenActivity)
            QuickAction("Transaksi", Icons.Filled.Payments, onOpenFinance)
            QuickAction("Musik", Icons.Filled.MusicNote, onOpenMusic)
            QuickAction("Alarm", Icons.Filled.Alarm, onOpenAlarm)
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun QuickAction(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.clickable(onClick = onClick).padding(8.dp)
    ) {
        Icon(icon, contentDescription = label, tint = MaterialTheme.colorScheme.primary)
        Text(label, style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
private fun MiniBarChart(data: List<Pair<Long, Long>>) {
    val max = (data.maxOfOrNull { maxOf(it.first, it.second) } ?: 1L).toFloat().coerceAtLeast(1f)
    Canvas(modifier = Modifier.fillMaxWidth().height(64.dp)) {
        val barWidth = size.width / (data.size * 2)
        data.forEachIndexed { index, (income, expense) ->
            val incomeH = (income.toFloat() / max) * size.height
            val expenseH = (expense.toFloat() / max) * size.height
            val x1 = index * barWidth * 2
            drawRect(
                color = Color(0xFF34D399),
                topLeft = Offset(x1, size.height - incomeH),
                size = androidx.compose.ui.geometry.Size(barWidth * 0.8f, incomeH)
            )
            drawRect(
                color = Color(0xFFF87171),
                topLeft = Offset(x1 + barWidth, size.height - expenseH),
                size = androidx.compose.ui.geometry.Size(barWidth * 0.8f, expenseH)
            )
        }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        Text("Hijau: pemasukan", style = MaterialTheme.typography.labelSmall)
        Text("Merah: pengeluaran", style = MaterialTheme.typography.labelSmall)
    }
}
