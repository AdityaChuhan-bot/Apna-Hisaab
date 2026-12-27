package com.example.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.example.data.local.AnimationPreferences
import com.example.data.local.ThemeMode
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalKhataStrings
import com.example.ui.i18n.stringsFor

/**
 * Standardized spatial, geometry, and touch-target tokens for commercial fintech proportions.
 */
object KhataTokens {
    // Spacing scale
    val SpacingXxs = 2.dp
    val SpacingXs = 4.dp
    val SpacingSm = 8.dp
    val SpacingMd = 12.dp
    val SpacingLg = 16.dp
    val SpacingXl = 20.dp
    val SpacingXxl = 24.dp

    // Shorthand spacing aliases
    val SpaceXs = SpacingXs
    val SpaceSm = SpacingSm
    val SpaceMd = SpacingMd
    val SpaceXl = SpacingXxl

    // Layout geometry
    val ScreenHorizontalPadding = 16.dp
    val ScreenPadding = ScreenHorizontalPadding
    val SectionSpacing = 16.dp
    val ItemSpacing = 10.dp
    val CardPadding = 16.dp
    val CompactCardPadding = 14.dp
    val HeroPadding = 20.dp
    val BottomListSpacer = 88.dp

    // Radii
    val CardRadius = 16.dp
    val HeroRadius = 20.dp
    val SheetTopRadius = 26.dp
    val ControlRadius = 12.dp
    val BadgeRadius = 6.dp
    val IconTileRadius = 10.dp
    val PillRadius = 999.dp

    // Borders & elevation
    val CardBorderWidth = 1.dp
    val DividerThickness = 1.dp
    val HeroElevation = 10.dp
    val GlassCardElevationLight = 3.dp
    val GlassCardElevationDark = 5.dp

    // Component sizing & accessibility
    val ButtonHeight = 48.dp
    val MinTouchTarget = 48.dp
    val AvatarSm = 36.dp
    val AvatarMd = 42.dp
    val AvatarLg = 52.dp
    val IconSm = 16.dp
    val IconSizeSm = 18.dp
    val IconMd = 20.dp
    val IconLg = 24.dp
}

/** True on Android 12+ (API 31+) where RenderEffect GPU blur is natively supported. */
val SupportsLiquidBlur: Boolean
    get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

@Immutable
data class KhataSemanticColors(
    val receivable: Color,
    val receivableContainer: Color,
    val payable: Color,
    val payableContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val glassSurface: Color,
    val glassSurfaceFallback: Color,
    val glassBorder: Color,
    val glassBorderTop: Color,
    val glassBorderBottom: Color,
    val glassHighlightTop: Color,
    val glassHighlightBottom: Color,
    val glassBarSurface: Color,
    val glassBarFallback: Color,
    val glassSheetSurface: Color,
    val glassSheetFallback: Color,
    val glassShadow: Color,
    val glassAmbientOrbPrimary: Color,
    val glassAmbientOrbAccent: Color,
    val glassAmbientOrbPlatinum: Color,
    val heroStart: Color,
    val heroEnd: Color,
    val goldAccent: Color,
    val heroPositive: Color,
    val heroNegative: Color,
    val heroPlatinum: Color,
    val onHero: Color,
    val onHeroMuted: Color,
    val heroSurfaceOverlay: Color,
    val heroBorder: Color,
    val heroMeshGlowPrimary: Color,
    val heroMeshGlowAccent: Color,
    val heroShadow: Color,
    val onAction: Color,
    val shimmerBase: Color,
    val shimmerHighlight: Color,
    val qrBackground: Color,
    val isDark: Boolean
) {
    /** Translucent glass fill on API 31+; crisp higher-opacity fallback below API 31. */
    val effectiveGlassCardSurface: Color
        get() = if (SupportsLiquidBlur) glassSurface else glassSurfaceFallback

    val effectiveGlassBarSurface: Color
        get() = if (SupportsLiquidBlur) glassBarSurface else glassBarFallback

    val effectiveGlassSheetSurface: Color
        get() = if (SupportsLiquidBlur) glassSheetSurface else glassSheetFallback
}

val LocalKhataColors = staticCompositionLocalOf {
    KhataSemanticColors(
        receivable = ReceivableGreenLight,
        receivableContainer = ReceivableGreenContainerLight,
        payable = PayableRedLight,
        payableContainer = PayableRedContainerLight,
        warning = WarningAmberLight,
        warningContainer = WarningAmberContainerLight,
        glassSurface = GlassCardSurfaceLight,
        glassSurfaceFallback = GlassCardFallbackLight,
        glassBorder = LightCardBorder,
        glassBorderTop = GlassBorderTopLight,
        glassBorderBottom = GlassBorderBottomLight,
        glassHighlightTop = GlassHighlightTopLight,
        glassHighlightBottom = GlassHighlightBottomLight,
        glassBarSurface = GlassBarSurfaceLight,
        glassBarFallback = GlassBarFallbackLight,
        glassSheetSurface = GlassSheetSurfaceLight,
        glassSheetFallback = GlassSheetFallbackLight,
        glassShadow = GlassShadowLight,
        glassAmbientOrbPrimary = GlassAmbientOrbPrimaryLight,
        glassAmbientOrbAccent = GlassAmbientOrbAccentLight,
        glassAmbientOrbPlatinum = GlassAmbientOrbPlatinumLight,
        heroStart = NavyDeep,
        heroEnd = NavyElevated,
        goldAccent = EmeraldAccentLight,
        heroPositive = HeroPositiveTint,
        heroNegative = HeroNegativeTint,
        heroPlatinum = HeroPlatinumTint,
        onHero = HeroOnSurface,
        onHeroMuted = Color(0xFFE8F0FC),
        heroSurfaceOverlay = HeroSurfaceOverlayLight,
        heroBorder = HeroBorderLight,
        heroMeshGlowPrimary = HeroMeshGlowPrimaryLight,
        heroMeshGlowAccent = HeroMeshGlowAccentLight,
        heroShadow = HeroShadowLight,
        onAction = OnSemanticActionLight,
        shimmerBase = ShimmerBaseLight,
        shimmerHighlight = ShimmerHighlightLight,
        qrBackground = QrQuietZoneWhite,
        isDark = false
    )
}

internal val NavyPlatinumLightColors = lightColorScheme(
    primary = NavyPrimary,
    onPrimary = PureWhite,
    primaryContainer = NavyContainerLight,
    onPrimaryContainer = NavyDeep,
    secondary = Color(0xFF334155),
    onSecondary = PureWhite,
    secondaryContainer = LightSecondaryContainer,
    onSecondaryContainer = LightOnSurface,
    tertiary = EmeraldAccentLight,
    onTertiary = PureWhite,
    tertiaryContainer = EmeraldContainerLight,
    onTertiaryContainer = LightOnTertiaryContainer,
    background = LightBackground,
    onBackground = LightOnSurface,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = Color(0xFF28354A),
    surfaceContainerLowest = LightSurface,
    surfaceContainerLow = LightSurfaceContainerLow,
    surfaceContainer = LightSurfaceVariant,
    surfaceContainerHigh = LightSurfaceContainerHigh,
    surfaceContainerHighest = LightSurfaceContainerHighest,
    outline = LightBorder,
    outlineVariant = LightBorder,
    error = PayableRedLight,
    onError = PureWhite,
    errorContainer = PayableRedContainerLight,
    onErrorContainer = LightOnErrorContainer
)

internal val NavyPlatinumDarkColors = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = DarkOnPrimary,
    primaryContainer = DarkPrimaryContainer,
    onPrimaryContainer = DarkOnPrimaryContainer,
    secondary = Color(0xFFC8D6EA),
    onSecondary = DarkOnSecondary,
    secondaryContainer = DarkSecondaryContainer,
    onSecondaryContainer = DarkOnSecondaryContainer,
    tertiary = EmeraldAccentDark,
    onTertiary = DarkOnTertiary,
    tertiaryContainer = EmeraldContainerDark,
    onTertiaryContainer = EmeraldOnContainerDark,
    background = DarkBackground,
    onBackground = DarkOnSurface,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = Color(0xFFDCE6F2),
    surfaceContainerLowest = DarkSurfaceContainerLowest,
    surfaceContainerLow = DarkSurface,
    surfaceContainer = DarkSurfaceContainer,
    surfaceContainerHigh = DarkSurfaceVariant,
    surfaceContainerHighest = DarkSurfaceContainerHighest,
    outline = DarkBorder,
    outlineVariant = DarkBorder,
    error = PayableRedDark,
    onError = DarkOnError,
    errorContainer = PayableRedContainerDark,
    onErrorContainer = DarkOnErrorContainer
)

private val KhataShapes = Shapes(
    extraSmall = RoundedCornerShape(KhataTokens.BadgeRadius),
    small = RoundedCornerShape(KhataTokens.ControlRadius),
    medium = RoundedCornerShape(KhataTokens.CardRadius),
    large = RoundedCornerShape(KhataTokens.HeroRadius),
    extraLarge = RoundedCornerShape(KhataTokens.SheetTopRadius)
)

@Composable
fun KhataProTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    language: AppLanguage = AppLanguage.ENGLISH,
    animationPreferences: AnimationPreferences = AnimationPreferences(),
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !isDark
                controller.isAppearanceLightNavigationBars = !isDark
            }
        }
    }

    val semanticColors = remember(isDark) {
        if (isDark) {
        KhataSemanticColors(
            receivable = ReceivableGreenDark,
            receivableContainer = ReceivableGreenContainerDark,
            payable = PayableRedDark,
            payableContainer = PayableRedContainerDark,
            warning = WarningAmberDark,
            warningContainer = WarningAmberContainerDark,
            glassSurface = GlassCardSurfaceDark,
            glassSurfaceFallback = GlassCardFallbackDark,
            glassBorder = DarkCardBorder,
            glassBorderTop = GlassBorderTopDark,
            glassBorderBottom = GlassBorderBottomDark,
            glassHighlightTop = GlassHighlightTopDark,
            glassHighlightBottom = GlassHighlightBottomDark,
            glassBarSurface = GlassBarSurfaceDark,
            glassBarFallback = GlassBarFallbackDark,
            glassSheetSurface = GlassSheetSurfaceDark,
            glassSheetFallback = GlassSheetFallbackDark,
            glassShadow = GlassShadowDark,
            glassAmbientOrbPrimary = GlassAmbientOrbPrimaryDark,
            glassAmbientOrbAccent = GlassAmbientOrbAccentDark,
            glassAmbientOrbPlatinum = GlassAmbientOrbPlatinumDark,
            heroStart = DarkHeroStart,
            heroEnd = DarkHeroEnd,
            goldAccent = EmeraldAccentDark,
            heroPositive = HeroPositiveTint,
            heroNegative = HeroNegativeTint,
            heroPlatinum = HeroPlatinumTint,
            onHero = HeroOnSurface,
            onHeroMuted = Color(0xFFE8F0FC),
            heroSurfaceOverlay = HeroSurfaceOverlayDark,
            heroBorder = HeroBorderDark,
            heroMeshGlowPrimary = HeroMeshGlowPrimaryDark,
            heroMeshGlowAccent = HeroMeshGlowAccentDark,
            heroShadow = HeroShadowDark,
            onAction = OnSemanticActionDark,
            shimmerBase = ShimmerBaseDark,
            shimmerHighlight = ShimmerHighlightDark,
            qrBackground = QrQuietZoneWhite,
            isDark = true
        )
    } else {
        KhataSemanticColors(
            receivable = ReceivableGreenLight,
            receivableContainer = ReceivableGreenContainerLight,
            payable = PayableRedLight,
            payableContainer = PayableRedContainerLight,
            warning = WarningAmberLight,
            warningContainer = WarningAmberContainerLight,
            glassSurface = GlassCardSurfaceLight,
            glassSurfaceFallback = GlassCardFallbackLight,
            glassBorder = LightCardBorder,
            glassBorderTop = GlassBorderTopLight,
            glassBorderBottom = GlassBorderBottomLight,
            glassHighlightTop = GlassHighlightTopLight,
            glassHighlightBottom = GlassHighlightBottomLight,
            glassBarSurface = GlassBarSurfaceLight,
            glassBarFallback = GlassBarFallbackLight,
            glassSheetSurface = GlassSheetSurfaceLight,
            glassSheetFallback = GlassSheetFallbackLight,
            glassShadow = GlassShadowLight,
            glassAmbientOrbPrimary = GlassAmbientOrbPrimaryLight,
            glassAmbientOrbAccent = GlassAmbientOrbAccentLight,
            glassAmbientOrbPlatinum = GlassAmbientOrbPlatinumLight,
            heroStart = NavyDeep,
            heroEnd = NavyElevated,
            goldAccent = EmeraldAccentLight,
            heroPositive = HeroPositiveTint,
            heroNegative = HeroNegativeTint,
            heroPlatinum = HeroPlatinumTint,
            onHero = HeroOnSurface,
            onHeroMuted = Color(0xFFE8F0FC),
            heroSurfaceOverlay = HeroSurfaceOverlayLight,
            heroBorder = HeroBorderLight,
            heroMeshGlowPrimary = HeroMeshGlowPrimaryLight,
            heroMeshGlowAccent = HeroMeshGlowAccentLight,
            heroShadow = HeroShadowLight,
            onAction = OnSemanticActionLight,
            shimmerBase = ShimmerBaseLight,
            shimmerHighlight = ShimmerHighlightLight,
            qrBackground = QrQuietZoneWhite,
            isDark = false
        )
    }
    }

    val localizedStrings = remember(language) { stringsFor(language) }

    CompositionLocalProvider(
        LocalKhataColors provides semanticColors,
        LocalKhataStrings provides localizedStrings,
        LocalAnimationPreferences provides animationPreferences
    ) {
        MaterialTheme(
            colorScheme = if (isDark) NavyPlatinumDarkColors else NavyPlatinumLightColors,
            typography = Typography,
            shapes = KhataShapes,
            content = content
        )
    }
}
