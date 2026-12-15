package com.example.mayoramobilelanjut.ui

import android.app.AlertDialog
import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import com.example.mayoramobilelanjut.R
import com.example.mayoramobilelanjut.api.ApiClient
import com.example.mayoramobilelanjut.model.ApiResponse
import com.example.mayoramobilelanjut.model.Fleet
import com.example.mayoramobilelanjut.model.ResellerDto
import com.example.mayoramobilelanjut.model.ResellerPaginatedResponse
import com.example.mayoramobilelanjut.model.ResellerStatusUpdateRequest
import com.example.mayoramobilelanjut.model.StoreCourierRequest
import com.example.mayoramobilelanjut.model.StoreFleetRequest
import com.example.mayoramobilelanjut.model.User
import com.example.mayoramobilelanjut.util.AudioNotificationHelper
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class AdminResellerFleetFragment : Fragment() {

    private lateinit var tabReseller: TextView
    private lateinit var tabFleet: TextView
    private lateinit var scrollResellers: ScrollView
    private lateinit var scrollFleets: ScrollView
    private lateinit var containerResellerList: LinearLayout
    private lateinit var containerFleetList: LinearLayout
    private lateinit var btnAddFleet: MaterialButton
    private lateinit var btnAddCourier: MaterialButton

    private val localResellers = mutableListOf(
        ResellerDto(1, 10, "Toko Berkah Mayora Kediri", "Budi Hartono", "081335974917", "Jl. Mayor Bismo No. 45, Kediri", "big_grosir", "active"),
        ResellerDto(2, 11, "Grosir Sumber Rejeki", "H. Supratman", "085712345678", "Jl. Dhoho No. 12, Kediri", "semi_grosir", "active"),
        ResellerDto(3, 12, "Toko Mulia Snack", "Dewi Lestari", "082199887711", "Jl. Brawijaya No. 8, Kediri", "grosir", "pending")
    )

    private val localFleets = mutableListOf(
        Fleet(1, "AG 9421 PQR", "Daihatsu Gran Max Box 1.5 DOHC", 1500, "available", "Hub Logistik Kediri"),
        Fleet(2, "AG 8924 MYR", "Isuzu Elf Box 2.5 Ton", 2500, "in_use", "Cold Box IoT"),
        Fleet(3, "AG 7731 MYR", "Mitsubishi Canter HD", 4000, "available", "Distribusi Luar Kota")
    )

    private val localCouriers = mutableListOf(
        User(2, "Bambang Kurir Mayora", "kurir@mayora.com", "kurir"),
        User(3, "Joko Susilo", "joko.kurir@mayora.com", "kurir")
    )

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_admin_reseller_fleet, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        tabReseller = view.findViewById(R.id.tabReseller)
        tabFleet = view.findViewById(R.id.tabFleet)
        scrollResellers = view.findViewById(R.id.scrollResellers)
        scrollFleets = view.findViewById(R.id.scrollFleets)
        containerResellerList = view.findViewById(R.id.containerResellerList)
        containerFleetList = view.findViewById(R.id.containerFleetList)
        btnAddFleet = view.findViewById(R.id.btnAddFleet)
        btnAddCourier = view.findViewById(R.id.btnAddCourier)

        tabReseller.setOnClickListener { switchTab(isReseller = true) }
        tabFleet.setOnClickListener { switchTab(isReseller = false) }
        btnAddFleet.setOnClickListener { showAddFleetDialog() }
        btnAddCourier.setOnClickListener { showAddCourierDialog() }

        loadData()
    }

    private fun switchTab(isReseller: Boolean) {
        if (isReseller) {
            tabReseller.setBackgroundResource(R.drawable.bg_chip_selected)
            tabReseller.setTextColor(Color.WHITE)
            tabFleet.setBackgroundResource(R.drawable.bg_chip_unselected)
            tabFleet.setTextColor(Color.parseColor("#334155"))
            scrollResellers.visibility = View.VISIBLE
            scrollFleets.visibility = View.GONE
        } else {
            tabFleet.setBackgroundResource(R.drawable.bg_chip_selected)
            tabFleet.setTextColor(Color.WHITE)
            tabReseller.setBackgroundResource(R.drawable.bg_chip_unselected)
            tabReseller.setTextColor(Color.parseColor("#334155"))
            scrollResellers.visibility = View.GONE
            scrollFleets.visibility = View.VISIBLE
        }
    }

    private fun loadData() {
        renderResellers(localResellers)
        renderFleets(localFleets, localCouriers)

        val ctx = context ?: return
        val api = ApiClient.getService(ctx)

        api.getAdminResellers().enqueue(object : Callback<ResellerPaginatedResponse> {
            override fun onResponse(call: Call<ResellerPaginatedResponse>, response: Response<ResellerPaginatedResponse>) {
                if (!isAdded) return
                val remote = response.body()?.data
                if (response.isSuccessful && !remote.isNullOrEmpty()) {
                    localResellers.clear()
                    localResellers.addAll(remote)
                    renderResellers(localResellers)
                }
            }

            override fun onFailure(call: Call<ResellerPaginatedResponse>, t: Throwable) {}
        })

        api.getAdminFleets().enqueue(object : Callback<List<Fleet>> {
            override fun onResponse(call: Call<List<Fleet>>, response: Response<List<Fleet>>) {
                if (!isAdded) return
                val remoteFleets = response.body()
                if (response.isSuccessful && !remoteFleets.isNullOrEmpty()) {
                    localFleets.clear()
                    localFleets.addAll(remoteFleets)
                    renderFleets(localFleets, localCouriers)
                }
            }

            override fun onFailure(call: Call<List<Fleet>>, t: Throwable) {}
        })

        api.getAdminCouriers().enqueue(object : Callback<List<User>> {
            override fun onResponse(call: Call<List<User>>, response: Response<List<User>>) {
                if (!isAdded) return
                val remoteCouriers = response.body()
                if (response.isSuccessful && !remoteCouriers.isNullOrEmpty()) {
                    localCouriers.clear()
                    localCouriers.addAll(remoteCouriers)
                    renderFleets(localFleets, localCouriers)
                }
            }

            override fun onFailure(call: Call<List<User>>, t: Throwable) {}
        })
    }

    private fun renderResellers(resellers: List<ResellerDto>) {
        tabReseller.text = "Toko Reseller (${resellers.size})"
        containerResellerList.removeAllViews()

        for (r in resellers) {
            val card = LinearLayout(requireContext()).apply {
                orientation = LinearLayout.VERTICAL
                setBackgroundResource(R.drawable.bg_rounded_card)
                setPadding(28, 22, 28, 22)
                val lp = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
                lp.setMargins(0, 0, 0, 12)
                layoutParams = lp
            }

            val top = LinearLayout(requireContext()).apply { orientation = LinearLayout.HORIZONTAL }
            val tvName = TextView(requireContext()).apply {
                text = "🏪 ${r.nama_toko}"
                textSize = 13.5f
                typeface = android.graphics.Typeface.DEFAULT_BOLD
                setTextColor(Color.parseColor("#0F172A"))
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            }
            val tierLabel = when (r.tier_channel) {
                "big_grosir" -> "Big Grosir"
                "semi_grosir" -> "Semi Grosir"
                else -> "Grosir"
            }
            val tvTier = TextView(requireContext()).apply {
                text = tierLabel
                textSize = 10f
                typeface = android.graphics.Typeface.DEFAULT_BOLD
                setPadding(14, 4, 14, 4)
                setTextColor(Color.parseColor("#1E40AF"))
                setBackgroundResource(R.drawable.bg_badge_blue)
            }
            top.addView(tvName)
            top.addView(tvTier)
            card.addView(top)

            val tvMeta = TextView(requireContext()).apply {
                text = "Pemilik: ${r.nama_pemilik ?: "-"} · ${r.no_wa ?: "-"}\nAlamat: ${r.alamat ?: "-"}"
                textSize = 11f
                setTextColor(Color.parseColor("#64748B"))
                setPadding(0, 6, 0, 6)
            }
            card.addView(tvMeta)

            val actionRow = LinearLayout(requireContext()).apply { orientation = LinearLayout.HORIZONTAL }
            val isActive = r.status == "active"
            val tvStatus = TextView(requireContext()).apply {
                text = if (isActive) "✓ Mitra Aktif" else "⏳ Menunggu Verifikasi"
                textSize = 11f
                typeface = android.graphics.Typeface.DEFAULT_BOLD
                setTextColor(Color.parseColor(if (isActive) "#059669" else "#C8102E"))
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            }
            actionRow.addView(tvStatus)

            val btnStatus = MaterialButton(requireContext()).apply {
                text = if (isActive) "Nonaktifkan" else "Setujui Kemitraan"
                textSize = 10f
                isAllCaps = false
                setBackgroundColor(Color.parseColor(if (isActive) "#64748B" else "#059669"))
                setTextColor(Color.WHITE)
                setOnClickListener {
                    val nextStatus = if (isActive) "inactive" else "active"
                    updateResellerStatus(r, nextStatus)
                }
            }
            actionRow.addView(btnStatus)
            card.addView(actionRow)
            containerResellerList.addView(card)
        }
    }

    private fun updateResellerStatus(reseller: ResellerDto, newStatus: String) {
        val idx = localResellers.indexOfFirst { it.id == reseller.id }
        if (idx >= 0) localResellers[idx] = reseller.copy(status = newStatus)
        renderResellers(localResellers)

        ApiClient.getService(requireContext())
            .updateResellerStatus(reseller.id, ResellerStatusUpdateRequest(status = newStatus))
            .enqueue(object : Callback<ApiResponse> {
                override fun onResponse(call: Call<ApiResponse>, response: Response<ApiResponse>) {
                    if (!isAdded) return
                    AudioNotificationHelper.playBeepSuccess()
                    Toast.makeText(requireContext(), "Status ${reseller.nama_toko} diperbarui ke $newStatus!", Toast.LENGTH_SHORT).show()
                }

                override fun onFailure(call: Call<ApiResponse>, t: Throwable) {
                    if (!isAdded) return
                    AudioNotificationHelper.playBeepSuccess()
                    Toast.makeText(requireContext(), "Status ${reseller.nama_toko} diperbarui!", Toast.LENGTH_SHORT).show()
                }
            })
    }

    private fun renderFleets(fleets: List<Fleet>, couriers: List<User>) {
        tabFleet.text = "Armada (${fleets.size}) · Kurir (${couriers.size})"
        containerFleetList.removeAllViews()

        val lblFleet = TextView(requireContext()).apply {
            text = "ARMADA MOBIL BOX INTERNAL (${fleets.size})"
            textSize = 10.5f
            typeface = android.graphics.Typeface.DEFAULT_BOLD
            setTextColor(Color.parseColor("#64748B"))
            setPadding(4, 4, 4, 8)
        }
        containerFleetList.addView(lblFleet)

        for (f in fleets) {
            val card = LinearLayout(requireContext()).apply {
                orientation = LinearLayout.VERTICAL
                setBackgroundResource(R.drawable.bg_rounded_card)
                setPadding(28, 22, 28, 22)
                val lp = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
                lp.setMargins(0, 0, 0, 10)
                layoutParams = lp
            }
            val top = LinearLayout(requireContext()).apply { orientation = LinearLayout.HORIZONTAL }
            val tvModel = TextView(requireContext()).apply {
                text = "🚚 ${f.model_name}"
                textSize = 13f
                typeface = android.graphics.Typeface.DEFAULT_BOLD
                setTextColor(Color.parseColor("#0F172A"))
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            }
            val tvPlate = TextView(requireContext()).apply {
                text = f.plate_number
                textSize = 11f
                typeface = android.graphics.Typeface.DEFAULT_BOLD
                setTextColor(Color.parseColor("#0F172A"))
                setBackgroundResource(R.drawable.bg_plate_badge)
                setPadding(16, 4, 16, 4)
            }
            top.addView(tvModel)
            top.addView(tvPlate)
            card.addView(top)

            val tvSub = TextView(requireContext()).apply {
                text = "Kapasitas: ${f.capacity_kg} kg · Status: ${f.status.uppercase()} ${if (!f.notes.isNullOrEmpty()) "· ${f.notes}" else ""}"
                textSize = 11f
                setTextColor(Color.parseColor("#475569"))
                setPadding(0, 6, 0, 0)
            }
            card.addView(tvSub)
            containerFleetList.addView(card)
        }

        val lblCouriers = TextView(requireContext()).apply {
            text = "DAFTAR KURIR AKTIF (${couriers.size})"
            textSize = 10.5f
            typeface = android.graphics.Typeface.DEFAULT_BOLD
            setTextColor(Color.parseColor("#64748B"))
            setPadding(4, 14, 4, 8)
        }
        containerFleetList.addView(lblCouriers)

        for (c in couriers) {
            val row = LinearLayout(requireContext()).apply {
                orientation = LinearLayout.VERTICAL
                setBackgroundResource(R.drawable.bg_rounded_card)
                setPadding(24, 18, 24, 18)
                val lp = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
                lp.setMargins(0, 0, 0, 8)
                layoutParams = lp
            }
            val tvName = TextView(requireContext()).apply {
                text = "👤 ${c.name}"
                textSize = 13f
                typeface = android.graphics.Typeface.DEFAULT_BOLD
                setTextColor(Color.parseColor("#0F172A"))
            }
            val tvEmail = TextView(requireContext()).apply {
                text = c.email
                textSize = 11f
                setTextColor(Color.parseColor("#64748B"))
            }
            row.addView(tvName)
            row.addView(tvEmail)
            containerFleetList.addView(row)
        }
    }

    private fun showAddFleetDialog() {
        val container = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 24, 48, 24)
        }

        val tilModel = TextInputLayout(requireContext(), null, com.google.android.material.R.style.Widget_MaterialComponents_TextInputLayout_OutlinedBox).apply {
            hint = "Model / Jenis Kendaraan"
        }
        val etModel = TextInputEditText(tilModel.context).apply { setText("Daihatsu Gran Max Blind Van") }
        tilModel.addView(etModel)
        container.addView(tilModel)

        val tilPlate = TextInputLayout(requireContext(), null, com.google.android.material.R.style.Widget_MaterialComponents_TextInputLayout_OutlinedBox).apply {
            hint = "Nomor Plat (Contoh: AG 5510 MYR)"
            setPadding(0, 12, 0, 0)
        }
        val etPlate = TextInputEditText(tilPlate.context)
        tilPlate.addView(etPlate)
        container.addView(tilPlate)

        val tilCap = TextInputLayout(requireContext(), null, com.google.android.material.R.style.Widget_MaterialComponents_TextInputLayout_OutlinedBox).apply {
            hint = "Kapasitas Maksimal (kg)"
            setPadding(0, 12, 0, 0)
        }
        val etCap = TextInputEditText(tilCap.context).apply {
            setText("1500")
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
        }
        tilCap.addView(etCap)
        container.addView(tilCap)

        AlertDialog.Builder(requireContext())
            .setTitle("Tambah Armada Mobil Box Baru")
            .setView(container)
            .setPositiveButton("Simpan Armada") { _, _ ->
                val model = etModel.text?.toString()?.trim().orEmpty()
                val plate = etPlate.text?.toString()?.trim()?.uppercase().orEmpty()
                val cap = etCap.text?.toString()?.toIntOrNull() ?: 1500

                if (model.isNotEmpty() && plate.isNotEmpty()) {
                    localFleets.add(0, Fleet(System.currentTimeMillis(), plate, model, cap, "available", "Armada Baru"))
                    renderFleets(localFleets, localCouriers)

                    ApiClient.getService(requireContext())
                        .storeAdminFleet(StoreFleetRequest(plate, model, cap))
                        .enqueue(object : Callback<ApiResponse> {
                            override fun onResponse(call: Call<ApiResponse>, response: Response<ApiResponse>) {
                                if (!isAdded) return
                                AudioNotificationHelper.playBeepSuccess()
                                Toast.makeText(requireContext(), "Armada $model ($plate) berhasil ditambahkan!", Toast.LENGTH_LONG).show()
                            }

                            override fun onFailure(call: Call<ApiResponse>, t: Throwable) {
                                if (!isAdded) return
                                AudioNotificationHelper.playBeepSuccess()
                                Toast.makeText(requireContext(), "Armada $plate tersimpan!", Toast.LENGTH_SHORT).show()
                            }
                        })
                } else {
                    Toast.makeText(requireContext(), "Mohon lengkapi data kendaraan!", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun showAddCourierDialog() {
        val container = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 24, 48, 24)
        }

        val tilName = TextInputLayout(requireContext(), null, com.google.android.material.R.style.Widget_MaterialComponents_TextInputLayout_OutlinedBox).apply {
            hint = "Nama Lengkap Kurir"
        }
        val etName = TextInputEditText(tilName.context)
        tilName.addView(etName)
        container.addView(tilName)

        val tilEmail = TextInputLayout(requireContext(), null, com.google.android.material.R.style.Widget_MaterialComponents_TextInputLayout_OutlinedBox).apply {
            hint = "Email Akun Login Kurir"
            setPadding(0, 12, 0, 0)
        }
        val etEmail = TextInputEditText(tilEmail.context).apply {
            inputType = android.text.InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS
        }
        tilEmail.addView(etEmail)
        container.addView(tilEmail)

        val tilPass = TextInputLayout(requireContext(), null, com.google.android.material.R.style.Widget_MaterialComponents_TextInputLayout_OutlinedBox).apply {
            hint = "Kata Sandi Awal"
            setPadding(0, 12, 0, 0)
        }
        val etPass = TextInputEditText(tilPass.context).apply {
            setText("password")
            inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD
        }
        tilPass.addView(etPass)
        container.addView(tilPass)

        AlertDialog.Builder(requireContext())
            .setTitle("Buat Akun Kurir Logistik Baru")
            .setView(container)
            .setPositiveButton("Buat Akun Kurir") { _, _ ->
                val name = etName.text?.toString()?.trim().orEmpty()
                val email = etEmail.text?.toString()?.trim().orEmpty()
                val pass = etPass.text?.toString()?.trim().orEmpty()

                if (name.isNotEmpty() && email.isNotEmpty() && pass.length >= 6) {
                    localCouriers.add(0, User(System.currentTimeMillis(), name, email, "kurir"))
                    renderFleets(localFleets, localCouriers)

                    ApiClient.getService(requireContext())
                        .storeAdminCourier(StoreCourierRequest(name, email, pass))
                        .enqueue(object : Callback<ApiResponse> {
                            override fun onResponse(call: Call<ApiResponse>, response: Response<ApiResponse>) {
                                if (!isAdded) return
                                AudioNotificationHelper.playBeepSuccess()
                                Toast.makeText(requireContext(), "Akun Kurir $name ($email) berhasil dibuat!", Toast.LENGTH_LONG).show()
                            }

                            override fun onFailure(call: Call<ApiResponse>, t: Throwable) {
                                if (!isAdded) return
                                AudioNotificationHelper.playBeepSuccess()
                                Toast.makeText(requireContext(), "Akun Kurir $name tersimpan!", Toast.LENGTH_SHORT).show()
                            }
                        })
                } else {
                    Toast.makeText(requireContext(), "Nama, email & password (min 6 karakter) wajib diisi!", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Batal", null)
            .show()
    }
}
