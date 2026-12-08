# Task: Optimize NERACA Android App Build Size

Lakukan audit dan optimasi ukuran aplikasi Android NERACA (Kotlin) agar menghasilkan APK/AAB yang lebih kecil tanpa mengubah perilaku maupun fitur aplikasi.

## 1. Audit Dependencies
- Identifikasi dependency yang tidak digunakan.
- Hapus library duplikat atau tidak diperlukan.
- Periksa dependency transitif yang memperbesar ukuran aplikasi.
- Pastikan versi library tetap kompatibel.

## 2. Optimize R8 and ProGuard
- Evaluasi konfigurasi R8.
- Aktifkan code shrinking dan resource shrinking untuk release jika aman.
- Periksa aturan ProGuard yang diperlukan oleh Kotlin, Serialization, Room, dan library lainnya.
- Jangan menambahkan aturan keep secara berlebihan.
- Jangan menggunakan konfigurasi yang berpotensi menyebabkan runtime crash.

## 3. Optimize Resources
- Identifikasi resource yang tidak digunakan.
- Optimalkan gambar dan drawable.
- Gunakan WebP untuk gambar raster jika sesuai.
- Hindari menyertakan resource yang tidak diperlukan.
- Periksa ukuran font dan asset aplikasi.

## 4. Optimize Build Configuration
- Periksa konfigurasi build.gradle.kts.
- Evaluasi konfigurasi ABI splits jika relevan.
- Pastikan konfigurasi release tidak menyertakan debug-only dependencies.
- Optimalkan packaging dan konfigurasi Android Gradle Plugin.

## 5. Preserve Application Stability

WAJIB mempertahankan:
- Kotlin dan Jetpack Compose.
- Room Database dan seluruh migrasi database.
- Fitur pencatatan keuangan.
- Pengelolaan aset dan kas.
- Jurnal penyesuaian dan jurnal penutup.
- Buku besar.
- Laporan akhir periode.
- Seluruh navigasi dan state aplikasi.

Jangan mengubah business logic, struktur database, maupun UI.

## 6. Testing and Verification
Setelah optimasi:
- Jalankan unit tests.
- Jalankan build release.
- Periksa dependency dan resource yang terhapus.
- Verifikasi aplikasi dapat dibuka dan seluruh fitur utama berjalan.
- Periksa logcat untuk mendeteksi runtime crash.

**Important:** Jangan melakukan perubahan destruktif. Audit terlebih dahulu, jelaskan rencana perubahan, lalu implementasikan optimasi yang aman. Jangan menonaktifkan fitur aplikasi demi mengecilkan ukuran file.