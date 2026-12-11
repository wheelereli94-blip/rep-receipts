package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class GroupCategory(val label: String) {
    ENVIRONMENT("Clean Air & Water"),
    HOUSING("Housing & Zoning"),
    EDUCATION("Schools & Youth"),
    HEALTHCARE("Public Health"),
    INFRASTRUCTURE("Infrastructure"),
    CIVIC_OVERSIGHT("Civic Oversight");

    companion object {
        fun fromRaw(raw: String): GroupCategory =
            entries.firstOrNull { it.name == raw } ?: CIVIC_OVERSIGHT
    }
}

enum class ActionEventType(val label: String) {
    MEETUP("Community Meetup"),
    TOWN_HALL("Town Hall"),
    HEARING("Public Hearing"),
    CANVASS("Neighborhood Canvass"),
    CALL_BANK("Call & Letter Bank");

    companion object {
        fun fromRaw(raw: String): ActionEventType =
            entries.firstOrNull { it.name == raw } ?: MEETUP
    }
}

enum class ActionPostType(val label: String) {
    UPDATE("Update"),
    ACTION_ALERT("Action Alert"),
    EVENT_CALLOUT("Event Callout"),
    DISCUSSION("Discussion");

    companion object {
        fun fromRaw(raw: String): ActionPostType =
            entries.firstOrNull { it.name == raw } ?: UPDATE
    }
}

enum class OrganizationType(val label: String, val badgeLabel: String) {
    NONPROFIT_501C3("501(c)(3) Nonprofit", "501(c)(3)"),
    ADVOCACY_501C4("501(c)(4) Advocacy", "501(c)(4)"),
    COMMUNITY_COALITION("Local Coalition", "Coalition"),
    GRASSROOTS("Grassroots Group", "Grassroots"),
    STUDENT_CIVIC("Student / Youth Civic", "Student Civic");

    companion object {
        fun fromRaw(raw: String?): OrganizationType =
            entries.firstOrNull { it.name == raw } ?: COMMUNITY_COALITION
    }
}

enum class VerificationStatus(val label: String) {
    UNVERIFIED("Standard"),
    PENDING("Pending Review"),
    VERIFIED("Verified"),
    REJECTED("Not Approved");

    companion object {
        fun fromRaw(raw: String?): VerificationStatus =
            entries.firstOrNull { it.name == raw } ?: UNVERIFIED
    }
}

@Keep
@IgnoreExtraProperties
data class ActionGroup(
    @DocumentId val id: String = "",
    val creatorId: String = "",
    val creatorName: String = "",
    val name: String = "",
    val mission: String = "",
    val category: String = GroupCategory.ENVIRONMENT.name,
    val stateCode: String = "ME",
    val districtTag: String = "ME-01",
    val city: String = "",
    val websiteUrl: String? = null,
    val organizationType: String = OrganizationType.COMMUNITY_COALITION.name,
    val contactEmail: String? = null,
    val ein: String? = null,
    val meetingCadence: String? = null,
    val verificationStatus: String = VerificationStatus.UNVERIFIED.name,
    val memberCount: Long = 1L,
    val visibility: String = "PUBLIC",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun parsedCategory(): GroupCategory = GroupCategory.fromRaw(category)
    fun parsedOrgType(): OrganizationType = OrganizationType.fromRaw(organizationType)
    fun parsedVerificationStatus(): VerificationStatus = VerificationStatus.fromRaw(verificationStatus)
}

@Keep
@IgnoreExtraProperties
data class UserMembership(
    @DocumentId val id: String = "",
    val userId: String = "",
    val groupId: String = "",
    val groupName: String = "",
    val role: String = "MEMBER",
    @ServerTimestamp val joinedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ActionEvent(
    @DocumentId val id: String = "",
    val groupId: String = "",
    val groupName: String = "",
    val creatorId: String = "",
    val creatorName: String = "",
    val title: String = "",
    val description: String = "",
    val eventType: String = ActionEventType.MEETUP.name,
    val locationName: String = "",
    val dateLabel: String = "",
    val scheduledEpochMs: Long = 0L,
    val stateCode: String = "ME",
    val districtTag: String = "ME-01",
    val relatedBillNumber: String? = null,
    val rsvpCount: Long = 1L,
    val status: String = "SCHEDULED",
    val visibility: String = "PUBLIC",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun parsedEventType(): ActionEventType = ActionEventType.fromRaw(eventType)
}

@Keep
@IgnoreExtraProperties
data class UserEventRsvp(
    @DocumentId val id: String = "",
    val userId: String = "",
    val eventId: String = "",
    val eventTitle: String = "",
    val status: String = "GOING",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ActionPost(
    @DocumentId val id: String = "",
    val groupId: String = "",
    val groupName: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val content: String = "",
    val postType: String = ActionPostType.UPDATE.name,
    val stateCode: String = "ME",
    val visibility: String = "PUBLIC",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun parsedPostType(): ActionPostType = ActionPostType.fromRaw(postType)
}

enum class ReportTargetType(val label: String) {
    GROUP("Group"),
    EVENT("Event"),
    POST("Update")
}

enum class ReportReason(val label: String) {
    SPAM("Spam or self-promotion"),
    HARASSMENT("Harassment or hate speech"),
    MISINFORMATION("Misleading civic info"),
    UNSAFE_OR_ILLEGAL("Unsafe or unlawful activity"),
    OTHER("Other safety concern")
}

enum class ReportStatus(val label: String) {
    OPEN("Open"),
    RESOLVED("Resolved"),
    DISMISSED("Dismissed");

    companion object {
        fun fromRaw(raw: String?): ReportStatus =
            entries.firstOrNull { it.name == raw } ?: OPEN
    }
}

@Keep
@IgnoreExtraProperties
data class ContentReport(
    @DocumentId val id: String = "",
    val reporterId: String = "",
    val targetType: String = ReportTargetType.POST.name,
    val targetId: String = "",
    val reason: String = ReportReason.OTHER.name,
    val details: String? = null,
    val status: String = ReportStatus.OPEN.name,
    val reviewedBy: String? = null,
    @ServerTimestamp val reviewedAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    fun parsedTargetType(): ReportTargetType =
        ReportTargetType.entries.firstOrNull { it.name == targetType } ?: ReportTargetType.POST
    fun parsedReason(): ReportReason =
        ReportReason.entries.firstOrNull { it.name == reason } ?: ReportReason.OTHER
    fun parsedStatus(): ReportStatus = ReportStatus.fromRaw(status)
}

@Keep
@IgnoreExtraProperties
data class HiddenItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val targetType: String = ReportTargetType.POST.name,
    val targetId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

