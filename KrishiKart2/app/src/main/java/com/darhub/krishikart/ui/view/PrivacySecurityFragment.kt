package com.darhub.krishikart.ui.view

import android.content.res.ColorStateList
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import com.darhub.krishikart.R
import com.darhub.krishikart.ui.viewmodel.AppViewModel
import com.google.android.material.materialswitch.MaterialSwitch

class PrivacySecurityFragment : Fragment(R.layout.fragment_privacy_security) {

    private lateinit var appViewModel: AppViewModel

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        appViewModel = ViewModelProvider(requireActivity())[AppViewModel::class.java]

        view.findViewById<View>(R.id.btnBack).setOnClickListener {
            parentFragmentManager.popBackStack()
        }

        setupAccountSecurity(view)
        setupPrivacySettings(view)
        setupDataActivity(view)
        observeState(view)
    }

    private fun setupAccountSecurity(view: View) {
        // Change Password
        configureMenuItem(view.findViewById(R.id.menuPassword), R.drawable.ic_lock, R.string.menu_change_password, R.string.sub_change_password)
        
        // Mobile
        configureMenuItem(view.findViewById(R.id.menuMobile), R.drawable.ic_mobile, R.string.label_mobile_number, R.string.sub_sms_notif)
        
        // Email
        configureMenuItem(view.findViewById(R.id.menuEmail), R.drawable.ic_email, R.string.label_email_address, R.string.sub_email_notif)
        
        // 2FA
        configureMenuItem(view.findViewById(R.id.menu2FA), R.drawable.ic_shield, R.string.menu_two_factor, R.string.sub_two_factor)
        
        // Trusted Devices
        configureMenuItem(view.findViewById(R.id.menuDevices), R.drawable.ic_computer, R.string.menu_trusted_devices, R.string.sub_trusted_devices)
    }

    private fun setupPrivacySettings(view: View) {
        // Profile Visibility
        configureMenuItem(view.findViewById(R.id.menuVisibility), R.drawable.ic_visibility, R.string.menu_profile_visibility, R.string.sub_profile_visibility)
        
        // Data Sharing
        configureMenuItem(view.findViewById(R.id.menuSharing), R.drawable.ic_public, R.string.menu_data_sharing, R.string.sub_data_sharing)
        
        // Recommendations (Switch)
        val swRecs = view.findViewById<MaterialSwitch>(R.id.swRecs)
        swRecs.setOnCheckedChangeListener { _, isChecked ->
            val settings = appViewModel.privacySettings.value ?: AppViewModel.PrivacySettings()
            settings.personalizedRecs = isChecked
            appViewModel.updatePrivacySettings(settings)
        }

        // Comm Pref
        configureMenuItem(view.findViewById(R.id.menuComm), R.drawable.ic_chat, R.string.menu_comm_pref, R.string.sub_comm_pref)
    }

    private fun setupDataActivity(view: View) {
        // Download
        configureMenuItem(view.findViewById(R.id.menuDownload), R.drawable.ic_download, R.string.menu_download_data, R.string.sub_download_data)
        
        // Delete
        val menuDelete = view.findViewById<View>(R.id.menuDelete)
        configureMenuItem(menuDelete, R.drawable.ic_delete, R.string.menu_delete_account, R.string.sub_delete_account)
        menuDelete.findViewById<ImageView>(R.id.ivMenuIcon).imageTintList = 
            ColorStateList.valueOf(ContextCompat.getColor(requireContext(), R.color.error_red))
    }

    private fun configureMenuItem(root: View, icon: Int, title: Int, subtitle: Int) {
        root.findViewById<ImageView>(R.id.ivMenuIcon).setImageResource(icon)
        root.findViewById<TextView>(R.id.tvMenuTitle).setText(title)
        root.findViewById<TextView>(R.id.tvMenuSubtitle).setText(subtitle)
        
        root.setOnClickListener {
            Toast.makeText(requireContext(), getString(title), Toast.LENGTH_SHORT).show()
        }
    }

    private fun observeState(view: View) {
        // Observe Phone
        appViewModel.farmerPhone.observe(viewLifecycleOwner) {
            view.findViewById<View>(R.id.menuMobile).findViewById<TextView>(R.id.tvMenuValue).apply {
                visibility = View.VISIBLE
                text = it
            }
        }

        // Observe Email
        appViewModel.farmerEmail.observe(viewLifecycleOwner) {
            view.findViewById<View>(R.id.menuEmail).findViewById<TextView>(R.id.tvMenuValue).apply {
                visibility = View.VISIBLE
                text = it
            }
        }

        // Observe Privacy Settings
        appViewModel.privacySettings.observe(viewLifecycleOwner) { settings ->
            // 2FA
            view.findViewById<View>(R.id.menu2FA).findViewById<TextView>(R.id.tvMenuValue).apply {
                visibility = View.VISIBLE
                text = if (settings.twoFactorEnabled) "Enabled" else getString(R.string.status_disabled)
            }

            // Trusted Devices (Dummy)
            view.findViewById<View>(R.id.menuDevices).findViewById<TextView>(R.id.tvMenuValue).apply {
                visibility = View.VISIBLE
                text = getString(R.string.value_devices_count)
            }

            // Visibility
            view.findViewById<View>(R.id.menuVisibility).findViewById<TextView>(R.id.tvMenuValue).apply {
                visibility = View.VISIBLE
                text = settings.profileVisibility
            }

            // Sharing
            view.findViewById<View>(R.id.menuSharing).findViewById<TextView>(R.id.tvMenuValue).apply {
                visibility = View.VISIBLE
                text = settings.dataSharing
            }

            // Recs Switch
            view.findViewById<MaterialSwitch>(R.id.swRecs).isChecked = settings.personalizedRecs
        }
    }
}
