package com.example.ui

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.FirebaseMathSolverAiService
import com.example.ai.MathSolverAiService
import com.example.data.local.StepMathDatabase
import com.example.data.local.StepMathRepository
import com.example.data.model.GradeBand
import com.example.data.model.MathProblemItem
import com.example.data.model.PracticeMode
import com.example.data.model.PracticeProblemItem
import com.example.data.model.WorksheetSession
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AppTab {
    SOLVE,
    WORKSHEET,
    PRACTICE,
    HISTORY
}

data class StepMathUiState(
    val activeTab: AppTab = AppTab.SOLVE,
    val equationInput: String = "",
    val gradeBand: GradeBand = GradeBand.AUTO,
    val includeCommonCore: Boolean = true,
    val isCameraOpen: Boolean = false,
    val busyMessage: String? = null,
    val errorMessage: String? = null,
    val activeWorksheet: WorksheetSession? = null,
    val selectedProblemIndex: Int = 0,
    val savedWorksheets: List<WorksheetSession> = emptyList(),
    val practiceHistory: List<PracticeProblemItem> = emptyList(),
    val activePractice: PracticeProblemItem? = null,
    val isPracticeHintVisible: Boolean = false,
    val isPracticeSolutionVisible: Boolean = false,
    val practiceAnswerInput: String = ""
) {
    val selectedProblem: MathProblemItem?
        get() = activeWorksheet?.problems?.getOrNull(selectedProblemIndex)
}

class StepMathViewModel(
    application: Application
) : AndroidViewModel(application) {

    private val database = StepMathDatabase.getInstance(application)
    private val repository = StepMathRepository(application, database.stepMathDao())
    private val aiService: MathSolverAiService = FirebaseMathSolverAiService()

    private val _localState = MutableStateFlow(StepMathUiState())

    val uiState: StateFlow<StepMathUiState> = combine(
        _localState,
        repository.worksheetsFlow,
        repository.practiceProblemsFlow,
        repository.preferredGradeBandFlow,
        repository.includeCommonCoreFlow
    ) { local, worksheets, practices, gradeBand, includeCommonCore ->
        val updatedActive = local.activeWorksheet?.let { current ->
            worksheets.firstOrNull { it.id == current.id } ?: current
        }
        val clampedIndex = if (updatedActive != null && updatedActive.problems.isNotEmpty()) {
            local.selectedProblemIndex.coerceIn(0, updatedActive.problems.lastIndex)
        } else {
            0
        }
        local.copy(
            gradeBand = gradeBand,
            includeCommonCore = includeCommonCore,
            savedWorksheets = worksheets,
            practiceHistory = practices,
            activeWorksheet = updatedActive,
            selectedProblemIndex = clampedIndex
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = StepMathUiState()
    )

    fun selectTab(tab: AppTab) {
        _localState.update { it.copy(activeTab = tab, errorMessage = null) }
    }

    fun updateEquationInput(value: String) {
        _localState.update { it.copy(equationInput = value, errorMessage = null) }
    }

    fun setGradeBand(gradeBand: GradeBand) {
        viewModelScope.launch {
            repository.setPreferredGradeBand(gradeBand)
        }
    }

    fun setIncludeCommonCore(enabled: Boolean) {
        viewModelScope.launch {
            repository.setIncludeCommonCore(enabled)
        }
    }

    fun openCamera() {
        _localState.update { it.copy(isCameraOpen = true, errorMessage = null) }
    }

    fun closeCamera() {
        _localState.update { it.copy(isCameraOpen = false) }
    }

    fun dismissError() {
        _localState.update { it.copy(errorMessage = null) }
    }

    fun onPhotoPicked(uri: Uri) {
        viewModelScope.launch {
            _localState.update { it.copy(busyMessage = "Loading worksheet photo...", errorMessage = null) }
            try {
                val bitmap = repository.loadBitmapFromUri(uri)
                    ?: throw IllegalStateException("Could not read the selected image.")
                processCapturedBitmap(bitmap)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _localState.update {
                    it.copy(
                        busyMessage = null,
                        errorMessage = e.localizedMessage ?: "Failed to load selected image."
                    )
                }
            }
        }
    }

    fun onCameraBitmapCaptured(bitmap: Bitmap) {
        _localState.update { it.copy(isCameraOpen = false) }
        viewModelScope.launch {
            processCapturedBitmap(bitmap)
        }
    }

    private suspend fun processCapturedBitmap(bitmap: Bitmap) {
        val currentGrade = uiState.value.gradeBand
        val includeCommonCore = uiState.value.includeCommonCore
        _localState.update {
            it.copy(
                busyMessage = "Scanning image for math problems...",
                errorMessage = null
            )
        }
        try {
            val savedPath = repository.saveBitmapToAppStorage(bitmap)
            val detection = aiService.detectWorksheetProblems(bitmap, currentGrade)
            if (detection.problems.isEmpty()) {
                _localState.update {
                    it.copy(
                        busyMessage = null,
                        errorMessage = "No math problems detected in this photo. Try a sharper angle or type the problem below."
                    )
                }
                return
            }

            // If only 1 problem is found on the page, solve it automatically right away.
            val initialProblems = if (detection.problems.size == 1) {
                _localState.update {
                    it.copy(busyMessage = "Solving step-by-step...")
                }
                val single = detection.problems.first()
                val solved = aiService.solveProblem(
                    problemText = single.problemText,
                    bitmap = bitmap,
                    gradeBand = currentGrade,
                    includeCommonCore = includeCommonCore,
                    orderIndex = 1,
                    box = single.box
                )
                listOf(solved)
            } else {
                detection.problems
            }

            val worksheetId = repository.saveWorksheetSession(
                title = detection.title,
                imagePath = savedPath,
                gradeBand = currentGrade,
                problems = initialProblems
            )
            val newSession = WorksheetSession(
                id = worksheetId,
                title = detection.title,
                imagePath = savedPath,
                gradeBand = currentGrade,
                createdAt = System.currentTimeMillis(),
                problems = initialProblems
            )
            _localState.update {
                it.copy(
                    busyMessage = null,
                    activeWorksheet = newSession,
                    selectedProblemIndex = 0,
                    activeTab = AppTab.WORKSHEET
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            _localState.update {
                it.copy(
                    busyMessage = null,
                    errorMessage = e.localizedMessage ?: "Failed to analyze math photo."
                )
            }
        }
    }

    fun solveTypedEquation() {
        val raw = uiState.value.equationInput.trim()
        if (raw.isBlank()) {
            _localState.update { it.copy(errorMessage = "Enter a math problem or capture a photo first.") }
            return
        }
        val currentGrade = uiState.value.gradeBand
        val includeCommonCore = uiState.value.includeCommonCore

        viewModelScope.launch {
            _localState.update {
                it.copy(
                    busyMessage = "Solving equation step-by-step...",
                    errorMessage = null
                )
            }
            try {
                val solved = aiService.solveProblem(
                    problemText = raw,
                    bitmap = null,
                    gradeBand = currentGrade,
                    includeCommonCore = includeCommonCore
                )
                val title = if (raw.length > 34) raw.take(31) + "..." else raw
                val worksheetId = repository.saveWorksheetSession(
                    title = title,
                    imagePath = null,
                    gradeBand = currentGrade,
                    problems = listOf(solved)
                )
                val session = WorksheetSession(
                    id = worksheetId,
                    title = title,
                    imagePath = null,
                    gradeBand = currentGrade,
                    createdAt = System.currentTimeMillis(),
                    problems = listOf(solved)
                )
                _localState.update {
                    it.copy(
                        busyMessage = null,
                        activeWorksheet = session,
                        selectedProblemIndex = 0,
                        activeTab = AppTab.WORKSHEET
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _localState.update {
                    it.copy(
                        busyMessage = null,
                        errorMessage = e.localizedMessage ?: "Unable to solve that equation."
                    )
                }
            }
        }
    }

    fun selectProblemIndex(index: Int) {
        val worksheet = uiState.value.activeWorksheet ?: return
        if (index !in worksheet.problems.indices) return
        _localState.update { it.copy(selectedProblemIndex = index, errorMessage = null) }
    }

    fun cycleProblem(delta: Int) {
        val worksheet = uiState.value.activeWorksheet ?: return
        if (worksheet.problems.isEmpty()) return
        val size = worksheet.problems.size
        val next = (uiState.value.selectedProblemIndex + delta + size) % size
        _localState.update { it.copy(selectedProblemIndex = next, errorMessage = null) }
    }

    fun solveSelectedProblem(index: Int = uiState.value.selectedProblemIndex) {
        val worksheet = uiState.value.activeWorksheet ?: return
        val target = worksheet.problems.getOrNull(index) ?: return
        if (target.isSolved) {
            _localState.update { it.copy(selectedProblemIndex = index) }
            return
        }
        val currentGrade = uiState.value.gradeBand
        val includeCommonCore = uiState.value.includeCommonCore

        viewModelScope.launch {
            _localState.update {
                it.copy(
                    selectedProblemIndex = index,
                    busyMessage = "Solving Problem #${target.orderIndex}...",
                    errorMessage = null
                )
            }
            try {
                val bitmap = repository.loadBitmapFromPath(worksheet.imagePath)
                val solved = aiService.solveProblem(
                    problemText = target.problemText,
                    bitmap = bitmap,
                    gradeBand = currentGrade,
                    includeCommonCore = includeCommonCore,
                    orderIndex = target.orderIndex,
                    box = target.box
                ).copy(id = target.id, worksheetId = worksheet.id)
                repository.updateSolvedProblem(solved)
                _localState.update { state ->
                    val updatedList = state.activeWorksheet?.problems?.map {
                        if (it.orderIndex == target.orderIndex) solved else it
                    }.orEmpty()
                    state.copy(
                        busyMessage = null,
                        activeWorksheet = state.activeWorksheet?.copy(problems = updatedList)
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _localState.update {
                    it.copy(
                        busyMessage = null,
                        errorMessage = e.localizedMessage ?: "Could not solve Problem #${target.orderIndex}."
                    )
                }
            }
        }
    }

    fun solveAllProblemsInOrder() {
        val worksheet = uiState.value.activeWorksheet ?: return
        val pending = worksheet.problems.filter { !it.isSolved }
        if (pending.isEmpty()) return

        val currentGrade = uiState.value.gradeBand
        val includeCommonCore = uiState.value.includeCommonCore

        viewModelScope.launch {
            _localState.update {
                it.copy(
                    busyMessage = "Solving ${pending.size} problems (left → right, top → bottom)...",
                    errorMessage = null
                )
            }
            try {
                val bitmap = repository.loadBitmapFromPath(worksheet.imagePath)
                val solvedItems = if (bitmap != null) {
                    aiService.solveWorksheetBatch(
                        bitmap = bitmap,
                        problems = pending,
                        gradeBand = currentGrade,
                        includeCommonCore = includeCommonCore
                    )
                } else {
                    pending.map { item ->
                        aiService.solveProblem(
                            problemText = item.problemText,
                            bitmap = null,
                            gradeBand = currentGrade,
                            includeCommonCore = includeCommonCore,
                            orderIndex = item.orderIndex,
                            box = item.box
                        )
                    }
                }

                val solvedByOrder = solvedItems.associateBy { it.orderIndex }
                worksheet.problems.forEach { original ->
                    val updated = solvedByOrder[original.orderIndex]
                    if (updated != null && updated.isSolved) {
                        repository.updateSolvedProblem(
                            updated.copy(id = original.id, worksheetId = worksheet.id)
                        )
                    }
                }

                _localState.update { state ->
                    val merged = state.activeWorksheet?.problems?.map { orig ->
                        solvedByOrder[orig.orderIndex]?.copy(
                            id = orig.id,
                            worksheetId = worksheet.id
                        ) ?: orig
                    }.orEmpty()
                    state.copy(
                        busyMessage = null,
                        activeWorksheet = state.activeWorksheet?.copy(problems = merged),
                        selectedProblemIndex = 0
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _localState.update {
                    it.copy(
                        busyMessage = null,
                        errorMessage = e.localizedMessage ?: "Failed while solving worksheet problems."
                    )
                }
            }
        }
    }

    fun generatePracticeFromProblem(
        problem: MathProblemItem,
        mode: PracticeMode
    ) {
        val currentGrade = uiState.value.gradeBand
        val includeCommonCore = uiState.value.includeCommonCore

        viewModelScope.launch {
            _localState.update {
                it.copy(
                    busyMessage = if (mode == PracticeMode.SIMILAR) {
                        "Creating a similar practice problem..."
                    } else {
                        "Restructuring into Challenge Mode..."
                    },
                    errorMessage = null
                )
            }
            try {
                val generated = aiService.generatePracticeProblem(
                    sourceProblem = problem,
                    mode = mode,
                    gradeBand = currentGrade,
                    includeCommonCore = includeCommonCore
                )
                val newId = repository.savePracticeProblem(generated)
                _localState.update {
                    it.copy(
                        busyMessage = null,
                        activePractice = generated.copy(id = newId),
                        isPracticeHintVisible = false,
                        isPracticeSolutionVisible = false,
                        practiceAnswerInput = "",
                        activeTab = AppTab.PRACTICE
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _localState.update {
                    it.copy(
                        busyMessage = null,
                        errorMessage = e.localizedMessage ?: "Failed to generate practice problem."
                    )
                }
            }
        }
    }

    fun generatePracticeFromActivePractice(mode: PracticeMode) {
        val active = uiState.value.activePractice ?: return
        val pseudoSource = MathProblemItem(
            id = active.sourceProblemId,
            orderIndex = 1,
            box = com.example.data.model.NormalizedBox(0, 0, 1000, 1000),
            problemText = active.originalProblemText,
            subject = "Practice",
            gradeLevel = uiState.value.gradeBand.label,
            isSolved = true,
            steps = active.steps,
            finalAnswer = active.finalAnswer,
            conceptSummary = "",
            commonCoreNote = ""
        )
        generatePracticeFromProblem(pseudoSource, mode)
    }

    fun openPracticeItem(item: PracticeProblemItem) {
        _localState.update {
            it.copy(
                activePractice = item,
                isPracticeHintVisible = false,
                isPracticeSolutionVisible = false,
                practiceAnswerInput = "",
                activeTab = AppTab.PRACTICE
            )
        }
    }

    fun togglePracticeHint() {
        _localState.update { it.copy(isPracticeHintVisible = !it.isPracticeHintVisible) }
    }

    fun togglePracticeSolution() {
        _localState.update { it.copy(isPracticeSolutionVisible = !it.isPracticeSolutionVisible) }
    }

    fun updatePracticeAnswerInput(value: String) {
        _localState.update { it.copy(practiceAnswerInput = value) }
    }

    fun openSavedWorksheet(session: WorksheetSession) {
        _localState.update {
            it.copy(
                activeWorksheet = session,
                selectedProblemIndex = 0,
                activeTab = AppTab.WORKSHEET,
                errorMessage = null
            )
        }
    }

    fun deleteSavedWorksheet(worksheetId: Long) {
        viewModelScope.launch {
            repository.deleteWorksheet(worksheetId)
            _localState.update { state ->
                if (state.activeWorksheet?.id == worksheetId) {
                    state.copy(activeWorksheet = null, selectedProblemIndex = 0)
                } else {
                    state
                }
            }
        }
    }

    fun deletePracticeProblem(practiceId: Long) {
        viewModelScope.launch {
            repository.deletePracticeProblem(practiceId)
            _localState.update { state ->
                if (state.activePractice?.id == practiceId) {
                    state.copy(activePractice = null)
                } else {
                    state
                }
            }
        }
    }
}
