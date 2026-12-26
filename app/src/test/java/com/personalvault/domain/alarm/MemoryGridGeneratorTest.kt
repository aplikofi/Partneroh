package com.personalvault.domain.alarm

import com.personalvault.domain.alarm.model.ChallengeDifficulty
import com.personalvault.domain.alarm.puzzle.MemoryGridGenerator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class MemoryGridGeneratorTest {

    @Test
    fun easyPuzzle_generates3x3GridWith4UniqueTargets() {
        val generator = MemoryGridGenerator(Random(101))
        repeat(50) {
            val puzzle = generator.generate(ChallengeDifficulty.EASY)
            assertEquals(3, puzzle.gridSize)
            assertEquals(4, puzzle.targetIndices.size)
            assertTrue(puzzle.targetIndices.all { it in 0 until 9 })
        }
    }

    @Test
    fun mediumPuzzle_generates4x4GridWith6UniqueTargets() {
        val generator = MemoryGridGenerator(Random(202))
        repeat(50) {
            val puzzle = generator.generate(ChallengeDifficulty.MEDIUM)
            assertEquals(4, puzzle.gridSize)
            assertEquals(6, puzzle.targetIndices.size)
            assertTrue(puzzle.targetIndices.all { it in 0 until 16 })
        }
    }

    @Test
    fun hardPuzzle_generates5x5GridWith8UniqueTargets() {
        val generator = MemoryGridGenerator(Random(303))
        repeat(50) {
            val puzzle = generator.generate(ChallengeDifficulty.HARD)
            assertEquals(5, puzzle.gridSize)
            assertEquals(8, puzzle.targetIndices.size)
            assertTrue(puzzle.targetIndices.all { it in 0 until 25 })
        }
    }

    @Test
    fun validateSelection_requiresExactTargetMatch() {
        val generator = MemoryGridGenerator(Random(404))
        val puzzle = generator.generate(ChallengeDifficulty.MEDIUM)
        val targets = puzzle.targetIndices

        assertTrue(puzzle.validateSelection(targets.toSet()))
        assertFalse(puzzle.validateSelection(emptySet()))
        assertFalse(puzzle.validateSelection(targets.drop(1).toSet()))

        val nonTarget = (0 until (puzzle.gridSize * puzzle.gridSize))
            .first { it !in targets }
        assertFalse(puzzle.validateSelection(targets + nonTarget))
        assertFalse(puzzle.validateSelection(targets.drop(1).toSet() + nonTarget))
    }
}

