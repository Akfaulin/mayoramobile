package com.example.mayoramobilelanjut.util

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/**
 * UAS #14: Integrasi LLM Generative AI (Google Gemini 2.5 Flash)
 * Membantu seluruh role Mayora SI-PRODIS (Reseller, Kurir, Gudang, Admin, Finance)
 * menggunakan REST API Gemini (`generateContent`) secara asinkron di `Dispatchers.IO`.
 */
object GeminiAiHelper {

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .build()

    data class GeminiReply(
        val text: String,
        val isLiveGemini: Boolean,
        val modelUsed: String = "gemini-3-flash-preview"
    )

    private val candidateModels = listOf(
        "gemini-3-flash-preview",
        "gemini-3.5-flash-lite",
        "gemini-2.5-flash-lite"
    )

    suspend fun askAssistant(
        context: Context,
        userPrompt: String,
        businessContext: String
    ): GeminiReply = withContext(Dispatchers.IO) {
        val session = SessionManager(context)
        val apiKey = session.getGeminiApiKey().trim()

        if (apiKey.isBlank()) {
            return@withContext GeminiReply(
                text = buildOfflineSmartFallback(userPrompt, businessContext, session.getUserRole()),
                isLiveGemini = false
            )
        }

        try {
            val fullPrompt = """
                Kamu adalah Asisten AI resmi Mayora SI-PRODIS (Sistem Informasi Produk & Distribusi PT Mayora Indah Tbk - Hub Kediri).
                Jawab dalam Bahasa Indonesia yang ringkas, jelas, profesional, dan langsung aplikatif (maksimal 180 kata).

                Konteks data aplikasi saat ini:
                $businessContext

                Pertanyaan pengguna (${session.getUserRole().uppercase()}):
                $userPrompt
            """.trimIndent()

            val payload = JSONObject().apply {
                put("contents", JSONArray().apply {
                    put(JSONObject().apply {
                        put("parts", JSONArray().apply {
                            put(JSONObject().apply {
                                put("text", fullPrompt)
                            })
                        })
                    })
                })
            }

            var lastErrorCode = 0
            for (modelName in candidateModels) {
                val endpoint = "https://generativelanguage.googleapis.com/v1beta/models/$modelName:generateContent?key=$apiKey"
                val req = Request.Builder()
                    .url(endpoint)
                    .post(payload.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
                    .build()

                client.newCall(req).execute().use { resp ->
                    lastErrorCode = resp.code
                    val body = resp.body?.string().orEmpty()
                    if (resp.isSuccessful && body.isNotBlank()) {
                        val json = JSONObject(body)
                        val candidates = json.optJSONArray("candidates")
                        val first = candidates?.optJSONObject(0)
                        val content = first?.optJSONObject("content")
                        val parts = content?.optJSONArray("parts")
                        val answer = parts?.optJSONObject(0)?.optString("text")?.trim()
                        if (!answer.isNullOrBlank()) {
                            return@withContext GeminiReply(answer, true, modelName)
                        }
                    }
                }
            }
            return@withContext GeminiReply(
                text = "⚠️ Gemini API mengembalikan HTTP $lastErrorCode.\n\n" +
                    buildOfflineSmartFallback(userPrompt, businessContext, session.getUserRole()),
                isLiveGemini = false,
                modelUsed = "offline-fallback"
            )
        } catch (e: Exception) {
            return@withContext GeminiReply(
                text = "⚠️ Koneksi Gemini AI sedang offline (${e.localizedMessage}).\n\n" +
                    buildOfflineSmartFallback(userPrompt, businessContext, session.getUserRole()),
                isLiveGemini = false
            )
        }
    }

    private fun buildOfflineSmartFallback(prompt: String, contextData: String, role: String): String {
        val q = prompt.lowercase()
        return when {
            q.contains("tier") || q.contains("diskon") || q.contains("paket") || role.equals("reseller", true) -> {
                "✨ Rekomendasi Paket Optimasi Tier Mayora:\n" +
                    "1. Untuk mencapai Semi Grosir (≥ Rp 4.000.000, Diskon Tier 1.75% + Channel 0.25%), kombinasikan 12 karton Roma Kelapa (Rp 2.580.000) + 9 karton Torabika Duo (Rp 1.512.000) = Rp 4.092.000.\n" +
                    "2. Untuk Big Grosir (≥ Rp 16.000.000, Diskon 3.00% total), fokus pada SKU fast-moving: Roma Kelapa, Torabika Duo, dan Beng-Beng Box.\n\n" +
                    "📊 Ringkasan Data Aktif:\n$contextData\n\n" +
                    "💡 Tip: Masukkan Gemini API Key di tombol Pengaturan AI untuk jawaban generative real-time."
            }
            q.contains("rute") || q.contains("kurir") || q.contains("kendala") || role.equals("kurir", true) -> {
                "🚚 Saran Optimasi Rute & Operasional Kurir Kediri:\n" +
                    "1. Prioritaskan pengiriman area pusat (Jl. Dhoho & Jl. Mayor Bismo) sebelum jam padat pukul 10.00 WIB.\n" +
                    "2. Lakukan Pickup Sekaligus per toko agar muatan efisien.\n" +
                    "3. Saat serah terima, ambil foto via CameraX agar AI TFLite memverifikasi keutuhan kardus sebelum tanda tangan digital.\n\n" +
                    "📊 Data Rute Saat Ini:\n$contextData"
            }
            else -> {
                "📈 Ringkasan Analisis Cerdas SI-PRODIS ($role):\n" +
                    "$contextData\n\n" +
                    "Rekomendasi Aksi:\n" +
                    "• Pantau SKU dengan stok < 60 karton untuk restock cepat.\n" +
                    "• Tindak lanjuti pesanan berstatus kendala/unpaid agar cashflow tetap sehat.\n\n" +
                    "💡 Masukkan Gemini API Key (Google AI Studio) untuk mengaktifkan inferensi live Gemini 2.5 Flash."
            }
        }
    }
}
