package com.bebshaos.app.ui.barcode

import com.bebshaos.app.data.local.SecureStorage
import com.bebshaos.app.domain.model.Product
import com.bebshaos.app.domain.repository.MasterDataRepository
import com.bebshaos.app.printer.BluetoothPrinterDevice
import com.bebshaos.app.printer.BluetoothPrinterManager
import com.bebshaos.app.printer.PrintResult
import io.mockk.coEvery
import io.mockk.coVerify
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
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class BarcodeLabelViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val masterData: MasterDataRepository = mockk(relaxed = true)
    private val printer: BluetoothPrinterManager = mockk(relaxed = true)
    private val secureStorage: SecureStorage = mockk(relaxed = true)

    private fun product(barcode: String?, sku: String?) = Product(
        id = "clx-abc_123", organizationId = "org-1", categoryId = null, categoryName = null, name = "Tea",
        sku = sku, barcode = barcode, brand = null, unit = "pcs", purchasePrice = 1.0, sellingPrice = 50.0,
        taxRate = 0.0, minStock = 0, status = "ACTIVE"
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        every { secureStorage.getActiveOrganizationId() } returns "org-1"
        every { masterData.observeProducts("org-1") } returns flowOf(emptyList())
    }

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `code falls back from barcode to sku to id`() {
        val vm = BarcodeLabelViewModel(masterData, printer, secureStorage)
        assertEquals("890123", vm.defaultCodeFor(product("890123", "TEA")))
        assertEquals("TEA", vm.defaultCodeFor(product("চা", "TEA")))
        assertEquals("CLXABC123", vm.defaultCodeFor(product(null, null)))
    }

    @Test
    fun `label includes price only when switched on`() {
        val vm = BarcodeLabelViewModel(masterData, printer, secureStorage)
        vm.selectProduct(product("890123", null))
        assertEquals("৳ 50", vm.buildLabel()!!.priceText)
        vm.onShowPriceChange(false)
        assertNull(vm.buildLabel()!!.priceText)
    }

    @Test
    fun `non ascii barcode is invalid and cannot build a label`() {
        val vm = BarcodeLabelViewModel(masterData, printer, secureStorage)
        vm.selectProduct(product("890123", null))
        vm.onBarcodeChange("চা-১")
        assertFalse(vm.uiState.value.isBarcodeValid)
        assertNull(vm.buildLabel())
    }

    @Test
    fun `printing sends bytes to the selected printer`() = runTest {
        val context = mockk<android.content.Context>(relaxed = true)
        val device = BluetoothPrinterDevice("P58", "00:11")
        every { printer.checkBluetoothPermissions(context) } returns emptyList()
        every { printer.getPairedPrinters() } returns listOf(device)
        coEvery { printer.printReceipt("00:11", any()) } returns PrintResult.Success
        val vm = BarcodeLabelViewModel(masterData, printer, secureStorage)
        vm.loadPairedPrinters(context)
        vm.selectProduct(product("890123", null))
        vm.onCopiesChange("2")
        vm.print(context)
        advanceUntilIdle()

        assertEquals("2 টি লেবেল প্রিন্ট হয়েছে", vm.uiState.value.message)
        coVerify { printer.printReceipt("00:11", any()) }
    }
}
