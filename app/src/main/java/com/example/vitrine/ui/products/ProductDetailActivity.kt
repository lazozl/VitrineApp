package com.example.vitrine.ui.products

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.bumptech.glide.Glide
import com.example.vitrine.R
import com.example.vitrine.databinding.ActivityProductBinding


class ProductDetailActivity : AppCompatActivity() {
    private lateinit var binding: ActivityProductBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityProductBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.back.setOnClickListener {
            finish()
        }

        val id = intent.getStringExtra("PRODUCT_ID") ?: ""
        val name = intent.getStringExtra("PRODUCT_NAME") ?: ""
        val description = intent.getStringExtra("PRODUCT_DESCRIPTION") ?: "No description available"
        val price = intent.getDoubleExtra("PRODUCT_PRICE", 0.0)
        val imageUrl = intent.getStringExtra("PRODUCT_IMAGE")
        val categoryName = intent.getStringExtra("PRODUCT_CATEGORY") ?: "General"
        val isAvailable = intent.getBooleanExtra("PRODUCT_AVAILABLE", false)

        binding.productName.setText(name)
        binding.productDescription.setText(description)
        binding.productCategory.setText(categoryName)
        binding.productPrice.setText("$price SAR")
        Glide.with(this)
            .load(imageUrl)
            .placeholder(R.drawable.ic_launcher_background)
            .error(R.drawable.ic_launcher_background)
            .into(binding.productImage)

        if (isAvailable) {
            binding.productAvailability.setText("Available")
            binding.productAvailability.setTextColor(ContextCompat.getColor(this, R.color.secondary_green))
            binding.addToCart.isEnabled = true
        }
        else {
            binding.productAvailability.setText("Not Available")
            binding.productAvailability.setTextColor(ContextCompat.getColor(this, R.color.error_red))
            binding.addToCart.isEnabled = false
        }

    }
}