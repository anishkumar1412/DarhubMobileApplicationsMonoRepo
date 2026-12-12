package com.darhub.darhubpilot.ui.fragments

import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding
import androidx.lifecycle.ViewModelProvider
import com.darhub.darhubpilot.R
import com.darhub.darhubpilot.data.model.OrderType
import com.darhub.darhubpilot.data.repository.MissionRepository
import com.darhub.darhubpilot.ui.viewmodel.AppViewModel
import com.darhub.darhubpilot.utils.SessionManager
import com.google.android.material.button.MaterialButton
import com.google.android.material.imageview.ShapeableImageView
import java.text.DecimalFormat
import android.net.Uri

class ProfileFragment : Fragment(R.layout.fragment_profile) {

    private lateinit var session: SessionManager
    private lateinit var appViewModel: AppViewModel

    // Header Views
    private lateinit var tvProfileName: TextView
    private lateinit var tvProfileId: TextView
    private lateinit var tvProfilePhone: TextView
    private lateinit var tvProfileLocation: TextView
    private lateinit var tvMemberSince: TextView
    private lateinit var ivProfileAvatar: ShapeableImageView

    // Stats Views
    private lateinit var tvStatAcres: TextView
    private lateinit var tvStatCrops: TextView
    private lateinit var tvStatMissions: TextView
    private lateinit var tvStatSuccessRate: TextView

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        session = SessionManager(requireContext())
        appViewModel = ViewModelProvider(requireActivity())[AppViewModel::class.java]

        // --- EDGE-TO-EDGE FIX: Add padding to header to avoid status bar overlap ---
        val header = view.findViewById<View>(R.id.layoutHeaderProfile)
        ViewCompat.setOnApplyWindowInsetsListener(header) { v, insets ->
            val statusBars = insets.getInsets(WindowInsetsCompat.Type.statusBars())
            v.updatePadding(top = statusBars.top)
            insets
        }

        initViews(view)
        setupMenus(view)
        setupClickListeners(view)
        setupObservers()
        loadProfileData()
        loadMissionStats()
    }

    private fun setupObservers() {
        appViewModel.pilotName.observe(viewLifecycleOwner) { name ->
            tvProfileName.text = name.ifEmpty { session.getUserName() }
        }

        appViewModel.pilotPhone.observe(viewLifecycleOwner) { phone ->
            tvProfilePhone.text = phone.ifEmpty { session.getUserDetails()[SessionManager.KEY_PHONE] ?: "+91 98765 43210" }
        }

        appViewModel.pilotLocation.observe(viewLifecycleOwner) { location ->
            tvProfileLocation.text = location.ifEmpty { session.getUserDetails()[SessionManager.KEY_LOCATION] ?: "Bhubaneswar, Odisha" }
        }

        appViewModel.pilotProfileImage.observe(viewLifecycleOwner) { uriString ->
            uriString?.let {
                try {
                    val uri = Uri.parse(it)
                    requireContext().contentResolver.openInputStream(uri)?.close()
                    ivProfileAvatar.setImageURI(uri)
                } catch (e: Exception) {
                    ivProfileAvatar.setImageResource(R.drawable.person_1)
                }
            } ?: run {
                ivProfileAvatar.setImageResource(R.drawable.person_1)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        loadMissionStats()
    }

    private fun initViews(view: View) {
        tvProfileName = view.findViewById(R.id.tvProfileName)
        tvProfileId = view.findViewById(R.id.tvProfileId)
        tvProfilePhone = view.findViewById(R.id.tvProfilePhone)
        tvProfileLocation = view.findViewById(R.id.tvProfileLocation)
        tvMemberSince = view.findViewById(R.id.tvMemberSince)
        ivProfileAvatar = view.findViewById(R.id.ivProfileAvatar)

        tvStatAcres = view.findViewById(R.id.tvStatAcres)
        tvStatCrops = view.findViewById(R.id.tvStatCrops)
        tvStatMissions = view.findViewById(R.id.tvStatMissions)
        tvStatSuccessRate = view.findViewById(R.id.tvStatSuccessRate)
    }

    private fun setupMenus(view: View) {
        val menuPersonalInfo = view.findViewById<View>(R.id.menuPersonalInfo)
        configureMenu(menuPersonalInfo, R.drawable.ic_person_filled, R.string.menu_personal_info, R.string.menu_personal_info_sub)
        menuPersonalInfo.setOnClickListener {
            (requireActivity() as? com.darhub.darhubpilot.ui.home.MainActivity)?.replaceFragment(
                PersonalInformationFragment()
            )
        }

        val menuWorkAreas = view.findViewById<View>(R.id.menuWorkAreas)
        configureMenu(menuWorkAreas, R.drawable.ic_location_pin, R.string.menu_work_areas, R.string.menu_work_areas_sub)
        menuWorkAreas.setOnClickListener {
            (requireActivity() as? com.darhub.darhubpilot.ui.home.MainActivity)?.replaceFragment(
                WorkingAreasFragment()
            )
        }
        val menuBank = view.findViewById<View>(R.id.menuBank)
        configureMenu(menuBank, R.drawable.ic_wallet, R.string.menu_bank_payment, R.string.menu_bank_payment_sub)
        menuBank.setOnClickListener {
            (requireActivity() as? com.darhub.darhubpilot.ui.home.MainActivity)?.replaceFragment(
                BankPaymentDetailsFragment(),
                backStackName = "bank_details"
            )
        }
        val menuNotifications = view.findViewById<View>(R.id.menuNotifications)
        configureMenu(menuNotifications, R.drawable.ic_notification, R.string.menu_notifications, R.string.menu_notifications_sub)
        menuNotifications.setOnClickListener {
            (requireActivity() as? com.darhub.darhubpilot.ui.home.MainActivity)?.replaceFragment(
                NotificationPreferencesFragment(),
                backStackName = "notif_pref"
            )
        }
        
        val menuLanguage = view.findViewById<View>(R.id.menuLanguage)
        configureMenu(menuLanguage, R.drawable.ic_language, R.string.menu_language, R.string.menu_language_sub)
        menuLanguage.setOnClickListener {
            (requireActivity() as? com.darhub.darhubpilot.ui.home.MainActivity)?.replaceFragment(
                LanguageSelectionFragment(),
                backStackName = "lang_select"
            )
        }
        appViewModel.selectedLanguageCode.observe(viewLifecycleOwner) { code ->
            val langName = when(code) {
                "hi" -> "Hindi"
                "gu" -> "Gujarati"
                "mr" -> "Marathi"
                "pa" -> "Punjabi"
                "ta" -> "Tamil"
                "te" -> "Telugu"
                "kn" -> "Kannada"
                "bn" -> "Bengali"
                "ml" -> "Malayalam"
                else -> "English"
            }
            menuLanguage.findViewById<TextView>(R.id.tvMenuValue).apply {
                text = langName
                visibility = View.VISIBLE
            }
        }

        val menuPrivacy = view.findViewById<View>(R.id.menuPrivacy)
        configureMenu(menuPrivacy, R.drawable.ic_shield, R.string.menu_privacy, R.string.menu_privacy_sub)
        menuPrivacy.setOnClickListener {
            (requireActivity() as? com.darhub.darhubpilot.ui.home.MainActivity)?.replaceFragment(
                PrivacySecurityFragment()
            )
        }

        // Support section
        val menuHelpCenter = view.findViewById<View>(R.id.menuHelpCenter)
        configureMenu(menuHelpCenter, R.drawable.ic_headset, R.string.menu_help_center, R.string.menu_help_center_sub)
        menuHelpCenter.setOnClickListener {
            (requireActivity() as? com.darhub.darhubpilot.ui.home.MainActivity)?.replaceFragment(
                HelpCenterFragment()
            )
        }
        val menuContactSupport = view.findViewById<View>(R.id.menuContactSupport)
        configureMenu(menuContactSupport, R.drawable.ic_chat, R.string.menu_contact_support, R.string.menu_contact_support_sub)
        menuContactSupport.setOnClickListener {
            (requireActivity() as? com.darhub.darhubpilot.ui.home.MainActivity)?.replaceFragment(
                ContactSupportFragment(),
                backStackName = "contact_support"
            )
        }
        val menuAboutUs = view.findViewById<View>(R.id.menuAboutUs)
        configureMenu(menuAboutUs, R.drawable.ic_logo_text, R.string.menu_about_us, R.string.menu_about_us_sub)
        menuAboutUs.setOnClickListener {
            (requireActivity() as? com.darhub.darhubpilot.ui.home.MainActivity)?.replaceFragment(
                AboutUsFragment()
            )
        }
    }

    private fun configureMenu(menuView: View, iconRes: Int, titleRes: Int, subtitleRes: Int) {
        menuView.findViewById<ImageView>(R.id.ivMenuIcon).setImageResource(iconRes)
        menuView.findViewById<TextView>(R.id.tvMenuTitle).setText(titleRes)
        menuView.findViewById<TextView>(R.id.tvMenuSubtitle).setText(subtitleRes)

        menuView.setOnClickListener {
            Toast.makeText(requireContext(), getString(titleRes), Toast.LENGTH_SHORT).show()
        }
    }

    private fun setupClickListeners(view: View) {
        view.findViewById<View>(R.id.btnSettingsTop).setOnClickListener {
            Toast.makeText(requireContext(), "Opening Settings...", Toast.LENGTH_SHORT).show()
        }

        view.findViewById<View>(R.id.btnEditAvatar).setOnClickListener {
            (requireActivity() as? com.darhub.darhubpilot.ui.home.MainActivity)?.replaceFragment(
                PersonalInformationFragment()
            )
        }

        view.findViewById<View>(R.id.btnEditProfile).setOnClickListener {
            (requireActivity() as? com.darhub.darhubpilot.ui.home.MainActivity)?.replaceFragment(
                PersonalInformationFragment()
            )
        }

        view.findViewById<View>(R.id.btnViewServiceHistory).setOnClickListener {
            Toast.makeText(requireContext(), "Opening Service History...", Toast.LENGTH_SHORT).show()
        }

        view.findViewById<View>(R.id.btnLogout).setOnClickListener {
            (requireActivity() as? com.darhub.darhubpilot.ui.home.MainActivity)?.replaceFragment(
                LogoutConfirmationFragment()
            )
        }

        view.findViewById<MaterialButton>(R.id.btnPreFlightCheck).setOnClickListener {
            Toast.makeText(requireContext(), "Opening Pre-Flight Checklist...", Toast.LENGTH_SHORT).show()
        }
    }

    private fun loadProfileData() {
        val details = session.getUserDetails()
        val name = session.getUserName()
        val phone = details[SessionManager.KEY_PHONE] ?: "+91 98765 43210"
        val location = details[SessionManager.KEY_LOCATION] ?: "Bhubaneswar, Odisha"
        val image = details[SessionManager.KEY_PROFILE_IMAGE]

        // Sync to Central Brain (AppViewModel)
        appViewModel.syncProfile(
            name = name,
            location = location,
            phone = phone,
            email = details[SessionManager.KEY_EMAIL] ?: "",
            profileImage = image
        )

        tvProfileName.text = name
        tvProfilePhone.text = phone
        tvProfileLocation.text = location
        tvProfileId.text = "Pilot ID: DRN-A15"
        tvMemberSince.text = "12 Mar 2024"
        
        if (image != null) {
             // setupObservers will handle this via AppViewModel
        } else {
            ivProfileAvatar.setImageResource(R.drawable.person_1)
        }
    }

    private fun loadMissionStats() {
        val allOrders = MissionRepository.getAllOrders()
        val completedOrders = allOrders.filter { it.cardType == OrderType.COMPLETED }

        var totalAcres = 0.0
        for (order in completedOrders) {
            val acres = order.fieldArea?.replace("[^\\d.]".toRegex(), "")?.toDoubleOrNull() ?: 0.0
            totalAcres += acres
        }
        val decimalFormat = DecimalFormat("#.##")
        tvStatAcres.text = decimalFormat.format(totalAcres)
        
        tvStatMissions.text = completedOrders.size.toString()
        tvStatCrops.text = "2" // Simulated: Rice and Corn
        tvStatSuccessRate.text = "98%"
    }
}
