package ru.moyashkola.regional.ui.screens

import androidx.compose.foundation.shape.CircleShape
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.kyant.shapes.Capsule
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import ru.moyashkola.regional.data.model.AppSettings
import ru.moyashkola.regional.data.model.GlassQuality
import ru.moyashkola.regional.data.model.HighlightKind
import ru.moyashkola.regional.data.model.ThemeMode
import ru.moyashkola.regional.data.model.WallpaperKind
import ru.moyashkola.regional.data.model.WallpaperPalette
import ru.moyashkola.regional.ui.glass.*
import java.io.File
import kotlin.math.max
import kotlin.math.roundToInt

private val AccentPresets = listOf(
    0xFF0088FFL, 0xFF7C4DFFL, 0xFFFF2D55L, 0xFFFF9500L,
    0xFF34C759L, 0xFF00C7BEL, 0xFFFF6FB5L, 0xFF8E8E93L
)

private class StylePreset(val title: String, val note: String, val apply: (AppSettings) -> AppSettings)

private val StylePresets = listOf(
    StylePreset("Хрусталь", "Максимум стекла, сильное преломление") { s ->
        s.copy(
            glassQuality = GlassQuality.MAX, refractContent = false,
            glassBlur = 1.1f, glassRefraction = 1.4f, glassOpacity = 0.8f, glassSaturation = 1.8f,
            glassHighlight = HighlightKind.AMBIENT, glassDepth = true, glassChromatic = false,
            wallpaperKind = WallpaperKind.AURORA, wallpaperIntensity = 0.7f, wallpaperDots = true
        )
    },
    StylePreset("Матовое", "Мягкое размытие, почти без линзы") { s ->
        s.copy(
            glassQuality = GlassQuality.BALANCED, refractContent = false,
            glassBlur = 1.6f, glassRefraction = 0.5f, glassOpacity = 1.25f, glassSaturation = 1.2f,
            glassHighlight = HighlightKind.PLAIN, glassDepth = false,
            wallpaperKind = WallpaperKind.GRADIENT, wallpaperIntensity = 0.5f, wallpaperDots = false
        )
    },
    StylePreset("Скорость", "Лёгкий режим для слабых устройств") { s ->
        s.copy(
            glassQuality = GlassQuality.LITE, refractContent = false,
            wallpaperKind = WallpaperKind.SOLID, wallpaperDots = false, wallpaperIntensity = 0.6f
        )
    }
)

@Composable
fun CustomizationScreen(
    settings: AppSettings,
    onUpdate: ((AppSettings) -> AppSettings) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val insets = GlassInsets(top = statusTop + GlassTopBarHeight, bottom = navBottom)

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            scope.launch {
                val path = withContext(Dispatchers.IO) { saveWallpaper(context, uri) }
                if (path != null) onUpdate { it.copy(wallpaperKind = WallpaperKind.IMAGE, wallpaperImagePath = path) }
            }
        }
    }

    GlassScene(
        overlay = {
            GlassTopBar {
                GlassIconButton(Icons.AutoMirrored.Rounded.ArrowBack, "Назад", onBack, Modifier.size(40.dp))
                Spacer(Modifier.width(8.dp))
                Column(Modifier.weight(1f)) {
                    Text("Внешний вид", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                    Text(
                        "Изменения применяются сразу",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    ) {
        CompositionLocalProvider(LocalGlassInsets provides insets) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = glassContentPadding(),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item(key = "preview") { PreviewSection() }
                item(key = "presets") { PresetsSection(onUpdate) }
                item(key = "perf") { PerformanceSection(settings, onUpdate) }
                item(key = "theme") { ThemeSection(settings, onUpdate) }
                item(key = "accent") { AccentSection(settings, onUpdate) }
                item(key = "wallpaper") { WallpaperSection(settings, onUpdate) { picker.launch("image/*") } }
                item(key = "glass") { GlassSection(settings, onUpdate) }
                item(key = "ui") { InterfaceSection(settings, onUpdate) }
                item(key = "reset") {
                    GlassOutlinedButton(
                        onClick = {
                            onUpdate { s ->
                                val d = AppSettings()
                                s.copy(
                                    glassQuality = d.glassQuality, refractContent = d.refractContent, haptics = d.haptics,
                                    accentArgb = d.accentArgb, wallpaperKind = d.wallpaperKind,
                                    wallpaperPalette = d.wallpaperPalette, wallpaperIntensity = d.wallpaperIntensity,
                                    wallpaperDots = d.wallpaperDots, wallpaperImagePath = "",
                                    glassBlur = d.glassBlur, glassRefraction = d.glassRefraction,
                                    glassOpacity = d.glassOpacity, glassSaturation = d.glassSaturation,
                                    glassHighlight = d.glassHighlight, glassDepth = d.glassDepth,
                                    glassChromatic = d.glassChromatic, cornerScale = d.cornerScale,
                                    showTopBar = d.showTopBar, tabLabels = d.tabLabels,
                                    barOpacity = d.barOpacity, fontScale = d.fontScale
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Сбросить внешний вид") }
                }
            }
        }
    }
}

/* ------------------------------------------------------------------ */
/*  Building blocks                                                    */
/* ------------------------------------------------------------------ */

@Composable
private fun Section(
    title: String,
    subtitle: String? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    GlassSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = glassRadius(28),
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
            if (subtitle != null) {
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            content()
        }
    }
}

@Composable
private fun SwitchRow(title: String, subtitle: String?, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            if (subtitle != null) {
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        GlassSwitch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun SliderRow(
    title: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    valueText: String,
    onChange: (Float) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(valueText, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        }
        GlassSlider(value = value, onValueChange = onChange, valueRange = range, modifier = Modifier.fillMaxWidth())
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun <T> ChipsRow(options: List<T>, selected: T, label: (T) -> String, onSelect: (T) -> Unit) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        options.forEach { option ->
            GlassFilterChip(
                selected = option == selected,
                onClick = { onSelect(option) },
                label = { Text(label(option)) }
            )
        }
    }
}

private fun pct(v: Float) = "${(v * 100).roundToInt()}%"

/* ------------------------------------------------------------------ */
/*  Sections                                                           */
/* ------------------------------------------------------------------ */

@Composable
private fun PreviewSection() {
    var demoSwitch by remember { mutableStateOf(true) }
    var demoSlider by remember { mutableFloatStateOf(0.4f) }
    Section("Предпросмотр", "Так выглядят карточки и элементы управления с текущими настройками.") {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            GlassPrimaryButton(onClick = {}, modifier = Modifier.weight(1f)) { Text("Основная") }
            GlassTonalButton(onClick = {}, modifier = Modifier.weight(1f)) { Text("Тонированная") }
        }
        SwitchRow("Переключатель", "Тап или перетаскивание", demoSwitch) { demoSwitch = it }
        SliderRow("Слайдер", demoSlider, 0f..1f, pct(demoSlider)) { demoSlider = it }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GlassFilterChip(selected = true, onClick = {}, label = { Text("Выбрано") })
            GlassFilterChip(selected = false, onClick = {}, label = { Text("Чип") })
        }
    }
}

@Composable
private fun PresetsSection(onUpdate: ((AppSettings) -> AppSettings) -> Unit) {
    Section("Готовые стили", "Один тап — и всё настроено. Потом можно подкрутить вручную.") {
        StylePresets.forEach { preset ->
            GlassSurface(
                modifier = Modifier.fillMaxWidth(),
                shape = glassRadius(20),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                onClick = { onUpdate(preset.apply) }
            ) {
                Row(
                    Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(Icons.Rounded.AutoAwesome, null, tint = MaterialTheme.colorScheme.primary)
                    Column(Modifier.weight(1f)) {
                        Text(preset.title, style = MaterialTheme.typography.titleSmall)
                        Text(
                            preset.note,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PerformanceSection(s: AppSettings, onUpdate: ((AppSettings) -> AppSettings) -> Unit) {
    Section("Производительность", "Главный переключатель плавности. Если интерфейс подтормаживает — выберите режим полегче.") {
        ChipsRow(GlassQuality.entries, s.glassQuality, { it.label }) { q -> onUpdate { it.copy(glassQuality = q) } }
        Text(
            s.glassQuality.hint,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        SwitchRow(
            "Панели отражают контент",
            "Шапка и вкладки преломляют прокручиваемый список. Заметно нагружает GPU — по умолчанию выключено.",
            s.refractContent
        ) { v -> onUpdate { it.copy(refractContent = v) } }
        SwitchRow("Вибро-отклик", "Лёгкая вибрация при нажатиях", s.haptics) { v -> onUpdate { it.copy(haptics = v) } }
    }
}

@Composable
private fun ThemeSection(s: AppSettings, onUpdate: ((AppSettings) -> AppSettings) -> Unit) {
    Section("Тема") {
        ChipsRow(
            ThemeMode.entries, s.themeMode,
            { when (it) { ThemeMode.SYSTEM -> "Системная"; ThemeMode.LIGHT -> "Светлая"; ThemeMode.DARK -> "Тёмная" } }
        ) { m -> onUpdate { it.copy(themeMode = m) } }
        SwitchRow(
            "Цвета Material You",
            "Работает, когда акцент ниже стоит на «Авто»",
            s.dynamicColor
        ) { v -> onUpdate { it.copy(dynamicColor = v) } }
    }
}

@Composable
private fun AccentSection(s: AppSettings, onUpdate: ((AppSettings) -> AppSettings) -> Unit) {
    var hue by remember { mutableFloatStateOf(210f) }
    Section("Акцентный цвет", "Цвет кнопок, выбранных вкладок и подсветки обоев.") {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            item(key = "auto") {
                AccentDot(
                    color = null,
                    selected = s.accentArgb == 0L,
                    onClick = { onUpdate { it.copy(accentArgb = 0L) } }
                )
            }
            items(AccentPresets, key = { it }) { argb ->
                AccentDot(
                    color = Color(argb),
                    selected = s.accentArgb == argb,
                    onClick = { onUpdate { it.copy(accentArgb = argb) } }
                )
            }
        }
        SliderRow("Свой оттенок", hue, 0f..360f, "${hue.roundToInt()}°") { h ->
            hue = h
            val argb = Color.hsv(h, 0.78f, 1f).toArgb().toLong() and 0xFFFFFFFFL
            onUpdate { it.copy(accentArgb = argb) }
        }
    }
}

@Composable
private fun AccentDot(color: Color?, selected: Boolean, onClick: () -> Unit) {
    val ring = if (selected) MaterialTheme.colorScheme.onSurface else Color.Transparent
    Box(
        Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(color ?: MaterialTheme.colorScheme.surfaceContainerHighest)
            .border(BorderStroke(2.dp, ring), CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (color == null) Icon(Icons.Rounded.AutoAwesome, "Авто", Modifier.size(20.dp))
    }
}

@Composable
private fun WallpaperSection(
    s: AppSettings,
    onUpdate: ((AppSettings) -> AppSettings) -> Unit,
    onPickImage: () -> Unit
) {
    Section("Обои", "Фон, сквозь который «просвечивает» стекло.") {
        ChipsRow(WallpaperKind.entries, s.wallpaperKind, { it.label }) { k ->
            if (k == WallpaperKind.IMAGE && s.wallpaperImagePath.isBlank()) onPickImage()
            else onUpdate { it.copy(wallpaperKind = k) }
        }
        if (s.wallpaperKind == WallpaperKind.IMAGE) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GlassPrimaryButton(onClick = onPickImage, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Rounded.Image, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Выбрать фото")
                }
                GlassTonalButton(
                    onClick = { onUpdate { it.copy(wallpaperKind = WallpaperKind.AURORA, wallpaperImagePath = "") } },
                    modifier = Modifier.weight(1f)
                ) { Text("Убрать") }
            }
        } else {
            Text("Палитра", style = MaterialTheme.typography.titleSmall)
            ChipsRow(WallpaperPalette.entries, s.wallpaperPalette, { it.label }) { p -> onUpdate { it.copy(wallpaperPalette = p) } }
            SliderRow("Яркость красок", s.wallpaperIntensity, 0.1f..1f, pct(s.wallpaperIntensity)) { v ->
                onUpdate { it.copy(wallpaperIntensity = v) }
            }
            SwitchRow("Точечная сетка", "Мелкий узор — на нём лучше видно преломление", s.wallpaperDots) { v ->
                onUpdate { it.copy(wallpaperDots = v) }
            }
        }
    }
}

@Composable
private fun GlassSection(s: AppSettings, onUpdate: ((AppSettings) -> AppSettings) -> Unit) {
    Section(
        "Стекло",
        "Размытие, преломление и блики карточек видны в режиме «Максимум»; в «Баланс» они действуют на панели, вкладки и элементы управления."
    ) {
        SliderRow("Размытие", s.glassBlur, 0f..2f, pct(s.glassBlur)) { v -> onUpdate { it.copy(glassBlur = v) } }
        SliderRow("Преломление", s.glassRefraction, 0f..2f, pct(s.glassRefraction)) { v -> onUpdate { it.copy(glassRefraction = v) } }
        SliderRow("Плотность заливки", s.glassOpacity, 0.2f..1.6f, pct(s.glassOpacity)) { v -> onUpdate { it.copy(glassOpacity = v) } }
        SliderRow("Насыщенность", s.glassSaturation, 0.5f..2.5f, pct(s.glassSaturation)) { v -> onUpdate { it.copy(glassSaturation = v) } }
        SliderRow("Скругление углов", s.cornerScale, 0.4f..1.6f, pct(s.cornerScale)) { v -> onUpdate { it.copy(cornerScale = v) } }
        Text("Блик на кромке", style = MaterialTheme.typography.titleSmall)
        ChipsRow(HighlightKind.entries, s.glassHighlight, { it.label }) { h -> onUpdate { it.copy(glassHighlight = h) } }
        SwitchRow("Объём линзы", "Глубинный эффект на краях стекла", s.glassDepth) { v -> onUpdate { it.copy(glassDepth = v) } }
        SwitchRow("Хроматическая аберрация", "Цветные края линзы. Тяжёлый эффект — только для мощных устройств.", s.glassChromatic) { v ->
            onUpdate { it.copy(glassChromatic = v) }
        }
    }
}

@Composable
private fun InterfaceSection(s: AppSettings, onUpdate: ((AppSettings) -> AppSettings) -> Unit) {
    Section("Интерфейс") {
        SwitchRow("Верхняя панель", "Профиль, класс и регион сверху", s.showTopBar) { v -> onUpdate { it.copy(showTopBar = v) } }
        SwitchRow("Подписи вкладок", "Названия под иконками внизу", s.tabLabels) { v -> onUpdate { it.copy(tabLabels = v) } }
        SliderRow("Прозрачность верхней панели", s.barOpacity, 0.2f..1.6f, pct(s.barOpacity)) { v -> onUpdate { it.copy(barOpacity = v) } }
        SliderRow("Размер текста", s.fontScale, 0.8f..1.4f, pct(s.fontScale)) { v -> onUpdate { it.copy(fontScale = v) } }
    }
}

/* ------------------------------------------------------------------ */

/** Copies the picked image into app storage, down-scaled so decoding it later stays cheap. */
private fun saveWallpaper(context: Context, uri: Uri): String? = runCatching {
    val resolver = context.contentResolver
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
    var sample = 1
    val longest = max(bounds.outWidth, bounds.outHeight)
    while (longest / sample > 1800) sample *= 2
    val opts = BitmapFactory.Options().apply { inSampleSize = sample }
    val bitmap = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) } ?: return null
    context.filesDir.listFiles { f -> f.name.startsWith("wallpaper_") }?.forEach { it.delete() }
    val out = File(context.filesDir, "wallpaper_${System.currentTimeMillis()}.jpg")
    out.outputStream().use { bitmap.compress(Bitmap.CompressFormat.JPEG, 88, it) }
    bitmap.recycle()
    out.absolutePath
}.getOrNull()
