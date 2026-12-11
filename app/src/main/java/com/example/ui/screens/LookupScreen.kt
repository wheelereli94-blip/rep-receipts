package com.example.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.HowToVote
import androidx.compose.material.icons.rounded.LocationCity
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.example.R
import com.example.data.StateCivicDirectory
import com.example.data.UsStatesCatalog
import com.example.data.model.BillRecord
import com.example.data.model.DataSourceMode
import com.example.data.model.Representative
import com.example.data.model.ResolvedLocation
import com.example.data.model.StateLegislator
import com.example.data.model.UserVote
import com.example.data.model.VoteChoice
import com.example.ui.RepReceiptsUiState
import com.example.ui.components.AppleGroupedCard
import com.example.ui.components.AppleInsetDivider
import com.example.ui.components.AppleSectionHeader
import com.example.ui.components.DistrictHeatmapCard
import kotlinx.coroutines.launch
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
import com.example.ui.theme.PartyDemocrat
import com.example.ui.theme.PartyDemocratContainer
import com.example.ui.theme.SafetyOrange
import com.example.ui.theme.SafetyOrangeContainer
import com.example.ui.theme.SubtleBorder
import com.example.ui.theme.SubtleSlateText
import com.example.util.SafeUrlValidator

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LookupScreen(
    uiState: RepReceiptsUiState,
    onLookupInputChange: (String) -> Unit,
    onSubmitLookup: () -> Unit,
    onLocateCoordinates: (Double, Double) -> Unit,
    onSelectState: (String) -> Unit,
    onSelectDistrict: (Int) -> Unit,
    onSelectRep: (Representative) -> Unit,
    onQuickVoteBill: (String, VoteChoice) -> Unit,
    onOpenBillInBlindVote: (Int) -> Unit,
    onStartBlindVote: () -> Unit,
    onGoToReceipts: () -> Unit,
    onRetrySync: () -> Unit,
    onApplyChallengeCode: (String) -> Unit,
    onFeedback: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    var stateDropdownExpanded by remember { mutableStateOf(false) }
    var showChallengeDialog by remember { mutableStateOf(false) }

    fun fetchCoarseLocationAndLookup() {
        resolveCoarseDeviceLocation(
            context = context,
            onSuccess = { lat, lng -> onLocateCoordinates(lat, lng) },
            onFailure = { msg -> onFeedback(msg) }
        )
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            fetchCoarseLocationAndLookup()
        } else {
            onFeedback("Location permission declined. Enter any 5-digit ZIP or pick a state instead.")
        }
    }

    fun requestUseMyLocation() {
        val hasPerm = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        if (hasPerm) {
            fetchCoarseLocationAndLookup()
        } else {
            locationPermissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
        }
    }

    val nextUnvotedBill = remember(uiState.bills, uiState.votes) {
        uiState.bills.firstOrNull { !uiState.votes.containsKey(it.id) }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBg),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // 0. Friendly Offline Notice when live sync is unavailable
            if (uiState.dataSourceMode == DataSourceMode.BUILTIN_DATASET && !uiState.isSyncingCivicData) {
                item {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = ElevatedCard,
                        border = BorderStroke(1.dp, SubtleBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("offline_status_banner")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CloudOff,
                                contentDescription = "Offline mode active",
                                tint = MutedSlateText,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = stringResource(R.string.offline_banner_body),
                                style = MaterialTheme.typography.bodySmall,
                                color = MutedSlateText,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(
                                onClick = onRetrySync,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("offline_retry_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = "Retry live sync",
                                    tint = SafetyOrange,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Retry",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = SafetyOrange
                                )
                            }
                        }
                    }
                }
            }

            // 0b. Prominent Split-ZIP Confirmation Banner at top whenever ZIP spans multiple districts
            val activeLocation = uiState.resolvedLocation
            if (activeLocation != null && activeLocation.needsDistrictConfirmation) {
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = SafetyOrangeContainer,
                        border = BorderStroke(1.dp, SafetyOrange.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("split_zip_confirmation_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.WarningAmber,
                                    contentDescription = "District confirmation needed",
                                    tint = SafetyOrange,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = stringResource(R.string.split_zip_title),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = OffWhiteText
                                )
                            }
                            Text(
                                text = stringResource(R.string.split_zip_body),
                                style = MaterialTheme.typography.bodySmall,
                                color = MutedSlateText
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = { requestUseMyLocation() },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = SafetyOrange,
                                        contentColor = OffWhiteText
                                    ),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("confirm_district_locate_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.MyLocation,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Locate Me",
                                        style = MaterialTheme.typography.labelLarge,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                OutlinedButton(
                                    onClick = {
                                        onLookupInputChange("")
                                        scope.launch { listState.animateScrollToItem(5) }
                                    },
                                    border = BorderStroke(1.dp, SubtleBorder),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        containerColor = ElevatedCard,
                                        contentColor = OffWhiteText
                                    ),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("confirm_district_address_button")
                                ) {
                                    Text(
                                        text = "Street Address",
                                        style = MaterialTheme.typography.labelLarge,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            val candidates = activeLocation.candidateDistricts
                                .ifEmpty { activeLocation.availableDistricts }
                            if (candidates.size > 1) {
                                Text(
                                    text = "Or tap your exact district to confirm:",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MutedSlateText
                                )
                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    items(candidates) { districtNum ->
                                        Box(
                                            modifier = Modifier
                                                .testTag("confirm_district_chip_$districtNum")
                                                .heightIn(min = 44.dp)
                                                .clip(RoundedCornerShape(999.dp))
                                                .background(ElevatedCard)
                                                .border(1.dp, SubtleBorder, RoundedCornerShape(999.dp))
                                                .clickable { onSelectDistrict(districtNum) }
                                                .padding(horizontal = 16.dp, vertical = 10.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = "${activeLocation.stateCode}-${districtNum.toString().padStart(2, '0')}",
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontFamily = MonoFontFamily,
                                                    fontWeight = FontWeight.SemiBold
                                                ),
                                                color = OffWhiteText
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 1. Editorial Masthead Lead + Dateline (Clean print hierarchy, no stock hero overlay or KPI bloat)
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = stringResource(R.string.hero_tagline),
                        style = MaterialTheme.typography.displaySmall,
                        color = OffWhiteText
                    )
                    Text(
                        text = stringResource(R.string.hero_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MutedSlateText
                    )

                    // Editorial mono dateline strip
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        HorizontalDivider(thickness = 1.dp, color = SubtleBorder)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${uiState.totalLegislatorsLoaded} MEMBERS · ${uiState.bills.size} FLOOR BILLS",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = MonoFontFamily,
                                    fontSize = 11.sp,
                                    letterSpacing = 0.5.sp
                                ),
                                color = SubtleSlateText
                            )
                            Text(
                                text = "${uiState.substantiveVoteCount}/${uiState.bills.size} VOTED",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = MonoFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 11.sp
                                ),
                                color = if (uiState.substantiveVoteCount > 0) EmeraldMatch else SafetyOrange
                            )
                        }
                        HorizontalDivider(thickness = 1.dp, color = SubtleBorder)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onStartBlindVote,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = SafetyOrange,
                                contentColor = OffWhiteText
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1.25f)
                                .heightIn(min = 48.dp)
                                .testTag("hero_start_blind_vote_button")
                        ) {
                            Text(
                                text = if (uiState.substantiveVoteCount > 0) {
                                    "Continue Ballot (${uiState.substantiveVoteCount})"
                                } else {
                                    "Start Blind Vote"
                                },
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        }

                        OutlinedButton(
                            onClick = { requestUseMyLocation() },
                            enabled = !uiState.isLookingUp,
                            border = BorderStroke(1.dp, SubtleBorder),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = ElevatedCard,
                                contentColor = OffWhiteText
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("hero_locate_me_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MyLocation,
                                contentDescription = null,
                                tint = MutedSlateText,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Locate Me",
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = { showChallengeDialog = true },
                        border = BorderStroke(1.dp, SubtleBorder),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = Color.Transparent,
                            contentColor = MutedSlateText
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("lookup_enter_challenge_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.GroupAdd,
                            contentDescription = "Enter a friend's challenge code",
                            tint = SafetyOrange,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Have a friend's challenge code?",
                            style = MaterialTheme.typography.labelLarge,
                            color = OffWhiteText
                        )
                    }
                }
            }

            // 3. Instant Interactive Poll Card (Vote right from Home with ZERO typing!)
            if (nextUnvotedBill != null) {
                item {
                    InstantHomePollCard(
                        bill = nextUnvotedBill,
                        votedCount = uiState.substantiveVoteCount,
                        totalBills = uiState.bills.size,
                        onVote = { choice -> onQuickVoteBill(nextUnvotedBill.id, choice) },
                        onOpenDeck = onStartBlindVote
                    )
                }
            }

            // 4. Resolved Delegation (Shown immediately when a location is active)
            val location = uiState.resolvedLocation
            if (location != null && uiState.delegation.isNotEmpty()) {
                item {
                    DelegationPreviewSection(
                        location = location,
                        delegation = uiState.delegation,
                        maskPolitics = uiState.shouldMaskPolitics,
                        votedCount = uiState.substantiveVoteCount,
                        hasRevealed = uiState.hasRevealedReceipts,
                        onSelectDistrict = onSelectDistrict,
                        onSelectRep = onSelectRep,
                        onLocateMe = { requestUseMyLocation() },
                        onEnterStreetAddress = {
                            onLookupInputChange("")
                            scope.launch { listState.animateScrollToItem(5) }
                        },
                        onStartBlindVote = onStartBlindVote,
                        onGoToReceipts = onGoToReceipts
                    )
                }

                item {
                    LocalAndStateGovernmentSection(
                        location = location,
                        stateLegislators = uiState.stateLegislators,
                        isLoadingStateLegislators = uiState.isLoadingStateLegislators,
                        maskPolitics = uiState.shouldMaskPolitics,
                        onFeedback = onFeedback
                    )
                }

                item {
                    DistrictHeatmapCard(
                        location = location,
                        districtEntries = uiState.stateDistrictHeatmap,
                        maskPolitics = uiState.shouldMaskPolitics,
                        showHeatmapControls = uiState.hasRevealedReceipts && uiState.substantiveVoteCount > 0,
                        onSelectDistrict = onSelectDistrict,
                        districtGeoFeatures = uiState.districtGeoFeatures,
                        isLoadingDistrictGeo = uiState.isLoadingDistrictGeo
                    )
                }
            }

            // 5. Find or Switch Delegation Card (Compact Spotlight Search + 1-Tap Sample Cities + 50-State Picker)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    AppleSectionHeader(
                        title = if (location == null) "Find your delegation" else "Change district",
                        trailing = {
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(PartyDemocratContainer)
                                    .clickable { requestUseMyLocation() }
                                    .padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.MyLocation,
                                    contentDescription = "Use current location",
                                    tint = PartyDemocrat,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = "Use GPS",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = PartyDemocrat
                                )
                            }
                        }
                    )

                    AppleGroupedCard {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            TextField(
                                value = uiState.lookupInput,
                                onValueChange = onLookupInputChange,
                                placeholder = {
                                    Text(
                                        text = stringResource(R.string.lookup_hint),
                                        color = SubtleSlateText
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.Search,
                                        contentDescription = null,
                                        tint = MutedSlateText
                                    )
                                },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                keyboardActions = KeyboardActions(
                                    onSearch = {
                                        focusManager.clearFocus()
                                        onSubmitLookup()
                                    }
                                ),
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
                                    .testTag("lookup_input")
                            )

                            Button(
                                onClick = {
                                    focusManager.clearFocus()
                                    onSubmitLookup()
                                },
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
                                    .testTag("lookup_submit_button")
                            ) {
                                if (uiState.isLookingUp) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = OffWhiteText
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Looking up district…")
                                } else {
                                    Text(
                                        text = stringResource(R.string.lookup_button),
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                            }

                            // Quick-try ZIP tags
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "Try a ZIP:",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                    color = SubtleSlateText
                                )
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    val samples = listOf(
                                        "04073" to "Sanford, ME",
                                        "94107" to "San Francisco",
                                        "10001" to "New York",
                                        "78701" to "Austin",
                                        "60611" to "Chicago"
                                    )
                                    items(samples) { (zip, city) ->
                                        Row(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(ElevatedCardHigh)
                                                .border(1.dp, SubtleBorder, RoundedCornerShape(8.dp))
                                                .clickable {
                                                    onLookupInputChange(zip)
                                                    onSubmitLookup()
                                                }
                                                .padding(horizontal = 10.dp, vertical = 7.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = city,
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                                                color = OffWhiteText
                                            )
                                            Text(
                                                text = zip,
                                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                                color = SubtleSlateText
                                            )
                                        }
                                    }
                                }
                            }

                            if (uiState.lookupError != null) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(CrimsonContainer)
                                        .padding(12.dp)
                                ) {
                                    Text(
                                        text = uiState.lookupError,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = OffWhiteText
                                    )
                                }
                            }

                            ExposedDropdownMenuBox(
                                expanded = stateDropdownExpanded,
                                onExpandedChange = { stateDropdownExpanded = !stateDropdownExpanded },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                val selectedLabel = uiState.resolvedLocation?.let {
                                    "${it.stateName} (${it.stateCode})"
                                } ?: ""
                                TextField(
                                    value = selectedLabel,
                                    onValueChange = {},
                                    readOnly = true,
                                    placeholder = {
                                        Text(
                                            text = stringResource(R.string.state_dropdown_label),
                                            color = MutedSlateText
                                        )
                                    },
                                    trailingIcon = {
                                        ExposedDropdownMenuDefaults.TrailingIcon(expanded = stateDropdownExpanded)
                                    },
                                    colors = TextFieldDefaults.colors(
                                        focusedContainerColor = ElevatedCardHigh,
                                        unfocusedContainerColor = ElevatedCardHigh,
                                        focusedIndicatorColor = Color.Transparent,
                                        unfocusedIndicatorColor = Color.Transparent,
                                        focusedTextColor = OffWhiteText,
                                        unfocusedTextColor = OffWhiteText
                                    ),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                        .fillMaxWidth()
                                        .testTag("state_dropdown")
                                )

                                ExposedDropdownMenu(
                                    expanded = stateDropdownExpanded,
                                    onDismissRequest = { stateDropdownExpanded = false },
                                    containerColor = ElevatedCardHigh
                                ) {
                                    UsStatesCatalog.allStates.forEach { state ->
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    text = "${state.name} (${state.code})",
                                                    color = OffWhiteText,
                                                    style = MaterialTheme.typography.bodyMedium
                                                )
                                            },
                                            onClick = {
                                                stateDropdownExpanded = false
                                                onSelectState(state.code)
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 6. Browsable Congressional Bills Carousel
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    AppleSectionHeader(
                        title = "On the floor",
                        trailing = {
                            Text(
                                text = "View all ${uiState.bills.size}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = SafetyOrange,
                                modifier = Modifier.clickable { onStartBlindVote() }
                            )
                        }
                    )

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        itemsIndexed(uiState.bills, key = { _, bill -> bill.id }) { index, bill ->
                            val userVote = uiState.votes[bill.id]
                            HomeBillPreviewCard(
                                bill = bill,
                                userVote = userVote,
                                onClick = { onOpenBillInBlindVote(index) }
                            )
                        }
                    }
                }
            }

            item {
                Text(
                    text = stringResource(R.string.disclaimer_footer),
                    style = MaterialTheme.typography.bodySmall,
                    color = SubtleSlateText,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
                )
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
private fun InstantHomePollCard(
    bill: BillRecord,
    votedCount: Int,
    totalBills: Int,
    onVote: (VoteChoice) -> Unit,
    onOpenDeck: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        AppleSectionHeader(
            title = "Next bill on your ballot",
            trailing = {
                Text(
                    text = "$votedCount/$totalBills cast",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                    color = SubtleSlateText
                )
            }
        )

        Surface(
            shape = RoundedCornerShape(14.dp),
            color = ElevatedCard,
            border = BorderStroke(1.dp, SubtleBorder),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("home_instant_poll_card")
        ) {
            AnimatedContent(
                targetState = bill,
                label = "home_poll_transition"
            ) { currentBill ->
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
                            modifier = Modifier.weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = currentBill.billNumber,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = MonoFontFamily,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = SafetyOrange
                            )
                            Text(
                                text = "· ${currentBill.category.label.uppercase()}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = MonoFontFamily,
                                    fontSize = 10.5.sp
                                ),
                                color = SubtleSlateText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        TextButton(
                            onClick = onOpenDeck,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text(
                                text = "Read arguments",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                                color = MutedSlateText
                            )
                        }
                    }

                    HorizontalDivider(thickness = 1.dp, color = SubtleBorder)

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = currentBill.shortTitle,
                            style = MaterialTheme.typography.titleLarge,
                            color = OffWhiteText
                        )
                        Text(
                            text = currentBill.summary,
                            style = MaterialTheme.typography.bodySmall,
                            color = MutedSlateText,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onVote(VoteChoice.YEA)
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = EmeraldContainer,
                                contentColor = EmeraldMatch
                            ),
                            border = BorderStroke(1.dp, EmeraldMatch.copy(alpha = 0.35f)),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("home_vote_yea")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = "Vote Yea",
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text("Yea", style = MaterialTheme.typography.labelLarge)
                        }

                        Button(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onVote(VoteChoice.NAY)
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CrimsonContainer,
                                contentColor = CrimsonMismatch
                            ),
                            border = BorderStroke(1.dp, CrimsonMismatch.copy(alpha = 0.35f)),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("home_vote_nay")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Vote Nay",
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text("Nay", style = MaterialTheme.typography.labelLarge)
                        }

                        OutlinedButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onVote(VoteChoice.SKIP)
                            },
                            border = BorderStroke(1.dp, SubtleBorder),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = ElevatedCardHigh,
                                contentColor = MutedSlateText
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("home_vote_skip")
                        ) {
                            Text("Skip", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeBillPreviewCard(
    bill: BillRecord,
    userVote: UserVote?,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = ElevatedCard,
        border = BorderStroke(1.dp, SubtleBorder),
        modifier = Modifier
            .width(244.dp)
            .clickable { onClick() }
            .testTag("home_bill_preview_${bill.id}")
    ) {
        Column(
            modifier = Modifier.padding(15.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = bill.billNumber,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = MonoFontFamily,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = SafetyOrange
                )
                if (userVote != null && userVote.choice != VoteChoice.SKIP) {
                    val isYea = userVote.choice == VoteChoice.YEA
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (isYea) EmeraldContainer else CrimsonContainer)
                            .padding(horizontal = 7.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = if (isYea) "YEA" else "NAY",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = MonoFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 10.sp
                            ),
                            color = if (isYea) EmeraldMatch else CrimsonMismatch
                        )
                    }
                } else {
                    Text(
                        text = bill.category.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = SubtleSlateText,
                        maxLines = 1
                    )
                }
            }

            Text(
                text = bill.shortTitle,
                style = MaterialTheme.typography.titleLarge.copy(fontSize = 17.sp, lineHeight = 22.sp),
                color = OffWhiteText,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = bill.summary,
                style = MaterialTheme.typography.bodySmall,
                color = MutedSlateText,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@SuppressLint("MissingPermission")
private fun resolveCoarseDeviceLocation(
    context: Context,
    onSuccess: (Double, Double) -> Unit,
    onFailure: (String) -> Unit
) {
    val hasPerm = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.ACCESS_COARSE_LOCATION
    ) == PackageManager.PERMISSION_GRANTED
    if (!hasPerm) {
        onFailure("Location permission is required.")
        return
    }

    val manager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
    if (manager == null) {
        onFailure("Location service unavailable. Enter your ZIP code instead.")
        return
    }

    // Fast path: check freshest last-known coarse/network/passive location
    val providers = listOf(
        LocationManager.NETWORK_PROVIDER,
        LocationManager.GPS_PROVIDER,
        LocationManager.PASSIVE_PROVIDER
    )
    val bestLast: Location? = providers.mapNotNull { provider ->
        runCatching {
            if (manager.isProviderEnabled(provider)) manager.getLastKnownLocation(provider) else null
        }.getOrNull()
    }.maxByOrNull { it.time }

    if (bestLast != null) {
        onSuccess(bestLast.latitude, bestLast.longitude)
        return
    }

    // API 30+ single fresh location request
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        val activeProvider = providers.firstOrNull {
            runCatching { manager.isProviderEnabled(it) }.getOrDefault(false)
        }
        if (activeProvider != null) {
            runCatching {
                manager.getCurrentLocation(
                    activeProvider,
                    null,
                    ContextCompat.getMainExecutor(context)
                ) { loc ->
                    if (loc != null) {
                        onSuccess(loc.latitude, loc.longitude)
                    } else {
                        onFailure("Couldn't get GPS fix right now. Try entering a 5-digit ZIP code.")
                    }
                }
            }.onFailure {
                onFailure("Couldn't read device location. Try entering a 5-digit ZIP code.")
            }
            return
        }
    }

    onFailure("Turn on Location Services or enter your 5-digit ZIP code below.")
}

@Composable
private fun DelegationPreviewSection(
    location: ResolvedLocation,
    delegation: List<Representative>,
    maskPolitics: Boolean,
    votedCount: Int,
    hasRevealed: Boolean,
    onSelectDistrict: (Int) -> Unit,
    onSelectRep: (Representative) -> Unit,
    onLocateMe: () -> Unit,
    onEnterStreetAddress: () -> Unit,
    onStartBlindVote: () -> Unit,
    onGoToReceipts: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        AppleSectionHeader(
            title = "Federal delegation · ${location.districtTag}",
            trailing = {
                Text(
                    text = "Tap for local offices",
                    style = MaterialTheme.typography.labelSmall,
                    color = SubtleSlateText
                )
            }
        )

        val chipsToShow = if (location.needsDistrictConfirmation && location.candidateDistricts.size > 1) {
            location.candidateDistricts
        } else {
            location.availableDistricts
        }

        if (chipsToShow.size > 1) {
            if (location.needsDistrictConfirmation) {
                Text(
                    text = "Or tap your exact district to confirm:",
                    style = MaterialTheme.typography.labelSmall,
                    color = MutedSlateText
                )
            }
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(chipsToShow) { districtNum ->
                    val selected = districtNum == location.district && !location.needsDistrictConfirmation
                    Box(
                        modifier = Modifier
                            .testTag("district_chip_$districtNum")
                            .heightIn(min = 44.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(if (selected) SafetyOrange else ElevatedCard)
                            .border(
                                width = 1.dp,
                                color = if (selected) SafetyOrange else SubtleBorder,
                                shape = RoundedCornerShape(999.dp)
                            )
                            .clickable { onSelectDistrict(districtNum) }
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "${location.stateCode}-${districtNum.toString().padStart(2, '0')}",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = MonoFontFamily,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = if (selected) OffWhiteText else MutedSlateText
                        )
                    }
                }
            }
        }

        // Apple Inset Grouped List of Representatives
        AppleGroupedCard {
            delegation.forEachIndexed { idx, rep ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelectRep(rep) }
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                        .testTag("lookup_rep_row_${rep.bioguideId}"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    RepresentativeAvatar(
                        rep = rep,
                        size = 46.dp,
                        maskIdentityBorder = maskPolitics
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = rep.fullName,
                            style = MaterialTheme.typography.titleSmall,
                            color = OffWhiteText
                        )
                        Text(
                            text = rep.districtBadge,
                            style = MaterialTheme.typography.bodySmall,
                            color = MutedSlateText
                        )
                        val localOfficeSummary = if (rep.districtOffices.isNotEmpty()) {
                            "${rep.districtOffices.size} local ${if (rep.districtOffices.size == 1) "office" else "offices"} · ${rep.phone}"
                        } else {
                            "D.C. Office · ${rep.phone}"
                        }
                        Text(
                            text = localOfficeSummary,
                            style = MaterialTheme.typography.labelSmall,
                            color = SubtleSlateText
                        )
                    }
                    PartyBadge(party = rep.party, masked = maskPolitics)
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = "View offices and details for ${rep.fullName}",
                        tint = SubtleSlateText,
                        modifier = Modifier.size(18.dp)
                    )
                }
                if (idx < delegation.lastIndex) {
                    AppleInsetDivider(startIndent = 74.dp)
                }
            }
        }

        if (votedCount > 0) {
            Button(
                onClick = onGoToReceipts,
                colors = ButtonDefaults.buttonColors(
                    containerColor = ElevatedCard,
                    contentColor = OffWhiteText
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Text(
                    text = if (hasRevealed) "Open Receipts Dashboard" else "Reveal Receipts ($votedCount voted)",
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

@Composable
private fun LocalAndStateGovernmentSection(
    location: ResolvedLocation,
    stateLegislators: List<StateLegislator>,
    isLoadingStateLegislators: Boolean,
    maskPolitics: Boolean,
    onFeedback: (String) -> Unit
) {
    val context = LocalContext.current
    val jurisdiction = location.localJurisdiction
    val stateResources = remember(location.stateCode) {
        StateCivicDirectory.findForState(location.stateCode)
    }

    fun openOfficialPortal(url: String, label: String) {
        val safeUrl = SafeUrlValidator.sanitizePublicHttpsUrl(url)
        if (safeUrl == null) {
            onFeedback("$label link is unavailable.")
            return
        }
        runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(safeUrl)))
        }.onFailure {
            onFeedback("Could not open $label.")
        }
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.testTag("local_state_gov_section")
    ) {
        AppleSectionHeader(
            title = "Local & State Government · ${location.stateName}"
        )

        // Live Census Jurisdictions Card (City, County, State Senate, State House, School District)
        AppleGroupedCard {
            val rows = buildList {
                jurisdiction?.municipalityName?.takeIf { it.isNotBlank() }?.let {
                    add(Triple("City / Town", it, Icons.Rounded.LocationCity))
                }
                jurisdiction?.countyName?.takeIf { it.isNotBlank() }?.let {
                    add(Triple("County", it, Icons.Rounded.AccountBalance))
                }
                jurisdiction?.stateSenateDistrict?.takeIf { it.isNotBlank() }?.let {
                    add(Triple("State Senate District", it, Icons.Rounded.HowToVote))
                }
                jurisdiction?.stateHouseDistrict?.takeIf { it.isNotBlank() }?.let {
                    add(Triple("State House District", it, Icons.Rounded.HowToVote))
                }
                jurisdiction?.schoolDistrict?.takeIf { it.isNotBlank() }?.let {
                    add(Triple("School District", it, Icons.Rounded.School))
                }
            }

            if (rows.isNotEmpty()) {
                rows.forEachIndexed { idx, (label, value, icon) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 13.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = EmeraldMatch,
                            modifier = Modifier.size(18.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall,
                                color = SubtleSlateText
                            )
                            Text(
                                text = value,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                color = OffWhiteText
                            )
                        }
                    }
                    if (idx < rows.lastIndex || stateResources != null) {
                        AppleInsetDivider(startIndent = 46.dp)
                    }
                }
            } else {
                Text(
                    text = "Tap Locate Me or enter a 5-digit ZIP/address to resolve your exact town, county, state senate, state house, and school district boundaries via the U.S. Census Bureau.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MutedSlateText,
                    modifier = Modifier.padding(16.dp)
                )
                if (stateResources != null) {
                    AppleInsetDivider(startIndent = 16.dp)
                }
            }

            if (stateResources != null) {
                val portals = listOf(
                    "Find ${stateResources.legislatureName} Reps" to stateResources.legislatorFinderUrl,
                    "Contact ${stateResources.stateName} Governor's Office" to stateResources.governorUrl,
                    "${stateResources.stateName} Voter & Election Portal" to stateResources.electionPortalUrl
                )
                portals.forEachIndexed { idx, (label, url) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { openOfficialPortal(url, label) }
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                            .testTag("state_portal_$idx"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                            color = PartyDemocrat,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                            contentDescription = "Open $label",
                            tint = SubtleSlateText,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    if (idx < portals.lastIndex) {
                        AppleInsetDivider(startIndent = 16.dp)
                    }
                }
            }
        }

        // Live State Legislators (populated automatically when OPENSTATES_API_KEY is configured)
        if (isLoadingStateLegislators) {
            AppleGroupedCard {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = SafetyOrange
                    )
                    Text(
                        text = "Loading your State Senator & State Representative…",
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedSlateText
                    )
                }
            }
        } else if (stateLegislators.isNotEmpty()) {
            AppleSectionHeader(title = "Your State Legislators")
            AppleGroupedCard {
                stateLegislators.forEachIndexed { idx, leg ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                            .testTag("state_legislator_${leg.id}"),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(ElevatedCardHigh),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = leg.initials,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = OffWhiteText
                                )
                                if (!leg.photoUrl.isNullOrBlank()) {
                                    AsyncImage(
                                        model = leg.photoUrl,
                                        contentDescription = "Photo of ${leg.name}",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = leg.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = OffWhiteText
                                )
                                Text(
                                    text = "${leg.chamberLabel} · ${leg.districtLabel}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MutedSlateText
                                )
                            }
                            PartyBadge(party = leg.party, masked = maskPolitics)
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (!leg.phone.isNullOrBlank()) {
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(EmeraldContainer)
                                        .clickable {
                                            val dial = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${leg.phone}"))
                                            runCatching { context.startActivity(dial) }
                                                .onFailure { onFeedback("Phone: ${leg.phone}") }
                                        }
                                        .padding(horizontal = 10.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Call,
                                        contentDescription = "Call ${leg.name}",
                                        tint = EmeraldMatch,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "Call",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = EmeraldMatch
                                    )
                                }
                            }

                            if (!leg.email.isNullOrBlank()) {
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(PartyDemocratContainer)
                                        .clickable {
                                            val mail = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:${leg.email}"))
                                            runCatching { context.startActivity(mail) }
                                                .onFailure { onFeedback("Email: ${leg.email}") }
                                        }
                                        .padding(horizontal = 10.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Email,
                                        contentDescription = "Email ${leg.name}",
                                        tint = PartyDemocrat,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "Email",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = PartyDemocrat
                                    )
                                }
                            }

                            if (!leg.websiteUrl.isNullOrBlank()) {
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(ElevatedCardHigh)
                                        .clickable { openOfficialPortal(leg.websiteUrl, leg.name) }
                                        .padding(horizontal = 10.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                        contentDescription = "Open bio for ${leg.name}",
                                        tint = OffWhiteText,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "Profile",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = OffWhiteText
                                    )
                                }
                            }
                        }
                    }
                    if (idx < stateLegislators.lastIndex) {
                        AppleInsetDivider(startIndent = 72.dp)
                    }
                }
            }
        }
    }
}
