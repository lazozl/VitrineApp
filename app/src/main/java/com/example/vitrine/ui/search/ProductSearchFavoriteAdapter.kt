package com.example.vitrine.ui.search

import android.content.res.ColorStateList
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.vitrine.R
import com.example.vitrine.data.model.ProductDto
import com.example.vitrine.databinding.ItemProductSearchFavoriteBinding
import java.util.Locale

class ProductSearchFavoriteAdapter(
    private val onProductClick: (ProductDto) -> Unit,
    private val onFavoriteClick: (ProductDto) -> Unit
) : ListAdapter<ProductDto, ProductSearchFavoriteAdapter.ProductViewHolder>(ProductDiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ProductViewHolder {
        val binding = ItemProductSearchFavoriteBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return ProductViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ProductViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class ProductViewHolder(
        private val binding: ItemProductSearchFavoriteBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(product: ProductDto) {
            val context = binding.root.context

            binding.tvProductName.text = product.name

            val metaParts = listOf(product.resolvedVitrineName, product.resolvedCategoryName)
                .filter { it.isNotBlank() }
            binding.tvVitrineCategory.text = metaParts.joinToString(" • ")

            binding.tvProductPrice.text = String.format(
                Locale.US,
                context.getString(R.string.sf_currency_format),
                product.price
            )

            if (product.isAvailable) {
                binding.tvAvailabilityBadge.text = context.getString(R.string.sf_available)
                binding.tvAvailabilityBadge.setTextColor(
                    ContextCompat.getColor(context, R.color.sf_available_text)
                )
                binding.tvAvailabilityBadge.backgroundTintList = ColorStateList.valueOf(
                    ContextCompat.getColor(context, R.color.sf_available_bg)
                )
            } else {
                binding.tvAvailabilityBadge.text = context.getString(R.string.sf_unavailable)
                binding.tvAvailabilityBadge.setTextColor(
                    ContextCompat.getColor(context, R.color.sf_unavailable_text)
                )
                binding.tvAvailabilityBadge.backgroundTintList = ColorStateList.valueOf(
                    ContextCompat.getColor(context, R.color.sf_unavailable_bg)
                )
            }

            val heartIcon = if (product.isFavorite) {
                R.drawable.ic_sf_favorite_filled
            } else {
                R.drawable.ic_sf_favorite_border
            }
            binding.btnFavoriteToggle.setImageResource(heartIcon)

            Glide.with(context)
                .load(product.imageUrl)
                .placeholder(R.drawable.ic_sf_placeholder)
                .error(R.drawable.ic_sf_placeholder)
                .centerCrop()
                .into(binding.ivProductImage)

            binding.root.setOnClickListener { onProductClick(product) }
            binding.btnFavoriteToggle.setOnClickListener { onFavoriteClick(product) }
        }
    }

    private class ProductDiffCallback : DiffUtil.ItemCallback<ProductDto>() {
        override fun areItemsTheSame(oldItem: ProductDto, newItem: ProductDto): Boolean {
            return oldItem.id == newItem.id
        }

        override fun areContentsTheSame(oldItem: ProductDto, newItem: ProductDto): Boolean {
            return oldItem == newItem
        }
    }
}
