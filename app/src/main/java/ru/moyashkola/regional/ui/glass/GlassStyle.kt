package ru.moyashkola.regional.ui.glass

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.RoundedCornerShape
import ru.moyashkola.regional.data.model.AppSettings
import ru.moyashkola.regional.data.model.GlassQuality
import ru.moyashkola.regional.data.model.HighlightKind
import ru.moyashkola.regional.data.model.WallpaperKind
import ru.moyashkola.regional.data.model.WallpaperPalette

/** Immutable snapshot of every visual knob; read through [LocalGlassStyle]. */
@Immutable
data class GlassStyle(
    val quality: GlassQuality = GlassQuality.BALANCED,
    val liveBars: Boolean = false,
    val haptics: Boolean = true,
    val accentArgb: Long = 0L,
    val wallpaperKind: WallpaperKind = WallpaperKind.AURORA,
    val wallpaperPalette: WallpaperPalette = WallpaperPalette.ACCENT,
    val wallpaperIntensity: Float = 0.55f,
    val wallpaperDots: Boolean = true,
    val wallpaperImagePath: String = "",
    val blur: Float = 1f,
    val refraction: Float = 1f,
    val opacity: Float = 1f,
    val saturation: Float = 1.5f,
    val highlight: HighlightKind = HighlightKind.PLAIN,
    val depth: Boolean = true,
    val chromatic: Boolean = false,
    val cornerScale: Float = 1f,
    val showTopBar: Boolean = true,
    val tabLabels: Boolean = true,
    val barOpacity: Float = 1f
) {
    /** Cards ("плашки") use a live lens shader (Максимум only). */
    val livePanels: Boolean get() = quality == GlassQuality.MAX

    /** Kyant buttons / toggles / sliders / tabs use their live shaders. */
    val liveControls: Boolean get() = quality == GlassQuality.MAX || quality == GlassQuality.BALANCED

    /** Dialogs and sheets are single large panels, so they are live above "Лёгкий". */
    val liveWindows: Boolean get() = quality == GlassQuality.MAX || quality == GlassQuality.BALANCED

    /** Bars refract the scrolling content (needs recording the content layer every frame). */
    val liveContentBars: Boolean get() = liveBars && liveControls

    /** Bars blur at least the wallpaper. */
    val blurBars: Boolean get() = quality != GlassQuality.OFF
}

fun AppSettings.toGlassStyle() = GlassStyle(
    quality = glassQuality,
    liveBars = refractContent,
    haptics = haptics,
    accentArgb = accentArgb,
    wallpaperKind = wallpaperKind,
    wallpaperPalette = wallpaperPalette,
    wallpaperIntensity = wallpaperIntensity,
    wallpaperDots = wallpaperDots,
    wallpaperImagePath = wallpaperImagePath,
    blur = glassBlur,
    refraction = glassRefraction,
    opacity = glassOpacity,
    saturation = glassSaturation,
    highlight = glassHighlight,
    depth = glassDepth,
    chromatic = glassChromatic,
    cornerScale = cornerScale,
    showTopBar = showTopBar,
    tabLabels = tabLabels,
    barOpacity = barOpacity
)

val LocalGlassStyle = compositionLocalOf { GlassStyle() }

/** Continuous rounded rectangle whose radius follows the "corner roundness" setting. */
@Composable
fun glassRadius(base: Int): Shape {
    val scale = LocalGlassStyle.current.cornerScale
    // Standard rounded corners: clipped by the GPU outline path, unlike a custom continuous path.
    return remember(base, scale) { RoundedCornerShape((base * scale).dp) }
}
