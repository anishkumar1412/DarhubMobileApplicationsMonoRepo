package com.darhub.darhubfarmer.ui.fragments.profile

import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import com.darhub.darhubfarmer.R
import com.darhub.darhubfarmer.ui.fragments.contact.LiveChatFragment

class HelpCenterFragment : Fragment(R.layout.fragment_help_center) {

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        view.findViewById<View>(R.id.btnBack).setOnClickListener {
            parentFragmentManager.popBackStack()
        }

        setupTopics(view)
        setupFAQ(view)
        setupButtons(view)
    }

    private fun setupTopics(view: View) {
        // Account
        configureTopic(view.findViewById(R.id.topicAccount), R.drawable.ic_person, R.string.topic_my_account, R.string.desc_my_account)
        // Farm
        configureTopic(view.findViewById(R.id.topicFarm), R.drawable.ic_target, R.string.topic_farm_mgmt, R.string.desc_farm_mgmt)
        // Bookings
        configureTopic(view.findViewById(R.id.topicBookings), R.drawable.ic_calendar, R.string.topic_bookings, R.string.desc_bookings)
        // Payments
        configureTopic(view.findViewById(R.id.topicPayments), R.drawable.ic_wallet, R.string.topic_payments, R.string.desc_payments)
        // Notifications
        configureTopic(view.findViewById(R.id.topicNotifications), R.drawable.ic_bell, R.string.topic_notif_pref, R.string.desc_notif_pref)
        // Privacy
        configureTopic(view.findViewById(R.id.topicPrivacy), R.drawable.ic_shield, R.string.topic_privacy, R.string.desc_privacy)
    }

    private fun configureTopic(root: View, iconRes: Int, titleRes: Int, descRes: Int) {
        root.findViewById<ImageView>(R.id.ivTopicIcon).setImageResource(iconRes)
        root.findViewById<TextView>(R.id.tvTopicTitle).setText(titleRes)
        root.findViewById<TextView>(R.id.tvTopicDesc).setText(descRes)
        
        root.setOnClickListener {
            Toast.makeText(requireContext(), getString(titleRes), Toast.LENGTH_SHORT).show()
        }
    }

    private fun setupFAQ(view: View) {
        configureFAQ(view.findViewById(R.id.faq1), R.string.q_update_profile)
        configureFAQ(view.findViewById(R.id.faq2), R.string.q_add_farm)
        configureFAQ(view.findViewById(R.id.faq3), R.string.q_book_service)
        configureFAQ(view.findViewById(R.id.faq4), R.string.q_payment_methods)
        configureFAQ(view.findViewById(R.id.faq5), R.string.q_reset_password)
    }

    private fun configureFAQ(root: View, questionRes: Int) {
        root.findViewById<TextView>(R.id.tvQuestion).setText(questionRes)
        root.setOnClickListener {
            Toast.makeText(requireContext(), getString(questionRes), Toast.LENGTH_SHORT).show()
        }
    }

    private fun setupButtons(view: View) {
        view.findViewById<View>(R.id.btnViewAllTopics).setOnClickListener {
            Toast.makeText(requireContext(), "View All Topics", Toast.LENGTH_SHORT).show()
        }
        view.findViewById<View>(R.id.btnViewAllFAQ).setOnClickListener {
            Toast.makeText(requireContext(), "View All FAQs", Toast.LENGTH_SHORT).show()
        }
        view.findViewById<View>(R.id.btnContactSupportTop).setOnClickListener {
            Toast.makeText(requireContext(), "Contacting Support...", Toast.LENGTH_SHORT).show()
        }
        view.findViewById<View>(R.id.btnContactSupportBottom).setOnClickListener {
            parentFragmentManager.beginTransaction()
                .replace(R.id.fragmentContainer, LiveChatFragment())
                .addToBackStack(null)
                .commit()
        }
    }
}
