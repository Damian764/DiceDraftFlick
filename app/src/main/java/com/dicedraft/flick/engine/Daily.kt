package com.dicedraft.flick.engine

import com.dicedraft.flick.model.HeroId

/** One shared run per calendar day: same map, same hero, every relic available. */
object Daily {
    /** [date] is yyyy-MM-dd. */
    fun seed(date: String): String = "DAY" + date.filter { it.isDigit() }

    fun hero(date: String): HeroId = Rng(Seeds.mix(seed(date), 3)).pick(HeroId.entries)
}
