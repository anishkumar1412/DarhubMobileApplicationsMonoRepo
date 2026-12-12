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
import com.darhub.krishikart.ui.viewmodel.MainViewModel
import com.darhub.krishikart.ui.viewmodel.ViewModelFactory
import java.util.Locale

class SoilHealthFragment : Fragment() {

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
        val view = inflater.inflate(R.layout.fragment_soil_health, container, false)
        val repository = MainRepository()
        val factory = ViewModelFactory(repository)
        viewModel = ViewModelProvider(requireActivity(), factory).get(MainViewModel::class.java)
        etSearch = view.findViewById(R.id.etSearch)
        return view
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val headerView = view.findViewById<View>(R.id.headerActions)
        if (headerView != null) {
            HeaderHandler.setupHeader(this, headerView, viewModel)
        }
        setupClickListeners(view)
        applyStrikeThrough(view)

        // Fetch live Soil Health products from Alkab API
        viewModel.fetchProductsByCategoryFromApi("Soil")
        observeFilteredProducts(view)
    }

    private fun applyStrikeThrough(view: View) {
        val priceIds = listOf(R.id.tvOldPriceSoil1, R.id.tvOldPriceSoil2, R.id.tvOldPriceSoil3, R.id.tvOldPriceSoil4, R.id.tvOldPriceSoil5, R.id.tvOldPriceSoil6)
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
                    card?.setOnClickListener {
                        navigateToDetail(product.name, R.drawable.ic_health, priceStr, oldPriceStr)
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
        view.findViewById<View>(R.id.cardProduct1)?.setOnClickListener { navigateToDetail(getString(R.string.product_soil_test_kit), R.drawable.ic_health, getString(R.string.price_599), getString(R.string.price_699)) }
        view.findViewById<View>(R.id.cardProduct2)?.setOnClickListener { navigateToDetail(getString(R.string.product_soil_conditioner), R.drawable.img_fertilizer, getString(R.string.price_350), getString(R.string.price_400)) }
        view.findViewById<View>(R.id.cardProduct3)?.setOnClickListener { navigateToDetail(getString(R.string.product_humic_acid), R.drawable.img_humic_acid, getString(R.string.price_320), getString(R.string.price_355)) }
        view.findViewById<View>(R.id.cardProduct4)?.setOnClickListener { navigateToDetail(getString(R.string.product_seaweed_extract), R.drawable.img_seaweed_extract, getString(R.string.price_275), getString(R.string.price_325)) }
        view.findViewById<View>(R.id.cardProduct5)?.setOnClickListener { navigateToDetail(getString(R.string.product_vermicompost), R.drawable.img_vermicompost, getString(R.string.price_240), getString(R.string.price_280)) }
        view.findViewById<View>(R.id.cardProduct6)?.setOnClickListener { navigateToDetail(getString(R.string.product_ph_balancer), R.drawable.img_glyphosate, getString(R.string.price_220), getString(R.string.price_250)) }

        // Subcategory Filter Click Listeners
        val btnAll = view.findViewById<View>(R.id.btnSubcatAll)
        val btnSoilTestKits = view.findViewById<View>(R.id.btnSubcatSoilTestKits)
        val btnSoilConditioners = view.findViewById<View>(R.id.btnSubcatSoilConditioners)
        val btnSoilEnrichers = view.findViewById<View>(R.id.btnSubcatSoilEnrichers)
        val btnOrganicCarbon = view.findViewById<View>(R.id.btnSubcatOrganicCarbon)
        val btnPhBalancers = view.findViewById<View>(R.id.btnSubcatPhBalancers)
        val btnMore = view.findViewById<View>(R.id.btnSubcatMore)

        val subcatButtons = listOf(btnAll, btnSoilTestKits, btnSoilConditioners, btnSoilEnrichers, btnOrganicCarbon, btnPhBalancers, btnMore)

        btnAll?.setOnClickListener {
            updateSubcategorySelection(btnAll, subcatButtons)
            viewModel.fetchProductsByCategoryFromApi("Soil")
        }
        btnSoilTestKits?.setOnClickListener {
            updateSubcategorySelection(btnSoilTestKits, subcatButtons)
            viewModel.fetchProductsByCategoryFromApi("Soil", "Test")
        }
        btnSoilConditioners?.setOnClickListener {
            updateSubcategorySelection(btnSoilConditioners, subcatButtons)
            viewModel.fetchProductsByCategoryFromApi("Soil", "Conditioner")
        }
        btnSoilEnrichers?.setOnClickListener {
            updateSubcategorySelection(btnSoilEnrichers, subcatButtons)
            viewModel.fetchProductsByCategoryFromApi("Soil", "Enricher")
        }
        btnOrganicCarbon?.setOnClickListener {
            updateSubcategorySelection(btnOrganicCarbon, subcatButtons)
            viewModel.fetchProductsByCategoryFromApi("Soil", "Organic")
        }
        btnPhBalancers?.setOnClickListener {
            updateSubcategorySelection(btnPhBalancers, subcatButtons)
            viewModel.fetchProductsByCategoryFromApi("Soil", "pH")
        }
        btnMore?.setOnClickListener {
            updateSubcategorySelection(btnMore, subcatButtons)
            viewModel.fetchProductsByCategoryFromApi("Soil")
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

    private fun startVoiceRecognition() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
            putExtra(RecognizerIntent.EXTRA_PROMPT, getString(R.string.search_hint_soil))
        }
        try { speechLauncher.launch(intent) } catch (e: Exception) { Toast.makeText(requireContext(), "Voice search not supported", Toast.LENGTH_SHORT).show() }
    }
}
