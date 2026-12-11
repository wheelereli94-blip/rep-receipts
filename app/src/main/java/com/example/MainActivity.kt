package com.example

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.HowToVote
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.HowToVote
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color as ComposeColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.firebase.CommunityRepository
import com.example.data.firebase.attemptAutoSignIn
import com.example.data.firebase.authStateFlow
import com.example.data.firebase.onGoogleSignInClicked
import com.example.data.firebase.signOutFromGoogle
import com.example.ui.AppTab
import com.example.ui.CommunityHubViewModel
import com.example.ui.RepReceiptsUiState
import com.example.ui.RepReceiptsViewModel
import com.example.ui.components.HoldAccountableSheet
import com.example.ui.components.PrivacySafetySheet
import com.example.ui.components.RepresentativeDetailSheet
import com.example.ui.components.ShareCardModal
import com.example.ui.components.TopEditorialBar
import com.example.ui.screens.BlindVoteScreen
import com.example.ui.screens.CommunityAuthGate
import com.example.ui.screens.CommunityHubScreen
import com.example.ui.screens.FirstLaunchScreen
import com.example.ui.screens.LookupScreen
import com.example.ui.screens.ReceiptsDashboardScreen
import com.example.ui.theme.AppleTabBarBg
import com.example.ui.theme.ElevatedCard
import com.example.ui.theme.MutedSlateText
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.OffWhiteText
import com.example.ui.theme.RepReceiptsTheme
import com.example.ui.theme.SafetyOrange
import com.example.ui.theme.SubtleBorder
import com.google.firebase.Firebase
import com.google.firebase.auth.auth

class MainActivity : ComponentActivity() {
    private var pendingChallengeUri by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        extractChallengeDeepLink(intent)?.let { pendingChallengeUri = it }
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        setContent {
            RepReceiptsTheme {
                RepReceiptsApp(
                    incomingChallengeUri = pendingChallengeUri,
                    onConsumeChallengeUri = { pendingChallengeUri = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        extractChallengeDeepLink(intent)?.let { pendingChallengeUri = it }
    }

    private fun extractChallengeDeepLink(intent: Intent?): String? {
        val data = intent?.data ?: return null
        if (data.scheme.equals("repreceipts", ignoreCase = true) &&
            data.host.equals("challenge", ignoreCase = true)
        ) {
            return data.toString()
        }
        return null
    }
}

@Composable
fun RepReceiptsApp(
    viewModel: RepReceiptsViewModel = viewModel(),
    incomingChallengeUri: String? = null,
    onConsumeChallengeUri: () -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    // Observe Firebase Auth state reactively; District/Vote/Receipts stay 100% zero-login
    val currentUser by remember { Firebase.auth.authStateFlow() }
        .collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)

    var isSigningIn by remember { mutableStateOf(false) }
    var authError by remember { mutableStateOf<String?>(null) }

    // Apply incoming friend challenge deep link (bill IDs only, never user votes)
    LaunchedEffect(incomingChallengeUri) {
        if (!incomingChallengeUri.isNullOrBlank()) {
            viewModel.applyChallengeInput(incomingChallengeUri)
            onConsumeChallengeUri()
        }
    }

    // Silent auto sign-in for returning Community Action Hub users
    LaunchedEffect(Unit) {
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = { authError = null },
            onUnauthenticated = { /* Stay seamlessly in zero-login mode */ },
            scope = scope
        )
    }

    LaunchedEffect(uiState.statusMessage) {
        val message = uiState.statusMessage
        if (message != null) {
            snackbarHostState.showSnackbar(message)
            viewModel.consumeStatusMessage()
        }
    }

    // Wait briefly for local session restore so returning users never see onboarding flash
    if (!uiState.isSessionLoaded) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(ObsidianBg)
        )
        return
    }

    // First-launch single-screen onboarding straight to ZIP entry
    if (!uiState.hasCompletedOnboarding) {
        Scaffold(
            containerColor = ObsidianBg,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = {
                SnackbarHost(hostState = snackbarHostState) { data ->
                    Snackbar(
                        snackbarData = data,
                        containerColor = ElevatedCard,
                        contentColor = OffWhiteText,
                        actionColor = SafetyOrange,
                        shape = RoundedCornerShape(14.dp)
                    )
                }
            }
        ) { innerPadding ->
            FirstLaunchScreen(
                uiState = uiState,
                onLookupInputChange = viewModel::onLookupInputChange,
                onSubmitZip = { viewModel.submitLookup(navigateToBallotOnConfirm = true) },
                onLocateCoordinates = { lat, lng ->
                    viewModel.lookupByCoordinates(lat, lng, navigateToBallotOnConfirm = true)
                },
                onSkipToBallot = viewModel::skipOnboardingToBallot,
                onApplyChallengeCode = { raw -> viewModel.applyChallengeInput(raw) },
                onFeedback = viewModel::showStatusMessage,
                modifier = Modifier.padding(innerPadding)
            )
        }
        return
    }

    // Native BackHandler for secondary tabs
    BackHandler(enabled = uiState.activeTab != AppTab.LOOKUP) {
        when (uiState.activeTab) {
            AppTab.COMMUNITY -> viewModel.selectTab(AppTab.LOOKUP)
            AppTab.RECEIPTS -> viewModel.selectTab(AppTab.BLIND_VOTE)
            AppTab.BLIND_VOTE -> viewModel.selectTab(AppTab.LOOKUP)
            AppTab.LOOKUP -> Unit
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
    ) {
        val useNavRail = maxWidth >= 840.dp

        Scaffold(
            containerColor = ObsidianBg,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                TopEditorialBar(
                    dataSourceMode = uiState.dataSourceMode,
                    isSyncing = uiState.isSyncingCivicData,
                    districtTag = uiState.resolvedLocation?.districtTag,
                    onRefreshClick = {
                        viewModel.loadLiveCivicData(forceRefresh = true)
                        viewModel.showStatusMessage("Refreshing live Congressional roster & local offices…")
                    },
                    onSafetyClick = viewModel::openPrivacySafetySheet
                )
            },
            bottomBar = {
                if (!useNavRail) {
                    RepReceiptsBottomBar(
                        uiState = uiState,
                        onSelectTab = viewModel::selectTab
                    )
                }
            },
            snackbarHost = {
                SnackbarHost(hostState = snackbarHostState) { data ->
                    Snackbar(
                        snackbarData = data,
                        containerColor = ElevatedCard,
                        contentColor = OffWhiteText,
                        actionColor = SafetyOrange,
                        shape = RoundedCornerShape(14.dp)
                    )
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavRail) {
                    RepReceiptsNavRail(
                        uiState = uiState,
                        onSelectTab = viewModel::selectTab
                    )
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    when (uiState.activeTab) {
                        AppTab.LOOKUP -> LookupScreen(
                            uiState = uiState,
                            onLookupInputChange = viewModel::onLookupInputChange,
                            onSubmitLookup = { viewModel.submitLookup(navigateToBallotOnConfirm = false) },
                            onLocateCoordinates = { lat, lng ->
                                viewModel.lookupByCoordinates(lat, lng, navigateToBallotOnConfirm = false)
                            },
                            onSelectState = viewModel::selectStateFallback,
                            onSelectDistrict = viewModel::selectDistrict,
                            onSelectRep = viewModel::openRepDetail,
                            onQuickVoteBill = { billId, choice ->
                                viewModel.castVote(billId, choice, autoAdvance = false)
                            },
                            onOpenBillInBlindVote = viewModel::openBillInBlindVote,
                            onStartBlindVote = viewModel::startBlindVoteFlow,
                            onGoToReceipts = { viewModel.selectTab(AppTab.RECEIPTS) },
                            onRetrySync = {
                                viewModel.loadLiveCivicData(forceRefresh = true)
                                viewModel.showStatusMessage("Retrying live Congress data sync…")
                            },
                            onApplyChallengeCode = { raw -> viewModel.applyChallengeInput(raw) },
                            onFeedback = viewModel::showStatusMessage
                        )

                        AppTab.BLIND_VOTE -> BlindVoteScreen(
                            uiState = uiState,
                            onCastVote = viewModel::castVote,
                            onToggleHighPriority = viewModel::toggleHighPriority,
                            onNavigateCard = viewModel::navigateCard,
                            onToggleBlindMode = viewModel::toggleBlindMode,
                            onSetViewMode = viewModel::setVoteViewMode,
                            onRevealReceipts = viewModel::revealReceiptsNow,
                            onApplyChallengeCode = { raw -> viewModel.applyChallengeInput(raw) },
                            onExitChallenge = viewModel::exitChallenge
                        )

                        AppTab.RECEIPTS -> ReceiptsDashboardScreen(
                            uiState = uiState,
                            onSetAuditFilter = viewModel::setAuditFilter,
                            onSelectDistrict = viewModel::selectDistrict,
                            onLookupInputChange = viewModel::onLookupInputChange,
                            onSubmitLookup = { viewModel.submitLookup(navigateToBallotOnConfirm = false) },
                            onGenerateShareCard = viewModel::openShareCardModal,
                            onChallengeFriend = { launchChallengeFriendShare(context, viewModel) },
                            onConfirmDistrict = { viewModel.selectTab(AppTab.LOOKUP) },
                            onHoldAccountable = viewModel::openHoldAccountable,
                            onInspectRep = viewModel::openRepDetail,
                            onEditVotes = { viewModel.selectTab(AppTab.BLIND_VOTE) },
                            onResetVotes = viewModel::resetVotes
                        )

                        AppTab.COMMUNITY -> {
                            val signedInUser = currentUser
                            if (signedInUser == null) {
                                CommunityAuthGate(
                                    isSigningIn = isSigningIn,
                                    authError = authError,
                                    onContinueWithGoogle = {
                                        isSigningIn = true
                                        authError = null
                                        onGoogleSignInClicked(
                                            context = context,
                                            credentialManager = credentialManager,
                                            onAuthSuccess = {
                                                isSigningIn = false
                                                authError = null
                                                viewModel.showStatusMessage("Welcome to the Action Hub.")
                                            },
                                            onAuthError = { message ->
                                                isSigningIn = false
                                                authError = message
                                            },
                                            scope = scope,
                                            onAuthCancelled = {
                                                isSigningIn = false
                                            }
                                        )
                                    }
                                )
                            } else {
                                // Scope ViewModel & Firestore snapshot listeners strictly to active UID
                                key(signedInUser.uid) {
                                    val communityViewModel: CommunityHubViewModel = viewModel(
                                        key = signedInUser.uid,
                                        factory = viewModelFactory {
                                            initializer {
                                                CommunityHubViewModel(
                                                    repository = CommunityRepository(context.applicationContext),
                                                    currentUserId = signedInUser.uid
                                                )
                                            }
                                        }
                                    )
                                    CommunityHubScreen(
                                        viewModel = communityViewModel,
                                        currentUser = signedInUser,
                                        resolvedLocation = uiState.resolvedLocation,
                                        bills = uiState.bills,
                                        onSignOut = {
                                            signOutFromGoogle(
                                                credentialManager = credentialManager,
                                                scope = scope,
                                                onSignOutComplete = {
                                                    viewModel.showStatusMessage("Signed out of Action Hub.")
                                                }
                                            )
                                        },
                                        onFeedback = viewModel::showStatusMessage
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        val shareBitmap = uiState.shareCardBitmap
        val location = uiState.resolvedLocation
        if (uiState.showShareCardModal && shareBitmap != null && location != null) {
            ShareCardModal(
                bitmap = shareBitmap,
                location = location,
                results = uiState.alignmentResults,
                spotlight = uiState.spotlightMismatch,
                votedCount = uiState.substantiveVoteCount,
                onChallengeFriend = {
                    viewModel.dismissShareCardModal()
                    launchChallengeFriendShare(context, viewModel)
                },
                onDismiss = viewModel::dismissShareCardModal,
                onFeedback = viewModel::showStatusMessage
            )
        }

        val accountabilityTarget = uiState.activeAccountabilityRep
        if (accountabilityTarget != null && location != null) {
            HoldAccountableSheet(
                result = accountabilityTarget,
                location = location,
                onDismiss = viewModel::dismissHoldAccountable,
                onFeedback = viewModel::showStatusMessage
            )
        }

        val inspectedRep = uiState.inspectedRep
        if (inspectedRep != null) {
            RepresentativeDetailSheet(
                rep = inspectedRep,
                maskPolitics = uiState.shouldMaskPolitics,
                onDismiss = viewModel::dismissRepDetail,
                onFeedback = viewModel::showStatusMessage
            )
        }

        if (uiState.showPrivacySafetySheet) {
            PrivacySafetySheet(
                votedCount = uiState.substantiveVoteCount,
                analyticsEnabled = uiState.analyticsEnabled,
                onToggleAnalytics = viewModel::setAnalyticsEnabled,
                onExportAudit = viewModel::buildVotingAuditExportText,
                onResetVotes = viewModel::resetVotes,
                onDismiss = viewModel::dismissPrivacySafetySheet,
                onFeedback = viewModel::showStatusMessage
            )
        }
    }
}

@Composable
private fun RepReceiptsBottomBar(
    uiState: RepReceiptsUiState,
    onSelectTab: (AppTab) -> Unit
) {
    Column {
        HorizontalDivider(thickness = 1.dp, color = SubtleBorder)
        NavigationBar(
            containerColor = AppleTabBarBg,
            tonalElevation = 0.dp,
            windowInsets = WindowInsets.navigationBars
        ) {
            val navColors = NavigationBarItemDefaults.colors(
                selectedIconColor = SafetyOrange,
                selectedTextColor = OffWhiteText,
                indicatorColor = com.example.ui.theme.SafetyOrangeContainer,
                unselectedIconColor = MutedSlateText,
                unselectedTextColor = MutedSlateText
            )

            NavigationBarItem(
                selected = uiState.activeTab == AppTab.LOOKUP,
                onClick = { onSelectTab(AppTab.LOOKUP) },
                icon = {
                    Icon(
                        imageVector = if (uiState.activeTab == AppTab.LOOKUP) Icons.Rounded.LocationOn else Icons.Outlined.LocationOn,
                        contentDescription = stringResource(R.string.nav_lookup)
                    )
                },
                label = { Text(stringResource(R.string.nav_lookup), style = MaterialTheme.typography.labelSmall) },
                colors = navColors,
                modifier = Modifier.testTag("nav_lookup")
            )

            NavigationBarItem(
                selected = uiState.activeTab == AppTab.BLIND_VOTE,
                onClick = { onSelectTab(AppTab.BLIND_VOTE) },
                icon = {
                    BadgedBox(
                        badge = {
                            if (uiState.substantiveVoteCount > 0) {
                                Badge(
                                    containerColor = SafetyOrange,
                                    contentColor = OffWhiteText
                                ) {
                                    Text(uiState.substantiveVoteCount.toString())
                                }
                            }
                        }
                    ) {
                        Icon(
                            imageVector = if (uiState.activeTab == AppTab.BLIND_VOTE) Icons.Rounded.HowToVote else Icons.Outlined.HowToVote,
                            contentDescription = stringResource(R.string.nav_vote)
                        )
                    }
                },
                label = { Text(stringResource(R.string.nav_vote), style = MaterialTheme.typography.labelSmall) },
                colors = navColors,
                modifier = Modifier.testTag("nav_vote")
            )

            NavigationBarItem(
                selected = uiState.activeTab == AppTab.RECEIPTS,
                onClick = { onSelectTab(AppTab.RECEIPTS) },
                icon = {
                    Icon(
                        imageVector = if (uiState.activeTab == AppTab.RECEIPTS) Icons.Rounded.Assessment else Icons.Outlined.Assessment,
                        contentDescription = stringResource(R.string.nav_receipts)
                    )
                },
                label = { Text(stringResource(R.string.nav_receipts), style = MaterialTheme.typography.labelSmall) },
                colors = navColors,
                modifier = Modifier.testTag("nav_receipts")
            )

            NavigationBarItem(
                selected = uiState.activeTab == AppTab.COMMUNITY,
                onClick = { onSelectTab(AppTab.COMMUNITY) },
                icon = {
                    Icon(
                        imageVector = if (uiState.activeTab == AppTab.COMMUNITY) Icons.Rounded.Groups else Icons.Outlined.Groups,
                        contentDescription = stringResource(R.string.nav_community)
                    )
                },
                label = { Text(stringResource(R.string.nav_community), style = MaterialTheme.typography.labelSmall) },
                colors = navColors,
                modifier = Modifier.testTag("nav_community")
            )
        }
    }
}

@Composable
private fun RepReceiptsNavRail(
    uiState: RepReceiptsUiState,
    onSelectTab: (AppTab) -> Unit
) {
    NavigationRail(
        containerColor = AppleTabBarBg,
        modifier = Modifier.fillMaxHeight()
    ) {
        val railColors = NavigationRailItemDefaults.colors(
            selectedIconColor = SafetyOrange,
            selectedTextColor = SafetyOrange,
            indicatorColor = ComposeColor.Transparent,
            unselectedIconColor = MutedSlateText,
            unselectedTextColor = MutedSlateText
        )

        NavigationRailItem(
            selected = uiState.activeTab == AppTab.LOOKUP,
            onClick = { onSelectTab(AppTab.LOOKUP) },
            icon = {
                Icon(
                    imageVector = if (uiState.activeTab == AppTab.LOOKUP) Icons.Rounded.LocationOn else Icons.Outlined.LocationOn,
                    contentDescription = stringResource(R.string.nav_lookup)
                )
            },
            label = { Text(stringResource(R.string.nav_lookup)) },
            colors = railColors
        )

        NavigationRailItem(
            selected = uiState.activeTab == AppTab.BLIND_VOTE,
            onClick = { onSelectTab(AppTab.BLIND_VOTE) },
            icon = {
                Icon(
                    imageVector = if (uiState.activeTab == AppTab.BLIND_VOTE) Icons.Rounded.HowToVote else Icons.Outlined.HowToVote,
                    contentDescription = stringResource(R.string.nav_vote)
                )
            },
            label = { Text(stringResource(R.string.nav_vote)) },
            colors = railColors
        )

        NavigationRailItem(
            selected = uiState.activeTab == AppTab.RECEIPTS,
            onClick = { onSelectTab(AppTab.RECEIPTS) },
            icon = {
                Icon(
                    imageVector = if (uiState.activeTab == AppTab.RECEIPTS) Icons.Rounded.Assessment else Icons.Outlined.Assessment,
                    contentDescription = stringResource(R.string.nav_receipts)
                )
            },
            label = { Text(stringResource(R.string.nav_receipts)) },
            colors = railColors
        )

        NavigationRailItem(
            selected = uiState.activeTab == AppTab.COMMUNITY,
            onClick = { onSelectTab(AppTab.COMMUNITY) },
            icon = {
                Icon(
                    imageVector = if (uiState.activeTab == AppTab.COMMUNITY) Icons.Rounded.Groups else Icons.Outlined.Groups,
                    contentDescription = stringResource(R.string.nav_community)
                )
            },
            label = { Text(stringResource(R.string.nav_community)) },
            colors = railColors
        )
    }
}

private fun launchChallengeFriendShare(
    context: Context,
    viewModel: RepReceiptsViewModel
) {
    val payload = viewModel.buildChallengeSharePayload()
    val shareIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, "Take the same blind ballot on RepReceipts")
        putExtra(Intent.EXTRA_TEXT, payload)
    }
    runCatching {
        context.startActivity(Intent.createChooser(shareIntent, "Challenge a Friend"))
    }.onFailure {
        viewModel.showStatusMessage("Could not open share sheet on this device.")
    }
}
