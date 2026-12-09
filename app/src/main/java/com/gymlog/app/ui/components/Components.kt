package com.gymlog.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.gymlog.app.data.ExerciseHistoryPoint
import com.gymlog.app.data.ExerciseItem
import com.gymlog.app.ui.theme.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

fun formatDuration(seconds: Int): String {
    val m = seconds / 60
    val s = seconds % 60
    return "%02d:%02d".format(m, s)
}

@Composable
fun ExerciseMediaSticker(
    assetUri: String,
    size: Dp,
    cornerRadius: Dp = 12.dp,
    showWebpBadge: Boolean = false,
    onClick: (() -> Unit)? = null
) {
    Surface(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(cornerRadius))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        color = Color.White,
        shape = RoundedCornerShape(cornerRadius),
        border = BorderStroke(1.dp, GymBorder)
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            if (assetUri.isNotBlank()) {
                AsyncImage(
                    model = assetUri,
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(if (size >= 120.dp) 8.dp else 4.dp)
                )
            } else {
                Icon(
                    imageVector = Icons.Rounded.FitnessCenter,
                    contentDescription = null,
                    tint = GymBg,
                    modifier = Modifier.size(size * 0.48f)
                )
            }
            if (showWebpBadge) {
                Surface(
                    color = GymBg.copy(alpha = 0.78f),
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(8.dp)
                ) {
                    Text(
                        text = "WebP 演示",
                        color = GymTextPrimary,
                        fontSize = 11.sp,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun WorkoutSetRow(
    displayIndex: Int,
    setType: String,
    previousText: String,
    weightText: String,
    repsText: String,
    isCompleted: Boolean,
    isWeightFocused: Boolean,
    isRepsFocused: Boolean,
    onCycleSetType: () -> Unit,
    onRemoveSet: () -> Unit,
    onFillPrevious: () -> Unit,
    onWeightClick: () -> Unit,
    onRepsClick: () -> Unit,
    onToggleComplete: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val rowBg by animateColorAsState(
        targetValue = if (isCompleted) GymSuccess.copy(alpha = 0.14f) else Color.Transparent,
        label = "rowBg"
    )
    val badgeLabel = when (setType) {
        "W" -> "W"
        "D" -> "D"
        "F" -> "F"
        else -> displayIndex.toString()
    }
    val badgeColor = when (setType) {
        "W" -> GymOrange
        "D" -> GymBlue
        "F" -> GymDanger
        else -> GymTextPrimary
    }
    val badgeBg = when (setType) {
        "W" -> GymOrange.copy(alpha = 0.22f)
        "D" -> GymBlue.copy(alpha = 0.22f)
        "F" -> GymDanger.copy(alpha = 0.22f)
        else -> GymSurfaceVariant
    }

    val tabular = MaterialTheme.typography.bodyMedium.copy(
        fontFeatureSettings = "tnum",
        fontWeight = FontWeight.SemiBold
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(rowBg, RoundedCornerShape(10.dp))
            .padding(horizontal = 6.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(badgeBg)
                .combinedClickable(
                    onClick = onCycleSetType,
                    onLongClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onRemoveSet()
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(text = badgeLabel, style = tabular, color = badgeColor)
        }

        Text(
            text = previousText,
            style = tabular,
            color = GymTextMuted,
            textAlign = TextAlign.Center,
            maxLines = 1,
            modifier = Modifier
                .weight(1.1f)
                .clip(RoundedCornerShape(8.dp))
                .clickable(enabled = previousText != "—", onClick = onFillPrevious)
                .padding(vertical = 8.dp)
        )

        InputPillBox(
            value = weightText,
            placeholder = "kg",
            isFocused = isWeightFocused,
            modifier = Modifier.weight(1f),
            onClick = onWeightClick
        )

        InputPillBox(
            value = repsText,
            placeholder = "次",
            isFocused = isRepsFocused,
            modifier = Modifier.weight(0.95f),
            onClick = onRepsClick
        )

        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(if (isCompleted) GymSuccess else GymSurfaceVariant)
                .border(
                    width = 1.dp,
                    color = if (isCompleted) GymSuccess else GymBorder,
                    shape = RoundedCornerShape(10.dp)
                )
                .clickable {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onToggleComplete()
                },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = "完成",
                tint = if (isCompleted) GymBg else GymTextMuted,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun InputPillBox(
    value: String,
    placeholder: String,
    isFocused: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .height(40.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(GymSurfaceVariant)
            .border(
                width = if (isFocused) 1.5.dp else 1.dp,
                color = if (isFocused) GymLime else GymBorder,
                shape = RoundedCornerShape(10.dp)
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = value.ifBlank { placeholder },
            style = MaterialTheme.typography.bodyMedium.copy(
                fontFeatureSettings = "tnum",
                fontWeight = FontWeight.Bold
            ),
            color = if (value.isNotBlank()) GymTextPrimary else GymTextMuted.copy(alpha = 0.45f)
        )
    }
}

@Composable
fun FitnessNumericKeypad(
    isWeightField: Boolean,
    onKeyPress: (String) -> Unit,
    onBackspace: () -> Unit,
    onStepDelta: (Double) -> Unit,
    onNext: () -> Unit,
    onDismiss: () -> Unit
) {
    Surface(
        color = GymSurface,
        tonalElevation = 8.dp,
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
        border = BorderStroke(1.dp, GymBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (isWeightField) {
                    StepChip("-2.5kg") { onStepDelta(-2.5) }
                    StepChip("+2.5kg") { onStepDelta(2.5) }
                    StepChip("+5kg") { onStepDelta(5.0) }
                } else {
                    StepChip("-1次") { onStepDelta(-1.0) }
                    StepChip("+1次") { onStepDelta(1.0) }
                    StepChip("+2次") { onStepDelta(2.0) }
                }
                Spacer(modifier = Modifier.weight(1f))
                TextButton(onClick = onDismiss) {
                    Text("收起", color = GymTextMuted, fontSize = 13.sp)
                }
                Button(
                    onClick = onNext,
                    colors = ButtonDefaults.buttonColors(containerColor = GymLime, contentColor = GymBg),
                    shape = RoundedCornerShape(20.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp)
                ) {
                    Text("下一项", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }
            }

            val rows = listOf(
                listOf("1", "2", "3"),
                listOf("4", "5", "6"),
                listOf("7", "8", "9"),
                listOf(".", "0", "DEL")
            )
            rows.forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    row.forEach { key ->
                        Surface(
                            color = if (key == "." || key == "DEL") GymBg else GymSurfaceVariant,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    when (key) {
                                        "DEL" -> onBackspace()
                                        "." -> if (isWeightField) onKeyPress(".")
                                        else -> onKeyPress(key)
                                    }
                                }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                if (key == "DEL") {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.Backspace,
                                        contentDescription = "删除",
                                        tint = GymTextPrimary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                } else {
                                    Text(
                                        text = key,
                                        color = if (key == "." && !isWeightField) GymTextMuted.copy(alpha = 0.3f) else GymTextPrimary,
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.SemiBold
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

@Composable
private fun StepChip(label: String, onClick: () -> Unit) {
    Surface(
        color = GymBg,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, GymBorder),
        modifier = Modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            color = GymTextPrimary,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
        )
    }
}

@Composable
fun ActiveWorkoutMiniBar(
    title: String,
    elapsedSeconds: Int,
    restSecondsLeft: Int,
    onClick: () -> Unit
) {
    Surface(
        color = GymSurface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, GymBorder),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .background(GymLime, CircleShape)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = "$title · ${formatDuration(elapsedSeconds)}",
                color = GymTextPrimary,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (restSecondsLeft > 0) {
                Surface(
                    color = GymOrange.copy(alpha = 0.18f),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Timer,
                            contentDescription = null,
                            tint = GymOrange,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = formatDuration(restSecondsLeft),
                            color = GymOrange,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            } else {
                Text("返回训练 >", color = GymLime, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExerciseDetailBottomSheet(
    exercise: ExerciseItem,
    historyEntries: List<ExerciseHistoryPoint>,
    onDismiss: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = GymSurface,
        dragHandle = { BottomSheetDefaults.DragHandle(color = GymTextMuted.copy(alpha = 0.5f)) }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            ExerciseMediaSticker(
                assetUri = exercise.animAsset,
                size = 200.dp,
                cornerRadius = 20.dp,
                showWebpBadge = exercise.animAsset.isNotBlank()
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = exercise.nameZh,
                color = GymTextPrimary,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = exercise.nameEn,
                color = GymTextMuted,
                fontSize = 14.sp
            )
            Spacer(modifier = Modifier.height(12.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("主练", color = GymTextMuted, fontSize = 12.sp)
                Surface(color = GymLime, shape = RoundedCornerShape(14.dp)) {
                    Text(
                        text = exercise.targetZh,
                        color = GymBg,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                if (exercise.secondaryMuscles.isNotEmpty()) {
                    Text("协同", color = GymTextMuted, fontSize = 12.sp)
                    exercise.secondaryMuscles.take(2).forEach { m ->
                        Surface(
                            color = GymSurfaceVariant,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, GymBorder)
                        ) {
                            Text(
                                text = m,
                                color = GymTextPrimary,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            Surface(
                color = GymBg,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(modifier = Modifier.padding(4.dp)) {
                    listOf("动作要领", "历史记录").forEachIndexed { idx, label ->
                        val active = selectedTab == idx
                        Surface(
                            color = if (active) GymLime else Color.Transparent,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { selectedTab = idx }
                        ) {
                            Text(
                                text = label,
                                color = if (active) GymBg else GymTextMuted,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                                fontSize = 14.sp,
                                modifier = Modifier.padding(vertical = 10.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            if (selectedTab == 0) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    exercise.stepsZh.forEachIndexed { idx, step ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .background(GymLime, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "${idx + 1}",
                                    color = GymBg,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = step,
                                color = GymTextPrimary,
                                fontSize = 14.sp,
                                lineHeight = 21.sp,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            } else {
                if (historyEntries.isEmpty()) {
                    Text(
                        text = "暂无该动作的历史记录，完成一次训练后即可在此查看预估 1RM 曲线。",
                        color = GymTextMuted,
                        fontSize = 14.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(vertical = 24.dp)
                    )
                } else {
                    OneRmTrendChart(points = historyEntries)
                    Spacer(modifier = Modifier.height(12.dp))
                    val fmt = remember { SimpleDateFormat("MM/dd", Locale.getDefault()) }
                    historyEntries.reversed().take(6).forEach { pt ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(fmt.format(Date(pt.timestamp)), color = GymTextMuted, fontSize = 13.sp)
                            Text("最高 ${pt.maxWeightKg}kg × ${pt.bestReps}", color = GymTextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            Text("1RM ${"%.1f".format(pt.estimated1Rm)}kg", color = GymLime, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
            Text(
                text = "素材归属 © Gym visual",
                color = GymTextMuted.copy(alpha = 0.6f),
                fontSize = 11.sp
            )
        }
    }
}

@Composable
fun OneRmTrendChart(points: List<ExerciseHistoryPoint>, modifier: Modifier = Modifier) {
    Surface(
        color = GymBg,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, GymBorder),
        modifier = modifier
            .fillMaxWidth()
            .height(150.dp)
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
        ) {
            if (points.isEmpty()) return@Canvas
            val minVal = (points.minOf { it.estimated1Rm } * 0.9).coerceAtLeast(0.0)
            val maxVal = (points.maxOf { it.estimated1Rm } * 1.1).coerceAtLeast(minVal + 1.0)
            val stepX = if (points.size == 1) 0f else size.width / (points.size - 1)

            val coords = points.mapIndexed { idx, pt ->
                val x = if (points.size == 1) size.width / 2f else idx * stepX
                val ratio = ((pt.estimated1Rm - minVal) / (maxVal - minVal)).toFloat()
                val y = size.height * (1f - ratio)
                Offset(x, y)
            }

            if (coords.size > 1) {
                val path = Path().apply {
                    moveTo(coords.first().x, coords.first().y)
                    coords.drop(1).forEach { lineTo(it.x, it.y) }
                }
                drawPath(path = path, color = GymLime, style = Stroke(width = 6f))
            }
            coords.forEach { pt ->
                drawCircle(color = GymLime, radius = 9f, center = pt)
                drawCircle(color = GymBg, radius = 4f, center = pt)
            }
        }
    }
}
