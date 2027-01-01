package com.dicedraft.flick.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.text.font.FontSynthesis
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.dicedraft.flick.R
import com.dicedraft.flick.model.DieType
import com.dicedraft.flick.model.SlotType

object Palette {
    val night = Color(0xFF10141C)
    val panel = Color(0xFF1C222E)
    val stone = Color(0xFF3B4149)
    val stoneDark = Color(0xFF232830)
    val parchment = Color(0xFFF4EBD8)
    val gold = Color(0xFFF2C14E)
    val blood = Color(0xFFD63A3A)
    val shield = Color(0xFF4A9BE8)
    val charge = Color(0xFFA066E0)
    val felt = Color(0xFF7A1F26)
    val wood = Color(0xFF7B4F2A)

    fun slot(type: SlotType) = when (type) {
        SlotType.ATTACK -> Color(0xFFF0602E)
        SlotType.GUARD -> shield
        SlotType.EVADE -> gold
        SlotType.CHARGE -> charge
    }

    fun die(type: DieType) = when (type) {
        DieType.STANDARD -> parchment
        DieType.HEAVY -> Color(0xFF9AA3AD)
        DieType.SWINGY -> Color(0xFFE8B53A)
        DieType.FROST -> Color(0xFFA9E4F5)
        DieType.EMBER -> Color(0xFFFF9A52)
        DieType.VAMPIRE -> Color(0xFFD9606E)
        DieType.STONE -> Color(0xFFB7A48A)
        DieType.GALE -> Color(0xFF8FE8B8)
        DieType.SPARK -> Color(0xFFC9A0F5)
        DieType.GILDED -> Color(0xFFFFDB3D)
        DieType.PRISM -> Color(0xFFF7A8DC)
        DieType.BONE -> Color(0xFF453856)
        DieType.BLADE -> Color(0xFFB8CCE8)
        DieType.HEART -> Color(0xFFFF8FA3)
        DieType.BRAMBLE -> Color(0xFF8DBB6A)
        DieType.CINDER -> Color(0xFFE0784A)
        DieType.WILD -> Color(0xFF6AD6D0)
    }
}

val PixelFont = FontFamily(Font(R.font.jersey10, FontWeight.Normal))

/** Jersey 10 is narrow and small for its size, so all text is scaled up. */
private const val TEXT_SCALE = 1.2f

private fun pixelTypography() = Typography().run {
    fun TextStyle.pixel() =
        copy(fontFamily = PixelFont, letterSpacing = 0.sp, fontSynthesis = FontSynthesis.None)
    copy(
        titleLarge = titleLarge.pixel(), titleMedium = titleMedium.pixel(), titleSmall = titleSmall.pixel(),
        bodyLarge = bodyLarge.pixel(), bodyMedium = bodyMedium.pixel(), bodySmall = bodySmall.pixel(),
        labelLarge = labelLarge.pixel(), labelMedium = labelMedium.pixel(), labelSmall = labelSmall.pixel(),
    )
}

@Composable
fun DiceDraftTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Palette.gold,
            onPrimary = Palette.night,
            background = Palette.night,
            surface = Palette.panel,
            onSurface = Palette.parchment,
            onBackground = Palette.parchment,
        ),
        typography = pixelTypography(),
    ) {
        val density = LocalDensity.current
        CompositionLocalProvider(
            LocalDensity provides Density(density.density, density.fontScale * TEXT_SCALE),
            content = content,
        )
    }
}
