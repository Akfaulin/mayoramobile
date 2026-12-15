package com.example.mayoramobilelanjut.ui

import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import com.example.mayoramobilelanjut.R
import com.example.mayoramobilelanjut.model.Order
import com.example.mayoramobilelanjut.util.AudioNotificationHelper
import com.example.mayoramobilelanjut.util.SessionManager
import com.example.mayoramobilelanjut.util.WhatsAppHelper
import com.google.android.material.button.MaterialButton

class ProfileRubricFragment : Fragment() {

    private lateinit var sessionManager: SessionManager

    private lateinit var tvProfileName: TextView
    private lateinit var tvProfileEmail: TextView
    private lateinit var tvProfileRoleBadge: TextView

    private lateinit var tvProfileStoreName: TextView
    private lateinit var tvProfilePhone: TextView
    private lateinit var tvProfileTier: TextView
    private lateinit var tvProfileStatus: TextView
    private lateinit var tvProfileHub: TextView
    private lateinit var tvFonnteTarget: TextView
    private var cardGatewaySection: View? = null
    private var tvAccountSectionTitle: TextView? = null
    private var tvStoreLabel: TextView? = null
    private var tvTierLabel: TextView? = null

    private lateinit var btnTestWaInvoice: MaterialButton
    private lateinit var btnLogoutAccount: MaterialButton

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_profile_rubric, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        sessionManager = SessionManager(requireContext())

        tvProfileName = view.findViewById(R.id.tvProfileName)
        tvProfileEmail = view.findViewById(R.id.tvProfileEmail)
        tvProfileRoleBadge = view.findViewById(R.id.tvProfileRoleBadge)

        tvProfileStoreName = view.findViewById(R.id.tvProfileStoreName)
        tvProfilePhone = view.findViewById(R.id.tvProfilePhone)
        tvProfileTier = view.findViewById(R.id.tvProfileTier)
        tvProfileStatus = view.findViewById(R.id.tvProfileStatus)
        tvProfileHub = view.findViewById(R.id.tvProfileHub)
        tvFonnteTarget = view.findViewById(R.id.tvFonnteTarget)
        cardGatewaySection = view.findViewById(R.id.cardGatewaySection)
        tvAccountSectionTitle = view.findViewById(R.id.tvAccountSectionTitle)
        tvStoreLabel = view.findViewById(R.id.tvStoreLabel)
        tvTierLabel = view.findViewById(R.id.tvTierLabel)

        btnTestWaInvoice = view.findViewById(R.id.btnTestWaInvoice)
        btnLogoutAccount = view.findViewById(R.id.btnLogoutAccount)

        populateProfileData()
        setupListeners()
    }

    private fun populateProfileData() {
        val role = sessionManager.getUserRole().lowercase()
        val name = sessionManager.getUserName()
        val email = sessionManager.getUserEmail()
        var phone = sessionManager.getUserPhone()
        if (phone == "081234567890" || phone.isBlank()) {
            phone = "081335974917"
            sessionManager.setUserPhone(phone)
        }
        val storeName = sessionManager.getStoreName()

        tvProfileName.text = name
        tvProfileEmail.text = email
        tvProfilePhone.text = phone
        tvFonnteTarget.text = "Target: $phone (Nomor HP Reseller Aktif)"

        when (role) {
            "kurir", "courier" -> {
                cardGatewaySection?.visibility = View.GONE
                tvAccountSectionTitle?.text = "Informasi Akun & Armada Kurir"
                tvStoreLabel?.text = "Armada Box"
                tvTierLabel?.text = "Tugas Kurir"
                tvProfileRoleBadge.text = "KURIR ARMADA LOGISTIK"
                tvProfileStoreName.text = "Daihatsu Gran Max Box (AG 9421 PQR)"
                tvProfileTier.text = "Driver Pengantaran Lapangan"
                tvProfileStatus.text = "Aktif & Siap Kirim"
                tvProfileHub.text = "Hub Logistik Regional Kediri"
            }
            "warehouse", "gudang" -> {
                cardGatewaySection?.visibility = View.GONE
                tvAccountSectionTitle?.text = "Informasi Akun Operasional Gudang"
                tvStoreLabel?.text = "Unit Kerja"
                tvTierLabel?.text = "Hak Akses"
                tvProfileRoleBadge.text = "OPERASIONAL GUDANG"
                tvProfileStoreName.text = "Pusat Logistik Gudang Mayora"
                tvProfileTier.text = "Hak Akses Inventori & Packing"
                tvProfileStatus.text = "Aktif & Beroperasi"
                tvProfileHub.text = "Hub Logistik Regional Kediri"
            }
            "admin" -> {
                cardGatewaySection?.visibility = View.VISIBLE
                tvProfileRoleBadge.text = "EXECUTIVE ADMINISTRATOR"
                tvProfileStoreName.text = "Pusat Distribusi Nasional"
                tvProfileTier.text = "Hak Akses Super Admin"
                tvProfileStatus.text = "Aktif"
                tvProfileHub.text = "Kantor Pusat Distribusi Mayora"
            }
            "finance", "keuangan" -> {
                cardGatewaySection?.visibility = View.GONE
                tvAccountSectionTitle?.text = "Informasi Akun Finance & Kas"
                tvStoreLabel?.text = "Divisi"
                tvTierLabel?.text = "Otoritas"
                tvProfileRoleBadge.text = "FINANCE & KAS REGIONAL"
                tvProfileStoreName.text = "Divisi Pembukuan Keuangan"
                tvProfileTier.text = "Otoritas Kas & Invoice"
                tvProfileStatus.text = "Aktif"
                tvProfileHub.text = "Regional Finance Hub Kediri"
            }
            else -> { // reseller
                cardGatewaySection?.visibility = View.VISIBLE
                tvAccountSectionTitle?.text = "Informasi Akun & Kemitraan"
                tvStoreLabel?.text = "Nama Toko"
                tvTierLabel?.text = "Tier Kemitraan"
                tvProfileRoleBadge.text = "MITRA RESELLER RESMI"
                tvProfileStoreName.text = storeName
                tvProfileTier.text = "Grosir Resmi (Diskon Channel 0.50%)"
                tvProfileStatus.text = "Terverifikasi Aktif"
                tvProfileHub.text = "Hub Logistik Regional Kediri"
            }
        }
    }

    private fun setupListeners() {
        btnTestWaInvoice.setOnClickListener {
            AudioNotificationHelper.playBeepSuccess()
            Toast.makeText(requireContext(), "Mengirim pesan invoice via Fonnte API...", Toast.LENGTH_SHORT).show()

            val currentPhone = sessionManager.getUserPhone().ifBlank { "081335974917" }
            val dummyOrder = Order(
                id = 991,
                calculation_code = "CALC-2026-TEST",
                store_name = sessionManager.getStoreName(),
                recipient_name = sessionManager.getUserName(),
                recipient_phone = currentPhone,
                shipping_address = "Jl. Dhoho No. 45, Kota Kediri",
                total_qty = 15,
                package_weight = 7.5,
                total = 2450000.0,
                tracking_number = "MYR-BOX-77312"
            )

            WhatsAppHelper.sendInvoiceNotification(
                context = requireContext(),
                order = dummyOrder,
                targetPhone = currentPhone,
                onComplete = { success, msg ->
                    if (success) {
                        AudioNotificationHelper.playDoubleBeep()
                        AlertDialog.Builder(requireContext())
                            .setTitle("Invoice WhatsApp Terkirim!")
                            .setMessage("Pesan invoice resmi berhasil dikirim ke nomor WhatsApp reseller:\n$currentPhone (Fonnte Gateway)\n\nRespon:\n$msg")
                            .setPositiveButton("OK", null)
                            .show()
                    } else {
                        AlertDialog.Builder(requireContext())
                            .setTitle("Notifikasi WhatsApp Diproses")
                            .setMessage("Status antrean Fonnte: $msg\n\nJika ingin kirim langsung, Anda dapat membuka aplikasi WhatsApp di perangkat.")
                            .setPositiveButton("Buka WhatsApp Langsung") { _, _ ->
                                WhatsAppHelper.openWhatsAppDirect(requireContext(), currentPhone, WhatsAppHelper.buildInvoiceMessage(dummyOrder))
                            }
                            .setNegativeButton("Tutup", null)
                            .show()
                    }
                }
            )
        }

        btnLogoutAccount.setOnClickListener {
            AlertDialog.Builder(requireContext())
                .setTitle("Keluar Akun")
                .setMessage("Apakah Anda yakin ingin keluar dari akun sistem Mayora?")
                .setPositiveButton("Keluar") { _, _ ->
                    sessionManager.logout()
                    startActivity(Intent(requireContext(), LoginActivity::class.java))
                    activity?.finish()
                }
                .setNegativeButton("Batal", null)
                .show()
        }
    }
}
