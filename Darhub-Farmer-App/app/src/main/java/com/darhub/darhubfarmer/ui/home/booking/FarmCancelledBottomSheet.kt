package com.darhub.darhubfarmer.ui.home.booking

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.lifecycle.ViewModelProvider
import com.darhub.darhubfarmer.databinding.LayoutBottomSheetCancelledBinding
import com.darhub.darhubfarmer.ui.viewmodels.AppViewModel
import com.google.android.material.bottomsheet.BottomSheetDialogFragment

class FarmCancelledBottomSheet : BottomSheetDialogFragment() {

    private var _binding: LayoutBottomSheetCancelledBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = LayoutBottomSheetCancelledBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        val appViewModel = ViewModelProvider(requireActivity())[AppViewModel::class.java]

        binding.btnGoBackHome.setOnClickListener {
            // Clear the transient booking data from the Central Brain
            appViewModel.clearBookingState()

            // Pop the entire booking flow to return to the root dashboard
            parentFragment?.parentFragmentManager?.popBackStack(null, androidx.fragment.app.FragmentManager.POP_BACK_STACK_INCLUSIVE)

            dismiss()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}