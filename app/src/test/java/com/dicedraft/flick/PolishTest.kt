package com.dicedraft.flick

import com.dicedraft.flick.config.*
import com.dicedraft.flick.engine.*
import com.dicedraft.flick.model.*
import java.io.File
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test

/** Every line the game can show has a Polish version, with the same blanks to fill in. */
class PolishTest {
    @After fun english() { Lang.polish = false }

    private fun missing(lines: Iterable<String>) = lines.filter { it.isNotEmpty() && it !in Polish.text }.distinct()

    @Test fun everyLineInTheCodeIsTranslated() {
        val sources = listOf("src/main/java", "app/src/main/java").map(::File).first { it.isDirectory }
        val literal = "\"(?:[^\"\\\\]|\\\\.)*\""
        val call = Regex("\\btr\\(\\s*($literal(?:\\s*\\+\\s*$literal)*)")
        val lines = sources.walk().filter { it.extension == "kt" && it.name != "Polish.kt" }.flatMap { file ->
            call.findAll(file.readText()).map { match ->
                Regex(literal).findAll(match.groupValues[1])
                    .joinToString("") { it.value.drop(1).dropLast(1) }
                    .replace("\\n", "\n").replace("\\\"", "\"").replace("\\$", "$")
            }
        }.toList()
        check(lines.size > 200) { "only found ${lines.size}" }
        assertEquals(emptyList<String>(), missing(lines))
    }

    @Test fun everyNameInTheTablesIsTranslated() {
        val enemies = EnemyConfig.all.values
        val events = EventConfig.all.values
        val choices = events.flatMap { it.choices }
        val lines = buildList {
            addAll(DieType.entries.map { it.name })
            addAll(Tier.entries.map { it.name })
            addAll(Work.entries.map { it.name })
            addAll(SlotType.entries.map { it.title })
            addAll(RelicConfig.all.values.map { it.title })
            addAll(HeroConfig.all.values.flatMap { listOf(it.title, it.description) })
            addAll(enemies.flatMap { def -> listOf(def.name, def.trait, def.rule) + def.pattern.map { it.name } })
            addAll(ZoneConfig.all.map { it.title })
            addAll(events.flatMap { listOf(it.title, it.text) })
            addAll(choices.flatMap { listOf(it.label, it.detail) })
            addAll(Unlock.entries.map { it.requirement })
            addAll(Npc.entries.flatMap { listOf(it.title, it.line) })
            addAll(Tutorial.lessons.flatMap { listOf(it.title, it.text, it.nudge) })
        }
        assertEquals(emptyList<String>(), missing(lines))
    }

    @Test fun knucklebonesSpeaksPolish() {
        fun all() = Banter.Moment.entries.flatMap { moment -> (0 until 10).map { Banter.line(moment, it) } } +
            EnemyId.entries.mapNotNull { Banter.boss(it) }
        val english = all()
        Lang.polish = true
        assertEquals(emptyList<String>(), english.zip(all()).filter { it.first == it.second }.distinct())
    }

    @Test fun blanksMatch() {
        val blank = Regex("%[s%]")
        val wrong = Polish.text.filter { (english, polish) ->
            blank.findAll(english).map { it.value }.sorted().toList() != blank.findAll(polish).map { it.value }.sorted().toList()
        }
        assertEquals(emptyMap<String, String>(), wrong)
    }

    @Test fun theLanguageFollowsTheChoiceOrThePhone() {
        Lang.use("pl")
        assertEquals("ATAK", tr("ATTACK"))
        Lang.use("auto")
        assertEquals("ATTACK", tr("ATTACK"))
        val saved = ProgressCodec.decode(ProgressCodec.encode(Progress(settings = Settings(language = "pl"))))
        assertEquals("pl", saved.settings.language)
    }
}
