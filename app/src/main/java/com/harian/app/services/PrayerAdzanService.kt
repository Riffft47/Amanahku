package com.harian.app.services

import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.harian.app.MainActivity
import com.harian.app.R
import com.harian.app.core.notification.NotificationHelper
import com.harian.app.data.local.AppDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Memutar suara azan saat masuk waktu sholat.
 * Berjalan sebagai foreground service (media playback) dengan audio focus,
 * sehingga suara tetap berbunyi walau layar mati, dan bisa dihentikan dari notifikasi.
 */
class PrayerAdzanService : Service() {

    companion object {
        const val ACTION_START = "com.harian.app.ADZAN_START"
        const val ACTION_STOP = "com.harian.app.ADZAN_STOP"
        const val EXTRA_URI = "azan_uri"
        const val EXTRA_PRAYER = "azan_prayer"
        const val EXTRA_SECONDS = "azan_seconds"
        private const val NOTIF_ID = 3500

        fun start(context: Context, prayer: String, uri: String?, seconds: Int) {
            val intent = Intent(context, PrayerAdzanService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_PRAYER, prayer)
                putExtra(EXTRA_URI, uri)
                putExtra(EXTRA_SECONDS, seconds.coerceIn(15, 300))
            }
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(intent)
                } else {
                    context.startService(intent)
                }
            } catch (_: Exception) {
                // Pembatasan background start; notifikasi adzan tetap tampil.
            }
        }

        fun stop(context: Context) {
            context.startService(Intent(context, PrayerAdzanService::class.java).apply { action = ACTION_STOP })
        }
    }

    private var player: MediaPlayer? = null
    private var audioManager: AudioManager? = null
    private var focusRequest: AudioFocusRequest? = null
    private var stopJob: Job? = null
    private val scope = CoroutineScope(Dispatchers.Main)

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopSelfSafely()
                return START_NOT_STICKY
            }
            else -> {
                val prayer = intent?.getStringExtra(EXTRA_PRAYER) ?: "Sholat"
                val uri = intent?.getStringExtra(EXTRA_URI)
                val seconds = intent?.getIntExtra(EXTRA_SECONDS, 120) ?: 120
                startForeground(NOTIF_ID, buildNotification(prayer))
                playAzan(prayer, uri, seconds)
            }
        }
        return START_NOT_STICKY
    }

    private fun buildNotification(prayer: String): Notification {
        val openIntent = PendingIntent.getActivity(
            this, 0,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra("target_route", "prayer")
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val stopIntent = PendingIntent.getService(
            this, 1,
            Intent(this, PrayerAdzanService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, NotificationHelper.CHANNEL_SILENT)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("Waktu $prayer")
            .setContentText("Suara azan sedang diputar. Ketuk untuk membuka jadwal sholat.")
            .setContentIntent(openIntent)
            .addAction(0, "Hentikan azan", stopIntent)
            .setOngoing(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    private fun playAzan(prayer: String, uri: String?, seconds: Int) {
        stopPlayback()
        try {
            audioManager = getSystemService(AUDIO_SERVICE) as AudioManager
            val soundUri = uri?.let { android.net.Uri.parse(it) }
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)

            val attrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                .build()

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                focusRequest = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
                    .setAudioAttributes(attrs)
                    .setOnAudioFocusChangeListener { }
                    .build()
                focusRequest = focusRequest?.also { audioManager?.requestAudioFocus(it) }
            }

            player = MediaPlayer().apply {
                setAudioAttributes(attrs)
                setDataSource(this@PrayerAdzanService, soundUri)
                isLooping = true
                prepare()
                start()
            }

            // Hentikan otomatis setelah durasi azan selesai.
            stopJob = scope.launch {
                delay(seconds * 1000L)
                stopSelfSafely()
            }
        } catch (_: Exception) {
            // Perangkat tanpa nada default atau URI tidak valid.
            stopSelfSafely()
        }
    }

    private fun stopPlayback() {
        stopJob?.cancel()
        stopJob = null
        try {
            player?.stop()
        } catch (_: Exception) {
        } finally {
            player?.release()
            player = null
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            focusRequest?.let { audioManager?.abandonAudioFocusRequest(it) }
        }
        focusRequest = null
    }

    private fun stopSelfSafely() {
        stopPlayback()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            stopForeground(STOP_FOREGROUND_REMOVE)
        } else {
            @Suppress("DEPRECATION")
            stopForeground(true)
        }
        stopSelf()
    }

    override fun onDestroy() {
        stopPlayback()
        super.onDestroy()
    }
}
