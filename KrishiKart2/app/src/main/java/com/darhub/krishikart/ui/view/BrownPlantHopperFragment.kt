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
import com.darhub.krishikart.databinding.FragmentBrownPlantHopperBinding
import com.darhub.krishikart.ui.util.HeaderHandler
import com.darhub.krishikart.ui.viewmodel.MainViewModel
import com.darhub.krishikart.ui.viewmodel.ViewModelFactory

class BrownPlantHopperFragment : Fragment() {

    private var _binding: FragmentBrownPlantHopperBinding? = null
    private val binding get() = _binding!!

    private lateinit var viewModel: MainViewModel

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentBrownPlantHopperBinding.inflate(inflater, container, false)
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
        binding.btnHowToControlBph.setOnClickListener {
            Toast.makeText(requireContext(), "Opening How to Control BPH guide...", Toast.LENGTH_SHORT).show()
        }
        binding.btnFilterBphProducts.setOnClickListener {
            Toast.makeText(requireContext(), "Filter products clicked", Toast.LENGTH_SHORT).show()
        }
        binding.btnChatExpertBph.setOnClickListener {
            findNavController().navigate(R.id.liveChatFragment)
        }

        // Navigation Tabs
        binding.tabAboutPest.setOnClickListener {
            Toast.makeText(requireContext(), "About Pest tab selected", Toast.LENGTH_SHORT).show()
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
        binding.btnAddToCartBph1.setOnClickListener {
            addToCart("BPH Special®", "Insecticide", 220, 280, "21% OFF", R.drawable.img_npk)
        }
        binding.btnAddToCartBph2.setOnClickListener {
            addToCart("Chess®", "Insecticide", 50, 65, "23% OFF", R.drawable.img_cypermethrin)
        }
        binding.btnAddToCartBph3.setOnClickListener {
            addToCart("Hopper Max®", "Insecticide", 40, 50, "20% OFF", R.drawable.img_fungicides)
        }
        binding.btnAddToCartBph4.setOnClickListener {
            addToCart("Sundar®", "Insecticide", 60, 80, "25% OFF", R.drawable.img_glyphosate)
        }
        binding.btnAddToCartBph5.setOnClickListener {
            addToCart("Oshin®", "Insecticide", 55, 70, "21% OFF", R.drawable.img_micro)
        }
        binding.btnAddToCartBph6.setOnClickListener {
            addToCart("BPH Fighter®", "Insecticide", 120, 150, "20% OFF", R.drawable.img_urea)
        }
        binding.btnAddToCartBph7.setOnClickListener {
            addToCart("Hopper Kill®", "Insecticide", 50, 65, "23% OFF", R.drawable.img_neem_oil)
        }

        // Product Cards
        binding.cardBph1.setOnClickListener {
            navigateToDetail("BPH Special®", R.drawable.img_npk, "₹220", "₹280")
        }
        binding.cardBph2.setOnClickListener {
            navigateToDetail("Chess®", R.drawable.img_cypermethrin, "₹50", "₹65")
        }
        binding.cardBph3.setOnClickListener {
            navigateToDetail("Hopper Max®", R.drawable.img_fungicides, "₹40", "₹50")
        }
        binding.cardBph4.setOnClickListener {
            navigateToDetail("Sundar®", R.drawable.img_glyphosate, "₹60", "₹80")
        }
        binding.cardBph5.setOnClickListener {
            navigateToDetail("Oshin®", R.drawable.img_micro, "₹55", "₹70")
        }
        binding.cardBph6.setOnClickListener {
            navigateToDetail("BPH Fighter®", R.drawable.img_urea, "₹120", "₹150")
        }
        binding.cardBph7.setOnClickListener {
            navigateToDetail("Hopper Kill®", R.drawable.img_neem_oil, "₹50", "₹65")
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
