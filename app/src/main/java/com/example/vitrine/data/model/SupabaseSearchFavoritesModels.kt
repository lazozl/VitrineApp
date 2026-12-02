package com.example.vitrine.data.model

import com.google.gson.annotations.SerializedName

data class SupabaseAuthRequest(
    @SerializedName("email") val email: String,
    @SerializedName("password") val password: String
)

data class SupabaseAuthResponse(
    @SerializedName("access_token") val accessToken: String,
    @SerializedName("token_type") val tokenType: String? = null
)

data class VitrineDto(
    @SerializedName("id") val id: String,
    @SerializedName("group_id") val groupId: String? = null,
    @SerializedName("name") val name: String,
    @SerializedName("description") val description: String? = null,
    @SerializedName("logo_url") val logoUrl: String? = null,
    @SerializedName("contact_phone") val contactPhone: String? = null,
    @SerializedName("contact_email") val contactEmail: String? = null,
    @SerializedName("address") val address: String? = null,
    @SerializedName("is_active") val isActive: Boolean = true
)

data class CategoryDto(
    @SerializedName("id") val id: String,
    @SerializedName("group_id") val groupId: String? = null,
    @SerializedName("name") val name: String,
    @SerializedName("description") val description: String? = null,
    @SerializedName("is_active") val isActive: Boolean = true
)

data class CategoryNameDto(
    @SerializedName("name") val name: String
)

data class ProductDto(
    @SerializedName("id") val id: String,
    @SerializedName("category_id") val categoryId: String? = null,
    @SerializedName("vitrine_id") val vitrineId: String? = null,
    @SerializedName("group_id") val groupId: String? = null,
    @SerializedName("name") val name: String,
    @SerializedName("description") val description: String? = null,
    @SerializedName("image_url") val imageUrl: String? = null,
    @SerializedName("price") val price: Double,
    @SerializedName("is_available") val isAvailable: Boolean = true,
    @SerializedName("category") val category: CategoryNameDto? = null,
    val resolvedCategoryName: String = "",
    val resolvedVitrineName: String = "",
    val isFavorite: Boolean = false
)

data class FavoriteRowDto(
    @SerializedName("id") val id: String? = null,
    @SerializedName("product_id") val productId: String? = null,
    @SerializedName("product") val product: ProductDto? = null
)

data class AddFavoriteRequest(
    @SerializedName("product_id") val productId: String
)

enum class AvailabilityFilter {
    ALL,
    AVAILABLE,
    UNAVAILABLE
}

data class SearchFilterState(
    val query: String = "",
    val vitrineId: String? = null,
    val vitrineGroupId: String? = null,
    val vitrineName: String? = null,
    val categoryId: String? = null,
    val categoryName: String? = null,
    val minPrice: Double? = null,
    val maxPrice: Double? = null,
    val availability: AvailabilityFilter = AvailabilityFilter.ALL
) {
    fun hasActiveFilters(): Boolean {
        return vitrineId != null ||
            categoryId != null ||
            minPrice != null ||
            maxPrice != null ||
            availability != AvailabilityFilter.ALL
    }
}
