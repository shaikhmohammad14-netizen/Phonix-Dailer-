package com.example.ui.call

import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import androidx.annotation.DrawableRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.accessibility.rememberReducedMotionEnabled
import com.example.domain.model.CallPresentationStyle
import com.example.telecom.AudioRoute
import com.example.telecom.CallAudioSnapshot
import com.example.ui.theme.PhonixDimens
import com.example.ui.theme.PhonixMonoStyles
import com.example.ui.theme.PhonixThemeTokens
import com.example.util.DialStringFormatter
import com.example.util.T9ContactMatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Safely decodes an on-device ContactsContract photo URI off the main thread.
 * Never makes network calls.
 */
@Composable
fun rememberContactPhotoBitmap(photoUri: String?): ImageBitmap? {
    val context = LocalContext.current
    var bitmap by remember(photoUri) { mutableStateOf<ImageBitmap?>(null) }

    LaunchedEffect(photoUri) {
        if (photoUri.isNullOrBlank()) {
            bitmap = null
            return@LaunchedEffect
        }
        bitmap = withContext(Dispatchers.IO) {
            runCatching {
                context.contentResolver.openInputStream(Uri.parse(photoUri))?.use { stream ->
                    BitmapFactory.decodeStream(stream)?.asImageBitmap()
                }
            }.getOrNull()
        }
    }
    return bitmap
}

/**
 * Full-bleed Stitch call atmosphere:
 * - Midnight Amber (#131316) or Crystal Light (#FBF8F4) surface
 * - Optional blurred Portrait backdrop (CallPresentationStyle.PORTRAIT)
 * - Centered warm amber ambient radial halo (#F97316) with optional breathing pulse
 */
@Composable
fun StitchCallCanvas(
    presentationStyle: CallPresentationStyle,
    photoUri: String?,
    @DrawableRes previewPortraitRes: Int?,
    haloIntensity: Float = 0.25f,
    pulsingHalo: Boolean = false,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val phonixColors = PhonixThemeTokens.colors
    val reducedMotion = rememberReducedMotionEnabled()
    val contactBitmap = rememberContactPhotoBitmap(photoUri)

    val pulseScale = if (pulsingHalo && !reducedMotion) {
        val transition = rememberInfiniteTransition(label = "amber_halo_pulse")
        val value by transition.animateFloat(
            initialValue = 0.94f,
            targetValue = 1.08f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1800, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "halo_scale",
        )
        value
    } else {
        1f
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colorScheme.background),
    ) {
        // Full-bleed blurred portrait backdrop when Portrait style is active
        if (presentationStyle == CallPresentationStyle.PORTRAIT &&
            (previewPortraitRes != null || contactBitmap != null)
        ) {
            val blurModifier = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                Modifier.blur(18.dp)
            } else {
                Modifier
            }
            val backdropAlpha = if (phonixColors.isDark) 0.30f else 0.35f
            if (previewPortraitRes != null) {
                Image(
                    painter = painterResource(id = previewPortraitRes),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer(scaleX = 1.1f, scaleY = 1.1f)
                        .then(blurModifier)
                        .alpha(backdropAlpha),
                )
            } else if (contactBitmap != null) {
                Image(
                    bitmap = contactBitmap,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer(scaleX = 1.1f, scaleY = 1.1f)
                        .then(blurModifier)
                        .alpha(backdropAlpha),
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                colorScheme.background.copy(alpha = 0.80f),
                                colorScheme.background.copy(alpha = 0.58f),
                                colorScheme.background,
                            ),
                        ),
                    ),
            )
        }

        // Warm Amber Ambient Halo (Stitch top-centered radial glow)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawBehind {
                    val haloCenter = Offset(size.width * 0.5f, size.height * 0.28f)
                    val haloRadius = (size.minDimension * 0.62f) * pulseScale
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                phonixColors.amberGlow.copy(alpha = haloIntensity),
                                phonixColors.amberSoft.copy(alpha = haloIntensity * 0.35f),
                                Color.Transparent,
                            ),
                            center = haloCenter,
                            radius = haloRadius,
                        ),
                        center = haloCenter,
                        radius = haloRadius,
                    )
                },
        )

        content()
    }
}

/**
 * Stitch top status header bar for all 7 call screens.
 */
@Composable
fun StitchCallTopBar(
    statusText: String,
    statusDotColor: Color,
    presentationStyle: CallPresentationStyle? = null,
    onCycleStyle: (() -> Unit)? = null,
    onToggleTheme: (() -> Unit)? = null,
    timerText: String? = null,
    trailingChipLabel: String? = null,
    trailingChipTestTag: String? = null,
    onTrailingChipClick: (() -> Unit)? = null,
    statusTestTag: String = "call_status_pill",
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val phonixColors = PhonixThemeTokens.colors

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        // Left frosted status capsule
        Surface(
            modifier = Modifier
                .semantics { liveRegion = LiveRegionMode.Polite }
                .testTag(statusTestTag),
            shape = CircleShape,
            color = colorScheme.surfaceContainer.copy(alpha = if (phonixColors.isDark) 0.78f else 0.86f),
            border = BorderStroke(1.dp, colorScheme.outlineVariant),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(statusDotColor),
                )
                Text(
                    text = statusText.uppercase(),
                    style = PhonixMonoStyles.badge,
                    color = colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        // Right cluster: optional trailing chip, style cycle pill, theme toggle, live timer
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (trailingChipLabel != null && onTrailingChipClick != null) {
                Surface(
                    onClick = onTrailingChipClick,
                    shape = CircleShape,
                    color = phonixColors.amberGlow.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, phonixColors.amberGlow.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .sizeIn(minHeight = 36.dp)
                        .let { if (trailingChipTestTag != null) it.testTag(trailingChipTestTag) else it },
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = trailingChipLabel,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = if (phonixColors.isDark) phonixColors.amberBright else colorScheme.primary,
                        )
                    }
                }
            }

            if (presentationStyle != null && onCycleStyle != null) {
                val styleShortLabel = when (presentationStyle) {
                    CallPresentationStyle.AURORA -> "Aurora"
                    CallPresentationStyle.PORTRAIT -> "Portrait"
                    CallPresentationStyle.MINIMAL -> "Minimal"
                }
                Surface(
                    onClick = onCycleStyle,
                    shape = CircleShape,
                    color = phonixColors.amberGlow.copy(alpha = 0.15f),
                    modifier = Modifier
                        .sizeIn(minHeight = 36.dp)
                        .testTag("call_style_cycle_button"),
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = styleShortLabel,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = if (phonixColors.isDark) phonixColors.amberBright else colorScheme.primary,
                        )
                    }
                }
            }

            if (onToggleTheme != null) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .clickable(role = Role.Button, onClick = onToggleTheme)
                        .testTag("call_theme_toggle_button"),
                    contentAlignment = Alignment.Center,
                ) {
                    Surface(
                        modifier = Modifier.size(34.dp),
                        shape = CircleShape,
                        color = colorScheme.surfaceContainer.copy(alpha = if (phonixColors.isDark) 0.78f else 0.86f),
                        border = BorderStroke(1.dp, colorScheme.outlineVariant),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (phonixColors.isDark) {
                                    Icons.Outlined.LightMode
                                } else {
                                    Icons.Outlined.DarkMode
                                },
                                contentDescription = stringResource(id = R.string.cd_toggle_theme),
                                tint = colorScheme.onSurface,
                                modifier = Modifier.size(17.dp),
                            )
                        }
                    }
                }
            }

            if (timerText != null) {
                Text(
                    text = timerText,
                    style = PhonixMonoStyles.callTimer.copy(
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = if (phonixColors.isDark) phonixColors.amberGlow else colorScheme.primary,
                    modifier = Modifier
                        .padding(start = 2.dp)
                        .testTag("call_header_timer"),
                )
            }
        }
    }
}

/**
 * Stitch Caller Portrait inside the signature glowing amber gradient ring + background cutout border.
 */
@Composable
fun StitchCallerAvatar(
    callerName: String?,
    photoUri: String?,
    @DrawableRes previewPortraitRes: Int?,
    size: Dp = 112.dp,
    ringActive: Boolean = true,
    pulsing: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val phonixColors = PhonixThemeTokens.colors
    val reducedMotion = rememberReducedMotionEnabled()
    val contactBitmap = rememberContactPhotoBitmap(photoUri)

    val ringScale = if (pulsing && !reducedMotion) {
        val transition = rememberInfiniteTransition(label = "avatar_ring_pulse")
        val value by transition.animateFloat(
            initialValue = 1f,
            targetValue = 1.07f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1500, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "ring_scale",
        )
        value
    } else {
        1f
    }

    val ringBrush = if (ringActive) {
        Brush.linearGradient(
            colors = listOf(
                phonixColors.amberGlow,
                phonixColors.amberBright,
                phonixColors.amberSoft,
            ),
        )
    } else {
        Brush.linearGradient(
            colors = listOf(
                colorScheme.outlineVariant,
                colorScheme.outline.copy(alpha = 0.6f),
            ),
        )
    }

    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center,
    ) {
        // Outer amber bloom behind the avatar ring
        if (ringActive) {
            Box(
                modifier = Modifier
                    .size(size + 34.dp)
                    .graphicsLayer(scaleX = ringScale, scaleY = ringScale)
                    .drawBehind {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    phonixColors.amberGlow.copy(alpha = 0.34f),
                                    Color.Transparent,
                                ),
                            ),
                        )
                    },
            )
        }

        // Gradient amber frame (p-1.5 = 6.dp)
        Box(
            modifier = Modifier
                .size(size + 12.dp)
                .clip(CircleShape)
                .background(ringBrush)
                .padding(5.dp),
            contentAlignment = Alignment.Center,
        ) {
            // Crisp 4.dp background cutout ring around the portrait
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
                    .background(colorScheme.background)
                    .padding(3.5.dp)
                    .clip(CircleShape)
                    .background(phonixColors.amberGlow.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                when {
                    previewPortraitRes != null -> {
                        Image(
                            painter = painterResource(id = previewPortraitRes),
                            contentDescription = callerName,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                    contactBitmap != null -> {
                        Image(
                            bitmap = contactBitmap,
                            contentDescription = callerName,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                    !callerName.isNullOrBlank() -> {
                        Text(
                            text = T9ContactMatcher.initialsFor(callerName),
                            style = if (size >= 100.dp) {
                                MaterialTheme.typography.displayMedium
                            } else {
                                MaterialTheme.typography.headlineMedium
                            },
                            color = phonixColors.amberGlow,
                        )
                    }
                    else -> {
                        Icon(
                            imageVector = Icons.Outlined.PersonOutline,
                            contentDescription = null,
                            tint = phonixColors.amberGlow,
                            modifier = Modifier.size(size * 0.42f),
                        )
                    }
                }
            }
        }
    }
}

/**
 * Stitch frosted glass panel matching `.glass-panel` in both Midnight Amber and Crystal Light.
 */
@Composable
fun StitchGlassDock(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 28.dp,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val phonixColors = PhonixThemeTokens.colors
    val shape = RoundedCornerShape(cornerRadius)
    Surface(
        modifier = modifier,
        shape = shape,
        color = colorScheme.surfaceContainer.copy(alpha = if (phonixColors.isDark) 0.78f else 0.84f),
        border = BorderStroke(1.dp, colorScheme.outlineVariant),
        shadowElevation = if (phonixColors.isDark) 8.dp else 6.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            phonixColors.glassHighlight.copy(alpha = if (phonixColors.isDark) 0.08f else 0.40f),
                            Color.Transparent,
                        ),
                    ),
                )
                .padding(contentPadding),
            content = content,
        )
    }
}

/**
 * Stitch Call Control Tile with circular `icon-well` (48.dp) + label.
 * Dark mode inactive: amber-bright icon on dark surfaceContainerHigh; Active: solid #F97316 amberGlow.
 */
@Composable
fun StitchControlTile(
    icon: ImageVector,
    label: String,
    active: Boolean,
    enabled: Boolean,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val phonixColors = PhonixThemeTokens.colors

    val targetBg = when {
        active -> phonixColors.amberGlow
        phonixColors.isDark -> colorScheme.surfaceContainerHigh.copy(alpha = 0.88f)
        else -> colorScheme.surfaceContainerLowest.copy(alpha = 0.90f)
    }
    val targetBorder = if (active) phonixColors.amberGlow else colorScheme.outlineVariant
    val targetIconTint = when {
        active -> Color(0xFF341100)
        !enabled -> colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
        phonixColors.isDark -> phonixColors.amberBright
        else -> colorScheme.onSurface
    }

    val animatedBg by animateColorAsState(targetBg, tween(160), label = "ctrl_bg")
    val animatedTint by animateColorAsState(targetIconTint, tween(160), label = "ctrl_tint")

    Column(
        modifier = modifier
            .sizeIn(minWidth = 76.dp, minHeight = 76.dp)
            .clip(RoundedCornerShape(20.dp))
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(vertical = 6.dp, horizontal = 4.dp)
            .testTag(testTag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Surface(
            modifier = Modifier.size(50.dp),
            shape = CircleShape,
            color = animatedBg,
            border = BorderStroke(1.dp, targetBorder),
            shadowElevation = if (active) 4.dp else 1.dp,
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = animatedTint,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (enabled) colorScheme.onSurface else colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * Stitch circular End / Decline call button wrapped in a frosted glass halo ring.
 */
@Composable
fun StitchEndCallButton(
    contentDescription: String,
    onClick: () -> Unit,
    testTag: String,
    label: String? = null,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val phonixColors = PhonixThemeTokens.colors

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Surface(
            shape = CircleShape,
            color = colorScheme.surfaceContainer.copy(alpha = 0.72f),
            border = BorderStroke(1.dp, colorScheme.outlineVariant),
        ) {
            Box(modifier = Modifier.padding(6.dp)) {
                Surface(
                    onClick = onClick,
                    modifier = Modifier
                        .size(64.dp)
                        .testTag(testTag),
                    shape = CircleShape,
                    color = phonixColors.danger,
                    shadowElevation = 8.dp,
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.CallEnd,
                            contentDescription = contentDescription,
                            tint = Color.White,
                            modifier = Modifier.size(28.dp),
                        )
                    }
                }
            }
        }
        if (label != null) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = colorScheme.onSurfaceVariant,
            )
        }
    }
}

/**
 * Stitch circular Answer call button wrapped in a glowing amber-tinted glass halo ring.
 */
@Composable
fun StitchAnswerCallButton(
    contentDescription: String,
    onClick: () -> Unit,
    testTag: String,
    label: String? = null,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val phonixColors = PhonixThemeTokens.colors

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Surface(
            shape = CircleShape,
            color = phonixColors.amberGlow.copy(alpha = 0.20f),
            border = BorderStroke(1.dp, phonixColors.amberGlow.copy(alpha = 0.50f)),
        ) {
            Box(modifier = Modifier.padding(6.dp)) {
                Surface(
                    onClick = onClick,
                    modifier = Modifier
                        .size(64.dp)
                        .testTag(testTag),
                    shape = CircleShape,
                    color = phonixColors.success,
                    shadowElevation = 8.dp,
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Call,
                            contentDescription = contentDescription,
                            tint = Color.White,
                            modifier = Modifier.size(28.dp),
                        )
                    }
                }
            }
        }
        if (label != null) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = colorScheme.onSurface,
            )
        }
    }
}

/**
 * Stitch translucent quick-action pill (e.g., Message / Remind / End & Answer / Call Back).
 */
@Composable
fun StitchActionPill(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    testTag: String,
    accentTint: Color = PhonixThemeTokens.colors.amberGlow,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val phonixColors = PhonixThemeTokens.colors

    Surface(
        onClick = onClick,
        modifier = modifier
            .sizeIn(minHeight = PhonixDimens.TouchTargetMin)
            .testTag(testTag),
        shape = CircleShape,
        color = if (phonixColors.isDark) {
            colorScheme.surfaceContainerHigh.copy(alpha = 0.82f)
        } else {
            colorScheme.surfaceContainer.copy(alpha = 0.88f)
        },
        border = BorderStroke(1.dp, colorScheme.outlineVariant),
        shadowElevation = if (phonixColors.isDark) 4.dp else 3.dp,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(accentTint.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (phonixColors.isDark) phonixColors.amberBright else accentTint,
                    modifier = Modifier.size(16.dp),
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = colorScheme.onSurface,
            )
        }
    }
}

/**
 * Stitch 3x4 in-call DTMF glass keypad matching `phonix_active_call.html`.
 */
@Composable
fun StitchInCallDtmfPad(
    onDigit: (Char) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    StitchGlassDock(
        modifier = modifier,
        cornerRadius = 28.dp,
        contentPadding = PaddingValues(12.dp),
    ) {
        val rows = DialStringFormatter.standardKeys.chunked(3)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            rows.forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    row.forEach { key ->
                        Surface(
                            onClick = { onDigit(key.primary.first()) },
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .testTag("dtmf_key_${key.primary}"),
                            shape = CircleShape,
                            color = colorScheme.surfaceContainerHigh,
                            border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.5f)),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = key.primary,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = colorScheme.onSurface,
                                    textAlign = TextAlign.Center,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun StitchAudioRouteDialog(
    audioState: CallAudioSnapshot,
    onSelectRoute: (AudioRoute) -> Unit,
    onDismiss: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val phonixColors = PhonixThemeTokens.colors
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(id = R.string.active_call_audio_sheet_title),
                style = MaterialTheme.typography.titleLarge,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                audioState.supportedRoutes.forEach { route ->
                    val selected = route == audioState.activeRoute
                    val label = when (route) {
                        AudioRoute.EARPIECE -> stringResource(id = R.string.audio_route_earpiece)
                        AudioRoute.SPEAKER -> stringResource(id = R.string.audio_route_speaker)
                        AudioRoute.WIRED_HEADSET -> stringResource(id = R.string.audio_route_headset)
                        AudioRoute.BLUETOOTH -> audioState.bluetoothDeviceNames.firstOrNull()
                            ?: stringResource(id = R.string.audio_route_bluetooth)
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .sizeIn(minHeight = PhonixDimens.TouchTargetMin)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(role = Role.RadioButton) {
                                onSelectRoute(route)
                                onDismiss()
                            }
                            .padding(horizontal = 10.dp, vertical = 10.dp)
                            .testTag("audio_route_option_${route.name.lowercase()}"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.titleMedium,
                            color = if (selected) phonixColors.amberGlow else colorScheme.onSurface,
                        )
                        if (selected) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = phonixColors.amberGlow,
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = stringResource(id = R.string.action_close),
                    color = phonixColors.amberGlow,
                )
            }
        },
    )
}
