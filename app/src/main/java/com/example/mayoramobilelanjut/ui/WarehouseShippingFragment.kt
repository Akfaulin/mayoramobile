package com.example.mayoramobilelanjut.ui

import android.app.AlertDialog
import android.content.Context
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
import android.widget.LinearLayout
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.cardview.widget.CardView
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.mayoramobilelanjut.R
import com.example.mayoramobilelanjut.api.ApiClient
import com.example.mayoramobilelanjut.database.MayoraSqliteHelper
import com.example.mayoramobilelanjut.model.ApiResponse
import com.example.mayoramobilelanjut.model.AssignSelectedShipmentRequest
import com.example.mayoramobilelanjut.model.Fleet
import com.example.mayoramobilelanjut.model.Order
import com.example.mayoramobilelanjut.model.ResolveIssueRequest
import com.example.mayoramobilelanjut.model.User
import com.example.mayoramobilelanjut.model.WarehouseShippingResponse
import com.example.mayoramobilelanjut.supabase.SupabaseClient
import com.example.mayoramobilelanjut.util.AudioNotificationHelper
import com.example.mayoramobilelanjut.util.IntentDataCache
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class WarehouseShippingFragment : Fragment() {

    private lateinit var dbHelper: MayoraSqliteHelper

    private lateinit var tvShipReadyCount: TextView
    private lateinit var tvShipTransitCount: TextView
    private lateinit var tvShipDeliveredTodayCount: TextView
    private lateinit var tvShipTotalDeliveredCount: TextView

    private lateinit var etShipSearch: TextInputEditText
    private lateinit var chipShipAll: TextView
    private lateinit var chipShipReady: TextView
    private lateinit var chipShipTransit: TextView
    private lateinit var chipShipDelivered: TextView
    private lateinit var chipShipIssue: TextView

    private lateinit var layoutShipSelectAll: View
    private lateinit var cbShipSelectAll: CheckBox
    private lateinit var tvShipSelectCount: TextView
    private lateinit var cardShipBulkAction: CardView
    private lateinit var tvShipBulkCount: TextView
    private lateinit var btnShipBulkAssign: MaterialButton

    private lateinit var rvShippingOrders: RecyclerView
    private lateinit var layoutEmptyShipping: View

    private lateinit var shippingAdapter: ShippingOrderAdapter
    private var allOrders: MutableList<Order> = mutableListOf()
    private val selectedOrderIds = mutableSetOf<Long>()
    private var availableCouriers: List<User> = emptyList()
    private var availableFleets: List<Fleet> = emptyList()
    private var currentFilter = "all"
    private var currentSearch = ""

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_warehouse_shipping, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        dbHelper = MayoraSqliteHelper(requireContext())

        bindViews(view)
        setupRecyclerView()
        setupListeners()
        loadShippingData()
    }

    override fun onResume() {
        super.onResume()
        if (isAdded) {
            loadShippingData()
        }
    }

    private fun bindViews(view: View) {
        tvShipReadyCount = view.findViewById(R.id.tvShipReadyCount)
        tvShipTransitCount = view.findViewById(R.id.tvShipTransitCount)
        tvShipDeliveredTodayCount = view.findViewById(R.id.tvShipDeliveredTodayCount)
        tvShipTotalDeliveredCount = view.findViewById(R.id.tvShipTotalDeliveredCount)

        etShipSearch = view.findViewById(R.id.etShipSearch)
        chipShipAll = view.findViewById(R.id.chipShipAll)
        chipShipReady = view.findViewById(R.id.chipShipReady)
        chipShipTransit = view.findViewById(R.id.chipShipTransit)
        chipShipDelivered = view.findViewById(R.id.chipShipDelivered)
        chipShipIssue = view.findViewById(R.id.chipShipIssue)

        layoutShipSelectAll = view.findViewById(R.id.layoutShipSelectAll)
        cbShipSelectAll = view.findViewById(R.id.cbShipSelectAll)
        tvShipSelectCount = view.findViewById(R.id.tvShipSelectCount)
        cardShipBulkAction = view.findViewById(R.id.cardShipBulkAction)
        tvShipBulkCount = view.findViewById(R.id.tvShipBulkCount)
        btnShipBulkAssign = view.findViewById(R.id.btnShipBulkAssign)

        rvShippingOrders = view.findViewById(R.id.rvShippingOrders)
        layoutEmptyShipping = view.findViewById(R.id.layoutEmptyShipping)
    }

    private fun setupRecyclerView() {
        rvShippingOrders.layoutManager = LinearLayoutManager(requireContext())
        shippingAdapter = ShippingOrderAdapter(
            context = requireContext(),
            selectedIds = selectedOrderIds,
            onAssignClick = { order -> showAssignFleetDialog(listOf(order)) },
            onResolveIssueClick = { order -> showResolveIssueDialog(order) },
            onViewPodClick = { order -> viewPodDetail(order) },
            onSelectionToggle = { updateBulkUi(emptyList()) }
        )
        rvShippingOrders.adapter = shippingAdapter
    }

    private fun setupListeners() {
        chipShipAll.setOnClickListener { setFilter("all") }
        chipShipReady.setOnClickListener { setFilter("ready") }
        chipShipTransit.setOnClickListener { setFilter("transit") }
        chipShipDelivered.setOnClickListener { setFilter("delivered") }
        chipShipIssue.setOnClickListener { setFilter("issue") }

        btnShipBulkAssign.setOnClickListener {
            val targetOrders = allOrders.filter { selectedOrderIds.contains(it.id) }
            if (targetOrders.isNotEmpty()) showAssignFleetDialog(targetOrders)
        }

        etShipSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                currentSearch = s?.toString()?.trim() ?: ""
                filterOrders()
            }
            override fun afterTextChanged(s: Editable?) {}
        })
    }

    private fun setFilter(filter: String) {
        currentFilter = filter
        selectedOrderIds.clear()
        updateChipStyles()
        filterOrders()
    }

    private fun updateChipStyles() {
        val chips = listOf(chipShipAll, chipShipReady, chipShipTransit, chipShipDelivered, chipShipIssue)
        val keys = listOf("all", "ready", "transit", "delivered", "issue")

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

    fun loadShippingData() {
        val ctx = context ?: return
        ApiClient.getService(ctx).getWarehouseShipping(filter = "all", perPage = 100)
            .enqueue(object : Callback<WarehouseShippingResponse> {
                override fun onResponse(call: Call<WarehouseShippingResponse>, response: Response<WarehouseShippingResponse>) {
                    if (!isAdded) return
                    val remote = response.body()?.orders?.data
                    if (response.isSuccessful && remote != null) {
                        allOrders.clear()
                        allOrders.addAll(remote)
                        IntentDataCache.putOrders(remote)
                        availableCouriers = response.body()?.available_couriers ?: emptyList()
                        availableFleets = response.body()?.available_fleets ?: emptyList()

                        response.body()?.summary?.let { s ->
                            tvShipReadyCount.text = s.ready_to_ship.toString()
                            tvShipTransitCount.text = s.in_transit.toString()
                            tvShipDeliveredTodayCount.text = s.delivered_today.toString()
                            tvShipTotalDeliveredCount.text = s.total_delivered.toString()
                        } ?: updateLocalSummary()
                        filterOrders()
                    } else {
                        loadFallbackShipping()
                    }
                }

                override fun onFailure(call: Call<WarehouseShippingResponse>, t: Throwable) {
                    if (!isAdded) return
                    loadFallbackShipping()
                }
            })
    }

    private fun loadFallbackShipping() {
        val local = dbHelper.getAllOrders()
        val ctx = context ?: return
        SupabaseClient.fetchOrders(
            ctx,
            onSuccess = { remote ->
                if (!isAdded) return@fetchOrders
                allOrders.clear()
                allOrders.addAll(if (remote.isNotEmpty()) remote else local)
                updateLocalSummary()
                filterOrders()
            },
            onError = {
                if (!isAdded) return@fetchOrders
                allOrders.clear()
                allOrders.addAll(local)
                updateLocalSummary()
                filterOrders()
            }
        )
    }

    private fun updateLocalSummary() {
        var ready = 0
        var transit = 0
        var delivered = 0

        for (o in allOrders) {
            when (o.effectiveShippingStatus) {
                "delivered" -> delivered++
                "shipped" -> transit++
                "ready_to_ship" -> ready++
            }
        }

        tvShipReadyCount.text = ready.toString()
        tvShipTransitCount.text = transit.toString()
        tvShipDeliveredTodayCount.text = delivered.toString()
        tvShipTotalDeliveredCount.text = delivered.toString()
    }

    private fun filterOrders() {
        val filtered = allOrders.filter { o ->
            val ship = o.effectiveShippingStatus
            val hasIssue = o.hasDeliveryIssue
            val matchStatus = when (currentFilter) {
                "all" -> true
                "ready" -> ship == "ready_to_ship"
                "transit" -> ship == "shipped"
                "delivered" -> ship == "delivered"
                "issue" -> hasIssue
                else -> true
            }

            val q = currentSearch.lowercase()
            val matchQuery = q.isEmpty() ||
                (o.calculation_code?.lowercase()?.contains(q) == true) ||
                (o.store_name?.lowercase()?.contains(q) == true) ||
                (o.recipient_name?.lowercase()?.contains(q) == true) ||
                (o.shipping_address?.lowercase()?.contains(q) == true) ||
                (o.tracking_number?.lowercase()?.contains(q) == true)

            matchStatus && matchQuery
        }

        shippingAdapter.setOrders(filtered)
        updateBulkUi(filtered)

        if (filtered.isEmpty()) {
            layoutEmptyShipping.visibility = View.VISIBLE
            rvShippingOrders.visibility = View.GONE
        } else {
            layoutEmptyShipping.visibility = View.GONE
            rvShippingOrders.visibility = View.VISIBLE
        }
    }

    private fun updateBulkUi(visibleOrders: List<Order>) {
        val currentVisible = if (visibleOrders.isNotEmpty()) visibleOrders else allOrders.filter {
            val s = it.effectiveShippingStatus
            when (currentFilter) {
                "ready" -> s == "ready_to_ship"
                "transit" -> s == "shipped"
                "delivered" -> s == "delivered"
                "issue" -> it.hasDeliveryIssue
                else -> true
            }
        }
        val assignable = currentVisible.filter { it.effectiveShippingStatus == "ready_to_ship" || (it.effectiveShippingStatus == "shipped" && it.hasDeliveryIssue) }
        selectedOrderIds.retainAll(assignable.map { it.id }.toSet())

        if (assignable.isNotEmpty()) {
            layoutShipSelectAll.visibility = View.VISIBLE
            tvShipSelectCount.text = "${selectedOrderIds.size}/${assignable.size}"
            cbShipSelectAll.setOnCheckedChangeListener(null)
            cbShipSelectAll.isChecked = selectedOrderIds.size == assignable.size
            cbShipSelectAll.setOnCheckedChangeListener { _, isChecked ->
                selectedOrderIds.clear()
                if (isChecked) selectedOrderIds.addAll(assignable.map { it.id })
                shippingAdapter.notifyDataSetChanged()
                updateBulkUi(currentVisible)
            }
        } else {
            layoutShipSelectAll.visibility = View.GONE
        }

        if (selectedOrderIds.isNotEmpty()) {
            cardShipBulkAction.visibility = View.VISIBLE
            tvShipBulkCount.text = "${selectedOrderIds.size} order dipilih"
            btnShipBulkAssign.text = "Tugaskan Armada (${selectedOrderIds.size})"
        } else {
            cardShipBulkAction.visibility = View.GONE
        }
    }

    private fun showAssignFleetDialog(targetOrders: List<Order>) {
        if (targetOrders.isEmpty()) return
        val container = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 24, 48, 24)
        }

        val firstOrder = targetOrders.first()
        val headerText = if (targetOrders.size > 1) {
            "Penugasan Armada Massal (${targetOrders.size} Order Terpilih)\nTotal Muatan: ${targetOrders.sumOf { it.total_qty }} Karton"
        } else {
            "Pesanan #${firstOrder.calculation_code}\n${firstOrder.store_name} · ${firstOrder.total_qty} Karton"
        }

        val tvInfo = TextView(requireContext()).apply {
            text = headerText
            textSize = 13f
            setTextColor(Color.parseColor("#0F172A"))
            setTypeface(null, android.graphics.Typeface.BOLD)
            setPadding(0, 0, 0, 16)
        }
        container.addView(tvInfo)

        val tvCourierLabel = TextView(requireContext()).apply {
            text = "Pilih Kurir Armada:"
            textSize = 12f
            setTextColor(Color.parseColor("#475569"))
        }
        container.addView(tvCourierLabel)

        val courierNames = if (availableCouriers.isNotEmpty()) {
            availableCouriers.map { it.name }.toTypedArray()
        } else {
            arrayOf("Bambang Kurir (Driver Utama)", "Joko Susilo (Driver Hub)", "Eko Prasetyo (Driver Cadangan)")
        }
        val spCourier = Spinner(requireContext()).apply {
            adapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_dropdown_item, courierNames)
            setPadding(0, 8, 0, 16)
        }
        container.addView(spCourier)

        val tvFleetLabel = TextView(requireContext()).apply {
            text = "Pilih Armada Mobil Box Mayora:"
            textSize = 12f
            setTextColor(Color.parseColor("#475569"))
        }
        container.addView(tvFleetLabel)

        val fleetLabels = if (availableFleets.isNotEmpty()) {
            availableFleets.map { "${it.plate_number} (${it.model_name})" }.toTypedArray()
        } else {
            arrayOf(
                "AG 9421 PQR (Daihatsu Gran Max Box)",
                "AG 8924 MYR (Isuzu Elf Box 2.5 Ton)",
                "AG 7731 MYR (Mitsubishi Canter 3.0 Ton)"
            )
        }
        val spFleet = Spinner(requireContext()).apply {
            adapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_dropdown_item, fleetLabels)
            setPadding(0, 8, 0, 16)
        }
        container.addView(spFleet)

        val generatedResi = firstOrder.tracking_number ?: "MYR-BOX-${(100000..999999).random()}"
        val etResi = EditText(requireContext()).apply {
            setText(generatedResi)
            textSize = 13f
            setTextColor(Color.parseColor("#C8102E"))
            setTypeface(null, android.graphics.Typeface.BOLD)
            setPadding(0, 8, 0, 16)
        }
        if (targetOrders.size == 1) {
            val tvResiLabel = TextView(requireContext()).apply {
                text = "Nomor Resi Mayora:"
                textSize = 12f
                setTextColor(Color.parseColor("#475569"))
            }
            container.addView(tvResiLabel)
            container.addView(etResi)
        }

        val tvCost = TextView(requireContext()).apply {
            text = "Ongkos Kirim: Rp 0 (Armada Internal Mayora)"
            textSize = 12f
            setTextColor(Color.parseColor("#059669"))
            setTypeface(null, android.graphics.Typeface.BOLD)
        }
        container.addView(tvCost)

        AlertDialog.Builder(requireContext())
            .setTitle("Tugaskan Armada & Kurir")
            .setView(container)
            .setPositiveButton("Simpan & Serahkan") { _, _ ->
                val rawFleet = fleetLabels[spFleet.selectedItemPosition]
                val selectedPlate = if (availableFleets.isNotEmpty()) {
                    availableFleets[spFleet.selectedItemPosition].plate_number
                } else {
                    rawFleet.substringBefore(" (").trim()
                }
                val selectedCourierName = courierNames[spCourier.selectedItemPosition].substringBefore(" (").trim()
                val selectedCourierId = if (availableCouriers.isNotEmpty()) availableCouriers[spCourier.selectedItemPosition].id else 1L

                val api = ApiClient.getService(requireContext())
                val singleTracking = if (targetOrders.size == 1) {
                    etResi.text.toString().trim().ifEmpty { generatedResi }
                } else null

                if (targetOrders.size > 1 || availableCouriers.isNotEmpty()) {
                    val req = AssignSelectedShipmentRequest(
                        order_ids = targetOrders.map { it.id },
                        courier_id = selectedCourierId,
                        fleet_plate_number = selectedPlate,
                        tracking_number = singleTracking
                    )
                    api.assignSelectedShipments(req).enqueue(object : Callback<ApiResponse> {
                        override fun onResponse(call: Call<ApiResponse>, response: Response<ApiResponse>) {
                            if (!isAdded) return
                            if (response.isSuccessful) {
                                for (ord in targetOrders) {
                                    val resi = singleTracking ?: ord.tracking_number ?: "MYR-BOX-${ord.id}"
                                    dbHelper.updateOrderShipment(ord.id, resi, "shipped", selectedCourierName, selectedPlate)
                                    SupabaseClient.updateOrderStatus(requireContext(), ord.id, "shipped", resi)
                                }
                                onAssignSuccess(targetOrders.size, selectedCourierName, selectedPlate)
                            } else {
                                val errBody = response.errorBody()?.string().orEmpty()
                                Toast.makeText(
                                    requireContext(),
                                    "Gagal menugaskan armada (HTTP ${response.code()}). ${errBody.take(120)}",
                                    Toast.LENGTH_LONG
                                ).show()
                                loadShippingData()
                            }
                        }

                        override fun onFailure(call: Call<ApiResponse>, t: Throwable) {
                            if (!isAdded) return
                            for (ord in targetOrders) {
                                val resi = singleTracking ?: ord.tracking_number ?: "MYR-BOX-${ord.id}"
                                dbHelper.updateOrderShipment(ord.id, resi, "shipped", selectedCourierName, selectedPlate)
                                SupabaseClient.updateOrderStatus(requireContext(), ord.id, "shipped", resi)
                            }
                            onAssignSuccess(targetOrders.size, selectedCourierName, selectedPlate)
                        }
                    })
                } else {
                    val finalResi = etResi.text.toString().trim().ifEmpty { generatedResi }
                    api.markOrderShipped(firstOrder.id, mapOf(
                        "tracking_number" to finalResi,
                        "courier" to selectedCourierName,
                        "fleet_plate_number" to selectedPlate
                    )).enqueue(object : Callback<ApiResponse> {
                        override fun onResponse(call: Call<ApiResponse>, response: Response<ApiResponse>) {
                            if (!isAdded) return
                            if (response.isSuccessful) {
                                dbHelper.updateOrderShipment(firstOrder.id, finalResi, "shipped", selectedCourierName, selectedPlate)
                                SupabaseClient.updateOrderStatus(requireContext(), firstOrder.id, "shipped", finalResi)
                                onAssignSuccess(1, selectedCourierName, selectedPlate)
                            } else {
                                Toast.makeText(requireContext(), "Gagal memberangkatkan pesanan (HTTP ${response.code()})", Toast.LENGTH_LONG).show()
                                loadShippingData()
                            }
                        }

                        override fun onFailure(call: Call<ApiResponse>, t: Throwable) {
                            if (!isAdded) return
                            dbHelper.updateOrderShipment(firstOrder.id, finalResi, "shipped", selectedCourierName, selectedPlate)
                            SupabaseClient.updateOrderStatus(requireContext(), firstOrder.id, "shipped", finalResi)
                            onAssignSuccess(1, selectedCourierName, selectedPlate)
                        }
                    })
                }
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun onAssignSuccess(count: Int, courier: String, plate: String) {
        AudioNotificationHelper.playBeepSuccess()
        selectedOrderIds.clear()
        Toast.makeText(requireContext(), "$count order diserahkan ke $courier ($plate)!", Toast.LENGTH_LONG).show()
        loadShippingData()
    }

    private fun showResolveIssueDialog(order: Order) {
        val issueInfo = listOfNotNull(order.shipment?.issue_type, order.shipment?.issue_notes).distinct().joinToString(" — ")
        AlertDialog.Builder(requireContext())
            .setTitle("Tangani Kendala #${order.calculation_code}")
            .setMessage("Kendala dilaporkan kurir:\n\"$issueInfo\"\n\nPilih tindak lanjut gudang:")
            .setPositiveButton("Jadwalkan Kirim Ulang") { _, _ ->
                dbHelper.resolveOrderIssue(order.id)
                ApiClient.getService(requireContext())
                    .resolveShipmentIssue(order.id, ResolveIssueRequest("retry", "Dijadwalkan kirim ulang oleh gudang"))
                    .enqueue(object : Callback<ApiResponse> {
                        override fun onResponse(call: Call<ApiResponse>, response: Response<ApiResponse>) {
                            if (!isAdded) return
                            AudioNotificationHelper.playBeepSuccess()
                            Toast.makeText(requireContext(), "Kendala diselesaikan & dijadwalkan kirim ulang!", Toast.LENGTH_SHORT).show()
                            loadShippingData()
                        }

                        override fun onFailure(call: Call<ApiResponse>, t: Throwable) {
                            if (!isAdded) return
                            AudioNotificationHelper.playBeepSuccess()
                            Toast.makeText(requireContext(), "Kendala diselesaikan secara lokal.", Toast.LENGTH_SHORT).show()
                            loadShippingData()
                        }
                    })
            }
            .setNegativeButton("Tutup", null)
            .show()
    }

    private fun viewPodDetail(order: Order) {
        val safeOrder = IntentDataCache.stripForIntent(order)
        val intent = Intent(requireContext(), PodDetailActivity::class.java).apply {
            putExtra("order", safeOrder)
            putExtra("orders", arrayListOf(safeOrder))
            putExtra("order_id", safeOrder.id)
            putExtra("store_name", order.store_name ?: "Toko Reseller")
        }
        startActivity(intent)
    }

    class ShippingOrderAdapter(
        private val context: Context,
        private val selectedIds: MutableSet<Long>,
        private val onAssignClick: (Order) -> Unit,
        private val onResolveIssueClick: (Order) -> Unit,
        private val onViewPodClick: (Order) -> Unit,
        private val onSelectionToggle: () -> Unit
    ) : RecyclerView.Adapter<ShippingOrderAdapter.ViewHolder>() {

        private val orders: MutableList<Order> = mutableListOf()

        fun setOrders(newOrders: List<Order>) {
            orders.clear()
            orders.addAll(newOrders)
            notifyDataSetChanged()
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
            val view = LayoutInflater.from(context).inflate(R.layout.item_warehouse_shipping, parent, false)
            return ViewHolder(view)
        }

        override fun onBindViewHolder(holder: ViewHolder, position: Int) {
            val order = orders[position]
            val phonePart = if (order.displayRecipientPhone != "-") " (${order.displayRecipientPhone})" else ""
            holder.tvShipOrderCode.text = "#${order.calculation_code ?: "ORD-${order.id}"}"
            holder.tvShipStoreName.text = order.store_name ?: "Toko Reseller Mayora"
            holder.tvShipRecipient.text = "Penerima: ${order.displayRecipientName}$phonePart"
            holder.tvShipAddress.text = order.displayShippingAddress

            holder.tvShipQtyTotal.text = "${order.total_qty} Karton"
            val fmtPrice = "Rp " + String.format("%,d", order.total.toLong()).replace(',', '.')
            holder.tvShipPriceTotal.text = fmtPrice

            val plate = order.shipment?.fleet_plate_number?.trim().orEmpty()
            val driver = order.shipment?.courier_name?.trim().takeIf { !it.isNullOrEmpty() }
                ?: order.courier?.trim().orEmpty()
            val shipStatus = order.effectiveShippingStatus
            val issueType = order.shipment?.issue_type
            val issueNotes = order.shipment?.issue_notes
            val hasIssue = order.hasDeliveryIssue

            if (hasIssue) {
                holder.layoutShipIssueAlert.visibility = View.VISIBLE
                holder.tvShipIssueText.text = "⚠️ Kendala: ${listOfNotNull(issueType, issueNotes).distinct().joinToString(" - ")}"
                holder.btnResolveShipIssue.visibility = View.VISIBLE
                holder.btnResolveShipIssue.setOnClickListener { onResolveIssueClick(order) }
            } else {
                holder.layoutShipIssueAlert.visibility = View.GONE
                holder.btnResolveShipIssue.visibility = View.GONE
            }

            val assignable = shipStatus == "ready_to_ship" || (shipStatus == "shipped" && hasIssue)
            if (assignable) {
                holder.cbShipSelectOrder.visibility = View.VISIBLE
                holder.cbShipSelectOrder.setOnCheckedChangeListener(null)
                holder.cbShipSelectOrder.isChecked = selectedIds.contains(order.id)
                holder.cbShipSelectOrder.setOnCheckedChangeListener { _, isChecked ->
                    if (isChecked) selectedIds.add(order.id) else selectedIds.remove(order.id)
                    onSelectionToggle()
                }
            } else {
                holder.cbShipSelectOrder.visibility = View.GONE
            }

            when (shipStatus) {
                "delivered" -> {
                    holder.tvShipStatusBadge.text = "Terkirim (POD)"
                    holder.tvShipStatusBadge.setBackgroundResource(R.drawable.bg_badge_emerald)
                    holder.tvShipStatusBadge.setTextColor(Color.parseColor("#059669"))

                    val fleetLabel = if (plate.isNotEmpty()) plate else "Armada Internal"
                    val driverLabel = if (driver.isNotEmpty()) driver else "Kurir Mayora"
                    holder.tvShipFleetInfo.text = "Armada: $fleetLabel · Kurir: $driverLabel"
                    holder.tvShipTrackingNumber.text = "No. Resi: ${order.displayTrackingNumber}"

                    holder.btnAssignShipment.visibility = View.GONE
                    holder.tvShipWaitingPod.visibility = View.GONE
                    holder.btnViewPod.visibility = View.VISIBLE
                }
                "shipped" -> {
                    if (hasIssue) {
                        holder.tvShipStatusBadge.text = "Kendala Kurir"
                        holder.tvShipStatusBadge.setBackgroundResource(R.drawable.bg_badge_rose)
                        holder.tvShipStatusBadge.setTextColor(Color.parseColor("#DC2626"))
                    } else {
                        holder.tvShipStatusBadge.text = "Dalam Antaran"
                        holder.tvShipStatusBadge.setBackgroundResource(R.drawable.bg_badge_blue)
                        holder.tvShipStatusBadge.setTextColor(Color.parseColor("#2563EB"))
                    }

                    val fleetLabel = if (plate.isNotEmpty()) plate else "Armada Internal"
                    val driverLabel = if (driver.isNotEmpty()) driver else "Kurir Mayora"
                    holder.tvShipFleetInfo.text = "Armada Box ($fleetLabel) · Kurir: $driverLabel"
                    holder.tvShipTrackingNumber.text = "No. Resi: ${order.displayTrackingNumber}"

                    if (hasIssue) {
                        holder.btnAssignShipment.text = "Tugaskan Ulang"
                        holder.btnAssignShipment.visibility = View.VISIBLE
                        holder.tvShipWaitingPod.visibility = View.GONE
                    } else {
                        // Pesanan sudah diserahkan ke kurir: tidak stuck di "Tugaskan Armada"
                        holder.btnAssignShipment.visibility = View.GONE
                        holder.tvShipWaitingPod.visibility = View.VISIBLE
                        holder.tvShipWaitingPod.text = "🚚 Menunggu POD Kurir"
                    }
                    holder.btnViewPod.visibility = View.GONE
                }
                else -> {
                    holder.tvShipStatusBadge.text = "Siap Ditugaskan"
                    holder.tvShipStatusBadge.setBackgroundResource(R.drawable.bg_badge_amber)
                    holder.tvShipStatusBadge.setTextColor(Color.parseColor("#D97706"))

                    holder.tvShipFleetInfo.text = if (plate.isNotEmpty() && driver.isNotEmpty()) {
                        "Armada: $plate ($driver)"
                    } else {
                        "Armada & Kurir: Belum Ditugaskan"
                    }
                    holder.tvShipTrackingNumber.text = "No. Resi: ${order.displayTrackingNumber}"

                    holder.btnAssignShipment.text = "Tugaskan Armada"
                    holder.btnAssignShipment.visibility = View.VISIBLE
                    holder.tvShipWaitingPod.visibility = View.GONE
                    holder.btnViewPod.visibility = View.GONE
                }
            }

            holder.btnAssignShipment.setOnClickListener { onAssignClick(order) }
            holder.btnViewPod.setOnClickListener { onViewPodClick(order) }
        }

        override fun getItemCount(): Int = orders.size

        class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
            val cbShipSelectOrder: CheckBox = view.findViewById(R.id.cbShipSelectOrder)
            val tvShipOrderCode: TextView = view.findViewById(R.id.tvShipOrderCode)
            val tvShipStatusBadge: TextView = view.findViewById(R.id.tvShipStatusBadge)
            val tvShipStoreName: TextView = view.findViewById(R.id.tvShipStoreName)
            val tvShipRecipient: TextView = view.findViewById(R.id.tvShipRecipient)
            val tvShipAddress: TextView = view.findViewById(R.id.tvShipAddress)
            val tvShipFleetInfo: TextView = view.findViewById(R.id.tvShipFleetInfo)
            val tvShipTrackingNumber: TextView = view.findViewById(R.id.tvShipTrackingNumber)
            val layoutShipIssueAlert: View = view.findViewById(R.id.layoutShipIssueAlert)
            val tvShipIssueText: TextView = view.findViewById(R.id.tvShipIssueText)
            val tvShipQtyTotal: TextView = view.findViewById(R.id.tvShipQtyTotal)
            val tvShipPriceTotal: TextView = view.findViewById(R.id.tvShipPriceTotal)
            val btnAssignShipment: MaterialButton = view.findViewById(R.id.btnAssignShipment)
            val btnResolveShipIssue: MaterialButton = view.findViewById(R.id.btnResolveShipIssue)
            val tvShipWaitingPod: TextView = view.findViewById(R.id.tvShipWaitingPod)
            val btnViewPod: MaterialButton = view.findViewById(R.id.btnViewShipPod)
        }
    }
}
