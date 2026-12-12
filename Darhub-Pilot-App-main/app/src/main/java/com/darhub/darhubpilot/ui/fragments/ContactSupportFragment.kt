package com.darhub.darhubpilot.ui.fragments

import android.content.res.ColorStateList
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding
import androidx.fragment.app.Fragment
import com.darhub.darhubpilot.R

class ContactSupportFragment : Fragment(R.layout.fragment_contact_support) {

    private var selectedFileUri: Uri? = null

    private val filePickerLauncher = registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        uri?.let {
            selectedFileUri = it
            showFilePreview(it)
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Edge-to-edge fix
        val header = view.findViewById<View>(R.id.layoutHeaderContactSupport)
        ViewCompat.setOnApplyWindowInsetsListener(header) { v, insets ->
            val statusBars = insets.getInsets(WindowInsetsCompat.Type.statusBars())
            v.updatePadding(top = statusBars.top)
            insets
        }

        view.findViewById<View>(R.id.btnBack).setOnClickListener {
            parentFragmentManager.popBackStack()
        }

        setupContactOptions(view)
        setupSupportInfo(view)
        setupSendMessage(view)
    }

    private fun showFilePreview(uri: Uri) {
        val view = view ?: return
        val layoutPreview = view.findViewById<View>(R.id.layoutPreview)
        val btnUpload = view.findViewById<View>(R.id.btnUpload)
        val ivPreview = view.findViewById<ImageView>(R.id.ivPreview)
        val tvFileName = view.findViewById<TextView>(R.id.tvFileName)

        btnUpload.visibility = View.GONE
        layoutPreview.visibility = View.VISIBLE

        // Set Preview Image
        ivPreview.setImageURI(uri)

        // Get File Name
        var fileName = "Selected File"
        requireContext().contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (cursor.moveToFirst()) {
                fileName = cursor.getString(nameIndex)
            }
        }
        tvFileName.text = fileName
    }

    private fun removeSelectedFile() {
        val view = view ?: return
        selectedFileUri = null
        view.findViewById<View>(R.id.layoutPreview).visibility = View.GONE
        view.findViewById<View>(R.id.btnUpload).visibility = View.VISIBLE
    }

    private fun setupContactOptions(view: View) {
        // Chat
        val chat = view.findViewById<View>(R.id.optionChat)
        configureContactMethod(chat, R.drawable.ic_chat, R.string.option_live_chat, R.string.desc_live_chat, R.string.status_available)
        
        // Email
        val email = view.findViewById<View>(R.id.optionEmail)
        configureContactMethod(email, R.drawable.ic_email, R.string.option_email_support, R.string.desc_email_support, R.string.status_response_time)
        
        // Call
        val call = view.findViewById<View>(R.id.optionCall)
        configureContactMethod(call, R.drawable.ic_phone, R.string.option_call_support, R.string.desc_call_support, R.string.status_call_hours)
    }

    private fun configureContactMethod(root: View, icon: Int, title: Int, desc: Int, status: Int) {
        root.findViewById<ImageView>(R.id.ivIcon).setImageResource(icon)
        root.findViewById<TextView>(R.id.tvTitle).setText(title)
        root.findViewById<TextView>(R.id.tvDesc).setText(desc)
        root.findViewById<TextView>(R.id.tvStatus).setText(status)
        
        root.setOnClickListener {
            if (title == R.string.option_live_chat) {
                Toast.makeText(requireContext(), "Opening Live Chat...", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(requireContext(), getString(title), Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun setupSupportInfo(view: View) {
        // Support Hours
        val hours = view.findViewById<View>(R.id.infoHours)
        configureSupportInfoItem(hours, R.drawable.ic_clock, R.string.label_support_hours, R.string.value_support_hours)
        
        // Response Time
        val response = view.findViewById<View>(R.id.infoResponse)
        configureSupportInfoItem(response, R.drawable.ic_check_circle_green, R.string.label_response_time, R.string.value_response_time)
    }

    private fun configureSupportInfoItem(root: View, icon: Int, title: Int, subtitle: Int) {
        root.findViewById<ImageView>(R.id.ivMenuIcon).setImageResource(icon)
        root.findViewById<TextView>(R.id.tvMenuTitle).setText(title)
        root.findViewById<TextView>(R.id.tvMenuSubtitle).setText(subtitle)
        root.findViewById<ImageView>(R.id.ivMenuIcon).imageTintList = 
            ColorStateList.valueOf(ContextCompat.getColor(requireContext(), R.color.brand_green))
    }

    private fun setupSendMessage(view: View) {
        val etMessage = view.findViewById<EditText>(R.id.etMessage)
        val tvCharCount = view.findViewById<TextView>(R.id.tvCharCount)
        val tvSelectedSubject = view.findViewById<TextView>(R.id.tvSelectedSubject)

        view.findViewById<View>(R.id.layoutSubjectPicker).setOnClickListener {
            val subjects = arrayOf("Mission Issue", "Payment Delay", "Drone Maintenance", "Account Settings", "Other")
            AlertDialog.Builder(requireContext())
                .setTitle("Select Subject")
                .setItems(subjects) { _, which ->
                    tvSelectedSubject.text = subjects[which]
                    tvSelectedSubject.setTextColor(ContextCompat.getColor(requireContext(), R.color.black))
                }
                .show()
        }

        etMessage.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                tvCharCount.text = "${s?.length ?: 0}/500"
            }
        })

        view.findViewById<View>(R.id.btnUpload).setOnClickListener {
            filePickerLauncher.launch("*/*")
        }

        view.findViewById<View>(R.id.btnRemoveFile).setOnClickListener {
            removeSelectedFile()
        }

        view.findViewById<View>(R.id.btnSendMessage).setOnClickListener {
            val message = etMessage.text.toString().trim()
            val subject = tvSelectedSubject.text.toString()
            
            if (subject == getString(R.string.hint_select_subject)) {
                Toast.makeText(requireContext(), "Please select a subject", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (message.isEmpty()) {
                etMessage.error = "Please enter your message"
                etMessage.requestFocus()
                return@setOnClickListener
            }

            // Navigate to Success Screen
            (requireActivity() as? com.darhub.darhubpilot.ui.home.MainActivity)?.replaceFragment(
                MessageSentFragment()
            )
        }
    }
}
