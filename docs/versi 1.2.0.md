# Perbaiki versi 1.2.0

- Priode akuntasi yang di pilih di setting mengatur seluruh priode akuntasi contoh:
1. Buku besar tampil berdasarkan priode yang di pilih di setting
2. Transaksi otomatis mengatur priode yang mau di buat berdasarkan priode yang di pilih
3. laporan juga tampil ngikutin priode yang di pilih di setting
4. Buat jurnal juga, sama

- Buat tutorial ketika pengguna baru menginstall aplikasi:
1. Pergi ke transaksi lalu posting gaji (Rp 12000000, kategori:gaji, D:102 jika duit masuk ke rekening)
2. Buat akun Utang Kredit Motor dan Beban Bunga Kredit
3. lalu buat case jika penguna kredit motor di jurnal manual :

**A. Saat Bayar DP & Terima Motor**

| Tanggal | Akun | Debit | Kredit | Catatan |
| --- | --- | --- | --- | --- |
| otomatis | Aset Lainnya | Rp30.000.000 | Rp0 | Pembelian kredit motor |
| otomatis | Rekening Bank | Rp0 | Rp1.500.000 | Transfer DP motor |
| otomatis | Utang Kredit Motor | Rp0 | Rp28.500.000 | Sisa pokok pinjaman |

**B. Saat Bayar Cicilan Bulanan** *(misal cicilan Rp1.150.000: pokok Rp791.667 + bunga Rp358.333)*

| Tanggal | Akun | Debit | Kredit | Catatan |
| --- | --- | --- | --- | --- |
| otomatis | Utang Kredit Motor | Rp791.667 | Rp0 | Angsuran pokok bulan ke-1 |
| otomatis | Beban Bunga Kredit | Rp358.333 | Rp0 | Bunga cicilan bulan ke-1 |
| otomatis | Rekening Bank | Rp0 | Rp1.150.000 | Autodebet / transfer cicilan |