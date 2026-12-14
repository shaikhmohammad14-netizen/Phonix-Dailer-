package com.example.ui.call

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.Sms
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.model.CallPresentationStyle
import com.example.telecom.EndedCallSummary
import com.example.ui.theme.PhonixDimens
import com.example.ui.theme.PhonixMonoStyles
import com.example.ui.theme.PhonixThemeTokens

/**
 * PHONIX Stitch Call Ended UI — Screen 7 of 7.
 * Displays a calm dimmed amber atmosphere, caller portrait in a smoked ring,
 * frosted Call Summary glass panel (Duration, Line, Telecom Status), quick actions, and Done.
 */
@Composable
fun CallEndedScreen(
    summary: EndedCallSummary,
    presentationStyle: CallPresentationStyle,
    onCallBack: () -> Unit,
    onSendMessage: () -> Unit,
    onOpenContact: () -> Unit,
    onDone: () -> Unit,
    onCycleStyle: (() -> Unit)? = null,
    onToggleTheme: (() -> Unit)? = null,
    topOverlayContent: (@Composable () -> Unit)? = null,
    bottomOverlayPadding: PaddingValues = PaddingValues(0.dp),
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val phonixColors = PhonixThemeTokens.colors

    val callerTitle = when {
        summary.presentationRestricted -> stringResource(id = R.string.call_unknown_caller)
        !summary.callerDisplayName.isNullOrBlank() -> summary.callerDisplayName
        summary.number.isNotBlank() -> summary.number
        else -> stringResource(id = R.string.call_unknown_caller)
    }
    val formattedNumber = if (summary.presentationRestricted) {
        stringResource(id = R.string.call_unknown_caller)
    } else {
        summary.number
    }
    val hasDialableNumber = !summary.presentationRestricted && summary.number.isNotBlank()
    val disconnectLabel = summary.disconnectReason?.takeIf { it.isNotBlank() }
        ?: stringResource(id = R.string.call_ended_reason_default)

    StitchCallCanvas(
        presentationStyle = presentationStyle,
        photoUri = summary.photoUri,
        previewPortraitRes = summary.previewPortraitRes,
        haloIntensity = 0.14f,
        pulsingHalo = false,
        modifier = modifier.testTag("call_ended_screen"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 14.dp)
                .padding(bottomOverlayPadding)
                .widthIn(max = PhonixDimens.MaxContentWidth)
                .align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                topOverlayContent?.invoke()
                StitchCallTopBar(
                    statusText = stringResource(id = R.string.call_badge_ended),
                    statusDotColor = phonixColors.danger,
                    presentationStyle = presentationStyle,
                    onCycleStyle = onCycleStyle,
                    onToggleTheme = onToggleTheme,
                    statusTestTag = "call_ended_status_pill",
                )
            }

            // Calm Caller Identity + Frosted Summary Card
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                StitchCallerAvatar(
                    callerName = callerTitle,
                    photoUri = summary.photoUri,
                    previewPortraitRes = summary.previewPortraitRes,
                    size = 104.dp,
                    ringActive = false,
                    pulsing = false,
                )

                Spacer(modifier = Modifier.height(2.dp))

                Text(
                    text = callerTitle,
                    style = MaterialTheme.typography.displaySmall.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.5).sp,
                    ),
                    color = colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.testTag("call_ended_caller_name"),
                )

                if (formattedNumber.isNotBlank() && formattedNumber != callerTitle) {
                    Text(
                        text = formattedNumber,
                        style = PhonixMonoStyles.callTimer.copy(fontSize = 15.sp),
                        color = colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Frosted Call Summary Card
                StitchGlassDock(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("call_ended_summary_card"),
                    cornerRadius = 24.dp,
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 16.dp),
                ) {
                    EndedSummaryRow(
                        label = stringResource(id = R.string.call_ended_duration_label),
                        value = formatCallElapsed(summary.durationSeconds),
                        valueColor = if (phonixColors.isDark) phonixColors.amberGlow else colorScheme.primary,
                        useMono = true,
                    )
                    summary.accountLabel?.takeIf { it.isNotBlank() }?.let { line ->
                        HorizontalDivider(
                            color = colorScheme.outlineVariant.copy(alpha = 0.55f),
                            modifier = Modifier.padding(vertical = 10.dp),
                        )
                        EndedSummaryRow(
                            label = stringResource(id = R.string.call_ended_line_label),
                            value = line,
                            valueColor = colorScheme.onSurface,
                            useMono = true,
                        )
                    }
                    HorizontalDivider(
                        color = colorScheme.outlineVariant.copy(alpha = 0.55f),
                        modifier = Modifier.padding(vertical = 10.dp),
                    )
                    EndedSummaryRow(
                        label = stringResource(id = R.string.call_ended_reason_label),
                        value = disconnectLabel,
                        valueColor = colorScheme.onSurfaceVariant,
                        useMono = false,
                    )
                }
            }

            // Quick Action Pills + Done Primary Button
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                if (hasDialableNumber) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        StitchActionPill(
                            icon = Icons.Rounded.Call,
                            label = stringResource(id = R.string.call_ended_action_callback),
                            onClick = onCallBack,
                            testTag = "call_ended_callback_button",
                            accentTint = phonixColors.success,
                        )
                        StitchActionPill(
                            icon = Icons.Outlined.Sms,
                            label = stringResource(id = R.string.call_action_message),
                            onClick = onSendMessage,
                            testTag = "call_ended_message_button",
                            accentTint = phonixColors.amberGlow,
                        )
                        StitchActionPill(
                            icon = Icons.Outlined.PersonOutline,
                            label = stringResource(id = R.string.call_ended_action_contact),
                            onClick = onOpenContact,
                            testTag = "call_ended_contact_button",
                            accentTint = phonixColors.amberSoft,
                        )
                    }
                }

                Surface(
                    onClick = onDone,
                    modifier = Modifier
                        .fillMaxWidth()
                        .sizeIn(minHeight = 54.dp)
                        .testTag("call_ended_done_button"),
                    shape = CircleShape,
                    color = phonixColors.amberGlow,
                    border = BorderStroke(1.dp, phonixColors.amberBright.copy(alpha = 0.50f)),
                    shadowElevation = 6.dp,
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 14.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = stringResource(id = R.string.call_ended_action_done),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color(0xFF280D00),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EndedSummaryRow(
    label: String,
    value: String,
    valueColor: Color,
    useMono: Boolean,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = if (useMono) {
                PhonixMonoStyles.callTimer.copy(fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            } else {
                MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
            },
            color = valueColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
