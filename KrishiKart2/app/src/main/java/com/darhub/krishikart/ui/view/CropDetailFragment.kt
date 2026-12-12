package com.darhub.krishikart.ui.view

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.navigation.fragment.findNavController
import com.darhub.krishikart.R
import com.darhub.krishikart.data.repository.MainRepository
import com.darhub.krishikart.databinding.FragmentCropDetailBinding
import com.darhub.krishikart.ui.util.HeaderHandler
import com.darhub.krishikart.ui.util.ProductImageMapper
import com.darhub.krishikart.ui.viewmodel.MainViewModel
import com.darhub.krishikart.ui.viewmodel.ViewModelFactory

class CropDetailFragment : Fragment() {

    private var _binding: FragmentCropDetailBinding? = null
    private val binding get() = _binding!!

    private lateinit var viewModel: MainViewModel
    private var currentCropId: Int = 1
    private var currentCropName: String = "Paddy / Rice"

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentCropDetailBinding.inflate(inflater, container, false)
        val repository = MainRepository()
        val factory = ViewModelFactory(repository)
        viewModel = ViewModelProvider(requireActivity(), factory).get(MainViewModel::class.java)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        currentCropId = arguments?.getInt("cropId", viewModel.selectedCropId.value ?: 1) ?: 1
        currentCropName = arguments?.getString("cropName") ?: viewModel.selectedCropName.value ?: "Paddy / Rice"

        updateCropInfo(currentCropName)
        setupHeader()
        setupClickListeners()
        observeViewModel()

        viewModel.fetchCropDiseases(currentCropId)
    }

    private fun updateCropInfo(cropName: String, cropImageUrl: String? = null) {
        currentCropName = cropName
        binding.tvCropName.text = cropName
        binding.tvCommonProblemsTitle.text = getString(R.string.common_problems_title, cropName)
        binding.tvCropCalendarTitle.text = getString(R.string.crop_calendar_title, cropName)

        val cropImgRes = ProductImageMapper.getCropImageRes(cropName)
        if (!cropImageUrl.isNullOrEmpty()) {
            ProductImageMapper.loadProductImage(binding.ivCropIcon, cropImageUrl, cropImgRes, cropName)
        } else {
            binding.ivCropIcon.setImageResource(cropImgRes)
        }
    }

    private fun observeViewModel() {
        viewModel.cropDiseasesResponse.observe(viewLifecycleOwner) { response ->
            val cards = listOf(
                binding.cardProblem1,
                binding.cardProblem2,
                binding.cardProblem3,
                binding.cardProblem4,
                binding.cardProblem5,
                binding.cardProblem6
            )
            // Initially hide all static mock cards
            cards.forEach { it.visibility = View.GONE }

            if (response != null && response.success) {
                val crop = response.crop
                val diseases = response.diseases
                if (crop != null) {
                    updateCropInfo(crop.cropName, crop.image)
                }
                if (!diseases.isNullOrEmpty()) {
                    diseases.forEachIndexed { index, disease ->
                        if (index < cards.size) {
                            val card = cards[index]
                            card.visibility = View.VISIBLE

                            val linearLayout = card.getChildAt(0) as? ViewGroup
                            val imageView = linearLayout?.getChildAt(0) as? ImageView
                            val titleTv = linearLayout?.getChildAt(1) as? TextView
                            val descTv = linearLayout?.getChildAt(2) as? TextView

                            titleTv?.text = disease.diseaseName
                            descTv?.text = disease.description ?: ""
                            if (imageView != null && !disease.image.isNullOrEmpty()) {
                                ProductImageMapper.loadProductImage(imageView, disease.image, 0, disease.diseaseName)
                            }

                            card.setOnClickListener {
                                navigateToProblemDetail(currentCropId, disease.diseaseId, disease.cropDiseaseId)
                            }
                        }
                    }
                }
            } else {
                updateCropInfo(currentCropName)
            }
        }
    }

    private fun setupHeader() {
        val headerView = binding.root.findViewById<View>(R.id.headerActions)
        HeaderHandler.setupHeader(this, headerView, viewModel)

        binding.btnBack.setOnClickListener {
            if (!findNavController().popBackStack()) {
                findNavController().navigate(R.id.homeFragment)
            }
        }
    }

    private fun setupClickListeners() {
        // Change Crop Button
        binding.btnChangeCrop.setOnClickListener {
            findNavController().navigate(R.id.selectCropFragment)
        }

        // Default fallbacks for problem cards if backend hasn't loaded yet
        binding.cardProblem1.setOnClickListener { navigateToProblemDetail(currentCropId, 1, 1) }
        binding.cardProblem2.setOnClickListener { navigateToProblemDetail(currentCropId, 2, 2) }
        binding.cardProblem3.setOnClickListener { navigateToProblemDetail(currentCropId, 3, 3) }
        binding.cardProblem4.setOnClickListener { navigateToProblemDetail(currentCropId, 4, 4) }
        binding.cardProblem5.setOnClickListener { navigateToProblemDetail(currentCropId, 5, 5) }
        binding.cardProblem6.setOnClickListener { navigateToProblemDetail(currentCropId, 6, 6) }

        binding.btnViewAllProblems.setOnClickListener {
            val bundle = Bundle().apply {
                putInt("cropId", currentCropId)
                putString("cropName", currentCropName)
            }
            findNavController().navigate(R.id.allCropProblemsFragment, bundle)
        }

        // View Crop Calendar
        binding.btnViewCropCalendar.setOnClickListener {
            Toast.makeText(requireContext(), "Opening Crop Calendar from backend...", Toast.LENGTH_SHORT).show()
        }

        // Solution Category Clicks
        binding.cardSolInsecticides.setOnClickListener {
            findNavController().navigate(R.id.pesticidesFragment)
        }
        binding.cardSolHerbicides.setOnClickListener {
            findNavController().navigate(R.id.pesticidesFragment)
        }
        binding.cardSolFungicides.setOnClickListener {
            findNavController().navigate(R.id.pesticidesFragment)
        }
        binding.cardSolMicronutrients.setOnClickListener {
            findNavController().navigate(R.id.fertilizerFragment)
        }
        binding.cardSolBio.setOnClickListener {
            findNavController().navigate(R.id.organicManureFragment)
        }
        binding.cardSolAdjuvants.setOnClickListener {
            findNavController().navigate(R.id.agriEssentialsFragment)
        }
        binding.btnViewAllSolutions.setOnClickListener {
            findNavController().navigate(R.id.categoriesFragment)
        }

        // Chat with Expert
        binding.btnChatExpert.setOnClickListener {
            findNavController().navigate(R.id.liveChatFragment)
        }
    }

    private fun navigateToProblemDetail(cropId: Int, diseaseId: Int, cropDiseaseId: Int) {
        val bundle = Bundle().apply {
            putInt("cropId", cropId)
            putInt("diseaseId", diseaseId)
            putInt("cropDiseaseId", cropDiseaseId)
        }
        findNavController().navigate(R.id.problemDetailFragment, bundle)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
