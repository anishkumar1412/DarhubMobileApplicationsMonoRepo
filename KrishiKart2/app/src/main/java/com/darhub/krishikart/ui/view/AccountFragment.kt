package com.darhub.krishikart.ui.view

import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import com.darhub.krishikart.R
import com.darhub.krishikart.ui.auth.LoginActivity
import com.darhub.krishikart.ui.util.SessionManager
import com.darhub.krishikart.ui.viewmodel.AppViewModel
import com.darhub.krishikart.ui.viewmodel.MainViewModel
import com.darhub.krishikart.ui.viewmodel.ProfileViewModel
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.imageview.ShapeableImageView
import java.io.File
import java.io.FileOutputStream

/**
 * AccountFragment: Displays user profile and account settings.
 */
class AccountFragment : Fragment(R.layout.fragment_account) {

    private val mainViewModel: MainViewModel by activityViewModels()
    private val appViewModel: AppViewModel by activityViewModels()
    private val profileViewModel: ProfileViewModel by viewModels()
    private lateinit var sessionManager: SessionManager

    private val pickGalleryLauncher = registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        uri?.let { handleSelectedImageUri(it) }
    }

    private val takePhotoLauncher = registerForActivityResult(ActivityResultContracts.TakePicturePreview()) { bitmap: Bitmap? ->
        bitmap?.let {
            val uri = saveBitmapToCacheUri(it)
            uri?.let { imageUri -> handleSelectedImageUri(imageUri) }
        }
    }

    // Profile Header Views
    private lateinit var tvProfileName: TextView
    private lateinit var tvProfilePhone: TextView
    private lateinit var tvProfileEmail: TextView
    private lateinit var ivProfileAvatar: ShapeableImageView

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Initialize SessionManager
        sessionManager = SessionManager(requireContext())

        initViews(view)
        setupMenus(view)
        setupClickListeners(view)
        setupObservers()
        loadUserData()

        // Fetch Alkab Backend Combined Profile
        val userId = sessionManager.getUserId()
        profileViewModel.fetchCombinedProfile(userId)
    }

    override fun onResume() {
        super.onResume()
        if (::sessionManager.isInitialized) {
            val userId = sessionManager.getUserId()
            profileViewModel.fetchCombinedProfile(userId)
        }
    }

    private fun initViews(view: View) {
        tvProfileName = view.findViewById(R.id.tvProfileName)
        tvProfilePhone = view.findViewById(R.id.tvProfilePhone)
        tvProfileEmail = view.findViewById(R.id.tvProfileEmail)
        ivProfileAvatar = view.findViewById(R.id.ivProfileAvatar)
    }

    private fun setupObservers() {
        appViewModel.farmerProfileImage.observe(viewLifecycleOwner) { uriStr ->
            if (!uriStr.isNullOrBlank()) {
                try {
                    ivProfileAvatar.setImageURI(Uri.parse(uriStr))
                } catch (e: Exception) {
                    ivProfileAvatar.setImageResource(R.drawable.person_1)
                }
            }
        }

        // Observe real backend profile from Alkab API
        profileViewModel.apiPersonalDetail.observe(viewLifecycleOwner) { personal ->
            if (personal != null) {
                personal.fullName?.let { if (it.isNotBlank()) tvProfileName.text = it }
                personal.mobileNumber?.let { if (it.isNotBlank()) tvProfilePhone.text = it }
                personal.emailAddress?.let { if (it.isNotBlank()) tvProfileEmail.text = it }
            }
        }

        profileViewModel.error.observe(viewLifecycleOwner) { errorMsg ->
            if (!errorMsg.isNullOrBlank()) {
                // Ignore silent fetch errors, but log if needed
            }
        }
    }

    /**
     * Configures the reusable menu items with their specific icons, titles, and subtitles.
     */
    private fun setupMenus(view: View) {
        // Personal Info
        val menuPersonalInfo = view.findViewById<View>(R.id.menuPersonalInfo)
        configureMenu(menuPersonalInfo, R.drawable.ic_person, R.string.menu_personal_info, R.string.menu_personal_info_sub)
        menuPersonalInfo.setOnClickListener {
            findNavController().navigate(R.id.action_accountFragment_to_personalInformationFragment)
        }

        // Address
        val menuAddress = view.findViewById<View>(R.id.menuAddress)
        configureMenu(menuAddress, R.drawable.ic_location_pin, R.string.menu_address_mgmt, R.string.menu_address_mgmt_sub)
        menuAddress.setOnClickListener {
            findNavController().navigate(R.id.action_accountFragment_to_addressManagementFragment)
        }

        // Bank
        val menuBank = view.findViewById<View>(R.id.menuBank)
        configureMenu(menuBank, R.drawable.ic_wallet, R.string.menu_bank_payment, R.string.menu_bank_payment_sub)
        menuBank.setOnClickListener {
            findNavController().navigate(R.id.action_accountFragment_to_bankPaymentDetailsFragment)
        }

        // Notifications
        val menuNotifications = view.findViewById<View>(R.id.menuNotifications)
        configureMenu(menuNotifications, R.drawable.ic_notification, R.string.menu_notifications, R.string.menu_notifications_sub)
        menuNotifications.setOnClickListener {
            findNavController().navigate(R.id.action_accountFragment_to_notificationPreferencesFragment)
        }

        // Language
        val langMenu = view.findViewById<View>(R.id.menuLanguage)
        configureMenu(langMenu, R.drawable.ic_language, R.string.menu_language, R.string.menu_language_sub)
        val tvMenuValue = langMenu.findViewById<TextView>(R.id.tvMenuValue)
        tvMenuValue.visibility = View.VISIBLE
        tvMenuValue.text = "English"

        langMenu.setOnClickListener {
            findNavController().navigate(R.id.action_accountFragment_to_languageSelectionFragment)
        }

        // Privacy
        val menuPrivacy = view.findViewById<View>(R.id.menuPrivacy)
        configureMenu(menuPrivacy, R.drawable.ic_shield, R.string.menu_privacy, R.string.menu_privacy_sub)
        menuPrivacy.setOnClickListener {
            findNavController().navigate(R.id.action_accountFragment_to_privacySecurityFragment)
        }

        // Support section
        val menuHelpCenter = view.findViewById<View>(R.id.menuHelpCenter)
        configureMenu(menuHelpCenter, R.drawable.ic_headset, R.string.menu_help_center, R.string.menu_help_center_sub)
        menuHelpCenter.setOnClickListener {
            findNavController().navigate(R.id.action_accountFragment_to_helpCenterFragment)
        }

        val menuContactSupport = view.findViewById<View>(R.id.menuContactSupport)
        configureMenu(menuContactSupport, R.drawable.ic_chat, R.string.menu_contact_support, R.string.menu_contact_support_sub)
        menuContactSupport.setOnClickListener {
            findNavController().navigate(R.id.action_accountFragment_to_contactSupportFragment)
        }

        val menuAboutUs = view.findViewById<View>(R.id.menuAboutUs)
        configureMenu(menuAboutUs, R.drawable.ic_info, R.string.menu_about_us, R.string.menu_about_us_sub)
        menuAboutUs.setOnClickListener {
            findNavController().navigate(R.id.action_accountFragment_to_aboutUsFragment)
        }
    }

    private fun configureMenu(menuView: View, iconRes: Int, titleRes: Int, subtitleRes: Int) {
        menuView.findViewById<ImageView>(R.id.ivMenuIcon).setImageResource(iconRes)
        menuView.findViewById<TextView>(R.id.tvMenuTitle).setText(titleRes)
        menuView.findViewById<TextView>(R.id.tvMenuSubtitle).setText(subtitleRes)
    }

    private fun setupClickListeners(view: View) {
        val photoClickListener = View.OnClickListener {
            showPhotoOptionsDialog()
        }
        view.findViewById<View>(R.id.btnEditAvatar)?.setOnClickListener(photoClickListener)
        view.findViewById<View>(R.id.layoutAvatar)?.setOnClickListener(photoClickListener)
        ivProfileAvatar.setOnClickListener(photoClickListener)

        view.findViewById<View>(R.id.btnEditProfile).setOnClickListener {
            findNavController().navigate(R.id.action_accountFragment_to_personalInformationFragment)
        }

        // LOGOUT LOGIC
        view.findViewById<View>(R.id.btnLogout).setOnClickListener {
            Toast.makeText(requireContext(), "Logged out successfully", Toast.LENGTH_SHORT).show()
            sessionManager.logoutUser()
            
            // Redirect to LoginActivity and clear task stack
            val intent = Intent(requireContext(), LoginActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(intent)
        }
    }

    private fun showPhotoOptionsDialog() {
        val options = arrayOf("🖼️ Choose from Gallery", "📷 Take Photo with Camera")
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Profile Photo")
            .setItems(options) { dialog, which ->
                when (which) {
                    0 -> pickGalleryLauncher.launch("image/*")
                    1 -> takePhotoLauncher.launch(null)
                }
                dialog.dismiss()
            }
            .show()
    }

    private fun saveBitmapToCacheUri(bitmap: Bitmap): Uri? {
        return try {
            val imagesFolder = File(requireContext().filesDir, "profile_images")
            if (!imagesFolder.exists()) {
                imagesFolder.mkdirs()
            }
            val imageFile = File(imagesFolder, "avatar_${System.currentTimeMillis()}.jpg")
            val stream = FileOutputStream(imageFile)
            bitmap.compress(Bitmap.CompressFormat.JPEG, 90, stream)
            stream.flush()
            stream.close()
            Uri.fromFile(imageFile)
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    private fun handleSelectedImageUri(uri: Uri) {
        ivProfileAvatar.setImageURI(uri)
        sessionManager.saveProfileImage(uri.toString())
        
        // Sync to central ViewModel so image updates everywhere in real-time
        val user = sessionManager.getUserDetails()
        appViewModel.syncProfile(user.name, user.location, user.phone, user.email, uri.toString())
        Toast.makeText(requireContext(), "Profile photo updated!", Toast.LENGTH_SHORT).show()
    }

    private fun loadUserData() {
        val user = sessionManager.getUserDetails()

        tvProfileName.text = user.name.ifEmpty { getString(R.string.default_user_name) }
        tvProfilePhone.text = user.phone.ifEmpty { getString(R.string.unknown_number) }
        tvProfileEmail.text = user.email.ifEmpty { "no-email@darhub.com" }

        user.profileImage?.let {
            if (it.isNotEmpty()) {
                try {
                    val uri = Uri.parse(it)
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

    private fun showToast(featureName: String) {
        Toast.makeText(requireContext(), "$featureName coming soon!", Toast.LENGTH_SHORT).show()
    }
}
