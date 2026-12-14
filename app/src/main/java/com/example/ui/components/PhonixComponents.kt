package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Contacts
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Dialpad
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.rounded.Contacts
import androidx.compose.material.icons.rounded.Dialpad
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.model.PhonixThemeMode
import com.example.ui.theme.PhonixDimens
import com.example.ui.theme.PhonixMonoStyles
import com.example.ui.theme.PhonixThemeTokens

enum class PrimaryTab(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
) {
    RECENTS(
        route = "recents",
        labelRes = R.string.nav_recents,
        selectedIcon = Icons.Rounded.History,
        unselectedIcon = Icons.Outlined.History,
        testTag = "nav_tab_recents",
    ),
    CONTACTS(
        route = "contacts",
        labelRes = R.string.nav_contacts,
        selectedIcon = Icons.Rounded.Contacts,
        unselectedIcon = Icons.Outlined.Contacts,
        testTag = "nav_tab_contacts",
    ),
    KEYPAD(
        route = "keypad",
        labelRes = R.string.nav_keypad,
        selectedIcon = Icons.Rounded.Dialpad,
        unselectedIcon = Icons.Outlined.Dialpad,
        testTag = "nav_tab_keypad",
    ),
    FAVORITES(
        route = "favorites",
        labelRes = R.string.nav_favorites,
        selectedIcon = Icons.Rounded.Star,
        unselectedIcon = Icons.Outlined.StarOutline,
        testTag = "nav_tab_favorites",
    ),
}

@Composable
fun PhonixAmbientBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val phonixColors = PhonixThemeTokens.colors
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colorScheme.background)
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(phonixColors.ambientTopGlow, Color.Transparent),
                        center = Offset(size.width * 0.85f, size.height * 0.08f),
                        radius = size.maxDimension * 0.55f,
                    ),
                    center = Offset(size.width * 0.85f, size.height * 0.08f),
                    radius = size.maxDimension * 0.55f,
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(phonixColors.ambientBottomGlow, Color.Transparent),
                        center = Offset(size.width * 0.12f, size.height * 0.92f),
                        radius = size.maxDimension * 0.48f,
                    ),
                    center = Offset(size.width * 0.12f, size.height * 0.92f),
                    radius = size.maxDimension * 0.48f,
                )
            },
    ) {
        content()
    }
}

@Composable
fun PhonixGlassPanel(
    modifier: Modifier = Modifier,
    shape: Shape = MaterialTheme.shapes.medium,
    elevated: Boolean = false,
    contentPadding: PaddingValues = PaddingValues(PhonixDimens.CardPadding),
    content: @Composable ColumnScope.() -> Unit,
) {
    val phonixColors = PhonixThemeTokens.colors
    Surface(
        modifier = modifier,
        shape = shape,
        color = if (elevated) phonixColors.glassSurfaceElevated else phonixColors.glassSurface,
        border = BorderStroke(1.dp, phonixColors.glassBorder),
        shadowElevation = if (phonixColors.isDark) 0.dp else 4.dp,
    ) {
        Column(
            modifier = Modifier.padding(contentPadding),
            content = content,
        )
    }
}

@Composable
fun PhonixBrandHeader(
    title: String,
    themeMode: PhonixThemeMode,
    onToggleTheme: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
) {
    val colorScheme = MaterialTheme.colorScheme
    val phonixColors = PhonixThemeTokens.colors

    Row(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(
                horizontal = PhonixDimens.PageHorizontal,
                vertical = 12.dp,
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f),
        ) {
            Image(
                painter = painterResource(id = R.drawable.ic_phonix_logo),
                contentDescription = stringResource(id = R.string.cd_phonix_logo),
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .border(1.dp, phonixColors.glassBorder, RoundedCornerShape(12.dp)),
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineMedium,
                    color = colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            PhonixCircleIconButton(
                icon = if (themeMode == PhonixThemeMode.MIDNIGHT_AMBER) {
                    Icons.Outlined.LightMode
                } else {
                    Icons.Outlined.DarkMode
                },
                contentDescription = stringResource(id = R.string.cd_toggle_theme),
                onClick = onToggleTheme,
                testTag = "header_theme_toggle_button",
            )
            PhonixCircleIconButton(
                icon = Icons.Outlined.Settings,
                contentDescription = stringResource(id = R.string.cd_settings),
                onClick = onOpenSettings,
                testTag = "header_settings_button",
            )
        }
    }
}

@Composable
fun PhonixSubScreenTopBar(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    trailingAction: (@Composable RowScope.() -> Unit)? = null,
) {
    val colorScheme = MaterialTheme.colorScheme
    Row(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = PhonixDimens.PageHorizontal, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PhonixCircleIconButton(
            icon = Icons.AutoMirrored.Rounded.ArrowBack,
            contentDescription = stringResource(id = R.string.cd_back),
            onClick = onBack,
            testTag = "subscreen_back_button",
        )
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 12.dp),
        )
        if (trailingAction != null) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                content = trailingAction,
            )
        } else {
            Spacer(modifier = Modifier.size(PhonixDimens.TouchTargetMin))
        }
    }
}

@Composable
fun PhonixCircleIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    containerColor: Color = PhonixThemeTokens.colors.glassSurface,
) {
    val phonixColors = PhonixThemeTokens.colors
    Surface(
        modifier = modifier
            .sizeIn(
                minWidth = PhonixDimens.TouchTargetMin,
                minHeight = PhonixDimens.TouchTargetMin,
            )
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .testTag(testTag),
        shape = CircleShape,
        color = containerColor,
        border = BorderStroke(1.dp, phonixColors.glassBorder),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = tint,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

@Composable
fun PhonixFloatingBottomBar(
    currentRoute: String,
    onSelectTab: (PrimaryTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val phonixColors = PhonixThemeTokens.colors

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(PhonixDimens.FloatingDockHeight),
            shape = MaterialTheme.shapes.extraLarge,
            color = phonixColors.dockSurface,
            border = BorderStroke(1.dp, phonixColors.glassBorder),
            shadowElevation = if (phonixColors.isDark) 6.dp else 10.dp,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 8.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                PrimaryTab.entries.forEach { tab ->
                    val selected = currentRoute == tab.route
                    val contentColor = if (selected) {
                        phonixColors.amberGlow
                    } else {
                        colorScheme.onSurfaceVariant
                    }
                    val pillColor = if (selected) {
                        phonixColors.amberGlow.copy(alpha = if (phonixColors.isDark) 0.16f else 0.12f)
                    } else {
                        Color.Transparent
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .sizeIn(minHeight = PhonixDimens.TouchTargetMin)
                            .clip(RoundedCornerShape(22.dp))
                            .background(pillColor)
                            .clickable(role = Role.Tab) { onSelectTab(tab) }
                            .padding(vertical = 8.dp, horizontal = 4.dp)
                            .testTag(tab.testTag),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                            contentDescription = stringResource(id = tab.labelRes),
                            tint = contentColor,
                            modifier = Modifier.size(22.dp),
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = stringResource(id = tab.labelRes),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            ),
                            color = contentColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun PhonixNavigationRail(
    currentRoute: String,
    onSelectTab: (PrimaryTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val phonixColors = PhonixThemeTokens.colors

    NavigationRail(
        modifier = modifier.statusBarsPadding(),
        containerColor = phonixColors.dockSurface,
    ) {
        Spacer(modifier = Modifier.height(16.dp))
        PrimaryTab.entries.forEach { tab ->
            val selected = currentRoute == tab.route
            NavigationRailItem(
                selected = selected,
                onClick = { onSelectTab(tab) },
                modifier = Modifier.testTag(tab.testTag),
                icon = {
                    Icon(
                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                        contentDescription = stringResource(id = tab.labelRes),
                    )
                },
                label = {
                    Text(
                        text = stringResource(id = tab.labelRes),
                        style = MaterialTheme.typography.labelSmall,
                    )
                },
                colors = NavigationRailItemDefaults.colors(
                    selectedIconColor = phonixColors.amberGlow,
                    selectedTextColor = phonixColors.amberGlow,
                    indicatorColor = phonixColors.amberGlow.copy(alpha = 0.16f),
                    unselectedIconColor = colorScheme.onSurfaceVariant,
                    unselectedTextColor = colorScheme.onSurfaceVariant,
                ),
            )
        }
    }
}

@Composable
fun PhonixEmptyStateCard(
    icon: ImageVector,
    title: String,
    body: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    actionTestTag: String? = null,
    onAction: (() -> Unit)? = null,
) {
    val colorScheme = MaterialTheme.colorScheme
    val phonixColors = PhonixThemeTokens.colors

    PhonixGlassPanel(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        contentPadding = PaddingValues(24.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(phonixColors.amberGlow.copy(alpha = 0.14f))
                    .border(1.dp, phonixColors.amberGlow.copy(alpha = 0.35f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = phonixColors.amberGlow,
                    modifier = Modifier.size(28.dp),
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            if (actionLabel != null && onAction != null) {
                Spacer(modifier = Modifier.height(18.dp))
                Button(
                    onClick = onAction,
                    modifier = Modifier
                        .sizeIn(minHeight = PhonixDimens.TouchTargetMin)
                        .let { if (actionTestTag != null) it.testTag(actionTestTag) else it },
                    shape = MaterialTheme.shapes.small,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = phonixColors.amberGlow,
                        contentColor = Color.White,
                    ),
                ) {
                    Text(
                        text = actionLabel,
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
        }
    }
}

@Composable
fun PhonixMilestonePill(
    text: String,
    modifier: Modifier = Modifier,
) {
    val phonixColors = PhonixThemeTokens.colors
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = phonixColors.amberGlow.copy(alpha = if (phonixColors.isDark) 0.18f else 0.12f),
        border = BorderStroke(1.dp, phonixColors.amberGlow.copy(alpha = 0.4f)),
    ) {
        Text(
            text = text.uppercase(),
            style = PhonixMonoStyles.badge,
            color = if (phonixColors.isDark) phonixColors.amberBright else MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
        )
    }
}
