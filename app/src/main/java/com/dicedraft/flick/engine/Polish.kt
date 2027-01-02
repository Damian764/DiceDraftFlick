package com.dicedraft.flick.engine

import com.dicedraft.flick.config.Rules

/** Every line of the game in Polish, keyed by the English. Change the wording here. */
internal object Polish {
    val text: Map<String, String> = mapOf(
        "In Attack, +%s damage." to
            "W Ataku +%s obrażeń.",
        "In Guard, heals %s." to
            "W Obronie leczy %s.",
        "BLADE" to
            "OSTRZE",
        "HEART" to
            "SERCE",
        "Tempered Steel" to
            "Hartowana Stal",
        "Upgraded dice in Attack deal +%s." to
            "Ulepszone kości w Ataku zadają +%s.",
        "Anvil Ward" to
            "Kowalska Osłona",
        "Each placed stamped face gives %s Shield." to
            "Każda użyta ścianka z pieczęcią daje %s Tarczy.",
        "Lucky Coin" to
            "Szczęśliwa Moneta",
        "Each bone die you place earns %s gold." to
            "Każda użyta kość od Kościeja daje %s złota.",
        "Rabbit's Foot" to
            "Królicza Łapka",
        "A skull bite costs %s%% less HP." to
            "Ugryzienie czaszki zabiera o %s%% mniej HP.",
        "Steel remembers, even when you do not. Bring me Echoes." to
            "Stal pamięta, nawet gdy ty nie. Przynieś mi Echa.",
        "Same day, new odds. Care to buy some luck?" to
            "Ten sam dzień, nowe szanse. Kupisz trochę szczęścia?",
        "I have dice nobody has rolled yet. Not in this loop." to
            "Mam kości, którymi nikt jeszcze nie rzucał. Nie w tej pętli.",
        "CAMP" to
            "OBÓZ",
        "ECHOES: %s" to
            "ECHA: %s",
        "Not rescued yet. Look for them in ? rooms and take their offer." to
            "Jeszcze nieuratowani. Szukaj ich w pokojach ? i przyjmij ofertę.",
        "Every run leaves Echoes behind. Spend them here; what you buy can show up in later runs." to
            "Każda wyprawa zostawia Echa. Wydaj je tutaj, a zakupy pojawią się w kolejnych wyprawach.",
        "BUY · %s" to
            "KUP · %s",
        "Mimic" to
            "Mimik",
        "CHOMP" to
            "KŁAPNIĘCIE",
        "TONGUE LASH" to
            "SMAGNIĘCIE JĘZOREM",
        "PLAY DEAD" to
            "UDAJE MARTWEGO",
        "LID SLAM" to
            "CIOS WIEKIEM",
        "Its bites steal your gold." to
            "Jego ugryzienia kradną złoto.",
        "Soul Eater" to
            "Pożeracz Dusz",
        "GNAW" to
            "OGRYZANIE",
        "WAIL" to
            "ZAWODZENIE",
        "FEAST" to
            "UCZTA",
        "REND" to
            "ROZDARCIE",
        "Heals for each die of 6 or more you place." to
            "Leczy się za każdą położoną kość o wartości 6+.",
        "Lava Maw" to
            "Paszcza Lawy",
        "SPIT" to
            "PLUNIĘCIE",
        "CRUSH" to
            "ZMIAŻDŻENIE",
        "SWELL" to
            "NABRZMIEWA",
        "ERUPTION" to
            "ERUPCJA",
        "Heals if your Guard is empty." to
            "Leczy się, gdy Obrona jest pusta.",
        "Lone Wolf" to
            "Samotny Wilk",
        "A single die in Attack deals +%s." to
            "Jedna kość w Ataku zadaje +%s.",
        "Smoke Cloak" to
            "Płaszcz z Dymu",
        "A successful dodge adds %s Charge." to
            "Udany unik dodaje %s Mocy.",
        "Kindling" to
            "Podpałka",
        "Your Burn deals +%s each turn." to
            "Twój Ogień zadaje +%s co turę.",
        "Tower Shield" to
            "Pawęż",
        "Two dice in Guard give %s extra Shield." to
            "Dwie kości w Obronie dają %s dodatkowej Tarczy.",
        "STOLEN -%s GOLD" to
            "KRADZIEŻ -%s ZŁOTA",
        "Wishing Well" to
            "Studnia Życzeń",
        "Far below, something glitters and something splashes." to
            "Głęboko w dole coś błyszczy i coś pluska.",
        "Toss a wish" to
            "Wrzuć monetę",
        "Pay 25 gold. +6 max HP." to
            "Płacisz 25 złota. +6 maks. HP.",
        "Climb down" to
            "Zejdź na dół",
        "50%: 50 gold. 50%: lose 10 HP." to
            "50%: 50 złota. 50%: tracisz 10 HP.",
        "Chained Stranger" to
            "Skuty Nieznajomy",
        "\"This loop or the next. Somebody has to break it.\"" to
            "\"W tej pętli albo w następnej. Ktoś musi ją przerwać.\"",
        "Break the chain" to
            "Zerwij łańcuch",
        "Lose 9 HP. Upgrade a relic." to
            "Tracisz 9 HP. Ulepszasz relikt.",
        "Take his purse" to
            "Weź jego sakiewkę",
        "+30 gold, but -3 max HP." to
            "+30 złota, ale -3 maks. HP.",
        "Humming Orb" to
            "Buczący Klejnot",
        "It is warm, and it knows your name." to
            "Jest ciepły i zna twoje imię.",
        "Touch it" to
            "Dotknij",
        "50%: a rare relic. 50%: -6 max HP." to
            "50%: rzadki relikt. 50%: -6 maks. HP.",
        "Smash it" to
            "Rozbij",
        "+30 gold, lose 6 HP." to
            "+30 złota, tracisz 6 HP.",
        "Small Fry" to
            "Płotka",
        "Each placed 2 or 3 gives %s Shield." to
            "Każda położona 2 lub 3 daje %s Tarczy.",
        "Even Keel" to
            "Równy Kil",
        "Even dice in Attack deal +%s." to
            "Parzyste kości w Ataku zadają +%s.",
        "Odd Sock" to
            "Skarpeta nie do Pary",
        "Each odd die in Evade adds +%s%% dodge." to
            "Każda nieparzysta kość w Uniku daje +%s%% uniku.",
        "War Horn" to
            "Róg Bojowy",
        "Attack +%s on every third turn." to
            "Atak +%s co trzecią turę.",
        "Piggy Bank" to
            "Świnka Skarbonka",
        "A Parry earns %s gold." to
            "Parowanie daje %s złota.",
        "Thorn Mail" to
            "Kolczasta Kolczuga",
        "A hit that hurts you deals %s damage back." to
            "Cios, który cię rani, oddaje wrogowi %s obrażeń.",
        "Bandages" to
            "Bandaże",
        "Heal %s after each fight won." to
            "Leczysz %s po każdej wygranej walce.",
        "Battery" to
            "Bateria",
        "Every fight starts with %s Charge." to
            "Każda walka zaczyna się z %s Mocy.",
        "Executioner" to
            "Kat",
        "Attack +%s against an enemy below half HP." to
            "Atak +%s przeciw wrogowi poniżej połowy HP.",
        "Lucky Seven" to
            "Szczęśliwa Siódemka",
        "Two dice in a slot that add to 7 deal %s damage." to
            "Dwie kości w polu o sumie 7 zadają %s obrażeń.",
        "Trinity" to
            "Trójca",
        "Using three slots in one turn deals %s damage." to
            "Użycie trzech pól w jednej turze zadaje %s obrażeń.",
        "Red Fang" to
            "Czerwony Kieł",
        "Heal %s%% of the damage your Attack deals." to
            "Leczysz %s%% obrażeń zadanych Atakiem.",
        "BRAMBLE" to
            "CIERŃ",
        "CINDER" to
            "ŻAR",
        "WILD" to
            "DZIKA",
        "In Guard, deals %s damage." to
            "W Obronie zadaje %s obrażeń.",
        "In Charge, adds %s Burn." to
            "W polu Mocy dodaje %s Ognia.",
        "Can roll an 8." to
            "Może wyrzucić 8.",
        "SEVEN" to
            "SIÓDEMKA",
        "TRINITY" to
            "TRÓJCA",
        "THORNS" to
            "CIERNIE",
        "Blood Bat" to
            "Krwawy Nietoperz",
        "SWOOP" to
            "PIKOWANIE",
        "DRAIN" to
            "WYSYSANIE",
        "HANG BACK" to
            "ZAWISA Z TYŁU",
        "FRENZY" to
            "SZAŁ",
        "Fast, and drinks to heal." to
            "Szybki i leczy się krwią.",
        "Rime Knight" to
            "Rycerz Szronu",
        "FROST EDGE" to
            "MROŹNE OSTRZE",
        "ICE WALL" to
            "LODOWA ŚCIANA",
        "RAISE SWORD" to
            "UNOSI MIECZ",
        "SHATTER" to
            "ROZTRZASKANIE",
        "Walls up and chills your dice." to
            "Kryje się za lodem i mrozi kości.",
        "Salamander" to
            "Salamandra",
        "TAIL FLICK" to
            "ŚMIGNIĘCIE OGONEM",
        "BURROW" to
            "ZAKOPUJE SIĘ",
        "GLOW" to
            "ŻARZY SIĘ",
        "FLAME JET" to
            "STRUMIEŃ OGNIA",
        "Curses dice and hides in the ash." to
            "Przeklina kości i kryje się w popiele.",
        "Burnt Library" to
            "Spalona Biblioteka",
        "One shelf survived. Your own handwriting is on a spine." to
            "Ocalała jedna półka. Na grzbiecie widzisz własne pismo.",
        "Read all night" to
            "Czytaj całą noc",
        "Lose 8 HP. +1 Flip in every fight." to
            "Tracisz 8 HP. +1 Obrót w każdej walce.",
        "Sell the books" to
            "Sprzedaj księgi",
        "+25 gold." to
            "+25 złota.",
        "Rusted Armoury" to
            "Zardzewiała Zbrojownia",
        "Most of it crumbles. Not all." to
            "Większość się rozsypuje. Nie wszystko.",
        "Dig through it" to
            "Przekop stertę",
        "60%: a relic. 40%: lose 8 HP." to
            "60%: relikt. 40%: tracisz 8 HP.",
        "Hone a die" to
            "Naostrz kość",
        "Lose 6 HP. Upgrade a die." to
            "Tracisz 6 HP. Ulepszasz kość.",
        "Pale Mushrooms" to
            "Blade Grzyby",
        "They glow. They smell like breakfast." to
            "Świecą. Pachną jak śniadanie.",
        "Eat one" to
            "Zjedz jeden",
        "60%: heal 20 HP. 40%: lose 8 HP." to
            "60%: leczysz 20 HP. 40%: tracisz 8 HP.",
        "Dry them and sell" to
            "Ususz i sprzedaj",
        "+18 gold." to
            "+18 złota.",
        "Forgotten Shrine" to
            "Zapomniana Kapliczka",
        "Whoever was worshipped here still takes coin." to
            "Ktokolwiek był tu czczony, wciąż bierze monety.",
        "Pay tribute" to
            "Złóż daninę",
        "Pay 45 gold. A rare relic." to
            "Płacisz 45 złota. Rzadki relikt.",
        "Pray" to
            "Pomódl się",
        "Heal 10 HP." to
            "Leczysz 10 HP.",
        "LEGENDARY" to
            "LEGENDARNY",
        "Glass Cannon" to
            "Szklana Armata",
        "Attack +%s, but every hit on you deals 3 more." to
            "Atak +%s, ale każdy cios w ciebie zadaje o 3 więcej.",
        "Turtle Shell" to
            "Żółwia Skorupa",
        "With no die in Attack, gain %s Shield." to
            "Bez kości w Ataku dostajesz %s Tarczy.",
        "First Strike" to
            "Pierwsze Uderzenie",
        "Attack +%s on the first turn of a fight." to
            "Atak +%s w pierwszej turze walki.",
        "Last Wall" to
            "Ostatni Mur",
        "Below a third of HP, gain %s Shield each turn." to
            "Poniżej jednej trzeciej HP dostajesz %s Tarczy co turę.",
        "Spark Plug" to
            "Świeca Zapłonowa",
        "Each placed 1 adds %s Charge." to
            "Każda położona 1 dodaje %s Mocy.",
        "Headsman" to
            "Topór Kata",
        "Each placed 6 or more deals %s damage." to
            "Każda położona 6 lub więcej zadaje %s obrażeń.",
        "Haggler" to
            "Targowanie",
        "Shop relics cost %s%% less." to
            "Relikty w sklepie są o %s%% tańsze.",
        "Meditation" to
            "Medytacja",
        "With no die in Attack, heal %s." to
            "Bez kości w Ataku leczysz %s.",
        "Dragon Heart" to
            "Serce Smoka",
        "Your Attack deals %s%% more." to
            "Twój Atak zadaje o %s%% więcej.",
        "Aegis of Dawn" to
            "Egida Świtu",
        "Gain %s Shield every turn." to
            "Dostajesz %s Tarczy co turę.",
        "Phoenix Crown" to
            "Korona Feniksa",
        "Heal %s every turn." to
            "Leczysz %s co turę.",
        "Midas Touch" to
            "Dotyk Midasa",
        "No die ever rolls below %s." to
            "Żadna kość nie wyrzuci mniej niż %s.",
        "Loop Hourglass" to
            "Klepsydra Pętli",
        "+%s Rerolls each turn and +%s Flips each fight." to
            "+%s Przerzuty co turę i +%s Obroty w każdej walce.",
        "Thunderstone" to
            "Kamień Gromu",
        "Lightning hits the enemy for %s every turn." to
            "Piorun uderza wroga za %s co turę.",
        "Phantom Veil" to
            "Widmowa Zasłona",
        "Dodge chance +%s%% while a die is in Evade." to
            "Szansa uniku +%s%%, gdy w Uniku leży kość.",
        "Storm Crown" to
            "Korona Burzy",
        "Gain %s Charge every turn." to
            "Dostajesz %s Mocy co turę.",
        "HEADSMAN" to
            "KAT",
        "LIGHTNING" to
            "PIORUN",
        "Sealed Vault" to
            "Zapieczętowany Skarbiec",
        "The lock is shaped like a hand. It is warm." to
            "Zamek ma kształt dłoni. Jest ciepły.",
        "Open it with blood" to
            "Otwórz własną krwią",
        "Lose 10 max HP. A rare relic, 25% legendary." to
            "Tracisz 10 maks. HP. Rzadki relikt, 25% na legendarny.",
        "OWNED" to
            "MASZ",
        "USE" to
            "UŻYJ",
        "IN USE" to
            "W UŻYCIU",
        "%s: second dice" to
            "%s: drugi zestaw",
        "Start with %s and %s instead of %s and %s." to
            "Start z kośćmi %s i %s zamiast %s i %s.",
        "Starts with %s and %s." to
            "Zaczyna z kośćmi %s i %s.",
        "%s is waiting at your camp." to
            "%s czeka w twoim obozie.",
        "+%s Echoes for the camp." to
            "+%s Ech dla obozu.",
        "Sold at the camp." to
            "Do kupienia w obozie.",
        "Lantern" to
            "Latarnia",
        "The map shows %s more floors." to
            "Mapa pokazuje o %s piętra więcej.",
        "Treasure Map" to
            "Mapa Skarbów",
        "Shops and loot always show on the map." to
            "Sklepy i łupy zawsze widać na mapie.",
        "Shops, loot, forges and campfires always show on the map." to
            "Sklepy, łupy, kuźnie i ogniska zawsze widać na mapie.",
        "In the dark" to
            "W ciemności",
        "Too far to see. Get closer, or find a Lantern." to
            "Za daleko, by coś dojrzeć. Podejdź bliżej albo znajdź Latarnię.",
        "LOOP %s" to
            "PĘTLA %s",
        "THE LOOP" to
            "PĘTLA",
        "WAKE UP" to
            "OBUDŹ SIĘ",
        "Time turns back. Loop %s begins." to
            "Czas się cofa. Zaczyna się pętla %s.",
        "You got out. By morning you are at the bottom again: loop %s." to
            "Udało się wyjść. O świcie znów budzisz się na dnie: pętla %s.",
        "Loop %s. You won't remember them all. I do." to
            "Pętla %s. Wszystkich nie spamiętasz. Ja tak.",
        "The only way out of this dungeon leads past the Ember Drake.\n\nFall, and time turns back. You wake at the bottom, at the same hour, as if nothing happened.\n\nOnly one thing remembers: a talking die called Knucklebones. The Drake swallowed the rest of him, and he wants it back." to
            "Jedyne wyjście z tych lochów prowadzi obok Żarowego Smoka.\n\nWystarczy polec, a czas się cofa. Budzisz się na dnie, o tej samej godzinie, jakby nic się nie stało.\n\nPamięta tylko jedno: gadająca kość zwana Kościejem. Smok połknął resztę Kościeja, a ten chce ją odzyskać.",
        "STANDARD" to
            "ZWYKŁA",
        "HEAVY" to
            "CIĘŻKA",
        "SWINGY" to
            "CHWIEJNA",
        "FROST" to
            "MROŹNA",
        "EMBER" to
            "ŻAR",
        "VAMPIRE" to
            "WAMPIR",
        "STONE" to
            "KAMIEŃ",
        "GALE" to
            "WICHER",
        "SPARK" to
            "ISKRA",
        "GILDED" to
            "ZŁOTA",
        "PRISM" to
            "PRYZMAT",
        "BONE" to
            "KOŚCIANA",
        "A plain die." to
            "Zwykła kość.",
        "Only even faces." to
            "Tylko parzyste ścianki.",
        "Very low or very high." to
            "Bardzo nisko albo bardzo wysoko.",
        "In any slot, cuts the enemy hit by half its value." to
            "W dowolnym polu osłabia cios wroga o połowę swojej wartości.",
        "In Attack, adds %s Burn." to
            "W Ataku dodaje %s Ognia.",
        "In Attack, heals %s." to
            "W Ataku leczy %s.",
        "In Guard, +%s extra Shield." to
            "W Obronie +%s dodatkowej Tarczy.",
        "In Evade, +%s%% dodge." to
            "W Uniku +%s%% szansy.",
        "In Charge, +%s extra Charge." to
            "W Mocy +%s dodatkowej Mocy.",
        "In any slot, earns %s gold." to
            "W dowolnym polu daje %s złota.",
        "Makes a pair with any die beside it." to
            "Tworzy parę z każdą kością obok.",
        "Knucklebones' gift. Gone at the end of the turn." to
            "Dar Kościeja. Znika z końcem tury.",
        " Counts +1." to
            " Liczy się +1.",
        "REFORGE" to
            "PRZEKUCIE",
        "COIN" to
            "MONETA",
        "WARD" to
            "OSŁONA",
        "MEND" to
            "LECZENIE",
        "ECHO" to
            "ECHO",
        "STAMP: %s" to
            "PIECZĘĆ: %s",
        "Turn a low face into a %s, or raise a high one by 1." to
            "Zmień niską ściankę w %s albo podnieś wysoką o 1.",
        "Placing this face adds %s Burn." to
            "Użycie tej ścianki dodaje %s Ognia.",
        "Placing this face earns %s gold." to
            "Użycie tej ścianki daje %s złota.",
        "Placing this face gives %s Shield." to
            "Użycie tej ścianki daje %s Tarczy.",
        "Placing this face heals %s." to
            "Użycie tej ścianki leczy %s.",
        "Placing this face adds %s Charge." to
            "Użycie tej ścianki dodaje %s Mocy.",
        "This face counts twice in its slot." to
            "Ta ścianka liczy się w polu podwójnie.",
        "Loaded Edge" to
            "Oszukana Krawędź",
        "Your lowest die gets +%s each roll." to
            "Twoja najniższa kość dostaje +%s przy każdym rzucie.",
        "Momentum" to
            "Rozpęd",
        "Unused Shield carries over (max %s)." to
            "Niewykorzystana Tarcza zostaje (maks. %s).",
        "Double Down" to
            "Podwójna Stawka",
        "A pair in one slot gets +%s." to
            "Para w jednym polu dostaje +%s.",
        "Quick Hand" to
            "Szybka Ręka",
        "+%s Reroll per combat." to
            "+%s przerzut na walkę.",
        "Spiked Shield" to
            "Kolczasta Tarcza",
        "Parry reflects %s%% instead of 50%%." to
            "Parowanie odbija %s%% zamiast 50%%.",
        "Heavy Metal" to
            "Ciężki Metal",
        "Attack dice of 5+ deal +%s." to
            "Kości Ataku 5+ zadają +%s.",
        "Riposte" to
            "Riposta",
        "A Parry adds %s Charge." to
            "Parowanie dodaje %s Mocy.",
        "Embers" to
            "Popioły",
        "An Attack pair sets %s Burn, which stacks." to
            "Para w Ataku podkłada %s Ognia, który się kumuluje.",
        "Trickster" to
            "Kuglarz",
        "Each Flip deals %s damage." to
            "Każdy Obrót zadaje %s obrażeń.",
        "Leech Blade" to
            "Ostrze Pijawka",
        "An Attack run heals %s." to
            "Seria w Ataku leczy %s.",
        "Shield Bash" to
            "Cios Tarczą",
        "Guard also deals %s%% of its total as damage." to
            "Obrona zadaje też %s%% swojej sumy jako obrażenia.",
        "Acrobat" to
            "Akrobata",
        "A successful dodge deals %s damage." to
            "Udany unik zadaje %s obrażeń.",
        "Capacitor" to
            "Kondensator",
        "Heavy Strike deals +%s." to
            "Potężny Cios zadaje +%s.",
        "Lucky Six" to
            "Szczęśliwa Szóstka",
        "Each placed 6 or higher adds %s Charge." to
            "Każda użyta 6 lub wyższa dodaje %s Mocy.",
        "Snake Eyes" to
            "Wężowe Oczy",
        "Each placed die showing 1 deals %s damage." to
            "Każda użyta kość z 1 zadaje %s obrażeń.",
        "Vitality" to
            "Witalność",
        "+%s max HP." to
            "+%s maks. HP.",
        "Gold Tooth" to
            "Złoty Ząb",
        "+%s gold for every fight won." to
            "+%s złota za każdą wygraną walkę.",
        "Opening Move" to
            "Pierwszy Ruch",
        "Attack +%s on the first turn." to
            "Atak +%s w pierwszej turze.",
        "Blood Pact" to
            "Pakt Krwi",
        "Attack +%s below half HP." to
            "Atak +%s poniżej połowy HP.",
        "Iron Will" to
            "Żelazna Wola",
        "A Guard pair adds %s Charge." to
            "Para w Obronie dodaje %s Mocy.",
        "Twin Fangs" to
            "Bliźniacze Kły",
        "Every pair also deals %s damage." to
            "Każda para zadaje też %s obrażeń.",
        "Gemini Charm" to
            "Amulet Bliźniąt",
        "A roll with no pair: your lowest die copies another." to
            "Rzut bez pary: najniższa kość kopiuje inną.",
        "A roll with no pair: your lowest die copies another, with +%s." to
            "Rzut bez pary: najniższa kość kopiuje inną, z +%s.",
        "Maker's Mark" to
            "Znak Twórcy",
        "Stamped faces count +%s." to
            "Ścianki z pieczęcią liczą się +%s.",
        "Soul Anvil" to
            "Kowadło Dusz",
        "Each placed stamped face deals %s damage." to
            "Każda użyta ścianka z pieczęcią zadaje %s obrażeń.",
        "Second Nature" to
            "Druga Natura",
        "A flipped die gets +%s." to
            "Obrócona kość dostaje +%s.",
        "Full House" to
            "Pełna Chata",
        "Two combos in one turn deal %s damage." to
            "Dwa układy w jednej turze zadają %s obrażeń.",
        "Miser's Edge" to
            "Fortel Skąpca",
        "Attack +1 per 25 gold held, up to +%s." to
            "Atak +1 za każde 25 złota, maks. +%s.",
        "COMMON" to
            "ZWYKŁY",
        "RARE" to
            "RZADKI",
        "EPIC" to
            "EPICKI",
        "Knight" to
            "Rycerz",
        "Balanced. No weakness." to
            "Wyważony. Bez słabych stron.",
        "Rogue" to
            "Łotrzyk",
        "+2 Flips, +25% dodge, dodges strike back. One Guard slot." to
            "+2 Obroty, +25% uniku, unik kontratakuje. Jedno miejsce w Obronie.",
        "Berserker" to
            "Berserker",
        "Attack grows as HP drops. One Evade slot." to
            "Atak rośnie, gdy spada HP. Jedno miejsce w Uniku.",
        "Goblin Skirmisher" to
            "Gobliński Harcownik",
        "Thornback Golem" to
            "Cierniowy Golem",
        "Jinx Weaver" to
            "Tkaczka Uroków",
        "Iron Warden" to
            "Żelazny Strażnik",
        "Cutpurse" to
            "Rzezimieszek",
        "Grave Ooze" to
            "Grobowy Szlam",
        "Gargoyle" to
            "Gargulec",
        "Bone Archer" to
            "Kościany Łucznik",
        "Frost Wraith" to
            "Mroźne Widmo",
        "Crypt Revenant" to
            "Upiór z Krypty",
        "Flame Imp" to
            "Ognisty Chochlik",
        "Cinder Hound" to
            "Popielny Ogar",
        "Ash Priest" to
            "Kapłan Popiołów",
        "Ember Drake" to
            "Żarowy Smok",
        "Training Goblin" to
            "Goblin Treningowy",
        "QUICK SLASH" to
            "SZYBKIE CIĘCIE",
        "GUARDED JAB" to
            "PCHNIĘCIE ZZA GARDY",
        "CROUCH" to
            "PRZYCZAJENIE",
        "AMBUSH" to
            "ZASADZKA",
        "BARK SKIN" to
            "SKÓRA Z KORY",
        "QUAKE" to
            "WSTRZĄS",
        "RAISE BOULDER" to
            "DŹWIGA GŁAZ",
        "BOULDER SLAM" to
            "CIOS GŁAZEM",
        "HEAVY SWIPE" to
            "CIĘŻKI ZAMACH",
        "SLOT HEX" to
            "UROK NA POLE",
        "FLIP CURSE" to
            "KLĄTWA OBROTU",
        "WEAVING" to
            "SPLATA CZAR",
        "DOOM BOLT" to
            "GROM ZAGŁADY",
        "IRON CLEAVE" to
            "ŻELAZNE CIĘCIE",
        "FORTIFY" to
            "OKOPANIE",
        "CHAIN SWEEP" to
            "ZAMACH ŁAŃCUCHEM",
        "SHARPEN" to
            "OSTRZY TOPÓR",
        "EXECUTION" to
            "EGZEKUCJA",
        "SHIV" to
            "KOSA",
        "PICKPOCKET" to
            "KRADZIEŻ",
        "SMOKE BOMB" to
            "BOMBA DYMNA",
        "BACKSTAB" to
            "CIOS W PLECY",
        "SLAP" to
            "PLASK",
        "BUBBLING" to
            "BULGOCZE",
        "ENGULF" to
            "POŁKNIĘCIE",
        "ACID SPIT" to
            "KWAŚNY PLUJ",
        "CLAW" to
            "PAZUR",
        "STONE FORM" to
            "KAMIENNA FORMA",
        "TAKE WING" to
            "WZBIJA SIĘ",
        "DIVE" to
            "NURKOWANIE",
        "LOOSE" to
            "STRZAŁA",
        "BONE SHIELD" to
            "KOŚCIANA TARCZA",
        "TAKE AIM" to
            "CELUJE",
        "PIERCING SHOT" to
            "PRZEBIJAJĄCY STRZAŁ",
        "CHILL TOUCH" to
            "LODOWY DOTYK",
        "HOWL" to
            "WYCIE",
        "GATHER COLD" to
            "ZBIERA CHŁÓD",
        "BLIZZARD" to
            "ZAMIEĆ",
        "RUSTED BLADE" to
            "ZARDZEWIAŁE OSTRZE",
        "BULWARK" to
            "PRZEDMURZE",
        "WIND BACK" to
            "BIERZE ZAMACH",
        "GRAVE CLEAVE" to
            "GROBOWE CIĘCIE",
        "SCRATCH" to
            "DRAPNIĘCIE",
        "SNATCH" to
            "PORWANIE",
        "CACKLE" to
            "CHICHOT",
        "FIREBALL" to
            "KULA OGNIA",
        "BITE" to
            "UGRYZIENIE",
        "LUNGE" to
            "SKOK",
        "CIRCLE" to
            "KRĄŻY",
        "MAUL" to
            "ROZSZARPANIE",
        "HEAT WAVE" to
            "FALA ŻARU",
        "SMITE" to
            "GNIEW",
        "DARK RITE" to
            "MROCZNY RYTUAŁ",
        "BINDING" to
            "SPĘTANIE",
        "IMMOLATE" to
            "SPOPIELENIE",
        "TALON" to
            "SZPONY",
        "SCALES UP" to
            "STROSZY ŁUSKI",
        "INHALE" to
            "BIERZE WDECH",
        "DRAGONFIRE" to
            "SMOCZY OGIEŃ",
        "TAIL SWEEP" to
            "MACHNIĘCIE OGONEM",
        "STUNNED" to
            "OGŁUSZENIE",
        "POKE" to
            "SZTURCHNIĘCIE",
        "BASH" to
            "WALNIĘCIE",
        "SLASH" to
            "CIĘCIE",
        "SMASH" to
            "MIAŻDŻENIE",
        "Crouches, then ambushes." to
            "Czai się, potem atakuje z zasadzki.",
        "Attack dice of 1-2 hurt you." to
            "Kości Ataku 1-2 ranią ciebie.",
        "Roots lock a slot you filled last turn." to
            "Korzenie blokują pole użyte w poprzedniej turze.",
        "Locks slots and curses dice." to
            "Blokuje pola i przeklina kości.",
        "Executes after sharpening." to
            "Po ostrzeniu wykonuje egzekucję.",
        "Every 2nd turn he takes your best die." to
            "Co drugą turę zabiera twoją najlepszą kość.",
        "Steals your best die." to
            "Kradnie twoją najlepszą kość.",
        "Heals unless interrupted." to
            "Leczy się, jeśli mu nie przerwiesz.",
        "Attack dice of 1-3 bounce off." to
            "Kości Ataku 1-3 się odbijają.",
        "Fast arrows, hard to dodge." to
            "Szybkie strzały, trudno ich uniknąć.",
        "Chills your best die by 2." to
            "Mrozi twoją najlepszą kość o 2.",
        "Hides behind heavy shields." to
            "Kryje się za ciężkimi tarczami.",
        "Steals and curses dice." to
            "Kradnie i przeklina kości.",
        "Attacks hard and often." to
            "Bije mocno i często.",
        "Heals a lot unless interrupted." to
            "Mocno się leczy, jeśli mu nie przerwiesz.",
        "Its breath ignores guard and dodge." to
            "Jego oddech ignoruje obronę i unik.",
        "Each slot with two dice scorches you for ${Rules.SCORCH_DAMAGE}." to
            "Każde pole z dwiema kośćmi parzy cię za ${Rules.SCORCH_DAMAGE}.",
        "THE DUNGEON" to
            "LOCHY",
        "FROZEN CRYPT" to
            "ZAMARZNIĘTA KRYPTA",
        "EMBER DEPTHS" to
            "ŻAROWE GŁĘBINY",
        "Walk on" to
            "Idź dalej",
        "Nothing happens." to
            "Nic się nie dzieje.",
        "Blood Altar" to
            "Krwawy Ołtarz",
        "The stone is still warm. It wants something from you." to
            "Kamień jest jeszcze ciepły. Czegoś od ciebie chce.",
        "Bleed on it" to
            "Złóż krew",
        "Lose 9 HP. Gain a rare relic." to
            "Tracisz 9 HP. Zyskujesz rzadki relikt.",
        "Wandering Smith" to
            "Wędrowny Kowal",
        "A dwarf with a portable anvil and no patience." to
            "Krasnolud z przenośnym kowadłem i bez cierpliwości.",
        "Sharpen a die" to
            "Naostrz kość",
        "Pay 30 gold." to
            "Płacisz 30 złota.",
        "Temper a relic" to
            "Zahartuj relikt",
        "The Gambler" to
            "Hazardzista",
        "\"One throw. Double or nothing, more or less.\"" to
            "„Jeden rzut. Wszystko albo nic, mniej więcej.”",
        "Bet 25 gold" to
            "Postaw 25 złota",
        "50%: win 60. 50%: lose the bet." to
            "50%: wygrywasz 60. 50%: tracisz stawkę.",
        "Bet your blood" to
            "Postaw krew",
        "50%: a relic. 50%: lose 12 HP." to
            "50%: relikt. 50%: tracisz 12 HP.",
        "Glowing Spring" to
            "Świecące Źródło",
        "Clear water in a place that has none." to
            "Czysta woda tam, gdzie nie powinno jej być.",
        "Drink" to
            "Napij się",
        "Heal 18 HP." to
            "Leczysz 18 HP.",
        "Bathe" to
            "Wykąp się",
        "+5 max HP." to
            "+5 maks. HP.",
        "Cursed Chest" to
            "Przeklęta Skrzynia",
        "It breathes, very slowly." to
            "Bardzo powoli oddycha.",
        "Force it open" to
            "Wyważ ją",
        "A relic, but -3 max HP." to
            "Relikt, ale -3 maks. HP.",
        "Shake it" to
            "Potrząśnij",
        "Take 20 loose coins." to
            "Zbierasz 20 luźnych monet.",
        "Dice Collector" to
            "Kolekcjonerka Kości",
        "Her coat rattles when she moves." to
            "Jej płaszcz grzechocze przy każdym ruchu.",
        "Trade a finger bone" to
            "Oddaj kostkę z palca",
        "-6 max HP. Get a special die." to
            "-6 maks. HP. Dostajesz specjalną kość.",
        "Buy from the coat" to
            "Kup spod płaszcza",
        "Pay 40 gold for a special die." to
            "Płacisz 40 złota za specjalną kość.",
        "Sleeping Ogre" to
            "Śpiący Ogr",
        "He is lying on a very full sack." to
            "Leży na bardzo pełnym worku.",
        "Cut the sack" to
            "Rozetnij worek",
        "70%: 45 gold. 30%: lose 14 HP." to
            "70%: 45 złota. 30%: tracisz 14 HP.",
        "Old Training Yard" to
            "Stary Plac Ćwiczeń",
        "A splintered dummy and a rack of blunt blades." to
            "Porąbany manekin i stojak tępych ostrzy.",
        "Train hard" to
            "Trenuj ostro",
        "Lose 7 HP. +1 Flip in every fight." to
            "Tracisz 7 HP. +1 Obrót w każdej walce.",
        "Rest instead" to
            "Lepiej odpocznij",
        "Heal 8 HP." to
            "Leczysz 8 HP.",
        "%s gold" to
            "%s złota",
        "%s HP" to
            "%s HP",
        "%s max HP" to
            "%s maks. HP",
        "+%s Flip per fight" to
            "+%s Obrót na walkę",
        "%s die upgraded" to
            "ulepszona kość: %s",
        "%s upgraded" to
            "ulepszono: %s",
        "%s die" to
            "nowa kość: %s",
        "Luck holds. " to
            "Szczęście dopisuje. ",
        "Bad throw. " to
            "Zły rzut. ",
        "You move on." to
            "Idziesz dalej.",
        "There's my luck." to
            "Oto moje szczęście.",
        "See? Perfectly safe. This time." to
            "Widzisz? Całkiem bezpiecznie. Tym razem.",
        "Put it somewhere nasty." to
            "Wsadź to tam, gdzie zaboli.",
        "Another? No pressure." to
            "Jeszcze raz? Bez presji.",
        "I still have it. Had it. Whatever." to
            "Nadal mam to coś. Miałem. Nieważne.",
        "Oh, you're my kind of fool." to
            "O, takich głupców lubię.",
        "I'm getting hungry in here..." to
            "Zaczynam tu głodnieć...",
        "Skulls are piling up. Again?" to
            "Czaszek przybywa. Jeszcze?",
        "This is how I lost my body." to
            "Tak właśnie straciłem ciało.",
        "Bigger numbers. Bigger teeth." to
            "Większe liczby. Większe zęby.",
        "CHOMP. Sorry. Reflex." to
            "CHAPS. Wybacz. Odruch.",
        "House wins. I'm the house." to
            "Kasyno wygrywa. Ja jestem kasynem.",
        "You knew the odds." to
            "Znasz przecież szanse.",
        "Delicious. I mean: tragic." to
            "Pyszne. To znaczy: tragiczne.",
        "That one was on you." to
            "To już na twoje życzenie.",
        "NOW we're gambling!" to
            "TERAZ to jest hazard!",
        "Did you see its face?" to
            "Widać było tę minę?",
        "I felt that from in here." to
            "Poczułem to aż tutaj.",
        "Save some for the Drake." to
            "Zostaw coś na Smoka.",
        "Exact change. Lovely." to
            "Odliczona reszta. Cudnie.",
        "Right on the number!" to
            "Co do oczka!",
        "Counted it out. I approve." to
            "Wyliczone. Pochwalam.",
        "Next." to
            "Następny.",
        "He owed me money anyway." to
            "I tak wisiał mi kasę.",
        "Check his pockets." to
            "Przetrząśnij mu kieszenie.",
        "Clean table." to
            "Stół czysty.",
        "You look terrible. Guard something." to
            "Wyglądasz strasznie. Postaw jakąś obronę.",
        "Long odds. I've seen longer." to
            "Marne szanse. Bywały marniejsze.",
        "Don't you dare die holding me." to
            "Tylko nie giń, trzymając mnie.",
        "Big one. Bigger purse." to
            "Duży. Sakiewka jeszcze większa.",
        "This one cheats. Watch it." to
            "Ten oszukuje. Uważaj.",
        "The crypt. Mind your fingers, the cold takes them." to
            "Krypta. Pilnuj palców, mróz je zabiera.",
        "I can smell him. The Drake has my hands. All ten." to
            "Czuję go. Smok ma moje ręce. Wszystkie palce.",
        "The Golem. His roots remember what you did last. Don't repeat yourself." to
            "Golem. Jego korzenie pamiętają twój ostatni ruch. Nie powtarzaj się.",
        "The Warden confiscated my loaded dice. Watch yours, every other turn." to
            "Strażnik skonfiskował mi oszukane kości. Pilnuj swoich co drugą turę.",
        "That's him. He swallowed the rest of me. Don't crowd your slots, they burn." to
            "To on. Połknął resztę mnie. Nie tłocz kości w polach, bo parzy.",
        "Daily table. Everyone gets the same cards. Well, dice." to
            "Stół dnia. Wszyscy dostają te same karty. To znaczy kości.",
        "Psst. I'm Knucklebones. Flick my die: numbers join your hand. The skull bites." to
            "Psst. Jestem Kościej. Rzuć moją kością: liczby trafiają do twojej ręki. Czaszka gryzie.",
        "You again, champion? Let's make it interesting." to
            "Znowu ty, mistrzu? Zróbmy to ciekawiej.",
        "Walked away from the last table, did we?" to
            "Od ostatniego stołu się odeszło, co?",
        "Back already? The Golem sends his regards." to
            "Już z powrotem? Golem pozdrawia.",
        "The Warden got you. He gets everyone once." to
            "Strażnik cię dorwał. Każdego raz dorwie.",
        "So close last time. I could taste my own thumbs." to
            "Ostatnio było tak blisko. Czułem już smak własnych kciuków.",
        "That was quick. New rule: try not dying." to
            "Szybko poszło. Nowa zasada: spróbuj nie ginąć.",
        "Dead, and then not. Welcome to my world." to
            "Trup, a potem nie. Witaj w moim świecie.",
        "You did it. I'm owed a body. We'll discuss it next run." to
            "Udało się. Należy mi się ciało. Pogadamy w następnej wyprawie.",
        "For the record, I only bit you because you kept asking." to
            "Dla jasności: gryzłem tylko dlatego, że ciągle było o to proszone.",
        "You never once threw me. And look how that went." to
            "Ani jednego rzutu moją kością. I widzisz, jak poszło.",
        "One more throw would have done it. Probably." to
            "Jeszcze jeden rzut i by starczyło. Chyba.",
        "Again. The odds owe you one." to
            "Jeszcze raz. Los jest ci coś winien.",
        "+%s HP" to
            "+%s HP",
        "+%s CHARGE" to
            "+%s MOCY",
        "CHARGED!" to
            "NAŁADOWANE!",
        "PIERCE -%s" to
            "PRZEBICIE -%s",
        "INTERRUPTED!" to
            "PRZERWANE!",
        "THORNS -%s" to
            "CIERNIE -%s",
        "BURN %s" to
            "OGIEŃ %s",
        "+%s SHIELD" to
            "+%s TARCZY",
        "+1 FLIP" to
            "+1 OBRÓT",
        "SNAKE EYES" to
            "WĘŻOWE OCZY",
        "+%s GOLD" to
            "+%s ZŁOTA",
        "ANVIL" to
            "KOWADŁO",
        "TWIN FANGS" to
            "KŁY",
        "FULL HOUSE" to
            "PEŁNA CHATA",
        "SCORCH -%s" to
            "PARZY -%s",
        "HEAVY STRIKE -%s" to
            "POTĘŻNY CIOS -%s",
        "ENEMY +%s HP" to
            "WRÓG +%s HP",
        "PARRY! -%s" to
            "PAROWANIE! -%s",
        "DODGED" to
            "UNIK!",
        "COUNTER" to
            "KONTRA",
        "ACROBAT" to
            "AKROBATA",
        "TOO SLOW!" to
            "ZA WOLNO!",
        "BLOCKED" to
            "ZABLOKOWANE",
        "BURN" to
            "OGIEŃ",
        "OVERKILL +%s GOLD" to
            "NADMIAR +%s ZŁOTA",
        "Enemies defeated x100" to
            "Pokonani wrogowie x100",
        "Zones cleared x500" to
            "Ukończone strefy x500",
        "Damage dealt" to
            "Zadane obrażenia",
        "Best turn x10" to
            "Najlepsza tura x10",
        "Gold held" to
            "Posiadane złoto",
        "Bones risked x15" to
            "Rzuty Kościeja x15",
        "Victory and HP left" to
            "Zwycięstwo i zapas HP",
        "Dungeon cleared" to
            "Lochy zdobyte",
        "Level %s bonus" to
            "Premia za poziom %s",
        "Beat the first zone boss" to
            "Pokonaj pierwszego bossa",
        "Defeat 15 enemies" to
            "Pokonaj 15 wrogów",
        "Defeat 5 enemies" to
            "Pokonaj 5 wrogów",
        "Reach zone 2" to
            "Dotrzyj do strefy 2",
        "Parry 5 times" to
            "Sparuj 5 razy",
        "Dodge 10 times" to
            "Zrób 10 uników",
        "Land 3 Heavy Strikes" to
            "Zadaj 3 Potężne Ciosy",
        "Defeat 30 enemies" to
            "Pokonaj 30 wrogów",
        "NEW RUN" to
            "NOWA WYPRAWA",
        "UNLOCKS" to
            "ODBLOKOWANE",
        "RUN HISTORY" to
            "HISTORIA WYPRAW",
        "SETTINGS" to
            "USTAWIENIA",
        "HOW TO PLAY" to
            "JAK GRAĆ",
        "CONTINUE" to
            "KONTYNUUJ",
        "%s · Level %s · Zone %s, step %s · HP %s" to
            "%s · Poziom %s · Strefa %s, krok %s · HP %s",
        "TAP AGAIN: ABANDONS RUN" to
            "STUKNIJ: PORZUCI WYPRAWĘ",
        "DAILY RUN" to
            "WYPRAWA DNIA",
        "Today: %s" to
            "Dziś: %s",
        " · your best %s" to
            " · twój rekord dnia %s",
        " · not played yet" to
            " · jeszcze nie grane",
        " · record %s" to
            " · rekord %s",
        "CODEX" to
            "KODEKS",
        "HISTORY" to
            "HISTORIA",
        "BACK" to
            "WSTECZ",
        "RULES" to
            "ZASADY",
        "ENEMIES" to
            "WROGOWIE",
        "RELICS" to
            "RELIKTY",
        "DICE" to
            "KOŚCI",
        "Found %s of %s" to
            "Znalezione: %s z %s",
        "FACE STAMPS" to
            "PIECZĘCIE",
        "Work faces at a forge or as a fight reward." to
            "Ścianki przerobisz w kuźni albo w nagrodę za walkę.",
        "DIE: %s" to
            "KOŚĆ: %s",
        "Upgraded: %s" to
            "Ulepszona: %s",
        "Not met yet." to
            "Jeszcze nie spotkany.",
        "Boss rule: %s" to
            "Zasada bossa: %s",
        "Defeated %s" to
            "Pokonany: %s",
        "%s dmg" to
            "%s obr.",
        "speed %s" to
            "szybkość %s",
        "%s shield" to
            "tarcza %s",
        "unblockable" to
            "nie do zablokowania",
        "undodgeable" to
            "nie do uniknięcia",
        "deal %s to interrupt" to
            "zadaj %s, by przerwać",
        "heals %s" to
            "leczy %s",
        "locks a slot" to
            "blokuje pole",
        "flips a die" to
            "obraca kość",
        "steals a die" to
            "kradnie kość",
        "chills a die" to
            "mrozi kość",
        "LOCKED" to
            "ZAMKNIĘTE",
        "%s to unlock." to
            "Aby odblokować: %s.",
        "%s · %sg in shops" to
            "%s · %s zł w sklepie",
        "%s · not found yet." to
            "%s · jeszcze nie znaleziony.",
        "%s of %s earned · %s enemies defeated" to
            "Zdobyte: %s z %s · pokonani wrogowie: %s",
        "Hero: %s" to
            "Bohater: %s",
        "Relic: %s" to
            "Relikt: %s",
        "DONE" to
            "GOTOWE",
        "Difficulty level %s of %s open" to
            "Otwarty poziom trudności %s z %s",
        "Win a run on your highest level to open the next one." to
            "Wygraj na najwyższym poziomie, aby otworzyć kolejny.",
        "Runs %s · Wins %s · Furthest zone %s" to
            "Wyprawy %s · Wygrane %s · Najdalsza strefa %s",
        "Enemies defeated %s · Parries %s · Dodges %s" to
            "Wrogowie %s · Parowania %s · Uniki %s",
        "Finished runs will show up here." to
            "Tu pojawią się zakończone wyprawy.",
        "Cleared the dungeon" to
            "Lochy zdobyte",
        "Fell to %s, fight %s" to
            "Pokonał cię: %s, walka %s",
        "Abandoned at fight %s" to
            "Porzucona w walce %s",
        "%s · Level %s · %s" to
            "%s · Poziom %s · %s",
        "Score %s" to
            "Wynik %s",
        " · daily %s" to
            " · dnia %s",
        "Seed %s" to
            "Ziarno %s",
        "No relics." to
            "Brak reliktów.",
        "TAP AGAIN TO ABANDON CURRENT RUN" to
            "STUKNIJ, ABY PORZUCIĆ OBECNĄ",
        "REPLAY THIS SEED" to
            "ZAGRAJ TO ZIARNO",
        "Sound effects" to
            "Efekty dźwiękowe",
        "Dice, hits and jingles." to
            "Kości, ciosy i dżingle.",
        "Music" to
            "Muzyka",
        "Chiptune for the menu and each zone." to
            "Chiptune w menu i w każdej strefie.",
        "Knucklebones talks" to
            "Kościej gada",
        "The die has opinions." to
            "Kość ma swoje zdanie.",
        "Vibration" to
            "Wibracje",
        "Haptic ticks and thuds." to
            "Drgnięcia i uderzenia.",
        "Screen shake" to
            "Trzęsienie ekranu",
        "Shake on heavy hits." to
            "Przy mocnych ciosach.",
        "Fast animations" to
            "Szybkie animacje",
        "Turns resolve about twice as fast." to
            "Tury rozgrywają się ok. dwa razy szybciej.",
        "Unlock everything" to
            "Odblokuj wszystko",
        "All heroes, relics and levels. For testing." to
            "Wszyscy bohaterowie, relikty i poziomy. Do testów.",
        "TAP AGAIN TO ERASE EVERYTHING" to
            "STUKNIJ, ABY WSZYSTKO SKASOWAĆ",
        "RESET PROGRESS" to
            "WYCZYŚĆ POSTĘPY",
        "Erases unlocks, codex and run history. The current run and these settings stay." to
            "Kasuje odblokowania, kodeks i historię. Obecna wyprawa i ustawienia zostają.",
        "SHOP" to
            "SKLEP",
        "ELITE %s" to
            "ELITA: %s",
        "%s A bit tougher. More gold, +%s max HP, rare relic." to
            "%s Trochę twardszy. Więcej złota, +%s maks. HP, rzadki relikt.",
        "BOSS: %s" to
            "BOSS: %s",
        "Rest" to
            "Odpoczynek",
        "Heal %s HP." to
            "Leczysz %s HP.",
        "Train" to
            "Trening",
        "+1 Flip in every fight from now on." to
            "Od teraz +1 Obrót w każdej walce.",
        "Shop" to
            "Sklep",
        "Relics for sale. You have %s gold." to
            "Relikty na sprzedaż. Masz %s złota.",
        "Forge" to
            "Kuźnia",
        "Upgrade a die or a relic." to
            "Ulepsz kość albo relikt.",
        "Unknown" to
            "Nieznane",
        "Something is waiting. It may help, or it may cost you." to
            "Coś tu czeka. Może pomóc, może kosztować.",
        "Treasure" to
            "Skarb",
        "+%s gold and heal %s." to
            "+%s złota i leczysz %s.",
        "Normal" to
            "Normalny",
        "Enemies have more HP" to
            "Wrogowie mają więcej HP",
        "More HP and damage" to
            "Więcej HP i obrażeń",
        "Also no healing after fights, -1 Flip" to
            "Do tego brak leczenia po walce, -1 Obrót",
        "Also shops charge more" to
            "Do tego droższe sklepy",
        "Also bosses have more HP" to
            "Do tego bossowie mają więcej HP",
        "Also you start with less HP" to
            "Do tego mniej HP na start",
        "Also enemies raise more Shield" to
            "Do tego wrogowie mają więcej Tarczy",
        "Everything, and enemies hit harder still" to
            "Wszystko, a wrogowie biją jeszcze mocniej",
        "SEED  %s" to
            "ZIARNO  %s",
        "COPIED" to
            "SKOPIOWANE",
        "COPY" to
            "KOPIUJ",
        "%s HP. %s" to
            "%s HP. %s",
        "LEVEL %s: %s" to
            "POZIOM %s: %s",
        "Win a run to unlock the next level." to
            "Wygraj, aby odblokować kolejny poziom.",
        "Seed (blank = random)" to
            "Ziarno (puste = losowe)",
        "TAP AGAIN TO ABANDON THIS RUN" to
            "STUKNIJ, ABY PORZUCIĆ WYPRAWĘ",
        "NEW RANDOM RUN" to
            "NOWA LOSOWA WYPRAWA",
        "PLAY SEED %s" to
            "GRAJ ZIARNO %s",
        "ZONE %s: %s" to
            "STREFA %s: %s",
        "HP %s/%s · Gold %s · Seed %s" to
            "HP %s/%s · Złoto %s · Ziarno %s",
        "BACK TO THE MAP" to
            "WRÓĆ DO MAPY",
        "Tap a node to see what is there." to
            "Stuknij punkt, aby zobaczyć, co tam jest.",
        "GO" to
            "IDŹ",
        "HERO / NEW RUN" to
            "BOHATER / NOWA",
        "CLOSE MAP" to
            "ZAMKNIJ MAPĘ",
        "MAIN MENU" to
            "MENU GŁÓWNE",
        "NEW DIE: %s" to
            "NOWA KOŚĆ: %s",
        "UPGRADE DIE: %s" to
            "ULEPSZ KOŚĆ: %s",
        "UPGRADE %s" to
            "ULEPSZ: %s",
        "ANVIL: %s" to
            "KOWADŁO: %s",
        "CHOOSE A REWARD" to
            "WYBIERZ NAGRODĘ",
        "THE FORGE" to
            "KUŹNIA",
        "Work one die face, or upgrade a die or relic." to
            "Przerób ściankę albo ulepsz kość lub relikt.",
        "GOLD %s · HP %s/%s" to
            "ZŁOTO %s · HP %s/%s",
        "EMPTY" to
            "PUSTO",
        "%sg" to
            "%s zł",
        "REROLL SHOP · %sg" to
            "NOWY TOWAR · %s zł",
        "LEAVE SHOP" to
            "WYJDŹ ZE SKLEPU",
        "YOUR RELICS" to
            "TWOJE RELIKTY",
        "YOUR DICE" to
            "TWOJE KOŚCI",
        "BACK TO THE FIGHT" to
            "WRÓĆ DO WALKI",
        "YOU'RE READY" to
            "GOTOWE!",
        "A run is three zones, each ending in a boss. Win fights to pick new dice and relics.\n\nIn a real fight Knucklebones, the talking die, offers an extra die for the turn. Roll a skull and it bites.\n\nThe ? button in a fight has every rule." to
            "Wyprawa to trzy strefy, a każdą kończy boss. Za wygrane walki wybierasz nowe kości i relikty.\n\nW prawdziwej walce Kościej, gadająca kość, proponuje dodatkową kość na turę. Wypadnie czaszka, to ugryzie.\n\nPod przyciskiem ? w walce są wszystkie zasady.",
        "START A RUN" to
            "ROZPOCZNIJ WYPRAWĘ",
        "MENU" to
            "MENU",
        "COMBOS" to
            "UKŁADY",
        "Two dice in one slot. Pair: 3+3. Run: 3+4." to
            "Dwie kości w jednym polu. Para: 3+3. Seria: 3+4.",
        "Pair pierces Shield · Run +%s damage" to
            "Para przebija Tarczę · Seria +%s obrażeń",
        "Pair heals %s · Run +1 Flip" to
            "Para leczy %s · Seria +1 Obrót",
        "Pair +%s%% dodge" to
            "Para +%s%% uniku",
        "Pair +%s · Run +%s" to
            "Para +%s · Seria +%s",
        "Parry: Guard dice (plus Stone bonus) equal the hit. Dodge: (Evade total − speed) × %s%%. Flip: turns a tray die to its opposite face. A full Charge meter stuns, though never twice in a row. Knucklebones: a number on his die joins your hand for one turn; a skull bites. Each throw adds a skull until the next fight or bite." to
            "Parowanie: kości w Obronie (plus premia Kamienia) równe ciosowi. Unik: (suma Uniku − szybkość) × %s%%. Obrót: odwraca kość na przeciwną ściankę. Pełny licznik Mocy ogłusza, ale nigdy dwa razy z rzędu. Kościej: liczba z jego kości trafia do ręki na jedną turę, czaszka gryzie. Każdy rzut dodaje czaszkę aż do nowej walki lub ugryzienia.",
        "Flick or drag each die into a slot. ATTACK hurts, GUARD blocks. Then END TURN." to
            "Przeciągnij lub pstryknij kości w pola. ATAK rani, OBRONA blokuje. Potem KONIEC TURY.",
        "Two dice in one slot make combos: a PAIR (3+3) or a RUN (3+4)." to
            "Dwie kości w polu tworzą układ: PARĘ (3+3) albo SERIĘ (3+4).",
        "The enemy shows its next hit. GUARD exactly that number to PARRY it back." to
            "Wróg pokazuje następny cios. Ustaw w OBRONIE dokładnie tyle, aby go SPAROWAĆ.",
        "TUTORIAL · %s/%s" to
            "SAMOUCZEK · %s/%s",
        "ZONE %s · STEP %s/%s" to
            "STREFA %s · KROK %s/%s",
        "SKIP" to
            "POMIŃ",
        "GOLD: %s" to
            "ZŁOTO: %s",
        "MAP" to
            "MAPA",
        "PARRY ready" to
            "PAROWANIE gotowe",
        "%s%% dodge, else take %s" to
            "%s%% uniku, inaczej -%s",
        "You take %s" to
            "Otrzymasz %s",
        "You take no damage" to
            "Nie otrzymasz obrażeń",
        "KILLS" to
            "ZABIJA",
        "deal %s" to
            "zadasz %s",
        "+%s gold" to
            "+%s złota",
        "burn %s" to
            "ogień %s",
        "BOSS" to
            "BOSS",
        "ZONE %s" to
            "STREFA %s",
        "HP %s / %s" to
            "HP %s / %s",
        "HP %s → LETHAL" to
            "HP %s → ŚMIERĆ",
        "HEAVY STRIKE READY" to
            "POTĘŻNY CIOS GOTOWY",
        "WILL INTERRUPT" to
            "PRZERWIESZ",
        "INTERRUPT: %s / %s" to
            "PRZERWIJ: %s / %s",
        "or it heals %s" to
            "albo uleczy %s",
        "UNBLOCKABLE" to
            "BEZ BLOKU",
        "NO DODGE" to
            "BEZ UNIKU",
        "SPEED %s" to
            "SZYBKOŚĆ %s",
        "LOCKS %s" to
            "BLOKUJE: %s",
        "FLIPS A DIE" to
            "OBRACA KOŚĆ",
        "STEALS A DIE" to
            "KRADNIE KOŚĆ",
        "CHILLS A DIE" to
            "MROZI KOŚĆ",
        "winds up" to
            "bierze zamach",
        "%s unblockable" to
            "%s bez bloku",
        "%s, no dodge" to
            "%s, bez uniku",
        "Next: %s · %s" to
            "Dalej: %s · %s",
        "ELITE" to
            "ELITA",
        "BURNING %s" to
            "PŁONIE %s",
        "DUNGEON CLEARED" to
            "LOCHY ZDOBYTE",
        "YOU FELL" to
            "PORAŻKA",
        "Level %s conquered." to
            "Poziom %s zdobyty.",
        "To %s · zone %s, step %s" to
            "%s · strefa %s, krok %s",
        "It had only %s HP left!" to
            "Zostało mu tylko %s HP!",
        "DAILY RUN %s" to
            "WYPRAWA DNIA %s",
        "NEW BEST!" to
            "NOWY REKORD!",
        "%s short of your best, %s" to
            "Do rekordu brakło %s (%s)",
        "%s turns · best turn %s damage · %s relics" to
            "Tury: %s · najlepsza: %s obr. · relikty: %s",
        "UNLOCKED: %s" to
            "ODBLOKOWANO: %s",
        "SEED COPIED" to
            "ZIARNO SKOPIOWANE",
        "COPY SEED %s" to
            "KOPIUJ ZIARNO %s",
        "KEEP GOING · ENDLESS" to
            "GRAJ DALEJ · BEZ KOŃCA",
        "TRY LEVEL %s" to
            "SPRÓBUJ POZIOMU %s",
        "PLAY AGAIN" to
            "ZAGRAJ PONOWNIE",
        "CHANGE HERO" to
            "ZMIEŃ BOHATERA",
        "NEXT UNLOCK: %s (%s/%s)" to
            "NASTĘPNE: %s (%s/%s)",
        "BITTEN. Next turn." to
            "UGRYZIONE. Za turę.",
        "THROW THE BONE" to
            "RZUĆ KOŚCIĄ",
        "NOT ENOUGH BLOOD" to
            "ZA MAŁO KRWI",
        "BONES SPENT" to
            "KONIEC RZUTÓW",
        "Skull bites %s HP" to
            "Czaszka gryzie: %s HP",
        " · numbers +%s" to
            " · liczby +%s",
        "%s IN 6..." to
            "%s NA 6...",
        "SNAP! -%s HP" to
            "CHAPS! -%s HP",
        "+%s DIE" to
            "+KOŚĆ %s",
        "This turn's bones are gone." to
            "Kości z tej tury przepadły.",
        "Place it. The die grows hungrier." to
            "Połóż ją. Kościej głodnieje.",
        "Place it, you lunatic." to
            "Połóż ją, wariacie.",
        "ATTACK" to
            "ATAK",
        "GUARD" to
            "OBRONA",
        "EVADE" to
            "UNIK",
        "CHARGE" to
            "MOC",
        "PIERCE" to
            "PRZEBICIE",
        "RUN +%s" to
            "SERIA +%s",
        "HEAL %s" to
            "LECZY %s",
        "HEXED" to
            "UROK",
        "PARRY!" to
            "PARUJE!",
        "OF %s" to
            "Z %s",
        "STOLEN" to
            "SKRADZIONA",
        "REROLL" to
            "PRZERZUT",
        "%s left" to
            "zostało %s",
        "FLIP" to
            "OBRÓT",
        "END TURN" to
            "KONIEC TURY",
        "%s DIE" to
            "%s",
        "replaces\n%s" to
            "zastąpi:\n%s",
        "Tap a face." to
            "Stuknij ściankę.",
        "STRIKE" to
            "UDERZ",
        "tap to close" to
            "stuknij, aby zamknąć",
        "HP %s/%s · GOLD %s" to
            "HP %s/%s · ZŁOTO %s",
        "PARRY" to
            "PAROWANIE",
        "PAIR" to
            "PARA",
        "FLIP AND REROLL" to
            "OBRÓT I PRZERZUT",
        "HEAVY STRIKE" to
            "POTĘŻNY CIOS",
        "Drag or flick both dice into ATTACK, then press END TURN. The number on the card is your damage." to
            "Przeciągnij lub pstryknij obie kości w ATAK i naciśnij KONIEC TURY. Liczba na karcie to twoje obrażenia.",
        "Put both dice into ATTACK first." to
            "Najpierw włóż obie kości w ATAK.",
        "The enemy shows its next hit at the top: 9. GUARD soaks damage. Put both dice there." to
            "U góry widać następny cios wroga: 9. OBRONA pochłania obrażenia. Włóż tam obie kości.",
        "Put both dice into GUARD." to
            "Włóż obie kości w OBRONĘ.",
        "Make GUARD exactly 7, the same as the hit. You take nothing and throw half of it back." to
            "Ustaw w OBRONIE dokładnie 7, tyle co cios. Nic nie tracisz, a połowa wraca do wroga.",
        "GUARD has to add up to exactly 7. Tap a die in a slot to take it back." to
            "OBRONA musi dawać dokładnie 7. Stuknij kość w polu, aby ją zabrać.",
        "It raised a shield. Two equal dice in ATTACK are a PAIR and go straight through it." to
            "Wróg ma tarczę. Dwie równe kości w ATAKU to PARA i przebijają ją na wylot.",
        "Put the two matching dice into ATTACK." to
            "Włóż dwie jednakowe kości w ATAK.",
        "A slow, heavy hit. Each EVADE point above its SPEED is a 10% chance to dodge. Put the 6 there." to
            "Wolny, mocny cios. Każdy punkt UNIKU ponad jego SZYBKOŚĆ to 10% szansy. Włóż tam 6.",
        "Put the 6 into EVADE." to
            "Włóż 6 w UNIK.",
        "Tap the 1, then FLIP: it turns to the opposite face, a 6. REROLL throws every die left in the tray." to
            "Stuknij 1, potem OBRÓT: kość pokaże przeciwną ściankę, czyli 6. PRZERZUT rzuca wszystkimi kośćmi z tacy.",
        "Tap a die, then press FLIP." to
            "Stuknij kość, potem naciśnij OBRÓT.",
        "CHARGE fills a meter. At 20 the enemy is stunned for a turn. Fill it now." to
            "MOC napełnia licznik. Przy 20 wróg jest ogłuszony na turę. Napełnij go teraz.",
        "Put dice into CHARGE until the meter reaches 20." to
            "Wkładaj kości w MOC, aż licznik dojdzie do 20.",
        "Stunned! It cannot act, and a free heavy strike lands. Finish it off." to
            "Ogłuszony! Nie może nic zrobić, a ty zadajesz darmowy Potężny Cios. Dobij go.",
        "Put enough into ATTACK to kill it." to
            "Włóż w ATAK tyle, żeby go zabić.",
        "Language" to
            "Język",
        "Auto follows your phone." to
            "Auto: jak w telefonie.",
    )
}
