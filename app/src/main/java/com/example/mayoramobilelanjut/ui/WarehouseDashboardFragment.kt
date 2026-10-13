package com.example.mayoramobilelanjut.ui

import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.fragment.app.Fragment
import com.example.mayoramobilelanjut.R
import com.example.mayoramobilelanjut.database.MayoraSqliteHelper
import com.example.mayoramobilelanjut.model.Order
import com.example.mayoramobilelanjut.model.Product
import com.google.android.material.button.MaterialButton

class WarehouseDashboardFragment : Fragment() {

    private lateinit var dbHelper: MayoraSqliteHelper

    private lateinit var tvWhTotalSku: TextView
    private lateinit var tvWhTotalAvailable: TextView
    private lateinit var tvWhPendingPicking: TextView
    private lateinit var tvWhPendingShipping: TextView
    private lateinit var tvWhCourierIssues: TextView
    private lateinit var btnShortcutPacking: MaterialButton
    private lateinit var btnShortcutShipping: MaterialButton
    private lateinit var containerLowStock: LinearLayout
    private lateinit var containerRecentPicking: LinearLayout

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_warehouse_dashboard, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        dbHelper = MayoraSqliteHelper(requireContext())

        tvWhTotalSku = view.findViewById(R.id.tvWhTotalSku)
        tvWhTotalAvailable = view.findViewById(R.id.tvWhTotalAvailable)
        tvWhPendingPicking = view.findViewById(R.id.tvWhPendingPicking)
        tvWhPendingShipping = view.findViewById(R.id.tvWhPendingShipping)
        tvWhCourierIssues = view.findViewById(R.id.tvWhCourierIssues)
        btnShortcutPacking = view.findViewById(R.id.btnShortcutPacking)
        btnShortcutShipping = view.findViewById(R.id.btnShortcutShipping)
        containerLowStock = view.findViewById(R.id.containerLowStock)
        containerRecentPicking = view.findViewById(R.id.containerRecentPicking)

        setupListeners()
        loadWarehouseData()
    }

    private fun loadWarehouseData() {
        val products = dbHelper.getAllProducts()
        val orders = dbHelper.getAllOrders()

        val totalSku = products.size
        var totalUnits = 0
        val lowStockList = mutableListOf<Product>()

        for (p in products) {
            totalUnits += p.stock
            if (p.stock <= 100) {
                lowStockList.add(p)
            }
        }

        var pendingPick = 0
        var pendingShip = 0
        var issueCount = 0

        for (o in orders) {
            when (o.status) {
                "confirmed", "pending" -> pendingPick++
                "ready_to_pick" -> pendingShip++
                "issue" -> issueCount++
            }
        }

        tvWhTotalSku.text = "$totalSku SKU"
        tvWhTotalAvailable.text = String.format("%,d Karton", totalUnits).replace(',', '.')
        tvWhPendingPicking.text = "$pendingPick Pesanan"
        tvWhPendingShipping.text = "$pendingShip Armada"
        tvWhCourierIssues.text = "$issueCount Laporan"

        renderLowStock(lowStockList)
        renderRecentPicking(orders)
    }

    private fun renderLowStock(products: List<Product>) {
        containerLowStock.removeAllViews()

        if (products.isEmpty()) {
            val tv = TextView(requireContext()).apply {
                text = "Semua persediaan stok Mayora dalam kondisi aman."
                textSize = 12f
                setTextColor(resources.getColor(R.color.emerald_600, null))
                setPadding(8, 8, 8, 8)
            }
            containerLowStock.addView(tv)
            return
        }

        for (p in products.take(4)) {
            val item = LinearLayout(requireContext()).apply {
                orientation = LinearLayout.HORIZONTAL
                setBackgroundResource(R.drawable.bg_stat_card)
                setPadding(24, 20, 24, 20)
                val params = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                )
                params.setMargins(0, 0, 0, 12)
                layoutParams = params
            }

            val tvName = TextView(requireContext()).apply {
                text = p.name
                textSize = 12f
                typeface = android.graphics.Typeface.DEFAULT_BOLD
                setTextColor(resources.getColor(R.color.slate_900, null))
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            }

            val tvStock = TextView(requireContext()).apply {
                text = "Tersedia: ${p.stock} Karton"
                textSize = 11f
                typeface = android.graphics.Typeface.DEFAULT_BOLD
                setTextColor(if (p.stock <= 50) Color.parseColor("#DC2626") else Color.parseColor("#D97706"))
            }

            item.addView(tvName)
            item.addView(tvStock)
            containerLowStock.addView(item)
        }
    }

    private fun renderRecentPicking(orders: List<Order>) {
        containerRecentPicking.removeAllViews()

        for (o in orders.take(4)) {
            val item = LinearLayout(requireContext()).apply {
                orientation = LinearLayout.VERTICAL
                setBackgroundResource(R.drawable.bg_stat_card)
                setPadding(24, 20, 24, 20)
                val params = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                )
                params.setMargins(0, 0, 0, 12)
                layoutParams = params
            }

            val topRow = LinearLayout(requireContext()).apply {
                orientation = LinearLayout.HORIZONTAL
            }

            val tvCode = TextView(requireContext()).apply {
                text = "#${o.calculation_code} • ${o.store_name ?: "Mitra Toko"}"
                textSize = 12f
                typeface = android.graphics.Typeface.DEFAULT_BOLD
                setTextColor(resources.getColor(R.color.slate_900, null))
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            }

            val tvBadge = TextView(requireContext()).apply {
                when (o.status) {
                    "delivered" -> {
                        text = "Selesai"
                        setTextColor(Color.parseColor("#059669"))
                        setBackgroundResource(R.drawable.bg_badge_emerald)
                    }
                    "shipped", "in_transit" -> {
                        text = "Di Kurir"
                        setTextColor(Color.parseColor("#D97706"))
                        setBackgroundResource(R.drawable.bg_badge_amber)
                    }
                    "ready_to_pick" -> {
                        text = "Siap Kirim"
                        setTextColor(Color.parseColor("#2563EB"))
                        setBackgroundResource(R.drawable.bg_badge_blue)
                    }
                    else -> {
                        text = "Menunggu Kemas"
                        setTextColor(Color.parseColor("#7E22CE"))
                        setBackgroundResource(R.drawable.bg_badge_purple)
                    }
                }
                textSize = 10f
                setPadding(16, 4, 16, 4)
            }

            topRow.addView(tvCode)
            topRow.addView(tvBadge)
            item.addView(topRow)

            val tvSub = TextView(requireContext()).apply {
                text = "Muatan: ${o.total_qty} Karton • Tujuan: ${o.shipping_address ?: "Kediri"}"
                textSize = 11f
                setTextColor(resources.getColor(R.color.slate_500, null))
                setPadding(0, 4, 0, 0)
            }
            item.addView(tvSub)

            containerRecentPicking.addView(item)
        }
    }

    private fun setupListeners() {
        btnShortcutPacking.setOnClickListener {
            (activity as? MainActivity)?.let { act ->
                act.findViewById<com.google.android.material.bottomnavigation.BottomNavigationView>(R.id.bottomNav)
                    ?.selectedItemId = R.id.nav_warehouse_picking
            }
        }

        btnShortcutShipping.setOnClickListener {
            (activity as? MainActivity)?.let { act ->
                act.findViewById<com.google.android.material.bottomnavigation.BottomNavigationView>(R.id.bottomNav)
                    ?.selectedItemId = R.id.nav_warehouse_shipping
            }
        }
    }
}
