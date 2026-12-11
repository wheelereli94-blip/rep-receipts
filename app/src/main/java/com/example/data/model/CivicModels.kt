package com.example.data.model

enum class Chamber(val label: String, val shortLabel: String) {
    SENATE("U.S. Senator", "SEN"),
    HOUSE("U.S. Representative", "REP")
}

enum class Party(val code: String, val label: String) {
    DEMOCRAT("D", "Democrat"),
    REPUBLICAN("R", "Republican"),
    INDEPENDENT("I", "Independent")
}

enum class VoteChoice {
    YEA,
    NAY,
    SKIP
}

enum class RepVotePosition(val label: String) {
    YEA("YEA"),
    NAY("NAY"),
    NO_RECORDED_VOTE("No recorded vote")
}

object MemberNameFormatter {
    private val NAME_SUFFIXES = setOf(
        "jr", "sr", "ii", "iii", "iv", "v", "vi", "vii", "phd", "md", "esq"
    )
    private val SURNAME_PARTICLES = setOf(
        "van", "von", "de", "del", "della", "la", "le", "st", "san", "santa", "da", "di", "du"
    )
    private val KNOWN_COMPOUND_SURNAMES = setOf(
        "cortez masto",
        "blunt rochester",
        "wasserman schultz",
        "watson coleman",
        "leger fernandez",
        "gluesenkamp perez",
        "mcclain delaney",
        "mcdonald rivet",
        "moore capito",
        "mcmorris rodgers",
        "jackson lee",
        "de la cruz",
        "van hollen",
        "van drew",
        "van duyne",
        "van orden",
        "van epps",
        "hernández rivera",
        "hernandez rivera",
        "graham nordone"
    )

    /**
     * Extracts the surname from a member's full display name, stripping generational/honorific
     * suffixes (Jr., Sr., II, III, IV, etc.) and preserving compound surnames like "Van Hollen"
     * or "Cortez Masto".
     */
    fun extractLastName(fullName: String): String {
        val rawTokens = fullName.trim()
            .split(Regex("\\s+"))
            .map { it.trim().trim(',', ';') }
            .filter { it.isNotBlank() }

        if (rawTokens.isEmpty()) return ""
        if (rawTokens.size == 1) return rawTokens.first().trimEnd(',', '.')

        val tokens = rawTokens.toMutableList()
        while (tokens.size > 1) {
            val normalizedTail = tokens.last().lowercase().replace(".", "").replace(",", "")
            if (normalizedTail in NAME_SUFFIXES) {
                tokens.removeAt(tokens.lastIndex)
            } else {
                break
            }
        }

        val cleaned = tokens.map { it.trimEnd(',') }
        if (cleaned.size >= 3) {
            val lastThree = cleaned.takeLast(3).joinToString(" ")
            if (lastThree.lowercase() in KNOWN_COMPOUND_SURNAMES) return lastThree
        }
        if (cleaned.size >= 2) {
            val lastTwo = cleaned.takeLast(2).joinToString(" ")
            if (lastTwo.lowercase() in KNOWN_COMPOUND_SURNAMES) return lastTwo
            val penultimateNorm = cleaned[cleaned.lastIndex - 1].lowercase().replace(".", "")
            if (penultimateNorm in SURNAME_PARTICLES) return lastTwo
        }
        return cleaned.last()
    }

    fun extractInitials(fullName: String, explicitLastName: String? = null): String {
        val firstToken = fullName.trim()
            .split(Regex("\\s+"))
            .firstOrNull { token -> token.any { it.isLetter() } }
        val firstChar = firstToken?.firstOrNull { it.isLetter() }
        val last = explicitLastName?.trim()?.takeIf { it.isNotBlank() } ?: extractLastName(fullName)
        val lastChar = last.firstOrNull { it.isLetter() }
        return when {
            firstChar != null && lastChar != null -> "$firstChar$lastChar".uppercase()
            firstChar != null -> firstToken.filter { it.isLetter() }.take(2).uppercase()
            else -> "US"
        }
    }
}

enum class BillCategory(val label: String) {
    HEALTHCARE("Healthcare"),
    TAXES_ECONOMY("Taxes & Economy"),
    TECH_PRIVACY("Tech & Privacy"),
    ENERGY("Energy"),
    DEFENSE("Defense"),
    CIVIL_RIGHTS("Civil Rights")
}

enum class DataSourceMode(val badgeLabel: String) {
    LIVE_CONGRESS_API("Live Congress.gov Feed"),
    LIVE_ROSTER_ROLLCALL("Live Roster · Roll Call Dataset"),
    BUILTIN_DATASET("Built-in Roll Call Dataset")
}

enum class AuditFilter(val label: String) {
    ALL("All"),
    MATCHES("Matches"),
    MISMATCHES("Mismatches"),
    HIGH_PRIORITY("High Priority")
}

enum class VoteViewMode {
    CARD_DECK,
    FULL_LIST
}

data class DistrictOffice(
    val city: String,
    val address: String,
    val suite: String? = null,
    val state: String = "",
    val zip: String = "",
    val phone: String? = null,
    val hours: String? = null
) {
    val formattedAddress: String
        get() = buildString {
            append(address)
            if (!suite.isNullOrBlank()) append(", $suite")
            if (city.isNotBlank()) append(", $city")
            if (state.isNotBlank()) append(", $state")
            if (zip.isNotBlank()) append(" $zip")
        }
}

data class LocalJurisdictionInfo(
    val municipalityName: String? = null,
    val countyName: String? = null,
    val stateSenateDistrict: String? = null,
    val stateHouseDistrict: String? = null,
    val schoolDistrict: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null
) {
    val hasAnyDetails: Boolean
        get() = !municipalityName.isNullOrBlank() ||
            !countyName.isNullOrBlank() ||
            !stateSenateDistrict.isNullOrBlank() ||
            !stateHouseDistrict.isNullOrBlank() ||
            !schoolDistrict.isNullOrBlank()
}

data class StateCivicResources(
    val stateCode: String,
    val stateName: String,
    val legislatureName: String,
    val legislatorFinderUrl: String,
    val governorUrl: String,
    val electionPortalUrl: String
)

data class StateLegislator(
    val id: String,
    val name: String,
    val party: Party,
    val partyLabel: String,
    val chamberLabel: String,
    val districtLabel: String,
    val photoUrl: String? = null,
    val email: String? = null,
    val phone: String? = null,
    val officeAddress: String? = null,
    val websiteUrl: String? = null
) {
    val initials: String
        get() = MemberNameFormatter.extractInitials(name).ifBlank { "SL" }
}

data class GeoPoint(
    val lat: Double,
    val lng: Double
)

data class DistrictGeoFeature(
    val districtNumber: Int,
    val label: String,
    val rings: List<List<GeoPoint>>,
    val centerLat: Double,
    val centerLng: Double
)

data class Representative(
    val bioguideId: String,
    val fullName: String,
    val chamber: Chamber,
    val party: Party,
    val stateCode: String,
    val district: Int? = null,
    val phone: String,
    val contactUrl: String,
    val officialUrl: String,
    val dcAddress: String? = null,
    val termStart: String? = null,
    val termEnd: String? = null,
    val stateRank: String? = null,
    val districtOffices: List<DistrictOffice> = emptyList(),
    val twitterHandle: String? = null,
    val facebookHandle: String? = null,
    val instagramHandle: String? = null,
    val lastName: String? = null
) {
    val photoUrl: String
        get() = "https://unitedstates.github.io/images/congress/225x275/$bioguideId.jpg"

    val displayLastName: String
        get() = lastName?.trim()?.takeIf { it.isNotBlank() }
            ?: MemberNameFormatter.extractLastName(fullName)

    val initials: String
        get() = MemberNameFormatter.extractInitials(fullName, lastName)

    val districtBadge: String
        get() = when (chamber) {
            Chamber.SENATE -> {
                val rank = stateRank?.replaceFirstChar { it.uppercase() }?.takeIf { it.isNotBlank() }
                if (rank != null) "$stateCode · $rank U.S. Senator" else "$stateCode · U.S. Senate"
            }
            Chamber.HOUSE -> if (district == null || district == 0) "$stateCode-AL · U.S. House" else "$stateCode-${district.toString().padStart(2, '0')} · U.S. House"
        }

    val shortTitleName: String
        get() = when (chamber) {
            Chamber.SENATE -> "Sen. $displayLastName"
            Chamber.HOUSE -> "Rep. $displayLastName"
        }
}

data class BillRecord(
    val id: String,
    val billNumber: String,
    val shortTitle: String,
    val category: BillCategory,
    val voteDate: String,
    val congressSession: String,
    val summary: String,
    val argumentFor: String,
    val argumentAgainst: String,
    val sponsorNote: String,
    val rollCallSummary: String,
    val houseRollCallUrl: String? = null,
    val senateRollCallUrl: String? = null,
    val recordedVotes: Map<String, RepVotePosition> = emptyMap()
) {
    /**
     * Returns ONLY the confirmed recorded roll-call vote (YEA or NAY) from official
     * House Clerk (clerk.house.gov) or U.S. Senate (senate.gov) roll-call records.
     * Never guesses from party affiliation or hashes; returns NO_RECORDED_VOTE whenever
     * a member did not vote, wasn't in that chamber, or wasn't yet in office.
     */
    fun resolveVoteFor(rep: Representative): RepVotePosition {
        return recordedVotes[rep.bioguideId] ?: RepVotePosition.NO_RECORDED_VOTE
    }
}

data class UserVote(
    val billId: String,
    val choice: VoteChoice,
    val isHighPriority: Boolean = false
)

data class BillComparison(
    val bill: BillRecord,
    val userChoice: VoteChoice,
    val isHighPriority: Boolean,
    val repPosition: RepVotePosition,
    val isMatch: Boolean
)

data class RepAlignmentResult(
    val rep: Representative,
    val alignmentPercent: Int?,
    val matchedCount: Int,
    val mismatchedCount: Int,
    val weightedMatchedPoints: Int,
    val weightedTotalPoints: Int,
    val comparisons: List<BillComparison>,
    val biggestMismatch: BillComparison?
)

data class SpotlightMismatch(
    val rep: Representative,
    val comparison: BillComparison
)

data class StateMeta(
    val code: String,
    val name: String,
    val fips: String,
    val districtCount: Int,
    val zipPrefixes: List<IntRange>
)

data class ResolvedLocation(
    val stateCode: String,
    val stateName: String,
    val district: Int,
    val availableDistricts: List<Int>,
    val lookupLabel: String,
    val isMultiDistrictZip: Boolean = false,
    val needsDistrictConfirmation: Boolean = false,
    val candidateDistricts: List<Int> = emptyList(),
    val localJurisdiction: LocalJurisdictionInfo? = null
) {
    val districtTag: String
        get() = if (district == 0 || availableDistricts.size <= 1) {
            "$stateCode-AL"
        } else {
            "$stateCode-${district.toString().padStart(2, '0')}"
        }
}
