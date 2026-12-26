package com.personalvault.domain.alarm.puzzle

import com.personalvault.domain.alarm.model.ChallengeDifficulty
import kotlin.random.Random

/**
 * Represents a generated arithmetic puzzle and its positive integer solution.
 */
data class MathProblem(
    val expression: String,
    val answer: Int
)

/**
 * Pure-Kotlin generator for arithmetic dismissal challenges scaled by [ChallengeDifficulty].
 */
class MathPuzzleGenerator(
    private val random: Random = Random.Default
) {

    /**
     * Generates a [MathProblem] whose [MathProblem.answer] is guaranteed to be a positive integer.
     */
    fun generate(difficulty: ChallengeDifficulty): MathProblem = when (difficulty) {
        ChallengeDifficulty.EASY -> generateEasy()
        ChallengeDifficulty.MEDIUM -> generateMedium()
        ChallengeDifficulty.HARD -> generateHard()
    }

    private fun generateEasy(): MathProblem {
        val useAddition = random.nextBoolean()
        return if (useAddition) {
            val a = random.nextInt(10, 50)
            val b = random.nextInt(10, 50)
            MathProblem(expression = "$a + $b", answer = a + b)
        } else {
            val a = random.nextInt(25, 95)
            val maxSubtrahend = (a - 5).coerceAtMost(49)
            val b = random.nextInt(10, maxSubtrahend + 1)
            MathProblem(expression = "$a - $b", answer = a - b)
        }
    }

    private fun generateMedium(): MathProblem {
        val a = random.nextInt(3, 13)
        val b = random.nextInt(3, 13)
        val product = a * b
        val useAddition = product <= 15 || random.nextBoolean()
        return if (useAddition) {
            val c = random.nextInt(10, 50)
            MathProblem(expression = "($a × $b) + $c", answer = product + c)
        } else {
            val maxSubtrahend = (product - 1).coerceAtMost(49)
            val c = random.nextInt(5, maxSubtrahend + 1)
            MathProblem(expression = "($a × $b) - $c", answer = product - c)
        }
    }

    private fun generateHard(): MathProblem {
        val a = random.nextInt(11, 20)
        val b = random.nextInt(6, 15)
        val product = a * b
        val useAddition = random.nextBoolean()
        return if (useAddition) {
            val c = random.nextInt(15, 76)
            MathProblem(expression = "($a × $b) + $c", answer = product + c)
        } else {
            val maxSubtrahend = (product - 1).coerceAtMost(75)
            val c = random.nextInt(15, maxSubtrahend + 1)
            MathProblem(expression = "($a × $b) - $c", answer = product - c)
        }
    }

    companion object {
        private val defaultGenerator = MathPuzzleGenerator()

        /**
         * Convenience entry point using [Random.Default].
         */
        fun generate(difficulty: ChallengeDifficulty): MathProblem =
            defaultGenerator.generate(difficulty)
    }
}

