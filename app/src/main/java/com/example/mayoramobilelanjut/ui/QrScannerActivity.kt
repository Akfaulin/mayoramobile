package com.example.mayoramobilelanjut.ui

import android.Manifest
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.os.Bundle
import android.widget.ImageButton
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.example.mayoramobilelanjut.R
import com.example.mayoramobilelanjut.util.AudioNotificationHelper
import com.google.android.material.button.MaterialButton
import com.journeyapps.barcodescanner.CaptureManager
import com.journeyapps.barcodescanner.DecoratedBarcodeView

class QrScannerActivity : AppCompatActivity() {

    private lateinit var barcodeScannerView: DecoratedBarcodeView
    private lateinit var captureManager: CaptureManager
    private lateinit var btnBackScanner: ImageButton
    private lateinit var btnSimulateScanResult: MaterialButton

    private val cameraPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            barcodeScannerView.resume()
        } else {
            Toast.makeText(this, "Izin kamera dibutuhkan untuk memindai kode QR!", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT

        setContentView(R.layout.activity_qr_scanner)

        barcodeScannerView = findViewById(R.id.barcodeScannerView)
        btnBackScanner = findViewById(R.id.btnBackScanner)
        btnSimulateScanResult = findViewById(R.id.btnSimulateScanResult)

        btnBackScanner.setOnClickListener { finish() }

        captureManager = CaptureManager(this, barcodeScannerView)
        captureManager.initializeFromIntent(intent, savedInstanceState)
        captureManager.decode()

        barcodeScannerView.decodeContinuous { result ->
            val scannedText = result.text
            if (!scannedText.isNullOrEmpty()) {
                handleScanResult(scannedText)
            }
        }

        btnSimulateScanResult.setOnClickListener {
            handleScanResult("MYR-TRK-7701")
        }

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    private fun handleScanResult(scannedText: String) {
        barcodeScannerView.pause()
        AudioNotificationHelper.playBeepSuccess()

        AlertDialog.Builder(this)
            .setTitle("✓ Resi Ditemukan!")
            .setMessage("Hasil Pindai QR-Code:\n\n$scannedText\n\nPaket valid terdaftar di sistem distribusi Mayora!")
            .setPositiveButton("Lihat Pesanan") { dialog, _ ->
                dialog.dismiss()
                finish()
            }
            .setNegativeButton("Pindai Lagi") { dialog, _ ->
                dialog.dismiss()
                barcodeScannerView.resume()
            }
            .show()
    }

    override fun onResume() {
        super.onResume()
        captureManager.onResume()
    }

    override fun onPause() {
        super.onPause()
        captureManager.onPause()
    }

    override fun onDestroy() {
        super.onDestroy()
        captureManager.onDestroy()
    }
}
