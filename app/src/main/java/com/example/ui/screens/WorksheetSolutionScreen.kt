package com.example.ui.screens

import android.graphics.BitmapFactory
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.MathProblemItem
import com.example.data.model.PracticeMode
import com.example.data.model.SolutionStep
import com.example.data.model.WorksheetSession
import com.example.ui.StepMathUiState
import com.example.ui.theme.JetBrainsMonoFontFamily
import kotlin.math.roundToInt

@Composable
fun WorksheetSolutionScreen(
    state: StepMathUiState,
    isExpanded: Boolean,
    onSelectProblem: (Int) -> Unit,
    onCycleProblem: (Int) -> Unit,
    onSolveSelected: (Int) -> Unit,
    onSolveAll: () -> Unit,
    onGeneratePractice: (MathProblemItem, PracticeMode) -> Unit,
    onGoToCapture: () -> Unit,
    modifier: Modifier = Modifier
) {
    val worksheet = state.activeWorksheet
    if (worksheet == null || worksheet.problems.isEmpty()) {
        EmptyWorksheetState(onGoToCapture = onGoToCapture, modifier = modifier)
        return
    }

    val selectedProblem = state.selectedProblem ?: worksheet.problems.first()
    val pendingCount = worksheet.problems.count { !it.isSolved }

    if (isExpanded) {
        Row(
            modifier = modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Column(
                modifier = Modifier
                    .weight(0.45f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                WorksheetHeaderAndImageCard(
                    worksheet = worksheet,
                    selectedIndex = state.selectedProblemIndex,
                    pendingCount = pendingCount,
                    onSelectProblem = onSelectProblem,
                    onSolveAll = onSolveAll
                )
            }
            Column(
                modifier = Modifier
                    .weight(0.55f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                ProblemCyclerBar(
                    problems = worksheet.problems,
                    selectedIndex = state.selectedProblemIndex,
                    onSelectProblem = onSelectProblem,
                    onCycleProblem = onCycleProblem
                )
                ProblemDetailCard(
                    problem = selectedProblem,
                    onSolveNow = { onSolveSelected(state.selectedProblemIndex) },
                    onGenerateSimilar = { onGeneratePractice(selectedProblem, PracticeMode.SIMILAR) },
                    onGenerateChallenge = { onGeneratePractice(selectedProblem, PracticeMode.CHALLENGE) }
                )
            }
        }
    } else {
        Column(
            modifier = modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (worksheet.imagePath != null || worksheet.problems.size > 1) {
                    WorksheetHeaderAndImageCard(
                        worksheet = worksheet,
                        selectedIndex = state.selectedProblemIndex,
                        pendingCount = pendingCount,
                        onSelectProblem = onSelectProblem,
                        onSolveAll = onSolveAll
                    )
                }
                if (worksheet.problems.size > 1) {
                    ProblemCyclerBar(
                        problems = worksheet.problems,
                        selectedIndex = state.selectedProblemIndex,
                        onSelectProblem = onSelectProblem,
                        onCycleProblem = onCycleProblem
                    )
                }
                ProblemDetailCard(
                    problem = selectedProblem,
                    onSolveNow = { onSolveSelected(state.selectedProblemIndex) },
                    onGenerateSimilar = { onGeneratePractice(selectedProblem, PracticeMode.SIMILAR) },
                    onGenerateChallenge = { onGeneratePractice(selectedProblem, PracticeMode.CHALLENGE) }
                )
            }
        }
    }
}

@Composable
private fun WorksheetHeaderAndImageCard(
    worksheet: WorksheetSession,
    selectedIndex: Int,
    pendingCount: Int,
    onSelectProblem: (Int) -> Unit,
    onSolveAll: () -> Unit
) {
    ElevatedCard(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = worksheet.title,
                        style = MaterialTheme.typography.titleLarge
                    )
                    Text(
                        text = "${worksheet.problems.size} detected • Ordered Left → Right, Top → Bottom",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(
                        text = "${worksheet.solvedCount}/${worksheet.problems.size} solved",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }

            if (worksheet.imagePath != null) {
                WorksheetBoundingBoxPreview(
                    imagePath = worksheet.imagePath,
                    problems = worksheet.problems,
                    selectedIndex = selectedIndex,
                    onSelectProblem = onSelectProblem
                )
            }

            if (worksheet.problems.size > 1 && pendingCount > 0) {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                    shape = MaterialTheme.shapes.medium
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Multiple problems found! Tap any numbered problem to solve just that one, or solve every problem on the sheet in order.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Button(
                            onClick = onSolveAll,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("solve_all_problems_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.DoneAll,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(stringResource(R.string.action_solve_all))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WorksheetBoundingBoxPreview(
    imagePath: String,
    problems: List<MathProblemItem>,
    selectedIndex: Int,
    onSelectProblem: (Int) -> Unit
) {
    val bitmap = remember(imagePath) {
        BitmapFactory.decodeFile(imagePath)
    } ?: return

    val aspect = (bitmap.width.toFloat() / bitmap.height.toFloat()).coerceIn(0.45f, 2.2f)
    val primaryColor = MaterialTheme.colorScheme.primary
    val solvedColor = MaterialTheme.colorScheme.tertiary
    val amberColor = MaterialTheme.colorScheme.secondary

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(aspect)
            .clip(MaterialTheme.shapes.medium)
    ) {
        val widthPx = constraints.maxWidth.toFloat()
        val heightPx = constraints.maxHeight.toFloat()

        Image(
            bitmap = bitmap.asImageBitmap(),
            contentDescription = "Captured worksheet with detected problems",
            contentScale = ContentScale.FillBounds,
            modifier = Modifier.fillMaxSize()
        )

        Canvas(modifier = Modifier.fillMaxSize()) {
            problems.forEachIndexed { idx, item ->
                val isSelected = idx == selectedIndex
                val left = (item.box.left / 1000f) * size.width
                val top = (item.box.top / 1000f) * size.height
                val boxW = ((item.box.right - item.box.left) / 1000f) * size.width
                val boxH = ((item.box.bottom - item.box.top) / 1000f) * size.height
                val strokeColor = when {
                    isSelected -> primaryColor
                    item.isSolved -> solvedColor
                    else -> amberColor
                }
                drawRect(
                    color = strokeColor.copy(alpha = if (isSelected) 0.16f else 0.08f),
                    topLeft = Offset(left, top),
                    size = Size(boxW, boxH)
                )
                drawRect(
                    color = strokeColor,
                    topLeft = Offset(left, top),
                    size = Size(boxW, boxH),
                    style = Stroke(width = if (isSelected) 6f else 3f)
                )
            }
        }

        val density = LocalDensity.current
        val badgeTouchPx = with(density) { 48.dp.toPx() }
        val maxXPx = (widthPx - badgeTouchPx).roundToInt().coerceAtLeast(0)
        val maxYPx = (heightPx - badgeTouchPx).roundToInt().coerceAtLeast(0)

        problems.forEachIndexed { idx, item ->
            val isSelected = idx == selectedIndex
            val xPx = ((item.box.left / 1000f) * widthPx).roundToInt().coerceIn(0, maxXPx)
            val yPx = ((item.box.top / 1000f) * heightPx).roundToInt().coerceIn(0, maxYPx)
            Box(
                modifier = Modifier
                    .offset { IntOffset(xPx, yPx) }
                    .size(48.dp)
                    .clickable { onSelectProblem(idx) }
                    .testTag("worksheet_box_badge_${item.orderIndex}"),
                contentAlignment = Alignment.TopStart
            ) {
                Surface(
                    shape = CircleShape,
                    color = when {
                        isSelected -> primaryColor
                        item.isSolved -> solvedColor
                        else -> amberColor
                    },
                    shadowElevation = 3.dp,
                    modifier = Modifier.size(28.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "${item.orderIndex}",
                            color = MaterialTheme.colorScheme.onPrimary,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ProblemCyclerBar(
    problems: List<MathProblemItem>,
    selectedIndex: Int,
    onSelectProblem: (Int) -> Unit,
    onCycleProblem: (Int) -> Unit
) {
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { onCycleProblem(-1) },
                    modifier = Modifier.testTag("prev_problem_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = stringResource(R.string.cd_prev_problem)
                    )
                }

                Text(
                    text = "Problem ${selectedIndex + 1} of ${problems.size}",
                    style = MaterialTheme.typography.titleMedium
                )

                IconButton(
                    onClick = { onCycleProblem(1) },
                    modifier = Modifier.testTag("next_problem_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = stringResource(R.string.cd_next_problem)
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                problems.forEachIndexed { idx, item ->
                    FilterChip(
                        selected = idx == selectedIndex,
                        onClick = { onSelectProblem(idx) },
                        leadingIcon = if (item.isSolved) {
                            {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        } else null,
                        label = { Text("#${item.orderIndex}") },
                        modifier = Modifier.testTag("problem_pill_${item.orderIndex}")
                    )
                }
            }
        }
    }
}

@Composable
private fun ProblemDetailCard(
    problem: MathProblemItem,
    onSolveNow: () -> Unit,
    onGenerateSimilar: () -> Unit,
    onGenerateChallenge: () -> Unit
) {
    ElevatedCard(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = problem.subject,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = problem.gradeLevel,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
                Text(
                    text = "#${problem.orderIndex}",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = problem.problemText,
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontFamily = JetBrainsMonoFontFamily
                    ),
                    modifier = Modifier.padding(14.dp)
                )
            }

            if (!problem.isSolved) {
                Button(
                    onClick = onSolveNow,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("solve_selected_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Solve Problem #${problem.orderIndex} Step-by-Step")
                }
            }

            AnimatedVisibility(visible = problem.isSolved) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (problem.conceptSummary.isNotBlank()) {
                        Text(
                            text = problem.conceptSummary,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    if (problem.commonCoreNote.isNotBlank()) {
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Lightbulb,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.size(20.dp)
                                )
                                Column {
                                    Text(
                                        text = "Common Core Strategy",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                    Text(
                                        text = problem.commonCoreNote,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                }
                            }
                        }
                    }

                    Text(
                        text = "Step-by-Step Work",
                        style = MaterialTheme.typography.titleMedium
                    )

                    problem.steps.forEach { step ->
                        SolutionStepCard(step = step)
                    }

                    Surface(
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Final Answer",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                            Text(
                                text = problem.finalAnswer,
                                style = MaterialTheme.typography.headlineSmall.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                        }
                    }
                }
            }

            // Practice problem actions available even if user wants a practice variant BEFORE solving!
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Practice From This Problem",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FilledTonalButton(
                        onClick = onGenerateSimilar,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("generate_similar_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.action_similar_problem))
                    }

                    OutlinedButton(
                        onClick = onGenerateChallenge,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("generate_challenge_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Psychology,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.action_challenge_mode))
                    }
                }
            }
        }
    }
}

@Composable
fun SolutionStepCard(
    step: SolutionStep,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.primary
                ) {
                    Text(
                        text = "Step ${step.stepNumber}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                if (step.ruleOrConcept.isNotBlank()) {
                    Text(
                        text = step.ruleOrConcept,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            if (step.expression.isNotBlank()) {
                Text(
                    text = step.expression,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Text(
                text = step.explanation,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun EmptyWorksheetState(
    onGoToCapture: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.widthIn(max = 360.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(64.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(30.dp)
                    )
                }
            }
            Text(
                text = "No Active Worksheet Yet",
                style = MaterialTheme.typography.titleLarge,
                textAlign = TextAlign.Center
            )
            Text(
                text = "Take a picture, upload a worksheet, or enter an equation on the Solve tab to view step-by-step solutions.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Button(
                onClick = onGoToCapture,
                modifier = Modifier
                    .height(48.dp)
                    .testTag("empty_worksheet_go_solve_button")
            ) {
                Text("Go to Solve")
            }
        }
    }
}
