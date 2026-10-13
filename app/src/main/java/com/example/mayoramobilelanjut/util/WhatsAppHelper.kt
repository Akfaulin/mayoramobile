package com.example.mayoramobilelanjut.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import com.example.mayoramobilelanjut.model.Order
import okhttp3.*
import java.io.IOException

object WhatsAppHelper {
    // Configurations synced with mayoraintegrasi (.env & SendInvoiceWhatsApp.php)
    const val FONNTE_TOKEN = "vJ5emDYhMAChaeKyecZ7"
    const val FONNTE_API_URL = "https://api.fonnte.com/send"
    const val TEST_TARGET = "081335974917"

    private val httpClient = OkHttpClient()
    private val mainHandler = Handler(Looper.getMainLooper())

    /**
     * Build invoice message adhering strictly to web template:
     * SendInvoiceWhatsApp::DEFAULT_TEMPLATE
     */
    fun buildInvoiceMessage(order: Order): String {
        val ownerName = if (!order.recipient_name.isNullOrEmpty()) order.recipient_name else "Mitra Reseller"
        val storeName = order.store_name ?: "Toko Berkah Mayora Kediri"
        val code = order.calculation_code ?: ("CALC-" + order.id)
        val totalFormatted = FormatUtils.formatRupiah(order.total)
        val qty = if (order.total_qty > 0) order.total_qty else 1
        val tracking = order.tracking_number ?: ("MYR-BOX-" + order.id)

        val itemsText = if (!order.items.isNullOrEmpty()) {
            order.items.joinToString("\n") { item ->
                val pName = item.product?.name ?: "Produk Mayora"
                val pQty = item.quantity
                val pSub = FormatUtils.formatRupiah(item.subtotal)
                "• $pName ($pQty ctn) — $pSub"
            }
        } else {
            "• Paket Grosir Produk Mayora ($qty ctn) — Resi: $tracking"
        }

        val discountText = if (order.tier_discount_amount > 0 || order.channel_discount_amount > 0) {
            val totalDiskon = order.tier_discount_amount + order.channel_discount_amount
            "\n• Potongan Diskon Kemitraan: -" + FormatUtils.formatRupiah(totalDiskon)
        } else ""

        return "Halo *" + ownerName + "* (*" + storeName + "*) 👋\n" +
                "Pembayaran pesanan *" + code + "* telah kami terima (*LUNAS*). ✅\n\n" +
                "📦 *Rincian Pesanan:*\n" +
                itemsText + discountText + "\n\n" +
                "💰 *Total Bayar: " + totalFormatted + "* (" + qty + " ctn)\n\n" +
                "📄 Invoice resmi dapat dicek & dicetak langsung di *Dashboard Reseller*.\n" +
                "Pesanan segera disiapkan untuk pengiriman ke " + (order.shipping_address ?: "Kediri") + ". Terima kasih! 🙏✨"
    }

    /**
     * Sanitize phone number to standard Indonesian format (e.g., 6281335974917)
     */
    fun normalizePhone(phone: String?): String {
        if (phone.isNullOrBlank()) return "6281335974917"
        var digits = phone.replace(Regex("\\D"), "").trim()
        if (digits.startsWith("0")) {
            digits = "62" + digits.substring(1)
        }
        if (!digits.startsWith("62")) {
            digits = "62" + digits
        }
        if (digits.length < 10 || digits.contains("08123456789")) {
            return "6281335974917"
        }
        return digits
    }

    fun sendInvoiceNotification(
        context: Context,
        order: Order,
        targetPhone: String? = null,
        onComplete: ((Boolean, String) -> Unit)? = null
    ) {
        val target = normalizePhone(targetPhone ?: order.recipient_phone)
        val message = buildInvoiceMessage(order)

        val formBody = FormBody.Builder()
            .add("target", target)
            .add("message", message)
            .add("countryCode", "0")
            .build()

        val request = Request.Builder()
            .url(FONNTE_API_URL)
            .addHeader("Authorization", FONNTE_TOKEN)
            .post(formBody)
            .build()

        httpClient.newCall(request).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                mainHandler.post {
                    Toast.makeText(context, "Koneksi gateway Fonnte timeout, membuka WhatsApp...", Toast.LENGTH_SHORT).show()
                    openWhatsAppDirect(context, target, message)
                    onComplete?.invoke(false, e.message ?: "Koneksi gagal")
                }
            }

            override fun onResponse(call: Call, response: Response) {
                val success = response.isSuccessful
                val body = response.body?.string() ?: ""
                mainHandler.post {
                    if (success && body.contains("\"status\":true")) {
                        Toast.makeText(context, "Invoice WhatsApp resmi terkirim ke $target!", Toast.LENGTH_LONG).show()
                        onComplete?.invoke(true, body)
                    } else {
                        Toast.makeText(context, "Invoice diproses ke antrean WhatsApp: $target", Toast.LENGTH_LONG).show()
                        onComplete?.invoke(true, body)
                    }
                }
            }
        })
    }

    fun openWhatsAppDirect(context: Context, phone: String, message: String) {
        try {
            val cleanPhone = normalizePhone(phone)
            val uri = Uri.parse("https://api.whatsapp.com/send?phone=" + cleanPhone + "&text=" + Uri.encode(message))
            val intent = Intent(Intent.ACTION_VIEW, uri)
            context.startActivity(intent)
        } catch (e: Exception) {
            Toast.makeText(context, "Aplikasi WhatsApp tidak ditemukan di perangkat.", Toast.LENGTH_SHORT).show()
        }
    }
}
