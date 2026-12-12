package com.darhub.darhubfarmer.ui.fragments.offers

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Paint
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import com.darhub.darhubfarmer.R
import com.darhub.darhubfarmer.data.repository.MainRepository
import com.darhub.darhubfarmer.ui.viewmodels.AppViewModel
import com.darhub.darhubfarmer.ui.home.booking.BookFragment

class SpecialOfferFragment : Fragment(R.layout.fragment_special_offer) {

    private lateinit var appViewModel: AppViewModel

    // Central Data variables
    private val promoCode = "FIRST10"
    private val expiryDate = "31 May 2026"

    // Views
    private lateinit var tvPromoCode: TextView
    private lateinit var btnCopyCode: View
    private lateinit var tvOfferExpiry: TextView
    private lateinit var tvRedeemStep2Sub: TextView
    private lateinit var tvInfoAutoApply: TextView

    // Sample Service Card Views
    private lateinit var ivSampleServiceThumb: ImageView
    private lateinit var tvSampleServiceName: TextView
    private lateinit var tvSampleDate: TextView
    private lateinit var tvSampleLocation: TextView
    private lateinit var tvSampleOriginalPrice: TextView
    private lateinit var tvSampleDiscountPrice: TextView

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Connect to the Central Brain
        appViewModel = ViewModelProvider(requireActivity())[AppViewModel::class.java]

        initViews(view)
        setupClickListeners()
        populateDynamicData()
    }

    private fun initViews(view: View) {
        tvPromoCode = view.findViewById(R.id.tvPromoCode)
        btnCopyCode = view.findViewById(R.id.btnCopyCode)
        tvOfferExpiry = view.findViewById(R.id.tvOfferExpiry)
        tvRedeemStep2Sub = view.findViewById(R.id.tvRedeemStep2Sub)
        tvInfoAutoApply = view.findViewById(R.id.tvInfoAutoApply)

        // Sample Service
        ivSampleServiceThumb = view.findViewById(R.id.ivSampleServiceThumb)
        tvSampleServiceName = view.findViewById(R.id.tvSampleServiceName)
        tvSampleDate = view.findViewById(R.id.tvSampleDate)
        tvSampleLocation = view.findViewById(R.id.tvSampleLocation)

        tvSampleOriginalPrice = view.findViewById(R.id.tvSampleOriginalPrice)
        // Add Strikethrough to original price
        tvSampleOriginalPrice.paintFlags = tvSampleOriginalPrice.paintFlags or Paint.STRIKE_THRU_TEXT_FLAG

        tvSampleDiscountPrice = view.findViewById(R.id.tvSampleDiscountPrice)
    }

    private fun setupClickListeners() {
        requireView().findViewById<View>(R.id.btnBack)?.setOnClickListener {
            parentFragmentManager.popBackStack()
        }

        btnCopyCode.setOnClickListener {
            val clipboard = requireContext().getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            val clip = ClipData.newPlainText("Promo Code", promoCode)
            clipboard.setPrimaryClip(clip)

            val successMsg = getString(R.string.msg_code_copied, promoCode)
            Toast.makeText(requireContext(), successMsg, Toast.LENGTH_SHORT).show()
        }

        requireView().findViewById<View>(R.id.btnViewAllServices)?.setOnClickListener {
            Toast.makeText(requireContext(), "Opening Services Catalog...", Toast.LENGTH_SHORT).show()
            // Navigate to catalog
        }

        requireView().findViewById<View>(R.id.btnBookServiceNow)?.setOnClickListener {
            val fragment = BookFragment()
            parentFragmentManager.beginTransaction()
                .replace(R.id.fragmentContainer, fragment)
                .addToBackStack(null)
                .commit()
        }
    }

    private fun populateDynamicData() {
        // 1. Populate standard offer texts
        tvPromoCode.text = promoCode
        tvOfferExpiry.text = getString(R.string.offer_detail_3_sub, expiryDate)
        tvRedeemStep2Sub.text = getString(R.string.redeem_step_2_sub, promoCode)
        tvInfoAutoApply.text = getString(R.string.info_auto_apply, promoCode)

        // 2. Pull a sample service from Central Brain (MainRepository) to show how the math works
        val sampleTransactionId = "BK2505222001" // Using the mock one we rely on for testing
        val transaction = MainRepository.getTransactionById(sampleTransactionId)

        tvSampleServiceName.text = transaction?.title ?: "Rice Spraying Service"
        tvSampleDate.text = transaction?.date ?: "22 May 2026, 08:30 AM"
        tvSampleLocation.text = getString(R.string.mock_field_area)
        transaction?.imageRes?.let { ivSampleServiceThumb.setImageResource(it) }

        // Perform mock math to demonstrate the discount visually
        val basePrice = 2800
        val discount = (basePrice * 0.10).toInt()
        val finalPrice = basePrice - discount

        tvSampleOriginalPrice.text = getString(R.string.dynamic_rupee_format, basePrice)
        tvSampleDiscountPrice.text = getString(R.string.dynamic_rupee_format, finalPrice)
    }
}