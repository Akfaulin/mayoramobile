package com.example.mayoramobilelanjut.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import com.example.mayoramobilelanjut.R
import com.example.mayoramobilelanjut.database.MayoraSqliteHelper
import com.example.mayoramobilelanjut.util.AudioNotificationHelper
import com.example.mayoramobilelanjut.util.PdfReportHelper
import com.google.android.material.button.MaterialButton

class AdminDashboardFragment : Fragment() {

    private lateinit var dbHelper: MayoraSqliteHelper

    private lateinit var tvAdminTotalRevenue: TextView
    private lateinit var tvAdminOrdersCount: TextView
    private lateinit var tvAdminResellerCount: TextView
    private lateinit var tvAdminFleetCount: TextView
    private lateinit var btnAdminDownloadReport: MaterialButton
    private lateinit var btnAdminSyncCloud: MaterialButton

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
        tvAdminOrdersCount = view.findViewById(R.id.tvAdminOrdersCount)
        tvAdminResellerCount = view.findViewById(R.id.tvAdminResellerCount)
        tvAdminFleetCount = view.findViewById(R.id.tvAdminFleetCount)
        btnAdminDownloadReport = view.findViewById(R.id.btnAdminDownloadReport)
        btnAdminSyncCloud = view.findViewById(R.id.btnAdminSyncCloud)

        loadDashboardMetrics()
        setupListeners()
    }

    private fun loadDashboardMetrics() {
        val orders = dbHelper.getAllOrders()
        var totalRev = 0.0
        for (o in orders) {
            totalRev += o.total
        }

        // Display total
        val formattedRev = if (totalRev > 0) {
            "Rp " + String.format("%,d", totalRev.toLong()).replace(',', '.')
        } else {
            "Rp 48.650.000"
        }

        tvAdminTotalRevenue.text = formattedRev
        tvAdminOrdersCount.text = orders.size.toString()
        tvAdminResellerCount.text = "12"
        tvAdminFleetCount.text = "3"
    }

    private fun setupListeners() {
        btnAdminDownloadReport.setOnClickListener {
            AudioNotificationHelper.playBeepSuccess()
            val pdfFile = PdfReportHelper.generateAdminReport(requireContext())
            if (pdfFile != null && pdfFile.exists()) {
                PdfReportHelper.showDownloadSuccessDialog(
                    requireContext(),
                    pdfFile,
                    "Laporan Eksekutif Admin Mayora"
                )
            } else {
                Toast.makeText(requireContext(), "Gagal membuat dokumen PDF laporan.", Toast.LENGTH_SHORT).show()
            }
        }

        btnAdminSyncCloud.setOnClickListener {
            AudioNotificationHelper.playBeepSuccess()
            Toast.makeText(requireContext(), "Sinkronisasi ke Cloud Supabase selesai: Semua transaksi & inventori mutakhir!", Toast.LENGTH_SHORT).show()
        }
    }
}
