package com.example.vitrine

import android.content.Intent
import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.vitrine.databinding.ActivityMainBinding
import com.example.vitrine.ui.auth.LoginActivity
import com.example.vitrine.ui.cart.CartActivity
import com.example.vitrine.ui.home.HomeActivity
import com.example.vitrine.ui.orders.OrdersActivity
import com.example.vitrine.ui.profile.ProfileActivity
import com.example.vitrine.utils.SessionManager

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (SessionManager(this).getSession() == null) {
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
            return
        }

        enableEdgeToEdge()
        val binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }
        binding.openProfile.setOnClickListener {
            startActivity(Intent(this, ProfileActivity::class.java))
        }
        binding.openHome.setOnClickListener {
            startActivity(Intent(this, HomeActivity::class.java))
        }
        binding.openCart.setOnClickListener {
            startActivity(Intent(this, CartActivity::class.java))
        }
        binding.openOrders.setOnClickListener {
            startActivity(Intent(this, OrdersActivity::class.java))
        }
    }
}
