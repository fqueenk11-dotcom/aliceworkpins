package com.example.pinboard

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat

object Notifier {
    private const val CHANNEL = "reminders"

    fun show(c: Context) {
        val all = Store.notes(c).filter { it.enabled && it.text.isNotBlank() }
        if (all.isEmpty()) return
        if (!NotificationManagerCompat.from(c).areNotificationsEnabled()) return

        val idx = Store.index(c) % all.size
        Store.setIndex(c, idx + 1)
        val size = Store.boardSize(c)
        // текущая заметка первая, дальше по кругу
        val window = List(minOf(size, all.size)) { all[(idx + it) % all.size] }
        val cur = window.first()

        val nm = c.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL, "Напоминания", NotificationManager.IMPORTANCE_DEFAULT).apply {
                setSound(null, null)
                enableVibration(true)
            }
        )

        val open = PendingIntent.getActivity(
            c, 0, Intent(c, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val bmp = BoardRenderer.render(window, size)
        val n = NotificationCompat.Builder(c, CHANNEL)
            .setSmallIcon(R.drawable.ic_pin)
            .setContentTitle("Заметка")
            .setContentText(cur.text)
            .setStyle(NotificationCompat.BigPictureStyle().bigPicture(bmp).setSummaryText(cur.text))
            .setContentIntent(open)
            .setAutoCancel(true)
            .setColor(Store.accent(c))
            .build()
        nm.notify(1, n)
        play(c)
    }

    fun play(c: Context) {
        try {
            val s = Store.sound(c)
            val uri = if (s.isEmpty()) RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            else Uri.parse(s)
            val r = RingtoneManager.getRingtone(c, uri) ?: return
            if (Build.VERSION.SDK_INT >= 28) {
                r.audioAttributes = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_NOTIFICATION).build()
            } else {
                @Suppress("DEPRECATION")
                r.streamType = AudioManager.STREAM_NOTIFICATION
            }
            r.play()
        } catch (_: Exception) {
        }
    }

    fun presets(c: Context): List<Pair<String, String>> {
        val out = mutableListOf("По умолчанию" to "")
        try {
            val rm = RingtoneManager(c)
            rm.setType(RingtoneManager.TYPE_NOTIFICATION)
            val cur = rm.cursor
            while (cur.moveToNext() && out.size < 13) {
                out += cur.getString(RingtoneManager.TITLE_COLUMN_INDEX) to
                        rm.getRingtoneUri(cur.position).toString()
            }
        } catch (_: Exception) {
        }
        return out
    }
}
