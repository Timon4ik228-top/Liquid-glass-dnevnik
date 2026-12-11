package ru.moyashkola.regional.ui.screens

import ru.moyashkola.regional.ui.glass.*
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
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
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ru.moyashkola.regional.data.model.*
import ru.moyashkola.regional.ui.components.ExpressiveSectionHeader
import ru.moyashkola.regional.ui.components.GradeBadge
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters
import java.util.Locale

private val RU_LOCALE = Locale("ru", "RU")
private val DAY_LABELS = listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DiaryScreen(
    bundle: StudentBundle,
    selectedDate: LocalDate,
    completedHomeworkIds: Set<String>,
    lessonNotes: Map<String, String>,
    onSelectDate: (LocalDate) -> Unit,
    onToggleHomework: (String) -> Unit,
    onSaveLessonNote: (String, String) -> Unit,
    onOpenWebPortal: () -> Unit
) {
    var selectedLesson by remember { mutableStateOf<LessonItem?>(null) }

    val weekMonday = remember(selectedDate) {
        selectedDate.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    }
    val weekDays = remember(weekMonday) {
        (0L..6L).map { weekMonday.plusDays(it) }
    }

    val lessonsToday = bundle.lessonsByDate[selectedDate].orEmpty()
    val eventsToday = bundle.events.filter { it.date == selectedDate }
    val upcomingEvents = bundle.events.filter { !it.date.isBefore(LocalDate.now()) }.take(3)

    val monthTitle = remember(selectedDate) {
        selectedDate.format(DateTimeFormatter.ofPattern("LLLL yyyy", RU_LOCALE))
            .replaceFirstChar { it.uppercase() }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = glassContentPadding(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Week switcher + horizontal calendar strip
        item {
            GlassSurface(
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { onSelectDate(selectedDate.minusWeeks(1)) }) {
                            Icon(Icons.Rounded.ChevronLeft, contentDescription = "Предыдущая неделя")
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = monthTitle,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                            )
                            if (selectedDate != LocalDate.now()) {
                                Text(
                                    text = "Вернуться к сегодня",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.clickable { onSelectDate(LocalDate.now()) }
                                )
                            }
                        }
                        IconButton(onClick = { onSelectDate(selectedDate.plusWeeks(1)) }) {
                            Icon(Icons.Rounded.ChevronRight, contentDescription = "Следующая неделя")
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        weekDays.forEachIndexed { idx, day ->
                            val isSelected = day == selectedDate
                            val isToday = day == LocalDate.now()
                            val hasLessons = bundle.lessonsByDate[day].orEmpty().isNotEmpty()
                            val bg by animateColorAsState(
                                targetValue = when {
                                    isSelected -> MaterialTheme.colorScheme.primary
                                    isToday -> MaterialTheme.colorScheme.primaryContainer
                                    else -> MaterialTheme.colorScheme.surfaceContainerLowest
                                },
                                label = "dayBg"
                            )
                            val fg = when {
                                isSelected -> MaterialTheme.colorScheme.onPrimary
                                isToday -> MaterialTheme.colorScheme.onPrimaryContainer
                                else -> MaterialTheme.colorScheme.onSurface
                            }

                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(horizontal = 2.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(bg)
                                    .clickable { onSelectDate(day) }
                                    .padding(vertical = 10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = DAY_LABELS[idx],
                                    style = MaterialTheme.typography.labelSmall,
                                    color = fg.copy(alpha = 0.78f)
                                )
                                Text(
                                    text = day.dayOfMonth.toString(),
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = fg
                                )
                                Box(
                                    modifier = Modifier
                                        .size(5.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (hasLessons) fg.copy(alpha = if (isSelected) 0.9f else 0.45f)
                                            else MaterialTheme.colorScheme.surface.copy(alpha = 0f)
                                        )
                                )
                            }
                        }
                    }
                }
            }
        }

        // Day summary strip
        item {
            val regularCount = lessonsToday.count { it.type == LessonType.REGULAR || it.type == LessonType.EXAM }
            val extraCount = lessonsToday.count { it.type == LessonType.CLUB || it.type == LessonType.EXTRA }
            val dayLabel = selectedDate.format(DateTimeFormatter.ofPattern("EEEE, d MMMM", RU_LOCALE))
                .replaceFirstChar { it.uppercase() }

            ExpressiveSectionHeader(
                title = dayLabel,
                subtitle = if (lessonsToday.isEmpty()) "Выходной или нет занятий"
                else "Уроков: $regularCount" + if (extraCount > 0) " • Доп. занятий: $extraCount" else ""
            )
        }

        // Events on selected day
        if (eventsToday.isNotEmpty()) {
            items(eventsToday, key = { it.id }) { ev ->
                GlassSurface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.tertiaryContainer
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.EventNote,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${ev.category}: ${ev.title}",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                            Text(
                                text = "${ev.time} • ${ev.location}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.85f)
                            )
                        }
                    }
                }
            }
        }

        // Lessons list or empty day card
        if (lessonsToday.isEmpty()) {
            item {
                GlassSurface(
                    shape = RoundedCornerShape(28.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Weekend,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(44.dp)
                        )
                        Text(
                            text = "На этот день уроков нет",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "Выберите учебный день в календаре выше или откройте веб-портал региона для просмотра архивного расписания.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        GlassTonalButton(onClick = onOpenWebPortal) {
                            Icon(Icons.Rounded.Language, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Открыть веб-портал")
                        }
                    }
                }
            }
        } else {
            items(lessonsToday, key = { it.id }) { lesson ->
                val hw = lesson.homework
                val hwDone = hw != null && (hw.isCompleted || completedHomeworkIds.contains(hw.id))
                val hasNote = !lessonNotes[lesson.id].isNullOrBlank()
                LessonExpressiveCard(
                    lesson = lesson,
                    hwCompleted = hwDone,
                    hasPersonalNote = hasNote,
                    onClick = { selectedLesson = lesson },
                    onToggleHomework = { if (hw != null) onToggleHomework(hw.id) }
                )
            }
        }

        // Upcoming events carousel
        if (upcomingEvents.isNotEmpty()) {
            item {
                Spacer(Modifier.height(4.dp))
                ExpressiveSectionHeader(
                    title = "Календарь событий",
                    subtitle = "Контрольные, собрания, олимпиады и каникулы"
                )
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(vertical = 4.dp)
                ) {
                    items(upcomingEvents, key = { it.id }) { ev ->
                        GlassSurface(
                            modifier = Modifier.width(260.dp),
                            shape = RoundedCornerShape(24.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                GlassSurface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.secondaryContainer
                                ) {
                                    Text(
                                        text = ev.category,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                                Text(
                                    text = ev.title,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${ev.date.format(DateTimeFormatter.ofPattern("d MMM", RU_LOCALE))} • ${ev.time}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = ev.location,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }

    selectedLesson?.let { lesson ->
        val hw = lesson.homework
        val hwDone = hw != null && (hw.isCompleted || completedHomeworkIds.contains(hw.id))
        LessonDetailBottomSheet(
            lesson = lesson,
            hwCompleted = hwDone,
            existingNote = lessonNotes[lesson.id].orEmpty(),
            onToggleHomework = { if (hw != null) onToggleHomework(hw.id) },
            onSaveNote = { onSaveLessonNote(lesson.id, it) },
            onDismiss = { selectedLesson = null }
        )
    }
}

@Composable
private fun LessonExpressiveCard(
    lesson: LessonItem,
    hwCompleted: Boolean,
    hasPersonalNote: Boolean,
    onClick: () -> Unit,
    onToggleHomework: () -> Unit
) {
    val isExtra = lesson.type == LessonType.CLUB || lesson.type == LessonType.EXTRA
    val isExam = lesson.type == LessonType.EXAM

    val containerColor = when {
        isExam -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.35f)
        isExtra -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)
        else -> MaterialTheme.colorScheme.surfaceContainerLow
    }

    GlassSurface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(26.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(26.dp),
        color = containerColor
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Lesson number & time pill
                Column(
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerLowest)
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = if (isExtra) "ДОП" else "${lesson.number}",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = lesson.startTime,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = lesson.endTime,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = lesson.subjectName,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (lesson.isReplaced) {
                            GlassSurface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.tertiaryContainer
                            ) {
                                Text(
                                    text = "Замена",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }

                    Text(
                        text = "${lesson.room} • ${lesson.teacherName}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    if (lesson.topic.isNotBlank()) {
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = lesson.topic,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Grades received on this lesson
                if (lesson.grades.isNotEmpty()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        lesson.grades.forEach { g ->
                            GradeBadge(value = g.value, weight = g.weight, size = 40.dp)
                        }
                    }
                }
            }

            // Homework preview strip
            lesson.homework?.let { hw ->
                GlassSurface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Checkbox(
                            checked = hwCompleted,
                            onCheckedChange = { onToggleHomework() },
                            modifier = Modifier.size(24.dp)
                        )
                        Text(
                            text = hw.description,
                            style = MaterialTheme.typography.bodySmall.copy(
                                textDecoration = if (hwCompleted) TextDecoration.LineThrough else TextDecoration.None
                            ),
                            color = if (hwCompleted) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Footer badges (ЦОК materials, personal note, exam tag)
            if (lesson.materialsCount > 0 || hasPersonalNote || isExam || isExtra) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isExam) {
                        AssistChip(
                            onClick = onClick,
                            label = { Text("Контрольная / ОГЭ", style = MaterialTheme.typography.labelSmall) },
                            leadingIcon = { Icon(Icons.Rounded.PriorityHigh, null, Modifier.size(14.dp)) }
                        )
                    }
                    if (isExtra) {
                        AssistChip(
                            onClick = onClick,
                            label = { Text(lesson.type.label, style = MaterialTheme.typography.labelSmall) },
                            leadingIcon = { Icon(Icons.Rounded.Star, null, Modifier.size(14.dp)) }
                        )
                    }
                    if (lesson.materialsCount > 0) {
                        GlassSurface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                        ) {
                            Text(
                                text = "ЦОК: ${lesson.materialsCount}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }
                    }
                    if (hasPersonalNote) {
                        GlassSurface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Text(
                                text = "Есть заметка",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LessonDetailBottomSheet(
    lesson: LessonItem,
    hwCompleted: Boolean,
    existingNote: String,
    onToggleHomework: () -> Unit,
    onSaveNote: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var noteText by remember(lesson.id) { mutableStateOf(existingNote) }

    GlassModalBottomSheet(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = lesson.subjectName,
                        style = MaterialTheme.typography.headlineSmall
                    )
                    Text(
                        text = "${lesson.startTime}–${lesson.endTime} • ${lesson.room} • ${lesson.teacherName}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (lesson.grades.isNotEmpty()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        lesson.grades.forEach { g ->
                            GradeBadge(value = g.value, weight = g.weight, size = 44.dp)
                        }
                    }
                }
            }

            // Topic & attendance
            GlassSurface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Тема урока",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = lesson.topic.ifBlank { "Тема не указана" },
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        text = "Посещаемость: ${lesson.attendance.label}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Grade comments
            lesson.grades.filter { it.comment.isNotBlank() }.forEach { g ->
                GlassSurface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "Комментарий учителя (${g.workType}, вес ×${g.weight})",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = g.comment,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }

            // Homework block
            lesson.homework?.let { hw ->
                GlassSurface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Домашнее задание",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            FilterChip(
                                selected = hwCompleted,
                                onClick = onToggleHomework,
                                label = { Text(if (hwCompleted) "Выполнено" else "Отметить") },
                                leadingIcon = {
                                    Icon(
                                        if (hwCompleted) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                        null,
                                        Modifier.size(16.dp)
                                    )
                                }
                            )
                        }
                        Text(
                            text = hw.description,
                            style = MaterialTheme.typography.bodyMedium
                        )
                        if (hw.attachments.isNotEmpty()) {
                            hw.attachments.forEach { att ->
                                GlassSurface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(Icons.Rounded.AttachFile, null, Modifier.size(16.dp))
                                        Text(
                                            text = "${att.type}: ${att.title}",
                                            style = MaterialTheme.typography.bodySmall,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Personal note
            OutlinedTextField(
 colors = glassTextFieldColors(),
                value = noteText,
                onValueChange = { noteText = it },
                label = { Text("Личная заметка к уроку") },
                placeholder = { Text("Например: взять циркуль, повторить параграф...") },
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                GlassTonalButton(
                    onClick = {
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(lesson.sferumUrl))
                        runCatching { context.startActivity(intent) }
                    },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Icon(Icons.Rounded.Forum, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Чат Сферум")
                }
                GlassPrimaryButton(
                    onClick = {
                        onSaveNote(noteText)
                        onDismiss()
                    },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Icon(Icons.Rounded.Save, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Сохранить")
                }
            }
        }
    }
}
