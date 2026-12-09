package com.gymlog.app.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import kotlinx.coroutines.*

/**
 * 组间休息前台服务：确保切后台或锁屏后依然准时倒计时并在结束时震动提醒。
 */
class RestTimerService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var timerJob: Job? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val seconds = intent?.getIntExtra(EXTRA_SECONDS, 90) ?: 90
        createChannel()
        startForeground(NOTIF_ID, buildNotification("组间休息倒计时：${seconds}s"))

        timerJob?.cancel()
        timerJob = scope.launch {
            var left = seconds
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            while (left > 0) {
                delay(1000)
                left--
                nm.notify(NOTIF_ID, buildNotification("组间休息剩余：${left}s"))
            }
            vibrateDone()
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
        }
        return START_NOT_STICKY
    }

    @Suppress("DEPRECATION")
    private fun vibrateDone() {
        val effect = VibrationEffect.createOneShot(450, VibrationEffect.DEFAULT_AMPLITUDE)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            vm?.defaultVibrator?.vibrate(effect)
        } else {
            val v = getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            v?.vibrate(effect)
        }
    }

    private fun createChannel() {
        val ch = NotificationChannel(CHANNEL_ID, "组间休息计时", NotificationManager.IMPORTANCE_LOW)
        (getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).createNotificationChannel(ch)
    }

    private fun buildNotification(text: String): Notification {
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("GymLog 健身记")
            .setContentText(text)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setOngoing(true)
            .build()
    }

    override fun onDestroy() {
        timerJob?.cancel()
        scope.cancel()
        super.onDestroy()
    }

    companion object {
        const val EXTRA_SECONDS = "extra_seconds"
        private const val CHANNEL_ID = "rest_timer_channel"
        private const val NOTIF_ID = 1001
    }
}
