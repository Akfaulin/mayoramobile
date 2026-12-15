package com.example.mayoramobilelanjut.ui

import android.app.AlertDialog
import android.content.Context
import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.CheckBox
import android.widget.LinearLayout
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
import com.example.mayoramobilelanjut.model.Order
import com.example.mayoramobilelanjut.model.PackSelectedRequest
import com.example.mayoramobilelanjut.model.WarehousePickingResponse
import com.example.mayoramobilelanjut.supabase.SupabaseClient
import com.example.mayoramobilelanjut.util.AudioNotificationHelper
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import java.util.Locale

class WarehousePickingFragment : Fragment() {

    private lateinit var dbHelper: MayoraSqliteHelper

    private lateinit var tvPickPendingCount: TextView
    private lateinit var tvPickReadyShipCount: TextView
    private lateinit var tvPickDeliveredCount: TextView
    private lateinit var rvWarehouseOrders: RecyclerView

    private lateinit var cardPickPending: View
    private lateinit var cardPickReadyShip: View
    private lateinit var cardPickDelivered: View

    private lateinit var chipPickPending: TextView
    private lateinit var chipPickReady: TextView
    private lateinit var chipPickAll: TextView

    private lateinit var layoutPickSelectAll: View
    private lateinit var cbPickSelectAll: CheckBox
    private lateinit var tvPickSelectCount: TextView
    private lateinit var cardPickBulkAction: CardView
    private lateinit var tvPickBulkCount: TextView
    private lateinit var btnPickBulkPack: MaterialButton

    private lateinit var layoutEmptyPicking: View
    private lateinit var tvEmptyTitle: TextView
    private lateinit var tvEmptySubtitle: TextView
    private lateinit var btnEmptyGoShipping: MaterialButton

    private var allOrders: MutableList<Order> = mutableListOf()
    private var displayedOrders: MutableList<Order> = mutableListOf()
    private val selectedOrderIds = mutableSetOf<Long>()
    private var currentFilter = "pending" // "pending", "ready", "all"
    private lateinit var adapter: WarehouseOrderAdapter

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_warehouse_picking, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        dbHelper = MayoraSqliteHelper(requireContext())

        bindViews(view)
        setupRecyclerView()
        setupListeners()
        loadOrdersData()
    }

    override fun onResume() {
        super.onResume()
        if (isAdded) {
            loadOrdersData()
        }
    }

    private fun bindViews(view: View) {
        tvPickPendingCount = view.findViewById(R.id.tvPickPendingCount)
        tvPickReadyShipCount = view.findViewById(R.id.tvPickReadyShipCount)
        tvPickDeliveredCount = view.findViewById(R.id.tvPickDeliveredCount)
        rvWarehouseOrders = view.findViewById(R.id.rvWarehouseOrders)

        cardPickPending = view.findViewById(R.id.cardPickPending)
        cardPickReadyShip = view.findViewById(R.id.cardPickReadyShip)
        cardPickDelivered = view.findViewById(R.id.cardPickDelivered)

        chipPickPending = view.findViewById(R.id.chipPickPending)
        chipPickReady = view.findViewById(R.id.chipPickReady)
        chipPickAll = view.findViewById(R.id.chipPickAll)

        layoutPickSelectAll = view.findViewById(R.id.layoutPickSelectAll)
        cbPickSelectAll = view.findViewById(R.id.cbPickSelectAll)
        tvPickSelectCount = view.findViewById(R.id.tvPickSelectCount)
        cardPickBulkAction = view.findViewById(R.id.cardPickBulkAction)
        tvPickBulkCount = view.findViewById(R.id.tvPickBulkCount)
        btnPickBulkPack = view.findViewById(R.id.btnPickBulkPack)

        layoutEmptyPicking = view.findViewById(R.id.layoutEmptyPicking)
        tvEmptyTitle = view.findViewById(R.id.tvEmptyTitle)
        tvEmptySubtitle = view.findViewById(R.id.tvEmptySubtitle)
        btnEmptyGoShipping = view.findViewById(R.id.btnEmptyGoShipping)
    }

    private fun setupRecyclerView() {
        rvWarehouseOrders.layoutManager = LinearLayoutManager(requireContext())
        adapter = WarehouseOrderAdapter(
            context = requireContext(),
            orders = displayedOrders,
            selectedIds = selectedOrderIds,
            onActionClick = { order -> handleOrderAction(order) },
            onSelectionToggle = { updateBulkSelectionUi() }
        )
        rvWarehouseOrders.adapter = adapter
    }

    private fun setupListeners() {
        chipPickPending.setOnClickListener { setFilter("pending") }
        chipPickReady.setOnClickListener { setFilter("ready") }
        chipPickAll.setOnClickListener { setFilter("all") }

        cardPickPending.setOnClickListener { setFilter("pending") }
        cardPickReadyShip.setOnClickListener { setFilter("ready") }
        cardPickDelivered.setOnClickListener { setFilter("all") }

        btnEmptyGoShipping.setOnClickListener { navigateToShippingTab() }

        cbPickSelectAll.setOnCheckedChangeListener { _, isChecked ->
            val packable = getVisiblePackableOrders().map { it.id }
            selectedOrderIds.clear()
            if (isChecked) selectedOrderIds.addAll(packable)
            adapter.notifyDataSetChanged()
            updateBulkSelectionUi()
        }

        btnPickBulkPack.setOnClickListener {
            executeBulkPack()
        }
    }

    private fun getVisiblePackableOrders(): List<Order> {
        return displayedOrders.filter { isPendingPack(it) }
    }

    private fun isPendingPack(o: Order): Boolean {
        val ship = o.effectiveShippingStatus
        return ship in listOf("unprocessed", "picking")
    }

    private fun setFilter(filter: String) {
        currentFilter = filter
        selectedOrderIds.clear()
        updateChipStyles()
        filterAndDisplayOrders()
    }

    private fun updateChipStyles() {
        val chips = listOf(chipPickPending, chipPickReady, chipPickAll)
        val keys = listOf("pending", "ready", "all")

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

    private fun loadOrdersData() {
        val ctx = context ?: return
        ApiClient.getService(ctx).getWarehousePicking(filter = "all", perPage = 100)
            .enqueue(object : Callback<WarehousePickingResponse> {
                override fun onResponse(call: Call<WarehousePickingResponse>, response: Response<WarehousePickingResponse>) {
                    if (!isAdded) return
                    val remote = response.body()?.orders?.data
                    if (response.isSuccessful && remote != null) {
                        allOrders.clear()
                        allOrders.addAll(remote)
                        response.body()?.counts?.let { c ->
                            tvPickPendingCount.text = c.pending.toString()
                            tvPickReadyShipCount.text = c.packed.toString()
                            tvPickDeliveredCount.text = c.delivered.toString()
                        } ?: updateCountsLocally()
                        filterAndDisplayOrders()
                    } else {
                        loadFallbackPicking()
                    }
                }

                override fun onFailure(call: Call<WarehousePickingResponse>, t: Throwable) {
                    if (!isAdded) return
                    loadFallbackPicking()
                }
            })
    }

    private fun loadFallbackPicking() {
        val local = dbHelper.getAllOrders()
        val ctx = context ?: return
        SupabaseClient.fetchOrders(
            ctx,
            onSuccess = { remote ->
                if (!isAdded) return@fetchOrders
                allOrders.clear()
                allOrders.addAll(if (remote.isNotEmpty()) remote else local)
                updateCountsLocally()
                filterAndDisplayOrders()
            },
            onError = {
                if (!isAdded) return@fetchOrders
                allOrders.clear()
                allOrders.addAll(local)
                updateCountsLocally()
                filterAndDisplayOrders()
            }
        )
    }

    private fun updateCountsLocally() {
        var pending = 0
        var readyShip = 0
        var delivered = 0

        for (o in allOrders) {
            when (o.effectiveShippingStatus) {
                "delivered", "shipped" -> delivered++
                "ready_to_ship" -> readyShip++
                else -> pending++
            }
        }

        tvPickPendingCount.text = pending.toString()
        tvPickReadyShipCount.text = readyShip.toString()
        tvPickDeliveredCount.text = delivered.toString()
    }

    private fun filterAndDisplayOrders() {
        displayedOrders.clear()

        val filtered = allOrders.filter { o ->
            val ship = o.effectiveShippingStatus
            when (currentFilter) {
                "pending" -> isPendingPack(o)
                "ready" -> ship == "ready_to_ship"
                else -> true
            }
        }

        displayedOrders.addAll(filtered)
        selectedOrderIds.retainAll(getVisiblePackableOrders().map { it.id }.toSet())
        adapter.notifyDataSetChanged()
        updateBulkSelectionUi()

        if (displayedOrders.isEmpty()) {
            layoutEmptyPicking.visibility = View.VISIBLE
            rvWarehouseOrders.visibility = View.GONE

            when (currentFilter) {
                "pending" -> {
                    tvEmptyTitle.text = "Semua Pesanan Telah Dikemas"
                    tvEmptySubtitle.text = "Tidak ada antrean pending saat ini. Silakan buka tab Pengiriman untuk penugasan armada."
                    btnEmptyGoShipping.visibility = View.VISIBLE
                }
                "ready" -> {
                    tvEmptyTitle.text = "Belum Ada Pesanan Siap Kirim"
                    tvEmptySubtitle.text = "Kemas pesanan terlebih dahulu dari tab 'Perlu Dikemas'."
                    btnEmptyGoShipping.visibility = View.GONE
                }
                else -> {
                    tvEmptyTitle.text = "Belum Ada Pesanan"
                    tvEmptySubtitle.text = "Belum ada riwayat pesanan gudang saat ini."
                    btnEmptyGoShipping.visibility = View.GONE
                }
            }
        } else {
            layoutEmptyPicking.visibility = View.GONE
            rvWarehouseOrders.visibility = View.VISIBLE
        }
    }

    private fun updateBulkSelectionUi() {
        val packable = getVisiblePackableOrders()
        if (packable.isNotEmpty()) {
            layoutPickSelectAll.visibility = View.VISIBLE
            tvPickSelectCount.text = "${selectedOrderIds.size}/${packable.size}"
            cbPickSelectAll.setOnCheckedChangeListener(null)
            cbPickSelectAll.isChecked = selectedOrderIds.size == packable.size
            cbPickSelectAll.setOnCheckedChangeListener { _, isChecked ->
                selectedOrderIds.clear()
                if (isChecked) selectedOrderIds.addAll(packable.map { it.id })
                adapter.notifyDataSetChanged()
                updateBulkSelectionUi()
            }
        } else {
            layoutPickSelectAll.visibility = View.GONE
        }

        if (selectedOrderIds.isNotEmpty()) {
            cardPickBulkAction.visibility = View.VISIBLE
            tvPickBulkCount.text = "${selectedOrderIds.size} pesanan dipilih"
            btnPickBulkPack.text = "Kemas & Teruskan (${selectedOrderIds.size})"
        } else {
            cardPickBulkAction.visibility = View.GONE
        }
    }

    private fun executeBulkPack() {
        if (selectedOrderIds.isEmpty()) return
        val ids = selectedOrderIds.toList()
        val ctx = requireContext()

        ApiClient.getService(ctx).packSelectedOrders(PackSelectedRequest(order_ids = ids))
            .enqueue(object : Callback<ApiResponse> {
                override fun onResponse(call: Call<ApiResponse>, response: Response<ApiResponse>) {
                    if (!isAdded) return
                    if (response.isSuccessful) {
                        for (id in ids) {
                            val ord = allOrders.find { it.id == id }
                            val qty = (ord?.total_qty ?: 1).coerceAtLeast(1)
                            dbHelper.adjustProductStock(1, -qty)
                            dbHelper.updateOrderStatus(id, "ready_to_ship")
                            SupabaseClient.updateOrderStatus(ctx, id, "ready_to_ship", ord?.tracking_number)
                        }
                        finishBulkPack(ids.size)
                    } else {
                        val errBody = response.errorBody()?.string().orEmpty()
                        Toast.makeText(
                            requireContext(),
                            "Gagal mengemas pesanan (HTTP ${response.code()}). ${errBody.take(120)}",
                            Toast.LENGTH_LONG
                        ).show()
                        loadOrdersData()
                    }
                }

                override fun onFailure(call: Call<ApiResponse>, t: Throwable) {
                    if (!isAdded) return
                    for (id in ids) {
                        val ord = allOrders.find { it.id == id }
                        val qty = (ord?.total_qty ?: 1).coerceAtLeast(1)
                        dbHelper.adjustProductStock(1, -qty)
                        dbHelper.updateOrderStatus(id, "ready_to_ship")
                        SupabaseClient.updateOrderStatus(ctx, id, "ready_to_ship", ord?.tracking_number)
                    }
                    finishBulkPack(ids.size)
                }
            })
    }

    private fun finishBulkPack(count: Int) {
        AudioNotificationHelper.playBeepSuccess()
        Toast.makeText(requireContext(), "$count pesanan selesai dipacking dan diteruskan ke Pengiriman!", Toast.LENGTH_LONG).show()
        selectedOrderIds.clear()
        loadOrdersData()
    }

    private fun handleOrderAction(order: Order) {
        val ship = order.effectiveShippingStatus
        when (ship) {
            "delivered" -> Toast.makeText(requireContext(), "Pesanan sudah selesai diterima oleh reseller.", Toast.LENGTH_SHORT).show()
            "shipped" -> Toast.makeText(requireContext(), "Pesanan sedang dalam pengantaran oleh kurir.", Toast.LENGTH_SHORT).show()
            "ready_to_ship" -> navigateToShippingTab()
            else -> showPackingDialog(order)
        }
    }

    private fun showPackingDialog(order: Order) {
        val container = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 24, 48, 24)
        }

        val store = order.store_name?.ifBlank { "Toko Mitra Mayora" } ?: "Toko Mitra Mayora"
        val qty = if (order.total_qty > 0) order.total_qty else 1

        val tvInfo = TextView(requireContext()).apply {
            text = "Form 1x Kemas & Teruskan (Gudang):\nToko: $store\nMuatan: $qty Karton Mayora"
            textSize = 12f
            typeface = android.graphics.Typeface.DEFAULT_BOLD
            setTextColor(resources.getColor(R.color.slate_800, null))
            setPadding(0, 0, 0, 12)
        }
        container.addView(tvInfo)

        val tilWeight = TextInputLayout(requireContext(), null, com.google.android.material.R.style.Widget_MaterialComponents_TextInputLayout_OutlinedBox).apply {
            hint = "Berat Aktual Paket (kg)"
        }
        val etWeight = TextInputEditText(tilWeight.context).apply {
            val estWeight = if (order.package_weight > 0) order.package_weight else (qty * 7.2)
            setText("${String.format(Locale.US, "%.1f", estWeight)} kg")
        }
        tilWeight.addView(etWeight)
        container.addView(tilWeight)

        val tilDim = TextInputLayout(requireContext(), null, com.google.android.material.R.style.Widget_MaterialComponents_TextInputLayout_OutlinedBox).apply {
            hint = "Dimensi Paket (P x L x T cm)"
            setPadding(0, 12, 0, 0)
        }
        val etDim = TextInputEditText(tilDim.context).apply {
            setText("45 x 30 x 25 cm")
        }
        tilDim.addView(etDim)
        container.addView(tilDim)

        AlertDialog.Builder(requireContext())
            .setTitle("Kemas Pesanan #${order.calculation_code}")
            .setView(container)
            .setPositiveButton("Kemas & Teruskan") { _, _ ->
                val weightVal = etWeight.text?.toString()?.replace("kg", "", true)?.replace(',', '.')?.trim()?.toDoubleOrNull()
                val dimVal = etDim.text?.toString()?.trim()?.ifEmpty { "45 x 30 x 25 cm" }
                val packReq = PackSelectedRequest(
                    order_ids = listOf(order.id),
                    package_weight = weightVal,
                    package_dimension = dimVal
                )

                ApiClient.getService(requireContext()).packSelectedOrders(packReq).enqueue(object : Callback<ApiResponse> {
                    override fun onResponse(call: Call<ApiResponse>, response: Response<ApiResponse>) {
                        if (!isAdded) return
                        if (response.isSuccessful) {
                            dbHelper.adjustProductStock(1, -qty)
                            dbHelper.updateOrderStatus(order.id, "ready_to_ship")
                            SupabaseClient.updateOrderStatus(requireContext(), order.id, "ready_to_ship", order.tracking_number)
                            onSinglePackDone(order, store, qty)
                        } else {
                            val errBody = response.errorBody()?.string().orEmpty()
                            Toast.makeText(
                                requireContext(),
                                "Gagal mengemas pesanan (HTTP ${response.code()}). ${errBody.take(120)}",
                                Toast.LENGTH_LONG
                            ).show()
                            loadOrdersData()
                        }
                    }

                    override fun onFailure(call: Call<ApiResponse>, t: Throwable) {
                        if (!isAdded) return
                        dbHelper.adjustProductStock(1, -qty)
                        dbHelper.updateOrderStatus(order.id, "ready_to_ship")
                        SupabaseClient.updateOrderStatus(requireContext(), order.id, "ready_to_ship", order.tracking_number)
                        onSinglePackDone(order, store, qty)
                    }
                })
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun onSinglePackDone(order: Order, store: String, qty: Int) {
        AudioNotificationHelper.playBeepSuccess()
        loadOrdersData()
        showPostPackingDialog(order, store, qty)
    }

    private fun showPostPackingDialog(order: Order, store: String, qty: Int) {
        AlertDialog.Builder(requireContext())
            .setTitle("Pesanan Selesai Dikemas! 📦")
            .setMessage("Pesanan #${order.calculation_code} ($qty karton) untuk $store berhasil dikemas dan diteruskan ke dock Pengiriman.\n\nApakah Anda ingin langsung membuka tab Pengiriman untuk menugaskan armada kurir?")
            .setPositiveButton("Lanjut ke Pengiriman ➔") { _, _ -> navigateToShippingTab() }
            .setNegativeButton("Kemas Pesanan Lain", null)
            .show()
    }

    private fun navigateToShippingTab() {
        (activity as? MainActivity)?.let { act ->
            act.findViewById<BottomNavigationView>(R.id.bottomNav)
                ?.selectedItemId = R.id.nav_warehouse_shipping
        }
    }

    class WarehouseOrderAdapter(
        private val context: Context,
        private val orders: List<Order>,
        private val selectedIds: MutableSet<Long>,
        private val onActionClick: (Order) -> Unit,
        private val onSelectionToggle: () -> Unit
    ) : RecyclerView.Adapter<WarehouseOrderAdapter.WhViewHolder>() {

        class WhViewHolder(v: View) : RecyclerView.ViewHolder(v) {
            val cbSelect: CheckBox = v.findViewById(R.id.cbWhSelectOrder)
            val tvCode: TextView = v.findViewById(R.id.tvWhOrderCode)
            val tvStatus: TextView = v.findViewById(R.id.tvWhOrderStatus)
            val tvStore: TextView = v.findViewById(R.id.tvWhStoreName)
            val tvAddress: TextView = v.findViewById(R.id.tvWhAddress)
            val tvQty: TextView = v.findViewById(R.id.tvWhQty)
            val btnAction: MaterialButton = v.findViewById(R.id.btnWhAction)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): WhViewHolder {
            val v = LayoutInflater.from(context).inflate(R.layout.item_warehouse_order, parent, false)
            return WhViewHolder(v)
        }

        override fun onBindViewHolder(holder: WhViewHolder, position: Int) {
            val o = orders[position]
            holder.tvCode.text = "#${o.calculation_code ?: o.id}"
            holder.tvStore.text = o.store_name ?: "Toko Mitra Mayora"
            holder.tvAddress.text = "👤 ${o.displayRecipientName} · ${o.displayShippingAddress}"
            holder.tvQty.text = "Muatan: ${o.total_qty} Karton"

            val ship = o.effectiveShippingStatus
            val canPack = ship in listOf("unprocessed", "picking")

            if (canPack) {
                holder.cbSelect.visibility = View.VISIBLE
                holder.cbSelect.setOnCheckedChangeListener(null)
                holder.cbSelect.isChecked = selectedIds.contains(o.id)
                holder.cbSelect.setOnCheckedChangeListener { _, isChecked ->
                    if (isChecked) selectedIds.add(o.id) else selectedIds.remove(o.id)
                    onSelectionToggle()
                }
            } else {
                holder.cbSelect.visibility = View.GONE
            }

            when (ship) {
                "delivered" -> {
                    holder.tvStatus.text = "Selesai"
                    holder.tvStatus.setTextColor(Color.parseColor("#059669"))
                    holder.tvStatus.setBackgroundResource(R.drawable.bg_badge_emerald)
                    holder.btnAction.text = "Terkirim"
                    holder.btnAction.isEnabled = false
                    holder.btnAction.setBackgroundColor(Color.parseColor("#94A3B8"))
                }
                "shipped", "in_transit" -> {
                    holder.tvStatus.text = "Dibawa Kurir"
                    holder.tvStatus.setTextColor(Color.parseColor("#D97706"))
                    holder.tvStatus.setBackgroundResource(R.drawable.bg_badge_amber)
                    holder.btnAction.text = "Di Kurir"
                    holder.btnAction.isEnabled = false
                    holder.btnAction.setBackgroundColor(Color.parseColor("#94A3B8"))
                }
                "ready_to_ship" -> {
                    holder.tvStatus.text = "Siap Ditugaskan"
                    holder.tvStatus.setTextColor(Color.parseColor("#2563EB"))
                    holder.tvStatus.setBackgroundResource(R.drawable.bg_badge_blue)
                    holder.btnAction.text = "Ke Pengiriman ➔"
                    holder.btnAction.isEnabled = true
                    holder.btnAction.setBackgroundColor(Color.parseColor("#2563EB"))
                }
                else -> {
                    holder.tvStatus.text = "Menunggu Kemas"
                    holder.tvStatus.setTextColor(Color.parseColor("#C8102E"))
                    holder.tvStatus.setBackgroundResource(R.drawable.bg_badge_rose)
                    holder.btnAction.text = "1x Kemas"
                    holder.btnAction.isEnabled = true
                    holder.btnAction.setBackgroundColor(Color.parseColor("#059669"))
                }
            }

            holder.btnAction.setOnClickListener { onActionClick(o) }
        }

        override fun getItemCount(): Int = orders.size
    }
}
