package com.gymlog.app.data

import com.gymlog.app.data.catalog.CatalogExerciseEntity
import com.gymlog.app.data.catalog.ExerciseCatalogDao
import com.gymlog.app.data.workout.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import org.json.JSONArray

data class ExerciseItem(
    val id: String,
    val nameZh: String,
    val nameEn: String,
    val bodyPartZh: String,
    val equipmentZh: String,
    val targetZh: String,
    val secondaryMuscles: List<String>,
    val stepsZh: List<String>,
    val thumbAsset: String,
    val animAsset: String,
    val isCustom: Boolean = false
)

data class ExerciseHistoryPoint(
    val timestamp: Long,
    val maxWeightKg: Double,
    val bestReps: Int,
    val estimated1Rm: Double,
    val volumeKg: Double
)

class GymRepository(
    private val catalogDao: ExerciseCatalogDao,
    private val workoutDao: WorkoutDao
) {
    fun observeAllExercises(): Flow<List<ExerciseItem>> {
        return combine(
            catalogDao.observeAll(),
            workoutDao.observeCustomExercises()
        ) { catalog, custom ->
            val customItems = custom.map {
                ExerciseItem(
                    id = it.id,
                    nameZh = it.nameZh,
                    nameEn = "Custom Exercise",
                    bodyPartZh = it.bodyPartZh,
                    equipmentZh = it.equipmentZh,
                    targetZh = it.bodyPartZh,
                    secondaryMuscles = emptyList(),
                    stepsZh = if (it.notes.isNotBlank()) listOf(it.notes) else listOf("自定义动作，可在备注中添加要点。"),
                    thumbAsset = "",
                    animAsset = "",
                    isCustom = true
                )
            }
            customItems + catalog.map { it.toDomain() }
        }
    }

    fun observeTemplates(): Flow<List<WorkoutTemplateEntity>> = workoutDao.observeTemplates()
    fun observeSessions(): Flow<List<WorkoutSessionEntity>> = workoutDao.observeSessions()
    fun observeCompletedSets(): Flow<List<WorkoutSetEntity>> = workoutDao.observeAllCompletedSets()

    suspend fun ensureDefaultTemplates() {
        if (workoutDao.countTemplates() > 0) return
        val now = System.currentTimeMillis()
        val dayMs = 86_400_000L
        val defaults = listOf(
            WorkoutTemplateEntity(
                name = "推日 A（胸肩三头）",
                badge = "推",
                exerciseIdsCsv = "0025,0314,0405,0334,0200",
                lastUsedAt = now - 3 * dayMs,
                sortOrder = 0
            ),
            WorkoutTemplateEntity(
                name = "拉日 A（背二头）",
                badge = "拉",
                exerciseIdsCsv = "0652,0027,0160,0294,0312",
                lastUsedAt = now - 5 * dayMs,
                sortOrder = 1
            ),
            WorkoutTemplateEntity(
                name = "腿日（臀腿核心）",
                badge = "腿",
                exerciseIdsCsv = "0043,0032,0739,0417,0001",
                lastUsedAt = now - 6 * dayMs,
                sortOrder = 2
            ),
            WorkoutTemplateEntity(
                name = "手臂与肩部强化",
                badge = "手臂",
                exerciseIdsCsv = "0312,0334,0200,0294",
                lastUsedAt = now - 7 * dayMs,
                sortOrder = 3
            )
        )
        defaults.forEach { workoutDao.insertTemplate(it) }
    }

    suspend fun createTemplate(name: String, badge: String, exerciseIds: List<String>) {
        workoutDao.insertTemplate(
            WorkoutTemplateEntity(
                name = name,
                badge = badge,
                exerciseIdsCsv = exerciseIds.joinToString(","),
                lastUsedAt = 0L,
                sortOrder = 99
            )
        )
    }

    suspend fun addCustomExercise(nameZh: String, bodyPartZh: String, equipmentZh: String) {
        val id = "custom_${System.currentTimeMillis()}"
        workoutDao.insertCustomExercise(
            CustomExerciseEntity(
                id = id,
                nameZh = nameZh,
                bodyPartZh = bodyPartZh,
                equipmentZh = equipmentZh
            )
        )
    }

    suspend fun getLastSessionSetsForExercise(exerciseId: String): List<WorkoutSetEntity> {
        val recent = workoutDao.getRecentSetsForExercise(exerciseId)
        if (recent.isEmpty()) return emptyList()
        val latestSessionId = recent.first().sessionId
        return recent.filter { it.sessionId == latestSessionId }.sortedBy { it.setOrder }
    }

    suspend fun saveCompletedWorkout(
        templateId: Long?,
        title: String,
        startedAt: Long,
        endedAt: Long,
        sets: List<WorkoutSetEntity>
    ) {
        val completed = sets.filter { it.isCompleted }
        val volume = completed.sumOf { it.weightKg * it.reps }
        val sessionId = workoutDao.insertSession(
            WorkoutSessionEntity(
                templateId = templateId,
                title = title,
                startedAt = startedAt,
                endedAt = endedAt,
                totalVolumeKg = volume,
                completedSets = completed.size
            )
        )
        workoutDao.insertSets(completed.map { it.copy(sessionId = sessionId) })
        if (templateId != null) {
            workoutDao.updateTemplateLastUsed(templateId, endedAt)
        }
    }

    suspend fun deleteSession(sessionId: Long) {
        workoutDao.deleteSetsBySession(sessionId)
        workoutDao.deleteSession(sessionId)
    }

    private fun CatalogExerciseEntity.toDomain(): ExerciseItem {
        return ExerciseItem(
            id = id,
            nameZh = nameZh.ifBlank { nameEn },
            nameEn = nameEn,
            bodyPartZh = bodyPartZh,
            equipmentZh = equipmentZh,
            targetZh = targetZh.ifBlank { target },
            secondaryMuscles = parseJsonArray(secondaryMuscles),
            stepsZh = parseJsonArray(stepsZh).ifEmpty { parseJsonArray(stepsEn) },
            thumbAsset = thumbAsset,
            animAsset = animAsset
        )
    }

    private fun parseJsonArray(raw: String): List<String> {
        return runCatching {
            val arr = JSONArray(raw)
            List(arr.length()) { arr.getString(it) }.filter { it.isNotBlank() }
        }.getOrDefault(emptyList())
    }
}
