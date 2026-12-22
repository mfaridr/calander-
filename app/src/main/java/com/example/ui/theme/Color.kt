package com.example.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import com.example.data.settings.AppColorTheme

// Semantic holiday/Friday colors (consistent Persian vermilion crimson)
val HolidayRedLight = Color(0xFFC62828)
val HolidayRedContainerLight = Color(0xFFFFE5E5)
val HolidayRedDark = Color(0xFFFF8A80)
val HolidayRedContainerDark = Color(0xFF511C1E)

// Subtle warm saffron/gold accent for occasions & lunar indicators
val OccasionGoldLight = Color(0xFFAD6D0F)
val OccasionGoldContainerLight = Color(0xFFFFF1D6)
val OccasionGoldDark = Color(0xFFF2C26B)
val OccasionGoldContainerDark = Color(0xFF473311)

// Personal event tag palette
val EventTagColors = listOf(
    Color(0xFF0F5C6E), // Teal
    Color(0xFFC88A2B), // Saffron
    Color(0xFF2E7D32), // Emerald
    Color(0xFF8E243B), // Pomegranate
    Color(0xFF264B8C), // Lapis
    Color(0xFF6A4C93)  // Plum
)

// --- 1. Turquoise / Persian Teal (Default) ---
private val TurquoiseLight = lightColorScheme(
    primary = Color(0xFF0F5C6E),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFCFEBF1),
    onPrimaryContainer = Color(0xFF063440),
    secondary = Color(0xFFB7791F),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFFFEBC8),
    onSecondaryContainer = Color(0xFF3E2400),
    tertiary = Color(0xFF2F6F5E),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFCFECE3),
    onTertiaryContainer = Color(0xFF082E25),
    background = Color(0xFFFAF8F3),
    onBackground = Color(0xFF1A2226),
    surface = Color(0xFFFAF8F3),
    onSurface = Color(0xFF1A2226),
    surfaceVariant = Color(0xFFECE8DF),
    onSurfaceVariant = Color(0xFF495459),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF4F1EA),
    surfaceContainer = Color(0xFFEEEBE2),
    surfaceContainerHigh = Color(0xFFE7E3D8),
    surfaceContainerHighest = Color(0xFFDFDAD0),
    outline = Color(0xFF778287),
    outlineVariant = Color(0xFFD5D0C5),
    error = HolidayRedLight,
    onError = Color(0xFFFFFFFF),
    errorContainer = HolidayRedContainerLight,
    onErrorContainer = Color(0xFF5C0A0A)
)

private val TurquoiseDark = darkColorScheme(
    primary = Color(0xFF78CADA),
    onPrimary = Color(0xFF003642),
    primaryContainer = Color(0xFF0F4C5B),
    onPrimaryContainer = Color(0xFFCFEBF1),
    secondary = Color(0xFFF0BE6B),
    onSecondary = Color(0xFF442B00),
    secondaryContainer = Color(0xFF5D3E08),
    onSecondaryContainer = Color(0xFFFFEBC8),
    tertiary = Color(0xFF8FD0BC),
    onTertiary = Color(0xFF0A382D),
    tertiaryContainer = Color(0xFF1F5043),
    onTertiaryContainer = Color(0xFFCFECE3),
    background = Color(0xFF0F1518),
    onBackground = Color(0xFFE5EAEC),
    surface = Color(0xFF0F1518),
    onSurface = Color(0xFFE5EAEC),
    surfaceVariant = Color(0xFF212B30),
    onSurfaceVariant = Color(0xFFB5C0C5),
    surfaceContainerLowest = Color(0xFF0A1013),
    surfaceContainerLow = Color(0xFF151D21),
    surfaceContainer = Color(0xFF1B2429),
    surfaceContainerHigh = Color(0xFF232D33),
    surfaceContainerHighest = Color(0xFF2C373D),
    outline = Color(0xFF818E94),
    outlineVariant = Color(0xFF334046),
    error = HolidayRedDark,
    onError = Color(0xFF590005),
    errorContainer = HolidayRedContainerDark,
    onErrorContainer = Color(0xFFFFD8D6)
)

// --- 2. Pomegranate (اناری) ---
private val PomegranateLight = lightColorScheme(
    primary = Color(0xFF8E243B),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFFFD9DF),
    onPrimaryContainer = Color(0xFF400315),
    secondary = Color(0xFFAA7B28),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFFFEBC4),
    onSecondaryContainer = Color(0xFF3B2400),
    tertiary = Color(0xFF47635A),
    onTertiary = Color(0xFFFFFFFF),
    background = Color(0xFFFCF7F5),
    onBackground = Color(0xFF241A1C),
    surface = Color(0xFFFCF7F5),
    onSurface = Color(0xFF241A1C),
    surfaceVariant = Color(0xFFF1E5E4),
    onSurfaceVariant = Color(0xFF594649),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF7F0EE),
    surfaceContainer = Color(0xFFF1E9E7),
    surfaceContainerHigh = Color(0xFFEAE0DD),
    surfaceContainerHighest = Color(0xFFE2D7D3),
    outline = Color(0xFF887275),
    outlineVariant = Color(0xFFDCC9C6),
    error = HolidayRedLight,
    onError = Color(0xFFFFFFFF),
    errorContainer = HolidayRedContainerLight,
    onErrorContainer = Color(0xFF5C0A0A)
)

private val PomegranateDark = darkColorScheme(
    primary = Color(0xFFFFB2BE),
    onPrimary = Color(0xFF5A0A20),
    primaryContainer = Color(0xFF72172D),
    onPrimaryContainer = Color(0xFFFFD9DF),
    secondary = Color(0xFFEAC47A),
    onSecondary = Color(0xFF402B00),
    secondaryContainer = Color(0xFF583D08),
    onSecondaryContainer = Color(0xFFFFEBC4),
    background = Color(0xFF171113),
    onBackground = Color(0xFFEEE3E5),
    surface = Color(0xFF171113),
    onSurface = Color(0xFFEEE3E5),
    surfaceVariant = Color(0xFF2D2124),
    onSurfaceVariant = Color(0xFFCBB8BC),
    surfaceContainerLowest = Color(0xFF120C0E),
    surfaceContainerLow = Color(0xFF1E1619),
    surfaceContainer = Color(0xFF251B1E),
    surfaceContainerHigh = Color(0xFF2E2226),
    surfaceContainerHighest = Color(0xFF392B2F),
    outline = Color(0xFF948185),
    outlineVariant = Color(0xFF443337),
    error = HolidayRedDark,
    onError = Color(0xFF590005),
    errorContainer = HolidayRedContainerDark,
    onErrorContainer = Color(0xFFFFD8D6)
)

// --- 3. Cypress (سرو) ---
private val CypressLight = lightColorScheme(
    primary = Color(0xFF1E5E4E),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFCAEBE0),
    onPrimaryContainer = Color(0xFF042D23),
    secondary = Color(0xFFB36E24),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFFFE8CD),
    onSecondaryContainer = Color(0xFF3B1F00),
    background = Color(0xFFF7F9F5),
    onBackground = Color(0xFF18211E),
    surface = Color(0xFFF7F9F5),
    onSurface = Color(0xFF18211E),
    surfaceVariant = Color(0xFFE4EAE4),
    onSurfaceVariant = Color(0xFF45524D),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF0F4EE),
    surfaceContainer = Color(0xFFEAEFE8),
    surfaceContainerHigh = Color(0xFFE2E8E0),
    surfaceContainerHighest = Color(0xFFD9E0D7),
    outline = Color(0xFF71807A),
    outlineVariant = Color(0xFFC9D4CC),
    error = HolidayRedLight,
    onError = Color(0xFFFFFFFF),
    errorContainer = HolidayRedContainerLight,
    onErrorContainer = Color(0xFF5C0A0A)
)

private val CypressDark = darkColorScheme(
    primary = Color(0xFF8CD4BE),
    onPrimary = Color(0xFF00382B),
    primaryContainer = Color(0xFF0F4A3C),
    onPrimaryContainer = Color(0xFFCAEBE0),
    secondary = Color(0xFFF0BC7B),
    onSecondary = Color(0xFF452400),
    secondaryContainer = Color(0xFF5E370A),
    onSecondaryContainer = Color(0xFFFFE8CD),
    background = Color(0xFF0F1614),
    onBackground = Color(0xFFE3EBE7),
    surface = Color(0xFF0F1614),
    onSurface = Color(0xFFE3EBE7),
    surfaceVariant = Color(0xFF1F2B27),
    onSurfaceVariant = Color(0xFFB3C3BC),
    surfaceContainerLowest = Color(0xFF0A100E),
    surfaceContainerLow = Color(0xFF151E1B),
    surfaceContainer = Color(0xFF1B2522),
    surfaceContainerHigh = Color(0xFF232E2A),
    surfaceContainerHighest = Color(0xFF2C3934),
    outline = Color(0xFF7D8E87),
    outlineVariant = Color(0xFF31403A),
    error = HolidayRedDark,
    onError = Color(0xFF590005),
    errorContainer = HolidayRedContainerDark,
    onErrorContainer = Color(0xFFFFD8D6)
)

// --- 4. Lapis (لاجوردی) ---
private val LapisLight = lightColorScheme(
    primary = Color(0xFF264B8C),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD6E3FF),
    onPrimaryContainer = Color(0xFF062152),
    secondary = Color(0xFFB87B22),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFFFECC9),
    onSecondaryContainer = Color(0xFF3C2300),
    background = Color(0xFFF8F8FB),
    onBackground = Color(0xFF191E29),
    surface = Color(0xFFF8F8FB),
    onSurface = Color(0xFF191E29),
    surfaceVariant = Color(0xFFE6E9F2),
    onSurfaceVariant = Color(0xFF474E5E),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF1F2F7),
    surfaceContainer = Color(0xFFEBEDF3),
    surfaceContainerHigh = Color(0xFFE2E5EE),
    surfaceContainerHighest = Color(0xFFD9DCE7),
    outline = Color(0xFF747C8E),
    outlineVariant = Color(0xFFCBD0DD),
    error = HolidayRedLight,
    onError = Color(0xFFFFFFFF),
    errorContainer = HolidayRedContainerLight,
    onErrorContainer = Color(0xFF5C0A0A)
)

private val LapisDark = darkColorScheme(
    primary = Color(0xFFA8C6FF),
    onPrimary = Color(0xFF072A68),
    primaryContainer = Color(0xFF1B3B73),
    onPrimaryContainer = Color(0xFFD6E3FF),
    secondary = Color(0xFFF0C273),
    onSecondary = Color(0xFF422900),
    secondaryContainer = Color(0xFF5A3B08),
    onSecondaryContainer = Color(0xFFFFECC9),
    background = Color(0xFF0F131C),
    onBackground = Color(0xFFE3E7F2),
    surface = Color(0xFF0F131C),
    onSurface = Color(0xFFE3E7F2),
    surfaceVariant = Color(0xFF202736),
    onSurfaceVariant = Color(0xFFB6BDD0),
    surfaceContainerLowest = Color(0xFF0A0E16),
    surfaceContainerLow = Color(0xFF161B26),
    surfaceContainer = Color(0xFF1C2230),
    surfaceContainerHigh = Color(0xFF242B3B),
    surfaceContainerHighest = Color(0xFF2D3548),
    outline = Color(0xFF818A9E),
    outlineVariant = Color(0xFF333D52),
    error = HolidayRedDark,
    onError = Color(0xFF590005),
    errorContainer = HolidayRedContainerDark,
    onErrorContainer = Color(0xFFFFD8D6)
)

fun resolveColorScheme(theme: AppColorTheme, darkTheme: Boolean): ColorScheme = when (theme) {
    AppColorTheme.TURQUOISE -> if (darkTheme) TurquoiseDark else TurquoiseLight
    AppColorTheme.POMEGRANATE -> if (darkTheme) PomegranateDark else PomegranateLight
    AppColorTheme.CYPRESS -> if (darkTheme) CypressDark else CypressLight
    AppColorTheme.LAPIS -> if (darkTheme) LapisDark else LapisLight
}

fun themePreviewSwatch(theme: AppColorTheme): Color = when (theme) {
    AppColorTheme.TURQUOISE -> Color(0xFF0F5C6E)
    AppColorTheme.POMEGRANATE -> Color(0xFF8E243B)
    AppColorTheme.CYPRESS -> Color(0xFF1E5E4E)
    AppColorTheme.LAPIS -> Color(0xFF264B8C)
}
