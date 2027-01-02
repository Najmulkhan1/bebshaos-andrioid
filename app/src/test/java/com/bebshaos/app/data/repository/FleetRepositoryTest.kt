package com.bebshaos.app.data.repository

import com.bebshaos.app.data.remote.api.FleetApiService
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Test
import retrofit2.Response

class FleetRepositoryTest {
    private val api: FleetApiService = mockk()
    private suspend fun refused(message: String): String? {
        coEvery { api.limits() } returns Response.error(403, """{"message":"$message"}""".toResponseBody())
        return FleetRepositoryImpl(api).limits().exceptionOrNull()?.message
    }

    @Test
    fun `tells a full plan apart from a missing permission`() = runTest {
        assertEquals(
            "আপনার প্ল্যানে 3টি গাড়ি চালু রাখা যায়। আরও গাড়ির জন্য প্ল্যান আপগ্রেড করুন",
            refused("আপনার প্ল্যানে 3টি গাড়ি চালু রাখা যায়। আরও গাড়ির জন্য প্ল্যান আপগ্রেড করুন (Vehicle limit reached: 3/3. Upgrade your plan to add more)")
        )
        assertEquals("এই কাজের অনুমতি নেই", refused("Insufficient permissions"))
    }
}
