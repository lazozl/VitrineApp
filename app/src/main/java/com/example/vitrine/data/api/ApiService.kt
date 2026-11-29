package com.example.vitrine.data.api

import com.example.vitrine.data.model.Category
import com.example.vitrine.data.model.Product
import com.example.vitrine.data.model.Vitrine
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Header

interface ApiService {
    @GET("rest/v1/vitrines?select=*")
    suspend fun getVitrine (@Header("Authorization") bearerToken: String) : Response<List<Vitrine>>

    @GET("rest/v1/categories?is_active=eq.true&order=name.asc")
    suspend fun getCategories (@Header("Authorization") bearerToken: String) : Response<List<Category>>

    @GET("rest/v1/products?select=*,category:categories(name)&order=created_at.desc")
    suspend fun getProducts (@Header("Authorization") bearerToken: String) : Response<List<Product>>
}