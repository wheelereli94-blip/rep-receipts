package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.ViewCarousel
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.BillCategory
import com.example.data.model.BillRecord
import com.example.data.model.UserVote
import com.example.data.model.VoteChoice
import com.example.data.model.VoteViewMode
import com.example.ui.MIN_VOTES_FOR_REVEAL
import com.example.ui.RepReceiptsUiState
import com.example.ui.theme.AppleTertiaryFill
import com.example.ui.theme.CrimsonContainer
import com.example.ui.theme.CrimsonMismatch
import com.example.ui.theme.ElevatedCard
import com.example.ui.theme.ElevatedCardHigh
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldMatch
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.MutedSlateText
import com.example.ui.theme.NeutralSkipContainer
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.OffWhiteText
import com.example.ui.theme.SafetyOrange
import com.example.ui.theme.SafetyOrangeContainer
import com.example.ui.theme.SubtleBorder
import com.example.ui.theme.SubtleSlateText

@Composable
fun BlindVoteScreen(
    uiState: RepReceiptsUiState,
    onCastVote: (billId: String, choice: VoteChoice, autoAdvance: Boolean) -> Unit,
    onToggleHighPriority: (billId: String) -> Unit,
    onNavigateCard: (Int) -> Unit,
    onToggleBlindMode: (Boolean) -> Unit,
    onSetViewMode: (VoteViewMode) -> Unit,
    onRevealReceipts: () -> Unit,
    onApplyChallengeCode: (String) -> Unit,
    onExitChallenge: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val activeBills = uiState.activeBallotBills
    val totalBills = activeBills.size
    val votedCount = uiState.substantiveVoteCount
    val challengeVotedCount = uiState.challengeSubstantiveVoteCount
    val safeIndex = uiState.currentCardIndex.coerceIn(0, (totalBills - 1).coerceAtLeast(0))
    val currentBill = activeBills.getOrNull(safeIndex)
    val currentVote = currentBill?.let { uiState.votes[it.id] }
    var showChallengeDialog by remember { mutableStateOf(false) }

    val targetFraction = if (uiState.isChallengeActive) {
        (challengeVotedCount.toFloat() / totalBills.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
    } else if (votedCount < MIN_VOTES_FOR_REVEAL) {
        (votedCount.toFloat() / MIN_VOTES_FOR_REVEAL.toFloat()).coerceIn(0f, 1f)
    } else {
        (votedCount.toFloat() / uiState.bills.size.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
    }
    val animatedProgress by animateFloatAsState(
        targetValue = targetFraction,
        animationSpec = tween(260),
        label = "voteProgress"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBg),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
        ) {
            // Top Controls Strip (compact, large-font safe)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Blind Mode Switch Pill
                    Row(
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .clip(RoundedCornerShape(12.dp))
                            .background(ElevatedCard)
                            .border(1.dp, SubtleBorder, RoundedCornerShape(12.dp))
                            .padding(start = 10.dp, end = 6.dp, top = 2.dp, bottom = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = if (uiState.blindModeEnabled) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                            contentDescription = if (uiState.blindModeEnabled) "Blind Mode active" else "Blind Mode off",
                            tint = if (uiState.blindModeEnabled) SafetyOrange else MutedSlateText,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = stringResource(R.string.blind_mode_label),
                            style = MaterialTheme.typography.labelMedium,
                            color = OffWhiteText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Switch(
                            checked = uiState.blindModeEnabled,
                            onCheckedChange = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onToggleBlindMode(it)
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = OffWhiteText,
                                checkedTrackColor = EmeraldMatch,
                                uncheckedThumbColor = OffWhiteText,
                                uncheckedTrackColor = AppleTertiaryFill,
                                uncheckedBorderColor = Color.Transparent
                            ),
                            modifier = Modifier.testTag("blind_mode_toggle")
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        // Enter friend challenge code button
                        IconButton(
                            onClick = { showChallengeDialog = true },
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(ElevatedCard)
                                .border(1.dp, SubtleBorder, RoundedCornerShape(12.dp))
                                .testTag("ballot_enter_challenge_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.GroupAdd,
                                contentDescription = "Enter friend challenge code",
                                tint = if (uiState.isChallengeActive) SafetyOrange else MutedSlateText,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        // Segmented View Mode Toggle
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(ElevatedCard)
                                .border(1.dp, SubtleBorder, RoundedCornerShape(12.dp))
                                .padding(2.dp),
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            ViewModePill(
                                selected = uiState.voteViewMode == VoteViewMode.CARD_DECK,
                                icon = Icons.Outlined.ViewCarousel,
                                contentDesc = "Card Deck view",
                                tag = "view_mode_deck",
                                onClick = { onSetViewMode(VoteViewMode.CARD_DECK) }
                            )
                            ViewModePill(
                                selected = uiState.voteViewMode == VoteViewMode.FULL_LIST,
                                icon = Icons.AutoMirrored.Rounded.FormatListBulleted,
                                contentDesc = "Full List view",
                                tag = "view_mode_list",
                                onClick = { onSetViewMode(VoteViewMode.FULL_LIST) }
                            )
                        }
                    }
                }

                // Active Friend Challenge banner
                if (uiState.isChallengeActive) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(SafetyOrangeContainer)
                            .border(1.dp, SafetyOrange.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                            .testTag("active_challenge_banner"),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Friend Challenge ${uiState.activeChallengeCode ?: ""} · $challengeVotedCount/$totalBills voted",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = MonoFontFamily,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = OffWhiteText,
                            modifier = Modifier.weight(1f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        TextButton(
                            onClick = onExitChallenge,
                            modifier = Modifier.testTag("exit_challenge_button")
                        ) {
                            Text(
                                text = "Exit",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = SafetyOrange
                            )
                        }
                    }
                }

                // Minimal Progress Bar (3-vote fast unlock!)
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = when {
                                votedCount < MIN_VOTES_FOR_REVEAL ->
                                    "$votedCount of $MIN_VOTES_FOR_REVEAL votes to reveal receipts"
                                uiState.shouldShowAccuracyNudge ->
                                    "$votedCount voted · Ready to reveal (more = sharper score)"
                                else ->
                                    "$votedCount of ${uiState.bills.size} bills voted · Ready to reveal"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (uiState.isReadyForReveal) EmeraldMatch else MutedSlateText,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "${safeIndex + 1} / $totalBills",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                            color = SubtleSlateText
                        )
                    }
                    LinearProgressIndicator(
                        progress = { animatedProgress },
                        color = if (uiState.isReadyForReveal) EmeraldMatch else SafetyOrange,
                        trackColor = ElevatedCardHigh,
                        strokeCap = StrokeCap.Round,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                            .clip(RoundedCornerShape(999.dp))
                    )
                }
            }

            // Main Voting Surface (Card content scrolls independently while Vote Buttons stay PINNED below!)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                if (activeBills.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No bills loaded right now. Tap refresh above to reload Congressional bills.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MutedSlateText
                        )
                    }
                } else if (uiState.voteViewMode == VoteViewMode.CARD_DECK) {
                    AnimatedContent(
                        targetState = safeIndex,
                        transitionSpec = {
                            if (targetState > initialState) {
                                (slideInHorizontally { width -> width / 3 } + fadeIn(tween(220))) togetherWith
                                    (slideOutHorizontally { width -> -width / 3 } + fadeOut(tween(180)))
                            } else {
                                (slideInHorizontally { width -> -width / 3 } + fadeIn(tween(220))) togetherWith
                                    (slideOutHorizontally { width -> width / 3 } + fadeOut(tween(180)))
                            }.using(SizeTransform(clip = false))
                        },
                        label = "billCardDeckTransition",
                        modifier = Modifier.fillMaxSize()
                    ) { index ->
                        val cardBill = activeBills[index.coerceIn(0, activeBills.lastIndex)]
                        val cardVote = uiState.votes[cardBill.id]
                        FocusedBillCardContent(
                            bill = cardBill,
                            userVote = cardVote,
                            blindModeOn = uiState.blindModeEnabled,
                            onToggleHighPriority = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onToggleHighPriority(cardBill.id)
                            }
                        )
                    }
                } else {
                    var selectedCategory by remember { mutableStateOf<BillCategory?>(null) }
                    val filteredBills = remember(activeBills, selectedCategory) {
                        if (selectedCategory == null) activeBills
                        else activeBills.filter { it.category == selectedCategory }
                    }
                    Column(modifier = Modifier.fillMaxSize()) {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            item {
                                CategoryFilterChip(
                                    label = "All (${activeBills.size})",
                                    selected = selectedCategory == null,
                                    onClick = { selectedCategory = null }
                                )
                            }
                            items(BillCategory.entries) { cat ->
                                CategoryFilterChip(
                                    label = cat.label,
                                    selected = selectedCategory == cat,
                                    onClick = { selectedCategory = cat }
                                )
                            }
                        }

                        if (filteredBills.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = "No bills in this category on your active ballot.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MutedSlateText
                                    )
                                    TextButton(onClick = { selectedCategory = null }) {
                                        Text("Show all bills", color = SafetyOrange)
                                    }
                                }
                            }
                        } else {
                            LazyColumn(
                                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                            ) {
                                items(filteredBills, key = { it.id }) { bill ->
                                    CompactBillListRow(
                                        bill = bill,
                                        userVote = uiState.votes[bill.id],
                                        blindModeOn = uiState.blindModeEnabled,
                                        onCastVote = { choice ->
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onCastVote(bill.id, choice, false)
                                        },
                                        onToggleHighPriority = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onToggleHighPriority(bill.id)
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // PINNED BOTTOM VOTING DOCK — Users never have to scroll to tap Yea / Nay / Skip or Reveal!
            Surface(
                color = ObsidianBg,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("pinned_vote_dock")
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    HorizontalDivider(thickness = 1.dp, color = SubtleBorder)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (uiState.voteViewMode == VoteViewMode.CARD_DECK && currentBill != null) {
                            val yeaSelected = currentVote?.choice == VoteChoice.YEA
                            val naySelected = currentVote?.choice == VoteChoice.NAY
                            val skipSelected = currentVote?.choice == VoteChoice.SKIP

                            // Row 1: Big Pinned YEA / NAY Tap Targets (56dp min height + light haptic)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onCastVote(currentBill.id, VoteChoice.YEA, true)
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (yeaSelected) EmeraldMatch else EmeraldContainer,
                                        contentColor = if (yeaSelected) ObsidianBg else EmeraldMatch
                                    ),
                                    border = BorderStroke(1.dp, EmeraldMatch.copy(alpha = if (yeaSelected) 1f else 0.4f)),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 56.dp)
                                        .testTag("vote_yea_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = stringResource(R.string.vote_yea),
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                    )
                                }

                                Button(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onCastVote(currentBill.id, VoteChoice.NAY, true)
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (naySelected) CrimsonMismatch else CrimsonContainer,
                                        contentColor = if (naySelected) OffWhiteText else CrimsonMismatch
                                    ),
                                    border = BorderStroke(1.dp, CrimsonMismatch.copy(alpha = if (naySelected) 1f else 0.4f)),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 56.dp)
                                        .testTag("vote_nay_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = null,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = stringResource(R.string.vote_nay),
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                    )
                                }
                            }

                            // Row 2: Prev / Skip / Next + Pinned Reveal CTA once 3 votes reached
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onNavigateCard(-1)
                                    },
                                    enabled = safeIndex > 0,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(ElevatedCardHigh)
                                        .border(1.dp, SubtleBorder, RoundedCornerShape(10.dp))
                                        .testTag("prev_bill_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                        contentDescription = "Previous bill",
                                        tint = if (safeIndex > 0) OffWhiteText else SubtleSlateText,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }

                                OutlinedButton(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onCastVote(currentBill.id, VoteChoice.SKIP, true)
                                    },
                                    border = BorderStroke(1.dp, SubtleBorder),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        containerColor = if (skipSelected) NeutralSkipContainer else ElevatedCardHigh,
                                        contentColor = OffWhiteText
                                    ),
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("vote_skip_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.SkipNext,
                                        contentDescription = null,
                                        tint = MutedSlateText,
                                        modifier = Modifier.size(17.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = stringResource(R.string.vote_skip),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MutedSlateText
                                    )
                                }

                                Button(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onRevealReceipts()
                                    },
                                    enabled = uiState.isReadyForReveal,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = SafetyOrange,
                                        contentColor = OffWhiteText,
                                        disabledContainerColor = ElevatedCard,
                                        disabledContentColor = SubtleSlateText
                                    ),
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("reveal_receipts_button")
                                ) {
                                    Text(
                                        text = if (uiState.isReadyForReveal) {
                                            "${stringResource(R.string.reveal_receipts_cta)} ($votedCount)"
                                        } else {
                                            val remaining = (MIN_VOTES_FOR_REVEAL - votedCount).coerceAtLeast(1)
                                            "$remaining more to reveal"
                                        },
                                        style = MaterialTheme.typography.labelLarge,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                IconButton(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onNavigateCard(1)
                                    },
                                    enabled = safeIndex < totalBills - 1,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(ElevatedCardHigh)
                                        .border(1.dp, SubtleBorder, RoundedCornerShape(10.dp))
                                        .testTag("next_bill_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                        contentDescription = "Next bill",
                                        tint = if (safeIndex < totalBills - 1) OffWhiteText else SubtleSlateText,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        } else {
                            // Full-list mode pinned Reveal bar
                            Button(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onRevealReceipts()
                                },
                                enabled = uiState.isReadyForReveal,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = SafetyOrange,
                                    contentColor = OffWhiteText,
                                    disabledContainerColor = ElevatedCard,
                                    disabledContentColor = SubtleSlateText
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 50.dp)
                                    .testTag("reveal_receipts_button")
                            ) {
                                Text(
                                    text = if (uiState.isReadyForReveal) {
                                        "${stringResource(R.string.reveal_receipts_cta)} ($votedCount voted)"
                                    } else {
                                        val remaining = (MIN_VOTES_FOR_REVEAL - votedCount).coerceAtLeast(1)
                                        "Vote on $remaining more bill${if (remaining == 1) "" else "s"} to reveal ($votedCount/$MIN_VOTES_FOR_REVEAL)"
                                    },
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showChallengeDialog) {
        EnterChallengeCodeDialog(
            onSubmit = { raw ->
                showChallengeDialog = false
                onApplyChallengeCode(raw)
            },
            onDismiss = { showChallengeDialog = false }
        )
    }
}

@Composable
fun EnterChallengeCodeDialog(
    onSubmit: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var input by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ElevatedCard,
        titleContentColor = OffWhiteText,
        textContentColor = MutedSlateText,
        title = {
            Text(
                text = "Enter Friend Challenge Code",
                style = MaterialTheme.typography.titleLarge,
                color = OffWhiteText
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Paste a friend's code (like RR-ABCDE) or challenge message to take the exact same blind ballot. Only bill IDs are shared — your votes stay private on your device.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MutedSlateText
                )
                TextField(
                    value = input,
                    onValueChange = { input = it },
                    placeholder = {
                        Text(
                            text = "e.g. RR-ABCDE",
                            color = SubtleSlateText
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
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("challenge_code_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmit(input) },
                enabled = input.isNotBlank(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = SafetyOrange,
                    contentColor = OffWhiteText
                ),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("challenge_code_submit_button")
            ) {
                Text("Load Ballot")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("Cancel", color = MutedSlateText)
            }
        }
    )
}

@Composable
private fun ViewModePill(
    selected: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDesc: String,
    tag: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(width = 44.dp, height = 44.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(if (selected) AppleTertiaryFill else Color.Transparent)
            .clickable { onClick() }
            .testTag(tag),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDesc,
            tint = if (selected) OffWhiteText else MutedSlateText,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun FocusedBillCardContent(
    bill: BillRecord,
    userVote: UserVote?,
    blindModeOn: Boolean,
    onToggleHighPriority: () -> Unit
) {
    val isHighPriority = userVote?.isHighPriority == true

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = ElevatedCard,
            border = BorderStroke(1.dp, SubtleBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Header: Bill Number + Category + 2x Star Pill
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(ElevatedCardHigh)
                                .padding(horizontal = 9.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = bill.billNumber,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = MonoFontFamily,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = SafetyOrange
                            )
                        }
                        Text(
                            text = bill.category.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = MutedSlateText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Row(
                        modifier = Modifier
                            .testTag("high_priority_toggle")
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isHighPriority) SafetyOrangeContainer else ElevatedCardHigh)
                            .clickable { onToggleHighPriority() }
                            .padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = if (isHighPriority) Icons.Rounded.Star else Icons.Outlined.StarOutline,
                            contentDescription = stringResource(R.string.high_priority_label),
                            tint = if (isHighPriority) SafetyOrange else MutedSlateText,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "2x",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = if (isHighPriority) SafetyOrange else MutedSlateText
                        )
                    }
                }

                // Title & Plain-English Summary
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = bill.shortTitle,
                        style = MaterialTheme.typography.headlineSmall,
                        color = OffWhiteText
                    )
                    Text(
                        text = bill.summary,
                        style = MaterialTheme.typography.bodyMedium,
                        color = OffWhiteText.copy(alpha = 0.88f)
                    )
                }

                // Editorial Left-Ruled Arguments Block
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Min),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .width(3.dp)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(2.dp))
                                .background(EmeraldMatch)
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.argument_for_label).uppercase(),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = MonoFontFamily,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = EmeraldMatch
                            )
                            Text(
                                text = bill.argumentFor,
                                style = MaterialTheme.typography.bodySmall,
                                color = OffWhiteText.copy(alpha = 0.92f)
                            )
                        }
                    }

                    HorizontalDivider(thickness = 1.dp, color = SubtleBorder)

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Min),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .width(3.dp)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(2.dp))
                                .background(CrimsonMismatch)
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.argument_against_label).uppercase(),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = MonoFontFamily,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = CrimsonMismatch
                            )
                            Text(
                                text = bill.argumentAgainst,
                                style = MaterialTheme.typography.bodySmall,
                                color = OffWhiteText.copy(alpha = 0.92f)
                            )
                        }
                    }
                }

                // Subtle Blind Notice / Sponsor Metadata
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = if (blindModeOn) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                        contentDescription = null,
                        tint = SubtleSlateText,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = if (blindModeOn) {
                            stringResource(R.string.blind_shield_notice)
                        } else {
                            "${bill.voteDate} · ${bill.sponsorNote}"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = SubtleSlateText
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
    }
}

@Composable
private fun CompactBillListRow(
    bill: BillRecord,
    userVote: UserVote?,
    blindModeOn: Boolean,
    onCastVote: (VoteChoice) -> Unit,
    onToggleHighPriority: () -> Unit
) {
    val isHighPriority = userVote?.isHighPriority == true

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = ElevatedCard,
        border = BorderStroke(1.dp, SubtleBorder),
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
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = bill.billNumber,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = SafetyOrange
                    )
                    Text(
                        text = "· ${bill.category.label}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MutedSlateText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                IconButton(
                    onClick = onToggleHighPriority,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = if (isHighPriority) Icons.Rounded.Star else Icons.Outlined.StarOutline,
                        contentDescription = "Toggle High Priority 2x",
                        tint = if (isHighPriority) SafetyOrange else MutedSlateText,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Text(
                text = bill.shortTitle,
                style = MaterialTheme.typography.titleMedium,
                color = OffWhiteText
            )
            Text(
                text = bill.summary,
                style = MaterialTheme.typography.bodySmall,
                color = MutedSlateText
            )

            if (!blindModeOn) {
                Text(
                    text = "${bill.voteDate} · ${bill.sponsorNote}",
                    style = MaterialTheme.typography.labelSmall,
                    color = SubtleSlateText
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                InlineVotePill(
                    label = "Yea",
                    selected = userVote?.choice == VoteChoice.YEA,
                    activeColor = EmeraldMatch,
                    activeBg = EmeraldContainer,
                    onClick = { onCastVote(VoteChoice.YEA) },
                    modifier = Modifier.weight(1f)
                )
                InlineVotePill(
                    label = "Nay",
                    selected = userVote?.choice == VoteChoice.NAY,
                    activeColor = CrimsonMismatch,
                    activeBg = CrimsonContainer,
                    onClick = { onCastVote(VoteChoice.NAY) },
                    modifier = Modifier.weight(1f)
                )
                InlineVotePill(
                    label = "Skip",
                    selected = userVote?.choice == VoteChoice.SKIP,
                    activeColor = OffWhiteText,
                    activeBg = AppleTertiaryFill,
                    onClick = { onCastVote(VoteChoice.SKIP) },
                    modifier = Modifier.weight(0.85f)
                )
            }
        }
    }
}

@Composable
private fun InlineVotePill(
    label: String,
    selected: Boolean,
    activeColor: Color,
    activeBg: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(11.dp))
            .background(if (selected) activeBg else ElevatedCardHigh)
            .clickable { onClick() }
            .padding(horizontal = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
            ),
            color = if (selected) activeColor else MutedSlateText
        )
    }
}

@Composable
private fun CategoryFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .heightIn(min = 40.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(if (selected) OffWhiteText else ElevatedCard)
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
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
