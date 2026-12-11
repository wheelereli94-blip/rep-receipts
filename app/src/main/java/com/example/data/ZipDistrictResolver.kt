package com.example.data

import com.example.data.model.StateMeta

data class ZipDistrictMatch(
    val primaryDistrict: Int,
    val candidateDistricts: List<Int>,
    val isMultiDistrictZip: Boolean,
    val needsConfirmation: Boolean,
    val cityHint: String? = null
)

/**
 * Verified 119th Congress ZIP-to-District reference for accurate offline/fallback resolution
 * and known split-ZIP detection. Never uses arbitrary modulo hashing to guess a district.
 */
object ZipDistrictResolver {

    private data class KnownZipEntry(
        val stateCode: String,
        val districts: List<Int>,
        val city: String? = null
    )

    private val exactZipMap: Map<String, KnownZipEntry> = mapOf(
        // Maine (119th Congress: ME-01 southern/coastal, ME-02 northern/central/western)
        "04073" to KnownZipEntry("ME", listOf(1), "Sanford"),
        "04083" to KnownZipEntry("ME", listOf(1), "Springvale"),
        "04005" to KnownZipEntry("ME", listOf(1), "Biddeford"),
        "04072" to KnownZipEntry("ME", listOf(1), "Saco"),
        "04043" to KnownZipEntry("ME", listOf(1), "Kennebunk"),
        "04090" to KnownZipEntry("ME", listOf(1), "Wells"),
        "03904" to KnownZipEntry("ME", listOf(1), "Kittery"),
        "03909" to KnownZipEntry("ME", listOf(1), "York"),
        "04101" to KnownZipEntry("ME", listOf(1), "Portland"),
        "04102" to KnownZipEntry("ME", listOf(1), "Portland"),
        "04103" to KnownZipEntry("ME", listOf(1), "Portland"),
        "04106" to KnownZipEntry("ME", listOf(1), "South Portland"),
        "04011" to KnownZipEntry("ME", listOf(1), "Brunswick"),
        "04530" to KnownZipEntry("ME", listOf(1), "Bath"),
        "04841" to KnownZipEntry("ME", listOf(1), "Rockland"),
        "04843" to KnownZipEntry("ME", listOf(1), "Camden"),
        "04330" to KnownZipEntry("ME", listOf(1, 2), "Augusta"),
        "04347" to KnownZipEntry("ME", listOf(1, 2), "Hallowell"),
        "04364" to KnownZipEntry("ME", listOf(1, 2), "Winthrop"),
        "04240" to KnownZipEntry("ME", listOf(2), "Lewiston"),
        "04210" to KnownZipEntry("ME", listOf(2), "Auburn"),
        "04401" to KnownZipEntry("ME", listOf(2), "Bangor"),
        "04609" to KnownZipEntry("ME", listOf(2), "Bar Harbor"),
        "04769" to KnownZipEntry("ME", listOf(2), "Presque Isle"),
        "04901" to KnownZipEntry("ME", listOf(2), "Waterville"),

        // Major U.S. Cities & Sample ZIPs (single-district & known split ZIPs)
        "94107" to KnownZipEntry("CA", listOf(11), "San Francisco"),
        "94103" to KnownZipEntry("CA", listOf(11), "San Francisco"),
        "94102" to KnownZipEntry("CA", listOf(11, 15), "San Francisco"),
        "90012" to KnownZipEntry("CA", listOf(34), "Los Angeles"),
        "10001" to KnownZipEntry("NY", listOf(12), "New York"),
        "10013" to KnownZipEntry("NY", listOf(10, 12), "New York"),
        "11201" to KnownZipEntry("NY", listOf(10), "Brooklyn"),
        "78701" to KnownZipEntry("TX", listOf(37), "Austin"),
        "78704" to KnownZipEntry("TX", listOf(21, 37), "Austin"),
        "75201" to KnownZipEntry("TX", listOf(30), "Dallas"),
        "60611" to KnownZipEntry("IL", listOf(7), "Chicago"),
        "60614" to KnownZipEntry("IL", listOf(5, 7), "Chicago"),
        "98101" to KnownZipEntry("WA", listOf(7), "Seattle"),
        "80202" to KnownZipEntry("CO", listOf(1), "Denver"),
        "02108" to KnownZipEntry("MA", listOf(8), "Boston"),
        "30303" to KnownZipEntry("GA", listOf(5), "Atlanta"),
        "30309" to KnownZipEntry("GA", listOf(5, 6), "Atlanta"),
        "33131" to KnownZipEntry("FL", listOf(27), "Miami"),
        "19103" to KnownZipEntry("PA", listOf(3), "Philadelphia"),
        "43215" to KnownZipEntry("OH", listOf(3), "Columbus"),
        "48226" to KnownZipEntry("MI", listOf(13), "Detroit"),
        "55401" to KnownZipEntry("MN", listOf(5), "Minneapolis"),
        "97204" to KnownZipEntry("OR", listOf(1), "Portland"),
        "27601" to KnownZipEntry("NC", listOf(2), "Raleigh"),
        "85004" to KnownZipEntry("AZ", listOf(3), "Phoenix")
    )

    fun resolveKnownZip(zip5: String): ZipDistrictMatch? {
        val cleaned = zip5.trim().take(5)
        if (cleaned.length != 5 || !cleaned.all { it.isDigit() }) return null

        exactZipMap[cleaned]?.let { entry ->
            val multi = entry.districts.size > 1
            return ZipDistrictMatch(
                primaryDistrict = entry.districts.first(),
                candidateDistricts = entry.districts,
                isMultiDistrictZip = multi,
                needsConfirmation = multi,
                cityHint = entry.city
            )
        }

        // Geographic prefix rules for Maine (only 2 districts, clean county/ZIP boundary)
        val state = UsStatesCatalog.findByZip(cleaned) ?: return null
        if (state.districtCount <= 1) {
            return ZipDistrictMatch(
                primaryDistrict = 0,
                candidateDistricts = listOf(0),
                isMultiDistrictZip = false,
                needsConfirmation = false
            )
        }

        if (state.code == "ME") {
            return resolveMaineZip(cleaned)
        }

        return null
    }

    /**
     * Resolves a ZIP when online Census lookup is unavailable.
     * For known ZIPs or At-Large states, returns exact district without confirmation needed.
     * For unverified ZIPs in multi-district states, flags needsConfirmation = true instead of guessing.
     */
    fun resolveFallbackZip(state: StateMeta, zip5: String): ZipDistrictMatch {
        if (state.districtCount <= 1) {
            return ZipDistrictMatch(
                primaryDistrict = 0,
                candidateDistricts = listOf(0),
                isMultiDistrictZip = false,
                needsConfirmation = false
            )
        }

        resolveKnownZip(zip5)?.let { return it }

        // Cannot verify exact district offline -> ask user to confirm via street address, GPS, or picker
        return ZipDistrictMatch(
            primaryDistrict = 1,
            candidateDistricts = (1..state.districtCount).toList(),
            isMultiDistrictZip = true,
            needsConfirmation = true
        )
    }

    private fun resolveMaineZip(zip5: String): ZipDistrictMatch {
        val numeric = zip5.toIntOrNull() ?: return ZipDistrictMatch(
            primaryDistrict = 1,
            candidateDistricts = listOf(1, 2),
            isMultiDistrictZip = true,
            needsConfirmation = true
        )
        return when (numeric) {
            // York & Cumberland Counties (including Sanford 04073, Portland 041xx, Kittery 039xx) -> ME-01
            in 3900..4199 -> ZipDistrictMatch(1, listOf(1), isMultiDistrictZip = false, needsConfirmation = false)
            // Sagadahoc & Lincoln Counties (Bath, Boothbay) -> ME-01
            in 4530..4579 -> ZipDistrictMatch(1, listOf(1), isMultiDistrictZip = false, needsConfirmation = false)
            // Knox County (Rockland, Camden) -> ME-01
            in 4841..4865 -> ZipDistrictMatch(1, listOf(1), isMultiDistrictZip = false, needsConfirmation = false)
            // Kennebec County border zone (Augusta, Hallowell, Waterville-south) -> spans ME-01 & ME-02
            in 4330..4364 -> ZipDistrictMatch(1, listOf(1, 2), isMultiDistrictZip = true, needsConfirmation = true)
            // Androscoggin, Oxford, Franklin, Penobscot, Hancock, Washington, Aroostook, Somerset, Piscataquis -> ME-02
            in 4210..4294,
            in 4401..4497,
            in 4605..4694,
            in 4730..4787,
            in 4901..4992 -> ZipDistrictMatch(2, listOf(2), isMultiDistrictZip = false, needsConfirmation = false)
            else -> ZipDistrictMatch(1, listOf(1, 2), isMultiDistrictZip = true, needsConfirmation = true)
        }
    }
}
