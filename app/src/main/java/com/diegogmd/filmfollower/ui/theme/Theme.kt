package com.diegogmd.filmfollower.ui.theme

import android.app.Activity
import androidx.annotation.DrawableRes
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.diegogmd.filmfollower.R

private val DarkColorScheme = darkColorScheme(
    primary = Purple80,
    secondary = PurpleGrey80,
    tertiary = Pink80,
    onPrimary = White100
)

private val LightColorScheme = lightColorScheme(
    primary = Purple40,
    secondary = PurpleGrey40,
    tertiary = Pink40,
    onPrimary = White100

    /* Other default colors to override
    background = Color(0xFFFFFBFE),
    surface = Color(0xFFFFFBFE),
    onPrimary = Color.White,
    onSecondary = Color.White,
    onTertiary = Color.White,
    onBackground = Color(0xFF1C1B1F),
    onSurface = Color(0xFF1C1B1F),
    */
)

private val OldFilmColorScheme = darkColorScheme(
    // Accent: caramel fills with coffee text (buttons, check marks, selected states)
    primary = LightCaramel,
    onPrimary = DarkCoffee,
    primaryContainer = DarkCoffee,
    onPrimaryContainer = LightCaramel,

    // Supporting: copper for unselected nav/tab items
    secondary = FadedCopper,
    onSecondary = DarkCoffee,
    secondaryContainer = OliveWood, // nav-bar indicator pill (icon only, no text)
    onSecondaryContainer = LightCaramel,

    tertiary = FadedCopper,
    onTertiary = DarkCoffee,
    tertiaryContainer = DarkCoffee,
    onTertiaryContainer = LightCaramel,

    // Page background (as in the original scheme)
    background = OliveWood,
    onBackground = LightCaramel,

    // Caramel paper: ContentCard, EpisodeContentCard, Genres/Overview cards, search field
    surface = LightCaramel,
    onSurface = DarkCoffee,
    surfaceTint = LightCaramel,

    // Dark tonal panels: Settings sections, bottom sheet
    surfaceVariant = DarkCoffee,
    onSurfaceVariant = LightCaramel,

    // Default content color for these is onSurface (coffee), so keep them caramel.
    // Dark components should pass their container color explicitly, as the bars already do.
    surfaceContainerLowest = LightCaramel,
    surfaceContainerLow = LightCaramel,
    surfaceContainer = DarkCoffee,
    surfaceContainerHigh = LightCaramel,
    surfaceContainerHighest = LightCaramel, // <- CARD COLOR (default for Card { })

    outline = FadedCopper,
    outlineVariant = OliveWood,

    error = ErrorSoft,
    onError = DarkCoffee,

    // Snackbars: dark pill with caramel text/action
    inverseSurface = DarkCoffee,
    inverseOnSurface = LightCaramel,
    inversePrimary = LightCaramel,

    scrim = Black,
)

private val OldFilmBWColorScheme = darkColorScheme(
    primary = Silver,
    onPrimary = Graphite,
    primaryContainer = Graphite,
    onPrimaryContainer = Silver,

    secondary = GreyOlive,
    onSecondary = Graphite,
    secondaryContainer = DimGrey,
    onSecondaryContainer = Silver,

    tertiary = GreyOlive,
    onTertiary = Graphite,
    tertiaryContainer = Graphite,
    onTertiaryContainer = Silver,

    background = DimGrey,
    onBackground = Silver,

    surface = Silver,
    onSurface = Graphite,
    surfaceTint = Silver,

    surfaceVariant = Graphite,
    onSurfaceVariant = Silver,

    surfaceContainerLowest = Silver,
    surfaceContainerLow = Silver,
    surfaceContainer = Graphite,
    surfaceContainerHigh = Silver,
    surfaceContainerHighest = Silver,

    outline = GreyOlive,
    outlineVariant = DimGrey,

    error = ErrorSoft,
    onError = Graphite,

    inverseSurface = Graphite,
    inverseOnSurface = Silver,
    inversePrimary = Silver,

    scrim = Black,
)

private val ColdBlueColorScheme = darkColorScheme(
    primary = SlateGrey,
    onPrimary = Black,
    primaryContainer = Black,
    onPrimaryContainer = SlateGrey,

    secondary = BalticBlue,
    onSecondary = Black,
    secondaryContainer = JetBlack,
    onSecondaryContainer = SlateGrey,

    tertiary = BalticBlue,
    onTertiary = Black,
    tertiaryContainer = Black,
    onTertiaryContainer = SlateGrey,

    background = JetBlack,
    onBackground = SlateGrey,

    surface = SlateGrey,
    onSurface = Black,
    surfaceTint = SlateGrey,

    surfaceVariant = Black,
    onSurfaceVariant = SlateGrey,

    surfaceContainerLowest = SlateGrey,
    surfaceContainerLow = SlateGrey,
    surfaceContainer = Black,
    surfaceContainerHigh = SlateGrey,
    surfaceContainerHighest = SlateGrey,

    outline = BalticBlue,
    outlineVariant = JetBlack,

    error = ErrorSoft,
    onError = Black,

    inverseSurface = Black,
    inverseOnSurface = SlateGrey,
    inversePrimary = SlateGrey,

    scrim = Black,
)

private val MovieTimeColorScheme = darkColorScheme(
    primary = BrightGold,
    onPrimary = Black,
    primaryContainer = Black,
    onPrimaryContainer = BrightGold,

    secondary = Graphite,
    onSecondary = White100,
    secondaryContainer = CarbonBlack,
    onSecondaryContainer = BrightGold,

    tertiary = Graphite,
    onTertiary = Black,
    tertiaryContainer = Black,
    onTertiaryContainer = BrightGold,

    background = CarbonBlack,
    onBackground = BrightGold,

    surface = Graphite,
    onSurface = Black,
    surfaceTint = BrightGold,

    surfaceVariant = Black,
    onSurfaceVariant = BrightGold,

    surfaceContainerLowest = BrightGold,
    surfaceContainerLow = BrightGold,
    surfaceContainer = Black,
    surfaceContainerHigh = BrightGold,
    surfaceContainerHighest = Graphite,

    outline = Graphite,
    outlineVariant = CarbonBlack,

    error = ErrorSoft,
    onError = Black,

    inverseSurface = Black,
    inverseOnSurface = BrightGold,
    inversePrimary = BrightGold,

    scrim = Black,
)

private val DarknessColorScheme = darkColorScheme(
    primary = Silver, //Gunmetal,
    onPrimary = Black,
    primaryContainer = Black,
    onPrimaryContainer = Gunmetal,

    secondary = Graphite,
    onSecondary = Black,
    secondaryContainer = CarbonBlack,
    onSecondaryContainer = Gunmetal,

    tertiary = Graphite,
    onTertiary = Black,
    tertiaryContainer = Black,
    onTertiaryContainer = Gunmetal,

    background = CarbonBlack,
    onBackground = Gunmetal,

    surface = Gunmetal,
    onSurface = Black,
    surfaceTint = Gunmetal,

    surfaceVariant = Black,
    onSurfaceVariant = Gunmetal,

    surfaceContainerLowest = Gunmetal,
    surfaceContainerLow = Gunmetal,
    surfaceContainer = Black,
    surfaceContainerHigh = Gunmetal,
    surfaceContainerHighest = Gunmetal,

    outline = Graphite,
    outlineVariant = CarbonBlack,

    error = ErrorSoft,
    onError = Black,

    inverseSurface = Black,
    inverseOnSurface = Gunmetal,
    inversePrimary = Gunmetal,

    scrim = Black,
)

private val RedHackerColorScheme = darkColorScheme(
    primary = ScarletRush,
    onPrimary = Black,
    primaryContainer = Black,
    onPrimaryContainer = ScarletRush,

    secondary = Graphite,
    onSecondary = Black,
    secondaryContainer = CarbonBlack,
    onSecondaryContainer = ScarletRush,

    tertiary = Graphite,
    onTertiary = Black,
    tertiaryContainer = Black,
    onTertiaryContainer = ScarletRush,

    background = CarbonBlack,
    onBackground = ScarletRush,

    surface = Graphite,
    onSurface = Black,
    surfaceTint = ScarletRush,

    surfaceVariant = Black,
    onSurfaceVariant = ScarletRush,

    surfaceContainerLowest = ScarletRush,
    surfaceContainerLow = ScarletRush,
    surfaceContainer = Black,
    surfaceContainerHigh = ScarletRush,
    surfaceContainerHighest = Graphite,

    outline = Graphite,
    outlineVariant = CarbonBlack,

    error = ErrorSoft,
    onError = Black,

    inverseSurface = Black,
    inverseOnSurface = ScarletRush,
    inversePrimary = ScarletRush,

    scrim = Black,
)

data class ThemePlaceholders(
    @DrawableRes val poster: Int,
)

val LocalPlaceholders = staticCompositionLocalOf {
    ThemePlaceholders(R.drawable.placeholder_poster_oldfilm)
}

val MaterialTheme.placeholders: ThemePlaceholders
    @Composable get() = LocalPlaceholders.current

private val OldFilmPlaceholders = ThemePlaceholders(R.drawable.placeholder_poster_oldfilm)
private val OldFilmBWPlaceholders = ThemePlaceholders(R.drawable.placeholder_poster_oldfilmbw)
private val MovieTimePlaceholders = ThemePlaceholders(R.drawable.placeholder_poster_movietime)
private val ColdBluePlaceholders = ThemePlaceholders(R.drawable.placeholder_poster_coldblue)
private val DarknessPlaceholders = ThemePlaceholders(R.drawable.placeholder_poster_megadark)
private val RedHackerPlaceholders = ThemePlaceholders(R.drawable.placeholder_poster_megadark)

@Composable
fun FilmFollowerTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    // Dynamic color is available on Android 12+
    dynamicColor: Boolean = false,
    themeId: Int = ThemeManager.themeId,
    content: @Composable () -> Unit
) {
//    val colorScheme = when {
//        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
//            val context = LocalContext.current
//            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
//        }
//
//        darkTheme -> DarkColorScheme
//        else -> LightColorScheme
//    }

    val colorScheme = when (themeId) {
        ThemeManager.OLD_FILM_BW -> OldFilmBWColorScheme
        ThemeManager.MOVIE_TIME -> MovieTimeColorScheme
        ThemeManager.COLD_BLUE -> ColdBlueColorScheme
        ThemeManager.DARKNESS -> DarknessColorScheme
        ThemeManager.RED_HACKER -> RedHackerColorScheme
        else -> OldFilmColorScheme
    }

    val posterPlaceholders = when (themeId) {
        ThemeManager.OLD_FILM_BW -> OldFilmBWPlaceholders
        ThemeManager.MOVIE_TIME -> MovieTimePlaceholders
        ThemeManager.COLD_BLUE -> ColdBluePlaceholders
        ThemeManager.DARKNESS -> DarknessPlaceholders
        ThemeManager.RED_HACKER -> RedHackerPlaceholders
        else -> OldFilmPlaceholders
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars =
                colorScheme.background.luminance() > 0.5f // light background -> dark icons
        }
    }

    CompositionLocalProvider(LocalPlaceholders provides posterPlaceholders) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = FilmTypography,
            content = content
        )
    }
}