package com.personalvault.domain.alarm.puzzle

import com.personalvault.domain.alarm.model.ChallengeDifficulty
import kotlin.random.Random

/**
 * Represents a memory-grid dismissal puzzle on a [gridSize] x [gridSize] board.
 *
 * @property gridSize Side length of the square grid (e.g. 3 for 3x3).
 * @property targetIndices Zero-based cell indices (`0 until gridSize * gridSize`) to memorize.
 */
data class MemoryGridPuzzle(
    val gridSize: Int,
    val targetIndices: Set<Int>
) {
    init {
        require(gridSize > 0) { "gridSize must be > 0, was $gridSize" }
        val totalCells = gridSize * gridSize
        require(targetIndices.all { it in 0 until totalCells }) {
            "targetIndices must be in 0 until $totalCells, was $targetIndices"
        }
    }

    /**
     * Returns `true` if and only if [selectedIndices] matches [targetIndices] exactly.
     */
    fun validateSelection(selectedIndices: Set<Int>): Boolean = selectedIndices == targetIndices
}

/**
 * Pure-Kotlin generator for memory-grid dismissal puzzles scaled by [ChallengeDifficulty].
 */
class MemoryGridGenerator(
    private val random: Random = Random.Default
) {

    /**
     * Generates a [MemoryGridPuzzle] with unique target indices for [difficulty].
     */
    fun generate(difficulty: ChallengeDifficulty): MemoryGridPuzzle {
        val (gridSize, targetCount) = when (difficulty) {
            ChallengeDifficulty.EASY -> 3 to 4
            ChallengeDifficulty.MEDIUM -> 4 to 6
            ChallengeDifficulty.HARD -> 5 to 8
        }
        val totalCells = gridSize * gridSize
        val targets = (0 until totalCells)
            .shuffled(random)
            .take(targetCount)
            .toSet()
        return MemoryGridPuzzle(
            gridSize = gridSize,
            targetIndices = targets
        )
    }

    companion object {
        private val defaultGenerator = MemoryGridGenerator()

        /**
         * Convenience entry point using [Random.Default].
         */
        fun generate(difficulty: ChallengeDifficulty): MemoryGridPuzzle =
            defaultGenerator.generate(difficulty)
    }
}

