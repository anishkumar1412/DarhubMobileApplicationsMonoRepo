package com.darhub.krishikart.ui.view

import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.core.widget.NestedScrollView
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.navigation.fragment.findNavController
import com.bumptech.glide.Glide
import com.darhub.krishikart.R
import com.darhub.krishikart.data.model.CartItem
import com.darhub.krishikart.data.model.ProductDetail
import com.darhub.krishikart.data.model.WishlistItem
import com.darhub.krishikart.data.network.models.ProductInventoryItem
import com.darhub.krishikart.data.repository.MainRepository
import com.darhub.krishikart.ui.util.HeaderHandler
import com.darhub.krishikart.ui.util.ProductImageMapper
import com.darhub.krishikart.ui.viewmodel.AppViewModel
import com.darhub.krishikart.ui.viewmodel.MainViewModel
import com.darhub.krishikart.ui.viewmodel.ViewModelFactory

private data class ProductDetailInfo(
    val technical: String,
    val formulation: String,
    val chemicalGroup: String,
    val modeOfAction: String,
    val shelfLife: String
)

class ProductDetailFragment : Fragment() {

    private lateinit var viewModel: MainViewModel

    private var selectedSize: String = "100 g"
    private var basePrice: Int = 360
    private var baseOldPrice: Int = 400
    private var currentPrice: Int = 360
    private var currentOldPrice: Int = 400
    private var selectedInventoryId: Int? = null
    private var currentProductImageUrl: String? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_product_detail, container, false)
        
        val repository = MainRepository()
        val factory = ViewModelFactory(repository)
        viewModel = ViewModelProvider(requireActivity(), factory).get(MainViewModel::class.java)
        
        return view
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        setupUI(view)
        setupHeader(view)
        setupTabs(view)
        setupSizeSelection(view)
        setupClickListeners(view)
        observeLiveProductData(view)
        setupDeliverySection(view)
    }

    private fun setupDeliverySection(view: View) {
        val appViewModel = ViewModelProvider(requireActivity())[AppViewModel::class.java]
        appViewModel.selectedDeliveryAddress.observe(viewLifecycleOwner) { address ->
            if (address != null) {
                val tvLoc = view.findViewById<TextView>(R.id.tvDeliveryLocation)
                val dist = if (address.district.isNotBlank()) address.district else "Bhubaneswar"
                val st = if (address.state.isNotBlank()) address.state else "Odisha"
                val pin = if (address.pincode.isNotBlank()) address.pincode else "751001"
                tvLoc?.text = "$dist, $st - $pin"
            }
        }

        view.findViewById<View>(R.id.btnChangeAddress)?.setOnClickListener {
            findNavController().navigate(R.id.action_productDetailFragment_to_selectDeliveryAddressFragment)
        }
    }

    private enum class DetailTab {
        ABOUT, USAGE, BENEFITS, REVIEWS
    }

    private fun setupTabs(view: View) {
        val tabAboutProduct = view.findViewById<View>(R.id.tabAboutProduct)
        val tabUsage = view.findViewById<View>(R.id.tabUsage)
        val tabBenefits = view.findViewById<View>(R.id.tabBenefits)
        val tabReviews = view.findViewById<View>(R.id.tabReviews)

        val tvTabAbout = view.findViewById<TextView>(R.id.tvTabAbout)
        val tvTabUsage = view.findViewById<TextView>(R.id.tvTabUsage)
        val tvTabBenefits = view.findViewById<TextView>(R.id.tvTabBenefits)
        val tvTabReviews = view.findViewById<TextView>(R.id.tvTabReviews)

        val indicatorAbout = view.findViewById<View>(R.id.indicatorAbout)
        val indicatorUsage = view.findViewById<View>(R.id.indicatorUsage)
        val indicatorBenefits = view.findViewById<View>(R.id.indicatorBenefits)
        val indicatorReviews = view.findViewById<View>(R.id.indicatorReviews)

        val containerAboutProduct = view.findViewById<View>(R.id.containerAboutProduct)
        val containerUsage = view.findViewById<View>(R.id.containerUsage)
        val containerBenefits = view.findViewById<View>(R.id.containerBenefits)
        val containerReviews = view.findViewById<View>(R.id.containerReviews)

        val green = ContextCompat.getColor(requireContext(), R.color.primary_green)
        val gray = ContextCompat.getColor(requireContext(), R.color.text_gray)
        val dividerColor = ContextCompat.getColor(requireContext(), R.color.divider_gray)
        val dp3 = (3 * resources.displayMetrics.density).toInt()
        val dp1 = (1 * resources.displayMetrics.density).toInt()

        fun selectTab(tab: DetailTab) {
            containerAboutProduct?.visibility = if (tab == DetailTab.ABOUT) View.VISIBLE else View.GONE
            containerUsage?.visibility = if (tab == DetailTab.USAGE) View.VISIBLE else View.GONE
            containerBenefits?.visibility = if (tab == DetailTab.BENEFITS) View.VISIBLE else View.GONE
            containerReviews?.visibility = if (tab == DetailTab.REVIEWS) View.VISIBLE else View.GONE

            tvTabAbout?.setTextColor(if (tab == DetailTab.ABOUT) green else gray)
            tvTabAbout?.setTypeface(null, if (tab == DetailTab.ABOUT) Typeface.BOLD else Typeface.NORMAL)
            indicatorAbout?.setBackgroundColor(if (tab == DetailTab.ABOUT) green else dividerColor)
            indicatorAbout?.layoutParams?.height = if (tab == DetailTab.ABOUT) dp3 else dp1
            indicatorAbout?.requestLayout()

            tvTabUsage?.setTextColor(if (tab == DetailTab.USAGE) green else gray)
            tvTabUsage?.setTypeface(null, if (tab == DetailTab.USAGE) Typeface.BOLD else Typeface.NORMAL)
            indicatorUsage?.setBackgroundColor(if (tab == DetailTab.USAGE) green else dividerColor)
            indicatorUsage?.layoutParams?.height = if (tab == DetailTab.USAGE) dp3 else dp1
            indicatorUsage?.requestLayout()

            tvTabBenefits?.setTextColor(if (tab == DetailTab.BENEFITS) green else gray)
            tvTabBenefits?.setTypeface(null, if (tab == DetailTab.BENEFITS) Typeface.BOLD else Typeface.NORMAL)
            indicatorBenefits?.setBackgroundColor(if (tab == DetailTab.BENEFITS) green else dividerColor)
            indicatorBenefits?.layoutParams?.height = if (tab == DetailTab.BENEFITS) dp3 else dp1
            indicatorBenefits?.requestLayout()

            tvTabReviews?.setTextColor(if (tab == DetailTab.REVIEWS) green else gray)
            tvTabReviews?.setTypeface(null, if (tab == DetailTab.REVIEWS) Typeface.BOLD else Typeface.NORMAL)
            indicatorReviews?.setBackgroundColor(if (tab == DetailTab.REVIEWS) green else dividerColor)
            indicatorReviews?.layoutParams?.height = if (tab == DetailTab.REVIEWS) dp3 else dp1
            indicatorReviews?.requestLayout()
        }

        tabAboutProduct?.setOnClickListener { selectTab(DetailTab.ABOUT) }
        tabUsage?.setOnClickListener { selectTab(DetailTab.USAGE) }
        tabBenefits?.setOnClickListener { selectTab(DetailTab.BENEFITS) }
        tabReviews?.setOnClickListener { selectTab(DetailTab.REVIEWS) }
    }

    private fun setupHeader(view: View) {
        val headerView = view.findViewById<View>(R.id.headerActions)
        HeaderHandler.setupHeader(this, headerView, viewModel)
    }

    private fun setupUI(view: View) {
        val productName = arguments?.getString("productName") ?: "Product Name"
        val productPrice = arguments?.getString("productPrice") ?: "₹360"
        val productOldPrice = arguments?.getString("productOldPrice") ?: "₹400"
        
        val tvProductName = view.findViewById<TextView>(R.id.tvProductName)
        val tvPrice = view.findViewById<TextView>(R.id.tvPrice)
        val tvOldPrice = view.findViewById<TextView>(R.id.tvOldPriceDetail)
        val tvBreadcrumb = view.findViewById<TextView>(R.id.tvBreadcrumb)

        val cleanPrice = productPrice.replace("₹", "").replace(",", "").trim().toDoubleOrNull()?.toInt() ?: 280
        val cleanOldPrice = productOldPrice.replace("₹", "").replace(",", "").trim().toDoubleOrNull()?.toInt() ?: (cleanPrice * 1.25).toInt()

        currentPrice = cleanPrice
        currentOldPrice = cleanOldPrice
        basePrice = cleanPrice
        baseOldPrice = cleanOldPrice

        tvProductName.text = productName
        tvPrice.text = "₹$currentPrice"
        tvOldPrice.text = "₹$currentOldPrice"
        tvOldPrice.visibility = if (currentOldPrice > currentPrice) View.VISIBLE else View.GONE
        tvOldPrice?.paintFlags = tvOldPrice?.paintFlags?.or(Paint.STRIKE_THRU_TEXT_FLAG) ?: 0
        
        tvBreadcrumb.text = "Home  >  Products  >  $productName"

        bindDetailsTable(view, productName)
    }

    private fun bindDetailsTable(view: View, productName: String, match: ProductDetail? = null) {
        val name = productName.lowercase()

        val info = when {
            name.contains("vermicompost") || name.contains("manure") || name.contains("compost") -> ProductDetailInfo(
                technical = "Organic Carbon 16%, Nitrogen 1.5%, Phosphate 1.0%",
                formulation = "100% Pure Organic Granules / Compost",
                chemicalGroup = "Organic Manure & Bio-Fertilizer",
                modeOfAction = "Soil Fertility & Structure Enhancement",
                shelfLife = "2 Years"
            )
            name.contains("npk") -> ProductDetailInfo(
                technical = "Total Nitrogen 19%, Phosphate 19%, Potash 19%",
                formulation = "100% Water Soluble Powder",
                chemicalGroup = "Fertilizers (NPK Soluble)",
                modeOfAction = "Systemic Plant Growth & Balanced Nutrition",
                shelfLife = "2 Years"
            )
            name.contains("dap") -> ProductDetailInfo(
                technical = "Ammoniacal Nitrogen 18%, Available Phosphate 46%",
                formulation = "Granular (18:46:0)",
                chemicalGroup = "Phosphatic Fertilizer",
                modeOfAction = "Root Development & Vigorous Seedling Growth",
                shelfLife = "3 Years"
            )
            name.contains("urea") -> ProductDetailInfo(
                technical = "Total Nitrogen 46% Min",
                formulation = "Prilled / Granular Powder",
                chemicalGroup = "Nitrogenous Fertilizer",
                modeOfAction = "Vegetative Cell Division & Foliage Growth",
                shelfLife = "3 Years"
            )
            name.contains("emamectin") -> ProductDetailInfo(
                technical = "Emamectin Benzoate 5% SG",
                formulation = "Soluble Granules (SG)",
                chemicalGroup = "Avermectin Insecticide",
                modeOfAction = "Contact & Stomach Action (Larvicide)",
                shelfLife = "2 Years"
            )
            name.contains("chlorpyrifos") -> ProductDetailInfo(
                technical = "Chlorpyrifos 20% EC",
                formulation = "Emulsifiable Concentrate (EC)",
                chemicalGroup = "Organophosphate Insecticide",
                modeOfAction = "Contact, Stomach & Vapor Action",
                shelfLife = "2 Years"
            )
            name.contains("cypermethrin") -> ProductDetailInfo(
                technical = "Cypermethrin 10% EC / 25% EC",
                formulation = "Emulsifiable Concentrate (EC)",
                chemicalGroup = "Synthetic Pyrethroid",
                modeOfAction = "Contact & Ingestion Action",
                shelfLife = "2 Years"
            )
            name.contains("thiamethoxam") -> ProductDetailInfo(
                technical = "Thiamethoxam 25% WG",
                formulation = "Water Dispersible Granules (WG)",
                chemicalGroup = "Neonicotinoid Insecticide",
                modeOfAction = "Systemic & Contact Action",
                shelfLife = "2 Years"
            )
            name.contains("seaweed") -> ProductDetailInfo(
                technical = "Ascophyllum Nodosum Extract 20%",
                formulation = "Liquid Concentrate",
                chemicalGroup = "Plant Growth Promoter",
                modeOfAction = "Growth Stimulation & Stress Resistance",
                shelfLife = "2 Years"
            )
            name.contains("humic") -> ProductDetailInfo(
                technical = "Humic Acid 12% + Fulvic Acid 3%",
                formulation = "Liquid / Powder Concentrate",
                chemicalGroup = "Soil Conditioner & Plant Growth Stimulant",
                modeOfAction = "Root Growth & Nutrient Uptake Enhancement",
                shelfLife = "2 Years"
            )
            else -> ProductDetailInfo(
                technical = match?.specifications?.activeIngredient?.takeIf { it.isNotEmpty() } ?: match?.brand ?: "High Quality Agricultural Formula",
                formulation = match?.unit?.takeIf { it.isNotEmpty() } ?: match?.brand ?: "Standard Formulation",
                chemicalGroup = match?.category?.takeIf { it.isNotEmpty() } ?: "Agricultural Product",
                modeOfAction = match?.description?.takeIf { it.isNotEmpty() } ?: "Systemic Action",
                shelfLife = match?.shelfLife?.takeIf { it.isNotEmpty() } ?: match?.specifications?.shelfLife?.takeIf { it.isNotEmpty() } ?: "2 Years"
            )
        }

        val dynamicTechnical = match?.specifications?.activeIngredient?.takeIf { it.isNotEmpty() }
            ?: match?.brand?.takeIf { it.isNotEmpty() }
            ?: info.technical

        val dynamicFormulation = match?.unit?.takeIf { it.isNotEmpty() }
            ?: match?.brand?.takeIf { it.isNotEmpty() }
            ?: info.formulation

        val dynamicChemicalGroup = match?.category?.takeIf { it.isNotEmpty() }
            ?: info.chemicalGroup

        val dynamicModeOfAction = match?.description?.takeIf { it.isNotEmpty() }
            ?: info.modeOfAction

        val dynamicShelfLife = match?.shelfLife?.takeIf { it.isNotEmpty() }
            ?: match?.specifications?.shelfLife?.takeIf { it.isNotEmpty() }
            ?: info.shelfLife

        view.findViewById<TextView>(R.id.tvValTechnical)?.text = dynamicTechnical
        view.findViewById<TextView>(R.id.tvValFormulation)?.text = dynamicFormulation
        view.findViewById<TextView>(R.id.tvValChemicalGroup)?.text = dynamicChemicalGroup
        view.findViewById<TextView>(R.id.tvValModeAction)?.text = dynamicModeOfAction
        view.findViewById<TextView>(R.id.tvValShelfLife)?.text = dynamicShelfLife

        val recDose = match?.specifications?.dosage?.takeIf { it.isNotEmpty() } ?: when {
            name.contains("emamectin") -> "0.5 g / Litre of water"
            name.contains("vermicompost") || name.contains("manure") || name.contains("compost") -> "500 g - 1 kg per plant / tree"
            name.contains("npk") -> "5 g / Litre of water (foliar spray)"
            name.contains("dap") -> "50 kg per acre"
            name.contains("urea") -> "45 kg per acre"
            name.contains("chlorpyrifos") -> "2 ml / Litre of water"
            name.contains("cypermethrin") -> "1.5 - 2 ml / Litre of water"
            name.contains("thiamethoxam") -> "0.3 - 0.5 g / Litre of water"
            name.contains("seaweed") -> "2 - 3 ml / Litre of water"
            name.contains("humic") -> "2 - 3 ml / Litre of water"
            else -> "As per product label"
        }

        val waterVol = when {
            name.contains("emamectin") || name.contains("chlorpyrifos") || name.contains("cypermethrin") || name.contains("thiamethoxam") -> "200 Litres per acre"
            name.contains("npk") || name.contains("seaweed") || name.contains("humic") -> "150 - 200 Litres per acre"
            else -> "As per product label"
        }

        val appMethod = match?.description?.takeIf { it.isNotEmpty() } ?: when {
            name.contains("vermicompost") || name.contains("manure") || name.contains("dap") || name.contains("urea") -> "Soil application / Soil broadcasting"
            else -> "Foliar spray using hand/knapsack/power sprayer"
        }

        view.findViewById<TextView>(R.id.tvValRecommendedDose)?.text = recDose
        view.findViewById<TextView>(R.id.tvValWaterVolume)?.text = waterVol
        view.findViewById<TextView>(R.id.tvValApplicationMethod)?.text = appMethod
    }

    private fun observeLiveProductData(view: View) {
        val productName = arguments?.getString("productName") ?: return
        viewModel.apiProducts.observe(viewLifecycleOwner) { products ->
            val match = products.find { it.name.contains(productName, ignoreCase = true) || productName.contains(it.name, ignoreCase = true) }
            if (match != null) {
                bindDetailsTable(view, productName, match)
                val backendPrice = match.price.toInt()

                if (match.inventories.isNotEmpty()) {
                    bindInventoryVariants(view, match.inventories)
                    
                    // Auto-select the first inventory item's price
                    val firstItem = match.inventories.first()
                    selectedSize = firstItem.size ?: match.defaultSize ?: "100 g"
                    selectedInventoryId = firstItem.id
                    val invPrice = firstItem.pricePerUnit?.toDoubleOrNull()?.toInt()

                    val validPrice = when {
                        invPrice != null && invPrice > 0 -> invPrice
                        backendPrice > 0 -> backendPrice
                        else -> currentPrice
                    }

                    if (validPrice > 0) {
                        currentPrice = validPrice
                        val invMrp = firstItem.mrp?.toDoubleOrNull()?.toInt()
                        val validOld = when {
                            invMrp != null && invMrp > validPrice -> invMrp
                            match.oldPrice != null && match.oldPrice > validPrice -> match.oldPrice.toInt()
                            else -> (validPrice * 1.25).toInt()
                        }
                        currentOldPrice = validOld
                    }
                } else if (backendPrice > 0) {
                    currentPrice = backendPrice
                    val matchOld = match.oldPrice?.toInt() ?: (backendPrice * 1.25).toInt()
                    currentOldPrice = if (matchOld > backendPrice) matchOld else (backendPrice * 1.25).toInt()
                }

                val tvPrice = view.findViewById<TextView>(R.id.tvPrice)
                val tvOldPrice = view.findViewById<TextView>(R.id.tvOldPriceDetail)
                
                tvPrice?.text = "₹$currentPrice"
                tvOldPrice?.text = "₹$currentOldPrice"
                tvOldPrice?.paintFlags = tvOldPrice?.paintFlags?.or(Paint.STRIKE_THRU_TEXT_FLAG) ?: 0
                tvOldPrice?.visibility = if (currentOldPrice > currentPrice) View.VISIBLE else View.GONE
                val ivMainImage = view.findViewById<ImageView>(R.id.ivMainImage)
                val ivThumb1 = view.findViewById<ImageView>(R.id.ivThumb1)
                val ivThumb2 = view.findViewById<ImageView>(R.id.ivThumb2)
                val ivThumb3 = view.findViewById<ImageView>(R.id.ivThumb3)
                
                val imageUrl = match.imageUrls.firstOrNull()
                currentProductImageUrl = imageUrl
                val mappedImg = ProductImageMapper.getImageResForProduct(productName)
                if (ivMainImage != null && !imageUrl.isNullOrEmpty()) {
                    val fullUrl = if (imageUrl.startsWith("http://") || imageUrl.startsWith("https://")) {
                        imageUrl
                    } else {
                        "http://139.59.28.202:5000/" + imageUrl.removePrefix("/")
                    }
                    Glide.with(this).load(fullUrl).placeholder(mappedImg).error(mappedImg).into(ivMainImage)
                    ivThumb1?.let { Glide.with(this).load(fullUrl).placeholder(mappedImg).error(mappedImg).into(it) }
                    ivThumb2?.let { Glide.with(this).load(fullUrl).placeholder(mappedImg).error(mappedImg).into(it) }
                    ivThumb3?.let { Glide.with(this).load(fullUrl).placeholder(mappedImg).error(mappedImg).into(it) }
                } else if (ivMainImage != null) {
                    ivMainImage.setImageResource(mappedImg)
                    ivThumb1?.setImageResource(mappedImg)
                    ivThumb2?.setImageResource(mappedImg)
                    ivThumb3?.setImageResource(mappedImg)
                }
            }
        }
    }

    private fun bindInventoryVariants(view: View, inventories: List<ProductInventoryItem>) {
        val btnSize100g = view.findViewById<TextView>(R.id.btnSize100g)
        val btnSize250g = view.findViewById<TextView>(R.id.btnSize250g)
        val btnSize500g = view.findViewById<TextView>(R.id.btnSize500g)
        val btnSize1kg = view.findViewById<TextView>(R.id.btnSize1kg)

        val buttons = listOf(btnSize100g, btnSize250g, btnSize500g, btnSize1kg)

        inventories.take(4).forEachIndexed { index, item ->
            val btn = buttons.getOrNull(index)
            if (btn != null && !item.size.isNullOrEmpty()) {
                btn.visibility = View.VISIBLE
                btn.text = item.size
                val parsedPrice = item.pricePerUnit?.toDoubleOrNull()?.toInt()
                val validItemPrice = if (parsedPrice != null && parsedPrice > 0) parsedPrice else currentPrice
                
                // Select first item visually by default
                if (index == 0) {
                    btn.backgroundTintList = ColorStateList.valueOf(ContextCompat.getColor(requireContext(), R.color.bg_light_green))
                    btn.setTextColor(ContextCompat.getColor(requireContext(), R.color.primary_green))
                    btn.setTypeface(null, Typeface.BOLD)
                } else {
                    btn.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#F5F5F5"))
                    btn.setTextColor(ContextCompat.getColor(requireContext(), R.color.black))
                    btn.setTypeface(null, Typeface.NORMAL)
                }
                
                btn.setOnClickListener {
                    selectedSize = item.size
                    selectedInventoryId = item.id
                    if (validItemPrice > 0) {
                        currentPrice = validItemPrice
                        val itemMrp = item.mrp?.toDoubleOrNull()?.toInt()
                        currentOldPrice = if (itemMrp != null && itemMrp > validItemPrice) itemMrp else (validItemPrice * 1.25).toInt()
                    }

                    view.findViewById<TextView>(R.id.tvPrice)?.text = "₹$currentPrice"
                    val tvOldPrice = view.findViewById<TextView>(R.id.tvOldPriceDetail)
                    tvOldPrice?.text = "₹$currentOldPrice"
                    tvOldPrice?.paintFlags = tvOldPrice?.paintFlags?.or(Paint.STRIKE_THRU_TEXT_FLAG) ?: 0
                    tvOldPrice?.visibility = if (currentOldPrice > currentPrice) View.VISIBLE else View.GONE

                    buttons.forEach { b ->
                        if (b == btn) {
                            b?.backgroundTintList = ColorStateList.valueOf(ContextCompat.getColor(requireContext(), R.color.bg_light_green))
                            b?.setTextColor(ContextCompat.getColor(requireContext(), R.color.primary_green))
                            b?.setTypeface(null, Typeface.BOLD)
                        } else {
                            b?.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#F5F5F5"))
                            b?.setTextColor(ContextCompat.getColor(requireContext(), R.color.black))
                            b?.setTypeface(null, Typeface.NORMAL)
                        }
                    }
                }
            }
        }
    }

    private fun setupSizeSelection(view: View) {
        // Now mostly handled dynamically by bindInventoryVariants
        // But we hide the mock buttons by default so they don't show up if there are no inventory variants
        view.findViewById<TextView>(R.id.btnSize100g)?.visibility = View.GONE
        view.findViewById<TextView>(R.id.btnSize250g)?.visibility = View.GONE
        view.findViewById<TextView>(R.id.btnSize500g)?.visibility = View.GONE
        view.findViewById<TextView>(R.id.btnSize1kg)?.visibility = View.GONE
    }

    private fun setupClickListeners(view: View) {
        val productName = arguments?.getString("productName") ?: "Product"
        val mappedImage = ProductImageMapper.getImageResForProduct(productName)

        val btnWishlist = view.findViewById<ImageView>(R.id.btnWishlistDetail)

        viewModel.wishlistItems.observe(viewLifecycleOwner) { wishlist ->
            val inWishlist = wishlist.any { it.id == productName || it.name == productName }
            btnWishlist?.setColorFilter(
                ContextCompat.getColor(
                    requireContext(),
                    if (inWishlist) R.color.badge_red else R.color.text_gray
                )
            )
        }

        btnWishlist?.setOnClickListener {
            val wishlistItem = WishlistItem(
                id = productName,
                name = productName,
                size = selectedSize,
                rating = 4.5f,
                reviewCount = 120,
                price = currentPrice,
                oldPrice = currentOldPrice,
                discount = false,
                discountText = "10% OFF",
                imageResId = mappedImage
            )
            val added = viewModel.toggleWishlist(wishlistItem)
            if (added) {
                Toast.makeText(requireContext(), "$productName ($selectedSize) added to wishlist", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(requireContext(), "$productName ($selectedSize) removed from wishlist", Toast.LENGTH_SHORT).show()
            }
        }

        view.findViewById<View>(R.id.btnBack)?.setOnClickListener {
            findNavController().popBackStack()
        }

        view.findViewById<View>(R.id.btnAddToCart)?.setOnClickListener {
            val cartItem = CartItem(
                id = if (selectedInventoryId != null) "$productName-$selectedInventoryId" else "$productName-$selectedSize",
                name = productName,
                category = "Agricultural Product",
                size = selectedSize,
                price = currentPrice,
                oldPrice = currentOldPrice,
                discount = false,
                discountText = "10% OFF",
                imageResId = mappedImage,
                imageUrl = currentProductImageUrl
            ).copy(inventoryId = selectedInventoryId)
            viewModel.addToCart(cartItem)
            findNavController().navigate(R.id.cartBottomSheetFragment)
        }

        view.findViewById<View>(R.id.btnViewRecommendedCropsPests)?.setOnClickListener {
            val tabAboutProduct = view.findViewById<View>(R.id.tabAboutProduct)
            tabAboutProduct?.performClick()
            val cropsTitle = view.findViewById<View>(R.id.tvValRecommendedDose)
            val scrollView = view.findViewById<NestedScrollView>(R.id.nestedScrollView)
            if (cropsTitle != null && scrollView != null) {
                scrollView.smoothScrollTo(0, cropsTitle.top)
            }
        }

        view.findViewById<View>(R.id.btnWriteReview)?.setOnClickListener {
            val bundle = Bundle().apply {
                putString("productName", productName)
                putInt("productImage", mappedImage)
            }
            findNavController().navigate(R.id.action_productDetailFragment_to_writeReviewFragment, bundle)
        }

        view.findViewById<View>(R.id.btnBuyNow)?.setOnClickListener {
            val buyNowSheet = BuyNowBottomSheetFragment.newInstance(
                name = productName,
                category = "Agricultural Product",
                size = selectedSize,
                price = currentPrice,
                oldPrice = currentOldPrice,
                imgRes = mappedImage,
                imgUrl = currentProductImageUrl
            )
            buyNowSheet.show(parentFragmentManager, "BuyNowBottomSheetFragment")
        }

        view.findViewById<View>(R.id.btnViewFullLabelInstructions)?.setOnClickListener {
            Toast.makeText(requireContext(), "Opening full label instructions for $productName...", Toast.LENGTH_SHORT).show()
        }
    }
}
