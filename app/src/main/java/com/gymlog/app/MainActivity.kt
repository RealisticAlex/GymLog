package com.gymlog.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.lifecycle.viewmodel.compose.viewModel
import com.gymlog.app.ui.components.ActiveWorkoutMiniBar
import com.gymlog.app.ui.components.ExerciseDetailBottomSheet
import com.gymlog.app.ui.screens.ActiveWorkoutScreen
import com.gymlog.app.ui.screens.HistoryScreen
import com.gymlog.app.ui.screens.HomeScreen
import com.gymlog.app.ui.screens.LibraryScreen
import com.gymlog.app.ui.theme.GymBg
import com.gymlog.app.ui.theme.GymLime
import com.gymlog.app.ui.theme.GymLogTheme
import com.gymlog.app.ui.theme.GymSurface
import com.gymlog.app.ui.theme.GymTextMuted
import com.gymlog.app.ui.viewmodel.GymTab
import com.gymlog.app.ui.viewmodel.GymViewModel
import com.gymlog.app.ui.viewmodel.GymViewModelFactory

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(GymBg.toArgb()),
            navigationBarStyle = SystemBarStyle.dark(GymSurface.toArgb())
        )
        val app = application as GymLogApp
        setContent {
            GymLogTheme {
                val vm: GymViewModel = viewModel(factory = GymViewModelFactory(app.repository))
                GymRootApp(vm)
            }
        }
    }
}

@Composable
fun GymRootApp(vm: GymViewModel) {
    val uiState by vm.uiState.collectAsState()

    if (uiState.activeWorkout != null && uiState.isWorkoutExpanded) {
        ActiveWorkoutScreen(
            workout = uiState.activeWorkout!!,
            restSecondsLeft = uiState.restSecondsLeft,
            elapsedSeconds = uiState.workoutElapsedSeconds,
            onCollapse = { vm.collapseWorkout() },
            onFinish = { vm.finishWorkout() },
            onDiscard = { vm.discardWorkout() },
            onAdjustRest = { vm.adjustRestTimer(it) },
            onSkipRest = { vm.skipRestTimer() },
            onOpenExerciseDetail = { vm.openExerciseDetail(it) },
            onAddExerciseClick = { vm.openLibraryPickerForWorkout() },
            onAddSet = { vm.addSet(it) },
            onCycleSetType = { exIdx, setIdx -> vm.cycleSetType(exIdx, setIdx) },
            onUpdateSet = { exIdx, setIdx, w, r -> vm.updateSetValues(exIdx, setIdx, w, r) },
            onFillPrevious = { exIdx, setIdx -> vm.fillSetFromPrevious(exIdx, setIdx) },
            onToggleComplete = { exIdx, setIdx -> vm.toggleSetComplete(exIdx, setIdx) },
            onRemoveSet = { exIdx, setIdx -> vm.removeSet(exIdx, setIdx) }
        )
    } else {
        Scaffold(
            containerColor = GymBg,
            bottomBar = {
                Column {
                    if (uiState.activeWorkout != null && !uiState.isPickerMode) {
                        ActiveWorkoutMiniBar(
                            title = uiState.activeWorkout!!.title,
                            elapsedSeconds = uiState.workoutElapsedSeconds,
                            restSecondsLeft = uiState.restSecondsLeft,
                            onClick = { vm.expandWorkout() }
                        )
                    }
                    if (!uiState.isPickerMode) {
                        NavigationBar(containerColor = GymSurface) {
                            NavigationBarItem(
                                selected = uiState.currentTab == GymTab.HOME,
                                onClick = { vm.selectTab(GymTab.HOME) },
                                icon = { Icon(Icons.Rounded.FitnessCenter, contentDescription = "开练") },
                                label = { Text("开练") },
                                colors = navItemColors()
                            )
                            NavigationBarItem(
                                selected = uiState.currentTab == GymTab.LIBRARY,
                                onClick = { vm.selectTab(GymTab.LIBRARY) },
                                icon = { Icon(Icons.AutoMirrored.Rounded.MenuBook, contentDescription = "动作库") },
                                label = { Text("动作库") },
                                colors = navItemColors()
                            )
                            NavigationBarItem(
                                selected = uiState.currentTab == GymTab.HISTORY,
                                onClick = { vm.selectTab(GymTab.HISTORY) },
                                icon = { Icon(Icons.Rounded.BarChart, contentDescription = "记录") },
                                label = { Text("记录") },
                                colors = navItemColors()
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (uiState.isPickerMode) {
                    LibraryScreen(
                        exercises = uiState.filteredExercises,
                        searchQuery = uiState.searchQuery,
                        selectedBodyPart = uiState.selectedBodyPart,
                        selectedEquipment = uiState.selectedEquipment,
                        bodyParts = uiState.availableBodyParts,
                        equipments = uiState.availableEquipments,
                        isPickerMode = true,
                        onSearchChange = vm::onSearchChange,
                        onBodyPartSelect = vm::onBodyPartSelect,
                        onEquipmentSelect = vm::onEquipmentSelect,
                        onExerciseClick = { vm.openExerciseDetail(it) },
                        onAddCustomExercise = { name, bp, eq -> vm.addCustomExercise(name, bp, eq) },
                        onConfirmPick = { ids -> vm.addExercisesToActiveWorkout(ids) },
                        onCancelPick = { vm.cancelLibraryPicker() }
                    )
                } else {
                    when (uiState.currentTab) {
                        GymTab.HOME -> HomeScreen(
                            templates = uiState.templates,
                            weekCompletedDays = uiState.weekCompletedDays,
                            streakDays = uiState.streakDays,
                            onStartFreeWorkout = { vm.startFreeWorkout() },
                            onStartTemplate = { vm.startTemplateWorkout(it) },
                            onCreateTemplate = { name, tag, exIds -> vm.createTemplate(name, tag, exIds) },
                            allExercises = uiState.allExercises
                        )
                        GymTab.LIBRARY -> LibraryScreen(
                            exercises = uiState.filteredExercises,
                            searchQuery = uiState.searchQuery,
                            selectedBodyPart = uiState.selectedBodyPart,
                            selectedEquipment = uiState.selectedEquipment,
                            bodyParts = uiState.availableBodyParts,
                            equipments = uiState.availableEquipments,
                            isPickerMode = false,
                            onSearchChange = vm::onSearchChange,
                            onBodyPartSelect = vm::onBodyPartSelect,
                            onEquipmentSelect = vm::onEquipmentSelect,
                            onExerciseClick = { vm.openExerciseDetail(it) },
                            onAddCustomExercise = { name, bp, eq -> vm.addCustomExercise(name, bp, eq) },
                            onConfirmPick = {},
                            onCancelPick = {}
                        )
                        GymTab.HISTORY -> HistoryScreen(
                            sessions = uiState.historySessions,
                            totalVolumeKg = uiState.totalVolumeKg,
                            exerciseHistoryMap = uiState.exerciseHistoryMap,
                            allExercises = uiState.allExercises,
                            onDeleteSession = { vm.deleteSession(it) }
                        )
                    }
                }
            }
        }
    }

    uiState.detailExercise?.let { exercise ->
        ExerciseDetailBottomSheet(
            exercise = exercise,
            historyEntries = uiState.exerciseHistoryMap[exercise.id].orEmpty(),
            onDismiss = { vm.closeExerciseDetail() }
        )
    }
}

@Composable
private fun navItemColors() = NavigationBarItemDefaults.colors(
    selectedIconColor = GymLime,
    selectedTextColor = GymLime,
    indicatorColor = GymLime.copy(alpha = 0.16f),
    unselectedIconColor = GymTextMuted,
    unselectedTextColor = GymTextMuted
)
