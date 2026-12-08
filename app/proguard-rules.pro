# R8 & ProGuard Optimization Rules for NERACA

# 1. Kotlin & Annotations Metadata
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod

# 2. Room Database Entities for NERACA
-keep class com.ganz.neraca.data.local.entity.** { *; }

# 3. Stack Traces & Line Numbers for Release Debugging
-keepattributes SourceFile,LineNumberTable
