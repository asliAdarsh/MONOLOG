package com.example.ui.theme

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
import com.example.data.model.AccentColor
import com.example.data.model.MonologThemeMode

@Immutable
data class MonologExtendedColors(
    val hairlineBorder: Color,
    val glassSurface: Color,
    val elevatedSurface: Color,
    val mutedText: Color,
    val badgeSurface: Color,
    val badgeOnSurface: Color,
    val isDark: Boolean,
)

val LocalMonologColors = staticCompositionLocalOf {
    MonologExtendedColors(
        hairlineBorder = DarkBorder,
        glassSurface = DarkGlass,
        elevatedSurface = DarkSurfaceElevated,
        mutedText = DarkSecondaryText,
        badgeSurface = DarkSurfaceElevated,
        badgeOnSurface = DarkPrimary,
        isDark = true,
    )
}

val LocalReduceMotion = staticCompositionLocalOf { false }

private val DarkColorScheme = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = DarkOnPrimary,
    primaryContainer = DarkSurfaceElevated,
    onPrimaryContainer = DarkPrimary,
    secondary = DarkSecondaryText,
    onSecondary = DarkOnPrimary,
    secondaryContainer = DarkSurfaceElevated,
    onSecondaryContainer = DarkPrimary,
    tertiary = DarkPrimary,
    onTertiary = DarkOnPrimary,
    background = DarkBackground,
    onBackground = DarkPrimary,
    surface = DarkSurface,
    onSurface = DarkPrimary,
    surfaceVariant = DarkSurfaceElevated,
    onSurfaceVariant = DarkSecondaryText,
    outline = DarkBorder,
    outlineVariant = DarkBorder,
    error = ErrorDark,
    onError = DarkOnPrimary,
)

private val OledColorScheme = darkColorScheme(
    primary = OledPrimary,
    onPrimary = OledOnPrimary,
    primaryContainer = OledSurfaceElevated,
    onPrimaryContainer = OledPrimary,
    secondary = OledSecondaryText,
    onSecondary = OledOnPrimary,
    secondaryContainer = OledSurfaceElevated,
    onSecondaryContainer = OledPrimary,
    tertiary = OledPrimary,
    onTertiary = OledOnPrimary,
    background = OledBackground,
    onBackground = OledPrimary,
    surface = OledSurface,
    onSurface = OledPrimary,
    surfaceVariant = OledSurfaceElevated,
    onSurfaceVariant = OledSecondaryText,
    outline = OledBorder,
    outlineVariant = OledBorder,
    error = ErrorDark,
    onError = OledOnPrimary,
)

private val LightColorScheme = lightColorScheme(
    primary = LightPrimary,
    onPrimary = LightOnPrimary,
    primaryContainer = LightSurfaceElevated,
    onPrimaryContainer = LightPrimary,
    secondary = LightSecondaryText,
    onSecondary = LightOnPrimary,
    secondaryContainer = LightSurfaceElevated,
    onSecondaryContainer = LightPrimary,
    tertiary = LightPrimary,
    onTertiary = LightOnPrimary,
    background = LightBackground,
    onBackground = LightPrimary,
    surface = LightSurface,
    onSurface = LightPrimary,
    surfaceVariant = LightSurfaceElevated,
    onSurfaceVariant = LightSecondaryText,
    outline = LightBorder,
    outlineVariant = LightBorder,
    error = ErrorLight,
    onError = LightOnPrimary,
)

private val LavenderColorScheme = lightColorScheme(
    primary = LavenderPrimary,
    onPrimary = LavenderOnPrimary,
    primaryContainer = LavenderSurfaceElevated,
    onPrimaryContainer = LavenderOnSurface,
    secondary = LavenderSecondaryText,
    onSecondary = LavenderOnPrimary,
    secondaryContainer = LavenderSurfaceElevated,
    onSecondaryContainer = LavenderOnSurface,
    tertiary = LavenderPrimary,
    onTertiary = LavenderOnPrimary,
    background = LavenderBackground,
    onBackground = LavenderOnSurface,
    surface = LavenderSurface,
    onSurface = LavenderOnSurface,
    surfaceVariant = LavenderSurfaceElevated,
    onSurfaceVariant = LavenderSecondaryText,
    outline = LavenderBorder,
    outlineVariant = LavenderBorder,
    error = ErrorLight,
    onError = LavenderOnPrimary,
)

private val DuskLavenderColorScheme = darkColorScheme(
    primary = DuskLavenderPrimary,
    onPrimary = DuskLavenderOnPrimary,
    primaryContainer = DuskLavenderSurfaceElevated,
    onPrimaryContainer = DuskLavenderOnSurface,
    secondary = DuskLavenderSecondaryText,
    onSecondary = DuskLavenderOnPrimary,
    secondaryContainer = DuskLavenderSurfaceElevated,
    onSecondaryContainer = DuskLavenderOnSurface,
    tertiary = DuskLavenderPrimary,
    onTertiary = DuskLavenderOnPrimary,
    background = DuskLavenderBackground,
    onBackground = DuskLavenderOnSurface,
    surface = DuskLavenderSurface,
    onSurface = DuskLavenderOnSurface,
    surfaceVariant = DuskLavenderSurfaceElevated,
    onSurfaceVariant = DuskLavenderSecondaryText,
    outline = DuskLavenderBorder,
    outlineVariant = DuskLavenderBorder,
    error = ErrorDark,
    onError = DuskLavenderOnPrimary,
)

private val BeigeColorScheme = lightColorScheme(
    primary = BeigePrimary,
    onPrimary = BeigeOnPrimary,
    primaryContainer = BeigeSurfaceElevated,
    onPrimaryContainer = BeigeOnSurface,
    secondary = BeigeSecondaryText,
    onSecondary = BeigeOnPrimary,
    secondaryContainer = BeigeSurfaceElevated,
    onSecondaryContainer = BeigeOnSurface,
    tertiary = BeigePrimary,
    onTertiary = BeigeOnPrimary,
    background = BeigeBackground,
    onBackground = BeigeOnSurface,
    surface = BeigeSurface,
    onSurface = BeigeOnSurface,
    surfaceVariant = BeigeSurfaceElevated,
    onSurfaceVariant = BeigeSecondaryText,
    outline = BeigeBorder,
    outlineVariant = BeigeBorder,
    error = ErrorLight,
    onError = BeigeOnPrimary,
)

private val SageColorScheme = darkColorScheme(
    primary = SagePrimary,
    onPrimary = SageOnPrimary,
    primaryContainer = SageSurfaceElevated,
    onPrimaryContainer = SageOnSurface,
    secondary = SageSecondaryText,
    onSecondary = SageOnPrimary,
    secondaryContainer = SageSurfaceElevated,
    onSecondaryContainer = SageOnSurface,
    tertiary = SagePrimary,
    onTertiary = SageOnPrimary,
    background = SageBackground,
    onBackground = SageOnSurface,
    surface = SageSurface,
    onSurface = SageOnSurface,
    surfaceVariant = SageSurfaceElevated,
    onSurfaceVariant = SageSecondaryText,
    outline = SageBorder,
    outlineVariant = SageBorder,
    error = ErrorDark,
    onError = SageOnPrimary,
)

private val TerracottaColorScheme = darkColorScheme(
    primary = TerracottaPrimary,
    onPrimary = TerracottaOnPrimary,
    primaryContainer = TerracottaSurfaceElevated,
    onPrimaryContainer = TerracottaOnSurface,
    secondary = TerracottaSecondaryText,
    onSecondary = TerracottaOnPrimary,
    secondaryContainer = TerracottaSurfaceElevated,
    onSecondaryContainer = TerracottaOnSurface,
    tertiary = TerracottaPrimary,
    onTertiary = TerracottaOnPrimary,
    background = TerracottaBackground,
    onBackground = TerracottaOnSurface,
    surface = TerracottaSurface,
    onSurface = TerracottaOnSurface,
    surfaceVariant = TerracottaSurfaceElevated,
    onSurfaceVariant = TerracottaSecondaryText,
    outline = TerracottaBorder,
    outlineVariant = TerracottaBorder,
    error = ErrorDark,
    onError = TerracottaOnPrimary,
)

@Immutable
data class ThemeSwatchColors(
    val background: Color,
    val surface: Color,
    val primary: Color,
    val border: Color,
)

fun themeSwatchColors(mode: MonologThemeMode): ThemeSwatchColors = when (mode) {
    MonologThemeMode.DARK -> ThemeSwatchColors(DarkBackground, DarkSurfaceElevated, DarkPrimary, DarkBorder)
    MonologThemeMode.LIGHT -> ThemeSwatchColors(LightBackground, LightSurfaceElevated, LightPrimary, LightBorder)
    MonologThemeMode.OLED -> ThemeSwatchColors(OledBackground, OledSurfaceElevated, OledPrimary, OledBorder)
    MonologThemeMode.LAVENDER -> ThemeSwatchColors(LavenderBackground, LavenderSurfaceElevated, LavenderPrimary, LavenderBorder)
    MonologThemeMode.DUSK_LAVENDER -> ThemeSwatchColors(DuskLavenderBackground, DuskLavenderSurfaceElevated, DuskLavenderPrimary, DuskLavenderBorder)
    MonologThemeMode.BEIGE -> ThemeSwatchColors(BeigeBackground, BeigeSurfaceElevated, BeigePrimary, BeigeBorder)
    MonologThemeMode.SAGE -> ThemeSwatchColors(SageBackground, SageSurfaceElevated, SagePrimary, SageBorder)
    MonologThemeMode.TERRACOTTA -> ThemeSwatchColors(TerracottaBackground, TerracottaSurfaceElevated, TerracottaPrimary, TerracottaBorder)
}

private val MonologShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

@Composable
fun MonologTheme(
    themeMode: MonologThemeMode = MonologThemeMode.DARK,
    accentColor: AccentColor = AccentColor.MONOCHROME,
    fontScale: Float = 1.0f,
    reduceMotion: Boolean = false,
    content: @Composable () -> Unit,
) {
    val (colorScheme, extended) = when (themeMode) {
        MonologThemeMode.DARK -> DarkColorScheme to MonologExtendedColors(
            hairlineBorder = DarkBorder,
            glassSurface = DarkGlass,
            elevatedSurface = DarkSurfaceElevated,
            mutedText = DarkSecondaryText,
            badgeSurface = DarkSurfaceElevated,
            badgeOnSurface = DarkPrimary,
            isDark = true,
        )
        MonologThemeMode.LIGHT -> LightColorScheme to MonologExtendedColors(
            hairlineBorder = LightBorder,
            glassSurface = LightGlass,
            elevatedSurface = LightSurfaceElevated,
            mutedText = LightSecondaryText,
            badgeSurface = LightSurfaceElevated,
            badgeOnSurface = LightPrimary,
            isDark = false,
        )
        MonologThemeMode.OLED -> OledColorScheme to MonologExtendedColors(
            hairlineBorder = OledBorder,
            glassSurface = OledGlass,
            elevatedSurface = OledSurfaceElevated,
            mutedText = OledSecondaryText,
            badgeSurface = OledSurfaceElevated,
            badgeOnSurface = OledPrimary,
            isDark = true,
        )
        MonologThemeMode.LAVENDER -> LavenderColorScheme to MonologExtendedColors(
            hairlineBorder = LavenderBorder,
            glassSurface = LavenderGlass,
            elevatedSurface = LavenderSurfaceElevated,
            mutedText = LavenderSecondaryText,
            badgeSurface = LavenderSurfaceElevated,
            badgeOnSurface = LavenderPrimary,
            isDark = false,
        )
        MonologThemeMode.DUSK_LAVENDER -> DuskLavenderColorScheme to MonologExtendedColors(
            hairlineBorder = DuskLavenderBorder,
            glassSurface = DuskLavenderGlass,
            elevatedSurface = DuskLavenderSurfaceElevated,
            mutedText = DuskLavenderSecondaryText,
            badgeSurface = DuskLavenderSurfaceElevated,
            badgeOnSurface = DuskLavenderPrimary,
            isDark = true,
        )
        MonologThemeMode.BEIGE -> BeigeColorScheme to MonologExtendedColors(
            hairlineBorder = BeigeBorder,
            glassSurface = BeigeGlass,
            elevatedSurface = BeigeSurfaceElevated,
            mutedText = BeigeSecondaryText,
            badgeSurface = BeigeSurfaceElevated,
            badgeOnSurface = BeigePrimary,
            isDark = false,
        )
        MonologThemeMode.SAGE -> SageColorScheme to MonologExtendedColors(
            hairlineBorder = SageBorder,
            glassSurface = SageGlass,
            elevatedSurface = SageSurfaceElevated,
            mutedText = SageSecondaryText,
            badgeSurface = SageSurfaceElevated,
            badgeOnSurface = SagePrimary,
            isDark = true,
        )
        MonologThemeMode.TERRACOTTA -> TerracottaColorScheme to MonologExtendedColors(
            hairlineBorder = TerracottaBorder,
            glassSurface = TerracottaGlass,
            elevatedSurface = TerracottaSurfaceElevated,
            mutedText = TerracottaSecondaryText,
            badgeSurface = TerracottaSurfaceElevated,
            badgeOnSurface = TerracottaPrimary,
            isDark = true,
        )
    }

    val accentScheme = when (accentColor) {
        AccentColor.MONOCHROME -> colorScheme
        AccentColor.AMBER -> colorScheme.copy(
            primary = Color(0xFFE0A84F),
            onPrimary = Color(0xFF1F1608),
            tertiary = Color(0xFFE0A84F),
            onTertiary = Color(0xFF1F1608),
        )
        AccentColor.ROSE -> colorScheme.copy(
            primary = Color(0xFFE58AA3),
            onPrimary = Color(0xFF2A1018),
            tertiary = Color(0xFFE58AA3),
            onTertiary = Color(0xFF2A1018),
        )
        AccentColor.VIOLET -> colorScheme.copy(
            primary = Color(0xFFB69CFF),
            onPrimary = Color(0xFF1A1230),
            tertiary = Color(0xFFB69CFF),
            onTertiary = Color(0xFF1A1230),
        )
        AccentColor.EMERALD -> colorScheme.copy(
            primary = Color(0xFF74C9A4),
            onPrimary = Color(0xFF0E261C),
            tertiary = Color(0xFF74C9A4),
            onTertiary = Color(0xFF0E261C),
        )
        AccentColor.SKY -> colorScheme.copy(
            primary = Color(0xFF79B8F2),
            onPrimary = Color(0xFF0B1F33),
            tertiary = Color(0xFF79B8F2),
            onTertiary = Color(0xFF0B1F33),
        )
    }

    CompositionLocalProvider(
        LocalMonologColors provides extended,
        LocalReduceMotion provides reduceMotion,
    ) {
        MaterialTheme(
            colorScheme = accentScheme,
            typography = monologTypography(fontScale),
            shapes = MonologShapes,
            content = content,
        )
    }
}
