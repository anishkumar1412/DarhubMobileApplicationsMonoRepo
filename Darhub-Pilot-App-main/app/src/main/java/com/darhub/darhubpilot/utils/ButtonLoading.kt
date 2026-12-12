package com.darhub.darhubpilot.utils

import android.content.res.ColorStateList
import android.graphics.Color
import android.widget.Button
import com.google.android.material.button.MaterialButton
import com.google.android.material.progressindicator.CircularProgressIndicatorSpec
import com.google.android.material.progressindicator.IndeterminateDrawable
import java.util.WeakHashMap

/**
 * Shows a spinner next to the button's text while something is in progress (sign-in, sign-up, ...), and ignores
 * taps meanwhile so a second request cannot be started. Call it again with false to restore the button.
 *
 *   button.showLoading(true, "Logging in...", "Login", slowText = "Starting the server, this can take up to a minute...")
 *
 * [slowText] replaces the text if the wait lasts longer than [slowAfterMs]: the server sleeps when idle and the first
 * request after that can take up to a minute, which would otherwise look like a frozen button.
 *
 * The button is made non-clickable rather than disabled, so the spinner and text keep their full colour.
 */
private val slowTimers = WeakHashMap<MaterialButton, Runnable>()

fun MaterialButton.showLoading(
    loading: Boolean,
    loadingText: CharSequence,
    idleText: CharSequence,
    slowText: CharSequence? = null,
    slowAfterMs: Long = 6_000
) {
    slowTimers.remove(this)?.let { removeCallbacks(it) }
    isClickable = !loading
    text = if (loading) loadingText else idleText
    if (loading && slowText != null) {
        val timer = Runnable { if (!isClickable) text = slowText }
        slowTimers[this] = timer
        postDelayed(timer, slowAfterMs)
    }
    if (!loading) {
        icon = null
        return
    }
    val dp = resources.displayMetrics.density
    val spec = CircularProgressIndicatorSpec(
        context, null, 0, com.google.android.material.R.style.Widget_Material3_CircularProgressIndicator_ExtraSmall
    ).apply {
        indicatorColors = intArrayOf(Color.WHITE)
        indicatorSize = (22 * dp).toInt()
        trackThickness = (3 * dp).toInt()
    }
    icon = IndeterminateDrawable.createCircularDrawable(context, spec)
    iconTint = ColorStateList.valueOf(Color.WHITE)
    iconGravity = MaterialButton.ICON_GRAVITY_TEXT_START
    iconPadding = (12 * dp).toInt()
}


private val slowTimersPlain = WeakHashMap<Button, Runnable>()

/** Same as [showLoading] for plain (non-Material) buttons: the spinner goes in as a start compound drawable. */
fun Button.showLoading(
    loading: Boolean,
    loadingText: CharSequence,
    idleText: CharSequence,
    slowText: CharSequence? = null,
    slowAfterMs: Long = 6_000
) {
    if (this is MaterialButton) {
        showLoading(loading, loadingText, idleText, slowText, slowAfterMs)
        return
    }
    slowTimersPlain.remove(this)?.let { removeCallbacks(it) }
    isClickable = !loading
    text = if (loading) loadingText else idleText
    if (loading && slowText != null) {
        val timer = Runnable { if (!isClickable) text = slowText }
        slowTimersPlain[this] = timer
        postDelayed(timer, slowAfterMs)
    }
    if (!loading) {
        setCompoundDrawablesRelative(null, null, null, null)
        return
    }
    val dp = resources.displayMetrics.density
    val spec = CircularProgressIndicatorSpec(
        context, null, 0, com.google.android.material.R.style.Widget_Material3_CircularProgressIndicator_ExtraSmall
    ).apply {
        indicatorColors = intArrayOf(Color.WHITE)
        indicatorSize = (22 * dp).toInt()
        trackThickness = (3 * dp).toInt()
    }
    val drawable = IndeterminateDrawable.createCircularDrawable(context, spec)
    val size = (22 * dp).toInt()
    drawable.setBounds(0, 0, size, size)
    setCompoundDrawablesRelative(drawable, null, null, null)
    compoundDrawablePadding = (12 * dp).toInt()
}
