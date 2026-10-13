package com.example.mayoramobilelanjut.util

import android.app.Activity
import android.app.AlertDialog
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.view.LayoutInflater
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import com.example.mayoramobilelanjut.R
import com.example.mayoramobilelanjut.model.Order
import com.google.android.material.button.MaterialButton

object MidtransHelper {
    // API Keys from mayoraintegrasi .env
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
        val btnCancel = dialogView.findViewById<MaterialButton>(R.id.btnCancelMidtrans)

        tvOrderCode.text = "Kode Pesanan: #${order.calculation_code}"
        tvTotalAmount.text = FormatUtils.formatRupiah(order.total)

        // Generate Midtrans QRIS Simulation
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
            dialog.dismiss()
            val paidOrder = order.copy(payment_status = "paid", status = "confirmed")
            AudioNotificationHelper.playBeepSuccess()
            Toast.makeText(activity, "Pembayaran Midtrans Berhasil Diselesaikan!", Toast.LENGTH_LONG).show()

            // Trigger callback which handles DB update & WhatsApp invoice dispatch
            onPaymentSuccess(paidOrder)
        }

        btnCancel.setOnClickListener {
            dialog.dismiss()
        }

        dialog.show()
    }
}
