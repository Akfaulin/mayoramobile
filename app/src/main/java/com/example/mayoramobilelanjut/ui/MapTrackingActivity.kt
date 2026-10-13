package com.example.mayoramobilelanjut.ui

import android.content.pm.ActivityInfo
import android.os.Bundle
import android.widget.ImageButton
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.mayoramobilelanjut.R
import com.example.mayoramobilelanjut.model.Order
import com.example.mayoramobilelanjut.util.AudioNotificationHelper
import com.google.android.material.button.MaterialButton
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polyline

class MapTrackingActivity : AppCompatActivity() {

    private lateinit var mapView: MapView
    private lateinit var tvMapOrderTitle: TextView
    private lateinit var tvMapStoreName: TextView
    private lateinit var tvMapDestination: TextView
    private lateinit var tvMapCourierInfo: TextView
    private lateinit var btnBackMap: ImageButton
    private lateinit var btnSimulateMovement: MaterialButton

    private var courierMarker: Marker? = null
    private var destinationMarker: Marker? = null
    private var routeLine: Polyline? = null

    // PSDKU Polinema Kediri & Hub Mayora
    private var courierLat = -7.8166
    private var courierLng = 112.0116

    // Destination Kediri store
    private val destLat = -7.8200
    private val destLng = 112.0190

    private var movementStep = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT

        // OSMDroid configuration
        Configuration.getInstance().load(this, getSharedPreferences("osm_pref", MODE_PRIVATE))

        setContentView(R.layout.activity_map_tracking)

        val order = intent.getSerializableExtra("order") as? Order

        mapView = findViewById(R.id.mapView)
        tvMapOrderTitle = findViewById(R.id.tvMapOrderTitle)
        tvMapStoreName = findViewById(R.id.tvMapStoreName)
        tvMapDestination = findViewById(R.id.tvMapDestination)
        tvMapCourierInfo = findViewById(R.id.tvMapCourierInfo)
        btnBackMap = findViewById(R.id.btnBackMap)
        btnSimulateMovement = findViewById(R.id.btnSimulateMovement)

        btnBackMap.setOnClickListener { finish() }

        if (order != null) {
            tvMapOrderTitle.text = "Lacak Resi: ${order.tracking_number ?: order.calculation_code}"
            tvMapStoreName.text = order.store_name ?: "Toko Reseller Mayora"
            tvMapDestination.text = "Tujuan: ${order.shipping_address ?: "Jl. Mayor Bismo No. 27 Kota Kediri"}"
        }

        setupMapView()
        setupMovementSimulation()
    }

    private fun setupMapView() {
        mapView.setTileSource(TileSourceFactory.MAPNIK)
        mapView.setMultiTouchControls(true)

        val mapController = mapView.controller
        mapController.setZoom(15.5)

        val startPoint = GeoPoint(courierLat, courierLng)
        val endPoint = GeoPoint(destLat, destLng)

        mapController.setCenter(startPoint)

        // Marker Kurir Mayora
        courierMarker = Marker(mapView).apply {
            position = startPoint
            setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
            title = "🚚 Truk Armada Mayora (AG 8924 MYR)"
            snippet = "Kecepatan Armada: 35 km/jam"
        }
        mapView.overlays.add(courierMarker)

        // Marker Toko Penerima
        destinationMarker = Marker(mapView).apply {
            position = endPoint
            setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                title = "Lokasi Toko Tujuan Penerima"
            snippet = tvMapDestination.text.toString()
        }
        mapView.overlays.add(destinationMarker)

        // Route line
        routeLine = Polyline(mapView).apply {
            outlinePaint.color = android.graphics.Color.parseColor("#C8102E")
            outlinePaint.strokeWidth = 10f
            addPoint(startPoint)
            addPoint(GeoPoint((courierLat + destLat) / 2, (courierLng + destLng) / 2))
            addPoint(endPoint)
        }
        mapView.overlays.add(routeLine)

        mapView.invalidate()
    }

    private fun setupMovementSimulation() {
        btnSimulateMovement.setOnClickListener {
            movementStep++
            val fraction = (movementStep % 5) / 4.0

            courierLat = -7.8166 + (destLat - (-7.8166)) * fraction
            courierLng = 112.0116 + (destLng - 112.0116) * fraction

            val newPoint = GeoPoint(courierLat, courierLng)
            courierMarker?.position = newPoint

            mapView.controller.animateTo(newPoint)
            mapView.invalidate()

            AudioNotificationHelper.playBeepSuccess()

            val remainingMin = (15 * (1.0 - fraction)).toInt()
            if (fraction >= 1.0) {
                tvMapCourierInfo.text = "✓ Kurir TELAH TIBA di lokasi toko! Siap serah terima POD."
                Toast.makeText(this, "Armada Mayora telah tiba di depan toko penerima!", Toast.LENGTH_LONG).show()
            } else {
                tvMapCourierInfo.text = "Kurir dalam perjalanan · Estimasi tiba: $remainingMin Menit"
                Toast.makeText(this, "Posisi armada diperbarui: Lat $courierLat, Lng $courierLng", Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onResume() {
        super.onResume()
        mapView.onResume()
    }

    override fun onPause() {
        super.onPause()
        mapView.onPause()
    }
}
