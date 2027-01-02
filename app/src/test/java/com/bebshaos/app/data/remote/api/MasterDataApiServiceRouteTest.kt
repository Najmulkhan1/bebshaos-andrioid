package com.bebshaos.app.data.remote.api

import com.bebshaos.app.data.remote.dto.CreateCategoryRequestDto
import com.bebshaos.app.data.remote.dto.CreateProductRequestDto
import com.jakewharton.retrofit2.converter.kotlinx.serialization.asConverterFactory
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import retrofit2.Retrofit

class MasterDataApiServiceRouteTest {

    private lateinit var mockWebServer: MockWebServer
    private lateinit var apiService: MasterDataApiService
    private val json = Json { ignoreUnknownKeys = true; coerceInputValues = true }

    @Before
    fun setUp() {
        mockWebServer = MockWebServer()
        mockWebServer.start()

        val contentType = "application/json".toMediaType()
        val retrofit = Retrofit.Builder()
            .baseUrl(mockWebServer.url("/api/v1/"))
            .client(OkHttpClient())
            .addConverterFactory(json.asConverterFactory(contentType))
            .build()

        apiService = retrofit.create(MasterDataApiService::class.java)
    }

    @After
    fun tearDown() {
        mockWebServer.shutdown()
    }

    @Test
    fun getCategories_generatesCanonicalRelativeUrl() = runTest {
        mockWebServer.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setHeader("Content-Type", "application/json")
                .setBody("""{"success":true,"data":[]}""")
        )

        apiService.getCategories(page = 1, limit = 50)

        val recordedRequest = mockWebServer.takeRequest()
        assertEquals("/api/v1/categories?page=1&limit=50", recordedRequest.path)
        assertEquals("GET", recordedRequest.method)
    }

    @Test
    fun searchMedicines_sendsTheTextAndReadsTheList() = runTest {
        mockWebServer.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setHeader("Content-Type", "application/json")
                .setBody(
                    """{"success":true,"data":[{"id":12808,"name":"Napa","genericName":"Paracetamol","strength":null,
                    "dosageForm":"TABLET","dosageFormDetail":"Tablet","company":"Beximco"}],
                    "meta":{"page":1,"limit":10,"total":1,"totalPages":1,"hasPreviousPage":false,"hasNextPage":false}}"""
                )
        )

        val found = apiService.searchMedicines("napa 500").body()!!.data.single()

        assertEquals("/api/v1/medicines?search=napa%20500&limit=10", mockWebServer.takeRequest().path)
        assertEquals("Napa", found.name)
        assertEquals(null, found.strength)
    }

    @Test
    fun postCategories_generatesCanonicalRelativeUrl() = runTest {
        mockWebServer.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setHeader("Content-Type", "application/json")
                .setBody("""{"success":true,"data":{"id":"cat_123","name":"Groceries","slug":"groceries"}}""")
        )

        val requestPayload = CreateCategoryRequestDto(
            name = "Groceries",
            description = "Daily essential items"
        )
        apiService.createCategory(requestPayload)

        val recordedRequest = mockWebServer.takeRequest()
        assertEquals("/api/v1/categories", recordedRequest.path)
        assertEquals("POST", recordedRequest.method)
    }

    @Test
    fun getProducts_generatesCanonicalRelativeUrl() = runTest {
        mockWebServer.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setHeader("Content-Type", "application/json")
                .setBody("""{"success":true,"data":[]}""")
        )

        apiService.getProducts(page = 1, limit = 50)

        val recordedRequest = mockWebServer.takeRequest()
        assertEquals("/api/v1/products?page=1&limit=50", recordedRequest.path)
        assertEquals("GET", recordedRequest.method)
    }

    @Test
    fun postProducts_generatesCanonicalRelativeUrl() = runTest {
        mockWebServer.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setHeader("Content-Type", "application/json")
                .setBody("""{"success":true,"data":{"id":"prod_123","name":"Rice 5kg","purchasePrice":400.0,"sellingPrice":450.0}}""")
        )

        val requestPayload = CreateProductRequestDto(
            name = "Rice 5kg",
            purchasePrice = 400.0,
            sellingPrice = 450.0
        )
        apiService.createProduct(requestPayload)

        val recordedRequest = mockWebServer.takeRequest()
        assertEquals("/api/v1/products", recordedRequest.path)
        assertEquals("POST", recordedRequest.method)
    }
}
