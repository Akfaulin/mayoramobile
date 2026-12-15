package com.example.mayoramobilelanjut.ui

import android.app.AlertDialog
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.CheckBox
import android.widget.EditText
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.cardview.widget.CardView
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import com.example.mayoramobilelanjut.R
import com.example.mayoramobilelanjut.adapter.TaskAdapter
import com.example.mayoramobilelanjut.api.ApiClient
import com.example.mayoramobilelanjut.database.MayoraSqliteHelper
import com.example.mayoramobilelanjut.model.ApiResponse
import com.example.mayoramobilelanjut.model.CourierDashboardResponse
import com.example.mayoramobilelanjut.model.IssueRequest
import com.example.mayoramobilelanjut.model.Order
import com.example.mayoramobilelanjut.model.StoreGroup
import com.example.mayoramobilelanjut.model.TaskResponse
import com.example.mayoramobilelanjut.supabase.SupabaseClient
import com.example.mayoramobilelanjut.util.AudioNotificationHelper
import com.example.mayoramobilelanjut.util.IntentDataCache
import com.example.mayoramobilelanjut.util.SessionManager
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class CourierFragment : Fragment(), TaskAdapter.OnTaskActionListener {

    private lateinit var dbHelper: MayoraSqliteHelper
    private lateinit var sessionManager: SessionManager

    private lateinit var topBarLayout: View
    private lateinit var tvCourierName: TextView
    private lateinit var tvFleetModel: TextView
    private lateinit var tvFleetPlate: TextView
    private lateinit var tvFleetCapacity: TextView
    private lateinit var tvCountReady: TextView
    private lateinit var tvCountDelivered: TextView
    private lateinit var tvCountIssues: TextView
    private var tvCountInTransit: TextView? = null

    private lateinit var cardFilterReady: View
    private lateinit var cardFilterDelivered: View
    private lateinit var cardFilterIssue: View
    private var cardFilterTransit: View? = null

    private lateinit var chipAll: TextView
    private lateinit var chipReady: TextView
    private var chipTransit: TextView? = null
    private lateinit var chipDelivered: TextView
    private lateinit var chipIssue: TextView

    private lateinit var etSearch: TextInputEditText
    private lateinit var swipeRefresh: SwipeRefreshLayout
    private lateinit var rvTasks: RecyclerView
    private lateinit var layoutEmpty: View
    private lateinit var btnLogout: ImageButton
    private lateinit var btnReport: ImageButton
    private lateinit var cardReportBanner: View

    private lateinit var layoutSelectAll: View
    private lateinit var cbSelectAll: CheckBox
    private lateinit var tvSelectAllLabel: TextView
    private lateinit var tvSelectAllCount: TextView
    private lateinit var cardBulkAction: CardView
    private lateinit var tvBulkSelectedCount: TextView
    private lateinit var btnCancelSelection: TextView
    private lateinit var btnBulkPickup: MaterialButton

    private lateinit var taskAdapter: TaskAdapter
    private var allRawOrders: List<Order> = emptyList()
    private var currentFilter = "all"
    private var currentSearch = ""

    private val podLauncher: ActivityResultLauncher<Intent> = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == android.app.Activity.RESULT_OK) {
            loadDashboardData()
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_courier, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        dbHelper = MayoraSqliteHelper(requireContext())
        sessionManager = SessionManager(requireContext())

        initViews(view)
        setupEvents()
        updateChipsUI()
        loadDashboardData()
    }

    override fun onResume() {
        super.onResume()
        if (isAdded) {
            loadDashboardData()
        }
    }

    private fun initViews(view: View) {
        topBarLayout = view.findViewById(R.id.topBarLayout)
        tvCourierName = view.findViewById(R.id.tvCourierName)
        tvFleetModel = view.findViewById(R.id.tvFleetModel)
        tvFleetPlate = view.findViewById(R.id.tvFleetPlate)
        tvFleetCapacity = view.findViewById(R.id.tvFleetCapacity)

        tvCountReady = view.findViewById(R.id.tvCountReady)
        tvCountDelivered = view.findViewById(R.id.tvCountDelivered)
        tvCountIssues = view.findViewById(R.id.tvCountIssues)
        tvCountInTransit = view.findViewById(R.id.tvCountInTransit)

        cardFilterReady = view.findViewById(R.id.cardFilterReady)
        cardFilterDelivered = view.findViewById(R.id.cardFilterDelivered)
        cardFilterIssue = view.findViewById(R.id.cardFilterIssue)
        cardFilterTransit = view.findViewById(R.id.cardFilterTransit)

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

        layoutSelectAll = view.findViewById(R.id.layoutSelectAll)
        cbSelectAll = view.findViewById(R.id.cbSelectAll)
        tvSelectAllLabel = view.findViewById(R.id.tvSelectAllLabel)
        tvSelectAllCount = view.findViewById(R.id.tvSelectAllCount)
        cardBulkAction = view.findViewById(R.id.cardBulkAction)
        tvBulkSelectedCount = view.findViewById(R.id.tvBulkSelectedCount)
        btnCancelSelection = view.findViewById(R.id.btnCancelSelection)
        btnBulkPickup = view.findViewById(R.id.btnBulkPickup)

        tvCourierName.text = sessionManager.getUserName()

        // Aksi kurir 1x: hide transit chip/card completely
        chipTransit?.visibility = View.GONE
        cardFilterTransit?.visibility = View.GONE

        rvTasks.layoutManager = LinearLayoutManager(requireContext())
        taskAdapter = TaskAdapter(requireContext(), this)
        rvTasks.adapter = taskAdapter
    }

    private fun setupEvents() {
        swipeRefresh.setOnRefreshListener { loadDashboardData() }

        topBarLayout.setOnLongClickListener {
            showServerConfigDialog()
            true
        }

        btnReport.setOnClickListener {
            startActivity(Intent(requireContext(), CourierReportActivity::class.java))
        }

        cardReportBanner.setOnClickListener {
            startActivity(Intent(requireContext(), CourierReportActivity::class.java))
        }

        // UAS #8: Klik plat armada untuk membuka Peta Rute Multi-Toko OSM (OSRM + Polygon Geofence)
        tvFleetPlate.setOnClickListener {
            val intent = Intent(requireContext(), MapTrackingActivity::class.java).apply {
                if (allRawOrders.isNotEmpty()) {
                    putExtra("EXTRA_ORDERS", ArrayList(allRawOrders))
                }
            }
            startActivity(intent)
        }

        // UAS #14: Tekan tahan banner laporan untuk membuka Asisten AI Kurir (Gemini)
        cardReportBanner.setOnLongClickListener {
            GeminiAssistantDialog.show(requireContext(), viewLifecycleOwner.lifecycleScope)
            true
        }

        btnLogout.setOnClickListener {
            AlertDialog.Builder(requireContext())
                .setTitle("Keluar Akun")
                .setMessage("Apakah Anda yakin ingin keluar dari akun Kurir?")
                .setPositiveButton("Ya, Keluar") { _, _ ->
                    sessionManager.logout()
                    startActivity(Intent(requireContext(), LoginActivity::class.java))
                    activity?.finish()
                }
                .setNegativeButton("Batal", null)
                .show()
        }

        cbSelectAll.setOnClickListener {
            taskAdapter.selectAll(cbSelectAll.isChecked)
        }

        btnCancelSelection.setOnClickListener {
            taskAdapter.clearSelection()
        }

        btnBulkPickup.setOnClickListener {
            val selected = taskAdapter.getSelectedOrders()
            if (selected.isEmpty()) return@setOnClickListener
            openBulkPod(selected)
        }

        chipAll.setOnClickListener { setFilter("all") }
        chipReady.setOnClickListener { setFilter("ready") }
        chipTransit?.setOnClickListener { setFilter("ready") }
        chipDelivered.setOnClickListener { setFilter("delivered") }
        chipIssue.setOnClickListener { setFilter("issue") }

        cardFilterReady.setOnClickListener { setFilter("ready") }
        cardFilterTransit?.setOnClickListener { setFilter("ready") }
        cardFilterDelivered.setOnClickListener { setFilter("delivered") }
        cardFilterIssue.setOnClickListener { setFilter("issue") }

        etSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                currentSearch = s?.toString()?.trim().orEmpty()
                applyLocalFilterAndDisplay()
            }
            override fun afterTextChanged(s: Editable?) {}
        })
    }

    private fun setFilter(filter: String) {
        currentFilter = filter
        taskAdapter.setFilterMode(filter)
        taskAdapter.clearSelection()
        updateChipsUI()
        loadTasks()
    }

    private fun updateChipsUI() {
        val activeBg = R.drawable.bg_chip_selected
        val inactiveBg = R.drawable.bg_chip_unselected
        val activeText = Color.WHITE
        val inactiveText = Color.parseColor("#334155")

        chipAll.setBackgroundResource(if (currentFilter == "all") activeBg else inactiveBg)
        chipAll.setTextColor(if (currentFilter == "all") activeText else inactiveText)

        val isReadyFilter = currentFilter == "ready" || currentFilter == "ready_to_pick" || currentFilter == "in_transit"
        chipReady.setBackgroundResource(if (isReadyFilter) activeBg else inactiveBg)
        chipReady.setTextColor(if (isReadyFilter) activeText else inactiveText)

        chipTransit?.visibility = View.GONE

        chipDelivered.setBackgroundResource(if (currentFilter == "delivered") activeBg else inactiveBg)
        chipDelivered.setTextColor(if (currentFilter == "delivered") activeText else inactiveText)

        chipIssue.setBackgroundResource(if (currentFilter == "issue") activeBg else inactiveBg)
        chipIssue.setTextColor(if (currentFilter == "issue") activeText else inactiveText)
    }

    private fun loadDashboardData() {
        if (!isAdded) return
        swipeRefresh.isRefreshing = true
        val ctx = requireContext()
        val api = ApiClient.getService(ctx)

        api.getDashboard().enqueue(object : Callback<CourierDashboardResponse> {
            override fun onResponse(call: Call<CourierDashboardResponse>, response: Response<CourierDashboardResponse>) {
                if (!isAdded) return
                if (response.isSuccessful && response.body() != null) {
                    val dash = response.body()!!
                    dash.summary?.let { summary ->
                        val totalReady = summary.ready_to_deliver
                        val deliveredTotal = if (summary.total_delivered > 0) summary.total_delivered else summary.delivered_today
                        tvCountReady.text = totalReady.toString()
                        tvCountInTransit?.text = "0"
                        tvCountDelivered.text = deliveredTotal.toString()
                        tvCountIssues.text = summary.reported_issues.toString()
                    }
                    dash.active_fleet?.let { fleet ->
                        tvFleetModel.text = fleet.model_name.ifEmpty { "Daihatsu Gran Max Box 1.5 DOHC" }
                        tvFleetPlate.text = fleet.plate_number.ifEmpty { "AG 9421 PQR" }
                        tvFleetCapacity.text = "Kapasitas: ${fleet.capacity_kg} kg · Mobil Box Operasional Multi-Drop"
                    }
                    loadTasksFromApi()
                } else {
                    loadFallbackFromSupabaseOrLocal()
                }
            }

            override fun onFailure(call: Call<CourierDashboardResponse>, t: Throwable) {
                if (!isAdded) return
                loadFallbackFromSupabaseOrLocal()
            }
        })
    }

    private fun loadTasks() {
        if (allRawOrders.isNotEmpty() && sessionManager.getToken().let { it == "local_token" || it == "demo_token_uts_2026" }) {
            applyLocalFilterAndDisplay()
            return
        }
        loadTasksFromApi()
    }

    private fun loadTasksFromApi() {
        val ctx = context ?: return
        val api = ApiClient.getService(ctx)
        api.getTasks(currentFilter, currentSearch).enqueue(object : Callback<TaskResponse> {
            override fun onResponse(call: Call<TaskResponse>, response: Response<TaskResponse>) {
                if (!isAdded) return
                swipeRefresh.isRefreshing = false
                if (response.isSuccessful && response.body() != null) {
                    val tasks = mergeWithCachedAndLocalOrders(response.body()!!.data ?: emptyList())
                    allRawOrders = tasks
                    IntentDataCache.putOrders(tasks)
                    if (currentFilter == "all") {
                        updateLocalSummaryCounts()
                    }
                    applyLocalFilterAndDisplay()
                } else {
                    loadFallbackFromSupabaseOrLocal()
                }
            }

            override fun onFailure(call: Call<TaskResponse>, t: Throwable) {
                if (!isAdded) return
                loadFallbackFromSupabaseOrLocal()
            }
        })
    }

    private fun mergeWithCachedAndLocalOrders(remoteOrders: List<Order>): List<Order> {
        val localMap = dbHelper.getAllOrders().associateBy { it.id }
        val merged = remoteOrders.map { remote ->
            val cached = IntentDataCache.getOrder(remote.id)
            val local = localMap[remote.id]
            val override = when {
                cached?.effectiveShippingStatus == "delivered" && remote.effectiveShippingStatus != "delivered" -> cached
                local?.effectiveShippingStatus == "delivered" && remote.effectiveShippingStatus != "delivered" -> local
                else -> null
            }
            if (override != null) {
                val mergedShip = (remote.shipment ?: override.shipment)?.copy(
                    status = "delivered",
                    pod_recipient_name = override.shipment?.pod_recipient_name ?: remote.shipment?.pod_recipient_name,
                    pod_photo = override.shipment?.pod_photo ?: remote.shipment?.pod_photo,
                    pod_signature = override.shipment?.pod_signature ?: remote.shipment?.pod_signature,
                    pod_notes = override.shipment?.pod_notes ?: remote.shipment?.pod_notes,
                    delivered_at = override.delivered_at ?: override.shipment?.delivered_at ?: remote.delivered_at,
                    issue_type = null,
                    issue_notes = null
                )
                remote.copy(
                    status = "completed",
                    shipping_status = "delivered",
                    delivered_at = override.delivered_at ?: remote.delivered_at,
                    shipment = mergedShip
                )
            } else {
                remote
            }
        }.toMutableList()

        // Jangan suntikkan order lokal milik akun lain saat sudah terhubung ke API Laravel
        return merged
    }

    private fun loadFallbackFromSupabaseOrLocal() {
        val ctx = context ?: return
        val localOrders = dbHelper.getAllOrders()
        SupabaseClient.fetchOrders(
            ctx,
            onSuccess = { remoteOrders ->
                if (!isAdded) return@fetchOrders
                swipeRefresh.isRefreshing = false
                allRawOrders = if (remoteOrders.isNotEmpty()) {
                    mergeWithCachedAndLocalOrders(remoteOrders)
                } else {
                    localOrders
                }
                IntentDataCache.putOrders(allRawOrders)
                updateLocalSummaryCounts()
                applyLocalFilterAndDisplay()
            },
            onError = {
                if (!isAdded) return@fetchOrders
                swipeRefresh.isRefreshing = false
                allRawOrders = localOrders
                IntentDataCache.putOrders(allRawOrders)
                updateLocalSummaryCounts()
                applyLocalFilterAndDisplay()
            }
        )
    }

    private fun updateLocalSummaryCounts() {
        val readyCount = allRawOrders.count {
            val s = it.effectiveShippingStatus
            s in listOf("ready_to_ship", "shipped") && !it.hasDeliveryIssue
        }
        val deliveredCount = allRawOrders.count { it.effectiveShippingStatus == "delivered" }
        val issueCount = allRawOrders.count { it.hasDeliveryIssue }
        tvCountReady.text = readyCount.toString()
        tvCountInTransit?.text = "0"
        tvCountDelivered.text = deliveredCount.toString()
        tvCountIssues.text = issueCount.toString()
    }

    private fun applyLocalFilterAndDisplay() {
        val query = currentSearch.lowercase()
        val filtered = allRawOrders.filter { order ->
            val shipStatus = order.effectiveShippingStatus
            val hasIssue = order.hasDeliveryIssue
            val matchFilter = when (currentFilter) {
                "ready", "ready_to_pick", "in_transit" -> shipStatus in listOf("ready_to_ship", "shipped") && !hasIssue
                "delivered" -> shipStatus == "delivered"
                "issue" -> hasIssue
                else -> true
            }
            val matchSearch = query.isEmpty() ||
                (order.store_name?.lowercase()?.contains(query) == true) ||
                (order.calculation_code?.lowercase()?.contains(query) == true) ||
                (order.tracking_number?.lowercase()?.contains(query) == true) ||
                (order.shipping_address?.lowercase()?.contains(query) == true) ||
                (order.recipient_name?.lowercase()?.contains(query) == true)

            matchFilter && matchSearch
        }
        taskAdapter.setOrders(filtered)
        layoutEmpty.visibility = if (filtered.isEmpty()) View.VISIBLE else View.GONE
    }

    // --- TaskAdapter.OnTaskActionListener (Per Store / 1x Action) ---

    override fun onStoreClick(storeGroup: StoreGroup) {
        val safeGroup = IntentDataCache.stripStoreGroupForIntent(storeGroup)
        val intent = Intent(requireContext(), StoreDetailActivity::class.java).apply {
            putExtra("store_group", safeGroup)
        }
        podLauncher.launch(intent)
    }

    override fun onSubmitStorePod(storeGroup: StoreGroup) {
        if (storeGroup.activeOrders.isEmpty()) return
        openBulkPod(storeGroup.activeOrders, storeGroup.storeName)
    }

    override fun onReportStoreIssue(storeGroup: StoreGroup) {
        if (storeGroup.activeOrders.isEmpty()) return
        showIssueDialog(storeGroup)
    }

    override fun onViewStorePod(storeGroup: StoreGroup) {
        if (storeGroup.deliveredOrders.isEmpty()) return
        val safeOrders = IntentDataCache.stripOrdersForIntent(storeGroup.deliveredOrders)
        val intent = Intent(requireContext(), PodDetailActivity::class.java).apply {
            putExtra("orders", safeOrders)
            putExtra("order", safeOrders.first())
            putExtra("order_id", safeOrders.first().id)
            putExtra("store_name", storeGroup.storeName)
        }
        startActivity(intent)
    }

    override fun onSelectionChanged(selectedStoreCount: Int, totalSelectableStoreCount: Int, selectedOrderCount: Int) {
        val canSelect = totalSelectableStoreCount > 0 && currentFilter != "delivered"
        if (canSelect) {
            layoutSelectAll.visibility = View.VISIBLE
            tvSelectAllCount.text = "$selectedStoreCount/$totalSelectableStoreCount"
            tvSelectAllLabel.text = "Pilih Semua Toko untuk Serah Terima ke Reseller"
            cbSelectAll.setOnCheckedChangeListener(null)
            cbSelectAll.isChecked = (selectedStoreCount > 0 && selectedStoreCount == totalSelectableStoreCount)
            cbSelectAll.setOnCheckedChangeListener { _, isChecked ->
                taskAdapter.selectAll(isChecked)
            }
        } else {
            layoutSelectAll.visibility = View.GONE
        }

        if (selectedStoreCount > 0) {
            cardBulkAction.visibility = View.VISIBLE
            tvBulkSelectedCount.text = "$selectedStoreCount toko ($selectedOrderCount pesanan) dipilih"
            btnBulkPickup.text = "Serah Terima ($selectedStoreCount Toko)"
        } else {
            cardBulkAction.visibility = View.GONE
        }
    }

    private fun openBulkPod(selectedOrders: List<Order>, storeName: String? = null) {
        if (selectedOrders.isEmpty()) return
        val safeOrders = IntentDataCache.stripOrdersForIntent(selectedOrders)
        val intent = Intent(requireContext(), PodActivity::class.java).apply {
            putExtra("orders", safeOrders)
            putExtra("order", safeOrders.first())
            if (!storeName.isNullOrEmpty()) {
                putExtra("store_name", storeName)
            }
        }
        podLauncher.launch(intent)
    }

    private fun showIssueDialog(storeGroup: StoreGroup) {
        val ctx = requireContext()
        val dialogView = LayoutInflater.from(ctx).inflate(R.layout.dialog_report_issue, null)
        val spIssueType: Spinner = dialogView.findViewById(R.id.spIssueType)
        val etIssueNotes: EditText = dialogView.findViewById(R.id.etIssueNotes)
        val btnCancel: MaterialButton = dialogView.findViewById(R.id.btnCancelIssue)
        val btnSubmit: MaterialButton = dialogView.findViewById(R.id.btnSubmitIssue)

        val issues = arrayOf(
            "Toko Tutup / Tidak Ada Orang",
            "Barang Rusak / Kardus Penyok",
            "Alamat Tidak Ditemukan",
            "Reseller Menolak Menerima",
            "Kendala Armada / Ban Bocor",
            "Cuaca Ekstrem / Banjir",
            "Lainnya"
        )
        spIssueType.adapter = ArrayAdapter(ctx, android.R.layout.simple_spinner_dropdown_item, issues)

        val dialog = AlertDialog.Builder(ctx).setView(dialogView).create()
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
            val api = ApiClient.getService(ctx)
            val targets = storeGroup.activeOrders
            var completed = 0

            for (order in targets) {
                dbHelper.reportOrderIssue(order.id, selectedIssue, notes)
                SupabaseClient.reportOrderIssue(ctx, order.id, selectedIssue, notes)

                api.reportIssue(order.id, IssueRequest(selectedIssue, notes)).enqueue(object : Callback<ApiResponse> {
                    override fun onResponse(call: Call<ApiResponse>, response: Response<ApiResponse>) {
                        completed++
                        if (completed >= targets.size) finishIssueSubmit(storeGroup.storeName)
                    }

                    override fun onFailure(call: Call<ApiResponse>, t: Throwable) {
                        completed++
                        if (completed >= targets.size) finishIssueSubmit(storeGroup.storeName)
                    }
                })
            }
        }
        dialog.show()
    }

    private fun finishIssueSubmit(storeName: String) {
        if (!isAdded) return
        AudioNotificationHelper.playAlertChime()
        Toast.makeText(requireContext(), "Kendala pengiriman $storeName berhasil dilaporkan.", Toast.LENGTH_SHORT).show()
        loadDashboardData()
    }

    private fun showServerConfigDialog() {
        val ctx = requireContext()
        val container = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 24, 48, 24)
        }

        val tilApi = TextInputLayout(ctx, null, com.google.android.material.R.style.Widget_MaterialComponents_TextInputLayout_OutlinedBox).apply {
            hint = "Base URL API Laravel"
        }
        val etApi = TextInputEditText(tilApi.context).apply {
            setText(sessionManager.getBaseUrl())
            textSize = 13f
        }
        tilApi.addView(etApi)
        container.addView(tilApi)

        val presetRow = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, 12, 0, 0)
        }
        val btnWifi = MaterialButton(ctx, null, com.google.android.material.R.attr.materialButtonOutlinedStyle).apply {
            text = "Wi-Fi (.42.24)"
            textSize = 11f
            isAllCaps = false
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = 6 }
            setOnClickListener { etApi.setText("http://192.168.42.24:8000/api/") }
        }
        val btnUsb = MaterialButton(ctx, null, com.google.android.material.R.attr.materialButtonOutlinedStyle).apply {
            text = "USB (127.0.0.1)"
            textSize = 11f
            isAllCaps = false
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = 6 }
            setOnClickListener { etApi.setText("http://127.0.0.1:8000/api/") }
        }
        val btnEmu = MaterialButton(ctx, null, com.google.android.material.R.attr.materialButtonOutlinedStyle).apply {
            text = "Emulator"
            textSize = 11f
            isAllCaps = false
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            setOnClickListener { etApi.setText("http://10.0.2.2:8000/api/") }
        }
        presetRow.addView(btnWifi)
        presetRow.addView(btnUsb)
        presetRow.addView(btnEmu)
        container.addView(presetRow)

        AlertDialog.Builder(ctx)
            .setTitle("Konfigurasi Server API")
            .setView(container)
            .setPositiveButton("Simpan") { _, _ ->
                val url = etApi.text?.toString()?.trim().orEmpty()
                if (url.isNotEmpty()) {
                    sessionManager.setBaseUrl(if (url.endsWith("/")) url else "$url/")
                    ApiClient.reset()
                    loadDashboardData()
                }
            }
            .setNegativeButton("Batal", null)
            .show()
    }
}
