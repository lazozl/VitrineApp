package com.example.vitrine.ui.orders

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.vitrine.data.api.ApiClient
import com.example.vitrine.databinding.ActivityOrdersBinding
import com.example.vitrine.ui.auth.LoginActivity
import com.example.vitrine.utils.SessionManager
import com.example.vitrine.utils.showApiError
import kotlinx.coroutines.launch
import java.io.IOException

class OrdersActivity : AppCompatActivity() {
    private lateinit var binding: ActivityOrdersBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityOrdersBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.back.setOnClickListener {
            finish()
        }

        val token = SessionManager(this).getAccessToken()
        if (token == null) {
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
            return
        }

        val adapter = OrderAdapter(emptyList()) { order ->
            val intent = Intent(this, OrderDetailActivity::class.java)
            intent.putExtra("ORDER_ID", order.id)
            startActivity(intent)
        }
        binding.rvOrders.layoutManager = LinearLayoutManager(this)
        binding.rvOrders.adapter = adapter

        binding.progressBar.visibility = View.VISIBLE
        lifecycleScope.launch {
            try {
                val response = ApiClient.service.getOrders("Bearer $token")
                binding.progressBar.visibility = View.GONE
                val orders = response.body()
                if (response.isSuccessful && orders != null) {
                    adapter.updateList(orders)
                    if (orders.isEmpty()) {
                        binding.tvEmpty.visibility = View.VISIBLE
                    }
                } else {
                    showApiError(this@OrdersActivity, response.code(), response.errorBody()?.string())
                }
            } catch (e: IOException) {
                binding.progressBar.visibility = View.GONE
                Toast.makeText(this@OrdersActivity, "No internet connection", Toast.LENGTH_SHORT).show()
            }
        }
    }
}
