package com.ganz.neraca.feature.transaction

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ganz.neraca.domain.model.Account
import com.ganz.neraca.domain.model.AccountingPeriod
import com.ganz.neraca.domain.model.Category
import com.ganz.neraca.domain.model.Transaction
import com.ganz.neraca.domain.model.TransactionStatus
import com.ganz.neraca.domain.model.TransactionType
import com.ganz.neraca.domain.repository.AccountRepository
import com.ganz.neraca.domain.repository.AccountingPeriodRepository
import com.ganz.neraca.domain.repository.CategoryRepository
import com.ganz.neraca.domain.repository.SettingsRepository
import com.ganz.neraca.domain.repository.TransactionRepository
import com.ganz.neraca.domain.usecase.DeleteDraftTransactionUseCase
import com.ganz.neraca.domain.usecase.PostDraftTransactionUseCase
import com.ganz.neraca.domain.usecase.SaveTransactionUseCase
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

data class TransactionFormState(
    val editingId: String? = null,
    val type: TransactionType = TransactionType.EXPENSE,
    val date: LocalDate = LocalDate.now(),
    val amountText: String = "",
    val description: String = "",
    val notes: String = "",
    val categoryId: String? = null,
    val debitAccountId: String = "",
    val creditAccountId: String = "",
    val periodId: String = ""
)

data class TransactionUiState(
    val isLoading: Boolean = true,
    val currencyCode: String = "IDR",
    val transactions: List<Transaction> = emptyList(),
    val accounts: List<Account> = emptyList(),
    val categories: List<Category> = emptyList(),
    val periods: List<AccountingPeriod> = emptyList(),
    val activePeriodId: String = "",
    val searchQuery: String = "",
    val typeFilter: TransactionType? = null,
    val statusFilter: TransactionStatus? = null,
    val selectedTransaction: Transaction? = null,
    val isFormOpen: Boolean = false,
    val form: TransactionFormState = TransactionFormState(),
    val errorMessage: String? = null,
    val infoMessage: String? = null
)

@HiltViewModel
class TransactionViewModel @Inject constructor(
    transactionRepository: TransactionRepository,
    accountRepository: AccountRepository,
    categoryRepository: CategoryRepository,
    private val periodRepository: AccountingPeriodRepository,
    private val settingsRepository: SettingsRepository,
    private val saveTransactionUseCase: SaveTransactionUseCase,
    private val postDraftTransactionUseCase: PostDraftTransactionUseCase,
    private val deleteDraftTransactionUseCase: DeleteDraftTransactionUseCase
) : ViewModel() {

    private data class FilterAndModalState(
        val searchQuery: String = "",
        val typeFilter: TransactionType? = null,
        val statusFilter: TransactionStatus? = null,
        val selectedTransaction: Transaction? = null,
        val isFormOpen: Boolean = false,
        val form: TransactionFormState = TransactionFormState(),
        val errorMessage: String? = null,
        val infoMessage: String? = null
    )

    private val localState = MutableStateFlow(FilterAndModalState())

    private val dataFlow = combine(
        transactionRepository.observeTransactions(),
        accountRepository.observeAccounts(),
        categoryRepository.observeCategories(),
        periodRepository.observePeriods(),
        settingsRepository.observeSettings()
    ) { transactions, accounts, categories, periods, settings ->
        DataSnapshot(
            transactions = transactions,
            accounts = accounts.filter { it.isActive },
            categories = categories.filter { it.isActive },
            periods = periods,
            activePeriodId = settings.activePeriodId ?: periods.lastOrNull()?.id ?: periods.firstOrNull()?.id.orEmpty(),
            currencyCode = settings.currencyCode
        )
    }

    private data class DataSnapshot(
        val transactions: List<Transaction>,
        val accounts: List<Account>,
        val categories: List<Category>,
        val periods: List<AccountingPeriod>,
        val activePeriodId: String,
        val currencyCode: String
    )

    val uiState: StateFlow<TransactionUiState> = combine(
        dataFlow,
        localState
    ) { data, local ->
        val filtered = data.transactions.filter { tx ->
            val matchPeriod = data.activePeriodId.isBlank() || tx.periodId == data.activePeriodId
            val matchSearch = local.searchQuery.isBlank() ||
                tx.description.contains(local.searchQuery, ignoreCase = true) ||
                (tx.categoryName?.contains(local.searchQuery, ignoreCase = true) == true)
            val matchType = local.typeFilter == null || tx.type == local.typeFilter
            val matchStatus = local.statusFilter == null || tx.status == local.statusFilter
            matchPeriod && matchSearch && matchType && matchStatus
        }
        TransactionUiState(
            isLoading = false,
            currencyCode = data.currencyCode,
            transactions = filtered,
            accounts = data.accounts,
            categories = data.categories,
            periods = data.periods,
            activePeriodId = data.activePeriodId,
            searchQuery = local.searchQuery,
            typeFilter = local.typeFilter,
            statusFilter = local.statusFilter,
            selectedTransaction = local.selectedTransaction?.let { sel ->
                data.transactions.firstOrNull { it.id == sel.id }
            },
            isFormOpen = local.isFormOpen,
            form = local.form,
            errorMessage = local.errorMessage,
            infoMessage = local.infoMessage
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = TransactionUiState()
    )

    fun onSearchChange(query: String) {
        localState.update { it.copy(searchQuery = query) }
    }

    fun onTypeFilterChange(type: TransactionType?) {
        localState.update { it.copy(typeFilter = type) }
    }

    fun onStatusFilterChange(status: TransactionStatus?) {
        localState.update { it.copy(statusFilter = status) }
    }

    fun selectTransaction(tx: Transaction?) {
        localState.update { it.copy(selectedTransaction = tx) }
    }

    fun openNewForm() {
        viewModelScope.launch {
            val settings = settingsRepository.getSettings()
            val periods = periodRepository.getAllPeriods()
            val current = uiState.value
            val activePeriodId = settings.activePeriodId ?: periods.lastOrNull()?.id ?: periods.firstOrNull()?.id.orEmpty()
            val activePeriod = periods.firstOrNull { it.id == activePeriodId } ?: periods.lastOrNull()
            val defaultForm = defaultFormForType(
                type = TransactionType.EXPENSE,
                accounts = current.accounts,
                categories = current.categories,
                periodId = activePeriodId,
                activePeriod = activePeriod
            )
            localState.update {
                it.copy(isFormOpen = true, form = defaultForm, errorMessage = null, selectedTransaction = null)
            }
        }
    }

    fun openPrefilledSalaryForm() {
        viewModelScope.launch {
            val settings = settingsRepository.getSettings()
            val periods = periodRepository.getAllPeriods()
            val current = uiState.value
            val activePeriodId = settings.activePeriodId ?: periods.lastOrNull()?.id ?: periods.firstOrNull()?.id.orEmpty()
            val activePeriod = periods.firstOrNull { it.id == activePeriodId } ?: periods.lastOrNull()

            val salaryCat = current.categories.firstOrNull { it.name.contains("Gaji", ignoreCase = true) }
                ?: current.categories.firstOrNull { it.transactionType == TransactionType.INCOME }
            val bankAcc = current.accounts.firstOrNull { it.code == "102" }
                ?: current.accounts.firstOrNull { it.code == "101" }
                ?: current.accounts.firstOrNull()
            val revAcc = current.accounts.firstOrNull { it.code == "401" }
                ?: current.accounts.firstOrNull { it.type == com.ganz.neraca.domain.model.AccountType.REVENUE }
                ?: current.accounts.firstOrNull()

            val defaultDate = calculateDefaultDateForPeriod(activePeriod)

            localState.update {
                it.copy(
                    isFormOpen = true,
                    errorMessage = null,
                    selectedTransaction = null,
                    form = TransactionFormState(
                        type = TransactionType.INCOME,
                        date = defaultDate,
                        amountText = "12000000",
                        description = "Gaji Bulan Ini",
                        notes = "Tutorial Posting Gaji",
                        categoryId = salaryCat?.id,
                        debitAccountId = bankAcc?.id.orEmpty(),
                        creditAccountId = revAcc?.id.orEmpty(),
                        periodId = activePeriodId
                    )
                )
            }
        }
    }

    fun openEditForm(tx: Transaction) {
        if (tx.status != TransactionStatus.DRAFT) {
            localState.update {
                it.copy(errorMessage = "Transaksi yang sudah diposting tidak dapat diubah. Gunakan jurnal koreksi.")
            }
            return
        }
        localState.update {
            it.copy(
                selectedTransaction = null,
                isFormOpen = true,
                errorMessage = null,
                form = TransactionFormState(
                    editingId = tx.id,
                    type = tx.type,
                    date = tx.date,
                    amountText = tx.amount.toString(),
                    description = tx.description,
                    notes = tx.notes,
                    categoryId = tx.categoryId,
                    debitAccountId = tx.debitAccountId,
                    creditAccountId = tx.creditAccountId,
                    periodId = tx.periodId
                )
            )
        }
    }

    fun closeForm() {
        localState.update { it.copy(isFormOpen = false, errorMessage = null) }
    }

    fun updateFormType(type: TransactionType) {
        val current = uiState.value
        val updated = defaultFormForType(
            type = type,
            accounts = current.accounts,
            categories = current.categories,
            periodId = localState.value.form.periodId.ifBlank { current.activePeriodId }
        ).copy(
            editingId = localState.value.form.editingId,
            date = localState.value.form.date,
            amountText = localState.value.form.amountText,
            description = localState.value.form.description,
            notes = localState.value.form.notes
        )
        localState.update { it.copy(form = updated) }
    }

    fun updateFormDate(date: LocalDate) {
        localState.update { it.copy(form = it.form.copy(date = date)) }
    }

    fun updateFormAmount(amountText: String) {
        val digitsOnly = amountText.filter { it.isDigit() }
        localState.update { it.copy(form = it.form.copy(amountText = digitsOnly)) }
    }

    fun updateFormDescription(desc: String) {
        localState.update { it.copy(form = it.form.copy(description = desc)) }
    }

    fun updateFormNotes(notes: String) {
        localState.update { it.copy(form = it.form.copy(notes = notes)) }
    }

    fun updateFormCategory(category: Category) {
        val form = localState.value.form
        val defaultAcc = category.defaultAccountId
        val updated = when (form.type) {
            TransactionType.INCOME -> form.copy(
                categoryId = category.id,
                creditAccountId = defaultAcc ?: form.creditAccountId
            )
            TransactionType.EXPENSE -> form.copy(
                categoryId = category.id,
                debitAccountId = defaultAcc ?: form.debitAccountId
            )
            else -> form.copy(categoryId = category.id)
        }
        localState.update { it.copy(form = updated) }
    }

    fun updateFormDebitAccount(accountId: String) {
        localState.update { it.copy(form = it.form.copy(debitAccountId = accountId)) }
    }

    fun updateFormCreditAccount(accountId: String) {
        localState.update { it.copy(form = it.form.copy(creditAccountId = accountId)) }
    }

    fun updateFormPeriod(periodId: String) {
        localState.update { it.copy(form = it.form.copy(periodId = periodId)) }
    }

    fun saveTransaction(postImmediately: Boolean) {
        val form = localState.value.form
        val amount = form.amountText.toLongOrNull() ?: 0L
        val tx = Transaction(
            id = form.editingId ?: UUID.randomUUID().toString(),
            date = form.date,
            type = form.type,
            amount = amount,
            description = form.description.trim(),
            categoryId = form.categoryId,
            debitAccountId = form.debitAccountId,
            creditAccountId = form.creditAccountId,
            periodId = form.periodId.ifBlank { uiState.value.activePeriodId },
            status = if (postImmediately) TransactionStatus.POSTED else TransactionStatus.DRAFT,
            notes = form.notes.trim()
        )

        viewModelScope.launch {
            val result = saveTransactionUseCase(tx, postImmediately)
            if (result.isSuccess) {
                localState.update {
                    it.copy(
                        isFormOpen = false,
                        errorMessage = null,
                        infoMessage = if (postImmediately) "Transaksi berhasil diposting ke jurnal." else "Transaksi disimpan sebagai draft."
                    )
                }
            } else {
                localState.update {
                    it.copy(errorMessage = result.exceptionOrNull()?.message ?: "Gagal menyimpan transaksi.")
                }
            }
        }
    }

    fun postDraft(transactionId: String) {
        viewModelScope.launch {
            val result = postDraftTransactionUseCase(transactionId)
            if (result.isSuccess) {
                localState.update {
                    it.copy(
                        selectedTransaction = null,
                        infoMessage = "Draft transaksi berhasil diposting ke jurnal."
                    )
                }
            } else {
                localState.update {
                    it.copy(errorMessage = result.exceptionOrNull()?.message ?: "Gagal memposting transaksi.")
                }
            }
        }
    }

    fun deleteDraft(transactionId: String) {
        viewModelScope.launch {
            val result = deleteDraftTransactionUseCase(transactionId)
            if (result.isSuccess) {
                localState.update {
                    it.copy(
                        selectedTransaction = null,
                        infoMessage = "Draft transaksi berhasil dihapus."
                    )
                }
            } else {
                localState.update {
                    it.copy(errorMessage = result.exceptionOrNull()?.message ?: "Gagal menghapus transaksi.")
                }
            }
        }
    }

    fun clearMessages() {
        localState.update { it.copy(errorMessage = null, infoMessage = null) }
    }

    private fun defaultFormForType(
        type: TransactionType,
        accounts: List<Account>,
        categories: List<Category>,
        periodId: String,
        activePeriod: AccountingPeriod? = null
    ): TransactionFormState {
        val cashAcc = accounts.firstOrNull { it.code == "101" } ?: accounts.firstOrNull()
        val bankAcc = accounts.firstOrNull { it.code == "102" } ?: cashAcc
        val matchingCats = categories.filter { it.transactionType == type }
        val firstCat = matchingCats.firstOrNull()
        val revAcc = accounts.firstOrNull { it.code == "401" } ?: accounts.firstOrNull { it.type == com.ganz.neraca.domain.model.AccountType.REVENUE }
        val expAcc = accounts.firstOrNull { it.code == "501" } ?: accounts.firstOrNull { it.type == com.ganz.neraca.domain.model.AccountType.EXPENSE }

        val (debitId, creditId) = when (type) {
            TransactionType.INCOME -> (cashAcc?.id.orEmpty()) to (firstCat?.defaultAccountId ?: revAcc?.id.orEmpty())
            TransactionType.EXPENSE -> (firstCat?.defaultAccountId ?: expAcc?.id.orEmpty()) to (cashAcc?.id.orEmpty())
            TransactionType.TRANSFER -> (bankAcc?.id.orEmpty()) to (cashAcc?.id.orEmpty())
            TransactionType.ADJUSTMENT -> (cashAcc?.id.orEmpty()) to (accounts.firstOrNull { it.code == "301" }?.id ?: bankAcc?.id.orEmpty())
        }

        val defaultDate = calculateDefaultDateForPeriod(activePeriod)

        return TransactionFormState(
            type = type,
            date = defaultDate,
            categoryId = firstCat?.id,
            debitAccountId = debitId,
            creditAccountId = creditId,
            periodId = periodId
        )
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
