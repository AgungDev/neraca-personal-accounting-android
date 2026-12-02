package com.ganz.neraca.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

@Serializable
@Entity(
    tableName = "accounts",
    indices = [Index(value = ["code"], unique = true)]
)
data class AccountEntity(
    @PrimaryKey val id: String,
    val code: String,
    val name: String,
    val type: String,
    val subType: String,
    val description: String,
    val isActive: Boolean,
    val isSystem: Boolean,
    val createdAt: Long
)

@Serializable
@Entity(
    tableName = "categories",
    foreignKeys = [
        ForeignKey(
            entity = AccountEntity::class,
            parentColumns = ["id"],
            childColumns = ["defaultAccountId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [Index(value = ["defaultAccountId"])]
)
data class CategoryEntity(
    @PrimaryKey val id: String,
    val name: String,
    val transactionType: String,
    val defaultAccountId: String?,
    val iconName: String,
    val isActive: Boolean
)

@Serializable
@Entity(tableName = "accounting_periods")
data class AccountingPeriodEntity(
    @PrimaryKey val id: String,
    val name: String,
    val startDate: String,
    val endDate: String,
    val status: String,
    val closedAt: Long?
)

@Serializable
@Entity(
    tableName = "transactions",
    foreignKeys = [
        ForeignKey(
            entity = CategoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["categoryId"],
            onDelete = ForeignKey.SET_NULL
        ),
        ForeignKey(
            entity = AccountEntity::class,
            parentColumns = ["id"],
            childColumns = ["debitAccountId"],
            onDelete = ForeignKey.RESTRICT
        ),
        ForeignKey(
            entity = AccountEntity::class,
            parentColumns = ["id"],
            childColumns = ["creditAccountId"],
            onDelete = ForeignKey.RESTRICT
        ),
        ForeignKey(
            entity = AccountingPeriodEntity::class,
            parentColumns = ["id"],
            childColumns = ["periodId"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [
        Index(value = ["categoryId"]),
        Index(value = ["debitAccountId"]),
        Index(value = ["creditAccountId"]),
        Index(value = ["periodId"]),
        Index(value = ["date"])
    ]
)
data class TransactionEntity(
    @PrimaryKey val id: String,
    val date: String,
    val type: String,
    val amount: Long,
    val description: String,
    val categoryId: String?,
    val debitAccountId: String,
    val creditAccountId: String,
    val periodId: String,
    val status: String,
    val notes: String,
    val createdAt: Long,
    val updatedAt: Long
)

@Serializable
@Entity(
    tableName = "journal_entries",
    foreignKeys = [
        ForeignKey(
            entity = TransactionEntity::class,
            parentColumns = ["id"],
            childColumns = ["transactionId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = AccountingPeriodEntity::class,
            parentColumns = ["id"],
            childColumns = ["periodId"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [
        Index(value = ["journalNumber"], unique = true),
        Index(value = ["transactionId"]),
        Index(value = ["periodId"]),
        Index(value = ["date"])
    ]
)
data class JournalEntryEntity(
    @PrimaryKey val id: String,
    val journalNumber: String,
    val date: String,
    val description: String,
    val type: String,
    val status: String,
    val transactionId: String?,
    val periodId: String,
    val reversedFromJournalId: String?,
    val createdAt: Long,
    val postedAt: Long?
)

@Serializable
@Entity(
    tableName = "journal_lines",
    foreignKeys = [
        ForeignKey(
            entity = JournalEntryEntity::class,
            parentColumns = ["id"],
            childColumns = ["journalEntryId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = AccountEntity::class,
            parentColumns = ["id"],
            childColumns = ["accountId"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [
        Index(value = ["journalEntryId"]),
        Index(value = ["accountId"])
    ]
)
data class JournalLineEntity(
    @PrimaryKey val id: String,
    val journalEntryId: String,
    val accountId: String,
    val description: String,
    val debit: Long,
    val credit: Long,
    val lineOrder: Int
)

@Serializable
@Entity(tableName = "app_settings")
data class AppSettingsEntity(
    @PrimaryKey val id: String = "default",
    val userName: String,
    val currencyCode: String,
    val themeMode: String,
    val activePeriodId: String?,
    val lastSplashDate: String?
)
