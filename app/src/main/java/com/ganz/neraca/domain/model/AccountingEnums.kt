package com.ganz.neraca.domain.model

enum class NormalBalance {
    DEBIT,
    CREDIT
}

enum class AccountType(
    val codePrefix: String,
    val label: String,
    val normalBalance: NormalBalance
) {
    ASSET("1", "Aset", NormalBalance.DEBIT),
    LIABILITY("2", "Liabilitas", NormalBalance.CREDIT),
    EQUITY("3", "Ekuitas", NormalBalance.CREDIT),
    REVENUE("4", "Pendapatan", NormalBalance.CREDIT),
    EXPENSE("5", "Beban", NormalBalance.DEBIT)
}

enum class AccountSubType(
    val label: String,
    val isLiquidAsset: Boolean = false
) {
    CASH("Uang Tunai", isLiquidAsset = true),
    BANK("Rekening Bank", isLiquidAsset = true),
    EWALLET("Dompet Digital", isLiquidAsset = true),
    SAVINGS("Tabungan", isLiquidAsset = true),
    RECEIVABLE("Piutang"),
    OTHER_ASSET("Aset Lainnya"),
    CURRENT_LIABILITY("Liabilitas Lancar"),
    LONG_TERM_LIABILITY("Liabilitas Jangka Panjang"),
    EQUITY("Ekuitas"),
    REVENUE("Pendapatan"),
    EXPENSE("Beban")
}

enum class TransactionType(val label: String) {
    INCOME("Pemasukan"),
    EXPENSE("Pengeluaran"),
    TRANSFER("Transfer"),
    ADJUSTMENT("Penyesuaian")
}

enum class TransactionStatus(val label: String) {
    DRAFT("Draft"),
    POSTED("Diposting")
}

enum class JournalType(val label: String) {
    GENERAL("Jurnal Umum"),
    ADJUSTING("Jurnal Penyesuaian"),
    CLOSING("Jurnal Penutup"),
    REVERSING("Jurnal Pembalik"),
    OPENING("Saldo Awal")
}

enum class JournalStatus(val label: String) {
    DRAFT("Belum Diposting"),
    POSTED("Diposting"),
    REVERSED("Dikoreksi")
}

enum class PeriodStatus(val label: String) {
    OPEN("Terbuka"),
    CLOSED("Ditutup")
}

enum class ThemeMode(val label: String) {
    SYSTEM("Ikuti Sistem"),
    LIGHT("Mode Terang"),
    DARK("Mode Gelap")
}

enum class CurrencyOption(val code: String, val symbol: String, val label: String) {
    IDR("IDR", "Rp", "Rupiah Indonesia (IDR)"),
    USD("USD", "$", "US Dollar (USD)"),
    SGD("SGD", "S$", "Singapore Dollar (SGD)"),
    MYR("MYR", "RM", "Malaysian Ringgit (MYR)"),
    EUR("EUR", "€", "Euro (EUR)")
}
