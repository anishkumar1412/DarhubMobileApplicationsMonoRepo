package com.darhub.krishikart.ui.view

import android.graphics.Paint
import android.os.Bundle
import android.os.CountDownTimer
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
import com.darhub.krishikart.databinding.FragmentDealOfTheDayBinding
import com.darhub.krishikart.ui.util.HeaderHandler
import com.darhub.krishikart.ui.viewmodel.MainViewModel
import com.darhub.krishikart.ui.viewmodel.ViewModelFactory
import java.util.concurrent.TimeUnit

class DealOfTheDayFragment : Fragment() {

    private var _binding: FragmentDealOfTheDayBinding? = null
    private val binding get() = _binding!!
    private lateinit var viewModel: MainViewModel
    private var countDownTimer: CountDownTimer? = null
    private var currentQuantity = 1

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentDealOfTheDayBinding.inflate(inflater, container, false)
        val repository = MainRepository()
        val factory = ViewModelFactory(repository)
        viewModel = ViewModelProvider(requireActivity(), factory).get(MainViewModel::class.java)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupHeader()
        setupClickListeners()
        startCountdown()
        binding.tvOldPrice.paintFlags = binding.tvOldPrice.paintFlags or Paint.STRIKE_THRU_TEXT_FLAG
    }

    private fun setupHeader() {
        val headerView = binding.root.findViewById<View>(R.id.headerActions)
        HeaderHandler.setupHeader(this, headerView, viewModel)
        
        binding.btnBack.setOnClickListener {
            findNavController().popBackStack()
        }
    }

    private fun setupClickListeners() {
        binding.btnPlus.setOnClickListener {
            currentQuantity++
            binding.tvQuantity.text = currentQuantity.toString()
        }

        binding.btnMinus.setOnClickListener {
            if (currentQuantity > 1) {
                currentQuantity--
                binding.tvQuantity.text = currentQuantity.toString()
            }
        }

        binding.btnAddToCart.setOnClickListener {
            addToCart("NPK 19:19:19", "Fertilizer", 720, 1050, "31% OFF", R.drawable.img_npk, currentQuantity)
        }

        binding.btnAddMore1.setOnClickListener {
            addToCart("Nano Urea Liquid", "Fertilizer", 215, 299, "28% OFF", R.drawable.img_urea)
        }
        
        binding.btnAddMore2.setOnClickListener {
            addToCart("Fungicide Carbendazim", "Pesticide", 256, 320, "20% OFF", R.drawable.img_fungicides)
        }

        binding.btnAddMore3.setOnClickListener {
            addToCart("MKP Fertilizer", "Fertilizer", 225, 299, "25% OFF", R.drawable.ic_potash)
        }

        binding.btnAddMore4.setOnClickListener {
            addToCart("Neem Oil", "Pesticide", 110, 135, "10% OFF", R.drawable.img_neem_oil)
        }
        
        binding.btnExploreCombos.setOnClickListener {
            findNavController().navigate(R.id.comboOffersFragment)
        }
    }

    private fun addToCart(name: String, cat: String, price: Int, oldPrice: Int, disc: String, img: Int, quantity: Int = 1) {
        val item = CartItem(
            id = name,
            name = name,
            category = cat,
            size = "1 kg",
            price = price,
            oldPrice = oldPrice,
            discount = false,
            discountText = disc,
            imageResId = img,
            quantity = quantity
        )
        viewModel.addToCart(item)
        Toast.makeText(requireContext(), "$name added to cart", Toast.LENGTH_SHORT).show()
    }

    private fun startCountdown() {
        val timeInFuture: Long = TimeUnit.HOURS.toMillis(10) + TimeUnit.MINUTES.toMillis(24) + TimeUnit.SECONDS.toMillis(35)
        
        countDownTimer = object : CountDownTimer(timeInFuture, 1000) {
            override fun onTick(millisUntilFinished: Long) {
                val hours = TimeUnit.MILLISECONDS.toHours(millisUntilFinished)
                val minutes = TimeUnit.MILLISECONDS.toMinutes(millisUntilFinished) % 60
                val seconds = TimeUnit.MILLISECONDS.toSeconds(millisUntilFinished) % 60
                
                binding.tvHours.text = String.format("%02d", hours)
                binding.tvMins.text = String.format("%02d", minutes)
                binding.tvSecs.text = String.format("%02d", seconds)
            }

            override fun onFinish() {
                binding.tvHours.text = "00"
                binding.tvMins.text = "00"
                binding.tvSecs.text = "00"
            }
        }.start()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        countDownTimer?.cancel()
        _binding = null
    }
}
