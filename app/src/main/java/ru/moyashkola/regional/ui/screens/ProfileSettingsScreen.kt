package ru.moyashkola.regional.ui.screens

import com.kyant.shapes.RoundedRectangle
import com.kyant.shapes.Capsule
import ru.moyashkola.regional.ui.glass.*
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import ru.moyashkola.regional.data.model.*
import ru.moyashkola.regional.data.regions.RegionsCatalog
import ru.moyashkola.regional.ui.components.ExpressiveSectionHeader
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileSettingsSheet(
    session: UserSession,
    region: RegionConfig,
    settings: AppSettings,
    syncStatus: String,
    onSelectRegion: (RegionConfig) -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onOpenWebPortal: (String) -> Unit,
    onSwitchToDemo: () -> Unit,
    onLogout: () -> Unit,
    onOpenCustomization: () -> Unit,
    onDismiss: () -> Unit
) {
    var showRegionDialog by remember { mutableStateOf(false) }
    var showPinDialog by remember { mutableStateOf(false) }

    GlassModalBottomSheet(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            contentPadding = PaddingValues(bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                GlassPrimaryButton(
                    onClick = onOpenCustomization,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.Tune, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Внешний вид, стекло и скорость")
                }
                Spacer(Modifier.height(12.dp))
                Text("Профиль и настройки", style = MaterialTheme.typography.headlineSmall)
                Text(
                    text = syncStatus.ifBlank { region.systemName },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Account & Region Card
            item {
                GlassSurface(
                    shape = glassRadius(24),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = if (session.mode == AuthMode.DEMO) Icons.Rounded.Science else Icons.Rounded.VerifiedUser,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = session.userFullName.ifBlank { "Пользователь" },
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                )
                                Text(
                                    text = "${session.userRole} • ${if (session.mode == AuthMode.DEMO) "Демо-режим" else "Госуслуги (ЕСИА)"}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        HorizontalDivider()

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(glassRadius(14))
                                .clickable(enabled = RegionsCatalog.regions.size > 1) { showRegionDialog = true }
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Регион: ${region.name} (${region.code})", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = region.portalUrl.removePrefix("https://").trimEnd('/'),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            if (RegionsCatalog.regions.size > 1) Text("Сменить", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            GlassTonalButton(
                                onClick = {
                                    onDismiss()
                                    onOpenWebPortal(region.portalUrl)
                                },
                                modifier = Modifier.weight(1f),
                                shape = glassRadius(14)
                            ) {
                                Icon(Icons.Rounded.Language, null, Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Веб-портал")
                            }
                            if (session.mode != AuthMode.DEMO) {
                                GlassTonalButton(
                                    onClick = {
                                        onSwitchToDemo()
                                        onDismiss()
                                    },
                                    modifier = Modifier.weight(1f),
                                    shape = glassRadius(14)
                                ) {
                                    Icon(Icons.Rounded.Science, null, Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Демо-режим")
                                }
                            }
                        }
                    }
                }
            }

            // Material 3 Expressive Appearance
            item {
                ExpressiveSectionHeader(title = "Оформление Material 3 Expressive")
                GlassSurface(
                    shape = glassRadius(24),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            val modes = listOf(
                                ThemeMode.SYSTEM to "Системная",
                                ThemeMode.LIGHT to "Светлая",
                                ThemeMode.DARK to "Тёмная"
                            )
                            modes.forEachIndexed { idx, (mode, label) ->
                                SegmentedButton(
                                    selected = settings.themeMode == mode,
                                    onClick = { onUpdateSettings { it.copy(themeMode = mode) } },
                                    shape = SegmentedButtonDefaults.itemShape(idx, modes.size)
                                ) {
                                    Text(label, style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Динамические цвета (Material You)", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "Палитра из обоев Android 12–17",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            GlassSwitch(
                                checked = settings.dynamicColor,
                                onCheckedChange = { enabled -> onUpdateSettings { it.copy(dynamicColor = enabled) } }
                            )
                        }
                    }
                }
            }

            // Academic & Security
            item {
                ExpressiveSectionHeader(title = "Безопасность и учёба")
                GlassSurface(
                    shape = glassRadius(24),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Вход по ПИН-коду", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    if (settings.pinEnabled) "Защита активна (4 цифры)" else "Отключено",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            GlassSwitch(
                                checked = settings.pinEnabled,
                                onCheckedChange = { enabled ->
                                    if (enabled) showPinDialog = true
                                    else onUpdateSettings { it.copy(pinEnabled = false, pinCode = "") }
                                }
                            )
                        }

                        HorizontalDivider()

                        Column {
                            Text(
                                text = "Порог пятёрки в калькуляторе: ${String.format(Locale.US, "%.2f", settings.targetFiveThreshold)}",
                                style = MaterialTheme.typography.titleSmall
                            )
                            GlassSlider(
                                value = settings.targetFiveThreshold.toFloat(),
                                onValueChange = { v ->
                                    val rounded = (v * 20).toInt() / 20.0
                                    onUpdateSettings { it.copy(targetFiveThreshold = rounded) }
                                },
                                valueRange = 4.5f..4.75f,
                                steps = 4
                            )
                        }

                        HorizontalDivider()

                        ToggleRow("Уведомления о новых оценках", settings.notifyGrades) { v ->
                            onUpdateSettings { it.copy(notifyGrades = v) }
                        }
                        ToggleRow("Напоминания о ДЗ", settings.notifyHomework) { v ->
                            onUpdateSettings { it.copy(notifyHomework = v) }
                        }
                        ToggleRow("Вход/выход по карте СКУД", settings.notifySkud) { v ->
                            onUpdateSettings { it.copy(notifySkud = v) }
                        }
                    }
                }
            }

            // Logout
            item {
                GlassOutlinedButton(
                    onClick = {
                        onDismiss()
                        onLogout()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = glassRadius(18),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                    Icon(Icons.Rounded.Logout, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Выйти и сменить аккаунт")
                }
            }
        }
    }

    if (showRegionDialog) {
        GlassAlertDialog(
            onDismissRequest = { showRegionDialog = false },
            shape = glassRadius(28),
            title = { Text("Выберите регион РФ") },
            text = {
                LazyColumn(
                    modifier = Modifier.heightIn(max = 360.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(RegionsCatalog.regions, key = { it.id }) { reg ->
                        GlassSurface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(glassRadius(14))
                                .clickable {
                                    onSelectRegion(reg)
                                    showRegionDialog = false
                                },
                            color = if (reg.id == region.id) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surfaceContainerLow
                        ) {
                            Text(
                                text = "${reg.code} • ${reg.name}",
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showRegionDialog = false }) { Text("Закрыть") }
            }
        )
    }

    if (showPinDialog) {
        var pin by remember { mutableStateOf("") }
        GlassAlertDialog(
            onDismissRequest = { showPinDialog = false },
            shape = glassRadius(28),
            title = { Text("Установите ПИН-код (4 цифры)") },
            text = {
                OutlinedTextField(
 colors = glassTextFieldColors(),
                    value = pin,
                    onValueChange = { if (it.length <= 4 && it.all(Char::isDigit)) pin = it },
                    label = { Text("4-значный ПИН") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                GlassPrimaryButton(
                    enabled = pin.length == 4,
                    onClick = {
                        onUpdateSettings { it.copy(pinEnabled = true, pinCode = pin) }
                        showPinDialog = false
                    }
                ) { Text("Включить") }
            },
            dismissButton = {
                TextButton(onClick = { showPinDialog = false }) { Text("Отмена") }
            }
        )
    }
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        GlassSwitch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
