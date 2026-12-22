package com.bebshaos.app.data.remote.dto

import org.junit.Assert.assertEquals
import org.junit.Test

class PurchaseDtoSerializationTest {

    @Test
    fun `purchase with items decodes when items carry lineTotal instead of subtotal and total`() {
        // Shape the server returns from POST /organizations/:id/purchases
        val payload = """
            {
              "id": "pur-1", "purchaseNumber": "PUR-000001", "organizationId": "org-1", "branchId": "br-1",
              "status": "COMPLETED", "subtotal": 400, "discount": 0, "tax": 0, "total": 400, "freight": 0,
              "items": [
                { "id": "pi-1", "purchaseId": "pur-1", "productId": "p-1", "quantity": 200, "unitCost": 2,
                  "discount": 0, "tax": 0, "lineTotal": 400, "batchId": "b-1",
                  "product": { "id": "p-1", "name": "Napa 500", "unit": "pcs" } }
              ]
            }
        """.trimIndent()

        val dto = ApiJson.decodeFromString(PurchaseDto.serializer(), payload)

        assertEquals("PUR-000001", dto.purchaseNumber)
        assertEquals(400.0, dto.total, 0.0)
        assertEquals(200.0, dto.items.single().quantity, 0.0)
        assertEquals(400.0, dto.items.single().lineTotal, 0.0)
        assertEquals("b-1", dto.items.single().batchId)
    }
}
