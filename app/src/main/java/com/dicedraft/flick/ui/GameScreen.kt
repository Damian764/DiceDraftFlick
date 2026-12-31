package com.dicedraft.flick.ui

import com.dicedraft.flick.engine.tr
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.boundsInRoot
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
import com.dicedraft.flick.config.EnemyConfig
import com.dicedraft.flick.config.MapConfig
import com.dicedraft.flick.config.ZoneConfig
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.dicedraft.flick.engine.Banter
import com.dicedraft.flick.engine.Combat
import com.dicedraft.flick.engine.GameEngine
import com.dicedraft.flick.engine.Tutorial
import com.dicedraft.flick.feedback.Sfx
import com.dicedraft.flick.feedback.thud
import com.dicedraft.flick.feedback.tick
import com.dicedraft.flick.model.*
import com.dicedraft.flick.ui.theme.Palette
import kotlin.math.roundToInt
import kotlin.random.Random

@Composable
fun GameScreen(viewModel: GameViewModel) {
    val ui by viewModel.ui.collectAsStateWithLifecycle()
    val game = ui.game
    val step = ui.step
    val lesson = ui.lesson?.let { Tutorial.lessons[it] }
    val haptics = LocalHapticFeedback.current
    val settings = ui.progress.settings
    val audio = LocalAudio.current

    val drag = remember { DragState() }
    var bounce by remember { mutableStateOf<Pair<Int, Offset>?>(null) }
    var origin by remember { mutableStateOf(Offset.Zero) }
    val density = LocalDensity.current
    val magnet = with(density) { 18.dp.toPx() }
    val ghost = with(density) { 64.dp.toPx() }

    val shake = remember { Animatable(0f) }
    val particles = remember { Particles() }
    var enemyAt by remember { mutableStateOf(Offset.Zero) }
    var heroAt by remember { mutableStateOf(Offset.Zero) }
    val flash = remember { Animatable(0f) }
    var flashColor by remember { mutableStateOf(Color.White) }
    val heroHurt = remember { Animatable(0f) }

    // Each resolve step gets a sound, sparks and, when it hurts, a hitstop and a shake.
    LaunchedEffect(ui.stepNumber) {
        if (ui.stepNumber == 0 || step == null) return@LaunchedEffect
        val amount = amountOf(step.text)
        // The pitch climbs with every step of the chain.
        val rate = 1f + 0.07f * (ui.stepNumber - 1).coerceAtMost(8)
        audio?.play(soundOf(step, amount), rate)
        val dealt = step.onEnemy &&
            step.kind in listOf(StepKind.ATTACK, StepKind.PARRY, StepKind.HEAVY_STRIKE)
        val taken = step.kind == StepKind.ENEMY_HIT || step.kind == StepKind.THORNS
        if (dealt || taken) haptics.thud() else haptics.tick()
        val unit = with(density) { 6.dp.toPx() }
        if (dealt) {
            val colors = if (step.kind == StepKind.PARRY) listOf(Palette.gold, Color.White)
            else listOf(Palette.blood, Color(0xFFFF8A1F), Color.White)
            particles.burst(enemyAt, colors, 8 + amount.coerceAtMost(40), unit * 70, unit)
        }
        if (taken) particles.burst(heroAt, listOf(Palette.blood, Color(0xFF7A1F26)), 18, unit * 50, unit)
        when (step.kind) {
            StepKind.GUARD -> particles.burst(heroAt, listOf(Palette.shield, Color.White), 14, unit * 35, unit)
            StepKind.HEAL, StepKind.OVERKILL -> particles.burst(
                if (step.onEnemy) enemyAt else heroAt,
                if (isGold(step.text)) listOf(Palette.gold, Color.White) else listOf(Color(0xFF6FCF7C)),
                16, unit * 40, unit,
            )
            StepKind.CHARGE -> particles.burst(heroAt, listOf(Palette.charge, Color.White), 14, unit * 35, unit)
            else -> Unit
        }
        if (dealt && step.enemyHp <= 0) {
            audio?.play(Sfx.DEATH)
            particles.burst(enemyAt, listOf(Palette.parchment, Palette.blood, Palette.gold), 70, unit * 100, unit * 1.4f)
        }
        if (dealt || taken) {
            flashColor = if (taken) Palette.blood else Color.White
            launch {
                flash.snapTo((0.08f + amount * 0.008f).coerceAtMost(0.4f))
                flash.animateTo(0f, tween(220))
            }
            if (taken) launch {
                heroHurt.snapTo(1f)
                heroHurt.animateTo(0f, tween(300))
            }
            if (settings.shake) {
                delay((30L + amount * 2).coerceAtMost(90L))
                val power = (10f + amount * 1.1f).coerceAtMost(46f)
                for (x in listOf(1f, -0.8f, 0.55f, -0.35f, 0.15f, 0f)) shake.animateTo(x * power, tween(28))
            }
        }
    }
    LaunchedEffect(game.phase) {
        when (game.phase) {
            Phase.ROLLING -> audio?.play(Sfx.ROLL)
            Phase.GAME_OVER -> audio?.play(if (game.victory) Sfx.WIN else Sfx.LOSE)
            else -> Unit
        }
    }
    LaunchedEffect(drag.dieId) { if (drag.dieId != null) audio?.play(Sfx.PICK) }

    // A new pair or run gets its own jingle.
    val combos = if (game.phase == Phase.DRAFTING) SlotType.entries.count { Combat.combo(game, it) != null } else 0
    var combosBefore by remember { mutableStateOf(combos) }
    LaunchedEffect(combos) {
        if (combos > combosBefore) audio?.play(Sfx.COMBO)
        combosBefore = combos
    }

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
            haptics.tick(); audio?.play(Sfx.PLACE)
        } else {
            haptics.thud(); audio?.play(Sfx.REJECT)
        }
        return ok
    }

    val drafting = game.phase == Phase.DRAFTING
    // Knucklebones: the throw being shown, and what he is saying.
    var toss by remember { mutableStateOf<Toss?>(null) }
    var said by remember { mutableStateOf<String?>(null) }
    fun say(line: String?) {
        if (settings.chatter && line != null && lesson == null) said = line
    }
    fun remark(moment: Banter.Moment, chance: Int = 100) {
        if (Random.nextInt(100) < chance) say(Banter.line(moment, Random.nextInt(1000)))
    }
    // He speaks as a fight opens: a greeting, a warning about a boss, a word on a new zone.
    LaunchedEffect(game.seed, game.fightIndex) {
        if (game.turn != 1 || game.phase == Phase.GAME_OVER) return@LaunchedEffect
        val boss = game.enemy.id == ZoneConfig.of(game.zone).boss && !game.elite
        when {
            game.fightIndex == 0 -> say(Banter.greeting(ui.progress, game))
            boss -> say(Banter.boss(game.enemy.id))
            game.elite -> remark(Banter.Moment.ELITE)
            game.row == 0 && game.zone == 1 -> remark(Banter.Moment.ZONE2)
            game.row == 0 && game.zone == 2 -> remark(Banter.Moment.ZONE3)
        }
    }
    val dying = game.playerHp * 10 <= game.playerMaxHp * 3 && game.phase == Phase.DRAFTING
    LaunchedEffect(dying) { if (dying) remark(Banter.Moment.LOW_HP, 70) }
    LaunchedEffect(ui.stepNumber) {
        if (ui.stepNumber == 0 || step == null) return@LaunchedEffect
        val dealt = step.onEnemy && step.kind in listOf(StepKind.ATTACK, StepKind.HEAVY_STRIKE)
        when {
            step.kind == StepKind.PARRY -> remark(Banter.Moment.PARRY, 60)
            dealt && step.enemyHp <= 0 -> remark(Banter.Moment.KILL, 40)
            dealt && amountOf(step.text) >= 25 -> remark(Banter.Moment.BIG_HIT, 60)
        }
    }
    fun throwBone() {
        if (toss != null || !GameEngine.canThrow(game)) return
        // The engine is deterministic, so the result can be read before it is shown.
        val next = GameEngine.reduce(game, Action.ThrowBone).state
        val face = if (next.bitten) null else next.dice.last().face
        toss = Toss(face, GameEngine.bite(game), game.hunger, game.throws + game.bites)
        said = null
        viewModel.throwBone()
    }

    // Three hints across the opening turns of the very first run.
    var seenTip by rememberSaveable { mutableStateOf(0) }
    val tipKey = if (lesson == null && !ui.progress.tutorialSeen && ui.progress.runs == 0 && game.zone == 0 && game.row == 0 && drafting) game.turn else 0
    val tip = when (tipKey.takeIf { it != seenTip && said == null }) {
        1 -> tr("Flick or drag each die into a slot. ATTACK hurts, GUARD blocks. Then END TURN.")
        2 -> tr("Two dice in one slot make combos: a PAIR (3+3) or a RUN (3+4).")
        3 -> tr("The enemy shows its next hit. GUARD exactly that number to PARRY it back.")
        else -> null
    }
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
                audio?.play(Sfx.CLICK)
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
                    if (ui.lesson != null) tr("TUTORIAL · %s/%s", ui.lesson!! + 1, Tutorial.lessons.size)
                    else tr("ZONE %s · STEP %s/%s", game.zone + 1, game.row + 1, MapConfig.rows.size),
                    fontWeight = FontWeight.Black, color = Palette.parchment,
                )
                if (lesson != null) {
                    Text(
                        tr("SKIP"), fontSize = 11.sp, fontWeight = FontWeight.Black, color = Palette.night,
                        modifier = Modifier.background(Palette.parchment, PixelShape())
                            .clickable(onClickLabel = "Skip the tutorial", onClick = toMenu)
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                    )
                } else Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(tr("GOLD: %s", game.gold), fontSize = 13.sp, fontWeight = FontWeight.Black, color = Palette.gold)
                    Text(
                        tr("MAP"), fontSize = 11.sp, fontWeight = FontWeight.Black, color = Palette.night,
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
                EnemyZone(
                    game, step, ui.stepNumber, preview, Modifier.matchParentSize(), showNext = lesson == null,
                ) { enemyAt = it }
                said?.let { line ->
                    SpeechBubble(line, Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(6.dp)) { said = null }
                }
                if (lesson != null && !ui.tutorialOver) {
                    LessonCard(lesson, ui.nudged, Modifier.align(Alignment.BottomCenter).padding(6.dp))
                }
                if (tip != null) TipCard(tip, Modifier.align(Alignment.BottomCenter).padding(6.dp)) { seenTip = tipKey }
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
                        modifier = Modifier.fillMaxHeight().aspectRatio(1f)
                            .onGloballyPositioned { heroAt = it.boundsInRoot().center }
                            .graphicsLayer {
                                translationX = lunge.value * 60f - heroHurt.value * 28f
                                translationY = -lunge.value * 40f
                            },
                        tint = if (heroHurt.value > 0.55f) Color.White else null,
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
                                    preview.parry -> tr("PARRY ready")
                                    preview.dodgeChance > 0 ->
                                        tr("%s%% dodge, else take %s", preview.dodgeChance, preview.damageTaken)
                                    preview.damageTaken > 0 -> tr("You take %s", preview.damageTaken)
                                    else -> tr("You take no damage")
                                },
                            )
                            if (preview.damageDealt > 0) {
                                add(if (preview.damageDealt >= game.enemy.hp) tr("KILLS") else tr("deal %s", preview.damageDealt))
                            }
                            if (preview.healed > 0) add(tr("+%s HP", preview.healed))
                            if (preview.gold > 0) add(tr("+%s gold", preview.gold))
                            if (preview.burn > game.enemy.burn) add(tr("burn %s", preview.burn))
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
                            firing = step != null && ui.stepNumber > 0 && slotOf(step.kind) == slot,
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                        )
                    }
                }
            }

            DiceTray(
                game = game,
                bounce = bounce,
                onBounceDone = { bounce = null },
                onReroll = { haptics.thud(); audio?.play(Sfx.ROLL); viewModel.reroll() },
                onEndTurn = { audio?.play(Sfx.CLICK); viewModel.endTurn() },
                selected = picked,
                onFlip = { haptics.thud(); audio?.play(Sfx.FLIP); viewModel.flip() },
                die = { die, size -> dieView(die, size.value.toInt()) },
                modifier = Modifier.weight(0.32f).fillMaxWidth(),
                bone = { if (lesson == null) BoneStrip(game, ::throwBone) },
            )
        }

        particles.Layer(origin)
        if (flash.value > 0f) Box(Modifier.fillMaxSize().background(flashColor.copy(alpha = flash.value)))
        val hp = step?.playerHp ?: game.playerHp
        if (game.phase != Phase.GAME_OVER && hp * 10 <= game.playerMaxHp * 3) DangerEdges()

        if (step != null && step.text.isNotEmpty()) {
            HitText(
                step.text, ui.stepNumber, colorOf(step), amountOf(step.text),
                if (step.onEnemy) 0.22f else 0.46f,
            )
        }

        // Name the boss, or the zone as it opens.
        val boss = game.enemy.id == ZoneConfig.of(game.zone).boss && !game.elite
        if (lesson == null && drafting && game.turn == 1 && (boss || game.row == 0)) {
            LaunchedEffect(game.fightIndex) { if (boss) audio?.play(Sfx.BOSS) }
            Banner(
                if (boss) tr("BOSS") else tr("ZONE %s", game.zone + 1),
                if (boss) tr(game.enemy.name) + "\n" + tr(EnemyConfig.all.getValue(game.enemy.id).rule)
                else tr(ZoneConfig.of(game.zone).title),
                if (boss) Palette.blood else Palette.gold,
                game.fightIndex,
            )
        }

        drag.dieId?.let { id ->
            game.dice.find { it.id == id }?.let { die ->
                // The copy sits above the finger so the thumb does not hide it.
                val at = drag.position - origin - Offset(ghost / 2, ghost)
                DieFace(die, 64.dp, Modifier.offset { IntOffset(at.x.roundToInt(), at.y.roundToInt()) })
            }
        }

        when (game.phase) {
            Phase.REWARD -> RewardOverlay(game) { audio?.play(Sfx.COMBO); viewModel.pickReward(it) }
            Phase.FORGE -> ForgeOverlay(game) { audio?.play(Sfx.PARRY); viewModel.pickReward(it) }
            Phase.SHOP -> ShopScreen(
                game,
                onBuy = { audio?.play(Sfx.COIN); viewModel.buy(it) },
                onReroll = { audio?.play(Sfx.ROLL); viewModel.rerollShop() },
                onLeave = { audio?.play(Sfx.CLICK); viewModel.leaveShop() },
            )
            Phase.ANVIL -> AnvilScreen(
                game,
                onStrike = { die, side -> audio?.play(Sfx.PARRY); haptics.thud(); viewModel.strike(die, side) },
                onBack = { audio?.play(Sfx.CLICK); viewModel.leaveAnvil() },
            )
            Phase.EVENT -> EventOverlay(
                game,
                rescued = ui.progress.rescued,
                onChoose = { audio?.play(Sfx.STUN); viewModel.chooseEvent(it) },
                onLeave = { audio?.play(Sfx.CLICK); viewModel.leaveEvent() },
            )
            Phase.PATH -> MapOverlay(game, viewModel::pickPath, viewModel::newRun, ui.progress, toMenu, onClose = null)
            Phase.GAME_OVER -> RunEndScreen(
                game, ui.progress, ui.fresh,
                onPlay = { hero, level -> viewModel.newRun("", hero, level) },
                onOptions = { viewModel.show(Screen.NEW_RUN) },
                onMenu = toMenu,
                onKeepGoing = viewModel::keepGoing,
            )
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
        if (ui.tutorialOver) TutorialDone(onPlay = { viewModel.show(Screen.NEW_RUN) }, onMenu = toMenu)
        toss?.let {
            TossOverlay(it, settings.fast) { result ->
                toss = null
                haptics.thud()
                when {
                    result.face == null -> remark(Banter.Moment.BITTEN)
                    result.hunger >= 3 -> remark(Banter.Moment.GREEDY)
                    else -> remark(Banter.Moment.PAID, 50)
                }
            }
        }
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

private fun amountOf(text: String): Int =
    Regex("\\d+").findAll(text).lastOrNull()?.value?.toIntOrNull() ?: 0

private fun soundOf(step: ResolveStep, amount: Int): Sfx = when (step.kind) {
    StepKind.ATTACK -> if (amount >= 15) Sfx.HEAVY else Sfx.HIT
    StepKind.HEAVY_STRIKE -> Sfx.HEAVY
    StepKind.PARRY -> Sfx.PARRY
    StepKind.ENEMY_HIT, StepKind.THORNS -> Sfx.HURT
    StepKind.GUARD -> Sfx.BLOCK
    StepKind.DODGE -> Sfx.DODGE
    StepKind.EVADE -> Sfx.REJECT
    StepKind.CHARGE, StepKind.WIND_UP -> Sfx.CHARGE
    StepKind.STUNNED, StepKind.INTERRUPT -> Sfx.STUN
    StepKind.HEAL -> if (isGold(step.text)) Sfx.COIN else Sfx.HEAL
    StepKind.OVERKILL -> Sfx.COIN
}

private fun colorOf(step: ResolveStep) = when (step.kind) {
    StepKind.GUARD -> Palette.shield
    StepKind.HEAL -> if (isGold(step.text)) Palette.gold else Color(0xFF6FCF7C)
    StepKind.CHARGE, StepKind.STUNNED -> Palette.charge
    StepKind.EVADE, StepKind.DODGE, StepKind.PARRY, StepKind.INTERRUPT, StepKind.OVERKILL -> Palette.gold
    else -> Color(0xFFFF5A4A)
}

/** The slot a step came from, so it can light up. */
private fun slotOf(kind: StepKind): SlotType? = when (kind) {
    StepKind.ATTACK -> SlotType.ATTACK
    StepKind.GUARD -> SlotType.GUARD
    StepKind.DODGE, StepKind.EVADE -> SlotType.EVADE
    StepKind.CHARGE -> SlotType.CHARGE
    StepKind.PARRY -> SlotType.GUARD
    else -> null
}

/** Gold steps sound and look different from healing, in either language. */
private fun isGold(text: String) = "GOLD" in text || "ZŁOT" in text
