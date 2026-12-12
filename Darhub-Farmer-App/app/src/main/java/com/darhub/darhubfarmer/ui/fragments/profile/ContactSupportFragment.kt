package com.darhub.darhubfarmer.ui.fragments.profile

import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.Fragment
import com.darhub.darhubfarmer.R
import com.darhub.darhubfarmer.ui.fragments.contact.LiveChatFragment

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
                parentFragmentManager.beginTransaction()
                    .replace(R.id.fragmentContainer, LiveChatFragment())
                    .addToBackStack(null)
                    .commit()
            } else {
                Toast.makeText(requireContext(), getString(title), Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun setupSupportInfo(view: View) {
        // Support Hours
        val hours = view.findViewById<View>(R.id.infoHours)
        configureSupportInfoItem(hours, R.drawable.ic_time, R.string.label_support_hours, R.string.value_support_hours)
        
        // Response Time
        val response = view.findViewById<View>(R.id.infoResponse)
        configureSupportInfoItem(response, R.drawable.ic_check_circle_green, R.string.label_response_time, R.string.value_response_time)
    }

    private fun configureSupportInfoItem(root: View, icon: Int, title: Int, subtitle: Int) {
        root.findViewById<ImageView>(R.id.ivMenuIcon).setImageResource(icon)
        root.findViewById<TextView>(R.id.tvMenuTitle).setText(title)
        root.findViewById<TextView>(R.id.tvMenuSubtitle).setText(subtitle)
        // Ensure standard tint for these icons
        root.findViewById<ImageView>(R.id.ivMenuIcon).imageTintList = 
            android.content.res.ColorStateList.valueOf(androidx.core.content.ContextCompat.getColor(requireContext(), R.color.brand_green))
    }

    private fun setupSendMessage(view: View) {
        val etMessage = view.findViewById<android.widget.EditText>(R.id.etMessage)

        view.findViewById<View>(R.id.btnUpload).setOnClickListener {
            filePickerLauncher.launch("*/*") // Allow all file types as per string limit (JPG, PNG, PDF)
        }

        view.findViewById<View>(R.id.btnRemoveFile).setOnClickListener {
            removeSelectedFile()
        }

        view.findViewById<View>(R.id.btnSendMessage).setOnClickListener {
            val message = etMessage.text.toString().trim()
            
            if (message.isEmpty()) {
                etMessage.error = "Please enter your message"
                etMessage.requestFocus()
                return@setOnClickListener
            }

            // Navigate to Success Screen
            parentFragmentManager.beginTransaction()
                .replace(R.id.fragmentContainer, MessageSentFragment())
                .addToBackStack(null)
                .commit()
        }
    }
}
