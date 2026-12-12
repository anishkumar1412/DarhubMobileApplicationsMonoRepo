package com.darhub.darhubpilot.data.auth

import android.content.Context
import com.darhub.darhubpilot.R
import com.darhub.darhubpilot.data.model.PilotProfile
import com.darhub.darhubpilot.data.repository.MissionRepository
import com.darhub.darhubpilot.data.repository.PilotWork
import com.darhub.darhubpilot.utils.SessionManager

/** Caches the signed-in pilot's display details in the existing [SessionManager] preferences. */
class SessionProfileStore(private val context: Context) : ProfileStore {

    override fun save(profile: PilotProfile) {
        SessionManager(context).createLoginSession(
            name = profile.name,
            email = profile.email,
            phone = profile.phone,
            location = context.getString(R.string.default_location)
        )
    }

    override fun clear() {
        SessionManager(context).logoutUser()
        // the next pilot to sign in on this phone must never see this pilot's bookings
        PilotWork.clear()
        MissionRepository.clearAllWorkspaces()
    }
}
