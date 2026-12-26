package com.easypuzzlebox.games.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.sp
import com.easypuzzlebox.games.R
import com.easypuzzlebox.games.ads.Ads
import com.easypuzzlebox.games.data.Effects
import com.easypuzzlebox.games.data.Store

/** Dark text on warm paper: high contrast without the glare of pure white. */
object Palette {
    val paper = Color(0xFFFAF4E8)
    val card = Color(0xFFFFFDF8)
    val line = Color(0xFFDDD2BD)
    val ink = Color(0xFF2A2622)
    val softInk = Color(0xFF5C544B)
    val brand = Color(0xFF1F5F5B)
    val wrong = Color(0xFFB3261E)

    val water = Color(0xFF24609B)
    val sudoku = Color(0xFF6A4C93)
    val tiles = Color(0xFF356E45)
    val blocks = Color(0xFF9C4A18)
}

/** Atkinson Hyperlegible, drawn by the Braille Institute for people with low vision. */
val Hyperlegible = FontFamily(
    Font(R.font.hyperlegible_regular, FontWeight.Normal),
    Font(R.font.hyperlegible_bold, FontWeight.Bold),
)

private fun style(size: Int, weight: FontWeight, line: Int) =
    TextStyle(fontFamily = Hyperlegible, fontSize = size.sp, fontWeight = weight, lineHeight = line.sp)

private val typography = Typography(
    headlineLarge = style(30, FontWeight.Bold, 36),
    headlineMedium = style(26, FontWeight.Bold, 32),
    titleLarge = style(22, FontWeight.Bold, 28),
    titleMedium = style(19, FontWeight.Bold, 24),
    bodyLarge = style(20, FontWeight.Normal, 28),
    bodyMedium = style(18, FontWeight.Normal, 25),
    labelLarge = style(19, FontWeight.Bold, 24),
    labelMedium = style(15, FontWeight.Bold, 19),
)

val LocalStore = staticCompositionLocalOf<Store> { error("no store") }
val LocalAds = staticCompositionLocalOf<Ads> { error("no ads") }
val LocalEffects = staticCompositionLocalOf<Effects> { error("no effects") }

@Composable
fun PuzzleTheme(store: Store, ads: Ads, effects: Effects, content: @Composable () -> Unit) {
    val density = LocalDensity.current
    // Text starts out large, so the phone's own text size setting only needs to add a little more.
    val scaled = Density(density.density, density.fontScale.coerceIn(1f, 1.3f))
    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = Palette.brand, onPrimary = Color.White,
            background = Palette.paper, onBackground = Palette.ink,
            surface = Palette.card, onSurface = Palette.ink, onSurfaceVariant = Palette.softInk,
            outline = Palette.line, error = Palette.wrong,
        ),
        typography = typography,
    ) {
        CompositionLocalProvider(
            LocalDensity provides scaled,
            LocalStore provides store,
            LocalAds provides ads,
            LocalEffects provides effects,
            content = content,
        )
    }
}
