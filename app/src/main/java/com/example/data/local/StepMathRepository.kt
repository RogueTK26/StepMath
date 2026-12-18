package com.example.data.local

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.GradeBand
import com.example.data.model.MathProblemItem
import com.example.data.model.PracticeProblemItem
import com.example.data.model.WorksheetSession
import java.io.File
import java.io.FileOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

private val Context.stepMathPrefs by preferencesDataStore(name = "stepmath_preferences")

class StepMathRepository(
    private val context: Context,
    private val dao: StepMathDao
) {
    private object PrefKeys {
        val GRADE_BAND = stringPreferencesKey("selected_grade_band")
        val INCLUDE_COMMON_CORE = booleanPreferencesKey("include_common_core")
    }

    val worksheetsFlow: Flow<List<WorksheetSession>> =
        dao.observeWorksheetsWithProblems().map { list ->
            list.map { it.toDomain() }
        }

    val practiceProblemsFlow: Flow<List<PracticeProblemItem>> =
        dao.observeAllPracticeProblems().map { list ->
            list.map { it.toDomain() }
        }

    val preferredGradeBandFlow: Flow<GradeBand> =
        context.stepMathPrefs.data.map { prefs ->
            GradeBand.fromName(prefs[PrefKeys.GRADE_BAND])
        }

    val includeCommonCoreFlow: Flow<Boolean> =
        context.stepMathPrefs.data.map { prefs ->
            prefs[PrefKeys.INCLUDE_COMMON_CORE] ?: true
        }

    fun observeWorksheet(worksheetId: Long): Flow<WorksheetSession?> =
        dao.observeWorksheetById(worksheetId).map { it?.toDomain() }

    suspend fun setPreferredGradeBand(gradeBand: GradeBand) {
        context.stepMathPrefs.edit { prefs ->
            prefs[PrefKeys.GRADE_BAND] = gradeBand.name
        }
    }

    suspend fun setIncludeCommonCore(enabled: Boolean) {
        context.stepMathPrefs.edit { prefs ->
            prefs[PrefKeys.INCLUDE_COMMON_CORE] = enabled
        }
    }

    suspend fun saveWorksheetSession(
        title: String,
        imagePath: String?,
        gradeBand: GradeBand,
        problems: List<MathProblemItem>
    ): Long {
        val worksheetId = dao.insertWorksheet(
            WorksheetEntity(
                title = title,
                imagePath = imagePath,
                gradeBandName = gradeBand.name
            )
        )
        val entities = problems.map { item ->
            ProblemEntity(
                worksheetId = worksheetId,
                orderIndex = item.orderIndex,
                boxTop = item.box.top,
                boxLeft = item.box.left,
                boxBottom = item.box.bottom,
                boxRight = item.box.right,
                problemText = item.problemText,
                subject = item.subject,
                gradeLevel = item.gradeLevel,
                isSolved = item.isSolved,
                stepsJson = StepMathJsonCodec.encodeSteps(item.steps),
                finalAnswer = item.finalAnswer,
                conceptSummary = item.conceptSummary,
                commonCoreNote = item.commonCoreNote
            )
        }
        dao.insertProblems(entities)
        return worksheetId
    }

    suspend fun updateSolvedProblem(problem: MathProblemItem) {
        dao.updateProblemSolution(
            problemId = problem.id,
            problemText = problem.problemText,
            subject = problem.subject,
            gradeLevel = problem.gradeLevel,
            isSolved = problem.isSolved,
            stepsJson = StepMathJsonCodec.encodeSteps(problem.steps),
            finalAnswer = problem.finalAnswer,
            conceptSummary = problem.conceptSummary,
            commonCoreNote = problem.commonCoreNote
        )
    }

    suspend fun savePracticeProblem(practice: PracticeProblemItem): Long {
        return dao.insertPracticeProblem(
            PracticeEntity(
                sourceProblemId = practice.sourceProblemId,
                modeName = practice.mode.name,
                originalProblemText = practice.originalProblemText,
                generatedProblemText = practice.generatedProblemText,
                transformationNote = practice.transformationNote,
                hint = practice.hint,
                stepsJson = StepMathJsonCodec.encodeSteps(practice.steps),
                finalAnswer = practice.finalAnswer,
                createdAt = practice.createdAt
            )
        )
    }

    suspend fun deleteWorksheet(worksheetId: Long) {
        val imagePath = dao.getImagePathByWorksheetId(worksheetId)
        dao.deleteWorksheetById(worksheetId)
        if (!imagePath.isNullOrBlank()) {
            withContext(Dispatchers.IO) {
                runCatching {
                    val file = File(imagePath)
                    if (file.exists()) file.delete()
                }
            }
        }
    }

    suspend fun deletePracticeProblem(practiceId: Long) {
        dao.deletePracticeById(practiceId)
    }

    suspend fun saveBitmapToAppStorage(bitmap: Bitmap): String = withContext(Dispatchers.IO) {
        val dir = File(context.filesDir, "worksheets").apply { mkdirs() }
        val file = File(dir, "sheet_${System.currentTimeMillis()}.jpg")
        val scaled = scaleBitmapIfNeeded(bitmap, maxDim = 1600)
        FileOutputStream(file).use { out ->
            scaled.compress(Bitmap.CompressFormat.JPEG, 88, out)
        }
        file.absolutePath
    }

    suspend fun loadBitmapFromUri(uri: Uri): Bitmap? = withContext(Dispatchers.IO) {
        context.contentResolver.openInputStream(uri)?.use { stream ->
            val decoded = BitmapFactory.decodeStream(stream) ?: return@withContext null
            scaleBitmapIfNeeded(decoded, maxDim = 1600)
        }
    }

    suspend fun loadBitmapFromPath(path: String?): Bitmap? = withContext(Dispatchers.IO) {
        if (path.isNullOrBlank()) return@withContext null
        val file = File(path)
        if (!file.exists()) return@withContext null
        BitmapFactory.decodeFile(file.absolutePath)?.let { scaleBitmapIfNeeded(it, maxDim = 1600) }
    }

    companion object {
        fun scaleBitmapIfNeeded(bitmap: Bitmap, maxDim: Int): Bitmap {
            val width = bitmap.width
            val height = bitmap.height
            if (width <= maxDim && height <= maxDim) return bitmap
            val scale = maxDim.toFloat() / maxOf(width, height).toFloat()
            val targetWidth = (width * scale).toInt().coerceAtLeast(1)
            val targetHeight = (height * scale).toInt().coerceAtLeast(1)
            return Bitmap.createScaledBitmap(bitmap, targetWidth, targetHeight, true)
        }
    }
}
