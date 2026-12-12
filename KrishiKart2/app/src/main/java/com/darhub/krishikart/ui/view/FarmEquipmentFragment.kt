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

class FarmEquipmentFragment : Fragment() {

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
        val view = inflater.inflate(R.layout.fragment_farm_equipment, container, false)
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

        // Fetch live Farm Equipment products from Alkab API
        viewModel.fetchProductsByCategoryFromApi("Equipment")
        observeFilteredProducts(view)
    }

    private fun applyStrikeThrough(view: View) {
        val priceIds = listOf(R.id.tvOldPriceEquip1, R.id.tvOldPriceEquip2, R.id.tvOldPriceEquip3, R.id.tvOldPriceEquip4, R.id.tvOldPriceEquip5, R.id.tvOldPriceEquip6)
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
                        navigateToDetail(product.name, R.drawable.img_manual_knapsack, priceStr, oldPriceStr)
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
        view.findViewById<View>(R.id.cardProduct1)?.setOnClickListener { navigateToDetail(getString(R.string.product_manual_sprayer), R.drawable.img_manual_knapsack, getString(R.string.price_650), getString(R.string.price_765)) }
        view.findViewById<View>(R.id.cardProduct2)?.setOnClickListener { navigateToDetail(getString(R.string.product_power_sprayer), R.drawable.img_power_sprayer, getString(R.string.price_7200), getString(R.string.price_8200)) }
        view.findViewById<View>(R.id.cardProduct3)?.setOnClickListener { navigateToDetail(getString(R.string.product_water_pump), R.drawable.img_submersible_water_pump, getString(R.string.price_3150), getString(R.string.price_3500)) }
        view.findViewById<View>(R.id.cardProduct4)?.setOnClickListener { navigateToDetail(getString(R.string.product_mini_tractor), R.drawable.img_mini_tractor, getString(R.string.price_245000), getString(R.string.price_265000)) }
        view.findViewById<View>(R.id.cardProduct5)?.setOnClickListener { navigateToDetail(getString(R.string.product_power_tiller), R.drawable.img_power_tiller, getString(R.string.price_28500), getString(R.string.price_31500)) }
        view.findViewById<View>(R.id.cardProduct6)?.setOnClickListener { navigateToDetail(getString(R.string.product_drip_kit), R.drawable.img_drip_irrigation_kit, getString(R.string.price_1250), getString(R.string.price_1420)) }

        // Subcategory Filter Click Listeners
        val btnAll = view.findViewById<View>(R.id.btnSubcatAll)
        val btnSprayers = view.findViewById<View>(R.id.btnSubcatSprayers)
        val btnPowerSprayers = view.findViewById<View>(R.id.btnSubcatPowerSprayers)
        val btnWaterPumps = view.findViewById<View>(R.id.btnSubcatWaterPumps)
        val btnTractors = view.findViewById<View>(R.id.btnSubcatTractors)
        val btnIrrigation = view.findViewById<View>(R.id.btnSubcatIrrigation)
        val btnTools = view.findViewById<View>(R.id.btnSubcatTools)
        val btnMore = view.findViewById<View>(R.id.btnSubcatMore)

        val subcatButtons = listOf(btnAll, btnSprayers, btnPowerSprayers, btnWaterPumps, btnTractors, btnIrrigation, btnTools, btnMore)

        btnAll?.setOnClickListener {
            updateSubcategorySelection(btnAll, subcatButtons)
            viewModel.fetchProductsByCategoryFromApi("Equipment")
        }
        btnSprayers?.setOnClickListener {
            updateSubcategorySelection(btnSprayers, subcatButtons)
            viewModel.fetchProductsByCategoryFromApi("Equipment", "Sprayer")
        }
        btnPowerSprayers?.setOnClickListener {
            updateSubcategorySelection(btnPowerSprayers, subcatButtons)
            viewModel.fetchProductsByCategoryFromApi("Equipment", "Power")
        }
        btnWaterPumps?.setOnClickListener {
            updateSubcategorySelection(btnWaterPumps, subcatButtons)
            viewModel.fetchProductsByCategoryFromApi("Equipment", "Pump")
        }
        btnTractors?.setOnClickListener {
            updateSubcategorySelection(btnTractors, subcatButtons)
            viewModel.fetchProductsByCategoryFromApi("Equipment", "Tractor")
        }
        btnIrrigation?.setOnClickListener {
            updateSubcategorySelection(btnIrrigation, subcatButtons)
            viewModel.fetchProductsByCategoryFromApi("Equipment", "Irrigation")
        }
        btnTools?.setOnClickListener {
            updateSubcategorySelection(btnTools, subcatButtons)
            viewModel.fetchProductsByCategoryFromApi("Equipment", "Tool")
        }
        btnMore?.setOnClickListener {
            updateSubcategorySelection(btnMore, subcatButtons)
            viewModel.fetchProductsByCategoryFromApi("Equipment")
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
            putExtra(RecognizerIntent.EXTRA_PROMPT, getString(R.string.search_hint_equip))
        }
        try { speechLauncher.launch(intent) } catch (e: Exception) { Toast.makeText(requireContext(), "Voice search not supported", Toast.LENGTH_SHORT).show() }
    }
}
