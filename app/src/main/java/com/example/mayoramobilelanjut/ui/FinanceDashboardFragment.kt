package com.example.mayoramobilelanjut.ui

import android.app.AlertDialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.LinearLayout
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import com.example.mayoramobilelanjut.R
import com.example.mayoramobilelanjut.database.MayoraSqliteHelper
import com.example.mayoramobilelanjut.model.Order
import com.example.mayoramobilelanjut.util.AudioNotificationHelper
import com.example.mayoramobilelanjut.util.FormatUtils
import com.example.mayoramobilelanjut.util.WhatsAppHelper
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText

class FinanceDashboardFragment : Fragment() {

    private lateinit var dbHelper: MayoraSqliteHelper

    private lateinit var tvFinanceIncome: TextView
    private lateinit var tvFinanceExpense: TextView
    private lateinit var tvFinanceNetProfit: TextView
    private lateinit var tvFinancePendingInvoices: TextView
    private lateinit var btnAddExpense: MaterialButton
    private lateinit var btnExportReport: MaterialButton
    private lateinit var containerIncomeOrders: LinearLayout
    private lateinit var containerExpenses: LinearLayout

    private var totalExpenseAmount: Double = 12350000.0

    private val localExpenses = mutableListOf(
        ExpenseItem("BBM Armada Box Isuzu AG 8924 MYR", "Operasional Armada", 850000.0, "2026-10-12"),
        ExpenseItem("BBM Mobil Box Gran Max AG 9421 PQR", "Operasional Armada", 450000.0, "2026-10-11"),
        ExpenseItem("Lakban, Kardus & Bubble Wrap Packing", "Logistik Gudang", 1250000.0, "2026-10-10"),
        ExpenseItem("Pemeliharaan Cold Chain IoT Hub", "Maintenance", 1800000.0, "2026-10-09")
    )

    data class ExpenseItem(val title: String, val category: String, val amount: Double, val date: String)

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_finance_dashboard, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        dbHelper = MayoraSqliteHelper(requireContext())

        tvFinanceIncome = view.findViewById(R.id.tvFinanceIncome)
        tvFinanceExpense = view.findViewById(R.id.tvFinanceExpense)
        tvFinanceNetProfit = view.findViewById(R.id.tvFinanceNetProfit)
        tvFinancePendingInvoices = view.findViewById(R.id.tvFinancePendingInvoices)
        btnAddExpense = view.findViewById(R.id.btnAddExpense)
        btnExportReport = view.findViewById(R.id.btnExportReport)
        containerIncomeOrders = view.findViewById(R.id.containerIncomeOrders)
        containerExpenses = view.findViewById(R.id.containerExpenses)

        setupListeners()
        loadFinanceData()
    }

    private fun loadFinanceData() {
        val orders = dbHelper.getAllOrders()

        var paidTotal = 0.0
        var pendingCount = 0

        for (o in orders) {
            if (o.payment_status == "paid") {
                paidTotal += o.total
            } else {
                pendingCount++
            }
        }

        // Baseline + dynamic paid orders
        val displayIncome = if (paidTotal > 0) paidTotal + 42000000.0 else 48650000.0
        val netProfit = displayIncome - totalExpenseAmount

        tvFinanceIncome.text = FormatUtils.formatRupiah(displayIncome)
        tvFinanceExpense.text = FormatUtils.formatRupiah(totalExpenseAmount)
        tvFinanceNetProfit.text = FormatUtils.formatRupiah(netProfit)
        tvFinancePendingInvoices.text = "$pendingCount Pesanan"

        renderIncomeOrders(orders.filter { it.payment_status == "paid" })
        renderExpenses()
    }

    private fun renderIncomeOrders(orders: List<Order>) {
        containerIncomeOrders.removeAllViews()

        if (orders.isEmpty()) {
            val emptyTv = TextView(requireContext()).apply {
                text = "Belum ada transaksi pembayaran lunas baru."
                textSize = 12f
                setTextColor(resources.getColor(R.color.slate_400, null))
                setPadding(8, 12, 8, 12)
            }
            containerIncomeOrders.addView(emptyTv)
            return
        }

        for (order in orders.take(5)) {
            val card = LayoutInflater.from(requireContext()).inflate(R.layout.item_warehouse_order, containerIncomeOrders, false)
            val tvCode = card.findViewById<TextView>(R.id.tvWhOrderCode)
            val tvStatus = card.findViewById<TextView>(R.id.tvWhOrderStatus)
            val tvStore = card.findViewById<TextView>(R.id.tvWhStoreName)
            val tvAddress = card.findViewById<TextView>(R.id.tvWhAddress)
            val tvQty = card.findViewById<TextView>(R.id.tvWhQty)
            val btnAction = card.findViewById<MaterialButton>(R.id.btnWhAction)

            tvCode.text = "#${order.calculation_code}"
            tvStatus.text = "Lunas (Midtrans)"
            tvStatus.setTextColor(resources.getColor(R.color.emerald_600, null))
            tvStatus.setBackgroundResource(R.drawable.bg_badge_emerald)
            tvStore.text = order.store_name ?: "Mitra Grosir Mayora"
            tvAddress.text = "Metode: Virtual Account Bank - " + (order.created_at ?: "Baru Saja")
            tvQty.text = "Total Bayar: ${FormatUtils.formatRupiah(order.total)}"

            btnAction.text = "Kirim Invoice WA"
            btnAction.setBackgroundColor(resources.getColor(R.color.primary_red, null))
            btnAction.setOnClickListener {
                AudioNotificationHelper.playBeepSuccess()
                WhatsAppHelper.sendInvoiceNotification(requireContext(), order, order.recipient_phone)
            }

            containerIncomeOrders.addView(card)
        }
    }

    private fun renderExpenses() {
        containerExpenses.removeAllViews()

        for (exp in localExpenses) {
            val view = LinearLayout(requireContext()).apply {
                orientation = LinearLayout.VERTICAL
                setBackgroundResource(R.drawable.bg_stat_card)
                setPadding(32, 24, 32, 24)
                val params = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                )
                params.setMargins(0, 0, 0, 16)
                layoutParams = params
            }

            val topRow = LinearLayout(requireContext()).apply {
                orientation = LinearLayout.HORIZONTAL
            }

            val tvTitle = TextView(requireContext()).apply {
                text = exp.title
                textSize = 12f
                typeface = android.graphics.Typeface.DEFAULT_BOLD
                setTextColor(resources.getColor(R.color.slate_900, null))
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            }

            val tvAmount = TextView(requireContext()).apply {
                text = FormatUtils.formatRupiah(exp.amount)
                textSize = 12f
                typeface = android.graphics.Typeface.DEFAULT_BOLD
                setTextColor(resources.getColor(R.color.amber_600, null))
            }

            topRow.addView(tvTitle)
            topRow.addView(tvAmount)
            view.addView(topRow)

            val tvSub = TextView(requireContext()).apply {
                text = "${exp.category} • Tanggal: ${exp.date}"
                textSize = 10f
                setTextColor(resources.getColor(R.color.slate_500, null))
                setPadding(0, 4, 0, 0)
            }
            view.addView(tvSub)

            containerExpenses.addView(view)
        }
    }

    private fun setupListeners() {
        btnAddExpense.setOnClickListener {
            showAddExpenseDialog()
        }

        btnExportReport.setOnClickListener {
            AudioNotificationHelper.playBeepSuccess()
            val orders = dbHelper.getAllOrders()
            var paidTotal = 0.0
            for (o in orders) {
                if (o.payment_status == "paid") paidTotal += o.total
            }
            val displayIncome = if (paidTotal > 0) paidTotal + 42000000.0 else 48650000.0
            val netProfit = displayIncome - totalExpenseAmount

            val pdfFile = com.example.mayoramobilelanjut.util.PdfReportHelper.generateFinanceReport(
                requireContext(),
                displayIncome,
                totalExpenseAmount,
                netProfit
            )
            if (pdfFile != null && pdfFile.exists()) {
                com.example.mayoramobilelanjut.util.PdfReportHelper.showDownloadSuccessDialog(
                    requireContext(),
                    pdfFile,
                    "Laporan Keuangan Mayora"
                )
            } else {
                Toast.makeText(requireContext(), "Gagal membuat dokumen PDF laporan keuangan.", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun showAddExpenseDialog() {
        val container = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 24, 48, 24)
        }

        val spCategory = Spinner(requireContext()).apply {
            val categories = arrayOf("Operasional Armada Mobil Box", "Logistik & Packing Gudang", "Pemeliharaan & Listrik IoT", "Gaji & Uang Jalan Kurir", "Lain-lain")
            adapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_dropdown_item, categories)
        }
        container.addView(spCategory)

        val tilTitle = com.google.android.material.textfield.TextInputLayout(requireContext(), null, com.google.android.material.R.style.Widget_MaterialComponents_TextInputLayout_OutlinedBox).apply {
            hint = "Keterangan Pengeluaran"
            setPadding(0, 16, 0, 0)
        }
        val etTitle = TextInputEditText(tilTitle.context)
        tilTitle.addView(etTitle)
        container.addView(tilTitle)

        val tilAmount = com.google.android.material.textfield.TextInputLayout(requireContext(), null, com.google.android.material.R.style.Widget_MaterialComponents_TextInputLayout_OutlinedBox).apply {
            hint = "Nominal Biaya (Rp)"
            setPadding(0, 16, 0, 0)
        }
        val etAmount = TextInputEditText(tilAmount.context).apply {
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
        }
        tilAmount.addView(etAmount)
        container.addView(tilAmount)

        AlertDialog.Builder(requireContext())
            .setTitle("Catat Pengeluaran Baru")
            .setView(container)
            .setPositiveButton("Simpan") { _, _ ->
                val title = etTitle.text?.toString()?.trim() ?: ""
                val amountStr = etAmount.text?.toString()?.trim() ?: ""
                val amount = amountStr.toDoubleOrNull() ?: 0.0

                if (title.isNotEmpty() && amount > 0) {
                    val cat = spCategory.selectedItem.toString()
                    localExpenses.add(0, ExpenseItem(title, cat, amount, "Hari ini"))
                    totalExpenseAmount += amount
                    loadFinanceData()
                    AudioNotificationHelper.playBeepSuccess()
                    Toast.makeText(requireContext(), "Pengeluaran Rp ${amount.toLong()} berhasil dicatat!", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(requireContext(), "Mohon isi keterangan dan nominal valid!", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Batal", null)
            .show()
    }
}
