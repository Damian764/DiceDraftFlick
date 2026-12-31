package com.dicedraft.flick.ui

import com.dicedraft.flick.engine.Npc

internal fun npcSprite(npc: Npc): List<String> = when (npc) {
    Npc.SMITH -> SMITH
    Npc.GAMBLER -> GAMBLER
    Npc.COLLECTOR -> COLLECTOR
}

// A dwarf: helmet, big beard, apron and hammer.
private val SMITH = listOf(
    "................",
    ".....PPPPPP.....",
    "....P333333P....",
    "...PPPPPPPPPP...",
    "....66666666....",
    "....6a6666a6....",
    "...XX666666XX...",
    "..XXXXXXXXXXXX..",
    "..XXXXX66XXXXXPP",
    ".KKXXXXXXXXXXKPP",
    ".66KKXXXXXXKK6w.",
    ".66eeeKXXKeee6w.",
    "....eeeeeeee..w.",
    "....eeeeeeee..w.",
    "....ww....ww....",
    "...www....www...",
)

// Green coat, tall hat, a coin in hand.
private val GAMBLER = listOf(
    ".....aaaaaa.....",
    ".....aaaaaa.....",
    ".....a9999a.....",
    "...aaaaaaaaaa...",
    "....66666666....",
    "....6a6666a6....",
    "....66666666....",
    ".....6aaaa6.....",
    "...gg++77++gg...",
    "..gggg+77+gggg..",
    ".gg.ggg77ggg.gg.",
    ".66.gggggggg.##.",
    "....gggggggg.##.",
    "....ee....ee....",
    "....ee....ee....",
    "...aaa....aaa...",
)

// Hooded, in a long coat with dice sewn on it.
private val COLLECTOR = listOf(
    "................",
    "......AAAA......",
    "....AAAAAAAA....",
    "...AAOOOOOOAA...",
    "...AO666666OA...",
    "...AO6n66n6OA...",
    "...AO666666OA...",
    "...AAO6996OAA...",
    "..AAAAOOOOAAAA..",
    ".AAA++AAAA++AAA.",
    ".66A+aAAAAa+A66.",
    "...AAAAAAAAAA...",
    "...AA++AA++AA...",
    "..AAA+aAAa+AAA..",
    "..AAAAAAAAAAAA..",
    "...aaa....aaa...",
)
