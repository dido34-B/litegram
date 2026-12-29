package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.data.prefs.ThemeMode

@Immutable
data class LiteColors(
    val bubbleOutgoing: Color,
    val bubbleIncoming: Color,
    val ecoGood: Color,
    val ecoGoodContainer: Color,
    val divider: Color,
    val unreadBadge: Color
)

val LocalLiteColors = staticCompositionLocalOf {
    LiteColors(
        bubbleOutgoing = BubbleOutgoingLight,
        bubbleIncoming = BubbleIncomingLight,
        ecoGood = EcoGreenLight,
        ecoGoodContainer = EcoGreenContainerLight,
        divider = PaperOutlineLight,
        unreadBadge = AzurePrimaryLight
    )
}

private val LightColors = lightColorScheme(
    primary = AzurePrimaryLight,
    onPrimary = AzureOnPrimaryLight,
    primaryContainer = AzureContainerLight,
    onPrimaryContainer = AzureOnContainerLight,
    secondary = TealSecondaryLight,
    onSecondary = TealOnSecondaryLight,
    secondaryContainer = TealContainerLight,
    onSecondaryContainer = TealOnContainerLight,
    tertiary = EcoGreenLight,
    onTertiary = Color.White,
    tertiaryContainer = EcoGreenContainerLight,
    onTertiaryContainer = Color(0xFF0A3313),
    background = PaperBackgroundLight,
    onBackground = TextPrimaryLight,
    surface = PaperSurfaceLight,
    onSurface = TextPrimaryLight,
    surfaceVariant = PaperSurfaceVariantLight,
    onSurfaceVariant = TextSecondaryLight,
    outline = PaperOutlineLight,
    outlineVariant = PaperSurfaceVariantLight,
    error = ErrorLight,
    onError = Color.White
)

private val DarkSlateColors = darkColorScheme(
    primary = AzurePrimaryDark,
    onPrimary = AzureOnPrimaryDark,
    primaryContainer = AzureContainerDark,
    onPrimaryContainer = AzureOnContainerDark,
    secondary = TealSecondaryDark,
    onSecondary = Color(0xFF042D30),
    secondaryContainer = TealContainerDark,
    onSecondaryContainer = TealOnContainerDark,
    tertiary = EcoGreenDark,
    onTertiary = Color(0xFF082E12),
    tertiaryContainer = EcoGreenContainerDark,
    onTertiaryContainer = Color(0xFFC5F4CD),
    background = SlateBackgroundDark,
    onBackground = TextPrimaryDark,
    surface = SlateSurfaceDark,
    onSurface = TextPrimaryDark,
    surfaceVariant = SlateSurfaceVariantDark,
    onSurfaceVariant = TextSecondaryDark,
    outline = SlateOutlineDark,
    outlineVariant = SlateSurfaceVariantDark,
    error = ErrorDark,
    onError = Color(0xFF3E0002)
)

private val AmoledColors = darkColorScheme(
    primary = AzurePrimaryDark,
    onPrimary = AzureOnPrimaryDark,
    primaryContainer = Color(0xFF0D3352),
    onPrimaryContainer = AzureOnContainerDark,
    secondary = TealSecondaryDark,
    onSecondary = Color(0xFF042D30),
    secondaryContainer = Color(0xFF103135),
    onSecondaryContainer = TealOnContainerDark,
    tertiary = EcoGreenDark,
    onTertiary = Color(0xFF082E12),
    tertiaryContainer = Color(0xFF0C2B14),
    onTertiaryContainer = Color(0xFFC5F4CD),
    background = AmoledBackground,
    onBackground = TextPrimaryDark,
    surface = AmoledSurface,
    onSurface = TextPrimaryDark,
    surfaceVariant = AmoledSurfaceVariant,
    onSurfaceVariant = TextSecondaryDark,
    outline = AmoledOutline,
    outlineVariant = AmoledSurfaceVariant,
    error = ErrorDark,
    onError = Color(0xFF3E0002)
)

private val LiteShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun LiteGramTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    amoledBlack: Boolean = false,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val colorScheme = when {
        isDark && amoledBlack -> AmoledColors
        isDark -> DarkSlateColors
        else -> LightColors
    }

    val extraColors = when {
        isDark && amoledBlack -> LiteColors(
            bubbleOutgoing = AmoledBubbleOutgoing,
            bubbleIncoming = AmoledBubbleIncoming,
            ecoGood = EcoGreenDark,
            ecoGoodContainer = Color(0xFF0C2B14),
            divider = Color(0xFF182028),
            unreadBadge = AzurePrimaryDark
        )
        isDark -> LiteColors(
            bubbleOutgoing = BubbleOutgoingDark,
            bubbleIncoming = BubbleIncomingDark,
            ecoGood = EcoGreenDark,
            ecoGoodContainer = EcoGreenContainerDark,
            divider = Color(0xFF232D3A),
            unreadBadge = AzurePrimaryDark
        )
        else -> LiteColors(
            bubbleOutgoing = BubbleOutgoingLight,
            bubbleIncoming = BubbleIncomingLight,
            ecoGood = EcoGreenLight,
            ecoGoodContainer = EcoGreenContainerLight,
            divider = Color(0xFFE3E9F0),
            unreadBadge = AzurePrimaryLight
        )
    }

    CompositionLocalProvider(LocalLiteColors provides extraColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = LiteShapes,
            content = content
        )
    }
}
