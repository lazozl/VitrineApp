package com.example.vitrine.data.api

import com.example.vitrine.data.model.AddFavoriteRequest
import com.example.vitrine.data.model.CategoryDto
import com.example.vitrine.data.model.FavoriteRowDto
import com.example.vitrine.data.model.ProductDto
import com.example.vitrine.data.model.SupabaseAuthRequest
import com.example.vitrine.data.model.SupabaseAuthResponse
import com.example.vitrine.data.model.VitrineDto
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Headers
import retrofit2.http.POST
import retrofit2.http.Query

interface SearchFavoritesApiService {

    @POST("auth/v1/token?grant_type=password")
    suspend fun login(
        @Body request: SupabaseAuthRequest
    ): Response<SupabaseAuthResponse>

    @GET("rest/v1/vitrines")
    suspend fun getVitrines(
        @Query("select") select: String = "*"
    ): Response<List<VitrineDto>>

    @GET("rest/v1/categories")
    suspend fun getCategories(
        @Query("is_active") isActive: String = "eq.true",
        @Query("order") order: String = "name.asc"
    ): Response<List<CategoryDto>>

    @GET("rest/v1/products")
    suspend fun searchProducts(
        @Query("select") select: String = "*,category:categories(name)",
        @Query("name") nameFilter: String? = null,
        @Query("group_id") groupIdFilter: String? = null,
        @Query("category_id") categoryIdFilter: String? = null,
        @Query("price") priceFilters: List<String>? = null,
        @Query("is_available") availableFilter: String? = null,
        @Query("order") order: String = "created_at.desc"
    ): Response<List<ProductDto>>

    @GET("rest/v1/favorites")
    suspend fun getFavorites(
        @Query("select") select: String = "id,product:products(*)"
    ): Response<List<FavoriteRowDto>>

    @Headers("Prefer: return=representation")
    @POST("rest/v1/favorites")
    suspend fun addFavorite(
        @Body request: AddFavoriteRequest
    ): Response<List<FavoriteRowDto>>

    @DELETE("rest/v1/favorites")
    suspend fun removeFavorite(
        @Query("product_id") productIdFilter: String
    ): Response<Unit>
}
