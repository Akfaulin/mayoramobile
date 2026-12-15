package com.example.mayoramobilelanjut.model

import java.io.Serializable

data class StoreGroup(
    val storeKey: String,
    val storeName: String,
    val shippingAddress: String,
    val recipientName: String,
    val recipientPhone: String,
    val fleetPlate: String,
    val orders: List<Order>
) : Serializable {
    val activeOrders: List<Order>
        get() = orders.filter { it.effectiveShippingStatus != "delivered" }

    val deliveredOrders: List<Order>
        get() = orders.filter { it.effectiveShippingStatus == "delivered" }

    val issueOrders: List<Order>
        get() = orders.filter { it.hasDeliveryIssue }

    val hasActiveOrders: Boolean
        get() = activeOrders.isNotEmpty()

    val isAllDelivered: Boolean
        get() = orders.isNotEmpty() && activeOrders.isEmpty()

    val hasAnyIssue: Boolean
        get() = issueOrders.isNotEmpty()

    val totalQty: Int
        get() = orders.sumOf { o ->
            if (o.total_qty > 0) o.total_qty else (o.items?.sumOf { it.quantity } ?: 1)
        }

    val totalWeight: Double
        get() = orders.sumOf { o ->
            val w = if (o.package_weight > 0) o.package_weight else (o.shipment?.weight_kg ?: 0.0)
            w
        }
}

data class BulkPickupRequest(
    val order_ids: List<Long>,
    val fleet_plate_number: String? = null
)

data class BulkPodRequest(
    val order_ids: List<Long>,
    val recipient_name: String,
    val pod_photo: String?,
    val pod_signature: String?,
    val notes: String?,
    val ai_quality_label: String? = null,
    val ai_quality_confidence: Double? = null
)

data class ReportProductItem(
    val product_id: Long = 0,
    val name: String = "",
    val sku: String = "",
    val total_qty: Int = 0,
    val orders_count: Int = 0,
    val stores: List<String> = emptyList()
) : Serializable

data class ReportCustomerItem(
    val store_name: String = "",
    val customer_name: String = "",
    val address: String = "",
    val phone: String = "",
    val total_orders: Int = 0,
    val total_qty: Int = 0,
    val order_codes: List<String> = emptyList(),
    val products_summary: Map<String, Int> = emptyMap(),
    val status: String = "delivered",
    val delivered_at: String? = null
) : Serializable

data class ReportDailyItem(
    val date: String = "",
    val formatted_date: String = "",
    val day_name: String = "",
    val total_orders: Int = 0,
    val total_qty: Int = 0,
    val total_stores: Int = 0,
    val destinations: List<ReportDestinationItem> = emptyList()
) : Serializable

data class ReportDestinationItem(
    val order_code: String = "",
    val store_name: String = "",
    val customer_name: String = "",
    val address: String = "",
    val phone: String = "",
    val qty: Int = 0,
    val weight_kg: Double = 0.0,
    val status: String = "shipped",
    val delivery_time: String = "",
    val pod_receiver: String? = null,
    val fleet_plate: String? = null
) : Serializable

// ==================== ADMIN & REPORT MODELS ====================

data class AdminOverviewResponse(
    val total_income: Double = 0.0,
    val total_expense: Double = 0.0,
    val net_profit: Double = 0.0,
    val today_income: Double = 0.0,
    val today_orders: Int = 0,
    val pending_fulfillment_count: Int = 0,
    val active_resellers_count: Int = 0,
    val pending_resellers_count: Int = 0,
    val low_stock_count: Int = 0,
    val fleets_count: Int = 0
) : Serializable

data class AdminCourierSummary(
    val total_tasks: Int = 0,
    val delivered_count: Int = 0,
    val in_transit_count: Int = 0,
    val issues_count: Int = 0,
    val total_qty: Int = 0
) : Serializable

data class AdminIssueTask(
    val id: Long = 0,
    val code: String? = null,
    val store_name: String? = null,
    val courier_name: String? = null,
    val fleet_plate_number: String? = null,
    val issue_type: String? = null,
    val issue_notes: String? = null,
    val issue_reported_at: String? = null
) : Serializable

data class AdminCourierReportResponse(
    val summary: AdminCourierSummary? = null,
    val issue_tasks: List<AdminIssueTask>? = null,
    val tasks: TaskResponse? = null
) : Serializable

data class ResellerDto(
    val id: Long = 0,
    val user_id: Long? = null,
    val nama_toko: String = "",
    val nama_pemilik: String? = null,
    val no_wa: String? = null,
    val alamat: String? = null,
    val tier_channel: String? = "grosir",
    val status: String = "pending",
    val user: User? = null
) : Serializable

data class ResellerPaginatedResponse(
    val data: List<ResellerDto>? = null,
    val total: Int = 0
) : Serializable

data class ResellerStatusUpdateRequest(
    val status: String,
    val tier_channel: String? = null
)

data class StoreFleetRequest(
    val plate_number: String,
    val model_name: String,
    val capacity_kg: Int,
    val status: String = "available",
    val notes: String? = null
)

data class StoreCourierRequest(
    val name: String,
    val email: String,
    val password: String
)

// ==================== WAREHOUSE MODELS ====================

data class WarehousePickingCounts(
    val all: Int = 0,
    val pending: Int = 0,
    val packed: Int = 0,
    val delivered: Int = 0
) : Serializable

data class WarehousePickingResponse(
    val orders: TaskResponse? = null,
    val counts: WarehousePickingCounts? = null
) : Serializable

data class PackSelectedRequest(
    val order_ids: List<Long>,
    val courier: String? = null,
    val package_weight: Double? = null,
    val package_dimension: String? = null,
    val notes: String? = null
)

data class WarehouseShippingSummary(
    val ready_to_ship: Int = 0,
    val in_transit: Int = 0,
    val delivered_today: Int = 0,
    val total_delivered: Int = 0,
    val reported_issues: Int = 0
) : Serializable

data class WarehouseShippingResponse(
    val orders: TaskResponse? = null,
    val summary: WarehouseShippingSummary? = null,
    val available_couriers: List<User>? = null,
    val available_fleets: List<Fleet>? = null
) : Serializable

data class AssignSelectedShipmentRequest(
    val order_ids: List<Long>,
    val courier_id: Long,
    val fleet_plate_number: String,
    val service_type: String = "Mobil Box Internal",
    val tracking_number: String? = null,
    val notes: String? = null
)

data class ResolveIssueRequest(
    val action: String = "retry", // "retry" or "cancel"
    val resolution_notes: String? = null
)

data class ProductPaginatedResponse(
    val data: List<Product>? = null,
    val total: Int = 0
) : Serializable

data class StockSummary(
    val total_sku: Int = 0,
    val total_available: Int = 0,
    val low_stock: Int = 0,
    val out_of_stock: Int = 0
) : Serializable

data class WarehouseStockResponse(
    val products: ProductPaginatedResponse? = null,
    val summary: StockSummary? = null
) : Serializable

data class StockAdjustRequest(
    val type: String, // "in", "out", "adjustment"
    val quantity: Int,
    val notes: String? = null
)

// ==================== RESELLER & PAYMENT MODELS ====================

data class CalculationItemInput(
    val product_id: Long,
    val quantity: Int
)

data class CalculationStoreRequest(
    val items: List<CalculationItemInput>,
    val recipient_name: String? = null,
    val recipient_phone: String? = null,
    val shipping_address: String? = null,
    val package_weight: Double? = null,
    val notes: String? = null,
    val channel: String? = null
)

data class PaymentActionResponse(
    val message: String? = null,
    val order: Order? = null,
    val simulation_enabled: Boolean? = null
) : Serializable

// ==================== FINANCE MODELS ====================

data class FinanceSummaryStats(
    val total_income: Double = 0.0,
    val total_expense: Double = 0.0,
    val net_profit: Double = 0.0,
    val pending_invoices_count: Int = 0
) : Serializable

data class ExpenseDto(
    val id: Long = 0,
    val title: String = "",
    val category: String = "",
    val amount: Double = 0.0,
    val expense_date: String? = null,
    val notes: String? = null
) : Serializable

data class FinanceSummaryResponse(
    val summary: FinanceSummaryStats? = null,
    val recent_income: List<Order>? = null,
    val recent_expenses: List<ExpenseDto>? = null
) : Serializable

data class StoreExpenseRequest(
    val title: String,
    val category: String,
    val amount: Double,
    val expense_date: String,
    val notes: String? = null
)
