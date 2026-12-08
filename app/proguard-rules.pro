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

# 6. NERACA App Models, Entities, Daos, and ViewModels
-keep class com.ganz.neraca.domain.model.** { *; }
-keep class com.ganz.neraca.data.local.entity.** { *; }
-keep class com.ganz.neraca.data.local.dao.** { *; }
-keep class com.ganz.neraca.feature.** { *; }
-keep class com.ganz.neraca.core.** { *; }

# 7. Hilt Dependency Injection Preservation
-keepattributes RuntimeVisibleAnnotations,RuntimeVisibleParameterAnnotations,AnnotationDefault
-keepclassmembers class * {
    @dagger.hilt.android.AndroidEntryPoint *;
    @dagger.hilt.android.HiltAndroidApp *;
    @dagger.hilt.android.lifecycle.HiltViewModel *;
    @javax.inject.Inject *;
}
-keep,allowobfuscation @dagger.hilt.android.lifecycle.HiltViewModel class * {
    <init>(...);
}

# 8. Preservation for Stack Traces & Debugging Info
-keepattributes SourceFile,LineNumberTable,Signature
