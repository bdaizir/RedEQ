package com.redeq.app

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.media.audiofx.AudioEffect
import android.media.audiofx.DynamicsProcessing
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat

class EqService : Service() {

    companion object {
        const val CHANNEL_ID = "redeq_channel"
        const val NOTIFICATION_ID = 1001
        const val ACTION_APPLY = "com.redeq.app.ACTION_APPLY"
        const val ACTION_NEXT_PRESET = "com.redeq.app.ACTION_NEXT_PRESET"
        const val ACTION_TOGGLE = "com.redeq.app.ACTION_TOGGLE"
        const val ACTION_STATE_CHANGED = "com.redeq.app.ACTION_STATE_CHANGED"

        @Volatile
        var lastStatus: String = "Ожидание..."
            private set
    }

    private lateinit var storage: EqStorage
    private val processors = mutableMapOf<Int, DynamicsProcessing>()

    private val sessionReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val action = intent?.action ?: return
            val sessionId = intent.getIntExtra(AudioEffect.EXTRA_AUDIO_SESSION, -1)
            if (sessionId < 0) return

            when (action) {
                AudioEffect.ACTION_OPEN_AUDIO_EFFECT_CONTROL_SESSION -> {
                    attachSession(sessionId)
                    applyAll()
                    updateNotification()
                    notifyUiChanged()
                }
                AudioEffect.ACTION_CLOSE_AUDIO_EFFECT_CONTROL_SESSION -> {
                    detachSession(sessionId)
                    applyAll()
                    updateNotification()
                    notifyUiChanged()
                }
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        storage = EqStorage(this)
        createNotificationChannel()

        val filter = IntentFilter().apply {
            addAction(AudioEffect.ACTION_OPEN_AUDIO_EFFECT_CONTROL_SESSION)
            addAction(AudioEffect.ACTION_CLOSE_AUDIO_EFFECT_CONTROL_SESSION)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(sessionReceiver, filter, Context.RECEIVER_EXPORTED)
        } else {
            registerReceiver(sessionReceiver, filter)
        }

        // Attach to global output mix (session 0) as baseline
        attachSession(0)
        applyAll()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_NEXT_PRESET -> {
                val order = listOf(EqPresets.MUSIC, EqPresets.HYBRID, EqPresets.MOVIES)
                val currentIdx = order.indexOfFirst { it.id == storage.activePresetId }
                val next = order[(currentIdx + 1) % order.size]
                storage.applyPreset(next)
                storage.enabled = true
                applyAll()
                notifyUiChanged()
            }
            ACTION_TOGGLE -> {
                storage.enabled = !storage.enabled
                applyAll()
                notifyUiChanged()
            }
            else -> {
                applyAll()
                notifyUiChanged()
            }
        }

        ServiceCompat.startForeground(
            this,
            NOTIFICATION_ID,
            buildNotification(),
            ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
        )
        return START_STICKY
    }

    override fun onDestroy() {
        try {
            unregisterReceiver(sessionReceiver)
        } catch (_: Exception) {
        }
        releaseAll()
        lastStatus = "Остановлен"
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun attachSession(sessionId: Int) {
        if (processors.containsKey(sessionId)) return
        try {
            val config = DynamicsProcessing.Config.Builder(
                DynamicsProcessing.VARIANT_FAVOR_FREQUENCY_RESOLUTION,
                2, // stereo
                true, 10, // Pre-EQ 10 bands
                false, 0, // MBC off
                false, 0, // Post-EQ off
                true      // Limiter on (protects against clipping)
            ).build()

            val dp = DynamicsProcessing(0, sessionId, config)
            processors[sessionId] = dp
            updateStatus()
        } catch (e: Exception) {
            lastStatus = "Сессия $sessionId недоступна"
        }
    }

    private fun detachSession(sessionId: Int) {
        if (sessionId == 0) return
        processors.remove(sessionId)?.let {
            try {
                it.release()
            } catch (_: Exception) {
            }
        }
        updateStatus()
    }

    private fun applyAll() {
        val enabled = storage.enabled
        val preamp = storage.preampDb
        val bands = storage.getBands()

        val eq = DynamicsProcessing.Eq(true, true, 10)
        for (i in 0 until 10) {
            val cutoff = EqPresets.FREQUENCIES[i]
            val gain = if (enabled) bands[i] else 0f
            eq.setBand(i, DynamicsProcessing.EqBand(true, cutoff, gain))
        }

        val limiter = DynamicsProcessing.Limiter(
            true,
            enabled,
            0,      // linkGroup
            1.0f,   // attackTime ms
            60.0f,  // releaseTime ms
            4.0f,   // ratio
            -0.5f,  // threshold dB
            0.0f    // postGain dB
        )

        // Always keep global mix alive as fallback if possible
        if (!processors.containsKey(0)) {
            attachSession(0)
        }

        // Avoid double processing: if specific app sessions are attached, bypass session 0
        val hasAppSessions = processors.keys.any { it != 0 }

        val iterator = processors.entries.iterator()
        while (iterator.hasNext()) {
            val entry = iterator.next()
            try {
                val dp = entry.value
                val sessionActive = enabled && (entry.key != 0 || !hasAppSessions)
                dp.setInputGainAllChannelsTo(if (sessionActive) preamp else 0f)
                dp.setPreEqAllChannelsTo(eq)
                dp.setLimiterAllChannelsTo(limiter)
                dp.enabled = sessionActive
            } catch (_: Exception) {
                try {
                    entry.value.release()
                } catch (_: Exception) {
                }
                iterator.remove()
            }
        }

        updateStatus()
    }

    private fun updateStatus() {
        lastStatus = if (!storage.enabled) {
            "Выключен (сток)"
        } else {
            val appSessions = processors.keys.count { it != 0 }
            when {
                appSessions > 0 -> "Активен (сессий: $appSessions)"
                processors.containsKey(0) -> "Активен (глобальный микс)"
                else -> "Ожидание аудио..."
            }
        }
    }

    private fun releaseAll() {
        processors.values.forEach {
            try {
                it.release()
            } catch (_: Exception) {
            }
        }
        processors.clear()
    }

    private fun notifyUiChanged() {
        sendBroadcast(Intent(ACTION_STATE_CHANGED).setPackage(packageName))
    }

    private fun createNotificationChannel() {
        val manager = getSystemService(NotificationManager::class.java)
        val channel = NotificationChannel(
            CHANNEL_ID,
            "RedEQ — Эквалайзер",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Управление пресетами эквалайзера"
            setShowBadge(false)
        }
        manager.createNotificationChannel(channel)
    }

    private fun updateNotification() {
        val manager = getSystemService(NotificationManager::class.java)
        manager.notify(NOTIFICATION_ID, buildNotification())
    }

    private fun buildNotification(): Notification {
        val openIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val nextIntent = PendingIntent.getForegroundService(
            this,
            1,
            Intent(this, EqService::class.java).apply { action = ACTION_NEXT_PRESET },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val toggleIntent = PendingIntent.getForegroundService(
            this,
            2,
            Intent(this, EqService::class.java).apply { action = ACTION_TOGGLE },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val presetName = if (storage.enabled) {
            EqPresets.byId(storage.activePresetId).name
        } else {
            "Выключен (Сток)"
        }

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_silent_mode_off)
            .setContentTitle("RedEQ: $presetName")
            .setContentText(lastStatus)
            .setContentIntent(openIntent)
            .setOngoing(true)
            .setSilent(true)
            .addAction(0, "След. пресет", nextIntent)
            .addAction(0, if (storage.enabled) "Выкл" else "Вкл", toggleIntent)
            .build()
    }
}
