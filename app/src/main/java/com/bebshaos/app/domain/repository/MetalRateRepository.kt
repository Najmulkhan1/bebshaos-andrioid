package com.bebshaos.app.domain.repository

import com.bebshaos.app.domain.model.MetalRate
import kotlinx.coroutines.flow.Flow

interface MetalRateRepository {
    /** The last known rates, kept on the device so the POS can price offline. */
    fun observeRates(organizationId: String): Flow<List<MetalRate>>

    suspend fun refresh(organizationId: String): Result<List<MetalRate>>

    /** Saves the rates sent; the others keep their last value. Needs a connection. */
    suspend fun setRates(organizationId: String, rates: List<MetalRate>): Result<List<MetalRate>>
}
