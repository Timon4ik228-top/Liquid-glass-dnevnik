package ru.moyashkola.regional.ui.glass

import android.os.Build
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.BasicText
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import androidx.compose.foundation.shape.RoundedCornerShape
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

/** Backdrop for floating bars: wallpaper + scrolling content. */
val LocalBarBackdrop = compositionLocalOf<Backdrop?> { null }

/** Nested glass is rendered as a light frosted fill (no extra backdrop pass). */
val LocalGlassDepth = compositionLocalOf { 0 }

/** Space reserved for the floating top / bottom bars; screens add it to their list padding. */
data class GlassInsets(val top: Dp = 0.dp, val bottom: Dp = 0.dp)

val LocalGlassInsets = compositionLocalOf { GlassInsets() }

@Composable
fun glassContentPadding(horizontal: Dp = 16.dp, extra: Dp = 12.dp): PaddingValues {
    val i = LocalGlassInsets.current
    return PaddingValues(
        start = horizontal,
        end = horizontal,
        top = i.top + extra,
        bottom = i.bottom + extra
    )
}

/* ------------------------------------------------------------------ */
/*  Wallpaper + scene                                                  */
/* ------------------------------------------------------------------ */

@Composable
fun GlassWallpaper(modifier: Modifier = Modifier) {
    val dark = isGlassDark()
    val cs = MaterialTheme.colorScheme
    val base = if (dark) listOf(Color(0xFF070B18), Color(0xFF0E1530)) else listOf(Color(0xFFF1F6FF), Color(0xFFE4ECFF))
    val a = if (dark) 0.55f else 0.55f
    val c1 = cs.primary
    val c2 = cs.secondary
    val c3 = cs.tertiary
    val dot = if (dark) Color.White.copy(alpha = 0.10f) else Color(0xFF1B2A5A).copy(alpha = 0.08f)

    Canvas(modifier.fillMaxSize()) {
        drawRect(Brush.verticalGradient(base))
        val w = size.width
        val h = size.height
        fun blob(color: Color, center: Offset, radius: Float) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(color.copy(alpha = a), color.copy(alpha = 0f)),
                    center = center,
                    radius = radius
                ),
                radius = radius,
                center = center
            )
        }
        blob(c1, Offset(w * 0.15f, h * 0.12f), w * 0.85f)
        blob(c2, Offset(w * 0.95f, h * 0.38f), w * 0.75f)
        blob(c3, Offset(w * 0.20f, h * 0.72f), w * 0.80f)
        blob(c1, Offset(w * 0.90f, h * 0.95f), w * 0.70f)

        // Fine dot lattice: gives the lens something to refract.
        val step = 22.dp.toPx()
        var y = step / 2
        while (y < h) {
            var x = step / 2
            while (x < w) {
                drawCircle(dot, radius = 1.4.dp.toPx(), center = Offset(x, y))
                x += step
            }
            y += step
        }
    }
}

@Composable
fun isGlassDark(): Boolean {
    // Luminance of the active surface colour tells us which theme mode is applied.
    return MaterialTheme.colorScheme.background.luminanceApprox() < 0.5f
}

private fun Color.luminanceApprox(): Float = 0.299f * red + 0.587f * green + 0.114f * blue

/**
 * Root container. [body] is recorded into a layer so that [overlay] bars can refract it,
 * while glass placed inside [body] refracts only the wallpaper.
 */
@Composable
fun GlassScene(
    modifier: Modifier = Modifier,
    overlay: @Composable BoxScope.() -> Unit = {},
    body: @Composable BoxScope.() -> Unit
) {
    val wallpaper = rememberLayerBackdrop()
    val content = rememberLayerBackdrop()
    val bars = rememberCombinedBackdrop(wallpaper, content)

    Box(modifier.fillMaxSize()) {
        GlassWallpaper(Modifier.fillMaxSize().layerBackdrop(wallpaper))
        CompositionLocalProvider(LocalGlassBackdrop provides wallpaper) {
            Box(Modifier.fillMaxSize().layerBackdrop(content)) { body() }
        }
        CompositionLocalProvider(LocalBarBackdrop provides bars, LocalGlassBackdrop provides null) {
            overlay()
        }
    }
}


/* ------------------------------------------------------------------ */
/*  Kyant0 style tokens (same values as the catalog demos)             */
/* ------------------------------------------------------------------ */

val KyantAccentLight = Color(0xFF0088FF)
val KyantAccentDark = Color(0xFF0091FF)

@Composable
fun kyantAccent(): Color = if (isGlassDark()) KyantAccentDark else KyantAccentLight

/** DialogContent panel container. */
@Composable
fun kyantPanelContainer(): Color =
    if (isGlassDark()) Color(0xFF121212).copy(0.4f) else Color(0xFFFAFAFA).copy(0.6f)

/** LiquidBottomTabs container. */
@Composable
fun kyantBarContainer(): Color =
    if (isGlassDark()) Color(0xFF121212).copy(0.4f) else Color(0xFFFAFAFA).copy(0.4f)

/** Solid colour a panel looks like — used as the backdrop of controls placed inside panels. */
@Composable
fun glassPanelBase(): Color =
    if (isGlassDark()) Color(0xFF1A2038) else Color(0xFFF4F7FF)

/**
 * Backdrop for controls (button / toggle / slider).
 * On the scene directly: the live wallpaper layer. Inside a panel or a dialog window:
 * a flat canvas backdrop, exactly like the repository's ToggleContent does inside a card.
 */
@Composable
private fun controlBackdrop(): Backdrop {
    val depth = LocalGlassDepth.current
    val live = LocalGlassBackdrop.current ?: LocalBarBackdrop.current
    val base = glassPanelBase()
    val flat = rememberCanvasBackdrop { drawRect(base) }
    return if (live != null && depth == 0) live else flat
}

/* ------------------------------------------------------------------ */
/*  GlassSurface — panel ("плашка"), drop-in replacement for Surface    */
/* ------------------------------------------------------------------ */

@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedRectangle(32.dp),
    color: Color = MaterialTheme.colorScheme.surfaceContainerLow,
    contentColor: Color = contentColorFor(color),
    tonalElevation: Dp = 0.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val depth = LocalGlassDepth.current
    val backdrop = LocalGlassBackdrop.current
    val dark = isGlassDark()

    val base: Modifier =
        if (backdrop != null && depth == 0 && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            // Same recipe as the repository's DialogContent panel.
            modifier
                .drawBackdrop(
                    backdrop = backdrop,
                    shape = { shape },
                    effects = {
                        colorControls(
                            brightness = if (dark) 0f else 0.2f,
                            saturation = 1.5f
                        )
                        blur(if (dark) 8f.dp.toPx() else 16f.dp.toPx())
                        val h = (24f.dp.toPx()).coerceAtMost(size.minDimension * 0.28f)
                        if (h > 1f) lens(h, h * 2f, depthEffect = true)
                    },
                    highlight = { Highlight.Plain },
                    onDrawSurface = { drawRect(color) }
                )
                .clip(shape)
        } else {
            val over = if (dark) Color(0xFF0E1530) else Color(0xFFEAF1FF)
            val fill = if (depth == 0 && backdrop != null) color.compositeOver(over) else color
            modifier.clip(shape).background(fill)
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
/*  Buttons — LiquidButton from the repository                          */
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
    LiquidButton(
        onClick = { if (enabled) onClick() },
        backdrop = controlBackdrop(),
        modifier = modifier.alpha(if (enabled) 1f else 0.45f),
        tint = tint,
        surfaceColor = surfaceColor
    ) {
        CompositionLocalProvider(LocalContentColor provides contentColor) {
            ProvideTextStyle(MaterialTheme.typography.labelLarge.copy(fontSize = 15f.sp)) {
                content()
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
    LiquidButton(
        onClick = onClick,
        backdrop = controlBackdrop(),
        modifier = modifier.size(48.dp),
        surfaceColor = Color.White.copy(0.3f)
    ) {
        Icon(
            icon,
            contentDescription,
            tint = if (dark) Color.White else Color.Black,
            modifier = Modifier.requiredSize(22.dp)
        )
    }
}

/* ------------------------------------------------------------------ */
/*  Toggle and slider — LiquidToggle / LiquidSlider                     */
/* ------------------------------------------------------------------ */

@Composable
fun GlassSwitch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier
) {
    LiquidToggle(
        selected = { checked },
        onSelect = { onCheckedChange?.invoke(it) },
        backdrop = controlBackdrop(),
        modifier = modifier
    )
}

@Composable
fun GlassSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    steps: Int = 0
) {
    LiquidSlider(
        value = { value },
        onValueChange = onValueChange,
        valueRange = valueRange,
        visibilityThreshold = (valueRange.endInclusive - valueRange.start) / 1000f,
        backdrop = controlBackdrop(),
        modifier = modifier
    )
}

/* ------------------------------------------------------------------ */
/*  Floating bars                                                      */
/* ------------------------------------------------------------------ */

val GlassTopBarHeight = 64.dp
val GlassBottomBarHeight = 84.dp

/** Top bar: same capsule recipe as the repository's LiquidBottomTabs container. */
@Composable
fun BoxScope.GlassTopBar(
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit
) {
    val backdrop = LocalBarBackdrop.current
    val container = kyantBarContainer()
    val shape = Capsule()
    val m = if (backdrop != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        Modifier.drawBackdrop(
            backdrop = backdrop,
            shape = { shape },
            effects = {
                vibrancy()
                blur(8f.dp.toPx())
                val h = (24f.dp.toPx()).coerceAtMost(size.minDimension * 0.45f)
                lens(h, h)
            },
            onDrawSurface = { drawRect(container) }
        )
    } else {
        Modifier.clip(shape).background(container.compositeOver(if (isGlassDark()) Color(0xFF0E1530) else Color(0xFFEAF1FF)))
    }

    Row(
        modifier
            .align(Alignment.TopCenter)
            .statusBarsPadding()
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .fillMaxWidth()
            .height(GlassTopBarHeight - 12.dp)
            .then(m)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        content = content
    )
}

data class GlassTab(val label: String, val icon: ImageVector)

/** Bottom bar: LiquidBottomTabs + LiquidBottomTab from the repository. */
@Composable
fun BoxScope.GlassBottomBar(
    tabs: List<GlassTab>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val barBackdrop = LocalBarBackdrop.current ?: controlBackdrop()
    val contentColor = if (isGlassDark()) Color.White else Color.Black

    LiquidBottomTabs(
        selectedTabIndex = { selectedIndex },
        onTabSelected = onSelect,
        backdrop = barBackdrop,
        tabsCount = tabs.size,
        modifier = modifier
            .align(Alignment.BottomCenter)
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        tabs.forEachIndexed { index, tab ->
            LiquidBottomTab({ onSelect(index) }) {
                Icon(
                    tab.icon,
                    contentDescription = tab.label,
                    tint = contentColor,
                    modifier = Modifier.size(28f.dp)
                )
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

/* ------------------------------------------------------------------ */
/*  Sheets and dialogs (separate windows → flat backdrop for controls)  */
/* ------------------------------------------------------------------ */

@Composable
private fun frostedWindowColor(): Color {
    val dark = isGlassDark()
    return if (dark) Color(0xFF151B30).copy(alpha = 0.94f) else Color(0xFFF4F7FF).copy(alpha = 0.95f)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GlassModalBottomSheet(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
    containerColor: Color = Color.Unspecified,
    content: @Composable ColumnScope.() -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        modifier = modifier,
        shape = shape,
        containerColor = frostedWindowColor(),
        scrimColor = Color.Black.copy(alpha = 0.30f),
        tonalElevation = 0.dp
    ) {
        CompositionLocalProvider(LocalGlassBackdrop provides null, LocalBarBackdrop provides null) {
            content()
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
    shape: Shape = RoundedRectangle(48.dp)
) {
    AlertDialog(
        onDismissRequest = onDismissRequest,
        confirmButton = {
            CompositionLocalProvider(LocalGlassBackdrop provides null, LocalBarBackdrop provides null) { confirmButton() }
        },
        modifier = modifier,
        dismissButton = dismissButton?.let { d ->
            { CompositionLocalProvider(LocalGlassBackdrop provides null, LocalBarBackdrop provides null) { d() } }
        },
        icon = icon,
        title = title,
        text = text?.let { t ->
            { CompositionLocalProvider(LocalGlassBackdrop provides null, LocalBarBackdrop provides null) { t() } }
        },
        shape = shape,
        containerColor = frostedWindowColor(),
        tonalElevation = 0.dp
    )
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
