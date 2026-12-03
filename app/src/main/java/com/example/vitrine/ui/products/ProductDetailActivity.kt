package com.example.vitrine.ui.products

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.core.view.updatePadding
import androidx.lifecycle.lifecycleScope
import com.bumptech.glide.Glide
import com.example.vitrine.R
import com.example.vitrine.data.api.ApiClient
import com.example.vitrine.data.model.AddToCartRequest
import com.example.vitrine.data.model.QuantityRequest
import com.example.vitrine.data.repository.SearchFavoritesRepository
import com.example.vitrine.databinding.ActivityProductBinding
import com.example.vitrine.ui.auth.LoginActivity
import com.example.vitrine.utils.SessionManager
import com.example.vitrine.utils.showApiError
import kotlinx.coroutines.launch
import java.io.IOException

class ProductDetailActivity : AppCompatActivity() {
    private lateinit var binding: ActivityProductBinding
    private lateinit var sessionManager: SessionManager
    private var productId = ""
    private var unitPrice = 0.0
    private var canAddToCart = false
    private var selectedQuantity = 1
    private var quantityInCart: Int? = null
    private var cartBusy = false
    private var favoriteBusy = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityProductBinding.inflate(layoutInflater)
        setContentView(binding.root)
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout())
            view.updatePadding(left = bars.left, top = bars.top, right = bars.right, bottom = bars.bottom)
            insets
        }
        binding.productToolbar.setNavigationOnClickListener { finish() }

        sessionManager = SessionManager(this)
        selectedQuantity = savedInstanceState?.getInt(SELECTED_QUANTITY, 1) ?: 1
        productId = intent.getStringExtra("PRODUCT_ID").orEmpty()
        val name = intent.getStringExtra("PRODUCT_NAME") ?: ""
        val description = intent.getStringExtra("PRODUCT_DESCRIPTION") ?: "No description available"
        unitPrice = intent.getDoubleExtra("PRODUCT_PRICE", 0.0)
        val imageUrl = intent.getStringExtra("PRODUCT_IMAGE")
        val categoryName = intent.getStringExtra("PRODUCT_CATEGORY") ?: "General"
        val isAvailable = intent.getBooleanExtra("PRODUCT_AVAILABLE", false)

        binding.productName.text = name
        binding.productDescription.text = description
        binding.productCategory.text = categoryName
        binding.productPrice.text = getString(R.string.sf_currency_format, unitPrice)
        Glide.with(this)
            .load(imageUrl)
            .placeholder(R.drawable.ic_sf_placeholder)
            .error(R.drawable.ic_sf_placeholder)
            .into(binding.productImage)

        binding.productAvailability.setText(if (isAvailable) R.string.sf_available else R.string.sf_unavailable)
        val availabilityColor = if (isAvailable) R.color.secondary_green else R.color.error_red
        binding.productAvailability.setTextColor(ContextCompat.getColor(this, availabilityColor))

        canAddToCart = isAvailable && productId.isNotBlank()
        binding.decreaseQuantity.setOnClickListener { changeQuantity(-1) }
        binding.increaseQuantity.setOnClickListener { changeQuantity(1) }
        binding.addToCart.setOnClickListener { saveCartQuantity(selectedQuantity) }
        renderQuantity()

        SearchFavoritesRepository.syncTokenFromSession(this)
        binding.addToFavorite.isEnabled = productId.isNotBlank()
        SearchFavoritesRepository.favoriteIds.observe(this) { ids ->
            val isFav = ids.contains(productId)
            binding.addToFavorite.text = if (isFav) "Remove from Favorites" else "Add to Favorites"
        }
        binding.addToFavorite.setOnClickListener { toggleFavorite() }
    }

    override fun onResume() {
        super.onResume()
        if (!canAddToCart) return
        val token = sessionManager.getAccessToken() ?: return
        withCartRequest(showNetworkError = false) {
            val response = ApiClient.service.getCart("Bearer $token", emptyMap())
            val cart = response.body()
            if (response.isSuccessful && cart != null) {
                quantityInCart = cart.items.firstOrNull { it.product_id == productId }?.quantity
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putInt(SELECTED_QUANTITY, selectedQuantity)
        super.onSaveInstanceState(outState)
    }

    private fun toggleFavorite() {
        if (productId.isBlank() || favoriteBusy) return
        if (sessionManager.getAccessToken() == null) {
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
            return
        }

        SearchFavoritesRepository.syncTokenFromSession(this)
        favoriteBusy = true
        binding.addToFavorite.isEnabled = false
        lifecycleScope.launch {
            try {
                SearchFavoritesRepository.toggleFavorite(productId)
                    .onSuccess { isFav ->
                        val message = if (isFav) "Added to favorites" else "Removed from favorites"
                        Toast.makeText(this@ProductDetailActivity, message, Toast.LENGTH_SHORT).show()
                    }
                    .onFailure { error ->
                        Toast.makeText(
                            this@ProductDetailActivity,
                            error.message ?: "Failed to update favorite",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
            } finally {
                favoriteBusy = false
                binding.addToFavorite.isEnabled = productId.isNotBlank()
            }
        }
    }

    private fun changeQuantity(delta: Int) {
        val savedQuantity = quantityInCart
        val quantity = savedQuantity ?: selectedQuantity
        val updated = (quantity.toLong() + delta).coerceIn(1, Int.MAX_VALUE.toLong()).toInt()
        if (updated == quantity) return
        if (savedQuantity == null) {
            selectedQuantity = updated
            renderQuantity()
        } else {
            saveCartQuantity(updated)
        }
    }

    private fun renderQuantity() {
        val savedQuantity = quantityInCart
        val quantity = savedQuantity ?: selectedQuantity
        val editable = canAddToCart && !cartBusy
        binding.quantityControls.isVisible = canAddToCart
        binding.quantityLabel.setText(
            if (savedQuantity == null) R.string.product_quantity else R.string.product_quantity_in_cart,
        )
        binding.productQuantity.text = quantity.toString()
        binding.productSubtotal.text = getString(R.string.product_subtotal, unitPrice * quantity)
        binding.decreaseQuantity.isEnabled = editable && quantity > 1
        binding.increaseQuantity.isEnabled = editable && quantity < Int.MAX_VALUE
        binding.addToCart.isVisible = savedQuantity == null
        binding.addToCart.isEnabled = editable
        binding.cartProgress.isVisible = cartBusy
    }

    private fun saveCartQuantity(quantity: Int) {
        val token = sessionManager.getAccessToken()
        if (token == null) {
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
            return
        }

        withCartRequest {
            val api = ApiClient.service
            val bearerToken = "Bearer $token"
            val cartResponse = api.getCart(bearerToken, emptyMap())
            val cart = cartResponse.body()
            if (!cartResponse.isSuccessful || cart == null) {
                showApiError(this, cartResponse.code(), cartResponse.errorBody()?.string())
                return@withCartRequest
            }

            val existingItem = cart.items.firstOrNull { it.product_id == productId }
            if (existingItem?.quantity != quantityInCart) {
                quantityInCart = existingItem?.quantity
                return@withCartRequest
            }
            if (existingItem?.quantity == quantity) {
                quantityInCart = quantity
                return@withCartRequest
            }
            val response = if (existingItem == null) {
                api.addToCart(bearerToken, AddToCartRequest(cart.cart_id, productId, quantity))
            } else {
                api.updateCartItem(bearerToken, "eq.${existingItem.item_id}", QuantityRequest(quantity))
            }

            if (response.isSuccessful) {
                quantityInCart = quantity
                if (existingItem == null) {
                    Toast.makeText(this, R.string.product_added_to_cart, Toast.LENGTH_SHORT).show()
                }
            } else {
                quantityInCart = existingItem?.quantity
                showApiError(this, response.code(), response.errorBody()?.string())
            }
        }
    }

    private fun withCartRequest(showNetworkError: Boolean = true, request: suspend () -> Unit) {
        if (cartBusy) return
        cartBusy = true
        renderQuantity()
        lifecycleScope.launch {
            try {
                request()
            } catch (e: IOException) {
                if (showNetworkError) {
                    Toast.makeText(this@ProductDetailActivity, R.string.sf_network_error, Toast.LENGTH_SHORT).show()
                }
            } finally {
                cartBusy = false
                renderQuantity()
            }
        }
    }

    companion object {
        private const val SELECTED_QUANTITY = "selectedQuantity"
    }
}