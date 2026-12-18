package com.example.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.automirrored.outlined.Assignment
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material3.Card
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.ui.components.CameraCaptureOverlay
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.PracticeScreen
import com.example.ui.screens.SolveHomeScreen
import com.example.ui.screens.WorksheetSolutionScreen
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StepMathApp(
    viewModel: StepMathViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.onPhotoPicked(uri)
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.openCamera()
        } else {
            coroutineScope.launch {
                snackbarHostState.showSnackbar("Camera permission is needed to take photos of math problems.")
            }
        }
    }

    LaunchedEffect(state.errorMessage) {
        val message = state.errorMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message)
        viewModel.dismissError()
    }

    if (state.isCameraOpen) {
        BackHandler { viewModel.closeCamera() }
        CameraCaptureOverlay(
            onImageCaptured = viewModel::onCameraBitmapCaptured,
            onClose = viewModel::closeCamera
        )
        return
    }

    if (state.activeTab != AppTab.SOLVE) {
        BackHandler { viewModel.selectTab(AppTab.SOLVE) }
    }

    val launchCameraFlow = {
        val hasPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
        if (hasPermission) {
            viewModel.openCamera()
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    val launchUploadFlow = {
        photoPickerLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
        )
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp
        val isExpanded = maxWidth >= 840.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                CenterAlignedTopAppBar(
                    title = {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.headlineSmall
                        )
                    },
                    colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background
                    )
                )
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        StepMathNavItems().forEach { item ->
                            val selected = state.activeTab == item.tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(item.tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.label
                                    )
                                },
                                label = { Text(item.label) },
                                modifier = Modifier.testTag("nav_${item.tab.name.lowercase()}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(
                        modifier = Modifier
                            .fillMaxHeight()
                            .windowInsetsPadding(WindowInsets.navigationBars)
                    ) {
                        StepMathNavItems().forEach { item ->
                            val selected = state.activeTab == item.tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(item.tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.label
                                    )
                                },
                                label = { Text(item.label) },
                                modifier = Modifier.testTag("rail_${item.tab.name.lowercase()}")
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
                    when (state.activeTab) {
                        AppTab.SOLVE -> SolveHomeScreen(
                            state = state,
                            isExpanded = isExpanded,
                            onTakePhoto = launchCameraFlow,
                            onUploadPhoto = launchUploadFlow,
                            onEquationChange = viewModel::updateEquationInput,
                            onSolveTyped = viewModel::solveTypedEquation,
                            onGradeBandSelected = viewModel::setGradeBand,
                            onToggleCommonCore = viewModel::setIncludeCommonCore,
                            onOpenWorksheet = viewModel::openSavedWorksheet
                        )

                        AppTab.WORKSHEET -> WorksheetSolutionScreen(
                            state = state,
                            isExpanded = isExpanded,
                            onSelectProblem = viewModel::selectProblemIndex,
                            onCycleProblem = viewModel::cycleProblem,
                            onSolveSelected = viewModel::solveSelectedProblem,
                            onSolveAll = viewModel::solveAllProblemsInOrder,
                            onGeneratePractice = viewModel::generatePracticeFromProblem,
                            onGoToCapture = { viewModel.selectTab(AppTab.SOLVE) }
                        )

                        AppTab.PRACTICE -> PracticeScreen(
                            state = state,
                            isExpanded = isExpanded,
                            onUpdateAnswer = viewModel::updatePracticeAnswerInput,
                            onToggleHint = viewModel::togglePracticeHint,
                            onToggleSolution = viewModel::togglePracticeSolution,
                            onGenerateNext = viewModel::generatePracticeFromActivePractice,
                            onOpenPractice = viewModel::openPracticeItem,
                            onDeletePractice = viewModel::deletePracticeProblem,
                            onGoToSolve = { viewModel.selectTab(AppTab.SOLVE) }
                        )

                        AppTab.HISTORY -> HistoryScreen(
                            sessions = state.savedWorksheets,
                            isExpanded = isExpanded,
                            onOpenSession = viewModel::openSavedWorksheet,
                            onDeleteSession = viewModel::deleteSavedWorksheet,
                            onGeneratePractice = viewModel::generatePracticeFromProblem,
                            onGoToSolve = { viewModel.selectTab(AppTab.SOLVE) }
                        )
                    }

                    androidx.compose.animation.AnimatedVisibility(
                        visible = state.busyMessage != null,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.45f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Card(
                                shape = MaterialTheme.shapes.large,
                                modifier = Modifier.padding(24.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    CircularProgressIndicator(modifier = Modifier.size(40.dp))
                                    Text(
                                        text = state.busyMessage.orEmpty(),
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private data class NavDestination(
    val tab: AppTab,
    val label: String,
    val selectedIcon: androidx.compose.ui.graphics.vector.ImageVector,
    val unselectedIcon: androidx.compose.ui.graphics.vector.ImageVector
)

@Composable
private fun StepMathNavItems(): List<NavDestination> = listOf(
    NavDestination(
        tab = AppTab.SOLVE,
        label = stringResource(R.string.nav_solve),
        selectedIcon = Icons.Filled.CameraAlt,
        unselectedIcon = Icons.Outlined.CameraAlt
    ),
    NavDestination(
        tab = AppTab.WORKSHEET,
        label = stringResource(R.string.nav_worksheet),
        selectedIcon = Icons.AutoMirrored.Filled.Assignment,
        unselectedIcon = Icons.AutoMirrored.Outlined.Assignment
    ),
    NavDestination(
        tab = AppTab.PRACTICE,
        label = stringResource(R.string.nav_practice),
        selectedIcon = Icons.Filled.Psychology,
        unselectedIcon = Icons.Outlined.Psychology
    ),
    NavDestination(
        tab = AppTab.HISTORY,
        label = stringResource(R.string.nav_history),
        selectedIcon = Icons.Filled.History,
        unselectedIcon = Icons.Outlined.History
    )
)
