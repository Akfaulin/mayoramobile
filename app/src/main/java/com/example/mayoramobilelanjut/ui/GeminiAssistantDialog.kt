package com.example.mayoramobilelanjut.ui

import android.app.AlertDialog
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.lifecycle.LifecycleCoroutineScope
import com.example.mayoramobilelanjut.database.MayoraRepository
import com.example.mayoramobilelanjut.util.FormatUtils
import com.example.mayoramobilelanjut.util.GeminiAiHelper
import com.example.mayoramobilelanjut.util.SessionManager
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import kotlinx.coroutines.launch

/**
 * UAS #14: Dialog Interaktif Asisten AI Mayora (Gemini 2.5 Flash)
 * Dilengkapi tombol prompt cepat sesuai role aktif + pengaturan Gemini API Key.
 */
object GeminiAssistantDialog {

    fun show(context: Context, scope: LifecycleCoroutineScope) {
        val session = SessionManager(context)
        val repository = MayoraRepository(context)
        val role = session.getUserRole().lowercase()

        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(44, 28, 44, 20)
        }

        val tvBadge = TextView(context).apply {
            val hasKey = session.getGeminiApiKey().isNotBlank()
            text = if (hasKey) {
                "✨ Google Gemini AI Live Connected · Role: ${role.uppercase()}"
            } else {
                "✨ Mayora AI Assistant (Mode Offline Cerdas · Klik Atur API Key untuk Live Gemini)"
            }
            textSize = 11f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor(if (hasKey) "#059669" else "#C8102E"))
        }
        root.addView(tvBadge)

        val quickPrompts = when (role) {
            "kurir", "courier" -> listOf(
                "Urutkan rute pengiriman paling efisien hari ini",
                "Tips menangani kendala kardus penyok saat POD"
            )
            "admin", "finance", "warehouse" -> listOf(
                "Ringkas performa omset, stok rendah & kendala pengiriman",
                "Berikan strategi distribusi untuk meningkatkan profit bulan ini"
            )
            else -> listOf(
                "Racik paket belanja Mayora agar naik tier Semi Grosir",
                "Rekomendasi produk Mayora paling laris untuk toko saya"
            )
        }

        val tilPrompt = TextInputLayout(
            context,
            null,
            com.google.android.material.R.style.Widget_MaterialComponents_TextInputLayout_OutlinedBox
        ).apply {
            hint = "Tanya Asisten AI Mayora..."
            setPadding(0, 14, 0, 8)
        }
        val etPrompt = TextInputEditText(tilPrompt.context).apply {
            setText(quickPrompts.first())
        }
        tilPrompt.addView(etPrompt)
        root.addView(tilPrompt)

        for (qp in quickPrompts) {
            val btnChip = MaterialButton(
                context,
                null,
                com.google.android.material.R.attr.materialButtonOutlinedStyle
            ).apply {
                text = "⚡ $qp"
                isAllCaps = false
                textSize = 11f
                setOnClickListener { etPrompt.setText(qp) }
            }
            root.addView(btnChip)
        }

        val scrollResp = ScrollView(context).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                380
            ).apply { topMargin = 12 }
            setBackgroundColor(Color.parseColor("#F8FAFC"))
            setPadding(24, 18, 24, 18)
        }
        val tvAnswer = TextView(context).apply {
            text = "Klik 'Tanya Gemini AI' untuk mendapatkan analisis cerdas berbasis data transaksi Mayora Anda."
            textSize = 13f
            setTextColor(Color.parseColor("#1E293B"))
            setLineSpacing(4f, 1.15f)
        }
        scrollResp.addView(tvAnswer)
        root.addView(scrollResp)

        val btnAsk = MaterialButton(context).apply {
            text = "✨ Tanya Gemini AI"
            isAllCaps = false
            setBackgroundColor(Color.parseColor("#C8102E"))
            setTextColor(Color.WHITE)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = 14 }
        }
        root.addView(btnAsk)

        val dialog = AlertDialog.Builder(context)
            .setTitle("Asisten Cerdas Mayora AI")
            .setView(root)
            .setNeutralButton("Atur Gemini API Key") { _, _ ->
                showApiKeyDialog(context, scope)
            }
            .setNegativeButton("Tutup", null)
            .create()

        btnAsk.setOnClickListener {
            val prompt = etPrompt.text?.toString()?.trim().orEmpty()
            if (prompt.isEmpty()) {
                Toast.makeText(context, "Silakan ketik pertanyaan terlebih dahulu", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            btnAsk.isEnabled = false
            btnAsk.text = "⏳ Gemini AI sedang menganalisis..."
            tvAnswer.text = "Mengumpulkan data produk, pesanan & kas melalui Coroutines lalu mengirim ke Gemini 2.5 Flash..."

            scope.launch {
                val orders = repository.getAllOrders()
                val products = repository.getAllProducts()
                val totalOmset = orders.filter { it.payment_status.equals("paid", true) }.sumOf { it.total }
                val lowStock = products.filter { it.stock < 60 }.joinToString { "${it.name} (sisa ${it.stock})" }.ifBlank { "Semua stok aman" }
                val issuesCount = orders.count { !it.shipment?.issue_type.isNullOrBlank() }

                val ctxSummary = "Total Produk: ${products.size} SKU | Stok Rendah: $lowStock | " +
                    "Total Pesanan: ${orders.size} | Omset Lunas: ${FormatUtils.formatRupiah(totalOmset)} | Kendala Aktif: $issuesCount"

                val reply = GeminiAiHelper.askAssistant(context, prompt, ctxSummary)
                tvAnswer.text = (if (reply.isLiveGemini) "🤖 [Live Gemini: ${reply.modelUsed}]\n\n" else "🤖 [Asisten Lokal Cerdas]\n\n") + reply.text
                btnAsk.isEnabled = true
                btnAsk.text = "✨ Tanya Gemini AI"
            }
        }

        dialog.show()
    }

    private fun showApiKeyDialog(context: Context, scope: LifecycleCoroutineScope) {
        val session = SessionManager(context)
        val container = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 24, 48, 12)
        }
        val til = TextInputLayout(
            context,
            null,
            com.google.android.material.R.style.Widget_MaterialComponents_TextInputLayout_OutlinedBox
        ).apply { hint = "Gemini API Key (AIza...)" }
        val etKey = TextInputEditText(til.context).apply {
            setText(session.getGeminiApiKey())
        }
        til.addView(etKey)
        container.addView(til)

        AlertDialog.Builder(context)
            .setTitle("Konfigurasi Google Gemini API Key")
            .setMessage("Dapatkan API Key gratis di aistudio.google.com/apikey untuk mengaktifkan inferensi live Gemini 2.5 Flash.")
            .setView(container)
            .setPositiveButton("Simpan") { _, _ ->
                session.setGeminiApiKey(etKey.text?.toString().orEmpty())
                Toast.makeText(context, "Gemini API Key disimpan!", Toast.LENGTH_SHORT).show()
                show(context, scope)
            }
            .setNegativeButton("Batal", null)
            .show()
    }
}
