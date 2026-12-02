package com.example.vitrine.ui.search

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import com.example.vitrine.R
import com.example.vitrine.data.model.ProductDto
import com.example.vitrine.data.model.SearchFilterState
import com.example.vitrine.databinding.FragmentSearchBinding
import com.example.vitrine.utils.UiState
import com.google.android.material.chip.Chip
import com.google.android.material.snackbar.Snackbar

class SearchFragment : Fragment() {

    private var _binding: FragmentSearchBinding? = null
    private val binding get() = _binding!!

    private val viewModel: SearchViewModel by viewModels()
    private lateinit var productAdapter: ProductSearchFavoriteAdapter

    var onNavigateToProductDetails: ((ProductDto) -> Unit)? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentSearchBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupRecyclerView()
        setupListeners()
        observeViewModel()
    }

    private fun setupRecyclerView() {
        productAdapter = ProductSearchFavoriteAdapter(
            onProductClick = { product ->
                onNavigateToProductDetails?.invoke(product)
            },
            onFavoriteClick = { product ->
                viewModel.toggleFavorite(product)
            }
        )
        binding.rvSearchResults.adapter = productAdapter
    }

    private fun setupListeners() {
        binding.etSearchQuery.doAfterTextChanged { editable ->
            viewModel.onQueryChanged(editable?.toString().orEmpty())
        }

        binding.btnOpenFilters.setOnClickListener {
            FilterBottomSheetDialogFragment().show(childFragmentManager, "FilterBottomSheet")
        }

        binding.btnEmptyClearFilters.setOnClickListener {
            binding.etSearchQuery.text?.clear()
            viewModel.clearAllFilters()
        }

        binding.btnSearchRetry.setOnClickListener {
            viewModel.retrySearch()
        }
    }

    private fun observeViewModel() {
        viewModel.searchResults.observe(viewLifecycleOwner) { state ->
            when (state) {
                is UiState.Loading -> {
                    binding.pbSearchLoading.visibility = View.VISIBLE
                    binding.rvSearchResults.visibility = View.GONE
                    binding.layoutSearchEmpty.visibility = View.GONE
                    binding.layoutSearchError.visibility = View.GONE
                }
                is UiState.Success -> {
                    binding.pbSearchLoading.visibility = View.GONE
                    binding.rvSearchResults.visibility = View.VISIBLE
                    binding.layoutSearchEmpty.visibility = View.GONE
                    binding.layoutSearchError.visibility = View.GONE
                    binding.tvResultsCount.text = getString(R.string.sf_results_count, state.data.size)
                    productAdapter.submitList(state.data)
                }
                is UiState.Empty -> {
                    binding.pbSearchLoading.visibility = View.GONE
                    binding.rvSearchResults.visibility = View.GONE
                    binding.layoutSearchEmpty.visibility = View.VISIBLE
                    binding.layoutSearchError.visibility = View.GONE
                    binding.tvResultsCount.text = getString(R.string.sf_results_count, 0)
                    productAdapter.submitList(emptyList())
                }
                is UiState.Error -> {
                    binding.pbSearchLoading.visibility = View.GONE
                    binding.rvSearchResults.visibility = View.GONE
                    binding.layoutSearchEmpty.visibility = View.GONE
                    binding.layoutSearchError.visibility = View.VISIBLE
                    binding.tvSearchErrorMessage.text = state.message
                }
            }
        }

        viewModel.filterState.observe(viewLifecycleOwner) { filter ->
            renderActiveFilterChips(filter)
        }

        viewModel.snackbarMessage.observe(viewLifecycleOwner) { message ->
            if (!message.isNullOrBlank()) {
                Snackbar.make(binding.root, message, Snackbar.LENGTH_SHORT).show()
                viewModel.clearSnackbarMessage()
            }
        }
    }

    private fun renderActiveFilterChips(filter: SearchFilterState) {
        val chipGroup = binding.chipGroupActiveFilters
        chipGroup.removeAllViews()

        if (!filter.hasActiveFilters()) {
            binding.hsvActiveChips.visibility = View.GONE
            return
        }

        binding.hsvActiveChips.visibility = View.VISIBLE

        filter.vitrineName?.let { name ->
            chipGroup.addView(createFilterChip(name) {
                viewModel.removeSingleFilter(SearchViewModel.FilterChipType.VITRINE)
            })
        }

        filter.categoryName?.let { name ->
            chipGroup.addView(createFilterChip(name) {
                viewModel.removeSingleFilter(SearchViewModel.FilterChipType.CATEGORY)
            })
        }

        if (filter.minPrice != null || filter.maxPrice != null) {
            val minLabel = filter.minPrice?.toString() ?: "0"
            val maxLabel = filter.maxPrice?.toString() ?: "∞"
            chipGroup.addView(createFilterChip("$minLabel - $maxLabel SAR") {
                viewModel.removeSingleFilter(SearchViewModel.FilterChipType.PRICE)
            })
        }

        if (filter.availableOnly) {
            chipGroup.addView(createFilterChip(getString(R.string.sf_available)) {
                viewModel.removeSingleFilter(SearchViewModel.FilterChipType.AVAILABILITY)
            })
        }
    }

    private fun createFilterChip(label: String, onClose: () -> Unit): Chip {
        return Chip(requireContext()).apply {
            text = label
            isCloseIconVisible = true
            setOnCloseIconClickListener { onClose() }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
