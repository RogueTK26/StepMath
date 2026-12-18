package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.PracticeMode
import com.example.data.model.PracticeProblemItem
import com.example.ui.StepMathUiState
import com.example.ui.theme.JetBrainsMonoFontFamily

@Composable
fun PracticeScreen(
    state: StepMathUiState,
    isExpanded: Boolean,
    onUpdateAnswer: (String) -> Unit,
    onToggleHint: () -> Unit,
    onToggleSolution: () -> Unit,
    onGenerateNext: (PracticeMode) -> Unit,
    onOpenPractice: (PracticeProblemItem) -> Unit,
    onDeletePractice: (Long) -> Unit,
    onGoToSolve: () -> Unit,
    modifier: Modifier = Modifier
) {
    val active = state.activePractice
    val history = state.practiceHistory

    if (active == null && history.isEmpty()) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.widthIn(max = 380.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier.size(64.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Psychology,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                }
                Text(
                    text = "Adaptive Practice Studio",
                    style = MaterialTheme.typography.titleLarge,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "Open any problem on the Solve or Worksheet tab and choose Similar Problem or Challenge Mode (like 4+4 → (2×2)+4) to drill.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Button(
                    onClick = onGoToSolve,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("empty_practice_go_solve_button")
                ) {
                    Text("Scan or Enter a Problem")
                }
            }
        }
        return
    }

    if (isExpanded) {
        Row(
            modifier = modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Column(
                modifier = Modifier
                    .weight(0.6f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                val displayed = active ?: history.first()
                ActivePracticeCard(
                    practice = displayed,
                    answerInput = state.practiceAnswerInput,
                    isHintVisible = state.isPracticeHintVisible,
                    isSolutionVisible = state.isPracticeSolutionVisible,
                    onUpdateAnswer = onUpdateAnswer,
                    onToggleHint = onToggleHint,
                    onToggleSolution = onToggleSolution,
                    onGenerateNext = onGenerateNext
                )
            }
            Column(
                modifier = Modifier
                    .weight(0.4f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Saved Practice Drills (${history.size})",
                    style = MaterialTheme.typography.titleMedium
                )
                history.forEach { item ->
                    PracticeHistoryItemCard(
                        item = item,
                        isSelected = item.id == (active ?: history.first()).id,
                        onOpen = { onOpenPractice(item) },
                        onDelete = { onDeletePractice(item.id) }
                    )
                }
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
                val displayed = active ?: history.first()
                ActivePracticeCard(
                    practice = displayed,
                    answerInput = state.practiceAnswerInput,
                    isHintVisible = state.isPracticeHintVisible,
                    isSolutionVisible = state.isPracticeSolutionVisible,
                    onUpdateAnswer = onUpdateAnswer,
                    onToggleHint = onToggleHint,
                    onToggleSolution = onToggleSolution,
                    onGenerateNext = onGenerateNext
                )

                if (history.size > 1) {
                    Text(
                        text = "Saved Practice Drills",
                        style = MaterialTheme.typography.titleMedium
                    )
                    history.forEach { item ->
                        PracticeHistoryItemCard(
                            item = item,
                            isSelected = item.id == displayed.id,
                            onOpen = { onOpenPractice(item) },
                            onDelete = { onDeletePractice(item.id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ActivePracticeCard(
    practice: PracticeProblemItem,
    answerInput: String,
    isHintVisible: Boolean,
    isSolutionVisible: Boolean,
    onUpdateAnswer: (String) -> Unit,
    onToggleHint: () -> Unit,
    onToggleSolution: () -> Unit,
    onGenerateNext: (PracticeMode) -> Unit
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
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (practice.mode == PracticeMode.CHALLENGE) {
                        MaterialTheme.colorScheme.secondaryContainer
                    } else {
                        MaterialTheme.colorScheme.primaryContainer
                    }
                ) {
                    Text(
                        text = practice.mode.label,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (practice.mode == PracticeMode.CHALLENGE) {
                            MaterialTheme.colorScheme.onSecondaryContainer
                        } else {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        },
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
                Text(
                    text = practice.mode.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Text(
                text = "Based on: ${practice.originalProblemText}",
                style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = practice.generatedProblemText,
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    modifier = Modifier.padding(16.dp)
                )
            }

            if (practice.transformationNote.isNotBlank()) {
                Text(
                    text = practice.transformationNote,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            OutlinedTextField(
                value = answerInput,
                onValueChange = onUpdateAnswer,
                label = { Text("Your Scratchpad / Answer") },
                textStyle = MaterialTheme.typography.bodyLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("practice_answer_input")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onToggleHint,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("practice_hint_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Lightbulb,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (isHintVisible) "Hide Hint" else "Show Hint")
                }

                Button(
                    onClick = onToggleSolution,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("practice_reveal_solution_button")
                ) {
                    Icon(
                        imageVector = if (isSolutionVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        if (isSolutionVisible) {
                            stringResource(R.string.action_hide_solution)
                        } else {
                            stringResource(R.string.action_reveal_solution)
                        }
                    )
                }
            }

            AnimatedVisibility(visible = isHintVisible && practice.hint.isNotBlank()) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Hint: ${practice.hint}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            AnimatedVisibility(visible = isSolutionVisible) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    practice.steps.forEach { step ->
                        SolutionStepCard(step = step)
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                text = "Verified Answer",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                            Text(
                                text = practice.finalAnswer,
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

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FilledTonalButton(
                    onClick = { onGenerateNext(PracticeMode.SIMILAR) },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("practice_another_similar_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("New Similar")
                }
                OutlinedButton(
                    onClick = { onGenerateNext(PracticeMode.CHALLENGE) },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("practice_another_challenge_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Psychology,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("New Challenge")
                }
            }
        }
    }
}

@Composable
private fun PracticeHistoryItemCard(
    item: PracticeProblemItem,
    isSelected: Boolean,
    onOpen: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        onClick = onOpen,
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
            } else {
                MaterialTheme.colorScheme.surface
            }
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("practice_history_card_${item.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, top = 10.dp, bottom = 10.dp, end = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.mode.label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = item.generatedProblemText,
                    style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                    maxLines = 2
                )
            }
            IconButton(
                onClick = onDelete,
                modifier = Modifier.testTag("delete_practice_button_${item.id}")
            ) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "Delete practice drill"
                )
            }
        }
    }
}
