# Dice-Draft Flick

Android prototype: Kotlin, Jetpack Compose, Material 3. minSdk 26, targetSdk 35.

## Run it
1. Open this folder in Android Studio and let Gradle sync (needs JDK 17+ and Android SDK 35).
2. Run the `app` configuration on a phone or emulator.

Command line: `./gradlew testDebugUnitTest assembleDebug`
APK: `app/build/outputs/apk/debug/app-debug.apk`

**Status:** GitHub Actions runs the 95 engine tests, builds the debug APK and publishes
it under Releases on each push to `main`. It also renders screenshots of the screen
(`ScreenshotTest.kt`); pushes to other branches publish them to the `ui-screens` branch.

## Layout
    model/     state, actions, events
    config/    all balance tables (Rules, DiceConfig, RelicConfig, EnemyConfig)
    engine/    deterministic reducer, combat maths, seeded RNG, save codec
    data/      atomic save file in filesDir
    feedback/  sound effects, music and haptics
    ui/        Compose screens, drag/flick, pixel art
    tools/     sprites.py redraws the sprites (needs Pillow); sounds.py synthesises the audio

## Rules where the brief left room
- Attack, Guard and Charge hold 2 dice; Evade holds 2.
- Parry: the Guard dice, plus the Stone die bonus, add up exactly to the incoming hit (after Frost).
  Double Down does not change the parry sum.
- One reroll per turn; Quick Hand adds one extra per combat. Reroll affects tray dice only.
- "Lanes" have no rule in the brief, so they are not shown. A dodge avoids the whole attack.
- Full Charge: next turn the enemy is stunned and takes a 10 damage Heavy Strike.
- The mini-boss grants a fifth die. You heal 6 between fights.
- The run is 2 floors of 3 waves. Gold is a score; there is no shop.

## Turn rules (0.4)
- Enemies play a fixed move cycle, and the next move is shown.
- Wind-up moves deal no damage. Deal the shown amount that turn to cancel the big hit after it.
- Some hits are unblockable (no Shield or Parry), others cannot be dodged.
- Combos (two dice in a slot). Attack: pair pierces Shield, run +4. Guard: pair heals 3,
  run gives +1 Flip. Evade: pair +20%. Charge: pair +4, run +2.
- Flip turns a tray die to its opposite face, 3 times per fight.

## The run (0.7)
- A branching map per zone, generated from a seed: ten steps ending in a boss.
- Nodes: fight, Elite (see below), loot, rest, forge (free upgrade),
  train (+1 Flip) and shop.
- **MAP** (top bar) shows the whole map and the seed, and starts a new or seeded run.
  The same seed gives the same map and the same opening roll on each turn of each node.
- Cutpurse steals your best die, Grave Ooze heals unless interrupted, Gargoyle ignores
  Attack dice of 1-3.

## Heroes, relics, levels (0.9)
- Knight (balanced), Rogue (+2 Flips, +25% dodge, dodges strike back, one Guard slot), Berserker (Attack grows
  as HP drops, one Evade slot).
- 27 relics; **?** in the top bar lists the ones you own.
- Winning unlocks the next of 8 difficulty levels.

## Zones, shop, upgrades (0.11)
- Three zones of ten steps, each ending in a boss: The Dungeon, Frozen Crypt, Ember Depths.
- Dice: Heavy, Swingy, Frost, Ember, Vampire, Stone, Gale, Spark, Gilded, Prism.
- Relics are Common (35g), Rare (55g) or Epic (85g). Dice and relics can each be upgraded once,
  at a Forge or as a fight reward.
- Shop: 5 slots, a bought slot stays empty. Reroll 10g, +10g each time, up to 40g.
- Elites: +18% HP, +10% damage; more gold, +5 max HP and a rare or epic relic.

## Menu (0.10)
- The app opens on a menu: Continue, New run, Codex, Unlocks, History, Settings.
- Unlocks: Rogue (beat the first zone boss), Berserker (15 kills) and six relics. Levels open by winning.
- Android back, or the three-bar button in a fight, returns to the menu; the run is saved.
- Settings: sound effects, music, vibration, screen shake, fast animations, unlock everything, reset progress.

## Juice, events, score (0.12)
- Original synthesised chiptune: effects whose pitch climbs along a turn, music for the menu, each zone and bosses.
- Hitstop, shake scaled to the hit, sparks, death bursts, boss and zone banners, low-HP warning.
- "?" map nodes: eight events with a choice, some of them a gamble.
- Overkill pays gold. Every run gets a score, with a record to beat.
- Daily run: one map and hero per calendar day.
- Run-end screen with one-tap replay; three tips on the very first run.

## Builds, bosses, endless (0.13)
- Anvil: reforge a die face or stamp it (Ember, Coin, Ward, Mend, Spark, Echo). Offered after fights and at forges.
- Seven relics built around pairs, stamps and flips.
- Boss rules: the Golem's roots lock a slot you filled, the Warden takes your best die every second turn,
  the Drake scorches slots holding two dice.
- Levels 4-8, each adding a rule. After clearing the dungeon you can keep going for score.

## Knucklebones (0.14)
- A talking cursed die. Throw it (tap or flick up) for an extra die this turn; a skull bites and takes
  this turn's bones back. Each paid throw adds a skull and raises the numbers, until a bite or the next fight.
- He comments on the run and remembers how the last one ended. Can be muted in Settings.
- A Charge stun can no longer follow straight after another.

## Balance by simulation (0.15)

`tools/sim/run.sh <games> out.tsv` compiles the real engine with a bot and plays whole runs;
`python3 tools/sim/report.py out.tsv` shows win rates and what each pick is worth. Choices are
randomised, so "took it" against "was offered it and passed" works as an A/B test. The bot is
a fair player, not a great one: relics that need long-term planning (Embers) read lower than
they play.

0.15 changes from it: Rogue buffed; Frost cuts half its value; Vampire has lower faces; Double
Down is a flat bonus; weaker relics, dice and stamps raised; Reforge makes an 8; the bone die
bites for 2 per skull; bosses have a little more HP.

## Tutorial (0.16)

HOW TO PLAY in the menu is a guided fight of eight turns, one idea each (`engine/Tutorial.kt`).
It runs on the real rules and never touches the saved run or unlocks.

## Polish (0.17)

The game is in English and Polish. It follows the phone's language, and Settings can force
either one. All Polish wording is in `engine/Polish.kt`, keyed by the English line, so it can be
corrected in one place; `PolishTest` fails when a line has no translation. The pixel font had no
Polish letters apart from ó, so `tools/polish_font.py` draws them on its own pixel grid.

## The loop (0.18)

The story, the loop counter and a map drawn as rooms. What comes next is in `ROADMAP.md`.

## Fog of war (0.19)

The map is lit two floors ahead, plus the boss (`engine/Fog.kt`). Two relics light more: the Lantern
and the Treasure Map. They are never fight rewards; each shop sells one on an extra shelf, so they
do not dilute combat relics (simulated win rates are unchanged).

## The camp (0.20)
A one-screen camp, opened from the main menu. Meeting the Wandering Smith, the Gambler or the
Dice Collector in an event and taking any offer brings them there (walking past does not).
Each sells new items for Echoes, earned per run: 1 per fight won, 5 per zone, 10 for winning.

| Who | Item | Echoes |
|---|---|---|
| Smith | Tempered Steel, Anvil Ward (relics) | 20, 15 |
| Gambler | Lucky Coin, Rabbit's Foot (relics) | 15, 20 |
| Collector | Blade die, Heart die | 25, 25 |

Bought items join the pool for later runs. The daily run has everything, so it is equal for all.

## Starting dice (0.21)
A run starts with two special dice and two plain ones. The Dice Collector sells each hero a
second pair for 30 Echoes; swap between them at the camp. The daily run uses the first pair.

| Hero | First | Second | HP |
|---|---|---|---|
| Knight | Stone, Heavy | Prism, Spark | 33 |
| Rogue | Swingy, Gale | Prism, Gilded | 40 |
| Berserker | Vampire, Ember | Heavy, Frost | 39 |

Hero HP went down from 35, 42 and 44 (the Rogue regained 2 in 0.22, all three gained 3 in 0.23, and lost some again in 0.24 when legendaries arrived) to make up for the stronger dice.

## Content pack (0.22)
- Enemies: the Mimic (bites steal gold), the Soul Eater (heals for each 6+ you place) and the
  Lava Maw (heals if your Guard is empty).
- Events: Wishing Well, Chained Stranger, Humming Orb.
- Relics: Lone Wolf, Smoke Cloak, Kindling, Tower Shield.

## Second content pack (0.23)
- Twelve relics: Small Fry, Even Keel, Odd Sock, War Horn, Piggy Bank, Thorn Mail, Bandages,
  Battery, Executioner, Lucky Seven, Trinity, Red Fang.
- Dice: Bramble (damage from Guard), Cinder (Burn from Charge), Wild (can roll 8).
- Enemies: Blood Bat, Rime Knight, Salamander.
- Events: Burnt Library, Rusted Armoury, Pale Mushrooms, Forgotten Shrine.
- Rooms with someone the camp needs now turn up twice as often as other events.

## Legendaries (0.24)
Eight deliberately overpowered relics: Dragon Heart, Aegis of Dawn, Phoenix Crown, Midas Touch,
Loop Hourglass, Thunderstone, Phantom Veil, Storm Crown. A run holds at most one.

| Where | Chance |
|---|---|
| Normal fight reward | 2% |
| Elite reward | 8% |
| Boss reward | 25% |
| Shop / each reroll | 5% / 2% |
| Sealed Vault event (costs 10 max HP) | 25% |

Also new: Glass Cannon, Turtle Shell, First Strike, Last Wall, Spark Plug, Headsman, Haggler,
Meditation. Endless damage now climbs faster, so no build lasts forever.

## Difficulty
Evade chance is (Evade dice total - attack speed) x 10%, at most 90%.
The Charge meter holds 20 and you heal 6 between fights.
All values are in `config/Balance.kt`.

Font: Jersey 10, SIL Open Font License (`tools/Jersey10-LICENSE.txt`).
