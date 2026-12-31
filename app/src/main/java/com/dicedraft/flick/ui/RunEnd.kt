package com.dicedraft.flick.ui

import com.dicedraft.flick.engine.Camp
import com.dicedraft.flick.engine.tr
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dicedraft.flick.config.EnemyConfig
import com.dicedraft.flick.engine.Banter
import com.dicedraft.flick.engine.Progress
import com.dicedraft.flick.engine.Score
import com.dicedraft.flick.engine.Unlock
import com.dicedraft.flick.feedback.Sfx
import com.dicedraft.flick.model.*
import com.dicedraft.flick.ui.theme.Palette

/** The score counts up, shows what was just missed, and offers the next run in one tap. */
@Composable
fun RunEndScreen(
    game: GameState, progress: Progress, fresh: List<Unlock>,
    onPlay: (HeroId, Int) -> Unit, onOptions: () -> Unit, onMenu: () -> Unit, onKeepGoing: () -> Unit = {},
) {
    val audio = LocalAudio.current
    val lines = remember(game) { Score.lines(game).filter { it.points > 0 } }
    val total = lines.sumOf { it.points }
    val count = remember(game) { Animatable(0f) }
    var shown by remember(game) { mutableStateOf(0) }
    LaunchedEffect(game) {
        kotlinx.coroutines.delay(250)
        var sum = 0
        lines.forEachIndexed { i, line ->
            shown = i + 1
            sum += line.points
            audio?.play(Sfx.COIN, rate = 0.8f + i * 0.1f, volume = 0.6f)
            count.animateTo(sum.toFloat(), tween(260))
        }
    }
    val done = shown == lines.size && !count.isRunning
    val best = progress.bestScore
    Column(
        Modifier.fillMaxSize().background(Palette.night)
            .pointerInput(Unit) { detectTapGestures { } }
            .systemBarsPadding().padding(horizontal = 20.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                if (game.victory) tr("DUNGEON CLEARED") else tr("YOU FELL"),
                style = loud(36, if (game.victory) Palette.gold else Palette.blood),
            )
            Text(
                if (game.victory) tr("Level %s conquered.", game.level)
                else tr("To %s · zone %s, step %s", tr(EnemyConfig.all.getValue(game.enemy.id).name), game.zone + 1, game.row + 1),
                fontSize = 14.sp, color = Palette.parchment, textAlign = TextAlign.Center,
            )
            Text(
                if (game.victory) tr("You got out. By morning you are at the bottom again: loop %s.", progress.runs + 1)
                else tr("Time turns back. Loop %s begins.", progress.runs + 1),
                fontSize = 13.sp, color = Palette.shield, textAlign = TextAlign.Center,
            )
            Text(
                tr("+%s Echoes for the camp.", Camp.echoes(game)),
                fontSize = 13.sp, fontWeight = FontWeight.Black, color = Palette.shield,
            )
            if (!game.victory && game.enemy.hp > 0 && game.enemy.hp * 4 <= game.enemy.maxHp) {
                Text(tr("It had only %s HP left!", game.enemy.hp), style = loud(18, Palette.gold))
            }
            if (game.daily.isNotEmpty()) {
                Text(tr("DAILY RUN %s", game.daily), fontSize = 13.sp, fontWeight = FontWeight.Black, color = Palette.shield)
            }
            if (progress.settings.chatter) {
                Row(
                    Modifier.fillMaxWidth().background(Palette.panel, PixelShape()).padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    BoneDie(34.dp)
                    Text(
                        Banter.farewell(game), fontSize = 13.sp, lineHeight = 15.sp, color = Palette.parchment,
                        modifier = Modifier.padding(start = 10.dp),
                    )
                }
            }
            Text("${count.value.toInt()}", style = loud(64, Palette.gold))
            if (done) {
                when {
                    progress.runs > 1 && total >= best -> Text(tr("NEW BEST!"), style = loud(26, Palette.charge))
                    best > total -> Text(
                        tr("%s short of your best, %s", best - total, best),
                        fontSize = 14.sp, color = Palette.parchment,
                    )
                }
            }
            Column(Modifier.fillMaxWidth().background(Palette.panel, PixelShape()).padding(12.dp)) {
                lines.forEachIndexed { i, line ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        val alpha = if (i < shown) 1f else 0f
                        Text(line.label, fontSize = 13.sp, color = Palette.parchment.copy(alpha = alpha))
                        Text(
                            "+${line.points}", fontSize = 13.sp, fontWeight = FontWeight.Black,
                            color = Palette.gold.copy(alpha = alpha),
                        )
                    }
                }
            }
            Text(
                tr("%s turns · best turn %s damage · %s relics", game.turnsPlayed, game.bestTurn, game.relics.size),
                fontSize = 12.sp, color = Palette.parchment.copy(alpha = 0.8f),
            )
            fresh.forEach { Text(tr("UNLOCKED: %s", unlockTitle(it)), style = loud(20, Palette.gold)) }
            NextUnlock(progress)
            val clipboard = LocalClipboardManager.current
            var copied by remember { mutableStateOf(false) }
            OutlinedButton(
                onClick = { clipboard.setText(AnnotatedString(game.seed)); copied = true },
                shape = PixelShape(),
            ) { Text(if (copied) tr("SEED COPIED") else tr("COPY SEED %s", game.seed), fontWeight = FontWeight.Black) }
        }
        if (game.victory) {
            Button(
                onClick = onKeepGoing,
                shape = PixelShape(), modifier = Modifier.fillMaxWidth().height(52.dp),
            ) { Text(tr("KEEP GOING · ENDLESS"), fontSize = 18.sp, fontWeight = FontWeight.Black) }
        }
        if (game.victory && game.level < progress.maxLevel && game.daily.isEmpty()) {
            Button(
                onClick = { onPlay(game.hero, game.level + 1) },
                shape = PixelShape(), modifier = Modifier.fillMaxWidth().height(52.dp),
            ) { Text(tr("TRY LEVEL %s", game.level + 1), fontSize = 18.sp, fontWeight = FontWeight.Black) }
        }
        Button(
            onClick = { onPlay(game.hero, game.level) },
            shape = PixelShape(), modifier = Modifier.fillMaxWidth().height(60.dp),
        ) { Text(tr("PLAY AGAIN"), fontSize = 22.sp, fontWeight = FontWeight.Black) }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onOptions, Modifier.weight(1f).height(48.dp), shape = PixelShape()) {
                Text(tr("CHANGE HERO"), fontWeight = FontWeight.Black)
            }
            OutlinedButton(onMenu, Modifier.weight(1f).height(48.dp), shape = PixelShape()) {
                Text(tr("MAIN MENU"), fontWeight = FontWeight.Black)
            }
        }
    }
}

/** The closest thing still locked, as a reason to go again. */
@Composable
private fun NextUnlock(progress: Progress) {
    val next = Unlock.entries.filter { !progress.isOpen(it) }
        .maxByOrNull { it.current(progress).toFloat() / it.target } ?: return
    val current = next.current(progress).coerceIn(0, next.target)
    Column(Modifier.fillMaxWidth().background(Palette.panel, PixelShape()).padding(12.dp)) {
        Text(
            tr("NEXT UNLOCK: %s (%s/%s)", unlockTitle(next), current, next.target),
            fontSize = 13.sp, fontWeight = FontWeight.Black, color = Palette.parchment,
        )
        Text(tr(next.requirement), fontSize = 12.sp, color = Palette.parchment.copy(alpha = 0.8f))
        Box(Modifier.fillMaxWidth().padding(top = 4.dp).height(8.dp).background(Palette.stoneDark)) {
            Box(Modifier.fillMaxWidth(current.toFloat() / next.target).fillMaxHeight().background(Palette.gold))
        }
    }
}
