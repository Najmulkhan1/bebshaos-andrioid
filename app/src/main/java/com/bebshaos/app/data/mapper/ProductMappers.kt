package com.bebshaos.app.data.mapper

import com.bebshaos.app.data.local.entity.ProductEntity
import com.bebshaos.app.data.remote.dto.ProductDto
import com.bebshaos.app.data.remote.dto.ProductUnitDto
import com.bebshaos.app.domain.model.Product
import com.bebshaos.app.domain.model.ProductMetal
import com.bebshaos.app.domain.model.ProductPack
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json

private val packJson = Json { ignoreUnknownKeys = true }
private val packListSerializer = ListSerializer(ProductUnitDto.serializer())

fun List<ProductPack>.toPackJson(): String? =
    if (isEmpty()) null
    else packJson.encodeToString(packListSerializer, map { ProductUnitDto(it.name, it.factor, it.barcode) })

fun String?.toPacks(): List<ProductPack> {
    if (this.isNullOrBlank()) return emptyList()
    return runCatching { packJson.decodeFromString(packListSerializer, this) }
        .getOrDefault(emptyList())
        .filter { it.name.isNotBlank() && it.factor > 1 }
        .map { ProductPack(it.name, it.factor, it.barcode) }
        .sortedBy { it.factor }
}

fun List<ProductUnitDto>.toPacks(): List<ProductPack> =
    filter { it.name.isNotBlank() && it.factor > 1 }
        .map { ProductPack(it.name, it.factor, it.barcode) }
        .sortedBy { it.factor }

fun List<ProductPack>.toUnitDtos(): List<ProductUnitDto> =
    map { ProductUnitDto(name = it.name.trim(), factor = it.factor, barcode = it.barcode?.trim()?.ifBlank { null }) }

/**
 * Server product -> local row. [organizationId] is the active tenant, enforced on every row.
 * When the response has no `units`, [existingUnitsJson] (the packs already on the device) is kept.
 */
fun ProductDto.toEntity(
    organizationId: String,
    syncedAt: Long = System.currentTimeMillis(),
    existingUnitsJson: String? = null
): ProductEntity =
    ProductEntity(
        id = id,
        organizationId = organizationId,
        categoryId = categoryId,
        categoryName = category?.name,
        name = name,
        sku = sku,
        barcode = barcode,
        brand = brand,
        unit = unit,
        purchasePrice = purchasePrice,
        sellingPrice = sellingPrice,
        taxRate = taxRate,
        minStock = minStock,
        status = status,
        createdAt = createdAt,
        updatedAt = updatedAt,
        syncedAt = syncedAt,
        trackBatch = trackBatch,
        genericName = genericName,
        strength = strength,
        dosageForm = dosageForm,
        requiresPrescription = requiresPrescription,
        rack = rack,
        shelfRow = shelfRow,
        // An explicit list (even empty) is the truth; only a missing one keeps the device's packs.
        unitsJson = if (units != null) units.toPacks().toPackJson() else existingUnitsJson,
        metalType = metalType,
        metalPurity = metalPurity,
        weightGrams = weightGrams,
        makingChargeType = makingChargeType,
        makingCharge = makingCharge,
        stonePrice = stonePrice,
        trackStock = trackStock,
        trackSerial = trackSerial,
        warrantyMonths = warrantyMonths,
        size = size,
        color = color,
        variantGroup = variantGroup,
        wholesalePrice = wholesalePrice
    )

fun ProductEntity.toDomain(): Product =
    Product(
        id = id,
        organizationId = organizationId,
        categoryId = categoryId,
        categoryName = categoryName,
        name = name,
        sku = sku,
        barcode = barcode,
        brand = brand,
        unit = unit,
        purchasePrice = purchasePrice,
        sellingPrice = sellingPrice,
        taxRate = taxRate,
        minStock = minStock,
        status = status,
        trackBatch = trackBatch,
        genericName = genericName,
        strength = strength,
        dosageForm = dosageForm,
        requiresPrescription = requiresPrescription,
        rack = rack,
        shelfRow = shelfRow,
        units = unitsJson.toPacks(),
        metal = toMetal(),
        trackStock = trackStock,
        trackSerial = trackSerial,
        warrantyMonths = warrantyMonths,
        size = size,
        color = color,
        variantGroup = variantGroup,
        wholesalePrice = wholesalePrice
    )

/** Null unless the item has a metal, a purity and a weight. */
fun ProductEntity.toMetal(): ProductMetal? {
    val grams = weightGrams ?: return null
    return ProductMetal(
        type = metalType ?: return null,
        purity = metalPurity ?: return null,
        weightGrams = grams,
        makingChargeType = makingChargeType,
        makingCharge = makingCharge ?: 0.0,
        stonePrice = stonePrice ?: 0.0
    )
}

fun ProductEntity.withMetal(metal: ProductMetal?): ProductEntity = copy(
    metalType = metal?.type,
    metalPurity = metal?.purity,
    weightGrams = metal?.weightGrams,
    makingChargeType = metal?.makingChargeType,
    makingCharge = metal?.makingCharge,
    stonePrice = metal?.stonePrice
)
