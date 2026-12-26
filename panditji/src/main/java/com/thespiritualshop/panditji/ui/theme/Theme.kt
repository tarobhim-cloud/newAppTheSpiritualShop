package com.thespiritualshop.panditji.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val PartnerColorScheme = lightColorScheme(
    primary = PanditBurntOrange,
    onPrimary = PanditPureWhite,
    primaryContainer = PanditPeachPill,
    onPrimaryContainer = PanditDeepMaroon,
    secondary = PanditDeepMaroon,
    onSecondary = PanditPureWhite,
    secondaryContainer = PanditGoldSoft,
    onSecondaryContainer = PanditInkDark,
    tertiary = PanditGoldRing,
    onTertiary = PanditPureWhite,
    background = PanditCreamBg,
    onBackground = PanditInkDark,
    surface = PanditCardBg,
    onSurface = PanditInkDark,
    surfaceVariant = PanditWalletBg,
    onSurfaceVariant = PanditInkMuted,
    outline = PanditCardBorder,
    outlineVariant = PanditDivider,
    error = PanditDangerRed,
    onError = PanditPureWhite,
    errorContainer = PanditDangerSoft,
    onErrorContainer = PanditDangerRed
)

val PartnerShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun PanditJiPartnerTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = PartnerColorScheme,
        typography = PartnerTypography,
        shapes = PartnerShapes,
        content = content
    )
}
