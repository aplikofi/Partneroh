package com.personalvault.ui.alarm

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.personalvault.data.alarm.scheduler.AlarmCoordinator
import com.personalvault.data.local.entity.HabitEntity
import com.personalvault.data.repository.HabitRepository
import com.personalvault.domain.alarm.model.Alarm
import com.personalvault.domain.alarm.model.calculateNextTriggerMillis
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.ZoneId

data class AlarmEditorState(
    val alarm: Alarm,
    val isEditing: Boolean
)

data class AlarmsUiState(
    val alarms: List<Alarm> = emptyList(),
    val nextAlarmCountdownText: String? = null,
    val availableHabits: List<HabitEntity> = emptyList(),
    val editorState: AlarmEditorState? = null
)

class AlarmsViewModel(
    private val alarmCoordinator: AlarmCoordinator,
    habitRepository: HabitRepository
) : ViewModel() {

    private val _editorState = MutableStateFlow<AlarmEditorState?>(null)

    private val minuteTickerFlow: Flow<Long> = flow {
        while (true) {
            val now = System.currentTimeMillis()
            emit(now)
            val millisToNextMinute = 60_000L - (now % 60_000L)
            delay(millisToNextMinute.coerceIn(1_000L, 60_000L))
        }
    }

    private val activeHabitsFlow: Flow<List<HabitEntity>> =
        habitRepository.getAllHabitsStream().map { habits ->
            habits.filter { !it.isArchived }
        }

    val uiState: StateFlow<AlarmsUiState> = combine(
        alarmCoordinator.observeAllAlarms(),
        minuteTickerFlow,
        activeHabitsFlow,
        _editorState
    ) { alarms, nowMillis, habits, editorState ->
        AlarmsUiState(
            alarms = alarms,
            nextAlarmCountdownText = formatNextAlarmCountdown(
                alarms = alarms,
                nowMillis = nowMillis,
                zoneId = ZoneId.systemDefault()
            ),
            availableHabits = habits,
            editorState = editorState
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = AlarmsUiState()
    )

    fun onToggleAlarm(alarmId: Long, enabled: Boolean) {
        viewModelScope.launch {
            alarmCoordinator.setAlarmEnabled(alarmId, enabled)
        }
    }

    fun onDeleteAlarm(alarm: Alarm) {
        viewModelScope.launch {
            alarmCoordinator.deleteAlarm(alarm.id)
        }
    }

    fun onRestoreAlarm(alarm: Alarm) {
        viewModelScope.launch {
            alarmCoordinator.saveAlarm(alarm)
        }
    }

    fun onOpenCreateEditor() {
        _editorState.value = AlarmEditorState(
            alarm = Alarm(hour = 7, minute = 0),
            isEditing = false
        )
    }

    fun onOpenEditEditor(alarm: Alarm) {
        _editorState.value = AlarmEditorState(
            alarm = alarm,
            isEditing = true
        )
    }

    fun onDismissEditor() {
        _editorState.value = null
    }

    fun onSaveAlarm(alarm: Alarm) {
        viewModelScope.launch {
            alarmCoordinator.saveAlarm(alarm)
            _editorState.value = null
        }
    }

    companion object {
        fun formatNextAlarmCountdown(
            alarms: List<Alarm>,
            nowMillis: Long,
            zoneId: ZoneId
        ): String? {
            val enabledAlarms = alarms.filter { it.isEnabled }
            if (enabledAlarms.isEmpty()) return null

            val soonestTriggerMillis = enabledAlarms.minOf {
                it.calculateNextTriggerMillis(nowMillis, zoneId)
            }
            val diffMillis = (soonestTriggerMillis - nowMillis).coerceAtLeast(0L)
            val totalMinutes = diffMillis / 60_000L
            if (totalMinutes < 1L) {
                return "Next alarm in less than 1m"
            }

            val days = totalMinutes / (24L * 60L)
            val hours = (totalMinutes % (24L * 60L)) / 60L
            val minutes = totalMinutes % 60L

            return buildString {
                append("Next alarm in ")
                when {
                    days > 0L -> append("${days}d ${hours}h ${minutes}m")
                    hours > 0L -> append("${hours}h ${minutes}m")
                    else -> append("${minutes}m")
                }
            }
        }

        fun provideFactory(
            alarmCoordinator: AlarmCoordinator,
            habitRepository: HabitRepository
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return AlarmsViewModel(alarmCoordinator, habitRepository) as T
            }
        }
    }
}

