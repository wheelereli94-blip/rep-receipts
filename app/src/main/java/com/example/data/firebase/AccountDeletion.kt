package com.example.data.firebase

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

/** Result of [deleteMyAccount], shown to the user as a short message. */
sealed class AccountDeletionResult {
    data object Deleted : AccountDeletionResult()
    data object NotSignedIn : AccountDeletionResult()
    data object NeedsFreshSignIn : AccountDeletionResult()
    data class Failed(val message: String) : AccountDeletionResult()
}

/**
 * Deletes the signed-in Action Hub account (Google Play account-deletion rule):
 * the user's group memberships, RSVPs, hidden items and profile, then the Firebase sign-in account itself.
 * Groups, events and posts the user published are not removed here; the privacy policy says how to ask for that.
 * Each Firestore step is best effort so one missing document never blocks the account deletion.
 */
suspend fun deleteMyAccount(context: Context): AccountDeletionResult {
    val user = Firebase.auth.currentUser ?: return AccountDeletionResult.NotSignedIn
    val uid = user.uid
    val db = FirebaseFirestore.getInstance(context.applicationContext.getString(R.string.firestore_database_id))
    val userDoc = db.collection("users").document(uid)

    suspend fun bestEffort(block: suspend () -> Unit) {
        try { block() } catch (_: Exception) { }
    }

    bestEffort {
        for (membership in userDoc.collection("memberships").get().await().documents) {
            bestEffort { db.collection("action_groups").document(membership.id).collection("members").document(uid).delete().await() }
            bestEffort { membership.reference.delete().await() }
        }
    }
    bestEffort {
        for (rsvp in userDoc.collection("event_rsvps").get().await().documents) {
            bestEffort { db.collection("action_events").document(rsvp.id).collection("rsvps").document(uid).delete().await() }
            bestEffort { rsvp.reference.delete().await() }
        }
    }
    bestEffort {
        for (hidden in userDoc.collection("hidden_items").get().await().documents) {
            bestEffort { hidden.reference.delete().await() }
        }
    }
    bestEffort { userDoc.delete().await() }

    return try {
        user.delete().await()
        Firebase.auth.signOut()
        AccountDeletionResult.Deleted
    } catch (_: FirebaseAuthRecentLoginRequiredException) {
        AccountDeletionResult.NeedsFreshSignIn
    } catch (e: Exception) {
        AccountDeletionResult.Failed(e.localizedMessage ?: "Could not delete the account. Please try again.")
    }
}
