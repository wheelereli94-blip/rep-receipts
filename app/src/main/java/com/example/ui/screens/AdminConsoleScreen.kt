package com.example.ui.screens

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.ActionEvent
import com.example.data.model.ActionGroup
import com.example.data.model.ActionPost
import com.example.data.model.ContentReport
import com.example.data.model.ReportStatus
import com.example.data.model.ReportTargetType
import com.example.data.model.VerificationStatus
import com.example.ui.components.AppleGroupedCard
import com.example.ui.components.AppleInsetDivider
import com.example.ui.components.AppleSectionHeader
import com.example.ui.components.AppleSegmentedControl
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
import com.example.ui.theme.SafetyOrange
import com.example.ui.theme.SubtleSlateText

private enum class AdminTab(val label: String) {
    INSIGHTS("Insights"),
    APPROVALS("Approvals"),
    REPORTS("Reports"),
    MODERATION("Content")
}

@Composable
fun AdminConsoleScreen(
    groups: List<ActionGroup>,
    events: List<ActionEvent>,
    posts: List<ActionPost>,
    reports: List<ContentReport>,
    onBack: () -> Unit,
    onSetVerification: (ActionGroup, VerificationStatus) -> Unit,
    onResolveReport: (ContentReport, ReportStatus, Boolean) -> Unit,
    onDeleteContent: (ReportTargetType, String, String) -> Unit,
    onCancelEvent: (ActionEvent) -> Unit,
    onOpenOrg: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    var activeTab by remember { mutableStateOf(AdminTab.APPROVALS) }

    val pendingGroups = remember(groups) {
        groups.filter { it.parsedVerificationStatus() == VerificationStatus.PENDING }
    }
    val openReports = remember(reports) {
        reports.filter { it.parsedStatus() == ReportStatus.OPEN }
    }
    val sortedGroups = remember(groups) {
        groups.sortedBy {
            when (it.parsedVerificationStatus()) {
                VerificationStatus.PENDING -> 0
                VerificationStatus.UNVERIFIED -> 1
                VerificationStatus.VERIFIED -> 2
                VerificationStatus.REJECTED -> 3
            }
        }
    }
    val sortedReports = remember(reports) {
        reports.sortedBy { if (it.parsedStatus() == ReportStatus.OPEN) 0 else 1 }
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
                .testTag("admin_console_screen"),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Header Bar
            item {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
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
                                .testTag("admin_back_button"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Back",
                                tint = OffWhiteText,
                                modifier = Modifier.size(17.dp)
                            )
                            Text("Action Hub", style = MaterialTheme.typography.labelMedium, color = OffWhiteText)
                        }

                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(EmeraldContainer)
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AdminPanelSettings,
                                contentDescription = null,
                                tint = EmeraldMatch,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "Admin Access",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = EmeraldMatch
                            )
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Admin Console",
                            style = MaterialTheme.typography.displaySmall,
                            color = OffWhiteText
                        )
                        Text(
                            text = "Verify nonprofits & coalitions, review safety reports, and moderate Action Hub content.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MutedSlateText
                        )
                    }

                    // KPI Summary Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AdminMetricCard(
                            label = "Pending Orgs",
                            value = pendingGroups.size.toString(),
                            highlight = pendingGroups.isNotEmpty(),
                            modifier = Modifier.weight(1f)
                        )
                        AdminMetricCard(
                            label = "Open Reports",
                            value = openReports.size.toString(),
                            highlight = openReports.isNotEmpty(),
                            isAlert = true,
                            modifier = Modifier.weight(1f)
                        )
                        AdminMetricCard(
                            label = "Total Orgs",
                            value = groups.size.toString(),
                            highlight = false,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    AppleSegmentedControl(
                        items = AdminTab.entries,
                        selectedItem = activeTab,
                        labelProvider = { tab ->
                            when (tab) {
                                AdminTab.INSIGHTS -> "Insights"
                                AdminTab.APPROVALS -> "Verify (${pendingGroups.size})"
                                AdminTab.REPORTS -> "Reports (${openReports.size})"
                                AdminTab.MODERATION -> "Content"
                            }
                        },
                        onSelect = { activeTab = it },
                        tagPrefix = "admin_tab"
                    )
                }
            }

            // 2. Section Body
            when (activeTab) {
                AdminTab.INSIGHTS -> {
                    val totalMemberships = groups.sumOf { it.memberCount }
                    val verifiedCount = groups.count { it.parsedVerificationStatus() == VerificationStatus.VERIFIED }
                    val scheduledEvents = events.count { it.status == "SCHEDULED" }
                    val totalRsvps = events.sumOf { it.rsvpCount }
                    val resolvedReports = reports.count { it.parsedStatus() != ReportStatus.OPEN }
                    val topStates = groups
                        .groupingBy { it.stateCode.uppercase().ifBlank { "US" } }
                        .eachCount()
                        .entries
                        .sortedByDescending { it.value }
                        .take(5)
                    val topLinkedBills = events
                        .mapNotNull { it.relatedBillNumber?.trim()?.takeIf(String::isNotBlank) }
                        .groupingBy { it }
                        .eachCount()
                        .entries
                        .sortedByDescending { it.value }
                        .take(5)

                    item {
                        AppleSectionHeader(title = "Action Hub engagement")
                    }

                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            AdminMetricCard(
                                label = "Group Joins",
                                value = totalMemberships.toString(),
                                highlight = false,
                                modifier = Modifier.weight(1f)
                            )
                            AdminMetricCard(
                                label = "Event RSVPs",
                                value = totalRsvps.toString(),
                                highlight = false,
                                modifier = Modifier.weight(1f)
                            )
                            AdminMetricCard(
                                label = "Posts",
                                value = posts.size.toString(),
                                highlight = false,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    item {
                        AppleGroupedCard {
                            AdminStatRow("Verified organizations", "$verifiedCount of ${groups.size}")
                            AppleInsetDivider()
                            AdminStatRow("Active scheduled events", "$scheduledEvents of ${events.size}")
                            AppleInsetDivider()
                            AdminStatRow("Safety reports resolved", "$resolvedReports of ${reports.size}")
                        }
                    }

                    if (topStates.isNotEmpty()) {
                        item {
                            AppleSectionHeader(title = "Most active states")
                        }
                        item {
                            AppleGroupedCard {
                                topStates.forEachIndexed { idx, (state, count) ->
                                    if (idx > 0) AppleInsetDivider()
                                    AdminStatRow(state, "$count org${if (count == 1) "" else "s"}")
                                }
                            }
                        }
                    }

                    if (topLinkedBills.isNotEmpty()) {
                        item {
                            AppleSectionHeader(title = "Top bills organizing around")
                        }
                        item {
                            AppleGroupedCard {
                                topLinkedBills.forEachIndexed { idx, (billNum, count) ->
                                    if (idx > 0) AppleInsetDivider()
                                    AdminStatRow(billNum, "$count event${if (count == 1) "" else "s"}")
                                }
                            }
                        }
                    }

                    item {
                        AppleSectionHeader(title = "Product funnel analytics")
                    }
                    item {
                        AppleGroupedCard {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "Firebase Analytics (Privacy-First)",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = OffWhiteText
                                )
                                Text(
                                    text = "Aggregate screen views, district lookup methods (GPS / ZIP / state), ballot completion milestones, Receipts reveals, and Scorecard shares stream to your Firebase Console with Advertising IDs disabled and zero vote-stance tracking.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MutedSlateText
                                )
                            }
                        }
                    }
                }

                AdminTab.APPROVALS -> {
                    if (sortedGroups.isEmpty()) {
                        item {
                            AdminEmptyCard("No organizations registered yet.")
                        }
                    } else {
                        items(sortedGroups, key = { "approve_${it.id}" }) { group ->
                            AdminApprovalCard(
                                group = group,
                                onOpenOrg = { onOpenOrg(group.id) },
                                onVerify = { onSetVerification(group, VerificationStatus.VERIFIED) },
                                onReject = { onSetVerification(group, VerificationStatus.REJECTED) },
                                onRevoke = { onSetVerification(group, VerificationStatus.UNVERIFIED) }
                            )
                        }
                    }
                }

                AdminTab.REPORTS -> {
                    if (sortedReports.isEmpty()) {
                        item {
                            AdminEmptyCard("No community safety reports filed.")
                        }
                    } else {
                        items(sortedReports, key = { "report_${it.id}" }) { report ->
                            val previewTitle = when (report.parsedTargetType()) {
                                ReportTargetType.GROUP -> groups.firstOrNull { it.id == report.targetId }?.name
                                ReportTargetType.EVENT -> events.firstOrNull { it.id == report.targetId }?.title
                                ReportTargetType.POST -> posts.firstOrNull { it.id == report.targetId }?.content?.take(80)
                            }
                            AdminReportCard(
                                report = report,
                                targetPreview = previewTitle,
                                onRemoveAndResolve = { onResolveReport(report, ReportStatus.RESOLVED, true) },
                                onDismissReport = { onResolveReport(report, ReportStatus.DISMISSED, false) }
                            )
                        }
                    }
                }

                AdminTab.MODERATION -> {
                    item {
                        AppleSectionHeader(title = "Organizations (${groups.size})")
                    }
                    if (groups.isEmpty()) {
                        item { AdminEmptyCard("No organizations to moderate.") }
                    } else {
                        items(groups, key = { "mod_grp_${it.id}" }) { group ->
                            AdminModerationRow(
                                badge = group.parsedOrgType().badgeLabel,
                                title = group.name,
                                subtitle = "${group.city}, ${group.stateCode} · ${group.memberCount} members · by ${group.creatorName}",
                                actionLabel = "Remove",
                                onAction = { onDeleteContent(ReportTargetType.GROUP, group.id, group.name) }
                            )
                        }
                    }

                    item {
                        AppleSectionHeader(title = "Events (${events.size})")
                    }
                    if (events.isEmpty()) {
                        item { AdminEmptyCard("No events scheduled.") }
                    } else {
                        items(events, key = { "mod_evt_${it.id}" }) { event ->
                            AdminModerationRow(
                                badge = event.status,
                                title = event.title,
                                subtitle = "${event.groupName} · ${event.dateLabel}",
                                actionLabel = if (event.status == "SCHEDULED") "Cancel" else "Delete",
                                onAction = {
                                    if (event.status == "SCHEDULED") {
                                        onCancelEvent(event)
                                    } else {
                                        onDeleteContent(ReportTargetType.EVENT, event.id, event.title)
                                    }
                                }
                            )
                        }
                    }

                    item {
                        AppleSectionHeader(title = "Posts (${posts.size})")
                    }
                    if (posts.isEmpty()) {
                        item { AdminEmptyCard("No community posts published.") }
                    } else {
                        items(posts, key = { "mod_post_${it.id}" }) { post ->
                            AdminModerationRow(
                                badge = post.parsedPostType().label,
                                title = post.groupName,
                                subtitle = "${post.authorName}: ${post.content.take(90)}",
                                actionLabel = "Delete",
                                onAction = { onDeleteContent(ReportTargetType.POST, post.id, "update in ${post.groupName}") }
                            )
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun AdminStatRow(
    label: String,
    value: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 13.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = OffWhiteText
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium.copy(
                fontFamily = MonoFontFamily,
                fontWeight = FontWeight.SemiBold
            ),
            color = SafetyOrange
        )
    }
}

@Composable
private fun AdminMetricCard(
    label: String,
    value: String,
    highlight: Boolean,
    isAlert: Boolean = false,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = when {
            highlight && isAlert -> CrimsonContainer
            highlight -> AppleYellowContainer
            else -> ElevatedCard
        },
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold),
                color = when {
                    highlight && isAlert -> CrimsonMismatch
                    highlight -> AppleYellow
                    else -> OffWhiteText
                }
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MutedSlateText
            )
        }
    }
}

@Composable
private fun AdminApprovalCard(
    group: ActionGroup,
    onOpenOrg: () -> Unit,
    onVerify: () -> Unit,
    onReject: () -> Unit,
    onRevoke: () -> Unit
) {
    val status = group.parsedVerificationStatus()
    val orgType = group.parsedOrgType()

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = ElevatedCard,
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onOpenOrg() }
            .testTag("admin_approval_${group.id}")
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
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(PartyDemocratContainer)
                        .padding(horizontal = 9.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = orgType.label,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = PartyDemocrat
                    )
                }

                val (stTint, stBg) = when (status) {
                    VerificationStatus.VERIFIED -> EmeraldMatch to EmeraldContainer
                    VerificationStatus.PENDING -> AppleYellow to AppleYellowContainer
                    VerificationStatus.REJECTED -> CrimsonMismatch to CrimsonContainer
                    VerificationStatus.UNVERIFIED -> MutedSlateText to ElevatedCardHigh
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(stBg)
                        .padding(horizontal = 9.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = status.label,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = stTint
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(group.name, style = MaterialTheme.typography.titleMedium, color = OffWhiteText)
                Text(
                    text = "${group.city}, ${group.stateCode} (${group.districtTag}) · Founder: ${group.creatorName}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MutedSlateText
                )
                if (!group.ein.isNullOrBlank()) {
                    Text(
                        text = "EIN: ${group.ein}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                        color = SafetyOrange
                    )
                }
                if (!group.websiteUrl.isNullOrBlank()) {
                    Text(
                        text = group.websiteUrl,
                        style = MaterialTheme.typography.labelSmall,
                        color = PartyDemocrat
                    )
                }
            }

            Text(
                text = group.mission,
                style = MaterialTheme.typography.bodySmall,
                color = OffWhiteText.copy(alpha = 0.85f)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (status != VerificationStatus.VERIFIED) {
                    Button(
                        onClick = onVerify,
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldContainer, contentColor = EmeraldMatch),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).height(42.dp).testTag("admin_verify_${group.id}")
                    ) {
                        Icon(Icons.Rounded.Verified, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Approve & Verify", style = MaterialTheme.typography.labelMedium)
                    }
                    if (status == VerificationStatus.PENDING) {
                        Button(
                            onClick = onReject,
                            colors = ButtonDefaults.buttonColors(containerColor = CrimsonContainer, contentColor = CrimsonMismatch),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.height(42.dp)
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Reject", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                } else {
                    Button(
                        onClick = onRevoke,
                        colors = ButtonDefaults.buttonColors(containerColor = ElevatedCardHigh, contentColor = MutedSlateText),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().height(42.dp)
                    ) {
                        Text("Revoke Verification", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminReportCard(
    report: ContentReport,
    targetPreview: String?,
    onRemoveAndResolve: () -> Unit,
    onDismissReport: () -> Unit
) {
    val isOpen = report.parsedStatus() == ReportStatus.OPEN

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = ElevatedCard,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_report_${report.id}")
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
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Flag,
                        contentDescription = null,
                        tint = if (isOpen) CrimsonMismatch else SubtleSlateText,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "${report.parsedTargetType().label} · ${report.parsedReason().label}",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = if (isOpen) CrimsonMismatch else MutedSlateText
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(if (isOpen) CrimsonContainer else ElevatedCardHigh)
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = report.parsedStatus().label,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isOpen) CrimsonMismatch else MutedSlateText
                    )
                }
            }

            Text(
                text = targetPreview ?: "Item ID: ${report.targetId} (may already be removed)",
                style = MaterialTheme.typography.bodyMedium,
                color = OffWhiteText
            )

            if (!report.details.isNullOrBlank()) {
                Text(
                    text = "Note: ${report.details}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MutedSlateText
                )
            }

            if (isOpen) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onRemoveAndResolve,
                        colors = ButtonDefaults.buttonColors(containerColor = CrimsonContainer, contentColor = CrimsonMismatch),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).height(42.dp)
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text("Remove & Resolve", style = MaterialTheme.typography.labelMedium)
                    }
                    Button(
                        onClick = onDismissReport,
                        colors = ButtonDefaults.buttonColors(containerColor = ElevatedCardHigh, contentColor = OffWhiteText),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.height(42.dp)
                    ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text("Dismiss", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminModerationRow(
    badge: String,
    title: String,
    subtitle: String,
    actionLabel: String,
    onAction: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = ElevatedCard,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = badge,
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                    color = SafetyOrange
                )
                Text(text = title, style = MaterialTheme.typography.titleSmall, color = OffWhiteText)
                Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = MutedSlateText)
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(CrimsonContainer)
                    .clickable { onAction() }
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = CrimsonMismatch
                )
            }
        }
    }
}

@Composable
private fun AdminEmptyCard(message: String) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = ElevatedCard,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MutedSlateText,
            modifier = Modifier.padding(18.dp)
        )
    }
}
