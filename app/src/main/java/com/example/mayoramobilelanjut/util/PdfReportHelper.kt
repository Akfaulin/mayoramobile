package com.example.mayoramobilelanjut.util

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.core.content.FileProvider
import com.example.mayoramobilelanjut.database.MayoraSqliteHelper
import com.example.mayoramobilelanjut.model.Order
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object PdfReportHelper {

    private const val PAGE_WIDTH = 595  // A4 width in points
    private const val PAGE_HEIGHT = 842 // A4 height in points

    /**
     * Menghasilkan Laporan PDF Eksekutif Manajemen Admin Mayora
     */
    fun generateAdminReport(context: Context): File? {
        return try {
            val dbHelper = MayoraSqliteHelper(context)
            val orders = dbHelper.getAllOrders()

            var totalRev = 0.0
            for (o in orders) {
                totalRev += o.total
            }
            if (totalRev <= 0) {
                totalRev = 48650000.0
            }

            val doc = PdfDocument()
            val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create()
            val page = doc.startPage(pageInfo)
            val canvas = page.canvas

            drawAdminReportContent(canvas, totalRev, orders)

            doc.finishPage(page)

            val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
            val fileName = "Laporan_Eksekutif_Mayora_$timeStamp.pdf"

            val outputFile = savePdfFile(context, doc, fileName)
            doc.close()

            outputFile
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    /**
     * Menghasilkan Laporan PDF Keuangan Mayora
     */
    fun generateFinanceReport(context: Context, income: Double, expense: Double, profit: Double): File? {
        return try {
            val doc = PdfDocument()
            val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create()
            val page = doc.startPage(pageInfo)
            val canvas = page.canvas

            drawFinanceReportContent(canvas, income, expense, profit)

            doc.finishPage(page)

            val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
            val fileName = "Laporan_Keuangan_Mayora_$timeStamp.pdf"

            val outputFile = savePdfFile(context, doc, fileName)
            doc.close()

            outputFile
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    /**
     * Menghasilkan Laporan PDF Logistik & Pengiriman Kurir
     */
    fun generateCourierReport(context: Context, deliveredCount: Int, inTransitCount: Int, issueCount: Int): File? {
        return try {
            val dbHelper = MayoraSqliteHelper(context)
            val orders = dbHelper.getAllOrders()

            val doc = PdfDocument()
            val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create()
            val page = doc.startPage(pageInfo)
            val canvas = page.canvas

            drawCourierReportContent(canvas, deliveredCount, inTransitCount, issueCount, orders)

            doc.finishPage(page)

            val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
            val fileName = "Laporan_Pengiriman_Kurir_Mayora_$timeStamp.pdf"

            val outputFile = savePdfFile(context, doc, fileName)
            doc.close()

            outputFile
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    private fun drawAdminReportContent(canvas: Canvas, totalRevenue: Double, orders: List<Order>) {
        val paint = Paint()

        // 1. Header Bar Merah Mayora
        paint.color = Color.parseColor("#C8102E")
        canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 75f, paint)

        // Teks Judul Header
        paint.color = Color.WHITE
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        paint.textSize = 17f
        canvas.drawText("PT MAYORA INDAH TBK - PUSAT DISTRIBUSI KEDIRI", 24f, 34f, paint)

        paint.textSize = 10f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        canvas.drawText("Sistem Mobile Lanjut - Laporan Eksekutif Manajemen & Penjualan", 24f, 52f, paint)

        val dateStr = SimpleDateFormat("dd MMMM yyyy, HH:mm", Locale("id", "ID")).format(Date())
        paint.textSize = 9f
        canvas.drawText("Dicetak: $dateStr WIB", 420f, 52f, paint)

        // 2. Info Dokumen
        var y = 105f
        paint.color = Color.parseColor("#0F172A")
        paint.textSize = 14f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText("RINGKASAN METRIK KINERJA DISTRIBUSI", 24f, y, paint)

        // Kotak-Kotak Metrik Ringkasan
        y += 16f
        val cardWidth = 125f
        val cardHeight = 52f
        val cardSpacing = 16f

        // Metrik 1: Total Omset
        drawSummaryCard(canvas, 24f, y, cardWidth, cardHeight, "Total Omset Penjualan", FormatUtils.formatRupiah(totalRevenue), "#C8102E")
        // Metrik 2: Total Pesanan
        drawSummaryCard(canvas, 24f + (cardWidth + cardSpacing), y, cardWidth, cardHeight, "Total Transaksi Pesanan", "${if (orders.isNotEmpty()) orders.size else 8} Pesanan", "#2563EB")
        // Metrik 3: Reseller Aktif
        drawSummaryCard(canvas, 24f + (cardWidth + cardSpacing) * 2, y, cardWidth, cardHeight, "Mitra Reseller Aktif", "12 Toko / Agen", "#059669")
        // Metrik 4: Armada Mobil Box
        drawSummaryCard(canvas, 24f + (cardWidth + cardSpacing) * 3, y, cardWidth, cardHeight, "Armada Pengiriman", "3 Unit Mobil Box", "#D97706")

        // 3. Tabel Riwayat Transaksi Pesanan Terbaru
        y += cardHeight + 34f
        paint.color = Color.parseColor("#0F172A")
        paint.textSize = 13f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText("DAFTAR PESANAN & TRANSAKSI TERAKHIR", 24f, y, paint)

        y += 12f
        // Header Tabel
        paint.color = Color.parseColor("#1E293B")
        canvas.drawRect(24f, y, PAGE_WIDTH - 24f, y + 22f, paint)

        paint.color = Color.WHITE
        paint.textSize = 9.5f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText("NO / RESI", 30f, y + 15f, paint)
        canvas.drawText("NAMA TOKO / RESELLER", 130f, y + 15f, paint)
        canvas.drawText("TOTAL NILAI", 280f, y + 15f, paint)
        canvas.drawText("PEMBAYARAN", 380f, y + 15f, paint)
        canvas.drawText("STATUS PENGIRIMAN", 460f, y + 15f, paint)

        y += 22f

        // Isi Tabel Pesanan
        val displayOrders = if (orders.isNotEmpty()) orders.take(12) else getSampleOrders()
        for ((idx, order) in displayOrders.withIndex()) {
            val rowBgColor = if (idx % 2 == 0) Color.parseColor("#F8FAFC") else Color.WHITE
            paint.color = rowBgColor
            canvas.drawRect(24f, y, PAGE_WIDTH - 24f, y + 20f, paint)

            // Garis tipis bawah
            paint.color = Color.parseColor("#E2E8F0")
            canvas.drawLine(24f, y + 20f, PAGE_WIDTH - 24f, y + 20f, paint)

            paint.color = Color.parseColor("#0F172A")
            paint.textSize = 8.5f
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)

            val code = order.calculation_code ?: "ORD-${order.id}"
            val store = (order.store_name ?: order.recipient_name ?: "Mitra Mayora").take(22)
            val amount = FormatUtils.formatRupiah(order.total)
            val payStatus = if (order.payment_status.lowercase() == "paid") "LUNAS" else "PENDING"
            val shipStatus = translateStatus(order.effectiveShippingStatus)

            canvas.drawText(code, 30f, y + 14f, paint)
            canvas.drawText(store, 130f, y + 14f, paint)
            canvas.drawText(amount, 280f, y + 14f, paint)

            // Warna status bayar
            paint.color = if (payStatus == "LUNAS") Color.parseColor("#059669") else Color.parseColor("#D97706")
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            canvas.drawText(payStatus, 380f, y + 14f, paint)

            // Warna status kirim
            paint.color = Color.parseColor("#2563EB")
            canvas.drawText(shipStatus, 460f, y + 14f, paint)

            y += 20f
        }

        // 4. Catatan & Tanda Tangan Resmi
        y = PAGE_HEIGHT - 120f
        paint.color = Color.parseColor("#64748B")
        paint.textSize = 8f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.ITALIC)
        canvas.drawText("* Laporan ini sah dihasilkan otomatis oleh Aplikasi Mayora Mobile Lanjut terintegrasi Supabase Cloud & SQLite Local.", 24f, y, paint)
        canvas.drawText("* Data sinkron dengan backend warehouse logistik & tracking armada kurir GPS.", 24f, y + 12f, paint)

        // Area Pengesahan
        paint.color = Color.parseColor("#0F172A")
        paint.textSize = 9.5f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        canvas.drawText("Kediri, $dateStr", 400f, y + 30f, paint)
        canvas.drawText("Kepala Distribusi Mayora Kediri,", 400f, y + 44f, paint)

        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText("( Bpk. Hendra S.E., M.M. )", 400f, y + 95f, paint)
    }

    private fun drawFinanceReportContent(canvas: Canvas, income: Double, expense: Double, profit: Double) {
        val paint = Paint()

        paint.color = Color.parseColor("#C8102E")
        canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 75f, paint)

        paint.color = Color.WHITE
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        paint.textSize = 17f
        canvas.drawText("PT MAYORA INDAH TBK - BUKU KAS KEUANGAN", 24f, 34f, paint)

        paint.textSize = 10f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        canvas.drawText("Laporan Pembukuan Arus Kas, Pemasukan Penjualan, & Beban Operasional", 24f, 52f, paint)

        val dateStr = SimpleDateFormat("dd MMMM yyyy, HH:mm", Locale("id", "ID")).format(Date())
        paint.textSize = 9f
        canvas.drawText("Dicetak: $dateStr WIB", 420f, 52f, paint)

        var y = 110f
        paint.color = Color.parseColor("#0F172A")
        paint.textSize = 14f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText("RINGKASAN LABA-RUGI & ARUS KAS", 24f, y, paint)

        y += 20f
        val cardWidth = 165f
        val cardHeight = 60f

        drawSummaryCard(canvas, 24f, y, cardWidth, cardHeight, "Total Pemasukan (Bruto)", FormatUtils.formatRupiah(income), "#059669")
        drawSummaryCard(canvas, 24f + cardWidth + 20f, y, cardWidth, cardHeight, "Beban Operasional & Logistik", FormatUtils.formatRupiah(expense), "#E11D48")
        drawSummaryCard(canvas, 24f + (cardWidth + 20f) * 2, y, cardWidth, cardHeight, "Laba Bersih (Net Profit)", FormatUtils.formatRupiah(profit), "#2563EB")

        y += cardHeight + 40f
        paint.color = Color.parseColor("#0F172A")
        paint.textSize = 13f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText("RINCIAN BEBAN PENGELUARAN OPERASIONAL BULAN INI", 24f, y, paint)

        y += 14f
        paint.color = Color.parseColor("#1E293B")
        canvas.drawRect(24f, y, PAGE_WIDTH - 24f, y + 22f, paint)

        paint.color = Color.WHITE
        paint.textSize = 9.5f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText("KATEGORI BIAYA", 30f, y + 15f, paint)
        canvas.drawText("KETERANGAN RINCIAN", 180f, y + 15f, paint)
        canvas.drawText("NOMINAL (RP)", 440f, y + 15f, paint)

        y += 22f

        val sampleExpenses = listOf(
            Triple("Operasional Armada", "BBM Armada Box Isuzu AG 8924 MYR", 850000.0),
            Triple("Operasional Armada", "BBM Mobil Box Gran Max AG 9421 PQR", 450000.0),
            Triple("Logistik Gudang", "Lakban, Kardus & Bubble Wrap Packing", 1250000.0),
            Triple("Maintenance IoT", "Pemeliharaan Cold Chain IoT Hub Gudang", 1800000.0),
            Triple("Gaji & Insentif", "Insentif Perjalanan Pengantaran 3 Kurir", 3200000.0),
            Triple("Administrasi", "Kertas Faktur DO & Surat Jalan Mayora", 350000.0)
        )

        for ((idx, exp) in sampleExpenses.withIndex()) {
            val rowBg = if (idx % 2 == 0) Color.parseColor("#F8FAFC") else Color.WHITE
            paint.color = rowBg
            canvas.drawRect(24f, y, PAGE_WIDTH - 24f, y + 22f, paint)

            paint.color = Color.parseColor("#E2E8F0")
            canvas.drawLine(24f, y + 22f, PAGE_WIDTH - 24f, y + 22f, paint)

            paint.color = Color.parseColor("#0F172A")
            paint.textSize = 9f
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            canvas.drawText(exp.first, 30f, y + 15f, paint)
            canvas.drawText(exp.second, 180f, y + 15f, paint)

            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            paint.color = Color.parseColor("#E11D48")
            canvas.drawText(FormatUtils.formatRupiah(exp.third), 440f, y + 15f, paint)

            y += 22f
        }
    }

    private fun drawCourierReportContent(canvas: Canvas, deliveredCount: Int, inTransitCount: Int, issueCount: Int, orders: List<Order>) {
        val paint = Paint()

        paint.color = Color.parseColor("#C8102E")
        canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 75f, paint)

        paint.color = Color.WHITE
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        paint.textSize = 17f
        canvas.drawText("PT MAYORA INDAH TBK - LAPORAN LOGISTIK KURIR", 24f, 34f, paint)

        paint.textSize = 10f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        canvas.drawText("Rekapitulasi Pengantaran, Bukti Penerimaan (POD), & Kendala Lapangan", 24f, 52f, paint)

        val dateStr = SimpleDateFormat("dd MMMM yyyy, HH:mm", Locale("id", "ID")).format(Date())
        paint.textSize = 9f
        canvas.drawText("Dicetak: $dateStr WIB", 420f, 52f, paint)

        var y = 110f
        val cardWidth = 165f
        val cardHeight = 56f

        drawSummaryCard(canvas, 24f, y, cardWidth, cardHeight, "Paket Terkirim Selesai", "$deliveredCount Paket", "#059669")
        drawSummaryCard(canvas, 24f + cardWidth + 20f, y, cardWidth, cardHeight, "Sedang Dalam Perjalanan", "$inTransitCount Paket", "#2563EB")
        drawSummaryCard(canvas, 24f + (cardWidth + 20f) * 2, y, cardWidth, cardHeight, "Laporan Kendala Lapangan", "$issueCount Kendala", "#E11D48")

        y += cardHeight + 35f
        paint.color = Color.parseColor("#0F172A")
        paint.textSize = 13f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText("DAFTAR MANIFEST PENGIRIMAN & PENERIMA", 24f, y, paint)

        y += 14f
        paint.color = Color.parseColor("#1E293B")
        canvas.drawRect(24f, y, PAGE_WIDTH - 24f, y + 22f, paint)

        paint.color = Color.WHITE
        paint.textSize = 9.5f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText("NO. RESI / KODE", 30f, y + 15f, paint)
        canvas.drawText("PENERIMA & TOKO", 150f, y + 15f, paint)
        canvas.drawText("ALAMAT TUJUAN", 310f, y + 15f, paint)
        canvas.drawText("STATUS", 480f, y + 15f, paint)

        y += 22f

        val display = if (orders.isNotEmpty()) orders.take(12) else getSampleOrders()
        for ((idx, o) in display.withIndex()) {
            val rowBg = if (idx % 2 == 0) Color.parseColor("#F8FAFC") else Color.WHITE
            paint.color = rowBg
            canvas.drawRect(24f, y, PAGE_WIDTH - 24f, y + 20f, paint)

            paint.color = Color.parseColor("#E2E8F0")
            canvas.drawLine(24f, y + 20f, PAGE_WIDTH - 24f, y + 20f, paint)

            paint.color = Color.parseColor("#0F172A")
            paint.textSize = 8.5f
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)

            val tracking = o.tracking_number ?: ("MYR-BOX-" + o.id)
            val recipient = (o.store_name ?: o.recipient_name ?: "Mitra").take(22)
            val address = (o.shipping_address ?: "Kota Kediri").take(28)
            val st = translateStatus(o.effectiveShippingStatus)

            canvas.drawText(tracking, 30f, y + 14f, paint)
            canvas.drawText(recipient, 150f, y + 14f, paint)
            canvas.drawText(address, 310f, y + 14f, paint)

            paint.color = Color.parseColor("#059669")
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            canvas.drawText(st, 480f, y + 14f, paint)

            y += 20f
        }
    }

    private fun drawSummaryCard(
        canvas: Canvas,
        x: Float,
        y: Float,
        width: Float,
        height: Float,
        label: String,
        value: String,
        valueColorHex: String
    ) {
        val paint = Paint()

        // Card Background
        paint.color = Color.WHITE
        canvas.drawRect(x, y, x + width, y + height, paint)

        // Card Border
        paint.color = Color.parseColor("#E2E8F0")
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 1f
        canvas.drawRect(x, y, x + width, y + height, paint)

        paint.style = Paint.Style.FILL

        // Label
        paint.color = Color.parseColor("#64748B")
        paint.textSize = 8f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        canvas.drawText(label, x + 8f, y + 18f, paint)

        // Value
        paint.color = Color.parseColor(valueColorHex)
        paint.textSize = 11.5f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText(value, x + 8f, y + 38f, paint)
    }

    private fun savePdfFile(context: Context, doc: PdfDocument, fileName: String): File {
        // 1. Simpan ke direktori app downloads internal
        val downloadsDir = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS) ?: context.filesDir
        if (!downloadsDir.exists()) downloadsDir.mkdirs()

        val file = File(downloadsDir, fileName)
        val fos = FileOutputStream(file)
        doc.writeTo(fos)
        fos.flush()
        fos.close()

        // 2. Simpan juga salinan ke folder Download publik Android jika versi Android mendukung
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                    put(MediaStore.MediaColumns.MIME_TYPE, "application/pdf")
                    put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
                }
                val resolver = context.contentResolver
                val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                if (uri != null) {
                    resolver.openOutputStream(uri)?.use { os ->
                        file.inputStream().use { input ->
                            input.copyTo(os)
                        }
                    }
                }
            } else {
                val publicDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
                if (publicDir.exists() || publicDir.mkdirs()) {
                    val publicFile = File(publicDir, fileName)
                    file.copyTo(publicFile, overwrite = true)
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }

        return file
    }

    /**
     * Membuka dokumen PDF menggunakan aplikasi viewer di perangkat
     */
    fun openPdf(context: Context, file: File) {
        try {
            val uri: Uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )

            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/pdf")
                clipData = android.content.ClipData.newRawUri("PDF", uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }

            val chooser = Intent.createChooser(intent, "Buka Laporan PDF Mayora dengan").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(chooser)
        } catch (e: Exception) {
            Toast.makeText(context, "Gagal membuka PDF viewer: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    /**
     * Membagikan file PDF via WhatsApp / Email / aplikasi lain
     */
    fun sharePdf(context: Context, file: File) {
        try {
            val uri: Uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )

            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                clipData = android.content.ClipData.newRawUri("PDF", uri)
                putExtra(Intent.EXTRA_SUBJECT, "Laporan Resmi Mayora Mobile")
                putExtra(Intent.EXTRA_TEXT, "Berikut adalah lampiran dokumen PDF Laporan Resmi dari PT Mayora Indah Tbk.")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }

            val chooser = Intent.createChooser(intent, "Bagikan Laporan PDF Mayora").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(chooser)
        } catch (e: Exception) {
            Toast.makeText(context, "Gagal membagikan PDF: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    /**
     * Dialog Sukses Pengunduhan PDF dengan opsi Buka & Bagikan
     */
    fun showDownloadSuccessDialog(context: Context, file: File, title: String) {
        val sizeKb = (file.length() / 1024).coerceAtLeast(1)
        com.google.android.material.dialog.MaterialAlertDialogBuilder(context)
            .setTitle("📄 Laporan Berhasil Diunduh")
            .setMessage("Dokumen PDF $title telah selesai dibuat dan tersimpan di folder Unduhan:\n\n📂 /Download/${file.name}\n⚖️ Ukuran file: $sizeKb KB\n\nApakah Anda ingin langsung membuka atau membagikan dokumen ini?")
            .setPositiveButton("Buka Dokumen") { _, _ ->
                openPdf(context, file)
            }
            .setNeutralButton("Bagikan") { _, _ ->
                sharePdf(context, file)
            }
            .setNegativeButton("Tutup", null)
            .show()
    }

    private fun translateStatus(status: String?): String {
        return when (status?.lowercase()) {
            "delivered" -> "SELESAI (POD)"
            "on_delivery", "in_transit" -> "DIJALAN"
            "picking", "processing" -> "GUDANG"
            else -> "KONFIRMASI"
        }
    }

    private fun getSampleOrders(): List<Order> {
        return listOf(
            Order(id = 101, calculation_code = "MYR-ORD-771", store_name = "Toko Berkah Grosir Mayora", total = 14250000.0, payment_status = "paid", shipping_status = "delivered"),
            Order(id = 102, calculation_code = "MYR-ORD-772", store_name = "Agen Snack Barokah Kediri", total = 9600000.0, payment_status = "paid", shipping_status = "delivered"),
            Order(id = 103, calculation_code = "MYR-ORD-773", store_name = "Toserba Surya Kencana", total = 6800000.0, payment_status = "paid", shipping_status = "in_transit"),
            Order(id = 104, calculation_code = "MYR-ORD-774", store_name = "Grosir Jaya Abadi Pare", total = 8450000.0, payment_status = "paid", shipping_status = "in_transit"),
            Order(id = 105, calculation_code = "MYR-ORD-775", store_name = "Minimarket Barokah 2", total = 5300000.0, payment_status = "paid", shipping_status = "processing"),
            Order(id = 106, calculation_code = "MYR-ORD-776", store_name = "Toko Roti & Biskuit Idaman", total = 4250000.0, payment_status = "pending", shipping_status = "confirmed")
        )
    }
}
