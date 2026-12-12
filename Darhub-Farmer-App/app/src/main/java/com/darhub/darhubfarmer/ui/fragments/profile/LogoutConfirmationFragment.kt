package com.darhub.darhubfarmer.ui.fragments.profile

import android.os.Bundle
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import android.view.View
import android.widget.TextView
import androidx.fragment.app.Fragment
import com.darhub.darhubfarmer.R
import com.darhub.darhubfarmer.ui.home.MainActivity
import com.darhub.darhubfarmer.utils.SessionManager

class LogoutConfirmationFragment : Fragment(R.layout.fragment_logout_confirmation) {

    private lateinit var sessionManager: SessionManager

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        sessionManager = SessionManager(requireContext())

        // Hide Bottom Navigation during logout confirmation
        (requireActivity() as? MainActivity)?.setBottomNavVisibility(false)

        // Handle hardware back button to restore bottom nav
        requireActivity().onBackPressedDispatcher.addCallback(viewLifecycleOwner, object : androidx.activity.OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                (requireActivity() as? MainActivity)?.setBottomNavVisibility(true)
                parentFragmentManager.popBackStack()
            }
        })

        val user = sessionManager.getUserDetails()
        view.findViewById<TextView>(R.id.tvLoggedInUser).text = String.format("%s (%s)", user.name, user.email)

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
            kotlinx.coroutines.withTimeoutOrNull(3000) { com.darhub.darhubfarmer.push.PushRegistrar.unregisterFromServer(app) }
            finishLogout()
        }
    }

    private fun finishLogout() {
        if (!isAdded) { sessionManager.logoutUser(); return }
        // 1. Clear session
        sessionManager.logoutUser()
        
        // 2. Clear entire fragment backstack to prevent navigation back to the app
        parentFragmentManager.popBackStack(null, androidx.fragment.app.FragmentManager.POP_BACK_STACK_INCLUSIVE)

        // 3. Navigate to Success Screen
        parentFragmentManager.beginTransaction()
            .replace(R.id.fragmentContainer, LogoutSuccessFragment())
            .commit()
    }
}
