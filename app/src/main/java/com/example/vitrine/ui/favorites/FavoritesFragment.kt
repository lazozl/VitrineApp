package com.example.vitrine.ui.favorites

import android.content.ActivityNotFoundException
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import com.example.vitrine.R
import com.example.vitrine.data.model.ProductDto
import com.example.vitrine.data.repository.SearchFavoritesRepository
import com.example.vitrine.databinding.FragmentFavoritesBinding
import com.example.vitrine.ui.search.ProductSearchFavoriteAdapter
import com.example.vitrine.utils.UiState
import com.google.android.material.snackbar.Snackbar

class FavoritesFragment : Fragment() {

    private var _binding: FragmentFavoritesBinding? = null
    private val binding get() = _binding!!

    private val viewModel: FavoritesViewModel by viewModels()
    private lateinit var favoritesAdapter: ProductSearchFavoriteAdapter

    var onNavigateToProductDetails: ((ProductDto) -> Unit)? = null
    var onBackClick: (() -> Unit)? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentFavoritesBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        SearchFavoritesRepository.syncTokenFromSession(requireContext())
        setupRecyclerView()
        setupListeners()
        observeViewModel()
    }

    override fun onResume() {
        super.onResume()
        SearchFavoritesRepository.syncTokenFromSession(requireContext())
        viewModel.loadFavorites()
    }

    private fun setupRecyclerView() {
        favoritesAdapter = ProductSearchFavoriteAdapter(
            onProductClick = { product ->
                openProductDetails(product)
            },
            onFavoriteClick = { product ->
                viewModel.removeFromFavorites(product)
            }
        )
        binding.rvFavorites.adapter = favoritesAdapter
    }

    private fun setupListeners() {
        binding.btnFavoritesBack.setOnClickListener {
            navigateBack()
        }

        binding.btnRefreshFavorites.setOnClickListener {
            SearchFavoritesRepository.syncTokenFromSession(requireContext())
            viewModel.loadFavorites()
        }

        binding.btnFavoritesRetry.setOnClickListener {
            SearchFavoritesRepository.syncTokenFromSession(requireContext())
            viewModel.loadFavorites()
        }
    }

    private fun openProductDetails(product: ProductDto) {
        val customCallback = onNavigateToProductDetails
        if (customCallback != null) {
            customCallback.invoke(product)
            return
        }
        val intent = Intent().apply {
            setClassName(
                requireContext().packageName,
                "com.example.vitrine.ui.products.ProductDetailActivity"
            )
            putExtra("PRODUCT_ID", product.id)
            putExtra("PRODUCT_NAME", product.name)
            putExtra("PRODUCT_DESCRIPTION", product.description ?: "No description available")
            putExtra("PRODUCT_PRICE", product.price)
            putExtra("PRODUCT_IMAGE", product.imageUrl)
            putExtra(
                "PRODUCT_CATEGORY",
                product.resolvedCategoryName.ifBlank { product.category?.name ?: "General" }
            )
            putExtra("PRODUCT_AVAILABLE", product.isAvailable)
        }
        try {
            startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            Snackbar.make(binding.root, product.name, Snackbar.LENGTH_SHORT).show()
        }
    }

    private fun navigateBack() {
        val customBack = onBackClick
        if (customBack != null) {
            customBack.invoke()
            return
        }
        val poppedNav = runCatching { findNavController().navigateUp() }.getOrDefault(false)
        if (poppedNav) return
        if (parentFragmentManager.backStackEntryCount > 0) {
            parentFragmentManager.popBackStack()
        } else {
            requireActivity().onBackPressedDispatcher.onBackPressed()
        }
    }

    private fun observeViewModel() {
        viewModel.favoritesState.observe(viewLifecycleOwner) { state ->
            when (state) {
                is UiState.Loading -> {
                    binding.pbFavoritesLoading.visibility = View.VISIBLE
                    binding.rvFavorites.visibility = View.GONE
                    binding.tvFavoritesEmpty.visibility = View.GONE
                    binding.layoutFavoritesError.visibility = View.GONE
                }
                is UiState.Success -> {
                    binding.pbFavoritesLoading.visibility = View.GONE
                    binding.rvFavorites.visibility = View.VISIBLE
                    binding.tvFavoritesEmpty.visibility = View.GONE
                    binding.layoutFavoritesError.visibility = View.GONE
                    binding.tvFavoritesCount.text = getString(R.string.sf_favorites_count, state.data.size)
                    favoritesAdapter.submitList(state.data)
                }
                is UiState.Empty -> {
                    binding.pbFavoritesLoading.visibility = View.GONE
                    binding.rvFavorites.visibility = View.GONE
                    binding.tvFavoritesEmpty.visibility = View.VISIBLE
                    binding.layoutFavoritesError.visibility = View.GONE
                    binding.tvFavoritesCount.text = getString(R.string.sf_favorites_count, 0)
                    favoritesAdapter.submitList(emptyList())
                }
                is UiState.Error -> {
                    binding.pbFavoritesLoading.visibility = View.GONE
                    binding.rvFavorites.visibility = View.GONE
                    binding.tvFavoritesEmpty.visibility = View.GONE
                    binding.layoutFavoritesError.visibility = View.VISIBLE
                    binding.tvFavoritesErrorMessage.text = state.message
                }
            }
        }

        viewModel.removedProductEvent.observe(viewLifecycleOwner) { removedProduct ->
            if (removedProduct != null) {
                Snackbar.make(binding.root, R.string.sf_removed_favorite, Snackbar.LENGTH_LONG)
                    .setAction(R.string.sf_undo) {
                        viewModel.undoRemove(removedProduct)
                    }
                    .show()
                viewModel.clearRemovedEvent()
            }
        }

        viewModel.errorMessage.observe(viewLifecycleOwner) { message ->
            if (!message.isNullOrBlank()) {
                Snackbar.make(binding.root, message, Snackbar.LENGTH_SHORT).show()
                viewModel.clearErrorMessage()
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
