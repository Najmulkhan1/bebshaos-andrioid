package com.bebshaos.app.domain.model

data class Organization(
    val id: String,
    val name: String,
    val slug: String,
    val status: String,
    val roleName: String? = null,
    val businessType: String = BusinessTypes.RETAIL
) {
    val isPharmacy: Boolean get() = businessType == BusinessTypes.PHARMACY
    val isJewellery: Boolean get() = businessType == BusinessTypes.JEWELLERY
    val isRestaurant: Boolean get() = businessType == BusinessTypes.RESTAURANT
}

object BusinessTypes {
    const val RETAIL = "RETAIL"
    const val PHARMACY = "PHARMACY"
    const val JEWELLERY = "JEWELLERY"
    const val RESTAURANT = "RESTAURANT"

    /** Business types the server accepts, with their Bangla labels (same list as the web app). */
    val options: List<Pair<String, String>> = listOf(
        RETAIL to "খুচরা দোকান",
        PHARMACY to "ফার্মেসি / ওষুধ",
        "ELECTRONICS" to "ইলেকট্রনিক্স",
        "CLOTHING" to "কাপড় / ফ্যাশন",
        "HARDWARE" to "হার্ডওয়্যার",
        RESTAURANT to "রেস্টুরেন্ট",
        "WHOLESALE" to "পাইকারি",
        "OIL_LUBRICANTS" to "তেল / লুব্রিকেন্ট",
        "FUEL_STATION" to "ফুয়েল স্টেশন",
        "AUTO_PARTS" to "অটো পার্টস",
        JEWELLERY to "জুয়েলারি / স্বর্ণ",
        "OTHER" to "অন্যান্য"
    )
}

/**
 * Menus a business type has no use for (same rule as the web app's navigation.ts).
 * The screens still exist; they are only left out of the menus.
 */
object BusinessMenus {
    private val withoutProducts = setOf("TRANSPORT")
    private val withoutBarcodes = setOf("TRANSPORT", "RESTAURANT", "FUEL_STATION")

    /** POS, products and stock. */
    fun showsProducts(businessType: String?): Boolean = businessType !in withoutProducts
    fun showsBarcodes(businessType: String?): Boolean = businessType !in withoutBarcodes
}
