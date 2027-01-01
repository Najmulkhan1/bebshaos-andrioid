package com.bebshaos.app.di

import android.content.Context
import com.bebshaos.app.BuildConfig
import com.bebshaos.app.data.local.EncryptedPreferencesSecureStorage
import com.bebshaos.app.data.local.SecureStorage
import com.bebshaos.app.data.remote.api.AuthApiService
import com.bebshaos.app.data.remote.authenticator.TokenAuthenticator
import com.bebshaos.app.data.remote.interceptor.AuthInterceptor
import com.bebshaos.app.data.repository.AuthRepositoryImpl
import com.bebshaos.app.domain.repository.AuthRepository
import com.jakewharton.retrofit2.converter.kotlinx.serialization.asConverterFactory
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import java.util.concurrent.TimeUnit

/**
 * Service locator and dependency container.
 * Configurable base URL for local development or remote server.
 */
class AppContainer(private val context: Context) {

    val secureStorage: SecureStorage by lazy {
        EncryptedPreferencesSecureStorage(context)
    }

    private val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
        isLenient = true
    }

    var baseUrl: String = BuildConfig.DEFAULT_BASE_URL
        private set

    private val rawOkHttpClient: OkHttpClient by lazy {
        val logging = HttpLoggingInterceptor().apply {
            level = if (BuildConfig.DEBUG) HttpLoggingInterceptor.Level.BASIC else HttpLoggingInterceptor.Level.NONE
        }
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .writeTimeout(20, TimeUnit.SECONDS)
            .addInterceptor(logging)
            .build()
    }

    val tokenAuthenticator: TokenAuthenticator by lazy {
        TokenAuthenticator(
            secureStorage = secureStorage,
            rawOkHttpClient = rawOkHttpClient,
            baseUrl = baseUrl
        )
    }

    val authenticatedOkHttpClient: OkHttpClient by lazy {
        val authInterceptor = AuthInterceptor(secureStorage)
        val logging = HttpLoggingInterceptor().apply {
            // BASIC logs request line and response line without headers or body, preventing token exposure
            level = if (BuildConfig.DEBUG) HttpLoggingInterceptor.Level.BASIC else HttpLoggingInterceptor.Level.NONE
        }

        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .writeTimeout(20, TimeUnit.SECONDS)
            .addInterceptor(authInterceptor)
            .addInterceptor(logging)
            .authenticator(tokenAuthenticator)
            .build()
    }

    private val retrofit: Retrofit by lazy {
        val contentType = "application/json".toMediaType()
        Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(authenticatedOkHttpClient)
            .addConverterFactory(json.asConverterFactory(contentType))
            .build()
    }

    val authApiService: AuthApiService by lazy {
        retrofit.create(AuthApiService::class.java)
    }

    val masterDataApiService: com.bebshaos.app.data.remote.api.MasterDataApiService by lazy {
        retrofit.create(com.bebshaos.app.data.remote.api.MasterDataApiService::class.java)
    }

    val database: com.bebshaos.app.data.local.BebshaDatabase by lazy {
        com.bebshaos.app.data.local.BebshaDatabase.getInstance(context)
    }

    val masterDataRepository: com.bebshaos.app.domain.repository.MasterDataRepository by lazy {
        com.bebshaos.app.data.repository.MasterDataRepositoryImpl(
            masterDataApiService = masterDataApiService,
            categoryDao = database.categoryDao(),
            productDao = database.productDao(),
            customerDao = database.customerDao(),
            syncQueueDao = database.syncQueueDao(),
            json = json,
            metalRates = metalRateRepository::observeRates
        )
    }

    val metalRateRepository: com.bebshaos.app.domain.repository.MetalRateRepository by lazy {
        com.bebshaos.app.data.repository.MetalRateRepositoryImpl(
            api = retrofit.create(com.bebshaos.app.data.remote.api.MetalRateApiService::class.java),
            prefs = context.getSharedPreferences("bebshaos_metal_rates", Context.MODE_PRIVATE)
        )
    }

    val restaurantRepository: com.bebshaos.app.domain.repository.RestaurantRepository by lazy {
        com.bebshaos.app.data.repository.RestaurantRepositoryImpl(
            retrofit.create(com.bebshaos.app.data.remote.api.RestaurantApiService::class.java)
        )
    }

    val shopTypeRepository: com.bebshaos.app.domain.repository.ShopTypeRepository by lazy {
        com.bebshaos.app.data.repository.ShopTypeRepositoryImpl(
            api = retrofit.create(com.bebshaos.app.data.remote.api.ShopTypeApiService::class.java),
            salesApi = salesApiService,
            productDao = database.productDao()
        )
    }

    val salesApiService: com.bebshaos.app.data.remote.api.SalesApiService by lazy {
        retrofit.create(com.bebshaos.app.data.remote.api.SalesApiService::class.java)
    }

    val salesRepository: com.bebshaos.app.domain.repository.SalesRepository by lazy {
        com.bebshaos.app.data.repository.SalesRepositoryImpl(
            salesApiService = salesApiService,
            syncQueueDao = database.syncQueueDao(),
            context = context,
            json = json
        )
    }

    val bluetoothPrinterManager: com.bebshaos.app.printer.BluetoothPrinterManager by lazy {
        com.bebshaos.app.printer.RealBluetoothPrinterManager(context)
    }

    val syncApiService: com.bebshaos.app.data.remote.api.SyncApiService by lazy {
        retrofit.create(com.bebshaos.app.data.remote.api.SyncApiService::class.java)
    }

    val syncRepository: com.bebshaos.app.domain.repository.SyncRepository by lazy {
        com.bebshaos.app.data.repository.SyncRepositoryImpl(
            syncApiService = syncApiService,
            categoryDao = database.categoryDao(),
            productDao = database.productDao(),
            customerDao = database.customerDao(),
            syncQueueDao = database.syncQueueDao(),
            json = json
        )
    }

    val financeApiService: com.bebshaos.app.data.remote.api.FinanceApiService by lazy {
        retrofit.create(com.bebshaos.app.data.remote.api.FinanceApiService::class.java)
    }

    val financeRepository: com.bebshaos.app.domain.repository.FinanceRepository by lazy {
        com.bebshaos.app.data.repository.FinanceRepositoryImpl(financeApiService)
    }

    val operationsApiService: com.bebshaos.app.data.remote.api.OperationsApiService by lazy {
        retrofit.create(com.bebshaos.app.data.remote.api.OperationsApiService::class.java)
    }

    val operationsRepository: com.bebshaos.app.domain.repository.OperationsRepository by lazy {
        com.bebshaos.app.data.repository.OperationsRepositoryImpl(
            api = operationsApiService,
            productDao = database.productDao(),
            customerDao = database.customerDao()
        )
    }

    val notificationApiService: com.bebshaos.app.data.remote.api.NotificationApiService by lazy {
        retrofit.create(com.bebshaos.app.data.remote.api.NotificationApiService::class.java)
    }

    val notificationRepository: com.bebshaos.app.domain.repository.NotificationRepository by lazy {
        com.bebshaos.app.data.repository.NotificationRepositoryImpl(
            notificationApiService = notificationApiService,
            productDao = database.productDao(),
            customerDao = database.customerDao(),
            secureStorage = secureStorage
        )
    }

    val authRepository: AuthRepository by lazy {
        AuthRepositoryImpl(
            authApiService = authApiService,
            secureStorage = secureStorage,
            sessionRevokedEvents = tokenAuthenticator.sessionRevokedEvents
        )
    }

    val appUpdateApiService: com.bebshaos.app.data.remote.api.AppUpdateApiService by lazy {
        retrofit.create(com.bebshaos.app.data.remote.api.AppUpdateApiService::class.java)
    }

    val appUpdateRepository: com.bebshaos.app.domain.repository.AppUpdateRepository by lazy {
        com.bebshaos.app.data.repository.AppUpdateRepositoryImpl(appUpdateApiService)
    }
}
