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
import com.darhub.krishikart.databinding.FragmentBroadLeavesWeedBinding
import com.darhub.krishikart.ui.util.HeaderHandler
import com.darhub.krishikart.ui.viewmodel.MainViewModel
import com.darhub.krishikart.ui.viewmodel.ViewModelFactory

class BroadLeavesWeedFragment : Fragment() {

    private var _binding: FragmentBroadLeavesWeedBinding? = null
    private val binding get() = _binding!!

    private lateinit var viewModel: MainViewModel

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentBroadLeavesWeedBinding.inflate(inflater, container, false)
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
        binding.btnHowToUseHerbicides.setOnClickListener {
            Toast.makeText(requireContext(), "Opening How to Use Herbicides guide...", Toast.LENGTH_SHORT).show()
        }
        binding.btnFilterWeedProducts.setOnClickListener {
            Toast.makeText(requireContext(), "Filter weed products clicked", Toast.LENGTH_SHORT).show()
        }
        binding.btnChatExpertWeed.setOnClickListener {
            findNavController().navigate(R.id.liveChatFragment)
        }

        // Navigation Tabs
        binding.tabAboutWeed.setOnClickListener {
            Toast.makeText(requireContext(), "About Weed tab selected", Toast.LENGTH_SHORT).show()
        }
        binding.tabSymptoms.setOnClickListener {
            Toast.makeText(requireContext(), "Symptoms tab selected", Toast.LENGTH_SHORT).show()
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
        binding.btnAddToCartWeed1.setOnClickListener {
            addToCart("Nominee Gold®", "Herbicide", 310, 380, "18% OFF", R.drawable.img_npk)
        }
        binding.btnAddToCartWeed2.setOnClickListener {
            addToCart("Sago®", "Herbicide", 285, 340, "16% OFF", R.drawable.img_cypermethrin)
        }
        binding.btnAddToCartWeed3.setOnClickListener {
            addToCart("Almix®", "Herbicide", 270, 320, "15% OFF", R.drawable.img_fungicides)
        }
        binding.btnAddToCartWeed4.setOnClickListener {
            addToCart("Sunrice®", "Herbicide", 240, 290, "17% OFF", R.drawable.img_urea)
        }
        binding.btnAddToCartWeed5.setOnClickListener {
            addToCart("Fusilade Forte®", "Herbicide", 420, 500, "16% OFF", R.drawable.img_micro)
        }
        binding.btnAddToCartWeed6.setOnClickListener {
            addToCart("Weedex®", "Herbicide", 190, 230, "17% OFF", R.drawable.img_glyphosate)
        }

        // Product Cards
        binding.cardWeed1.setOnClickListener {
            navigateToDetail("Nominee Gold®", R.drawable.img_npk, "₹310", "₹380")
        }
        binding.cardWeed2.setOnClickListener {
            navigateToDetail("Sago®", R.drawable.img_cypermethrin, "₹285", "₹340")
        }
        binding.cardWeed3.setOnClickListener {
            navigateToDetail("Almix®", R.drawable.img_fungicides, "₹270", "₹320")
        }
        binding.cardWeed4.setOnClickListener {
            navigateToDetail("Sunrice®", R.drawable.img_urea, "₹240", "₹290")
        }
        binding.cardWeed5.setOnClickListener {
            navigateToDetail("Fusilade Forte®", R.drawable.img_micro, "₹420", "₹500")
        }
        binding.cardWeed6.setOnClickListener {
            navigateToDetail("Weedex®", R.drawable.img_glyphosate, "₹190", "₹230")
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
