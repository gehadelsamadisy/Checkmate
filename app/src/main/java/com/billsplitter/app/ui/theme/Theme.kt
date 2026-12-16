package com.billsplitter.app.ui.theme

import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/** [fill] is the person's card header; [accent] is their colour on a plain surface. */
@Immutable
data class PersonColor(val accent: Color, val fill: Color)

@Immutable
data class AppColors(
    val field: Color,
    val muted: Color,
    val divider: Color,
    val heroBg: Color,
    val heroText: Color,
    val heroSub: Color,
    val chip: Color,
    val onChip: Color,
    val danger: Color,
    val people: List<PersonColor>,
) {
    fun person(index: Int): PersonColor = people[index % people.size]
}

private val LightAppColors = AppColors(
    field = Color(0xFFF0F0F2),
    muted = Color(0xFF5C5C63),
    divider = Color(0xFFE8E8ED),
    heroBg = Color(0xFF111111),
    heroText = Color.White,
    heroSub = Color(0xFFB5B5BD),
    chip = Color(0xFFE8E8ED),
    onChip = Color(0xFF111111),
    danger = Color(0xFFE30000),
    people = listOf(
        PersonColor(Color(0xFFE30000), Color(0xFFE30000)), // red
        PersonColor(Color(0xFF1F4BFF), Color(0xFF1F4BFF)), // blue
        PersonColor(Color(0xFF007A1B), Color(0xFF007A1B)), // green
        PersonColor(Color(0xFF8E00D6), Color(0xFF8E00D6)), // purple
        PersonColor(Color(0xFFD6006A), Color(0xFFD6006A)), // pink
        PersonColor(Color(0xFF00799F), Color(0xFF00799F)), // cyan
    ),
)

private val DarkAppColors = AppColors(
    field = Color(0xFF2C2C2E),
    muted = Color(0xFFA1A1AA),
    divider = Color(0xFF2C2C2E),
    heroBg = Color(0xFF2C2C2E),
    heroText = Color.White,
    heroSub = Color(0xFFA1A1AA),
    chip = Color(0xFF3A3A3C),
    onChip = Color(0xFFF2F2F7),
    danger = Color(0xFFFF453A),
    people = listOf(
        PersonColor(Color(0xFFFF453A), Color(0xFFD70015)),
        PersonColor(Color(0xFF5C85FF), Color(0xFF1F4BFF)),
        PersonColor(Color(0xFF30D158), Color(0xFF00802B)),
        PersonColor(Color(0xFFBF5AF2), Color(0xFF8E00D6)),
        PersonColor(Color(0xFFFF375F), Color(0xFFD1005A)),
        PersonColor(Color(0xFF40C8E0), Color(0xFF00799F)),
    ),
)

private val LightScheme = lightColorScheme(
    primary = Color(0xFF111111),
    onPrimary = Color.White,
    secondaryContainer = Color(0xFFE8E8ED),
    onSecondaryContainer = Color(0xFF111111),
    background = Color(0xFFF5F5F7),
    onBackground = Color(0xFF111111),
    surface = Color.White,
    onSurface = Color(0xFF111111),
    surfaceVariant = Color(0xFFF0F0F2),
    onSurfaceVariant = Color(0xFF5C5C63),
    surfaceContainerHigh = Color.White,
    outline = Color(0xFFC7C7CC),
    outlineVariant = Color(0xFFE8E8ED),
    inverseSurface = Color(0xFF1C1C1E),
    inverseOnSurface = Color(0xFFF2F2F7),
    inversePrimary = Color.White,
)

private val DarkScheme = darkColorScheme(
    primary = Color.White,
    onPrimary = Color.Black,
    secondaryContainer = Color(0xFF2C2C2E),
    onSecondaryContainer = Color(0xFFF2F2F7),
    background = Color(0xFF0B0B0C),
    onBackground = Color(0xFFF2F2F7),
    surface = Color(0xFF1C1C1E),
    onSurface = Color(0xFFF2F2F7),
    surfaceVariant = Color(0xFF2C2C2E),
    onSurfaceVariant = Color(0xFFA1A1AA),
    surfaceContainerHigh = Color(0xFF2C2C2E),
    outline = Color(0xFF48484A),
    outlineVariant = Color(0xFF2C2C2E),
    inverseSurface = Color(0xFFF2F2F7),
    inverseOnSurface = Color(0xFF1C1C1E),
    inversePrimary = Color(0xFF111111),
)

private val LocalAppColors = staticCompositionLocalOf { LightAppColors }

object AppTheme {
    val colors: AppColors
        @Composable
        @ReadOnlyComposable
        get() = LocalAppColors.current
}

@Composable
fun BillTheme(dark: Boolean, content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalAppColors provides if (dark) DarkAppColors else LightAppColors) {
        val scheme = if (dark) DarkScheme else LightScheme
        MaterialTheme(colorScheme = scheme) {
            // Text without an explicit colour (e.g. inside plain Box/Column cards) falls back to
            // LocalContentColor, which defaults to black. Make it follow the theme instead.
            CompositionLocalProvider(LocalContentColor provides scheme.onBackground, content = content)
        }
    }
}
