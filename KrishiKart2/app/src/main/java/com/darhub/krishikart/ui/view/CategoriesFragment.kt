package com.darhub.krishikart.ui.view

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.speech.RecognizerIntent
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.navigation.fragment.findNavController
import com.darhub.krishikart.R
import com.darhub.krishikart.data.repository.MainRepository
import com.darhub.krishikart.databinding.FragmentCategoriesBinding
import com.darhub.krishikart.ui.adapter.CategoryAdapter
import com.darhub.krishikart.ui.util.HeaderHandler
import com.darhub.krishikart.ui.viewmodel.MainViewModel
import com.darhub.krishikart.ui.viewmodel.ViewModelFactory
import java.util.Locale

class CategoriesFragment : Fragment() {

    private var _binding: FragmentCategoriesBinding? = null
    private val binding get() = _binding!!
    
    private lateinit var viewModel: MainViewModel

    // Voice Recognizer Launcher
    private val speechLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val data = result.data
            val results = data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            if (!results.isNullOrEmpty()) {
                binding.etSearch.setText(results[0])
            }
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentCategoriesBinding.inflate(inflater, container, false)
        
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
        val headerView = requireView().findViewById<View>(R.id.headerActions)
        HeaderHandler.setupHeader(this, headerView, viewModel)
    }

    private fun setupClickListeners() {
        // Mic Click
        binding.ivMic.setOnClickListener {
            startVoiceRecognition()
        }

        viewModel.categories.observe(viewLifecycleOwner) { categories ->
            if (categories.isNotEmpty()) {
                val adapter = CategoryAdapter(categories) { category ->
                    val catName = category.name.trim()
                    when {
                        catName.contains("Fertilizer", ignoreCase = true) -> findNavController().navigate(R.id.fertilizerFragment)
                        catName.contains("Pesticide", ignoreCase = true) -> findNavController().navigate(R.id.pesticidesFragment)
                        catName.contains("Seed", ignoreCase = true) -> findNavController().navigate(R.id.seedsFragment)
                        catName.contains("Growth", ignoreCase = true) || catName.contains("Plant", ignoreCase = true) -> findNavController().navigate(R.id.plantGrowthFragment)
                        catName.contains("Organic", ignoreCase = true) || catName.contains("Manure", ignoreCase = true) -> findNavController().navigate(R.id.organicManureFragment)
                        catName.contains("Equipment", ignoreCase = true) || catName.contains("Tool", ignoreCase = true) || catName.contains("Farm", ignoreCase = true) -> findNavController().navigate(R.id.farmEquipmentFragment)
                        catName.contains("Soil", ignoreCase = true) -> findNavController().navigate(R.id.soilHealthFragment)
                        catName.contains("Agri", ignoreCase = true) || catName.contains("Irrigation", ignoreCase = true) -> findNavController().navigate(R.id.agriEssentialsFragment)
                        else -> findNavController().navigate(R.id.agriEssentialsFragment)
                    }
                }
                binding.rvCategories.adapter = adapter
            }
        }
    }

    private fun startVoiceRecognition() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
            putExtra(RecognizerIntent.EXTRA_PROMPT, getString(R.string.search_hint))
        }
        try {
            speechLauncher.launch(intent)
        } catch (e: Exception) {
            Toast.makeText(requireContext(), "Voice search not supported on this device", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
