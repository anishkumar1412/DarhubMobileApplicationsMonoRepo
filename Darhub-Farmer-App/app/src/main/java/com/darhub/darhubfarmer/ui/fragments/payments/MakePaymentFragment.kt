package com.darhub.darhubfarmer.ui.fragments.payments

import android.graphics.Color
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.*
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import com.darhub.darhubfarmer.R
import com.darhub.darhubfarmer.data.repository.MainRepository
import com.darhub.darhubfarmer.ui.viewmodels.AppViewModel
import com.darhub.darhubfarmer.ui.viewmodels.AppViewModel.PaymentMode
import com.google.android.material.button.MaterialButton

class MakePaymentFragment : Fragment(R.layout.fragment_make_payment) {

    private lateinit var appViewModel: AppViewModel
    private var transactionId: String = ""

    // Header Views (FIXED: Added missing views)
    private lateinit var ivServiceThumb: ImageView
    private lateinit var tvServiceName: TextView
    private lateinit var tvBookingId: TextView
    private lateinit var tvDate: TextView
    private lateinit var tvLocation: TextView
    private lateinit var tvHeaderTotalPayable: TextView

    // Interactive Breakup
    private lateinit var rgPaymentMode: RadioGroup
    private lateinit var layoutCustomSplit: LinearLayout
    private lateinit var etCustomOnlineAmount: EditText
    private lateinit var tvCashRemainingAlert: TextView

    // Online Section
    private lateinit var layoutOnlineSection: LinearLayout
    private lateinit var btnSelectUPI: LinearLayout
    private lateinit var radioUPI: ImageView
    private lateinit var btnSelectCard: LinearLayout
    private lateinit var radioCard: ImageView
    private lateinit var btnSelectNetBank: LinearLayout
    private lateinit var radioNetBank: ImageView
    private lateinit var tvSecurePayNotice: TextView
    private lateinit var btnPayOnline: MaterialButton

    // Cash Section
    private lateinit var layoutCashSection: LinearLayout
    private lateinit var tvCashInstructionDesc: TextView
    private lateinit var pin1: EditText
    private lateinit var pin2: EditText
    private lateinit var pin3: EditText
    private lateinit var pin4: EditText
    private lateinit var pin5: EditText
    private lateinit var pin6: EditText
    private lateinit var btnConfirmCashPayment: MaterialButton

    private var selectedMethod = "UPI"

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        appViewModel = ViewModelProvider(requireActivity())[AppViewModel::class.java]
        transactionId = arguments?.getString("TRANSACTION_ID") ?: "BK250522001"

        initViews(view)
        setupClickListeners()
        setupMethodSelection()
        setupRadioGroup()
        setupAmountInputListener()
        setupPinInputs()

        loadHeaderData()

        appViewModel.resetPaymentMode()
        observeViewModel()
    }

    private fun initViews(view: View) {
        // FIXED: Bound the new header views
        ivServiceThumb = view.findViewById(R.id.ivServiceThumb)
        tvServiceName = view.findViewById(R.id.tvServiceName)
        tvBookingId = view.findViewById(R.id.tvBookingId)
        tvDate = view.findViewById(R.id.tvDate)
        tvLocation = view.findViewById(R.id.tvLocation)
        tvHeaderTotalPayable = view.findViewById(R.id.tvHeaderTotalPayable)

        rgPaymentMode = view.findViewById(R.id.rgPaymentMode)
        layoutCustomSplit = view.findViewById(R.id.layoutCustomSplit)
        etCustomOnlineAmount = view.findViewById(R.id.etCustomOnlineAmount)
        tvCashRemainingAlert = view.findViewById(R.id.tvCashRemainingAlert)

        layoutOnlineSection = view.findViewById(R.id.layoutOnlineSection)
        btnSelectUPI = view.findViewById(R.id.btnSelectUPI)
        radioUPI = view.findViewById(R.id.radioUPI)
        btnSelectCard = view.findViewById(R.id.btnSelectCard)
        radioCard = view.findViewById(R.id.radioCard)
        btnSelectNetBank = view.findViewById(R.id.btnSelectNetBank)
        radioNetBank = view.findViewById(R.id.radioNetBank)
        tvSecurePayNotice = view.findViewById(R.id.tvSecurePayNotice)
        btnPayOnline = view.findViewById(R.id.btnPayOnline)

        layoutCashSection = view.findViewById(R.id.layoutCashSection)
        tvCashInstructionDesc = view.findViewById(R.id.tvCashInstructionDesc)
        pin1 = view.findViewById(R.id.pin1)
        pin2 = view.findViewById(R.id.pin2)
        pin3 = view.findViewById(R.id.pin3)
        pin4 = view.findViewById(R.id.pin4)
        pin5 = view.findViewById(R.id.pin5)
        pin6 = view.findViewById(R.id.pin6)
        btnConfirmCashPayment = view.findViewById(R.id.btnConfirmCashPayment)
    }

    private fun setupClickListeners() {
        requireView().findViewById<View>(R.id.btnBack)?.setOnClickListener { parentFragmentManager.popBackStack() }

        btnPayOnline.setOnClickListener {
            navigateToProcessing()
        }

        btnConfirmCashPayment.setOnClickListener {
            val pinCode = "${pin1.text}${pin2.text}${pin3.text}${pin4.text}${pin5.text}${pin6.text}"
            Toast.makeText(requireContext(), "Payment Verified Successfully!", Toast.LENGTH_SHORT).show()

            val successFragment = CashPaymentSuccessFragment()
            val bundle = Bundle()
            bundle.putString("TRANSACTION_ID", transactionId)
            bundle.putString("CONFIRMED_PIN", pinCode)
            successFragment.arguments = bundle

            requireActivity().supportFragmentManager.beginTransaction()
                .replace(R.id.fragmentContainer, successFragment)
                .commit()
        }
    }

    private fun navigateToProcessing() {
        val processingFragment = ProcessingPaymentFragment()
        val bundle = Bundle()
        bundle.putString("TRANSACTION_ID", transactionId)
        processingFragment.arguments = bundle

        requireActivity().supportFragmentManager.beginTransaction()
            .replace(R.id.fragmentContainer, processingFragment)
            .addToBackStack(null)
            .commit()
    }

    private fun loadHeaderData() {
        // FIXED: Now pulling all data from Central Brain
        val transaction = MainRepository.getTransactionById(transactionId)

        tvServiceName.text = transaction?.title ?: "Service Name"
        tvBookingId.text = "Booking ID: $transactionId"
        tvDate.text = transaction?.date ?: "Date unavailable"

        // Using mock string for location as it's standard for this flow right now
        tvLocation.text = getString(R.string.mock_field_area)

        transaction?.imageRes?.let { ivServiceThumb.setImageResource(it) }
    }

    private fun setupRadioGroup() {
        rgPaymentMode.setOnCheckedChangeListener { _, checkedId ->
            val total = appViewModel.pendingTotalPayable.value ?: 0
            when (checkedId) {
                R.id.rbFullOnline -> {
                    layoutCustomSplit.visibility = View.GONE
                    appViewModel.paymentMode.value = PaymentMode.FULL_ONLINE
                    appViewModel.updateSplitAmounts(total) // FIXED: Uses safe update method
                }
                R.id.rbFullCash -> {
                    layoutCustomSplit.visibility = View.GONE
                    appViewModel.paymentMode.value = PaymentMode.FULL_CASH
                    appViewModel.updateSplitAmounts(0) // FIXED: Uses safe update method
                }
                R.id.rbSplit -> {
                    layoutCustomSplit.visibility = View.VISIBLE
                    appViewModel.paymentMode.value = PaymentMode.SPLIT
                    etCustomOnlineAmount.setText("")
                    appViewModel.updateSplitAmounts(0) // FIXED: Uses safe update method
                }
            }
        }
    }

    private fun setupAmountInputListener() {
        etCustomOnlineAmount.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                if (appViewModel.paymentMode.value == PaymentMode.SPLIT) {
                    val input = s.toString().toIntOrNull() ?: 0
                    val total = appViewModel.pendingTotalPayable.value ?: 0

                    // FIXED: Now properly calls the updateSplitAmounts function in ViewModel
                    if (input > total) {
                        etCustomOnlineAmount.error = getString(R.string.msg_invalid_amount)
                        appViewModel.updateSplitAmounts(total)
                    } else {
                        appViewModel.updateSplitAmounts(input)
                    }
                }
            }
        })
    }

    private fun observeViewModel() {
        appViewModel.pendingTotalPayable.observe(viewLifecycleOwner) { total ->
            tvHeaderTotalPayable.text = getString(R.string.dynamic_rupee_format, total)
        }

        appViewModel.customOnlineAmount.observe(viewLifecycleOwner) { onlineAmt ->
            val cashAmt = appViewModel.calculatedCashAmount.value ?: 0
            val formattedOnline = getString(R.string.dynamic_rupee_format, onlineAmt)
            val formattedCash = getString(R.string.dynamic_rupee_format, cashAmt)

            if (appViewModel.paymentMode.value == PaymentMode.SPLIT) {
                tvCashRemainingAlert.text = getString(R.string.msg_cash_remaining_alert, formattedCash)
            }

            when (appViewModel.paymentMode.value) {
                PaymentMode.FULL_ONLINE -> {
                    layoutOnlineSection.visibility = View.VISIBLE
                    layoutCashSection.visibility = View.GONE
                }
                PaymentMode.FULL_CASH -> {
                    layoutOnlineSection.visibility = View.GONE
                    layoutCashSection.visibility = View.VISIBLE
                }
                PaymentMode.SPLIT -> {
                    layoutOnlineSection.visibility = if (onlineAmt > 0) View.VISIBLE else View.GONE
                    layoutCashSection.visibility = if (cashAmt > 0) View.VISIBLE else View.GONE
                }
                else -> {}
            }

            tvSecurePayNotice.text = getString(R.string.msg_paying_online_secure, formattedOnline)
            btnPayOnline.text = getString(R.string.action_pay_online_btn, formattedOnline)

            // Safe fallback if tvCashInstructionDesc doesn't exist in early XML version
            if (::tvCashInstructionDesc.isInitialized) {
                tvCashInstructionDesc.text = getString(R.string.desc_cash_payment_pilot, formattedCash)
            }

            btnPayOnline.isEnabled = onlineAmt > 0
        }

        // FIXED: Added an observer for calculatedCashAmount so UI reacts instantly to math
        appViewModel.calculatedCashAmount.observe(viewLifecycleOwner) { cashAmt ->
            val formattedCash = getString(R.string.dynamic_rupee_format, cashAmt)
            if (appViewModel.paymentMode.value == PaymentMode.SPLIT) {
                tvCashRemainingAlert.text = getString(R.string.msg_cash_remaining_alert, formattedCash)
            }
            if (::tvCashInstructionDesc.isInitialized) {
                tvCashInstructionDesc.text = getString(R.string.desc_cash_payment_pilot, formattedCash)
            }
        }
    }

    private fun setupMethodSelection() {
        val defaultBg = ContextCompat.getDrawable(requireContext(), R.drawable.bg_dialog_rounded)
        val selectedBg = ContextCompat.getDrawable(requireContext(), R.drawable.bg_dialog_rounded)
        selectedBg?.setTint(Color.parseColor("#F8FDF9"))
        val defaultRadio = R.drawable.bg_circle_gray
        val selectedRadio = R.drawable.ic_check_circle_green

        fun updateUI(selection: String) {
            selectedMethod = selection
            btnSelectUPI.background = defaultBg; radioUPI.setImageResource(defaultRadio); radioUPI.clearColorFilter()
            btnSelectCard.background = defaultBg; radioCard.setImageResource(defaultRadio); radioCard.clearColorFilter()
            btnSelectNetBank.background = defaultBg; radioNetBank.setImageResource(defaultRadio); radioNetBank.clearColorFilter()

            when (selection) {
                "UPI" -> { btnSelectUPI.background = selectedBg; radioUPI.setImageResource(selectedRadio); radioUPI.setColorFilter(Color.parseColor("#4CAF50")) }
                "Card" -> { btnSelectCard.background = selectedBg; radioCard.setImageResource(selectedRadio); radioCard.setColorFilter(Color.parseColor("#4CAF50")) }
                "NetBank" -> { btnSelectNetBank.background = selectedBg; radioNetBank.setImageResource(selectedRadio); radioNetBank.setColorFilter(Color.parseColor("#4CAF50")) }
            }
        }
        btnSelectUPI.setOnClickListener { updateUI("UPI") }
        btnSelectCard.setOnClickListener { updateUI("Card") }
        btnSelectNetBank.setOnClickListener { updateUI("NetBank") }
    }

    private fun setupPinInputs() {
        val pins = arrayOf(pin1, pin2, pin3, pin4, pin5, pin6)
        for (i in pins.indices) {
            pins[i].addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
                override fun afterTextChanged(s: Editable?) {
                    if (s != null && s.length == 1 && i < pins.size - 1) pins[i + 1].requestFocus()
                    else if (s != null && s.isEmpty() && i > 0) pins[i - 1].requestFocus()

                    val isComplete = pin1.text.isNotEmpty() && pin2.text.isNotEmpty() && pin3.text.isNotEmpty() && pin4.text.isNotEmpty() && pin5.text.isNotEmpty() && pin6.text.isNotEmpty()
                    btnConfirmCashPayment.isEnabled = isComplete
                    btnConfirmCashPayment.backgroundTintList = android.content.res.ColorStateList.valueOf(Color.parseColor(if (isComplete) "#FF9800" else "#D7CCC8"))
                }
            })
        }
    }
}