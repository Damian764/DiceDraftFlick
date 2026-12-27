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
