package com.example.mayoramobilelanjut.ui

import android.app.AlertDialog
import android.graphics.Color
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
import com.example.mayoramobilelanjut.database.MayoraSqliteHelper
import com.example.mayoramobilelanjut.model.Order
import com.example.mayoramobilelanjut.util.AudioNotificationHelper
import com.google.android.material.button.MaterialButton

class WarehousePickingFragment : Fragment() {

    private lateinit var dbHelper: MayoraSqliteHelper

    private lateinit var tvPickPendingCount: TextView
    private lateinit var tvPickReadyShipCount: TextView
    private lateinit var tvPickDeliveredCount: TextView
    private lateinit var rvWarehouseOrders: RecyclerView

    private var ordersList: MutableList<Order> = mutableListOf()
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

        tvPickPendingCount = view.findViewById(R.id.tvPickPendingCount)
        tvPickReadyShipCount = view.findViewById(R.id.tvPickReadyShipCount)
        tvPickDeliveredCount = view.findViewById(R.id.tvPickDeliveredCount)
        rvWarehouseOrders = view.findViewById(R.id.rvWarehouseOrders)

        setupRecyclerView()
        loadOrdersData()
    }

    private fun setupRecyclerView() {
        rvWarehouseOrders.layoutManager = LinearLayoutManager(requireContext())
        adapter = WarehouseOrderAdapter(
            context = requireContext(),
            orders = ordersList,
            onActionClick = { order ->
                handleOrderAction(order)
            }
        )
        rvWarehouseOrders.adapter = adapter
    }

    private fun loadOrdersData() {
        val orders = dbHelper.getAllOrders()
        ordersList.clear()
        ordersList.addAll(orders)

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

        adapter.notifyDataSetChanged()
    }

    private fun handleOrderAction(order: Order) {
        when {
            order.status == "delivered" -> {
                Toast.makeText(requireContext(), "Pesanan sudah selesai diterima oleh reseller.", Toast.LENGTH_SHORT).show()
            }
            order.status == "in_transit" -> {
                Toast.makeText(requireContext(), "Pesanan sedang dalam pengantaran oleh kurir armada.", Toast.LENGTH_SHORT).show()
            }
            order.status == "ready_to_pick" -> {
                AlertDialog.Builder(requireContext())
                    .setTitle("Dock Pengiriman (Ready to Pick)")
                    .setMessage("Pesanan #${order.calculation_code} sudah selesai dikemas (${order.total_qty} karton) dan siap di dock penjemputan.\n\nLanjutkan penugasan armada pengiriman?")
                    .setPositiveButton("Tugaskan Pengiriman") { _, _ ->
                        showAssignShippingDialog(order)
                    }
                    .setNegativeButton("Tutup", null)
                    .show()
            }
            else -> {
                // Pending picking & packing
                showPackingDialog(order)
            }
        }
    }

    private fun showPackingDialog(order: Order) {
        val container = android.widget.LinearLayout(requireContext()).apply {
            orientation = android.widget.LinearLayout.VERTICAL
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

        val tilWeight = com.google.android.material.textfield.TextInputLayout(requireContext(), null, com.google.android.material.R.style.Widget_MaterialComponents_TextInputLayout_OutlinedBox).apply {
            hint = "Berat Aktual Paket (kg)"
        }
        val etWeight = com.google.android.material.textfield.TextInputEditText(tilWeight.context).apply {
            val estWeight = if (order.package_weight > 0) order.package_weight else (qty * 7.2)
            val weightFormatted = String.format(java.util.Locale.US, "%.1f", estWeight)
            setText("$weightFormatted kg")
        }
        tilWeight.addView(etWeight)
        container.addView(tilWeight)

        val tilDim = com.google.android.material.textfield.TextInputLayout(requireContext(), null, com.google.android.material.R.style.Widget_MaterialComponents_TextInputLayout_OutlinedBox).apply {
            hint = "Dimensi Paket (P x L x T cm)"
            setPadding(0, 12, 0, 0)
        }
        val etDim = com.google.android.material.textfield.TextInputEditText(tilDim.context).apply {
            setText("45 x 30 x 25 cm")
        }
        tilDim.addView(etDim)
        container.addView(tilDim)

        AlertDialog.Builder(requireContext())
            .setTitle("Kemas Pesanan #${order.calculation_code}")
            .setView(container)
            .setPositiveButton("Kemas & Teruskan ke Kurir (Potong Stok)") { _, _ ->
                // Otomatis potong stok gudang
                dbHelper.adjustProductStock(1, -qty)
                dbHelper.updateOrderStatus(order.id, "ready_to_pick")
                com.example.mayoramobilelanjut.supabase.SupabaseClient.updateOrderStatus(requireContext(), order.id, "ready_to_pick", order.tracking_number)
                AudioNotificationHelper.playBeepSuccess()
                Toast.makeText(requireContext(), "Pesanan #${order.calculation_code} dikemas, stok dipotong otomatis ($qty karton), & siap di dock kurir!", Toast.LENGTH_LONG).show()
                loadOrdersData()
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun showAssignShippingDialog(order: Order) {
        val container = android.widget.LinearLayout(requireContext()).apply {
            orientation = android.widget.LinearLayout.VERTICAL
            setPadding(48, 24, 48, 24)
        }

        val tvInfo = TextView(requireContext()).apply {
            text = "Penugasan Kurir & Armada Mobil Box (SRS UR-19):\nBiaya Pengiriman: Rp 0 (Armada Internal Mayora)"
            textSize = 12f
            typeface = android.graphics.Typeface.DEFAULT_BOLD
            setTextColor(resources.getColor(R.color.slate_800, null))
            setPadding(0, 0, 0, 12)
        }
        container.addView(tvInfo)

        val tvKurirLabel = TextView(requireContext()).apply {
            text = "Pilih Petugas Kurir Internal:"
            textSize = 11f
            setTextColor(resources.getColor(R.color.slate_600, null))
        }
        container.addView(tvKurirLabel)

        val spKurir = android.widget.Spinner(requireContext()).apply {
            val list = arrayOf("Bambang Kurir Mayora (ID: KUR-01)", "Joko Kurir (ID: KUR-02)", "Eko Kurir (ID: KUR-03)")
            adapter = android.widget.ArrayAdapter(requireContext(), android.R.layout.simple_spinner_dropdown_item, list)
        }
        container.addView(spKurir)

        val tvFleetLabel = TextView(requireContext()).apply {
            text = "Pilih Armada Mobil Box (Plat Nomor):"
            textSize = 11f
            setTextColor(resources.getColor(R.color.slate_600, null))
            setPadding(0, 12, 0, 0)
        }
        container.addView(tvFleetLabel)

        val spFleet = android.widget.Spinner(requireContext()).apply {
            val fleets = arrayOf("AG 8924 MYR - Isuzu Elf Box Pendingin (2.5T)", "AG 9421 PQR - Daihatsu Gran Max Box (1.5T)", "AG 7731 MYR - Mitsubishi Canter HD (4.0T)")
            adapter = android.widget.ArrayAdapter(requireContext(), android.R.layout.simple_spinner_dropdown_item, fleets)
        }
        container.addView(spFleet)

        AlertDialog.Builder(requireContext())
            .setTitle("Penugasan Pengiriman #${order.calculation_code}")
            .setView(container)
            .setPositiveButton("Simpan Penugasan Kurir & Armada") { _, _ ->
                val chosenKurir = spKurir.selectedItem.toString().split(" (")[0]
                val chosenFleet = spFleet.selectedItem.toString().split(" -")[0]
                dbHelper.updateOrderStatus(order.id, "shipped")
                com.example.mayoramobilelanjut.supabase.SupabaseClient.updateOrderStatus(requireContext(), order.id, "shipped", order.tracking_number)
                AudioNotificationHelper.playBeepSuccess()
                Toast.makeText(requireContext(), "Ditugaskan ke $chosenKurir dengan armada $chosenFleet! Status: Dalam Pengantaran.", Toast.LENGTH_LONG).show()
                loadOrdersData()
            }
            .setNegativeButton("Batal", null)
            .show()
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
                    holder.tvStatus.text = "Siap Jemput"
                    holder.tvStatus.setTextColor(Color.parseColor("#2563EB"))
                    holder.tvStatus.setBackgroundResource(R.drawable.bg_badge_blue)
                    holder.btnAction.text = "Dock Kurir"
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

