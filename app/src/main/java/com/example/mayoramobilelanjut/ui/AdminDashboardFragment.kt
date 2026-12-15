package com.example.mayoramobilelanjut.ui

import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import com.example.mayoramobilelanjut.R
import com.example.mayoramobilelanjut.api.ApiClient
import com.example.mayoramobilelanjut.database.MayoraSqliteHelper
import com.example.mayoramobilelanjut.model.AdminCourierReportResponse
import com.example.mayoramobilelanjut.model.AdminIssueTask
import com.example.mayoramobilelanjut.model.AdminOverviewResponse
import com.example.mayoramobilelanjut.model.Order
import com.example.mayoramobilelanjut.supabase.SupabaseClient
import com.example.mayoramobilelanjut.util.AudioNotificationHelper
import com.example.mayoramobilelanjut.util.FormatUtils
import com.example.mayoramobilelanjut.util.PdfReportHelper
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class AdminDashboardFragment : Fragment() {

    private lateinit var dbHelper: MayoraSqliteHelper

    private lateinit var tvAdminTotalRevenue: TextView
    private lateinit var tvAdminProfitMeta: TextView
    private lateinit var tvAdminOrdersCount: TextView
    private lateinit var tvAdminResellerCount: TextView
    private lateinit var tvAdminFleetCount: TextView

    private lateinit var tvAdminPaidSummary: TextView
    private lateinit var tvAdminUnpaidSummary: TextView
    private lateinit var tvAdminActiveShipSummary: TextView

    private lateinit var cardAdminCatatan: MaterialCardView
    private lateinit var tvAdminCatatanLabel: TextView
    private lateinit var tvAdminCatatanValue: TextView
    private lateinit var tvAdminCatatanSub: TextView
    private lateinit var layoutAdminIssuePanel: MaterialCardView
    private lateinit var tvAdminIssuePanelTitle: TextView
    private lateinit var btnCloseIssuePanel: TextView
    private lateinit var containerAdminIssuesList: LinearLayout

    private lateinit var btnAdminDownloadReport: MaterialButton
    private lateinit var btnAdminSyncCloud: MaterialButton

    private var cachedOrders: List<Order> = emptyList()
    private var cachedIssues: List<AdminIssueTask> = emptyList()
    private var showIssuePanel = true

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_admin_dashboard, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        dbHelper = MayoraSqliteHelper(requireContext())

        tvAdminTotalRevenue = view.findViewById(R.id.tvAdminTotalRevenue)
        tvAdminProfitMeta = view.findViewById(R.id.tvAdminProfitMeta)
        tvAdminOrdersCount = view.findViewById(R.id.tvAdminOrdersCount)
        tvAdminResellerCount = view.findViewById(R.id.tvAdminResellerCount)
        tvAdminFleetCount = view.findViewById(R.id.tvAdminFleetCount)

        tvAdminPaidSummary = view.findViewById(R.id.tvAdminPaidSummary)
        tvAdminUnpaidSummary = view.findViewById(R.id.tvAdminUnpaidSummary)
        tvAdminActiveShipSummary = view.findViewById(R.id.tvAdminActiveShipSummary)

        cardAdminCatatan = view.findViewById(R.id.cardAdminCatatan)
        tvAdminCatatanLabel = view.findViewById(R.id.tvAdminCatatanLabel)
        tvAdminCatatanValue = view.findViewById(R.id.tvAdminCatatanValue)
        tvAdminCatatanSub = view.findViewById(R.id.tvAdminCatatanSub)
        layoutAdminIssuePanel = view.findViewById(R.id.layoutAdminIssuePanel)
        tvAdminIssuePanelTitle = view.findViewById(R.id.tvAdminIssuePanelTitle)
        btnCloseIssuePanel = view.findViewById(R.id.btnCloseIssuePanel)
        containerAdminIssuesList = view.findViewById(R.id.containerAdminIssuesList)

        btnAdminDownloadReport = view.findViewById(R.id.btnAdminDownloadReport)
        btnAdminSyncCloud = view.findViewById(R.id.btnAdminSyncCloud)

        setupListeners()
        loadAdminData()
    }

    private fun setupListeners() {
        cardAdminCatatan.setOnClickListener {
            if (cachedIssues.isNotEmpty()) {
                showIssuePanel = !showIssuePanel
                layoutAdminIssuePanel.visibility = if (showIssuePanel) View.VISIBLE else View.GONE
            } else {
                Toast.makeText(requireContext(), "Semua pengiriman berjalan normal, tidak ada anomali.", Toast.LENGTH_SHORT).show()
            }
        }

        btnCloseIssuePanel.setOnClickListener {
            showIssuePanel = false
            layoutAdminIssuePanel.visibility = View.GONE
        }

        btnAdminDownloadReport.setOnClickListener {
            AudioNotificationHelper.playBeepSuccess()
            val pdfFile = PdfReportHelper.generateAdminReport(requireContext())
            if (pdfFile != null && pdfFile.exists()) {
                PdfReportHelper.showDownloadSuccessDialog(
                    requireContext(),
                    pdfFile,
                    "Laporan Eksekutif Manajemen Mayora"
                )
            } else {
                Toast.makeText(requireContext(), "Gagal memproses dokumen PDF.", Toast.LENGTH_SHORT).show()
            }
        }

        btnAdminSyncCloud.setOnClickListener {
            AudioNotificationHelper.playBeepSuccess()
            Toast.makeText(requireContext(), "Menyinkronkan data dengan Laravel & Supabase Cloud...", Toast.LENGTH_SHORT).show()
            loadAdminData()
        }
    }

    private fun loadAdminData() {
        val localOrders = dbHelper.getAllOrders()
        bindOrdersOverview(localOrders, null)

        val ctx = context ?: return
        val api = ApiClient.getService(ctx)

        api.getAdminOverview().enqueue(object : Callback<AdminOverviewResponse> {
            override fun onResponse(call: Call<AdminOverviewResponse>, response: Response<AdminOverviewResponse>) {
                if (!isAdded) return
                val body = response.body()
                if (response.isSuccessful && body != null) {
                    tvAdminTotalRevenue.text = FormatUtils.formatRupiah(body.total_income)
                    tvAdminProfitMeta.text = "Laba Bersih: ${FormatUtils.formatRupiah(body.net_profit)} · Order Hari Ini: ${body.today_orders}"
                    if (body.active_resellers_count > 0) {
                        tvAdminResellerCount.text = body.active_resellers_count.toString()
                    }
                    if (body.fleets_count > 0) {
                        tvAdminFleetCount.text = body.fleets_count.toString()
                    }
                }
            }

            override fun onFailure(call: Call<AdminOverviewResponse>, t: Throwable) {}
        })

        api.getAdminCourierReports(perPage = 50).enqueue(object : Callback<AdminCourierReportResponse> {
            override fun onResponse(call: Call<AdminCourierReportResponse>, response: Response<AdminCourierReportResponse>) {
                if (!isAdded) return
                val body = response.body()
                if (response.isSuccessful && body != null) {
                    val orders = body.tasks?.data ?: emptyList()
                    cachedOrders = orders
                    cachedIssues = body.issue_tasks ?: extractIssuesFromOrders(orders)
                    bindOrdersOverview(orders, body)
                } else {
                    loadSupabaseFallback(localOrders)
                }
            }

            override fun onFailure(call: Call<AdminCourierReportResponse>, t: Throwable) {
                if (!isAdded) return
                loadSupabaseFallback(localOrders)
            }
        })
    }

    private fun loadSupabaseFallback(localOrders: List<Order>) {
        val ctx = context ?: return
        SupabaseClient.fetchOrders(ctx,
            onSuccess = { remoteOrders ->
                if (!isAdded) return@fetchOrders
                val source = if (remoteOrders.isNotEmpty()) remoteOrders else localOrders
                cachedOrders = source
                cachedIssues = extractIssuesFromOrders(source)
                bindOrdersOverview(source, null)
            },
            onError = {
                if (!isAdded) return@fetchOrders
                cachedOrders = localOrders
                cachedIssues = extractIssuesFromOrders(localOrders)
                bindOrdersOverview(localOrders, null)
            }
        )
    }

    private fun extractIssuesFromOrders(orders: List<Order>): List<AdminIssueTask> {
        return orders.filter { !it.shipment?.issue_type.isNullOrEmpty() }.map { o ->
            AdminIssueTask(
                id = o.id,
                code = o.tracking_number ?: o.calculation_code ?: "ORD-${o.id}",
                store_name = o.store_name ?: "Toko Mitra",
                courier_name = o.shipment?.courier_name ?: o.courier ?: "Armada Mayora",
                fleet_plate_number = o.shipment?.fleet_plate_number,
                issue_type = o.shipment?.issue_type,
                issue_notes = o.shipment?.issue_notes
            )
        }
    }

    private fun bindOrdersOverview(orders: List<Order>, remoteReport: AdminCourierReportResponse?) {
        cachedOrders = orders
        cachedIssues = remoteReport?.issue_tasks ?: extractIssuesFromOrders(orders)

        val paidOrders = orders.filter { it.payment_status.equals("paid", true) || it.status == "confirmed" || it.status == "delivered" }
        val unpaidOrders = orders.filter { !it.payment_status.equals("paid", true) }
        val activeShip = orders.count { it.effectiveShippingStatus in listOf("packed", "ready_to_ship", "ready_to_pick", "shipped", "in_transit") }

        val sumPaid = paidOrders.sumOf { it.total }
        if (tvAdminTotalRevenue.text.toString() == "Rp 0" || remoteReport == null) {
            tvAdminTotalRevenue.text = FormatUtils.formatRupiah(sumPaid)
        }
        tvAdminOrdersCount.text = orders.size.toString()
        val distinctStores = orders.mapNotNull { it.store_name?.trim()?.takeIf { s -> s.isNotEmpty() } }.distinct().size
        tvAdminResellerCount.text = distinctStores.coerceAtLeast(1).toString()

        tvAdminPaidSummary.text = "${paidOrders.size} Transaksi · ${FormatUtils.formatRupiah(sumPaid)}"
        tvAdminUnpaidSummary.text = "${unpaidOrders.size} Transaksi"
        tvAdminActiveShipSummary.text = "$activeShip Pengantaran"

        val issueCount = remoteReport?.summary?.issues_count ?: cachedIssues.size
        if (issueCount > 0) {
            cardAdminCatatan.setCardBackgroundColor(Color.parseColor("#FEF2F2"))
            cardAdminCatatan.strokeColor = Color.parseColor("#FECACA")
            tvAdminCatatanLabel.setTextColor(Color.parseColor("#991B1B"))
            tvAdminCatatanValue.text = "$issueCount Anomali"
            tvAdminCatatanValue.setTextColor(Color.parseColor("#DC2626"))
            tvAdminCatatanSub.text = "⚠️ Ditemukan pengiriman bermasalah · Ketuk untuk sembunyikan/tampilkan"
            tvAdminCatatanSub.setTextColor(Color.parseColor("#B91C1C"))
            tvAdminIssuePanelTitle.text = "⚠️ Anomali Pengiriman (${cachedIssues.size})"
            layoutAdminIssuePanel.visibility = if (showIssuePanel && cachedIssues.isNotEmpty()) View.VISIBLE else View.GONE
        } else {
            cardAdminCatatan.setCardBackgroundColor(Color.WHITE)
            cardAdminCatatan.strokeColor = Color.parseColor("#E2E8F0")
            tvAdminCatatanLabel.setTextColor(Color.parseColor("#64748B"))
            tvAdminCatatanValue.text = "Normal"
            tvAdminCatatanValue.setTextColor(Color.parseColor("#059669"))
            tvAdminCatatanSub.text = "Semua pengantaran berjalan normal tanpa anomali"
            tvAdminCatatanSub.setTextColor(Color.parseColor("#64748B"))
            layoutAdminIssuePanel.visibility = View.GONE
        }

        renderIssuePanel()
    }

    private fun renderIssuePanel() {
        containerAdminIssuesList.removeAllViews()
        for (item in cachedIssues) {
            val row = LinearLayout(requireContext()).apply {
                orientation = LinearLayout.VERTICAL
                setBackgroundColor(Color.WHITE)
                setPadding(24, 18, 24, 18)
                val lp = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
                lp.setMargins(0, 0, 0, 10)
                layoutParams = lp
            }
            val tvHead = TextView(requireContext()).apply {
                val plate = if (!item.fleet_plate_number.isNullOrEmpty()) " (${item.fleet_plate_number})" else ""
                text = "#${item.code} • ${item.store_name}\nKurir: ${item.courier_name}$plate"
                textSize = 11.5f
                typeface = android.graphics.Typeface.DEFAULT_BOLD
                setTextColor(Color.parseColor("#0F172A"))
            }
            val tvIssue = TextView(requireContext()).apply {
                text = "⚠️ ${item.issue_type ?: "Kendala"}: ${item.issue_notes ?: "-"}"
                textSize = 11f
                setTextColor(Color.parseColor("#B91C1C"))
                setPadding(0, 4, 0, 0)
            }
            row.addView(tvHead)
            row.addView(tvIssue)
            containerAdminIssuesList.addView(row)
        }
    }
}
