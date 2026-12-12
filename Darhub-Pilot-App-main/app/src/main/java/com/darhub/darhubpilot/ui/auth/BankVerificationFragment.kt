package com.darhub.darhubpilot.ui.auth

import android.net.Uri
import android.os.Bundle
import android.text.Editable
import android.text.InputType
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.AutoCompleteTextView
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import com.darhub.darhubpilot.R
import com.darhub.darhubpilot.data.auth.BankDetailsInput
import com.darhub.darhubpilot.data.auth.DocumentType
import com.darhub.darhubpilot.data.auth.UploadValidator
import com.google.android.material.button.MaterialButton
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout

/**
 * Handles the collection and live-preview of secure banking details and document uploads.
 * Features:
 * - Real-time summary card binding via TextWatchers
 * - Eye-toggle on both Account Number fields (masked ↔ visible)
 * - Fully functional UPI ID addition with format validation, live list, and per-item removal
 */
class BankVerificationFragment : Fragment() {

    private lateinit var viewModel: SignupViewModel

    // Real-time summary card views
    private lateinit var tvSumAccName: TextView
    private lateinit var tvSumBankName: TextView
    private lateinit var tvSumAccNum: TextView
    private lateinit var tvSumIfsc: TextView
    private lateinit var tvSumAccType: TextView

    // Tracks visibility state of the Account Number fields
    private var isAccountNumberVisible = false
    private var isConfirmAccountNumberVisible = false // Added for the confirm field

    // In-memory list of UPI IDs added during this session
    private val addedUpiIds = mutableListOf<String>()
    private lateinit var layoutUpiList: LinearLayout

    // Native image picker for Passbook / Cancelled Cheque upload
    private val pickPassbookLauncher =
        registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
            if (uri != null) {
                handlePassbookUploaded(uri)
            } else {
                Toast.makeText(
                    context,
                    getString(R.string.msg_no_document_selected),
                    Toast.LENGTH_SHORT
                ).show()
            }
        }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_bank_verification, container, false)
        viewModel = ViewModelProvider(requireActivity())[SignupViewModel::class.java]

        // Inform the host stepper we are on step 2 (Bank Verification)
        viewModel.setStep(2)

        initSummaryViews(view)
        setupDropdowns(view)
        setupLiveDataBinding(view)
        setupAccountNumberToggles(view) // Updated to handle both toggles
        setupUpiSection(view)
        setupInteractions(view)

        return view
    }

    private fun initSummaryViews(view: View) {
        tvSumAccName  = view.findViewById(R.id.tvSumAccName)
        tvSumBankName = view.findViewById(R.id.tvSumBankName)
        tvSumAccNum   = view.findViewById(R.id.tvSumAccNum)
        tvSumIfsc     = view.findViewById(R.id.tvSumIfsc)
        tvSumAccType  = view.findViewById(R.id.tvSumAccType)
    }

    /**
     * Populates both dropdown adapters from string-arrays defined in strings.xml,
     * ensuring zero hardcoded strings in code.
     */
    private fun setupDropdowns(view: View) {
        val banks = resources.getStringArray(R.array.array_bank_names)
        val bankAdapter = ArrayAdapter(
            requireContext(),
            android.R.layout.simple_dropdown_item_1line,
            banks
        )
        view.findViewById<AutoCompleteTextView>(R.id.spinBankName).setAdapter(bankAdapter)

        val accountTypes = resources.getStringArray(R.array.array_account_types)
        val typeAdapter = ArrayAdapter(
            requireContext(),
            android.R.layout.simple_dropdown_item_1line,
            accountTypes
        )
        view.findViewById<AutoCompleteTextView>(R.id.spinAccountType).setAdapter(typeAdapter)
    }

    /**
     * Binds TextWatchers to all input fields so the summary card refreshes in real-time
     * as the user types, without requiring any button press.
     */
    private fun setupLiveDataBinding(view: View) {
        val defaultEmpty = getString(R.string.summary_empty_value)

        view.findViewById<EditText>(R.id.etBankAccName).addTextChangedListener(
            createWatcher { text -> tvSumAccName.text = text.ifBlank { defaultEmpty } }
        )
        view.findViewById<AutoCompleteTextView>(R.id.spinBankName).addTextChangedListener(
            createWatcher { text -> tvSumBankName.text = text.ifBlank { defaultEmpty } }
        )
        view.findViewById<EditText>(R.id.etBankIfsc).addTextChangedListener(
            createWatcher { text -> tvSumIfsc.text = text.ifBlank { defaultEmpty } }
        )
        view.findViewById<AutoCompleteTextView>(R.id.spinAccountType).addTextChangedListener(
            createWatcher { text -> tvSumAccType.text = text.ifBlank { defaultEmpty } }
        )

        // Summary shows only the last 4 digits for security, regardless of toggle state
        view.findViewById<EditText>(R.id.etBankAccNum).addTextChangedListener(
            createWatcher { text ->
                tvSumAccNum.text = if (text.length >= 4) {
                    "•••• •••• •••• ${text.takeLast(4)}"
                } else {
                    defaultEmpty
                }
            }
        )
    }

    /**
     * Wires up the eye-icon toggles on the Account Number & Confirm Account Number fields.
     * Tapping toggles between masked dots and visible numbers, preserving cursor position.
     */
    private fun setupAccountNumberToggles(view: View) {
        // 1. Primary Account Number Toggle
        val etAccNum  = view.findViewById<EditText>(R.id.etBankAccNum)
        val btnToggle = view.findViewById<ImageView>(R.id.btnToggleAccNumVisibility)

        btnToggle.setOnClickListener {
            isAccountNumberVisible = !isAccountNumberVisible
            val cursorPos = etAccNum.selectionEnd

            if (isAccountNumberVisible) {
                etAccNum.inputType = InputType.TYPE_CLASS_NUMBER
                btnToggle.setImageResource(R.drawable.ic_visibility)
            } else {
                etAccNum.inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_VARIATION_PASSWORD
                btnToggle.setImageResource(R.drawable.ic_visibility_off)
            }
            etAccNum.setSelection(cursorPos.coerceAtMost(etAccNum.text?.length ?: 0))
        }

        // 2. Confirm Account Number Toggle
        val etConfirmAccNum = view.findViewById<EditText>(R.id.etBankAccNumConfirm)
        val btnConfirmToggle = view.findViewById<ImageView>(R.id.btnToggleConfirmAccNumVisibility)

        btnConfirmToggle.setOnClickListener {
            isConfirmAccountNumberVisible = !isConfirmAccountNumberVisible
            val cursorPos = etConfirmAccNum.selectionEnd

            if (isConfirmAccountNumberVisible) {
                etConfirmAccNum.inputType = InputType.TYPE_CLASS_NUMBER
                btnConfirmToggle.setImageResource(R.drawable.ic_visibility)
            } else {
                etConfirmAccNum.inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_VARIATION_PASSWORD
                btnConfirmToggle.setImageResource(R.drawable.ic_visibility_off)
            }
            etConfirmAccNum.setSelection(cursorPos.coerceAtMost(etConfirmAccNum.text?.length ?: 0))
        }
    }

    /** Holds a reference to the dynamic UPI container for later use by addUpiIdToList(). */
    private fun setupUpiSection(view: View) {
        layoutUpiList = view.findViewById(R.id.layoutUpiList)
    }

    private fun setupInteractions(view: View) {
        // IFSC bank lookup (placeholder — replace with real API call when ready)
        view.findViewById<TextView>(R.id.btnFindIfsc).setOnClickListener {
            Toast.makeText(
                context,
                getString(R.string.msg_searching_bank_database),
                Toast.LENGTH_SHORT
            ).show()
        }

        // Passbook / Cancelled Cheque — opens native image picker
        view.findViewById<FrameLayout>(R.id.btnUploadPassbook).setOnClickListener {
            pickPassbookLauncher.launch("image/*")
        }

        // UPI — opens the validated add-UPI dialog
        view.findViewById<TextView>(R.id.btnAddUpi).setOnClickListener {
            showAddUpiDialog()
        }

        // Validate, remember the bank details for registration, and advance to the Emergency Contact step
        view.findViewById<MaterialButton>(R.id.btnSaveBank).setOnClickListener {
            if (saveBankDetails(view)) {
                viewModel.setStep(3)
                (activity as? SignupHostActivity)?.navigateToFragment(EmergencyContactFragment())
            }
        }
    }

    /** Checks the bank form (the same rules the backend and the Farmer app use) and stores it in the signup ViewModel. */
    private fun saveBankDetails(view: View): Boolean {
        val bankName = view.findViewById<AutoCompleteTextView>(R.id.spinBankName).text.toString().trim()
        val holder = view.findViewById<EditText>(R.id.etBankAccName).text.toString().trim()
        val accNumber = view.findViewById<EditText>(R.id.etBankAccNum).text.toString().replace(" ", "")
        val confirm = view.findViewById<EditText>(R.id.etBankAccNumConfirm).text.toString().replace(" ", "")
        val ifsc = view.findViewById<EditText>(R.id.etBankIfsc).text.toString().trim().uppercase()

        fun fail(messageRes: Int): Boolean {
            Toast.makeText(context, messageRes, Toast.LENGTH_LONG).show()
            return false
        }

        if (bankName.isEmpty() || holder.isEmpty() || accNumber.isEmpty() || ifsc.isEmpty()) return fail(R.string.error_bank_required)
        if (!Regex("^\\d{9,18}$").matches(accNumber)) return fail(R.string.error_bank_account_number)
        if (accNumber != confirm) return fail(R.string.error_bank_account_mismatch)
        if (!Regex("^[A-Z]{4}0[A-Z0-9]{6}$").matches(ifsc)) return fail(R.string.error_bank_ifsc)

        viewModel.bank = BankDetailsInput(bankName, holder, accNumber, ifsc)
        viewModel.upiIds = addedUpiIds.toList()
        return true
    }

    /**
     * Presents a Material dialog with a TextInputLayout for UPI ID entry.
     */
    private fun showAddUpiDialog() {
        val dialogView = LayoutInflater.from(requireContext())
            .inflate(R.layout.dialog_add_upi, null)

        val tilUpiId = dialogView.findViewById<TextInputLayout>(R.id.tilUpiId)
        val etUpiId  = dialogView.findViewById<TextInputEditText>(R.id.etUpiId)

        val dialog = MaterialAlertDialogBuilder(requireContext())
            .setTitle(getString(R.string.title_add_upi_id))
            .setView(dialogView)
            .setPositiveButton(getString(R.string.btn_add_upi_action), null) // null → override below
            .setNegativeButton(getString(R.string.btn_cancel)) { d, _ -> d.dismiss() }
            .create()

        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val upiId = etUpiId.text.toString().trim()
                tilUpiId.error = null // Clear any previous error

                when {
                    upiId.isBlank() -> {
                        tilUpiId.error = getString(R.string.error_upi_empty)
                    }
                    !isValidUpiId(upiId) -> {
                        tilUpiId.error = getString(R.string.error_invalid_upi)
                    }
                    addedUpiIds.contains(upiId) -> {
                        tilUpiId.error = getString(R.string.msg_upi_already_added)
                    }
                    else -> {
                        addUpiIdToList(upiId)
                        dialog.dismiss()
                    }
                }
            }
        }

        dialog.show()
    }

    /**
     * Returns true if the given string matches the UPI ID format:
     * - At least 3 characters before '@' (letters, digits, dots, hyphens, underscores)
     * - At least 3 letters after '@' (bank VPA handle, e.g. okaxis, ybl, upi)
     */
    private fun isValidUpiId(upiId: String): Boolean {
        val upiRegex = Regex("^[a-zA-Z0-9._-]{3,}@[a-zA-Z]{3,}$")
        return upiRegex.matches(upiId)
    }

    /**
     * Inflates an item_upi_id row, binds the UPI ID text and remove action,
     * appends it to layoutUpiList, and makes the container visible.
     */
    private fun addUpiIdToList(upiId: String) {
        addedUpiIds.add(upiId)
        layoutUpiList.visibility = View.VISIBLE

        val itemView = LayoutInflater.from(requireContext())
            .inflate(R.layout.item_upi_id, layoutUpiList, false)

        itemView.findViewById<TextView>(R.id.tvUpiId).text = upiId

        itemView.findViewById<ImageView>(R.id.btnRemoveUpi).setOnClickListener {
            addedUpiIds.remove(upiId)
            layoutUpiList.removeView(itemView)
            if (addedUpiIds.isEmpty()) layoutUpiList.visibility = View.GONE
            Toast.makeText(context, getString(R.string.msg_upi_removed), Toast.LENGTH_SHORT).show()
        }

        layoutUpiList.addView(itemView)
        Toast.makeText(context, getString(R.string.msg_upi_added), Toast.LENGTH_SHORT).show()
    }

    /** Creates a lightweight TextWatcher that only acts on afterTextChanged. */
    private fun createWatcher(onTextChanged: (String) -> Unit): TextWatcher {
        return object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) { onTextChanged(s.toString().trim()) }
        }
    }

    private fun handlePassbookUploaded(uri: Uri) {
        val view = view ?: return

        // The backend only takes JPG/PNG up to 5 MB
        val check = UploadValidator.inspect(requireContext().contentResolver, uri)
        if (check != UploadValidator.Check.Ok) {
            val message = when (check) {
                UploadValidator.Check.UnsupportedType -> R.string.error_upload_type
                UploadValidator.Check.TooLarge -> R.string.error_upload_size
                else -> R.string.error_upload_unreadable
            }
            Toast.makeText(context, message, Toast.LENGTH_LONG).show()
            return
        }
        viewModel.documents[DocumentType.PASSBOOK] = uri.toString()

        // Hide the dashed-border placeholder
        view.findViewById<View>(R.id.layoutPassbookPlaceholder).visibility = View.GONE

        // Reveal and populate the real image preview
        val ivPreview = view.findViewById<ImageView>(R.id.ivPassbookRealPreview)
        ivPreview.visibility = View.VISIBLE
        ivPreview.setImageURI(uri)
    }
}