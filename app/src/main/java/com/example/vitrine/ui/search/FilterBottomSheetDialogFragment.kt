package com.example.vitrine.ui.search

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import androidx.fragment.app.viewModels
import com.example.vitrine.R
import com.example.vitrine.data.model.SearchFilterState
import com.example.vitrine.databinding.BottomSheetFilterBinding
import com.google.android.material.bottomsheet.BottomSheetDialogFragment

class FilterBottomSheetDialogFragment : BottomSheetDialogFragment() {

    private var _binding: BottomSheetFilterBinding? = null
    private val binding get() = _binding!!

    private val viewModel: SearchViewModel by viewModels({ requireParentFragment() })

    private var selectedVitrineId: String? = null
    private var selectedVitrineGroupId: String? = null
    private var selectedVitrineName: String? = null

    private var selectedCategoryId: String? = null
    private var selectedCategoryName: String? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = BottomSheetFilterBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val currentFilter = viewModel.filterState.value ?: SearchFilterState()
        selectedVitrineId = currentFilter.vitrineId
        selectedVitrineGroupId = currentFilter.vitrineGroupId
        selectedVitrineName = currentFilter.vitrineName
        selectedCategoryId = currentFilter.categoryId
        selectedCategoryName = currentFilter.categoryName

        setupDropdowns()
        prefillValues(currentFilter)
        setupListeners(currentFilter)
    }

    private fun setupDropdowns() {
        val vitrines = viewModel.vitrines.value.orEmpty()
        val categories = viewModel.categories.value.orEmpty()

        val allVitrinesLabel = getString(R.string.sf_all_vitrines)
        val vitrineNames = listOf(allVitrinesLabel) + vitrines.map { it.name }
        val vitrineAdapter = ArrayAdapter(
            requireContext(),
            android.R.layout.simple_dropdown_item_1line,
            vitrineNames
        )
        binding.actvVitrine.setAdapter(vitrineAdapter)
        binding.actvVitrine.setOnItemClickListener { _, _, position, _ ->
            if (position == 0) {
                selectedVitrineId = null
                selectedVitrineGroupId = null
                selectedVitrineName = null
            } else {
                val chosen = vitrines[position - 1]
                selectedVitrineId = chosen.id
                selectedVitrineGroupId = chosen.groupId
                selectedVitrineName = chosen.name
            }
        }

        val allCategoriesLabel = getString(R.string.sf_all_categories)
        val categoryNames = listOf(allCategoriesLabel) + categories.map { it.name }
        val categoryAdapter = ArrayAdapter(
            requireContext(),
            android.R.layout.simple_dropdown_item_1line,
            categoryNames
        )
        binding.actvCategory.setAdapter(categoryAdapter)
        binding.actvCategory.setOnItemClickListener { _, _, position, _ ->
            if (position == 0) {
                selectedCategoryId = null
                selectedCategoryName = null
            } else {
                val chosen = categories[position - 1]
                selectedCategoryId = chosen.id
                selectedCategoryName = chosen.name
            }
        }
    }

    private fun prefillValues(currentFilter: SearchFilterState) {
        binding.actvVitrine.setText(
            selectedVitrineName ?: getString(R.string.sf_all_vitrines),
            false
        )
        binding.actvCategory.setText(
            selectedCategoryName ?: getString(R.string.sf_all_categories),
            false
        )
        binding.etMinPrice.setText(currentFilter.minPrice?.toString().orEmpty())
        binding.etMaxPrice.setText(currentFilter.maxPrice?.toString().orEmpty())
        binding.switchAvailableOnly.isChecked = currentFilter.availableOnly
    }

    private fun setupListeners(currentFilter: SearchFilterState) {
        binding.btnResetFilters.setOnClickListener {
            selectedVitrineId = null
            selectedVitrineGroupId = null
            selectedVitrineName = null
            selectedCategoryId = null
            selectedCategoryName = null
            binding.actvVitrine.setText(getString(R.string.sf_all_vitrines), false)
            binding.actvCategory.setText(getString(R.string.sf_all_categories), false)
            binding.etMinPrice.text?.clear()
            binding.etMaxPrice.text?.clear()
            binding.switchAvailableOnly.isChecked = false
            binding.tvPriceValidationError.visibility = View.GONE
        }

        binding.btnApplyFilters.setOnClickListener {
            binding.tvPriceValidationError.visibility = View.GONE

            val minText = binding.etMinPrice.text?.toString()?.trim().orEmpty()
            val maxText = binding.etMaxPrice.text?.toString()?.trim().orEmpty()

            val minPrice = if (minText.isEmpty()) null else minText.toDoubleOrNull()
            val maxPrice = if (maxText.isEmpty()) null else maxText.toDoubleOrNull()

            if ((minText.isNotEmpty() && (minPrice == null || minPrice < 0.0)) ||
                (maxText.isNotEmpty() && (maxPrice == null || maxPrice < 0.0))
            ) {
                binding.tvPriceValidationError.text = getString(R.string.sf_invalid_price_value)
                binding.tvPriceValidationError.visibility = View.VISIBLE
                return@setOnClickListener
            }

            if (minPrice != null && maxPrice != null && minPrice > maxPrice) {
                binding.tvPriceValidationError.text = getString(R.string.sf_invalid_price_range)
                binding.tvPriceValidationError.visibility = View.VISIBLE
                return@setOnClickListener
            }

            viewModel.applyFilters(
                SearchFilterState(
                    query = currentFilter.query,
                    vitrineId = selectedVitrineId,
                    vitrineGroupId = selectedVitrineGroupId,
                    vitrineName = selectedVitrineName,
                    categoryId = selectedCategoryId,
                    categoryName = selectedCategoryName,
                    minPrice = minPrice,
                    maxPrice = maxPrice,
                    availableOnly = binding.switchAvailableOnly.isChecked
                )
            )
            dismiss()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
