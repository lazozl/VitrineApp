package com.example.vitrine.data.api

import com.example.vitrine.data.model.AddToCartRequest
import com.example.vitrine.data.model.AuthResponse
import com.example.vitrine.data.model.AuthUser
import com.example.vitrine.data.model.Cart
import com.example.vitrine.data.model.Category
import com.example.vitrine.data.model.LoginRequest
import com.example.vitrine.data.model.Order
import com.example.vitrine.data.model.OrderStatus
import com.example.vitrine.data.model.Product
import com.example.vitrine.data.model.QuantityRequest
import com.example.vitrine.data.model.RegisterRequest
import com.example.vitrine.data.model.RefreshRequest
import com.example.vitrine.data.model.UpdateProfileRequest
import com.example.vitrine.data.model.Vitrine
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Query

interface ApiService {

    @POST("auth/v1/token?grant_type=password")
    suspend fun login(@Body request: LoginRequest): Response<AuthResponse>

    @POST("auth/v1/signup")
    suspend fun register(@Body request: RegisterRequest): Response<AuthResponse>

    @POST("auth/v1/token?grant_type=refresh_token")
    suspend fun refresh(@Body request: RefreshRequest): Response<AuthResponse>

    @PUT("auth/v1/user")
    suspend fun updateProfile(
        @Header("Authorization") bearerToken: String,
        @Body request: UpdateProfileRequest
    ): Response<AuthUser>

    @GET("rest/v1/vitrines?select=*")
    suspend fun getVitrine (@Header("Authorization") bearerToken: String) : Response<List<Vitrine>>

    @GET("rest/v1/categories?is_active=eq.true&order=name.asc")
    suspend fun getCategories (@Header("Authorization") bearerToken: String) : Response<List<Category>>

    @GET("rest/v1/products?select=*,category:categories(name)&order=created_at.desc")
    suspend fun getProducts (@Header("Authorization") bearerToken: String) : Response<List<Product>>

    // Cart
    @POST("rest/v1/rpc/get_or_create_cart")
    suspend fun getCart(@Header("Authorization") bearerToken: String, @Body body: Map<String, String>): Response<Cart>

    @POST("rest/v1/cart_items")
    suspend fun addToCart(@Header("Authorization") bearerToken: String, @Body request: AddToCartRequest): Response<Unit>

    @PATCH("rest/v1/cart_items")
    suspend fun updateCartItem(@Header("Authorization") bearerToken: String, @Query("id") id: String, @Body request: QuantityRequest): Response<Unit>

    @DELETE("rest/v1/cart_items")
    suspend fun removeCartItem(@Header("Authorization") bearerToken: String, @Query("id") id: String): Response<Unit>

    @DELETE("rest/v1/cart_items")
    suspend fun clearCart(@Header("Authorization") bearerToken: String, @Query("cart_id") cartId: String): Response<Unit>

    // Orders
    @POST("rest/v1/rpc/submit_order")
    suspend fun submitOrder(@Header("Authorization") bearerToken: String, @Body body: Map<String, String>): Response<Unit>

    @GET("rest/v1/orders?order=created_at.desc&select=*,order_items(*)")
    suspend fun getOrders(@Header("Authorization") bearerToken: String): Response<List<Order>>

    @GET("rest/v1/orders?select=*,order_items(*)")
    suspend fun getOrder(@Header("Authorization") bearerToken: String, @Query("id") id: String): Response<List<Order>>

    @GET("rest/v1/orders?select=id,status,updated_at")
    suspend fun getOrderStatus(@Header("Authorization") bearerToken: String, @Query("id") id: String): Response<List<OrderStatus>>
}
