package com.darhub.darhubfarmer.ui.fragments.profile

import android.os.Bundle
import android.text.InputType
import android.view.LayoutInflater
import android.view.View
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.PopupMenu
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import com.darhub.darhubfarmer.R
import com.darhub.darhubfarmer.data.network.models.BankAccountDetail
import com.darhub.darhubfarmer.data.network.models.UpiDetail
import com.darhub.darhubfarmer.ui.fragments.payments.PaymentHistoryFragment
import com.darhub.darhubfarmer.ui.viewmodels.ProfileViewModel

class BankPaymentDetailsFragment : Fragment(R.layout.fragment_bank_payment_details) {

    private val profileViewModel: ProfileViewModel by viewModels()
    private lateinit var layoutBankAccountsContainer: LinearLayout
    private var upiList: List<UpiDetail> = emptyList()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        layoutBankAccountsContainer = view.findViewById(R.id.layoutBankAccountsContainer)

        setupClickListeners(view)
        setupObservers()
        profileViewModel.loadProfileData("bank")
    }

    private fun setupObservers() {
        profileViewModel.bankProfileData.observe(viewLifecycleOwner) { data ->
            upiList = data.upiDetails
            renderBankAccounts(data.bankAccounts)
        }

        profileViewModel.error.observe(viewLifecycleOwner) { message ->
            if (!message.isNullOrEmpty()) {
                Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show()
            }
        }

        // After set-primary / delete / UPI change: confirm, then reload so the list matches the server
        profileViewModel.actionSuccess.observe(viewLifecycleOwner) { message ->
            if (message != null) {
                profileViewModel.consumeActionSuccess()
                Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show()
                profileViewModel.loadProfileData("bank")
            }
        }
    }

    private fun renderBankAccounts(accounts: List<BankAccountDetail>) {
        layoutBankAccountsContainer.removeAllViews()
        val inflater = LayoutInflater.from(requireContext())

        for (account in accounts) {
            val accountView = inflater.inflate(R.layout.item_bank_account, layoutBankAccountsContainer, false)

            accountView.findViewById<TextView>(R.id.tvBankName).text = account.bankName
            accountView.findViewById<TextView>(R.id.tvAccountHolder).text = account.accHolderName
            accountView.findViewById<TextView>(R.id.tvIfscCode).text = account.ifscCode
            accountView.findViewById<TextView>(R.id.tvAccountNumber).text = account.accNumber

            // The backend stores neither account type nor a per-account UPI ID: don't show empty rows
            accountView.findViewById<View>(R.id.tvAccountTypeLabel).visibility = View.GONE
            accountView.findViewById<View>(R.id.tvAccountType).visibility = View.GONE
            accountView.findViewById<View>(R.id.layoutUpiRow).visibility = View.GONE

            val btnSetAction = accountView.findViewById<View>(R.id.btnSetAction)
            val tvSetActionText = accountView.findViewById<TextView>(R.id.tvSetActionText)

            if (account.isPrimary) {
                accountView.findViewById<View>(R.id.layoutPrimaryBadge).visibility = View.VISIBLE
                tvSetActionText.setText(R.string.action_default_for_payouts)
                btnSetAction.setOnClickListener(null)
            } else {
                accountView.findViewById<View>(R.id.layoutPrimaryBadge).visibility = View.GONE
                tvSetActionText.setText(R.string.action_set_primary)
                btnSetAction.setOnClickListener { profileViewModel.setPrimaryBankAccount(account.id) }
            }

            accountView.findViewById<View>(R.id.btnMoreOptions).setOnClickListener { anchor ->
                PopupMenu(requireContext(), anchor).apply {
                    menu.add(0, 1, 0, R.string.action_edit)
                    menu.add(0, 2, 1, R.string.action_delete)
                    setOnMenuItemClickListener { item ->
                        when (item.itemId) {
                            1 -> openEditor(account)
                            2 -> confirmDeleteAccount(account)
                        }
                        true
                    }
                    show()
                }
            }

            layoutBankAccountsContainer.addView(accountView)
        }
    }

    private fun openEditor(account: BankAccountDetail?) {
        parentFragmentManager.beginTransaction()
            .replace(R.id.fragmentContainer, AddBankAccountFragment.newInstance(account))
            .addToBackStack(null)
            .commit()
    }

    private fun confirmDeleteAccount(account: BankAccountDetail) {
        AlertDialog.Builder(requireContext())
            .setTitle(R.string.action_delete)
            .setMessage("Delete ${account.bankName} account ${account.accNumber}?")
            .setPositiveButton(R.string.action_delete) { _, _ -> profileViewModel.deleteBankAccount(account.id) }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    // --- UPI IDs: a list dialog (tap one to edit/delete) with an "Add UPI ID" entry ---

    private fun showUpiDialog() {
        val labels = upiList.map { it.upiId } + "+ Add UPI ID"
        AlertDialog.Builder(requireContext())
            .setTitle(R.string.label_upi)
            .setItems(labels.toTypedArray()) { _, which ->
                if (which == upiList.size) showUpiInput(null) else showUpiActions(upiList[which])
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun showUpiActions(upi: UpiDetail) {
        AlertDialog.Builder(requireContext())
            .setTitle(upi.upiId)
            .setItems(arrayOf(getString(R.string.action_edit), getString(R.string.action_delete))) { _, which ->
                if (which == 0) showUpiInput(upi) else profileViewModel.deleteUpi(upi.id)
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun showUpiInput(existing: UpiDetail?) {
        val input = EditText(requireContext()).apply {
            hint = "name@bank"
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS
            setText(existing?.upiId.orEmpty())
            setPadding(48, 32, 48, 32)
        }
        AlertDialog.Builder(requireContext())
            .setTitle(if (existing == null) "Add UPI ID" else "Edit UPI ID")
            .setView(input)
            .setPositiveButton("Save") { _, _ ->
                val value = input.text.toString().trim()
                if (value.isEmpty()) return@setPositiveButton
                if (existing == null) profileViewModel.addUpi(value) else profileViewModel.updateUpi(existing.id, value)
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun setupClickListeners(view: View) {
        view.findViewById<ImageView>(R.id.btnBack).setOnClickListener {
            parentFragmentManager.popBackStack()
        }

        view.findViewById<View>(R.id.btnAddNewBank).setOnClickListener { openEditor(null) }

        view.findViewById<View>(R.id.btnTransactionHistory).setOnClickListener {
            parentFragmentManager.beginTransaction()
                .replace(R.id.fragmentContainer, PaymentHistoryFragment())
                .addToBackStack(null)
                .commit()
        }

        view.findViewById<View>(R.id.menuUpi).setOnClickListener { showUpiDialog() }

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
}
