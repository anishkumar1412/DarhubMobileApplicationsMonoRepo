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
import com.darhub.krishikart.data.model.CartItem
import com.darhub.krishikart.data.repository.MainRepository
import com.darhub.krishikart.databinding.FragmentProblemDetailBinding
import com.darhub.krishikart.ui.util.HeaderHandler
import com.darhub.krishikart.ui.util.ProductImageMapper
import com.darhub.krishikart.ui.viewmodel.MainViewModel
import com.darhub.krishikart.ui.viewmodel.ViewModelFactory

class ProblemDetailFragment : Fragment() {

    private var _binding: FragmentProblemDetailBinding? = null
    private val binding get() = _binding!!

    private lateinit var viewModel: MainViewModel
    private var currentCropId: Int = 1
    private var currentDiseaseId: Int = 1
    private var currentCropDiseaseId: Int = -1

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentProblemDetailBinding.inflate(inflater, container, false)
        val repository = MainRepository()
        val factory = ViewModelFactory(repository)
        viewModel = ViewModelProvider(requireActivity(), factory).get(MainViewModel::class.java)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        currentCropId = arguments?.getInt("cropId", 1) ?: 1
        currentDiseaseId = arguments?.getInt("diseaseId", 1) ?: 1
        currentCropDiseaseId = arguments?.getInt("cropDiseaseId", -1) ?: -1

        setupHeader()
        setupClickListeners()
        observeViewModel()

        if (currentCropDiseaseId != -1) {
            viewModel.fetchDiseaseDetailsByCropDiseaseId(currentCropDiseaseId)
        } else {
            viewModel.fetchDiseaseDetails(currentCropId, currentDiseaseId)
        }
    }

    private fun observeViewModel() {
        viewModel.selectedDiseaseDetail.observe(viewLifecycleOwner) { response ->
            val cards = listOf(
                Pair(binding.cardProd1, binding.btnAddToCart1),
                Pair(binding.cardProd2, binding.btnAddToCart2),
                Pair(binding.cardProd3, binding.btnAddToCart3),
                Pair(binding.cardProd4, binding.btnAddToCart4),
                Pair(binding.cardProd5, binding.btnAddToCart5),
                Pair(binding.cardProd6, binding.btnAddToCart6),
                Pair(binding.cardProd7, binding.btnAddToCart7),
                Pair(binding.cardProd8, binding.btnAddToCart8),
                Pair(binding.cardProd9, binding.btnAddToCart9),
                Pair(binding.cardProd10, binding.btnAddToCart10)
            )

            if (response != null && response.success) {
                val disease = response.disease
                val products = response.recommendedProducts

                if (disease != null) {
                    binding.tvProblemName.text = disease.diseaseName
                    if (!disease.description.isNullOrEmpty()) {
                        binding.tvProblemDesc.text = disease.description
                    }
                    if (!disease.image.isNullOrEmpty()) {
                        ProductImageMapper.loadProductImage(binding.ivProblemImage, disease.image, 0, disease.diseaseName)
                    }
                }

                val details = response.details
                if (details != null) {
                    if (!details.bestTime.isNullOrEmpty()) binding.tvBestTimeVal.text = details.bestTime
                    if (!details.damageStage.isNullOrEmpty()) binding.tvDamageStageVal.text = details.damageStage
                    if (!details.season.isNullOrEmpty()) binding.tvOccursInVal.text = details.season
                    if (!details.economicThreshold.isNullOrEmpty()) binding.tvThresholdVal.text = details.economicThreshold
                }

                if (!products.isNullOrEmpty()) {
                    cards.forEachIndexed { index, (card, addBtn) ->
                        if (index < products.size) {
                            val product = products[index]
                            card.visibility = View.VISIBLE

                            // Load backend product image recursively
                            val imageView = findImageView(card)
                            if (imageView != null) {
                                ProductImageMapper.loadProductImage(imageView, product.image, 0, product.name)
                            }

                            // Update text views inside card
                            val textViews = mutableListOf<TextView>()
                            findAllTextViews(card, textViews)
                            
                            var nameTv: TextView? = null
                            var priceTv: TextView? = null
                            textViews.forEach { tv ->
                                val t = tv.text.toString()
                                if (t.length > 3 && !t.contains("BEST", true) && !t.contains("₹") && !t.contains("Insecticide", true) && !t.contains("Fungicide", true) && !t.contains("Herbicide", true) && !t.contains("FMC", true) && nameTv == null) {
                                    nameTv = tv
                                }
                            }
                            nameTv?.text = product.name

                            val priceStr = product.minPrice ?: "450.00"
                            val priceInt = priceStr.toDoubleOrNull()?.toInt() ?: 450

                            textViews.forEach { tv ->
                                val t = tv.text.toString()
                                if (t.contains("₹") || t == "₹1,050") {
                                    priceTv = tv
                                }
                            }
                            priceTv?.text = "₹$priceStr"

                            addBtn.setOnClickListener {
                                addToCart(product.name, product.category ?: "Insecticide", priceInt, priceInt + 200, "16% OFF", R.drawable.img_npk)
                            }
                            card.setOnClickListener {
                                navigateToDetail(product.name, R.drawable.img_npk, "₹$priceStr", "₹${priceInt + 200}")
                            }
                        } else {
                            card.visibility = View.GONE
                        }
                    }
                } else {
                    cards.forEach { it.first.visibility = View.GONE }
                }
            } else {
                cards.forEach { it.first.visibility = View.GONE }
            }
        }
    }

    private fun findImageView(viewGroup: ViewGroup): ImageView? {
        for (i in 0 until viewGroup.childCount) {
            val child = viewGroup.getChildAt(i)
            if (child is ImageView) return child
            else if (child is ViewGroup) {
                val found = findImageView(child)
                if (found != null) return found
            }
        }
        return null
    }

    private fun findAllTextViews(viewGroup: ViewGroup, list: MutableList<TextView>) {
        for (i in 0 until viewGroup.childCount) {
            val child = viewGroup.getChildAt(i)
            if (child is TextView) {
                list.add(child)
            } else if (child is ViewGroup) {
                findAllTextViews(child, list)
            }
        }
    }

    private fun setupHeader() {
        val headerView = binding.root.findViewById<View>(R.id.headerActions)
        HeaderHandler.setupHeader(this, headerView, viewModel)

        binding.btnBack.setOnClickListener {
            if (!findNavController().popBackStack()) {
                findNavController().navigate(R.id.allCropProblemsFragment)
            }
        }
    }

    private fun setupClickListeners() {
        // Crop Detail Button
        binding.btnCropDetail.setOnClickListener {
            val bundle = Bundle().apply { putInt("cropId", currentCropId) }
            findNavController().navigate(R.id.cropDetailFragment, bundle)
        }

        // Action Buttons
        binding.btnHowToUse.setOnClickListener {
            Toast.makeText(requireContext(), "Opening How to Use video guide...", Toast.LENGTH_SHORT).show()
        }
        binding.btnSafetyGuide.setOnClickListener {
            Toast.makeText(requireContext(), "Opening Chemical Safety Guide...", Toast.LENGTH_SHORT).show()
        }
        binding.btnFilterProducts.setOnClickListener {
            Toast.makeText(requireContext(), "Filter products clicked", Toast.LENGTH_SHORT).show()
        }

        // Navigation Tabs
        binding.tabSolutions.setOnClickListener {
            Toast.makeText(requireContext(), "Solutions tab selected", Toast.LENGTH_SHORT).show()
        }
        binding.tabBioControl.setOnClickListener {
            Toast.makeText(requireContext(), "Biological Control tab selected", Toast.LENGTH_SHORT).show()
        }
        binding.tabIpmGuide.setOnClickListener {
            Toast.makeText(requireContext(), "IPM Guide tab selected", Toast.LENGTH_SHORT).show()
        }
        binding.tabSymptoms.setOnClickListener {
            Toast.makeText(requireContext(), "Symptoms tab selected", Toast.LENGTH_SHORT).show()
        }
        binding.tabLifeCycle.setOnClickListener {
            Toast.makeText(requireContext(), "Life Cycle tab selected", Toast.LENGTH_SHORT).show()
        }

        // Add to Cart Listeners (fallbacks)
        binding.btnAddToCart1.setOnClickListener { addToCart("Coragen®", "Insecticide", 1050, 1250, "16% OFF", R.drawable.img_npk) }
        binding.btnAddToCart2.setOnClickListener { addToCart("Proclaim®", "Insecticide", 70, 90, "22% OFF", R.drawable.img_cypermethrin) }
        binding.btnAddToCart3.setOnClickListener { addToCart("Steward®", "Insecticide", 580, 700, "17% OFF", R.drawable.img_fungicides) }
        binding.btnAddToCart4.setOnClickListener { addToCart("Belt®", "Insecticide", 580, 700, "17% OFF", R.drawable.img_urea) }
        binding.btnAddToCart5.setOnClickListener { addToCart("Virtako® Plus", "Insecticide", 950, 1150, "17% OFF", R.drawable.img_micro) }
        binding.btnAddToCart6.setOnClickListener { addToCart("Delegate®", "Insecticide", 620, 750, "17% OFF", R.drawable.img_glyphosate) }
        binding.btnAddToCart7.setOnClickListener { addToCart("Tracer®", "Insecticide", 220, 280, "21% OFF", R.drawable.img_neem_oil) }
        binding.btnAddToCart8.setOnClickListener { addToCart("Rynaxypyr®", "Insecticide", 1050, 1250, "16% OFF", R.drawable.img_npk) }
        binding.btnAddToCart9.setOnClickListener { addToCart("Irxan®", "Insecticide", 1000, 1200, "16% OFF", R.drawable.img_cypermethrin) }
        binding.btnAddToCart10.setOnClickListener { addToCart("Nimitz®", "Insecticide", 200, 250, "20% OFF", R.drawable.img_fungicides) }

        // Product Cards
        binding.cardProd1.setOnClickListener { navigateToDetail("Coragen®", R.drawable.img_npk, "₹1,050", "₹1,250") }
        binding.cardProd2.setOnClickListener { navigateToDetail("Proclaim®", R.drawable.img_cypermethrin, "₹70", "₹90") }
        binding.cardProd3.setOnClickListener { navigateToDetail("Steward®", R.drawable.img_fungicides, "₹580", "₹700") }
        binding.cardProd4.setOnClickListener { navigateToDetail("Belt®", R.drawable.img_urea, "₹580", "₹700") }
        binding.cardProd5.setOnClickListener { navigateToDetail("Virtako® Plus", R.drawable.img_micro, "₹950", "₹1,150") }
        binding.cardProd6.setOnClickListener { navigateToDetail("Delegate®", R.drawable.img_glyphosate, "₹620", "₹750") }
        binding.cardProd7.setOnClickListener { navigateToDetail("Tracer®", R.drawable.img_neem_oil, "₹220", "₹280") }
        binding.cardProd8.setOnClickListener { navigateToDetail("Rynaxypyr®", R.drawable.img_npk, "₹1,050", "₹1,250") }
        binding.cardProd9.setOnClickListener { navigateToDetail("Irxan®", R.drawable.img_cypermethrin, "₹1,000", "₹1,200") }
        binding.cardProd10.setOnClickListener { navigateToDetail("Nimitz®", R.drawable.img_fungicides, "₹200", "₹250") }

        // Pagination
        binding.btnProdPage1.setOnClickListener { Toast.makeText(requireContext(), "Page 1 selected", Toast.LENGTH_SHORT).show() }
        binding.btnProdPage2.setOnClickListener { Toast.makeText(requireContext(), "Page 2 selected", Toast.LENGTH_SHORT).show() }
        binding.btnProdPage3.setOnClickListener { Toast.makeText(requireContext(), "Page 3 selected", Toast.LENGTH_SHORT).show() }
    }

    private fun addToCart(name: String, cat: String, price: Int, oldPrice: Int, disc: String, img: Int) {
        val item = CartItem(
            id = name,
            name = name,
            category = cat,
            size = "50 ml",
            price = price,
            oldPrice = oldPrice,
            discount = false,
            discountText = disc,
            imageResId = img
        )
        viewModel.addToCart(item)
        findNavController().navigate(R.id.cartBottomSheetFragment)
    }

    private fun navigateToDetail(name: String, image: Int, price: String, oldPrice: String) {
        val bundle = Bundle().apply {
            putString("productName", name)
            putInt("productImage", image)
            putString("productPrice", price)
            putString("productOldPrice", oldPrice)
        }
        findNavController().navigate(R.id.productDetailFragment, bundle)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
