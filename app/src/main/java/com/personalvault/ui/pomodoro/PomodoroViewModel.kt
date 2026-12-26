package com.personalvault.ui.pomodoro

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.personalvault.data.local.entity.HabitEntity
import com.personalvault.data.local.pomodoro.PomodoroRepository
import com.personalvault.data.repository.HabitRepository
import com.personalvault.domain.pomodoro.model.PomodoroSessionState
import com.personalvault.domain.pomodoro.model.PomodoroTimer
import com.personalvault.service.pomodoro.PomodoroService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class PomodoroUiState(
    val savedTimers: List<PomodoroTimer> = emptyList(),
    val availableHabits: List<HabitEntity> = emptyList(),
    val editingTimer: PomodoroTimer? = null,
    val isEditorOpen: Boolean = false
)

class PomodoroViewModel(
    private val pomodoroRepository: PomodoroRepository,
    private val habitRepository: HabitRepository
) : ViewModel() {

    val sessionState: StateFlow<PomodoroSessionState> = PomodoroService.sessionState

    val savedTimers: StateFlow<List<PomodoroTimer>> = pomodoroRepository.observeAllTimers()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val availableHabits: StateFlow<List<HabitEntity>> = habitRepository.getAllHabitsStream()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    private val _editorState = MutableStateFlow<PomodoroTimer?>(null)
    val editingTimer: StateFlow<PomodoroTimer?> = _editorState.asStateFlow()

    private val _isEditorOpen = MutableStateFlow(false)
    val isEditorOpen: StateFlow<Boolean> = _isEditorOpen.asStateFlow()

    fun openCreateEditor() {
        _editorState.value = null
        _isEditorOpen.value = true
    }

    fun openEditEditor(timer: PomodoroTimer) {
        _editorState.value = timer
        _isEditorOpen.value = true
    }

    fun closeEditor() {
        _editorState.value = null
        _isEditorOpen.value = false
    }

    fun saveTimer(timer: PomodoroTimer) {
        viewModelScope.launch {
            pomodoroRepository.upsertTimer(timer)
            closeEditor()
        }
    }

    fun deleteTimer(timerId: Long) {
        viewModelScope.launch {
            pomodoroRepository.deleteTimer(timerId)
        }
    }

    fun startTimer(context: Context, timer: PomodoroTimer) {
        PomodoroService.start(context, timer)
    }

    fun startAdHoc(context: Context, name: String, minutes: Int, linkedHabitId: Long? = null) {
        PomodoroService.startAdHoc(
            context = context,
            name = name,
            durationSeconds = minutes * 60,
            linkedHabitId = linkedHabitId
        )
    }

    fun pauseTimer(context: Context) {
        PomodoroService.pause(context)
    }

    fun resumeTimer(context: Context) {
        PomodoroService.resume(context)
    }

    fun endTimer(context: Context) {
        PomodoroService.end(context)
    }

    fun addTime(context: Context, seconds: Int) {
        PomodoroService.addTime(context, seconds)
    }

    companion object {
        fun provideFactory(
            pomodoroRepository: PomodoroRepository,
            habitRepository: HabitRepository
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return PomodoroViewModel(pomodoroRepository, habitRepository) as T
            }
        }
    }
}

