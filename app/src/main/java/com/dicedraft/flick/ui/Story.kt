package com.dicedraft.flick.ui

import com.dicedraft.flick.engine.tr
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dicedraft.flick.model.EnemyId
import com.dicedraft.flick.ui.theme.Palette

/** Why the dungeon keeps starting over. */
internal fun storyText() = tr(
    "The only way out of this dungeon leads past the Ember Drake.\n\n" +
        "Fall, and time turns back. You wake at the bottom, at the same hour, as if nothing happened.\n\n" +
        "Only one thing remembers: a talking die called Knucklebones. " +
        "The Drake swallowed the rest of him, and he wants it back.",
)

/** Shown once, before the first menu. The codex keeps the text. */
@Composable
internal fun Story(onDone: () -> Unit) = Column(
    Modifier.fillMaxSize().background(Palette.night).systemBarsPadding().padding(horizontal = 24.dp, vertical = 12.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
) {
    Column(
        Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
    ) {
        EnemyArt(EnemyId.DRAKE, Modifier.size(128.dp))
        Text(tr("THE LOOP"), fontSize = 30.sp, fontWeight = FontWeight.Black, color = Palette.gold)
        Text(storyText(), fontSize = 16.sp, lineHeight = 21.sp, color = Palette.parchment, textAlign = TextAlign.Center)
        BoneDie(56.dp)
    }
    Button(onClick = onDone, shape = PixelShape(), modifier = Modifier.fillMaxWidth().height(54.dp)) {
        Text(tr("WAKE UP"), fontSize = 18.sp, fontWeight = FontWeight.Black)
    }
}
