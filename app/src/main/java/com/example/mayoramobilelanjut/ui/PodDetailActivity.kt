package com.example.mayoramobilelanjut.ui

import android.content.pm.ActivityInfo
import android.os.Bundle
import android.view.View
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.core.view.updatePadding
import com.example.mayoramobilelanjut.R
import com.example.mayoramobilelanjut.database.MayoraSqliteHelper
import com.example.mayoramobilelanjut.model.Order
import com.example.mayoramobilelanjut.util.ImageUtils
import org.json.JSONObject

class PodDetailActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT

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

        var order = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            intent.getSerializableExtra("order", Order::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getSerializableExtra("order") as? Order
        }
        if (order == null) {
            finish()
            return
        }

        val dbHelper = MayoraSqliteHelper(this)
        // Check if SQLite has fresher proof data
        val localOrder = dbHelper.getOrderById(order.id)
        if (localOrder != null && !localOrder.payment_proof_url.isNullOrEmpty()) {
            order = order.copy(
                payment_proof_url = localOrder.payment_proof_url,
                recipient_name = localOrder.recipient_name ?: order.recipient_name
            )
        }

        val btnBack: ImageButton = findViewById(R.id.btnBackDetail)
        val tvDetailTitle: TextView = findViewById(R.id.tvDetailTitle)
        val tvDetailRecipient: TextView = findViewById(R.id.tvDetailRecipient)
        val tvDetailDeliveredAt: TextView = findViewById(R.id.tvDetailDeliveredAt)
        val tvDetailNotes: TextView = findViewById(R.id.tvDetailNotes)
        val ivDetailPhoto: ImageView = findViewById(R.id.ivDetailPhoto)
        val ivDetailSignature: ImageView = findViewById(R.id.ivDetailSignature)

        btnBack.setOnClickListener { finish() }

        val code = order.calculation_code ?: order.id.toString()
        tvDetailTitle.text = "Bukti POD #$code"

        val shipment = order.shipment
        var recipient = shipment?.pod_recipient_name ?: (order.recipient_name ?: "Penerima Toko")
        var deliveredTime = shipment?.delivered_at ?: (order.delivered_at ?: "Terkonfirmasi Selesai di Sistem Mayora")
        var notes = shipment?.pod_notes ?: (order.notes ?: "Tidak ada catatan khusus. Barang diterima lengkap.")

        var photoLoaded = false
        var sigLoaded = false

        val proofData = order.payment_proof_url
        if (!proofData.isNullOrEmpty()) {
            val trimmed = proofData.trim()
            if (trimmed.startsWith("{") && trimmed.endsWith("}")) {
                try {
                    val jsonObj = JSONObject(trimmed)
                    val jsonRecipient = jsonObj.optString("pod_recipient_name", "")
                    if (jsonRecipient.isNotEmpty()) recipient = jsonRecipient

                    val jsonDelivered = jsonObj.optString("delivered_at", "")
                    if (jsonDelivered.isNotEmpty()) deliveredTime = jsonDelivered

                    val jsonNotes = jsonObj.optString("pod_notes", "")
                    if (jsonNotes.isNotEmpty()) notes = jsonNotes

                    val jsonPhoto = jsonObj.optString("pod_photo", "")
                    if (jsonPhoto.isNotEmpty()) {
                        if (jsonPhoto.startsWith("http")) {
                            loadPhotoFromUrl(jsonPhoto, ivDetailPhoto)
                            photoLoaded = true
                        } else {
                            val bmp = ImageUtils.base64ToBitmap(jsonPhoto)
                            if (bmp != null) {
                                ivDetailPhoto.setImageBitmap(bmp)
                                photoLoaded = true
                            }
                        }
                    }

                    val jsonSig = jsonObj.optString("pod_signature", "")
                    if (jsonSig.isNotEmpty()) {
                        val sigBmp = ImageUtils.base64ToBitmap(jsonSig)
                        if (sigBmp != null) {
                            ivDetailSignature.setImageBitmap(sigBmp)
                            sigLoaded = true
                        }
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            } else if (trimmed.startsWith("http")) {
                loadPhotoFromUrl(trimmed, ivDetailPhoto)
                photoLoaded = true
            } else {
                val bmp = ImageUtils.base64ToBitmap(trimmed)
                if (bmp != null) {
                    ivDetailPhoto.setImageBitmap(bmp)
                    photoLoaded = true
                }
            }
        }

        // Fallbacks from shipment object if available
        if (!photoLoaded && !shipment?.pod_photo.isNullOrEmpty()) {
            val bmp = ImageUtils.base64ToBitmap(shipment?.pod_photo)
            if (bmp != null) {
                ivDetailPhoto.setImageBitmap(bmp)
            }
        }
        if (!sigLoaded && !shipment?.pod_signature.isNullOrEmpty()) {
            val sigBmp = ImageUtils.base64ToBitmap(shipment?.pod_signature)
            if (sigBmp != null) {
                ivDetailSignature.setImageBitmap(sigBmp)
            }
        }

        tvDetailRecipient.text = recipient
        tvDetailDeliveredAt.text = deliveredTime
        tvDetailNotes.text = notes
    }

    private fun loadPhotoFromUrl(url: String, imageView: ImageView) {
        val client = okhttp3.OkHttpClient()
        val request = okhttp3.Request.Builder().url(url).build()
        client.newCall(request).enqueue(object : okhttp3.Callback {
            override fun onFailure(call: okhttp3.Call, e: java.io.IOException) {}
            override fun onResponse(call: okhttp3.Call, response: okhttp3.Response) {
                response.body?.byteStream()?.use { stream ->
                    val bmp = android.graphics.BitmapFactory.decodeStream(stream)
                    if (bmp != null) {
                        runOnUiThread {
                            imageView.setImageBitmap(bmp)
                        }
                    }
                }
            }
        })
    }
}
