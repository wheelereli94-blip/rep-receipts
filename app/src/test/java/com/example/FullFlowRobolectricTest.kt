package com.example

import android.content.Context
import android.content.Intent
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.core.content.res.ResourcesCompat
import androidx.test.core.app.ApplicationProvider
import com.example.data.AlignmentCalculator
import com.example.data.FallbackBillsDataset
import com.example.data.FallbackLegislatorsDataset
import com.example.data.UsStatesCatalog
import com.example.data.ZipDistrictResolver
import com.example.data.model.ResolvedLocation
import com.example.data.model.UserVote
import com.example.data.model.VoteChoice
import com.example.ui.AppTab
import com.example.ui.MIN_VOTES_FOR_REVEAL
import com.example.ui.RepReceiptsUiState
import com.example.ui.components.ShareCardModal
import com.example.ui.screens.BlindVoteScreen
import com.example.ui.screens.FirstLaunchScreen
import com.example.ui.screens.LookupScreen
import com.example.ui.screens.ReceiptsDashboardScreen
import com.example.ui.theme.RepReceiptsTheme
import com.example.util.ChallengeCodeCodec
import com.example.util.ScorecardGenerator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class FullFlowRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `editorial fonts load and square 1080x1080 scorecard and share intent build cleanly`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertNotNull("Newsreader font must be bundled", ResourcesCompat.getFont(context, R.font.newsreader))
        assertNotNull("Plus Jakarta Sans font must be bundled", ResourcesCompat.getFont(context, R.font.plus_jakarta_sans))
        assertNotNull("JetBrains Mono font must be bundled", ResourcesCompat.getFont(context, R.font.jetbrains_mono))

        val location = ResolvedLocation(
            stateCode = "ME",
            stateName = "Maine",
            district = 1,
            availableDistricts = listOf(1, 2),
            lookupLabel = "Sanford, Maine"
        )
        val delegation = listOfNotNull(
            FallbackLegislatorsDataset.senators.firstOrNull { it.stateCode == "ME" },
            FallbackLegislatorsDataset.houseRepresentatives.firstOrNull { it.stateCode == "ME" && it.district == 1 }
        )
        val bills = FallbackBillsDataset.bills.take(5)
        val votes = bills.associate { it.id to UserVote(it.id, VoteChoice.YEA, false) }
        val results = AlignmentCalculator.calculateAll(delegation, bills, votes)
        val spotlight = AlignmentCalculator.findBiggestOverallMismatch(results)

        val bitmap = ScorecardGenerator.render1080x1080Bitmap(
            context = context,
            location = location,
            results = results,
            spotlight = spotlight,
            votedCount = 5
        )
        assertEquals(1080, bitmap.width)
        assertEquals(1080, bitmap.height)

        val summaryText = ScorecardGenerator.buildTextSummary(
            location = location,
            results = results,
            spotlight = spotlight,
            votedCount = 5
        )
        val shareIntent = ScorecardGenerator.createSharePngIntent(
            context = context,
            bitmap = bitmap,
            districtTag = location.districtTag,
            summaryText = summaryText
        )
        assertEquals(Intent.ACTION_SEND, shareIntent.action)
        assertEquals("image/png", shareIntent.type)
        val extraText = shareIntent.getStringExtra(Intent.EXTRA_TEXT).orEmpty()
        assertTrue(extraText.contains("My reps matched my blind ballot"))
        assertTrue(extraText.contains("Vote blind. Check the receipts."))
        assertTrue(!extraText.contains("(D)") && !extraText.contains("(R)") && !extraText.contains("(I)"))
    }

    @Test
    fun `full flow from first launch 04073 lookup through 3 and 5 blind votes reveal receipts and share modal`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val stateHolder = androidx.compose.runtime.mutableStateOf(
            RepReceiptsUiState(
                isSessionLoaded = true,
                hasCompletedOnboarding = false,
                isSyncingCivicData = false,
                bills = FallbackBillsDataset.bills
            )
        )

        fun resolveZip04073() {
            val zip = stateHolder.value.lookupInput.trim()
            val stateMeta = UsStatesCatalog.findByZip(zip)!!
            val resolution = ZipDistrictResolver.resolveFallbackZip(stateMeta, zip)
            val loc = ResolvedLocation(
                stateCode = stateMeta.code,
                stateName = stateMeta.name,
                district = resolution.primaryDistrict,
                availableDistricts = (1..stateMeta.districtCount).toList(),
                lookupLabel = resolution.cityHint?.let { "$it, ${stateMeta.name}" } ?: stateMeta.name,
                isMultiDistrictZip = resolution.isMultiDistrictZip,
                needsDistrictConfirmation = resolution.needsConfirmation,
                candidateDistricts = resolution.candidateDistricts
            )
            val senators = FallbackLegislatorsDataset.senators.filter { it.stateCode == loc.stateCode }
            val rep = FallbackLegislatorsDataset.houseRepresentatives.firstOrNull {
                it.stateCode == loc.stateCode && it.district == loc.district
            }
            val delegation = senators + listOfNotNull(rep)
            stateHolder.value = stateHolder.value.copy(
                hasCompletedOnboarding = true,
                activeTab = AppTab.BLIND_VOTE,
                resolvedLocation = loc,
                delegation = delegation
            )
        }

        fun castBlindVote(billId: String, choice: VoteChoice) {
            val curr = stateHolder.value
            val updatedVotes = curr.votes + (billId to UserVote(billId, choice, false))
            val nextIdx = (curr.currentCardIndex + 1).coerceAtMost(curr.activeBallotBills.lastIndex)
            val results = AlignmentCalculator.calculateAll(curr.delegation, curr.bills, updatedVotes)
            stateHolder.value = curr.copy(
                votes = updatedVotes,
                currentCardIndex = nextIdx,
                alignmentResults = results,
                spotlightMismatch = AlignmentCalculator.findBiggestOverallMismatch(results)
            )
        }

        var challengeSharedCount = 0

        composeRule.setContent {
            RepReceiptsTheme {
                val state = stateHolder.value
                when {
                    !state.hasCompletedOnboarding -> FirstLaunchScreen(
                        uiState = state,
                        onLookupInputChange = { stateHolder.value = stateHolder.value.copy(lookupInput = it) },
                        onSubmitZip = { resolveZip04073() },
                        onLocateCoordinates = { _, _ -> },
                        onSkipToBallot = { stateHolder.value = stateHolder.value.copy(hasCompletedOnboarding = true, activeTab = AppTab.BLIND_VOTE) },
                        onApplyChallengeCode = {},
                        onFeedback = {}
                    )
                    state.activeTab == AppTab.BLIND_VOTE -> BlindVoteScreen(
                        uiState = state,
                        onCastVote = { id, choice, _ -> castBlindVote(id, choice) },
                        onToggleHighPriority = {},
                        onNavigateCard = { delta ->
                            stateHolder.value = stateHolder.value.copy(
                                currentCardIndex = (stateHolder.value.currentCardIndex + delta).coerceIn(0, state.activeBallotBills.lastIndex)
                            )
                        },
                        onToggleBlindMode = {},
                        onSetViewMode = {},
                        onRevealReceipts = {
                            stateHolder.value = stateHolder.value.copy(
                                hasRevealedReceipts = true,
                                activeTab = AppTab.RECEIPTS
                            )
                        },
                        onApplyChallengeCode = {},
                        onExitChallenge = {}
                    )
                    state.activeTab == AppTab.RECEIPTS -> ReceiptsDashboardScreen(
                        uiState = state,
                        onSetAuditFilter = {},
                        onSelectDistrict = {},
                        onLookupInputChange = {},
                        onSubmitLookup = {},
                        onGenerateShareCard = {
                            val bmp = ScorecardGenerator.render1080x1080Bitmap(
                                context = context,
                                location = state.resolvedLocation!!,
                                results = state.alignmentResults,
                                spotlight = state.spotlightMismatch,
                                votedCount = state.substantiveVoteCount
                            )
                            stateHolder.value = stateHolder.value.copy(
                                shareCardBitmap = bmp,
                                showShareCardModal = true
                            )
                        },
                        onChallengeFriend = { challengeSharedCount++ },
                        onConfirmDistrict = {},
                        onHoldAccountable = {},
                        onInspectRep = {},
                        onEditVotes = {},
                        onResetVotes = {}
                    )
                }

                if (state.showShareCardModal && state.shareCardBitmap != null && state.resolvedLocation != null) {
                    ShareCardModal(
                        bitmap = state.shareCardBitmap,
                        location = state.resolvedLocation,
                        results = state.alignmentResults,
                        spotlight = state.spotlightMismatch,
                        votedCount = state.substantiveVoteCount,
                        onChallengeFriend = { challengeSharedCount++ },
                        onDismiss = { stateHolder.value = stateHolder.value.copy(showShareCardModal = false) },
                        onFeedback = {}
                    )
                }
            }
        }

        // Step 1: FirstLaunchScreen -> enter ZIP 04073 (Sanford, ME -> ME-01)
        composeRule.onNodeWithTag("onboarding_zip_input").performTextInput("04073")
        composeRule.onNodeWithTag("onboarding_submit_button").performClick()
        composeRule.waitForIdle()

        assertEquals("ME-01", stateHolder.value.resolvedLocation?.districtTag)
        assertEquals(AppTab.BLIND_VOTE, stateHolder.value.activeTab)

        // Step 2: Pinned vote dock is visible immediately without scrolling
        composeRule.onNodeWithTag("pinned_vote_dock").assertIsDisplayed()
        composeRule.onNodeWithTag("vote_yea_button").assertIsDisplayed()
        composeRule.onNodeWithTag("vote_nay_button").assertIsDisplayed()
        composeRule.onNodeWithTag("vote_skip_button").assertIsDisplayed()

        // Step 3: Cast 3 blind votes -> Reveal Receipts unlocks at 3 votes
        composeRule.onNodeWithTag("vote_yea_button").performClick()
        composeRule.onNodeWithTag("vote_nay_button").performClick()
        composeRule.onNodeWithTag("vote_yea_button").performClick()
        composeRule.waitForIdle()

        assertEquals(MIN_VOTES_FOR_REVEAL, stateHolder.value.substantiveVoteCount)
        assertTrue(stateHolder.value.isReadyForReveal)
        composeRule.onNodeWithTag("reveal_receipts_button").assertIsDisplayed().assertIsEnabled()

        // Step 4: Cast 2 more votes (5 total) and tap Reveal Receipts
        composeRule.onNodeWithTag("vote_nay_button").performClick()
        composeRule.onNodeWithTag("vote_yea_button").performClick()
        composeRule.waitForIdle()
        assertEquals(5, stateHolder.value.substantiveVoteCount)

        composeRule.onNodeWithTag("reveal_receipts_button").performClick()
        composeRule.waitForIdle()

        // Step 5: Receipts screen shows ME-01 delegation, accuracy nudge, Challenge a Friend, Share Scorecard
        assertEquals(AppTab.RECEIPTS, stateHolder.value.activeTab)
        assertTrue(stateHolder.value.hasRevealedReceipts)
        composeRule.onNodeWithTag("accuracy_nudge_card").assertIsDisplayed()
        composeRule.onNodeWithTag("challenge_friend_button").performScrollTo().assertIsDisplayed().performClick()
        assertEquals(1, challengeSharedCount)

        // Step 6: Open ShareCardModal and verify primary Share button renders
        composeRule.onNodeWithTag("generate_share_card_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("share_png_button").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("modal_challenge_friend_button").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `split zip 04330 shows district confirmation card and challenge code loads matching bills`() {
        val maine = UsStatesCatalog.findByCode("ME")!!
        val splitRes = ZipDistrictResolver.resolveFallbackZip(maine, "04330")
        val splitLoc = ResolvedLocation(
            stateCode = "ME",
            stateName = "Maine",
            district = splitRes.primaryDistrict,
            availableDistricts = listOf(1, 2),
            lookupLabel = splitRes.cityHint?.let { "$it, ${maine.name}" } ?: "Maine",
            isMultiDistrictZip = splitRes.isMultiDistrictZip,
            needsDistrictConfirmation = splitRes.needsConfirmation,
            candidateDistricts = splitRes.candidateDistricts
        )
        val delegation = FallbackLegislatorsDataset.senators.filter { it.stateCode == "ME" } +
            FallbackLegislatorsDataset.houseRepresentatives.filter { it.stateCode == "ME" && it.district == 1 }

        val uiState = RepReceiptsUiState(
            isSessionLoaded = true,
            hasCompletedOnboarding = true,
            isSyncingCivicData = false,
            resolvedLocation = splitLoc,
            delegation = delegation
        )

        composeRule.setContent {
            RepReceiptsTheme {
                LookupScreen(
                    uiState = uiState,
                    onLookupInputChange = {},
                    onSubmitLookup = {},
                    onLocateCoordinates = { _, _ -> },
                    onSelectState = {},
                    onSelectDistrict = {},
                    onSelectRep = {},
                    onQuickVoteBill = { _, _ -> },
                    onOpenBillInBlindVote = {},
                    onStartBlindVote = {},
                    onGoToReceipts = {},
                    onRetrySync = {},
                    onApplyChallengeCode = {},
                    onFeedback = {}
                )
            }
        }

        // Verify friendly offline banner and split-ZIP confirmation prompt both render cleanly
        composeRule.onNodeWithTag("offline_status_banner").assertIsDisplayed()
        composeRule.onNodeWithTag("split_zip_confirmation_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("confirm_district_locate_button").assertIsDisplayed()
        composeRule.onNodeWithTag("confirm_district_address_button").assertIsDisplayed()

        // Verify challenge code deep link decodes cleanly for 5 bills
        val ids = ChallengeCodeCodec.decodeBillIds("repreceipts://challenge?bills=ABCDE")
        assertEquals(5, ids.size)
        assertEquals("hr_7521", ids.first())
    }

    @Test
    fun `suffixed senator name renders as Sen King and unconfirmed bill shows No recorded vote excluded from score`() {
        val location = ResolvedLocation(
            stateCode = "ME",
            stateName = "Maine",
            district = 1,
            availableDistricts = listOf(1, 2),
            lookupLabel = "Sanford, Maine"
        )
        val kingWithSuffix = FallbackLegislatorsDataset.senators
            .first { it.bioguideId == "K000383" }
            .copy(fullName = "Angus S. King, Jr.", lastName = null)
        val pingree = FallbackLegislatorsDataset.houseRepresentatives
            .first { it.bioguideId == "P000597" }

        val delegation = listOf(kingWithSuffix, pingree)
        val bills = FallbackBillsDataset.bills.take(3) // hr_7521, s_2073_kosa (Senate-only), s_4361_border (Senate-only)
        // User votes NAY on all 3 -> King voted YEA on all 3 (0% match), Pingree voted YEA on hr_7521 and has NO_RECORDED_VOTE on the two Senate bills
        val votes = mapOf(
            "hr_7521" to UserVote("hr_7521", VoteChoice.NAY, isHighPriority = true),
            "s_2073_kosa" to UserVote("s_2073_kosa", VoteChoice.NAY),
            "s_4361_border" to UserVote("s_4361_border", VoteChoice.NAY)
        )
        val results = AlignmentCalculator.calculateAll(delegation, bills, votes)
        val spotlight = AlignmentCalculator.findBiggestOverallMismatch(results)

        // Confirm Pingree's score only counted hr_7521 (2 weighted pts) and NOT the 2 Senate-only bills
        val pingreeResult = results.first { it.rep.bioguideId == "P000597" }
        assertEquals(0, pingreeResult.matchedCount)
        assertEquals(1, pingreeResult.mismatchedCount)
        assertEquals(2, pingreeResult.weightedTotalPoints)

        // Confirm Scorecard share summary says "Sen. King" and NEVER "Sen. Jr."
        val summary = ScorecardGenerator.buildTextSummary(
            location = location,
            results = results,
            spotlight = spotlight,
            votedCount = 3
        )
        assertTrue("Scorecard summary must reference Sen. King", summary.contains("Sen. King"))
        assertTrue("Scorecard summary must never contain Sen. Jr.", !summary.contains("Sen. Jr."))

        val uiState = RepReceiptsUiState(
            isSessionLoaded = true,
            hasCompletedOnboarding = true,
            hasRevealedReceipts = true,
            activeTab = AppTab.RECEIPTS,
            resolvedLocation = location,
            delegation = delegation,
            bills = bills,
            votes = votes,
            alignmentResults = results,
            spotlightMismatch = spotlight
        )

        composeRule.setContent {
            RepReceiptsTheme {
                ReceiptsDashboardScreen(
                    uiState = uiState,
                    onSetAuditFilter = {},
                    onSelectDistrict = {},
                    onLookupInputChange = {},
                    onSubmitLookup = {},
                    onGenerateShareCard = {},
                    onChallengeFriend = {},
                    onConfirmDistrict = {},
                    onHoldAccountable = {},
                    onInspectRep = {},
                    onEditVotes = {},
                    onResetVotes = {}
                )
            }
        }

        // Biggest Split card & Contact button must say "Sen. King", never "Sen. Jr."
        composeRule.onNodeWithTag("receipts_lazy_column")
            .performScrollToNode(androidx.compose.ui.test.hasText("Contact Sen. King"))
        composeRule.onNodeWithText("Contact Sen. King").assertIsDisplayed()
        composeRule.onNodeWithText("Sen. Jr.", substring = true).assertDoesNotExist()

        // Vote Record audit card must show "King" (never "Jr.") and "No recorded vote" for Pingree on Senate-only S. 2073
        composeRule.onNodeWithTag("receipts_lazy_column")
            .performScrollToNode(androidx.compose.ui.test.hasText("S. 2073"))
        composeRule.onNodeWithTag("audit_cell_s_2073_kosa_P000597", useUnmergedTree = true)
            .assertIsDisplayed()
        assertTrue(
            "Expected at least one 'No recorded vote' cell rendered for Senate-only bills",
            composeRule.onAllNodesWithText("No recorded vote", useUnmergedTree = true)
                .fetchSemanticsNodes().isNotEmpty()
        )
        assertTrue(
            "Expected 'King' surname label in Vote Record audit cells",
            composeRule.onAllNodesWithText("King", useUnmergedTree = true)
                .fetchSemanticsNodes().isNotEmpty()
        )
        composeRule.onNodeWithText("Jr.", useUnmergedTree = true).assertDoesNotExist()
    }
}

