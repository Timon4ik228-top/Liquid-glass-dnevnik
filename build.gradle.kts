plugins {
    // AGP 9 ships built-in Kotlin, so org.jetbrains.kotlin.android is no longer applied.
    // Versions match Kyant0/AndroidLiquidGlass (backdrop 2.0.2), which is built with Kotlin 2.4.x.
    id("com.android.application") version "9.5.3" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.4.21" apply false
}
