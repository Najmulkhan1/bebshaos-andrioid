package com.bebshaos.app.data.repository

import com.bebshaos.app.data.local.dao.ProductDao
import com.bebshaos.app.data.mapper.toDomain
import com.bebshaos.app.data.mapper.toEntity
import com.bebshaos.app.data.remote.api.CloseFuelShiftRequest
import com.bebshaos.app.data.remote.api.CreateFuelNozzleRequest
import com.bebshaos.app.data.remote.api.CreateFuelTankRequest
import com.bebshaos.app.data.remote.api.CreateVariantsRequest
import com.bebshaos.app.data.remote.api.DataEnvelope
import com.bebshaos.app.data.remote.api.FuelDipsRequest
import com.bebshaos.app.data.remote.api.FuelMeterRequest
import com.bebshaos.app.data.remote.api.OpenFuelShiftRequest
import com.bebshaos.app.data.remote.api.RegisterSerialsRequest
import com.bebshaos.app.data.remote.api.SalesApiService
import com.bebshaos.app.data.remote.api.ShopTypeApiService
import com.bebshaos.app.data.remote.api.VariantRequest
import com.bebshaos.app.data.remote.dto.CreateSaleItemRequestDto
import com.bebshaos.app.data.remote.dto.CreateSaleRequestDto
import com.bebshaos.app.domain.model.FuelDipInput
import com.bebshaos.app.domain.model.FuelReadingInput
import com.bebshaos.app.domain.model.Product
import com.bebshaos.app.domain.model.VariantDesign
import com.bebshaos.app.domain.model.VariantInput
import com.bebshaos.app.domain.repository.ShopTypeRepository
import retrofit2.Response
import java.math.BigDecimal

class ShopTypeRepositoryImpl(
    private val api: ShopTypeApiService,
    private val salesApi: SalesApiService,
    private val productDao: ProductDao
) : ShopTypeRepository {

    override suspend fun serials(search: String, page: Int) =
        call { api.serials(search.trim().ifBlank { null }, page, ShopTypeRepository.SERIAL_PAGE) }

    override suspend fun registerSerials(branchId: String, productId: String, serials: List<String>) =
        call { api.registerSerials(RegisterSerialsRequest(branchId, productId, serials)) }.map { }

    override suspend fun deleteSerial(id: String) = call { api.deleteSerial(id) }.map { }

    override suspend fun createVariants(organizationId: String, design: VariantDesign, variants: List<VariantInput>): Result<List<Product>> =
        call {
            api.createVariants(
                CreateVariantsRequest(
                    name = design.name, categoryId = design.categoryId, brand = design.brand, unit = design.unit,
                    purchasePrice = design.purchasePrice.toDouble(), sellingPrice = design.sellingPrice.toDouble(),
                    variantGroup = design.variantGroup,
                    variants = variants.map { VariantRequest(it.size, it.color, it.barcode, it.sellingPrice.toDouble()) }
                )
            )
        }.map { created ->
            val rows = created.map { it.toEntity(organizationId) }
            productDao.upsertProducts(rows)
            rows.map { it.toDomain() }
        }

    override suspend fun station(branchId: String) = call { api.station(branchId) }

    override suspend fun createTank(branchId: String, productId: String, name: String, capacity: BigDecimal) =
        call { api.createTank(CreateFuelTankRequest(branchId, productId, name, capacity.toDouble())) }.map { }

    override suspend fun deleteTank(id: String) = call { api.deleteTank(id) }.map { }

    override suspend fun createNozzle(tankId: String, name: String, meter: BigDecimal) =
        call { api.createNozzle(CreateFuelNozzleRequest(tankId, name, meter.toDouble())) }.map { }

    override suspend fun setMeter(nozzleId: String, meter: BigDecimal) =
        call { api.setMeter(nozzleId, FuelMeterRequest(meter.toDouble())) }.map { }

    override suspend fun deleteNozzle(id: String) = call { api.deleteNozzle(id) }.map { }

    override suspend fun shifts(branchId: String) = call { api.shifts(branchId) }

    override suspend fun openShift(branchId: String, attendant: String?) =
        call { api.openShift(OpenFuelShiftRequest(branchId, attendant)) }

    override suspend fun closeShift(id: String, readings: List<FuelReadingInput>, countedCash: BigDecimal?, note: String?) =
        call { api.closeShift(id, CloseFuelShiftRequest(readings, countedCash?.toDouble(), note)) }

    override suspend fun billOnCredit(
        organizationId: String, branchId: String, customerId: String, productId: String,
        litres: BigDecimal, unitPrice: BigDecimal, note: String?, key: String
    ): Result<String> = apiCall(OFFLINE) {
        salesApi.createSale(
            organizationId,
            CreateSaleRequestDto(
                branchId = branchId,
                customerId = customerId,
                items = listOf(CreateSaleItemRequestDto(productId, litres.toDouble(), unitPrice.toDouble())),
                paidAmount = 0.0,
                note = note,
                idempotencyKey = key
            )
        )
    }.map { it.data.saleNumber }

    override suspend fun dips(branchId: String) = call { api.dips(branchId) }

    override suspend fun recordDips(branchId: String, dips: List<FuelDipInput>) =
        call { api.recordDips(FuelDipsRequest(branchId, dips)) }.map { }

    private suspend fun <T> call(request: suspend () -> Response<DataEnvelope<T>>): Result<T> = apiCall(OFFLINE, request).map { it.data }

    private companion object {
        const val OFFLINE = "ইন্টারনেট সংযোগ নেই। এই কাজে ইন্টারনেট লাগবে।"
    }
}
