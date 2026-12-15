package com.example.mayoramobilelanjut.ui

import android.app.AlertDialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.example.mayoramobilelanjut.R
import com.example.mayoramobilelanjut.api.ApiClient
import com.example.mayoramobilelanjut.database.MayoraRepository
import com.example.mayoramobilelanjut.database.MayoraSqliteHelper
import kotlinx.coroutines.launch
import com.example.mayoramobilelanjut.model.ApiResponse
import com.example.mayoramobilelanjut.model.ExpenseDto
import com.example.mayoramobilelanjut.model.FinanceSummaryResponse
import com.example.mayoramobilelanjut.model.Order
import com.example.mayoramobilelanjut.model.StoreExpenseRequest
import com.example.mayoramobilelanjut.supabase.SupabaseClient
import com.example.mayoramobilelanjut.util.AudioNotificationHelper
import com.example.mayoramobilelanjut.util.FormatUtils
import com.example.mayoramobilelanjut.util.PdfReportHelper
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class FinanceDashboardFragment : Fragment() {

    private lateinit var dbHelper: MayoraSqliteHelper
    private lateinit var repository: MayoraRepository

    private lateinit var tvFinanceIncome: TextView
    private lateinit var tvFinanceExpense: TextView
    private lateinit var tvFinanceNetProfit: TextView
    private lateinit var tvFinancePendingInvoices: TextView
    private lateinit var btnAddExpense: MaterialButton
    private lateinit var btnExportReport: MaterialButton
    private lateinit var containerIncomeOrders: LinearLayout
    private lateinit var containerExpenses: LinearLayout

    private var currentTotalIncome: Double = 0.0
    private var currentTotalExpense: Double = 0.0
    private var currentNetProfit: Double = 0.0

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_finance_dashboard, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        dbHelper = MayoraSqliteHelper(requireContext())
        repository = MayoraRepository(requireContext())

        tvFinanceIncome = view.findViewById(R.id.tvFinanceIncome)
        tvFinanceExpense = view.findViewById(R.id.tvFinanceExpense)
        tvFinanceNetProfit = view.findViewById(R.id.tvFinanceNetProfit)
        tvFinancePendingInvoices = view.findViewById(R.id.tvFinancePendingInvoices)
        btnAddExpense = view.findViewById(R.id.btnAddExpense)
        btnExportReport = view.findViewById(R.id.btnExportReport)
        containerIncomeOrders = view.findViewById(R.id.containerIncomeOrders)
        containerExpenses = view.findViewById(R.id.containerExpenses)

        loadFinanceData()

        btnAddExpense.setOnClickListener { showAddExpenseDialog() }

        btnExportReport.setOnClickListener {
            AudioNotificationHelper.playBeepSuccess()
            val pdfFile = PdfReportHelper.generateFinanceReport(
                requireContext(),
                currentTotalIncome,
                currentTotalExpense,
                currentNetProfit
            )
            if (pdfFile != null && pdfFile.exists()) {
                PdfReportHelper.showDownloadSuccessDialog(
                    requireContext(),
                    pdfFile,
                    "Laporan Keuangan & Kas Mayora"
                )
            } else {
                Toast.makeText(requireContext(), "Gagal mencetak dokumen PDF keuangan.", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun loadFinanceData() {
        viewLifecycleOwner.lifecycleScope.launch {
            val localOrders = repository.getAllOrders()
            val localExpenses = repository.getAllExpenses()
            if (!isAdded) return@launch
            bindFinanceFromLocal(localOrders, localExpenses)

            val ctx = context ?: return@launch
            ApiClient.getService(ctx).getFinanceSummary().enqueue(object : Callback<FinanceSummaryResponse> {
                override fun onResponse(call: Call<FinanceSummaryResponse>, response: Response<FinanceSummaryResponse>) {
                    if (!isAdded) return
                    val body = response.body()
                    if (response.isSuccessful && body?.summary != null) {
                        val s = body.summary
                        currentTotalIncome = s.total_income
                        currentTotalExpense = s.total_expense
                        currentNetProfit = s.net_profit
                        tvFinanceIncome.text = FormatUtils.formatRupiah(s.total_income)
                        tvFinanceExpense.text = FormatUtils.formatRupiah(s.total_expense)
                        tvFinanceNetProfit.text = FormatUtils.formatRupiah(s.net_profit)
                        tvFinancePendingInvoices.text = "${s.pending_invoices_count} Pesanan"
                        renderIncomeOrders(body.recent_income ?: emptyList())
                        renderExpenses(body.recent_expenses ?: emptyList())
                    } else {
                        loadSupabaseFinanceFallback(localExpenses)
                    }
                }

                override fun onFailure(call: Call<FinanceSummaryResponse>, t: Throwable) {
                    if (!isAdded) return
                    loadSupabaseFinanceFallback(localExpenses)
                }
            })
        }
    }

    private fun loadSupabaseFinanceFallback(localExpenses: List<ExpenseDto>) {
        val ctx = context ?: return
        SupabaseClient.fetchOrders(ctx,
            onSuccess = { remoteOrders ->
                if (!isAdded) return@fetchOrders
                if (remoteOrders.isNotEmpty()) bindFinanceFromLocal(remoteOrders, localExpenses)
            },
            onError = {}
        )
    }

    private fun bindFinanceFromLocal(orders: List<Order>, expenses: List<ExpenseDto>) {
        val paidOrders = orders.filter {
            it.payment_status.equals("paid", ignoreCase = true) || it.status.equals("confirmed", ignoreCase = true) || it.status.equals("delivered", ignoreCase = true)
        }
        val pendingCount = orders.count { !it.payment_status.equals("paid", ignoreCase = true) }

        currentTotalIncome = paidOrders.sumOf { it.total }
        currentTotalExpense = expenses.sumOf { it.amount }
        currentNetProfit = currentTotalIncome - currentTotalExpense

        tvFinanceIncome.text = FormatUtils.formatRupiah(currentTotalIncome)
        tvFinanceExpense.text = FormatUtils.formatRupiah(currentTotalExpense)
        tvFinanceNetProfit.text = FormatUtils.formatRupiah(currentNetProfit)
        tvFinancePendingInvoices.text = "$pendingCount Pesanan"

        renderIncomeOrders(paidOrders)
        renderExpenses(expenses)
    }

    private fun renderIncomeOrders(orders: List<Order>) {
        containerIncomeOrders.removeAllViews()

        if (orders.isEmpty()) {
            val tv = TextView(requireContext()).apply {
                text = "Belum ada transaksi lunas."
                textSize = 12f
                setTextColor(resources.getColor(R.color.slate_500, null))
            }
            containerIncomeOrders.addView(tv)
            return
        }

        for (o in orders.take(6)) {
            val row = LinearLayout(requireContext()).apply {
                orientation = LinearLayout.HORIZONTAL
                setBackgroundResource(R.drawable.bg_stat_card)
                setPadding(24, 18, 24, 18)
                val lp = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
                lp.setMargins(0, 0, 0, 10)
                layoutParams = lp
            }

            val leftCol = LinearLayout(requireContext()).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            }

            val tvCode = TextView(requireContext()).apply {
                text = "#${o.calculation_code ?: o.id} • ${o.store_name ?: "Toko Grosir"}"
                textSize = 12f
                typeface = android.graphics.Typeface.DEFAULT_BOLD
                setTextColor(resources.getColor(R.color.slate_900, null))
            }

            val tvMeta = TextView(requireContext()).apply {
                text = "Midtrans Verified · ${(o.created_at ?: "").take(10)}"
                textSize = 10f
                setTextColor(resources.getColor(R.color.slate_500, null))
            }

            leftCol.addView(tvCode)
            leftCol.addView(tvMeta)

            val tvAmt = TextView(requireContext()).apply {
                text = "+ ${FormatUtils.formatRupiah(o.total)}"
                textSize = 12f
                typeface = android.graphics.Typeface.DEFAULT_BOLD
                setTextColor(resources.getColor(R.color.emerald_600, null))
            }

            row.addView(leftCol)
            row.addView(tvAmt)
            containerIncomeOrders.addView(row)
        }
    }

    private fun renderExpenses(expenses: List<ExpenseDto>) {
        containerExpenses.removeAllViews()

        for (e in expenses.take(8)) {
            val row = LinearLayout(requireContext()).apply {
                orientation = LinearLayout.HORIZONTAL
                setBackgroundResource(R.drawable.bg_stat_card)
                setPadding(24, 18, 24, 18)
                val lp = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
                lp.setMargins(0, 0, 0, 10)
                layoutParams = lp
            }

            val leftCol = LinearLayout(requireContext()).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            }

            val tvTitle = TextView(requireContext()).apply {
                text = e.title
                textSize = 12f
                typeface = android.graphics.Typeface.DEFAULT_BOLD
                setTextColor(resources.getColor(R.color.slate_900, null))
            }

            val tvDate = TextView(requireContext()).apply {
                text = "${e.category} · ${e.expense_date ?: FormatUtils.getCurrentDate()}"
                textSize = 10f
                setTextColor(resources.getColor(R.color.slate_500, null))
            }

            leftCol.addView(tvTitle)
            leftCol.addView(tvDate)

            val tvCost = TextView(requireContext()).apply {
                text = "- ${FormatUtils.formatRupiah(e.amount)}"
                textSize = 12f
                typeface = android.graphics.Typeface.DEFAULT_BOLD
                setTextColor(resources.getColor(R.color.primary_red, null))
            }

            row.addView(leftCol)
            row.addView(tvCost)
            row.setOnLongClickListener {
                AlertDialog.Builder(requireContext())
                    .setTitle("Hapus Pengeluaran?")
                    .setMessage("Hapus '${e.title}' (${FormatUtils.formatRupiah(e.amount)}) menggunakan Coroutine DELETE?")
                    .setPositiveButton("Hapus") { _, _ ->
                        viewLifecycleOwner.lifecycleScope.launch {
                            repository.deleteExpense(e.id)
                            if (isAdded) {
                                Toast.makeText(requireContext(), "Pengeluaran dihapus via Coroutine!", Toast.LENGTH_SHORT).show()
                                loadFinanceData()
                            }
                        }
                    }
                    .setNegativeButton("Batal", null)
                    .show()
                true
            }
            containerExpenses.addView(row)
        }
    }

    private fun showAddExpenseDialog() {
        val container = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 24, 48, 24)
        }

        val tilTitle = TextInputLayout(requireContext(), null, com.google.android.material.R.style.Widget_MaterialComponents_TextInputLayout_OutlinedBox).apply {
            hint = "Judul Pengeluaran Operasional"
        }
        val etTitle = TextInputEditText(tilTitle.context)
        tilTitle.addView(etTitle)
        container.addView(tilTitle)

        val tilCat = TextInputLayout(requireContext(), null, com.google.android.material.R.style.Widget_MaterialComponents_TextInputLayout_OutlinedBox).apply {
            hint = "Kategori (Transportasi / Gudang / Tol)"
            setPadding(0, 12, 0, 0)
        }
        val etCat = TextInputEditText(tilCat.context).apply { setText("Operasional Distribusi") }
        tilCat.addView(etCat)
        container.addView(tilCat)

        val tilAmt = TextInputLayout(requireContext(), null, com.google.android.material.R.style.Widget_MaterialComponents_TextInputLayout_OutlinedBox).apply {
            hint = "Nominal Rupiah (Contoh: 350000)"
            setPadding(0, 12, 0, 0)
        }
        val etAmt = TextInputEditText(tilAmt.context).apply { inputType = android.text.InputType.TYPE_CLASS_NUMBER }
        tilAmt.addView(etAmt)
        container.addView(tilAmt)

        AlertDialog.Builder(requireContext())
            .setTitle("Catat Pengeluaran Operasional")
            .setView(container)
            .setPositiveButton("Simpan Kas") { _, _ ->
                val title = etTitle.text?.toString()?.trim().orEmpty()
                val category = etCat.text?.toString()?.trim().orEmpty().ifEmpty { "Operasional" }
                val amt = etAmt.text?.toString()?.trim()?.toDoubleOrNull() ?: 0.0

                if (title.isNotEmpty() && amt > 0.0) {
                    val today = FormatUtils.getCurrentDate()
                    val expense = ExpenseDto(
                        title = title,
                        category = category,
                        amount = amt,
                        expense_date = today,
                        notes = "Dicatat dari Aplikasi Mobile Finance"
                    )
                    viewLifecycleOwner.lifecycleScope.launch {
                        repository.insertExpense(expense)
                    }

                    ApiClient.getService(requireContext())
                        .storeFinanceExpense(StoreExpenseRequest(title, category, amt, today, expense.notes))
                        .enqueue(object : Callback<ApiResponse> {
                            override fun onResponse(call: Call<ApiResponse>, response: Response<ApiResponse>) {
                                if (!isAdded) return
                                AudioNotificationHelper.playBeepSuccess()
                                Toast.makeText(requireContext(), "Pengeluaran berhasil dicatat!", Toast.LENGTH_SHORT).show()
                                loadFinanceData()
                            }

                            override fun onFailure(call: Call<ApiResponse>, t: Throwable) {
                                if (!isAdded) return
                                AudioNotificationHelper.playBeepSuccess()
                                Toast.makeText(requireContext(), "Pengeluaran dicatat ke buku kas!", Toast.LENGTH_SHORT).show()
                                loadFinanceData()
                            }
                        })
                } else {
                    Toast.makeText(requireContext(), "Mohon lengkapi judul & nominal!", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Batal", null)
            .show()
    }
}
