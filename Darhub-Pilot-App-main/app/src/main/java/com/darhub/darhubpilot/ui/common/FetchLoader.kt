package com.darhub.darhubpilot.ui.common

import android.view.View
import androidx.fragment.app.Fragment
import com.darhub.darhubpilot.R

private var activeFetches = 0
private var activeCentered = 0

/**
 * Shows the loader at the top of the screen while [block] (a server fetch) runs. With [centered] a spinner is also
 * shown in the middle, for lists that have nothing to show yet. Overlapping fetches share the loader: it hides when
 * the last of them is done.
 */
suspend fun <T> Fragment.withFetchLoader(centered: Boolean = false, block: suspend () -> T): T {
    val activity = activity
    val bar = activity?.findViewById<View>(R.id.fetchLoader)
    val spinner = activity?.findViewById<View>(R.id.fetchSpinner)
    activeFetches++
    if (centered) activeCentered++
    bar?.visibility = View.VISIBLE
    if (activeCentered > 0) spinner?.visibility = View.VISIBLE
    try {
        return block()
    } finally {
        activeFetches = (activeFetches - 1).coerceAtLeast(0)
        if (centered) activeCentered = (activeCentered - 1).coerceAtLeast(0)
        if (activeFetches == 0) bar?.visibility = View.GONE
        if (activeCentered == 0) spinner?.visibility = View.GONE
    }
}
