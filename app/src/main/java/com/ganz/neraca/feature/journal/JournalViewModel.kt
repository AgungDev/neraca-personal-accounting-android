package com.ganz.neraca.feature.journal

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ganz.neraca.domain.model.Account
import com.ganz.neraca.domain.model.AccountingPeriod
import com.ganz.neraca.domain.model.JournalEntry
import com.ganz.neraca.domain.model.JournalLine
import com.ganz.neraca.domain.model.JournalStatus
import com.ganz.neraca.domain.model.JournalType
import com.ganz.neraca.domain.repository.AccountRepository
import com.ganz.neraca.domain.repository.AccountingPeriodRepository
import com.ganz.neraca.domain.repository.JournalRepository
import com.ganz.neraca.domain.repository.SettingsRepository
import com.ganz.neraca.domain.usecase.CreateClosingJournalUseCase
import com.ganz.neraca.domain.usecase.ReverseJournalUseCase
import com.ganz.neraca.domain.usecase.SaveOrPostManualJournalUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.UUID
import javax.inject.Inject

data class EditableJournalLine(
    val id: String = UUID.randomUUID().toString(),
    val accountId: String = "",
    val description: String = "",
    val debitText: String = "",
    val creditText: String = ""
) {
    val debit: Long get() = debitText.toLongOrNull() ?: 0L
    val credit: Long get() = creditText.toLongOrNull() ?: 0L
}

data class JournalFormState(
    val editingId: String? = null,
    val journalNumber: String = "",
    val type: JournalType = JournalType.GENERAL,
    val date: LocalDate = LocalDate.now(),
    val description: String = "",
    val periodId: String = "",
    val lines: List<EditableJournalLine> = listOf(EditableJournalLine(), EditableJournalLine())
) {
    val totalDebit: Long get() = lines.sumOf { it.debit }
    val totalCredit: Long get() = lines.sumOf { it.credit }
    val isBalanced: Boolean get() = totalDebit > 0L && totalDebit == totalCredit
}

data class JournalUiState(
    val isLoading: Boolean = true,
    val currencyCode: String = "IDR",
    val entries: List<JournalEntry> = emptyList(),
    val accounts: List<Account> = emptyList(),
    val periods: List<AccountingPeriod> = emptyList(),
    val activePeriodId: String = "",
    val typeFilter: JournalType? = null,
    val selectedEntry: JournalEntry? = null,
    val isFormOpen: Boolean = false,
    val isClosingDialogOpen: Boolean = false,
    val form: JournalFormState = JournalFormState(),
    val errorMessage: String? = null,
    val infoMessage: String? = null
)

@HiltViewModel
class JournalViewModel @Inject constructor(
    private val journalRepository: JournalRepository,
    accountRepository: AccountRepository,
    private val periodRepository: AccountingPeriodRepository,
    private val settingsRepository: SettingsRepository,
    private val saveOrPostManualJournalUseCase: SaveOrPostManualJournalUseCase,
    private val reverseJournalUseCase: ReverseJournalUseCase,
    private val createClosingJournalUseCase: CreateClosingJournalUseCase
) : ViewModel() {

    private data class LocalJournalState(
        val typeFilter: JournalType? = null,
        val selectedEntry: JournalEntry? = null,
        val isFormOpen: Boolean = false,
        val isClosingDialogOpen: Boolean = false,
        val form: JournalFormState = JournalFormState(),
        val errorMessage: String? = null,
        val infoMessage: String? = null
    )

    private val localState = MutableStateFlow(LocalJournalState())

    private val dataFlow = combine(
        journalRepository.observeJournalEntries(),
        accountRepository.observeAccounts(),
        periodRepository.observePeriods(),
        settingsRepository.observeSettings()
    ) { entries, accounts, periods, settings ->
        JournalDataSnapshot(
            entries = entries,
            accounts = accounts.filter { it.isActive },
            periods = periods,
            activePeriodId = settings.activePeriodId ?: periods.lastOrNull()?.id ?: periods.firstOrNull()?.id.orEmpty(),
            currencyCode = settings.currencyCode
        )
    }

    private data class JournalDataSnapshot(
        val entries: List<JournalEntry>,
        val accounts: List<Account>,
        val periods: List<AccountingPeriod>,
        val activePeriodId: String,
        val currencyCode: String
    )

    val uiState: StateFlow<JournalUiState> = combine(
        dataFlow,
        localState
    ) { data, local ->
        val filtered = data.entries.filter { entry ->
            val matchPeriod = data.activePeriodId.isBlank() || entry.periodId == data.activePeriodId
            val matchType = local.typeFilter == null || entry.type == local.typeFilter
            matchPeriod && matchType
        }
        JournalUiState(
            isLoading = false,
            currencyCode = data.currencyCode,
            entries = filtered,
            accounts = data.accounts,
            periods = data.periods,
            activePeriodId = data.activePeriodId,
            typeFilter = local.typeFilter,
            selectedEntry = local.selectedEntry?.let { sel -> data.entries.firstOrNull { it.id == sel.id } },
            isFormOpen = local.isFormOpen,
            isClosingDialogOpen = local.isClosingDialogOpen,
            form = local.form,
            errorMessage = local.errorMessage,
            infoMessage = local.infoMessage
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = JournalUiState()
    )

    fun selectTypeFilter(type: JournalType?) {
        localState.update { it.copy(typeFilter = type) }
    }

    fun selectEntry(entry: JournalEntry?) {
        localState.update { it.copy(selectedEntry = entry) }
    }

    fun openNewJournalForm(type: JournalType = JournalType.GENERAL) {
        viewModelScope.launch {
            val settings = settingsRepository.getSettings()
            val periods = periodRepository.getAllPeriods()
            val current = uiState.value
            val activePeriodId = settings.activePeriodId ?: periods.lastOrNull()?.id ?: periods.firstOrNull()?.id.orEmpty()
            val activePeriod = periods.firstOrNull { it.id == activePeriodId } ?: periods.lastOrNull()

            val acc1 = current.accounts.firstOrNull()?.id.orEmpty()
            val acc2 = current.accounts.getOrNull(1)?.id ?: acc1
            val defaultDate = calculateDefaultDateForPeriod(activePeriod)
            localState.update {
                it.copy(
                    isFormOpen = true,
                    errorMessage = null,
                    selectedEntry = null,
                    form = JournalFormState(
                        type = type,
                        date = defaultDate,
                        periodId = activePeriodId,
                        lines = listOf(
                            EditableJournalLine(accountId = acc1),
                            EditableJournalLine(accountId = acc2)
                        )
                    )
                )
            }
        }
    }

    fun openPrefilledCaseAForm() {
        viewModelScope.launch {
            val settings = settingsRepository.getSettings()
            val periods = periodRepository.getAllPeriods()
            val current = uiState.value
            val activePeriodId = settings.activePeriodId ?: periods.lastOrNull()?.id ?: periods.firstOrNull()?.id.orEmpty()
            val activePeriod = periods.firstOrNull { it.id == activePeriodId } ?: periods.lastOrNull()

            val assetAcc = current.accounts.firstOrNull { it.code == "106" }
                ?: current.accounts.firstOrNull { it.name.contains("Aset", ignoreCase = true) }
                ?: current.accounts.firstOrNull { it.code == "101" } ?: current.accounts.firstOrNull()
            val bankAcc = current.accounts.firstOrNull { it.code == "102" }
                ?: current.accounts.firstOrNull()
            val debtAcc = current.accounts.firstOrNull { it.code == "203" }
                ?: current.accounts.firstOrNull { it.name.contains("Motor", ignoreCase = true) }
                ?: current.accounts.firstOrNull { it.code == "202" }
                ?: current.accounts.firstOrNull { it.type == com.ganz.neraca.domain.model.AccountType.LIABILITY } ?: current.accounts.firstOrNull()

            val defaultDate = calculateDefaultDateForPeriod(activePeriod)

            localState.update {
                it.copy(
                    isFormOpen = true,
                    errorMessage = null,
                    selectedEntry = null,
                    form = JournalFormState(
                        type = JournalType.GENERAL,
                        date = defaultDate,
                        description = "Pembelian Kredit Motor & Transfer DP",
                        periodId = activePeriodId,
                        lines = listOf(
                            EditableJournalLine(accountId = assetAcc?.id.orEmpty(), debitText = "30000000", creditText = "", description = "Pembelian kredit motor"),
                            EditableJournalLine(accountId = bankAcc?.id.orEmpty(), debitText = "", creditText = "1500000", description = "Transfer DP motor"),
                            EditableJournalLine(accountId = debtAcc?.id.orEmpty(), debitText = "", creditText = "28500000", description = "Sisa pokok pinjaman")
                        )
                    )
                )
            }
        }
    }

    fun openPrefilledCaseBForm() {
        viewModelScope.launch {
            val settings = settingsRepository.getSettings()
            val periods = periodRepository.getAllPeriods()
            val current = uiState.value
            val activePeriodId = settings.activePeriodId ?: periods.lastOrNull()?.id ?: periods.firstOrNull()?.id.orEmpty()
            val activePeriod = periods.firstOrNull { it.id == activePeriodId } ?: periods.lastOrNull()

            val debtAcc = current.accounts.firstOrNull { it.code == "203" }
                ?: current.accounts.firstOrNull { it.name.contains("Motor", ignoreCase = true) }
                ?: current.accounts.firstOrNull { it.code == "202" }
                ?: current.accounts.firstOrNull { it.type == com.ganz.neraca.domain.model.AccountType.LIABILITY } ?: current.accounts.firstOrNull()
            val interestAcc = current.accounts.firstOrNull { it.code == "507" }
                ?: current.accounts.firstOrNull { it.name.contains("Bunga", ignoreCase = true) }
                ?: current.accounts.firstOrNull { it.type == com.ganz.neraca.domain.model.AccountType.EXPENSE } ?: current.accounts.firstOrNull()
            val bankAcc = current.accounts.firstOrNull { it.code == "102" }
                ?: current.accounts.firstOrNull()

            val defaultDate = calculateDefaultDateForPeriod(activePeriod)

            localState.update {
                it.copy(
                    isFormOpen = true,
                    errorMessage = null,
                    selectedEntry = null,
                    form = JournalFormState(
                        type = JournalType.GENERAL,
                        date = defaultDate,
                        description = "Pembayaran Cicilan Motor Bulan Ke-1",
                        periodId = activePeriodId,
                        lines = listOf(
                            EditableJournalLine(accountId = debtAcc?.id.orEmpty(), debitText = "791667", creditText = "", description = "Angsuran pokok bulan ke-1"),
                            EditableJournalLine(accountId = interestAcc?.id.orEmpty(), debitText = "358333", creditText = "", description = "Bunga cicilan bulan ke-1"),
                            EditableJournalLine(accountId = bankAcc?.id.orEmpty(), debitText = "", creditText = "1150000", description = "Autodebet / transfer cicilan")
                        )
                    )
                )
            }
        }
    }

    fun openEditJournalForm(entry: JournalEntry) {
        if (entry.status != JournalStatus.DRAFT) {
            localState.update {
                it.copy(errorMessage = "Jurnal yang sudah diposting tidak dapat diubah.")
            }
            return
        }
        localState.update {
            it.copy(
                isFormOpen = true,
                selectedEntry = null,
                errorMessage = null,
                form = JournalFormState(
                    editingId = entry.id,
                    journalNumber = entry.journalNumber,
                    type = entry.type,
                    date = entry.date,
                    description = entry.description,
                    periodId = entry.periodId,
                    lines = entry.lines.map { line ->
                        EditableJournalLine(
                            id = line.id,
                            accountId = line.accountId,
                            description = line.description,
                            debitText = if (line.debit > 0) line.debit.toString() else "",
                            creditText = if (line.credit > 0) line.credit.toString() else ""
                        )
                    }
                )
            )
        }
    }

    fun closeForm() {
        localState.update { it.copy(isFormOpen = false, errorMessage = null) }
    }

    fun updateFormType(type: JournalType) {
        localState.update { it.copy(form = it.form.copy(type = type)) }
    }

    fun updateFormDate(date: LocalDate) {
        localState.update { it.copy(form = it.form.copy(date = date)) }
    }

    fun updateFormDescription(desc: String) {
        localState.update { it.copy(form = it.form.copy(description = desc)) }
    }

    fun updateFormPeriod(periodId: String) {
        localState.update { it.copy(form = it.form.copy(periodId = periodId)) }
    }

    fun addLine() {
        val defaultAcc = uiState.value.accounts.firstOrNull()?.id.orEmpty()
        localState.update {
            it.copy(form = it.form.copy(lines = it.form.lines + EditableJournalLine(accountId = defaultAcc)))
        }
    }

    fun removeLine(lineId: String) {
        localState.update { state ->
            if (state.form.lines.size <= 2) return@update state
            state.copy(form = state.form.copy(lines = state.form.lines.filterNot { it.id == lineId }))
        }
    }

    fun updateLineAccount(lineId: String, accountId: String) {
        localState.update { state ->
            val updated = state.form.lines.map { if (it.id == lineId) it.copy(accountId = accountId) else it }
            state.copy(form = state.form.copy(lines = updated))
        }
    }

    fun updateLineDebit(lineId: String, debitText: String) {
        val digits = debitText.filter { it.isDigit() }
        localState.update { state ->
            val updated = state.form.lines.map {
                if (it.id == lineId) it.copy(debitText = digits, creditText = if (digits.isNotEmpty()) "" else it.creditText)
                else it
            }
            state.copy(form = state.form.copy(lines = updated))
        }
    }

    fun updateLineCredit(lineId: String, creditText: String) {
        val digits = creditText.filter { it.isDigit() }
        localState.update { state ->
            val updated = state.form.lines.map {
                if (it.id == lineId) it.copy(creditText = digits, debitText = if (digits.isNotEmpty()) "" else it.debitText)
                else it
            }
            state.copy(form = state.form.copy(lines = updated))
        }
    }

    fun saveJournal(postImmediately: Boolean) {
        val form = localState.value.form
        val entryId = form.editingId ?: UUID.randomUUID().toString()
        val domainLines = form.lines.mapIndexed { idx, line ->
            JournalLine(
                id = line.id,
                journalEntryId = entryId,
                accountId = line.accountId,
                description = line.description.ifBlank { form.description.trim() },
                debit = line.debit,
                credit = line.credit,
                lineOrder = idx
            )
        }
        val entry = JournalEntry(
            id = entryId,
            journalNumber = form.journalNumber,
            date = form.date,
            description = form.description.trim(),
            type = form.type,
            status = JournalStatus.DRAFT,
            periodId = form.periodId.ifBlank { uiState.value.activePeriodId },
            lines = domainLines
        )

        viewModelScope.launch {
            val result = saveOrPostManualJournalUseCase(entry, postImmediately)
            if (result.isSuccess) {
                localState.update {
                    it.copy(
                        isFormOpen = false,
                        errorMessage = null,
                        infoMessage = if (postImmediately) "Jurnal berhasil diposting." else "Jurnal disimpan sebagai draft."
                    )
                }
            } else {
                localState.update {
                    it.copy(errorMessage = result.exceptionOrNull()?.message ?: "Gagal menyimpan jurnal.")
                }
            }
        }
    }

    fun postDraftJournal(entry: JournalEntry) {
        viewModelScope.launch {
            val result = saveOrPostManualJournalUseCase(entry, postImmediately = true)
            if (result.isSuccess) {
                localState.update {
                    it.copy(selectedEntry = null, infoMessage = "Jurnal ${entry.journalNumber} berhasil diposting.")
                }
            } else {
                localState.update {
                    it.copy(errorMessage = result.exceptionOrNull()?.message ?: "Gagal memposting jurnal.")
                }
            }
        }
    }

    fun deleteDraftJournal(journalId: String) {
        viewModelScope.launch {
            val entry = journalRepository.getJournalEntryById(journalId)
            if (entry == null || entry.status != JournalStatus.DRAFT) {
                localState.update { it.copy(errorMessage = "Hanya jurnal draft yang dapat dihapus.") }
                return@launch
            }
            journalRepository.deleteDraftJournal(journalId)
            localState.update {
                it.copy(selectedEntry = null, infoMessage = "Draft jurnal berhasil dihapus.")
            }
        }
    }

    fun reversePostedJournal(entry: JournalEntry) {
        viewModelScope.launch {
            val periodId = uiState.value.activePeriodId.ifBlank { entry.periodId }
            val result = reverseJournalUseCase(entry.id, periodId)
            if (result.isSuccess) {
                localState.update {
                    it.copy(
                        selectedEntry = null,
                        infoMessage = "Jurnal pembalik untuk ${entry.journalNumber} berhasil dibuat dan diposting."
                    )
                }
            } else {
                localState.update {
                    it.copy(errorMessage = result.exceptionOrNull()?.message ?: "Gagal membuat jurnal pembalik.")
                }
            }
        }
    }

    fun openClosingDialog(open: Boolean) {
        localState.update { it.copy(isClosingDialogOpen = open, errorMessage = null) }
    }

    fun generateClosingJournal(periodId: String, closePeriodAfter: Boolean) {
        viewModelScope.launch {
            val result = createClosingJournalUseCase(periodId, closePeriodAfter)
            if (result.isSuccess) {
                val created = result.getOrThrow()
                localState.update {
                    it.copy(
                        isClosingDialogOpen = false,
                        infoMessage = "Jurnal penutup ${created.journalNumber} berhasil diposting."
                    )
                }
            } else {
                localState.update {
                    it.copy(
                        isClosingDialogOpen = false,
                        errorMessage = result.exceptionOrNull()?.message ?: "Gagal membuat jurnal penutup."
                    )
                }
            }
        }
    }

    fun clearMessages() {
        localState.update { it.copy(errorMessage = null, infoMessage = null) }
    }

    private fun calculateDefaultDateForPeriod(activePeriod: AccountingPeriod?): LocalDate {
        if (activePeriod == null) return LocalDate.now()
        val today = LocalDate.now()
        return when {
            today < activePeriod.startDate -> activePeriod.startDate
            today > activePeriod.endDate -> activePeriod.endDate
            else -> today
        }
    }
}
