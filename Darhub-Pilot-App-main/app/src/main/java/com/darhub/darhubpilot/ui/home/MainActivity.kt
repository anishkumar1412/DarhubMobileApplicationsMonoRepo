package com.darhub.darhubpilot.ui.home

import android.content.Intent
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.result.contract.ActivityResultContracts
import androidx.lifecycle.lifecycleScope
import com.darhub.darhubpilot.notifications.NotificationRepository
import com.darhub.darhubpilot.notifications.NotificationsFragment
import com.darhub.darhubpilot.push.PushRegistrar
import com.darhub.darhubpilot.push.PushTarget
import android.os.Bundle
import android.view.View
import androidx.activity.OnBackPressedCallback
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding
import androidx.core.view.updateLayoutParams
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.darhub.darhubpilot.data.auth.Auth
import com.darhub.darhubpilot.data.auth.SessionEvents
import com.darhub.darhubpilot.ui.auth.LoginActivity
import kotlinx.coroutines.launch
import com.darhub.darhubpilot.R
import com.darhub.darhubpilot.ui.fragments.DashboardFragment
import com.darhub.darhubpilot.ui.fragments.HomeFragment
import com.darhub.darhubpilot.ui.fragments.OrdersFragment
import com.darhub.darhubpilot.ui.fragments.ProfileFragment
import com.darhub.darhubpilot.ui.fragments.RequestFragment
import com.google.android.material.bottomnavigation.BottomNavigationView

class MainActivity : AppCompatActivity() {

    private lateinit var bottomNav: BottomNavigationView

    override fun onStart() {
        super.onStart()
        // If the session ended while the app was in the background (the event had no listener),
        // the tokens are already gone: don't keep showing the authenticated screens.
        if (!Auth.tokenManager.hasStoredSession()) redirectToLogin(sessionExpired = true)
    }

    private fun redirectToLogin(sessionExpired: Boolean) {
        startActivity(
            Intent(this, LoginActivity::class.java)
                .putExtra(LoginActivity.EXTRA_SESSION_EXPIRED, sessionExpired)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        )
        finish()
    }

    // --- MEMORY STACK: Remembers the order of tabs visited ---
    private val tabHistory = ArrayDeque<Int>()
    private var isPoppingBackStack = false

    // ── Push notifications ──────────────────────────────────────────────────
    // Android 13+ asks the user once for permission to show notifications; the token is registered either way
    private val notificationPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { PushRegistrar.sync(this) }

    private fun setupPush() {
        val asked = getSharedPreferences("darhub_push", MODE_PRIVATE)
        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED &&
            !asked.getBoolean("permission_asked", false)
        ) {
            asked.edit().putBoolean("permission_asked", true).apply()
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            PushRegistrar.sync(this)
        }
        handlePushIntent(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handlePushIntent(intent)
    }

    /** The app was opened by tapping a notification: mark it read and go to the screen it is about. */
    private fun handlePushIntent(intent: Intent?) {
        val target = PushTarget.from(intent) ?: return
        target.markRead(lifecycleScope, NotificationRepository())
        openPushTarget(target.screen, target.bookingId)
        // handled: a rotation or recreate must not replay it
        intent?.removeExtra(com.darhub.darhubpilot.push.PushIntents.EXTRA_NOTIFICATION_ID)
        intent?.removeExtra(com.darhub.darhubpilot.push.PushIntents.EXTRA_SCREEN)
    }

    /** Maps the `screen` the server put in a notification to one of the app's tabs. */
    fun openPushTarget(screen: String?, @Suppress("UNUSED_PARAMETER") bookingId: String?) {
        val tab = when (screen) {
            "REQUESTS" -> R.id.nav_request
            "ORDERS", "BOOKING" -> R.id.nav_orders
            else -> null
        }
        supportFragmentManager.popBackStack(null, FragmentManager.POP_BACK_STACK_INCLUSIVE)
        if (tab != null) bottomNav.selectedItemId = tab
    }

    /** The notification list (opened from the bell). */
    fun openNotifications() {
        supportFragmentManager.beginTransaction()
            .replace(R.id.fragment_container, NotificationsFragment())
            .addToBackStack("notifications")
            .commit()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // --- API 35 FIX: Enable Edge-to-Edge with Custom Color ---
        // Ensure you copy @color/brand_dark_blue from the Farmer app's colors.xml!
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(
                ContextCompat.getColor(this, R.color.brand_dark_blue)
            )
        )

        setContentView(R.layout.activity_main)

        // Initialize Navigation Bar
        bottomNav = findViewById(R.id.bottom_navigation)

        // When the login session ends (refresh token rejected/expired) go straight back to login.
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                SessionEvents.expired.collect { redirectToLogin(sessionExpired = true) }
            }
        }

        // --- UI POLISH: Auto-adjust for system bars (API 35 Edge-to-Edge Fix) ---
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { _, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            
            // Pushes fragments down so they don't hide behind the status bar
            findViewById<View>(R.id.fragment_container).updatePadding(top = systemBars.top)
            // the fetch loader sits just below the status bar, not behind it
            findViewById<View>(R.id.fetchLoader).updateLayoutParams<androidx.constraintlayout.widget.ConstraintLayout.LayoutParams> { topMargin = systemBars.top }
            findViewById<View>(R.id.fetchSpinner).updateLayoutParams<androidx.constraintlayout.widget.ConstraintLayout.LayoutParams> { topMargin = systemBars.top }
            
            // Pushes the bottom nav up so it doesn't overlap with the system gesture bar
            bottomNav.updatePadding(bottom = systemBars.bottom)

            insets
        }

        // Handle the Physical/Gesture Back Button
        setupBackButtonBehavior()

        // Load the Default Screen (Home) ONLY on the first load to prevent overlap
        if (savedInstanceState == null) {
            loadFragment(HomeFragment())
        }
        bottomNav.post { setupPush() }   // after the tab listener below is attached, so a notification tap can switch tabs

        // Handle Navigation Clicks
        bottomNav.setOnItemSelectedListener { item ->
            // Prevent reloading the fragment if the user taps the active tab
            if (bottomNav.selectedItemId == item.itemId) {
                return@setOnItemSelectedListener true
            }

            // Save the CURRENT tab to history before we transition to the NEW tab
            // (Skip this if the transition is caused by the back button)
            if (!isPoppingBackStack) {
                tabHistory.addLast(bottomNav.selectedItemId)
            }

            when (item.itemId) {
                R.id.nav_home -> {
                    loadFragment(HomeFragment())
                    true
                }
                R.id.nav_request -> {
                    loadFragment(RequestFragment())
                    true
                }
                R.id.nav_orders -> {
                    loadFragment(OrdersFragment())
                    true
                }
                R.id.nav_dashboard -> {
                    loadFragment(DashboardFragment())
                    true
                }
                R.id.nav_profile -> {
                    loadFragment(ProfileFragment())
                    true
                }
                else -> false
            }
        }
    }

    /**
     * Replaces the current fragment in the container.
     * Clears any deep-linked screens (like Order Details) to prevent overlap bugs.
     */
    private fun loadFragment(fragment: Fragment) {
        // CRITICAL FIX: Clear the back stack before switching root tabs.
        // This prevents deep screens like "Order Details" from haunting other tabs!
        supportFragmentManager.popBackStack(null, FragmentManager.POP_BACK_STACK_INCLUSIVE)

        supportFragmentManager.beginTransaction()
            .replace(R.id.fragment_container, fragment)
            .commit()
    }

    /**
     * Navigates to a sub-screen (Fragment) and adds it to the back stack.
     * This allows the user to use the back button to return to the previous screen.
     */
    fun replaceFragment(fragment: Fragment, addToBackStack: Boolean = true, backStackName: String? = null) {
        val transaction = supportFragmentManager.beginTransaction()
            .replace(R.id.fragment_container, fragment)
        
        if (addToBackStack) {
            transaction.addToBackStack(backStackName)
        }
        
        transaction.commit()
    }

    // ==========================================
    // REGION: Back Navigation & Exit Dialog
    // ==========================================

    fun setBottomNavVisibility(isVisible: Boolean) {
        bottomNav.visibility = if (isVisible) View.VISIBLE else View.GONE
    }

    private fun setupBackButtonBehavior() {
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {

                // 1. FIRST CHECK: Are we deep inside a screen? (e.g., Order Details)
                if (supportFragmentManager.backStackEntryCount > 0) {
                    // Pop the deep screen and return to the root tab
                    supportFragmentManager.popBackStack()
                }
                // 2. SECOND CHECK: Do we have Bottom Nav tab history?
                else if (tabHistory.isNotEmpty()) {
                    // Retrieve the previous tab ID
                    val previousTabId = tabHistory.removeLast()

                    // Set the flag to prevent adding this backward move to the forward history
                    isPoppingBackStack = true
                    bottomNav.selectedItemId = previousTabId
                    isPoppingBackStack = false
                }
                // 3. FINAL CHECK: History is empty (We are on the Home Tab).
                else {
                    showExitConfirmationDialog()
                }
            }
        })
    }

    /**
     * Shows a graceful exit dialog instead of abruptly closing the app.
     * Minimizes the app to the background to retain memory state.
     */
    private fun showExitConfirmationDialog() {
        AlertDialog.Builder(this)
            .setTitle(getString(R.string.app_name))
            .setMessage(getString(R.string.exit_confirmation_message))
            .setPositiveButton(getString(R.string.btn_exit)) { _, _ ->
                // Instead of finish() (which destroys the app completely),
                // we minimize it. Resuming from Recents is instant!
                moveTaskToBack(true)
            }
            .setNegativeButton(getString(R.string.btn_cancel), null)
            .show()
    }
}