package com.dicedraft.flick.ui

import com.dicedraft.flick.engine.Npc
import com.dicedraft.flick.engine.tr
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dicedraft.flick.config.EventConfig
import com.dicedraft.flick.engine.GameEngine
import com.dicedraft.flick.model.*
import com.dicedraft.flick.ui.theme.Palette

/** A short choice between fights: a story line, two or three options, then what happened. */
@Composable
fun EventOverlay(game: GameState, rescued: Set<Npc>, onChoose: (Int) -> Unit, onLeave: () -> Unit) {
    val event = EventConfig.all.getValue(game.event ?: return)
    Scrim {
        Text("?", style = loud(60, Palette.gold))
        Text(tr(event.title).uppercase(), style = loud(28, Palette.gold))
        Text(
            tr(event.text), fontSize = 15.sp, lineHeight = 18.sp, color = Palette.parchment, textAlign = TextAlign.Center,
        )
        Text(
            tr("HP %s/%s · GOLD %s", game.playerHp, game.playerMaxHp, game.gold),
            fontSize = 14.sp, fontWeight = FontWeight.Black, color = Palette.parchment,
        )
        val result = game.eventResult
        if (result == null) {
            event.choices.forEachIndexed { index, choice ->
                val open = GameEngine.canChoose(game, index)
                val color = if (open) Palette.gold else Palette.stone
                Column(
                    Modifier.fillMaxWidth().background(Palette.panel, PixelShape())
                        .border(2.dp, color, PixelShape())
                        .clickable(enabled = open, onClickLabel = choice.label) { onChoose(index) }
                        .padding(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(tr(choice.label), fontSize = 17.sp, fontWeight = FontWeight.Black, color = color)
                    Text(
                        tr(choice.detail), fontSize = 13.sp, lineHeight = 15.sp, textAlign = TextAlign.Center,
                        color = Palette.parchment.copy(alpha = if (open) 0.85f else 0.4f),
                    )
                }
            }
        } else {
            Text(result, style = loud(22, Palette.parchment))
            Npc.entries.find { it.event == game.event && it in rescued }?.let {
                Text(
                    tr("%s is waiting at your camp.", tr(it.title)),
                    fontSize = 14.sp, fontWeight = FontWeight.Black, color = Palette.shield, textAlign = TextAlign.Center,
                )
            }
            Button(onClick = onLeave, shape = PixelShape(), modifier = Modifier.fillMaxWidth().height(52.dp)) {
                Text(tr("CONTINUE"), fontWeight = FontWeight.Black)
            }
        }
    }
}
