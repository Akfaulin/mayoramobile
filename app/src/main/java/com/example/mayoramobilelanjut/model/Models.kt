package com.example.mayoramobilelanjut.model

import java.io.Serializable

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
    val category: String = "Biskuit",
    val price: Double = 0.0,
    val weight_per_unit: Double = 0.0,
    val stock: Int = 100,
    val description: String? = null,
    val image_url: String? = null
) : Serializable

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
    val issue_reported_at: String? = null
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
    val shipping_status: String? = "ready",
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
    val delivered_at: String? = null,
    val items: List<OrderItem>? = null,
    val shipment: Shipment? = null
) : Serializable {
    val effectiveShippingStatus: String
        get() {
            val shipSt = shipment?.status?.lowercase()
            if (!shipSt.isNullOrEmpty()) {
                when (shipSt) {
                    "in_transit", "picked_up", "shipped" -> return "shipped"
                    "delivered", "pod" -> return "delivered"
                    "issue", "kendala" -> return "issue"
                    "ready", "ready_to_ship", "packed" -> return "ready"
                }
            }
            val s = (shipping_status ?: "").lowercase()
            return when (s) {
                "shipped", "in_transit", "picked_up" -> "shipped"
                "delivered", "pod" -> "delivered"
                "returned", "issue", "kendala" -> "issue"
                "ready", "ready_to_ship", "packed", "picking", "unprocessed" -> "ready"
                else -> {
                    val st = status.lowercase()
                    if (st == "shipped" || st == "in_transit") "shipped"
                    else if (st == "delivered") "delivered"
                    else "ready"
                }
            }
        }
}

data class CourierSummary(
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
    val tasks: TaskResponse? = null
) : Serializable

data class LoginRequest(
    val email: String,
    val password: String
)

data class LoginResponse(
    val message: String? = null,
    val token: String? = null,
    val user: User? = null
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
    val longitude: Double? = null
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
