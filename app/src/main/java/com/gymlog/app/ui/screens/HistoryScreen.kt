package com.gymlog.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gymlog.app.data.ExerciseHistoryPoint
import com.gymlog.app.data.ExerciseItem
import com.gymlog.app.data.workout.WorkoutSessionEntity
import com.gymlog.app.ui.components.OneRmTrendChart
import com.gymlog.app.ui.theme.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HistoryScreen(
    sessions: List<WorkoutSessionEntity>,
    totalVolumeKg: Double,
    exerciseHistoryMap: Map<String, List<ExerciseHistoryPoint>>,
    allExercises: List<ExerciseItem>,
    onDeleteSession: (Long) -> Unit
) {
    val trackedExercises = remember(allExercises, exerciseHistoryMap) {
        allExercises.filter { exerciseHistoryMap.containsKey(it.id) }
    }
    var selectedExId by remember(trackedExercises) { mutableStateOf(trackedExercises.firstOrNull()?.id) }
    val fmt = remember { SimpleDateFormat("M月d日 HH:mm", Locale.CHINA) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(GymBg)
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 16.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("训练记录与进度", color = GymTextPrimary, fontSize = 24.sp, fontWeight = FontWeight.Bold)
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MetricTile("累计训练", "${sessions.size} 次", Modifier.weight(1f))
                MetricTile("累计容量", "${"%.0f".format(totalVolumeKg)} kg", Modifier.weight(1f))
            }
        }

        if (trackedExercises.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("预估 1RM 进步曲线（Epley）", color = GymTextPrimary, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(trackedExercises.size) { idx ->
                            val ex = trackedExercises[idx]
                            val active = ex.id == selectedExId
                            Surface(
                                color = if (active) GymLime else GymSurface,
                                shape = RoundedCornerShape(18.dp),
                                border = BorderStroke(1.dp, if (active) GymLime else GymBorder),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(18.dp))
                                    .clickable { selectedExId = ex.id }
                            ) {
                                Text(
                                    text = ex.nameZh,
                                    color = if (active) GymBg else GymTextPrimary,
                                    fontSize = 12.sp,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                    val pts = selectedExId?.let { exerciseHistoryMap[it] }.orEmpty()
                    OneRmTrendChart(points = pts)
                }
            }
        }

        item {
            Text("历史训练明细", color = GymTextPrimary, fontWeight = FontWeight.Bold, fontSize = 16.sp)
        }

        if (sessions.isEmpty()) {
            item {
                Surface(
                    color = GymSurface,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, GymBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "还没有完成的训练记录，回「开练」页完成你的第一练吧！",
                        color = GymTextMuted,
                        fontSize = 14.sp,
                        modifier = Modifier.padding(20.dp)
                    )
                }
            }
        } else {
            items(sessions.size, key = { sessions[it].id }) { idx ->
                val s = sessions[idx]
                val durationMin = ((s.endedAt - s.startedAt) / 60_000L).coerceAtLeast(1)
                Surface(
                    color = GymSurface,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, GymBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(s.title, color = GymTextPrimary, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            Text(fmt.format(Date(s.startedAt)), color = GymTextMuted, fontSize = 12.sp)
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "耗时 ${durationMin} 分钟 · 完成 ${s.completedSets} 组 · 总容量 ${"%.0f".format(s.totalVolumeKg)} kg",
                                color = GymLime,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        IconButton(onClick = { onDeleteSession(s.id) }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "删除", tint = GymTextMuted)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricTile(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        color = GymSurface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, GymBorder),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(label, color = GymTextMuted, fontSize = 12.sp)
            Spacer(Modifier.height(6.dp))
            Text(value, color = GymLime, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        }
    }
}
