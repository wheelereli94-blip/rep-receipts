package com.example.ui

import android.app.Application
import android.graphics.Bitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AlignmentCalculator
import com.example.data.CivicApiService
import com.example.data.FallbackBillsDataset
import com.example.data.FallbackLegislatorsDataset
import com.example.data.LocalVoteStore
import com.example.data.UsStatesCatalog
import com.example.data.model.AuditFilter
import com.example.data.model.BillRecord
import com.example.data.model.Chamber
import com.example.data.model.DataSourceMode
import com.example.data.model.DistrictGeoFeature
import com.example.data.model.LocalJurisdictionInfo
import com.example.data.model.RepAlignmentResult
import com.example.data.model.Representative
import com.example.data.model.ResolvedLocation
import com.example.data.model.SpotlightMismatch
import com.example.data.model.StateLegislator
import com.example.data.model.UserVote
import com.example.data.model.VoteChoice
import com.example.data.model.VoteViewMode
import com.example.ui.components.DistrictHeatmapEntry
import com.example.util.ChallengeCodeCodec
import com.example.util.CivicAnalytics
import com.example.util.ScorecardGenerator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class AppTab {
    LOOKUP,
    BLIND_VOTE,
    RECEIPTS,
    COMMUNITY
}

const val MIN_VOTES_FOR_REVEAL = 3
const val RECOMMENDED_VOTES_FOR_ACCURACY = 8

data class RepReceiptsUiState(
    val activeTab: AppTab = AppTab.LOOKUP,
    val isSessionLoaded: Boolean = false,
    val hasCompletedOnboarding: Boolean = false,
    val lookupInput: String = "",
    val isLookingUp: Boolean = false,
    val lookupError: String? = null,
    val resolvedLocation: ResolvedLocation? = null,
    val delegation: List<Representative> = emptyList(),
    val bills: List<BillRecord> = FallbackBillsDataset.bills,
    val activeChallengeBillIds: List<String> = emptyList(),
    val activeChallengeCode: String? = null,
    val votes: Map<String, UserVote> = emptyMap(),
    val currentCardIndex: Int = 0,
    val blindModeEnabled: Boolean = true,
    val hasRevealedReceipts: Boolean = false,
    val voteViewMode: VoteViewMode = VoteViewMode.CARD_DECK,
    val auditFilter: AuditFilter = AuditFilter.ALL,
    val dataSourceMode: DataSourceMode = DataSourceMode.BUILTIN_DATASET,
    val isSyncingCivicData: Boolean = true,
    val liveRollCallNote: String? = null,
    val alignmentResults: List<RepAlignmentResult> = emptyList(),
    val stateDistrictHeatmap: Map<Int, DistrictHeatmapEntry> = emptyMap(),
    val spotlightMismatch: SpotlightMismatch? = null,
    val shareCardBitmap: Bitmap? = null,
    val showShareCardModal: Boolean = false,
    val activeAccountabilityRep: RepAlignmentResult? = null,
    val inspectedRep: Representative? = null,
    val showPrivacySafetySheet: Boolean = false,
    val stateLegislators: List<StateLegislator> = emptyList(),
    val isLoadingStateLegislators: Boolean = false,
    val hasOpenStatesKey: Boolean = false,
    val districtGeoFeatures: List<DistrictGeoFeature> = emptyList(),
    val isLoadingDistrictGeo: Boolean = false,
    val totalLegislatorsLoaded: Int = FallbackLegislatorsDataset.allLegislators.size,
    val analyticsEnabled: Boolean = true,
    val statusMessage: String? = null
) {
    /**
     * Bills currently shown on the Blind Ballot: either the friend-challenge set (in exact order)
     * or the full prioritized bill list.
     */
    val activeBallotBills: List<BillRecord>
        get() {
            if (activeChallengeBillIds.isEmpty()) return bills
            val byId = bills.associateBy { it.id }
            val matched = activeChallengeBillIds.mapNotNull { byId[it] }
            return matched.ifEmpty { bills }
        }

    val isChallengeActive: Boolean
        get() = activeChallengeBillIds.isNotEmpty()

    val substantiveVoteCount: Int
        get() = votes.values.count { it.choice == VoteChoice.YEA || it.choice == VoteChoice.NAY }

    val challengeSubstantiveVoteCount: Int
        get() = if (activeChallengeBillIds.isEmpty()) {
            substantiveVoteCount
        } else {
            val idSet = activeChallengeBillIds.toSet()
            votes.values.count { it.billId in idSet && (it.choice == VoteChoice.YEA || it.choice == VoteChoice.NAY) }
        }

    val totalRespondedCount: Int
        get() = votes.size

    val isReadyForReveal: Boolean
        get() = substantiveVoteCount >= MIN_VOTES_FOR_REVEAL

    val shouldShowAccuracyNudge: Boolean
        get() = substantiveVoteCount in 1 until RECOMMENDED_VOTES_FOR_ACCURACY && substantiveVoteCount < bills.size

    val shouldMaskPolitics: Boolean
        get() = blindModeEnabled && !hasRevealedReceipts
}

class RepReceiptsViewModel(application: Application) : AndroidViewModel(application) {

    private val apiService = CivicApiService(application.applicationContext)
    private val localStore = LocalVoteStore(application.applicationContext)

    private var allLegislators: List<Representative> = FallbackLegislatorsDataset.allLegislators
    private var hasRestoredInitialSession = false
    private val jurisdictionCache = mutableMapOf<String, LocalJurisdictionInfo>()
    private var enrichedSavedQuery: String? = null

    private val _uiState = MutableStateFlow(
        RepReceiptsUiState(hasOpenStatesKey = apiService.hasOpenStatesKey())
    )
    val uiState: StateFlow<RepReceiptsUiState> = _uiState.asStateFlow()
    private var lastStateLegislatorCoordKey: String? = null
    private var lastDistrictGeoStateCode: String? = null

    init {
        observeLocalSession()
        loadLiveCivicData()
    }

    private fun refreshDistrictGeoIfNeeded(stateCode: String?) {
        if (stateCode.isNullOrBlank()) return
        if (lastDistrictGeoStateCode == stateCode && _uiState.value.districtGeoFeatures.isNotEmpty()) return
        val meta = UsStatesCatalog.findByCode(stateCode) ?: return
        lastDistrictGeoStateCode = stateCode
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingDistrictGeo = true) }
            val features = apiService.fetchStateDistrictGeoPolygons(meta.fips, meta.code)
            _uiState.update { curr ->
                if (curr.resolvedLocation?.stateCode == stateCode) {
                    curr.copy(districtGeoFeatures = features, isLoadingDistrictGeo = false)
                } else {
                    curr.copy(isLoadingDistrictGeo = false)
                }
            }
        }
    }

    private fun refreshStateLegislatorsIfAvailable(jurisdiction: LocalJurisdictionInfo?) {
        val lat = jurisdiction?.latitude ?: return
        val lng = jurisdiction.longitude ?: return
        if (!apiService.hasOpenStatesKey()) return
        val coordKey = String.format(java.util.Locale.US, "%.3f,%.3f", lat, lng)
        if (lastStateLegislatorCoordKey == coordKey && _uiState.value.stateLegislators.isNotEmpty()) return
        lastStateLegislatorCoordKey = coordKey
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingStateLegislators = true) }
            val reps = apiService.fetchStateLegislators(lat, lng)
            _uiState.update { it.copy(stateLegislators = reps, isLoadingStateLegislators = false) }
        }
    }

    private fun jurisdictionCacheKey(stateCode: String, label: String): String =
        "${stateCode.uppercase()}|${label.trim()}"

    private fun observeLocalSession() {
        viewModelScope.launch {
            localStore.sessionFlow.collect { session ->
                val stateMeta = session.stateCode?.let { UsStatesCatalog.findByCode(it) }
                val location = stateMeta?.let { meta ->
                    val districts = if (meta.districtCount <= 1) listOf(0) else (1..meta.districtCount).toList()
                    val safeDistrict = if (meta.districtCount <= 1) 0 else session.district.coerceIn(1, meta.districtCount)
                    val resolvedLabel = session.lookupLabel.ifBlank { meta.name }
                    val cachedJurisdiction = jurisdictionCache[jurisdictionCacheKey(meta.code, resolvedLabel)]
                        ?: _uiState.value.resolvedLocation
                            ?.takeIf { it.stateCode == meta.code && it.lookupLabel == resolvedLabel }
                            ?.localJurisdiction
                    ResolvedLocation(
                        stateCode = meta.code,
                        stateName = meta.name,
                        district = safeDistrict,
                        availableDistricts = districts,
                        lookupLabel = resolvedLabel,
                        isMultiDistrictZip = session.isMultiDistrictZip,
                        needsDistrictConfirmation = session.needsDistrictConfirmation,
                        candidateDistricts = session.candidateDistricts,
                        localJurisdiction = cachedJurisdiction
                    )
                }

                // Background local-jurisdiction enrichment when restoring a saved ZIP/street address
                if (location != null &&
                    location.localJurisdiction == null &&
                    session.lookupQuery.trim().length >= 5 &&
                    enrichedSavedQuery != session.lookupQuery.trim()
                ) {
                    val savedQuery = session.lookupQuery.trim()
                    enrichedSavedQuery = savedQuery
                    viewModelScope.launch {
                        apiService.lookupAddressOrZip(savedQuery).onSuccess { enriched ->
                            val j = enriched.localJurisdiction ?: return@onSuccess
                            if (j.hasAnyDetails) {
                                jurisdictionCache[jurisdictionCacheKey(location.stateCode, location.lookupLabel)] = j
                                _uiState.update { curr ->
                                    val curLoc = curr.resolvedLocation
                                    if (curLoc != null && curLoc.stateCode == location.stateCode) {
                                        curr.copy(resolvedLocation = curLoc.copy(localJurisdiction = j))
                                    } else {
                                        curr
                                    }
                                }
                                refreshStateLegislatorsIfAvailable(j)
                            }
                        }
                    }
                } else {
                    refreshStateLegislatorsIfAvailable(location?.localJurisdiction)
                }

                val delegation = location?.let { apiService.resolveDelegation(allLegislators, it) }.orEmpty()
                refreshDistrictGeoIfNeeded(location?.stateCode)
                val bills = _uiState.value.bills
                val results = AlignmentCalculator.calculateAll(delegation, bills, session.votes)
                val heatmap = buildStateDistrictHeatmap(location, bills, session.votes)
                val spotlight = AlignmentCalculator.findBiggestOverallMismatch(results)

                _uiState.update { current ->
                    val restoredTab = if (!hasRestoredInitialSession) {
                        hasRestoredInitialSession = true
                        when {
                            current.isChallengeActive -> AppTab.BLIND_VOTE
                            location != null && !location.needsDistrictConfirmation -> AppTab.BLIND_VOTE
                            else -> AppTab.LOOKUP
                        }
                    } else {
                        current.activeTab
                    }

                    val initialCardIdx = if (current.currentCardIndex == 0 && restoredTab == AppTab.BLIND_VOTE && !current.isSessionLoaded) {
                        val activeList = current.activeBallotBills
                        activeList.indexOfFirst { !session.votes.containsKey(it.id) }.takeIf { it >= 0 } ?: 0
                    } else {
                        current.currentCardIndex.coerceIn(0, current.activeBallotBills.lastIndex.coerceAtLeast(0))
                    }

                    CivicAnalytics.setEnabled(session.analyticsEnabled)

                    current.copy(
                        isSessionLoaded = true,
                        hasCompletedOnboarding = session.hasCompletedOnboarding || current.hasCompletedOnboarding,
                        activeTab = restoredTab,
                        currentCardIndex = initialCardIdx,
                        lookupInput = if (current.lookupInput.isEmpty()) session.lookupQuery else current.lookupInput,
                        resolvedLocation = location,
                        delegation = delegation,
                        votes = session.votes,
                        blindModeEnabled = session.blindModeEnabled,
                        hasRevealedReceipts = session.hasRevealedReceipts,
                        voteViewMode = session.voteViewMode,
                        analyticsEnabled = session.analyticsEnabled,
                        alignmentResults = results,
                        stateDistrictHeatmap = heatmap,
                        spotlightMismatch = spotlight
                    )
                }
            }
        }
    }

    fun loadLiveCivicData(forceRefresh: Boolean = false) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSyncingCivicData = true) }
            val bundle = apiService.loadCivicData(forceRefresh)
            allLegislators = bundle.legislators
            _uiState.update { current ->
                val delegation = current.resolvedLocation?.let {
                    apiService.resolveDelegation(allLegislators, it)
                }.orEmpty()
                val results = AlignmentCalculator.calculateAll(delegation, bundle.bills, current.votes)
                val heatmap = buildStateDistrictHeatmap(current.resolvedLocation, bundle.bills, current.votes)
                val spotlight = AlignmentCalculator.findBiggestOverallMismatch(results)
                current.copy(
                    bills = bundle.bills,
                    delegation = delegation,
                    dataSourceMode = bundle.sourceMode,
                    liveRollCallNote = bundle.liveRollCallNote,
                    isSyncingCivicData = false,
                    totalLegislatorsLoaded = allLegislators.size,
                    alignmentResults = results,
                    stateDistrictHeatmap = heatmap,
                    spotlightMismatch = spotlight
                )
            }
        }
    }

    private fun buildStateDistrictHeatmap(
        location: ResolvedLocation?,
        bills: List<BillRecord>,
        votes: Map<String, UserVote>
    ): Map<Int, DistrictHeatmapEntry> {
        if (location == null) return emptyMap()
        val stateHouseReps = allLegislators
            .filter { it.chamber == Chamber.HOUSE && it.stateCode == location.stateCode }
            .ifEmpty {
                FallbackLegislatorsDataset.houseRepresentatives.filter { it.stateCode == location.stateCode }
            }

        val hasSubstantiveVotes = votes.values.any { it.choice == VoteChoice.YEA || it.choice == VoteChoice.NAY }

        return location.availableDistricts.associateWith { districtNum ->
            val rep = stateHouseReps.firstOrNull { it.district == districtNum }
                ?: stateHouseReps.firstOrNull { districtNum == 0 && (it.district == 0 || it.district == 1) }
            val userScore = if (hasSubstantiveVotes && rep != null) {
                AlignmentCalculator.calculateForRep(rep, bills, votes).alignmentPercent
            } else {
                null
            }
            DistrictHeatmapEntry(
                districtNumber = districtNum,
                representative = rep,
                userAlignmentPercent = userScore,
                constituentAveragePercent = null // Zero-login private mode: no fabricated crowd averages
            )
        }
    }

    fun onLookupInputChange(text: String) {
        _uiState.update { it.copy(lookupInput = text, lookupError = null) }
    }

    fun submitLookup(navigateToBallotOnConfirm: Boolean = false) {
        val query = _uiState.value.lookupInput.trim()
        viewModelScope.launch {
            _uiState.update { it.copy(isLookingUp = true, lookupError = null) }
            val result = apiService.lookupAddressOrZip(query)
            result.onSuccess { loc ->
                loc.localJurisdiction?.takeIf { it.hasAnyDetails }?.let { j ->
                    jurisdictionCache[jurisdictionCacheKey(loc.stateCode, loc.lookupLabel)] = j
                    refreshStateLegislatorsIfAvailable(j)
                }
                enrichedSavedQuery = query
                localStore.saveLocation(
                    query = query,
                    stateCode = loc.stateCode,
                    district = loc.district,
                    label = loc.lookupLabel,
                    isMultiDistrictZip = loc.isMultiDistrictZip,
                    needsDistrictConfirmation = loc.needsDistrictConfirmation,
                    candidateDistricts = loc.candidateDistricts
                )
                val lookupMethod = if (query.matches(Regex("^\\d{5}$"))) "zip" else "address"
                CivicAnalytics.logDistrictLookup(lookupMethod, loc.stateCode)
                _uiState.update { current ->
                    val goToBallot = navigateToBallotOnConfirm && !loc.needsDistrictConfirmation
                    val nextTab = when {
                        goToBallot -> AppTab.BLIND_VOTE
                        navigateToBallotOnConfirm && loc.needsDistrictConfirmation -> AppTab.LOOKUP
                        else -> current.activeTab
                    }
                    val message = when {
                        loc.needsDistrictConfirmation ->
                            "ZIP spans multiple districts. Confirm with a street address, Locate Me, or pick your district."
                        goToBallot ->
                            "Matched ${loc.districtTag} (${loc.lookupLabel}) — ready to vote blind."
                        else -> null
                    }
                    current.copy(
                        isLookingUp = false,
                        lookupError = null,
                        hasCompletedOnboarding = true,
                        activeTab = nextTab,
                        statusMessage = message ?: current.statusMessage
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isLookingUp = false,
                        lookupError = err.message ?: "Unable to resolve location."
                    )
                }
            }
        }
    }

    fun lookupByCoordinates(latitude: Double, longitude: Double, navigateToBallotOnConfirm: Boolean = false) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLookingUp = true, lookupError = null) }
            val result = apiService.lookupCoordinates(latitude, longitude)
            result.onSuccess { loc ->
                loc.localJurisdiction?.takeIf { it.hasAnyDetails }?.let { j ->
                    jurisdictionCache[jurisdictionCacheKey(loc.stateCode, loc.lookupLabel)] = j
                    refreshStateLegislatorsIfAvailable(j)
                }
                localStore.saveLocation(
                    query = loc.lookupLabel,
                    stateCode = loc.stateCode,
                    district = loc.district,
                    label = loc.lookupLabel,
                    isMultiDistrictZip = false,
                    needsDistrictConfirmation = false,
                    candidateDistricts = emptyList()
                )
                CivicAnalytics.logDistrictLookup("gps", loc.stateCode)
                _uiState.update { current ->
                    current.copy(
                        isLookingUp = false,
                        lookupInput = loc.lookupLabel,
                        lookupError = null,
                        hasCompletedOnboarding = true,
                        activeTab = if (navigateToBallotOnConfirm) AppTab.BLIND_VOTE else current.activeTab,
                        statusMessage = "Confirmed your district: ${loc.districtTag} (${loc.lookupLabel})"
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isLookingUp = false,
                        lookupError = err.message ?: "Could not resolve your GPS location."
                    )
                }
            }
        }
    }

    fun skipOnboardingToBallot() {
        _uiState.update {
            it.copy(
                hasCompletedOnboarding = true,
                activeTab = AppTab.BLIND_VOTE,
                lookupError = null
            )
        }
        viewModelScope.launch {
            localStore.setOnboardingCompleted(true)
        }
        CivicAnalytics.logScreenView("ballot")
    }

    fun selectStateFallback(stateCode: String) {
        val meta = UsStatesCatalog.findByCode(stateCode) ?: return
        val defaultDistrict = if (meta.districtCount <= 1) 0 else 1
        val needsConfirm = meta.districtCount > 1
        val candidates = if (needsConfirm) (1..meta.districtCount).toList() else emptyList()
        viewModelScope.launch {
            _uiState.update { it.copy(lookupError = null, hasCompletedOnboarding = true) }
            localStore.saveLocation(
                query = _uiState.value.lookupInput,
                stateCode = meta.code,
                district = defaultDistrict,
                label = meta.name,
                isMultiDistrictZip = needsConfirm,
                needsDistrictConfirmation = needsConfirm,
                candidateDistricts = candidates
            )
            CivicAnalytics.logDistrictLookup("state", meta.code)
        }
    }

    fun selectDistrict(district: Int) {
        val currentLoc = _uiState.value.resolvedLocation ?: return
        viewModelScope.launch {
            localStore.saveLocation(
                query = _uiState.value.lookupInput,
                stateCode = currentLoc.stateCode,
                district = district,
                label = currentLoc.lookupLabel,
                isMultiDistrictZip = currentLoc.isMultiDistrictZip,
                needsDistrictConfirmation = false,
                candidateDistricts = emptyList()
            )
        }
    }

    fun selectTab(tab: AppTab) {
        _uiState.update { it.copy(activeTab = tab, lookupError = null) }
        CivicAnalytics.logScreenView(
            when (tab) {
                AppTab.LOOKUP -> "district"
                AppTab.BLIND_VOTE -> "ballot"
                AppTab.RECEIPTS -> "receipts"
                AppTab.COMMUNITY -> "action_hub"
            }
        )
    }

    fun startBlindVoteFlow() {
        val bills = _uiState.value.activeBallotBills
        val votes = _uiState.value.votes
        val firstUnvoted = bills.indexOfFirst { !votes.containsKey(it.id) }.takeIf { it >= 0 } ?: 0
        _uiState.update { it.copy(activeTab = AppTab.BLIND_VOTE, currentCardIndex = firstUnvoted) }
        CivicAnalytics.logScreenView("ballot")
    }

    fun openBillInBlindVote(billIndex: Int) {
        val safeIdx = billIndex.coerceIn(0, _uiState.value.bills.lastIndex.coerceAtLeast(0))
        _uiState.update {
            it.copy(
                activeChallengeBillIds = emptyList(),
                activeChallengeCode = null,
                activeTab = AppTab.BLIND_VOTE,
                currentCardIndex = safeIdx
            )
        }
        CivicAnalytics.logScreenView("ballot")
    }

    fun castVote(billId: String, choice: VoteChoice, autoAdvance: Boolean = true) {
        val currentState = _uiState.value
        val existing = currentState.votes[billId]
        val updatedVote = UserVote(
            billId = billId,
            choice = choice,
            isHighPriority = existing?.isHighPriority ?: false
        )
        val updatedMap = currentState.votes.toMutableMap().apply {
            put(billId, updatedVote)
        }

        val activeList = currentState.activeBallotBills
        val nextIndex = if (autoAdvance && currentState.voteViewMode == VoteViewMode.CARD_DECK) {
            (currentState.currentCardIndex + 1).coerceAtMost(activeList.lastIndex.coerceAtLeast(0))
        } else {
            currentState.currentCardIndex
        }

        // Keep votes in memory right away so a fast next vote can't overwrite this one before the save finishes.
        _uiState.update { it.copy(currentCardIndex = nextIndex, votes = updatedMap) }

        val billCategory = currentState.bills.firstOrNull { it.id == billId }?.category?.label ?: "General"
        val newSubstantiveCount = updatedMap.values.count { it.choice == VoteChoice.YEA || it.choice == VoteChoice.NAY }
        CivicAnalytics.logBallotActivity(
            category = billCategory,
            substantiveCount = newSubstantiveCount,
            totalBills = currentState.bills.size,
            fromQuickPoll = !autoAdvance && currentState.activeTab == AppTab.LOOKUP
        )

        viewModelScope.launch {
            localStore.saveVotes(updatedMap)
        }
    }

    fun toggleHighPriority(billId: String) {
        val currentState = _uiState.value
        val existing = currentState.votes[billId]
        val updatedVote = if (existing != null) {
            existing.copy(isHighPriority = !existing.isHighPriority)
        } else {
            UserVote(billId = billId, choice = VoteChoice.SKIP, isHighPriority = true)
        }
        val updatedMap = currentState.votes.toMutableMap().apply {
            put(billId, updatedVote)
        }
        _uiState.update { it.copy(votes = updatedMap) }
        viewModelScope.launch {
            localStore.saveVotes(updatedMap)
        }
    }

    fun navigateCard(delta: Int) {
        _uiState.update { current ->
            val maxIdx = current.activeBallotBills.lastIndex.coerceAtLeast(0)
            val target = (current.currentCardIndex + delta).coerceIn(0, maxIdx)
            current.copy(currentCardIndex = target)
        }
    }

    fun toggleBlindMode(enabled: Boolean) {
        viewModelScope.launch {
            localStore.setBlindMode(enabled)
        }
    }

    fun setVoteViewMode(mode: VoteViewMode) {
        viewModelScope.launch {
            localStore.setVoteViewMode(mode)
        }
    }

    fun revealReceiptsNow() {
        val state = _uiState.value
        CivicAnalytics.logReceiptsRevealed(
            votedCount = state.substantiveVoteCount,
            hasDistrict = state.resolvedLocation != null
        )
        viewModelScope.launch {
            localStore.setHasRevealed(true)
            _uiState.update { it.copy(activeTab = AppTab.RECEIPTS, hasRevealedReceipts = true) }
        }
    }

    /**
     * Builds a privacy-safe Challenge a Friend share payload containing ONLY bill IDs
     * (never the user's Yea/Nay votes or district).
     */
    fun buildChallengeSharePayload(): String {
        val state = _uiState.value
        val votedBillIds = state.bills
            .filter { bill ->
                val v = state.votes[bill.id]
                v != null && (v.choice == VoteChoice.YEA || v.choice == VoteChoice.NAY)
            }
            .map { it.id }

        val targetIds = if (votedBillIds.size >= MIN_VOTES_FOR_REVEAL) {
            votedBillIds
        } else {
            state.bills.take(5).map { it.id }
        }

        CivicAnalytics.logChallengeEvent("shared", targetIds.size)
        return ChallengeCodeCodec.buildChallengeShareText(targetIds, state.bills)
    }

    /**
     * Loads a friend's shared challenge code or deep link into Blind Mode so the user
     * votes on the exact same set of bills privately on their own device.
     */
    fun applyChallengeInput(rawInput: String): Boolean {
        val decodedIds = ChallengeCodeCodec.decodeBillIds(rawInput)
        if (decodedIds.isEmpty()) {
            _uiState.update {
                it.copy(statusMessage = "Couldn't read that challenge code. Try a code like RR-ABCDE.")
            }
            return false
        }
        val code = ChallengeCodeCodec.encodeCode(decodedIds)
        CivicAnalytics.logChallengeEvent("opened", decodedIds.size)
        viewModelScope.launch {
            localStore.setOnboardingCompleted(true)
            localStore.setBlindMode(true)
        }
        _uiState.update {
            it.copy(
                hasCompletedOnboarding = true,
                activeChallengeBillIds = decodedIds,
                activeChallengeCode = code,
                activeTab = AppTab.BLIND_VOTE,
                currentCardIndex = 0,
                blindModeEnabled = true,
                statusMessage = "Friend Challenge loaded ($code · ${decodedIds.size} bills). Vote blind!"
            )
        }
        return true
    }

    fun exitChallenge() {
        _uiState.update {
            it.copy(
                activeChallengeBillIds = emptyList(),
                activeChallengeCode = null,
                currentCardIndex = 0,
                statusMessage = "Returned to full Congressional ballot."
            )
        }
    }

    fun setAnalyticsEnabled(enabled: Boolean) {
        CivicAnalytics.setEnabled(enabled)
        _uiState.update {
            it.copy(
                analyticsEnabled = enabled,
                statusMessage = if (enabled) {
                    "Anonymous usage analytics enabled."
                } else {
                    "Usage analytics disabled on this device."
                }
            )
        }
        viewModelScope.launch {
            localStore.setAnalyticsEnabled(enabled)
        }
    }

    fun setAuditFilter(filter: AuditFilter) {
        _uiState.update { it.copy(auditFilter = filter) }
    }

    fun resetVotes() {
        viewModelScope.launch {
            localStore.clearVotes()
            _uiState.update {
                it.copy(
                    currentCardIndex = 0,
                    activeTab = AppTab.BLIND_VOTE,
                    statusMessage = "Votes cleared. Ready for a fresh blind audit."
                )
            }
        }
    }

    fun openShareCardModal() {
        val current = _uiState.value
        val loc = current.resolvedLocation ?: return
        CivicAnalytics.logScorecardOpened(loc.stateCode)
        viewModelScope.launch {
            val bitmap = withContext(Dispatchers.Default) {
                ScorecardGenerator.render1080x1080Bitmap(
                    context = getApplication(),
                    location = loc,
                    results = current.alignmentResults,
                    spotlight = current.spotlightMismatch,
                    votedCount = current.substantiveVoteCount
                )
            }
            _uiState.update {
                it.copy(shareCardBitmap = bitmap, showShareCardModal = true)
            }
        }
    }

    fun dismissShareCardModal() {
        _uiState.update { it.copy(showShareCardModal = false) }
    }

    fun openHoldAccountable(repResult: RepAlignmentResult) {
        CivicAnalytics.logRepContactOpened(repResult.rep.chamber.name, repResult.rep.stateCode)
        _uiState.update { it.copy(activeAccountabilityRep = repResult) }
    }

    fun dismissHoldAccountable() {
        _uiState.update { it.copy(activeAccountabilityRep = null) }
    }

    fun openRepDetail(rep: Representative) {
        CivicAnalytics.logRepProfileInspected(rep.chamber.name)
        // Resolve freshest enriched version from delegation if available
        val freshest = _uiState.value.delegation.firstOrNull { it.bioguideId == rep.bioguideId } ?: rep
        _uiState.update { it.copy(inspectedRep = freshest) }
    }

    fun dismissRepDetail() {
        _uiState.update { it.copy(inspectedRep = null) }
    }

    fun openPrivacySafetySheet() {
        _uiState.update { it.copy(showPrivacySafetySheet = true) }
    }

    fun dismissPrivacySafetySheet() {
        _uiState.update { it.copy(showPrivacySafetySheet = false) }
    }

    fun buildVotingAuditExportText(): String {
        val state = _uiState.value
        val loc = state.resolvedLocation
        return buildString {
            appendLine("RepReceipts Personal Civic Audit")
            if (loc != null) {
                appendLine("District: ${loc.districtTag} (${loc.lookupLabel})")
                loc.localJurisdiction?.let { j ->
                    j.municipalityName?.let { appendLine("City/Town: $it") }
                    j.countyName?.let { appendLine("County: $it") }
                    j.stateSenateDistrict?.let { appendLine("State Senate: $it") }
                    j.stateHouseDistrict?.let { appendLine("State House: $it") }
                    j.schoolDistrict?.let { appendLine("School District: $it") }
                }
            }
            appendLine()
            if (state.alignmentResults.isNotEmpty()) {
                appendLine("Congressional Alignment:")
                state.alignmentResults.forEach { res ->
                    val pct = res.alignmentPercent?.let { "$it%" } ?: "No votes yet"
                    appendLine("- ${res.rep.fullName} (${res.rep.districtBadge}): $pct (${res.matchedCount} match / ${res.mismatchedCount} split)")
                }
                appendLine()
            }
            val substantiveVotes = state.bills.mapNotNull { bill ->
                val v = state.votes[bill.id]
                if (v != null && v.choice != VoteChoice.SKIP) bill to v else null
            }
            if (substantiveVotes.isNotEmpty()) {
                appendLine("Your Bill Votes (${substantiveVotes.size}):")
                substantiveVotes.forEach { (bill, vote) ->
                    val priorityTag = if (vote.isHighPriority) " [2x Priority]" else ""
                    appendLine("- ${bill.billNumber} (${bill.shortTitle}): ${vote.choice.name}$priorityTag")
                }
            } else {
                appendLine("No bill votes recorded yet.")
            }
        }.trim()
    }

    fun showStatusMessage(msg: String) {
        _uiState.update { it.copy(statusMessage = msg) }
    }

    fun consumeStatusMessage() {
        _uiState.update { it.copy(statusMessage = null) }
    }
}
