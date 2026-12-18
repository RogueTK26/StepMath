package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Relation
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Transaction
import com.example.data.model.GradeBand
import com.example.data.model.MathProblemItem
import com.example.data.model.NormalizedBox
import com.example.data.model.PracticeMode
import com.example.data.model.PracticeProblemItem
import com.example.data.model.SolutionStep
import com.example.data.model.WorksheetSession
import kotlinx.coroutines.flow.Flow
import org.json.JSONArray
import org.json.JSONObject

@Entity(tableName = "worksheet_sessions")
data class WorksheetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val imagePath: String?,
    val gradeBandName: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "solved_problems",
    foreignKeys = [
        ForeignKey(
            entity = WorksheetEntity::class,
            parentColumns = ["id"],
            childColumns = ["worksheetId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["worksheetId"])]
)
data class ProblemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val worksheetId: Long,
    val orderIndex: Int,
    val boxTop: Int,
    val boxLeft: Int,
    val boxBottom: Int,
    val boxRight: Int,
    val problemText: String,
    val subject: String,
    val gradeLevel: String,
    val isSolved: Boolean,
    val stepsJson: String,
    val finalAnswer: String,
    val conceptSummary: String,
    val commonCoreNote: String
)

@Entity(
    tableName = "practice_problems",
    indices = [Index(value = ["sourceProblemId"])]
)
data class PracticeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val sourceProblemId: Long,
    val modeName: String,
    val originalProblemText: String,
    val generatedProblemText: String,
    val transformationNote: String,
    val hint: String,
    val stepsJson: String,
    val finalAnswer: String,
    val createdAt: Long = System.currentTimeMillis()
)

data class WorksheetWithProblems(
    @Embedded val worksheet: WorksheetEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "worksheetId"
    )
    val problems: List<ProblemEntity>
)

@Dao
interface StepMathDao {
    @Transaction
    @Query("SELECT * FROM worksheet_sessions ORDER BY createdAt DESC")
    fun observeWorksheetsWithProblems(): Flow<List<WorksheetWithProblems>>

    @Transaction
    @Query("SELECT * FROM worksheet_sessions WHERE id = :worksheetId LIMIT 1")
    fun observeWorksheetById(worksheetId: Long): Flow<WorksheetWithProblems?>

    @Query("SELECT * FROM practice_problems ORDER BY createdAt DESC")
    fun observeAllPracticeProblems(): Flow<List<PracticeEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWorksheet(worksheet: WorksheetEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProblems(problems: List<ProblemEntity>): List<Long>

    @Query(
        """
        UPDATE solved_problems 
        SET problemText = :problemText,
            subject = :subject,
            gradeLevel = :gradeLevel,
            isSolved = :isSolved,
            stepsJson = :stepsJson,
            finalAnswer = :finalAnswer,
            conceptSummary = :conceptSummary,
            commonCoreNote = :commonCoreNote
        WHERE id = :problemId
        """
    )
    suspend fun updateProblemSolution(
        problemId: Long,
        problemText: String,
        subject: String,
        gradeLevel: String,
        isSolved: Boolean,
        stepsJson: String,
        finalAnswer: String,
        conceptSummary: String,
        commonCoreNote: String
    )

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPracticeProblem(practice: PracticeEntity): Long

    @Query("SELECT imagePath FROM worksheet_sessions WHERE id = :worksheetId LIMIT 1")
    suspend fun getImagePathByWorksheetId(worksheetId: Long): String?

    @Query("DELETE FROM worksheet_sessions WHERE id = :worksheetId")
    suspend fun deleteWorksheetById(worksheetId: Long)

    @Query("DELETE FROM practice_problems WHERE id = :practiceId")
    suspend fun deletePracticeById(practiceId: Long)
}

@Database(
    entities = [WorksheetEntity::class, ProblemEntity::class, PracticeEntity::class],
    version = 1,
    exportSchema = false
)
abstract class StepMathDatabase : RoomDatabase() {
    abstract fun stepMathDao(): StepMathDao

    companion object {
        @Volatile
        private var instance: StepMathDatabase? = null

        fun getInstance(context: Context): StepMathDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    StepMathDatabase::class.java,
                    "stepmath.db"
                ).build().also { instance = it }
            }
        }
    }
}

object StepMathJsonCodec {
    fun encodeSteps(steps: List<SolutionStep>): String {
        val array = JSONArray()
        steps.forEach { step ->
            val obj = JSONObject()
            obj.put("stepNumber", step.stepNumber)
            obj.put("expression", step.expression)
            obj.put("explanation", step.explanation)
            obj.put("ruleOrConcept", step.ruleOrConcept)
            array.put(obj)
        }
        return array.toString()
    }

    fun decodeSteps(json: String): List<SolutionStep> {
        if (json.isBlank()) return emptyList()
        return try {
            val array = JSONArray(json)
            (0 until array.length()).map { index ->
                val obj = array.getJSONObject(index)
                SolutionStep(
                    stepNumber = obj.optInt("stepNumber", index + 1),
                    expression = obj.optString("expression", ""),
                    explanation = obj.optString("explanation", ""),
                    ruleOrConcept = obj.optString("ruleOrConcept", "")
                )
            }
        } catch (_: Exception) {
            emptyList()
        }
    }
}

fun WorksheetWithProblems.toDomain(): WorksheetSession = WorksheetSession(
    id = worksheet.id,
    title = worksheet.title,
    imagePath = worksheet.imagePath,
    gradeBand = GradeBand.fromName(worksheet.gradeBandName),
    createdAt = worksheet.createdAt,
    problems = problems.sortedBy { it.orderIndex }.map { it.toDomain() }
)

fun ProblemEntity.toDomain(): MathProblemItem = MathProblemItem(
    id = id,
    worksheetId = worksheetId,
    orderIndex = orderIndex,
    box = NormalizedBox(boxTop, boxLeft, boxBottom, boxRight),
    problemText = problemText,
    subject = subject,
    gradeLevel = gradeLevel,
    isSolved = isSolved,
    steps = StepMathJsonCodec.decodeSteps(stepsJson),
    finalAnswer = finalAnswer,
    conceptSummary = conceptSummary,
    commonCoreNote = commonCoreNote
)

fun PracticeEntity.toDomain(): PracticeProblemItem = PracticeProblemItem(
    id = id,
    sourceProblemId = sourceProblemId,
    mode = PracticeMode.fromName(modeName),
    originalProblemText = originalProblemText,
    generatedProblemText = generatedProblemText,
    transformationNote = transformationNote,
    hint = hint,
    steps = StepMathJsonCodec.decodeSteps(stepsJson),
    finalAnswer = finalAnswer,
    createdAt = createdAt
)
