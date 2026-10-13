package com.example.mayoramobilelanjut.adapter

import android.content.Context
import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.mayoramobilelanjut.R
import com.example.mayoramobilelanjut.model.Product
import com.google.android.material.button.MaterialButton

class WarehouseStockAdapter(
    private val context: Context,
    private var productList: List<Product>,
    private val onRestockClick: (Product) -> Unit
) : RecyclerView.Adapter<WarehouseStockAdapter.StockViewHolder>() {

    class StockViewHolder(v: View) : RecyclerView.ViewHolder(v) {
        val tvSku: TextView = v.findViewById(R.id.tvStockProdSku)
        val tvCategory: TextView = v.findViewById(R.id.tvStockProdCategory)
        val tvBadge: TextView = v.findViewById(R.id.tvStockStatusBadge)
        val tvName: TextView = v.findViewById(R.id.tvStockProdName)
        val tvQty: TextView = v.findViewById(R.id.tvStockQtyDisplay)
        val btnRestock: MaterialButton = v.findViewById(R.id.btnRestockProduct)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): StockViewHolder {
        val view = LayoutInflater.from(context).inflate(R.layout.item_warehouse_stock, parent, false)
        return StockViewHolder(view)
    }

    override fun onBindViewHolder(holder: StockViewHolder, position: Int) {
        val p = productList[position]
        holder.tvSku.text = p.sku ?: "SKU-${p.id}"
        holder.tvCategory.text = p.category ?: "UMUM"
        holder.tvName.text = p.name
        holder.tvQty.text = "${p.stock} Karton"

        when {
            p.stock <= 0 -> {
                holder.tvBadge.text = "Habis"
                holder.tvBadge.setTextColor(Color.parseColor("#E11D48"))
                holder.tvBadge.setBackgroundResource(R.drawable.bg_badge_rose)
            }
            p.stock <= 10 -> {
                holder.tvBadge.text = "Menipis"
                holder.tvBadge.setTextColor(Color.parseColor("#D97706"))
                holder.tvBadge.setBackgroundResource(R.drawable.bg_badge_amber)
            }
            else -> {
                holder.tvBadge.text = "Tersedia"
                holder.tvBadge.setTextColor(Color.parseColor("#059669"))
                holder.tvBadge.setBackgroundResource(R.drawable.bg_badge_emerald)
            }
        }

        holder.btnRestock.setOnClickListener {
            onRestockClick(p)
        }
    }

    override fun getItemCount(): Int = productList.size

    fun updateList(newList: List<Product>) {
        productList = newList
        notifyDataSetChanged()
    }
}
