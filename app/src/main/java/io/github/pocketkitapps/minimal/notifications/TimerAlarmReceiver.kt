package io.github.pocketkitapps.minimal.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import io.github.pocketkitapps.minimal.data.LauncherStore

class TimerAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != TimerAlerts.ACTION_TIMER_DONE) return
        val kind = intent.getStringExtra(TimerAlerts.EXTRA_KIND) ?: return
        val store = LauncherStore(context)
        val now = System.currentTimeMillis()
        when (kind) {
            TimerAlerts.KIND_POMODORO -> {
                val state = store.loadPomodoro()
                if (state.timer.running && state.timer.isComplete(now) && !state.timer.completedNotified) {
                    store.savePomodoro(state.completeAndAdvance())
                    TimerAlerts.notifyDone(context, kind)
                }
            }
            TimerAlerts.KIND_QUICK -> {
                val (minutes, timer) = store.loadQuickTimer()
                if (timer.running && timer.isComplete(now) && !timer.completedNotified) {
                    store.saveQuickTimer(minutes, timer.markNotified())
                    TimerAlerts.notifyDone(context, kind)
                }
            }
        }
    }
}
