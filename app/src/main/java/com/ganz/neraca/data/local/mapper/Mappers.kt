package com.ganz.neraca.data.local.mapper

import com.ganz.neraca.core.common.DateUtils
import com.ganz.neraca.data.local.dao.JournalEntryWithLines
import com.ganz.neraca.data.local.entity.AccountEntity
import com.ganz.neraca.data.local.entity.AccountingPeriodEntity
import com.ganz.neraca.data.local.entity.AppSettingsEntity
import com.ganz.neraca.data.local.entity.CategoryEntity
import com.ganz.neraca.data.local.entity.JournalEntryEntity
import com.ganz.neraca.data.local.entity.JournalLineEntity
import com.ganz.neraca.data.local.entity.TransactionEntity
import com.ganz.neraca.domain.model.Account
import com.ganz.neraca.domain.model.AccountSubType
import com.ganz.neraca.domain.model.AccountType
import com.ganz.neraca.domain.model.AccountingPeriod
import com.ganz.neraca.domain.model.AppSettings
import com.ganz.neraca.domain.model.Category
import com.ganz.neraca.domain.model.JournalEntry
import com.ganz.neraca.domain.model.JournalLine
import com.ganz.neraca.domain.model.JournalStatus
import com.ganz.neraca.domain.model.JournalType
import com.ganz.neraca.domain.model.PeriodStatus
import com.ganz.neraca.domain.model.ThemeMode
import com.ganz.neraca.domain.model.Transaction
import com.ganz.neraca.domain.model.TransactionStatus
import com.ganz.neraca.domain.model.TransactionType

fun AccountEntity.toDomain(): Account = Account(
    id = id,
    code = code,
    name = name,
    type = AccountType.valueOf(type),
    subType = AccountSubType.valueOf(subType),
    description = description,
    isActive = isActive,
    isSystem = isSystem,
    createdAt = createdAt
)

fun Account.toEntity(): AccountEntity = AccountEntity(
    id = id,
    code = code,
    name = name,
    type = type.name,
    subType = subType.name,
    description = description,
    isActive = isActive,
    isSystem = isSystem,
    createdAt = createdAt
)

fun CategoryEntity.toDomain(): Category = Category(
    id = id,
    name = name,
    transactionType = TransactionType.valueOf(transactionType),
    defaultAccountId = defaultAccountId,
    iconName = iconName,
    isActive = isActive
)

fun Category.toEntity(): CategoryEntity = CategoryEntity(
    id = id,
    name = name,
    transactionType = transactionType.name,
    defaultAccountId = defaultAccountId,
    iconName = iconName,
    isActive = isActive
)

fun AccountingPeriodEntity.toDomain(): AccountingPeriod = AccountingPeriod(
    id = id,
    name = name,
    startDate = DateUtils.parseIso(startDate),
    endDate = DateUtils.parseIso(endDate),
    status = PeriodStatus.valueOf(status),
    closedAt = closedAt
)

fun AccountingPeriod.toEntity(): AccountingPeriodEntity = AccountingPeriodEntity(
    id = id,
    name = name,
    startDate = DateUtils.formatIso(startDate),
    endDate = DateUtils.formatIso(endDate),
    status = status.name,
    closedAt = closedAt
)

fun TransactionEntity.toDomain(
    categoryMap: Map<String, CategoryEntity> = emptyMap(),
    accountMap: Map<String, AccountEntity> = emptyMap()
): Transaction = Transaction(
    id = id,
    date = DateUtils.parseIso(date),
    type = TransactionType.valueOf(type),
    amount = amount,
    description = description,
    categoryId = categoryId,
    categoryName = categoryId?.let { categoryMap[it]?.name },
    debitAccountId = debitAccountId,
    debitAccountName = accountMap[debitAccountId]?.name,
    creditAccountId = creditAccountId,
    creditAccountName = accountMap[creditAccountId]?.name,
    periodId = periodId,
    status = TransactionStatus.valueOf(status),
    notes = notes,
    createdAt = createdAt,
    updatedAt = updatedAt
)

fun Transaction.toEntity(): TransactionEntity = TransactionEntity(
    id = id,
    date = DateUtils.formatIso(date),
    type = type.name,
    amount = amount,
    description = description,
    categoryId = categoryId,
    debitAccountId = debitAccountId,
    creditAccountId = creditAccountId,
    periodId = periodId,
    status = status.name,
    notes = notes,
    createdAt = createdAt,
    updatedAt = updatedAt
)

fun JournalLineEntity.toDomain(accountMap: Map<String, AccountEntity> = emptyMap()): JournalLine {
    val acc = accountMap[accountId]
    return JournalLine(
        id = id,
        journalEntryId = journalEntryId,
        accountId = accountId,
        accountCode = acc?.code ?: "",
        accountName = acc?.name ?: "",
        accountType = acc?.type?.let { AccountType.valueOf(it) },
        description = description,
        debit = debit,
        credit = credit,
        lineOrder = lineOrder
    )
}

fun JournalLine.toEntity(): JournalLineEntity = JournalLineEntity(
    id = id,
    journalEntryId = journalEntryId,
    accountId = accountId,
    description = description,
    debit = debit,
    credit = credit,
    lineOrder = lineOrder
)

fun JournalEntryWithLines.toDomain(accountMap: Map<String, AccountEntity> = emptyMap()): JournalEntry =
    JournalEntry(
        id = entry.id,
        journalNumber = entry.journalNumber,
        date = DateUtils.parseIso(entry.date),
        description = entry.description,
        type = JournalType.valueOf(entry.type),
        status = JournalStatus.valueOf(entry.status),
        transactionId = entry.transactionId,
        periodId = entry.periodId,
        reversedFromJournalId = entry.reversedFromJournalId,
        lines = lines.sortedBy { it.lineOrder }.map { it.toDomain(accountMap) },
        createdAt = entry.createdAt,
        postedAt = entry.postedAt
    )

fun JournalEntry.toEntity(): JournalEntryEntity = JournalEntryEntity(
    id = id,
    journalNumber = journalNumber,
    date = DateUtils.formatIso(date),
    description = description,
    type = type.name,
    status = status.name,
    transactionId = transactionId,
    periodId = periodId,
    reversedFromJournalId = reversedFromJournalId,
    createdAt = createdAt,
    postedAt = postedAt
)

fun AppSettingsEntity.toDomain(): AppSettings = AppSettings(
    userName = userName,
    currencyCode = currencyCode,
    themeMode = runCatching { ThemeMode.valueOf(themeMode) }.getOrDefault(ThemeMode.SYSTEM),
    activePeriodId = activePeriodId,
    lastSplashDate = lastSplashDate
)
