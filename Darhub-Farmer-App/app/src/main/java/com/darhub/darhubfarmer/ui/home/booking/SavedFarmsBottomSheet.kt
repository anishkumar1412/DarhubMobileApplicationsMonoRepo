package com.darhub.darhubfarmer.ui.home.booking

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.darhub.darhubfarmer.R
import com.darhub.darhubfarmer.data.repository.MainRepository
import com.darhub.darhubfarmer.data.repository.FarmStorageManager
import com.darhub.darhubfarmer.data.repository.SavedFarm
import com.darhub.darhubfarmer.databinding.LayoutBottomSheetSavedFarmsBinding
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.google.android.material.card.MaterialCardView

/**
 * Bottom sheet displaying the user's saved farms.
 * Handles dynamic search, sorting, selection, deletion, and routing.
 * Integrates permanent disk-save operations to maintain state integrity.
 */
class SavedFarmsBottomSheet() : BottomSheetDialogFragment() {

    private var onFarmSelected: ((SavedFarm) -> Unit)? = null

    constructor(onFarmSelected: (SavedFarm) -> Unit) : this() {
        this.onFarmSelected = onFarmSelected
    }

    private var _binding: LayoutBottomSheetSavedFarmsBinding? = null
    private val binding get() = _binding!!

    // Maintains the active view state separate from the global repository
    private val filteredFarms = mutableListOf<SavedFarm>()
    private lateinit var adapter: SavedFarmsAdapter

    private var selectedFarm: SavedFarm? = null
    private var isAscendingSort = true

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = LayoutBottomSheetSavedFarmsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        initializeData()
        setupRecyclerView()
        setupSearchAndFilter()
        setupClickListeners()
    }

    /**
     * Clones the repository data into the local filtered list upon initialization.
     */
    private fun initializeData() {
        filteredFarms.clear()
        filteredFarms.addAll(MainRepository.savedFarmsList)
        updateFarmsCountHeader()
    }

    private fun updateFarmsCountHeader() {
        binding.tvSavedFarmsCount.text = getString(R.string.header_saved_farms_count, filteredFarms.size)
    }

    private fun setupRecyclerView() {
        adapter = SavedFarmsAdapter(filteredFarms) { farm ->
            selectedFarm = farm
            updateBottomSummary(farm)
        }
        binding.rvSavedFarms.layoutManager = LinearLayoutManager(requireContext())
        binding.rvSavedFarms.adapter = adapter
    }

    /**
     * Initializes the real-time search watcher and sorting filters.
     */
    private fun setupSearchAndFilter() {
        // Real-time text search observation
        binding.etSearchFarms.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}

            override fun afterTextChanged(s: Editable?) {
                performSearch(s.toString().trim())
            }
        })

        // Alphabetic Sorting Toggle
        binding.btnFilter.setOnClickListener {
            isAscendingSort = !isAscendingSort
            if (isAscendingSort) {
                filteredFarms.sortBy { it.name.lowercase() }
                Toast.makeText(requireContext(), "Sorted A-Z", Toast.LENGTH_SHORT).show()
            } else {
                filteredFarms.sortByDescending { it.name.lowercase() }
                Toast.makeText(requireContext(), "Sorted Z-A", Toast.LENGTH_SHORT).show()
            }
            adapter.notifyDataSetChanged()
        }
    }

    /**
     * Filters the active list based on name, village, or area matches.
     */
    private fun performSearch(query: String) {
        filteredFarms.clear()
        if (query.isEmpty()) {
            filteredFarms.addAll(MainRepository.savedFarmsList)
        } else {
            val lowerQuery = query.lowercase()
            filteredFarms.addAll(MainRepository.savedFarmsList.filter { farm ->
                farm.name.lowercase().contains(lowerQuery) ||
                        farm.village.lowercase().contains(lowerQuery) ||
                        farm.area.lowercase().contains(lowerQuery)
            })
        }
        adapter.notifyDataSetChanged()
        updateFarmsCountHeader()
    }

    private fun updateBottomSummary(farm: SavedFarm) {
        binding.llSelectedSummary.visibility = View.VISIBLE
        binding.btnContinue.isEnabled = true

        binding.tvSummaryName.text = farm.name
        binding.tvSummaryLoc.text = "${farm.village}, ${farm.district}"
        binding.tvSummaryArea.text = farm.area
    }

    private fun setupClickListeners() {
        binding.btnClose.setOnClickListener { dismiss() }
        binding.btnCancel.setOnClickListener { dismiss() }

        // Route to Add New Farm with null data for creation
        binding.cardAddNewFarm.setOnClickListener {
            // Take what we need from this sheet before dismissing it: it cannot be used afterwards
            val fm = parentFragmentManager
            val listener = onFarmSelected
            dismiss()
            AddFarmBottomSheet(existingFarm = null) { newFarm ->
                listener?.invoke(newFarm)
            }.show(fm, "AddFarmBottomSheet")
        }

        binding.btnContinue.setOnClickListener {
            if (selectedFarm != null) {
                onFarmSelected?.invoke(selectedFarm!!)
                dismiss()
            }
        }
    }

    /**
     * RecyclerView Adapter managing the filtered list state.
     * Uses farm.id rather than positional indexes to maintain stability during filtering.
     */
    inner class SavedFarmsAdapter(
        private val displayList: MutableList<SavedFarm>,
        private val onSelect: (SavedFarm) -> Unit
    ) : RecyclerView.Adapter<SavedFarmsAdapter.FarmViewHolder>() {

        // Track by UUID to persist selection correctly while user searches/filters
        private var selectedFarmId: String? = null

        inner class FarmViewHolder(view: View) : RecyclerView.ViewHolder(view) {
            val cardRoot: MaterialCardView = view.findViewById(R.id.cardFarmRoot)
            val tvName: TextView = view.findViewById(R.id.tvFarmName)
            val tvSelectedBadge: TextView = view.findViewById(R.id.tvSelectedBadge)
            val ivRadioSelect: ImageView = view.findViewById(R.id.ivRadioSelect)

            val tvVillage: TextView = view.findViewById(R.id.tvFarmVillage)
            val tvPanchayat: TextView = view.findViewById(R.id.tvFarmPanchayat)
            val tvDistrict: TextView = view.findViewById(R.id.tvFarmDistrict)
            val tvArea: TextView = view.findViewById(R.id.tvFarmArea)

            val btnEditFarm: TextView = view.findViewById(R.id.btnEditFarm)
            val btnDeleteFarm: TextView = view.findViewById(R.id.btnDeleteFarm)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): FarmViewHolder {
            val view = LayoutInflater.from(parent.context).inflate(R.layout.item_saved_farm_card, parent, false)
            return FarmViewHolder(view)
        }

        override fun onBindViewHolder(holder: FarmViewHolder, position: Int) {
            val farm = displayList[position]
            holder.tvName.text = farm.name

            holder.tvVillage.text = ": ${farm.village}"
            holder.tvPanchayat.text = ": ${farm.panchayat.ifBlank { "-" }}"
            holder.tvDistrict.text = ": ${farm.district}"
            holder.tvArea.text = ": ${farm.area}"

            // Evaluate state against unique UUID
            val isSelected = farm.id == selectedFarmId

            if (isSelected) {
                holder.cardRoot.strokeColor = ContextCompat.getColor(holder.itemView.context, R.color.brand_green)
                holder.cardRoot.strokeWidth = 3
                holder.tvSelectedBadge.visibility = View.VISIBLE
                holder.ivRadioSelect.setImageResource(R.drawable.ic_circle_filled)
                holder.ivRadioSelect.setColorFilter(ContextCompat.getColor(holder.itemView.context, R.color.brand_green))
            } else {
                holder.cardRoot.strokeColor = ContextCompat.getColor(holder.itemView.context, android.R.color.darker_gray)
                holder.cardRoot.strokeWidth = 1
                holder.tvSelectedBadge.visibility = View.GONE
                holder.ivRadioSelect.setImageResource(R.drawable.ic_circle_outline)
                holder.ivRadioSelect.setColorFilter(ContextCompat.getColor(holder.itemView.context, android.R.color.darker_gray))
            }

            // Selection Handler
            holder.cardRoot.setOnClickListener {
                selectedFarmId = farm.id
                onSelect(farm)
                notifyDataSetChanged() // Re-evaluate all items to clear old selections
            }

            // Deletion Handler
            holder.btnDeleteFarm.setOnClickListener {
                val currentPosition = holder.bindingAdapterPosition
                if (currentPosition != RecyclerView.NO_POSITION) {

                    // 1. Remove from global repository
                    val masterIndex = MainRepository.savedFarmsList.indexOfFirst { it.id == farm.id }
                    if (masterIndex != -1) {
                        MainRepository.savedFarmsList.removeAt(masterIndex)
                    }

                    // 2. Remove from active display list
                    displayList.removeAt(currentPosition)
                    notifyItemRemoved(currentPosition)
                    notifyItemRangeChanged(currentPosition, displayList.size)

                    // 3. Persist deletion to disk
                    FarmStorageManager.saveFarmsToDisk(holder.itemView.context, MainRepository.savedFarmsList)

                    updateFarmsCountHeader()

                    // Handle selection state reset
                    if (selectedFarmId == farm.id) {
                        selectedFarmId = null
                        selectedFarm = null
                        binding.llSelectedSummary.visibility = View.GONE
                        binding.btnContinue.isEnabled = false
                    }

                    // Auto-close if entirely empty
                    if (MainRepository.savedFarmsList.isEmpty()) {
                        dismiss()
                    }
                }
            }

            // Edit Handler
            holder.btnEditFarm.setOnClickListener {
                // This sheet is gone once dismissed (parentFragmentManager would throw), so keep
                // what the callbacks need up front.
                val fm = parentFragmentManager
                val listener = onFarmSelected
                val appContext = holder.itemView.context.applicationContext
                dismiss()

                AddFarmBottomSheet(existingFarm = farm) { updatedFarm ->
                    // Mutate global repository state
                    val index = MainRepository.savedFarmsList.indexOfFirst { it.id == farm.id }
                    if (index != -1) {
                        MainRepository.savedFarmsList[index] = updatedFarm
                        FarmStorageManager.saveFarmsToDisk(appContext, MainRepository.savedFarmsList)
                        Toast.makeText(appContext, "Farm updated successfully", Toast.LENGTH_SHORT).show()
                    }

                    // Re-open the list with the updated farm
                    listener?.let { SavedFarmsBottomSheet(it).show(fm, "SavedFarmsBottomSheet") }

                }.show(fm, "AddFarmBottomSheet")
            }
        }

        override fun getItemCount() = displayList.size
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}