#!/usr/bin/env python3
"""Every creature's own sounds (docs/16-sound.md), never vanilla audio. Two ways to make one:
rec() from scripts/sound_samples.py layers and re-pitches real public-domain recordings (scripts/sound-sources), and
scripts/sound_synth.py makes sound from maths. Use recordings for anything with a throat, a body or glass in it: the
synthesized ones sounded fake there and Rowen had 28 remade (2026-12-22). Maths is for ticks, rumbles and wind.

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
from sound_samples import rec, shape  # noqa: E402

ASSETS = Path(__file__).resolve().parent.parent / "src/main/resources/assets/endoverhaul"
STEP = "footsteps"
SOUNDS = {}


def sound(name, db, takes, subtitle):
    def add(fn):
        SOUNDS[name] = (db, takes, subtitle, fn)
        return fn

    return add


# ---------------------------------------------------------------- Crawlers

def legs(R, count, gap, f, d=0.02, body=CHITIN, hiss=0.6, slow=1.0):
    """Feet or mandibles one after the other, never quite even."""
    parts, t = [], 0.0
    for _ in range(count):
        parts.append((tick(R, f * R.uniform(0.82, 1.2), d * R.uniform(0.7, 1.3), body, hiss), t, R.uniform(0.5, 1)))
        t += gap * R.uniform(0.6, 1.4)
        gap *= slow
    return mix(*parts)


def squeal(R, dur, hi, lo, forms, rough=0.5, breath=0.45):
    """An insect's cry: a rough falling whistle, more air than voice."""
    return voice(R, dur, [(0, hi * 0.8), (0.12, hi), (1, lo)], forms, breath=breath, rough=rough, tilt=0.7, jitter=0.05, sub=0.35, growl=0.5,
                 growl_rate=R.uniform(55, 80), drive=1.5, top=12000) * curve([(0, 0), (0.05, 1), (0.6, 0.6), (1, 0)], n_of(dur))


@sound("seam_crawler.ambient", -21, 5, "Seam Crawler clicks")
def _(R, v):
    clicks = legs(R, R.integers(2, 5), 0.085, 2100, 0.03, STONE)
    r = rasp(R, R.uniform(0.35, 0.55), [(0, 34), (0.5, 62), (1, 28)], [(0, 1700), (0.5, 2500), (1, 1500)], STONE, 0.011)
    hiss = whoosh(R, 0.5, [(0, 2600), (1, 3900)], 0.9)
    return mix((unit(clicks), 0, 1.0), (unit(r), 0.16, 0.8), (unit(hiss), 0.14, 0.28))


@sound("seam_crawler.hurt", -18, 4, "Seam Crawler hurts")
def _(R, v):
    s = squeal(R, R.uniform(0.28, 0.38), 1050, 520, [(1900, 700, 1), (3600, 1100, 0.8), (6200, 1800, 0.3)])
    return mix((unit(s), 0.01, 1), (unit(tick(R, 900, 0.06, STONE, 1)), 0, 0.9), (unit(grit(R, 0.25, 7, 1500, 4000)), 0.05, 0.4))


@sound("seam_crawler.death", -18, 2, "Seam Crawler dies")
def _(R, v):
    s = squeal(R, 0.85, 980, 230, [(1700, 700, 1), (3300, 1100, 0.7)], 0.6, 0.55)
    curl = legs(R, 11, 0.045, 1900, 0.025, STONE, slow=1.14)
    return mix((unit(s), 0, 1), (unit(curl), 0.45, 0.8), (unit(rasp(R, 0.7, [(0, 70), (1, 14)], [(0, 2200), (1, 1100)], STONE)), 0.3, 0.6))


@sound("seam_crawler.step", -24, 5, STEP)
def _(R, v):
    return legs(R, 3, 0.03, 2300, 0.016, STONE, 0.9)


@sound("seam_crawler.drop", -18, 3, "Seam Crawler drops")
def _(R, v):
    r = rasp(R, 0.42, [(0, 25), (1, 130)], [(0, 1500), (1, 3600)], STONE, 0.009, [(0, 0.1), (0.85, 1), (1, 0)])
    w = whoosh(R, 0.5, [(0, 900), (0.8, 3800), (1, 3000)], 0.7, [(0, 0), (0.8, 1), (1, 0)])
    return mix((unit(r), 0, 0.8), (unit(w), 0, 0.6), (unit(legs(R, 3, 0.02, 1500, 0.04, STONE)), 0.45, 1.1))


@sound("chorus_crawler.ambient", -22, 5, "Chorus Crawler chitters")
def _(R, v):
    out, t = [], 0.0
    for _ in range(R.integers(2, 4)):  # soft hollow trills, each climbing a little
        d, f = R.uniform(0.1, 0.17), R.uniform(850, 1150)
        out.append((unit(rasp(R, d, [(0, 45), (1, 68)], [(0, f), (1, f * 1.3)], WOOD, 0.018, [(0, 0.4), (0.5, 1), (1, 0.1)], 0.05)), t, R.uniform(0.6, 1)))
        t += d + R.uniform(0.04, 0.1)
    return mix(*out)


@sound("chorus_crawler.hurt", -16, 4, "Chorus Crawler hurts")
def _(R, v):
    s = squeal(R, 0.24, 1700, 950, [(1900, 500, 1), (3500, 900, 0.5)], 0.3, 0.3)
    return mix((unit(s), 0, 1), (unit(tick(R, 700, 0.07, WOOD, 0.4)), 0, 0.9))


@sound("chorus_crawler.death", -15, 2, "Chorus Crawler dies")
def _(R, v):
    s = squeal(R, 0.55, 1600, 480, [(1700, 500, 1), (3100, 900, 0.4)], 0.35, 0.4)
    return mix((unit(s), 0, 1), (unit(legs(R, 8, 0.045, 760, 0.05, WOOD, 0.3, 1.15)), 0.25, 0.9))


@sound("chorus_crawler.step", -29, 5, STEP)
def _(R, v):
    return legs(R, 3, 0.028, 1300, 0.022, WOOD, 0.5)


@sound("chorus_crawler.hop", -17, 3, "Chorus Crawler phases")
def _(R, v):
    swell = whoosh(R, 0.18, [(0, 700), (1, 2600)], 0.6, [(0, 0), (0.95, 1), (1, 0)])
    chirp = tone(0.2, [(0, 1900), (0.3, 1000), (1, 520)], [(0, 0), (0.05, 1), (1, 0)], ((1, 1), (2.05, 0.4)), beat=9)
    return space(R, mix((unit(swell), 0, 0.7), (unit(chirp), 0.15, 0.8), (unit(tick(R, 900, 0.05, WOOD, 0.3)), 0.16, 0.7)), 0.35, 0.25)


@sound("chorus_crawler.gather", -24, 3, "Chorus Crawler gathers chorus")
def _(R, v):
    return mix((unit(rasp(R, 0.32, [(0, 26), (1, 40)], [(0, 900), (1, 1250)], WOOD, 0.02)), 0, 0.8), (unit(tick(R, 520, 0.09, WOOD, 0.3)), 0.3, 1))


@sound("chorus_crawler.weave", -23, 2, "Chorus Crawler finishes weaving")
def _(R, v):
    pull = rec("card_rip", [0.3, 1.9][v], 0.8, 1.1)
    strain = rec("creak_b", [0.2, 1.0][v], 0.8, [(0, 0.7), (1, 1.1)])
    return mix((pull, 0, 0.8), (strain, 0.1, 0.7), (rec("ant", 1 + v, 0.8, 0.9), 0, 0.3), (rec("celery", 0.05, 0.3, 0.7), 0.78, 1.3))


@sound("chorus_crawler.nibble", -27, 4, "Chorus Crawler nibbles")
def _(R, v):
    return legs(R, R.integers(3, 5), 0.075, 980, 0.025, WOOD, 1.2)


@sound("chime_crawler.ambient", -25, 5, "Chime Crawler shivers")
def _(R, v):
    f = R.uniform(1500, 1900)
    shiver = rasp(R, 0.4, [(0, 24), (0.6, 46), (1, 20)], [(0, f), (0.6, f * 1.25), (1, f)], GLASS, 0.035, loose=0.2)
    ring = modal(R, 0.7, f * 0.5 * GLASS, [0.7, 0.5, 0.3, 0.2, 0.1], [0.8, 0.5, 0.3, 0.2, 0.1], 0.02)
    return mix((unit(shiver), 0, 0.9), (unit(ring), 0.1, 0.4))


@sound("chime_crawler.hurt", -19, 4, "Chime Crawler hurts")
def _(R, v):
    s = squeal(R, 0.26, 1500, 850, [(2400, 700, 1), (4600, 1200, 0.7)], 0.35, 0.35)
    return mix((unit(modal(R, 0.45, R.uniform(1100, 1500) * GLASS, [0.4, 0.3, 0.2, 0.1, 0.06], [1, .8, .6, .4, .3], 0.0005)), 0, 0.9), (unit(s), 0.01, 0.75))


@sound("chime_crawler.death", -18, 2, "Chime Crawler dies")
def _(R, v):
    fall = grit(R, 0.9, 26, 1100, 4200, (0.05, 0.2), GLASS, (1.1, 2.2), 0.35)
    s = squeal(R, 0.5, 1400, 420, [(2100, 700, 1), (4100, 1200, 0.5)], 0.4, 0.45)
    return mix((unit(s), 0, 0.9), (unit(fall), 0.12, 0.9))


@sound("chime_crawler.step", -28, 5, STEP)
def _(R, v):
    return legs(R, 3, 0.032, 2700, 0.05, GLASS, 0.3)


@sound("chime_crawler.chime", -17, 2, "Chime Crawler rings for its pack")
def _(R, v):
    p = [1, 0.89][v]
    run = rec("chime_run", [3.0, 4.2][v], 1.5, 0.85 * p, fade=(0.01, 0.8))
    calls = mix(*[(rec(n, 0, 1.4, k * p, fade=(0.002, 1.1)), t, 0.5) for n, k, t in [("glass_a", 1.0, 0), ("glass_b", 1.26, 0.18)]])
    return space(R, mix((run, 0, 1), (calls, 0, 0.7), (rec("tiny_chimes_a", 0.2, 1.0, 1.0 * p, fade=(0.05, 0.6)), 0.3, 0.4)), 0.7, 0.18, 7000)


@sound("chainbound_crawler.ambient", -21, 4, "Chainbound Crawler rattles")
def _(R, v):
    g = voice(R, 0.55, [(0, 92), (0.5, 110), (1, 80)], [(420, 220, 1), (1100, 400, 0.6), (2600, 900, 0.3)], 0.5, 0.5, 0.8, 0.04, 0.3, 0.7, 31, drive=2)
    g *= curve([(0, 0), (0.3, 1), (1, 0)], len(g))
    return mix((unit(g), 0.05, 0.8), (unit(chain(R, 0.5, 1700, 5, 0.16)), 0, 0.7), (unit(legs(R, 2, 0.1, 1500, 0.04, STONE)), 0.02, 0.6))


@sound("chainbound_crawler.hurt", -18, 4, "Chainbound Crawler hurts")
def _(R, v):
    s = squeal(R, 0.34, 640, 300, [(1200, 500, 1), (2700, 900, 0.8), (5200, 1500, 0.3)], 0.6)
    return mix((unit(s), 0.01, 1), (unit(modal(R, 0.4, 520 * BAR, [0.3, 0.2, 0.1, 0.05], [1, 0.8, 0.6, 0.3], 0.0005)), 0, 0.7), (unit(chain(R, 0.35, 2000, 4, 0.08)), 0.04, 0.4))


@sound("chainbound_crawler.death", -18, 2, "Chainbound Crawler dies")
def _(R, v):
    s = squeal(R, 0.8, 600, 130, [(1000, 450, 1), (2300, 800, 0.7)], 0.7, 0.5)
    return mix((unit(s), 0, 1), (unit(chain(R, 1.0, 1500, 16, 0.4)), 0.4, 0.9), (unit(thump(R, 90, 0.2)), 0.7, 0.6))


@sound("chainbound_crawler.step", -25, 5, STEP)
def _(R, v):
    return mix((unit(legs(R, 2, 0.05, 1500, 0.025, STONE, 0.8)), 0, 0.9), (unit(chain(R, 0.2, 2300, 2, 0.05)), 0.02, 0.5))


@sound("chainbound_crawler.lash", -17, 3, "Chainbound Crawler lashes its chain")
def _(R, v):
    w = whoosh(R, 0.3, [(0, 500), (0.8, 2600), (1, 1500)], 0.8, [(0, 0), (0.8, 1), (1, 0)])
    crack = ad(highpass(noise(R, 0.12), 1500), 0.0005, 0.06)
    return mix((unit(w), 0, 0.8), (unit(chain(R, 0.3, 1900, 7, 0.12)), 0.02, 0.5), (unit(crack), 0.26, 1), (unit(chain(R, 0.5, 1500, 9, 0.1)), 0.27, 1))


@sound("seam_crawler.windup", -20, 3, "Seam Crawler tenses")
def _(R, v):  # 0.6 s: it crouches, the slits flare
    r = rasp(R, 0.58, [(0, 16), (1, 95)], [(0, 1300), (1, 2300)], STONE, 0.012, [(0, 0.25), (0.9, 1), (1, 0.3)])
    return mix((unit(r), 0, 0.9), (unit(whoosh(R, 0.6, [(0, 1700), (1, 3600)], 0.8, [(0, 0), (0.9, 1), (1, 0)])), 0, 0.45))


@sound("seam_crawler.pounce", -18, 3, "Seam Crawler pounces")
def _(R, v):
    s = squeal(R, 0.26, 900, 640, [(1900, 700, 1), (3600, 1100, 0.8)], 0.5, 0.6)
    return mix((unit(legs(R, 4, 0.012, 1500, 0.03, STONE)), 0, 1), (unit(whoosh(R, 0.42, [(0, 700), (0.4, 2600), (1, 1200)], 0.9)), 0.02, 0.7), (unit(s), 0.03, 0.5))


@sound("chorus_crawler.swell", -21, 2, "Chorus Crawler swells")
def _(R, v):  # 1 s: startled, it fills and glows
    fill = tone(1.0, [(0, 170), (1, 430)], [(0, 0.1), (0.95, 1), (1, 0)], ((1, 1), (2, 0.4), (3, 0.15)), vib=0.05, vib_rate=14)
    return mix((unit(fill), 0, 0.8), (unit(rasp(R, 1.0, [(0, 14), (1, 58)], [(0, 700), (1, 1400)], WOOD, 0.02, [(0, 0.3), (1, 1)])), 0, 0.6))


@sound("chorus_crawler.puff", -16, 3, "Chorus Crawler bursts its spores")
def _(R, v):
    p = [1, 0.92, 1.07][v]
    pop = rec("cork", 0.53, 0.35, 0.58 * p)
    cloud = rec("spray_b", [0.3, 0.25, 0.35][v], 0.6, 0.65 * p, fade=(0.005, 0.7))
    lungs = rec("swoosh", 0.55, 0.8, 0.7 * p, fade=(0.02, 0.8))  # the weight of the cloud
    return space(R, mix((pop, 0, 0.8), (cloud, 0.02, 1.2), (lungs, 0.02, 0.4), (rec("card_rip", 0.6 + 0.4 * v, 0.15, 0.8 * p), 0, 0.3)), 0.5, 0.2, 3500)


@sound("chime_crawler.hum", -18, 2, "Chime Crawler hums higher")
def _(R, v):  # 1.5 s, rising to the burst
    x = tone(1.5, [(0, 392), (1, 1175)], [(0, 0.05), (0.95, 1), (1, 0)], ((1, 1), (2.32, 0.35), (4.25, 0.15)), beat=5)
    return mix((unit(x), 0, 1), (unit(rasp(R, 1.5, [(0, 12), (1, 80)], [(0, 1400), (1, 3000)], GLASS, 0.02, [(0, 0.1), (1, 1)])), 0, 0.35))


@sound("chime_crawler.burst", -14, 2, "Chime Crawler rings out")
def _(R, v):
    p = [1, 0.93][v]
    ring = mix(*[(rec(n, 0, 2.0, k * p, fade=(0.002, 1.2)), 0.012 * i, g) for i, (n, k, g) in enumerate([("glass_a", 1.0, 1), ("glass_b", 1.5, 0.7), ("glass_c", 0.75, 0.8)])])
    return space(R, mix((ring, 0, 1), (rec("wine_glass", 0.12, 0.9, 1.15 * p), 0, 0.7), (rec("tiny_chimes_a", 0.2, 1.6, 1.0 * p, fade=(0.01, 1)), 0.05, 0.4), (unit(thump(R, 85, 0.2)), 0, 0.3)), 0.9, 0.2, 7000)


@sound("chainbound_crawler.windup", -19, 3, "Chainbound Crawler swings its chain")
def _(R, v):  # 0.4 s overhead
    turn = lambda f, g: (unit(whoosh(R, 0.2, [(0, 400), (0.5, f), (1, 500)], 0.8)), g)
    return mix((turn(1200, 0)[0], 0, 0.7), (turn(1700, 0)[0], 0.19, 1), (unit(chain(R, 0.4, 1900, 8, 0.2)), 0, 0.6))


@sound("chainbound_crawler.clank", -17, 4, "Chainbound Crawler's plates turn a blow")
def _(R, v):
    return mix((iron(R, R.uniform(620, 780), 0.4, 1.2, 0.3), 0, 1), (unit(chain(R, 0.25, 2200, 2, 0.05)), 0.03, 0.4), (unit(tick(R, 1500, 0.02, BAR, 1)), 0, 0.6))


@sound("chime_crawler.break", -17, 3, "Chime Crawler's note breaks")
def _(R, v):  # the ringing cut short: a crack, shards, and the tone falling away
    sag = tone(0.45, [(0, 900), (1, 310)], [(0, 1), (0.3, 0.6), (1, 0)], ((1, 1), (2.32, 0.35)), beat=11)
    return mix((unit(ad(highpass(noise(R, 0.08), 1800), 0.0005, 0.05)), 0, 0.8), (unit(grit(R, 0.5, 14, 1900, 5200, (0.02, 0.08), GLASS, (1, 2.5))), 0.01, 0.9), (unit(sag), 0, 0.6))


@sound("chainbound_crawler.stir", -20, 3, "Bound Cocoon stirs")
def _(R, v):  # its chain takes the weight, something scrapes inside
    r = rasp(R, 0.9, [(0, 9), (1, 34)], [(0, 500), (1, 1000)], STONE, 0.03, [(0, 0.2), (0.8, 1), (1, 0)])
    return mix((unit(chain(R, 0.9, 1300, 8, 0.35)), 0, 0.8), (unit(r), 0.05, 0.8), (unit(thump(R, 95, 0.15)), 0.35, 0.5), (unit(thump(R, 85, 0.15)), 0.75, 0.6))


@sound("chainbound_crawler.hatch", -17, 3, "Bound Cocoon opens")
def _(R, v):
    crack = grit(R, 0.45, 20, 700, 3200, (0.008, 0.04), STONE, (1, 2))
    return mix((unit(thump(R, 80, 0.2)), 0, 0.7), (unit(crack), 0.01, 1), (unit(chain(R, 0.7, 1600, 13, 0.25)), 0.15, 0.7), (unit(legs(R, 5, 0.035, 1500, 0.02, STONE)), 0.4, 0.6))


# ---------------------------------------------------------------- The First and what became of them

def speech(R, word, f0, dur, scale=0.72, breath=0.22, rough=0.12, **kw):
    """Forward First speech: slow syllables from a throat longer than ours, each hit hard and let fall."""
    n = n_of(dur)
    syl = len(word)
    amp, pitch = np.zeros(n), []
    at = 0.0
    lens = R.uniform(0.7, 1.3, syl)
    lens /= lens.sum()
    for i, s in enumerate(lens):
        a, b = int(at * n), int(min(n, (at + s) * n))
        k = np.linspace(0, 1, b - a)
        amp[a:b] = np.minimum(1, k / 0.12) * (1 - k) ** 0.6 * R.uniform(0.7, 1)
        lift = R.uniform(0.94, 1.18) * (1.08 if i == 0 else 1)
        pitch += [(at, f0 * lift * 1.06), (at + s * 0.95, f0 * lift * 0.86)]
        at += s
    amp = np.convolve(np.pad(amp, 400, mode="edge"), np.ones(801) / 801, "valid")
    x = voice(R, dur, pitch, vowels(word, scale), breath, rough, 1.0, 0.012, **kw)
    return unit(x * amp)


FIRST_WORDS = ["om", "uoa", "aum", "orua", "mou", "eom"]


def two(R, word, f0, dur, ratio=0.667, second=0.5, **kw):
    """Two voices from one body, the second a fifth under."""
    seed = int(R.integers(1 << 31))
    return mix((speech(np.random.default_rng(seed), word, f0, dur, **kw), 0, 1), (speech(np.random.default_rng(seed), word, f0 * ratio, dur, **kw), 0.012, second))


@sound("the_first.ambient", -20, 6, "The First speaks")
def _(R, v):
    w = FIRST_WORDS[v % 6]
    return space(R, two(R, w, R.uniform(84, 104), 0.32 * len(w) + 0.25), 0.8, 0.3, 1800)


@sound("the_first.hurt", -17, 4, "The First hurts")
def _(R, v):
    return space(R, mix((two(R, "ae", 135, 0.4, breath=0.35, rough=0.3), 0, 1), (unit(thump(R, 95, 0.12)), 0, 0.4)), 0.5, 0.25, 2000)


@sound("the_first.death", -16, 2, "The First dies")
def _(R, v):
    x = two(R, "aoum", 108, 1.7, breath=0.4, rough=0.25)
    return space(R, x * curve([(0, 1), (0.5, 0.8), (1, 0.15)], len(x)), 1.4, 0.4, 1600)


@sound("the_first.arrive", -18, 3, "The First arrives")
def _(R, v):
    limbs = mix(*[(unit(whoosh(R, 0.28, [(0, 260), (0.6, 900), (1, 500)], 0.9)), 0.13 * i, 0.45 + 0.12 * i) for i in range(4)])  # limbs before the body
    return space(R, mix((limbs, 0), (unit(tone(0.6, [(0, 52), (1, 74)], [(0, 0), (0.15, 1), (1, 0)], ((1, 1), (2, 0.5), (3, 0.3)))), 0.5, 0.9)), 0.8, 0.35, 1500)


@sound("the_first.answer", -17, 1, "A Wellkeeper answers the shriek")
def _(R, v):
    x = mix((two(R, "ouaou", 72, 2.4, second=0.9, breath=0.3), 0, 1), (two(R, "ouaou", 108, 2.4, breath=0.4), 0.1, 0.5))
    return space(R, x, 1.8, 0.45, 1400)


@sound("the_first.step", -33, 5, STEP)
def _(R, v):
    return mix((unit(thump(R, 85, 0.1, click=0.8)), 0, 0.8), (unit(ad(band(noise(R, 0.12), 300, 1800), 0.01, 0.1)), 0.01, 0.4))


@sound("the_first.fade", -22, 2, "The First fades")
def _(R, v):
    x = two(R, "mum", 78, 1.9, breath=0.65)
    return space(R, mix((x * np.linspace(1, 0.1, len(x)), 0, 1), (unit(whoosh(R, 1.9, [(0, 500), (1, 1700)], 0.8)), 0.1, 0.4)), 1.2, 0.4, 1500)


@sound("the_first.gone", -23, 2, "The First is gone")
def _(R, v):
    pull = whoosh(R, 0.55, [(0, 300), (1, 1300)], 0.8, [(0, 0), (0.95, 1), (1, 0)])
    return space(R, mix((unit(pull), 0, 0.7), (unit(thump(R, 60, 0.4)), 0.52, 0.8)), 1.0, 0.4, 1400)


def husk(R, dur, word, scale=0.75):
    """Breath through an empty body: the vowels are there, the voice is not."""
    n = n_of(dur)
    x = formants(R.standard_normal(n), vowels(word, scale, 1.2, (1, 0.9, 0.5)))
    return unit(x * curve([(0, 0), (0.2, 1), (0.7, 0.6), (1, 0)], n) * (0.8 + 0.2 * wander(R, n, 12)))


@sound("hollow.ambient", -34, 4, "Hollow breathes")
def _(R, v):
    return space(R, husk(R, R.uniform(1.1, 1.6), ["ou", "uo", "um", "ao"][v % 4]), 0.9, 0.4, 1500)


@sound("hollow.hurt", -21, 4, "Hollow hurts")
def _(R, v):
    return space(R, mix((husk(R, 0.45, "ae"), 0, 1), (unit(modal(R, 0.3, R.uniform(210, 260) * WOOD, [0.2, 0.12, 0.08, 0.05], [1, 0.6, 0.4, 0.2])), 0, 0.8)), 0.5, 0.3, 1800)


@sound("hollow.death", -20, 2, "Hollow falls apart")
def _(R, v):
    return space(R, mix((husk(R, 1.5, "aou"), 0, 1), (unit(grit(R, 1.1, 22, 220, 900, (0.03, 0.09), WOOD, (1.3, 1.8), 0.3)), 0.3, 0.7)), 1.0, 0.35, 1700)


@sound("hollow.step", -36, 4, STEP)
def _(R, v):
    return mix((unit(ad(band(noise(R, 0.16), 400, 2200), 0.03, 0.14)), 0, 0.8), (unit(tick(R, 240, 0.05, WOOD, 0.2)), 0.02, 0.5))


@sound("hollow.fade", -24, 2, "Hollow fades")
def _(R, v):
    return space(R, husk(R, 1.7, "uom") * np.linspace(1, 0.1, n_of(1.7)), 1.4, 0.5, 1300)


def torn(R, word, f0, dur, **kw):
    """First speech played backwards with the throat ripped open."""
    kw = {"breath": 0.35, "rough": 0.55, "sub": 0.45, "growl": 0.45, "growl_rate": 44, "drive": 2.2, "scale": 0.85} | kw
    return speech(R, word, f0, dur, **kw)[::-1]


@sound("peeled.ambient", -20, 5, "Peeled mutters")
def _(R, v):
    name, at, d = [("murmur_a", 0.1, 1.2), ("murmur_b", 0.1, 1.1), ("slow_growl", 0.1, 1.15), ("murmur_a", 0.7, 1.1), ("murmur_b", 0.5, 1.1)][v]
    talk = rec(name, at, d, [(0, 0.74), (0.6, 0.66), (1, 0.8)] if name != "slow_growl" else [(0, 1.15), (1, 0.95)], back=True)
    under = rec("whispers", 0.9 + 0.75 * v, 1.2, 0.75, back=True)
    chest = rec("slow_voice", 0.2 + 0.35 * v, 1.4, 1.1, back=True)
    return space(R, mix((talk, 0, 1), (under, 0.05, 0.3), (chest, 0, 0.5), (rec("meat", 0.4 * v, 0.3, 0.8), 0.3, 0.15)), 0.5, 0.2, 2400)


@sound("peeled.scream", -13, 3, "Peeled screams")
def _(R, v):
    x = voice(R, 1.25, [(0, 280), (0.15, 520), (0.7, 470), (1, 250)], [(900, 350, 1), (1900, 500, 0.9), (3400, 900, 0.6)], 0.35, 0.6, 0.6, 0.05, 0.5, 0.4, 61, drive=3, top=12000)
    return space(R, unit(x * curve([(0, 0), (0.08, 1), (0.7, 0.8), (1, 0)], len(x))), 0.6, 0.25, 2800)


@sound("peeled.hurt", -16, 4, "Peeled hurts")
def _(R, v):
    p = R.uniform(0.96, 1.04)
    name, at, k = [("male_death", 0.02, 0.72), ("mouth_death", 0.3, 0.75), ("male_death", 0.85, 0.66), ("male_death", 1.2, 0.8)][v]
    cry = rec(name, at, 0.5, [(0, k * p), (0.25, 1.12 * k * p), (1, 0.82 * k * p)])
    drawn = rec(name, at, 0.2, 0.9 * k * p, back=True, fade=(0.1, 0.02))  # a gasp the wrong way round after the cry
    return space(R, mix((cry, 0, 1), (drawn, 0.42, 0.4), (rec("cloth_rip", 1.0 + 0.6 * v, 0.35, 0.8), 0, 0.4), (rec("squelch", 0.1, 0.4, 0.8), 0.02, 0.3)), 0.4, 0.18, 2800)


@sound("peeled.death", -14, 2, "Peeled dies")
def _(R, v):
    x = voice(R, 1.7, [(0, 380), (0.3, 300), (1, 70)], [([(0, 850), (1, 400)], 320, 1), ([(0, 1800), (1, 900)], 450, 0.7), (3100, 900, 0.3)], 0.4, 0.7, 0.8, 0.05, 0.5, 0.5, 38, drive=2.6)
    return space(R, unit(x * curve([(0, 0), (0.05, 1), (0.6, 0.6), (1, 0)], len(x))), 0.8, 0.25, 2000)


@sound("peeled.step", -32, 5, STEP)
def _(R, v):
    return mix((unit(thump(R, 90, 0.09, click=0.7)), 0, 0.6), (unit(bubbles(R, 0.12, 5, 350, 1300, (0.015, 0.04))), 0.01, 0.7))


@sound("peeled.stare", -17, 1, "Peeled stares back")
def _(R, v):
    d = 4.5
    x = voice(R, d, [(0, 95), (0.8, 210), (1, 230)], [([(0, 450), (1, 950)], 260, 1), ([(0, 1100), (1, 2100)], 420, 0.8), (3300, 900, 0.3)], 0.45, 0.5, 0.8, 0.03, 0.4, 0.6, 24, drive=2)
    return space(R, unit(x) * curve([(0, 0), (0.15, 0.3), (0.95, 1), (1, 0)], n_of(d)), 0.8, 0.3, 2200)


@sound("peeled.teleport", -17, 3, "Peeled teleports")
def _(R, v):
    rip = ad(formants(noise(R, 0.4), [([(0, 2400), (1, 300)], 900, 1)]), 0.004, 0.4)
    return space(R, mix((unit(rip), 0.06, 0.9), (torn(R, "uo", 90, 0.4), 0, 0.7)), 0.5, 0.3, 1800)


def pair(R, word, f0, dur, **kw):
    """The Aberrant: two torn throats a sour semitone and a bit apart."""
    return unit(mix((torn(R, word, f0, dur, **kw), 0, 1), (torn(R, word[::-1], f0 * 1.115, dur, **kw), 0.02, 0.85)))


@sound("aberrant.ambient", -20, 5, "Aberrant Enderman mutters")
def _(R, v):
    w = FIRST_WORDS[(v + 3) % 6]
    return space(R, pair(R, w, R.uniform(66, 80), 0.3 * len(w) + 0.25, scale=0.68, growl_rate=27), 0.8, 0.35, 1700)


@sound("aberrant.scream", -13, 3, "Aberrant Enderman screams")
def _(R, v):
    def one(f):
        x = voice(R, 1.5, [(0, f * 0.5), (0.2, f), (0.75, f * 0.9), (1, f * 0.4)], [(700, 320, 1), (1500, 450, 0.9), (2900, 800, 0.5)], 0.35, 0.6, 0.65, 0.05, 0.5, 0.5, 47, drive=3, top=11000)
        return unit(x * curve([(0, 0), (0.1, 1), (0.7, 0.85), (1, 0)], len(x)))

    return space(R, mix((one(300), 0, 1), (one(338), 0.03, 0.8)), 0.9, 0.3, 2300)


@sound("aberrant.hurt", -16, 4, "Aberrant Enderman hurts")
def _(R, v):
    return space(R, pair(R, "ao", 125, 0.5, scale=0.72), 0.4, 0.25, 1900)


@sound("aberrant.death", -14, 2, "Aberrant Enderman dies")
def _(R, v):
    x = pair(R, "aoeu", 112, 2.1, scale=0.7)
    return space(R, x * curve([(0, 1), (1, 0.3)], len(x)), 1.4, 0.4, 1700)


@sound("aberrant.stare", -18, 1, "Aberrant Enderman stares back")
def _(R, v):
    d = 4.0
    x = pair(R, "umoum", 70, d, scale=0.66, growl_rate=19, rough=0.4)
    return space(R, x * curve([(0, 0), (0.15, 0.3), (0.95, 1), (1, 0)], len(x)), 0.9, 0.35, 1900)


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
    d = 2.4
    x = [voice(R, d, [(0, f * 0.6), (0.06, f), (0.6, f * 0.92), (1, f * 0.35)], [(1100, 500, 1), (2300, 700, 1), (4100, 1200, 0.6)], 0.4, 0.7, 0.5, 0.06, 0.5, 0.6, r, drive=3.5, top=13000)
         for f, r in ((430, 34), (487, 53))]
    amp = curve([(0, 0), (0.03, 1), (0.6, 0.75), (1, 0)], n_of(d))
    return space(R, mix((unit(x[0]) * amp, 0, 1), (unit(x[1]) * amp, 0.02, 0.8), (unit(rumble(R, d, 40, 180)), 0, 0.5)), 1.4, 0.35, 2600)


@sound("aberrant.blink", -16, 3, "Aberrant Enderman blinks")
def _(R, v):
    rip = [ad(formants(noise(R, 0.35), [([(0, a), (1, 220)], 700, 1)]), 0.004, 0.35) for a in (1900, 2600)]
    return space(R, mix((unit(rip[0]), 0, 0.9), (unit(rip[1]), 0.09, 0.9), (unit(thump(R, 58, 0.35)), 0.08, 0.8)), 0.7, 0.35, 1600)


@sound("aberrant.step", -31, 5, STEP)
def _(R, v):
    return mix((unit(thump(R, 85, 0.1, click=1.2)), 0, 0.8), (unit(thump(R, 95, 0.08, click=1.2)), 0.055, 0.5), (unit(ad(band(noise(R, 0.12), 400, 2400), 0.006, 0.1)), 0.01, 0.6))


# ---------------------------------------------------------------- Dragons and Wyrms

def throat(R, dur, f0, size=1.0, amp=((0, 0), (0.15, 1), (0.6, 0.8), (1, 0)), word="oa", breath=0.35, growl=0.55, rate=24, sub=0.5, drive=2.0, tilt=0.9, rough=0.35):
    """The dragons' voice: a cracked low throat, sized by `size` (1 = the island's dragon)."""
    k = size ** -0.5
    forms = [(c if np.isscalar(c) else c, b * 1.4, g) for c, b, g in vowels(word, 0.62 * k, 1.3, (1, 0.65, 0.35))]
    x = voice(R, dur, f0, forms, breath, rough, tilt, 0.03, sub, growl, rate, drive=drive, floor=0.02)
    return unit(x * curve(amp, len(x)))


def wingbeat(R, dur, f=160, size=1.0):
    """Skin taking air: a soft thud and the wash after it."""
    w = whoosh(R, dur, [(0, f * 1.2), (0.3, f * 3), (1, f)], 1.1, [(0, 0), (0.22, 1), (0.5, 0.35), (1, 0)])
    leather = ad(band(noise(R, 0.12), 300 / size, 2200 / size), 0.004, 0.09)
    return mix((unit(w), 0, 1), (unit(thump(R, 48 / size + 20, 0.2, click=0.2)), dur * 0.16, 0.55), (unit(leather), dur * 0.2, 0.25))


@sound("cluster_dragon.growl", -9, 5, "Dragon growls")
def _(R, v):
    d = R.uniform(1.9, 2.7)
    f = R.uniform(46, 58)
    x = throat(R, d, [(0, f * 0.9), (0.35, f * 1.35), (1, f * 0.8)], 1.0, word=["ora", "uao", "aou", "oro", "uoa"][v % 5], rate=R.uniform(17, 26))
    return space(R, mix((x, 0, 1), (unit(rumble(R, d, 28, 110)), 0, 0.6), (unit(whoosh(R, d, [(0, 500), (0.4, 1300), (1, 400)], 1)), 0, 0.16)), 1.3, 0.3, 1100)


@sound("cluster_dragon.roar", -6, 3, "Dragon roars")
def _(R, v):
    d = R.uniform(2.8, 3.3)
    f = R.uniform(74, 88)
    x = throat(R, d, [(0, f * 0.6), (0.14, f * 1.5), (0.55, f * 1.3), (1, f * 0.5)], 0.9, [(0, 0), (0.1, 1), (0.6, 0.85), (1, 0)], "oaao", 0.4, 0.5, 29, 0.6, 3.2, 0.65, 0.5)
    hi = throat(R, d, [(0, f * 2), (0.14, f * 4.2), (0.6, f * 3.4), (1, f * 1.5)], 0.35, [(0, 0), (0.12, 1), (0.5, 0.6), (0.9, 0)], "aea", 0.45, 0.6, 41, 0.4, 3, 0.7, 0.6)
    return space(R, mix((x, 0, 1), (hi, 0.03, 0.38), (unit(rumble(R, d, 26, 100)), 0, 0.7)), 2.2, 0.4, 1300)


@sound("cluster_dragon.hurt", -9, 4, "Dragon hurts")
def _(R, v):
    f = R.uniform(88, 105)
    x = throat(R, 0.95, [(0, f), (0.15, f * 1.5), (1, f * 0.7)], 0.85, [(0, 0), (0.06, 1), (0.5, 0.6), (1, 0)], "ao", rate=33, drive=3, tilt=0.75)
    return space(R, mix((x, 0, 1), (unit(thump(R, 55, 0.25)), 0, 0.5)), 0.7, 0.25, 1300)


@sound("cluster_dragon.death", -5, 1, "Dragon dies")
def _(R, v):
    d = 6.5
    a = throat(R, d, [(0, 60), (0.08, 135), (0.4, 105), (0.75, 58), (1, 30)], 0.95, [(0, 0), (0.05, 1), (0.45, 0.85), (0.8, 0.5), (1, 0)], "oaaou", 0.45, 0.55, 22, 0.6, 3.2, 0.7, 0.55)
    b = throat(R, 3.6, [(0, 190), (0.1, 390), (1, 120)], 0.35, [(0, 0), (0.08, 1), (0.5, 0.5), (1, 0)], "aeo", 0.5, 0.6, 37, 0.4, 3, 0.7, 0.6)
    chains = mix(*[(unit(chain(R, 0.8, 700 + 70 * i, 12, 0.25)), 1.2 + 0.75 * i, 0.32) for i in range(6)])  # the domain's chains going
    return space(R, mix((a, 0, 1), (b, 0.05, 0.4), (unit(rumble(R, d, 24, 90)), 0, 0.8), (chains, 0, 1)), 3.5, 0.5, 1100)


@sound("cluster_dragon.flap", -17, 5, "Dragon flaps")
def _(R, v):
    return wingbeat(R, R.uniform(0.75, 0.95), 130, 1)


@sound("cluster_dragon.shoot", -12, 3, "Dragon spits breath")
def _(R, v):
    x = throat(R, 0.6, [(0, 120), (1, 55)], 0.9, [(0, 0), (0.08, 1), (1, 0)], "ou", 0.6, 0.4, 30)
    return space(R, mix((x, 0, 0.8), (unit(whoosh(R, 0.8, [(0, 1500), (0.3, 700), (1, 250)], 1, [(0, 0), (0.1, 1), (1, 0)])), 0.02, 1)), 0.6, 0.25, 1500)


@sound("young_dragon.ambient", -23, 5, "Young Dragon chirrs")
def _(R, v):
    f = R.uniform(250, 310)
    n = R.integers(1, 4)
    return space(R, mix(*[(throat(R, 0.24, [(0, f * 0.9), (0.4, f * (1.25 + 0.12 * i)), (1, f)], 0.28, word="oa", growl=0.7, rate=36, sub=0.2, drive=1.3, breath=0.3), 0.23 * i, 0.8) for i in range(n)]), 0.4, 0.2, 2500)


@sound("young_dragon.flap", -26, 5, "Young Dragon flaps")
def _(R, v):
    return wingbeat(R, 0.42, 300, 0.45)


@sound("young_dragon.hurt", -17, 4, "Young Dragon yelps")
def _(R, v):
    p = R.uniform(0.95, 1.08)
    yelp = rec("pig_squeal_a", [0.0, 0.3, 0.12, 0.9][v], 0.45, [(0, 0.85 * p), (0.25, 1.08 * p), (1, 0.72 * p)])
    chest = rec("angry_growl", [0.0, 0.15, 0.3, 0.05][v], 0.7, 1.45 * p)
    return space(R, mix((yelp, 0, 1), (chest, 0, 0.55)), 0.35, 0.15, 3500)


@sound("young_dragon.death", -16, 2, "Young Dragon dies")
def _(R, v):
    p = [1, 0.92][v]
    cry = rec("beast_roar", 0.35, 1.2, [(0, 1.5 * p), (0.25, 1.75 * p), (1, 1.05 * p)])
    whine = rec("cat_howl", [0.6, 1.2][v], 1.3, [(0, 0.95 * p), (0.2, 1.05 * p), (1, 0.6 * p)])
    last = rec("raptor_growl", 2.0, 1.1, [(0, 1.3 * p), (1, 0.8 * p)])
    return space(R, mix((cry, 0, 1), (whine, 0.1, 0.7), (last, 0.85, 0.6)), 0.7, 0.2, 2800)


@sound("young_dragon.eat", -21, 3, "Young Dragon eats")
def _(R, v):
    chew = rec("horse_chew", [0.6, 1.4, 3.3][v], 0.95, 1.08)
    wet = rec("meat", [0.2, 2.2, 0.75][v], 0.7, 0.95)
    return mix((chew, 0, 1), (wet, 0.05, 0.6), (rec("raptor_growl", 1.2 + 0.4 * v, 0.6, 1.7), 0.35, 0.22))


@sound("wyrm.ambient", -24, 5, "Wyrm hisses")
def _(R, v):
    d = R.uniform(0.8, 1.2)
    h = whoosh(R, d, [(0, 2200), (0.4, 3400), (1, 2500)], 0.8, [(0, 0), (0.25, 1), (0.7, 0.5), (1, 0)]) * (0.65 + 0.35 * np.sin(TAU * 21 * np.arange(n_of(d)) / SR))
    f = R.uniform(150, 185)
    return space(R, mix((unit(h), 0, 0.8), (throat(R, d * 0.8, [(0, f), (0.5, f * 1.3), (1, f * 0.9)], 0.45, word="mo", growl=0.8, rate=21, breath=0.4, drive=1.2), 0.08, 0.7)), 0.4, 0.15)


@sound("wyrm.hurt", -18, 4, "Wyrm hurts")
def _(R, v):
    return mix((throat(R, 0.45, [(0, 230), (0.2, 360), (1, 190)], 0.38, [(0, 0), (0.06, 1), (1, 0)], "eo", 0.4, 0.4, 41, 0.4, 2.2), 0, 1), (unit(whoosh(R, 0.4, [(0, 4200), (1, 2200)], 0.8, [(0, 0), (0.1, 1), (1, 0)])), 0, 0.4))


@sound("wyrm.death", -17, 2, "Wyrm dies")
def _(R, v):
    x = throat(R, 1.5, [(0, 330), (0.2, 280), (1, 75)], 0.42, [(0, 0), (0.05, 1), (0.6, 0.6), (1, 0)], "eou", 0.45, 0.55, 27, 0.5, 2)
    return space(R, mix((x, 0, 1), (unit(whoosh(R, 1.7, [(0, 3600), (1, 1200)], 0.9)), 0.1, 0.45)), 0.9, 0.3, 1900)


@sound("wyrm.shed", -26, 3, "Wyrm sheds its skin")
def _(R, v):
    d = 1.3
    peel = grit(R, d, 60, 900, 4200, (0.004, 0.014), CHITIN, (1.4, 1.4))  # dry skin parting, crackle by crackle
    return mix((unit(peel), 0, 0.8), (unit(whoosh(R, d, [(0, 1300), (1, 2600)], 1)), 0, 0.6))


@sound("wyrm.spit", -18, 3, "Wyrm spits")
def _(R, v):
    return mix((throat(R, 0.16, [(0, 200), (1, 330)], 0.4, word="ue", growl=0.8, rate=50), 0, 0.6), (unit(ad(formants(noise(R, 0.4), [([(0, 3200), (1, 900)], 1100, 1)]), 0.003, 0.35)), 0.13, 1), (unit(bubbles(R, 0.2, 5, 400, 1200)), 0.12, 0.4))


@sound("wyrm_shadow.ambient", -26, 4, "Wyrm-shadow moans")
def _(R, v):
    x = husk(R, R.uniform(1.6, 2.1), ["uou", "oao", "uao", "ouo"][v % 4], 0.6)
    f = R.uniform(62, 74)
    y = throat(R, len(x) / SR, [(0, f), (0.5, f * 1.4), (1, f * 0.9)], 1.2, word="uou", breath=0.7, growl=0.2, drive=0.8)
    return space(R, mix((x[::-1], 0, 1), (y, 0, 0.45)), 1.6, 0.6, 1300)


@sound("wyrm_shadow.hurt", -20, 4, "Wyrm-shadow hurts")
def _(R, v):
    return space(R, mix((husk(R, 0.6, "ae", 0.65), 0, 1), (throat(R, 0.55, [(0, 190), (1, 90)], 0.7, word="ao", breath=0.7, growl=0.4), 0, 0.6)), 0.9, 0.5, 1600)


@sound("wyrm_shadow.death", -18, 2, "Wyrm-shadow dies")
def _(R, v):
    x = husk(R, 2.2, "aou", 0.6) * np.linspace(1, 0.2, n_of(2.2))
    return space(R, mix((x, 0, 1), (throat(R, 2.0, [(0, 170), (1, 38)], 0.9, word="aou", breath=0.65, growl=0.3), 0, 0.6)), 2.0, 0.6, 1300)


@sound("wyrm_shadow.flap", -33, 4, "Wyrm-shadow flaps")
def _(R, v):
    return lowpass(wingbeat(R, 0.9, 110, 0.9), 700)


@sound("wyrm_shadow.swoop", -29, 3, "Wyrm-shadow swoops")
def _(R, v):
    return space(R, unit(whoosh(R, 1.0, [(0, 260), (0.6, 1300), (1, 400)], 0.8, [(0, 0), (0.6, 1), (1, 0)])), 0.9, 0.5, 1500)


@sound("wyrm_shadow.bite", -20, 3, "Wyrm-shadow bites")
def _(R, v):
    return mix((unit(ad(band(noise(R, 0.12), 400, 2800), 0.002, 0.1)), 0, 0.8), (unit(tick(R, 330, 0.08, WOOD, 0.6)), 0.01, 1), (husk(R, 0.35, "ea", 0.65), 0.02, 0.5))


@sound("elder_wyrm.ambient", -17, 5, "Elder Wyrm rumbles")
def _(R, v):
    d = R.uniform(2.0, 2.8)
    f = R.uniform(58, 68)
    x = throat(R, d, [(0, f), (0.4, f * 1.25), (1, f * 0.85)], 0.8, word=["mom", "uom", "mou", "omu", "mum"][v % 5], breath=0.25, growl=0.85, rate=R.uniform(13, 18), sub=0.3, drive=1.2, tilt=1.1)
    return space(R, mix((x, 0, 1), (unit(whoosh(R, d, [(0, 1700), (0.5, 2300), (1, 1500)], 0.9)), 0, 0.12)), 0.9, 0.25, 1300)


@sound("elder_wyrm.hurt", -13, 4, "Elder Wyrm hurts")
def _(R, v):
    return space(R, throat(R, 0.8, [(0, 110), (0.18, 175), (1, 85)], 0.65, [(0, 0), (0.06, 1), (1, 0)], "ao", 0.4, 0.45, 31, 0.5, 2.6, 0.75), 0.6, 0.25, 1500)


@sound("elder_wyrm.death", -12, 2, "Elder Wyrm dies")
def _(R, v):
    x = throat(R, 3.2, [(0, 120), (0.1, 165), (0.5, 100), (1, 34)], 0.8, [(0, 0), (0.05, 1), (0.6, 0.6), (1, 0)], "aoum", 0.45, 0.6, 19, 0.5, 2.4)
    return space(R, mix((x, 0, 1), (unit(rumble(R, 3, 30, 100)), 0, 0.4)), 2.0, 0.4, 1200)


@sound("elder_wyrm.eat", -22, 3, "Elder Wyrm eats")
def _(R, v):
    crunch = mix(*[(unit(grit(R, 0.13, 12, 700, 2600, (0.01, 0.04), GLASS)), 0.24 * i, 0.8) for i in range(3)])
    return mix((crunch, 0, 0.8), (unit(thump(R, 85, 0.14)), 0.72, 0.5), (throat(R, 0.5, 66, 0.8, word="mo", growl=0.85, rate=16, drive=1), 0.7, 0.5))


@sound("elder_wyrm.refuse", -20, 3, "Elder Wyrm snorts")
def _(R, v):
    puff = lambda: unit(ad(formants(noise(R, 0.3), [(480, 420, 1), (1500, 900, 0.5)]), 0.012, 0.28))
    return mix((puff(), 0, 1), (puff(), 0.24, 0.7), (throat(R, 0.35, 80, 0.8, word="m", growl=0.7), 0, 0.4))


@sound("elder_wyrm.tame", -18, 1, "Elder Wyrm trusts you")
def _(R, v):
    a = throat(R, 1.9, [(0, 62), (0.5, 98), (1, 92)], 0.8, [(0, 0), (0.3, 1), (0.75, 0.8), (1, 0)], "moa", 0.2, 0.7, 14, 0.1, 1, 1.1)
    return space(R, mix((a, 0, 1), (unit(tone(1.9, [(0, 124), (0.5, 196), (1, 184)], [(0, 0), (0.45, 1), (1, 0)], ((1, 1), (2, 0.4), (3, 0.2)), 0.8)), 0.1, 0.4)), 1.3, 0.35, 1800)


@sound("elder_wyrm.boost", -17, 3, "Elder Wyrm surges")
def _(R, v):
    return mix((wingbeat(R, 0.8, 190, 0.8), 0, 1), (unit(whoosh(R, 1.1, [(0, 500), (0.4, 1800), (1, 600)], 0.9)), 0.1, 0.5), (throat(R, 0.5, [(0, 80), (1, 120)], 0.7, word="uo"), 0, 0.35))


# ---------------------------------------------------------------- Stone and iron

def slab(R, dur, lo=300, hi=1400, count=40, amp=((0, 0), (0.2, 1), (0.8, 0.8), (1, 0))):
    """Stone dragged on stone: a low grind with grains catching in it."""
    n = n_of(dur)
    base = band(R.standard_normal(n), lo * 0.4, hi) * (0.55 + 0.45 * np.abs(wander(R, n, 34)))
    return unit(mix((unit(base), 0, 0.8), (unit(grit(R, dur, count, lo, hi * 1.5, (0.01, 0.04))), 0, 0.6), (unit(rumble(R, dur, 45, 160)), 0, 0.5)) * curve(amp, n))


def iron(R, f, dur=0.8, bright=1.0, t=0.7):
    """A big struck plate."""
    fr = f * np.array([1, 1.47, 2.09, 2.76, 3.9, 5.4, 6.8])
    return unit(modal(R, dur, fr, t / np.arange(1, 8) ** 0.6, np.array([1, .8, .9, .6, .5, .35, .25]) ** (1 / bright), 0.0008, 0.02) + 0.3 * fit(ad(band(noise(R, 0.05), 500, 5000), 0.0005, 0.04), dur))


def groan(R, dur, f, amp=((0, 0), (0.25, 1), (0.7, 0.7), (1, 0))):
    """Metal under load: a bowed plate, sliding."""
    x = voice(R, dur, f, [(420, 90, 1), (1130, 120, 0.7), (1870, 160, 0.5), (2950, 220, 0.25)], 0.12, 0.35, 0.7, 0.03, 0.4, 0.25, 17, drive=1.6)
    return unit(x * curve(amp, len(x)))


def beam(dur, f, amp, sour=1.06):
    """An Eye's light: two hard tones that beat."""
    return unit(tone(dur, f, amp, ((1, 1), (2, 0.5), (3, 0.35), (sour, 0.8), (2 * sour, 0.3)), vib=0.01, vib_rate=13))


@sound("threshold_keeper.ambient", -24, 4, "Threshold Keeper stirs")
def _(R, v):
    d = R.uniform(1.0, 1.5)
    return space(R, mix((groan(R, d, [(0, 58), (0.5, 66), (1, 54)]), 0, 0.7), (slab(R, d * 0.8, 250, 900, 20), 0.1, 0.5), (unit(chain(R, 0.7, 800, 6, 0.3)), 0.2, 0.5)), 0.9, 0.3, 1600)


@sound("threshold_keeper.hurt", -15, 4, "Threshold Keeper clanks")
def _(R, v):
    return space(R, mix((iron(R, R.uniform(165, 205), 0.8), 0, 1), (unit(chain(R, 0.45, 900, 6, 0.12)), 0.03, 0.45), (unit(thump(R, 75, 0.15)), 0, 0.5)), 0.6, 0.2, 2200)


@sound("threshold_keeper.death", -11, 1, "Threshold Keeper falls")
def _(R, v):
    fall = mix(*[(iron(R, f, 1.2), t, g) for f, t, g in ((150, 0.9, 1), (190, 1.25, 0.7), (128, 1.7, 1), (210, 2.05, 0.4))], *[(unit(thump(R, 50, 0.4)), t, 0.8) for t in (0.9, 1.7)])
    return space(R, mix((groan(R, 1.6, [(0, 95), (1, 38)]), 0, 0.9), (fall, 0, 1), (unit(chain(R, 1.8, 760, 26, 0.7)), 0.8, 0.6), (unit(grit(R, 1.5, 36, 250, 1400, (0.02, 0.06), STONE, (1.2, 2))), 1.2, 0.5)), 1.8, 0.35, 1800)


@sound("threshold_keeper.step", -23, 4, STEP)
def _(R, v):
    return mix((unit(thump(R, 52, 0.28, click=0.5)), 0, 1), (iron(R, 300, 0.25, 0.8, 0.2), 0.01, 0.5), (unit(chain(R, 0.25, 950, 3, 0.07)), 0.05, 0.4), (unit(grit(R, 0.15, 6, 400, 1500)), 0.02, 0.25))


@sound("threshold_keeper.awaken", -10, 1, "Threshold Keeper wakes")
def _(R, v):
    return space(R, mix((slab(R, 1.7, 180, 800, 60), 0, 0.9), (groan(R, 1.8, [(0, 40), (0.7, 88), (1, 80)], [(0, 0), (0.7, 1), (1, 0)]), 0.2, 1), (unit(chain(R, 1.4, 780, 20, 0.5)), 0.4, 0.6), (beam(0.9, [(0, 160), (1, 330)], [(0, 0), (0.4, 1), (1, 0)]), 1.5, 0.35), (iron(R, 120, 1.2), 1.55, 0.8)), 1.6, 0.35, 1700)


@sound("threshold_keeper.attack", -17, 3, "Threshold Keeper strikes")
def _(R, v):
    return mix((unit(whoosh(R, 0.22, [(0, 250), (0.8, 900), (1, 500)], 0.9, [(0, 0), (0.8, 1), (1, 0)])), 0, 0.6), (iron(R, 260, 0.35, 0.9, 0.25), 0.18, 0.9), (unit(thump(R, 68, 0.18)), 0.18, 0.9))


@sound("threshold_keeper.break_chains", -10, 2, "Threshold Keeper breaks its chains")
def _(R, v):
    snaps = mix(*[(mix((iron(R, R.uniform(420, 620), 0.5, 1, 0.35), 0, 0.8), (unit(ad(highpass(noise(R, 0.06), 1200), 0.0004, 0.04)), 0, 0.8)), 0.17 * i + R.uniform(0, 0.05), R.uniform(0.7, 1)) for i in range(4)])
    return space(R, mix((snaps, 0, 1), (unit(chain(R, 1.3, 820, 24, 0.45)), 0.1, 0.7), (groan(R, 1.2, [(0, 60), (0.4, 105), (1, 70)]), 0.2, 0.6)), 1.3, 0.35, 2000)


@sound("threshold_keeper.eye_opens", -13, 1, "Threshold Keeper's Eye is bared")
def _(R, v):
    return space(R, mix((slab(R, 0.6, 400, 1600, 24), 0, 0.7), (beam(1.6, [(0, 210), (0.3, 420), (1, 395)], [(0, 0), (0.3, 1), (1, 0)]), 0.35, 0.8), (unit(modal(R, 1.2, 640 * GLASS, [1.1, 0.7, 0.4, 0.2, 0.1], [1, .6, .4, .2, .1])), 0.5, 0.45)), 1.2, 0.35, 3000)


@sound("threshold_keeper.pull", -14, 3, "Threshold Keeper hauls its chain")
def _(R, v):
    p = [0.72, 0.66, 0.78][v]
    return space(R, mix((rec(["chain_up", "chain_down", "chain_up"][v], 0, 0.7, p), 0, 1), (rec(["chain_down", "chain_up", "chain_down"][v], 0, 0.6, p * 0.9), 0.32, 0.8),
                        (rec("rock_scrape", 0.2 + 0.3 * v, 0.8, 0.6), 0.05, 0.4), (rec("chain_drop", 0, 0.6, 0.65), 0.95, 0.8)), 0.8, 0.22, 2600)


@sound("threshold_keeper.sweep", -14, 3, "Threshold Keeper swings wide")
def _(R, v):
    p = [1, 0.92, 1.08][v]
    air = rec("swoosh", 0, 1.1, 0.72 * p)
    return space(R, mix((air, 0, 1), (rec("swish_c", 0, 0.4, 0.45 * p), 0.2, 0.6), (rec("chain_up", 0.02, 0.6, 0.8 * p), 0.45, 0.45)), 0.7, 0.2, 2600)


@sound("threshold_keeper.raise", -17, 2, "Threshold Keeper raises its fists")
def _(R, v):
    return space(R, mix((groan(R, 1.0, [(0, 45), (1, 92)], [(0, 0), (0.8, 1), (1, 0)]), 0, 1), (slab(R, 0.8, 250, 1000, 26), 0.05, 0.6)), 0.6, 0.25)


@sound("threshold_keeper.slam", -10, 3, "Threshold Keeper slams the ground")
def _(R, v):
    return space(R, mix((unit(thump(R, 38, 0.7, 1.4, 0.7)), 0, 1.1), (iron(R, 125, 0.8, 0.8, 0.5), 0, 0.6), (unit(grit(R, 1.0, 55, 250, 2000, (0.01, 0.05), STONE, (1, 3))), 0.03, 0.7), (unit(rumble(R, 0.9, 30, 140, [(0, 1), (1, 0)])), 0, 0.6)), 1.2, 0.3, 1500)


@sound("threshold_keeper.glare", -16, 1, "Threshold Keeper's Eye charges")
def _(R, v):
    d = 1.5
    return space(R, mix((beam(d, [(0, 150), (1, 470)], [(0, 0), (0.95, 1), (1, 0)]), 0, 1), (unit(rasp(R, d, [(0, 12), (1, 70)], [(0, 900), (1, 2200)], GLASS, 0.02, [(0, 0.1), (1, 1)])), 0, 0.35)), 0.7, 0.25, 3000)


@sound("threshold_keeper.glare_hit", -14, 2, "Threshold Keeper's glare lands")
def _(R, v):
    z = tone(0.5, [(0, 1500), (0.2, 520), (1, 170)], [(0, 0), (0.02, 1), (1, 0)], ((1, 1), (1.06, 0.9), (2, 0.5), (3.1, 0.3)))
    return space(R, mix((unit(np.tanh(2 * z)), 0, 0.9), (unit(ad(band(noise(R, 0.4), 700, 5000), 0.001, 0.3)), 0, 0.7), (unit(thump(R, 70, 0.25)), 0, 0.7)), 0.7, 0.25, 3000)


@sound("threshold_keeper.glare_miss", -22, 2, "Threshold Keeper's glare dies")
def _(R, v):
    return mix((beam(0.7, [(0, 440), (1, 110)], [(0, 1), (1, 0)]), 0, 0.8), (unit(whoosh(R, 0.7, [(0, 2500), (1, 700)], 0.8, [(0, 1), (1, 0)])), 0, 0.4))


@sound("shellward.ambient", -22, 4, "Shellward grinds")
def _(R, v):
    return mix((slab(R, R.uniform(0.6, 0.9), 450, 1500, 20), 0, 0.8), (unit(modal(R, 0.4, 310 * STONE, 0.2, [1, .7, .5, .3, .2, .1])), R.uniform(0.4, 0.6), 0.7))


@sound("shellward.hurt", -15, 4, "Shellward hurts")
def _(R, v):
    f = R.uniform(260, 320)
    wet = voice(R, 0.34, [(0, f), (0.2, f * 1.4), (1, f * 0.7)], [(620, 260, 1), (1500, 400, 0.6)], 0.35, 0.5, 0.9, 0.04, 0.4, 0.4, 40, drive=2)
    return mix((unit(wet * curve([(0, 0), (0.08, 1), (1, 0)], len(wet))), 0, 1), (unit(modal(R, 0.25, 480 * STONE, 0.12)), 0, 0.6))


@sound("shellward.hurt_shut", -17, 4, "Shellward's shell takes the blow")
def _(R, v):
    return mix((unit(modal(R, 0.35, R.uniform(330, 420) * STONE, [0.22, 0.18, 0.14, 0.1, 0.07, 0.05], [1, .8, .7, .5, .4, .3], 0.0006)), 0, 1), (unit(thump(R, 120, 0.09)), 0, 0.6))


@sound("shellward.death", -14, 2, "Shellward breaks")
def _(R, v):
    return space(R, mix((unit(modal(R, 0.5, 260 * STONE, 0.3)), 0, 1), (unit(grit(R, 1.2, 50, 350, 2200, (0.02, 0.07), STONE, (1, 2.4), 0.3)), 0.05, 1), (beam(0.9, [(0, 380), (1, 70)], [(0, 1), (1, 0)]), 0, 0.35)), 0.7, 0.25)


@sound("shellward.step", -26, 5, STEP)
def _(R, v):
    return mix((unit(thump(R, 85, 0.12)), 0, 0.8), (unit(tick(R, 520, 0.05, STONE, 0.5)), 0, 0.7), (unit(slab(R, 0.14, 500, 1500, 4)), 0.03, 0.3))


@sound("shellward.open", -19, 3, "Shellward opens")
def _(R, v):
    return mix((slab(R, 0.35, 500, 1700, 14, [(0, 0), (0.3, 1), (1, 0)]), 0, 0.9), (unit(modal(R, 0.3, 390 * STONE, 0.16)), 0.3, 0.8), (unit(whoosh(R, 0.35, 1400, 0.8)), 0.1, 0.25))


@sound("shellward.close", -18, 3, "Shellward shuts")
def _(R, v):
    return mix((slab(R, 0.2, 500, 1600, 8), 0, 0.6), (unit(modal(R, 0.35, 270 * STONE, 0.2, strike=0.0005)), 0.17, 1), (unit(thump(R, 95, 0.14)), 0.17, 0.8))


@sound("shellward.glare", -18, 1, "Shellward's Eye charges")
def _(R, v):
    return space(R, beam(1.2, [(0, 300), (1, 820)], [(0, 0), (0.95, 1), (1, 0)], 1.045), 0.5, 0.2, 4000)


@sound("shellward.glare_hit", -17, 2, "Shellward's glare lands")
def _(R, v):
    z = tone(0.38, [(0, 2300), (0.2, 900), (1, 380)], [(0, 0), (0.02, 1), (1, 0)], ((1, 1), (1.045, 0.9), (2, 0.5)))
    return mix((unit(np.tanh(2 * z)), 0, 0.9), (unit(ad(band(noise(R, 0.3), 1200, 6500), 0.001, 0.2)), 0, 0.6))


@sound("shellward.glare_miss", -24, 2, "Shellward's glare dies")
def _(R, v):
    return beam(0.5, [(0, 760), (1, 220)], [(0, 1), (1, 0)], 1.045)


@sound("shellward.bash", -18, 3, "Shellward shoves")
def _(R, v):
    return mix((unit(whoosh(R, 0.16, 700, 0.9, [(0, 0), (0.9, 1), (1, 0)])), 0, 0.5), (unit(thump(R, 78, 0.18)), 0.13, 1), (unit(modal(R, 0.3, 300 * STONE, 0.18, strike=0.0005)), 0.13, 0.8))


@sound("custodian.ambient", -24, 4, "Custodian grinds")
def _(R, v):
    w = FIRST_WORDS[v]
    return space(R, mix((slab(R, 1.2, 180, 800, 26), 0, 0.8), (speech(R, w, 52, 1.1, 0.55, breath=0.5), 0.1, 0.55)), 0.9, 0.35, 1200)


@sound("custodian.crack", -18, 3, "Custodian cracks")
def _(R, v):
    return mix((unit(modal(R, 0.3, 210 * STONE, 0.16, strike=0.0004)), 0, 1), (unit(ad(highpass(noise(R, 0.08), 900), 0.0004, 0.05)), 0, 0.7), (unit(grit(R, 0.6, 24, 400, 2600, dens=(1, 2.6))), 0.03, 0.7))


@sound("custodian.blink", -17, 3, "Custodian blinks")
def _(R, v):
    return space(R, mix((unit(whoosh(R, 0.45, [(0, 200), (0.8, 1100), (1, 300)], 0.9, [(0, 0), (0.85, 1), (1, 0)])), 0, 0.7), (unit(thump(R, 46, 0.45)), 0.4, 1), (unit(grit(R, 0.3, 9, 300, 1200)), 0.42, 0.4)), 0.9, 0.35, 1400)


@sound("custodian.open", -17, 2, "Custodian opens")
def _(R, v):
    return space(R, mix((slab(R, 1.0, 220, 1000, 40), 0, 1), (unit(modal(R, 0.5, 150 * STONE, 0.35)), 0.95, 0.9), (speech(R, "oa", 58, 0.8, 0.55, breath=0.5), 0.5, 0.5)), 0.8, 0.3, 1500)


@sound("custodian.attack", -19, 3, "Custodian swings")
def _(R, v):
    return mix((unit(whoosh(R, 0.32, [(0, 180), (0.8, 750), (1, 300)], 0.9, [(0, 0), (0.8, 1), (1, 0)])), 0, 0.8), (unit(thump(R, 58, 0.25)), 0.26, 1), (unit(modal(R, 0.3, 190 * STONE, 0.17, strike=0.0005)), 0.26, 0.8))


@sound("custodian.hurt", -16, 4, "Custodian hurts")
def _(R, v):
    return space(R, mix((unit(modal(R, 0.35, R.uniform(180, 230) * STONE, 0.2, strike=0.0006)), 0, 1), (speech(R, "o", 74, 0.35, 0.6, breath=0.35, rough=0.4), 0.01, 0.6)), 0.4, 0.2, 1500)


@sound("custodian.death", -12, 1, "Custodian crumbles")
def _(R, v):
    boulders = mix(*[(mix((unit(thump(R, R.uniform(45, 70), 0.35)), 0, 1), (unit(modal(R, 0.4, R.uniform(130, 230) * STONE, 0.22)), 0, 0.7)), t, g) for t, g in ((0.7, 0.8), (1.05, 1), (1.6, 0.9), (1.95, 0.6), (2.5, 0.4))])
    return space(R, mix((speech(R, "oum", 60, 1.6, 0.55, breath=0.45, rough=0.3), 0, 0.8), (boulders, 0, 1), (unit(grit(R, 2.4, 110, 220, 2000, (0.01, 0.06), STONE, (1.8, 2.2))), 0.4, 0.8)), 1.4, 0.35, 1500)


@sound("custodian.loosen", -21, 3, "Custodian comes loose")
def _(R, v):
    return mix((slab(R, 0.4, 260, 1100, 16), 0, 0.7), (unit(grit(R, 0.7, 20, 350, 1700, (0.01, 0.05), STONE, (1.2, 2))), 0.1, 0.9), (unit(thump(R, 80, 0.15)), 0.35, 0.5))


@sound("custodian.step", -25, 4, STEP)
def _(R, v):
    return mix((unit(thump(R, 48, 0.3, click=0.5)), 0, 1), (slab(R, 0.22, 250, 900, 6), 0.02, 0.45))


@sound("lith.drift", -25, 4, "Lith grinds along")
def _(R, v):
    return mix((slab(R, 2.2, 110, 520, 50, [(0, 0), (0.3, 1), (0.7, 0.9), (1, 0)]), 0, 1), (unit(rumble(R, 2.2, 28, 90)), 0, 0.8))


@sound("lith.dock", -18, 2, "Lith docks")
def _(R, v):
    return space(R, mix((slab(R, 0.7, 130, 700, 20), 0, 0.7), (unit(thump(R, 36, 0.8, 0.9, 0.6)), 0.55, 1.1), (unit(modal(R, 0.7, 105 * STONE, 0.45)), 0.55, 0.6), (unit(grit(R, 0.7, 24, 250, 1300, dens=(1, 2.5))), 0.58, 0.5)), 1.2, 0.35, 1100)


@sound("lith.undock", -20, 2, "Lith casts off")
def _(R, v):
    return space(R, mix((unit(modal(R, 0.4, 130 * STONE, 0.25)), 0, 0.8), (slab(R, 1.3, 120, 650, 34, [(0, 1), (0.4, 0.8), (1, 0)]), 0.05, 1)), 0.9, 0.3, 1200)


@sound("lith.hurt", -20, 4, "Lith cracks")
def _(R, v):
    return mix((unit(modal(R, 0.45, R.uniform(140, 190) * STONE, 0.24, strike=0.0005)), 0, 1), (unit(grit(R, 0.5, 14, 350, 1800, dens=(1, 2.5))), 0.03, 0.6), (unit(thump(R, 60, 0.2)), 0, 0.6))


@sound("lith.crumble", -16, 2, "Lith crumbles")
def _(R, v):
    boulders = mix(*[(unit(thump(R, R.uniform(38, 60), 0.4)), t, g) for t, g in ((0.1, 1), (0.5, 0.8), (0.85, 0.9), (1.5, 0.5))])
    return space(R, mix((boulders, 0, 1), (unit(grit(R, 2.2, 120, 180, 1700, (0.015, 0.07), STONE, (1.2, 2))), 0, 0.9), (unit(rumble(R, 2, 30, 120, [(0, 0), (0.1, 1), (1, 0)])), 0, 0.7)), 1.4, 0.35, 1200)


# ---------------------------------------------------------------- Soft, wet and drifting things

def croak(R, f0, dur, rate, scale=1.0, wet=0.2):
    """A frog's pouch: pulses of throat, each ringing."""
    n = n_of(dur)
    t = np.arange(n) / SR
    r = np.cumsum(curve(rate, n)) / SR
    pulse = np.exp(-5 * (r % 1.0))
    x = voice(R, dur, f0, [(560 * scale, 150, 1), (1180 * scale, 220, 0.7), (2300 * scale, 500, 0.2)], 0.12, 0.2, 0.8, 0.015)
    return mix((unit(x * pulse * curve([(0, 0), (0.1, 1), (0.8, 0.9), (1, 0)], n)), 0, 1), (unit(bubbles(R, dur, 5, 350, 900)), 0, wet))


@sound("tear_frog.ambient", -26, 6, "Tear Frog croaks")
def _(R, v):
    f = R.uniform(150, 185)
    a = croak(R, [(0, f), (1, f * 1.15)], R.uniform(0.3, 0.45), [(0, 26), (1, 19)])
    return space(R, mix((a, 0, 1), (croak(R, [(0, f * 1.2), (1, f * 1.5)], 0.18, 32), 0.48, 0.8)) if v % 2 else a, 0.7, 0.3, 1800)


@sound("tear_frog.hurt", -17, 4, "Tear Frog hurts")
def _(R, v):
    return mix((croak(R, [(0, 330), (0.2, 420), (1, 230)], 0.3, 55, 1.1), 0, 1), (unit(bubbles(R, 0.2, 6, 400, 1500)), 0, 0.35))


@sound("tear_frog.death", -17, 2, "Tear Frog dies")
def _(R, v):
    return space(R, mix((croak(R, [(0, 340), (1, 105)], 0.85, [(0, 48), (1, 11)]), 0, 1), (unit(bubbles(R, 0.8, 14, 250, 1000, dens=(2, 1.4))), 0.2, 0.4)), 0.6, 0.3, 1800)


@sound("tear_frog.step", -33, 5, STEP)
def _(R, v):
    return mix((unit(ad(band(noise(R, 0.07), 300, 1800), 0.002, 0.06)), 0, 0.8), (unit(bubble(R, R.uniform(320, 520), 0.05)), 0.01, 0.6))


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


def gel(R, dur, f, count=9, slap=0.6):
    """Thick liquid moving under a skin."""
    wob = tone(dur, [(0, f), (0.35, f * 1.7), (1, f * 0.8)], [(0, 0), (0.1, 1), (1, 0)], ((1, 1), (2, 0.35)), vib=0.12, vib_rate=17)
    s = ad(formants(noise(R, dur), [([(0, 900), (0.4, 1700), (1, 600)], 700, 1)]), 0.006, dur)
    return mix((unit(wob), 0, 0.8), (unit(s), 0, slap), (unit(bubbles(R, dur, count, f * 2.2, f * 8, (0.02, 0.07))), 0.01, 0.6))


@sound("tear_cube.squish", -21, 4, "Tear Cube squishes")
def _(R, v):
    return gel(R, 0.34, R.uniform(95, 125))


@sound("tear_cube.jump", -21, 4, "Tear Cube bounces")
def _(R, v):
    return gel(R, 0.4, [80, 88, 96, 84][v], 6, 0.35)[::-1] + 0


@sound("tear_cube.hurt", -18, 4, "Tear Cube hurts")
def _(R, v):
    return mix((gel(R, 0.3, 150, 8, 1), 0, 1), (unit(modal(R, 0.25, 900 * GLASS, 0.18)), 0, 0.25))


@sound("tear_cube.death", -18, 2, "Tear Cube bursts")
def _(R, v):
    splash = ad(band(noise(R, 0.7), 500, 5000), 0.004, 0.55)
    return mix((gel(R, 0.35, 120, 8, 1), 0, 0.9), (unit(splash), 0.03, 0.8), (unit(bubbles(R, 0.8, 26, 300, 1800, dens=(1, 1.8))), 0.05, 0.8))


@sound("tear_cube.merge", -20, 3, "Tear Cubes merge")
def _(R, v):
    return mix((gel(R, 0.5, 78, 12), 0, 1), (unit(bubble(R, 130, 0.25, 1.2)), 0.22, 0.9))


@sound("tear_cube.drink", -20, 3, "Tear Cube drinks")
def _(R, v):  # it draws the pool up through its skin (a pour, run backwards), then one deep swallow
    p = R.uniform(0.95, 1.08)
    pull = rec("gurgle_pour", [0.2, 0.8, 1.4][v], 0.5, 0.85 * p, back=True, fade=(0.12, 0.05))
    gulp = rec("swallow", [1.55, 2.95, 4.05][v], 0.5, 0.6 * p)
    return mix((pull, 0, 0.8), (gulp, 0.42, 1), (rec("squelch", 0.1, 0.35, 0.7 * p), 0.4, 0.4))


@sound("tear_cube.attack", -21, 3, "Tear Cube slaps")
def _(R, v):
    return mix((unit(ad(band(noise(R, 0.12), 300, 3000), 0.001, 0.1)), 0, 1), (gel(R, 0.24, 135, 5), 0.01, 0.7))


@sound("shellless_shulker.ambient", -23, 5, "Shellless Shulker whimpers")
def _(R, v):
    f = R.uniform(390, 470)
    x = voice(R, 0.36, [(0, f), (0.4, f * 1.25), (1, f * 0.85)], [(760, 220, 1), (1900, 420, 0.5)], 0.35, 0.25, 1.1, 0.03, vib=0.03, vib_rate=11)
    return mix((unit(x * curve([(0, 0), (0.3, 1), (1, 0)], len(x))), 0, 1), (unit(bubbles(R, 0.3, 4, 500, 1300)), 0.05, 0.25))


@sound("shellless_shulker.hurt", -17, 4, "Shellless Shulker hurts")
def _(R, v):
    x = voice(R, 0.32, [(0, 560), (0.15, 820), (1, 480)], [(980, 300, 1), (2400, 600, 0.6)], 0.3, 0.45, 0.8, 0.04, 0.3, drive=1.8)
    return mix((unit(x * curve([(0, 0), (0.08, 1), (1, 0)], len(x))), 0, 1), (gel(R, 0.2, 190, 4, 1), 0, 0.45))


@sound("shellless_shulker.death", -16, 2, "Shellless Shulker dies")
def _(R, v):
    x = voice(R, 0.95, [(0, 700), (0.2, 620), (1, 190)], [([(0, 980), (1, 600)], 280, 1), (2100, 600, 0.4)], 0.4, 0.4, 0.9, 0.04, 0.3, vib=0.05, vib_rate=9, drive=1.5)
    return mix((unit(x * curve([(0, 0), (0.05, 1), (0.6, 0.6), (1, 0)], len(x))), 0, 1), (gel(R, 0.4, 110, 9), 0.6, 0.6))


@sound("shellless_shulker.step", -32, 5, STEP)
def _(R, v):
    return gel(R, 0.13, 190, 4, 1)


@sound("shellless_shulker.lodge", -21, 3, "Shellless Shulker digs into the stone")
def _(R, v):
    return mix((gel(R, 0.25, 150, 5, 0.8), 0, 0.8), (slab(R, 0.3, 400, 1500, 10), 0.08, 0.7), (unit(tick(R, 330, 0.08, STONE, 0.4)), 0.32, 0.9))


@sound("shellless_shulker.leave", -21, 3, "Shellless Shulker springs loose")
def _(R, v):
    return mix((unit(bubble(R, 260, 0.1, 2.4)), 0, 1), (gel(R, 0.28, 170, 6, 1), 0.02, 0.7), (unit(grit(R, 0.25, 7, 500, 2000)), 0.03, 0.35))


def flask(R, f=1300, t=0.25):
    return unit(modal(R, t * 1.5, f * GLASS, [t, t * 0.7, t * 0.4, t * 0.25, t * 0.15], [1, .7, .5, .3, .2], 0.0006))


@sound("end_brewer.ambient", -30, 4, "End Brewer clinks")
def _(R, v):
    return mix((flask(R, R.uniform(1300, 1700), 0.3), 0, 0.7), (flask(R, R.uniform(1700, 2200), 0.2), R.uniform(0.09, 0.2), 0.5), (unit(bubbles(R, 0.7, 6, 260, 700)), 0.1, 0.7))


@sound("end_brewer.brew", -27, 4, "End Brewer bubbles")
def _(R, v):
    d = R.uniform(1.4, 1.9)
    return mix((unit(bubbles(R, d, 34, 200, 900, (0.04, 0.12))), 0, 1), (unit(formants(noise(R, d), [(600, 500, 1)]) * curve([(0, 0), (0.3, 1), (1, 0)], n_of(d))), 0, 0.2))


@sound("end_brewer.hurt", -19, 4, "End Brewer hurts")
def _(R, v):
    return mix((flask(R, R.uniform(800, 1000), 0.35), 0, 1), (gel(R, 0.25, 170, 5), 0.01, 0.6))


@sound("end_brewer.death", -15, 2, "End Brewer shatters")
def _(R, v):
    return space(R, mix((rec(["beaker", "wine_glass"][v], [0, 0.12][v], 1.2, 0.92), 0, 1), (rec("bottle_smash", 0.12, 0.7, 0.95), 0.03, 0.6), (rec("gurgle_pour", [0.9, 0.2][v], 1.2, 0.95), 0.18, 0.55)), 0.3, 0.1, 5000)


@sound("end_brewer.step", -33, 5, STEP)
def _(R, v):
    return mix((unit(tick(R, 640, 0.03, WOOD, 0.4)), 0, 0.8), (flask(R, 1900, 0.08), 0.015, 0.3))


@sound("end_brewer.drink", -20, 3, "End Brewer drinks")
def _(R, v):
    return mix(*[(unit(bubble(R, f, 0.13, 1.1)), 0.17 * i, 0.9) for i, f in enumerate(R.uniform(190, 280, 3))], (flask(R, 1500, 0.2), 0, 0.3))


@sound("end_brewer.start", -20, 2, "End Brewer starts to brew")
def _(R, v):
    return mix((unit(bubble(R, 180, 0.16, 1)), 0, 0.8), (unit(bubbles(R, 1.2, 28, 220, 1100, dens=(2, 1.3))), 0.1, 1), (flask(R, 1200, 0.4), 0.02, 0.4))


@sound("end_brewer.ready", -23, 2, "End Brewer's potion is ready")
def _(R, v):
    return mix((unit(bubble(R, 420, 0.1, 1.6)), 0, 0.8), (flask(R, 1180, 0.6), 0.1, 0.8), (flask(R, 1770, 0.6), 0.24, 0.8))


@sound("end_brewer.give", -20, 3, "End Brewer gives up a clump")
def _(R, v):
    return mix((gel(R, 0.3, 125, 7, 1), 0, 1), (unit(bubble(R, 330, 0.08, 2.2)), 0.24, 0.8))


@sound("end_brewer.refuse", -25, 3, "End Brewer refuses")
def _(R, v):
    return mix((flask(R, 760, 0.16), 0, 0.8), (flask(R, 700, 0.16), 0.11, 0.8), (unit(bubble(R, 260, 0.09, -0.4)), 0.02, 0.8))


@sound("end_brewer.swell", -17, 1, "End Brewer swells into an Ingestor")
def _(R, v):
    grow = tone(1.3, [(0, 60), (0.8, 130), (1, 80)], [(0, 0), (0.8, 1), (1, 0)], ((1, 1), (2, 0.6), (3, 0.3)), vib=0.08, vib_rate=9)
    return mix((unit(grow), 0, 0.9), (unit(bubbles(R, 1.4, 40, 130, 700, (0.06, 0.16), dens=(2, 1.2))), 0, 0.9), (unit(rasp(R, 1.0, [(0, 9), (1, 40)], 900, GLASS, 0.03)), 0.1, 0.3), (gel(R, 0.6, 62, 9, 1), 1.1, 1))


@sound("end_brewer.bud", -22, 2, "End Brewer buds")
def _(R, v):
    return mix((gel(R, 0.35, 170, 6), 0, 0.8), (unit(bubble(R, 380, 0.1, 2.5)), 0.28, 1), (flask(R, 2300, 0.25), 0.36, 0.45))


@sound("ingestor.ambient", -27, 4, "Ingestor churns")
def _(R, v):
    d = R.uniform(1.8, 2.4)
    churn = tone(d, [(0, 52), (0.5, 70), (1, 48)], [(0, 0), (0.3, 1), (1, 0)], ((1, 1), (2, 0.7), (3, 0.4)), vib=0.15, vib_rate=3.5)
    return mix((unit(churn), 0, 0.6), (unit(bubbles(R, d, 26, 110, 420, (0.08, 0.2))), 0, 1))


@sound("ingestor.hurt", -17, 4, "Ingestor hurts")
def _(R, v):
    return mix((gel(R, 0.45, 72, 8, 0.9), 0, 1), (flask(R, R.uniform(430, 520), 0.4), 0, 0.7))


@sound("ingestor.death", -14, 2, "Ingestor shatters")
def _(R, v):
    moan = rec("pig_moan", 0.05, 0.75, [(0, 0.6), (1, 0.4)])
    return space(R, mix((rec("window_break", 0, 2.3, [0.68, 0.74][v]), 0, 1), (rec("bottles", [0.1, 1.05][v], 0.9, 0.7), 0.06, 0.7), (rec("big_gurgle", [0.6, 3.3][v], 1.5, 0.75), 0.25, 0.7), (moan, 0, 0.5)), 0.5, 0.15, 3500)


@sound("ingestor.step", -25, 4, STEP)
def _(R, v):
    return mix((gel(R, 0.25, 66, 5, 0.8), 0, 0.8), (unit(thump(R, 62, 0.16)), 0, 0.7))


@sound("ingestor.gulp", -18, 3, "Ingestor gulps")
def _(R, v):
    return mix((unit(bubble(R, 150, 0.26, 1.3)), 0, 1), (unit(bubble(R, 195, 0.2, 1.4)), 0.24, 0.8), (gel(R, 0.4, 90, 8, 1), 0, 0.8))


@sound("ingestor.pour", -20, 2, "Ingestor pours itself out")
def _(R, v):
    d = 1.0
    return mix((unit(bubbles(R, d, 44, 200, 1100, (0.03, 0.09), dens=(1.3, 1.5))), 0, 1), (unit(formants(noise(R, d), [([(0, 700), (1, 1500)], 700, 1)]) * curve([(0, 0), (0.15, 1), (0.7, 0.8), (1, 0)], n_of(d))), 0, 0.6))


@sound("ingestor.grow", -21, 2, "Ingestor's harvest rises")
def _(R, v):
    return mix((unit(bubbles(R, 1.3, 26, 140, 800, (0.06, 0.16), dens=(2.4, 1.2))), 0, 1), (unit(tone(1.2, [(0, 70), (1, 140)], [(0, 0), (0.8, 1), (1, 0)], ((1, 1), (2, 0.5)), vib=0.05)), 0, 0.5))


@sound("ingestor.shrink", -19, 1, "Ingestor shrinks back")
def _(R, v):
    fall = tone(0.8, [(0, 140), (1, 55)], [(0, 1), (1, 0)], ((1, 1), (2, 0.6)), vib=0.1, vib_rate=11)
    return mix((unit(fall), 0, 0.8), (unit(ad(band(noise(R, 0.8), 400, 3000), 0.02, 0.7)), 0, 0.5), (gel(R, 0.3, 120, 7), 0.6, 0.9))


def whale(R, dur, f, amp=((0, 0), (0.25, 1), (0.7, 0.8), (1, 0)), scale=0.8, breath=0.12, word="ou", **kw):
    x = voice(R, dur, f, vowels(word, scale, 1.1, (1, 0.35, 0.1)), breath, 0.05, 1.5, 0.006, vib=0.012, vib_rate=4.2, **kw)
    return unit(x * curve(amp, len(x)))


@sound("void_drifter.ambient", -25, 6, "Void Drifter calls")
def _(R, v):
    f = R.uniform(170, 230)
    bends = [[(0, 1), (0.6, 1.6), (1, 1.5)], [(0, 1.7), (1, 1)], [(0, 1), (0.4, 1.4), (1, 0.9)], [(0, 1.2), (0.3, 1), (1, 1.9)], [(0, 1.5), (0.5, 1.1), (1, 1.4)], [(0, 1), (1, 1.25)]][v]
    x = whale(R, R.uniform(1.0, 1.5), [(p, f * k) for p, k in bends])
    clicks = rasp(R, 0.35, [(0, 14), (1, 38)], 1500, WOOD, 0.012)
    return space(R, mix((x, 0, 1), (unit(clicks), 0.15, 0.12)) if v % 2 else x, 1.8, 0.6, 1800)


@sound("void_drifter.hurt", -17, 4, "Void Drifter hurts")
def _(R, v):
    return space(R, whale(R, 0.42, [(0, 420), (0.2, 640), (1, 300)], [(0, 0), (0.08, 1), (1, 0)], word="ea", breath=0.2, sub=0.3, drive=1.6), 0.7, 0.3, 2200)


@sound("void_drifter.death", -16, 2, "Void Drifter dies")
def _(R, v):
    return space(R, whale(R, 1.7, [(0, 480), (0.15, 560), (1, 105)], [(0, 0), (0.05, 1), (0.6, 0.6), (1, 0)], word="eou", breath=0.25), 2.0, 0.6, 1700)


@sound("void_drifter.leap", -20, 3, "Void Drifter leaps")
def _(R, v):
    return space(R, mix((unit(whoosh(R, 1.1, [(0, 300), (0.35, 1500), (1, 500)], 0.9, [(0, 0), (0.25, 1), (1, 0)])), 0, 1), (whale(R, 0.7, [(0, 160), (1, 330)]), 0.05, 0.45)), 0.9, 0.3)


@sound("void_drifter.splash", -19, 3, "Void Drifter splashes")
def _(R, v):
    n = 1.2
    return mix((unit(thump(R, 65, 0.25)), 0, 0.6), (unit(ad(band(noise(R, n), 350, 4200), 0.012, 0.9)), 0, 0.9), (unit(bubbles(R, n, 46, 200, 1500, (0.02, 0.09), dens=(1, 2))), 0.03, 0.9))


@sound("void_drifter.eat", -22, 3, "Void Drifter eats")
def _(R, v):
    return mix(*[(gel(R, 0.13, 150, 3, 1), 0.17 * i, 0.8) for i in range(3)], (whale(R, 0.35, [(0, 170), (1, 220)], word="mo"), 0.45, 0.35))


@sound("breath_grazer.ambient", -25, 5, "Breath Grazer hums")
def _(R, v):
    f = R.uniform(118, 150)
    d = R.uniform(1.6, 2.2)
    a = whale(R, d, [(0, f), (0.5, f * R.uniform(1.15, 1.35)), (1, f * 0.95)], scale=0.62, breath=0.25, word=["mum", "mom", "umo", "mou", "omu"][v])
    b = whale(R, d, [(0, f * 1.5), (0.5, f * 1.9), (1, f * 1.45)], scale=0.7, breath=0.3, word="mum")
    return space(R, mix((a, 0, 1), (b, 0.06, 0.4)), 1.2, 0.4, 1500)


@sound("breath_grazer.hurt", -18, 4, "Breath Grazer hurts")
def _(R, v):
    return space(R, mix((whale(R, 0.55, [(0, 190), (0.2, 290), (1, 150)], [(0, 0), (0.1, 1), (1, 0)], 0.7, 0.3, "ao", sub=0.2), 0, 1), (unit(whoosh(R, 0.45, [(0, 1500), (1, 600)], 0.9, [(0, 0), (0.1, 1), (1, 0)])), 0, 0.5)), 0.6, 0.25, 1700)


@sound("breath_grazer.death", -17, 2, "Breath Grazer dies")
def _(R, v):
    x = whale(R, 2.0, [(0, 230), (0.2, 210), (1, 58)], [(0, 0), (0.05, 1), (0.6, 0.6), (1, 0)], 0.65, 0.35, "aoum")
    return space(R, mix((x, 0, 1), (unit(whoosh(R, 2.1, [(0, 1300), (1, 350)], 1, [(0, 0), (0.15, 1), (1, 0)])), 0, 0.5)), 1.5, 0.45, 1400)


@sound("breath_grazer.pop", -19, 3, "Breath orb pops")
def _(R, v):
    return mix((unit(ad(band(noise(R, 0.05), 300, 2800), 0.0006, 0.04)), 0, 0.9), (unit(bubble(R, 240, 0.09, 2)), 0, 0.9), (unit(whoosh(R, 0.5, [(0, 1400), (1, 500)], 1, [(0, 1), (1, 0)])), 0.01, 0.5))


@sound("breath_grazer.exhale", -27, 3, "Breath Grazer breathes out")
def _(R, v):
    n = n_of(1.4)
    x = formants(R.standard_normal(n), vowels("ouu", 0.6, 1.5, (1, 0.7, 0.3))) * curve([(0, 0), (0.2, 1), (0.5, 0.6), (1, 0)], n)
    return space(R, unit(x), 0.7, 0.25, 1400)


@sound("puffwisp.ambient", -31, 5, "Puffwisp sighs")
def _(R, v):
    d = R.uniform(0.6, 0.9)
    f = R.uniform(820, 1050)
    whistle = formants(noise(R, d), [([(0, f), (0.4, f * 1.3), (1, f * 0.9)], 60, 1)])
    return space(R, mix((unit(whistle * curve([(0, 0), (0.35, 1), (1, 0)], len(whistle))), 0, 0.8), (unit(whoosh(R, d, [(0, 1100), (1, 700)], 1)), 0, 0.5)), 0.7, 0.3)


@sound("puffwisp.hurt", -21, 4, "Puffwisp puffs")
def _(R, v):
    f = R.uniform(1250, 1500)
    w = formants(noise(R, 0.22), [([(0, f), (0.3, f * 1.4), (1, f * 0.8)], 90, 1)])
    return mix((unit(ad(w, 0.01, 0.22)), 0, 0.8), (unit(ad(band(noise(R, 0.16), 500, 3000), 0.003, 0.13)), 0, 0.8))


@sound("puffwisp.pop", -20, 3, "Puffwisp pops")
def _(R, v):
    return mix((unit(ad(band(noise(R, 0.04), 500, 5000), 0.0005, 0.03)), 0, 0.8), (unit(bubble(R, 460, 0.07, 2.4)), 0, 0.9), (unit(whoosh(R, 0.45, [(0, 2600), (1, 1100)], 1, [(0, 1), (1, 0)])), 0.01, 0.4))


@sound("puffwisp.pulse", -29, 3, "Puffwisp pulses")
def _(R, v):
    return mix((unit(whoosh(R, 0.45, [(0, 420), (0.4, 950), (1, 500)], 0.9, [(0, 0), (0.25, 1), (1, 0)])), 0, 0.9), (unit(thump(R, 120, 0.12, click=0.1)), 0.04, 0.4))


@sound("void_mote.ambient", -40, 5, "Void Mote chimes")
def _(R, v):
    f = [1480, 1660, 1976, 2217, 1318][v]
    return space(R, tone(1.3, f, [(0, 0), (0.08, 1), (0.4, 0.4), (1, 0)], ((1, 1), (2.76, 0.18)), beat=3.5), 1.0, 0.5, 6000)


@sound("void_mote.hurt", -30, 3, "Void Mote flickers")
def _(R, v):
    return mix(*[(tone(0.09, R.uniform(1900, 2900), [(0, 0), (0.1, 1), (1, 0)], ((1, 1), (2.76, 0.3))), 0.05 * i, 0.8) for i in range(4)])


@sound("void_mote.death", -29, 2, "Void Mote fades")
def _(R, v):
    return space(R, tone(1.1, [(0, 2217), (0.3, 1976), (1, 660)], [(0, 0), (0.04, 1), (1, 0)], ((1, 1), (2.76, 0.25)), beat=6), 1.0, 0.5, 5000)


@sound("sky_dragon.growl", -11, 4, "Sky Dragon calls")
def _(R, v):
    d = R.uniform(1.7, 2.3)
    f = R.uniform(98, 120)
    x = throat(R, d, [(0, f * 0.8), (0.25, f * 1.7), (0.7, f * 1.4), (1, f * 0.7)], 0.7, [(0, 0), (0.2, 1), (0.7, 0.7), (1, 0)], ["uoa", "oue", "uao", "oeu"][v % 4], 0.45, 0.35, R.uniform(20, 27))
    wind = whoosh(R, d, [(0, 500), (0.4, 1900), (1, 600)], 0.9)  # the storm it lives in
    return space(R, mix((x, 0, 1), (unit(wind), 0, 0.35), (unit(rumble(R, d, 35, 130)), 0.1, 0.35)), 1.8, 0.45, 1600)


@sound("sky_dragon.hurt", -11, 4, "Sky Dragon hurts")
def _(R, v):
    p = R.uniform(0.94, 1.06)
    name, at, dur, k = [("beast_roar", 0.3, 1.1, 0.95), ("raptor_growl", 1.9, 1.15, 0.9), ("lion_a", 0.45, 1.1, 1.15), ("beast_roar", 0.4, 0.9, 1.1)][v]
    roar = rec(name, at, dur, [(0, k * p), (0.2, k * p * 1.25), (1, k * p * 0.85)])
    cry = rec("pig_scream_b", 0.5 + 0.3 * v, 0.7, [(0, 0.55 * p), (0.25, 0.75 * p), (1, 0.45 * p)])  # a scream over the chest
    return space(R, mix((roar, 0, 1), (cry, 0.02, 0.42)), 0.8, 0.22, 2600)


@sound("sky_dragon.death", -8, 1, "Sky Dragon dies")
def _(R, v):
    cry = rec("beast_roar", 0.3, 1.3, [(0, 0.7), (0.25, 0.95), (1, 0.6)])
    high = rec("pig_scream_b", 0.3, 2.0, [(0, 0.5), (0.2, 0.72), (1, 0.38)])
    fall = rec("lion_a", 0.3, 1.5, [(0, 0.85), (1, 0.5)])
    last = rec("dying_breath", 1.3, 3.2, [(0, 0.9), (1, 0.65)])
    return space(R, mix((cry, 0, 1), (high, 0.03, 0.4), (fall, 1.35, 0.8), (shape(last, [(0, 0.2), (0.2, 1), (1, 0)]), 2.6, 0.45), (unit(rumble(R, 4, 28, 90)), 0, 0.2)), 2.4, 0.35, 2000)


@sound("sky_dragon.flap", -19, 5, "Sky Dragon flaps")
def _(R, v):
    return wingbeat(R, R.uniform(0.6, 0.75), 200, 0.8)


@sound("sky_dragon.shoot", -13, 3, "Sky Dragon spits breath")
def _(R, v):
    x = throat(R, 0.5, [(0, 210), (1, 90)], 0.7, [(0, 0), (0.08, 1), (1, 0)], "eu", 0.6, 0.4, 33)
    return space(R, mix((x, 0, 0.7), (unit(whoosh(R, 0.75, [(0, 2400), (0.3, 1100), (1, 350)], 1, [(0, 0), (0.1, 1), (1, 0)])), 0.02, 1)), 0.7, 0.3, 2000)


@sound("skyray.ambient", -34, 5, "Skyray flutters")
def _(R, v):
    beats = [(unit(whoosh(R, 0.13, [(0, 900), (0.4, 2100 + 150 * i), (1, 1100)], 0.8, [(0, 0), (0.3, 1), (1, 0)])), 0.1 * i + R.uniform(0, 0.02), 0.9 - 0.12 * i) for i in range(R.integers(4, 7))]
    f = R.uniform(1500, 1900)
    chirp = tone(0.18, [(0, f), (1, f * 1.35)], [(0, 0), (0.2, 1), (1, 0)], ((1, 1), (2, 0.15)))
    return space(R, mix(*beats, (unit(chirp), 0.22, 0.25)), 0.6, 0.3)


@sound("skyray.hurt", -23, 4, "Skyray hurts")
def _(R, v):
    p = [0.85, 0.95, 0.76, 1.03][v]
    cry = rec("starling", [0.0, 0.2, 0.05, 0.12][v], [0.42, 0.35, 0.4, 0.3][v], [(0, p), (0.3, 1.12 * p), (1, 0.85 * p)])
    return space(R, mix((cry, 0, 1), (rec("pigeon_wings", 1.0 + 0.5 * v, 0.35, 1.5), 0.02, 0.4)), 0.4, 0.18, 4500)


@sound("skyray.death", -22, 2, "Skyray dies")
def _(R, v):
    x = tone(0.6, [(0, 1900), (0.15, 2200), (1, 620)], [(0, 0), (0.05, 1), (1, 0)], ((1, 1), (2, 0.3), (3, 0.1)), vib=0.04, vib_rate=14)
    return space(R, mix((unit(x), 0, 0.8), (unit(whoosh(R, 0.7, [(0, 2400), (1, 500)], 1)), 0, 0.6)), 0.7, 0.3)


@sound("moonfish.ambient", -34, 5, "Moonfish bubbles")
def _(R, v):
    n = R.integers(3, 6)
    glass = modal(R, 0.5, R.uniform(900, 1300) * GLASS, 0.3, None, 0.004)  # light on the bubble's skin
    return space(R, mix(*[(unit(bubble(R, R.uniform(420, 900), R.uniform(0.05, 0.1), 1.6)), 0.11 * i + R.uniform(0, 0.05), 0.8) for i in range(n)], (unit(glass), 0.05, 0.25)), 0.6, 0.3)


@sound("moonfish.hurt", -23, 4, "Moonfish hurts")
def _(R, v):
    return mix((gel(R, 0.18, R.uniform(300, 380), 9, 0.7), 0, 0.8), (unit(bubble(R, R.uniform(700, 900), 0.09, 1.8)), 0.03, 0.9))


@sound("moonfish.death", -21, 3, "Moonfish pops")
def _(R, v):
    return mix((unit(ad(band(noise(R, 0.03), 900, 7000), 0.0004, 0.02)), 0, 0.8), (unit(bubble(R, 820, 0.06, 2.6)), 0, 1), (unit(bubbles(R, 0.5, 9, 600, 1700, (0.02, 0.05), dens=(1, 2))), 0.04, 0.6))


@sound("the_first.recoil", -19, 3, "The First recoil")
def _(R, v):
    w = ["ue", "ae", "oe"][v % 3]
    low = two(R, w, R.uniform(72, 84), 0.6, breath=0.45, rough=0.25)
    return space(R, mix((low, 0, 1), (two(R, w[::-1], R.uniform(100, 118), 0.5, breath=0.5, rough=0.2), 0.07, 0.6)), 1.1, 0.4, 1600)


@sound("threshold_keeper.crack", -17, 3, "Threshold Keeper cracks")
def _(R, v):
    return space(R, mix((unit(tick(R, 420, 0.09, STONE, 0.9)), 0, 1), (unit(grit(R, 0.6, 26, 500, 2600, (0.01, 0.05), STONE, (1, 2.2), 0.3)), 0.02, 0.9), (unit(thump(R, 70, 0.2)), 0, 0.5)), 0.5, 0.2, 2200)


@sound("ingestor.give", -20, 3, "Ingestor gives up its harvest")
def _(R, v):
    return mix((gel(R, 0.45, 70, 8, 1), 0, 1), (unit(bubble(R, 190, 0.14, 2.0)), 0.32, 0.8), (flask(R, 620, 0.3), 0.36, 0.3))


@sound("ingestor.refuse", -23, 3, "Ingestor refuses")
def _(R, v):
    return mix((flask(R, 420, 0.22), 0, 0.8), (unit(bubble(R, 150, 0.16, -0.4)), 0.02, 0.9), (flask(R, 385, 0.22), 0.16, 0.7))


@sound("elder_wyrm.step", -24, 4, STEP)
def _(R, v):
    drag = ad(band(noise(R, 0.3), 180, 1500), 0.05, 0.28)
    return mix((unit(thump(R, 52, 0.22)), 0, 0.9), (unit(drag), 0.03, 0.5), (unit(tick(R, 500, 0.03, STONE, 0.5)), 0.01, 0.35))


@sound("wyrm.lay", -25, 2, "Wyrm lays an egg")
def _(R, v):
    return mix((gel(R, 0.25, 150, 7, 0.8), 0, 0.9), (unit(tick(R, 700, 0.06, STONE, 0.4)), 0.18, 0.7), (throat(R, 0.4, [(0, 120), (1, 80)], 0.5, word="uo", breath=0.7, growl=0.2), 0.05, 0.35))


@sound("wyrm.egg_crack", -25, 4, "Wyrm egg cracks")
def _(R, v):
    return mix((unit(tick(R, R.uniform(1500, 2000), 0.03, STONE, 0.9)), 0, 1), (unit(grit(R, 0.25, 9, 1500, 4500, (0.004, 0.015), STONE, (1, 2))), 0.02, 0.7))


@sound("wyrm.egg_hatch", -20, 3, "Wyrm egg hatches")
def _(R, v):
    shell = mix((rec("egg_a", [0.05, 0.4, 1.0][v], 0.5, 0.75), 0, 1), (rec("egg_b", [2.3, 0.3, 2.9][v], 0.7, 0.85), 0.35, 0.9))
    peep = rec(["rat_b", "rat_a", "rat_b"][v], [0.05, 0.85, 1.5][v], 0.4, [(0, 0.4), (0.5, 0.55), (1, 0.42)])
    hiss = rec("raptor_growl", 1.8 + 0.2 * v, 0.6, 2.2)
    return mix((shell, 0, 1), (rec("squelch", 0.1, 0.4, 1.1), 0.5, 0.5), (peep, 0.85, 0.65), (hiss, 0.85, 0.3))


@sound("onlooker.ambient", -31, 5, "Onlooker hums")
def _(R, v):
    f = [147, 156, 139, 165, 131][v]
    d = 2.6
    x = tone(d, [(0, f), (0.5, f * 1.03), (1, f)], [(0, 0), (0.35, 1), (0.65, 1), (1, 0)], ((1, 1), (2, 0.8), (3, 0.6), (4.02, 0.4), (6.03, 0.25)), beat=1.3)
    wet = legs(R, 2, 0.06, 900, 0.02, WOOD, 1)  # the lid
    return space(R, mix((unit(x), 0, 1), (unit(wet), R.uniform(0.6, 1.8), 0.25)), 1.4, 0.4, 1800)


@sound("onlooker.hurt", -20, 4, "Onlooker flinches")
def _(R, v):
    p = R.uniform(0.92, 1.08)
    wet = rec(["squelch", "wet_shake_b", "wet_shake_a", "wet_shake_a"][v], [0.1, 0.1, 0.08, 0.12][v], 0.4, [0.75, 0.75, 0.7, 0.85][v] * p)
    cry = rec("squid", [0.15, 2.0, 0.6, 3.4][v], 0.45, [(0, 0.75 * p), (0.2, 0.95 * p), (1, 0.55 * p)])
    return space(R, mix((wet, 0, 1), (cry, 0.02, 0.7)), 0.4, 0.2, 2800)


@sound("onlooker.death", -17, 2, "Onlooker falls in")
def _(R, v):
    x = tone(1.6, [(0, 320), (1, 34)], [(0, 0), (0.05, 1), (0.7, 0.7), (1, 0)], ((1, 1), (2, 0.6), (3.05, 0.35)), beat=5)
    return space(R, mix((unit(x), 0, 0.9), (unit(whoosh(R, 1.6, [(0, 2000), (1, 200)], 0.9, [(0, 0), (0.9, 1), (1, 0)])), 0, 0.5), (gel(R, 0.3, 90, 8, 1), 1.5, 0.8)), 1.2, 0.35, 1500)


@sound("onlooker.blink", -19, 3, "Onlooker blinks away")
def _(R, v):
    return space(R, mix((unit(legs(R, 2, 0.05, 700, 0.03, WOOD, 1.4)), 0, 0.8), (unit(tone(0.35, [(0, 200), (1, 760)], [(0, 0), (0.7, 1), (1, 0)], ((1, 1), (2, 0.4)))), 0.03, 0.8), (unit(whoosh(R, 0.35, [(0, 600), (1, 2400)], 0.8)), 0.03, 0.5)), 0.6, 0.35)


@sound("onlooker.draw", -23, 3, "Onlooker draws XP")
def _(R, v):
    p = [1, 0.94, 1.07][v]
    slurp = rec("dying_breath", [1.9, 1.26, 1.7][v], 0.8, [(0, 1.0 * p), (1, 1.4 * p)], fade=(0.15, 0.03))
    beads = rec("chime_run", [3.0, 3.7, 4.4][v], 0.75, [(0, 0.8 * p), (1, 1.15 * p)], back=True, fade=(0.35, 0.02))  # drops of XP going the wrong way
    return space(R, mix((slurp, 0, 0.8), (beads, 0.0, 0.75), (rec("swallow", [4.05, 3.0, 1.6][v], 0.4, 0.75 * p), 0.6, 1)), 0.5, 0.2, 4500)


@sound("onlooker.pay", -23, 3, "Onlooker pays XP")
def _(R, v):
    p = [1, 0.94, 1.07][v]
    return space(R, mix((rec("wet_shake_b", 0.08, 0.35, 0.8 * p), 0, 0.9), (rec("chime_run", [4.4, 3.7, 3.0][v], 1.0, 1.0 * p, fade=(0.01, 0.6)), 0.08, 1), (rec("dying_breath", 0.3, 0.6, 1.4 * p), 0, 0.3)), 0.6, 0.25, 5000)


@sound("onlooker.keep", -20, 1, "Onlooker keeps a fallen player's XP")
def _(R, v):
    pull = rec("dying_breath", 1.2, 1.9, [(0, 0.75), (1, 1.15)], fade=(0.6, 0.05))
    beads = rec("chime_run", 3.0, 2.0, [(0, 0.65), (1, 1.1)], back=True, fade=(0.9, 0.05))
    gulp = mix((rec("swallow", 3.69, 0.7, 0.6), 0, 1.3), (rec("squelch", 0.1, 0.5, 0.6), 0.1, 0.5))
    after = rec("chime_run", 4.5, 1.2, 0.5, fade=(0.05, 1.2))  # still ringing, inside
    return space(R, mix((pull, 0, 0.8), (beads, 0, 0.7), (gulp, 1.95, 1.2), (after, 2.4, 0.3)), 1.0, 0.25, 2800)


# ---------------------------------------------------------------- Small life and the Vaulter

@sound("scutter.ambient", -31, 5, "Scutter clicks")
def _(R, v):
    return mix((unit(legs(R, R.integers(3, 6), 0.05, 3300, 0.01, CHITIN, 0.4)), 0, 0.9), (unit(rasp(R, 0.16, 95, 3900, CHITIN, 0.004)), 0.2, 0.4))


@sound("scutter.hurt", -20, 4, "Scutter hurts")
def _(R, v):
    return mix((unit(squeal(R, 0.18, 2400, 1500, [(2700, 700, 1), (5000, 1200, 0.5)], 0.3, 0.25)), 0, 1), (unit(tick(R, 1700, 0.03)), 0, 0.7))


@sound("scutter.death", -20, 2, "Scutter dies")
def _(R, v):
    return mix((unit(squeal(R, 0.4, 2300, 800, [(2300, 700, 1), (4400, 1200, 0.4)], 0.35, 0.35)), 0, 1), (unit(legs(R, 9, 0.03, 3000, 0.012, slow=1.17)), 0.18, 0.7))


@sound("scutter.curl", -25, 3, "Scutter rolls up")
def _(R, v):
    return mix((unit(rasp(R, 0.26, [(0, 40), (1, 110)], [(0, 1700), (1, 2700)], CHITIN, 0.01, [(0, 0.3), (1, 1)])), 0, 0.9), (unit(tick(R, 1200, 0.05, WOOD, 0.5)), 0.26, 1))


@sound("scutter.step", -34, 5, STEP)
def _(R, v):
    return legs(R, 4, 0.018, 3600, 0.007, CHITIN, 0.6)


@sound("scutter.dig", -25, 3, "Scutter turns something up")
def _(R, v):
    return mix((unit(grit(R, 0.35, 18, 900, 3200, (0.005, 0.015))), 0, 1), (unit(ad(band(noise(R, 0.12), 500, 2500), 0.004, 0.1)), 0.3, 0.8), (unit(tick(R, 1500, 0.03)), 0.42, 0.7))


@sound("chorus_moth.ambient", -37, 5, "Chorus Moth flutters")
def _(R, v):
    d = R.uniform(0.5, 0.8)
    n = n_of(d)
    beat = np.maximum(0, np.sin(TAU * np.cumsum(34 * (1 + 0.2 * wander(R, n, 6))) / SR)) ** 2
    return band(R.standard_normal(n), 350, 2600) * beat * curve([(0, 0), (0.2, 1), (0.7, 0.7), (1, 0)], n)


@sound("chorus_moth.hurt", -24, 4, "Chorus Moth hurts")
def _(R, v):
    f = R.uniform(3000, 3600)
    return mix((unit(tone(0.13, [(0, f), (0.3, f * 1.2), (1, f * 0.7)], [(0, 0), (0.1, 1), (1, 0)], ((1, 1), (2, 0.2)), vib=0.05, vib_rate=60)), 0, 0.8), (unit(ad(band(noise(R, 0.1), 600, 3000), 0.002, 0.09)), 0, 0.8))


@sound("chorus_moth.death", -24, 2, "Chorus Moth dies")
def _(R, v):
    d = 0.55
    n = n_of(d)
    beat = np.maximum(0, np.sin(TAU * np.cumsum(curve([(0, 48), (1, 11)], n)) / SR)) ** 2
    fl = band(R.standard_normal(n), 350, 2600) * beat * np.linspace(1, 0.2, n)
    return mix((unit(fl), 0, 0.9), (unit(tone(0.35, [(0, 3400), (1, 1300)], [(0, 0), (0.05, 1), (1, 0)], vib=0.05, vib_rate=40)), 0, 0.5))


def snuffle(R, d=0.12, f=700):
    return unit(formants(noise(R, d), [([(0, f), (1, f * 1.6)], 400, 1), (2300, 800, 0.4)]) * curve([(0, 0), (0.6, 1), (1, 0)], n_of(d)))


@sound("shardmole.ambient", -30, 5, "Shardmole snuffles")
def _(R, v):
    n = R.integers(2, 5)
    f = R.uniform(190, 230)
    g = voice(R, 0.18, [(0, f), (1, f * 0.8)], vowels("om", 1.2), 0.3, 0.3, 1.1, 0.03, growl=0.4, growl_rate=33)
    return mix(*[(snuffle(R, R.uniform(0.07, 0.12)), 0.14 * i, R.uniform(0.6, 1)) for i in range(n)], (unit(g * curve([(0, 0), (0.2, 1), (1, 0)], len(g))), 0.14 * n, 0.6))


@sound("shardmole.hurt", -19, 4, "Shardmole hurts")
def _(R, v):
    x = voice(R, 0.28, [(0, 420), (0.2, 620), (1, 340)], vowels("ea", 1.25, 1.3), 0.25, 0.4, 0.8, 0.03, 0.3, drive=1.8)
    return mix((unit(x * curve([(0, 0), (0.08, 1), (1, 0)], len(x))), 0, 1), (unit(modal(R, 0.2, 1700 * GLASS, 0.15)), 0, 0.3))


@sound("shardmole.death", -19, 2, "Shardmole dies")
def _(R, v):
    x = voice(R, 0.75, [(0, 560), (0.15, 600), (1, 170)], vowels("eao", 1.2, 1.3), 0.35, 0.4, 0.9, 0.03, 0.3, drive=1.5)
    return mix((unit(x * curve([(0, 0), (0.05, 1), (1, 0)], len(x))), 0, 1), (unit(grit(R, 0.5, 9, 1500, 3500, (0.05, 0.14), GLASS)), 0.35, 0.4))


@sound("shardmole.step", -34, 5, STEP)
def _(R, v):
    return mix((unit(ad(band(noise(R, 0.05), 250, 1300), 0.003, 0.045)), 0, 0.9), (unit(legs(R, 2, 0.02, 2300, 0.012, STONE)), 0.01, 0.6))


def digging(R, d, amp):
    n = n_of(d)
    scrape = band(R.standard_normal(n), 300, 2400) * np.maximum(0, np.sin(TAU * 7.5 * np.arange(n) / SR)) ** 1.5
    return unit(mix((unit(scrape), 0, 0.8), (unit(grit(R, d, int(46 * d), 600, 3000, (0.006, 0.02))), 0, 0.9)) * curve(amp, n))


@sound("shardmole.burrow", -23, 3, "Shardmole digs in")
def _(R, v):
    x = digging(R, 1.1, [(0, 0.7), (0.4, 1), (1, 0)])
    return mix((x, 0, 1), (unit(rumble(R, 1.0, 60, 220)), 0.1, 0.4))


@sound("shardmole.emerge", -23, 3, "Shardmole climbs out")
def _(R, v):
    return mix((digging(R, 0.6, [(0, 0), (0.8, 1), (1, 0.6)]), 0, 0.9), (unit(grit(R, 0.4, 8, 1400, 3200, (0.05, 0.13), GLASS)), 0.5, 0.6), (snuffle(R, 0.12), 0.68, 0.6))


def pith(R, f, t=0.12):
    """Chorus flesh: a hollow, slightly rubbery knock."""
    n = n_of(t * 1.6)
    k = np.exp(-np.arange(n) / SR * 40)
    return unit(sum(a * np.sin(TAU * np.cumsum(f * m * (1 + 0.35 * k)) / SR) * np.exp(-6.9 * np.arange(n) / SR / (t / m**0.5)) for m, a in ((1, 1), (2.05, 0.5), (3.4, 0.25))))


@sound("vaulter.ambient", -26, 5, "Vaulter creaks")
def _(R, v):
    f = R.uniform(150, 185)
    c = rasp(R, R.uniform(0.4, 0.6), [(0, 18), (0.5, 34), (1, 15)], [(0, 480), (0.5, 640), (1, 430)], WOOD, 0.03, loose=0.1)
    m = whale(R, 0.6, [(0, f), (0.5, f * 1.4), (1, f * 1.1)], scale=0.95, breath=0.2, word="uo")
    return mix((unit(c), 0, 0.8), (m, 0.15, 0.5), (pith(R, 330), 0.62, 0.5))


@sound("vaulter.hurt", -18, 4, "Vaulter hurts")
def _(R, v):
    p = R.uniform(0.94, 1.06)
    cry = rec("pig_squeal_a", [0.0, 0.3, 0.6, 0.9][v], 0.38, [(0, 0.62 * p), (0.3, 0.78 * p), (1, 0.52 * p)])
    grunt = rec("pig_grunt", [0.18, 0.4, 0.18, 0.5][v], 0.35, 1.05 * p)
    return mix((cry, 0.01, 1), (grunt, 0, 0.6), (rec("celery", 0.06, 0.25, 0.6 * p), 0, 0.7))


@sound("vaulter.death", -18, 2, "Vaulter dies")
def _(R, v):
    return space(R, mix((whale(R, 1.2, [(0, 420), (1, 95)], [(0, 0), (0.05, 1), (1, 0)], 0.95, 0.3, "eou"), 0, 1), (unit(rasp(R, 0.9, [(0, 40), (1, 8)], [(0, 700), (1, 330)], WOOD, 0.03, [(0, 1), (1, 0.3)])), 0.2, 0.7), (pith(R, 150, 0.2), 1.05, 0.9)), 0.6, 0.25)


@sound("vaulter.step", -28, 5, "Vaulter inches along")
def _(R, v):
    return mix((pith(R, R.uniform(300, 380), 0.05), 0, 0.8), (unit(ad(band(noise(R, 0.09), 300, 1500), 0.012, 0.08)), 0.01, 0.5), (pith(R, R.uniform(340, 430), 0.04), 0.07, 0.5))


@sound("vaulter.leap", -20, 3, "Vaulter leaps")
def _(R, v):
    p = [1, 0.93, 1.08][v]
    coil = rec("creak_a", 0.1 + 0.3 * v, 0.35, [(0, 0.7 * p), (1, 1.25 * p)])
    return mix((coil, 0, 0.7), (rec("celery", 0.05, 0.25, 0.6 * p), 0.16, 0.9), (rec("swoosh", 0, 0.9, 1.25 * p), 0.12, 1))


@sound("vaulter.land", -20, 3, "Vaulter lands")
def _(R, v):
    return mix((unit(thump(R, 82, 0.2)), 0, 0.9), (pith(R, 190, 0.14), 0, 0.9), (unit(rasp(R, 0.22, [(0, 60), (1, 25)], 620, WOOD, 0.02, [(0, 1), (1, 0)])), 0.03, 0.4))


@sound("vaulter.eat", -22, 3, "Vaulter eats")
def _(R, v):
    return mix((rec("celery_chew", 0.05, 0.8, [0.9, 0.82, 1.0][v]), 0, 0.8), (rec("crunch", [0.45, 1.6, 2.4][v], 0.8, 0.88), 0.1, 0.9))


@sound("vaulter.refuse", -22, 3, "Vaulter turns away")
def _(R, v):
    return mix((whale(R, 0.22, [(0, 250), (1, 180)], word="mo", scale=1), 0, 0.9), (whale(R, 0.26, [(0, 210), (1, 140)], word="mo", scale=1), 0.24, 0.9), (pith(R, 220), 0.02, 0.4))


@sound("vaulter.charge", -27, 3, "Vaulter charges")
def _(R, v):  # the code raises its pitch with every spine nub that lights
    return mix((pith(R, 440, 0.2), 0, 0.8), (unit(tone(0.45, [(0, 660), (1, 690)], [(0, 0), (0.08, 1), (1, 0)], ((1, 1), (2, 0.3)), beat=4)), 0.01, 0.8))


# ---------------------------------------------------------------- Blows: a wind-up you can hear coming, then the strike
# (combat/SwingGoal). A strike sound starts 0.15 s before the blow lands, so its weight falls there.

@sound("seam_crawler.rear", -23, 3, "Seam Crawler rears")
def _(R, v):  # 0.4 s: the forelegs come up scraping, fangs spread
    breath = rec("raptor_growl", [0.3, 1.2, 2.1][v], 0.6, 1.7, fade=(0.08, 0.1))
    return mix((unit(rasp(R, 0.4, [(0, 26), (1, 80)], [(0, 1500), (1, 2700)], STONE, 0.01, [(0, 0.3), (0.9, 1), (1, 0.2)])), 0, 0.8), (breath, 0.02, 0.45))


@sound("seam_crawler.bite", -18, 3, "Seam Crawler bites")
def _(R, v):
    p = [1, 0.9, 1.12][v]
    snap = rec("celery", [0.05, 0.12, 0.2][v], 0.22, 0.75 * p)
    return mix((rec("swish_b", 0.02, 0.3, 1.3 * p), 0, 0.5), (snap, 0.13, 1), (unit(tick(R, 1500 * p, 0.05, STONE, 0.8)), 0.14, 0.8))


@sound("chime_crawler.rear", -25, 3, "Chime Crawler rears")
def _(R, v):
    f = [1500, 1700, 1350][v]
    return mix((unit(rasp(R, 0.4, [(0, 22), (1, 70)], [(0, f), (1, f * 1.5)], GLASS, 0.03, [(0, 0.2), (0.9, 1), (1, 0)], loose=0.2)), 0, 0.8),
               (rec("tiny_chimes_a", 0.3 + 0.3 * v, 0.5, 1.4, fade=(0.1, 0.2)), 0, 0.4))


@sound("chime_crawler.bite", -19, 3, "Chime Crawler bites")
def _(R, v):
    p = [1, 0.92, 1.1][v]
    return mix((rec("swish_b", 0.02, 0.3, 1.4 * p), 0, 0.45), (rec("celery", 0.05 + 0.07 * v, 0.2, 0.95 * p), 0.13, 0.8),
               (unit(modal(R, 0.35, 1900 * p * GLASS, [0.25, 0.2, 0.12, 0.08, 0.05], [1, .7, .5, .3, .2], 0.0005)), 0.14, 0.6))


@sound("chainbound_crawler.rear", -21, 3, "Chainbound Crawler rears")
def _(R, v):
    return mix((rec("chain_up", 0.02, 0.5, [0.95, 0.85, 1.05][v], fade=(0.02, 0.15)), 0, 0.7), (rec("slow_growl", 0.1 + 0.3 * v, 0.55, 1.05, fade=(0.08, 0.12)), 0.02, 0.6))


@sound("chainbound_crawler.bite", -17, 3, "Chainbound Crawler bites")
def _(R, v):
    p = [1, 0.92, 1.08][v]
    return mix((rec("swish_a", 0.25, 0.3, 0.9 * p), 0, 0.5), (rec("celery", 0.05 + 0.07 * v, 0.25, 0.55 * p), 0.13, 1), (rec("chain_drop", 0.0, 0.4, 1.15 * p), 0.14, 0.6))


@sound("shellless_shulker.windup", -22, 3, "Shellless Shulker gapes")
def _(R, v):  # 0.5 s: the wet lid peels open, a rising whine under it
    whine = rec("pig_moan", 0.05, 0.6, [(0, 1.15), (1, [1.75, 1.6, 1.9][v])], fade=(0.08, 0.08))
    return mix((rec("lips_a", 0.05 + 0.15 * v, 0.4, 0.75), 0, 0.9), (whine, 0.02, 0.5), (gel(R, 0.3, 160, 5, 1.4), 0.05, 0.4))


@sound("shellless_shulker.bite", -18, 3, "Shellless Shulker bites")
def _(R, v):
    p = [1, 0.9, 1.1][v]
    return mix((rec("squelch", 0.05, 0.25, 1.3 * p), 0, 0.4), (rec("lips_c", 0.0, 0.25, 0.7 * p), 0.12, 1), (unit(thump(R, 120 * p, 0.09)), 0.14, 0.6))


@sound("shellless_shulker.leap", -20, 3, "Shellless Shulker leaps")
def _(R, v):
    p = [1, 0.92, 1.08][v]
    return mix((rec("cork", 0.53, 0.3, 0.6 * p), 0, 0.6), (rec("wet_shake_a", 0.05, 0.4, 1.1 * p), 0, 0.6), (rec("pig_squeal_a", 0.7, 0.35, 1.35 * p), 0.03, 0.4))


@sound("shellless_shulker.splat", -18, 3, "Shellless Shulker splats")
def _(R, v):
    p = [1, 0.9, 1.08][v]
    return mix((rec("squelch", 0.05, 0.6, 0.75 * p), 0, 1), (unit(thump(R, 85 * p, 0.14)), 0, 0.7), (rec("pig_grunt", 0.1, 0.35, 1.3 * p), 0.08, 0.35))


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
    return mix((rec("swish_a", 0.2, 0.45, 0.75 * p), 0, 1), (rec("cloth_rip", 1.4 + 0.5 * v, 0.25, 1.1 * p), 0.03, 0.4), (grunt, 0.05, 0.45))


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
    crack = ad(highpass(noise(R, 0.1), 1800), 0.0005, 0.05)
    return space(R, mix((rec("swish_c", 0.02, 0.35, 0.7 * p), 0, 1), (unit(crack), 0.15, 0.7), (rec("cloth_rip", 2.2 + v, 0.2, 1.3), 0.13, 0.7), (rec("mouth_death", 0.3, 0.35, 0.8 * p), 0.05, 0.4)), 0.4, 0.15, 3000)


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


# ----------------------------------------------------------------

def render(job):
    name, take = job
    db, _, _, fn = SOUNDS[name]
    R = np.random.default_rng(zlib.crc32(f"{name}/{take}".encode()))
    x = finish(fn(R, take), db)
    write(path(name, take), x)
    return name, take, len(x) / SR, loudness(x), float(np.abs(x).max())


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
    sounds, lang = json.loads(book.read_text()), json.loads(words.read_text())
    for name, (_, takes, sub, _) in SOUNDS.items():
        key = f"entity.{name}"
        foot = sub == STEP
        sounds[key] = {"subtitle": "subtitles.block.generic.footsteps" if foot else f"subtitles.endoverhaul.{key}",
                       "sounds": [f"endoverhaul:entity/{name.replace('.', '/')}{t + 1}" for t in range(takes)]}
        if not foot:
            lang[f"subtitles.endoverhaul.{key}"] = sub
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
