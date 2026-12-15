package com.example.mayoramobilelanjut.adapter

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import android.widget.Toast
import androidx.recyclerview.widget.RecyclerView
import com.example.mayoramobilelanjut.R
import com.example.mayoramobilelanjut.model.Product
import com.example.mayoramobilelanjut.util.FormatUtils
import com.google.android.material.button.MaterialButton

class ProductAdapter(
    private val context: Context,
    private val onAddToCartListener: (Product, Int) -> Unit
) : RecyclerView.Adapter<ProductAdapter.ProductViewHolder>() {

    var isAdmin: Boolean = false
    var onEditProductListener: ((Product) -> Unit)? = null
    var onDeleteProductListener: ((Product) -> Unit)? = null

    private var productList: List<Product> = emptyList()
    private val quantityMap = mutableMapOf<Long, Int>()

    fun setProducts(products: List<Product>) {
        this.productList = products
        for (p in products) {
            if (!quantityMap.containsKey(p.id)) {
                quantityMap[p.id] = 1
            }
        }
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ProductViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_product, parent, false)
        return ProductViewHolder(view)
    }

    override fun onBindViewHolder(holder: ProductViewHolder, position: Int) {
        holder.bind(productList[position])
    }

    override fun getItemCount(): Int = productList.size

    inner class ProductViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val tvCategoryBadge: TextView = itemView.findViewById(R.id.tvCategoryBadge)
        private val tvProductName: TextView = itemView.findViewById(R.id.tvProductName)
        private val tvProductSkuStock: TextView = itemView.findViewById(R.id.tvProductSkuStock)
        private val tvProductPrice: TextView = itemView.findViewById(R.id.tvProductPrice)
        private val tvWeightPerUnit: TextView = itemView.findViewById(R.id.tvWeightPerUnit)
        private val tvQuantity: TextView = itemView.findViewById(R.id.tvQuantity)
        private val btnMinus: MaterialButton = itemView.findViewById(R.id.btnMinus)
        private val btnPlus: MaterialButton = itemView.findViewById(R.id.btnPlus)
        private val btnAddToCart: MaterialButton = itemView.findViewById(R.id.btnAddToCart)
        private val layoutCartControls: View = itemView.findViewById(R.id.layoutCartControls)
        private val layoutAdminProductActions: View? = itemView.findViewById(R.id.layoutAdminProductActions)
        private val btnEditProduct: MaterialButton = itemView.findViewById(R.id.btnEditProduct)
        private val btnDeleteProduct: MaterialButton? = itemView.findViewById(R.id.btnDeleteProduct)

        fun bind(product: Product) {
            tvProductName.text = product.name
            tvCategoryBadge.text = product.category.ifBlank { "Produk Mayora" }
            val displaySku = product.sku.ifBlank { "MYR-%04d".format(product.id) }
            tvProductSkuStock.text = "SKU: $displaySku · Stok: ${product.stock} Ctn"
            tvProductPrice.text = FormatUtils.formatRupiah(product.price)
            val w = product.effectiveWeightKg
            val formattedWeight = String.format(java.util.Locale.US, "%.2f", w).trimEnd('0').trimEnd('.')
            tvWeightPerUnit.text = "Berat: $formattedWeight kg / unit"

            if (isAdmin) {
                layoutCartControls.visibility = View.GONE
                layoutAdminProductActions?.visibility = View.VISIBLE
                btnEditProduct.visibility = View.VISIBLE
                btnDeleteProduct?.visibility = View.VISIBLE
                btnEditProduct.setOnClickListener {
                    onEditProductListener?.invoke(product)
                }
                btnDeleteProduct?.setOnClickListener {
                    onDeleteProductListener?.invoke(product)
                }
                itemView.setOnClickListener {
                    onEditProductListener?.invoke(product)
                }
            } else {
                layoutCartControls.visibility = View.VISIBLE
                layoutAdminProductActions?.visibility = View.GONE
                btnEditProduct.visibility = View.GONE
                btnDeleteProduct?.visibility = View.GONE
                itemView.setOnClickListener(null)

                val currentQty = quantityMap[product.id] ?: 1
                tvQuantity.text = currentQty.toString()

                btnMinus.setOnClickListener {
                    var q = quantityMap[product.id] ?: 1
                    if (q > 1) {
                        q--
                        quantityMap[product.id] = q
                        tvQuantity.text = q.toString()
                    }
                }

                btnPlus.setOnClickListener {
                    var q = quantityMap[product.id] ?: 1
                    if (q < product.stock) {
                        q++
                        quantityMap[product.id] = q
                        tvQuantity.text = q.toString()
                    } else {
                        Toast.makeText(context, "Jumlah mencapai batas stok!", Toast.LENGTH_SHORT).show()
                    }
                }

                btnAddToCart.setOnClickListener {
                    val q = quantityMap[product.id] ?: 1
                    onAddToCartListener(product, q)
                }
            }
        }
    }
}
