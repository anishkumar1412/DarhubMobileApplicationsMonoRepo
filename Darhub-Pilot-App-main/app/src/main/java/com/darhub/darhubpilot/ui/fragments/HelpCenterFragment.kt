package com.darhub.darhubpilot.ui.fragments

import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding
import androidx.fragment.app.Fragment
import com.darhub.darhubpilot.R

class HelpCenterFragment : Fragment(R.layout.fragment_help_center) {

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Edge-to-edge fix
        val header = view.findViewById<View>(R.id.layoutHeaderHelpCenter)
        ViewCompat.setOnApplyWindowInsetsListener(header) { v, insets ->
            val statusBars = insets.getInsets(WindowInsetsCompat.Type.statusBars())
            v.updatePadding(top = statusBars.top)
            insets
        }

        view.findViewById<View>(R.id.btnBack).setOnClickListener {
            parentFragmentManager.popBackStack()
        }

        setupTopics(view)
        setupFAQ(view)
        setupButtons(view)
    }

    private fun setupTopics(view: View) {
        // Account
        configureTopic(view.findViewById(R.id.topicAccount), R.drawable.ic_person_filled, R.string.topic_my_account, R.string.desc_my_account)
        // Missions
        configureTopic(view.findViewById(R.id.topicMissions), R.drawable.ic_target, R.string.topic_mission_mgmt, R.string.desc_mission_mgmt)
        // Drone
        configureTopic(view.findViewById(R.id.topicDrone), R.drawable.ic_drone_filled, R.string.topic_drone_maint, R.string.desc_drone_maint)
        // Payments
        configureTopic(view.findViewById(R.id.topicPayments), R.drawable.ic_wallet, R.string.topic_payments, R.string.desc_payments)
        // Notifications
        configureTopic(view.findViewById(R.id.topicNotifications), R.drawable.ic_notification, R.string.topic_notif_pref, R.string.desc_notif_pref)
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
        configureFAQ(view.findViewById(R.id.faq2), R.string.q_mission_details)
        configureFAQ(view.findViewById(R.id.faq3), R.string.q_drone_maintenance)
        configureFAQ(view.findViewById(R.id.faq4), R.string.q_payment_payouts)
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
            Toast.makeText(requireContext(), "Opening Live Chat Support...", Toast.LENGTH_SHORT).show()
        }
    }
}
