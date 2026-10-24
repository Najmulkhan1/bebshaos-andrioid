package com.bebshaos.app.data.remote.dto

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class InventoryDtoSerializationTest {

    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun `test InventoryItemDto deserialization`() {
        val payload = """
            {
                "id": "inv-101",
                "productId": "prod-101",
                "branchId": "branch-main",
                "quantity": 25.5,
                "minQuantity": 5.0,
                "product": {
                    "id": "prod-101",
                    "organizationId": "org-1",
                    "name": "Basmati Rice 5kg",
                    "sku": "RICE-005",
                    "unit": "bag",
                    "purchasePrice": 450.0,
                    "sellingPrice": 520.0
                }
            }
        """.trimIndent()

        val dto = json.decodeFromString<InventoryItemDto>(payload)
        assertEquals("inv-101", dto.id)
        assertEquals(25.5, dto.quantity, 0.001)
        assertNotNull(dto.product)
        assertEquals("Basmati Rice 5kg", dto.product?.name)
    }

    @Test
    fun `test StockAdjustRequestDto serialization`() {
        val request = StockAdjustRequestDto(
            productId = "prod-101",
            branchId = "branch-main",
            newQuantity = 30.0,
            note = "Physical inventory count"
        )
        val serialized = json.encodeToString(StockAdjustRequestDto.serializer(), request)
        val deserialized = json.decodeFromString<StockAdjustRequestDto>(serialized)

        assertEquals("prod-101", deserialized.productId)
        assertEquals(30.0, deserialized.newQuantity, 0.001)
        assertEquals("Physical inventory count", deserialized.note)
    }
}
