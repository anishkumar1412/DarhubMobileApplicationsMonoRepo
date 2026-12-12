package com.darhub.darhubfarmer.ui.splash

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.AnimatorSet
import android.animation.ObjectAnimator
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.view.animation.OvershootInterpolator
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.darhub.darhubfarmer.data.auth.JwtUtils
import com.darhub.darhubfarmer.data.network.RetrofitClient
import com.darhub.darhubfarmer.ui.common.ServerDialogs
import kotlinx.coroutines.launch
import java.io.IOException
import com.darhub.darhubfarmer.R
import com.darhub.darhubfarmer.data.repository.MainRepository
import com.darhub.darhubfarmer.ui.auth.LoginActivity
import com.darhub.darhubfarmer.ui.home.MainActivity
import com.darhub.darhubfarmer.utils.SessionManager

/**
 * Initial launch screen responsible for displaying branding animations
 * and determining the appropriate navigation route based on session state.
 */
class SplashActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_splash)

        initializeAndStartAnimations()
    }

    /**
     * Configures and executes the introductory branding animations.
     */
    private fun initializeAndStartAnimations() {
        val shutter = findViewById<View>(R.id.ivShutter)
        val logoText = findViewById<View>(R.id.ivLogoText)
        val tagline = findViewById<View>(R.id.tvTagline)

        val rotate = ObjectAnimator.ofFloat(shutter, "rotation", 0f, 360f)
        val scaleX = ObjectAnimator.ofFloat(shutter, "scaleX", 0.5f, 1f)
        val scaleY = ObjectAnimator.ofFloat(shutter, "scaleY", 0.5f, 1f)
        val fadeInText = ObjectAnimator.ofFloat(logoText, "alpha", 0f, 1f)
        val moveText = ObjectAnimator.ofFloat(logoText, "translationY", 50f, 0f)
        val fadeInTag = ObjectAnimator.ofFloat(tagline, "alpha", 0f, 1f)

        val animatorSet = AnimatorSet().apply {
            duration = 1500
            interpolator = OvershootInterpolator()
            play(rotate).with(scaleX).with(scaleY)
            play(fadeInText).with(moveText).after(500)
            play(fadeInTag).after(1000)
        }

        animatorSet.addListener(object : AnimatorListenerAdapter() {
            override fun onAnimationEnd(animation: Animator) {
                if (!isFinishing) {
                    handleSessionRouting()
                }
            }
        })

        animatorSet.start()
    }

    /**
     * Decides where to go from the stored session: no usable tokens -> login; otherwise the token is verified
     * with the server (GET /api/user/me) before the app opens, so a dead session never reaches the home screen.
     */
    private fun handleSessionRouting() {
        val sessionManager = SessionManager(this)

        if (!sessionManager.isLoggedIn()) {
            sessionManager.logoutUser() // clear any half-written state
            goToLogin(expired = false)
            return
        }

        // The refresh token is the last resort: once it has expired nothing can renew the session
        if (JwtUtils.isExpired(sessionManager.getRefreshToken(), System.currentTimeMillis(), skewMillis = 0)) {
            sessionManager.logoutUser()
            goToLogin(expired = true)
            return
        }

        verifySession(sessionManager)
    }

    private fun verifySession(sessionManager: SessionManager) {
        lifecycleScope.launch {
            try {
                // AuthInterceptor attaches the access token; TokenAuthenticator renews it on 401.
                val response = RetrofitClient.apiService.getMe()
                val code = response.code()
                when {
                    response.isSuccessful && response.body()?.success == true -> {
                        response.body()?.user?.let {
                            sessionManager.updateFromMeUser(it)
                            val profile = it.profile
                            MainRepository.apply {
                                currentFarmerFirstName = profile?.firstName ?: it.firstName ?: ""
                                currentFarmerLastName = profile?.lastName ?: it.lastName ?: ""
                                currentFarmerPhone = it.mobileNumber ?: ""
                            }
                        }
                        startActivity(Intent(this@SplashActivity, MainActivity::class.java))
                        finish()
                    }
                    // The server rejected the token and a refresh could not save it
                    code == 401 || code == 403 -> {
                        sessionManager.logoutUser()
                        goToLogin(expired = true)
                    }
                    // The server answered but is failing: do not open the app on a session we could not confirm
                    else -> showUnreachable(sessionManager, serverTrouble = true)
                }
            } catch (_: IOException) {
                showUnreachable(sessionManager, serverTrouble = false)
            } catch (_: Exception) {
                showUnreachable(sessionManager, serverTrouble = true)
            }
        }
    }

    private fun showUnreachable(sessionManager: SessionManager, serverTrouble: Boolean) {
        // If a failed refresh already ended the session while we waited, the answer is login, not a dialog
        if (!sessionManager.isLoggedIn()) {
            goToLogin(expired = true)
            return
        }
        ServerDialogs.showUnreachable(
            activity = this,
            serverTrouble = serverTrouble,
            onRetry = { verifySession(sessionManager) },
            onClose = { finishAffinity() }
        )
    }

    private fun goToLogin(expired: Boolean) {
        startActivity(Intent(this, LoginActivity::class.java).putExtra(LoginActivity.EXTRA_SESSION_EXPIRED, expired))
        finish()
    }
}
