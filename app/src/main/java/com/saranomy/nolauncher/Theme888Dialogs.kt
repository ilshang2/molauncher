// molauncher contributors: added for 888theme settings and Daily Prophet customization, 2026-12-17. SPDX-License-Identifier: Apache-2.0
package com.saranomy.nolauncher

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun Theme888SettingsDialog(
    activeTheme: HomeThemeSpec,
    fullscreenEnabled: Boolean,
    prophetUseLineArt: Boolean,
    prophetSlotCount: Int,
    onSelectTheme: (HomeThemeSpec) -> Unit,
    onToggleFullscreen: (Boolean) -> Unit,
    onToggleProphetLineArt: (Boolean) -> Unit,
    onOpenProphetPicker: () -> Unit,
    onOpenClassicFavorites: () -> Unit,
    onOpenWidgetPicker: () -> Unit,
    onOpenAllApps: () -> Unit,
    onOpenSystemSettings: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        titleContentColor = Color.Black,
        textContentColor = Color.Black,
        title = {
            Column {
                Text("888theme 桌面主題設定", fontSize = 19.sp, fontWeight = FontWeight.Bold)
                Text(
                    "可自由切換多種首頁版面，原版首頁完整保留",
                    fontSize = 12.sp,
                    color = Color(0xFF444444)
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("選擇首頁主題", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                HomeThemeRegistry.themes.forEach { spec ->
                    val selected = spec.id == activeTheme.id
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(
                                width = if (selected) 2.dp else 1.dp,
                                color = if (selected) Color.Black else Color(0xFF999999),
                                shape = RoundedCornerShape(8.dp)
                            )
                            .clickable { onSelectTheme(spec) }
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = selected,
                            onClick = { onSelectTheme(spec) },
                            colors = RadioButtonDefaults.colors(
                                selectedColor = Color.Black,
                                unselectedColor = Color(0xFF555555)
                            )
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(spec.title, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color.Black)
                            Text(spec.subtitle, fontSize = 12.sp, color = Color(0xFF444444))
                        }
                    }
                }

                HorizontalDivider(color = Color(0xFFCCCCCC))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onToggleFullscreen(!fullscreenEnabled) }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("全螢幕隱藏系統時間列", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                        Text(
                            "隱藏上方系統時間與導覽條（從頂端下滑可暫時叫出）",
                            fontSize = 11.5.sp,
                            color = Color(0xFF444444)
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Switch(
                        checked = fullscreenEnabled,
                        onCheckedChange = onToggleFullscreen,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = Color.Black,
                            uncheckedThumbColor = Color.Black,
                            uncheckedTrackColor = Color.White,
                            uncheckedBorderColor = Color.Black
                        )
                    )
                }

                if (activeTheme.id == HomeThemeRegistry.ID_DAILY_PROPHET) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onToggleProphetLineArt(!prophetUseLineArt) }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("魔法線條向量圖示", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                            Text(
                                "開啟時優先顯示報紙線條插畫，關閉則顯示灰階原圖示",
                                fontSize = 11.5.sp,
                                color = Color(0xFF444444)
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Switch(
                            checked = prophetUseLineArt,
                            onCheckedChange = onToggleProphetLineArt,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = Color.Black,
                                uncheckedThumbColor = Color.Black,
                                uncheckedTrackColor = Color.White,
                                uncheckedBorderColor = Color.Black
                            )
                        )
                    }

                    SettingsLinkRow(
                        title = "設定魔法程式目錄（$prophetSlotCount / 9）",
                        subtitle = "挑選 3×3 九宮格顯示的 App 或桌面捷徑（長按格子可改副標與圖示）"
                    ) {
                        onDismiss()
                        onOpenProphetPicker()
                    }
                } else {
                    SettingsLinkRow(
                        title = "設定經典首頁常用應用",
                        subtitle = "挑選底部卡片顯示的常用 App（最多 6 個）"
                    ) {
                        onDismiss()
                        onOpenClassicFavorites()
                    }
                    SettingsLinkRow(
                        title = "設定繼續閱讀小工具",
                        subtitle = "綁定或更換桌面 AppWidget"
                    ) {
                        onDismiss()
                        onOpenWidgetPicker()
                    }
                }

                HorizontalDivider(color = Color(0xFFCCCCCC))

                SettingsLinkRow(title = "開啟全部應用程式", subtitle = "瀏覽、搜尋與管理所有已安裝 App") {
                    onDismiss()
                    onOpenAllApps()
                }
                SettingsLinkRow(title = "Android 系統設定", subtitle = "開啟裝置設定頁面") {
                    onDismiss()
                    onOpenSystemSettings()
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("完成", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color.Black)
            }
        }
    )
}

@Composable
private fun SettingsLinkRow(title: String, subtitle: String, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp)
    ) {
        Text(title, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color.Black)
        Text(subtitle, fontSize = 11.5.sp, color = Color(0xFF444444))
    }
}

@Composable
fun ProphetSlotPickerDialog(
    apps: List<DeskApp>,
    currentSlots: List<String>,
    onLimitReached: () -> Unit,
    onSave: (List<String>) -> Unit,
    onDismiss: () -> Unit
) {
    val validTokens = remember(apps) {
        apps.map { it.packageName }.toSet() + ProphetActions.ALL.map { it.token }
    }
    var chosen by remember(currentSlots, validTokens) {
        mutableStateOf(currentSlots.filter { it in validTokens }.take(9))
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        titleContentColor = Color.Black,
        textContentColor = Color.Black,
        title = { Text("魔法程式目錄（${chosen.size} / 9）", fontSize = 18.sp, fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 440.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Text("內建捷徑", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF444444))
                ProphetActions.ALL.forEach { shortcut ->
                    PickerCheckRow(
                        label = "${shortcut.label}（${shortcut.subtitle}）",
                        checked = shortcut.token in chosen,
                        onToggle = { yes ->
                            if (!yes) chosen = chosen - shortcut.token
                            else if (chosen.size < 9) chosen = chosen + shortcut.token
                            else onLimitReached()
                        }
                    )
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp), color = Color(0xFFCCCCCC))
                Text("已安裝應用程式", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF444444))
                apps.forEach { app ->
                    PickerCheckRow(
                        label = app.label,
                        checked = app.packageName in chosen,
                        onToggle = { yes ->
                            if (!yes) chosen = chosen - app.packageName
                            else if (chosen.size < 9) chosen = chosen + app.packageName
                            else onLimitReached()
                        }
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(chosen) }) {
                Text("儲存", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color.Black)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("取消", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color.Black)
            }
        }
    )
}

@Composable
private fun PickerCheckRow(
    label: String,
    checked: Boolean,
    onToggle: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onToggle(!checked) }
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(
            checked = checked,
            onCheckedChange = onToggle,
            colors = CheckboxDefaults.colors(
                checkedColor = Color.Black,
                uncheckedColor = Color.Black,
                checkmarkColor = Color.White
            )
        )
        Text(
            text = label,
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium,
            color = Color.Black,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun ProphetSlotEditDialog(
    slotIndex: Int,
    totalSlots: Int,
    slot: ProphetSlotUi,
    onMove: (Int) -> Unit,
    onSaveCustom: (title: String?, subtitle: String?, iconKey: ProphetIconKey?) -> Unit,
    onRemove: () -> Unit,
    onOpenPicker: () -> Unit,
    onDismiss: () -> Unit
) {
    var titleText by remember(slot.token) { mutableStateOf(slot.title) }
    var subtitleText by remember(slot.token) { mutableStateOf(slot.subtitle) }
    var selectedIcon by remember(slot.token) { mutableStateOf(slot.iconKey) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        titleContentColor = Color.Black,
        textContentColor = Color.Black,
        title = { Text("編輯格子 #${slotIndex + 1}", fontSize = 18.sp, fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ActionChip(
                        text = "往前一格",
                        enabled = slotIndex > 0,
                        modifier = Modifier.weight(1f)
                    ) { onMove(-1); onDismiss() }
                    ActionChip(
                        text = "往後一格",
                        enabled = slotIndex < totalSlots - 1,
                        modifier = Modifier.weight(1f)
                    ) { onMove(+1); onDismiss() }
                }

                OutlinedTextField(
                    value = titleText,
                    onValueChange = { titleText = it },
                    label = { Text("顯示名稱") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color.Black,
                        unfocusedBorderColor = Color(0xFF555555),
                        focusedLabelColor = Color.Black,
                        unfocusedLabelColor = Color(0xFF444444),
                        focusedTextColor = Color.Black,
                        unfocusedTextColor = Color.Black
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = subtitleText,
                    onValueChange = { subtitleText = it },
                    label = { Text("魔法副標題（留空可不顯示）") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color.Black,
                        unfocusedBorderColor = Color(0xFF555555),
                        focusedLabelColor = Color.Black,
                        unfocusedLabelColor = Color(0xFF444444),
                        focusedTextColor = Color.Black,
                        unfocusedTextColor = Color.Black
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Text("選擇魔法線條圖示", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                val iconRows = ProphetIconKey.entries.chunked(4)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    iconRows.forEach { rowIcons ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            for (i in 0 until 4) {
                                val icon = rowIcons.getOrNull(i)
                                if (icon == null) {
                                    Spacer(Modifier.weight(1f))
                                } else {
                                    val active = selectedIcon == icon
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .border(
                                                width = if (active) 2.dp else 1.dp,
                                                color = if (active) Color.Black else Color(0xFFAAAAAA)
                                            )
                                            .clickable { selectedIcon = icon }
                                            .padding(vertical = 8.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        ProphetLineIcon(key = icon, modifier = Modifier.size(24.dp))
                                    }
                                }
                            }
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ActionChip(text = "更換九宮格 App", enabled = true, modifier = Modifier.weight(1f)) {
                        onDismiss()
                        onOpenPicker()
                    }
                    ActionChip(text = "移出此格", enabled = true, modifier = Modifier.weight(1f)) {
                        onRemove()
                        onDismiss()
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                onSaveCustom(titleText, subtitleText, selectedIcon)
                onDismiss()
            }) {
                Text("儲存", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color.Black)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("取消", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color.Black)
            }
        }
    )
}

@Composable
private fun ActionChip(
    text: String,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .border(1.dp, if (enabled) Color.Black else Color(0xFFBBBBBB))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (enabled) Color.Black else Color(0xFF999999),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
