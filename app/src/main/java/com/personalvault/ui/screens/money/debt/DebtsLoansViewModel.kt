package com.personalvault.ui.screens.money.debt

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.personalvault.data.local.entity.AccountEntity
import com.personalvault.data.local.entity.DebtLoanEntity
import com.personalvault.data.local.model.DebtDirection
import com.personalvault.data.repository.MoneyRepository
import com.personalvault.ui.screens.money.MoneyFormatter
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

enum class DebtFilterTab(val label: String) {
    ALL("All"),
    LENT("I lent"),
    BORROWED("I borrowed")
}

data class DebtItemUiModel(
    val id: Long,
    val direction: DebtDirection,
    val personName: String,
    val principalAmount: Double,
    val repaidAmount: Double,
    val remainingAmount: Double,
    val progressFraction: Float,
    val principalFormatted: String,
    val repaidFormatted: String,
    val remainingFormatted: String,
    val accountId: Long?,
    val accountName: String?,
    val createdDateLabel: String,
    val dueDateLabel: String?,
    val isOverdue: Boolean,
    val note: String?,
    val isSettled: Boolean
)

data class DebtsLoansUiState(
    val selectedFilter: DebtFilterTab = DebtFilterTab.ALL,
    val primaryCurrency: String = "INR",
    val totalLentActive: Double = 0.0,
    val totalBorrowedActive: Double = 0.0,
    val totalLentFormatted: String = "",
    val totalBorrowedFormatted: String = "",
    val netDebtPositionFormatted: String = "",
    val isNetPositive: Boolean = true,
    val allItems: List<DebtItemUiModel> = emptyList(),
    val accounts: List<AccountEntity> = emptyList(),
    val repaymentTarget: DebtItemUiModel? = null,
    val pendingDeleteTarget: DebtItemUiModel? = null
) {
    val displayedItems: List<DebtItemUiModel>
        get() = when (selectedFilter) {
            DebtFilterTab.ALL -> allItems
            DebtFilterTab.LENT -> allItems.filter { it.direction == DebtDirection.LENT }
            DebtFilterTab.BORROWED -> allItems.filter { it.direction == DebtDirection.BORROWED }
        }
}

private data class DebtsControlsState(
    val selectedFilter: DebtFilterTab = DebtFilterTab.ALL,
    val repaymentTargetId: Long? = null,
    val pendingDeleteTarget: DebtItemUiModel? = null
)

class DebtsLoansViewModel(
    private val moneyRepository: MoneyRepository
) : ViewModel() {

    private val controls = MutableStateFlow(DebtsControlsState())

    private val dateFormatter = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH)

    val uiState: StateFlow<DebtsLoansUiState> = combine(
        moneyRepository.getAllDebtsStream(),
        moneyRepository.getAllAccountsStream(),
        controls
    ) { debts, accounts, ctrl ->
        val currency = accounts.firstOrNull()?.currency?.takeIf { it.isNotBlank() } ?: "INR"
        val accountsById = accounts.associateBy { it.id }
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)

        var totalLentActive = 0.0
        var totalBorrowedActive = 0.0

        val mappedItems = debts
            .sortedWith(
                compareBy<DebtLoanEntity> { it.isSettled || (it.principalAmount - it.repaidAmount) <= 0.005 }
                    .thenBy { it.dueDate ?: Long.MAX_VALUE }
                    .thenByDescending { it.createdAt }
            )
            .map { debt ->
                val remaining = (debt.principalAmount - debt.repaidAmount).coerceAtLeast(0.0)
                val effectivelySettled = debt.isSettled || remaining <= 0.005
                if (!effectivelySettled) {
                    when (debt.direction) {
                        DebtDirection.LENT -> totalLentActive += remaining
                        DebtDirection.BORROWED -> totalBorrowedActive += remaining
                    }
                }
                val progress = if (debt.principalAmount > 0.0) {
                    (debt.repaidAmount / debt.principalAmount).toFloat().coerceIn(0f, 1f)
                } else {
                    1f
                }
                val createdDate = Instant.ofEpochMilli(debt.createdAt).atZone(zone).toLocalDate()
                val dueLocalDate = debt.dueDate?.let { Instant.ofEpochMilli(it).atZone(zone).toLocalDate() }
                val isOverdue = !effectivelySettled && dueLocalDate != null && dueLocalDate.isBefore(today)

                DebtItemUiModel(
                    id = debt.id,
                    direction = debt.direction,
                    personName = debt.personName,
                    principalAmount = debt.principalAmount,
                    repaidAmount = debt.repaidAmount,
                    remainingAmount = remaining,
                    progressFraction = progress,
                    principalFormatted = MoneyFormatter.formatCurrency(debt.principalAmount, currency),
                    repaidFormatted = MoneyFormatter.formatCurrency(debt.repaidAmount, currency),
                    remainingFormatted = MoneyFormatter.formatCurrency(remaining, currency),
                    accountId = debt.accountId,
                    accountName = debt.accountId?.let { accountsById[it]?.name },
                    createdDateLabel = createdDate.format(dateFormatter),
                    dueDateLabel = dueLocalDate?.let { "Due ${it.format(dateFormatter)}" },
                    isOverdue = isOverdue,
                    note = debt.note?.takeIf { it.isNotBlank() },
                    isSettled = effectivelySettled
                )
            }

        val net = totalLentActive - totalBorrowedActive
        val repaymentTarget = ctrl.repaymentTargetId?.let { id ->
            mappedItems.firstOrNull { it.id == id }
        }

        DebtsLoansUiState(
            selectedFilter = ctrl.selectedFilter,
            primaryCurrency = currency,
            totalLentActive = totalLentActive,
            totalBorrowedActive = totalBorrowedActive,
            totalLentFormatted = MoneyFormatter.formatCurrency(totalLentActive, currency),
            totalBorrowedFormatted = MoneyFormatter.formatCurrency(totalBorrowedActive, currency),
            netDebtPositionFormatted = MoneyFormatter.formatSignedDelta(net, currency),
            isNetPositive = net >= 0.0,
            allItems = mappedItems,
            accounts = accounts,
            repaymentTarget = repaymentTarget,
            pendingDeleteTarget = ctrl.pendingDeleteTarget
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = DebtsLoansUiState()
    )

    fun onSelectFilter(filter: DebtFilterTab) {
        controls.update { it.copy(selectedFilter = filter) }
    }

    fun onOpenRepaymentSheet(debtId: Long) {
        controls.update { it.copy(repaymentTargetId = debtId) }
    }

    fun onDismissRepaymentSheet() {
        controls.update { it.copy(repaymentTargetId = null) }
    }

    fun onConfirmRepayment(debtId: Long, amount: Double, accountId: Long?) {
        if (amount <= 0.0) return
        viewModelScope.launch {
            moneyRepository.recordDebtRepayment(
                debtId = debtId,
                paymentAmount = amount,
                accountId = accountId
            )
            controls.update { it.copy(repaymentTargetId = null) }
        }
    }

    fun onMarkSettled(debtId: Long) {
        viewModelScope.launch {
            val debt = moneyRepository.getDebtById(debtId) ?: return@launch
            moneyRepository.updateDebt(
                debt.copy(
                    repaidAmount = debt.principalAmount,
                    isSettled = true
                )
            )
        }
    }

    fun onRequestDelete(item: DebtItemUiModel) {
        controls.update { it.copy(pendingDeleteTarget = item) }
    }

    fun onDismissDelete() {
        controls.update { it.copy(pendingDeleteTarget = null) }
    }

    fun onConfirmDelete() {
        val target = controls.value.pendingDeleteTarget ?: return
        viewModelScope.launch {
            moneyRepository.deleteDebtById(target.id)
            controls.update { it.copy(pendingDeleteTarget = null) }
        }
    }

    companion object {
        fun provideFactory(moneyRepository: MoneyRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return DebtsLoansViewModel(moneyRepository) as T
                }
            }
    }
}

