package com.darhub.krishikart.ui.view

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognizerIntent
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.Fragment
import com.darhub.krishikart.R
import com.google.android.material.button.MaterialButton
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class LiveChatFragment : Fragment() {

    private lateinit var btnBack: ImageButton
    private lateinit var etMessage: EditText
    private lateinit var btnSend: MaterialButton

    // Chat Containers
    private lateinit var chatContainer: LinearLayout
    private lateinit var chatScrollView: ScrollView

    // Hover Panels
    private lateinit var panelQuickOptions: LinearLayout
    private lateinit var panelAttachments: LinearLayout

    // Triggers
    private lateinit var btnQuickOptions: ImageView
    private lateinit var btnAttachmentTrigger: ImageView
    private lateinit var btnMic: ImageView

    // Actions
    private lateinit var btnAttachImage: TextView
    private lateinit var btnAttachPdf: TextView
    private lateinit var btnShareLocation: TextView

    // =========================================================================
    // Activity Result Launchers
    // =========================================================================

    private val pickImageLauncher = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            appendMessage("", isIncoming = false, fileUri = uri, fileType = "image")
            hidePanels()
            triggerBotReply()
        }
    }

    private val pickPdfLauncher = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            appendMessage("", isIncoming = false, fileUri = uri, fileType = "pdf")
            hidePanels()
            triggerBotReply()
        }
    }

    private val requestLocationPermissionLauncher = registerForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted ->
        if (isGranted) {
            appendMessage("📍 Shared Location", isIncoming = false)
            hidePanels()
            triggerBotReply()
        } else {
            Toast.makeText(requireContext(), "Location permission denied.", Toast.LENGTH_SHORT).show()
        }
    }

    private val voiceLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK && result.data != null) {
            val spokenResults = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            val spokenText = spokenResults?.getOrNull(0)
            if (!spokenText.isNullOrEmpty()) {
                val currentText = etMessage.text.toString()
                etMessage.setText(if (currentText.isEmpty()) spokenText else "$currentText $spokenText")
                etMessage.setSelection(etMessage.text.length)
            }
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_live_chat, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        initViews(view)
        setupClickListeners()
    }

    private fun initViews(view: View) {
        btnBack = view.findViewById(R.id.btnBack)
        etMessage = view.findViewById(R.id.etMessage)
        btnSend = view.findViewById(R.id.btnSend)

        chatContainer = view.findViewById(R.id.chatContainer)
        chatScrollView = view.findViewById(R.id.chatScrollView)

        panelQuickOptions = view.findViewById(R.id.panelQuickOptions)
        panelAttachments = view.findViewById(R.id.panelAttachments)

        btnQuickOptions = view.findViewById(R.id.btnQuickOptions)
        btnAttachmentTrigger = view.findViewById(R.id.btnAttachmentTrigger)
        btnMic = view.findViewById(R.id.btnMic)

        btnAttachImage = view.findViewById(R.id.btnAttachImage)
        btnAttachPdf = view.findViewById(R.id.btnAttachPdf)
        btnShareLocation = view.findViewById(R.id.btnShareLocation)
    }

    private fun setupClickListeners() {
        btnBack.setOnClickListener {
            requireActivity().onBackPressedDispatcher.onBackPressed()
        }

        btnQuickOptions.setOnClickListener {
            if (panelQuickOptions.visibility == View.VISIBLE) {
                hidePanels()
            } else {
                hidePanels()
                panelQuickOptions.visibility = View.VISIBLE
            }
        }

        btnAttachmentTrigger.setOnClickListener {
            if (panelAttachments.visibility == View.VISIBLE) {
                hidePanels()
            } else {
                hidePanels()
                panelAttachments.visibility = View.VISIBLE
            }
        }

        etMessage.setOnClickListener { hidePanels() }

        btnSend.setOnClickListener {
            val message = etMessage.text.toString().trim()
            if (message.isNotEmpty()) {
                appendMessage(message, isIncoming = false)
                etMessage.text.clear()
                hidePanels()
                triggerBotReply()
            }
        }

        btnAttachImage.setOnClickListener { pickImageLauncher.launch("image/*") }
        btnAttachPdf.setOnClickListener { pickPdfLauncher.launch("application/pdf") }
        btnShareLocation.setOnClickListener { requestLocationPermissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION) }

        btnMic.setOnClickListener {
            hidePanels()
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak your message...")
            }
            try {
                voiceLauncher.launch(intent)
            } catch (e: Exception) {
                Toast.makeText(requireContext(), "Speech recognition not supported.", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun hidePanels() {
        panelQuickOptions.visibility = View.GONE
        panelAttachments.visibility = View.GONE
    }

    private fun appendMessage(message: String, isIncoming: Boolean, fileUri: Uri? = null, fileType: String? = null) {
        val layoutRes = if (isIncoming) R.layout.item_chat_incoming else R.layout.item_chat_outgoing
        val messageView = layoutInflater.inflate(layoutRes, chatContainer, false)

        val tvMessage = messageView.findViewById<TextView>(R.id.tvMessage)
        val tvTime = messageView.findViewById<TextView>(R.id.tvTime)

        if (message.isNotEmpty()) {
            tvMessage.text = message
            tvMessage.visibility = View.VISIBLE
        } else {
            tvMessage.visibility = View.GONE
        }

        if (!isIncoming) {
            val ivPreview = messageView.findViewById<ImageView>(R.id.ivPreview)
            val llFilePreview = messageView.findViewById<LinearLayout>(R.id.llFilePreview)

            if (fileUri != null) {
                if (fileType == "image") {
                    ivPreview.visibility = View.VISIBLE
                    ivPreview.setImageURI(fileUri)
                } else if (fileType == "pdf") {
                    llFilePreview.visibility = View.VISIBLE
                }
            }
        }

        val currentTime = SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date())
        tvTime.text = currentTime

        chatContainer.addView(messageView)

        chatScrollView.post {
            chatScrollView.fullScroll(View.FOCUS_DOWN)
        }
    }

    private fun triggerBotReply() {
        val botMessage = "Thank you for reaching out. An expert will be with you shortly."
        Handler(Looper.getMainLooper()).postDelayed({
            appendMessage(botMessage, isIncoming = true)
        }, 1200)
    }
}
