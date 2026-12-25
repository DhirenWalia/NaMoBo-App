package com.example.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * NaMoBo Kolam Design Tokens — exact warm Indian craft palette.
 */
object NamoboColors {
    // Base surfaces & text
    val Cream = Color(0xFFF7EBDC)
    val SurfaceWhite = Color(0xFFFFF8EF)
    val PureWhite = Color(0xFFFFFFFF)
    val Ink = Color(0xFF3B2416)
    val InkMuted = Color(0xFF6A4E3C)
    val Placeholder = Color(0xFF86705C)
    val CardBorder = Color(0xFFE6D3BC)
    val Kajal = Color(0xFF2B1A10)

    // Primary peacock teal
    val Teal = Color(0xFF0E8C87)
    val TealDeep = Color(0xFF08625E)
    val TealTint = Color(0xFFDDEFEA)

    // Warm terracotta
    val Terracotta = Color(0xFFB04E28)
    val TerracottaDeep = Color(0xFF813718)
    val TerracottaTint = Color(0xFFF6DCCB)

    // Haldi yellow & marigold
    val StarYellow = Color(0xFFFFC531)
    val StarInk = Color(0xFF5A3A00)
    val StarYellowLight = Color(0xFFFFE7A6)
    val Marigold = Color(0xFFFF8A1F)

    // Feedback
    val SuccessGreen = Color(0xFF2E8B57)
    val SuccessGreenLight = Color(0xFFDCF2E4)
    val GentleCoral = Color(0xFFC2412D)
    val GentleCoralLight = Color(0xFFFBE1DC)

    // Disabled state
    val DisabledBg = Color(0xFFEFE4D6)
    val DisabledText = Color(0xFFA8927F)
    val DisabledBorder = Color(0xFFD6C3AE)

    // Legacy semantic aliases mapped onto Kolam tokens so every existing call site updates seamlessly
    val ActionBlue = Teal
    val ActionBlueLight = TealTint
    val NightIndigo = Color(0xFF2F4A9E)

    // Subject colours
    val SubjectMaths = Color(0xFF2F4A9E)
    val SubjectEnglish = Color(0xFFC2417A)
    val SubjectHindi = Color(0xFFD9650F)
    val SubjectEvs = Color(0xFF3E8E41)
    val SubjectDrawing = Color(0xFF8E44AD)

    // Parent-only level colours (always paired with text label, never colour alone)
    val LevelGreen = Color(0xFF2E8B57)
    val LevelYellow = Color(0xFFE6B400)
    val LevelOrange = Color(0xFFD96B27)
    val LevelRed = Color(0xFFC2412D)

    fun forLevel(level: String): Color = when (level.uppercase()) {
        "GREEN" -> LevelGreen
        "YELLOW" -> LevelYellow
        "ORANGE" -> LevelOrange
        "RED" -> LevelRed
        else -> LevelYellow
    }

    fun forSubject(subject: String): Color = when (subject.uppercase()) {
        "MATHS" -> SubjectMaths
        "ENGLISH" -> SubjectEnglish
        "HINDI" -> SubjectHindi
        "EVS" -> SubjectEvs
        "DRAWING" -> SubjectDrawing
        else -> Teal
    }

    val AppBarPalette = listOf(SubjectMaths, SubjectEnglish, SubjectHindi, SubjectEvs, Teal, Terracotta)
}
