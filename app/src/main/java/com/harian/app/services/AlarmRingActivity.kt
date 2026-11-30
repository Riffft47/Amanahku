package com.harian.app.services

import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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

    private var mediaPlayer: MediaPlayer? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        @Suppress("DEPRECATION")
        window.addFlags(
            WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
                WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
        )

        val alarmId = intent.getLongExtra(AlarmScheduler.EXTRA_ALARM_ID, -1L)
        setContent {
            HarianTheme {
                AlarmRingContent(
                    alarmId = alarmId,
                    onRingtoneReady = { uri -> startAlarmSound(uri) },
                    onFinish = { stopAlarmSound(); finish() }
                )
            }
        }
    }

    private fun startAlarmSound(uri: String?) {
        stopAlarmSound()
        try {
            val audio = getSystemService(AUDIO_SERVICE) as AudioManager
            val maxVolume = audio.getStreamMaxVolume(AudioManager.STREAM_ALARM)
            audio.setStreamVolume(AudioManager.STREAM_ALARM, maxVolume, 0)

            val soundUri = uri?.let { android.net.Uri.parse(it) }
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)

            mediaPlayer = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                setDataSource(this@AlarmRingActivity, soundUri)
                isLooping = true
                prepare()
                start()
            }
        } catch (_: Exception) {
            // Perangkat tanpa nada alarm default: notifikasi tetap tampil.
        }
    }

    private fun stopAlarmSound() {
        try {
            mediaPlayer?.stop()
        } catch (_: Exception) {
        } finally {
            mediaPlayer?.release()
            mediaPlayer = null
        }
    }

    override fun onDestroy() {
        stopAlarmSound()
        super.onDestroy()
    }
}

@Composable
private fun AlarmRingContent(
    alarmId: Long,
    onRingtoneReady: (String?) -> Unit,
    onFinish: () -> Unit
) {
    var label by remember { mutableStateOf("") }
    var timeText by remember { mutableStateOf("") }
    var snoozeMinutes by remember { mutableStateOf(5) }
    val context = LocalContext.current

    LaunchedEffect(alarmId) {
        val alarm = withContext(Dispatchers.IO) {
            AppDatabase.getInstance(context).alarmDao().getById(alarmId)
        }
        if (alarm != null) {
            label = alarm.label
            timeText = "%02d:%02d".format(alarm.hour, alarm.minute)
            snoozeMinutes = alarm.snoozeMinutes
            onRingtoneReady(alarm.ringtoneUri)
        } else {
            onRingtoneReady(null)
        }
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
                CoroutineScope(Dispatchers.IO).launch {
                    val db = AppDatabase.getInstance(context)
                    val alarm = db.alarmDao().getById(alarmId)
                    if (alarm != null) {
                        if (alarm.repeatDays.isEmpty()) {
                            db.alarmDao().update(alarm.copy(enabled = false))
                            AlarmScheduler.cancel(context, alarm.id)
                        } else {
                            AlarmScheduler.schedule(context, alarm)
                        }
                    }
                }
                onFinish()
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text("Matikan") }
        Spacer(Modifier.height(8.dp))
        OutlinedButton(
            onClick = {
                AlarmScheduler.scheduleSnooze(context, alarmId, snoozeMinutes)
                onFinish()
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text("Tunda $snoozeMinutes menit") }
    }
}
