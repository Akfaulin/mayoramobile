package com.example.mayoramobilelanjut.adapter

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.CheckBox
import android.widget.TextView
import android.widget.Toast
import androidx.cardview.widget.CardView
import androidx.recyclerview.widget.RecyclerView
import com.example.mayoramobilelanjut.R
import com.example.mayoramobilelanjut.model.Order
import com.example.mayoramobilelanjut.model.StoreGroup
import com.google.android.material.button.MaterialButton
import java.util.Locale

class TaskAdapter(
    private val context: Context,
    private val listener: OnTaskActionListener
) : RecyclerView.Adapter<TaskAdapter.TaskViewHolder>() {

    interface OnTaskActionListener {
        fun onStoreClick(storeGroup: StoreGroup)
        fun onSubmitStorePod(storeGroup: StoreGroup)
        fun onReportStoreIssue(storeGroup: StoreGroup)
        fun onViewStorePod(storeGroup: StoreGroup)
        fun onSelectionChanged(selectedStoreCount: Int, totalSelectableStoreCount: Int, selectedOrderCount: Int)
    }

    private var storeGroups: List<StoreGroup> = emptyList()
    private val selectedStoreKeys = mutableSetOf<String>()
    private var activeFilter: String = "all"

    fun setFilterMode(filter: String) {
        this.activeFilter = filter
    }

    fun setOrders(orders: List<Order>?) {
        val rawOrders = orders ?: emptyList()
        val groupedMap = linkedMapOf<String, MutableList<Order>>()

        for (order in rawOrders) {
            val rawName = order.store_name?.trim().takeIf { !it.isNullOrEmpty() } ?: "Toko Reseller"
            val key = rawName.lowercase()
            groupedMap.getOrPut(key) { mutableListOf() }.add(order)
        }

        this.storeGroups = groupedMap.map { (key, storeOrders) ->
            val first = storeOrders.first()
            val storeName = first.store_name?.trim().takeIf { !it.isNullOrEmpty() } ?: "Toko Reseller"
            val address = storeOrders.firstNotNullOfOrNull { it.displayShippingAddress.takeIf { a -> a.isNotEmpty() } }
                ?: "Jl. Merdeka No. 45, Kediri"
            val recipient = storeOrders.firstNotNullOfOrNull { it.displayRecipientName.takeIf { r -> r.isNotEmpty() } }
                ?: (first.store_name ?: "Penerima Toko")
            val phone = storeOrders.firstNotNullOfOrNull { it.displayRecipientPhone.takeIf { p -> p.isNotEmpty() && p != "-" } }
                ?: ""
            val plate = storeOrders.firstNotNullOfOrNull { it.shipment?.fleet_plate_number?.trim()?.takeIf { f -> f.isNotEmpty() } }
                ?: "AG 9421 PQR"

            StoreGroup(
                storeKey = key,
                storeName = storeName,
                shippingAddress = address,
                recipientName = recipient,
                recipientPhone = phone,
                fleetPlate = plate,
                orders = storeOrders
            )
        }

        val validKeys = getSelectableStores().map { it.storeKey }.toSet()
        selectedStoreKeys.retainAll(validKeys)
        notifyDataSetChanged()
        notifySelectionChanged()
    }

    fun getSelectableStores(): List<StoreGroup> {
        return storeGroups.filter { it.hasActiveOrders }
    }

    fun getSelectedStores(): List<StoreGroup> {
        return storeGroups.filter { selectedStoreKeys.contains(it.storeKey) }
    }

    fun getSelectedOrders(): List<Order> {
        return getSelectedStores().flatMap { it.activeOrders }
    }

    fun selectAll(select: Boolean) {
        val targetStores = getSelectableStores()
        if (select) {
            selectedStoreKeys.clear()
            selectedStoreKeys.addAll(targetStores.map { it.storeKey })
        } else {
            selectedStoreKeys.clear()
        }
        notifyDataSetChanged()
        notifySelectionChanged()
    }

    fun clearSelection() {
        selectedStoreKeys.clear()
        notifyDataSetChanged()
        notifySelectionChanged()
    }

    private fun notifySelectionChanged() {
        val totalSelectable = getSelectableStores().size
        val selectedOrderCount = getSelectedOrders().size
        listener.onSelectionChanged(selectedStoreKeys.size, totalSelectable, selectedOrderCount)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TaskViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_courier_task, parent, false)
        return TaskViewHolder(view)
    }

    override fun onBindViewHolder(holder: TaskViewHolder, position: Int) {
        holder.bind(storeGroups[position])
    }

    override fun getItemCount(): Int = storeGroups.size

    inner class TaskViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val cardTaskRoot: CardView? = itemView.findViewById(R.id.cardTaskRoot)
        private val cbSelectOrder: CheckBox = itemView.findViewById(R.id.cbSelectOrder)
        private val tvOrderCode: TextView = itemView.findViewById(R.id.tvOrderCode)
        private val tvStatusBadge: TextView = itemView.findViewById(R.id.tvStatusBadge)
        private val tvStoreName: TextView = itemView.findViewById(R.id.tvStoreName)
        private val tvAddress: TextView = itemView.findViewById(R.id.tvAddress)
        private val tvRecipient: TextView = itemView.findViewById(R.id.tvRecipient)
        private val tvPackageInfo: TextView = itemView.findViewById(R.id.tvPackageInfo)
        private val tvFleetInfo: TextView = itemView.findViewById(R.id.tvFleetInfo)
        private val tvIssueText: TextView = itemView.findViewById(R.id.tvIssueText)
        private val layoutIssueAlert: View = itemView.findViewById(R.id.layoutIssueAlert)

        private val btnCallPhone: MaterialButton = itemView.findViewById(R.id.btnCallPhone)
        private val btnPickup: MaterialButton = itemView.findViewById(R.id.btnPickup)
        private val btnSubmitPod: MaterialButton = itemView.findViewById(R.id.btnSubmitPod)
        private val btnReportIssue: MaterialButton = itemView.findViewById(R.id.btnReportIssue)
        private val btnViewPod: MaterialButton = itemView.findViewById(R.id.btnViewPod)

        fun bind(group: StoreGroup) {
            tvStoreName.text = "🏪 ${group.storeName}"
            val itemCount = group.orders.sumOf { it.items?.size ?: 0 }
            val itemLabel = if (itemCount > 0) "$itemCount Item Produk · " else ""
            tvOrderCode.text = "${group.orders.size} Pesanan · ${itemLabel}Lihat Detail Barang ›"

            tvAddress.text = group.shippingAddress
            tvRecipient.text = "👤 ${group.recipientName}" + if (group.recipientPhone.isNotEmpty()) " (${group.recipientPhone})" else ""

            btnCallPhone.setOnClickListener {
                if (group.recipientPhone.isNotEmpty()) {
                    val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${group.recipientPhone}"))
                    context.startActivity(intent)
                } else {
                    Toast.makeText(context, "Nomor telepon tidak tersedia", Toast.LENGTH_SHORT).show()
                }
            }

            val formattedWeight = String.format(Locale.US, "%.1f", group.totalWeight)
            tvPackageInfo.text = "${group.totalQty} Koli · $formattedWeight kg"
            tvFleetInfo.text = group.fleetPlate

            val issueNotes = group.issueOrders.mapNotNull { it.shipment?.issue_notes ?: it.shipment?.issue_type }.distinct()
            if (issueNotes.isNotEmpty()) {
                layoutIssueAlert.visibility = View.VISIBLE
                tvIssueText.text = "⚠️ Kendala: ${issueNotes.joinToString("; ")}"
            } else {
                layoutIssueAlert.visibility = View.GONE
            }

            // Aksi Kurir 1x: pickup button hidden cleanly
            btnPickup.visibility = View.GONE
            val canSelect = group.hasActiveOrders

            if (canSelect) {
                cbSelectOrder.visibility = View.VISIBLE
                cbSelectOrder.setOnCheckedChangeListener(null)
                val isSelected = selectedStoreKeys.contains(group.storeKey)
                cbSelectOrder.isChecked = isSelected

                cardTaskRoot?.setCardBackgroundColor(
                    if (isSelected) Color.parseColor("#FFF5F5") else Color.WHITE
                )

                cbSelectOrder.setOnCheckedChangeListener { _, isChecked ->
                    if (isChecked) {
                        selectedStoreKeys.add(group.storeKey)
                    } else {
                        selectedStoreKeys.remove(group.storeKey)
                    }
                    notifyDataSetChanged()
                    notifySelectionChanged()
                }
            } else {
                cbSelectOrder.visibility = View.GONE
                cardTaskRoot?.setCardBackgroundColor(Color.WHITE)
            }

            // Tap card to open StoreDetailActivity
            itemView.setOnClickListener {
                listener.onStoreClick(group)
            }

            if (group.isAllDelivered) {
                tvStatusBadge.text = "Selesai (POD)"
                tvStatusBadge.setTextColor(Color.parseColor("#059669"))
                tvStatusBadge.setBackgroundColor(Color.parseColor("#ECFDF5"))
                btnViewPod.visibility = View.VISIBLE
                btnSubmitPod.visibility = View.GONE
                btnReportIssue.visibility = View.GONE
                btnViewPod.text = "🔍 Lihat Bukti POD Toko"
                btnViewPod.setOnClickListener { listener.onViewStorePod(group) }
            } else {
                val allIssues = group.hasAnyIssue && group.issueOrders.size == group.activeOrders.size
                tvStatusBadge.text = if (allIssues) "Kendala Pengantaran" else "Siap Diantar"
                tvStatusBadge.setTextColor(if (allIssues) Color.parseColor("#9F1239") else Color.parseColor("#1E40AF"))
                tvStatusBadge.setBackgroundColor(if (allIssues) Color.parseColor("#FFE4E6") else Color.parseColor("#DBEAFE"))

                btnSubmitPod.visibility = View.VISIBLE
                btnReportIssue.visibility = View.VISIBLE
                btnViewPod.visibility = View.GONE

                btnSubmitPod.text = "🤝 Serah Terima Toko (POD)"
                btnSubmitPod.setOnClickListener { listener.onSubmitStorePod(group) }
                btnReportIssue.setOnClickListener { listener.onReportStoreIssue(group) }
            }
        }
    }
}
