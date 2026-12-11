package com.example.data

import android.content.Context
import com.example.BuildConfig
import com.example.data.model.BillRecord
import com.example.data.model.Chamber
import com.example.data.model.DataSourceMode
import com.example.data.model.DistrictGeoFeature
import com.example.data.model.DistrictOffice
import com.example.data.model.GeoPoint
import com.example.data.model.LocalJurisdictionInfo
import com.example.data.model.Party
import com.example.data.model.RepVotePosition
import com.example.data.model.Representative
import com.example.data.model.ResolvedLocation
import com.example.data.model.StateLegislator
import com.example.util.SafeUrlValidator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

data class CivicDataBundle(
    val legislators: List<Representative>,
    val bills: List<BillRecord>,
    val sourceMode: DataSourceMode,
    val liveRollCallNote: String? = null
)

private data class SocialHandles(
    val twitter: String? = null,
    val facebook: String? = null,
    val instagram: String? = null
)

class CivicApiService(context: Context) {

    private val cacheDir = File(context.cacheDir, "civic_cache").apply { mkdirs() }
    private val sixHoursMs = TimeUnit.HOURS.toMillis(6)

    private val client = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .build()

    @Volatile
    private var memoryBundle: CivicDataBundle? = null
    @Volatile
    private var memoryCachedAt: Long = 0L

    private val stateLegislatorCache = mutableMapOf<String, Pair<Long, List<StateLegislator>>>()
    private val stateDistrictGeoCache = mutableMapOf<String, Pair<Long, List<DistrictGeoFeature>>>()

    fun hasOpenStatesKey(): Boolean {
        val key = BuildConfig.OPENSTATES_API_KEY.trim()
        return key.isNotEmpty() && key != "OPTIONAL_OPENSTATES_API_KEY"
    }

    /**
     * Fetches real geographic Congressional District boundary polygons for a state directly from
     * the free, official U.S. Census Bureau TIGERweb Legislative MapServer (zero API key required).
     */
    suspend fun fetchStateDistrictGeoPolygons(
        stateFips: String,
        stateCode: String
    ): List<DistrictGeoFeature> = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        synchronized(stateDistrictGeoCache) {
            stateDistrictGeoCache[stateFips]?.let { (ts, cached) ->
                if (now - ts < sixHoursMs && cached.isNotEmpty()) return@withContext cached
            }
        }

        // Layer 0 = latest Congressional Districts (119th/120th), Layer 4 = 119th Congressional Districts fallback
        val urls = listOf(
            "https://tigerweb.geo.census.gov/arcgis/rest/services/TIGERweb/Legislative/MapServer/0/query" +
                "?where=STATE%3D%27$stateFips%27&outFields=BASENAME,NAME,INTPTLAT,INTPTLON&f=geojson&outSR=4326&geometryPrecision=3&maxAllowableOffset=0.015",
            "https://tigerweb.geo.census.gov/arcgis/rest/services/TIGERweb/Legislative/MapServer/4/query" +
                "?where=STATE%3D%27$stateFips%27&outFields=BASENAME,NAME,INTPTLAT,INTPTLON&f=geojson&outSR=4326&geometryPrecision=3&maxAllowableOffset=0.015"
        )

        var parsed: List<DistrictGeoFeature> = emptyList()
        for ((idx, url) in urls.withIndex()) {
            val json = fetchCachedJson(
                fileName = "tiger_cd_${stateFips}_v$idx.geojson",
                url = url,
                forceRefresh = false
            )
            if (!json.isNullOrBlank()) {
                val candidate = parseTigerGeoJson(json, stateCode)
                if (candidate.isNotEmpty()) {
                    parsed = candidate
                    break
                }
            }
        }

        if (parsed.isNotEmpty()) {
            synchronized(stateDistrictGeoCache) {
                stateDistrictGeoCache[stateFips] = now to parsed
            }
        }
        parsed
    }

    private fun parseTigerGeoJson(jsonText: String, stateCode: String): List<DistrictGeoFeature> {
        return try {
            val features = JSONObject(jsonText).optJSONArray("features") ?: return emptyList()
            val result = ArrayList<DistrictGeoFeature>(features.length())
            for (i in 0 until features.length()) {
                val feat = features.optJSONObject(i) ?: continue
                val props = feat.optJSONObject("properties") ?: continue
                val geom = feat.optJSONObject("geometry") ?: continue

                val baseName = props.optString("BASENAME").trim()
                val rawName = props.optString("NAME").trim()
                val digits = baseName.filter { it.isDigit() }
                    .ifBlank { rawName.filter { it.isDigit() } }
                val districtNum = digits.toIntOrNull() ?: 0
                // Skip non-district water/undefined placeholders (e.g. ZZ / 98 / 99)
                if (districtNum >= 98) continue

                val label = if (districtNum == 0) {
                    "$stateCode-AL"
                } else {
                    "$stateCode-${districtNum.toString().padStart(2, '0')}"
                }

                val geomType = geom.optString("type")
                val coords = geom.optJSONArray("coordinates") ?: continue
                val rings = ArrayList<List<GeoPoint>>()

                when (geomType) {
                    "Polygon" -> {
                        val outerRing = coords.optJSONArray(0)
                        parseGeoRing(outerRing)?.let { rings.add(it) }
                    }
                    "MultiPolygon" -> {
                        for (p in 0 until coords.length()) {
                            val poly = coords.optJSONArray(p) ?: continue
                            val outerRing = poly.optJSONArray(0)
                            parseGeoRing(outerRing)?.let { rings.add(it) }
                        }
                    }
                }
                if (rings.isEmpty()) continue

                val intPtLat = props.optString("INTPTLAT").toDoubleOrNull()
                val intPtLon = props.optString("INTPTLON").toDoubleOrNull()
                val largestRing = rings.maxByOrNull { it.size } ?: rings.first()
                val centerLat = intPtLat ?: largestRing.map { it.lat }.average()
                val centerLng = intPtLon ?: largestRing.map { it.lng }.average()

                result.add(
                    DistrictGeoFeature(
                        districtNumber = districtNum,
                        label = label,
                        rings = rings,
                        centerLat = centerLat,
                        centerLng = centerLng
                    )
                )
            }
            result.sortedBy { it.districtNumber }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun parseGeoRing(ringArray: JSONArray?): List<GeoPoint>? {
        if (ringArray == null || ringArray.length() < 3) return null
        val total = ringArray.length()
        val step = (total / 180).coerceAtLeast(1)
        val points = ArrayList<GeoPoint>(minOf(total, 185))
        var i = 0
        while (i < total) {
            val pair = ringArray.optJSONArray(i)
            if (pair != null && pair.length() >= 2) {
                val lng = pair.optDouble(0, Double.NaN)
                val lat = pair.optDouble(1, Double.NaN)
                if (!lat.isNaN() && !lng.isNaN()) {
                    points.add(GeoPoint(lat = lat, lng = lng))
                }
            }
            i += step
        }
        return if (points.size >= 3) points else null
    }

    suspend fun fetchStateLegislators(latitude: Double, longitude: Double): List<StateLegislator> =
        withContext(Dispatchers.IO) {
            val apiKey = BuildConfig.OPENSTATES_API_KEY.trim()
            if (apiKey.isEmpty() || apiKey == "OPTIONAL_OPENSTATES_API_KEY") {
                return@withContext emptyList()
            }
            val cacheKey = String.format(java.util.Locale.US, "%.3f,%.3f", latitude, longitude)
            val now = System.currentTimeMillis()
            synchronized(stateLegislatorCache) {
                stateLegislatorCache[cacheKey]?.let { (ts, cached) ->
                    if (now - ts < sixHoursMs) return@withContext cached
                }
            }

            val fetched = try {
                val url = String.format(
                    java.util.Locale.US,
                    "https://v3.openstates.org/people.geo?lat=%.5f&lng=%.5f&include=offices&include=links",
                    latitude,
                    longitude
                )
                val request = Request.Builder()
                    .url(url)
                    .header("X-API-KEY", apiKey)
                    .header("User-Agent", "RepReceipts-Android/1.0")
                    .build()

                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) return@use emptyList()
                    val body = response.body?.string() ?: return@use emptyList()
                    parseOpenStatesPeopleJson(body)
                }
            } catch (_: Exception) {
                emptyList()
            }

            if (fetched.isNotEmpty()) {
                synchronized(stateLegislatorCache) {
                    stateLegislatorCache[cacheKey] = now to fetched
                }
            }
            fetched
        }

    private fun parseOpenStatesPeopleJson(jsonText: String): List<StateLegislator> {
        return try {
            val results = JSONObject(jsonText).optJSONArray("results") ?: return emptyList()
            val list = ArrayList<StateLegislator>(results.length())
            for (i in 0 until results.length()) {
                val obj = results.optJSONObject(i) ?: continue
                val role = obj.optJSONObject("current_role") ?: continue
                val orgClassification = role.optString("org_classification").lowercase()
                // Keep state legislative chambers (upper/lower); federal Congress is already shown above
                if (orgClassification != "upper" && orgClassification != "lower" && orgClassification != "legislature") {
                    continue
                }
                val id = obj.optString("id").ifBlank { "state_leg_$i" }
                val name = obj.optString("name").trim()
                if (name.isBlank()) continue

                val rawParty = obj.optString("party").trim()
                val party = when {
                    rawParty.contains("Democrat", ignoreCase = true) -> Party.DEMOCRAT
                    rawParty.contains("Republican", ignoreCase = true) -> Party.REPUBLICAN
                    else -> Party.INDEPENDENT
                }
                val title = role.optString("title").trim().ifBlank {
                    if (orgClassification == "upper") "State Senator" else "State Representative"
                }
                val district = role.optString("district").trim()
                val districtLabel = if (district.isNotBlank()) "District $district" else "Statewide"

                val photoUrl = SafeUrlValidator.sanitizePublicHttpsUrl(obj.optString("image"))
                val email = obj.optString("email").trim().takeIf { it.contains("@") }

                var phone: String? = null
                var officeAddress: String? = null
                val offices = obj.optJSONArray("offices")
                if (offices != null) {
                    for (j in 0 until offices.length()) {
                        val office = offices.optJSONObject(j) ?: continue
                        val voice = office.optString("voice").trim().takeIf { it.isNotBlank() }
                        val addr = office.optString("address").trim().takeIf { it.isNotBlank() }
                        if (phone == null && voice != null) phone = voice
                        if (officeAddress == null && addr != null) officeAddress = addr
                    }
                }

                var websiteUrl: String? = SafeUrlValidator.sanitizePublicHttpsUrl(obj.optString("openstates_url"))
                val links = obj.optJSONArray("links")
                if (links != null) {
                    for (j in 0 until links.length()) {
                        val candidate = SafeUrlValidator.sanitizePublicHttpsUrl(
                            links.optJSONObject(j)?.optString("url")
                        )
                        if (candidate != null) {
                            websiteUrl = candidate
                            break
                        }
                    }
                }

                list.add(
                    StateLegislator(
                        id = id,
                        name = name,
                        party = party,
                        partyLabel = rawParty.ifBlank { party.label },
                        chamberLabel = title,
                        districtLabel = districtLabel,
                        photoUrl = photoUrl,
                        email = email,
                        phone = phone,
                        officeAddress = officeAddress,
                        websiteUrl = websiteUrl
                    )
                )
            }
            list
        } catch (_: Exception) {
            emptyList()
        }
    }

    suspend fun loadCivicData(forceRefresh: Boolean = false): CivicDataBundle = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val cached = memoryBundle
        if (!forceRefresh && cached != null && (now - memoryCachedAt) < sixHoursMs) {
            return@withContext cached
        }

        val liveLegislators = fetchLiveLegislators(forceRefresh)
        val districtOfficesByBioguide = fetchDistrictOffices(forceRefresh)
        val socialsByBioguide = fetchSocialMedia(forceRefresh)

        val baseLegislators = if (liveLegislators.size >= 100) {
            liveLegislators
        } else {
            FallbackLegislatorsDataset.allLegislators
        }

        val enrichedLegislators = baseLegislators.map { rep ->
            val offices = districtOfficesByBioguide[rep.bioguideId].orEmpty()
            val social = socialsByBioguide[rep.bioguideId]
            rep.copy(
                districtOffices = offices.ifEmpty { rep.districtOffices },
                twitterHandle = social?.twitter ?: rep.twitterHandle,
                facebookHandle = social?.facebook ?: rep.facebookHandle,
                instagramHandle = social?.instagram ?: rep.instagramHandle
            )
        }

        val congressKey = BuildConfig.CONGRESS_API_KEY.trim()
        val hasValidCongressKey = congressKey.isNotEmpty() && congressKey != "OPTIONAL_CONGRESS_API_KEY"

        var sourceMode = if (liveLegislators.size >= 100) {
            DataSourceMode.LIVE_ROSTER_ROLLCALL
        } else {
            DataSourceMode.BUILTIN_DATASET
        }
        var liveNote: String? = null

        if (hasValidCongressKey) {
            val houseVotesCount = fetchCongressHouseVoteCount(congressKey)
            val senateVotesCount = fetchSenateLisVoteCount()
            if (houseVotesCount > 0 || senateVotesCount > 0) {
                sourceMode = DataSourceMode.LIVE_CONGRESS_API
                liveNote = buildString {
                    append("Synced ")
                    if (houseVotesCount > 0) append("$houseVotesCount House")
                    if (houseVotesCount > 0 && senateVotesCount > 0) append(" & ")
                    if (senateVotesCount > 0) append("$senateVotesCount Senate")
                    append(" recent roll-call records")
                }
            }
        }

        val verifiedBills = if (forceRefresh || FallbackBillsDataset.bills.any { it.recordedVotes.isEmpty() }) {
            refreshOfficialRollCalls(FallbackBillsDataset.bills, forceRefresh)
        } else {
            FallbackBillsDataset.bills
        }

        val bundle = CivicDataBundle(
            legislators = enrichedLegislators,
            bills = verifiedBills,
            sourceMode = sourceMode,
            liveRollCallNote = liveNote
        )
        memoryBundle = bundle
        memoryCachedAt = now
        bundle
    }

    /**
     * Resolves a 5-digit U.S. ZIP code or full street address to Congressional District
     * AND live local/state jurisdictions (County, Town/City, State Senate, State House, School District)
     * via the free U.S. Census Bureau Geocoder API.
     */
    suspend fun lookupAddressOrZip(rawQuery: String): Result<ResolvedLocation> = withContext(Dispatchers.IO) {
        val query = rawQuery.trim()
        if (query.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Enter a 5-digit ZIP code or street address."))
        }

        // Fast path: pure 5-digit ZIP code -> enrich with free Zippopotam + Census coordinate geographies + TIGERweb split-ZIP check
        val zipRegex = Regex("^\\d{5}(-\\d{4})?$")
        if (zipRegex.matches(query)) {
            val zip5 = query.take(5)
            val state = UsStatesCatalog.findByZip(zip5)
                ?: return@withContext Result.failure(IllegalArgumentException("ZIP code $zip5 was not recognized as a 50-state U.S. ZIP."))

            val enrichedZipLocation = queryZipWithCensusGeographies(zip5, state)
            if (enrichedZipLocation != null) {
                return@withContext Result.success(enrichedZipLocation)
            }

            return@withContext Result.success(buildFallbackZipLocation(zip5, state))
        }

        // Full street address path -> U.S. Census Bureau Geocoder API (layers=all for local + state + federal)
        val censusResult = queryCensusGeocoderAddress(query)
        if (censusResult != null) {
            return@withContext Result.success(censusResult)
        }

        // Graceful fallback: embedded 5-digit ZIP code or state abbreviation/name
        val embeddedZip = Regex("\\b(\\d{5})\\b").find(query)?.groupValues?.getOrNull(1)
        if (embeddedZip != null) {
            val state = UsStatesCatalog.findByZip(embeddedZip)
            if (state != null) {
                val enriched = queryZipWithCensusGeographies(embeddedZip, state)
                if (enriched != null) return@withContext Result.success(enriched)
                return@withContext Result.success(buildFallbackZipLocation(embeddedZip, state))
            }
        }

        val stateMatch = UsStatesCatalog.allStates.firstOrNull { state ->
            query.equals(state.name, ignoreCase = true) ||
                query.equals(state.code, ignoreCase = true) ||
                Regex("\\b${state.code}\\b", RegexOption.IGNORE_CASE).containsMatchIn(query)
        }
        if (stateMatch != null) {
            val districts = if (stateMatch.districtCount <= 1) listOf(0) else (1..stateMatch.districtCount).toList()
            val needsConfirm = stateMatch.districtCount > 1
            return@withContext Result.success(
                ResolvedLocation(
                    stateCode = stateMatch.code,
                    stateName = stateMatch.name,
                    district = districts.first(),
                    availableDistricts = districts,
                    lookupLabel = stateMatch.name,
                    isMultiDistrictZip = needsConfirm,
                    needsDistrictConfirmation = needsConfirm,
                    candidateDistricts = if (needsConfirm) districts else emptyList()
                )
            )
        }

        Result.failure(
            IllegalArgumentException("Couldn't match that address. Try a full street address with city & state, a 5-digit ZIP code, or select your state below.")
        )
    }

    private fun buildFallbackZipLocation(
        zip5: String,
        state: com.example.data.model.StateMeta,
        cityOverride: String? = null,
        lat: Double? = null,
        lng: Double? = null
    ): ResolvedLocation {
        val districts = if (state.districtCount <= 1) listOf(0) else (1..state.districtCount).toList()
        val match = ZipDistrictResolver.resolveFallbackZip(state, zip5)
        val city = cityOverride ?: match.cityHint
        val label = if (!city.isNullOrBlank()) "$city, ${state.code} $zip5" else "ZIP $zip5 · ${state.name}"
        val jurisdiction = if (!city.isNullOrBlank() || (lat != null && lng != null)) {
            LocalJurisdictionInfo(
                municipalityName = city,
                latitude = lat,
                longitude = lng
            )
        } else null

        return ResolvedLocation(
            stateCode = state.code,
            stateName = state.name,
            district = match.primaryDistrict,
            availableDistricts = districts,
            lookupLabel = label,
            isMultiDistrictZip = match.isMultiDistrictZip,
            needsDistrictConfirmation = match.needsConfirmation,
            candidateDistricts = if (match.needsConfirmation) match.candidateDistricts else emptyList(),
            localJurisdiction = jurisdiction
        )
    }

    /**
     * Resolves device coordinates directly via the official U.S. Census Bureau Geocoder
     * into Federal District, Town/City, County, State Senate/House, and School District.
     */
    suspend fun lookupCoordinates(latitude: Double, longitude: Double): Result<ResolvedLocation> =
        withContext(Dispatchers.IO) {
            try {
                val coordUrl = String.format(
                    java.util.Locale.US,
                    "https://geocoding.geo.census.gov/geocoder/geographies/coordinates?x=%.5f&y=%.5f&benchmark=Public_AR_Current&vintage=Current_Current&layers=all&format=json",
                    longitude,
                    latitude
                )
                val request = Request.Builder()
                    .url(coordUrl)
                    .header("User-Agent", "RepReceipts-Android/1.0")
                    .build()

                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        return@withContext Result.failure(IllegalStateException("Census location service unavailable."))
                    }
                    val body = response.body?.string()
                        ?: return@withContext Result.failure(IllegalStateException("Empty location response."))
                    val geographies = JSONObject(body)
                        .optJSONObject("result")
                        ?.optJSONObject("geographies")
                        ?: return@withContext Result.failure(IllegalArgumentException("Location appears to be outside U.S. districts."))

                    val resolved = parseResolvedLocationFromGeographies(
                        geographies = geographies,
                        lookupLabel = "Current Location",
                        isMultiDistrictZip = false,
                        needsDistrictConfirmation = false,
                        candidateDistricts = emptyList(),
                        fallbackMunicipality = null,
                        lat = latitude,
                        lng = longitude
                    ) ?: return@withContext Result.failure(IllegalArgumentException("Could not match your location to a U.S. Congressional District."))

                    val friendlyLabel = listOfNotNull(
                        resolved.localJurisdiction?.municipalityName,
                        resolved.stateCode
                    ).joinToString(", ").ifBlank { resolved.stateName }

                    Result.success(resolved.copy(lookupLabel = friendlyLabel))
                }
            } catch (_: Exception) {
                Result.failure(IllegalStateException("Unable to look up current location. Try entering a ZIP code."))
            }
        }

    private fun queryZipWithCensusGeographies(zip5: String, fallbackState: com.example.data.model.StateMeta): ResolvedLocation? {
        return try {
            val knownMatch = ZipDistrictResolver.resolveKnownZip(zip5)
            val zipRequest = Request.Builder()
                .url("https://api.zippopotam.us/us/$zip5")
                .header("User-Agent", "RepReceipts-Android/1.0")
                .build()
            val (cityName, lat, lng) = client.newCall(zipRequest).execute().use { resp ->
                if (!resp.isSuccessful) return null
                val body = resp.body?.string() ?: return null
                val json = JSONObject(body)
                val place = json.optJSONArray("places")?.optJSONObject(0) ?: return null
                Triple(
                    place.optString("place name", "").takeIf { it.isNotBlank() },
                    place.optString("latitude", "").toDoubleOrNull(),
                    place.optString("longitude", "").toDoubleOrNull()
                )
            }
            if (lat == null || lng == null) return null

            val coordUrl = "https://geocoding.geo.census.gov/geocoder/geographies/coordinates" +
                "?x=$lng&y=$lat&benchmark=Public_AR_Current&vintage=Current_Current&layers=all&format=json"
            val coordRequest = Request.Builder()
                .url(coordUrl)
                .header("User-Agent", "RepReceipts-Android/1.0")
                .build()

            client.newCall(coordRequest).execute().use { response ->
                if (!response.isSuccessful) {
                    return buildFallbackZipLocation(zip5, fallbackState, cityOverride = cityName, lat = lat, lng = lng)
                }
                val body = response.body?.string() ?: return null
                val geographies = JSONObject(body)
                    .optJSONObject("result")
                    ?.optJSONObject("geographies") ?: return null

                val parsed = parseResolvedLocationFromGeographies(
                    geographies = geographies,
                    lookupLabel = if (cityName != null) "$cityName, ${fallbackState.code} $zip5" else "ZIP $zip5 · ${fallbackState.name}",
                    isMultiDistrictZip = false,
                    needsDistrictConfirmation = false,
                    candidateDistricts = emptyList(),
                    fallbackMunicipality = cityName,
                    lat = lat,
                    lng = lng
                ) ?: return null

                // Check whether this ZIP spans multiple Congressional Districts via Census TIGERweb
                val stateMeta = UsStatesCatalog.findByCode(parsed.stateCode) ?: fallbackState
                if (stateMeta.districtCount <= 1) {
                    return parsed.copy(isMultiDistrictZip = false, needsDistrictConfirmation = false, candidateDistricts = emptyList())
                }

                val intersectingDistricts = queryIntersectingDistrictsAroundZip(
                    stateFips = stateMeta.fips,
                    lat = lat,
                    lng = lng
                )

                val combinedCandidates = when {
                    knownMatch?.isMultiDistrictZip == true -> (knownMatch.candidateDistricts + parsed.district).distinct().sorted()
                    intersectingDistricts.size > 1 -> (intersectingDistricts + parsed.district).distinct().sorted()
                    else -> emptyList()
                }
                val spansMultiple = combinedCandidates.size > 1

                parsed.copy(
                    isMultiDistrictZip = spansMultiple,
                    needsDistrictConfirmation = spansMultiple,
                    candidateDistricts = combinedCandidates
                )
            }
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Queries the free U.S. Census TIGERweb Legislative MapServer with a ~5 km bounding box
     * around the ZIP centroid to detect whether the ZIP straddles a Congressional District line.
     */
    private fun queryIntersectingDistrictsAroundZip(
        stateFips: String,
        lat: Double,
        lng: Double
    ): List<Int> {
        return try {
            val delta = 0.035 // ~3.5–4 km radius around ZIP centroid
            val geom = String.format(
                java.util.Locale.US,
                "%.4f,%.4f,%.4f,%.4f",
                lng - delta,
                lat - delta,
                lng + delta,
                lat + delta
            )
            val url = "https://tigerweb.geo.census.gov/arcgis/rest/services/TIGERweb/Legislative/MapServer/0/query" +
                "?where=STATE%3D%27$stateFips%27&geometry=$geom&geometryType=esriGeometryEnvelope&inSR=4326" +
                "&spatialRel=esriSpatialRelIntersects&outFields=BASENAME,NAME&returnGeometry=false&f=json"
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", "RepReceipts-Android/1.0")
                .build()
            client.newCall(request).execute().use { resp ->
                if (!resp.isSuccessful) return emptyList()
                val body = resp.body?.string() ?: return emptyList()
                val features = JSONObject(body).optJSONArray("features") ?: return emptyList()
                val found = mutableSetOf<Int>()
                for (i in 0 until features.length()) {
                    val attrs = features.optJSONObject(i)?.optJSONObject("attributes") ?: continue
                    val digits = attrs.optString("BASENAME").filter { it.isDigit() }
                        .ifBlank { attrs.optString("NAME").filter { it.isDigit() } }
                    val num = digits.toIntOrNull() ?: continue
                    if (num in 1..97) found.add(num)
                }
                found.sorted()
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun queryCensusGeocoderAddress(address: String): ResolvedLocation? {
        return try {
            val encoded = URLEncoder.encode(address, "UTF-8")
            val url = "https://geocoding.geo.census.gov/geocoder/geographies/onelineaddress" +
                "?address=$encoded&benchmark=Public_AR_Current&vintage=Current_Current&layers=all&format=json"
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", "RepReceipts-Android/1.0")
                .build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return null
                val body = response.body?.string() ?: return null
                val root = JSONObject(body)
                val matches = root.optJSONObject("result")?.optJSONArray("addressMatches") ?: return null
                if (matches.length() == 0) return null
                val first = matches.getJSONObject(0)
                val matchedAddress = first.optString("matchedAddress", address)
                val coords = first.optJSONObject("coordinates")
                val lat = coords?.optDouble("y")?.takeIf { !it.isNaN() }
                val lng = coords?.optDouble("x")?.takeIf { !it.isNaN() }
                val geographies = first.optJSONObject("geographies") ?: return null

                parseResolvedLocationFromGeographies(
                    geographies = geographies,
                    lookupLabel = matchedAddress,
                    isMultiDistrictZip = false,
                    needsDistrictConfirmation = false,
                    candidateDistricts = emptyList(),
                    fallbackMunicipality = null,
                    lat = lat,
                    lng = lng
                )
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun parseResolvedLocationFromGeographies(
        geographies: JSONObject,
        lookupLabel: String,
        isMultiDistrictZip: Boolean,
        needsDistrictConfirmation: Boolean,
        candidateDistricts: List<Int>,
        fallbackMunicipality: String?,
        lat: Double?,
        lng: Double?
    ): ResolvedLocation? {
        var districtObj: JSONObject? = null
        var countyName: String? = null
        var municipalityName: String? = null
        var stateSenateDistrict: String? = null
        var stateHouseDistrict: String? = null
        var schoolDistrict: String? = null

        val keys = geographies.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            val arr = geographies.optJSONArray(key)
            if (arr == null || arr.length() == 0) continue
            val firstObj = arr.optJSONObject(0) ?: continue
            val nameVal = firstObj.optString("NAME", "").trim().takeIf { it.isNotBlank() }

            when {
                key.contains("Congressional District", ignoreCase = true) && districtObj == null -> {
                    districtObj = firstObj
                }
                key.equals("Counties", ignoreCase = true) && countyName == null -> {
                    countyName = nameVal
                }
                (key.contains("Incorporated Places", ignoreCase = true) ||
                    key.contains("County Subdivisions", ignoreCase = true) ||
                    key.contains("Census Designated Places", ignoreCase = true)) && municipalityName == null -> {
                    if (nameVal != null && !nameVal.contains("not defined", ignoreCase = true)) {
                        municipalityName = nameVal
                    }
                }
                key.contains("State Legislative Districts - Upper", ignoreCase = true) && stateSenateDistrict == null -> {
                    stateSenateDistrict = nameVal
                }
                key.contains("State Legislative Districts - Lower", ignoreCase = true) && stateHouseDistrict == null -> {
                    stateHouseDistrict = nameVal
                }
                key.contains("School Districts", ignoreCase = true) && schoolDistrict == null -> {
                    schoolDistrict = nameVal
                }
            }
        }

        if (districtObj == null) return null

        val stateFips = districtObj.optString("STATE", "")
        val stateMeta = UsStatesCatalog.findByFips(stateFips) ?: return null
        val rawCd = districtObj.optString("CD119")
            .ifBlank { districtObj.optString("CD118") }
            .ifBlank { districtObj.optString("BASENAME") }
        val parsedDistrict = rawCd.filter { it.isDigit() }.toIntOrNull()
            ?: if (stateMeta.districtCount <= 1) 0 else 1

        val districts = if (stateMeta.districtCount <= 1) listOf(0) else (1..stateMeta.districtCount).toList()
        val localInfo = LocalJurisdictionInfo(
            municipalityName = municipalityName ?: fallbackMunicipality,
            countyName = countyName,
            stateSenateDistrict = stateSenateDistrict,
            stateHouseDistrict = stateHouseDistrict,
            schoolDistrict = schoolDistrict,
            latitude = lat,
            longitude = lng
        )

        return ResolvedLocation(
            stateCode = stateMeta.code,
            stateName = stateMeta.name,
            district = if (stateMeta.districtCount <= 1) 0 else parsedDistrict.coerceIn(1, stateMeta.districtCount),
            availableDistricts = districts,
            lookupLabel = lookupLabel,
            isMultiDistrictZip = isMultiDistrictZip,
            needsDistrictConfirmation = needsDistrictConfirmation,
            candidateDistricts = candidateDistricts,
            localJurisdiction = localInfo.takeIf { it.hasAnyDetails }
        )
    }

    private fun fetchCachedJson(fileName: String, url: String, forceRefresh: Boolean): String? {
        val cacheFile = File(cacheDir, fileName)
        val now = System.currentTimeMillis()

        if (!forceRefresh && cacheFile.exists() && (now - cacheFile.lastModified()) < sixHoursMs) {
            runCatching { cacheFile.readText() }.getOrNull()?.let { return it }
        }

        return try {
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", "RepReceipts-Android/1.0")
                .build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return runCatching { if (cacheFile.exists()) cacheFile.readText() else null }.getOrNull()
                }
                val body = response.body?.string() ?: return null
                runCatching { cacheFile.writeText(body) }
                body
            }
        } catch (_: Exception) {
            runCatching { if (cacheFile.exists()) cacheFile.readText() else null }.getOrNull()
        }
    }

    private fun fetchLiveLegislators(forceRefresh: Boolean): List<Representative> {
        val jsonText = fetchCachedJson(
            fileName = "legislators_current.json",
            url = "https://unitedstates.github.io/congress-legislators/legislators-current.json",
            forceRefresh = forceRefresh
        ) ?: return emptyList()
        return parseLegislatorsJson(jsonText)
    }

    private fun fetchDistrictOffices(forceRefresh: Boolean): Map<String, List<DistrictOffice>> {
        val jsonText = fetchCachedJson(
            fileName = "legislators_district_offices.json",
            url = "https://unitedstates.github.io/congress-legislators/legislators-district-offices.json",
            forceRefresh = forceRefresh
        ) ?: return emptyMap()
        return parseDistrictOfficesJson(jsonText)
    }

    private fun fetchSocialMedia(forceRefresh: Boolean): Map<String, SocialHandles> {
        val jsonText = fetchCachedJson(
            fileName = "legislators_social_media.json",
            url = "https://unitedstates.github.io/congress-legislators/legislators-social-media.json",
            forceRefresh = forceRefresh
        ) ?: return emptyMap()
        return parseSocialMediaJson(jsonText)
    }

    private fun parseLegislatorsJson(jsonText: String): List<Representative> {
        return try {
            val array = JSONArray(jsonText)
            val result = ArrayList<Representative>(array.length())
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                val bioguide = obj.optJSONObject("id")?.optString("bioguide").orEmpty()
                if (bioguide.isBlank()) continue
                val nameObj = obj.optJSONObject("name") ?: continue
                val lastName = nameObj.optString("last").trim().takeIf { it.isNotBlank() }
                val fullName = nameObj.optString("official_full").ifBlank {
                    "${nameObj.optString("first")} ${nameObj.optString("last")}".trim()
                }
                val terms = obj.optJSONArray("terms") ?: continue
                if (terms.length() == 0) continue
                val latestTerm = terms.getJSONObject(terms.length() - 1)
                val type = latestTerm.optString("type")
                val chamber = when (type) {
                    "sen" -> Chamber.SENATE
                    "rep" -> Chamber.HOUSE
                    else -> continue
                }
                val state = latestTerm.optString("state").uppercase()
                if (UsStatesCatalog.findByCode(state) == null) continue
                val party = when (latestTerm.optString("party").lowercase()) {
                    "democrat" -> Party.DEMOCRAT
                    "republican" -> Party.REPUBLICAN
                    else -> Party.INDEPENDENT
                }
                val district = if (chamber == Chamber.HOUSE) {
                    latestTerm.optInt("district", 0)
                } else {
                    null
                }
                val phone = latestTerm.optString("phone").ifBlank { "(202) 224-3121" }
                val rawOfficialUrl = latestTerm.optString("url")
                val fallbackChamberUrl = if (chamber == Chamber.SENATE) "https://www.senate.gov" else "https://www.house.gov"
                val officialUrl = SafeUrlValidator.sanitizePublicHttpsUrl(rawOfficialUrl) ?: fallbackChamberUrl
                val contactUrl = SafeUrlValidator.sanitizePublicHttpsUrl(latestTerm.optString("contact_form"))
                    ?: officialUrl
                val dcAddress = latestTerm.optString("address").takeIf { it.isNotBlank() }
                val termStart = latestTerm.optString("start").takeIf { it.isNotBlank() }
                val termEnd = latestTerm.optString("end").takeIf { it.isNotBlank() }
                val stateRank = latestTerm.optString("state_rank").takeIf { it.isNotBlank() }

                result.add(
                    Representative(
                        bioguideId = bioguide,
                        fullName = fullName,
                        chamber = chamber,
                        party = party,
                        stateCode = state,
                        district = district,
                        phone = phone,
                        contactUrl = contactUrl,
                        officialUrl = officialUrl,
                        dcAddress = dcAddress,
                        termStart = termStart,
                        termEnd = termEnd,
                        stateRank = stateRank,
                        lastName = lastName
                    )
                )
            }
            result
        } catch (_: Exception) {
            emptyList()
        }
    }

    /**
     * Fetches official recorded roll-call XML directly from clerk.house.gov and senate.gov
     * (with disk cache) and merges confirmed YEA/NAY entries by Bioguide ID.
     */
    private fun refreshOfficialRollCalls(
        bills: List<BillRecord>,
        forceRefresh: Boolean
    ): List<BillRecord> {
        val lisToBioguide = loadLisToBioguideMap(forceRefresh)
        return bills.map { bill ->
            val merged = HashMap(bill.recordedVotes)

            bill.houseRollCallUrl?.let { url ->
                val xml = fetchCachedJson("roll_house_${bill.id}.xml", url, forceRefresh)
                if (!xml.isNullOrBlank()) {
                    merged.putAll(parseHouseClerkRollCallXml(xml))
                }
            }

            if (bill.senateRollCallUrl != null && lisToBioguide.isNotEmpty()) {
                val xml = fetchCachedJson("roll_senate_${bill.id}.xml", bill.senateRollCallUrl, forceRefresh)
                if (!xml.isNullOrBlank()) {
                    merged.putAll(parseSenateLisRollCallXml(xml, lisToBioguide))
                }
            }

            bill.copy(recordedVotes = merged)
        }
    }

    private fun loadLisToBioguideMap(forceRefresh: Boolean): Map<String, String> {
        val jsonText = fetchCachedJson(
            fileName = "legislators_current.json",
            url = "https://unitedstates.github.io/congress-legislators/legislators-current.json",
            forceRefresh = forceRefresh
        ) ?: return emptyMap()
        return try {
            val array = JSONArray(jsonText)
            val map = HashMap<String, String>()
            for (i in 0 until array.length()) {
                val ids = array.optJSONObject(i)?.optJSONObject("id") ?: continue
                val lis = ids.optString("lis").trim()
                val bio = ids.optString("bioguide").trim()
                if (lis.isNotEmpty() && bio.isNotEmpty()) {
                    map[lis] = bio
                }
            }
            map
        } catch (_: Exception) {
            emptyMap()
        }
    }

    private fun parseHouseClerkRollCallXml(xml: String): Map<String, RepVotePosition> {
        val map = HashMap<String, RepVotePosition>()
        val pattern = Regex(
            "<recorded-vote>.*?name-id=\"([A-Z]\\d{6})\".*?<vote>([^<]+)</vote>.*?</recorded-vote>",
            setOf(RegexOption.DOT_MATCHES_ALL)
        )
        for (match in pattern.findAll(xml)) {
            val bioguide = match.groupValues[1].trim()
            val voteText = match.groupValues[2].trim()
            when (voteText) {
                "Yea", "Aye" -> map[bioguide] = RepVotePosition.YEA
                "Nay", "No" -> map[bioguide] = RepVotePosition.NAY
            }
        }
        return map
    }

    private fun parseSenateLisRollCallXml(
        xml: String,
        lisToBioguide: Map<String, String>
    ): Map<String, RepVotePosition> {
        val map = HashMap<String, RepVotePosition>()
        val memberBlockPattern = Regex("<member>(.*?)</member>", setOf(RegexOption.DOT_MATCHES_ALL))
        val lisPattern = Regex("<lis_member_id>([^<]+)</lis_member_id>")
        val votePattern = Regex("<vote_cast>([^<]+)</vote_cast>")
        for (block in memberBlockPattern.findAll(xml)) {
            val inner = block.groupValues[1]
            val lis = lisPattern.find(inner)?.groupValues?.getOrNull(1)?.trim() ?: continue
            val bioguide = lisToBioguide[lis] ?: continue
            val voteText = votePattern.find(inner)?.groupValues?.getOrNull(1)?.trim() ?: continue
            when (voteText) {
                "Yea" -> map[bioguide] = RepVotePosition.YEA
                "Nay" -> map[bioguide] = RepVotePosition.NAY
            }
        }
        return map
    }

    private fun parseDistrictOfficesJson(jsonText: String): Map<String, List<DistrictOffice>> {
        return try {
            val array = JSONArray(jsonText)
            val map = HashMap<String, List<DistrictOffice>>(array.length())
            for (i in 0 until array.length()) {
                val entry = array.optJSONObject(i) ?: continue
                val bioguide = entry.optJSONObject("id")?.optString("bioguide").orEmpty()
                if (bioguide.isBlank()) continue
                val officesArr = entry.optJSONArray("offices") ?: continue
                val list = ArrayList<DistrictOffice>(officesArr.length())
                for (j in 0 until officesArr.length()) {
                    val o = officesArr.optJSONObject(j) ?: continue
                    val city = o.optString("city").trim()
                    val addr = o.optString("address").trim()
                    if (city.isBlank() && addr.isBlank()) continue
                    list.add(
                        DistrictOffice(
                            city = city,
                            address = addr,
                            suite = o.optString("suite").trim().takeIf { it.isNotBlank() },
                            state = o.optString("state").trim(),
                            zip = o.optString("zip").trim(),
                            phone = o.optString("phone").trim().takeIf { it.isNotBlank() },
                            hours = o.optString("hours").trim().takeIf { it.isNotBlank() }
                        )
                    )
                }
                if (list.isNotEmpty()) {
                    map[bioguide] = list
                }
            }
            map
        } catch (_: Exception) {
            emptyMap()
        }
    }

    private fun parseSocialMediaJson(jsonText: String): Map<String, SocialHandles> {
        return try {
            val array = JSONArray(jsonText)
            val map = HashMap<String, SocialHandles>(array.length())
            for (i in 0 until array.length()) {
                val entry = array.optJSONObject(i) ?: continue
                val bioguide = entry.optJSONObject("id")?.optString("bioguide").orEmpty()
                val social = entry.optJSONObject("social") ?: continue
                if (bioguide.isBlank()) continue
                map[bioguide] = SocialHandles(
                    twitter = social.optString("twitter").trim().takeIf { it.isNotBlank() },
                    facebook = social.optString("facebook").trim().takeIf { it.isNotBlank() },
                    instagram = social.optString("instagram").trim().takeIf { it.isNotBlank() }
                )
            }
            map
        } catch (_: Exception) {
            emptyMap()
        }
    }

    private fun fetchCongressHouseVoteCount(apiKey: String): Int {
        return try {
            val url = "https://api.congress.gov/v3/house-vote/119/1?api_key=$apiKey&format=json&limit=10"
            val request = Request.Builder().url(url).build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return 0
                val body = response.body?.string() ?: return 0
                val root = JSONObject(body)
                root.optJSONArray("houseRollCallVotes")?.length() ?: 0
            }
        } catch (_: Exception) {
            0
        }
    }

    private fun fetchSenateLisVoteCount(): Int {
        return try {
            val url = "https://www.senate.gov/legislative/LIS/roll_call_lists/vote_menu_119_1.xml"
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", "RepReceipts-Android/1.0")
                .build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return 0
                val body = response.body?.string() ?: return 0
                Regex("<vote_number>").findAll(body).count()
            }
        } catch (_: Exception) {
            0
        }
    }

    fun resolveDelegation(
        legislators: List<Representative>,
        location: ResolvedLocation
    ): List<Representative> {
        val stateSenators = legislators
            .filter { it.chamber == Chamber.SENATE && it.stateCode == location.stateCode }
            .ifEmpty {
                FallbackLegislatorsDataset.senators.filter { it.stateCode == location.stateCode }
            }
            .take(2)

        val stateReps = legislators
            .filter { it.chamber == Chamber.HOUSE && it.stateCode == location.stateCode }
            .ifEmpty {
                FallbackLegislatorsDataset.houseRepresentatives.filter { it.stateCode == location.stateCode }
            }

        val matchedRep = stateReps.firstOrNull { it.district == location.district }
            ?: stateReps.firstOrNull { location.district == 0 && (it.district == 0 || it.district == 1) }
            ?: stateReps.firstOrNull()
            ?: Representative(
                bioguideId = "US${location.stateCode}${location.district}",
                fullName = "${location.stateName} District ${if (location.district == 0) "At-Large" else location.district} Representative",
                chamber = Chamber.HOUSE,
                party = stateSenators.firstOrNull()?.party ?: Party.INDEPENDENT,
                stateCode = location.stateCode,
                district = location.district,
                phone = "(202) 225-3121",
                contactUrl = "https://www.house.gov/representatives/find-your-representative",
                officialUrl = "https://www.house.gov"
            )

        return stateSenators + matchedRep
    }
}
