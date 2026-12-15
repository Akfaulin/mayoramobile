package com.example.mayoramobilelanjut.adapter

import android.content.Context
import android.graphics.Color
import android.view.ContextMenu
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.TextView
import androidx.appcompat.widget.PopupMenu
import androidx.recyclerview.widget.RecyclerView
import com.example.mayoramobilelanjut.R
import com.example.mayoramobilelanjut.model.Order
import com.example.mayoramobilelanjut.util.FormatUtils
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView

class OrderAdapter(
    private val context: Context,
    private val listener: OnOrderActionListener,
    private val isReseller: Boolean = true
) : RecyclerView.Adapter<OrderAdapter.OrderViewHolder>() {

    interface OnOrderActionListener {
        fun onViewQr(order: Order)
        fun onTrackMap(order: Order)
        fun onOpenOsmMap(order: Order)
        fun onCopyTrackingNumber(order: Order)
        fun onUploadPayment(order: Order)
        fun onPayOrder(order: Order)
        fun onViewOrderDetail(order: Order)
        fun onUpdateStatus(order: Order, newStatus: String)
        fun onDeleteOrder(order: Order)
    }

    private var orderList: List<Order> = emptyList()

    fun setOrders(orders: List<Order>) {
        this.orderList = orders
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): OrderViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_order, parent, false)
        return OrderViewHolder(view)
    }

    override fun onBindViewHolder(holder: OrderViewHolder, position: Int) {
        holder.bind(orderList[position])
    }

    override fun getItemCount(): Int = orderList.size

    inner class OrderViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView), View.OnCreateContextMenuListener {
        private val cardOrder: MaterialCardView = itemView.findViewById(R.id.cardOrder)
        private val tvOrderCode: TextView = itemView.findViewById(R.id.tvOrderCode)
        private val tvOrderStatus: TextView = itemView.findViewById(R.id.tvOrderStatus)
        private val tvOrderDate: TextView = itemView.findViewById(R.id.tvOrderDate)
        private val tvStoreName: TextView = itemView.findViewById(R.id.tvStoreName)
        private val tvRecipient: TextView = itemView.findViewById(R.id.tvRecipient)
        private val tvOrderTotal: TextView = itemView.findViewById(R.id.tvOrderTotal)
        private val tvOrderQty: TextView = itemView.findViewById(R.id.tvOrderQty)
        private val btnOrderMore: ImageButton = itemView.findViewById(R.id.btnOrderMore)
        private val btnPayOrder: MaterialButton = itemView.findViewById(R.id.btnPayOrder)
        private val btnViewQr: MaterialButton = itemView.findViewById(R.id.btnViewQr)
        private val btnTrackMap: MaterialButton = itemView.findViewById(R.id.btnTrackMap)

        private var currentOrder: Order? = null

        init {
            // Item 11: ContextMenu (klik tahan / long-press pada card)
            itemView.setOnCreateContextMenuListener(this)
        }

        fun bind(order: Order) {
            currentOrder = order
            val code = order.calculation_code ?: "ORD-${order.id}"
            tvOrderCode.text = "#$code"
            tvOrderDate.text = FormatUtils.formatDisplayDate(order.created_at) + " WIB"
            tvStoreName.text = order.store_name ?: "Toko Reseller"
            tvRecipient.text = "👤 ${order.displayRecipientName} · ${order.displayShippingAddress}"
            tvOrderTotal.text = FormatUtils.formatRupiah(order.total)
            tvOrderQty.text = "${order.total_qty} Karton · Resi: ${order.displayTrackingNumber}"

            when (order.effectiveShippingStatus) {
                "delivered" -> {
                    tvOrderStatus.text = "Terkirim"
                    tvOrderStatus.setTextColor(Color.parseColor("#059669"))
                    tvOrderStatus.setBackgroundResource(R.drawable.bg_badge_emerald)
                }
                "shipped", "in_transit" -> {
                    tvOrderStatus.text = "Dalam Kirim"
                    tvOrderStatus.setTextColor(Color.parseColor("#1E40AF"))
                    tvOrderStatus.setBackgroundResource(R.drawable.bg_badge_blue)
                }
                "packed", "ready_to_ship", "ready_to_pick" -> {
                    tvOrderStatus.text = "Siap Kirim"
                    tvOrderStatus.setTextColor(Color.parseColor("#2563EB"))
                    tvOrderStatus.setBackgroundResource(R.drawable.bg_badge_blue)
                }
                else -> {
                    val isUnpaid = order.payment_status != "paid"
                    tvOrderStatus.text = if (isUnpaid) "Menunggu Bayar" else "Diproses Gudang"
                    tvOrderStatus.setTextColor(Color.parseColor(if (isUnpaid) "#9F1239" else "#92400E"))
                    tvOrderStatus.setBackgroundResource(if (isUnpaid) R.drawable.bg_badge_rose else R.drawable.bg_badge_amber)
                }
            }

            val isPaid = order.payment_status.equals("paid", ignoreCase = true)
            // Konfirmasi pembayaran lunas hanya untuk Reseller (bukan Admin/Finance)
            btnPayOrder.visibility = if (isReseller && !isPaid) View.VISIBLE else View.GONE
            btnPayOrder.setOnClickListener { listener.onPayOrder(order) }

            btnViewQr.setOnClickListener { listener.onViewQr(order) }
            btnTrackMap.setOnClickListener { listener.onTrackMap(order) }
            itemView.setOnClickListener { listener.onViewOrderDetail(order) }

            // Item 12: PopupMenu (klik tombol titik 3)
            btnOrderMore.setOnClickListener { v ->
                val popup = PopupMenu(context, v)
                popup.menu.add(0, 1, 0, "Lihat Rincian Faktur / Pesanan")
                popup.menu.add(0, 2, 1, "Salin Nomor Resi Pengiriman")
                if (isReseller && !isPaid) {
                    popup.menu.add(0, 3, 2, "Upload Bukti Transfer Bank")
                }
                popup.menu.add(0, 4, 3, "Tampilkan Barcode QR Resi")
                popup.menu.add(0, 6, 4, "Lacak Rute di Peta OSM")
                if (isReseller) {
                    popup.menu.add(0, 5, 5, "Tandai Selesai (Update Coroutine)")
                    popup.menu.add(0, 7, 6, "Hapus Pesanan (Delete Coroutine)")
                }

                popup.setOnMenuItemClickListener { menuItem ->
                    when (menuItem.itemId) {
                        1 -> listener.onViewOrderDetail(order)
                        2 -> listener.onCopyTrackingNumber(order)
                        3 -> listener.onUploadPayment(order)
                        4 -> listener.onViewQr(order)
                        5 -> listener.onUpdateStatus(order, "delivered")
                        6 -> listener.onOpenOsmMap(order)
                        7 -> listener.onDeleteOrder(order)
                    }
                    true
                }
                popup.show()
            }
        }

        // Item 11: ContextMenu (klik tahan / long-press pada Card)
        override fun onCreateContextMenu(menu: ContextMenu?, v: View?, menuInfo: ContextMenu.ContextMenuInfo?) {
            val order = currentOrder ?: return
            val isPaid = order.payment_status.equals("paid", ignoreCase = true)
            menu?.setHeaderTitle("Aksi Pesanan #${order.calculation_code ?: order.id}")
            menu?.add(0, 101, 0, "📋 Salin Nomor Resi (${order.displayTrackingNumber})")?.setOnMenuItemClickListener {
                listener.onCopyTrackingNumber(order)
                true
            }
            menu?.add(0, 102, 1, "🔍 Buka Detail Lengkap")?.setOnMenuItemClickListener {
                listener.onViewOrderDetail(order)
                true
            }
            menu?.add(0, 103, 2, "🗺️ Buka Rute Peta OSM")?.setOnMenuItemClickListener {
                listener.onOpenOsmMap(order)
                true
            }
            if (isReseller && !isPaid) {
                menu?.add(0, 104, 3, "💳 Upload Bukti Pembayaran")?.setOnMenuItemClickListener {
                    listener.onUploadPayment(order)
                    true
                }
            }
            if (isReseller) {
                menu?.add(0, 105, 4, "🗑️ Hapus Pesanan")?.setOnMenuItemClickListener {
                    listener.onDeleteOrder(order)
                    true
                }
            }
        }
    }
}
