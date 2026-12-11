package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.core.AppLanguage
import com.example.core.AppThemeMode
import com.example.core.LocalAppLanguage
import com.example.core.LocalAppStrings
import com.example.core.stringsFor

private val RaedLightColorScheme = lightColorScheme(
    primary = RaedPurplePrimary,
    onPrimary = RaedWhite,
    primaryContainer = RaedPurpleSoft,
    onPrimaryContainer = RaedPurpleDeep,
    secondary = RaedPurpleVibrant,
    onSecondary = RaedWhite,
    secondaryContainer = RaedPurpleTint,
    onSecondaryContainer = RaedPurpleDeep,
    tertiary = RaedSuccess,
    onTertiary = RaedWhite,
    background = RaedBackgroundLight,
    onBackground = RaedCharcoal,
    surface = RaedWhite,
    onSurface = RaedCharcoal,
    surfaceVariant = RaedSurfaceVariantLight,
    onSurfaceVariant = RaedMutedText,
    outline = RaedOutlineLight,
    error = RaedError,
    onError = RaedWhite
)

private val RaedDarkColorScheme = darkColorScheme(
    primary = RaedPurpleLight,
    onPrimary = RaedPurpleDeep,
    primaryContainer = RaedPurpleDeep,
    onPrimaryContainer = RaedPurpleSoft,
    secondary = RaedPurpleVibrant,
    onSecondary = RaedWhite,
    secondaryContainer = RaedSurfaceVariantDark,
    onSecondaryContainer = RaedPurpleSoft,
    tertiary = RaedSuccess,
    onTertiary = RaedCharcoal,
    background = RaedBackgroundDark,
    onBackground = RaedTextDark,
    surface = RaedSurfaceDark,
    onSurface = RaedTextDark,
    surfaceVariant = RaedSurfaceElevatedDark,
    onSurfaceVariant = RaedMutedTextDark,
    outline = RaedOutlineDark,
    error = RaedError,
    onError = RaedWhite
)

val RaedShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun RaedTheme(
    themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    language: AppLanguage = AppLanguage.AR,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        AppThemeMode.DARK -> true
        AppThemeMode.LIGHT -> false
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val colorScheme = if (isDark) RaedDarkColorScheme else RaedLightColorScheme
    val layoutDirection = if (language.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
    val strings = stringsFor(language)

    CompositionLocalProvider(
        LocalLayoutDirection provides layoutDirection,
        LocalAppLanguage provides language,
        LocalAppStrings provides strings
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = buildRaedTypography(language == AppLanguage.AR),
            shapes = RaedShapes,
            content = content
        )
    }
}
