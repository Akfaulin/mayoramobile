package com.example.mayoramobilelanjut.ui

import android.app.AlertDialog
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.mayoramobilelanjut.R
import com.example.mayoramobilelanjut.adapter.WarehouseStockAdapter
import com.example.mayoramobilelanjut.database.MayoraSqliteHelper
import com.example.mayoramobilelanjut.model.Product
import com.example.mayoramobilelanjut.util.AudioNotificationHelper
import com.google.android.material.textfield.TextInputEditText

class WarehouseStockFragment : Fragment() {

    private lateinit var dbHelper: MayoraSqliteHelper

    private lateinit var tvStockTotalSku: TextView
    private lateinit var tvStockTotalUnits: TextView
    private lateinit var tvStockLowCount: TextView
    private lateinit var etSearchStock: TextInputEditText

    private lateinit var chipStockAll: TextView
    private lateinit var chipStockCoffee: TextView
    private lateinit var chipStockCereal: TextView
    private lateinit var chipStockFood: TextView
    private lateinit var chipStockHomecare: TextView

    private lateinit var rvStockList: RecyclerView
    private lateinit var stockAdapter: WarehouseStockAdapter

    private var allProducts: List<Product> = listOf()
    private var displayedProducts: List<Product> = listOf()
    private var activeCategoryFilter = "all"
    private var activeSearch = ""

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_warehouse_stock, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        dbHelper = MayoraSqliteHelper(requireContext())

        tvStockTotalSku = view.findViewById(R.id.tvStockTotalSku)
        tvStockTotalUnits = view.findViewById(R.id.tvStockTotalUnits)
        tvStockLowCount = view.findViewById(R.id.tvStockLowCount)
        etSearchStock = view.findViewById(R.id.etSearchStock)

        chipStockAll = view.findViewById(R.id.chipStockAll)
        chipStockCoffee = view.findViewById(R.id.chipStockCoffee)
        chipStockCereal = view.findViewById(R.id.chipStockCereal)
        chipStockFood = view.findViewById(R.id.chipStockFood)
        chipStockHomecare = view.findViewById(R.id.chipStockHomecare)

        rvStockList = view.findViewById(R.id.rvStockList)

        setupRecyclerView()
        setupListeners()
        loadStockData()
    }

    private fun setupRecyclerView() {
        rvStockList.layoutManager = LinearLayoutManager(requireContext())
        stockAdapter = WarehouseStockAdapter(
            context = requireContext(),
            productList = displayedProducts,
            onRestockClick = { product ->
                showRestockDialog(product)
            }
        )
        rvStockList.adapter = stockAdapter
    }

    private fun setupListeners() {
        etSearchStock.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                activeSearch = s?.toString()?.trim() ?: ""
                applyFilter()
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        chipStockAll.setOnClickListener { selectCategory("all") }
        chipStockCoffee.setOnClickListener { selectCategory("COFFEE") }
        chipStockCereal.setOnClickListener { selectCategory("CEREAL") }
        chipStockFood.setOnClickListener { selectCategory("INSTANT FOOD") }
        chipStockHomecare.setOnClickListener { selectCategory("HOMECARE") }
    }

    private fun selectCategory(cat: String) {
        activeCategoryFilter = cat
        val chips = listOf(chipStockAll, chipStockCoffee, chipStockCereal, chipStockFood, chipStockHomecare)
        for (c in chips) {
            c.setBackgroundResource(R.drawable.bg_chip_unselected)
            c.setTextColor(resources.getColor(R.color.slate_700, null))
        }

        val activeChip = when (cat) {
            "COFFEE" -> chipStockCoffee
            "CEREAL" -> chipStockCereal
            "INSTANT FOOD" -> chipStockFood
            "HOMECARE" -> chipStockHomecare
            else -> chipStockAll
        }
        activeChip.setBackgroundResource(R.drawable.bg_chip_selected)
        activeChip.setTextColor(resources.getColor(R.color.white, null))

        applyFilter()
    }

    private fun loadStockData() {
        allProducts = dbHelper.getAllProducts()

        val totalSku = allProducts.size
        var totalUnits = 0
        var lowCount = 0

        for (p in allProducts) {
            totalUnits += p.stock
            if (p.stock in 1..10) {
                lowCount++
            }
        }

        tvStockTotalSku.text = totalSku.toString()
        tvStockTotalUnits.text = String.format("%,d", totalUnits)
        tvStockLowCount.text = lowCount.toString()

        applyFilter()
    }

    private fun applyFilter() {
        var filtered = allProducts

        if (activeCategoryFilter != "all") {
            filtered = filtered.filter { it.category.equals(activeCategoryFilter, ignoreCase = true) }
        }

        if (activeSearch.isNotEmpty()) {
            filtered = filtered.filter {
                it.name.contains(activeSearch, ignoreCase = true) ||
                (it.sku?.contains(activeSearch, ignoreCase = true) == true)
            }
        }

        displayedProducts = filtered
        stockAdapter.updateList(displayedProducts)
    }

    private fun showRestockDialog(product: Product) {
        val input = EditText(requireContext()).apply {
            hint = "Jumlah karton masuk (contoh: 50)"
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
            setPadding(40, 24, 40, 24)
        }

        AlertDialog.Builder(requireContext())
            .setTitle("Restock ${product.name}")
            .setMessage("Masukkan jumlah karton inbound yang diterima gudang:")
            .setView(input)
            .setPositiveButton("Simpan Restock") { _, _ ->
                val qtyStr = input.text.toString().trim()
                val qty = qtyStr.toIntOrNull()
                if (qty != null && qty > 0) {
                    dbHelper.adjustProductStock(product.id, qty)
                    AudioNotificationHelper.playBeepSuccess()
                    Toast.makeText(requireContext(), "Stok ${product.name} bertambah +$qty karton!", Toast.LENGTH_SHORT).show()
                    loadStockData()
                } else {
                    Toast.makeText(requireContext(), "Jumlah harus lebih dari 0", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Batal", null)
            .show()
    }
}
