package ru.moyashkola.regional.ui.glass

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import android.os.Build
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.LayerBackdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberCombinedBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy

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
    val dark = isSystemInDarkThemeOrScheme()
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
private fun isSystemInDarkThemeOrScheme(): Boolean {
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
/*  Core glass modifier                                                */
/* ------------------------------------------------------------------ */

private fun glassBorder(dark: Boolean) = Brush.linearGradient(
    colors = if (dark) listOf(Color.White.copy(0.35f), Color.White.copy(0.06f), Color.White.copy(0.16f))
    else listOf(Color.White.copy(0.95f), Color.White.copy(0.25f), Color.White.copy(0.6f))
)

@Composable
fun Modifier.liquidGlass(
    backdrop: Backdrop,
    shape: Shape,
    surface: Color = Color.Unspecified,
    blurRadius: Dp = 6.dp,
    useLens: Boolean = true,
    lensHeight: Dp = 12.dp,
    lensAmount: Dp = 22.dp
): Modifier = if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
    // No RenderEffect below Android 12: frosted fill over a wallpaper-coloured base.
    val base = if (isSystemInDarkThemeOrScheme()) Color(0xFF0E1530) else Color(0xFFEAF1FF)
    this.clip(shape).background(
        (if (surface == Color.Unspecified) Color.Transparent else surface).compositeOver(base)
    )
} else this
    .drawBackdrop(
        backdrop = backdrop,
        shape = { shape },
        effects = {
            vibrancy()
            blur(blurRadius.toPx())
            if (useLens) {
                val maxH = size.minDimension * 0.28f
                val h = lensHeight.toPx().coerceAtMost(maxH)
                val amt = lensAmount.toPx().coerceAtMost(maxH * 2f)
                if (h > 1f && amt > 1f) lens(h, amt)
            }
        },
        onDrawSurface = {
            if (surface != Color.Unspecified) drawRect(surface)
        }
    )
    .clip(shape)

/* ------------------------------------------------------------------ */
/*  GlassSurface — drop-in replacement for Material Surface            */
/* ------------------------------------------------------------------ */

@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(24.dp),
    color: Color = MaterialTheme.colorScheme.surfaceContainerLow,
    contentColor: Color = contentColorFor(color),
    tonalElevation: Dp = 0.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val depth = LocalGlassDepth.current
    val backdrop = LocalGlassBackdrop.current
    val dark = isSystemInDarkThemeOrScheme()

    val base: Modifier =
        if (backdrop != null && depth == 0) {
            modifier.liquidGlass(backdrop, shape, surface = color)
        } else {
            modifier.clip(shape).background(color)
        }

    val withBorder = if (depth == 0) base.border(0.75.dp, glassBorder(dark), shape) else base
    val clickMod = if (onClick != null) {
        Modifier.clickable(role = Role.Button, onClick = onClick)
    } else Modifier

    CompositionLocalProvider(
        LocalContentColor provides contentColor,
        LocalGlassDepth provides depth + 1
    ) {
        Box(withBorder.then(clickMod), propagateMinConstraints = true) { content() }
    }
}

/* ------------------------------------------------------------------ */
/*  Buttons                                                            */
/* ------------------------------------------------------------------ */

@Composable
private fun GlassButtonImpl(
    onClick: () -> Unit,
    modifier: Modifier,
    enabled: Boolean,
    shape: Shape,
    container: Color,
    content: Color,
    contentPadding: PaddingValues,
    row: @Composable RowScope.() -> Unit
) {
    val backdrop = LocalGlassBackdrop.current ?: LocalBarBackdrop.current
    val depth = LocalGlassDepth.current
    val dark = isSystemInDarkThemeOrScheme()
    val alpha = if (enabled) 1f else 0.45f

    val base = if (backdrop != null && depth == 0) {
        Modifier.liquidGlass(backdrop, shape, surface = container, blurRadius = 4.dp, lensHeight = 8.dp, lensAmount = 14.dp)
    } else {
        Modifier.clip(shape).background(container)
    }

    CompositionLocalProvider(LocalContentColor provides content) {
        Row(
            modifier = modifier
                .heightIn(min = 44.dp)
                .then(base)
                .border(0.75.dp, glassBorder(dark), shape)
                .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
                .padding(contentPadding),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ProvideTextStyle(MaterialTheme.typography.labelLarge) {
                CompositionLocalProvider(LocalContentColor provides content.copy(alpha = content.alpha * alpha)) {
                    row()
                }
            }
        }
    }
}

private val ButtonPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp)

/** Accent (primary) glass button — replaces Material [Button]. */
@Composable
fun GlassPrimaryButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = CircleShape,
    colors: ButtonColors? = null,
    contentPadding: PaddingValues = ButtonPadding,
    content: @Composable RowScope.() -> Unit
) {
    val cs = MaterialTheme.colorScheme
    GlassButtonImpl(
        onClick, modifier, enabled, shape,
        container = colors?.containerColor?.takeIf { it != Color.Unspecified }?.copy(alpha = 0.82f) ?: cs.primary.copy(alpha = 0.78f),
        content = colors?.contentColor?.takeIf { it != Color.Unspecified } ?: cs.onPrimary,
        contentPadding = contentPadding,
        row = content
    )
}

/** Neutral / tonal glass button — replaces [FilledTonalButton]. */
@Composable
fun GlassTonalButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = CircleShape,
    colors: ButtonColors? = null,
    contentPadding: PaddingValues = ButtonPadding,
    content: @Composable RowScope.() -> Unit
) {
    val cs = MaterialTheme.colorScheme
    GlassButtonImpl(
        onClick, modifier, enabled, shape,
        container = colors?.containerColor?.takeIf { it != Color.Unspecified } ?: Color.White.copy(alpha = if (isSystemInDarkThemeOrScheme()) 0.14f else 0.45f),
        content = colors?.contentColor?.takeIf { it != Color.Unspecified } ?: cs.onSurface,
        contentPadding = contentPadding,
        row = content
    )
}

/** Outlined glass button — replaces [OutlinedButton]. */
@Composable
fun GlassOutlinedButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = CircleShape,
    colors: ButtonColors? = null,
    contentPadding: PaddingValues = ButtonPadding,
    content: @Composable RowScope.() -> Unit
) {
    val cs = MaterialTheme.colorScheme
    GlassButtonImpl(
        onClick, modifier, enabled, shape,
        container = Color.Transparent,
        content = colors?.contentColor?.takeIf { it != Color.Unspecified } ?: cs.primary,
        contentPadding = contentPadding,
        row = content
    )
}

@Composable
fun GlassIconButton(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val backdrop = LocalBarBackdrop.current ?: LocalGlassBackdrop.current
    val dark = isSystemInDarkThemeOrScheme()
    val tint = Color.White.copy(alpha = if (dark) 0.10f else 0.35f)
    val m = if (backdrop != null) {
        Modifier.liquidGlass(backdrop, CircleShape, surface = tint, blurRadius = 3.dp, lensHeight = 8.dp, lensAmount = 14.dp)
    } else Modifier.clip(CircleShape).background(tint)
    Box(
        modifier
            .size(44.dp)
            .then(m)
            .border(0.75.dp, glassBorder(dark), CircleShape)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription, tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(22.dp))
    }
}

/* ------------------------------------------------------------------ */
/*  Floating bars                                                      */
/* ------------------------------------------------------------------ */

val GlassTopBarHeight = 64.dp
val GlassBottomBarHeight = 72.dp

@Composable
fun BoxScope.GlassTopBar(
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit
) {
    val backdrop = LocalBarBackdrop.current
    val dark = isSystemInDarkThemeOrScheme()
    val shape = RoundedCornerShape(32.dp)
    val tint = (if (dark) Color(0xFF0E1530) else Color.White).copy(alpha = if (dark) 0.30f else 0.34f)
    val m = if (backdrop != null) {
        Modifier.liquidGlass(backdrop, shape, surface = tint, blurRadius = 10.dp, lensHeight = 14.dp, lensAmount = 26.dp)
    } else Modifier.clip(shape).background(tint)

    Row(
        modifier
            .align(Alignment.TopCenter)
            .statusBarsPadding()
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .fillMaxWidth()
            .height(GlassTopBarHeight - 12.dp)
            .then(m)
            .border(0.75.dp, glassBorder(dark), shape)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        content = content
    )
}

data class GlassTab(val label: String, val icon: ImageVector)

@Composable
fun BoxScope.GlassBottomBar(
    tabs: List<GlassTab>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val barBackdrop = LocalBarBackdrop.current
    val dark = isSystemInDarkThemeOrScheme()
    val cs = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(36.dp)
    val tint = (if (dark) Color(0xFF0E1530) else Color.White).copy(alpha = if (dark) 0.34f else 0.40f)
    val tabsBackdrop: LayerBackdrop = rememberLayerBackdrop()

    BoxWithConstraints(
        modifier
            .align(Alignment.BottomCenter)
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 8.dp)
            .fillMaxWidth()
            .height(GlassBottomBarHeight - 16.dp)
    ) {
        val inner = 4.dp
        val tabWidth = (maxWidth - inner * 2) / tabs.size
        val indicatorX by animateDpAsState(
            targetValue = inner + tabWidth * selectedIndex,
            animationSpec = spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessMediumLow),
            label = "glassTabIndicator"
        )

        // Bar body
        Box(
            Modifier
                .matchParentSize()
                .then(
                    if (barBackdrop != null)
                        Modifier.liquidGlass(barBackdrop, shape, surface = tint, blurRadius = 12.dp, lensHeight = 16.dp, lensAmount = 30.dp)
                    else Modifier.clip(shape).background(tint)
                )
                .border(0.75.dp, glassBorder(dark), shape)
        )

        // Tabs recorded into their own layer so that the droplet can magnify them.
        Row(
            Modifier
                .matchParentSize()
                .padding(horizontal = inner)
                .layerBackdrop(tabsBackdrop),
            verticalAlignment = Alignment.CenterVertically
        ) {
            tabs.forEachIndexed { index, tab ->
                val selected = index == selectedIndex
                Column(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(28.dp))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            role = Role.Tab
                        ) { onSelect(index) },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    val c = if (selected) cs.primary else cs.onSurfaceVariant
                    Icon(tab.icon, contentDescription = tab.label, tint = c, modifier = Modifier.size(22.dp))
                    Text(
                        tab.label,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = c,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Liquid droplet over the selected tab
        val dropShape = RoundedCornerShape(30.dp)
        val dropTint = cs.primary.copy(alpha = if (dark) 0.22f else 0.14f)
        val dropModifier = Modifier
            .offset(x = indicatorX)
            .width(tabWidth)
            .fillMaxHeight()
            .padding(vertical = 3.dp)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Box(
                dropModifier.drawBackdrop(
                    backdrop = tabsBackdrop,
                    shape = { dropShape },
                    shadow = null,
                    effects = {
                        val h = (size.minDimension * 0.32f)
                        lens(h, h * 1.6f)
                    },
                    onDrawSurface = { drawRect(dropTint) }
                )
            )
        } else {
            Box(dropModifier.clip(dropShape).background(dropTint))
        }
    }
}

/* ------------------------------------------------------------------ */
/*  Sheets and dialogs (separate windows → no live backdrop)           */
/* ------------------------------------------------------------------ */

@Composable
private fun frostedWindowColor(): Color {
    val dark = isSystemInDarkThemeOrScheme()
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
    shape: Shape = RoundedCornerShape(32.dp)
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
    val dark = isSystemInDarkThemeOrScheme()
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
