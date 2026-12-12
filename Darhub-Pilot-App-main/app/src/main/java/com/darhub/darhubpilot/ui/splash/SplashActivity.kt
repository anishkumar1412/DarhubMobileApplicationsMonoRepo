package com.darhub.darhubpilot.ui.splash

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
import com.darhub.darhubpilot.R
import com.darhub.darhubpilot.data.auth.Auth
import com.darhub.darhubpilot.data.auth.RestoreResult
import com.darhub.darhubpilot.ui.auth.LoginActivity
import com.darhub.darhubpilot.ui.home.MainActivity
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/**
 * The single gate between "starting up" and the app. While the logo animates, the saved session is
 * restored (refreshing the token and calling the Me API if needed). Only when BOTH the animation and
 * the restore have finished does the app show either the login screen or the main screen, so there is no flicker
 * between the two.
 */
class SplashActivity : AppCompatActivity() {

    private var animationFinished = false
    private var restoreResult: RestoreResult? = null
    private var navigated = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_splash)

        lifecycleScope.launch {
            // Bounded wait: a dead network must not keep the pilot on the splash screen forever.
            restoreResult = withTimeoutOrNull(RESTORE_TIMEOUT_MS) { Auth.repository.restoreSession() }
                ?: if (Auth.tokenManager.hasValidSession()) RestoreResult.Offline else RestoreResult.NotAuthenticated
            navigateWhenReady()
        }

        // 1. Initialize Views (UPDATED IDs)
        val shutter = findViewById<View>(R.id.ivShutter)
        val logoText = findViewById<View>(R.id.ivLogoText)
        val tagline = findViewById<View>(R.id.tvTagline)

        // 2. Prepare Animations
        val rotate = ObjectAnimator.ofFloat(shutter, "rotation", 0f, 360f)
        val scaleX = ObjectAnimator.ofFloat(shutter, "scaleX", 0.5f, 1f)
        val scaleY = ObjectAnimator.ofFloat(shutter, "scaleY", 0.5f, 1f)
        val fadeInText = ObjectAnimator.ofFloat(logoText, "alpha", 0f, 1f)
        val moveText = ObjectAnimator.ofFloat(logoText, "translationY", 50f, 0f)
        val fadeInTag = ObjectAnimator.ofFloat(tagline, "alpha", 0f, 1f)

        // 3. Play Sequence
        val animatorSet = AnimatorSet()
        animatorSet.duration = 1500
        animatorSet.interpolator = OvershootInterpolator()

        animatorSet.play(rotate).with(scaleX).with(scaleY)
        animatorSet.play(fadeInText).with(moveText).after(500)
        animatorSet.play(fadeInTag).after(1000)

        animatorSet.start()

        // 4. Navigate once the animation is done (and the session has been resolved)
        animatorSet.addListener(object : AnimatorListenerAdapter() {
            override fun onAnimationEnd(animation: Animator) {
                shutter.postDelayed({
                    animationFinished = true
                    navigateWhenReady()
                }, 500)
            }
        })
    }

    private fun navigateWhenReady() {
        val result = restoreResult
        if (navigated || !animationFinished || result == null) return
        navigated = true

        val target = when (result) {
            // Offline: a session exists but the backend could not be reached; let the pilot in.
            is RestoreResult.Authenticated, RestoreResult.Offline -> MainActivity::class.java
            RestoreResult.NotAuthenticated -> LoginActivity::class.java
        }
        startActivity(Intent(this, target))
        finish()
    }

    private companion object {
        const val RESTORE_TIMEOUT_MS = 10_000L
    }
}
