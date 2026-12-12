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
import com.bumptech.glide.Glide
import com.darhub.krishikart.R
import com.darhub.krishikart.data.model.CartItem
import com.darhub.krishikart.data.repository.MainRepository
import com.darhub.krishikart.ui.util.HeaderHandler
import com.darhub.krishikart.ui.util.ProductImageMapper
import com.darhub.krishikart.ui.viewmodel.MainViewModel
import com.darhub.krishikart.ui.viewmodel.ViewModelFactory
import java.util.Locale

class PesticidesFragment : Fragment() {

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
        val view = inflater.inflate(R.layout.fragment_pesticides, container, false)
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
        
        // Fetch live Pesticides products from Alkab API
        viewModel.fetchProductsByCategoryFromApi("Pesticides")
        observeFilteredProducts(view)
    }

    private fun setupHeader(view: View) {
        val headerView = view.findViewById<View>(R.id.headerActions)
        HeaderHandler.setupHeader(this, headerView, viewModel)
    }

    private fun applyStrikeThrough(view: View) {
        val priceIds = listOf(R.id.tvOldPricePest1, R.id.tvOldPricePest2, R.id.tvOldPricePest3, R.id.tvOldPricePest4, R.id.tvOldPricePest5, R.id.tvOldPricePest6)
        for (id in priceIds) { view.findViewById<TextView>(id)?.let { it.paintFlags = it.paintFlags or Paint.STRIKE_THRU_TEXT_FLAG } }
    }

    private fun findImageViewInGroup(viewGroup: ViewGroup?): ImageView? {
        if (viewGroup == null) return null
        for (i in 0 until viewGroup.childCount) {
            val child = viewGroup.getChildAt(i)
            if (child is ImageView) return child
            if (child is ViewGroup) {
                val found = findImageViewInGroup(child)
                if (found != null) return found
            }
        }
        return null
    }

    private fun observeFilteredProducts(view: View) {
        viewModel.filteredApiProducts.observe(viewLifecycleOwner) { filteredProducts ->
            val products = if (!filteredProducts.isNullOrEmpty()) {
                filteredProducts
            } else {
                viewModel.apiProducts.value?.filter {
                    it.category.contains("pesticide", ignoreCase = true) ||
                    it.name.contains("emamectin", ignoreCase = true) ||
                    it.name.contains("chlorpyrifos", ignoreCase = true) ||
                    it.name.contains("cypermethrin", ignoreCase = true) ||
                    it.name.contains("thiamethoxam", ignoreCase = true) ||
                    it.name.contains("acephate", ignoreCase = true) ||
                    it.name.contains("fipronil", ignoreCase = true)
                } ?: viewModel.apiProducts.value ?: emptyList()
            }

            val card1 = view.findViewById<View>(R.id.cardProduct1)
            val card2 = view.findViewById<View>(R.id.cardProduct2)
            val card3 = view.findViewById<View>(R.id.cardProduct3)
            val card4 = view.findViewById<View>(R.id.cardProduct4)
            val card5 = view.findViewById<View>(R.id.cardProduct5)
            val card6 = view.findViewById<View>(R.id.cardProduct6)

            val cards = listOf(card1, card2, card3, card4, card5, card6)
            cards.forEachIndexed { index, card ->
                val product = products.getOrNull(index)
                if (card != null && product != null) {
                    card.visibility = View.VISIBLE

                    val imageView = findImageViewInGroup(card as? ViewGroup)
                    val backendImageUrl = product.imageUrls.firstOrNull()
                    val specificImg = ProductImageMapper.getSpecificImageResForProduct(product.name)

                    if (imageView != null) {
                        ProductImageMapper.loadProductImage(
                            imageView = imageView,
                            imageUrl = backendImageUrl,
                            productName = product.name
                        )
                    }

                    val container = card as? ViewGroup
                    val linearLayout = container?.getChildAt(0) as? ViewGroup
                    val relativeLayout = linearLayout?.getChildAt(0) as? ViewGroup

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
                        addToCart(product.name, product.price.toInt(), product.oldPrice?.toInt() ?: (product.price * 1.15).toInt(), specificImg, backendImageUrl)
                    }
                } else {
                    card?.visibility = View.GONE
                }
            }
        }

        viewModel.apiProducts.observe(viewLifecycleOwner) {
            if (viewModel.filteredApiProducts.value.isNullOrEmpty()) {
                viewModel.fetchProductsByCategoryFromApi("Pesticides")
            }
        }
    }

    private fun setupClickListeners(view: View) {
        view.findViewById<View>(R.id.btnBack)?.setOnClickListener { findNavController().popBackStack() }
        view.findViewById<View>(R.id.ivMic)?.setOnClickListener { startVoiceRecognition() }

        // Subcategory Filter Click Listeners
        val btnAll = view.findViewById<View>(R.id.btnSubcatAll)
        val btnInsecticides = view.findViewById<View>(R.id.btnSubcatInsecticides)
        val btnFungicides = view.findViewById<View>(R.id.btnSubcatFungicides)
        val btnHerbicides = view.findViewById<View>(R.id.btnSubcatHerbicides)
        val btnNematicides = view.findViewById<View>(R.id.btnSubcatNematicides)
        val btnAcaricides = view.findViewById<View>(R.id.btnSubcatAcaricides)
        val btnMore = view.findViewById<View>(R.id.btnSubcatMore)

        val subcatButtons = listOf(btnAll, btnInsecticides, btnFungicides, btnHerbicides, btnNematicides, btnAcaricides, btnMore)

        btnAll?.setOnClickListener {
            updateSubcategorySelection(btnAll, subcatButtons)
            viewModel.fetchProductsByCategoryFromApi("Pesticides")
        }
        btnInsecticides?.setOnClickListener {
            updateSubcategorySelection(btnInsecticides, subcatButtons)
            viewModel.fetchProductsByCategoryFromApi("Pesticides", "Insecticides")
        }
        btnFungicides?.setOnClickListener {
            updateSubcategorySelection(btnFungicides, subcatButtons)
            viewModel.fetchProductsByCategoryFromApi("Pesticides", "Fungicides")
        }
        btnHerbicides?.setOnClickListener {
            updateSubcategorySelection(btnHerbicides, subcatButtons)
            viewModel.fetchProductsByCategoryFromApi("Pesticides", "Herbicides")
        }
        btnNematicides?.setOnClickListener {
            updateSubcategorySelection(btnNematicides, subcatButtons)
            viewModel.fetchProductsByCategoryFromApi("Pesticides", "Nematicides")
        }
        btnAcaricides?.setOnClickListener {
            updateSubcategorySelection(btnAcaricides, subcatButtons)
            viewModel.fetchProductsByCategoryFromApi("Pesticides", "Acaricides")
        }
        btnMore?.setOnClickListener {
            updateSubcategorySelection(btnMore, subcatButtons)
            viewModel.fetchProductsByCategoryFromApi("Pesticides")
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

    private fun addToCart(name: String, price: Int, oldPrice: Int, image: Int, imageUrl: String? = null) {
        val item = CartItem(
            id = name,
            name = name,
            category = "Pesticide",
            size = "100 g",
            price = price,
            oldPrice = oldPrice,
            discount = false,
            discountText = "10% OFF",
            imageResId = if (image != 0) image else ProductImageMapper.getImageResForProduct(name),
            imageUrl = imageUrl
        )
        viewModel.addToCart(item)
        Toast.makeText(requireContext(), "$name added to cart", Toast.LENGTH_SHORT).show()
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

    private fun startVoiceRecognition() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
            putExtra(RecognizerIntent.EXTRA_PROMPT, getString(R.string.search_hint))
        }
        try { speechLauncher.launch(intent) } catch (e: Exception) { Toast.makeText(requireContext(), "Voice search not supported", Toast.LENGTH_SHORT).show() }
    }
}
