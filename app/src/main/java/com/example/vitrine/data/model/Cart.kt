package com.example.vitrine.data.model

data class Cart(
    val cart_id: String,
    val total_price: Double,
    val items: List<CartItem>
)

data class CartItem(
    val item_id: String,
    val product_id: String,
    val name: String,
    val image_url: String?,
    val price: Double,
    val quantity: Int,
    val subtotal: Double
)

data class AddToCartRequest(
    val cart_id: String,
    val product_id: String,
    val quantity: Int
)

data class QuantityRequest(
    val quantity: Int
)
