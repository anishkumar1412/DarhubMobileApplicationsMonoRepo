package com.darhub.darhubpilot.ui.fragments

import android.content.res.ColorStateList
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import com.darhub.darhubpilot.R
import com.darhub.darhubpilot.ui.viewmodel.AppViewModel
import com.google.android.material.materialswitch.MaterialSwitch

class PrivacySecurityFragment : Fragment(R.layout.fragment_privacy_security) {

    private lateinit var appViewModel: AppViewModel

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        appViewModel = ViewModelProvider(requireActivity())[AppViewModel::class.java]

        // Edge-to-edge fix
        val header = view.findViewById<View>(R.id.layoutHeaderPrivacySecurity)
        ViewCompat.setOnApplyWindowInsetsListener(header) { v, insets ->
            val statusBars = insets.getInsets(WindowInsetsCompat.Type.statusBars())
            v.updatePadding(top = statusBars.top)
            insets
        }

        view.findViewById<View>(R.id.btnBack).setOnClickListener {
            parentFragmentManager.popBackStack()
        }

        setupAccountSecurity(view)
        setupPrivacySettings(view)
        setupDataActivity(view)
        observeState(view)
    }

    private fun setupAccountSecurity(view: View) {
        configureMenuItem(view.findViewById(R.id.menuPassword), R.drawable.ic_lock, R.string.menu_change_password, R.string.sub_change_password)
        configureMenuItem(view.findViewById(R.id.menuMobile), R.drawable.ic_mobile, R.string.label_mobile_number, R.string.sub_sms_notif)
        configureMenuItem(view.findViewById(R.id.menuEmail), R.drawable.ic_email, R.string.label_email_address, R.string.sub_email_notif)
        configureMenuItem(view.findViewById(R.id.menu2FA), R.drawable.ic_shield, R.string.menu_two_factor, R.string.sub_two_factor)
        configureMenuItem(view.findViewById(R.id.menuDevices), R.drawable.ic_computer, R.string.menu_trusted_devices, R.string.sub_trusted_devices)
    }

    private fun setupPrivacySettings(view: View) {
        configureMenuItem(view.findViewById(R.id.menuVisibility), R.drawable.ic_visibility, R.string.menu_profile_visibility, R.string.sub_profile_visibility)
        configureMenuItem(view.findViewById(R.id.menuSharing), R.drawable.ic_share, R.string.menu_data_sharing, R.string.sub_data_sharing)
        
        val swRecs = view.findViewById<MaterialSwitch>(R.id.swRecs)
        swRecs.setOnCheckedChangeListener { _, isChecked ->
            val settings = appViewModel.privacySettings.value ?: AppViewModel.PrivacySettings()
            appViewModel.updatePrivacySettings(settings.copy(personalizedRecs = isChecked))
        }

        configureMenuItem(view.findViewById(R.id.menuComm), R.drawable.ic_chat, R.string.menu_comm_pref, R.string.sub_comm_pref)
    }

    private fun setupDataActivity(view: View) {
        configureMenuItem(view.findViewById(R.id.menuDownload), R.drawable.ic_download, R.string.menu_download_data, R.string.sub_download_data)
        
        val menuDelete = view.findViewById<View>(R.id.menuDelete)
        configureMenuItem(menuDelete, R.drawable.ic_bin, R.string.menu_delete_account, R.string.sub_delete_account)
        menuDelete.findViewById<ImageView>(R.id.ivMenuIcon).imageTintList = 
            ColorStateList.valueOf(ContextCompat.getColor(requireContext(), R.color.status_cancelled))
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
        appViewModel.pilotPhone.observe(viewLifecycleOwner) {
            view.findViewById<View>(R.id.menuMobile).findViewById<TextView>(R.id.tvMenuValue).apply {
                visibility = View.VISIBLE
                text = it
            }
        }

        appViewModel.pilotEmail.observe(viewLifecycleOwner) {
            view.findViewById<View>(R.id.menuEmail).findViewById<TextView>(R.id.tvMenuValue).apply {
                visibility = View.VISIBLE
                text = it
            }
        }

        appViewModel.privacySettings.observe(viewLifecycleOwner) { settings ->
            view.findViewById<View>(R.id.menu2FA).findViewById<TextView>(R.id.tvMenuValue).apply {
                visibility = View.VISIBLE
                text = if (settings.twoFactorEnabled) "Enabled" else getString(R.string.status_disabled)
            }

            view.findViewById<View>(R.id.menuDevices).findViewById<TextView>(R.id.tvMenuValue).apply {
                visibility = View.VISIBLE
                text = getString(R.string.value_devices_count)
            }

            view.findViewById<View>(R.id.menuVisibility).findViewById<TextView>(R.id.tvMenuValue).apply {
                visibility = View.VISIBLE
                text = settings.profileVisibility
            }

            view.findViewById<View>(R.id.menuSharing).findViewById<TextView>(R.id.tvMenuValue).apply {
                visibility = View.VISIBLE
                text = settings.dataSharing
            }

            view.findViewById<MaterialSwitch>(R.id.swRecs).isChecked = settings.personalizedRecs
        }
    }
}
