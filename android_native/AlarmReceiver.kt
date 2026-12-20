package et.mezmur.alarm

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import androidx.core.app.NotificationCompat

/**
 * ሰዓቱ ሲደርስ ስልኩ ተቆልፎም ቢሆን የሚነቃ BroadcastReceiver።
 * - WakeLock ይይዛል (ለ10 ሰከንድ)
 * - የበዓሉን እና የመዝሙሩን ማስታወቂያ ያሳያል
 * - በMediaPlayer መዝሙሩን ከዝቅተኛ ድምፅ ቀስ ብሎ ከፍ እያለ (Fade-in) ያጫውታል
 */
class AlarmReceiver : BroadcastReceiver() {

    companion object {
        const val CHANNEL_ID = "mezmur_alarm_channel"
        const val NOTIFICATION_ID = 1001
        const val ACTION_STOP = "et.mezmur.alarm.ACTION_STOP"
        private var mediaPlayer: MediaPlayer? = null
        private var fadeHandler: Handler? = null
        private var fadeRunnable: Runnable? = null

        fun stopPlayback() {
            try {
                fadeRunnable?.let { fadeHandler?.removeCallbacks(it) }
                fadeRunnable = null
                fadeHandler = null
                mediaPlayer?.stop()
                mediaPlayer?.release()
            } catch (_: Exception) {}
            mediaPlayer = null
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == ACTION_STOP) {
            stopPlayback()
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.cancel(NOTIFICATION_ID)
            return
        }

        val feastTitle = intent.getStringExtra("feastTitle") ?: "የዕለቱ በዓል"
        val mezmurTitle = intent.getStringExtra("mezmurTitle") ?: "የመዝሙር አላርም"
        val verseText = intent.getStringExtra("verseText") ?: ""
        val audioUriStr = intent.getStringExtra("audioUri")

        val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
        val wakeLock = pm.newWakeLock(
            PowerManager.PARTIAL_WAKE_LOCK,
            "MezmurAlarm::WakeLock"
        )
        wakeLock.acquire(10_000L)

        showAlarmNotification(context, feastTitle, mezmurTitle, verseText)
        playAlarmAudioWithFadeIn(context, audioUriStr)
    }

    private fun showAlarmNotification(
        context: Context,
        feastTitle: String,
        mezmurTitle: String,
        verseText: String
    ) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "የመዝሙር አላርም",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "በየቀኑ በኢትዮጵያ አቆጣጠር መዝሙር የሚቀሰቅስ አላርም"
                setBypassDnd(true)
            }
            nm.createNotificationChannel(channel)
        }

        val stopIntent = Intent(context, AlarmReceiver::class.java).apply { action = ACTION_STOP }
        val stopPending = PendingIntent.getBroadcast(
            context,
            999,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val body = if (verseText.isNotBlank()) "$mezmurTitle\n$verseText" else mezmurTitle

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle("🕊️ $feastTitle")
            .setContentText(mezmurTitle)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setAutoCancel(false)
            .setOngoing(true)
            .addAction(android.R.drawable.ic_media_pause, "አጥፋ", stopPending)
            .build()

        nm.notify(NOTIFICATION_ID, notification)
    }

    private fun playAlarmAudioWithFadeIn(context: Context, audioUriStr: String?) {
        stopPlayback()
        try {
            val uri: Uri = if (!audioUriStr.isNullOrBlank()) {
                Uri.parse(audioUriStr)
            } else {
                RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                    ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
            }

            mediaPlayer = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                setDataSource(context, uri)
                isLooping = true
                prepare()
                setVolume(0.05f, 0.05f)
                start()
            }

            startVolumeFadeIn()
        } catch (_: Exception) {
            try {
                val fallback = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                mediaPlayer = MediaPlayer.create(context, fallback)?.apply {
                    isLooping = true
                    setVolume(0.05f, 0.05f)
                    start()
                }
                startVolumeFadeIn()
            } catch (_: Exception) {}
        }
    }

    // በ15 ሰከንድ ውስጥ ድምፁን ከ 5% እስከ 100% ቀስ ብሎ ከፍ ያደርጋል
    private fun startVolumeFadeIn() {
        var volume = 0.05f
        val step = 0.05f
        val intervalMs = 750L
        fadeHandler = Handler(Looper.getMainLooper())
        fadeRunnable = object : Runnable {
            override fun run() {
                val mp = mediaPlayer ?: return
                volume = (volume + step).coerceAtMost(1.0f)
                try {
                    mp.setVolume(volume, volume)
                } catch (_: Exception) { return }
                if (volume < 1.0f) {
                    fadeHandler?.postDelayed(this, intervalMs)
                }
            }
        }
        fadeHandler?.postDelayed(fadeRunnable!!, intervalMs)
    }
}
