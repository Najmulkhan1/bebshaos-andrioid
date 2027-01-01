package com.bebshaos.app.domain.repository

import com.bebshaos.app.domain.model.FuelDip
import com.bebshaos.app.domain.model.FuelDipInput
import com.bebshaos.app.domain.model.FuelReadingInput
import com.bebshaos.app.domain.model.FuelShift
import com.bebshaos.app.domain.model.FuelStation
import com.bebshaos.app.domain.model.Product
import com.bebshaos.app.domain.model.SerialRecord
import com.bebshaos.app.domain.model.VariantDesign
import com.bebshaos.app.domain.model.VariantInput
import java.math.BigDecimal

/** Features of one kind of shop: electronics, clothing and fuel stations. All of them need the internet. */
interface ShopTypeRepository {
    suspend fun serials(search: String, page: Int): Result<List<SerialRecord>>
    suspend fun registerSerials(branchId: String, productId: String, serials: List<String>): Result<Unit>
    suspend fun deleteSerial(id: String): Result<Unit>

    /** The created products, in the order of [variants]. */
    suspend fun createVariants(organizationId: String, design: VariantDesign, variants: List<VariantInput>): Result<List<Product>>

    suspend fun station(branchId: String): Result<FuelStation>
    suspend fun createTank(branchId: String, productId: String, name: String, capacity: BigDecimal): Result<Unit>
    suspend fun deleteTank(id: String): Result<Unit>
    suspend fun createNozzle(tankId: String, name: String, meter: BigDecimal): Result<Unit>
    suspend fun setMeter(nozzleId: String, meter: BigDecimal): Result<Unit>
    suspend fun deleteNozzle(id: String): Result<Unit>

    suspend fun shifts(branchId: String): Result<List<FuelShift>>
    suspend fun openShift(branchId: String, attendant: String?): Result<FuelShift>

    /** Safe to repeat: the server makes one sale per shift. */
    suspend fun closeShift(id: String, readings: List<FuelReadingInput>, countedCash: BigDecimal?, note: String?): Result<FuelShift>

    /** Bills fuel to a customer's khata; the same [key] is never billed twice. Returns the sale number. */
    suspend fun billOnCredit(
        organizationId: String, branchId: String, customerId: String, productId: String,
        litres: BigDecimal, unitPrice: BigDecimal, note: String?, key: String
    ): Result<String>

    suspend fun dips(branchId: String): Result<List<FuelDip>>
    suspend fun recordDips(branchId: String, dips: List<FuelDipInput>): Result<Unit>

    companion object {
        const val SERIAL_PAGE = 30
    }
}
