package com.darhub.krishikart.ui.view

import android.app.Activity
import android.content.Intent
import android.graphics.Paint
import android.graphics.Typeface
import android.os.Bundle
import android.speech.RecognizerIntent
import android.util.TypedValue
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.cardview.widget.CardView
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.navigation.fragment.findNavController
import com.bumptech.glide.Glide
import com.darhub.krishikart.R
import com.darhub.krishikart.data.model.CartItem
import com.darhub.krishikart.data.repository.MainRepository
import com.darhub.krishikart.databinding.FragmentOrganicManureBinding
import com.darhub.krishikart.ui.util.HeaderHandler
import com.darhub.krishikart.ui.util.ProductImageMapper
import com.darhub.krishikart.ui.viewmodel.MainViewModel
import com.darhub.krishikart.ui.viewmodel.ViewModelFactory
import java.util.Locale

class OrganicManureFragment : Fragment() {

    private var _binding: FragmentOrganicManureBinding? = null
    private val binding get() = _binding!!

    private lateinit var viewModel: MainViewModel

    private val speechLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val data = result.data
            val results = data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            if (!results.isNullOrEmpty()) {
                binding.etSearch.setText(results[0])
            }
        }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentOrganicManureBinding.inflate(inflater, container, false)
        val repository = MainRepository()
        val factory = ViewModelFactory(repository)
        viewModel = ViewModelProvider(requireActivity(), factory).get(MainViewModel::class.java)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val headerView = view.findViewById<View>(R.id.headerActions)
        if (headerView != null) {
            HeaderHandler.setupHeader(this, headerView, viewModel)
        }
        setupClickListeners()
        applyStrikeThrough()

        // Fetch live Organic Manure products from Alkab API
        viewModel.fetchProductsByCategoryFromApi("Organic")
        observeFilteredProducts()
    }

    private fun applyStrikeThrough() {
        val priceViews = listOf(binding.tvOldPriceOrg1, binding.tvOldPriceOrg2, binding.tvOldPriceOrg3, binding.tvOldPriceOrg4, binding.tvOldPriceOrg5, binding.tvOldPriceOrg6)
        for (textView in priceViews) { textView.paintFlags = textView.paintFlags or Paint.STRIKE_THRU_TEXT_FLAG }
    }

    private fun observeFilteredProducts() {
        viewModel.filteredApiProducts.observe(viewLifecycleOwner) { products ->
            val cards = listOf(
                binding.cardProduct1,
                binding.cardProduct2,
                binding.cardProduct3,
                binding.cardProduct4,
                binding.cardProduct5,
                binding.cardProduct6
            )
            cards.forEachIndexed { index, card ->
                val product = products?.getOrNull(index)
                if (product != null) {
                    card.visibility = View.VISIBLE

                    val container = card as? ViewGroup
                    val linearLayout = container?.getChildAt(0) as? ViewGroup
                    
                    // Bind image dynamically using Glide
                    val relativeLayout = linearLayout?.getChildAt(0) as? ViewGroup
                    val imageView = ProductImageMapper.findProductImageView(relativeLayout)
                    val imageUrl = product.imageUrls.firstOrNull()
                    val specificImg = ProductImageMapper.getSpecificImageResForProduct(product.name)

                    if (imageView != null) {
                        ProductImageMapper.loadProductImage(
                            imageView = imageView,
                            imageUrl = imageUrl,
                            productName = product.name
                        )
                    }

                    // Handle Discount Badge visibility dynamically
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

                    val nameTv = linearLayout?.getChildAt(1) as? TextView
                    if (nameTv != null) {
                        nameTv.text = product.name
                    }
                    val priceContainer = linearLayout?.getChildAt(2) as? ViewGroup
                    val priceTv = priceContainer?.getChildAt(0) as? TextView
                    if (priceTv != null) {
                        priceTv.text = "₹${product.price.toInt()}"
                    }

                    val priceStr = "₹${product.price.toInt()}"
                    val oldPriceStr = "₹${product.oldPrice?.toInt() ?: (product.price * 1.15).toInt()}"
                    card.setOnClickListener {
                        navigateToDetail(product.name, specificImg, priceStr, oldPriceStr)
                    }

                    val btnAdd = linearLayout?.getChildAt(3)
                    btnAdd?.setOnClickListener {
                        addToCart(product.name, product.price.toInt(), product.oldPrice?.toInt() ?: (product.price * 1.15).toInt(), specificImg, imageUrl)
                    }
                } else {
                    card.visibility = View.GONE
                }
            }
        }
    }

    private fun setupClickListeners() {
        binding.btnBack.setOnClickListener { findNavController().popBackStack() }
        binding.ivMic.setOnClickListener { startVoiceRecognition() }
        binding.cardProduct2.setOnClickListener { navigateToDetail(getString(R.string.product_organic_manure), R.drawable.img_organic_manure, getString(R.string.price_220), getString(R.string.price_250)) }
        binding.cardProduct3.setOnClickListener { navigateToDetail(getString(R.string.product_neem_cake), R.drawable.img_neem_cake_powder, getString(R.string.price_180), getString(R.string.price_210)) }
        binding.cardProduct4.setOnClickListener { navigateToDetail(getString(R.string.product_cow_dung), R.drawable.img_cow_dung_manure, getString(R.string.price_150), getString(R.string.price_180)) }
        binding.cardProduct5.setOnClickListener { navigateToDetail(getString(R.string.product_organic_compost), R.drawable.img_organic_compost, getString(R.string.price_200), getString(R.string.price_230)) }
        binding.cardProduct6.setOnClickListener { navigateToDetail(getString(R.string.product_bio_fertilizer), R.drawable.img_bio_fertilizer, getString(R.string.price_260), getString(R.string.price_290)) }

        // Subcategory Filter Click Listeners
        val subcatButtons = listOf(
            binding.btnSubcatAll,
            binding.btnSubcatVermicompost,
            binding.btnSubcatOrganicManure,
            binding.btnSubcatCompost,
            binding.btnSubcatNeemCake,
            binding.btnSubcatCowDung,
            binding.btnSubcatMore
        )

        binding.btnSubcatAll.setOnClickListener {
            updateSubcategorySelection(binding.btnSubcatAll, subcatButtons)
            viewModel.fetchProductsByCategoryFromApi("Organic")
        }
        binding.btnSubcatVermicompost.setOnClickListener {
            updateSubcategorySelection(binding.btnSubcatVermicompost, subcatButtons)
            viewModel.fetchProductsByCategoryFromApi("Organic", "Vermicompost")
        }
        binding.btnSubcatOrganicManure.setOnClickListener {
            updateSubcategorySelection(binding.btnSubcatOrganicManure, subcatButtons)
            viewModel.fetchProductsByCategoryFromApi("Organic", "Manure")
        }
        binding.btnSubcatCompost.setOnClickListener {
            updateSubcategorySelection(binding.btnSubcatCompost, subcatButtons)
            viewModel.fetchProductsByCategoryFromApi("Organic", "Compost")
        }
        binding.btnSubcatNeemCake.setOnClickListener {
            updateSubcategorySelection(binding.btnSubcatNeemCake, subcatButtons)
            viewModel.fetchProductsByCategoryFromApi("Organic", "Neem")
        }
        binding.btnSubcatCowDung.setOnClickListener {
            updateSubcategorySelection(binding.btnSubcatCowDung, subcatButtons)
            viewModel.fetchProductsByCategoryFromApi("Organic", "Cow Dung")
        }
        binding.btnSubcatMore.setOnClickListener {
            updateSubcategorySelection(binding.btnSubcatMore, subcatButtons)
            viewModel.fetchProductsByCategoryFromApi("Organic")
        }
    }

    private fun updateSubcategorySelection(selectedBtn: View?, subcatButtons: List<View?>) {
        val context = context ?: return
        val greenColor = ContextCompat.getColor(context, R.color.primary_green)
        val whiteColor = ContextCompat.getColor(context, R.color.white)
        val blackColor = ContextCompat.getColor(context, R.color.black)
        val grayColor = ContextCompat.getColor(context, R.color.text_gray)

        subcatButtons.forEach { view ->
            if (view == null) return@forEach
            val isSelected = (view == selectedBtn)
            val container = view as? ViewGroup ?: return@forEach
            val cardView = container.getChildAt(0) as? CardView
            val labelTv = container.getChildAt(1) as? TextView

            if (isSelected) {
                cardView?.setCardBackgroundColor(greenColor)
                cardView?.cardElevation = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, 2f, resources.displayMetrics)
                val innerView = cardView?.getChildAt(0)
                if (innerView is TextView) {
                    innerView.setTextColor(whiteColor)
                } else if (innerView is ImageView) {
                    innerView.setColorFilter(whiteColor)
                }
                labelTv?.setTextColor(blackColor)
                labelTv?.setTypeface(null, Typeface.BOLD)
            } else {
                cardView?.setCardBackgroundColor(whiteColor)
                cardView?.cardElevation = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, 1f, resources.displayMetrics)
                val innerView = cardView?.getChildAt(0)
                if (innerView is TextView) {
                    innerView.setTextColor(greenColor)
                } else if (innerView is ImageView) {
                    innerView.clearColorFilter()
                }
                labelTv?.setTextColor(grayColor)
                labelTv?.setTypeface(null, Typeface.NORMAL)
            }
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

    private fun addToCart(name: String, price: Int, oldPrice: Int, image: Int, imageUrl: String? = null) {
        val item = CartItem(
            id = name,
            name = name,
            category = "Organic Manure",
            size = "1 kg",
            price = price,
            oldPrice = oldPrice,
            discount = false,
            discountText = "15% OFF",
            imageResId = if (image != 0) image else ProductImageMapper.getImageResForProduct(name),
            imageUrl = imageUrl
        )
        viewModel.addToCart(item)
        Toast.makeText(requireContext(), "$name added to cart", Toast.LENGTH_SHORT).show()
    }

    private fun startVoiceRecognition() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
            putExtra(RecognizerIntent.EXTRA_PROMPT, getString(R.string.search_hint_organic))
        }
        try { speechLauncher.launch(intent) } catch (e: Exception) { Toast.makeText(requireContext(), "Voice search not supported", Toast.LENGTH_SHORT).show() }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
