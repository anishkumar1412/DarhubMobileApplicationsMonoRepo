package com.darhub.krishikart.ui.view

import android.graphics.Paint
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.navigation.fragment.findNavController
import com.darhub.krishikart.R
import com.darhub.krishikart.data.model.CartItem
import com.darhub.krishikart.data.model.WishlistItem
import com.darhub.krishikart.data.repository.MainRepository
import com.darhub.krishikart.databinding.FragmentComboOffersBinding
import com.darhub.krishikart.ui.util.HeaderHandler
import com.darhub.krishikart.ui.viewmodel.MainViewModel
import com.darhub.krishikart.ui.viewmodel.ViewModelFactory

class ComboOffersFragment : Fragment() {

    private var _binding: FragmentComboOffersBinding? = null
    private val binding get() = _binding!!

    private lateinit var viewModel: MainViewModel

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentComboOffersBinding.inflate(inflater, container, false)
        val repository = MainRepository()
        val factory = ViewModelFactory(repository)
        viewModel = ViewModelProvider(requireActivity(), factory).get(MainViewModel::class.java)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupHeader()
        applyStrikeThrough()
        setupClickListeners()
        observeWishlist()
    }

    private fun setupHeader() {
        val headerView = binding.root.findViewById<View>(R.id.headerActions)
        HeaderHandler.setupHeader(this, headerView, viewModel)

        binding.btnBack.setOnClickListener {
            findNavController().popBackStack()
        }
    }

    private fun applyStrikeThrough() {
        binding.tvOldPriceCombo1.paintFlags = binding.tvOldPriceCombo1.paintFlags or Paint.STRIKE_THRU_TEXT_FLAG
        binding.tvOldPriceCombo2.paintFlags = binding.tvOldPriceCombo2.paintFlags or Paint.STRIKE_THRU_TEXT_FLAG
        binding.tvOldPriceCombo3.paintFlags = binding.tvOldPriceCombo3.paintFlags or Paint.STRIKE_THRU_TEXT_FLAG
        binding.tvOldPriceCombo4.paintFlags = binding.tvOldPriceCombo4.paintFlags or Paint.STRIKE_THRU_TEXT_FLAG
        binding.tvOldPriceBest1.paintFlags = binding.tvOldPriceBest1.paintFlags or Paint.STRIKE_THRU_TEXT_FLAG
        binding.tvOldPriceBest2.paintFlags = binding.tvOldPriceBest2.paintFlags or Paint.STRIKE_THRU_TEXT_FLAG
    }

    private fun setupClickListeners() {
        // Add to Cart Click Listeners
        binding.btnAddCombo1.setOnClickListener {
            addToCart(getString(R.string.combo_1_name), "Combo Offer", 740, 990, "25% OFF", R.drawable.img_growth_booster_combo)
        }
        binding.btnAddCombo2.setOnClickListener {
            addToCart(getString(R.string.combo_2_name), "Combo Offer", 520, 650, "20% OFF", R.drawable.img_crop_protection_combo)
        }
        binding.btnAddCombo3.setOnClickListener {
            addToCart(getString(R.string.combo_3_name), "Combo Offer", 915, 1250, "27% OFF", R.drawable.img_complete_nutrition_combo)
        }
        binding.btnAddCombo4.setOnClickListener {
            addToCart(getString(R.string.combo_4_name), "Combo Offer", 565, 725, "22% OFF", R.drawable.img_organic_care_combo)
        }
        binding.btnAddBestCombo1.setOnClickListener {
            addToCart(getString(R.string.combo_best_1_name), "Combo Offer", 845, 1125, "25% OFF", R.drawable.img_permium_farming_combo)
        }
        binding.btnAddBestCombo2.setOnClickListener {
            addToCart(getString(R.string.combo_best_2_name), "Combo Offer", 675, 875, "23% OFF", R.drawable.img_healthy_crop_combo)
        }

        // Product Card Detail Clicks
        binding.cardCombo1.setOnClickListener {
            navigateToDetail(getString(R.string.combo_1_name), R.drawable.img_growth_booster_combo, getString(R.string.combo_1_price), getString(R.string.combo_1_old_price))
        }
        binding.cardCombo2.setOnClickListener {
            navigateToDetail(getString(R.string.combo_2_name), R.drawable.img_crop_protection_combo, getString(R.string.combo_2_price), getString(R.string.combo_2_old_price))
        }
        binding.cardCombo3.setOnClickListener {
            navigateToDetail(getString(R.string.combo_3_name), R.drawable.img_complete_nutrition_combo, getString(R.string.combo_3_price), getString(R.string.combo_3_old_price))
        }
        binding.cardCombo4.setOnClickListener {
            navigateToDetail(getString(R.string.combo_4_name), R.drawable.img_organic_care_combo, getString(R.string.combo_4_price), getString(R.string.combo_4_old_price))
        }

        // Wishlist Buttons
        val wishlistBtns = listOf(
            binding.btnWishlistCombo1, binding.btnWishlistCombo2, binding.btnWishlistCombo3, binding.btnWishlistCombo4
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

        // Explore All Combos
        binding.btnExploreAllCombos.setOnClickListener {
            Toast.makeText(requireContext(), "Exploring All Combos...", Toast.LENGTH_SHORT).show()
        }
    }

    private fun observeWishlist() {
        val wishlistBtns = listOf(
            binding.btnWishlistCombo1, binding.btnWishlistCombo2, binding.btnWishlistCombo3, binding.btnWishlistCombo4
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
            0 -> WishlistItem("c1", getString(R.string.combo_1_name), "Combo Pack", 4.7f, 180, 740, 990, "25% OFF", R.drawable.img_growth_booster_combo)
            1 -> WishlistItem("c2", getString(R.string.combo_2_name), "Combo Pack", 4.6f, 140, 520, 650, "20% OFF", R.drawable.img_crop_protection_combo)
            2 -> WishlistItem("c3", getString(R.string.combo_3_name), "Combo Pack", 4.8f, 210, 915, 1250, "27% OFF", R.drawable.img_complete_nutrition_combo)
            else -> WishlistItem("c4", getString(R.string.combo_4_name), "Combo Pack", 4.5f, 95, 565, 725, "22% OFF", R.drawable.img_organic_care_combo)
        }
    }

    private fun addToCart(name: String, cat: String, price: Int, oldPrice: Int, disc: String, img: Int) {
        val item = CartItem(
            id = name,
            name = name,
            category = cat,
            size = "Combo Pack",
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
