package com.gymlog.app.data.catalog

import android.content.Context
import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Entity(
    tableName = "exercises",
    indices = [
        Index(value = ["body_part"], name = "idx_exercises_body_part"),
        Index(value = ["equipment"], name = "idx_exercises_equipment")
    ]
)
data class CatalogExerciseEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "name_en") val nameEn: String,
    @ColumnInfo(name = "name_zh") val nameZh: String,
    @ColumnInfo(name = "body_part") val bodyPart: String,
    @ColumnInfo(name = "body_part_zh") val bodyPartZh: String,
    @ColumnInfo(name = "equipment") val equipment: String,
    @ColumnInfo(name = "equipment_zh") val equipmentZh: String,
    @ColumnInfo(name = "target") val target: String,
    @ColumnInfo(name = "target_zh") val targetZh: String,
    @ColumnInfo(name = "secondary_muscles") val secondaryMuscles: String,
    @ColumnInfo(name = "steps_zh") val stepsZh: String,
    @ColumnInfo(name = "steps_en") val stepsEn: String,
    @ColumnInfo(name = "thumb_asset") val thumbAsset: String,
    @ColumnInfo(name = "anim_asset") val animAsset: String
)

@Dao
interface ExerciseCatalogDao {
    @Query("SELECT * FROM exercises ORDER BY id ASC")
    fun observeAll(): Flow<List<CatalogExerciseEntity>>

    @Query("SELECT * FROM exercises ORDER BY id ASC")
    suspend fun getAllOnce(): List<CatalogExerciseEntity>

    @Query("SELECT * FROM exercises WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): CatalogExerciseEntity?
}

@Database(
    entities = [CatalogExerciseEntity::class],
    version = 1,
    exportSchema = false
)
abstract class ExerciseCatalogDatabase : RoomDatabase() {
    abstract fun exerciseDao(): ExerciseCatalogDao

    companion object {
        @Volatile
        private var INSTANCE: ExerciseCatalogDatabase? = null

        fun getInstance(context: Context): ExerciseCatalogDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    ExerciseCatalogDatabase::class.java,
                    "exercise_catalog.db"
                )
                    .createFromAsset("databases/exercise_catalog.db")
                    .fallbackToDestructiveMigration()
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
