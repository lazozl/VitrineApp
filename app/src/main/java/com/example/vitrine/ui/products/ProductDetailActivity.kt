package com.example.vitrine.ui.products

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.bumptech.glide.Glide
import com.example.vitrine.R
import com.example.vitrine.data.api.ApiClient
import com.example.vitrine.data.model.AddToCartRequest
import com.example.vitrine.databinding.ActivityProductBinding
import com.example.vitrine.ui.auth.LoginActivity
import com.example.vitrine.utils.SessionManager
import com.example.vitrine.utils.showApiError
import kotlinx.coroutines.launch
import java.io.IOException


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

        binding.addToCart.setOnClickListener {
            addToCart(id)
        }

    }

    private fun addToCart(productId: String) {
        val token = SessionManager(this).getAccessToken()
        if (token == null) {
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
            return
        }
        val bearerToken = "Bearer $token"

        lifecycleScope.launch {
            try {
                // we need the cart_id first
                val cartResponse = ApiClient.service.getCart(bearerToken, mapOf())
                val cart = cartResponse.body()
                if (cartResponse.isSuccessful && cart != null) {
                    // check if the product is already in the cart
                    var alreadyInCart = false
                    for (item in cart.items) {
                        if (item.product_id == productId) {
                            alreadyInCart = true
                        }
                    }

                    if (alreadyInCart) {
                        Toast.makeText(this@ProductDetailActivity, "Already in cart, change the quantity from the cart", Toast.LENGTH_SHORT).show()
                    } else {
                        val response = ApiClient.service.addToCart(bearerToken, AddToCartRequest(cart.cart_id, productId, 1))
                        if (response.isSuccessful) {
                            Toast.makeText(this@ProductDetailActivity, "Added to cart", Toast.LENGTH_SHORT).show()
                        } else {
                            showApiError(this@ProductDetailActivity, response.code(), response.errorBody()?.string())
                        }
                    }
                } else {
                    showApiError(this@ProductDetailActivity, cartResponse.code(), cartResponse.errorBody()?.string())
                }
            } catch (e: IOException) {
                Toast.makeText(this@ProductDetailActivity, "No internet connection", Toast.LENGTH_SHORT).show()
            }
        }
    }
}