"""The long sound that lies under a creature's short ones (Rowen 2026-12-23: "longer ambient sounds that get layered over
others for some of these creatures"), for mob-sounds.py: entity.<creature>.bed, looped by client/LongSounds.

Only for those with something going on in them all the time: a furnace in a chest, water in a belly, wind in a wing, a hum
in a stone. A small dry animal has none; its short sounds and the quiet between them suit it. Which have one, how far it
carries and how it follows their moving is sound/LongTable.java; the two must name the same creatures.

A bed is a texture woven from short grains of recordings, taken from all over them, so nothing in it comes round before
the whole loop does, and over it a few small things that happen now and then. The end runs into the start with no seam.
Each creature keeps one of the takes for life.
"""
import re
import subprocess
from functools import lru_cache
from pathlib import Path

import numpy as np

from small_sounds import p, part
from sound_samples import SOURCES, bell, hit, hits, key
from sound_synth import SR, eq, highpass, lowpass, mix, n_of, unit, wander

TABLE = Path(__file__).resolve().parent.parent / "src/main/java/io/github/rowena151/endoverhaul/sound/LongTable.java"
TAKES = 2
HEADROOM = 7  # stored this much louder than it plays, so the quiet file keeps its detail; sounds.json turns it down
LONG = {}


def reach():
    """Blocks each creature's long sound carries, from the Java table."""
    return {m[1]: int(m[2]) for m in re.finditer(r'bed\("(\w+)", (\d+),', TABLE.read_text())}


@lru_cache(maxsize=None)
def raw(name):
    """A recording untouched: sound_samples.recording() takes steady hiss out, and wind is steady hiss."""
    out = subprocess.run(["ffmpeg", "-v", "error", "-i", str(SOURCES / f"{name}.ogg"), "-f", "f32le", "-ac", "1", "-ar", str(SR), "-"], capture_output=True, check=True)
    x = np.frombuffer(out.stdout, np.float32).astype(float)
    return highpass(x - x.mean(), 30)


def weave(R, name, n, pitch=1.0, grain=1.6, even=0.7, back=False):
    """n samples of a recording's texture: grains from all over it, each fading into the next. even: how far its loud and
    quiet stretches are evened out, 0 (as recorded) to 1 (flat)."""
    x = raw(name)
    x = x[n_of(0.03) : -n_of(0.03)]
    if back:
        x = x[::-1]
    x = np.interp(np.arange(0, len(x) - 1, pitch), np.arange(len(x)), x if pitch <= 1 else lowpass(x, 0.4 * SR / pitch, 4))
    g = min(n_of(grain), len(x) // 2 * 2)
    hop, window = g // 2, np.sin(np.linspace(0, np.pi, g))  # sine windows at half steps keep the power the same
    out, last = np.zeros(n + 2 * g), -g
    level = np.sqrt((x**2).mean())
    for at in range(0, n + g, hop):
        for _ in range(12):  # not the place it has just been
            start = int(R.integers(0, len(x) - g + 1))
            if abs(start - last) > hop or len(x) < 2 * g:
                break
        last = start
        piece = x[start : start + g]
        out[at : at + g] += piece * window / (np.sqrt((piece**2).mean()) + 0.08 * level) ** even
    return unit(out[hop : hop + n])


def heard(x):
    """Levels of its tenths of a second, in dB as the ear weighs them (A-weighting): half of these are low rumbles."""
    y = eq(x, lambda f: 1.259 * 12194**2 * f**4 / ((f**2 + 20.6**2) * np.sqrt((f**2 + 107.7**2) * (f**2 + 737.9**2)) * (f**2 + 12194**2)))
    k = max(1, len(y) // 4410)
    return 10 * np.log10(np.array([(c**2).mean() for c in np.array_split(y, k)]) + 1e-12)


def swell(R, n, rate=0.15, deep=0.5):
    """Slow breathing of the level, never still and never regular."""
    return 1 - deep / 2 + deep / 2 * wander(R, n, rate)


def long(mob, db, secs, ground, *now_and_then):
    """ground(R, n): the texture. now_and_then: (seconds between two, gain, fn(R, i)). db: how loud it is most
    of the time (heard()). By that measure the biomes' beds are at -48 to -60 and the creatures' short sounds at -26 to -40."""

    def fn(R, v):
        n, fade = n_of(secs), n_of(1.5)
        x = ground(R, n + fade)
        up = np.sin(np.linspace(0, np.pi / 2, fade))
        y = x[:n].copy()
        y[:fade] = y[:fade] * up + x[n:] * up[::-1]  # what comes after the end fades into the start
        y = unit(y)
        most = np.median(heard(y)) + 9  # what happens now and then stays in the cloth, it doesn't jump out of it
        for every, gain, thing in now_and_then:
            count = max(1, round(secs / every))
            for i in range(count):
                s = unit(thing(R, i + v * count))
                s *= min(gain, 10 ** ((most - heard(s).max()) / 20)) * R.uniform(0.7, 1)
                at = int((i + R.uniform(0.15, 0.85)) / count * n)
                y[(at + np.arange(len(s))) % n] += s  # one near the end rings on into the start
        return y

    LONG[f"{mob}.bed"] = (db, TAKES, fn)


def halved(x):
    """The loop at half the sample rate, and that rate: the game keeps it whole in memory, and there is nothing up there."""
    n = len(x) // 2
    return np.fft.irfft(np.fft.rfft(x)[: n // 2 + 1], n) / 2, SR // 2


def loop(x, target):
    """To its level and to clean ends, without a cut or a fade: finish() would spoil the seam."""
    X = np.fft.rfft(x)  # round the whole loop, so the filter joins up too
    f = np.fft.rfftfreq(len(x), 1 / SR)
    x = np.fft.irfft(X * (f**4 / (f**4 + 38**4)) / (1 + (f / 9500) ** 8), len(x))
    levels = heard(x)
    down = np.minimum(1, 10 ** ((np.median(levels) + 11 - levels) / 20))  # no one moment jumps out of it
    down = np.minimum(np.minimum(down, np.roll(down, 1)), np.roll(down, -1))
    at = (np.arange(-1, len(down) + 1) + 0.5) / len(down) * len(x)
    x = x * np.interp(np.arange(len(x)), at, np.concatenate([down[-1:], down, down[:1]]))
    x = x * 10 ** ((target - np.median(heard(x))) / 20)
    over = np.abs(x) > 0.6
    x[over] = np.sign(x[over]) * (0.6 + 0.32 * np.tanh((np.abs(x[over]) - 0.6) / 0.32))
    return x


# ---------------------------------------------------------------- dragons and their like

long("cluster_dragon", -36, 20,  # a furnace behind the ribs, and the chain settling on it
     lambda R, n: 1.0 * lowpass(weave(R, "purr_b", n, 0.32, 2.5), 420) * swell(R, n, 0.25, 0.6) + 0.8 * lowpass(weave(R, "thunder_low", n, 0.8, 2.5), 260) + 0.22 * lowpass(weave(R, "fire_camp", n, 0.5), 1500) * swell(R, n, 0.3, 0.9),
     (6, 0.7, lambda R, i: part(R, i, "rock_bag", 0.9, 0.45 * p(R), fade=(0.3, 0.7))),
     (8, 0.45, lambda R, i: part(R, i, "chain_ground", 0.8, 0.5 * p(R), fade=(0.2, 0.7))))
long("wild_dragon", -37, 20,  # wind in the tears of its wing
     lambda R, n: 1.0 * lowpass(weave(R, "purr_b", n, 0.38, 2.2), 520) * swell(R, n, 0.3, 0.8) + 0.5 * lowpass(weave(R, "air_desert", n, 0.8, 2.5), 1100) * swell(R, n, 0.2, 1),
     (5, 0.55, lambda R, i: part(R, i, "cloth_flap", 0.8, 0.5 * p(R), fade=(0.2, 0.6))),
     (9, 0.4, lambda R, i: part(R, i, "tree_creak", 0.9, 0.5 * p(R), fade=(0.2, 0.7))))
long("sky_dragon", -37, 20,  # weather in its feathers, and a storm a long way behind it
     lambda R, n: 1.0 * lowpass(weave(R, "gale", n, 0.65, 2.0), 1300) * swell(R, n, 0.25, 0.9) + 0.7 * lowpass(weave(R, "thunder_far", n, 0.8, 3), 400),
     (4, 0.45, lambda R, i: part(R, i, "velvet_bag", 0.8, 0.8 * p(R), fade=(0.2, 0.6))))
long("young_dragon", -44, 14,  # a kettle not yet boiling
     lambda R, n: lowpass(weave(R, "purr_b", n, 0.75, 1.6), 900) * swell(R, n, 0.4, 0.8) + 0.18 * weave(R, "fire_camp", n, 1.0) * swell(R, n, 0.4, 1),
     (6, 0.4, lambda R, i: part(R, i, "purr", 0.8, 0.9 * p(R), fade=(0.2, 0.5))))
long("wyrm", -43, 16,  # sand running off its plates
     lambda R, n: lowpass(weave(R, "rainstick", n, 0.55, 1.4), 2300) * swell(R, n, 0.35, 0.9) + 0.6 * lowpass(weave(R, "purr", n, 0.5, 2), 500),
     (5, 0.6, lambda R, i: part(R, i, "sandpaper", 1.0, 0.45 * p(R), fade=(0.4, 0.8))))
long("elder_wyrm", -37, 20,  # a hillside that breathes
     lambda R, n: 1.0 * lowpass(weave(R, "purr", n, 0.3, 3), 380) * swell(R, n, 0.2, 0.7) + 0.5 * lowpass(weave(R, "pebble_beach", n, 0.4, 1.5), 1200) * swell(R, n, 0.25, 1),
     (7, 0.7, lambda R, i: part(R, i, "sandpaper", 1.2, 0.35 * p(R), fade=(0.7, 1.4))),
     (6, 0.35, lambda R, i: hits(R, "stones_a", 3, 0.2, 0.2, 0.6 * p(R))))
long("wyrm_shadow", -48, 16,  # the draught where something was
     lambda R, n: lowpass(weave(R, "air_window", n, 0.6, 2.5), 800) * swell(R, n, 0.3, 1) + 0.35 * lowpass(weave(R, "whispers", n, 0.4, 1.2, back=True), 1300) * swell(R, n, 0.35, 1),
     (8, 0.4, lambda R, i: lowpass(part(R, i, "howler", 1.0, 0.42 * p(R), fade=(0.8, 1.2)), 900)))
long("void_drifter", -40, 20,  # a lake inside a whale
     lambda R, n: lowpass(weave(R, "water_basin", n, 0.5, 2.2), 1100) * swell(R, n, 0.3, 0.8) + 0.6 * lowpass(weave(R, "cave_sea", n, 0.5, 3), 500),
     (7, 0.5, lambda R, i: lowpass(part(R, i, ["wolf", "cow_b", "dove"][i % 3], 0.9, [0.3, 0.32, 0.36][i % 3] * p(R), fade=(0.8, 1.4)), 700)),
     (4, 0.3, lambda R, i: part(R, i, "bubble_a", 0.3, 0.55 * p(R))))

# ---------------------------------------------------------------- stone, iron, crystal

long("threshold_keeper", -38, 20,  # a building holding itself up, and its chains hanging
     lambda R, n: 1.0 * lowpass(weave(R, "thunder_low", n, 0.7, 3), 260) + 0.45 * lowpass(weave(R, "bowl_low", n, 0.4, 3), 500) * swell(R, n, 0.2, 0.8),
     (4, 0.45, lambda R, i: part(R, i, "chain_ground", 0.9, 0.55 * p(R), fade=(0.25, 0.8))),
     (7, 0.6, lambda R, i: part(R, i, "rock_scrape", 0.9, 0.4 * p(R), fade=(0.6, 1.2))))
long("custodian", -38, 20,  # millstones, and the bell metal in them
     lambda R, n: 0.8 * lowpass(weave(R, "rock_scrape", n, 0.3, 2), 700) * swell(R, n, 0.25, 0.7) + 0.7 * lowpass(weave(R, "gongs", n, 0.5, 3), 600) * swell(R, n, 0.15, 0.8),
     (6, 0.4, lambda R, i: part(R, i, "stones_b", 0.6, 0.55 * p(R), fade=(0.1, 0.5))))
long("lith", -38, 20,  # a stone that hums to itself on its way
     lambda R, n: 1.0 * lowpass(weave(R, "bowl_mid", n, 0.38, 2.6), 700) * swell(R, n, 0.2, 0.6) + 0.35 * lowpass(weave(R, "rainstick", n, 0.4, 1.8), 1300) * swell(R, n, 0.3, 1))
long("chime_crawler", -46, 14,  # its glass answers every step and every sound
     lambda R, n: weave(R, "sing_glass", n, key(5) / 1112, 2) * swell(R, n, 0.4, 0.9),
     (2.5, 0.35, lambda R, i: bell("tiny_chimes_a", (8, 5, 7, 10, 6)[i % 5], 0.6)))
long("onlooker", -44, 16,  # the hum of being looked at
     lambda R, n: lowpass(weave(R, "bowl_high", n, 0.45, 2.4), 1100) * swell(R, n, 0.5, 0.7) + 0.4 * lowpass(weave(R, "bowed_glass", n, 0.35, 1.8), 900) * swell(R, n, 0.3, 1),
     (6, 0.3, lambda R, i: part(R, i, "balloon", 0.4, 0.5 * p(R), fade=(0.15, 0.4))))
long("void_mote", -52, 12,  # a light you can just hear
     lambda R, n: weave(R, "sing_glass", n, 1.3, 1.5) * swell(R, n, 0.7, 1),
     (4, 0.25, lambda R, i: hit("crystal_bell", i, 0.6, 1.4 * p(R), fade=(0.01, 0.5))))
long("storm_shardmole", -45, 14,  # the charge in its rods
     lambda R, n: 0.5 * highpass(weave(R, "fire_camp", n, 1.7, 0.9), 1500) * swell(R, n, 0.6, 1) + 0.6 * lowpass(weave(R, "bowed_glass", n, 0.3, 1.5), 500),
     (2.5, 0.5, lambda R, i: highpass(part(R, i, "crackle", 0.3, 1.5 * p(R), fade=(0.01, 0.2)), 1200)))

# ---------------------------------------------------------------- pots, bellies and jelly

long("ingestor", -41, 16,  # a stomach at work
     lambda R, n: lowpass(weave(R, "big_gurgle", n, 0.45, 1.6), 900) * swell(R, n, 0.35, 0.8) + 0.4 * lowpass(weave(R, "chug", n, 0.6, 1.5), 1200) * swell(R, n, 0.4, 1),
     (4, 0.5, lambda R, i: part(R, i, "gurgle", 0.7, 0.5 * p(R), fade=(0.1, 0.4))),
     (3, 0.35, lambda R, i: part(R, i, "bubble_b", 0.25, 0.6 * p(R))))
long("end_brewer", -45, 14,  # it is always on the boil
     lambda R, n: lowpass(weave(R, "water_glass", n, 0.9, 1.0), 2600) * swell(R, n, 0.5, 0.7) + 0.3 * weave(R, "fizz", n, 0.8, 1.2) * swell(R, n, 0.4, 1),
     (2, 0.35, lambda R, i: part(R, i, ["bubble_a", "bubble_b"][i % 2], 0.2, 1.1 * p(R))),
     (5, 0.25, lambda R, i: hit("bottle_clink", i, 0.2, 1.1 * p(R))))
long("breath_grazer", -41, 18,  # the breath it has eaten going round
     lambda R, n: lowpass(weave(R, "long_breath", n, 0.45, 2.2), 900) * swell(R, n, 0.3, 0.9) + 0.4 * lowpass(weave(R, "blown_bottle", n, 0.5, 1.5), 700) * swell(R, n, 0.25, 1),
     (5, 0.5, lambda R, i: part(R, i, "big_gurgle", 0.8, 0.6 * p(R), fade=(0.2, 0.6))))
long("tear_cube", -45, 14,
     lambda R, n: lowpass(weave(R, "water_glass", n, 0.45, 1.6), 1000) * swell(R, n, 0.4, 0.9) + 0.3 * lowpass(weave(R, "slime_b", n, 0.5, 1.2), 900) * swell(R, n, 0.4, 1),
     (4, 0.4, lambda R, i: part(R, i, "bubble_a", 0.3, 0.7 * p(R))))

# ---------------------------------------------------------------- fliers and swimmers

long("skyray", -45, 16,  # the air going over a wide wing
     lambda R, n: lowpass(weave(R, "gale", n, 0.9, 1.6), 1700) * swell(R, n, 0.4, 0.8) + 0.3 * lowpass(weave(R, "velvet_bag", n, 0.8, 1.2), 1600) * swell(R, n, 0.5, 1))
long("tideray", -42, 16,
     lambda R, n: lowpass(weave(R, "water_shore", n, 0.6, 2), 1000) * swell(R, n, 0.4, 0.8) + 0.4 * lowpass(weave(R, "water_basin", n, 0.5, 2), 700),
     (4, 0.25, lambda R, i: part(R, i, "bubble_b", 0.25, 0.7 * p(R))))
long("moonfish", -45, 14,  # it leaks gas and glitter
     lambda R, n: lowpass(weave(R, "fizz", n, 0.7, 1.2), 3000) * swell(R, n, 0.5, 0.9) + 0.4 * lowpass(weave(R, "sing_glass", n, 0.55, 2), 1500) * swell(R, n, 0.3, 1),
     (4, 0.25, lambda R, i: part(R, i, "bell_charm", 0.6, 0.8 * p(R), fade=(0.03, 0.4))))
long("bellfish", -43, 16,  # a bell someone has only just let go of
     lambda R, n: lowpass(weave(R, "gongs", n, 1.1, 2.6), 1500) * swell(R, n, 0.3, 0.8) + 0.4 * lowpass(weave(R, "water_basin", n, 0.6, 1.8), 900),
     (3, 0.3, lambda R, i: part(R, i, "bubble_a", 0.25, 0.9 * p(R))))
long("puffwisp", -46, 14,  # a bag of wind with a pinhole
     lambda R, n: lowpass(weave(R, "air_window", n, 1.2, 1.8), 2400) * swell(R, n, 0.4, 0.9),
     (5, 0.3, lambda R, i: part(R, i, "blown_bottle", 0.9, 2.0 * p(R), fade=(0.15, 0.3))))
long("deepwisp", -45, 16,
     lambda R, n: lowpass(weave(R, "cave_sea", n, 0.7, 2.5), 800) * swell(R, n, 0.35, 0.8) + 0.4 * lowpass(weave(R, "sing_glass", n, 0.4, 2.2), 900) * swell(R, n, 0.25, 1),
     (6, 0.3, lambda R, i: lowpass(part(R, i, "blown_bottle", 1.0, 0.8 * p(R), fade=(0.4, 0.7)), 1200)))
long("chorus_moth", -55, 12,  # wings, and dust off them
     lambda R, n: weave(R, "moth_wings", n, 0.9, 0.8) * swell(R, n, 0.8, 0.8))

# ---------------------------------------------------------------- those that were people, and those that carry something

long("the_first", -45, 18,  # many low throats a long way down, and no words
     lambda R, n: lowpass(weave(R, "slow_voice", n, 0.36, 2.2), 420) * swell(R, n, 0.25, 0.8) + 0.7 * lowpass(weave(R, "murmur_a", n, 0.3, 2.2, back=True), 380) * swell(R, n, 0.2, 1),
     (6, 0.2, lambda R, i: hits(R, "knuckles", 2, 0.2, 0.12, 0.7 * p(R))))
long("hollow", -44, 16,  # wind in a dry skin
     lambda R, n: lowpass(weave(R, "air_window", n, 0.8, 2.2), 1200) * swell(R, n, 0.35, 1) + 0.25 * weave(R, "leaves_crumple", n, 0.45, 1.2) * swell(R, n, 0.5, 1),
     (5, 0.3, lambda R, i: part(R, i, "paper_b", 0.5, 0.5 * p(R), fade=(0.1, 0.4))))
long("peeled", -43, 14,  # it never quite stops talking to itself, backwards
     lambda R, n: lowpass(weave(R, "whispers", n, 0.62, 0.7, back=True), 1700) * swell(R, n, 0.6, 1) + 0.4 * lowpass(weave(R, "zombie_breath", n, 0.5, 1.6), 800),
     (4, 0.35, lambda R, i: part(R, i, "lips_a", 0.25, 0.6 * p(R))))
long("hushed_peeled", -44, 16,  # the same under a wet skin, and the sculk in it beating twice
     lambda R, n: lowpass(weave(R, "whispers", n, 0.5, 0.8, back=True), 900) * swell(R, n, 0.5, 1) + 0.5 * lowpass(weave(R, "cave_sea", n, 0.45, 2.5), 400),
     (4, 0.7, lambda R, i: lowpass(mix((unit(hit("wet_catch", 1, 0.25, 0.4)), 0, 1), (unit(hit("wet_catch", 1, 0.25, 0.36)), 0.42, 0.7)), 500)))
long("aberrant", -42, 14,  # two of them, over each other
     lambda R, n: lowpass(weave(R, "whispers", n, 0.5, 0.6, back=True), 1500) * swell(R, n, 0.6, 1) + 0.8 * lowpass(weave(R, "murmur_b", n, 0.42, 0.9), 700) * swell(R, n, 0.5, 1),
     (5, 0.35, lambda R, i: part(R, i, "meat", 0.35, 0.6 * p(R))))
long("stilled", -44, 16,  # its chains hang and turn
     lambda R, n: lowpass(weave(R, "long_breath", n, 0.4, 2.2), 700) * swell(R, n, 0.3, 1) + 0.25 * lowpass(weave(R, "chain_small", n, 0.5, 1.0), 2500) * swell(R, n, 0.5, 1),
     (4, 0.5, lambda R, i: part(R, i, "chain_small", 0.5, 0.65 * p(R), fade=(0.05, 0.4))))
long("wick", -45, 16,  # the flame it carries
     lambda R, n: lowpass(weave(R, "fire_camp", n, 1.0, 1.4), 3500) * swell(R, n, 0.5, 0.7) + 0.3 * lowpass(weave(R, "air_window", n, 1.0, 2), 900),
     (3, 0.35, lambda R, i: hit("embers", 2 * i, 0.2, 1.1 * p(R))))
long("yoked", -43, 16,  # its load works in the ropes
     lambda R, n: 0.7 * lowpass(weave(R, "tree_creak", n, 0.6, 1.6), 1300) * swell(R, n, 0.4, 1) + 0.6 * lowpass(weave(R, "zombie_breath", n, 0.4, 2), 600),
     (3, 0.5, lambda R, i: part(R, i, ["creak_a", "straw", "chain_ground"][i % 3], 0.6, 0.6 * p(R), fade=(0.1, 0.4))))
