package com.example.vitrine.data.model

data class Category(
    val id : String,
    val group_id : String,
    val name : String,
    val description : String?,
    val is_active : Boolean
)
