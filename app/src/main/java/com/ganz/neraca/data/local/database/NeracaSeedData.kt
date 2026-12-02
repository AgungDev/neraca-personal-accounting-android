package com.ganz.neraca.data.local.database

import com.ganz.neraca.core.common.DateUtils
import com.ganz.neraca.data.local.entity.AccountEntity
import com.ganz.neraca.data.local.entity.AccountingPeriodEntity
import com.ganz.neraca.data.local.entity.AppSettingsEntity
import com.ganz.neraca.data.local.entity.CategoryEntity
import com.ganz.neraca.domain.model.AccountSubType
import com.ganz.neraca.domain.model.AccountType
import com.ganz.neraca.domain.model.PeriodStatus
import com.ganz.neraca.domain.model.ThemeMode
import com.ganz.neraca.domain.model.TransactionType
import java.time.YearMonth

object NeracaSeedData {

    fun defaultAccounts(now: Long = System.currentTimeMillis()): List<AccountEntity> = listOf(
        // 1 - ASET
        AccountEntity("acc-101", "101", "Kas Tunai", AccountType.ASSET.name, AccountSubType.CASH.name, "Uang tunai di dompet", true, true, now),
        AccountEntity("acc-102", "102", "Rekening Bank", AccountType.ASSET.name, AccountSubType.BANK.name, "Saldo rekening bank utama", true, true, now),
        AccountEntity("acc-103", "103", "Dompet Digital", AccountType.ASSET.name, AccountSubType.EWALLET.name, "E-wallet & pembayaran digital", true, true, now),
        AccountEntity("acc-104", "104", "Tabungan & Dana Darurat", AccountType.ASSET.name, AccountSubType.SAVINGS.name, "Simpanan & dana cadangan", true, true, now),
        AccountEntity("acc-105", "105", "Piutang", AccountType.ASSET.name, AccountSubType.RECEIVABLE.name, "Tagihan kepada pihak lain", true, true, now),
        AccountEntity("acc-106", "106", "Aset Lainnya", AccountType.ASSET.name, AccountSubType.OTHER_ASSET.name, "Aset berharga & inventaris pribadi", true, true, now),

        // 2 - LIABILITAS
        AccountEntity("acc-201", "201", "Utang Lancar", AccountType.LIABILITY.name, AccountSubType.CURRENT_LIABILITY.name, "Tagihan & kewajiban jangka pendek", true, true, now),
        AccountEntity("acc-202", "202", "Pinjaman & Cicilan", AccountType.LIABILITY.name, AccountSubType.LONG_TERM_LIABILITY.name, "Kewajiban cicilan jangka panjang", true, true, now),

        // 3 - EKUITAS
        AccountEntity("acc-301", "301", "Modal Awal", AccountType.EQUITY.name, AccountSubType.EQUITY.name, "Modal bersih pemilik", true, true, now),
        AccountEntity("acc-302", "302", "Laba Ditahan", AccountType.EQUITY.name, AccountSubType.EQUITY.name, "Akumulasi surplus periode", true, true, now),

        // 4 - PENDAPATAN
        AccountEntity("acc-401", "401", "Gaji & Upah", AccountType.REVENUE.name, AccountSubType.REVENUE.name, "Penghasilan rutin bulanan", true, true, now),
        AccountEntity("acc-402", "402", "Pendapatan Usaha", AccountType.REVENUE.name, AccountSubType.REVENUE.name, "Hasil jasa, freelance, atau usaha", true, true, now),
        AccountEntity("acc-403", "403", "Pendapatan Lain-lain", AccountType.REVENUE.name, AccountSubType.REVENUE.name, "Bonus, hadiah, dan imbal hasil", true, true, now),

        // 5 - BEBAN
        AccountEntity("acc-501", "501", "Makan & Minum", AccountType.EXPENSE.name, AccountSubType.EXPENSE.name, "Konsumsi harian", true, true, now),
        AccountEntity("acc-502", "502", "Transportasi", AccountType.EXPENSE.name, AccountSubType.EXPENSE.name, "BBM, parkir, dan angkutan umum", true, true, now),
        AccountEntity("acc-503", "503", "Tagihan & Utilitas", AccountType.EXPENSE.name, AccountSubType.EXPENSE.name, "Listrik, air, internet, dan sewa", true, true, now),
        AccountEntity("acc-504", "504", "Belanja & Kebutuhan", AccountType.EXPENSE.name, AccountSubType.EXPENSE.name, "Perlengkapan rumah & pribadi", true, true, now),
        AccountEntity("acc-505", "505", "Kesehatan & Pendidikan", AccountType.EXPENSE.name, AccountSubType.EXPENSE.name, "Obat, klinik, buku, dan kursus", true, true, now),
        AccountEntity("acc-506", "506", "Hiburan & Lainnya", AccountType.EXPENSE.name, AccountSubType.EXPENSE.name, "Rekreasi dan pengeluaran lain", true, true, now)
    )

    fun defaultCategories(): List<CategoryEntity> = listOf(
        CategoryEntity("cat-inc-1", "Gaji", TransactionType.INCOME.name, "acc-401", "payments", true),
        CategoryEntity("cat-inc-2", "Freelance / Usaha", TransactionType.INCOME.name, "acc-402", "work", true),
        CategoryEntity("cat-inc-3", "Bonus & Lainnya", TransactionType.INCOME.name, "acc-403", "redeem", true),
        CategoryEntity("cat-exp-1", "Makan & Minum", TransactionType.EXPENSE.name, "acc-501", "restaurant", true),
        CategoryEntity("cat-exp-2", "Transportasi", TransactionType.EXPENSE.name, "acc-502", "directions_car", true),
        CategoryEntity("cat-exp-3", "Tagihan & Utilitas", TransactionType.EXPENSE.name, "acc-503", "receipt_long", true),
        CategoryEntity("cat-exp-4", "Belanja", TransactionType.EXPENSE.name, "acc-504", "shopping_bag", true),
        CategoryEntity("cat-exp-5", "Kesehatan & Edukasi", TransactionType.EXPENSE.name, "acc-505", "favorite", true),
        CategoryEntity("cat-exp-6", "Hiburan & Lainnya", TransactionType.EXPENSE.name, "acc-506", "movie", true),
        CategoryEntity("cat-trf-1", "Transfer Antar Akun", TransactionType.TRANSFER.name, null, "swap_horiz", true),
        CategoryEntity("cat-adj-1", "Penyesuaian Saldo", TransactionType.ADJUSTMENT.name, null, "tune", true)
    )

    fun defaultPeriod(yearMonth: YearMonth = YearMonth.now()): AccountingPeriodEntity {
        val start = yearMonth.atDay(1)
        val end = yearMonth.atEndOfMonth()
        return AccountingPeriodEntity(
            id = "period-${yearMonth.year}-${yearMonth.monthValue.toString().padStart(2, '0')}",
            name = DateUtils.formatMonthYear(yearMonth),
            startDate = DateUtils.formatIso(start),
            endDate = DateUtils.formatIso(end),
            status = PeriodStatus.OPEN.name,
            closedAt = null
        )
    }

    fun defaultSettings(activePeriodId: String): AppSettingsEntity = AppSettingsEntity(
        id = "default",
        userName = "Pengguna NERACA",
        currencyCode = "IDR",
        themeMode = ThemeMode.SYSTEM.name,
        activePeriodId = activePeriodId,
        lastSplashDate = null
    )
}
