package com.example.ui.incoming

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.model.CallPresentationStyle
import com.example.telecom.ActiveCallModel
import com.example.ui.components.PhonixEmptyStateCard
import com.example.ui.components.PhonixGlassPanel
import com.example.ui.components.PhonixMilestonePill
import com.example.ui.components.PhonixSubScreenTopBar
import com.example.ui.theme.PhonixDimens
import com.example.ui.theme.PhonixMonoStyles
import com.example.ui.theme.PhonixThemeTokens
import com.example.util.T9ContactMatcher

@Composable
fun IncomingCallScreen(
    call: ActiveCallModel?,
    presentationStyle: CallPresentationStyle,
    onAnswer: () -> Unit,
    onDecline: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val phonixColors = PhonixThemeTokens.colors

    Column(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = PhonixDimens.MaxContentWidth),
    ) {
        PhonixSubScreenTopBar(
            title = stringResource(id = R.string.incoming_call_title),
            onBack = onBack,
        )

        if (call == null) {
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
            return
        }

        val callerTitle = when {
            call.presentationRestricted -> stringResource(id = R.string.call_private_number)
            !call.callerDisplayName.isNullOrBlank() -> call.callerDisplayName
            call.number.isNotBlank() -> call.number
            else -> stringResource(id = R.string.call_unknown_caller)
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = PhonixDimens.PageHorizontal, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                PhonixMilestonePill(
                    text = stringResource(id = R.string.call_status_ringing),
                    modifier = Modifier
                        .semantics { liveRegion = LiveRegionMode.Polite }
                        .testTag("incoming_status_pill"),
                )
                if (!call.accountLabel.isNullOrBlank()) {
                    Text(
                        text = call.accountLabel,
                        style = PhonixMonoStyles.badge,
                        color = colorScheme.onSurfaceVariant,
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            PhonixGlassPanel(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                elevated = presentationStyle == CallPresentationStyle.AURORA,
                contentPadding = PaddingValues(28.dp),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (presentationStyle != CallPresentationStyle.MINIMAL) {
                        val avatarSize = if (presentationStyle == CallPresentationStyle.PORTRAIT) 116.dp else 88.dp
                        Box(
                            modifier = Modifier
                                .size(avatarSize)
                                .clip(CircleShape)
                                .background(phonixColors.amberGlow.copy(alpha = 0.16f))
                                .border(1.5.dp, phonixColors.amberGlow.copy(alpha = 0.45f), CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            val initials = T9ContactMatcher.initialsFor(call.callerDisplayName)
                            if (!call.callerDisplayName.isNullOrBlank()) {
                                Text(
                                    text = initials,
                                    style = MaterialTheme.typography.displayMedium,
                                    color = phonixColors.amberGlow,
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Outlined.PersonOutline,
                                    contentDescription = null,
                                    tint = phonixColors.amberGlow,
                                    modifier = Modifier.size(44.dp),
                                )
                            }
                        }
                    }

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
                }
            }

            Spacer(modifier = Modifier.height(32.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 20.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Surface(
                        onClick = onDecline,
                        modifier = Modifier
                            .size(72.dp)
                            .testTag("incoming_decline_button"),
                        shape = CircleShape,
                        color = phonixColors.danger,
                        shadowElevation = 6.dp,
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.CallEnd,
                                contentDescription = stringResource(id = R.string.incoming_call_action_decline),
                                tint = Color.White,
                                modifier = Modifier.size(32.dp),
                            )
                        }
                    }
                    Text(
                        text = stringResource(id = R.string.incoming_call_action_decline),
                        style = MaterialTheme.typography.labelLarge,
                        color = colorScheme.onSurface,
                    )
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Surface(
                        onClick = onAnswer,
                        modifier = Modifier
                            .size(72.dp)
                            .testTag("incoming_answer_button"),
                        shape = CircleShape,
                        color = phonixColors.success,
                        shadowElevation = 6.dp,
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Call,
                                contentDescription = stringResource(id = R.string.incoming_call_action_answer),
                                tint = Color.White,
                                modifier = Modifier.size(32.dp),
                            )
                        }
                    }
                    Text(
                        text = stringResource(id = R.string.incoming_call_action_answer),
                        style = MaterialTheme.typography.labelLarge,
                        color = colorScheme.onSurface,
                    )
                }
            }
        }
    }
}

fun CallPresentationStyle.labelRes(): Int = when (this) {
    CallPresentationStyle.AURORA -> R.string.call_style_aurora_name
    CallPresentationStyle.PORTRAIT -> R.string.call_style_portrait_name
    CallPresentationStyle.MINIMAL -> R.string.call_style_minimal_name
}
