package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.example.data.settings.AppColorTheme
import com.example.data.settings.AppFontScale
import com.example.data.settings.AppThemeMode

data class ExtendedCalendarColors(
    val holidayRed: Color,
    val holidayRedContainer: Color,
    val occasionGold: Color,
    val occasionGoldContainer: Color,
    val isDark: Boolean
)

val LocalExtendedColors = compositionLocalOf {
    ExtendedCalendarColors(
        holidayRed = HolidayRedLight,
        holidayRedContainer = HolidayRedContainerLight,
        occasionGold = OccasionGoldLight,
        occasionGoldContainer = OccasionGoldContainerLight,
        isDark = false
    )
}

private val PersianShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun PersianCalendarTheme(
    themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    colorTheme: AppColorTheme = AppColorTheme.TURQUOISE,
    fontScale: AppFontScale = AppFontScale.NORMAL,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
        AppThemeMode.LIGHT -> false
        AppThemeMode.DARK -> true
    }

    val colorScheme = resolveColorScheme(colorTheme, darkTheme)
    val extendedColors = if (darkTheme) {
        ExtendedCalendarColors(
            holidayRed = HolidayRedDark,
            holidayRedContainer = HolidayRedContainerDark,
            occasionGold = OccasionGoldDark,
            occasionGoldContainer = OccasionGoldContainerDark,
            isDark = true
        )
    } else {
        ExtendedCalendarColors(
            holidayRed = HolidayRedLight,
            holidayRedContainer = HolidayRedContainerLight,
            occasionGold = OccasionGoldLight,
            occasionGoldContainer = OccasionGoldContainerLight,
            isDark = false
        )
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !darkTheme
                isAppearanceLightNavigationBars = !darkTheme
            }
            @Suppress("DEPRECATION")
            window.statusBarColor = Color.Transparent.toArgb()
            @Suppress("DEPRECATION")
            window.navigationBarColor = Color.Transparent.toArgb()
        }
    }

    val typography = buildPersianTypography(fontScale.multiplier)

    CompositionLocalProvider(
        LocalLayoutDirection provides LayoutDirection.Rtl,
        LocalExtendedColors provides extendedColors
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            shapes = PersianShapes,
            content = content
        )
    }
}
