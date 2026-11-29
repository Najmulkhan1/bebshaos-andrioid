package com.bebshaos.app.ui

import com.bebshaos.app.data.local.SecureStorage
import com.bebshaos.app.domain.model.AccountItem
import com.bebshaos.app.domain.model.Branch
import com.bebshaos.app.domain.model.CatalogItem
import com.bebshaos.app.domain.model.ExpenseCategoryItem
import com.bebshaos.app.domain.model.ExpenseRecord
import com.bebshaos.app.domain.model.JournalEntry
import com.bebshaos.app.domain.model.Member
import com.bebshaos.app.domain.model.OrganizationProfile
import com.bebshaos.app.domain.model.PurchaseDetail
import com.bebshaos.app.domain.model.RoleItem
import com.bebshaos.app.domain.model.SaleDetail
import com.bebshaos.app.domain.model.SupplierProfile
import com.bebshaos.app.domain.repository.FinanceRepository
import com.bebshaos.app.domain.repository.OperationsRepository
import com.bebshaos.app.domain.repository.SalesRepository
import com.bebshaos.app.ui.branch.BranchViewModel
import com.bebshaos.app.ui.customer.CustomerDetailViewModel
import com.bebshaos.app.ui.expense.ExpenseCategoryViewModel
import com.bebshaos.app.ui.expense.ExpenseViewModel
import com.bebshaos.app.ui.journal.JournalViewModel
import com.bebshaos.app.ui.organization.OrganizationSettingsViewModel
import com.bebshaos.app.ui.product.ProductArchiveTab
import com.bebshaos.app.ui.product.ProductArchiveViewModel
import com.bebshaos.app.ui.purchase.PurchaseDetailViewModel
import com.bebshaos.app.ui.supplier.SupplierDetailViewModel
import com.bebshaos.app.ui.team.TeamViewModel
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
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

/** Cancel, reverse, archive/restore, edit and team actions added for website parity. */
@OptIn(ExperimentalCoroutinesApi::class)
class ParityActionViewModelsTest {

    private val testDispatcher = StandardTestDispatcher()
    private val operations: OperationsRepository = mockk(relaxed = true)
    private val finance: FinanceRepository = mockk(relaxed = true)
    private val sales: SalesRepository = mockk(relaxed = true)
    private val secureStorage: SecureStorage = mockk(relaxed = true)

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        every { secureStorage.getActiveOrganizationId() } returns "org-1"
        // Relaxed mocks cannot fabricate a Kotlin Result, so every suspend call used on load gets a default.
        coEvery { finance.getJournalEntries(any(), any(), any()) } returns Result.success(emptyList())
        coEvery { finance.getExpenseCategories(any()) } returns Result.success(emptyList())
        coEvery { finance.getLedgerAccounts(any()) } returns Result.success(emptyList())
        coEvery { finance.getExpenses(any(), any(), any(), any(), any(), any(), any()) } returns Result.success(emptyList())
        coEvery { finance.getMembers(any()) } returns Result.success(emptyList())
        coEvery { sales.getBranches(any()) } returns Result.success(emptyList())
        coEvery { operations.getSupplierKhata(any(), any()) } returns Result.failure(Exception("offline"))
        coEvery { operations.getSupplierPurchases(any(), any()) } returns Result.success(emptyList())
        coEvery { operations.getProductsByStatus(any(), any()) } returns Result.success(emptyList())
        coEvery { operations.getRoles(any()) } returns Result.success(emptyList())
    }

    @After
    fun tearDown() = Dispatchers.resetMain()

    // ─── Journal reverse ─────────────────────────────────────────────────────

    @Test
    fun `only posted journal entries can be reversed and a reason is passed`() = runTest {
        val posted = JournalEntry("j1", "org-1", "JE-1", null, "x", "POSTED", emptyList())
        val reversed = posted.copy(id = "j2", entryNumber = "JE-2", status = "REVERSED")
        coEvery { finance.getJournalEntries("org-1") } returns Result.success(listOf(posted, reversed))
        coEvery { operations.reverseJournalEntry("org-1", "j1", "ভুল এন্ট্রি") } returns Result.success(Unit)
        val vm = JournalViewModel(finance, secureStorage, operations)
        advanceUntilIdle()

        assertTrue(vm.isReversible(posted))
        assertFalse(vm.isReversible(reversed))
        vm.requestReverse(reversed)
        assertNull(vm.uiState.value.reverseTarget)

        vm.requestReverse(posted)
        vm.confirmReverse("ভুল এন্ট্রি")
        advanceUntilIdle()
        assertEquals("JE-1 রিভার্স হয়েছে", vm.uiState.value.message)
    }

    @Test
    fun `journal without operations repository offers no reverse`() = runTest {
        val vm = JournalViewModel(finance, secureStorage)
        assertFalse(vm.isReversible(JournalEntry("j", "o", "JE", null, null, "POSTED", emptyList())))
    }

    // ─── Branches ────────────────────────────────────────────────────────────

    @Test
    fun `default branch cannot be archived`() = runTest {
        coEvery { sales.getBranches("org-1") } returns Result.success(emptyList())
        val vm = BranchViewModel(sales, secureStorage, operations)
        advanceUntilIdle()
        vm.requestArchiveBranch(Branch("b-1", "org-1", "Main", "M", true))

        assertNull(vm.uiState.value.archiveTarget)
        assertTrue(vm.uiState.value.errorMessage!!.contains("প্রধান শাখা"))
    }

    @Test
    fun `branch edit sends name and code then reloads`() = runTest {
        val branch = Branch("b-2", "org-1", "Old", "OLD", false)
        coEvery { sales.getBranches("org-1") } returns Result.success(listOf(branch))
        coEvery { operations.updateBranch("org-1", "b-2", "New", "NEW", null, null) } returns Result.success(Unit)
        val vm = BranchViewModel(sales, secureStorage, operations)
        advanceUntilIdle()
        vm.startEditBranch(branch)
        vm.onEditNameChange("New")
        vm.onEditCodeChange("new")
        vm.saveBranchEdit()
        advanceUntilIdle()

        assertNull(vm.uiState.value.editingBranch)
        coVerify(exactly = 2) { sales.getBranches("org-1") }
    }

    // ─── Expenses ────────────────────────────────────────────────────────────

    @Test
    fun `cancelled expense cannot be cancelled again, completed one can`() = runTest {
        val completed = ExpenseRecord("e1", "EXP-1", "Rent", BigDecimal.TEN, "CASH", "COMPLETED", null, null, null)
        val vm = ExpenseViewModel(finance, sales, secureStorage, operations)
        assertTrue(vm.isCancellable(completed))
        assertFalse(vm.isCancellable(completed.copy(status = "CANCELLED")))

        coEvery { operations.cancelExpense("org-1", "e1", "") } returns Result.success(Unit)
        vm.requestCancelExpense(completed)
        vm.confirmCancelExpense("")
        advanceUntilIdle()
        assertEquals("EXP-1 বাতিল হয়েছে", vm.uiState.value.expenseSuccessMessage)
    }

    @Test
    fun `expense category form uses only active expense accounts and suggests a code`() = runTest {
        coEvery { operations.getExpenseCategories("org-1") } returns
            Result.success(listOf(ExpenseCategoryItem("c1", "Rent", "RENT", null, true)))
        coEvery { operations.listAccounts("org-1") } returns Result.success(
            listOf(
                AccountItem("a1", "5000", "General", "EXPENSE", "GENERAL_EXPENSE", true, true),
                AccountItem("a2", "1000", "Cash", "ASSET", "CASH", true, true)
            )
        )
        val vm = ExpenseCategoryViewModel(operations, secureStorage)
        advanceUntilIdle()

        assertEquals(listOf("a1"), vm.uiState.value.expenseAccounts.map { it.id })
        vm.showCreateForm()
        assertEquals("a1", vm.uiState.value.form!!.expenseAccountId)
        vm.onFormChange(vm.uiState.value.form!!.copy(name = "Electricity"))
        assertEquals("ELEC", vm.uiState.value.form!!.code)
        vm.onFormChange(vm.uiState.value.form!!.copy(name = "বিদ্যুৎ"))
        assertEquals("EXP-2", vm.uiState.value.form!!.code)
    }

    // ─── Purchases & suppliers ───────────────────────────────────────────────

    @Test
    fun `purchase cancel reloads the detail`() = runTest {
        val p = PurchaseDetail(
            "p1", "PUR-1", "COMPLETED", null, null, BigDecimal.ONE, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO,
            BigDecimal.ONE, BigDecimal.ZERO, null, null, emptyList()
        )
        coEvery { operations.getPurchaseDetail("org-1", "p1") } returns Result.success(p)
        coEvery { operations.cancelPurchase("org-1", "p1", "wrong") } returns Result.success(Unit)
        val vm = PurchaseDetailViewModel("p1", operations, secureStorage)
        advanceUntilIdle()
        assertTrue(vm.uiState.value.purchase!!.isCancellable)

        vm.cancelPurchase("wrong")
        advanceUntilIdle()
        assertEquals("ক্রয় বাতিল হয়েছে", vm.uiState.value.message)
        coVerify(exactly = 2) { operations.getPurchaseDetail("org-1", "p1") }
    }

    @Test
    fun `archived supplier is restored, active one is archived`() = runTest {
        val archived = SupplierProfile("s1", "Rahim", null, null, null, null, null, null, BigDecimal.ZERO, "ARCHIVED")
        coEvery { operations.getSupplier("org-1", "s1") } returns Result.success(archived)
        coEvery { operations.restoreSupplier("org-1", "s1") } returns Result.success(Unit)
        val vm = SupplierDetailViewModel("s1", operations, secureStorage)
        advanceUntilIdle()
        vm.toggleArchive()
        advanceUntilIdle()

        coVerify { operations.restoreSupplier("org-1", "s1") }
        coVerify(exactly = 0) { operations.archiveSupplier(any(), any()) }
        assertEquals("সাপ্লায়ার আবার সক্রিয় হয়েছে", vm.uiState.value.message)
    }

    @Test
    fun `supplier edit is prefilled and saved`() = runTest {
        val active = SupplierProfile("s1", "Rahim", null, "017", null, null, null, null, BigDecimal.ZERO, "ACTIVE")
        coEvery { operations.getSupplier("org-1", "s1") } returns Result.success(active)
        coEvery { operations.updateSupplier("org-1", "s1", "Rahim Traders", "017", "", "", "", "") } returns
            Result.success(active.copy(name = "Rahim Traders"))
        val vm = SupplierDetailViewModel("s1", operations, secureStorage)
        advanceUntilIdle()
        vm.startEditing()
        assertEquals("017", vm.uiState.value.editForm!!.phone)
        vm.onEditFormChange(vm.uiState.value.editForm!!.copy(name = "Rahim Traders"))
        vm.saveEdits()
        advanceUntilIdle()

        assertEquals("Rahim Traders", vm.uiState.value.supplier!!.name)
        assertNull(vm.uiState.value.editForm)
    }

    // ─── Customers & products ────────────────────────────────────────────────

    @Test
    fun `customer totals ignore cancelled sales and archive marks the customer`() = runTest {
        fun sale(id: String, status: String, total: String, paid: String) =
            SaleDetail(id, id, status, "c1", null, null, BigDecimal(total), BigDecimal(paid), null, emptyList())
        coEvery { operations.getCustomerSales("org-1", "c1") } returns
            Result.success(listOf(sale("a", "COMPLETED", "100", "40"), sale("b", "CANCELLED", "500", "0")))
        coEvery { operations.archiveCustomer("org-1", "c1") } returns Result.success(Unit)
        val vm = CustomerDetailViewModel("c1", "Karim", operations, secureStorage)
        advanceUntilIdle()

        assertEquals(BigDecimal("100"), vm.uiState.value.totalSales)
        assertEquals(BigDecimal("60"), vm.uiState.value.totalDue)
        vm.archive()
        advanceUntilIdle()
        assertTrue(vm.uiState.value.isArchived)
    }

    @Test
    fun `archiving a product removes it from the active tab`() = runTest {
        val item = CatalogItem("p1", "Tea", null, null, BigDecimal.ONE, null, "ACTIVE")
        coEvery { operations.getProductsByStatus("ACTIVE", "") } returns Result.success(listOf(item))
        coEvery { operations.archiveProduct("org-1", "p1") } returns Result.success(Unit)
        val vm = ProductArchiveViewModel(operations, secureStorage)
        advanceUntilIdle()
        vm.requestToggle(item)
        vm.confirmToggle()
        advanceUntilIdle()

        assertTrue(vm.uiState.value.products.isEmpty())
        coVerify(exactly = 0) { operations.restoreProduct(any(), any()) }
    }

    @Test
    fun `archived tab restores instead of archiving`() = runTest {
        val item = CatalogItem("p1", "Tea", null, null, BigDecimal.ONE, null, "DISCONTINUED")
        coEvery { operations.getProductsByStatus("DISCONTINUED", "") } returns Result.success(listOf(item))
        coEvery { operations.restoreProduct("org-1", "p1") } returns Result.success(Unit)
        val vm = ProductArchiveViewModel(operations, secureStorage)
        vm.selectTab(ProductArchiveTab.ARCHIVED)
        advanceUntilIdle()
        vm.requestToggle(item)
        vm.confirmToggle()
        advanceUntilIdle()

        coVerify { operations.restoreProduct("org-1", "p1") }
    }

    // ─── Team & organization ─────────────────────────────────────────────────

    @Test
    fun `owner role is not offered and new member is added`() = runTest {
        coEvery { finance.getMembers("org-1") } returns Result.success(listOf(Member("m1", "org-1", "u1", "A", "a@x.com", "Owner")))
        coEvery { operations.getRoles("org-1") } returns
            Result.success(listOf(RoleItem("r-owner", "Owner", null, true), RoleItem("r-cashier", "Cashier", null, true)))
        coEvery { operations.addMember("org-1", "b@x.com", "", "r-cashier") } returns Result.success(Unit)
        val vm = TeamViewModel(finance, secureStorage, operations)
        advanceUntilIdle()

        assertEquals(listOf("r-cashier"), vm.assignableRoles().map { it.id })
        vm.showAddMember()
        vm.onAddFormChange(vm.uiState.value.addForm!!.copy(email = "b@x.com"))
        vm.submitAddMember()
        advanceUntilIdle()
        assertEquals("b@x.com টিমে যোগ হয়েছে", vm.uiState.value.message)
    }

    @Test
    fun `renaming the organization updates the cached name`() = runTest {
        coEvery { operations.getOrganization("org-1") } returns Result.success(OrganizationProfile("org-1", "Old", "old", "ACTIVE"))
        coEvery { operations.renameOrganization("org-1", "New Shop") } returns
            Result.success(OrganizationProfile("org-1", "New Shop", "old", "ACTIVE"))
        every { secureStorage.getActiveOrganizationRole() } returns "Owner"
        val vm = OrganizationSettingsViewModel(operations, secureStorage)
        advanceUntilIdle()
        assertFalse(vm.uiState.value.hasChanges)
        vm.onNameChange("New Shop")
        assertTrue(vm.uiState.value.hasChanges)
        vm.save()
        advanceUntilIdle()

        verify { secureStorage.saveActiveOrganization("org-1", "New Shop", "old", "Owner") }
    }
}
