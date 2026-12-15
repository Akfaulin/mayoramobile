package com.example.mayoramobilelanjut.ui

import android.content.pm.ActivityInfo
import android.graphics.Color
import android.os.Bundle
import android.widget.ImageButton
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.mayoramobilelanjut.R
import com.example.mayoramobilelanjut.model.Order
import com.example.mayoramobilelanjut.util.AudioNotificationHelper
import com.example.mayoramobilelanjut.util.FirebaseManager
import com.example.mayoramobilelanjut.util.SessionManager
import com.google.android.material.button.MaterialButton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polygon
import org.osmdroid.views.overlay.Polyline

/**
 * UAS #8: OpenStreetMaps Lengkap (OSMDroid)
 * Fitur yang diimplementasikan:
 * 1. Routing jalan raya asli via OSRM API (`router.project-osrm.org`) + fallback offline
 * 2. Multi-Marker (Hub Distribusi Mayora Kediri, Armada Kurir, & Toko Reseller tujuan)
 * 3. Polygon Zona Distribusi Hub Kediri & Polygon Geofence radius 300m sekitar toko tujuan
 * 4. Sinkronisasi posisi GPS kurir ke Firebase Realtime Database (`FirebaseManager.pushLiveTrackingEvent`)
 */
class MapTrackingActivity : AppCompatActivity() {

    private lateinit var mapView: MapView
    private lateinit var tvMapOrderTitle: TextView
    private lateinit var tvMapStoreName: TextView
    private lateinit var tvMapDestination: TextView
    private lateinit var tvMapCourierInfo: TextView
    private lateinit var btnBackMap: ImageButton
    private lateinit var btnSimulateMovement: MaterialButton
    private lateinit var sessionManager: SessionManager

    private val httpClient = OkHttpClient()

    private var courierMarker: Marker? = null
    private var routeLine: Polyline? = null
    private var activeRoutePoints: List<GeoPoint> = emptyList()

    // Hub Distribusi Mayora Kediri
    private val hubPoint = GeoPoint(-7.8166, 112.0116)
    private var courierPoint = GeoPoint(-7.8166, 112.0116)

    // Default destinasi toko di Kediri (bervariasi per order id)
    private var destPoint = GeoPoint(-7.8232, 112.0195)
    private var activeOrderCode = "MYR-BOX-7701"
    private var movementStep = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT

        sessionManager = SessionManager(this)
        Configuration.getInstance().userAgentValue = packageName
        Configuration.getInstance().load(this, getSharedPreferences("osm_pref", MODE_PRIVATE))

        setContentView(R.layout.activity_map_tracking)

        val order = (intent.getSerializableExtra("EXTRA_ORDER") as? Order)
            ?: (intent.getSerializableExtra("order") as? Order)

        @Suppress("UNCHECKED_CAST")
        val extraOrders = intent.getSerializableExtra("EXTRA_ORDERS") as? ArrayList<Order>

        mapView = findViewById(R.id.mapView)
        tvMapOrderTitle = findViewById(R.id.tvMapOrderTitle)
        tvMapStoreName = findViewById(R.id.tvMapStoreName)
        tvMapDestination = findViewById(R.id.tvMapDestination)
        tvMapCourierInfo = findViewById(R.id.tvMapCourierInfo)
        btnBackMap = findViewById(R.id.btnBackMap)
        btnSimulateMovement = findViewById(R.id.btnSimulateMovement)

        btnBackMap.setOnClickListener { finish() }

        if (order != null) {
            activeOrderCode = order.tracking_number ?: order.calculation_code ?: "ORD-${order.id}"
            tvMapOrderTitle.text = "Lacak OSM: $activeOrderCode"
            tvMapStoreName.text = order.store_name ?: "Toko Reseller Mayora"
            tvMapDestination.text = "Tujuan: ${order.shipping_address ?: "Jl. Mayor Bismo No. 27 Kota Kediri"}"
            destPoint = deriveStoreCoordinate(order)
        } else if (!extraOrders.isNullOrEmpty()) {
            activeOrderCode = "RUTE-${extraOrders.size}-TOKO"
            tvMapOrderTitle.text = "Peta Rute Multi-Toko (${extraOrders.size} Titik)"
            tvMapStoreName.text = "Hub Distribusi Mayora Kediri"
            tvMapDestination.text = "Zona Layanan: Kota & Kab. Kediri (OSRM Routing + Geofence)"
            destPoint = deriveStoreCoordinate(extraOrders.first())
        }

        setupMapOverlays(order, extraOrders)
        fetchOsrmRoadRoute(hubPoint, destPoint)
        setupMovementSimulation()
    }

    private fun deriveStoreCoordinate(order: Order): GeoPoint {
        val presets = listOf(
            GeoPoint(-7.8214, 112.0188), // Jl. Mayor Bismo
            GeoPoint(-7.8195, 112.0145), // Jl. Dhoho
            GeoPoint(-7.8268, 112.0242), // Jl. Lingkar Maskumambang
            GeoPoint(-7.8112, 112.0210), // Jl. Ahmad Yani Kediri
            GeoPoint(-7.8285, 112.0085)  // Mojoroto Kediri
        )
        val idx = (kotlin.math.abs((order.store_name ?: order.id.toString()).hashCode())) % presets.size
        return presets[idx]
    }

    private fun setupMapOverlays(singleOrder: Order?, multiOrders: List<Order>?) {
        mapView.setTileSource(TileSourceFactory.MAPNIK)
        mapView.setMultiTouchControls(true)
        mapView.controller.setZoom(14.8)
        mapView.controller.setCenter(hubPoint)

        // 1. Polygon Area Zona Distribusi Hub Mayora Kediri (UAS #8)
        val distributionZone = Polygon(mapView).apply {
            title = "Zona Distribusi Resmi Hub Mayora Kediri"
            points = listOf(
                GeoPoint(-7.8045, 112.0010),
                GeoPoint(-7.8045, 112.0315),
                GeoPoint(-7.8340, 112.0315),
                GeoPoint(-7.8340, 112.0010)
            )
            fillPaint.color = Color.argb(30, 37, 99, 235)
            outlinePaint.color = Color.parseColor("#2563EB")
            outlinePaint.strokeWidth = 3f
        }
        mapView.overlays.add(distributionZone)

        // 2. Polygon Geofence Radius 250m di sekitar Toko Tujuan (UAS #8)
        val geofenceCircle = Polygon(mapView).apply {
            title = "Geofence Area Serah Terima POD (Radius 250m)"
            points = Polygon.pointsAsCircle(destPoint, 250.0)
            fillPaint.color = Color.argb(45, 200, 16, 46)
            outlinePaint.color = Color.parseColor("#C8102E")
            outlinePaint.strokeWidth = 3f
        }
        mapView.overlays.add(geofenceCircle)

        // 3. Marker Hub Distribusi Mayora
        val hubMarker = Marker(mapView).apply {
            position = hubPoint
            setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
            title = "🏭 Hub Distribusi PT Mayora Kediri"
            snippet = "Titik Awal Keberangkatan Armada"
        }
        mapView.overlays.add(hubMarker)

        // 4. Multi-Marker Toko Reseller
        if (!multiOrders.isNullOrEmpty()) {
            val distinctStores = multiOrders.distinctBy { it.store_name ?: it.id.toString() }
            distinctStores.forEachIndexed { idx, ord ->
                val pt = deriveStoreCoordinate(ord)
                val m = Marker(mapView).apply {
                    position = pt
                    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                    title = "🏪 Stop #${idx + 1}: ${ord.store_name ?: "Toko Reseller"}"
                    snippet = "${ord.shipping_address ?: "Kediri"} · ${ord.total_qty} Koli"
                }
                mapView.overlays.add(m)
            }
        } else {
            val destinationMarker = Marker(mapView).apply {
                position = destPoint
                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                title = "🏪 ${singleOrder?.store_name ?: "Toko Tujuan Penerima"}"
                snippet = tvMapDestination.text.toString()
            }
            mapView.overlays.add(destinationMarker)
        }

        // 5. Polyline Rute (diperbarui dengan rute jalan raya asli dari OSRM)
        activeRoutePoints = listOf(hubPoint, destPoint)
        routeLine = Polyline(mapView).apply {
            outlinePaint.color = Color.parseColor("#C8102E")
            outlinePaint.strokeWidth = 10f
            setPoints(activeRoutePoints)
        }
        mapView.overlays.add(routeLine)

        // 6. Marker Truk Armada Kurir
        courierMarker = Marker(mapView).apply {
            position = courierPoint
            setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
            title = "🚚 Armada Mayora (AG 9421 PQR)"
            snippet = "Sedang memuat rute jalan raya OSRM..."
        }
        mapView.overlays.add(courierMarker)

        mapView.invalidate()
    }

    /**
     * UAS #8: Mengambil rute jalan raya riil (driving route) dari OSRM public router
     */
    private fun fetchOsrmRoadRoute(start: GeoPoint, end: GeoPoint) {
        tvMapCourierInfo.text = "🗺️ Menghitung rute jalan raya terbaik via OSRM..."
        lifecycleScope.launch {
            val result = withContext(Dispatchers.IO) {
                try {
                    val url = "https://router.project-osrm.org/route/v1/driving/" +
                        "${start.longitude},${start.latitude};${end.longitude},${end.latitude}" +
                        "?overview=full&geometries=geojson"
                    val req = Request.Builder().url(url).get().build()
                    httpClient.newCall(req).execute().use { resp ->
                        val body = resp.body?.string().orEmpty()
                        if (resp.isSuccessful && body.isNotBlank()) {
                            val json = JSONObject(body)
                            val routes = json.optJSONArray("routes")
                            val route0 = routes?.optJSONObject(0)
                            val distanceKm = (route0?.optDouble("distance") ?: 0.0) / 1000.0
                            val durationMin = ((route0?.optDouble("duration") ?: 0.0) / 60.0).toInt().coerceAtLeast(3)
                            val coords = route0?.optJSONObject("geometry")?.optJSONArray("coordinates")
                            val pts = mutableListOf<GeoPoint>()
                            if (coords != null) {
                                for (i in 0 until coords.length()) {
                                    val c = coords.getJSONArray(i)
                                    pts.add(GeoPoint(c.getDouble(1), c.getDouble(0)))
                                }
                            }
                            Triple(pts, distanceKm, durationMin)
                        } else null
                    }
                } catch (_: Exception) {
                    null
                }
            }

            if (result != null && result.first.size >= 2) {
                activeRoutePoints = result.first
                routeLine?.setPoints(activeRoutePoints)
                courierMarker?.snippet = String.format("Rute OSRM: %.2f km · Est %d menit", result.second, result.third)
                tvMapCourierInfo.text = String.format(
                    "🚚 Rute OSRM aktif · Jarak %.2f km · Estimasi %d menit (Geofence 250m)",
                    result.second,
                    result.third
                )
                mapView.invalidate()
            } else {
                activeRoutePoints = listOf(
                    start,
                    GeoPoint((start.latitude + end.latitude) / 2.0, (start.longitude + end.longitude) / 2.0),
                    end
                )
                routeLine?.setPoints(activeRoutePoints)
                tvMapCourierInfo.text = "🚚 Rute Lokal Aktif (Offline Mode) · Estimasi tiba: 12 Menit"
                mapView.invalidate()
            }
        }
    }

    private fun setupMovementSimulation() {
        btnSimulateMovement.setOnClickListener {
            movementStep++
            val totalPts = activeRoutePoints.size
            val newPoint = if (totalPts >= 2) {
                val fraction = (movementStep % 5) / 4.0
                val idx = ((totalPts - 1) * fraction).toInt().coerceIn(0, totalPts - 1)
                activeRoutePoints[idx]
            } else {
                val fraction = (movementStep % 5) / 4.0
                GeoPoint(
                    hubPoint.latitude + (destPoint.latitude - hubPoint.latitude) * fraction,
                    hubPoint.longitude + (destPoint.longitude - hubPoint.longitude) * fraction
                )
            }

            courierPoint = newPoint
            courierMarker?.position = newPoint
            mapView.controller.animateTo(newPoint)
            mapView.invalidate()
            AudioNotificationHelper.playBeepSuccess()

            val fraction = (movementStep % 5) / 4.0
            val statusStr = if (fraction >= 1.0) "arrived_geofence" else "in_transit"

            // UAS #4: Push posisi GPS real-time ke Firebase Realtime Database
            FirebaseManager.pushLiveTrackingEvent(
                context = this,
                orderCode = activeOrderCode,
                status = statusStr,
                latitude = newPoint.latitude,
                longitude = newPoint.longitude,
                courierName = sessionManager.getUserName()
            )

            val remainingMin = (14 * (1.0 - fraction)).toInt()
            if (fraction >= 1.0) {
                tvMapCourierInfo.text = "✓ Armada MASUK GEOFENCE TOKO! Siap serah terima CameraX POD."
                Toast.makeText(this, "Armada Mayora masuk zona geofence toko penerima!", Toast.LENGTH_LONG).show()
            } else {
                tvMapCourierInfo.text = String.format(
                    "🚚 Kurir bergerak · Est: %d Menit (%.4f, %.4f)",
                    remainingMin,
                    newPoint.latitude,
                    newPoint.longitude
                )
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
