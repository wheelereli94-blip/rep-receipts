package com.example.data.firebase

import android.content.Context
import com.example.R
import com.example.data.model.ActionEvent
import com.example.data.model.ActionEventType
import com.example.data.model.ActionGroup
import com.example.data.model.ActionPost
import com.example.data.model.ActionPostType
import com.example.data.model.ContentReport
import com.example.data.model.GroupCategory
import com.example.data.model.HiddenItem
import com.example.data.model.OrganizationType
import com.example.data.model.ReportReason
import com.example.data.model.ReportStatus
import com.example.data.model.ReportTargetType
import com.example.data.model.UserEventRsvp
import com.example.data.model.UserMembership
import com.example.data.model.VerificationStatus
import com.example.util.SafeUrlValidator
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class CommunityRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google before accessing the Community Action Hub.")
    }

    private fun currentDisplayName(): String {
        val raw = auth.currentUser?.displayName?.trim().orEmpty()
        return raw.ifBlank { "Community Member" }.take(80)
    }

    fun observePublicGroups(userId: String): Flow<List<ActionGroup>> = flow {
        val path = "action_groups"
        emitAll(
            db.collection(path)
                .whereEqualTo("visibility", "PUBLIC")
                .limit(100)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ActionGroup::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    logScopedStreamError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    fun observePublicEvents(userId: String): Flow<List<ActionEvent>> = flow {
        val path = "action_events"
        emitAll(
            db.collection(path)
                .whereEqualTo("visibility", "PUBLIC")
                .limit(100)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ActionEvent::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.scheduledEpochMs }
                }
                .catch { error ->
                    logScopedStreamError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    fun observePublicPosts(userId: String): Flow<List<ActionPost>> = flow {
        val path = "action_posts"
        emitAll(
            db.collection(path)
                .whereEqualTo("visibility", "PUBLIC")
                .limit(100)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ActionPost::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    logScopedStreamError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    fun observeUserMemberships(userId: String): Flow<Set<String>> = flow {
        val path = "users/$userId/memberships"
        emitAll(
            db.collection("users").document(userId).collection("memberships")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        UserMembership::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).map { it.groupId.ifBlank { it.id } }.toSet()
                }
                .catch { error ->
                    logScopedStreamError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    fun observeUserRsvps(userId: String): Flow<Set<String>> = flow {
        val path = "users/$userId/event_rsvps"
        emitAll(
            db.collection("users").document(userId).collection("event_rsvps")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        UserEventRsvp::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).map { it.eventId.ifBlank { it.id } }.toSet()
                }
                .catch { error ->
                    logScopedStreamError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    suspend fun createGroup(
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
        requestVerification: Boolean = false
    ): Result<String> {
        var docPath = "action_groups"
        return try {
            val uid = requireUserId()
            val cleanName = name.trim()
            val cleanMission = mission.trim()
            val cleanCity = city.trim()
            val cleanState = stateCode.trim().uppercase().take(2)
            val cleanDistrict = districtTag.trim().uppercase().take(12)
            val rawWebsite = websiteUrl?.trim()?.takeIf { it.isNotEmpty() }
            val cleanWebsite = if (rawWebsite != null) {
                SafeUrlValidator.sanitizePublicHttpsUrl(rawWebsite)
                    ?: throw IllegalArgumentException("Website must be a valid public https:// link (e.g., example.org).")
            } else {
                null
            }
            val cleanEmail = contactEmail?.trim()?.takeIf { it.isNotEmpty() }?.take(120)
            if (cleanEmail != null) {
                require(cleanEmail.contains("@") && cleanEmail.contains(".") && !cleanEmail.contains(" ")) {
                    "Provide a valid public contact email address."
                }
            }
            val cleanEin = ein?.trim()?.takeIf { it.isNotEmpty() }?.take(24)
            val cleanCadence = meetingCadence?.trim()?.takeIf { it.isNotEmpty() }?.take(100)
            val initialVerification = if (requestVerification || organizationType == OrganizationType.NONPROFIT_501C3 || organizationType == OrganizationType.ADVOCACY_501C4) {
                VerificationStatus.PENDING.name
            } else {
                VerificationStatus.UNVERIFIED.name
            }

            require(cleanName.length in 3..100) { "Organization name must be between 3 and 100 characters." }
            require(cleanMission.length in 10..500) { "Mission statement must be at least 10 characters." }
            require(cleanCity.length in 2..80) { "Town or city must be between 2 and 80 characters." }
            require(cleanState.length == 2) { "State code must be 2 letters." }

            val groupRef = db.collection("action_groups").document()
            docPath = groupRef.path
            val groupId = groupRef.id
            val displayName = currentDisplayName()

            val groupPayload = mapOf(
                "creatorId" to uid,
                "creatorName" to displayName,
                "name" to cleanName,
                "mission" to cleanMission,
                "category" to category.name,
                "stateCode" to cleanState,
                "districtTag" to cleanDistrict,
                "city" to cleanCity,
                "websiteUrl" to cleanWebsite,
                "organizationType" to organizationType.name,
                "contactEmail" to cleanEmail,
                "ein" to cleanEin,
                "meetingCadence" to cleanCadence,
                "verificationStatus" to initialVerification,
                "memberCount" to 1L,
                "visibility" to "PUBLIC",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            val memberRef = groupRef.collection("members").document(uid)
            val memberPayload = mapOf(
                "userId" to uid,
                "groupId" to groupId,
                "displayName" to displayName,
                "role" to "ORGANIZER",
                "joinedAt" to FieldValue.serverTimestamp()
            )

            val userMembershipRef = db.collection("users").document(uid)
                .collection("memberships").document(groupId)
            val userMembershipPayload = mapOf(
                "userId" to uid,
                "groupId" to groupId,
                "groupName" to cleanName,
                "role" to "ORGANIZER",
                "joinedAt" to FieldValue.serverTimestamp()
            )

            val batch = db.batch()
            batch.set(groupRef, groupPayload)
            batch.set(memberRef, memberPayload)
            batch.set(userMembershipRef, userMembershipPayload)
            batch.commit().await()

            Result.success(groupId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleGroupMembership(group: ActionGroup, currentlyMember: Boolean): Result<Boolean> {
        val docPath = "action_groups/${group.id}"
        return try {
            val uid = requireUserId()
            require(group.id.isNotBlank()) { "Invalid group ID." }
            if (currentlyMember && group.creatorId == uid) {
                return Result.failure(IllegalStateException("Organizers remain members of groups they founded."))
            }

            val groupRef = db.collection("action_groups").document(group.id)
            val memberRef = groupRef.collection("members").document(uid)
            val userMembershipRef = db.collection("users").document(uid)
                .collection("memberships").document(group.id)

            val batch = db.batch()
            if (currentlyMember) {
                batch.delete(memberRef)
                batch.delete(userMembershipRef)
                batch.update(
                    groupRef,
                    mapOf(
                        "memberCount" to FieldValue.increment(-1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                val displayName = currentDisplayName()
                batch.set(
                    memberRef,
                    mapOf(
                        "userId" to uid,
                        "groupId" to group.id,
                        "displayName" to displayName,
                        "role" to "MEMBER",
                        "joinedAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.set(
                    userMembershipRef,
                    mapOf(
                        "userId" to uid,
                        "groupId" to group.id,
                        "groupName" to group.name.take(100),
                        "role" to "MEMBER",
                        "joinedAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.update(
                    groupRef,
                    mapOf(
                        "memberCount" to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(!currentlyMember)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun scheduleEvent(
        group: ActionGroup,
        title: String,
        description: String,
        eventType: ActionEventType,
        locationName: String,
        dateLabel: String,
        scheduledEpochMs: Long,
        relatedBillNumber: String?
    ): Result<String> {
        var docPath = "action_events"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim()
            val cleanDesc = description.trim()
            val cleanLocation = locationName.trim()
            val cleanDateLabel = dateLabel.trim()
            val cleanBill = relatedBillNumber?.trim()?.takeIf { it.isNotEmpty() }?.take(30)

            require(group.id.isNotBlank()) { "Choose a hosting group first." }
            require(cleanTitle.length in 3..120) { "Event title must be 3 to 120 characters." }
            require(cleanDesc.length in 5..600) { "Description must be at least 5 characters." }
            require(cleanLocation.length in 2..120) { "Venue or meeting link must be at least 2 characters." }
            require(cleanDateLabel.length in 3..60) { "Provide a date and time label." }
            require(scheduledEpochMs > 0L) { "Invalid scheduled date." }

            val eventRef = db.collection("action_events").document()
            docPath = eventRef.path
            val eventId = eventRef.id
            val displayName = currentDisplayName()

            val eventPayload = mapOf(
                "groupId" to group.id,
                "groupName" to group.name.take(100),
                "creatorId" to uid,
                "creatorName" to displayName,
                "title" to cleanTitle,
                "description" to cleanDesc,
                "eventType" to eventType.name,
                "locationName" to cleanLocation,
                "dateLabel" to cleanDateLabel,
                "scheduledEpochMs" to scheduledEpochMs,
                "stateCode" to group.stateCode,
                "districtTag" to group.districtTag,
                "relatedBillNumber" to cleanBill,
                "rsvpCount" to 1L,
                "status" to "SCHEDULED",
                "visibility" to "PUBLIC",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            val rsvpRef = eventRef.collection("rsvps").document(uid)
            val rsvpPayload = mapOf(
                "userId" to uid,
                "eventId" to eventId,
                "displayName" to displayName,
                "status" to "GOING",
                "createdAt" to FieldValue.serverTimestamp()
            )

            val userRsvpRef = db.collection("users").document(uid)
                .collection("event_rsvps").document(eventId)
            val userRsvpPayload = mapOf(
                "userId" to uid,
                "eventId" to eventId,
                "eventTitle" to cleanTitle,
                "status" to "GOING",
                "createdAt" to FieldValue.serverTimestamp()
            )

            val batch = db.batch()
            batch.set(eventRef, eventPayload)
            batch.set(rsvpRef, rsvpPayload)
            batch.set(userRsvpRef, userRsvpPayload)
            batch.commit().await()

            Result.success(eventId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleEventRsvp(event: ActionEvent, currentlyGoing: Boolean): Result<Boolean> {
        val docPath = "action_events/${event.id}"
        return try {
            val uid = requireUserId()
            require(event.id.isNotBlank()) { "Invalid event ID." }
            require(event.status == "SCHEDULED") { "RSVPs are closed for this event." }

            val eventRef = db.collection("action_events").document(event.id)
            val rsvpRef = eventRef.collection("rsvps").document(uid)
            val userRsvpRef = db.collection("users").document(uid)
                .collection("event_rsvps").document(event.id)

            val batch = db.batch()
            if (currentlyGoing) {
                batch.delete(rsvpRef)
                batch.delete(userRsvpRef)
                batch.update(
                    eventRef,
                    mapOf(
                        "rsvpCount" to FieldValue.increment(-1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                val displayName = currentDisplayName()
                batch.set(
                    rsvpRef,
                    mapOf(
                        "userId" to uid,
                        "eventId" to event.id,
                        "displayName" to displayName,
                        "status" to "GOING",
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.set(
                    userRsvpRef,
                    mapOf(
                        "userId" to uid,
                        "eventId" to event.id,
                        "eventTitle" to event.title.take(120),
                        "status" to "GOING",
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.update(
                    eventRef,
                    mapOf(
                        "rsvpCount" to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(!currentlyGoing)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun createPost(
        group: ActionGroup,
        content: String,
        postType: ActionPostType
    ): Result<String> {
        var docPath = "action_posts"
        return try {
            val uid = requireUserId()
            val cleanContent = content.trim()
            require(group.id.isNotBlank()) { "Choose a group first." }
            require(cleanContent.length in 3..800) { "Update must be between 3 and 800 characters." }

            val postRef = db.collection("action_posts").document()
            docPath = postRef.path
            val payload = mapOf(
                "groupId" to group.id,
                "groupName" to group.name.take(100),
                "authorId" to uid,
                "authorName" to currentDisplayName(),
                "content" to cleanContent,
                "postType" to postType.name,
                "stateCode" to group.stateCode,
                "visibility" to "PUBLIC",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            postRef.set(payload).await()
            Result.success(postRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    fun observeUserHiddenItems(userId: String): Flow<Set<String>> = flow {
        val path = "users/$userId/hidden_items"
        emitAll(
            db.collection("users").document(userId).collection("hidden_items")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        HiddenItem::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).map { item ->
                        item.id.ifBlank { "${item.targetType}_${item.targetId}" }
                    }.toSet()
                }
                .catch { error ->
                    logScopedStreamError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    suspend fun reportContent(
        targetType: ReportTargetType,
        targetId: String,
        reason: ReportReason,
        details: String?
    ): Result<Unit> {
        var docPath = "content_reports"
        return try {
            val uid = requireUserId()
            val cleanTargetId = targetId.trim()
            val cleanDetails = details?.trim()?.takeIf { it.isNotEmpty() }?.take(500)
            require(cleanTargetId.isNotEmpty() && cleanTargetId.length <= 128) { "Invalid item reference." }

            val reportRef = db.collection("content_reports").document()
            docPath = reportRef.path
            val payload = mapOf(
                "reporterId" to uid,
                "targetType" to targetType.name,
                "targetId" to cleanTargetId,
                "reason" to reason.name,
                "details" to cleanDetails,
                "status" to "OPEN",
                "createdAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            reportRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun hideItem(targetType: ReportTargetType, targetId: String): Result<Unit> {
        var docPath = "users/hidden_items"
        return try {
            val uid = requireUserId()
            val cleanTargetId = targetId.trim()
            require(cleanTargetId.isNotEmpty() && cleanTargetId.length <= 128) { "Invalid item reference." }

            val itemKey = "${targetType.name}_$cleanTargetId"
            val itemRef = db.collection("users").document(uid)
                .collection("hidden_items").document(itemKey)
            docPath = itemRef.path

            itemRef.set(
                mapOf(
                    "userId" to uid,
                    "targetType" to targetType.name,
                    "targetId" to cleanTargetId,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun clearHiddenItems(): Result<Int> {
        var docPath = "users/hidden_items"
        return try {
            val uid = requireUserId()
            val colRef = db.collection("users").document(uid).collection("hidden_items")
            docPath = colRef.path
            val snapshot = colRef.get().await()
            if (snapshot.isEmpty) return Result.success(0)

            val batch = db.batch()
            snapshot.documents.forEach { batch.delete(it.reference) }
            batch.commit().await()
            Result.success(snapshot.size())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deletePost(post: ActionPost): Result<Unit> {
        val docPath = "action_posts/${post.id}"
        return try {
            val uid = requireUserId()
            require(post.id.isNotBlank()) { "Invalid post reference." }
            require(post.authorId == uid) { "Only the author can delete this update." }

            db.collection("action_posts").document(post.id).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun cancelEvent(event: ActionEvent): Result<Unit> {
        val docPath = "action_events/${event.id}"
        return try {
            val uid = requireUserId()
            require(event.id.isNotBlank()) { "Invalid event reference." }
            require(event.creatorId == uid) { "Only the organizer can cancel this event." }

            db.collection("action_events").document(event.id)
                .update(
                    mapOf(
                        "status" to "CANCELLED",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteGroup(group: ActionGroup): Result<Unit> {
        val docPath = "action_groups/${group.id}"
        return try {
            val uid = requireUserId()
            require(group.id.isNotBlank()) { "Invalid group reference." }
            require(group.creatorId == uid) { "Only the organizer can delete this group." }

            val groupRef = db.collection("action_groups").document(group.id)
            val userMembershipRef = db.collection("users").document(uid)
                .collection("memberships").document(group.id)
            val batch = db.batch()
            batch.delete(groupRef)
            batch.delete(userMembershipRef)
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateOrganizationProfile(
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
        requestVerification: Boolean
    ): Result<Unit> {
        val docPath = "action_groups/${group.id}"
        return try {
            val uid = requireUserId()
            require(group.id.isNotBlank()) { "Invalid organization ID." }
            require(group.creatorId == uid) { "Only the organizer can edit this organization profile." }

            val cleanName = name.trim()
            val cleanMission = mission.trim()
            val cleanCity = city.trim()
            val rawWebsite = websiteUrl?.trim()?.takeIf { it.isNotEmpty() }
            val cleanWebsite = if (rawWebsite != null) {
                SafeUrlValidator.sanitizePublicHttpsUrl(rawWebsite)
                    ?: throw IllegalArgumentException("Website must be a valid public https:// link.")
            } else {
                null
            }
            val cleanEmail = contactEmail?.trim()?.takeIf { it.isNotEmpty() }?.take(120)
            if (cleanEmail != null) {
                require(cleanEmail.contains("@") && cleanEmail.contains(".") && !cleanEmail.contains(" ")) {
                    "Provide a valid contact email address."
                }
            }
            val cleanEin = ein?.trim()?.takeIf { it.isNotEmpty() }?.take(24)
            val cleanCadence = meetingCadence?.trim()?.takeIf { it.isNotEmpty() }?.take(100)

            require(cleanName.length in 3..100) { "Organization name must be between 3 and 100 characters." }
            require(cleanMission.length in 10..500) { "Mission statement must be at least 10 characters." }
            require(cleanCity.length in 2..80) { "Town or city must be between 2 and 80 characters." }

            val updates = mutableMapOf<String, Any>(
                "name" to cleanName,
                "mission" to cleanMission,
                "category" to category.name,
                "city" to cleanCity,
                "organizationType" to organizationType.name,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            updates["websiteUrl"] = cleanWebsite ?: FieldValue.delete()
            updates["contactEmail"] = cleanEmail ?: FieldValue.delete()
            updates["ein"] = cleanEin ?: FieldValue.delete()
            updates["meetingCadence"] = cleanCadence ?: FieldValue.delete()
            if (requestVerification && group.parsedVerificationStatus() != VerificationStatus.VERIFIED) {
                updates["verificationStatus"] = VerificationStatus.PENDING.name
            }

            db.collection("action_groups").document(group.id).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    fun observeIsAdmin(userId: String): Flow<Boolean> = flow {
        emitAll(
            db.collection("admins").document(userId)
                .snapshots()
                .map { snapshot -> snapshot.exists() }
                .catch {
                    emit(false)
                }
        )
    }

    fun observeAllReports(userId: String): Flow<List<ContentReport>> = flow {
        val path = "content_reports"
        emitAll(
            db.collection(path)
                .limit(100)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ContentReport::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    logScopedStreamError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    suspend fun adminSetVerificationStatus(groupId: String, status: VerificationStatus): Result<Unit> {
        val docPath = "action_groups/$groupId"
        return try {
            requireUserId()
            require(groupId.isNotBlank()) { "Invalid organization ID." }
            db.collection("action_groups").document(groupId)
                .update(
                    mapOf(
                        "verificationStatus" to status.name,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun adminResolveReport(reportId: String, resolution: ReportStatus): Result<Unit> {
        val docPath = "content_reports/$reportId"
        return try {
            val adminUid = requireUserId()
            require(reportId.isNotBlank()) { "Invalid report ID." }
            require(resolution == ReportStatus.RESOLVED || resolution == ReportStatus.DISMISSED) {
                "Resolution must be RESOLVED or DISMISSED."
            }
            db.collection("content_reports").document(reportId)
                .update(
                    mapOf(
                        "status" to resolution.name,
                        "reviewedBy" to adminUid,
                        "reviewedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun adminDeleteContent(targetType: ReportTargetType, targetId: String): Result<Unit> {
        val collection = when (targetType) {
            ReportTargetType.GROUP -> "action_groups"
            ReportTargetType.EVENT -> "action_events"
            ReportTargetType.POST -> "action_posts"
        }
        val docPath = "$collection/$targetId"
        return try {
            requireUserId()
            require(targetId.isNotBlank()) { "Invalid item ID." }
            db.collection(collection).document(targetId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun adminCancelEvent(eventId: String): Result<Unit> {
        val docPath = "action_events/$eventId"
        return try {
            requireUserId()
            require(eventId.isNotBlank()) { "Invalid event ID." }
            db.collection("action_events").document(eventId)
                .update(
                    mapOf(
                        "status" to "CANCELLED",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }


    private fun logScopedStreamError(
        error: Throwable,
        operationType: OperationType,
        path: String,
        scopedUid: String
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) return
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == scopedUid) {
            handleFirestoreError(exceptionToLog, operationType, path)
        }
    }
}
