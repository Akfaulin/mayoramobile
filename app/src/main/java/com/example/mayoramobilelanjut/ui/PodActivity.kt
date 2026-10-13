package com.example.mayoramobilelanjut.ui

import android.Manifest
import android.content.Context
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.view.View
import android.widget.*
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.core.widget.NestedScrollView
import com.example.mayoramobilelanjut.R
import com.example.mayoramobilelanjut.database.MayoraSqliteHelper
import com.example.mayoramobilelanjut.model.Order
import com.example.mayoramobilelanjut.supabase.SupabaseClient
import com.example.mayoramobilelanjut.util.*
import com.example.mayoramobilelanjut.view.SignatureView
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class PodActivity : AppCompatActivity() {

    companion object {
        private const val CAMERA_PERMISSION_CODE = 1001
        private const val PREF_POD = "pod_temp_pref"
    }

    private var order: Order? = null
    private lateinit var tvOrderTitle: TextView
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
    private var tempCameraUri: Uri? = null

    private fun getActivePhotoFile(): File {
        val curOrder = order
        val id = curOrder?.id ?: 0L
        return File(cacheDir, "pod_photo_$id.jpg")
    }

    private fun getTempCameraFile(): File {
        val curOrder = order
        val id = curOrder?.id ?: 0L
        val dir = getExternalFilesDir(Environment.DIRECTORY_PICTURES) ?: cacheDir
        return File(dir, "camera_capture_$id.jpg")
    }

    private fun displayPhoto(bitmap: Bitmap) {
        capturedPhotoBitmap = bitmap
        ivPhotoPreview.setImageBitmap(bitmap)
        layoutPhotoPlaceholder.visibility = View.GONE
        btnClearPhoto.visibility = View.VISIBLE
    }

    private fun savePhotoToFile(bitmap: Bitmap) {
        try {
            val file = getActivePhotoFile()
            file.outputStream().use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 85, out)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun checkAndRestorePhoto() {
        val file = getActivePhotoFile()
        if (file.exists() && file.length() > 0) {
            try {
                val bmp = BitmapFactory.decodeFile(file.absolutePath)
                if (bmp != null) {
                    displayPhoto(bmp)
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    private fun saveCachedSignature(base64: String?) {
        val orderId = order?.id ?: 0L
        val sp = getSharedPreferences(PREF_POD, Context.MODE_PRIVATE)
        sp.edit().putString("sig_$orderId", base64).apply()
    }

    private fun restoreCachedSignature() {
        if (signatureView.hasSignature()) return
        val orderId = order?.id ?: 0L
        val sp = getSharedPreferences(PREF_POD, Context.MODE_PRIVATE)
        val savedSig = sp.getString("sig_$orderId", null)
        if (!savedSig.isNullOrEmpty()) {
            signatureView.setSignatureBase64(savedSig)
        }
    }

    private fun clearCachedData() {
        try {
            val photoFile = getActivePhotoFile()
            if (photoFile.exists()) photoFile.delete()
            val camFile = getTempCameraFile()
            if (camFile.exists()) camFile.delete()
            val orderId = order?.id ?: 0L
            val sp = getSharedPreferences(PREF_POD, Context.MODE_PRIVATE)
            sp.edit().remove("sig_$orderId").apply()
        } catch (_: Exception) {}
    }

    // Item 20: Camera Direct Capture
    private val cameraLauncher: ActivityResultLauncher<Uri> = registerForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { isSuccess ->
        val camFile = getTempCameraFile()
        if (isSuccess && camFile.exists() && camFile.length() > 0) {
            val bmp = ImageUtils.decodeAndRotateFile(camFile.absolutePath, 800)
            if (bmp != null) {
                val scaled = ImageUtils.scaleBitmap(bmp, 640) ?: bmp
                savePhotoToFile(scaled)
                displayPhoto(scaled)
            }
        } else {
            checkAndRestorePhoto()
        }
    }

    // Item 26: Gallery Selection
    private val galleryLauncher: ActivityResultLauncher<String> = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        uri?.let {
            val bmp = ImageUtils.uriToBitmap(this, it, 800)
            if (bmp != null) {
                val scaled = ImageUtils.scaleBitmap(bmp, 640) ?: bmp
                savePhotoToFile(scaled)
                displayPhoto(scaled)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT

        setContentView(R.layout.activity_pod)

        order = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            intent.getSerializableExtra("order", Order::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getSerializableExtra("order") as? Order
        }
        if (order == null) {
            Toast.makeText(this, "Data pesanan tidak ditemukan", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        bindViews()
        setupEvents()

        // Check and restore photo if already cached on disk
        checkAndRestorePhoto()
        restoreCachedSignature()

        if (savedInstanceState != null) {
            val savedSig = savedInstanceState.getString("saved_sig")
            if (!savedSig.isNullOrEmpty()) {
                signatureView.setSignatureBase64(savedSig)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        if (capturedPhotoBitmap == null) {
            checkAndRestorePhoto()
        }
        restoreCachedSignature()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        val sig = signatureView.getSignatureBase64()
        if (!sig.isNullOrEmpty()) {
            outState.putString("saved_sig", sig)
            saveCachedSignature(sig)
        }
    }

    private fun bindViews() {
        podScrollView = findViewById(R.id.podScrollView)
        tvOrderTitle = findViewById(R.id.tvOrderTitle)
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

        val curOrder = order!!
        val code = curOrder.calculation_code ?: curOrder.id.toString()
        val store = curOrder.store_name ?: "Toko Reseller"
        tvOrderTitle.text = "#$code · $store"

        val defaultRecipient = curOrder.recipient_name ?: (curOrder.store_name ?: "")
        etRecipientName.setText(defaultRecipient)
    }

    private fun setupEvents() {
        btnBack.setOnClickListener { finish() }

        btnTakePhotoCamera.setOnClickListener { checkCameraPermissionAndOpen() }
        btnChooseGallery.setOnClickListener { galleryLauncher.launch("image/*") }

        btnClearPhoto.setOnClickListener {
            capturedPhotoBitmap = null
            try {
                val photoFile = getActivePhotoFile()
                if (photoFile.exists()) photoFile.delete()
                val camFile = getTempCameraFile()
                if (camFile.exists()) camFile.delete()
            } catch (_: Exception) {}
            ivPhotoPreview.setImageDrawable(null)
            layoutPhotoPlaceholder.visibility = View.VISIBLE
            btnClearPhoto.visibility = View.GONE
        }

        btnClearSignature.setOnClickListener {
            signatureView.clear()
            saveCachedSignature(null)
        }

        btnSubmitPod.setOnClickListener { submitPod() }
    }

    private fun checkCameraPermissionAndOpen() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.CAMERA), CAMERA_PERMISSION_CODE)
        } else {
            openCamera()
        }
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == CAMERA_PERMISSION_CODE) {
            if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                openCamera()
            } else {
                Toast.makeText(this, "Izin kamera diperlukan untuk mengambil foto langsung.", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun openCamera() {
        try {
            val camFile = getTempCameraFile()
            if (camFile.exists()) {
                camFile.delete()
            }
            tempCameraUri = FileProvider.getUriForFile(this, "$packageName.fileprovider", camFile)
            cameraLauncher.launch(tempCameraUri)
        } catch (e: Exception) {
            Toast.makeText(this, "Gagal menyiapkan kamera: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun submitPod() {
        val curOrder = order ?: return
        val recipientName = etRecipientName.text?.toString()?.trim().orEmpty()
        val notes = etNotes.text?.toString()?.trim().orEmpty()

        if (recipientName.isEmpty()) {
            etRecipientName.error = "Nama penerima wajib diisi"
            etRecipientName.requestFocus()
            return
        }

        // Check in-memory bitmap or cached photo file
        var photoBmp = capturedPhotoBitmap
        if (photoBmp == null) {
            val photoFile = getActivePhotoFile()
            if (photoFile.exists()) {
                photoBmp = BitmapFactory.decodeFile(photoFile.absolutePath)
                if (photoBmp != null) {
                    displayPhoto(photoBmp)
                }
            }
        }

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

        // Item 21: GPS Coordinates
        val latLng = LocationHelper.getLastKnownLocation(this)

        val scaledPhoto = ImageUtils.scaleBitmap(photoBmp, 640) ?: photoBmp
        val photoBytes = ImageUtils.bitmapToByteArray(scaledPhoto, 75)
        val photoBase64 = ImageUtils.bitmapToBase64(scaledPhoto, 70) ?: ""
        val signatureBase64 = signatureView.getSignatureBase64() ?: ""
        val deliveredAt = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date())

        // Coba upload file ke Supabase Storage terlebih dahulu
        fun saveOrderAndFinish(photoProofRef: String) {
            val podPacketJson = JSONObject().apply {
                put("pod_photo", photoProofRef)
                put("pod_signature", signatureBase64)
                put("pod_notes", notes)
                put("pod_recipient_name", recipientName)
                put("delivered_at", deliveredAt)
                put("latitude", latLng.latitude)
                put("longitude", latLng.longitude)
            }.toString()

            // 1. Simpan perubahan ke SQLite Lokal
            val dbHelper = MayoraSqliteHelper(this@PodActivity)
            dbHelper.updateOrderPod(curOrder.id, recipientName, "delivered", podPacketJson)

            // 2. Notifikasi Audio & Push
            AudioNotificationHelper.playDoubleBeep()
            FirebaseSimulator.sendPushNotification(
                this@PodActivity,
                "Pengantaran Selesai (POD Sah)",
                "Pesanan #${curOrder.calculation_code ?: curOrder.id} berhasil diserahkan kepada $recipientName."
            )

            // 3. Simpan ke Supabase Cloud (tabel orders kolom payment_proof_url)
            SupabaseClient.updateOrderPod(
                this@PodActivity,
                curOrder.id,
                recipientName,
                podPacketJson,
                notes,
                onSuccess = {
                    clearCachedData()
                    btnSubmitPod.isEnabled = true
                    progressBarPod.visibility = View.GONE
                    Toast.makeText(this@PodActivity, "Bukti Pengiriman (POD) Sah tersimpan di Supabase! Pesanan Selesai.", Toast.LENGTH_SHORT).show()
                    setResult(RESULT_OK)
                    finish()
                },
                onError = { errMsg ->
                    clearCachedData()
                    btnSubmitPod.isEnabled = true
                    progressBarPod.visibility = View.GONE
                    Toast.makeText(this@PodActivity, "POD disimpan secara lokal ($errMsg)", Toast.LENGTH_SHORT).show()
                    setResult(RESULT_OK)
                    finish()
                }
            )
        }

        if (photoBytes != null) {
            SupabaseClient.uploadFileToStorage(
                this,
                photoBytes,
                "pod_${curOrder.id}.jpg",
                onSuccess = { storagePublicUrl ->
                    // File berhasil disimpan di Supabase Storage > Files! Simpan link URL-nya
                    saveOrderAndFinish(storagePublicUrl)
                },
                onError = { _ ->
                    // Jika bucket belum dibuat di Supabase, fallback simpan base64 langsung
                    saveOrderAndFinish(photoBase64)
                }
            )
        } else {
            saveOrderAndFinish(photoBase64)
        }
    }
}
