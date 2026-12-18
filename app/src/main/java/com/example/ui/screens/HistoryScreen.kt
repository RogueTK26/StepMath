package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Functions
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.MathProblemItem
import com.example.data.model.PracticeMode
import com.example.data.model.WorksheetSession
import com.example.ui.theme.JetBrainsMonoFontFamily
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class HistoryFilter {
    ALL,
    SCANNED,
    TYPED
}

@Composable
fun HistoryScreen(
    sessions: List<WorksheetSession>,
    isExpanded: Boolean,
    onOpenSession: (WorksheetSession) -> Unit,
    onDeleteSession: (Long) -> Unit,
    onGeneratePractice: (MathProblemItem, PracticeMode) -> Unit,
    onGoToSolve: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (sessions.isEmpty()) {
        EmptyHistoryPlaceholder(onGoToSolve = onGoToSolve, modifier = modifier)
        return
    }

    var searchQuery by rememberSaveable { mutableStateOf("") }
    var activeFilter by rememberSaveable { mutableStateOf(HistoryFilter.ALL) }
    var selectedSessionId by rememberSaveable { mutableStateOf(sessions.first().id) }
    var expandedCardId by rememberSaveable { mutableStateOf<Long?>(sessions.first().id) }

    val filteredSessions by remember(sessions, searchQuery, activeFilter) {
        derivedStateOf {
            val q = searchQuery.trim().lowercase(Locale.getDefault())
            sessions.filter { session ->
                val matchesFilter = when (activeFilter) {
                    HistoryFilter.ALL -> true
                    HistoryFilter.SCANNED -> !session.imagePath.isNullOrBlank()
                    HistoryFilter.TYPED -> session.imagePath.isNullOrBlank()
                }
                val matchesQuery = q.isEmpty() ||
                    session.title.lowercase(Locale.getDefault()).contains(q) ||
                    session.problems.any { problem ->
                        problem.problemText.lowercase(Locale.getDefault()).contains(q) ||
                            problem.subject.lowercase(Locale.getDefault()).contains(q) ||
                            problem.finalAnswer.lowercase(Locale.getDefault()).contains(q)
                    }
                matchesFilter && matchesQuery
            }
        }
    }

    if (isExpanded) {
        val selectedSession = filteredSessions.firstOrNull { it.id == selectedSessionId }
            ?: filteredSessions.firstOrNull()

        Row(
            modifier = modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Column(
                modifier = Modifier
                    .weight(0.44f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                HistorySearchAndFilterBar(
                    query = searchQuery,
                    onQueryChange = { searchQuery = it },
                    activeFilter = activeFilter,
                    onFilterChange = { activeFilter = it },
                    totalCount = sessions.size,
                    scannedCount = sessions.count { !it.imagePath.isNullOrBlank() },
                    typedCount = sessions.count { it.imagePath.isNullOrBlank() }
                )

                if (filteredSessions.isEmpty()) {
                    NoMatchingHistoryNotice()
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(filteredSessions, key = { it.id }) { session ->
                            HistoryScanCard(
                                session = session,
                                isSelected = session.id == selectedSession?.id,
                                isInlineExpanded = false,
                                showInlineToggle = false,
                                onCardClick = { selectedSessionId = session.id },
                                onToggleInlineWork = {},
                                onOpenInWorksheet = { onOpenSession(session) },
                                onGeneratePractice = onGeneratePractice,
                                onDelete = { onDeleteSession(session.id) }
                            )
                        }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .weight(0.56f)
                    .fillMaxHeight()
            ) {
                if (selectedSession != null) {
                    ElevatedCard(
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.elevatedCardColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        ),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = selectedSession.title,
                                style = MaterialTheme.typography.headlineSmall
                            )
                            HistoryWorkOutputContent(
                                session = selectedSession,
                                onOpenInWorksheet = { onOpenSession(selectedSession) },
                                onGeneratePractice = onGeneratePractice
                            )
                        }
                    }
                } else {
                    NoMatchingHistoryNotice()
                }
            }
        }
    } else {
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            HistorySearchAndFilterBar(
                query = searchQuery,
                onQueryChange = { searchQuery = it },
                activeFilter = activeFilter,
                onFilterChange = { activeFilter = it },
                totalCount = sessions.size,
                scannedCount = sessions.count { !it.imagePath.isNullOrBlank() },
                typedCount = sessions.count { it.imagePath.isNullOrBlank() },
                modifier = Modifier.widthIn(max = 640.dp)
            )

            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (filteredSessions.isEmpty()) {
                    item(key = "history_no_match") {
                        NoMatchingHistoryNotice(modifier = Modifier.widthIn(max = 640.dp))
                    }
                } else {
                    items(filteredSessions, key = { it.id }) { session ->
                        val isInlineExpanded = expandedCardId == session.id
                        HistoryScanCard(
                            session = session,
                            isSelected = isInlineExpanded,
                            isInlineExpanded = isInlineExpanded,
                            showInlineToggle = true,
                            onCardClick = {
                                expandedCardId = if (isInlineExpanded) null else session.id
                            },
                            onToggleInlineWork = {
                                expandedCardId = if (isInlineExpanded) null else session.id
                            },
                            onOpenInWorksheet = { onOpenSession(session) },
                            onGeneratePractice = onGeneratePractice,
                            onDelete = { onDeleteSession(session.id) },
                            modifier = Modifier.widthIn(max = 640.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HistorySearchAndFilterBar(
    query: String,
    onQueryChange: (String) -> Unit,
    activeFilter: HistoryFilter,
    onFilterChange: (HistoryFilter) -> Unit,
    totalCount: Int,
    scannedCount: Int,
    typedCount: Int,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            placeholder = { Text(stringResource(R.string.history_search_hint)) },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = null
                )
            },
            trailingIcon = if (query.isNotEmpty()) {
                {
                    IconButton(onClick = { onQueryChange("") }) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Clear search"
                        )
                    }
                }
            } else null,
            singleLine = true,
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("history_search_input")
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = activeFilter == HistoryFilter.ALL,
                onClick = { onFilterChange(HistoryFilter.ALL) },
                label = { Text("${stringResource(R.string.history_filter_all)} ($totalCount)") },
                modifier = Modifier.testTag("history_filter_all")
            )
            FilterChip(
                selected = activeFilter == HistoryFilter.SCANNED,
                onClick = { onFilterChange(HistoryFilter.SCANNED) },
                label = { Text("${stringResource(R.string.history_filter_scanned)} ($scannedCount)") },
                modifier = Modifier.testTag("history_filter_scanned")
            )
            FilterChip(
                selected = activeFilter == HistoryFilter.TYPED,
                onClick = { onFilterChange(HistoryFilter.TYPED) },
                label = { Text("${stringResource(R.string.history_filter_typed)} ($typedCount)") },
                modifier = Modifier.testTag("history_filter_typed")
            )
        }
    }
}

@Composable
private fun HistoryScanCard(
    session: WorksheetSession,
    isSelected: Boolean,
    isInlineExpanded: Boolean,
    showInlineToggle: Boolean,
    onCardClick: () -> Unit,
    onToggleInlineWork: () -> Unit,
    onOpenInWorksheet: () -> Unit,
    onGeneratePractice: (MathProblemItem, PracticeMode) -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val dateLabel = remember(session.createdAt) {
        SimpleDateFormat("MMM d, h:mm a", Locale.getDefault()).format(Date(session.createdAt))
    }
    val isScanned = !session.imagePath.isNullOrBlank()
    val thumbnailFile = remember(session.imagePath) {
        session.imagePath?.let { File(it) }?.takeIf { it.exists() }
    }
    val leadProblem = session.problems.firstOrNull()

    val cardColors = CardDefaults.cardColors(
        containerColor = if (isSelected && !showInlineToggle) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
        } else {
            MaterialTheme.colorScheme.surface
        }
    )

    Card(
        shape = MaterialTheme.shapes.medium,
        colors = cardColors,
        modifier = modifier
            .fillMaxWidth()
            .then(if (!showInlineToggle) Modifier.clickable(onClick = onCardClick) else Modifier)
            .testTag("history_card_${session.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (showInlineToggle) Modifier.clickable(onClick = onCardClick) else Modifier),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Scanned photo thumbnail or typed math emblem
                if (thumbnailFile != null) {
                    AsyncImage(
                        model = thumbnailFile,
                        contentDescription = stringResource(R.string.cd_scanned_thumbnail),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(64.dp)
                            .clip(MaterialTheme.shapes.small)
                            .testTag("history_thumb_${session.id}")
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(MaterialTheme.shapes.small)
                            .background(
                                if (isScanned) {
                                    MaterialTheme.colorScheme.secondaryContainer
                                } else {
                                    MaterialTheme.colorScheme.primaryContainer
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isScanned) Icons.Default.CameraAlt else Icons.Default.Functions,
                            contentDescription = null,
                            tint = if (isScanned) {
                                MaterialTheme.colorScheme.onSecondaryContainer
                            } else {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            },
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            color = if (isScanned) {
                                MaterialTheme.colorScheme.secondaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant
                            },
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = stringResource(
                                    if (isScanned) R.string.history_badge_scanned else R.string.history_badge_typed
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isScanned) {
                                    MaterialTheme.colorScheme.onSecondaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                        Text(
                            text = dateLabel,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Text(
                        text = session.title,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    if (leadProblem != null) {
                        val previewText = if (leadProblem.isSolved && leadProblem.finalAnswer.isNotBlank()) {
                            "${leadProblem.problemText}  →  ${leadProblem.finalAnswer}"
                        } else {
                            leadProblem.problemText
                        }
                        Text(
                            text = previewText,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Medium
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = "${session.solvedCount}/${session.problems.size} solved",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                        Text(
                            text = session.gradeBand.shortLabel,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.testTag("delete_history_button_${session.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = stringResource(R.string.cd_delete_session)
                    )
                }
            }

            if (showInlineToggle) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(
                        onClick = onToggleInlineWork,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("history_toggle_work_${session.id}")
                    ) {
                        Text(
                            text = stringResource(
                                if (isInlineExpanded) R.string.history_hide_work else R.string.history_show_work
                            )
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = if (isInlineExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                AnimatedVisibility(visible = isInlineExpanded) {
                    HistoryWorkOutputContent(
                        session = session,
                        onOpenInWorksheet = onOpenInWorksheet,
                        onGeneratePractice = onGeneratePractice
                    )
                }
            }
        }
    }
}

@Composable
private fun NoMatchingHistoryNotice(modifier: Modifier = Modifier) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        modifier = modifier.fillMaxWidth()
    ) {
        Text(
            text = stringResource(R.string.history_no_matches),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(24.dp)
        )
    }
}

@Composable
private fun EmptyHistoryPlaceholder(
    onGoToSolve: () -> Unit,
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
                        imageVector = Icons.Default.History,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(30.dp)
                    )
                }
            }
            Text(
                text = "No Saved Scans Yet",
                style = MaterialTheme.typography.titleLarge,
                textAlign = TextAlign.Center
            )
            Text(
                text = "Every scanned worksheet, captured photo, and step-by-step solution you generate is automatically saved here.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Button(
                onClick = onGoToSolve,
                modifier = Modifier
                    .height(48.dp)
                    .testTag("empty_history_go_solve_button")
            ) {
                Text("Scan or Enter a Problem")
            }
        }
    }
}
