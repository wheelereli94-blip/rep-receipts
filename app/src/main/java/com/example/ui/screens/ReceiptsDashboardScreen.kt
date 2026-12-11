package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.HowToVote
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.ui.graphics.Color
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AuditFilter
import com.example.data.model.BillRecord
import com.example.data.model.RepAlignmentResult
import com.example.data.model.RepVotePosition
import com.example.data.model.Representative
import com.example.data.model.SpotlightMismatch
import com.example.data.model.UserVote
import com.example.data.model.VoteChoice
import com.example.ui.RepReceiptsUiState
import com.example.ui.components.AnimatedAlignmentGauge
import com.example.ui.components.AppleSectionHeader
import com.example.ui.components.AppleSegmentedControl
import com.example.ui.components.DistrictHeatmapCard
import com.example.ui.components.PartyBadge
import com.example.ui.components.RepresentativeAvatar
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
import com.example.ui.theme.SafetyOrange
import com.example.ui.theme.SafetyOrangeContainer
import com.example.ui.theme.SubtleBorder
import com.example.ui.theme.SubtleSlateText

@Composable
fun ReceiptsDashboardScreen(
    uiState: RepReceiptsUiState,
    onSetAuditFilter: (AuditFilter) -> Unit,
    onSelectDistrict: (Int) -> Unit,
    onLookupInputChange: (String) -> Unit,
    onSubmitLookup: () -> Unit,
    onGenerateShareCard: () -> Unit,
    onChallengeFriend: () -> Unit,
    onConfirmDistrict: () -> Unit,
    onHoldAccountable: (RepAlignmentResult) -> Unit,
    onInspectRep: (Representative) -> Unit,
    onEditVotes: () -> Unit,
    onResetVotes: () -> Unit,
    modifier: Modifier = Modifier
) {
    val votedBills = remember(uiState.bills, uiState.votes, uiState.auditFilter, uiState.alignmentResults) {
        uiState.bills.filter { bill ->
            val userVote = uiState.votes[bill.id] ?: return@filter false
            if (userVote.choice == VoteChoice.SKIP) return@filter false

            when (uiState.auditFilter) {
                AuditFilter.ALL -> true
                AuditFilter.HIGH_PRIORITY -> userVote.isHighPriority
                AuditFilter.MATCHES -> uiState.alignmentResults.any { res ->
                    res.comparisons.any { it.bill.id == bill.id && it.isMatch }
                }
                AuditFilter.MISMATCHES -> uiState.alignmentResults.any { res ->
                    res.comparisons.any { it.bill.id == bill.id && !it.isMatch }
                }
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBg),
        contentAlignment = Alignment.TopCenter
    ) {
        if (uiState.substantiveVoteCount == 0) {
            EmptyReceiptsState(onEditVotes = onEditVotes)
            return@Box
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .testTag("receipts_lazy_column"),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // 1. Apple Large Title + Primary Share Actions
            item {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Receipts",
                                style = MaterialTheme.typography.displaySmall,
                                color = OffWhiteText
                            )
                            Text(
                                text = if (uiState.resolvedLocation != null) {
                                    "${uiState.resolvedLocation.districtTag} · ${uiState.substantiveVoteCount} bills audited"
                                } else {
                                    "${uiState.substantiveVoteCount} bills voted · Pick a district to score your reps"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MutedSlateText
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(ElevatedCard)
                                .clickable { onResetVotes() }
                                .testTag("reset_votes_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.RestartAlt,
                                contentDescription = "Reset votes",
                                tint = MutedSlateText,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (uiState.resolvedLocation != null) {
                            Button(
                                onClick = onGenerateShareCard,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = SafetyOrange,
                                    contentColor = OffWhiteText
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 50.dp)
                                    .testTag("generate_share_card_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.IosShare,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.generate_share_card),
                                    style = MaterialTheme.typography.labelLarge,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        OutlinedButton(
                            onClick = onChallengeFriend,
                            border = BorderStroke(1.dp, SubtleBorder),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = ElevatedCard,
                                contentColor = OffWhiteText
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 50.dp)
                                .testTag("challenge_friend_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.GroupAdd,
                                contentDescription = null,
                                tint = SafetyOrange,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.challenge_friend_cta),
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // Keep going nudge when user revealed early (e.g. 3–7 votes)
                    if (uiState.shouldShowAccuracyNudge) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = ElevatedCard,
                            border = BorderStroke(1.dp, SafetyOrange.copy(alpha = 0.35f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("accuracy_nudge_card")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Text(
                                        text = stringResource(R.string.accuracy_nudge_title),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = OffWhiteText
                                    )
                                    Text(
                                        text = "You've voted on ${uiState.substantiveVoteCount} of ${uiState.bills.size} bills. A few more blind votes sharpen your match score.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MutedSlateText
                                    )
                                }
                                Button(
                                    onClick = onEditVotes,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = SafetyOrangeContainer,
                                        contentColor = SafetyOrange
                                    ),
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("accuracy_nudge_continue_button")
                                ) {
                                    Text(
                                        text = "Keep Voting",
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Split-ZIP warning if user hasn't confirmed their exact district yet
                    val locForConfirm = uiState.resolvedLocation
                    if (locForConfirm != null && locForConfirm.needsDistrictConfirmation) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = SafetyOrangeContainer,
                            border = BorderStroke(1.dp, SafetyOrange.copy(alpha = 0.4f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("receipts_split_zip_banner")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = "Your ZIP spans multiple districts",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = OffWhiteText
                                    )
                                    Text(
                                        text = "Confirm your street address or tap Locate Me on the District tab to verify your exact U.S. Representative.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = OffWhiteText.copy(alpha = 0.85f)
                                    )
                                }
                                OutlinedButton(
                                    onClick = onConfirmDistrict,
                                    border = BorderStroke(1.dp, SafetyOrange),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        containerColor = ElevatedCard,
                                        contentColor = OffWhiteText
                                    ),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text("Confirm")
                                }
                            }
                        }
                    }
                }
            }

            // Inline district matching card if user voted before picking a district
            if (uiState.resolvedLocation == null) {
                item {
                    Surface(
                        color = ElevatedCard,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, SubtleBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(SafetyOrangeContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.LocationOn,
                                        contentDescription = null,
                                        tint = SafetyOrange,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Column {
                                    Text(
                                        text = "Match your ${uiState.substantiveVoteCount} votes to your reps",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = OffWhiteText,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "Enter a ZIP code or street address to reveal alignment scores.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MutedSlateText
                                    )
                                }
                            }

                            TextField(
                                value = uiState.lookupInput,
                                onValueChange = onLookupInputChange,
                                placeholder = {
                                    Text(
                                        text = "ZIP code or street address (e.g. 04073)",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = SubtleSlateText
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.Search,
                                        contentDescription = null,
                                        tint = MutedSlateText,
                                        modifier = Modifier.size(20.dp)
                                    )
                                },
                                singleLine = true,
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
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("receipts_inline_lookup_input")
                            )

                            if (uiState.lookupError != null) {
                                Text(
                                    text = uiState.lookupError,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = CrimsonMismatch
                                )
                            }

                            Button(
                                onClick = onSubmitLookup,
                                enabled = !uiState.isLookingUp && uiState.lookupInput.isNotBlank(),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = SafetyOrange,
                                    contentColor = OffWhiteText,
                                    disabledContainerColor = ElevatedCardHigh,
                                    disabledContentColor = SubtleSlateText
                                ),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("receipts_inline_lookup_submit")
                            ) {
                                Text(
                                    text = if (uiState.isLookingUp) "Finding District…" else "Score My Representatives",
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    }
                }
            }

            // 2. Biggest Mismatch Spotlight (Calm Apple Red Tinted Card)
            val spotlight = uiState.spotlightMismatch
            if (spotlight != null) {
                item {
                    val matchingResult = uiState.alignmentResults.firstOrNull {
                        it.rep.bioguideId == spotlight.rep.bioguideId
                    }
                    BiggestMismatchSpotlightCard(
                        spotlight = spotlight,
                        onHoldAccountable = {
                            if (matchingResult != null) onHoldAccountable(matchingResult)
                        }
                    )
                }
            }

            // 3. Delegation Alignment Cards
            if (uiState.alignmentResults.isNotEmpty()) {
                item {
                    AppleSectionHeader(title = "Delegation alignment")
                }

                items(uiState.alignmentResults, key = { it.rep.bioguideId }) { result ->
                    RepresentativeAlignmentCard(
                        result = result,
                        onInspectRep = { onInspectRep(result.rep) },
                        onHoldAccountable = { onHoldAccountable(result) }
                    )
                }
            }

            // 4. Interactive District Alignment Map
            val currentLocation = uiState.resolvedLocation
            if (currentLocation != null) {
                item {
                    DistrictHeatmapCard(
                        location = currentLocation,
                        districtEntries = uiState.stateDistrictHeatmap,
                        maskPolitics = false,
                        showHeatmapControls = true,
                        onSelectDistrict = onSelectDistrict,
                        districtGeoFeatures = uiState.districtGeoFeatures,
                        isLoadingDistrictGeo = uiState.isLoadingDistrictGeo
                    )
                }
            }

            // 5. Bill-by-Bill Audit Section + Apple Segmented Filter
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    AppleSectionHeader(title = stringResource(R.string.audit_table_title))
                    AppleSegmentedControl(
                        items = AuditFilter.entries,
                        selectedItem = uiState.auditFilter,
                        labelProvider = { filter ->
                            when (filter) {
                                AuditFilter.ALL -> "All"
                                AuditFilter.MATCHES -> "Matches"
                                AuditFilter.MISMATCHES -> "Splits"
                                AuditFilter.HIGH_PRIORITY -> "2x"
                            }
                        },
                        onSelect = onSetAuditFilter,
                        tagPrefix = "audit_filter"
                    )
                }
            }

            if (votedBills.isEmpty()) {
                item {
                    Surface(
                        color = ElevatedCard,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "No voted bills match the \"${uiState.auditFilter.label}\" filter.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MutedSlateText,
                            modifier = Modifier.padding(18.dp)
                        )
                    }
                }
            } else {
                items(votedBills, key = { "audit_${it.id}" }) { bill ->
                    val userVote = uiState.votes[bill.id]!!
                    AuditBillComparisonCard(
                        bill = bill,
                        userVote = userVote,
                        results = uiState.alignmentResults
                    )
                }
            }

            item {
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun EmptyReceiptsState(onEditVotes: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 520.dp)
            .padding(28.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "RECEIPTS",
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
            color = SafetyOrange
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Your ballot is empty.",
            style = MaterialTheme.typography.displaySmall,
            color = OffWhiteText
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Vote on a few bills in Blind Mode first, then come back here to compare your choices against your Representative and Senators.",
            style = MaterialTheme.typography.bodyMedium,
            color = MutedSlateText
        )
        Spacer(modifier = Modifier.height(20.dp))
        Button(
            onClick = onEditVotes,
            colors = ButtonDefaults.buttonColors(
                containerColor = SafetyOrange,
                contentColor = OffWhiteText
            ),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.height(48.dp)
        ) {
            Text(
                text = stringResource(R.string.start_blind_vote_cta),
                style = MaterialTheme.typography.labelLarge
            )
        }
    }
}

@Composable
private fun BiggestMismatchSpotlightCard(
    spotlight: SpotlightMismatch,
    onHoldAccountable: () -> Unit
) {
    val comp = spotlight.comparison
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = CrimsonContainer,
        border = BorderStroke(1.dp, CrimsonMismatch.copy(alpha = 0.35f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("biggest_mismatch_card")
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = if (comp.isHighPriority) "BIGGEST SPLIT · 2X PRIORITY" else "BIGGEST SPLIT",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = MonoFontFamily,
                    fontWeight = FontWeight.SemiBold
                ),
                color = CrimsonMismatch
            )

            Text(
                text = "Split on ${comp.bill.billNumber}: You voted ${comp.userChoice.name}, ${spotlight.rep.shortTitleName} voted ${comp.repPosition.label}",
                style = MaterialTheme.typography.titleLarge,
                color = OffWhiteText
            )

            Text(
                text = comp.bill.shortTitle,
                style = MaterialTheme.typography.bodySmall,
                color = OffWhiteText.copy(alpha = 0.8f)
            )

            Spacer(modifier = Modifier.height(2.dp))

            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(ElevatedCard)
                    .border(1.dp, SubtleBorder, RoundedCornerShape(10.dp))
                    .clickable { onHoldAccountable() }
                    .padding(horizontal = 14.dp, vertical = 10.dp)
                    .testTag("spotlight_hold_accountable_button"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Campaign,
                    contentDescription = null,
                    tint = SafetyOrange,
                    modifier = Modifier.size(17.dp)
                )
                Text(
                    text = "Contact ${spotlight.rep.shortTitleName}",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = OffWhiteText
                )
            }
        }
    }
}

@Composable
private fun RepresentativeAlignmentCard(
    result: RepAlignmentResult,
    onInspectRep: () -> Unit,
    onHoldAccountable: () -> Unit
) {
    val rep = result.rep
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = ElevatedCard,
        border = BorderStroke(1.dp, SubtleBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("rep_card_${rep.bioguideId}")
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onInspectRep() },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                RepresentativeAvatar(rep = rep, size = 56.dp)

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = rep.fullName,
                        style = MaterialTheme.typography.titleMedium,
                        color = OffWhiteText
                    )
                    Text(
                        text = rep.districtBadge,
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedSlateText
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PartyBadge(party = rep.party, masked = false)
                        Text(
                            text = if (result.alignmentPercent != null) {
                                "${result.matchedCount} match · ${result.mismatchedCount} split"
                            } else {
                                "No recorded votes on your ballot"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MutedSlateText
                        )
                    }
                }

                AnimatedAlignmentGauge(
                    percent = result.alignmentPercent,
                    size = 70.dp,
                    strokeWidth = 6.dp
                )
            }

            if (result.biggestMismatch != null) {
                val m = result.biggestMismatch
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(ElevatedCardHigh)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Top split",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = CrimsonMismatch
                    )
                    Text(
                        text = "${m.bill.billNumber} — You ${m.userChoice.name} vs ${m.repPosition.label}",
                        style = MaterialTheme.typography.bodySmall,
                        color = OffWhiteText.copy(alpha = 0.88f)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onHoldAccountable,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ElevatedCardHigh,
                        contentColor = SafetyOrange
                    ),
                    shape = RoundedCornerShape(13.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp)
                        .testTag("hold_accountable_${rep.bioguideId}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Campaign,
                        contentDescription = null,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.hold_accountable),
                        style = MaterialTheme.typography.labelLarge
                    )
                }

                Button(
                    onClick = onInspectRep,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ElevatedCardHigh,
                        contentColor = OffWhiteText
                    ),
                    shape = RoundedCornerShape(13.dp),
                    modifier = Modifier
                        .height(46.dp)
                        .testTag("rep_offices_${rep.bioguideId}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LocationOn,
                        contentDescription = "Local offices",
                        tint = EmeraldMatch,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = if (rep.districtOffices.isNotEmpty()) "${rep.districtOffices.size} Offices" else "Offices",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

@Composable
private fun AuditBillComparisonCard(
    bill: BillRecord,
    userVote: UserVote,
    results: List<RepAlignmentResult>
) {
    var expanded by remember { mutableStateOf(false) }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = ElevatedCard,
        border = BorderStroke(1.dp, SubtleBorder),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { expanded = !expanded }
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = bill.billNumber,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = SafetyOrange
                    )
                    if (userVote.isHighPriority) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(SafetyOrangeContainer)
                                .padding(horizontal = 6.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Star,
                                contentDescription = "High Priority 2x",
                                tint = SafetyOrange,
                                modifier = Modifier.size(11.dp)
                            )
                            Text(
                                text = "2x",
                                style = MaterialTheme.typography.labelSmall,
                                color = SafetyOrange
                            )
                        }
                    }
                    Text(
                        text = "· ${bill.category.label}",
                        style = MaterialTheme.typography.labelSmall,
                        color = SubtleSlateText
                    )
                }

                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (expanded) "Collapse summary" else "Expand summary",
                    tint = MutedSlateText,
                    modifier = Modifier.size(20.dp)
                )
            }

            Text(
                text = bill.shortTitle,
                style = MaterialTheme.typography.titleSmall,
                color = OffWhiteText
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(ElevatedCardHigh)
                        .padding(vertical = 8.dp, horizontal = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "You",
                        style = MaterialTheme.typography.labelSmall,
                        color = MutedSlateText
                    )
                    Text(
                        text = userVote.choice.name,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = OffWhiteText
                    )
                }

                results.forEach { res ->
                    val repPos = bill.resolveVoteFor(res.rep)
                    val hasRecordedVote = repPos != RepVotePosition.NO_RECORDED_VOTE
                    val isMatch = hasRecordedVote && (
                        (userVote.choice == VoteChoice.YEA && repPos == RepVotePosition.YEA) ||
                            (userVote.choice == VoteChoice.NAY && repPos == RepVotePosition.NAY)
                        )
                    val tint = when {
                        !hasRecordedVote -> MutedSlateText
                        isMatch -> EmeraldMatch
                        else -> CrimsonMismatch
                    }
                    val bg = when {
                        !hasRecordedVote -> ElevatedCardHigh
                        isMatch -> EmeraldContainer
                        else -> CrimsonContainer
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(bg)
                            .padding(vertical = 8.dp, horizontal = 6.dp)
                            .testTag("audit_cell_${bill.id}_${res.rep.bioguideId}"),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = res.rep.displayLastName,
                            style = MaterialTheme.typography.labelSmall,
                            color = OffWhiteText.copy(alpha = 0.85f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = repPos.label,
                            style = if (hasRecordedVote) {
                                MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold)
                            } else {
                                MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium)
                            },
                            color = tint,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            AnimatedVisibility(visible = expanded) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    HorizontalDivider(thickness = 0.5.dp, color = SubtleBorder)
                    Text(
                        text = bill.summary,
                        style = MaterialTheme.typography.bodySmall,
                        color = OffWhiteText.copy(alpha = 0.86f)
                    )
                    Text(
                        text = "${bill.congressSession} · ${bill.rollCallSummary}",
                        style = MaterialTheme.typography.labelSmall,
                        color = SubtleSlateText
                    )
                }
            }
        }
    }
}
