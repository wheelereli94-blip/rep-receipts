package com.example

import com.example.data.AlignmentCalculator
import com.example.data.FallbackBillsDataset
import com.example.data.FallbackLegislatorsDataset
import com.example.data.UsStatesCatalog
import com.example.data.model.UserVote
import com.example.data.model.VoteChoice
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun `50-state catalog resolves major ZIP codes accurately`() {
        assertEquals("CA", UsStatesCatalog.findByZip("94107")?.code)
        assertEquals("NY", UsStatesCatalog.findByZip("10001")?.code)
        assertEquals("TX", UsStatesCatalog.findByZip("78701")?.code)
        assertEquals("WY", UsStatesCatalog.findByZip("82001")?.code)
        assertEquals(50, UsStatesCatalog.allStates.size)
    }

    @Test
    fun `alignment calculator applies 2x weight for high priority bills`() {
        val rep = FallbackLegislatorsDataset.senators.first { it.stateCode == "CA" }
        val bills = FallbackBillsDataset.bills.take(2)
        val pos0 = bills[0].resolveVoteFor(rep)
        val pos1 = bills[1].resolveVoteFor(rep)

        val matchingChoice0 = if (pos0.name == "YEA") VoteChoice.YEA else VoteChoice.NAY
        val mismatchChoice1 = if (pos1.name == "YEA") VoteChoice.NAY else VoteChoice.YEA

        val votes = mapOf(
            bills[0].id to UserVote(bills[0].id, matchingChoice0, isHighPriority = true), // 2 matched pts
            bills[1].id to UserVote(bills[1].id, mismatchChoice1, isHighPriority = false) // 1 mismatched pt
        )

        val result = AlignmentCalculator.calculateForRep(rep, bills, votes)
        assertEquals(67, result.alignmentPercent) // 2 / 3 = 66.67% -> 67%
        assertEquals(1, result.matchedCount)
        assertEquals(1, result.mismatchedCount)
        assertNotNull(result.biggestMismatch)
        assertEquals(bills[1].id, result.biggestMismatch?.bill?.id)
        assertTrue(FallbackBillsDataset.bills.size >= 10)
    }

    @Test
    fun `state vector shapes generate valid district polygons for all 50 states`() {
        UsStatesCatalog.allStates.forEach { state ->
            val outline = com.example.data.StateVectorShapes.getOutline(state.code)
            val regions = com.example.data.StateVectorShapes.buildDistrictRegions(state.code, state.districtCount)
            assertEquals(state.districtCount, regions.size)
            regions.forEach { region ->
                assertTrue("Region ${state.code}-${region.label} should have >=3 vertices", region.polygon.size >= 3)
            }
            val firstRegion = regions.first()
            val hit = com.example.data.StateVectorShapes.hitTestDistrict(firstRegion.seed, outline, regions)
            assertNotNull("Seed for ${state.code} should hit a district", hit)
        }
    }

    @Test
    fun `safe url validator blocks unsafe schemes and private hosts while normalizing public domains`() {
        val validator = com.example.util.SafeUrlValidator
        assertEquals("https://example.org", validator.sanitizePublicHttpsUrl("example.org"))
        assertEquals("https://www.maine.gov/sos", validator.sanitizePublicHttpsUrl("https://www.maine.gov/sos"))
        org.junit.Assert.assertNull(validator.sanitizePublicHttpsUrl("javascript:alert(1)"))
        org.junit.Assert.assertNull(validator.sanitizePublicHttpsUrl("http://insecure.example.com"))
        org.junit.Assert.assertNull(validator.sanitizePublicHttpsUrl("https://localhost/admin"))
        org.junit.Assert.assertNull(validator.sanitizePublicHttpsUrl("https://192.168.1.1/router"))
        org.junit.Assert.assertNull(validator.sanitizePublicHttpsUrl("file:///etc/passwd"))
        org.junit.Assert.assertNull(validator.sanitizePublicHttpsUrl("intent://scan/#Intent;end"))
    }

    @Test
    fun `state civic directory covers all 50 states with valid https portals`() {
        UsStatesCatalog.allStates.forEach { state ->
            val res = com.example.data.StateCivicDirectory.findForState(state.code)
            assertNotNull("Missing state civic resources for ${state.code}", res)
            assertNotNull(com.example.util.SafeUrlValidator.sanitizePublicHttpsUrl(res!!.legislatorFinderUrl))
            assertNotNull(com.example.util.SafeUrlValidator.sanitizePublicHttpsUrl(res.governorUrl))
            assertNotNull(com.example.util.SafeUrlValidator.sanitizePublicHttpsUrl(res.electionPortalUrl))
        }
    }

    @Test
    fun `zip 04073 Sanford Maine resolves to ME-01 and split zip 04330 asks for confirmation`() {
        val maine = UsStatesCatalog.findByZip("04073")
        assertNotNull(maine)
        assertEquals("ME", maine!!.code)

        val sanford = com.example.data.ZipDistrictResolver.resolveFallbackZip(maine, "04073")
        assertEquals(1, sanford.primaryDistrict)
        org.junit.Assert.assertFalse("04073 should not require split confirmation", sanford.needsConfirmation)
        assertEquals("Sanford", sanford.cityHint)
        assertEquals(1, UsStatesCatalog.estimateDistrictForZip(maine, "04073"))

        // Verify ME-01 House rep is Chellie Pingree (and ME-02 is Jared Golden)
        val me1 = FallbackLegislatorsDataset.houseRepresentatives.firstOrNull { it.stateCode == "ME" && it.district == 1 }
        val me2 = FallbackLegislatorsDataset.houseRepresentatives.firstOrNull { it.stateCode == "ME" && it.district == 2 }
        assertNotNull(me1)
        assertNotNull(me2)
        assertTrue(me1!!.fullName.contains("Pingree"))
        assertTrue(me2!!.fullName.contains("Golden"))

        // Split ZIP 04330 (Augusta / Kennebec area) must ask user to confirm instead of guessing
        val augusta = com.example.data.ZipDistrictResolver.resolveFallbackZip(maine, "04330")
        assertTrue("04330 spans ME-01 and ME-02 and should require confirmation", augusta.needsConfirmation)
        assertEquals(listOf(1, 2), augusta.candidateDistricts)

        // At-large state never needs district confirmation
        val wy = UsStatesCatalog.findByCode("WY")!!
        val cheyenne = com.example.data.ZipDistrictResolver.resolveFallbackZip(wy, "82001")
        assertEquals(0, cheyenne.primaryDistrict)
        org.junit.Assert.assertFalse(cheyenne.needsConfirmation)
    }

    @Test
    fun `most recent widely covered bills come first with zero party labels in blind text`() {
        val bills = FallbackBillsDataset.bills
        assertEquals("hr_7521", bills[0].id)
        assertEquals("s_2073_kosa", bills[1].id)
        assertEquals("s_4361_border", bills[2].id)
        assertEquals("hr_3935_faa", bills[3].id)
        assertEquals("hr_7888", bills[4].id)

        val forbiddenTokens = listOf("democrat", "republican", "gop", "liberal", "conservative", "far-left", "far-right")
        bills.forEach { bill ->
            val blindSurface = "${bill.shortTitle} ${bill.summary} ${bill.argumentFor} ${bill.argumentAgainst}".lowercase()
            forbiddenTokens.forEach { token ->
                org.junit.Assert.assertFalse(
                    "Blind bill ${bill.id} should not contain partisan label '$token'",
                    blindSurface.contains(token)
                )
            }
        }
    }

    @Test
    fun `challenge code codec encodes bill IDs only and round-trips codes and deep links`() {
        val sampleBills = listOf("hr_7521", "s_2073_kosa", "s_4361_border", "hr_3935_faa", "hr_7888")
        val code = com.example.util.ChallengeCodeCodec.encodeCode(sampleBills)
        assertEquals("RR-ABCDE", code)

        val deepLink = com.example.util.ChallengeCodeCodec.buildDeepLink(sampleBills)
        assertEquals("repreceipts://challenge?bills=ABCDE", deepLink)

        assertEquals(sampleBills, com.example.util.ChallengeCodeCodec.decodeBillIds(code))
        assertEquals(sampleBills, com.example.util.ChallengeCodeCodec.decodeBillIds(deepLink))

        val shareText = com.example.util.ChallengeCodeCodec.buildChallengeShareText(sampleBills)
        assertEquals(sampleBills, com.example.util.ChallengeCodeCodec.decodeBillIds(shareText))
        assertTrue(shareText.contains("RR-ABCDE"))
        assertTrue(shareText.contains("Vote blind. Check the receipts."))
        org.junit.Assert.assertFalse(shareText.contains("YEA", ignoreCase = false))
        org.junit.Assert.assertFalse(shareText.contains("NAY", ignoreCase = false))
    }

    @Test
    fun `scorecard share summary has prefilled prompt tagline and zero party labels`() {
        val me1Location = com.example.data.model.ResolvedLocation(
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

        val summary = com.example.util.ScorecardGenerator.buildTextSummary(
            location = me1Location,
            results = results,
            spotlight = spotlight,
            votedCount = 5
        )

        assertTrue(summary.contains("My reps matched my blind ballot "))
        assertTrue(summary.contains("What's yours?"))
        assertTrue(summary.contains("Vote blind. Check the receipts."))
        assertTrue(summary.contains("github.com/wheelereli94-blip/rep-receipts"))
        org.junit.Assert.assertFalse("Share summary must never include party label (D)", summary.contains("(D)"))
        org.junit.Assert.assertFalse("Share summary must never include party label (R)", summary.contains("(R)"))
        org.junit.Assert.assertFalse("Share summary must never include party label (I)", summary.contains("(I)"))
    }

    @Test
    fun `member name formatter handles suffixes and compound surnames across full roster`() {
        val angusLive = com.example.data.model.Representative(
            bioguideId = "K000383",
            fullName = "Angus S. King, Jr.",
            chamber = com.example.data.model.Chamber.SENATE,
            party = com.example.data.model.Party.INDEPENDENT,
            stateCode = "ME",
            phone = "(202) 224-5344",
            contactUrl = "https://www.king.senate.gov/contact",
            officialUrl = "https://www.king.senate.gov"
        )
        assertEquals("King", angusLive.displayLastName)
        assertEquals("Sen. King", angusLive.shortTitleName)
        assertEquals("AK", angusLive.initials)

        val expectedLastNames = mapOf(
            "Angus S. King, Jr." to "King",
            "Donald S. Beyer, Jr." to "Beyer",
            "Randy K. Weber, Sr." to "Weber",
            "Emanuel Cleaver II" to "Cleaver",
            "Nicholas J. Begich III" to "Begich",
            "William R. Timmons IV" to "Timmons",
            "Robert Menendez, Jr." to "Menendez",
            "Chris Van Hollen" to "Van Hollen",
            "Catherine Cortez Masto" to "Cortez Masto",
            "Lisa Blunt Rochester" to "Blunt Rochester",
            "Monica De La Cruz" to "De La Cruz",
            "Shelley Moore Capito" to "Moore Capito",
            "Debbie Wasserman Schultz" to "Wasserman Schultz",
            "Robert C. \"Bobby\" Scott" to "Scott"
        )
        expectedLastNames.forEach { (fullName, expectedLast) ->
            assertEquals(
                "Wrong last name extracted for '$fullName'",
                expectedLast,
                com.example.data.model.MemberNameFormatter.extractLastName(fullName)
            )
        }

        val forbiddenSuffixes = setOf("jr", "sr", "ii", "iii", "iv", "v", "vi", "vii", "phd", "md", "esq")
        val fullRoster = FallbackLegislatorsDataset.senators + FallbackLegislatorsDataset.houseRepresentatives
        assertTrue(fullRoster.isNotEmpty())
        fullRoster.forEach { rep ->
            val normalizedLast = rep.displayLastName.lowercase().replace(".", "").replace(",", "").trim()
            assertTrue("Blank displayLastName for ${rep.fullName}", normalizedLast.isNotBlank())
            org.junit.Assert.assertFalse(
                "displayLastName for '${rep.fullName}' resolved to suffix '${rep.displayLastName}'",
                normalizedLast in forbiddenSuffixes
            )
            org.junit.Assert.assertFalse(
                "shortTitleName for '${rep.fullName}' broke on suffix: '${rep.shortTitleName}'",
                rep.shortTitleName.endsWith(" Jr.") || rep.shortTitleName.endsWith(" Sr.")
            )
        }
    }

    @Test
    fun `real recorded roll call votes load for all bills and never guess unconfirmed votes`() {
        val billsById = FallbackBillsDataset.bills.associateBy { it.id }
        assertEquals(12, billsById.size)
        billsById.values.forEach { bill ->
            assertTrue(
                "Bill ${bill.id} must have official recorded roll-call votes loaded",
                bill.recordedVotes.isNotEmpty()
            )
        }

        val collins = FallbackLegislatorsDataset.senators.first { it.bioguideId == "C001035" }
        val king = FallbackLegislatorsDataset.senators.first { it.bioguideId == "K000383" }
        val pingree = FallbackLegislatorsDataset.houseRepresentatives.first { it.bioguideId == "P000597" }
        val golden = FallbackLegislatorsDataset.houseRepresentatives.first { it.bioguideId == "G000592" }

        // H.R. 7521 / H.R. 815 (both chambers voted)
        val hr7521 = billsById.getValue("hr_7521")
        assertEquals(com.example.data.model.RepVotePosition.YEA, hr7521.resolveVoteFor(collins))
        assertEquals(com.example.data.model.RepVotePosition.YEA, hr7521.resolveVoteFor(king))
        assertEquals(com.example.data.model.RepVotePosition.YEA, hr7521.resolveVoteFor(pingree))
        assertEquals(com.example.data.model.RepVotePosition.YEA, hr7521.resolveVoteFor(golden))

        // S. 2073 KOSA (Senate-only roll call -> House reps MUST be NO_RECORDED_VOTE)
        val kosa = billsById.getValue("s_2073_kosa")
        assertEquals(com.example.data.model.RepVotePosition.YEA, kosa.resolveVoteFor(collins))
        assertEquals(com.example.data.model.RepVotePosition.YEA, kosa.resolveVoteFor(king))
        assertEquals(com.example.data.model.RepVotePosition.NO_RECORDED_VOTE, kosa.resolveVoteFor(pingree))
        assertEquals(com.example.data.model.RepVotePosition.NO_RECORDED_VOTE, kosa.resolveVoteFor(golden))

        // S. 4361 Border Act (Senate-only -> Collins NAY, King YEA, House NO_RECORDED_VOTE)
        val border = billsById.getValue("s_4361_border")
        assertEquals(com.example.data.model.RepVotePosition.NAY, border.resolveVoteFor(collins))
        assertEquals(com.example.data.model.RepVotePosition.YEA, border.resolveVoteFor(king))
        assertEquals(com.example.data.model.RepVotePosition.NO_RECORDED_VOTE, border.resolveVoteFor(pingree))
        assertEquals(com.example.data.model.RepVotePosition.NO_RECORDED_VOTE, border.resolveVoteFor(golden))

        // H.R. 7888 FISA Section 702 (both chambers: Pingree NAY, Golden/Collins/King YEA)
        val fisa = billsById.getValue("hr_7888")
        assertEquals(com.example.data.model.RepVotePosition.YEA, fisa.resolveVoteFor(collins))
        assertEquals(com.example.data.model.RepVotePosition.YEA, fisa.resolveVoteFor(king))
        assertEquals(com.example.data.model.RepVotePosition.NAY, fisa.resolveVoteFor(pingree))
        assertEquals(com.example.data.model.RepVotePosition.YEA, fisa.resolveVoteFor(golden))

        // H.R. 9495 (House-only -> Senators MUST be NO_RECORDED_VOTE; Pingree NAY, Golden YEA)
        val hr9495 = billsById.getValue("hr_9495")
        assertEquals(com.example.data.model.RepVotePosition.NO_RECORDED_VOTE, hr9495.resolveVoteFor(collins))
        assertEquals(com.example.data.model.RepVotePosition.NO_RECORDED_VOTE, hr9495.resolveVoteFor(king))
        assertEquals(com.example.data.model.RepVotePosition.NAY, hr9495.resolveVoteFor(pingree))
        assertEquals(com.example.data.model.RepVotePosition.YEA, hr9495.resolveVoteFor(golden))

        // H.R. 7024 Tax Relief (House: Pingree YEA, Golden NAY; Senate: Collins NAY, King YEA)
        val hr7024 = billsById.getValue("hr_7024")
        assertEquals(com.example.data.model.RepVotePosition.NAY, hr7024.resolveVoteFor(collins))
        assertEquals(com.example.data.model.RepVotePosition.YEA, hr7024.resolveVoteFor(king))
        assertEquals(com.example.data.model.RepVotePosition.YEA, hr7024.resolveVoteFor(pingree))
        assertEquals(com.example.data.model.RepVotePosition.NAY, hr7024.resolveVoteFor(golden))

        // AlignmentCalculator must exclude NO_RECORDED_VOTE bills from match score
        val threeBills = listOf(hr7521, kosa, border)
        val userVotes = mapOf(
            hr7521.id to UserVote(hr7521.id, VoteChoice.YEA),
            kosa.id to UserVote(kosa.id, VoteChoice.NAY),
            border.id to UserVote(border.id, VoteChoice.NAY)
        )
        val pingreeResult = AlignmentCalculator.calculateForRep(pingree, threeBills, userVotes)
        assertEquals(100, pingreeResult.alignmentPercent) // Only hr_7521 counted (1/1 match)
        assertEquals(1, pingreeResult.matchedCount)
        assertEquals(0, pingreeResult.mismatchedCount)
        assertEquals(1, pingreeResult.weightedTotalPoints)
        org.junit.Assert.assertNull(pingreeResult.biggestMismatch)

        // Newly elected 119th Congress freshman has NO_RECORDED_VOTE on 118th bills -> null score
        val freshman = com.example.data.model.Representative(
            bioguideId = "S001232",
            fullName = "Tim Sheehy",
            chamber = com.example.data.model.Chamber.SENATE,
            party = com.example.data.model.Party.REPUBLICAN,
            stateCode = "MT",
            phone = "(202) 224-2644",
            contactUrl = "https://www.sheehy.senate.gov",
            officialUrl = "https://www.sheehy.senate.gov"
        )
        val freshmanResult = AlignmentCalculator.calculateForRep(freshman, threeBills, userVotes)
        org.junit.Assert.assertNull(freshmanResult.alignmentPercent)
        assertEquals(0, freshmanResult.matchedCount)
        assertEquals(0, freshmanResult.mismatchedCount)
        assertEquals(0, freshmanResult.weightedTotalPoints)
    }
}


