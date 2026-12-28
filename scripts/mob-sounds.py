#!/usr/bin/env python3
"""Every creature's own sounds (docs/16-sound.md), never vanilla audio. Every recipe layers, re-pitches and reverses real
public-domain recordings (scripts/sound-sources, cut by rec(), hit() and cry() in scripts/sound_samples.py); sounds made
from maths came out electronic and Rowen sent them back (2026-12-22). scripts/sound_synth.py only mixes, filters and
adds a rumble or thump under a big sound.

In time with the picture: a blow's sound (attack, bash, slam, lash, glare_hit, hurt) hits at 0 s, because the game plays
it on the tick the blow lands. A charge-up lands at the time sound/ChargeSounds gives. Steps and wingbeats are played by
sound/MotionSounds as the foot or wing on screen comes down.

  python3 scripts/mob-sounds.py [name-prefix ...]   writes sounds/entity/<mob>/*.ogg, sounds.json and the subtitles
                                                    (a prefix, e.g. `seam_crawler`, remakes only those files)

Each entry of SOUNDS is one event: loudness (dB, loudest 100 ms, measured the same way on the vanilla sounds these
replaced, so the mix sits where vanilla's does), how many takes, its subtitle, and the recipe. A take is seeded by its
own name, so a run always gives the same files. To change a sound, edit its recipe and rerun with its prefix.

The families, so a mob is known with your eyes shut: Crawlers are dry ticks and rasps (Seam stone, Chorus hollow wood,
Chime glass, Chainbound iron). The First speak slowly from a big throat; the Peeled are the same speech backwards and
torn, the Aberrant two of them at once, the Hollow only its breath. Dragons and Wyrms share one rough throat, sized per
creature. Keeper, Shellward, Custodian and Lith are stone and iron with no throat at all.
"""
import json
import os
import sys
import zlib
from concurrent.futures import ProcessPoolExecutor
from pathlib import Path

os.environ.setdefault("OMP_NUM_THREADS", "1")
sys.path.insert(0, str(Path(__file__).resolve().parent))
from sound_synth import *  # noqa: E402,F403
from sound_samples import bell, cry, hit, hits, key, prompt, rec, recording, shape  # noqa: E402
from small_sounds import KINDS, MORE, SMALL, part, reach  # noqa: E402
from long_sounds import HEADROOM, LONG, halved, heard, loop  # noqa: E402
from long_sounds import reach as far_beds  # noqa: E402

ASSETS = Path(__file__).resolve().parent.parent / "src/main/resources/assets/endoverhaul"
STEP = "footsteps"
SOUNDS = {}


def glass_feet(R, count, gap):
    """Crystal on stone, damped: a tick with no ring to it, however many walk at once."""
    return unit(lowpass(hits(R, "flasks", count, gap, 0.06, key(10) / 1366, spread=0.02), 3200))


def sound(name, db, takes, subtitle):
    def add(fn):
        SOUNDS[name] = (db, takes, subtitle, fn)
        return fn

    return add


# ---------------------------------------------------------------- Crawlers


@sound("seam_crawler.ambient", -21, 5, "Seam Crawler clicks")
def _(R, v):
    p = R.uniform(0.9, 1.1)
    scratch = rec("ground", [0.2, 0.55, 0.0, 0.7, 0.35][v], 0.5, 1.15 * p)
    return mix((hits(R, "stone_taps", int(R.integers(3, 6)), 0.07, 0.07, 1.3 * p), 0, 1), (scratch, 0.18, 0.55), (rec("cat_growl", 0.4 + 0.7 * v, 0.7, 1.7 * p), 0.12, 0.35))


@sound("seam_crawler.hurt", -18, 4, "Seam Crawler hurts")
def _(R, v):
    p = R.uniform(0.94, 1.08)
    shriek = cry("raptor_growl", [1.6, 1.9, 2.2, 2.4][v], 0.6, 1.75 * p)
    return mix((shriek, 0.01, 1), (hit("ice_c", v, 0.25, 1.1 * p), 0, 0.8), (hits(R, "stone_taps", 3, 0.04, 0.06, 1.4), 0.08, 0.35))


@sound("seam_crawler.death", -18, 2, "Seam Crawler dies")
def _(R, v):
    p = [1, 0.9][v]
    shriek = rec("raptor_growl", 1.6, 1.4, [(0, 1.5 * p), (0.2, 1.85 * p), (1, 0.85 * p)])
    legs_ = hits(R, "stone_taps", 9, 0.05, 0.07, 1.2, slow=1.15)
    return mix((shriek, 0, 1), (legs_, 0.5, 0.6), (rec("ice_b", [0.1, 2.5][v], 0.8, 0.9), 0.55, 0.5))


@sound("seam_crawler.step", -24, 5, STEP)
def _(R, v):
    return hits(R, "stone_taps", 3, 0.032, 0.05, 1.45)


@sound("seam_crawler.drop", -18, 3, "Seam Crawler drops")
def _(R, v):
    # it lets go of the stone, and falls
    return mix((hits(R, "rocks", 3, 0.025, 0.12, 1.4), 0, 1.1), (hits(R, "stone_taps", 3, 0.02, 0.06, 1.2), 0, 0.7), (rec("swish_a", 0.05, 0.6, 1.2), 0.03, 0.6), (hits(R, "pebbles", 4, 0.07, 0.1, 1.2), 0.1, 0.4))


@sound("chorus_crawler.ambient", -22, 5, "Chorus Crawler chitters")
def _(R, v):
    p = R.uniform(0.92, 1.1)
    return mix((rec("cricket", 0.2 + 0.5 * v, 0.35, 0.42 * p), 0, 0.7), (hits(R, "pencils", int(R.integers(3, 6)), 0.075, 0.09, 0.95 * p), 0.05, 1), (rec("creak_a", 0.4 + 0.8 * v, 0.4, 1.1 * p), 0.25, 0.25))


@sound("chorus_crawler.hurt", -16, 4, "Chorus Crawler hurts")
def _(R, v):
    p = R.uniform(0.94, 1.08)
    return mix((cry("rat_d", [0.2, 0.35, 0.25, 0.3][v], 0.32, 0.8 * p), 0, 1), (hit("branch", v, 0.15, 0.95 * p), 0, 0.8), (cry("cat_growl", 0.6 * v, 0.4, 1.8 * p), 0, 0.4))


@sound("chorus_crawler.death", -15, 2, "Chorus Crawler dies")
def _(R, v):
    p = [1, 0.9][v]
    wail = rec("rat_a", [0.75, 0.3][v], 0.55, [(0, 0.8 * p), (0.2, 0.9 * p), (1, 0.42 * p)])
    return mix((wail, 0, 1), (rec("raptor_growl", 1.8, 0.9, [(0, 1.7), (1, 0.9)]), 0, 0.45), (hits(R, "pencils", 8, 0.05, 0.1, 0.75, slow=1.15), 0.35, 0.9))


@sound("chorus_crawler.step", -29, 5, STEP)
def _(R, v):
    return hits(R, "pencils", 3, 0.03, 0.06, 1.15)


@sound("chorus_crawler.hop", -17, 3, "Chorus Crawler phases")
def _(R, v):
    p = [1, 0.93, 1.08][v]
    pull = rec("tiny_chimes_a", 0.2 + 0.4 * v, 0.35, [(0, 0.7), (1, 1.2)], back=True, fade=(0.12, 0.01))
    air = rec("swish_a", 0.05, 0.5, 1.3 * p, back=True, fade=(0.2, 0.01))
    return space(R, mix((air, 0, 0.8), (pull, 0, 0.5), (rec("cork", 0.65, 0.2, 0.8 * p), 0.3, 1), (rec("swish_c", 0, 0.35, 0.9 * p), 0.3, 0.5)), 0.4, 0.22, 3500)


@sound("chorus_crawler.gather", -24, 3, "Chorus Crawler gathers chorus")
def _(R, v):
    return mix((rec("card_rip", 0.3 + 1.1 * v, 0.35, 1.0), 0, 0.8), (hit("celery", 0, 0.25, 0.8 + 0.08 * v), 0.3, 1), (hits(R, "pencils", 2, 0.06, 0.07, 1.0), 0.02, 0.4))


@sound("chorus_crawler.weave", -23, 2, "Chorus Crawler finishes weaving")
def _(R, v):
    pull = rec("card_rip", [0.3, 1.9][v], 0.8, 1.1)
    strain = rec("creak_b", [0.2, 1.0][v], 0.8, [(0, 0.7), (1, 1.1)])
    return mix((pull, 0, 0.8), (strain, 0.1, 0.7), (rec("ant", 1 + v, 0.8, 0.9), 0, 0.3), (rec("celery", 0.05, 0.3, 0.7), 0.78, 1.3))


@sound("chorus_crawler.nibble", -27, 4, "Chorus Crawler nibbles")
def _(R, v):
    return hits(R, "gnaw", int(R.integers(3, 6)), 0.08, 0.07, 1.0)


# Chime Crawlers live and fight in packs, and glass of any pitch made a crowd of them clang (Rowen 2026-12-25). Whatever rings
# on them rings a note of one scale (bell(), key()), and the game plays it at its own pitch or a step of that scale
# (sound/Tuned), so that a pack is a chord. What only ticks is short and dull. The broken note alone is out of tune.


@sound("chime_crawler.ambient", -25, 5, "Chime Crawler shivers")
def _(R, v):
    notes = [(5, 7), (8, 6, 5), (3, 5), (7, 8), (6, 3, 5)][v]
    return mix(*[(bell("tiny_chimes_a" if n > 5 else "water_glass", n, 0.7), 0.13 * i + R.uniform(0, 0.03), 0.9 - 0.2 * i) for i, n in enumerate(notes)], (glass_feet(R, 3, 0.09), 0.02, 0.3), (bell("tiny_chimes_a", 15, 0.5), 0.04, 0.14))


@sound("chime_crawler.hurt", -19, 4, "Chime Crawler hurts")
def _(R, v):
    p = [1, 0.95, 1.05, 0.9][v]
    ring = mix((bell("water_glass", [5, 8, 6, 7][v], 0.5), 0, 1), (bell("tiny_chimes_a", [10, 10, 8, 10][v], 0.4), 0, 0.4))
    return mix((glass_feet(R, 2, 0.02), 0, 0.6), (ring, 0, 0.55), (cry("rat_c", 0.12, 0.4, 0.95 * p), 0.01, 1))


@sound("chime_crawler.death", -18, 2, "Chime Crawler dies")
def _(R, v):
    p = [1, 0.9][v]
    wail = rec("rat_a", 0.75, 0.5, [(0, 0.95 * p), (0.2, 1.05 * p), (1, 0.45 * p)])
    fall = [(bell("water_glass", n, 1.1), 0.3 + 0.16 * i, 0.9 - 0.12 * i) for i, n in enumerate([(8, 7, 5, 3), (10, 8, 6, 5)][v])]  # its crystals ring out, down the scale
    return mix((wail, 0, 0.85), *fall, (glass_feet(R, 5, 0.07), 0.3, 0.35))


@sound("chime_crawler.step", -28, 5, STEP)
def _(R, v):
    return glass_feet(R, 3, 0.035)


@sound("chime_crawler.chime", -17, 2, "Chime Crawler rings for its pack")
def _(R, v):
    # octaves of one note and no other, so that several called on different steps of the scale make a chord
    roll = [(bell("water_glass", 5, 1.6), 0, 1), (bell("tiny_chimes_a", 10, 1.3), [0.09, 0.2][v], 0.6), (bell("water_glass", 5, 1.4), [0.3, 0.42][v], 0.5), (bell("tiny_chimes_a", 10, 1.1), [0.42, 0.55][v], 0.35)]
    return space(R, mix(*roll, (bell("bowl_high", 5, 1.6), 0, 0.35), (bell("tiny_chimes_a", 15, 0.9), 0.02, 0.18), (glass_feet(R, 2, 0.03), 0, 0.3)), 0.9, 0.2, 4000)


@sound("chainbound_crawler.ambient", -21, 4, "Chainbound Crawler rattles")
def _(R, v):
    p = R.uniform(0.92, 1.06)
    return mix((rec("cat_growl", 0.4 + 0.9 * v, 0.8, 0.95 * p), 0.03, 0.9), (rec(["chain_up", "chain_down"][v % 2], 0.05, 0.6, 1.05 * p), 0, 0.6), (hits(R, "stone_taps", 2, 0.1, 0.08, 1.0), 0.02, 0.4))


@sound("chainbound_crawler.hurt", -18, 4, "Chainbound Crawler hurts")
def _(R, v):
    p = R.uniform(0.94, 1.06)
    return mix((cry("raptor_growl", [1.6, 1.9, 2.2, 2.4][v], 0.6, 1.25 * p), 0.01, 1), (rec("pan", 0, 0.4, 1.1 * p), 0, 0.5), (rec("chain_drop", 0, 0.45, 1.1 * p), 0.03, 0.5))


@sound("chainbound_crawler.death", -18, 2, "Chainbound Crawler dies")
def _(R, v):
    p = [1, 0.92][v]
    fall = rec("raptor_growl", 1.5, 1.5, [(0, 1.1 * p), (0.2, 1.3 * p), (1, 0.6 * p)])
    return mix((fall, 0, 1), (rec("chain_drop", 0, 0.74, 0.85), 0.6, 0.9), (rec("chain_down", 0, 0.7, 0.8), 0.85, 0.6), (hit("rocks", 3 + v, 0.3, 0.7), 0.7, 0.6))


@sound("chainbound_crawler.step", -25, 5, STEP)
def _(R, v):
    return mix((hits(R, "stone_taps", 2, 0.05, 0.08, 1.0), 0, 0.9), (rec(["chain_up", "chain_down"][v % 2], 0.08 * v, 0.2, 1.4), 0.01, 0.4))


@sound("chainbound_crawler.lash", -17, 3, "Chainbound Crawler lashes its chain")
def _(R, v):
    # the crack comes with the yank, the links after it
    p = [1, 0.93, 1.07][v]
    return mix((rec("pan", 0, 0.35, 1.25 * p), 0.02, 0.5), (rec("chain_drop", 0, 0.7, 1.0 * p), 0, 1.1), (rec("swish_a", 0.05, 0.3, 1.5 * p), 0, 0.6), (rec("chain_up", 0.05, 0.3, 1.25 * p), 0.2, 0.5))


@sound("seam_crawler.windup", -20, 3, "Seam Crawler tenses")
def _(R, v):
    # tightening to 0.7 s, when it springs
    scrape = rec("ground", 0.0, 1.05, [(0, 1.2), (1, 1.75)])
    hiss = rec("cat_growl", 0.5 + v, 1.0, [(0, 1.15), (1, 1.65)])
    x = mix((scrape, 0, 0.7), (hiss, 0, 0.8))[: n_of(0.74)]
    return shape(x, [(0, 0.12), (0.6, 0.4), (0.94, 1), (1, 0)])


@sound("seam_crawler.pounce", -18, 3, "Seam Crawler pounces")
def _(R, v):
    p = [1, 1.08, 0.93][v]
    return mix((hits(R, "stone_taps", 4, 0.014, 0.08, 1.1), 0, 0.9), (rec("swish_a", 0.05, 0.55, 1.3 * p), 0.02, 0.8), (cry("raptor_growl", 1.8 + 0.2 * v, 0.6, 1.9 * p), 0.02, 0.7))


@sound("chorus_crawler.swell", -21, 2, "Chorus Crawler swells")
def _(R, v):
    strain = rec("creak_b", [0.2, 1.2][v], 1.0, [(0, 0.7), (1, 1.35)], fade=(0.2, 0.05))
    fill = shape(rec("long_breath", 0.8 + 0.4 * v, 1.0, [(0, 0.8), (1, 1.25)]), [(0, 0.2), (0.95, 1), (1, 0.5)])
    x = mix((strain, 0, 0.7), (fill, 0, 0.8), (hits(R, "pencils", 6, 0.14, 0.08, 0.9, slow=0.85), 0.1, 0.3))[: n_of(1.05)]
    return shape(x, [(0, 0.12), (0.5, 0.3), (0.93, 1), (1, 0.6)])  # fullest at 1.0 s, when it bursts


@sound("chorus_crawler.puff", -16, 3, "Chorus Crawler bursts its spores")
def _(R, v):
    p = [1, 0.92, 1.07][v]
    pop = rec("cork", 0.53, 0.35, 0.58 * p)
    cloud = rec("spray_b", [0.3, 0.25, 0.35][v], 0.6, 0.65 * p, fade=(0.005, 0.7))
    lungs = rec("swoosh", 0.55, 0.8, 0.7 * p, fade=(0.02, 0.8))  # the weight of the cloud
    return space(R, mix((pop, 0, 0.8), (cloud, 0.02, 1.2), (lungs, 0.02, 0.4), (rec("card_rip", 0.6 + 0.4 * v, 0.15, 0.8 * p), 0, 0.3)), 0.5, 0.2, 3500)


@sound("chime_crawler.hum", -18, 2, "Chime Crawler hums higher")
def _(R, v):
    # note upon note swells up, each higher than the last, to 1.5 s, when it bursts
    x = mix(*[(bell("water_glass" if n < 9 else "tiny_chimes_a", n, 1.5 - at, back=True), at, g) for n, at, g in [((3, 5)[v], 0, 0.8), ((5, 7)[v], 0.35, 0.8), (8, 0.7, 0.8), (10, 1.0, 0.7)]],
            (rec("sing_glass", [3.2, 5.0][v], 1.5 * key(5) / 1112, key(5) / 1112, fade=(0.03, 0.04)), 0, 0.5))[: n_of(1.52)]
    return shape(x, [(0, 0.2), (0.97, 1), (1, 0)])


@sound("chime_crawler.burst", -14, 2, "Chime Crawler rings out")
def _(R, v):
    chord = [(bell("water_glass", n, 1.9), 0.008 * i, g) for i, (n, g) in enumerate([(5, 1), (8, 0.8), ([7, 6][v], 0.5)])]
    return space(R, mix(*chord, (bell("bowl_high", [0, 3][v], 2.2), 0, 0.9), (bell("tiny_chimes_a", 10, 1.4), 0.03, 0.45), (bell("tiny_chimes_a", 15, 1.0), 0.01, 0.2), (glass_feet(R, 4, 0.02), 0, 0.7), (unit(thump(R, 85, 0.25)), 0, 0.5)), 1.1, 0.22, 5000)


@sound("chainbound_crawler.windup", -19, 3, "Chainbound Crawler swings its chain")
def _(R, v):
    turn = rec("swish_c", 0, 0.38, 0.95)
    return mix((turn, 0, 0.7), (rec("swish_c", 0, 0.38, 1.15), 0.2, 1), (rec(["chain_up", "chain_down", "chain_up"][v], 0.05 * v, 0.55, 1.3), 0, 0.7))


@sound("chainbound_crawler.clank", -17, 4, "Chainbound Crawler's plates turn a blow")
def _(R, v):
    p = R.uniform(0.92, 1.08)
    return mix((rec("anvil_a", 0, 0.45, 0.8 * p), 0, 0.8), (rec("pan", 0, 0.4, 0.9 * p), 0, 0.6), (rec("chain_drop", 0, 0.35, 1.2 * p), 0.03, 0.45))


@sound("chime_crawler.break", -17, 3, "Chime Crawler's note breaks")
def _(R, v):
    p = [1, 0.93, 1.08][v]
    return mix((rec("bottle_smash", 0.05, 0.6, 1.3 * p), 0, 0.8), (rec(["wine_glass", "beaker", "wine_glass"][v], [0.12, 0, 0.15][v], 0.8, 1.15 * p), 0, 0.9), (rec("chime_one", 0, 0.7, [(0, 1.0 * p), (1, 0.85 * p)], fade=(0.002, 0.3)), 0, 0.35))


@sound("chainbound_crawler.stir", -20, 3, "Bound Cocoon stirs")
def _(R, v):
    return mix((rec(["chain_down", "chain_up", "chain_down"][v], 0, 0.72, 0.75), 0, 0.8), (rec("rock_scrape", 0.1 + 0.35 * v, 0.8, 0.85), 0.05, 0.7), (hit("rocks", 5 + v, 0.2, 0.6), 0.35, 0.6), (hit("rocks", 8 + v, 0.2, 0.55), 0.75, 0.7))


@sound("chainbound_crawler.hatch", -17, 3, "Bound Cocoon opens")
def _(R, v):
    return mix((rec("ice_b", [0.0, 1.25, 2.5][v], 0.6, 0.85), 0, 1), (hit("rocks", v, 0.25, 0.65), 0, 0.7), (rec("chain_drop", 0, 0.74, 0.95), 0.18, 0.8), (hits(R, "stone_taps", 5, 0.04, 0.07, 1.2), 0.45, 0.5))


# ---------------------------------------------------------------- The First and what became of them

@sound("the_first.ambient", -20, 6, "The First speaks")
def _(R, v):
    p = R.uniform(0.94, 1.05)
    name, at, d = [("murmur_a", 0.1, 0.8), ("murmur_b", 0.1, 0.8), ("murmur_a", 0.6, 0.8), ("slow_voice", 0.3, 1.5), ("murmur_b", 0.7, 0.8), ("murmur_a", 0.95, 0.85)][v]
    k = 1.0 if name == "slow_voice" else 0.52
    word = rec(name, at, d, [(0, k * p), (0.5, 1.08 * k * p), (1, 0.86 * k * p)])
    under = rec(name, at, d, [(0, 0.67 * k * p), (1, 0.6 * k * p)])  # the second voice, a fifth under
    return space(R, mix((word, 0, 1), (under, 0.01, 0.5), (rec("cow_a", 0.4, 0.8, 0.55 * p), 0.05, 0.25)), 0.9, 0.28, 2000)


@sound("the_first.hurt", -17, 4, "The First hurts")
def _(R, v):
    p = R.uniform(0.95, 1.05)
    name, at = [("groan", 3.0), ("male_death", 0.0), ("groan", 0.3), ("mouth_death", 0.0)][v]
    return space(R, mix((cry(name, at, 0.45, 0.62 * p, 1.1, 0.8), 0, 1), (cry("cow_b", 0.3, 0.4, 0.75 * p), 0.01, 0.35)), 0.6, 0.25, 2200)


@sound("the_first.death", -16, 2, "The First dies")
def _(R, v):
    p = [1, 0.92][v]
    voice_ = rec("cow_b", 0.2, 1.2, [(0, 0.78 * p), (0.3, 0.7 * p), (1, 0.4 * p)])
    last = rec("male_death", 0.0, 0.9, [(0, 0.6 * p), (1, 0.45 * p)])
    return space(R, mix((last, 0, 1), (voice_, 0.1, 0.55), (rec("long_breath", 0.8, 1.6, [(0, 0.8), (1, 0.5)]), 1.2, 0.4)), 1.4, 0.35, 1900)


@sound("the_first.arrive", -18, 3, "The First arrives")
def _(R, v):
    p = [1, 0.94, 1.06][v]
    limbs = mix(*[(rec("flap_a" if i % 2 else "swoosh", 0.02, 0.3, (0.8 + 0.08 * i) * p), 0.13 * i, 0.4 + 0.15 * i) for i in range(4)])  # limbs before the body
    return space(R, mix((limbs, 0, 1), (rec("cow_a", 0.4, 0.9, [(0, 0.45 * p), (1, 0.55 * p)]), 0.45, 0.8), (hit("step_cave", v, 0.4, 0.6), 0.5, 0.9), (rec("slow_growl", 0.1 + 0.2 * v, 0.8, 0.8 * p), 0.45, 0.4)), 0.7, 0.2, 1800)


@sound("the_first.answer", -17, 1, "A Wellkeeper answers the shriek")
def _(R, v):
    a = rec("cow_b", 0.1, 1.4, [(0, 0.5), (0.4, 0.62), (1, 0.45)], fade=(0.3, 0.7))
    b = rec("howler", 0.3, 2.6, [(0, 0.8), (0.5, 0.95), (1, 0.7)], fade=(0.5, 0.8))
    return space(R, mix((a, 0, 1), (b, 0.1, 0.55), (rec("cow_a", 0.3, 1.1, 0.42), 0.4, 0.5)), 1.9, 0.42, 1700)


@sound("the_first.step", -33, 5, STEP)
def _(R, v):
    return mix((hit("step_bare", v, 0.2, 0.75), 0, 1), (rec("cloth_rip", 0.7 + 0.5 * v, 0.12, 0.6), 0.02, 0.12))


@sound("the_first.fade", -22, 2, "The First fades")
def _(R, v):
    word = rec("murmur_b", 0.1, 1.0, [(0, 0.55), (1, 0.4)], fade=(0.05, 1.5))
    return space(R, mix((word, 0, 1), (rec("whispers", 0.9 + 1.5 * v, 1.6, 0.8, fade=(0.4, 0.9)), 0.1, 0.5), (rec("long_breath", 0.8, 1.6, 0.85, fade=(0.3, 1)), 0.1, 0.4)), 1.3, 0.38, 1900)


@sound("the_first.gone", -23, 2, "The First is gone")
def _(R, v):
    pull = rec("long_breath", 0.8 + 0.5 * v, 0.7, [(0, 0.9), (1, 1.4)], back=True, fade=(0.4, 0.01))
    return space(R, mix((pull, 0, 0.9), (hit("step_cave", v, 0.4, 0.45), 0.6, 1), (rec("cloth_rip", 1.0 + v, 0.2, 0.7), 0.52, 0.25)), 1.0, 0.35, 1700)


@sound("hollow.ambient", -34, 4, "Hollow breathes")
def _(R, v):
    breath = rec("long_breath", [0.5, 1.0, 1.5, 0.8][v], 1.3, [0.8, 0.7, 0.9, 0.62][v], fade=(0.4, 0.8))
    return space(R, mix((breath, 0, 1), (rec("whispers", 0.6 + 1.1 * v, 1.0, 0.65, fade=(0.3, 0.6)), 0.15, 0.4)), 0.9, 0.35, 1900)


@sound("hollow.hurt", -21, 4, "Hollow hurts")
def _(R, v):
    p = R.uniform(0.94, 1.06)
    return space(R, mix((rec(["gasp_a", "gasp_b"][v % 2], 0, 0.45, 0.75 * p), 0, 1), (hit("pencils", 3 * v + 1, 0.2, 0.5 * p), 0, 0.8), (hits(R, "pencils", 2, 0.06, 0.1, 0.6), 0.06, 0.4)), 0.5, 0.25, 2200)


@sound("hollow.death", -20, 2, "Hollow falls apart")
def _(R, v):
    p = [1, 0.92][v]
    return space(R, mix((rec("dying_breath", 2.0, 2.0, [(0, 1.0 * p), (1, 0.6 * p)]), 0, 1), (hits(R, "pencils", 12, 0.09, 0.14, 0.55, slow=1.1), 0.3, 0.8), (rec("cloth_rip", 1.0 + v, 0.9, 0.6), 0.1, 0.35)), 1.0, 0.3, 2000)


@sound("hollow.step", -36, 4, STEP)
def _(R, v):
    return mix((hit("step_bare", v + 5, 0.18, 0.9), 0, 0.7), (rec("cloth_rip", 0.8 + 0.6 * v, 0.2, 0.55), 0, 0.3), (hit("pencils", v, 0.08, 0.6), 0.03, 0.3))


@sound("hollow.fade", -24, 2, "Hollow fades")
def _(R, v):
    return space(R, mix((rec("long_breath", [0.6, 1.1][v], 1.6, [(0, 0.85), (1, 0.55)], fade=(0.2, 1.4)), 0, 1), (rec("whispers", 0.9 + 2 * v, 1.3, 0.6, fade=(0.3, 1.2)), 0.1, 0.5)), 1.4, 0.45, 1700)


@sound("peeled.ambient", -20, 5, "Peeled mutters")
def _(R, v):
    name, at, d = [("murmur_a", 0.1, 1.2), ("murmur_b", 0.1, 1.1), ("slow_growl", 0.1, 1.15), ("murmur_a", 0.7, 1.1), ("murmur_b", 0.5, 1.1)][v]
    talk = rec(name, at, d, [(0, 0.74), (0.6, 0.66), (1, 0.8)] if name != "slow_growl" else [(0, 1.15), (1, 0.95)], back=True)
    under = rec("whispers", 0.9 + 0.75 * v, 1.2, 0.75, back=True)
    chest = rec("slow_voice", 0.2 + 0.35 * v, 1.4, 1.1, back=True)
    return space(R, mix((talk, 0, 1), (under, 0.05, 0.3), (chest, 0, 0.5), (rec("meat", 0.4 * v, 0.3, 0.8), 0.3, 0.15)), 0.5, 0.2, 2400)


@sound("peeled.scream", -13, 3, "Peeled screams")
def _(R, v):
    p = [1, 0.93, 1.07][v]
    main = rec("man_scream", [0.35, 0.5, 0.4][v], 1.0, [(0, 0.8 * p), (0.2, 0.95 * p), (0.8, 0.85 * p), (1, 0.6 * p)])
    raw = rec("cat_rasp", 0.1 + 0.3 * v, 0.8, 0.7 * p)
    hiss = rec("scream_hiss", [0.25, 0.7, 0.45][v], 1.0, 0.8 * p)
    return space(R, mix((main, 0, 1), (raw, 0, 0.7), (hiss, 0.02, 0.45), (rec("cloth_rip", 1.2 + 0.7 * v, 0.7, 0.8), 0, 0.35)), 0.5, 0.15, 3400)


@sound("peeled.hurt", -16, 4, "Peeled hurts")
def _(R, v):
    p = R.uniform(0.96, 1.04)
    name, at, k = [("male_death", 0.02, 0.72), ("mouth_death", 0.3, 0.75), ("male_death", 0.85, 0.66), ("male_death", 1.2, 0.8)][v]
    cry = rec(name, at, 0.5, [(0, k * p), (0.25, 1.12 * k * p), (1, 0.82 * k * p)])
    drawn = rec(name, at, 0.2, 0.9 * k * p, back=True, fade=(0.1, 0.02))  # a gasp the wrong way round after the cry
    return space(R, mix((cry, 0, 1), (drawn, 0.42, 0.4), (rec("cloth_rip", 1.0 + 0.6 * v, 0.35, 0.8), 0, 0.4), (rec("squelch", 0.1, 0.4, 0.8), 0.02, 0.3)), 0.4, 0.18, 2800)


@sound("peeled.death", -14, 2, "Peeled dies")
def _(R, v):
    p = [1, 0.92][v]
    fall = rec("male_death", 0.05, 0.9, [(0, 0.8 * p), (0.2, 0.75 * p), (1, 0.5 * p)])
    rattle = rec("gargle", 1.0 + v, 1.0, [(0, 0.8), (1, 0.6)], fade=(0.2, 0.8))
    return space(R, mix((fall, 0, 1), (rec("man_scream", 0.35, 0.7, 0.55 * p), 0, 0.4), (rec("cloth_rip", 1.2, 0.9, 0.7), 0.05, 0.5), (rattle, 0.8, 0.6), (rec("squelch", 0.1, 0.5, 0.6), 1.2, 0.6)), 0.7, 0.15, 2600)


@sound("peeled.step", -32, 5, STEP)
def _(R, v):
    return mix((hit("step_bare", 2 * v, 0.18, 0.72), 0, 0.8), (rec("wet_shake_a", 0.06 + 0.02 * v, 0.14, 0.95), 0, 0.5))


@sound("peeled.stare", -17, 1, "Peeled stares back")
def _(R, v):
    breath = rec("whispers", 0.6, 3.6, [(0, 0.6), (0.9, 1.0), (1, 1.0)], back=True)
    chest = rec("cat_growl", 0.2, 3.9, [(0, 0.6), (1, 1.1)])
    rise = rec("groan", 1.0, 3.3, [(0, 0.55), (0.9, 0.95), (1, 0.9)], back=True)
    x = mix((chest, 0, 0.9), (breath, 0, 0.5), (rise, 0, 0.7))[: n_of(4.5)]
    return space(R, shape(x, [(0, 0), (0.15, 0.3), (0.95, 1), (1, 0)]), 0.8, 0.25, 2600)


@sound("peeled.teleport", -17, 3, "Peeled teleports")
def _(R, v):
    p = [1, 0.93, 1.07][v]
    return space(R, mix((rec("cloth_rip", [1.0, 1.9, 2.8][v], 0.4, [(0, 1.3 * p), (1, 0.6 * p)]), 0.05, 1), (rec("murmur_a", 0.3 + 0.4 * v, 0.35, 0.7, back=True), 0, 0.6), (rec("low_woosh", 0, 0.58, 0.8 * p), 0.05, 0.6)), 0.5, 0.25, 2400)


@sound("aberrant.ambient", -20, 5, "Aberrant Enderman mutters")
def _(R, v):
    p = R.uniform(0.95, 1.05)
    name, at, d = [("murmur_b", 0.1, 0.85), ("murmur_a", 0.1, 0.9), ("murmur_b", 0.6, 0.85), ("murmur_a", 0.7, 0.9), ("murmur_a", 0.4, 0.9)][v]
    one = rec(name, at, d, [(0, 0.5 * p), (1, 0.58 * p)], back=True)
    two_ = rec(name, at, d, [(0, 0.56 * p), (1, 0.63 * p)])  # its other throat, forwards and a sour step up
    return space(R, mix((one, 0, 1), (two_, 0.03, 0.8), (rec("low_growl", 0.4 + 0.8 * v, 1.2, 0.9), 0, 0.5)), 0.9, 0.3, 2000)


@sound("aberrant.scream", -13, 3, "Aberrant Enderman screams")
def _(R, v):
    p = [1, 0.93, 1.06][v]
    a = rec("man_scream", [0.35, 0.5, 0.4][v], 1.05, [(0, 0.55 * p), (0.2, 0.65 * p), (0.8, 0.6 * p), (1, 0.45 * p)])
    b = rec("raptor_growl", 0.1 + 0.2 * v, 0.9, 0.6 * p)
    return space(R, mix((a, 0, 1), (b, 0, 0.7), (rec("lion_c", 0.3, 1.2, 0.75 * p), 0, 0.8), (rec("cat_rasp", 0.1, 0.7, 0.5 * p), 0.03, 0.4)), 0.8, 0.2, 2800)


@sound("aberrant.hurt", -16, 4, "Aberrant Enderman hurts")
def _(R, v):
    p = R.uniform(0.95, 1.05)
    name, at = [("male_death", 0.02), ("mouth_death", 0.3), ("male_death", 0.85), ("male_death", 1.2)][v]
    return space(R, mix((cry(name, at, 0.48, 0.55 * p), 0, 1), (cry(name, at, 0.48, 0.62 * p), 0.02, 0.75), (cry("angry_growl", 0.1 * v, 0.6, 0.8 * p), 0, 0.5)), 0.5, 0.22, 2300)


@sound("aberrant.death", -14, 2, "Aberrant Enderman dies")
def _(R, v):
    p = [1, 0.92][v]
    a = rec("male_death", 0.05, 0.9, [(0, 0.6 * p), (0.2, 0.58 * p), (1, 0.38 * p)])
    return space(R, mix((a, 0, 1), (rec("lion_a", 0.3, 1.4, [(0, 0.8), (1, 0.45)]), 0, 0.9), (rec("man_scream", 0.35, 1.0, [(0, 0.5 * p), (1, 0.38 * p)]), 0.03, 0.4), (rec("gargle", 1.5, 0.9, 0.6, fade=(0.3, 0.9)), 1.4, 0.5)), 1.2, 0.25, 2200)


@sound("aberrant.stare", -18, 1, "Aberrant Enderman stares back")
def _(R, v):
    low = rec("low_growl", 0.4, 3.2, [(0, 0.7), (1, 1.1)])
    a = rec("groan", 1.0, 3.0, [(0, 0.5), (1, 0.85)], back=True)
    b = rec("groan", 1.0, 3.0, [(0, 0.56), (1, 0.95)])
    x = mix((low, 0, 0.8), (a, 0, 0.7), (b, 0.05, 0.6))[: n_of(4.0)]
    return space(R, shape(x, [(0, 0), (0.15, 0.3), (0.95, 1), (1, 0)]), 0.9, 0.3, 2300)


@sound("aberrant.wail", -18, 2, "Aberrant Enderman wails")
def _(R, v):
    at = [0.6, 1.5][v]
    one = rec("long_scream", at, 2.0, [(0, 0.42), (0.6, 0.62), (0.9, 0.7), (1, 0.6)], fade=(0.4, 0.3))
    two_ = rec("long_scream", at + 0.3, 2.0, [(0, 0.63), (0.6, 0.9), (0.9, 1.0), (1, 0.85)], fade=(0.6, 0.3))
    owl = rec("owl", 0.1, 1.4, [(0, 0.45), (1, 0.55)])
    howl = rec("howler", 0.5 + v, 2.2, 0.7, fade=(0.5, 0.5))
    x = mix((one, 0, 1), (two_, 0.08, 0.45), (owl, 0.3, 0.4), (howl, 0.1, 0.35))
    return space(R, shape(x, [(0, 0.15), (0.35, 0.6), (0.8, 1), (1, 0)]), 1.6, 0.35, 2400)


@sound("aberrant.shriek", -12, 2, "Aberrant Enderman shrieks")
def _(R, v):
    p = [1, 0.93][v]
    a = rec("scream_hiss", 0.25, 1.8, [(0, 0.65 * p), (0.1, 0.8 * p), (1, 0.55 * p)])
    b = rec("man_scream", 0.35, 1.5, [(0, 0.7 * p), (0.1, 0.85 * p), (1, 0.55 * p)])
    return space(R, mix((b, 0, 1), (a, 0.02, 0.6), (rec("lion_c", 0.2, 1.5, 0.65), 0, 0.9), (rec("beast_roar", 0.1, 1.2, 0.6 * p), 0, 0.6)), 1.2, 0.22, 3200)


@sound("aberrant.blink", -16, 3, "Aberrant Enderman blinks")
def _(R, v):
    p = [1, 0.93, 1.07][v]
    return space(R, mix((rec("cloth_rip", [1.0, 1.9, 2.8][v], 0.35, [(0, 1.1 * p), (1, 0.5 * p)]), 0, 0.8), (rec("cloth_rip", [2.4, 0.9, 1.6][v], 0.35, [(0, 0.9 * p), (1, 0.45 * p)]), 0.09, 0.8), (rec("low_woosh", 0, 0.58, 0.55 * p), 0.03, 1), (hit("step_cave", v, 0.4, 0.45), 0.1, 0.5)), 0.7, 0.28, 2000)


@sound("aberrant.step", -31, 5, STEP)
def _(R, v):
    return mix((hit("step_bare", v, 0.2, 0.62), 0, 0.9), (hit("step_bare", v + 4, 0.18, 0.7), 0.055, 0.5), (hit("stone_taps", v, 0.05, 1.1), 0.01, 0.2))


# ---------------------------------------------------------------- Dragons and Wyrms

@sound("cluster_dragon.growl", -9, 5, "Dragon growls")
def _(R, v):
    p = R.uniform(0.94, 1.05)
    name, at, d, k = [("lion_c", 0.05, 1.4, 0.62), ("dino_hiss", 1.3, 1.4, 0.72), ("low_growl", 0.5, 2.0, 0.85), ("lion_c", 1.3, 1.3, 0.6), ("tube_roar", 0.3, 1.6, 0.72)][v]
    chest = rec(name, at, d, [(0, k * p), (0.35, 1.15 * k * p), (1, 0.82 * k * p)], fade=(0.12, 0.5))
    return space(R, mix((chest, 0, 1), (rec("slow_growl", 0.05, 1.3, 0.6 * p), 0.1, 0.5), (rec("lion_breath", 2.7, 1.2, 0.6), 0.4, 0.3), (unit(rumble(R, 2.2, 28, 110)), 0, 0.3)), 1.3, 0.27, 1500)


@sound("cluster_dragon.roar", -6, 3, "Dragon roars")
def _(R, v):
    p = [1, 0.93, 1.06][v]
    a = rec("dino_hiss", 1.35, 2.0, [(0, 0.6 * p), (0.15, 0.85 * p), (0.6, 0.74 * p), (1, 0.45 * p)], fade=(0.05, 0.6))
    b = rec("lion_c", [0.1, 1.2, 0.3][v], 1.5, [(0, 0.5 * p), (0.2, 0.66 * p), (1, 0.42 * p)], fade=(0.05, 0.6))
    hi = rec("scream_hiss", 0.25, 1.4, [(0, 0.35 * p), (0.15, 0.5 * p), (1, 0.3 * p)], fade=(0.08, 1.0))
    return space(R, mix((a, 0, 1), (b, 0, 0.9), (hi, 0.05, 0.35), (rec("thunder_a", 0.45, 1.8, 0.7), 0, 0.35), (unit(rumble(R, 2.8, 26, 100)), 0, 0.35)), 2.2, 0.34, 2000)


@sound("cluster_dragon.hurt", -9, 4, "Dragon hurts")
def _(R, v):
    p = R.uniform(0.95, 1.05)
    name, at, d, k = [("beast_roar", 0.3, 0.95, 0.72), ("lion_c", 0.2, 0.85, 0.72), ("dino", 0.05, 0.6, 0.6), ("beast_roar", 0.5, 0.8, 0.66)][v]
    return space(R, mix((cry(name, at, d, k * p, 1.25), 0, 1), (cry("pig_scream_b", 0.5 + 0.3 * v, 0.6, 0.45 * p), 0.02, 0.3), (hit("rocks", v, 0.3, 0.45), 0, 0.35)), 0.8, 0.2, 2200)


@sound("cluster_dragon.death", -5, 1, "Dragon dies")
def _(R, v):
    a = rec("beast_roar", 0.25, 1.4, [(0, 0.55), (0.2, 0.78), (1, 0.42)])
    b = rec("dino_hiss", 1.35, 2.2, [(0, 0.62), (0.3, 0.7), (1, 0.32)], fade=(0.1, 1.0))
    hi = rec("scream_hiss", 0.25, 2.2, [(0, 0.35), (0.12, 0.52), (1, 0.24)], fade=(0.05, 1.5))
    low = rec("lion_a", 0.2, 1.7, [(0, 0.6), (1, 0.32)], fade=(0.2, 1.2))
    last = shape(rec("dying_breath", 1.0, 3.8, [(0, 0.8), (1, 0.5)]), [(0, 0.2), (0.2, 1), (1, 0)])
    chains = mix(*[(rec(["chain_drop", "chain_down", "chain_up"][i % 3], 0, 0.7, 0.55 + 0.04 * i), 1.2 + 0.75 * i, 0.5) for i in range(6)])  # the domain's chains going
    x = mix((a, 0, 1), (hi, 0.05, 0.35), (b, 1.1, 0.9), (low, 2.9, 0.7), (last, 3.4, 0.4), (chains, 0, 0.5), (rec("thunder_a", 0.45, 3.0, 0.55), 0.1, 0.35), (unit(rumble(R, 6, 24, 90)), 0, 0.35))
    return space(R, x[: n_of(7.5)], 3.0, 0.36, 1800)


@sound("cluster_dragon.flap", -17, 5, "Dragon flaps")
def _(R, v):
    p = R.uniform(0.92, 1.07)
    return mix((rec("flap_a", 0.12, 0.55, 0.62 * p), 0, 1), (rec("low_woosh", 0, 0.58, 0.62 * p), 0.03, 0.9), (rec("flap_b", 0.1, 0.5, 0.55 * p), 0.02, 0.3))


@sound("cluster_dragon.shoot", -12, 3, "Dragon spits breath")
def _(R, v):
    p = [1, 0.93, 1.06][v]
    return space(R, mix((rec("dino", 0.05, 0.6, [(0, 0.8 * p), (1, 0.55 * p)]), 0, 0.8), (rec("torch", [1.15, 2.9, 1.15][v], 0.75, 0.62 * p), 0.02, 1), (rec("spray_c", 0.05, 0.8, 0.45 * p), 0.05, 0.4)), 0.7, 0.2, 2400)


# Its attacks, a call for each: a voice of its own at the start, so you know what comes, and a build-up that is fullest when
# the attack goes off (seconds in sound/ChargeSounds, the telegraphs of config dragonAttacks at their usual lengths).

def attack_call(R, secs, voices, swells, room=1.4):
    build = shape(mix(*swells)[: n_of(secs + 0.04)], [(0, 0.12), (0.55, 0.4), (0.96, 1), (1, 0.5)])
    return space(R, mix((unit(mix(*voices)), 0, 0.85), (unit(build), 0, 1)), room, 0.24, 2300)


def dive_call(R, k, rasp=0.0):  # a scream that falls, and the wind it will come down on
    p = R.uniform(0.96, 1.04) * k
    return attack_call(R, 2.0, [(rec("scream_hiss", 0.25, 1.1, [(0, 0.8 * p), (0.2, 0.95 * p), (1, 0.45 * p)], fade=(0.02, 0.7)), 0, 1), (rec("lion_c", 0.1, 1.1, [(0, 0.8 * p), (1, 0.45 * p)], fade=(0.02, 0.5)), 0, 0.8), (rec("cat_rasp", 0.5, 1.0, 0.8 * p), 0, rasp)],
                       [(rec("gale", 0.6, 2.6, [(0, 0.8), (1, 1.9)]), 0, 1), (rec("whoosh_long", 0.6, 1.2, [(0, 0.6), (1, 1.3)]), 0.9, 0.7)])


def rake_call(R, k, rasp=0.0):  # two barks, and the talons spread
    p = R.uniform(0.96, 1.04) * k
    return attack_call(R, 1.5, [(rec("lion_c", 0.3, 0.3, [(0, 0.8 * p), (0.3, 1.0 * p), (1, 0.65 * p)], fade=(0.005, 0.12)), 0, 1), (rec("beast_roar", 0.5, 0.35, [(0, 0.75 * p), (0.3, 1.0 * p), (1, 0.6 * p)], fade=(0.005, 0.15)), 0.36, 1), (rec("cat_rasp", 0.6, 0.6, 0.9 * p), 0, rasp)],
                       [(rec("raptor_growl", 1.6, min(1.6, 1.36 * p), [(0, 0.7 * p), (1, 1.05 * p)]), 0, 1), (rec("rock_scrape", 0.1, 1.3, [(0, 0.7), (1, 1.1)], fade=(0.2, 0.05)), 0, 0.5)], 1.0)


def sweep_call(R, k, rasp=0.0):  # a long breath in, over a growl deep in the chest
    p = R.uniform(0.96, 1.04) * k
    return attack_call(R, 1.5, [(rec("low_growl", 3.5, 1.0, 0.7 * p, fade=(0.02, 0.4)), 0, 1), (rec("cat_rasp", 0.5, 0.8, 0.7 * p), 0, rasp)],
                       [(rec("long_breath", 1.3, 1.45 * p, [(0, 0.7 * p), (1, 1.15 * p)], back=True, fade=(0.2, 0.03)), 0, 1), (rec("torch", 1.15, 1.2, [(0, 0.6), (1, 0.95)], fade=(0.4, 0.03)), 0, 0.45)], 1.0)


def phase_call(R, k, rasp=0.0):  # its fight turns: a roar in two surges, the second over the first
    p = k * R.uniform(0.98, 1.02)
    one = rec("beast_roar", 0.45, 0.8, [(0, 0.5 * p), (0.3, 0.68 * p), (1, 0.42 * p)], fade=(0.02, 0.4))
    two_ = rec("dino_hiss", 1.4, 2.1, [(0, 0.7 * p), (0.2, 0.95 * p), (0.6, 0.8 * p), (1, 0.45 * p)], fade=(0.1, 0.8))
    chest = rec("lion_c", 0.1, 2.0, [(0, 0.45 * p), (0.45, 0.7 * p), (1, 0.4 * p)], fade=(0.03, 0.7))
    hi = rec("scream_hiss", 0.3, 1.9, [(0, 0.45 * p), (0.2, 0.62 * p), (1, 0.35 * p)], fade=(0.2, 1.0))
    return space(R, mix((one, 0, 0.9), (two_, 0.85, 1), (chest, 0, 0.8), (hi, 0.9, 0.45), (rec("cat_rasp", 0.4, 1.8, 0.6 * p), 0.85, rasp), (rec("thunder_a", 0.45, 2.4, 0.6), 0.85, 0.45), (unit(rumble(R, 3.6, 24, 95)), 0, 0.45)), 2.6, 0.36, 2000)


@sound("cluster_dragon.dive", -8, 2, "Dragon screams from above")
def _(R, v):
    return dive_call(R, 0.8)


@sound("cluster_dragon.rake", -9, 2, "Dragon spreads its talons")
def _(R, v):
    return rake_call(R, 0.8)


def dragon_slam(R, k, v):  # a tail, a foot or the whole beast: hits at 0, a deep blow, stone cracking under it, bits coming down after
    p = [1, 0.92, 1.07][v] * k
    blow = mix((unit(thump(R, 40 * p, 0.7, 1.2, 0.6)), 0, 1), (rec("pipe_thump", 0.05, 0.8, 0.42 * p), 0, 0.6), (hit("rocks", 3 * v, 0.45, 0.45 * p), 0, 1), (rec("thunder_a", 0.45, 1.4, 0.6 * p, fade=(0.002, 1.0)), 0, 0.45))
    return space(R, mix((blow, 0, 1), (hits(R, "rocks", 8, 0.06, 0.3, 0.75 * p, slow=1.15), 0.07, 0.6), (rec("debris", 0.4 + 0.5 * v, 1.2, 0.8 * p, fade=(0.02, 0.8)), 0.1, 0.5)), 1.1, 0.24, 2200)


def dragon_gouge(R, k, v):  # claws dragged through stone
    p = [1, 0.92, 1.07][v] * k
    return space(R, shape(mix((rec("rock_scrape", 0.05 + 0.25 * v, 0.75, [(0, 0.75 * p), (0.5, 0.95 * p), (1, 0.65 * p)], fade=(0.01, 0.3)), 0, 1), (hits(R, "rocks", 7, 0.08, 0.2, 0.7 * p), 0, 0.7), (rec("ground", 0.1 + 0.2 * v, 0.7, 0.6 * p, fade=(0.02, 0.3)), 0, 0.5)), [(0, 0.8), (0.2, 1), (0.6, 0.7), (1, 0)]), 0.5, 0.16, 2600)


@sound("cluster_dragon.slam", -9, 3, "Dragon's blow lands")
def _(R, v):
    return dragon_slam(R, 0.9, v)


@sound("cluster_dragon.gouge", -12, 3, "Dragon's claws tear the ground")
def _(R, v):
    return dragon_gouge(R, 0.85, v)


@sound("cluster_dragon.sweep", -9, 2, "Dragon breathes in")
def _(R, v):
    return sweep_call(R, 0.8)


@sound("cluster_dragon.barrage", -9, 2, "Dragon gathers fire")
def _(R, v):
    # growls that come faster and faster, fire rising behind them
    p = R.uniform(0.96, 1.04)
    pulses = [(rec("low_growl", 3.6 + 0.12 * i, 0.16, (0.62 + 0.05 * i) * p, fade=(0.01, 0.06)), t, 0.75 + 0.04 * i) for i, t in enumerate([0, 0.32, 0.6, 0.84, 1.04, 1.2, 1.33])]
    return attack_call(R, 1.5, pulses, [(rec("torch", [1.15, 2.4][v], 1.3, [(0, 0.6), (1, 1.05)], fade=(0.2, 0.03)), 0, 1), (rec("low_growl", 3.0, 1.2, [(0, 0.6 * p), (1, 0.95 * p)]), 0, 0.8)], 1.2)


@sound("cluster_dragon.spiral", -9, 2, "Dragon howls and coils")
def _(R, v):
    # a howl that turns round and round
    p = R.uniform(0.96, 1.04)
    turn = [(i / 8, (0.5 + 0.09 * (i % 2) + 0.015 * i) * p) for i in range(9)]
    return attack_call(R, 2.0, [(rec("dino_hiss", 1.45, 1.1, [(q, 1.15 * f) for q, f in turn], fade=(0.03, 0.4)), 0, 1), (rec("lion_c", 0.1, 1.1, [(q, 1.05 * f) for q, f in turn], fade=(0.03, 0.4)), 0, 0.8), (rec("howler", 0.3, 1.05, turn, fade=(0.03, 0.2)), 0, 0.3)],
                       [(rec("spray_a", 0.0, 1.15, [(0, 0.45), (1, 0.75)], fade=(0.4, 0.03)), 0, 0.7), (rec("whoosh_long", 0.4, 1.6, [(0, 0.6), (0.3, 0.9), (0.5, 0.7), (0.75, 1.1), (1, 0.9)]), 0, 0.9)])


@sound("cluster_dragon.downdraft", -9, 2, "Dragon lifts its wings")
def _(R, v):
    # a heavy grunt, the skin of the wings stretched tight, the air drawn up under them
    p = [1, 0.94][v]
    return attack_call(R, 1.5, [(rec("beast_roar", 0.48, 0.5, [(0, 0.6 * p), (1, 0.42 * p)], fade=(0.01, 0.3)), 0, 1), (rec("lion_c", 0.1, 0.6, 0.5 * p, fade=(0.01, 0.3)), 0, 0.8)],
                       [(rec("creak_a", 0.4 + 1.2 * v, 1.1, [(0, 0.45), (1, 0.75)], fade=(0.2, 0.03)), 0, 0.3), (rec("swoosh", 0.5, 1.2, [(0, 0.65), (1, 0.95)], back=True, fade=(0.3, 0.02)), 0, 1)], 1.2)


@sound("cluster_dragon.tower_sweep", -9, 2, "Dragon calls to its towers")
def _(R, v):
    # two notes like a horn, the second higher, and stone grinding up under them
    p = [1, 0.95][v]
    return attack_call(R, 2.0, [(rec("tube_roar", 1.5, 0.55, 0.6 * p, fade=(0.03, 0.15)), 0, 0.9), (rec("tube_roar", 1.6, 0.8, [(0, 0.76 * p), (1, 0.82 * p)], fade=(0.03, 0.25)), 0.88, 1)],
                       [(rec("rock_scrape", 0.1, 1.3, [(0, 0.5), (1, 0.85)], fade=(0.3, 0.03)), 0, 1), (rec("debris", 0.0, 1.0, 0.6, fade=(0.6, 0.03)), 0.35, 0.4)])


@sound("cluster_dragon.storm", -7, 2, "Dragon calls the storm")
def _(R, v):
    # a roar at the sky, and thunder that rolls in towards you
    p = [1, 0.94][v]
    return attack_call(R, 2.0, [(rec("lion_c", 0.1, 1.0, [(0, 0.5 * p), (0.4, 0.72 * p), (1, 0.55 * p)], fade=(0.03, 0.4)), 0, 1), (rec("dino_hiss", 1.4, 1.1, [(0, 0.55 * p), (1, 0.75 * p)], fade=(0.05, 0.5)), 0, 0.8)],
                       [(rec("thunder_a", 0.45, 1.7, [(0, 0.8), (1, 0.9)], back=True, fade=(0.3, 0.01)), 0, 1), (rec("gale", 1.0, 1.8, [(0, 0.7), (1, 1.1)]), 0, 0.5)], 2.0)


@sound("cluster_dragon.last_breath", -6, 1, "Dragon draws its Last Breath")
def _(R, v):
    # five seconds of breath going in, everything rising with it
    air = rec("long_breath", 0.4, 3.4, [(0, 0.5), (1, 0.88)], back=True, fade=(0.6, 0.02))
    chest = rec("low_growl", 2.6, 2.4, [(0, 0.4), (1, 0.6)], fade=(0.3, 0.05))
    ring_ = rec("bowed_glass", 0.1, 3.9, [(0, 0.55), (1, 1.05)], fade=(1.0, 0.02))
    wind = rec("gale", 0.1, 4.8, [(0, 0.7), (1, 1.25)], fade=(0.5, 0.02))
    air, ring_ = shape(air, [(0, 0.5), (1, 1)]), shape(ring_, [(0, 0.3), (1, 1)])
    return attack_call(R, 5.0, [(rec("beast_roar", 0.45, 0.7, [(0, 0.55), (1, 0.4)], fade=(0.02, 0.4)), 0, 1), (rec("lion_c", 0.1, 1.3, 0.45, fade=(0.02, 0.8)), 0, 0.8)],
                       [(air, 0, 1), (chest, 0, 0.7), (ring_, 0, 0.35), (wind, 0, 0.6), (unit(rumble(R, 5.0, 26, 100, ((0, 0), (1, 1)))), 0, 0.4), (rec("beast_roar", 0.4, 0.8, [(0, 0.35), (1, 0.6)], back=True, fade=(0.6, 0.02)), 3.4, 0.9)], 2.4)


@sound("cluster_dragon.phase", -4, 1, "Dragon roars in fury")
def _(R, v):
    return phase_call(R, 0.9)


@sound("cluster_dragon.toll", -14, 1, "The Last Breath nears")
def _(R, v):
    # one note of the count to the Last Breath: the game plays it five times, each higher
    note = mix((rec("chime_deep", 0.0, 2.2, 1.0, fade=(0.002, 1.2)), 0, 0.6), (hit("chime_one", 0, 0.7, 0.5, fade=(0.002, 0.8)), 0, 1), (hit("wine_glass", 0, 0.8, 0.8, fade=(0.002, 0.6)), 0, 0.6))
    return space(R, shape(note, [(0, 1), (0.12, 0.6), (0.4, 0.35), (1, 0)]), 1.6, 0.3, 3200)


# The wild dragon (Ragwing): the same throat, thinner and torn. Higher, quicker, a rasp over all of it.

@sound("wild_dragon.growl", -11, 5, "Ragwing growls")
def _(R, v):
    p = R.uniform(0.95, 1.06)
    name, at, d, k = [("raptor_growl", 1.7, 1.1, 0.8), ("lion_c", 0.1, 1.0, 0.95), ("dino_hiss", 1.4, 1.1, 1.05), ("raptor_growl", 2.0, 1.0, 0.72), ("lion_c", 1.4, 0.9, 1.0)][v]
    throat = rec(name, at, d, [(0, k * p), (0.25, 1.2 * k * p), (1, 0.8 * k * p)], fade=(0.05, 0.3))
    return space(R, mix((throat, 0, 1), (rec("cat_rasp", 0.3 + 0.25 * v, 0.9, 0.9 * p), 0, 0.6), (rec("slow_growl", 0.05, 0.9, 0.95 * p), 0.03, 0.4)), 0.9, 0.22, 2300)


@sound("wild_dragon.roar", -8, 3, "Ragwing shrieks")
def _(R, v):
    p = [1, 0.93, 1.07][v]
    a = rec("dino_hiss", 1.4, 1.6, [(0, 1.0 * p), (0.15, 1.35 * p), (0.6, 1.15 * p), (1, 0.7 * p)], fade=(0.02, 0.5))
    hi = rec("scream_hiss", [0.25, 1.5, 0.5][v], 1.1, [(0, 0.65 * p), (0.15, 0.9 * p), (1, 0.5 * p)], fade=(0.03, 0.6))
    b = rec("lion_c", [0.1, 1.4, 0.3][v], 1.1, [(0, 0.8 * p), (0.2, 1.05 * p), (1, 0.65 * p)], fade=(0.02, 0.5))
    return space(R, mix((a, 0, 1), (b, 0, 0.7), (hi, 0.02, 0.55), (rec("cat_rasp", 0.4, 1.2, 0.85 * p), 0, 0.5)), 1.6, 0.3, 2600)


@sound("wild_dragon.hurt", -10, 4, "Ragwing hurts")
def _(R, v):
    p = R.uniform(0.95, 1.06)
    name, at, d, k = [("beast_roar", 0.45, 0.6, 1.0), ("lion_c", 0.2, 0.6, 1.05), ("dino", 0.05, 0.5, 0.95), ("beast_roar", 0.55, 0.55, 0.92)][v]
    return space(R, mix((cry(name, at, d, k * p, 1.3), 0, 1), (cry("cat_rasp", 0.6 + 0.3 * v, 0.6, 1.0 * p), 0, 0.6), (cry("pig_scream_b", 0.5 + 0.3 * v, 0.5, 0.65 * p), 0.01, 0.3)), 0.6, 0.18, 2700)


@sound("wild_dragon.death", -6, 1, "Ragwing dies")
def _(R, v):
    a = rec("dino_hiss", 1.4, 1.9, [(0, 0.95), (0.15, 1.3), (1, 0.6)], fade=(0.02, 0.6))
    hi = rec("scream_hiss", 0.25, 2.1, [(0, 0.6), (0.15, 0.85), (1, 0.4)], fade=(0.03, 1.2))
    b = rec("beast_roar", 0.4, 1.0, [(0, 0.8), (1, 0.5)], fade=(0.05, 0.5))
    rattle = shape(rec("cat_rasp", 0.3, 2.0, [(0, 0.8), (1, 0.45)]), [(0, 0.6), (0.4, 1), (1, 0)])
    last = shape(rec("dying_breath", 1.0, 2.8, [(0, 1.0), (1, 0.65)]), [(0, 0.2), (0.2, 1), (1, 0)])
    return space(R, mix((a, 0, 1), (hi, 0.02, 0.55), (b, 1.3, 0.8), (rattle, 1.6, 0.7), (last, 2.4, 0.45), (unit(rumble(R, 4, 28, 100)), 0, 0.2)), 2.2, 0.32, 2200)


@sound("wild_dragon.flap", -18, 5, "Ragwing flaps")
def _(R, v):
    p = R.uniform(0.93, 1.08)  # torn wings: the skin snaps and flutters
    return mix((rec("flap_a", 0.12, 0.5, 0.82 * p), 0, 1), (rec("low_woosh", 0, 0.55, 0.85 * p), 0.02, 0.6), (rec("cloth_rip", 0.5 + 0.8 * v, 0.2, 0.8 * p), 0.05, 0.3))


@sound("wild_dragon.shoot", -13, 3, "Ragwing spits breath")
def _(R, v):
    p = [1, 0.93, 1.06][v]
    return space(R, mix((rec("dino", 0.05, 0.55, [(0, 1.2 * p), (1, 0.85 * p)]), 0, 0.9), (rec("torch", [1.15, 2.9, 1.15][v], 0.7, 0.85 * p), 0.02, 0.9), (rec("cat_rasp", 0.6, 0.5, 1.1 * p), 0, 0.4)), 0.6, 0.18, 2700)


@sound("wild_dragon.dive", -9, 2, "Ragwing screams from above")
def _(R, v):
    return dive_call(R, 1.15, 0.6)


@sound("wild_dragon.rake", -10, 2, "Ragwing spreads its talons")
def _(R, v):
    return rake_call(R, 1.15, 0.6)


@sound("wild_dragon.slam", -10, 3, "Ragwing's blow lands")
def _(R, v):
    return dragon_slam(R, 1.12, v)


@sound("wild_dragon.gouge", -13, 3, "Ragwing's claws tear the ground")
def _(R, v):
    return dragon_gouge(R, 1.12, v)


@sound("wild_dragon.sweep", -10, 2, "Ragwing breathes in")
def _(R, v):
    return sweep_call(R, 1.15, 0.6)


@sound("wild_dragon.phase", -5, 1, "Ragwing shrieks in fury")
def _(R, v):
    return phase_call(R, 1.3, 0.6)


@sound("young_dragon.ambient", -23, 5, "Eyas chirrs")
def _(R, v):
    p = R.uniform(0.94, 1.07)
    chirr = [lambda: rec("purr", 0.4, 0.7, 1.5 * p), lambda: rec("raptor_growl", 1.2, 0.8, 1.5 * p), lambda: rec("cat_growl", 0.8, 0.7, 1.35 * p), lambda: rec("purr", 2.0, 0.8, 1.7 * p), lambda: rec("raptor_growl", 0.7, 0.8, 1.6 * p)][v]()
    call = rec("dove", 0.6 + 0.6 * v, 0.35, [(0, 0.62 * p), (0.5, 0.8 * p), (1, 0.66 * p)])
    return space(R, mix((chirr, 0, 1), (call, 0.12, 0.5)), 0.4, 0.17, 3500)


@sound("young_dragon.flap", -26, 5, "Eyas flaps")
def _(R, v):
    p = R.uniform(0.92, 1.08)
    return mix((rec("flap_a", 0.14, 0.45, 1.1 * p), 0, 1), (rec("swish_c", 0, 0.38, 0.9 * p), 0.02, 0.6))


@sound("young_dragon.hurt", -17, 4, "Eyas yelps")
def _(R, v):
    p = R.uniform(0.95, 1.08)
    yelp = rec("pig_squeal_a", [0.0, 0.3, 0.12, 0.9][v], 0.45, [(0, 0.85 * p), (0.25, 1.08 * p), (1, 0.72 * p)])
    chest = rec("angry_growl", [0.0, 0.15, 0.3, 0.05][v], 0.7, 1.45 * p)
    return space(R, mix((yelp, 0, 1), (chest, 0, 0.55)), 0.35, 0.15, 3500)


@sound("young_dragon.death", -16, 2, "Eyas dies")
def _(R, v):
    p = [1, 0.92][v]
    cry = rec("beast_roar", 0.35, 1.2, [(0, 1.5 * p), (0.25, 1.75 * p), (1, 1.05 * p)])
    whine = rec("cat_howl", [0.6, 1.2][v], 1.3, [(0, 0.95 * p), (0.2, 1.05 * p), (1, 0.6 * p)])
    last = rec("raptor_growl", 2.0, 1.1, [(0, 1.3 * p), (1, 0.8 * p)])
    return space(R, mix((cry, 0, 1), (whine, 0.1, 0.7), (last, 0.85, 0.6)), 0.7, 0.2, 2800)


@sound("young_dragon.eat", -21, 3, "Eyas eats")
def _(R, v):
    chew = rec("horse_chew", [0.6, 1.4, 3.3][v], 0.95, 1.08)
    wet = rec("meat", [0.2, 2.2, 0.75][v], 0.7, 0.95)
    return mix((chew, 0, 1), (wet, 0.05, 0.6), (rec("raptor_growl", 1.2 + 0.4 * v, 0.6, 1.7), 0.35, 0.22))


@sound("wyrm.ambient", -24, 5, "Wyrm hisses")
def _(R, v):
    p = R.uniform(0.93, 1.07)
    h = rec("hiss", 0.1, 0.78, [(0, 0.8 * p), (0.4, 0.95 * p), (1, 0.75 * p)], fade=(0.15, 0.4))
    g = rec("cat_growl", 0.3 + 0.75 * v, 1.0, [(0, 0.95 * p), (0.5, 1.15 * p), (1, 0.9 * p)], fade=(0.1, 0.4))
    return space(R, mix((g, 0.05, 1), (h, 0, 0.4)), 0.4, 0.14, 4000)


@sound("wyrm.hurt", -18, 4, "Wyrm hurts")
def _(R, v):
    p = R.uniform(0.95, 1.06)
    return mix((cry("raptor_growl", [1.5, 1.8, 2.1, 2.3][v], 0.65, 1.2 * p, 1.25), 0, 1), (cry("cat_moan", 1.0 + 0.3 * v, 0.45, 0.9 * p), 0, 0.4), (rec("hiss", 0.3, 0.4, 1.1), 0.02, 0.25))


@sound("wyrm.death", -17, 2, "Wyrm dies")
def _(R, v):
    p = [1, 0.92][v]
    a = rec("raptor_growl", 1.4, 1.75, [(0, 1.15 * p), (0.15, 1.3 * p), (1, 0.6 * p)], fade=(0.01, 0.6))
    return space(R, mix((a, 0, 1), (rec("cat_howl", 0.6, 1.4, [(0, 0.75 * p), (1, 0.42 * p)]), 0.05, 0.5), (rec("dying_breath", 2.0, 1.4, 1.0), 1.4, 0.35)), 0.9, 0.24, 2400)


@sound("wyrm.shed", -26, 3, "Wyrm sheds its skin")
def _(R, v):
    return mix((rec("paper_b", [0.0, 0.2, 0.35][v], 0.95, 0.75), 0, 0.8), (rec("cloth_rip", 0.9 + 1.1 * v, 1.2, 0.9), 0.05, 0.5), (rec("ant", 0.6 + v, 1.2, 0.9), 0, 0.6))


@sound("wyrm.rear", -17, 3, "Wyrm rears back")
def _(R, v):  # a hiss drawn in through the teeth, over a growl that climbs: about 0.8 s, as long as the wind-up
    p = [1.0, 0.92, 1.1][v]
    h = rec("dino_hiss", 1.4 + 0.3 * v, 0.95, [(0, 0.8 * p), (1, 1.4 * p)], back=True, fade=(0.6, 0.05))
    return mix((h, 0, 0.7), (rec("raptor_growl", 1.5 + 0.35 * v, 0.85, 0.9 * p, fade=(0.1, 0.08)), 0, 0.9))


@sound("wyrm.dive", -16, 3, "Wyrm dives")
def _(R, v):  # a shriek let go at once, and the air torn past it
    p = [1.0, 1.08, 0.93][v]
    return mix((rec("swoosh", 0.0, 0.7, 0.8 * p), 0, 1), (rec("angry_growl", 0.2, 0.5, 1.35 * p, fade=(0.02, 0.2)), 0, 0.7))


@sound("wyrm.bite", -17, 3, "Wyrm bites")
def _(R, v):
    p = [1.0, 0.9, 1.1][v]
    return mix((hit("wood_knock", v, 0.15, 0.9 * p), 0, 1), (rec("crunch", 1.9 + 0.15 * v, 0.25, p), 0.01, 0.8))


@sound("wyrm.spit", -18, 3, "Wyrm spits")
def _(R, v):
    p = [1, 0.93, 1.07][v]
    return mix((rec("raptor_growl", 2.2, 0.25, 1.6 * p), 0, 0.6), (rec("spray_c", 0.05, 0.45, 0.85 * p), 0.13, 0.9), (rec("wet_catch", 0.45, 0.35, 0.8 * p), 0.13, 1), (rec("lips_a", 0.12, 0.2, 0.9), 0.1, 0.5))


@sound("wyrm_shadow.ambient", -26, 4, "Wyrm-shadow moans")
def _(R, v):
    p = R.uniform(0.93, 1.05)
    moan = rec(["howler", "wolf", "howler", "wolf"][v], [0.3, 0.3, 1.2, 1.4][v], 1.7, [(0, 0.5 * p), (0.5, 0.62 * p), (1, 0.46 * p)], back=True, fade=(0.7, 0.9))
    return space(R, mix((moan, 0, 1), (rec("gale", 0.7 * v, 2.2, 0.8, fade=(0.8, 0.9)), 0, 0.45)), 1.7, 0.5, 1500)


@sound("wyrm_shadow.hurt", -20, 4, "Wyrm-shadow hurts")
def _(R, v):
    p = R.uniform(0.95, 1.05)
    return space(R, mix((rec(["gasp_a", "gasp_b"][v % 2], 0, 0.45, 0.65 * p), 0, 1), (cry("lion_b", 0.3 + 0.2 * v, 0.6, 0.75 * p), 0, 0.8), (cry("cat_moan", 1.0 + 0.2 * v, 0.4, 0.55 * p, 1.08), 0, 0.4)), 0.8, 0.3, 1800)


@sound("wyrm_shadow.death", -18, 2, "Wyrm-shadow dies")
def _(R, v):
    p = [1, 0.92][v]
    return space(R, mix((rec("wolf", 0.3, 1.6, [(0, 0.8 * p), (1, 0.34 * p)], fade=(0.05, 1.5)), 0, 1), (rec("dying_breath", 1.4, 2.2, 0.75, fade=(0.3, 1)), 0.2, 0.5), (rec("howler", 1.0, 1.4, [(0, 0.7), (1, 0.35)], fade=(0.1, 1)), 0.05, 0.6)), 2.0, 0.5, 1500)


@sound("wyrm_shadow.flap", -33, 4, "Wyrm-shadow flaps")
def _(R, v):
    return lowpass(mix((rec("flap_a", 0.12, 0.55, 0.6 * R.uniform(0.92, 1.08)), 0, 1), (rec("low_woosh", 0, 0.58, 0.6), 0.03, 1)), 1100)


@sound("wyrm_shadow.swoop", -29, 3, "Wyrm-shadow swoops")
def _(R, v):
    p = [1, 0.92, 1.08][v]
    return space(R, mix((rec("swoosh", 0, 1.0, 0.8 * p), 0, 1), (rec("howler", 0.8 + 0.8 * v, 0.7, 0.7 * p, back=True, fade=(0.3, 0.3)), 0, 0.35)), 0.9, 0.4, 1800)


@sound("wyrm_shadow.flare", -20, 3, "Wyrm-shadow spreads its wings")
def _(R, v):  # cloth snapped open, then a moan drawn in backwards, rising until it swoops
    p = [1.0, 0.93, 1.07][v]
    moan = rec("whispers", 2.7 + 0.5 * v, 0.9, 0.55 * p, back=True, fade=(0.3, 0.04))
    return space(R, mix((rec("cloth_rip", 2.6, 0.3, 0.6 * p, fade=(0.01, 0.15)), 0, 0.7), (rec("howler", 0.8 + 0.5 * v, 0.55, 0.6 * p, back=True, fade=(0.4, 0.05)), 0, 0.8), (moan, 0, 0.8)), 0.7, 0.4, 1500)


@sound("wyrm_shadow.bite", -20, 3, "Wyrm-shadow bites")
def _(R, v):
    p = [1, 0.92, 1.08][v]
    return mix((hit("celery", 0, 0.3, 0.55 * p), 0, 1), (hit("knuckles", v, 0.15, 0.6 * p), 0, 0.8), (rec("gasp_b", 0.05, 0.35, 0.8 * p), 0.02, 0.5))


@sound("elder_wyrm.ambient", -17, 5, "Elder Wyrm rumbles")
def _(R, v):
    p = R.uniform(0.94, 1.05)
    name, at, k = [("purr", 0.3, 0.5), ("low_growl", 0.4, 0.95), ("purr", 2.4, 0.55), ("cat_growl", 0.3, 0.5), ("low_growl", 2.6, 0.9)][v]
    d = 2.3 * k
    return space(R, mix((rec(name, at, d, [(0, k * p), (0.4, 1.12 * k * p), (1, 0.85 * k * p)], fade=(0.3, 0.7)), 0, 1), (rec("lion_breath", 2.6, 1.2, 0.55), 0.3, 0.45)), 0.9, 0.22, 1900)


@sound("elder_wyrm.hurt", -13, 4, "Elder Wyrm hurts")
def _(R, v):
    p = R.uniform(0.95, 1.05)
    name, at, d, k = [("raptor_growl", 1.5, 0.8, 0.72), ("lion_a", 0.35, 0.8, 0.9), ("raptor_growl", 2.0, 0.8, 0.68), ("beast_roar", 0.35, 0.8, 0.85)][v]
    return space(R, mix((cry(name, at, d, k * p, 1.22), 0, 1), (cry("angry_growl", 0.1, 0.8, 0.7 * p), 0, 0.5)), 0.6, 0.2, 2300)


@sound("elder_wyrm.death", -12, 2, "Elder Wyrm dies")
def _(R, v):
    p = [1, 0.93][v]
    a = rec("raptor_growl", 1.4, 1.75, [(0, 0.7 * p), (0.12, 0.85 * p), (1, 0.4 * p)], fade=(0.02, 1.0))
    b = rec("lion_a", 0.2, 1.7, [(0, 0.65 * p), (1, 0.36 * p)], fade=(0.1, 1.2))
    return space(R, mix((a, 0, 1), (b, 0.5, 0.8), (rec("dying_breath", 1.0, 2.6, [(0, 0.8), (1, 0.55)], fade=(0.5, 1.5)), 1.9, 0.45), (unit(rumble(R, 3, 30, 100)), 0, 0.2)), 2.0, 0.32, 1700)


@sound("elder_wyrm.eat", -22, 3, "Elder Wyrm eats")
def _(R, v):
    p = [1, 0.93, 1.06][v]
    return mix((rec("crunch", [0.45, 1.6, 2.4][v], 0.8, 0.62 * p), 0, 1), (hits(R, "ice_a", 3, 0.24, 0.2, 0.7), 0, 0.5), (rec("swallow", 4.05, 0.5, 0.5), 0.95, 0.7), (rec("purr", 0.4 + v, 0.5, 0.55), 0.8, 0.4))


@sound("elder_wyrm.refuse", -20, 3, "Elder Wyrm snorts")
def _(R, v):
    p = [1, 0.92, 1.07][v]
    return mix((rec("horse_blow", 0.05, 0.6, 0.7 * p), 0, 1), (rec("horse_blow", 0.1, 0.45, 0.8 * p), 0.62, 0.45), (rec("low_growl", 0.8 + v, 0.5, 1.0), 0, 0.3))


@sound("elder_wyrm.tame", -18, 1, "Elder Wyrm trusts you")
def _(R, v):
    a = rec("purr", 0.4, 1.5, [(0, 0.55), (0.6, 0.85), (1, 0.8)], fade=(0.4, 0.8))
    b = rec("cow_a", 0.3, 1.15, [(0, 0.45), (0.6, 0.72), (1, 0.66)], fade=(0.3, 0.8))
    return space(R, mix((a, 0, 1), (b, 0.15, 0.7), (rec("lion_breath", 2.6, 1.1, 0.6), 1.2, 0.35)), 1.2, 0.28, 2200)


@sound("elder_wyrm.inhale", -17, 2, "Elder Wyrm draws breath")
def _(R, v):  # 1.8 s: an old bellows filling, slower and higher as it is full
    p = [1, 0.93][v]
    air = shape(rec("long_breath", 0.3, 1.75, [(0, 0.5 * p), (1, 0.85 * p)], fade=(0.3, 0.06)), [(0, 0.3), (1, 1)])
    return space(R, mix((air, 0, 1), (shape(rec("whoosh_long", 0.4, 1.7, [(0, 0.5 * p), (1, 0.95 * p)], fade=(0.4, 0.06)), [(0, 0.2), (1, 1)]), 0, 0.7), (rec("low_growl", 0.4 + v, 1.6, 0.6 * p, fade=(0.4, 0.3)), 0, 0.35)), 0.7, 0.2, 2600)


@sound("elder_wyrm.blow", -13, 3, "Elder Wyrm blows")
def _(R, v):  # all of it let go, at 0 s
    p = [1, 0.93, 1.06][v]
    return space(R, mix((rec("lion_breath", 2.6, 1.4, 0.5 * p, fade=(0.005, 0.8)), 0, 1), (rec("low_woosh", 0.0, 0.58, 0.8 * p, fade=(0.005, 0.4)), 0, 1), (rec("gale", 1.0 + v, 1.5, 0.9 * p, fade=(0.02, 1.0)), 0, 0.7), (rec("horse_blow", 0.05, 0.6, 0.5 * p), 0, 0.5)), 1.2, 0.25, 2600)


@sound("elder_wyrm.boost", -17, 3, "Elder Wyrm surges")
def _(R, v):
    p = [1, 0.93, 1.07][v]
    return mix((rec("flap_a", 0.12, 0.55, 0.75 * p), 0, 1), (rec("swoosh", 0.1, 0.95, 0.9 * p), 0.1, 0.8), (rec("raptor_growl", 1.8, 0.45, 0.85 * p), 0, 0.5))


# ---------------------------------------------------------------- Stone and iron

@sound("threshold_keeper.ambient", -24, 4, "Threshold Keeper stirs")
def _(R, v):
    p = R.uniform(0.94, 1.06)
    return space(R, mix((rec("rock_scrape", 0.1 + 0.22 * v, 0.9, 0.5), 0, 1), (rec(["chain_up", "chain_down"][v % 2], 0.05, 0.65, 0.6), 0.3, 0.8), (rec("metal_creak", 0.3 + 1.1 * v, 0.8, 0.5 * p, fade=(0.3, 0.6)), 0.1, 0.35)), 0.7, 0.2, 2200)


@sound("threshold_keeper.hurt", -15, 4, "Threshold Keeper clanks")
def _(R, v):
    p = R.uniform(0.94, 1.06)
    return space(R, mix((rec("anvil_a", 0, 0.7, 0.5 * p), 0, 1), (rec("pipe_thump", 0.05, 0.6, 0.65 * p), 0, 0.7), (rec("chain_drop", 0, 0.5, 0.75 * p), 0.04, 0.45)), 0.6, 0.18, 2800)


@sound("threshold_keeper.death", -11, 1, "Threshold Keeper falls")
def _(R, v):
    fall = mix(*[(mix((rec("anvil_a", 0, 0.95, k), 0, 0.7), (rec("pipe_thump", 0.05, 1.2, k + 0.05), 0, 0.6), (hit("rocks", i * 3, 0.4, 0.45), 0, 1)), t, g) for i, (k, t, g) in enumerate([(0.42, 0.9, 1), (0.5, 1.25, 0.7), (0.36, 1.7, 1), (0.55, 2.05, 0.4)])])
    return space(R, mix((rec("rock_scrape", 0.3, 0.8, 0.6), 0, 0.9), (rec("beast_roar", 0.1, 1.0, [(0, 0.5), (1, 0.32)], fade=(0.02, 0.9)), 0, 0.7), (fall, 0, 1), (rec("chain_drop", 0, 0.74, 0.5), 0.95, 0.9), (rec("chain_down", 0, 0.74, 0.5), 1.8, 0.8), (rec("debris", 0.4, 2.2, 0.8), 0.95, 0.9), (rec("debris", 1.0, 1.8, 0.65), 1.7, 0.9)), 1.4, 0.22, 2600)


@sound("threshold_keeper.step", -23, 4, STEP)
def _(R, v):
    p = R.uniform(0.94, 1.06)
    return mix((rec("pipe_thump", 0.05, 0.4, 0.5 * p), 0, 0.8), (hit("rocks", 2 * v, 0.3, 0.5 * p), 0, 1), (rec(["chain_up", "chain_down"][v % 2], 0.1 * v, 0.3, 0.8), 0.05, 0.4))


@sound("threshold_keeper.awaken", -10, 1, "Threshold Keeper wakes")
def _(R, v):
    return space(R, mix((shape(rec("rock_scrape", 0.05, 1.6, 0.6), [(0, 0.3), (0.7, 1), (1, 0.4)]), 0, 1), (rec("gate", 0.2, 1.3, 0.5, fade=(0.3, 0.3)), 0.2, 0.6), (rec("chain_up", 0, 0.74, 0.55), 0.5, 0.8), (rec("chain_drop", 0, 0.74, 0.6), 1.0, 0.7), (rec("beast_roar", 0.1, 1.0, 0.4, fade=(0.3, 0.8)), 1.2, 0.7), (rec("anvil_a", 0, 0.95, 0.36), 1.6, 0.8), (hit("rocks", 0, 0.4, 0.4), 1.6, 1)), 1.4, 0.24, 2200)


@sound("threshold_keeper.attack", -17, 3, "Threshold Keeper strikes")
def _(R, v):
    # played as the blow lands: stone first
    p = [1, 0.93, 1.06][v]
    return shape(mix((hit("rocks", 3 * v, 0.35, 0.5 * p), 0, 1.1), (rec("pipe_thump", 0.05, 0.4, 0.65 * p), 0, 0.7), (rec("chain_drop", 0, 0.5, 0.8 * p), 0.02, 0.6)), [(0, 1), (0.2, 0.7), (0.5, 0.3), (1, 0)])


@sound("threshold_keeper.break_chains", -10, 2, "Threshold Keeper breaks its chains")
def _(R, v):
    snaps = mix(*[(mix((rec("anvil_b", 0, 0.5, R.uniform(0.65, 0.9)), 0, 0.9), (rec("chain_drop", 0, 0.5, R.uniform(0.8, 1.0)), 0.01, 0.9)), 0.17 * i + R.uniform(0, 0.05), R.uniform(0.7, 1)) for i in range(4)])
    return space(R, mix((snaps, 0, 1), (rec("metal_creak", 1.0 + 1.5 * v, 0.9, [(0, 0.55), (0.4, 0.85), (1, 0.6)]), 0.15, 0.6), (rec("chain_down", 0, 0.74, 0.65), 0.7, 0.8)), 1.3, 0.28, 2600)


@sound("threshold_keeper.eye_opens", -13, 1, "Threshold Keeper's Eye is bared")
def _(R, v):
    return space(R, mix((rec("rock_scrape", 0.3, 0.6, 0.9), 0, 1), (rec("glass_a", 0.02, 0.4, 0.5), 0.38, 0.8), (rec("wet_shake_b", 0.08, 0.4, 0.55), 0.4, 0.7), (rec("chime_deep", 0.02, 1.8, 0.8, fade=(0.01, 1.4)), 0.45, 0.7), (rec("long_breath", 0.8, 1.0, 0.6, fade=(0.1, 0.8)), 0.4, 0.5)), 1.0, 0.24, 3000)


@sound("threshold_keeper.coil", -16, 2, "Threshold Keeper draws its chain back")
def _(R, v):
    # links gathered up fast, tight at 0.55 s, when it lets fly (ChargeSounds)
    links = mix((rec(["chain_up", "chain_down"][v], 0, 0.5, [(0, 0.85), (1, 1.15)]), 0, 1), (rec(["chain_down", "chain_up"][v], 0, 0.4, 1.2), 0.2, 0.8))
    x = mix((links, 0, 1), (rec("rock_scrape", 0.2 + 0.3 * v, 0.5, [(0, 0.55), (1, 0.85)], fade=(0.1, 0.03)), 0, 0.5))[: n_of(0.6)]
    return space(R, shape(x, [(0, 0.2), (0.5, 0.45), (0.92, 1), (1, 0.4)]), 0.3, 0.14, 2700)


@sound("threshold_keeper.pull", -14, 3, "Threshold Keeper hauls its chain")
def _(R, v):
    # the chain flies out, bites at 0.45 s, when it hauls you in, and drags home
    p = [0.95, 0.88, 1.02][v]
    fly = mix((rec("chain_drop", 0, 0.4, p), 0, 0.5), (rec("swoosh", 0.55, 0.45, 0.9, fade=(0.05, 0.1)), 0, 0.5))[: n_of(0.45)]
    return space(R, mix((fly, 0, 0.7), (hit("chain_drop", 0, 0.6, 0.6 * p), 0.45, 1), (hit("anvil_b", 0, 0.4, 0.5), 0.45, 0.4), (rec(["chain_up", "chain_down", "chain_up"][v], 0, 0.7, 0.7 * p), 0.52, 0.7),
                        (rec("rock_scrape", 0.2 + 0.3 * v, 0.7, 0.6), 0.5, 0.4)), 0.8, 0.22, 2600)


@sound("threshold_keeper.sweep", -14, 3, "Threshold Keeper swings wide")
def _(R, v):
    # the chain drags back and winds up, then the swing and its crash land at 1.2 s (ChargeSounds)
    p = [1, 0.95, 1.05][v]
    drag = shape(rec(["chain_up", "chain_down", "chain_up"][v], 0, 0.74, 0.7 * p), [(0, 0.3), (1, 1)])
    air = shape(rec("swoosh", 0, 0.72, 0.85 * p), [(0, 0.2), (0.8, 1), (1, 0.5)])
    return space(R, mix((drag, 0, 0.6), (rec("rock_scrape", 0.2 + 0.3 * v, 0.5, 0.6), 0.1, 0.4), (air, 0.5, 0.9), (rec("swish_c", 0, 0.4, 0.45 * p), 0.75, 0.7), (rec("chain_drop", 0, 0.7, 0.7 * p), 1.19, 1.1), (rec("pipe_thump", 0.05, 0.5, 0.6 * p), 1.2, 0.7)), 0.6, 0.18, 2600)


@sound("threshold_keeper.raise", -17, 2, "Threshold Keeper raises its fists")
def _(R, v):
    # up to the top of the lift at 1 s, where the slam comes down
    up = shape(mix((rec("rock_scrape", 0.2 + 0.4 * v, 0.62, 0.62), 0, 1), (rec("chain_up", 0, 0.74, 0.78), 0.03, 0.9), (rec("metal_creak", [0.4, 2.4][v], 0.6, [(0, 0.55), (1, 0.7)], fade=(0.25, 0.1)), 0, 0.4)), [(0, 0.12), (0.6, 0.4), (0.92, 1), (1, 0.3)])
    return space(R, up, 0.3, 0.12, 2800)


@sound("threshold_keeper.slam", -10, 3, "Threshold Keeper slams the ground")
def _(R, v):
    p = [1, 0.93, 1.06][v]
    return space(R, mix((rec("blast", 0.0, 1.0, 0.8 * p, fade=(0.001, 0.8)), 0, 0.7), (rec("pipe_thump", 0.05, 0.9, 0.4 * p), 0, 0.8), (rec("anvil_a", 0, 0.8, 0.4 * p), 0, 0.35), (hits(R, "rocks", 9, 0.07, 0.25, 0.7, slow=1.15), 0.05, 0.8), (unit(thump(R, 38, 0.7, 1.4, 0.7)), 0, 0.7)), 1.2, 0.24, 2200)


@sound("threshold_keeper.glare", -16, 1, "Threshold Keeper's Eye charges")
def _(R, v):
    a = rec("chime_run", 1.5, 1.7, [(0, 0.45), (1, 0.75)], back=True, fade=(0.5, 0.03))
    b = rec("lion_breath", 0.5, 1.6, 0.6, back=True, fade=(0.5, 0.03))
    c = rec("bowed_glass", 0.05, 1.6, [(0, 0.5), (1, 0.7)], fade=(0.6, 0.03))
    return space(R, shape(mix((a, 0, 1), (b, 0, 0.9), (c, 0, 0.45), (hits(R, "ice_a", 8, 0.17, 0.2, 0.8, slow=0.88), 0.1, 0.5)), [(0, 0.15), (0.95, 1), (1, 0.6)])[: n_of(1.5)], 0.45, 0.15, 3800)


@sound("threshold_keeper.glare_hit", -14, 2, "Threshold Keeper's glare lands")
def _(R, v):
    p = [1, 0.93][v]
    return shape(space(R, mix((rec("ice_a", 0.2, 0.7, 0.8 * p), 0, 1), (rec("torch", 1.15, 0.6, 0.8 * p), 0, 0.7), (rec("wine_glass", 0.12, 0.7, 0.6 * p), 0, 0.5), (hit("rocks", 4 * v, 0.3, 0.5), 0, 0.6)), 0.7, 0.2, 3500), [(0, 1), (0.2, 0.7), (0.5, 0.3), (1, 0)])


@sound("threshold_keeper.glare_miss", -22, 2, "Threshold Keeper's glare dies")
def _(R, v):
    return mix((rec("long_breath", 1.0, 0.8, [(0, 1.1), (1, 0.7)]), 0, 1), (rec("chime_run", [1.0, 2.5][v], 0.6, [(0, 0.9), (1, 0.6)], fade=(0.01, 0.4)), 0, 0.6))


@sound("threshold_keeper.knock", -24, 4, "Something knocks under the floor")
def _(R, v):  # its crew shifting about in there (entity/KeeperCrew), heard through stone
    p, second = R.uniform(0.9, 1.1), R.uniform(0.16, 0.3)
    return space(R, mix((rec("pipe_thump", 0.05, 0.25, 0.8 * p), 0, 0.5), (hit("stone_taps", 3 * v, 0.12, 0.5 * p), 0, 1), (hit("stone_taps", 3 * v + 1, 0.12, 0.55 * p), second, 0.7),
                        (rec("rock_scrape", 0.1 + 0.25 * v, 0.4, 0.8 * p, fade=(0.1, 0.2)), second + 0.1, 0.35)), 0.6, 0.25, 1300)


@sound("shellward.ambient", -22, 4, "Shellward grinds")
def _(R, v):
    p = R.uniform(0.93, 1.07)
    return mix((rec("rock_scrape", 0.1 + 0.28 * v, 0.7, 0.95 * p, fade=(0.1, 0.3)), 0, 1), (hit("rocks", 3 * v, 0.2, 0.8 * p), R.uniform(0.4, 0.6), 0.7))


@sound("shellward.hurt", -15, 4, "Shellward hurts")
def _(R, v):
    p = R.uniform(0.94, 1.06)
    return mix((cry("pig_moan", 0.05 + 0.1 * v, 0.4, 0.85 * p), 0, 1), (hit("rocks", 3 * v + 1, 0.22, 0.85 * p), 0, 0.8), (rec("squelch", 0.1, 0.3, 0.9 * p), 0, 0.35))


@sound("shellward.hurt_shut", -17, 4, "Shellward's shell takes the blow")
def _(R, v):
    p = R.uniform(0.92, 1.08)
    return mix((hit("rocks", [0, 4, 7, 11][v], 0.28, 0.75 * p), 0, 1), (hit("stone_taps", 3 * v, 0.1, 0.6 * p), 0, 0.6), (rec("pipe_thump", 0.05, 0.25, 1.0 * p), 0, 0.35))


@sound("shellward.death", -14, 2, "Shellward breaks")
def _(R, v):
    p = [1, 0.92][v]
    return space(R, mix((rec("ice_b", [0.0, 2.45][v], 0.9, 0.7 * p), 0, 1), (rec("rocks", [0.35, 1.3][v], 1.4, 0.75 * p, fade=(0.01, 0.6)), 0.15, 0.9), (rec("pig_moan", 0.05, 0.75, [(0, 0.75), (1, 0.42)]), 0, 0.6), (rec("squelch", 0.1, 0.5, 0.7), 0.05, 0.4)), 0.7, 0.18, 3000)


@sound("shellward.step", -26, 5, STEP)
def _(R, v):
    return mix((hit("rocks", 2 * v, 0.18, 0.85), 0, 1), (hit("stone_taps", v, 0.08, 0.8), 0.01, 0.5))


@sound("shellward.open", -19, 3, "Shellward opens")
def _(R, v):
    p = [1, 0.93, 1.07][v]
    return mix((rec("rock_scrape", 0.3 + 0.35 * v, 0.42, 1.1 * p), 0, 1), (hit("rocks", 4 * v, 0.2, 0.8 * p), 0.33, 0.8), (rec("lips_a", 0.12, 0.25, 0.7), 0.15, 0.25))


@sound("shellward.close", -18, 3, "Shellward shuts")
def _(R, v):
    p = [1, 0.93, 1.07][v]
    return mix((rec("rock_scrape", 0.4 + 0.3 * v, 0.24, 1.2 * p), 0, 0.6), (hit("rocks", 4 * v + 2, 0.3, 0.6 * p), 0.17, 1.1), (rec("pipe_thump", 0.05, 0.25, 0.85), 0.17, 0.5))


@sound("shellward.glare", -18, 1, "Shellward's Eye charges")
def _(R, v):
    # charges to 1.5 s, when it fires
    a = rec("chime_run", 3.0, 1.9, [(0, 0.95), (1, 1.4)], back=True, fade=(0.4, 0.03))
    b = rec("hiss", 0.05, 0.85, 0.55, fade=(0.5, 0.03))
    c = rec("bowed_glass", 1.8, 1.7, [(0, 0.95), (1, 1.2)], fade=(0.5, 0.03))
    x = mix((a, 0, 1), (b, 0, 0.6), (c, 0, 0.35))[: n_of(1.5)]
    return space(R, shape(x, [(0, 0.12), (0.7, 0.45), (0.97, 1), (1, 0.6)]), 0.3, 0.12, 4500)


@sound("shellward.glare_hit", -17, 2, "Shellward's glare lands")
def _(R, v):
    p = [1, 0.92][v]
    return shape(mix((rec("ice_a", 0.2, 0.55, 1.15 * p), 0, 1), (rec("torch", 1.15, 0.5, 1.15 * p), 0, 0.6), (rec("wine_glass", 0.12, 0.5, 1.0 * p), 0, 0.4)), [(0, 1), (0.2, 0.7), (0.5, 0.3), (1, 0)])


@sound("shellward.glare_miss", -24, 2, "Shellward's glare dies")
def _(R, v):
    return mix((rec("spray_c", 0.05, 0.6, [(0, 1.0), (1, 0.7)], fade=(0.01, 0.5)), 0, 0.8), (rec("chime_run", [1.5, 3.0][v], 0.5, [(0, 1.3), (1, 0.9)], fade=(0.01, 0.35)), 0, 0.7))


@sound("shellward.bash", -18, 3, "Shellward shoves")
def _(R, v):
    # played as the shove lands
    p = [1, 0.93, 1.07][v]
    return shape(mix((hit("rocks", 5 * v, 0.3, 0.65 * p), 0, 1.1), (rec("pipe_thump", 0.05, 0.35, 0.8 * p), 0, 0.7), (rec("rock_scrape", 0.3 + 0.3 * v, 0.3, 1.1 * p), 0.04, 0.35)), [(0, 1), (0.2, 0.7), (0.5, 0.3), (1, 0)])


@sound("custodian.ambient", -24, 4, "Custodian grinds")
def _(R, v):
    p = R.uniform(0.95, 1.05)
    word = rec(["murmur_a", "murmur_b", "slow_voice", "murmur_a"][v], [0.2, 0.2, 0.4, 0.9][v], 0.6, [0.42, 0.42, 0.7, 0.4][v] * p, fade=(0.1, 0.4))
    return space(R, mix((rec("rock_scrape", 0.05 + 0.3 * v, 0.75, 0.55 * p, fade=(0.2, 0.5)), 0, 1), (word, 0.1, 0.5)), 0.9, 0.27, 1700)


@sound("custodian.crack", -18, 3, "Custodian cracks")
def _(R, v):
    p = [1, 0.93, 1.07][v]
    return mix((rec("ice_b", [2.45, 0.0, 1.25][v], 0.6, 0.75 * p), 0, 1), (hit("rocks", 4 * v + 1, 0.3, 0.6 * p), 0, 0.8), (hits(R, "pebbles", 5, 0.08, 0.12, 0.9, slow=1.2), 0.08, 0.4))


@sound("custodian.blink", -17, 3, "Custodian blinks")
def _(R, v):
    p = [1, 0.93, 1.07][v]
    pull = rec("swoosh", 0.1, 0.55, 0.9 * p, back=True, fade=(0.3, 0.01))
    return space(R, mix((pull, 0, 0.8), (hit("rocks", 4 * v, 0.4, 0.42 * p), 0.55, 1.1), (hits(R, "pebbles", 4, 0.06, 0.12, 0.8), 0.58, 0.4)), 0.9, 0.25, 1900)


@sound("custodian.open", -17, 2, "Custodian opens")
def _(R, v):
    # it lands from its blink (0.05 s), then the plates draw apart
    p = [1, 0.92][v]
    return space(R, mix((hit("rocks", 6 * v, 0.4, 0.45), 0.03, 1), (hit("step_dirt", 2 * v, 0.3, 0.45), 0.03, 0.6), (rec("rock_scrape", [0.1, 0.5][v], 0.8, 0.62 * p, fade=(0.1, 0.3)), 0.2, 0.9), (rec("ice_b", [0.0, 2.45][v], 0.5, 0.6), 0.2, 0.5), (rec("cow_b", 0.3, 0.6, 0.42), 0.6, 0.35)), 0.6, 0.2, 2000)


@sound("custodian.attack", -19, 3, "Custodian swings")
def _(R, v):
    # played as the slab lands
    p = [1, 0.93, 1.07][v]
    return shape(mix((hit("rocks", 5 * v, 0.35, 0.45 * p), 0, 1.2), (hit("step_dirt", 3 * v, 0.3, 0.5), 0, 0.6), (rec("rock_scrape", 0.2 + 0.3 * v, 0.4, 0.75 * p), 0.06, 0.4), (hits(R, "pebbles", 4, 0.06, 0.12, 0.8), 0.12, 0.3)), [(0, 1), (0.2, 0.7), (0.5, 0.3), (1, 0)])


@sound("custodian.hurt", -16, 4, "Custodian hurts")
def _(R, v):
    p = R.uniform(0.94, 1.06)
    return space(R, mix((hit("rocks", 3 * v, 0.35, 0.5 * p), 0, 1), (rec("ice_b", [0.0, 1.25, 2.45, 3.4][v], 0.3, 0.8 * p), 0, 0.6), (cry("cow_a", 0.45, 0.35, 0.55 * p), 0.01, 0.5)), 0.4, 0.17, 2100)


@sound("custodian.death", -12, 1, "Custodian crumbles")
def _(R, v):
    # 4.5 s: a groan let go as its plates begin to drop (they sound by themselves), on its knees at 2.5, apart at 3.6 to 4.4
    knees = mix((hit("rocks", 3, 0.5, 0.42), 0, 1), (unit(thump(R, 48, 0.35)), 0, 0.9), (rec("rock_scrape", 0.1, 0.6, 0.5, fade=(0.02, 0.4)), 0.05, 0.4))
    apart = mix(*[(hit("rocks", i * 3, 0.5, k), t, g) for i, (k, t, g) in enumerate([(0.5, 0, 0.7), (0.42, 0.25, 0.9), (0.36, 0.55, 1), (0.42, 0.8, 0.7)])])
    light = rec("sing_glass", 0.3, 2.6, [(0, 0.45), (0.8, 0.6), (1, 0.4)], fade=(0.9, 0.6))
    return space(R, mix((rec("cow_b", 0.2, 1.1, [(0, 0.5), (1, 0.3)], fade=(0.05, 1.5)), 0, 0.8), (light, 0.5, 0.3), (knees, 2.45, 1), (apart, 3.6, 1.2),
                        (rec("debris", 0.5, 1.6, 0.8, fade=(0.1, 1.0)), 3.6, 0.6), (rec("rocks", 0.3, 1.4, 0.8, fade=(0.1, 0.9)), 4.0, 0.6)), 1.4, 0.27, 2000)


@sound("custodian.wake", -15, 2, "Custodian wakes")
def _(R, v):
    # 1.6 s: something draws breath under the stone, its joints crack loose at 0.45, 0.8 and 1.1, and it is up at 1.35
    p = [1, 0.94][v]
    breath = rec("long_breath", 0.4 + 0.8 * v, 1.0, 0.55 * p, back=True, fade=(0.5, 0.15))
    cracks = mix(*[(rec("ice_b", [2.45, 0.0, 1.25][i], 0.4, (0.62 + 0.06 * i) * p), t, 0.6 + 0.15 * i) for i, t in enumerate((0.45, 0.8, 1.1))])
    up = mix((hit("rocks", 4 * v + 1, 0.4, 0.45 * p), 0, 1), (unit(thump(R, 46, 0.35)), 0, 0.8), (hits(R, "pebbles", 7, 0.06, 0.12, 0.8), 0.05, 0.5))
    return space(R, mix((breath, 0, 0.7), (rec("sing_glass", 0.4, 1.2, [(0, 0.4 * p), (1, 0.7 * p)], fade=(0.7, 0.1)), 0.15, 0.3), (cracks, 0, 0.9), (rec("rock_scrape", 0.1 + 0.4 * v, 0.8, 0.5 * p, fade=(0.2, 0.2)), 0.5, 0.6), (up, 1.35, 1.1)), 0.9, 0.25, 2100)


@sound("custodian.plate", -20, 4, "Plate falls")
def _(R, v):
    # lands at 0 s: a slab of purpur on stone, rocking once
    p = [1, 0.92, 1.08, 1.15][v]
    return space(R, mix((rec(["ceramic_a", "ceramic_c", "ceramic_d", "ceramic_e"][v], 0.0, 0.5, 0.55 * p, fade=(0.001, 0.3)), 0, 0.8), (hit("rocks", 3 * v, 0.35, 0.6 * p), 0, 1), (hit("rocks", 3 * v + 1, 0.25, 0.85 * p), 0.17, 0.45), (hits(R, "pebbles", 4, 0.05, 0.1, 0.9), 0.2, 0.3)), 0.5, 0.2, 2600)


@sound("custodian.loosen", -21, 3, "Custodian comes loose")
def _(R, v):
    p = [1, 0.93, 1.07][v]
    return mix((rec("rock_scrape", 0.1 + 0.4 * v, 0.4, 0.75 * p), 0, 0.8), (hits(R, "pebbles", 6, 0.08, 0.15, 0.8 * p, slow=1.2), 0.1, 0.8), (hit("rocks", 3 * v + 1, 0.25, 0.6), 0.35, 0.6))


@sound("custodian.step", -25, 4, STEP)
def _(R, v):
    return mix((hit("rocks", 3 * v, 0.4, 0.42), 0, 1), (rec("rock_scrape", 0.2 + 0.3 * v, 0.2, 0.7), 0.03, 0.4))


@sound("lith.drift", -25, 4, "Lith grinds along")
def _(R, v):
    p = R.uniform(0.94, 1.06)
    return mix((rec("rock_scrape", 0.02 + 0.12 * v, 1.3, 0.48 * p, fade=(0.7, 0.9)), 0, 1), (unit(rumble(R, 2.4, 28, 90)), 0, 0.5))


@sound("lith.dock", -18, 2, "Lith docks")
def _(R, v):
    p = [1, 0.92][v]
    return space(R, mix((rec("rock_scrape", 0.1, 0.45, 0.55 * p), 0, 0.7), (hit("rocks", 6 * v, 0.5, 0.33 * p), 0.6, 1.2), (rec("blast", 0, 0.8, 0.55 * p, fade=(0.001, 0.7)), 0.6, 0.5), (hits(R, "pebbles", 8, 0.07, 0.15, 0.7, slow=1.15), 0.65, 0.5)), 1.2, 0.27, 1600)


@sound("lith.undock", -20, 2, "Lith casts off")
def _(R, v):
    p = [1, 0.92][v]
    return space(R, mix((rec("ice_b", [0.0, 2.45][v], 0.5, 0.5 * p), 0, 0.9), (rec("rock_scrape", 0.2, 0.9, 0.52 * p, fade=(0.02, 1.0)), 0.06, 1)), 0.9, 0.25, 1700)


@sound("lith.hurt", -20, 4, "Lith cracks")
def _(R, v):
    p = R.uniform(0.94, 1.06)
    return mix((hit("rocks", 3 * v + 1, 0.4, 0.45 * p), 0, 1), (rec("ice_b", [0.0, 1.25, 2.45, 3.4][v], 0.4, 0.65 * p), 0, 0.6), (hits(R, "pebbles", 4, 0.08, 0.12, 0.8), 0.08, 0.35))


@sound("lith.crumble", -16, 2, "Lith crumbles")
def _(R, v):
    p = [1, 0.92][v]
    boulders = mix(*[(hit("rocks", i * 3 + v, 0.5, k * p), t, g) for i, (k, t, g) in enumerate([(0.35, 0.05, 1), (0.42, 0.5, 0.8), (0.38, 0.85, 0.9), (0.5, 1.5, 0.5)])])
    return space(R, mix((boulders, 0, 1.2), (rec("rocks", 0.3, 2.4, 0.75 * p, fade=(0.01, 1.2)), 0, 0.8), (rec("debris", 0.4, 2.0, 0.75, fade=(0.05, 1.2)), 0, 0.5)), 1.4, 0.27, 1700)


# ---------------------------------------------------------------- Soft, wet and drifting things


@sound("tear_frog.ambient", -26, 6, "Tear Frog croaks")
def _(R, v):
    p = R.uniform(0.94, 1.06)
    name, at, d, k = [("frog", 0, 0.5, 0.82), ("frog_c", 0.3, 0.5, 0.85), ("frog_b", 0, 0.45, 0.8), ("frog_c", 1.88, 0.55, 0.8), ("frog", 0, 0.5, 0.7), ("frog_c", 0.62, 0.35, 0.78)][v]
    one = rec(name, at, d, [(0, k * p), (1, 1.12 * k * p)])
    return space(R, mix((one, 0, 1), (rec("frog", 0, 0.45, 1.0 * p), 0.55, 0.6)) if v % 2 else one, 0.7, 0.22, 2400)


@sound("tear_frog.hurt", -17, 4, "Tear Frog hurts")
def _(R, v):
    p = R.uniform(0.94, 1.08)
    name, at, d = [("frog", 0, 0.45), ("frog_b", 0, 0.42), ("frog_c", 0.3, 0.4), ("frog", 0.05, 0.4)][v]
    return mix((cry(name, at, d, 1.25 * p, 1.35), 0, 1), (rec("wet_shake_b", 0.1, 0.25, 1.1), 0, 0.5))


@sound("tear_frog.death", -17, 2, "Tear Frog dies")
def _(R, v):
    p = [1, 0.92][v]
    return space(R, mix((rec("frog_c", [0.3, 1.88][v], 0.75, [(0, 1.25 * p), (1, 0.5 * p)]), 0, 1), (rec("squelch", 0.1, 0.5, 0.8), 0.6, 0.6), (rec("bubble_a", 0.2, 0.5, 0.8), 0.75, 0.4)), 0.6, 0.22, 2300)


@sound("tear_frog.step", -33, 5, STEP)
def _(R, v):
    return mix((hit("step_wet", v, 0.12, 1.3), 0, 1), (rec("lips_c", 0.02 * v, 0.1, 1.1), 0.01, 0.4))


@sound("tear_frog.jump", -27, 3, "Tear Frog leaps")
def _(R, v):
    p = R.uniform(0.92, 1.1)
    push = rec(["wet_shake_a", "wet_shake_b", "squelch"][v], [0.08, 0.1, 0.12][v], 0.3, 1.0 * p)
    return mix((push, 0, 1), (rec("swish_a", 0.05, 0.4, 0.95 * p), 0.05, 0.4), (rec("frog", 0.02, 0.22, 1.25 * p), 0.02, 0.4))


@sound("tear_frog.tongue", -27, 3, "Tear Frog's tongue lashes out")
def _(R, v):
    p = R.uniform(0.95, 1.1)
    smack = rec(["lips_b", "lips_c", "lips_a"][v], [0.12, 0, 0.1][v], 0.2, 1.05 * p)
    return mix((rec("swish_b", 0.14, 0.2, 1.1 * p), 0, 0.6), (smack, 0.1, 1), (rec("wet_shake_b", 0.12, 0.15, 1.5 * p), 0.1, 0.5))


@sound("tear_frog.eat", -25, 3, "Tear Frog swallows")
def _(R, v):
    gulp = rec("swallow", [1.55, 2.95, 4.05][v], 0.5, 0.95)
    return mix((rec(["lips_b", "lips_a", "lips_c"][v], 0, 0.3, 0.9), 0, 0.6), (gulp, 0.14, 1), (rec("frog", 0, 0.4, 0.8), 0.5, 0.3))


@sound("tear_cube.squish", -21, 4, "Tear Cube squishes")
def _(R, v):
    p = R.uniform(0.92, 1.08)
    return mix((rec(["squelch", "wet_shake_a", "slime", "wet_shake_b"][v], [0.1, 0.08, 0.75, 0.1][v], 0.4, [0.72, 0.68, 0.8, 0.68][v] * p), 0, 1), (hit("plop", 0, 0.25, 0.6 * p), 0.03, 0.5))


@sound("tear_cube.jump", -21, 4, "Tear Cube bounces")
def _(R, v):
    p = [0.72, 0.8, 0.86, 0.76][v]
    return mix((rec("balloon", 0.1 + 0.15 * v, 0.2, 0.5), 0, 0.25), (rec("wet_shake_a", 0.06, 0.32, [(0, 0.85 * p), (1, 1.35 * p)]), 0, 1), (rec("bubble_b", 0.12, 0.4, p), 0.08, 0.5))


@sound("tear_cube.hurt", -18, 4, "Tear Cube hurts")
def _(R, v):
    p = R.uniform(0.94, 1.08)
    return mix((rec(["wet_catch", "squelch", "wet_shake_b", "wet_catch"][v], [0.45, 0.1, 0.1, 0.5][v], 0.35, [0.85, 0.95, 0.85, 0.75][v] * p), 0, 1), (hit("slime", v, 0.25, 0.95 * p), 0, 0.6), (rec("wine_glass", 0.12, 0.25, 1.3 * p), 0, 0.15))


@sound("tear_cube.death", -18, 2, "Tear Cube bursts")
def _(R, v):
    p = [1, 0.9][v]
    return mix((rec("squelch", 0.1, 0.5, 0.75 * p), 0, 0.9), (rec("splash_b", 0.15, 1.1, 0.9 * p), 0.03, 1), (rec("bubble_a", 0.2, 0.7, 0.8), 0.35, 0.4))


@sound("tear_cube.merge", -20, 3, "Tear Cubes merge")
def _(R, v):
    p = [1, 0.92, 1.07][v]
    return mix((rec("squelch", 0.1, 0.55, 0.6 * p), 0, 1), (rec("big_gurgle", 0.6 + 1.2 * v, 0.6, 0.75 * p), 0.08, 0.6), (hit("plop", 0, 0.35, 0.45 * p), 0.3, 0.9))


@sound("tear_cube.drink", -20, 3, "Tear Cube drinks")
def _(R, v):  # it draws the pool up through its skin (a pour, run backwards), then one deep swallow
    p = R.uniform(0.95, 1.08)
    pull = rec("gurgle_pour", [0.2, 0.8, 1.4][v], 0.5, 0.85 * p, back=True, fade=(0.12, 0.05))
    gulp = rec("swallow", [1.55, 2.95, 4.05][v], 0.5, 0.6 * p)
    return mix((pull, 0, 0.8), (gulp, 0.42, 1), (rec("squelch", 0.1, 0.35, 0.7 * p), 0.4, 0.4))


@sound("tear_cube.attack", -21, 3, "Tear Cube slaps")
def _(R, v):
    p = [1, 0.92, 1.08][v]
    return mix((rec("wave_slap", 0.1, 0.4, 0.95 * p), 0, 0.8), (rec("wet_catch", 0.45, 0.35, 0.8 * p), 0, 1), (rec("lips_b", 0.12, 0.2, 0.6 * p), 0, 0.4))


@sound("tear_cube.gather", -19, 3, "Tear Cube gathers itself")
def _(R, v):  # it sinks and draws itself together: a slow wet squeeze, tightening
    p = [1.0, 0.92, 1.08][v]
    return mix((rec("wet_shake_a", 0.02, 0.55, 0.6 * p, back=True, fade=(0.1, 0.05)), 0, 1), (rec("big_gurgle", 1.4 + 0.3 * v, 0.8, 0.8 * p, fade=(0.1, 0.1)), 0, 0.6), (rec("wet_cloth", 0.6 + 1.7 * v, 0.45, 0.75 * p, fade=(0.1, 0.05)), 0, 0.6))


@sound("tear_cube.slam", -15, 3, "Tear Cube slams down")
def _(R, v):  # its whole weight on the ground: a deep thud, and the slap and spatter of it going flat
    p = [1.0, 0.92, 1.08][v]
    thud = ad(np.sin(TAU * np.cumsum(np.linspace(95, 42, n_of(0.35)) * p) / SR), 0.002, 0.3)
    return mix((unit(thud), 0, 1), (rec("squelch", 0.05, 0.45, 0.6 * p, fade=(0.005, 0.2)), 0.0, 0.9), (rec("wet_shake_b", 0.02, 0.55, 0.8 * p, fade=(0.01, 0.3)), 0.05, 0.5))


@sound("shellless_shulker.ambient", -23, 5, "Shellless Shulker whimpers")
def _(R, v):
    p = R.uniform(0.94, 1.06)
    return mix((rec("dog_whine", 0.3 + 0.5 * v, 0.5, [(0, 0.95 * p), (0.4, 1.08 * p), (1, 0.85 * p)], fade=(0.05, 0.2)), 0, 1), (rec("lips_a", 0.12, 0.3, 0.7), 0.1, 0.2))


@sound("shellless_shulker.hurt", -17, 4, "Shellless Shulker hurts")
def _(R, v):
    p = R.uniform(0.95, 1.07)
    return mix((cry("dog_whine", [0.4, 1.0, 1.6, 2.1][v], 0.42, 1.25 * p, 1.3), 0, 1), (cry("pig_squeal_a", 0.25 * v, 0.3, 0.9 * p), 0, 0.45), (rec("squelch", 0.1, 0.3, 1.0), 0, 0.5))


@sound("shellless_shulker.death", -16, 2, "Shellless Shulker dies")
def _(R, v):
    p = [1, 0.92][v]
    return mix((rec("dog_whine", [0.4, 1.5][v], 1.0, [(0, 1.3 * p), (0.2, 1.2 * p), (1, 0.55 * p)], fade=(0.01, 0.5)), 0, 1), (rec("pig_moan", 0.05, 0.6, [(0, 0.9 * p), (1, 0.5 * p)]), 0.05, 0.4), (rec("squelch", 0.1, 0.55, 0.65), 0.75, 0.8))


@sound("shellless_shulker.step", -32, 5, STEP)
def _(R, v):
    return rec(["lips_a", "wet_shake_a", "lips_c", "wet_shake_b", "lips_a"][v], [0.12, 0.08, 0.0, 0.1, 0.3][v], 0.17, [0.8, 1.1, 0.8, 1.15, 0.75][v])


@sound("shellless_shulker.lodge", -21, 3, "Shellless Shulker digs into the stone")
def _(R, v):
    p = [1, 0.93, 1.07][v]
    return mix((rec("squelch", 0.1, 0.35, 0.9 * p), 0, 0.8), (rec("rock_scrape", 0.2 + 0.4 * v, 0.35, 1.05 * p), 0.06, 0.8), (hit("rocks", 4 * v, 0.2, 0.85), 0.34, 0.9))


@sound("shellless_shulker.leave", -21, 3, "Shellless Shulker springs loose")
def _(R, v):
    p = [1, 0.93, 1.07][v]
    return mix((rec("cork", 0.65, 0.2, 0.75 * p), 0, 1), (rec("wet_shake_b", 0.1, 0.35, 0.95 * p), 0.02, 0.9), (hits(R, "pebbles", 4, 0.05, 0.1, 1.2), 0.04, 0.35))


@sound("end_brewer.ambient", -30, 4, "End Brewer clinks")
def _(R, v):
    return mix((hit("bottle_clink", v, 0.4, 0.95), 0, 0.8), (hit("flasks", v + 2, 0.3, 1.0), R.uniform(0.1, 0.22), 0.6), (rec("straw", 0.4 + 0.9 * v, 0.6, 0.75, fade=(0.1, 0.3)), 0.1, 0.45))


@sound("end_brewer.brew", -27, 4, "End Brewer bubbles")
def _(R, v):
    return mix((rec("straw", [0.2, 1.2, 2.1, 3.0][v], 1.4, [0.8, 0.75, 0.85, 0.7][v], fade=(0.2, 0.5)), 0, 1), (rec("gurgle", 0.8 * v, 1.2, 0.8, fade=(0.3, 0.5)), 0.1, 0.5))


@sound("end_brewer.hurt", -19, 4, "End Brewer hurts")
def _(R, v):
    p = R.uniform(0.94, 1.08)
    return mix((rec(["teacup", "wine_knock"][v % 2], 0, 0.3, 0.9 * p), 0, 0.8), (hit("bottles_b", v, 0.4, 0.95 * p), 0, 0.8), (rec("gurgle_pour", 0.3 + 0.4 * v, 0.35, 0.95), 0.03, 0.7))


@sound("end_brewer.death", -15, 2, "End Brewer shatters")
def _(R, v):
    return space(R, mix((rec(["beaker", "wine_glass"][v], [0, 0.12][v], 1.2, 0.92), 0, 1), (rec("bottle_smash", 0.12, 0.7, 0.95), 0.03, 0.6), (rec("gurgle_pour", [0.9, 0.2][v], 1.2, 0.95), 0.18, 0.55)), 0.3, 0.1, 5000)


@sound("end_brewer.step", -33, 5, STEP)
def _(R, v):
    return mix((hit("flasks", v, 0.12, 1.3), 0, 0.5), (hit("step_cave", v, 0.12, 1.3), 0, 0.8))


@sound("end_brewer.drink", -20, 3, "End Brewer drinks")
def _(R, v):
    return rec("chug", [0.25, 1.6, 3.0][v], 0.75, 0.9)


@sound("end_brewer.start", -20, 2, "End Brewer starts to brew")
def _(R, v):
    return mix((hit("plop", 0, 0.35, 0.8), 0, 0.9), (shape(rec("straw", [0.3, 2.2][v], 1.4, [(0, 0.7), (1, 1.05)], fade=(0.2, 0.4)), [(0, 0.3), (1, 1)]), 0.12, 1), (rec("teacup", 0, 0.35, 0.8), 0.02, 0.5))


@sound("end_brewer.ready", -23, 2, "End Brewer's potion is ready")
def _(R, v):
    return mix((rec("cork", 0.65, 0.2, 1.15), 0, 0.8), (rec("chime_one", 0, 0.9, 1.0, fade=(0.002, 0.7)), 0.12, 0.7), (rec("chime_one", 0, 0.9, [1.5, 1.335][v], fade=(0.002, 0.6)), 0.27, 0.7))


@sound("end_brewer.give", -20, 3, "End Brewer gives up a clump")
def _(R, v):
    p = [1, 0.93, 1.07][v]
    return mix((rec("squelch", 0.1, 0.4, 0.85 * p), 0, 1), (rec("cork", 0.65, 0.2, 0.9 * p), 0.25, 0.8), (rec("lips_a", 0.12, 0.25, 0.8), 0.05, 0.4))


@sound("end_brewer.refuse", -25, 3, "End Brewer refuses")
def _(R, v):
    return mix((rec("wine_knock", 0, 0.2, 0.85), 0, 0.9), (rec("wine_knock", 0, 0.2, 0.78), 0.12, 0.8), (rec("big_gurgle", 0.6 + 1.2 * v, 0.35, [(0, 1.0), (1, 0.7)]), 0.04, 0.6))


@sound("end_brewer.swell", -17, 1, "End Brewer swells into an Ingestor")
def _(R, v):
    churn = shape(rec("gurgle", 0.5, 1.4, [(0, 1.1), (1, 0.55)], fade=(0.3, 0.3)), [(0, 0.3), (0.9, 1), (1, 0.7)])
    return mix((churn, 0, 1), (rec("creak_b", 0.4, 1.0, [(0, 1.0), (1, 0.6)], fade=(0.3, 0.2)), 0.05, 0.4), (rec("bowed_glass", 0.1, 1.0, [(0, 1.1), (1, 0.55)], fade=(0.4, 0.3)), 0.1, 0.3), (rec("squelch", 0.1, 0.6, 0.5), 1.25, 1.1), (rec("wine_knock", 0, 0.35, 0.5), 1.3, 0.5))


@sound("end_brewer.fill", -22, 3, "End Brewer fizzes")
def _(R, v):  # gunpowder: a pour of grit, then the brew takes it with a hiss
    p = [1, 0.95, 1.06][v]
    return mix((rec("sandpaper", 0.2 + 0.3 * v, 0.3, 1.3 * p, fade=(0.03, 0.15)), 0, 0.5), (hit("plop", 0, 0.25, 0.95 * p), 0.1, 0.6), (rec("fizz", 0.1, 0.9, 1.05 * p, fade=(0.05, 0.6)), 0.16, 1), (rec("creak_b", 0.4, 0.4, 0.8 * p, fade=(0.1, 0.2)), 0.3, 0.3))


@sound("end_brewer.overfill", -17, 1, "End Brewer strains to hold it all in")
def _(R, v):  # it balloons (0 to 0.4 s), the cork leaps, and is slammed home (0.72 s, the clip's)
    grow = shape(rec("balloon", 0.1, 0.55, [(0, 0.6), (1, 1.0)], fade=(0.02, 0.1)), [(0, 0.5), (1, 1)])
    return mix((grow, 0, 0.8), (rec("gurgle", 0.5, 0.7, [(0, 0.7), (1, 1.2)], fade=(0.05, 0.2)), 0, 0.9), (rec("bowed_glass", 0.1, 0.6, [(0, 0.7), (1, 1.2)], fade=(0.1, 0.2)), 0.05, 0.3),
               (rec("cork", 0.65, 0.2, 0.7), 0.34, 1.0), (rec("wine_knock", 0, 0.4, 0.6), 0.72, 1.1), (hit("bottles_b", 1, 0.5, 0.8), 0.74, 0.6), (rec("fizz", 0.2, 0.8, 0.9, fade=(0.2, 0.5)), 0.5, 0.35))


@sound("end_brewer.fuse", -19, 2, "End Brewer is about to burst")
def _(R, v):  # 1.5 s (ChargeSounds): fizz, creak and rattling cork, all climbing until it bursts
    x = mix((rec("fizz", 0.1, 1.9, [(0, 0.8), (1, 1.5)], fade=(0.02, 0.03)), 0, 1), (rec("balloon", 0.05, 1.0, [(0, 0.6), (1, 1.2)], fade=(0.1, 0.03)), 0.35, 0.5),
            (rec("straw", 0.4 + v, 1.75, [(0, 0.8), (1, 1.4)], fade=(0.05, 0.03)), 0, 0.6), (rec("bowed_glass", 0.1, 1.4, [(0, 0.8), (1, 1.6)], fade=(0.4, 0.03)), 0.08, 0.3),
            *[(rec("cork", 0.65, 0.1, 1.2 + 0.1 * i), 1.5 - 0.3 * (5 - i) * 0.86 ** i, 0.25 + 0.08 * i) for i in range(5)])
    return shape(x[:int(1.5 * SR)], [(0, 0.35), (0.7, 0.75), (1, 1)])


@sound("end_brewer.burst", -12, 2, "End Brewer bursts")
def _(R, v):  # cork and glass at 0, the brew slapping down round it
    return space(R, mix((rec("bottle_smash", 0.12, 0.8, 0.8), 0, 1), (rec("blast", 0.0, 0.7, 0.8, fade=(0.002, 0.5)), 0, 0.6), (rec("window_break", 0.0, 0.9, [0.95, 1.05][v], fade=(0.002, 0.5)), 0.02, 0.6),
                        (rec(["splash_a", "splash_b"][v], 0.0, 0.8, 0.8, fade=(0.002, 0.4)), 0.03, 0.9), (hits(R, "glass_a", 5, 0.09, 0.2, 1.1), 0.3, 0.3)), 0.3, 0.12, 6000)


@sound("end_brewer.bud", -22, 2, "End Brewer buds")
def _(R, v):
    return mix((rec("wet_shake_b", 0.1, 0.4, 0.95), 0, 0.8), (rec("cork", 0.65, 0.2, [1.1, 1.25][v]), 0.3, 0.9), (rec("teacup", 0, 0.3, 1.3), 0.38, 0.5))


@sound("ingestor.ambient", -27, 4, "Ingestor churns")
def _(R, v):
    p = R.uniform(0.94, 1.06)
    return mix((rec("gurgle", 0.2 + 0.9 * v, 1.3, 0.6 * p, fade=(0.4, 0.8)), 0, 1), (rec("big_gurgle", 0.6 + 0.9 * v, 0.9, 0.55 * p, fade=(0.3, 0.6)), 0.3, 0.7))


@sound("ingestor.hurt", -17, 4, "Ingestor hurts")
def _(R, v):
    p = R.uniform(0.94, 1.06)
    return mix((rec("wine_knock", 0, 0.4, 0.5 * p), 0, 0.8), (hit("bottles_b", v, 0.5, 0.6 * p), 0, 0.6), (cry("pig_moan", 0.05 + 0.08 * v, 0.45, 0.62 * p), 0.01, 0.8), (rec("squelch", 0.1, 0.4, 0.6 * p), 0, 0.6))


@sound("ingestor.death", -14, 2, "Ingestor shatters")
def _(R, v):
    moan = rec("pig_moan", 0.05, 0.75, [(0, 0.6), (1, 0.4)])
    return space(R, mix((rec("window_break", 0, 2.3, [0.68, 0.74][v]), 0, 1), (rec("bottles", [0.1, 1.05][v], 0.9, 0.7), 0.06, 0.7), (rec("big_gurgle", [0.6, 3.3][v], 1.5, 0.75), 0.25, 0.7), (moan, 0, 0.5)), 0.5, 0.15, 3500)


@sound("ingestor.step", -25, 4, STEP)
def _(R, v):
    return mix((hit("step_wet", v, 0.25, 0.6), 0, 0.8), (hit("step_dirt", 3 * v, 0.25, 0.55), 0, 0.9), (rec("gurgle", 0.6 + v, 0.2, 0.7), 0.05, 0.35))


@sound("ingestor.gulp", -18, 3, "Ingestor gulps")
def _(R, v):
    p = [1, 0.92, 1.07][v]
    return mix((rec("swallow", [1.55, 2.95, 4.05][v], 0.5, 0.5 * p), 0, 1.2), (rec("chug", [0.25, 1.6, 3.0][v], 0.5, 0.55 * p), 0.15, 0.7), (rec("squelch", 0.1, 0.5, 0.6 * p), 0, 0.6))


@sound("ingestor.pour", -20, 2, "Ingestor pours itself out")
def _(R, v):
    return mix((rec("gurgle_pour", [0.15, 0.9][v], 1.2, 0.85, fade=(0.03, 0.3)), 0, 1), (rec("splash_b", 0.15, 1.0, 0.7), 0.15, 0.5), (rec("big_gurgle", 1.0 + v, 0.8, 0.8), 0, 0.5))


@sound("ingestor.grow", -21, 2, "Ingestor's harvest rises")
def _(R, v):
    return mix((shape(rec("gurgle", 0.6 + 1.5 * v, 1.0, [(0, 0.55), (1, 1.05)], fade=(0.2, 0.2)), [(0, 0.4), (1, 1)]), 0, 1), (rec("creak_a", 0.5 + v, 0.9, [(0, 0.6), (1, 0.95)], fade=(0.3, 0.2)), 0.1, 0.35), (hit("plop", 0, 0.35, 0.6), 1.15, 0.7))


@sound("ingestor.shrink", -19, 1, "Ingestor shrinks back")
def _(R, v):
    return mix((rec("spray_c", 0.05, 0.85, [(0, 1.0), (1, 0.55)], fade=(0.01, 0.6)), 0, 0.6), (rec("gurgle", 1.0, 0.9, [(0, 0.6), (1, 1.2)]), 0, 0.9), (rec("squelch", 0.1, 0.4, 0.75), 0.75, 1))


@sound("void_drifter.ambient", -25, 6, "Void Drifter calls")
def _(R, v):
    p = R.uniform(0.95, 1.05)
    name, at, d, bend = [("wolf", 0.4, 0.8, [(0, 0.55), (0.6, 0.8), (1, 0.74)]), ("dove", 0.5, 0.55, [(0, 0.5), (1, 0.34)]), ("howler", 0.8, 1.0, [(0, 0.8), (0.4, 1.05), (1, 0.72)]), ("dove", 1.8, 0.55, [(0, 0.36), (1, 0.52)]), ("wolf", 1.6, 0.8, [(0, 0.78), (0.5, 0.6), (1, 0.74)]), ("cow_a", 0.4, 0.95, [(0, 0.8), (0.5, 1.05), (1, 0.75)])][v]
    call = rec(name, at, d, [(t, k * p) for t, k in bend], fade=(0.2, 0.6))
    return space(R, mix((call, 0, 1), (hits(R, "knuckles", 5, 0.05, 0.05, 1.3, slow=0.9), 0.2, 0.1)) if v % 2 else call, 1.8, 0.5, 2200)


@sound("void_drifter.hurt", -17, 4, "Void Drifter hurts")
def _(R, v):
    p = R.uniform(0.95, 1.06)
    call = cry(["cow_a", "cow_b", "cow_a", "cow_b"][v], 0.4 + 0.08 * v, 0.55, [1.25, 1.15, 1.35, 1.2][v] * p, 1.25)
    return space(R, mix((call, 0, 1), (cry("wolf", 0.6, 0.45, 1.0 * p, 1.2), 0, 0.6), (rec("wave_slap", 0.1, 0.4, 0.9), 0, 0.35)), 0.6, 0.2, 2800)


@sound("void_drifter.death", -16, 2, "Void Drifter dies")
def _(R, v):
    p = [1, 0.93][v]
    return space(R, mix((rec(["howler", "wolf"][v], [0.9, 0.5][v], 1.3, [(0, 1.05 * p), (0.15, 1.15 * p), (1, 0.42 * p)], fade=(0.02, 1.0)), 0, 1), (rec("cow_b", 0.3, 1.0, [(0, 0.8), (1, 0.4)], fade=(0.1, 0.8)), 0.2, 0.5)), 2.0, 0.48, 2200)


@sound("void_drifter.leap", -20, 3, "Void Drifter leaps")
def _(R, v):
    p = [1, 0.93, 1.07][v]
    return space(R, mix((rec("swoosh", 0, 1.2, 0.85 * p), 0, 1), (rec("wolf", 0.4 + 0.5 * v, 0.5, [(0, 0.55 * p), (1, 0.95 * p)], fade=(0.1, 0.3)), 0.05, 0.45), (rec("splash_a", 0.02, 0.6, 1.0), 0, 0.2)), 0.9, 0.25, 2800)


@sound("void_drifter.splash", -19, 3, "Void Drifter splashes")
def _(R, v):
    p = [1, 0.93, 1.07][v]
    return mix((rec("splash_b", 0.15, 1.2, 0.75 * p), 0, 1), (rec("wave_slap", 0.1, 0.6, 0.6 * p), 0, 0.8), (rec("bubble_a", 0.2, 0.8, 0.7), 0.35, 0.4), (unit(thump(R, 65, 0.25)), 0, 0.3))


@sound("void_drifter.rear", -17, 3, "Void Drifter rears up")
def _(R, v):  # 1.1 s: a rising moan, with tears running off it
    p = [1, 0.93, 1.07][v]
    call = shape(rec(["cow_a", "howler", "cow_b"][v], [0.4, 0.8, 0.3][v], 1.05, [(0, 0.5 * p), (1, 1.05 * p)], fade=(0.08, 0.08)), [(0, 0.5), (1, 1)])
    return space(R, mix((call, 0, 1), (rec("water_basin", 9.8 + 0.8 * v, 1.0, 0.8 * p, fade=(0.05, 0.1)), 0, 0.7)), 0.9, 0.3, 2600)


@sound("void_drifter.slam", -13, 3, "Void Drifter slams down")
def _(R, v):  # its whole length, flat, at 0 s, and the wave of it going out
    p = [1, 0.93, 1.07][v]
    return space(R, mix((rec("wave_slap", 0.0, 0.6, 0.5 * p, fade=(0.002, 0.3)), 0, 1), (rec("splash_b", 0.15, 1.2, 0.6 * p), 0, 1), (unit(thump(R, 50, 0.35)), 0, 0.6), (rec("water_shore", 0.5 + v, 1.3, 0.8 * p, fade=(0.2, 0.7)), 0.1, 0.6)), 0.9, 0.25, 3000)


@sound("void_drifter.eat", -22, 3, "Void Drifter eats")
def _(R, v):
    p = [1, 0.93, 1.07][v]
    return mix((rec("meat", [0.2, 2.2, 0.75][v], 0.55, 0.85 * p), 0, 1), (rec("lips_a", 0.12, 0.3, 0.7), 0.18, 0.6), (rec("dove", 0.8 + 0.5 * v, 0.25, 0.5), 0.5, 0.35))


@sound("breath_grazer.ambient", -25, 5, "Breath Grazer hums")
def _(R, v):
    p = R.uniform(0.94, 1.06)
    at = [0.4, 0.8, 1.2, 0.6, 1.0][v]
    hum = rec("blown_bottle", at, 1.5, [(0, 0.9 * p), (0.5, [1.12, 1.05, 1.18, 0.98, 1.1][v] * p), (1, 0.88 * p)], fade=(0.3, 0.7))
    chest = rec("cow_a", 0.35, 1.0, [(0, 0.48 * p), (0.5, 0.58 * p), (1, 0.46 * p)], fade=(0.4, 0.8))
    return space(R, mix((hum, 0, 0.8), (chest, 0, 1)), 1.2, 0.3, 1900)


@sound("breath_grazer.hurt", -18, 4, "Breath Grazer hurts")
def _(R, v):
    p = R.uniform(0.95, 1.06)
    return space(R, mix((cry(["cow_a", "cow_b"][v % 2], 0.4, 0.55, [0.85, 0.75, 0.95, 0.85][v] * p, 1.15), 0, 1), (rec("spray_c", 0.05, 0.5, 0.7 * p), 0, 0.4)), 0.6, 0.2, 2300)


@sound("breath_grazer.death", -17, 2, "Breath Grazer dies")
def _(R, v):
    p = [1, 0.93][v]
    return space(R, mix((rec(["cow_b", "cow_a"][v], [0.2, 0.35][v], 1.1, [(0, 0.8 * p), (0.2, 0.75 * p), (1, 0.38 * p)], fade=(0.02, 1.0)), 0, 1), (rec("dying_breath", 1.0, 2.6, [(0, 1.0), (1, 0.7)], fade=(0.4, 1.4)), 0.5, 0.5), (rec("spray_c", 0.05, 0.85, 0.42, fade=(0.02, 1.2)), 0.1, 0.35)), 1.5, 0.35, 1900)


@sound("breath_grazer.pop", -19, 3, "Breath orb pops")
def _(R, v):
    p = [1, 0.92, 1.08][v]
    return mix((rec("cork", 0.65, 0.3, 0.75 * p), 0, 1), (rec("spray_b", 0.25, 0.55, 0.65 * p, fade=(0.003, 0.5)), 0.01, 0.6), (rec("bubble_b", 0.12, 0.3, 0.9), 0.01, 0.4))


@sound("breath_grazer.exhale", -27, 3, "Breath Grazer breathes out")
def _(R, v):
    return space(R, mix((rec("lion_breath", [2.6, 0.5, 2.8][v], 1.1, 0.75, fade=(0.2, 0.7)), 0, 1), (rec("long_breath", 0.8 + 0.4 * v, 1.0, 0.7, fade=(0.2, 0.8)), 0, 0.6)), 0.7, 0.2, 1900)


@sound("breath_grazer.call", -15, 3, "Breath Grazer calls its herd")
def _(R, v):  # a lowing bellow that climbs, with the bottle hum of its body under it
    p = [1, 0.93, 1.06][v]
    a = rec(["cow_a", "cow_b", "cow_a"][v], [0.1, 0.1, 0.15][v], 1.3, [(0, 0.62 * p), (0.35, 0.86 * p), (1, 0.6 * p)], fade=(0.04, 0.6))
    return space(R, mix((a, 0, 1), (rec("blown_bottle", 0.5 + 0.3 * v, 1.4, [(0, 0.75 * p), (0.4, 1.0 * p), (1, 0.7 * p)], fade=(0.1, 0.6)), 0.05, 0.7)), 1.4, 0.32, 2200)


@sound("breath_grazer.swell", -18, 2, "Breath Grazers swell")
def _(R, v):  # emptied in a sigh, then everything stretching: about 1.4 s, as long as the wind-up
    p = [1, 0.93][v]
    return mix((rec("long_breath", 0.8 + 0.3 * v, 0.6, 0.8 * p, fade=(0.03, 0.35)), 0, 0.7), (rec("balloon", 0.1 + 0.15 * v, 0.8, [(0, 0.5 * p), (1, 0.85 * p)], fade=(0.1, 0.1)), 0.55, 0.5),
               (rec("blown_bottle", 0.6, 0.85, [(0, 0.6 * p), (1, 1.3 * p)], fade=(0.35, 0.06)), 0.55, 1))


@sound("breath_grazer.inhale", -15, 3, "Breath Grazers suck in air")
def _(R, v):  # a gale dragged through wide mouths; played once a second, each running into the next
    p = [1, 0.94, 1.06][v]
    return mix((rec("gale", 0.4 + 1.3 * v, 1.7, 1.25 * p, fade=(0.3, 0.6)), 0, 1), (rec("tube_roar", 0.3 + 0.4 * v, 1.6, 0.9 * p, fade=(0.3, 0.6)), 0, 0.8),
               (rec("blown_bottle", 0.5 + 0.3 * v, 1.5, 0.7 * p, fade=(0.3, 0.6)), 0, 0.5))


@sound("breath_grazer.gulp", -16, 3, "Breath Grazer gulps and spits")
def _(R, v):  # shut on you at 0 s, spat out a quarter of a second later
    p = [1, 0.92, 1.08][v]
    return mix((rec("swallow", 0.1, 0.35, 0.65 * p), 0, 0.9), (unit(thump(R, 60, 0.2)), 0, 0.7), (rec("wet_catch", 0.45, 0.35, 0.65 * p), 0, 0.7),
               (rec("cork", 0.65, 0.3, 0.55 * p), 0.22, 0.9), (rec("spray_c", 0.05, 0.6, 0.6 * p, fade=(0.003, 0.4)), 0.23, 0.8))


@sound("breath_grazer.choke", -17, 3, "Breath Grazer chokes")
def _(R, v):
    p = [1, 0.92, 1.08][v]
    return mix((rec("horse_blow", 0.05 + 0.05 * v, 0.5, 0.75 * p), 0, 1), (rec("gargle", 0.4 + 0.3 * v, 0.6, 0.7 * p, fade=(0.02, 0.3)), 0.12, 0.7),
               (cry(["cow_b", "cow_a"][v % 2], 0.4, 0.35, 1.0 * p, 1.1), 0.0, 0.5), (rec("horse_blow", 0.15, 0.45, 0.85 * p), 0.6, 0.7))


@sound("puffwisp.ambient", -31, 5, "Puffwisp sighs")
def _(R, v):
    p = [1, 0.92, 1.08, 1.15, 0.86][v]
    whistle = rec("blown_bottle", 0.4 + 0.4 * v, 1.5, [(0, 2.2 * p), (0.4, 2.6 * p), (1, 2.1 * p)], fade=(0.2, 0.4))
    return space(R, mix((whistle, 0, 0.8), (rec("long_breath", 0.6 + 0.35 * v, 0.9, 1.25, fade=(0.2, 0.4)), 0, 0.7)), 0.7, 0.26, 3500)


@sound("puffwisp.hurt", -21, 4, "Puffwisp puffs")
def _(R, v):
    p = R.uniform(0.93, 1.08)
    return mix((rec("spray_b", 0.22 + 0.04 * v, 0.35, 0.95 * p), 0, 0.9), (cry("dove", [0.7, 1.4, 2.2, 3.0][v], 0.25, 1.35 * p, 1.35), 0, 0.7))


@sound("puffwisp.pop", -20, 3, "Puffwisp pops")
def _(R, v):
    p = [1, 0.92, 1.08][v]
    return mix((rec("cork", 0.65, 0.2, 1.2 * p), 0, 1), (rec("spray_b", 0.25, 0.5, 1.0 * p, fade=(0.003, 0.4)), 0.01, 0.55), (rec("bubble_b", 0.12, 0.25, 1.4 * p), 0, 0.4))


@sound("puffwisp.pulse", -29, 3, "Puffwisp pulses")
def _(R, v):
    p = [1, 0.93, 1.07][v]
    return mix((rec("low_woosh", 0, 0.55, 1.1 * p, fade=(0.05, 0.25)), 0, 0.9), (rec("long_breath", 0.9 + 0.4 * v, 0.5, 1.1 * p, fade=(0.08, 0.3)), 0, 0.5))


@sound("void_mote.ambient", -40, 5, "Void Mote chimes")
def _(R, v):
    k = [1.0, 1.122, 1.335, 1.498, 0.891][v]
    return space(R, mix((rec("chime_one", 0.03, 2.2, 1.4 * k, fade=(0.12, 1.0)), 0, 1), (rec("tiny_chimes_a", 0.3 * v, 0.6, 1.2, fade=(0.1, 0.4)), 0.1, 0.12)), 1.0, 0.4, 6000)


@sound("void_mote.hurt", -30, 3, "Void Mote flickers")
def _(R, v):
    return mix((rec("glass_c", 0.02, 0.2, [1.3, 1.45, 1.6][v]), 0, 0.5), (rec("tiny_chimes_b", 0.1 + 0.2 * v, 0.4, 1.15, fade=(0.002, 0.25)), 0, 0.9))


@sound("void_mote.death", -29, 2, "Void Mote fades")
def _(R, v):
    return space(R, mix((rec("chime_one", 0.0, 1.4, [(0, [1.6, 1.42][v]), (1, 0.6)], fade=(0.01, 1.0)), 0, 1), (rec("tiny_chimes_a", 0.4 * v, 1.0, [(0, 1.2), (1, 0.7)], fade=(0.02, 0.7)), 0.03, 0.4)), 1.0, 0.4, 5500)


@sound("sky_dragon.growl", -11, 4, "Veilwing calls")
def _(R, v):
    p = R.uniform(0.95, 1.05)
    a = rec(["wolf", "dino_hiss", "wolf", "dino_hiss"][v], [0.2, 1.35, 1.5, 1.5][v], [1.3, 1.6, 1.3, 1.5][v], [(0, 0.55 * p), (0.3, 0.8 * p), (1, 0.5 * p)], fade=(0.2, 0.9))
    b = rec("lion_c", [0.1, 0.3, 1.2, 0.2][v], 1.3, [(0, 0.75 * p), (0.3, 0.95 * p), (1, 0.6 * p)], fade=(0.1, 0.6))
    return space(R, mix((a, 0, 0.8), (b, 0.03, 0.9), (rec("gale", 0.8 * v, 2.0, 0.9, fade=(0.5, 0.8)), 0, 0.3)), 1.8, 0.35, 2200)


@sound("sky_dragon.hurt", -11, 4, "Veilwing hurts")
def _(R, v):
    p = R.uniform(0.94, 1.06)
    name, at, dur, k = [("beast_roar", 0.3, 1.1, 0.95), ("raptor_growl", 1.9, 1.15, 0.9), ("lion_a", 0.45, 1.1, 1.15), ("beast_roar", 0.4, 0.9, 1.1)][v]
    roar = rec(name, at, dur, [(0, k * p), (0.2, k * p * 1.25), (1, k * p * 0.85)])
    cry = rec("pig_scream_b", 0.5 + 0.3 * v, 0.7, [(0, 0.55 * p), (0.25, 0.75 * p), (1, 0.45 * p)])  # a scream over the chest
    return space(R, mix((roar, 0, 1), (cry, 0.02, 0.42)), 0.8, 0.22, 2600)


@sound("sky_dragon.death", -8, 1, "Veilwing dies")
def _(R, v):
    cry = rec("beast_roar", 0.3, 1.3, [(0, 0.7), (0.25, 0.95), (1, 0.6)])
    high = rec("pig_scream_b", 0.3, 2.0, [(0, 0.5), (0.2, 0.72), (1, 0.38)])
    fall = rec("lion_a", 0.3, 1.5, [(0, 0.85), (1, 0.5)])
    last = rec("dying_breath", 1.3, 3.2, [(0, 0.9), (1, 0.65)])
    return space(R, mix((cry, 0, 1), (high, 0.03, 0.4), (fall, 1.35, 0.8), (shape(last, [(0, 0.2), (0.2, 1), (1, 0)]), 2.6, 0.45), (unit(rumble(R, 4, 28, 90)), 0, 0.2)), 2.4, 0.35, 2000)


@sound("sky_dragon.flap", -19, 5, "Veilwing flaps")
def _(R, v):
    p = R.uniform(0.93, 1.07)
    return mix((rec("flap_a", 0.12, 0.5, 0.78 * p), 0, 1), (rec("low_woosh", 0, 0.58, 0.8 * p), 0.02, 0.8), (rec("swish_a", 0.05, 0.5, 0.8 * p), 0.05, 0.3))


@sound("sky_dragon.slam", -11, 3, "Veilwing's claws land")
def _(R, v):
    return dragon_slam(R, 1.2, v)


@sound("sky_dragon.moult", -20, 3, "Veilwing rubs its skin off")
def _(R, v):  # scale dragged along rock, and the old hide giving
    drag = rec("rock_scrape", 0.1 + 0.3 * v, 0.9, [0.6, 0.54, 0.66][v], fade=(0.12, 0.3))
    return mix((drag, 0, 0.6), (rec("cloth_rip", 0.5 + 0.6 * v, 0.8, 0.5, fade=(0.1, 0.3)), 0.25, 0.8), (rec("low_growl", 0.4 + 0.8 * v, 0.9, 0.85, fade=(0.2, 0.4)), 0.1, 0.3))


@sound("sky_dragon.shoot", -13, 3, "Veilwing spits breath")
def _(R, v):
    p = [1, 0.93, 1.06][v]
    return space(R, mix((rec("dino", 0.05, 0.55, [(0, 1.05 * p), (1, 0.75 * p)]), 0, 0.8), (rec("torch", [1.15, 2.9, 1.15][v], 0.75, 0.8 * p), 0.02, 1), (rec("spray_c", 0.05, 0.6, 0.6 * p), 0.05, 0.4)), 0.8, 0.22, 2800)


@sound("skyray.ambient", -34, 5, "Skyray flutters")
def _(R, v):
    p = R.uniform(0.94, 1.07)
    return space(R, rec("moth_wings", [0.02, 0.6, 1.15, 3.1, 3.85][v], 0.55, 1.1 * p, fade=(0.03, 0.2)), 0.5, 0.18, 5500)


@sound("skyray.hurt", -23, 4, "Skyray hurts")
def _(R, v):
    p = [0.85, 0.95, 0.76, 1.03][v]
    cry = rec("starling", [0.0, 0.2, 0.05, 0.12][v], [0.42, 0.35, 0.4, 0.3][v], [(0, p), (0.3, 1.12 * p), (1, 0.85 * p)])
    return space(R, mix((cry, 0, 1), (rec("pigeon_wings", 1.0 + 0.5 * v, 0.35, 1.5), 0.02, 0.4)), 0.4, 0.18, 4500)


@sound("skyray.death", -22, 2, "Skyray dies")
def _(R, v):
    p = [1, 0.92][v]
    return space(R, mix((rec("pigeon_wings", 0.95, 0.7, [(0, 1.5), (1, 0.8)], fade=(0.01, 0.4)), 0, 1), (rec("rat_b", 0.05, 0.35, [(0, 1.4 * p), (1, 0.8 * p)]), 0, 0.6)), 0.5, 0.18, 4500)


@sound("skyray.carry", -20, 3, "Skyrays carry you")
def _(R, v):
    # the whole pack's wings at once, and the air they drag rushing up behind
    p = [1, 0.93, 1.07][v]
    return space(R, mix((rec("low_woosh", 0, 0.58, 0.42 * p, fade=(0.1, 0.25)), 0, 1), (rec("swish_a", 0.05, 0.5, 0.65 * p), 0.12, 0.5), (rec("moth_wings", 0.6, 1.2, 0.95 * p, fade=(0.1, 0.5)), 0.05, 0.6)), 0.9, 0.24, 5000)


@sound("moonfish.carry", -20, 3, "Moonfish lift you")
def _(R, v):
    p = [1, 0.94, 1.07][v]
    up = rec("bubble_a", 0.1, 0.95, [(0, 0.8 * p), (1, 1.5 * p)], fade=(0.05, 0.4))
    return space(R, mix((up, 0, 1), (rec("straw", 0.4, 0.9, [(0, 1.0 * p), (1, 1.6 * p)], fade=(0.05, 0.4)), 0.15, 0.6), (rec("chime_one", 0.05, 1.4, 1.5 * p, fade=(0.1, 0.7)), 0.1, 0.3)), 1.0, 0.28, 5000)


@sound("moonfish.ambient", -34, 5, "Moonfish bubbles")
def _(R, v):
    p = R.uniform(0.93, 1.08)
    bub = rec(["bubble_a", "bubble_b", "straw", "bubble_a", "straw"][v], [0.2, 0.1, 0.4, 0.3, 2.0][v], 0.55, [1.0, 1.1, 1.35, 1.2, 1.5][v] * p, fade=(0.02, 0.2))
    return space(R, mix((bub, 0, 1), (rec("chime_one", 0.05, 1.0, 1.8 * p, fade=(0.1, 0.5)), 0.05, 0.18)), 0.6, 0.24, 4500)


@sound("moonfish.hurt", -23, 4, "Moonfish hurts")
def _(R, v):
    p = R.uniform(0.94, 1.08)
    return mix((rec(["lips_b", "wet_shake_b", "lips_c", "wet_shake_a"][v], [0.12, 0.1, 0.0, 0.08][v], 0.25, 1.2 * p), 0, 0.9), (rec("bubble_b", 0.12, 0.35, 1.5 * p), 0.02, 0.8), (cry("squid", [0.15, 2.0, 0.6, 3.4][v], 0.25, 1.3 * p), 0.01, 0.35))


@sound("moonfish.death", -21, 3, "Moonfish pops")
def _(R, v):
    p = [1, 0.92, 1.08][v]
    return mix((rec("cork", 0.65, 0.2, 1.35 * p), 0, 1), (rec("lips_a", 0.12, 0.3, 1.0), 0.02, 0.5), (rec("bubble_a", 0.2, 0.7, 1.25 * p), 0.05, 0.7),
               # the fish that was in it swims up (skylife/Skyfish.STAR) and is a star
               (rec("bubble_b", 0.12, 0.5, [(0, 1.3 * p), (1, 2.2 * p)]), 0.55, 0.35), (rec("chime_one", 0.05, 0.9, 2.3 * p, fade=(0.01, 0.6)), 1.12, 0.4), (rec("chime_one", 0.05, 0.9, 3.4 * p, fade=(0.01, 0.6)), 1.22, 0.25))


# ---------------------------------------------------------------- The Rasp: a gecko's chirp, a file, dry little feet

@sound("rasp.ambient", -25, 5, "Rasp chirps")
def _(R, v):
    p = [1.0, 1.12, 0.94, 1.06, 0.9][v]
    n = 2 + v % 3
    chirps = [(rec("gecko", [0.08, 2.68, 0.4][(v + i) % 3], [0.16, 0.17, 0.32][(v + i) % 3], [(0, p), (0.4, 1.12 * p), (1, 0.85 * p)], fade=(0.01, 0.08)), 0.24 * i, 1 - 0.18 * i) for i in range(n)]
    return space(R, mix(*chirps), 0.6, 0.22, 5200)


@sound("rasp.hurt", -20, 4, "Rasp hurts")
def _(R, v):
    p = [1.25, 1.38, 1.15, 1.3][v]
    return space(R, mix((rec("gecko", [0.08, 2.68][v % 2], 0.17, [(0, p), (0.2, 1.35 * p), (1, 0.8 * p)], fade=(0.002, 0.08)), 0, 1), (rec("cat_rasp", 0.3 + 0.2 * v, 0.2, 1.7 * p, fade=(0.002, 0.1)), 0, 0.6)), 0.4, 0.18, 5200)


@sound("rasp.death", -20, 2, "Rasp dies")
def _(R, v):  # a chirp that runs down; it rolls over at 0.45 s
    p = [1.1, 1.0][v]
    cry = rec("gecko", [2.68, 0.08][v], 0.18, [(0, 1.0 * p), (0.3, 0.8 * p), (1, 0.4 * p)], fade=(0.003, 0.1))
    return space(R, mix((cry, 0, 1), (rec("cloth_flap", 1.2, 0.3, 1.3 * p, fade=(0.005, 0.15)), 0.45, 0.6), (rec("sandpaper", 0.6 + v, 0.35, 1.1, fade=(0.03, 0.2)), 0.4, 0.4)), 0.7, 0.25, 4200)


@sound("rasp.step", -34, 5, STEP)
def _(R, v):
    return hits(R, "mints", 2, 0.05, 0.05, [1.3, 1.45, 1.2, 1.38, 1.26][v])


@sound("rasp.leap", -25, 3, "Rasp leaps")
def _(R, v):  # claws let go, and the fans snap open at 0.15 s
    p = [1.2, 1.3, 1.1][v]
    return space(R, mix((rec("sandpaper", 0.4 + v, 0.12, 1.5 * p, fade=(0.003, 0.05)), 0, 0.6), (rec("cloth_flap", 1.2 + 1.5 * v, 0.4, 1.35 * p, fade=(0.005, 0.2)), 0.12, 1), (rec("swish_b", 0.02, 0.3, 1.2 * p), 0.15, 0.5)), 0.5, 0.2, 4800)


@sound("rasp.land", -27, 3, "Rasp lands")
def _(R, v):  # feet at 0.12 s with its clip
    p = [1.1, 1.2, 1.0][v]
    return mix((hits(R, "mints", 4, 0.018, 0.06, 1.1 * p), 0.1, 1), (rec("cloth_flap", 1.4 + 1.3 * v, 0.3, 1.2 * p, fade=(0.02, 0.15)), 0, 0.5))


@sound("rasp.startle", -20, 3, "Rasp flares")
def _(R, v):
    p = [1.0, 1.1, 0.92][v]
    return space(R, mix((rec("cat_rasp", 0.2 + 0.3 * v, 0.5, 1.6 * p, fade=(0.01, 0.2)), 0, 0.9), (rec("cloth_flap", 1.2 + 1.5 * v, 0.35, 1.5 * p, fade=(0.003, 0.2)), 0, 0.8), (rec("gecko", [0.08, 2.68, 0.08][v], 0.17, 1.5 * p, fade=(0.01, 0.1)), 0.12, 0.7)), 0.5, 0.2, 5200)


@sound("rasp.eat", -24, 3, "Rasp eats")
def _(R, v):  # a snap at 0.1 s, three dry chews
    p = [1.2, 1.3, 1.1][v]
    chew = [(rec("leaves_crumple", 0.2 + 0.3 * i + 0.2 * v, 0.14, 1.3 * p, fade=(0.005, 0.06)), 0.32 + 0.28 * i, 0.8 - 0.1 * i) for i in range(3)]
    return mix((hit("mints", v, 0.08, 0.9 * p), 0.1, 1), *chew)


@sound("rasp.rasp", -23, 4, "Rasp scrapes")
def _(R, v):  # its chin on loose skin: three strokes there and back, and a strip torn off
    p = [1.0, 1.08, 0.93, 1.03][v]
    strokes = [(rec("sandpaper", 0.3 + 0.5 * ((v + i) % 6), 0.2, [(0, (0.9 + 0.2 * (i % 2)) * p), (1, (1.1 - 0.2 * (i % 2)) * p)], fade=(0.03, 0.06)), 0.167 * i, 1 - 0.3 * (i % 2)) for i in range(6)]
    return space(R, mix(*strokes, (rec("leaves_crumple", 0.4 + 0.3 * v, 0.3, 1.0 * p, fade=(0.01, 0.12)), 1.25, 0.6)), 0.4, 0.15, 4800)


@sound("skylance.ambient", -33, 5, "Skylance sings")
def _(R, v):  # wind over the edge of a sail: a glass rim rubbed till it speaks, and the air the blade cuts under it
    p = R.uniform(0.94, 1.06)
    edge = rec("sing_glass", 1.0 + 3.2 * v, 0.9, [(0, 1.15 * p), (0.4, 1.4 * p), (1, 1.2 * p)], fade=(0.2, 0.35))
    cut = rec("whoosh_long", 0.6 + 0.6 * v, 0.8, 1.3 * p, fade=(0.2, 0.3))
    return space(R, mix((edge, 0, 0.6), (cut, 0.05, 0.8)), 0.9, 0.3, 5000)


@sound("skylance.hurt", -23, 4, "Skylance hurts")
def _(R, v):
    p = [1.2, 1.32, 1.1, 1.4][v]
    yelp = rec("starling", [0.1, 0.0, 0.15, 0.05][v], [0.26, 0.3, 0.24, 0.28][v], [(0, p), (0.2, 1.25 * p), (1, 0.8 * p)])
    return space(R, mix((yelp, 0, 1), (rec("swish_b", 0.02, 0.3, 1.5 * p), 0, 0.7)), 0.4, 0.2, 5200)


@sound("skylance.death", -22, 2, "Skylance dies")
def _(R, v):  # the note it sang slides off, and the sail falls slack
    p = [1, 0.9][v]
    fall = rec("scream_high", 0.1 + 0.4 * v, 1.1, [(0, 1.5 * p), (0.1, 1.7 * p), (1, 0.6 * p)], fade=(0.01, 0.6))
    rim = rec("sing_glass", 4.0 + 5 * v, 1.0, [(0, 1.5 * p), (1, 0.5 * p)], fade=(0.02, 0.7))
    return space(R, mix((fall, 0, 0.5), (rim, 0, 0.6), (rec("pigeon_wings", 1.0 + 0.4 * v, 0.6, 1.2), 0.05, 0.7), (rec("cloth_flap", 1.2 + 3 * v, 0.9, 0.9, fade=(0.05, 0.6)), 0.3, 0.6)), 0.9, 0.3)


@sound("skylance.poise", -20, 3, "Skylance takes aim")
def _(R, v):  # a second: the sail runs up, and the rim of it is rubbed higher and higher till it all but breaks
    p = [1, 1.07, 0.94][v]
    edge = shape(rec("sing_glass", 1.0 + 3.2 * v, 1.0, [(0, 1.0 * p), (1, 1.9 * p)], fade=(0.08, 0.04)), [(0, 0.25), (1, 1)])
    return space(R, mix((rec("cloth_flap", 1.2 + 1.5 * v, 0.35, 1.3 * p, fade=(0.005, 0.15)), 0, 0.9), (edge, 0.05, 0.9), (rec("pigeon_wings", 1.0 + 0.4 * v, 0.7, 1.6 * p, fade=(0.1, 0.1)), 0.2, 0.5)), 0.5, 0.2, 5200)


@sound("skylance.thrust", -18, 3, "Skylance charges")
def _(R, v):  # a thrown blade
    p = [1, 1.08, 0.93][v]
    return space(R, mix((rec("swish_b", 0.0, 0.4, 1.1 * p, fade=(0.002, 0.2)), 0, 1), (rec("whoosh_long", 0.6 + 0.6 * v, 0.6, 1.7 * p, fade=(0.01, 0.35)), 0, 0.8), (rec("sing_glass", 1.0 + 3.2 * v, 0.35, [(0, 1.9 * p), (1, 1.1 * p)], fade=(0.002, 0.25)), 0, 0.4)), 0.5, 0.2, 5200)


@sound("skylance.stick", -17, 3, "Skylance gets stuck")
def _(R, v):  # the bill goes in to the hilt at 0 s and hums there
    p = [1, 0.93, 1.08][v]
    hum = rec("bowl_high", 0.02, 0.7, [(0, 1.5 * p), (1, 1.4 * p)], fade=(0.002, 0.5))
    return space(R, mix((hits(R, "rocks", 2, 0.02, 0.12, 1.1 * p), 0, 1), (hit("branch", v, 0.15, 0.8 * p), 0, 0.8), (hum, 0.01, 0.45), (rec("cloth_flap", 1.2 + 1.5 * v, 0.4, 1.5 * p, fade=(0.02, 0.2)), 0.08, 0.5)), 0.4, 0.18, 4200)


@sound("gloamfish.ambient", -34, 5, "Gloamfish hums")
def _(R, v):  # deep water with a lamp in it: a slow gulp, and a glass note that swells and goes out
    p = R.uniform(0.92, 1.07)
    lamp = rec("bowl_high", 0.4 + 0.5 * v, 1.0, 0.62 * p, fade=(0.5, 0.9))
    return space(R, mix((rec(["bubble_a", "bubble_b"][v % 2], 0.12, 0.6, 0.62 * p, fade=(0.02, 0.3)), 0, 1), (rec("swallow", 0.3 + 0.8 * v, 0.4, 0.6 * p), 0.2, 0.4), (lamp, 0.12, 0.35)), 1.4, 0.4, 2400)


@sound("gloamfish.hurt", -23, 4, "Gloamfish hurts")
def _(R, v):
    p = [1, 1.1, 0.92, 1.05][v]
    return space(R, mix((rec(["wet_shake_a", "wet_shake_b"][v % 2], 0.02, 0.4, 0.85 * p), 0, 1), (rec("squelch", 0.1, 0.4, 1.1 * p), 0, 0.7), (rec("frog_b", 0.0, 0.3, 0.7 * p), 0.02, 0.6)), 0.6, 0.22, 3200)


@sound("gloamfish.death", -22, 2, "Gloamfish goes out")
def _(R, v):  # the lamp pops, and what it held bubbles away
    p = [1, 0.88][v]
    lamp = rec("bowl_high", 0.02, 1.4, [(0, 0.8 * p), (1, 0.55 * p)], fade=(0.002, 1.0))
    return space(R, mix((hit("wine_knock", 0, 0.3, 0.8 * p), 0, 0.8), (lamp, 0, 0.5), (rec("squelch", 0.1, 0.5, 0.7 * p), 0.03, 0.9), (rec("fizz", 1.0 + 2 * v, 1.0, 0.7 * p, fade=(0.1, 0.8)), 0.15, 0.6)), 1.2, 0.35, 2600)


@sound("tideray.ambient", -32, 4, "Tideray ripples")
def _(R, v):
    p = R.uniform(0.55, 0.68)
    return space(R, mix((rec("water_basin", [9.6, 10.6, 12.4, 14.0][v], 0.9, [(0, p), (0.5, 1.15 * p), (1, 0.85 * p)], fade=(0.25, 0.4)), 0, 1), (rec("low_woosh", 0, 0.55, 0.7, fade=(0.1, 0.3)), 0.15, 0.5)), 0.9, 0.3, 1900)


@sound("tideray.hurt", -23, 4, "Tideray hurts")
def _(R, v):
    p = R.uniform(0.85, 1.0)
    return space(R, mix((rec(["wet_shake_a", "wet_shake_b", "wave_slap", "squelch"][v], 0.02, 0.32, p), 0, 1), (rec("bubble_b", 0.2, 0.4, 1.1 * p), 0.04, 0.6)), 0.5, 0.22, 2800)


@sound("tideray.death", -22, 2, "Tideray dies")
def _(R, v):
    p = [0.8, 0.72][v]
    return space(R, mix((rec("wave_slap", 0.0, 0.7, p, fade=(0.005, 0.3)), 0, 1), (rec("big_gurgle", 1.4, 1.1, [(0, 0.9), (1, 0.55)], fade=(0.05, 0.5)), 0.15, 0.6)), 1.0, 0.35, 2000)


@sound("tideray.stir", -24, 3, "Tideray shakes off silt")
def _(R, v):
    # sand sliding off a wide back, then the water it pushes
    p = [1, 0.92, 1.07][v]
    return space(R, mix((rec("wet_shake_a", 0.0, 0.5, 0.7 * p, fade=(0.01, 0.2)), 0, 0.9), (rec("water_basin", 9.9 + v, 0.8, [(0, 0.5 * p), (0.4, 0.9 * p), (1, 0.6 * p)], fade=(0.05, 0.4)), 0.08, 0.9), (rec("bubble_a", 0.2, 0.6, 1.2 * p), 0.2, 0.4)), 0.7, 0.25, 2600)


@sound("tideray.raise", -20, 3, "Tideray raises its tail")
def _(R, v):  # 0.8 s: the tail drags water up over its back, and the spine at the end of it rattles
    p = [1, 0.92, 1.07][v]
    drag = shape(rec("water_basin", 9.9 + v, 0.75, [(0, 0.6 * p), (1, 1.25 * p)], fade=(0.05, 0.08)), [(0, 0.4), (1, 1)])
    return space(R, mix((drag, 0, 1), (hits(R, "pencils", 9, 0.045, 0.05, 1.3 * p), 0.3, 0.5), (rec("bubble_b", 0.1, 0.5, 1.2 * p), 0.1, 0.4)), 0.5, 0.2, 3200)


@sound("tideray.lash", -17, 3, "Tideray stings")
def _(R, v):  # a whip under water, at 0 s
    p = [1, 0.93, 1.08][v]
    return space(R, mix((rec(["swish_b", "swish_c", "swish_b"][v], 0.0, 0.3, 0.8 * p, fade=(0.002, 0.12)), 0, 1), (rec("wave_slap", 0.0, 0.4, 1.4 * p, fade=(0.002, 0.2)), 0, 0.9), (hit("celery", 0, 0.12, 1.2 * p), 0, 0.6)), 0.5, 0.22, 3200)


@sound("bellfish.ambient", -31, 4, "Bellfish burbles")
def _(R, v):
    p = R.uniform(0.62, 0.75)
    return space(R, mix((rec(["bubble_a", "bubble_b", "straw", "bubble_a"][v], [0.2, 0.1, 0.4, 0.3][v], 0.55, p, fade=(0.02, 0.2)), 0, 1), (rec("lips_a", 0.05, 0.25, 0.7 * p, fade=(0.02, 0.15)), 0.3, 0.3)), 0.9, 0.3, 2200)


@sound("bellfish.hurt", -23, 4, "Bellfish hurts")
def _(R, v):
    p = R.uniform(0.8, 0.95)
    return space(R, mix((rec(["lips_b", "wet_shake_b", "lips_c", "wet_shake_a"][v], [0.12, 0.1, 0.0, 0.08][v], 0.25, p), 0, 1), (rec("bubble_b", 0.12, 0.35, 1.1 * p), 0.02, 0.8)), 0.5, 0.22, 2800)


@sound("bellfish.death", -21, 2, "Bellfish bursts")
def _(R, v):
    p = [0.85, 0.77][v]
    return space(R, mix((rec("cork", 0.6, 0.25, 0.75 * p, fade=(0.002, 0.1)), 0, 1), (rec("big_gurgle", 1.4, 1.1, [(0, 1.2 * p), (1, 0.7 * p)], fade=(0.02, 0.5)), 0.03, 0.9)), 1.0, 0.32, 2400)


@sound("bellfish.gulp", -21, 3, "Bellfish gulps air")
def _(R, v):
    # the pout breaks the surface, then one long swallow as the brow swells (0.95 s in the clip)
    p = [1, 0.93, 1.07][v]
    return mix((rec("lips_a", 0.02, 0.25, 0.8 * p), 0.3, 0.6), (rec("gurgle_pour", 0.4 + 0.5 * v, 0.6, [(0, 0.8 * p), (1, 1.3 * p)], fade=(0.05, 0.1)), 0.45, 0.8), (rec("cork", 0.6, 0.2, 0.7 * p, fade=(0.002, 0.08)), 0.95, 0.9))


@sound("bellfish.pop", -29, 3, "Bubble pops")
def _(R, v):  # the bubble it plays with, gone at a touch
    return unit(rec("plop", 0.0, 0.3, (2.1, 2.3, 2.5)[v]))


@sound("bellfish.give", -20, 3, "Bellfish gives its air")
def _(R, v):
    p = [1, 0.93, 1.07][v]
    return space(R, mix((rec("big_gurgle", 1.35, 0.9, [(0, 0.9 * p), (1, 1.6 * p)], fade=(0.01, 0.4)), 0, 1), (rec("bubble_a", 0.2, 0.7, 1.4 * p), 0.25, 0.6), (rec("balloon", 0.6, 0.45, 0.8 * p, fade=(0.02, 0.2)), 0, 0.35)), 0.7, 0.25, 3400)


@sound("deepwisp.ambient", -31, 4, "Deepwisp swells")
def _(R, v):
    p = R.uniform(0.6, 0.72)
    return space(R, mix((rec("balloon", 0.2, 0.8, [(0, p), (0.5, 0.8 * p), (1, 1.05 * p)], fade=(0.2, 0.4)), 0, 0.8), (rec("sing_glass", 1.4 + 2 * v, 1.4, 0.5, fade=(0.6, 0.7)), 0, 0.22)), 1.3, 0.4, 2000)


@sound("deepwisp.hurt", -23, 4, "Deepwisp hurts")
def _(R, v):
    p = R.uniform(0.85, 1.0)
    return space(R, mix((rec(["squelch", "slime_b", "lips_b", "lips_c"][v], [0.05, 1.9, 0.05, 0.0][v], 0.28, p), 0, 1), (rec("balloon", 0.5, 0.3, 1.2 * p), 0.02, 0.5)), 0.6, 0.25, 2800)


@sound("deepwisp.death", -22, 2, "Deepwisp folds up")
def _(R, v):
    p = [0.8, 0.72][v]
    return space(R, mix((rec("slime_b", 1.8, 1.0, [(0, p), (1, 0.6 * p)], fade=(0.02, 0.5)), 0, 1), (rec("sing_glass", 3 + 2 * v, 1.5, [(0, 0.55), (1, 0.4)], fade=(0.05, 1.0)), 0.05, 0.3), (rec("bubble_a", 0.2, 0.7, 0.8), 0.4, 0.5)), 1.3, 0.4, 2000)


@sound("deepwisp.clench", -20, 3, "Deepwisp clenches")
def _(R, v):
    # the bell shuts at once, and the water goes up in a rush
    p = [1, 0.93, 1.06][v]
    return space(R, mix((rec("wave_slap", 0.0, 0.5, 0.75 * p, fade=(0.002, 0.25)), 0, 1), (rec("balloon", 0.6, 0.45, 0.6 * p, fade=(0.005, 0.2)), 0, 0.8), (rec("big_gurgle", 1.4, 0.9, [(0, 0.8 * p), (1, 1.5 * p)], fade=(0.05, 0.4)), 0.08, 0.7)), 0.8, 0.28, 2600)


@sound("deepwisp.sting", -24, 3, "Deepwisp stings")
def _(R, v):
    p = [1, 1.1, 0.93][v]
    return space(R, mix((rec("celery", 0.02, 0.18, 1.7 * p, fade=(0.002, 0.08)), 0, 0.7), (rec("squelch", 0.05, 0.2, 1.5 * p, fade=(0.002, 0.1)), 0, 0.8), (rec("wine_glass", 0.0, 0.6, 1.6 * p, fade=(0.002, 0.45)), 0.01, 0.35)), 0.6, 0.25, 4200)


@sound("reedlance.ambient", -32, 4, "Reedlance creaks")
def _(R, v):
    p = R.uniform(0.62, 0.75)
    return space(R, mix((rec("creak_a", 0.6 + 0.9 * v, 0.7, p, fade=(0.15, 0.3)), 0, 0.8), (rec("bubble_b", 0.2, 0.4, 1.3), 0.35, 0.4)), 0.9, 0.3, 1900)


@sound("reedlance.hurt", -23, 4, "Reedlance hurts")
def _(R, v):
    p = R.uniform(0.9, 1.05)
    return space(R, mix((rec(["wet_shake_b", "squelch", "wave_slap", "wet_shake_a"][v], 0.02, 0.25, 1.15 * p), 0, 1), (rec("celery", 0.02, 0.2, 0.8 * p), 0, 0.6)), 0.5, 0.22, 3000)


@sound("reedlance.death", -22, 2, "Reedlance dies")
def _(R, v):
    p = [0.85, 0.76][v]
    return space(R, mix((rec("celery", 0.02, 0.3, 0.6 * p), 0, 0.7), (rec("wave_slap", 0.0, 0.7, 0.9 * p, fade=(0.005, 0.3)), 0.02, 0.8), (rec("gurgle", 1.0 + v, 1.1, [(0, 0.8), (1, 0.5)], fade=(0.05, 0.5)), 0.15, 0.6)), 1.0, 0.35, 2000)


@sound("reedlance.strike", -21, 3, "Reedlance strikes")
def _(R, v):
    p = [1, 0.93, 1.08][v]
    return space(R, mix((rec(["swish_b", "swish_c", "swish_b"][v], 0.0, 0.35, 0.6 * p, fade=(0.002, 0.15)), 0, 1), (rec("wave_slap", 0.0, 0.4, 1.2 * p, fade=(0.002, 0.2)), 0, 0.6)), 0.5, 0.22, 2800)


@sound("reedlance.snap", -20, 3, "Reedlance swallows")
def _(R, v):
    p = [1, 0.92, 1.07][v]
    return space(R, mix((rec("cork", 0.6, 0.2, 0.8 * p, fade=(0.002, 0.08)), 0, 1), (rec("lips_a", 0.02, 0.25, 0.8 * p), 0, 0.8), (rec("bubble_a", 0.2, 0.5, 1.3 * p), 0.06, 0.5)), 0.5, 0.22, 3200)


@sound("reedlance.coil", -20, 3, "Reedlance coils")
def _(R, v):  # 0.9 s: a green stalk bent farther than it should be
    p = [1, 0.93, 1.07][v]
    strain = shape(rec("creak_b", [0.2, 1.0, 0.5][v], 0.85, [(0, 0.55 * p), (1, 1.1 * p)], fade=(0.03, 0.05)), [(0, 0.4), (1, 1)])
    return space(R, mix((strain, 0, 1), (rec("water_basin", 9.6 + v, 0.8, [(0, 0.5 * p), (1, 0.9 * p)], fade=(0.1, 0.1)), 0, 0.7), (rec("celery", 0.02, 0.2, 0.7 * p), 0.6, 0.4)), 0.5, 0.2, 2800)


@sound("the_first.recoil", -19, 3, "The First recoil")
def _(R, v):
    p = [1, 0.93, 1.06][v]
    name, at = [("gasp_a", 0.0), ("gasp_b", 0.0), ("gasp_a", 0.0)][v]
    return space(R, mix((rec(name, at, 0.48, 0.7 * p), 0, 1), (rec("cow_a", 0.4, 0.6, [(0, 0.75 * p), (1, 0.5 * p)]), 0.05, 0.6), (rec("murmur_a", 0.2 + 0.4 * v, 0.4, 0.55 * p), 0.3, 0.5)), 1.0, 0.32, 1900)


@sound("threshold_keeper.crack", -17, 3, "Threshold Keeper cracks")
def _(R, v):
    p = [1, 0.93, 1.07][v]
    return space(R, mix((rec("ice_b", [0.0, 1.25, 2.45][v], 0.8, 0.7 * p), 0, 1), (hit("rocks", 5 * v, 0.3, 0.55 * p), 0, 0.8), (hits(R, "pebbles", 5, 0.09, 0.12, 0.8, slow=1.2), 0.1, 0.4)), 0.5, 0.17, 2600)


@sound("ingestor.give", -20, 3, "Ingestor gives up its harvest")
def _(R, v):
    p = [1, 0.93, 1.07][v]
    return mix((rec("squelch", 0.1, 0.55, 0.58 * p), 0, 1), (rec("big_gurgle", 0.6 + v, 0.4, 0.7), 0.1, 0.5), (rec("cork", 0.65, 0.25, 0.6 * p), 0.42, 0.9))


@sound("ingestor.refuse", -23, 3, "Ingestor refuses")
def _(R, v):
    return mix((rec("wine_knock", 0, 0.3, 0.55), 0, 0.9), (rec("wine_knock", 0, 0.3, 0.5), 0.17, 0.8), (rec("big_gurgle", 0.6 + v, 0.4, [(0, 0.8), (1, 0.5)]), 0.04, 0.8))


@sound("elder_wyrm.step", -24, 4, STEP)
def _(R, v):
    p = R.uniform(0.93, 1.07)
    return mix((hit("step_dirt", 2 * v, 0.3, 0.6 * p), 0, 1), (hit("rocks", v, 0.2, 0.55 * p), 0, 0.4), (rec("ground", 0.1 + 0.3 * v, 0.3, 0.7), 0.05, 0.3))


@sound("wyrm.lay", -25, 2, "Wyrm lays an egg")
def _(R, v):
    return mix((rec("wet_shake_b", 0.08, 0.35, 0.8 - 0.08 * v), 0, 0.8), (rec("squelch", 0.1, 0.45, 0.75), 0.05, 0.6), (hit("rocks", 2 + v, 0.2, 1.0), 0.3, 0.7), (rec("purr", 0.5 + v, 0.4, 0.9), 0.05, 0.35))


@sound("wyrm.egg_crack", -25, 4, "Wyrm egg cracks")
def _(R, v):
    return mix((hit("egg_a", 2 * v, 0.3, 0.85), 0, 1), (hit("egg_a", 2 * v + 5, 0.2, 1.05), 0.09, 0.5))


@sound("wyrm.egg_hatch", -20, 3, "Wyrm egg hatches")
def _(R, v):
    shell = mix((rec("egg_a", [0.05, 0.4, 1.0][v], 0.5, 0.75), 0, 1), (rec("egg_b", [2.3, 0.3, 2.9][v], 0.7, 0.85), 0.35, 0.9))
    peep = rec(["rat_b", "rat_a", "rat_b"][v], [0.05, 0.85, 1.5][v], 0.4, [(0, 0.4), (0.5, 0.55), (1, 0.42)])
    hiss = rec("raptor_growl", 1.8 + 0.2 * v, 0.6, 2.2)
    return mix((shell, 0, 1), (rec("squelch", 0.1, 0.4, 1.1), 0.5, 0.5), (peep, 0.85, 0.65), (hiss, 0.85, 0.3))


@sound("onlooker.ambient", -31, 5, "Onlooker hums")
def _(R, v):
    k = [1.0, 1.06, 0.94, 1.12, 0.89][v]
    rub = rec("bowed_glass", 0.1 + 0.35 * v, 1.4, [(0, 0.36 * k), (0.5, 0.39 * k), (1, 0.36 * k)], fade=(1.0, 1.4))
    hum = rec("blown_bottle", 0.5 + 0.2 * v, 1.5, 0.7 * k, fade=(0.8, 1.0))
    lid = mix((rec("lips_a", 0.12, 0.12, 0.8), 0, 1), (rec("lips_a", 0.3, 0.12, 0.7), 0.12, 0.8))
    return space(R, mix((rub, 0, 1), (hum, 0.4, 0.7), (lid, R.uniform(0.8, 1.8), 0.4)), 1.4, 0.32, 2200)


@sound("onlooker.hurt", -20, 4, "Onlooker flinches")
def _(R, v):
    p = R.uniform(0.92, 1.08)
    wet = rec(["squelch", "wet_shake_b", "wet_shake_a", "wet_shake_a"][v], [0.1, 0.1, 0.08, 0.12][v], 0.4, [0.75, 0.75, 0.7, 0.85][v] * p)
    cry = rec("squid", [0.15, 2.0, 0.6, 3.4][v], 0.45, [(0, 0.75 * p), (0.2, 0.95 * p), (1, 0.55 * p)])
    return space(R, mix((wet, 0, 1), (cry, 0.02, 0.7)), 0.4, 0.2, 2800)


@sound("onlooker.death", -17, 2, "Onlooker falls in")
def _(R, v):
    p = [1, 0.93][v]
    fall = rec("squid", [0.15, 2.0][v], 1.0, [(0, 0.95 * p), (1, 0.35 * p)], fade=(0.01, 0.3))
    pull = shape(rec("dying_breath", 1.2, 1.9, [(0, 0.8), (1, 1.5)], back=True), [(0, 0.15), (0.95, 1), (1, 0)])
    return space(R, mix((fall, 0, 1), (pull, 0, 0.6), (rec("squelch", 0.1, 0.6, 0.55), 1.55, 1), (rec("swallow", 4.05, 0.5, 0.5), 1.6, 0.6)), 1.2, 0.27, 2200)


@sound("onlooker.blink", -19, 3, "Onlooker blinks away")
def _(R, v):
    p = [1, 0.93, 1.07][v]
    return space(R, mix((rec("lips_a", 0.12, 0.15, 0.7 * p), 0, 1), (rec("lips_b", 0.12, 0.15, 0.65 * p), 0.06, 0.8), (rec("swish_a", 0.05, 0.5, [(0, 0.8 * p), (1, 1.6 * p)]), 0.05, 0.8), (rec("chime_run", 3.0 + 0.7 * v, 0.4, [(0, 0.7), (1, 1.3)], back=True), 0.03, 0.4)), 0.6, 0.27, 3500)


@sound("onlooker.draw", -23, 3, "Onlooker draws XP")
def _(R, v):
    p = [1, 0.94, 1.07][v]
    slurp = rec("dying_breath", [1.9, 1.26, 1.7][v], 0.8, [(0, 1.0 * p), (1, 1.4 * p)], fade=(0.15, 0.03))
    beads = rec("chime_run", [3.0, 3.7, 4.4][v], 0.75, [(0, 0.8 * p), (1, 1.15 * p)], back=True, fade=(0.35, 0.02))  # drops of XP going the wrong way
    return space(R, mix((slurp, 0, 0.8), (beads, 0.0, 0.75), (rec("swallow", [4.05, 3.0, 1.6][v], 0.4, 0.75 * p), 0.6, 1)), 0.5, 0.2, 4500)


@sound("onlooker.pay", -23, 3, "Onlooker pours XP")
def _(R, v):
    p = [1, 0.94, 1.07][v]
    return space(R, mix((rec("wet_shake_b", 0.08, 0.35, 0.8 * p), 0, 0.9), (rec("chime_run", [4.4, 3.7, 3.0][v], 1.0, 1.0 * p, fade=(0.01, 0.6)), 0.08, 1), (rec("dying_breath", 0.3, 0.6, 1.4 * p), 0, 0.3)), 0.6, 0.25, 5000)


@sound("onlooker.keep", -20, 1, "Onlooker sets a fallen player's XP in stone")
def _(R, v):
    pull = rec("dying_breath", 1.2, 1.9, [(0, 0.75), (1, 1.15)], fade=(0.6, 0.05))
    beads = rec("chime_run", 3.0, 2.0, [(0, 0.65), (1, 1.1)], back=True, fade=(0.9, 0.05))
    gulp = mix((rec("swallow", 3.69, 0.7, 0.6), 0, 1.3), (rec("squelch", 0.1, 0.5, 0.6), 0.1, 0.5))
    after = rec("chime_run", 4.5, 1.2, 0.5, fade=(0.05, 1.2))  # still ringing, inside
    return space(R, mix((pull, 0, 0.8), (beads, 0, 0.7), (gulp, 1.95, 1.2), (after, 2.4, 0.3)), 1.0, 0.25, 2800)


@sound("onlooker.aim", -19, 1, "Onlooker's pupil closes")
def _(R, v):
    # charges to 1.5 s, when it fires
    air = rec("dying_breath", 0.4, 1.7, [(0, 0.55), (1, 1.35)], fade=(0.5, 0.03))
    glass = rec("bowed_glass", 1.2, 1.7, [(0, 0.5), (1, 1.15)], fade=(0.5, 0.03))
    wet = mix(*[(rec("lips_a", 0.12, 0.12, 0.7 + 0.12 * i), 0.5 + 0.25 * i * (1 - 0.06 * i), 0.4 + 0.1 * i) for i in range(4)])  # the lids, drawing together
    x = mix((air, 0, 0.8), (glass, 0, 0.8), (wet, 0, 0.6))[: n_of(1.5)]
    return space(R, shape(x, [(0, 0.1), (0.7, 0.45), (0.97, 1), (1, 0.5)]), 0.3, 0.12, 4000)


@sound("onlooker.beam", -17, 2, "Onlooker fires")
def _(R, v):
    # fires at 0 s, holds for 2 s
    p = [1, 0.94][v]
    snap = mix((rec("ice_a", 0.2, 0.4, 0.8 * p), 0, 1), (rec("torch", 1.15, 0.5, 0.8 * p), 0, 0.8))
    howl = rec("bowed_glass", 0.3 + 0.4 * v, 2.2, [(0, 1.25 * p), (0.1, 0.95 * p), (1, 0.85 * p)], fade=(0.01, 0.35))
    burn = rec("torch", 1.15, 2.2, 0.6 * p, fade=(0.01, 0.4))
    low = rec("blown_bottle", 0.5, 2.2, 0.45 * p, fade=(0.02, 0.4))
    return space(R, mix((snap, 0, 1.1), (howl, 0, 0.7), (burn, 0, 0.6), (low, 0, 0.7)), 0.6, 0.2, 4000)


# ---------------------------------------------------------------- Small life and the Vaulter

@sound("scutter.ambient", -31, 5, "Scutter clicks")
def _(R, v):
    p = R.uniform(0.94, 1.08)
    return mix((hits(R, "mints", int(R.integers(4, 7)), 0.05, 0.04, 1.5 * p), 0, 1), (rec("cricket", 0.3 + 0.5 * v, 0.2, 1.1 * p), 0.22, 0.25))


@sound("scutter.hurt", -20, 4, "Scutter hurts")
def _(R, v):
    p = R.uniform(0.94, 1.08)
    return mix((cry("rat_a", [0.05, 0.1, 0.05, 0.1][v], 0.25, 1.3 * p, 1.2), 0, 1), (hit("nut", v, 0.12, 1.1 * p), 0, 0.8))


@sound("scutter.death", -20, 2, "Scutter dies")
def _(R, v):
    p = [1, 0.92][v]
    return mix((rec("rat_d", 0.2, 0.42, [(0, 1.35 * p), (0.2, 1.4 * p), (1, 0.6 * p)]), 0, 1), (hit("nut", v, 0.2, 0.8), 0, 0.7), (hits(R, "mints", 8, 0.035, 0.05, 1.3, slow=1.17), 0.2, 0.6))


@sound("scutter.curl", -25, 3, "Scutter rolls up")
def _(R, v):
    p = [1, 0.92, 1.08][v]
    return mix((rec("ant", 0.6 + v, 0.35, 1.2 * p), 0, 0.6), (hits(R, "mints", 6, 0.035, 0.05, 1.2 * p, slow=0.9), 0, 0.8), (hit("walnut", v, 0.15, 1.1 * p), 0.24, 1))


@sound("scutter.step", -34, 5, STEP)
def _(R, v):
    return hits(R, "mints", 4, 0.02, 0.03, 1.7)


@sound("scutter.dig", -25, 3, "Scutter turns something up")
def _(R, v):
    p = [1, 0.93, 1.07][v]
    return mix((rec("ground", 0.2 + 0.3 * v, 0.5, 1.4 * p), 0, 1), (hits(R, "pebbles", 4, 0.05, 0.08, 1.4), 0.15, 0.6), (hit("nut", v, 0.1, 1.2), 0.4, 0.8))


@sound("chorus_moth.ambient", -37, 5, "Chorus Moth flutters")
def _(R, v):
    p = R.uniform(0.92, 1.08)
    return rec("moth_wings", [0.02, 0.6, 1.15, 3.1, 3.85][v], 0.55, 0.85 * p, fade=(0.06, 0.25))


@sound("chorus_moth.eat", -28, 3, "Chorus Moth eats")
def _(R, v):
    return mix((hits(R, "celery_chew", 4, 0.09, 0.08, 1.7), 0, 0.7), (rec("moth_wings", (0.6, 1.15, 3.1)[v], 0.4, 1.1, fade=(0.05, 0.2)), 0.05, 0.4))


@sound("chorus_moth.lead", -27, 3, "Chorus Moths lead the way")
def _(R, v):  # many wings going up together, and the dust on them ringing a little
    wings = [(rec("moth_wings", (0.02, 0.6, 1.15, 3.1, 3.85)[(k + v) % 5], 0.55, R.uniform(0.85, 1.2), fade=(0.05, 0.25)), 0.13 * k, 0.6) for k in range(6)]
    return mix(*wings, (rec("tiny_chimes_a", 0.3 * v, 1.1, (1.25, 1.12, 1.4)[v], fade=(0.02, 0.5)), 0.1, 0.35))


@sound("chorus_moth.hurt", -24, 4, "Chorus Moth hurts")
def _(R, v):
    p = R.uniform(0.94, 1.08)
    return mix((cry("rat_b", [0.05, 0.85, 1.5, 0.3][v], 0.25, 1.5 * p, 1.6), 0, 0.8), (rec("moth_wings", 0.6 * (v % 3), 0.25, 1.2 * p), 0, 0.9))


@sound("chorus_moth.death", -24, 2, "Chorus Moth dies")
def _(R, v):
    p = [1, 0.9][v]
    return mix((rec("moth_wings", [3.8, 3.1][v], 0.6, [(0, 1.4 * p), (1, 0.55 * p)], fade=(0.005, 0.3)), 0, 1), (rec("rat_b", 0.05, 0.4, [(0, 1.6 * p), (1, 0.6 * p)]), 0, 0.5))


@sound("shardmole.ambient", -30, 5, "Shardmole snuffles")
def _(R, v):
    p = R.uniform(0.95, 1.08)
    return mix((rec("dog_sniff", [0.35, 0.85, 1.4, 1.95, 2.4][v], 0.75, 1.3 * p, fade=(0.01, 0.1)), 0, 1), (rec("pig_grunt", 0.18 + 0.1 * v, 0.3, 1.35 * p), 0.6, 0.45))


@sound("shardmole.hurt", -19, 4, "Shardmole hurts")
def _(R, v):
    p = R.uniform(0.95, 1.07)
    return mix((cry("pig_squeal_a", [0.0, 0.3, 0.6, 0.9][v], 0.35, 1.2 * p, 1.35), 0, 1), (rec("dog_sniff", 0.4, 0.2, 1.3), 0.2, 0.2), (hit("flasks", v, 0.2, 1.4 * p), 0, 0.3))


@sound("shardmole.death", -19, 2, "Shardmole dies")
def _(R, v):
    p = [1, 0.92][v]
    return mix((rec("pig_squeal_a", [0.0, 0.5][v], 0.75, [(0, 1.25 * p), (0.15, 1.3 * p), (1, 0.55 * p)]), 0, 1), (hits(R, "flasks", 5, 0.09, 0.25, 1.4), 0.4, 0.4), (rec("dog_sniff", 1.4, 0.3, 0.9), 0.75, 0.25))


@sound("shardmole.step", -34, 5, STEP)
def _(R, v):
    return mix((hit("step_dirt", 2 * v, 0.1, 1.4), 0, 1), (hit("stone_taps", v, 0.04, 1.6), 0.01, 0.4))


@sound("shardmole.burrow", -23, 3, "Shardmole digs in")
def _(R, v):
    p = [1, 0.93, 1.07][v]
    dig = shape(mix((rec("ground", 0.0, 1.55, 1.25 * p), 0, 1), (rec("ground", 0.1, 1.3, 0.95 * p), 0.12, 0.8)), [(0, 0.7), (0.4, 1), (1, 0)])
    return mix((dig, 0, 1), (hits(R, "pebbles", 9, 0.1, 0.12, 0.9), 0.05, 0.6), (hits(R, "step_dirt", 5, 0.17, 0.2, 0.7), 0, 0.5))


@sound("shardmole.emerge", -23, 3, "Shardmole climbs out")
def _(R, v):
    p = [1, 0.93, 1.07][v]
    dig = shape(rec("ground", 0.1 + 0.2 * v, 0.85, 1.25 * p), [(0, 0.1), (0.8, 1), (1, 0.6)])
    return mix((dig, 0, 1), (hits(R, "pebbles", 5, 0.08, 0.12, 1.0), 0.35, 0.7), (hits(R, "flasks", 3, 0.08, 0.15, 1.5), 0.55, 0.25), (rec("dog_sniff", 0.85, 0.35, 1.3), 0.72, 0.5))


@sound("vaulter.ambient", -26, 5, "Vaulter creaks")
def _(R, v):
    p = R.uniform(0.94, 1.06)
    return mix((rec("creak_a", 0.3 + 0.9 * v, 0.6, 0.9 * p, fade=(0.03, 0.2)), 0, 0.8), (rec("pig_moan", 0.05, 0.6, [(0, 0.85 * p), (0.5, 1.1 * p), (1, 0.9 * p)], fade=(0.08, 0.25)), 0.12, 0.6), (hit("celery", 0, 0.2, 0.7 * p), 0.7, 0.6))


@sound("vaulter.hurt", -18, 4, "Vaulter hurts")
def _(R, v):
    p = R.uniform(0.94, 1.06)
    cry = rec("pig_squeal_a", [0.0, 0.3, 0.6, 0.9][v], 0.38, [(0, 0.62 * p), (0.3, 0.78 * p), (1, 0.52 * p)])
    grunt = rec("pig_grunt", [0.18, 0.4, 0.18, 0.5][v], 0.35, 1.05 * p)
    return mix((cry, 0.01, 1), (grunt, 0, 0.6), (rec("celery", 0.06, 0.25, 0.6 * p), 0, 0.7))


@sound("vaulter.death", -18, 2, "Vaulter dies")
def _(R, v):
    p = [1, 0.92][v]
    return space(R, mix((rec("pig_squeal_a", 0.0, 0.85, [(0, 0.8 * p), (0.2, 0.85 * p), (1, 0.38 * p)]), 0, 1), (rec("creak_b", [0.2, 1.3][v], 0.8, [(0, 0.9), (1, 0.5)]), 0.2, 0.6), (hit("celery", 0, 0.35, 0.45), 1.15, 1), (hit("branch", 0, 0.3, 0.7), 1.15, 0.6)), 0.6, 0.18, 3000)


@sound("vaulter.step", -28, 5, "Vaulter inches along")
def _(R, v):
    p = R.uniform(0.94, 1.08)
    return mix((hit("celery", 0, 0.12, 0.9 * p), 0, 0.7), (rec("creak_a", 0.3 + 0.8 * v, 0.15, 1.2 * p), 0, 0.5), (hit("step_dirt", v, 0.12, 1.0), 0.05, 0.6))


@sound("vaulter.leap", -20, 3, "Vaulter leaps")
def _(R, v):
    p = [1, 0.93, 1.08][v]
    coil = rec("creak_a", 0.1 + 0.3 * v, 0.35, [(0, 0.7 * p), (1, 1.25 * p)])
    return mix((coil, 0, 0.7), (rec("celery", 0.05, 0.25, 0.6 * p), 0.16, 0.9), (rec("swoosh", 0, 0.9, 1.25 * p), 0.12, 1))


@sound("vaulter.land", -20, 3, "Vaulter lands")
def _(R, v):
    p = [1, 0.93, 1.07][v]
    return mix((hit("step_dirt", 3 * v, 0.3, 0.7 * p), 0, 1), (hit("celery", 0, 0.3, 0.55 * p), 0, 0.8), (rec("creak_b", 0.3 + 0.7 * v, 0.3, [(0, 1.0), (1, 0.7)]), 0.05, 0.4))


@sound("vaulter.eat", -22, 3, "Vaulter eats")
def _(R, v):
    return mix((rec("celery_chew", 0.05, 0.8, [0.9, 0.82, 1.0][v]), 0, 0.8), (rec("crunch", [0.45, 1.6, 2.4][v], 0.8, 0.88), 0.1, 0.9))


@sound("vaulter.refuse", -22, 3, "Vaulter turns away")
def _(R, v):
    p = [1, 0.93, 1.07][v]
    return mix((rec("pig_grunt", 0.15, 0.25, [(0, 1.0 * p), (1, 0.75 * p)]), 0, 1), (rec("pig_grunt", 0.4, 0.3, [(0, 0.85 * p), (1, 0.6 * p)]), 0.27, 0.9), (rec("creak_a", 0.5 + v, 0.3, 1.0), 0.05, 0.3))


@sound("vaulter.charge", -27, 3, "Vaulter charges")
def _(R, v):
    return mix((hit("celery", 0, 0.12, 1.3), 0, 0.6), (rec("chime_one", 0, 0.7, [1.5, 1.47, 1.53][v], fade=(0.004, 0.4)), 0.005, 1))


@sound("vaulter.butt", -15, 3, "Vaulter butts")
def _(R, v):  # its blunt front end meets you at 0 s: a hollow log swung
    p = [1, 0.93, 1.07][v]
    return mix((hit("branch", v, 0.3, 0.6 * p), 0, 1), (hit("celery", 0, 0.3, 0.45 * p), 0, 0.9), (hit("step_dirt", 3 * v, 0.3, 0.5 * p), 0, 0.9), (rec("pig_grunt", 0.18, 0.3, 1.0 * p), 0.03, 0.6))


# ---------------------------------------------------------------- Blows: a wind-up you can hear coming, then the strike
# (combat/SwingGoal). A strike sound starts 0.15 s before the blow lands, so its weight falls there.


@sound("seam_crawler.rear", -23, 3, "Seam Crawler rears")
def _(R, v):  # 0.4 s: the forelegs come up scraping, fangs spread
    breath = rec("raptor_growl", [0.3, 1.2, 2.1][v], 0.6, 1.7, fade=(0.08, 0.1))
    scrape = shape(rec("ground", [0.0, 0.3, 0.55][v], 0.42, [(0, 1.1), (1, 1.7)]), [(0, 0.2), (0.9, 1), (1, 0.2)])
    return mix((scrape, 0, 0.9), (hits(R, "stone_taps", 4, 0.07, 0.07, 1.5, slow=0.85), 0.05, 0.4), (breath, 0.02, 0.45))


@sound("seam_crawler.bite", -18, 3, "Seam Crawler bites")
def _(R, v):
    p = [1, 0.9, 1.12][v]
    return mix((rec("swish_a", 0.2, 0.22, 1.2 * p, fade=(0.1, 0.03)), 0, 0.35), (hit("celery", 0, 0.22, 0.75 * p), 0.15, 1), (hit("stone_taps", v, 0.12, 1.2 * p), 0.15, 0.8))


@sound("chime_crawler.rear", -25, 3, "Chime Crawler rears")
def _(R, v):
    p = [1, 1.1, 0.92][v]
    up = mix((bell("water_glass", [3, 5, 2][v], 0.3, back=True), 0, 0.6), (bell("water_glass", [5, 7, 5][v], 0.28, back=True), 0.14, 0.8))
    return mix((up, 0, 0.8), (glass_feet(R, 4, 0.08), 0, 0.5), (rec("cat_growl", 0.4 + 0.7 * v, 0.4, 1.8 * p, fade=(0.1, 0.08)), 0, 0.55))


@sound("chime_crawler.bite", -19, 3, "Chime Crawler bites")
def _(R, v):
    p = [1, 0.92, 1.1][v]
    return mix((rec("swish_a", 0.2, 0.22, 1.35 * p, fade=(0.1, 0.03)), 0, 0.3), (hit("celery", 0, 0.2, 0.95 * p), 0.15, 1), (glass_feet(R, 2, 0.02), 0.15, 0.5), (bell("water_glass", [8, 7, 5][v], 0.3), 0.15, 0.35))


@sound("chainbound_crawler.rear", -21, 3, "Chainbound Crawler rears")
def _(R, v):
    return mix((rec("chain_up", 0.02, 0.5, [0.95, 0.85, 1.05][v], fade=(0.02, 0.15)), 0, 0.7), (rec("slow_growl", 0.1 + 0.3 * v, 0.55, 1.05, fade=(0.08, 0.12)), 0.02, 0.6))


@sound("chainbound_crawler.bite", -17, 3, "Chainbound Crawler bites")
def _(R, v):
    p = [1, 0.92, 1.08][v]
    return mix((rec("swish_a", 0.2, 0.2, 0.9 * p, fade=(0.12, 0.03)), 0, 0.4), (hit("celery", 0, 0.25, 0.55 * p), 0.15, 1), (hit("chain_drop", 0, 0.4, 1.15 * p), 0.15, 0.6))


@sound("shellless_shulker.windup", -22, 3, "Shellless Shulker gapes")
def _(R, v):  # 0.5 s: the wet lid peels open, a rising whine under it
    whine = rec("pig_moan", 0.05, 0.6, [(0, 1.15), (1, [1.75, 1.6, 1.9][v])], fade=(0.08, 0.08))
    return mix((rec("lips_a", 0.05 + 0.15 * v, 0.4, 0.75), 0, 0.9), (whine, 0.02, 0.5), (rec("slime", 0.05 + 0.2 * v, 0.35, 1.2), 0.05, 0.4))


@sound("shellless_shulker.bite", -18, 3, "Shellless Shulker bites")
def _(R, v):
    p = [1, 0.9, 1.1][v]
    return mix((rec("squelch", 0.15, 0.2, 1.3 * p, fade=(0.1, 0.03)), 0, 0.3), (hit("lips_c", 0, 0.25, 0.7 * p), 0.15, 1), (unit(thump(R, 120 * p, 0.09)), 0.15, 0.6))


@sound("shellless_shulker.leap", -20, 3, "Shellless Shulker leaps")
def _(R, v):
    p = [1, 0.92, 1.08][v]
    return mix((rec("cork", 0.53, 0.3, 0.6 * p), 0, 0.6), (rec("wet_shake_a", 0.05, 0.4, 1.1 * p), 0, 0.6), (rec("pig_squeal_a", 0.7, 0.35, 1.35 * p), 0.03, 0.4))


@sound("shellless_shulker.splat", -18, 3, "Shellless Shulker splats")
def _(R, v):
    p = [1, 0.9, 1.08][v]
    return mix((rec("squelch", 0.05, 0.6, 0.75 * p), 0, 1), (unit(thump(R, 85 * p, 0.14)), 0, 0.7), (rec("pig_grunt", 0.1, 0.35, 1.3 * p), 0.08, 0.35))


# What vanilla's own Shulkers and Endermen do more in the End (endfolk/): kept with their nearest kin of ours.
@sound("shellless_shulker.shell_snap", -14, 3, "Shulker snaps shut")
def _(R, v):  # hits at once: shell on shell, hollow, and the soft one inside jolting
    p = [1, 0.92, 1.07][v]
    return mix((hit("rocks", [2, 6, 10][v], 0.3, 0.7 * p), 0, 1), (hit("ceramic_a", 0, 0.3, 0.6 * p), 0, 0.7), (rec("pipe_thump", 0.05, 0.3, 0.7 * p), 0, 0.7), (rec("squelch", 0.1, 0.3, 0.8 * p), 0.03, 0.3))


@sound("stilled.hurl", -16, 3, "Enderman throws a block")
def _(R, v):  # the block leaves its hands at once: air torn after it, a grunt under it
    p = [1, 0.93, 1.06][v]
    return mix((rec("swoosh", 0.45, 0.5, 0.6 * p, fade=(0.02, 0.2)), 0, 1), (rec("groan", 0.4 + 1.3 * v, 0.45, 0.8 * p, fade=(0.02, 0.2)), 0, 0.7), (hits(R, "pebbles", 4, 0.06, 0.1, 0.9), 0.08, 0.35))


@sound("shellward.rear", -20, 3, "Shellward rocks back")
def _(R, v):  # 0.55 s: stone drags on stone as the box tips
    return mix((rec("rock_scrape", [0.1, 0.5, 0.9][v], 0.55, 0.85, fade=(0.03, 0.08)), 0, 1), (rec("creak_a", 0.4 + 0.9 * v, 0.5, 0.7, fade=(0.05, 0.1)), 0.02, 0.4))


@sound("shellward.lunge", -22, 3, "Shellward lunges")
def _(R, v):
    return mix((rec("rock_scrape", [0.3, 0.7, 1.1][v], 0.25, 1.2, fade=(0.02, 0.08)), 0, 0.8), (rec("swoosh", 0.55, 0.35, 0.8, fade=(0.04, 0.1)), 0, 0.7), (rec("chain_drop", 0, 0.3, 1.1), 0.1, 0.4))


@sound("peeled.windup", -21, 3, "Peeled draws its arm back")
def _(R, v):  # 0.5 s: a breath dragged in, skin tearing over the shoulder
    gasp = rec("dying_breath", [0.4, 1.6, 2.8][v], 0.55, 1.15, back=True, fade=(0.12, 0.03))
    return space(R, mix((gasp, 0, 1), (rec("cloth_rip", 0.6 + 0.9 * v, 0.4, 0.7, fade=(0.05, 0.1)), 0.05, 0.5)), 0.3, 0.12, 2800)


@sound("peeled.swipe", -18, 4, "Peeled swipes")
def _(R, v):
    p = [1, 0.9, 1.1, 0.95][v]
    grunt = rec("male_death", [0.02, 0.85, 1.2, 0.02][v], 0.3, 0.7 * p)
    return mix((rec("swish_a", 0.05, 0.6, 0.75 * p, fade=(0.03, 0.06)), 0, 1), (rec("cloth_rip", 1.4 + 0.5 * v, 0.25, 1.1 * p), 0.12, 0.4), (grunt, 0.1, 0.4))


@sound("peeled.stretch", -18, 3, "Peeled's arm stretches")
def _(R, v):  # 0.85 s: sinew pulled long, creaking higher
    p = [1, 0.92, 1.06][v]
    sinew = rec("creak_b", [0.2, 0.9, 1.6][v], 0.9, [(0, 0.7 * p), (1, 1.4 * p)], fade=(0.08, 0.05))
    skin = rec("card_rip", [0.5, 1.8, 3.0][v], 0.8, [(0, 0.6), (1, 1.1)], fade=(0.1, 0.05))
    under = rec("slow_voice", 0.3 + 0.5 * v, 0.9, [(0, 0.8), (1, 1.4)], back=True, fade=(0.2, 0.05))
    return space(R, mix((sinew, 0, 0.9), (skin, 0.02, 0.6), (under, 0, 0.5)), 0.4, 0.15, 2600)


@sound("peeled.whip", -16, 3, "Peeled's arm whips out")
def _(R, v):
    p = [1, 0.93, 1.07][v]
    swing = rec("swish_c", 0.1, 0.2, 0.75 * p, fade=(0.12, 0.08))
    return space(R, mix((swing, 0, 0.5), (hit("branch", v, 0.14, 1.5 * p), 0.15, 1), (rec("cloth_rip", 1.4 + 0.5 * v, 0.2, 1.3), 0.14, 0.6), (rec("mouth_death", 0.3, 0.35, 0.8 * p), 0.1, 0.35)), 0.4, 0.15, 3000)


@sound("aberrant.windup", -20, 3, "Aberrant Enderman draws back")
def _(R, v):
    p = [1, 0.92, 1.06][v]
    one = rec("angry_growl", [0.1, 0.4, 0.7][v], 0.5, [(0, 0.6 * p), (1, 0.85 * p)], back=True, fade=(0.1, 0.04))
    two_ = rec("murmur_b", 0.2 + 0.4 * v, 0.55, [(0, 0.7), (1, 0.95)], back=True, fade=(0.1, 0.04))
    return space(R, mix((one, 0, 1), (two_, 0.02, 0.6)), 0.5, 0.2, 2200)


@sound("aberrant.claw", -17, 4, "Aberrant Enderman claws")
def _(R, v):
    p = [1, 0.9, 1.1, 0.95][v]
    return space(R, mix((rec("swish_c", 0.02, 0.35, 0.8 * p), 0, 1), (rec("swish_b", 0.02, 0.3, 0.75 * p), 0.03, 0.6), (rec("angry_growl", 0.1 + 0.25 * v, 0.3, 0.9 * p), 0.03, 0.5)), 0.4, 0.18, 2600)


@sound("the_first.strike", -17, 3, "The First strikes")
def _(R, v):  # its blow falls half a second in: the arm goes up on a breath, then down
    p = [1, 0.93, 1.07][v]
    up = rec("whispers", 0.4 + 1.2 * v, 0.55, 0.8, back=True, fade=(0.15, 0.03))
    return space(R, mix((up, 0, 0.5), (rec("swoosh", 0.55, 0.5, 0.75 * p, fade=(0.1, 0.15)), 0.28, 0.9), (unit(thump(R, 70 * p, 0.2)), 0.5, 0.8)), 0.6, 0.2, 2400)



# ---------------------------------------------------------------- The Stilled: a slow, worn-out throat, iron and stone

@sound("stilled.ambient", -25, 4, "Stilled breathes")
def _(R, v):  # a breath with a weight on it, a word it never finishes, a link that settles
    p = [1, 0.94, 1.05, 0.9][v]
    air = rec("long_breath", 0.3 + 0.9 * v, 1.3, 0.62 * p, fade=(0.3, 0.4))
    word = rec("slow_voice", 0.2 + 0.6 * v, 0.8, [(0, 0.62 * p), (1, 0.5 * p)], fade=(0.1, 0.4))
    return space(R, mix((air, 0, 1), (word, 0.45, 0.55), (rec("chain_drop", 0.02, 0.4, 0.7 * p), 1.5, 0.12)), 0.8, 0.25, 1900)


@sound("stilled.free", -26, 4, "Freed Stilled hums")
def _(R, v):  # the same throat with its head up: it has started on a tune
    a, b, c = [(0.62, 0.74, 0.69), (0.69, 0.62, 0.82), (0.74, 0.69, 0.62), (0.55, 0.69, 0.62)][v]
    hum = rec("slow_voice", 0.3 + 0.5 * v, 1.1, [(0, a), (0.3, a), (0.4, b), (0.65, b), (0.75, c), (1, c)], fade=(0.15, 0.4))
    ring = rec("blown_bottle", 0.2 + 0.5 * v, 1.2, 0.5 * a / 0.62, fade=(0.4, 0.6))
    return space(R, mix((hum, 0, 1), (ring, 0.1, 0.35)), 1.4, 0.35, 2400)


@sound("stilled.hurt", -17, 4, "Stilled hurts")
def _(R, v):
    p = [1, 0.93, 1.07, 0.97][v]
    cry = rec("pig_moan", 0.05 + 0.08 * v, 0.45, [(0, 0.55 * p), (0.2, 0.68 * p), (1, 0.45 * p)])
    return space(R, mix((cry, 0, 1), (rec("male_death", [0.02, 0.85, 1.2, 0.4][v], 0.4, 0.6 * p), 0, 0.7), (rec("chain_up", 0.02, 0.4, 0.95 * p), 0.03, 0.35)), 0.5, 0.2, 2200)


@sound("stilled.death", -15, 2, "Stilled comes to rest")
def _(R, v):  # 2.6 s: a long breath out, down on its knees at 1 s, the hod and the irons after it
    p = [1, 0.93][v]
    out = rec("dying_breath", 0.3 + 0.8 * v, 1.9, [(0, 0.8 * p), (1, 0.55 * p)], fade=(0.02, 0.8))
    low = rec("cow_a", 0.1, 1.2, [(0, 0.5 * p), (1, 0.32 * p)], fade=(0.05, 0.6))
    down = mix((unit(thump(R, 58, 0.3)), 0, 1), (rec("stones_a", 0.02, 0.8, 0.75), 0.05, 0.6), (rec("chain_down", 0.0, 0.6, 0.75), 0.08, 0.7))
    return space(R, mix((out, 0, 0.8), (low, 0.02, 0.8), (down, 1.0, 0.7), (unit(thump(R, 44, 0.4)), 1.75, 0.7), (rec("chain_drop", 0, 0.6, 0.6), 1.8, 0.4)), 1.2, 0.3, 1900)


@sound("stilled.step", -30, 5, STEP)
def _(R, v):  # a bare heavy foot, dragged the last inch
    return mix((rec("step_bare", 0.1 + 0.85 * v, 0.35, 0.72), 0, 1), (unit(thump(R, 66, 0.14)), 0.01, 0.6), (rec("rock_scrape", 0.1 + 0.25 * v, 0.22, 0.7), 0.06, 0.18))


@sound("stilled.chain", -30, 4, "Chain drags")
def _(R, v):
    a, b = [("chain_drop", "chain_up"), ("chain_up", "chain_down"), ("chain_down", "chain_drop"), ("chain_drop", "chain_down")][v]
    p = [0.75, 0.82, 0.7, 0.88][v]
    return mix((rec(a, 0.0, 0.5, p, fade=(0.02, 0.2)), 0, 1), (rec(b, 0.1, 0.4, p * 0.85, fade=(0.03, 0.2)), 0.16, 0.5))


@sound("stilled.lift", -22, 3, "Stilled lifts a block")
def _(R, v):  # 1.4 s: down, hands under it at half a second, up on a groan
    p = [1, 0.93, 1.06][v]
    strain = rec("groan", 0.4 + 1.3 * v, 0.7, [(0, 0.6 * p), (0.5, 0.7 * p), (1, 0.55 * p)], fade=(0.12, 0.3))
    return space(R, mix((rec("rock_scrape", 0.1 + 0.3 * v, 0.6, 0.62 * p, fade=(0.05, 0.15)), 0.3, 0.8), (strain, 0.42, 0.6), (rec("chain_up", 0.0, 0.5, 0.8 * p), 0.55, 0.35)), 0.5, 0.18, 2200)


@sound("stilled.lay", -19, 4, "Stilled sets a block")
def _(R, v):  # hits at once: stone to stone, then its weight on it
    p = [1, 0.92, 1.08, 0.97][v]
    set_ = rec(["stones_a", "stones_b", "stones_a", "stones_b"][v], [0.02, 0.02, 0.4, 0.25][v], 0.35, 0.68 * p, fade=(0.002, 0.1))
    return space(R, mix((set_, 0, 1), (unit(thump(R, 84 * p, 0.16)), 0, 0.7), (rec("rock_scrape", 0.2 + 0.3 * v, 0.45, 0.6 * p, fade=(0.03, 0.2)), 0.07, 0.4)), 0.4, 0.15, 2600)


@sound("stilled.called", -18, 3, "Stilled looks up")
def _(R, v):  # the chain jumps, and a breath drawn in after months of only letting it out
    p = [1, 0.93, 1.08][v]
    return space(R, mix((rec("chain_up", 0.0, 0.6, 0.9 * p, fade=(0.001, 0.2)), 0, 1), (rec("gasp_b", 0.02, 0.5, 0.6 * p), 0.03, 0.8), (rec("slow_growl", 0.1 + 0.3 * v, 0.7, 0.62 * p, fade=(0.1, 0.3)), 0.3, 0.6)), 0.7, 0.22, 2200)


@sound("stilled.freed", -13, 2, "Stilled's irons fall")
def _(R, v):  # 6 s: collar and shackles at once, its back straightening from 1 s, and at 4 s a breath at the sky
    p = [1, 0.95][v]
    irons = mix((rec("steel_drop", 0.0, 0.7, 0.75 * p), 0, 1), (rec("chain_down", 0, 0.7, 0.7 * p), 0.05, 1), (rec("chain_drop", 0, 0.7, 0.85 * p), 0.28, 0.7), (rec("stones_a", 0.02, 0.9, 0.7), 0.2, 0.5))
    back = mix((rec("creak_a", 0.3, 0.6, 0.6 * p, fade=(0.08, 0.2)), 0, 1), (rec("knuckles", 0.1, 0.5, 0.6), 0.25, 0.6), (rec("creak_a", 1.2, 0.6, 0.5 * p, fade=(0.08, 0.2)), 1.3, 0.8))
    sky = rec("long_breath", 0.4 + 0.8 * v, 1.2, 0.72 * p, back=True, fade=(0.4, 0.4))
    hum = rec("slow_voice", 0.4 + 0.5 * v, 1.0, [(0, 0.62), (0.4, 0.74), (1, 0.93)], fade=(0.3, 0.5))
    return space(R, mix((irons, 0, 1), (back, 1.0, 0.4), (sky, 3.3, 0.45), (hum, 4.3, 0.4)), 1.6, 0.32, 2600)


@sound("stilled.windup", -23, 3, "Stilled draws its hands back")
def _(R, v):
    p = [1, 0.93, 1.07][v]
    return mix((rec("gasp_a", 0.02, 0.42, 0.72 * p, fade=(0.06, 0.05)), 0, 1), (rec("chain_up", 0.05, 0.4, 0.9 * p, fade=(0.03, 0.12)), 0.05, 0.5))


@sound("stilled.shove", -18, 3, "Stilled shoves")
def _(R, v):  # lands 0.15 s in
    p = [1, 0.93, 1.07][v]
    return space(R, mix((rec("swish_c", 0.02, 0.35, 0.7 * p), 0, 0.8), (unit(thump(R, 92 * p, 0.16)), 0.15, 1), (rec("low_growl", 0.2 + 0.2 * v, 0.35, 0.85 * p), 0.03, 0.55), (rec("chain_drop", 0, 0.4, 0.95 * p), 0.15, 0.4)), 0.4, 0.16, 2400)


@sound("stilled.haul", -18, 3, "Stilled hauls up its chains")
def _(R, v):  # 1.1 s: the chains come up link by link with its fists
    p = [1, 0.94, 1.06][v]
    links = mix(*[(rec(n, 0.0, 0.35, q * p, fade=(0.005, 0.12)), t, g) for n, q, t, g in (("chain_up", 0.75, 0, 0.7), ("chain_drop", 0.85, 0.22, 0.8), ("chain_up", 0.95, 0.46, 0.9), ("chain_down", 1.05, 0.7, 1))])
    strain = rec("groan", 0.3 + 1.2 * v, 0.75, [(0, 0.55 * p), (1, 0.85 * p)], fade=(0.15, 0.1))
    return space(R, mix((links, 0, 1), (strain, 0.08, 0.8)), 0.5, 0.18, 2400)


@sound("stilled.slam", -13, 3, "Stilled slams its fists down")
def _(R, v):  # lands 0.2 s in
    p = [1, 0.94, 1.06][v]
    hit = mix((unit(thump(R, 50 * p, 0.4)), 0, 1), (rec("stones_a", 0.02, 0.8, 0.7 * p), 0, 0.8), (rec("chain_down", 0, 0.7, 0.7 * p), 0, 0.8), (rec("steel_drop", 0, 0.6, 0.6 * p), 0.01, 0.35))
    return space(R, mix((rec("low_woosh", 0.05, 0.4, 0.9 * p, fade=(0.08, 0.05)), 0, 0.7), (rec("angry_growl", 0.1 + 0.25 * v, 0.35, 0.7 * p), 0, 0.5), (hit, 0.2, 1)), 0.8, 0.25, 2200)


# ---------------------------------------------------------------- The Yoked: a cow's chest a storey deep, bone, chain and baskets

@sound("yoked.ambient", -25, 4, "Yoked breathes")
def _(R, v):  # a breath through the muzzle, a low that gets no further than its chest, a basket creaking on its chain
    p = [1, 0.94, 1.05, 0.9][v]
    nose = rec("horse_blow", 0.03 + 0.04 * v, 0.5, 0.6 * p, fade=(0.1, 0.4))
    low = rec(["cow_a", "cow_b"][v % 2], 0.1, 0.65, [(0, 0.42 * p), (0.5, 0.46 * p), (1, 0.38 * p)], fade=(0.25, 0.5))
    return space(R, mix((nose, 0, 0.8), (low, 0.35, 1), (rec("creak_a", 0.3 + 0.5 * v, 0.6, 0.6 * p, fade=(0.1, 0.25)), 1.2, 0.2), (rec("chain_drop", 0.02, 0.4, 0.65 * p), 1.5, 0.12)), 0.9, 0.28, 1700)


@sound("yoked.free", -24, 4, "Freed Yoked lows")
def _(R, v):  # the same chest with nothing on its mouth
    p = [1, 1.08, 0.94, 1.03][v]
    low = rec(["cow_a", "cow_b"][v % 2], 0.05, 0.95, [(0, 0.5 * p), (0.35, 0.64 * p), (0.7, 0.6 * p), (1, 0.5 * p)], fade=(0.12, 0.5))
    under = rec("blown_bottle", 0.2 + 0.4 * v, 1.5, 0.42 * p, fade=(0.4, 0.6))
    return space(R, mix((low, 0, 1), (under, 0.1, 0.3), (rec("horse_blow", 0.03 + 0.04 * v, 0.45, 0.75 * p, fade=(0.03, 0.25)), 1.35, 0.3)), 1.5, 0.35, 2300)


@sound("yoked.hurt", -16, 4, "Yoked hurts")
def _(R, v):
    p = [1, 0.93, 1.07, 0.97][v]
    cry = rec(["cow_b", "cow_a"][v % 2], 0.1, 0.55, [(0, 0.6 * p), (0.2, 0.78 * p), (1, 0.5 * p)], fade=(0.005, 0.2))
    return space(R, mix((cry, 0, 1), (rec("angry_growl", 0.1 + 0.2 * v, 0.4, 0.55 * p), 0, 0.5), (rec("creak_b", 0.1 + 0.2 * v, 0.35, 0.7 * p), 0.03, 0.35)), 0.6, 0.22, 2000)


@sound("yoked.death", -14, 2, "Yoked goes down")
def _(R, v):  # 2.6 s: a long low let go, fore knees at 0.6, the rest at 1.1 with both baskets, its head at 2.1
    p = [1, 0.93][v]
    low = rec(["cow_a", "cow_b"][v], 0.05, 1.0, [(0, 0.55 * p), (0.3, 0.5 * p), (1, 0.27 * p)], fade=(0.03, 0.8))
    knees = mix((unit(thump(R, 52, 0.3)), 0, 1), (rec("stones_a", 0.02, 0.5, 0.7), 0.02, 0.3))
    body = mix((unit(thump(R, 40, 0.45)), 0, 1), (rec("debris", 0.05, 0.9, 0.7), 0.02, 0.5), (rec("chain_down", 0, 0.7, 0.7), 0.03, 0.5), (rec("bamboo_chimes", 2.0, 0.6, 0.5), 0.02, 0.25))
    out = rec("dying_breath", 0.4 + 0.8 * v, 1.0, 0.6 * p, fade=(0.1, 0.6))
    return space(R, mix((low, 0, 0.9), (knees, 0.55, 0.7), (body, 1.05, 0.9), (out, 1.55, 0.6), (unit(thump(R, 60, 0.2)), 2.15, 0.45)), 1.3, 0.32, 1800)


@sound("yoked.step", -25, 5, STEP)
def _(R, v):  # the heel of a hand as big as a shield, and the baskets a moment later
    return mix((unit(thump(R, 50 + 3 * v, 0.2)), 0, 1), (rec("step_bare", 0.1 + 0.85 * v, 0.35, 0.55), 0, 0.8), (rec("ground", 0.1 + 0.2 * v, 0.25, 0.8), 0.01, 0.3), (rec("creak_a", 0.2 + 0.4 * v, 0.25, 0.75), 0.14, 0.12))


@sound("yoked.irons", -15, 3, "Irons ring")
def _(R, v):  # lands at 0 s: a pickaxe on a shackle
    p = [1, 0.94, 1.07][v]
    return space(R, mix((rec(["anvil_a", "anvil_b", "anvil_a"][v], 0.0, 0.5, 0.9 * p, fade=(0.001, 0.3)), 0, 0.8), (rec("steel_drop", 0, 0.5, 0.85 * p), 0, 0.7), (rec("chain_up", 0.02, 0.5, 0.8 * p), 0.06, 0.6)), 0.6, 0.22, 3200)


@sound("yoked.freed", -12, 2, "Yoked's irons break")
def _(R, v):  # 6 s: shackles at 0.1 to 0.5, the muzzle down at 1.7, the purpur off its back at 2.45, and at 3.8 its voice
    p = [1, 0.95][v]
    irons = mix((rec("anvil_b", 0, 0.55, 0.75 * p, fade=(0.001, 0.4)), 0, 0.7), (rec("steel_drop", 0, 0.7, 0.75 * p), 0.02, 1), (rec("chain_down", 0, 0.7, 0.7 * p), 0.12, 0.9), (rec("steel_drop", 0, 0.7, 0.65 * p), 0.36, 0.8))
    shake = mix(*[(rec(["chain_up", "chain_drop"][i % 2], 0, 0.3, (0.9 + 0.05 * i) * p, fade=(0.005, 0.1)), 0.19 * i, 0.5) for i in range(5)])
    muzzle = mix((rec("trash_lid", 0, 0.6, 0.9 * p), 0, 0.6), (rec("chain_drop", 0, 0.6, 0.8 * p), 0.02, 0.8))
    load = mix((rec("rock_scrape", 0.2, 0.28, 0.55 * p, fade=(0.1, 0.1)), -0.0, 0.7), (unit(thump(R, 38, 0.5)), 0.45, 1), (rec("debris", 0.05, 1.2, 0.8 * p), 0.45, 0.8), (rec("rocks", 0.05, 0.9, 0.8 * p), 0.5, 0.6))
    call = rec("cow_a", 0.05, 1.2, [(0, 0.5 * p), (0.3, 0.72 * p), (0.7, 0.78 * p), (1, 0.6 * p)], fade=(0.12, 0.5))
    return space(R, mix((irons, 0.05, 0.9), (shake, 0.65, 0.5), (muzzle, 1.68, 0.7), (load, 2.0, 1), (rec("long_breath", 0.4 + 0.8 * v, 0.9, 0.6 * p, back=True, fade=(0.3, 0.2)), 3.0, 0.5), (call, 3.8, 0.9)), 1.7, 0.34, 2600)


@sound("yoked.stow", -22, 4, "Yoked takes a load")
def _(R, v):  # lands at 0 s: a bundle set down on its back, the yoke taking it up
    p = [1, 0.92, 1.08, 0.97][v]
    return space(R, mix((rec("straw", 0.05 + 0.2 * v, 0.35, 0.75 * p, fade=(0.002, 0.15)), 0, 0.9), (unit(thump(R, 85 * p, 0.13)), 0, 0.7), (rec("creak_a", 0.3 + 0.4 * v, 0.45, 0.72 * p, fade=(0.05, 0.2)), 0.12, 0.4)), 0.4, 0.16, 2600)


@sound("yoked.tip", -22, 4, "Yoked sets something down")
def _(R, v):
    p = [1, 0.92, 1.08, 1.03][v]
    return space(R, mix((rec("creak_a", 0.2 + 0.4 * v, 0.35, 0.8 * p, fade=(0.03, 0.12)), 0, 0.45), (rec("straw", 0.1 + 0.2 * v, 0.35, 0.95 * p, fade=(0.03, 0.15)), 0.12, 0.8), (unit(thump(R, 110 * p, 0.1)), 0.3, 0.6)), 0.4, 0.16, 3000)


@sound("yoked.kneel", -20, 3, "Yoked shifts its weight")
def _(R, v):  # joints, a grunt, and both baskets touching the ground at 0.5 s
    p = [1, 0.94, 1.06][v]
    return space(R, mix((rec("knuckles", 0.1, 0.35, 0.5 * p), 0, 0.5), (rec("groan", 0.3 + 1.1 * v, 0.7, [(0, 0.6 * p), (1, 0.45 * p)], fade=(0.08, 0.3)), 0.05, 0.7), (unit(thump(R, 58, 0.2)), 0.48, 0.8), (rec("bamboo_chimes", 2.0 + 0.7 * v, 0.4, 0.5, fade=(0.003, 0.2)), 0.5, 0.2)), 0.6, 0.22, 2100)


@sound("yoked.hunker", -19, 3, "Yoked draws itself in")
def _(R, v):
    p = [1, 0.93, 1.06][v]
    return space(R, mix((rec("slow_growl", 0.1 + 0.3 * v, 0.5, [(0, 0.62 * p), (1, 0.45 * p)], fade=(0.05, 0.4)), 0, 1), (rec("creak_b", 0.1 + 0.2 * v, 0.5, 0.6 * p), 0.06, 0.4), (rec("rock_scrape", 0.1 + 0.2 * v, 0.5, 0.5, fade=(0.06, 0.2)), 0.1, 0.4)), 0.6, 0.22, 1800)


@sound("yoked.windup", -18, 3, "Yoked heaves its load back")
def _(R, v):  # 1.1 s: the irons go taut, the baskets groan on their yoke, and a low that climbs
    p = [1, 0.94, 1.06][v]
    low = rec(["cow_b", "cow_a", "cow_b"][v], 0.1, 0.9, [(0, 0.42 * p), (1, 0.66 * p)], fade=(0.2, 0.08))
    return space(R, mix((rec("chain_up", 0.02, 0.5, 0.7 * p), 0, 0.7), (rec("creak_a", 0.2 + 0.4 * v, 0.9, [(0, 0.55 * p), (1, 0.75 * p)], fade=(0.1, 0.15)), 0.1, 0.8), (low, 0.15, 0.9), (rec("chain_drop", 0, 0.4, 0.75 * p), 0.7, 0.4)), 0.6, 0.22, 2000)


@sound("yoked.swing", -13, 3, "Yoked swings its load")
def _(R, v):  # lands 0.2 s in: a basket of purpur as heavy as a man
    p = [1, 0.94, 1.06][v]
    blow = mix((unit(thump(R, 55 * p, 0.35)), 0, 1), (rec("rocks", 0.05 + 0.3 * v, 0.5, 0.75 * p, fade=(0.002, 0.3)), 0, 0.8), (rec("bamboo_chimes", 2.0, 0.5, 0.55 * p, fade=(0.002, 0.25)), 0.01, 0.4), (rec("chain_down", 0, 0.6, 0.75 * p), 0.02, 0.6))
    return space(R, mix((rec("low_woosh", 0.03, 0.45, 0.8 * p, fade=(0.08, 0.05)), 0, 0.9), (rec("angry_growl", 0.1 + 0.2 * v, 0.35, 0.5 * p), 0, 0.4), (blow, 0.2, 1)), 0.7, 0.23, 2200)


@sound("yoked.stamp", -12, 3, "Yoked stamps")
def _(R, v):  # lands 0.2 s in: both hands and all it carries
    p = [1, 0.94, 1.06][v]
    blow = mix((unit(thump(R, 38 * p, 0.5)), 0, 1.1), (rec("stones_a", 0.02, 0.8, 0.6 * p), 0, 0.7), (rec("debris", 0.05, 0.8, 0.75 * p, fade=(0.002, 0.5)), 0.02, 0.5), (rec("chain_down", 0, 0.7, 0.65 * p), 0.02, 0.6))
    return space(R, mix((rec("low_woosh", 0.05, 0.35, 0.65 * p, fade=(0.08, 0.05)), 0, 0.6), (blow, 0.2, 1)), 0.9, 0.26, 2000)


@sound("yoked.blink", -19, 3, "Yoked blinks")
def _(R, v):  # the Wick's breath of glass with a house behind it
    p = [1, 0.94, 1.07][v]
    away = rec("sing_glass", 0.4 + 0.3 * v, 0.55, [(0, 0.5 * p), (1, 0.9 * p)], fade=(0.12, 0.05))
    return space(R, mix((away, 0, 0.7), (rec("low_woosh", 0.03, 0.4, 0.7 * p, fade=(0.1, 0.1)), 0.15, 0.8), (unit(thump(R, 46, 0.3)), 0.5, 1), (rec("tiny_chimes_a", 0.05 + 0.1 * v, 0.6, 0.6 * p, fade=(0.002, 0.3)), 0.5, 0.4)), 1.0, 0.3, 3200)


# ---------------------------------------------------------------- The Wick: a dove's throat, a small flame, singing glass

@sound("wick.ambient", -28, 4, "Wick murmurs")
def _(R, v):  # its flame, and a coo let go under its breath
    p = [1.1, 1.02, 1.18, 1.06][v]
    coo = rec("dove", 0.1 + 0.5 * v, 0.9, [(0, p), (0.5, 0.94 * p), (1, 0.85 * p)], fade=(0.08, 0.3))
    return space(R, mix((rec("embers", 0.3 + 1.0 * v, 1.4, 1.25, fade=(0.3, 0.5)), 0, 0.5), (coo, 0.25, 1)), 0.8, 0.25, 3200)


@sound("wick.free", -26, 4, "Freed Wick coos")
def _(R, v):  # the same coo with its head up, and glass ringing after it
    p = [1.25, 1.36, 1.18, 1.3][v]
    a = rec("dove", 0.1 + 0.5 * v, 0.7, [(0, 0.95 * p), (0.4, 1.12 * p), (1, 1.05 * p)], fade=(0.05, 0.2))
    b = rec("dove", 0.2 + 0.5 * v, 0.45, [(0, 1.15 * p), (1, 1.3 * p)], fade=(0.04, 0.15))
    ring = rec("sing_glass", 0.3 + 0.4 * v, 1.2, 0.9 * p, fade=(0.3, 0.6))
    return space(R, mix((a, 0, 1), (b, 0.62, 0.8), (ring, 0.2, 0.22), (rec("embers", 0.4 + 0.7 * v, 1.2, 1.3, fade=(0.2, 0.5)), 0, 0.3)), 1.0, 0.3, 4200)


@sound("wick.hurt", -18, 4, "Wick hurts")
def _(R, v):  # a yelp, and its lamp knocked
    p = [1, 0.93, 1.08, 1.03][v]
    cry = rec("dog_whine", 0.05 + 0.12 * v, 0.35, [(0, 1.05 * p), (0.25, 1.2 * p), (1, 0.85 * p)], fade=(0.003, 0.12))
    return space(R, mix((cry, 0, 1), (rec("teacup", 0.0, 0.22, 0.8 * p), 0, 0.5)), 0.5, 0.2, 4000)


@sound("wick.death", -17, 2, "Wick goes out")
def _(R, v):  # 2.4 s: a coo that runs down, the lamp set on the ground at 1.5 s, the flame gone at 2
    p = [1, 0.94][v]
    coo = rec("dove", 0.15 + 0.6 * v, 1.2, [(0, 1.1 * p), (1, 0.6 * p)], fade=(0.03, 0.6))
    lamp = mix((rec("wine_glass", 0.0, 0.7, 0.75 * p), 0, 0.7), (rec("chain_drop", 0.0, 0.4, 1.15 * p), 0.02, 0.5))
    out = rec("match", 0.02, 0.6, 0.8 * p, back=True, fade=(0.2, 0.05))
    return space(R, mix((coo, 0.1, 1), (lamp, 1.45, 0.6), (rec("embers", 0.5 + v, 1.7, 1.1, fade=(0.1, 0.6)), 0.3, 0.5), (out, 1.5, 0.35), (rec("long_breath", 0.4 + 0.8 * v, 0.9, 0.9 * p, fade=(0.05, 0.6)), 1.95, 0.4)), 1.4, 0.35, 3000)


@sound("wick.step", -33, 5, STEP)
def _(R, v):  # small bare feet, and the lamp ticking on its hook
    return mix((rec("step_bare", 0.1 + 0.85 * v, 0.22, 1.2), 0, 1), (rec("teacup", 0.02, 0.12, 1.5 + 0.06 * v), 0.05, 0.12))


@sound("wick.opened", -15, 2, "Wick's cage opens")
def _(R, v):  # 5 s: the latch, the door round at 0.4 s and down at 1.5, the flame up from 1.8, and its first call at 2.9
    p = [1, 0.95][v]
    latch = rec("chain_up", 0.0, 0.2, 1.3 * p, fade=(0.001, 0.08))
    hinge = rec("metal_creak", 0.1 + 0.3 * v, 0.55, 1.1 * p, fade=(0.04, 0.12))
    down = mix((rec("steel_drop", 0, 0.6, 1.05 * p), 0, 1), (rec("chain_drop", 0, 0.45, 1.0 * p), 0.04, 0.6))
    flame = rec("match", 0.02, 0.9, 0.7 * p, fade=(0.02, 0.5))
    ring = rec("sing_glass", 0.3 + 0.4 * v, 2.2, [(0, 0.8 * p), (0.4, 1.0 * p), (1, 1.2 * p)], fade=(0.8, 1.0))
    call = mix((rec("dove", 0.1, 0.7, [(0, 1.05 * p), (0.4, 1.3 * p), (1, 1.35 * p)], fade=(0.05, 0.2)), 0, 1), (rec("dove", 0.6, 0.6, [(0, 1.3 * p), (1, 1.5 * p)], fade=(0.04, 0.25)), 0.75, 0.9))
    return space(R, mix((latch, 0.05, 0.6), (hinge, 0.3, 0.5), (down, 1.45, 0.75), (flame, 1.8, 0.5), (ring, 1.9, 0.35), (call, 2.8, 0.9)), 1.5, 0.32, 4200)


@sound("wick.bow", -24, 3, "Wick bows")
def _(R, v):
    p = [1.2, 1.12, 1.28][v]
    return space(R, mix((rec("dove", 0.15 + 0.5 * v, 0.4, [(0, p), (1, 1.18 * p)], fade=(0.03, 0.15)), 0, 1), (rec("wine_glass", 0.0, 0.5, 1.2 * p, fade=(0.002, 0.3)), 0.18, 0.25)), 0.7, 0.25, 4200)


@sound("wick.warn", -16, 3, "Wick warns of an edge")
def _(R, v):  # its lamp struck like a small bell, twice, and a call that falls away
    p = [1, 0.95, 1.05][v]
    bell = rec("bowl_high", 0.0, 1.1, 1.1 * p, fade=(0.001, 0.6))
    call = rec("dove", 0.1 + 0.4 * v, 0.7, [(0, 1.45 * p), (0.3, 1.45 * p), (1, 0.95 * p)], fade=(0.03, 0.25))
    return space(R, mix((bell, 0, 0.8), (bell, 0.32, 0.7), (call, 0.1, 1)), 1.4, 0.32, 4500)


@sound("wick.cower", -24, 3, "Wick whimpers")
def _(R, v):
    p = [1, 0.93, 1.07][v]
    a = rec("dog_whine", 0.1 + 0.15 * v, 0.55, [(0, 0.95 * p), (0.4, 1.05 * p), (1, 0.8 * p)], fade=(0.08, 0.25))
    return space(R, mix((a, 0, 1), (rec("gasp_a", 0.02, 0.32, 1.2 * p), 0, 0.35)), 0.6, 0.22, 3400)


@sound("wick.blink", -22, 3, "Wick blinks")
def _(R, v):  # a breath of glass, there and here
    p = [1, 0.94, 1.07][v]
    away = rec("sing_glass", 0.4 + 0.3 * v, 0.45, [(0, 0.8 * p), (1, 1.5 * p)], fade=(0.1, 0.05))
    here = rec("tiny_chimes_a", 0.05 + 0.1 * v, 0.6, 0.9 * p, fade=(0.002, 0.3))
    return space(R, mix((away, 0, 0.8), (rec("swish_c", 0.02, 0.3, 1.1 * p), 0.25, 0.5), (here, 0.42, 0.8)), 0.9, 0.3, 5000)


# ---------------------------------------------------------------- The Knucklebone: loose bones, and dry legs ticking inside them

@sound("knucklebone.ambient", -27, 5, "Knucklebone ticks")
def _(R, v):  # mouthparts at work, and its house knocking as it shifts
    p = [1, 1.12, 0.92, 1.06, 0.96][v]
    return space(R, mix((hits(R, "nutshell", 5 + v % 3, 0.07, 0.08, 1.35 * p, slow=0.9), 0, 0.8), (hit("bones_rattle", v, 0.22, 0.8 * p), 0.3, 0.6)), 0.6, 0.2, 5000)


@sound("knucklebone.hurt", -18, 4, "Knucklebone hurts")
def _(R, v):  # a knock on hollow bone, and a squeak of legs in it
    p = [1, 0.93, 1.08, 1.03][v]
    return mix((hit("bones_crunch", v, 0.3, 0.9 * p), 0, 1), (hit("wood_knock", v, 0.2, 0.8 * p), 0, 0.5), (rec("rat_b", 0.05 + 0.1 * v, 0.18, 0.8 * p, fade=(0.005, 0.08)), 0.02, 0.35))


@sound("knucklebone.death", -18, 2, "Knucklebone dies")
def _(R, v):  # 1.4 s: struck, its legs go one by one, the house comes down at 0.55 s, and it slides out of it
    p = [1, 0.92][v]
    down = mix((hit("bones_crunch", v + 1, 0.5, 0.6 * p), 0, 1), (hit("wood_knock", v, 0.3, 0.55 * p), 0, 0.7))
    return space(R, mix((hit("bones_crunch", v, 0.25, 1.0 * p), 0, 0.8), (hits(R, "nutshell", 6, 0.06, 0.03, 1.1 * p, slow=1.1), 0.22, 0.6), (down, 0.55, 0.9), (rec("rock_scrape", 0.1 + 0.2 * v, 0.6, 1.1 * p, fade=(0.05, 0.3)), 0.75, 0.35)), 0.8, 0.22, 3800)


@sound("knucklebone.step", -36, 5, STEP)
def _(R, v):  # points of legs, several to a step
    return mix((hits(R, "nutshell", 3, 0.035, 0.03, 1.6 + 0.08 * v, slow=0.9), 0, 1), (hit("bones_rattle", v, 0.1, 1.2), 0.04, 0.2))


@sound("knucklebone.hide", -21, 3, "Knucklebone shuts itself in")
def _(R, v):  # legs snapped up, the bone down on the ground at 0.2 s, rocking once
    p = [1, 0.93, 1.07][v]
    down = mix((hit("wood_knock", v, 0.3, 0.6 * p), 0, 1), (hit("bones_rattle", v, 0.3, 0.7 * p), 0, 0.8))
    return space(R, mix((hits(R, "nutshell", 5, 0.03, 0.02, 1.4 * p, slow=0.9), 0, 0.7), (down, 0.2, 1), (hit("bones_rattle", v + 1, 0.15, 0.9 * p), 0.33, 0.35)), 0.6, 0.2, 4200)


@sound("knucklebone.out", -27, 3, "Knucklebone looks out")
def _(R, v):  # 1.4 s: the bone stirs, a pause while the eyes look round, then the legs
    p = [1, 1.08, 0.94][v]
    return space(R, mix((rec("rock_scrape", 0.1 + 0.25 * v, 0.35, 1.3 * p, fade=(0.05, 0.15)), 0.02, 0.5), (hit("bones_rattle", v, 0.2, 0.9 * p), 0.1, 0.4), (hits(R, "nutshell", 8, 0.045, 0.04, 1.4 * p, slow=0.95), 0.95, 0.9)), 0.6, 0.2, 4800)


@sound("knucklebone.clack", -17, 3, "Knucklebone knocks on its house")
def _(R, v):  # its claw against the bone at 0.3 s and at 0.55
    p = [1, 0.94, 1.06][v]
    knock = mix((hit("wood_knock", v, 0.25, 0.85 * p), 0, 1), (hit("ceramic_a", 0, 0.2, 0.8 * p), 0, 0.4), (hit("bones_rattle", v, 0.25, 0.8 * p), 0.01, 0.5))
    return space(R, mix((knock, 0.3, 1), (knock, 0.55, 0.9)), 1.0, 0.28, 4200)


@sound("knucklebone.windup", -24, 3, "Knucklebone opens its claw")
def _(R, v):  # drawn back: a dry creak, and the legs bracing
    p = [1, 0.94, 1.06][v]
    return mix((rec("creak_a", 0.3 + 0.5 * v, 0.4, [(0, 1.0 * p), (1, 1.5 * p)], fade=(0.04, 0.08)), 0, 0.8), (hits(R, "nutshell", 4, 0.05, 0.03, 1.3 * p), 0.02, 0.5))


@sound("knucklebone.pinch", -18, 3, "Knucklebone's claw snaps shut")
def _(R, v):
    p = [1, 0.93, 1.07][v]
    return mix((hit("walnut", v, 0.2, 0.75 * p), 0, 1), (hit("knuckles", v, 0.15, 0.9 * p), 0, 0.7), (hit("wood_tap", v, 0.12, 0.9 * p), 0, 0.5))


@sound("knucklebone.move", -20, 2, "Knucklebone moves house")
def _(R, v):  # 4 s, with the clip: the house down at 0.2, the crab out of it, the old one to pieces at 1.8, taps on the new one, in at 3.1, and shaken into place at 3.6
    p = [1, 0.94][v]
    down = mix((hit("wood_knock", v, 0.3, 0.6 * p), 0, 1), (hit("bones_rattle", v, 0.3, 0.7 * p), 0, 0.7))
    walk = hits(R, "nutshell", 11, 0.06, 0.03, 1.45 * p, slow=1.0)
    soft = rec("wet_cloth", 0.1 + 0.2 * v, 0.6, 1.2 * p, fade=(0.1, 0.3))
    pieces = mix((hit("bones_crunch", v, 0.6, 0.75 * p), 0, 1), (rec("pebbles", 0.1 + 0.4 * v, 0.7, 1.1 * p, fade=(0.005, 0.4)), 0.03, 0.5))
    tap = hit("wood_tap", v, 0.12, 1.2 * p)
    return space(R, mix((down, 0.2, 0.7), (walk, 0.4, 0.5), (soft, 0.45, 0.3), (pieces, 1.8, 1), (tap, 2.02, 0.5), (tap, 2.28, 0.5), (hits(R, "nutshell", 9, 0.06, 0.03, 1.35 * p, slow=1.0), 2.4, 0.5), (soft, 2.85, 0.35),
                         (hit("wood_knock", v + 1, 0.25, 0.7 * p), 3.1, 0.5), (hit("bones_rattle", v + 1, 0.3, 0.8 * p), 3.6, 0.7), (hit("bones_rattle", v + 2, 0.2, 0.9 * p), 3.8, 0.4)), 0.8, 0.22, 4600)


# ---------------------------------------------------------------- The Great Crab: the Knucklebone's bones and taps, the size of a house

def big_knock(R, k, v):  # something heavy against a hollow house of bone
    p = [1, 0.93, 1.06, 0.97][v % 4] * k
    return mix((hit("wood_knock", v, 0.4, 0.42 * p), 0, 1), (rec("pipe_thump", 0.05, 0.5, 0.6 * p), 0, 0.6), (hit("bones_rattle", v, 0.35, 0.5 * p), 0.01, 0.5), (unit(thump(R, 58 * p, 0.35, 1.1, 0.4)), 0, 0.5))


@sound("great_crab.ambient", -20, 4, "Great Crab grumbles")
def _(R, v):  # a big wet mouth at work, a grumble in it, the house shifting over its back
    p = [1, 0.92, 1.07, 0.96][v]
    grumble = rec(["cow_b", "low_growl", "cat_growl", "low_growl"][v], [0.3, 0.4, 0.1, 2.2][v], 0.9, [0.55, 0.6, 0.45, 0.55][v] * p, fade=(0.12, 0.4))
    return space(R, mix((hits(R, "nutshell", 6 + v, 0.09, 0.08, 0.7 * p, slow=1), 0, 0.7), (grumble, 0.2, 0.7), (hit("bones_rattle", v, 0.4, 0.5 * p), 0.75, 0.5), (rec("creak_a", 0.1 + 0.3 * v, 0.5, 0.6 * p, fade=(0.1, 0.2)), 0.6, 0.3)), 0.9, 0.24, 3000)


@sound("great_crab.hurt", -16, 4, "Great Crab hurts")
def _(R, v):  # a crack on its shell, and a short outraged squawk
    p = [1, 0.92, 1.07, 0.96][v]
    return space(R, mix((hit("bones_crunch", v, 0.35, 0.6 * p), 0, 1), (rec(["goose", "pig_grunt", "goose", "pig_grunt"][v], [0.1, 0.05, 0.3, 0.3][v], 0.35, [(0, 0.55 * p), (1, 0.4 * p)], fade=(0.01, 0.15)), 0.02, 0.55)), 0.5, 0.2, 2800)


@sound("great_crab.death", -12, 1, "Great Crab loses its house")
def _(R, v):  # 6.5 s with the clip: a silence, a small squeal at 1.6 s when it sees, a covering up, and off at a run at 4.4 s
    squeal = rec("rat_c", 0.05, 0.5, [(0, 0.75), (0.4, 1.0), (1, 0.7)], fade=(0.03, 0.2))
    run = hits(R, "nutshell", 20, 0.055, 0.03, 0.95, slow=0.99)
    return space(R, mix((rec("cow_b", 0.2, 1.0, [(0, 0.6), (1, 0.35)], fade=(0.02, 0.6)), 0, 0.8), (hits(R, "pebbles", 9, 0.12, 0.2, 0.6, slow=1.1), 0.9, 0.5), (squeal, 1.7, 0.8), (squeal, 2.4, 0.5),
                         (rec("wet_cloth", 0.1, 0.6, 0.7, fade=(0.05, 0.3)), 2.7, 0.4), (run, 4.4, 0.8), (rec("ground", 0.1, 1.2, 0.8, fade=(0.1, 0.6)), 5.5, 0.6)), 0.9, 0.22, 3400)


@sound("great_crab.step", -27, 5, STEP)
def _(R, v):  # the point of a leg like a post, driven into the ground
    p = [1, 0.92, 1.07, 0.96, 1.03][v]
    return mix((hit("stump_hit", 0, 0.3, 0.62 * p), 0, 1), (hit("step_gravel", v, 0.2, 0.7 * p), 0.01, 0.5), (hit("nutshell", v, 0.1, 0.6 * p), 0, 0.4), (hit("bones_rattle", v, 0.2, 0.55 * p), 0.06, 0.25))


@sound("great_crab.windup", -17, 3, "Great Crab lifts its great claw")
def _(R, v):  # 0.95 s of strain: a creak that rises, joints ticking, breath held; the blow comes at 1.05 s
    p = [1, 0.94, 1.06][v]
    return space(R, mix((rec("creak_a", 0.3 + 0.5 * v, 0.95, [(0, 0.45 * p), (1, 0.85 * p)], fade=(0.08, 0.05)), 0, 1), (hits(R, "knuckles", 6, 0.13, 0.03, 0.6 * p, slow=0.85), 0.05, 0.7),
                         (rec("low_growl", 0.5, 0.9, [(0, 0.5 * p), (1, 0.8 * p)], fade=(0.2, 0.05)), 0, 0.55)), 0.7, 0.18, 2800)


@sound("great_crab.slam", -10, 3, "Great Crab's claw comes down")
def _(R, v):
    return mix((dragon_slam(R, 0.95, v), 0, 1), (big_knock(R, 0.8, v), 0, 0.35))


@sound("great_crab.tug", -20, 3, "Great Crab tugs at its claw")
def _(R, v):  # it heaves; nothing; it grunts
    p = [1, 0.93, 1.06][v]
    return mix((rec("rock_scrape", 0.1 + 0.3 * v, 0.35, 0.6 * p, fade=(0.02, 0.1)), 0, 1), (rec("pig_grunt", [0.05, 0.3, 0.05][v], 0.35, 0.55 * p, fade=(0.03, 0.15)), 0.08, 0.6), (hits(R, "pebbles", 4, 0.05, 0.05, 0.8), 0.1, 0.4))


@sound("great_crab.sweep", -15, 3, "Great Crab sweeps")
def _(R, v):  # played five ticks before it lands: a rush of air that ends in a scrape
    p = [1, 0.93, 1.07][v]
    return mix((rec("whoosh_long", 0.2, 0.5, 0.8 * p, fade=(0.12, 0.15)), 0, 1), (rec("rock_scrape", 0.05 + 0.3 * v, 0.35, 0.85 * p, fade=(0.03, 0.15)), 0.2, 0.6), (hit("rocks", 3 * v, 0.3, 0.6 * p), 0.25, 0.4))


@sound("great_crab.snap", -13, 3, "Great Crab's claw snaps shut")
def _(R, v):
    p = [1, 0.93, 1.07][v]
    return space(R, mix((hit("walnut", v, 0.35, 0.36 * p), 0, 1), (hit("wood_knock", v, 0.3, 0.5 * p), 0, 0.8), (hit("bones_crunch", v, 0.2, 0.7 * p), 0, 0.5), (unit(thump(R, 70 * p, 0.2, 1.1, 0.4)), 0, 0.5)), 0.6, 0.18, 3200)


@sound("great_crab.throw", -15, 3, "Great Crab throws")
def _(R, v):  # a grunt behind a big swing
    p = [1, 0.93, 1.06][v]
    return mix((rec("whoosh_long", 0.25, 0.6, 0.95 * p, fade=(0.02, 0.35)), 0, 1), (rec("pig_grunt", [0.05, 0.3, 0.05][v], 0.35, 0.5 * p, fade=(0.01, 0.15)), 0, 0.6), (hit("knuckles", v, 0.15, 0.6 * p), 0, 0.5))


@sound("great_crab.dig", -17, 3, "Great Crab digs")
def _(R, v):
    p = [1, 0.93, 1.06][v]
    return mix((rec("ground", 0.1 + 0.2 * v, 0.6, 0.7 * p, fade=(0.02, 0.25)), 0, 1), (hits(R, "rocks", 6, 0.08, 0.08, 0.7 * p), 0, 0.7), (rec("debris", 0.4 + 0.4 * v, 0.7, 0.85 * p, fade=(0.02, 0.4)), 0.1, 0.5))


@sound("great_crab.smash", -11, 3, "A boulder breaks")
def _(R, v):
    p = [1, 0.92, 1.07][v]
    return space(R, mix((hit("rocks", 3 * v, 0.5, 0.42 * p), 0, 1), (unit(thump(R, 48 * p, 0.4, 1.2, 0.5)), 0, 0.8), (rec("debris", 0.3 + 0.5 * v, 1.0, 0.8 * p, fade=(0.005, 0.6)), 0.03, 0.8), (hits(R, "rocks", 8, 0.06, 0.2, 0.8 * p, slow=1.12), 0.06, 0.6)), 0.8, 0.2, 2600)


@sound("great_crab.tuck", -15, 2, "Great Crab shuts itself in")
def _(R, v):  # 0.8 s: legs snapped in, and the house dropped on the ground at 0.4 s
    p = [1, 0.93][v]
    return space(R, mix((hits(R, "nutshell", 7, 0.045, 0.02, 0.75 * p, slow=0.92), 0, 0.8), (big_knock(R, 0.85 * p, v), 0.4, 1), (hit("rocks", 2 * v, 0.4, 0.55 * p), 0.4, 0.5)), 0.7, 0.2, 2800)


@sound("great_crab.roll", -19, 4, "Great Crab spins")
def _(R, v):  # a third of a second of a stone house ground round on stone; they follow each other
    p = [1, 0.95, 1.05, 0.98][v]
    return mix((rec("rock_scrape", 0.05 + 0.2 * v, 0.5, 0.62 * p, fade=(0.08, 0.18)), 0, 1), (rec("low_woosh", 0.1, 0.45, 1.1 * p, fade=(0.1, 0.15)), 0, 0.7), (hits(R, "pebbles", 4, 0.09, 0.06, 0.8 * p), 0, 0.4))


@sound("great_crab.bounce", -12, 3, "Great Crab's house hits something")
def _(R, v):
    p = [1, 0.93, 1.07][v]
    return space(R, mix((big_knock(R, 0.95 * p, v), 0, 1), (hit("rocks", 3 * v, 0.4, 0.5 * p), 0, 0.7), (hits(R, "pebbles", 5, 0.06, 0.1, 0.8), 0.06, 0.4)), 0.8, 0.22, 3000)


@sound("great_crab.dizzy", -20, 2, "Great Crab is dizzy")
def _(R, v):  # 4 s: it sways, and what goes round in its head hums
    p = [1, 0.92][v]
    sway = [(rec("creak_a", 0.1 + 0.4 * i, 0.5, (0.5 + 0.06 * (i % 2)) * p, fade=(0.12, 0.2)), 0.2 + 0.85 * i, 0.5) for i in range(4)]
    moan = rec("cow_a", 0.3, 0.9, [(0, 0.5 * p), (0.3, 0.62 * p), (0.6, 0.46 * p), (1, 0.55 * p)], fade=(0.2, 0.4))
    return space(R, mix(*sway, (moan, 0.4, 0.7), (moan, 2.1, 0.55), (hits(R, "nutshell", 14, 0.2, 0.12, 0.8 * p), 0.3, 0.4)), 1.0, 0.28, 2600)


@sound("great_crab.knock", -10, 2, "Great Crab knocks on its house")
def _(R, v):
    return space(R, big_knock(R, [1, 0.94][v], v), 1.6, 0.34, 3000)


@sound("great_crab.crack", -12, 3, "Great Crab's house breaks")
def _(R, v):  # a piece off: the crack, and the bones of it coming down
    p = [1, 0.92, 1.07][v]
    return space(R, mix((hit("bones_crunch", v, 0.6, 0.5 * p), 0, 1), (hit("branch_break", 0, 0.3, 0.6 * p), 0, 0.6), (hits(R, "bones_rattle", 6, 0.13, 0.15, 0.6 * p, slow=0.95), 0.25, 0.8), (hit("wood_knock", v, 0.4, 0.4 * p), 0.55, 0.6)), 0.9, 0.22, 3200)


@sound("great_crab.clang", -20, 3, "A blow glances off the Great Crab's house")
def _(R, v):
    p = [1, 0.93, 1.07][v]
    return mix((hit("wood_knock", v, 0.25, 0.62 * p), 0, 1), (hit("ceramic_a", 0, 0.25, 0.6 * p), 0, 0.5), (hit("bones_rattle", v, 0.2, 0.75 * p), 0.02, 0.4))


@sound("great_crab.arrive", -8, 1, "Great Crab moves in")
def _(R, v):  # it bursts out of the ground, house and all, with a roar like a foghorn
    horn = mix((rec("cow_b", 0, 1.55, [(0, 0.34), (0.3, 0.42), (1, 0.3)], fade=(0.06, 0.7)), 0, 1), (rec("low_growl", 0.4, 1.6, 0.42, fade=(0.1, 0.8)), 0, 0.6))
    return space(R, mix((dragon_slam(R, 0.8, 0), 0, 1), (rec("debris", 0.3, 2.0, 0.7, fade=(0.01, 1.0)), 0.05, 0.8), (horn, 0.35, 0.8), (big_knock(R, 0.8, 1), 0.85, 0.5)), 1.4, 0.28, 2600)


# ---------------------------------------------------------------- The Gathered: several who breathe at once, dry joints, wet ground

def lasting(name, start, secs, speed, **kw):  # rec, but secs is how long it is heard, whatever the speed; less if the recording is over by then
    pace = speed if not isinstance(speed, list) else sum(k for _, k in speed) / len(speed)
    whole = len(recording(name)) / SR
    dur = min(secs * pace, whole)
    for at in (start, 0.0, 0.1, 0.25, 0.4, 0.8):  # somewhere there is something to hear
        try:
            return rec(name, min(at, whole - dur), dur, speed, **kw)
        except ValueError:
            continue
    raise ValueError(f"{name}: nothing to hear")


def many(R, name, starts, dur, speed, spread, amp=0.7, room=1.6):  # the same throat from several places, no two of them together
    parts = [(lasting(name, a, dur, speed * R.uniform(0.93, 1.07), fade=(0.15 * dur, 0.35 * dur)), i * spread * R.uniform(0.7, 1.3), amp * (1 - 0.08 * i)) for i, a in enumerate(starts)]
    return mix(*parts)


def limb(R, k, v, n=7, gap=0.08):  # an arm with too many joints, one after another
    return mix((hits(R, "knuckles", n, gap, 0.1, 0.62 * k, slow=0.95), 0, 1), (hits(R, "bones_crunch", max(2, n // 2), gap * 2, 0.1, 0.6 * k), 0.02, 0.45), (lasting("creak_a", 0.1 + 0.3 * v, n * gap, 0.5 * k, fade=(0.1, 0.15)), 0, 0.4))


def wet_hand(R, k, v):  # a flat hand on wet ground: hits at 0
    p = [1, 0.92, 1.07][v % 3] * k
    return mix((hit("concrete_slap", v, 0.35, 0.6 * p), 0, 1), (unit(thump(R, 52 * p, 0.35, 1.1, 0.5)), 0, 0.7), (lasting("squelch", 0.1 + 0.25 * v, 0.4, 0.7 * p, fade=(0.005, 0.25)), 0.01, 0.5), (hits(R, "bones_rattle", 4, 0.05, 0.1, 0.7 * p), 0.03, 0.3))


@sound("the_gathered.ambient", -21, 4, "The Gathered breathes")
def _(R, v):  # not one breath but several, and somebody among them who whispers
    p = [1, 0.92, 1.06, 0.96][v]
    return space(R, mix((many(R, "dying_breath", [0.1, 0.9, 0.5], 1.3, 0.55 * p, 0.34), 0, 1), (lasting("whispers", 0.4 + 0.9 * v, 1.4, 0.62 * p, fade=(0.3, 0.6)), 0.5, 0.4), (lasting("groan", 0.1, 1.2, 0.45 * p, fade=(0.3, 0.5)), 0.3, 0.35)), 1.9, 0.36, 2200)


@sound("the_gathered.hurt", -17, 4, "The Gathered hurts")
def _(R, v):  # dry wood and a throat; the others answer a moment late
    p = [1, 0.92, 1.07, 0.96][v]
    cry = lasting(["gasp_a", "groan", "gasp_b", "groan"][v], [0.02, 0.2, 0.02, 0.6][v], 0.45, [(0, 0.66 * p), (1, 0.45 * p)], fade=(0.01, 0.2))
    return space(R, mix((hit("bones_crunch", v, 0.3, 0.55 * p), 0, 1), (cry, 0.02, 0.8), (cry, 0.13, 0.35), (cry, 0.22, 0.2)), 1.2, 0.28, 2400)


@sound("the_gathered.death", -11, 1, "The Gathered come apart")
def _(R, v):  # 6.1 s with the clip: all of them breathe out, its arms give at 1.1 and 1.5 s, one after another lets go, and it is drawn under
    out = many(R, "dying_breath", [0.1, 0.5, 0.9, 1.2, 0.3, 0.7], 1.9, 0.6, 0.62, 0.8)
    chord = [(lasting("sing_glass", 0.3 + 0.15 * i, 2.4, k, fade=(0.5, 1.6)), 1.2 + 0.55 * i, 0.28) for i, k in enumerate((0.5, 0.6, 0.75, 0.67, 0.5))]
    return space(R, mix((lasting("scream_hiss", 0.3, 1.0, [(0, 0.6), (1, 0.3)], fade=(0.03, 0.8)), 0, 0.7), (out, 0.4, 1), (limb(R, 0.9, 0, 6), 0.95, 0.6), (limb(R, 0.85, 1, 6), 1.4, 0.5), *chord,
                         (lasting("ground", 0.1, 2.2, 0.5, fade=(0.5, 0.9)), 3.7, 0.7), (lasting("squelch", 0.2, 0.9, 0.5, fade=(0.1, 0.5)), 4.9, 0.4)), 2.6, 0.4, 2600)


@sound("the_gathered.step", -28, 5, STEP)
def _(R, v):  # the heel of a big hand, and its fingers after it
    p = [1, 0.92, 1.07, 0.96, 1.03][v]
    return mix((hit("concrete_slap", v % 3, 0.22, 0.52 * p), 0, 1), (hits(R, "stone_taps", 4, 0.028, 0.1, 0.75 * p), 0.03, 0.6), (hit("knuckles", v, 0.1, 0.6 * p), 0.05, 0.4))


@sound("the_gathered.draw", -19, 3, "The Gathered draws back a hand")
def _(R, v):  # 0.7 s: joint after joint, and a breath held
    p = [1, 0.93, 1.06][v]
    return space(R, mix((limb(R, p, v, 8, 0.085), 0, 1), (lasting("long_breath", 1.3, 0.7, [(0, 0.6 * p), (1, 0.9 * p)], back=True, fade=(0.2, 0.03)), 0, 0.5)), 0.9, 0.22, 2600)


@sound("the_gathered.reach", -13, 3, "The Gathered reaches")
def _(R, v):  # it closes a quarter of a second in
    p = [1, 0.93, 1.07][v]
    return space(R, mix((lasting("low_woosh", 0.1, 0.5, 1.1 * p, fade=(0.06, 0.2)), 0, 0.9), (hits(R, "knuckles", 6, 0.035, 0.1, 0.75 * p), 0, 0.5), (hit("bones_crunch", v, 0.35, 0.5 * p), 0.25, 1), (hit("walnut", v, 0.25, 0.4 * p), 0.25, 0.6),
                         (unit(thump(R, 60 * p, 0.25, 1.1, 0.4)), 0.25, 0.5)), 0.9, 0.22, 2800)


@sound("the_gathered.slap", -13, 3, "The Gathered's hand feels for somebody")
def _(R, v):
    return space(R, wet_hand(R, 1, v), 1.0, 0.24, 2400)


@sound("the_gathered.pound", -10, 3, "The Gathered's hands come down")
def _(R, v):
    return mix((dragon_slam(R, 0.9, v), 0, 0.9), (wet_hand(R, 0.85, v), 0, 0.8), (wet_hand(R, 0.8, v + 1), 0.035, 0.5))


@sound("the_gathered.hush", -15, 2, "The Gathered listens")
def _(R, v):  # one breath in, by all of them at once, that stops short; then nothing but a ring at the edge of hearing
    p = [1, 0.95][v]
    inn = mix(*[(lasting("breath_scared", 0.1 + 0.3 * i, 0.8, [(0, 0.5 * p), (1, 0.75 * p)], back=True, fade=(0.3, 0.02)), 0.02 * i, 0.7) for i in range(3)])
    return space(R, mix((inn, 0, 1), (lasting("long_breath", 1.3, 0.85, [(0, 0.5 * p), (1, 0.8 * p)], back=True, fade=(0.3, 0.02)), 0, 0.8), (lasting("sing_glass", 0.4, 2.4, 1.5 * p, fade=(0.6, 1.4)), 0.8, 0.14)), 1.4, 0.3, 3000)


@sound("the_gathered.heart", -17, 2, "Something beats in the dark")
def _(R, v):
    p = [1, 0.94][v]
    return space(R, mix((unit(thump(R, 46 * p, 0.22, 1.1, 0.3)), 0, 1), (lasting("pipe_thump", 0.05, 0.3, 0.45 * p), 0, 0.35), (unit(thump(R, 40 * p, 0.3, 1.1, 0.3)), 0.21, 0.75)), 1.3, 0.3, 900)


@sound("the_gathered.slump", -14, 2, "The Gathered hangs open")
def _(R, v):  # all of it breathes out and lets go
    p = [1, 0.94][v]
    return space(R, mix((many(R, "dying_breath", [0.1, 0.8, 0.4], 1.6, 0.5 * p, 0.16, 0.9), 0, 1), (limb(R, 0.85 * p, v, 6, 0.09), 0.1, 0.6), (lasting("creak_b", 0.2, 0.9, 0.5 * p, fade=(0.1, 0.4)), 0.35, 0.5), (lasting("squelch", 0.1 + 0.3 * v, 0.6, 0.5 * p, fade=(0.05, 0.3)), 0.6, 0.45)), 1.6, 0.32, 2200)


@sound("the_gathered.fall", -13, 2, "The Gathered sinks on its arms")
def _(R, v):
    p = [1, 0.93][v]
    return space(R, mix((unit(thump(R, 40 * p, 0.45, 1.2, 0.5)), 0, 1), (hit("bones_rattle", v, 0.5, 0.45 * p), 0, 0.7), (wet_hand(R, 0.7 * p, v), 0.02, 0.6), (lasting("debris", 0.4, 0.8, 0.7 * p, fade=(0.01, 0.5)), 0.05, 0.4)), 1.1, 0.24, 2200)


@sound("the_gathered.scream", -7, 2, "The Gathered screams")
def _(R, v):  # it lands a tenth of a second in: seven throats, none of them in tune with another
    p = [1, 0.94][v]
    voices = [("long_scream", 0.3, 0.42, 0.9), ("scream_hiss", 0.3, 0.55, 0.8), ("man_scream", 0.1, 0.5, 0.6), ("howler", 0.3, 0.6, 0.5), ("long_scream", 0.9, 0.3, 0.8)]
    out = [(lasting(n, a, 2.0, [(0, 0.85 * k * p), (0.08, 1.05 * k * p), (0.5, k * p), (1, 0.6 * k * p)], fade=(0.015, 1.1)), 0.09 + 0.02 * i, amp) for i, (n, a, k, amp) in enumerate(voices)]
    return space(R, mix((lasting("gasp_a", 0.02, 0.12, 0.7 * p, fade=(0.01, 0.02)), 0, 0.4), *out, (unit(thump(R, 38 * p, 0.7, 1.2, 0.5)), 0.1, 0.7), (lasting("thunder_a", 0.45, 1.8, 0.5 * p, fade=(0.004, 1.2)), 0.1, 0.4)), 2.6, 0.36, 2800)


@sound("the_gathered.seek", -19, 3, "The Gathered feels about")
def _(R, v):  # fingers over stone, a stop, a sniff
    p = [1, 0.93, 1.06][v]
    return space(R, mix((hits(R, "stone_taps", 9, 0.09, 0.1, 0.7 * p, slow=1.04), 0, 0.7), (lasting("rock_scrape", 0.1 + 0.3 * v, 0.7, 0.8 * p, fade=(0.1, 0.3)), 0.2, 0.35), (lasting("breath_scared", 0.1 + 0.3 * v, 0.5, 0.6 * p, back=True, fade=(0.15, 0.05)), 1.15, 0.7),
                         (lasting("whispers", 0.6 + v, 0.9, 0.6 * p, fade=(0.2, 0.4)), 0.9, 0.35)), 1.3, 0.28, 2600)


@sound("the_gathered.sink", -13, 2, "The Gathered goes under")
def _(R, v):  # 1.6 s, drawn down through wet ground
    p = [1, 0.94][v]
    return space(R, mix((lasting("ground", 0.1, 1.6, [(0, 0.7 * p), (1, 0.4 * p)], fade=(0.2, 0.5)), 0, 1), (lasting("slime", 0.2, 1.3, 0.5 * p, fade=(0.2, 0.4)), 0.2, 0.7), (many(R, "dying_breath", [0.2, 0.9], 1.3, 0.45 * p, 0.3), 0.1, 0.6), (unit(rumble(R, 1.8, 26, 90)), 0, 0.5)), 1.2, 0.26, 1800)


@sound("the_gathered.under", -13, 2, "Something comes up from below")
def _(R, v):  # 1.2 s that grow under the feet
    p = [1, 0.94][v]
    return shape(mix((unit(rumble(R, 1.3, 28, 110)), 0, 1), (hits(R, "rocks", 10, 0.13, 0.1, 0.6 * p, slow=0.9), 0, 0.7), (limb(R, 0.7 * p, v, 12, 0.09), 0.05, 0.6)), [(0, 0.15), (0.6, 0.5), (0.95, 1), (1, 0.6)])


@sound("the_gathered.rise", -10, 2, "The Gathered bursts out of the ground")
def _(R, v):  # nine ticks before it bites: the ground goes a moment in, and it comes with a breath through every throat
    p = [1, 0.94][v]
    return space(R, mix((dragon_slam(R, 0.85 * p, v), 0.12, 1), (lasting("ground", 0.1, 0.5, 0.8 * p, fade=(0.1, 0.2)), 0, 0.7), (lasting("scream_hiss", 0.3, 0.9, [(0, 0.4 * p), (0.5, 0.7 * p), (1, 0.4 * p)], fade=(0.1, 0.5)), 0.12, 0.7), (hits(R, "knuckles", 8, 0.04, 0.1, 0.6 * p), 0.1, 0.4)), 1.4, 0.26, 2600)


@sound("the_gathered.bite", -11, 2, "The Gathered's ribs snap shut")
def _(R, v):
    p = [1, 0.93][v]
    return space(R, mix((hit("walnut", v, 0.4, 0.3 * p), 0, 1), (hit("bones_crunch", v, 0.45, 0.45 * p), 0, 1), (hit("wood_knock", v, 0.35, 0.4 * p), 0.012, 0.7), (unit(thump(R, 55 * p, 0.3, 1.1, 0.4)), 0, 0.6)), 1.0, 0.24, 2600)


@sound("the_gathered.lose", -12, 3, "A face of The Gathered goes out")
def _(R, v):  # a mask cracks, somebody breathes out for the last time, and the light rings down
    p = [1, 0.92, 1.07][v]
    return space(R, mix((hit("ceramic_a", 0, 0.4, 0.5 * p), 0, 0.9), (hit("bones_crunch", v, 0.4, 0.6 * p), 0, 0.9), (hits(R, "ceramic_b", 5, 0.09, 0.12, 0.7 * p, slow=1.1), 0.15, 0.45), (lasting("dying_breath", 0.1 + 0.3 * v, 1.4, 0.75 * p, fade=(0.1, 0.8)), 0.15, 0.7),
                         (lasting("sing_glass", 0.4, 1.8, [(0, 0.8 * p), (1, 0.4 * p)], fade=(0.05, 1.2)), 0.05, 0.35)), 2.0, 0.34, 3200)


@sound("the_gathered.haul", -13, 3, "The Gathered hauls itself up")
def _(R, v):
    p = [1, 0.94, 1.05][v]
    return space(R, mix((lasting("rock_scrape", 0.05 + 0.2 * v, 0.8, 0.5 * p, fade=(0.1, 0.3)), 0, 1), (limb(R, 0.8 * p, v, 6, 0.1), 0, 0.7), (lasting("groan", 0.2 + 0.4 * v, 0.9, 0.42 * p, fade=(0.15, 0.4)), 0.05, 0.7), (lasting("debris", 0.3 + 0.4 * v, 0.9, 0.7 * p, fade=(0.02, 0.5)), 0.2, 0.5)), 1.4, 0.28, 2200)


@sound("the_gathered.hand", -15, 3, "Fingers come up out of the ground")
def _(R, v):  # it closes at 0.8 s (the_gathered.close)
    p = [1, 0.93, 1.07][v]
    return space(R, mix((hits(R, "pebbles", 7, 0.07, 0.1, 0.8 * p), 0, 0.7), (hits(R, "knuckles", 9, 0.08, 0.1, 0.8 * p, slow=0.92), 0.02, 0.8), (lasting("ground", 0.1 + 0.2 * v, 0.7, [(0, 0.7 * p), (1, 1.0 * p)], fade=(0.1, 0.15)), 0.05, 0.8)), 0.8, 0.22, 2800)


@sound("the_gathered.close", -13, 3, "A hand closes")
def _(R, v):
    p = [1, 0.93, 1.07][v]
    return space(R, mix((hit("bones_crunch", v, 0.3, 0.6 * p), 0, 1), (hit("walnut", v, 0.25, 0.45 * p), 0, 0.7), (hits(R, "knuckles", 5, 0.012, 0.1, 0.7 * p), 0, 0.6), (lasting("squelch", 0.1 + 0.25 * v, 0.3, 0.7 * p, fade=(0.005, 0.2)), 0.02, 0.4)), 0.7, 0.2, 2800)


# ---------------------------------------------------------------- the small sounds between calls (small_sounds.py)

SOUNDS.update(SMALL)


# ---------------------------------------------------------------- The True Wyrm: a throat eighty blocks long, wind, and glass far inside it

def deep_song(R, k, secs, v=0):  # what whales would sing if they were made of sky: two low calls that slide, and a rubbed glass that follows them
    a = lasting(["cow_b", "howler", "cow_a", "howler"][v % 4], [0.05, 0.4, 0.2, 1.1][v % 4], secs, [(0, 0.3 * k), (0.35, 0.42 * k), (0.7, 0.36 * k), (1, 0.25 * k)], fade=(0.25 * secs, 0.45 * secs))
    b = lasting("bowed_glass", 0.2 + 0.3 * (v % 3), secs * 0.8, [(0, 0.32 * k), (0.5, 0.4 * k), (1, 0.3 * k)], fade=(0.3 * secs, 0.4 * secs))
    return mix((a, 0, 1), (b, 0.18 * secs, 0.4), (lasting("tube_roar", 0.2, secs, 0.4 * k, fade=(0.3 * secs, 0.5 * secs)), 0, 0.35))


def its_scales(R, k, n, gap):  # plates as big as doors, one over the next
    return mix((hits(R, "ceramic_c", n, gap, 0.12, 0.5 * k, slow=1.02), 0, 1), (hits(R, "saucers", max(3, n // 2), gap * 2, 0.12, 0.6 * k), 0.03, 0.5), (hits(R, "wood_knock", n, gap, 0.1, 0.5 * k), 0.015, 0.5))


def its_wind(R, v, secs, k, rise=False):  # that much of it going by
    a, b = lasting("gale", 0.6 + 1.1 * v, secs, 0.7 * k, fade=(0.25 * secs, 0.4 * secs)), lasting("whoosh_long", 0.3, secs, 0.45 * k, fade=(0.3 * secs, 0.4 * secs))
    return shape(mix((a, 0, 1), (b, 0, 0.8), (unit(rumble(R, secs, 24, 80)), 0, 0.35)), [(0, 0.1), (0.85, 1), (1, 0.7)] if rise else [(0, 0.4), (0.4, 1), (1, 0)])


@sound("true_wyrm.ambient", -13, 4, "True Wyrm sings")
def _(R, v):
    return space(R, deep_song(R, [1, 0.9, 1.08, 0.96][v], [4.2, 4.8, 3.8, 4.4][v], v), 3.2, 0.42, 1700)


@sound("true_wyrm.answer", -7, 1, "Something answers from below")
def _(R, v):  # from very far down, and then not so far
    return space(R, mix((deep_song(R, 0.72, 5.0, 0), 0, 0.75), (deep_song(R, 0.9, 3.6, 1), 2.6, 1), (its_wind(R, 1, 4.5, 0.8, True), 2.2, 0.8), (unit(rumble(R, 6.5, 20, 70)), 0, 0.5)), 3.6, 0.45, 1500)


@sound("true_wyrm.hurt", -13, 4, "True Wyrm hurts")
def _(R, v):
    p = [1, 0.92, 1.07, 0.96][v]
    return space(R, mix((hit("ceramic_c", v, 0.3, 0.45 * p), 0, 0.8), (lasting(["howler", "cow_b", "howler", "cow_a"][v], [0.5, 0.1, 1.2, 0.3][v], 0.8, [(0, 0.62 * p), (0.2, 0.7 * p), (1, 0.42 * p)], fade=(0.02, 0.4)), 0.01, 1), (lasting("bowed_glass", 0.3 * v, 0.7, 0.55 * p, fade=(0.02, 0.4)), 0, 0.3)), 1.6, 0.3, 2300)


@sound("true_wyrm.death", -6, 1, "True Wyrm comes apart")
def _(R, v):  # 7.5 s with the clip: a scream, a long call that runs down, and plate after plate coming off from the tail on
    cry = mix((lasting("howler", 0.4, 2.2, [(0, 0.55), (0.12, 0.75), (1, 0.4)], fade=(0.03, 1.2)), 0, 1), (lasting("scream_hiss", 0.3, 1.8, [(0, 0.45), (1, 0.28)], fade=(0.05, 1.0)), 0, 0.5))
    song = lasting("cow_b", 0.05, 4.6, [(0, 0.36), (0.5, 0.27), (1, 0.16)], fade=(0.8, 2.5))
    return space(R, mix((cry, 0, 1), (song, 1.7, 0.9), (its_scales(R, 0.9, 30, 0.15), 1.7, 0.45), (lasting("bowed_glass", 0.2, 3.5, [(0, 0.42), (1, 0.24)], fade=(0.8, 2.0)), 3.4, 0.4), (its_wind(R, 0, 5, 0.7), 1.5, 0.5), (unit(rumble(R, 6, 20, 75)), 0, 0.4)), 3.6, 0.42, 1900)


@sound("true_wyrm.roar", -6, 2, "True Wyrm roars")
def _(R, v):  # its jaws are down at half a second, and it holds
    p = [1, 0.93][v]
    voices = [("howler", 0.4, 0.42, 1), ("cow_b", 0.1, 0.5, 0.8), ("tube_roar", 0.2, 0.62, 0.8), ("dino_hiss", 1.4, 0.55, 0.5), ("scream_hiss", 0.4, 0.34, 0.45)]
    out = [(lasting(n, a, 2.0, [(0, 0.75 * k * p), (0.25, 1.1 * k * p), (0.6, k * p), (1, 0.62 * k * p)], fade=(0.18, 1.0)), 0.08 + 0.015 * i, amp) for i, (n, a, k, amp) in enumerate(voices)]
    return space(R, mix(*out, (lasting("bowed_glass", 0.4, 1.8, 0.42 * p, fade=(0.3, 0.9)), 0.3, 0.3), (its_scales(R, 0.9 * p, 8, 0.05), 0.12, 0.3), (unit(rumble(R, 2.4, 22, 90)), 0, 0.5)), 3.0, 0.4, 2300)


@sound("true_wyrm.swallow", -8, 1, "True Wyrm's jaws close")
def _(R, v):  # shut at 0 s on something that rings, and it goes down a very long way
    return space(R, mix((hit("walnut", 0, 0.4, 0.25), 0, 0.8), (unit(thump(R, 40, 0.6, 1.2, 0.5)), 0, 1), (hit("window_break", 0, 0.8, 0.6), 0.02, 0.5), (lasting("bowl_high", 0, 2.4, [(0, 0.9), (1, 0.4)], fade=(0.01, 1.6)), 0.05, 0.6), (lasting("swallow", 4.05, 1.2, 0.3), 0.6, 0.7), (lasting("tube_roar", 0.2, 1.8, [(0, 0.6), (1, 0.3)], fade=(0.4, 0.8)), 0.6, 0.4)), 2.6, 0.38, 2300)


@sound("true_wyrm.snap", -11, 3, "True Wyrm snaps")
def _(R, v):
    p = [1, 0.92, 1.07][v]
    return space(R, mix((hit("walnut", v, 0.4, 0.26 * p), 0, 1), (hit("wood_knock", v, 0.35, 0.34 * p), 0.01, 0.8), (unit(thump(R, 46 * p, 0.35, 1.1, 0.4)), 0, 0.8), (lasting("dino_hiss", 1.4, 0.6, 0.6 * p, fade=(0.02, 0.4)), 0.04, 0.4)), 1.4, 0.28, 2600)


@sound("true_wyrm.rush", -8, 3, "True Wyrm rushes past")
def _(R, v):  # it is on you a second in, and the length of it follows
    p = [1, 0.93, 1.06][v]
    return space(R, mix((its_wind(R, v, 3.4, 1.15 * p), 0, 1), (lasting("thunder_roll", 0.3, 3.0, 0.7 * p, fade=(0.5, 1.6)), 0, 0.45), (its_scales(R, 1.1 * p, 22, 0.1), 0.6, 0.28), (lasting("howler", 0.6, 1.4, [(0, 0.4 * p), (0.5, 0.55 * p), (1, 0.34 * p)], fade=(0.3, 0.7)), 0, 0.4)), 1.8, 0.28, 2400)


@sound("true_wyrm.inhale", -11, 2, "True Wyrm draws breath")
def _(R, v):  # 1.4 s: the air goes the wrong way
    p = [1, 0.93][v]
    return space(R, shape(mix((lasting("long_breath", 0.6, 1.45, [(0, 0.4 * p), (1, 0.8 * p)], back=True, fade=(0.2, 0.03)), 0, 1), (lasting("gale", 1.0, 1.45, [(0, 0.5 * p), (1, 1.2 * p)], fade=(0.3, 0.03)), 0, 0.8), (lasting("bowed_glass", 0.3, 1.4, [(0, 0.35 * p), (1, 0.6 * p)], fade=(0.4, 0.04)), 0, 0.4), (lasting("tube_roar", 0.2, 1.4, [(0, 0.35 * p), (1, 0.55 * p)], fade=(0.3, 0.04)), 0, 0.5)), [(0, 0.15), (0.6, 0.55), (0.96, 1), (1, 0.4)]), 1.3, 0.26, 2600)


@sound("true_wyrm.blast", -8, 2, "True Wyrm breathes out")
def _(R, v):  # 2.8 s, as long as it lasts
    p = [1, 0.93][v]
    body = mix((lasting("torch", 0.5, 2.9, 0.5 * p, fade=(0.03, 0.7)), 0, 1), (lasting("gale", 0.8 + v, 2.9, 1.0 * p, fade=(0.03, 0.7)), 0, 0.9), (lasting("tube_roar", 0.2, 2.8, 0.6 * p, fade=(0.03, 0.8)), 0, 0.8), (lasting("spray_a", 0.1, 2.6, 0.5 * p, fade=(0.05, 0.8)), 0, 0.3))
    return space(R, mix((body, 0, 1), (lasting("howler", 0.5, 2.2, 0.36 * p, fade=(0.05, 1.0)), 0, 0.5), (unit(rumble(R, 3, 24, 90)), 0, 0.45)), 1.8, 0.28, 2700)


@sound("true_wyrm.rattle", -10, 2, "True Wyrm's scales stand up")
def _(R, v):  # 1.3 s, from its head to its tail, faster and faster: hold on
    p = [1, 0.94][v]
    return space(R, mix((shape(its_scales(R, 1.15 * p, 26, 0.05), [(0, 0.2), (0.8, 1), (1, 0.8)]), 0, 1), (shape(hits(R, "rainstick", 12, 0.1, 0.15, 0.8 * p), [(0, 0.3), (1, 1)]), 0, 0.6), (lasting("low_growl", 0.4, 1.3, [(0, 0.4 * p), (1, 0.62 * p)], fade=(0.2, 0.1)), 0, 0.7)), 1.2, 0.24, 2800)


@sound("true_wyrm.roll", -8, 2, "True Wyrm rolls over")
def _(R, v):
    p = [1, 0.94][v]
    return space(R, mix((its_wind(R, v, 2.8, 0.95 * p), 0, 1), (its_scales(R, 0.85 * p, 28, 0.075), 0, 0.5), (lasting("creak_a", 0.1, 1.8, 0.3 * p, fade=(0.2, 0.8)), 0.1, 0.5), (lasting("cow_b", 0.1, 1.8, [(0, 0.3 * p), (0.5, 0.42 * p), (1, 0.26 * p)], fade=(0.2, 0.9)), 0.1, 0.6)), 1.8, 0.28, 2400)


@sound("true_wyrm.writhe", -6, 2, "True Wyrm writhes")
def _(R, v):  # 3.3 s: it screams, and again, lower
    p = [1, 0.94][v]
    one = mix((lasting("howler", 0.4, 1.5, [(0, 0.6 * p), (0.2, 0.85 * p), (1, 0.45 * p)], fade=(0.02, 0.8)), 0, 1), (lasting("long_scream", 0.4, 1.3, 0.34 * p, fade=(0.03, 0.7)), 0, 0.5))
    two = mix((lasting("cow_b", 0.05, 1.9, [(0, 0.55 * p), (0.3, 0.62 * p), (1, 0.3 * p)], fade=(0.05, 1.1)), 0, 1), (lasting("dino_hiss", 1.4, 1.5, 0.5 * p, fade=(0.1, 0.9)), 0, 0.45))
    return space(R, mix((one, 0, 1), (two, 1.25, 0.95), (its_scales(R, p, 26, 0.1), 0.2, 0.35), (its_wind(R, v, 3.2, 1.0 * p), 0, 0.6)), 2.6, 0.36, 2300)


@sound("true_wyrm.dim", -8, 2, "A star of the True Wyrm goes out")
def _(R, v):  # glass breaks round a light, and the note it held slides away
    p = [1, 0.94][v]
    return space(R, mix((hit("window_break", v, 1.0, 0.7 * p), 0, 1), (lasting("bowl_high", 0, 3.2, [(0, 1.1 * p), (0.3, 0.8 * p), (1, 0.32 * p)], fade=(0.005, 2.2)), 0, 0.9), (lasting("bowl_low", 0, 3.0, [(0, 0.7 * p), (1, 0.35 * p)], fade=(0.02, 2.0)), 0.1, 0.6), (unit(thump(R, 42 * p, 0.6, 1.2, 0.5)), 0, 0.7), (hits(R, "tiny_chimes_a", 8, 0.13, 0.2, 0.7 * p, slow=1.1), 0.2, 0.35)), 3.0, 0.4, 3600)


@sound("true_wyrm.coil", -12, 2, "True Wyrm winds round you")
def _(R, v):
    p = [1, 0.93][v]
    return space(R, mix((its_wind(R, v, 3.0, 0.75 * p), 0, 1), (lasting("low_growl", 0.4, 2.6, [(0, 0.34 * p), (0.5, 0.45 * p), (1, 0.34 * p)], fade=(0.6, 1.0)), 0.1, 0.8), (its_scales(R, 0.7 * p, 16, 0.16), 0.2, 0.2)), 1.8, 0.3, 1900)


@sound("true_wyrm.dive", -6, 2, "True Wyrm falls out of the sky")
def _(R, v):  # its jaws are open half a second in; then the fall, which grows till it is there
    p = [1, 0.94][v]
    fall = shape(mix((lasting("howler", 0.4, 2.8, [(0, 0.95 * p), (1, 0.42 * p)], fade=(0.1, 0.4)), 0, 1), (lasting("scream_hiss", 0.3, 2.4, [(0, 0.6 * p), (1, 0.3 * p)], fade=(0.1, 0.4)), 0, 0.5), (its_wind(R, v, 2.8, 1.3 * p, True), 0, 1)), [(0, 0.3), (0.2, 0.7), (0.9, 1), (1, 0.5)])
    return space(R, mix((lasting("cow_b", 0.1, 1.2, [(0, 0.4 * p), (0.5, 0.6 * p), (1, 0.45 * p)], fade=(0.1, 0.5)), 0, 0.7), (fall, 0.35, 1)), 2.0, 0.3, 2500)


@sound("true_wyrm.step", -24, 5, STEP)
def _(R, v):  # a boot on a plate with an arm's length of hollow under it
    return mix((hit("ceramic_d", v, 0.16, 0.55 * R.uniform(0.94, 1.06)), 0, 1), (hit("wood_knock", v, 0.16, 0.6 * R.uniform(0.94, 1.06)), 0, 0.6))


# ---------------------------------------------------------------- creatures that turned into their own kind


def longer(fn, had, recipes):
    return lambda R, v: fn(R, v) if v < had else recipes[v - had](R, v)


for _name, _recipes in MORE.items():
    _db, _had, _sub, _fn = SOUNDS[_name]
    SOUNDS[_name] = (_db, _had + len(_recipes), _sub, longer(_fn, _had, _recipes))


# ---------------------------------------------------------------- the variants of the sky and the deep: their parents' voices, changed


def tuned(x, k):
    """The same sound k times as high, and that much shorter."""
    return np.interp(np.arange(0, len(x) - 1, k), np.arange(len(x)), x)


def kin(child, parent, name, was, tint, *leave):
    """Every sound of {parent} for {child}: each recipe as it is, then {tint}(R, v, sound, small). Subtitles by its own name."""
    for key in [k for k in SOUNDS if k.split(".")[0] == parent and k.split(".")[1] not in leave]:
        db, takes, sub, fn = SOUNDS[key]
        small = key.split(".")[1] in KINDS

        def made(R, v, fn=fn, small=small):
            return tint(R, v, unit(fn(R, v)), small)

        SOUNDS[f"{child}.{key.split('.')[1]}"] = (db, takes, sub and sub.replace(was, name), made)


def secs(x):
    return len(x) / SR


def in_sails(R, v, x, small):  # thinner, and the air in its side plates
    x = tuned(x, 1.14)
    return mix((x, 0, 1), (unit(part(R, v, "bedsheet", min(0.5, max(0.15, secs(x))), 1.5)), 0.01, 0.16 if small else 0.28))


def under_sculk(R, v, x, small):  # lower, heard through a wet skin, with the dark round it
    x = lowpass(tuned(x, 0.84), 2100, 1)
    return space(R, mix((x, 0, 1), (unit(part(R, v, "wet_catch", min(0.4, max(0.12, secs(x))), 0.7)), 0.02, 0.12 if small else 0.22)), 1.1, 0.32, 1500)


def with_static(R, v, x, small):  # glass on its back ticks against itself, and now and then it spits
    x = tuned(x, 0.95)
    return mix((x, 0, 1), (hits(R, "glass_strings", 1 if small else 3, 0.07, 0.09, 1.7 * R.uniform(0.92, 1.08)), 0.03, 0.18 if small else 0.32), (unit(highpass(part(R, v, "crackle", min(0.4, max(0.12, secs(x))), 1.4), 1800)), 0, 0.14 if small else 0.24))


def in_eggshell(R, v, x, small):  # a thin house: higher, and it crackles where the bone would knock
    x = highpass(tuned(x, 1.12), 180, 1)
    return mix((x, 0, 1), (hits(R, "eggshell_dry", 1 if small else 2, 0.08, 0.1, 1.05 * R.uniform(0.92, 1.08)), 0.01, 0.2 if small else 0.45))


kin("gale_scutter", "scutter", "Gale Scutter", "Scutter", in_sails)
kin("hushed_scutter", "scutter", "Hushed Scutter", "Scutter", under_sculk)
kin("storm_shardmole", "shardmole", "Storm Shardmole", "Shardmole", with_static)
kin("eggshell_knucklebone", "knucklebone", "Eggshell Knucklebone", "Knucklebone", in_eggshell)
kin("hushed_peeled", "peeled", "Hushed Peeled", "Peeled", under_sculk, "stare", "teleport")


@sound("gale_scutter.gust", -19, 3, "Wind takes a Gale Scutter")
def _(R, v):  # its plates clap shut and the air has it: a swell that carries on past you
    p = [1, 0.93, 1.07][v]
    return mix((hits(R, "mints", 5, 0.03, 0.05, 1.4 * p), 0, 0.5), (unit(rec("swoosh", 0, 0.7, 0.9 * p, fade=(0.05, 0.35))), 0.05, 1), (unit(part(R, v, "cloth_flap", 0.7, 1.35 * p, 3, (0.02, 0.4))), 0.12, 0.55))


@sound("storm_shardmole.charge", -17, 3, "Storm Shardmole takes the lightning")
def _(R, v):  # struck at 0 s: every rod rings, and it goes on spitting
    p = [1, 0.94, 1.06][v]
    return space(R, mix((unit(hit("thunder_a", v, 0.4, 1.3 * p)), 0, 0.5), (unit(part(R, v, "glass_strings", 1.2, 0.9 * p, 3, (0.003, 0.9))), 0.01, 0.9), (unit(highpass(part(R, v, "crackle", 1.4, 1.2 * p, 3, (0.01, 0.8)), 1500)), 0.05, 0.6)), 0.9, 0.25, 3500)


@sound("storm_shardmole.shock", -15, 3, "Storm Shardmole's charge jumps over")
def _(R, v):  # a snap at 0 s
    p = [1, 0.92, 1.08][v]
    return mix((unit(hit("match", v, 0.25, 1.5 * p)), 0, 0.8), (unit(hit("thunder_b", v, 0.35, 1.7 * p)), 0, 0.8), (unit(highpass(part(R, v, "crackle", 0.6, 1.5 * p, 3, (0.002, 0.4)), 1500)), 0.01, 0.8), (hits(R, "glass_strings", 3, 0.05, 0.15, 1.3 * p), 0.03, 0.35))


@sound("storm_shardmole.shed", -19, 3, "Storm Shardmole sheds its rods")
def _(R, v):  # it shakes, and glass comes off it piece by piece
    p = [1, 0.95, 1.06][v]
    return mix((hits(R, "glass_a", 4, 0.09, 0.3, 1.15 * p), 0.1, 0.8), (unit(part(R, v, "glass_strings", 0.7, 1.1 * p, 3, (0.02, 0.5))), 0, 0.6), (hits(R, "bottle_clink", 3, 0.13, 0.2, 1.3 * p), 0.3, 0.5))


@sound("hushed_scutter.alarm", -17, 4, "Hushed Scutter raises the alarm")
def _(R, v):  # its plates snap shut, and out of the ball a shrill dry rattle, twice
    p = [1, 0.95, 1.05, 1.1][v]
    call = unit(highpass(part(R, v, "cicada", 0.4, 0.8 * p, 4, (0.03, 0.12)), 500))
    return space(R, mix((hits(R, "nutshell", 5, 0.025, 0.06, 1.3 * p), 0, 0.6), (call, 0.12, 0.8), (unit(part(R, v, "sing_glass", 0.4, 0.8 * p, 4, (0.05, 0.2))), 0.12, 0.35), (call, 0.62, 0.65), (unit(part(R, v + 1, "sing_glass", 0.4, 0.8 * p, 4, (0.05, 0.2))), 0.62, 0.3)), 1.2, 0.35, 2200)


# ---------------------------------------------------------------- the long sounds under them (after kin: a variant has its own or none)

SOUNDS.update({k: (db, takes, None, fn) for k, (db, takes, fn) in LONG.items()})


# The same takes under another name, for a creature that is startled or knocked on and not hurt: only the subtitle differs.
SAME = {
    "chorus_crawler.squeak": ("chorus_crawler.hurt", "Chorus Crawler squeaks"),
    "seam_crawler.yelp": ("seam_crawler.hurt", "Seam Crawler starts back"),
    "shardmole.squeak": ("shardmole.hurt", "Shardmole squeaks"),
    "cluster_dragon.crash": ("cluster_dragon.slam", "Dragon crashes"),
    "wild_dragon.crash": ("wild_dragon.slam", "Ragwing crashes"),
    "stilled.flinch": ("stilled.hurt", "Stilled flinches"),
    "shellward.knock": ("shellward.hurt_shut", "Shellward's shell knocks"),
    "knucklebone.yelp": ("knucklebone.hurt", "Knucklebone starts back"),
    "storm_shardmole.squeak": ("storm_shardmole.hurt", "Storm Shardmole squeaks"),  # variants: variant/Voice looks for these
    "eggshell_knucklebone.yelp": ("eggshell_knucklebone.hurt", "Eggshell Knucklebone starts back"),
}


# ----------------------------------------------------------------

def render(job):
    name, take = job
    db, _, _, fn = SOUNDS[name]
    R = np.random.default_rng(zlib.crc32(f"{name}/{take}".encode()))
    x = fn(R, take)
    if name.endswith((".hurt", ".hurt_shut", ".attack", ".bash", ".glare_hit")):
        x = prompt(x)
    up = HEADROOM if name in LONG else 0
    x = loop(x, db + up) if name in LONG else finish(x, db)
    write(path(name, take), *(halved(x) if up else (x,)))
    return name, take, len(x) / SR, float(np.median(heard(x))) - up if up else loudness(x), float(np.abs(x).max())


def path(name, take):
    mob, event = name.split(".")
    return ASSETS / "sounds/entity" / mob / f"{event}{take + 1}.ogg"


def main():
    dry = "--dry" in sys.argv
    only = [a for a in sys.argv[1:] if a != "--dry"]
    jobs = [(n, t) for n, s in SOUNDS.items() for t in range(s[1]) if not only or any(n.startswith(o) for o in only)]
    with ProcessPoolExecutor() as pool:
        done = list(pool.map(render, jobs, chunksize=4))
    for name in dict.fromkeys(n for n, _ in jobs):
        d = [r for r in done if r[0] == name]
        print(f"{name:34s} {len(d)} takes  {min(r[2] for r in d):.2f}-{max(r[2] for r in d):.2f} s  {np.mean([r[3] for r in d]):.1f} dB (asked {SOUNDS[name][0]})  peak {max(r[4] for r in d):.2f}")

    book, words = ASSETS / "sounds.json", ASSETS / "lang/en_us.json"
    sounds, lang, far, beds = json.loads(book.read_text()), json.loads(words.read_text()), reach(), far_beds()
    for key in [k for k in sounds if k.startswith("entity.") and k.split(".")[2] in (*KINDS, "bed") and k[7:] not in SOUNDS]:
        del sounds[key]  # a small or long sound no recipe makes any more
    for name, (_, takes, sub, _) in SOUNDS.items():
        key = f"entity.{name}"
        if name in LONG:  # turned back down here; not streamed, as the game has few channels for that and music and biomes need them
            sounds[key] = {"sounds": [{"name": f"endoverhaul:entity/{name.replace('.', '/')}{t + 1}", "volume": round(10 ** (-HEADROOM / 20), 3), "attenuation_distance": beds[name.split(".")[0]]} for t in range(takes)]}
            continue
        if sub is None:  # a small sound carries only as far as its creature's row says, and shows no subtitle
            sounds[key] = {"sounds": [{"name": f"endoverhaul:entity/{name.replace('.', '/')}{t + 1}", "attenuation_distance": far[name.split(".")[0]]} for t in range(takes)]}
            continue
        foot = sub == STEP
        sounds[key] = {"subtitle": "subtitles.block.generic.footsteps" if foot else f"subtitles.endoverhaul.{key}",
                       "sounds": [f"endoverhaul:entity/{name.replace('.', '/')}{t + 1}" for t in range(takes)]}
        if not foot:
            lang[f"subtitles.endoverhaul.{key}"] = sub
    for name, (of, sub) in SAME.items():
        sounds[f"entity.{name}"] = {"subtitle": f"subtitles.endoverhaul.entity.{name}", "sounds": sounds[f"entity.{of}"]["sounds"]}
        lang[f"subtitles.endoverhaul.entity.{name}"] = sub
    if dry:  # the files alone: no JSON, no clean-up
        return
    book.write_text(json.dumps(sounds, indent=2, ensure_ascii=False) + "\n")
    words.write_text(json.dumps(lang, indent=2, ensure_ascii=False) + "\n")
    # A take that no recipe makes any more is litter.
    keep = {path(n, t) for n, s in SOUNDS.items() for t in range(s[1])}
    for f in (ASSETS / "sounds/entity").rglob("*.ogg"):
        if f not in keep:
            f.unlink()


if __name__ == "__main__":
    main()
