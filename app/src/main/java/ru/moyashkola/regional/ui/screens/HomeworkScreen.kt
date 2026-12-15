package ru.moyashkola.regional.ui.screens

import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import ru.moyashkola.regional.data.model.HomeworkItem
import ru.moyashkola.regional.data.model.StudentBundle
import java.time.format.DateTimeFormatter
import java.util.Locale

private val HW_DATE_FMT = DateTimeFormatter.ofPattern("d MMMM (EE)", Locale("ru", "RU"))

@Composable
fun HomeworkScreen(
    bundle: StudentBundle,
    completedIds: Set<String>,
    onToggleHomework: (String) -> Unit
) {
    var filterIndex by remember { mutableIntStateOf(0) } // 0=Актуальные, 1=Выполненные, 2=Все
    var searchQuery by remember { mutableStateOf("") }

    val enriched = remember(bundle.homeworks, completedIds) {
        bundle.homeworks.map { hw ->
            hw.copy(isCompleted = hw.isCompleted || completedIds.contains(hw.id))
        }
    }

    val doneCount = enriched.count { it.isCompleted }
    val totalCount = enriched.size.coerceAtLeast(1)
    val progress = doneCount.toFloat() / totalCount.toFloat()

    val filtered = remember(enriched, filterIndex, searchQuery) {
        enriched.filter { hw ->
            val matchTab = when (filterIndex) {
                0 -> !hw.isCompleted
                1 -> hw.isCompleted
                else -> true
            }
            val matchQuery = searchQuery.isBlank() ||
                hw.subjectName.contains(searchQuery, ignoreCase = true) ||
                hw.description.contains(searchQuery, ignoreCase = true)
            matchTab && matchQuery
        }.sortedBy { it.dueDate }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = glassContentPadding(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Expressive Progress Banner
        item {
            GlassSurface(
                shape = glassRadius(28),
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Домашние задания",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = "Выполнено $doneCount из ${enriched.size}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                            )
                        }
                        GlassSurface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary
                        ) {
                            Text(
                                text = "${(progress * 100).toInt()}%",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                            )
                        }
                    }
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(CircleShape),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.14f)
                    )
                }
            }
        }

        // Search & Segmented filter
        item {
            OutlinedTextField(
 colors = glassTextFieldColors(),
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Поиск по предмету или тексту задания...") },
                leadingIcon = { Icon(Icons.Rounded.Search, null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Rounded.Close, null)
                        }
                    }
                },
                singleLine = true,
                shape = glassRadius(20),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(10.dp))
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                val tabs = listOf("Актуальные", "Готово", "Все")
                tabs.forEachIndexed { idx, label ->
                    SegmentedButton(
                        selected = filterIndex == idx,
                        onClick = { filterIndex = idx },
                        shape = SegmentedButtonDefaults.itemShape(idx, tabs.size)
                    ) {
                        Text(label)
                    }
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                GlassSurface(
                    shape = glassRadius(26),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Rounded.TaskAlt,
                            null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(44.dp)
                        )
                        Text("Заданий не найдено", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Все задания в выбранной категории выполнены или список пуст.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(filtered, key = { it.id }) { hw ->
                HomeworkExpressiveCard(
                    item = hw,
                    onToggle = { onToggleHomework(hw.id) }
                )
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun HomeworkExpressiveCard(
    item: HomeworkItem,
    onToggle: () -> Unit
) {
    GlassSurface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(glassRadius(24))
            .clickable(onClick = onToggle),
        shape = glassRadius(24),
        color = if (item.isCompleted) MaterialTheme.colorScheme.surfaceContainerLowest
        else MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Checkbox(
                    checked = item.isCompleted,
                    onCheckedChange = { onToggle() }
                )
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = item.subjectName,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        if (item.isImportant && !item.isCompleted) {
                            GlassSurface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.errorContainer
                            ) {
                                Text(
                                    text = "Важно",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = "Сдать к ${item.dueDate.format(HW_DATE_FMT)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Text(
                text = item.description,
                style = MaterialTheme.typography.bodyMedium.copy(
                    textDecoration = if (item.isCompleted) TextDecoration.LineThrough else TextDecoration.None
                ),
                color = if (item.isCompleted) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
            )

            if (item.attachments.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    item.attachments.forEach { att ->
                        GlassSurface(
                            shape = glassRadius(14),
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.AttachFile,
                                    null,
                                    modifier = Modifier.size(16.dp),
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                                Text(
                                    text = "${att.type} • ${att.title}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
