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
import android.widget.*
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.mayoramobilelanjut.R
import com.example.mayoramobilelanjut.database.MayoraSqliteHelper
import com.example.mayoramobilelanjut.model.Order
import com.example.mayoramobilelanjut.util.AudioNotificationHelper
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText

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

    private lateinit var rvShippingOrders: RecyclerView
    private lateinit var layoutEmptyShipping: View

    private lateinit var shippingAdapter: ShippingOrderAdapter
    private var allOrders: MutableList<Order> = mutableListOf()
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

        rvShippingOrders = view.findViewById(R.id.rvShippingOrders)
        layoutEmptyShipping = view.findViewById(R.id.layoutEmptyShipping)
    }

    private fun setupRecyclerView() {
        rvShippingOrders.layoutManager = LinearLayoutManager(requireContext())
        shippingAdapter = ShippingOrderAdapter(
            context = requireContext(),
            onAssignClick = { order -> showAssignFleetDialog(order) },
            onViewPodClick = { order -> viewPodDetail(order) }
        )
        rvShippingOrders.adapter = shippingAdapter
    }

    private fun setupListeners() {
        chipShipAll.setOnClickListener { setFilter("all") }
        chipShipReady.setOnClickListener { setFilter("ready") }
        chipShipTransit.setOnClickListener { setFilter("transit") }
        chipShipDelivered.setOnClickListener { setFilter("delivered") }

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
        updateChipStyles()
        filterOrders()
    }

    private fun updateChipStyles() {
        val chips = listOf(chipShipAll, chipShipReady, chipShipTransit, chipShipDelivered)
        val keys = listOf("all", "ready", "transit", "delivered")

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
        val orders = dbHelper.getAllOrders()
        allOrders.clear()
        allOrders.addAll(orders)

        var ready = 0
        var transit = 0
        var delivered = 0

        for (o in orders) {
            when (o.status) {
                "delivered" -> delivered++
                "shipped", "in_transit" -> transit++
                else -> ready++
            }
        }

        tvShipReadyCount.text = ready.toString()
        tvShipTransitCount.text = transit.toString()
        tvShipDeliveredTodayCount.text = delivered.toString()
        tvShipTotalDeliveredCount.text = delivered.toString()

        filterOrders()
    }

    private fun filterOrders() {
        val filtered = allOrders.filter { o ->
            val matchStatus = when (currentFilter) {
                "all" -> true
                "ready" -> o.status != "shipped" && o.status != "in_transit" && o.status != "delivered"
                "transit" -> o.status == "shipped" || o.status == "in_transit"
                "delivered" -> o.status == "delivered"
                else -> true
            }

            val q = currentSearch.lowercase()
            val matchQuery = q.isEmpty() ||
                    (o.calculation_code?.lowercase()?.contains(q) == true) ||
                    (o.store_name?.lowercase()?.contains(q) == true) ||
                    (o.recipient_name?.lowercase()?.contains(q) == true) ||
                    (o.shipping_address?.lowercase()?.contains(q) == true)

            matchStatus && matchQuery
        }

        shippingAdapter.setOrders(filtered)
        if (filtered.isEmpty()) {
            layoutEmptyShipping.visibility = View.VISIBLE
            rvShippingOrders.visibility = View.GONE
        } else {
            layoutEmptyShipping.visibility = View.GONE
            rvShippingOrders.visibility = View.VISIBLE
        }
    }

    private fun showAssignFleetDialog(order: Order) {
        val container = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 24, 48, 24)
        }

        val tvInfo = TextView(requireContext()).apply {
            text = "Pesanan #${order.calculation_code}\n${order.store_name} - ${order.total_qty} Karton"
            textSize = 13f
            setTextColor(Color.parseColor("#0F172A"))
            setTypeface(null, android.graphics.Typeface.BOLD)
            setPadding(0, 0, 0, 16)
        }
        container.addView(tvInfo)

        // Courier Spinner
        val tvCourierLabel = TextView(requireContext()).apply {
            text = "Pilih Kurir Armada:"
            textSize = 12f
            setTextColor(Color.parseColor("#475569"))
        }
        container.addView(tvCourierLabel)

        val couriers = arrayOf("Bambang Kurir (Driver Utama)", "Joko Susilo (Driver Hub)", "Eko Prasetyo (Driver Cadangan)")
        val spCourier = Spinner(requireContext()).apply {
            adapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_dropdown_item, couriers)
            setPadding(0, 8, 0, 16)
        }
        container.addView(spCourier)

        // Fleet Spinner
        val tvFleetLabel = TextView(requireContext()).apply {
            text = "Pilih Armada Mobil Box Mayora:"
            textSize = 12f
            setTextColor(Color.parseColor("#475569"))
        }
        container.addView(tvFleetLabel)

        val fleets = arrayOf(
            "AG 8924 MYR (Isuzu Elf Box 2.5 Ton)",
            "AG 9421 PQR (Mitsubishi Canter 3.0 Ton)",
            "AG 7731 MYR (Daihatsu Gran Max Box 1.2 Ton)"
        )
        val spFleet = Spinner(requireContext()).apply {
            adapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_dropdown_item, fleets)
            setPadding(0, 8, 0, 16)
        }
        container.addView(spFleet)

        // Resi
        val tvResiLabel = TextView(requireContext()).apply {
            text = "Nomor Resi Mayora (Auto):"
            textSize = 12f
            setTextColor(Color.parseColor("#475569"))
        }
        container.addView(tvResiLabel)

        val generatedResi = order.tracking_number ?: "MYR-BOX-${(100000..999999).random()}"
        val etResi = EditText(requireContext()).apply {
            setText(generatedResi)
            textSize = 13f
            setTextColor(Color.parseColor("#C8102E"))
            setTypeface(null, android.graphics.Typeface.BOLD)
            setPadding(0, 8, 0, 16)
        }
        container.addView(etResi)

        val tvCost = TextView(requireContext()).apply {
            text = "Ongkos Kirim: Rp 0 (Armada Internal Mayora)"
            textSize = 12f
            setTextColor(Color.parseColor("#059669"))
            setTypeface(null, android.graphics.Typeface.BOLD)
        }
        container.addView(tvCost)

        AlertDialog.Builder(requireContext())
            .setTitle("Tugaskan Armada & Resi")
            .setView(container)
            .setPositiveButton("Simpan & Serahkan ke Kurir") { _, _ ->
                val finalResi = etResi.text.toString().trim().ifEmpty { generatedResi }
                val selectedFleet = spFleet.selectedItem.toString().split(" ")[0] + " " + spFleet.selectedItem.toString().split(" ")[1] + " " + spFleet.selectedItem.toString().split(" ")[2]
                val selectedCourier = spCourier.selectedItem.toString().split(" ")[0] + " " + spCourier.selectedItem.toString().split(" ")[1]

                dbHelper.updateOrderShipment(order.id, finalResi, "shipped")
                AudioNotificationHelper.playBeepSuccess()
                Toast.makeText(requireContext(), "Pesanan #${order.calculation_code} diserahkan ke $selectedCourier ($selectedFleet). Resi: $finalResi", Toast.LENGTH_LONG).show()
                loadShippingData()
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun viewPodDetail(order: Order) {
        val intent = Intent(requireContext(), PodDetailActivity::class.java).apply {
            putExtra("order", order)
        }
        startActivity(intent)
    }

    class ShippingOrderAdapter(
        private val context: Context,
        private val onAssignClick: (Order) -> Unit,
        private val onViewPodClick: (Order) -> Unit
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
            holder.tvShipOrderCode.text = "#${order.calculation_code ?: "ORD-${order.id}"}"
            holder.tvShipStoreName.text = order.store_name ?: "Toko Reseller Mayora"
            holder.tvShipRecipient.text = "Penerima: ${order.recipient_name ?: "Reseller"} (${order.recipient_phone ?: "-"})"
            holder.tvShipAddress.text = order.shipping_address ?: "Alamat terdaftar Kediri"

            holder.tvShipQtyTotal.text = "${order.total_qty} Karton"
            val fmtPrice = "Rp " + String.format("%,d", order.total.toLong()).replace(',', '.')
            holder.tvShipPriceTotal.text = fmtPrice

            when (order.status) {
                "delivered" -> {
                    holder.tvShipStatusBadge.text = "Terkirim (POD)"
                    holder.tvShipStatusBadge.setBackgroundResource(R.drawable.bg_badge_emerald)
                    holder.tvShipStatusBadge.setTextColor(Color.parseColor("#059669"))

                    holder.tvShipFleetInfo.text = "Armada: Isuzu Elf Box | Driver: Bambang Kurir"
                    holder.tvShipTrackingNumber.text = "No. Resi: ${order.tracking_number ?: "MYR-BOX-DELIVERED"}"

                    holder.btnAssignShipment.text = "Ubah Armada"
                    holder.btnAssignShipment.visibility = View.GONE
                    holder.btnViewPod.visibility = View.VISIBLE
                }
                "shipped", "in_transit" -> {
                    holder.tvShipStatusBadge.text = "Dalam Antaran"
                    holder.tvShipStatusBadge.setBackgroundResource(R.drawable.bg_badge_blue)
                    holder.tvShipStatusBadge.setTextColor(Color.parseColor("#2563EB"))

                    holder.tvShipFleetInfo.text = "Armada Box Mayora (AG 8924 MYR) | Kurir: Bambang Kurir"
                    holder.tvShipTrackingNumber.text = "No. Resi: ${order.tracking_number ?: "MYR-BOX-INTRANSIT"}"

                    holder.btnAssignShipment.text = "Ubah Armada"
                    holder.btnAssignShipment.visibility = View.VISIBLE
                    holder.btnViewPod.visibility = View.GONE
                }
                else -> {
                    holder.tvShipStatusBadge.text = "Siap Kirim"
                    holder.tvShipStatusBadge.setBackgroundResource(R.drawable.bg_badge_amber)
                    holder.tvShipStatusBadge.setTextColor(Color.parseColor("#D97706"))

                    holder.tvShipFleetInfo.text = "Armada: Belum Ditugaskan"
                    holder.tvShipTrackingNumber.text = "No. Resi: Belum Dicetak"

                    holder.btnAssignShipment.text = "Tugaskan Armada"
                    holder.btnAssignShipment.visibility = View.VISIBLE
                    holder.btnViewPod.visibility = View.GONE
                }
            }

            holder.btnAssignShipment.setOnClickListener { onAssignClick(order) }
            holder.btnViewPod.setOnClickListener { onViewPodClick(order) }
        }

        override fun getItemCount(): Int = orders.size

        class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
            val tvShipOrderCode: TextView = view.findViewById(R.id.tvShipOrderCode)
            val tvShipStatusBadge: TextView = view.findViewById(R.id.tvShipStatusBadge)
            val tvShipStoreName: TextView = view.findViewById(R.id.tvShipStoreName)
            val tvShipRecipient: TextView = view.findViewById(R.id.tvShipRecipient)
            val tvShipAddress: TextView = view.findViewById(R.id.tvShipAddress)
            val tvShipFleetInfo: TextView = view.findViewById(R.id.tvShipFleetInfo)
            val tvShipTrackingNumber: TextView = view.findViewById(R.id.tvShipTrackingNumber)
            val tvShipQtyTotal: TextView = view.findViewById(R.id.tvShipQtyTotal)
            val tvShipPriceTotal: TextView = view.findViewById(R.id.tvShipPriceTotal)
            val btnAssignShipment: MaterialButton = view.findViewById(R.id.btnAssignShipment)
            val btnViewPod: MaterialButton = view.findViewById(R.id.btnViewShipPod)
        }
    }
}
