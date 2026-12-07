package com.example.ui.theme

import android.os.Build
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.domain.AppearanceConfig

@Composable
fun UltronTheme(
    appearance: AppearanceConfig = AppearanceConfig(),
    useDynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val primaryColor = Color(appearance.primaryAccentHex)
    val secondaryColor = Color(appearance.secondaryAccentHex)

    val colorScheme = if (useDynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        dynamicDarkColorScheme(LocalContext.current)
    } else {
        darkColorScheme(
            primary = secondaryColor,
            onPrimary = UltronFrost,
            primaryContainer = UltronCrimsonDim,
            onPrimaryContainer = UltronFrost,
            secondary = primaryColor,
            onSecondary = UltronVoid,
            secondaryContainer = UltronCyanDim,
            onSecondaryContainer = UltronFrost,
            tertiary = UltronAmber,
            onTertiary = UltronVoid,
            background = UltronVoid,
            onBackground = UltronFrost,
            surface = UltronSurface,
            onSurface = UltronFrost,
            surfaceVariant = UltronSurfaceElevated,
            onSurfaceVariant = UltronSteel,
            outline = UltronBorder,
            outlineVariant = UltronSurfaceHigh,
            error = UltronCrimson,
            onError = UltronFrost
        )
    }

    val displayFont = if (appearance.useHudFont) OrbitronFontFamily else SpaceGroteskFontFamily
    val dynamicTypography = Typography(
        displaySmall = TextStyle(
            fontFamily = displayFont,
            fontWeight = FontWeight.Bold,
            fontSize = 26.sp,
            lineHeight = 32.sp,
            letterSpacing = if (appearance.useHudFont) 1.5.sp else 0.4.sp
        ),
        headlineSmall = TextStyle(
            fontFamily = displayFont,
            fontWeight = FontWeight.Bold,
            fontSize = 20.sp,
            lineHeight = 26.sp,
            letterSpacing = if (appearance.useHudFont) 1.1.sp else 0.2.sp
        ),
        titleLarge = TextStyle(
            fontFamily = displayFont,
            fontWeight = FontWeight.Medium,
            fontSize = 17.sp,
            lineHeight = 24.sp,
            letterSpacing = if (appearance.useHudFont) 0.8.sp else 0.1.sp
        ),
        titleMedium = TextStyle(
            fontFamily = SpaceGroteskFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 15.sp,
            lineHeight = 20.sp,
            letterSpacing = 0.2.sp
        ),
        bodyLarge = TextStyle(
            fontFamily = SpaceGroteskFontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 15.sp,
            lineHeight = 22.sp,
            letterSpacing = 0.2.sp
        ),
        bodyMedium = TextStyle(
            fontFamily = SpaceGroteskFontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 13.5.sp,
            lineHeight = 19.sp,
            letterSpacing = 0.15.sp
        ),
        labelLarge = TextStyle(
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 12.sp,
            lineHeight = 16.sp,
            letterSpacing = 0.6.sp
        ),
        labelSmall = TextStyle(
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 10.5.sp,
            lineHeight = 14.sp,
            letterSpacing = 0.5.sp
        )
    )

    MaterialTheme(
        colorScheme = colorScheme,
        typography = dynamicTypography,
        content = content
    )
}
