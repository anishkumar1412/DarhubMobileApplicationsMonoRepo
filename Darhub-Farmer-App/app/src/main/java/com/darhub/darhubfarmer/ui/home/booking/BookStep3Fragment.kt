package com.darhub.darhubfarmer.ui.home.booking

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import com.darhub.darhubfarmer.R
import com.darhub.darhubfarmer.utils.showLoading
import com.darhub.darhubfarmer.databinding.FragmentBookStep3Binding
import com.darhub.darhubfarmer.ui.viewmodels.AppViewModel
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Locale

import com.darhub.darhubfarmer.data.network.models.CreateOrderRequest
import com.darhub.darhubfarmer.data.network.models.OrderAddress
import com.darhub.darhubfarmer.data.network.models.OrderFarmerDetails
import com.darhub.darhubfarmer.utils.SessionManager
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import android.graphics.Color
import android.view.Gravity
import androidx.core.widget.addTextChangedListener

/**
 * Fragment handling Step 3 of the Drone Booking Flow: Review & Confirm.
 * Aggregates all data from the AppViewModel and renders the final summary.
 */
class BookStep3Fragment : Fragment() {

    private var _binding: FragmentBookStep3Binding? = null
    private val binding get() = _binding!!

    private lateinit var appViewModel: AppViewModel
    private lateinit var bookingViewModel: BookingViewModel
    private lateinit var sessionManager: SessionManager

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentBookStep3Binding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        appViewModel = ViewModelProvider(requireActivity())[AppViewModel::class.java]
        bookingViewModel = ViewModelProvider(this)[BookingViewModel::class.java]
        sessionManager = SessionManager(requireContext())

        populateReviewData()
        setupCheckboxes()
        setupClickActions()
        observeBookingViewModel()
    }

    private fun observeBookingViewModel() {
        bookingViewModel.createOrderResponse.observe(viewLifecycleOwner) { response ->
            if (response != null) {
                appViewModel.bookingIdFromServer.value = response.bookingId
                // From now on the amount shown is what the server stored for this order
                response.totalPrice?.let { appViewModel.bookingTotalCost.value = it.toString() }
                appViewModel.bookingOtpFromServer.value = response.devOtp
                bookingViewModel.consumeCreateOrderResponse()

                if (response.otpRequired == false) {
                    // Logged-in farmer: the booking is already confirmed, nothing to enter. The spinner keeps
                    // running until the success screen opens.
                    navigateToSuccess()
                } else {
                    // The order exists and waits for the code: stop the spinner, but keep the button locked so a
                    // second order cannot be created
                    setConfirmLoading(false)
                    binding.btnConfirmBookingFinal.isEnabled = false
                    showOtpVerificationDialog(response.bookingId, response.devOtp)
                }
            }
        }

        bookingViewModel.verifyOtpResponse.observe(viewLifecycleOwner) { response ->
            if (response != null) {
                navigateToSuccess()
            }
        }

        bookingViewModel.error.observe(viewLifecycleOwner) { msg ->
            if (msg != null) {
                Toast.makeText(requireContext(), msg, Toast.LENGTH_LONG).show()
                // The booking failed: let the farmer fix the problem and try again
                setConfirmLoading(false)
                binding.btnConfirmBookingFinal.isEnabled = binding.cbConfirmDetails.isChecked
            }
        }
    }

    private fun showOtpVerificationDialog(bookingId: String, devOtp: String?) {
        val context = requireContext()
        val layout = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(60, 40, 60, 40)
        }

        val tvInfo = TextView(context).apply {
            text = "Enter 6-digit OTP sent to your mobile"
            textSize = 14f
            setTextColor(Color.BLACK)
            gravity = Gravity.CENTER
        }
        
        val etOtp = EditText(context).apply {
            hint = "XXXXXX"
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
            gravity = Gravity.CENTER
            textSize = 24f
            filters = arrayOf(android.text.InputFilter.LengthFilter(6))
        }
        
        if (devOtp != null) {
            tvInfo.text = "Enter OTP (Dev Hint: $devOtp)"
        }

        layout.addView(tvInfo)
        layout.addView(etOtp)

        val dialog = MaterialAlertDialogBuilder(context)
            .setTitle("Confirm Booking")
            .setView(layout)
            .setPositiveButton("Verify", null)
            .setNegativeButton("Cancel", null)
            .create()

        dialog.show()

        dialog.getButton(androidx.appcompat.app.AlertDialog.BUTTON_POSITIVE).setOnClickListener {
            val otp = etOtp.text.toString()
            if (otp.length == 6) {
                setConfirmLoading(true, confirming = true)
                bookingViewModel.verifyOtp(bookingId, otp)
                dialog.dismiss()
            } else {
                Toast.makeText(context, "Enter 6 digits", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun navigateToSuccess() {
        val parent = parentFragment as? BookFragment
        if (parent != null) {
            parent.loadStepFragment(BookStep4Fragment(), addToBackStack = false)
            parent.updateStepperUI(currentStep = 4)
        }
    }

    private fun parseAmount(amount: String?): Double {
        if (amount.isNullOrEmpty()) return 0.0
        return amount.replace("[^0-9.]".toRegex(), "").toDoubleOrNull() ?: 0.0
    }

    /**
     * Retrieves data from the Central Brain (AppViewModel) and populates the UI cards.
     */
    private fun populateReviewData() {
        // 1. Crop Information
        val selectedCrop = appViewModel.bookingCrop.value ?: "N/A"
        binding.tvRevCropName.text = selectedCrop
        
        val rateValue = parseAmount(appViewModel.bookingRate.value).toInt()
        binding.tvRevCropRate.text = getString(R.string.rate_per_acre, rateValue)
        binding.tvRevFarmArea.text = getString(R.string.format_calc_area, appViewModel.bookingFarmArea.value ?: "0")

        // DYNAMICALLY UPDATE THE CROP IMAGE
        val cropIconResId = when (selectedCrop) {
            getString(R.string.crop_rice) -> R.drawable.ic_rice_crop
            getString(R.string.crop_sugarcane) -> R.drawable.ic_sugarcane_crop
            getString(R.string.crop_cotton) -> R.drawable.ic_cotton_crop
            getString(R.string.crop_corn) -> R.drawable.ic_corn_crop
            getString(R.string.crop_groundnut) -> R.drawable.ic_groundnut_crop
            else -> R.drawable.ic_leaf // Fallback
        }
        binding.ivCropGraphic.setImageResource(cropIconResId)

        // 2. Farm Location
        binding.tvRevFarmName.text = appViewModel.bookingFarmName.value.let { if (it.isNullOrEmpty()) "N/A" else it }
        binding.tvRevVillage.text = appViewModel.bookingVillage.value ?: "N/A"
        binding.tvRevPanchayat.text = appViewModel.bookingPanchayat.value ?: "N/A"
        binding.tvRevBlock.text = appViewModel.bookingBlock.value ?: "N/A"
        binding.tvRevDistrict.text = appViewModel.bookingDistrict.value ?: "N/A"
        binding.tvRevState.text = appViewModel.bookingState.value ?: "N/A"

        // 3. Schedule Information
        binding.tvRevDate.text = formatDisplayDate(appViewModel.bookingDate.value ?: "")
        binding.tvRevTimeSlot.text = appViewModel.bookingTimeSlot.value ?: "N/A"

        // Match descriptions based on slot name
        binding.tvRevTimeDesc.text = when (appViewModel.bookingTimeSlot.value) {
            getString(R.string.time_slot_early) -> getString(R.string.time_desc_early)
            getString(R.string.time_slot_morning) -> getString(R.string.time_desc_morning)
            getString(R.string.time_slot_afternoon) -> getString(R.string.time_desc_afternoon)
            else -> "N/A"
        }

        // 4. Cost Summary
        val format = NumberFormat.getNumberInstance(Locale("en", "IN"))
        // All three numbers are the server's quote; the order is created at exactly this total
        val serviceCost = parseAmount(appViewModel.bookingServiceCost.value)
        val gst = appViewModel.bookingTax.value ?: 0.0
        val totalCost = parseAmount(appViewModel.bookingTotalCost.value)

        binding.tvRevServiceCost.text = getString(R.string.format_calc_currency, format.format(serviceCost))
        binding.tvRevBookingFee.text = getString(R.string.format_calc_currency, "0")
        binding.tvRevGst.text = getString(R.string.format_calc_currency, format.format(gst))
        binding.tvRevTotalPayable.text = getString(R.string.format_calc_currency, format.format(totalCost))
    }

    /**
     * Converts a raw date string (dd/MM/yyyy) into a more readable format if possible.
     */
    private fun formatDisplayDate(rawDate: String): String {
        if (rawDate.isEmpty()) return "N/A"
        try {
            val inputFormat = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
            val outputFormat = SimpleDateFormat("dd MMM yyyy (EEEE)", Locale.getDefault())
            val date = inputFormat.parse(rawDate)
            if (date != null) {
                return outputFormat.format(date)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return rawDate
    }

    /**
     * Configures the confirm-details checkbox (checked by default) and ensures the submit button is locked until agreed.
     */
    private fun setupCheckboxes() {
        val checkListener = { _: View ->
            binding.btnConfirmBookingFinal.isEnabled = binding.cbConfirmDetails.isChecked
        }

        binding.cbConfirmDetails.setOnClickListener(checkListener)
    }

    /**
     * Sets up navigation routing for the bottom buttons.
     */
    private fun setupClickActions() {
        binding.btnEditBooking.setOnClickListener {
            // Pop back to Step 2
            val parent = parentFragment as? BookFragment
            if (parent != null) {
                parent.childFragmentManager.popBackStack()
                parent.updateStepperUI(currentStep = 2)
            }
        }

        binding.btnConfirmBookingFinal.setOnClickListener {
            // Spinner in the button (it also ignores taps) until the order is created
            setConfirmLoading(true)
            processBookingWithRealApi()
        }
    }

    private fun processBookingWithRealApi() {
        val user = sessionManager.getUserDetails()
        
        val request = CreateOrderRequest(
            startDate = appViewModel.bookingDateBackend.value ?: "",
            cropTypeId = appViewModel.bookingCropId.value ?: 0,
            landInAcres = appViewModel.bookingFarmArea.value?.toDoubleOrNull() ?: 0.0,
            address = OrderAddress(
                state = appViewModel.bookingStateId.value ?: 0,
                district = appViewModel.bookingDistrictId.value ?: 0,
                block = appViewModel.bookingBlockId.value ?: 0,
                village = appViewModel.bookingVillage.value ?: "",
                address1 = appViewModel.bookingFarmName.value ?: "Farm",
                address2 = null
            )
        )

        bookingViewModel.createOrder(request)
    }

    /**
     * Spinner in the Confirm button while the order is created / the code is verified. After a long wait the text
     * explains it (the server sleeps when idle and the first request can take up to a minute).
     */
    private fun setConfirmLoading(loading: Boolean, confirming: Boolean = false) {
        binding.btnConfirmBookingFinal.showLoading(
            loading,
            getString(if (confirming) R.string.msg_confirming_booking else R.string.msg_creating_booking),
            getString(R.string.btn_confirm_booking),
            slowText = getString(R.string.msg_waking_server)
        )
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}