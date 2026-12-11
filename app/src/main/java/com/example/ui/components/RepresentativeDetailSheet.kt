package com.example.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Directions
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.DistrictOffice
import com.example.data.model.Representative
import com.example.ui.theme.ElevatedCard
import com.example.ui.theme.ElevatedCardHigh
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldMatch
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.MutedSlateText
import com.example.ui.theme.OffWhiteText
import com.example.ui.theme.PartyDemocrat
import com.example.ui.theme.PartyDemocratContainer
import com.example.ui.theme.SafetyOrange
import com.example.ui.theme.SubtleSlateText
import com.example.util.SafeUrlValidator

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RepresentativeDetailSheet(
    rep: Representative,
    maskPolitics: Boolean,
    onDismiss: () -> Unit,
    onFeedback: (String) -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    fun openSafeUrl(rawUrl: String?, label: String) {
        val safeUrl = SafeUrlValidator.sanitizePublicHttpsUrl(rawUrl)
        if (safeUrl == null) {
            onFeedback("$label link is unavailable.")
            return
        }
        runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(safeUrl)))
        }.onFailure {
            onFeedback("Could not open $label: $safeUrl")
        }
    }

    fun dialPhone(phone: String) {
        val digits = phone.filter { it.isDigit() }
        if (digits.length < 7) {
            onFeedback("Phone number unavailable.")
            return
        }
        runCatching {
            context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$digits")))
        }.onFailure {
            onFeedback("Dialer unavailable. Number: $phone")
        }
    }

    fun openMapsAddress(address: String) {
        val geoUri = Uri.parse("geo:0,0?q=${Uri.encode(address)}")
        runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, geoUri))
        }.onFailure {
            onFeedback("Maps app unavailable. Address: $address")
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ElevatedCard,
        contentColor = OffWhiteText,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
                .testTag("rep_detail_sheet"),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                RepresentativeAvatar(
                    rep = rep,
                    size = 62.dp,
                    maskIdentityBorder = maskPolitics
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = rep.fullName,
                        style = MaterialTheme.typography.titleLarge,
                        color = OffWhiteText
                    )
                    Text(
                        text = rep.districtBadge,
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedSlateText
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PartyBadge(party = rep.party, masked = maskPolitics)
                        val termRange = formatTermRange(rep.termStart, rep.termEnd)
                        if (termRange != null) {
                            Text(
                                text = "Term $termRange",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                color = SubtleSlateText
                            )
                        }
                    }
                }
            }

            // Primary Washington D.C. Office Card
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                AppleSectionHeader(title = "Washington, D.C. Capitol Office")
                AppleGroupedCard(containerColor = ElevatedCardHigh) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AccountBalance,
                                contentDescription = null,
                                tint = SafetyOrange,
                                modifier = Modifier.size(18.dp)
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = rep.dcAddress?.takeIf { it.isNotBlank() }
                                        ?: "U.S. Capitol, Washington, DC 20510",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = OffWhiteText
                                )
                                Text(
                                    text = rep.phone,
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily),
                                    color = MutedSlateText
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = { dialPhone(rep.phone) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = SafetyOrange,
                                    contentColor = OffWhiteText
                                ),
                                shape = RoundedCornerShape(13.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(46.dp)
                                    .testTag("detail_call_dc_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Call,
                                    contentDescription = null,
                                    modifier = Modifier.size(17.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Call D.C.", style = MaterialTheme.typography.labelLarge)
                            }

                            Button(
                                onClick = { openSafeUrl(rep.contactUrl, "Official contact form") },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ElevatedCard,
                                    contentColor = OffWhiteText
                                ),
                                shape = RoundedCornerShape(13.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(46.dp)
                                    .testTag("detail_contact_form_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Web Form", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }

            // Local In-State District Offices
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val officeCountLabel = if (rep.districtOffices.isNotEmpty()) {
                    "Local District Offices (${rep.districtOffices.size})"
                } else {
                    "Local District Offices"
                }
                AppleSectionHeader(title = officeCountLabel)

                if (rep.districtOffices.isEmpty()) {
                    AppleGroupedCard(containerColor = ElevatedCardHigh) {
                        Text(
                            text = "Tap the Live Roster sync pill at the top of the screen while online to fetch official local district office addresses and local phone numbers.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MutedSlateText,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                } else {
                    AppleGroupedCard(containerColor = ElevatedCardHigh) {
                        rep.districtOffices.forEachIndexed { idx, office ->
                            DistrictOfficeRow(
                                office = office,
                                onCall = { office.phone?.let(::dialPhone) },
                                onDirections = { openMapsAddress(office.formattedAddress) }
                            )
                            if (idx < rep.districtOffices.lastIndex) {
                                AppleInsetDivider(startIndent = 16.dp)
                            }
                        }
                    }
                }
            }

            // Official Website & Public Social Accounts
            val socialLinks = buildList {
                SafeUrlValidator.sanitizePublicHttpsUrl(rep.officialUrl)?.let {
                    add("Official .gov Site" to it)
                }
                rep.twitterHandle?.takeIf { it.isNotBlank() }?.let { handle ->
                    add("X (@${handle.removePrefix("@")})" to "https://x.com/${handle.removePrefix("@")}")
                }
                rep.instagramHandle?.takeIf { it.isNotBlank() }?.let { handle ->
                    add("Instagram (@${handle.removePrefix("@")})" to "https://instagram.com/${handle.removePrefix("@")}")
                }
                rep.facebookHandle?.takeIf { it.isNotBlank() }?.let { handle ->
                    add("Facebook" to "https://facebook.com/${handle.removePrefix("@")}")
                }
            }

            if (socialLinks.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    AppleSectionHeader(title = "Official Channels")
                    AppleGroupedCard(containerColor = ElevatedCardHigh) {
                        socialLinks.forEachIndexed { idx, (label, url) ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { openSafeUrl(url, label) }
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Language,
                                        contentDescription = null,
                                        tint = PartyDemocrat,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = OffWhiteText
                                    )
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                    contentDescription = "Open $label",
                                    tint = SubtleSlateText,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            if (idx < socialLinks.lastIndex) {
                                AppleInsetDivider(startIndent = 44.dp)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DistrictOfficeRow(
    office: DistrictOffice,
    onCall: () -> Unit,
    onDirections: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                imageVector = Icons.Rounded.LocationOn,
                contentDescription = null,
                tint = EmeraldMatch,
                modifier = Modifier.size(18.dp)
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = if (office.city.isNotBlank()) "${office.city} Office" else "District Office",
                    style = MaterialTheme.typography.titleSmall,
                    color = OffWhiteText
                )
                Text(
                    text = office.formattedAddress,
                    style = MaterialTheme.typography.bodySmall,
                    color = MutedSlateText
                )
                if (!office.hours.isNullOrBlank()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Schedule,
                            contentDescription = null,
                            tint = SubtleSlateText,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = office.hours,
                            style = MaterialTheme.typography.labelSmall,
                            color = SubtleSlateText
                        )
                    }
                }
            }
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (!office.phone.isNullOrBlank()) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(EmeraldContainer)
                        .clickable { onCall() }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Call,
                        contentDescription = null,
                        tint = EmeraldMatch,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = office.phone,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = EmeraldMatch
                    )
                }
            }

            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(PartyDemocratContainer)
                    .clickable { onDirections() }
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Directions,
                    contentDescription = null,
                    tint = PartyDemocrat,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = "Directions",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = PartyDemocrat
                )
            }
        }
    }
}

private fun formatTermRange(start: String?, end: String?): String? {
    val startYear = start?.take(4)?.takeIf { it.length == 4 && it.all(Char::isDigit) }
    val endYear = end?.take(4)?.takeIf { it.length == 4 && it.all(Char::isDigit) }
    return when {
        startYear != null && endYear != null -> "$startYear–$endYear"
        endYear != null -> "Ends $endYear"
        else -> null
    }
}
