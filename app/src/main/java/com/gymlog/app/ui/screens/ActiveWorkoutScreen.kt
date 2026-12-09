package com.gymlog.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gymlog.app.data.ExerciseItem
import com.gymlog.app.ui.components.ExerciseMediaSticker
import com.gymlog.app.ui.components.FitnessNumericKeypad
import com.gymlog.app.ui.components.WorkoutSetRow
import com.gymlog.app.ui.components.formatDuration
import com.gymlog.app.ui.theme.*
import com.gymlog.app.ui.viewmodel.ActiveExerciseUi
import com.gymlog.app.ui.viewmodel.ActiveWorkoutUi
import kotlin.math.max

private data class InputTarget(val exIndex: Int, val setIndex: Int, val isWeight: Boolean)

@Composable
fun ActiveWorkoutScreen(
    workout: ActiveWorkoutUi,
    restSecondsLeft: Int,
    elapsedSeconds: Int,
    onCollapse: () -> Unit,
    onFinish: () -> Unit,
    onDiscard: () -> Unit,
    onAdjustRest: (Int) -> Unit,
    onSkipRest: () -> Unit,
    onOpenExerciseDetail: (ExerciseItem) -> Unit,
    onAddExerciseClick: () -> Unit,
    onAddSet: (Int) -> Unit,
    onCycleSetType: (Int, Int) -> Unit,
    onUpdateSet: (Int, Int, String, String) -> Unit,
    onFillPrevious: (Int, Int) -> Unit,
    onToggleComplete: (Int, Int) -> Unit,
    onRemoveSet: (Int, Int) -> Unit
) {
    var focusTarget by remember { mutableStateOf<InputTarget?>(null) }
    var showRestControls by remember { mutableStateOf(false) }
    var showDiscardConfirm by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = GymBg,
        topBar = {
            Surface(color = GymSurface, tonalElevation = 4.dp) {
                Column(modifier = Modifier.statusBarsPadding()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = onCollapse) {
                            Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "收起", tint = GymTextPrimary)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = workout.title,
                                color = GymTextPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 17.sp
                            )
                            Text(
                                text = formatDuration(elapsedSeconds),
                                color = GymTextMuted,
                                fontSize = 12.sp,
                                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum")
                            )
                        }

                        Surface(
                            color = if (restSecondsLeft > 0) GymOrange.copy(alpha = 0.2f) else GymSurfaceVariant,
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(18.dp))
                                .clickable { showRestControls = !showRestControls }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.Timer,
                                    contentDescription = "休息计时",
                                    tint = if (restSecondsLeft > 0) GymOrange else GymTextMuted,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = if (restSecondsLeft > 0) formatDuration(restSecondsLeft) else "休息",
                                    color = if (restSecondsLeft > 0) GymOrange else GymTextMuted,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum")
                                )
                            }
                        }

                        Spacer(Modifier.width(8.dp))

                        Button(
                            onClick = onFinish,
                            colors = ButtonDefaults.buttonColors(containerColor = GymLime, contentColor = GymBg),
                            shape = RoundedCornerShape(18.dp),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp)
                        ) {
                            Text("完成", fontWeight = FontWeight.Bold)
                        }
                    }

                    if (showRestControls) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(GymBg)
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("休息计时：", color = GymTextMuted, fontSize = 12.sp)
                            OutlinedButton(onClick = { onAdjustRest(-15) }, contentPadding = PaddingValues(horizontal = 10.dp)) {
                                Text("-15s", color = GymTextPrimary, fontSize = 12.sp)
                            }
                            OutlinedButton(onClick = { onAdjustRest(15) }, contentPadding = PaddingValues(horizontal = 10.dp)) {
                                Text("+15s", color = GymTextPrimary, fontSize = 12.sp)
                            }
                            OutlinedButton(onClick = { onAdjustRest(90 - restSecondsLeft) }, contentPadding = PaddingValues(horizontal = 10.dp)) {
                                Text("90s", color = GymOrange, fontSize = 12.sp)
                            }
                            Spacer(Modifier.weight(1f))
                            TextButton(onClick = {
                                onSkipRest()
                                showRestControls = false
                            }) { Text("跳过", color = GymTextMuted, fontSize = 12.sp) }
                        }
                    }
                }
            }
        },
        bottomBar = {
            val target = focusTarget
            if (target != null) {
                val ex = workout.exercises.getOrNull(target.exIndex)
                val set = ex?.sets?.getOrNull(target.setIndex)
                if (ex != null && set != null) {
                    FitnessNumericKeypad(
                        isWeightField = target.isWeight,
                        onKeyPress = { ch ->
                            if (target.isWeight) {
                                val next = if (ch == "." && set.weightText.contains(".")) set.weightText else set.weightText + ch
                                onUpdateSet(target.exIndex, target.setIndex, next, set.repsText)
                            } else {
                                onUpdateSet(target.exIndex, target.setIndex, set.weightText, set.repsText + ch)
                            }
                        },
                        onBackspace = {
                            if (target.isWeight) {
                                onUpdateSet(target.exIndex, target.setIndex, set.weightText.dropLast(1), set.repsText)
                            } else {
                                onUpdateSet(target.exIndex, target.setIndex, set.weightText, set.repsText.dropLast(1))
                            }
                        },
                        onStepDelta = { delta ->
                            if (target.isWeight) {
                                val cur = set.weightText.toDoubleOrNull() ?: 0.0
                                val next = max(0.0, cur + delta)
                                val formatted = if (next % 1.0 == 0.0) next.toInt().toString() else next.toString()
                                onUpdateSet(target.exIndex, target.setIndex, formatted, set.repsText)
                            } else {
                                val cur = set.repsText.toIntOrNull() ?: 0
                                val next = max(0, cur + delta.toInt())
                                onUpdateSet(target.exIndex, target.setIndex, set.weightText, next.toString())
                            }
                        },
                        onNext = {
                            if (target.isWeight) {
                                focusTarget = target.copy(isWeight = false)
                            } else if (target.setIndex + 1 < ex.sets.size) {
                                focusTarget = target.copy(setIndex = target.setIndex + 1, isWeight = true)
                            } else {
                                focusTarget = null
                            }
                        },
                        onDismiss = { focusTarget = null }
                    )
                }
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 14.dp),
            contentPadding = PaddingValues(top = 14.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            items(workout.exercises.size) { exIdx ->
                val exUi = workout.exercises[exIdx]
                WorkoutExerciseCard(
                    exIndex = exIdx,
                    exUi = exUi,
                    focusTarget = focusTarget,
                    onOpenDetail = { onOpenExerciseDetail(exUi.exercise) },
                    onAddSet = { onAddSet(exIdx) },
                    onCycleSetType = { sIdx -> onCycleSetType(exIdx, sIdx) },
                    onRemoveSet = { sIdx -> onRemoveSet(exIdx, sIdx) },
                    onFillPrevious = { sIdx -> onFillPrevious(exIdx, sIdx) },
                    onWeightFocus = { sIdx -> focusTarget = InputTarget(exIdx, sIdx, true) },
                    onRepsFocus = { sIdx -> focusTarget = InputTarget(exIdx, sIdx, false) },
                    onToggleComplete = { sIdx -> onToggleComplete(exIdx, sIdx) }
                )
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Button(
                        onClick = onAddExerciseClick,
                        colors = ButtonDefaults.buttonColors(containerColor = GymSurfaceVariant, contentColor = GymLime),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text("添加动作", fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = { showDiscardConfirm = true },
                        border = BorderStroke(1.dp, GymDanger.copy(alpha = 0.5f)),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Text("放弃本次", color = GymDanger)
                    }
                }
            }
        }
    }

    if (showDiscardConfirm) {
        AlertDialog(
            onDismissRequest = { showDiscardConfirm = false },
            containerColor = GymSurface,
            title = { Text("放弃本次训练？", color = GymTextPrimary) },
            text = { Text("当前尚未保存的组次记录将被清空。", color = GymTextMuted) },
            confirmButton = {
                TextButton(onClick = {
                    showDiscardConfirm = false
                    onDiscard()
                }) { Text("确认放弃", color = GymDanger, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showDiscardConfirm = false }) {
                    Text("继续训练", color = GymTextPrimary)
                }
            }
        )
    }
}

@Composable
private fun WorkoutExerciseCard(
    exIndex: Int,
    exUi: ActiveExerciseUi,
    focusTarget: InputTarget?,
    onOpenDetail: () -> Unit,
    onAddSet: () -> Unit,
    onCycleSetType: (Int) -> Unit,
    onRemoveSet: (Int) -> Unit,
    onFillPrevious: (Int) -> Unit,
    onWeightFocus: (Int) -> Unit,
    onRepsFocus: (Int) -> Unit,
    onToggleComplete: (Int) -> Unit
) {
    Surface(
        color = GymSurface,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, GymBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ExerciseMediaSticker(
                    assetUri = exUi.exercise.thumbAsset,
                    size = 56.dp,
                    cornerRadius = 12.dp,
                    onClick = onOpenDetail
                )
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clickable(onClick = onOpenDetail)
                ) {
                    Text(
                        text = exUi.exercise.nameZh,
                        color = GymTextPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp
                    )
                    Text(
                        text = exUi.exercise.nameEn,
                        color = GymTextMuted,
                        fontSize = 12.sp
                    )
                    Spacer(Modifier.height(4.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        SmallMetaTag(exUi.exercise.bodyPartZh)
                        SmallMetaTag(exUi.exercise.equipmentZh)
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("组", color = GymTextMuted, fontSize = 12.sp, textAlign = TextAlign.Center, modifier = Modifier.width(34.dp))
                Text("上次", color = GymTextMuted, fontSize = 12.sp, textAlign = TextAlign.Center, modifier = Modifier.weight(1.1f))
                Text("kg", color = GymTextMuted, fontSize = 12.sp, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
                Text("次", color = GymTextMuted, fontSize = 12.sp, textAlign = TextAlign.Center, modifier = Modifier.weight(0.95f))
                Text("✓", color = GymTextMuted, fontSize = 12.sp, textAlign = TextAlign.Center, modifier = Modifier.width(40.dp))
            }

            var normalCounter = 0
            exUi.sets.forEachIndexed { sIdx, s ->
                if (s.setType == "N") normalCounter++
                WorkoutSetRow(
                    displayIndex = normalCounter,
                    setType = s.setType,
                    previousText = s.previousLabel,
                    weightText = s.weightText,
                    repsText = s.repsText,
                    isCompleted = s.isCompleted,
                    isWeightFocused = focusTarget == InputTarget(exIndex, sIdx, true),
                    isRepsFocused = focusTarget == InputTarget(exIndex, sIdx, false),
                    onCycleSetType = { onCycleSetType(sIdx) },
                    onRemoveSet = { onRemoveSet(sIdx) },
                    onFillPrevious = { onFillPrevious(sIdx) },
                    onWeightClick = { onWeightFocus(sIdx) },
                    onRepsClick = { onRepsFocus(sIdx) },
                    onToggleComplete = { onToggleComplete(sIdx) }
                )
            }

            Spacer(Modifier.height(10.dp))
            Surface(
                color = GymSurfaceVariant,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onAddSet)
            ) {
                Text(
                    text = "+ 添加一组",
                    color = GymTextPrimary,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(vertical = 10.dp)
                )
            }
        }
    }
}

@Composable
private fun SmallMetaTag(text: String) {
    Surface(
        color = GymSurfaceVariant,
        shape = RoundedCornerShape(8.dp)
    ) {
        Text(
            text = text,
            color = GymTextMuted,
            fontSize = 11.sp,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
        )
    }
}
