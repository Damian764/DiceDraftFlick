#!/usr/bin/env python3
"""Turns the simulator's tallies into win rates and the effect of each choice.

    python3 tools/sim/report.py sim.tsv
"""
import math
import sys
from collections import defaultdict

rows = [line.rstrip("\n").split("\t") for line in open(sys.argv[1])]
print("games", rows[0][1])
data = {r[0]: (int(r[1]), int(r[2])) for r in rows[1:]}


def pct(games, wins):
    return 100 * wins / games if games else 0.0


print("\nWin rate by level and hero (good bot / average bot)")
for level in range(9):
    cells = []
    for hero in ("KNIGHT", "ROGUE", "BERSERKER"):
        good = data.get(f"rate:{level}:{hero}:good", (0, 0))
        casual = data.get(f"rate:{level}:{hero}:casual", (0, 0))
        safe = [data.get(f"rateBone:{level}:{hero}:good:{h}", (0, 0)) for h in (0, 1)]
        g, w = sum(s[0] for s in safe), sum(s[1] for s in safe)
        cells.append(f"{hero} {pct(*good):4.1f} (careful with bones {pct(g, w):4.1f}) / {pct(*casual):4.1f}")
    print(f"  L{level}  " + " | ".join(cells))

print("\nKnucklebones: win rate by the most skulls the bot will throw at (level 0)")
for skill in ("good", "casual"):
    print(f"  {skill:6s}", "  ".join(f"{h}:{pct(*data.get(f'bone:{skill}:{h}', (0, 0))):4.1f}" for h in range(5)))
for hero in ("KNIGHT", "ROGUE", "BERSERKER"):
    print(f"  {hero:9s}", "  ".join(f"{h}:{pct(*data.get(f'boneHero:{hero}:{h}', (0, 0))):4.1f}" for h in range(5)))

print("\nElites (level 0): fought vs avoided")
for skill in ("good", "casual"):
    print(f"  {skill:6s} {pct(*data.get(f'elite:{skill}:true', (0, 0))):4.1f} vs {pct(*data.get(f'elite:{skill}:false', (0, 0))):4.1f}")

print("\nWhere runs end, good bot, level 0")
ends = sorted(((v[0], k) for k, v in data.items() if k.startswith("death:0:good:")), reverse=True)
total = sum(e[0] for e in ends)
for n, key in ends[:10]:
    zone, row = key.split(":")[3:5]
    print(f"  zone {int(zone) + 1} step {int(row) + 1}: {100 * n / total:4.1f}%")
print("Killers")
ends = sorted(((v[0], k) for k, v in data.items() if k.startswith("killer:0:good:")), reverse=True)
print("  " + ", ".join(f"{k.split(':')[3]} {100 * n / total:.1f}%" for n, k in ends))

# Effect of a pick: win rate when taken minus when offered and passed over, within the same skill and hero.
effects = defaultdict(lambda: [0.0, 0.0, 0])
for key, (games, wins) in data.items():
    if not key.startswith("took:"):
        continue
    option, skill, hero = key[5:].rsplit(":", 2)
    pg, pw = data.get(f"passed:{option}:{skill}:{hero}", (0, 0))
    if not pg or not games:
        continue
    p1, p0 = wins / games, pw / pg
    variance = p1 * (1 - p1) / games + p0 * (1 - p0) / pg
    if variance <= 0:
        continue
    weight = 1 / variance
    e = effects[option]
    e[0] += weight * (p1 - p0)
    e[1] += weight
    e[2] += games
print("\nWin-rate change from taking an option (percentage points, +/- 95%)")
for kind in ("relic", "die", "anvil", "upgradeDie", "upgradeRelic", "event"):
    found = sorted(
        ((100 * e[0] / e[1], 196 / math.sqrt(e[1]), e[2], k) for k, e in effects.items() if k.startswith(kind + ":")),
        reverse=True,
    )
    print(f" {kind}")
    for delta, error, n, k in found:
        print(f"   {k.split(':', 1)[1]:24s} {delta:+5.1f} +/-{error:4.1f}  (taken {n})")
