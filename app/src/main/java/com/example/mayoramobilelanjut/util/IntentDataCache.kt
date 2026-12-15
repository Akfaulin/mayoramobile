package com.example.mayoramobilelanjut.util

import com.example.mayoramobilelanjut.model.Order
import com.example.mayoramobilelanjut.model.StoreGroup
import java.util.concurrent.ConcurrentHashMap

/**
 * Cache in-memory agar Intent Android tidak pernah membawa payload Base64 foto/tanda tangan
 * melebihi batas Binder 1MB (mencegah TransactionTooLargeException / Force Close saat buka POD).
 */
object IntentDataCache {

    private val orderCache = ConcurrentHashMap<Long, Order>()

    fun putOrder(order: Order) {
        orderCache[order.id] = order
    }

    fun putOrders(orders: List<Order>) {
        for (o in orders) {
            orderCache[o.id] = o
        }
    }

    fun getOrder(orderId: Long): Order? = orderCache[orderId]

    fun getOrders(orderIds: List<Long>): List<Order> {
        return orderIds.mapNotNull { orderCache[it] }
    }

    private fun isLargeInlinePayload(value: String?): Boolean {
        if (value.isNullOrEmpty()) return false
        return value.length > 512 && !value.startsWith("http", ignoreCase = true)
    }

    fun stripForIntent(order: Order): Order {
        putOrder(order)
        val cleanedShipment = order.shipment?.let { s ->
            s.copy(
                pod_photo = if (isLargeInlinePayload(s.pod_photo)) null else s.pod_photo,
                pod_signature = if (isLargeInlinePayload(s.pod_signature)) null else s.pod_signature
            )
        }
        return order.copy(
            payment_proof_url = if (isLargeInlinePayload(order.payment_proof_url)) null else order.payment_proof_url,
            shipment = cleanedShipment
        )
    }

    fun stripOrdersForIntent(orders: List<Order>): ArrayList<Order> {
        putOrders(orders)
        return ArrayList(orders.map { stripForIntent(it) })
    }

    fun stripStoreGroupForIntent(group: StoreGroup): StoreGroup {
        putOrders(group.orders)
        return group.copy(orders = group.orders.map { stripForIntent(it) })
    }
}
