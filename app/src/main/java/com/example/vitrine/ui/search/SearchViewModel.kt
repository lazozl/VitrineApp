package com.example.vitrine.ui.search

import androidx.lifecycle.LiveData
import androidx.lifecycle.MediatorLiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.vitrine.data.model.AvailabilityFilter
import com.example.vitrine.data.model.CategoryDto
import com.example.vitrine.data.model.ProductDto
import com.example.vitrine.data.model.SearchFilterState
import com.example.vitrine.data.model.VitrineDto
import com.example.vitrine.data.repository.SearchFavoritesRepository
import com.example.vitrine.utils.UiState
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class SearchViewModel : ViewModel() {

    private val _filterState = MutableLiveData(SearchFilterState())
    val filterState: LiveData<SearchFilterState> = _filterState

    private val _rawResults = MutableLiveData<UiState<List<ProductDto>>>(UiState.Loading)

    private val _vitrines = MutableLiveData<List<VitrineDto>>(emptyList())
    val vitrines: LiveData<List<VitrineDto>> = _vitrines

    private val _categories = MutableLiveData<List<CategoryDto>>(emptyList())
    val categories: LiveData<List<CategoryDto>> = _categories

    private val _snackbarMessage = MutableLiveData<String?>()
    val snackbarMessage: LiveData<String?> = _snackbarMessage

    val searchResults = MediatorLiveData<UiState<List<ProductDto>>>().apply {
        addSource(_rawResults) { state ->
            value = mapFavorites(state, SearchFavoritesRepository.favoriteIds.value.orEmpty())
        }
        addSource(SearchFavoritesRepository.favoriteIds) { favIds ->
            val current = _rawResults.value ?: return@addSource
            value = mapFavorites(current, favIds)
        }
    }

    private var searchJob: Job? = null
    private var initialized = false

    fun initialize() {
        if (initialized) return
        initialized = true
        loadFilterMetadata()
        executeSearch(immediate = true)
    }

    fun loadFilterMetadata() {
        viewModelScope.launch {
            SearchFavoritesRepository.getVitrines().onSuccess {
                _vitrines.value = it
            }
            SearchFavoritesRepository.getCategories().onSuccess {
                _categories.value = it
            }
        }
    }

    fun onQueryChanged(newQuery: String) {
        val current = _filterState.value ?: SearchFilterState()
        if (current.query == newQuery) return
        _filterState.value = current.copy(query = newQuery)
        executeSearch(immediate = false)
    }

    fun applyFilters(updatedFilter: SearchFilterState) {
        val currentQuery = _filterState.value?.query.orEmpty()
        _filterState.value = updatedFilter.copy(query = currentQuery)
        executeSearch(immediate = true)
    }

    fun clearAllFilters() {
        val currentQuery = _filterState.value?.query.orEmpty()
        _filterState.value = SearchFilterState(query = currentQuery)
        executeSearch(immediate = true)
    }

    fun removeSingleFilter(type: FilterChipType) {
        val current = _filterState.value ?: return
        val updated = when (type) {
            FilterChipType.VITRINE -> current.copy(vitrineId = null, vitrineGroupId = null, vitrineName = null)
            FilterChipType.CATEGORY -> current.copy(categoryId = null, categoryName = null)
            FilterChipType.PRICE -> current.copy(minPrice = null, maxPrice = null)
            FilterChipType.AVAILABILITY -> current.copy(availability = AvailabilityFilter.ALL)
        }
        _filterState.value = updated
        executeSearch(immediate = true)
    }

    fun retrySearch() {
        loadFilterMetadata()
        executeSearch(immediate = true)
    }

    fun toggleFavorite(product: ProductDto) {
        viewModelScope.launch {
            SearchFavoritesRepository.toggleFavorite(product.id)
                .onSuccess { isNowFavorite ->
                    _snackbarMessage.value = if (isNowFavorite) {
                        "Added to favorites"
                    } else {
                        "Removed from favorites"
                    }
                }
                .onFailure { error ->
                    _snackbarMessage.value = resolveErrorMessage(error)
                }
        }
    }

    fun clearSnackbarMessage() {
        _snackbarMessage.value = null
    }

    private fun executeSearch(immediate: Boolean) {
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            if (!immediate) {
                delay(350)
            }
            _rawResults.value = UiState.Loading
            val activeFilter = _filterState.value ?: SearchFilterState()
            SearchFavoritesRepository.searchProducts(activeFilter)
                .onSuccess { list ->
                    _rawResults.value = if (list.isEmpty()) {
                        UiState.Empty
                    } else {
                        UiState.Success(list)
                    }
                }
                .onFailure { error ->
                    _rawResults.value = UiState.Error(resolveErrorMessage(error))
                }
        }
    }

    private fun mapFavorites(
        state: UiState<List<ProductDto>>,
        favIds: Set<String>
    ): UiState<List<ProductDto>> {
        return if (state is UiState.Success) {
            UiState.Success(state.data.map { it.copy(isFavorite = favIds.contains(it.id)) })
        } else {
            state
        }
    }

    private fun resolveErrorMessage(error: Throwable): String {
        return if (error is SearchFavoritesRepository.ApiHttpException && error.code == 401) {
            "Session expired. Please log in again."
        } else {
            error.message ?: "Connection error. Please try again."
        }
    }

    enum class FilterChipType {
        VITRINE, CATEGORY, PRICE, AVAILABILITY
    }
}
