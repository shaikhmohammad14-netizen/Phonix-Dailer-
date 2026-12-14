package com.example.ui.incoming

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.model.CallPresentationStyle
import com.example.telecom.ActiveCallModel
import com.example.ui.call.StitchActionPill
import com.example.ui.call.StitchAnswerCallButton
import com.example.ui.call.StitchCallCanvas
import com.example.ui.call.StitchCallTopBar
import com.example.ui.call.StitchCallerAvatar
import com.example.ui.call.StitchEndCallButton
import com.example.ui.call.StitchGlassDock
import com.example.ui.components.PhonixEmptyStateCard
import com.example.ui.components.PhonixSubScreenTopBar
import com.example.ui.theme.PhonixDimens
import com.example.ui.theme.PhonixMonoStyles
import com.example.ui.theme.PhonixThemeTokens

/**
 * PHONIX Screen 1 — Incoming Call UI (faithful native implementation of phonix_incoming_call.html).
 */
@Composable
fun IncomingCallScreen(
    call: ActiveCallModel?,
    presentationStyle: CallPresentationStyle,
    onAnswer: () -> Unit,
    onDecline: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    onDeclineWithMessage: ((String) -> Unit)? = null,
    onRemind: (() -> Unit)? = null,
    onCycleStyle: (() -> Unit)? = null,
    onToggleTheme: (() -> Unit)? = null,
    topOverlayContent: (@Composable () -> Unit)? = null,
    bottomOverlayPadding: PaddingValues = PaddingValues(0.dp),
) {
    val colorScheme = MaterialTheme.colorScheme
    val phonixColors = PhonixThemeTokens.colors
    var showQuickReplyDialog by remember { mutableStateOf(false) }
    var reminderNoted by remember { mutableStateOf(false) }

    if (call == null) {
        Column(
            modifier = modifier
                .fillMaxSize()
                .widthIn(max = PhonixDimens.MaxContentWidth),
        ) {
            PhonixSubScreenTopBar(
                title = stringResource(id = R.string.incoming_call_title),
                onBack = onBack,
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .navigationBarsPadding()
                    .padding(horizontal = PhonixDimens.PageHorizontal, vertical = 20.dp),
            ) {
                PhonixEmptyStateCard(
                    icon = Icons.Rounded.Call,
                    title = stringResource(id = R.string.call_no_active_banner),
                    body = stringResource(id = R.string.call_no_active_desc),
                )
            }
        }
        return
    }

    val callerTitle = when {
        call.presentationRestricted -> stringResource(id = R.string.call_private_number)
        !call.callerDisplayName.isNullOrBlank() -> call.callerDisplayName
        call.number.isNotBlank() -> call.number
        else -> stringResource(id = R.string.call_unknown_caller)
    }

    val badgeText = if (!call.accountLabel.isNullOrBlank()) {
        stringResource(id = R.string.call_badge_incoming_sim, call.accountLabel)
    } else {
        stringResource(id = R.string.call_badge_incoming_default)
    }

    val subtitleText = if (!call.callerDisplayName.isNullOrBlank() && !call.presentationRestricted) {
        stringResource(id = R.string.call_verified_mobile)
    } else {
        stringResource(id = R.string.call_incoming_subtitle)
    }

    val avatarSize = if (presentationStyle == CallPresentationStyle.MINIMAL) 80.dp else 128.dp

    StitchCallCanvas(
        presentationStyle = presentationStyle,
        photoUri = call.photoUri,
        previewPortraitRes = call.previewPortraitRes,
        haloIntensity = 0.26f,
        pulsingHalo = true,
        modifier = modifier,
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = PhonixDimens.MaxContentWidth)
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(bottomOverlayPadding)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = PhonixDimens.PageHorizontal, vertical = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    topOverlayContent?.invoke()
                    StitchCallTopBar(
                        statusText = badgeText,
                        statusDotColor = phonixColors.amberGlow,
                        presentationStyle = presentationStyle,
                        onCycleStyle = onCycleStyle,
                        onToggleTheme = onToggleTheme,
                        statusTestTag = "incoming_status_pill",
                    )
                }

                // Center Caller Identity Hero
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    StitchCallerAvatar(
                        callerName = call.callerDisplayName,
                        photoUri = call.photoUri,
                        previewPortraitRes = call.previewPortraitRes,
                        size = avatarSize,
                        ringActive = true,
                        pulsing = true,
                    )

                    val identityContent: @Composable () -> Unit = {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = callerTitle,
                                style = MaterialTheme.typography.displayMedium,
                                color = colorScheme.onSurface,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.testTag("incoming_caller_title"),
                            )
                            if (!call.presentationRestricted &&
                                call.number.isNotBlank() &&
                                call.number != callerTitle
                            ) {
                                Text(
                                    text = call.number,
                                    style = PhonixMonoStyles.callTimer,
                                    color = colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                )
                            }
                            Text(
                                text = subtitleText,
                                style = MaterialTheme.typography.labelSmall,
                                color = phonixColors.amberGlow,
                                modifier = Modifier.padding(top = 4.dp),
                            )
                        }
                    }

                    if (presentationStyle == CallPresentationStyle.MINIMAL) {
                        StitchGlassDock(
                            cornerRadius = 28.dp,
                            contentPadding = PaddingValues(horizontal = 24.dp, vertical = 18.dp),
                        ) {
                            Box(
                                modifier = Modifier.fillMaxWidth(),
                                contentAlignment = Alignment.Center,
                            ) {
                                identityContent()
                            }
                        }
                    } else {
                        identityContent()
                    }

                    // Stitch Quick Reply & Remind Pills
                    Row(
                        modifier = Modifier.padding(top = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        StitchActionPill(
                            icon = Icons.Outlined.ChatBubbleOutline,
                            label = stringResource(id = R.string.call_action_message),
                            onClick = { showQuickReplyDialog = true },
                            testTag = "incoming_message_pill",
                        )
                        StitchActionPill(
                            icon = Icons.Outlined.Alarm,
                            label = stringResource(id = R.string.call_action_remind),
                            onClick = {
                                reminderNoted = true
                                onRemind?.invoke()
                            },
                            testTag = "incoming_remind_pill",
                        )
                    }

                    AnimatedVisibility(visible = reminderNoted) {
                        Text(
                            text = stringResource(id = R.string.call_remind_feedback),
                            style = MaterialTheme.typography.labelSmall,
                            color = phonixColors.amberGlow,
                        )
                    }
                }

                // Bottom Answer / Decline Controls (Portrait style wraps in frosted glass dock)
                val actionButtonsRow: @Composable () -> Unit = {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceAround,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        StitchEndCallButton(
                            contentDescription = stringResource(id = R.string.incoming_call_action_decline),
                            label = stringResource(id = R.string.incoming_call_action_decline),
                            onClick = onDecline,
                            testTag = "incoming_decline_button",
                        )
                        StitchAnswerCallButton(
                            contentDescription = stringResource(id = R.string.incoming_call_action_answer),
                            label = stringResource(id = R.string.incoming_call_action_answer),
                            onClick = onAnswer,
                            testTag = "incoming_answer_button",
                        )
                    }
                }

                if (presentationStyle == CallPresentationStyle.PORTRAIT) {
                    StitchGlassDock(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp),
                        cornerRadius = 32.dp,
                        contentPadding = PaddingValues(vertical = 18.dp, horizontal = 16.dp),
                    ) {
                        actionButtonsRow()
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp),
                    ) {
                        actionButtonsRow()
                    }
                }
            }
        }
    }

    if (showQuickReplyDialog) {
        val replies = listOf(
            stringResource(id = R.string.call_quick_reply_1),
            stringResource(id = R.string.call_quick_reply_2),
            stringResource(id = R.string.call_quick_reply_3),
        )
        AlertDialog(
            onDismissRequest = { showQuickReplyDialog = false },
            title = {
                Text(
                    text = stringResource(id = R.string.call_quick_reply_title),
                    style = MaterialTheme.typography.titleLarge,
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    replies.forEachIndexed { index, reply ->
                        if (index > 0) {
                            HorizontalDivider(color = colorScheme.outlineVariant)
                        }
                        Text(
                            text = reply,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colorScheme.onSurface,
                            modifier = Modifier
                                .fillMaxWidth()
                                .sizeIn(minHeight = PhonixDimens.TouchTargetMin)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(role = Role.Button) {
                                    showQuickReplyDialog = false
                                    if (onDeclineWithMessage != null) {
                                        onDeclineWithMessage(reply)
                                    } else {
                                        onDecline()
                                    }
                                }
                                .padding(vertical = 12.dp, horizontal = 8.dp)
                                .testTag("incoming_quick_reply_$index"),
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showQuickReplyDialog = false }) {
                    Text(
                        text = stringResource(id = R.string.action_cancel),
                        color = phonixColors.amberGlow,
                    )
                }
            },
        )
    }
}

fun CallPresentationStyle.labelRes(): Int = when (this) {
    CallPresentationStyle.AURORA -> R.string.call_style_aurora_name
    CallPresentationStyle.PORTRAIT -> R.string.call_style_portrait_name
    CallPresentationStyle.MINIMAL -> R.string.call_style_minimal_name
}
