package ru.moyashkola.regional.ui.screens

import ru.moyashkola.regional.ui.glass.*
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import ru.moyashkola.regional.data.model.*
import ru.moyashkola.regional.ui.components.ExpressiveSectionHeader
import java.time.format.DateTimeFormatter
import java.util.Locale

private val SKUD_FMT = DateTimeFormatter.ofPattern("d MMM", Locale("ru", "RU"))

@Composable
fun ServicesScreen(
    bundle: StudentBundle,
    region: RegionConfig,
    readAnnouncementIds: Set<String>,
    onMarkAnnouncementRead: (String) -> Unit,
    onOpenWebPortal: (String) -> Unit
) {
    val context = LocalContext.current
    var sectionIndex by remember { mutableIntStateOf(0) } // 0=ЦОК, 1=Сферум/Уведомл, 2=Питание, 3=СКУД, 4=Школа
    var activeQuizMaterial by remember { mutableStateOf<LibraryMaterial?>(null) }

    val sections = listOf("Библиотека ЦОК", "Сферум и новости", "Питание", "Проход СКУД", "О школе")

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = glassContentPadding(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Section Selector Pills
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(sections.indices.toList()) { idx ->
                    FilterChip(
                        selected = sectionIndex == idx,
                        onClick = { sectionIndex = idx },
                        label = { Text(sections[idx]) },
                        shape = CircleShape
                    )
                }
            }
        }

        when (sectionIndex) {
            0 -> {
                // ФГИС Библиотека ЦОК
                item {
                    ExpressiveSectionHeader(
                        title = "Библиотека ЦОК",
                        subtitle = "Автоподборки видеоуроков, конспектов и тестов ФГИС «Моя Школа»"
                    )
                }
                items(bundle.libraryMaterials, key = { it.id }) { mat ->
                    GlassSurface(
                        shape = RoundedCornerShape(24.dp),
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
                                        text = "${mat.subjectName} • ${mat.format}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                                Text(
                                    text = "${mat.durationMinutes} мин",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(mat.title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                            Text(
                                text = "${mat.topic} • ${mat.provider}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            LinearProgressIndicator(
                                progress = { mat.progressPercent / 100f },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(CircleShape)
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Изучено: ${mat.progressPercent}%",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                if (mat.quiz.isNotEmpty()) {
                                    GlassTonalButton(
                                        onClick = { activeQuizMaterial = mat },
                                        shape = RoundedCornerShape(14.dp)
                                    ) {
                                        Icon(Icons.Rounded.Quiz, null, Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Пройти тест")
                                    }
                                } else {
                                    TextButton(onClick = { onOpenWebPortal("https://myschool.edu.ru/") }) {
                                        Text("Открыть в ЦОК")
                                    }
                                }
                            }
                        }
                    }
                }
            }

            1 -> {
                // Сферум и объявления
                item {
                    GlassSurface(
                        shape = RoundedCornerShape(26.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(18.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "Интеграция со Сферум",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Text(
                                    "Учебные чаты класса, видеозвонки и родительские собрания",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                                )
                            }
                            Spacer(Modifier.width(10.dp))
                            GlassPrimaryButton(
                                onClick = {
                                    runCatching {
                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://sferum.ru")))
                                    }
                                },
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                Text("Открыть")
                            }
                        }
                    }
                }

                items(bundle.announcements, key = { it.id }) { ann ->
                    val unread = ann.isUnread && !readAnnouncementIds.contains(ann.id)
                    GlassSurface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(24.dp))
                            .clickable { onMarkAnnouncementRead(ann.id) },
                        shape = RoundedCornerShape(24.dp),
                        color = if (unread) MaterialTheme.colorScheme.surfaceContainerHigh
                        else MaterialTheme.colorScheme.surfaceContainerLow
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = ann.channel,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = ann.date,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = ann.title,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                            )
                            Text(text = ann.body, style = MaterialTheme.typography.bodyMedium)
                            Text(
                                text = ann.author + if (unread) " • Новое" else "",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            2 -> {
                // Школьное питание
                val meal = bundle.mealDay
                item {
                    GlassSurface(
                        shape = RoundedCornerShape(28.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(20.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "Лицевой счёт питания",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                                Text(
                                    text = String.format(Locale.US, "%.2f ₽", meal.balanceRub),
                                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                                Text(
                                    text = "Дневной лимит: ${meal.dailyLimitRub.toInt()} ₽",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f)
                                )
                            }
                            Icon(
                                Icons.Rounded.RestaurantMenu,
                                null,
                                modifier = Modifier.size(44.dp),
                                tint = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                }

                item { MealGroupCard("Завтрак", meal.breakfast) }
                item { MealGroupCard("Обед", meal.lunch) }
            }

            3 -> {
                // Проход СКУД
                item {
                    ExpressiveSectionHeader(
                        title = "Проход в школу (СКУД)",
                        subtitle = "Журнал входов и выходов по карте учащегося"
                    )
                }
                items(bundle.skudEvents, key = { it.id }) { ev ->
                    GlassSurface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = if (ev.isEntry) Icons.Rounded.Login else Icons.Rounded.Logout,
                                contentDescription = null,
                                tint = if (ev.isEntry) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.tertiary
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (ev.isEntry) "Пришёл в школу" else "Вышел из школы",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                )
                                Text(
                                    text = ev.turnstile,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = ev.time,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = ev.date.format(SKUD_FMT),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            4 -> {
                // О школе, учителя, звонки, каникулы
                val info = bundle.schoolInfo
                item {
                    GlassSurface(
                        shape = RoundedCornerShape(26.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(info.shortName, style = MaterialTheme.typography.titleLarge)
                            Text(info.name, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(Modifier.height(4.dp))
                            Text("Регион: ${region.name}", style = MaterialTheme.typography.bodyMedium)
                            Text("Адрес: ${info.address}", style = MaterialTheme.typography.bodyMedium)
                            Text("Директор: ${info.director}", style = MaterialTheme.typography.bodyMedium)
                            Text("Телефон: ${info.phone}", style = MaterialTheme.typography.bodyMedium)
                            Text("Email: ${info.email}", style = MaterialTheme.typography.bodyMedium)
                            Spacer(Modifier.height(6.dp))
                            GlassTonalButton(
                                onClick = { onOpenWebPortal(region.portalUrl) },
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                Icon(Icons.Rounded.Language, null, Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Открыть портал региона")
                            }
                        }
                    }
                }

                item {
                    ExpressiveSectionHeader(title = "Расписание звонков")
                    GlassSurface(
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            info.bells.forEach { b ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("${b.number} урок", style = MaterialTheme.typography.titleSmall)
                                    Text("${b.start} – ${b.end}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                    Text("перемена ${b.breakMinutes} мин", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }

                item {
                    ExpressiveSectionHeader(title = "График каникул")
                    GlassSurface(
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            info.holidays.forEach { h ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column {
                                        Text(h.title, style = MaterialTheme.typography.titleSmall)
                                        Text(h.dates, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Text("${h.daysCount} дн.", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }
                }

                item {
                    ExpressiveSectionHeader(title = "Педагогический состав")
                }
                items(info.teachers, key = { it.name }) { t ->
                    GlassSurface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = t.name + if (t.isClassTeacher) " ★" else "",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                )
                                Text(
                                    text = t.subject + if (t.isClassTeacher) " • Классный руководитель" else "",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(t.room, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }

    activeQuizMaterial?.let { mat ->
        InteractiveCokQuizDialog(
            material = mat,
            onDismiss = { activeQuizMaterial = null }
        )
    }
}

@Composable
private fun MealGroupCard(title: String, dishes: List<MealDish>) {
    GlassSurface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                Text(
                    text = "${dishes.sumOf { it.priceRub }} ₽ • ${dishes.sumOf { it.calories }} ккал",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            dishes.forEach { d ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(d.name, style = MaterialTheme.typography.bodyMedium)
                        Text(
                            "${d.weightGrams} г • ${d.calories} ккал",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text("${d.priceRub} ₽", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
private fun InteractiveCokQuizDialog(
    material: LibraryMaterial,
    onDismiss: () -> Unit
) {
    var qIndex by remember { mutableIntStateOf(0) }
    var score by remember { mutableIntStateOf(0) }
    var finished by remember { mutableStateOf(false) }

    GlassAlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        title = {
            Text(if (finished) "Результат теста ЦОК" else "${material.subjectName} (${qIndex + 1}/${material.quiz.size})")
        },
        text = {
            if (finished) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Верных ответов: $score из ${material.quiz.size}",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = if (score == material.quiz.size) "Отличный результат! Материал усвоен на 100%."
                        else "Хорошая попытка! Вы можете пройти тест ещё раз для закрепления темы.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            } else {
                val q = material.quiz[qIndex]
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(q.question, style = MaterialTheme.typography.titleSmall)
                    q.options.forEachIndexed { idx, opt ->
                        GlassTonalButton(
                            onClick = {
                                if (idx == q.correctIndex) score++
                                if (qIndex + 1 < material.quiz.size) qIndex++ else finished = true
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text(opt)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Закрыть") }
        }
    )
}
