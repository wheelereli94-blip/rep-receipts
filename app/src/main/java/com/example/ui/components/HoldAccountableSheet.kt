package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.RepAlignmentResult
import com.example.data.model.ResolvedLocation
import com.example.ui.theme.ElevatedCard
import com.example.ui.theme.ElevatedCardHigh
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldMatch
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.MutedSlateText
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.OffWhiteText
import com.example.ui.theme.SafetyOrange
import com.example.util.AccountabilityScripts
import com.example.util.SafeUrlValidator

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HoldAccountableSheet(
    result: RepAlignmentResult,
    location: ResolvedLocation,
    onDismiss: () -> Unit,
    onFeedback: (String) -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedTab by remember { mutableIntStateOf(0) }
    var justCopied by remember { mutableStateOf(false) }

    val phoneScript = remember(result, location) {
        AccountabilityScripts.buildPhoneScript(result, location)
    }
    val emailTemplate = remember(result, location) {
        AccountabilityScripts.buildEmailTemplate(result, location)
    }
    val activeScript = if (selectedTab == 0) phoneScript else emailTemplate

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
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                RepresentativeAvatar(rep = result.rep, size = 56.dp)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = result.rep.fullName,
                        style = MaterialTheme.typography.titleLarge,
                        color = OffWhiteText
                    )
                    Text(
                        text = "${result.rep.districtBadge} · ${result.rep.phone}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedSlateText
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = {
                        val digits = result.rep.phone.filter { it.isDigit() }
                        val dialIntent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$digits"))
                        runCatching { context.startActivity(dialIntent) }
                            .onFailure { onFeedback("Dialer unavailable. Office phone: ${result.rep.phone}") }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SafetyOrange,
                        contentColor = OffWhiteText
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("call_dc_office_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Call,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Call Office",
                        style = MaterialTheme.typography.labelLarge
                    )
                }

                Button(
                    onClick = {
                        val safeUrl = SafeUrlValidator.sanitizePublicHttpsUrl(result.rep.contactUrl)
                        if (safeUrl == null) {
                            onFeedback("Official web form link is unavailable.")
                            return@Button
                        }
                        val webIntent = Intent(Intent.ACTION_VIEW, Uri.parse(safeUrl))
                        runCatching { context.startActivity(webIntent) }
                            .onFailure { onFeedback("Contact link: $safeUrl") }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ElevatedCardHigh,
                        contentColor = OffWhiteText
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("official_contact_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                        contentDescription = null,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Web Form",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }

            // Local District Office Quick-Dial Strip
            val localCallableOffices = remember(result.rep.districtOffices) {
                result.rep.districtOffices.filter { !it.phone.isNullOrBlank() }
            }
            if (localCallableOffices.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Call a local in-state office",
                        style = MaterialTheme.typography.labelMedium,
                        color = MutedSlateText
                    )
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(localCallableOffices) { office ->
                            val phone = office.phone.orEmpty()
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(11.dp))
                                    .background(EmeraldContainer)
                                    .clickable {
                                        val digits = phone.filter { it.isDigit() }
                                        val dialIntent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$digits"))
                                        runCatching { context.startActivity(dialIntent) }
                                            .onFailure { onFeedback("Dialer unavailable. ${office.city}: $phone") }
                                    }
                                    .padding(horizontal = 11.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Call,
                                    contentDescription = null,
                                    tint = EmeraldMatch,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "${office.city.ifBlank { "Local" }} · $phone",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = MonoFontFamily,
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = EmeraldMatch
                                )
                            }
                        }
                    }
                }
            }

            AppleSegmentedControl(
                items = listOf(0, 1),
                selectedItem = selectedTab,
                labelProvider = { if (it == 0) "Phone Script" else "Email Template" },
                onSelect = {
                    selectedTab = it
                    justCopied = false
                },
                tagPrefix = "script_tab"
            )

            Surface(
                color = ElevatedCardHigh,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = activeScript,
                    style = MaterialTheme.typography.bodyMedium,
                    color = OffWhiteText.copy(alpha = 0.92f),
                    modifier = Modifier.padding(16.dp)
                )
            }

            Button(
                onClick = {
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    val label = if (selectedTab == 0) "RepReceipts Phone Script" else "RepReceipts Email Template"
                    clipboard.setPrimaryClip(ClipData.newPlainText(label, activeScript))
                    justCopied = true
                    onFeedback("$label copied to clipboard.")
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (justCopied) EmeraldMatch else OffWhiteText,
                    contentColor = ObsidianBg
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("copy_accountability_script_button")
            ) {
                Icon(
                    imageVector = if (justCopied) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = when {
                        justCopied -> "Copied to Clipboard"
                        selectedTab == 0 -> stringResource(R.string.copy_phone_script)
                        else -> stringResource(R.string.copy_email_template)
                    },
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                )
            }
        }
    }
}
