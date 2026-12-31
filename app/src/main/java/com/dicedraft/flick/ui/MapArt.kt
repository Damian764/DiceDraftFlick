package com.dicedraft.flick.ui

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import com.dicedraft.flick.model.NodeKind

/** What stands in a room that has no enemy in it, or null for a fight. */
internal fun roomSprite(kind: NodeKind): List<String>? = when (kind) {
    NodeKind.REST -> CAMPFIRE
    NodeKind.TRAIN -> DUMMY
    NodeKind.SHOP -> STALL
    NodeKind.TREASURE -> CHEST
    NodeKind.FORGE -> ANVIL
    NodeKind.EVENT -> MYSTERY
    NodeKind.FIGHT, NodeKind.ELITE, NodeKind.BOSS -> null
}

private val CAMPFIRE = listOf(
    "................",
    ".......!........",
    "......!!........",
    "......!!!..!....",
    ".....!!#!!.!....",
    "....!!##!!!!....",
    "....!###!!#!....",
    "...!!#**#!##!...",
    "...!##**####!...",
    "...!##***##!!...",
    "....!##**##!....",
    ".....!####!.....",
    "..KK..!!!!..KK..",
    "...XXKKKKKKXX...",
    ".KKXXwwwwwwXXKK.",
    "..ww........ww..",
)
private val DUMMY = listOf(
    "......aaaa......",
    ".....a5555a.....",
    ".....a5a5aa.....",
    ".....a5555a.....",
    "......a55a......",
    ".KKKKKKKKKKKKKK.",
    ".wwwwXXXXXXwwww.",
    ".....X9999X.....",
    ".....X9++9X.....",
    ".....X9999X.....",
    ".....XXXXXX.....",
    ".......KK.......",
    ".......KK.......",
    ".......KK.......",
    ".....wwwwww.....",
    "...wwwwwwwwww...",
)
private val STALL = listOf(
    "................",
    "..999+++999+++..",
    ".9999+++999++++.",
    "9999++++999+++++",
    "999+++999+++999+",
    ".w............w.",
    ".w............w.",
    ".w...##.......w.",
    ".w..#77#..ss..w.",
    ".w..7777.s33s.w.",
    "KKKKKKKKKKKKKKKK",
    "XXXXXXXXXXXXXXXX",
    ".wKKKKKKKKKKKKw.",
    ".wKKKKKKKKKKKKw.",
    ".wKKKKKKKKKKKKw.",
    ".w............w.",
)
private val CHEST = listOf(
    "................",
    "................",
    ".......#........",
    "...#.......#....",
    "...aaaaaaaaaa...",
    "..aXXXXXXXXXXa..",
    ".aXKKKKKKKKKKXa.",
    ".aXKKKKKKKKKKXa.",
    ".a777777777777a.",
    ".aKKKKK##KKKKKa.",
    ".aXKKKK#aKKKKXa.",
    ".aXKKKK##KKKKXa.",
    ".aXKKKKKKKKKKXa.",
    ".a777777777777a.",
    ".aaaaaaaaaaaaaa.",
    "................",
)
private val ANVIL = listOf(
    "................",
    "..........PPP...",
    "..........PPP...",
    ".........KPPP...",
    "........K.......",
    "...#...K........",
    "......K.........",
    ".3333333333333..",
    "PPPPPPPPPPPPPPPP",
    ".BBPPPPPPPPPPP..",
    "....BPPPPPPB....",
    ".....BPPPPB.....",
    ".....BPPPPB.....",
    "....BPPPPPPB....",
    "...PPPPPPPPPP...",
    "...kkkkkkkkkk...",
)
private val MYSTERY = listOf(
    "................",
    ".....000000.....",
    "....00000000....",
    "...000....000...",
    "...00......00...",
    "..........000...",
    ".........000....",
    "........000.....",
    ".......000......",
    ".......00.......",
    ".......00.......",
    "................",
    "................",
    ".......00.......",
    ".......00.......",
    "................",
)

/** Flagstones under the map: grey and mossy, then iced over, then cracked and glowing. */
@Composable
internal fun MapFloor(zone: Int, modifier: Modifier) {
    val (slab, gap, speck) = when (zone) {
        1 -> Triple(Color(0xFF1B2A38), Color(0xFF121C28), Color(0x55B0E2F0))
        2 -> Triple(Color(0xFF2C1B1A), Color(0xFF1C100F), Color(0x77FF7A2E))
        else -> Triple(Color(0xFF1F2230), Color(0xFF161822), Color(0x55608E3A))
    }
    Canvas(modifier) {
        val u = (size.width / 96f).toInt().coerceAtLeast(1).toFloat()
        val cols = (size.width / u).toInt()
        val rows = (size.height / u).toInt()
        fun px(color: Color, x: Int, y: Int, w: Int, h: Int) {
            if (x >= cols || y >= rows) return
            val left = x.coerceAtLeast(0)
            drawRect(color, Offset(left * u, y * u), Size((minOf(x + w, cols) - left) * u, minOf(h, rows - y) * u))
        }
        px(gap, 0, 0, cols, rows)
        var row = 0
        while (row * 12 < rows) {
            var x = -(row % 2) * 8
            var column = 0
            while (x < cols) {
                val y = row * 12
                px(slab, x, y, 15, 11)
                // A fixed scatter, so the floor never shimmers between frames.
                when ((row * 5 + column * 3) % 7) {
                    1 -> { px(speck, x + 2, y + 8, 3, 1); px(speck, x + 3, y + 7, 1, 1) }
                    4 -> { px(speck, x + 9, y + 2, 1, 3); px(speck, x + 10, y + 4, 2, 1) }
                    6 -> px(speck, x + 7, y + 5, 1, 1)
                }
                x += 16
                column++
            }
            row++
        }
    }
}
