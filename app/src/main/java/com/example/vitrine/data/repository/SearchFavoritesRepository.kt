package com.example.vitrine.data.repository

import android.content.Context
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import com.example.vitrine.data.api.SearchFavoritesApiService
import com.example.vitrine.data.api.SupabaseConfig
import com.example.vitrine.data.api.SupabaseSearchFavoritesClient
import com.example.vitrine.data.model.AddFavoriteRequest
import com.example.vitrine.data.model.AvailabilityFilter
import com.example.vitrine.data.model.CategoryDto
import com.example.vitrine.data.model.ProductDto
import com.example.vitrine.data.model.SearchFilterState
import com.example.vitrine.data.model.SupabaseAuthRequest
import com.example.vitrine.data.model.VitrineDto
import java.util.Locale

object SearchFavoritesRepository {

    private val api: SearchFavoritesApiService
        get() = SupabaseSearchFavoritesClient.apiService

    private val favoriteIdsSet = linkedSetOf<String>()
    private val _favoriteIds = MutableLiveData<Set<String>>(emptySet())
    val favoriteIds: LiveData<Set<String>> = _favoriteIds

    private val categoriesCache = mutableMapOf<String, String>()
    private val vitrinesCache = mutableMapOf<String, String>()

    fun syncTokenFromSession(context: Context) {
        runCatching {
            val clazz = Class.forName("com.example.vitrine.utils.SessionManager")
            val ctor = clazz.getConstructor(Context::class.java)
            val manager = ctor.newInstance(context.applicationContext)
            val method = clazz.getMethod("getAccessToken")
            val token = method.invoke(manager) as? String
            if (!token.isNullOrBlank()) {
                SupabaseConfig.accessToken = token
            }
        }
    }

    suspend fun ensureAuthenticated(): Result<Unit> {
        if (!SupabaseConfig.accessToken.isNullOrBlank()) {
            return Result.success(Unit)
        }
        return runCatching {
            val response = api.login(
                SupabaseAuthRequest(
                    email = SupabaseConfig.DEFAULT_TEST_EMAIL,
                    password = SupabaseConfig.DEFAULT_TEST_PASSWORD
                )
            )
            if (response.isSuccessful && response.body() != null) {
                SupabaseConfig.accessToken = response.body()!!.accessToken
            } else {
                throw ApiHttpException(response.code(), "Authentication failed (${response.code()})")
            }
        }
    }

    suspend fun getVitrines(): Result<List<VitrineDto>> {
        return runCatching {
            ensureAuthenticated().getOrThrow()
            val response = api.getVitrines()
            if (response.isSuccessful) {
                val list = response.body().orEmpty()
                vitrinesCache.clear()
                list.forEach { vitrine ->
                    vitrinesCache[vitrine.id] = vitrine.name
                    vitrine.groupId?.let { vitrinesCache[it] = vitrine.name }
                }
                list
            } else {
                throw ApiHttpException(response.code(), "Failed to load vitrines (${response.code()})")
            }
        }
    }

    suspend fun getCategories(): Result<List<CategoryDto>> {
        return runCatching {
            ensureAuthenticated().getOrThrow()
            val response = api.getCategories()
            if (response.isSuccessful) {
                val list = response.body().orEmpty()
                categoriesCache.clear()
                list.forEach { category ->
                    categoriesCache[category.id] = category.name
                }
                list
            } else {
                throw ApiHttpException(response.code(), "Failed to load categories (${response.code()})")
            }
        }
    }

    suspend fun searchProducts(filter: SearchFilterState): Result<List<ProductDto>> {
        return runCatching {
            ensureAuthenticated().getOrThrow()
            if (favoriteIdsSet.isEmpty()) {
                syncFavoriteIdsSilently()
            }
            if (categoriesCache.isEmpty()) {
                getCategories()
            }
            if (vitrinesCache.isEmpty()) {
                getVitrines()
            }

            val trimmedQuery = filter.query.trim().replace("*", "")
            val nameParam = if (trimmedQuery.isNotEmpty()) "ilike.*$trimmedQuery*" else null
            val categoryIdParam = filter.categoryId?.let { "eq.$it" }
            val availableParam = when (filter.availability) {
                AvailabilityFilter.ALL -> null
                AvailabilityFilter.AVAILABLE -> "eq.true"
                AvailabilityFilter.UNAVAILABLE -> "eq.false"
            }

            val minVal = filter.minPrice
            val maxVal = filter.maxPrice
            val singlePriceParam: String?
            val combinedAndParam: String?
            if (minVal != null && maxVal != null) {
                singlePriceParam = null
                combinedAndParam = "(price.gte.${formatPriceParam(minVal)},price.lte.${formatPriceParam(maxVal)})"
            } else if (minVal != null) {
                singlePriceParam = "gte.${formatPriceParam(minVal)}"
                combinedAndParam = null
            } else if (maxVal != null) {
                singlePriceParam = "lte.${formatPriceParam(maxVal)}"
                combinedAndParam = null
            } else {
                singlePriceParam = null
                combinedAndParam = null
            }

            val response = api.searchProducts(
                nameFilter = nameParam,
                categoryIdFilter = categoryIdParam,
                priceFilter = singlePriceParam,
                andFilter = combinedAndParam,
                availableFilter = availableParam
            )

            if (response.isSuccessful) {
                response.body().orEmpty()
                    .map { enrichProduct(it) }
                    .filter { product -> matchesFilterLocally(product, filter) }
            } else {
                throw ApiHttpException(response.code(), "Search failed (${response.code()})")
            }
        }
    }

    suspend fun getFavorites(): Result<List<ProductDto>> {
        return runCatching {
            ensureAuthenticated().getOrThrow()
            if (categoriesCache.isEmpty()) {
                getCategories()
            }
            if (vitrinesCache.isEmpty()) {
                getVitrines()
            }

            val response = api.getFavorites()
            if (response.isSuccessful) {
                val rows = response.body().orEmpty()
                val products = rows.mapNotNull { it.product }
                favoriteIdsSet.clear()
                favoriteIdsSet.addAll(products.map { it.id })
                _favoriteIds.postValue(favoriteIdsSet.toSet())
                products.map { enrichProduct(it, forceFavorite = true) }
            } else {
                throw ApiHttpException(response.code(), "Failed to load favorites (${response.code()})")
            }
        }
    }

    suspend fun toggleFavorite(productId: String): Result<Boolean> {
        val currentlyFavorite = favoriteIdsSet.contains(productId)
        return if (currentlyFavorite) {
            removeFavorite(productId).map { false }
        } else {
            addFavorite(productId).map { true }
        }
    }

    suspend fun addFavorite(productId: String): Result<Unit> {
        val wasPresent = favoriteIdsSet.contains(productId)
        favoriteIdsSet.add(productId)
        _favoriteIds.postValue(favoriteIdsSet.toSet())

        return runCatching {
            ensureAuthenticated().getOrThrow()
            val response = api.addFavorite(AddFavoriteRequest(productId))
            if (!response.isSuccessful && response.code() != 409) {
                throw ApiHttpException(response.code(), "Could not add to favorites (${response.code()})")
            }
        }.onFailure {
            if (!wasPresent) {
                favoriteIdsSet.remove(productId)
                _favoriteIds.postValue(favoriteIdsSet.toSet())
            }
        }
    }

    suspend fun removeFavorite(productId: String): Result<Unit> {
        val wasPresent = favoriteIdsSet.remove(productId)
        _favoriteIds.postValue(favoriteIdsSet.toSet())

        return runCatching {
            ensureAuthenticated().getOrThrow()
            val response = api.removeFavorite("eq.$productId")
            if (!response.isSuccessful) {
                throw ApiHttpException(response.code(), "Could not remove from favorites (${response.code()})")
            }
        }.onFailure {
            if (wasPresent) {
                favoriteIdsSet.add(productId)
                _favoriteIds.postValue(favoriteIdsSet.toSet())
            }
        }
    }

    private fun matchesFilterLocally(product: ProductDto, filter: SearchFilterState): Boolean {
        val q = filter.query.trim().lowercase(Locale.ROOT)
        val matchesQuery = q.isEmpty() ||
            product.name.lowercase(Locale.ROOT).contains(q) ||
            (product.description?.lowercase(Locale.ROOT)?.contains(q) == true) ||
            product.resolvedCategoryName.lowercase(Locale.ROOT).contains(q)

        val matchesVitrine = filter.vitrineId == null || (
            (product.vitrineId == null && product.groupId == null) ||
                (product.vitrineId != null && product.vitrineId == filter.vitrineId) ||
                (product.groupId != null && filter.vitrineGroupId != null && product.groupId == filter.vitrineGroupId)
            )

        val matchesCategory = filter.categoryId == null || product.categoryId == filter.categoryId
        val matchesMin = filter.minPrice == null || product.price >= filter.minPrice
        val matchesMax = filter.maxPrice == null || product.price <= filter.maxPrice
        val matchesAvailability = when (filter.availability) {
            AvailabilityFilter.ALL -> true
            AvailabilityFilter.AVAILABLE -> product.isAvailable
            AvailabilityFilter.UNAVAILABLE -> !product.isAvailable
        }

        return matchesQuery && matchesVitrine && matchesCategory &&
            matchesMin && matchesMax && matchesAvailability
    }

    private fun formatPriceParam(value: Double): String {
        return if (value % 1.0 == 0.0) {
            value.toLong().toString()
        } else {
            String.format(Locale.US, "%.2f", value)
        }
    }

    private suspend fun syncFavoriteIdsSilently() {
        runCatching {
            val response = api.getFavorites()
            if (response.isSuccessful) {
                val ids = response.body().orEmpty().mapNotNull { it.product?.id }
                favoriteIdsSet.clear()
                favoriteIdsSet.addAll(ids)
                _favoriteIds.postValue(favoriteIdsSet.toSet())
            }
        }
    }

    private fun enrichProduct(raw: ProductDto, forceFavorite: Boolean? = null): ProductDto {
        val catName = raw.category?.name
            ?: raw.categoryId?.let { categoriesCache[it] }
            ?: ""
        val vitName = raw.vitrineId?.let { vitrinesCache[it] }
            ?: raw.groupId?.let { vitrinesCache[it] }
            ?: vitrinesCache.values.firstOrNull()
            ?: ""
        return raw.copy(
            resolvedCategoryName = catName,
            resolvedVitrineName = vitName,
            isFavorite = forceFavorite ?: favoriteIdsSet.contains(raw.id)
        )
    }

    class ApiHttpException(val code: Int, message: String) : Exception(message)
}
