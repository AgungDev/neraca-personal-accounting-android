# R8 Keep Rules for NERACA Release Build

# 1. Fix Kotlin Sequences access error (IllegalAccessError: kotlin.sequences.d extended by class ...)
-keep class kotlin.sequences.** { *; }
-keepclassmembers class kotlin.sequences.** { *; }
-keep class kotlin.jvm.internal.** { *; }
-keepclassmembers class kotlin.jvm.internal.** { *; }

# 2. Fix Jetpack Compose UI Text Font obfuscation issues (androidx.compose.ui.text.font.d.a)
-keep class androidx.compose.ui.text.font.** { *; }
-keepclassmembers class androidx.compose.ui.text.font.** { *; }
-keep class androidx.compose.runtime.** { *; }
-keepclassmembers class * {
    @androidx.compose.runtime.Composable *;
}

# 3. Kotlin Coroutines & Flow
-keep class kotlinx.coroutines.** { *; }
-keepclassmembers class kotlinx.coroutines.** { *; }

# 4. Kotlinx Serialization
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod
-keepclassmembers class * {
    *** Companion;
}
-keepclassmembers class * implements kotlinx.serialization.KSerializer {
    *** INSTANCE;
}
-keepclassmembers class * {
    @kotlinx.serialization.Serializable *;
}

# 5. Room Database
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class * { *; }
-keepclassmembers class * {
    @androidx.room.Dao *;
}

# 6. Preservation for Stack Traces
-keepattributes SourceFile,LineNumberTable
