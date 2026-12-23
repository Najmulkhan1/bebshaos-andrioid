package com.bebshaos.app.ui.subscription

import com.bebshaos.app.data.local.SecureStorage
import com.bebshaos.app.domain.model.BillingCycle
import com.bebshaos.app.domain.model.BillingInvoice
import com.bebshaos.app.domain.model.BillingPlan
import com.bebshaos.app.domain.model.CheckoutSession
import com.bebshaos.app.domain.model.CurrentSubscription
import com.bebshaos.app.domain.model.ManualPaymentProvider
import com.bebshaos.app.domain.repository.OperationsRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.math.BigDecimal

@OptIn(ExperimentalCoroutinesApi::class)
class SubscriptionViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val repository: OperationsRepository = mockk(relaxed = true)
    private val secureStorage: SecureStorage = mockk(relaxed = true)

    private val pro = BillingPlan(
        "PRO", "Pro", null, BigDecimal("990"), BigDecimal("5400"), BigDecimal("9900"), "BDT", 3, 5, 1000
    )
    private val pendingInvoice = BillingInvoice(
        "inv-1", "INV-1", "Pro", "MONTHLY", BigDecimal("990"), "BDT", "PENDING", null, null, null, null, null
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        every { secureStorage.getActiveOrganizationId() } returns "org-1"
        coEvery { repository.getCurrentSubscription("org-1") } returns
            Result.success(CurrentSubscription("FREE", "Free", "ACTIVE", "MONTHLY", null, false, null))
        coEvery { repository.getPlans() } returns Result.success(listOf(pro))
        coEvery { repository.getBillingInvoices("org-1") } returns Result.success(listOf(pendingInvoice))
        coEvery { repository.getUsage("org-1") } returns Result.success(emptyList())
    }

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `loads plans, invoices and pending invoices`() = runTest {
        val vm = SubscriptionViewModel(repository, secureStorage)
        advanceUntilIdle()

        assertEquals(listOf(pro), vm.uiState.value.plans)
        assertEquals(listOf(pendingInvoice), vm.uiState.value.pendingInvoices)
        assertFalse(vm.uiState.value.canCancel) // free plan
    }

    @Test
    fun `PerPay checkout exposes the hosted URL once`() = runTest {
        coEvery { repository.startPlanCheckout("org-1", "PRO", BillingCycle.YEARLY) } returns
            Result.success(CheckoutSession("https://pay.example/c/1", "INV-2", BigDecimal("9900")))
        val vm = SubscriptionViewModel(repository, secureStorage)
        advanceUntilIdle()
        vm.selectCycle(BillingCycle.YEARLY)
        vm.payPlanWithPerPay(pro)
        advanceUntilIdle()

        assertEquals("https://pay.example/c/1", vm.uiState.value.checkoutUrl)
        vm.onCheckoutOpened()
        assertNull(vm.uiState.value.checkoutUrl)
    }

    @Test
    fun `manual payment needs a transaction id`() = runTest {
        val vm = SubscriptionViewModel(repository, secureStorage)
        advanceUntilIdle()
        vm.startManualInvoicePayment(pendingInvoice)
        vm.submitManualPayment()
        advanceUntilIdle()

        assertEquals("ট্রানজেকশন আইডি লিখুন", vm.uiState.value.manualError)
        coVerify(exactly = 0) { repository.submitManualInvoicePayment(any(), any(), any(), any()) }
    }

    @Test
    fun `manual payment submits provider and txn id and explains invoice stays pending`() = runTest {
        coEvery { repository.submitManualInvoicePayment("org-1", "inv-1", ManualPaymentProvider.NAGAD, "TX999") } returns Result.success(Unit)
        val vm = SubscriptionViewModel(repository, secureStorage)
        advanceUntilIdle()
        vm.startManualInvoicePayment(pendingInvoice)
        vm.onManualProviderChange(ManualPaymentProvider.NAGAD)
        vm.onManualTransactionIdChange("TX999")
        vm.submitManualPayment()
        advanceUntilIdle()

        assertNull(vm.uiState.value.manualTarget)
        assertTrue(vm.uiState.value.message!!.contains("PENDING"))
    }

    @Test
    fun `manual plan payment uses the cycle chosen when the dialog opened`() = runTest {
        coEvery { repository.submitManualPlanPayment(any(), any(), any(), any(), any()) } returns Result.success(Unit)
        val vm = SubscriptionViewModel(repository, secureStorage)
        advanceUntilIdle()
        vm.selectCycle(BillingCycle.SIX_MONTHS)
        vm.startManualPlanPayment(pro)
        vm.selectCycle(BillingCycle.MONTHLY)
        vm.onManualTransactionIdChange("TX1234")
        vm.submitManualPayment()
        advanceUntilIdle()

        coVerify { repository.submitManualPlanPayment("org-1", "PRO", BillingCycle.SIX_MONTHS, ManualPaymentProvider.BKASH, "TX1234") }
    }
}
