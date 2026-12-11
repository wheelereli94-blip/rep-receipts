package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.UserVote
import com.example.data.model.VoteChoice
import com.example.data.model.VoteViewMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.repReceiptsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "repreceipts_local_store"
)

data class PersistedSession(
    val lookupQuery: String = "",
    val stateCode: String? = null,
    val district: Int = 1,
    val lookupLabel: String = "",
    val isMultiDistrictZip: Boolean = false,
    val needsDistrictConfirmation: Boolean = false,
    val candidateDistricts: List<Int> = emptyList(),
    val votes: Map<String, UserVote> = emptyMap(),
    val blindModeEnabled: Boolean = true,
    val hasRevealedReceipts: Boolean = false,
    val voteViewMode: VoteViewMode = VoteViewMode.CARD_DECK,
    val analyticsEnabled: Boolean = true,
    val hasCompletedOnboarding: Boolean = false
)

class LocalVoteStore(private val context: Context) {

    private object Keys {
        val LOOKUP_QUERY = stringPreferencesKey("lookup_query")
        val STATE_CODE = stringPreferencesKey("state_code")
        val DISTRICT = intPreferencesKey("district")
        val LOOKUP_LABEL = stringPreferencesKey("lookup_label")
        val MULTI_DISTRICT_ZIP = booleanPreferencesKey("multi_district_zip")
        val NEEDS_DISTRICT_CONFIRMATION = booleanPreferencesKey("needs_district_confirmation")
        val CANDIDATE_DISTRICTS = stringPreferencesKey("candidate_districts")
        val VOTES_SERIALIZED = stringPreferencesKey("votes_serialized")
        val BLIND_MODE = booleanPreferencesKey("blind_mode_enabled")
        val HAS_REVEALED = booleanPreferencesKey("has_revealed_receipts")
        val VIEW_MODE = stringPreferencesKey("vote_view_mode")
        val ANALYTICS_ENABLED = booleanPreferencesKey("analytics_enabled")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
    }

    val sessionFlow: Flow<PersistedSession> = context.repReceiptsDataStore.data.map { prefs ->
        val rawVotes = prefs[Keys.VOTES_SERIALIZED].orEmpty()
        val parsedVotes = deserializeVotes(rawVotes)
        val viewModeName = prefs[Keys.VIEW_MODE] ?: VoteViewMode.CARD_DECK.name
        val viewMode = runCatching { VoteViewMode.valueOf(viewModeName) }
            .getOrDefault(VoteViewMode.CARD_DECK)
        val stateCode = prefs[Keys.STATE_CODE]?.takeIf { it.isNotBlank() }
        val candidates = prefs[Keys.CANDIDATE_DISTRICTS].orEmpty()
            .split(",")
            .mapNotNull { it.trim().toIntOrNull() }

        PersistedSession(
            lookupQuery = prefs[Keys.LOOKUP_QUERY].orEmpty(),
            stateCode = stateCode,
            district = prefs[Keys.DISTRICT] ?: 1,
            lookupLabel = prefs[Keys.LOOKUP_LABEL].orEmpty(),
            isMultiDistrictZip = prefs[Keys.MULTI_DISTRICT_ZIP] ?: false,
            needsDistrictConfirmation = prefs[Keys.NEEDS_DISTRICT_CONFIRMATION] ?: false,
            candidateDistricts = candidates,
            votes = parsedVotes,
            blindModeEnabled = prefs[Keys.BLIND_MODE] ?: true,
            hasRevealedReceipts = prefs[Keys.HAS_REVEALED] ?: false,
            voteViewMode = viewMode,
            analyticsEnabled = prefs[Keys.ANALYTICS_ENABLED] ?: true,
            // Existing users who already saved a district or votes skip first-launch onboarding
            hasCompletedOnboarding = prefs[Keys.ONBOARDING_COMPLETED] ?: (stateCode != null || parsedVotes.isNotEmpty())
        )
    }

    suspend fun saveLocation(
        query: String,
        stateCode: String,
        district: Int,
        label: String,
        isMultiDistrictZip: Boolean,
        needsDistrictConfirmation: Boolean = false,
        candidateDistricts: List<Int> = emptyList()
    ) {
        context.repReceiptsDataStore.edit { prefs ->
            prefs[Keys.LOOKUP_QUERY] = query
            prefs[Keys.STATE_CODE] = stateCode
            prefs[Keys.DISTRICT] = district
            prefs[Keys.LOOKUP_LABEL] = label
            prefs[Keys.MULTI_DISTRICT_ZIP] = isMultiDistrictZip
            prefs[Keys.NEEDS_DISTRICT_CONFIRMATION] = needsDistrictConfirmation
            prefs[Keys.CANDIDATE_DISTRICTS] = candidateDistricts.joinToString(",")
            prefs[Keys.ONBOARDING_COMPLETED] = true
        }
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.repReceiptsDataStore.edit { prefs ->
            prefs[Keys.ONBOARDING_COMPLETED] = completed
        }
    }

    suspend fun saveVotes(votes: Map<String, UserVote>) {
        context.repReceiptsDataStore.edit { prefs ->
            prefs[Keys.VOTES_SERIALIZED] = serializeVotes(votes)
        }
    }

    suspend fun setBlindMode(enabled: Boolean) {
        context.repReceiptsDataStore.edit { prefs ->
            prefs[Keys.BLIND_MODE] = enabled
        }
    }

    suspend fun setHasRevealed(revealed: Boolean) {
        context.repReceiptsDataStore.edit { prefs ->
            prefs[Keys.HAS_REVEALED] = revealed
        }
    }

    suspend fun setVoteViewMode(mode: VoteViewMode) {
        context.repReceiptsDataStore.edit { prefs ->
            prefs[Keys.VIEW_MODE] = mode.name
        }
    }

    suspend fun setAnalyticsEnabled(enabled: Boolean) {
        context.repReceiptsDataStore.edit { prefs ->
            prefs[Keys.ANALYTICS_ENABLED] = enabled
        }
    }

    suspend fun clearVotes() {
        context.repReceiptsDataStore.edit { prefs ->
            prefs[Keys.VOTES_SERIALIZED] = ""
            prefs[Keys.HAS_REVEALED] = false
        }
    }

    private fun serializeVotes(votes: Map<String, UserVote>): String {
        return votes.values.joinToString(";") { vote ->
            "${vote.billId}|${vote.choice.name}|${if (vote.isHighPriority) "1" else "0"}"
        }
    }

    private fun deserializeVotes(raw: String): Map<String, UserVote> {
        if (raw.isBlank()) return emptyMap()
        val result = LinkedHashMap<String, UserVote>()
        raw.split(";").forEach { entry ->
            val parts = entry.split("|")
            if (parts.size == 3) {
                val billId = parts[0]
                val choice = runCatching { VoteChoice.valueOf(parts[1]) }.getOrNull()
                val highPriority = parts[2] == "1"
                if (billId.isNotBlank() && choice != null) {
                    result[billId] = UserVote(billId, choice, highPriority)
                }
            }
        }
        return result
    }
}
