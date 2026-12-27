package com.dicedraft.flick.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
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
    }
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
        content = content,
    )
}
