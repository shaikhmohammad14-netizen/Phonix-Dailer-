package com.example.ui.call

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.MicOff
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.PhoneInTalk
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.telecom.AudioRoute
import com.example.telecom.CallStatus
import com.example.telecom.TelecomCallSnapshot
import com.example.ui.theme.PhonixDimens
import com.example.ui.theme.PhonixMonoStyles
import com.example.ui.theme.PhonixThemeTokens
import kotlinx.coroutines.delay

/**
 * Interactive in-app real Telecom call bar.
 * Shown ONLY when a real Android Telecom call is live (never simulated/demo).
 * Gives instant access to real Mute, Speaker, Answer/Decline, and End Call controls,
 * and opens the full-screen CallActivity on tap.
 */
@Composable
fun LiveActiveCallBar(
    snapshot: TelecomCallSnapshot,
    onOpenCallScreen: () -> Unit,
    onAnswer: () -> Unit,
    onDecline: () -> Unit,
    onToggleMute: () -> Unit,
    onToggleSpeaker: () -> Unit,
    onEndCall: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val liveCalls = snapshot.allCalls.filter { it.status != CallStatus.DISCONNECTED }
    val targetCall = snapshot.waitingCall ?: snapshot.primaryCall?.takeIf { it.status != CallStatus.DISCONNECTED }
        ?: return

    val colorScheme = MaterialTheme.colorScheme
    val phonixColors = PhonixThemeTokens.colors
    val isIncoming = targetCall.status == CallStatus.RINGING
    val isOnHold = targetCall.status == CallStatus.HOLDING
    val isSpeaker = snapshot.audioState.activeRoute == AudioRoute.SPEAKER

    var elapsedSeconds by remember(targetCall.id, targetCall.connectTimeMillis, targetCall.status) {
        mutableLongStateOf(
            if (targetCall.connectTimeMillis > 0L) {
                ((System.currentTimeMillis() - targetCall.connectTimeMillis) / 1000L).coerceAtLeast(0L)
            } else {
                0L
            },
        )
    }

    LaunchedEffect(targetCall.id, targetCall.connectTimeMillis, targetCall.status) {
        if (targetCall.status == CallStatus.ACTIVE && targetCall.connectTimeMillis > 0L) {
            while (true) {
                elapsedSeconds = ((System.currentTimeMillis() - targetCall.connectTimeMillis) / 1000L)
                    .coerceAtLeast(0L)
                delay(1000L)
            }
        }
    }

    val callerTitle = when {
        targetCall.presentationRestricted -> stringResource(id = R.string.call_private_number)
        !targetCall.callerDisplayName.isNullOrBlank() -> targetCall.callerDisplayName
        targetCall.number.isNotBlank() -> targetCall.number
        else -> stringResource(id = R.string.call_unknown_caller)
    }

    val liveSubtitle = when {
        isIncoming -> stringResource(id = R.string.call_status_ringing)
        targetCall.status == CallStatus.DIALING || targetCall.status == CallStatus.NEW ->
            stringResource(id = R.string.call_status_dialing)
        targetCall.status == CallStatus.CONNECTING ->
            stringResource(id = R.string.call_status_connecting)
        isOnHold -> stringResource(id = R.string.call_status_holding)
        targetCall.connectTimeMillis > 0L -> formatCallElapsed(elapsedSeconds)
        else -> stringResource(id = R.string.call_status_active)
    }

    val accentColor = when {
        isIncoming -> phonixColors.amberGlow
        isOnHold -> phonixColors.amberSoft
        else -> phonixColors.success
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .clip(RoundedCornerShape(22.dp))
            .clickable(role = Role.Button, onClick = onOpenCallScreen)
            .testTag("return_to_call_banner"),
        shape = RoundedCornerShape(22.dp),
        color = if (phonixColors.isDark) {
            colorScheme.surfaceContainerHigh.copy(alpha = 0.96f)
        } else {
            colorScheme.surfaceContainerLowest.copy(alpha = 0.96f)
        },
        border = BorderStroke(1.2.dp, accentColor.copy(alpha = 0.65f)),
        shadowElevation = 6.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(accentColor.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.PhoneInTalk,
                    contentDescription = stringResource(id = R.string.live_call_bar_open_screen),
                    tint = accentColor,
                    modifier = Modifier.size(20.dp),
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = callerTitle,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(accentColor),
                    )
                    Text(
                        text = liveSubtitle,
                        style = PhonixMonoStyles.badge,
                        color = accentColor,
                        maxLines = 1,
                    )
                    if (liveCalls.size > 1) {
                        Text(
                            text = "· " + stringResource(id = R.string.live_call_bar_multiple_count, liveCalls.size),
                            style = MaterialTheme.typography.labelSmall,
                            color = colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                    }
                }
            }

            if (isIncoming) {
                LiveBarRoundAction(
                    icon = Icons.Rounded.CallEnd,
                    contentDescription = stringResource(id = R.string.live_call_bar_cd_decline),
                    containerColor = phonixColors.danger,
                    contentColor = Color.White,
                    testTag = "live_call_bar_decline_button",
                    onClick = onDecline,
                )
                LiveBarRoundAction(
                    icon = Icons.Rounded.Call,
                    contentDescription = stringResource(id = R.string.live_call_bar_cd_answer),
                    containerColor = phonixColors.success,
                    contentColor = Color.White,
                    testTag = "live_call_bar_answer_button",
                    onClick = onAnswer,
                )
            } else {
                LiveBarRoundAction(
                    icon = if (snapshot.audioState.isMuted) Icons.Outlined.MicOff else Icons.Outlined.Mic,
                    contentDescription = stringResource(id = R.string.live_call_bar_cd_mute),
                    containerColor = if (snapshot.audioState.isMuted) {
                        phonixColors.amberGlow
                    } else {
                        colorScheme.surfaceContainer
                    },
                    contentColor = if (snapshot.audioState.isMuted) Color(0xFF2E1000) else colorScheme.onSurface,
                    testTag = "live_call_bar_mute_button",
                    onClick = onToggleMute,
                )
                LiveBarRoundAction(
                    icon = Icons.AutoMirrored.Outlined.VolumeUp,
                    contentDescription = stringResource(id = R.string.live_call_bar_cd_speaker),
                    containerColor = if (isSpeaker) {
                        phonixColors.amberGlow
                    } else {
                        colorScheme.surfaceContainer
                    },
                    contentColor = if (isSpeaker) Color(0xFF2E1000) else colorScheme.onSurface,
                    testTag = "live_call_bar_speaker_button",
                    onClick = onToggleSpeaker,
                )
                LiveBarRoundAction(
                    icon = Icons.Rounded.CallEnd,
                    contentDescription = stringResource(id = R.string.live_call_bar_cd_end),
                    containerColor = phonixColors.danger,
                    contentColor = Color.White,
                    testTag = "live_call_bar_end_button",
                    onClick = onEndCall,
                )
            }
        }
    }
}

@Composable
private fun LiveBarRoundAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    containerColor: Color,
    contentColor: Color,
    testTag: String,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .sizeIn(minWidth = PhonixDimens.TouchTargetMin, minHeight = PhonixDimens.TouchTargetMin)
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .testTag(testTag),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier = Modifier.size(38.dp),
            shape = CircleShape,
            color = containerColor,
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = contentDescription,
                    tint = contentColor,
                    modifier = Modifier.size(19.dp),
                )
            }
        }
    }
}

/**
 * Compact onboarding card shown when PHONIX is not yet the system Default Phone App,
 * explaining that Android routes real incoming & active calls into PHONIX's Call UI
 * once ROLE_DIALER is granted.
 */
@Composable
fun DefaultDialerRealCallBanner(
    onRequestDefaultDialer: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val phonixColors = PhonixThemeTokens.colors

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 14.dp, vertical = 6.dp)
            .testTag("default_dialer_onboarding_banner"),
        shape = RoundedCornerShape(18.dp),
        color = colorScheme.surfaceContainer.copy(alpha = if (phonixColors.isDark) 0.90f else 0.95f),
        border = BorderStroke(1.dp, phonixColors.amberGlow.copy(alpha = 0.45f)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Outlined.PhoneAndroid,
                contentDescription = null,
                tint = if (phonixColors.isDark) phonixColors.amberBright else colorScheme.primary,
                modifier = Modifier.size(22.dp),
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(id = R.string.default_dialer_banner_title),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = stringResource(id = R.string.default_dialer_banner_body),
                    style = MaterialTheme.typography.bodySmall,
                    color = colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Surface(
                onClick = onRequestDefaultDialer,
                shape = CircleShape,
                color = phonixColors.amberGlow,
                modifier = Modifier
                    .sizeIn(minHeight = 40.dp)
                    .testTag("default_dialer_banner_set_button"),
            ) {
                Box(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(id = R.string.default_dialer_banner_action),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color(0xFF280D00),
                    )
                }
            }
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("default_dialer_banner_dismiss_button"),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Close,
                    contentDescription = stringResource(id = R.string.action_close),
                    tint = colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}
