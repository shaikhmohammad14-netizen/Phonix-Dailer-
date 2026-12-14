package com.example.ui.themeselection

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.model.CallPresentationStyle
import com.example.domain.model.PhonixThemeMode
import com.example.ui.components.PhonixSubScreenTopBar
import com.example.ui.theme.CrystalBackground
import com.example.ui.theme.CrystalPrimary
import com.example.ui.theme.CrystalSurfaceContainer
import com.example.ui.theme.MidnightBackground
import com.example.ui.theme.MidnightPrimary
import com.example.ui.theme.MidnightSurfaceContainerHigh
import com.example.ui.theme.PhonixAmberGlow
import com.example.ui.theme.PhonixDimens
import com.example.ui.theme.PhonixThemeTokens

@Composable
fun ThemeSelectionScreen(
    selectedTheme: PhonixThemeMode,
    selectedCallStyle: CallPresentationStyle,
    onSelectTheme: (PhonixThemeMode) -> Unit,
    onSelectCallStyle: (CallPresentationStyle) -> Unit,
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
            title = stringResource(id = R.string.theme_selection_title),
            onBack = onBack,
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding(),
            contentPadding = PaddingValues(
                horizontal = PhonixDimens.PageHorizontal,
                vertical = 12.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                Text(
                    text = stringResource(id = R.string.theme_selection_section_palette),
                    style = MaterialTheme.typography.titleSmall,
                    color = phonixColors.amberGlow,
                )
            }

            item {
                ThemePaletteCard(
                    title = stringResource(id = R.string.theme_midnight_name),
                    description = stringResource(id = R.string.theme_midnight_desc),
                    selected = selectedTheme == PhonixThemeMode.MIDNIGHT_AMBER,
                    swatches = listOf(
                        MidnightBackground,
                        MidnightSurfaceContainerHigh,
                        PhonixAmberGlow,
                        MidnightPrimary,
                    ),
                    testTag = "theme_option_midnight_amber",
                    onClick = { onSelectTheme(PhonixThemeMode.MIDNIGHT_AMBER) },
                )
            }

            item {
                ThemePaletteCard(
                    title = stringResource(id = R.string.theme_crystal_name),
                    description = stringResource(id = R.string.theme_crystal_desc),
                    selected = selectedTheme == PhonixThemeMode.CRYSTAL_LIGHT,
                    swatches = listOf(
                        CrystalBackground,
                        CrystalSurfaceContainer,
                        PhonixAmberGlow,
                        CrystalPrimary,
                    ),
                    testTag = "theme_option_crystal_light",
                    onClick = { onSelectTheme(PhonixThemeMode.CRYSTAL_LIGHT) },
                )
            }

            item {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(id = R.string.theme_selection_section_call_style),
                    style = MaterialTheme.typography.titleSmall,
                    color = phonixColors.amberGlow,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(id = R.string.theme_selection_call_style_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = colorScheme.onSurfaceVariant,
                )
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    CallStyleOptionCard(
                        title = stringResource(id = R.string.call_style_aurora_name),
                        description = stringResource(id = R.string.call_style_aurora_desc),
                        selected = selectedCallStyle == CallPresentationStyle.AURORA,
                        testTag = "call_style_aurora",
                        onClick = { onSelectCallStyle(CallPresentationStyle.AURORA) },
                    )
                    CallStyleOptionCard(
                        title = stringResource(id = R.string.call_style_portrait_name),
                        description = stringResource(id = R.string.call_style_portrait_desc),
                        selected = selectedCallStyle == CallPresentationStyle.PORTRAIT,
                        testTag = "call_style_portrait",
                        onClick = { onSelectCallStyle(CallPresentationStyle.PORTRAIT) },
                    )
                    CallStyleOptionCard(
                        title = stringResource(id = R.string.call_style_minimal_name),
                        description = stringResource(id = R.string.call_style_minimal_desc),
                        selected = selectedCallStyle == CallPresentationStyle.MINIMAL,
                        testTag = "call_style_minimal",
                        onClick = { onSelectCallStyle(CallPresentationStyle.MINIMAL) },
                    )
                }
            }
        }
    }
}

@Composable
private fun ThemePaletteCard(
    title: String,
    description: String,
    selected: Boolean,
    swatches: List<Color>,
    testTag: String,
    onClick: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val phonixColors = PhonixThemeTokens.colors
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .sizeIn(minHeight = PhonixDimens.TouchTargetMin)
            .clip(MaterialTheme.shapes.large)
            .clickable(role = Role.RadioButton, onClick = onClick)
            .testTag(testTag),
        shape = MaterialTheme.shapes.large,
        color = phonixColors.glassSurfaceElevated,
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) phonixColors.amberGlow else phonixColors.glassBorder,
        ),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = colorScheme.onSurface,
                )
                if (selected) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = stringResource(id = R.string.theme_selected_badge),
                            tint = phonixColors.amberGlow,
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = stringResource(id = R.string.theme_selected_badge),
                            style = MaterialTheme.typography.labelMedium,
                            color = phonixColors.amberGlow,
                        )
                    }
                }
            }
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = colorScheme.onSurfaceVariant,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                swatches.forEach { swatch ->
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(swatch)
                            .border(1.dp, phonixColors.glassBorder, CircleShape),
                    )
                }
            }
        }
    }
}

@Composable
private fun CallStyleOptionCard(
    title: String,
    description: String,
    selected: Boolean,
    testTag: String,
    onClick: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val phonixColors = PhonixThemeTokens.colors
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .sizeIn(minHeight = PhonixDimens.TouchTargetMin)
            .clip(RoundedCornerShape(20.dp))
            .clickable(role = Role.RadioButton, onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(20.dp),
        color = phonixColors.glassSurface,
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) phonixColors.amberGlow else phonixColors.glassBorder,
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = colorScheme.onSurface,
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = colorScheme.onSurfaceVariant,
                )
            }
            if (selected) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = stringResource(id = R.string.theme_selected_badge),
                    tint = phonixColors.amberGlow,
                )
            }
        }
    }
}
