package com.example.vitrine.ui.favorites

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.vitrine.data.model.ProductDto
import com.example.vitrine.data.repository.SearchFavoritesRepository
import com.example.vitrine.utils.UiState
import kotlinx.coroutines.launch

class FavoritesViewModel : ViewModel() {

    private val _favoritesState = MutableLiveData<UiState<List<ProductDto>>>(UiState.Loading)
    val favoritesState: LiveData<UiState<List<ProductDto>>> = _favoritesState

    private val _removedProductEvent = MutableLiveData<ProductDto?>()
    val removedProductEvent: LiveData<ProductDto?> = _removedProductEvent

    private val _errorMessage = MutableLiveData<String?>()
    val errorMessage: LiveData<String?> = _errorMessage

    fun loadFavorites() {
        viewModelScope.launch {
            _favoritesState.value = UiState.Loading
            SearchFavoritesRepository.getFavorites()
                .onSuccess { items ->
                    _favoritesState.value = if (items.isEmpty()) {
                        UiState.Empty
                    } else {
                        UiState.Success(items)
                    }
                }
                .onFailure { error ->
                    val message = if (error is SearchFavoritesRepository.ApiHttpException && error.code == 401) {
                        "Session expired. Please log in again."
                    } else {
                        error.message ?: "Connection error. Please try again."
                    }
                    _favoritesState.value = UiState.Error(message)
                }
        }
    }

    fun removeFromFavorites(product: ProductDto) {
        val currentList = (_favoritesState.value as? UiState.Success)?.data.orEmpty()
        val updatedList = currentList.filterNot { it.id == product.id }
        _favoritesState.value = if (updatedList.isEmpty()) {
            UiState.Empty
        } else {
            UiState.Success(updatedList)
        }

        viewModelScope.launch {
            SearchFavoritesRepository.removeFavorite(product.id)
                .onSuccess {
                    _removedProductEvent.value = product
                }
                .onFailure { error ->
                    _errorMessage.value = error.message ?: "Failed to remove item"
                    loadFavorites()
                }
        }
    }

    fun undoRemove(product: ProductDto) {
        viewModelScope.launch {
            SearchFavoritesRepository.addFavorite(product.id)
                .onSuccess {
                    loadFavorites()
                }
                .onFailure { error ->
                    _errorMessage.value = error.message ?: "Failed to restore favorite"
                }
        }
    }

    fun clearRemovedEvent() {
        _removedProductEvent.value = null
    }

    fun clearErrorMessage() {
        _errorMessage.value = null
    }
}
