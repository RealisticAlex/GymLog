package com.gymlog.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.gymlog.app.data.ExerciseHistoryPoint
import com.gymlog.app.data.ExerciseItem
import com.gymlog.app.data.GymRepository
import com.gymlog.app.data.workout.WorkoutSessionEntity
import com.gymlog.app.data.workout.WorkoutSetEntity
import com.gymlog.app.data.workout.WorkoutTemplateEntity
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.Calendar
import kotlin.math.max

enum class GymTab { HOME, LIBRARY, HISTORY }

data class ActiveSetUi(
    val id: String,
    val setType: String = "N",
    val previousWeight: Double? = null,
    val previousReps: Int? = null,
    val weightText: String = "",
    val repsText: String = "",
    val isCompleted: Boolean = false
) {
    val previousLabel: String
        get() = if (previousWeight != null && previousReps != null) {
            val w = if (previousWeight % 1.0 == 0.0) previousWeight.toInt().toString() else previousWeight.toString()
            "${w}×$previousReps"
        } else "—"
}

data class ActiveExerciseUi(
    val exercise: ExerciseItem,
    val defaultRestSec: Int = 90,
    val sets: List<ActiveSetUi>
)

data class ActiveWorkoutUi(
    val templateId: Long?,
    val title: String,
    val startedAt: Long,
    val exercises: List<ActiveExerciseUi>
)

data class GymUiState(
    val currentTab: GymTab = GymTab.HOME,
    val allExercises: List<ExerciseItem> = emptyList(),
    val filteredExercises: List<ExerciseItem> = emptyList(),
    val searchQuery: String = "",
    val selectedBodyPart: String = "全部部位",
    val selectedEquipment: String = "全部器械",
    val availableBodyParts: List<String> = listOf("全部部位"),
    val availableEquipments: List<String> = listOf("全部器械"),
    val templates: List<WorkoutTemplateEntity> = emptyList(),
    val historySessions: List<WorkoutSessionEntity> = emptyList(),
    val totalVolumeKg: Double = 0.0,
    val weekCompletedDays: Set<Int> = emptySet(),
    val streakDays: Int = 0,
    val exerciseHistoryMap: Map<String, List<ExerciseHistoryPoint>> = emptyMap(),
    val activeWorkout: ActiveWorkoutUi? = null,
    val isWorkoutExpanded: Boolean = true,
    val isPickerMode: Boolean = false,
    val workoutElapsedSeconds: Int = 0,
    val restSecondsLeft: Int = 0,
    val detailExercise: ExerciseItem? = null
)

class GymViewModel(private val repo: GymRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(GymUiState())
    val uiState: StateFlow<GymUiState> = _uiState.asStateFlow()

    private var elapsedJob: Job? = null
    private var restJob: Job? = null

    init {
        viewModelScope.launch { repo.ensureDefaultTemplates() }

        viewModelScope.launch {
            repo.observeAllExercises().collect { items ->
                val parts = listOf("全部部位") + items.map { it.bodyPartZh }.distinct()
                val equips = listOf("全部器械") + items.map { it.equipmentZh }.distinct()
                _uiState.update { state ->
                    state.copy(
                        allExercises = items,
                        availableBodyParts = parts,
                        availableEquipments = equips,
                        filteredExercises = filterItems(items, state.searchQuery, state.selectedBodyPart, state.selectedEquipment)
                    )
                }
            }
        }

        viewModelScope.launch {
            repo.observeTemplates().collect { list ->
                _uiState.update { it.copy(templates = list) }
            }
        }

        viewModelScope.launch {
            combine(repo.observeSessions(), repo.observeCompletedSets()) { sessions, sets ->
                val totalVol = sessions.sumOf { it.totalVolumeKg }
                val weekDays = computeCurrentWeekDays(sessions)
                val historyMap = buildExerciseHistoryMap(sets)
                Triple(sessions, totalVol, Pair(weekDays, historyMap))
            }.collect { (sessions, totalVol, pair) ->
                _uiState.update {
                    it.copy(
                        historySessions = sessions,
                        totalVolumeKg = totalVol,
                        weekCompletedDays = pair.first,
                        streakDays = max(pair.first.size, if (sessions.isNotEmpty()) 1 else 0),
                        exerciseHistoryMap = pair.second
                    )
                }
            }
        }
    }

    fun selectTab(tab: GymTab) = _uiState.update { it.copy(currentTab = tab) }

    fun onSearchChange(q: String) = _uiState.update { s ->
        s.copy(searchQuery = q, filteredExercises = filterItems(s.allExercises, q, s.selectedBodyPart, s.selectedEquipment))
    }

    fun onBodyPartSelect(bp: String) = _uiState.update { s ->
        s.copy(selectedBodyPart = bp, filteredExercises = filterItems(s.allExercises, s.searchQuery, bp, s.selectedEquipment))
    }

    fun onEquipmentSelect(eq: String) = _uiState.update { s ->
        s.copy(selectedEquipment = eq, filteredExercises = filterItems(s.allExercises, s.searchQuery, s.selectedBodyPart, eq))
    }

    fun openExerciseDetail(exercise: ExerciseItem) = _uiState.update { it.copy(detailExercise = exercise) }
    fun closeExerciseDetail() = _uiState.update { it.copy(detailExercise = null) }

    fun addCustomExercise(nameZh: String, bodyPartZh: String, equipmentZh: String) {
        if (nameZh.isBlank()) return
        viewModelScope.launch { repo.addCustomExercise(nameZh.trim(), bodyPartZh, equipmentZh) }
    }

    fun createTemplate(name: String, badge: String, exerciseIds: List<String>) {
        if (name.isBlank() || exerciseIds.isEmpty()) return
        viewModelScope.launch { repo.createTemplate(name.trim(), badge.ifBlank { "自定" }, exerciseIds) }
    }

    fun startFreeWorkout() {
        startWorkoutSession(templateId = null, title = "自由训练", exerciseIds = emptyList())
    }

    fun startTemplateWorkout(template: WorkoutTemplateEntity) {
        val ids = template.exerciseIdsCsv.split(",").filter { it.isNotBlank() }
        startWorkoutSession(templateId = template.id, title = template.name, exerciseIds = ids)
    }

    private fun startWorkoutSession(templateId: Long?, title: String, exerciseIds: List<String>) {
        viewModelScope.launch {
            val map = _uiState.value.allExercises.associateBy { it.id }
            val activeExList = exerciseIds.mapNotNull { id ->
                val ex = map[id] ?: return@mapNotNull null
                buildActiveExercise(ex)
            }
            _uiState.update {
                it.copy(
                    activeWorkout = ActiveWorkoutUi(
                        templateId = templateId,
                        title = title,
                        startedAt = System.currentTimeMillis(),
                        exercises = activeExList
                    ),
                    isWorkoutExpanded = true,
                    workoutElapsedSeconds = 0,
                    restSecondsLeft = 0
                )
            }
            startElapsedTicker()
        }
    }

    private suspend fun buildActiveExercise(ex: ExerciseItem): ActiveExerciseUi {
        val prev = repo.getLastSessionSetsForExercise(ex.id)
        val sets = if (prev.isNotEmpty()) {
            prev.mapIndexed { idx, s ->
                ActiveSetUi(
                    id = "${ex.id}_${System.nanoTime()}_$idx",
                    setType = s.setType,
                    previousWeight = s.weightKg,
                    previousReps = s.reps,
                    weightText = formatWeight(s.weightKg),
                    repsText = s.reps.toString(),
                    isCompleted = false
                )
            }
        } else {
            listOf(
                ActiveSetUi(id = "${ex.id}_w_${System.nanoTime()}", setType = "W"),
                ActiveSetUi(id = "${ex.id}_1_${System.nanoTime()}", setType = "N"),
                ActiveSetUi(id = "${ex.id}_2_${System.nanoTime()}", setType = "N"),
                ActiveSetUi(id = "${ex.id}_3_${System.nanoTime()}", setType = "N")
            )
        }
        return ActiveExerciseUi(exercise = ex, sets = sets)
    }

    fun collapseWorkout() = _uiState.update { it.copy(isWorkoutExpanded = false) }
    fun expandWorkout() = _uiState.update { it.copy(isWorkoutExpanded = true, isPickerMode = false) }
    fun openLibraryPickerForWorkout() = _uiState.update { it.copy(isWorkoutExpanded = false, isPickerMode = true) }
    fun cancelLibraryPicker() = _uiState.update { it.copy(isPickerMode = false, isWorkoutExpanded = true) }

    fun addExercisesToActiveWorkout(ids: List<String>) {
        viewModelScope.launch {
            val map = _uiState.value.allExercises.associateBy { it.id }
            val newlyBuilt = ids.mapNotNull { map[it] }.map { buildActiveExercise(it) }
            _uiState.update { state ->
                val cur = state.activeWorkout ?: return@update state
                state.copy(
                    activeWorkout = cur.copy(exercises = cur.exercises + newlyBuilt),
                    isPickerMode = false,
                    isWorkoutExpanded = true
                )
            }
        }
    }

    fun addSet(exIndex: Int) = updateWorkoutExercise(exIndex) { ex ->
        val last = ex.sets.lastOrNull()
        ex.copy(
            sets = ex.sets + ActiveSetUi(
                id = "${ex.exercise.id}_${System.nanoTime()}",
                setType = "N",
                weightText = last?.weightText.orEmpty(),
                repsText = last?.repsText.orEmpty()
            )
        )
    }

    fun removeSet(exIndex: Int, setIndex: Int) = updateWorkoutExercise(exIndex) { ex ->
        if (ex.sets.size <= 1) ex else ex.copy(sets = ex.sets.filterIndexed { i, _ -> i != setIndex })
    }

    fun cycleSetType(exIndex: Int, setIndex: Int) {
        val order = listOf("W", "N", "D", "F")
        updateWorkoutSet(exIndex, setIndex) { s ->
            val next = order[(order.indexOf(s.setType) + 1) % order.size]
            s.copy(setType = next)
        }
    }

    fun updateSetValues(exIndex: Int, setIndex: Int, weight: String, reps: String) {
        updateWorkoutSet(exIndex, setIndex) { it.copy(weightText = weight, repsText = reps) }
    }

    fun fillSetFromPrevious(exIndex: Int, setIndex: Int) {
        updateWorkoutSet(exIndex, setIndex) { s ->
            if (s.previousWeight != null && s.previousReps != null) {
                s.copy(weightText = formatWeight(s.previousWeight), repsText = s.previousReps.toString())
            } else s
        }
    }

    fun toggleSetComplete(exIndex: Int, setIndex: Int) {
        var becameCompleted = false
        var restSec = 90
        _uiState.update { state ->
            val workout = state.activeWorkout ?: return@update state
            val updatedExercises = workout.exercises.mapIndexed { eIdx, ex ->
                if (eIdx != exIndex) ex
                else {
                    restSec = ex.defaultRestSec
                    ex.copy(sets = ex.sets.mapIndexed { sIdx, s ->
                        if (sIdx != setIndex) s
                        else {
                            val nextComplete = !s.isCompleted
                            becameCompleted = nextComplete
                            s.copy(
                                isCompleted = nextComplete,
                                weightText = s.weightText.ifBlank { s.previousWeight?.let(::formatWeight) ?: "0" },
                                repsText = s.repsText.ifBlank { s.previousReps?.toString() ?: "8" }
                            )
                        }
                    })
                }
            }
            state.copy(activeWorkout = workout.copy(exercises = updatedExercises))
        }
        if (becameCompleted) startRestTimer(restSec)
    }

    fun finishWorkout() {
        val workout = _uiState.value.activeWorkout ?: return
        val now = System.currentTimeMillis()
        val entities = workout.exercises.flatMap { ex ->
            ex.sets.mapIndexedNotNull { idx, s ->
                if (!s.isCompleted) null
                else WorkoutSetEntity(
                    sessionId = 0L,
                    exerciseId = ex.exercise.id,
                    setOrder = idx,
                    setType = s.setType,
                    weightKg = s.weightText.toDoubleOrNull() ?: 0.0,
                    reps = s.repsText.toIntOrNull() ?: 0,
                    isCompleted = true,
                    completedAt = now
                )
            }
        }
        viewModelScope.launch {
            if (entities.isNotEmpty()) {
                repo.saveCompletedWorkout(
                    templateId = workout.templateId,
                    title = workout.title,
                    startedAt = workout.startedAt,
                    endedAt = now,
                    sets = entities
                )
            }
            discardWorkout()
        }
    }

    fun discardWorkout() {
        elapsedJob?.cancel()
        restJob?.cancel()
        _uiState.update {
            it.copy(
                activeWorkout = null,
                isWorkoutExpanded = false,
                isPickerMode = false,
                workoutElapsedSeconds = 0,
                restSecondsLeft = 0
            )
        }
    }

    fun deleteSession(sessionId: Long) {
        viewModelScope.launch { repo.deleteSession(sessionId) }
    }

    fun adjustRestTimer(deltaSec: Int) {
        val next = max(0, _uiState.value.restSecondsLeft + deltaSec)
        if (next == 0) skipRestTimer() else startRestTimer(next)
    }

    fun skipRestTimer() {
        restJob?.cancel()
        _uiState.update { it.copy(restSecondsLeft = 0) }
    }

    private fun startElapsedTicker() {
        elapsedJob?.cancel()
        elapsedJob = viewModelScope.launch {
            while (true) {
                delay(1000)
                _uiState.update { it.copy(workoutElapsedSeconds = it.workoutElapsedSeconds + 1) }
            }
        }
    }

    private fun startRestTimer(seconds: Int) {
        restJob?.cancel()
        _uiState.update { it.copy(restSecondsLeft = seconds) }
        restJob = viewModelScope.launch {
            while (_uiState.value.restSecondsLeft > 0) {
                delay(1000)
                _uiState.update { it.copy(restSecondsLeft = max(0, it.restSecondsLeft - 1)) }
            }
        }
    }

    private fun updateWorkoutExercise(exIndex: Int, transform: (ActiveExerciseUi) -> ActiveExerciseUi) {
        _uiState.update { state ->
            val cur = state.activeWorkout ?: return@update state
            state.copy(
                activeWorkout = cur.copy(
                    exercises = cur.exercises.mapIndexed { i, ex -> if (i == exIndex) transform(ex) else ex }
                )
            )
        }
    }

    private fun updateWorkoutSet(exIndex: Int, setIndex: Int, transform: (ActiveSetUi) -> ActiveSetUi) {
        updateWorkoutExercise(exIndex) { ex ->
            ex.copy(sets = ex.sets.mapIndexed { i, s -> if (i == setIndex) transform(s) else s })
        }
    }

    private fun filterItems(items: List<ExerciseItem>, q: String, bp: String, eq: String): List<ExerciseItem> {
        val query = q.trim().lowercase()
        return items.filter { item ->
            val matchBp = bp == "全部部位" || item.bodyPartZh == bp
            val matchEq = eq == "全部器械" || item.equipmentZh == eq
            val matchQ = query.isEmpty() ||
                item.nameZh.lowercase().contains(query) ||
                item.nameEn.lowercase().contains(query) ||
                item.targetZh.lowercase().contains(query)
            matchBp && matchEq && matchQ
        }
    }

    private fun computeCurrentWeekDays(sessions: List<WorkoutSessionEntity>): Set<Int> {
        val cal = Calendar.getInstance()
        val curWeek = cal.get(Calendar.WEEK_OF_YEAR)
        val curYear = cal.get(Calendar.YEAR)
        return sessions.mapNotNull { s ->
            val c = Calendar.getInstance().apply { timeInMillis = s.startedAt }
            if (c.get(Calendar.YEAR) == curYear && c.get(Calendar.WEEK_OF_YEAR) == curWeek) {
                val dow = c.get(Calendar.DAY_OF_WEEK)
                if (dow == Calendar.SUNDAY) 7 else dow - 1
            } else null
        }.toSet()
    }

    private fun buildExerciseHistoryMap(sets: List<WorkoutSetEntity>): Map<String, List<ExerciseHistoryPoint>> {
        return sets.groupBy { it.exerciseId }.mapValues { (_, exSets) ->
            exSets.groupBy { it.sessionId }.values.map { sessionSets ->
                val best = sessionSets.maxByOrNull { epley1Rm(it.weightKg, it.reps) } ?: sessionSets.first()
                ExerciseHistoryPoint(
                    timestamp = sessionSets.maxOf { it.completedAt },
                    maxWeightKg = sessionSets.maxOf { it.weightKg },
                    bestReps = best.reps,
                    estimated1Rm = epley1Rm(best.weightKg, best.reps),
                    volumeKg = sessionSets.sumOf { it.weightKg * it.reps }
                )
            }.sortedBy { it.timestamp }
        }
    }

    private fun epley1Rm(weight: Double, reps: Int): Double {
        if (reps <= 1) return weight
        return weight * (1.0 + reps / 30.0)
    }

    private fun formatWeight(w: Double): String =
        if (w % 1.0 == 0.0) w.toInt().toString() else w.toString()
}

class GymViewModelFactory(private val repo: GymRepository) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T = GymViewModel(repo) as T
}
