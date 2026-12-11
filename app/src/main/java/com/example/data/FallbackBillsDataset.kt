package com.example.data

import com.example.data.model.BillCategory
import com.example.data.model.BillRecord
import com.example.data.model.RepVotePosition

/**
 * Curated real Congressional roll-call bills ordered with the most recent and most
 * widely covered floor votes first so first-time voters hit recognizable issues right away.
 *
 * Every member's Yea/Nay comes strictly from official U.S. House Clerk (clerk.house.gov)
 * and U.S. Senate (senate.gov) recorded roll-call votes bundled in `roll_call_votes.json`
 * (and verified online against the same official XML endpoints). Unconfirmed, absent, or
 * other-chamber votes resolve to [RepVotePosition.NO_RECORDED_VOTE] and are never guessed.
 */
object FallbackBillsDataset {

    private val bundledRecordedVotes: Map<String, Map<String, RepVotePosition>> by lazy {
        loadBundledRollCallVotes()
    }

    val bills: List<BillRecord> by lazy {
        listOf(
            BillRecord(
                id = "hr_7521",
                billNumber = "H.R. 7521",
                shortTitle = "Foreign Adversary Controlled Apps Act (TikTok Divest-or-Ban)",
                category = BillCategory.TECH_PRIVACY,
                voteDate = "Mar 13, 2024",
                congressSession = "118th Congress · House Roll #86 · Senate Vote #154",
                summary = "Prohibits U.S. app stores and web hosting services from distributing applications controlled by designated foreign adversary entities unless they divest within 270 days. Enacted as part of the April 2024 national security supplemental package (H.R. 815).",
                argumentFor = "Supporters say divestment prevents foreign governments from accessing U.S. user data or covertly manipulating recommendation algorithms.",
                argumentAgainst = "Opponents argue banning a major communications platform infringes First Amendment expression and harms millions of U.S. creators and small businesses.",
                sponsorNote = "Bipartisan · Passed House 352–65 & Senate 79–18",
                rollCallSummary = "House 352–65 · Senate 79–18",
                houseRollCallUrl = "https://clerk.house.gov/evs/2024/roll086.xml",
                senateRollCallUrl = "https://www.senate.gov/legislative/LIS/roll_call_votes/vote1182/vote_118_2_00154.xml",
                recordedVotes = bundledRecordedVotes["hr_7521"].orEmpty()
            ),
            BillRecord(
                id = "s_2073_kosa",
                billNumber = "S. 2073",
                shortTitle = "Kids Online Safety & Privacy Act (KOSPA)",
                category = BillCategory.TECH_PRIVACY,
                voteDate = "Jul 30, 2024",
                congressSession = "118th Congress · Senate Vote #221",
                summary = "Establishes a federal duty of care requiring social media platforms to mitigate design features linked to youth mental health harms and bans targeted advertising to children and teens under 17. Requires default high-privacy settings and parental safety controls.",
                argumentFor = "Supporters say tech companies must be legally accountable for addictive algorithms and data harvesting aimed at minors.",
                argumentAgainst = "Civil liberties groups caution the duty-of-care standard could incentivize over-censorship or require invasive age verification for all users.",
                sponsorNote = "Overwhelming Bipartisan Senate Passage 91–3 (No House floor vote)",
                rollCallSummary = "Senate 91–3 · House: No floor vote",
                houseRollCallUrl = null,
                senateRollCallUrl = "https://www.senate.gov/legislative/LIS/roll_call_votes/vote1182/vote_118_2_00221.xml",
                recordedVotes = bundledRecordedVotes["s_2073_kosa"].orEmpty()
            ),
            BillRecord(
                id = "s_4361_border",
                billNumber = "S. 4361",
                shortTitle = "Border Security & Asylum Reform Act",
                category = BillCategory.CIVIL_RIGHTS,
                voteDate = "May 23, 2024",
                congressSession = "118th Congress · Senate Vote #182",
                summary = "Funds thousands of new Border Patrol agents, asylum officers, and fentanyl detection scanners while raising the initial asylum screening standard. Establishes an emergency authority to suspend asylum processing when daily border encounters exceed set thresholds.",
                argumentFor = "Supporters argue it pairs major border security staffing and faster asylum adjudication with expanded legal family and work visas.",
                argumentAgainst = "Some critics argue the daily encounter thresholds remain too high, while other critics warn the bill curtails humanitarian asylum protections.",
                sponsorNote = "Failed Senate Cloture 43–50 (No House floor vote)",
                rollCallSummary = "Senate 43–50 · House: No floor vote",
                houseRollCallUrl = null,
                senateRollCallUrl = "https://www.senate.gov/legislative/LIS/roll_call_votes/vote1182/vote_118_2_00182.xml",
                recordedVotes = bundledRecordedVotes["s_4361_border"].orEmpty()
            ),
            BillRecord(
                id = "hr_3935_faa",
                billNumber = "H.R. 3935",
                shortTitle = "FAA Reauthorization & Airline Passenger Refund Act",
                category = BillCategory.TAXES_ECONOMY,
                voteDate = "May 15, 2024",
                congressSession = "118th Congress · House Roll #200 · Senate Vote #162",
                summary = "Reauthorizes Federal Aviation Administration programs for five years, accelerates air traffic controller hiring, and mandates automatic cash refunds for canceled or significantly delayed flights. Prohibits airlines from charging extra fees for families to sit next to young children.",
                argumentFor = "Supporters point to stronger aviation safety staffing, modernized runway technology, and enforceable consumer refund rights.",
                argumentAgainst = "Critics objected to provisions adding extra long-distance flights at Reagan National Airport and raised concerns over pilot retirement rules.",
                sponsorNote = "Bipartisan · Passed House 387–26 & Senate 88–4",
                rollCallSummary = "House 387–26 · Senate 88–4",
                houseRollCallUrl = "https://clerk.house.gov/evs/2024/roll200.xml",
                senateRollCallUrl = "https://www.senate.gov/legislative/LIS/roll_call_votes/vote1182/vote_118_2_00162.xml",
                recordedVotes = bundledRecordedVotes["hr_3935_faa"].orEmpty()
            ),
            BillRecord(
                id = "hr_7888",
                billNumber = "H.R. 7888",
                shortTitle = "FISA Section 702 Intelligence Reauthorization Act",
                category = BillCategory.TECH_PRIVACY,
                voteDate = "Apr 12, 2024",
                congressSession = "118th Congress · House Roll #119 · Senate Vote #150",
                summary = "Reauthorizes warrantless foreign intelligence surveillance under FISA Section 702 for two years while adding stricter FBI query compliance audits and penalties for misuse. An amendment requiring warrants for U.S.-person queries failed on a 212–212 tie.",
                argumentFor = "Backers emphasize Section 702 is critical for stopping cyberattacks, fentanyl trafficking, and foreign terrorist threats in real time.",
                argumentAgainst = "Privacy advocates argue intelligence agencies should not search communications involving Americans without first obtaining a court warrant.",
                sponsorNote = "Bipartisan Split · Passed House 273–147 & Senate 60–34",
                rollCallSummary = "House 273–147 · Senate 60–34",
                houseRollCallUrl = "https://clerk.house.gov/evs/2024/roll119.xml",
                senateRollCallUrl = "https://www.senate.gov/legislative/LIS/roll_call_votes/vote1182/vote_118_2_00150.xml",
                recordedVotes = bundledRecordedVotes["hr_7888"].orEmpty()
            ),
            BillRecord(
                id = "hr_9495",
                billNumber = "H.R. 9495",
                shortTitle = "Nonprofit Tax Status & Hostage Tax Relief Act",
                category = BillCategory.CIVIL_RIGHTS,
                voteDate = "Nov 21, 2024",
                congressSession = "118th Congress · House Roll #477",
                summary = "Postpones federal tax deadlines for U.S. nationals held hostage abroad and authorizes the Treasury Secretary to revoke the tax-exempt status of nonprofits designated as terrorist-supporting organizations. Designated groups receive 90 days to challenge the finding before revocation takes effect.",
                argumentFor = "Supporters argue it protects American hostages from unfair IRS penalties while closing loopholes that allow sanctioned networks to use tax-exempt charities.",
                argumentAgainst = "Critics warn the bill grants executive officials overly broad authority to strip nonprofits of tax status with limited judicial review before penalties hit.",
                sponsorNote = "Passed House 219–184 (No Senate floor vote)",
                rollCallSummary = "House 219–184 · Senate: No floor vote",
                houseRollCallUrl = "https://clerk.house.gov/evs/2024/roll477.xml",
                senateRollCallUrl = null,
                recordedVotes = bundledRecordedVotes["hr_9495"].orEmpty()
            ),
            BillRecord(
                id = "hr_8070_ndaa",
                billNumber = "H.R. 8070",
                shortTitle = "Servicemember Quality of Life & FY25 Defense Policy Act",
                category = BillCategory.DEFENSE,
                voteDate = "Jun 14, 2024",
                congressSession = "118th Congress · House Roll #279",
                summary = "Authorizes $895 billion in national defense programs, including a targeted 19.5% pay boost for junior enlisted service members, barracks upgrades, and military childcare funding. Includes contentious floor amendments restricting Pentagon climate, DEI, and abortion travel policies.",
                argumentFor = "Proponents highlight historic pay raises for junior troops, Indo-Pacific deterrence investments, and stronger oversight of Pentagon spending.",
                argumentAgainst = "Opponents object to social-policy amendments attached on the floor and argue the overall defense topline grows too rapidly without audit reforms.",
                sponsorNote = "Narrow House Passage 217–199 (No Senate floor vote on House version)",
                rollCallSummary = "House 217–199 · Senate: No floor vote",
                houseRollCallUrl = "https://clerk.house.gov/evs/2024/roll279.xml",
                senateRollCallUrl = null,
                recordedVotes = bundledRecordedVotes["hr_8070_ndaa"].orEmpty()
            ),
            BillRecord(
                id = "hr_7024",
                billNumber = "H.R. 7024",
                shortTitle = "Tax Relief for American Families & Workers Act",
                category = BillCategory.TAXES_ECONOMY,
                voteDate = "Jan 31, 2024",
                congressSession = "118th Congress · House Roll #30 · Senate Vote #230",
                summary = "Expands the refundable Child Tax Credit for lower-income families while restoring immediate business tax deductions for domestic research and development and equipment purchases. Offsets costs by ending Employee Retention Credit claims early.",
                argumentFor = "Supporters highlight bipartisan relief projected to lift hundreds of thousands of children out of poverty while boosting domestic R&D investment.",
                argumentAgainst = "Critics contend the package either weakens work incentives in the tax code or fails to fully restore pandemic-era monthly child credit levels.",
                sponsorNote = "Passed House 357–70 · Blocked in Senate Cloture 48–44",
                rollCallSummary = "House 357–70 · Senate 48–44",
                houseRollCallUrl = "https://clerk.house.gov/evs/2024/roll030.xml",
                senateRollCallUrl = "https://www.senate.gov/legislative/LIS/roll_call_votes/vote1182/vote_118_2_00230.xml",
                recordedVotes = bundledRecordedVotes["hr_7024"].orEmpty()
            ),
            BillRecord(
                id = "hr_5378",
                billNumber = "H.R. 5378",
                shortTitle = "Lower Costs, More Transparency Act (Healthcare Pricing)",
                category = BillCategory.HEALTHCARE,
                voteDate = "Dec 11, 2023",
                congressSession = "118th Congress · House Roll #708",
                summary = "Requires hospitals, insurers, and pharmacy benefit managers to publish actual negotiated prices in machine-readable formats and curbs spread pricing in Medicaid. Also requires Medicare site-neutral payments for certain off-campus hospital outpatient clinics.",
                argumentFor = "Proponents say upfront pricing empowers patients to compare costs, curbs hidden PBM markups, and lowers federal healthcare spending.",
                argumentAgainst = "Opponents warn site-neutral Medicare cuts could reduce revenue for community and rural hospitals already facing staffing pressures.",
                sponsorNote = "Bipartisan Majority · Passed House 320–71 (No Senate floor vote)",
                rollCallSummary = "House 320–71 · Senate: No floor vote",
                houseRollCallUrl = "https://clerk.house.gov/evs/2023/roll708.xml",
                senateRollCallUrl = null,
                recordedVotes = bundledRecordedVotes["hr_5378"].orEmpty()
            ),
            BillRecord(
                id = "hr_2670_ndaa_bipartisan",
                billNumber = "H.R. 2670",
                shortTitle = "Bipartisan National Defense & Military Pay Authorization",
                category = BillCategory.DEFENSE,
                voteDate = "Dec 14, 2023",
                congressSession = "118th Congress · House Roll #723 · Senate Vote #343",
                summary = "Enacts a 5.2% pay raise for all U.S. military service members, funds shipbuilding and munitions production, and extends temporary surveillance authorities pending reform. Removed most partisan amendments in House–Senate conference negotiations.",
                argumentFor = "Supporters emphasize the largest across-the-board military pay raise in two decades and bipartisan funding for U.S. readiness.",
                argumentAgainst = "Critics opposed the short-term FISA surveillance extension included in the bill and objected to record $886 billion defense spending.",
                sponsorNote = "Bipartisan Conference Passage · House 310–118 & Senate 87–13",
                rollCallSummary = "House 310–118 · Senate 87–13",
                houseRollCallUrl = "https://clerk.house.gov/evs/2023/roll723.xml",
                senateRollCallUrl = "https://www.senate.gov/legislative/LIS/roll_call_votes/vote1181/vote_118_1_00343.xml",
                recordedVotes = bundledRecordedVotes["hr_2670_ndaa_bipartisan"].orEmpty()
            ),
            BillRecord(
                id = "hr_1_energy",
                billNumber = "H.R. 1",
                shortTitle = "Lower Energy Costs Act (Permitting & Production)",
                category = BillCategory.ENERGY,
                voteDate = "Mar 30, 2023",
                congressSession = "118th Congress · House Roll #182",
                summary = "Accelerates federal permitting timelines for oil, natural gas, mining, and pipeline projects while mandating regular onshore and offshore federal lease sales. Repeals a federal methane emissions fee and streamlines NEPA environmental review limits.",
                argumentFor = "Supporters contend expanding domestic energy production and faster permitting lowers utility and fuel costs and strengthens U.S. supply chains.",
                argumentAgainst = "Critics argue weakening environmental review standards and repealing methane fees increases pollution and locks in fossil fuel emissions.",
                sponsorNote = "Passed House 225–204 (No Senate floor vote)",
                rollCallSummary = "House 225–204 · Senate: No floor vote",
                houseRollCallUrl = "https://clerk.house.gov/evs/2023/roll182.xml",
                senateRollCallUrl = null,
                recordedVotes = bundledRecordedVotes["hr_1_energy"].orEmpty()
            ),
            BillRecord(
                id = "hr_5376_ira_health",
                billNumber = "H.R. 5376",
                shortTitle = "Medicare Prescription Drug Negotiation & Clean Energy Credits",
                category = BillCategory.HEALTHCARE,
                voteDate = "Aug 12, 2022",
                congressSession = "117th Congress · House Roll #420 · Senate Vote #325",
                summary = "Authorizes Medicare to negotiate prices on top prescription drugs, caps Medicare insulin at $35 per month, and sets a $2,000 annual Part D out-of-pocket cap. Funds domestic clean-energy manufacturing tax credits paid for by a 15% minimum tax on billion-dollar corporations.",
                argumentFor = "Supporters cite lower out-of-pocket medication costs for seniors, major clean-energy job investments, and projected federal deficit reduction.",
                argumentAgainst = "Critics argue government price negotiation could slow new drug innovation and that corporate minimum taxes and subsidies raise energy transition costs.",
                sponsorNote = "Passed House 220–207 & Senate 51–50",
                rollCallSummary = "House 220–207 · Senate 51–50",
                houseRollCallUrl = "https://clerk.house.gov/evs/2022/roll420.xml",
                senateRollCallUrl = "https://www.senate.gov/legislative/LIS/roll_call_votes/vote1172/vote_117_2_00325.xml",
                recordedVotes = bundledRecordedVotes["hr_5376_ira_health"].orEmpty()
            )
        )
    }

    /**
     * Parses `roll_call_votes.json` from Java classpath resources (works identically in the
     * Android APK, Robolectric, and pure JVM unit tests without Android org.json stubs).
     */
    private fun loadBundledRollCallVotes(): Map<String, Map<String, RepVotePosition>> {
        val stream = FallbackBillsDataset::class.java.classLoader
            ?.getResourceAsStream("roll_call_votes.json")
            ?: return emptyMap()

        val rawJson = runCatching {
            stream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        }.getOrNull() ?: return emptyMap()

        return parseRollCallVotesJson(rawJson)
    }

    internal fun parseRollCallVotesJson(rawJson: String): Map<String, Map<String, RepVotePosition>> {
        val result = LinkedHashMap<String, Map<String, RepVotePosition>>()
        val billPattern = Regex("\"([^\"]+)\"\\s*:\\s*\\{([^}]*)\\}")
        val votePattern = Regex("\"([A-Z]\\d{6})\"\\s*:\\s*\"([YN])\"")

        for (billMatch in billPattern.findAll(rawJson)) {
            val billId = billMatch.groupValues[1]
            val body = billMatch.groupValues[2]
            val votes = HashMap<String, RepVotePosition>()
            for (voteMatch in votePattern.findAll(body)) {
                val bioguide = voteMatch.groupValues[1]
                val pos = when (voteMatch.groupValues[2]) {
                    "Y" -> RepVotePosition.YEA
                    "N" -> RepVotePosition.NAY
                    else -> continue
                }
                votes[bioguide] = pos
            }
            result[billId] = votes
        }
        return result
    }
}
