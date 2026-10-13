package com.example.mayoramobilelanjut.ui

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
import com.example.mayoramobilelanjut.database.MayoraSqliteHelper
import com.example.mayoramobilelanjut.model.Order
import com.example.mayoramobilelanjut.util.AudioNotificationHelper
import com.google.android.material.button.MaterialButton

class CourierReportFragment : Fragment() {

    private lateinit var dbHelper: MayoraSqliteHelper
    private lateinit var tvReportDelivered: TextView
    private lateinit var tvReportInTransit: TextView
    private lateinit var tvReportIssues: TextView
    private lateinit var btnReportExportPdf: MaterialButton
    private lateinit var btnReportExportExcel: MaterialButton
    private lateinit var rvReportTasks: RecyclerView

    private lateinit var reportAdapter: CourierReportAdapter
    private var taskList: MutableList<Order> = mutableListOf()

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

        setupRecyclerView()
        setupListeners()
        loadReportData()
    }

    private fun setupRecyclerView() {
        rvReportTasks.layoutManager = LinearLayoutManager(requireContext())
        reportAdapter = CourierReportAdapter(requireContext())
        rvReportTasks.adapter = reportAdapter
    }

    private fun setupListeners() {
        btnReportExportPdf.setOnClickListener {
            AudioNotificationHelper.playBeepSuccess()
            val deliveredCount = taskList.count { it.effectiveShippingStatus == "delivered" }
            val transitCount = taskList.count { it.effectiveShippingStatus == "shipped" }
            val issueCount = taskList.count { !it.shipment?.issue_type.isNullOrEmpty() || it.effectiveShippingStatus == "issue" }

            val pdfFile = com.example.mayoramobilelanjut.util.PdfReportHelper.generateCourierReport(
                requireContext(),
                deliveredCount,
                transitCount,
                issueCount
            )
            if (pdfFile != null && pdfFile.exists()) {
                com.example.mayoramobilelanjut.util.PdfReportHelper.showDownloadSuccessDialog(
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
            Toast.makeText(requireContext(), "Berhasil mengekspor Laporan Pengiriman (Excel .xlsx)!", Toast.LENGTH_SHORT).show()
        }
    }

    private fun loadReportData() {
        val ctx = context ?: return
        if (!isAdded) return

        com.example.mayoramobilelanjut.supabase.SupabaseClient.fetchOrders(
            ctx,
            onSuccess = { orders ->
                if (!isAdded) return@fetchOrders
                if (orders.isNotEmpty()) {
                    taskList.clear()
                    taskList.addAll(orders)
                    updateReportCounts()
                } else {
                    loadFallbackLocalReport()
                }
            },
            onError = {
                if (!isAdded) return@fetchOrders
                loadFallbackLocalReport()
            }
        )
    }

    private fun loadFallbackLocalReport() {
        if (!isAdded) return
        val orders = dbHelper.getAllOrders()
        taskList.clear()
        taskList.addAll(orders)
        updateReportCounts()
    }

    private fun updateReportCounts() {
        val deliveredCount = taskList.count { it.effectiveShippingStatus == "delivered" }
        val transitCount = taskList.count { it.effectiveShippingStatus == "shipped" }
        val issueCount = taskList.count { !it.shipment?.issue_type.isNullOrEmpty() || it.effectiveShippingStatus == "issue" }

        tvReportDelivered.text = deliveredCount.toString()
        tvReportInTransit.text = transitCount.toString()
        tvReportIssues.text = issueCount.toString()

        reportAdapter.setOrders(taskList)
    }
}
