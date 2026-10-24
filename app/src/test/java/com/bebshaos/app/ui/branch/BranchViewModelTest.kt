package com.bebshaos.app.ui.branch

import com.bebshaos.app.domain.model.Branch
import com.bebshaos.app.domain.repository.SalesRepository
import com.bebshaos.app.testutil.FakeSecureStorage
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
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class BranchViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var fakeSecureStorage: FakeSecureStorage
    private lateinit var fakeSalesRepository: FakeSalesRepository

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        fakeSecureStorage = FakeSecureStorage()
        fakeSecureStorage.saveActiveOrganizationId("org-test-123")
        fakeSalesRepository = FakeSalesRepository()
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `initialization loads branches successfully`() = runTest {
        val viewModel = BranchViewModel(fakeSalesRepository, fakeSecureStorage)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertEquals(2, state.branches.size)
        assertEquals("Main Branch", state.branches[0].name)
    }

    @Test
    fun `validation fails when required fields are empty`() = runTest {
        val viewModel = BranchViewModel(fakeSalesRepository, fakeSecureStorage)
        advanceUntilIdle()

        viewModel.showAddBranchDialog()
        viewModel.createBranch()

        val state = viewModel.uiState.value
        assertNotNull(state.nameError)
        assertNotNull(state.codeError)
        assertFalse(state.isSubmitting)
    }

    @Test
    fun `create branch submits successfully and updates state`() = runTest {
        val viewModel = BranchViewModel(fakeSalesRepository, fakeSecureStorage)
        advanceUntilIdle()

        viewModel.showAddBranchDialog()
        viewModel.onBranchNameChange("Dhanmondi Branch")
        viewModel.onBranchCodeChange("DHAN-01")
        viewModel.onAddressChange("Road 27, Dhanmondi")
        viewModel.onPhoneChange("01700000000")
        viewModel.onDefaultChange(true)

        viewModel.createBranch()
        assertTrue(viewModel.uiState.value.isSubmitting)

        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isSubmitting)
        assertFalse(state.isAddBranchDialogVisible)
        assertNotNull(state.successMessage)
        assertEquals(3, state.branches.size)
        assertEquals("DHAN-01", state.branches.last().code)
    }

    @Test
    fun `duplicate submission is blocked when request is already in flight`() = runTest {
        fakeSalesRepository.delayResponse = true
        val viewModel = BranchViewModel(fakeSalesRepository, fakeSecureStorage)
        advanceUntilIdle()

        viewModel.showAddBranchDialog()
        viewModel.onBranchNameChange("Banani Branch")
        viewModel.onBranchCodeChange("BAN-01")

        viewModel.createBranch()
        assertTrue(viewModel.uiState.value.isSubmitting)

        // Advance slightly so the coroutine starts and calls repository, but delay keeps it in flight
        testScheduler.advanceTimeBy(10)

        // Try submitting again while in flight
        viewModel.createBranch()
        assertEquals(1, fakeSalesRepository.createBranchCallCount)

        advanceUntilIdle()
        assertFalse(viewModel.uiState.value.isSubmitting)
    }
}

private class FakeSalesRepository : SalesRepository {
    var delayResponse = false
    var createBranchCallCount = 0

    private val branchList = mutableListOf(
        Branch(id = "b-1", organizationId = "org-test-123", name = "Main Branch", code = "MAIN", isDefault = true),
        Branch(id = "b-2", organizationId = "org-test-123", name = "Uttara Branch", code = "UTT-01", isDefault = false)
    )

    override suspend fun getBranches(organizationId: String): Result<List<Branch>> {
        return Result.success(branchList.toList())
    }

    override suspend fun createBranch(
        organizationId: String,
        name: String,
        code: String,
        address: String?,
        phone: String?,
        email: String?,
        isDefault: Boolean
    ): Result<Branch> {
        createBranchCallCount++
        if (delayResponse) {
            kotlinx.coroutines.delay(100)
        }
        val created = Branch(
            id = "b-${System.currentTimeMillis()}",
            organizationId = organizationId,
            name = name,
            code = code,
            isDefault = isDefault
        )
        branchList.add(created)
        return Result.success(created)
    }

    override suspend fun submitSale(
        organizationId: String,
        branchId: String,
        cart: com.bebshaos.app.domain.model.PosCart,
        idempotencyKey: String
    ): Result<com.bebshaos.app.domain.model.SaleRecord> {
        throw NotImplementedError()
    }

    override suspend fun getSaleDetails(
        organizationId: String,
        saleId: String
    ): Result<com.bebshaos.app.domain.model.SaleRecord> {
        throw NotImplementedError()
    }

    override suspend fun getSales(
        organizationId: String,
        page: Int,
        limit: Int,
        search: String?,
        branchId: String?,
        status: String?,
        customerId: String?
    ): Result<List<com.bebshaos.app.domain.model.SaleRecord>> {
        return Result.success(emptyList())
    }
}
