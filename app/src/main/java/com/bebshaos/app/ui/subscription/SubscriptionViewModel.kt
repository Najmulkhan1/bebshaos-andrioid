package com.bebshaos.app.ui.subscription

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.bebshaos.app.data.local.SecureStorage
import com.bebshaos.app.domain.model.BillingCycle
import com.bebshaos.app.domain.model.BillingInvoice
import com.bebshaos.app.domain.model.BillingPlan
import com.bebshaos.app.domain.model.CurrentSubscription
import com.bebshaos.app.domain.model.ManualPaymentProvider
import com.bebshaos.app.domain.model.UsageMetric
import com.bebshaos.app.domain.repository.OperationsRepository
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** What a manual payment is for: a new plan, or an existing pending invoice. */
sealed interface ManualPaymentTarget {
    data class Plan(val plan: BillingPlan, val cycle: BillingCycle) : ManualPaymentTarget
    data class Invoice(val invoice: BillingInvoice) : ManualPaymentTarget
}

data class SubscriptionUiState(
    val isLoading: Boolean = false,
    val subscription: CurrentSubscription? = null,
    val usage: List<UsageMetric> = emptyList(),
    val plans: List<BillingPlan> = emptyList(),
    val invoices: List<BillingInvoice> = emptyList(),
    val cycle: BillingCycle = BillingCycle.MONTHLY,
    val errorMessage: String? = null,
    val message: String? = null,
    val isWorking: Boolean = false,
    /** Hosted PerPay checkout to open in the browser; cleared once opened. */
    val checkoutUrl: String? = null,
    val manualTarget: ManualPaymentTarget? = null,
    val manualProvider: ManualPaymentProvider = ManualPaymentProvider.BKASH,
    val manualTransactionId: String = "",
    val manualError: String? = null,
    val isCancelDialogVisible: Boolean = false
) {
    val pendingInvoices: List<BillingInvoice> get() = invoices.filter { it.isPending || it.isFailed }
    val canReactivate: Boolean get() = subscription?.cancelAtPeriodEnd == true
    val canCancel: Boolean
        get() = subscription != null && !subscription.cancelAtPeriodEnd &&
            !subscription.status.equals("CANCELLED", true) && subscription.planCode?.equals("FREE", true) != true
}

class SubscriptionViewModel(
    private val operationsRepository: OperationsRepository,
    private val secureStorage: SecureStorage
) : ViewModel() {

    private val _uiState = MutableStateFlow(SubscriptionUiState())
    val uiState: StateFlow<SubscriptionUiState> = _uiState.asStateFlow()

    init {
        loadUsage()
    }

    /** Loads subscription, usage, plans and invoices together. */
    fun loadUsage() {
        val orgId = secureStorage.getActiveOrganizationId() ?: return
        _uiState.update { it.copy(isLoading = true, errorMessage = null) }
        viewModelScope.launch {
            val usage = async { operationsRepository.getUsage(orgId) }
            val plans = async { operationsRepository.getPlans() }
            val invoices = async { operationsRepository.getBillingInvoices(orgId) }
            val subscription = operationsRepository.getCurrentSubscription(orgId)
            _uiState.update {
                it.copy(
                    isLoading = false,
                    subscription = subscription.getOrNull() ?: it.subscription,
                    usage = usage.await().getOrDefault(it.usage),
                    plans = plans.await().getOrDefault(it.plans),
                    invoices = invoices.await().getOrDefault(it.invoices),
                    errorMessage = subscription.exceptionOrNull()?.message
                )
            }
        }
    }

    fun selectCycle(cycle: BillingCycle) = _uiState.update { it.copy(cycle = cycle) }

    fun isCurrentPlan(plan: BillingPlan): Boolean = _uiState.value.subscription?.planCode.equals(plan.code, true)

    // ─── PerPay hosted checkout ──────────────────────────────────────────────

    fun payPlanWithPerPay(plan: BillingPlan) {
        val orgId = secureStorage.getActiveOrganizationId() ?: return
        _uiState.update { it.copy(isWorking = true) }
        viewModelScope.launch {
            operationsRepository.startPlanCheckout(orgId, plan.code, _uiState.value.cycle)
                .onSuccess { session -> _uiState.update { it.copy(isWorking = false, checkoutUrl = session.checkoutUrl) } }
                .onFailure { e -> _uiState.update { it.copy(isWorking = false, message = e.message) } }
        }
    }

    fun payInvoiceWithPerPay(invoice: BillingInvoice) {
        val orgId = secureStorage.getActiveOrganizationId() ?: return
        _uiState.update { it.copy(isWorking = true) }
        viewModelScope.launch {
            operationsRepository.startInvoiceCheckout(orgId, invoice.id)
                .onSuccess { session -> _uiState.update { it.copy(isWorking = false, checkoutUrl = session.checkoutUrl) } }
                .onFailure { e -> _uiState.update { it.copy(isWorking = false, message = e.message) } }
        }
    }

    /** Called by the screen after it has handed the URL to the browser. */
    fun onCheckoutOpened() = _uiState.update {
        it.copy(checkoutUrl = null, message = "পেমেন্ট শেষ করে অ্যাপে ফিরে এলে স্ট্যাটাস আপডেট হবে")
    }

    // ─── Manual payment: only a transaction ID is recorded; invoice stays PENDING ──

    fun startManualPlanPayment(plan: BillingPlan) = _uiState.update {
        it.copy(manualTarget = ManualPaymentTarget.Plan(plan, it.cycle), manualTransactionId = "", manualError = null)
    }

    fun startManualInvoicePayment(invoice: BillingInvoice) = _uiState.update {
        it.copy(manualTarget = ManualPaymentTarget.Invoice(invoice), manualTransactionId = "", manualError = null)
    }

    fun onManualProviderChange(provider: ManualPaymentProvider) = _uiState.update { it.copy(manualProvider = provider) }
    fun onManualTransactionIdChange(text: String) = _uiState.update { it.copy(manualTransactionId = text, manualError = null) }
    fun dismissManualPayment() = _uiState.update { it.copy(manualTarget = null) }

    fun submitManualPayment() {
        val orgId = secureStorage.getActiveOrganizationId() ?: return
        val s = _uiState.value
        val target = s.manualTarget ?: return
        if (s.manualTransactionId.isBlank()) {
            _uiState.update { it.copy(manualError = "ট্রানজেকশন আইডি লিখুন") }
            return
        }
        _uiState.update { it.copy(isWorking = true, manualError = null) }
        viewModelScope.launch {
            val result = when (target) {
                is ManualPaymentTarget.Plan -> operationsRepository.submitManualPlanPayment(
                    orgId, target.plan.code, target.cycle, s.manualProvider, s.manualTransactionId
                )
                is ManualPaymentTarget.Invoice -> operationsRepository.submitManualInvoicePayment(
                    orgId, target.invoice.id, s.manualProvider, s.manualTransactionId
                )
            }
            result.onSuccess {
                _uiState.update {
                    it.copy(
                        isWorking = false,
                        manualTarget = null,
                        message = "ট্রানজেকশন আইডি জমা হয়েছে। যাচাইয়ের পর প্ল্যান চালু হবে, ততক্ষণ ইনভয়েস PENDING থাকবে।"
                    )
                }
                loadUsage()
            }.onFailure { e -> _uiState.update { it.copy(isWorking = false, manualError = e.message) } }
        }
    }

    // ─── Cancel / reactivate ─────────────────────────────────────────────────

    fun showCancelDialog() = _uiState.update { it.copy(isCancelDialogVisible = true) }
    fun dismissCancelDialog() = _uiState.update { it.copy(isCancelDialogVisible = false) }

    fun cancelSubscription(reason: String) {
        val orgId = secureStorage.getActiveOrganizationId() ?: return
        _uiState.update { it.copy(isWorking = true) }
        viewModelScope.launch {
            operationsRepository.cancelSubscription(orgId, reason)
                .onSuccess {
                    _uiState.update { it.copy(isWorking = false, isCancelDialogVisible = false, message = "মেয়াদ শেষে সাবস্ক্রিপশন বন্ধ হবে") }
                    loadUsage()
                }
                .onFailure { e -> _uiState.update { it.copy(isWorking = false, isCancelDialogVisible = false, message = e.message) } }
        }
    }

    fun reactivate() {
        val orgId = secureStorage.getActiveOrganizationId() ?: return
        _uiState.update { it.copy(isWorking = true) }
        viewModelScope.launch {
            operationsRepository.reactivateSubscription(orgId)
                .onSuccess {
                    _uiState.update { it.copy(isWorking = false, message = "সাবস্ক্রিপশন আবার চালু হয়েছে") }
                    loadUsage()
                }
                .onFailure { e -> _uiState.update { it.copy(isWorking = false, message = e.message) } }
        }
    }

    fun consumeMessage() = _uiState.update { it.copy(message = null) }

    class Factory(
        private val operationsRepository: OperationsRepository,
        private val secureStorage: SecureStorage
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return SubscriptionViewModel(operationsRepository, secureStorage) as T
        }
    }
}
