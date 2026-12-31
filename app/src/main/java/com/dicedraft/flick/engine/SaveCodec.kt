package com.dicedraft.flick.engine

import com.dicedraft.flick.config.EventId
import com.dicedraft.flick.model.*
import java.io.StringReader
import java.io.StringWriter
import java.util.Properties

/** GameState <-> text. No Android types, so it is unit-testable on the JVM. */
object SaveCodec {
    private const val VERSION = "7"

    fun encode(s: GameState): String {
        val p = Properties()
        fun put(key: String, value: Any?) {
            if (value != null) p.setProperty(key, value.toString())
        }
        put("version", VERSION)
        put("rng", s.rngState); put("phase", s.phase); put("fight", s.fightIndex); put("turn", s.turn)
        put("gold", s.gold); put("hp", s.playerHp); put("maxHp", s.playerMaxHp); put("shield", s.playerShield)
        put("charge", s.charge); put("ready", s.heavyStrikeReady); put("stunned", s.enemyStunned)
        put("enemy", s.enemy.id); put("enemyName", s.enemy.name); put("enemyHp", s.enemy.hp)
        put("enemyMaxHp", s.enemy.maxHp); put("enemyShield", s.enemy.shield)
        put("intent", s.enemy.intent.name); put("intentDmg", s.enemy.intent.damage)
        put("intentShield", s.enemy.intent.shield); put("intentHex", s.enemy.intent.hex); put("intentSpeed", s.enemy.intent.speed)
        put("unblockable", s.enemy.intent.unblockable); put("undodgeable", s.enemy.intent.undodgeable)
        put("interrupt", s.enemy.intent.interrupt); put("pattern", s.enemy.patternStep); put("flips", s.flips)
        put("heal", s.enemy.intent.heal); put("elite", s.elite); put("flipBonus", s.flipBonus)
        put("zone", s.zone); put("kills", s.kills); put("damage", s.damageDealt); put("bestTurn", s.bestTurn)
        put("turns", s.turnsPlayed); put("daily", s.daily); put("event", s.event); put("eventResult", s.eventResult)
        put("anvil", s.anvil); put("anvilFrom", s.anvilFrom); put("endless", s.endless)
        put("hunger", s.hunger); put("bitten", s.bitten); put("throws", s.throws); put("bites", s.bites)
        put("upgradedRelics", s.upgradedRelics.joinToString(",")); put("shopRerolls", s.shopRerolls); put("lockedDice", s.lockedDice.joinToString(","))
        put("shop", s.shop.joinToString(",") { it?.name ?: "-" }); put("hero", s.hero); put("level", s.level); put("burn", s.enemy.burn); put("seed", s.seed); put("row", s.row); put("col", s.col)
        put("dice", s.dice.joinToString(";") {
            "${it.id},${it.type},${it.face},${it.bonus},${it.slot?.name ?: "-"},${it.hexed},${it.stolen},${it.upgraded}," +
                "${it.side},${it.stamp?.name ?: "-"}," +
                (it.sides?.joinToString("/") { s -> "${s.value}:${s.stamp?.name ?: "-"}" } ?: "-")
        })
        put("relics", s.relics.joinToString(",")); put("lockedRelics", s.lockedRelics.joinToString(","))
        put("turnRerolls", s.turnRerolls); put("combatRerolls", s.combatRerolls)
        put("locked", s.lockedSlot)
        put("rewards", s.rewards.joinToString(",") {
            when (it) {
                is Reward.NewDie -> "D:${it.type}"
                is Reward.NewRelic -> "R:${it.id}"
                is Reward.UpgradeDie -> "U:${it.dieId}:${it.type}"
                is Reward.UpgradeRelic -> "V:${it.id}"
                is Reward.Anvil -> "A:${it.work}"
            }
        })
        put("after", s.afterResolve); put("victory", s.victory)
        return StringWriter().also { p.store(it, null) }.toString()
    }

    /** Returns null for a damaged or outdated save. */
    fun decode(text: String): GameState? = runCatching {
        val p = Properties().apply { load(StringReader(text)) }
        fun str(k: String) = requireNotNull(p.getProperty(k)) { k }
        fun int(k: String) = str(k).toInt()
        fun list(k: String, sep: Char) = str(k).split(sep).filter { it.isNotEmpty() }
        require(str("version") == VERSION)
        GameState(
            rngState = str("rng").toLong(),
            phase = Phase.valueOf(str("phase")),
            fightIndex = int("fight"),
            turn = int("turn"),
            gold = int("gold"),
            playerHp = int("hp"),
            playerMaxHp = int("maxHp"),
            playerShield = int("shield"),
            charge = int("charge"),
            heavyStrikeReady = str("ready").toBoolean(),
            enemyStunned = str("stunned").toBoolean(),
            enemy = EnemyState(
                EnemyId.valueOf(str("enemy")), str("enemyName"), int("enemyHp"), int("enemyMaxHp"),
                int("enemyShield"),
                Intent(
                    str("intent"), int("intentDmg"), int("intentShield"), Hex.valueOf(str("intentHex")), int("intentSpeed"),
                    str("unblockable").toBoolean(), str("undodgeable").toBoolean(), int("interrupt"), int("heal"),
                ),
                int("pattern"), int("burn"),
            ),
            dice = list("dice", ';').map { row ->
                val f = row.split(',')
                fun work(name: String) = if (name == "-") null else Work.valueOf(name)
                // The last three fields arrived with die forging in 0.13.
                val sides = f.getOrNull(10)?.takeIf { it != "-" }?.split('/')?.map {
                    val (value, stamp) = it.split(':')
                    Side(value.toInt(), work(stamp))
                }
                Die(
                    f[0].toInt(), DieType.valueOf(f[1]), f[2].toInt(), f[3].toInt(),
                    if (f[4] == "-") null else SlotType.valueOf(f[4]), f[5].toBoolean(), f[6].toBoolean(), f[7].toBoolean(),
                    sides, f.getOrNull(8)?.toInt() ?: 0, f.getOrNull(9)?.let(::work),
                )
            },
            relics = list("relics", ',').map { RelicId.valueOf(it) }.toSet(),
            turnRerolls = int("turnRerolls"),
            lockedRelics = list("lockedRelics", ',').map { RelicId.valueOf(it) }.toSet(),
            lockedDice = list("lockedDice", ',').map { DieType.valueOf(it) }.toSet(),
            upgradedRelics = list("upgradedRelics", ',').map { RelicId.valueOf(it) }.toSet(),
            shop = list("shop", ',').map { if (it == "-") null else RelicId.valueOf(it) },
            shopRerolls = int("shopRerolls"),
            zone = int("zone"),
            // Added in 0.12; older saves start these at zero.
            kills = p.getProperty("kills")?.toInt() ?: 0,
            damageDealt = p.getProperty("damage")?.toInt() ?: 0,
            bestTurn = p.getProperty("bestTurn")?.toInt() ?: 0,
            turnsPlayed = p.getProperty("turns")?.toInt() ?: 0,
            daily = p.getProperty("daily").orEmpty(),
            event = p.getProperty("event")?.let { EventId.valueOf(it) },
            eventResult = p.getProperty("eventResult"),
            anvil = p.getProperty("anvil")?.let { Work.valueOf(it) },
            anvilFrom = p.getProperty("anvilFrom")?.let { Phase.valueOf(it) } ?: Phase.REWARD,
            endless = p.getProperty("endless").toBoolean(),
            hunger = p.getProperty("hunger")?.toInt() ?: 1,
            bitten = p.getProperty("bitten").toBoolean(),
            throws = p.getProperty("throws")?.toInt() ?: 0,
            bites = p.getProperty("bites")?.toInt() ?: 0,
            combatRerolls = int("combatRerolls"),
            flips = int("flips"),
            elite = str("elite").toBoolean(),
            flipBonus = int("flipBonus"),
            seed = str("seed"),
            hero = HeroId.valueOf(str("hero")),
            level = int("level"),
            row = int("row"),
            col = int("col"),
            lockedSlot = p.getProperty("locked")?.let { SlotType.valueOf(it) },
            rewards = list("rewards", ',').map {
                val parts = it.split(':')
                when (parts[0]) {
                    "D" -> Reward.NewDie(DieType.valueOf(parts[1]))
                    "U" -> Reward.UpgradeDie(parts[1].toInt(), DieType.valueOf(parts[2]))
                    "V" -> Reward.UpgradeRelic(RelicId.valueOf(parts[1]))
                    "A" -> Reward.Anvil(Work.valueOf(parts[1]))
                    else -> Reward.NewRelic(RelicId.valueOf(parts[1]))
                }
            },
            afterResolve = p.getProperty("after")?.let { Phase.valueOf(it) },
            victory = str("victory").toBoolean(),
        )
    }.getOrNull()
}
