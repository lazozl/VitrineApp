package com.example.vitrine.ui.home

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.bumptech.glide.Glide
import com.example.vitrine.R
import com.example.vitrine.data.api.ApiClient
import com.example.vitrine.ui.auth.LoginActivity
import com.example.vitrine.utils.SessionManager
import com.example.vitrine.databinding.ActivityHomeBinding
import com.example.vitrine.ui.products.ProductDetailActivity
import kotlinx.coroutines.launch
import java.io.IOException
import kotlin.coroutines.cancellation.CancellationException

class HomeActivity : AppCompatActivity() {
    private lateinit var binding: ActivityHomeBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityHomeBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.back.setOnClickListener {
            finish()
        }

        val categoryAdapter = CategoryAdapter(emptyList())
        val rvCategory = binding.rvCategories
        rvCategory.layoutManager = LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false)
        rvCategory.adapter = categoryAdapter

        val productAdapter = ProductAdapter(emptyList()){ product ->
            val intent = Intent(this, ProductDetailActivity::class.java)
            intent.putExtra("PRODUCT_ID", product.id)
            intent.putExtra("PRODUCT_NAME", product.name)
            intent.putExtra("PRODUCT_DESCRIPTION", product.description)
            intent.putExtra("PRODUCT_PRICE", product.price)
            intent.putExtra("PRODUCT_IMAGE", product.image_url)
            intent.putExtra("PRODUCT_CATEGORY", product.category?.name ?: "General")
            intent.putExtra("PRODUCT_AVAILABLE", product.is_available)
            startActivity(intent)
        }
        val rvProduct = binding.rvProducts
        rvProduct.layoutManager = LinearLayoutManager(this, LinearLayoutManager.VERTICAL, false)
        rvProduct.adapter = productAdapter

        binding.btnRetry.setOnClickListener {
            recreate()
        }

        val sessionManager = SessionManager(this)
        val token = sessionManager.getAccessToken()

        if (token == null) {
            val intent = Intent(this, LoginActivity::class.java)
            startActivity(intent)
            finish()
            return
        }

        val bearerToken = "Bearer $token"

        lifecycleScope.launch {
            binding.progressBar.visibility = View.VISIBLE
            try {
                val vitrineResponse = ApiClient.service.getVitrine(bearerToken)
                if (vitrineResponse.isSuccessful) {
                    val vitrine = vitrineResponse.body()?.firstOrNull()

                    if (vitrine != null) {
                        binding.vitrineName.setText(vitrine.name)
                        binding.vitrineDescription.setText(vitrine.description)
                        binding.vitrineContact.setText(vitrine.contact_phone)
                        binding.vitrineEmail.setText(vitrine.contact_email)
                        binding.vitrineAddress.setText(vitrine.address)
                        Glide.with(this@HomeActivity)
                            .load(vitrine.logo_url)
                            .placeholder(R.drawable.ic_launcher_background)
                            .error(R.drawable.ic_launcher_background)
                            .into(binding.vitrineLogo)

                        if (vitrine.is_active) {
                            binding.vitrineStatus.setText("Open")
                            binding.vitrineStatus.setTextColor(
                                ContextCompat.getColor(
                                    this@HomeActivity,
                                    R.color.secondary_green
                                )
                            )
                        }
                        else {
                            binding.vitrineStatus.setText("Closed")
                            binding.vitrineStatus.setTextColor(
                                ContextCompat.getColor(
                                    this@HomeActivity,
                                    R.color.error_red
                                )
                            )
                        }
                    }
                }

                else if (vitrineResponse.code() == 401) {
                    Toast.makeText(
                        this@HomeActivity,
                        "Session expired, please login again.",
                        Toast.LENGTH_SHORT
                    ).show()
                    sessionManager.clearSession()
                    val intent = Intent(this@HomeActivity, LoginActivity::class.java)
                    startActivity(intent)
                    finish()
                    return@launch
                }

                else {
                    Toast.makeText(
                        this@HomeActivity,
                        "Failed to load store info.",
                        Toast.LENGTH_SHORT
                    ).show()
                }

                val categoriesResponse = ApiClient.service.getCategories(bearerToken)

                if (categoriesResponse.isSuccessful) {
                    val categories = categoriesResponse.body()
                    if (categories != null)
                        categoryAdapter.updateList(categories)
                }

                else if (categoriesResponse.code() == 401) {
                    Toast.makeText(
                        this@HomeActivity,
                        "Session expired, please login again.",
                        Toast.LENGTH_SHORT
                    ).show()
                    sessionManager.clearSession()
                    val intent = Intent(this@HomeActivity, LoginActivity::class.java)
                    startActivity(intent)
                    finish()
                    return@launch
                }

                else {
                    Toast.makeText(
                        this@HomeActivity,
                        "Failed to load categories.",
                        Toast.LENGTH_SHORT
                    ).show()
                }

                val productsResponse = ApiClient.service.getProducts(bearerToken)

                if (productsResponse.isSuccessful) {
                    val products = productsResponse.body()
                    if (products != null){
                        productAdapter.updateList(products)

                        if (products.isEmpty()) {
                            binding.tvEmpty.visibility = View.VISIBLE
                        }

                        else {
                            binding.tvEmpty.visibility = View.GONE
                        }
                    }
                }

                else if (productsResponse.code() == 401) {
                    Toast.makeText(
                        this@HomeActivity,
                        "Session expired, please login again.",
                        Toast.LENGTH_SHORT
                    ).show()
                    sessionManager.clearSession()
                    val intent = Intent(this@HomeActivity, LoginActivity::class.java)
                    startActivity(intent)
                    finish()
                    return@launch
                }

                else {
                    Toast.makeText(
                        this@HomeActivity,
                        "Failed to load products.",
                        Toast.LENGTH_SHORT
                    ).show()
                }

            }
            catch (e: CancellationException) {
                throw e
            }
            catch (e: IOException) {
                Toast.makeText(this@HomeActivity, "No internet connection", Toast.LENGTH_SHORT).show()
                binding.btnRetry.visibility = View.VISIBLE
            }
            catch (e: Exception) {
                Toast.makeText(this@HomeActivity, "Some error happened.", Toast.LENGTH_SHORT).show()
            }
            finally {
                binding.progressBar.visibility = View.GONE
            }
        }
    }
}