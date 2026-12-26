package com.personalvault.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.personalvault.PersonalVaultApp
import com.personalvault.util.BillReminderScheduler
import com.personalvault.util.RecurringExpenseProcessor
import com.personalvault.util.ReminderScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (action !in SUPPORTED_ACTIONS) return

        val app = context.applicationContext as? PersonalVaultApp ?: return
        val pendingResult = goAsync()
        val database = app.container.database

        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                // 1. Re-register all enabled puzzle alarms (idempotent with AlarmBootReceiver)
                app.container.alarmScheduler.rescheduleAllEnabled()

                // 2. Re-register all habit reminders
                val habitDao = database.habitDao()
                val habits = habitDao.getHabitsWithReminders()
                habits.forEach { habit ->
                    val h = habit.reminderHour
                    val m = habit.reminderMinute
                    if (h != null && m != null) {
                        ReminderScheduler.scheduleReminder(
                            context = context,
                            id = habit.id,
                            isHabit = true,
                            title = habit.name,
                            hour = h,
                            minute = m,
                            reminderType = habit.reminderType,
                            sound = habit.reminderSound,
                            vibration = habit.reminderVibration
                        )
                    }
                }

                // 3. Re-register all task reminders (including multi-time reminderTimesJson)
                val taskDao = database.taskDao()
                val tasks = taskDao.getTasksWithReminders()
                tasks.forEach { task ->
                    ReminderScheduler.scheduleTaskReminders(context, task)
                }

                // 4. Re-register daily bill & debt reminder if enabled
                val prefs = app.container.preferencesRepository.preferences.value
                if (prefs.billRemindersEnabled) {
                    BillReminderScheduler.scheduleDaily(
                        context = context,
                        hour = prefs.billReminderHour,
                        minute = prefs.billReminderMinute
                    )
                }

                // 5. Catch up any due recurring expenses and reschedule upcoming triggers
                RecurringExpenseProcessor.processDueAndReschedule(context)

                // 6. Reconcile active habit/task timer & stopwatch sessions after reboot
                app.container.habitSessionManager.reconcileAfterBootOrStartup(fromBootReceiver = true)
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        private const val ACTION_QUICKBOOT_POWERON = "android.intent.action.QUICKBOOT_POWERON"
        private const val ACTION_EXACT_ALARM_PERMISSION_STATE_CHANGED =
            "android.app.action.SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED"

        private val SUPPORTED_ACTIONS = setOf(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            ACTION_QUICKBOOT_POWERON,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            ACTION_EXACT_ALARM_PERMISSION_STATE_CHANGED
        )
    }
}

