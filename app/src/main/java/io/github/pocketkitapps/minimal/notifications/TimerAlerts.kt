package io.github.pocketkitapps.minimal.notifications

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import io.github.pocketkitapps.minimal.MainActivity
import io.github.pocketkitapps.minimal.R

object TimerAlerts {
    const val ACTION_TIMER_DONE = "io.github.pocketkitapps.minimal.TIMER_DONE"
    const val EXTRA_KIND = "kind"
    const val KIND_POMODORO = "pomodoro"
    const val KIND_QUICK = "quick"
    private const val CHANNEL_ID = "minimal_timers"
    private const val REQUEST_POMODORO = 41
    private const val REQUEST_QUICK = 42

    fun ensureChannel(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.timer_channel_name),
            NotificationManager.IMPORTANCE_DEFAULT,
        )
        manager.createNotificationChannel(channel)
    }

    fun schedule(context: Context, kind: String, endAtMs: Long) {
        val alarm = context.getSystemService(AlarmManager::class.java) ?: return
        alarm.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, endAtMs, pendingIntent(context, kind))
    }

    fun cancel(context: Context, kind: String) {
        val alarm = context.getSystemService(AlarmManager::class.java) ?: return
        alarm.cancel(pendingIntent(context, kind))
    }

    fun notifyDone(context: Context, kind: String) {
        ensureChannel(context)
        vibrate(context)
        val title = if (kind == KIND_POMODORO) {
            context.getString(R.string.timer_pomodoro_done)
        } else {
            context.getString(R.string.timer_quick_done)
        }
        val launch = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = android.app.Notification.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(context.getString(R.string.timer_done_body))
            .setContentIntent(launch)
            .setAutoCancel(true)
            .build()
        context.getSystemService(NotificationManager::class.java)
            ?.notify(if (kind == KIND_POMODORO) REQUEST_POMODORO else REQUEST_QUICK, notification)
    }

    private fun pendingIntent(context: Context, kind: String): PendingIntent {
        val intent = Intent(context, TimerAlarmReceiver::class.java).apply {
            action = ACTION_TIMER_DONE
            putExtra(EXTRA_KIND, kind)
        }
        val request = if (kind == KIND_POMODORO) REQUEST_POMODORO else REQUEST_QUICK
        return PendingIntent.getBroadcast(
            context,
            request,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun vibrate(context: Context) {
        val vibrator = if (Build.VERSION.SDK_INT >= 31) {
            context.getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Vibrator::class.java)
        } ?: return
        vibrator.vibrate(VibrationEffect.createOneShot(40, VibrationEffect.DEFAULT_AMPLITUDE))
    }
}
