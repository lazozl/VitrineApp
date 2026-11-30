package com.example.vitrine.data.model

data class Order(
    val id: String,
    val status: String,
    val total_amount: Double,
    val created_at: String,
    val order_items: List<OrderItem>
)

data class OrderItem(
    val product_name: String,
    val unit_price: Double,
    val quantity: Int,
    val subtotal: Double
)

data class OrderStatus(
    val id: String,
    val status: String,
    val updated_at: String
)
