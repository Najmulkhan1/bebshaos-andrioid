package com.bebshaos.app.domain.model

/** A batch (lot) of a medicine on the shelf: its own batch number, expiry and quantity. */
data class ProductBatch(
    val id: String,
    val productId: String,
    val productName: String,
    val unit: String?,
    val branchName: String?,
    val batchNo: String,
    /** YYYY-MM-DD */
    val expiryDate: String,
    val quantity: Double,
    val unitCost: Double,
    val daysToExpiry: Int,
    val isExpired: Boolean
) {
    val stockValue: Double get() = quantity * unitCost
}

data class BatchSummary(
    val withinDays: Int,
    val expiredCount: Int,
    val expiredValue: Double,
    val expiringCount: Int,
    val expiringValue: Double
)

/** Filter for the expiry list; values match the server's BatchExpiryStatus. */
enum class BatchFilter(val serverValue: String?, val label: String) {
    EXPIRING("EXPIRING", "শীঘ্রই শেষ হবে"),
    EXPIRED("EXPIRED", "মেয়াদ শেষ"),
    ALL(null, "সব ব্যাচ")
}
