package com.example.mayoramobilelanjut.adapter

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.mayoramobilelanjut.R
import com.example.mayoramobilelanjut.model.CartItem
import com.example.mayoramobilelanjut.util.FormatUtils

class CartAdapter(
    private val context: Context,
    private val onRemoveItem: (CartItem) -> Unit
) : RecyclerView.Adapter<CartAdapter.CartViewHolder>() {

    private var cartItems: List<CartItem> = emptyList()

    fun setItems(items: List<CartItem>) {
        this.cartItems = items
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CartViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_cart, parent, false)
        return CartViewHolder(view)
    }

    override fun onBindViewHolder(holder: CartViewHolder, position: Int) {
        holder.bind(cartItems[position])
    }

    override fun getItemCount(): Int = cartItems.size

    inner class CartViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val tvCartName: TextView = itemView.findViewById(R.id.tvCartName)
        private val tvCartPriceQty: TextView = itemView.findViewById(R.id.tvCartPriceQty)
        private val tvCartSubtotal: TextView = itemView.findViewById(R.id.tvCartSubtotal)
        private val btnRemoveCart: ImageButton = itemView.findViewById(R.id.btnRemoveCart)

        fun bind(item: CartItem) {
            tvCartName.text = item.product.name
            tvCartPriceQty.text = "${item.quantity} Ctn x ${FormatUtils.formatRupiah(item.product.price)}"
            tvCartSubtotal.text = "Subtotal: ${FormatUtils.formatRupiah(item.subtotal)}"

            btnRemoveCart.setOnClickListener {
                onRemoveItem(item)
            }
        }
    }
}
