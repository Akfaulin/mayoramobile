package com.example.mayoramobilelanjut.supabase

import android.content.Context
import android.os.Handler
import android.os.Looper
import com.example.mayoramobilelanjut.model.Order
import com.example.mayoramobilelanjut.model.Product
import com.example.mayoramobilelanjut.util.SessionManager
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import okhttp3.*
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.util.UUID

object SupabaseClient {

    private val httpClient = OkHttpClient()
    private val gson = Gson()

    fun getHeaders(session: SessionManager): Headers {
        val apiKey = session.getSupabaseKey()
        return Headers.Builder()
            .add("apikey", apiKey)
            .add("Authorization", "Bearer " + apiKey)
            .add("Content-Type", "application/json")
            .add("Prefer", "return=representation")
            .build()
    }

    /**
     * Test Supabase Connection to REST endpoint
     */
    fun testConnection(
        context: Context,
        onResult: (success: Boolean, message: String) -> Unit
    ) {
        val session = SessionManager(context)
        val supabaseUrl = session.getSupabaseUrl()

        val request = Request.Builder()
            .url(supabaseUrl + "/rest/v1/products?select=*&limit=1")
            .headers(getHeaders(session))
            .get()
            .build()

        httpClient.newCall(request).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                Handler(Looper.getMainLooper()).post {
                    onResult(false, "Gagal terhubung ke Supabase: " + e.localizedMessage)
                }
            }

            override fun onResponse(call: Call, response: Response) {
                val success = response.isSuccessful
                val code = response.code
                Handler(Looper.getMainLooper()).post {
                    if (success) {
                        onResult(true, "Berhasil terhubung ke Supabase Cloud Database Mayora (HTTP " + code + ")!")
                    } else {
                        onResult(false, "Respon Supabase HTTP " + code)
                    }
                }
            }
        })
    }

    /**
     * Fetch products from Supabase table 'products'
     */
    fun fetchProducts(
        context: Context,
        onSuccess: (List<Product>) -> Unit,
        onError: (String) -> Unit
    ) {
        val session = SessionManager(context)
        val supabaseUrl = session.getSupabaseUrl()

        val request = Request.Builder()
            .url(supabaseUrl + "/rest/v1/products?select=*&order=id.asc")
            .headers(getHeaders(session))
            .get()
            .build()

        httpClient.newCall(request).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                Handler(Looper.getMainLooper()).post {
                    onError("Supabase query error: " + e.message)
                }
            }

            override fun onResponse(call: Call, response: Response) {
                val body = response.body?.string()
                if (response.isSuccessful && !body.isNullOrEmpty()) {
                    try {
                        val type = object : TypeToken<List<Product>>() {}.type
                        val list: List<Product> = gson.fromJson(body, type)
                        Handler(Looper.getMainLooper()).post { onSuccess(list) }
                    } catch (e: Exception) {
                        Handler(Looper.getMainLooper()).post { onError("Format JSON Supabase tidak cocok: " + e.message) }
                    }
                } else {
                    Handler(Looper.getMainLooper()).post { onError("Supabase status " + response.code) }
                }
            }
        })
    }

    /**
     * Fetch all orders from Supabase table 'orders'
     */
    fun fetchOrders(
        context: Context,
        onSuccess: (List<Order>) -> Unit,
        onError: (String) -> Unit
    ) {
        val session = SessionManager(context)
        val supabaseUrl = session.getSupabaseUrl()

        val request = Request.Builder()
            .url(supabaseUrl + "/rest/v1/orders?select=*&order=id.desc")
            .headers(getHeaders(session))
            .get()
            .build()

        httpClient.newCall(request).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                Handler(Looper.getMainLooper()).post {
                    onError("Supabase orders error: " + e.message)
                }
            }

            override fun onResponse(call: Call, response: Response) {
                val body = response.body?.string()
                if (response.isSuccessful && !body.isNullOrEmpty()) {
                    try {
                        val type = object : TypeToken<List<Order>>() {}.type
                        val list: List<Order> = gson.fromJson(body, type)
                        Handler(Looper.getMainLooper()).post { onSuccess(list) }
                    } catch (e: Exception) {
                        Handler(Looper.getMainLooper()).post { onError("Format JSON Orders gagal: " + e.message) }
                    }
                } else {
                    Handler(Looper.getMainLooper()).post { onError("Supabase orders HTTP " + response.code) }
                }
            }
        })
    }

    /**
     * Insert order into Supabase table 'orders'
     */
    fun insertOrder(
        context: Context,
        order: Order,
        onSuccess: (Order) -> Unit,
        onError: (String) -> Unit
    ) {
        val session = SessionManager(context)
        val supabaseUrl = session.getSupabaseUrl()

        val payload = mapOf(
            "calculation_code" to (order.calculation_code ?: ("CALC-" + order.id)),
            "tracking_number" to (order.tracking_number ?: ("MYR-BOX-" + order.id)),
            "store_name" to (order.store_name ?: "Toko Berkah Mayora Kediri"),
            "recipient_name" to (order.recipient_name ?: "Mitra Reseller"),
            "shipping_address" to (order.shipping_address ?: "Kediri"),
            "recipient_phone" to (order.recipient_phone ?: "081335974917"),
            "item_count" to order.total_qty,
            "payment_status" to (order.payment_status ?: "unpaid"),
            "shipping_status" to (order.shipping_status ?: "ready"),
            "subtotal" to order.subtotal,
            "tier_discount_percent" to order.tier_discount_percent,
            "tier_discount_amount" to order.tier_discount_amount,
            "channel_discount_percent" to order.channel_discount_percent,
            "channel_discount_amount" to order.channel_discount_amount,
            "total" to order.total
        )

        val json = gson.toJson(payload)
        val body = json.toRequestBody("application/json".toMediaTypeOrNull())

        val request = Request.Builder()
            .url(supabaseUrl + "/rest/v1/orders")
            .headers(getHeaders(session))
            .post(body)
            .build()

        httpClient.newCall(request).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                Handler(Looper.getMainLooper()).post { onError("Supabase error: " + e.message) }
            }

            override fun onResponse(call: Call, response: Response) {
                if (response.isSuccessful) {
                    Handler(Looper.getMainLooper()).post { onSuccess(order) }
                } else {
                    val errBody = response.body?.string() ?: ""
                    Handler(Looper.getMainLooper()).post { onError("Supabase insert HTTP " + response.code + ": " + errBody) }
                }
            }
        })
    }

    /**
     * Update order status / tracking in Supabase
     */
    fun updateOrderStatus(
        context: Context,
        orderId: Long,
        status: String,
        trackingNumber: String? = null,
        onSuccess: () -> Unit = {},
        onError: (String) -> Unit = {}
    ) {
        val session = SessionManager(context)
        val supabaseUrl = session.getSupabaseUrl()

        val payload = mutableMapOf<String, Any>()
        if (status.equals("confirmed", ignoreCase = true) || status.equals("paid", ignoreCase = true)) {
            payload["payment_status"] = "paid"
            payload["shipping_status"] = "packed"
        } else if (status.equals("shipped", ignoreCase = true) || status.equals("in_transit", ignoreCase = true)) {
            payload["shipping_status"] = "shipped"
        } else if (status.equals("delivered", ignoreCase = true)) {
            payload["shipping_status"] = "delivered"
        } else {
            payload["shipping_status"] = status
        }

        if (!trackingNumber.isNullOrEmpty()) {
            payload["tracking_number"] = trackingNumber
        }

        val json = gson.toJson(payload)
        val body = json.toRequestBody("application/json".toMediaTypeOrNull())

        val request = Request.Builder()
            .url(supabaseUrl + "/rest/v1/orders?id=eq." + orderId)
            .headers(getHeaders(session))
            .patch(body)
            .build()

        httpClient.newCall(request).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                Handler(Looper.getMainLooper()).post { onError("Supabase update error: " + e.message) }
            }

            override fun onResponse(call: Call, response: Response) {
                if (response.isSuccessful) {
                    Handler(Looper.getMainLooper()).post { onSuccess() }
                } else {
                    val errBody = response.body?.string() ?: ""
                    Handler(Looper.getMainLooper()).post { onError("Supabase update HTTP " + response.code + ": " + errBody) }
                }
            }
        })
    }

    /**
     * Upload binary image to Supabase Storage bucket
     */
    
    /**
     * Report delivery issue in Supabase
     */
    fun reportOrderIssue(
        context: Context,
        orderId: Long,
        issueType: String,
        notes: String,
        onSuccess: () -> Unit = {},
        onError: (String) -> Unit = {}
    ) {
        val session = SessionManager(context)
        val supabaseUrl = session.getSupabaseUrl()

        val payload = mapOf(
            "shipping_status" to "issue",
            "payment_proof_url" to gson.toJson(mapOf(
                "type" to "ISSUE_PACKET",
                "issue_type" to issueType,
                "issue_notes" to notes
            ))
        )

        val json = gson.toJson(payload)
        val body = json.toRequestBody("application/json".toMediaTypeOrNull())

        val request = Request.Builder()
            .url(supabaseUrl + "/rest/v1/orders?id=eq." + orderId)
            .headers(getHeaders(session))
            .patch(body)
            .build()

        httpClient.newCall(request).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                Handler(Looper.getMainLooper()).post { onError("Supabase issue error: " + e.message) }
            }

            override fun onResponse(call: Call, response: Response) {
                if (response.isSuccessful) {
                    Handler(Looper.getMainLooper()).post { onSuccess() }
                } else {
                    val errBody = response.body?.string() ?: ""
                    Handler(Looper.getMainLooper()).post { onError("Supabase issue HTTP " + response.code + ": " + errBody) }
                }
            }
        })
    }

    fun uploadFileToStorage(
        context: Context,
        fileBytes: ByteArray,
        fileName: String,
        onSuccess: (publicUrl: String) -> Unit,
        onError: (String) -> Unit
    ) {
        val session = SessionManager(context)
        val supabaseUrl = session.getSupabaseUrl()
        val bucket = session.getSupabaseBucket()
        val uniqueName = UUID.randomUUID().toString() + "_" + fileName

        val body = fileBytes.toRequestBody("image/jpeg".toMediaTypeOrNull())

        val request = Request.Builder()
            .url(supabaseUrl + "/storage/v1/object/" + bucket + "/" + uniqueName)
            .addHeader("apikey", session.getSupabaseKey())
            .addHeader("Authorization", "Bearer " + session.getSupabaseKey())
            .addHeader("Content-Type", "image/jpeg")
            .post(body)
            .build()

        httpClient.newCall(request).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                Handler(Looper.getMainLooper()).post { onError("Upload file gagal: " + e.message) }
            }

            override fun onResponse(call: Call, response: Response) {
                if (response.isSuccessful) {
                    val publicUrl = supabaseUrl + "/storage/v1/object/public/" + bucket + "/" + uniqueName
                    Handler(Looper.getMainLooper()).post { onSuccess(publicUrl) }
                } else {
                    val errBody = response.body?.string() ?: ""
                    Handler(Looper.getMainLooper()).post { onError("Upload Supabase HTTP " + response.code + ": " + errBody) }
                }
            }
        })
    }

    /**
     * Update order with POD proof in Supabase table 'orders'
     */
    fun updateOrderPod(
        context: Context,
        orderId: Long,
        recipientName: String,
        proofUrl: String?,
        notes: String? = null,
        onSuccess: () -> Unit = {},
        onError: (String) -> Unit = {}
    ) {
        val session = SessionManager(context)
        val supabaseUrl = session.getSupabaseUrl()

        val payload = mutableMapOf<String, Any>(
            "shipping_status" to "delivered",
            "recipient_name" to recipientName
        )
        if (!proofUrl.isNullOrEmpty()) {
            payload["payment_proof_url"] = proofUrl
        }

        val json = gson.toJson(payload)
        val body = json.toRequestBody("application/json".toMediaTypeOrNull())

        val request = Request.Builder()
            .url(supabaseUrl + "/rest/v1/orders?id=eq." + orderId)
            .headers(getHeaders(session))
            .patch(body)
            .build()

        httpClient.newCall(request).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                Handler(Looper.getMainLooper()).post { onError("Gagal simpan POD ke Supabase: " + e.message) }
            }

            override fun onResponse(call: Call, response: Response) {
                if (response.isSuccessful) {
                    Handler(Looper.getMainLooper()).post { onSuccess() }
                } else {
                    val errBody = response.body?.string() ?: ""
                    Handler(Looper.getMainLooper()).post { onError("Gagal simpan POD HTTP " + response.code + ": " + errBody) }
                }
            }
        })
    }

    /**
     * Update product in Supabase table 'products'
     */
    fun updateProduct(
        context: Context,
        product: Product,
        onSuccess: () -> Unit = {},
        onError: (String) -> Unit = {}
    ) {
        val session = SessionManager(context)
        val supabaseUrl = session.getSupabaseUrl()

        val payload = mapOf(
            "product_name" to product.name,
            "product_code" to product.sku,
            "category" to product.category,
            "price" to product.price,
            "stock" to product.stock
        )

        val json = gson.toJson(payload)
        val body = json.toRequestBody("application/json".toMediaTypeOrNull())

        val request = Request.Builder()
            .url(supabaseUrl + "/rest/v1/products?id=eq." + product.id)
            .headers(getHeaders(session))
            .patch(body)
            .build()

        httpClient.newCall(request).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                Handler(Looper.getMainLooper()).post { onError("Gagal update produk di Supabase: " + e.message) }
            }

            override fun onResponse(call: Call, response: Response) {
                if (response.isSuccessful) {
                    Handler(Looper.getMainLooper()).post { onSuccess() }
                } else {
                    val errBody = response.body?.string() ?: ""
                    Handler(Looper.getMainLooper()).post { onError("Update produk HTTP " + response.code + ": " + errBody) }
                }
            }
        })
    }

    /**
     * Insert new product in Supabase table 'products'
     */
    fun insertProduct(
        context: Context,
        product: Product,
        onSuccess: () -> Unit = {},
        onError: (String) -> Unit = {}
    ) {
        val session = SessionManager(context)
        val supabaseUrl = session.getSupabaseUrl()

        val payload = mapOf(
            "product_name" to product.name,
            "product_code" to product.sku,
            "category" to product.category,
            "price" to product.price,
            "stock" to product.stock,
            "unit" to "Karton"
        )

        val json = gson.toJson(payload)
        val body = json.toRequestBody("application/json".toMediaTypeOrNull())

        val request = Request.Builder()
            .url(supabaseUrl + "/rest/v1/products")
            .headers(getHeaders(session))
            .post(body)
            .build()

        httpClient.newCall(request).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                Handler(Looper.getMainLooper()).post { onError("Gagal tambah produk: " + e.message) }
            }

            override fun onResponse(call: Call, response: Response) {
                if (response.isSuccessful) {
                    Handler(Looper.getMainLooper()).post { onSuccess() }
                } else {
                    val errBody = response.body?.string() ?: ""
                    Handler(Looper.getMainLooper()).post { onError("Tambah produk HTTP " + response.code + ": " + errBody) }
                }
            }
        })
    }

    /**
     * Delete product in Supabase table 'products'
     */
    fun deleteProduct(
        context: Context,
        productId: Long,
        onSuccess: () -> Unit = {},
        onError: (String) -> Unit = {}
    ) {
        val session = SessionManager(context)
        val supabaseUrl = session.getSupabaseUrl()

        val request = Request.Builder()
            .url(supabaseUrl + "/rest/v1/products?id=eq." + productId)
            .headers(getHeaders(session))
            .delete()
            .build()

        httpClient.newCall(request).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                Handler(Looper.getMainLooper()).post { onError("Gagal hapus produk di Supabase: " + e.message) }
            }

            override fun onResponse(call: Call, response: Response) {
                if (response.isSuccessful) {
                    Handler(Looper.getMainLooper()).post { onSuccess() }
                } else {
                    val errBody = response.body?.string() ?: ""
                    Handler(Looper.getMainLooper()).post { onError("Hapus produk HTTP " + response.code + ": " + errBody) }
                }
            }
        })
    }
}
