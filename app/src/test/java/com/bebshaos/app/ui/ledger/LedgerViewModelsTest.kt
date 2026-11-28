package com.bebshaos.app.ui.ledger

import com.bebshaos.app.data.local.SecureStorage
import com.bebshaos.app.domain.model.AccountBalance
import com.bebshaos.app.domain.model.AccountItem
import com.bebshaos.app.domain.model.AccountStatement
import com.bebshaos.app.domain.model.AccountStatementLine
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
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.math.BigDecimal

@OptIn(ExperimentalCoroutinesApi::class)
class LedgerViewModelsTest {

    private val testDispatcher = StandardTestDispatcher()
    private val repository: OperationsRepository = mockk(relaxed = true)
    private val secureStorage: SecureStorage = mockk(relaxed = true)

    private val cash = AccountItem("a-1", "1000", "Cash", "ASSET", "CASH", true, true)
    private val custom = AccountItem("a-2", "5100", "Rent", "EXPENSE", "GENERAL_EXPENSE", true, false)

    private fun line(id: String) = AccountStatementLine(id, null, "JE", "x", null, BigDecimal.ONE, BigDecimal.ZERO, BigDecimal.ONE, "POSTED")

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        every { secureStorage.getActiveOrganizationId() } returns "org-1"
        coEvery { repository.listAccounts("org-1") } returns Result.success(listOf(cash, custom))
        coEvery { repository.getAccountBalance("org-1", "a-1") } returns
            Result.success(AccountBalance(BigDecimal("10"), BigDecimal("4"), BigDecimal("6")))
    }

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `statement opens on the cash account and pages with load more`() = runTest {
        coEvery { repository.getAccountStatement("org-1", "a-1", null, null, 1) } returns
            Result.success(AccountStatement(total = 3, lines = listOf(line("l1"), line("l2"))))
        coEvery { repository.getAccountStatement("org-1", "a-1", null, null, 2) } returns
            Result.success(AccountStatement(total = 3, lines = listOf(line("l3"))))
        val vm = LedgerStatementViewModel(repository, secureStorage)
        advanceUntilIdle()

        assertEquals("a-1", vm.uiState.value.selectedAccountId)
        assertEquals(BigDecimal("6"), vm.uiState.value.balance?.balance)
        assertTrue(vm.uiState.value.hasMore)

        vm.loadMore()
        advanceUntilIdle()
        assertEquals(listOf("l1", "l2", "l3"), vm.uiState.value.lines.map { it.id })
        assertFalse(vm.uiState.value.hasMore)
    }

    @Test
    fun `bad date filter is rejected`() = runTest {
        coEvery { repository.getAccountStatement(any(), any(), any(), any(), any()) } returns
            Result.success(AccountStatement(0, emptyList()))
        val vm = LedgerStatementViewModel(repository, secureStorage)
        advanceUntilIdle()
        vm.onDateFromChange("28/11/2026")
        vm.applyDateFilter()

        assertNotNull(vm.uiState.value.errorMessage)
    }

    @Test
    fun `changing account type resets the category to one that type allows`() = runTest {
        val vm = ChartOfAccountsViewModel(repository, secureStorage)
        advanceUntilIdle()
        vm.showCreateForm()
        val form = vm.uiState.value.form!!
        vm.onFormChange(form.copy(type = AccountTypeOption.LIABILITY))

        assertEquals("ACCOUNTS_PAYABLE", vm.uiState.value.form!!.category)
    }

    @Test
    fun `system accounts cannot be switched off`() = runTest {
        val vm = ChartOfAccountsViewModel(repository, secureStorage)
        advanceUntilIdle()
        vm.toggleActive(cash)
        advanceUntilIdle()

        assertEquals("সিস্টেম হিসাব বন্ধ করা যায় না", vm.uiState.value.message)
        coVerify(exactly = 0) { repository.updateAccount(any(), any(), any(), any()) }
    }

    @Test
    fun `created account is added in code order`() = runTest {
        val created = AccountItem("a-3", "1020", "bKash", "ASSET", "BANK", true, false)
        coEvery { repository.createAccount("org-1", "1020", "bKash", "ASSET", "BANK") } returns Result.success(created)
        val vm = ChartOfAccountsViewModel(repository, secureStorage)
        advanceUntilIdle()
        vm.showCreateForm()
        vm.onFormChange(vm.uiState.value.form!!.copy(code = "1020", name = "bKash", category = "BANK"))
        vm.saveForm()
        advanceUntilIdle()

        assertEquals(listOf("1000", "1020", "5100"), vm.uiState.value.accounts.map { it.code })
        vm.setTypeFilter(AccountTypeOption.EXPENSE)
        assertEquals(listOf("a-2"), vm.uiState.value.visibleAccounts.map { it.id })
    }
}
