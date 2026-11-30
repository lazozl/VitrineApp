package com.example.vitrine.ui.cart

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.vitrine.data.api.ApiClient
import com.example.vitrine.data.model.CartItem
import com.example.vitrine.data.model.QuantityRequest
import com.example.vitrine.databinding.ActivityCartBinding
import com.example.vitrine.ui.auth.LoginActivity
import com.example.vitrine.ui.orders.OrdersActivity
import com.example.vitrine.utils.SessionManager
import com.example.vitrine.utils.showApiError
import kotlinx.coroutines.launch
import java.io.IOException

class CartActivity : AppCompatActivity() {
    private lateinit var binding: ActivityCartBinding
    private lateinit var adapter: CartAdapter
    private var bearerToken = ""
    private var cartId = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityCartBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val token = SessionManager(this).getAccessToken()
        if (token == null) {
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
            return
        }
        bearerToken = "Bearer $token"

        adapter = CartAdapter(emptyList(),
            onPlusClick = { item -> updateQuantity(item, item.quantity + 1) },
            onMinusClick = { item ->
                // the API does not accept 0, so use Remove instead
                if (item.quantity > 1) {
                    updateQuantity(item, item.quantity - 1)
                } else {
                    Toast.makeText(this, "Use Remove to delete the item", Toast.LENGTH_SHORT).show()
                }
            },
            onRemoveClick = { item -> removeItem(item) })
        binding.rvCart.layoutManager = LinearLayoutManager(this)
        binding.rvCart.adapter = adapter

        binding.btnSubmitOrder.setOnClickListener {
            submitOrder()
        }

        binding.btnClearCart.setOnClickListener {
            clearCart()
        }

        loadCart()
    }

    private fun loadCart() {
        binding.progressBar.visibility = View.VISIBLE
        lifecycleScope.launch {
            try {
                val response = ApiClient.service.getCart(bearerToken, mapOf())
                binding.progressBar.visibility = View.GONE
                val cart = response.body()
                if (response.isSuccessful && cart != null) {
                    adapter.updateList(cart.items)
                    cartId = cart.cart_id
                    binding.tvTotal.text = "Total: ${cart.total_price} SAR"

                    if (cart.items.isEmpty()) {
                        binding.tvEmpty.visibility = View.VISIBLE
                    } else {
                        binding.tvEmpty.visibility = View.GONE
                    }
                } else {
                    showApiError(this@CartActivity, response.code(), response.errorBody()?.string())
                }
            } catch (e: IOException) {
                binding.progressBar.visibility = View.GONE
                Toast.makeText(this@CartActivity, "No internet connection", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun updateQuantity(item: CartItem, quantity: Int) {
        lifecycleScope.launch {
            try {
                val response = ApiClient.service.updateCartItem(bearerToken, "eq.${item.item_id}", QuantityRequest(quantity))
                if (response.isSuccessful) {
                    loadCart()
                } else {
                    showApiError(this@CartActivity, response.code(), response.errorBody()?.string())
                }
            } catch (e: IOException) {
                Toast.makeText(this@CartActivity, "No internet connection", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun removeItem(item: CartItem) {
        lifecycleScope.launch {
            try {
                val response = ApiClient.service.removeCartItem(bearerToken, "eq.${item.item_id}")
                if (response.isSuccessful) {
                    loadCart()
                } else {
                    showApiError(this@CartActivity, response.code(), response.errorBody()?.string())
                }
            } catch (e: IOException) {
                Toast.makeText(this@CartActivity, "No internet connection", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun clearCart() {
        lifecycleScope.launch {
            try {
                val response = ApiClient.service.clearCart(bearerToken, "eq.$cartId")
                if (response.isSuccessful) {
                    loadCart()
                } else {
                    showApiError(this@CartActivity, response.code(), response.errorBody()?.string())
                }
            } catch (e: IOException) {
                Toast.makeText(this@CartActivity, "No internet connection", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun submitOrder() {
        binding.progressBar.visibility = View.VISIBLE
        lifecycleScope.launch {
            try {
                val response = ApiClient.service.submitOrder(bearerToken, mapOf())
                binding.progressBar.visibility = View.GONE
                if (response.isSuccessful) {
                    Toast.makeText(this@CartActivity, "Order submitted!", Toast.LENGTH_LONG).show()
                    startActivity(Intent(this@CartActivity, OrdersActivity::class.java))
                    finish()
                } else {
                    // CART_EMPTY / PRODUCT_UNAVAILABLE alerts from the API guide
                    showApiError(this@CartActivity, response.code(), response.errorBody()?.string())
                }
            } catch (e: IOException) {
                binding.progressBar.visibility = View.GONE
                Toast.makeText(this@CartActivity, "No internet connection", Toast.LENGTH_SHORT).show()
            }
        }
    }
}
