package com.example.ui.theme

import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.example.R

object SonicFonts {
    val PlusJakartaSans = FontFamily(Font(R.font.plus_jakarta_sans, FontWeight.Normal))
    val Outfit = FontFamily(Font(R.font.outfit, FontWeight.Normal))
    val Inter = FontFamily(Font(R.font.inter, FontWeight.Normal))
    val JetBrainsMono = FontFamily(Font(R.font.jetbrains_mono, FontWeight.Normal))
    val PlayfairDisplay = FontFamily(Font(R.font.playfair_display, FontWeight.Normal))

    val availableFonts = listOf(
        "plus_jakarta_sans" to "Plus Jakarta Sans",
        "outfit" to "Outfit",
        "inter" to "Inter",
        "jetbrains_mono" to "JetBrains Mono",
        "playfair_display" to "Playfair Display",
        "system" to "System Default"
    )

    fun resolve(key: String): FontFamily {
        return when (key) {
            "plus_jakarta_sans" -> PlusJakartaSans
            "outfit" -> Outfit
            "inter" -> Inter
            "jetbrains_mono" -> JetBrainsMono
            "playfair_display" -> PlayfairDisplay
            else -> FontFamily.Default
        }
    }
}
