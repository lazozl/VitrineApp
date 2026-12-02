package com.example.vitrine.ui.search

import android.content.Context
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Filter
import androidx.fragment.app.viewModels
import com.example.vitrine.R
import com.example.vitrine.data.model.AvailabilityFilter
import com.example.vitrine.data.model.CategoryDto
import com.example.vitrine.data.model.SearchFilterState
import com.example.vitrine.data.model.VitrineDto
import com.example.vitrine.databinding.BottomSheetFilterBinding
import com.google.android.material.bottomsheet.BottomSheetDialogFragment

class FilterBottomSheetDialogFragment : BottomSheetDialogFragment() {

    private var _binding: BottomSheetFilterBinding? = null
    private val binding get() = _binding!!

    private val viewModel: SearchViewModel by viewModels({ requireParentFragment() })

    private var currentVitrines: List<VitrineDto> = emptyList()
    private var currentCategories: List<CategoryDto> = emptyList()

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

        observeFilterOptions()
        prefillValues(currentFilter)
        setupListeners(currentFilter)
    }

    private fun observeFilterOptions() {
        viewModel.vitrines.observe(viewLifecycleOwner) { vitrines ->
            currentVitrines = vitrines
            bindVitrineDropdown(vitrines)
        }
        viewModel.categories.observe(viewLifecycleOwner) { categories ->
            currentCategories = categories
            bindCategoryDropdown(categories)
        }
    }

    private fun bindVitrineDropdown(vitrines: List<VitrineDto>) {
        val allLabel = getString(R.string.sf_all_vitrines)
        val names = listOf(allLabel) + vitrines.map { it.name }
        val adapter = NoFilterArrayAdapter(requireContext(), names)
        binding.actvVitrine.setAdapter(adapter)
        binding.actvVitrine.setOnItemClickListener { parent, _, position, _ ->
            val picked = parent.getItemAtPosition(position) as? String ?: allLabel
            if (picked == allLabel) {
                selectedVitrineId = null
                selectedVitrineGroupId = null
                selectedVitrineName = null
            } else {
                val chosen = currentVitrines.firstOrNull { it.name == picked }
                selectedVitrineId = chosen?.id
                selectedVitrineGroupId = chosen?.groupId
                selectedVitrineName = chosen?.name
            }
        }
        binding.actvVitrine.setText(selectedVitrineName ?: allLabel, false)
    }

    private fun bindCategoryDropdown(categories: List<CategoryDto>) {
        val allLabel = getString(R.string.sf_all_categories)
        val names = listOf(allLabel) + categories.map { it.name }
        val adapter = NoFilterArrayAdapter(requireContext(), names)
        binding.actvCategory.setAdapter(adapter)
        binding.actvCategory.setOnItemClickListener { parent, _, position, _ ->
            val picked = parent.getItemAtPosition(position) as? String ?: allLabel
            if (picked == allLabel) {
                selectedCategoryId = null
                selectedCategoryName = null
            } else {
                val chosen = currentCategories.firstOrNull { it.name == picked }
                selectedCategoryId = chosen?.id
                selectedCategoryName = chosen?.name
            }
        }
        binding.actvCategory.setText(selectedCategoryName ?: allLabel, false)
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
        binding.etMinPrice.setText(currentFilter.minPrice?.let { formatDisplayPrice(it) }.orEmpty())
        binding.etMaxPrice.setText(currentFilter.maxPrice?.let { formatDisplayPrice(it) }.orEmpty())

        when (currentFilter.availability) {
            AvailabilityFilter.ALL -> binding.chipAvailabilityAll.isChecked = true
            AvailabilityFilter.AVAILABLE -> binding.chipAvailabilityAvailable.isChecked = true
            AvailabilityFilter.UNAVAILABLE -> binding.chipAvailabilityUnavailable.isChecked = true
        }
    }

    private fun setupListeners(currentFilter: SearchFilterState) {
        binding.btnFilterBack.setOnClickListener {
            dismiss()
        }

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
            binding.chipAvailabilityAll.isChecked = true
            binding.tvPriceValidationError.visibility = View.GONE
            viewModel.clearAllFilters()
            dismiss()
        }

        binding.btnApplyFilters.setOnClickListener {
            binding.tvPriceValidationError.visibility = View.GONE

            val minText = normalizeNumberInput(binding.etMinPrice.text?.toString().orEmpty())
            val maxText = normalizeNumberInput(binding.etMaxPrice.text?.toString().orEmpty())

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

            val availability = when (binding.chipGroupAvailability.checkedChipId) {
                R.id.chipAvailabilityAvailable -> AvailabilityFilter.AVAILABLE
                R.id.chipAvailabilityUnavailable -> AvailabilityFilter.UNAVAILABLE
                else -> AvailabilityFilter.ALL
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
                    availability = availability
                )
            )
            dismiss()
        }
    }

    private fun normalizeNumberInput(raw: String): String {
        val builder = StringBuilder()
        for (ch in raw.trim()) {
            when (ch) {
                '٠', '۰' -> builder.append('0')
                '١', '۱' -> builder.append('1')
                '٢', '۲' -> builder.append('2')
                '٣', '۳' -> builder.append('3')
                '٤', '۴' -> builder.append('4')
                '٥', '۵' -> builder.append('5')
                '٦', '۶' -> builder.append('6')
                '٧', '۷' -> builder.append('7')
                '٨', '۸' -> builder.append('8')
                '٩', '۹' -> builder.append('9')
                '٫', ',' -> builder.append('.')
                else -> builder.append(ch)
            }
        }
        return builder.toString()
    }

    private fun formatDisplayPrice(value: Double): String {
        return if (value % 1.0 == 0.0) value.toLong().toString() else value.toString()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private class NoFilterArrayAdapter(
        context: Context,
        private val items: List<String>
    ) : ArrayAdapter<String>(context, android.R.layout.simple_dropdown_item_1line, items) {

        private val noFilter = object : Filter() {
            override fun performFiltering(constraint: CharSequence?): FilterResults {
                return FilterResults().apply {
                    values = items
                    count = items.size
                }
            }

            override fun publishResults(constraint: CharSequence?, results: FilterResults?) {
                notifyDataSetChanged()
            }
        }

        override fun getFilter(): Filter = noFilter
    }
}
