package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.GppGood
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Policy
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.CrimsonContainer
import com.example.ui.theme.CrimsonMismatch
import com.example.ui.theme.ElevatedCard
import com.example.ui.theme.ElevatedCardHigh
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldMatch
import com.example.ui.theme.MutedSlateText
import com.example.ui.theme.OffWhiteText
import com.example.ui.theme.PartyDemocrat
import com.example.ui.theme.PartyDemocratContainer
import com.example.ui.theme.SafetyOrange
import com.example.ui.theme.SafetyOrangeContainer
import com.example.ui.theme.SubtleSlateText

import com.example.data.firebase.AccountDeletionResult
import com.example.data.firebase.deleteMyAccount
import com.example.util.SafeUrlValidator
import androidx.compose.runtime.rememberCoroutineScope
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch

private const val PRIVACY_POLICY_URL = "https://rep-receipts.eli-4c5.workers.dev/privacy.html"
private const val SUPPORT_EMAIL = "info@by5.app"

private enum class SafetyTab(val label: String) {
    OVERVIEW("Safety & Data"),
    PRIVACY_POLICY("Privacy Policy")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrivacySafetySheet(
    votedCount: Int,
    analyticsEnabled: Boolean,
    onToggleAnalytics: (Boolean) -> Unit,
    onExportAudit: () -> String,
    onResetVotes: () -> Unit,
    onDismiss: () -> Unit,
    onFeedback: (String) -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var activeTab by remember { mutableStateOf(SafetyTab.OVERVIEW) }
    var confirmReset by remember { mutableStateOf(false) }
    var confirmDeleteAccount by remember { mutableStateOf(false) }
    var deletingAccount by remember { mutableStateOf(false) }
    val signedIn = remember { Firebase.auth.currentUser != null }
    val scope = rememberCoroutineScope()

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
                .padding(bottom = 28.dp)
                .testTag("privacy_safety_sheet"),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(EmeraldContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.VerifiedUser,
                        contentDescription = null,
                        tint = EmeraldMatch,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Column {
                    Text(
                        text = "Privacy & Safety",
                        style = MaterialTheme.typography.headlineSmall,
                        color = OffWhiteText
                    )
                    Text(
                        text = "Transparency, community guidelines & your data controls",
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedSlateText
                    )
                }
            }

            AppleSegmentedControl(
                items = SafetyTab.entries,
                selectedItem = activeTab,
                labelProvider = { it.label },
                onSelect = { activeTab = it },
                tagPrefix = "privacy_tab"
            )

            when (activeTab) {
                SafetyTab.OVERVIEW -> {
                    // Privacy & Nonpartisan Architecture
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        AppleSectionHeader(title = "Privacy by design")
                        AppleGroupedCard(containerColor = ElevatedCardHigh) {
                            SafetyInfoRow(
                                icon = Icons.Rounded.Lock,
                                tint = EmeraldMatch,
                                bg = EmeraldContainer,
                                title = "On-device Blind Votes",
                                body = "Your ZIP lookup, bill votes, and alignment scores stay stored strictly on your device. No account is required to audit Congress."
                            )
                            AppleInsetDivider(startIndent = 64.dp)
                            SafetyInfoRow(
                                icon = Icons.Rounded.GppGood,
                                tint = PartyDemocrat,
                                bg = PartyDemocratContainer,
                                title = "Verified HTTPS Civic Sources",
                                body = "District lookups and representative offices come directly from the U.S. Census Bureau, official state .gov directories, and open Congressional rosters over encrypted HTTPS."
                            )
                            AppleInsetDivider(startIndent = 64.dp)
                            SafetyInfoRow(
                                icon = Icons.Rounded.NotificationsActive,
                                tint = SafetyOrange,
                                bg = SafetyOrangeContainer,
                                title = "On-device Event Reminders",
                                body = "Event reminders are scheduled locally on your phone with optional notification permission. Calendar export uses a zero-permission system handoff."
                            )
                            AppleInsetDivider(startIndent = 64.dp)
                            SafetyInfoRow(
                                icon = Icons.Rounded.Policy,
                                tint = SafetyOrange,
                                bg = SafetyOrangeContainer,
                                title = "Community Action Hub Guidelines",
                                body = "Keep organizing constructive, factual, and lawful. Harassment, doxxing, spam, or threats are prohibited. Tap the menu on any group, event, or update to Report or Hide it."
                            )
                        }
                    }

                    // Personal Data Controls
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        AppleSectionHeader(title = "Your data controls")

                        AppleGroupedCard(containerColor = ElevatedCardHigh) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 15.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = "Anonymous usage analytics",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = OffWhiteText
                                    )
                                    Text(
                                        text = "Helps improve app reliability. Never collects Yea/Nay vote stances, street addresses, or Advertising IDs.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MutedSlateText
                                    )
                                }
                                Switch(
                                    checked = analyticsEnabled,
                                    onCheckedChange = onToggleAnalytics,
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = OffWhiteText,
                                        checkedTrackColor = EmeraldMatch,
                                        uncheckedThumbColor = OffWhiteText,
                                        uncheckedTrackColor = ElevatedCard
                                    ),
                                    modifier = Modifier.testTag("analytics_opt_in_toggle")
                                )
                            }
                        }

                        Button(
                            onClick = {
                                val exportText = onExportAudit()
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                clipboard.setPrimaryClip(ClipData.newPlainText("RepReceipts Civic Audit", exportText))
                                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_SUBJECT, "RepReceipts Personal Civic Audit")
                                    putExtra(Intent.EXTRA_TEXT, exportText)
                                }
                                runCatching {
                                    context.startActivity(Intent.createChooser(shareIntent, "Export Civic Audit"))
                                }.onFailure {
                                    onFeedback("Audit summary copied to clipboard.")
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = OffWhiteText,
                                contentColor = ElevatedCard
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("export_voting_audit_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.IosShare,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Export My Voting Audit",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                            )
                        }

                        if (votedCount > 0) {
                            if (!confirmReset) {
                                Button(
                                    onClick = { confirmReset = true },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = CrimsonContainer,
                                        contentColor = CrimsonMismatch
                                    ),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("privacy_reset_votes_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Clear Local Votes ($votedCount)",
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                            } else {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Button(
                                        onClick = { confirmReset = false },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = ElevatedCardHigh,
                                            contentColor = OffWhiteText
                                        ),
                                        shape = RoundedCornerShape(13.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(46.dp)
                                    ) {
                                        Text("Cancel", style = MaterialTheme.typography.labelLarge)
                                    }
                                    Button(
                                        onClick = {
                                            confirmReset = false
                                            onResetVotes()
                                            onDismiss()
                                        },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = CrimsonMismatch,
                                            contentColor = OffWhiteText
                                        ),
                                        shape = RoundedCornerShape(13.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(46.dp)
                                            .testTag("confirm_clear_votes_button")
                                    ) {
                                        Text("Confirm Clear", style = MaterialTheme.typography.labelLarge)
                                    }
                                }
                            }
                        }
                    }

                    // Help and account
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        AppleSectionHeader(title = "Help & account")
                        AppleGroupedCard(containerColor = ElevatedCardHigh) {
                            ExternalLinkRow(
                                icon = Icons.Rounded.Policy,
                                title = "Contact support",
                                subtitle = SUPPORT_EMAIL,
                                tag = "contact_support_button",
                                onClick = {
                                    try {
                                        context.startActivity(
                                            Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:$SUPPORT_EMAIL"))
                                                .putExtra(Intent.EXTRA_SUBJECT, "RepReceipts")
                                        )
                                    } catch (_: Exception) {
                                        onFeedback("No e-mail app found. Write to $SUPPORT_EMAIL")
                                    }
                                }
                            )
                        }
                        if (signedIn) {
                            Text(
                                text = "Delete my account removes your Action Hub sign-in, profile, group memberships and RSVPs. Groups, events and posts you published can be deleted in the Action Hub first.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MutedSlateText
                            )
                            if (!confirmDeleteAccount) {
                                Button(
                                    onClick = { confirmDeleteAccount = true },
                                    enabled = !deletingAccount,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = CrimsonContainer,
                                        contentColor = CrimsonMismatch
                                    ),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("delete_account_button")
                                ) {
                                    Text(if (deletingAccount) "Deleting..." else "Delete my account", style = MaterialTheme.typography.labelLarge)
                                }
                            } else {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Button(
                                        onClick = { confirmDeleteAccount = false },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = ElevatedCardHigh,
                                            contentColor = OffWhiteText
                                        ),
                                        shape = RoundedCornerShape(13.dp),
                                        modifier = Modifier.weight(1f).height(46.dp)
                                    ) {
                                        Text("Cancel", style = MaterialTheme.typography.labelLarge)
                                    }
                                    Button(
                                        onClick = {
                                            confirmDeleteAccount = false
                                            deletingAccount = true
                                            scope.launch {
                                                val message = when (val result = deleteMyAccount(context)) {
                                                    AccountDeletionResult.Deleted -> "Your account was deleted."
                                                    AccountDeletionResult.NotSignedIn -> "You're not signed in."
                                                    AccountDeletionResult.NeedsFreshSignIn -> "For your safety, sign out, sign in again, then delete."
                                                    is AccountDeletionResult.Failed -> result.message
                                                }
                                                deletingAccount = false
                                                onFeedback(message)
                                                onDismiss()
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = CrimsonMismatch,
                                            contentColor = OffWhiteText
                                        ),
                                        shape = RoundedCornerShape(13.dp),
                                        modifier = Modifier.weight(1f).height(46.dp).testTag("confirm_delete_account_button")
                                    ) {
                                        Text("Delete for good", style = MaterialTheme.typography.labelLarge)
                                    }
                                }
                            }
                        }
                    }
                }

                SafetyTab.PRIVACY_POLICY -> {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        AppleSectionHeader(title = "Non-government disclaimer")
                        AppleGroupedCard(containerColor = ElevatedCardHigh) {
                            SafetyInfoRow(
                                icon = Icons.Rounded.Info,
                                tint = PartyDemocrat,
                                bg = PartyDemocratContainer,
                                title = "Independent Civic App",
                                body = "RepReceipts is an independent, nonpartisan project and is NOT affiliated with, endorsed by, or representing any federal, state, or local government agency."
                            )
                        }

                        AppleSectionHeader(title = "Data safety & collection")
                        AppleGroupedCard(containerColor = ElevatedCardHigh) {
                            PolicyClauseRow(
                                heading = "1. Zero-Login Local Storage & Optional Coarse Location",
                                body = "Your ZIP/address lookup, Blind Vote answers, priority weights, and event reminder toggles stay strictly on your device in local storage. If you tap Locate Me, approximate foreground location is sent once over HTTPS to the U.S. Census Geocoder and never stored on our servers."
                            )
                            AppleInsetDivider()
                            PolicyClauseRow(
                                heading = "2. Optional Action Hub Account",
                                body = "Google Sign-In is only needed if you join or register a nonprofit/action group, RSVP to events, or post updates. When signed in, your display name, user ID, and community posts/events are stored in Firebase Firestore with strict owner-based security rules."
                            )
                            AppleInsetDivider()
                            PolicyClauseRow(
                                heading = "3. Public Civic Data Sources",
                                body = "Live civic records are queried over HTTPS from the U.S. Census Bureau Geocoder & TIGERweb, Zippopotam.us, the @unitedstates Congress dataset, official 50-state .gov portals, and optional Congress.gov / Open States feeds."
                            )
                            AppleInsetDivider()
                            PolicyClauseRow(
                                heading = "4. No Ads & Privacy-First Analytics",
                                body = "RepReceipts contains zero advertising SDKs, strips Android Advertising IDs, and never accesses contacts, SMS, call logs, background location, or personal calendars. Optional aggregate Firebase Analytics tracks feature usage (never your Yea/Nay votes or street address) and can be disabled anytime on the Safety & Data tab."
                            )
                            AppleInsetDivider()
                            PolicyClauseRow(
                                heading = "5. Deletion & Portability",
                                body = "You can export or permanently wipe local votes anytime on the Safety & Data tab. Organizers and authors can delete their organizations, events, and updates directly inside the Action Hub. Signed-in users can delete their account on the Safety & Data tab."
                            )
                        }

                        Button(
                            onClick = {
                                openValidatedUrl(context, PRIVACY_POLICY_URL, onFeedback)
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = OffWhiteText,
                                contentColor = ElevatedCard
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("open_full_privacy_policy_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.OpenInNew,
                                contentDescription = null,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "View Full Privacy Policy on GitHub",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                            )
                        }

                        Button(
                            onClick = {
                                val summary = buildString {
                                    appendLine("RepReceipts Privacy Policy Summary")
                                    appendLine("• Independent nonpartisan civic app — not affiliated with any government agency.")
                                    appendLine("• Blind Vote answers and district lookups stay locally on your device.")
                                    appendLine("• Google Sign-In is optional and used solely for Community Action Hub groups, events, and updates.")
                                    appendLine("• Zero ads, zero ad trackers, HTTPS-only civic data sources, and full user deletion controls.")
                                    appendLine("• Full policy: $PRIVACY_POLICY_URL")
                                }.trim()
                                val intent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_SUBJECT, "RepReceipts Privacy Policy")
                                    putExtra(Intent.EXTRA_TEXT, summary)
                                }
                                runCatching {
                                    context.startActivity(Intent.createChooser(intent, "Share Privacy Policy"))
                                }.onFailure {
                                    onFeedback("Unable to open share sheet.")
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ElevatedCardHigh,
                                contentColor = OffWhiteText
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("share_privacy_policy_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.IosShare,
                                contentDescription = null,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Share Privacy Summary", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }

            Text(
                text = stringResource(R.string.disclaimer_footer),
                style = MaterialTheme.typography.bodySmall,
                color = SubtleSlateText
            )
        }
    }
}

@Composable
private fun PolicyClauseRow(
    heading: String,
    body: String
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(15.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = heading,
            style = MaterialTheme.typography.titleSmall,
            color = OffWhiteText
        )
        Text(
            text = body,
            style = MaterialTheme.typography.bodySmall,
            color = MutedSlateText
        )
    }
}

@Composable
private fun SafetyInfoRow(
    icon: ImageVector,
    tint: Color,
    bg: Color,
    title: String,
    body: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(15.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(bg),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(19.dp)
            )
        }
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
                text = body,
                style = MaterialTheme.typography.bodySmall,
                color = MutedSlateText
            )
        }
    }
}

@Composable
private fun ExternalLinkRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    tag: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 15.dp, vertical = 14.dp)
            .testTag(tag),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = SafetyOrange,
            modifier = Modifier.size(20.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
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
        Icon(
            imageVector = Icons.Rounded.OpenInNew,
            contentDescription = "Open external link",
            tint = SubtleSlateText,
            modifier = Modifier.size(17.dp)
        )
    }
}

private fun openValidatedUrl(
    context: Context,
    rawUrl: String,
    onFeedback: (String) -> Unit
) {
    val safeUrl = SafeUrlValidator.sanitizePublicHttpsUrl(rawUrl)
    if (safeUrl == null) {
        onFeedback("Blocked unsafe link.")
        return
    }
    runCatching {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(safeUrl)))
    }.onFailure {
        onFeedback("No browser available to open link.")
    }
}
