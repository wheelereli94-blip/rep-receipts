package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.firebase.CommunityRepository
import com.example.data.model.ActionEvent
import com.example.data.model.ActionEventType
import com.example.data.model.ActionGroup
import com.example.data.model.ActionPost
import com.example.data.model.ActionPostType
import com.example.data.model.ContentReport
import com.example.data.model.GroupCategory
import com.example.data.model.OrganizationType
import com.example.data.model.ReportReason
import com.example.data.model.ReportStatus
import com.example.data.model.ReportTargetType
import com.example.data.model.VerificationStatus
import com.example.util.CivicAnalytics
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class CommunitySection(val label: String) {
    GROUPS("Groups"),
    SCHEDULE("Schedule"),
    FEED("Updates")
}

sealed interface CommunityDataState {
    data object Loading : CommunityDataState
    data class Ready(
        val groups: List<ActionGroup>,
        val events: List<ActionEvent>,
        val posts: List<ActionPost>,
        val joinedGroupIds: Set<String>,
        val rsvpedEventIds: Set<String>,
        val hiddenItemKeys: Set<String>,
        val isAdmin: Boolean,
        val adminReports: List<ContentReport>
    ) : CommunityDataState
    data class Error(val message: String) : CommunityDataState
}

data class CommunityUiControls(
    val activeSection: CommunitySection = CommunitySection.GROUPS,
    val filterByMyState: Boolean = false,
    val searchQuery: String = "",
    val selectedGroupFilterId: String? = null,
    val activeOrganizationId: String? = null,
    val showAdminConsole: Boolean = false,
    val isSubmitting: Boolean = false,
    val showCreateGroupSheet: Boolean = false,
    val showScheduleEventSheet: Boolean = false,
    val showCreatePostSheet: Boolean = false,
    val preselectedGroupForModal: ActionGroup? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
class CommunityHubViewModel(
    private val repository: CommunityRepository,
    val currentUserId: String
) : ViewModel() {

    private val _controls = MutableStateFlow(CommunityUiControls())
    val controls: StateFlow<CommunityUiControls> = _controls.asStateFlow()

    private val isAdminFlow = repository.observeIsAdmin(userId = currentUserId)

    private val adminReportsFlow = isAdminFlow.flatMapLatest { isAdmin ->
        if (isAdmin) {
            repository.observeAllReports(currentUserId).catch { emit(emptyList()) }
        } else {
            flowOf(emptyList())
        }
    }

    private val coreStreams = combine(
        repository.observePublicGroups(currentUserId),
        repository.observePublicEvents(currentUserId),
        repository.observePublicPosts(currentUserId),
        repository.observeUserMemberships(currentUserId),
        repository.observeUserRsvps(currentUserId)
    ) { groups, events, posts, memberships, rsvps ->
        CommunityDataState.Ready(
            groups = groups,
            events = events,
            posts = posts,
            joinedGroupIds = memberships,
            rsvpedEventIds = rsvps,
            hiddenItemKeys = emptySet(),
            isAdmin = false,
            adminReports = emptyList()
        )
    }

    val dataState: StateFlow<CommunityDataState> = combine(
        coreStreams,
        repository.observeUserHiddenItems(currentUserId),
        isAdminFlow,
        adminReportsFlow
    ) { ready, hiddenKeys, isAdmin, reports ->
        ready.copy(
            hiddenItemKeys = hiddenKeys,
            isAdmin = isAdmin,
            adminReports = reports
        ) as CommunityDataState
    }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing Community Action Hub streams", rootError)
            emit(CommunityDataState.Error(rootError.localizedMessage ?: "Unable to sync community hub."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = CommunityDataState.Loading
        )

    fun selectSection(section: CommunitySection) {
        _controls.update { it.copy(activeSection = section) }
    }

    fun toggleStateFilter(myStateOnly: Boolean) {
        _controls.update { it.copy(filterByMyState = myStateOnly) }
    }

    fun updateSearchQuery(query: String) {
        _controls.update { it.copy(searchQuery = query.take(80)) }
    }

    fun setGroupFilter(groupId: String?) {
        _controls.update { it.copy(selectedGroupFilterId = groupId) }
    }

    fun openOrganizationPage(groupId: String) {
        _controls.update { it.copy(activeOrganizationId = groupId, showAdminConsole = false) }
        CivicAnalytics.logScreenView("org_profile")
    }

    fun closeOrganizationPage() {
        _controls.update { it.copy(activeOrganizationId = null) }
    }

    fun openAdminConsole() {
        _controls.update { it.copy(showAdminConsole = true, activeOrganizationId = null) }
        CivicAnalytics.logScreenView("admin_console")
    }

    fun closeAdminConsole() {
        _controls.update { it.copy(showAdminConsole = false) }
    }

    fun openCreateGroupSheet() {
        _controls.update { it.copy(showCreateGroupSheet = true) }
    }

    fun dismissCreateGroupSheet() {
        _controls.update { it.copy(showCreateGroupSheet = false) }
    }

    fun openScheduleEventSheet(group: ActionGroup? = null) {
        _controls.update {
            it.copy(
                showScheduleEventSheet = true,
                preselectedGroupForModal = group
            )
        }
    }

    fun dismissScheduleEventSheet() {
        _controls.update {
            it.copy(showScheduleEventSheet = false, preselectedGroupForModal = null)
        }
    }

    fun openCreatePostSheet(group: ActionGroup? = null) {
        _controls.update {
            it.copy(
                showCreatePostSheet = true,
                preselectedGroupForModal = group
            )
        }
    }

    fun dismissCreatePostSheet() {
        _controls.update {
            it.copy(showCreatePostSheet = false, preselectedGroupForModal = null)
        }
    }

    fun createGroup(
        name: String,
        mission: String,
        category: GroupCategory,
        stateCode: String,
        districtTag: String,
        city: String,
        websiteUrl: String?,
        organizationType: OrganizationType = OrganizationType.COMMUNITY_COALITION,
        contactEmail: String? = null,
        ein: String? = null,
        meetingCadence: String? = null,
        requestVerification: Boolean = false,
        onFeedback: (String) -> Unit
    ) {
        viewModelScope.launch {
            _controls.update { it.copy(isSubmitting = true) }
            val result = repository.createGroup(
                name = name,
                mission = mission,
                category = category,
                stateCode = stateCode,
                districtTag = districtTag,
                city = city,
                websiteUrl = websiteUrl,
                organizationType = organizationType,
                contactEmail = contactEmail,
                ein = ein,
                meetingCadence = meetingCadence,
                requestVerification = requestVerification
            )
            _controls.update { it.copy(isSubmitting = false) }
            result.onSuccess { newGroupId ->
                CivicAnalytics.logActionHubAction("org_created", stateCode)
                _controls.update {
                    it.copy(
                        showCreateGroupSheet = false,
                        activeOrganizationId = newGroupId
                    )
                }
                val suffix = if (requestVerification) " Verification request sent to Admin." else ""
                onFeedback("Registered \"$name\"!$suffix")
            }.onFailure { err ->
                onFeedback(err.message ?: "Could not register organization.")
            }
        }
    }

    fun updateOrganizationProfile(
        group: ActionGroup,
        name: String,
        mission: String,
        category: GroupCategory,
        city: String,
        websiteUrl: String?,
        organizationType: OrganizationType,
        contactEmail: String?,
        ein: String?,
        meetingCadence: String?,
        requestVerification: Boolean,
        onFeedback: (String) -> Unit
    ) {
        viewModelScope.launch {
            _controls.update { it.copy(isSubmitting = true) }
            val result = repository.updateOrganizationProfile(
                group = group,
                name = name,
                mission = mission,
                category = category,
                city = city,
                websiteUrl = websiteUrl,
                organizationType = organizationType,
                contactEmail = contactEmail,
                ein = ein,
                meetingCadence = meetingCadence,
                requestVerification = requestVerification
            )
            _controls.update { it.copy(isSubmitting = false) }
            result.onSuccess {
                onFeedback(
                    if (requestVerification) "Organization profile updated & submitted for Admin verification."
                    else "Organization profile updated."
                )
            }.onFailure { err ->
                onFeedback(err.message ?: "Could not update organization profile.")
            }
        }
    }

    fun toggleMembership(
        group: ActionGroup,
        currentlyMember: Boolean,
        onFeedback: (String) -> Unit
    ) {
        viewModelScope.launch {
            val result = repository.toggleGroupMembership(group, currentlyMember)
            result.onSuccess { nowMember ->
                CivicAnalytics.logActionHubAction(if (nowMember) "org_joined" else "org_left", group.stateCode)
                onFeedback(if (nowMember) "Joined ${group.name}" else "Left ${group.name}")
            }.onFailure { err ->
                onFeedback(err.message ?: "Could not update membership.")
            }
        }
    }

    fun scheduleEvent(
        group: ActionGroup,
        title: String,
        description: String,
        eventType: ActionEventType,
        locationName: String,
        dateLabel: String,
        scheduledEpochMs: Long,
        relatedBillNumber: String?,
        onFeedback: (String) -> Unit
    ) {
        viewModelScope.launch {
            _controls.update { it.copy(isSubmitting = true) }
            val result = repository.scheduleEvent(
                group = group,
                title = title,
                description = description,
                eventType = eventType,
                locationName = locationName,
                dateLabel = dateLabel,
                scheduledEpochMs = scheduledEpochMs,
                relatedBillNumber = relatedBillNumber
            )
            _controls.update { it.copy(isSubmitting = false) }
            result.onSuccess {
                CivicAnalytics.logActionHubAction("event_created", group.stateCode)
                _controls.update {
                    it.copy(
                        showScheduleEventSheet = false,
                        preselectedGroupForModal = null,
                        activeSection = CommunitySection.SCHEDULE
                    )
                }
                onFeedback("Scheduled \"$title\" for ${group.name}.")
            }.onFailure { err ->
                onFeedback(err.message ?: "Could not schedule event.")
            }
        }
    }

    fun toggleRsvp(
        event: ActionEvent,
        currentlyGoing: Boolean,
        onFeedback: (String) -> Unit
    ) {
        viewModelScope.launch {
            val result = repository.toggleEventRsvp(event, currentlyGoing)
            result.onSuccess { nowGoing ->
                CivicAnalytics.logActionHubAction(if (nowGoing) "event_rsvp" else "event_rsvp_cancelled", event.stateCode)
                onFeedback(if (nowGoing) "You're going to ${event.title}" else "Cancelled RSVP")
            }.onFailure { err ->
                onFeedback(err.message ?: "Could not update RSVP.")
            }
        }
    }

    fun createPost(
        group: ActionGroup,
        content: String,
        postType: ActionPostType,
        onFeedback: (String) -> Unit
    ) {
        viewModelScope.launch {
            _controls.update { it.copy(isSubmitting = true) }
            val result = repository.createPost(group, content, postType)
            _controls.update { it.copy(isSubmitting = false) }
            result.onSuccess {
                CivicAnalytics.logActionHubAction("post_published", group.stateCode)
                _controls.update {
                    it.copy(
                        showCreatePostSheet = false,
                        preselectedGroupForModal = null,
                        activeSection = CommunitySection.FEED
                    )
                }
                onFeedback("Posted update to ${group.name}.")
            }.onFailure { err ->
                onFeedback(err.message ?: "Could not publish update.")
            }
        }
    }

    fun reportContent(
        targetType: ReportTargetType,
        targetId: String,
        reason: ReportReason,
        details: String?,
        alsoHide: Boolean,
        onFeedback: (String) -> Unit
    ) {
        viewModelScope.launch {
            _controls.update { it.copy(isSubmitting = true) }
            val result = repository.reportContent(targetType, targetId, reason, details)
            if (result.isSuccess && alsoHide) {
                repository.hideItem(targetType, targetId)
            }
            _controls.update { it.copy(isSubmitting = false) }
            result.onSuccess {
                CivicAnalytics.logActionHubAction("content_reported")
                onFeedback(
                    if (alsoHide) "Report submitted and item hidden from your feed."
                    else "Report submitted. Thank you for helping keep Action Hub safe."
                )
            }.onFailure { err ->
                onFeedback(err.message ?: "Could not submit report.")
            }
        }
    }

    fun hideItem(
        targetType: ReportTargetType,
        targetId: String,
        onFeedback: (String) -> Unit
    ) {
        viewModelScope.launch {
            val result = repository.hideItem(targetType, targetId)
            result.onSuccess {
                onFeedback("${targetType.label} hidden from your feed.")
            }.onFailure { err ->
                onFeedback(err.message ?: "Could not hide item.")
            }
        }
    }

    fun unhideAllItems(onFeedback: (String) -> Unit) {
        viewModelScope.launch {
            val result = repository.clearHiddenItems()
            result.onSuccess { count ->
                onFeedback(
                    if (count > 0) "Restored $count hidden item${if (count == 1) "" else "s"}."
                    else "No hidden items to restore."
                )
            }.onFailure { err ->
                onFeedback(err.message ?: "Could not restore hidden items.")
            }
        }
    }

    fun deletePost(post: ActionPost, onFeedback: (String) -> Unit) {
        viewModelScope.launch {
            val result = repository.deletePost(post)
            result.onSuccess {
                onFeedback("Deleted update.")
            }.onFailure { err ->
                onFeedback(err.message ?: "Could not delete update.")
            }
        }
    }

    fun cancelEvent(event: ActionEvent, onFeedback: (String) -> Unit) {
        viewModelScope.launch {
            val result = repository.cancelEvent(event)
            result.onSuccess {
                onFeedback("Marked \"${event.title}\" as cancelled.")
            }.onFailure { err ->
                onFeedback(err.message ?: "Could not cancel event.")
            }
        }
    }

    fun deleteGroup(group: ActionGroup, onFeedback: (String) -> Unit) {
        viewModelScope.launch {
            val result = repository.deleteGroup(group)
            result.onSuccess {
                _controls.update { curr ->
                    if (curr.activeOrganizationId == group.id) curr.copy(activeOrganizationId = null) else curr
                }
                onFeedback("Deleted \"${group.name}\".")
            }.onFailure { err ->
                onFeedback(err.message ?: "Could not delete group.")
            }
        }
    }

    fun adminSetVerificationStatus(
        group: ActionGroup,
        status: VerificationStatus,
        onFeedback: (String) -> Unit
    ) {
        viewModelScope.launch {
            val result = repository.adminSetVerificationStatus(group.id, status)
            result.onSuccess {
                onFeedback("${group.name} marked as ${status.label}.")
            }.onFailure { err ->
                onFeedback(err.message ?: "Admin verification update failed.")
            }
        }
    }

    fun adminResolveReport(
        report: ContentReport,
        resolution: ReportStatus,
        removeReportedContent: Boolean,
        onFeedback: (String) -> Unit
    ) {
        viewModelScope.launch {
            if (removeReportedContent) {
                repository.adminDeleteContent(report.parsedTargetType(), report.targetId)
            }
            val result = repository.adminResolveReport(report.id, resolution)
            result.onSuccess {
                onFeedback(
                    if (removeReportedContent) "Removed content and marked report resolved."
                    else "Report marked as ${resolution.label.lowercase()}."
                )
            }.onFailure { err ->
                onFeedback(err.message ?: "Could not update report.")
            }
        }
    }

    fun adminRemoveContent(
        targetType: ReportTargetType,
        targetId: String,
        label: String,
        onFeedback: (String) -> Unit
    ) {
        viewModelScope.launch {
            val result = repository.adminDeleteContent(targetType, targetId)
            result.onSuccess {
                onFeedback("Removed $label.")
            }.onFailure { err ->
                onFeedback(err.message ?: "Could not remove item.")
            }
        }
    }

    fun adminCancelEvent(event: ActionEvent, onFeedback: (String) -> Unit) {
        viewModelScope.launch {
            val result = repository.adminCancelEvent(event.id)
            result.onSuccess {
                onFeedback("Cancelled \"${event.title}\".")
            }.onFailure { err ->
                onFeedback(err.message ?: "Could not cancel event.")
            }
        }
    }

    private companion object {
        const val TAG = "CommunityHubVM"
    }
}
