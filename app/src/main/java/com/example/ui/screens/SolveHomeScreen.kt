package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Functions
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.GradeBand
import com.example.data.model.WorksheetSession
import com.example.ui.StepMathUiState
import com.example.ui.theme.JetBrainsMonoFontFamily

@Composable
fun SolveHomeScreen(
    state: StepMathUiState,
    isExpanded: Boolean,
    onTakePhoto: () -> Unit,
    onUploadPhoto: () -> Unit,
    onEquationChange: (String) -> Unit,
    onSolveTyped: () -> Unit,
    onGradeBandSelected: (GradeBand) -> Unit,
    onToggleCommonCore: (Boolean) -> Unit,
    onOpenWorksheet: (WorksheetSession) -> Unit,
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = 16.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (isExpanded) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 1120.dp),
                horizontalArrangement = Arrangement.spacedBy(20.dp),
                verticalAlignment = Alignment.Top
            ) {
                Column(
                    modifier = Modifier.weight(1.05f),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    HeroScanCard(
                        onTakePhoto = onTakePhoto,
                        onUploadPhoto = onUploadPhoto
                    )
                    CoverageCapabilitiesCard()
                }
                Column(
                    modifier = Modifier.weight(0.95f),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    GradeAndPedagogyCard(
                        selectedGrade = state.gradeBand,
                        includeCommonCore = state.includeCommonCore,
                        onGradeSelected = onGradeBandSelected,
                        onToggleCommonCore = onToggleCommonCore
                    )
                    TypeEquationCard(
                        equation = state.equationInput,
                        onEquationChange = onEquationChange,
                        onSolveTyped = onSolveTyped
                    )
                    if (state.savedWorksheets.isNotEmpty()) {
                        RecentSessionPreviewCard(
                            session = state.savedWorksheets.first(),
                            onOpen = { onOpenWorksheet(state.savedWorksheets.first()) }
                        )
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 620.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                HeroScanCard(
                    onTakePhoto = onTakePhoto,
                    onUploadPhoto = onUploadPhoto
                )
                GradeAndPedagogyCard(
                    selectedGrade = state.gradeBand,
                    includeCommonCore = state.includeCommonCore,
                    onGradeSelected = onGradeBandSelected,
                    onToggleCommonCore = onToggleCommonCore
                )
                TypeEquationCard(
                    equation = state.equationInput,
                    onEquationChange = onEquationChange,
                    onSolveTyped = onSolveTyped
                )
                CoverageCapabilitiesCard()
                if (state.savedWorksheets.isNotEmpty()) {
                    RecentSessionPreviewCard(
                        session = state.savedWorksheets.first(),
                        onOpen = { onOpenWorksheet(state.savedWorksheets.first()) }
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroScanCard(
    onTakePhoto: () -> Unit,
    onUploadPhoto: () -> Unit
) {
    ElevatedCard(
        shape = MaterialTheme.shapes.large,
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 3.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(156.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_math_hero),
                    contentDescription = stringResource(R.string.cd_math_hero),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp))
                )
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.94f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(14.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Pre-K → 12th & College Algebra",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = stringResource(R.string.hero_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = stringResource(R.string.hero_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Button(
                        onClick = onTakePhoto,
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .testTag("take_photo_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Default.CameraAlt,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.action_take_photo))
                    }

                    OutlinedButton(
                        onClick = onUploadPhoto,
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .testTag("upload_photo_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.PhotoLibrary,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.action_upload_photo))
                    }
                }
            }
        }
    }
}

@Composable
private fun GradeAndPedagogyCard(
    selectedGrade: GradeBand,
    includeCommonCore: Boolean,
    onGradeSelected: (GradeBand) -> Unit,
    onToggleCommonCore: (Boolean) -> Unit
) {
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.School,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = stringResource(R.string.label_grade_level),
                    style = MaterialTheme.typography.titleMedium
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                GradeBand.entries.forEach { band ->
                    FilterChip(
                        selected = band == selectedGrade,
                        onClick = { onGradeSelected(band) },
                        label = { Text(band.label) },
                        modifier = Modifier.testTag("grade_chip_${band.name.lowercase()}")
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                    Text(
                        text = "Include Common Core Strategies",
                        style = MaterialTheme.typography.titleSmall
                    )
                    Text(
                        text = "Show number bonds, area models, and conceptual reasoning for K–8 problems.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = includeCommonCore,
                    onCheckedChange = onToggleCommonCore,
                    modifier = Modifier.testTag("common_core_switch")
                )
            }
        }
    }
}

@Composable
private fun TypeEquationCard(
    equation: String,
    onEquationChange: (String) -> Unit,
    onSolveTyped: () -> Unit
) {
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Functions,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Or Enter Any Problem Directly",
                    style = MaterialTheme.typography.titleMedium
                )
            }

            OutlinedTextField(
                value = equation,
                onValueChange = onEquationChange,
                placeholder = { Text(stringResource(R.string.label_equation_hint)) },
                singleLine = false,
                maxLines = 3,
                textStyle = MaterialTheme.typography.bodyLarge.copy(
                    fontFamily = JetBrainsMonoFontFamily
                ),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { onSolveTyped() }),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("equation_input")
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    "4 + 4",
                    "3/4 + 2/5",
                    "2x + 7 = 19",
                    "d/dx (3x^2 + 5x)"
                ).forEach { sample ->
                    FilterChip(
                        selected = equation == sample,
                        onClick = { onEquationChange(sample) },
                        label = {
                            Text(
                                text = sample,
                                fontFamily = JetBrainsMonoFontFamily
                            )
                        },
                        modifier = Modifier.testTag("quick_sample_chip")
                    )
                }
            }

            Button(
                onClick = onSolveTyped,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("solve_typed_button")
            ) {
                Text(stringResource(R.string.action_solve_equation))
                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun CoverageCapabilitiesCard() {
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = "Worksheet & Practice Ready",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "• Multi-problem sheets automatically sort left → right, top → bottom so you can pick one or solve them all and cycle through outputs.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "• Generate a Similar Problem (new numbers) or Challenge Mode (restructured form like 4+4 → (2×2)+4) from any problem.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun RecentSessionPreviewCard(
    session: WorksheetSession,
    onOpen: () -> Unit
) {
    OutlinedButton(
        onClick = onOpen,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("open_recent_worksheet_button")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Resume Latest: ${session.title}",
                    style = MaterialTheme.typography.titleSmall
                )
                Text(
                    text = "${session.solvedCount}/${session.problems.size} solved",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = null
            )
        }
    }
}
