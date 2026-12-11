package com.example.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.ui.RepReceiptsUiState
import com.example.ui.theme.CrimsonContainer
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.ElevatedCard
import com.example.ui.theme.ElevatedCardHigh
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.MutedSlateText
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.OffWhiteText
import com.example.ui.theme.SafetyOrange
import com.example.ui.theme.SubtleBorder
import com.example.ui.theme.SubtleSlateText

@Composable
fun FirstLaunchScreen(
    uiState: RepReceiptsUiState,
    onLookupInputChange: (String) -> Unit,
    onSubmitZip: () -> Unit,
    onLocateCoordinates: (Double, Double) -> Unit,
    onSkipToBallot: () -> Unit,
    onApplyChallengeCode: (String) -> Unit,
    onFeedback: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    var showChallengeDialog by remember { mutableStateOf(false) }

    fun fetchCoarseLocation() {
        resolveOnboardingCoarseLocation(
            context = context,
            onSuccess = onLocateCoordinates,
            onFailure = onFeedback
        )
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            fetchCoarseLocation()
        } else {
            onFeedback("Location permission declined. Enter any 5-digit ZIP code instead.")
        }
    }

    fun requestLocateMe() {
        val hasPerm = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        if (hasPerm) {
            fetchCoarseLocation()
        } else {
            locationPermissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .safeDrawingPadding()
            .imePadding(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 560.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 28.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top editorial brand stamp
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(SafetyOrange)
                )
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = DisplayFontFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    color = OffWhiteText
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Core 1-sentence pitch + immediate ZIP entry
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = stringResource(R.string.onboarding_headline),
                        style = MaterialTheme.typography.displaySmall,
                        color = OffWhiteText
                    )
                    Text(
                        text = stringResource(R.string.onboarding_one_sentence),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MutedSlateText
                    )
                }

                HorizontalDivider(thickness = 1.dp, color = SubtleBorder)

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = ElevatedCard,
                    border = BorderStroke(1.dp, SubtleBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "ENTER YOUR ZIP CODE",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = MonoFontFamily,
                                letterSpacing = 0.8.sp
                            ),
                            color = MutedSlateText
                        )

                        TextField(
                            value = uiState.lookupInput,
                            onValueChange = onLookupInputChange,
                            placeholder = {
                                Text(
                                    text = stringResource(R.string.lookup_hint),
                                    color = SubtleSlateText
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Search,
                                    contentDescription = "Search ZIP code or street address",
                                    tint = MutedSlateText
                                )
                            },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(
                                onSearch = {
                                    focusManager.clearFocus()
                                    if (uiState.lookupInput.isNotBlank()) onSubmitZip()
                                }
                            ),
                            colors = TextFieldDefaults.colors(
                                focusedContainerColor = ElevatedCardHigh,
                                unfocusedContainerColor = ElevatedCardHigh,
                                focusedIndicatorColor = Color.Transparent,
                                unfocusedIndicatorColor = Color.Transparent,
                                focusedTextColor = OffWhiteText,
                                unfocusedTextColor = OffWhiteText,
                                cursorColor = SafetyOrange
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("onboarding_zip_input")
                        )

                        if (uiState.lookupError != null) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(CrimsonContainer)
                                    .padding(12.dp)
                            ) {
                                Text(
                                    text = uiState.lookupError,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = OffWhiteText
                                )
                            }
                        }

                        Button(
                            onClick = {
                                focusManager.clearFocus()
                                onSubmitZip()
                            },
                            enabled = !uiState.isLookingUp && uiState.lookupInput.isNotBlank(),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = SafetyOrange,
                                contentColor = OffWhiteText,
                                disabledContainerColor = ElevatedCardHigh,
                                disabledContentColor = SubtleSlateText
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .testTag("onboarding_submit_button")
                        ) {
                            if (uiState.isLookingUp) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = OffWhiteText
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Finding your district…",
                                    style = MaterialTheme.typography.labelLarge
                                )
                            } else {
                                Text(
                                    text = stringResource(R.string.onboarding_continue_cta),
                                    style = MaterialTheme.typography.labelLarge
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        OutlinedButton(
                            onClick = { requestLocateMe() },
                            enabled = !uiState.isLookingUp,
                            border = BorderStroke(1.dp, SubtleBorder),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = ElevatedCardHigh,
                                contentColor = OffWhiteText
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("onboarding_locate_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MyLocation,
                                contentDescription = null,
                                tint = MutedSlateText,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Use My Location",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }

                // Secondary actions: Skip straight to ballot or enter a friend's challenge code
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    TextButton(
                        onClick = onSkipToBallot,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("onboarding_skip_button")
                    ) {
                        Text(
                            text = "Skip for now — start voting blind",
                            style = MaterialTheme.typography.labelLarge,
                            color = MutedSlateText
                        )
                    }

                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .border(1.dp, SubtleBorder, RoundedCornerShape(10.dp))
                            .clickable { showChallengeDialog = true }
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                            .testTag("onboarding_enter_challenge_button"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.GroupAdd,
                            contentDescription = "Enter a friend's challenge code",
                            tint = SafetyOrange,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Have a friend's challenge code?",
                            style = MaterialTheme.typography.labelMedium,
                            color = OffWhiteText
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Bottom privacy guarantee
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Lock,
                    contentDescription = "Private by default",
                    tint = SubtleSlateText,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = stringResource(R.string.onboarding_privacy_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = SubtleSlateText
                )
            }
        }
    }

    if (showChallengeDialog) {
        EnterChallengeCodeDialog(
            onSubmit = { raw ->
                showChallengeDialog = false
                onApplyChallengeCode(raw)
            },
            onDismiss = { showChallengeDialog = false }
        )
    }
}

@SuppressLint("MissingPermission")
private fun resolveOnboardingCoarseLocation(
    context: Context,
    onSuccess: (Double, Double) -> Unit,
    onFailure: (String) -> Unit
) {
    val hasPerm = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.ACCESS_COARSE_LOCATION
    ) == PackageManager.PERMISSION_GRANTED
    if (!hasPerm) {
        onFailure("Location permission is required.")
        return
    }
    val manager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
    if (manager == null) {
        onFailure("Location service unavailable. Enter your ZIP code instead.")
        return
    }
    val providers = listOf(
        LocationManager.NETWORK_PROVIDER,
        LocationManager.GPS_PROVIDER,
        LocationManager.PASSIVE_PROVIDER
    )
    val bestLast: Location? = providers.mapNotNull { provider ->
        runCatching {
            if (manager.isProviderEnabled(provider)) manager.getLastKnownLocation(provider) else null
        }.getOrNull()
    }.maxByOrNull { it.time }

    if (bestLast != null) {
        onSuccess(bestLast.latitude, bestLast.longitude)
        return
    }

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        val activeProvider = providers.firstOrNull {
            runCatching { manager.isProviderEnabled(it) }.getOrDefault(false)
        }
        if (activeProvider != null) {
            runCatching {
                manager.getCurrentLocation(
                    activeProvider,
                    null,
                    ContextCompat.getMainExecutor(context)
                ) { loc ->
                    if (loc != null) {
                        onSuccess(loc.latitude, loc.longitude)
                    } else {
                        onFailure("Couldn't get location fix right now. Enter a 5-digit ZIP code instead.")
                    }
                }
            }.onFailure {
                onFailure("Couldn't read device location. Enter a 5-digit ZIP code instead.")
            }
            return
        }
    }
    onFailure("Turn on Location Services or enter a 5-digit ZIP code.")
}
