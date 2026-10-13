package com.example.mayoramobilelanjut.ui

import android.app.AlertDialog
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import android.os.Bundle
import android.provider.MediaStore
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import com.example.mayoramobilelanjut.R
import com.example.mayoramobilelanjut.adapter.OrderAdapter
import com.example.mayoramobilelanjut.database.MayoraSqliteHelper
import com.example.mayoramobilelanjut.model.Order
import com.example.mayoramobilelanjut.supabase.SupabaseClient
import com.example.mayoramobilelanjut.util.*
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import java.util.*

class OrdersFragment : Fragment(), OrderAdapter.OnOrderActionListener {

    private lateinit var dbHelper: MayoraSqliteHelper
    private lateinit var sessionManager: SessionManager

    private lateinit var swipeRefreshOrders: SwipeRefreshLayout
    private lateinit var rvOrders: RecyclerView
    private lateinit var orderAdapter: OrderAdapter
    private lateinit var layoutEmpty: View

    private lateinit var etSearchOrders: TextInputEditText
    private lateinit var chipFilterAll: TextView
    private lateinit var chipFilterPending: TextView
    private lateinit var chipFilterPaid: TextView
    private lateinit var chipFilterDelivered: TextView

    private lateinit var btnFilterDate: MaterialButton
    private lateinit var btnFilterTime: MaterialButton
    private lateinit var btnResetFilter: MaterialButton
    private lateinit var btnScanQr: MaterialButton
    private lateinit var tvActiveFilterIndicator: TextView

    private var allOrders: List<Order> = emptyList()
    private var currentStatusFilter: String = "ALL"
    private var searchQuery: String = ""
    private var selectedDateFilter: String? = null
    private var selectedTimeFilter: String? = null

    private var activeOrderForPayment: Order? = null

    private val paymentPhotoLauncher = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        uri?.let {
            try {
                val bitmap = MediaStore.Images.Media.getBitmap(requireActivity().contentResolver, it)
                uploadPaymentProofToSupabase(bitmap)
            } catch (e: Exception) {
                Toast.makeText(requireContext(), "Gagal memproses gambar: " + e.message, Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_orders, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        dbHelper = MayoraSqliteHelper(requireContext())
        sessionManager = SessionManager(requireContext())

        initViews(view)
        setupRecyclerView()
        setupListeners()
        loadOrders()
    }

    private fun initViews(view: View) {
        swipeRefreshOrders = view.findViewById(R.id.swipeRefreshOrders)
        rvOrders = view.findViewById(R.id.rvOrders)
        layoutEmpty = view.findViewById(R.id.layoutOrdersEmpty)
        etSearchOrders = view.findViewById(R.id.etSearchOrders)

        chipFilterAll = view.findViewById(R.id.chipFilterAll)
        chipFilterPending = view.findViewById(R.id.chipFilterPending)
        chipFilterPaid = view.findViewById(R.id.chipFilterPaid)
        chipFilterDelivered = view.findViewById(R.id.chipFilterDelivered)

        btnFilterDate = view.findViewById(R.id.btnFilterDate)
        btnFilterTime = view.findViewById(R.id.btnFilterTime)
        btnResetFilter = view.findViewById(R.id.btnResetFilter)
        btnScanQr = view.findViewById(R.id.btnScanQr)
        tvActiveFilterIndicator = view.findViewById(R.id.tvActiveFilterIndicator)
    }

    private fun setupRecyclerView() {
        rvOrders.layoutManager = LinearLayoutManager(requireContext())
        orderAdapter = OrderAdapter(requireContext(), this)
        rvOrders.adapter = orderAdapter
    }

    private fun setupListeners() {
        swipeRefreshOrders.setOnRefreshListener {
            loadOrders()
        }

        chipFilterAll.setOnClickListener { setStatusFilter("ALL") }
        chipFilterPending.setOnClickListener { setStatusFilter("pending") }
        chipFilterPaid.setOnClickListener { setStatusFilter("paid") }
        chipFilterDelivered.setOnClickListener { setStatusFilter("delivered") }

        etSearchOrders.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                searchQuery = s?.toString()?.trim() ?: ""
                filterOrders()
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        btnFilterDate.setOnClickListener { showDatePickerDialog() }
        btnFilterTime.setOnClickListener { showTimePickerDialog() }
        btnResetFilter.setOnClickListener { resetDateTimeFilter() }

        val isAdmin = sessionManager.getUserRole().equals("admin", true)
        if (isAdmin) {
            btnScanQr.visibility = View.GONE
        } else {
            btnScanQr.visibility = View.VISIBLE
            btnScanQr.setOnClickListener {
                val intent = Intent(requireContext(), QrScannerActivity::class.java)
                startActivity(intent)
            }
        }
    }

    private fun setStatusFilter(status: String) {
        currentStatusFilter = status
        updateChipStyles()
        filterOrders()
    }

    private fun updateChipStyles() {
        val chips = listOf(chipFilterAll, chipFilterPending, chipFilterPaid, chipFilterDelivered)
        val keys = listOf("ALL", "pending", "paid", "delivered")

        chips.forEachIndexed { index, chip ->
            if (keys[index].equals(currentStatusFilter, ignoreCase = true)) {
                chip.setBackgroundResource(R.drawable.bg_chip_selected)
                chip.setTextColor(Color.WHITE)
            } else {
                chip.setBackgroundResource(R.drawable.bg_chip_unselected)
                chip.setTextColor(Color.parseColor("#475569"))
            }
        }
    }

    private fun loadOrders() {
        swipeRefreshOrders.isRefreshing = true

        SupabaseClient.fetchOrders(requireContext(),
            onSuccess = { supabaseOrders ->
                swipeRefreshOrders.isRefreshing = false
                if (supabaseOrders.isNotEmpty()) {
                    allOrders = supabaseOrders
                    filterOrders()
                } else {
                    loadFallbackLocalOrders()
                }
            },
            onError = {
                swipeRefreshOrders.isRefreshing = false
                loadFallbackLocalOrders()
            }
        )
    }

    private fun loadFallbackLocalOrders() {
        allOrders = dbHelper.getAllOrders()
        filterOrders()
    }

    private fun filterOrders() {
        val filteredOrders = allOrders.filter { order ->
            val matchStatus = when (currentStatusFilter.uppercase()) {
                "ALL" -> true
                "PENDING" -> order.payment_status == "pending" || order.payment_status == "awaiting_payment" || order.payment_status == "unpaid"
                "PAID" -> order.payment_status == "paid" || order.status == "confirmed"
                "DELIVERED" -> order.status == "delivered" || order.shipping_status == "delivered"
                else -> true
            }

            val query = searchQuery.lowercase()
            val matchQuery = query.isEmpty() ||
                    (order.calculation_code?.lowercase()?.contains(query) == true) ||
                    (order.store_name?.lowercase()?.contains(query) == true) ||
                    (order.tracking_number?.lowercase()?.contains(query) == true) ||
                    (order.recipient_name?.lowercase()?.contains(query) == true)

            val matchDate = selectedDateFilter == null || (order.created_at?.startsWith(selectedDateFilter!!) == true)
            val matchTime = selectedTimeFilter == null || true

            matchStatus && matchQuery && matchDate && matchTime
        }

        orderAdapter.setOrders(filteredOrders)

        if (filteredOrders.isEmpty()) {
            layoutEmpty.visibility = View.VISIBLE
            rvOrders.visibility = View.GONE
        } else {
            layoutEmpty.visibility = View.GONE
            rvOrders.visibility = View.VISIBLE
        }
    }

    private fun showDatePickerDialog() {
        val c = Calendar.getInstance()
        val year = c.get(Calendar.YEAR)
        val month = c.get(Calendar.MONTH)
        val day = c.get(Calendar.DAY_OF_MONTH)

        val dpd = DatePickerDialog(requireContext(), { _, y, m, d ->
            val formatted = String.format("%04d-%02d-%02d", y, m + 1, d)
            selectedDateFilter = formatted
            btnFilterDate.text = "Tgl: " + formatted
            tvActiveFilterIndicator.text = "Filter aktif: Tanggal " + formatted
            filterOrders()
        }, year, month, day)
        dpd.show()
    }

    private fun showTimePickerDialog() {
        val c = Calendar.getInstance()
        val hour = c.get(Calendar.HOUR_OF_DAY)
        val minute = c.get(Calendar.MINUTE)

        val tpd = TimePickerDialog(requireContext(), { _, h, m ->
            val formatted = String.format("%02d:%02d WIB", h, m)
            selectedTimeFilter = formatted
            btnFilterTime.text = "Jam: " + formatted
            tvActiveFilterIndicator.text = "Filter aktif: Jam " + formatted
            filterOrders()
        }, hour, minute, true)
        tpd.show()
    }

    private fun resetDateTimeFilter() {
        selectedDateFilter = null
        selectedTimeFilter = null
        btnFilterDate.text = "Filter Tanggal"
        btnFilterTime.text = "Filter Jam"
        tvActiveFilterIndicator.text = "Semua riwayat pesanan aktif"
        filterOrders()
    }

    // --- OrderAdapter.OnOrderActionListener Implementations ---

    
    override fun onCopyTrackingNumber(order: Order) {
        val tracking = order.tracking_number ?: ("MYR-BOX-" + order.id)
        val clipboard = requireContext().getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
        val clip = android.content.ClipData.newPlainText("No. Resi Mayora", tracking)
        clipboard.setPrimaryClip(clip)
        AudioNotificationHelper.playBeepSuccess()
        Toast.makeText(requireContext(), "Nomor resi " + tracking + " disalin ke clipboard!", Toast.LENGTH_SHORT).show()
    }

    override fun onViewQr(order: Order) {
        val tracking = order.tracking_number ?: ("MYR-BOX-" + order.id)
        val qrBitmap = QrCodeHelper.generateQrBitmap(tracking, 512)

        val dialogView = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_qr_view, null)
        val ivQr = dialogView.findViewById<ImageView>(R.id.ivQrCode)
        val tvCode = dialogView.findViewById<TextView>(R.id.tvQrTrackingCode)
        val tvStore = dialogView.findViewById<TextView>(R.id.tvQrStoreName)

        ivQr.setImageBitmap(qrBitmap)
        tvCode.text = "No. Resi: " + tracking
        tvStore.text = "Toko: " + (order.store_name ?: "-") + " - " + (order.recipient_name ?: "-")

        tvCode.setOnClickListener {
            onCopyTrackingNumber(order)
        }

        AudioNotificationHelper.playBeepSuccess()

        AlertDialog.Builder(requireContext())
            .setView(dialogView)
            .setPositiveButton("Tutup") { d, _ -> d.dismiss() }
            .show()
    }

    override fun onTrackMap(order: Order) {
        showTrackingTimelineDialog(order)
    }

    private fun showTrackingTimelineDialog(order: Order) {
        val dialogView = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_order_tracking_timeline, null)

        val tvOrderCode = dialogView.findViewById<TextView>(R.id.tvTimelineOrderCode)
        val tvResi = dialogView.findViewById<TextView>(R.id.tvTimelineResi)
        val tvStatus = dialogView.findViewById<TextView>(R.id.tvTimelineStatusBadge)
        val btnClose = dialogView.findViewById<MaterialButton>(R.id.btnCloseTimeline)
        val btnCopyResi = dialogView.findViewById<MaterialButton>(R.id.btnCopyResiDialog)

        val tracking = order.tracking_number ?: ("MYR-BOX-" + order.id)
        tvOrderCode.text = "Lacak Pesanan #" + (order.calculation_code ?: order.id.toString())
        tvResi.text = "No. Resi: " + tracking

        btnCopyResi.setOnClickListener {
            AudioNotificationHelper.playBeepSuccess()
            val clipboard = requireContext().getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
            val clip = android.content.ClipData.newPlainText("No. Resi Mayora", tracking)
            clipboard.setPrimaryClip(clip)
            Toast.makeText(requireContext(), "Nomor resi $tracking berhasil disalin ke clipboard!", Toast.LENGTH_SHORT).show()
        }

        tvResi.setOnClickListener {
            btnCopyResi.performClick()
        }

        val node1 = dialogView.findViewById<View>(R.id.node1)
        val line1 = dialogView.findViewById<View>(R.id.line1)
        val node2 = dialogView.findViewById<View>(R.id.node2)
        val line2 = dialogView.findViewById<View>(R.id.line2)
        val node3 = dialogView.findViewById<View>(R.id.node3)
        val line3 = dialogView.findViewById<View>(R.id.line3)
        val node4 = dialogView.findViewById<View>(R.id.node4)
        val line4 = dialogView.findViewById<View>(R.id.line4)
        val node5 = dialogView.findViewById<View>(R.id.node5)
        val line5 = dialogView.findViewById<View>(R.id.line5)
        val node6 = dialogView.findViewById<View>(R.id.node6)

        val tvStep6Title = dialogView.findViewById<TextView>(R.id.tvStep6Title)
        val tvStep6Desc = dialogView.findViewById<TextView>(R.id.tvStep6Desc)

        when (order.status) {
            "delivered" -> {
                tvStatus.text = "Terkirim (POD)"
                tvStatus.setBackgroundResource(R.drawable.bg_badge_emerald)
                tvStatus.setTextColor(Color.parseColor("#059669"))

                node5.setBackgroundResource(R.drawable.bg_badge_emerald)
                line5.setBackgroundColor(Color.parseColor("#10B981"))
                node6.setBackgroundResource(R.drawable.bg_badge_emerald)
                tvStep6Title.setTextColor(Color.parseColor("#0F172A"))
                tvStep6Desc.setTextColor(Color.parseColor("#059669"))
            }
            "shipped", "in_transit" -> {
                tvStatus.text = "Dalam Antaran"
                tvStatus.setBackgroundResource(R.drawable.bg_badge_blue)
                tvStatus.setTextColor(Color.parseColor("#2563EB"))

                node5.setBackgroundResource(R.drawable.bg_badge_blue)
                line5.setBackgroundColor(Color.parseColor("#CBD5E1"))
                node6.setBackgroundResource(R.drawable.bg_chip_unselected)
            }
            "ready_to_pick", "ready" -> {
                tvStatus.text = "Siap Dikirim"
                tvStatus.setBackgroundResource(R.drawable.bg_badge_amber)
                tvStatus.setTextColor(Color.parseColor("#D97706"))

                line4.setBackgroundColor(Color.parseColor("#CBD5E1"))
                node5.setBackgroundResource(R.drawable.bg_chip_unselected)
                line5.setBackgroundColor(Color.parseColor("#CBD5E1"))
                node6.setBackgroundResource(R.drawable.bg_chip_unselected)
            }
            "picking", "processing" -> {
                tvStatus.text = "Diproses Gudang"
                tvStatus.setBackgroundResource(R.drawable.bg_badge_amber)
                tvStatus.setTextColor(Color.parseColor("#D97706"))

                line3.setBackgroundColor(Color.parseColor("#CBD5E1"))
                node4.setBackgroundResource(R.drawable.bg_chip_unselected)
                line4.setBackgroundColor(Color.parseColor("#CBD5E1"))
                node5.setBackgroundResource(R.drawable.bg_chip_unselected)
                line5.setBackgroundColor(Color.parseColor("#CBD5E1"))
                node6.setBackgroundResource(R.drawable.bg_chip_unselected)
            }
            else -> {
                tvStatus.text = "Dikonfirmasi"
                tvStatus.setBackgroundResource(R.drawable.bg_badge_amber)
                tvStatus.setTextColor(Color.parseColor("#D97706"))
            }
        }

        val dialog = AlertDialog.Builder(requireContext())
            .setView(dialogView)
            .create()
        dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)

        btnClose.setOnClickListener { dialog.dismiss() }
        dialog.show()
    }

    override fun onUploadPayment(order: Order) {
        activeOrderForPayment = order
        AlertDialog.Builder(requireContext())
            .setTitle("Upload Bukti Transfer Bank")
            .setMessage("Unggah foto struk transfer untuk pesanan #" + (order.calculation_code ?: "") + ". Berkas akan disimpan ke server cloud Mayora.")
            .setPositiveButton("Pilih Foto Galeri") { _, _ ->
                paymentPhotoLauncher.launch("image/*")
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun uploadPaymentProofToSupabase(bitmap: Bitmap) {
        val order = activeOrderForPayment ?: return
        val bytes = ImageUtils.bitmapToByteArray(bitmap) ?: return

        Toast.makeText(requireContext(), "Mengunggah bukti bayar ke Supabase Storage...", Toast.LENGTH_SHORT).show()

        SupabaseClient.uploadFileToStorage(
            requireContext(),
            bytes,
            "payment_" + order.id + ".jpg",
            onSuccess = { publicUrl ->
                AudioNotificationHelper.playDoubleBeep()
                dbHelper.updateOrderStatus(order.id, "confirmed")
                SupabaseClient.updateOrderStatus(requireContext(), order.id, "confirmed", order.tracking_number)
                loadOrders()
                AlertDialog.Builder(requireContext())
                    .setTitle("Bukti Transfer Terunggah!")
                    .setMessage("File berhasil disimpan di cloud Mayora:\n\n" + publicUrl + "\n\nStatus pesanan kini Dikonfirmasi/Lunas!")
                    .setPositiveButton("OK", null)
                    .show()
            },
            onError = { errMsg ->
                Toast.makeText(requireContext(), "Gagal upload: " + errMsg, Toast.LENGTH_LONG).show()
            }
        )
    }

    override fun onViewOrderDetail(order: Order) {
        val dialogBuilder = AlertDialog.Builder(requireContext())
            .setTitle("Rincian Pesanan #" + (order.calculation_code ?: ""))
            .setMessage(
                "Toko: " + (order.store_name ?: "-") + "\n" +
                "Penerima: " + (order.recipient_name ?: "-") + " (" + (order.recipient_phone ?: "-") + ")\n" +
                "Alamat: " + (order.shipping_address ?: "-") + "\n" +
                "Status Pesanan: " + order.status.uppercase() + "\n" +
                "Status Pembayaran: " + order.payment_status.uppercase() + "\n" +
                "Nomor Resi: " + (order.tracking_number ?: "-") + "\n" +
                "Jumlah: " + order.total_qty + " Karton\n" +
                "Total Pembayaran: " + FormatUtils.formatRupiah(order.total) + "\n" +
                "Waktu Order: " + (order.created_at ?: "-")
            )
            .setPositiveButton("Tutup", null)

        val isPaid = order.payment_status.equals("paid", ignoreCase = true) || order.status.equals("confirmed", ignoreCase = true)

        if (!isPaid) {
            dialogBuilder.setNeutralButton("Bayar Midtrans") { _, _ ->
                activity?.let { act ->
                    MidtransHelper.showPaymentDialog(act, order) { paidOrder ->
                        dbHelper.updateOrderStatus(paidOrder.id, "confirmed")
                        SupabaseClient.updateOrderStatus(act, paidOrder.id, "confirmed", paidOrder.tracking_number)
                        WhatsAppHelper.sendInvoiceNotification(act, paidOrder, paidOrder.recipient_phone)
                        loadOrders()
                    }
                }
            }
        } else {
            dialogBuilder.setNeutralButton("Kirim Invoice WA") { _, _ ->
                WhatsAppHelper.sendInvoiceNotification(requireContext(), order, order.recipient_phone)
            }
        }

        dialogBuilder.show()
    }

    override fun onUpdateStatus(order: Order, newStatus: String) {
        dbHelper.updateOrderStatus(order.id, newStatus)
        SupabaseClient.updateOrderStatus(requireContext(), order.id, newStatus, order.tracking_number)
        AudioNotificationHelper.playBeepSuccess()
        loadOrders()
        Toast.makeText(requireContext(), "Status pesanan #" + (order.calculation_code ?: "") + " diperbarui ke " + newStatus + "!", Toast.LENGTH_SHORT).show()
    }
}
