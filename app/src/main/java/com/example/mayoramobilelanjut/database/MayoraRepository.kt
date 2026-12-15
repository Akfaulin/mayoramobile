package com.example.mayoramobilelanjut.database

import android.content.Context
import com.example.mayoramobilelanjut.model.ExpenseDto
import com.example.mayoramobilelanjut.model.Order
import com.example.mayoramobilelanjut.model.Product
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Repository berbasis Kotlin Coroutines (Dispatchers.IO) untuk seluruh operasi
 * CRUD database (SELECT, INSERT, UPDATE, DELETE) agar UI Thread tidak terblokir.
 */
class MayoraRepository(context: Context) {

    private val dbHelper = MayoraSqliteHelper(context.applicationContext)

    // ==================== SELECT ====================
    suspend fun getAllOrders(): List<Order> = withContext(Dispatchers.IO) {
        dbHelper.getAllOrders()
    }

    suspend fun getOrderById(orderId: Long): Order? = withContext(Dispatchers.IO) {
        dbHelper.getOrderById(orderId)
    }

    suspend fun getAllProducts(): List<Product> = withContext(Dispatchers.IO) {
        dbHelper.getAllProducts()
    }

    suspend fun getAllExpenses(): List<ExpenseDto> = withContext(Dispatchers.IO) {
        dbHelper.getAllExpenses()
    }

    suspend fun getRawEncryptedOrderSamples(): List<MayoraSqliteHelper.EncryptedOrderAudit> = withContext(Dispatchers.IO) {
        dbHelper.getRawEncryptedOrderSamples()
    }

    // ==================== INSERT ====================
    suspend fun insertOrder(order: Order): Long = withContext(Dispatchers.IO) {
        dbHelper.insertOrder(order)
    }

    suspend fun insertProduct(product: Product): Long = withContext(Dispatchers.IO) {
        dbHelper.insertProduct(product)
    }

    suspend fun insertExpense(expense: ExpenseDto): Long = withContext(Dispatchers.IO) {
        dbHelper.insertExpense(expense)
    }

    // ==================== UPDATE ====================
    suspend fun updateProduct(product: Product): Int = withContext(Dispatchers.IO) {
        dbHelper.updateProduct(product)
    }

    suspend fun adjustProductStock(productId: Long, delta: Int): Int = withContext(Dispatchers.IO) {
        dbHelper.adjustProductStock(productId, delta)
    }

    suspend fun updateOrderStatus(orderId: Long, status: String): Int = withContext(Dispatchers.IO) {
        dbHelper.updateOrderStatus(orderId, status)
    }

    suspend fun updateOrderPaymentStatus(orderId: Long, paymentStatus: String, status: String = "confirmed"): Int =
        withContext(Dispatchers.IO) {
            dbHelper.updateOrderPaymentStatus(orderId, paymentStatus, status)
        }

    suspend fun updateOrderShipment(
        orderId: Long,
        trackingNumber: String,
        status: String,
        courierName: String? = null,
        fleetPlate: String? = null
    ): Int = withContext(Dispatchers.IO) {
        dbHelper.updateOrderShipment(orderId, trackingNumber, status, courierName, fleetPlate)
    }

    suspend fun updateOrderPodFull(
        orderId: Long,
        recipientName: String,
        photoBase64: String?,
        signatureBase64: String?,
        notes: String?,
        proofUrl: String? = null
    ): Int = withContext(Dispatchers.IO) {
        dbHelper.updateOrderPodFull(orderId, recipientName, photoBase64, signatureBase64, notes, proofUrl)
    }

    suspend fun upsertOrderPodFull(
        order: Order,
        recipientName: String,
        photoBase64: String?,
        signatureBase64: String?,
        notes: String?,
        proofUrl: String? = null
    ): Int = withContext(Dispatchers.IO) {
        dbHelper.upsertOrderPodFull(order, recipientName, photoBase64, signatureBase64, notes, proofUrl)
    }

    suspend fun reportOrderIssue(orderId: Long, issueType: String, issueNotes: String): Int =
        withContext(Dispatchers.IO) {
            dbHelper.reportOrderIssue(orderId, issueType, issueNotes)
        }

    suspend fun resolveOrderIssue(orderId: Long): Int = withContext(Dispatchers.IO) {
        dbHelper.resolveOrderIssue(orderId)
    }

    // ==================== DELETE ====================
    suspend fun deleteOrder(orderId: Long): Int = withContext(Dispatchers.IO) {
        dbHelper.deleteOrder(orderId)
    }

    suspend fun deleteProduct(productId: Long): Int = withContext(Dispatchers.IO) {
        dbHelper.deleteProduct(productId)
    }

    suspend fun deleteExpense(expenseId: Long): Int = withContext(Dispatchers.IO) {
        dbHelper.deleteExpense(expenseId)
    }
}
