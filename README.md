# Dice-Draft Flick

Android prototype: Kotlin, Jetpack Compose, Material 3. minSdk 26, targetSdk 35.

## Run it
1. Open this folder in Android Studio and let Gradle sync (needs JDK 17+ and Android SDK 35).
2. Run the `app` configuration on a phone or emulator.

Command line: `./gradlew testDebugUnitTest assembleDebug`
APK: `app/build/outputs/apk/debug/app-debug.apk`

**Status:** the game engine was compiled and its 15 tests pass. The Android and
Compose code has not been compiled or run, because no Android SDK was available.

## Layout
    model/     state, actions, events
    config/    all balance tables (Rules, DiceConfig, RelicConfig, EnemyConfig)
    engine/    deterministic reducer, combat maths, seeded RNG, save codec
    data/      atomic save file in filesDir
    feedback/  haptics and ToneGenerator sound hooks
    ui/        Compose screens, drag/flick, code-drawn art

## Rules where the brief left room
- Attack, Guard and Charge hold 2 dice; Evade holds 2.
- Parry: the Guard dice add up exactly to the incoming hit (after Frost).
  Double Down does not change the parry sum.
- One reroll per turn; Quick Hand adds one extra per combat. Reroll affects tray dice only.
- "Lanes" have no rule in the brief, so they are not shown. A dodge avoids the whole attack.
- Full Charge: next turn the enemy is stunned and takes a 10 damage Heavy Strike.
- The mini-boss grants a fifth die. You heal 6 between fights.
- The run is 2 floors of 3 waves. Gold is a score; there is no shop.

## Difficulty (0.3)
Evade is a chance: (Evade dice total - attack speed) x 10%, at most 90%.
The Charge meter holds 20, you heal 6 between fights.
All values are in `config/Balance.kt`.
