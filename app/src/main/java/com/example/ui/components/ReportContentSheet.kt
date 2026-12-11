package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.ReportReason
import com.example.data.model.ReportTargetType
import com.example.ui.theme.AppleTertiaryFill
import com.example.ui.theme.CrimsonContainer
import com.example.ui.theme.CrimsonMismatch
import com.example.ui.theme.ElevatedCard
import com.example.ui.theme.ElevatedCardHigh
import com.example.ui.theme.EmeraldMatch
import com.example.ui.theme.MutedSlateText
import com.example.ui.theme.OffWhiteText
import com.example.ui.theme.SafetyOrange
import com.example.ui.theme.SubtleSlateText

data class PendingReportTarget(
    val targetType: ReportTargetType,
    val targetId: String,
    val label: String
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportContentSheet(
    target: PendingReportTarget,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (reason: ReportReason, details: String?, alsoHide: Boolean) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedReason by remember { mutableStateOf(ReportReason.SPAM) }
    var details by remember { mutableStateOf("") }
    var alsoHide by remember { mutableStateOf(true) }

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
                .testTag("report_content_sheet"),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Report ${target.targetType.label}",
                    style = MaterialTheme.typography.headlineSmall,
                    color = OffWhiteText
                )
                Text(
                    text = target.label,
                    style = MaterialTheme.typography.bodySmall,
                    color = MutedSlateText
                )
            }

            AppleGroupedCard(containerColor = ElevatedCardHigh) {
                ReportReason.entries.forEachIndexed { idx, reason ->
                    val selected = reason == selectedReason
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedReason = reason }
                            .padding(horizontal = 16.dp, vertical = 13.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = reason.label,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                            ),
                            color = if (selected) OffWhiteText else MutedSlateText
                        )
                        if (selected) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = "Selected",
                                tint = SafetyOrange,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    if (idx < ReportReason.entries.lastIndex) {
                        AppleInsetDivider(startIndent = 16.dp)
                    }
                }
            }

            TextField(
                value = details,
                onValueChange = { details = it.take(400) },
                placeholder = { Text("Optional context for admins…", color = SubtleSlateText) },
                singleLine = false,
                minLines = 2,
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = ElevatedCardHigh,
                    unfocusedContainerColor = ElevatedCardHigh,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                    focusedTextColor = OffWhiteText,
                    unfocusedTextColor = OffWhiteText,
                    cursorColor = SafetyOrange
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(ElevatedCardHigh)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Hide from my feed", style = MaterialTheme.typography.titleSmall, color = OffWhiteText)
                    Text("Immediately mute this item for your account.", style = MaterialTheme.typography.bodySmall, color = MutedSlateText)
                }
                Switch(
                    checked = alsoHide,
                    onCheckedChange = { alsoHide = it },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = OffWhiteText,
                        checkedTrackColor = EmeraldMatch,
                        uncheckedThumbColor = OffWhiteText,
                        uncheckedTrackColor = AppleTertiaryFill,
                        uncheckedBorderColor = Color.Transparent
                    )
                )
            }

            Button(
                onClick = { onSubmit(selectedReason, details.ifBlank { null }, alsoHide) },
                enabled = !isSubmitting,
                colors = ButtonDefaults.buttonColors(
                    containerColor = CrimsonMismatch,
                    contentColor = OffWhiteText,
                    disabledContainerColor = CrimsonContainer
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("submit_report_button")
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = OffWhiteText)
                } else {
                    Text("Submit Safety Report", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}
