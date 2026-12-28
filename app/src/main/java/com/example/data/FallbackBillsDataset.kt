package com.example.data

import com.example.data.model.BillCategory
import com.example.data.model.BillRecord
import com.example.data.model.RepVotePosition

/**
 * The 12 most recent bills that both the House and the Senate passed in a recorded vote,
 * newest first. `web/scripts/update-votes.mjs` picks them by that rule alone, never by topic,
 * margin, or how any member or party voted. Only the plain-language text here is written by hand.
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
                id = "s_1353_119",
                billNumber = "S. 1353",
                shortTitle = "Foreign Surveillance Extension (FISA Section 702)",
                category = BillCategory.TECH_PRIVACY,
                voteDate = "Dec 20, 2026",
                congressSession = "119th Congress · House Roll #365 · Senate Vote #339",
                summary = "Extends through June 17, 2027 the law that lets U.S. intelligence agencies collect foreigners' communications abroad without a warrant, which can also pick up their messages with Americans. It makes no permanent changes to the program. The extension takes effect only after the government releases a March 2026 surveillance court opinion and gives Congress a full accounting of a federal fund that pays legal settlements. The same bill extends the deadline for changes to a Washington, D.C. war memorial.",
                argumentFor = "Supporters say the program is a key tool for finding terrorists, spies, and other foreign threats, and that a warrant rule for searches would slow urgent work.",
                argumentAgainst = "Critics say the government can search the collected messages for Americans' information without a warrant, and that any renewal should add stronger privacy protections.",
                sponsorNote = "Passed House 333–88 & Senate 73–25",
                rollCallSummary = "House 333–88 · Senate 73–25",
                houseRollCallUrl = "https://clerk.house.gov/evs/2026/roll365.xml",
                senateRollCallUrl = "https://www.senate.gov/legislative/LIS/roll_call_votes/vote1192/vote_119_2_00339.xml",
                recordedVotes = bundledRecordedVotes["s_1353_119"].orEmpty()
            ),
            BillRecord(
                id = "s_4668_119",
                billNumber = "S. 4668",
                shortTitle = "College Sports Rules (Protect College Sports Act)",
                category = BillCategory.TAXES_ECONOMY,
                voteDate = "Dec 20, 2026",
                congressSession = "119th Congress · House Roll #364 · Senate Vote #333",
                summary = "Sets one national set of rules for college sports, replacing state laws on athlete pay and transfers. Gives athletes a federal right to earn money from their name, image, and likeness, limits what each school can pay its athletes, and generally allows one penalty-free transfer. Exempts schools, conferences, and athletic associations from antitrust lawsuits over enforcing these rules.",
                argumentFor = "Supporters say it replaces a patchwork of state rules, puts athletes' right to earn money into federal law, and adds health, scholarship, and agent protections.",
                argumentAgainst = "Critics say it limits athletes' pay but not coaches' pay, weakens athletes' ability to sue, and gives them no say in setting the rules.",
                sponsorNote = "Passed House 218–205 & Senate 71–27",
                rollCallSummary = "House 218–205 · Senate 71–27",
                houseRollCallUrl = "https://clerk.house.gov/evs/2026/roll364.xml",
                senateRollCallUrl = "https://www.senate.gov/legislative/LIS/roll_call_votes/vote1192/vote_119_2_00333.xml",
                recordedVotes = bundledRecordedVotes["s_4668_119"].orEmpty()
            ),
            BillRecord(
                id = "hr_11270_119",
                billNumber = "H.R. 11270",
                shortTitle = "Farm Bill (Farm, Food, and National Security Act)",
                category = BillCategory.TAXES_ECONOMY,
                voteDate = "Dec 18, 2026",
                congressSession = "119th Congress · House Roll #355 · Senate Vote #317",
                summary = "Renews federal farm, crop insurance, conservation, rural development, and food aid programs through fiscal year 2031. Allows year-round sales of gasoline with 15% ethanol and delays by two years a rule that would make some states pay part of food stamp (SNAP) costs. Adds reporting requirements for foreign-owned farmland but does not ban purchases.",
                argumentFor = "Supporters say it gives farmers long-term certainty after years of delay and gives states more time to fix SNAP payment errors.",
                argumentAgainst = "Critics object to its cost and to delaying the SNAP cost-sharing rule, and say it should have kept a ban on farmland purchases by China and other foreign adversaries.",
                sponsorNote = "Passed House 376–43 & Senate 88–9",
                rollCallSummary = "House 376–43 · Senate 88–9",
                houseRollCallUrl = "https://clerk.house.gov/evs/2026/roll355.xml",
                senateRollCallUrl = "https://www.senate.gov/legislative/LIS/roll_call_votes/vote1192/vote_119_2_00317.xml",
                recordedVotes = bundledRecordedVotes["hr_11270_119"].orEmpty()
            ),
            BillRecord(
                id = "hr_1520_119",
                billNumber = "H.R. 1520",
                shortTitle = "Stopgap Government Funding (Winter 2026)",
                category = BillCategory.TAXES_ECONOMY,
                voteDate = "Dec 11, 2026",
                congressSession = "119th Congress · House Roll #343 · Senate Vote #305",
                summary = "Keeps most of the federal government running at about 2026 levels through March 19, 2027, and gives veterans programs, military construction, and Congress's own offices full-year funding. Extends flood insurance, highway, and community health center programs, and waives a budget rule meant to limit deficits.",
                argumentFor = "Supporters say it prevents a shutdown, fully funds veterans' health care and benefits, and gives Congress time to finish the remaining budgets.",
                argumentAgainst = "Critics say it puts no limits on funding for the war with Iran, or that it waives a budget rule meant to hold down deficits.",
                sponsorNote = "Passed House 344–74 & Senate 82–14",
                rollCallSummary = "House 344–74 · Senate 82–14",
                houseRollCallUrl = "https://clerk.house.gov/evs/2026/roll343.xml",
                senateRollCallUrl = "https://www.senate.gov/legislative/LIS/roll_call_votes/vote1192/vote_119_2_00305.xml",
                recordedVotes = bundledRecordedVotes["hr_1520_119"].orEmpty()
            ),
            BillRecord(
                id = "hr_2347_119",
                billNumber = "H.R. 2347",
                shortTitle = "Energy & Infrastructure Permitting Changes",
                category = BillCategory.ENERGY,
                voteDate = "Dec 1, 2026",
                congressSession = "119th Congress · House Roll #332 · Senate Vote #270",
                summary = "Sets shorter timelines for federal approval of energy and infrastructure projects, both fossil fuel and renewable, by shortening or narrowing environmental, water, wildlife, and historic reviews and limiting lawsuits against projects. Directs regulators to charge large electricity users such as data centers for the grid costs they cause. Also makes damages paid to survivors of sexual abuse tax-free, other than punitive damages.",
                argumentFor = "Supporters say long permit delays and lawsuits hold up power lines and energy projects of all kinds, and that faster approvals will create jobs and lower electricity costs.",
                argumentAgainst = "Critics say it weakens protections for water and tribal lands, makes it harder for the public to challenge projects, and favors oil, gas, and data center developers.",
                sponsorNote = "Passed House 249–176 & Senate 62–33",
                rollCallSummary = "House 249–176 · Senate 62–33",
                houseRollCallUrl = "https://clerk.house.gov/evs/2026/roll332.xml",
                senateRollCallUrl = "https://www.senate.gov/legislative/LIS/roll_call_votes/vote1192/vote_119_2_00270.xml",
                recordedVotes = bundledRecordedVotes["hr_2347_119"].orEmpty()
            ),
            BillRecord(
                id = "hr_5334_119",
                billNumber = "H.R. 5334",
                shortTitle = "Russia & Iran Sanctions and Tariffs",
                category = BillCategory.DEFENSE,
                voteDate = "Sep 16, 2026",
                congressSession = "119th Congress · House Roll #308 · Senate Vote #224",
                summary = "Requires higher tariffs on goods from Russia, up to 500%, and on goods from the largest buyers of Russian oil and gas, up to 100%. Adds sanctions on Russian banks and oil shipping and extends existing Iran sanctions law through 2031. The president can waive the measures.",
                argumentFor = "Supporters say it puts economic pressure on Russia to negotiate an end to the war in Ukraine and gives Congress a stronger role in sanctions.",
                argumentAgainst = "Critics say it hands the president broad tariff power over other countries, including allies, while the waiver lets the sanctions go unused.",
                sponsorNote = "Passed House 262–159 & Senate 86–11",
                rollCallSummary = "House 262–159 · Senate 86–11",
                houseRollCallUrl = "https://clerk.house.gov/evs/2026/roll308.xml",
                senateRollCallUrl = "https://www.senate.gov/legislative/LIS/roll_call_votes/vote1192/vote_119_2_00224.xml",
                recordedVotes = bundledRecordedVotes["hr_5334_119"].orEmpty()
            ),
            BillRecord(
                id = "hr_6500_119",
                billNumber = "H.R. 6500",
                shortTitle = "Stopgap Government Funding (Fall 2026)",
                category = BillCategory.TAXES_ECONOMY,
                voteDate = "Sep 1, 2026",
                congressSession = "119th Congress · House Roll #286 · Senate Vote #228",
                summary = "Funds most of the federal government at about 2026 levels through December 11, 2026. Extends flood insurance, highway, and veterans programs for the same period and trade benefits for African countries and Haiti through 2028.",
                argumentFor = "Supporters say it prevents a shutdown, keeps disaster relief and food aid running, and gives Congress time to finish full-year budgets.",
                argumentAgainst = "Critics say it kept funding administration policies they oppose, including the war with Iran. Others object to stopgap bills because they put off full-year budget decisions.",
                sponsorNote = "Passed House 370–48 & Senate 90–6",
                rollCallSummary = "House 370–48 · Senate 90–6",
                houseRollCallUrl = "https://clerk.house.gov/evs/2026/roll286.xml",
                senateRollCallUrl = "https://www.senate.gov/legislative/LIS/roll_call_votes/vote1192/vote_119_2_00228.xml",
                recordedVotes = bundledRecordedVotes["hr_6500_119"].orEmpty()
            ),
            BillRecord(
                id = "hr_6644_119",
                billNumber = "H.R. 6644",
                shortTitle = "Housing Rules and Investor Limits (ROAD to Housing Act)",
                category = BillCategory.TAXES_ECONOMY,
                voteDate = "Jun 23, 2026",
                congressSession = "119th Congress · House Roll #224 · Senate Vote #182",
                summary = "Reduces environmental reviews for some housing projects, loosens building rules for manufactured homes, and offers grants for local housing plans. For 15 years, bars investors that own at least 350 single-family homes from buying more, with exceptions such as homes built to rent. Also bans a Federal Reserve digital currency through 2030.",
                argumentFor = "Supporters say extra rules and slow approvals have raised building costs, and that limiting large investors gives families a fairer chance to buy.",
                argumentAgainst = "Critics say it could add spending and new federal rules, and disagree over the investor limits, with some calling them too weak and others warning they discourage building.",
                sponsorNote = "Passed House 358–32 & Senate 85–5",
                rollCallSummary = "House 358–32 · Senate 85–5",
                houseRollCallUrl = "https://clerk.house.gov/evs/2026/roll224.xml",
                senateRollCallUrl = "https://www.senate.gov/legislative/LIS/roll_call_votes/vote1192/vote_119_2_00182.xml",
                recordedVotes = bundledRecordedVotes["hr_6644_119"].orEmpty()
            ),
            BillRecord(
                id = "s_2_119",
                billNumber = "S. 2",
                shortTitle = "Immigration Enforcement Funding (Secure America Act)",
                category = BillCategory.DEFENSE,
                voteDate = "Jun 9, 2026",
                congressSession = "119th Congress · House Roll #214 · Senate Vote #163",
                summary = "Provides about $70 billion for immigration enforcement through September 2029, including about $38.5 billion for Immigration and Customs Enforcement (ICE), $26 billion for Customs and Border Protection, and $5 billion for the Department of Homeland Security to use for either purpose.",
                argumentFor = "Supporters say it gives border and immigration agencies steady funding to hire, train, and equip staff without the risk of another funding lapse.",
                argumentAgainst = "Critics say paying for three years at once weakens Congress's oversight, and that it adds no new limits on agents, such as body cameras or warrant rules.",
                sponsorNote = "Passed House 214–212 & Senate 52–47",
                rollCallSummary = "House 214–212 · Senate 52–47",
                houseRollCallUrl = "https://clerk.house.gov/evs/2026/roll214.xml",
                senateRollCallUrl = "https://www.senate.gov/legislative/LIS/roll_call_votes/vote1192/vote_119_2_00163.xml",
                recordedVotes = bundledRecordedVotes["s_2_119"].orEmpty()
            ),
            BillRecord(
                id = "hr_7148_119",
                billNumber = "H.R. 7148",
                shortTitle = "Consolidated Appropriations Act, 2026",
                category = BillCategory.TAXES_ECONOMY,
                voteDate = "Feb 3, 2026",
                congressSession = "119th Congress · House Roll #53 · Senate Vote #20",
                summary = "Provides more than $1 trillion to run several large departments through September 2026, including Defense, Health and Human Services, Education, Transportation, and Housing. Funds the Department of Homeland Security only through February 13, 2026, while talks on immigration enforcement continued.",
                argumentFor = "Supporters say it ended a partial shutdown, funded military pay raises and medical research, and avoided deeper cuts.",
                argumentAgainst = "Critics objected to funding Homeland Security, even briefly, without new limits on immigration enforcement, or to passing so much spending in one package.",
                sponsorNote = "Passed House 217–214 & Senate 71–29",
                rollCallSummary = "House 217–214 · Senate 71–29",
                houseRollCallUrl = "https://clerk.house.gov/evs/2026/roll053.xml",
                senateRollCallUrl = "https://www.senate.gov/legislative/LIS/roll_call_votes/vote1192/vote_119_2_00020.xml",
                recordedVotes = bundledRecordedVotes["hr_7148_119"].orEmpty()
            ),
            BillRecord(
                id = "hr_6938_119",
                billNumber = "H.R. 6938",
                shortTitle = "Justice, Science, Energy & Interior Funding, 2026",
                category = BillCategory.TAXES_ECONOMY,
                voteDate = "Jan 15, 2026",
                congressSession = "119th Congress · House Roll #7 · Senate Vote #11",
                summary = "Provides about $175 billion to fund the Commerce, Justice, Energy, and Interior departments, NASA, the Environmental Protection Agency, and federal water projects through September 2026.",
                argumentFor = "Supporters say it is a negotiated compromise that funds science, law enforcement, and water projects while spending less than a stopgap extension would have.",
                argumentAgainst = "Critics object for different reasons, including billions of dollars for local projects (earmarks), reduced funding for many energy and environment programs, and no protection for a national weather and climate research center.",
                sponsorNote = "Passed House 397–28 & Senate 82–15",
                rollCallSummary = "House 397–28 · Senate 82–15",
                houseRollCallUrl = "https://clerk.house.gov/evs/2026/roll007.xml",
                senateRollCallUrl = "https://www.senate.gov/legislative/LIS/roll_call_votes/vote1192/vote_119_2_00011.xml",
                recordedVotes = bundledRecordedVotes["hr_6938_119"].orEmpty()
            ),
            BillRecord(
                id = "s_1071_119",
                billNumber = "S. 1071",
                shortTitle = "National Defense Authorization Act, 2026",
                category = BillCategory.DEFENSE,
                voteDate = "Dec 17, 2025",
                congressSession = "119th Congress · House Roll #320 · Senate Vote #648",
                summary = "Authorizes about $900 billion for the military in fiscal year 2026, including a 3.8% pay raise for service members and $400 million a year in aid for Ukraine. Ends diversity, equity, and inclusion (DEI) programs at the Defense Department, sets conditions on cutting troops in Europe, and repeals the 1991 and 2002 Iraq war authorizations.",
                argumentFor = "Supporters say it raises troop pay, speeds up weapons buying, and keeps commitments to allies.",
                argumentAgainst = "Critics object for different reasons, including the total cost, aid to Ukraine, ending DEI programs, and rules for military flights near Washington's airport.",
                sponsorNote = "Passed House 312–112 & Senate 77–20",
                rollCallSummary = "House 312–112 · Senate 77–20",
                houseRollCallUrl = "https://clerk.house.gov/evs/2025/roll320.xml",
                senateRollCallUrl = "https://www.senate.gov/legislative/LIS/roll_call_votes/vote1191/vote_119_1_00648.xml",
                recordedVotes = bundledRecordedVotes["s_1071_119"].orEmpty()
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
