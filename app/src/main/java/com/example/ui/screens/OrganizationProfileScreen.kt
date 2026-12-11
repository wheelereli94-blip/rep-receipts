package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.provider.CalendarContract
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.ActionEvent
import com.example.data.model.ActionGroup
import com.example.data.model.ActionPost
import com.example.data.model.ActionPostType
import com.example.data.model.GroupCategory
import com.example.data.model.OrganizationType
import com.example.data.model.ReportTargetType
import com.example.data.model.VerificationStatus
import com.example.ui.components.AppleGroupedCard
import com.example.ui.components.AppleInsetDivider
import com.example.ui.components.AppleSectionHeader
import com.example.ui.components.AppleSegmentedControl
import com.example.ui.theme.AppleTertiaryFill
import com.example.ui.theme.AppleYellow
import com.example.ui.theme.AppleYellowContainer
import com.example.ui.theme.CrimsonContainer
import com.example.ui.theme.CrimsonMismatch
import com.example.ui.theme.ElevatedCard
import com.example.ui.theme.ElevatedCardHigh
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldMatch
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.MutedSlateText
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.OffWhiteText
import com.example.ui.theme.PartyDemocrat
import com.example.ui.theme.PartyDemocratContainer
import com.example.ui.theme.PartyIndependent
import com.example.ui.theme.PartyIndependentContainer
import com.example.ui.theme.SafetyOrange
import com.example.ui.theme.SafetyOrangeContainer
import com.example.ui.theme.SubtleBorder
import com.example.ui.theme.SubtleSlateText
import com.example.util.SafeUrlValidator
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class OrgPageTab(val label: String) {
    FEED("Feed"),
    SCHEDULE("Schedule"),
    ABOUT("About")
}

@Composable
fun OrganizationProfileScreen(
    group: ActionGroup,
    events: List<ActionEvent>,
    posts: List<ActionPost>,
    currentUserId: String,
    isMember: Boolean,
    rsvpedEventIds: Set<String>,
    remindedEventIds: Set<String>,
    isSubmitting: Boolean,
    onBack: () -> Unit,
    onToggleJoin: () -> Unit,
    onScheduleEvent: () -> Unit,
    onCreatePost: () -> Unit,
    onToggleRsvp: (ActionEvent, Boolean) -> Unit,
    onToggleReminder: (ActionEvent, Boolean) -> Unit,
    onUpdateProfile: (
        name: String,
        mission: String,
        category: GroupCategory,
        city: String,
        websiteUrl: String?,
        orgType: OrganizationType,
        contactEmail: String?,
        ein: String?,
        meetingCadence: String?,
        requestVerification: Boolean
    ) -> Unit,
    onDeleteGroup: () -> Unit,
    onDeletePost: (ActionPost) -> Unit,
    onCancelEvent: (ActionEvent) -> Unit,
    onReportTarget: (ReportTargetType, String, String) -> Unit,
    onFeedback: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val isOrganizer = group.creatorId == currentUserId
    var activeTab by remember { mutableStateOf(OrgPageTab.FEED) }
    var showEditSheet by remember { mutableStateOf(false) }
    var confirmDeleteOrg by remember { mutableStateOf(false) }

    val orgEvents = remember(events, group.id) { events.filter { it.groupId == group.id } }
    val orgPosts = remember(posts, group.id) { posts.filter { it.groupId == group.id } }
    val orgType = group.parsedOrgType()
    val verification = group.parsedVerificationStatus()

    fun shareOrganizationPage() {
        val shareText = buildString {
            appendLine(group.name)
            appendLine("${orgType.label} · ${group.city}, ${group.stateCode} (${group.districtTag})")
            appendLine()
            appendLine(group.mission)
            group.meetingCadence?.takeIf { it.isNotBlank() }?.let {
                appendLine("Meetings: $it")
            }
            SafeUrlValidator.sanitizePublicHttpsUrl(group.websiteUrl)?.let {
                appendLine("Website: $it")
            }
            appendLine("\nJoin us on RepReceipts Action Hub.")
        }.trim()
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, group.name)
            putExtra(Intent.EXTRA_TEXT, shareText)
        }
        runCatching {
            context.startActivity(Intent.createChooser(intent, "Share ${group.name}"))
        }.onFailure {
            onFeedback("Unable to open share sheet.")
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBg),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .testTag("org_profile_screen"),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Compact Apple Navigation Bar
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(ElevatedCard)
                            .clickable { onBack() }
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                            .testTag("org_profile_back_button"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back to Action Hub",
                            tint = OffWhiteText,
                            modifier = Modifier.size(17.dp)
                        )
                        Text(
                            text = "Action Hub",
                            style = MaterialTheme.typography.labelMedium,
                            color = OffWhiteText
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (isOrganizer) {
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(ElevatedCard)
                                    .clickable { showEditSheet = true }
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                                    .testTag("org_edit_profile_button"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Edit,
                                    contentDescription = "Edit organization profile",
                                    tint = SafetyOrange,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = "Edit",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = OffWhiteText
                                )
                            }
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(ElevatedCard)
                                    .clickable { onReportTarget(ReportTargetType.GROUP, group.id, group.name) }
                                    .testTag("org_report_button"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Flag,
                                    contentDescription = "Report organization",
                                    tint = MutedSlateText,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(ElevatedCard)
                                .clickable { shareOrganizationPage() }
                                .testTag("org_share_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.IosShare,
                                contentDescription = "Share organization page",
                                tint = OffWhiteText,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                }
            }

            // 2. Organization Hero Profile Card
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = ElevatedCard,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Badges Row: Org Type + Verification Badge + District
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(PartyDemocratContainer)
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = orgType.label,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = PartyDemocrat
                                )
                            }

                            if (verification == VerificationStatus.VERIFIED) {
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(EmeraldContainer)
                                        .padding(horizontal = 9.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Verified,
                                        contentDescription = "Verified organization",
                                        tint = EmeraldMatch,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = "Verified",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = EmeraldMatch
                                    )
                                }
                            } else if (verification == VerificationStatus.PENDING && isOrganizer) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(AppleYellowContainer)
                                        .padding(horizontal = 9.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = "Verification Pending",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = AppleYellow
                                    )
                                }
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Text(
                                text = group.name,
                                style = MaterialTheme.typography.headlineSmall,
                                color = OffWhiteText
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.LocationOn,
                                    contentDescription = null,
                                    tint = SubtleSlateText,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = "${group.city}, ${group.stateCode} · ${group.districtTag} · ${group.memberCount} ${if (group.memberCount == 1L) "member" else "members"}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MutedSlateText
                                )
                            }
                            if (!group.meetingCadence.isNullOrBlank()) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Schedule,
                                        contentDescription = null,
                                        tint = SubtleSlateText,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = group.meetingCadence,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MutedSlateText
                                    )
                                }
                            }
                        }

                        Text(
                            text = group.mission,
                            style = MaterialTheme.typography.bodyMedium,
                            color = OffWhiteText.copy(alpha = 0.88f)
                        )

                        // Primary Action Row: Join + Post + Schedule
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = onToggleJoin,
                                enabled = !isOrganizer,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = when {
                                        isOrganizer -> EmeraldContainer
                                        isMember -> ElevatedCardHigh
                                        else -> SafetyOrange
                                    },
                                    contentColor = if (isOrganizer) EmeraldMatch else OffWhiteText,
                                    disabledContainerColor = EmeraldContainer,
                                    disabledContentColor = EmeraldMatch
                                ),
                                shape = RoundedCornerShape(13.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                                    .testTag("org_page_join_button")
                            ) {
                                Text(
                                    text = when {
                                        isOrganizer -> "Organizer"
                                        isMember -> "Joined"
                                        else -> "Join Group"
                                    },
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }

                            Button(
                                onClick = onScheduleEvent,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ElevatedCardHigh,
                                    contentColor = OffWhiteText
                                ),
                                shape = RoundedCornerShape(13.dp),
                                modifier = Modifier
                                    .height(44.dp)
                                    .testTag("org_page_schedule_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CalendarMonth,
                                    contentDescription = null,
                                    tint = PartyDemocrat,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text("Event", style = MaterialTheme.typography.labelLarge)
                            }

                            Button(
                                onClick = onCreatePost,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ElevatedCardHigh,
                                    contentColor = OffWhiteText
                                ),
                                shape = RoundedCornerShape(13.dp),
                                modifier = Modifier
                                    .height(44.dp)
                                    .testTag("org_page_post_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Campaign,
                                    contentDescription = null,
                                    tint = SafetyOrange,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text("Post", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }

            // 3. Dedicated Org Segmented Tabs: Feed | Schedule | About
            item {
                AppleSegmentedControl(
                    items = OrgPageTab.entries,
                    selectedItem = activeTab,
                    labelProvider = { tab ->
                        when (tab) {
                            OrgPageTab.FEED -> "Feed (${orgPosts.size})"
                            OrgPageTab.SCHEDULE -> "Schedule (${orgEvents.size})"
                            OrgPageTab.ABOUT -> "About"
                        }
                    },
                    onSelect = { activeTab = it },
                    tagPrefix = "org_tab"
                )
            }

            // 4. Tab Content
            when (activeTab) {
                OrgPageTab.FEED -> {
                    if (orgPosts.isEmpty()) {
                        item {
                            OrgEmptySectionCard(
                                title = "No updates posted yet",
                                subtitle = "Share meeting recaps, local hearings, or action alerts directly on ${group.name}'s feed.",
                                ctaLabel = "Post First Update",
                                onCtaClick = onCreatePost
                            )
                        }
                    } else {
                        items(orgPosts, key = { it.id }) { post ->
                            OrgFeedPostCard(
                                post = post,
                                isAuthor = post.authorId == currentUserId,
                                onDelete = { onDeletePost(post) },
                                onReport = { onReportTarget(ReportTargetType.POST, post.id, post.groupName) }
                            )
                        }
                    }
                }

                OrgPageTab.SCHEDULE -> {
                    if (orgEvents.isEmpty()) {
                        item {
                            OrgEmptySectionCard(
                                title = "No scheduled events yet",
                                subtitle = "Schedule a town hall, public hearing, or neighborhood meetup for ${group.name} members.",
                                ctaLabel = "Schedule Event",
                                onCtaClick = onScheduleEvent
                            )
                        }
                    } else {
                        items(orgEvents, key = { it.id }) { event ->
                            val isGoing = rsvpedEventIds.contains(event.id)
                            val isReminded = remindedEventIds.contains(event.id)
                            OrgScheduleEventCard(
                                event = event,
                                isGoing = isGoing,
                                isReminded = isReminded,
                                isCreator = event.creatorId == currentUserId,
                                onToggleRsvp = { onToggleRsvp(event, isGoing) },
                                onToggleReminder = { onToggleReminder(event, isReminded) },
                                onAddToCalendar = {
                                    val calIntent = Intent(Intent.ACTION_INSERT).apply {
                                        data = CalendarContract.Events.CONTENT_URI
                                        putExtra(CalendarContract.Events.TITLE, "${event.title} (${event.groupName})")
                                        putExtra(CalendarContract.Events.EVENT_LOCATION, event.locationName)
                                        putExtra(CalendarContract.Events.DESCRIPTION, event.description)
                                        putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, event.scheduledEpochMs)
                                        putExtra(CalendarContract.EXTRA_EVENT_END_TIME, event.scheduledEpochMs + 2 * 60 * 60 * 1000L)
                                    }
                                    runCatching { context.startActivity(calIntent) }
                                        .onFailure { onFeedback("No calendar app available.") }
                                },
                                onCancelEvent = { onCancelEvent(event) }
                            )
                        }
                    }
                }

                OrgPageTab.ABOUT -> {
                    item {
                        AppleGroupedCard {
                            OrgAboutRow("Organization Type", orgType.label)
                            AppleInsetDivider()
                            OrgAboutRow("Focus Area", group.parsedCategory().label)
                            AppleInsetDivider()
                            OrgAboutRow("Verification Status", verification.label)
                            AppleInsetDivider()
                            OrgAboutRow("Location & District", "${group.city}, ${group.stateCode} (${group.districtTag})")
                            if (!group.meetingCadence.isNullOrBlank()) {
                                AppleInsetDivider()
                                OrgAboutRow("Regular Meetings", group.meetingCadence)
                            }
                            if (!group.ein.isNullOrBlank()) {
                                AppleInsetDivider()
                                OrgAboutRow("EIN / Tax ID", group.ein)
                            }
                            AppleInsetDivider()
                            OrgAboutRow("Founder / Organizer", group.creatorName)

                            val safeSite = SafeUrlValidator.sanitizePublicHttpsUrl(group.websiteUrl)
                            if (safeSite != null) {
                                AppleInsetDivider()
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            runCatching {
                                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(safeSite)))
                                            }.onFailure { onFeedback("Could not open website.") }
                                        }
                                        .padding(horizontal = 16.dp, vertical = 14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Official Website", style = MaterialTheme.typography.labelSmall, color = SubtleSlateText)
                                        Text(
                                            text = safeSite.removePrefix("https://"),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = PartyDemocrat,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                        contentDescription = "Open website",
                                        tint = PartyDemocrat,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }

                            val email = group.contactEmail?.takeIf { it.isNotBlank() }
                            if (email != null) {
                                AppleInsetDivider()
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            val mailIntent = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:$email"))
                                            runCatching { context.startActivity(mailIntent) }
                                                .onFailure { onFeedback("Email: $email") }
                                        }
                                        .padding(horizontal = 16.dp, vertical = 14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Contact Email", style = MaterialTheme.typography.labelSmall, color = SubtleSlateText)
                                        Text(email, style = MaterialTheme.typography.bodyMedium, color = PartyDemocrat)
                                    }
                                    Icon(
                                        imageVector = Icons.Rounded.Email,
                                        contentDescription = "Email organizer",
                                        tint = PartyDemocrat,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }

                    if (isOrganizer) {
                        item {
                            if (!confirmDeleteOrg) {
                                Button(
                                    onClick = { confirmDeleteOrg = true },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = CrimsonContainer,
                                        contentColor = CrimsonMismatch
                                    ),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("org_delete_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Delete Organization Page", style = MaterialTheme.typography.labelLarge)
                                }
                            } else {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Button(
                                        onClick = { confirmDeleteOrg = false },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = ElevatedCard,
                                            contentColor = OffWhiteText
                                        ),
                                        shape = RoundedCornerShape(13.dp),
                                        modifier = Modifier.weight(1f).height(46.dp)
                                    ) {
                                        Text("Cancel")
                                    }
                                    Button(
                                        onClick = {
                                            confirmDeleteOrg = false
                                            onDeleteGroup()
                                        },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = CrimsonMismatch,
                                            contentColor = OffWhiteText
                                        ),
                                        shape = RoundedCornerShape(13.dp),
                                        modifier = Modifier.weight(1f).height(46.dp)
                                    ) {
                                        Text("Confirm Delete")
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }

    if (showEditSheet) {
        EditOrganizationSheet(
            group = group,
            isSubmitting = isSubmitting,
            onDismiss = { showEditSheet = false },
            onSubmit = { name, mission, category, city, website, type, email, ein, cadence, reqVerify ->
                onUpdateProfile(name, mission, category, city, website, type, email, ein, cadence, reqVerify)
                showEditSheet = false
            }
        )
    }
}

@Composable
private fun OrgAboutRow(label: String, value: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 13.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = SubtleSlateText)
        Text(text = value, style = MaterialTheme.typography.bodyMedium, color = OffWhiteText)
    }
}

@Composable
private fun OrgEmptySectionCard(
    title: String,
    subtitle: String,
    ctaLabel: String,
    onCtaClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = ElevatedCard,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(text = title, style = MaterialTheme.typography.titleMedium, color = OffWhiteText)
            Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = MutedSlateText)
            Button(
                onClick = onCtaClick,
                colors = ButtonDefaults.buttonColors(containerColor = SafetyOrange, contentColor = OffWhiteText),
                shape = RoundedCornerShape(13.dp),
                modifier = Modifier.fillMaxWidth().height(46.dp)
            ) {
                Text(ctaLabel, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
private fun OrgFeedPostCard(
    post: ActionPost,
    isAuthor: Boolean,
    onDelete: () -> Unit,
    onReport: () -> Unit
) {
    val postType = post.parsedPostType()
    val (tint, bg) = when (postType) {
        ActionPostType.ACTION_ALERT -> CrimsonMismatch to CrimsonContainer
        ActionPostType.EVENT_CALLOUT -> PartyDemocrat to PartyDemocratContainer
        ActionPostType.DISCUSSION -> PartyIndependent to PartyIndependentContainer
        ActionPostType.UPDATE -> EmeraldMatch to EmeraldContainer
    }
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = ElevatedCard,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(bg)
                            .padding(horizontal = 9.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = postType.label,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = tint
                        )
                    }
                    Text(
                        text = post.authorName,
                        style = MaterialTheme.typography.labelSmall,
                        color = SubtleSlateText
                    )
                }

                if (isAuthor) {
                    Text(
                        text = "Delete",
                        style = MaterialTheme.typography.labelSmall,
                        color = CrimsonMismatch,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onDelete() }
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                } else {
                    Text(
                        text = "Report",
                        style = MaterialTheme.typography.labelSmall,
                        color = SubtleSlateText,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onReport() }
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
            Text(
                text = post.content,
                style = MaterialTheme.typography.bodyMedium,
                color = OffWhiteText.copy(alpha = 0.92f)
            )
        }
    }
}

@Composable
private fun OrgScheduleEventCard(
    event: ActionEvent,
    isGoing: Boolean,
    isReminded: Boolean,
    isCreator: Boolean,
    onToggleRsvp: () -> Unit,
    onToggleReminder: () -> Unit,
    onAddToCalendar: () -> Unit,
    onCancelEvent: () -> Unit
) {
    val isCancelled = event.status == "CANCELLED"
    val monthText = remember(event.scheduledEpochMs) {
        if (event.scheduledEpochMs > 0L) SimpleDateFormat("MMM", Locale.US).format(Date(event.scheduledEpochMs)).uppercase() else "TBD"
    }
    val dayText = remember(event.scheduledEpochMs) {
        if (event.scheduledEpochMs > 0L) SimpleDateFormat("d", Locale.US).format(Date(event.scheduledEpochMs)) else "—"
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = ElevatedCard,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Top
            ) {
                Column(
                    modifier = Modifier
                        .size(width = 48.dp, height = 52.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(ElevatedCardHigh),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(monthText, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = CrimsonMismatch)
                    Text(dayText, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = OffWhiteText)
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = if (isCancelled) "CANCELLED" else event.parsedEventType().label,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = if (isCancelled) CrimsonMismatch else SafetyOrange
                        )
                        if (!event.relatedBillNumber.isNullOrBlank()) {
                            Text(
                                text = "· ${event.relatedBillNumber}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                color = PartyDemocrat
                            )
                        }
                    }
                    Text(event.title, style = MaterialTheme.typography.titleSmall, color = OffWhiteText)
                    Text("${event.dateLabel} · ${event.locationName}", style = MaterialTheme.typography.bodySmall, color = MutedSlateText)
                    Text("${event.rsvpCount} going", style = MaterialTheme.typography.labelSmall, color = SubtleSlateText)
                }
            }

            Text(event.description, style = MaterialTheme.typography.bodySmall, color = OffWhiteText.copy(alpha = 0.86f))

            if (!isCancelled) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onToggleRsvp,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isGoing) EmeraldContainer else SafetyOrange,
                            contentColor = if (isGoing) EmeraldMatch else OffWhiteText
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).height(42.dp)
                    ) {
                        Icon(
                            imageVector = if (isGoing) Icons.Rounded.Check else Icons.Rounded.EventAvailable,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(if (isGoing) "Going" else "RSVP", style = MaterialTheme.typography.labelMedium)
                    }
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isReminded) SafetyOrangeContainer else ElevatedCardHigh)
                            .clickable { onToggleReminder() }
                            .testTag("org_remind_event_${event.id}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isReminded) Icons.Rounded.NotificationsActive else Icons.Rounded.NotificationsNone,
                            contentDescription = if (isReminded) "Remove event reminder" else "Remind me about event",
                            tint = if (isReminded) SafetyOrange else OffWhiteText,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Button(
                        onClick = onAddToCalendar,
                        colors = ButtonDefaults.buttonColors(containerColor = ElevatedCardHigh, contentColor = OffWhiteText),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.height(42.dp)
                    ) {
                        Text("Calendar", style = MaterialTheme.typography.labelMedium)
                    }
                    if (isCreator) {
                        Button(
                            onClick = onCancelEvent,
                            colors = ButtonDefaults.buttonColors(containerColor = CrimsonContainer, contentColor = CrimsonMismatch),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.height(42.dp)
                        ) {
                            Text("Cancel", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditOrganizationSheet(
    group: ActionGroup,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (
        name: String,
        mission: String,
        category: GroupCategory,
        city: String,
        websiteUrl: String?,
        orgType: OrganizationType,
        contactEmail: String?,
        ein: String?,
        meetingCadence: String?,
        requestVerification: Boolean
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var name by remember { mutableStateOf(group.name) }
    var mission by remember { mutableStateOf(group.mission) }
    var city by remember { mutableStateOf(group.city) }
    var websiteUrl by remember { mutableStateOf(group.websiteUrl.orEmpty()) }
    var contactEmail by remember { mutableStateOf(group.contactEmail.orEmpty()) }
    var ein by remember { mutableStateOf(group.ein.orEmpty()) }
    var meetingCadence by remember { mutableStateOf(group.meetingCadence.orEmpty()) }
    var category by remember { mutableStateOf(group.parsedCategory()) }
    var orgType by remember { mutableStateOf(group.parsedOrgType()) }
    var requestVerification by remember {
        mutableStateOf(group.parsedVerificationStatus() == VerificationStatus.PENDING)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ElevatedCard,
        contentColor = OffWhiteText,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text("Edit Organization Profile", style = MaterialTheme.typography.headlineSmall, color = OffWhiteText)

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Organization type", style = MaterialTheme.typography.labelMedium, color = MutedSlateText)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(OrganizationType.entries) { type ->
                        val selected = type == orgType
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(if (selected) PartyDemocrat else ElevatedCardHigh)
                                .clickable { orgType = type }
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = type.label,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = if (selected) OffWhiteText else MutedSlateText
                            )
                        }
                    }
                }
            }

            OrgSheetInput(value = name, onValueChange = { name = it }, placeholder = "Organization name")
            OrgSheetInput(value = mission, onValueChange = { mission = it }, placeholder = "Mission statement", singleLine = false, minLines = 3)
            OrgSheetInput(value = city, onValueChange = { city = it }, placeholder = "Town or city")
            OrgSheetInput(value = meetingCadence, onValueChange = { meetingCadence = it }, placeholder = "Regular meetings (e.g., 2nd Thu · 6:30 PM)")
            OrgSheetInput(value = contactEmail, onValueChange = { contactEmail = it }, placeholder = "Public contact email (optional)")
            OrgSheetInput(value = websiteUrl, onValueChange = { websiteUrl = it }, placeholder = "Official https:// website (optional)")
            OrgSheetInput(value = ein, onValueChange = { ein = it }, placeholder = "501(c)(3) / 501(c)(4) EIN (optional)")

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Focus area", style = MaterialTheme.typography.labelMedium, color = MutedSlateText)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(GroupCategory.entries) { cat ->
                        val selected = cat == category
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(if (selected) SafetyOrange else ElevatedCardHigh)
                                .clickable { category = cat }
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = cat.label,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = if (selected) OffWhiteText else MutedSlateText
                            )
                        }
                    }
                }
            }

            if (group.parsedVerificationStatus() != VerificationStatus.VERIFIED) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(ElevatedCardHigh)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Request Verified Nonprofit Badge", style = MaterialTheme.typography.titleSmall, color = OffWhiteText)
                        Text("An admin reviews your EIN or website before approving.", style = MaterialTheme.typography.bodySmall, color = MutedSlateText)
                    }
                    Switch(
                        checked = requestVerification,
                        onCheckedChange = { requestVerification = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = OffWhiteText,
                            checkedTrackColor = EmeraldMatch,
                            uncheckedThumbColor = OffWhiteText,
                            uncheckedTrackColor = AppleTertiaryFill,
                            uncheckedBorderColor = Color.Transparent
                        )
                    )
                }
            }

            Button(
                onClick = {
                    onSubmit(
                        name,
                        mission,
                        category,
                        city,
                        websiteUrl.ifBlank { null },
                        orgType,
                        contactEmail.ifBlank { null },
                        ein.ifBlank { null },
                        meetingCadence.ifBlank { null },
                        requestVerification
                    )
                },
                enabled = !isSubmitting && name.trim().length >= 3 && mission.trim().length >= 10 && city.trim().length >= 2,
                colors = ButtonDefaults.buttonColors(containerColor = SafetyOrange, contentColor = OffWhiteText),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = OffWhiteText)
                } else {
                    Text("Save Changes", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
private fun OrgSheetInput(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    singleLine: Boolean = true,
    minLines: Int = 1
) {
    TextField(
        value = value,
        onValueChange = onValueChange,
        placeholder = { Text(placeholder, color = SubtleSlateText) },
        singleLine = singleLine,
        minLines = minLines,
        colors = TextFieldDefaults.colors(
            focusedContainerColor = ElevatedCardHigh,
            unfocusedContainerColor = ElevatedCardHigh,
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
            focusedTextColor = OffWhiteText,
            unfocusedTextColor = OffWhiteText,
            cursorColor = SafetyOrange
        ),
        shape = RoundedCornerShape(13.dp),
        modifier = Modifier.fillMaxWidth()
    )
}
