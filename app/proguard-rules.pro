# Keep Hilt generated classes
-keep class dagger.hilt.** { *; }
-keep class * extends dagger.hilt.android.HiltAndroidApp { *; }

# Keep Rust JNI bridge
-keep class com.minimalist.launcher.nativecore.** { *; }

# Keep Room entities and DAOs
-keep class com.minimalist.launcher.data.** { *; }

# Keep serialization
-keep class kotlinx.serialization.** { *; }
-keepclassmembers class * {
    @kotlinx.serialization.Serializable *;
}

# Keep Compose
-keep class androidx.compose.** { *; }
-keep class androidx.lifecycle.** { *; }

# Keep Coil
-keep class coil.** { *; }

# Keep Accompanist
-keep class com.google.accompanist.** { *; }

# Keep WorkManager
-keep class androidx.work.** { *; }

# Don't warn about missing classes
-dontwarn kotlinx.coroutines.**
-dontwarn kotlinx.serialization.**
-dontwarn coil.**