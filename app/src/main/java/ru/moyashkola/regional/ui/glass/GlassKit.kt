package ru.moyashkola.regional.ui.glass

import android.graphics.BitmapFactory
import android.os.Build
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.PointMode
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberCanvasBackdrop
import com.kyant.backdrop.backdrops.rememberCombinedBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.colorControls
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import com.kyant.shapes.Capsule
import com.kyant.shapes.RoundedRectangle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import ru.moyashkola.regional.data.model.GlassQuality
import ru.moyashkola.regional.data.model.HighlightKind
import ru.moyashkola.regional.data.model.WallpaperKind
import ru.moyashkola.regional.data.model.WallpaperPalette
import ru.moyashkola.regional.ui.glass.kyant.LiquidBottomTab
import ru.moyashkola.regional.ui.glass.kyant.LiquidBottomTabs
import ru.moyashkola.regional.ui.glass.kyant.LiquidButton
import ru.moyashkola.regional.ui.glass.kyant.LiquidSlider
import ru.moyashkola.regional.ui.glass.kyant.LiquidToggle

/* ------------------------------------------------------------------ */
/*  Composition locals                                                 */
/* ------------------------------------------------------------------ */

/** Backdrop for glass placed inside the scrolling content: wallpaper only (no self-reference). */
val LocalGlassBackdrop = compositionLocalOf<Backdrop?> { null }

/** Backdrop for floating bars: wallpaper (+ scrolling content when enabled). */
val LocalBarBackdrop = compositionLocalOf<Backdrop?> { null }

/** Nested glass is rendered as a light frosted fill (no extra backdrop pass). */
val LocalGlassDepth = compositionLocalOf { 0 }

/** Space reserved for the floating top / bottom bars; screens add it to their list padding. */
data class GlassInsets(val top: Dp = 0.dp, val bottom: Dp = 0.dp)

val LocalGlassInsets = compositionLocalOf { GlassInsets() }

@Composable
fun glassContentPadding(horizontal: Dp = 16.dp, extra: Dp = 12.dp): PaddingValues {
    val i = LocalGlassInsets.current
    return PaddingValues(start = horizontal, end = horizontal, top = i.top + extra, bottom = i.bottom + extra)
}

@Composable
fun isGlassDark(): Boolean {
    val bg = MaterialTheme.colorScheme.background
    return (0.299f * bg.red + 0.587f * bg.green + 0.114f * bg.blue) < 0.5f
}

private fun Color.scaleAlpha(f: Float): Color = copy(alpha = (alpha * f).coerceIn(0f, 1f))

private val SupportsBlur get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

/* ------------------------------------------------------------------ */
/*  Wallpaper                                                          */
/* ------------------------------------------------------------------ */

@Immutable
class WallpaperSpec(
    val dark: Boolean,
    val kind: WallpaperKind,
    val colors: List<Color>,
    val intensity: Float,
    val dots: Boolean
)

@Composable
private fun rememberWallpaperSpec(noDots: Boolean = false): WallpaperSpec {
    val style = LocalGlassStyle.current
    val cs = MaterialTheme.colorScheme
    val dark = isGlassDark()
    val palette = style.wallpaperPalette
    val colors = if (palette == WallpaperPalette.ACCENT || palette.colors.isEmpty())
        listOf(cs.primary, cs.secondary, cs.tertiary)
    else palette.colors.map { Color(it) }
    return remember(dark, style.wallpaperKind, colors, style.wallpaperIntensity, style.wallpaperDots, noDots) {
        WallpaperSpec(dark, style.wallpaperKind, colors, style.wallpaperIntensity, style.wallpaperDots && !noDots)
    }
}

/** Builds every brush / point list once per size; the result is drawn by [paint] without allocations. */
private class WallpaperPainter(
    private val spec: WallpaperSpec,
    private val size: androidx.compose.ui.geometry.Size,
    density: Density,
    private val image: ImageBitmap?
) {
    private val w = size.width
    private val h = size.height
    private val base = Brush.verticalGradient(
        if (spec.dark) listOf(Color(0xFF070B18), Color(0xFF0E1530)) else listOf(Color(0xFFF1F6FF), Color(0xFFE4ECFF))
    )
    private val a = spec.intensity
    private val c0 = spec.colors[0]
    private val c1 = spec.colors[1]
    private val c2 = spec.colors[2]

    private class Blob(val brush: Brush, val center: Offset, val radius: Float)

    private fun blob(color: Color, cx: Float, cy: Float, r: Float): Blob {
        val center = Offset(w * cx, h * cy)
        val radius = w * r
        return Blob(
            Brush.radialGradient(listOf(color.copy(alpha = a), color.copy(alpha = 0f)), center, radius),
            center, radius
        )
    }

    private val blobs: List<Blob> = if (spec.kind == WallpaperKind.AURORA) listOf(
        blob(c0, 0.15f, 0.12f, 0.85f),
        blob(c1, 0.95f, 0.38f, 0.75f),
        blob(c2, 0.20f, 0.72f, 0.80f),
        blob(c0, 0.90f, 0.95f, 0.70f)
    ) else emptyList()

    private val diagonal: Brush? = if (spec.kind == WallpaperKind.GRADIENT) Brush.linearGradient(
        listOf(c0.copy(alpha = a * 0.9f), c1.copy(alpha = a * 0.8f), c2.copy(alpha = a * 0.7f)),
        start = Offset.Zero, end = Offset(w, h)
    ) else null

    private val dotColor = if (spec.dark) Color.White.copy(alpha = 0.10f) else Color(0xFF1B2A5A).copy(alpha = 0.08f)
    private val dotStroke = with(density) { 2.8.dp.toPx() }
    private val dots: List<Offset> = if (spec.dots && spec.kind != WallpaperKind.IMAGE && w > 0f) {
        val step = with(density) { 22.dp.toPx() }
        val out = ArrayList<Offset>()
        var y = step / 2
        while (y < h) {
            var x = step / 2
            while (x < w) { out.add(Offset(x, y)); x += step }
            y += step
        }
        out
    } else emptyList()

    fun paint(scope: DrawScope) = with(scope) {
        drawRect(base)
        when (spec.kind) {
            WallpaperKind.AURORA -> blobs.forEach { drawCircle(it.brush, it.radius, it.center) }
            WallpaperKind.GRADIENT -> diagonal?.let { drawRect(it) }
            WallpaperKind.SOLID -> drawRect(c0.copy(alpha = a * 0.25f))
            WallpaperKind.IMAGE -> if (image != null) {
                // centre-crop
                val iw = image.width.toFloat()
                val ih = image.height.toFloat()
                val scale = maxOf(w / iw, h / ih)
                val cw = (w / scale).toInt()
                val ch = (h / scale).toInt()
                drawImage(
                    image,
                    srcOffset = IntOffset(((iw - cw) / 2).toInt(), ((ih - ch) / 2).toInt()),
                    srcSize = IntSize(cw, ch),
                    dstSize = IntSize(w.toInt(), h.toInt())
                )
                drawRect(Color.Black.copy(alpha = if (spec.dark) 0.35f else 0.05f))
            }
        }
        if (dots.isNotEmpty()) drawPoints(dots, PointMode.Points, dotColor, dotStroke, StrokeCap.Round)
    }
}

@Composable
private fun rememberWallpaperImage(path: String): ImageBitmap? {
    if (path.isBlank()) return null
    val state = produceState<ImageBitmap?>(null, path) {
        value = withContext(Dispatchers.IO) {
            runCatching { BitmapFactory.decodeFile(path)?.asImageBitmap() }.getOrNull()
        }
    }
    return state.value
}

@Composable
fun GlassWallpaper(modifier: Modifier = Modifier) {
    val style = LocalGlassStyle.current
    val spec = rememberWallpaperSpec()
    val image = if (spec.kind == WallpaperKind.IMAGE) rememberWallpaperImage(style.wallpaperImagePath) else null
    Box(
        modifier
            .fillMaxSize()
            .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
            .drawWithCache {
                val painter = WallpaperPainter(spec, size, this, image)
                onDrawBehind { painter.paint(this) }
            }
    )
}

/** Wallpaper drawn as a flat canvas backdrop — used inside dialog / sheet windows. */
@Composable
private fun rememberWindowBackdrop(): Backdrop {
    val spec = rememberWallpaperSpec(noDots = true)
    return rememberCanvasBackdrop {
        WallpaperPainter(spec, size, this, null).paint(this)
    }
}

/**
 * Root container. [body] is recorded into a layer so that [overlay] bars can refract it
 * (when enabled), while glass placed inside [body] refracts only the wallpaper.
 */
@Composable
fun GlassScene(
    modifier: Modifier = Modifier,
    overlay: @Composable BoxScope.() -> Unit = {},
    body: @Composable BoxScope.() -> Unit
) {
    val style = LocalGlassStyle.current
    val wallpaper = rememberLayerBackdrop()
    val content = rememberLayerBackdrop()
    val combined = rememberCombinedBackdrop(wallpaper, content)
    val glassOn = style.quality != GlassQuality.OFF
    val recordContent = style.liveContentBars
    val barBackdrop: Backdrop = if (recordContent) combined else wallpaper

    Box(modifier.fillMaxSize()) {
        GlassWallpaper(if (glassOn) Modifier.layerBackdrop(wallpaper) else Modifier)
        CompositionLocalProvider(LocalGlassBackdrop provides (if (glassOn) wallpaper else null)) {
            Box(Modifier.fillMaxSize().then(if (recordContent) Modifier.layerBackdrop(content) else Modifier)) { body() }
        }
        CompositionLocalProvider(
            LocalBarBackdrop provides (if (glassOn) barBackdrop else null),
            LocalGlassBackdrop provides null
        ) { overlay() }
    }
}

/* ------------------------------------------------------------------ */
/*  Kyant0 style tokens                                                */
/* ------------------------------------------------------------------ */

val KyantAccentLight = Color(0xFF0088FF)
val KyantAccentDark = Color(0xFF0091FF)

@Composable
fun kyantAccent(): Color =
    if (LocalGlassStyle.current.accentArgb != 0L) MaterialTheme.colorScheme.primary
    else if (isGlassDark()) KyantAccentDark else KyantAccentLight

/** DialogContent panel container. */
@Composable
fun kyantPanelContainer(): Color =
    if (isGlassDark()) Color(0xFF121212).copy(0.4f) else Color(0xFFFAFAFA).copy(0.6f)

/** LiquidBottomTabs container. */
@Composable
fun kyantBarContainer(): Color =
    if (isGlassDark()) Color(0xFF121212).copy(0.4f) else Color(0xFFFAFAFA).copy(0.4f)

/** Solid colour a panel looks like — backdrop of controls placed inside panels. */
@Composable
fun glassPanelBase(): Color = if (isGlassDark()) Color(0xFF1A2038) else Color(0xFFF4F7FF)

@Composable
private fun controlBackdrop(): Backdrop {
    val depth = LocalGlassDepth.current
    val live = LocalGlassBackdrop.current ?: LocalBarBackdrop.current
    val base = glassPanelBase()
    val flat = rememberCanvasBackdrop { drawRect(base) }
    return if (live != null && depth == 0) live else flat
}

private val BorderLight = Brush.linearGradient(listOf(Color.White.copy(0.95f), Color.White.copy(0.25f), Color.White.copy(0.6f)))
private val BorderDark = Brush.linearGradient(listOf(Color.White.copy(0.35f), Color.White.copy(0.06f), Color.White.copy(0.16f)))
private val SheenLight = Brush.verticalGradient(listOf(Color.White.copy(0.30f), Color.White.copy(0f)))
private val SheenDark = Brush.verticalGradient(listOf(Color.White.copy(0.10f), Color.White.copy(0f)))

/** One cached draw pass: fill + top sheen + edge highlight. No shaders, no per-frame allocations. */
private fun Modifier.flatGlass(shape: Shape, fill: Color, dark: Boolean): Modifier = this.drawWithCache {
    val outline = shape.createOutline(size, layoutDirection, this)
    val sheen = if (dark) SheenDark else SheenLight
    val border = if (dark) BorderDark else BorderLight
    val stroke = androidx.compose.ui.graphics.drawscope.Stroke(0.75.dp.toPx())
    onDrawBehind {
        drawOutline(outline, fill)
        drawOutline(outline, sheen)
        drawOutline(outline, border, style = stroke)
    }
}

/* ------------------------------------------------------------------ */
/*  GlassSurface — panel ("плашка"), drop-in replacement for Surface    */
/* ------------------------------------------------------------------ */

@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = glassRadius(32),
    color: Color = MaterialTheme.colorScheme.surfaceContainerLow,
    contentColor: Color = contentColorFor(color),
    tonalElevation: Dp = 0.dp,
    live: Boolean? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val style = LocalGlassStyle.current
    val depth = LocalGlassDepth.current
    val backdrop = LocalGlassBackdrop.current
    val dark = isGlassDark()
    val fill = if (depth == 0) color.scaleAlpha(style.opacity) else color
    val isLive = (live ?: style.livePanels) && backdrop != null && depth == 0 && SupportsBlur

    val base: Modifier = when {
        isLive -> modifier
            .drawBackdrop(
                backdrop = backdrop!!,
                shape = { shape },
                effects = {
                    // The wallpaper behind panels is smooth, so a big blur adds cost but no look.
                    // Colour matrix only when the user moved "Насыщенность" off its default.
                    if (kotlin.math.abs(style.saturation - 1.5f) > 0.05f) {
                        colorControls(brightness = if (dark) 0f else 0.2f, saturation = style.saturation)
                    }
                    if (style.blur > 0.05f) blur(4f.dp.toPx() * style.blur)
                    val h = (24f.dp.toPx() * style.refraction).coerceAtMost(size.minDimension * 0.28f)
                    if (h > 1f) lens(h, h * 2f, depthEffect = style.depth, chromaticAberration = style.chromatic)
                },
                highlight = {
                    when (style.highlight) {
                        HighlightKind.PLAIN -> Highlight.Plain
                        HighlightKind.AMBIENT -> Highlight.Ambient
                        HighlightKind.NONE -> null
                    }
                },
                onDrawSurface = { drawRect(fill) }
            )
            .clip(shape)
            .border(0.75.dp, if (dark) BorderDark else BorderLight, shape)

        depth == 0 -> modifier
            .flatGlass(shape, fill, dark)
            .clip(shape)

        else -> modifier.clip(shape).background(fill)
    }

    val clickMod = if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier

    CompositionLocalProvider(
        LocalContentColor provides contentColor,
        LocalGlassDepth provides depth + 1
    ) {
        Box(base.then(clickMod), propagateMinConstraints = true) { content() }
    }
}

/* ------------------------------------------------------------------ */
/*  Buttons — LiquidButton (live) or a flat equivalent (Lite / Off)     */
/* ------------------------------------------------------------------ */

@Composable
private fun KyantButton(
    onClick: () -> Unit,
    modifier: Modifier,
    enabled: Boolean,
    tint: Color,
    surfaceColor: Color,
    contentColor: Color,
    content: @Composable RowScope.() -> Unit
) {
    val style = LocalGlassStyle.current
    val haptic = LocalHapticFeedback.current
    val dark = isGlassDark()
    val click: () -> Unit = {
        if (enabled) {
            if (style.haptics) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onClick()
        }
    }
    val textStyle = MaterialTheme.typography.labelLarge.copy(fontSize = 15f.sp)

    if (style.liveControls) {
        LiquidButton(
            onClick = click,
            backdrop = controlBackdrop(),
            modifier = modifier.alpha(if (enabled) 1f else 0.45f),
            tint = tint,
            surfaceColor = surfaceColor
        ) {
            CompositionLocalProvider(LocalContentColor provides contentColor) {
                ProvideTextStyle(textStyle) { content() }
            }
        }
    } else {
        val fill = when {
            tint != Color.Unspecified -> tint.copy(alpha = 0.92f)
            surfaceColor != Color.Unspecified -> if (dark) Color.White.copy(0.14f) else Color.Black.copy(0.06f)
            else -> Color.Transparent
        }
        val shape = CircleShape
        Row(
            modifier
                .alpha(if (enabled) 1f else 0.45f)
                .heightIn(min = 48.dp)
                .clip(shape)
                .background(fill)
                .border(0.75.dp, if (dark) BorderDark else BorderLight, shape)
                .clickable(enabled = enabled, role = Role.Button, onClick = click)
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CompositionLocalProvider(LocalContentColor provides contentColor) {
                ProvideTextStyle(textStyle) { content() }
            }
        }
    }
}

/** "Tinted Liquid Button" — replaces Material [Button]. */
@Composable
fun GlassPrimaryButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = Capsule(),
    colors: ButtonColors? = null,
    contentPadding: PaddingValues = PaddingValues(),
    content: @Composable RowScope.() -> Unit
) {
    val tint = colors?.containerColor?.takeIf { it != Color.Unspecified } ?: kyantAccent()
    KyantButton(
        onClick, modifier, enabled,
        tint = tint,
        surfaceColor = Color.Unspecified,
        contentColor = colors?.contentColor?.takeIf { it != Color.Unspecified } ?: Color.White,
        content = content
    )
}

/** "Surface Liquid Button" — replaces [FilledTonalButton]. */
@Composable
fun GlassTonalButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = Capsule(),
    colors: ButtonColors? = null,
    contentPadding: PaddingValues = PaddingValues(),
    content: @Composable RowScope.() -> Unit
) {
    val dark = isGlassDark()
    KyantButton(
        onClick, modifier, enabled,
        tint = Color.Unspecified,
        surfaceColor = Color.White.copy(0.3f),
        contentColor = colors?.contentColor?.takeIf { it != Color.Unspecified }
            ?: if (dark) Color.White else Color.Black,
        content = content
    )
}

/** "Transparent Liquid Button" — replaces [OutlinedButton]. */
@Composable
fun GlassOutlinedButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = Capsule(),
    colors: ButtonColors? = null,
    contentPadding: PaddingValues = PaddingValues(),
    content: @Composable RowScope.() -> Unit
) {
    val dark = isGlassDark()
    KyantButton(
        onClick, modifier, enabled,
        tint = Color.Unspecified,
        surfaceColor = Color.Unspecified,
        contentColor = colors?.contentColor?.takeIf { it != Color.Unspecified }
            ?: if (dark) Color.White else Color.Black,
        content = content
    )
}

@Composable
fun GlassIconButton(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val dark = isGlassDark()
    val iconTint = if (dark) Color.White else Color.Black
    KyantButton(
        onClick = onClick,
        modifier = modifier.size(48.dp),
        enabled = true,
        tint = Color.Unspecified,
        surfaceColor = Color.White.copy(0.3f),
        contentColor = iconTint
    ) {
        Icon(icon, contentDescription, tint = iconTint, modifier = Modifier.requiredSize(22.dp))
    }
}

/* ------------------------------------------------------------------ */
/*  Toggle and slider — LiquidToggle / LiquidSlider (or Material)       */
/* ------------------------------------------------------------------ */

@Composable
fun GlassSwitch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier
) {
    if (LocalGlassStyle.current.liveControls) {
        // The repository's component observes these lambdas inside snapshotFlow, so they must be
        // stable instances that read snapshot state — not fresh lambdas capturing a plain Boolean.
        val checkedState = rememberUpdatedState(checked)
        val changeState = rememberUpdatedState(onCheckedChange)
        val selected = remember { { checkedState.value } }
        val onSelect = remember { { v: Boolean -> changeState.value?.invoke(v); Unit } }
        LiquidToggle(
            selected = selected,
            onSelect = onSelect,
            backdrop = controlBackdrop(),
            modifier = modifier
        )
    } else {
        Switch(checked = checked, onCheckedChange = onCheckedChange, modifier = modifier)
    }
}

@Composable
fun GlassSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    steps: Int = 0
) {
    if (LocalGlassStyle.current.liveControls) {
        val valueState = rememberUpdatedState(value)
        val changeState = rememberUpdatedState(onValueChange)
        val getter = remember { { valueState.value } }
        val setter = remember { { v: Float -> changeState.value(v) } }
        LiquidSlider(
            value = getter,
            onValueChange = setter,
            valueRange = valueRange,
            visibilityThreshold = (valueRange.endInclusive - valueRange.start) / 1000f,
            backdrop = controlBackdrop(),
            modifier = modifier
        )
    } else {
        Slider(value = value, onValueChange = onValueChange, valueRange = valueRange, steps = steps, modifier = modifier)
    }
}

/* ------------------------------------------------------------------ */
/*  Chips                                                              */
/* ------------------------------------------------------------------ */

@Composable
fun GlassFilterChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: (@Composable () -> Unit)? = null,
    shape: Shape = CircleShape
) {
    val cs = MaterialTheme.colorScheme
    val dark = isGlassDark()
    val fill = if (selected) cs.primary.copy(alpha = if (dark) 0.40f else 0.26f)
    else if (dark) Color.White.copy(0.08f) else Color.White.copy(0.45f)
    val line = if (selected) cs.primary.copy(alpha = 0.7f) else if (dark) Color.White.copy(0.18f) else Color.White.copy(0.8f)
    val haptic = LocalHapticFeedback.current
    val hapticsOn = LocalGlassStyle.current.haptics
    Row(
        modifier
            .heightIn(min = 36.dp)
            .clip(shape)
            .background(fill)
            .border(0.75.dp, line, shape)
            .clickable(enabled = enabled, role = Role.Button) {
                if (hapticsOn) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
            .padding(horizontal = 14.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CompositionLocalProvider(LocalContentColor provides if (selected) cs.primary else cs.onSurface) {
            ProvideTextStyle(MaterialTheme.typography.labelLarge) {
                leadingIcon?.invoke()
                label()
            }
        }
    }
}

@Composable
fun GlassAssistChip(
    onClick: () -> Unit,
    label: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: (@Composable () -> Unit)? = null,
    shape: Shape = CircleShape
) = GlassFilterChip(
    selected = false,
    onClick = onClick,
    label = label,
    modifier = modifier,
    leadingIcon = leadingIcon,
    shape = shape
)

/* ------------------------------------------------------------------ */
/*  Floating bars                                                      */
/* ------------------------------------------------------------------ */

val GlassTopBarHeight = 64.dp
val GlassBottomBarHeight = 84.dp

@Composable
private fun barSurfaceModifier(shape: Shape, container: Color, withLens: Boolean): Modifier {
    val style = LocalGlassStyle.current
    val backdrop = LocalBarBackdrop.current
    val dark = isGlassDark()
    val over = if (dark) Color(0xFF0E1530) else Color(0xFFEAF1FF)
    return if (backdrop != null && style.blurBars && SupportsBlur) {
        Modifier
            .drawBackdrop(
                backdrop = backdrop,
                shape = { shape },
                effects = {
                    vibrancy()
                    blur(8f.dp.toPx() * style.blur)
                    if (withLens && style.quality == GlassQuality.MAX) {
                        val h = (24f.dp.toPx() * style.refraction).coerceAtMost(size.minDimension * 0.45f)
                        if (h > 1f) lens(h, h)
                    }
                },
                onDrawSurface = { drawRect(container) }
            )
    } else {
        Modifier.clip(shape).background(container.compositeOver(over))
    }
}

/** Top bar: same capsule recipe as the repository's LiquidBottomTabs container. */
@Composable
fun BoxScope.GlassTopBar(
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit
) {
    val style = LocalGlassStyle.current
    val shape = CircleShape
    val container = kyantBarContainer().scaleAlpha(style.barOpacity)
    Row(
        modifier
            .align(Alignment.TopCenter)
            .statusBarsPadding()
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .fillMaxWidth()
            .height(GlassTopBarHeight - 12.dp)
            .then(barSurfaceModifier(shape, container, withLens = true))
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        content = content
    )
}

data class GlassTab(val label: String, val icon: ImageVector)

/** Bottom bar: LiquidBottomTabs + LiquidBottomTab (live) or a flat animated capsule (Lite / Off). */
@Composable
fun BoxScope.GlassBottomBar(
    tabs: List<GlassTab>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val style = LocalGlassStyle.current
    val haptic = LocalHapticFeedback.current
    val contentColor = if (isGlassDark()) Color.White else Color.Black

    // Stable lambdas reading snapshot state (see GlassSwitch): without this the droplet
    // animates only when dragged, not when a tab is tapped.
    val indexState = rememberUpdatedState(selectedIndex)
    val selectState = rememberUpdatedState(onSelect)
    val hapticsState = rememberUpdatedState(style.haptics)
    val getIndex = remember { { indexState.value } }
    val select = remember {
        { i: Int ->
            if (hapticsState.value && i != indexState.value) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            selectState.value(i)
        }
    }

    val placement = modifier
        .align(Alignment.BottomCenter)
        .navigationBarsPadding()
        .padding(horizontal = 16.dp, vertical = 10.dp)

    if (style.liveControls) {
        val barBackdrop = LocalBarBackdrop.current ?: controlBackdrop()
        LiquidBottomTabs(
            selectedTabIndex = getIndex,
            onTabSelected = select,
            backdrop = barBackdrop,
            tabsCount = tabs.size,
            modifier = placement
        ) {
            tabs.forEachIndexed { index, tab ->
                LiquidBottomTab({ select(index) }) {
                    Icon(tab.icon, contentDescription = tab.label, tint = contentColor, modifier = Modifier.size(28f.dp))
                    if (style.tabLabels) {
                        BasicText(
                            tab.label,
                            style = TextStyle(contentColor, 12f.sp),
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    } else {
        FlatBottomBar(tabs, selectedIndex, select, placement, style.tabLabels)
    }
}

@Composable
private fun FlatBottomBar(
    tabs: List<GlassTab>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier,
    labels: Boolean
) {
    val cs = MaterialTheme.colorScheme
    val dark = isGlassDark()
    val shape = CircleShape
    BoxWithConstraints(
        modifier
            .fillMaxWidth()
            .height(64.dp)
            .then(barSurfaceModifier(shape, kyantBarContainer(), withLens = false))
            .border(0.75.dp, if (dark) BorderDark else BorderLight, shape)
    ) {
        val inner = 4.dp
        val tabWidth = (maxWidth - inner * 2) / tabs.size
        val x by animateDpAsState(
            inner + tabWidth * selectedIndex,
            spring(dampingRatio = 0.7f, stiffness = 500f),
            label = "flatTabIndicator"
        )
        Box(
            Modifier
                .offset(x = x)
                .width(tabWidth)
                .fillMaxHeight()
                .padding(vertical = 4.dp)
                .clip(shape)
                .background(cs.primary.copy(alpha = if (dark) 0.28f else 0.16f))
        )
        Row(Modifier.fillMaxSize().padding(horizontal = inner)) {
            tabs.forEachIndexed { index, tab ->
                val selected = index == selectedIndex
                val c = if (selected) cs.primary else if (dark) Color.White else Color.Black
                Column(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            role = Role.Tab
                        ) { onSelect(index) },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(tab.icon, tab.label, tint = c, modifier = Modifier.size(26.dp))
                    if (labels) {
                        BasicText(
                            tab.label,
                            style = TextStyle(c, 12.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium),
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

/* ------------------------------------------------------------------ */
/*  Sheets and dialogs: own windows, wallpaper as canvas backdrop       */
/* ------------------------------------------------------------------ */

@Composable
private fun windowPanelColor(): Color =
    if (isGlassDark()) Color(0xFF121212).copy(0.55f) else Color(0xFFFAFAFA).copy(0.72f)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GlassModalBottomSheet(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
    containerColor: Color = Color.Unspecified,
    content: @Composable ColumnScope.() -> Unit
) {
    val style = LocalGlassStyle.current
    val window = rememberWindowBackdrop()
    val dark = isGlassDark()
    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        modifier = modifier,
        shape = shape,
        containerColor = Color.Transparent,
        scrimColor = Color.Black.copy(alpha = 0.30f),
        tonalElevation = 0.dp,
        dragHandle = null
    ) {
        CompositionLocalProvider(
            LocalGlassBackdrop provides window,
            LocalBarBackdrop provides null,
            LocalGlassDepth provides 0,
            LocalGlassStyle provides style
        ) {
            GlassSurface(
                modifier = Modifier.fillMaxWidth(),
                shape = shape,
                color = windowPanelColor(),
                live = style.liveWindows
            ) {
                Column {
                    Box(
                        Modifier
                            .align(Alignment.CenterHorizontally)
                            .padding(top = 10.dp, bottom = 4.dp)
                            .size(width = 36.dp, height = 4.dp)
                            .clip(CircleShape)
                            .background((if (dark) Color.White else Color.Black).copy(alpha = 0.28f))
                    )
                    content()
                }
            }
        }
    }
}

@Composable
fun GlassAlertDialog(
    onDismissRequest: () -> Unit,
    confirmButton: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    dismissButton: @Composable (() -> Unit)? = null,
    icon: @Composable (() -> Unit)? = null,
    title: @Composable (() -> Unit)? = null,
    text: @Composable (() -> Unit)? = null,
    shape: Shape = glassRadius(40)
) {
    val style = LocalGlassStyle.current
    val window = rememberWindowBackdrop()
    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        CompositionLocalProvider(
            LocalGlassBackdrop provides window,
            LocalBarBackdrop provides null,
            LocalGlassDepth provides 0,
            LocalGlassStyle provides style
        ) {
            GlassSurface(
                modifier = modifier.padding(24.dp).widthIn(max = 560.dp),
                shape = shape,
                color = windowPanelColor(),
                live = style.liveWindows
            ) {
                Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (icon != null) Box(Modifier.align(Alignment.CenterHorizontally)) { icon() }
                    if (title != null) ProvideTextStyle(MaterialTheme.typography.headlineSmall) { title() }
                    if (text != null) ProvideTextStyle(MaterialTheme.typography.bodyMedium) { text() }
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        dismissButton?.invoke()
                        confirmButton()
                    }
                }
            }
        }
    }
}

@Composable
fun glassTextFieldColors(): TextFieldColors {
    val dark = isGlassDark()
    val cs = MaterialTheme.colorScheme
    val fill = Color.White.copy(alpha = if (dark) 0.08f else 0.40f)
    val line = if (dark) Color.White.copy(alpha = 0.28f) else Color(0xFF1B2A5A).copy(alpha = 0.22f)
    return OutlinedTextFieldDefaults.colors(
        focusedContainerColor = fill,
        unfocusedContainerColor = fill,
        disabledContainerColor = fill,
        focusedBorderColor = cs.primary,
        unfocusedBorderColor = line
    )
}
