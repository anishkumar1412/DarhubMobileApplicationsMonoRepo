package com.darhub.darhubfarmer.ui.common

import android.app.Activity
import androidx.appcompat.app.AlertDialog
import com.darhub.darhubfarmer.R
import com.darhub.darhubfarmer.data.auth.NetworkProblem
import com.darhub.darhubfarmer.data.auth.SessionEvents

/** The one "unable to reach server" dialog every screen uses. */
object ServerDialogs {

    private var showing: AlertDialog? = null

    val isShowing: Boolean get() = showing?.isShowing == true

    /**
     * @param onRetry  when given, a Retry button runs it (screens that can safely repeat their request).
     * @param onClose  when given, a "Close app" button runs it (used before the app has a session to show).
     * @param serverTrouble the server answered but is failing (5xx): different wording than "no connection".
     * @param problem why the request failed; by default the reason recorded by the network layer
     *   (no internet / server too slow / server unreachable), each with its own wording.
     */
    fun showUnreachable(
        activity: Activity,
        serverTrouble: Boolean = false,
        onRetry: (() -> Unit)? = null,
        onClose: (() -> Unit)? = null,
        problem: NetworkProblem = SessionEvents.takeLastProblem()
    ) {
        if (activity.isFinishing || activity.isDestroyed || isShowing) return

        val builder = AlertDialog.Builder(activity)
            .setTitle(
                if (serverTrouble) R.string.title_server_unreachable else when (problem) {
                    NetworkProblem.OFFLINE -> R.string.title_no_internet
                    NetworkProblem.TIMEOUT -> R.string.title_server_slow
                    NetworkProblem.UNREACHABLE -> R.string.title_server_unreachable
                }
            )
            .setMessage(
                if (serverTrouble) R.string.msg_server_error_try_later else when (problem) {
                    NetworkProblem.OFFLINE -> R.string.msg_no_internet
                    NetworkProblem.TIMEOUT -> R.string.msg_server_slow
                    NetworkProblem.UNREACHABLE -> R.string.msg_server_unreachable
                }
            )
            .setCancelable(onRetry == null && onClose == null)
            .setOnDismissListener { showing = null }

        if (onRetry != null) builder.setPositiveButton(R.string.action_retry) { d, _ -> d.dismiss(); onRetry() }
        else builder.setPositiveButton(R.string.action_ok) { d, _ -> d.dismiss() }
        if (onClose != null) builder.setNegativeButton(R.string.action_close_app) { d, _ -> d.dismiss(); onClose() }

        showing = builder.show()
    }
}
