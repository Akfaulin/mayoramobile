package com.example.mayoramobilelanjut.model

import com.google.gson.JsonDeserializationContext
import com.google.gson.JsonDeserializer
import com.google.gson.JsonElement
import com.google.gson.JsonPrimitive
import com.google.gson.JsonSerializationContext
import com.google.gson.JsonSerializer
import java.io.Serializable
import java.lang.reflect.Type

class FlexibleCategoryAdapter : JsonDeserializer<String>, JsonSerializer<String> {
    override fun deserialize(
        json: JsonElement?,
        typeOfT: Type?,
        context: JsonDeserializationContext?
    ): String {
        if (json == null || json.isJsonNull) return "Biskuit"
        if (json.isJsonPrimitive) {
            return json.asString.trim().ifEmpty { "Biskuit" }
        }
        if (json.isJsonObject) {
            val obj = json.asJsonObject
            val nameEl = obj.get("name") ?: obj.get("category_name") ?: obj.get("title")
            if (nameEl != null && !nameEl.isJsonNull && nameEl.isJsonPrimitive) {
                return nameEl.asString.trim().ifEmpty { "Biskuit" }
            }
        }
        return "Biskuit"
    }

    override fun serialize(
        src: String?,
        typeOfSrc: Type?,
        context: JsonSerializationContext?
    ): JsonElement {
        return JsonPrimitive(src ?: "Biskuit")
    }
}

data class User(
    val id: Long = 0,
    val name: String = "",
    val email: String = "",
    val role: String = "reseller", // admin, reseller, kurir, warehouse, finance
    val phone: String? = null,
    val address: String? = null,
    val store_name: String? = null,
    val discount_tier: String? = "Silver"
) : Serializable

data class Fleet(
    val id: Long = 0,
    val plate_number: String = "",
    val model_name: String = "",
    val capacity_kg: Int = 1000,
    val status: String = "available",
    val notes: String? = null,
    val current_lat: Double = -7.8166,
    val current_lng: Double = 112.0116
) : Serializable

data class Product(
    val id: Long = 0,
    @com.google.gson.annotations.SerializedName(value = "name", alternate = ["product_name"])
    val name: String = "",
    @com.google.gson.annotations.SerializedName(value = "sku", alternate = ["product_code"])
    val sku: String = "",
    @com.google.gson.annotations.JsonAdapter(FlexibleCategoryAdapter::class)
    val category: String = "Biskuit",
    val price: Double = 0.0,
    @com.google.gson.annotations.SerializedName(value = "weight_per_unit", alternate = ["weight", "berat", "weight_kg"])
    val weight_per_unit: Double = 0.0,
    val stock: Int = 100,
    val description: String? = null,
    @com.google.gson.annotations.SerializedName(value = "image_url", alternate = ["image"])
    val image_url: String? = null
) : Serializable {
    val effectiveWeightKg: Double
        get() {
            if (weight_per_unit > 0.0) return weight_per_unit
            val c = category.uppercase()
            val n = name.uppercase()
            return when {
                c.contains("COFFEE") || n.contains("KOPI") || n.contains("TORABIKA") || n.contains("TORACAFE") -> 3.0
                c.contains("CEREAL") || n.contains("ENERGEN") -> 3.6
                c.contains("INSTANT") || n.contains("MIE") || n.contains("BAKMI") -> 4.2
                c.contains("HOMECARE") || n.contains("GENTLE") || n.contains("SOKLIN") -> 5.0
                n.contains("ROMA") || n.contains("BISKUIT") || n.contains("MALKIST") -> 6.5
                n.contains("BENG") || n.contains("CHOKI") -> 4.0
                else -> 3.5
            }
        }
}

data class CartItem(
    val product: Product,
    var quantity: Int = 1
) : Serializable {
    val subtotal: Double
        get() = product.price * quantity
}

data class DiscountTier(
    val id: Long = 0,
    val name: String = "",
    val min_amount: Double = 0.0,
    val discount_percent: Double = 0.0,
    val channel: String = "Grosir"
) : Serializable

data class OrderItem(
    val id: Long = 0,
    val order_id: Long = 0,
    val product_id: Long = 0,
    val quantity: Int = 0,
    val price: Double = 0.0,
    val subtotal: Double = 0.0,
    val product: Product? = null
) : Serializable

data class Shipment(
    val id: Long = 0,
    val order_id: Long = 0,
    val courier_id: Long? = null,
    val courier_name: String? = null,
    val courier_phone: String? = null,
    val fleet_plate_number: String? = null,
    val fleet_model: String? = null,
    val service_type: String? = null,
    val tracking_number: String? = null,
    val status: String = "ready", // ready, picked_up, in_transit, delivered, issue
    val weight_kg: Double = 0.0,
    val picked_up_at: String? = null,
    val shipped_at: String? = null,
    val delivered_at: String? = null,
    val pod_photo: String? = null,
    val pod_signature: String? = null,
    val pod_recipient_name: String? = null,
    val pod_notes: String? = null,
    val pod_latitude: Double? = null,
    val pod_longitude: Double? = null,
    val issue_type: String? = null,
    val issue_notes: String? = null,
    val issue_reported_at: String? = null,
    val ai_quality_label: String? = null,
    val ai_quality_confidence: Double? = null
) : Serializable

data class Order(
    val id: Long = 0,
    val calculation_code: String? = null,
    val store_name: String? = null,
    val recipient_name: String? = null,
    val recipient_phone: String? = null,
    val shipping_address: String? = null,
    
    val status: String = "confirmed",
    val payment_status: String = "paid",
    val shipping_status: String? = null,
    val courier: String? = null,
    val tracking_number: String? = null,
    val package_weight: Double = 0.0,
    @com.google.gson.annotations.SerializedName(value = "total_qty", alternate = ["item_count"])
    val total_qty: Int = 0,
    val subtotal: Double = 0.0,
    val tier_discount_percent: Double = 0.0,
    val tier_discount_amount: Double = 0.0,
    val channel_discount_percent: Double = 0.0,
    val channel_discount_amount: Double = 0.0,
    val total: Double = 0.0,
    val notes: String? = null,
    val payment_proof_url: String? = null,
    val created_at: String? = null,
    val shipped_at: String? = null,
    val picked_at: String? = null,
    val packed_at: String? = null,
    val delivered_at: String? = null,
    val items: List<OrderItem>? = null,
    val shipment: Shipment? = null
) : Serializable {
    val hasDeliveryIssue: Boolean
        get() = !shipment?.issue_type.isNullOrEmpty() ||
            !shipment?.issue_notes.isNullOrEmpty() ||
            shipping_status.equals("issue", ignoreCase = true) ||
            shipment?.status.equals("issue", ignoreCase = true)

    val isAssignedToCourier: Boolean
        get() = (shipment?.courier_id ?: 0L) > 0L

    val displayRecipientName: String
        get() {
            val direct = recipient_name?.trim()
            if (!direct.isNullOrEmpty() && !direct.equals("null", ignoreCase = true)) return direct
            val n = notes?.trim().orEmpty()
            if (n.startsWith("Pesanan mobile dari ", ignoreCase = true)) {
                val extracted = n.removePrefix("Pesanan mobile dari ").substringBefore(" (").trim()
                if (extracted.isNotEmpty()) return extracted
            }
            return store_name?.trim()?.takeIf { it.isNotEmpty() } ?: "Penerima Reseller"
        }

    val displayRecipientPhone: String
        get() {
            val p = recipient_phone?.trim()
            return if (!p.isNullOrEmpty() && !p.equals("null", ignoreCase = true)) p else "-"
        }

    val displayShippingAddress: String
        get() {
            val addr = shipping_address?.trim()
            if (!addr.isNullOrEmpty() && !addr.equals("null", ignoreCase = true)) return addr
            val n = notes?.trim().orEmpty()
            if (n.startsWith("Pesanan mobile dari ", ignoreCase = true) && n.contains("(") && n.endsWith(")")) {
                val extracted = n.substringAfterLast("(").removeSuffix(")").trim()
                if (extracted.isNotEmpty()) return extracted
            }
            return "Jl. Merdeka No. 45, Kediri"
        }

    val displayTrackingNumber: String
        get() {
            val t1 = tracking_number?.trim()
            if (!t1.isNullOrEmpty() && !t1.equals("null", ignoreCase = true)) return t1
            val t2 = shipment?.tracking_number?.trim()
            if (!t2.isNullOrEmpty() && !t2.equals("null", ignoreCase = true)) return t2
            return "MYR-BOX-${String.format("%06d", id)}"
        }

    val effectiveShippingStatus: String
        get() {
            val s = (shipping_status ?: "").lowercase()
            val shipSt = shipment?.status?.lowercase().orEmpty()
            val st = status.lowercase()

            if (shipSt in listOf("delivered", "pod") || s in listOf("delivered", "pod") || st == "delivered") {
                return "delivered"
            }
            if (shipSt in listOf("shipped", "in_transit", "picked_up") || s in listOf("shipped", "in_transit", "picked_up") || st in listOf("shipped", "in_transit")) {
                return "shipped"
            }
            if (s in listOf("packed", "ready_to_ship", "ready_to_pick", "ready") || shipSt in listOf("ready", "ready_to_ship", "packed")) {
                return "ready_to_ship"
            }
            if (s == "picking") {
                return "picking"
            }
            if (s in listOf("returned", "issue", "kendala") || shipSt in listOf("returned", "issue", "kendala")) {
                return "issue"
            }
            return "unprocessed"
        }
}

data class CourierSummary(
    val ready_to_deliver: Int = 0,
    val ready_to_pick: Int = 0,
    val in_transit: Int = 0,
    val delivered_today: Int = 0,
    val total_delivered: Int = 0,
    val reported_issues: Int = 0
) : Serializable

data class CourierDashboardResponse(
    val summary: CourierSummary? = null,
    val active_fleet: Fleet? = null,
    val priority_tasks: List<Order>? = null
) : Serializable

data class TaskResponse(
    val data: List<Order>? = null,
    val current_page: Int = 1,
    val last_page: Int = 1,
    val total: Int = 0
) : Serializable

data class CourierReportSummary(
    val total_tasks: Int = 0,
    val delivered_count: Int = 0,
    val in_transit_count: Int = 0,
    val issues_count: Int = 0,
    val total_qty: Int = 0
) : Serializable

data class CourierReportResponse(
    val user: User? = null,
    val fleet: Fleet? = null,
    val summary: CourierReportSummary? = null,
    val tasks: TaskResponse? = null,
    val by_daily: List<ReportDailyItem>? = null,
    val by_products: List<ReportProductItem>? = null,
    val by_customers: List<ReportCustomerItem>? = null
) : Serializable

data class LoginRequest(
    val email: String,
    val password: String
)

data class LoginResponse(
    val message: String? = null,
    val token: String? = null,
    val user: User? = null,
    val reseller: ResellerDto? = null
)

data class PickupRequest(
    val fleet_plate_number: String
)

data class PodRequest(
    val recipient_name: String,
    val pod_photo: String?,
    val pod_signature: String?,
    val notes: String?,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val ai_quality_label: String? = null,
    val ai_quality_confidence: Double? = null
)

data class IssueRequest(
    val issue_type: String,
    val issue_notes: String
)

data class ApiResponse(
    val message: String? = null,
    val order: Order? = null
)

data class IotSensorData(
    val id: String = "IOT-MAYORA-01",
    val plate_number: String = "AG 8924 MYR",
    val temperature_celsius: Double = 18.2, // Cold storage Mayora biscuit/candy
    val humidity_percent: Double = 52.0,
    val door_is_open: Boolean = false,
    val battery_percent: Int = 94,
    val latitude: Double = -7.8166,
    val longitude: Double = 112.0116,
    val timestamp: String = "13:00 WIB",
    val status: String = "OPTIMAL"
) : Serializable

data class UtsFeatureItem(
    val number: Int,
    val name: String,
    val bobot: String,
    val category: String,
    val isPresent: Boolean = true,
    val explanation: String
) : Serializable
