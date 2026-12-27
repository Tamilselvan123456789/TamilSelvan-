package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.data.model.AppColorTheme
import com.example.data.model.AppLanguage
import com.example.data.model.AppThemeMode

data class DegoExtendedColors(
    val success: Color,
    val warning: Color,
    val pending: Color,
    val goldAccent: Color,
    val subtleBorder: Color,
    val bannerStart: Color,
    val bannerEnd: Color,
    val bannerAccent: Color
)

data class ThemePaletteTokens(
    val light: ColorScheme,
    val dark: ColorScheme,
    val lightBannerStart: Color,
    val lightBannerEnd: Color,
    val bannerAccent: Color,
    val swatchPrimary: Color,
    val swatchSecondary: Color
)

val LocalDegoColors = staticCompositionLocalOf {
    DegoExtendedColors(
        success = SuccessGreen,
        warning = WarningAmber,
        pending = PendingCrimson,
        goldAccent = GoldSecondary,
        subtleBorder = OutlineSubtleLight,
        bannerStart = BannerDeepEmerald,
        bannerEnd = BannerDarkPine,
        bannerAccent = BannerGoldAccent
    )
}

fun paletteTokensFor(colorTheme: AppColorTheme): ThemePaletteTokens = when (colorTheme) {
    AppColorTheme.EMERALD -> ThemePaletteTokens(
        light = lightColorScheme(
            primary = EmeraldPrimary,
            onPrimary = EmeraldOnPrimary,
            primaryContainer = EmeraldPrimaryContainer,
            onPrimaryContainer = EmeraldOnPrimaryContainer,
            secondary = GoldSecondary,
            onSecondary = GoldOnSecondary,
            secondaryContainer = GoldSecondaryContainer,
            onSecondaryContainer = GoldOnSecondaryContainer,
            tertiary = SlateTealTertiary,
            onTertiary = SlateTealOnTertiary,
            tertiaryContainer = SlateTealContainer,
            onTertiaryContainer = SlateTealOnTertiaryContainer,
            background = IvoryBackground,
            onBackground = OnIvoryBackground,
            surface = PureSurface,
            onSurface = OnIvoryBackground,
            surfaceVariant = SurfaceMuted,
            onSurfaceVariant = Color(0xFF43534C),
            surfaceContainerLowest = Color(0xFFFFFFFF),
            surfaceContainerLow = Color(0xFFF8FAF8),
            surfaceContainer = Color(0xFFEFF3F0),
            surfaceContainerHigh = Color(0xFFE7EDE8),
            surfaceContainerHighest = SurfaceHighestLight,
            outline = OutlineLight,
            outlineVariant = OutlineSubtleLight,
            error = PendingCrimson,
            onError = Color.White,
            errorContainer = Color(0xFFFDEAEA),
            onErrorContainer = Color(0xFF601410)
        ),
        dark = darkColorScheme(
            primary = MintPrimaryDark,
            onPrimary = OnMintPrimaryDark,
            primaryContainer = EmeraldContainerDark,
            onPrimaryContainer = OnEmeraldContainerDark,
            secondary = ChampagneGoldDark,
            onSecondary = OnChampagneGoldDark,
            secondaryContainer = GoldContainerDark,
            onSecondaryContainer = OnGoldContainerDark,
            tertiary = TealDark,
            onTertiary = OnTealDark,
            tertiaryContainer = TealContainerDark,
            onTertiaryContainer = OnTealContainerDark,
            background = ObsidianBackground,
            onBackground = OnObsidianBackground,
            surface = CharcoalSurface,
            onSurface = OnObsidianBackground,
            surfaceVariant = CharcoalSurfaceVariant,
            onSurfaceVariant = Color(0xFFB3C5BC),
            surfaceContainerLowest = Color(0xFF0A110E),
            surfaceContainerLow = Color(0xFF121C18),
            surfaceContainer = Color(0xFF17241F),
            surfaceContainerHigh = Color(0xFF1D2D27),
            surfaceContainerHighest = CharcoalHighest,
            outline = OutlineDark,
            outlineVariant = OutlineSubtleDark,
            error = PendingCrimsonDark,
            onError = Color(0xFF561E19),
            errorContainer = Color(0xFF752620),
            onErrorContainer = Color(0xFFFFDAD6)
        ),
        lightBannerStart = Color(0xFF074A38),
        lightBannerEnd = Color(0xFF04281E),
        bannerAccent = Color(0xFFE5B95C),
        swatchPrimary = Color(0xFF0B4A3A),
        swatchSecondary = Color(0xFFB88628)
    )

    AppColorTheme.ROYAL_BLUE -> ThemePaletteTokens(
        light = lightColorScheme(
            primary = Color(0xFF13428A),
            onPrimary = Color.White,
            primaryContainer = Color(0xFFD6E4FA),
            onPrimaryContainer = Color(0xFF06214D),
            secondary = Color(0xFFC2821E),
            onSecondary = Color.White,
            secondaryContainer = Color(0xFFFCEBC9),
            onSecondaryContainer = Color(0xFF3F2700),
            tertiary = Color(0xFF2B6CB0),
            onTertiary = Color.White,
            tertiaryContainer = Color(0xFFD7EBFF),
            onTertiaryContainer = Color(0xFF0A2A4D),
            background = Color(0xFFF3F6FA),
            onBackground = Color(0xFF141D29),
            surface = Color.White,
            onSurface = Color(0xFF141D29),
            surfaceVariant = Color(0xFFE8EEF6),
            onSurfaceVariant = Color(0xFF425166),
            outline = Color(0xFFB7C4D6),
            outlineVariant = Color(0xFFDCE4EF),
            error = PendingCrimson,
            onError = Color.White,
            errorContainer = Color(0xFFFDEAEA),
            onErrorContainer = Color(0xFF601410)
        ),
        dark = darkColorScheme(
            primary = Color(0xFF8AB4F8),
            onPrimary = Color(0xFF002D6F),
            primaryContainer = Color(0xFF103670),
            onPrimaryContainer = Color(0xFFD3E3FD),
            secondary = Color(0xFFF0C268),
            onSecondary = Color(0xFF422C00),
            secondaryContainer = Color(0xFF5E4004),
            onSecondaryContainer = Color(0xFFFFE5B0),
            tertiary = Color(0xFF7EC8FF),
            onTertiary = Color(0xFF003258),
            tertiaryContainer = Color(0xFF144B73),
            onTertiaryContainer = Color(0xFFCDE9FF),
            background = Color(0xFF0B111A),
            onBackground = Color(0xFFE1E8F2),
            surface = Color(0xFF131C2A),
            onSurface = Color(0xFFE1E8F2),
            surfaceVariant = Color(0xFF1D293B),
            onSurfaceVariant = Color(0xFFB0C0D6),
            outline = Color(0xFF3E4E66),
            outlineVariant = Color(0xFF28354A),
            error = PendingCrimsonDark,
            onError = Color(0xFF561E19),
            errorContainer = Color(0xFF752620),
            onErrorContainer = Color(0xFFFFDAD6)
        ),
        lightBannerStart = Color(0xFF13428A),
        lightBannerEnd = Color(0xFF0A244D),
        bannerAccent = Color(0xFFF0C268),
        swatchPrimary = Color(0xFF13428A),
        swatchSecondary = Color(0xFFC2821E)
    )

    AppColorTheme.MAROON -> ThemePaletteTokens(
        light = lightColorScheme(
            primary = Color(0xFF7A1F33),
            onPrimary = Color.White,
            primaryContainer = Color(0xFFF9D8DF),
            onPrimaryContainer = Color(0xFF3C0714),
            secondary = Color(0xFFC08E32),
            onSecondary = Color.White,
            secondaryContainer = Color(0xFFFBEEC9),
            onSecondaryContainer = Color(0xFF3C2900),
            tertiary = Color(0xFF5C4057),
            onTertiary = Color.White,
            tertiaryContainer = Color(0xFFF0DFEC),
            onTertiaryContainer = Color(0xFF2B1727),
            background = Color(0xFFF8F4F4),
            onBackground = Color(0xFF231719),
            surface = Color.White,
            onSurface = Color(0xFF231719),
            surfaceVariant = Color(0xFFF1E8E9),
            onSurfaceVariant = Color(0xFF5B4548),
            outline = Color(0xFFD0BCC0),
            outlineVariant = Color(0xFFE7DCDE),
            error = Color(0xFFBA1A1A),
            onError = Color.White,
            errorContainer = Color(0xFFFFDAD6),
            onErrorContainer = Color(0xFF410002)
        ),
        dark = darkColorScheme(
            primary = Color(0xFFF2A1B2),
            onPrimary = Color(0xFF52081B),
            primaryContainer = Color(0xFF68172B),
            onPrimaryContainer = Color(0xFFFFD9E0),
            secondary = Color(0xFFEBCA75),
            onSecondary = Color(0xFF402D00),
            secondaryContainer = Color(0xFF5B4105),
            onSecondaryContainer = Color(0xFFFFEAB5),
            tertiary = Color(0xFFD8B8D0),
            onTertiary = Color(0xFF3B2436),
            tertiaryContainer = Color(0xFF53394D),
            onTertiaryContainer = Color(0xFFF6DCEF),
            background = Color(0xFF150D0F),
            onBackground = Color(0xFFF0E3E5),
            surface = Color(0xFF211618),
            onSurface = Color(0xFFF0E3E5),
            surfaceVariant = Color(0xFF2F2023),
            onSurfaceVariant = Color(0xFFCBB5B9),
            outline = Color(0xFF594145),
            outlineVariant = Color(0xFF3D2A2E),
            error = PendingCrimsonDark,
            onError = Color(0xFF561E19),
            errorContainer = Color(0xFF752620),
            onErrorContainer = Color(0xFFFFDAD6)
        ),
        lightBannerStart = Color(0xFF7A1F33),
        lightBannerEnd = Color(0xFF450E1B),
        bannerAccent = Color(0xFFEBCA75),
        swatchPrimary = Color(0xFF7A1F33),
        swatchSecondary = Color(0xFFC08E32)
    )

    AppColorTheme.TEAL -> ThemePaletteTokens(
        light = lightColorScheme(
            primary = Color(0xFF0E5E68),
            onPrimary = Color.White,
            primaryContainer = Color(0xFFC9EEF2),
            onPrimaryContainer = Color(0xFF023138),
            secondary = Color(0xFFC6762E),
            onSecondary = Color.White,
            secondaryContainer = Color(0xFFFDE6CE),
            onSecondaryContainer = Color(0xFF432100),
            tertiary = Color(0xFF1E7068),
            onTertiary = Color.White,
            tertiaryContainer = Color(0xFFC9F2ED),
            onTertiaryContainer = Color(0xFF00322D),
            background = Color(0xFFF2F7F7),
            onBackground = Color(0xFF112022),
            surface = Color.White,
            onSurface = Color(0xFF112022),
            surfaceVariant = Color(0xFFE5EFF0),
            onSurfaceVariant = Color(0xFF3F5558),
            outline = Color(0xFFB5C7C9),
            outlineVariant = Color(0xFFD8E4E6),
            error = PendingCrimson,
            onError = Color.White,
            errorContainer = Color(0xFFFDEAEA),
            onErrorContainer = Color(0xFF601410)
        ),
        dark = darkColorScheme(
            primary = Color(0xFF6BD4E0),
            onPrimary = Color(0xFF00363D),
            primaryContainer = Color(0xFF0D4E57),
            onPrimaryContainer = Color(0xFFC4F1F6),
            secondary = Color(0xFFF6B476),
            onSecondary = Color(0xFF492400),
            secondaryContainer = Color(0xFF663608),
            onSecondaryContainer = Color(0xFFFFE0C2),
            tertiary = Color(0xFF6CE0D4),
            onTertiary = Color(0xFF003731),
            tertiaryContainer = Color(0xFF10514B),
            onTertiaryContainer = Color(0xFFC2F5EE),
            background = Color(0xFF0A1416),
            onBackground = Color(0xFFE0ECEE),
            surface = Color(0xFF121F22),
            onSurface = Color(0xFFE0ECEE),
            surfaceVariant = Color(0xFF1B2D31),
            onSurfaceVariant = Color(0xFFAECCD0),
            outline = Color(0xFF3B5459),
            outlineVariant = Color(0xFF263A3E),
            error = PendingCrimsonDark,
            onError = Color(0xFF561E19),
            errorContainer = Color(0xFF752620),
            onErrorContainer = Color(0xFFFFDAD6)
        ),
        lightBannerStart = Color(0xFF0E5E68),
        lightBannerEnd = Color(0xFF063238),
        bannerAccent = Color(0xFFF6B476),
        swatchPrimary = Color(0xFF0E5E68),
        swatchSecondary = Color(0xFFC6762E)
    )

    AppColorTheme.INDIGO -> ThemePaletteTokens(
        light = lightColorScheme(
            primary = Color(0xFF3730A3),
            onPrimary = Color.White,
            primaryContainer = Color(0xFFE0E1FF),
            onPrimaryContainer = Color(0xFF150E68),
            secondary = Color(0xFFB47B2B),
            onSecondary = Color.White,
            secondaryContainer = Color(0xFFFAEBD0),
            onSecondaryContainer = Color(0xFF3D2500),
            tertiary = Color(0xFF5B4BC4),
            onTertiary = Color.White,
            tertiaryContainer = Color(0xFFE6E1FF),
            onTertiaryContainer = Color(0xFF21146E),
            background = Color(0xFFF4F4F9),
            onBackground = Color(0xFF161626),
            surface = Color.White,
            onSurface = Color(0xFF161626),
            surfaceVariant = Color(0xFFE9E9F4),
            onSurfaceVariant = Color(0xFF474763),
            outline = Color(0xFFBDBDD4),
            outlineVariant = Color(0xFFDDDDEC),
            error = PendingCrimson,
            onError = Color.White,
            errorContainer = Color(0xFFFDEAEA),
            onErrorContainer = Color(0xFF601410)
        ),
        dark = darkColorScheme(
            primary = Color(0xFFA7A4FF),
            onPrimary = Color(0xFF18116D),
            primaryContainer = Color(0xFF2D2787),
            onPrimaryContainer = Color(0xFFE1E0FF),
            secondary = Color(0xFFF0C273),
            onSecondary = Color(0xFF412A00),
            secondaryContainer = Color(0xFF5D3E04),
            onSecondaryContainer = Color(0xFFFFE6BC),
            tertiary = Color(0xFFC1B7FF),
            onTertiary = Color(0xFF27187B),
            tertiaryContainer = Color(0xFF403198),
            onTertiaryContainer = Color(0xFFE6E1FF),
            background = Color(0xFF0D0D1A),
            onBackground = Color(0xFFE5E5F2),
            surface = Color(0xFF161629),
            onSurface = Color(0xFFE5E5F2),
            surfaceVariant = Color(0xFF21213A),
            onSurfaceVariant = Color(0xFFB9B9D4),
            outline = Color(0xFF434366),
            outlineVariant = Color(0xFF2D2D48),
            error = PendingCrimsonDark,
            onError = Color(0xFF561E19),
            errorContainer = Color(0xFF752620),
            onErrorContainer = Color(0xFFFFDAD6)
        ),
        lightBannerStart = Color(0xFF3730A3),
        lightBannerEnd = Color(0xFF1B1659),
        bannerAccent = Color(0xFFF0C273),
        swatchPrimary = Color(0xFF3730A3),
        swatchSecondary = Color(0xFFB47B2B)
    )

    AppColorTheme.BRONZE -> ThemePaletteTokens(
        light = lightColorScheme(
            primary = Color(0xFF7C3F0D),
            onPrimary = Color.White,
            primaryContainer = Color(0xFFFADBC2),
            onPrimaryContainer = Color(0xFF3A1800),
            secondary = Color(0xFF1E6E5C),
            onSecondary = Color.White,
            secondaryContainer = Color(0xFFCDEEE5),
            onSecondaryContainer = Color(0xFF003126),
            tertiary = Color(0xFFA05A1F),
            onTertiary = Color.White,
            tertiaryContainer = Color(0xFFFFE0C7),
            onTertiaryContainer = Color(0xFF3E1D00),
            background = Color(0xFFF7F4F1),
            onBackground = Color(0xFF211A14),
            surface = Color.White,
            onSurface = Color(0xFF211A14),
            surfaceVariant = Color(0xFFEFE9E3),
            onSurfaceVariant = Color(0xFF5A4C40),
            outline = Color(0xFFCFC2B6),
            outlineVariant = Color(0xFFE6DDD4),
            error = PendingCrimson,
            onError = Color.White,
            errorContainer = Color(0xFFFDEAEA),
            onErrorContainer = Color(0xFF601410)
        ),
        dark = darkColorScheme(
            primary = Color(0xFFF2B680),
            onPrimary = Color(0xFF472000),
            primaryContainer = Color(0xFF643107),
            onPrimaryContainer = Color(0xFFFFDCBE),
            secondary = Color(0xFF73D5BE),
            onSecondary = Color(0xFF00382C),
            secondaryContainer = Color(0xFF0E5143),
            onSecondaryContainer = Color(0xFFC6F3E8),
            tertiary = Color(0xFFF8BE8C),
            onTertiary = Color(0xFF4A2500),
            tertiaryContainer = Color(0xFF6B390C),
            onTertiaryContainer = Color(0xFFFFE0C7),
            background = Color(0xFF14100C),
            onBackground = Color(0xFFEEE5DC),
            surface = Color(0xFF1F1813),
            onSurface = Color(0xFFEEE5DC),
            surfaceVariant = Color(0xFF2C231C),
            onSurfaceVariant = Color(0xFFCBBBAE),
            outline = Color(0xFF56473B),
            outlineVariant = Color(0xFF3B3026),
            error = PendingCrimsonDark,
            onError = Color(0xFF561E19),
            errorContainer = Color(0xFF752620),
            onErrorContainer = Color(0xFFFFDAD6)
        ),
        lightBannerStart = Color(0xFF7C3F0D),
        lightBannerEnd = Color(0xFF421F04),
        bannerAccent = Color(0xFFF2B680),
        swatchPrimary = Color(0xFF7C3F0D),
        swatchSecondary = Color(0xFF1E6E5C)
    )
}

private val DegoShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun DegoChitTheme(
    themeMode: AppThemeMode = AppThemeMode.LIGHT,
    colorTheme: AppColorTheme = AppColorTheme.EMERALD,
    language: AppLanguage = AppLanguage.ENGLISH,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        AppThemeMode.DARK -> true
        AppThemeMode.LIGHT -> false
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val tokens = paletteTokensFor(colorTheme)
    val extended = if (isDark) {
        DegoExtendedColors(
            success = SuccessGreenDark,
            warning = WarningAmberDark,
            pending = PendingCrimsonDark,
            goldAccent = tokens.dark.secondary,
            subtleBorder = tokens.dark.outlineVariant,
            bannerStart = tokens.lightBannerStart,
            bannerEnd = tokens.lightBannerEnd,
            bannerAccent = tokens.bannerAccent
        )
    } else {
        DegoExtendedColors(
            success = SuccessGreen,
            warning = WarningAmber,
            pending = PendingCrimson,
            goldAccent = tokens.light.secondary,
            subtleBorder = tokens.light.outlineVariant,
            bannerStart = tokens.lightBannerStart,
            bannerEnd = tokens.lightBannerEnd,
            bannerAccent = tokens.bannerAccent
        )
    }

    CompositionLocalProvider(LocalDegoColors provides extended) {
        MaterialTheme(
            colorScheme = if (isDark) tokens.dark else tokens.light,
            typography = buildDegoTypography(isTamil = language == AppLanguage.TAMIL),
            shapes = DegoShapes,
            content = content
        )
    }
}
