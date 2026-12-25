package io.github.pocketkitapps.minimal.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import io.github.pocketkitapps.minimal.data.LauncherStore

class TimerBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != Intent.ACTION_BOOT_COMPLETED) return
        val store = LauncherStore(context)
        val pomodoro = store.loadPomodoro()
        if (pomodoro.timer.running) {
            TimerAlerts.schedule(context, TimerAlerts.KIND_POMODORO, pomodoro.timer.endAtMs)
        }
        val (_, quick) = store.loadQuickTimer()
        if (quick.running) {
            TimerAlerts.schedule(context, TimerAlerts.KIND_QUICK, quick.endAtMs)
        }
    }
}
