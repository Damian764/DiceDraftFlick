package com.dicedraft.flick.engine

import com.dicedraft.flick.config.DiceConfig
import com.dicedraft.flick.config.Rules
import com.dicedraft.flick.model.Die
import com.dicedraft.flick.model.Side
import com.dicedraft.flick.model.Work

/** The six faces of a die, forged or not. */
object Faces {
    fun of(die: Die): List<Side> = die.sides ?: DiceConfig.faces.getValue(die.type).map { Side(it) }

    fun show(die: Die, side: Int): Die {
        val up = of(die)[side]
        return die.copy(side = side, face = up.value, stamp = up.stamp)
    }

    fun roll(die: Die, rng: Rng): Die = if (die.sides == null) {
        die.copy(face = rng.pick(DiceConfig.faces.getValue(die.type)), side = 0, stamp = null)
    } else {
        show(die, rng.nextInt(die.sides.size))
    }

    /** The opposite face: 7 minus the value, or the mirrored side of a forged die. */
    fun turned(die: Die): Die =
        if (die.sides == null) die.copy(face = 7 - die.face) else show(die, die.sides.lastIndex - die.side)

    fun worked(side: Side, work: Work): Side = if (work == Work.REFORGE) {
        val value = if (side.value < Rules.REFORGE_TO) Rules.REFORGE_TO else minOf(Rules.FACE_MAX, side.value + 1)
        side.copy(value = value)
    } else {
        side.copy(stamp = work)
    }

    /** Whether the work would change this face. */
    fun canWork(side: Side, work: Work) = worked(side, work) != side

    fun forge(die: Die, side: Int, work: Work): Die {
        val sides = of(die).mapIndexed { i, s -> if (i == side) worked(s, work) else s }
        return show(die.copy(sides = sides), side)
    }
}
