package com.darhub.darhubfarmer.ui.fragments.profile

import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.ViewModelProvider
import com.darhub.darhubfarmer.R
import com.darhub.darhubfarmer.ui.viewmodels.AppViewModel
import com.darhub.darhubfarmer.ui.viewmodels.ProfileViewModel
import com.darhub.darhubfarmer.utils.ProfileDataUtils
import com.darhub.darhubfarmer.utils.SessionManager
import com.google.android.material.imageview.ShapeableImageView

class ProfileFragment : Fragment(R.layout.fragment_profile) {

    private lateinit var appViewModel: AppViewModel
    private val profileViewModel: ProfileViewModel by viewModels()
    private lateinit var sessionManager: SessionManager

    // Profile Header Views
    private lateinit var tvProfileName: TextView
    private lateinit var tvProfilePhone: TextView
    private lateinit var tvProfileEmail: TextView
    private lateinit var tvProfileLocation: TextView
    private lateinit var tvMemberSince: TextView
    private lateinit var ivProfileAvatar: ShapeableImageView

    // Farm Stats Views
    private lateinit var tvStatAcres: TextView
    private lateinit var tvStatCrops: TextView
    private lateinit var tvStatFields: TextView
    private lateinit var tvStatBookings: TextView
    private lateinit var layoutVerifiedBadge: View
    private lateinit var profileLoading: ProgressBar

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Ensure Bottom Navigation is visible when returning to Profile
        (requireActivity() as? com.darhub.darhubfarmer.ui.home.MainActivity)?.setBottomNavVisibility(true)

        // Connect to Central Brain & Local Persistence
        appViewModel = ViewModelProvider(requireActivity())[AppViewModel::class.java]
        sessionManager = SessionManager(requireContext())

        initViews(view)
        setupMenus(view)
        setupClickListeners(view)
        setupObservers()
        loadCentralData()

        // Load Real Profile Data from Backend API using saved token
        val token = sessionManager.getAccessToken() ?: ""
        profileViewModel.loadProfileData(token, "main")
    }

    private fun setupObservers() {
        profileViewModel.mainProfileData.observe(viewLifecycleOwner) { data ->
            tvProfileName.text = data.userInfo.name.orEmpty()
            tvProfilePhone.text = data.userInfo.mobileNumber.orEmpty()
            tvProfileEmail.text = data.userInfo.email.orEmpty()
            tvProfileLocation.text = data.userInfo.location ?: ""
            tvMemberSince.text = ProfileDataUtils.formatBackendDate(data.userInfo.memberSince)

            tvStatAcres.text = data.farmSummary.totalAcres
            tvStatCrops.text = data.farmSummary.activeCrops.toString()
            tvStatFields.text = data.farmSummary.totalFields.toString()
            tvStatBookings.text = data.farmSummary.upcomingBookings.toString()

            layoutVerifiedBadge.visibility = if (data.userInfo.verified) View.VISIBLE else View.GONE

        }

        profileViewModel.isLoading.observe(viewLifecycleOwner) { isLoading ->
            profileLoading.visibility = if (isLoading) View.VISIBLE else View.GONE
        }

        profileViewModel.error.observe(viewLifecycleOwner) { errorMsg ->
            if (!errorMsg.isNullOrEmpty()) {
                Toast.makeText(requireContext(), errorMsg, Toast.LENGTH_SHORT).show()
            }
        }

        appViewModel.farmerName.observe(viewLifecycleOwner) { name ->
            if (profileViewModel.mainProfileData.value == null) {
                tvProfileName.text = name
            }
        }

        appViewModel.farmerPhone.observe(viewLifecycleOwner) { phone ->
            if (profileViewModel.mainProfileData.value == null) {
                tvProfilePhone.text = phone
            }
        }

        appViewModel.farmerEmail.observe(viewLifecycleOwner) { email ->
            if (profileViewModel.mainProfileData.value == null) {
                tvProfileEmail.text = email
            }
        }

        appViewModel.farmerLocation.observe(viewLifecycleOwner) { location ->
            if (profileViewModel.mainProfileData.value == null) {
                tvProfileLocation.text = location
            }
        }

        appViewModel.farmerProfileImage.observe(viewLifecycleOwner) { uriString ->
            if (profileViewModel.mainProfileData.value == null) {
                uriString?.let {
                    if (it.isNotEmpty()) {
                        try {
                            val uri = Uri.parse(it)
                            requireContext().contentResolver.openInputStream(uri)?.close()
                            ivProfileAvatar.setImageURI(uri)
                        } catch (e: Exception) {
                            ivProfileAvatar.setImageResource(R.drawable.person_1)
                        }
                    } else {
                        ivProfileAvatar.setImageResource(R.drawable.person_1)
                    }
                } ?: run {
                    ivProfileAvatar.setImageResource(R.drawable.person_1)
                }
            }
        }
    }

    private fun initViews(view: View) {
        tvProfileName = view.findViewById(R.id.tvProfileName)
        tvProfilePhone = view.findViewById(R.id.tvProfilePhone)
        tvProfileEmail = view.findViewById(R.id.tvProfileEmail)
        tvProfileLocation = view.findViewById(R.id.tvProfileLocation)
        tvMemberSince = view.findViewById(R.id.tvMemberSince)
        ivProfileAvatar = view.findViewById(R.id.ivProfileAvatar)

        tvStatAcres = view.findViewById(R.id.tvStatAcres)
        tvStatCrops = view.findViewById(R.id.tvStatCrops)
        tvStatFields = view.findViewById(R.id.tvStatFields)
        tvStatBookings = view.findViewById(R.id.tvStatBookings)
        layoutVerifiedBadge = view.findViewById(R.id.layoutVerifiedBadge)
        profileLoading = view.findViewById(R.id.profileLoading)
    }

    /**
     * Configures the reusable menu items with their specific icons, titles, and subtitles.
     */
    private fun setupMenus(view: View) {
        // Personal Info
        val menuPersonalInfo = view.findViewById<View>(R.id.menuPersonalInfo)
        configureMenu(menuPersonalInfo, R.drawable.ic_person, R.string.menu_personal_info, R.string.menu_personal_info_sub)
        // Override to the navigation
        menuPersonalInfo.setOnClickListener {
            parentFragmentManager.beginTransaction()
                .replace(R.id.fragmentContainer, PersonalInformationFragment())
                .addToBackStack(null)
                .commit()
        }

        // Farm Info
        val menuFarmInfo = view.findViewById<View>(R.id.menuFarmInfo)
        configureMenu(menuFarmInfo, R.drawable.ic_leaf, R.string.menu_farm_info, R.string.menu_farm_info_sub)
        menuFarmInfo.setOnClickListener {
            parentFragmentManager.beginTransaction()
                .replace(R.id.fragmentContainer, FarmInformationFragment())
                .addToBackStack(null)
                .commit()
        }

        // Address
        val menuAddress = view.findViewById<View>(R.id.menuAddress)
        configureMenu(menuAddress, R.drawable.ic_location_pin, R.string.menu_address_mgmt, R.string.menu_address_mgmt_sub)
        menuAddress.setOnClickListener {
            parentFragmentManager.beginTransaction()
                .replace(R.id.fragmentContainer, AddressManagementFragment())
                .addToBackStack(null)
                .commit()
        }

        // Bank
        val menuBank = view.findViewById<View>(R.id.menuBank)
        configureMenu(menuBank, R.drawable.ic_wallet, R.string.menu_bank_payment, R.string.menu_bank_payment_sub)
        menuBank.setOnClickListener {
            parentFragmentManager.beginTransaction()
                .replace(R.id.fragmentContainer, BankPaymentDetailsFragment())
                .addToBackStack("bank_details")
                .commit()
        }

        // Notifications
        val menuNotifications = view.findViewById<View>(R.id.menuNotifications)
        configureMenu(menuNotifications, R.drawable.ic_bell, R.string.menu_notifications, R.string.menu_notifications_sub)
        menuNotifications.setOnClickListener {
            parentFragmentManager.beginTransaction()
                .replace(R.id.fragmentContainer, NotificationPreferencesFragment())
                .addToBackStack("notif_pref")
                .commit()
        }

        // Language (Has a special value text "English")
        val langMenu = view.findViewById<View>(R.id.menuLanguage)
        configureMenu(langMenu, R.drawable.ic_language, R.string.menu_language, R.string.menu_language_sub)
        val tvMenuValue = langMenu.findViewById<TextView>(R.id.tvMenuValue)
        tvMenuValue.visibility = View.VISIBLE
        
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
            tvMenuValue.text = langName
        }

        langMenu.setOnClickListener {
            parentFragmentManager.beginTransaction()
                .replace(R.id.fragmentContainer, LanguageSelectionFragment())
                .addToBackStack("lang_select")
                .commit()
        }

        // Privacy
        val menuPrivacy = view.findViewById<View>(R.id.menuPrivacy)
        configureMenu(menuPrivacy, R.drawable.ic_shield, R.string.menu_privacy, R.string.menu_privacy_sub)
        menuPrivacy.setOnClickListener {
            parentFragmentManager.beginTransaction()
                .replace(R.id.fragmentContainer, PrivacySecurityFragment())
                .addToBackStack("privacy_security")
                .commit()
        }

        // Support section
        val menuHelpCenter = view.findViewById<View>(R.id.menuHelpCenter)
        configureMenu(menuHelpCenter, R.drawable.ic_headset, R.string.menu_help_center, R.string.menu_help_center_sub)
        menuHelpCenter.setOnClickListener {
            parentFragmentManager.beginTransaction()
                .replace(R.id.fragmentContainer, HelpCenterFragment())
                .addToBackStack("help_center")
                .commit()
        }

        val menuContactSupport = view.findViewById<View>(R.id.menuContactSupport)
        configureMenu(menuContactSupport, R.drawable.ic_chat, R.string.menu_contact_support, R.string.menu_contact_support_sub)
        menuContactSupport.setOnClickListener {
            parentFragmentManager.beginTransaction()
                .replace(R.id.fragmentContainer, ContactSupportFragment())
                .addToBackStack("contact_support")
                .commit()
        }

        val menuAboutUs = view.findViewById<View>(R.id.menuAboutUs)
        configureMenu(menuAboutUs, R.drawable.ic_info, R.string.menu_about_us, R.string.menu_about_us_sub)
        menuAboutUs.setOnClickListener {
            parentFragmentManager.beginTransaction()
                .replace(R.id.fragmentContainer, AboutUsFragment())
                .addToBackStack("about_us")
                .commit()
        }
    }

    private fun configureMenu(menuView: View, iconRes: Int, titleRes: Int, subtitleRes: Int) {
        menuView.findViewById<ImageView>(R.id.ivMenuIcon).setImageResource(iconRes)
        menuView.findViewById<TextView>(R.id.tvMenuTitle).setText(titleRes)
        menuView.findViewById<TextView>(R.id.tvMenuSubtitle).setText(subtitleRes)

        // Default behavior is a Toast. This gets overridden by specific listeners if needed.
        menuView.setOnClickListener {
            Toast.makeText(requireContext(), getString(titleRes), Toast.LENGTH_SHORT).show()
        }
    }

    private fun setupClickListeners(view: View) {
        view.findViewById<View>(R.id.btnSettingsTop).setOnClickListener {
            Toast.makeText(requireContext(), "Opening Settings...", Toast.LENGTH_SHORT).show()
        }

        view.findViewById<View>(R.id.btnEditAvatar).setOnClickListener {
            Toast.makeText(requireContext(), "Change Avatar clicked", Toast.LENGTH_SHORT).show()
        }

        view.findViewById<View>(R.id.btnEditProfile).setOnClickListener {
            // Edit profile can also route to Personal Information
            parentFragmentManager.beginTransaction()
                .replace(R.id.fragmentContainer, PersonalInformationFragment())
                .addToBackStack(null)
                .commit()
        }

        view.findViewById<View>(R.id.btnViewAllFields).setOnClickListener {
            parentFragmentManager.beginTransaction()
                .replace(R.id.fragmentContainer, FarmInformationFragment())
                .addToBackStack(null)
                .commit()
        }

        // REAL LOGOUT LOGIC
        view.findViewById<View>(R.id.btnLogout).setOnClickListener {
            parentFragmentManager.beginTransaction()
                .replace(R.id.fragmentContainer, LogoutConfirmationFragment())
                .addToBackStack(null)
                .commit()
        }
    }

    private fun loadCentralData() {
        val user = sessionManager.getUserDetails()

        // Sync local session data to Central Brain (AppViewModel)
        appViewModel.syncProfile(
            name = user.name,
            location = user.location,
            phone = user.phone,
            email = user.email,
            profileImage = user.profileImage
        )

        // Use local state only until the authenticated profile response arrives.
        appViewModel.farmProfiles.observe(viewLifecycleOwner) { profiles ->
            if (profileViewModel.mainProfileData.value != null) return@observe
            var totalAcres = 0.0
            profiles.forEach { 
                totalAcres += it.landSize.toDoubleOrNull() ?: 0.0
            }
            tvStatAcres.text = String.format("%.1f", totalAcres)
            tvStatFields.text = profiles.size.toString()
            tvStatCrops.text = "0"
        }

        if (profileViewModel.mainProfileData.value == null) {
            tvStatBookings.text = appViewModel.upcomingCount.value ?: "0"
        }
    }
}
