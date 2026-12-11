package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.example.data.model.DataSourceMode
import com.example.data.model.Party
import com.example.data.model.Representative
import com.example.ui.theme.AppleTertiaryFill
import com.example.ui.theme.CrimsonMismatch
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.ElevatedCard
import com.example.ui.theme.ElevatedCardHigh
import com.example.ui.theme.EmeraldMatch
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.MutedSlateText
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.OffWhiteText
import com.example.ui.theme.PartyDemocrat
import com.example.ui.theme.PartyDemocratContainer
import com.example.ui.theme.PartyIndependent
import com.example.ui.theme.PartyIndependentContainer
import com.example.ui.theme.PartyRepublican
import com.example.ui.theme.PartyRepublicanContainer
import com.example.ui.theme.SafetyOrange
import com.example.ui.theme.SubtleBorder
import com.example.ui.theme.SubtleSlateText

@Composable
fun TopEditorialBar(
    dataSourceMode: DataSourceMode,
    isSyncing: Boolean,
    districtTag: String?,
    onRefreshClick: () -> Unit,
    onSafetyClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = ObsidianBg,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(SafetyOrange)
                    )
                    Text(
                        text = "RepReceipts",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = DisplayFontFamily,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.2).sp
                        ),
                        color = OffWhiteText
                    )
                    if (districtTag != null) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(ElevatedCard)
                                .border(1.dp, SubtleBorder, RoundedCornerShape(6.dp))
                                .padding(horizontal = 7.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = districtTag,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = MonoFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 11.sp
                                ),
                                color = SafetyOrange
                            )
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .testTag("data_source_pill")
                            .height(48.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(ElevatedCard)
                            .border(1.dp, SubtleBorder, RoundedCornerShape(8.dp))
                            .clickable { onRefreshClick() }
                            .padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (isSyncing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(12.dp),
                                strokeWidth = 1.5.dp,
                                color = SafetyOrange
                            )
                        } else {
                            val dotColor = when (dataSourceMode) {
                                DataSourceMode.LIVE_CONGRESS_API -> EmeraldMatch
                                DataSourceMode.LIVE_ROSTER_ROLLCALL -> EmeraldMatch
                                DataSourceMode.BUILTIN_DATASET -> MutedSlateText
                            }
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(dotColor)
                            )
                        }
                        Text(
                            text = when (dataSourceMode) {
                                DataSourceMode.LIVE_CONGRESS_API -> "Live"
                                DataSourceMode.LIVE_ROSTER_ROLLCALL -> "Synced"
                                DataSourceMode.BUILTIN_DATASET -> "Offline"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = MonoFontFamily,
                                fontSize = 11.sp
                            ),
                            color = MutedSlateText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Refresh congressional data",
                            tint = SubtleSlateText,
                            modifier = Modifier.size(14.dp)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(ElevatedCard)
                            .border(1.dp, SubtleBorder, RoundedCornerShape(8.dp))
                            .clickable { onSafetyClick() }
                            .testTag("privacy_safety_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Shield,
                            contentDescription = "Privacy and Safety",
                            tint = MutedSlateText,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
            HorizontalDivider(thickness = 1.dp, color = SubtleBorder)
        }
    }
}

@Composable
fun AppleSectionHeader(
    title: String,
    trailing: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title.uppercase(),
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = MonoFontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 11.sp,
                letterSpacing = 0.9.sp
            ),
            color = MutedSlateText
        )
        if (trailing != null) {
            trailing()
        }
    }
}

@Composable
fun AppleGroupedCard(
    modifier: Modifier = Modifier,
    containerColor: Color = ElevatedCard,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = containerColor,
        border = BorderStroke(1.dp, SubtleBorder),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            content = content
        )
    }
}

@Composable
fun AppleInsetDivider(
    startIndent: Dp = 16.dp,
    modifier: Modifier = Modifier
) {
    HorizontalDivider(
        modifier = modifier.padding(start = startIndent),
        thickness = 1.dp,
        color = SubtleBorder
    )
}

@Composable
fun <T> AppleSegmentedControl(
    items: List<T>,
    selectedItem: T,
    labelProvider: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    tagPrefix: String = "segment"
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(ElevatedCard)
            .border(1.dp, SubtleBorder, RoundedCornerShape(10.dp))
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        items.forEach { item ->
            val selected = item == selectedItem
            val label = labelProvider(item)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(36.dp)
                    .clip(RoundedCornerShape(7.dp))
                    .background(if (selected) AppleTertiaryFill else Color.Transparent)
                    .clickable { onSelect(item) }
                    .testTag("${tagPrefix}_${label.lowercase().replace(" ", "_")}"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                    ),
                    color = if (selected) OffWhiteText else MutedSlateText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun RepresentativeAvatar(
    rep: Representative,
    size: Dp = 54.dp,
    maskIdentityBorder: Boolean = false,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(ElevatedCardHigh),
        contentAlignment = Alignment.Center
    ) {
        SubcomposeAsyncImage(
            model = ImageRequest.Builder(LocalContext.current)
                .data(rep.photoUrl)
                .crossfade(true)
                .build(),
            contentDescription = "Portrait of ${rep.fullName}",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
            loading = {
                InitialsFallback(rep.initials)
            },
            error = {
                InitialsFallback(rep.initials)
            }
        )
    }
}

@Composable
private fun InitialsFallback(initials: String) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ElevatedCardHigh),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = initials,
            style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = FontWeight.SemiBold
            ),
            color = OffWhiteText
        )
    }
}

@Composable
fun PartyBadge(
    party: Party,
    masked: Boolean = false,
    modifier: Modifier = Modifier
) {
    if (masked) {
        Row(
            modifier = modifier
                .clip(RoundedCornerShape(6.dp))
                .background(ElevatedCardHigh)
                .border(1.dp, SubtleBorder, RoundedCornerShape(6.dp))
                .padding(horizontal = 7.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.Lock,
                contentDescription = "Party hidden in Blind Mode",
                tint = MutedSlateText,
                modifier = Modifier.size(11.dp)
            )
            Text(
                text = "HIDDEN",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = MonoFontFamily,
                    fontSize = 10.sp
                ),
                color = MutedSlateText
            )
        }
        return
    }

    val fg = partyAccentColor(party)
    val bg = when (party) {
        Party.DEMOCRAT -> PartyDemocratContainer
        Party.REPUBLICAN -> PartyRepublicanContainer
        Party.INDEPENDENT -> PartyIndependentContainer
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(bg)
            .border(1.dp, fg.copy(alpha = 0.28f), RoundedCornerShape(6.dp))
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Text(
            text = party.label.uppercase(),
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = MonoFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 10.sp
            ),
            color = fg
        )
    }
}

fun partyAccentColor(party: Party): Color = when (party) {
    Party.DEMOCRAT -> PartyDemocrat
    Party.REPUBLICAN -> PartyRepublican
    Party.INDEPENDENT -> PartyIndependent
}

fun alignmentColor(percent: Int?): Color = when {
    percent == null -> SubtleSlateText
    percent >= 70 -> EmeraldMatch
    percent >= 40 -> SafetyOrange
    else -> CrimsonMismatch
}

@Composable
fun AnimatedAlignmentGauge(
    percent: Int?,
    size: Dp = 74.dp,
    strokeWidth: Dp = 7.dp,
    modifier: Modifier = Modifier
) {
    var targetFraction by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(percent) {
        targetFraction = ((percent ?: 0) / 100f).coerceIn(0f, 1f)
    }

    val animatedProgress by animateFloatAsState(
        targetValue = targetFraction,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "alignmentGaugeSweep"
    )

    val activeColor = alignmentColor(percent)
    val trackColor = ElevatedCardHigh

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = strokeWidth.toPx()
            val arcDiameter = this.size.minDimension - strokePx
            val topLeft = Offset(strokePx / 2f, strokePx / 2f)
            val arcSize = Size(arcDiameter, arcDiameter)

            drawArc(
                color = trackColor,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )

            if (percent != null) {
                drawArc(
                    color = activeColor,
                    startAngle = -90f,
                    sweepAngle = 360f * animatedProgress,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )
            }
        }

        Text(
            text = percent?.let { "$it%" } ?: "—",
            style = MaterialTheme.typography.titleMedium.copy(
                fontFamily = DisplayFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                letterSpacing = (-0.4).sp
            ),
            color = if (percent != null) OffWhiteText else MutedSlateText
        )
    }
}
