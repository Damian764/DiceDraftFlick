package com.dicedraft.flick.ui

import androidx.compose.animation.core.Animatable
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.tween
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dicedraft.flick.GameViewModel
import com.dicedraft.flick.Screen
import com.dicedraft.flick.config.MapConfig
import com.dicedraft.flick.engine.Combat
import com.dicedraft.flick.engine.GameEngine
import com.dicedraft.flick.feedback.SoundHooks
import com.dicedraft.flick.feedback.thud
import com.dicedraft.flick.feedback.tick
import com.dicedraft.flick.model.*
import com.dicedraft.flick.ui.theme.Palette
import kotlin.math.roundToInt

@Composable
fun GameScreen(viewModel: GameViewModel) {
    val ui by viewModel.ui.collectAsStateWithLifecycle()
    val game = ui.game
    val step = ui.step
    val haptics = LocalHapticFeedback.current
    val settings = ui.progress.settings
    val sound = remember(settings.sound) { SoundHooks(settings.sound) }
    DisposableEffect(sound) { onDispose { sound.release() } }

    val drag = remember { DragState() }
    var bounce by remember { mutableStateOf<Pair<Int, Offset>?>(null) }
    var origin by remember { mutableStateOf(Offset.Zero) }
    val density = LocalDensity.current
    val magnet = with(density) { 18.dp.toPx() }
    val ghost = with(density) { 64.dp.toPx() }

    // Screen shake with a short hitstop before it, on every damaging step.
    val shake = remember { Animatable(0f) }
    LaunchedEffect(ui.stepNumber) {
        if (ui.stepNumber == 0 || step == null) return@LaunchedEffect
        sound.step(step.kind)
        haptics.thud()
        val heavy = step.kind in listOf(
            StepKind.ATTACK, StepKind.ENEMY_HIT, StepKind.PARRY, StepKind.HEAVY_STRIKE, StepKind.THORNS,
        )
        if (heavy && settings.shake) {
            kotlinx.coroutines.delay(70)
            for (x in listOf(18f, -14f, 9f, -5f, 0f)) shake.animateTo(x, tween(35))
        }
    }
    LaunchedEffect(game.phase) { if (game.phase == Phase.ROLLING) sound.roll() }

    val hovered = drag.dieId?.let { id ->
        drag.slotAt(drag.position, magnet)?.takeIf { GameEngine.canAssign(game, id, it) }
    }
    LaunchedEffect(hovered) { if (hovered != null) haptics.tick() }
    val previewState = hovered?.let { slot -> GameEngine.hypothetical(game, drag.dieId!!, slot) } ?: game
    val preview = Combat.preview(previewState)
    var help by rememberSaveable { mutableStateOf(false) }
    var showMap by rememberSaveable { mutableStateOf(false) }
    val toMenu = { viewModel.show(Screen.MENU) }
    // Back closes what is open first, then leaves for the menu. The run is saved.
    BackHandler {
        when {
            help -> help = false
            showMap -> showMap = false
            else -> toMenu()
        }
    }

    fun place(dieId: Int, slot: SlotType): Boolean {
        val ok = viewModel.assign(dieId, slot)
        if (ok) {
            haptics.tick(); sound.place()
        } else {
            haptics.thud(); sound.reject()
        }
        return ok
    }

    val drafting = game.phase == Phase.DRAFTING
    val picked = game.dice.find { it.id == ui.selectedDie && it.slot == null && !it.stolen }

    /** What the slot's number would become with the selected die added. */
    fun projected(slot: SlotType): String? {
        if (hovered != null || picked == null) return null
        val next = GameEngine.hypothetical(game, picked.id, slot) ?: return null
        val after = Combat.preview(next)
        return when (slot) {
            SlotType.ATTACK -> "${after.attack}"
            SlotType.GUARD -> "${after.guard}"
            SlotType.EVADE -> "${after.dodgeChance}%"
            SlotType.CHARGE -> "${game.charge + after.charge}"
        }
    }

    @Composable
    fun dieView(die: Die, size: Int) {
        DraggableDie(
            die = die,
            size = size.dp,
            drag = drag,
            enabled = drafting && !die.stolen,
            selected = ui.selectedDie == die.id,
            onTap = {
                haptics.tick()
                if (die.slot == null) viewModel.selectDie(die.id) else viewModel.unassign(die.id)
            },
            onDrop = { velocity ->
                val released = drag.position
                // Centre of the floating copy, which sits above the finger.
                val ghostCenter = released - Offset(0f, ghost / 2)
                val flicked = velocity.getDistance() > with(density) { 700.dp.toPx() }
                val target = drag.slotAt(released, magnet)
                    ?: if (flicked) drag.flickTarget(velocity, magnet) else null
                when {
                    // Dragged out of its slot to nowhere in particular: back to the tray.
                    target == null && die.slot != null -> viewModel.unassign(die.id)
                    target == null -> bounce = die.id to ghostCenter
                    target == die.slot -> Unit
                    !place(die.id, target) && die.slot == null -> bounce = die.id to ghostCenter
                    else -> Unit
                }
            },
        )
    }

    Box(
        Modifier.fillMaxSize().background(Palette.night)
            .onGloballyPositioned { origin = it.positionInRoot() },
    ) {
        Column(
            Modifier.fillMaxSize().systemBarsPadding().graphicsLayer { translationX = shake.value },
        ) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                MenuButton(toMenu)
                Text(
                    "ZONE ${game.zone + 1} · STEP ${game.row + 1}/${MapConfig.rows.size}",
                    fontWeight = FontWeight.Black, color = Palette.parchment,
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("GOLD: ${game.gold}", fontSize = 13.sp, fontWeight = FontWeight.Black, color = Palette.gold)
                    Text(
                        "MAP", fontSize = 11.sp, fontWeight = FontWeight.Black, color = Palette.night,
                        modifier = Modifier.padding(start = 8.dp)
                            .background(Palette.gold, PixelShape())
                            .clickable(onClickLabel = "Show map") { showMap = true }
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                    )
                    Text(
                        "?", fontWeight = FontWeight.Black, color = Palette.night,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(start = 6.dp).size(26.dp)
                            .background(Palette.parchment, PixelShape())
                            .clickable(onClickLabel = "Show rules") { help = true }
                            .padding(top = 2.dp),
                    )
                }
            }

            Box(Modifier.weight(0.35f).fillMaxWidth()) {
                EnemyZone(game, step, ui.stepNumber, preview, Modifier.matchParentSize())
                // Owned relics, down the side. Tap to read them.
                Column(
                    Modifier.align(Alignment.BottomStart).padding(4.dp)
                        .clickable(onClickLabel = "Show relics") { help = true },
                ) {
                    game.relics.toList().chunked(4).forEach { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.padding(top = 2.dp)) {
                            row.forEach { RelicIcon(it, 20.dp, upgraded = it in game.upgradedRelics) }
                        }
                    }
                }
            }

            Column(Modifier.weight(0.33f).padding(horizontal = 8.dp)) {
                Row(
                    Modifier.fillMaxWidth().weight(0.3f),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val lunge = remember { Animatable(0f) }
                    LaunchedEffect(ui.stepNumber) {
                        if (step?.kind == StepKind.ATTACK || step?.kind == StepKind.HEAVY_STRIKE) {
                            lunge.animateTo(1f, tween(90))
                            lunge.animateTo(0f, tween(220))
                        }
                    }
                    HeroArt(
                        hero = game.hero,
                        modifier = Modifier.fillMaxHeight().aspectRatio(1f).graphicsLayer {
                            translationX = lunge.value * 60f
                            translationY = -lunge.value * 40f
                        },
                    )
                    Column(Modifier.weight(1f).padding(start = 8.dp)) {
                        HpBar(
                            step?.playerHp ?: game.playerHp, game.playerMaxHp,
                            step?.playerShield ?: game.playerShield,
                            loss = if (drafting) preview.damageTaken else 0,
                        )
                        val forecast = if (!drafting) "" else buildList {
                            add(
                                when {
                                    preview.parry -> "PARRY ready"
                                    preview.dodgeChance > 0 ->
                                        "${preview.dodgeChance}% dodge, else take ${preview.damageTaken}"
                                    preview.damageTaken > 0 -> "You take ${preview.damageTaken}"
                                    else -> "You take no damage"
                                },
                            )
                            if (preview.damageDealt > 0) {
                                add(if (preview.damageDealt >= game.enemy.hp) "KILLS" else "deal ${preview.damageDealt}")
                            }
                            if (preview.healed > 0) add("+${preview.healed} HP")
                            if (preview.gold > 0) add("+${preview.gold} gold")
                            if (preview.burn > game.enemy.burn) add("burn ${preview.burn}")
                        }.joinToString(" · ")
                        Text(forecast, fontSize = 12.sp, lineHeight = 14.sp, maxLines = 2, color = Palette.parchment)
                    }
                }
                Row(
                    Modifier.fillMaxWidth().weight(0.7f).padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    SlotType.entries.forEach { slot ->
                        ActionSlot(
                            slot = slot,
                            game = game,
                            shown = preview,
                            highlighted = hovered == slot,
                            inviting = ui.selectedDie?.let { GameEngine.canAssign(game, it, slot) } == true,
                            charge = step?.charge
                                ?: if (drafting) game.charge + preview.charge else game.charge,
                            drag = drag,
                            onClick = { ui.selectedDie?.let { place(it, slot) } },
                            die = { dieView(it, 34) },
                            combo = Combat.combo(previewState, slot),
                            projected = projected(slot),
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                        )
                    }
                }
            }

            DiceTray(
                game = game,
                bounce = bounce,
                onBounceDone = { bounce = null },
                onReroll = { haptics.thud(); sound.roll(); viewModel.reroll() },
                onEndTurn = { viewModel.endTurn() },
                selected = picked,
                onFlip = { haptics.thud(); sound.roll(); viewModel.flip() },
                die = { die, size -> dieView(die, size.value.toInt()) },
                modifier = Modifier.weight(0.32f).fillMaxWidth(),
            )
        }

        if (step != null && step.text.isNotEmpty()) {
            FloatingText(step, ui.stepNumber)
        }

        drag.dieId?.let { id ->
            game.dice.find { it.id == id }?.let { die ->
                // The copy sits above the finger so the thumb does not hide it.
                val at = drag.position - origin - Offset(ghost / 2, ghost)
                DieFace(die, 64.dp, Modifier.offset { IntOffset(at.x.roundToInt(), at.y.roundToInt()) })
            }
        }

        when (game.phase) {
            Phase.REWARD -> RewardOverlay(game, viewModel::pickReward)
            Phase.FORGE -> ForgeOverlay(game, viewModel::pickReward)
            Phase.SHOP -> ShopScreen(game, viewModel::buy, viewModel::rerollShop, viewModel::leaveShop)
            Phase.PATH -> MapOverlay(game, viewModel::pickPath, viewModel::newRun, ui.progress, toMenu, onClose = null)
            Phase.GAME_OVER -> GameOverOverlay(game, ui.progress, ui.fresh, viewModel::newRun, toMenu)
            else -> if (showMap) {
                MapOverlay(
                    game, viewModel::pickPath,
                    onNewRun = { seed, hero, level -> showMap = false; viewModel.newRun(seed, hero, level) },
                    progress = ui.progress,
                    onMenu = toMenu,
                    onClose = { showMap = false },
                )
            }
        }
        if (help) HelpOverlay(game) { help = false }
    }
}

/** Three bars, drawn because the pixel font has no menu glyph. */
@Composable
private fun MenuButton(onClick: () -> Unit) {
    Column(
        Modifier.size(26.dp).background(Palette.panel, PixelShape())
            .clickable(onClickLabel = "Main menu", onClick = onClick)
            .semantics { contentDescription = "Main menu" }
            .padding(6.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        repeat(3) { Box(Modifier.fillMaxWidth().height(3.dp).background(Palette.parchment)) }
    }
}

@Composable
private fun BoxScope.FloatingText(step: ResolveStep, number: Int) {
    val rise = remember(number) { Animatable(0f) }
    LaunchedEffect(number) { rise.animateTo(1f, tween(600)) }
    val color = when (step.kind) {
        StepKind.GUARD, StepKind.HEAL -> Palette.shield
        StepKind.CHARGE, StepKind.STUNNED -> Palette.charge
        StepKind.EVADE, StepKind.DODGE, StepKind.PARRY, StepKind.INTERRUPT -> Palette.gold
        else -> Palette.blood
    }
    Text(
        step.text,
        fontSize = 32.sp, fontWeight = FontWeight.Black, color = color,
        modifier = Modifier
            .align(Alignment.TopCenter)
            .fillMaxWidth()
            .wrapContentWidth()
            .graphicsLayer {
                val height = 800.dp.toPx()
                translationY = height * (if (step.onEnemy) 0.22f else 0.48f) - rise.value * 80f
                alpha = 1f - rise.value * rise.value
            },
    )
}
