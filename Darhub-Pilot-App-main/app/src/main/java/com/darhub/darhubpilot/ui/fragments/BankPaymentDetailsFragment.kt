package com.darhub.darhubpilot.ui.fragments

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import com.darhub.darhubpilot.R
import com.darhub.darhubpilot.ui.viewmodel.AppViewModel

class BankPaymentDetailsFragment : Fragment(R.layout.fragment_bank_payment_details) {

    private lateinit var appViewModel: AppViewModel
    private lateinit var layoutBankAccountsContainer: LinearLayout

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        appViewModel = ViewModelProvider(requireActivity())[AppViewModel::class.java]
        layoutBankAccountsContainer = view.findViewById(R.id.layoutBankAccountsContainer)

        // Edge-to-edge fix
        val header = view.findViewById<View>(R.id.layoutHeaderBankPayment)
        ViewCompat.setOnApplyWindowInsetsListener(header) { v, insets ->
            val statusBars = insets.getInsets(WindowInsetsCompat.Type.statusBars())
            v.updatePadding(top = statusBars.top)
            insets
        }

        setupClickListeners(view)
        setupObservers()
    }

    private fun setupObservers() {
        appViewModel.bankAccounts.observe(viewLifecycleOwner) { accounts ->
            renderBankAccounts(accounts)
        }
    }

    private fun setupClickListeners(view: View) {
        view.findViewById<ImageView>(R.id.btnBack).setOnClickListener {
            parentFragmentManager.popBackStack()
        }

        view.findViewById<View>(R.id.btnAddNewBank).setOnClickListener {
            (requireActivity() as? com.darhub.darhubpilot.ui.home.MainActivity)?.replaceFragment(
                AddBankAccountFragment.newInstance()
            )
        }

        view.findViewById<View>(R.id.btnTransactionHistory).setOnClickListener {
            // TODO: Navigate to PaymentHistoryFragment
            Toast.makeText(requireContext(), "Transaction History coming soon", Toast.LENGTH_SHORT).show()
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

            // Mask account number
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
                btnSetAction.setBackgroundResource(R.drawable.bg_dialog_rounded)
                btnSetAction.backgroundTintList = requireContext().getColorStateList(R.color.bg_payment_green)
                tvSetActionText.setText(R.string.action_default_for_payouts)
                tvSetActionText.setTextColor(requireContext().getColor(R.color.brand_green))
                btnSetAction.setOnClickListener(null)
            } else {
                layoutPrimaryBadge.visibility = View.GONE
                btnSetAction.setBackgroundResource(R.drawable.bg_searched_outlined)
                btnSetAction.backgroundTintList = null
                tvSetActionText.setText(R.string.action_set_primary)
                tvSetActionText.setTextColor(requireContext().getColor(R.color.text_secondary))
                
                btnSetAction.setOnClickListener {
                    appViewModel.setPrimaryBankAccount(account.id)
                    Toast.makeText(requireContext(), "Primary account updated", Toast.LENGTH_SHORT).show()
                }
            }

            accountView.findViewById<View>(R.id.btnMoreOptions).setOnClickListener {
                (requireActivity() as? com.darhub.darhubpilot.ui.home.MainActivity)?.replaceFragment(
                    AddBankAccountFragment.newInstance(account.id)
                )
            }

            layoutBankAccountsContainer.addView(accountView)
        }
    }
}
