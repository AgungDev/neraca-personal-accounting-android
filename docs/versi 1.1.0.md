# Perbaiki versi 1.1.0

- [x] Aktifkan optimization di Gradle (`isMinifyEnabled = true`, `isShrinkResources = true`, `optimization { enable = true }`).
- [x] Tambahkan R8 keep rules di `app/proguard-rules.pro` dan `app/src/main/keepRules/rules.keep` untuk menyelesaikan error:
  1. `java.lang.IllegalAccessError: Class kotlin.sequences.d extended by class ... is inaccessible`
     - Solution: Keep `kotlin.sequences.**` dan `kotlin.jvm.internal.**`.
  2. Obfuscation & Font loading issue pada Compose (`androidx.compose.ui.text.font.d.a`)
     - Solution: Keep `androidx.compose.ui.text.font.**` dan `androidx.compose.runtime.**`.
