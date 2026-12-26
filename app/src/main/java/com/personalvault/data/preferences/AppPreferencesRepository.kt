package com.personalvault.data.preferences

import android.content.Context
import android.content.SharedPreferences
import android.media.RingtoneManager
import android.net.Uri
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import org.json.JSONObject
import java.time.DayOfWeek

enum class QuickActionOption(val id: String, val label: String) {
    ADD_EXPENSE("add_expense", "Add expense"),
    ADD_INCOME("add_income", "Add income"),
    TRANSFER_FUNDS("transfer_funds", "Transfer funds"),
    DEBT_OR_LOAN("debt_or_loan", "Debt or loan"),
    CREATE_BUDGET("create_budget", "Create budget"),
    CREATE_SAVINGS_GOAL("create_savings_goal", "Create savings goal"),
    ADD_ACCOUNT("add_account", "Add account");

    companion object {
        val defaultIds: Set<String> = entries.map { it.id }.toSet()
    }
}

data class CurrencyOption(
    val code: String,
    val symbol: String,
    val name: String
)

val SUPPORTED_CURRENCIES = listOf(
    CurrencyOption("INR", "₹", "Indian Rupee"),
    CurrencyOption("USD", "$", "US Dollar"),
    CurrencyOption("EUR", "€", "Euro"),
    CurrencyOption("GBP", "£", "British Pound"),
    CurrencyOption("JPY", "¥", "Japanese Yen")
)

data class AppPreferencesState(
    val isDarkMode: Boolean = true,
    val isBiometricLockEnabled: Boolean = false,
    val firstDayOfWeek: DayOfWeek = DayOfWeek.SUNDAY,
    val use24HourTime: Boolean = false,
    val achievementPopupsEnabled: Boolean = true,
    val vibrationOnTap: Boolean = true,
    val completionSoundEnabled: Boolean = true,
    val goalAchievementSoundEnabled: Boolean = true,
    val alarmSoundUri: String? = null,
    val alarmSoundTitle: String = "Default alarm",
    val notificationSoundUri: String? = null,
    val hideCompletedActivities: Boolean = false,
    val habitsDefaultScreen: String = "Today",
    val currencyCode: String = "INR",
    val exchangeRatesJson: String = DEFAULT_EXCHANGE_RATES_JSON,
    val budgetAlertsEnabled: Boolean = true,
    val billRemindersEnabled: Boolean = false,
    val billReminderHour: Int = 9,
    val billReminderMinute: Int = 0,
    val moneyDefaultScreen: String = "Overview",
    val enabledQuickActions: Set<String> = QuickActionOption.defaultIds
) {
    val parsedExchangeRates: Map<String, Double>
        get() = AppPreferencesRepository.parseExchangeRates(exchangeRatesJson)

    companion object {
        const val DEFAULT_EXCHANGE_RATES_JSON =
            "{\"INR\":1.0,\"USD\":84.5,\"EUR\":91.2,\"GBP\":107.0,\"JPY\":0.55}"
    }
}

class AppPreferencesRepository(context: Context) {

    private val appContext = context.applicationContext
    private val prefs: SharedPreferences =
        appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _preferences = MutableStateFlow(readState())
    val preferences: StateFlow<AppPreferencesState> = _preferences.asStateFlow()
    val notificationSoundUri: Flow<String?> = preferences.map { it.notificationSoundUri }

    private fun resolveDefaultAlarmTitle(): String {
        return runCatching {
            val defaultUri: Uri? = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            defaultUri?.let { uri ->
                RingtoneManager.getRingtone(appContext, uri)?.getTitle(appContext)
            }
        }.getOrNull()?.takeIf { it.isNotBlank() } ?: "Default alarm"
    }

    private fun readState(): AppPreferencesState {
        val defaultAlarmTitle = resolveDefaultAlarmTitle()
        val firstDayRaw = prefs.getString(KEY_FIRST_DAY_OF_WEEK, DayOfWeek.SUNDAY.name)
        val firstDay = if (firstDayRaw == DayOfWeek.MONDAY.name) DayOfWeek.MONDAY else DayOfWeek.SUNDAY
        val quickActionsSaved = prefs.getStringSet(KEY_ENABLED_QUICK_ACTIONS, null)

        return AppPreferencesState(
            isDarkMode = prefs.getBoolean(KEY_DARK_MODE, true),
            isBiometricLockEnabled = prefs.getBoolean(KEY_BIOMETRIC_LOCK, false),
            firstDayOfWeek = firstDay,
            use24HourTime = prefs.getBoolean(KEY_USE_24H_TIME, false),
            achievementPopupsEnabled = prefs.getBoolean(KEY_ACHIEVEMENT_POPUPS, true),
            vibrationOnTap = prefs.getBoolean(KEY_VIBRATION_ON_TAP, true),
            completionSoundEnabled = prefs.getBoolean(KEY_COMPLETION_SOUND, true),
            goalAchievementSoundEnabled = prefs.getBoolean(KEY_GOAL_ACHIEVEMENT_SOUND, true),
            alarmSoundUri = prefs.getString(KEY_ALARM_SOUND_URI, null)?.takeIf { it.isNotBlank() },
            alarmSoundTitle = prefs.getString(KEY_ALARM_SOUND_TITLE, null)?.takeIf { it.isNotBlank() }
                ?: defaultAlarmTitle,
            notificationSoundUri = prefs.getString(KEY_NOTIFICATION_SOUND_URI, null)?.takeIf { it.isNotBlank() },
            hideCompletedActivities = prefs.getBoolean(KEY_HIDE_COMPLETED, false),
            habitsDefaultScreen = prefs.getString(KEY_HABITS_DEFAULT_SCREEN, "Today")
                ?.takeIf { it == "Today" || it == "Habits" } ?: "Today",
            currencyCode = prefs.getString(KEY_CURRENCY_CODE, "INR") ?: "INR",
            exchangeRatesJson = prefs.getString(
                KEY_EXCHANGE_RATES_JSON,
                AppPreferencesState.DEFAULT_EXCHANGE_RATES_JSON
            ) ?: AppPreferencesState.DEFAULT_EXCHANGE_RATES_JSON,
            budgetAlertsEnabled = prefs.getBoolean(KEY_BUDGET_ALERTS, true),
            billRemindersEnabled = prefs.getBoolean(KEY_BILL_REMINDERS_ENABLED, false),
            billReminderHour = prefs.getInt(KEY_BILL_REMINDER_HOUR, 9).coerceIn(0, 23),
            billReminderMinute = prefs.getInt(KEY_BILL_REMINDER_MINUTE, 0).coerceIn(0, 59),
            moneyDefaultScreen = prefs.getString(KEY_MONEY_DEFAULT_SCREEN, "Overview")
                ?.takeIf { it in listOf("Overview", "Transactions", "Accounts", "Budgets") }
                ?: "Overview",
            enabledQuickActions = quickActionsSaved?.toSet() ?: QuickActionOption.defaultIds
        )
    }

    private fun refresh() {
        _preferences.value = readState()
    }

    fun setDarkMode(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_DARK_MODE, enabled).apply()
        refresh()
    }

    fun setBiometricLockEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_BIOMETRIC_LOCK, enabled).apply()
        refresh()
    }

    fun setFirstDayOfWeek(dayOfWeek: DayOfWeek) {
        val safeDay = if (dayOfWeek == DayOfWeek.MONDAY) DayOfWeek.MONDAY else DayOfWeek.SUNDAY
        prefs.edit().putString(KEY_FIRST_DAY_OF_WEEK, safeDay.name).apply()
        refresh()
    }

    fun setUse24HourTime(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_USE_24H_TIME, enabled).apply()
        refresh()
    }

    fun setAchievementPopupsEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_ACHIEVEMENT_POPUPS, enabled).apply()
        refresh()
    }

    fun setVibrationOnTap(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_VIBRATION_ON_TAP, enabled).apply()
        refresh()
    }

    fun setCompletionSoundEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_COMPLETION_SOUND, enabled).apply()
        refresh()
    }

    fun setGoalAchievementSoundEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_GOAL_ACHIEVEMENT_SOUND, enabled).apply()
        refresh()
    }

    fun setAlarmSound(uri: String?, title: String) {
        prefs.edit()
            .putString(KEY_ALARM_SOUND_URI, uri)
            .putString(KEY_ALARM_SOUND_TITLE, title)
            .apply()
        refresh()
    }

    fun setNotificationSoundUri(uri: String?) {
        val safeUri = uri?.takeIf { it.isNotBlank() }
        if (safeUri == null) {
            prefs.edit().remove(KEY_NOTIFICATION_SOUND_URI).apply()
        } else {
            prefs.edit().putString(KEY_NOTIFICATION_SOUND_URI, safeUri).apply()
        }
        refresh()
    }

    fun setHideCompletedActivities(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_HIDE_COMPLETED, enabled).apply()
        refresh()
    }

    fun setHabitsDefaultScreen(screen: String) {
        val safe = if (screen == "Habits") "Habits" else "Today"
        prefs.edit().putString(KEY_HABITS_DEFAULT_SCREEN, safe).apply()
        refresh()
    }

    fun setCurrencyCode(code: String) {
        prefs.edit().putString(KEY_CURRENCY_CODE, code).apply()
        refresh()
    }

    fun setExchangeRatesJson(json: String) {
        prefs.edit().putString(KEY_EXCHANGE_RATES_JSON, json).apply()
        refresh()
    }

    fun setBudgetAlertsEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_BUDGET_ALERTS, enabled).apply()
        refresh()
    }

    fun setBillReminders(enabled: Boolean, hour: Int, minute: Int) {
        prefs.edit()
            .putBoolean(KEY_BILL_REMINDERS_ENABLED, enabled)
            .putInt(KEY_BILL_REMINDER_HOUR, hour.coerceIn(0, 23))
            .putInt(KEY_BILL_REMINDER_MINUTE, minute.coerceIn(0, 59))
            .apply()
        refresh()
    }

    fun setMoneyDefaultScreen(screen: String) {
        val safe = if (screen in listOf("Overview", "Transactions", "Accounts", "Budgets")) {
            screen
        } else {
            "Overview"
        }
        prefs.edit().putString(KEY_MONEY_DEFAULT_SCREEN, safe).apply()
        refresh()
    }

    fun setQuickActionEnabled(actionId: String, enabled: Boolean) {
        val current = _preferences.value.enabledQuickActions.toMutableSet()
        if (enabled) {
            current.add(actionId)
        } else if (current.size > 1) {
            current.remove(actionId)
        }
        prefs.edit().putStringSet(KEY_ENABLED_QUICK_ACTIONS, current).apply()
        refresh()
    }

    fun setEnabledQuickActions(actionIds: Set<String>) {
        val safe = if (actionIds.isEmpty()) QuickActionOption.defaultIds else actionIds
        prefs.edit().putStringSet(KEY_ENABLED_QUICK_ACTIONS, safe).apply()
        refresh()
    }

    fun resetAllPreferences() {
        prefs.edit().clear().apply()
        refresh()
    }

    fun exportToJson(): JSONObject {
        val s = _preferences.value
        return JSONObject().apply {
            put("isDarkMode", s.isDarkMode)
            put("isBiometricLockEnabled", false) // Don't lock user out when restoring on new device
            put("firstDayOfWeek", s.firstDayOfWeek.name)
            put("use24HourTime", s.use24HourTime)
            put("achievementPopupsEnabled", s.achievementPopupsEnabled)
            put("vibrationOnTap", s.vibrationOnTap)
            put("completionSoundEnabled", s.completionSoundEnabled)
            put("goalAchievementSoundEnabled", s.goalAchievementSoundEnabled)
            put("alarmSoundUri", s.alarmSoundUri ?: JSONObject.NULL)
            put("alarmSoundTitle", s.alarmSoundTitle)
            put("notificationSoundUri", s.notificationSoundUri ?: JSONObject.NULL)
            put("hideCompletedActivities", s.hideCompletedActivities)
            put("habitsDefaultScreen", s.habitsDefaultScreen)
            put("currencyCode", s.currencyCode)
            put("exchangeRatesJson", s.exchangeRatesJson)
            put("budgetAlertsEnabled", s.budgetAlertsEnabled)
            put("billRemindersEnabled", s.billRemindersEnabled)
            put("billReminderHour", s.billReminderHour)
            put("billReminderMinute", s.billReminderMinute)
            put("moneyDefaultScreen", s.moneyDefaultScreen)
            put("enabledQuickActions", org.json.JSONArray(s.enabledQuickActions.toList()))
        }
    }

    fun importFromJson(obj: JSONObject) {
        val editor = prefs.edit()
        if (obj.has("isDarkMode")) editor.putBoolean(KEY_DARK_MODE, obj.optBoolean("isDarkMode", true))
        if (obj.has("firstDayOfWeek")) editor.putString(KEY_FIRST_DAY_OF_WEEK, obj.optString("firstDayOfWeek", DayOfWeek.SUNDAY.name))
        if (obj.has("use24HourTime")) editor.putBoolean(KEY_USE_24H_TIME, obj.optBoolean("use24HourTime", false))
        if (obj.has("achievementPopupsEnabled")) editor.putBoolean(KEY_ACHIEVEMENT_POPUPS, obj.optBoolean("achievementPopupsEnabled", true))
        if (obj.has("vibrationOnTap")) editor.putBoolean(KEY_VIBRATION_ON_TAP, obj.optBoolean("vibrationOnTap", true))
        if (obj.has("completionSoundEnabled")) editor.putBoolean(KEY_COMPLETION_SOUND, obj.optBoolean("completionSoundEnabled", true))
        if (obj.has("goalAchievementSoundEnabled")) editor.putBoolean(KEY_GOAL_ACHIEVEMENT_SOUND, obj.optBoolean("goalAchievementSoundEnabled", true))
        if (obj.has("alarmSoundUri")) {
            val uri = obj.optString("alarmSoundUri", "").takeIf { it.isNotBlank() && it != "null" }
            editor.putString(KEY_ALARM_SOUND_URI, uri)
        }
        if (obj.has("alarmSoundTitle")) editor.putString(KEY_ALARM_SOUND_TITLE, obj.optString("alarmSoundTitle"))
        if (obj.has("notificationSoundUri")) {
            val uri = obj.optString("notificationSoundUri", "").takeIf { it.isNotBlank() && it != "null" }
            editor.putString(KEY_NOTIFICATION_SOUND_URI, uri)
        }
        if (obj.has("hideCompletedActivities")) editor.putBoolean(KEY_HIDE_COMPLETED, obj.optBoolean("hideCompletedActivities", false))
        if (obj.has("habitsDefaultScreen")) editor.putString(KEY_HABITS_DEFAULT_SCREEN, obj.optString("habitsDefaultScreen", "Today"))
        if (obj.has("currencyCode")) editor.putString(KEY_CURRENCY_CODE, obj.optString("currencyCode", "INR"))
        if (obj.has("exchangeRatesJson")) editor.putString(KEY_EXCHANGE_RATES_JSON, obj.optString("exchangeRatesJson", AppPreferencesState.DEFAULT_EXCHANGE_RATES_JSON))
        if (obj.has("budgetAlertsEnabled")) editor.putBoolean(KEY_BUDGET_ALERTS, obj.optBoolean("budgetAlertsEnabled", true))
        if (obj.has("billRemindersEnabled")) editor.putBoolean(KEY_BILL_REMINDERS_ENABLED, obj.optBoolean("billRemindersEnabled", false))
        if (obj.has("billReminderHour")) editor.putInt(KEY_BILL_REMINDER_HOUR, obj.optInt("billReminderHour", 9))
        if (obj.has("billReminderMinute")) editor.putInt(KEY_BILL_REMINDER_MINUTE, obj.optInt("billReminderMinute", 0))
        if (obj.has("moneyDefaultScreen")) editor.putString(KEY_MONEY_DEFAULT_SCREEN, obj.optString("moneyDefaultScreen", "Overview"))
        val qaArray = obj.optJSONArray("enabledQuickActions")
        if (qaArray != null && qaArray.length() > 0) {
            val set = buildSet {
                for (i in 0 until qaArray.length()) {
                    val v = qaArray.optString(i)
                    if (v.isNotBlank()) add(v)
                }
            }
            if (set.isNotEmpty()) editor.putStringSet(KEY_ENABLED_QUICK_ACTIONS, set)
        }
        editor.apply()
        refresh()
    }

    companion object {
        const val PREFS_NAME = "personal_vault_settings"
        private const val KEY_DARK_MODE = "dark_mode"
        private const val KEY_BIOMETRIC_LOCK = "biometric_lock_enabled"
        private const val KEY_FIRST_DAY_OF_WEEK = "first_day_of_week"
        private const val KEY_USE_24H_TIME = "use_24_hour_time"
        private const val KEY_ACHIEVEMENT_POPUPS = "achievement_popups_enabled"
        private const val KEY_VIBRATION_ON_TAP = "vibration_on_tap"
        private const val KEY_COMPLETION_SOUND = "completion_sound_enabled"
        private const val KEY_GOAL_ACHIEVEMENT_SOUND = "goal_achievement_sound_enabled"
        private const val KEY_ALARM_SOUND_URI = "alarm_sound_uri"
        private const val KEY_ALARM_SOUND_TITLE = "alarm_sound_title"
        private const val KEY_NOTIFICATION_SOUND_URI = "notification_sound_uri"
        private const val KEY_HIDE_COMPLETED = "hide_completed_activities"
        private const val KEY_HABITS_DEFAULT_SCREEN = "habits_default_screen"
        private const val KEY_CURRENCY_CODE = "default_currency"
        private const val KEY_EXCHANGE_RATES_JSON = "exchange_rates_json"
        private const val KEY_BUDGET_ALERTS = "budget_alerts_enabled"
        private const val KEY_BILL_REMINDERS_ENABLED = "bill_reminders_enabled"
        private const val KEY_BILL_REMINDER_HOUR = "bill_reminder_hour"
        private const val KEY_BILL_REMINDER_MINUTE = "bill_reminder_minute"
        private const val KEY_MONEY_DEFAULT_SCREEN = "money_default_screen"
        private const val KEY_ENABLED_QUICK_ACTIONS = "enabled_quick_actions"

        fun parseExchangeRates(json: String): Map<String, Double> {
            val defaults = linkedMapOf(
                "INR" to 1.0,
                "USD" to 84.5,
                "EUR" to 91.2,
                "GBP" to 107.0,
                "JPY" to 0.55
            )
            return runCatching {
                val obj = JSONObject(json)
                val map = linkedMapOf<String, Double>()
                val keys = obj.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    val value = obj.optDouble(key, Double.NaN)
                    if (value.isFinite() && value > 0.0) {
                        map[key] = value
                    }
                }
                if (map.isEmpty()) defaults else map
            }.getOrDefault(defaults)
        }

        fun encodeExchangeRates(rates: Map<String, Double>): String {
            val obj = JSONObject()
            rates.forEach { (code, rate) ->
                if (rate.isFinite() && rate > 0.0) {
                    obj.put(code, rate)
                }
            }
            return obj.toString()
        }
    }
}

