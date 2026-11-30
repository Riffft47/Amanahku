package com.harian.app.services

import android.media.RingtoneManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.harian.app.core.theme.HarianTheme
import com.harian.app.data.local.AppDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class AlarmRingActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val alarmId = intent.getLongExtra(AlarmScheduler.EXTRA_ALARM_ID, -1L)
        setContent {
            HarianTheme {
                AlarmRingContent(alarmId = alarmId, onFinish = { finish() })
            }
        }
    }
}

@Composable
private fun AlarmRingContent(alarmId: Long, onFinish: () -> Unit) {
    var label by remember { mutableStateOf("") }
    var timeText by remember { mutableStateOf("") }
    var snoozeMinutes by remember { mutableStateOf(5) }
    var loaded by remember { mutableStateOf(false) }
    val context = LocalContext.current

    LaunchedEffect(alarmId) {
        val alarm = withContext(Dispatchers.IO) {
            AppDatabase.getInstance(context).alarmDao().getById(alarmId)
        }
        if (alarm != null) {
            label = alarm.label
            timeText = "%02d:%02d".format(alarm.hour, alarm.minute)
            snoozeMinutes = alarm.snoozeMinutes
        }
        loaded = true
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("Alarm", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.height(8.dp))
        Text(timeText.ifBlank { "--:--" }, style = MaterialTheme.typography.displayLarge)
        if (label.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            Text(label, style = MaterialTheme.typography.titleLarge)
        }
        Spacer(Modifier.height(48.dp))
        Button(
            onClick = {
                // Dismiss: batalkan, jadwalkan ulang jika berulang.
                val ctx = context
                CoroutineScope(Dispatchers.IO).launch {
                    val db = AppDatabase.getInstance(ctx)
                    val alarm = db.alarmDao().getById(alarmId)
                    if (alarm != null) {
                        if (alarm.repeatDays.isEmpty()) {
                            db.alarmDao().update(alarm.copy(enabled = false))
                            AlarmScheduler.cancel(ctx, alarm.id)
                        } else {
                            AlarmScheduler.schedule(ctx, alarm)
                        }
                    }
                }
                onFinish()
            },
            modifier = Modifier.padding(vertical = 4.dp)
        ) { Text("Matikan") }
        OutlinedButton(
            onClick = {
                AlarmScheduler.scheduleSnooze(context, alarmId, snoozeMinutes)
                onFinish()
            },
            modifier = Modifier.padding(vertical = 4.dp)
        ) { Text("Tunda $snoozeMinutes menit") }
        if (!loaded) Text("Memuat…", style = MaterialTheme.typography.bodySmall)
    }
}
