package com.bebshaos.app.ui.metalrate

import com.bebshaos.app.data.local.SecureStorage
import com.bebshaos.app.domain.model.MetalRate
import com.bebshaos.app.domain.repository.MetalRateRepository
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class MetalRateViewModelTest {
    private class FakeRepo : MetalRateRepository {
        val flow = MutableStateFlow(listOf(MetalRate("GOLD", "K22", "200000"), MetalRate("GOLD", "K21", "190000")))
        val sent = mutableListOf<List<MetalRate>>()
        override fun observeRates(organizationId: String) = flow
        override suspend fun refresh(organizationId: String) = Result.success(flow.value)
        override suspend fun setRates(organizationId: String, rates: List<MetalRate>): Result<List<MetalRate>> {
            sent += rates
            return Result.success(rates)
        }
    }

    private val dispatcher = StandardTestDispatcher()
    private val repo = FakeRepo()
    private val storage: SecureStorage = mockk(relaxed = true) { every { getActiveOrganizationId() } returns "org-1" }

    @Before fun setUp() = Dispatchers.setMain(dispatcher)
    @After fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `saves the changed rate and confirms the others at their exact value`() = runTest {
        val vm = MetalRateViewModel(repo, storage)
        advanceUntilIdle()
        vm.setPerGram(true)
        vm.onRateChange("GOLD", "K22", "১৮০০০")
        vm.save()
        advanceUntilIdle()
        val sent = repo.sent.single().associate { it.purity to it.rate.stripTrailingZeros().toPlainString() }
        assertEquals(mapOf("K22" to "209952", "K21" to "190000"), sent)
        assertTrue(vm.uiState.value.drafts.isEmpty())
    }

    @Test
    fun `an emptied or zero rate is not saved`() = runTest {
        val vm = MetalRateViewModel(repo, storage)
        advanceUntilIdle()
        vm.onRateChange("GOLD", "K22", "")
        vm.save()
        vm.onRateChange("GOLD", "K22", "0")
        vm.save()
        advanceUntilIdle()
        assertTrue(repo.sent.isEmpty())
    }
}
