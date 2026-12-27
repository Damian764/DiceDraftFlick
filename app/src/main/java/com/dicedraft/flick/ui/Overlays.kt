package com.dicedraft.flick.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dicedraft.flick.config.DiceConfig
import com.dicedraft.flick.config.RelicConfig
import com.dicedraft.flick.model.*
import com.dicedraft.flick.ui.theme.Palette

/** Dims the board and swallows touches. Cards sit low, within thumb reach. */
@Composable
private fun Scrim(content: @Composable ColumnScope.() -> Unit) {
    Box(
        Modifier.fillMaxSize().background(Color(0xE6000000))
            .pointerInput(Unit) { awaitPointerEventScope { while (true) awaitPointerEvent().changes.forEach { it.consume() } } },
        contentAlignment = Alignment.BottomCenter,
    ) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
                .navigationBarsPadding().padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
            content = content,
        )
    }
}

@Composable
fun RewardOverlay(rewards: List<Reward>, onPick: (Int) -> Unit) = Scrim {
    Text("CHOOSE A REWARD", fontSize = 22.sp, fontWeight = FontWeight.Black, color = Palette.gold)
    rewards.forEachIndexed { index, reward ->
        val (title, description) = when (reward) {
            is Reward.NewDie ->
                "🎲 ${reward.type.name} DIE" to DiceConfig.description.getValue(reward.type)
            is Reward.NewRelic -> RelicConfig.all.getValue(reward.id).let { "✦ ${it.title}" to it.description }
        }
        Card(Modifier.fillMaxWidth().clickable { onPick(index) }, shape = RoundedCornerShape(14.dp)) {
            Column(Modifier.padding(16.dp)) {
                Text(title, fontWeight = FontWeight.Black, fontSize = 17.sp)
                Text(description, fontSize = 14.sp)
            }
        }
    }
}

@Composable
fun GameOverOverlay(game: GameState, onNewRun: () -> Unit) = Scrim {
    Text(
        if (game.victory) "DUNGEON CLEARED" else "YOU FELL",
        fontSize = 30.sp, fontWeight = FontWeight.Black,
        color = if (game.victory) Palette.gold else Palette.blood,
    )
    Text("Fight ${game.fightIndex + 1} · Run gold ${game.gold}", color = Palette.parchment)
    Button(onClick = onNewRun, modifier = Modifier.fillMaxWidth().height(56.dp)) {
        Text("NEW RUN", fontWeight = FontWeight.Black)
    }
}
