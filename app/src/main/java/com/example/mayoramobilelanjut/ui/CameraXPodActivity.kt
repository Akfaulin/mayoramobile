package com.example.mayoramobilelanjut.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.os.Bundle
import android.os.Environment
import android.view.View
import android.widget.ImageButton
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.example.mayoramobilelanjut.R
import com.example.mayoramobilelanjut.util.FormatUtils
import com.example.mayoramobilelanjut.util.ImageUtils
import com.example.mayoramobilelanjut.util.LocationHelper
import com.google.android.material.button.MaterialButton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

/**
 * UAS #12: Fitur Kamera Terintegrasi menggunakan AndroidX CameraX
 * Preview langsung + Flash + Switch lensa + Watermark otomatis (Toko, GPS, Timestamp).
 */
class CameraXPodActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_STORE_NAME = "extra_store_name"
        const val EXTRA_CAPTURED_FILE_PATH = "extra_captured_file_path"
        private const val REQUEST_CAMERA_PERM = 2001
    }

    private lateinit var previewView: PreviewView
    private lateinit var tvStoreHud: TextView
    private lateinit var tvGpsHud: TextView
    private lateinit var btnClose: ImageButton
    private lateinit var btnToggleFlash: MaterialButton
    private lateinit var btnSwitchCamera: MaterialButton
    private lateinit var btnCapture: MaterialButton
    private lateinit var progressBar: ProgressBar

    private var imageCapture: ImageCapture? = null
    private var camera: Camera? = null
    private var lensFacing = CameraSelector.LENS_FACING_BACK
    private var torchEnabled = false
    private lateinit var cameraExecutor: ExecutorService

    private var storeName = "Toko Reseller Mayora"
    private var gpsLat = -7.8166
    private var gpsLng = 112.0116

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_camerax_pod)

        storeName = intent.getStringExtra(EXTRA_STORE_NAME)?.takeIf { it.isNotBlank() } ?: "Toko Reseller Mayora"

        previewView = findViewById(R.id.previewViewCameraX)
        tvStoreHud = findViewById(R.id.tvCameraStoreHud)
        tvGpsHud = findViewById(R.id.tvCameraGpsHud)
        btnClose = findViewById(R.id.btnCloseCameraX)
        btnToggleFlash = findViewById(R.id.btnToggleFlash)
        btnSwitchCamera = findViewById(R.id.btnSwitchCamera)
        btnCapture = findViewById(R.id.btnCaptureCameraX)
        progressBar = findViewById(R.id.progressCameraX)

        val gps = LocationHelper.getLastKnownLocation(this)
        gpsLat = gps.latitude
        gpsLng = gps.longitude

        tvStoreHud.text = storeName
        tvGpsHud.text = String.format("📍 GPS: %.5f, %.5f · Watermark Otomatis", gpsLat, gpsLng)

        cameraExecutor = Executors.newSingleThreadExecutor()

        btnClose.setOnClickListener { finish() }

        btnToggleFlash.setOnClickListener {
            torchEnabled = !torchEnabled
            camera?.cameraControl?.enableTorch(torchEnabled)
            btnToggleFlash.text = if (torchEnabled) "⚡ Flash ON" else "⚡ Flash"
        }

        btnSwitchCamera.setOnClickListener {
            lensFacing = if (lensFacing == CameraSelector.LENS_FACING_BACK) {
                CameraSelector.LENS_FACING_FRONT
            } else {
                CameraSelector.LENS_FACING_BACK
            }
            startCamera()
        }

        btnCapture.setOnClickListener { takePhotoWithWatermark() }

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
            startCamera()
        } else {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.CAMERA), REQUEST_CAMERA_PERM)
        }
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == REQUEST_CAMERA_PERM && grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            startCamera()
        } else if (requestCode == REQUEST_CAMERA_PERM) {
            Toast.makeText(this, "Izin kamera diperlukan untuk fitur CameraX POD.", Toast.LENGTH_LONG).show()
            finish()
        }
    }

    private fun startCamera() {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(this)
        cameraProviderFuture.addListener({
            try {
                val cameraProvider = cameraProviderFuture.get()
                val preview = Preview.Builder().build().also {
                    it.setSurfaceProvider(previewView.surfaceProvider)
                }

                imageCapture = ImageCapture.Builder()
                    .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                    .build()

                val cameraSelector = CameraSelector.Builder()
                    .requireLensFacing(lensFacing)
                    .build()

                cameraProvider.unbindAll()
                camera = cameraProvider.bindToLifecycle(this, cameraSelector, preview, imageCapture)
            } catch (e: Exception) {
                Toast.makeText(this, "CameraX gagal inisialisasi: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }, ContextCompat.getMainExecutor(this))
    }

    private fun takePhotoWithWatermark() {
        val capture = imageCapture ?: return
        btnCapture.isEnabled = false
        progressBar.visibility = View.VISIBLE

        val storageDir = getExternalFilesDir(Environment.DIRECTORY_PICTURES) ?: cacheDir
        val photoFile = File(storageDir, "POD_CAMERAX_${System.currentTimeMillis()}.jpg")
        val outputOptions = ImageCapture.OutputFileOptions.Builder(photoFile).build()

        capture.takePicture(
            outputOptions,
            ContextCompat.getMainExecutor(this),
            object : ImageCapture.OnImageSavedCallback {
                override fun onError(exc: ImageCaptureException) {
                    btnCapture.isEnabled = true
                    progressBar.visibility = View.GONE
                    Toast.makeText(this@CameraXPodActivity, "Gagal mengambil foto: ${exc.message}", Toast.LENGTH_SHORT).show()
                }

                override fun onImageSaved(output: ImageCapture.OutputFileResults) {
                    lifecycleScope.launch {
                        withContext(Dispatchers.Default) {
                            applyWatermarkToFile(photoFile)
                        }
                        val data = Intent().apply {
                            putExtra(EXTRA_CAPTURED_FILE_PATH, photoFile.absolutePath)
                        }
                        setResult(RESULT_OK, data)
                        finish()
                    }
                }
            }
        )
    }

    private fun applyWatermarkToFile(file: File) {
        try {
            val original = ImageUtils.decodeAndRotateFile(file.absolutePath, 1080) ?: return
            val mutable = original.copy(Bitmap.Config.ARGB_8888, true)
            val canvas = Canvas(mutable)
            val w = mutable.width.toFloat()
            val h = mutable.height.toFloat()

            val barHeight = (h * 0.13f).coerceAtLeast(88f)
            val bgPaint = Paint().apply {
                color = Color.argb(185, 15, 23, 42)
                style = Paint.Style.FILL
            }
            canvas.drawRect(0f, h - barHeight, w, h, bgPaint)

            val accentPaint = Paint().apply {
                color = Color.parseColor("#C8102E")
                style = Paint.Style.FILL
            }
            canvas.drawRect(0f, h - barHeight, w, h - barHeight + 6f, accentPaint)

            val textSize = (w * 0.028f).coerceIn(22f, 34f)
            val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                this.textSize = textSize
                isFakeBoldText = true
            }
            val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#E2E8F0")
                this.textSize = textSize * 0.82f
            }

            val ts = FormatUtils.getCurrentTimestamp()
            canvas.drawText("MAYORA POD · $storeName", 24f, h - barHeight + textSize + 18f, titlePaint)
            canvas.drawText(
                String.format("GPS: %.5f, %.5f  |  %s WIB", gpsLat, gpsLng, ts),
                24f,
                h - 20f,
                subPaint
            )

            FileOutputStream(file).use { out ->
                mutable.compress(Bitmap.CompressFormat.JPEG, 88, out)
            }
            if (original != mutable) original.recycle()
            mutable.recycle()
        } catch (_: Exception) {
            // Biarkan file asli jika watermarking gagal
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        cameraExecutor.shutdown()
    }
}
