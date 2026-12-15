package com.example.mayoramobilelanjut.ui

import android.app.AlertDialog
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.core.view.updatePadding
import com.example.mayoramobilelanjut.R
import com.example.mayoramobilelanjut.api.ApiClient
import com.example.mayoramobilelanjut.database.MayoraSqliteHelper
import com.example.mayoramobilelanjut.model.ApiResponse
import com.example.mayoramobilelanjut.model.IssueRequest
import com.example.mayoramobilelanjut.model.Order
import com.example.mayoramobilelanjut.model.StoreGroup
import com.example.mayoramobilelanjut.supabase.SupabaseClient
import com.example.mayoramobilelanjut.util.AudioNotificationHelper
import com.example.mayoramobilelanjut.util.IntentDataCache
import com.google.android.material.button.MaterialButton
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class StoreDetailActivity : AppCompatActivity() {

    private lateinit var storeGroup: StoreGroup
    private lateinit var dbHelper: MayoraSqliteHelper

    private val podLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == RESULT_OK) {
            setResult(RESULT_OK)
            finish()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_store_detail)

        dbHelper = MayoraSqliteHelper(this)
        WindowInsetsControllerCompat(window, window.decorView).isAppearanceLightStatusBars = true

        val root: View = findViewById(R.id.storeDetailRoot)
        val headerBar: View = findViewById(R.id.storeDetailHeaderBar)
        val actionsCard: View = findViewById(R.id.cardStoreDetailActions)
        val initialTop = headerBar.paddingTop
        val initialBottom = actionsCard.paddingBottom

        ViewCompat.setOnApplyWindowInsetsListener(root) { _, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            headerBar.updatePadding(top = systemBars.top + initialTop)
            actionsCard.updatePadding(bottom = systemBars.bottom + initialBottom)
            insets
        }

        val group = try {
            intent.getSerializableExtra("store_group") as? StoreGroup
        } catch (_: Exception) {
            null
        }
        if (group == null) {
            Toast.makeText(this, "Data toko tidak ditemukan", Toast.LENGTH_SHORT).show()
            finish()
            return
        }
        storeGroup = group.copy(
            orders = group.orders.map { IntentDataCache.getOrder(it.id) ?: it }
        )

        bindViews()
    }

    private fun bindViews() {
        findViewById<ImageButton>(R.id.btnBackStoreDetail).setOnClickListener { finish() }

        val tvTitle: TextView = findViewById(R.id.tvStoreDetailTitle)
        val tvBadge: TextView = findViewById(R.id.tvStoreDetailBadge)
        val tvAddress: TextView = findViewById(R.id.tvStoreDetailAddress)
        val tvRecipient: TextView = findViewById(R.id.tvStoreDetailRecipient)
        val btnCall: MaterialButton = findViewById(R.id.btnStoreDetailCall)
        val tvSummary: TextView = findViewById(R.id.tvStoreDetailSummary)
        val tvFleet: TextView = findViewById(R.id.tvStoreDetailFleet)
        val layoutIssue: View = findViewById(R.id.layoutStoreDetailIssue)
        val tvIssueText: TextView = findViewById(R.id.tvStoreDetailIssueText)
        val container: LinearLayout = findViewById(R.id.layoutStoreProductsContainer)

        val layoutActiveActions: View = findViewById(R.id.layoutActiveStoreActions)
        val btnSubmitPod: MaterialButton = findViewById(R.id.btnStoreSubmitPod)
        val btnReportIssue: MaterialButton = findViewById(R.id.btnStoreReportIssue)
        val btnViewPod: MaterialButton = findViewById(R.id.btnStoreViewPod)

        tvTitle.text = storeGroup.storeName
        tvAddress.text = storeGroup.shippingAddress
        tvRecipient.text = "👤 ${storeGroup.recipientName}" + if (storeGroup.recipientPhone.isNotEmpty()) " (${storeGroup.recipientPhone})" else ""
        val formattedWeight = String.format(java.util.Locale.US, "%.1f", storeGroup.totalWeight)
        tvSummary.text = "${storeGroup.orders.size} Pesanan · ${storeGroup.totalQty} Koli · $formattedWeight kg"
        tvFleet.text = storeGroup.fleetPlate

        btnCall.setOnClickListener {
            if (storeGroup.recipientPhone.isNotEmpty()) {
                startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${storeGroup.recipientPhone}")))
            } else {
                Toast.makeText(this, "Nomor telepon tidak tersedia", Toast.LENGTH_SHORT).show()
            }
        }

        if (storeGroup.isAllDelivered) {
            tvBadge.text = "Selesai (POD)"
            tvBadge.setTextColor(Color.parseColor("#059669"))
            tvBadge.setBackgroundColor(Color.parseColor("#ECFDF5"))
        } else if (storeGroup.hasAnyIssue && storeGroup.issueOrders.size == storeGroup.activeOrders.size) {
            tvBadge.text = "Kendala Pengantaran"
            tvBadge.setTextColor(Color.parseColor("#9F1239"))
            tvBadge.setBackgroundColor(Color.parseColor("#FFE4E6"))
        } else {
            tvBadge.text = "Siap Diantar"
            tvBadge.setTextColor(Color.parseColor("#1E40AF"))
            tvBadge.setBackgroundColor(Color.parseColor("#DBEAFE"))
        }

        val issueNotes = storeGroup.issueOrders.mapNotNull { it.shipment?.issue_notes ?: it.shipment?.issue_type }.distinct()
        if (issueNotes.isNotEmpty()) {
            layoutIssue.visibility = View.VISIBLE
            tvIssueText.text = "⚠️ Kendala: ${issueNotes.joinToString("; ")}"
        } else {
            layoutIssue.visibility = View.GONE
        }

        container.removeAllViews()
        val inflater = LayoutInflater.from(this)
        for (order in storeGroup.orders) {
            val orderCode = order.calculation_code ?: "ORD-${order.id}"
            val isDelivered = order.effectiveShippingStatus == "delivered"
            val hasIssue = !order.shipment?.issue_type.isNullOrEmpty() || order.effectiveShippingStatus == "issue"
            val items = order.items

            if (!items.isNullOrEmpty()) {
                for (item in items) {
                    val itemView = inflater.inflate(R.layout.item_store_product, container, false)
                    val tvName: TextView = itemView.findViewById(R.id.tvItemProductName)
                    val tvQty: TextView = itemView.findViewById(R.id.tvItemQty)
                    val tvCode: TextView = itemView.findViewById(R.id.tvItemOrderCode)
                    val tvStatus: TextView = itemView.findViewById(R.id.tvItemStatusBadge)

                    tvName.text = item.product?.name ?: "Produk Mayora"
                    tvQty.text = "${item.quantity} Koli"
                    tvCode.text = "No. Order: #$orderCode"
                    applyStatusBadge(tvStatus, isDelivered, hasIssue)
                    container.addView(itemView)
                }
            } else {
                val itemView = inflater.inflate(R.layout.item_store_product, container, false)
                val tvName: TextView = itemView.findViewById(R.id.tvItemProductName)
                val tvQty: TextView = itemView.findViewById(R.id.tvItemQty)
                val tvCode: TextView = itemView.findViewById(R.id.tvItemOrderCode)
                val tvStatus: TextView = itemView.findViewById(R.id.tvItemStatusBadge)

                tvName.text = "Paket Pesanan #$orderCode"
                val qty = if (order.total_qty > 0) order.total_qty else 1
                tvQty.text = "$qty Koli"
                tvCode.text = "No. Order: #$orderCode"
                applyStatusBadge(tvStatus, isDelivered, hasIssue)
                container.addView(itemView)
            }
        }

        if (storeGroup.hasActiveOrders) {
            layoutActiveActions.visibility = View.VISIBLE
            btnSubmitPod.setOnClickListener {
                val safeActive = IntentDataCache.stripOrdersForIntent(storeGroup.activeOrders)
                val intent = Intent(this, PodActivity::class.java).apply {
                    putExtra("orders", safeActive)
                    putExtra("order", safeActive.first())
                    putExtra("store_name", storeGroup.storeName)
                }
                podLauncher.launch(intent)
            }
            btnReportIssue.setOnClickListener {
                showIssueDialog(storeGroup.activeOrders)
            }
        } else {
            layoutActiveActions.visibility = View.GONE
        }

        if (storeGroup.deliveredOrders.isNotEmpty()) {
            btnViewPod.visibility = View.VISIBLE
            btnViewPod.setOnClickListener {
                val safeDelivered = IntentDataCache.stripOrdersForIntent(storeGroup.deliveredOrders)
                val intent = Intent(this, PodDetailActivity::class.java).apply {
                    putExtra("orders", safeDelivered)
                    putExtra("order", safeDelivered.first())
                    putExtra("order_id", safeDelivered.first().id)
                    putExtra("store_name", storeGroup.storeName)
                }
                startActivity(intent)
            }
        } else {
            btnViewPod.visibility = View.GONE
        }
    }

    private fun applyStatusBadge(tvStatus: TextView, isDelivered: Boolean, hasIssue: Boolean) {
        when {
            isDelivered -> {
                tvStatus.text = "Selesai (POD)"
                tvStatus.setTextColor(Color.parseColor("#059669"))
                tvStatus.setBackgroundColor(Color.parseColor("#ECFDF5"))
            }
            hasIssue -> {
                tvStatus.text = "Kendala"
                tvStatus.setTextColor(Color.parseColor("#9F1239"))
                tvStatus.setBackgroundColor(Color.parseColor("#FFE4E6"))
            }
            else -> {
                tvStatus.text = "Siap Diantar"
                tvStatus.setTextColor(Color.parseColor("#1E40AF"))
                tvStatus.setBackgroundColor(Color.parseColor("#DBEAFE"))
            }
        }
    }

    private fun showIssueDialog(targetOrders: List<Order>) {
        if (targetOrders.isEmpty()) return
        val builder = AlertDialog.Builder(this)
        val dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_report_issue, null)
        builder.setView(dialogView)
        val dialog = builder.create()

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
        spIssueType.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, issues)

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
            val api = ApiClient.getService(this)
            var completed = 0
            for (order in targetOrders) {
                dbHelper.reportOrderIssue(order.id, selectedIssue, notes)
                SupabaseClient.reportOrderIssue(this, order.id, selectedIssue, notes)

                api.reportIssue(order.id, IssueRequest(selectedIssue, notes)).enqueue(object : Callback<ApiResponse> {
                    override fun onResponse(call: Call<ApiResponse>, response: Response<ApiResponse>) {
                        completed++
                        checkDone()
                    }

                    override fun onFailure(call: Call<ApiResponse>, t: Throwable) {
                        completed++
                        checkDone()
                    }

                    private fun checkDone() {
                        if (completed >= targetOrders.size) {
                            AudioNotificationHelper.playAlertChime()
                            Toast.makeText(this@StoreDetailActivity, "Laporan kendala toko berhasil dikirim.", Toast.LENGTH_SHORT).show()
                            setResult(RESULT_OK)
                            finish()
                        }
                    }
                })
            }
        }

        dialog.show()
    }
}
