package com.ganz.neraca.data.local.database

import androidx.room.Database
import androidx.room.RoomDatabase
import com.ganz.neraca.data.local.dao.AccountDao
import com.ganz.neraca.data.local.dao.AccountingPeriodDao
import com.ganz.neraca.data.local.dao.AppSettingsDao
import com.ganz.neraca.data.local.dao.CategoryDao
import com.ganz.neraca.data.local.dao.JournalDao
import com.ganz.neraca.data.local.dao.TransactionDao
import com.ganz.neraca.data.local.entity.AccountEntity
import com.ganz.neraca.data.local.entity.AccountingPeriodEntity
import com.ganz.neraca.data.local.entity.AppSettingsEntity
import com.ganz.neraca.data.local.entity.CategoryEntity
import com.ganz.neraca.data.local.entity.JournalEntryEntity
import com.ganz.neraca.data.local.entity.JournalLineEntity
import com.ganz.neraca.data.local.entity.TransactionEntity

@Database(
    entities = [
        AccountEntity::class,
        CategoryEntity::class,
        AccountingPeriodEntity::class,
        TransactionEntity::class,
        JournalEntryEntity::class,
        JournalLineEntity::class,
        AppSettingsEntity::class
    ],
    version = 1,
    exportSchema = true
)
abstract class NeracaDatabase : RoomDatabase() {
    abstract fun accountDao(): AccountDao
    abstract fun categoryDao(): CategoryDao
    abstract fun accountingPeriodDao(): AccountingPeriodDao
    abstract fun transactionDao(): TransactionDao
    abstract fun journalDao(): JournalDao
    abstract fun appSettingsDao(): AppSettingsDao
}
