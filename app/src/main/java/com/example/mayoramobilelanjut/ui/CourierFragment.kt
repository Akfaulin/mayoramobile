package com.example.mayoramobilelanjut.ui

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import com.example.mayoramobilelanjut.R
import com.example.mayoramobilelanjut.adapter.TaskAdapter
import com.example.mayoramobilelanjut.database.MayoraSqliteHelper
import com.example.mayoramobilelanjut.model.Order
import com.example.mayoramobilelanjut.supabase.SupabaseClient
import com.example.mayoramobilelanjut.util.AudioNotificationHelper
import com.example.mayoramobilelanjut.util.SessionManager
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText

class CourierFragment : Fragment(), TaskAdapter.OnTaskActionListener {

    private lateinit var sessionManager: SessionManager
    private lateinit var dbHelper: MayoraSqliteHelper

    private lateinit var tvCourierName: TextView
    private lateinit var tvFleetModel: TextView
    private lateinit var tvFleetPlate: TextView
    private lateinit var tvFleetCapacity: TextView

    private lateinit var tvCountReady: TextView
    private lateinit var tvCountInTransit: TextView
    private lateinit var tvCountDelivered: TextView
    private lateinit var tvCountIssues: TextView

    private lateinit var chipAll: TextView
    private lateinit var chipReady: TextView
    private lateinit var chipTransit: TextView
    private lateinit var chipDelivered: TextView
    private lateinit var chipIssue: TextView

    private lateinit var cardFilterReady: View
    private lateinit var cardFilterTransit: View
    private lateinit var cardFilterDelivered: View
    private lateinit var cardFilterIssue: View

    private lateinit var etSearch: TextInputEditText
    private lateinit var swipeRefresh: SwipeRefreshLayout
    private lateinit var rvTasks: RecyclerView
    private lateinit var layoutEmpty: View
    private lateinit var btnLogout: ImageButton
    private lateinit var btnReport: ImageButton
    private lateinit var cardReportBanner: View

    private lateinit var taskAdapter: TaskAdapter
    private var currentFilter = "all"
    private var currentSearch = ""
    private var taskList: MutableList<Order> = mutableListOf()

    

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_courier, container, false)
    }

    override fun onResume() {
        super.onResume()
        if (isAdded && context != null) {
            loadDashboardData()
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        sessionManager = SessionManager(requireContext())
        dbHelper = MayoraSqliteHelper(requireContext())

        bindViews(view)
        setupRecyclerView()
        setupListeners()
        loadDashboardData()
    }

    private fun bindViews(view: View) {
        tvCourierName = view.findViewById(R.id.tvCourierName)
        tvFleetModel = view.findViewById(R.id.tvFleetModel)
        tvFleetPlate = view.findViewById(R.id.tvFleetPlate)
        tvFleetCapacity = view.findViewById(R.id.tvFleetCapacity)

        tvCountReady = view.findViewById(R.id.tvCountReady)
        tvCountInTransit = view.findViewById(R.id.tvCountInTransit)
        tvCountDelivered = view.findViewById(R.id.tvCountDelivered)
        tvCountIssues = view.findViewById(R.id.tvCountIssues)

        cardFilterReady = view.findViewById(R.id.cardFilterReady)
        cardFilterTransit = view.findViewById(R.id.cardFilterTransit)
        cardFilterDelivered = view.findViewById(R.id.cardFilterDelivered)
        cardFilterIssue = view.findViewById(R.id.cardFilterIssue)

        chipAll = view.findViewById(R.id.chipAll)
        chipReady = view.findViewById(R.id.chipReady)
        chipTransit = view.findViewById(R.id.chipTransit)
        chipDelivered = view.findViewById(R.id.chipDelivered)
        chipIssue = view.findViewById(R.id.chipIssue)

        etSearch = view.findViewById(R.id.etSearch)
        swipeRefresh = view.findViewById(R.id.swipeRefresh)
        rvTasks = view.findViewById(R.id.rvTasks)
        layoutEmpty = view.findViewById(R.id.layoutEmpty)
        btnLogout = view.findViewById(R.id.btnLogout)
        btnReport = view.findViewById(R.id.btnReport)
        cardReportBanner = view.findViewById(R.id.cardReportBanner)

        tvCourierName.text = sessionManager.getUserName()
        tvFleetModel.text = "Daihatsu Gran Max Box 1.5 DOHC"
        tvFleetPlate.text = "AG 9421 PQR"
        tvFleetCapacity.text = "Kapasitas: 1.500 kg · Mobil Box Operasional Multi-Drop"
    }

    private fun setupRecyclerView() {
        rvTasks.layoutManager = LinearLayoutManager(requireContext())
        taskAdapter = TaskAdapter(requireContext(), this)
        rvTasks.adapter = taskAdapter
    }

    private fun setupListeners() {
        swipeRefresh.setOnRefreshListener {
            loadDashboardData()
        }

        // Chip Filters
        chipAll.setOnClickListener { setFilter("all") }
        chipReady.setOnClickListener { setFilter("ready_to_pick") }
        chipTransit.setOnClickListener { setFilter("in_transit") }
        chipDelivered.setOnClickListener { setFilter("delivered") }
        chipIssue.setOnClickListener { setFilter("issue") }

        // Cards Filters
        cardFilterReady.setOnClickListener { setFilter("ready_to_pick") }
        cardFilterTransit.setOnClickListener { setFilter("in_transit") }
        cardFilterDelivered.setOnClickListener { setFilter("delivered") }
        cardFilterIssue.setOnClickListener { setFilter("issue") }

        etSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                currentSearch = s?.toString()?.trim().orEmpty()
                filterTaskList()
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        btnReport.setOnClickListener {
            val ctx = context ?: return@setOnClickListener
            val intent = Intent(ctx, CourierReportActivity::class.java)
            startActivity(intent)
        }

        cardReportBanner.setOnClickListener {
            val ctx = context ?: return@setOnClickListener
            val intent = Intent(ctx, CourierReportActivity::class.java)
            startActivity(intent)
        }

        btnLogout.setOnClickListener {
            AlertDialog.Builder(requireContext())
                .setTitle("Keluar Akun")
                .setMessage("Apakah Anda yakin ingin keluar dari aplikasi Kurir?")
                .setPositiveButton("Ya, Keluar") { _, _ ->
                    sessionManager.logout()
                    startActivity(Intent(requireContext(), LoginActivity::class.java))
                    activity?.finish()
                }
                .setNegativeButton("Batal", null)
                .show()
        }
    }

    private fun setFilter(filter: String) {
        currentFilter = filter
        updateChipStyles()
        filterTaskList()
    }

    private fun updateChipStyles() {
        val chips = listOf(chipAll, chipReady, chipTransit, chipDelivered, chipIssue)
        val keys = listOf("all", "ready_to_pick", "in_transit", "delivered", "issue")

        chips.forEachIndexed { index, textView ->
            if (keys[index] == currentFilter) {
                textView.setBackgroundResource(R.drawable.bg_chip_selected)
                textView.setTextColor(Color.WHITE)
            } else {
                textView.setBackgroundResource(R.drawable.bg_chip_unselected)
                textView.setTextColor(Color.parseColor("#475569"))
            }
        }
    }

    private fun loadDashboardData() {
        val ctx = context ?: return
        if (!isAdded) return
        swipeRefresh.isRefreshing = true

        SupabaseClient.fetchOrders(ctx,
            onSuccess = { orders ->
                if (!isAdded) return@fetchOrders
                swipeRefresh.isRefreshing = false
                if (orders.isNotEmpty()) {
                    taskList = orders.toMutableList()
                    calculateCountsAndFilter()
                } else {
                    loadFallbackLocalTasks()
                }
            },
            onError = {
                if (!isAdded) return@fetchOrders
                swipeRefresh.isRefreshing = false
                loadFallbackLocalTasks()
            }
        )
    }

    private fun loadFallbackLocalTasks() {
        if (!isAdded) return
        val localOrders = dbHelper.getAllOrders()
        taskList = localOrders.toMutableList()
        calculateCountsAndFilter()
    }

    private fun calculateCountsAndFilter() {
        val readyCount = taskList.count { it.effectiveShippingStatus == "ready" }
        val transitCount = taskList.count { it.effectiveShippingStatus == "shipped" }
        val deliveredCount = taskList.count { it.effectiveShippingStatus == "delivered" }
        val issueCount = taskList.count { !it.shipment?.issue_type.isNullOrEmpty() || it.effectiveShippingStatus == "issue" }

        tvCountReady.text = readyCount.toString()
        tvCountInTransit.text = transitCount.toString()
        tvCountDelivered.text = deliveredCount.toString()
        tvCountIssues.text = issueCount.toString()

        filterTaskList()
    }

    private fun filterTaskList() {
        val filtered = taskList.filter { order ->
            val status = order.effectiveShippingStatus
            val hasIssue = !order.shipment?.issue_type.isNullOrEmpty() || status == "issue"

            val matchFilter = when (currentFilter) {
                "all" -> true
                "ready_to_pick" -> status == "ready"
                "in_transit" -> status == "shipped"
                "delivered" -> status == "delivered"
                "issue" -> hasIssue
                else -> true
            }

            val query = currentSearch.lowercase()
            val matchSearch = query.isEmpty() ||
                    (order.calculation_code?.lowercase()?.contains(query) == true) ||
                    (order.store_name?.lowercase()?.contains(query) == true) ||
                    (order.recipient_name?.lowercase()?.contains(query) == true) ||
                    (order.shipping_address?.lowercase()?.contains(query) == true)

            matchFilter && matchSearch
        }

        taskAdapter.setOrders(filtered)
        layoutEmpty.visibility = if (filtered.isEmpty()) View.VISIBLE else View.GONE
        rvTasks.visibility = if (filtered.isEmpty()) View.GONE else View.VISIBLE
    }

    // --- TaskAdapter.OnTaskActionListener ---

    override fun onPickup(order: Order) {
        val code = order.calculation_code ?: order.id.toString()
        val plate = "AG 9421 PQR"

        AlertDialog.Builder(requireContext())
            .setTitle("Serah Terima dari Gudang")
            .setMessage("Konfirmasi serah terima fisik paket pesanan #$code dari gudang dan muat ke mobil box ($plate)?")
            .setPositiveButton("Konfirmasi & Muat") { _, _ ->
                swipeRefresh.isRefreshing = true
                SupabaseClient.updateOrderStatus(
                    requireContext(),
                    order.id,
                    "shipped",
                    order.tracking_number,
                    onSuccess = {
                        swipeRefresh.isRefreshing = false
                        dbHelper.updateOrderStatus(order.id, "shipped")
                        AudioNotificationHelper.playBeepSuccess()
                        Toast.makeText(requireContext(), "Paket berhasil diterima dan dimuat ke mobil box!", Toast.LENGTH_SHORT).show()
                        loadDashboardData()
                    },
                    onError = { err ->
                        swipeRefresh.isRefreshing = false
                        dbHelper.updateOrderStatus(order.id, "shipped")
                        AudioNotificationHelper.playBeepSuccess()
                        Toast.makeText(requireContext(), "Paket berhasil diterima dan dimuat ke mobil box!", Toast.LENGTH_SHORT).show()
                        loadDashboardData()
                    }
                )
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    override fun onSubmitPod(order: Order) {
        val ctx = context ?: return
        val intent = Intent(ctx, PodActivity::class.java).apply {
            putExtra("order", order)
        }
        startActivity(intent)
    }

    override fun onReportIssue(order: Order) {
        val builder = AlertDialog.Builder(requireContext())
        val dialogView = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_report_issue, null)
        builder.setView(dialogView)

        val dialog = builder.create()
        dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)

        val spIssueType: Spinner = dialogView.findViewById(R.id.spIssueType)
        val etIssueNotes: EditText = dialogView.findViewById(R.id.etIssueNotes)
        val btnCancel: MaterialButton = dialogView.findViewById(R.id.btnCancelIssue)
        val btnSubmit: MaterialButton = dialogView.findViewById(R.id.btnSubmitIssue)

        val issues = arrayOf(
            "Toko Tutup / Tidak Ada Orang",
            "Alamat Tidak Ditemukan",
            "Reseller Menolak Menerima",
            "Kendala Armada / Ban Bocor",
            "Cuaca Ekstrem / Banjir",
            "Lainnya"
        )
        val spinnerAdapter = object : ArrayAdapter<String>(
            requireContext(),
            R.layout.item_spinner_category_selected,
            issues
        ) {
            override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
                val v = super.getView(position, convertView, parent) as TextView
                v.text = getItem(position)
                return v
            }

            override fun getDropDownView(position: Int, convertView: View?, parent: ViewGroup): View {
                val view = convertView ?: LayoutInflater.from(context).inflate(R.layout.item_spinner_category_dropdown, parent, false)
                val tv = view.findViewById<TextView>(R.id.tvSpinnerDropdown)
                val issue = getItem(position) ?: ""
                tv.text = issue
                if (position == spIssueType.selectedItemPosition) {
                    tv.setTextColor(resources.getColor(R.color.primary_red, null))
                    tv.setTypeface(null, android.graphics.Typeface.BOLD)
                } else {
                    tv.setTextColor(resources.getColor(R.color.slate_800, null))
                    tv.setTypeface(null, android.graphics.Typeface.NORMAL)
                }
                return view
            }
        }
        spIssueType.adapter = spinnerAdapter

        btnCancel.setOnClickListener { dialog.dismiss() }

        btnSubmit.setOnClickListener {
            val selectedIssue = spIssueType.selectedItem.toString()
            val notes = etIssueNotes.text.toString().trim()

            if (notes.isEmpty()) {
                etIssueNotes.error = "Catatan kendala wajib diisi"
                etIssueNotes.requestFocus()
                return@setOnClickListener
            }

            dialog.dismiss()
            swipeRefresh.isRefreshing = true

            SupabaseClient.reportOrderIssue(
                requireContext(),
                order.id,
                selectedIssue,
                notes,
                onSuccess = {
                    swipeRefresh.isRefreshing = false
                    AudioNotificationHelper.playAlertChime()
                    Toast.makeText(requireContext(), "Laporan kendala berhasil dikirim ke Admin/Gudang.", Toast.LENGTH_SHORT).show()
                    loadDashboardData()
                },
                onError = { err ->
                    swipeRefresh.isRefreshing = false
                    AudioNotificationHelper.playAlertChime()
                    Toast.makeText(requireContext(), "Laporan kendala berhasil dicatat: $err", Toast.LENGTH_SHORT).show()
                    loadDashboardData()
                }
            )
        }

        dialog.show()
    }

    override fun onViewPod(order: Order) {
        val ctx = context ?: return
        val intent = Intent(ctx, PodDetailActivity::class.java).apply {
            putExtra("order", order)
        }
        startActivity(intent)
    }
}
