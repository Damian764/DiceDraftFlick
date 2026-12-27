package com.dicedraft.flick.engine

/** SplitMix64. The whole generator is one Long, so it is saved with the game. */
class Rng(var state: Long) {
    private fun next(): Long {
        state += -0x61c8864680b583ebL
        var z = state
        z = (z xor (z ushr 30)) * -0x40a7b892e31b1a47L
        z = (z xor (z ushr 27)) * -0x6b2fb644ecceee15L
        return z xor (z ushr 31)
    }

    fun nextInt(bound: Int): Int = ((next() ushr 1) % bound).toInt()

    fun <T> pick(list: List<T>): T = list[nextInt(list.size)]

    fun <T> shuffled(list: List<T>): List<T> {
        val out = list.toMutableList()
        for (i in out.lastIndex downTo 1) {
            val j = nextInt(i + 1)
            out[i] = out[j].also { out[j] = out[i] }
        }
        return out
    }
}

object Seeds {
    private const val ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
    const val MAX_LENGTH = 12

    fun random(source: Long): String {
        val rng = Rng(source)
        return String(CharArray(6) { rng.pick(ALPHABET.toList()) })
    }

    /** What a typed seed becomes: capitals and digits only. */
    fun clean(text: String): String = text.uppercase().filter { it.isLetterOrDigit() }.take(MAX_LENGTH)

    /** A separate, repeatable random stream for each place in the run. */
    fun mix(seed: String, vararg parts: Int): Long {
        var h = 1125899906842597L
        seed.forEach { h = h * 31 + it.code }
        parts.forEach { h = Rng(h * 31 + it).also { r -> r.nextInt(1000) }.state }
        return Rng(h).let { r -> h xor (r.nextInt(Int.MAX_VALUE).toLong() shl 20) }
    }
}
