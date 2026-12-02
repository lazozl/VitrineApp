package com.example.vitrine

import android.content.Intent
import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.commit
import com.example.vitrine.databinding.ActivityMainBinding
import com.example.vitrine.ui.auth.LoginActivity
import com.example.vitrine.ui.cart.CartActivity
import com.example.vitrine.ui.favorites.FavoritesFragment
import com.example.vitrine.ui.home.HomeActivity
import com.example.vitrine.ui.orders.OrdersActivity
import com.example.vitrine.ui.profile.ProfileActivity
import com.example.vitrine.ui.search.SearchFragment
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
        val updateScreen = {
            val showingSection = supportFragmentManager.backStackEntryCount > 0
            binding.mainMenu.isVisible = !showingSection
            binding.mainSection.isVisible = showingSection
        }
        supportFragmentManager.addOnBackStackChangedListener { updateScreen() }
        updateScreen()
        binding.openSearch.setOnClickListener { openSection(SearchFragment::class.java) }
        binding.openFavorites.setOnClickListener { openSection(FavoritesFragment::class.java) }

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
    private fun openSection(fragment: Class<out Fragment>) {
        supportFragmentManager.commit {
            setReorderingAllowed(true)
            replace(R.id.main_section, fragment, null)
            addToBackStack(null)
        }
    }
}
