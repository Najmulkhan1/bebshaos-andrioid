package com.bebshaos.app.domain.repository

import com.bebshaos.app.data.remote.api.CostRequest
import com.bebshaos.app.data.remote.api.TripRequest
import com.bebshaos.app.data.remote.api.VehicleRequest
import com.bebshaos.app.domain.model.FleetEntries
import com.bebshaos.app.domain.model.FleetLimits
import com.bebshaos.app.domain.model.FleetSummary
import com.bebshaos.app.domain.model.FleetVehicle
import java.time.YearMonth

/** Vehicle accounts live on the server, so every call needs the internet. */
interface FleetRepository {
    suspend fun vehicles(): Result<List<FleetVehicle>>

    /** Vehicles in use and bills this month, against the plan. */
    suspend fun limits(): Result<FleetLimits>

    /** Adds a vehicle, or changes the one with this [id]. */
    suspend fun saveVehicle(id: String?, request: VehicleRequest): Result<FleetVehicle>
    suspend fun setArchived(id: String, archived: Boolean): Result<FleetVehicle>

    suspend fun summary(month: YearMonth): Result<FleetSummary>
    suspend fun entries(vehicleId: String, month: YearMonth): Result<FleetEntries>

    /** Safe to repeat with the same idempotency key. */
    suspend fun addTrip(request: TripRequest): Result<Unit>
    suspend fun addCost(request: CostRequest): Result<Unit>
    suspend fun cancelTrip(id: String): Result<Unit>
    suspend fun cancelCost(id: String): Result<Unit>
}
