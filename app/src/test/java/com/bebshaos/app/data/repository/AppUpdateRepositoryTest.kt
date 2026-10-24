package com.bebshaos.app.data.repository

import com.bebshaos.app.data.remote.api.AppUpdateApiService
import com.bebshaos.app.data.remote.dto.ApiEnvelope
import com.bebshaos.app.data.remote.dto.AppUpdateDto
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppUpdateRepositoryTest {

    private class FakeAppUpdateApiService(
        private val dto: AppUpdateDto? = null,
        private val throwError: Boolean = false
    ) : AppUpdateApiService {
        override suspend fun checkUpdate(
            platform: String,
            currentVersionCode: Int,
            currentVersionName: String
        ): ApiEnvelope<AppUpdateDto> {
            if (throwError) throw RuntimeException("Network error")
            return ApiEnvelope(success = true, data = dto)
        }
    }

    @Test
    fun checkForUpdate_updateAvailable_returnsAppUpdateInfo() = runTest {
        val fakeDto = AppUpdateDto(
            isUpdateAvailable = true,
            latestVersionCode = 2,
            latestVersionName = "1.0.1",
            minSupportedVersionCode = 1,
            isForceUpdate = false,
            title = "নতুন আপডেট!",
            releaseNotes = "ফিক্স",
            downloadUrl = "https://example.com/app.apk",
            source = "website"
        )
        val repo = AppUpdateRepositoryImpl(FakeAppUpdateApiService(dto = fakeDto))

        val result = repo.checkForUpdate()

        assertTrue(result.isSuccess)
        val info = result.getOrNull()
        assertNotNull(info)
        assertEquals("1.0.1", info?.latestVersionName)
        assertEquals(false, info?.isForceUpdate)
    }

    @Test
    fun checkForUpdate_noUpdateAvailable_returnsNull() = runTest {
        val fakeDto = AppUpdateDto(
            isUpdateAvailable = false,
            latestVersionCode = 1,
            latestVersionName = "1.0.0",
            minSupportedVersionCode = 1,
            isForceUpdate = false
        )
        val repo = AppUpdateRepositoryImpl(FakeAppUpdateApiService(dto = fakeDto))

        val result = repo.checkForUpdate()

        assertTrue(result.isSuccess)
        assertNull(result.getOrNull())
    }

    @Test
    fun checkForUpdate_networkFailure_returnsFailure() = runTest {
        val repo = AppUpdateRepositoryImpl(FakeAppUpdateApiService(throwError = true))

        val result = repo.checkForUpdate()

        assertTrue(result.isFailure)
    }
}
