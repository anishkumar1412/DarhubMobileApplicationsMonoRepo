package com.darhub.darhubfarmer.ui.home

import android.content.Intent
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.result.contract.ActivityResultContracts
import androidx.lifecycle.lifecycleScope
import com.darhub.darhubfarmer.notifications.NotificationRepository
import com.darhub.darhubfarmer.notifications.NotificationsFragment
import com.darhub.darhubfarmer.push.PushRegistrar
import com.darhub.darhubfarmer.push.PushTarget
import android.os.Bundle
import androidx.activity.OnBackPressedCallback
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentManager
import com.darhub.darhubfarmer.R
import com.darhub.darhubfarmer.databinding.ActivityMainBinding
import com.darhub.darhubfarmer.ui.home.booking.BookFragment
import com.darhub.darhubfarmer.ui.fragments.DashboardFragment
import com.darhub.darhubfarmer.ui.fragments.HomeFragment
import com.darhub.darhubfarmer.ui.fragments.orders.OrdersFragment
import com.darhub.darhubfarmer.ui.fragments.profile.ProfileFragment

/**
 * Primary host activity for the Darhub Farmer application.
 * Manages Bottom Navigation state, fragment transitions, and secure back-stack behavior.
 */
class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding

    // Tracks navigation history to support intuitive tab-reversal via the back button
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
        intent?.removeExtra(com.darhub.darhubfarmer.push.PushIntents.EXTRA_NOTIFICATION_ID)
        intent?.removeExtra(com.darhub.darhubfarmer.push.PushIntents.EXTRA_SCREEN)
    }

    /** Maps the `screen` the server put in a notification to one of the app's tabs. */
    fun openPushTarget(screen: String?, @Suppress("UNUSED_PARAMETER") bookingId: String?) {
        val tab = when (screen) {
            "BOOKING", "ORDERS" -> R.id.nav_orders
            else -> null
        }
        supportFragmentManager.popBackStack(null, FragmentManager.POP_BACK_STACK_INCLUSIVE)
        if (tab != null) binding.bottomNavigationView.selectedItemId = tab
    }

    /** The notification list (opened from the bell). */
    fun openNotifications() {
        supportFragmentManager.beginTransaction()
            .replace(R.id.fragmentContainer, NotificationsFragment())
            .addToBackStack("notifications")
            .commit()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Never show the app without a session (e.g. restored after the process died, or tokens could not be read)
        if (!com.darhub.darhubfarmer.utils.SessionManager(this).isLoggedIn()) {
            startActivity(
                Intent(this, com.darhub.darhubfarmer.ui.auth.LoginActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
            )
            finish()
            return
        }

        // Enforce modern Edge-to-Edge UI styling (API 35+) using the official brand color
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(
                ContextCompat.getColor(this, R.color.brand_dark_blue)
            )
        )

        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupWindowInsets()
        setupBackButtonBehavior()
        setupBottomNavigation()

        // Initialize the default routing state
        if (savedInstanceState == null) {
            loadFragment(HomeFragment())
        }

        setupPush()
    }

    /**
     * Dynamically adjusts the layout to prevent collision with System Tools (Status Bar & Gesture Navigation).
     */
    private fun setupWindowInsets() {
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { _, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())

            // FIX: Pushes ALL fragments down so the custom toolbar NEVER collides with the battery/time icons
            binding.fragmentContainer.updatePadding(top = systemBars.top)

            // Pushes the bottom navigation up so it doesn't collide with the system gesture line
            binding.bottomNavigationView.updatePadding(bottom = systemBars.bottom)

            insets
        }
    }

    /**
     * Initializes the listener for the BottomNavigationView and handles history tracking.
     */
    private fun setupBottomNavigation() {
        binding.bottomNavigationView.setOnItemSelectedListener { item ->
            // Prevent redundant fragment reloads if the active tab is tapped again
            if (binding.bottomNavigationView.selectedItemId == item.itemId) {
                return@setOnItemSelectedListener true
            }

            // Record the previous tab to history (unless we are actively reversing history)
            if (!isPoppingBackStack) {
                tabHistory.addLast(binding.bottomNavigationView.selectedItemId)
            }

            when (item.itemId) {
                R.id.nav_home -> {
                    loadFragment(HomeFragment())
                    true
                }
                R.id.nav_book -> {
                    loadFragment(BookFragment())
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
     * Executes the fragment transaction.
     * Clears existing deep-linked back-stacks to prevent cross-tab contamination.
     */
    private fun loadFragment(fragment: Fragment) {
        // Instant replacement for maximum speed
        supportFragmentManager.beginTransaction()
            .replace(R.id.fragmentContainer, fragment)
            .commit()
    }

    /**
     * Controls the visibility of the bottom navigation bar.
     */
    fun setBottomNavVisibility(visible: Boolean) {
        if (::binding.isInitialized) {
            binding.bottomNavigationView.visibility = if (visible) android.view.View.VISIBLE else android.view.View.GONE
        }
    }

    // ==========================================
    // Back Navigation Strategy
    // ==========================================

    private fun setupBackButtonBehavior() {
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (supportFragmentManager.backStackEntryCount > 0) {
                    supportFragmentManager.popBackStack()
                } else if (tabHistory.isNotEmpty()) {
                    val previousTabId = tabHistory.removeLast()
                    isPoppingBackStack = true
                    binding.bottomNavigationView.selectedItemId = previousTabId
                    isPoppingBackStack = false
                } else {
                    showExitConfirmationDialog()
                }
            }
        })
    }

    private fun showExitConfirmationDialog() {
        AlertDialog.Builder(this)
            .setTitle(getString(R.string.app_name))
            .setMessage("Are you sure you want to exit?")
            .setPositiveButton("Exit") { _, _ ->
                moveTaskToBack(true)
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
}