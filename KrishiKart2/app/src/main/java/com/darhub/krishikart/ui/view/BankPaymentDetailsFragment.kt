package com.darhub.krishikart.ui.view

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.ViewModelProvider
import androidx.navigation.fragment.findNavController
import com.darhub.krishikart.R
import com.darhub.krishikart.data.network.models.BankAccount
import com.darhub.krishikart.ui.viewmodel.AppViewModel
import com.darhub.krishikart.ui.viewmodel.ProfileViewModel

class BankPaymentDetailsFragment : Fragment(R.layout.fragment_bank_payment_details) {

    private lateinit var appViewModel: AppViewModel
    private val profileViewModel: ProfileViewModel by viewModels()
    private lateinit var layoutBankAccountsContainer: LinearLayout

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        appViewModel = ViewModelProvider(requireActivity())[AppViewModel::class.java]
        layoutBankAccountsContainer = view.findViewById(R.id.layoutBankAccountsContainer)

        setupClickListeners(view)
        setupObservers()
        loadBankData()
    }

    private fun loadBankData() {
        val token = "YOUR_JWT_TOKEN"
        profileViewModel.loadProfileData(token, "bank")
    }

    private fun setupObservers() {
        profileViewModel.bankProfileData.observe(viewLifecycleOwner) { data ->
            renderBackendBankAccounts(data.bankAccounts)
        }

        appViewModel.bankAccounts.observe(viewLifecycleOwner) { accounts ->
            if (profileViewModel.bankProfileData.value == null) {
                renderBankAccounts(accounts)
            }
        }
    }

    private fun renderBackendBankAccounts(accounts: List<BankAccount>) {
        layoutBankAccountsContainer.removeAllViews()
        val inflater = LayoutInflater.from(requireContext())

        for (account in accounts) {
            val accountView = inflater.inflate(R.layout.item_bank_account, layoutBankAccountsContainer, false)

            accountView.findViewById<TextView>(R.id.tvBankName).text = account.bankName
            accountView.findViewById<TextView>(R.id.tvAccountHolder).text = account.accHolderName
            accountView.findViewById<TextView>(R.id.tvIfscCode).text = account.ifscCode
            accountView.findViewById<TextView>(R.id.tvAccountNumber).text = account.accNumber

            if (account.isPrimary) {
                accountView.findViewById<View>(R.id.layoutPrimaryBadge).visibility = View.VISIBLE
            }

            layoutBankAccountsContainer.addView(accountView)
        }
    }

    private fun setupClickListeners(view: View) {
        view.findViewById<ImageView>(R.id.btnBack).setOnClickListener {
            findNavController().popBackStack()
        }

        view.findViewById<View>(R.id.btnAddNewBank).setOnClickListener {
            val action = BankPaymentDetailsFragmentDirections.actionBankPaymentDetailsFragmentToAddBankAccountFragment(null)
            findNavController().navigate(action)
        }

        view.findViewById<View>(R.id.btnTransactionHistory).setOnClickListener {
            Toast.makeText(requireContext(), "Transaction History", Toast.LENGTH_SHORT).show()
        }

        view.findViewById<View>(R.id.menuUpi).setOnClickListener {
            Toast.makeText(requireContext(), "UPI Management", Toast.LENGTH_SHORT).show()
        }
        
        view.findViewById<View>(R.id.menuDebitCard).setOnClickListener {
            Toast.makeText(requireContext(), "Debit Card Management", Toast.LENGTH_SHORT).show()
        }

        view.findViewById<View>(R.id.menuNetBanking).setOnClickListener {
            Toast.makeText(requireContext(), "Net Banking Management", Toast.LENGTH_SHORT).show()
        }

        view.findViewById<View>(R.id.btnContactSupport).setOnClickListener {
            Toast.makeText(requireContext(), "Opening Support...", Toast.LENGTH_SHORT).show()
        }
    }

    private fun renderBankAccounts(accounts: List<AppViewModel.BankAccount>) {
        layoutBankAccountsContainer.removeAllViews()
        val inflater = LayoutInflater.from(requireContext())

        if (accounts.isEmpty()) {
            return
        }

        for (account in accounts) {
            val accountView = inflater.inflate(R.layout.item_bank_account, layoutBankAccountsContainer, false)

            accountView.findViewById<TextView>(R.id.tvBankName).text = account.bankName
            accountView.findViewById<TextView>(R.id.tvAccountHolder).text = account.accountHolder
            accountView.findViewById<TextView>(R.id.tvIfscCode).text = account.ifscCode
            accountView.findViewById<TextView>(R.id.tvAccountType).text = account.accountType
            accountView.findViewById<TextView>(R.id.tvUpiId).text = account.upiId.ifEmpty { "Not set" }

            val fullNum = account.accountNumber
            val masked = if (fullNum.length > 4) {
                "XXXX XXXX XXXX " + fullNum.substring(fullNum.length - 4)
            } else {
                fullNum
            }
            accountView.findViewById<TextView>(R.id.tvAccountNumber).text = masked

            val layoutPrimaryBadge = accountView.findViewById<View>(R.id.layoutPrimaryBadge)
            val btnSetAction = accountView.findViewById<View>(R.id.btnSetAction)
            val tvSetActionText = accountView.findViewById<TextView>(R.id.tvSetActionText)

            if (account.isPrimary) {
                layoutPrimaryBadge.visibility = View.VISIBLE
                btnSetAction.setBackgroundResource(R.drawable.bg_badge)
                btnSetAction.backgroundTintList = requireContext().getColorStateList(R.color.bg_light_green)
                tvSetActionText.text = "Default for Payouts"
                tvSetActionText.setTextColor(requireContext().getColor(R.color.brand_green))
                btnSetAction.setOnClickListener(null)
            } else {
                layoutPrimaryBadge.visibility = View.GONE
                btnSetAction.setBackgroundResource(R.drawable.bg_searched_outlined)
                btnSetAction.backgroundTintList = null
                tvSetActionText.text = "Set Primary"
                tvSetActionText.setTextColor(requireContext().getColor(R.color.text_secondary))
                
                btnSetAction.setOnClickListener {
                    appViewModel.setPrimaryBankAccount(account.id)
                    Toast.makeText(requireContext(), "Primary account updated", Toast.LENGTH_SHORT).show()
                }
            }

            accountView.findViewById<View>(R.id.btnMoreOptions).setOnClickListener {
                val action = BankPaymentDetailsFragmentDirections.actionBankPaymentDetailsFragmentToAddBankAccountFragment(account.id)
                findNavController().navigate(action)
            }

            layoutBankAccountsContainer.addView(accountView)
        }
    }
}
