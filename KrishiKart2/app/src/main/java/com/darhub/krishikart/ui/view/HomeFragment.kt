package com.darhub.krishikart.ui.view

import android.app.Activity
import android.content.Intent
import android.graphics.Paint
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
import android.widget.ImageView
import android.widget.TextView
import com.bumptech.glide.Glide
import com.darhub.krishikart.ui.util.ProductImageMapper
import com.darhub.krishikart.R
import com.darhub.krishikart.data.model.CartItem
import com.darhub.krishikart.data.model.ProductDetail
import com.darhub.krishikart.data.repository.MainRepository
import com.darhub.krishikart.databinding.FragmentHomeBinding
import com.darhub.krishikart.ui.adapter.HomeCategoryAdapter
import com.darhub.krishikart.ui.util.HeaderHandler
import com.darhub.krishikart.ui.viewmodel.MainViewModel
import com.darhub.krishikart.ui.viewmodel.ViewModelFactory
import java.util.Locale

class HomeFragment : Fragment() {

    private var _binding: FragmentHomeBinding? = null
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
        _binding = FragmentHomeBinding.inflate(inflater, container, false)
        
        val repository = MainRepository()
        val factory = ViewModelFactory(repository)
        viewModel = ViewModelProvider(requireActivity(), factory).get(MainViewModel::class.java)
        
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        setupHeader()
        setupClickListeners()
        applyStrikeThrough()
        observeApiProducts()
    }

    private fun setupHeader() {
        val headerView = binding.root.findViewById<View>(R.id.headerActions)
        HeaderHandler.setupHeader(this, headerView, viewModel)
    }

    private fun applyStrikeThrough() {
        binding.tvOldPrice1.paintFlags = binding.tvOldPrice1.paintFlags or Paint.STRIKE_THRU_TEXT_FLAG
        binding.tvOldPrice2.paintFlags = binding.tvOldPrice2.paintFlags or Paint.STRIKE_THRU_TEXT_FLAG
        binding.tvOldPrice3.paintFlags = binding.tvOldPrice3.paintFlags or Paint.STRIKE_THRU_TEXT_FLAG
        binding.tvOldPrice4.paintFlags = binding.tvOldPrice4.paintFlags or Paint.STRIKE_THRU_TEXT_FLAG
    }

    private fun observeApiProducts() {
        viewModel.categories.observe(viewLifecycleOwner) { categories ->
            if (categories.isNotEmpty()) {
                val adapter = HomeCategoryAdapter(categories) { category ->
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
                binding.rvHomeCategories.adapter = adapter
            }
        }

        viewModel.apiProducts.observe(viewLifecycleOwner) { products ->
            if (!products.isNullOrEmpty()) {
                val dealCards = listOf(binding.cvDeal1, binding.cvDeal2, binding.cvDeal3, binding.cvDeal4)
                dealCards.forEachIndexed { index, cardView ->
                    val product = products.getOrNull(index)
                    if (product != null) {
                        bindDeal(product, cardView, R.drawable.img_npk) { p ->
                            addToCart(p.name, p.category, p.price.toInt(), p.oldPrice?.toInt() ?: (p.price * 1.15).toInt(), "15% OFF", ProductImageMapper.getImageResForProduct(p.name), p.imageUrls.firstOrNull())
                        }
                    }
                }

                val sellerCards = listOf(binding.cvSeller1, binding.cvSeller2, binding.cvSeller3)
                sellerCards.forEachIndexed { index, cardView ->
                    val product = products.getOrNull(index + 4) ?: products.getOrNull(index)
                    if (product != null) {
                        bindDeal(product, cardView, R.drawable.img_dap) { p ->
                            addToCart(p.name, p.category, p.price.toInt(), p.oldPrice?.toInt() ?: (p.price * 1.15).toInt(), "15% OFF", ProductImageMapper.getImageResForProduct(p.name), p.imageUrls.firstOrNull())
                        }
                    }
                }
            }
        }
    }

    private fun bindDeal(product: ProductDetail?, cardView: View, fallbackImage: Int, onAddToCart: (ProductDetail) -> Unit) {
        if (product == null) return

        val container = (cardView as? ViewGroup)?.getChildAt(0) as? ViewGroup
        if (container != null) {
            // 1. Image
            val relativeLayout = container.getChildAt(0) as? ViewGroup
            val imageView = relativeLayout?.getChildAt(0) as? ImageView
            val mappedImg = ProductImageMapper.getImageResForProduct(product.name)
            val imageUrl = product.imageUrls.firstOrNull()

            if (imageView != null) {
                if (!imageUrl.isNullOrEmpty()) {
                    val fullUrl = if (imageUrl.startsWith("http://") || imageUrl.startsWith("https://")) {
                        imageUrl
                    } else {
                        "http://139.59.28.202:5000/" + imageUrl.removePrefix("/")
                    }
                    Glide.with(this)
                        .load(fullUrl)
                        .placeholder(mappedImg)
                        .error(mappedImg)
                        .into(imageView)
                } else {
                    imageView.setImageResource(mappedImg)
                }
            }

            // Handle Discount Badge visibility
            val discountTv = (0 until (relativeLayout?.childCount ?: 0))
                .mapNotNull { relativeLayout?.getChildAt(it) as? TextView }
                .firstOrNull()
            val greenLineView = (0 until (relativeLayout?.childCount ?: 0))
                .mapNotNull { relativeLayout?.getChildAt(it) }
                .firstOrNull { it !is ImageView && it !is TextView }

            val showDiscount = product.discount || product.hasDiscount
            if (showDiscount && discountTv != null) {
                discountTv.visibility = View.VISIBLE
                greenLineView?.visibility = View.VISIBLE
                val oldVal = product.oldPrice ?: (product.price * 1.15)
                val calc = if (oldVal > product.price && oldVal > 0) {
                    (((oldVal - product.price) / oldVal) * 100).toInt()
                } else 0
                discountTv.text = if (calc > 0) "$calc% OFF" else "15% OFF"
            } else {
                discountTv?.visibility = View.GONE
                greenLineView?.visibility = View.GONE
            }

            // 2. Product Name
            val nameTv = container.getChildAt(1) as? TextView
            if (nameTv != null) {
                nameTv.text = product.name
            }

            // 3. Price Container
            val priceContainer = container.getChildAt(2) as? ViewGroup
            val priceTv = priceContainer?.getChildAt(0) as? TextView
            val oldPriceTv = priceContainer?.getChildAt(1) as? TextView

            val currentPrice = product.price.toInt()
            val oldPrice = product.oldPrice?.toInt() ?: (product.price * 1.15).toInt()

            if (priceTv != null) {
                priceTv.text = "₹$currentPrice"
            }
            if (oldPriceTv != null) {
                oldPriceTv.visibility = View.VISIBLE
                oldPriceTv.text = "₹$oldPrice"
                oldPriceTv.paintFlags = oldPriceTv.paintFlags or Paint.STRIKE_THRU_TEXT_FLAG
            }

            // 4. Add Button
            val btnAdd = container.getChildAt(3)
            btnAdd?.setOnClickListener {
                onAddToCart(product)
            }
        }

        val priceStr = "₹${product.price.toInt()}"
        val oldPriceStr = "₹${product.oldPrice?.toInt() ?: (product.price * 1.15).toInt()}"
        val mappedImage = ProductImageMapper.getImageResForProduct(product.name)
        cardView.setOnClickListener {
            navigateToDetail(product.name, mappedImage, priceStr, oldPriceStr)
        }
    }

    private fun setupClickListeners() {
        binding.ivMic.setOnClickListener {
            startVoiceRecognition()
        }

        binding.etSearch.setOnEditorActionListener { _, _, _ ->
            val query = binding.etSearch.text.toString()
            if (query.isNotEmpty()) {
                Toast.makeText(requireContext(), "Searching for: $query", Toast.LENGTH_SHORT).show()
            }
            true
        }

        binding.btnViewAllDeals.setOnClickListener {
            findNavController().navigate(R.id.dealOfTheDayFragment)
        }

        binding.btnViewAllBestSellers.setOnClickListener {
            findNavController().navigate(R.id.bestSellersFragment)
        }

        binding.btnViewAllLearnGrow.setOnClickListener {
            findNavController().navigate(R.id.learnGrowFragment)
        }

        binding.cardGrowMore.setOnClickListener {
            findNavController().navigate(R.id.comboOffersFragment)
        }

        // Deal Clicks
        binding.cvDeal1.setOnClickListener {
            navigateToDetail("NPK 19:19:19 (100% Water Soluble)", R.drawable.img_npk, "₹320", "₹400")
        }
        binding.cvDeal2.setOnClickListener {
            navigateToDetail("Broad Spectrum Insecticide", R.drawable.img_insecticide, "₹315", "₹370")
        }
        binding.cvDeal3.setOnClickListener {
            navigateToDetail("Systemic Fungicide", R.drawable.img_fungicides, "₹255", "₹300")
        }
        binding.cvDeal4.setOnClickListener {
            navigateToDetail("Premium Vermicompost", R.drawable.img_vermicompost, "₹225", "₹300")
        }

        // Seller Clicks
        binding.cvSeller1.setOnClickListener {
            navigateToDetail("DAP Fertilizer", R.drawable.img_dap, "₹275", "₹325")
        }
        binding.cvSeller2.setOnClickListener {
            navigateToDetail("Cypermethrin 10% EC", R.drawable.img_cypermethrin, "₹249", "₹295")
        }
        binding.cvSeller3.setOnClickListener {
            navigateToDetail("Urea 46% N", R.drawable.img_urea, "₹266", "₹310")
        }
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

    private fun addToCart(name: String, cat: String, price: Int, oldPrice: Int, disc: String, img: Int, imageUrl: String? = null) {
        val item = CartItem(
            id = name,
            name = name,
            category = cat,
            size = "1 kg",
            price = price,
            oldPrice = oldPrice,
            discount = false,
            discountText = disc,
            imageResId = if (img != 0) img else ProductImageMapper.getImageResForProduct(name),
            imageUrl = imageUrl
        )
        viewModel.addToCart(item)
        Toast.makeText(requireContext(), "$name added to cart", Toast.LENGTH_SHORT).show()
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
