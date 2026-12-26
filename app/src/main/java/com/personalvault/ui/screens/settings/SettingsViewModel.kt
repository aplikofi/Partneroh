package com.personalvault.ui.screens.settings

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.media.RingtoneManager
import android.net.Uri
import android.provider.Settings
import androidx.core.content.FileProvider
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.personalvault.data.backup.VaultDataManager
import com.personalvault.data.preferences.AppPreferencesRepository
import com.personalvault.data.preferences.AppPreferencesState
import com.personalvault.ui.security.BiometricLockManager
import com.personalvault.util.BillReminderScheduler
import com.personalvault.util.FeedbackManager
import com.personalvault.util.NotificationSoundHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.DayOfWeek

sealed interface SettingsEvent {
    data class ShowMessage(val message: String) : SettingsEvent
    data class ShareCsvFile(val uri: Uri, val fileName: String) : SettingsEvent
}

class SettingsViewModel(
    private val preferencesRepository: AppPreferencesRepository,
    private val dataManager: VaultDataManager,
    private val notificationSoundHelper: NotificationSoundHelper? = null
) : ViewModel() {

    val preferences: StateFlow<AppPreferencesState> = preferencesRepository.preferences

    val isPreviewPlaying: StateFlow<Boolean> = notificationSoundHelper?.isPreviewPlaying
        ?: MutableStateFlow(false).asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _events = MutableSharedFlow<SettingsEvent>(extraBufferCapacity = 8)
    val events: SharedFlow<SettingsEvent> = _events.asSharedFlow()

    fun setDarkMode(enabled: Boolean) {
        preferencesRepository.setDarkMode(enabled)
    }

    fun onToggleBiometricLock(activity: Activity?, targetEnabled: Boolean) {
        if (activity == null) {
            _events.tryEmit(SettingsEvent.ShowMessage("Unable to access biometric prompt from this screen"))
            return
        }
        val subtitle = if (targetEnabled) {
            "Confirm your identity to enable App Lock"
        } else {
            "Confirm your identity to disable App Lock"
        }
        BiometricLockManager.authenticate(
            activity = activity,
            title = "App Lock",
            subtitle = subtitle,
            description = "Personal Vault will require your fingerprint or device credentials when opened.",
            onSuccess = {
                preferencesRepository.setBiometricLockEnabled(targetEnabled)
                _events.tryEmit(
                    SettingsEvent.ShowMessage(
                        if (targetEnabled) "Biometric lock enabled" else "Biometric lock disabled"
                    )
                )
            },
            onError = { error ->
                _events.tryEmit(SettingsEvent.ShowMessage(error))
            }
        )
    }

    fun setFirstDayOfWeek(dayOfWeek: DayOfWeek) {
        preferencesRepository.setFirstDayOfWeek(dayOfWeek)
    }

    fun setUse24HourTime(enabled: Boolean) {
        preferencesRepository.setUse24HourTime(enabled)
    }

    fun setAchievementPopupsEnabled(enabled: Boolean) {
        preferencesRepository.setAchievementPopupsEnabled(enabled)
    }

    fun setVibrationOnTap(enabled: Boolean, context: Context) {
        preferencesRepository.setVibrationOnTap(enabled)
        if (enabled) {
            FeedbackManager.triggerTapHaptic(context)
        }
    }

    fun setCompletionSoundEnabled(enabled: Boolean, context: Context) {
        preferencesRepository.setCompletionSoundEnabled(enabled)
        if (enabled) {
            FeedbackManager.playCompletionSound(context)
        }
    }

    fun setGoalAchievementSoundEnabled(enabled: Boolean, context: Context) {
        preferencesRepository.setGoalAchievementSoundEnabled(enabled)
        if (enabled) {
            FeedbackManager.playAchievementSound(context)
        }
    }

    fun onAlarmSoundPicked(uriString: String?, title: String) {
        preferencesRepository.setAlarmSound(uriString, title)
        _events.tryEmit(SettingsEvent.ShowMessage("Alarm sound updated: $title"))
    }

    fun onNotificationSoundPicked(uriString: String?, context: Context) {
        preferencesRepository.setNotificationSoundUri(uriString)
        notificationSoundHelper?.getActiveChannelId()
        val title = notificationSoundHelper?.resolveNotificationTitle(uriString)
            ?: runCatching {
                val uri = uriString?.let { Uri.parse(it) } ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                RingtoneManager.getRingtone(context, uri)?.getTitle(context)
            }.getOrNull()?.takeIf { it.isNotBlank() } ?: "Default notification"
        _events.tryEmit(SettingsEvent.ShowMessage("Notification sound updated: $title"))
    }

    fun toggleNotificationSoundPreview() {
        notificationSoundHelper?.togglePreview()
    }

    fun stopNotificationSoundPreview() {
        notificationSoundHelper?.stopPreview()
    }

    override fun onCleared() {
        super.onCleared()
        notificationSoundHelper?.stopPreview()
    }

    fun setHideCompletedActivities(enabled: Boolean) {
        preferencesRepository.setHideCompletedActivities(enabled)
    }

    fun setHabitsDefaultScreen(screen: String) {
        preferencesRepository.setHabitsDefaultScreen(screen)
    }

    fun setCurrencyCode(code: String) {
        preferencesRepository.setCurrencyCode(code)
    }

    fun saveExchangeRates(rates: Map<String, Double>) {
        val json = AppPreferencesRepository.encodeExchangeRates(rates)
        preferencesRepository.setExchangeRatesJson(json)
        _events.tryEmit(SettingsEvent.ShowMessage("Exchange rates updated"))
    }

    fun setBudgetAlertsEnabled(enabled: Boolean, context: Context) {
        if (enabled) {
            FeedbackManager.ensureMoneyChannels(context)
        }
        preferencesRepository.setBudgetAlertsEnabled(enabled)
    }

    fun updateBillReminders(enabled: Boolean, hour: Int, minute: Int, context: Context) {
        preferencesRepository.setBillReminders(enabled, hour, minute)
        if (enabled) {
            BillReminderScheduler.scheduleDaily(context, hour, minute)
            _events.tryEmit(SettingsEvent.ShowMessage("Daily bill reminders scheduled"))
        } else {
            BillReminderScheduler.cancel(context)
            _events.tryEmit(SettingsEvent.ShowMessage("Bill reminders turned off"))
        }
    }

    fun setMoneyDefaultScreen(screen: String) {
        preferencesRepository.setMoneyDefaultScreen(screen)
    }

    fun toggleQuickAction(actionId: String, enabled: Boolean) {
        val current = preferences.value.enabledQuickActions
        if (!enabled && current.size <= 1) {
            _events.tryEmit(SettingsEvent.ShowMessage("At least 1 quick action must remain enabled"))
            return
        }
        preferencesRepository.setQuickActionEnabled(actionId, enabled)
    }

    fun exportCsv(context: Context) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val file = dataManager.exportTransactionsCsv(context)
                val uri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    file
                )
                _events.emit(SettingsEvent.ShareCsvFile(uri = uri, fileName = file.name))
            } catch (t: Throwable) {
                _events.emit(SettingsEvent.ShowMessage(t.message ?: "Failed to export CSV"))
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun exportFullBackup(context: Context, destinationUri: Uri) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val json = dataManager.exportFullBackupJson()
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(destinationUri)?.use { out ->
                        out.write(json.toByteArray(Charsets.UTF_8))
                    } ?: error("Could not open backup destination")
                }
                _events.emit(SettingsEvent.ShowMessage("Full encrypted-local JSON backup saved"))
            } catch (t: Throwable) {
                _events.emit(SettingsEvent.ShowMessage(t.message ?: "Failed to write backup"))
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun restoreFullBackup(context: Context, sourceUri: Uri) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val json = withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(sourceUri)?.bufferedReader()?.use {
                        it.readText()
                    } ?: error("Could not read backup file")
                }
                dataManager.restoreFullBackupJson(context, json)
                val latest = preferencesRepository.preferences.value
                if (latest.billRemindersEnabled) {
                    BillReminderScheduler.scheduleDaily(
                        context,
                        latest.billReminderHour,
                        latest.billReminderMinute
                    )
                } else {
                    BillReminderScheduler.cancel(context)
                }
                _events.emit(SettingsEvent.ShowMessage("Backup restored successfully"))
            } catch (t: Throwable) {
                _events.emit(SettingsEvent.ShowMessage(t.message ?: "Invalid backup file"))
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun clearMoneyData(context: Context) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            try {
                dataManager.clearMoneyData(context)
                _events.emit(SettingsEvent.ShowMessage("All money data cleared"))
            } catch (t: Throwable) {
                _events.emit(SettingsEvent.ShowMessage(t.message ?: "Failed to clear money data"))
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun clearHabitsData(context: Context) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            try {
                dataManager.clearHabitsData(context)
                _events.emit(SettingsEvent.ShowMessage("All habits and tasks cleared"))
            } catch (t: Throwable) {
                _events.emit(SettingsEvent.ShowMessage(t.message ?: "Failed to clear habits data"))
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun resetEverything(context: Context) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            try {
                dataManager.resetEverything(context)
                _events.emit(SettingsEvent.ShowMessage("Personal Vault reset to clean defaults"))
            } catch (t: Throwable) {
                _events.emit(SettingsEvent.ShowMessage(t.message ?: "Failed to reset Personal Vault"))
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun openAppNotificationSettings(context: Context) {
        BiometricLockManager.suppressNextRelock()
        val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
            putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
            .onFailure {
                _events.tryEmit(SettingsEvent.ShowMessage("Unable to open Android Notification Settings"))
            }
    }

    companion object {
        fun provideFactory(
            preferencesRepository: AppPreferencesRepository,
            dataManager: VaultDataManager,
            notificationSoundHelper: NotificationSoundHelper? = null
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return SettingsViewModel(
                    preferencesRepository = preferencesRepository,
                    dataManager = dataManager,
                    notificationSoundHelper = notificationSoundHelper
                ) as T
            }
        }
    }
}

