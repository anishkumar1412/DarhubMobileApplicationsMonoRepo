package com.darhub.krishikart.ui.view

import android.content.res.ColorStateList
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.navigation.fragment.findNavController
import com.darhub.krishikart.R
import com.darhub.krishikart.data.repository.MainRepository
import com.darhub.krishikart.databinding.FragmentAllCropProblemsBinding
import com.darhub.krishikart.ui.util.HeaderHandler
import com.darhub.krishikart.ui.util.ProductImageMapper
import com.darhub.krishikart.ui.viewmodel.MainViewModel
import com.darhub.krishikart.ui.viewmodel.ViewModelFactory

class AllCropProblemsFragment : Fragment() {

    private var _binding: FragmentAllCropProblemsBinding? = null
    private val binding get() = _binding!!

    private lateinit var viewModel: MainViewModel
    private var currentPage = 1
    private var currentCropId: Int = 1
    private var totalItemsCount: Int = 6

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentAllCropProblemsBinding.inflate(inflater, container, false)
        val repository = MainRepository()
        val factory = ViewModelFactory(repository)
        viewModel = ViewModelProvider(requireActivity(), factory).get(MainViewModel::class.java)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        currentCropId = arguments?.getInt("cropId", viewModel.selectedCropId.value ?: 1) ?: 1
        val passedCropName = arguments?.getString("cropName") ?: viewModel.selectedCropName.value ?: "Paddy / Rice"

        updateCropHeaderInfo(passedCropName)
        setupHeader()
        setupClickListeners()
        observeViewModel()

        viewModel.fetchCropDiseases(currentCropId)
    }

    private fun updateCropHeaderInfo(cropNameArg: String? = null, cropImageUrl: String? = null) {
        val cropName = cropNameArg ?: viewModel.selectedCropName.value ?: "Paddy / Rice"
        binding.tvCropName.text = cropName
        binding.tvAllProblemsTitle.text = getString(R.string.all_problems_title, cropName)
        val cropImgRes = ProductImageMapper.getCropImageRes(cropName)
        if (!cropImageUrl.isNullOrEmpty()) {
            ProductImageMapper.loadProductImage(binding.ivCropIcon, cropImageUrl, cropImgRes, cropName)
        } else {
            binding.ivCropIcon.setImageResource(cropImgRes)
        }
    }

    private fun observeViewModel() {
        val allCards = listOf(
            binding.cardProblem1, binding.cardProblem2, binding.cardProblem3,
            binding.cardProblem4, binding.cardProblem5, binding.cardProblem6,
            binding.cardProblem7, binding.cardProblem8, binding.cardProblem9,
            binding.cardProblem10, binding.cardProblem11, binding.cardProblem12,
            binding.cardProblem13, binding.cardProblem14, binding.cardProblem15,
            binding.cardProblem16, binding.cardProblem17, binding.cardProblem18
        )

        viewModel.cropDiseasesResponse.observe(viewLifecycleOwner) { response ->
            if (response != null && response.success && !response.diseases.isNullOrEmpty()) {
                val crop = response.crop
                if (crop != null) {
                    updateCropHeaderInfo(crop.cropName, crop.image)
                }

                val diseases = response.diseases
                totalItemsCount = diseases.size

                allCards.forEachIndexed { index, card ->
                    if (index < totalItemsCount) {
                        card.visibility = View.VISIBLE
                        val disease = diseases[index]

                        val relativeLayout = (card as? ViewGroup)?.getChildAt(0) as? ViewGroup
                        val imageView = relativeLayout?.getChildAt(0) as? ImageView
                        val linearLayout = relativeLayout?.getChildAt(1) as? ViewGroup

                        val titleTv = linearLayout?.getChildAt(0) as? TextView
                        val descTv = linearLayout?.getChildAt(1) as? TextView

                        titleTv?.text = disease.diseaseName
                        if (!disease.description.isNullOrEmpty()) {
                            descTv?.text = disease.description
                        }

                        if (imageView != null) {
                            val fallbackRes = ProductImageMapper.getDiseaseImageRes(disease.diseaseName)
                            ProductImageMapper.loadProductImage(
                                imageView,
                                disease.image,
                                fallbackRes,
                                disease.diseaseName
                            )
                        }

                        card.setOnClickListener {
                            val bundle = Bundle().apply {
                                putInt("cropId", currentCropId)
                                putInt("diseaseId", disease.diseaseId)
                                putInt("cropDiseaseId", disease.cropDiseaseId)
                            }
                            findNavController().navigate(R.id.problemDetailFragment, bundle)
                        }
                    } else {
                        // Hide extra cards beyond backend response to remove mock data!
                        card.visibility = View.GONE
                    }
                }

                updatePaginationUI(totalItemsCount)
            } else {
                // Fallback: show 6 core Paddy problem cards with proper drawables
                totalItemsCount = 6
                allCards.forEachIndexed { index, card ->
                    if (index < totalItemsCount) {
                        card.visibility = View.VISIBLE
                        val relativeLayout = (card as? ViewGroup)?.getChildAt(0) as? ViewGroup
                        val imageView = relativeLayout?.getChildAt(0) as? ImageView
                        val linearLayout = relativeLayout?.getChildAt(1) as? ViewGroup
                        val titleTv = linearLayout?.getChildAt(0) as? TextView
                        val diseaseName = titleTv?.text?.toString() ?: ""
                        if (imageView != null && diseaseName.isNotEmpty()) {
                            val imgRes = ProductImageMapper.getDiseaseImageRes(diseaseName)
                            if (imgRes != 0) {
                                imageView.setImageResource(imgRes)
                            }
                        }
                    } else {
                        card.visibility = View.GONE
                    }
                }
                updatePaginationUI(totalItemsCount)
            }
        }
    }

    private fun updatePaginationUI(totalCount: Int) {
        if (totalCount <= 10) {
            binding.btnPage2.visibility = View.GONE
            binding.btnNextPage.visibility = View.GONE
            binding.btnPrevPage.visibility = View.GONE
            binding.btnPage1.visibility = View.VISIBLE
        } else {
            binding.btnPage2.visibility = View.VISIBLE
            binding.btnNextPage.visibility = View.VISIBLE
            binding.btnPrevPage.visibility = View.VISIBLE
            binding.btnPage1.visibility = View.VISIBLE
        }
        showPage(currentPage, totalCount)
    }

    private fun setupHeader() {
        val headerView = binding.root.findViewById<View>(R.id.headerActions)
        HeaderHandler.setupHeader(this, headerView, viewModel)

        binding.btnBack.setOnClickListener {
            if (!findNavController().popBackStack()) {
                findNavController().navigate(R.id.cropDetailFragment)
            }
        }
    }

    private fun showPage(page: Int, totalCount: Int = totalItemsCount) {
        currentPage = page
        val greenColor = ContextCompat.getColor(requireContext(), R.color.primary_green)
        val whiteColor = ContextCompat.getColor(requireContext(), R.color.white)
        val blackColor = ContextCompat.getColor(requireContext(), R.color.black)
        val transparentColor = ContextCompat.getColor(requireContext(), android.R.color.transparent)
        val strokePx = (1 * resources.displayMetrics.density).toInt()

        if (page == 1) {
            binding.llPage1Container.visibility = View.VISIBLE
            binding.llPage2Container.visibility = View.GONE
            val endCount = minOf(10, totalCount)
            binding.tvShowingCount.text = "Showing 1 to $endCount of $totalCount problems"

            // Page 1 button SELECTED (Green background, white text)
            binding.btnPage1.backgroundTintList = ColorStateList.valueOf(greenColor)
            binding.btnPage1.setTextColor(whiteColor)
            binding.btnPage1.strokeWidth = 0

            // Page 2 button UNSELECTED (Transparent background, black text)
            binding.btnPage2.backgroundTintList = ColorStateList.valueOf(transparentColor)
            binding.btnPage2.setTextColor(blackColor)
            binding.btnPage2.strokeWidth = strokePx
        } else {
            binding.llPage1Container.visibility = View.GONE
            binding.llPage2Container.visibility = View.VISIBLE
            val startCount = 11
            val endCount = minOf(18, totalCount)
            binding.tvShowingCount.text = "Showing $startCount to $endCount of $totalCount problems"

            // Page 1 button UNSELECTED (Transparent background, black text)
            binding.btnPage1.backgroundTintList = ColorStateList.valueOf(transparentColor)
            binding.btnPage1.setTextColor(blackColor)
            binding.btnPage1.strokeWidth = strokePx

            // Page 2 button SELECTED (Green background, white text)
            binding.btnPage2.backgroundTintList = ColorStateList.valueOf(greenColor)
            binding.btnPage2.setTextColor(whiteColor)
            binding.btnPage2.strokeWidth = 0
        }
    }

    private fun setupClickListeners() {
        // Change Crop Button
        binding.btnChangeCrop.setOnClickListener {
            findNavController().navigate(R.id.selectCropFragment)
        }

        // Sort Button
        binding.btnSortProblems.setOnClickListener {
            Toast.makeText(requireContext(), "Filter & Sort options clicked", Toast.LENGTH_SHORT).show()
        }

        // Default fallbacks
        val allCards = listOf(
            binding.cardProblem1, binding.cardProblem2, binding.cardProblem3,
            binding.cardProblem4, binding.cardProblem5, binding.cardProblem6,
            binding.cardProblem7, binding.cardProblem8, binding.cardProblem9,
            binding.cardProblem10, binding.cardProblem11, binding.cardProblem12,
            binding.cardProblem13, binding.cardProblem14, binding.cardProblem15,
            binding.cardProblem16, binding.cardProblem17, binding.cardProblem18
        )
        allCards.forEachIndexed { index, card ->
            card.setOnClickListener {
                val bundle = Bundle().apply {
                    putInt("cropId", currentCropId)
                    putInt("diseaseId", index + 1)
                    putInt("cropDiseaseId", index + 1)
                }
                findNavController().navigate(R.id.problemDetailFragment, bundle)
            }
        }

        // Search Bar Editor Action
        binding.etSearchProblem.setOnEditorActionListener { _, _, _ ->
            val query = binding.etSearchProblem.text.toString()
            if (query.isNotEmpty()) {
                Toast.makeText(requireContext(), "Searching problems for: $query", Toast.LENGTH_SHORT).show()
            }
            true
        }

        // Pagination Buttons
        binding.btnPage1.setOnClickListener {
            showPage(1, totalItemsCount)
        }
        binding.btnPage2.setOnClickListener {
            showPage(2, totalItemsCount)
        }
        binding.btnPrevPage.setOnClickListener {
            if (currentPage > 1) showPage(currentPage - 1, totalItemsCount)
        }
        binding.btnNextPage.setOnClickListener {
            if (currentPage < 2) showPage(currentPage + 1, totalItemsCount)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
