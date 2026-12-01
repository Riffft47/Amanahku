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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.harian.app.core.util.Formatters
import com.harian.app.ui.components.AccentCard
import com.harian.app.ui.components.AvatarBubble
import com.harian.app.ui.components.HarianCard
import com.harian.app.ui.components.SectionHeader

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

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Spacer(Modifier.height(8.dp))

        // Header
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    Formatters.greeting(now.hour) + ",",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(state.userName, style = MaterialTheme.typography.headlineLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            IconButton(onClick = onOpenPrayer) {
                Icon(
                    Icons.Filled.NotificationsNone,
                    contentDescription = "Notifikasi",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            AvatarBubble(text = state.userName, size = 40.dp)
        }

        // Jam + tanggal
        AccentCard {
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    Formatters.time(now.hour, now.minute, state.is24Hour),
                    style = MaterialTheme.typography.displayLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    Formatters.date(now.toLocalDate().toEpochDay()),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 10.dp)
                )
            }
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MiniPill(
                    text = state.todayActivities.count { it.done }.toString() + "/" +
                        state.todayActivities.size.toString() + " kegiatan",
                    onClick = onOpenActivity
                )
                MiniPill(text = if (state.is24Hour) "24 jam" else "12 jam", onClick = onOpenPrayer)
            }
        }

        // Jadwal sholat
        SectionHeader(
            title = "Jadwal Sholat",
            subtitle = state.prayerLocation.ifBlank { "Atur lokasi di halaman jadwal sholat" },
            actionLabel = "Buka",
            onAction = onOpenPrayer
        )
        HarianCard {
            val cache = state.prayerCache
            val next = viewModel.nextPrayer()
            if (cache == null) {
                Text(
                    "Jadwal belum tersedia. Muat sekali saat online agar tetap bisa dilihat offline.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                if (next != null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Berikutnya", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("${next.first} · ${next.second}", style = MaterialTheme.typography.headlineMedium)
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f))
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Text(
                                Formatters.countdown(next.third),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                }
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
                            Spacer(Modifier.height(2.dp))
                            Text(time, style = MaterialTheme.typography.titleSmall)
                        }
                    }
                }
            }
        }

        // Kegiatan berikutnya
        SectionHeader(title = "Kegiatan", subtitle = "Tetap teratur hari ini", actionLabel = "Semua", onAction = onOpenActivity)
        HarianCard {
            val next = state.nextActivity
            if (next == null) {
                Text(
                    "Belum ada kegiatan. Tambahkan jadwal dan aktifkan pengingat agar tidak terlewat.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Filled.TaskAlt, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(next.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            "${Formatters.dateShort(next.dateEpochDay)} · ${Formatters.timeFromMinutes(next.startMinute, state.is24Hour)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        if (next.done) "Selesai" else "Aktif",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (next.done) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.primary
                    )
                }
                if (next.reminderMinutesBefore >= 0) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        "Pengingat aktif ${next.reminderMinutesBefore} menit sebelum jadwal",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        // Keuangan
        SectionHeader(title = "Keuangan", subtitle = "Ringkasan bulan ini", actionLabel = "Kelola", onAction = onOpenFinance)
        HarianCard {
            Text("Total saldo", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(Formatters.rupiah(state.totalBalance), style = MaterialTheme.typography.headlineMedium)
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                com.harian.app.ui.components.StatTile(
                    label = "Pemasukan",
                    value = Formatters.rupiah(state.incomeThisMonth),
                    valueColor = com.harian.app.core.theme.Positive
                )
                com.harian.app.ui.components.StatTile(
                    label = "Pengeluaran",
                    value = Formatters.rupiah(state.expenseThisMonth),
                    valueColor = com.harian.app.core.theme.Negative
                )
            }
            Spacer(Modifier.height(14.dp))
            MiniBarChart(state.last7Days)
        }

        // Tabungan
        SectionHeader(title = "Tabungan", subtitle = "Target yang sedang berjalan", actionLabel = "Detail", onAction = onOpenFinance)
        HarianCard {
            val goal = state.topGoal
            if (goal == null) {
                Text(
                    "Belum ada target tabungan. Buka Keuangan → Tabungan untuk membuat target.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Text(goal.name, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(4.dp))
                Text(
                    "${Formatters.rupiah(goal.current)} dari ${Formatters.rupiah(goal.target)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))
                val progress = if (goal.target > 0) (goal.current.toFloat() / goal.target).coerceIn(0f, 1f) else 0f
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier.fillMaxWidth().height(8.dp),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                )
                Spacer(Modifier.height(6.dp))
                Text("${(progress * 100).toInt()}% tercapai", style = MaterialTheme.typography.labelSmall)
            }
        }

        // Aksi cepat
        SectionHeader(title = "Aksi cepat")
        HarianCard(contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp, vertical = 14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                QuickAction("Catatan", Icons.Filled.EditNote, onOpenNotes)
                QuickAction("Kegiatan", Icons.Filled.TaskAlt, onOpenActivity)
                QuickAction("Transaksi", Icons.Filled.Payments, onOpenFinance)
                QuickAction("Musik", Icons.Filled.MusicNote, onOpenMusic)
                QuickAction("Alarm", Icons.Filled.Alarm, onOpenAlarm)
            }
        }
        Spacer(Modifier.height(10.dp))
    }
}

@Composable
private fun MiniPill(text: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp)
    ) {
        Text(text, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun QuickAction(label: String, icon: ImageVector, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(50.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.10f))
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = label, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(21.dp))
        }
        Spacer(Modifier.height(6.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun MiniBarChart(data: List<Pair<Long, Long>>) {
    val max = (data.maxOfOrNull { maxOf(it.first, it.second) } ?: 1L).toFloat().coerceAtLeast(1f)
    Canvas(modifier = Modifier.fillMaxWidth().height(56.dp)) {
        val slot = size.width / (data.size * 2 + 1)
        data.forEachIndexed { index, (income, expense) ->
            val incomeH = (income.toFloat() / max) * size.height * 0.9f
            val expenseH = (expense.toFloat() / max) * size.height * 0.9f
            val x = slot * (index * 2 + 1)
            drawRoundRect(
                color = com.harian.app.core.theme.Positive.copy(alpha = 0.85f),
                topLeft = Offset(x, size.height - incomeH),
                size = Size(slot * 0.75f, incomeH),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(slot * 0.35f)
            )
            drawRoundRect(
                color = com.harian.app.core.theme.Negative.copy(alpha = 0.75f),
                topLeft = Offset(x + slot * 0.85f, size.height - expenseH),
                size = Size(slot * 0.75f, expenseH),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(slot * 0.35f)
            )
        }
    }
    Spacer(Modifier.height(6.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        LegendDot(com.harian.app.core.theme.Positive, "Pemasukan")
        LegendDot(com.harian.app.core.theme.Negative, "Pengeluaran")
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(color))
        Spacer(Modifier.width(5.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
