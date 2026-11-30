package com.example.vitrine.ui.orders

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.vitrine.data.api.ApiClient
import com.example.vitrine.databinding.ActivityOrderDetailBinding
import com.example.vitrine.ui.auth.LoginActivity
import com.example.vitrine.utils.SessionManager
import com.example.vitrine.utils.showApiError
import kotlinx.coroutines.launch
import java.io.IOException

class OrderDetailActivity : AppCompatActivity() {
    private lateinit var binding: ActivityOrderDetailBinding
    private var bearerToken = ""
    private var orderId = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityOrderDetailBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val token = SessionManager(this).getAccessToken()
        if (token == null) {
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
            return
        }
        bearerToken = "Bearer $token"
        orderId = intent.getStringExtra("ORDER_ID") ?: ""

        binding.btnRefreshStatus.setOnClickListener {
            refreshStatus()
        }

        loadOrder()
    }

    // GET /orders/{id}
    private fun loadOrder() {
        binding.progressBar.visibility = View.VISIBLE
        lifecycleScope.launch {
            try {
                val response = ApiClient.service.getOrder(bearerToken, "eq.$orderId")
                binding.progressBar.visibility = View.GONE
                val orders = response.body()
                if (response.isSuccessful && orders != null && orders.isNotEmpty()) {
                    val order = orders[0]
                    binding.tvStatus.text = "Status: ${order.status}"
                    binding.tvTotal.text = "Total: ${order.total_amount} SAR"

                    var itemsText = ""
                    for (item in order.order_items) {
                        if (itemsText != "") {
                            itemsText += "\n"
                        }
                        itemsText += "${item.quantity} x ${item.product_name}  (${item.unit_price} SAR)  = ${item.subtotal} SAR"
                    }
                    binding.tvItems.text = itemsText
                } else if (response.isSuccessful) {
                    // empty array means the order was not found
                    binding.tvItems.text = "Order not found"
                } else {
                    showApiError(this@OrderDetailActivity, response.code(), response.errorBody()?.string())
                }
            } catch (e: IOException) {
                binding.progressBar.visibility = View.GONE
                Toast.makeText(this@OrderDetailActivity, "No internet connection", Toast.LENGTH_SHORT).show()
            }
        }
    }

    // GET /orders/{id}/status
    private fun refreshStatus() {
        binding.progressBar.visibility = View.VISIBLE
        lifecycleScope.launch {
            try {
                val response = ApiClient.service.getOrderStatus(bearerToken, "eq.$orderId")
                binding.progressBar.visibility = View.GONE
                val statuses = response.body()
                if (response.isSuccessful && statuses != null && statuses.isNotEmpty()) {
                    binding.tvStatus.text = "Status: ${statuses[0].status}"
                    Toast.makeText(this@OrderDetailActivity, "Status updated", Toast.LENGTH_SHORT).show()
                } else if (response.isSuccessful) {
                    Toast.makeText(this@OrderDetailActivity, "Order not found", Toast.LENGTH_SHORT).show()
                } else {
                    showApiError(this@OrderDetailActivity, response.code(), response.errorBody()?.string())
                }
            } catch (e: IOException) {
                binding.progressBar.visibility = View.GONE
                Toast.makeText(this@OrderDetailActivity, "No internet connection", Toast.LENGTH_SHORT).show()
            }
        }
    }
}
