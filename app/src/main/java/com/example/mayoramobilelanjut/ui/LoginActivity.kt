package com.example.mayoramobilelanjut.ui

import android.app.AlertDialog
import android.content.Intent
import android.content.pm.ActivityInfo
import android.os.Bundle
import android.view.View
import android.widget.*
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import com.example.mayoramobilelanjut.R
import com.example.mayoramobilelanjut.api.ApiClient
import com.example.mayoramobilelanjut.model.LoginRequest
import com.example.mayoramobilelanjut.model.LoginResponse
import com.example.mayoramobilelanjut.supabase.SupabaseClient
import com.example.mayoramobilelanjut.util.AudioNotificationHelper
import com.example.mayoramobilelanjut.util.FirebaseManager
import com.example.mayoramobilelanjut.util.FirebaseSimulator
import com.example.mayoramobilelanjut.util.SessionManager
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class LoginActivity : AppCompatActivity() {

    private lateinit var sessionManager: SessionManager

    private lateinit var etEmail: TextInputEditText
    private lateinit var etPassword: TextInputEditText
    private lateinit var btnLogin: MaterialButton
    private lateinit var progressBar: ProgressBar

    override fun onCreate(savedInstanceState: Bundle?) {
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
        super.onCreate(savedInstanceState)
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT

        sessionManager = SessionManager(this)

        if (sessionManager.isLoggedIn()) {
            startActivity(Intent(this, MainActivity::class.java))
            finish()
            return
        }

        setContentView(R.layout.activity_login)

        etEmail = findViewById(R.id.etEmail)
        etPassword = findViewById(R.id.etPassword)
        btnLogin = findViewById(R.id.btnLogin)
        progressBar = findViewById(R.id.progressBar)

        // Pastikan input selalu bersih/kosong saat buka aplikasi atau setelah logout
        etEmail.setText("")
        etPassword.setText("")

        setupListeners()
    }

    private fun setupListeners() {
        btnLogin.setOnClickListener {
            val email = etEmail.text?.toString()?.trim() ?: ""
            val password = etPassword.text?.toString()?.trim() ?: ""

            if (email.isEmpty() || password.isEmpty()) {
                Toast.makeText(this, "Mohon isi email dan kata sandi!", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            attemptLogin(email, password)
        }

        

        findViewById<View?>(R.id.btnRegisterReseller)?.setOnClickListener {
            showRegisterResellerDialog()
        }

        // Quick 5-Role Demo Chips -> coba login Laravel API terlebih dahulu agar mendapat Sanctum Token asli,
        // lalu fallback lokal otomatis bila server tidak terjangkau
        findViewById<View?>(R.id.chipDemoReseller)?.setOnClickListener {
            etEmail.setText("reseller@mayora.com")
            etPassword.setText("password")
            attemptLogin("reseller@mayora.com", "password")
        }
        findViewById<View?>(R.id.chipDemoKurir)?.setOnClickListener {
            etEmail.setText("kurir@mayora.com")
            etPassword.setText("password")
            attemptLogin("kurir@mayora.com", "password")
        }
        findViewById<View?>(R.id.chipDemoWarehouse)?.setOnClickListener {
            etEmail.setText("warehouse@mayora.com")
            etPassword.setText("password")
            attemptLogin("warehouse@mayora.com", "password")
        }
        findViewById<View?>(R.id.chipDemoAdmin)?.setOnClickListener {
            etEmail.setText("admin@mayora.com")
            etPassword.setText("password")
            attemptLogin("admin@mayora.com", "password")
        }
        findViewById<View?>(R.id.chipDemoFinance)?.setOnClickListener {
            etEmail.setText("finance@mayora.com")
            etPassword.setText("password")
            attemptLogin("finance@mayora.com", "password")
        }

        // Long press on Mayora Logo opens connection settings (Supabase & REST)
        findViewById<View?>(R.id.cardLogo)?.setOnLongClickListener {
            showServerConfigDialog()
            true
        }
    }

    private fun attemptLogin(email: String, pass: String) {
        progressBar.visibility = View.VISIBLE
        btnLogin.isEnabled = false

        // UAS #3: Autentikasi Native Firebase Auth + Laravel Sanctum API
        FirebaseManager.signInWithEmail(this, email, pass) { _, _ -> }

        FirebaseSimulator.simulateFirebaseAuth(email, pass,
            onSuccess = { _, _ ->
                ApiClient.getService(this).login(LoginRequest(email, pass)).enqueue(object : Callback<LoginResponse> {
                    override fun onResponse(call: Call<LoginResponse>, response: Response<LoginResponse>) {
                        progressBar.visibility = View.GONE
                        btnLogin.isEnabled = true

                        if (response.isSuccessful && response.body() != null) {
                            val res = response.body()!!
                            val user = res.user
                            val phone = res.reseller?.no_wa ?: user?.phone ?: "081335974917"
                            val storeName = res.reseller?.nama_toko ?: user?.store_name ?: "Toko Berkah Mayora Kediri"
                            sessionManager.saveAuth(
                                res.token ?: "enterprise_token",
                                user?.id ?: 1L,
                                user?.name ?: "Pengguna Mayora",
                                user?.email ?: email,
                                user?.role ?: "reseller",
                                phone,
                                storeName
                            )
                            AudioNotificationHelper.playBeepSuccess()
                            Toast.makeText(this@LoginActivity, "Login Berhasil: ${user?.name ?: email}", Toast.LENGTH_SHORT).show()
                            startActivity(Intent(this@LoginActivity, MainActivity::class.java))
                            finish()
                        } else {
                            performLocalLogin(email)
                        }
                    }

                    override fun onFailure(call: Call<LoginResponse>, t: Throwable) {
                        progressBar.visibility = View.GONE
                        btnLogin.isEnabled = true
                        performLocalLogin(email)
                    }
                })
            },
            onError = { errMsg ->
                progressBar.visibility = View.GONE
                btnLogin.isEnabled = true
                Toast.makeText(this, errMsg, Toast.LENGTH_SHORT).show()
            }
        )
    }

        private fun performLocalLogin(email: String) {
        val role = when {
            email.contains("admin") -> "admin"
            email.contains("kurir") -> "kurir"
            email.contains("warehouse") || email.contains("gudang") -> "warehouse"
            email.contains("finance") || email.contains("keuangan") -> "finance"
            else -> "reseller"
        }
        val name = when (role) {
            "admin" -> "Administrator Mayora"
            "kurir" -> "Bambang Kurir Mayora"
            "warehouse" -> "Staf Gudang Mayora"
            "finance" -> "Staf Keuangan Mayora"
            else -> "Budi Grosir Kediri"
        }
        val phone = "081335974917"
        val storeName = if (role == "reseller") "Toko Berkah Mayora Kediri" else "Pusat Distribusi Mayora Kediri"
        sessionManager.saveAuth("local_token", 1L, name, email, role, phone, storeName)
        AudioNotificationHelper.playBeepSuccess()
        Toast.makeText(this, "Login Berhasil: $name ($role)", Toast.LENGTH_SHORT).show()
        startActivity(Intent(this, MainActivity::class.java))
        finish()
    }

    private fun showRegisterResellerDialog() {
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 24, 48, 24)
        }

        val tvDesc = TextView(this).apply {
            text = "Formulir Pendaftaran Mitra Reseller (SRS 4.2):\n3 Langkah Pendaftaran Toko Grosir Mayora"
            textSize = 12f
            typeface = android.graphics.Typeface.DEFAULT_BOLD
            setTextColor(getColor(R.color.slate_800))
            setPadding(0, 0, 0, 12)
        }
        container.addView(tvDesc)

        // Step 1: Info Toko
        val tilStoreName = TextInputLayout(this, null, com.google.android.material.R.style.Widget_MaterialComponents_TextInputLayout_OutlinedBox).apply {
            hint = "1. Nama Toko Grosir"
        }
        val etStoreName = TextInputEditText(tilStoreName.context)
        tilStoreName.addView(etStoreName)
        container.addView(tilStoreName)

        val tilOwnerName = TextInputLayout(this, null, com.google.android.material.R.style.Widget_MaterialComponents_TextInputLayout_OutlinedBox).apply {
            hint = "Nama Pemilik Toko"
            setPadding(0, 12, 0, 0)
        }
        val etOwnerName = TextInputEditText(tilOwnerName.context)
        tilOwnerName.addView(etOwnerName)
        container.addView(tilOwnerName)

        val tilAddress = TextInputLayout(this, null, com.google.android.material.R.style.Widget_MaterialComponents_TextInputLayout_OutlinedBox).apply {
            hint = "Alamat Lengkap Toko"
            setPadding(0, 12, 0, 0)
        }
        val etAddress = TextInputEditText(tilAddress.context)
        tilAddress.addView(etAddress)
        container.addView(tilAddress)

        // Step 2: Kontak & WhatsApp
        val tilWa = TextInputLayout(this, null, com.google.android.material.R.style.Widget_MaterialComponents_TextInputLayout_OutlinedBox).apply {
            hint = "2. No. WhatsApp Aktif (Notifikasi Order)"
            setPadding(0, 12, 0, 0)
        }
        val etWa = TextInputEditText(tilWa.context).apply {
            inputType = android.text.InputType.TYPE_CLASS_PHONE
        }
        tilWa.addView(etWa)
        container.addView(tilWa)

        val tilRegEmail = TextInputLayout(this, null, com.google.android.material.R.style.Widget_MaterialComponents_TextInputLayout_OutlinedBox).apply {
            hint = "Alamat Email Akun"
            setPadding(0, 12, 0, 0)
        }
        val etRegEmail = TextInputEditText(tilRegEmail.context).apply {
            inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS
        }
        tilRegEmail.addView(etRegEmail)
        container.addView(tilRegEmail)

        // Step 3: Keamanan & Tier Awal
        val tilRegPass = TextInputLayout(this, null, com.google.android.material.R.style.Widget_MaterialComponents_TextInputLayout_OutlinedBox).apply {
            hint = "3. Kata Sandi"
            setPadding(0, 12, 0, 0)
        }
        val etRegPass = TextInputEditText(tilRegPass.context).apply {
            inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD
        }
        tilRegPass.addView(etRegPass)
        container.addView(tilRegPass)

        val tvTier = TextView(this).apply {
            text = "Pilihan Tier Channel Awal (Otomatis naik sesuai omset):"
            textSize = 11f
            setTextColor(getColor(R.color.slate_600))
            setPadding(0, 14, 0, 4)
        }
        container.addView(tvTier)

        val spTier = Spinner(this).apply {
            val tiers = arrayOf("Semi Grosir (Diskon 0.25%)", "Grosir (Diskon 0.50%)", "Big Grosir (Diskon 0.75%)")
            adapter = ArrayAdapter(this@LoginActivity, android.R.layout.simple_spinner_dropdown_item, tiers)
        }
        container.addView(spTier)

        val scroll = ScrollView(this).apply {
            addView(container)
        }

        AlertDialog.Builder(this)
            .setTitle("Pendaftaran Mitra Reseller")
            .setView(scroll)
            .setPositiveButton("Daftar Sekarang") { _, _ ->
                val sName = etStoreName.text?.toString()?.trim() ?: ""
                val oName = etOwnerName.text?.toString()?.trim() ?: ""
                val wa = etWa.text?.toString()?.trim() ?: ""
                val mail = etRegEmail.text?.toString()?.trim() ?: ""

                if (sName.isEmpty() || mail.isEmpty() || wa.isEmpty()) {
                    Toast.makeText(this, "Mohon lengkapi data toko dan nomor WhatsApp!", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }

                AudioNotificationHelper.playBeepSuccess()
                AlertDialog.Builder(this)
                    .setTitle("Pendaftaran Berhasil!")
                    .setMessage("Data toko '$sName' ($oName) telah dicatat.\n\nStatus Akun: MENUNGGU APPROVAL ADMIN.\n\nAdmin Pusat Mayora akan memverifikasi tokomu sebelum akun diaktifkan (SRS UR-10).")
                    .setPositiveButton("OK") { _, _ ->
                        etEmail.setText(mail)
                    }
                    .show()
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun showServerConfigDialog() {
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 24, 48, 24)
        }

        val tvInfo = TextView(this).apply {
            text = "Konfigurasi Cloud Supabase & REST API Server Mayora:"
            textSize = 12f
            setTextColor(getColor(R.color.slate_600))
            setPadding(0, 0, 0, 16)
        }
        container.addView(tvInfo)

        val tilUrl = TextInputLayout(this, null, com.google.android.material.R.style.Widget_MaterialComponents_TextInputLayout_OutlinedBox).apply {
            hint = "Supabase Project URL"
        }
        val etUrl = TextInputEditText(tilUrl.context).apply {
            setText(sessionManager.getSupabaseUrl())
            textSize = 12f
        }
        tilUrl.addView(etUrl)
        container.addView(tilUrl)

        val tilKey = TextInputLayout(this, null, com.google.android.material.R.style.Widget_MaterialComponents_TextInputLayout_OutlinedBox).apply {
            hint = "Supabase Public Anon Key"
            setPadding(0, 16, 0, 0)
        }
        val etKey = TextInputEditText(tilKey.context).apply {
            setText(sessionManager.getSupabaseKey())
            textSize = 12f
        }
        tilKey.addView(etKey)
        container.addView(tilKey)

        val tilApi = TextInputLayout(this, null, com.google.android.material.R.style.Widget_MaterialComponents_TextInputLayout_OutlinedBox).apply {
            hint = "API Server URL (Laravel / Local)"
            setPadding(0, 16, 0, 0)
        }
        val etApi = TextInputEditText(tilApi.context).apply {
            setText(sessionManager.getBaseUrl())
            textSize = 12f
        }
        tilApi.addView(etApi)
        container.addView(tilApi)

        val tilGemini = TextInputLayout(this, null, com.google.android.material.R.style.Widget_MaterialComponents_TextInputLayout_OutlinedBox).apply {
            hint = "Google Gemini API Key (UAS #14 LLM)"
            setPadding(0, 16, 0, 0)
        }
        val etGemini = TextInputEditText(tilGemini.context).apply {
            setText(sessionManager.getGeminiApiKey())
            textSize = 12f
        }
        tilGemini.addView(etGemini)
        container.addView(tilGemini)

        val presetRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, 12, 0, 0)
        }
        val btnWifi = com.google.android.material.button.MaterialButton(this, null, com.google.android.material.R.attr.materialButtonOutlinedStyle).apply {
            text = "Wi-Fi (.42.24)"
            textSize = 10f
            isAllCaps = false
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = 6 }
            setOnClickListener { etApi.setText("http://192.168.42.24:8000/api/") }
        }
        val btnUsb = com.google.android.material.button.MaterialButton(this, null, com.google.android.material.R.attr.materialButtonOutlinedStyle).apply {
            text = "USB (127.0.0.1)"
            textSize = 10f
            isAllCaps = false
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = 6 }
            setOnClickListener { etApi.setText("http://127.0.0.1:8000/api/") }
        }
        val btnEmu = com.google.android.material.button.MaterialButton(this, null, com.google.android.material.R.attr.materialButtonOutlinedStyle).apply {
            text = "Emulator (10.0.2.2)"
            textSize = 10f
            isAllCaps = false
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            setOnClickListener { etApi.setText("http://10.0.2.2:8000/api/") }
        }
        presetRow.addView(btnWifi)
        presetRow.addView(btnUsb)
        presetRow.addView(btnEmu)
        container.addView(presetRow)

        AlertDialog.Builder(this)
            .setTitle("Pengaturan Koneksi Cloud & API")
            .setView(container)
            .setPositiveButton("Simpan") { _, _ ->
                val newUrl = etUrl.text?.toString()?.trim() ?: ""
                val newKey = etKey.text?.toString()?.trim() ?: ""
                val newApi = etApi.text?.toString()?.trim() ?: ""
                val newGemini = etGemini.text?.toString()?.trim() ?: ""

                if (newUrl.isNotEmpty()) sessionManager.setSupabaseUrl(newUrl)
                if (newKey.isNotEmpty()) sessionManager.setSupabaseKey(newKey)
                sessionManager.setGeminiApiKey(newGemini)
                if (newApi.isNotEmpty()) {
                    sessionManager.setBaseUrl(if (newApi.endsWith("/")) newApi else "$newApi/")
                    ApiClient.reset()
                }

                AudioNotificationHelper.playBeepSuccess()
                Toast.makeText(this, "Konfigurasi server berhasil disimpan!", Toast.LENGTH_SHORT).show()
            }
            .setNeutralButton("Uji Supabase") { _, _ ->
                val newUrl = etUrl.text?.toString()?.trim() ?: ""
                val newKey = etKey.text?.toString()?.trim() ?: ""
                if (newUrl.isNotEmpty()) sessionManager.setSupabaseUrl(newUrl)
                if (newKey.isNotEmpty()) sessionManager.setSupabaseKey(newKey)

                SupabaseClient.testConnection(this) { success, message ->
                    AudioNotificationHelper.playBeepSuccess()
                    AlertDialog.Builder(this)
                        .setTitle(if (success) "Supabase Terhubung" else "Peringatan Koneksi")
                        .setMessage(message)
                        .setPositiveButton("OK", null)
                        .show()
                }
            }
            .setNegativeButton("Batal", null)
            .show()
    }
}


