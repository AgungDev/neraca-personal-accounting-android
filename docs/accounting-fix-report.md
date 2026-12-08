# LAPORAN PERBAIKAN LOGIKA AKUNTANSI DAN TUTORIAL - NERACA ANDROID

## 1. Ringkasan Temuan Audit

Audit awal menemukan beberapa poin yang memerlukan perbaikan pada aplikasi NERACA:
- **Konflik Kode Akun Tutorial**: Tutorial sebelumnya meminta pengguna membuat akun kode `202` (`Utang Kredit Motor`), padahal kode `202` sudah digunakan oleh akun seed default `Pinjaman & Cicilan`. Karena tabel `accounts` menggunakan constraint `UNIQUE(code)`, pembuatan akun baru dengan kode 202 gagal.
- **Klasifikasi Arus Kas Belum Memadai**: Fungsi `buildCashFlowStatement()` sebelumnya hanya mengelompokkan penerimaan dan pengeluaran kas secara umum berdasarkan nama akun tanpa pemisahan ke dalam kategori **Aktivitas Operasional**, **Aktivitas Investasi**, dan **Aktivitas Pendanaan**.
- **Perhitungan Saldo Awal Buku Besar (Opening Balance)**: Buku besar belum menghitung mutasi sebelum periode laporan sebagai saldo awal terpisah berdasarkan saldo normal akun (`DEBIT` vs `KREDIT`).
- **Penyusutan Aset Tetap**: Belum terdapat perhitungan penyusutan garis lurus (*straight-line depreciation*) dan pembuatan jurnal penyesuaian penyusutan aset tetap yang tepat yang memotong nilai aset melalui akun kontra (`Akumulasi Penyusutan`).
- **Idempotensi Penutupan Periode & Pembukaan Kembali**: Belum ada pencegahan jurnal penutup ganda untuk periode yang sama dan mekanisme pembukaan kembali periode (*period reopening*) dengan jejak audit (*audit trail*).

---

## 2. Daftar File yang Diubah

1. `app/src/main/java/com/ganz/neraca/core/designsystem/InteractiveTutorialDialog.kt`
2. `app/src/main/java/com/ganz/neraca/core/designsystem/NewUserTutorialCard.kt`
3. `app/src/main/java/com/ganz/neraca/feature/journal/JournalViewModel.kt`
4. `app/src/main/java/com/ganz/neraca/domain/model/FinancialReportModels.kt`
5. `app/src/main/java/com/ganz/neraca/domain/model/AccountingModels.kt`
6. `app/src/main/java/com/ganz/neraca/domain/model/AccountingEnums.kt`
7. `app/src/main/java/com/ganz/neraca/domain/usecase/AccountingEngine.kt`
8. `app/src/main/java/com/ganz/neraca/domain/usecase/AccountingUseCases.kt`
9. `app/src/main/java/com/ganz/neraca/feature/report/ReportScreen.kt`
10. `app/src/test/java/com/ganz/neraca/AccountingEngineTest.kt`
11. `docs/accounting-fix-report.md`

---

## 3. Masalah Sebelum Perbaikan vs Perbaikan yang Dilakukan

### A. Tutorial Pembuatan Akun
- **Sebelum**: Tutorial mengarahkan pembuat akun kode `202 Utang Kredit Motor`, menyebabkan error duplikasi index SQLite.
- **Perbaikan**: Akun default `202 Pinjaman & Cicilan` dipertahankan sepenuhnya tanpa diubah. Tutorial kini mengarahkan pengguna membuat secara manual:
  - Kode `203` • `Utang Kredit Motor` (Liabilitas)
  - Kode `509` • `Beban Bunga Kredit` (Beban)

### B. Tutorial Transaksi Gaji
- **Sebelum**: Tutorial kurang memperlihatkan posisi Debit & Kredit secara eksplisit.
- **Perbaikan**: Menampilkan jurnal gaji secara jelas: Debit `102 Rekening Bank` Rp12.000.000, Kredit `401 Pendapatan Gaji` Rp12.000.000, dengan penjelasan bahwa penerimaan uang dari gaji merupakan pendapatan bersih.

### C. Pembelian Aset Kredit & Pembayaran Cicilan
- **Sebelum**: Jurnal prefilled tidak menangani pemisahan pokok dan bunga secara presisi saat akun spesifik belum/sudah dibuat.
- **Perbaikan**:
  - Simulasi Kasus A (DP & Motor): Debit `106 Aset/Motor` Rp30.000.000, Kredit `102 Bank` Rp1.500.000 (DP), Kredit `203 Utang Kredit Motor` Rp28.500.000.
  - Simulasi Kasus B (Cicilan): Debit `203 Utang Kredit Motor` Rp791.667 (Angsuran Pokok), Debit `509 Beban Bunga Kredit` Rp358.333 (Bunga), Kredit `102 Bank` Rp1.150.000.
  - Ditambahkan label simulasi bahwa perhitungan bunga aktual mengikuti kontrak pembiayaan.

### D. Klasifikasi Laporan Arus Kas
- **Sebelum**: Belum ada klasifikasi standar PSAK / IFRS untuk arus kas.
- **Perbaikan**: Diklasifikasikan secara presisi berdasarkan `AccountType` dan `AccountSubType`:
  - **Aktivitas Operasional**: Pendapatan, beban operasional, piutang, dan utang lancar operasional.
  - **Aktivitas Investasi**: Transaksi aset tetap/non-likuid (`AccountSubType.OTHER_ASSET`).
  - **Aktivitas Pendanaan**: Pinjaman/liabilitas jangka panjang (`AccountSubType.LONG_TERM_LIABILITY`), modal pemilik, dan penarikan pribadi (prive).
  - **Transfer Internal**: Transfer antar-rekening milik sendiri (`CASH`, `BANK`, `EWALLET`, `SAVINGS`) memiliki selisih kas bersih 0 dan dikeluarkan dari arus kas masuk/keluar konsolidasi.

### E. Perhitungan Saldo Awal & Buku Besar
- **Sebelum**: Saldo buku besar berjalan tidak memperhitungkan saldo awal periode sebelum tanggal laporan.
- **Perbaikan**: `buildLedgerRows()` kini menghitung saldo awal dari mutasi sebelum `startDate` berdasarkan saldo normal akun:
  - Saldo Normal DEBIT: `Closing = Opening + Debit - Credit`
  - Saldo Normal KREDIT: `Closing = Opening + Credit - Debit`
  - Menampilkan baris `SALDO-AWAL` pada awal periode.

### F. Penyusutan Aset Tetap
- **Sebelum**: Belum tersedia metode penyusutan aset tetap di engine.
- **Perbaikan**: Diimplementasikan model `FixedAssetDepreciation` dan fungsi `calculateAnnualDepreciation` serta `buildDepreciationJournal` menggunakan metode garis lurus:
  - $\text{Penyusutan Tahunan} = \frac{\text{Harga Perolehan} - \text{Nilai Residu}}{\text{Umur Manfaat (Tahun)}}$
  - Jurnal penyesuaian: Debit `Beban Penyusutan`, Kredit `Akumulasi Penyusutan` (Akun kontra-aset).
  - Mencegah akumulasi penyusutan melebihi `(Harga Perolehan - Nilai Residu)`.

### G. Idempotensi Penutupan & Pembukaan Kembali Periode
- **Sebelum**: Memungkinkan pembuatan jurnal penutup ganda pada periode yang sama.
- **Perbaikan**:
  - `buildClosingJournal()` memvalidasi keberadaan jurnal penutup aktif. Jika sudah ada, mengembalikan error `IllegalStateException`.
  - Diimplementasikan `ReopenPeriodUseCase` yang membalikkan jurnal penutup secara aman dengan pembuat jurnal pembalik (*reversing entry*) untuk menjaga *audit trail*.

---

## 4. Dasar Akuntansi Setiap Perbaikan

1. **Persamaan Dasar Akuntansi**: $\text{Aset} = \text{Liabilitas} + \text{Ekuitas}$ selalu terjaga seimbang di setiap transaksi dan Laporan Posisi Keuangan.
2. **Prinsip Keseimbangan Jurnal**: Total Debit = Total Kredit di setiap entri jurnal.
3. **Pemisahan Pokok dan Bunga**: Pembayaran angsuran utang memisahkan pelunasan pokok (mengurangi liabilitas) dan pembayaran bunga (beban periode berjalan).
4. **Penyusutan Aset Tetap**: Beban penyusutan dialokasikan secara proporsional selama umur manfaat dan dikreditkan ke Akumulasi Penyusutan (kontra-aset) tanpa mengubah harga perolehan historis aset.
5. **Klasifikasi Arus Kas (PSAK 2 / IAS 7)**:
   - Operasional: Aktivitas penghasil utama pendapatan & beban.
   - Investasi: Perolehan dan pelepasan aset jangka panjang.
   - Pendanaan: Aktivitas yang mengakibatkan perubahan jumlah serta komposisi modal dan pinjaman.
   - Transfer kas internal tidak mengubah jumlah total kas dan setara kas.

---

## 5. Test Cases & Hasil Pengujian Aktual

Dijalankan 18 pengujian unit dalam `AccountingEngineTest.kt` melalui Gradle:

| No | Nama Test Case | Status |
|----|----------------|--------|
| 1 | `test1_salaryTransaction` | **PASS** |
| 2 | `test2_expenseTransaction` | **PASS** |
| 3 | `test3_interAccountTransfer` | **PASS** |
| 4 | `test4_loanReceived` | **PASS** |
| 5 | `test5_loanPrincipalRepayment` | **PASS** |
| 6 | `test6_interestPayment` | **PASS** |
| 7 | `test7_fixedAssetAcquisition` | **PASS** |
| 8 | `test8_assetDepreciation` | **PASS** |
| 9 | `test9_ownerContribution` | **PASS** |
| 10 | `test10_personalWithdrawal` | **PASS** |
| 11 | `test11_openingBalanceCalculation` | **PASS** |
| 12 | `test12_ledgerCalculationWithRunningBalance` | **PASS** |
| 13 | `test13_adjustingJournalValidation` | **PASS** |
| 14 | `test14_closingJournalAndDuplicateClosingPrevention` | **PASS** |
| 15 | `test15_cashFlowClassification` | **PASS** |
| 16 | `test16_accountingInvariants` | **PASS** |
| 17 | `validateJournalForPosting rejects unbalanced journal` | **PASS** |
| 18 | `validateJournalForPosting rejects closed period` | **PASS** |

**Command Pengujian**:
`./gradlew app:testDebugUnitTest` -> **BUILD SUCCESSFUL (18 passed, 0 failed)**
`./gradlew app:assembleDebug` -> **BUILD SUCCESSFUL**

---

## 6. Database Migration

- **Status Database**: Tetap pada Room Version `1`.
- **Integritas Data**: Seluruh entitas lama dipertahankan tanpa ada migrasi destruktif, tanpa mereset database, dan tanpa menghapus histori jurnal pengguna.

---

## 7. Known Limitations

1. **Simulasi Bunga Cicilan**: Aplikasi menghitung cicilan berdasarkan nominal terpisah yang dimasukkan pengguna secara eksplisit atau dalam bentuk simulasi tutorial. Aplikasi belum memiliki kalkulator jadwal amortisasi (*amortization schedule generator*) otomatis untuk bunga efektif/anuitas.
2. **Multi-Currency Consolidation**: Seluruh perhitungan laporan keuangan mengasumsikan mata uang tunggal sesuai pengaturan aplikasi (`IDR`).

---

## 8. Rekomendasi Pekerjaan Berikutnya

1. **Modul Jadwal Amortisasi**: Menambahkan kalkulator amortisasi pinjaman (flat vs efektif vs anuitas) untuk menghasilkan draft jurnal cicilan bulanan secara otomatis.
2. **Pencatatan Detail Aset Tetap**: Menambahkan tabel manajemen aset tetap (*Fixed Asset Register*) jika pengguna membutuhkan inventarisasi aset dan eksekusi otomatis jurnal penyusutan bulanan.

---

**STATUS AKHIR PERBAIKAN**:
-Kebeneran Jurnal: **PASS**
- Kebeneran Saldo Akun: **PASS**
- Kebeneran Buku Besar: **PASS**
- Kebeneran Laporan Keuangan: **PASS**
- Kebeneran Tutorial: **PASS**
- Konsistensi Database: **PASS**
- Keamanan Data Historis: **PASS**
- Automated Unit Tests: **PASS**
