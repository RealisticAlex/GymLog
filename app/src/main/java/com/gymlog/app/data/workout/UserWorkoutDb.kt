package com.gymlog.app.data.workout

import android.content.Context
import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "custom_exercises")
data class CustomExerciseEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "name_zh") val nameZh: String,
    @ColumnInfo(name = "body_part_zh") val bodyPartZh: String,
    @ColumnInfo(name = "equipment_zh") val equipmentZh: String,
    val notes: String = ""
)

@Entity(tableName = "workout_templates")
data class WorkoutTemplateEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val badge: String,
    @ColumnInfo(name = "exercise_ids_csv") val exerciseIdsCsv: String,
    @ColumnInfo(name = "last_used_at") val lastUsedAt: Long = 0L,
    @ColumnInfo(name = "sort_order") val sortOrder: Int = 0
)

@Entity(tableName = "workout_sessions")
data class WorkoutSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "template_id") val templateId: Long? = null,
    val title: String,
    @ColumnInfo(name = "started_at") val startedAt: Long,
    @ColumnInfo(name = "ended_at") val endedAt: Long,
    @ColumnInfo(name = "total_volume_kg") val totalVolumeKg: Double,
    @ColumnInfo(name = "completed_sets") val completedSets: Int
)

@Entity(
    tableName = "workout_sets",
    indices = [
        Index(value = ["session_id"]),
        Index(value = ["exercise_id"])
    ]
)
data class WorkoutSetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "session_id") val sessionId: Long,
    @ColumnInfo(name = "exercise_id") val exerciseId: String,
    @ColumnInfo(name = "set_order") val setOrder: Int,
    @ColumnInfo(name = "set_type") val setType: String,
    @ColumnInfo(name = "weight_kg") val weightKg: Double,
    val reps: Int,
    @ColumnInfo(name = "is_completed") val isCompleted: Boolean,
    @ColumnInfo(name = "completed_at") val completedAt: Long
)

@Dao
interface WorkoutDao {
    @Query("SELECT * FROM custom_exercises ORDER BY id DESC")
    fun observeCustomExercises(): Flow<List<CustomExerciseEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCustomExercise(entity: CustomExerciseEntity)

    @Query("SELECT * FROM workout_templates ORDER BY sort_order ASC, id ASC")
    fun observeTemplates(): Flow<List<WorkoutTemplateEntity>>

    @Query("SELECT COUNT(*) FROM workout_templates")
    suspend fun countTemplates(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTemplate(template: WorkoutTemplateEntity): Long

    @Query("UPDATE workout_templates SET last_used_at = :timestamp WHERE id = :templateId")
    suspend fun updateTemplateLastUsed(templateId: Long, timestamp: Long)

    @Query("SELECT * FROM workout_sessions ORDER BY started_at DESC")
    fun observeSessions(): Flow<List<WorkoutSessionEntity>>

    @Insert
    suspend fun insertSession(session: WorkoutSessionEntity): Long

    @Query("DELETE FROM workout_sessions WHERE id = :sessionId")
    suspend fun deleteSession(sessionId: Long)

    @Query("DELETE FROM workout_sets WHERE session_id = :sessionId")
    suspend fun deleteSetsBySession(sessionId: Long)

    @Insert
    suspend fun insertSets(sets: List<WorkoutSetEntity>)

    @Query("SELECT * FROM workout_sets WHERE is_completed = 1 ORDER BY completed_at DESC")
    fun observeAllCompletedSets(): Flow<List<WorkoutSetEntity>>

    @Query("SELECT * FROM workout_sets WHERE exercise_id = :exerciseId AND is_completed = 1 ORDER BY completed_at DESC, set_order ASC LIMIT 12")
    suspend fun getRecentSetsForExercise(exerciseId: String): List<WorkoutSetEntity>
}

@Database(
    entities = [
        CustomExerciseEntity::class,
        WorkoutTemplateEntity::class,
        WorkoutSessionEntity::class,
        WorkoutSetEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class UserWorkoutDatabase : RoomDatabase() {
    abstract fun workoutDao(): WorkoutDao

    companion object {
        @Volatile
        private var INSTANCE: UserWorkoutDatabase? = null

        fun getInstance(context: Context): UserWorkoutDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    UserWorkoutDatabase::class.java,
                    "user_workout.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
