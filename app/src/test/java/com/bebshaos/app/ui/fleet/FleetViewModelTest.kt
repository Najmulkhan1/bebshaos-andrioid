package com.bebshaos.app.ui.fleet

import com.bebshaos.app.data.local.SecureStorage
import com.bebshaos.app.data.remote.api.CostRequest
import com.bebshaos.app.data.remote.api.TripRequest
import com.bebshaos.app.data.remote.api.VehicleRequest
import com.bebshaos.app.domain.model.Customer
import com.bebshaos.app.domain.model.FleetEntries
import com.bebshaos.app.domain.model.FleetLimits
import com.bebshaos.app.domain.model.FleetSummary
import com.bebshaos.app.domain.model.FleetVehicle
import com.bebshaos.app.domain.model.PlanMeter
import com.bebshaos.app.domain.repository.FleetRepository
import com.bebshaos.app.domain.repository.MasterDataRepository
import com.bebshaos.app.domain.repository.SalesRepository
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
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
import java.time.LocalDate
import java.time.YearMonth

@OptIn(ExperimentalCoroutinesApi::class)
class FleetViewModelTest {
    private val truck = FleetVehicle("v1", "b1", "TRUCK", "ঢাকা মেট্রো-ট ১১-২২৩৩")

    private inner class FakeRepo : FleetRepository {
        val trips = mutableListOf<TripRequest>()
        val costs = mutableListOf<CostRequest>()
        var failure: Exception? = null
        private fun done(): Result<Unit> = failure?.let { Result.failure(it) } ?: Result.success(Unit)
        var limits = FleetLimits(PlanMeter(1, 3), PlanMeter(49, 50))
        override suspend fun limits() = Result.success(limits)
        override suspend fun vehicles() = Result.success(listOf(truck))
        override suspend fun saveVehicle(id: String?, request: VehicleRequest) = Result.success(truck)
        override suspend fun setArchived(id: String, archived: Boolean) = Result.success(truck)
        override suspend fun summary(month: YearMonth) = Result.success(FleetSummary())
        override suspend fun entries(vehicleId: String, month: YearMonth) = Result.success(FleetEntries())
        override suspend fun addTrip(request: TripRequest) = done().also { trips += request }
        override suspend fun addCost(request: CostRequest) = done().also { costs += request }
        override suspend fun cancelTrip(id: String) = done()
        override suspend fun cancelCost(id: String) = done()
    }

    private val dispatcher = StandardTestDispatcher()
    private val repo = FakeRepo()
    private val customer = Customer("c1", "o", null, "C1", "করিম", null, null, null, null, null, 0.0, 0.0, null, "ACTIVE")
    private val storage: SecureStorage = mockk(relaxed = true) { every { getActiveOrganizationId() } returns "o" }
    private val masterData: MasterDataRepository = mockk(relaxed = true) {
        every { observeCustomers(any(), any()) } returns flowOf(listOf(customer, customer.copy(id = "cust_client_9")))
        coEvery { refreshCustomers(any()) } returns Result.success(Unit)
    }
    private val sales: SalesRepository = mockk(relaxed = true)

    @Before fun setUp() = Dispatchers.setMain(dispatcher)
    @After fun tearDown() = Dispatchers.resetMain()

    private fun viewModel() = FleetViewModel(repo, masterData, sales, storage)

    @Test
    fun `a due needs a customer, and a full payment does not`() = runTest {
        val vm = viewModel()
        advanceUntilIdle()
        vm.select(truck)
        vm.openTrip()
        val form = vm.uiState.value.tripForm!!.copy(amount = "২২০০০", paid = "15000")
        assertNotNull(form.problem)
        vm.editTrip(form)
        vm.saveTrip()
        advanceUntilIdle()
        assertTrue(repo.trips.isEmpty())

        vm.editTrip(form.copy(customer = customer))
        vm.saveTrip()
        advanceUntilIdle()
        assertEquals(22000.0 to 15000.0, repo.trips.single().let { it.amount to it.paidAmount })
        assertEquals("c1", repo.trips.single().customerId)
        assertNull(vm.uiState.value.tripForm)
        assertTrue(TripForm(amount = "500").canSave)
        assertFalse(TripForm(amount = "500", paid = "501", customer = customer).canSave)
    }

    @Test
    fun `a failed save keeps the form and its key, so trying again cannot save twice`() = runTest {
        val vm = viewModel()
        advanceUntilIdle()
        vm.select(truck)
        vm.openCost()
        vm.editCost(vm.uiState.value.costForm!!.copy(amount = "8400", litres = "80.5", odometer = "৪৫৩০০"))
        repo.failure = Exception("ইন্টারনেট নেই")
        vm.saveCost()
        advanceUntilIdle()
        assertEquals("8400", vm.uiState.value.costForm!!.amount)
        repo.failure = null
        vm.saveCost()
        advanceUntilIdle()
        assertEquals(1, repo.costs.map { it.idempotencyKey }.distinct().size)
        assertEquals(80.5 to 45300, repo.costs.last().let { it.litres to it.odometer })
    }

    @Test
    fun `back closes the form, then the vehicle, then leaves`() = runTest {
        val vm = viewModel()
        advanceUntilIdle()
        vm.select(truck)
        vm.openTrip()
        assertTrue(vm.back())
        assertEquals(truck.id, vm.uiState.value.selectedId)
        assertTrue(vm.back())
        assertFalse(vm.back())
    }

    @Test
    fun `reads the plan limits again after an entry`() = runTest {
        val vm = viewModel()
        advanceUntilIdle()
        assertFalse(vm.uiState.value.limits!!.bills.isFull)
        vm.select(truck)
        vm.openTrip()
        vm.editTrip(vm.uiState.value.tripForm!!.copy(amount = "500"))
        repo.limits = FleetLimits(PlanMeter(1, 3), PlanMeter(50, 50))
        vm.saveTrip()
        advanceUntilIdle()
        assertTrue(vm.uiState.value.limits!!.bills.isFull)
        assertEquals("50/50", vm.uiState.value.limits!!.bills.toString())
        assertFalse(PlanMeter(900, null).isFull)
    }

    @Test
    fun `customers waiting to sync are not offered`() = runTest {
        val vm = viewModel()
        advanceUntilIdle()
        assertEquals(listOf("c1"), vm.uiState.value.customers.map { it.id })
    }

    @Test
    fun `warns 30 days before papers end and when service is due`() {
        val today = LocalDate.of(2027, 1, 10)
        val v = truck.copy(fitnessExpiry = "2027-02-09T00:00:00.000Z", taxTokenExpiry = "2027-02-10", insuranceExpiry = "2027-01-09", odometer = 5000, nextServiceKm = 5000)
        assertEquals(listOf("ইন্স্যুরেন্স-এর মেয়াদ শেষ", "সার্ভিসিংয়ের সময় হয়েছে", "ফিটনেস-এর মেয়াদ আর 30 দিন"), v.alerts(today).map { it.text })
        assertTrue(v.copy(archivedAt = "2027-01-01").alerts(today).isEmpty())
    }
}
