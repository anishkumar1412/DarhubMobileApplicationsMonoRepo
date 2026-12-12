package com.darhub.darhubpilot.ui.fragments

import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import com.darhub.darhubpilot.R
import com.darhub.darhubpilot.ui.viewmodel.AppViewModel

class BankSuccessFragment : Fragment(R.layout.fragment_bank_success) {

    companion object {
        private const val ARG_ACCOUNT_ID = "account_id"
        fun newInstance(accountId: String): BankSuccessFragment {
            val fragment = BankSuccessFragment()
            val args = Bundle()
            args.putString(ARG_ACCOUNT_ID, accountId)
            fragment.arguments = args
            return fragment
        }
    }

    private lateinit var appViewModel: AppViewModel
    private var accountId: String? = null

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        accountId = arguments?.getString(ARG_ACCOUNT_ID)
        appViewModel = ViewModelProvider(requireActivity())[AppViewModel::class.java]

        // Edge-to-edge fix
        val header = view.findViewById<View>(R.id.layoutHeaderBankSuccess)
        ViewCompat.setOnApplyWindowInsetsListener(header) { v, insets ->
            val statusBars = insets.getInsets(WindowInsetsCompat.Type.statusBars())
            v.updatePadding(top = statusBars.top)
            insets
        }

        setupDetails(view)
        setupClickListeners(view)
    }

    private fun setupDetails(view: View) {
        val account = appViewModel.bankAccounts.value?.find { it.id == accountId } ?: return

        view.findViewById<TextView>(R.id.tvSuccessBankName).text = account.bankName
        view.findViewById<TextView>(R.id.tvSuccessAccountHolder).text = account.accountHolder
        view.findViewById<TextView>(R.id.tvSuccessAccountType).text = account.accountType
        view.findViewById<TextView>(R.id.tvSuccessIfscCode).text = account.ifscCode
        view.findViewById<TextView>(R.id.tvSuccessBranchName).text = account.branchName.ifEmpty { "N/A" }
        view.findViewById<TextView>(R.id.tvSuccessUpiId).text = account.upiId.ifEmpty { "Not set" }
        
        val tvIsPrimary = view.findViewById<TextView>(R.id.tvSuccessIsPrimary)
        if (account.isPrimary) {
            tvIsPrimary.text = getString(R.string.value_yes)
            tvIsPrimary.setTextColor(requireContext().getColor(R.color.brand_green))
            view.findViewById<View>(R.id.layoutPrimaryBadge).visibility = View.VISIBLE
        } else {
            tvIsPrimary.text = getString(R.string.value_no)
            tvIsPrimary.setTextColor(requireContext().getColor(R.color.text_secondary))
            view.findViewById<View>(R.id.layoutPrimaryBadge).visibility = View.GONE
        }

        // Mask account number
        val fullNum = account.accountNumber
        val masked = if (fullNum.length > 4) {
            "XXXX XXXX XXXX " + fullNum.substring(fullNum.length - 4)
        } else {
            fullNum
        }
        view.findViewById<TextView>(R.id.tvSuccessAccountNumber).text = masked
        view.findViewById<TextView>(R.id.tvSuccessFullAccountNumber).text = masked
    }

    private fun setupClickListeners(view: View) {
        view.findViewById<ImageView>(R.id.btnBack).setOnClickListener {
            parentFragmentManager.popBackStack()
        }

        view.findViewById<View>(R.id.btnGoToBankDetails).setOnClickListener {
            // Pop back to the bank details list
            parentFragmentManager.popBackStack("bank_details", 0)
        }

        view.findViewById<View>(R.id.btnBackToProfile).setOnClickListener {
            // Pop everything until profile
            parentFragmentManager.popBackStack(null, androidx.fragment.app.FragmentManager.POP_BACK_STACK_INCLUSIVE)
        }
    }
}
