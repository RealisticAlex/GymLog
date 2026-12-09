package com.gymlog.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gymlog.app.data.ExerciseItem
import com.gymlog.app.data.workout.WorkoutTemplateEntity
import com.gymlog.app.ui.theme.*
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun HomeScreen(
    templates: List<WorkoutTemplateEntity>,
    weekCompletedDays: Set<Int>,
    streakDays: Int,
    allExercises: List<ExerciseItem>,
    onStartFreeWorkout: () -> Unit,
    onStartTemplate: (WorkoutTemplateEntity) -> Unit,
    onCreateTemplate: (String, String, List<String>) -> Unit
) {
    var showNewDialog by remember { mutableStateOf(false) }
    val dateHeader = remember {
        SimpleDateFormat("EEE · M月d日", Locale.CHINA).format(Date())
    }
    val todayDow = remember {
        val dow = Calendar.getInstance().get(Calendar.DAY_OF_WEEK)
        if (dow == Calendar.SUNDAY) 7 else dow - 1
    }
    val exerciseMap = remember(allExercises) { allExercises.associateBy { it.id } }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(GymBg)
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 16.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column {
                Text(
                    text = dateHeader,
                    color = GymTextPrimary,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "今天练什么？",
                    color = GymTextMuted,
                    fontSize = 14.sp
                )
            }
        }

        item {
            Surface(
                color = GymSurface,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, GymBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("本周训练", color = GymTextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("本周已练 $streakDays 天", color = GymLime, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            Spacer(Modifier.width(4.dp))
                            Icon(Icons.Rounded.LocalFireDepartment, contentDescription = null, tint = GymOrange, modifier = Modifier.size(16.dp))
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    val labels = listOf("一", "二", "三", "四", "五", "六", "日")
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        labels.forEachIndexed { idx, label ->
                            val dayNum = idx + 1
                            val isToday = dayNum == todayDow
                            val done = weekCompletedDays.contains(dayNum)
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(if (done) GymLime.copy(alpha = 0.16f) else GymSurfaceVariant)
                                        .border(
                                            width = if (isToday) 2.dp else 1.dp,
                                            color = if (isToday) GymLime else GymBorder,
                                            shape = CircleShape
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = label,
                                        color = if (isToday || done) GymTextPrimary else GymTextMuted,
                                        fontWeight = if (isToday) FontWeight.Bold else FontWeight.Medium,
                                        fontSize = 14.sp
                                    )
                                }
                                Spacer(Modifier.height(6.dp))
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .background(
                                            if (done) GymLime else GymSurfaceVariant,
                                            CircleShape
                                        )
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            Button(
                onClick = onStartFreeWorkout,
                colors = ButtonDefaults.buttonColors(containerColor = GymLime, contentColor = GymBg),
                shape = RoundedCornerShape(26.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("开始空白自由训练", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("我的计划模板", color = GymTextPrimary, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                TextButton(onClick = { showNewDialog = true }) {
                    Text("+ 新建", color = GymLime, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        val pairs = templates.chunked(2)
        items(pairs.size) { rowIdx ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                pairs[rowIdx].forEach { tpl ->
                    TemplateCard(
                        template = tpl,
                        exerciseMap = exerciseMap,
                        modifier = Modifier.weight(1f),
                        onStart = { onStartTemplate(tpl) }
                    )
                }
                if (pairs[rowIdx].size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }

    if (showNewDialog) {
        NewTemplateDialog(
            allExercises = allExercises,
            onDismiss = { showNewDialog = false },
            onConfirm = { name, badge, ids ->
                onCreateTemplate(name, badge, ids)
                showNewDialog = false
            }
        )
    }
}

@Composable
private fun TemplateCard(
    template: WorkoutTemplateEntity,
    exerciseMap: Map<String, ExerciseItem>,
    modifier: Modifier = Modifier,
    onStart: () -> Unit
) {
    val ids = remember(template.exerciseIdsCsv) {
        template.exerciseIdsCsv.split(",").filter { it.isNotBlank() }
    }
    val previewNames = remember(ids, exerciseMap) {
        ids.mapNotNull { exerciseMap[it]?.nameZh }.take(3).joinToString("、")
    }
    val daysAgoText = remember(template.lastUsedAt) {
        if (template.lastUsedAt == 0L) "尚未训练"
        else {
            val diffDays = ((System.currentTimeMillis() - template.lastUsedAt) / 86_400_000L).coerceAtLeast(0)
            if (diffDays == 0L) "上次: 今天" else "上次: ${diffDays}天前"
        }
    }

    Surface(
        color = GymSurface,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, GymBorder),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                color = GymLime.copy(alpha = 0.16f),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text(
                    text = template.badge,
                    color = GymLime,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
            Text(
                text = template.name,
                color = GymTextPrimary,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${ids.size} 个动作 · $daysAgoText",
                color = GymTextMuted,
                fontSize = 12.sp
            )
            Text(
                text = if (previewNames.isNotBlank()) "包含 $previewNames" else "点击开始训练",
                color = GymTextMuted.copy(alpha = 0.75f),
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Button(
                onClick = onStart,
                colors = ButtonDefaults.buttonColors(containerColor = GymLime, contentColor = GymBg),
                shape = RoundedCornerShape(20.dp),
                contentPadding = PaddingValues(vertical = 8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("开始训练", fontWeight = FontWeight.Bold, fontSize = 14.sp)
            }
        }
    }
}

@Composable
private fun NewTemplateDialog(
    allExercises: List<ExerciseItem>,
    onDismiss: () -> Unit,
    onConfirm: (String, String, List<String>) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var badge by remember { mutableStateOf("分化") }
    val selected = remember { mutableStateListOf<String>() }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = GymSurface,
        title = { Text("新建训练模板", color = GymTextPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("模板名称（如：上肢推拉）") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = badge,
                    onValueChange = { badge = it },
                    label = { Text("标签（如：推 / 拉 / 腿）") },
                    singleLine = true
                )
                Text("勾选包含动作（已选 ${selected.size} 项）：", color = GymTextMuted, fontSize = 12.sp)
                LazyColumn(modifier = Modifier.height(180.dp)) {
                    items(allExercises.size) { idx ->
                        val ex = allExercises[idx]
                        val checked = selected.contains(ex.id)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { if (checked) selected.remove(ex.id) else selected.add(ex.id) }
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(checked = checked, onCheckedChange = null)
                            Spacer(Modifier.width(8.dp))
                            Text(ex.nameZh, color = GymTextPrimary, fontSize = 14.sp)
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(name, badge, selected.toList()) },
                colors = ButtonDefaults.buttonColors(containerColor = GymLime, contentColor = GymBg)
            ) { Text("保存", fontWeight = FontWeight.Bold) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消", color = GymTextMuted) }
        }
    )
}
