package com.example.mayoramobilelanjut.ui

import android.app.AlertDialog
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.mayoramobilelanjut.R
import com.example.mayoramobilelanjut.adapter.CartAdapter
import com.example.mayoramobilelanjut.adapter.ProductAdapter
import com.example.mayoramobilelanjut.api.ApiClient
import com.example.mayoramobilelanjut.database.MayoraRepository
import com.example.mayoramobilelanjut.database.MayoraSqliteHelper
import kotlinx.coroutines.launch
import com.example.mayoramobilelanjut.model.CalculationItemInput
import com.example.mayoramobilelanjut.model.CalculationStoreRequest
import com.example.mayoramobilelanjut.model.CartItem
import com.example.mayoramobilelanjut.model.Order
import com.example.mayoramobilelanjut.model.OrderItem
import com.example.mayoramobilelanjut.model.PaymentActionResponse
import com.example.mayoramobilelanjut.model.ApiResponse
import com.example.mayoramobilelanjut.model.Product
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import com.example.mayoramobilelanjut.supabase.SupabaseClient
import com.example.mayoramobilelanjut.util.AudioNotificationHelper
import com.example.mayoramobilelanjut.util.FirebaseSimulator
import com.example.mayoramobilelanjut.util.FormatUtils
import com.example.mayoramobilelanjut.util.MidtransHelper
import com.example.mayoramobilelanjut.util.SessionManager
import com.example.mayoramobilelanjut.util.WhatsAppHelper
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText

class CatalogFragment : Fragment() {

    private lateinit var dbHelper: MayoraSqliteHelper
    private lateinit var repository: MayoraRepository
    private lateinit var sessionManager: SessionManager

    private lateinit var tvTierBadge: TextView
    private lateinit var tvTierThresholdInfo: TextView
    private lateinit var tvTierDiscountRate: TextView
    private lateinit var cbTerms: CheckBox
    private lateinit var actvProductSearch: AutoCompleteTextView
    private lateinit var spCategory: Spinner

    private lateinit var tvCalcSubtotal: TextView
    private lateinit var tvCalcTierLabel: TextView
    private lateinit var tvCalcTierDiscount: TextView
    private lateinit var tvCalcChannelLabel: TextView
    private lateinit var tvCalcChannelDiscount: TextView
    private lateinit var tvCalcTotalNetto: TextView
    private lateinit var btnViewCart: MaterialButton
    private lateinit var rvProducts: RecyclerView

    private lateinit var productAdapter: ProductAdapter
    private var allProducts = listOf<Product>()
    private var currentFilteredProducts = listOf<Product>()
    private val cartList = mutableListOf<CartItem>()

    private var currentChannelPercent = 0.50
    private var currentTierPercent = 0.0

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_catalog, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        dbHelper = MayoraSqliteHelper(requireContext())
        repository = MayoraRepository(requireContext())
        sessionManager = SessionManager(requireContext())

        tvTierBadge = view.findViewById(R.id.tvTierBadge)
        tvTierThresholdInfo = view.findViewById(R.id.tvTierThresholdInfo)
        tvTierDiscountRate = view.findViewById(R.id.tvTierDiscountRate)
        cbTerms = view.findViewById(R.id.cbTerms)
        actvProductSearch = view.findViewById(R.id.actvProductSearch)
        spCategory = view.findViewById(R.id.spCategory)

        tvCalcSubtotal = view.findViewById(R.id.tvCalcSubtotal)
        tvCalcTierLabel = view.findViewById(R.id.tvCalcTierLabel)
        tvCalcTierDiscount = view.findViewById(R.id.tvCalcTierDiscount)
        tvCalcChannelLabel = view.findViewById(R.id.tvCalcChannelLabel)
        tvCalcChannelDiscount = view.findViewById(R.id.tvCalcChannelDiscount)
        tvCalcTotalNetto = view.findViewById(R.id.tvCalcTotalNetto)
        btnViewCart = view.findViewById(R.id.btnViewCart)
        rvProducts = view.findViewById(R.id.rvProducts)

        setupRecyclerView()
        setupCategorySpinner()
        setupAutoCompleteSearch()
        loadProducts()

        cbTerms.setOnCheckedChangeListener { _, _ ->
            updateCalculator()
        }

        val isAdmin = sessionManager.getUserRole().equals("admin", ignoreCase = true)
        if (isAdmin) {
            btnViewCart.text = "+ Tambah Produk Baru"
            btnViewCart.setOnClickListener {
                showEditProductDialog(null)
            }
        } else {
            btnViewCart.setOnClickListener {
                showCartDialog()
            }
        }

        updateCalculator()
    }

    private fun setupRecyclerView() {
        rvProducts.layoutManager = LinearLayoutManager(requireContext())
        productAdapter = ProductAdapter(requireContext()) { product, quantity ->
            addToCart(product, quantity)
        }
        val isAdmin = sessionManager.getUserRole().equals("admin", ignoreCase = true)
        productAdapter.isAdmin = isAdmin
        if (isAdmin) {
            productAdapter.onEditProductListener = { product ->
                showEditProductDialog(product)
            }
            productAdapter.onDeleteProductListener = { product ->
                confirmDeleteProduct(product)
            }
        }
        rvProducts.adapter = productAdapter
    }

    private fun setupCategorySpinner() {
        val categories = arrayOf(
            "Semua Kategori",
            "COFFEE",
            "CEREAL",
            "INSTANT FOOD",
            "HOMECARE",
            "Biskuit",
            "Biskuit Premium",
            "Permen",
            "Wafer & Cokelat",
            "Kopi & Minuman",
            "Minuman Nutrisi",
            "Pasta Cokelat"
        )
        val adapter = object : ArrayAdapter<String>(
            requireContext(),
            R.layout.item_spinner_category_selected,
            categories
        ) {
            override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
                val v = super.getView(position, convertView, parent) as TextView
                v.text = getItem(position)
                return v
            }

            override fun getDropDownView(position: Int, convertView: View?, parent: ViewGroup): View {
                val view = convertView ?: LayoutInflater.from(context).inflate(R.layout.item_spinner_category_dropdown, parent, false)
                val tv = view.findViewById<TextView>(R.id.tvSpinnerDropdown)
                val cat = getItem(position) ?: ""
                tv.text = cat
                if (position == spCategory.selectedItemPosition) {
                    tv.setTextColor(resources.getColor(R.color.primary_red, null))
                    tv.setTypeface(null, android.graphics.Typeface.BOLD)
                } else {
                    tv.setTextColor(resources.getColor(R.color.slate_800, null))
                    tv.setTypeface(null, android.graphics.Typeface.NORMAL)
                }
                return view
            }
        }
        spCategory.adapter = adapter

        spCategory.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                filterProducts()
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }
    }

    private fun setupAutoCompleteSearch() {
        actvProductSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                filterProducts()
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        actvProductSearch.setOnItemClickListener { parent, _, position, _ ->
            val selectedName = parent.getItemAtPosition(position) as? String ?: ""
            actvProductSearch.setText(selectedName)
            actvProductSearch.setSelection(selectedName.length)
            filterProducts()
            val imm = requireContext().getSystemService(android.content.Context.INPUT_METHOD_SERVICE) as? android.view.inputmethod.InputMethodManager
            imm?.hideSoftInputFromWindow(actvProductSearch.windowToken, 0)
            actvProductSearch.clearFocus()
        }
    }

    private fun updateAutoCompleteAdapter(context: android.content.Context) {
        val productNames = allProducts.map { it.name }.distinct()
        val autoAdapter = object : ArrayAdapter<String>(
            context,
            R.layout.item_autocomplete_product,
            R.id.tvAutocompleteText,
            productNames
        ) {
            override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
                val v = super.getView(position, convertView, parent)
                val tv = v.findViewById<TextView>(R.id.tvAutocompleteText)
                tv.text = getItem(position)
                return v
            }
        }
        actvProductSearch.setAdapter(autoAdapter)
    }

    private fun loadProducts() {
        val ctx = context ?: return
        if (!isAdded) return
        ApiClient.getService(ctx).getProducts().enqueue(object : Callback<List<Product>> {
            override fun onResponse(call: Call<List<Product>>, response: Response<List<Product>>) {
                if (!isAdded) return
                val apiProducts = response.body()
                if (response.isSuccessful && !apiProducts.isNullOrEmpty()) {
                    allProducts = apiProducts
                    updateAutoCompleteAdapter(ctx)
                    filterProducts()
                } else {
                    loadFromSupabaseOrLocalProducts()
                }
            }

            override fun onFailure(call: Call<List<Product>>, t: Throwable) {
                if (!isAdded) return
                loadFromSupabaseOrLocalProducts()
            }
        })
    }

    private fun loadFromSupabaseOrLocalProducts() {
        val ctx = context ?: return
        if (!isAdded) return
        SupabaseClient.fetchProducts(ctx,
            onSuccess = { supabaseProducts ->
                if (!isAdded) return@fetchProducts
                val safeContext = context ?: return@fetchProducts
                if (supabaseProducts.isNotEmpty()) {
                    allProducts = supabaseProducts
                    updateAutoCompleteAdapter(safeContext)
                    filterProducts()
                } else {
                    loadFallbackLocalProducts()
                }
            },
            onError = {
                if (!isAdded) return@fetchProducts
                loadFallbackLocalProducts()
            }
        )
    }

    private fun loadFallbackLocalProducts() {
        if (!isAdded) return
        val safeContext = context ?: return
        viewLifecycleOwner.lifecycleScope.launch {
            allProducts = repository.getAllProducts()
            if (isAdded) {
                updateAutoCompleteAdapter(safeContext)
                filterProducts()
            }
        }
    }

    private fun filterProducts() {
        val query = actvProductSearch.text.toString().trim().lowercase()
        val selectedCategory = spCategory.selectedItem?.toString() ?: "Semua Kategori"

        currentFilteredProducts = allProducts.filter { product ->
            val matchQuery = query.isEmpty() ||
                    product.name.lowercase().contains(query) ||
                    product.sku.lowercase().contains(query)
            val matchCategory = selectedCategory == "Semua Kategori" ||
                    product.category.contains(selectedCategory, ignoreCase = true)
            matchQuery && matchCategory
        }

        productAdapter.setProducts(currentFilteredProducts)
    }

    private fun addToCart(product: Product, quantity: Int) {
        val existing = cartList.find { it.product.id == product.id }
        if (existing != null) {
            existing.quantity += quantity
        } else {
            cartList.add(CartItem(product, quantity))
        }

        AudioNotificationHelper.playBeepSuccess()
        Toast.makeText(requireContext(), product.name + " (" + quantity + " ctn) ditambahkan ke keranjang!", Toast.LENGTH_SHORT).show()
        updateCartButton()
        updateCalculator()
    }

    private fun updateCartButton() {
        val isAdmin = sessionManager.getUserRole().equals("admin", ignoreCase = true)
        if (isAdmin) {
            btnViewCart.text = "+ Tambah Produk Baru"
        } else {
            btnViewCart.text = "Keranjang Belanja"
        }
    }

    private fun updateCalculator() {
        val subtotal = cartList.sumOf { it.subtotal }
        tvCalcSubtotal.text = FormatUtils.formatRupiah(subtotal)

        val applyTerms = cbTerms.isChecked

        val tierName: String
        val channelPct: Double
        val tierPct: Double
        val thresholdText: String

        if (subtotal >= 16000000.0) {
            tierName = "Big Grosir (Level 3)"
            channelPct = 0.75
            tierPct = 2.25
            thresholdText = "Kualifikasi Big Grosir tercapai! (Diskon Tier 2.25% + Channel 0.75%)"
        } else if (subtotal >= 4000000.0) {
            val needed = 16000000.0 - subtotal
            tierName = "Semi Grosir (Level 2)"
            channelPct = 0.25
            tierPct = 1.75
            thresholdText = "Tambah " + FormatUtils.formatRupiah(needed) + " lagi untuk capai Big Grosir (+2.25%)"
        } else {
            val needed = 4000000.0 - subtotal
            val baseTier = if (subtotal >= 1000000.0) 1.25 else if (subtotal >= 500000.0) 0.75 else 0.0
            tierName = "Grosir (Level 1)"
            channelPct = 0.50
            tierPct = baseTier
            thresholdText = "Tambah " + FormatUtils.formatRupiah(needed) + " lagi untuk capai Semi Grosir (+1.75%)"
        }

        currentChannelPercent = if (applyTerms) channelPct else 0.0
        currentTierPercent = if (applyTerms) tierPct else 0.0

        tvTierBadge.text = tierName
        tvTierThresholdInfo.text = thresholdText
        tvTierDiscountRate.text = "Diskon Channel: " + FormatUtils.formatPercent(currentChannelPercent) + " (Otomatis)"

        val tierAmount = subtotal * (currentTierPercent / 100.0)
        tvCalcTierDiscount.text = "- " + FormatUtils.formatRupiah(tierAmount) + " (" + FormatUtils.formatPercent(currentTierPercent) + ")"
        tvCalcTierLabel.text = "Diskon Tier Belanja (" + FormatUtils.formatPercent(currentTierPercent) + "):"

        val subtotalAfterTier = subtotal - tierAmount
        val channelAmount = subtotalAfterTier * (currentChannelPercent / 100.0)
        tvCalcChannelDiscount.text = "- " + FormatUtils.formatRupiah(channelAmount) + " (" + FormatUtils.formatPercent(currentChannelPercent) + ")"
        tvCalcChannelLabel.text = "Diskon Channel Grosir (" + FormatUtils.formatPercent(currentChannelPercent) + "):"

        val totalNetto = subtotalAfterTier - channelAmount
        tvCalcTotalNetto.text = FormatUtils.formatRupiah(totalNetto)
    }

    private fun showCartDialog() {
        if (cartList.isEmpty()) {
            Toast.makeText(requireContext(), "Keranjang masih kosong! Silakan pilih produk terlebih dahulu.", Toast.LENGTH_SHORT).show()
            return
        }

        val dialogView = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_cart_checkout, null)
        val rvCart = dialogView.findViewById<RecyclerView>(R.id.rvCartItems)
        val tvDialogSubtotal = dialogView.findViewById<TextView>(R.id.tvDialogSubtotal)
        val tvDialogDiskon = dialogView.findViewById<TextView>(R.id.tvDialogDiskon)
        val tvDialogTotal = dialogView.findViewById<TextView>(R.id.tvDialogTotal)
        val etRecipient = dialogView.findViewById<TextInputEditText>(R.id.etCheckoutRecipient)
        val etPhone = dialogView.findViewById<TextInputEditText>(R.id.etCheckoutPhone)
        val etAddress = dialogView.findViewById<TextInputEditText>(R.id.etCheckoutAddress)
        val btnCheckout = dialogView.findViewById<MaterialButton>(R.id.btnProcessCheckout)

        etRecipient.setText(sessionManager.getUserName())
        val defaultPhone = if (sessionManager.getUserPhone().startsWith("08123456789")) "081335974917" else sessionManager.getUserPhone()
        etPhone.setText(defaultPhone)
        etAddress.setText("Jl. Mayor Bismo No. 27 Kota Kediri")

        val dialog = AlertDialog.Builder(requireContext())
            .setView(dialogView)
            .create()
        dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)

        val cartAdapter = CartAdapter(requireContext()) { itemToRemove ->
            cartList.remove(itemToRemove)
            updateCartButton()
            updateCalculator()
            if (cartList.isEmpty()) {
                dialog.dismiss()
            } else {
                updateCartDialogTotals(tvDialogSubtotal, tvDialogDiskon, tvDialogTotal)
            }
        }
        rvCart.layoutManager = LinearLayoutManager(requireContext())
        rvCart.adapter = cartAdapter
        cartAdapter.setItems(cartList)

        updateCartDialogTotals(tvDialogSubtotal, tvDialogDiskon, tvDialogTotal)

        btnCheckout.setOnClickListener {
            val recipient = etRecipient.text.toString().trim()
            val phone = etPhone.text.toString().trim()
            val address = etAddress.text.toString().trim()

            if (recipient.isEmpty() || address.isEmpty()) {
                Toast.makeText(requireContext(), "Mohon lengkapi nama penerima & alamat pengiriman!", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            processOrderPlacement(recipient, phone, address)
            dialog.dismiss()
        }

        dialog.show()
    }

    private fun updateCartDialogTotals(tvSubtotal: TextView, tvDiskon: TextView, tvTotal: TextView) {
        val subtotal = cartList.sumOf { it.subtotal }
        val tierAmount = subtotal * (currentTierPercent / 100.0)
        val channelAmount = (subtotal - tierAmount) * (currentChannelPercent / 100.0)
        val totalDiskon = tierAmount + channelAmount
        val totalNetto = subtotal - totalDiskon

        tvSubtotal.text = FormatUtils.formatRupiah(subtotal)
        tvDiskon.text = "- " + FormatUtils.formatRupiah(totalDiskon)
        tvTotal.text = FormatUtils.formatRupiah(totalNetto)
    }

    private fun processOrderPlacement(recipient: String, phone: String, address: String) {
        val subtotal = cartList.sumOf { it.subtotal }
        val tierAmount = subtotal * (currentTierPercent / 100.0)
        val channelAmount = (subtotal - tierAmount) * (currentChannelPercent / 100.0)
        val total = subtotal - (tierAmount + channelAmount)
        val totalQty = cartList.sumOf { it.quantity }
        val totalWeight = cartList.sumOf { (if (it.product.weight_per_unit > 0.0) it.product.weight_per_unit else 7.2) * it.quantity }

        val orderCode = "CALC-" + System.currentTimeMillis().toString().takeLast(6)
        val trackingNo = "MYR-BOX-" + (1000..9999).random()

        val orderItems = cartList.mapIndexed { idx, cart ->
            OrderItem(
                id = idx.toLong() + 1,
                product_id = cart.product.id,
                quantity = cart.quantity,
                price = cart.product.price,
                subtotal = cart.subtotal,
                product = cart.product
            )
        }
        val calcReq = CalculationStoreRequest(
            items = cartList.map { CalculationItemInput(it.product.id, it.quantity) },
            recipient_name = recipient,
            recipient_phone = phone,
            shipping_address = address,
            package_weight = totalWeight,
            notes = "Pesanan mobile dari $recipient ($address)"
        )

        val newOrder = Order(
            id = System.currentTimeMillis(),
            calculation_code = orderCode,
            store_name = sessionManager.getStoreName(),
            recipient_name = recipient,
            recipient_phone = phone,
            shipping_address = address,
            status = "pending",
            payment_status = "awaiting_payment",
            shipping_status = "picking",
            courier = "Kurir Mayora Hub Kediri",
            tracking_number = trackingNo,
            package_weight = totalWeight,
            total_qty = totalQty,
            subtotal = subtotal,
            tier_discount_percent = currentTierPercent,
            tier_discount_amount = tierAmount,
            channel_discount_percent = currentChannelPercent,
            channel_discount_amount = channelAmount,
            total = total,
            created_at = FormatUtils.getCurrentTimestamp(),
            items = orderItems
        )

        viewLifecycleOwner.lifecycleScope.launch {
            val localRowId = repository.insertOrder(newOrder)
            val localOrder = newOrder.copy(id = if (localRowId > 0) localRowId else newOrder.id)

            SupabaseClient.insertOrder(requireContext(), localOrder,
                onSuccess = {},
                onError = {}
            )

            AudioNotificationHelper.playDoubleBeep()

            FirebaseSimulator.sendPushNotification(
                requireContext(),
                "Pesanan Berhasil Dibuat: #$orderCode",
                "Pesanan grosir Mayora dibuat senilai ${FormatUtils.formatRupiah(total)}. No. Resi: $trackingNo"
            )

            cartList.clear()
            updateCartButton()
            updateCalculator()

            ApiClient.getService(requireContext()).storeCalculation(calcReq).enqueue(object : Callback<PaymentActionResponse> {
                override fun onResponse(call: Call<PaymentActionResponse>, response: Response<PaymentActionResponse>) {
                    val targetOrder = response.body()?.order ?: localOrder
                    if (!isAdded) return
                    Toast.makeText(requireContext(), "Pesanan #${targetOrder.calculation_code ?: orderCode} berhasil dibuat!", Toast.LENGTH_LONG).show()
                    activity?.let { act ->
                        MidtransHelper.showPaymentDialog(act, targetOrder) { paidOrder ->
                            viewLifecycleOwner.lifecycleScope.launch {
                                repository.updateOrderPaymentStatus(localOrder.id, "paid", "confirmed")
                                SupabaseClient.updateOrderStatus(act, localOrder.id, "confirmed", trackingNo)
                                WhatsAppHelper.sendInvoiceNotification(act, paidOrder, paidOrder.recipient_phone)
                            }
                        }
                    }
                }

                override fun onFailure(call: Call<PaymentActionResponse>, t: Throwable) {
                    if (!isAdded) return
                    Toast.makeText(requireContext(), "Pesanan #$orderCode tersimpan (AES-256 + Coroutine)!", Toast.LENGTH_LONG).show()
                    activity?.let { act ->
                        MidtransHelper.showPaymentDialog(act, localOrder) { paidOrder ->
                            viewLifecycleOwner.lifecycleScope.launch {
                                repository.updateOrderPaymentStatus(localOrder.id, "paid", "confirmed")
                                SupabaseClient.updateOrderStatus(act, localOrder.id, "confirmed", trackingNo)
                                WhatsAppHelper.sendInvoiceNotification(act, paidOrder, paidOrder.recipient_phone)
                            }
                        }
                    }
                }
            })
        }
    }

    private fun showEditProductDialog(product: Product?) {
        val dialogView = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_edit_product, null)
        val tvTitle = dialogView.findViewById<TextView>(R.id.tvDialogTitle)
        val etName = dialogView.findViewById<TextInputEditText>(R.id.etEditProductName)
        val etCategory = dialogView.findViewById<TextInputEditText>(R.id.etEditProductCategory)
        val etSku = dialogView.findViewById<TextInputEditText>(R.id.etEditProductSku)
        val etPrice = dialogView.findViewById<TextInputEditText>(R.id.etEditProductPrice)
        val etStock = dialogView.findViewById<TextInputEditText>(R.id.etEditProductStock)
        val etWeight = dialogView.findViewById<TextInputEditText>(R.id.etEditProductWeight)
        val btnCancel = dialogView.findViewById<MaterialButton>(R.id.btnCancelEditProduct)
        val btnSave = dialogView.findViewById<MaterialButton>(R.id.btnSaveEditProduct)

        val isEdit = product != null
        tvTitle.text = if (isEdit) "Edit Produk: ${product?.name}" else "Tambah Produk Baru Mayora"

        if (isEdit) {
            etName.setText(product?.name)
            etCategory.setText(product?.category)
            etSku.setText(product?.sku)
            etPrice.setText(product?.price?.toLong()?.toString())
            etStock.setText(product?.stock?.toString())
            val wVal = if ((product?.weight_per_unit ?: 0.0) > 0.0) product?.weight_per_unit else product?.effectiveWeightKg
            etWeight.setText(wVal?.toString() ?: "3.5")
        } else {
            etCategory.setText("Biskuit")
            etSku.setText("MYR-" + (System.currentTimeMillis() % 10000))
            etPrice.setText("150000")
            etStock.setText("100")
            etWeight.setText("3.5")
        }

        val dialogBuilder = AlertDialog.Builder(requireContext())
            .setView(dialogView)
        if (isEdit && product != null) {
            dialogBuilder.setNeutralButton("🗑️ Hapus Produk") { _, _ ->
                confirmDeleteProduct(product)
            }
        }
        val dialog = dialogBuilder.create()
        dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)

        btnCancel.setOnClickListener { dialog.dismiss() }

        btnSave.setOnClickListener {
            val name = etName.text?.toString()?.trim().orEmpty()
            if (name.isEmpty()) {
                etName.error = "Nama produk wajib diisi"
                etName.requestFocus()
                return@setOnClickListener
            }

            val category = etCategory.text?.toString()?.trim().orEmpty().ifEmpty { "Biskuit" }
            val sku = etSku.text?.toString()?.trim().orEmpty().ifEmpty { "MYR-PRD" }
            val price = etPrice.text?.toString()?.trim()?.replace(",", ".")?.toDoubleOrNull() ?: 0.0
            val stock = etStock.text?.toString()?.trim()?.toIntOrNull() ?: 100
            val weightRaw = etWeight.text?.toString()?.trim()?.replace(",", ".")
            val weight = weightRaw?.toDoubleOrNull()
            if (weight == null || weight <= 0.0) {
                etWeight.error = "Masukkan berat produk valid (contoh: 2.5)"
                etWeight.requestFocus()
                return@setOnClickListener
            }

            val targetProduct = (product ?: Product(id = System.currentTimeMillis())).copy(
                name = name,
                sku = sku,
                category = category,
                price = price,
                stock = stock,
                weight_per_unit = weight
            )

            dialog.dismiss()

            if (isEdit) {
                ApiClient.getService(requireContext()).updateAdminProduct(targetProduct.id, targetProduct)
                    .enqueue(object : Callback<ApiResponse> {
                        override fun onResponse(call: Call<ApiResponse>, response: Response<ApiResponse>) {
                            if (!isAdded) return
                            SupabaseClient.updateProduct(requireContext(), targetProduct)
                            viewLifecycleOwner.lifecycleScope.launch {
                                repository.updateProduct(targetProduct)
                                allProducts = allProducts.map { if (it.id == targetProduct.id) targetProduct else it }
                                filterProducts()
                                AudioNotificationHelper.playBeepSuccess()
                                val msg = if (response.isSuccessful) {
                                    "Produk '$name' (${weight} kg) diperbarui di server & lokal!"
                                } else {
                                    "Produk '$name' (${weight} kg) diperbarui lokal (Server HTTP ${response.code()})."
                                }
                                Toast.makeText(requireContext(), msg, Toast.LENGTH_SHORT).show()
                                if (response.isSuccessful) loadProducts()
                            }
                        }

                        override fun onFailure(call: Call<ApiResponse>, t: Throwable) {
                            if (!isAdded) return
                            SupabaseClient.updateProduct(
                                requireContext(),
                                targetProduct,
                                onSuccess = {
                                    if (!isAdded) return@updateProduct
                                    viewLifecycleOwner.lifecycleScope.launch {
                                        repository.updateProduct(targetProduct)
                                        AudioNotificationHelper.playBeepSuccess()
                                        Toast.makeText(requireContext(), "Produk '$name' diperbarui!", Toast.LENGTH_SHORT).show()
                                        loadProducts()
                                    }
                                },
                                onError = {
                                    if (!isAdded) return@updateProduct
                                    viewLifecycleOwner.lifecycleScope.launch {
                                        repository.updateProduct(targetProduct)
                                        Toast.makeText(requireContext(), "Produk disimpan lokal (Coroutine)", Toast.LENGTH_SHORT).show()
                                        loadProducts()
                                    }
                                }
                            )
                        }
                    })
            } else {
                ApiClient.getService(requireContext()).storeAdminProduct(targetProduct)
                    .enqueue(object : Callback<ApiResponse> {
                        override fun onResponse(call: Call<ApiResponse>, response: Response<ApiResponse>) {
                            if (!isAdded) return
                            SupabaseClient.insertProduct(requireContext(), targetProduct)
                            viewLifecycleOwner.lifecycleScope.launch {
                                repository.insertProduct(targetProduct)
                                allProducts = listOf(targetProduct) + allProducts
                                filterProducts()
                                AudioNotificationHelper.playBeepSuccess()
                                val msg = if (response.isSuccessful) {
                                    "Produk baru '$name' (${weight} kg) ditambahkan ke server & lokal!"
                                } else {
                                    "Produk baru '$name' (${weight} kg) disimpan lokal (Server HTTP ${response.code()})."
                                }
                                Toast.makeText(requireContext(), msg, Toast.LENGTH_SHORT).show()
                                if (response.isSuccessful) loadProducts()
                            }
                        }

                        override fun onFailure(call: Call<ApiResponse>, t: Throwable) {
                            if (!isAdded) return
                            SupabaseClient.insertProduct(
                                requireContext(),
                                targetProduct,
                                onSuccess = {
                                    if (!isAdded) return@insertProduct
                                    viewLifecycleOwner.lifecycleScope.launch {
                                        repository.insertProduct(targetProduct)
                                        AudioNotificationHelper.playBeepSuccess()
                                        Toast.makeText(requireContext(), "Produk baru '$name' ditambahkan!", Toast.LENGTH_SHORT).show()
                                        loadProducts()
                                    }
                                },
                                onError = {
                                    if (!isAdded) return@insertProduct
                                    viewLifecycleOwner.lifecycleScope.launch {
                                        repository.insertProduct(targetProduct)
                                        loadProducts()
                                    }
                                }
                            )
                        }
                    })
            }
        }

        dialog.show()
    }

    private fun confirmDeleteProduct(product: Product) {
        AlertDialog.Builder(requireContext())
            .setTitle("Hapus Produk Mayora?")
            .setMessage("Anda yakin ingin menghapus '${product.name}' (SKU: ${product.sku}) dari katalog & database?")
            .setPositiveButton("Hapus") { _, _ ->
                val ctx = context ?: return@setPositiveButton
                Toast.makeText(ctx, "Menghapus produk ${product.name}...", Toast.LENGTH_SHORT).show()

                ApiClient.getService(ctx).deleteAdminProduct(product.id).enqueue(object : Callback<ApiResponse> {
                    override fun onResponse(call: Call<ApiResponse>, response: Response<ApiResponse>) {
                        if (response.isSuccessful) {
                            deleteProductLocalAndSupabase(product, "Produk '${product.name}' berhasil dihapus dari sistem!")
                        } else if (response.code() == 422) {
                            Toast.makeText(
                                ctx,
                                "Produk '${product.name}' tidak dapat dihapus dari server karena masih ada di riwayat pesanan.",
                                Toast.LENGTH_LONG
                            ).show()
                        } else {
                            deleteProductLocalAndSupabase(product, "Produk '${product.name}' dihapus dari katalog & cache lokal.")
                        }
                    }

                    override fun onFailure(call: Call<ApiResponse>, t: Throwable) {
                        deleteProductLocalAndSupabase(product, "Produk '${product.name}' dihapus (Mode Offline / Coroutine).")
                    }
                })
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun deleteProductLocalAndSupabase(product: Product, message: String) {
        val ctx = context ?: return
        SupabaseClient.deleteProduct(ctx, product.id)
        viewLifecycleOwner.lifecycleScope.launch {
            repository.deleteProduct(product.id)
            if (!isAdded) return@launch
            AudioNotificationHelper.playBeepSuccess()
            Toast.makeText(ctx, message, Toast.LENGTH_SHORT).show()
            allProducts = allProducts.filterNot { it.id == product.id }
            updateAutoCompleteAdapter(ctx)
            filterProducts()
        }
    }
}
