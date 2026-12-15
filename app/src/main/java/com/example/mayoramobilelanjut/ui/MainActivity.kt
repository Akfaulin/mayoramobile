package com.example.mayoramobilelanjut.ui

import android.app.AlertDialog
import android.content.Intent
import android.content.pm.ActivityInfo
import android.os.Bundle
import android.view.MenuItem
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.example.mayoramobilelanjut.R
import com.example.mayoramobilelanjut.database.MayoraRepository
import com.example.mayoramobilelanjut.database.MayoraSqliteHelper
import com.example.mayoramobilelanjut.util.AudioNotificationHelper
import com.example.mayoramobilelanjut.util.FirebaseManager
import com.example.mayoramobilelanjut.util.SessionManager
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.bottomnavigation.BottomNavigationView
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {

    private lateinit var sessionManager: SessionManager
    private lateinit var dbHelper: MayoraSqliteHelper
    private lateinit var repository: MayoraRepository

    private lateinit var topToolbar: MaterialToolbar
    private lateinit var bottomNav: BottomNavigationView

    // Role fragments
    private val catalogFragment = CatalogFragment()
    private val ordersFragment = OrdersFragment()

    // Courier (Tugas Kirim & Laporan DO)
    private val courierFragment = CourierFragment()
    private val courierReportFragment = CourierReportFragment()

    // Warehouse (Dashboard, Stok, Packing, Pengiriman)
    private val warehouseDashboardFragment = WarehouseDashboardFragment()
    private val warehouseStockFragment = WarehouseStockFragment()
    private val warehousePickingFragment = WarehousePickingFragment()
    private val warehouseShippingFragment = WarehouseShippingFragment()

    // Admin & Finance
    private val adminDashboardFragment = AdminDashboardFragment()
    private val adminResellerFleetFragment = AdminResellerFleetFragment()
    private val financeDashboardFragment = FinanceDashboardFragment()

    // Profile & Info
    private val profileRubricFragment = ProfileRubricFragment()

    override fun onCreate(savedInstanceState: Bundle?) {
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
        super.onCreate(savedInstanceState)
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT

        sessionManager = SessionManager(this)
        dbHelper = MayoraSqliteHelper(this)
        repository = MayoraRepository(this)

        // UAS #4 & #5: Sinkronisasi FCM token ke Laravel & dengarkan notifikasi Firebase Realtime DB
        FirebaseManager.syncFcmTokenToServer(this)
        FirebaseManager.listenRealtimeNotifications(this, sessionManager.getUserRole())

        setContentView(R.layout.activity_main)

        topToolbar = findViewById(R.id.topToolbar)
        bottomNav = findViewById(R.id.bottomNav)

        setupToolbar()
        setupBottomNav()

        // Selalu sinkronkan BottomNavigationView sesuai role aktif (termasuk saat Activity recreate)
        switchRoleUi(sessionManager.getUserRole(), forceReloadTab = (savedInstanceState == null))
    }

    private fun setupToolbar() {
        topToolbar.setOnMenuItemClickListener { menuItem: MenuItem ->
            when (menuItem.itemId) {
                R.id.menu_ai_assistant -> {
                    GeminiAssistantDialog.show(this, lifecycleScope)
                    true
                }
                R.id.menu_web_portal -> {
                    val intent = Intent(this, WebViewActivity::class.java).apply {
                        putExtra(WebViewActivity.EXTRA_URL, sessionManager.getWebPortalUrl())
                        putExtra(WebViewActivity.EXTRA_TITLE, "Portal Web Mayora SI-PRODIS")
                    }
                    startActivity(intent)
                    true
                }
                R.id.menu_osm_map -> {
                    lifecycleScope.launch {
                        val orders = ArrayList(repository.getAllOrders())
                        val intent = Intent(this@MainActivity, MapTrackingActivity::class.java).apply {
                            if (orders.isNotEmpty()) putExtra("EXTRA_ORDERS", orders)
                        }
                        startActivity(intent)
                    }
                    true
                }
                R.id.menu_aes_audit -> {
                    showAesAuditDialog()
                    true
                }
                R.id.menu_in_app_promo -> {
                    FirebaseManager.triggerInAppPromoEvent(this, "promo_tier_mayora", showFallbackBanner = true)
                    true
                }
                R.id.menu_refresh -> {
                    AudioNotificationHelper.playBeepSuccess()
                    Toast.makeText(this, "Data sistem Mayora diperbarui!", Toast.LENGTH_SHORT).show()
                    val current = supportFragmentManager.findFragmentById(R.id.fragmentContainer)
                    current?.let { loadFragment(it) }
                    true
                }
                R.id.menu_scan_qr -> {
                    val intent = Intent(this, QrScannerActivity::class.java)
                    startActivity(intent)
                    true
                }
                R.id.menu_profile -> {
                    loadFragment(profileRubricFragment)
                    true
                }
                R.id.menu_logout -> {
                    confirmLogout()
                    true
                }
                else -> false
            }
        }
    }

        private fun setupBottomNav() {
        bottomNav.setOnItemSelectedListener { item ->
            val fragment: Fragment = when (item.itemId) {
                // Reseller
                R.id.nav_reseller_catalog -> {
                    topToolbar.visibility = android.view.View.VISIBLE
                    catalogFragment
                }
                R.id.nav_reseller_orders -> {
                    topToolbar.visibility = android.view.View.VISIBLE
                    ordersFragment
                }

                // Courier
                R.id.nav_courier_tasks -> {
                    topToolbar.visibility = android.view.View.GONE
                    courierFragment
                }
                R.id.nav_courier_report -> {
                    topToolbar.visibility = android.view.View.VISIBLE
                    topToolbar.title = "Laporan Pengantaran DO"
                    topToolbar.subtitle = "Rekapitulasi Tugas Logistik"
                    courierReportFragment
                }

                // Warehouse
                R.id.nav_warehouse_dashboard -> {
                    topToolbar.visibility = android.view.View.VISIBLE
                    warehouseDashboardFragment
                }
                R.id.nav_warehouse_stock -> {
                    topToolbar.visibility = android.view.View.VISIBLE
                    warehouseStockFragment
                }
                R.id.nav_warehouse_picking -> {
                    topToolbar.visibility = android.view.View.VISIBLE
                    warehousePickingFragment
                }
                R.id.nav_warehouse_shipping -> {
                    topToolbar.visibility = android.view.View.VISIBLE
                    warehouseShippingFragment
                }

                // Admin
                R.id.nav_admin_dashboard -> {
                    topToolbar.visibility = android.view.View.VISIBLE
                    adminDashboardFragment
                }
                R.id.nav_admin_products -> {
                    topToolbar.visibility = android.view.View.VISIBLE
                    catalogFragment
                }
                R.id.nav_admin_orders -> {
                    topToolbar.visibility = android.view.View.VISIBLE
                    ordersFragment
                }
                R.id.nav_admin_resellers -> {
                    topToolbar.visibility = android.view.View.VISIBLE
                    adminResellerFleetFragment
                }

                // Finance
                R.id.nav_finance_dashboard -> {
                    topToolbar.visibility = android.view.View.VISIBLE
                    financeDashboardFragment
                }
                R.id.nav_finance_income -> {
                    topToolbar.visibility = android.view.View.VISIBLE
                    ordersFragment
                }
                R.id.nav_finance_expense -> {
                    topToolbar.visibility = android.view.View.VISIBLE
                    financeDashboardFragment
                }

                // Common profile
                R.id.nav_profile -> {
                    topToolbar.visibility = android.view.View.VISIBLE
                    if (sessionManager.getUserRole().lowercase() in listOf("kurir", "courier")) {
                        topToolbar.title = "Profil & Akun Kurir"
                        topToolbar.subtitle = sessionManager.getUserName()
                    }
                    profileRubricFragment
                }

                else -> {
                    topToolbar.visibility = android.view.View.VISIBLE
                    catalogFragment
                }
            }
            loadFragment(fragment)
            true
        }
    }

        fun switchRoleUi(role: String, forceReloadTab: Boolean = true) {
        val currentRole = role.lowercase()
        bottomNav.menu.clear()

        val isAdmin = currentRole == "admin"
        val isCourier = currentRole == "kurir" || currentRole == "courier"
        val isReseller = currentRole == "reseller"

        topToolbar.menu.findItem(R.id.menu_scan_qr)?.isVisible = !isAdmin
        topToolbar.menu.findItem(R.id.menu_in_app_promo)?.isVisible = (isReseller || isAdmin)
        topToolbar.menu.findItem(R.id.menu_web_portal)?.isVisible = !isCourier
        topToolbar.menu.findItem(R.id.menu_aes_audit)?.isVisible = !isCourier

        when (currentRole) {
            "kurir", "courier" -> {
                topToolbar.visibility = android.view.View.GONE
                bottomNav.inflateMenu(R.menu.menu_nav_courier)
                if (forceReloadTab) {
                    bottomNav.selectedItemId = R.id.nav_courier_tasks
                    loadFragment(courierFragment)
                }
            }
            "warehouse", "gudang" -> {
                topToolbar.visibility = android.view.View.VISIBLE
                bottomNav.inflateMenu(R.menu.menu_nav_warehouse)
                topToolbar.title = "Mayora Gudang & Inventori"
                topToolbar.subtitle = "Hub Distribusi Kediri"
                if (forceReloadTab) {
                    bottomNav.selectedItemId = R.id.nav_warehouse_dashboard
                    loadFragment(warehouseDashboardFragment)
                }
            }
            "admin" -> {
                topToolbar.visibility = android.view.View.VISIBLE
                bottomNav.inflateMenu(R.menu.menu_nav_admin)
                topToolbar.title = "Mayora Executive Admin"
                topToolbar.subtitle = "Pusat Distribusi Nasional"
                if (forceReloadTab) {
                    bottomNav.selectedItemId = R.id.nav_admin_dashboard
                    loadFragment(adminDashboardFragment)
                }
            }
            "finance", "keuangan" -> {
                topToolbar.visibility = android.view.View.VISIBLE
                bottomNav.inflateMenu(R.menu.menu_nav_finance)
                topToolbar.title = "Mayora Finance & Kas"
                topToolbar.subtitle = "Regional Hub Kediri"
                if (forceReloadTab) {
                    bottomNav.selectedItemId = R.id.nav_finance_dashboard
                    loadFragment(financeDashboardFragment)
                }
            }
            else -> { // reseller
                topToolbar.visibility = android.view.View.VISIBLE
                bottomNav.inflateMenu(R.menu.menu_nav_reseller)
                topToolbar.title = "Mayora Mobile Grosir"
                topToolbar.subtitle = sessionManager.getStoreName()
                if (forceReloadTab) {
                    bottomNav.selectedItemId = R.id.nav_reseller_catalog
                    loadFragment(catalogFragment)
                }
            }
        }
    }

    private fun loadFragment(fragment: Fragment) {
        supportFragmentManager.beginTransaction()
            .replace(R.id.fragmentContainer, fragment)
            .commit()
    }

    private fun showAesAuditDialog() {
        lifecycleScope.launch {
            val samples = repository.getRawEncryptedOrderSamples()
            val sb = StringBuilder()
            sb.append("Algoritma: AES-256-CBC (PKCS5Padding + 16-byte Random IV)\n")
            sb.append("Prefix DB: ENC_AES::<Base64>\n")
            sb.append("Dieksekusi melalui Kotlin Coroutines (Dispatchers.IO)\n\n")
            if (samples.isEmpty()) {
                sb.append("Belum ada data pesanan terenkripsi di SQLite lokal.")
            } else {
                for (s in samples.take(3)) {
                    sb.append("Order #${s.code} (${s.storeName})\n")
                    sb.append("• Cipher HP: ${s.rawPhoneCipher.take(32)}...\n")
                    sb.append("• Dekripsi HP: ${s.decryptedPhone}\n")
                    sb.append("• Cipher Alamat: ${s.rawAddressCipher.take(32)}...\n")
                    sb.append("• Dekripsi Alamat: ${s.decryptedAddress}\n\n")
                }
            }
            AlertDialog.Builder(this@MainActivity)
                .setTitle("🔐 Audit Enkripsi AES-256 Database")
                .setMessage(sb.toString().trim())
                .setPositiveButton("Tutup", null)
                .show()
        }
    }

    private fun confirmLogout() {
        AlertDialog.Builder(this)
            .setTitle("Keluar Akun")
            .setMessage("Apakah Anda yakin ingin keluar dari akun sistem Mayora?")
            .setPositiveButton("Keluar") { _, _ ->
                FirebaseManager.signOut(this)
                sessionManager.logout()
                startActivity(Intent(this, LoginActivity::class.java))
                finish()
            }
            .setNegativeButton("Batal", null)
            .show()
    }

}
