package com.darhub.krishikart.ui.view

import android.app.Activity
import android.content.Intent
import android.graphics.Paint
import android.os.Bundle
import android.speech.RecognizerIntent
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.navigation.fragment.findNavController
import com.darhub.krishikart.R
import com.darhub.krishikart.data.model.CartItem
import com.darhub.krishikart.data.model.WishlistItem
import com.darhub.krishikart.data.repository.MainRepository
import com.darhub.krishikart.databinding.FragmentBestSellersBinding
import com.darhub.krishikart.ui.util.HeaderHandler
import com.darhub.krishikart.ui.viewmodel.MainViewModel
import com.darhub.krishikart.ui.viewmodel.ViewModelFactory
import java.util.Locale

class BestSellersFragment : Fragment() {

    private var _binding: FragmentBestSellersBinding? = null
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

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentBestSellersBinding.inflate(inflater, container, false)
        val repository = MainRepository()
        val factory = ViewModelFactory(repository)
        viewModel = ViewModelProvider(requireActivity(), factory).get(MainViewModel::class.java)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupHeader()
        applyStrikeThrough()
        setupCategoryChips()
        setupClickListeners()
        observeWishlist()
    }

    private fun setupHeader() {
        val headerView = binding.root.findViewById<View>(R.id.headerActions)
        HeaderHandler.setupHeader(this, headerView, viewModel)

        binding.btnBack.setOnClickListener {
            findNavController().popBackStack()
        }

        binding.ivMic.setOnClickListener {
            startVoiceRecognition()
        }
    }

    private fun applyStrikeThrough() {
        binding.tvOldPrice1.paintFlags = binding.tvOldPrice1.paintFlags or Paint.STRIKE_THRU_TEXT_FLAG
        binding.tvOldPrice2.paintFlags = binding.tvOldPrice2.paintFlags or Paint.STRIKE_THRU_TEXT_FLAG
        binding.tvOldPrice3.paintFlags = binding.tvOldPrice3.paintFlags or Paint.STRIKE_THRU_TEXT_FLAG
        binding.tvOldPrice4.paintFlags = binding.tvOldPrice4.paintFlags or Paint.STRIKE_THRU_TEXT_FLAG
        binding.tvOldPrice5.paintFlags = binding.tvOldPrice5.paintFlags or Paint.STRIKE_THRU_TEXT_FLAG
        binding.tvOldPrice6.paintFlags = binding.tvOldPrice6.paintFlags or Paint.STRIKE_THRU_TEXT_FLAG
        binding.tvOldPrice7.paintFlags = binding.tvOldPrice7.paintFlags or Paint.STRIKE_THRU_TEXT_FLAG
        binding.tvOldPrice8.paintFlags = binding.tvOldPrice8.paintFlags or Paint.STRIKE_THRU_TEXT_FLAG
    }

    private fun setupCategoryChips() {
        val chips = listOf(
            binding.chipAll,
            binding.chipFertilizers,
            binding.chipPesticides,
            binding.chipMicronutrients,
            binding.chipPlantGrowth,
            binding.chipSeedTreatment
        )

        chips.forEach { chip ->
            chip.setOnClickListener {
                chips.forEach { c ->
                    c.background = ContextCompat.getDrawable(requireContext(), R.drawable.bg_chip_unselected)
                    c.setTextColor(ContextCompat.getColor(requireContext(), R.color.black))
                }
                chip.background = ContextCompat.getDrawable(requireContext(), R.drawable.bg_chip_selected)
                chip.setTextColor(ContextCompat.getColor(requireContext(), R.color.white))
                Toast.makeText(requireContext(), "Filtered by: ${chip.text}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun setupClickListeners() {
        // Product Card Clicks
        binding.cardBest1.setOnClickListener {
            navigateToDetail(getString(R.string.product_dap), R.drawable.img_dap, getString(R.string.price_275), getString(R.string.price_275_strikethrough))
        }
        binding.cardBest2.setOnClickListener {
            navigateToDetail(getString(R.string.product_cypermethrin_10), R.drawable.img_cypermethrin, getString(R.string.price_249), getString(R.string.price_249_strikethrough))
        }
        binding.cardBest3.setOnClickListener {
            navigateToDetail(getString(R.string.product_urea_46), R.drawable.img_urea, getString(R.string.price_266), getString(R.string.price_266_strikethrough))
        }
        binding.cardBest4.setOnClickListener {
            navigateToDetail(getString(R.string.product_micronutrients), R.drawable.img_micro, getString(R.string.price_199), getString(R.string.price_199_strikethrough))
        }
        binding.cardBest5.setOnClickListener {
            navigateToDetail(getString(R.string.product_glyphosate_41), R.drawable.img_glyphosate, getString(R.string.price_185), getString(R.string.price_185_strikethrough))
        }
        binding.cardBest6.setOnClickListener {
            navigateToDetail(getString(R.string.product_imidacloprid_17), R.drawable.img_insecticide, getString(R.string.price_315), getString(R.string.price_315_strikethrough))
        }
        binding.cardBest7.setOnClickListener {
            navigateToDetail(getString(R.string.product_npk_full), R.drawable.img_npk, getString(R.string.price_320), getString(R.string.price_320_strikethrough))
        }
        binding.cardBest8.setOnClickListener {
            navigateToDetail(getString(R.string.product_boron_20), R.drawable.img_bio_stimulant, getString(R.string.price_145), getString(R.string.price_145_strikethrough))
        }

        // Add to Cart Buttons
        binding.btnAddBest1.setOnClickListener {
            addToCart(getString(R.string.product_dap), "Fertilizer", 275, 340, "19% OFF", R.drawable.img_dap)
        }
        binding.btnAddBest2.setOnClickListener {
            addToCart(getString(R.string.product_cypermethrin_10), "Pesticide", 249, 299, "17% OFF", R.drawable.img_cypermethrin)
        }
        binding.btnAddBest3.setOnClickListener {
            addToCart(getString(R.string.product_urea_46), "Fertilizer", 266, 320, "17% OFF", R.drawable.img_urea)
        }
        binding.btnAddBest4.setOnClickListener {
            addToCart(getString(R.string.product_micronutrients), "Micronutrient", 199, 250, "20% OFF", R.drawable.img_micro)
        }
        binding.btnAddBest5.setOnClickListener {
            addToCart(getString(R.string.product_glyphosate_41), "Pesticide", 185, 220, "16% OFF", R.drawable.img_glyphosate)
        }
        binding.btnAddBest6.setOnClickListener {
            addToCart(getString(R.string.product_imidacloprid_17), "Pesticide", 315, 395, "20% OFF", R.drawable.img_insecticide)
        }
        binding.btnAddBest7.setOnClickListener {
            addToCart(getString(R.string.product_npk_full), "Fertilizer", 320, 400, "20% OFF", R.drawable.img_npk)
        }
        binding.btnAddBest8.setOnClickListener {
            addToCart(getString(R.string.product_boron_20), "Micronutrient", 145, 190, "24% OFF", R.drawable.img_bio_stimulant)
        }

        // Wishlist Buttons
        val wishlistBtns = listOf(
            binding.btnWishlist1, binding.btnWishlist2, binding.btnWishlist3, binding.btnWishlist4,
            binding.btnWishlist5, binding.btnWishlist6, binding.btnWishlist7, binding.btnWishlist8
        )
        wishlistBtns.forEachIndexed { index, btn ->
            btn.setOnClickListener {
                val item = getWishlistItemForIndex(index)
                val added = viewModel.toggleWishlist(item)
                if (added) {
                    Toast.makeText(requireContext(), "${item.name} added to wishlist", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(requireContext(), "${item.name} removed from wishlist", Toast.LENGTH_SHORT).show()
                }
            }
        }

        // Explore Combos
        binding.btnExploreCombo.setOnClickListener {
            findNavController().navigate(R.id.comboOffersFragment)
        }

        // Filter button
        binding.btnFilter.setOnClickListener {
            Toast.makeText(requireContext(), "Filter option clicked", Toast.LENGTH_SHORT).show()
        }
    }

    private fun observeWishlist() {
        val wishlistBtns = listOf(
            binding.btnWishlist1, binding.btnWishlist2, binding.btnWishlist3, binding.btnWishlist4,
            binding.btnWishlist5, binding.btnWishlist6, binding.btnWishlist7, binding.btnWishlist8
        )
        viewModel.wishlistItems.observe(viewLifecycleOwner) { wishlist ->
            wishlistBtns.forEachIndexed { index, btn ->
                val item = getWishlistItemForIndex(index)
                val inWishlist = wishlist.any { it.id == item.id || it.name == item.name }
                btn.setColorFilter(
                    ContextCompat.getColor(
                        requireContext(),
                        if (inWishlist) R.color.badge_red else R.color.text_gray
                    )
                )
            }
        }
    }

    private fun getWishlistItemForIndex(index: Int): WishlistItem {
        return when (index) {
            0 -> WishlistItem("b1", getString(R.string.product_dap), "1 kg", 4.5f, 256, 275, 340, "19% OFF", R.drawable.img_dap)
            1 -> WishlistItem("b2", getString(R.string.product_cypermethrin_10), "500 ml", 4.5f, 196, 249, 299, "17% OFF", R.drawable.img_cypermethrin)
            2 -> WishlistItem("b3", getString(R.string.product_urea_46), "1 kg", 4.5f, 300, 266, 320, "17% OFF", R.drawable.img_urea)
            3 -> WishlistItem("b4", getString(R.string.product_micronutrients), "1 kg", 4.4f, 142, 199, 250, "20% OFF", R.drawable.img_micro)
            4 -> WishlistItem("b5", getString(R.string.product_glyphosate_41), "1 Ltr", 4.2f, 171, 185, 220, "16% OFF", R.drawable.img_glyphosate)
            5 -> WishlistItem("b6", getString(R.string.product_imidacloprid_17), "500 ml", 4.6f, 143, 315, 395, "20% OFF", R.drawable.img_insecticide)
            6 -> WishlistItem("b7", getString(R.string.product_npk_full), "1 kg", 4.6f, 128, 320, 400, "20% OFF", R.drawable.img_npk)
            else -> WishlistItem("b8", getString(R.string.product_boron_20), "250 ml", 4.4f, 96, 145, 190, "24% OFF", R.drawable.img_bio_stimulant)
        }
    }

    private fun addToCart(name: String, cat: String, price: Int, oldPrice: Int, disc: String, img: Int) {
        val item = CartItem(
            id = name,
            name = name,
            category = cat,
            size = "1 kg",
            price = price,
            oldPrice = oldPrice,
            discount = false,
            discountText = disc,
            imageResId = img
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
