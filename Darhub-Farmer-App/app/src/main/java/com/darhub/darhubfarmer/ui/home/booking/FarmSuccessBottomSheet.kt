package com.darhub.darhubfarmer.ui.home.booking

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import com.darhub.darhubfarmer.data.repository.SavedFarm
import com.darhub.darhubfarmer.databinding.LayoutBottomSheetFarmSuccessBinding
import com.google.android.material.bottomsheet.BottomSheetDialogFragment

class FarmSuccessBottomSheet(
    private val farm: SavedFarm,
    private val onContinue: (SavedFarm) -> Unit,
    private val onAddAnother: () -> Unit
) : BottomSheetDialogFragment() {

    private var _binding: LayoutBottomSheetFarmSuccessBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = LayoutBottomSheetFarmSuccessBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        populateFarmData()
        setupClickListeners()
    }

    private fun populateFarmData() {
        binding.tvSuccessFarmName.text = farm.name

        // Format address matching the screenshot design: Line 1 (Local), Line 2 (Broad)
        val line1 = listOf(farm.village, farm.panchayat, farm.block).filter { it.isNotEmpty() }.joinToString(", ")
        val line2 = listOf(farm.district, farm.state).filter { it.isNotEmpty() }.joinToString(", ")

        binding.tvSuccessLocation.text = if (line1.isNotEmpty() && line2.isNotEmpty()) {
            "$line1\n$line2"
        } else {
            "$line1$line2"
        }

        binding.tvSuccessArea.text = farm.area
    }

    private fun setupClickListeners() {
        binding.btnContinueBooking.setOnClickListener {
            onContinue(farm)
            dismiss()
        }

        binding.btnAddAnother.setOnClickListener {
            onAddAnother()
            dismiss()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}