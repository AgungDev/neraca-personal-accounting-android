# NERACA — Personal Accounting

**Catat. Kelola. Evaluasi.**

NERACA adalah aplikasi pencatatan dan pengelolaan keuangan pribadi berbasis Android. Aplikasi ini membantu pengguna mencatat transaksi, mengelola aset dan kas, serta memahami kondisi keuangan melalui sistem akuntansi yang terstruktur.

## 1. Tujuan Aplikasi

Membangun aplikasi Android yang memungkinkan pengguna:

- Mencatat pemasukan dan pengeluaran.
- Mengelola kas dan aset pribadi.
- Membuat jurnal akuntansi secara terstruktur.
- Melihat buku besar dan laporan keuangan.
- Memantau kondisi keuangan melalui dashboard.
- Mengelola seluruh data secara lokal tanpa koneksi internet.

## 2. Ruang Lingkup

NERACA versi pertama berfokus pada aplikasi Android offline.

**Ketentuan utama:**
- Tidak membutuhkan akun atau proses login.
- Tidak membutuhkan koneksi internet.
- Data disimpan secara lokal pada perangkat.
- Tidak menggunakan backend atau API eksternal.
- Seluruh fitur utama dapat digunakan secara offline.

## 3. Teknologi

| Teknologi | Fungsi |
|---|---|
| Kotlin | Bahasa pemrograman |
| Android Studio | IDE pengembangan |
| Jetpack Compose | UI modern Android |
| Material 3 | Design system |
| Room | Database lokal |
| Kotlin Coroutines | Pemrosesan asynchronous |
| Kotlin Flow | Observasi perubahan data |
| ViewModel | Pengelolaan state UI |
| Navigation Compose | Navigasi aplikasi |
| Hilt | Dependency injection |
| DataStore | Penyimpanan preferensi |
| JUnit | Unit testing |

Gunakan versi dependency yang kompatibel dan stabil.

## 4. Arsitektur Aplikasi

Gunakan Clean Architecture secara pragmatis. Pisahkan tanggung jawab aplikasi tanpa membuat abstraksi yang tidak diperlukan.

```text
com.neraca.app
├── core
│   ├── common
│   ├── database
│   ├── designsystem
│   └── navigation
│
├── data
│   ├── local
│   │   ├── dao
│   │   ├── entity
│   │   └── database
│   └── repository
│
├── domain
│   ├── model
│   ├── repository
│   └── usecase
│
├── feature
│   ├── dashboard
│   ├── transaction
│   ├── account
│   ├── journal
│   ├── ledger
│   ├── report
│   └── settings
│
└── MainActivity.kt
```

Prinsip arsitektur:

- UI hanya menangani tampilan dan interaksi pengguna.
- ViewModel mengelola state dan memanggil Use Case.
- Domain berisi aturan bisnis akuntansi.
- Repository menjadi penghubung domain dengan sumber data.
- Room digunakan sebagai penyimpanan permanen lokal.
- Jangan menempatkan aturan akuntansi di dalam Composable.

## 5. Fitur Utama

### 5.1 Dashboard

Menampilkan ringkasan kondisi keuangan pengguna:

- Total aset.
- Total kewajiban.
- Total ekuitas.
- Pemasukan periode berjalan.
- Pengeluaran periode berjalan.
- Ringkasan transaksi terbaru.
- Grafik pemasukan dan pengeluaran.

Seluruh angka dashboard harus berasal dari data akuntansi yang valid.

### 5.2 Manajemen Transaksi

Pengguna dapat:

- Menambahkan transaksi.
- Mengubah transaksi yang belum diposting.
- Melihat detail transaksi.
- Menghapus transaksi yang belum diposting.
- Memilih tanggal dan kategori.
- Menentukan akun debit dan kredit.

Jenis transaksi:
- Pemasukan.
- Pengeluaran.
- Transfer antar akun.
- Penyesuaian.

### 5.3 Manajemen Akun

Menyediakan Chart of Accounts (COA) untuk mengelompokkan akun keuangan.

| Kode | Klasifikasi | Contoh |
|---|---|---|
| 1 | Aset | Kas, Bank, Piutang |
| 2 | Liabilitas | Utang |
| 3 | Ekuitas | Modal |
| 4 | Pendapatan | Gaji, Pendapatan Lain |
| 5 | Beban | Makan, Transportasi |

Pengguna dapat melihat daftar akun dan saldo berdasarkan jurnal yang sudah diposting.

### 5.4 Manajemen Kas dan Aset

Mengelola akun kas dan aset pribadi seperti:

- Uang tunai.
- Rekening bank.
- Dompet digital.
- Tabungan.
- Aset lainnya.

Saldo tidak boleh diubah secara manual tanpa transaksi atau jurnal yang mendasarinya.

### 5.5 Jurnal Akuntansi

Sediakan tiga jenis jurnal:

1. **Jurnal Umum** — mencatat transaksi keuangan.
2. **Jurnal Penyesuaian** — mencatat penyesuaian pada akhir periode.
3. **Jurnal Penutup** — menutup akun nominal pada akhir periode.

Setiap jurnal wajib memiliki:
- Nomor jurnal.
- Tanggal.
- Keterangan.
- Daftar baris debit dan kredit.
- Status posting.

### 5.6 Buku Besar

Menampilkan riwayat mutasi setiap akun berdasarkan jurnal yang telah diposting.

Informasi yang ditampilkan:
- Tanggal transaksi.
- Nomor jurnal.
- Keterangan.
- Debit.
- Kredit.
- Saldo berjalan.

### 5.7 Laporan Keuangan

Sediakan laporan berikut:

- Laporan Posisi Keuangan (Neraca).
- Laporan Laba Rugi.
- Laporan Arus Kas sederhana.
- Laporan Perubahan Ekuitas.
- Ringkasan pemasukan dan pengeluaran.

Pengguna dapat memilih periode laporan.

### 5.8 Pengaturan

Menyediakan pengaturan dasar:

- Nama pengguna.
- Mata uang.
- Tema aplikasi.
- Pengaturan periode akuntansi.
- Pengelolaan dan pencadangan data lokal.

## 6. Prinsip Akuntansi

Bagian ini merupakan inti aplikasi dan harus diterapkan secara konsisten.

### Double-Entry Bookkeeping

Setiap jurnal harus memenuhi persamaan:

**Total Debit = Total Kredit**

Jurnal yang tidak seimbang tidak boleh diposting.

### Normal Balance

| Klasifikasi | Saldo Normal |
|---|---|
| Aset | Debit |
| Beban | Debit |
| Liabilitas | Kredit |
| Ekuitas | Kredit |
| Pendapatan | Kredit |

### Journal sebagai Single Source of Truth

Jurnal yang sudah diposting menjadi sumber utama perhitungan keuangan.

- Saldo akun dihitung berdasarkan jurnal.
- Buku besar berasal dari jurnal.
- Laporan keuangan berasal dari jurnal.
- Dashboard berasal dari agregasi data akuntansi.

Jangan menyimpan saldo yang dapat diedit secara terpisah sehingga menghasilkan perbedaan antara saldo akun dan jurnal.

### Posting dan Koreksi

- Jurnal yang sudah diposting tidak boleh diubah sembarangan.
- Koreksi dilakukan melalui jurnal pembalik atau jurnal koreksi.
- Jurnal yang belum diposting boleh diedit atau dihapus.
- Periode akuntansi yang sudah ditutup tidak menerima transaksi baru tanpa proses pembukaan kembali.

## 7. Database

Gunakan Room Database dengan struktur awal berikut:

| Tabel | Fungsi |
|---|---|
| accounts | Daftar akun / COA |
| transactions | Data transaksi pengguna |
| journal_entries | Header jurnal |
| journal_lines | Detail debit dan kredit |
| accounting_periods | Periode akuntansi |
| categories | Kategori transaksi |
| app_settings | Preferensi aplikasi |

Relasi utama:

```text
accounts
   │
   └── journal_lines
           │
           └── journal_entries

transactions
   │
   └── journal_entries

accounting_periods
   │
   └── journal_entries
```

Ketentuan database:

- Gunakan primary key yang konsisten.
- Gunakan foreign key untuk menjaga integritas relasi.
- Gunakan database migration ketika mengubah schema.
- Gunakan transaksi database untuk proses posting jurnal.
- Hindari menyimpan nominal uang menggunakan Float atau Double.
- Gunakan Long untuk nilai uang dalam satuan terkecil atau representasi decimal yang aman dan konsisten.
- Gunakan UUID atau ID unik untuk setiap entitas.

## 8. UI/UX

Gunakan desain modern, minimalis, profesional, dan mudah dipahami.

Prinsip desain:

- Material 3.
- Navigasi sederhana.
- Dashboard informatif.
- Form transaksi yang mudah digunakan.
- Konsistensi warna dan tipografi.
- Mendukung tema terang dan gelap.
- Tampilan responsif terhadap ukuran layar.
- Memiliki loading, empty state, dan error state yang jelas.

Prioritaskan pengalaman pengguna daripada dekorasi yang berlebihan.

## 9. Keamanan dan Privasi

- Semua data keuangan disimpan secara lokal.
- Jangan mengirimkan data pengguna ke layanan eksternal.
- Jangan menyimpan informasi sensitif dalam log.
- Validasi seluruh input transaksi.
- Sediakan mekanisme backup dan restore data.
- Pastikan pengguna mendapat peringatan sebelum menghapus data penting.

## 10. Testing

Lakukan pengujian pada:

- Perhitungan debit dan kredit.
- Validasi jurnal seimbang.
- Perhitungan saldo akun.
- Posting dan koreksi jurnal.
- Perhitungan laporan keuangan.
- Repository dan database.
- Navigasi dan state UI.

Aturan akuntansi wajib memiliki unit test.

## 11. Roadmap Pengembangan

### Tahap 1 — Foundation
- Inisialisasi project Android.
- Konfigurasi Kotlin dan Jetpack Compose.
- Setup Material 3.
- Setup Room Database.
- Setup Navigation Compose.
- Setup dependency injection.
- Membuat struktur package.

### Tahap 2 — Core Accounting
- Implementasi Chart of Accounts.
- Implementasi transaksi.
- Implementasi jurnal umum.
- Implementasi posting jurnal.
- Implementasi buku besar.

### Tahap 3 — Financial Management
- Manajemen kas dan aset.
- Jurnal penyesuaian.
- Jurnal penutup.
- Periode akuntansi.

### Tahap 4 — Dashboard dan Reporting
- Dashboard keuangan.
- Laporan posisi keuangan.
- Laporan laba rugi.
- Laporan arus kas.
- Laporan perubahan ekuitas.

### Tahap 5 — Quality dan Release
- Pengujian keseluruhan.
- Perbaikan bug.
- Optimasi performa.
- Backup dan restore.
- Persiapan ikon dan screenshot.
- Persiapan publikasi Google Play.

## 12. Development Guidelines

Ketika mengembangkan NERACA:

1. Baca README ini sebelum membuat atau mengubah fitur.
2. Gunakan Kotlin dan Jetpack Compose.
3. Ikuti struktur package yang telah ditentukan.
4. Pisahkan UI, domain, dan data.
5. Gunakan Room sebagai database lokal.
6. Terapkan prinsip double-entry bookkeeping.
7. Pastikan setiap jurnal yang diposting seimbang.
8. Jangan menghitung laporan dari data transaksi mentah jika jurnal sudah tersedia.
9. Hindari duplikasi business logic.
10. Buat unit test untuk setiap aturan akuntansi penting.
11. Jangan menambahkan dependency tanpa alasan yang jelas.
12. Pastikan project dapat di-build setelah setiap tahap pengembangan.

## 13. Definition of Done

Sebuah fitur dianggap selesai apabila:

- Berfungsi sesuai kebutuhan.
- Data tersimpan secara lokal dengan benar.
- Validasi input berjalan.
- Tidak merusak fitur lain.
- Memiliki loading, empty, dan error state jika diperlukan.
- Memiliki test untuk business logic penting.
- Project berhasil di-build.

---

**NERACA — Personal Accounting**

*Catat. Kelola. Evaluasi.*