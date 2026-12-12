package com.darhub.darhubfarmer.ui.fragments.profile

import android.os.Bundle
import android.text.InputType
import android.view.View
import android.widget.ArrayAdapter
import android.widget.AutoCompleteTextView
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import com.darhub.darhubfarmer.R
import com.darhub.darhubfarmer.data.network.models.BankAccountDetail
import com.darhub.darhubfarmer.data.network.models.BankAccountRequest
import com.darhub.darhubfarmer.ui.viewmodels.ProfileViewModel
import com.google.android.material.button.MaterialButton

/**
 * Adds a bank account (POST api/farmer/bank-accounts, optionally followed by a UPI ID),
 * or edits an existing one (PATCH api/farmer/bank-accounts/{id}).
 *
 * The backend never returns a full account number, so in edit mode the number is shown masked
 * and cannot be changed; to use a different number, add a new account.
 */
class AddBankAccountFragment : Fragment(R.layout.fragment_add_bank_account) {

    companion object {
        private const val ARG_ID = "id"
        private const val ARG_BANK_NAME = "bank_name"
        private const val ARG_HOLDER = "holder"
        private const val ARG_ACC_NUMBER = "acc_number"
        private const val ARG_IFSC = "ifsc"

        private val IFSC_REGEX = Regex("^[A-Z]{4}0[A-Z0-9]{6}$")
        private val ACCOUNT_REGEX = Regex("^\\d{9,18}$")

        /** No argument: add a new account. With an account: edit it. */
        fun newInstance(account: BankAccountDetail? = null): AddBankAccountFragment {
            val fragment = AddBankAccountFragment()
            if (account != null) {
                fragment.arguments = Bundle().apply {
                    putInt(ARG_ID, account.id)
                    putString(ARG_BANK_NAME, account.bankName)
                    putString(ARG_HOLDER, account.accHolderName)
                    putString(ARG_ACC_NUMBER, account.accNumber)
                    putString(ARG_IFSC, account.ifscCode)
                }
            }
            return fragment
        }
    }

    private val profileViewModel: ProfileViewModel by viewModels()

    private lateinit var dropdownBank: AutoCompleteTextView
    private lateinit var etAccountHolder: EditText
    private lateinit var etAccountNumber: EditText
    private lateinit var etConfirmAccountNumber: EditText
    private lateinit var etIfscCode: EditText
    private lateinit var etUpiId: EditText
    private lateinit var btnSave: MaterialButton

    private var editingId = 0
    private var originalBankName = ""
    private var originalHolder = ""
    private var originalIfsc = ""

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        dropdownBank = view.findViewById(R.id.dropdownBank)
        etAccountHolder = view.findViewById(R.id.etAccountHolder)
        etAccountNumber = view.findViewById(R.id.etAccountNumber)
        etConfirmAccountNumber = view.findViewById(R.id.etConfirmAccountNumber)
        etIfscCode = view.findViewById(R.id.etIfscCode)
        etUpiId = view.findViewById(R.id.etUpiId)
        btnSave = view.findViewById(R.id.btnSaveBank)

        // Not backed by any API: don't show a button that pretends to search
        view.findViewById<View>(R.id.btnFindIfsc).visibility = View.GONE

        val banks = arrayOf(
            "State Bank of India", "HDFC Bank", "ICICI Bank", "Bank of Baroda", "Axis Bank",
            "Punjab National Bank", "Canara Bank", "Union Bank of India", "Bank of India",
            "Kotak Mahindra Bank", "Indian Bank", "Central Bank of India"
        )
        dropdownBank.setAdapter(ArrayAdapter(requireContext(), android.R.layout.simple_dropdown_item_1line, banks))
        dropdownBank.inputType = InputType.TYPE_CLASS_TEXT // other banks can be typed in

        view.findViewById<ImageView>(R.id.btnBack).setOnClickListener {
            parentFragmentManager.popBackStack()
        }
        btnSave.setOnClickListener { save() }

        arguments?.takeIf { it.containsKey(ARG_ID) }?.let { prefill(view, it) }
        setupObservers()
    }

    private fun prefill(view: View, args: Bundle) {
        editingId = args.getInt(ARG_ID)
        originalBankName = args.getString(ARG_BANK_NAME).orEmpty()
        originalHolder = args.getString(ARG_HOLDER).orEmpty()
        originalIfsc = args.getString(ARG_IFSC).orEmpty()

        view.findViewById<TextView>(R.id.tvTitle).text = "Edit Bank Account"
        btnSave.text = "Update Bank Account"

        dropdownBank.setText(originalBankName, false)
        etAccountHolder.setText(originalHolder)
        etIfscCode.setText(originalIfsc)

        etAccountNumber.setText(args.getString(ARG_ACC_NUMBER).orEmpty())
        etAccountNumber.isEnabled = false
        view.findViewById<View>(R.id.layoutConfirmAccount).visibility = View.GONE
        // UPI IDs are managed from the Bank & Payment screen
        view.findViewById<View>(R.id.layoutUpiSection).visibility = View.GONE
    }

    private fun setupObservers() {
        profileViewModel.isLoading.observe(viewLifecycleOwner) { loading ->
            btnSave.isEnabled = !loading
        }
        profileViewModel.error.observe(viewLifecycleOwner) { message ->
            if (!message.isNullOrEmpty()) {
                Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show()
            }
        }
        profileViewModel.actionSuccess.observe(viewLifecycleOwner) { message ->
            if (message != null) {
                profileViewModel.consumeActionSuccess()
                Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show()
                parentFragmentManager.popBackStack()
            }
        }
    }

    private fun save() {
        val bankName = dropdownBank.text.toString().trim()
        val holder = etAccountHolder.text.toString().trim()
        val ifsc = etIfscCode.text.toString().trim().uppercase()

        if (bankName.isEmpty()) { dropdownBank.error = "Select or enter the bank"; return }
        if (holder.isEmpty()) { etAccountHolder.error = "Enter the account holder name"; return }
        if (!IFSC_REGEX.matches(ifsc)) { etIfscCode.error = "Enter a valid IFSC (e.g. SBIN0001234)"; return }

        if (editingId != 0) {
            val request = BankAccountRequest(
                bankName = bankName.takeIf { it != originalBankName },
                accHolderName = holder.takeIf { it != originalHolder },
                ifscCode = ifsc.takeIf { it != originalIfsc }
            )
            if (request.bankName == null && request.accHolderName == null && request.ifscCode == null) {
                Toast.makeText(requireContext(), "No changes to save", Toast.LENGTH_SHORT).show()
                parentFragmentManager.popBackStack()
                return
            }
            profileViewModel.updateBankAccount(editingId, request)
            return
        }

        val accNumber = etAccountNumber.text.toString().replace(" ", "")
        if (!ACCOUNT_REGEX.matches(accNumber)) { etAccountNumber.error = "Account number must be 9 to 18 digits"; return }
        if (accNumber != etConfirmAccountNumber.text.toString().replace(" ", "")) {
            etConfirmAccountNumber.error = "Account numbers do not match"
            return
        }

        profileViewModel.addBankAccount(
            BankAccountRequest(
                bankName = bankName,
                accHolderName = holder,
                accNumber = accNumber,
                ifscCode = ifsc
            ),
            upiId = etUpiId.text.toString().trim().takeIf { it.isNotEmpty() }
        )
    }
}
