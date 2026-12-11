package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.CalendarContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.ActionEvent
import com.example.data.model.ActionEventType
import com.example.data.model.ActionGroup
import com.example.data.model.ActionPost
import com.example.data.model.ActionPostType
import com.example.data.model.BillRecord
import com.example.data.model.GroupCategory
import com.example.data.model.OrganizationType
import com.example.data.model.ReportStatus
import com.example.data.model.ReportTargetType
import com.example.data.model.ResolvedLocation
import com.example.data.model.VerificationStatus
import com.example.ui.CommunityDataState
import com.example.ui.CommunityHubViewModel
import com.example.ui.CommunitySection
import com.example.ui.components.AppleGroupedCard
import com.example.ui.components.AppleInsetDivider
import com.example.ui.components.AppleSegmentedControl
import com.example.ui.components.PendingReportTarget
import com.example.ui.components.ReportContentSheet
import com.example.util.EventReminderManager
import com.example.util.SafeUrlValidator
import com.example.ui.theme.AppleTeal
import com.example.ui.theme.AppleTealContainer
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
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseUser
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * Unauthenticated Apple-style onboarding gate for the Community Action Hub.
 * Blind Vote and Receipts remain 100% zero-login; Google Sign-In unlocks real-time
 * community group creation, scheduling, RSVPs, and updates backed by Firestore.
 */
@Composable
fun CommunityAuthGate(
    isSigningIn: Boolean,
    authError: String?,
    onContinueWithGoogle: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBg),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 28.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "LOCAL ORGANIZING",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                    color = SafetyOrange
                )

                Text(
                    text = stringResource(R.string.community_title),
                    style = MaterialTheme.typography.displaySmall,
                    color = OffWhiteText
                )

                Text(
                    text = stringResource(R.string.community_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MutedSlateText
                )
            }

            // Editorial numbered index instead of generic tinted icon boxes
            AppleGroupedCard {
                AuthIndexRow(
                    index = "01",
                    title = "Local groups & nonprofits",
                    subtitle = "Find or register neighborhood groups, 501(c)(3) nonprofits, and issue coalitions in your district."
                )
                AppleInsetDivider(startIndent = 16.dp)
                AuthIndexRow(
                    index = "02",
                    title = "Town halls & hearings",
                    subtitle = "Track upcoming meetings, RSVP with one tap, set on-device reminders, or add to your calendar."
                )
                AppleInsetDivider(startIndent = 16.dp)
                AuthIndexRow(
                    index = "03",
                    title = "Bill-linked updates",
                    subtitle = "Tie group announcements and action items directly to active House and Senate bills."
                )
            }

            if (authError != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(CrimsonContainer)
                        .padding(14.dp)
                ) {
                    Text(
                        text = authError,
                        style = MaterialTheme.typography.bodySmall,
                        color = OffWhiteText
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = onContinueWithGoogle,
                    enabled = !isSigningIn,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = OffWhiteText,
                        contentColor = ObsidianBg,
                        disabledContainerColor = ElevatedCardHigh,
                        disabledContentColor = MutedSlateText
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("google_sign_in_button")
                ) {
                    if (isSigningIn) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = ObsidianBg
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Signing in…",
                            style = MaterialTheme.typography.labelLarge
                        )
                    } else {
                        Text(
                            text = stringResource(R.string.continue_with_google),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                        )
                    }
                }

                Text(
                    text = "Only needed for the Action Hub. District lookup, Blind Vote, and Receipts stay private on your device with no account.",
                    style = MaterialTheme.typography.bodySmall,
                    color = SubtleSlateText
                )
            }
        }
    }
}

@Composable
private fun AuthIndexRow(
    index: String,
    title: String,
    subtitle: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = index,
            style = MaterialTheme.typography.labelMedium.copy(
                fontFamily = MonoFontFamily,
                fontWeight = FontWeight.SemiBold
            ),
            color = SafetyOrange
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = OffWhiteText
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MutedSlateText
            )
        }
    }
}

@Composable
fun CommunityHubScreen(
    viewModel: CommunityHubViewModel,
    currentUser: FirebaseUser,
    resolvedLocation: ResolvedLocation?,
    bills: List<BillRecord>,
    onSignOut: () -> Unit,
    onFeedback: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val dataState by viewModel.dataState.collectAsStateWithLifecycle()
    val controls by viewModel.controls.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val remindedEventIds by remember(context) {
        EventReminderManager.observeRemindedEventIds(context)
    }.collectAsStateWithLifecycle(initialValue = emptySet())

    var pendingReminderEvent by remember { mutableStateOf<ActionEvent?>(null) }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        val evt = pendingReminderEvent
        pendingReminderEvent = null
        if (evt != null) {
            scope.launch {
                val enabled = EventReminderManager.toggleReminder(context, evt, currentlyReminded = false)
                if (enabled) {
                    onFeedback(
                        if (granted) "Reminder set for \"${evt.title}\"."
                        else "Saved in-app reminder for \"${evt.title}\". Enable notifications in Settings for alerts."
                    )
                }
            }
        }
    }

    fun handleToggleReminder(event: ActionEvent, currentlyReminded: Boolean) {
        if (!currentlyReminded &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !EventReminderManager.hasNotificationPermission(context)
        ) {
            pendingReminderEvent = event
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            return
        }
        scope.launch {
            val enabled = EventReminderManager.toggleReminder(context, event, currentlyReminded)
            onFeedback(
                if (enabled) "Reminder set for \"${event.title}\"."
                else "Removed reminder for \"${event.title}\"."
            )
        }
    }

    val ready = dataState as? CommunityDataState.Ready
    val userStateCode = resolvedLocation?.stateCode
    var pendingReport by remember { mutableStateOf<PendingReportTarget?>(null) }

    val activeOrg = remember(ready?.groups, controls.activeOrganizationId) {
        controls.activeOrganizationId?.let { orgId ->
            ready?.groups?.firstOrNull { it.id == orgId }
        }
    }

    // Route 1: Dedicated Admin Console (strictly gated behind verified Admin role)
    if (controls.showAdminConsole && ready != null && ready.isAdmin) {
        AdminConsoleScreen(
            groups = ready.groups,
            events = ready.events,
            posts = ready.posts,
            reports = ready.adminReports,
            onBack = viewModel::closeAdminConsole,
            onSetVerification = { grp, status ->
                viewModel.adminSetVerificationStatus(grp, status, onFeedback)
            },
            onResolveReport = { report, resolution, removeContent ->
                viewModel.adminResolveReport(report, resolution, removeContent, onFeedback)
            },
            onDeleteContent = { type, id, label ->
                viewModel.adminRemoveContent(type, id, label, onFeedback)
            },
            onCancelEvent = { evt ->
                viewModel.adminCancelEvent(evt, onFeedback)
            },
            onOpenOrg = viewModel::openOrganizationPage,
            modifier = modifier
        )
        return
    }

    // Route 2: Dedicated Nonprofit / Action Group Profile Page (Feed, Schedule, About)
    if (activeOrg != null && ready != null) {
        OrganizationProfileScreen(
            group = activeOrg,
            events = ready.events,
            posts = ready.posts,
            currentUserId = currentUser.uid,
            isMember = ready.joinedGroupIds.contains(activeOrg.id),
            rsvpedEventIds = ready.rsvpedEventIds,
            remindedEventIds = remindedEventIds,
            isSubmitting = controls.isSubmitting,
            onBack = viewModel::closeOrganizationPage,
            onToggleJoin = {
                viewModel.toggleMembership(activeOrg, ready.joinedGroupIds.contains(activeOrg.id), onFeedback)
            },
            onScheduleEvent = { viewModel.openScheduleEventSheet(activeOrg) },
            onCreatePost = { viewModel.openCreatePostSheet(activeOrg) },
            onToggleRsvp = { evt, isGoing ->
                viewModel.toggleRsvp(evt, isGoing, onFeedback)
            },
            onToggleReminder = { evt, isReminded ->
                handleToggleReminder(evt, isReminded)
            },
            onUpdateProfile = { name, mission, category, city, website, orgType, email, ein, cadence, reqVerify ->
                viewModel.updateOrganizationProfile(
                    group = activeOrg,
                    name = name,
                    mission = mission,
                    category = category,
                    city = city,
                    websiteUrl = website,
                    organizationType = orgType,
                    contactEmail = email,
                    ein = ein,
                    meetingCadence = cadence,
                    requestVerification = reqVerify,
                    onFeedback = onFeedback
                )
            },
            onDeleteGroup = { viewModel.deleteGroup(activeOrg, onFeedback) },
            onDeletePost = { post -> viewModel.deletePost(post, onFeedback) },
            onCancelEvent = { evt -> viewModel.cancelEvent(evt, onFeedback) },
            onReportTarget = { type, id, label ->
                pendingReport = PendingReportTarget(type, id, label)
            },
            onFeedback = onFeedback,
            modifier = modifier
        )

        if (controls.showScheduleEventSheet && ready.groups.isNotEmpty()) {
            ScheduleEventSheet(
                groups = ready.groups,
                initialGroup = controls.preselectedGroupForModal ?: activeOrg,
                bills = bills,
                isSubmitting = controls.isSubmitting,
                onDismiss = viewModel::dismissScheduleEventSheet,
                onSubmit = { group, title, desc, type, location, dateLabel, epochMs, billNum ->
                    viewModel.scheduleEvent(
                        group = group,
                        title = title,
                        description = desc,
                        eventType = type,
                        locationName = location,
                        dateLabel = dateLabel,
                        scheduledEpochMs = epochMs,
                        relatedBillNumber = billNum,
                        onFeedback = onFeedback
                    )
                }
            )
        }
        if (controls.showCreatePostSheet && ready.groups.isNotEmpty()) {
            CreatePostSheet(
                groups = ready.groups,
                initialGroup = controls.preselectedGroupForModal ?: activeOrg,
                isSubmitting = controls.isSubmitting,
                onDismiss = viewModel::dismissCreatePostSheet,
                onSubmit = { group, content, postType ->
                    viewModel.createPost(group, content, postType, onFeedback)
                }
            )
        }
        val activeReportTarget = pendingReport
        if (activeReportTarget != null) {
            ReportContentSheet(
                target = activeReportTarget,
                isSubmitting = controls.isSubmitting,
                onDismiss = { pendingReport = null },
                onSubmit = { reason, details, alsoHide ->
                    viewModel.reportContent(
                        targetType = activeReportTarget.targetType,
                        targetId = activeReportTarget.targetId,
                        reason = reason,
                        details = details,
                        alsoHide = alsoHide,
                        onFeedback = onFeedback
                    )
                    pendingReport = null
                }
            )
        }
        return
    }

    val queryLower = controls.searchQuery.trim().lowercase(Locale.US)
    val hiddenKeys = ready?.hiddenItemKeys.orEmpty()

    val visibleGroups = remember(ready?.groups, controls.filterByMyState, userStateCode, queryLower, hiddenKeys) {
        ready?.groups.orEmpty().filter { g ->
            val notHidden = !hiddenKeys.contains("${ReportTargetType.GROUP.name}_${g.id}")
            val stateOk = !controls.filterByMyState || userStateCode == null || g.stateCode.equals(userStateCode, ignoreCase = true)
            val queryOk = queryLower.isEmpty() ||
                g.name.lowercase(Locale.US).contains(queryLower) ||
                g.city.lowercase(Locale.US).contains(queryLower) ||
                g.mission.lowercase(Locale.US).contains(queryLower) ||
                g.districtTag.lowercase(Locale.US).contains(queryLower) ||
                g.parsedOrgType().label.lowercase(Locale.US).contains(queryLower)
            notHidden && stateOk && queryOk
        }
    }
    val visibleEvents = remember(ready?.events, controls.filterByMyState, userStateCode, queryLower, hiddenKeys) {
        ready?.events.orEmpty().filter { e ->
            val notHidden = !hiddenKeys.contains("${ReportTargetType.EVENT.name}_${e.id}")
            val stateOk = !controls.filterByMyState || userStateCode == null || e.stateCode.equals(userStateCode, ignoreCase = true)
            val queryOk = queryLower.isEmpty() ||
                e.title.lowercase(Locale.US).contains(queryLower) ||
                e.groupName.lowercase(Locale.US).contains(queryLower) ||
                e.locationName.lowercase(Locale.US).contains(queryLower) ||
                (e.relatedBillNumber?.lowercase(Locale.US)?.contains(queryLower) == true)
            notHidden && stateOk && queryOk
        }
    }
    val visiblePosts = remember(ready?.posts, controls.filterByMyState, userStateCode, queryLower, hiddenKeys) {
        ready?.posts.orEmpty().filter { p ->
            val notHidden = !hiddenKeys.contains("${ReportTargetType.POST.name}_${p.id}")
            val stateOk = !controls.filterByMyState || userStateCode == null || p.stateCode.equals(userStateCode, ignoreCase = true)
            val queryOk = queryLower.isEmpty() ||
                p.content.lowercase(Locale.US).contains(queryLower) ||
                p.groupName.lowercase(Locale.US).contains(queryLower) ||
                p.authorName.lowercase(Locale.US).contains(queryLower)
            notHidden && stateOk && queryOk
        }
    }

    fun sharePlainText(subject: String, text: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, text)
        }
        runCatching {
            context.startActivity(Intent.createChooser(intent, "Share"))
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
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Apple Large Title Header + Admin Button + Nonprofit Signup CTA
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.community_title),
                                style = MaterialTheme.typography.displaySmall,
                                color = OffWhiteText
                            )
                            Text(
                                text = "Signed in as ${currentUser.displayName?.takeIf { it.isNotBlank() } ?: "Member"}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MutedSlateText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (ready?.isAdmin == true) {
                                val pendingCount = ready.groups.count { it.parsedVerificationStatus() == VerificationStatus.PENDING } +
                                    ready.adminReports.count { it.parsedStatus() == ReportStatus.OPEN }
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(EmeraldContainer)
                                        .clickable { viewModel.openAdminConsole() }
                                        .padding(horizontal = 11.dp, vertical = 8.dp)
                                        .testTag("open_admin_console_button"),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AdminPanelSettings,
                                        contentDescription = "Open Admin Console",
                                        tint = EmeraldMatch,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = if (pendingCount > 0) "Admin ($pendingCount)" else "Admin",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = EmeraldMatch
                                    )
                                }
                            }

                            val allGroups = ready?.groups.orEmpty()
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(SafetyOrange)
                                    .clickable {
                                        when (controls.activeSection) {
                                            CommunitySection.GROUPS -> viewModel.openCreateGroupSheet()
                                            CommunitySection.SCHEDULE -> {
                                                if (allGroups.isEmpty()) {
                                                    onFeedback("Register a nonprofit or action group first to host an event.")
                                                    viewModel.openCreateGroupSheet()
                                                } else {
                                                    viewModel.openScheduleEventSheet(allGroups.first())
                                                }
                                            }
                                            CommunitySection.FEED -> {
                                                if (allGroups.isEmpty()) {
                                                    onFeedback("Register a nonprofit or action group first to post an update.")
                                                    viewModel.openCreateGroupSheet()
                                                } else {
                                                    viewModel.openCreatePostSheet(allGroups.first())
                                                }
                                            }
                                        }
                                    }
                                    .padding(horizontal = 13.dp, vertical = 9.dp)
                                    .testTag("community_primary_add_button"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = null,
                                    tint = OffWhiteText,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = when (controls.activeSection) {
                                        CommunitySection.GROUPS -> "Register Org"
                                        CommunitySection.SCHEDULE -> "Schedule"
                                        CommunitySection.FEED -> "Post"
                                    },
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = OffWhiteText
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(ElevatedCard)
                                    .clickable { onSignOut() }
                                    .testTag("community_sign_out_button"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Logout,
                                    contentDescription = stringResource(R.string.sign_out),
                                    tint = MutedSlateText,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    // Apple Segmented Control: Groups | Schedule | Updates
                    AppleSegmentedControl(
                        items = CommunitySection.entries,
                        selectedItem = controls.activeSection,
                        labelProvider = { it.label },
                        onSelect = viewModel::selectSection,
                        tagPrefix = "community_section"
                    )

                    // Spotlight-style Search Bar
                    TextField(
                        value = controls.searchQuery,
                        onValueChange = viewModel::updateSearchQuery,
                        placeholder = {
                            Text(
                                text = "Search nonprofits, towns, events, or bills…",
                                color = SubtleSlateText
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = null,
                                tint = MutedSlateText,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        trailingIcon = {
                            if (controls.searchQuery.isNotEmpty()) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Clear search",
                                    tint = MutedSlateText,
                                    modifier = Modifier
                                        .size(18.dp)
                                        .clickable { viewModel.updateSearchQuery("") }
                                )
                            }
                        },
                        singleLine = true,
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = ElevatedCard,
                            unfocusedContainerColor = ElevatedCard,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent,
                            focusedTextColor = OffWhiteText,
                            unfocusedTextColor = OffWhiteText,
                            cursorColor = SafetyOrange
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("community_search_input")
                    )

                    // Location Scope Filter + Hidden Items Restore Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (userStateCode != null) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                ScopeChip(
                                    label = "All States",
                                    selected = !controls.filterByMyState,
                                    onClick = { viewModel.toggleStateFilter(false) }
                                )
                                ScopeChip(
                                    label = "${resolvedLocation.stateName} ($userStateCode)",
                                    selected = controls.filterByMyState,
                                    onClick = { viewModel.toggleStateFilter(true) }
                                )
                            }
                        } else {
                            Spacer(modifier = Modifier.width(1.dp))
                        }

                        if (hiddenKeys.isNotEmpty()) {
                            Text(
                                text = "Restore ${hiddenKeys.size} hidden",
                                style = MaterialTheme.typography.labelSmall,
                                color = PartyDemocrat,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { viewModel.unhideAllItems(onFeedback) }
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            // 2. Nonprofit & Action Group Signup Banner (shown in Groups tab)
            if (controls.activeSection == CommunitySection.GROUPS) {
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = ElevatedCard,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { viewModel.openCreateGroupSheet() }
                            .testTag("nonprofit_signup_banner")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = "Run a Nonprofit or Action Group?",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = OffWhiteText
                                )
                                Text(
                                    text = "Claim your dedicated profile page, live feed, event schedule & verified badge.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MutedSlateText
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(SafetyOrangeContainer)
                                    .padding(horizontal = 11.dp, vertical = 7.dp)
                            ) {
                                Text(
                                    text = "Sign Up",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = SafetyOrange
                                )
                            }
                        }
                    }
                }
            }

            // 3. Live Firestore State Content
            when (val state = dataState) {
                is CommunityDataState.Loading -> {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 48.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(
                                color = SafetyOrange,
                                strokeWidth = 2.5.dp,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                }

                is CommunityDataState.Error -> {
                    item {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = CrimsonContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "Unable to sync Action Hub",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = OffWhiteText
                                )
                                Text(
                                    text = state.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = OffWhiteText.copy(alpha = 0.85f)
                                )
                            }
                        }
                    }
                }

                is CommunityDataState.Ready -> {
                    when (controls.activeSection) {
                        CommunitySection.GROUPS -> {
                            if (visibleGroups.isEmpty()) {
                                item {
                                    CommunityEmptyCard(
                                        icon = Icons.Rounded.Groups,
                                        title = if (queryLower.isNotEmpty()) {
                                            "No matching organizations"
                                        } else if (controls.filterByMyState && userStateCode != null) {
                                            "No organizations in ${resolvedLocation.stateName} yet"
                                        } else {
                                            "Register your nonprofit or coalition"
                                        },
                                        subtitle = "Launch a dedicated profile page with a community feed, shared event schedule, and optional Admin verification badge.",
                                        ctaLabel = "Register Nonprofit / Group",
                                        onCtaClick = viewModel::openCreateGroupSheet
                                    )
                                }
                            } else {
                                items(visibleGroups, key = { it.id }) { group ->
                                    val isMember = state.joinedGroupIds.contains(group.id)
                                    val isOrganizer = group.creatorId == currentUser.uid
                                    ActionGroupCard(
                                        group = group,
                                        isMember = isMember,
                                        isOrganizer = isOrganizer,
                                        onOpenPage = { viewModel.openOrganizationPage(group.id) },
                                        onToggleJoin = {
                                            viewModel.toggleMembership(group, isMember, onFeedback)
                                        },
                                        onScheduleClick = { viewModel.openScheduleEventSheet(group) },
                                        onPostClick = { viewModel.openCreatePostSheet(group) },
                                        onShareClick = {
                                            sharePlainText(
                                                subject = group.name,
                                                text = "${group.name} (${group.city}, ${group.stateCode} · ${group.districtTag})\n${group.mission}\n\nJoin on RepReceipts Action Hub."
                                            )
                                        },
                                        onOpenWebsite = { url ->
                                            val safe = SafeUrlValidator.sanitizePublicHttpsUrl(url)
                                            if (safe == null) {
                                                onFeedback("Website link is invalid or unsafe.")
                                            } else {
                                                runCatching {
                                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(safe)))
                                                }.onFailure {
                                                    onFeedback("Could not open link: $safe")
                                                }
                                            }
                                        },
                                        onReport = {
                                            pendingReport = PendingReportTarget(ReportTargetType.GROUP, group.id, group.name)
                                        },
                                        onHide = {
                                            viewModel.hideItem(ReportTargetType.GROUP, group.id, onFeedback)
                                        },
                                        onDelete = {
                                            viewModel.deleteGroup(group, onFeedback)
                                        }
                                    )
                                }
                            }
                        }

                        CommunitySection.SCHEDULE -> {
                            if (visibleEvents.isEmpty()) {
                                item {
                                    CommunityEmptyCard(
                                        icon = Icons.Rounded.CalendarMonth,
                                        title = if (queryLower.isNotEmpty()) "No matching events" else "No upcoming events",
                                        subtitle = "Schedule a community preparedness meetup, town hall, or public hearing so neighbors can RSVP and add it to their calendar.",
                                        ctaLabel = if (state.groups.isEmpty()) "Register an Organization First" else stringResource(R.string.schedule_event_cta),
                                        onCtaClick = {
                                            if (state.groups.isEmpty()) {
                                                viewModel.openCreateGroupSheet()
                                            } else {
                                                viewModel.openScheduleEventSheet(state.groups.first())
                                            }
                                        }
                                    )
                                }
                            } else {
                                val activeRemindedEvents = visibleEvents.filter {
                                    remindedEventIds.contains(it.id) && it.status != "CANCELLED"
                                }
                                if (activeRemindedEvents.isNotEmpty()) {
                                    item(key = "upcoming_reminders_banner") {
                                        Surface(
                                            shape = RoundedCornerShape(18.dp),
                                            color = SafetyOrangeContainer,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("upcoming_reminders_banner")
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 16.dp, vertical = 13.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.NotificationsActive,
                                                    contentDescription = null,
                                                    tint = SafetyOrange,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = "${activeRemindedEvents.size} Upcoming Reminder${if (activeRemindedEvents.size == 1) "" else "s"} Active",
                                                        style = MaterialTheme.typography.titleSmall,
                                                        color = OffWhiteText
                                                    )
                                                    val nextEvt = activeRemindedEvents.first()
                                                    Text(
                                                        text = "Next: ${nextEvt.title} · ${nextEvt.dateLabel}",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = OffWhiteText.copy(alpha = 0.8f),
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                items(visibleEvents, key = { it.id }) { event ->
                                    val isGoing = state.rsvpedEventIds.contains(event.id)
                                    val isReminded = remindedEventIds.contains(event.id)
                                    val isCreator = event.creatorId == currentUser.uid
                                    ActionEventCard(
                                        event = event,
                                        isGoing = isGoing,
                                        isReminded = isReminded,
                                        isCreator = isCreator,
                                        onOpenHostPage = { viewModel.openOrganizationPage(event.groupId) },
                                        onToggleRsvp = {
                                            viewModel.toggleRsvp(event, isGoing, onFeedback)
                                        },
                                        onToggleReminder = {
                                            handleToggleReminder(event, isReminded)
                                        },
                                        onAddToCalendar = {
                                            val calIntent = Intent(Intent.ACTION_INSERT).apply {
                                                data = CalendarContract.Events.CONTENT_URI
                                                putExtra(CalendarContract.Events.TITLE, "${event.title} (${event.groupName})")
                                                putExtra(CalendarContract.Events.EVENT_LOCATION, event.locationName)
                                                putExtra(CalendarContract.Events.DESCRIPTION, event.description)
                                                putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, event.scheduledEpochMs)
                                                putExtra(CalendarContract.EXTRA_EVENT_END_TIME, event.scheduledEpochMs + 2 * 60 * 60 * 1000L)
                                            }
                                            runCatching {
                                                context.startActivity(calIntent)
                                            }.onFailure {
                                                onFeedback("No calendar app available on this device.")
                                            }
                                        },
                                        onShareEvent = {
                                            sharePlainText(
                                                subject = event.title,
                                                text = "${event.title}\nHosted by ${event.groupName}\nWhen: ${event.dateLabel}\nWhere: ${event.locationName}\n\n${event.description}"
                                            )
                                        },
                                        onCancelEvent = { viewModel.cancelEvent(event, onFeedback) },
                                        onReport = {
                                            pendingReport = PendingReportTarget(ReportTargetType.EVENT, event.id, event.title)
                                        },
                                        onHide = {
                                            viewModel.hideItem(ReportTargetType.EVENT, event.id, onFeedback)
                                        }
                                    )
                                }
                            }
                        }

                        CommunitySection.FEED -> {
                            if (visiblePosts.isEmpty()) {
                                item {
                                    CommunityEmptyCard(
                                        icon = Icons.Rounded.Forum,
                                        title = if (queryLower.isNotEmpty()) "No matching updates" else "No updates yet",
                                        subtitle = "Share meeting recaps, call-to-action alerts, or planning announcements with your community.",
                                        ctaLabel = if (state.groups.isEmpty()) "Register an Organization First" else stringResource(R.string.post_update_cta),
                                        onCtaClick = {
                                            if (state.groups.isEmpty()) {
                                                viewModel.openCreateGroupSheet()
                                            } else {
                                                viewModel.openCreatePostSheet(state.groups.first())
                                            }
                                        }
                                    )
                                }
                            } else {
                                items(visiblePosts, key = { it.id }) { post ->
                                    ActionPostCard(
                                        post = post,
                                        isAuthor = post.authorId == currentUser.uid,
                                        onOpenGroupPage = { viewModel.openOrganizationPage(post.groupId) },
                                        onDelete = { viewModel.deletePost(post, onFeedback) },
                                        onReport = {
                                            pendingReport = PendingReportTarget(ReportTargetType.POST, post.id, "Update in ${post.groupName}")
                                        },
                                        onHide = {
                                            viewModel.hideItem(ReportTargetType.POST, post.id, onFeedback)
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }

    // Modal Sheets
    if (controls.showCreateGroupSheet) {
        CreateGroupSheet(
            resolvedLocation = resolvedLocation,
            isSubmitting = controls.isSubmitting,
            onDismiss = viewModel::dismissCreateGroupSheet,
            onSubmit = { name, mission, category, stateCode, districtTag, city, website, orgType, contactEmail, ein, cadence, reqVerify ->
                viewModel.createGroup(
                    name = name,
                    mission = mission,
                    category = category,
                    stateCode = stateCode,
                    districtTag = districtTag,
                    city = city,
                    websiteUrl = website,
                    organizationType = orgType,
                    contactEmail = contactEmail,
                    ein = ein,
                    meetingCadence = cadence,
                    requestVerification = reqVerify,
                    onFeedback = onFeedback
                )
            }
        )
    }

    if (controls.showScheduleEventSheet && ready != null && ready.groups.isNotEmpty()) {
        ScheduleEventSheet(
            groups = ready.groups,
            initialGroup = controls.preselectedGroupForModal ?: ready.groups.first(),
            bills = bills,
            isSubmitting = controls.isSubmitting,
            onDismiss = viewModel::dismissScheduleEventSheet,
            onSubmit = { group, title, desc, type, location, dateLabel, epochMs, billNum ->
                viewModel.scheduleEvent(
                    group = group,
                    title = title,
                    description = desc,
                    eventType = type,
                    locationName = location,
                    dateLabel = dateLabel,
                    scheduledEpochMs = epochMs,
                    relatedBillNumber = billNum,
                    onFeedback = onFeedback
                )
            }
        )
    }

    if (controls.showCreatePostSheet && ready != null && ready.groups.isNotEmpty()) {
        CreatePostSheet(
            groups = ready.groups,
            initialGroup = controls.preselectedGroupForModal ?: ready.groups.first(),
            isSubmitting = controls.isSubmitting,
            onDismiss = viewModel::dismissCreatePostSheet,
            onSubmit = { group, content, postType ->
                viewModel.createPost(group, content, postType, onFeedback)
            }
        )
    }

    val activeReportTarget = pendingReport
    if (activeReportTarget != null) {
        ReportContentSheet(
            target = activeReportTarget,
            isSubmitting = controls.isSubmitting,
            onDismiss = { pendingReport = null },
            onSubmit = { reason, details, alsoHide ->
                viewModel.reportContent(
                    targetType = activeReportTarget.targetType,
                    targetId = activeReportTarget.targetId,
                    reason = reason,
                    details = details,
                    alsoHide = alsoHide,
                    onFeedback = onFeedback
                )
                pendingReport = null
            }
        )
    }
}

@Composable
private fun ScopeChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(if (selected) OffWhiteText else ElevatedCard)
            .clickable { onClick() }
            .padding(horizontal = 13.dp, vertical = 7.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
            ),
            color = if (selected) ObsidianBg else MutedSlateText
        )
    }
}

@Composable
private fun CommunityEmptyCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    ctaLabel: String,
    onCtaClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = ElevatedCard,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(SafetyOrangeContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = SafetyOrange,
                    modifier = Modifier.size(26.dp)
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = OffWhiteText
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MutedSlateText
            )
            Spacer(modifier = Modifier.height(4.dp))
            Button(
                onClick = onCtaClick,
                colors = ButtonDefaults.buttonColors(
                    containerColor = SafetyOrange,
                    contentColor = OffWhiteText
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Text(text = ctaLabel, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
private fun ActionGroupCard(
    group: ActionGroup,
    isMember: Boolean,
    isOrganizer: Boolean,
    onOpenPage: () -> Unit,
    onToggleJoin: () -> Unit,
    onScheduleClick: () -> Unit,
    onPostClick: () -> Unit,
    onShareClick: () -> Unit,
    onOpenWebsite: (String) -> Unit,
    onReport: () -> Unit,
    onHide: () -> Unit,
    onDelete: () -> Unit
) {
    val category = group.parsedCategory()
    val orgType = group.parsedOrgType()
    val verification = group.parsedVerificationStatus()
    val (catTint, catBg) = categoryColors(category)
    var menuExpanded by remember { mutableStateOf(false) }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = ElevatedCard,
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onOpenPage() }
            .testTag("action_group_${group.id}")
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(catBg)
                            .padding(horizontal = 9.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = orgType.badgeLabel,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = catTint
                        )
                    }
                    if (verification == VerificationStatus.VERIFIED) {
                        Icon(
                            imageVector = Icons.Rounded.Verified,
                            contentDescription = "Verified organization",
                            tint = EmeraldMatch,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Text(
                        text = group.districtTag,
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                        color = MutedSlateText
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(
                                when {
                                    isOrganizer -> EmeraldContainer
                                    isMember -> ElevatedCardHigh
                                    else -> SafetyOrange
                                }
                            )
                            .clickable(enabled = !isOrganizer) { onToggleJoin() }
                            .padding(horizontal = 13.dp, vertical = 6.dp)
                            .testTag("join_group_${group.id}")
                    ) {
                        Text(
                            text = when {
                                isOrganizer -> "Organizer"
                                isMember -> "Joined"
                                else -> "Join"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = if (isOrganizer) EmeraldMatch else OffWhiteText
                        )
                    }

                    Box {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(ElevatedCardHigh)
                                .clickable { menuExpanded = true },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MoreHoriz,
                                contentDescription = "More options",
                                tint = MutedSlateText,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                        DropdownMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false },
                            containerColor = ElevatedCardHigh
                        ) {
                            DropdownMenuItem(
                                text = { Text("Open Organization Page", color = OffWhiteText) },
                                onClick = {
                                    menuExpanded = false
                                    onOpenPage()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Share Organization", color = OffWhiteText) },
                                onClick = {
                                    menuExpanded = false
                                    onShareClick()
                                }
                            )
                            if (isOrganizer) {
                                DropdownMenuItem(
                                    text = { Text("Delete Group", color = CrimsonMismatch) },
                                    onClick = {
                                        menuExpanded = false
                                        onDelete()
                                    }
                                )
                            } else {
                                DropdownMenuItem(
                                    text = { Text("Hide from My Feed", color = MutedSlateText) },
                                    onClick = {
                                        menuExpanded = false
                                        onHide()
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Report Content", color = CrimsonMismatch) },
                                    onClick = {
                                        menuExpanded = false
                                        onReport()
                                    }
                                )
                            }
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = group.name,
                    style = MaterialTheme.typography.titleLarge,
                    color = OffWhiteText
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LocationOn,
                        contentDescription = null,
                        tint = SubtleSlateText,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "${group.city}, ${group.stateCode} · ${group.memberCount} ${if (group.memberCount == 1L) "member" else "members"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedSlateText
                    )
                }
            }

            Text(
                text = group.mission,
                style = MaterialTheme.typography.bodyMedium,
                color = OffWhiteText.copy(alpha = 0.86f),
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )

            HorizontalDivider(thickness = 0.5.dp, color = SubtleBorder)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(ElevatedCardHigh)
                        .clickable { onOpenPage() }
                        .padding(horizontal = 11.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        text = "View Page",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = OffWhiteText
                    )
                }

                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(ElevatedCardHigh)
                        .clickable { onScheduleClick() }
                        .padding(horizontal = 11.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CalendarMonth,
                        contentDescription = null,
                        tint = PartyDemocrat,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "Schedule",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = OffWhiteText
                    )
                }

                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(ElevatedCardHigh)
                        .clickable { onPostClick() }
                        .padding(horizontal = 11.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Campaign,
                        contentDescription = null,
                        tint = SafetyOrange,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "Post",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = OffWhiteText
                    )
                }

                val website = group.websiteUrl?.takeIf { it.isNotBlank() }
                if (website != null) {
                    Spacer(modifier = Modifier.weight(1f))
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                        contentDescription = "Open group website",
                        tint = PartyDemocrat,
                        modifier = Modifier
                            .size(18.dp)
                            .clickable { onOpenWebsite(website) }
                    )
                }
            }
        }
    }
}

@Composable
private fun ActionEventCard(
    event: ActionEvent,
    isGoing: Boolean,
    isReminded: Boolean,
    isCreator: Boolean,
    onOpenHostPage: () -> Unit,
    onToggleRsvp: () -> Unit,
    onToggleReminder: () -> Unit,
    onAddToCalendar: () -> Unit,
    onShareEvent: () -> Unit,
    onCancelEvent: () -> Unit,
    onReport: () -> Unit,
    onHide: () -> Unit
) {
    val isCancelled = event.status == "CANCELLED"
    var menuExpanded by remember { mutableStateOf(false) }
    val monthText = remember(event.scheduledEpochMs) {
        if (event.scheduledEpochMs > 0L) {
            SimpleDateFormat("MMM", Locale.US).format(Date(event.scheduledEpochMs)).uppercase()
        } else "TBD"
    }
    val dayText = remember(event.scheduledEpochMs) {
        if (event.scheduledEpochMs > 0L) {
            SimpleDateFormat("d", Locale.US).format(Date(event.scheduledEpochMs))
        } else "—"
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = ElevatedCard,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("action_event_${event.id}")
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.Top
            ) {
                Column(
                    modifier = Modifier
                        .size(width = 52.dp, height = 56.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(ElevatedCardHigh),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = monthText,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = CrimsonMismatch
                    )
                    Text(
                        text = dayText,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = OffWhiteText
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isCancelled) "CANCELLED" else event.parsedEventType().label,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = if (isCancelled) CrimsonMismatch else SafetyOrange
                        )
                        if (!event.relatedBillNumber.isNullOrBlank()) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(PartyDemocratContainer)
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = event.relatedBillNumber,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = MonoFontFamily,
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = PartyDemocrat
                                )
                            }
                        }
                    }

                    Text(
                        text = event.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = OffWhiteText
                    )
                    Text(
                        text = "${event.groupName} · ${event.dateLabel}",
                        style = MaterialTheme.typography.bodySmall,
                        color = PartyDemocrat,
                        modifier = Modifier.clickable { onOpenHostPage() }
                    )
                    Text(
                        text = "${event.locationName} · ${event.rsvpCount} going",
                        style = MaterialTheme.typography.bodySmall,
                        color = SubtleSlateText
                    )
                }

                Box {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(ElevatedCardHigh)
                            .clickable { menuExpanded = true },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MoreHoriz,
                            contentDescription = "Event options",
                            tint = MutedSlateText,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false },
                        containerColor = ElevatedCardHigh
                    ) {
                        DropdownMenuItem(
                            text = { Text("Share Event", color = OffWhiteText) },
                            onClick = {
                                menuExpanded = false
                                onShareEvent()
                            }
                        )
                        if (isCreator && !isCancelled) {
                            DropdownMenuItem(
                                text = { Text("Cancel Event", color = CrimsonMismatch) },
                                onClick = {
                                    menuExpanded = false
                                    onCancelEvent()
                                }
                            )
                        } else if (!isCreator) {
                            DropdownMenuItem(
                                text = { Text("Hide from My Feed", color = MutedSlateText) },
                                onClick = {
                                    menuExpanded = false
                                    onHide()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Report Event", color = CrimsonMismatch) },
                                onClick = {
                                    menuExpanded = false
                                    onReport()
                                }
                            )
                        }
                    }
                }
            }

            Text(
                text = event.description,
                style = MaterialTheme.typography.bodySmall,
                color = OffWhiteText.copy(alpha = 0.86f)
            )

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
                        shape = RoundedCornerShape(13.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .testTag("rsvp_event_${event.id}")
                    ) {
                        Icon(
                            imageVector = if (isGoing) Icons.Rounded.Check else Icons.Rounded.EventAvailable,
                            contentDescription = null,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isGoing) "Going" else "RSVP",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }

                    Button(
                        onClick = onAddToCalendar,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ElevatedCardHigh,
                            contentColor = OffWhiteText
                        ),
                        shape = RoundedCornerShape(13.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .testTag("add_calendar_${event.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CalendarMonth,
                            contentDescription = null,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Calendar",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(13.dp))
                            .background(if (isReminded) SafetyOrangeContainer else ElevatedCardHigh)
                            .clickable { onToggleReminder() }
                            .testTag("remind_event_${event.id}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isReminded) Icons.Rounded.NotificationsActive else Icons.Rounded.NotificationsNone,
                            contentDescription = if (isReminded) "Remove event reminder" else "Remind me about event",
                            tint = if (isReminded) SafetyOrange else OffWhiteText,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(13.dp))
                            .background(ElevatedCardHigh)
                            .clickable { onShareEvent() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.IosShare,
                            contentDescription = "Share event",
                            tint = OffWhiteText,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ActionPostCard(
    post: ActionPost,
    isAuthor: Boolean,
    onOpenGroupPage: () -> Unit,
    onDelete: () -> Unit,
    onReport: () -> Unit,
    onHide: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }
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
        modifier = Modifier
            .fillMaxWidth()
            .testTag("action_post_${post.id}")
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onOpenGroupPage() }
                ) {
                    Text(
                        text = post.groupName,
                        style = MaterialTheme.typography.titleSmall,
                        color = OffWhiteText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${post.authorName} · ${formatPostTime(post.createdAt)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = SubtleSlateText
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(bg)
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = postType.label,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = tint
                        )
                    }

                    Box {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(ElevatedCardHigh)
                                .clickable { menuExpanded = true },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MoreHoriz,
                                contentDescription = "Post options",
                                tint = MutedSlateText,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        DropdownMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false },
                            containerColor = ElevatedCardHigh
                        ) {
                            if (isAuthor) {
                                DropdownMenuItem(
                                    text = { Text("Delete Update", color = CrimsonMismatch) },
                                    onClick = {
                                        menuExpanded = false
                                        onDelete()
                                    }
                                )
                            } else {
                                DropdownMenuItem(
                                    text = { Text("Hide from My Feed", color = MutedSlateText) },
                                    onClick = {
                                        menuExpanded = false
                                        onHide()
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Report Update", color = CrimsonMismatch) },
                                    onClick = {
                                        menuExpanded = false
                                        onReport()
                                    }
                                )
                            }
                        }
                    }
                }
            }

            Text(
                text = post.content,
                style = MaterialTheme.typography.bodyMedium,
                color = OffWhiteText.copy(alpha = 0.9f)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CreateGroupSheet(
    resolvedLocation: ResolvedLocation?,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (
        name: String,
        mission: String,
        category: GroupCategory,
        stateCode: String,
        districtTag: String,
        city: String,
        websiteUrl: String?,
        organizationType: OrganizationType,
        contactEmail: String?,
        ein: String?,
        meetingCadence: String?,
        requestVerification: Boolean
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var orgType by remember { mutableStateOf(OrganizationType.NONPROFIT_501C3) }
    var name by remember { mutableStateOf("") }
    var mission by remember { mutableStateOf("") }
    var city by remember { mutableStateOf(resolvedLocation?.localJurisdiction?.municipalityName.orEmpty()) }
    var stateCode by remember { mutableStateOf(resolvedLocation?.stateCode ?: "ME") }
    var districtTag by remember { mutableStateOf(resolvedLocation?.districtTag ?: "ME-01") }
    var websiteUrl by remember { mutableStateOf("") }
    var contactEmail by remember { mutableStateOf("") }
    var ein by remember { mutableStateOf("") }
    var meetingCadence by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(GroupCategory.ENVIRONMENT) }
    var requestVerification by remember { mutableStateOf(true) }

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
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Register Nonprofit or Group",
                    style = MaterialTheme.typography.headlineSmall,
                    color = OffWhiteText
                )
                Text(
                    text = "Get a public organization page with its own feed, event schedule, and member roster.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MutedSlateText
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Organization type",
                    style = MaterialTheme.typography.labelMedium,
                    color = MutedSlateText
                )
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

            AppleFormField(
                value = name,
                onValueChange = { name = it },
                placeholder = "Organization name (e.g., Example Clean Water Coalition)",
                testTagName = "create_group_name_input"
            )

            AppleFormField(
                value = mission,
                onValueChange = { mission = it },
                placeholder = "Mission statement (what are neighbors organizing around?)",
                singleLine = false,
                minLines = 3,
                testTagName = "create_group_mission_input"
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Focus area",
                    style = MaterialTheme.typography.labelMedium,
                    color = MutedSlateText
                )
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

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AppleFormField(
                    value = city,
                    onValueChange = { city = it },
                    placeholder = "Town or city",
                    modifier = Modifier.weight(1.4f),
                    testTagName = "create_group_city_input"
                )
                AppleFormField(
                    value = stateCode,
                    onValueChange = { stateCode = it.uppercase().take(2) },
                    placeholder = "State",
                    modifier = Modifier.weight(0.6f),
                    testTagName = "create_group_state_input"
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AppleFormField(
                    value = districtTag,
                    onValueChange = { districtTag = it.uppercase().take(10) },
                    placeholder = "District (ME-01)",
                    modifier = Modifier.weight(0.9f),
                    testTagName = "create_group_district_input"
                )
                AppleFormField(
                    value = websiteUrl,
                    onValueChange = { websiteUrl = it },
                    placeholder = "Website (https://…)",
                    modifier = Modifier.weight(1.3f),
                    testTagName = "create_group_website_input"
                )
            }

            AppleFormField(
                value = meetingCadence,
                onValueChange = { meetingCadence = it },
                placeholder = "Regular meetings (e.g., 2nd Thursday · 6:30 PM)",
                testTagName = "create_group_cadence_input"
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AppleFormField(
                    value = contactEmail,
                    onValueChange = { contactEmail = it },
                    placeholder = "Public email (optional)",
                    modifier = Modifier.weight(1.3f),
                    testTagName = "create_group_email_input"
                )
                AppleFormField(
                    value = ein,
                    onValueChange = { ein = it.take(20) },
                    placeholder = "EIN (optional)",
                    modifier = Modifier.weight(0.8f),
                    testTagName = "create_group_ein_input"
                )
            }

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
                    Text("Request Admin Verification", style = MaterialTheme.typography.titleSmall, color = OffWhiteText)
                    Text("Adds your organization to the Admin approval queue for a Verified badge.", style = MaterialTheme.typography.bodySmall, color = MutedSlateText)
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

            Button(
                onClick = {
                    onSubmit(
                        name,
                        mission,
                        category,
                        stateCode,
                        districtTag.ifBlank { "${stateCode.ifBlank { "US" }}-AL" },
                        city,
                        websiteUrl.ifBlank { null },
                        orgType,
                        contactEmail.ifBlank { null },
                        ein.ifBlank { null },
                        meetingCadence.ifBlank { null },
                        requestVerification
                    )
                },
                enabled = !isSubmitting && name.trim().length >= 3 && mission.trim().length >= 10 && city.trim().length >= 2 && stateCode.trim().length == 2,
                colors = ButtonDefaults.buttonColors(
                    containerColor = SafetyOrange,
                    contentColor = OffWhiteText,
                    disabledContainerColor = ElevatedCardHigh,
                    disabledContentColor = SubtleSlateText
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("submit_create_group_button")
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = OffWhiteText)
                } else {
                    Text(text = "Create Organization Page", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ScheduleEventSheet(
    groups: List<ActionGroup>,
    initialGroup: ActionGroup,
    bills: List<BillRecord>,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (
        group: ActionGroup,
        title: String,
        description: String,
        eventType: ActionEventType,
        locationName: String,
        dateLabel: String,
        scheduledEpochMs: Long,
        relatedBillNumber: String?
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val presetSlots = remember { buildUpcomingEventSlots() }

    var selectedGroup by remember { mutableStateOf(initialGroup) }
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var eventType by remember { mutableStateOf(ActionEventType.MEETUP) }
    var locationName by remember { mutableStateOf("") }
    var selectedSlotIndex by remember { mutableIntStateOf(0) }
    var customDateLabel by remember { mutableStateOf(presetSlots.first().label) }
    var selectedBillNumber by remember { mutableStateOf<String?>(null) }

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
            Text(
                text = "Schedule Civic Event",
                style = MaterialTheme.typography.headlineSmall,
                color = OffWhiteText
            )

            // Hosting Group Selector
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Hosted by",
                    style = MaterialTheme.typography.labelMedium,
                    color = MutedSlateText
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(groups, key = { it.id }) { g ->
                        val selected = g.id == selectedGroup.id
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(if (selected) OffWhiteText else ElevatedCardHigh)
                                .clickable { selectedGroup = g }
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = g.name,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = if (selected) ObsidianBg else MutedSlateText,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            AppleFormField(
                value = title,
                onValueChange = { title = it },
                placeholder = "Event title (e.g., Community Preparedness & Pizza Night)",
                testTagName = "schedule_event_title_input"
            )

            // Event Type Chips
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(ActionEventType.entries) { type ->
                    val selected = type == eventType
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(if (selected) SafetyOrange else ElevatedCardHigh)
                            .clickable { eventType = type }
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

            // Quick Time Slot Picker
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Date & time",
                    style = MaterialTheme.typography.labelMedium,
                    color = MutedSlateText
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    presetSlots.forEachIndexed { idx, slot ->
                        item {
                            val selected = idx == selectedSlotIndex
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(if (selected) PartyDemocrat else ElevatedCardHigh)
                                    .clickable {
                                        selectedSlotIndex = idx
                                        customDateLabel = slot.label
                                    }
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    text = slot.label,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (selected) OffWhiteText else MutedSlateText
                                )
                            }
                        }
                    }
                }
                AppleFormField(
                    value = customDateLabel,
                    onValueChange = { customDateLabel = it },
                    placeholder = "Date & time label",
                    testTagName = "schedule_event_date_input"
                )
            }

            AppleFormField(
                value = locationName,
                onValueChange = { locationName = it },
                placeholder = "Venue or meeting link (e.g., Example Community Center)",
                testTagName = "schedule_event_location_input"
            )

            AppleFormField(
                value = description,
                onValueChange = { description = it },
                placeholder = "Agenda, what to bring, and how neighbors can participate",
                singleLine = false,
                minLines = 3,
                testTagName = "schedule_event_desc_input"
            )

            // Optional Linked RepReceipts Bill
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Link a Congressional bill (optional)",
                    style = MaterialTheme.typography.labelMedium,
                    color = MutedSlateText
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(if (selectedBillNumber == null) AppleTertiaryFill else ElevatedCardHigh)
                                .clickable { selectedBillNumber = null }
                                .padding(horizontal = 11.dp, vertical = 7.dp)
                        ) {
                            Text(
                                text = "None",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selectedBillNumber == null) OffWhiteText else MutedSlateText
                            )
                        }
                    }
                    items(bills.take(8), key = { it.id }) { bill ->
                        val selected = selectedBillNumber == bill.billNumber
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(if (selected) PartyDemocrat else ElevatedCardHigh)
                                .clickable { selectedBillNumber = bill.billNumber }
                                .padding(horizontal = 11.dp, vertical = 7.dp)
                        ) {
                            Text(
                                text = bill.billNumber,
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                color = if (selected) OffWhiteText else MutedSlateText
                            )
                        }
                    }
                }
            }

            Button(
                onClick = {
                    val slot = presetSlots[selectedSlotIndex]
                    onSubmit(
                        selectedGroup,
                        title,
                        description,
                        eventType,
                        locationName,
                        customDateLabel,
                        slot.epochMs,
                        selectedBillNumber
                    )
                },
                enabled = !isSubmitting && title.trim().length >= 3 && description.trim().length >= 5 && locationName.trim().length >= 2 && customDateLabel.trim().length >= 3,
                colors = ButtonDefaults.buttonColors(
                    containerColor = SafetyOrange,
                    contentColor = OffWhiteText,
                    disabledContainerColor = ElevatedCardHigh,
                    disabledContentColor = SubtleSlateText
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("submit_schedule_event_button")
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = OffWhiteText)
                } else {
                    Text(text = "Publish Event", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CreatePostSheet(
    groups: List<ActionGroup>,
    initialGroup: ActionGroup,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (group: ActionGroup, content: String, postType: ActionPostType) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedGroup by remember { mutableStateOf(initialGroup) }
    var postType by remember { mutableStateOf(ActionPostType.UPDATE) }
    var content by remember { mutableStateOf("") }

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
            Text(
                text = "Post Coalition Update",
                style = MaterialTheme.typography.headlineSmall,
                color = OffWhiteText
            )

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(groups, key = { it.id }) { g ->
                    val selected = g.id == selectedGroup.id
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(if (selected) OffWhiteText else ElevatedCardHigh)
                            .clickable { selectedGroup = g }
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = g.name,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = if (selected) ObsidianBg else MutedSlateText,
                            maxLines = 1
                        )
                    }
                }
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(ActionPostType.entries) { type ->
                    val selected = type == postType
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(if (selected) SafetyOrange else ElevatedCardHigh)
                            .clickable { postType = type }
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

            AppleFormField(
                value = content,
                onValueChange = { content = it },
                placeholder = "Share an announcement, meeting note, or call to action…",
                singleLine = false,
                minLines = 4,
                testTagName = "create_post_content_input"
            )

            Button(
                onClick = { onSubmit(selectedGroup, content, postType) },
                enabled = !isSubmitting && content.trim().length >= 3,
                colors = ButtonDefaults.buttonColors(
                    containerColor = SafetyOrange,
                    contentColor = OffWhiteText,
                    disabledContainerColor = ElevatedCardHigh,
                    disabledContentColor = SubtleSlateText
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("submit_create_post_button")
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = OffWhiteText)
                } else {
                    Text(text = "Publish Update", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
private fun AppleFormField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    singleLine: Boolean = true,
    minLines: Int = 1,
    testTagName: String = ""
) {
    TextField(
        value = value,
        onValueChange = onValueChange,
        placeholder = {
            Text(text = placeholder, color = SubtleSlateText)
        },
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
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
            .fillMaxWidth()
            .then(if (testTagName.isNotEmpty()) Modifier.testTag(testTagName) else Modifier)
    )
}

private data class EventTimeSlot(
    val label: String,
    val epochMs: Long
)

private fun buildUpcomingEventSlots(): List<EventTimeSlot> {
    val formatter = SimpleDateFormat("EEE, MMM d · h:mm a", Locale.US)
    val offsets = listOf(
        Pair(1, 18),
        Pair(3, 18),
        Pair(5, 11),
        Pair(8, 18)
    )
    return offsets.map { (daysAhead, hour) ->
        val cal = Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, daysAhead)
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        EventTimeSlot(
            label = formatter.format(cal.time),
            epochMs = cal.timeInMillis
        )
    }
}

private fun categoryColors(category: GroupCategory): Pair<Color, Color> = when (category) {
    GroupCategory.ENVIRONMENT -> EmeraldMatch to EmeraldContainer
    GroupCategory.HOUSING -> PartyDemocrat to PartyDemocratContainer
    GroupCategory.EDUCATION -> AppleYellow to AppleYellowContainer
    GroupCategory.HEALTHCARE -> CrimsonMismatch to CrimsonContainer
    GroupCategory.INFRASTRUCTURE -> AppleTeal to AppleTealContainer
    GroupCategory.CIVIC_OVERSIGHT -> PartyIndependent to PartyIndependentContainer
}

private fun formatPostTime(ts: Timestamp?): String {
    val date = ts?.toDate() ?: return "Just now"
    val diffMs = (System.currentTimeMillis() - date.time).coerceAtLeast(0L)
    val mins = diffMs / 60_000L
    val hours = mins / 60L
    val days = hours / 24L
    return when {
        mins < 1L -> "Just now"
        mins < 60L -> "${mins}m ago"
        hours < 24L -> "${hours}h ago"
        days < 7L -> "${days}d ago"
        else -> SimpleDateFormat("MMM d", Locale.US).format(date)
    }
}
