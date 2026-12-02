package com.example.vitrine.ui.home

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.vitrine.R
import com.example.vitrine.data.model.Product

class ProductAdapter(var productList : List<Product>, val onProductClick: (Product) -> Unit) :  RecyclerView.Adapter<ProductAdapter.ProductViewHolder>()  {
    class ProductViewHolder (v: View) : RecyclerView.ViewHolder(v) {
        val productImage: ImageView = v.findViewById(R.id.productImage)
        val productName: TextView = v.findViewById(R.id.productName)
        val productPrice: TextView = v.findViewById(R.id.productPrice)

        val productAvailability: TextView = v.findViewById(R.id.productAvailability)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ProductViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_product, parent, false)
        return ProductViewHolder(view)
    }

    override fun onBindViewHolder(holder: ProductViewHolder, position: Int) {
        val product = productList[position]
        Glide.with(holder.itemView.context)
            .load(product.image_url)
            .placeholder(R.drawable.ic_launcher_background)
            .error(R.drawable.ic_launcher_background)
            .into(holder.productImage)
        holder.productName.setText(product.name)
        holder.productPrice.setText("${product.price} SAR")

        if (product.is_available) {
            holder.productAvailability.setText("Available")
            holder.productAvailability.setTextColor(ContextCompat.getColor(holder.itemView.context, R.color.secondary_green))
        }
        else {
            holder.productAvailability.setText("Not Available")
            holder.productAvailability.setTextColor(ContextCompat.getColor(holder.itemView.context, R.color.error_red))
        }

        holder.itemView.setOnClickListener { onProductClick(product) }
    }

    override fun getItemCount(): Int {
        return productList.size
    }

    fun updateList(newList: List<Product>) {
        productList = newList
        notifyDataSetChanged()
    }
}