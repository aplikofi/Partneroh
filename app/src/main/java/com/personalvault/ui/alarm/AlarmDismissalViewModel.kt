package com.personalvault.ui.alarm

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.personalvault.domain.alarm.model.Alarm
import com.personalvault.domain.alarm.model.ChallengeType
import com.personalvault.domain.alarm.puzzle.MathProblem
import com.personalvault.domain.alarm.puzzle.MathPuzzleGenerator
import com.personalvault.domain.alarm.puzzle.MemoryGridGenerator
import com.personalvault.domain.alarm.puzzle.MemoryGridPuzzle
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

enum class MemoryPhase {
    MEMORIZING,
    RECALLING,
    ERROR_FEEDBACK
}

data class AlarmDismissalUiState(
    val alarm: Alarm? = null,
    val isEscalation: Boolean = false,
    val currentRound: Int = 1,
    val totalRounds: Int = 1,
    val currentMathProblem: MathProblem? = null,
    val mathInput: String = "",
    val currentMemoryPuzzle: MemoryGridPuzzle? = null,
    val memoryPhase: MemoryPhase = MemoryPhase.MEMORIZING,
    val selectedTileIndices: Set<Int> = emptySet(),
    val wrongTileIndex: Int? = null,
    val isErrorShake: Boolean = false,
    val isCompleting: Boolean = false
)

/**
 * Manages multi-round puzzle progression, interaction audio-ducking hooks, and final challenge
 * completion for [AlarmActivity].
 */
class AlarmDismissalViewModel(
    private val mathGenerator: MathPuzzleGenerator = MathPuzzleGenerator(),
    private val memoryGenerator: MemoryGridGenerator = MemoryGridGenerator()
) : ViewModel() {

    private val _uiState = MutableStateFlow(AlarmDismissalUiState())
    val uiState: StateFlow<AlarmDismissalUiState> = _uiState.asStateFlow()

    private var memoryPhaseJob: Job? = null
    private var errorFlashJob: Job? = null
    private var boundTriggerNonce: Long = -1L

    fun bindAlarm(alarm: Alarm, isEscalation: Boolean, triggerNonce: Long = 0L) {
        val current = _uiState.value
        if (current.alarm?.id == alarm.id &&
            current.isEscalation == isEscalation &&
            boundTriggerNonce == triggerNonce &&
            !current.isCompleting
        ) {
            return
        }
        boundTriggerNonce = triggerNonce
        startRound(
            alarm = alarm,
            round = 1,
            isEscalation = isEscalation
        )
    }

    fun onMathDigit(digit: Char, onInteraction: () -> Unit) {
        onInteraction()
        val state = _uiState.value
        if (state.isCompleting || !digit.isDigit()) return
        if (state.mathInput.length >= MAX_MATH_INPUT_LENGTH) return

        _uiState.value = state.copy(
            mathInput = state.mathInput + digit,
            isErrorShake = false
        )
    }

    fun onMathBackspace(onInteraction: () -> Unit) {
        onInteraction()
        val state = _uiState.value
        if (state.isCompleting || state.mathInput.isEmpty()) return

        _uiState.value = state.copy(
            mathInput = state.mathInput.dropLast(1),
            isErrorShake = false
        )
    }

    fun onMathClear(onInteraction: () -> Unit) {
        onInteraction()
        val state = _uiState.value
        if (state.isCompleting) return

        _uiState.value = state.copy(
            mathInput = "",
            isErrorShake = false
        )
    }

    fun onMathSubmit(
        onInteraction: () -> Unit,
        onAllRoundsSolved: suspend (Long) -> Unit
    ) {
        onInteraction()
        val state = _uiState.value
        if (state.isCompleting) return
        val problem = state.currentMathProblem ?: return
        val parsed = state.mathInput.toIntOrNull()

        if (parsed != null && parsed == problem.answer) {
            advanceOrComplete(onAllRoundsSolved)
        } else {
            triggerMathErrorFlash()
        }
    }

    fun onMemoryTileTap(
        index: Int,
        onInteraction: () -> Unit,
        onAllRoundsSolved: suspend (Long) -> Unit
    ) {
        onInteraction()
        val state = _uiState.value
        if (state.isCompleting || state.memoryPhase != MemoryPhase.RECALLING) return
        val puzzle = state.currentMemoryPuzzle ?: return

        if (index !in puzzle.targetIndices) {
            triggerMemoryWrongTap(wrongIndex = index)
            return
        }

        val updatedSelection = state.selectedTileIndices + index
        _uiState.value = state.copy(
            selectedTileIndices = updatedSelection,
            isErrorShake = false
        )

        if (puzzle.validateSelection(updatedSelection)) {
            advanceOrComplete(onAllRoundsSolved)
        }
    }

    fun onReplayPattern(onInteraction: () -> Unit) {
        onInteraction()
        val state = _uiState.value
        if (state.isCompleting || state.currentMemoryPuzzle == null) return

        startMemorizeCountdown(clearSelection = true)
    }

    private fun startRound(alarm: Alarm, round: Int, isEscalation: Boolean) {
        memoryPhaseJob?.cancel()
        errorFlashJob?.cancel()

        when (alarm.challengeType) {
            ChallengeType.MATH -> {
                val problem = mathGenerator.generate(alarm.challengeDifficulty)
                _uiState.value = AlarmDismissalUiState(
                    alarm = alarm,
                    isEscalation = isEscalation,
                    currentRound = round,
                    totalRounds = alarm.challengeCount,
                    currentMathProblem = problem,
                    mathInput = "",
                    currentMemoryPuzzle = null,
                    isErrorShake = false,
                    isCompleting = false
                )
            }

            ChallengeType.MEMORY_GRID -> {
                val puzzle = memoryGenerator.generate(alarm.challengeDifficulty)
                _uiState.value = AlarmDismissalUiState(
                    alarm = alarm,
                    isEscalation = isEscalation,
                    currentRound = round,
                    totalRounds = alarm.challengeCount,
                    currentMathProblem = null,
                    currentMemoryPuzzle = puzzle,
                    memoryPhase = MemoryPhase.MEMORIZING,
                    selectedTileIndices = emptySet(),
                    wrongTileIndex = null,
                    isErrorShake = false,
                    isCompleting = false
                )
                startMemorizeCountdown(clearSelection = true)
            }
        }
    }

    private fun startMemorizeCountdown(clearSelection: Boolean) {
        memoryPhaseJob?.cancel()
        _uiState.value = _uiState.value.copy(
            memoryPhase = MemoryPhase.MEMORIZING,
            selectedTileIndices = if (clearSelection) emptySet() else _uiState.value.selectedTileIndices,
            wrongTileIndex = null,
            isErrorShake = false
        )
        memoryPhaseJob = viewModelScope.launch {
            delay(MEMORIZE_DURATION_MS)
            _uiState.value = _uiState.value.copy(memoryPhase = MemoryPhase.RECALLING)
        }
    }

    private fun triggerMathErrorFlash() {
        errorFlashJob?.cancel()
        _uiState.value = _uiState.value.copy(
            mathInput = "",
            isErrorShake = true
        )
        errorFlashJob = viewModelScope.launch {
            delay(ERROR_FLASH_MS)
            _uiState.value = _uiState.value.copy(isErrorShake = false)
        }
    }

    private fun triggerMemoryWrongTap(wrongIndex: Int) {
        memoryPhaseJob?.cancel()
        errorFlashJob?.cancel()
        _uiState.value = _uiState.value.copy(
            memoryPhase = MemoryPhase.ERROR_FEEDBACK,
            wrongTileIndex = wrongIndex,
            isErrorShake = true
        )
        memoryPhaseJob = viewModelScope.launch {
            delay(ERROR_FLASH_MS)
            _uiState.value = _uiState.value.copy(
                memoryPhase = MemoryPhase.MEMORIZING,
                selectedTileIndices = emptySet(),
                wrongTileIndex = null,
                isErrorShake = false
            )
            delay(MEMORIZE_DURATION_MS)
            _uiState.value = _uiState.value.copy(memoryPhase = MemoryPhase.RECALLING)
        }
    }

    private fun advanceOrComplete(onAllRoundsSolved: suspend (Long) -> Unit) {
        val state = _uiState.value
        val alarm = state.alarm ?: return

        if (state.currentRound < state.totalRounds) {
            startRound(
                alarm = alarm,
                round = state.currentRound + 1,
                isEscalation = state.isEscalation
            )
        } else {
            memoryPhaseJob?.cancel()
            errorFlashJob?.cancel()
            _uiState.value = state.copy(isCompleting = true)
            viewModelScope.launch {
                onAllRoundsSolved(alarm.id)
            }
        }
    }

    companion object {
        private const val MEMORIZE_DURATION_MS = 2_000L
        private const val ERROR_FLASH_MS = 550L
        private const val MAX_MATH_INPUT_LENGTH = 6
    }
}

