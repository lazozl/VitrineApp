package com.example.vitrine.data.api

import com.example.vitrine.data.model.AuthResponse
import com.example.vitrine.data.model.AuthUser
import com.example.vitrine.data.model.LoginRequest
import com.example.vitrine.data.model.RegisterRequest
import com.example.vitrine.data.model.RefreshRequest
import com.example.vitrine.data.model.UpdateProfileRequest
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.PUT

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
}
