package com.example.ai

import android.graphics.Bitmap
import android.util.Log
import com.example.data.model.GradeBand
import com.example.data.model.MathProblemItem
import com.example.data.model.NormalizedBox
import com.example.data.model.PracticeMode
import com.example.data.model.PracticeProblemItem
import com.example.data.model.SolutionStep
import com.example.data.model.sortProblemsLeftToRightTopToBottom
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject

private const val TAG = "StepMathAi"
private const val AI_MODEL_NAME = "gemini-3.8-flash"
private const val AI_TIMEOUT_MS = 60_000L

data class WorksheetDetectionResult(
    val title: String,
    val problems: List<MathProblemItem>
)

interface MathSolverAiService {
    suspend fun detectWorksheetProblems(
        bitmap: Bitmap,
        gradeBand: GradeBand
    ): WorksheetDetectionResult

    suspend fun solveProblem(
        problemText: String,
        bitmap: Bitmap?,
        gradeBand: GradeBand,
        includeCommonCore: Boolean,
        orderIndex: Int = 1,
        box: NormalizedBox = NormalizedBox(0, 0, 1000, 1000)
    ): MathProblemItem

    suspend fun solveWorksheetBatch(
        bitmap: Bitmap,
        problems: List<MathProblemItem>,
        gradeBand: GradeBand,
        includeCommonCore: Boolean
    ): List<MathProblemItem>

    suspend fun generatePracticeProblem(
        sourceProblem: MathProblemItem,
        mode: PracticeMode,
        gradeBand: GradeBand,
        includeCommonCore: Boolean
    ): PracticeProblemItem
}

class FirebaseMathSolverAiService : MathSolverAiService {

    private val stepSchema = Schema.obj(
        properties = mapOf(
            "stepNumber" to Schema.integer(description = "1-based step index"),
            "expression" to Schema.string(description = "Mathematical expression or visual work at this step"),
            "explanation" to Schema.string(description = "Clear student-friendly explanation of why and how this step works"),
            "ruleOrConcept" to Schema.string(description = "Short label for the math rule, property, or Common Core strategy used")
        )
    )

    private val detectWorksheetSchema = Schema.obj(
        properties = mapOf(
            "worksheetTitle" to Schema.string(description = "Short descriptive title for the math problem or worksheet"),
            "problems" to Schema.array(
                description = "All distinct math problems found in the image",
                items = Schema.obj(
                    properties = mapOf(
                        "problemText" to Schema.string(description = "Exact transcribed math problem or word problem"),
                        "subject" to Schema.string(description = "Math subject such as Arithmetic, Common Core, Algebra, Geometry, Trigonometry, Calculus, or College Algebra"),
                        "gradeLevel" to Schema.string(description = "Estimated grade level, e.g., Grade 2, Grade 5, Geometry, AP Calculus, College Algebra"),
                        "boxTop" to Schema.integer(description = "Normalized top edge 0..1000"),
                        "boxLeft" to Schema.integer(description = "Normalized left edge 0..1000"),
                        "boxBottom" to Schema.integer(description = "Normalized bottom edge 0..1000"),
                        "boxRight" to Schema.integer(description = "Normalized right edge 0..1000")
                    )
                )
            )
        )
    )

    private val singleSolutionSchema = Schema.obj(
        properties = mapOf(
            "problemText" to Schema.string(description = "Clean statement of the solved math problem"),
            "subject" to Schema.string(description = "Math topic or course"),
            "gradeLevel" to Schema.string(description = "Estimated US grade level or College Algebra"),
            "conceptSummary" to Schema.string(description = "One-sentence summary of the core concept"),
            "commonCoreNote" to Schema.string(description = "Optional Common Core conceptual framing such as number bonds, area model, or tape diagram; empty string if not applicable"),
            "steps" to Schema.array(
                items = stepSchema,
                description = "Complete ordered solution steps showing all work"
            ),
            "finalAnswer" to Schema.string(description = "Final simplified answer with units if applicable")
        )
    )

    private val batchSolutionSchema = Schema.obj(
        properties = mapOf(
            "solutions" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "orderIndex" to Schema.integer(description = "1-based index matching the requested problem"),
                        "problemText" to Schema.string(description = "Clean problem statement"),
                        "subject" to Schema.string(description = "Math topic"),
                        "gradeLevel" to Schema.string(description = "Estimated US grade level"),
                        "conceptSummary" to Schema.string(description = "One-sentence summary of the core concept"),
                        "commonCoreNote" to Schema.string(description = "Common Core strategy note if helpful, else empty string"),
                        "steps" to Schema.array(items = stepSchema),
                        "finalAnswer" to Schema.string(description = "Final simplified answer")
                    )
                )
            )
        )
    )

    private val practiceSchema = Schema.obj(
        properties = mapOf(
            "generatedProblemText" to Schema.string(description = "The newly created practice problem"),
            "transformationNote" to Schema.string(description = "Brief explanation of how values or structure were changed"),
            "hint" to Schema.string(description = "Helpful first-step hint for the student"),
            "steps" to Schema.array(items = stepSchema),
            "finalAnswer" to Schema.string(description = "Final answer for the generated practice problem")
        )
    )

    private val detectModel by lazy {
        Firebase.ai.generativeModel(
            modelName = AI_MODEL_NAME,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = detectWorksheetSchema
                temperature = 0.1f
            }
        )
    }

    private val singleSolveModel by lazy {
        Firebase.ai.generativeModel(
            modelName = AI_MODEL_NAME,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = singleSolutionSchema
                temperature = 0.2f
            }
        )
    }

    private val batchSolveModel by lazy {
        Firebase.ai.generativeModel(
            modelName = AI_MODEL_NAME,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = batchSolutionSchema
                temperature = 0.2f
            }
        )
    }

    private val practiceModel by lazy {
        Firebase.ai.generativeModel(
            modelName = AI_MODEL_NAME,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = practiceSchema
                temperature = 0.45f
            }
        )
    }

    override suspend fun detectWorksheetProblems(
        bitmap: Bitmap,
        gradeBand: GradeBand
    ): WorksheetDetectionResult {
        return runWithAiGuards("detectWorksheetProblems") {
            val prompt = buildString {
                appendLine("Inspect this math worksheet or problem image carefully.")
                appendLine("Identify EVERY distinct math problem visible (arithmetic, Common Core diagrams/word problems, algebra, geometry, trigonometry, pre-calculus, calculus, or college algebra).")
                appendLine("For each problem, transcribe the exact problem text (including given equations, diagram labels, or word problem details) and provide normalized bounding box coordinates from 0 to 1000 (top, left, bottom, right).")
                appendLine("Learning context: ${gradeBand.promptGuidance}")
                appendLine("If no math problem is visible, return an empty problems array.")
            }

            val response = detectModel.generateContent(
                content {
                    image(bitmap)
                    text(prompt)
                }
            )
            val jsonText = response.text ?: throw IllegalStateException("Empty response from AI.")
            val root = JSONObject(jsonText)
            val title = root.optString("worksheetTitle", "Math Worksheet").ifBlank { "Math Worksheet" }
            val array = root.optJSONArray("problems") ?: JSONArray()

            val detected = (0 until array.length()).map { idx ->
                val obj = array.getJSONObject(idx)
                val box = NormalizedBox(
                    top = obj.optInt("boxTop", 0),
                    left = obj.optInt("boxLeft", 0),
                    bottom = obj.optInt("boxBottom", 1000),
                    right = obj.optInt("boxRight", 1000)
                ).clamped()
                MathProblemItem(
                    orderIndex = idx + 1,
                    box = box,
                    problemText = obj.optString("problemText", "").trim(),
                    subject = obj.optString("subject", "Mathematics"),
                    gradeLevel = obj.optString("gradeLevel", gradeBand.label),
                    isSolved = false,
                    steps = emptyList(),
                    finalAnswer = "",
                    conceptSummary = "",
                    commonCoreNote = ""
                )
            }.filter { it.problemText.isNotBlank() }

            WorksheetDetectionResult(
                title = title,
                problems = sortProblemsLeftToRightTopToBottom(detected)
            )
        }
    }

    override suspend fun solveProblem(
        problemText: String,
        bitmap: Bitmap?,
        gradeBand: GradeBand,
        includeCommonCore: Boolean,
        orderIndex: Int,
        box: NormalizedBox
    ): MathProblemItem {
        return runWithAiGuards("solveProblem") {
            val prompt = buildString {
                appendLine("You are an expert US K-12 and College Algebra math tutor.")
                appendLine("Solve the following problem completely, showing EVERY intermediate algebraic, arithmetic, geometric, or calculus step and explaining why each step is performed.")
                appendLine("Problem: $problemText")
                appendLine("Target explanation level: ${gradeBand.promptGuidance}")
                if (includeCommonCore) {
                    appendLine("When helpful (especially for Pre-K through 8th grade), include a concise Common Core strategy note (e.g., making tens, number bonds, area model, tape diagram, decomposing numbers) in commonCoreNote.")
                } else {
                    appendLine("Set commonCoreNote to an empty string unless strictly required by the problem wording.")
                }
                appendLine("Do not skip steps or jump directly to the answer. Verify arithmetic and signs carefully.")
            }

            val response = singleSolveModel.generateContent(
                content {
                    if (bitmap != null) {
                        image(bitmap)
                    }
                    text(prompt)
                }
            )
            val jsonText = response.text ?: throw IllegalStateException("Empty response from AI.")
            val root = JSONObject(jsonText)
            MathProblemItem(
                orderIndex = orderIndex,
                box = box,
                problemText = root.optString("problemText", problemText).ifBlank { problemText },
                subject = root.optString("subject", "Mathematics"),
                gradeLevel = root.optString("gradeLevel", gradeBand.label),
                isSolved = true,
                steps = parseSteps(root.optJSONArray("steps")),
                finalAnswer = root.optString("finalAnswer", ""),
                conceptSummary = root.optString("conceptSummary", ""),
                commonCoreNote = root.optString("commonCoreNote", "")
            )
        }
    }

    override suspend fun solveWorksheetBatch(
        bitmap: Bitmap,
        problems: List<MathProblemItem>,
        gradeBand: GradeBand,
        includeCommonCore: Boolean
    ): List<MathProblemItem> {
        if (problems.isEmpty()) return emptyList()
        val ordered = sortProblemsLeftToRightTopToBottom(problems)
        val resultList = mutableListOf<MathProblemItem>()

        // Chunk in batches of up to 5 problems to keep JSON responses thorough and within timeout.
        val chunks = ordered.chunked(5)
        for (chunk in chunks) {
            val solvedChunk = runWithAiGuards("solveWorksheetBatch") {
                val prompt = buildString {
                    appendLine("Solve ALL of the numbered problems listed below from the attached worksheet image, showing complete step-by-step work and clear student explanations for each.")
                    appendLine("Target level: ${gradeBand.promptGuidance}")
                    if (includeCommonCore) {
                        appendLine("Include a helpful Common Core conceptual strategy in commonCoreNote when applicable for K-8 problems.")
                    }
                    appendLine("Problems in left-to-right, top-to-bottom order:")
                    chunk.forEach { item ->
                        appendLine("#${item.orderIndex}: ${item.problemText}")
                    }
                }
                val response = batchSolveModel.generateContent(
                    content {
                        image(bitmap)
                        text(prompt)
                    }
                )
                val jsonText = response.text ?: throw IllegalStateException("Empty batch response from AI.")
                val root = JSONObject(jsonText)
                val solutionsArr = root.optJSONArray("solutions") ?: JSONArray()
                val byOrder = mutableMapOf<Int, JSONObject>()
                for (i in 0 until solutionsArr.length()) {
                    val obj = solutionsArr.getJSONObject(i)
                    byOrder[obj.optInt("orderIndex", -1)] = obj
                }

                chunk.mapIndexed { idx, original ->
                    val matched = byOrder[original.orderIndex]
                        ?: if (idx < solutionsArr.length()) solutionsArr.getJSONObject(idx) else null
                    if (matched != null) {
                        original.copy(
                            problemText = matched.optString("problemText", original.problemText).ifBlank { original.problemText },
                            subject = matched.optString("subject", original.subject),
                            gradeLevel = matched.optString("gradeLevel", original.gradeLevel),
                            isSolved = true,
                            steps = parseSteps(matched.optJSONArray("steps")),
                            finalAnswer = matched.optString("finalAnswer", ""),
                            conceptSummary = matched.optString("conceptSummary", ""),
                            commonCoreNote = matched.optString("commonCoreNote", "")
                        )
                    } else {
                        original
                    }
                }
            }
            resultList.addAll(solvedChunk)
        }
        return resultList
    }

    override suspend fun generatePracticeProblem(
        sourceProblem: MathProblemItem,
        mode: PracticeMode,
        gradeBand: GradeBand,
        includeCommonCore: Boolean
    ): PracticeProblemItem {
        return runWithAiGuards("generatePracticeProblem") {
            val prompt = buildString {
                appendLine("Create one new practice math problem based on this reference problem:")
                appendLine("Original problem: ${sourceProblem.problemText}")
                appendLine("Subject: ${sourceProblem.subject} (${sourceProblem.gradeLevel})")
                appendLine("Target level: ${gradeBand.promptGuidance}")
                if (mode == PracticeMode.SIMILAR) {
                    appendLine("MODE: SIMILAR PRACTICE.")
                    appendLine("Keep the exact same mathematical structure, operations, and difficulty, but replace the numbers/variables with fresh values so the student can practice the same skill.")
                } else {
                    appendLine("MODE: CHALLENGE / TEST-LIKE RESTRUCTURING.")
                    appendLine("Keep the fundamental mathematical concept and underlying calculation equivalent or directly related, but REARRANGE or obfuscate the surface structure to test deeper understanding.")
                    appendLine("Examples of restructuring: '4 + 4' can become '(2 * 2) + 4'; '2x + 6 = 14' can become '2(x + 3) = 10 + 4'; 'd/dx (x^3 + 2x)' can become 'd/dx (x(x^2 + 2))'.")
                    appendLine("Clearly explain the structural transformation in transformationNote.")
                }
                if (includeCommonCore) {
                    appendLine("Include clear step-by-step pedagogical reasoning (and Common Core strategy if relevant).")
                }
                appendLine("Provide a first-step hint, complete step-by-step solution, and verified finalAnswer.")
            }

            val response = practiceModel.generateContent(prompt)
            val jsonText = response.text ?: throw IllegalStateException("Empty practice response from AI.")
            val root = JSONObject(jsonText)
            PracticeProblemItem(
                sourceProblemId = sourceProblem.id,
                mode = mode,
                originalProblemText = sourceProblem.problemText,
                generatedProblemText = root.optString("generatedProblemText", ""),
                transformationNote = root.optString("transformationNote", ""),
                hint = root.optString("hint", ""),
                steps = parseSteps(root.optJSONArray("steps")),
                finalAnswer = root.optString("finalAnswer", "")
            )
        }
    }

    private fun parseSteps(array: JSONArray?): List<SolutionStep> {
        if (array == null) return emptyList()
        return (0 until array.length()).map { index ->
            val obj = array.getJSONObject(index)
            SolutionStep(
                stepNumber = obj.optInt("stepNumber", index + 1),
                expression = obj.optString("expression", ""),
                explanation = obj.optString("explanation", ""),
                ruleOrConcept = obj.optString("ruleOrConcept", "")
            )
        }
    }

    private suspend fun <T> runWithAiGuards(operation: String, block: suspend () -> T): T {
        return try {
            withTimeout(AI_TIMEOUT_MS) {
                block()
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "$operation timed out after ${AI_TIMEOUT_MS}ms", e)
            throw IllegalStateException("Request timed out after 60 seconds. Please try again.", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "$operation failed", e)
            throw IllegalStateException(
                e.localizedMessage ?: "Unable to process math request right now.",
                e
            )
        }
    }
}
