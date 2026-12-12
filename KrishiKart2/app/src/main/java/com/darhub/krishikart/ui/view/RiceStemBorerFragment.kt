package com.darhub.krishikart.ui.view

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.navigation.fragment.findNavController
import com.darhub.krishikart.R
import com.darhub.krishikart.data.model.CartItem
import com.darhub.krishikart.data.repository.MainRepository
import com.darhub.krishikart.databinding.FragmentRiceStemBorerBinding
import com.darhub.krishikart.ui.util.HeaderHandler
import com.darhub.krishikart.ui.viewmodel.MainViewModel
import com.darhub.krishikart.ui.viewmodel.ViewModelFactory

class RiceStemBorerFragment : Fragment() {

    private var _binding: FragmentRiceStemBorerBinding? = null
    private val binding get() = _binding!!

    private lateinit var viewModel: MainViewModel

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentRiceStemBorerBinding.inflate(inflater, container, false)
        val repository = MainRepository()
        val factory = ViewModelFactory(repository)
        viewModel = ViewModelProvider(requireActivity(), factory).get(MainViewModel::class.java)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupHeader()
        setupClickListeners()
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
            findNavController().navigate(R.id.cropDetailFragment)
        }

        // Action Buttons
        binding.btnHowToControlStemBorer.setOnClickListener {
            Toast.makeText(requireContext(), "Opening How to Control Rice Stem Borer guide...", Toast.LENGTH_SHORT).show()
        }
        binding.btnFilterBorerProducts.setOnClickListener {
            Toast.makeText(requireContext(), "Filter products clicked", Toast.LENGTH_SHORT).show()
        }
        binding.btnChatExpertBorer.setOnClickListener {
            findNavController().navigate(R.id.liveChatFragment)
        }

        // Navigation Tabs
        binding.tabAboutPest.setOnClickListener {
            Toast.makeText(requireContext(), "About Pest tab selected", Toast.LENGTH_SHORT).show()
        }
        binding.tabSymptoms.setOnClickListener {
            Toast.makeText(requireContext(), "Symptoms tab selected", Toast.LENGTH_SHORT).show()
        }
        binding.tabLifeCycle.setOnClickListener {
            Toast.makeText(requireContext(), "Life Cycle tab selected", Toast.LENGTH_SHORT).show()
        }
        binding.tabSolutions.setOnClickListener {
            Toast.makeText(requireContext(), "Solutions tab selected", Toast.LENGTH_SHORT).show()
        }
        binding.tabPrevention.setOnClickListener {
            Toast.makeText(requireContext(), "Prevention tab selected", Toast.LENGTH_SHORT).show()
        }
        binding.tabGallery.setOnClickListener {
            Toast.makeText(requireContext(), "Gallery tab selected", Toast.LENGTH_SHORT).show()
        }

        // Add to Cart Listeners
        binding.btnAddToCartBorer1.setOnClickListener {
            addToCart("FURADAN 3GR", "Insecticide", 180, 220, "18% OFF", R.drawable.img_npk)
        }
        binding.btnAddToCartBorer2.setOnClickListener {
            addToCart("Regent®", "Insecticide", 320, 390, "18% OFF", R.drawable.img_cypermethrin)
        }
        binding.btnAddToCartBorer3.setOnClickListener {
            addToCart("Virtako®", "Insecticide", 950, 1150, "17% OFF", R.drawable.img_micro)
        }
        binding.btnAddToCartBorer4.setOnClickListener {
            addToCart("Chess®", "Insecticide", 60, 75, "20% OFF", R.drawable.img_urea)
        }
        binding.btnAddToCartBorer5.setOnClickListener {
            addToCart("Nominee Gold®", "Insecticide", 220, 280, "21% OFF", R.drawable.img_fungicides)
        }
        binding.btnAddToCartBorer6.setOnClickListener {
            addToCart("Oshin®", "Insecticide", 55, 70, "21% OFF", R.drawable.img_glyphosate)
        }
        binding.btnAddToCartBorer7.setOnClickListener {
            addToCart("Tracer®", "Insecticide", 220, 280, "21% OFF", R.drawable.img_neem_oil)
        }
        binding.btnAddToCartBorer8.setOnClickListener {
            addToCart("NeemAzal® T/S", "Insecticide", 190, 240, "20% OFF", R.drawable.img_organic_farming)
        }

        // Product Cards
        binding.cardBorer1.setOnClickListener {
            navigateToDetail("FURADAN 3GR", R.drawable.img_npk, "₹180", "₹220")
        }
        binding.cardBorer2.setOnClickListener {
            navigateToDetail("Regent®", R.drawable.img_cypermethrin, "₹320", "₹390")
        }
        binding.cardBorer3.setOnClickListener {
            navigateToDetail("Virtako®", R.drawable.img_micro, "₹950", "₹1,150")
        }
        binding.cardBorer4.setOnClickListener {
            navigateToDetail("Chess®", R.drawable.img_urea, "₹60", "₹75")
        }
        binding.cardBorer5.setOnClickListener {
            navigateToDetail("Nominee Gold®", R.drawable.img_fungicides, "₹220", "₹280")
        }
        binding.cardBorer6.setOnClickListener {
            navigateToDetail("Oshin®", R.drawable.img_glyphosate, "₹55", "₹70")
        }
        binding.cardBorer7.setOnClickListener {
            navigateToDetail("Tracer®", R.drawable.img_neem_oil, "₹220", "₹280")
        }
        binding.cardBorer8.setOnClickListener {
            navigateToDetail("NeemAzal® T/S", R.drawable.img_organic_farming, "₹190", "₹240")
        }
    }

    private fun addToCart(name: String, cat: String, price: Int, oldPrice: Int, disc: String, img: Int) {
        val item = CartItem(
            id = name,
            name = name,
            category = cat,
            size = "100 ml",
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
