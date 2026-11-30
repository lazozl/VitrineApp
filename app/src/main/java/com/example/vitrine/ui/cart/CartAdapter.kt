package com.example.vitrine.ui.cart

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.vitrine.R
import com.example.vitrine.data.model.CartItem

class CartAdapter(
    private var cartList: List<CartItem>,
    private val onPlusClick: (CartItem) -> Unit,
    private val onMinusClick: (CartItem) -> Unit,
    private val onRemoveClick: (CartItem) -> Unit
) : RecyclerView.Adapter<CartAdapter.CartViewHolder>() {

    class CartViewHolder(v: View) : RecyclerView.ViewHolder(v) {
        val ivCart: ImageView = v.findViewById(R.id.ivCart)
        val tvName: TextView = v.findViewById(R.id.tvName)
        val tvPrice: TextView = v.findViewById(R.id.tvPrice)
        val tvQuantity: TextView = v.findViewById(R.id.tvQuantity)
        val tvSubtotal: TextView = v.findViewById(R.id.tvSubtotal)
        val btnMinus: Button = v.findViewById(R.id.btnMinus)
        val btnPlus: Button = v.findViewById(R.id.btnPlus)
        val tvRemove: TextView = v.findViewById(R.id.tvRemove)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CartViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_cart, parent, false)
        return CartViewHolder(view)
    }

    override fun onBindViewHolder(holder: CartViewHolder, position: Int) {
        val item = cartList[position]
        Glide.with(holder.itemView.context)
            .load(item.image_url)
            .placeholder(R.drawable.ic_launcher_background)
            .error(R.drawable.ic_launcher_background)
            .into(holder.ivCart)
        holder.tvName.text = item.name
        holder.tvPrice.text = "${item.price} SAR"
        holder.tvQuantity.text = item.quantity.toString()
        holder.tvSubtotal.text = "${item.subtotal} SAR"

        holder.btnPlus.setOnClickListener { onPlusClick(item) }
        holder.btnMinus.setOnClickListener { onMinusClick(item) }
        holder.tvRemove.setOnClickListener { onRemoveClick(item) }
    }

    override fun getItemCount(): Int = cartList.size

    fun updateList(newList: List<CartItem>) {
        cartList = newList
        notifyDataSetChanged()
    }
}
