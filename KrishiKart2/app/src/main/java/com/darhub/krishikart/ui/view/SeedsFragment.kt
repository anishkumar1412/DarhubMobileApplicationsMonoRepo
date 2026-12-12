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
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.cardview.widget.CardView
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.navigation.fragment.findNavController
import com.darhub.krishikart.R
import com.darhub.krishikart.data.repository.MainRepository
import com.darhub.krishikart.ui.util.HeaderHandler
import com.darhub.krishikart.ui.util.ProductImageMapper
import com.darhub.krishikart.ui.viewmodel.MainViewModel
import com.darhub.krishikart.ui.viewmodel.ViewModelFactory
import java.util.Locale

class SeedsFragment : Fragment() {

    private lateinit var viewModel: MainViewModel
    private var etSearch: EditText? = null

    private val speechLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val data = result.data
            val results = data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            if (!results.isNullOrEmpty()) {
                etSearch?.setText(results[0])
            }
        }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? {
        val view = inflater.inflate(R.layout.fragment_seeds, container, false)
        val repository = MainRepository()
        val factory = ViewModelFactory(repository)
        viewModel = ViewModelProvider(requireActivity(), factory).get(MainViewModel::class.java)
        etSearch = view.findViewById(R.id.etSearch)
        return view
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupHeader(view)
        setupClickListeners(view)
        applyStrikeThrough(view)

        // Fetch live Seeds products from Alkab API
        viewModel.fetchProductsByCategoryFromApi("Seeds")
        observeFilteredProducts(view)
    }

    private fun setupHeader(view: View) {
        val headerView = view.findViewById<View>(R.id.headerActions)
        HeaderHandler.setupHeader(this, headerView, viewModel)
    }

    private fun applyStrikeThrough(view: View) {
        val priceIds = listOf(R.id.tvOldPriceSeed1, R.id.tvOldPriceSeed2, R.id.tvOldPriceSeed3, R.id.tvOldPriceSeed4, R.id.tvOldPriceSeed5, R.id.tvOldPriceSeed6)
        for (id in priceIds) { view.findViewById<TextView>(id)?.let { it.paintFlags = it.paintFlags or Paint.STRIKE_THRU_TEXT_FLAG } }
    }

    private fun observeFilteredProducts(view: View) {
        viewModel.filteredApiProducts.observe(viewLifecycleOwner) { products ->
            val card1 = view.findViewById<View>(R.id.cardProduct1)
            val card2 = view.findViewById<View>(R.id.cardProduct2)
            val card3 = view.findViewById<View>(R.id.cardProduct3)
            val card4 = view.findViewById<View>(R.id.cardProduct4)
            val card5 = view.findViewById<View>(R.id.cardProduct5)
            val card6 = view.findViewById<View>(R.id.cardProduct6)

            val cards = listOf(card1, card2, card3, card4, card5, card6)
            cards.forEachIndexed { index, card ->
                val product = products?.getOrNull(index)
                if (product != null) {
                    card?.visibility = View.VISIBLE

                    val container = card as? ViewGroup
                    val linearLayout = container?.getChildAt(0) as? ViewGroup

                    // Bind Product Image from Backend URL
                    val imageRelLayout = linearLayout?.getChildAt(0) as? ViewGroup
                    val productImageView = ProductImageMapper.findProductImageView(imageRelLayout)
                    val backendImageUrl = product.imageUrls.firstOrNull()

                    if (productImageView != null) {
                        ProductImageMapper.loadProductImage(
                            imageView = productImageView,
                            imageUrl = backendImageUrl,
                            productName = product.name
                        )
                    }

                    val nameTv = linearLayout?.getChildAt(1) as? TextView
                    if (nameTv != null) {
                        nameTv.text = product.name
                    }
                    val priceContainer = linearLayout?.getChildAt(2) as? ViewGroup
                    val priceTv = priceContainer?.getChildAt(0) as? TextView
                    val oldPriceTv = priceContainer?.getChildAt(1) as? TextView

                    if (priceTv != null) {
                        priceTv.text = "₹${product.price.toInt()}"
                    }

                    val oldPriceVal = product.oldPrice
                    val hasValidOldPrice = oldPriceVal != null && oldPriceVal > product.price
                    if (oldPriceTv != null) {
                        if (hasValidOldPrice && oldPriceVal != null) {
                            oldPriceTv.visibility = View.VISIBLE
                            oldPriceTv.text = "₹${oldPriceVal.toInt()}"
                            oldPriceTv.paintFlags = oldPriceTv.paintFlags or Paint.STRIKE_THRU_TEXT_FLAG
                        } else {
                            oldPriceTv.visibility = View.GONE
                        }
                    }

                    // Handle discount badge on product image
                    val discountTv = (0 until (imageRelLayout?.childCount ?: 0))
                        .mapNotNull { imageRelLayout?.getChildAt(it) as? TextView }
                        .firstOrNull()

                    if (hasValidOldPrice && oldPriceVal != null && discountTv != null) {
                        discountTv.visibility = View.VISIBLE
                        val discPct = (((oldPriceVal - product.price) / oldPriceVal) * 100).toInt()
                        discountTv.text = if (discPct > 0) "$discPct% OFF" else "OFF"
                    } else {
                        discountTv?.visibility = View.GONE
                    }

                    val priceStr = "₹${product.price.toInt()}"
                    val oldPriceStr = if (hasValidOldPrice && oldPriceVal != null) "₹${oldPriceVal.toInt()}" else ""
                    card?.setOnClickListener {
                        navigateToDetail(product.name, 0, priceStr, oldPriceStr, backendImageUrl)
                    }
                } else {
                    card?.visibility = View.GONE
                }
            }
        }
    }

    private fun setupClickListeners(view: View) {
        view.findViewById<View>(R.id.btnBack)?.setOnClickListener { findNavController().popBackStack() }
        view.findViewById<View>(R.id.ivMic)?.setOnClickListener { startVoiceRecognition() }

        // Product Click Listeners
        view.findViewById<View>(R.id.cardProduct1)?.setOnClickListener { navigateToDetail(getString(R.string.product_paddy), R.drawable.img_paddy_seed, getString(R.string.price_280), getString(R.string.price_350)) }
        view.findViewById<View>(R.id.cardProduct2)?.setOnClickListener { navigateToDetail(getString(R.string.product_tomato), R.drawable.img_tomato_seeds, getString(R.string.price_170), getString(R.string.price_200)) }
        view.findViewById<View>(R.id.cardProduct3)?.setOnClickListener { navigateToDetail(getString(R.string.product_chilli), R.drawable.img_chilli_seeds, getString(R.string.price_160), getString(R.string.price_190)) }
        view.findViewById<View>(R.id.cardProduct4)?.setOnClickListener { navigateToDetail(getString(R.string.product_cotton), R.drawable.img_cotton_seeds, getString(R.string.price_520), getString(R.string.price_580)) }
        view.findViewById<View>(R.id.cardProduct5)?.setOnClickListener { navigateToDetail(getString(R.string.product_maize), R.drawable.img_maize_seeds, getString(R.string.price_240), getString(R.string.price_270)) }
        view.findViewById<View>(R.id.cardProduct6)?.setOnClickListener { navigateToDetail(getString(R.string.product_brinjal), R.drawable.img_brinjal_seeds, getString(R.string.price_150), getString(R.string.price_165)) }

        // Subcategory Filter Click Listeners
        val btnAll = view.findViewById<View>(R.id.btnSubcatAll)
        val btnVeg = view.findViewById<View>(R.id.btnSubcatVeg)
        val btnField = view.findViewById<View>(R.id.btnSubcatField)
        val btnFlower = view.findViewById<View>(R.id.btnSubcatFlower)
        val btnFruit = view.findViewById<View>(R.id.btnSubcatFruit)
        val btnHerb = view.findViewById<View>(R.id.btnSubcatHerb)
        val btnMore = view.findViewById<View>(R.id.btnSubcatMore)

        val subcatButtons = listOf(btnAll, btnVeg, btnField, btnFlower, btnFruit, btnHerb, btnMore)

        btnAll?.setOnClickListener {
            updateSubcategorySelection(btnAll, subcatButtons)
            viewModel.fetchProductsByCategoryFromApi("Seeds")
        }
        btnVeg?.setOnClickListener {
            updateSubcategorySelection(btnVeg, subcatButtons)
            viewModel.fetchProductsByCategoryFromApi("Seeds", "Vegetable")
        }
        btnField?.setOnClickListener {
            updateSubcategorySelection(btnField, subcatButtons)
            viewModel.fetchProductsByCategoryFromApi("Seeds", "Field")
        }
        btnFlower?.setOnClickListener {
            updateSubcategorySelection(btnFlower, subcatButtons)
            viewModel.fetchProductsByCategoryFromApi("Seeds", "Flower")
        }
        btnFruit?.setOnClickListener {
            updateSubcategorySelection(btnFruit, subcatButtons)
            viewModel.fetchProductsByCategoryFromApi("Seeds", "Fruit")
        }
        btnHerb?.setOnClickListener {
            updateSubcategorySelection(btnHerb, subcatButtons)
            viewModel.fetchProductsByCategoryFromApi("Seeds", "Herb")
        }
        btnMore?.setOnClickListener {
            updateSubcategorySelection(btnMore, subcatButtons)
            viewModel.fetchProductsByCategoryFromApi("Seeds")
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

    private fun navigateToDetail(name: String, image: Int, price: String, oldPrice: String, imageUrl: String? = null) {
        val bundle = Bundle().apply {
            putString("productName", name)
            putInt("productImage", image)
            putString("productImageUrl", imageUrl)
            putString("productPrice", price)
            putString("productOldPrice", oldPrice)
        }
        findNavController().navigate(R.id.productDetailFragment, bundle)
    }

    private fun startVoiceRecognition() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
            putExtra(RecognizerIntent.EXTRA_PROMPT, getString(R.string.search_hint_seeds))
        }
        try { speechLauncher.launch(intent) } catch (e: Exception) { Toast.makeText(requireContext(), "Voice search not supported", Toast.LENGTH_SHORT).show() }
    }
}
