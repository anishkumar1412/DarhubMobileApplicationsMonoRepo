package com.darhub.krishikart.ui.view

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.navigation.fragment.findNavController
import com.darhub.krishikart.R
import com.darhub.krishikart.data.repository.MainRepository
import com.darhub.krishikart.databinding.FragmentLearnGrowBinding
import com.darhub.krishikart.ui.util.HeaderHandler
import com.darhub.krishikart.ui.viewmodel.MainViewModel
import com.darhub.krishikart.ui.viewmodel.ViewModelFactory

class LearnGrowFragment : Fragment() {

    private var _binding: FragmentLearnGrowBinding? = null
    private val binding get() = _binding!!
    private lateinit var viewModel: MainViewModel

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentLearnGrowBinding.inflate(inflater, container, false)
        val repository = MainRepository()
        val factory = ViewModelFactory(repository)
        viewModel = ViewModelProvider(requireActivity(), factory).get(MainViewModel::class.java)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupHeader()
        setupClickListeners()
    }

    private fun setupHeader() {
        val headerView = binding.root.findViewById<View>(R.id.headerActions)
        HeaderHandler.setupHeader(this, headerView, viewModel)
        
        binding.btnBack.setOnClickListener {
            findNavController().popBackStack()
        }
    }

    private fun setupClickListeners() {
        binding.btnMyLearning.setOnClickListener {
            Toast.makeText(requireContext(), "My Learning clicked", Toast.LENGTH_SHORT).show()
        }

        binding.btnExploreNow.setOnClickListener {
            Toast.makeText(requireContext(), "Explore Now clicked", Toast.LENGTH_SHORT).show()
        }

        binding.btnAskExpert.setOnClickListener {
            Toast.makeText(requireContext(), "Ask an Expert clicked", Toast.LENGTH_SHORT).show()
        }

        binding.btnStartLearning1.setOnClickListener {
            findNavController().navigate(R.id.action_learnGrowFragment_to_courseDetailFragment)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
