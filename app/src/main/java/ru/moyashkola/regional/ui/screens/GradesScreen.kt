package ru.moyashkola.regional.ui.screens

import ru.moyashkola.regional.ui.glass.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import ru.moyashkola.regional.data.model.*
import ru.moyashkola.regional.ui.components.ExpressiveMetricCard
import ru.moyashkola.regional.ui.components.ExpressiveSectionHeader
import ru.moyashkola.regional.ui.components.GradeBadge
import ru.moyashkola.regional.ui.theme.GradeColors
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.ceil

private val GRADE_DATE_FMT = DateTimeFormatter.ofPattern("d MMM", Locale("ru", "RU"))

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GradesScreen(
    bundle: StudentBundle,
    targetFiveThreshold: Double
) {
    var selectedTab by remember { mutableIntStateOf(0) } // 0=Предметы, 1=Итоговые, 2=Лента, 3=Калькулятор, 4=Посещ.
    var inspectedSubject by remember { mutableStateOf<SubjectSummary?>(null) }

    val overallAvg = remember(bundle.subjectSummaries) {
        if (bundle.subjectSummaries.isEmpty()) bundle.profile.averageGrade
        else bundle.subjectSummaries.map { it.weightedAverage }.average()
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = glassContentPadding(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Summary Metrics Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ExpressiveMetricCard(
                    title = "Средний балл",
                    value = String.format(Locale.US, "%.2f", overallAvg),
                    icon = Icons.Rounded.AutoGraph,
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.weight(1f)
                )
                ExpressiveMetricCard(
                    title = "Рейтинг класса",
                    value = if (bundle.profile.classRank > 0) "${bundle.profile.classRank} из ${bundle.profile.classSize}" else "—",
                    icon = Icons.Rounded.Leaderboard,
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Scrollable Expressive Mode Pills
        item {
            val tabs = listOf("По предметам", "Итоговые", "Лента", "Калькулятор", "Пропуски и похвалы")
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(tabs.indices.toList()) { idx ->
                    FilterChip(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        label = { Text(tabs[idx]) },
                        shape = CircleShape
                    )
                }
            }
        }

        when (selectedTab) {
            0 -> {
                // Distribution Chart
                if (bundle.recentGrades.isNotEmpty()) {
                    item {
                        GradeDistributionCard(bundle.recentGrades)
                    }
                }
                items(bundle.subjectSummaries, key = { it.subjectId }) { subj ->
                    SubjectSummaryCard(
                        summary = subj,
                        onClick = { inspectedSubject = subj }
                    )
                }
            }

            1 -> {
                // Final / Quarter Grades Table
                item {
                    ExpressiveSectionHeader(
                        title = "Итоговые оценки за период",
                        subtitle = "Четверти, год и прогноз по средневзвешенному баллу"
                    )
                }
                items(bundle.subjectSummaries, key = { "fin_${it.subjectId}" }) { subj ->
                    FinalGradesRowCard(summary = subj, targetFive = targetFiveThreshold)
                }
            }

            2 -> {
                // Chronological Recent Grades Feed
                item {
                    ExpressiveSectionHeader(
                        title = "Лента оценок",
                        subtitle = "Последние выставленные отметки с весом и комментариями"
                    )
                }
                items(bundle.recentGrades, key = { it.id }) { grade ->
                    RecentGradeCard(grade)
                }
            }

            3 -> {
                // Interactive Grade Calculator
                item {
                    GradeCalculatorSection(
                        subjects = bundle.subjectSummaries,
                        targetFive = targetFiveThreshold
                    )
                }
            }

            4 -> {
                // Attendance & Remarks
                item {
                    ExpressiveSectionHeader(
                        title = "Похвалы и замечания",
                        subtitle = "Отзывы преподавателей"
                    )
                }
                if (bundle.remarks.isEmpty()) {
                    item {
                        Text(
                            "Замечаний и похвал пока нет.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    items(bundle.remarks, key = { it.id }) { rem ->
                        val isPraise = rem.type == RemarkType.PRAISE
                        GlassSurface(
                            shape = RoundedCornerShape(22.dp),
                            color = if (isPraise) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
                            else MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Icon(
                                    imageVector = if (isPraise) Icons.Rounded.ThumbUp else Icons.Rounded.ReportProblem,
                                    contentDescription = null,
                                    tint = if (isPraise) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onErrorContainer
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = "${rem.type.label} • ${rem.subjectName}",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                    )
                                    Text(text = rem.text, style = MaterialTheme.typography.bodyMedium)
                                    Text(
                                        text = "${rem.teacherName} • ${rem.date.format(GRADE_DATE_FMT)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                item {
                    Spacer(Modifier.height(6.dp))
                    ExpressiveSectionHeader(
                        title = "Посещаемость и пропуски",
                        subtitle = "Учёт пропущенных уроков и опозданий"
                    )
                }
                if (bundle.attendance.isEmpty()) {
                    item {
                        GlassSurface(
                            shape = RoundedCornerShape(22.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(Icons.Rounded.Verified, null, tint = MaterialTheme.colorScheme.primary)
                                Text("Пропусков и опозданий нет! Отличная посещаемость.", style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                } else {
                    items(bundle.attendance, key = { it.id }) { att ->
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
                                        text = "${att.status.label} (${att.lessonsCount} ур.)",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                    )
                                    Text(
                                        text = att.reason,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = att.date.format(GRADE_DATE_FMT),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }

    inspectedSubject?.let { subj ->
        GlassModalBottomSheet(
            onDismissRequest = { inspectedSubject = null },
            shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(subj.subjectName, style = MaterialTheme.typography.headlineSmall)
                Text(
                    text = "${subj.teacherName} • Средневзвешенный балл: ${String.format(Locale.US, "%.2f", subj.weightedAverage)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                subj.grades.forEach { g ->
                    RecentGradeCard(g)
                }
            }
        }
    }
}

@Composable
private fun GradeDistributionCard(grades: List<GradeEntry>) {
    val isDark = isSystemInDarkTheme()
    val counts = listOf(5, 4, 3, 2).map { v -> v to grades.count { it.value == v } }
    val maxCount = counts.maxOf { it.second }.coerceAtLeast(1)

    GlassSurface(
        shape = RoundedCornerShape(26.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Распределение оценок (${grades.size})",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
            )
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(74.dp)
            ) {
                val barW = size.width / 4f
                counts.forEachIndexed { idx, (gradeVal, count) ->
                    val ratio = count.toFloat() / maxCount.toFloat()
                    val h = (size.height - 10f) * ratio.coerceAtLeast(0.08f)
                    val left = idx * barW + barW * 0.2f
                    drawRoundRect(
                        color = GradeColors.content(gradeVal, isDark),
                        topLeft = Offset(left, size.height - h),
                        size = Size(barW * 0.6f, h),
                        cornerRadius = CornerRadius(18f, 18f)
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceAround
            ) {
                counts.forEach { (gradeVal, count) ->
                    Text(
                        text = "«$gradeVal»: $count",
                        style = MaterialTheme.typography.labelMedium,
                        color = GradeColors.content(gradeVal, isDark)
                    )
                }
            }
        }
    }
}

@Composable
private fun SubjectSummaryCard(
    summary: SubjectSummary,
    onClick: () -> Unit
) {
    val isDark = isSystemInDarkTheme()
    val avgColor = GradeColors.avgColor(summary.weightedAverage, isDark)

    GlassSurface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = summary.subjectName,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = summary.teacherName,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = String.format(Locale.US, "%.2f", summary.weightedAverage),
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = avgColor
                    )
                    val trendText = when {
                        summary.trend > 0.01 -> "↑ +${String.format(Locale.US, "%.2f", summary.trend)}"
                        summary.trend < -0.01 -> "↓ ${String.format(Locale.US, "%.2f", summary.trend)}"
                        else -> "стабильно"
                    }
                    Text(
                        text = trendText,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(summary.grades, key = { it.id }) { g ->
                    GradeBadge(value = g.value, weight = g.weight, size = 38.dp)
                }
            }
        }
    }
}

@Composable
private fun FinalGradesRowCard(
    summary: SubjectSummary,
    targetFive: Double
) {
    val predicted = when {
        summary.weightedAverage >= targetFive -> 5
        summary.weightedAverage >= 3.5 -> 4
        summary.weightedAverage >= 2.5 -> 3
        else -> 2
    }

    GlassSurface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(summary.subjectName, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                Text(
                    text = "Ср. балл: ${String.format(Locale.US, "%.2f", summary.weightedAverage)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                QuarterPill("I", summary.quarter1)
                QuarterPill("II", summary.quarter2)
                QuarterPill("Прогн.", predicted, highlight = true)
            }
        }
    }
}

@Composable
private fun QuarterPill(label: String, grade: Int?, highlight: Boolean = false) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(2.dp))
        if (grade != null) {
            GradeBadge(value = grade, weight = 1, size = if (highlight) 36.dp else 32.dp)
        } else {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                contentAlignment = Alignment.Center
            ) {
                Text("—", style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

@Composable
private fun RecentGradeCard(grade: GradeEntry) {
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
            GradeBadge(value = grade.value, weight = grade.weight, size = 44.dp)
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = grade.subjectName,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = grade.date.format(GRADE_DATE_FMT),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = "${grade.workType} • Вес ×${grade.weight}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
                if (grade.comment.isNotBlank()) {
                    Text(
                        text = grade.comment,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun GradeCalculatorSection(
    subjects: List<SubjectSummary>,
    targetFive: Double
) {
    var selectedSubjIdx by remember { mutableIntStateOf(0) }
    val subject = subjects.getOrNull(selectedSubjIdx)
    var simulatedGrades by remember(selectedSubjIdx) { mutableStateOf(listOf<Pair<Int, Int>>()) }
    var selectedWeight by remember { mutableIntStateOf(1) }

    if (subject == null) {
        Text("Нет данных по предметам для расчёта.", style = MaterialTheme.typography.bodyMedium)
        return
    }

    val baseSum = subject.grades.sumOf { it.value * it.weight }
    val baseWeight = subject.grades.sumOf { it.weight }
    val simSum = simulatedGrades.sumOf { it.first * it.second }
    val simWeight = simulatedGrades.sumOf { it.second }
    val totalWeight = (baseWeight + simWeight).coerceAtLeast(1)
    val newAvg = (baseSum + simSum).toDouble() / totalWeight

    val neededFives = if (newAvg >= targetFive) 0 else {
        val diff = targetFive * totalWeight - (baseSum + simSum)
        val perFive = 5.0 - targetFive
        if (perFive <= 0.0) 0 else ceil(diff / perFive).toInt().coerceAtLeast(1)
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        ExpressiveSectionHeader(
            title = "Калькулятор оценок",
            subtitle = "Проверьте, как новые оценки повлияют на средневзвешенный балл"
        )

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(subjects.indices.toList()) { idx ->
                FilterChip(
                    selected = idx == selectedSubjIdx,
                    onClick = { selectedSubjIdx = idx },
                    label = { Text(subjects[idx].subjectName) }
                )
            }
        }

        GlassSurface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.primaryContainer,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = subject.subjectName,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = String.format(Locale.US, "%.2f", newAvg),
                        style = MaterialTheme.typography.displaySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = "было ${String.format(Locale.US, "%.2f", subject.weightedAverage)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.75f),
                        modifier = Modifier.padding(bottom = 6.dp)
                    )
                }
                Text(
                    text = if (neededFives == 0) "Цель «5» (≥ $targetFive) уже достигнута!"
                    else "До «5» (≥ $targetFive) нужно ещё $neededFives пятёрок с весом ×1",
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
        }

        // Weight selector
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Вес добавляемой оценки:", style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                (1..4).forEach { w ->
                    FilterChip(
                        selected = selectedWeight == w,
                        onClick = { selectedWeight = w },
                        label = { Text("×$w") }
                    )
                }
            }
        }

        // Add grade buttons
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            listOf(5, 4, 3, 2).forEach { v ->
                GlassTonalButton(
                    onClick = { simulatedGrades = simulatedGrades + (v to selectedWeight) },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Text("+$v", fontWeight = FontWeight.ExtraBold)
                }
            }
        }

        if (simulatedGrades.isNotEmpty()) {
            GlassSurface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Добавленные в расчёт:", style = MaterialTheme.typography.labelLarge)
                        TextButton(onClick = { simulatedGrades = emptyList() }) {
                            Text("Сбросить")
                        }
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(simulatedGrades.indices.toList()) { idx ->
                            val (v, w) = simulatedGrades[idx]
                            GradeBadge(
                                value = v,
                                weight = w,
                                size = 40.dp,
                                onClick = {
                                    simulatedGrades = simulatedGrades.toMutableList().also { it.removeAt(idx) }
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
