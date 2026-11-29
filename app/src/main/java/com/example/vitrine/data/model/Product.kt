package com.example.vitrine.data.model

data class Product(
    val id : String,
    val category_id : String,
    val name : String,
    val description : String?,
    val image_url: String?,
    val price: Double,
    val is_available: Boolean,
    val category: CategoryInfo?
)
data class CategoryInfo(
    val name : String
)