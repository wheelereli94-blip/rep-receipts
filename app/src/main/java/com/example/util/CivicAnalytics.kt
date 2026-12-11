package com.example.util

import android.os.Bundle
import com.google.firebase.Firebase
import com.google.firebase.analytics.FirebaseAnalytics
import com.google.firebase.analytics.analytics

/**
 * Privacy-first aggregate product analytics wrapper backed by Firebase Analytics.
 *
 * Strict privacy guarantees:
 * - Never records a user's Yea/Nay political vote stance.
 * - Never records street addresses, full ZIP codes, or GPS coordinates.
 * - Disables Advertising IDs and ad personalization at the manifest level.
 * - Respects the user's in-app opt-out toggle in Privacy & Safety.
 */
object CivicAnalytics {

    @Volatile
    private var enabled: Boolean = true

    fun setEnabled(isEnabled: Boolean) {
        enabled = isEnabled
        runCatching {
            Firebase.analytics.setAnalyticsCollectionEnabled(isEnabled)
        }
    }

    fun logScreenView(screenName: String) {
        if (!enabled) return
        logEvent(
            FirebaseAnalytics.Event.SCREEN_VIEW,
            Bundle().apply {
                putString(FirebaseAnalytics.Param.SCREEN_NAME, screenName)
            }
        )
    }

    fun logDistrictLookup(method: String, stateCode: String) {
        if (!enabled) return
        logEvent(
            "district_lookup",
            Bundle().apply {
                putString("method", method) // "zip", "address", "gps", "state"
                putString("state_code", stateCode.uppercase().take(2))
            }
        )
    }

    /**
     * Logs engagement progress without ever transmitting whether the user voted Yea or Nay.
     */
    fun logBallotActivity(
        category: String,
        substantiveCount: Int,
        totalBills: Int,
        fromQuickPoll: Boolean
    ) {
        if (!enabled) return
        logEvent(
            "ballot_bill_interacted",
            Bundle().apply {
                putString("category", category.take(32))
                putString("surface", if (fromQuickPoll) "home_poll" else "ballot_deck")
                putLong("voted_count", substantiveCount.toLong())
            }
        )

        val milestone = when {
            substantiveCount == 1 -> "first_vote"
            substantiveCount == 3 -> "reveal_threshold_3"
            substantiveCount == 5 -> "five_votes"
            substantiveCount == 10 -> "ten_votes"
            totalBills > 0 && substantiveCount == totalBills -> "completed_ballot"
            else -> null
        }
        if (milestone != null) {
            logEvent(
                "ballot_milestone",
                Bundle().apply {
                    putString("milestone", milestone)
                }
            )
        }
    }

    fun logReceiptsRevealed(votedCount: Int, hasDistrict: Boolean) {
        if (!enabled) return
        logEvent(
            "receipts_revealed",
            Bundle().apply {
                putLong("voted_count", votedCount.toLong())
                putString("has_district", if (hasDistrict) "yes" else "no")
            }
        )
    }

    fun logScorecardOpened(stateCode: String) {
        if (!enabled) return
        logEvent(
            "scorecard_generated",
            Bundle().apply {
                putString("state_code", stateCode.uppercase().take(2))
            }
        )
    }

    fun logChallengeEvent(action: String, billCount: Int) {
        if (!enabled) return
        logEvent(
            "friend_challenge",
            Bundle().apply {
                putString("action", action) // "shared" or "opened"
                putLong("bill_count", billCount.toLong())
            }
        )
    }

    fun logRepContactOpened(chamber: String, stateCode: String) {
        if (!enabled) return
        logEvent(
            "rep_contact_opened",
            Bundle().apply {
                putString("chamber", chamber.lowercase())
                putString("state_code", stateCode.uppercase().take(2))
            }
        )
    }

    fun logRepProfileInspected(chamber: String) {
        if (!enabled) return
        logEvent(
            "rep_profile_viewed",
            Bundle().apply {
                putString("chamber", chamber.lowercase())
            }
        )
    }

    fun logActionHubAction(action: String, stateCode: String? = null) {
        if (!enabled) return
        logEvent(
            "action_hub_event",
            Bundle().apply {
                putString("action", action)
                if (!stateCode.isNullOrBlank()) {
                    putString("state_code", stateCode.uppercase().take(2))
                }
            }
        )
    }

    private fun logEvent(name: String, params: Bundle) {
        runCatching {
            Firebase.analytics.logEvent(name, params)
        }
    }
}
