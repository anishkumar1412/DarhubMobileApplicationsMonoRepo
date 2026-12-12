package com.darhub.darhubpilot.ui.fragments

import android.os.Bundle
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import android.view.View
import android.widget.TextView
import androidx.activity.OnBackPressedCallback
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentManager
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding
import com.darhub.darhubpilot.R
import com.darhub.darhubpilot.ui.home.MainActivity
import com.darhub.darhubpilot.data.auth.Auth
import com.darhub.darhubpilot.utils.SessionManager

class LogoutConfirmationFragment : Fragment(R.layout.fragment_logout_confirmation) {

    private lateinit var sessionManager: SessionManager

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        sessionManager = SessionManager(requireContext())

        // Edge-to-edge fix
        val header = view.findViewById<View>(R.id.layoutHeaderLogoutConfirmation)
        ViewCompat.setOnApplyWindowInsetsListener(header) { v, insets ->
            val statusBars = insets.getInsets(WindowInsetsCompat.Type.statusBars())
            v.updatePadding(top = statusBars.top)
            insets
        }

        // Hide Bottom Navigation during logout confirmation
        (requireActivity() as? MainActivity)?.setBottomNavVisibility(false)

        // Handle hardware back button to restore bottom nav
        requireActivity().onBackPressedDispatcher.addCallback(viewLifecycleOwner, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                (requireActivity() as? MainActivity)?.setBottomNavVisibility(true)
                parentFragmentManager.popBackStack()
            }
        })

        val user = sessionManager.getUserDetails()
        val userName = user[SessionManager.KEY_NAME] ?: ""
        val userEmail = user[SessionManager.KEY_EMAIL] ?: ""
        view.findViewById<TextView>(R.id.tvLoggedInUser).text = String.format("%s (%s)", userName, userEmail)

        view.findViewById<View>(R.id.btnBack).setOnClickListener {
            (requireActivity() as? MainActivity)?.setBottomNavVisibility(true)
            parentFragmentManager.popBackStack()
        }

        view.findViewById<View>(R.id.btnCancel).setOnClickListener {
            (requireActivity() as? MainActivity)?.setBottomNavVisibility(true)
            parentFragmentManager.popBackStack()
        }

        view.findViewById<View>(R.id.btnYesLogout).setOnClickListener {
            performLogout()
        }
    }

    private fun performLogout() {
        // 0. Tell the server this phone leaves the account (needs the session, so it comes first; never waits long)
        val app = requireContext().applicationContext
        viewLifecycleOwner.lifecycleScope.launch {
            kotlinx.coroutines.withTimeoutOrNull(3000) { com.darhub.darhubpilot.push.PushRegistrar.unregisterFromServer(app) }
            finishLogout(app)
        }
    }

    private fun finishLogout(app: android.content.Context) {
        // the FCM token is dropped here too, so nothing more arrives for this pilot on this phone
        com.darhub.darhubpilot.push.PushRegistrar.clearLocal(app)
        if (!isAdded) { Auth.repository.logout(); return }
        // 1. End the session: wipes the tokens and cached profile, so no protected call can use stale credentials
        Auth.repository.logout()
        
        // 2. Clear entire fragment backstack to prevent navigation back to the app
        parentFragmentManager.popBackStack(null, FragmentManager.POP_BACK_STACK_INCLUSIVE)

        // 3. Navigate to Success Screen
        parentFragmentManager.beginTransaction()
            .replace(R.id.fragment_container, LogoutSuccessFragment())
            .commit()
    }
}
