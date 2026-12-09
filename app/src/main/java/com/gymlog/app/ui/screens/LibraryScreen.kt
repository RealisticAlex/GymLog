package com.gymlog.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gymlog.app.data.ExerciseItem
import com.gymlog.app.ui.components.ExerciseMediaSticker
import com.gymlog.app.ui.theme.*

@Composable
fun LibraryScreen(
    exercises: List<ExerciseItem>,
    searchQuery: String,
    selectedBodyPart: String,
    selectedEquipment: String,
    bodyParts: List<String>,
    equipments: List<String>,
    isPickerMode: Boolean,
    onSearchChange: (String) -> Unit,
    onBodyPartSelect: (String) -> Unit,
    onEquipmentSelect: (String) -> Unit,
    onExerciseClick: (ExerciseItem) -> Unit,
    onAddCustomExercise: (String, String, String) -> Unit,
    onConfirmPick: (List<String>) -> Unit,
    onCancelPick: () -> Unit
) {
    val pickedIds = remember { mutableStateListOf<String>() }
    var showCustomDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(GymBg)
            .padding(horizontal = 16.dp)
    ) {
        Spacer(Modifier.height(14.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (isPickerMode) "选择动作加入训练" else "动作库",
                color = GymTextPrimary,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold
            )
            if (isPickerMode) {
                TextButton(onClick = onCancelPick) { Text("取消", color = GymTextMuted) }
            } else {
                OutlinedButton(
                    onClick = { showCustomDialog = true },
                    border = BorderStroke(1.dp, GymLime),
                    shape = RoundedCornerShape(18.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    Text("+ 自定义", color = GymLime, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchChange,
            placeholder = { Text("搜索动作（如：卧推 / Bench）", color = GymTextMuted, fontSize = 14.sp) },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = GymTextMuted) },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { onSearchChange("") }) {
                        Icon(Icons.Rounded.Close, contentDescription = "清除", tint = GymTextMuted)
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = GymSurface,
                unfocusedContainerColor = GymSurface,
                focusedBorderColor = GymLime,
                unfocusedBorderColor = GymBorder,
                focusedTextColor = GymTextPrimary,
                unfocusedTextColor = GymTextPrimary
            ),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(10.dp))
        FilterChipRow(items = bodyParts, selected = selectedBodyPart, onSelect = onBodyPartSelect)
        Spacer(Modifier.height(8.dp))
        FilterChipRow(items = equipments, selected = selectedEquipment, onSelect = onEquipmentSelect)

        Spacer(Modifier.height(10.dp))
        Text("共 ${exercises.size} 个动作", color = GymTextMuted, fontSize = 12.sp)
        Spacer(Modifier.height(8.dp))

        Box(modifier = Modifier.weight(1f)) {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = if (isPickerMode) 80.dp else 16.dp)
            ) {
                items(exercises.size, key = { exercises[it].id }) { idx ->
                    val ex = exercises[idx]
                    val isSelected = pickedIds.contains(ex.id)
                    Surface(
                        color = GymSurface,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, if (isSelected) GymLime else GymBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                if (isPickerMode) {
                                    if (isSelected) pickedIds.remove(ex.id) else pickedIds.add(ex.id)
                                } else {
                                    onExerciseClick(ex)
                                }
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            ExerciseMediaSticker(
                                assetUri = ex.thumbAsset,
                                size = 52.dp,
                                cornerRadius = 12.dp
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(ex.nameZh, color = GymTextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                                Text(ex.nameEn, color = GymTextMuted, fontSize = 12.sp)
                                Spacer(Modifier.height(4.dp))
                                Text("${ex.targetZh} · ${ex.equipmentZh}", color = GymTextMuted, fontSize = 11.sp)
                            }
                            if (isPickerMode) {
                                Checkbox(checked = isSelected, onCheckedChange = null)
                            } else {
                                Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = GymTextMuted)
                            }
                        }
                    }
                }
            }

            if (isPickerMode) {
                Button(
                    onClick = { onConfirmPick(pickedIds.toList()) },
                    enabled = pickedIds.isNotEmpty(),
                    colors = ButtonDefaults.buttonColors(containerColor = GymLime, contentColor = GymBg),
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(bottom = 14.dp)
                        .height(50.dp)
                ) {
                    Text("确认添加（已选 ${pickedIds.size} 项）", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                }
            }
        }
    }

    if (showCustomDialog) {
        var name by remember { mutableStateOf("") }
        var bodyPart by remember { mutableStateOf("胸部") }
        var equipment by remember { mutableStateOf("固定器械") }
        AlertDialog(
            onDismissRequest = { showCustomDialog = false },
            containerColor = GymSurface,
            title = { Text("新增自定义动作", color = GymTextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("动作名称") }, singleLine = true)
                    OutlinedTextField(value = bodyPart, onValueChange = { bodyPart = it }, label = { Text("训练部位") }, singleLine = true)
                    OutlinedTextField(value = equipment, onValueChange = { equipment = it }, label = { Text("使用器械") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onAddCustomExercise(name, bodyPart, equipment)
                        showCustomDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = GymLime, contentColor = GymBg)
                ) { Text("添加", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showCustomDialog = false }) { Text("取消", color = GymTextMuted) }
            }
        )
    }
}

@Composable
private fun FilterChipRow(items: List<String>, selected: String, onSelect: (String) -> Unit) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(items.size) { idx ->
            val label = items[idx]
            val active = label == selected
            Surface(
                color = if (active) GymLime else GymSurface,
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, if (active) GymLime else GymBorder),
                modifier = Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .clickable { onSelect(label) }
            ) {
                Text(
                    text = label,
                    color = if (active) GymBg else GymTextPrimary,
                    fontSize = 13.sp,
                    fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                )
            }
        }
    }
}
