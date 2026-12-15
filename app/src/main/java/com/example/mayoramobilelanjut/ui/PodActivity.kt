package com.example.mayoramobilelanjut.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.view.View
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.cardview.widget.CardView
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.core.view.updatePadding
import androidx.core.widget.NestedScrollView
import androidx.lifecycle.lifecycleScope
import com.example.mayoramobilelanjut.R
import com.example.mayoramobilelanjut.api.ApiClient
import com.example.mayoramobilelanjut.database.MayoraRepository
import com.example.mayoramobilelanjut.database.MayoraSqliteHelper
import com.example.mayoramobilelanjut.model.ApiResponse
import com.example.mayoramobilelanjut.model.BulkPodRequest
import com.example.mayoramobilelanjut.model.Order
import com.example.mayoramobilelanjut.model.PodRequest
import com.example.mayoramobilelanjut.supabase.SupabaseClient
import com.example.mayoramobilelanjut.util.AudioNotificationHelper
import com.example.mayoramobilelanjut.util.FirebaseManager
import com.example.mayoramobilelanjut.util.FirebaseSimulator
import com.example.mayoramobilelanjut.util.FormatUtils
import com.example.mayoramobilelanjut.util.ImageUtils
import com.example.mayoramobilelanjut.util.IntentDataCache
import com.example.mayoramobilelanjut.util.LocationHelper
import com.example.mayoramobilelanjut.util.TflitePackageClassifier
import com.example.mayoramobilelanjut.view.SignatureView
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import java.io.File

class PodActivity : AppCompatActivity() {

    companion object {
        private const val CAMERA_PERMISSION_CODE = 1001
    }

    private var orders: List<Order> = emptyList()
    private lateinit var dbHelper: MayoraSqliteHelper
    private lateinit var repository: MayoraRepository
    private var tfliteClassifier: TflitePackageClassifier? = null
    private var lastAiResult: TflitePackageClassifier.ClassificationResult? = null

    private lateinit var tvOrderTitle: TextView
    private lateinit var cardSelectedOrdersSummary: CardView
    private lateinit var tvBulkSummaryHeader: TextView
    private lateinit var tvBulkOrdersList: TextView
    private lateinit var cardAiQualityResult: CardView
    private lateinit var tvAiQualityTitle: TextView
    private lateinit var tvAiQualityDetail: TextView

    private lateinit var btnBack: ImageButton
    private lateinit var btnTakePhotoCamera: MaterialButton
    private lateinit var btnChooseGallery: MaterialButton
    private lateinit var btnClearPhoto: MaterialButton
    private lateinit var ivPhotoPreview: ImageView
    private lateinit var layoutPhotoPlaceholder: View
    private lateinit var signatureView: SignatureView
    private lateinit var btnClearSignature: MaterialButton
    private lateinit var btnSubmitPod: MaterialButton
    private lateinit var etRecipientName: TextInputEditText
    private lateinit var etNotes: TextInputEditText
    private lateinit var progressBarPod: ProgressBar
    private lateinit var podScrollView: NestedScrollView

    private var capturedPhotoBitmap: Bitmap? = null
    private var tempCameraFile: File? = null
    private var tempCameraUri: Uri? = null
    private var storeLabel: String = "Toko Reseller"

    private val cameraXLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == RESULT_OK) {
            val path = result.data?.getStringExtra(CameraXPodActivity.EXTRA_CAPTURED_FILE_PATH)
            if (!path.isNullOrEmpty()) {
                val bmp = ImageUtils.decodeAndRotateFile(path, 1080)
                if (bmp != null) {
                    onPhotoCaptured(bmp)
                }
            }
        }
    }

    private val cameraLauncher: ActivityResultLauncher<Uri> = registerForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { isSuccess ->
        if (isSuccess && tempCameraFile != null && tempCameraFile!!.exists()) {
            val bmp = ImageUtils.decodeAndRotateFile(tempCameraFile!!.absolutePath, 1024)
            if (bmp != null) {
                onPhotoCaptured(bmp)
            }
        }
    }

    private val galleryLauncher: ActivityResultLauncher<String> = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            val bmp = ImageUtils.uriToBitmap(this, uri, 1024)
            if (bmp != null) {
                onPhotoCaptured(bmp)
            }
        }
    }

    private fun onPhotoCaptured(bmp: Bitmap) {
        capturedPhotoBitmap = bmp
        ivPhotoPreview.setImageBitmap(capturedPhotoBitmap)
        layoutPhotoPlaceholder.visibility = View.GONE
        btnClearPhoto.visibility = View.VISIBLE
        runTfliteInspection(bmp)
    }

    private fun runTfliteInspection(bmp: Bitmap) {
        cardAiQualityResult.visibility = View.VISIBLE
        cardAiQualityResult.setCardBackgroundColor(Color.parseColor("#EFF6FF"))
        tvAiQualityTitle.setTextColor(Color.parseColor("#1E40AF"))
        tvAiQualityTitle.text = "🤖 Memeriksa kondisi kardus dengan TensorFlow Lite..."
        tvAiQualityDetail.text = "Menjalankan inferensi model on-device package_condition_model.tflite"

        lifecycleScope.launch {
            val res = withContext(Dispatchers.Default) {
                if (tfliteClassifier == null) {
                    tfliteClassifier = TflitePackageClassifier(applicationContext)
                }
                tfliteClassifier!!.classify(bmp)
            }
            lastAiResult = res
            val pct = (res.confidence * 100.0).toInt()
            if (res.isDamaged) {
                cardAiQualityResult.setCardBackgroundColor(Color.parseColor("#FFF1F2"))
                tvAiQualityTitle.setTextColor(Color.parseColor("#BE123C"))
                tvAiQualityDetail.setTextColor(Color.parseColor("#9F1239"))
                tvAiQualityTitle.text = "⚠️ AI TFLite: ${res.label} ($pct%)"
            } else {
                cardAiQualityResult.setCardBackgroundColor(Color.parseColor("#ECFDF5"))
                tvAiQualityTitle.setTextColor(Color.parseColor("#065F46"))
                tvAiQualityDetail.setTextColor(Color.parseColor("#047857"))
                tvAiQualityTitle.text = "🤖 AI TFLite: ${res.label} ($pct%)"
            }
            tvAiQualityDetail.text = "${res.engine}\n${res.featureSummary}"
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_pod)

        dbHelper = MayoraSqliteHelper(this)
        repository = MayoraRepository(this)
        WindowInsetsControllerCompat(window, window.decorView).isAppearanceLightStatusBars = true

        val podRoot: View = findViewById(R.id.podRoot)
        val podHeaderBar: View = findViewById(R.id.podHeaderBar)
        podScrollView = findViewById(R.id.podScrollView)
        val initialTopPadding = podHeaderBar.paddingTop

        var lastImeBottom = 0
        ViewCompat.setOnApplyWindowInsetsListener(podRoot) { _, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            val ime = insets.getInsets(WindowInsetsCompat.Type.ime())

            podHeaderBar.updatePadding(top = systemBars.top + initialTopPadding)
            val bottomPadding = maxOf(systemBars.bottom, ime.bottom)
            podScrollView.updatePadding(bottom = bottomPadding)

            if (ime.bottom > 0 && ime.bottom != lastImeBottom) {
                podScrollView.postDelayed({
                    val focused = currentFocus
                    if (focused != null && (focused == etRecipientName || focused == etNotes)) {
                        scrollToTargetView(focused)
                    } else {
                        scrollToTargetView(etRecipientName)
                    }
                }, 150)
            }
            lastImeBottom = ime.bottom
            insets
        }

        @Suppress("UNCHECKED_CAST")
        val ordersFromIntent = intent.getSerializableExtra("orders") as? ArrayList<Order>
        val singleOrder = intent.getSerializableExtra("order") as? Order

        val rawOrders = when {
            !ordersFromIntent.isNullOrEmpty() -> ordersFromIntent
            singleOrder != null -> listOf(singleOrder)
            else -> emptyList()
        }
        orders = rawOrders.map { o -> IntentDataCache.getOrder(o.id) ?: o }

        if (orders.isEmpty()) {
            Toast.makeText(this, "Data pesanan tidak ditemukan", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        initViews()
        setupEvents()
    }

    private fun scrollToTargetView(target: View) {
        podScrollView.post {
            val top = target.top + (target.parent as? View)?.top.let { it ?: 0 }
            podScrollView.smoothScrollTo(0, (top - 120).coerceAtLeast(0))
        }
    }

    private fun initViews() {
        tvOrderTitle = findViewById(R.id.tvOrderTitle)
        cardSelectedOrdersSummary = findViewById(R.id.cardSelectedOrdersSummary)
        tvBulkSummaryHeader = findViewById(R.id.tvBulkSummaryHeader)
        tvBulkOrdersList = findViewById(R.id.tvBulkOrdersList)
        cardAiQualityResult = findViewById(R.id.cardAiQualityResult)
        tvAiQualityTitle = findViewById(R.id.tvAiQualityTitle)
        tvAiQualityDetail = findViewById(R.id.tvAiQualityDetail)

        btnBack = findViewById(R.id.btnBack)
        btnTakePhotoCamera = findViewById(R.id.btnTakePhotoCamera)
        btnChooseGallery = findViewById(R.id.btnChooseGallery)
        btnClearPhoto = findViewById(R.id.btnClearPhoto)
        ivPhotoPreview = findViewById(R.id.ivPhotoPreview)
        layoutPhotoPlaceholder = findViewById(R.id.layoutPhotoPlaceholder)
        signatureView = findViewById(R.id.signatureView)
        btnClearSignature = findViewById(R.id.btnClearSignature)
        btnSubmitPod = findViewById(R.id.btnSubmitPod)
        etRecipientName = findViewById(R.id.etRecipientName)
        etNotes = findViewById(R.id.etNotes)
        progressBarPod = findViewById(R.id.progressBarPod)

        val firstOrder = orders.first()
        val distinctStores = orders.mapNotNull { it.store_name?.trim()?.takeIf { s -> s.isNotEmpty() } }.distinct()
        storeLabel = intent.getStringExtra("store_name")?.takeIf { it.isNotEmpty() }
            ?: when {
                distinctStores.size == 1 -> distinctStores.first()
                distinctStores.size > 1 -> "${distinctStores.size} Toko (${distinctStores.joinToString(", ")})"
                else -> firstOrder.store_name ?: "Toko Reseller"
            }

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
        val productSummaryLines = productTotals.entries.map { "• ${it.key} (${it.value} Koli)" }
        val orderCodes = orders.joinToString(", ") { "#" + (it.calculation_code ?: it.id.toString()) }

        tvOrderTitle.text = if (distinctStores.size > 1) {
            "${distinctStores.size} Toko · ${orders.size} Pesanan"
        } else {
            "Toko: $storeLabel"
        }

        cardSelectedOrdersSummary.visibility = View.VISIBLE
        tvBulkSummaryHeader.text = "🤝 Bukti Serah Terima Toko: $storeLabel"
        tvBulkOrdersList.text = productSummaryLines.joinToString("\n") + "\n\nPesanan: $orderCodes"

        btnSubmitPod.text = if (distinctStores.size > 1) {
            "Konfirmasi Serah Terima (${distinctStores.size} Toko)"
        } else {
            "Konfirmasi Serah Terima Toko (POD)"
        }

        val defaultRecipient = firstOrder.recipient_name?.takeIf { it.isNotBlank() } ?: storeLabel
        etRecipientName.setText(defaultRecipient)
        etNotes.setText("Serah terima toko $storeLabel (${orders.size} pesanan: $orderCodes)")
    }

    private fun setupEvents() {
        btnBack.setOnClickListener { finish() }
        btnTakePhotoCamera.setOnClickListener { checkCameraPermissionAndOpen() }
        btnChooseGallery.setOnClickListener { galleryLauncher.launch("image/*") }

        btnClearPhoto.setOnClickListener {
            capturedPhotoBitmap = null
            lastAiResult = null
            ivPhotoPreview.setImageDrawable(null)
            layoutPhotoPlaceholder.visibility = View.VISIBLE
            btnClearPhoto.visibility = View.GONE
            cardAiQualityResult.visibility = View.GONE
        }

        btnClearSignature.setOnClickListener { signatureView.clear() }
        btnSubmitPod.setOnClickListener { submitPod() }

        etRecipientName.setOnFocusChangeListener { _, hasFocus ->
            if (hasFocus) podScrollView.postDelayed({ scrollToTargetView(etRecipientName) }, 250)
        }
        etNotes.setOnFocusChangeListener { _, hasFocus ->
            if (hasFocus) podScrollView.postDelayed({ scrollToTargetView(etNotes) }, 250)
        }
    }

    private fun checkCameraPermissionAndOpen() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.CAMERA), CAMERA_PERMISSION_CODE)
        } else {
            openCameraDirectly()
        }
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == CAMERA_PERMISSION_CODE && grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            openCameraDirectly()
        } else if (requestCode == CAMERA_PERMISSION_CODE) {
            Toast.makeText(this, "Izin kamera ditolak, silakan gunakan Galeri.", Toast.LENGTH_LONG).show()
        }
    }

    private fun openCameraDirectly() {
        try {
            // UAS #12: Buka in-app CameraX dengan preview & auto-watermark GPS/Toko/Waktu
            val intent = Intent(this, CameraXPodActivity::class.java).apply {
                putExtra(CameraXPodActivity.EXTRA_STORE_NAME, storeLabel)
            }
            cameraXLauncher.launch(intent)
        } catch (_: Exception) {
            // Fallback ke kamera bawaan jika CameraX tidak tersedia
            try {
                val storageDir = getExternalFilesDir(Environment.DIRECTORY_PICTURES)
                tempCameraFile = File.createTempFile("POD_${System.currentTimeMillis()}_", ".jpg", storageDir)
                tempCameraUri = FileProvider.getUriForFile(
                    this,
                    "$packageName.fileprovider",
                    tempCameraFile!!
                )
                cameraLauncher.launch(tempCameraUri)
            } catch (e: Exception) {
                Toast.makeText(this, "Tidak dapat membuka kamera: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun submitPod() {
        val recipientName = etRecipientName.text?.toString()?.trim().orEmpty()
        val notes = etNotes.text?.toString()?.trim().orEmpty()

        if (recipientName.isEmpty()) {
            etRecipientName.error = "Nama penerima wajib diisi"
            etRecipientName.requestFocus()
            return
        }

        val photoBmp = capturedPhotoBitmap
        if (photoBmp == null) {
            Toast.makeText(this, "Foto bukti serah terima wajib diambil (bisa foto langsung atau galeri)!", Toast.LENGTH_LONG).show()
            return
        }

        if (!signatureView.hasSignature()) {
            Toast.makeText(this, "Tanda tangan penerima pada kotak putih wajib diisi!", Toast.LENGTH_LONG).show()
            return
        }

        btnSubmitPod.isEnabled = false
        progressBarPod.visibility = View.VISIBLE

        val photoBase64 = ImageUtils.bitmapToBase64(photoBmp, 78)
        val signatureBase64 = signatureView.getSignatureBase64()
        val orderIds = orders.map { it.id }
        val aiLabel = lastAiResult?.label ?: "Kemasan Normal"
        val aiConfidence = lastAiResult?.confidence ?: 0.92
        val enrichedNotes = "$notes [AI TFLite: $aiLabel ${(aiConfidence * 100).toInt()}%]"

        // UAS #7: Unggah foto POD ke Supabase Storage terlebih dahulu agar URL gambar publik
        // tersinkronisasi antara Aplikasi Android dan Portal Web Laravel!
        val photoBytes = ImageUtils.bitmapToByteArray(photoBmp, 80)
        if (photoBytes != null) {
            SupabaseClient.uploadFileToStorage(
                this,
                photoBytes,
                "pod_${orderIds.first()}_${System.currentTimeMillis()}.jpg",
                onSuccess = { supabaseImageUrl ->
                    dispatchPodPayload(
                        orderIds = orderIds,
                        recipientName = recipientName,
                        photoPayload = supabaseImageUrl,
                        signatureBase64 = signatureBase64,
                        notes = enrichedNotes,
                        aiLabel = aiLabel,
                        aiConfidence = aiConfidence,
                        supabaseUrl = supabaseImageUrl
                    )
                },
                onError = {
                    // Jika offline / bucket gagal, tetap simpan memakai Base64
                    dispatchPodPayload(
                        orderIds = orderIds,
                        recipientName = recipientName,
                        photoPayload = photoBase64,
                        signatureBase64 = signatureBase64,
                        notes = enrichedNotes,
                        aiLabel = aiLabel,
                        aiConfidence = aiConfidence,
                        supabaseUrl = null
                    )
                }
            )
        } else {
            dispatchPodPayload(
                orderIds = orderIds,
                recipientName = recipientName,
                photoPayload = photoBase64,
                signatureBase64 = signatureBase64,
                notes = enrichedNotes,
                aiLabel = aiLabel,
                aiConfidence = aiConfidence,
                supabaseUrl = null
            )
        }
    }

    private fun dispatchPodPayload(
        orderIds: List<Long>,
        recipientName: String,
        photoPayload: String?,
        signatureBase64: String?,
        notes: String,
        aiLabel: String,
        aiConfidence: Double,
        supabaseUrl: String?
    ) {
        // UAS #10 + #11: Simpan ke SQLite (Coroutine + AES-256) DAN IntentDataCache terlebih dahulu
        // agar PodDetailActivity langsung menampilkan foto & tanda tangan tanpa TransactionTooLargeException
        val nowTs = FormatUtils.getCurrentTimestamp()
        lifecycleScope.launch {
            suspend fun persistLocalPod() {
                for (o in orders) {
                    val updatedShipment = (o.shipment ?: com.example.mayoramobilelanjut.model.Shipment(order_id = o.id)).copy(
                        status = "delivered",
                        pod_recipient_name = recipientName,
                        pod_photo = photoPayload,
                        pod_signature = signatureBase64,
                        pod_notes = notes,
                        delivered_at = nowTs,
                        issue_type = null,
                        issue_notes = null,
                        ai_quality_label = aiLabel,
                        ai_quality_confidence = aiConfidence
                    )
                    val cachedOrder = o.copy(
                        status = "completed",
                        shipping_status = "delivered",
                        delivered_at = nowTs,
                        payment_proof_url = supabaseUrl ?: o.payment_proof_url,
                        shipment = updatedShipment
                    )
                    IntentDataCache.putOrder(cachedOrder)
                    repository.upsertOrderPodFull(o, recipientName, photoPayload, signatureBase64, notes, supabaseUrl)
                    SupabaseClient.updateOrderPod(this@PodActivity, o.id, recipientName, supabaseUrl ?: o.payment_proof_url, notes)
                }
            }

            val api = ApiClient.getService(this@PodActivity)
            if (orderIds.size > 1) {
                val bulkRequest = BulkPodRequest(
                    order_ids = orderIds,
                    recipient_name = recipientName,
                    pod_photo = photoPayload,
                    pod_signature = signatureBase64,
                    notes = notes,
                    ai_quality_label = aiLabel,
                    ai_quality_confidence = aiConfidence
                )
                api.submitBulkPod(bulkRequest).enqueue(object : Callback<ApiResponse> {
                    override fun onResponse(call: Call<ApiResponse>, response: Response<ApiResponse>) {
                        val cloudNote = if (supabaseUrl != null) " (Foto di Supabase Storage)" else ""
                        if (response.isSuccessful) {
                            lifecycleScope.launch {
                                persistLocalPod()
                                onPodSuccess("${orderIds.size} pesanan ($storeLabel) selesai!$cloudNote")
                            }
                        } else {
                            val err = response.errorBody()?.string().orEmpty().take(120)
                            runOnUiThread {
                                btnSubmitPod.isEnabled = true
                                progressBarPod.visibility = View.GONE
                                Toast.makeText(
                                    this@PodActivity,
                                    "Server menolak POD (HTTP ${response.code()}). $err",
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                        }
                    }

                    override fun onFailure(call: Call<ApiResponse>, t: Throwable) {
                        val cloudNote = if (supabaseUrl != null) " (Foto di Supabase Storage)" else " (Offline AES-256)"
                        lifecycleScope.launch {
                            persistLocalPod()
                            onPodSuccess("${orderIds.size} pesanan ($storeLabel) tersimpan lokal!$cloudNote")
                        }
                    }
                })
            } else {
                val gps = LocationHelper.getLastKnownLocation(this@PodActivity)
                val req = PodRequest(
                    recipient_name = recipientName,
                    pod_photo = photoPayload,
                    pod_signature = signatureBase64,
                    notes = notes,
                    latitude = gps.latitude,
                    longitude = gps.longitude,
                    ai_quality_label = aiLabel,
                    ai_quality_confidence = aiConfidence
                )
                api.submitPod(orderIds[0], req).enqueue(object : Callback<ApiResponse> {
                    override fun onResponse(call: Call<ApiResponse>, response: Response<ApiResponse>) {
                        val cloudNote = if (supabaseUrl != null) " (Foto di Supabase Storage)" else ""
                        if (response.isSuccessful) {
                            lifecycleScope.launch {
                                persistLocalPod()
                                onPodSuccess("Serah terima ke $storeLabel berhasil!$cloudNote")
                            }
                        } else {
                            val err = response.errorBody()?.string().orEmpty().take(120)
                            runOnUiThread {
                                btnSubmitPod.isEnabled = true
                                progressBarPod.visibility = View.GONE
                                Toast.makeText(
                                    this@PodActivity,
                                    "Server menolak POD (HTTP ${response.code()}). $err",
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                        }
                    }

                    override fun onFailure(call: Call<ApiResponse>, t: Throwable) {
                        val cloudNote = if (supabaseUrl != null) " (Foto di Supabase Storage)" else " (Offline AES-256)"
                        lifecycleScope.launch {
                            persistLocalPod()
                            onPodSuccess("Serah terima ke $storeLabel tersimpan lokal!$cloudNote")
                        }
                    }
                })
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        tfliteClassifier?.close()
    }

    private fun syncPodToSupabaseAndFinish(recipientName: String, notes: String, photoBmp: Bitmap) {
        val bytes = ImageUtils.bitmapToByteArray(photoBmp, 75)
        if (bytes == null) {
            onPodSuccess("Serah terima toko $storeLabel tersimpan lokal (Offline Mode)!")
            return
        }

        SupabaseClient.uploadFileToStorage(
            this,
            bytes,
            "pod_${orders.first().id}.jpg",
            onSuccess = { publicUrl ->
                for (o in orders) {
                    dbHelper.updateOrderPodFull(o.id, recipientName, null, null, notes, publicUrl)
                    SupabaseClient.updateOrderPod(this, o.id, recipientName, notes, publicUrl)
                }
                onPodSuccess("Bukti POD ($storeLabel) berhasil disimpan ke Cloud Mayora!")
            },
            onError = {
                onPodSuccess("Bukti POD ($storeLabel) berhasil disimpan ke perangkat!")
            }
        )
    }

    private fun onPodSuccess(message: String) {
        runOnUiThread {
            btnSubmitPod.isEnabled = true
            progressBarPod.visibility = View.GONE
            AudioNotificationHelper.playDoubleBeep()
            FirebaseManager.broadcastRealtimeNotification(
                this,
                "admin",
                "POD Terkirim: $storeLabel",
                message
            )
            Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
            setResult(RESULT_OK)
            finish()
        }
    }
}
