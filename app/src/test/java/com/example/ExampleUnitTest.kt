package com.example

import com.example.data.model.MathProblemItem
import com.example.data.model.NormalizedBox
import com.example.data.model.sortProblemsLeftToRightTopToBottom
import org.junit.Assert.assertEquals
import org.junit.Test

class ExampleUnitTest {

    private fun stubProblem(id: Int, top: Int, left: Int): MathProblemItem =
        MathProblemItem(
            orderIndex = id,
            box = NormalizedBox(top = top, left = left, bottom = top + 80, right = left + 180),
            problemText = "Problem $id",
            subject = "Algebra",
            gradeLevel = "Grade 8",
            isSolved = false,
            steps = emptyList(),
            finalAnswer = "",
            conceptSummary = "",
            commonCoreNote = ""
        )

    @Test
    fun `sorts worksheet problems left to right then top to bottom`() {
        val unordered = listOf(
            stubProblem(id = 4, top = 420, left = 550), // Row 2 Right
            stubProblem(id = 2, top = 120, left = 520), // Row 1 Right (slightly lower than Row 1 Left)
            stubProblem(id = 3, top = 405, left = 80),  // Row 2 Left
            stubProblem(id = 1, top = 95, left = 90)    // Row 1 Left
        )

        val sorted = sortProblemsLeftToRightTopToBottom(unordered)

        assertEquals(listOf("Problem 1", "Problem 2", "Problem 3", "Problem 4"), sorted.map { it.problemText })
        assertEquals(listOf(1, 2, 3, 4), sorted.map { it.orderIndex })
    }
}
