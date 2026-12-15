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
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import com.example.mayoramobilelanjut.R
import com.example.mayoramobilelanjut.adapter.OrderAdapter
import com.example.mayoramobilelanjut.api.ApiClient
import com.example.mayoramobilelanjut.database.MayoraRepository
import com.example.mayoramobilelanjut.database.MayoraSqliteHelper
import kotlinx.coroutines.launch
import com.example.mayoramobilelanjut.model.Order
import com.example.mayoramobilelanjut.model.TaskResponse
import com.example.mayoramobilelanjut.supabase.SupabaseClient
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import com.example.mayoramobilelanjut.util.*
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import java.util.*

class OrdersFragment : Fragment(), OrderAdapter.OnOrderActionListener {

    private lateinit var dbHelper: MayoraSqliteHelper
    private lateinit var repository: MayoraRepository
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
        repository = MayoraRepository(requireContext())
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

    private fun isResellerRole(): Boolean {
        return sessionManager.getUserRole().equals("reseller", ignoreCase = true)
    }

    private fun setupRecyclerView() {
        rvOrders.layoutManager = LinearLayoutManager(requireContext())
        orderAdapter = OrderAdapter(requireContext(), this, isReseller = isResellerRole())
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

        val api = ApiClient.getService(requireContext())
        val call = if (isResellerRole()) {
            api.getResellerOrders()
        } else {
            api.getAdminOrders(perPage = 100)
        }
        call.enqueue(object : Callback<TaskResponse> {
            override fun onResponse(call: Call<TaskResponse>, response: Response<TaskResponse>) {
                if (!isAdded) return
                val remoteOrders = response.body()?.data
                if (response.isSuccessful && remoteOrders != null) {
                    swipeRefreshOrders.isRefreshing = false
                    allOrders = remoteOrders
                    filterOrders()
                } else {
                    loadFromSupabaseOrLocal()
                }
            }

            override fun onFailure(call: Call<TaskResponse>, t: Throwable) {
                if (!isAdded) return
                loadFromSupabaseOrLocal()
            }
        })
    }

    private fun loadFromSupabaseOrLocal() {
        SupabaseClient.fetchOrders(requireContext(),
            onSuccess = { supabaseOrders ->
                if (!isAdded) return@fetchOrders
                swipeRefreshOrders.isRefreshing = false
                if (supabaseOrders.isNotEmpty()) {
                    allOrders = supabaseOrders
                    filterOrders()
                } else {
                    loadFallbackLocalOrders()
                }
            },
            onError = {
                if (!isAdded) return@fetchOrders
                swipeRefreshOrders.isRefreshing = false
                loadFallbackLocalOrders()
            }
        )
    }

    private fun loadFallbackLocalOrders() {
        viewLifecycleOwner.lifecycleScope.launch {
            allOrders = repository.getAllOrders()
            if (isAdded) filterOrders()
        }
    }

    private fun filterOrders() {
        val filteredOrders = allOrders.filter { order ->
            val matchStatus = when (currentStatusFilter.uppercase()) {
                "ALL" -> true
                "PENDING" -> !order.payment_status.equals("paid", ignoreCase = true)
                "PAID" -> order.payment_status.equals("paid", ignoreCase = true) && order.effectiveShippingStatus != "delivered"
                "DELIVERED" -> order.effectiveShippingStatus == "delivered" || order.status.equals("delivered", ignoreCase = true)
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
        val tracking = order.displayTrackingNumber
        val clipboard = requireContext().getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
        val clip = android.content.ClipData.newPlainText("No. Resi Mayora", tracking)
        clipboard.setPrimaryClip(clip)
        AudioNotificationHelper.playBeepSuccess()
        Toast.makeText(requireContext(), "Nomor resi " + tracking + " disalin ke clipboard!", Toast.LENGTH_SHORT).show()
    }

    override fun onViewQr(order: Order) {
        val tracking = order.displayTrackingNumber
        val qrBitmap = QrCodeHelper.generateQrBitmap(tracking, 512)

        val dialogView = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_qr_view, null)
        val ivQr = dialogView.findViewById<ImageView>(R.id.ivQrCode)
        val tvCode = dialogView.findViewById<TextView>(R.id.tvQrTrackingCode)
        val tvStore = dialogView.findViewById<TextView>(R.id.tvQrStoreName)

        ivQr.setImageBitmap(qrBitmap)
        tvCode.text = "No. Resi: " + tracking
        tvStore.text = "Toko: " + (order.store_name ?: "-") + " - " + order.displayRecipientName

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

    override fun onOpenOsmMap(order: Order) {
        val intent = Intent(requireContext(), MapTrackingActivity::class.java)
        intent.putExtra("EXTRA_ORDER", order)
        startActivity(intent)
    }

    private fun showTrackingTimelineDialog(order: Order) {
        val dialogView = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_order_tracking_timeline, null)

        val tvOrderCode = dialogView.findViewById<TextView>(R.id.tvTimelineOrderCode)
        val tvResi = dialogView.findViewById<TextView>(R.id.tvTimelineResi)
        val tvStatus = dialogView.findViewById<TextView>(R.id.tvTimelineStatusBadge)
        val btnClose = dialogView.findViewById<MaterialButton>(R.id.btnCloseTimeline)
        val btnCopyResi = dialogView.findViewById<MaterialButton>(R.id.btnCopyResiDialog)

        val tracking = order.displayTrackingNumber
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

        val isPaid = order.payment_status.equals("paid", ignoreCase = true)
        val ship = order.effectiveShippingStatus
        val stepIndex = when {
            isPaid && ship == "delivered" -> 5
            isPaid && ship in listOf("shipped", "in_transit") -> 4
            isPaid && ship in listOf("packed", "ready_to_ship", "ready_to_pick") -> 3
            isPaid -> 2
            else -> 0
        }

        val nodes = listOf(node1, node2, node3, node4, node5, node6)
        val lines = listOf(line1, line2, line3, line4, line5)
        nodes.forEachIndexed { idx, v ->
            when {
                idx < stepIndex || (idx == 5 && stepIndex == 5) -> v.setBackgroundResource(R.drawable.bg_badge_emerald)
                idx == stepIndex && stepIndex == 4 -> v.setBackgroundResource(R.drawable.bg_badge_blue)
                idx == stepIndex -> v.setBackgroundResource(R.drawable.bg_badge_amber)
                else -> v.setBackgroundResource(R.drawable.bg_chip_unselected)
            }
        }
        lines.forEachIndexed { idx, line ->
            val colorHex = if (idx < stepIndex) "#10B981" else "#CBD5E1"
            line.setBackgroundColor(Color.parseColor(colorHex))
        }

        when {
            stepIndex == 5 -> {
                tvStatus.text = "Terkirim (POD)"
                tvStatus.setBackgroundResource(R.drawable.bg_badge_emerald)
                tvStatus.setTextColor(Color.parseColor("#059669"))
                tvStep6Title.setTextColor(Color.parseColor("#0F172A"))
                tvStep6Desc.setTextColor(Color.parseColor("#059669"))
            }
            stepIndex == 4 -> {
                tvStatus.text = "Dalam Antaran"
                tvStatus.setBackgroundResource(R.drawable.bg_badge_blue)
                tvStatus.setTextColor(Color.parseColor("#2563EB"))
            }
            stepIndex == 3 -> {
                tvStatus.text = "Siap Dikirim"
                tvStatus.setBackgroundResource(R.drawable.bg_badge_blue)
                tvStatus.setTextColor(Color.parseColor("#2563EB"))
            }
            stepIndex == 2 -> {
                tvStatus.text = "Diproses Gudang"
                tvStatus.setBackgroundResource(R.drawable.bg_badge_amber)
                tvStatus.setTextColor(Color.parseColor("#D97706"))
            }
            else -> {
                tvStatus.text = "Menunggu Bayar"
                tvStatus.setBackgroundResource(R.drawable.bg_badge_rose)
                tvStatus.setTextColor(Color.parseColor("#E11D48"))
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
        if (!isResellerRole()) {
            Toast.makeText(requireContext(), "Konfirmasi pembayaran hanya dilakukan oleh Reseller.", Toast.LENGTH_SHORT).show()
            return
        }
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
                viewLifecycleOwner.lifecycleScope.launch {
                    repository.updateOrderStatus(order.id, "confirmed")
                    SupabaseClient.updateOrderStatus(requireContext(), order.id, "confirmed", order.tracking_number)
                    loadOrders()
                }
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

    override fun onPayOrder(order: Order) {
        if (!isResellerRole()) {
            Toast.makeText(requireContext(), "Konfirmasi pembayaran lunas hanya tersedia di akun Reseller.", Toast.LENGTH_SHORT).show()
            return
        }
        activity?.let { act ->
            MidtransHelper.showPaymentDialog(act, order) { paidOrder ->
                viewLifecycleOwner.lifecycleScope.launch {
                    repository.updateOrderPaymentStatus(paidOrder.id, "paid", "confirmed")
                    SupabaseClient.updateOrderStatus(act, paidOrder.id, "confirmed", paidOrder.tracking_number)
                    WhatsAppHelper.sendInvoiceNotification(act, paidOrder, paidOrder.recipient_phone)
                    loadOrders()
                }
            }
        }
    }

    override fun onViewOrderDetail(order: Order) {
        val phoneSuffix = if (order.displayRecipientPhone != "-") " (${order.displayRecipientPhone})" else ""
        val dialogBuilder = AlertDialog.Builder(requireContext())
            .setTitle("Rincian Pesanan #" + (order.calculation_code ?: order.id.toString()))
            .setMessage(
                "Toko: " + (order.store_name ?: "Toko Reseller") + "\n" +
                "Penerima: " + order.displayRecipientName + phoneSuffix + "\n" +
                "Alamat: " + order.displayShippingAddress + "\n" +
                "Status Pesanan: " + order.status.uppercase() + "\n" +
                "Status Pembayaran: " + order.payment_status.uppercase() + "\n" +
                "Nomor Resi: " + order.displayTrackingNumber + "\n" +
                "Jumlah: " + order.total_qty + " Karton\n" +
                "Total Pembayaran: " + FormatUtils.formatRupiah(order.total) + "\n" +
                "Waktu Order: " + FormatUtils.formatDisplayDate(order.created_at) + " WIB"
            )
            .setPositiveButton("Tutup", null)

        val isPaid = order.payment_status.equals("paid", ignoreCase = true) || order.status.equals("confirmed", ignoreCase = true)

        if (!isPaid && isResellerRole()) {
            dialogBuilder.setNeutralButton("Bayar Midtrans") { _, _ ->
                onPayOrder(order)
            }
        } else if (isPaid) {
            dialogBuilder.setNeutralButton("Kirim Invoice WA") { _, _ ->
                WhatsAppHelper.sendInvoiceNotification(requireContext(), order, order.recipient_phone)
            }
        }

        dialogBuilder.setNegativeButton("🗺️ Peta OSM") { _, _ ->
            onOpenOsmMap(order)
        }
        dialogBuilder.show()
    }

    override fun onUpdateStatus(order: Order, newStatus: String) {
        viewLifecycleOwner.lifecycleScope.launch {
            repository.updateOrderStatus(order.id, newStatus)
            SupabaseClient.updateOrderStatus(requireContext(), order.id, newStatus, order.tracking_number)
            AudioNotificationHelper.playBeepSuccess()
            loadOrders()
            Toast.makeText(requireContext(), "Status pesanan #" + (order.calculation_code ?: "") + " diperbarui via Coroutine ke " + newStatus + "!", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onDeleteOrder(order: Order) {
        AlertDialog.Builder(requireContext())
            .setTitle("Hapus Pesanan #${order.calculation_code ?: order.id}?")
            .setMessage("Data pesanan ini akan dihapus dari database lokal menggunakan Kotlin Coroutines (Dispatchers.IO).")
            .setPositiveButton("Hapus") { _, _ ->
                viewLifecycleOwner.lifecycleScope.launch {
                    val deleted = repository.deleteOrder(order.id)
                    if (isAdded) {
                        AudioNotificationHelper.playBeepSuccess()
                        Toast.makeText(
                            requireContext(),
                            if (deleted > 0) "Pesanan dihapus (Coroutine DELETE)" else "Pesanan remote dihapus dari tampilan lokal",
                            Toast.LENGTH_SHORT
                        ).show()
                        allOrders = allOrders.filterNot { it.id == order.id }
                        filterOrders()
                    }
                }
            }
            .setNegativeButton("Batal", null)
            .show()
    }
}
