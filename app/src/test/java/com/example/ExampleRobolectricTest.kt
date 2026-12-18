package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.StepMathJsonCodec
import com.example.data.model.GradeBand
import com.example.data.model.MathProblemItem
import com.example.data.model.NormalizedBox
import com.example.data.model.SolutionStep
import com.example.data.model.WorksheetSession
import com.example.ui.StepMathUiState
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.SolveHomeScreen
import com.example.ui.screens.WorksheetSolutionScreen
import com.example.ui.theme.StepMathTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `read app name string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("StepMath", appName)
    }

    @Test
    fun `solution steps round trip through json codec`() {
        val steps = listOf(
            SolutionStep(
                stepNumber = 1,
                expression = "2x + 4 = 10",
                explanation = "Start with the original linear equation.",
                ruleOrConcept = "Given"
            ),
            SolutionStep(
                stepNumber = 2,
                expression = "2x = 6",
                explanation = "Subtract 4 from both sides.",
                ruleOrConcept = "Subtraction Property of Equality"
            )
        )
        val encoded = StepMathJsonCodec.encodeSteps(steps)
        val decoded = StepMathJsonCodec.decodeSteps(encoded)
        assertEquals(steps, decoded)
    }

    @Test
    fun `solve home screen renders primary actions`() {
        composeTestRule.setContent {
            StepMathTheme {
                SolveHomeScreen(
                    state = StepMathUiState(),
                    isExpanded = false,
                    onTakePhoto = {},
                    onUploadPhoto = {},
                    onEquationChange = {},
                    onSolveTyped = {},
                    onGradeBandSelected = {},
                    onToggleCommonCore = {},
                    onOpenWorksheet = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("take_photo_button").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("upload_photo_button").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("solve_typed_button").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `multi problem worksheet displays solve all and problem cycler`() {
        val session = WorksheetSession(
            id = 1L,
            title = "Algebra Practice Sheet",
            imagePath = null,
            gradeBand = GradeBand.HIGH_SCHOOL,
            createdAt = 1_700_000_000_000L,
            problems = listOf(
                MathProblemItem(
                    id = 10L,
                    worksheetId = 1L,
                    orderIndex = 1,
                    box = NormalizedBox(50, 50, 200, 400),
                    problemText = "4 + 4",
                    subject = "Arithmetic",
                    gradeLevel = "Grade 2",
                    isSolved = true,
                    steps = listOf(
                        SolutionStep(1, "4 + 4 = 8", "Combine two groups of 4.", "Doubles Fact")
                    ),
                    finalAnswer = "8",
                    conceptSummary = "Adding equal groups.",
                    commonCoreNote = "Doubles fact"
                ),
                MathProblemItem(
                    id = 11L,
                    worksheetId = 1L,
                    orderIndex = 2,
                    box = NormalizedBox(50, 500, 200, 900),
                    problemText = "2x + 6 = 14",
                    subject = "Algebra",
                    gradeLevel = "Grade 8",
                    isSolved = false,
                    steps = emptyList(),
                    finalAnswer = "",
                    conceptSummary = "",
                    commonCoreNote = ""
                )
            )
        )

        composeTestRule.setContent {
            StepMathTheme {
                WorksheetSolutionScreen(
                    state = StepMathUiState(activeWorksheet = session, selectedProblemIndex = 0),
                    isExpanded = false,
                    onSelectProblem = {},
                    onCycleProblem = {},
                    onSolveSelected = {},
                    onSolveAll = {},
                    onGeneratePractice = { _, _ -> },
                    onGoToCapture = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("solve_all_problems_button").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("prev_problem_button").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("next_problem_button").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("4 + 4 = 8").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `history tab displays scanned sheet and full saved work output`() {
        val scannedSession = WorksheetSession(
            id = 101L,
            title = "Scanned Calculus Homework",
            imagePath = "/tmp/nonexistent_scan.jpg",
            gradeBand = GradeBand.HIGH_SCHOOL,
            createdAt = 1_700_000_000_000L,
            problems = listOf(
                MathProblemItem(
                    id = 1L,
                    worksheetId = 101L,
                    orderIndex = 1,
                    box = NormalizedBox(10, 10, 200, 400),
                    problemText = "d/dx (x^2)",
                    subject = "Calculus",
                    gradeLevel = "AP Calculus",
                    isSolved = true,
                    steps = listOf(
                        SolutionStep(
                            stepNumber = 1,
                            expression = "2 * x^(2 - 1)",
                            explanation = "Apply the power rule by bringing the exponent down and subtracting 1.",
                            ruleOrConcept = "Power Rule"
                        )
                    ),
                    finalAnswer = "2x",
                    conceptSummary = "Power rule differentiation.",
                    commonCoreNote = ""
                )
            )
        )
        val typedSession = WorksheetSession(
            id = 102L,
            title = "Typed Linear Equation",
            imagePath = null,
            gradeBand = GradeBand.GRADES_6_TO_8,
            createdAt = 1_699_000_000_000L,
            problems = listOf(
                MathProblemItem(
                    id = 2L,
                    worksheetId = 102L,
                    orderIndex = 1,
                    box = NormalizedBox(0, 0, 1000, 1000),
                    problemText = "3x = 12",
                    subject = "Algebra",
                    gradeLevel = "Grade 7",
                    isSolved = true,
                    steps = listOf(
                        SolutionStep(1, "x = 12 / 3", "Divide both sides by 3.", "Division Property")
                    ),
                    finalAnswer = "x = 4",
                    conceptSummary = "Isolate variable.",
                    commonCoreNote = ""
                )
            )
        )

        composeTestRule.setContent {
            StepMathTheme {
                HistoryScreen(
                    sessions = listOf(scannedSession, typedSession),
                    isExpanded = false,
                    onOpenSession = {},
                    onDeleteSession = {},
                    onGeneratePractice = { _, _ -> },
                    onGoToSolve = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        // First item auto-expands inline to reveal saved step-by-step work & final answer
        composeTestRule.onNodeWithTag("history_card_101").assertIsDisplayed()
        composeTestRule.onNodeWithText("2 * x^(2 - 1)").assertExists()
        composeTestRule.onNodeWithTag("history_final_answer_101_1").assertExists()

        // Filter to Scanned Photos only
        composeTestRule.onNodeWithTag("history_filter_scanned").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("history_card_101").assertIsDisplayed()
        composeTestRule.onNodeWithTag("history_card_102").assertDoesNotExist()
    }
}
