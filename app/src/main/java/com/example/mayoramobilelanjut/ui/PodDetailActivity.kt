package com.example.mayoramobilelanjut.ui

import android.os.Bundle
import android.view.View
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.core.view.updatePadding
import androidx.lifecycle.lifecycleScope
import com.example.mayoramobilelanjut.R
import com.example.mayoramobilelanjut.api.ApiClient
import com.example.mayoramobilelanjut.database.MayoraRepository
import com.example.mayoramobilelanjut.model.Order
import com.example.mayoramobilelanjut.util.ImageUtils
import com.example.mayoramobilelanjut.util.IntentDataCache
import com.example.mayoramobilelanjut.util.SessionManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class PodDetailActivity : AppCompatActivity() {

    private val httpClient = OkHttpClient()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_pod_detail)

        WindowInsetsControllerCompat(window, window.decorView).isAppearanceLightStatusBars = true

        val detailRoot: View = findViewById(R.id.detailRoot)
        val detailHeaderBar: View = findViewById(R.id.detailHeaderBar)
        val detailScrollView: View = findViewById(R.id.detailScrollView)
        val initialTopPadding = detailHeaderBar.paddingTop

        ViewCompat.setOnApplyWindowInsetsListener(detailRoot) { _, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            detailHeaderBar.updatePadding(top = systemBars.top + initialTopPadding)
            detailScrollView.updatePadding(bottom = systemBars.bottom)
            insets
        }

        val btnBack: ImageButton = findViewById(R.id.btnBackDetail)
        val tvDetailTitle: TextView = findViewById(R.id.tvDetailTitle)
        val tvDetailRecipient: TextView = findViewById(R.id.tvDetailRecipient)
        val tvDetailDeliveredAt: TextView = findViewById(R.id.tvDetailDeliveredAt)
        val tvDetailNotes: TextView = findViewById(R.id.tvDetailNotes)
        val tvDetailStoreItems: TextView = findViewById(R.id.tvDetailStoreItems)
        val ivDetailPhoto: ImageView = findViewById(R.id.ivDetailPhoto)
        val ivDetailSignature: ImageView = findViewById(R.id.ivDetailSignature)

        btnBack.setOnClickListener { finish() }

        val repository = MayoraRepository(this)
        val sessionManager = SessionManager(this)

        @Suppress("UNCHECKED_CAST")
        val ordersFromIntent = try {
            intent.getSerializableExtra("orders") as? ArrayList<Order>
        } catch (_: Exception) {
            null
        }
        val singleOrder = try {
            intent.getSerializableExtra("order") as? Order
        } catch (_: Exception) {
            null
        }
        val orderIdExtra = intent.getLongExtra("order_id", -1L)
        val orderIdsExtra = intent.getLongArrayExtra("order_ids")?.toList() ?: emptyList()

        lifecycleScope.launch {
            val baseOrders: List<Order> = when {
                !ordersFromIntent.isNullOrEmpty() -> ordersFromIntent
                singleOrder != null -> listOf(singleOrder)
                orderIdsExtra.isNotEmpty() -> orderIdsExtra.mapNotNull { id ->
                    IntentDataCache.getOrder(id) ?: repository.getOrderById(id)
                }
                orderIdExtra > 0 -> listOfNotNull(
                    IntentDataCache.getOrder(orderIdExtra) ?: repository.getOrderById(orderIdExtra)
                )
                else -> emptyList()
            }

            if (baseOrders.isEmpty()) {
                Toast.makeText(this@PodDetailActivity, "Data bukti POD tidak ditemukan.", Toast.LENGTH_SHORT).show()
                finish()
                return@launch
            }

            // Gabungkan metadata dari Intent dengan blob foto/tanda tangan terbaru di IntentDataCache & SQLite
            val resolvedOrders = baseOrders.map { o ->
                val cached = IntentDataCache.getOrder(o.id)
                val localDb = repository.getOrderById(o.id)
                mergeBestOrderData(o, cached, localDb)
            }

            bindOrdersToUi(
                orders = resolvedOrders,
                storeNameExtra = intent.getStringExtra("store_name"),
                sessionManager = sessionManager,
                tvDetailTitle = tvDetailTitle,
                tvDetailRecipient = tvDetailRecipient,
                tvDetailDeliveredAt = tvDetailDeliveredAt,
                tvDetailNotes = tvDetailNotes,
                tvDetailStoreItems = tvDetailStoreItems,
                ivDetailPhoto = ivDetailPhoto,
                ivDetailSignature = ivDetailSignature
            )

            // Jika foto/TTD masih kosong (misal dari list API yang tidak membawa detail shipment lengkap),
            // ambil detail task langsung dari Laravel API
            val primary = resolvedOrders.first()
            val hasPhoto = !primary.shipment?.pod_photo.isNullOrEmpty()
            val hasSig = !primary.shipment?.pod_signature.isNullOrEmpty()
            if (!hasPhoto || !hasSig) {
                fetchRemoteTaskDetail(
                    primary.id,
                    resolvedOrders,
                    intent.getStringExtra("store_name"),
                    sessionManager,
                    tvDetailTitle,
                    tvDetailRecipient,
                    tvDetailDeliveredAt,
                    tvDetailNotes,
                    tvDetailStoreItems,
                    ivDetailPhoto,
                    ivDetailSignature
                )
            }
        }
    }

    private fun mergeBestOrderData(intentOrder: Order, cached: Order?, localDb: Order?): Order {
        val baseShip = intentOrder.shipment ?: cached?.shipment ?: localDb?.shipment
        val bestPhoto = intentOrder.shipment?.pod_photo?.takeIf { it.isNotBlank() }
            ?: cached?.shipment?.pod_photo?.takeIf { it.isNotBlank() }
            ?: localDb?.shipment?.pod_photo?.takeIf { it.isNotBlank() }
            ?: intentOrder.payment_proof_url?.takeIf { it.startsWith("http") }
            ?: cached?.payment_proof_url?.takeIf { it.startsWith("http") }
            ?: localDb?.payment_proof_url?.takeIf { it.startsWith("http") }

        val bestSig = intentOrder.shipment?.pod_signature?.takeIf { it.isNotBlank() }
            ?: cached?.shipment?.pod_signature?.takeIf { it.isNotBlank() }
            ?: localDb?.shipment?.pod_signature?.takeIf { it.isNotBlank() }

        val bestRecipient = intentOrder.shipment?.pod_recipient_name?.takeIf { it.isNotBlank() }
            ?: cached?.shipment?.pod_recipient_name?.takeIf { it.isNotBlank() }
            ?: localDb?.shipment?.pod_recipient_name?.takeIf { it.isNotBlank() }
            ?: intentOrder.recipient_name

        val bestNotes = intentOrder.shipment?.pod_notes?.takeIf { it.isNotBlank() }
            ?: cached?.shipment?.pod_notes?.takeIf { it.isNotBlank() }
            ?: localDb?.shipment?.pod_notes?.takeIf { it.isNotBlank() }

        val bestDeliveredAt = intentOrder.shipment?.delivered_at?.takeIf { it.isNotBlank() }
            ?: cached?.shipment?.delivered_at?.takeIf { it.isNotBlank() }
            ?: localDb?.shipment?.delivered_at?.takeIf { it.isNotBlank() }
            ?: intentOrder.delivered_at
            ?: cached?.delivered_at
            ?: localDb?.delivered_at

        val bestAiLabel = intentOrder.shipment?.ai_quality_label?.takeIf { it.isNotBlank() }
            ?: cached?.shipment?.ai_quality_label?.takeIf { it.isNotBlank() }
        val bestAiConf = intentOrder.shipment?.ai_quality_confidence
            ?: cached?.shipment?.ai_quality_confidence

        val mergedShipment = (baseShip ?: com.example.mayoramobilelanjut.model.Shipment(order_id = intentOrder.id)).copy(
            pod_photo = bestPhoto,
            pod_signature = bestSig,
            pod_recipient_name = bestRecipient,
            pod_notes = bestNotes,
            delivered_at = bestDeliveredAt,
            ai_quality_label = bestAiLabel,
            ai_quality_confidence = bestAiConf
        )
        return intentOrder.copy(
            delivered_at = bestDeliveredAt,
            shipment = mergedShipment
        )
    }

    private fun bindOrdersToUi(
        orders: List<Order>,
        storeNameExtra: String?,
        sessionManager: SessionManager,
        tvDetailTitle: TextView,
        tvDetailRecipient: TextView,
        tvDetailDeliveredAt: TextView,
        tvDetailNotes: TextView,
        tvDetailStoreItems: TextView,
        ivDetailPhoto: ImageView,
        ivDetailSignature: ImageView
    ) {
        val firstOrder = orders.first()
        val storeName = storeNameExtra?.takeIf { it.isNotEmpty() }
            ?: (firstOrder.store_name ?: "Toko Reseller")
        tvDetailTitle.text = "Bukti POD · $storeName"

        val productTotals = linkedMapOf<String, Int>()
        for (o in orders) {
            val items = o.items
            if (!items.isNullOrEmpty()) {
                for (item in items) {
                    val pName = item.product?.name ?: "Produk Mayora"
                    productTotals[pName] = (productTotals[pName] ?: 0) + item.quantity
                }
            } else {
                val qty = if (o.total_qty > 0) o.total_qty else 1
                val code = o.calculation_code ?: "ORD-${o.id}"
                productTotals["Paket #$code"] = (productTotals["Paket #$code"] ?: 0) + qty
            }
        }
        val orderCodes = orders.joinToString(", ") { "#" + (it.calculation_code ?: it.id.toString()) }
        val itemLines = productTotals.entries.joinToString("\n") { "• ${it.key} (${it.value} Koli)" }
        tvDetailStoreItems.text = "$itemLines\nPesanan (${orders.size}): $orderCodes"

        val podOrder = orders.firstOrNull {
            !it.shipment?.pod_photo.isNullOrEmpty() || !it.shipment?.pod_signature.isNullOrEmpty()
        } ?: firstOrder

        val shipment = podOrder.shipment
        val recipient = shipment?.pod_recipient_name ?: podOrder.recipient_name ?: storeName
        tvDetailRecipient.text = "$recipient ($storeName)"
        tvDetailDeliveredAt.text = shipment?.delivered_at ?: podOrder.delivered_at ?: "Terkonfirmasi Selesai"

        val baseNotes = shipment?.pod_notes ?: "Diterima lengkap dalam kondisi baik."
        val aiTag = if (!shipment?.ai_quality_label.isNullOrEmpty() && !baseNotes.contains("AI TFLite")) {
            val pct = ((shipment?.ai_quality_confidence ?: 0.0) * 100).toInt()
            "\n🤖 AI TFLite: ${shipment?.ai_quality_label} (${pct}%)"
        } else ""
        tvDetailNotes.text = baseNotes + aiTag

        val photoData = shipment?.pod_photo
        val sigData = shipment?.pod_signature

        if (!photoData.isNullOrBlank()) {
            loadPhotoAsync(photoData, sessionManager, ivDetailPhoto)
        }
        if (!sigData.isNullOrBlank()) {
            loadSignatureAsync(sigData, sessionManager, ivDetailSignature)
        }
    }

    private fun loadPhotoAsync(photoData: String, sessionManager: SessionManager, target: ImageView) {
        lifecycleScope.launch {
            val bmp = withContext(Dispatchers.IO) {
                try {
                    if (photoData.startsWith("http", ignoreCase = true)) {
                        downloadSampledBitmap(photoData, 1024)
                    } else if (!photoData.startsWith("data:", ignoreCase = true) &&
                        (photoData.contains("/") || photoData.endsWith(".jpg", true) || photoData.endsWith(".png", true)) &&
                        photoData.length < 300
                    ) {
                        val rel = photoData.trimStart('/')
                        val url = if (rel.startsWith("storage/")) {
                            "${sessionManager.getWebPortalUrl()}/$rel"
                        } else {
                            "${sessionManager.getWebPortalUrl()}/storage/$rel"
                        }
                        downloadSampledBitmap(url, 1024)
                    } else {
                        ImageUtils.base64ToSampledBitmap(photoData, 1024)
                    }
                } catch (_: Throwable) {
                    null
                }
            }
            if (bmp != null && !isFinishing && !isDestroyed) {
                target.setImageBitmap(bmp)
            }
        }
    }

    private fun loadSignatureAsync(sigData: String, sessionManager: SessionManager, target: ImageView) {
        lifecycleScope.launch {
            val bmp = withContext(Dispatchers.IO) {
                try {
                    if (sigData.startsWith("http", ignoreCase = true)) {
                        downloadSampledBitmap(sigData, 800)
                    } else if (!sigData.startsWith("data:", ignoreCase = true) &&
                        (sigData.contains("/") || sigData.endsWith(".png", true)) &&
                        sigData.length < 300
                    ) {
                        val rel = sigData.trimStart('/')
                        val url = if (rel.startsWith("storage/")) {
                            "${sessionManager.getWebPortalUrl()}/$rel"
                        } else {
                            "${sessionManager.getWebPortalUrl()}/storage/$rel"
                        }
                        downloadSampledBitmap(url, 800)
                    } else {
                        ImageUtils.base64ToSampledBitmap(sigData, 800)
                    }
                } catch (_: Throwable) {
                    null
                }
            }
            if (bmp != null && !isFinishing && !isDestroyed) {
                target.setImageBitmap(bmp)
            }
        }
    }

    private fun downloadSampledBitmap(url: String, maxDim: Int) = try {
        val req = Request.Builder().url(url).get().build()
        httpClient.newCall(req).execute().use { resp ->
            val bytes = resp.body?.bytes()
            if (resp.isSuccessful && bytes != null && bytes.isNotEmpty()) {
                ImageUtils.decodeSampledByteArray(bytes, maxDim)
            } else {
                null
            }
        }
    } catch (_: Throwable) {
        null
    }

    private fun fetchRemoteTaskDetail(
        orderId: Long,
        currentOrders: List<Order>,
        storeNameExtra: String?,
        sessionManager: SessionManager,
        tvDetailTitle: TextView,
        tvDetailRecipient: TextView,
        tvDetailDeliveredAt: TextView,
        tvDetailNotes: TextView,
        tvDetailStoreItems: TextView,
        ivDetailPhoto: ImageView,
        ivDetailSignature: ImageView
    ) {
        ApiClient.getService(this).getTaskDetail(orderId).enqueue(object : Callback<Order> {
            override fun onResponse(call: Call<Order>, response: Response<Order>) {
                val remote = response.body() ?: return
                if (!response.isSuccessful || isFinishing || isDestroyed) return
                IntentDataCache.putOrder(remote)
                val updatedList = currentOrders.map { if (it.id == remote.id) mergeBestOrderData(remote, it, null) else it }
                bindOrdersToUi(
                    orders = updatedList,
                    storeNameExtra = storeNameExtra,
                    sessionManager = sessionManager,
                    tvDetailTitle = tvDetailTitle,
                    tvDetailRecipient = tvDetailRecipient,
                    tvDetailDeliveredAt = tvDetailDeliveredAt,
                    tvDetailNotes = tvDetailNotes,
                    tvDetailStoreItems = tvDetailStoreItems,
                    ivDetailPhoto = ivDetailPhoto,
                    ivDetailSignature = ivDetailSignature
                )
            }

            override fun onFailure(call: Call<Order>, t: Throwable) {}
        })
    }
}
