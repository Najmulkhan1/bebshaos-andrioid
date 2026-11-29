package com.bebshaos.app.ui.organization

import com.bebshaos.app.domain.model.Organization
import com.bebshaos.app.domain.repository.AuthRepository
import io.mockk.coEvery
import io.mockk.coVerify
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
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class OrganizationSelectViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val authRepository: AuthRepository = mockk(relaxed = true)
    private val org = Organization(id = "org-1", name = "Rahim Store", slug = "rahim-store", status = "ACTIVE", roleName = "OWNER")

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        every { authRepository.activeOrganizationState } returns MutableStateFlow(null)
        coEvery { authRepository.fetchOrganizations() } returns Result.success(emptyList())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `user without organizations can create a store and continue`() = runTest {
        coEvery { authRepository.createOrganization("Rahim Store") } returns Result.success(org)
        val viewModel = OrganizationSelectViewModel(authRepository)
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.organizations.isEmpty())

        viewModel.onNewStoreNameChange("  Rahim Store ")
        viewModel.createStore()
        advanceUntilIdle()

        coVerify { authRepository.createOrganization("Rahim Store") }
        assertTrue(viewModel.uiState.value.isOrganizationSelected)
        assertEquals("org-1", viewModel.uiState.value.activeOrganization?.id)
    }

    @Test
    fun `too short store name is rejected without calling the server`() = runTest {
        val viewModel = OrganizationSelectViewModel(authRepository)
        advanceUntilIdle()

        viewModel.onNewStoreNameChange("A")
        viewModel.createStore()
        advanceUntilIdle()

        coVerify(exactly = 0) { authRepository.createOrganization(any()) }
        assertNotNull(viewModel.uiState.value.createStoreError)
        assertFalse(viewModel.uiState.value.isOrganizationSelected)
    }

    @Test
    fun `logout from the empty screen signs the user out`() = runTest {
        val viewModel = OrganizationSelectViewModel(authRepository)
        advanceUntilIdle()

        viewModel.logout()
        advanceUntilIdle()

        coVerify { authRepository.logout() }
        assertTrue(viewModel.uiState.value.isLoggedOut)
    }
}
