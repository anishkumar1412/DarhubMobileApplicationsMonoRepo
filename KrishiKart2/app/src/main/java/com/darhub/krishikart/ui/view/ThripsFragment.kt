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
import com.darhub.krishikart.databinding.FragmentThripsBinding
import com.darhub.krishikart.ui.util.HeaderHandler
import com.darhub.krishikart.ui.viewmodel.MainViewModel
import com.darhub.krishikart.ui.viewmodel.ViewModelFactory

class ThripsFragment : Fragment() {

    private var _binding: FragmentThripsBinding? = null
    private val binding get() = _binding!!

    private lateinit var viewModel: MainViewModel

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentThripsBinding.inflate(inflater, container, false)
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
        binding.btnHowToControlThrips.setOnClickListener {
            Toast.makeText(requireContext(), "Opening How to Control Thrips guide...", Toast.LENGTH_SHORT).show()
        }
        binding.btnFilterThripsProducts.setOnClickListener {
            Toast.makeText(requireContext(), "Filter products clicked", Toast.LENGTH_SHORT).show()
        }
        binding.btnChatExpertThrips.setOnClickListener {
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
        binding.btnAddToCartThrips1.setOnClickListener {
            addToCart("Virtako®", "Insecticide", 950, 1150, "17% OFF", R.drawable.img_micro)
        }
        binding.btnAddToCartThrips2.setOnClickListener {
            addToCart("Confidor®", "Insecticide", 320, 400, "20% OFF", R.drawable.img_cypermethrin)
        }
        binding.btnAddToCartThrips3.setOnClickListener {
            addToCart("Actara®", "Insecticide", 260, 320, "18% OFF", R.drawable.img_fungicides)
        }
        binding.btnAddToCartThrips4.setOnClickListener {
            addToCart("Delegate®", "Insecticide", 630, 780, "19% OFF", R.drawable.img_glyphosate)
        }
        binding.btnAddToCartThrips5.setOnClickListener {
            addToCart("Tracer®", "Insecticide", 220, 280, "21% OFF", R.drawable.img_neem_oil)
        }
        binding.btnAddToCartThrips6.setOnClickListener {
            addToCart("Exalt®", "Insecticide", 950, 1150, "17% OFF", R.drawable.img_npk)
        }
        binding.btnAddToCartThrips7.setOnClickListener {
            addToCart("Movento®", "Insecticide", 780, 950, "18% OFF", R.drawable.img_urea)
        }
        binding.btnAddToCartThrips8.setOnClickListener {
            addToCart("Vertimec®", "Insecticide", 200, 250, "20% OFF", R.drawable.img_cypermethrin)
        }

        // Product Cards
        binding.cardThrips1.setOnClickListener {
            navigateToDetail("Virtako®", R.drawable.img_micro, "₹950", "₹1,150")
        }
        binding.cardThrips2.setOnClickListener {
            navigateToDetail("Confidor®", R.drawable.img_cypermethrin, "₹320", "₹400")
        }
        binding.cardThrips3.setOnClickListener {
            navigateToDetail("Actara®", R.drawable.img_fungicides, "₹260", "₹320")
        }
        binding.cardThrips4.setOnClickListener {
            navigateToDetail("Delegate®", R.drawable.img_glyphosate, "₹630", "₹780")
        }
        binding.cardThrips5.setOnClickListener {
            navigateToDetail("Tracer®", R.drawable.img_neem_oil, "₹220", "₹280")
        }
        binding.cardThrips6.setOnClickListener {
            navigateToDetail("Exalt®", R.drawable.img_npk, "₹950", "₹1,150")
        }
        binding.cardThrips7.setOnClickListener {
            navigateToDetail("Movento®", R.drawable.img_urea, "₹780", "₹950")
        }
        binding.cardThrips8.setOnClickListener {
            navigateToDetail("Vertimec®", R.drawable.img_cypermethrin, "₹200", "₹250")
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
