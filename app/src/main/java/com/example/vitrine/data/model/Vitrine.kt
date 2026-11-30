package com.example.vitrine.data.model

data class Vitrine(
    val id: String,
    val group_id: String,
    val name: String,
    val description: String?,
    val logo_url: String?,
    val contact_phone: String?,
    val contact_email: String?,
    val address: String?,
    val is_active: Boolean
)