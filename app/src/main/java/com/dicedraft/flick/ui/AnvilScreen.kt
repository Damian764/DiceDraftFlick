package com.dicedraft.flick.ui

import com.dicedraft.flick.engine.tr
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dicedraft.flick.config.AnvilConfig
import com.dicedraft.flick.engine.Faces
import com.dicedraft.flick.model.*
import com.dicedraft.flick.ui.theme.Palette

/** Pick one face of one die to work on. Tap a face to see the change, then confirm. */
@Composable
fun AnvilScreen(game: GameState, onStrike: (Int, Int) -> Unit, onBack: () -> Unit) {
    val work = game.anvil ?: return
    var picked by remember(work) { mutableStateOf<Pair<Int, Int>?>(null) }
    Column(
        Modifier.fillMaxSize().background(Palette.night)
            .pointerInput(Unit) { detectTapGestures { } }
            .systemBarsPadding().padding(horizontal = 14.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(AnvilConfig.title(work), style = loud(30, stampColor(work)))
        Text(
            AnvilConfig.description(work), fontSize = 14.sp, lineHeight = 16.sp,
            color = Palette.parchment, textAlign = TextAlign.Center,
        )
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            game.dice.forEach { die ->
                Column(Modifier.fillMaxWidth().background(Palette.panel, PixelShape()).padding(8.dp)) {
                    Text(
                        tr("%s DIE", tr(die.type.name)) + if (die.upgraded) " +" else "",
                        fontSize = 13.sp, fontWeight = FontWeight.Black, color = Palette.die(die.type),
                    )
                    Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                        Faces.of(die).forEachIndexed { i, side ->
                            val chosen = picked == die.id to i
                            val open = Faces.canWork(side, work)
                            Box(
                                Modifier
                                    .border(2.dp, if (chosen) Palette.gold else Palette.panel, PixelShape())
                                    .clickable(enabled = open) { picked = die.id to i }
                                    .semantics { contentDescription = "${die.type.name} die face ${i + 1}" }
                                    .padding(3.dp),
                            ) {
                                DieFace(Die(die.id, die.type, side.value, stamp = side.stamp), 44.dp)
                            }
                        }
                    }
                }
            }
        }
        val choice = picked?.let { (id, i) -> game.dice.find { it.id == id }?.let { Triple(it, i, Faces.of(it)[i]) } }
        Row(
            Modifier.height(60.dp), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            if (choice == null) {
                Text(tr("Tap a face."), fontSize = 14.sp, color = Palette.parchment.copy(alpha = 0.7f))
            } else {
                val (die, _, side) = choice
                val after = Faces.worked(side, work)
                DieFace(Die(die.id, die.type, side.value, stamp = side.stamp), 48.dp)
                Text("→", style = loud(30, Palette.gold))
                DieFace(Die(die.id, die.type, after.value, stamp = after.stamp), 56.dp)
                if (side.stamp != null && work != Work.REFORGE) {
                    Text(tr("replaces\n%s", tr(side.stamp.name)), fontSize = 11.sp, color = Palette.blood)
                }
            }
        }
        Button(
            onClick = { picked?.let { onStrike(it.first, it.second) } }, enabled = picked != null,
            shape = PixelShape(), modifier = Modifier.fillMaxWidth().height(54.dp),
        ) { Text(tr("STRIKE"), fontSize = 20.sp, fontWeight = FontWeight.Black) }
        OutlinedButton(onBack, Modifier.fillMaxWidth().height(46.dp), shape = PixelShape()) {
            Text(tr("BACK"), fontWeight = FontWeight.Black)
        }
    }
}
