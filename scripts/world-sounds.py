#!/usr/bin/env python3
"""The sounds of the End itself: each biome's bed and far-off sounds, and its weather.

Every one is built from the public-domain recordings in scripts/sound-sources (who made them: CREDITS.md there), cut,
slowed, layered and reversed; nothing is a synthesized tone. Creatures have their own script (mob-sounds.py).

  python3 scripts/world-sounds.py [--dry] [name-prefix ...]     all of them, or only those whose name starts so

Writes assets/endoverhaul/sounds/<group>/... and the events' entries in sounds.json and their subtitles. To change a
sound, change its recipe and run this again; never edit the ogg. numpy and ffmpeg only.

Levels: `db` is how loud the event is in game at volume 1. For a bed that is its average as the ear weighs it (carry():
vanilla's Nether beds are -48 to -55); for the rest it is the loudest moment (sound_synth.loudness: the Nether's far-off
sounds are -39 to -44, cave moods -15).
"""
import json
import subprocess
import sys
import zlib
from concurrent.futures import ProcessPoolExecutor
from functools import lru_cache
from pathlib import Path

import numpy as np

import sound_samples
from sound_samples import SOURCES, hit, hits, shape
from sound_synth import SR, band, curve, highpass, loudness, lowpass, mix, n_of, space, unit, wander

ROOT = Path(__file__).resolve().parent.parent
ASSETS = ROOT / "src/main/resources/assets/endoverhaul"
HEADROOM = 12  # quiet sounds are stored this much louder and turned down in sounds.json, so the ogg keeps its detail

BEDS, SOUNDS = {}, {}


def bed(name, db, secs=32):
    """A biome's or weather's looping bed: stereo, seamless, streamed."""
    def add(fn):
        BEDS[name] = (db, secs, fn)
        return fn
    return add


def sound(name, db, takes, subtitle, also=(), stereo=False, weight=1):
    """An event of several takes. also: other events mixed into it, as (event, volume, pitch)."""
    def add(fn):
        SOUNDS[name] = (db, takes, subtitle, also, stereo, weight, fn)
        return fn
    return add


# ---- beds ------------------------------------------------------

@lru_cache(maxsize=None)
def raw(name):
    """A recording untouched: sound_samples.recording() takes steady hiss out, and wind is steady hiss."""
    out = subprocess.run(["ffmpeg", "-v", "error", "-i", str(SOURCES / f"{name}.ogg"), "-f", "f32le", "-ac", "1", "-ar", str(SR), "-"], capture_output=True, check=True)
    x = np.frombuffer(out.stdout, np.float32).astype(float)
    return x - x.mean()


def air(name, n, start=0.0, pitch=1.0, even=0.6, back=False):
    """n samples of a recording's texture, its own end faded into its start as often as needed. even: how far its
    gusts are evened out, 0 (as recorded) to 1 (flat)."""
    x = raw(name)
    x = x[n_of(0.05) : -n_of(0.05)]
    if back:
        x = x[::-1]
    x = np.interp(np.arange(0, len(x) - 1, pitch), np.arange(len(x)), x if pitch <= 1 else lowpass(x, 0.4 * SR / pitch, 4))
    w = n_of(1.2)
    c = np.cumsum(np.r_[0, np.pad(x * x, w // 2, mode="reflect")])
    level = np.sqrt((c[w:] - c[:-w])[: len(x)] / w)
    x = x / (level + 0.05 * level.max()) ** even
    fade = min(n_of(2.5), len(x) // 3)
    up = np.sin(np.linspace(0, np.pi / 2, fade))
    step = len(x) - fade
    out = np.zeros(n + 2 * len(x))
    piece = x.copy()
    piece[:fade] *= up
    piece[-fade:] *= up[::-1]
    skip = int(start * step)
    for at in range(0, n + len(x), step):
        out[at : at + len(x)] += piece
    return unit(out[fade + skip : fade + skip + n])


def both(fn):
    """Left and right from the same recording at different places: wide, with nothing that pulls to one side."""
    return np.stack([fn(0.0), fn(0.47)])


def swell(R, n, rate=0.12, deep=0.5):
    """Slow breathing of the level, never still and never regular."""
    return 1 - deep / 2 + deep / 2 * wander(R, n, rate)


def loop(x, n, fade):
    """Fades what comes after the end into the start, so the end runs into the start with no seam."""
    up = np.sin(np.linspace(0, np.pi / 2, fade))
    y = x[:, :n].copy()
    y[:, :fade] = y[:, :fade] * up + x[:, n : n + fade] * up[::-1]
    return y


@bed("ambient.wastes.loop", -60)
def _(R, n):  # almost nothing: dry air over sand
    return 0.7 * both(lambda s: lowpass(air("air_cold", n, s, 0.8, 0.35), 520)) * swell(R, n, 0.1, 0.6) + 0.5 * both(lambda s: lowpass(air("air_desert", n, s, 0.42, 0.3), 500)) * swell(R, n, 0.25, 1)


@bed("ambient.obsidian.loop", -57)
def _(R, n):  # colder and lower, and the glass itself humming
    return both(lambda s: lowpass(air("air_cold", n, s, 0.62, 0.8), 420)) * swell(R, n, 0.1, 0.7) + 0.16 * both(lambda s: lowpass(air("sing_glass", n, s, 0.25, 0.9), 700)) * swell(R, n, 0.15, 1)


@bed("ambient.ribbons.loop", -57)
def _(R, n):  # nothing in the way of the wind but thin arches of stone
    return both(lambda s: band(air("air_arctic", n, s, 0.75, 0.85), 120, 900)) * swell(R, n, 0.2, 0.9) + 0.35 * both(lambda s: lowpass(air("air_desert", n, s, 0.42, 0.8), 350))


@bed("ambient.margin.loop", -56)
def _(R, n):  # the well, felt more than heard
    return 0.6 * both(lambda s: lowpass(air("bowl_low", n, s, 0.9, 0.9), 700)) * swell(R, n, 0.2, 1) + 0.8 * both(lambda s: lowpass(air("cave_sea", n, s, 0.33, 0.5), 500)) * swell(R, n, 0.15, 0.7)


@bed("ambient.shelf.loop", -57)
def _(R, n):  # crystal rubbed by the wind
    return 0.6 * both(lambda s: air("sing_glass", n, s, 0.5, 0.9)) * swell(R, n, 0.2, 1) + 0.7 * both(lambda s: lowpass(air("air_cold", n, s, 0.8, 0.9), 600))


@bed("ambient.domain.loop", -54)
def _(R, n):  # something very large breathing, a long way off
    breath = 0.65 + 0.35 * np.sin(np.linspace(0, 2 * np.pi * 4 * n / n_of(32), n)) * swell(R, n, 0.1, 0.4)
    return both(lambda s: lowpass(air("air_desert", n, s, 0.4, 0.9), 420)) * breath + 0.3 * both(lambda s: band(air("long_breath", n, s, 0.42, 1), 150, 1200)) * breath


@bed("ambient.kelp.loop", -55)
def _(R, n):  # the forest hangs in the void as if in water
    return both(lambda s: lowpass(air("water_basin", n, s, 0.3, 0.9), 480)) * swell(R, n, 0.15, 0.6) + 0.5 * both(lambda s: lowpass(air("water_shore", n, s, 0.4, 0.7), 300))


@bed("ambient.duskcap.loop", -56)
def _(R, n):  # close, damp and still, spores ticking down
    return both(lambda s: lowpass(air("air_forest", n, s, 0.5, 0.9), 700)) + 0.10 * both(lambda s: highpass(air("cave_melt", n, s, 0.7, 0.8), 1500)) * swell(R, n, 0.3, 0.8)


@bed("ambient.fen.loop", -54)
def _(R, n):  # thick air over slow pools
    return 0.8 * both(lambda s: lowpass(air("air_forest", n, s, 0.38, 0.9), 450)) + 0.35 * both(lambda s: lowpass(air("gurgle", n, s, 0.3, 0.6), 500)) * swell(R, n, 0.3, 1) + 0.25 * both(lambda s: band(air("long_breath", n, s, 0.35, 1), 150, 900)) * swell(R, n, 0.2, 1)


@bed("ambient.inverted.loop", -56)
def _(R, n):  # wind that runs backwards: it swells and is snatched up
    return both(lambda s: lowpass(air("air_window", n, s, 0.6, 0.3, True), 800)) + 0.12 * both(lambda s: air("sing_glass", n, s, 0.75, 0.6, True)) * swell(R, n, 0.25, 1)


@bed("ambient.grotto.loop", -55)
def _(R, n):  # water finding its way through rock
    return 0.7 * both(lambda s: lowpass(air("cave_sea", n, s, 0.4, 0.8), 600)) + 0.35 * both(lambda s: band(air("cave_drips", n, s, 0.7, 0.4), 500, 4000))


@bed("ambient.crystal_hollow.loop", -57)
def _(R, n):  # a closed room of crystal, ringing on
    return 0.6 * both(lambda s: air("sing_glass", n, s, 0.37, 0.95)) * swell(R, n, 0.2, 0.9) + 0.25 * both(lambda s: lowpass(air("bells_hand", n, s, 0.25, 0.9, True), 1800)) * swell(R, n, 0.3, 1) + 0.4 * both(lambda s: lowpass(air("cave_sea", n, s, 0.45, 0.7), 500))


@bed("ambient.lantern.loop", -56)
def _(R, n):  # small warm wings, everywhere and nowhere
    return 0.6 * both(lambda s: lowpass(air("air_forest", n, s, 0.6, 0.8), 900)) + 0.35 * both(lambda s: band(air("moth_wings", n, s, 0.7, 0.4), 200, 2200)) * swell(R, n, 0.6, 1)


@bed("ambient.heart_hollow.loop", -55)
def _(R, n):  # inside something that is alive
    return both(lambda s: lowpass(air("gongs", n, s, 0.4, 1), 240)) * swell(R, n, 0.2, 0.6) + 0.4 * both(lambda s: lowpass(air("water_basin", n, s, 0.22, 0.9), 380)) * swell(R, n, 0.2, 0.8)


@bed("ambient.breach.loop", -54)
def _(R, n):  # the draught that comes up out of the deep
    return both(lambda s: lowpass(air("cave_sea", n, s, 0.28, 0.7), 480)) * swell(R, n, 0.15, 0.7) + 0.6 * both(lambda s: lowpass(air("air_cold", n, s, 0.4, 0.8), 260)) * swell(R, n, 0.1, 0.8)


@bed("ambient.roost.loop", -51)
def _(R, n):  # hard, high wind with weather in it
    return both(lambda s: band(air("air_cold", n, s, 1.15, 0.45), 90, 1400)) * swell(R, n, 0.3, 0.8) + 0.5 * both(lambda s: band(air("air_window", n, s, 0.8, 0.3), 200, 1600)) * swell(R, n, 0.4, 1) + 0.45 * both(lambda s: lowpass(air("thunder_far", n, s, 0.6, 1), 220))


@bed("ambient.halo.loop", -57)
def _(R, n):  # thin still air, and the ring of bells after the bells have stopped
    return 0.5 * both(lambda s: band(air("air_cold", n, s, 1.0, 0.95), 200, 1200)) + 0.4 * both(lambda s: air("bowl_mid", n, s, 0.5, 1)) * swell(R, n, 0.2, 1) + 0.25 * both(lambda s: air("bowl_high", n, s, 0.5, 1)) * swell(R, n, 0.25, 1)


@bed("ambient.cradle.loop", -56)
def _(R, n):  # wind softened by nests
    return both(lambda s: lowpass(air("air_grass", n, s, 0.6, 0.9), 700)) * swell(R, n, 0.2, 0.7) + 0.4 * both(lambda s: lowpass(air("air_leaves", n, s, 0.45, 0.9), 900)) * swell(R, n, 0.3, 1)


@bed("ambient.shoals.loop", -56)
def _(R, n):  # air rolling in over cloud, as slow as surf
    return both(lambda s: lowpass(air("water_shore", n, s, 0.35, 0.2), 700)) + 0.4 * both(lambda s: lowpass(air("air_desert", n, s, 0.6, 0.9), 500)) * swell(R, n, 0.15, 0.8)


@bed("weather.storm.loop", -47)
def _(R, n):  # a gale with thunder rolling through it
    return both(lambda s: band(air("air_desert", n, s, 0.6, 0.6), 60, 900)) * swell(R, n, 0.35, 0.9) + 0.8 * both(lambda s: lowpass(air("thunder_far", n, s, 0.55, 0.7), 260)) + 0.3 * both(lambda s: band(air("air_window", n, s, 0.9, 0.7), 300, 2500)) * swell(R, n, 0.4, 1)


# ---- far-off sounds --------------------------------------------

def far(R, x, secs=2.2, wet=0.9, dark=1400, dull=2600):
    """Across a great open space: dulled by the distance, and answered."""
    return space(R, lowpass(x, dull, 1), secs, wet, dark)


def cave(R, x, secs=1.6, wet=0.7, dark=3500):
    return space(R, x, secs, wet, dark)


def rec(name, at=0.0, dur=None, pitch=1.0, back=False, fade=(0.008, 0.06)):
    """sound_samples.rec, stopping where the recording does."""
    left = len(sound_samples.recording(name)) / SR - at
    if left < 0.15:
        raise ValueError(f"{name} ends before {at} s")
    return sound_samples.rec(name, at, left if dur is None else min(dur, left), pitch, back, fade)


def pick(v, *of):
    return of[v % len(of)]


WYRMS = "endoverhaul:entity.wyrm.ambient"


@sound("ambient.wastes.additions", -41, 6, "The Wastes stir", also=[("endoverhaul:entity.the_first.ambient", 0.12, 0.5)])
def _(R, v):
    if v < 3:  # a few stones let go somewhere
        return far(R, mix(*[(hit(pick(v + i, "stones_a", "rocks", "stone_taps"), int(R.integers(20)), 0.3, R.uniform(0.65, 0.9)), t, g) for i, (t, g) in enumerate(((0, 1), (0.28, 0.7), (0.5, 0.45), (0.66, 0.3), (0.78, 0.2)))]), 2.2, 0.5, 2000, 3800)
    if v < 5:  # sand on the move
        return far(R, shape(highpass(unit(raw("air_grass")[n_of(2 + 7 * (v - 3)) :][: n_of(3)]), 600), [(0, 0), (0.45, 1), (1, 0)]), 1.2, 0.4)
    return far(R, shape(rec("blown_bottle", 0.2, 3.0, 0.4), [(0, 0), (0.4, 1), (1, 0)]))  # wind over a hole in the rock


@sound("ambient.obsidian.additions", -42, 5, "Obsidian creaks")
def _(R, v):  # black glass cooling, and giving
    if v < 3:
        return far(R, rec("ice_b", 0.2 + 1.1 * v, 1.3, pick(v, 0.55, 0.45, 0.62)), 2.5)
    return far(R, mix((hit("ice_a", v, 0.6, 0.6), 0), (shape(rec("wet_glass", 0.3 + v % 2, 1.6, 0.32), [(0, 0), (0.2, 1), (1, 0)]), 0.1, 0.4)), 2.8)


@sound("ambient.ribbons.additions", -42, 5, "Wind moans through the arches")
def _(R, v):
    if v < 3:
        return far(R, shape(rec("blown_bottle", pick(v, 0.1, 0.9, 0.4), 2.6, [(0, pick(v, 0.5, 0.6, 0.72)), (0.5, pick(v, 0.56, 0.55, 0.8)), (1, pick(v, 0.48, 0.5, 0.66))]), [(0, 0), (0.35, 1), (0.6, 0.7), (1, 0)]))
    return far(R, shape(rec("stones_a", 0.0, 0.9, pick(v, 0.5, 0.6)), [(0, 1), (1, 0)]))


@sound("ambient.margin.additions", -42, 5, "The well stirs", also=[("endoverhaul:entity.the_first.ambient", 0.1, 0.55)])
def _(R, v):
    if v < 2:  # voices, under the stone and the wrong way round
        return cave(R, lowpass(shape(rec(pick(v, "murmur_a", "murmur_b"), 0.0, 1.6, 0.6, back=True), [(0, 0), (0.6, 1), (1, 0)]), 900), 2.5, 1.0, 900)
    if v < 4:  # a ring that rises instead of dying
        return far(R, shape(rec("bowl_low", 0.0, 5.0, pick(v, 0.9, 1.1), back=True), [(0, 0), (0.9, 1), (1, 0)]), 2)
    return cave(R, shape(rec("big_gurgle", 0.5, 2.2, 0.4), [(0, 0), (0.3, 1), (1, 0)]), 2.2, 0.9, 800)


@sound("ambient.shelf.additions", -41, 6, "Crystals ring")
def _(R, v):
    if v < 4:
        return far(R, rec(pick(v, "glass_a", "glass_b", "glass_c", "water_glass"), 0.0, 2.4, pick(v, 0.6, 0.5, 0.75, 0.55), fade=(0.004, 1.2)), 2.5, 0.8, 3000, 5000)
    return far(R, shape(rec("sing_glass", 3 + 6 * (v - 4), 3.5, pick(v, 0.7, 0.55)), [(0, 0), (0.5, 1), (1, 0)]), 2, 0.6, 3000, 4000)


@sound("ambient.domain.additions", -40, 6, "The grove stirs", also=[("endoverhaul:entity.cluster_dragon.flap", 0.15, 0.6)])
def _(R, v):
    if v < 2:  # a limb taking the wind
        return far(R, shape(rec("bough", 0.3 + 2.0 * v, 2.0, pick(v, 0.5, 0.6)), [(0, 0.3), (0.3, 1), (1, 0)]), 1.4, 0.5)
    if v < 4:  # hollow stems knocking
        return far(R, mix(*[(hit("bamboo_chimes", int(R.integers(40)), 0.5, R.uniform(0.38, 0.55)), t, g) for t, g in ((0, 1), (R.uniform(0.3, 0.5), 0.6), (R.uniform(0.8, 1.2), 0.4))]), 1.6, 0.5)
    if v == 4:  # chains, far up
        return far(R, shape(rec("chain_up", 0, 0.7, 0.42), [(0, 0.4), (0.4, 1), (1, 0)]), 2.4)
    return far(R, shape(rec("long_breath", 0.3, 2.0, 0.45), [(0, 0), (0.4, 1), (1, 0)]), 1.2, 0.4)


@sound("ambient.kelp.additions", -40, 6, "Tendrils sway")
def _(R, v):
    if v < 3:
        return lowpass(cave(R, rec(pick(v, "bubble_a", "bubble_b", "big_gurgle"), 0.05, pick(v, 0.9, 0.7, 1.4), pick(v, 0.42, 0.36, 0.45)), 1.2, 0.5, 900), 1400)
    if v < 5:  # fronds sliding past each other
        return space(R, shape(lowpass(unit(raw("air_grass")[n_of(3 + 5 * (v - 3)) :][: n_of(2.6)]), 1600), [(0, 0), (0.4, 1), (0.6, 0.6), (1, 0)]), 0.8, 0.3)
    return lowpass(cave(R, shape(rec("creak_a", 1.0, 1.4, 0.4), [(0, 0), (0.4, 1), (1, 0)]), 1.4, 0.6, 900), 1200)


@sound("ambient.duskcap.additions", -42, 6, "Spores drift")
def _(R, v):
    if v < 2:  # a cap lets its spores go
        return space(R, lowpass(shape(rec(pick(v, "spray_a", "spray_b"), 0.0, 0.4, 0.45), [(0, 0.2), (0.15, 1), (1, 0)]), 1800), 0.8, 0.3)
    if v < 4:  # a stalk leaning
        return space(R, lowpass(shape(rec("tree_creak", pick(v, 2.0, 7.0), 1.6, 0.6), [(0, 0), (0.4, 1), (1, 0)]), 1500), 1, 0.4)
    return cave(R, lowpass(rec("plop", 0.0, 0.35, pick(v, 0.8, 0.65)), 2200), 1.1, 0.5)


@sound("ambient.fen.additions", -39, 6, "A pool bubbles")
def _(R, v):
    if v < 4:
        x = [(rec(pick(int(R.integers(2)), "bubble_a", "bubble_b"), 0.05, 0.6, R.uniform(0.32, 0.6)), t, g) for t, g in ((0, 1), (R.uniform(0.4, 0.7), 0.7), (R.uniform(0.9, 1.5), 0.45))]
        return lowpass(space(R, mix(*x[: 1 + v % 3]), 0.9, 0.3), 1800)
    return space(R, lowpass(shape(rec("groan", 0.2, 1.4, pick(v, 0.4, 0.5)), [(0, 0), (0.4, 1), (1, 0)]), 700), 1.4, 0.6)


@sound("ambient.inverted.additions", -42, 5, "Stones fall upward")
def _(R, v):  # everything here goes the wrong way
    if v < 3:
        return space(R, far(R, hits(R, pick(v, "stones_a", "rocks", "stone_taps"), 5, 0.16, 0.25, 0.8, 1.15), 1.6, 0.5, 2000, 3800)[::-1], 0.8, 0.3)
    return far(R, rec(pick(v, "glass_a", "glass_b"), 0.0, 2.2, 0.55, fade=(0.004, 0.8)), 2)[::-1]


@sound("ambient.grotto.additions", -38, 6, "Water drips")
def _(R, v):
    if v < 5:
        return cave(R, mix(*[(rec("plop", 0.0, 0.3, R.uniform(1.1, 1.9)), t, g) for t, g in ((0, 1), (R.uniform(0.35, 0.9), 0.5))][: 1 + v % 2]), 2.2, 0.8)
    return cave(R, shape(rec("gurgle_pour", 0.4, 1.4, 0.5), [(0, 0), (0.4, 1), (1, 0)]), 2.2, 0.8, 1500)


@sound("ambient.crystal_hollow.additions", -40, 6, "Crystals chime")
def _(R, v):
    if v < 3:
        return cave(R, rec("crystal_bell", 0.0, 4.0, pick(v, 0.5, 0.67, 0.4), fade=(0.004, 2)), 2.5, 0.6, 5000)
    return cave(R, rec(pick(v, "chime_deep", "chime_one", "tiny_chimes_a"), 0.0, 1.4, pick(v, 0.6, 0.55, 0.6), fade=(0.004, 0.7)), 2.5, 0.6, 5000)


@sound("ambient.lantern.additions", -41, 5, "Wings flutter")
def _(R, v):
    if v < 3:
        return cave(R, lowpass(shape(rec("moth_wings", 0.2 + 0.5 * v, 0.9, pick(v, 0.8, 0.65, 0.95)), [(0, 0), (0.3, 1), (0.5, 0.4), (0.7, 0.9), (1, 0)]), 2600), 1.4, 0.5)
    return cave(R, rec(pick(v, "chime_one", "water_glass"), 0.0, 1.6, pick(v, 0.75, 0.9), fade=(0.004, 1)), 1.8, 0.6, 3000)


@sound("ambient.heart_hollow.additions", -39, 4, "The hollow settles")
def _(R, v):
    if v < 2:
        return cave(R, lowpass(shape(rec("creak_b", 0.3 + 1.2 * v, 1.2, 0.38), [(0, 0), (0.3, 1), (1, 0)]), 900), 1.8, 0.7, 900)
    return cave(R, lowpass(shape(rec(pick(v, "groan", "gut_roar"), 0.1, 1.2, 0.33), [(0, 0), (0.4, 1), (1, 0)]), 500), 2, 0.8, 600)


@sound("ambient.breach.additions", -38, 5, "The breach breathes")
def _(R, v):
    if v < 2:
        return far(R, shape(rec("whoosh_long", 0.0, 1.6, pick(v, 0.35, 0.28)), [(0, 0), (0.6, 1), (1, 0)]), 3, 0.8, 700, 900)
    if v < 4:
        return cave(R, mix((hit("stones_b", v, 0.5, 0.7), 0), (hit("stones_c", v, 0.5, 0.6), R.uniform(0.5, 0.8), 0.5), (hit("stones_c", v + 1, 0.5, 0.5), R.uniform(1.3, 1.8), 0.25)), 3, 0.9, 1200)
    return far(R, shape(rec("blown_bottle", 0.5, 2.6, 0.25), [(0, 0), (0.5, 1), (1, 0)]), 3, 0.8, 600)


@sound("ambient.roost.additions", -39, 5, "Wind tears at the pillars", also=[("endoverhaul:entity.sky_dragon.flap", 0.2, 0.6), ("endoverhaul:entity.cluster_dragon.roar", 0.06, 0.6)])
def _(R, v):
    if v < 3:
        return far(R, shape(unit(raw(pick(v, "thunder_far", "thunder_roll", "thunder_low"))[n_of(3) :][: n_of(5)]), [(0, 0), (0.3, 1), (1, 0)]), 2, 0.5, 500, 500)
    return space(R, shape(band(unit(raw("air_window")[n_of(1 + 6 * (v - 3)) :][: n_of(3.5)]), 200, 1800), [(0, 0), (0.45, 1), (1, 0)]), 1, 0.3)


@sound("ambient.halo.additions", -42, 6, "The Halo rings")
def _(R, v):
    if v < 4:
        return far(R, rec(pick(v, "bowl_mid", "bowl_high", "bowl_hit", "crystal_bell"), 0.0, 4.5, pick(v, 0.75, 0.6, 0.8, 0.45), fade=(0.03, 2.5)), 3, 0.7, 4000, 5000)
    return far(R, shape(rec(pick(v, "bowl_mid", "bowl_high"), 0.0, 4.0, 0.7, back=True), [(0, 0), (0.85, 1), (1, 0)]), 2.5, 0.6, 3500, 4000)


@sound("ambient.cradle.additions", -41, 5, "Wyrms shift in their nests", also=[(WYRMS, 0.12, 1.5), ("endoverhaul:entity.wyrm_shadow.flap", 0.2, 0.7)])
def _(R, v):
    if v < 3:  # twigs under a turning weight
        return far(R, shape(rec("bough", pick(v, 1.0, 4.0, 6.0), 1.4, 0.8), [(0, 0.3), (0.4, 1), (1, 0)]), 1, 0.3)
    return far(R, lowpass(shape(rec("pigeon_wings", 0.3 + 1.4 * (v - 3), 1.2, 0.55), [(0, 0), (0.3, 1), (1, 0)]), 1600), 1.2, 0.4)


@sound("ambient.shoals.additions", -42, 5, "Air sighs over the shoals", also=[("endoverhaul:entity.sky_dragon.flap", 0.08, 0.5)])
def _(R, v):
    if v < 3:
        return space(R, shape(lowpass(unit(raw("water_shore")[n_of(2 + 6 * v) :][: n_of(4.5)]), 1100), [(0, 0), (0.45, 1), (1, 0)]), 1.2, 0.3)
    return far(R, shape(rec("sing_glass", 2 + 7 * (v - 3), 3.0, 0.42), [(0, 0), (0.5, 1), (1, 0)]), 2.5, 0.7, 2500)


@sound("ambient.eyrie.additions", -38, 4, "The Eyrie stirs", also=[("endoverhaul:entity.cluster_dragon.growl", 0.08, 0.6), ("endoverhaul:entity.cluster_dragon.flap", 0.25, 0.7)])
def _(R, v):
    if v < 3:  # great chains taking the strain
        return far(R, mix((shape(rec(pick(v, "chain_up", "chain_down", "chain_drop"), 0, 0.7, 0.45), [(0, 0.5), (0.3, 1), (1, 0)]), 0), (shape(rec("metal_creak", 0.3 + 0.6 * v, 1.2, 0.45), [(0, 0), (0.4, 1), (1, 0)]), 0.3, 0.5)), 2.2)
    return far(R, rec("bowl_low", 0.0, 5.0, 0.8, fade=(0.05, 2.5)), 2.5)


# Moods: a thing you may have heard, when you have stood in the dark a while.

@sound("ambient.domain.mood", -26, 3, "Something is near")
def _(R, v):
    return far(R, shape(rec(pick(v, "tube_roar", "low_growl", "beast_roar"), 0.0, 1.5, pick(v, 0.33, 0.3, 0.28)), [(0, 0), (0.4, 1), (1, 0)]), 3.5, 0.9, 600, 700)


@sound("ambient.margin.mood", -28, 3, "Something is near")
def _(R, v):
    return cave(R, lowpass(shape(rec(pick(v, "whispers", "murmur_a", "slow_voice"), 0.1, 1.7, 0.45, back=True), [(0, 0), (0.7, 1), (1, 0)]), 1400), 3, 1.0, 1200)


@sound("ambient.wastes.mood", -28, 3, "Something is near")
def _(R, v):
    return far(R, shape(rec(pick(v, "wolf", "blown_bottle", "howler"), 0.3, 2.0, pick(v, 0.33, 0.3, 0.3)), [(0, 0), (0.5, 1), (1, 0)]), 4, 1.0, 700, 900)


@sound("ambient.shelf.mood", -29, 3, "Something is near")
def _(R, v):
    return far(R, shape(rec(pick(v, "bowed_glass", "wet_glass", "piano_rise"), 0.2, 2.0, pick(v, 0.35, 0.3, 0.45)), [(0, 0), (0.6, 1), (1, 0)]), 3.5, 0.9, 1800, 2200)


@sound("ambient.kelp.mood", -27, 3, "Something is near")
def _(R, v):
    return lowpass(far(R, shape(rec(pick(v, "cow_a", "creak_b", "owl"), 0.0, 1.4, pick(v, 0.28, 0.25, 0.26)), [(0, 0), (0.4, 1), (1, 0)]), 3.5, 0.9, 500, 700), 900)


@sound("ambient.cave.mood", -26, 4, "Something is near")
def _(R, v):
    return cave(R, lowpass(shape(rec(pick(v, "metal_creak", "gongs", "rock_scrape", "long_scream"), pick(v, 0.4, 1.0, 0.0, 1.0), pick(v, 1.6, 2.5, 1.5, 1.8), pick(v, 0.3, 0.45, 0.35, 0.25)), [(0, 0), (0.5, 1), (1, 0)]), 1100), 4, 1.0, 900)


@sound("ambient.sky.mood", -29, 3, "Something flies overhead", also=[("endoverhaul:entity.sky_dragon.growl", 0.12, 0.5)])
def _(R, v):
    return far(R, mix(*[(lowpass(shape(rec("whoosh_long", 0.0, 1.2, 0.5), [(0, 0), (0.5, 1), (1, 0)]), 700), 1.5 * i, g) for i, g in enumerate((0.5, 1, 0.6)[: 2 + v % 2])]), 2.5, 0.6, 500, 700)


# ---- weather ---------------------------------------------------

@sound("weather.storm.rumble", -30, 5, "Thunder rolls")
def _(R, v):
    x = unit(raw(pick(v, "thunder_far", "thunder_roll", "thunder_low", "thunder_far", "thunder_roll"))[n_of(pick(v, 1, 2, 2, 12, 10)) :][: n_of(6)])
    return far(R, shape(x, [(0, 0), (0.12, 1), (0.5, 0.6), (1, 0)]), 2.5, 0.5, 500, 700)


@sound("weather.hush.onset", -32, 2, "The air goes still")
def _(R, v):  # the wind is drawn in and shut off
    x = shape(unit(raw("air_window")[n_of(1 + 5 * v) :][: n_of(2.6)]), [(0, 0), (0.8, 1), (0.88, 0), (1, 0)])
    return mix((lowpass(x, 900), 0), (space(R, lowpass(rec("pipe_thump", 0, 0.4, 0.4), 300), 1.5, 0.8, 300), 2.2, 0.8))


@sound("weather.ember.crackle", -33, 6, "Embers crackle")
def _(R, v):
    return shape(highpass(rec("fire_camp", 0.4 + 0.75 * v, 0.7, 1.25), 700), [(0, 1), (0.6, 0.7), (1, 0)])


@sound("weather.swarm.chime", -38, 6, "Motes chime")
def _(R, v):
    return space(R, hit("chime_run", 3 + 4 * v, 0.8, pick(v, 1.0, 1.12, 0.9, 1.25, 1.05, 0.95), (0.003, 0.5)), 1.2, 0.4, 6000)


@sound("heart_hollow.beat", -22, 3, "The hollow's heart beats")
def _(R, v):  # lub, dub
    skin = lambda p: lowpass(rec("pipe_thump", 0, 0.45, p), 220)
    wet = lambda p: lowpass(rec("slime", 0.05, 0.3, p), 600)
    return cave(R, mix((skin(0.42), 0, 1), (wet(0.4), 0.01, 0.15), (skin(0.36), 0.32 + 0.01 * v, 0.75), (wet(0.34), 0.34, 0.1)), 1.2, 0.35, 400)


# ----------------------------------------------------------------

def tidy(x, low=28):
    """Clean ends, no silence, nothing below hearing. x: channels by samples."""
    x = np.stack([lowpass(highpass(c - c.mean(), low), 16000, 3) for c in np.atleast_2d(x)])
    a = np.abs(x).max(axis=0)
    big = np.flatnonzero(a > a.max() * 0.004)
    x = x[:, max(0, big[0] - 40) : big[-1] + 1]
    a, b = min(x.shape[1], 60), min(x.shape[1], n_of(0.05))
    x[:, :a] *= np.linspace(0, 1, a)
    x[:, -b:] *= np.linspace(1, 0, b)
    return x


def carry(x):
    """Average level in dB as the ear weighs it (A-weighting): how much of a long quiet sound carries on any speaker."""
    f = np.maximum(np.fft.rfftfreq(len(x), 1 / SR), 1)
    a = 1.259 * 12194**2 * f**4 / ((f**2 + 20.6**2) * np.sqrt((f**2 + 107.7**2) * (f**2 + 737.9**2)) * (f**2 + 12194**2))
    return 10 * np.log10((np.abs(np.fft.rfft(x) * a) ** 2).sum() * 2 / len(x) ** 2 + 1e-14)


def level(x, target, measure=loudness):
    """To the target level (its louder channel); a peak over full scale is rounded off."""
    for _ in range(3):
        x = x * 10 ** ((target - max(measure(c) for c in x)) / 20)
        over = np.abs(x) > 0.7
        x[over] = np.sign(x[over]) * (0.7 + 0.25 * np.tanh((np.abs(x[over]) - 0.7) / 0.25))
    return x


def write(path, x, quality):
    path.parent.mkdir(parents=True, exist_ok=True)
    pcm = (np.clip(x, -1, 1).T * 32767).astype("<i2").tobytes()
    subprocess.run(["ffmpeg", "-y", "-v", "error", "-f", "s16le", "-ar", str(SR), "-ac", str(len(x)), "-i", "-", "-map_metadata", "-1",
                    "-fflags", "+bitexact", "-flags:a", "+bitexact", "-c:a", "libvorbis", "-q:a", str(quality), str(path)], input=pcm, check=True)


def stem(name, take=None):
    """ambient.wastes.additions, take 0 -> ambient/wastes/additions1"""
    return name.replace(".", "/") + ("" if take is None else str(take + 1))


def quiet(db):
    return HEADROOM if db < -28 else 0


def render(job):
    name, take = job
    R = np.random.default_rng(zlib.crc32(f"{name}/{take}".encode()))
    if take is None:
        db, secs, fn = BEDS[name]
        n, fade = n_of(secs), n_of(4)
        x = loop(np.stack([highpass(c, 32) for c in fn(R, n + fade)]), n, fade)
        x = level(x, db + quiet(db), carry)
        write(ASSETS / "sounds" / f"{stem(name)}.ogg", x, 2)
    else:
        db, _, _, _, stereo, _, fn = SOUNDS[name]
        x = level(tidy(fn(R, take)), db + quiet(db))
        write(ASSETS / "sounds" / f"{stem(name, take)}.ogg", x, 3)
    return name, take, x.shape[1] / SR, max((carry if take is None else loudness)(c) for c in x) - quiet(db), float(np.abs(x).max())


def main():
    dry = "--dry" in sys.argv
    only = [a for a in sys.argv[1:] if a != "--dry"]
    want = lambda n: not only or any(n.startswith(o) for o in only)
    jobs = [(n, None) for n in BEDS if want(n)] + [(n, t) for n, s in SOUNDS.items() for t in range(s[1]) if want(n)]
    with ProcessPoolExecutor() as pool:
        done = list(pool.map(render, jobs))
    for name in dict.fromkeys(n for n, _ in jobs):
        d = [r for r in done if r[0] == name]
        print(f"{name:36s} {len(d)}  {min(r[2] for r in d):5.2f}-{max(r[2] for r in d):5.2f} s  {np.mean([r[3] for r in d]):6.1f} dB  peak {max(r[4] for r in d):.2f}")
    if dry:
        return

    book, words = ASSETS / "sounds.json", ASSETS / "lang/en_us.json"
    sounds, lang = json.loads(book.read_text()), json.loads(words.read_text())

    def entry(file, db, **more):
        o = {"name": f"endoverhaul:{file}", **more}
        if quiet(db):
            o["volume"] = round(10 ** (-quiet(db) / 20), 3)
        return o if len(o) > 1 else o["name"]

    for name, (db, _, _) in BEDS.items():
        sounds[name] = {"sounds": [entry(stem(name), db, stream=True)]}
    for name, (db, takes, sub, also, _, weight, _) in SOUNDS.items():
        key = f"subtitles.endoverhaul.{name}"
        sounds[name] = {"subtitle": key, "sounds": [entry(stem(name, t), db, **({"weight": weight} if weight > 1 else {})) for t in range(takes)]
                        + [{"name": n, "type": "event", "volume": v, "pitch": p} for n, v, p in also]}
        lang[key] = sub
    book.write_text(json.dumps(sounds, indent=2, ensure_ascii=False) + "\n")
    words.write_text(json.dumps(lang, indent=2, ensure_ascii=False) + "\n")


if __name__ == "__main__":
    main()
