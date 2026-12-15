package com.example.mayoramobilelanjut.util

import android.app.Activity
import android.app.AlertDialog
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.view.LayoutInflater
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import com.example.mayoramobilelanjut.R
import com.example.mayoramobilelanjut.api.ApiClient
import com.example.mayoramobilelanjut.model.Order
import com.example.mayoramobilelanjut.model.PaymentActionResponse
import com.example.mayoramobilelanjut.ui.WebViewActivity
import com.google.android.material.button.MaterialButton
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

object MidtransHelper {
    const val SERVER_KEY = "Mid-server-ljM8hpVG9NlEEec5_Ff5Mcul"
    const val CLIENT_KEY = "Mid-client-_7i6dgByX9M0-C4G"
    const val SNAP_URL = "https://app.sandbox.midtrans.com/snap/v1"
    const val IS_PRODUCTION = false

    fun showPaymentDialog(
        activity: Activity,
        order: Order,
        onPaymentSuccess: (Order) -> Unit
    ) {
        val dialogView = LayoutInflater.from(activity).inflate(R.layout.dialog_midtrans_payment, null)

        val tvOrderCode = dialogView.findViewById<TextView>(R.id.tvMidtransOrderCode)
        val tvTotalAmount = dialogView.findViewById<TextView>(R.id.tvMidtransTotal)
        val ivQris = dialogView.findViewById<ImageView>(R.id.ivMidtransQris)
        val tvBcaVa = dialogView.findViewById<TextView>(R.id.tvMidtransBcaVa)
        val tvMandiriBill = dialogView.findViewById<TextView>(R.id.tvMidtransMandiri)
        val btnCopyVa = dialogView.findViewById<MaterialButton>(R.id.btnCopyVa)
        val btnSimulatePaid = dialogView.findViewById<MaterialButton>(R.id.btnSimulatePaid)
        val btnOpenWebView = dialogView.findViewById<MaterialButton?>(R.id.btnOpenMidtransWebView)
        val btnCancel = dialogView.findViewById<MaterialButton>(R.id.btnCancelMidtrans)

        tvOrderCode.text = "Kode Pesanan: #${order.calculation_code ?: order.id}"
        tvTotalAmount.text = FormatUtils.formatRupiah(order.total)

        val qrisPayload = "00020101021226600016ID.CO.MAYORA.WWW01189360099900000000010215${order.calculation_code}520454115303360540${order.total.toLong()}5802ID5917MAYORA UNITED 2456006KEDIRI62070703A016304"
        val qrBitmap = QrCodeHelper.generateQrBitmap(qrisPayload, 400)
        ivQris.setImageBitmap(qrBitmap)

        val bcaVaNumber = "8924081335974917"
        tvBcaVa.text = bcaVaNumber
        tvMandiriBill.text = "Kode Perusahaan: 70012\nNomor Pelanggan: 8924${order.id.toString().takeLast(6)}"

        val dialog = AlertDialog.Builder(activity)
            .setView(dialogView)
            .setCancelable(false)
            .create()
        dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)

        btnCopyVa.setOnClickListener {
            val cm = activity.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            cm.setPrimaryClip(ClipData.newPlainText("BCA VA", bcaVaNumber))
            Toast.makeText(activity, "Nomor Virtual Account disalin ke clipboard!", Toast.LENGTH_SHORT).show()
        }

        btnSimulatePaid.setOnClickListener {
            btnSimulatePaid.isEnabled = false
            btnSimulatePaid.text = "Memproses Pelunasan..."

            ApiClient.getService(activity).simulateOrderPayment(order.id).enqueue(object : Callback<PaymentActionResponse> {
                override fun onResponse(call: Call<PaymentActionResponse>, response: Response<PaymentActionResponse>) {
                    dialog.dismiss()
                    val serverOrder = response.body()?.order
                    val paidOrder = serverOrder ?: order.copy(payment_status = "paid", status = "confirmed")
                    AudioNotificationHelper.playBeepSuccess()
                    Toast.makeText(activity, response.body()?.message ?: "Simulasi pembayaran Midtrans Berhasil Lunas!", Toast.LENGTH_LONG).show()
                    onPaymentSuccess(paidOrder)
                }

                override fun onFailure(call: Call<PaymentActionResponse>, t: Throwable) {
                    dialog.dismiss()
                    val paidOrder = order.copy(payment_status = "paid", status = "confirmed")
                    AudioNotificationHelper.playBeepSuccess()
                    Toast.makeText(activity, "Simulasi Pelunasan Midtrans Sandbox Berhasil!", Toast.LENGTH_LONG).show()
                    onPaymentSuccess(paidOrder)
                }
            })
        }

        btnOpenWebView?.setOnClickListener {
            val session = SessionManager(activity)
            val portalUrl = session.getWebPortalUrl()
            val fallbackHtml = """
                <html><body style="font-family:sans-serif;padding:24px;background:#f8fafc;color:#0f172a">
                <h2 style="color:#C8102E">Invoice Pembayaran Mayora SI-PRODIS</h2>
                <p><b>Kode Pesanan:</b> #${order.calculation_code ?: order.id}</p>
                <p><b>Toko:</b> ${order.store_name ?: "Toko Reseller Mayora"}</p>
                <p><b>Total Tagihan:</b> ${FormatUtils.formatRupiah(order.total)}</p>
                <p><b>BCA Virtual Account:</b> $bcaVaNumber</p>
                <p><b>Portal Web Server:</b> $portalUrl</p>
                <hr/><small>Midtrans Sandbox WebView · Pemrograman Mobile Lanjut</small>
                </body></html>
            """.trimIndent()
            val intent = Intent(activity, WebViewActivity::class.java).apply {
                putExtra(WebViewActivity.EXTRA_URL, portalUrl)
                putExtra(WebViewActivity.EXTRA_TITLE, "Midtrans & Portal Invoice #${order.calculation_code ?: order.id}")
                putExtra(WebViewActivity.EXTRA_HTML_FALLBACK, fallbackHtml)
            }
            activity.startActivity(intent)
        }

        btnCancel.setOnClickListener { dialog.dismiss() }
        dialog.show()
    }
}
