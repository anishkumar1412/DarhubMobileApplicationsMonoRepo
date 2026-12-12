package com.darhub.darhubpilot.ui.fragments

import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import android.widget.AutoCompleteTextView
import android.widget.EditText
import android.widget.ImageView
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import com.darhub.darhubpilot.R
import com.darhub.darhubpilot.ui.viewmodel.AppViewModel
import com.google.android.material.button.MaterialButton

class AddBankAccountFragment : Fragment(R.layout.fragment_add_bank_account) {

    companion object {
        private const val ARG_ACCOUNT_ID = "account_id"
        fun newInstance(accountId: String? = null): AddBankAccountFragment {
            val fragment = AddBankAccountFragment()
            val args = Bundle()
            args.putString(ARG_ACCOUNT_ID, accountId)
            fragment.arguments = args
            return fragment
        }
    }

    private lateinit var appViewModel: AppViewModel
    private var editingAccountId: String? = null
    private lateinit var dropdownBank: AutoCompleteTextView
    private lateinit var etAccountHolder: EditText
    private lateinit var etAccountNumber: EditText
    private lateinit var etConfirmAccountNumber: EditText
    private lateinit var etIfscCode: EditText
    private lateinit var rgAccountType: RadioGroup
    private lateinit var etBranchName: EditText
    private lateinit var etBranchAddress: EditText
    private lateinit var etCity: EditText
    private lateinit var etState: EditText
    private lateinit var etUpiId: EditText
    
    private lateinit var ivPassbookPreview: ImageView
    private lateinit var ivUploadIcon: ImageView
    private lateinit var tvUploadAction: TextView
    
    private var selectedImageUri: Uri? = null

    private val pickImage = registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        uri?.let {
            selectedImageUri = it
            ivPassbookPreview.setImageURI(it)
            ivPassbookPreview.visibility = View.VISIBLE
            ivUploadIcon.visibility = View.GONE
            tvUploadAction.text = getString(R.string.action_tap_to_edit)
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        editingAccountId = arguments?.getString(ARG_ACCOUNT_ID)
        appViewModel = ViewModelProvider(requireActivity())[AppViewModel::class.java]

        // Edge-to-edge fix
        val header = view.findViewById<View>(R.id.layoutHeaderAddBank)
        ViewCompat.setOnApplyWindowInsetsListener(header) { v, insets ->
            val statusBars = insets.getInsets(WindowInsetsCompat.Type.statusBars())
            v.updatePadding(top = statusBars.top)
            insets
        }

        initViews(view)
        setupDropdowns()
        setupClickListeners(view)

        if (editingAccountId != null) {
            prefillData()
        }
    }

    private fun prefillData() {
        val account = appViewModel.bankAccounts.value?.find { it.id == editingAccountId } ?: return
        
        view?.findViewById<TextView>(R.id.tvTitle)?.text = "Edit Bank Account"
        dropdownBank.setText(account.bankName, false)
        etAccountHolder.setText(account.accountHolder)
        etAccountNumber.setText(account.accountNumber)
        etConfirmAccountNumber.setText(account.accountNumber)
        etIfscCode.setText(account.ifscCode)
        
        when (account.accountType) {
            getString(R.string.type_savings) -> rgAccountType.check(R.id.rbSavings)
            getString(R.string.type_current) -> rgAccountType.check(R.id.rbCurrent)
            getString(R.string.type_salary) -> rgAccountType.check(R.id.rbSalary)
        }
        
        etBranchName.setText(account.branchName)
        etBranchAddress.setText(account.branchAddress)
        etCity.setText(account.city)
        etState.setText(account.state)
        etUpiId.setText(account.upiId)
        
        account.passbookImageUri?.let {
            selectedImageUri = Uri.parse(it)
            ivPassbookPreview.setImageURI(selectedImageUri)
            ivPassbookPreview.visibility = View.VISIBLE
            ivUploadIcon.visibility = View.GONE
            tvUploadAction.text = getString(R.string.action_tap_to_edit)
        }
        
        view?.findViewById<MaterialButton>(R.id.btnSaveBank)?.text = "Update Bank Account"
    }

    private fun initViews(view: View) {
        dropdownBank = view.findViewById(R.id.dropdownBank)
        etAccountHolder = view.findViewById(R.id.etAccountHolder)
        etAccountNumber = view.findViewById(R.id.etAccountNumber)
        etConfirmAccountNumber = view.findViewById(R.id.etConfirmAccountNumber)
        etIfscCode = view.findViewById(R.id.etIfscCode)
        rgAccountType = view.findViewById(R.id.rgAccountType)
        etBranchName = view.findViewById(R.id.etBranchName)
        etBranchAddress = view.findViewById(R.id.etBranchAddress)
        etCity = view.findViewById(R.id.etCity)
        etState = view.findViewById(R.id.etState)
        etUpiId = view.findViewById(R.id.etUpiId)
        
        ivPassbookPreview = view.findViewById(R.id.ivPassbookPreview)
        ivUploadIcon = view.findViewById(R.id.ivUploadIcon)
        tvUploadAction = view.findViewById(R.id.tvUploadAction)
    }

    private fun setupDropdowns() {
        val banks = arrayOf("State Bank of India", "HDFC Bank", "ICICI Bank", "Bank of Baroda", "Axis Bank", "Punjab National Bank")
        val adapter = ArrayAdapter(requireContext(), android.R.layout.simple_dropdown_item_1line, banks)
        dropdownBank.setAdapter(adapter)
    }

    private fun setupClickListeners(view: View) {
        view.findViewById<ImageView>(R.id.btnBack).setOnClickListener {
            parentFragmentManager.popBackStack()
        }

        view.findViewById<View>(R.id.btnFindIfsc).setOnClickListener {
            Toast.makeText(requireContext(), "Searching for IFSC...", Toast.LENGTH_SHORT).show()
        }

        view.findViewById<View>(R.id.btnUpload).setOnClickListener {
            pickImage.launch("image/*")
        }

        view.findViewById<MaterialButton>(R.id.btnSaveBank).setOnClickListener {
            validateAndSave()
        }
    }

    private fun validateAndSave() {
        val bankName = dropdownBank.text.toString().trim()
        val holder = etAccountHolder.text.toString().trim()
        val accNum = etAccountNumber.text.toString().trim()
        val confirmAccNum = etConfirmAccountNumber.text.toString().trim()
        val ifsc = etIfscCode.text.toString().trim()
        val upi = etUpiId.text.toString().trim()

        if (bankName.isEmpty() || holder.isEmpty() || accNum.isEmpty() || ifsc.isEmpty()) {
            Toast.makeText(requireContext(), "Please fill all mandatory fields", Toast.LENGTH_SHORT).show()
            return
        }

        if (accNum != confirmAccNum) {
            Toast.makeText(requireContext(), "Account numbers do not match", Toast.LENGTH_SHORT).show()
            return
        }

        val selectedTypeId = rgAccountType.checkedRadioButtonId
        val accountType = view?.findViewById<RadioButton>(selectedTypeId)?.text?.toString() ?: "Savings"

        val updatedAccount = AppViewModel.BankAccount(
            id = editingAccountId ?: java.util.UUID.randomUUID().toString(),
            bankName = bankName,
            accountNumber = accNum,
            accountHolder = holder,
            ifscCode = ifsc,
            accountType = accountType,
            branchName = etBranchName.text.toString().trim(),
            branchAddress = etBranchAddress.text.toString().trim(),
            city = etCity.text.toString().trim(),
            state = etState.text.toString().trim(),
            upiId = upi,
            passbookImageUri = selectedImageUri?.toString(),
            isPrimary = appViewModel.bankAccounts.value?.find { it.id == editingAccountId }?.isPrimary ?: (appViewModel.bankAccounts.value?.isEmpty() == true)
        )

        if (editingAccountId != null) {
            appViewModel.updateBankAccount(editingAccountId!!, updatedAccount)
        } else {
            appViewModel.addBankAccount(updatedAccount)
        }

        (requireActivity() as? com.darhub.darhubpilot.ui.home.MainActivity)?.replaceFragment(
            BankSuccessFragment.newInstance(updatedAccount.id)
        )
    }
}
