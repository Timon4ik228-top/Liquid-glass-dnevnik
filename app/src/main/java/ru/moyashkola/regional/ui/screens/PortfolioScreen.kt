package ru.moyashkola.regional.ui.screens

import androidx.compose.foundation.shape.CircleShape
import com.kyant.shapes.RoundedRectangle
import com.kyant.shapes.Capsule
import ru.moyashkola.regional.ui.glass.*
import android.content.Intent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import ru.moyashkola.regional.data.model.PortfolioAchievement
import ru.moyashkola.regional.data.model.PortfolioCategory
import ru.moyashkola.regional.data.model.StudentBundle
import ru.moyashkola.regional.ui.components.PortfolioQrDialog

@Composable
fun PortfolioScreen(
    bundle: StudentBundle,
    customAchievements: List<PortfolioAchievement>,
    onAddAchievement: (title: String, category: PortfolioCategory, level: String, organizer: String, result: String) -> Unit
) {
    val context = LocalContext.current
    var selectedCategory by remember { mutableStateOf<PortfolioCategory?>(null) }
    var showQrDialog by remember { mutableStateOf(false) }
    var showAddDialog by remember { mutableStateOf(false) }

    val allItems = remember(bundle.portfolio, customAchievements) {
        customAchievements + bundle.portfolio
    }
    val totalPoints = remember(allItems) { allItems.sumOf { it.points } }
    val filtered = remember(allItems, selectedCategory) {
        if (selectedCategory == null) allItems else allItems.filter { it.category == selectedCategory }
    }

    fun sharePortfolio() {
        val text = buildString {
            appendLine("Портфолио учащегося ФГИС «Моя Школа»")
            appendLine("Ученик: ${bundle.profile.fullName} (${bundle.profile.className})")
            appendLine("Школа: ${bundle.profile.schoolName}")
            appendLine("Сумма баллов: $totalPoints")
            appendLine()
            allItems.forEachIndexed { idx, a ->
                appendLine("${idx + 1}. ${a.title} — ${a.result} (${a.level}, ${a.date})")
            }
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "Портфолио — ${bundle.profile.shortName}")
            putExtra(Intent.EXTRA_TEXT, text)
        }
        runCatching { context.startActivity(Intent.createChooser(intent, "Экспорт портфолио")) }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = glassContentPadding(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Hero Portfolio Banner
        item {
            GlassSurface(
                shape = glassRadius(30),
                color = MaterialTheme.colorScheme.secondaryContainer
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Портфолио учащегося",
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            Text(
                                text = "${bundle.profile.shortName} • ${allItems.size} достижений",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f)
                            )
                        }
                        GlassSurface(
                            shape = glassRadius(20),
                            color = MaterialTheme.colorScheme.secondary
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "$totalPoints",
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                                    color = MaterialTheme.colorScheme.onSecondary
                                )
                                Text(
                                    text = "баллов",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSecondary.copy(alpha = 0.85f)
                                )
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        GlassPrimaryButton(
                            onClick = { showAddDialog = true },
                            modifier = Modifier.weight(1f),
                            shape = glassRadius(16)
                        ) {
                            Icon(Icons.Rounded.Add, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Добавить")
                        }
                        GlassTonalButton(
                            onClick = { showQrDialog = true },
                            shape = glassRadius(16)
                        ) {
                            Icon(Icons.Rounded.QrCode2, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("QR")
                        }
                        GlassTonalButton(
                            onClick = { sharePortfolio() },
                            shape = glassRadius(16)
                        ) {
                            Icon(Icons.Rounded.Share, null, Modifier.size(18.dp))
                        }
                    }
                }
            }
        }

        // Category filter chips
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    GlassFilterChip(
                        selected = selectedCategory == null,
                        onClick = { selectedCategory = null },
                        label = { Text("Все (${allItems.size})") },
                        shape = CircleShape
                    )
                }
                items(PortfolioCategory.entries) { cat ->
                    GlassFilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        label = { Text(cat.title) },
                        shape = CircleShape
                    )
                }
            }
        }

        items(filtered, key = { it.id }) { item ->
            GlassSurface(
                shape = glassRadius(24),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        GlassSurface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = "${item.category.title} • ${item.level}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        Text(
                            text = "+${item.points} б.",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = "${item.result} • ${item.organizer}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = item.date,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = if (item.verified) Icons.Rounded.Verified else Icons.Rounded.Schedule,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp),
                                tint = if (item.verified) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.tertiary
                            )
                            Text(
                                text = if (item.verified) "Подтверждено школой" else "Локально добавлено",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (item.verified) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.tertiary
                            )
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }

    if (showQrDialog) {
        PortfolioQrDialog(
            studentName = bundle.profile.fullName,
            schoolName = bundle.profile.schoolName,
            points = totalPoints,
            onShareText = {
                showQrDialog = false
                sharePortfolio()
            },
            onDismiss = { showQrDialog = false }
        )
    }

    if (showAddDialog) {
        var title by remember { mutableStateOf("") }
        var organizer by remember { mutableStateOf("") }
        var result by remember { mutableStateOf("Победитель") }
        var category by remember { mutableStateOf(PortfolioCategory.STUDY) }
        var level by remember { mutableStateOf("Муниципальный") }

        GlassAlertDialog(
            onDismissRequest = { showAddDialog = false },
            shape = glassRadius(28),
            title = { Text("Новое достижение") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
 colors = glassTextFieldColors(),
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Название олимпиады / конкурса") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
 colors = glassTextFieldColors(),
                        value = result,
                        onValueChange = { result = it },
                        label = { Text("Результат (например, Призёр)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
 colors = glassTextFieldColors(),
                        value = organizer,
                        onValueChange = { organizer = it },
                        label = { Text("Организатор") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(listOf("Школьный", "Муниципальный", "Региональный", "Всероссийский")) { lvl ->
                            GlassFilterChip(
                                selected = level == lvl,
                                onClick = { level = lvl },
                                label = { Text(lvl, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(PortfolioCategory.entries) { cat ->
                            GlassFilterChip(
                                selected = category == cat,
                                onClick = { category = cat },
                                label = { Text(cat.title, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                GlassPrimaryButton(
                    onClick = {
                        if (title.isNotBlank()) {
                            onAddAchievement(title, category, level, organizer, result)
                            showAddDialog = false
                        }
                    }
                ) { Text("Сохранить") }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) { Text("Отмена") }
            }
        )
    }
}
