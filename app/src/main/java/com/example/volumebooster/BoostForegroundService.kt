package com.example.volumebooster

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat

class BoostForegroundService : Service() {
    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.action ?: ACTION_SYNC
        when (action) {
            ACTION_STOP -> {
                stopBoostAndService()
                return START_NOT_STICKY
            }

            ACTION_TOGGLE -> {
                val enabled = Prefs.isOverrideEnabled(this)
                Prefs.setOverrideEnabled(this, !enabled)
            }

            ACTION_SYNC -> {
            }

            else -> return START_NOT_STICKY
        }

        startForeground(NOTIFICATION_ID, buildNotification())
        applyFromPrefs()
        return START_STICKY
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        stopBoostAndService()
        super.onTaskRemoved(rootIntent)
    }

    override fun onDestroy() {
        AudioEffectController.setEnabled(false)
        AudioEffectController.release()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun applyFromPrefs() {
        AudioEffectController.ensureInitialized()

        if (!Prefs.isOverrideEnabled(this)) {
            AudioEffectController.setEnabled(false)
            return
        }

        val boost = Prefs.getBoostPercent(this)
        val preset = Preset.fromId(Prefs.getPresetId(this))
        val low = if (preset == Preset.CUSTOM) Prefs.getLowBand(this) else preset.low
        val mid = if (preset == Preset.CUSTOM) Prefs.getMidBand(this) else preset.mid
        val high = if (preset == Preset.CUSTOM) Prefs.getHighBand(this) else preset.high

        AudioEffectController.applyBands(low, mid, high)
        AudioEffectController.applyBoostPercent(boost)
        AudioEffectController.setEnabled(true)
    }

    private fun stopBoostAndService() {
        Prefs.setOverrideEnabled(this, false)
        AudioEffectController.setEnabled(false)
        AudioEffectController.release()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun buildNotification(): Notification {
        val isEnabled = Prefs.isOverrideEnabled(this)
        val openAppIntent = Intent(this, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val toggleIntent = Intent(this, BoostForegroundService::class.java).apply {
            action = ACTION_TOGGLE
        }
        val togglePendingIntent = PendingIntent.getService(
            this,
            1,
            toggleIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val toggleLabel = if (isEnabled) {
            getString(R.string.boost_notification_disable)
        } else {
            getString(R.string.boost_notification_enable)
        }

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle(getString(R.string.boost_notification_title))
            .setContentText(
                if (isEnabled) {
                    getString(R.string.boost_notification_text_on)
                } else {
                    getString(R.string.boost_notification_text_off)
                }
            )
            .setSmallIcon(android.R.drawable.ic_lock_silent_mode_off)
            .setOngoing(true)
            .setContentIntent(pendingIntent)
            .addAction(0, toggleLabel, togglePendingIntent)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return

        val manager = getSystemService(NotificationManager::class.java) ?: return
        val existing = manager.getNotificationChannel(CHANNEL_ID)
        if (existing != null) return

        val channel = NotificationChannel(
            CHANNEL_ID,
            getString(R.string.boost_channel_name),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = getString(R.string.boost_channel_description)
            setShowBadge(false)
        }
        manager.createNotificationChannel(channel)
    }

    companion object {
        private const val CHANNEL_ID = "boost_service_channel"
        private const val NOTIFICATION_ID = 1001
        private const val ACTION_SYNC = "com.example.volumebooster.action.SYNC"
        private const val ACTION_TOGGLE = "com.example.volumebooster.action.TOGGLE"
        private const val ACTION_STOP = "com.example.volumebooster.action.STOP"

        fun sync(context: Context) {
            val intent = Intent(context, BoostForegroundService::class.java).apply {
                action = ACTION_SYNC
            }
            ContextCompat.startForegroundService(context, intent)
        }

        fun stop(context: Context) {
            val intent = Intent(context, BoostForegroundService::class.java).apply {
                action = ACTION_STOP
            }
            context.startService(intent)
        }
    }
}