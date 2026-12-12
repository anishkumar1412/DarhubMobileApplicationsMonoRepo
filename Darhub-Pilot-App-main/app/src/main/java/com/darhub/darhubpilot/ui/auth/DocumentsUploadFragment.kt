package com.darhub.darhubpilot.ui.auth

import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import com.darhub.darhubpilot.R
import com.darhub.darhubpilot.data.auth.DocumentType
import com.darhub.darhubpilot.data.auth.UploadValidator
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView

/**
 * Handles the selection, previewing, and validation of required pilot documents.
 */
class DocumentsUploadFragment : Fragment() {

    private lateinit var viewModel: SignupViewModel

    // Track which document is currently being uploaded
    private var currentUploadTarget: String = ""

    // UI Counters
    private var uploadedCount = 0
    private var pendingCount = 4 // Aadhaar, PAN, DGCA, License are mandatory

    // Native Image Picker Launcher
    private val pickImageLauncher = registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) {
            handleImagePicked(uri)
        } else {
            Toast.makeText(context, "No document selected", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_documents_upload, container, false)
        viewModel = ViewModelProvider(requireActivity())[SignupViewModel::class.java]

        // Tell Host we are on Step 1 (Documents)
        viewModel.setStep(1)

        setupInteractions(view)

        return view
    }

    private fun setupInteractions(v: View) {
        // Wire up all upload buttons to the native picker
        setupUploadButton(v, R.id.btnUploadAadhaar, "AADHAAR")
        setupUploadButton(v, R.id.btnUploadPan, "PAN")
        setupUploadButton(v, R.id.btnUploadDgca, "DGCA")
        setupUploadButton(v, R.id.btnUploadLicense, "LICENSE")
        setupUploadButton(v, R.id.btnUploadInsurance, "INSURANCE")
        setupUploadButton(v, R.id.btnUploadMedical, "MEDICAL")
        setupUploadButton(v, R.id.btnUploadOther, "OTHER")

        // Navigate to Next Step
        v.findViewById<MaterialButton>(R.id.btnSaveDocs).setOnClickListener {
            if (pendingCount > 0) {
                Toast.makeText(context, "Please upload all mandatory documents ($pendingCount remaining)", Toast.LENGTH_LONG).show()
                return@setOnClickListener
            }
            viewModel.setStep(2)
            (activity as? SignupHostActivity)?.navigateToFragment(BankVerificationFragment())
        }
    }

    private fun setupUploadButton(view: View, buttonId: Int, targetName: String) {
        view.findViewById<LinearLayout>(buttonId).setOnClickListener {
            currentUploadTarget = targetName
            pickImageLauncher.launch("image/*") // Opens phone gallery/files
        }
    }

    /**
     * Maps the chosen URI to the correct layout placeholder and updates summary counts.
     */
    private fun handleImagePicked(uri: Uri) {
        val view = view ?: return

        // The backend only takes JPG/PNG up to 5 MB: say so now, not after a failed upload at the end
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

        // Remember the file for registration (the "Other" upload has no backend field, so it is not sent)
        documentTypeFor(currentUploadTarget)?.let { viewModel.documents[it] = uri.toString() }

        var ivPreview: ImageView? = null
        var tvStatus: TextView? = null
        var cardParent: MaterialCardView? = null
        var isMandatory = false

        when (currentUploadTarget) {
            "AADHAAR" -> {
                ivPreview = view.findViewById(R.id.ivAadhaarPreview)
                tvStatus = view.findViewById(R.id.tvAadhaarStatus)
                cardParent = view.findViewById<LinearLayout>(R.id.btnUploadAadhaar).parent as MaterialCardView
                isMandatory = true
            }
            "PAN" -> {
                ivPreview = view.findViewById(R.id.ivPanPreview)
                tvStatus = view.findViewById(R.id.tvPanStatus)
                cardParent = view.findViewById<LinearLayout>(R.id.btnUploadPan).parent as MaterialCardView
                isMandatory = true
            }
            "DGCA" -> {
                ivPreview = view.findViewById(R.id.ivDgcaPreview)
                tvStatus = view.findViewById(R.id.tvDgcaStatus)
                cardParent = view.findViewById<LinearLayout>(R.id.btnUploadDgca).parent as MaterialCardView
                isMandatory = true
            }
            "LICENSE" -> {
                ivPreview = view.findViewById(R.id.ivLicensePreview)
                tvStatus = view.findViewById(R.id.tvLicenseStatus)
                cardParent = view.findViewById<LinearLayout>(R.id.btnUploadLicense).parent as MaterialCardView
                isMandatory = true
            }
            "INSURANCE" -> {
                ivPreview = view.findViewById(R.id.ivInsurancePreview)
                tvStatus = view.findViewById(R.id.tvInsuranceStatus)
                cardParent = view.findViewById<LinearLayout>(R.id.btnUploadInsurance).parent as MaterialCardView
            }
            "MEDICAL" -> {
                ivPreview = view.findViewById(R.id.ivMedicalPreview)
                tvStatus = view.findViewById(R.id.tvMedicalStatus)
                cardParent = view.findViewById<LinearLayout>(R.id.btnUploadMedical).parent as MaterialCardView
            }
            "OTHER" -> {
                ivPreview = view.findViewById(R.id.ivOtherPreview)
                tvStatus = view.findViewById(R.id.tvOtherStatus)
                cardParent = view.findViewById<LinearLayout>(R.id.btnUploadOther).parent as MaterialCardView
            }
        }

        // 1. Update the UI to show the image preview and "Uploaded" state
        ivPreview?.setImageURI(uri)
        ivPreview?.setPadding(0, 0, 0, 0) // Remove padding to let image fill the box

        // UX FIX: Remove the green tint so the actual photo colors show up!
        ivPreview?.imageTintList = null

        tvStatus?.text = getString(R.string.status_uploaded)
        tvStatus?.setTextColor(Color.parseColor("#4CAF50"))
        tvStatus?.setCompoundDrawablesWithIntrinsicBounds(0, 0, 0, 0) // Remove upload icon

        cardParent?.strokeColor = Color.parseColor("#4CAF50") // Green outline

        // 2. Update logic counters
        if (tvStatus?.tag != "uploaded") {
            tvStatus?.tag = "uploaded" // Prevent double-counting if they change the image
            uploadedCount++
            if (isMandatory && pendingCount > 0) {
                pendingCount--
            }
            updateSummaryCounters(view)
        }
    }

    private fun documentTypeFor(target: String): DocumentType? = when (target) {
        "AADHAAR" -> DocumentType.AADHAAR
        "PAN" -> DocumentType.PAN
        "DGCA" -> DocumentType.DGCA
        "LICENSE" -> DocumentType.LICENSE
        "INSURANCE" -> DocumentType.INSURANCE
        "MEDICAL" -> DocumentType.MEDICAL
        else -> null
    }

    private fun updateSummaryCounters(view: View) {
        view.findViewById<TextView>(R.id.tvCountUploaded).text = uploadedCount.toString()
        view.findViewById<TextView>(R.id.tvCountPending).text = pendingCount.toString()
    }
}