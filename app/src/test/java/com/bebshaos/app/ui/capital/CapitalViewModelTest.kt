package com.bebshaos.app.ui.capital

import com.bebshaos.app.data.local.SecureStorage
import com.bebshaos.app.domain.model.AccountBalance
import com.bebshaos.app.domain.model.AccountItem
import com.bebshaos.app.domain.model.JournalEntry
import com.bebshaos.app.domain.model.JournalLineInput
import com.bebshaos.app.domain.repository.FinanceRepository
import com.bebshaos.app.domain.repository.OperationsRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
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
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.math.BigDecimal

@OptIn(ExperimentalCoroutinesApi::class)
class CapitalViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val operations: OperationsRepository = mockk(relaxed = true)
    private val finance: FinanceRepository = mockk(relaxed = true)
    private val secureStorage: SecureStorage = mockk(relaxed = true)

    private val cash = AccountItem("a-cash", "1000", "Cash", "ASSET", "CASH", true, true)
    private val bank = AccountItem("a-bank", "1010", "Bank", "ASSET", "BANK", true, true)
    private val equity = AccountItem("a-eq", "3000", "Owner", "EQUITY", "OWNER_EQUITY", true, true)
    private val payable = AccountItem("a-ap", "2000", "Payable", "LIABILITY", "ACCOUNTS_PAYABLE", true, true)
    private val accounts = listOf(cash, bank, equity, payable)

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        every { secureStorage.getActiveOrganizationId() } returns "org-1"
        coEvery { operations.getInventoryReport("org-1", null) } returns
            Result.success(com.bebshaos.app.domain.model.InventoryReport(BigDecimal.TEN, BigDecimal("1000"), emptyList()))
        coEvery { operations.getOutstandingReport("org-1", null) } returns
            Result.success(com.bebshaos.app.domain.model.OutstandingReport(BigDecimal("50"), BigDecimal("20")))
        coEvery { operations.getProfitLoss("org-1", any()) } returns Result.failure(Exception("no data"))
        coEvery { operations.listAccounts("org-1") } returns Result.success(accounts)
        coEvery { operations.getAccountBalance("org-1", "a-cash") } returns
            Result.success(AccountBalance(BigDecimal("700"), BigDecimal("200"), BigDecimal("500")))
        coEvery { operations.getAccountBalance("org-1", "a-bank") } returns
            Result.success(AccountBalance(BigDecimal("100"), BigDecimal.ZERO, BigDecimal("100")))
        coEvery { finance.getJournalEntries("org-1", 1, 50) } returns Result.success(
            listOf(
                JournalEntry("j1", "org-1", "JE-1", null, "মূলধন / ফান্ড জমা — মালিকের নিজস্ব টাকা", "POSTED", emptyList()),
                JournalEntry("j2", "org-1", "JE-2", null, "Sale SAL-1", "POSTED", emptyList())
            )
        )
    }

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `account rules match the website`() {
        assertEquals(bank, CapitalAccounts.debitAccount(accounts, FundMethod.BANK))
        assertEquals(cash, CapitalAccounts.debitAccount(accounts, FundMethod.CASH))
        assertEquals(cash, CapitalAccounts.debitAccount(listOf(cash, equity), FundMethod.BANK))
        assertEquals(equity, CapitalAccounts.creditAccount(accounts, FundSource.OWNER))
        assertEquals(payable, CapitalAccounts.creditAccount(accounts, FundSource.LOAN))
        assertEquals(equity, CapitalAccounts.creditAccount(listOf(cash, equity), FundSource.LOAN))
    }

    @Test
    fun `cash and bank are summed and only capital entries are listed`() = runTest {
        val vm = CapitalViewModel(operations, finance, secureStorage) { "key" }
        advanceUntilIdle()

        assertEquals(BigDecimal("600"), vm.uiState.value.cashAndBank)
        assertEquals(listOf("JE-1"), vm.uiState.value.capitalEntries.map { it.entryNumber })
    }

    @Test
    fun `fund deposit posts a balanced cash to equity entry`() = runTest {
        val lines = slot<List<JournalLineInput>>()
        coEvery { operations.postJournalEntry("org-1", null, any(), capture(lines), "key") } returns Result.success("JE-9")
        val vm = CapitalViewModel(operations, finance, secureStorage) { "key" }
        advanceUntilIdle()
        vm.showFundDialog()
        vm.onFundAmountChange("2500")
        vm.saveFund()
        advanceUntilIdle()

        assertEquals("a-cash", lines.captured[0].accountId)
        assertEquals(BigDecimal("2500"), lines.captured[0].debit)
        assertEquals("a-eq", lines.captured[1].accountId)
        assertEquals(BigDecimal("2500"), lines.captured[1].credit)
        assertFalse(vm.uiState.value.isFundDialogVisible)
        assertTrue(vm.uiState.value.message!!.contains("JE-9"))
    }

    @Test
    fun `invalid amount is rejected without posting`() = runTest {
        val vm = CapitalViewModel(operations, finance, secureStorage) { "key" }
        advanceUntilIdle()
        vm.showFundDialog()
        vm.onFundAmountChange("0")
        vm.saveFund()
        advanceUntilIdle()

        assertNotNull(vm.uiState.value.fundError)
        coVerify(exactly = 0) { operations.postJournalEntry(any(), any(), any(), any(), any()) }
    }
}
