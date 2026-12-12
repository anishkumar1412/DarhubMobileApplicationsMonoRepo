package com.darhub.krishikart.ui.view

import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.GridLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.navigation.fragment.findNavController
import com.darhub.krishikart.R
import com.darhub.krishikart.data.repository.MainRepository
import com.darhub.krishikart.databinding.FragmentSelectCropBinding
import com.darhub.krishikart.ui.util.HeaderHandler
import com.darhub.krishikart.ui.util.ProductImageMapper
import com.darhub.krishikart.ui.viewmodel.MainViewModel
import com.darhub.krishikart.ui.viewmodel.ViewModelFactory
import com.google.android.material.card.MaterialCardView

class SelectCropFragment : Fragment() {

    private var _binding: FragmentSelectCropBinding? = null
    private val binding get() = _binding!!

    private lateinit var viewModel: MainViewModel
    private var selectedCropName: String? = null
    private var selectedCropImageUrl: String? = null
    private var selectedCropId: Int = 1

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentSelectCropBinding.inflate(inflater, container, false)
        val repository = MainRepository()
        val factory = ViewModelFactory(repository)
        viewModel = ViewModelProvider(requireActivity(), factory).get(MainViewModel::class.java)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        setupInitialSelection()
        setupHeader()
        setupClickListeners()
        observeViewModel()

        viewModel.fetchCrops()
    }

    private fun setupInitialSelection() {
        val currentName = viewModel.selectedCropName.value
        val currentId = viewModel.selectedCropId.value

        if (!currentName.isNullOrBlank()) {
            selectedCropName = currentName
            selectedCropId = currentId ?: 1
            
            binding.layoutRecentHeader.visibility = View.VISIBLE
            binding.llRecentCropContainer.visibility = View.VISIBLE
            binding.tvSelectedCropName.text = selectedCropName

            val cropImgRes = ProductImageMapper.getCropImageRes(selectedCropName ?: "")
            ProductImageMapper.loadProductImage(
                binding.ivSelectedCropIcon,
                selectedCropImageUrl,
                cropImgRes,
                selectedCropName ?: ""
            )
        } else {
            // Hide recently selected container by default if no crop was selected
            binding.layoutRecentHeader.visibility = View.GONE
            binding.llRecentCropContainer.visibility = View.GONE
        }
    }

    private fun observeViewModel() {
        viewModel.crops.observe(viewLifecycleOwner) { cropsList ->
            binding.gridCrops.removeAllViews()
            if (!cropsList.isNullOrEmpty()) {
                cropsList.forEach { crop ->
                    val cropImgRes = ProductImageMapper.getCropImageRes(crop.cropName)
                    val isSelected = (selectedCropName != null && crop.id == selectedCropId)

                    val cardView = MaterialCardView(requireContext()).apply {
                        layoutParams = GridLayout.LayoutParams().apply {
                            width = 0
                            height = (76 * resources.displayMetrics.density).toInt()
                            columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f)
                            rowSpec = GridLayout.spec(GridLayout.UNDEFINED)
                            setMargins(
                                (3 * resources.displayMetrics.density).toInt(),
                                (3 * resources.displayMetrics.density).toInt(),
                                (3 * resources.displayMetrics.density).toInt(),
                                (3 * resources.displayMetrics.density).toInt()
                            )
                        }
                        radius = 8 * resources.displayMetrics.density
                        cardElevation = 0f
                        setCardBackgroundColor(Color.WHITE)
                        strokeColor = if (isSelected) ContextCompat.getColor(requireContext(), R.color.primary_green) else ContextCompat.getColor(requireContext(), R.color.divider_gray)
                        strokeWidth = if (isSelected) (2.5f * resources.displayMetrics.density).toInt() else (1f * resources.displayMetrics.density).toInt()

                        val linearLayout = LinearLayout(context).apply {
                            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.MATCH_PARENT)
                            gravity = Gravity.CENTER
                            orientation = LinearLayout.VERTICAL
                            setPadding(4, 4, 4, 4)
                        }

                        val imageView = ImageView(context).apply {
                            layoutParams = LinearLayout.LayoutParams((34 * resources.displayMetrics.density).toInt(), (34 * resources.displayMetrics.density).toInt())
                            scaleType = ImageView.ScaleType.CENTER_CROP
                            ProductImageMapper.loadProductImage(this, crop.image, cropImgRes, crop.cropName)
                        }

                        val textView = TextView(context).apply {
                            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                                topMargin = (2 * resources.displayMetrics.density).toInt()
                            }
                            gravity = Gravity.CENTER
                            text = crop.cropName
                            setTextColor(Color.BLACK)
                            textSize = 8.5f
                            setTypeface(null, Typeface.BOLD)
                        }

                        linearLayout.addView(imageView)
                        linearLayout.addView(textView)
                        addView(linearLayout)

                        setOnClickListener {
                            selectedCropName = crop.cropName
                            selectedCropId = crop.id
                            selectedCropImageUrl = crop.image

                            binding.layoutRecentHeader.visibility = View.VISIBLE
                            binding.llRecentCropContainer.visibility = View.VISIBLE
                            binding.tvSelectedCropName.text = selectedCropName

                            ProductImageMapper.loadProductImage(
                                binding.ivSelectedCropIcon,
                                crop.image,
                                cropImgRes,
                                crop.cropName
                            )

                            for (i in 0 until binding.gridCrops.childCount) {
                                val c = binding.gridCrops.getChildAt(i) as? MaterialCardView
                                c?.strokeColor = ContextCompat.getColor(requireContext(), R.color.divider_gray)
                                c?.strokeWidth = (1f * resources.displayMetrics.density).toInt()
                            }
                            strokeColor = ContextCompat.getColor(requireContext(), R.color.primary_green)
                            strokeWidth = (2.5f * resources.displayMetrics.density).toInt()

                            Toast.makeText(requireContext(), "Selected: $selectedCropName", Toast.LENGTH_SHORT).show()
                        }
                    }
                    binding.gridCrops.addView(cardView)

                    if (isSelected) {
                        selectedCropImageUrl = crop.image
                        binding.layoutRecentHeader.visibility = View.VISIBLE
                        binding.llRecentCropContainer.visibility = View.VISIBLE
                        binding.tvSelectedCropName.text = crop.cropName
                        ProductImageMapper.loadProductImage(
                            binding.ivSelectedCropIcon,
                            crop.image,
                            cropImgRes,
                            crop.cropName
                        )
                    }
                }
            }
        }
    }

    private fun setupHeader() {
        val headerView = binding.root.findViewById<View>(R.id.headerActions)
        HeaderHandler.setupHeader(this, headerView, viewModel)

        binding.btnClose.setOnClickListener {
            if (!findNavController().popBackStack()) {
                findNavController().navigate(R.id.homeFragment)
            }
        }
    }

    private fun clearSelection() {
        selectedCropName = null
        selectedCropImageUrl = null
        binding.layoutRecentHeader.visibility = View.GONE
        binding.llRecentCropContainer.visibility = View.GONE

        for (i in 0 until binding.gridCrops.childCount) {
            val c = binding.gridCrops.getChildAt(i) as? MaterialCardView
            c?.strokeColor = ContextCompat.getColor(requireContext(), R.color.divider_gray)
            c?.strokeWidth = (1f * resources.displayMetrics.density).toInt()
        }
    }

    private fun setupClickListeners() {
        binding.etSearchCrop.setOnEditorActionListener { _, _, _ ->
            val query = binding.etSearchCrop.text.toString()
            if (query.isNotEmpty()) {
                viewModel.fetchCrops(query)
                Toast.makeText(requireContext(), "Searching crops for: $query", Toast.LENGTH_SHORT).show()
            }
            true
        }

        // Clear All
        binding.btnClearAllCrops.setOnClickListener {
            clearSelection()
            Toast.makeText(requireContext(), "Cleared selected crops", Toast.LENGTH_SHORT).show()
        }

        // Remove Selected Tag
        binding.btnRemoveSelectedCrop.setOnClickListener {
            clearSelection()
        }

        // Continue Button
        binding.btnContinueCrop.setOnClickListener {
            val nameToSave = selectedCropName ?: "Paddy / Rice"
            viewModel.setSelectedCrop(selectedCropId, nameToSave)
            val bundle = Bundle().apply {
                putInt("cropId", selectedCropId)
                putString("cropName", nameToSave)
            }
            findNavController().navigate(R.id.cropDetailFragment, bundle)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
