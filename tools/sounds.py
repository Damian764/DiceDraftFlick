#!/usr/bin/env python3
"""Synthesises the chiptune sound effects and music into res/raw.

Run from the repository root:  python3 tools/sounds.py
Everything is generated from scratch, so there is nothing to license.
"""
import math
import os
import random
import wave

RATE = 22050
OUT = "app/src/main/res/raw"
rng = random.Random(7)


def note(name):
    """'A4' -> Hz; '#' for sharps."""
    steps = {"C": -9, "D": -7, "E": -5, "F": -4, "G": -2, "A": 0, "B": 2}
    semitone = steps[name[0]] + (1 if "#" in name else 0) + 12 * (int(name[-1]) - 4)
    return 440.0 * 2 ** (semitone / 12)


def osc(kind, phase):
    p = phase % 1.0
    if kind == "square":
        return 1.0 if p < 0.5 else -1.0
    if kind == "pulse":
        return 1.0 if p < 0.25 else -1.0
    if kind == "tri":
        return 4 * abs(p - 0.5) - 1
    return math.sin(2 * math.pi * p)


def tone(dur, freq, kind="square", vol=0.5, end=None, attack=0.004, decay=1.0, vibrato=0.0):
    """A note that can slide to [end] and fades with an exponent of [decay]."""
    n = int(dur * RATE)
    out, phase = [], 0.0
    for i in range(n):
        t = i / n
        f = freq if end is None else freq * (end / freq) ** t
        f *= 1 + vibrato * math.sin(2 * math.pi * 6 * i / RATE)
        phase += f / RATE
        env = min(1.0, i / (attack * RATE + 1)) * (1 - t) ** decay
        out.append(osc(kind, phase) * env * vol)
    return out


def noise(dur, vol=0.5, decay=2.0, smooth=0.0, hold=1):
    """Filtered noise: [smooth] dulls it, [hold] makes it crunchier."""
    n = int(dur * RATE)
    out, value, raw = [], 0.0, 0.0
    for i in range(n):
        if i % hold == 0:
            raw = rng.uniform(-1, 1)
        value = value * smooth + raw * (1 - smooth)
        out.append(value * (1 - i / n) ** decay * vol)
    return out


def mix(*parts):
    """Each part is (start seconds, samples)."""
    length = max(int(at * RATE) + len(s) for at, s in parts)
    out = [0.0] * length
    for at, samples in parts:
        start = int(at * RATE)
        for i, v in enumerate(samples):
            out[start + i] += v
    return out


def save(name, samples, gain=1.0):
    os.makedirs(OUT, exist_ok=True)
    peak = max(1.0, max(abs(v) for v in samples) * gain)
    # 8-bit keeps the APK small and suits the style.
    data = bytes(int(128 + max(-1.0, min(1.0, v * gain / peak)) * 127) for v in samples)
    with wave.open(f"{OUT}/{name}.wav", "wb") as f:
        f.setnchannels(1)
        f.setsampwidth(1)
        f.setframerate(RATE)
        f.writeframes(data)


def effects():
    save("sfx_click", tone(0.05, 660, "square", 0.3, end=990))
    save("sfx_pick", tone(0.06, 440, "tri", 0.6, end=660))
    save("sfx_place", mix((0, noise(0.04, 0.5, 3)), (0, tone(0.09, 220, "tri", 0.8, end=110))))
    save("sfx_reject", mix((0, tone(0.08, 160, "square", 0.3)), (0.09, tone(0.12, 120, "square", 0.3))))
    # A handful of little knocks, like dice on felt.
    save("sfx_roll", mix(*[
        (i * 0.045 + rng.uniform(0, 0.02), mix((0, noise(0.035, 0.6, 3, 0.45)), (0, tone(0.03, rng.uniform(250, 520), "tri", 0.5))))
        for i in range(8)
    ]))
    save("sfx_hit", mix((0, noise(0.12, 0.6, 2.5, 0.3, 2)), (0, tone(0.14, 330, "square", 0.4, end=90))))
    save("sfx_heavy", mix(
        (0, noise(0.35, 0.8, 1.8, 0.6, 3)), (0, tone(0.4, 140, "square", 0.5, end=35)),
        (0.02, tone(0.25, 70, "tri", 0.9, end=30)),
    ))
    save("sfx_hurt", mix((0, tone(0.22, 260, "pulse", 0.5, end=65)), (0, noise(0.15, 0.5, 2, 0.5, 4))))
    save("sfx_block", mix((0, noise(0.05, 0.4, 3)), (0, tone(0.16, note("E5"), "tri", 0.6, decay=2)), (0, tone(0.16, note("B5"), "tri", 0.3, decay=3))))
    save("sfx_parry", mix((0, noise(0.04, 0.6, 2)), (0, tone(0.35, note("A5"), "pulse", 0.3, decay=2)), (0.05, tone(0.35, note("E6"), "pulse", 0.3, decay=2))))
    save("sfx_dodge", noise(0.18, 0.5, 1.2, 0.85))
    save("sfx_heal", mix(*[(i * 0.06, tone(0.14, note(n), "tri", 0.5)) for i, n in enumerate(["C5", "E5", "G5", "C6"])]))
    save("sfx_coin", mix((0, tone(0.07, note("B5"), "square", 0.3)), (0.06, tone(0.2, note("E6"), "square", 0.3, decay=2))))
    save("sfx_charge", tone(0.22, 200, "pulse", 0.35, end=900, decay=0.4))
    save("sfx_stun", mix((0, tone(0.5, 880, "pulse", 0.3, end=220, vibrato=0.08)), (0, noise(0.2, 0.3, 2))))
    save("sfx_combo", mix(*[(i * 0.045, tone(0.1, note(n), "pulse", 0.3)) for i, n in enumerate(["E5", "G#5", "B5"])]))
    save("sfx_flip", mix((0, noise(0.08, 0.3, 1, 0.7)), (0, tone(0.12, 300, "tri", 0.6, end=700))))
    save("sfx_death", mix((0, noise(0.6, 0.7, 1.4, 0.5, 5)), (0, tone(0.55, 400, "square", 0.35, end=40))))
    save("sfx_win", mix(*[
        (at, tone(d, note(n), "pulse", 0.35, decay=0.8))
        for at, d, n in [(0, .14, "C5"), (.13, .14, "E5"), (.26, .14, "G5"), (.39, .5, "C6"), (.39, .5, "E5")]
    ]))
    save("sfx_lose", mix(*[
        (at, tone(d, note(n), "tri", 0.6, decay=0.7))
        for at, d, n in [(0, .3, "E4"), (.28, .3, "D#4"), (.56, .3, "D4"), (.84, .9, "C#4")]
    ]))
    save("sfx_boss", mix(
        (0, tone(0.9, 55, "square", 0.5, vibrato=0.04, decay=0.5)), (0, noise(0.9, 0.35, 1, 0.9)),
        (0.25, tone(0.6, 82, "square", 0.4, decay=0.6)),
    ))


def knucklebones():
    # Dry bones shaken in a fist.
    save("sfx_rattle", mix(*[
        (i * 0.05 + rng.uniform(0, 0.025), mix((0, noise(0.025, 0.5, 3, 0.15)), (0, tone(0.03, rng.uniform(700, 1500), "tri", 0.4))))
        for i in range(12)
    ]))
    # Jaws: a crunch, then something low and pleased.
    save("sfx_bite", mix(
        (0, noise(0.09, 0.9, 1.5, 0.2, 5)), (0.1, noise(0.14, 0.8, 2, 0.4, 7)),
        (0.12, tone(0.45, 150, "square", 0.45, end=45, vibrato=0.1)),
    ))
    save("sfx_talk", tone(0.045, 190, "pulse", 0.35, end=150, decay=0.6))


def track(name, bpm, chords, lead, drums=True, bars_per_chord=1, lead_kind="pulse", vol=0.55):
    """A loop: bass and arpeggio follow [chords], [lead] is one note (or '.') per half beat."""
    beat = 60 / bpm
    total = len(chords) * bars_per_chord * 4 * beat
    out = [0.0] * int(total * RATE)

    def put(at, samples):
        start = int(at * RATE)
        for i, v in enumerate(samples):
            out[(start + i) % len(out)] += v  # tails wrap round, so the loop is seamless

    for c, chord in enumerate(chords):
        root, third, fifth = chord
        base = c * bars_per_chord * 4 * beat
        for b in range(bars_per_chord * 4):
            at = base + b * beat
            put(at, tone(beat * 0.9, note(root) / 2, "tri", 0.55, decay=0.6))
            for k, n in enumerate([root, third, fifth, third]):
                put(at + k * beat / 4, tone(beat / 4, note(n), "square", 0.07, decay=1.5))
            if drums:
                if b % 2 == 0:
                    put(at, tone(0.11, 130, "tri", 0.55, end=40))
                else:
                    put(at, noise(0.09, 0.22, 2.5, 0.2))
                put(at + beat / 2, noise(0.03, 0.1, 2))
    for i, n in enumerate(lead):
        if n != ".":
            put(i * beat / 2, tone(beat * 0.8, note(n), lead_kind, 0.16, decay=1.1, vibrato=0.006))
    save(name, out, vol)


def music():
    Am, F, C, G = ("A3", "C4", "E4"), ("F3", "A3", "C4"), ("C4", "E4", "G4"), ("G3", "B3", "D4")
    Dm, E, Em, Bb = ("D4", "F4", "A4"), ("E3", "G#3", "B3"), ("E3", "G3", "B3"), ("A#3", "D4", "F4")
    s = str.split
    track("music_menu", 84, [Am, F, C, G] * 2, s(
        "E5 . . . C5 . . . A4 . . . C5 . . . E5 . . . G5 . . . D5 . . . . . . . "
        "E5 . . . A5 . . . F5 . . . E5 . D5 . C5 . . . E5 . . . D5 . B4 . . . . ."), drums=False, lead_kind="tri")
    track("music_zone1", 112, [Am, Am, F, G, Am, Am, Dm, E], s(
        "A4 . C5 E5 . D5 C5 . A4 . . . E4 . G4 . F4 . A4 C5 . A4 . . G4 . B4 D5 . B4 . . "
        "A4 . C5 E5 . G5 E5 . A5 . . . G5 . E5 . F5 . D5 A4 . D5 F5 . E5 . . . G#4 . B4 ."))
    track("music_zone2", 96, [Em, C, Am, ("B3", "D#4", "F#4")] * 2, s(
        "B4 . . . G5 . F#5 . E5 . . . C5 . . . C5 . . . A4 . B4 . D#5 . . . F#5 . . . "
        "G5 . . . E5 . B4 . C5 . . . G5 . . . A5 . . . E5 . C5 . B4 . . . . . . ."), lead_kind="tri")
    track("music_zone3", 132, [Dm, Dm, Bb, E, Dm, Bb, C, E], s(
        "D5 D5 . F5 . D5 . A4 D5 D5 . F5 . G5 . A5 A#5 . A5 . F5 . D5 . E5 . . G#5 . B5 . . "
        "D5 . A5 . F5 . D5 . A#4 . D5 . F5 . A#5 . C6 . G5 . E5 . C5 . B4 . E5 . G#5 . B4 ."))
    track("music_boss", 148, [Am, Bb, Am, E] * 2, s(
        "A4 A4 . A4 C5 . A4 . A#4 A#4 . A#4 D5 . F5 . E5 . C5 . A4 . E5 . G#4 . B4 . D5 . E5 . "
        "A5 . . G5 . E5 . . F5 . . D5 . A#4 . . A4 C5 E5 A5 . E5 C5 . B4 . D5 . G#5 . B5 ."))


if __name__ == "__main__":
    effects()
    knucklebones()
    music()
    for f in sorted(os.listdir(OUT)):
        with wave.open(f"{OUT}/{f}") as w:
            frames = w.readframes(w.getnframes())
        peak = max(abs(b - 128) for b in frames) / 127
        rms = math.sqrt(sum((b - 128) ** 2 for b in frames) / len(frames)) / 127
        print(f"{f:20s} {w.getnframes() / RATE:6.2f}s peak {peak:.2f} rms {rms:.2f} {os.path.getsize(OUT + '/' + f) // 1024} KB")
