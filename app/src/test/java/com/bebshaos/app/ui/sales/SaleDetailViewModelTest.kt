package com.bebshaos.app.ui.sales

import com.bebshaos.app.data.local.SecureStorage
import com.bebshaos.app.domain.model.ReturnSettlement
import com.bebshaos.app.domain.model.SaleDetail
import com.bebshaos.app.domain.model.SaleDetailLine
import com.bebshaos.app.domain.model.SaleReturnResult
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
import org.junit.Assert.assertNotNull
import org.junit.Before
import org.junit.Test
import java.math.BigDecimal

@OptIn(ExperimentalCoroutinesApi::class)
class SaleDetailViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val repository: OperationsRepository = mockk(relaxed = true)
    private val secureStorage: SecureStorage = mockk(relaxed = true)

    private fun sale(customerId: String?) = SaleDetail(
        id = "s-1", saleNumber = "SAL-1", status = "COMPLETED", customerId = customerId, customerName = null,
        branchName = null, totalAmount = BigDecimal("300"), paidAmount = BigDecimal("300"), createdAt = null,
        lines = listOf(
            SaleDetailLine("si-1", "p-1", "Tea", 3.0, 1.0, BigDecimal("100"), BigDecimal("300"))
        )
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        every { secureStorage.getActiveOrganizationId() } returns "org-1"
    }

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun viewModel(customerId: String?): SaleDetailViewModel {
        coEvery { repository.getSaleDetail("org-1", "s-1") } returns Result.success(sale(customerId))
        return SaleDetailViewModel("s-1", repository, secureStorage) { "key-1" }
    }

    @Test
    fun `walk-in sale only offers cash refund`() = runTest {
        val vm = viewModel(customerId = null)
        advanceUntilIdle()
        vm.showReturnDialog()

        assertEquals(listOf(ReturnSettlement.CASH_REFUND), vm.availableSettlements())
        assertEquals(ReturnSettlement.CASH_REFUND, vm.uiState.value.settlement)
    }

    @Test
    fun `registered customer defaults to khata credit`() = runTest {
        val vm = viewModel(customerId = "c-1")
        advanceUntilIdle()
        vm.showReturnDialog()

        assertEquals(ReturnSettlement.KHATA_CREDIT, vm.uiState.value.settlement)
    }

    @Test
    fun `returning more than the remaining quantity is blocked`() = runTest {
        val vm = viewModel(customerId = null)
        advanceUntilIdle()
        vm.showReturnDialog()
        vm.onReturnQuantityChange("si-1", "3")
        vm.submitReturn(null)
        advanceUntilIdle()

        assertNotNull(vm.uiState.value.returnError)
        coVerify(exactly = 0) { repository.returnSaleItems(any(), any(), any(), any(), any(), any()) }
    }

    @Test
    fun `valid return is sent with the idempotency key and reloads the sale`() = runTest {
        coEvery { repository.returnSaleItems("org-1", "s-1", mapOf("si-1" to 2.0), ReturnSettlement.CASH_REFUND, "broken", "key-1") } returns
            Result.success(SaleReturnResult("r-1", "RET-1", BigDecimal("200")))
        val vm = viewModel(customerId = null)
        advanceUntilIdle()
        vm.showReturnDialog()
        vm.onReturnQuantityChange("si-1", "2")
        vm.submitReturn("broken")
        advanceUntilIdle()

        assertFalse(vm.uiState.value.isReturnDialogVisible)
        assertEquals("ফেরত নেওয়া হয়েছে (RET-1)", vm.uiState.value.message)
        coVerify(exactly = 2) { repository.getSaleDetail("org-1", "s-1") }
    }

    @Test
    fun `cancel failure is shown and dialog closes`() = runTest {
        coEvery { repository.cancelSale("org-1", "s-1", "") } returns Result.failure(Exception("already cancelled"))
        val vm = viewModel(customerId = null)
        advanceUntilIdle()
        vm.showCancelDialog()
        vm.cancelSale("")
        advanceUntilIdle()

        assertEquals("already cancelled", vm.uiState.value.message)
        assertFalse(vm.uiState.value.isCancelDialogVisible)
    }
}
