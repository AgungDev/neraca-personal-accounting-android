package com.ganz.neraca.domain.usecase

import com.ganz.neraca.domain.model.AccountingPeriod
import com.ganz.neraca.domain.model.JournalEntry
import com.ganz.neraca.domain.model.JournalStatus
import com.ganz.neraca.domain.model.JournalType
import com.ganz.neraca.domain.model.PeriodStatus
import com.ganz.neraca.domain.model.Transaction
import com.ganz.neraca.domain.model.TransactionStatus
import com.ganz.neraca.domain.repository.AccountRepository
import com.ganz.neraca.domain.repository.AccountingPeriodRepository
import com.ganz.neraca.domain.repository.JournalRepository
import com.ganz.neraca.domain.repository.TransactionRepository
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.UUID
import javax.inject.Inject

class SaveTransactionUseCase @Inject constructor(
    private val transactionRepository: TransactionRepository,
    private val periodRepository: AccountingPeriodRepository,
    private val journalRepository: JournalRepository,
    private val accountingEngine: AccountingEngine
) {
    suspend operator fun invoke(
        transaction: Transaction,
        postImmediately: Boolean
    ): Result<Unit> {
        val period = periodRepository.getPeriodById(transaction.periodId)
        val validation = accountingEngine.validateTransaction(transaction, period)
        if (validation.isFailure) return validation

        val existingJournal = journalRepository.getJournalByTransactionId(transaction.id)
        if (existingJournal != null && existingJournal.status != JournalStatus.DRAFT) {
            return Result.failure(IllegalStateException("Transaksi yang sudah diposting tidak dapat diubah."))
        }

        val journalId = existingJournal?.id ?: UUID.randomUUID().toString()
        val yearMonthKey = transaction.date.format(DateTimeFormatter.ofPattern("yyyyMM"))
        val journalNumber = existingJournal?.journalNumber
            ?: journalRepository.nextJournalNumber(yearMonthKey)

        val status = if (postImmediately) TransactionStatus.POSTED else TransactionStatus.DRAFT
        val journalStatus = if (postImmediately) JournalStatus.POSTED else JournalStatus.DRAFT
        val now = System.currentTimeMillis()

        val updatedTx = transaction.copy(
            status = status,
            updatedAt = now
        )
        val lines = accountingEngine.buildJournalLinesForTransaction(updatedTx, journalId)
        val journalEntry = JournalEntry(
            id = journalId,
            journalNumber = journalNumber,
            date = updatedTx.date,
            description = updatedTx.description,
            type = if (updatedTx.type == com.ganz.neraca.domain.model.TransactionType.ADJUSTMENT) {
                JournalType.ADJUSTING
            } else {
                JournalType.GENERAL
            },
            status = journalStatus,
            transactionId = updatedTx.id,
            periodId = updatedTx.periodId,
            lines = lines,
            createdAt = existingJournal?.createdAt ?: now,
            postedAt = if (postImmediately) now else null
        )

        return if (postImmediately) {
            val journalValidation = accountingEngine.validateJournalLines(journalEntry.lines)
            if (journalValidation.isFailure) return journalValidation
            transactionRepository.saveAndPostTransaction(updatedTx, journalEntry)
            Result.success(Unit)
        } else {
            transactionRepository.saveDraftTransaction(updatedTx, journalEntry)
            Result.success(Unit)
        }
    }
}

class PostDraftTransactionUseCase @Inject constructor(
    private val transactionRepository: TransactionRepository,
    private val journalRepository: JournalRepository,
    private val periodRepository: AccountingPeriodRepository,
    private val accountingEngine: AccountingEngine
) {
    suspend operator fun invoke(transactionId: String): Result<Unit> {
        val tx = transactionRepository.getTransactionById(transactionId)
            ?: return Result.failure(IllegalArgumentException("Transaksi tidak ditemukan."))
        if (tx.status == TransactionStatus.POSTED) {
            return Result.failure(IllegalStateException("Transaksi sudah diposting."))
        }
        val period = periodRepository.getPeriodById(tx.periodId)
        val txValidation = accountingEngine.validateTransaction(tx, period)
        if (txValidation.isFailure) return txValidation

        val journal = journalRepository.getJournalByTransactionId(tx.id)
            ?: return Result.failure(IllegalStateException("Jurnal transaksi tidak ditemukan."))
        val jValidation = accountingEngine.validateJournalForPosting(journal, period)
        if (jValidation.isFailure) return jValidation

        transactionRepository.postExistingTransaction(tx.id, journal.id, System.currentTimeMillis())
        return Result.success(Unit)
    }
}

class DeleteDraftTransactionUseCase @Inject constructor(
    private val transactionRepository: TransactionRepository
) {
    suspend operator fun invoke(transactionId: String): Result<Unit> {
        val tx = transactionRepository.getTransactionById(transactionId)
            ?: return Result.failure(IllegalArgumentException("Transaksi tidak ditemukan."))
        if (tx.status != TransactionStatus.DRAFT) {
            return Result.failure(IllegalStateException("Transaksi yang sudah diposting tidak dapat dihapus. Gunakan jurnal koreksi."))
        }
        transactionRepository.deleteDraftTransaction(transactionId)
        return Result.success(Unit)
    }
}

class SaveOrPostManualJournalUseCase @Inject constructor(
    private val journalRepository: JournalRepository,
    private val periodRepository: AccountingPeriodRepository,
    private val accountingEngine: AccountingEngine
) {
    suspend operator fun invoke(
        entry: JournalEntry,
        postImmediately: Boolean
    ): Result<Unit> {
        val period = periodRepository.getPeriodById(entry.periodId)
        if (period == null) {
            return Result.failure(IllegalStateException("Periode akuntansi tidak ditemukan."))
        }
        if (period.status == PeriodStatus.CLOSED) {
            return Result.failure(IllegalStateException("Periode ${period.name} sudah ditutup."))
        }
        if (entry.description.isBlank()) {
            return Result.failure(IllegalArgumentException("Keterangan jurnal wajib diisi."))
        }
        val lineValidation = accountingEngine.validateJournalLines(entry.lines)
        if (lineValidation.isFailure) return lineValidation

        val existing = journalRepository.getJournalEntryById(entry.id)
        if (existing != null && existing.status != JournalStatus.DRAFT) {
            return Result.failure(IllegalStateException("Jurnal yang sudah diposting tidak dapat diubah."))
        }

        val yearMonthKey = entry.date.format(DateTimeFormatter.ofPattern("yyyyMM"))
        val journalNumber = entry.journalNumber.ifBlank {
            journalRepository.nextJournalNumber(yearMonthKey)
        }
        val now = System.currentTimeMillis()
        val normalizedLines = entry.lines.mapIndexed { idx, line ->
            line.copy(journalEntryId = entry.id, lineOrder = idx)
        }
        val normalizedEntry = entry.copy(
            journalNumber = journalNumber,
            lines = normalizedLines,
            status = if (postImmediately) JournalStatus.POSTED else JournalStatus.DRAFT,
            postedAt = if (postImmediately) now else null
        )

        if (postImmediately) {
            journalRepository.postJournal(normalizedEntry, now)
        } else {
            journalRepository.saveDraftJournal(normalizedEntry)
        }
        return Result.success(Unit)
    }
}

class ReverseJournalUseCase @Inject constructor(
    private val journalRepository: JournalRepository,
    private val periodRepository: AccountingPeriodRepository,
    private val accountingEngine: AccountingEngine
) {
    suspend operator fun invoke(journalId: String, periodId: String): Result<Unit> {
        val original = journalRepository.getJournalEntryById(journalId)
            ?: return Result.failure(IllegalArgumentException("Jurnal tidak ditemukan."))
        val period = periodRepository.getPeriodById(periodId)
            ?: return Result.failure(IllegalStateException("Periode tidak ditemukan."))
        if (period.status == PeriodStatus.CLOSED) {
            return Result.failure(IllegalStateException("Periode ${period.name} sudah ditutup."))
        }
        val date = LocalDate.now().let { today ->
            if (today.isBefore(period.startDate) || today.isAfter(period.endDate)) period.endDate else today
        }
        val ym = date.format(DateTimeFormatter.ofPattern("yyyyMM"))
        val number = journalRepository.nextJournalNumber(ym)
        val built = accountingEngine.buildReversingJournal(original, date, number, period.id)
        if (built.isFailure) return Result.failure(built.exceptionOrNull()!!)

        val reversing = built.getOrThrow()
        journalRepository.reverseJournal(original.id, reversing, System.currentTimeMillis())
        return Result.success(Unit)
    }
}

class CreateClosingJournalUseCase @Inject constructor(
    private val accountRepository: AccountRepository,
    private val journalRepository: JournalRepository,
    private val periodRepository: AccountingPeriodRepository,
    private val accountingEngine: AccountingEngine
) {
    suspend operator fun invoke(periodId: String, closePeriodAfter: Boolean): Result<JournalEntry> {
        val period = periodRepository.getPeriodById(periodId)
            ?: return Result.failure(IllegalArgumentException("Periode akuntansi tidak ditemukan."))
        val accounts = accountRepository.getAllAccounts()
        val retainedEarnings = accounts.firstOrNull { it.code == "302" }
            ?: accounts.firstOrNull { it.code == "301" }
            ?: return Result.failure(IllegalStateException("Akun Ekuitas (302 Laba Ditahan / 301 Modal) tidak ditemukan."))

        val entries = journalRepository.getPostedJournalEntries()
        val ym = period.endDate.format(DateTimeFormatter.ofPattern("yyyyMM"))
        val number = journalRepository.nextJournalNumber(ym)
        val closingResult = accountingEngine.buildClosingJournal(
            period = period,
            accounts = accounts,
            postedEntries = entries,
            retainedEarningsAccount = retainedEarnings,
            journalNumber = number
        )
        if (closingResult.isFailure) return closingResult

        val closingEntry = closingResult.getOrThrow()
        journalRepository.postJournal(closingEntry, System.currentTimeMillis())
        if (closePeriodAfter) {
            periodRepository.updatePeriodStatus(period.id, PeriodStatus.CLOSED, System.currentTimeMillis())
        }
        return Result.success(closingEntry)
    }
}

class ReopenPeriodUseCase @Inject constructor(
    private val periodRepository: AccountingPeriodRepository,
    private val journalRepository: JournalRepository,
    private val reverseJournalUseCase: ReverseJournalUseCase
) {
    suspend operator fun invoke(periodId: String): Result<Unit> {
        val period = periodRepository.getPeriodById(periodId)
            ?: return Result.failure(IllegalArgumentException("Periode akuntansi tidak ditemukan."))
        if (period.status != PeriodStatus.CLOSED) {
            return Result.failure(IllegalStateException("Periode ${period.name} masih dalam keadaan terbuka."))
        }

        val postedEntries = journalRepository.getPostedJournalEntries()
        val closingEntry = postedEntries.firstOrNull {
            it.periodId == period.id && it.type == JournalType.CLOSING && it.status == JournalStatus.POSTED
        }

        if (closingEntry != null) {
            val reversalResult = reverseJournalUseCase(closingEntry.id, period.id)
            if (reversalResult.isFailure) {
                return Result.failure(reversalResult.exceptionOrNull()!!)
            }
        }

        periodRepository.updatePeriodStatus(period.id, PeriodStatus.OPEN, null)
        return Result.success(Unit)
    }
}
