package com.example.mayoramobilelanjut.ui

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.mayoramobilelanjut.R
import com.example.mayoramobilelanjut.adapter.CourierReportAdapter
import com.example.mayoramobilelanjut.adapter.ReportCustomerAdapter
import com.example.mayoramobilelanjut.adapter.ReportDailyAdapter
import com.example.mayoramobilelanjut.adapter.ReportProductAdapter
import com.example.mayoramobilelanjut.api.ApiClient
import com.example.mayoramobilelanjut.database.MayoraSqliteHelper
import com.example.mayoramobilelanjut.model.CourierReportResponse
import com.example.mayoramobilelanjut.model.Order
import com.example.mayoramobilelanjut.model.ReportCustomerItem
import com.example.mayoramobilelanjut.model.ReportDailyItem
import com.example.mayoramobilelanjut.model.ReportDestinationItem
import com.example.mayoramobilelanjut.model.ReportProductItem
import com.example.mayoramobilelanjut.supabase.SupabaseClient
import com.example.mayoramobilelanjut.util.AudioNotificationHelper
import com.example.mayoramobilelanjut.util.PdfReportHelper
import com.google.android.material.button.MaterialButton
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class CourierReportFragment : Fragment() {

    private lateinit var dbHelper: MayoraSqliteHelper
    private lateinit var tvReportDelivered: TextView
    private lateinit var tvReportInTransit: TextView
    private lateinit var tvReportIssues: TextView
    private lateinit var btnReportExportPdf: MaterialButton
    private lateinit var btnReportExportExcel: MaterialButton
    private lateinit var rvReportTasks: RecyclerView

    private lateinit var tabOrders: TextView
    private lateinit var tabDaily: TextView
    private lateinit var tabProducts: TextView
    private lateinit var tabCustomers: TextView

    private lateinit var reportAdapter: CourierReportAdapter
    private lateinit var dailyAdapter: ReportDailyAdapter
    private lateinit var productAdapter: ReportProductAdapter
    private lateinit var customerAdapter: ReportCustomerAdapter

    private var activeTab = "orders"
    private var taskList: MutableList<Order> = mutableListOf()
    private var dailyList: List<ReportDailyItem> = emptyList()
    private var productList: List<ReportProductItem> = emptyList()
    private var customerList: List<ReportCustomerItem> = emptyList()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_courier_report, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        dbHelper = MayoraSqliteHelper(requireContext())

        tvReportDelivered = view.findViewById(R.id.tvReportDelivered)
        tvReportInTransit = view.findViewById(R.id.tvReportInTransit)
        tvReportIssues = view.findViewById(R.id.tvReportIssues)
        btnReportExportPdf = view.findViewById(R.id.btnReportExportPdf)
        btnReportExportExcel = view.findViewById(R.id.btnReportExportExcel)
        rvReportTasks = view.findViewById(R.id.rvReportTasks)

        tabOrders = view.findViewById(R.id.tabFragReportOrders)
        tabDaily = view.findViewById(R.id.tabFragReportDaily)
        tabProducts = view.findViewById(R.id.tabFragReportProducts)
        tabCustomers = view.findViewById(R.id.tabFragReportCustomers)

        setupRecyclerView()
        setupListeners()
        updateTabStyles()
        loadReportData()
    }

    private fun setupRecyclerView() {
        rvReportTasks.layoutManager = LinearLayoutManager(requireContext())
        reportAdapter = CourierReportAdapter(requireContext())
        dailyAdapter = ReportDailyAdapter(requireContext())
        productAdapter = ReportProductAdapter()
        customerAdapter = ReportCustomerAdapter(requireContext())
        rvReportTasks.adapter = reportAdapter
    }

    private fun setupListeners() {
        tabOrders.setOnClickListener { switchTab("orders") }
        tabDaily.setOnClickListener { switchTab("daily") }
        tabProducts.setOnClickListener { switchTab("products") }
        tabCustomers.setOnClickListener { switchTab("customers") }

        btnReportExportPdf.setOnClickListener {
            AudioNotificationHelper.playBeepSuccess()
            val deliveredCount = taskList.count { it.effectiveShippingStatus == "delivered" }
            val activeCount = taskList.count { it.effectiveShippingStatus != "delivered" }
            val issueCount = taskList.count { !it.shipment?.issue_type.isNullOrEmpty() || it.effectiveShippingStatus == "issue" }

            val pdfFile = PdfReportHelper.generateCourierReport(
                requireContext(),
                deliveredCount,
                activeCount,
                issueCount
            )
            if (pdfFile != null && pdfFile.exists()) {
                PdfReportHelper.showDownloadSuccessDialog(
                    requireContext(),
                    pdfFile,
                    "Laporan Pengiriman Kurir Mayora"
                )
            } else {
                Toast.makeText(requireContext(), "Gagal membuat dokumen PDF laporan kurir.", Toast.LENGTH_SHORT).show()
            }
        }

        btnReportExportExcel.setOnClickListener {
            AudioNotificationHelper.playBeepSuccess()
            startActivity(Intent(requireContext(), CourierReportActivity::class.java))
        }
    }

    private fun switchTab(tab: String) {
        activeTab = tab
        updateTabStyles()
        renderActiveTab()
    }

    private fun updateTabStyles() {
        val selectedBg = R.drawable.bg_chip_selected
        val unselectedBg = android.R.color.transparent
        val activeColor = Color.WHITE
        val inactiveColor = Color.parseColor("#334155")

        val map = mapOf(
            "orders" to tabOrders,
            "daily" to tabDaily,
            "products" to tabProducts,
            "customers" to tabCustomers
        )
        for ((k, tv) in map) {
            tv.setBackgroundResource(if (activeTab == k) selectedBg else unselectedBg)
            tv.setTextColor(if (activeTab == k) activeColor else inactiveColor)
        }
    }

    private fun loadReportData() {
        val ctx = context ?: return
        if (!isAdded) return

        ApiClient.getService(ctx).getCourierReport().enqueue(object : Callback<CourierReportResponse> {
            override fun onResponse(call: Call<CourierReportResponse>, response: Response<CourierReportResponse>) {
                if (!isAdded) return
                if (response.isSuccessful && response.body() != null) {
                    val body = response.body()!!
                    val orders = body.tasks?.data ?: emptyList()
                    taskList.clear()
                    taskList.addAll(orders)
                    dailyList = body.by_daily ?: computeDaily(orders)
                    productList = body.by_products ?: computeProducts(orders)
                    customerList = body.by_customers ?: computeCustomers(orders)
                    updateReportCounts()
                } else {
                    loadFallbackSupabaseOrLocal()
                }
            }

            override fun onFailure(call: Call<CourierReportResponse>, t: Throwable) {
                if (!isAdded) return
                loadFallbackSupabaseOrLocal()
            }
        })
    }

    private fun loadFallbackSupabaseOrLocal() {
        val ctx = context ?: return
        val localOrders = dbHelper.getAllOrders()
        SupabaseClient.fetchOrders(
            ctx,
            onSuccess = { orders ->
                if (!isAdded) return@fetchOrders
                val source = if (orders.isNotEmpty()) orders else localOrders
                taskList.clear()
                taskList.addAll(source)
                dailyList = computeDaily(source)
                productList = computeProducts(source)
                customerList = computeCustomers(source)
                updateReportCounts()
            },
            onError = {
                if (!isAdded) return@fetchOrders
                taskList.clear()
                taskList.addAll(localOrders)
                dailyList = computeDaily(localOrders)
                productList = computeProducts(localOrders)
                customerList = computeCustomers(localOrders)
                updateReportCounts()
            }
        )
    }

    private fun updateReportCounts() {
        val deliveredCount = taskList.count { it.effectiveShippingStatus == "delivered" }
        val activeCount = taskList.count { it.effectiveShippingStatus != "delivered" }
        val issueCount = taskList.count { !it.shipment?.issue_type.isNullOrEmpty() || it.effectiveShippingStatus == "issue" }

        tvReportDelivered.text = deliveredCount.toString()
        tvReportInTransit.text = activeCount.toString()
        tvReportIssues.text = issueCount.toString()

        renderActiveTab()
    }

    private fun renderActiveTab() {
        when (activeTab) {
            "daily" -> {
                rvReportTasks.adapter = dailyAdapter
                dailyAdapter.setItems(dailyList)
            }
            "products" -> {
                rvReportTasks.adapter = productAdapter
                productAdapter.setProducts(productList)
            }
            "customers" -> {
                rvReportTasks.adapter = customerAdapter
                customerAdapter.setCustomers(customerList)
            }
            else -> {
                rvReportTasks.adapter = reportAdapter
                reportAdapter.setOrders(taskList)
            }
        }
    }

    private fun computeProducts(orders: List<Order>): List<ReportProductItem> {
        val map = mutableMapOf<Long, ReportProductItem>()
        for (o in orders) {
            val store = o.store_name ?: "Toko Reseller"
            o.items?.forEach { item ->
                val ex = map[item.product_id]
                val stores = (ex?.stores ?: emptyList()).toMutableList()
                if (!stores.contains(store)) stores.add(store)
                map[item.product_id] = ReportProductItem(
                    product_id = item.product_id,
                    name = item.product?.name ?: "Produk Mayora",
                    sku = item.product?.sku ?: "SKU-${item.product_id}",
                    total_qty = (ex?.total_qty ?: 0) + item.quantity,
                    orders_count = (ex?.orders_count ?: 0) + 1,
                    stores = stores
                )
            }
        }
        return map.values.sortedByDescending { it.total_qty }
    }

    private fun computeCustomers(orders: List<Order>): List<ReportCustomerItem> {
        val map = mutableMapOf<String, ReportCustomerItem>()
        for (o in orders) {
            val store = o.store_name ?: "Toko Reseller"
            val addr = o.shipping_address ?: "-"
            val key = "$store-$addr".lowercase()
            val ex = map[key]
            val codes = (ex?.order_codes ?: emptyList()).toMutableList()
            val code = o.calculation_code ?: "#${o.id}"
            if (!codes.contains(code)) codes.add(code)
            val pMap = (ex?.products_summary ?: emptyMap()).toMutableMap()
            o.items?.forEach { pMap[it.product?.name ?: "Produk Mayora"] = (pMap[it.product?.name ?: "Produk Mayora"] ?: 0) + it.quantity }

            map[key] = ReportCustomerItem(
                store_name = store,
                customer_name = o.recipient_name ?: "-",
                address = addr,
                phone = o.recipient_phone ?: "",
                total_orders = (ex?.total_orders ?: 0) + 1,
                total_qty = (ex?.total_qty ?: 0) + (if (o.total_qty > 0) o.total_qty else 1),
                order_codes = codes,
                products_summary = pMap,
                status = o.effectiveShippingStatus,
                delivered_at = o.delivered_at
            )
        }
        return map.values.sortedByDescending { it.total_qty }
    }

    private fun computeDaily(orders: List<Order>): List<ReportDailyItem> {
        val map = mutableMapOf<String, MutableList<Order>>()
        for (o in orders) {
            val dk = (o.delivered_at ?: o.shipped_at ?: o.packed_at ?: o.created_at ?: "2026-11-26").take(10)
            map.getOrPut(dk) { mutableListOf() }.add(o)
        }
        return map.entries.map { (dk, list) ->
            ReportDailyItem(
                date = dk,
                formatted_date = "Rute Pengantaran $dk",
                day_name = "Hari",
                total_orders = list.size,
                total_qty = list.sumOf { if (it.total_qty > 0) it.total_qty else 1 },
                total_stores = list.mapNotNull { it.store_name }.distinct().size.coerceAtLeast(1),
                destinations = list.map { o ->
                    val raw = o.delivered_at ?: o.shipped_at ?: o.created_at ?: "14:00"
                    val timeStr = if (raw.contains("T")) raw.substringAfter("T").take(5) else if (raw.contains(" ")) raw.substringAfter(" ").take(5) else "14:00"
                    ReportDestinationItem(
                        order_code = o.calculation_code ?: "ORD-${o.id}",
                        store_name = o.store_name ?: "Toko Reseller",
                        customer_name = o.recipient_name ?: "-",
                        address = o.shipping_address ?: "-",
                        phone = o.recipient_phone ?: "-",
                        qty = if (o.total_qty > 0) o.total_qty else 1,
                        weight_kg = o.package_weight,
                        status = o.effectiveShippingStatus,
                        delivery_time = timeStr,
                        fleet_plate = o.shipment?.fleet_plate_number ?: "AG 9421 PQR"
                    )
                }
            )
        }.sortedByDescending { it.date }
    }
}
