/*
 * Ported 1:1 from https://github.com/Kyant0/AndroidLiquidGlass (Apache License 2.0).
 * Only changes: package name, isSystemInDarkTheme() -> isGlassDark() (follows the in-app theme mode).
 */
package ru.moyashkola.regional.ui.glass.kyant

suspend fun awaitFrame() {
    kotlinx.coroutines.android.awaitFrame()
}
