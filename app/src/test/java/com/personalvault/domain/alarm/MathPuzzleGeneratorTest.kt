package com.personalvault.domain.alarm

import com.personalvault.domain.alarm.model.ChallengeDifficulty
import com.personalvault.domain.alarm.puzzle.MathPuzzleGenerator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class MathPuzzleGeneratorTest {

    @Test
    fun easyProblems_haveTwoOperandsAndPositiveAnswers() {
        val generator = MathPuzzleGenerator(Random(12345))
        val pattern = Regex("""^(\d+) ([+-]) (\d+)$""")

        repeat(200) {
            val problem = generator.generate(ChallengeDifficulty.EASY)
            assertTrue("Expected positive answer, got ${problem.answer}", problem.answer > 0)

            val match = pattern.matchEntire(problem.expression)
            assertTrue("Unexpected EASY expression: ${problem.expression}", match != null)
            val (leftStr, op, rightStr) = match!!.destructured
            val left = leftStr.toInt()
            val right = rightStr.toInt()
            val evaluated = if (op == "+") left + right else left - right
            assertEquals(evaluated, problem.answer)
        }
    }

    @Test
    fun mediumProblems_haveMultiplicationAndAddSubWithPositiveAnswers() {
        val generator = MathPuzzleGenerator(Random(67890))
        val pattern = Regex("""^\((\d+) × (\d+)\) ([+-]) (\d+)$""")

        repeat(200) {
            val problem = generator.generate(ChallengeDifficulty.MEDIUM)
            assertTrue("Expected positive answer, got ${problem.answer}", problem.answer > 0)

            val match = pattern.matchEntire(problem.expression)
            assertTrue("Unexpected MEDIUM expression: ${problem.expression}", match != null)
            val (aStr, bStr, op, cStr) = match!!.destructured
            val product = aStr.toInt() * bStr.toInt()
            val c = cStr.toInt()
            val evaluated = if (op == "+") product + c else product - c
            assertEquals(evaluated, problem.answer)
        }
    }

    @Test
    fun hardProblems_useLargerNumbersAndPositiveAnswers() {
        val generator = MathPuzzleGenerator(Random(99999))
        val pattern = Regex("""^\((\d+) × (\d+)\) ([+-]) (\d+)$""")

        repeat(200) {
            val problem = generator.generate(ChallengeDifficulty.HARD)
            assertTrue("Expected positive answer, got ${problem.answer}", problem.answer > 0)

            val match = pattern.matchEntire(problem.expression)
            assertTrue("Unexpected HARD expression: ${problem.expression}", match != null)
            val (aStr, bStr, op, cStr) = match!!.destructured
            val a = aStr.toInt()
            val b = bStr.toInt()
            val c = cStr.toInt()
            assertTrue("Expected larger multiplicand in HARD: $a", a >= 11)
            assertTrue("Expected larger multiplier in HARD: $b", b >= 6)
            assertTrue("Expected larger offset in HARD: $c", c >= 15)

            val evaluated = if (op == "+") (a * b) + c else (a * b) - c
            assertEquals(evaluated, problem.answer)
        }
    }
}

