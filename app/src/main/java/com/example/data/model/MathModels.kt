package com.example.data.model

enum class GradeBand(
    val label: String,
    val shortLabel: String,
    val promptGuidance: String
) {
    AUTO(
        label = "Auto Detect",
        shortLabel = "Auto",
        promptGuidance = "Match the natural US grade level of the problem (Pre-K through 12th grade or College Algebra)."
    ),
    PRE_K_TO_2(
        label = "Pre-K – 2nd",
        shortLabel = "K–2",
        promptGuidance = "Explain at a Pre-K to 2nd grade US Common Core level using counting strategies, ten-frames, number bonds, and place value."
    ),
    GRADES_3_TO_5(
        label = "3rd – 5th",
        shortLabel = "3–5",
        promptGuidance = "Explain at a 3rd to 5th grade US Common Core level using area models, partial products, fraction reasoning, and standard algorithms."
    ),
    GRADES_6_TO_8(
        label = "6th – 8th",
        shortLabel = "6–8",
        promptGuidance = "Explain at a 6th to 8th grade level covering ratios, proportions, rational numbers, geometry, and linear equations."
    ),
    HIGH_SCHOOL(
        label = "9th – 12th",
        shortLabel = "9–12",
        promptGuidance = "Explain at a US High School level covering Algebra I/II, Geometry proofs, Trigonometry, Pre-Calculus, and AP Calculus."
    ),
    COLLEGE_ALGEBRA(
        label = "College Algebra",
        shortLabel = "College",
        promptGuidance = "Explain at a College Algebra / Introductory Calculus level with formal algebraic rigor, domain checks, and clear justification."
    );

    companion object {
        fun fromName(name: String?): GradeBand =
            entries.firstOrNull { it.name == name } ?: AUTO
    }
}

enum class PracticeMode(val label: String, val subtitle: String) {
    SIMILAR(
        label = "Similar Problem",
        subtitle = "Same structure & skill, fresh values"
    ),
    CHALLENGE(
        label = "Challenge Mode",
        subtitle = "Restructured test-style equivalent"
    );

    companion object {
        fun fromName(name: String?): PracticeMode =
            entries.firstOrNull { it.name == name } ?: SIMILAR
    }
}

data class NormalizedBox(
    val top: Int,
    val left: Int,
    val bottom: Int,
    val right: Int
) {
    fun clamped(): NormalizedBox {
        val safeTop = top.coerceIn(0, 990)
        val safeLeft = left.coerceIn(0, 990)
        val safeBottom = bottom.coerceIn(safeTop + 10, 1000)
        val safeRight = right.coerceIn(safeLeft + 10, 1000)
        return NormalizedBox(safeTop, safeLeft, safeBottom, safeRight)
    }
}

data class SolutionStep(
    val stepNumber: Int,
    val expression: String,
    val explanation: String,
    val ruleOrConcept: String
)

data class MathProblemItem(
    val id: Long = 0L,
    val worksheetId: Long = 0L,
    val orderIndex: Int,
    val box: NormalizedBox,
    val problemText: String,
    val subject: String,
    val gradeLevel: String,
    val isSolved: Boolean,
    val steps: List<SolutionStep>,
    val finalAnswer: String,
    val conceptSummary: String,
    val commonCoreNote: String
)

data class PracticeProblemItem(
    val id: Long = 0L,
    val sourceProblemId: Long,
    val mode: PracticeMode,
    val originalProblemText: String,
    val generatedProblemText: String,
    val transformationNote: String,
    val hint: String,
    val steps: List<SolutionStep>,
    val finalAnswer: String,
    val createdAt: Long = System.currentTimeMillis()
)

data class WorksheetSession(
    val id: Long = 0L,
    val title: String,
    val imagePath: String?,
    val gradeBand: GradeBand,
    val createdAt: Long,
    val problems: List<MathProblemItem>
) {
    val solvedCount: Int get() = problems.count { it.isSolved }
}

/**
 * Sorts detected worksheet problems in natural US reading order:
 * left-to-right within each horizontal row, then top-to-bottom across rows.
 */
fun sortProblemsLeftToRightTopToBottom(items: List<MathProblemItem>): List<MathProblemItem> {
    if (items.size <= 1) {
        return items.mapIndexed { idx, item -> item.copy(orderIndex = idx + 1) }
    }

    val sortedByTop = items.sortedWith(compareBy<MathProblemItem> { it.box.top }.thenBy { it.box.left })
    val rows = mutableListOf<MutableList<MathProblemItem>>()

    for (item in sortedByTop) {
        val itemCenterY = (item.box.top + item.box.bottom) / 2
        val targetRow = rows.lastOrNull()?.let { currentRow ->
            val rowAnchor = currentRow.first()
            val rowTop = currentRow.minOf { it.box.top }
            val rowBottom = currentRow.maxOf { it.box.bottom }
            val rowCenterY = (rowTop + rowBottom) / 2
            val sameVerticalBand = kotlin.math.abs(item.box.top - rowAnchor.box.top) <= 65 ||
                kotlin.math.abs(itemCenterY - rowCenterY) <= 55
            if (sameVerticalBand) currentRow else null
        }

        if (targetRow != null) {
            targetRow.add(item)
        } else {
            rows.add(mutableListOf(item))
        }
    }

    val ordered = rows.flatMap { row ->
        row.sortedWith(compareBy<MathProblemItem> { it.box.left }.thenBy { it.box.top })
    }

    return ordered.mapIndexed { idx, item ->
        item.copy(orderIndex = idx + 1)
    }
}
