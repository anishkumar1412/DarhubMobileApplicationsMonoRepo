package com.darhub.darhubfarmer.ui.fragments.profile

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.fragment.app.Fragment
import com.darhub.darhubfarmer.R
import com.darhub.darhubfarmer.ui.auth.LoginActivity
import com.darhub.darhubfarmer.ui.home.MainActivity

class LogoutSuccessFragment : Fragment(R.layout.fragment_logout_success) {

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Hide Bottom Navigation in MainActivity
        (requireActivity() as? MainActivity)?.setBottomNavVisibility(false)

        // Prevent the user from navigating back into the app using the system back button
        requireActivity().onBackPressedDispatcher.addCallback(viewLifecycleOwner, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                // Exit app if back is pressed on Logout Success
                requireActivity().finishAffinity()
            }
        })

        view.findViewById<View>(R.id.btnLoginAgain).setOnClickListener {
            try {
                val intent = Intent(requireActivity(), LoginActivity::class.java)
                intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                startActivity(intent)
                requireActivity().finish()
            } catch (e: Exception) {
                Toast.makeText(requireContext(), "Error returning to login", Toast.LENGTH_SHORT).show()
            }
        }

        view.findViewById<View>(R.id.btnExit).setOnClickListener {
            requireActivity().finishAffinity()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        // If the fragment is ever destroyed without the activity finishing (unlikely here),
        // we might want to restore the nav bar, but here logout is terminal.
    }
}
