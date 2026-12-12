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

class AboutUsFragment : Fragment(R.layout.fragment_about_us) {

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Edge-to-edge fix
        val header = view.findViewById<View>(R.id.layoutHeaderAboutUs)
        ViewCompat.setOnApplyWindowInsetsListener(header) { v, insets ->
            val statusBars = insets.getInsets(WindowInsetsCompat.Type.statusBars())
            v.updatePadding(top = statusBars.top)
            insets
        }

        view.findViewById<View>(R.id.btnBack).setOnClickListener {
            parentFragmentManager.popBackStack()
        }

        setupMissionVision(view)
        setupWhatWeDo(view)
        setupJourney(view)
        setupTeam(view)
        
        view.findViewById<View>(R.id.btnContactSupportAbout).setOnClickListener {
            (requireActivity() as? com.darhub.darhubpilot.ui.home.MainActivity)?.replaceFragment(
                ContactSupportFragment()
            )
        }
    }

    private fun setupMissionVision(view: View) {
        // Mission
        configureHelpItem(view.findViewById(R.id.itemMission), R.drawable.ic_target, R.string.title_mission, R.string.desc_mission)
        // Vision
        configureHelpItem(view.findViewById(R.id.itemVision), R.drawable.ic_visibility, R.string.title_vision, R.string.desc_vision)
        // Values
        configureHelpItem(view.findViewById(R.id.itemValues), R.drawable.ic_leaf, R.string.title_values, R.string.desc_values)
    }

    private fun configureHelpItem(root: View, iconRes: Int, titleRes: Int, descRes: Int) {
        root.findViewById<ImageView>(R.id.ivTopicIcon).setImageResource(iconRes)
        root.findViewById<TextView>(R.id.tvTopicTitle).setText(titleRes)
        root.findViewById<TextView>(R.id.tvTopicDesc).setText(descRes)
    }

    private fun setupWhatWeDo(view: View) {
        configureFeature(view.findViewById(R.id.feature1), R.drawable.ic_person_filled, R.string.feature_farm_mgmt, R.string.desc_feature_farm_mgmt)
        configureFeature(view.findViewById(R.id.feature2), R.drawable.ic_calendar_filled, R.string.feature_service_booking, R.string.desc_feature_service_booking)
        configureFeature(view.findViewById(R.id.feature3), R.drawable.ic_wallet, R.string.feature_secure_payments, R.string.desc_feature_secure_payments)
        configureFeature(view.findViewById(R.id.feature4), R.drawable.ic_notification, R.string.feature_smart_alerts, R.string.desc_feature_smart_alerts)
    }

    private fun configureFeature(root: View, iconRes: Int, titleRes: Int, descRes: Int) {
        root.findViewById<ImageView>(R.id.ivFeatureIcon).setImageResource(iconRes)
        root.findViewById<TextView>(R.id.tvFeatureTitle).setText(titleRes)
        root.findViewById<TextView>(R.id.tvFeatureDesc).setText(descRes)
    }

    private fun setupJourney(view: View) {
        configureTimeline(view.findViewById(R.id.step1), R.string.journey_2024, R.string.desc_journey_2024, true)
        configureTimeline(view.findViewById(R.id.step2), R.string.journey_today, R.string.desc_journey_today, true)
        configureTimeline(view.findViewById(R.id.step3), R.string.journey_future, R.string.desc_journey_future, false)
    }

    private fun configureTimeline(root: View, titleRes: Int, descRes: Int, showLine: Boolean) {
        root.findViewById<TextView>(R.id.tvTimelineTitle).setText(titleRes)
        root.findViewById<TextView>(R.id.tvTimelineDesc).setText(descRes)
        root.findViewById<View>(R.id.viewLine).visibility = if (showLine) View.VISIBLE else View.INVISIBLE
    }

    private fun setupTeam(view: View) {
        view.findViewById<View>(R.id.btnMeetTeam).setOnClickListener {
            Toast.makeText(requireContext(), "Opening Team page...", Toast.LENGTH_SHORT).show()
        }
    }
}
