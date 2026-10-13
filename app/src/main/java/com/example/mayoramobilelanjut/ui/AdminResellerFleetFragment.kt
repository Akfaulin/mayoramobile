package com.example.mayoramobilelanjut.ui

import android.app.AlertDialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.fragment.app.Fragment
import com.example.mayoramobilelanjut.R
import com.example.mayoramobilelanjut.util.AudioNotificationHelper
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText

class AdminResellerFleetFragment : Fragment() {

    private lateinit var tabReseller: TextView
    private lateinit var tabFleet: TextView
    private lateinit var scrollResellers: ScrollView
    private lateinit var scrollFleets: ScrollView
    private lateinit var btnApproveReseller: MaterialButton
    private lateinit var btnAddFleet: MaterialButton
    private lateinit var btnAddCourier: MaterialButton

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
        btnApproveReseller = view.findViewById(R.id.btnApproveReseller)
        btnAddFleet = view.findViewById(R.id.btnAddFleet)
        btnAddCourier = view.findViewById(R.id.btnAddCourier)

        setupTabs()
        setupListeners()
    }

    private fun setupTabs() {
        tabReseller.setOnClickListener {
            tabReseller.setBackgroundResource(R.drawable.bg_chip_selected)
            tabReseller.setTextColor(resources.getColor(R.color.white, null))
            tabFleet.setBackgroundResource(R.drawable.bg_chip_unselected)
            tabFleet.setTextColor(resources.getColor(R.color.slate_700, null))

            scrollResellers.visibility = View.VISIBLE
            scrollFleets.visibility = View.GONE
        }

        tabFleet.setOnClickListener {
            tabFleet.setBackgroundResource(R.drawable.bg_chip_selected)
            tabFleet.setTextColor(resources.getColor(R.color.white, null))
            tabReseller.setBackgroundResource(R.drawable.bg_chip_unselected)
            tabReseller.setTextColor(resources.getColor(R.color.slate_700, null))

            scrollResellers.visibility = View.GONE
            scrollFleets.visibility = View.VISIBLE
        }
    }

    private fun setupListeners() {
        btnApproveReseller.setOnClickListener {
            btnApproveReseller.text = "Mitra Aktif Disetujui"
            btnApproveReseller.isEnabled = false
            btnApproveReseller.setBackgroundColor(resources.getColor(R.color.slate_400, null))
            AudioNotificationHelper.playBeepSuccess()
            AlertDialog.Builder(requireContext())
                .setTitle("Persetujuan Reseller Berhasil")
                .setMessage("Toko Mulia Snack (Dewi Lestari) berhasil disetujui.\n\nTier Channel ditentukan OTOMATIS oleh sistem berdasarkan akumulasi omset pesanan lunas (SRS UR-10). Status kini AKTIF dan dapat berbelanja produk Mayora.")
                .setPositiveButton("OK", null)
                .show()
        }

        btnAddFleet.setOnClickListener {
            showAddFleetDialog()
        }

        btnAddCourier.setOnClickListener {
            showAddCourierDialog()
        }
    }

    private fun showAddFleetDialog() {
        val container = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 24, 48, 24)
        }

        val tilPlate = com.google.android.material.textfield.TextInputLayout(requireContext(), null, com.google.android.material.R.style.Widget_MaterialComponents_TextInputLayout_OutlinedBox).apply {
            hint = "Plat Nomor Kendaraan (cth: AG 8899 MYR)"
        }
        val etPlate = TextInputEditText(tilPlate.context)
        tilPlate.addView(etPlate)
        container.addView(tilPlate)

        val tilModel = com.google.android.material.textfield.TextInputLayout(requireContext(), null, com.google.android.material.R.style.Widget_MaterialComponents_TextInputLayout_OutlinedBox).apply {
            hint = "Jenis / Model Mobil Box"
            setPadding(0, 12, 0, 0)
        }
        val etModel = TextInputEditText(tilModel.context).apply {
            setText("Isuzu Traga Box Pendingin 1.8T")
        }
        tilModel.addView(etModel)
        container.addView(tilModel)

        val tilCap = com.google.android.material.textfield.TextInputLayout(requireContext(), null, com.google.android.material.R.style.Widget_MaterialComponents_TextInputLayout_OutlinedBox).apply {
            hint = "Kapasitas Muatan (kg)"
            setPadding(0, 12, 0, 0)
        }
        val etCap = TextInputEditText(tilCap.context).apply {
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
            setText("1800")
        }
        tilCap.addView(etCap)
        container.addView(tilCap)

        val tilNotes = com.google.android.material.textfield.TextInputLayout(requireContext(), null, com.google.android.material.R.style.Widget_MaterialComponents_TextInputLayout_OutlinedBox).apply {
            hint = "Catatan Wilayah / Rute Penugasan"
            setPadding(0, 12, 0, 0)
        }
        val etNotes = TextInputEditText(tilNotes.context).apply {
            setText("Kediri Kota & Sekitarnya")
        }
        tilNotes.addView(etNotes)
        container.addView(tilNotes)

        AlertDialog.Builder(requireContext())
            .setTitle("Tambah Armada Mobil Box (SRS UR-08b)")
            .setView(container)
            .setPositiveButton("Tambah Armada") { _, _ ->
                val plate = etPlate.text?.toString()?.trim() ?: ""
                if (plate.isNotEmpty()) {
                    AudioNotificationHelper.playBeepSuccess()
                    Toast.makeText(requireContext(), "Armada mobil box '$plate' berhasil ditambahkan ke daftar operasional!", Toast.LENGTH_LONG).show()
                } else {
                    Toast.makeText(requireContext(), "Plat nomor wajib diisi!", Toast.LENGTH_SHORT).show()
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

        val tilName = com.google.android.material.textfield.TextInputLayout(requireContext(), null, com.google.android.material.R.style.Widget_MaterialComponents_TextInputLayout_OutlinedBox).apply {
            hint = "Nama Lengkap Petugas Kurir"
        }
        val etName = TextInputEditText(tilName.context)
        tilName.addView(etName)
        container.addView(tilName)

        val tilEmail = com.google.android.material.textfield.TextInputLayout(requireContext(), null, com.google.android.material.R.style.Widget_MaterialComponents_TextInputLayout_OutlinedBox).apply {
            hint = "Email Login Akun Kurir"
            setPadding(0, 12, 0, 0)
        }
        val etEmail = TextInputEditText(tilEmail.context).apply {
            inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS
        }
        tilEmail.addView(etEmail)
        container.addView(tilEmail)

        val tilPass = com.google.android.material.textfield.TextInputLayout(requireContext(), null, com.google.android.material.R.style.Widget_MaterialComponents_TextInputLayout_OutlinedBox).apply {
            hint = "Kata Sandi Akun"
            setPadding(0, 12, 0, 0)
        }
        val etPass = TextInputEditText(tilPass.context).apply {
            inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD
        }
        tilPass.addView(etPass)
        container.addView(tilPass)

        AlertDialog.Builder(requireContext())
            .setTitle("Tambah Petugas Kurir (SRS UR-08b)")
            .setView(container)
            .setPositiveButton("Buat Akun Kurir") { _, _ ->
                val name = etName.text?.toString()?.trim() ?: ""
                val email = etEmail.text?.toString()?.trim() ?: ""
                if (name.isNotEmpty() && email.isNotEmpty()) {
                    AudioNotificationHelper.playBeepSuccess()
                    Toast.makeText(requireContext(), "Akun kurir '$name' ($email) berhasil dibuat untuk login aplikasi mobile!", Toast.LENGTH_LONG).show()
                } else {
                    Toast.makeText(requireContext(), "Nama dan email wajib diisi!", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Batal", null)
            .show()
    }
}
