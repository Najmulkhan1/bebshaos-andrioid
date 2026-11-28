package com.bebshaos.app.data.remote.dto

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class OperationsDtoSerializationTest {

    private val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
        isLenient = true
    }

    @Test
    fun `decimal strings, numbers and nulls all decode as doubles`() {
        val payload = """
            {"success":true,"data":{"id":"s-1","saleNumber":"SAL-1","status":"COMPLETED","branchId":"b",
             "totalAmount":"1500.0000","paidAmount":250,
             "items":[{"id":"i1","productId":"p","quantity":"2.000","returnedQuantity":null,"unitPrice":"750","lineTotal":"1500"}]}}
        """.trimIndent()

        val sale = json.decodeFromString<DataEnvelope<SaleDetailDto>>(payload).data!!

        assertEquals(1500.0, sale.totalAmount, 0.0)
        assertEquals(250.0, sale.paidAmount, 0.0)
        assertEquals(2.0, sale.items.single().quantity, 0.0)
        assertEquals(0.0, sale.items.single().returnedQuantity, 0.0)
    }

    @Test
    fun `usage envelope uses the used field from the backend`() {
        val payload = """
            {"success":true,"data":{"branches":{"used":1,"limit":2},"staff":{"used":3,"limit":null},
             "products":{"used":10,"limit":100},"transactions":{"used":5,"limit":500,"periodStart":"x"}},"meta":null}
        """.trimIndent()

        val usage = json.decodeFromString<DataEnvelope<UsageSummaryDto>>(payload).data!!

        assertEquals(1, usage.branches!!.value)
        assertNull(usage.staff!!.limit)
        assertEquals(500, usage.transactions!!.limit)
    }

    @Test
    fun `subscription holder decodes the nested shape`() {
        val payload = """
            {"success":true,"data":{"subscription":{"id":"sub","planCode":"PRO","status":"ACTIVE","billingCycle":"YEARLY",
             "cancelAtPeriodEnd":true,"plan":{"code":"PRO","name":"Pro","priceMonthly":"990.00","priceYearly":9900}},"usage":{}}}
        """.trimIndent()

        val holder = json.decodeFromString<DataEnvelope<SubscriptionHolderDto>>(payload).data!!

        assertEquals("PRO", holder.subscription!!.planCode)
        assertEquals(990.0, holder.subscription!!.plan!!.priceMonthly, 0.0)
        assertEquals(true, holder.subscription!!.cancelAtPeriodEnd)
    }

    @Test
    fun `request bodies leave out null optional fields`() {
        val body = json.encodeToString(UpdateSupplierRequestDto.serializer(), UpdateSupplierRequestDto(name = "Rahim"))

        assertEquals("""{"name":"Rahim"}""", body)
    }
}
