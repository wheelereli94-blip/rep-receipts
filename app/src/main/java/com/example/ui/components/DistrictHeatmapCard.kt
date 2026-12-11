package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.data.DistrictMapRegion
import com.example.data.StateVectorShapes
import com.example.data.model.DistrictGeoFeature
import com.example.data.model.GeoPoint
import com.example.data.model.Representative
import com.example.data.model.ResolvedLocation
import com.example.ui.theme.AppleTertiaryFill
import com.example.ui.theme.CrimsonMismatch
import com.example.ui.theme.ElevatedCard
import com.example.ui.theme.ElevatedCardHigh
import com.example.ui.theme.EmeraldMatch
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.MutedSlateText
import com.example.ui.theme.OffWhiteText
import com.example.ui.theme.PartyDemocrat
import com.example.ui.theme.SafetyOrange
import com.example.ui.theme.SafetyOrangeContainer
import com.example.ui.theme.SubtleBorder
import com.example.ui.theme.SubtleSlateText
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.LatLngBounds
import com.google.android.gms.maps.model.MapStyleOptions
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.Polygon
import com.google.maps.android.compose.rememberCameraPositionState
import kotlin.math.cos

enum class HeatmapLayerMode(val label: String) {
    YOUR_ALIGNMENT("Your Votes"),
    CONSTITUENT_AVG("Constituent Avg")
}

data class DistrictHeatmapEntry(
    val districtNumber: Int,
    val representative: Representative?,
    val userAlignmentPercent: Int?,
    val constituentAveragePercent: Int?
)

private const val DARK_APPLE_MAP_STYLE_JSON = """
[
  {"elementType":"geometry","stylers":[{"color":"#16181d"}]},
  {"elementType":"labels.text.fill","stylers":[{"color":"#8e95a3"}]},
  {"elementType":"labels.text.stroke","stylers":[{"color":"#16181d"}]},
  {"featureType":"administrative","elementType":"geometry.stroke","stylers":[{"color":"#2c313c"}]},
  {"featureType":"poi","stylers":[{"visibility":"off"}]},
  {"featureType":"road","elementType":"geometry","stylers":[{"color":"#232731"}]},
  {"featureType":"road.highway","elementType":"geometry","stylers":[{"color":"#2f3646"}]},
  {"featureType":"transit","stylers":[{"visibility":"off"}]},
  {"featureType":"water","elementType":"geometry","stylers":[{"color":"#0c1118"}]}
]
"""

@Composable
fun DistrictHeatmapCard(
    location: ResolvedLocation,
    districtEntries: Map<Int, DistrictHeatmapEntry>,
    maskPolitics: Boolean,
    showHeatmapControls: Boolean,
    onSelectDistrict: (Int) -> Unit,
    districtGeoFeatures: List<DistrictGeoFeature> = emptyList(),
    isLoadingDistrictGeo: Boolean = false,
    modifier: Modifier = Modifier
) {
    val hasGoogleMapsKey = remember {
        val k = BuildConfig.MAPS_API_KEY.trim()
        k.isNotEmpty() && k != "OPTIONAL_MAPS_API_KEY"
    }
    val hasLiveGeo = districtGeoFeatures.isNotEmpty()

    val outline = remember(location.stateCode) {
        StateVectorShapes.getOutline(location.stateCode)
    }
    val districtCount = location.availableDistricts.size.coerceAtLeast(1)
    val regions = remember(location.stateCode, districtCount) {
        StateVectorShapes.buildDistrictRegions(location.stateCode, districtCount)
    }

    var layerMode by remember(showHeatmapControls) {
        mutableStateOf(
            if (showHeatmapControls) HeatmapLayerMode.YOUR_ALIGNMENT else HeatmapLayerMode.CONSTITUENT_AVG
        )
    }
    var inspectedDistrict by remember(location.stateCode, location.district) {
        mutableStateOf(location.district)
    }
    var zoomScale by remember(location.stateCode) { mutableFloatStateOf(1f) }

    val hasAnyConstituentAverages = remember(districtEntries) {
        districtEntries.values.any { it.constituentAveragePercent != null }
    }
    val hasAnyUserScores = remember(districtEntries) {
        districtEntries.values.any { it.userAlignmentPercent != null }
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = ElevatedCard,
        modifier = modifier
            .fillMaxWidth()
            .testTag("district_heatmap_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Minimal Apple Maps–inspired Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = location.stateName,
                        style = MaterialTheme.typography.titleLarge,
                        color = OffWhiteText
                    )
                    val subtitle = buildString {
                        append(
                            if (districtCount == 1) "At-Large Congressional District"
                            else "$districtCount Congressional Districts"
                        )
                        when {
                            hasGoogleMapsKey && hasLiveGeo -> append(" · Google Maps + Census")
                            hasLiveGeo -> append(" · Official Census Boundaries")
                            isLoadingDistrictGeo -> append(" · Syncing Census Map…")
                        }
                    }
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedSlateText
                    )
                }

                if (!hasGoogleMapsKey) {
                    // Floating Apple-style zoom pill for vector / Census canvas modes
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(ElevatedCardHigh),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MapZoomButton(
                            icon = Icons.Rounded.Remove,
                            contentDescription = "Zoom out map",
                            enabled = zoomScale > 1f,
                            onClick = { zoomScale = (zoomScale - 0.5f).coerceAtLeast(1f) }
                        )
                        MapZoomButton(
                            icon = Icons.Rounded.Add,
                            contentDescription = "Zoom in map",
                            enabled = zoomScale < 3.5f,
                            onClick = { zoomScale = (zoomScale + 0.5f).coerceAtMost(3.5f) }
                        )
                        if (zoomScale > 1f) {
                            MapZoomButton(
                                icon = Icons.Rounded.CenterFocusStrong,
                                contentDescription = "Reset map zoom",
                                enabled = true,
                                onClick = { zoomScale = 1f }
                            )
                        }
                    }
                }
            }

            if (showHeatmapControls && !maskPolitics) {
                AppleSegmentedControl(
                    items = HeatmapLayerMode.entries,
                    selectedItem = layerMode,
                    labelProvider = { it.label },
                    onSelect = { layerMode = it },
                    tagPrefix = "heatmap_mode",
                    modifier = Modifier.background(ElevatedCardHigh, RoundedCornerShape(12.dp))
                )
            }

            // Quiet Dark Map Viewport (Google Maps when MAPS_API_KEY is set, Real Census GeoJSON otherwise)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1.22f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFF0E1117))
                    .testTag("district_map_canvas")
            ) {
                when {
                    hasGoogleMapsKey -> {
                        GoogleMapsDistrictView(
                            location = location,
                            features = districtGeoFeatures,
                            activeDistrict = location.district,
                            inspectedDistrict = inspectedDistrict,
                            districtEntries = districtEntries,
                            layerMode = layerMode,
                            maskPolitics = maskPolitics,
                            showHeatmap = showHeatmapControls && !maskPolitics,
                            onTapDistrict = { tappedNum -> inspectedDistrict = tappedNum }
                        )
                    }

                    hasLiveGeo -> {
                        RealCensusGeographyCanvas(
                            features = districtGeoFeatures,
                            activeDistrict = location.district,
                            inspectedDistrict = inspectedDistrict,
                            districtEntries = districtEntries,
                            layerMode = layerMode,
                            maskPolitics = maskPolitics,
                            showHeatmap = showHeatmapControls && !maskPolitics,
                            zoomScale = zoomScale,
                            userLat = location.localJurisdiction?.latitude,
                            userLng = location.localJurisdiction?.longitude,
                            onTapDistrict = { tappedNum -> inspectedDistrict = tappedNum }
                        )
                    }

                    else -> {
                        val focusRegion = remember(regions, inspectedDistrict) {
                            regions.firstOrNull { it.districtNumber == inspectedDistrict } ?: regions.firstOrNull()
                        }
                        InteractiveStateDistrictCanvas(
                            outline = outline,
                            regions = regions,
                            activeDistrict = location.district,
                            inspectedDistrict = inspectedDistrict,
                            districtEntries = districtEntries,
                            layerMode = layerMode,
                            maskPolitics = maskPolitics,
                            showHeatmap = showHeatmapControls && !maskPolitics,
                            zoomScale = zoomScale,
                            focusCenter = focusRegion?.seed ?: Offset(0.5f, 0.5f),
                            onTapDistrict = { tapped -> inspectedDistrict = tapped.districtNumber }
                        )
                    }
                }

                // Floating capsule badge
                Row(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(ElevatedCard.copy(alpha = 0.90f))
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (isLoadingDistrictGeo && !hasLiveGeo) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(10.dp),
                            strokeWidth = 1.5.dp,
                            color = SafetyOrange
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(SafetyOrange)
                        )
                    }
                    Text(
                        text = location.districtTag,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = OffWhiteText
                    )
                }

                if (districtCount > 1 && !hasGoogleMapsKey) {
                    Text(
                        text = "Tap a district",
                        style = MaterialTheme.typography.labelSmall,
                        color = SubtleSlateText,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }

            // Heatmap Scale or Honest Privacy Notice
            if (showHeatmapControls && !maskPolitics) {
                val showScoresOnScale = (layerMode == HeatmapLayerMode.YOUR_ALIGNMENT && hasAnyUserScores) ||
                    (layerMode == HeatmapLayerMode.CONSTITUENT_AVG && hasAnyConstituentAverages)

                if (showScoresOnScale) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "0% Split",
                                style = MaterialTheme.typography.labelSmall,
                                color = MutedSlateText
                            )
                            Text(
                                text = "100% Aligned",
                                style = MaterialTheme.typography.labelSmall,
                                color = MutedSlateText
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(CrimsonMismatch, SafetyOrange, EmeraldMatch)
                                    )
                                )
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(ElevatedCardHigh)
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = null,
                            tint = MutedSlateText,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (layerMode == HeatmapLayerMode.CONSTITUENT_AVG) {
                                "Statewide constituent averages are kept off in zero-login private mode. Switch to Your Votes to see your district alignment."
                            } else {
                                "Vote on bills in Blind Mode to color districts by alignment."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MutedSlateText
                        )
                    }
                }
            }

            HorizontalDivider(thickness = 0.5.dp, color = SubtleBorder)

            // Inspected District Detail Row
            val inspectedEntry = districtEntries[inspectedDistrict]
            val inspectedCode = if (inspectedDistrict == 0 || districtCount <= 1) {
                "${location.stateCode}-AL"
            } else {
                "${location.stateCode}-${inspectedDistrict.toString().padStart(2, '0')}"
            }
            val inspectedScore = when {
                maskPolitics -> null
                layerMode == HeatmapLayerMode.YOUR_ALIGNMENT -> inspectedEntry?.userAlignmentPercent
                else -> inspectedEntry?.constituentAveragePercent
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                val rep = inspectedEntry?.representative
                if (rep != null) {
                    RepresentativeAvatar(
                        rep = rep,
                        size = 44.dp,
                        maskIdentityBorder = maskPolitics
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = inspectedCode,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = MonoFontFamily,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = SafetyOrange
                        )
                        if (inspectedScore != null) {
                            Text(
                                text = "· $inspectedScore% aligned",
                                style = MaterialTheme.typography.labelMedium,
                                color = heatmapColorForScore(inspectedScore),
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                    Text(
                        text = rep?.fullName ?: "District $inspectedCode Representative",
                        style = MaterialTheme.typography.titleSmall,
                        color = OffWhiteText
                    )
                    if (rep != null) {
                        Spacer(modifier = Modifier.height(3.dp))
                        PartyBadge(party = rep.party, masked = maskPolitics)
                    }
                }

                if (inspectedDistrict != location.district) {
                    Box(
                        modifier = Modifier
                            .testTag("map_switch_district_button")
                            .clip(RoundedCornerShape(999.dp))
                            .background(SafetyOrange)
                            .clickable { onSelectDistrict(inspectedDistrict) }
                            .padding(horizontal = 14.dp, vertical = 9.dp)
                    ) {
                        Text(
                            text = "Select",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = OffWhiteText
                        )
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(SafetyOrangeContainer)
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "Selected",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = SafetyOrange
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GoogleMapsDistrictView(
    location: ResolvedLocation,
    features: List<DistrictGeoFeature>,
    activeDistrict: Int,
    inspectedDistrict: Int,
    districtEntries: Map<Int, DistrictHeatmapEntry>,
    layerMode: HeatmapLayerMode,
    maskPolitics: Boolean,
    showHeatmap: Boolean,
    onTapDistrict: (Int) -> Unit
) {
    val defaultCenter = remember(location, features) {
        val lat = location.localJurisdiction?.latitude
        val lng = location.localJurisdiction?.longitude
        when {
            lat != null && lng != null -> LatLng(lat, lng)
            features.isNotEmpty() -> LatLng(
                features.map { it.centerLat }.average(),
                features.map { it.centerLng }.average()
            )
            else -> LatLng(39.8283, -98.5795)
        }
    }

    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(defaultCenter, 6f)
    }

    LaunchedEffect(location.stateCode, features) {
        if (features.isNotEmpty()) {
            val builder = LatLngBounds.Builder()
            var added = 0
            features.forEach { feat ->
                feat.rings.forEach { ring ->
                    ring.forEach { pt ->
                        builder.include(LatLng(pt.lat, pt.lng))
                        added++
                    }
                }
            }
            if (added > 1) {
                runCatching {
                    cameraPositionState.animate(
                        CameraUpdateFactory.newLatLngBounds(builder.build(), 48)
                    )
                }
            }
        } else {
            val lat = location.localJurisdiction?.latitude
            val lng = location.localJurisdiction?.longitude
            if (lat != null && lng != null) {
                runCatching {
                    cameraPositionState.animate(
                        CameraUpdateFactory.newLatLngZoom(LatLng(lat, lng), 8.5f)
                    )
                }
            }
        }
    }

    val mapStyle = remember { MapStyleOptions(DARK_APPLE_MAP_STYLE_JSON) }

    GoogleMap(
        modifier = Modifier.fillMaxSize(),
        cameraPositionState = cameraPositionState,
        properties = MapProperties(mapStyleOptions = mapStyle),
        uiSettings = MapUiSettings(
            zoomControlsEnabled = true,
            compassEnabled = false,
            mapToolbarEnabled = false,
            myLocationButtonEnabled = false
        )
    ) {
        features.forEach { feat ->
            val entry = districtEntries[feat.districtNumber]
            val score = when {
                !showHeatmap || maskPolitics -> null
                layerMode == HeatmapLayerMode.YOUR_ALIGNMENT -> entry?.userAlignmentPercent
                else -> entry?.constituentAveragePercent
            }
            val isActive = feat.districtNumber == activeDistrict
            val isInspected = feat.districtNumber == inspectedDistrict

            val fillColor = when {
                score != null -> heatmapColorForScore(score).copy(
                    alpha = if (isActive || isInspected) 0.50f else 0.28f
                )
                isActive -> SafetyOrange.copy(alpha = 0.36f)
                isInspected -> PartyDemocrat.copy(alpha = 0.28f)
                else -> Color(0x28FFFFFF)
            }
            val strokeColor = when {
                isActive -> SafetyOrange
                isInspected -> OffWhiteText
                else -> Color(0x88FFFFFF)
            }
            val strokeWidth = when {
                isActive -> 5.5f
                isInspected -> 4f
                else -> 2f
            }

            feat.rings.forEach { ring ->
                val latLngPoints = remember(ring) { ring.map { LatLng(it.lat, it.lng) } }
                Polygon(
                    points = latLngPoints,
                    fillColor = fillColor,
                    strokeColor = strokeColor,
                    strokeWidth = strokeWidth,
                    clickable = true,
                    onClick = { onTapDistrict(feat.districtNumber) }
                )
            }
        }

        val userLat = location.localJurisdiction?.latitude
        val userLng = location.localJurisdiction?.longitude
        if (userLat != null && userLng != null) {
            Marker(
                state = MarkerState(position = LatLng(userLat, userLng)),
                title = location.districtTag,
                snippet = location.lookupLabel
            )
        }
    }
}

private data class ProjectedGeoBounds(
    val minX: Double,
    val maxX: Double,
    val minY: Double,
    val maxY: Double,
    val cosMidLat: Double,
    val wrapAlaska: Boolean
) {
    val width: Double get() = (maxX - minX).coerceAtLeast(1e-6)
    val height: Double get() = (maxY - minY).coerceAtLeast(1e-6)
    val aspectRatio: Float get() = (width / height).toFloat().coerceIn(0.45f, 2.4f)

    fun projectLng(lng: Double): Double {
        val adjusted = if (wrapAlaska && lng > 0.0) lng - 360.0 else lng
        return adjusted * cosMidLat
    }

    fun normalize(pt: GeoPoint): Offset {
        val x = (projectLng(pt.lng) - minX) / width
        val y = (maxY - pt.lat) / height
        return Offset(x.toFloat(), y.toFloat())
    }
}

private fun computeGeoBounds(features: List<DistrictGeoFeature>): ProjectedGeoBounds {
    val allPoints = features.flatMap { it.rings }.flatten()
    if (allPoints.isEmpty()) {
        return ProjectedGeoBounds(0.0, 1.0, 0.0, 1.0, 1.0, false)
    }
    val hasEastAndWest = allPoints.any { it.lng > 100.0 } && allPoints.any { it.lng < -100.0 }
    val midLat = allPoints.map { it.lat }.average()
    val cosMidLat = cos(Math.toRadians(midLat)).coerceIn(0.25, 1.0)

    var minX = Double.POSITIVE_INFINITY
    var maxX = Double.NEGATIVE_INFINITY
    var minY = Double.POSITIVE_INFINITY
    var maxY = Double.NEGATIVE_INFINITY

    allPoints.forEach { pt ->
        val adjLng = if (hasEastAndWest && pt.lng > 0.0) pt.lng - 360.0 else pt.lng
        val x = adjLng * cosMidLat
        val y = pt.lat
        if (x < minX) minX = x
        if (x > maxX) maxX = x
        if (y < minY) minY = y
        if (y > maxY) maxY = y
    }

    return ProjectedGeoBounds(minX, maxX, minY, maxY, cosMidLat, hasEastAndWest)
}

@Composable
private fun RealCensusGeographyCanvas(
    features: List<DistrictGeoFeature>,
    activeDistrict: Int,
    inspectedDistrict: Int,
    districtEntries: Map<Int, DistrictHeatmapEntry>,
    layerMode: HeatmapLayerMode,
    maskPolitics: Boolean,
    showHeatmap: Boolean,
    zoomScale: Float,
    userLat: Double?,
    userLng: Double?,
    onTapDistrict: (Int) -> Unit
) {
    val bounds = remember(features) { computeGeoBounds(features) }
    val normalizedFeatures = remember(features, bounds) {
        features.map { feat ->
            Triple(
                feat,
                feat.rings.map { ring -> ring.map { pt -> bounds.normalize(pt) } },
                bounds.normalize(GeoPoint(feat.centerLat, feat.centerLng))
            )
        }
    }

    val focusCenter = remember(normalizedFeatures, inspectedDistrict) {
        normalizedFeatures.firstOrNull { it.first.districtNumber == inspectedDistrict }?.third
            ?: Offset(0.5f, 0.5f)
    }

    val userPinNorm = remember(userLat, userLng, bounds) {
        if (userLat != null && userLng != null) bounds.normalize(GeoPoint(userLat, userLng)) else null
    }

    val labelPaint = remember {
        android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = android.graphics.Paint.Align.CENTER
            typeface = android.graphics.Typeface.DEFAULT_BOLD
        }
    }

    Canvas(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(normalizedFeatures, bounds, zoomScale, focusCenter) {
                detectTapGestures { tapOffset ->
                    val w = size.width.toFloat()
                    val h = size.height.toFloat()
                    val (drawLeft, drawTop, drawW, drawH) = computeStateViewport(w, h, bounds.aspectRatio)

                    val pivotX = drawLeft + focusCenter.x * drawW
                    val pivotY = drawTop + focusCenter.y * drawH
                    val unzoomedX = (tapOffset.x - pivotX) / zoomScale + pivotX
                    val unzoomedY = (tapOffset.y - pivotY) / zoomScale + pivotY

                    val nx = (unzoomedX - drawLeft) / drawW
                    val ny = (unzoomedY - drawTop) / drawH
                    val tapNorm = Offset(nx, ny)

                    val directHit = normalizedFeatures.firstOrNull { (_, rings, _) ->
                        rings.any { ring -> isPointInPolygon(tapNorm, ring) }
                    }?.first
                    if (directHit != null) {
                        onTapDistrict(directHit.districtNumber)
                    } else {
                        // Nearest district centroid fallback for tiny urban districts
                        val nearest = normalizedFeatures.minByOrNull { (_, _, center) ->
                            val dx = center.x - nx
                            val dy = center.y - ny
                            dx * dx + dy * dy
                        }
                        if (nearest != null) {
                            val dx = nearest.third.x - nx
                            val dy = nearest.third.y - ny
                            if (dx * dx + dy * dy < 0.03f) {
                                onTapDistrict(nearest.first.districtNumber)
                            }
                        }
                    }
                }
            }
    ) {
        val w = size.width
        val h = size.height
        val (drawLeft, drawTop, drawW, drawH) = computeStateViewport(w, h, bounds.aspectRatio)
        val pivot = Offset(drawLeft + focusCenter.x * drawW, drawTop + focusCenter.y * drawH)

        fun toCanvas(pt: Offset): Offset = Offset(drawLeft + pt.x * drawW, drawTop + pt.y * drawH)

        // Subtle dark cartographic grid lines
        val gridColor = Color(0x12FFFFFF)
        val stepPx = 36.dp.toPx()
        var gx = stepPx
        while (gx < w) {
            drawLine(gridColor, Offset(gx, 0f), Offset(gx, h), strokeWidth = 1f)
            gx += stepPx
        }
        var gy = stepPx
        while (gy < h) {
            drawLine(gridColor, Offset(0f, gy), Offset(w, gy), strokeWidth = 1f)
            gy += stepPx
        }

        withTransform({
            scale(scaleX = zoomScale, scaleY = zoomScale, pivot = pivot)
        }) {
            // Pass 1: Fill and border all real Census district polygons
            normalizedFeatures.forEach { (feat, rings, _) ->
                val entry = districtEntries[feat.districtNumber]
                val score = when {
                    !showHeatmap || maskPolitics -> null
                    layerMode == HeatmapLayerMode.YOUR_ALIGNMENT -> entry?.userAlignmentPercent
                    else -> entry?.constituentAveragePercent
                }
                val isActive = feat.districtNumber == activeDistrict
                val isInspected = feat.districtNumber == inspectedDistrict

                val fillColor = when {
                    score != null -> heatmapColorForScore(score).copy(
                        alpha = if (isActive || isInspected) 0.78f else 0.44f
                    )
                    isActive -> SafetyOrange.copy(alpha = 0.46f)
                    isInspected -> PartyDemocrat.copy(alpha = 0.34f)
                    else -> Color(0xFF232730)
                }

                rings.forEach { ring ->
                    val path = Path().apply {
                        ring.forEachIndexed { idx, pt ->
                            val c = toCanvas(pt)
                            if (idx == 0) moveTo(c.x, c.y) else lineTo(c.x, c.y)
                        }
                        close()
                    }
                    drawPath(path = path, color = fillColor)
                    drawPath(
                        path = path,
                        color = Color(0x45FFFFFF),
                        style = Stroke(width = 0.9.dp.toPx() / zoomScale)
                    )
                }
            }

            // Pass 2: Highlight inspected and active districts crisply on top
            normalizedFeatures
                .filter { (f, _, _) -> f.districtNumber == inspectedDistrict || f.districtNumber == activeDistrict }
                .forEach { (feat, rings, _) ->
                    val isActive = feat.districtNumber == activeDistrict
                    rings.forEach { ring ->
                        val path = Path().apply {
                            ring.forEachIndexed { idx, pt ->
                                val c = toCanvas(pt)
                                if (idx == 0) moveTo(c.x, c.y) else lineTo(c.x, c.y)
                            }
                            close()
                        }
                        drawPath(
                            path = path,
                            color = if (isActive) SafetyOrange else OffWhiteText.copy(alpha = 0.9f),
                            style = Stroke(width = (if (isActive) 2.2.dp else 1.5.dp).toPx() / zoomScale)
                        )
                    }
                }

            // Pass 3: User's exact resolved ZIP / street address marker pin
            if (userPinNorm != null && userPinNorm.x in -0.05f..1.05f && userPinNorm.y in -0.05f..1.05f) {
                val pinCenter = toCanvas(userPinNorm)
                drawCircle(
                    color = PartyDemocrat.copy(alpha = 0.28f),
                    radius = 12.dp.toPx() / zoomScale,
                    center = pinCenter
                )
                drawCircle(
                    color = Color.White,
                    radius = 5.5.dp.toPx() / zoomScale,
                    center = pinCenter
                )
                drawCircle(
                    color = PartyDemocrat,
                    radius = 3.8.dp.toPx() / zoomScale,
                    center = pinCenter
                )
            }

            // Pass 4: Crisp district labels
            val showAllLabels = normalizedFeatures.size <= 16 || zoomScale >= 1.6f
            normalizedFeatures.forEach { (feat, _, center) ->
                val isActive = feat.districtNumber == activeDistrict
                val isInspected = feat.districtNumber == inspectedDistrict
                if (showAllLabels || isActive || isInspected) {
                    val anchor = toCanvas(center)
                    labelPaint.textSize = (if (isActive || isInspected) 11.dp else 9.5.dp).toPx() / zoomScale
                    labelPaint.color = when {
                        isActive -> android.graphics.Color.WHITE
                        isInspected -> android.graphics.Color.parseColor("#FF8A1F")
                        else -> android.graphics.Color.parseColor("#C7C7CC")
                    }
                    drawContext.canvas.nativeCanvas.drawText(
                        feat.label,
                        anchor.x,
                        anchor.y + (labelPaint.textSize * 0.35f),
                        labelPaint
                    )
                }
            }
        }
    }
}

private fun isPointInPolygon(point: Offset, polygon: List<Offset>): Boolean {
    if (polygon.size < 3) return false
    var inside = false
    var j = polygon.lastIndex
    for (i in polygon.indices) {
        val pi = polygon[i]
        val pj = polygon[j]
        val intersects = ((pi.y > point.y) != (pj.y > point.y)) &&
            (point.x < (pj.x - pi.x) * (point.y - pi.y) / ((pj.y - pi.y).takeIf { it != 0f } ?: 1e-6f) + pi.x)
        if (intersects) inside = !inside
        j = i
    }
    return inside
}

@Composable
private fun InteractiveStateDistrictCanvas(
    outline: com.example.data.StateOutline,
    regions: List<DistrictMapRegion>,
    activeDistrict: Int,
    inspectedDistrict: Int,
    districtEntries: Map<Int, DistrictHeatmapEntry>,
    layerMode: HeatmapLayerMode,
    maskPolitics: Boolean,
    showHeatmap: Boolean,
    zoomScale: Float,
    focusCenter: Offset,
    onTapDistrict: (DistrictMapRegion) -> Unit
) {
    val labelPaint = remember {
        android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = android.graphics.Paint.Align.CENTER
            typeface = android.graphics.Typeface.DEFAULT_BOLD
        }
    }

    Canvas(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(outline, regions, zoomScale, focusCenter) {
                detectTapGestures { tapOffset ->
                    val w = size.width.toFloat()
                    val h = size.height.toFloat()
                    val (drawLeft, drawTop, drawW, drawH) = computeStateViewport(w, h, outline.aspectRatio)

                    val pivotX = drawLeft + focusCenter.x * drawW
                    val pivotY = drawTop + focusCenter.y * drawH
                    val unzoomedX = (tapOffset.x - pivotX) / zoomScale + pivotX
                    val unzoomedY = (tapOffset.y - pivotY) / zoomScale + pivotY

                    val nx = (unzoomedX - drawLeft) / drawW
                    val ny = (unzoomedY - drawTop) / drawH
                    if (nx in 0f..1f && ny in 0f..1f) {
                        StateVectorShapes.hitTestDistrict(Offset(nx, ny), outline, regions)
                            ?.let { onTapDistrict(it) }
                    }
                }
            }
    ) {
        val w = size.width
        val h = size.height

        val (drawLeft, drawTop, drawW, drawH) = computeStateViewport(w, h, outline.aspectRatio)
        val pivot = Offset(drawLeft + focusCenter.x * drawW, drawTop + focusCenter.y * drawH)

        fun toCanvas(pt: Offset): Offset = Offset(drawLeft + pt.x * drawW, drawTop + pt.y * drawH)

        val statePath = Path().apply {
            outline.polygon.forEachIndexed { idx, pt ->
                val c = toCanvas(pt)
                if (idx == 0) moveTo(c.x, c.y) else lineTo(c.x, c.y)
            }
            close()
        }

        withTransform({
            scale(scaleX = zoomScale, scaleY = zoomScale, pivot = pivot)
        }) {
            drawPath(path = statePath, color = Color(0xFF1D1D20))

            clipPath(statePath) {
                regions.forEach { region ->
                    val cellPath = Path().apply {
                        region.polygon.forEachIndexed { idx, pt ->
                            val c = toCanvas(pt)
                            if (idx == 0) moveTo(c.x, c.y) else lineTo(c.x, c.y)
                        }
                        close()
                    }

                    val entry = districtEntries[region.districtNumber]
                    val score = when {
                        !showHeatmap || maskPolitics -> null
                        layerMode == HeatmapLayerMode.YOUR_ALIGNMENT -> entry?.userAlignmentPercent
                        else -> entry?.constituentAveragePercent
                    }

                    val isActive = region.districtNumber == activeDistrict
                    val isInspected = region.districtNumber == inspectedDistrict

                    val fillColor = when {
                        score != null -> heatmapColorForScore(score).copy(
                            alpha = if (isActive || isInspected) 0.78f else 0.42f
                        )
                        isActive -> SafetyOrange.copy(alpha = 0.48f)
                        isInspected -> AppleTertiaryFill
                        else -> Color(0xFF262629)
                    }

                    drawPath(path = cellPath, color = fillColor)
                    drawPath(
                        path = cellPath,
                        color = if (isActive) SafetyOrange else Color(0x33FFFFFF),
                        style = Stroke(width = (if (isActive) 2.dp else 0.75.dp).toPx() / zoomScale)
                    )
                }

                regions
                    .filter { it.districtNumber == inspectedDistrict || it.districtNumber == activeDistrict }
                    .forEach { region ->
                        val cellPath = Path().apply {
                            region.polygon.forEachIndexed { idx, pt ->
                                val c = toCanvas(pt)
                                if (idx == 0) moveTo(c.x, c.y) else lineTo(c.x, c.y)
                            }
                            close()
                        }
                        val isActive = region.districtNumber == activeDistrict
                        drawPath(
                            path = cellPath,
                            color = if (isActive) SafetyOrange else OffWhiteText.copy(alpha = 0.85f),
                            style = Stroke(width = (if (isActive) 2.5.dp else 1.5.dp).toPx() / zoomScale)
                        )
                    }
            }

            drawPath(
                path = statePath,
                color = OffWhiteText.copy(alpha = 0.42f),
                style = Stroke(width = 1.5.dp.toPx() / zoomScale)
            )

            val showAllLabels = regions.size <= 18 || zoomScale >= 1.5f
            regions.forEach { region ->
                val isActive = region.districtNumber == activeDistrict
                val isInspected = region.districtNumber == inspectedDistrict
                if (showAllLabels || isActive || isInspected) {
                    val anchor = toCanvas(region.labelAnchor)
                    if (isActive) {
                        drawCircle(
                            color = SafetyOrange.copy(alpha = 0.28f),
                            radius = 14.dp.toPx() / zoomScale,
                            center = anchor
                        )
                    }
                    labelPaint.textSize = (if (isActive || isInspected) 12.dp else 10.dp).toPx() / zoomScale
                    labelPaint.color = when {
                        isActive -> android.graphics.Color.WHITE
                        isInspected -> android.graphics.Color.parseColor("#FF8A1F")
                        else -> android.graphics.Color.parseColor("#AEAEB2")
                    }
                    drawContext.canvas.nativeCanvas.drawText(
                        region.label,
                        anchor.x,
                        anchor.y + (labelPaint.textSize * 0.35f),
                        labelPaint
                    )
                }
            }
        }
    }
}

private data class MapViewport(
    val left: Float,
    val top: Float,
    val width: Float,
    val height: Float
)

private fun computeStateViewport(
    canvasW: Float,
    canvasH: Float,
    stateAspect: Float
): MapViewport {
    val padX = canvasW * 0.08f
    val padTop = canvasH * 0.14f
    val padBottom = canvasH * 0.10f
    val availW = (canvasW - padX * 2f).coerceAtLeast(1f)
    val availH = (canvasH - padTop - padBottom).coerceAtLeast(1f)
    val availAspect = availW / availH

    return if (stateAspect > availAspect) {
        val drawW = availW
        val drawH = drawW / stateAspect
        MapViewport(
            left = padX,
            top = padTop + (availH - drawH) * 0.5f,
            width = drawW,
            height = drawH
        )
    } else {
        val drawH = availH
        val drawW = drawH * stateAspect
        MapViewport(
            left = padX + (availW - drawW) * 0.5f,
            top = padTop,
            width = drawW,
            height = drawH
        )
    }
}

private fun heatmapColorForScore(percent: Int): Color {
    val t = (percent.coerceIn(0, 100)) / 100f
    return if (t < 0.5f) {
        lerp(CrimsonMismatch, SafetyOrange, t * 2f)
    } else {
        lerp(SafetyOrange, EmeraldMatch, (t - 0.5f) * 2f)
    }
}

@Composable
private fun MapZoomButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    IconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.size(36.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (enabled) OffWhiteText else SubtleSlateText,
            modifier = Modifier.size(17.dp)
        )
    }
}
