package com.bebshaos.app.domain.model

import kotlinx.serialization.Serializable
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** Transport owners: vehicles, their fares and their costs. Same lists as the web app and the server. */
object Fleet {
    val vehicleTypes = listOf(
        "TRUCK" to "ট্রাক", "COVERED_VAN" to "কাভার্ড ভ্যান", "PICKUP" to "পিকআপ", "BUS" to "বাস", "MICROBUS" to "মাইক্রোবাস",
        "CAR" to "প্রাইভেট কার", "CNG" to "সিএনজি", "AUTO_RICKSHAW" to "অটোরিকশা", "MOTORCYCLE" to "মোটরসাইকেল",
        "TRACTOR" to "ট্রাক্টর", "OTHER" to "অন্য গাড়ি"
    )
    val tripKinds = listOf("TRIP" to "ট্রিপ", "RENT" to "ভাড়া / রিজার্ভ", "DAILY" to "দৈনিক জমা")
    val costTypes = listOf(
        "FUEL" to "তেল / গ্যাস", "DRIVER" to "ড্রাইভার ও হেলপার", "TOLL" to "টোল ও ঘাট", "REPAIR" to "মেরামত ও সার্ভিসিং",
        "TYRE" to "টায়ার ও ব্যাটারি", "PAPERS" to "কাগজপত্র", "GARAGE" to "গ্যারেজ / পার্কিং", "FINE" to "মামলা / জরিমানা", "OTHER" to "অন্যান্য"
    )
    val payMethods = listOf("CASH" to "নগদ", "BKASH" to "বিকাশ", "NAGAD" to "নগদ (Nagad)", "BANK" to "ব্যাংক")

    fun label(list: List<Pair<String, String>>, key: String) = list.firstOrNull { it.first == key }?.second ?: key
}

data class VehicleAlert(val text: String, val late: Boolean)

@Serializable
data class FleetVehicle(
    val id: String,
    val branchId: String,
    val type: String,
    val plate: String,
    val model: String? = null,
    val driverName: String? = null,
    val driverPhone: String? = null,
    val odometer: Int? = null,
    val nextServiceKm: Int? = null,
    val fitnessExpiry: String? = null,
    val taxTokenExpiry: String? = null,
    val insuranceExpiry: String? = null,
    val routePermitExpiry: String? = null,
    val note: String? = null,
    val archivedAt: String? = null
) {
    val isActive: Boolean get() = archivedAt == null

    /** Papers that end within 30 days and a service within 500 km, the overdue ones first. */
    fun alerts(today: LocalDate = LocalDate.now()): List<VehicleAlert> {
        if (!isActive) return emptyList()
        val papers = listOf("ফিটনেস" to fitnessExpiry, "ট্যাক্স টোকেন" to taxTokenExpiry, "ইন্স্যুরেন্স" to insuranceExpiry, "রুট পারমিট" to routePermitExpiry)
            .mapNotNull { (name, iso) ->
                val date = iso?.let { runCatching { LocalDate.parse(it.take(10)) }.getOrNull() } ?: return@mapNotNull null
                val left = ChronoUnit.DAYS.between(today, date)
                when {
                    left > 30 -> null
                    left < 0 -> VehicleAlert("$name-এর মেয়াদ শেষ", true)
                    left == 0L -> VehicleAlert("$name-এর মেয়াদ আজ শেষ", false)
                    else -> VehicleAlert("$name-এর মেয়াদ আর $left দিন", false)
                }
            }
        val km = if (nextServiceKm != null && odometer != null) nextServiceKm - odometer else null
        val service = when {
            km == null || km > 500 -> null
            km <= 0 -> VehicleAlert("সার্ভিসিংয়ের সময় হয়েছে", true)
            else -> VehicleAlert("সার্ভিসিং আর $km কিমি পরে", false)
        }
        return (papers + listOfNotNull(service)).sortedByDescending { it.late }
    }
}

@Serializable
data class FleetCustomer(val id: String, val name: String)

@Serializable
data class FleetTrip(
    val id: String,
    val kind: String,
    val tripDate: String,
    val fromPlace: String? = null,
    val toPlace: String? = null,
    val amount: String,
    val paidAmount: String,
    val note: String? = null,
    val customer: FleetCustomer? = null
)

@Serializable
data class FleetExpense(val amount: String, val note: String? = null)

@Serializable
data class FleetCost(
    val id: String,
    val type: String,
    val costDate: String,
    val litres: String? = null,
    val odometer: Int? = null,
    val expense: FleetExpense
)

@Serializable
data class FleetEntries(val trips: List<FleetTrip> = emptyList(), val costs: List<FleetCost> = emptyList())

/** A limit of null means the plan has none. */
@Serializable
data class PlanMeter(val used: Int = 0, val limit: Int? = null) {
    val isFull: Boolean get() = limit != null && used >= limit
    override fun toString() = if (limit == null) "$used" else "$used/$limit"
}

/** What the plan allows. One trip, hire or daily deposit is one bill; costs are not counted. */
@Serializable
data class FleetLimits(val vehicles: PlanMeter = PlanMeter(), val bills: PlanMeter = PlanMeter())

@Serializable
data class VehicleSummary(val vehicleId: String, val trips: Int = 0, val income: Double = 0.0, val cost: Double = 0.0, val profit: Double = 0.0)

@Serializable
data class FleetSummary(val income: Double = 0.0, val cost: Double = 0.0, val profit: Double = 0.0, val vehicles: List<VehicleSummary> = emptyList())
