plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "ru.moyashkola.regional"
    // The backdrop library is compiled against Android 17 QPR2 (API 37.2), so consumers need the same.
    compileSdk {
        version = release(37) {
            minorApiLevel = 2
        }
    }

    defaultConfig {
        applicationId = "ru.moyashkola.regional"
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "2.0.0-liquid-glass"

        vectorDrawables {
            useSupportLibrary = true
        }
    }

    buildTypes {
        release {
            // R8 + resource shrinking: the debug build runs Compose without optimisation and is
            // several times slower, so the APK to use day-to-day is the release one.
            // -PnoR8=true is the CI fallback: same release build, just without code shrinking.
            val noR8 = providers.gradleProperty("noR8").isPresent
            isMinifyEnabled = !noR8
            isShrinkResources = !noR8
            // Signed with the debug key so the APK installs without a keystore.
            signingConfig = signingConfigs.getByName("debug")
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
        debug {
            applicationIdSuffix = ".debug"
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    lint {
        // Lint is not needed to produce the APK and its release checks only slow the build / can abort it.
        checkReleaseBuilds = false
        abortOnError = false
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

dependencies {
    // Latest stable BOM: the backdrop library needs a recent Compose runtime.
    // After the first green build you can pin this to the exact resolved version.
    implementation(platform("androidx.compose:compose-bom:+"))
    implementation("androidx.core:core-ktx:1.19.1")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("androidx.activity:activity-compose:1.13.0")

    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.animation:animation")

    // Liquid Glass (backdrop blur, lens refraction, highlights) — https://github.com/Kyant0/AndroidLiquidGlass
    // Installs the Compose baseline profiles shipped inside the libraries -> faster first frames.
    implementation("androidx.profileinstaller:profileinstaller:1.4.1")
    implementation("io.github.kyant0:backdrop:2.0.2")
    implementation("io.github.kyant0:shapes:1.2.1")

    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")

    // Networking & JSON for real regional MySchool API + Gosuslugi session
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation("com.google.code.gson:gson:2.11.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")

    // WebKit for Gosuslugi ESIA auth & Regional Web Portal
    implementation("androidx.webkit:webkit:1.12.1")

    debugImplementation("androidx.compose.ui:ui-tooling")
}
