package com.bebshaos.app.domain.model

data class Category(
    val id: String,
    val organizationId: String,
    val name: String,
    val slug: String,
    val description: String?,
    val parentId: String?,
    val status: String
)

data class Product(
    val id: String,
    val organizationId: String,
    val categoryId: String?,
    val categoryName: String?,
    val name: String,
    val sku: String?,
    val barcode: String?,
    val brand: String?,
    val unit: String,
    val purchasePrice: Double,
    val sellingPrice: Double,
    val taxRate: Double,
    val minStock: Int,
    val status: String,
    // Pharmacy (all optional; ignored by other business types)
    val trackBatch: Boolean = false,
    val genericName: String? = null,
    val strength: String? = null,
    val dosageForm: String? = null,
    val requiresPrescription: Boolean = false,
    val rack: String? = null,
    val shelfRow: String? = null,
    /** Packs of the base unit, e.g. পাতা = 10, বক্স = 100. Stock and prices stay in the base unit. */
    val units: List<ProductPack> = emptyList(),
    /** Set for gold and silver items, which are priced by weight from the shop's rate. */
    val metal: ProductMetal? = null,
    /** Today's price of a gold/silver item; null for other products or when no rate is set. */
    val metalPricing: MetalPricing? = null,
    /** False for cooked food and services, which sell without counting stock. */
    val trackStock: Boolean = true,
    /** Each piece is sold with its IMEI / serial number. */
    val trackSerial: Boolean = false,
    /** Months of warranty from the day of sale; null for none. */
    val warrantyMonths: Int? = null,
    val size: String? = null,
    val color: String? = null,
    /** Shared by all sizes and colors of one design. */
    val variantGroup: String? = null,
    /** Price for trade buyers; null when [sellingPrice] applies to everyone. */
    val wholesalePrice: Double? = null
) {
    /** What the item sells for now. Use this, not [sellingPrice], wherever a price is shown or charged. */
    val currentPrice: Double get() = metalPricing?.total?.toDouble() ?: sellingPrice

    /** [currentPrice], or the wholesale price for a trade buyer when the product has one. */
    fun priceFor(wholesale: Boolean): Double =
        if (wholesale && metalPricing == null) wholesalePrice ?: currentPrice else currentPrice
}

/** Wholesale price sent when a product is saved; a null [price] removes it. */
data class ProductWholesaleChange(val price: Double?)

/** IMEI/serial and warranty settings sent when a product is saved. */
data class ProductSerialFields(val trackSerial: Boolean, val warrantyMonths: Int?)

/** Pharmacy fields sent when a product is saved. */
data class ProductPharmacyFields(
    val trackBatch: Boolean = false,
    val genericName: String? = null,
    val strength: String? = null,
    val dosageForm: String? = null,
    val requiresPrescription: Boolean = false,
    val rack: String? = null,
    val shelfRow: String? = null,
    val units: List<ProductPack> = emptyList()
)

fun Product.pharmacyFields(): ProductPharmacyFields = ProductPharmacyFields(
    trackBatch = trackBatch,
    genericName = genericName,
    strength = strength,
    dosageForm = dosageForm,
    requiresPrescription = requiresPrescription,
    rack = rack,
    shelfRow = shelfRow,
    units = units
)

/** A pack of a product's base unit: [factor] base units, optionally with its own barcode. */
data class ProductPack(
    val name: String,
    val factor: Int,
    val barcode: String? = null
)

data class Customer(
    val id: String,
    val organizationId: String,
    val branchId: String?,
    val customerCode: String,
    val name: String,
    val avatar: String?,
    val phone: String?,
    val alternatePhone: String?,
    val email: String?,
    val address: String?,
    val openingBalance: Double,
    val creditLimit: Double,
    val notes: String?,
    val status: String
)

data class InventoryItem(
    val id: String,
    val productId: String,
    val productName: String,
    val sku: String?,
    val barcode: String? = null,
    val branchId: String,
    val branchName: String? = null,
    val quantity: Double,
    val unit: String,
    val minStock: Int = 5,
    val sellingPrice: Double = 0.0,
    val categoryName: String? = null
)

data class InventoryMovement(
    val id: String,
    val productId: String,
    val productName: String,
    val branchId: String,
    val branchName: String? = null,
    val quantity: Double,
    val movementType: String,
    val reason: String? = null,
    val referenceType: String? = null,
    val referenceId: String? = null,
    val userName: String? = null,
    val createdAt: String? = null
)
