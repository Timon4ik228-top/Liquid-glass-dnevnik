# --- Gson reads/writes these classes reflectively (settings, session, achievements) ---
-keepattributes Signature, *Annotation*, InnerClasses, EnclosingMethod
-keep class ru.moyashkola.regional.data.model.** { *; }
-keepclassmembers class ru.moyashkola.regional.data.model.** { *; }
-keep class ru.moyashkola.regional.data.api.** { *; }
-keep class com.google.gson.reflect.TypeToken { *; }
-keep class * extends com.google.gson.reflect.TypeToken

# --- OkHttp / Okio optional platform classes ---
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**

# --- WebView JS bridge safety ---
-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}

# Never fail the build on optional / platform-only references.
-ignorewarnings
