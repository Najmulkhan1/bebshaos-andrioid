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
    val isElectronics: Boolean get() = businessType == BusinessTypes.ELECTRONICS
    val isClothing: Boolean get() = businessType == BusinessTypes.CLOTHING
    val isFuelStation: Boolean get() = businessType == BusinessTypes.FUEL_STATION
}

object BusinessTypes {
    const val RETAIL = "RETAIL"
    const val PHARMACY = "PHARMACY"
    const val JEWELLERY = "JEWELLERY"
    const val RESTAURANT = "RESTAURANT"
    const val ELECTRONICS = "ELECTRONICS"
    const val CLOTHING = "CLOTHING"
    const val FUEL_STATION = "FUEL_STATION"

    /** Business types the server accepts, with their Bangla labels (same list as the web app). */
    val options: List<Pair<String, String>> = listOf(
        RETAIL to "খুচরা দোকান",
        PHARMACY to "ফার্মেসি / ওষুধ",
        ELECTRONICS to "ইলেকট্রনিক্স",
        CLOTHING to "কাপড় / ফ্যাশন",
        "HARDWARE" to "হার্ডওয়্যার",
        RESTAURANT to "রেস্টুরেন্ট",
        "WHOLESALE" to "পাইকারি",
        "OIL_LUBRICANTS" to "তেল / লুব্রিকেন্ট",
        FUEL_STATION to "ফুয়েল স্টেশন",
        "AUTO_PARTS" to "অটো পার্টস",
        JEWELLERY to "জুয়েলারি / স্বর্ণ",
        "OTHER" to "অন্যান্য"
    )
}
