package com.darhub.darhubfarmer.ui.fragments.profile

import android.content.ClipboardManager
import android.content.Context
import android.os.Bundle
import android.view.View
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentManager
import com.darhub.darhubfarmer.R
import com.darhub.darhubfarmer.ui.fragments.contact.LiveChatFragment

class MessageSentFragment : Fragment(R.layout.fragment_message_sent) {

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        view.findViewById<View>(R.id.btnBack).setOnClickListener {
            popToProfile()
        }

        view.findViewById<View>(R.id.btnCopyRefId).setOnClickListener {
            copyToClipboard(view.findViewById<TextView>(R.id.tvRefId).text.toString())
        }

        view.findViewById<View>(R.id.btnLiveChatSuccess).setOnClickListener {
            parentFragmentManager.beginTransaction()
                .replace(R.id.fragmentContainer, LiveChatFragment())
                .addToBackStack(null)
                .commit()
        }

        view.findViewById<View>(R.id.btnGoToHistory).setOnClickListener {
            Toast.makeText(requireContext(), "Opening Support History...", Toast.LENGTH_SHORT).show()
            popToProfile()
        }

        view.findViewById<View>(R.id.btnBackToProfile).setOnClickListener {
            popToProfile()
        }
    }

    private fun copyToClipboard(text: String) {
        val clipboard = requireContext().getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val clip = android.content.ClipData.newPlainText("Support Reference ID", text)
        clipboard.setPrimaryClip(clip)
        Toast.makeText(requireContext(), getString(R.string.msg_id_copied), Toast.LENGTH_SHORT).show()
    }

    private fun popToProfile() {
        // Clear everything up to the profile menu
        parentFragmentManager.popBackStack("contact_support", FragmentManager.POP_BACK_STACK_INCLUSIVE)
    }
}
