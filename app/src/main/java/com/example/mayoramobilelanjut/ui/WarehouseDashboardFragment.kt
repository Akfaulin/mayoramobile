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
import com.example.mayoramobilelanjut.api.ApiClient
import com.example.mayoramobilelanjut.database.MayoraSqliteHelper
import com.example.mayoramobilelanjut.model.Order
import com.example.mayoramobilelanjut.model.Product
import com.example.mayoramobilelanjut.model.WarehousePickingResponse
import com.example.mayoramobilelanjut.model.WarehouseStockResponse
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class WarehouseDashboardFragment : Fragment() {

    private lateinit var dbHelper: MayoraSqliteHelper

    private lateinit var tvWhTotalSku: TextView
    private lateinit var tvWhTotalAvailable: TextView
    private lateinit var tvWhPendingPicking: TextView
    private lateinit var tvWhPendingShipping: TextView
    private lateinit var tvWhCourierIssues: TextView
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
        containerLowStock = view.findViewById(R.id.containerLowStock)
        containerRecentPicking = view.findViewById(R.id.containerRecentPicking)

        loadWarehouseData()
    }

    override fun onResume() {
        super.onResume()
        if (isAdded) {
            loadWarehouseData()
        }
    }

    private fun loadWarehouseData() {
        val localProducts = dbHelper.getAllProducts()
        val localOrders = dbHelper.getAllOrders()
        bindDashboardData(localProducts, localOrders)

        val ctx = context ?: return
        val api = ApiClient.getService(ctx)

        api.getWarehouseStock(perPage = 100).enqueue(object : Callback<WarehouseStockResponse> {
            override fun onResponse(call: Call<WarehouseStockResponse>, response: Response<WarehouseStockResponse>) {
                if (!isAdded) return
                val remoteProds = response.body()?.products?.data
                if (response.isSuccessful && !remoteProds.isNullOrEmpty()) {
                    api.getWarehousePicking(filter = "all", perPage = 100)
                        .enqueue(object : Callback<WarehousePickingResponse> {
                            override fun onResponse(call: Call<WarehousePickingResponse>, resp: Response<WarehousePickingResponse>) {
                                if (!isAdded) return
                                val remoteOrders = resp.body()?.orders?.data ?: localOrders
                                bindDashboardData(remoteProds, remoteOrders)
                            }

                            override fun onFailure(call: Call<WarehousePickingResponse>, t: Throwable) {}
                        })
                }
            }

            override fun onFailure(call: Call<WarehouseStockResponse>, t: Throwable) {}
        })
    }

    private fun bindDashboardData(products: List<Product>, orders: List<Order>) {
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
            val ship = o.effectiveShippingStatus
            if (o.hasDeliveryIssue) {
                issueCount++
            }
            when (ship) {
                "ready_to_ship" -> pendingShip++
                "unprocessed", "picking" -> pendingPick++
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
                when {
                    o.hasDeliveryIssue -> {
                        text = "Kendala"
                        setTextColor(Color.parseColor("#DC2626"))
                        setBackgroundResource(R.drawable.bg_badge_rose)
                    }
                    o.effectiveShippingStatus == "delivered" -> {
                        text = "Terkirim (POD)"
                        setTextColor(Color.parseColor("#059669"))
                        setBackgroundResource(R.drawable.bg_badge_emerald)
                    }
                    o.effectiveShippingStatus == "shipped" -> {
                        text = "Dalam Antaran"
                        setTextColor(Color.parseColor("#1E40AF"))
                        setBackgroundResource(R.drawable.bg_badge_blue)
                    }
                    o.effectiveShippingStatus == "ready_to_ship" -> {
                        text = "Siap Kirim"
                        setTextColor(Color.parseColor("#D97706"))
                        setBackgroundResource(R.drawable.bg_badge_amber)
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
}
