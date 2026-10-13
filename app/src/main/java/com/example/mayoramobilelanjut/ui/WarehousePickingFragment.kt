package com.example.mayoramobilelanjut.ui

import android.app.AlertDialog
import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.mayoramobilelanjut.R
import com.example.mayoramobilelanjut.database.MayoraSqliteHelper
import com.example.mayoramobilelanjut.model.Order
import com.example.mayoramobilelanjut.supabase.SupabaseClient
import com.example.mayoramobilelanjut.util.AudioNotificationHelper
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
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

    private lateinit var layoutEmptyPicking: View
    private lateinit var tvEmptyTitle: TextView
    private lateinit var tvEmptySubtitle: TextView
    private lateinit var btnEmptyGoShipping: MaterialButton

    private var allOrders: MutableList<Order> = mutableListOf()
    private var displayedOrders: MutableList<Order> = mutableListOf()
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
            onActionClick = { order ->
                handleOrderAction(order)
            }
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

        btnEmptyGoShipping.setOnClickListener {
            navigateToShippingTab()
        }
    }

    private fun setFilter(filter: String) {
        currentFilter = filter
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
        val orders = dbHelper.getAllOrders()
        allOrders.clear()
        allOrders.addAll(orders)

        var pending = 0
        var readyShip = 0
        var delivered = 0

        for (o in orders) {
            when (o.status) {
                "delivered" -> delivered++
                "in_transit", "ready_to_pick", "shipped" -> readyShip++
                else -> pending++
            }
        }

        tvPickPendingCount.text = pending.toString()
        tvPickReadyShipCount.text = readyShip.toString()
        tvPickDeliveredCount.text = delivered.toString()

        filterAndDisplayOrders()
    }

    private fun filterAndDisplayOrders() {
        displayedOrders.clear()

        val filtered = allOrders.filter { o ->
            when (currentFilter) {
                "pending" -> o.status != "ready_to_pick" && o.status != "shipped" && o.status != "in_transit" && o.status != "delivered"
                "ready" -> o.status == "ready_to_pick"
                else -> true
            }
        }

        displayedOrders.addAll(filtered)
        adapter.notifyDataSetChanged()

        if (displayedOrders.isEmpty()) {
            layoutEmptyPicking.visibility = View.VISIBLE
            rvWarehouseOrders.visibility = View.GONE

            when (currentFilter) {
                "pending" -> {
                    tvEmptyTitle.text = "Semua Pesanan Telah Dikemas"
                    tvEmptySubtitle.text = "Tidak ada antrean pending saat ini. Silakan buka tab Pengiriman untuk serah terima kurir & armada."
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

    private fun handleOrderAction(order: Order) {
        when {
            order.status == "delivered" -> {
                Toast.makeText(requireContext(), "Pesanan sudah selesai diterima oleh reseller.", Toast.LENGTH_SHORT).show()
            }
            order.status == "in_transit" || order.status == "shipped" -> {
                Toast.makeText(requireContext(), "Pesanan sedang dalam pengantaran oleh kurir armada.", Toast.LENGTH_SHORT).show()
            }
            order.status == "ready_to_pick" -> {
                // Langsung arahkan ke tab Pengiriman tempat dock kurir berada
                navigateToShippingTab()
            }
            else -> {
                // Pending picking & packing
                showPackingDialog(order)
            }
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
            text = "Form Kemas Pesanan (Alur Gudang SRS UR-17):\nToko: $store\nMuatan: $qty Karton Mayora"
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
            val weightFormatted = String.format(Locale.US, "%.1f", estWeight)
            setText("$weightFormatted kg")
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
            .setPositiveButton("Selesai Kemas") { _, _ ->
                // Otomatis potong stok gudang
                dbHelper.adjustProductStock(1, -qty)
                dbHelper.updateOrderStatus(order.id, "ready_to_pick")
                SupabaseClient.updateOrderStatus(requireContext(), order.id, "ready_to_pick", order.tracking_number)
                AudioNotificationHelper.playBeepSuccess()

                // Refresh antrean packing (otomatis hilang dari antrean Perlu Dikemas)
                loadOrdersData()

                // Dialog pilihan efisien: Lanjut ke Pengiriman atau Kemas Pesanan Lainnya
                showPostPackingDialog(order, store, qty)
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun showPostPackingDialog(order: Order, store: String, qty: Int) {
        AlertDialog.Builder(requireContext())
            .setTitle("Pesanan Selesai Dikemas! 📦")
            .setMessage("Pesanan #${order.calculation_code} ($qty karton) untuk $store berhasil dikemas dan dipindahkan ke dock Pengiriman.\n\nApakah Anda ingin langsung membuka tab Pengiriman untuk serah terima armada kurir?")
            .setPositiveButton("Lanjut ke Pengiriman ➔") { _, _ ->
                navigateToShippingTab()
            }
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
        private val context: android.content.Context,
        private val orders: List<Order>,
        private val onActionClick: (Order) -> Unit
    ) : RecyclerView.Adapter<WarehouseOrderAdapter.WhViewHolder>() {

        class WhViewHolder(v: View) : RecyclerView.ViewHolder(v) {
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
            holder.tvCode.text = "#${o.calculation_code}"
            holder.tvStore.text = o.store_name ?: "Toko Mitra Mayora"
            holder.tvAddress.text = o.shipping_address ?: "Kediri"
            holder.tvQty.text = "Muatan: ${o.total_qty} Karton"

            when (o.status) {
                "delivered" -> {
                    holder.tvStatus.text = "Selesai"
                    holder.tvStatus.setTextColor(Color.parseColor("#059669"))
                    holder.tvStatus.setBackgroundResource(R.drawable.bg_badge_emerald)
                    holder.btnAction.text = "Terkirim"
                    holder.btnAction.isEnabled = false
                    holder.btnAction.setBackgroundColor(Color.parseColor("#94A3B8"))
                }
                "in_transit" -> {
                    holder.tvStatus.text = "Dalam Antar"
                    holder.tvStatus.setTextColor(Color.parseColor("#D97706"))
                    holder.tvStatus.setBackgroundResource(R.drawable.bg_badge_amber)
                    holder.btnAction.text = "Di Kurir"
                    holder.btnAction.isEnabled = false
                    holder.btnAction.setBackgroundColor(Color.parseColor("#94A3B8"))
                }
                "ready_to_pick" -> {
                    holder.tvStatus.text = "Siap Kirim"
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
                    holder.btnAction.text = "Kemas Dus"
                    holder.btnAction.isEnabled = true
                    holder.btnAction.setBackgroundColor(Color.parseColor("#059669"))
                }
            }

            holder.btnAction.setOnClickListener { onActionClick(o) }
        }

        override fun getItemCount(): Int = orders.size
    }
}
