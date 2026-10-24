package com.bebshaos.app.ui.khata

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.bebshaos.app.data.local.SecureStorage
import com.bebshaos.app.domain.model.AppPaymentMethod
import com.bebshaos.app.domain.model.Branch
import com.bebshaos.app.domain.model.CustomerKhata
import com.bebshaos.app.domain.model.PaymentRecord
import com.bebshaos.app.domain.repository.FinanceRepository
import com.bebshaos.app.domain.repository.SalesRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.util.UUID

data class KhataUiState(
    val isLoading: Boolean = false,
    val khata: CustomerKhata? = null,
    val payments: List<PaymentRecord> = emptyList(),
    val errorMessage: String? = null,
    val isPaymentDialogVisible: Boolean = false,
    val isSubmittingPayment: Boolean = false,
    val paymentSuccessMessage: String? = null,
    val paymentAmount: String = "",
    val selectedMethod: AppPaymentMethod = AppPaymentMethod.CASH,
    val paymentReference: String = "",
    val paymentNote: String = "",
    val activeIdempotencyKey: String = UUID.randomUUID().toString(),
    val branches: List<Branch> = emptyList(),
    val selectedBranchId: String? = null,
    val selectedSaleId: String? = null,
    val selectedSaleEntryNumber: String? = null
)

class KhataViewModel(
    val customerId: String,
    val customerName: String,
    private val financeRepository: FinanceRepository,
    private val salesRepository: SalesRepository,
    private val secureStorage: SecureStorage
) : ViewModel() {

    private val _uiState = MutableStateFlow(KhataUiState())
    val uiState: StateFlow<KhataUiState> = _uiState.asStateFlow()

    init {
        loadBranches()
        loadKhata()
        loadPayments()
    }

    fun loadBranches() {
        val orgId = secureStorage.getActiveOrganizationId() ?: return
        viewModelScope.launch {
            salesRepository.getBranches(orgId).onSuccess { list ->
                _uiState.update { state ->
                    val defaultBranch = list.firstOrNull { it.isDefault }?.id ?: list.firstOrNull()?.id
                    state.copy(branches = list, selectedBranchId = defaultBranch)
                }
            }
        }
    }

    fun loadKhata() {
        val orgId = secureStorage.getActiveOrganizationId()
        if (orgId == null) {
            _uiState.update { it.copy(errorMessage = "No active organization selected.") }
            return
        }

        _uiState.update { it.copy(isLoading = true, errorMessage = null) }
        viewModelScope.launch {
            financeRepository.getCustomerKhata(
                organizationId = orgId,
                customerId = customerId
            ).onSuccess { khata ->
                _uiState.update { it.copy(isLoading = false, khata = khata) }
            }.onFailure { err ->
                _uiState.update { it.copy(isLoading = false, errorMessage = err.message ?: "Failed to load Khata") }
            }
        }
    }

    fun loadPayments() {
        val orgId = secureStorage.getActiveOrganizationId() ?: return
        viewModelScope.launch {
            financeRepository.getCustomerPayments(orgId, customerId).onSuccess { list ->
                _uiState.update { it.copy(payments = list) }
            }
        }
    }

    fun showPaymentDialog(saleId: String? = null, saleEntryNumber: String? = null, suggestedAmount: BigDecimal? = null) {
        val defaultAmount = suggestedAmount 
            ?: _uiState.value.khata?.outstanding?.takeIf { it > BigDecimal.ZERO }

        _uiState.update {
            it.copy(
                isPaymentDialogVisible = true,
                paymentSuccessMessage = null,
                errorMessage = null,
                paymentAmount = defaultAmount?.let { amt ->
                    if (amt.remainder(BigDecimal.ONE).compareTo(BigDecimal.ZERO) == 0) {
                        amt.toBigInteger().toString()
                    } else {
                        amt.stripTrailingZeros().toPlainString()
                    }
                } ?: "",
                paymentReference = "",
                paymentNote = if (saleEntryNumber != null) "Payment for $saleEntryNumber" else "",
                selectedSaleId = saleId,
                selectedSaleEntryNumber = saleEntryNumber,
                activeIdempotencyKey = UUID.randomUUID().toString()
            )
        }
    }

    fun dismissPaymentDialog() {
        _uiState.update { it.copy(isPaymentDialogVisible = false, selectedSaleId = null, selectedSaleEntryNumber = null) }
    }

    fun onPaymentAmountChanged(amount: String) {
        _uiState.update { it.copy(paymentAmount = amount) }
    }

    fun onPaymentMethodChanged(method: AppPaymentMethod) {
        _uiState.update { it.copy(selectedMethod = method) }
    }

    fun onPaymentReferenceChanged(ref: String) {
        _uiState.update { it.copy(paymentReference = ref) }
    }

    fun onPaymentNoteChanged(note: String) {
        _uiState.update { it.copy(paymentNote = note) }
    }

    fun onBranchSelected(branchId: String) {
        _uiState.update { it.copy(selectedBranchId = branchId) }
    }

    fun submitPayment() {
        val currentState = _uiState.value
        if (currentState.isSubmittingPayment) return

        val orgId = secureStorage.getActiveOrganizationId() ?: run {
            _uiState.update { it.copy(errorMessage = "No active organization found.") }
            return
        }

        val branchId = currentState.selectedBranchId ?: run {
            _uiState.update { it.copy(errorMessage = "Please select a branch.") }
            return
        }

        val amountVal = currentState.paymentAmount.toDoubleOrNull()
        if (amountVal == null || amountVal <= 0.0) {
            _uiState.update { it.copy(errorMessage = "Please enter a valid amount greater than 0.") }
            return
        }

        val maxDue = currentState.khata?.outstanding ?: BigDecimal.ZERO
        val amountBigDecimal = BigDecimal(currentState.paymentAmount)

        if (maxDue > BigDecimal.ZERO && amountBigDecimal > maxDue) {
            _uiState.update {
                it.copy(errorMessage = "বকেয়া পরিমাণের (৳ $maxDue) চেয়ে বেশি জমা দেওয়া যাবে না।")
            }
            return
        }

        _uiState.update { it.copy(isSubmittingPayment = true, errorMessage = null) }

        viewModelScope.launch {
            // If a specific sale was selected, allocate directly to that sale
            // Otherwise, fetch customer unpaid sales to sequentially allocate payment, exactly like the web dashboard
            val allocations: List<Pair<String, BigDecimal>> = if (currentState.selectedSaleId != null) {
                listOf(Pair(currentState.selectedSaleId, amountBigDecimal))
            } else {
                val salesResult = salesRepository.getSales(
                    organizationId = orgId,
                    customerId = customerId,
                    limit = 50
                )
                val unpaidSales = salesResult.getOrNull()?.filter { sale ->
                    sale.dueAmount > BigDecimal.ZERO
                } ?: emptyList()

                var remaining = amountBigDecimal
                val allocList = mutableListOf<Pair<String, BigDecimal>>()
                for (sale in unpaidSales) {
                    if (remaining <= BigDecimal.ZERO) break
                    val due = sale.dueAmount
                    if (due <= BigDecimal.ZERO) continue
                    val alloc = remaining.min(due)
                    allocList.add(Pair(sale.id, alloc))
                    remaining = remaining.subtract(alloc)
                }

                // If remaining amount could not be fully consumed by existing unpaid sales,
                // allocate the remaining to the first unpaid sale (or fallback to any sale for this customer)
                if (remaining > BigDecimal.ZERO && allocList.isNotEmpty()) {
                    val first = allocList[0]
                    allocList[0] = Pair(first.first, first.second.add(remaining))
                } else if (allocList.isEmpty() && unpaidSales.isNotEmpty()) {
                    allocList.add(Pair(unpaidSales[0].id, amountBigDecimal))
                }
                allocList
            }

            if (allocations.isEmpty()) {
                _uiState.update {
                    it.copy(
                        isSubmittingPayment = false,
                        errorMessage = "এই কাস্টমারের কোনো বাকি সেল (Unpaid Sale) পাওয়া যায়নি।"
                    )
                }
                return@launch
            }

            financeRepository.collectCustomerPayment(
                organizationId = orgId,
                branchId = branchId,
                customerId = customerId,
                amount = amountBigDecimal,
                method = currentState.selectedMethod.apiValue,
                reference = currentState.paymentReference.ifBlank { null },
                note = currentState.paymentNote.ifBlank { null },
                saleId = null,
                idempotencyKey = currentState.activeIdempotencyKey,
                allocations = allocations
            ).onSuccess { payment ->
                _uiState.update {
                    it.copy(
                        isSubmittingPayment = false,
                        isPaymentDialogVisible = false,
                        paymentSuccessMessage = "Payment of ৳${payment.amount} recorded (${payment.paymentNumber})",
                        selectedSaleId = null,
                        selectedSaleEntryNumber = null,
                        activeIdempotencyKey = UUID.randomUUID().toString()
                    )
                }
                // Refresh Khata and Payments
                loadKhata()
                loadPayments()
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isSubmittingPayment = false,
                        errorMessage = err.message ?: "Payment collection failed"
                    )
                }
            }
        }
    }

    class Factory(
        private val customerId: String,
        private val customerName: String,
        private val financeRepository: FinanceRepository,
        private val salesRepository: SalesRepository,
        private val secureStorage: SecureStorage
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return KhataViewModel(
                customerId = customerId,
                customerName = customerName,
                financeRepository = financeRepository,
                salesRepository = salesRepository,
                secureStorage = secureStorage
            ) as T
        }
    }
}
