package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val NamoboLightColors = lightColorScheme(
    primary = NamoboColors.Teal,
    onPrimary = NamoboColors.SurfaceWhite,
    primaryContainer = NamoboColors.TealTint,
    onPrimaryContainer = NamoboColors.TealDeep,
    secondary = NamoboColors.Terracotta,
    onSecondary = NamoboColors.SurfaceWhite,
    secondaryContainer = NamoboColors.TerracottaTint,
    onSecondaryContainer = NamoboColors.TerracottaDeep,
    tertiary = NamoboColors.StarYellow,
    onTertiary = NamoboColors.StarInk,
    tertiaryContainer = NamoboColors.StarYellowLight,
    onTertiaryContainer = NamoboColors.StarInk,
    error = NamoboColors.GentleCoral,
    onError = NamoboColors.SurfaceWhite,
    errorContainer = NamoboColors.GentleCoralLight,
    onErrorContainer = NamoboColors.GentleCoral,
    background = NamoboColors.Cream,
    onBackground = NamoboColors.Ink,
    surface = NamoboColors.Cream,
    onSurface = NamoboColors.Ink,
    surfaceVariant = NamoboColors.SurfaceWhite,
    onSurfaceVariant = NamoboColors.InkMuted,
    outline = NamoboColors.CardBorder,
    outlineVariant = NamoboColors.DisabledBorder
)

private val NamoboShapes = Shapes(
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun NamoboTheme(
    langCode: String = "en",
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = NamoboLightColors,
        typography = buildNamoboTypography(namoboFontFor(langCode)),
        shapes = NamoboShapes,
        content = content
    )
}
