package com.dicedraft.flick.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.dicedraft.flick.config.RelicConfig
import com.dicedraft.flick.model.RelicId
import com.dicedraft.flick.model.Tier
import com.dicedraft.flick.ui.theme.Palette

/* 12 x 12 icons. w white, s steel, k dark, y gold, o orange, r red, b blue, g green, p purple, n brown. */
private val COLORS = mapOf(
    'w' to Color(0xFFF4F4F4), 's' to Color(0xFF9FB0C8), 'k' to Color(0xFF2A2433), 'y' to Color(0xFFF2C14E),
    'o' to Color(0xFFFF8A1F), 'r' to Color(0xFFD63A3A), 'b' to Color(0xFF4A9BE8), 'g' to Color(0xFF6FCF7C),
    'p' to Color(0xFFA066E0), 'n' to Color(0xFF9A6434),
)

private val ICONS: Map<RelicId, String> = mapOf(
    // A die with a heavy corner.
    RelicId.LOADED_EDGE to "............ .wwwwwwww... .wkkwwwwws.. .wkkwwwwws.. .wwwwwwwws.. .wwwkkwwws.. .wwwkkwwws.. .wwwwwyyyy.. .wwwwwyyyy.. ..ssssyyyy.. ......yyyy.. ............",
    RelicId.MOMENTUM to "............ ..bb....bb.. ...bb....bb. ....bb....bb .....bb....b ......bb.... .....bb....b ....bb....bb ...bb....bb. ..bb....bb.. ............ ............",
    RelicId.DOUBLE_DOWN to "wwwwww...... wkwwww...... wwwwww...... wwwkww...... wwwwww...... wwwwkwyyyyyy ......ykyyyy ......yyyyyy ......yyykyy ......yyyyyy ......yyyyky ......yyyyyy",
    RelicId.QUICK_HAND to "....ww...... ....ww.ww... .ww.ww.ww... .ww.ww.ww.ww .ww.ww.ww.ww .wwwwwwwwwww ..wwwwwwwwww w.wwwwwwwww. wwwwwwwwwww. .wwwwwwwww.. ..wwwwwwww.. ...bbbbbb...",
    RelicId.SPIKED_SHIELD to ".....ww..... ..w.ssss.w.. .wwssssssww. ..ssbbbbss.. .ssbbbbbbss. wssbbwwbbssw wssbbwwbbssw .ssbbbbbbss. ..ssbbbbss.. .ww.ssss.ww. ..w..ss..w.. ............",
    RelicId.HEAVY_METAL to "............ ..kkkkkkkk.. .kssssssssk. .kssssssssk. .kkkkkkkkkk. .....nn..... .....nn..... .....nn..... .....nn..... .....nn..... ....yyyy.... ............",
    RelicId.RIPOSTE to "w..........w ww........ww .ww......ww. ..ww....ww.. ...ww..ww... ....wwww.... ....wwww.... .y.ww..ww.y. ..yy....yy.. .nyy....yyn. nn........nn ............",
    RelicId.EMBERS to ".....r...... .....rr..... ....rrr..... ...rrorr..r. ..rroorrr.r. ..roooorrrr. .rrooyooorr. .rooyyyoorr. .rooywyoorr. ..rooyyoorr. ...rooooorr. ....rrrrrr..",
    RelicId.TRICKSTER to "............ .rr......gg. rrrr....gggg yrrr....gggy ..rrr..ggg.. ...rrppggg.. ....rppppg.. ....pppppp.. ...yyyyyyyy. ...ywwwwwwy. ....wkwwkw.. .....wwww...",
    RelicId.LEECH to "..........ww .........wsw ........wsw. .......wsw.. ......wsw... .n...wsw.... ..nnwsw..... ...nsw...... ..nnnn...rr. .nn..n..rrrr nn......rrrr .........rr.",
    RelicId.SHIELD_BASH to "............ .bbbbbbb.... .bwwwwwb..y. .bwbbbwb.y.. .bwbbbwby... .bwbbbwb.yyy .bwbbbwby... ..bwwwb..y.. ...bwb....y. ....b....... ............ ............",
    RelicId.ACROBAT to ".......ww... ......wwww.. .......ww... ..gg..ggg... ...gggggg... .....ggg.ggg .....ggg.... ....gggg.... ...gg..gg... ..gg....gg.. .nn......nn. ............",
    RelicId.CAPACITOR to "......yyyy.. .....yyyy... ....yyyy.... ...yyyy..... ..yyyyyyyy.. .....yyyy... ....yyyy.... ...yyy...... ..yy........ .y.......... ............ ............",
    RelicId.LUCKY_SIX to ".....gg..... ...gg..gg... ..gggggggg.. ..gggggggg.. .gg.gggg.gg. gggg.gg.gggg ggggg..ggggg .gg.gg.gg.g. ....ggg..... .....n...... ......n..... ......n.....",
    RelicId.SNAKE_EYES to "............ ....gggg.... ..gggggggg.. .gggggggggg. .ggyyggyygg. .ggykggkygg. .gggggggggg. ..gggggggg.. ...gkkkkg... ....grrg.... ....r..r.... ...r....r...",
    RelicId.VITALITY to "............ .rrr....rrr. rrwrr..rrrrr rwwrrrrrrrrr rwrrrrrrrrrr rrrrrrrrrrrr .rrrrrrrrrr. ..rrrrrrrr.. ...rrrrrr... ....rrrr.... .....rr..... ............",
    RelicId.GOLD_TOOTH to "............ ..yyy..yyy.. .ywwyyyyyyy. .ywyyyyyyyy. .yyyyyyyyyy. .yyyyyyyyyy. ..yyyyyyyy.. ..yyy..yyy.. ..yyy..yyy.. ..yy....yy.. ...y....y... ............",
    RelicId.OPENING_MOVE to "..n......... ..nrrrrrr... ..nrrrrrrrr. ..nrrrwwrrr. ..nrrrrrrr.. ..nrrrrr.... ..n......... ..n......... ..n......... ..n......... .nnn........ nnnnn.......",
    RelicId.BLOOD_PACT to ".....rr..... .....rr..... ....rrrr.... ....rrrr.... ...rrrrrr... ..rrwrrrrr.. .rrwrrrrrrr. .rrwrrrrrrr. .rrrwrrrrrr. ..rrrrrrrr.. ...rrrrrr... ............",
    RelicId.IRON_WILL to "............ ...ssssss... ..ssssssss.. .ssswwwwsss. .sskkkkkksss .ssksskkssks .sssssssssss .sssskksssss ..sssssssss. ...sk..ks... ...ss..ss... ............",
    RelicId.TWINS to "............ .ww......ww. .ww......ww. .sw......ws. .sw......ws. ..w......w.. ..s......s.. ...r....r... ............ ............ ............ ............",
    RelicId.GEMINI to "............ .wwww....... .wkww....... .wwww.yyyy.. .wwkw.ykyy.. .wwww.yyyy.. ......yyky.. ......yyyy.. ...pp....... ..pppp...... ...pp....... ............",
    RelicId.MAKERS_MARK to "............ ....kkkk.... ...knnnnk... ....knnk.... ....knnk.... ..kkkkkkkk.. ..kyyyyyyk.. ..kkkkkkkk.. ............ ...yyyyyy... ....yyyy.... ............",
    RelicId.SOUL_ANVIL to "............ .....o...... ...o.....o.. ............ .ssssssssss. ..sssssssss. ....ssss.... ....ssss.... ...ssssss... ..kkkkkkkk.. ............ ............",
    RelicId.SECOND_NATURE to "............ ...gggggg... ..g......g.. .g....w...g. .g...www..g. .....wwww... ....w.w..... .g....w...g. .g........g. ..g......g.. ...gggggg... ............",
    RelicId.FULL_HOUSE to ".....rr..... ....rrrr.... ...rrrrrr... ..rrrrrrrr.. .rrrrrrrrrr. ..wwwwwwww.. ..wyywwyyw.. ..wyywwyyw.. ..wwwwwwww.. ..wwwnnwww.. ..wwwnnwww.. ............",
    RelicId.TEMPERED_STEEL to ".........ww. ........wws. .......wws.. ......wws... .....wws.... ....wws..... ..y.ws...... ..yys....... ...yy....... ..nnyy...... .nn......... .n..........",
    RelicId.ANVIL_WARD to "............ .kkkkkkkkkk. .kbbbbbbbbk. .kbwwwwwbbk. .kbbwwwbbbk. .kbbbwbbbbk. .kbbwwwbbbk. ..kbbbbbbk.. ...kbbbbk... ....kbbk.... .....kk..... ............",
    RelicId.LUCKY_COIN to "............ ....yyyy.... ..yyyyyyyy.. .yyygyygyyy. .yygggggggy. .yyggggggyy. .yyyggggyyy. .yyyyggyyyy. .yyyyygyyyy. ..yyyyyyyy.. ....yyyy.... ............",
    RelicId.RABBIT_FOOT to ".....yy..... .....yy..... ....kkkk.... ....wwww.... ....wwww.... ...wwwwww... ...wwwwww... ...wwwwww... ...wpwwpw... ...wwwwww... ....w..w.... ............",
    RelicId.LANTERN to "....kkkk.... ...k....k... ...kkkkkk... ..kkkkkkkk.. ..kyyyyyyk.. ..kyyooyyk.. ..kyorroyk.. ..kyorroyk.. ..kyyooyyk.. ..kkkkkkkk.. ...kkkkkk... ............",
    RelicId.TREASURE_MAP to "............ .nnnnnnnnnn. .nwwwwwwwwn. .nwnwwwwwwn. .nwwnwwwrwr. .nwwwnwwwrwn .nwwwwnwrwrn .nwggwwnwwwn .nggggwwwwwn .nwwwwwwwwn. .nnnnnnnnnn. ............",
    RelicId.LONE_WOLF to "............ ..s.....s... ..ss...ss... ..sssssss... .sssssssss.. .sysssssys.. .sssssssss.. ..sssssss... ...swwws.... ....wkw..... .....w...... ............",
    RelicId.SMOKE_CLOAK to "............ ....pppp.... ...pppppp... ...pkkkkp... ..ppkwkkpp.. ..pppkkppp.. .pppppppppp. .pppppppppp. .pp.pppp.pp. ..s..ss..s.. .s.s....s.s. ............",
    RelicId.KINDLING to "............ .....o...... .....oo..... ....orro.... ...oryyro... ...oryyro... ....orro.... ..nn.rr.nn.. ...nnnnnn... ....nnnn.... ..nn....nn.. ............",
    RelicId.TOWER_SHIELD to ".ssssssssss. .sbbbbbbbbs. .sbbbyybbbs. .sbbbyybbbs. .sbyyyyyybs. .sbyyyyyybs. .sbbbyybbbs. .sbbbyybbbs. .sbbbyybbbs. .sbbbbbbbbs. ..ssssssss.. ............",
    RelicId.SMALL_FRY to "............ ............ ....oooo.... ..oooooo..o. .okooooooooo .oooooooooo. ..oooooo..o. ....oooo.... ............ ............ ............ ............",
    RelicId.EVEN_KEEL to "............ .....w...... .....ww..... .....www.... .....wwww... .....wwwww.. .....n...... nnnnnnnnnnnn .nnnnnnnnnn. ..nnnnnnnn.. bb..bb..bb.. ..bb..bb..bb",
    RelicId.ODD_SOCK to "............ ...rrrr..... ...wwww..... ...rrrr..... ...wwww..... ...rrrr..... ...wwwwr.... ...rrrrrrr.. ....wwwwwww. .....rrrrrr. ............ ............",
    RelicId.WAR_HORN to "............ ..........yy ........yyyy ......nnnyyy ....nnnnnyyy ..nnnnnnnyyy .nnnnnnn.yyy .nnnn.....yy .nn......... .n.......... ............ ............",
    RelicId.PIGGY_BANK to "............ .....yy..... ...pppppp... ..ppppkkpp.. .pppppppppp. .pkppppppppp pppppppppppp .ppppppppp.. ..pppppppp.. ..pp....pp.. ..pp....pp.. ............",
    RelicId.THORN_MAIL to "..g......g.. ...gssssg... .ssssssssss. gssssssssssg .ss.ssss.ss. ...ssssss... ..gssssssg.. ...ssssss... ..gssssssg.. ...ssssss... ...ss..ss... ............",
    RelicId.BANDAGES to "............ ....wwww.... ..wwwwwwww.. .wwwwrrwwww. .wwwwrrwwww. .wwrrrrrrww. .wwrrrrrrww. .wwwwrrwwww. .wwwwrrwwww. ..wwwwwwww.. ....wwww.... ............",
    RelicId.BATTERY to "............ ....ssss.... ..kkkkkkkk.. ..kggggggk.. ..kgggyggk.. ..kggyyggk.. ..kgyyyygk.. ..kgggyygk.. ..kgggyggk.. ..kggggggk.. ..kkkkkkkk.. ............",
    RelicId.EXECUTIONER to "............ ....sssn.... ..sssssn.... .ssssssn.... .ssssssn.... .ssssssn.... ..sssssn.... ....sssn.... .......n.... .......n.... .......n.... ......nnn...",
    RelicId.LUCKY_SEVEN to "............ .rrrrrrrrrr. .rrrrrrrrrr. .rr.....rrr. .......rrr.. ......rrr... .....rrr.... .....rrr.... ....rrr..... ....rrr..... ....rrr..... ............",
    RelicId.TRINITY to "............ .....yy..... ....yyyy.... ....yyyy.... .....yy..... ............ ..bb....rr.. .bbbb..rrrr. .bbbb..rrrr. ..bb....rr.. ............ ............",
    RelicId.RED_FANG to "............ ..wwwwwwww.. ..wwwwwwww.. ...wwwwww... ...wwwwww... ....wwww.... ....www..... .....ww..... .....w...... ......r..... .....rrr.... ......r.....",
    RelicId.GLASS_CANNON to "............ ............ ..bbbbbbbb.. .bwwbbbbbbbb .bbbbbbbbbbb ..bbbbbbbb.. ....nnnn.... ...nnnnnn... ..kk....kk.. .kssk..kssk. ..kk....kk.. ............",
    RelicId.TURTLE_SHELL to "............ ....gggg.... ..gggyyggg.. .ggyggggygg. .gyggyyggyg. gggggyyggggg ggyggggggygg gggggggggggg .nnnnnnnnnn. ..ss....ss.. ............ ............",
    RelicId.FIRST_STRIKE to "............ ......yyy... .....yyy.... ....yyy..... ...yyyyyy... .....yyy.... ....yyy..... ...yy....... ..yy........ ..y......... ............ ............",
    RelicId.LAST_WALL to "............ ss..ss..ss.. ssssssssssss sksssksssksg kkkkkkkkkkkk ssssssssssss sssksssksss. kkkkkkkkkkkk ssssssssssss sksssksssksg kkkkkkkkkkkk ............",
    RelicId.SPARK_PLUG to "....ssss.... ....ssss.... ...wwwwww... ...wwwwww... ..ssssssss.. ..ssssssss.. ...kkkkkk... ....ssss.... .....ss..... ...y.ss.y... ....yyyy.... .....yy.....",
    RelicId.HEADSMAN to "............ ...kkkkkk... ..kkkkkkkk.. .kkkkkkkkkk. .kkwwkkwwkk. .kkwrkkrwkk. .kkkkkkkkkk. ..kkkkkkkk.. ...kkkkkk... ....rrrr.... ............ ............",
    RelicId.HAGGLER to "............ .....yy..... ...yyyyyy... ..yy.yy..... ..yy.yy..... ...yyyyyy... .....yy.yy.. .....yy.yy.. ...yyyyyy... .....yy..... ............ ............",
    RelicId.MEDITATION to "............ .....ww..... ....wwww.... .....ww..... ...bbbbbb... ..bbbbbbbb.. .bb.bbbb.bb. .w..bbbb..w. ..bbbbbbbb.. .bbb....bbb. ............ ............",
    RelicId.DRAGON_HEART to "..yy....yy.. .rrry..yrrr. rrrrrrrrrrrr rryrrrrrrrrr rrrrryyrrrrr rrrryoyrrrrr .rrryooyrrr. ..rrryyrrr.. ...rrrrrr... ....rrrr.... .....rr..... ............",
    RelicId.AEGIS to "yyyyyyyyyyyy ywwwwyywwwwy ywwwwyywwwwy ywwwyyyywwwy yyyyyyyyyyyy yyyyyyyyyyyy ywwwyyyywwwy .ywwwyywwwy. .ywwwyywwwy. ..ywwyywwy.. ...yyyyyy... .....yy.....",
    RelicId.PHOENIX_CROWN to "y....yy....y yy...oo...yy yoy.yooy.yoy yooyyooyyooy yoooooooooo. yorooorooroy .oooooooooo. .yyyyyyyyyy. .yryyryyryy. .yyyyyyyyyy. ............ ............",
    RelicId.MIDAS_DIE to "............ .yyyyyyyyyy. .ywwyyyywwy. .ywwyyyywwy. .yyyyyyyyyy. .yyyywwyyyy. .yyyywwyyyy. .yyyyyyyyyy. .ywwyyyywwy. .ywwyyyywwy. .yyyyyyyyyy. ............",
    RelicId.HOURGLASS to "yyyyyyyyyyyy .wyyyyyyyyw. ..wyyyyyyw.. ...wyyyyw... ....wyyw.... .....yy..... .....yy..... ....w..w.... ...w.yy.w... ..w.yyyy.w.. .wyyyyyyyyw. yyyyyyyyyyyy",
    RelicId.THUNDERSTONE to "............ ...sssssss.. ..sssyyssss. .sssyyssssss .ssyysssssss .syyyyysssss .ssssyysssss ..ssyyssssk. ...syysssk.. ....yssskk.. .....kkk.... ............",
    RelicId.PHANTOM_VEIL to "............ ....bbbb.... ..bbbbbbbb.. .bbkkbbkkbb. .bbkwbbkwbb. .bbbbbbbbbb. .bbbbbbbbbb. .bbbbbbbbbb. .bbbbbbbbbb. .bb.bbbb.bb. .b...bb...b. ............",
    RelicId.STORM_CROWN to "b....bb....b bb...bb...bb byb.byyb.byb byybbyybbyyb byyyyyyyyyyb .yybyyyybyy. .yyyyyyyyyy. .bbbbbbbbbb. .....yy..... ....yy...... .....y...... ....y.......",
    RelicId.MISER to "..........w. .........ws. ........ws.. .......ws... ......ws.... ..y..ws..... ...yws...... ....yy...... ...n.y...... ..n......... .yy......... ............",
)

fun tierColor(tier: Tier) = when (tier) {
    Tier.COMMON -> Color(0xFFB8B4AA)
    Tier.RARE -> Color(0xFF4A9BE8)
    Tier.EPIC -> Color(0xFFC774F0)
    Tier.LEGENDARY -> Color(0xFFFF9A1F)
}

/** The frame shows the tier; a gold pip marks an upgraded relic. */
@Composable
fun RelicIcon(id: RelicId, size: Dp, modifier: Modifier = Modifier, upgraded: Boolean = false) {
    val relic = RelicConfig.all.getValue(id)
    Box(
        modifier.size(size)
            .background(Palette.night, PixelShape(2.dp))
            .border(if (relic.tier == Tier.LEGENDARY) 4.dp else 2.dp, tierColor(relic.tier), PixelShape(2.dp))
            .semantics { contentDescription = relic.title + if (upgraded) " +" else "" },
        contentAlignment = Alignment.TopEnd,
    ) {
        Canvas(Modifier.matchParentSize().padding(size / 9)) {
            val rows = ICONS.getValue(id).split(' ')
            val u = this.size.width / 12f
            rows.forEachIndexed { y, row ->
                row.forEachIndexed { x, c ->
                    COLORS[c]?.let { drawRect(it, Offset(x * u, y * u), Size(u + 0.5f, u + 0.5f)) }
                }
            }
        }
        if (upgraded) Box(Modifier.size(size / 4).background(Palette.gold))
    }
}
