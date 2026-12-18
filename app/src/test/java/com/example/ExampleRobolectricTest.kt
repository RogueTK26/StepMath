package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.StepMathJsonCodec
import com.example.data.model.SolutionStep
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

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
}
