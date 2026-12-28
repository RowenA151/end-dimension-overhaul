#!/usr/bin/env python3
"""The sounds of the End itself: each biome's bed and far-off sounds, its weather, and what its gates, wells, altars,
vaults, chains and items do.

Every one is built from the public-domain recordings in scripts/sound-sources (who made them: CREDITS.md there), cut,
slowed, layered and reversed; nothing is a synthesized tone. Creatures have their own script (mob-sounds.py), and so do
blocks being broken and walked on (block-sounds.py).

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


@bed("ambient.moult.loop", -54)
def _(R, n):  # wind in a hundred hung skins: it goes over them, and they stir after it
    wind = swell(R, n, 0.2, 0.75)
    return both(lambda s: band(air("air_window", n, s, 0.7, 0.4), 120, 900)) * wind + 0.5 * both(lambda s: band(air("air_leaves", n, s, 0.38, 0.8), 300, 2600)) * wind ** 2 + 0.16 * both(lambda s: lowpass(air("blown_bottle", n, s, 0.3, 0.9), 420)) * swell(R, n, 0.15, 1)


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


@sound("ambient.grotto.additions", -38, 6, "Drops echo")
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


@sound("ambient.moult.additions", -40, 6, "Shed skins stir", also=[("endoverhaul:entity.sky_dragon.flap", 0.12, 0.6)])
def _(R, v):
    if v < 3:  # a sheet fills, holds and lets go
        return far(R, shape(mix((rec("velvet_bag", 0.2 + 0.7 * v, 1.0, 0.5), 0, 1), (rec("cloth_rip", 0.7 + 0.5 * v, 0.6, 0.36), 0.5, 0.3)), [(0, 0), (0.35, 1), (1, 0)]), 1.4, 0.45, 1500)
    if v < 5:  # the draught down the hollow hide
        return far(R, shape(rec("blown_bottle", 0.4 + 0.6 * (v - 3), 3.0, pick(v - 3, 0.34, 0.29)), [(0, 0), (0.5, 1), (1, 0)]), 3, 0.8, 900, 1200)
    return far(R, hits(R, "leaf_crush", 7, 0.12, 0.3, 0.55), 1.2, 0.4)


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


@sound("weather.starfall.fall", -17, 4, "A star falls")
def _(R, v):  # glass singing lower and lower as it comes, and the air it tears
    p = pick(v, 1.0, 1.1, 0.92, 1.05)
    sing = shape(rec("sing_glass", 0.3 + 0.4 * v, 3.4, [(0, 1.7 * p), (1, 0.75 * p)], fade=(0.3, 0.6)), [(0, 0), (0.55, 0.8), (0.85, 1), (1, 0)])
    wind = shape(unit(raw("air_window")[n_of(2 + 3 * v) :][: n_of(3.4)]), [(0, 0), (0.8, 1), (1, 0)])
    return far(R, mix((sing, 0, 0.8), (highpass(wind, 300), 0, 0.35), (rec("tiny_chimes_a", 0.0, 2.5, 1.3 * p, fade=(0.4, 1.2)), 0.6, 0.25)), 2.4, 0.6, 3500, 6500)


@sound("weather.starfall.land", -12, 3, "A star comes down")
def _(R, v):  # a stone from a long way up, and the ring it was struck to
    return mix((lowpass(rec("pipe_thump", 0, 0.45, 0.5 + 0.05 * v), 400), 0, 1), (knock("rocks", v, 0.35, 0.7), 0, 0.6), (scatter(R, "stones_a", 5, 0.09, 0.15, 0.9), 0.12, 0.35),
               (ring(R, [("crystal_bell", 0.8 + 0.06 * v, 0, 0.7), ("glass_b", 1.2 + 0.09 * v, 0.03, 0.5)], 2.4, 0.7, 7000), 0.02, 0.7))


@sound("weather.starfall.burn", -20, 5, "A fallen star rings")
def _(R, v):
    p = pick(v, 1.0, 1.125, 0.9, 1.25, 1.05)
    return ring(R, [("crystal_bell", 1.3 * p, 0, 0.5), ("tiny_chimes_b", 1.1 * p, 0.12, 0.35)], 2.0, 0.7, 8000)


@sound("weather.starfall.drown", -17, 2, "The tears swallow a star")
def _(R, v):
    return mix((hit(pick(v, "splash_a", "splash_b"), 0, 0.9, 0.7), 0, 0.8), (shape(highpass(rec("hiss", 0.1, 1.2, 0.8), 500), [(0, 0.3), (0.2, 1), (1, 0)]), 0.15, 0.35),
               (ring(R, [("glass_b", 0.8, 0, 1)], 1.6, 0.6, 2500), 0.05, 0.4))


@sound("weather.starfall.take", -17, 3, "A star is taken")
def _(R, v):
    p = pick(v, 1.0, 1.125, 1.25)
    return ring(R, [("glass_a", 1.2 * p, 0, 0.6), ("glass_a", 1.5 * p, 0.09, 0.6), ("crystal_bell", 1.8 * p, 0.18, 0.7)], 1.8, 0.5, 9000)


@sound("heart_hollow.beat", -22, 3, "The hollow's heart beats")
def _(R, v):  # lub, dub
    skin = lambda p: lowpass(rec("pipe_thump", 0, 0.45, p), 220)
    wet = lambda p: lowpass(rec("slime", 0.05, 0.3, p), 600)
    return cave(R, mix((skin(0.42), 0, 1), (wet(0.4), 0.01, 0.15), (skin(0.36), 0.32 + 0.01 * v, 0.75), (wet(0.34), 0.34, 0.1)), 1.2, 0.35, 400)


# ---- things and places -----------------------------------------
# What the End's devices, gates, wells and items do. Loudness as vanilla's own: a chime or a click -20, a gate -14.

def knock(name, i, secs, pitch):
    """The i-th separate knock of a recording, untouched: taking the hiss out, as sound_samples.hit does, turns a dry
    knock wet."""
    at = sound_samples.onsets(name)
    x = raw(name)[max(0, n_of(at[i % len(at)]) - 64) :][: n_of(secs * pitch)]
    if pitch > 1:
        x = lowpass(x, 0.45 * SR / pitch)
    x = np.interp(np.arange(0, len(x) - 1, pitch), np.arange(len(x)), x)
    fall = min(len(x) // 2, n_of(0.08))
    x[:48] *= np.linspace(0, 1, 48)
    x[-fall:] *= np.linspace(1, 0, fall) ** 1.5
    return x / (np.abs(x).max() + 1e-9)


def scatter(R, name, count, gap, secs, pitch):
    """Several knocks one after the other, never quite even and slowing."""
    parts, t = [], 0.0
    for _ in range(count):
        parts.append((knock(name, int(R.integers(1000)), secs, pitch * R.uniform(0.92, 1.08)), t, R.uniform(0.5, 1)))
        t += gap * R.uniform(0.65, 1.35)
        gap *= 1.15
    return mix(*parts)


def ring(R, notes, secs=1.4, wet=0.5, dark=6000):
    """Notes over one another, each as (recording, pitch, delay, gain), ringing on in a small stone room."""
    return space(R, mix(*[(rec(n, 0.0, 2.2 * p, p, fade=(0.002, 1.2)), t, g) for n, p, t, g in notes]), secs, wet, dark)


def core(name, secs, pitch=1.0, back=False, fade=(0.03, 0.2)):
    """The secs (as heard) of a recording round its loudest moment: a gust without its long run-up."""
    x = np.abs(sound_samples.recording(name))
    want = min(secs * pitch, len(x) / SR)
    loudest = np.argmax(np.convolve(x, np.ones(n_of(0.05)), "same")) / SR
    return rec(name, min(max(0, loudest - 0.4 * want), len(x) / SR - want), want, pitch, back, fade)


def slip(R, v, secs=0.55, low=1.0):
    """Something leaves one place and is in another: air drawn in backwards, a snap of cloth, a hollow after."""
    return mix((core("swoosh", 0.6, 0.9 * low, back=True, fade=(0.1, 0.01)), 0, 0.8), (hit("cloth_rip", 3 * v, 0.14, 0.7 * low), secs * 0.55, 0.45),
               (lowpass(rec("blown_bottle", 0.3 + 0.3 * v, 0.5, 0.7 * low, fade=(0.01, 0.35)), 900), secs * 0.6, 0.7))


@sound("block.crystal.ring", -20, 4, "Crystal rings")
def _(R, v):
    return ring(R, [("glass_a", pick(v, 1.5, 1.7, 1.35, 1.6), 0, 0.8), ("tiny_chimes_b", 1.0 + 0.05 * v, 0.03, 0.3)])


@sound("block.crystal.hum", -21, 3, "Crystal hums")
def _(R, v):
    return space(R, shape(rec("sing_glass", 0.3 + 1.0 * v, 1.6, pick(v, 0.8, 0.9, 0.72)), [(0, 0), (0.25, 1), (1, 0)]), 1.2, 0.4, 5000)


@sound("block.crystal.note", -20, 1, "A great crystal rings")
def _(R, v):  # one take, so that a note's height is its pitch and nothing else; the bowl is tuned to the glass
    return space(R, mix((rec("glass_b", 0.0, 3.6, fade=(0.002, 1.5)), 0, 0.8), (rec("bowl_mid", 0.0, 3.6, 438.6 / 663.3, fade=(0.02, 2.2)), 0, 0.5),
                        (rec("glass_b", 0.0, 1.8, 2, fade=(0.002, 1.2)), 0.02, 0.2)), 2.2, 0.5, 7000)


@sound("sky.star", -20, 4, "A star answers")
def _(R, v):  # one clear note, very far and very near
    p = pick(v, 1.0, 1.125, 1.25, 0.9)
    return ring(R, [("crystal_bell", 1.3 * p, 0, 0.6), ("glass_b", 2.0 * p, 0.05, 0.4)], 2.4, 0.9, 9000)


@sound("sky.catch", -18, 2, "The Veil catches you")
def _(R, v):  # the fall is taken out of the air
    return mix((rec("whoosh_long", 0.2, 1.4, 0.7, back=True, fade=(0.3, 0.2)), 0, 0.6), (shape(rec("sing_glass", 1.0 + v, 1.6, 0.6), [(0, 0), (0.4, 1), (1, 0)]), 0.3, 0.7))


@sound("sky.gust", -22, 3, "Wind lifts")
def _(R, v):
    return shape(highpass(core("swish_c", 0.9, 0.55 + 0.08 * v), 120), [(0, 0), (0.35, 1), (1, 0)])


@sound("block.hoard_crystal.form", -16, 1, "Hoard Crystal sets")
def _(R, v):  # it draws in and closes
    return mix((hits(R, "ice_a", 9, 0.09, 0.14, 0.8, 0.85), 0, 0.6), (ring(R, [("crystal_bell", 0.9, 0, 0.8), ("glass_c", 1.3, 0.03, 0.5)]), 0.62, 0.9))


@sound("item.gravity_crystal.turn", -18, 2, "Gravity lets go")
def _(R, v):  # up is somewhere else
    return mix((rec("bowl_hit", 0, 1.2, [(0, 0.7), (1, 1.5)], fade=(0.01, 0.4)), 0, 0.7), (core("swoosh", 0.6, 0.7, back=True), 0.1, 0.4))


@sound("item.gravity_crystal.release", -18, 2, "Gravity returns")
def _(R, v):
    return mix((rec("bowl_hit", 0, 1.2, [(0, 1.4), (1, 0.65)], fade=(0.01, 0.4)), 0, 0.7), (core("swoosh", 0.6, 0.6), 0.1, 0.4))


@sound("item.drifting_eye.fly", -20, 3, "Drifting Eye flies")
def _(R, v):
    return mix((core("swish_a", 0.4, 0.7 + 0.06 * v), 0, 0.7), (hit("wet_glass", v, 0.4, 0.9), 0.02, 0.35), (hit("whispers", v, 0.5, 0.8, (0.05, 0.3)), 0.1, 0.25))


@sound("item.void_mote.release", -21, 3, "Void Mote slips free")
def _(R, v):
    return ring(R, [("cork", 1.1, 0, 0.9), ("tiny_chimes_a", 1.2 + 0.06 * v, 0.08, 0.5)], 1.0, 0.4)


@sound("item.slingshot.draw", -25, 3, "Slingshot is drawn")
def _(R, v):  # the band taking the strain, the wood giving a little
    return mix((shape(rec("balloon", 0.2 + 0.3 * v, 0.45, 0.8, fade=(0.02, 0.1)), [(0, 0.2), (0.8, 1), (1, 0)]), 0, 0.5), (hit("creak_a", v, 0.35, 1.5), 0.06, 0.6), (hit("cloth_rip", v, 0.08, 0.6), 0, 0.2))


@sound("item.slingshot.shoot", -17, 4, "Slingshot fires")
def _(R, v):  # a slap of the band on the fork, and what was in it gone
    return mix((hit("wood_tap", v, 0.12, 0.8), 0, 0.7), (hit("bedsheet", v, 0.16, 1.3), 0, 0.6), (hit("cork", 0, 0.12, 0.6 + 0.04 * v), 0.004, 0.5), (core("swish_a", 0.3, 1.1 + 0.07 * v), 0.02, 0.55))


@sound("item.slingshot.hit", -17, 4, "Shot hits")
def _(R, v):
    return mix((knock("stone_taps", 2 * v, 0.14, 0.9), 0, 0.9), (hit("concrete_fist", v, 0.18, 1.1), 0, 0.5))


@sound("item.slingshot.load", -20, 3, "Pouch closes")
def _(R, v):  # something small, let into gel
    return mix((hit("slime", v, 0.3, 1.1), 0, 0.8), (hit("balloon", v, 0.2, 1.2), 0.1, 0.25))


@sound("item.shulker_bullet.seek", -24, 3, "Shulker Bullet finds its mark")
def _(R, v):  # a small hum, rising: it has seen you
    return mix((rec("bowl_high", 0, 0.7, 1.15 + 0.06 * v, back=True, fade=(0.05, 0.2)), 0, 0.6), (hit("tiny_chimes_b", v, 0.5, 1.3), 0.25, 0.4))


@sound("item.shulker_bullet.hit", -15, 4, "Shulker Bullet lifts")
def _(R, v):  # the shell cracks, and what was in it goes up
    return mix((knock("step_tile", v, 0.2, 0.9), 0, 0.8), (knock("stump_hit", v, 0.2, 1.0), 0, 0.5), (rec("bowl_mid", 0, 0.9, 1.1 + 0.05 * v, back=True, fade=(0.03, 0.3)), 0.03, 0.55), (core("swish_a", 0.4, 0.8 + 0.05 * v), 0.05, 0.5))


@sound("item.shulker_bullet.break", -20, 3, "Shulker Bullet breaks")
def _(R, v):
    return mix((knock("step_tile", v + 1, 0.16, 1.15), 0, 0.8), (scatter(R, "eggshell", 4, 0.05, 0.12, 0.7), 0.03, 0.5), (hit("tiny_chimes_a", v, 0.5, 1.2), 0.04, 0.25))


@sound("item.void_mote.burst", -14, 3, "Void Mote flares")
def _(R, v):  # the bottle goes, and all its light at once
    return mix((hit("bottle_smash", v, 0.6, 1.15), 0, 0.7), (rec("crystal_bell", 0, 1.6, 1.3 + 0.06 * v, fade=(0.002, 1.0)), 0.01, 0.5), (rec("bowl_high", 0, 0.9, 1.3, back=True, fade=(0.02, 0.3)), 0.03, 0.4), (hit("tiny_chimes_a", v, 1.0, 1.1), 0.08, 0.4))


@sound("item.second_skin.slip", -17, 3, "Skin slips off")
def _(R, v):  # it parts down the back, and then you are out of it
    return mix((rec("cloth_rip", 0.6 + 0.6 * v, 0.35, 0.8 + 0.05 * v, fade=(0.005, 0.08)), 0, 0.7), (core("swish_b", 0.4, 0.75 + 0.05 * v), 0.22, 0.8), (hit("wet_cloth", v, 0.35, 0.8), 0.3, 0.4), (hit("gasp_a", 0, 0.5, 0.8), 0.3, 0.18))


@sound("item.second_skin.sag", -21, 2, "Empty skin falls in")
def _(R, v):
    return mix((shape(rec("velvet_bag", 0.3 + 0.8 * v, 0.8, 0.7), [(0, 0.2), (0.5, 1), (1, 0)]), 0, 0.8), (hits(R, "leaf_crush", 5, 0.05, 0.12, 0.7), 0.25, 0.4), (hit("wet_cloth", v + 1, 0.3, 0.6), 0.6, 0.6))


@sound("item.swingline.throw", -20, 3, "Swingline flies")
def _(R, v):
    return mix((core("swish_b", 0.4, 0.9 + 0.07 * v), 0, 0.8), (hit("chain_small", 2 * v, 0.3, 0.9), 0.05, 0.3))


@sound("item.swingline.catch", -18, 3, "Swingline catches")
def _(R, v):
    return mix((hit("anvil_b", 0, 0.25, 0.9 + 0.05 * v), 0, 0.45), (hit("chain_drop", 0, 0.4, 0.9), 0.02, 0.7), (hit("creak_a", v, 0.35, 1.2), 0.08, 0.3))


@sound("item.swingline.reel", -20, 3, "Swingline reels in")
def _(R, v):
    return mix((hits(R, "chain_small", 7, 0.05, 0.1, 1.0), 0, 0.7), (core("swish_a", 0.4, 0.8, back=True), 0, 0.5))


@sound("item.gear_chain.reel", -17, 3, "Chain reels in")
def _(R, v):
    return mix((hits(R, "chain_up", 6, 0.08, 0.16, 1.05 + 0.05 * v), 0, 0.8), (hits(R, "chain_small", 9, 0.05, 0.1, 1.1), 0.05, 0.4), (hit("creak_a", v, 0.35, 0.9), 0, 0.35))


@sound("item.chained_arrow.hold", -17, 3, "Chain pulls tight")
def _(R, v):
    return mix((hit("chain_drop", v, 0.5, 0.95), 0, 0.8), (hit("anvil_b", 0, 0.3, 0.7 + 0.04 * v), 0.12, 0.35), (hit("chain_ground", v, 0.5, 1.0), 0.15, 0.6))


@sound("item.shield.rebound", -14, 3, "Shot flies back")
def _(R, v):
    return mix((hit("ceramic_a", v, 0.3, 0.75), 0, 0.8), (hit("anvil_b", 0, 0.35, 1.25 + 0.05 * v), 0, 0.35), (core("swish_b", 0.4, 1.15), 0.05, 0.6))


# ---- enhancements (docs/24) and the Breath Horn

@sound("item.enhancement.hang", -20, 3, "Something hangs in the air")
def _(R, v):  # the weight goes out of it: breath held, and glass left ringing
    return mix((core("swoosh", 0.5, 1.1 + 0.05 * v, back=True, fade=(0.1, 0.02)), 0, 0.5), (shape(rec("sing_glass", 0.6 + 0.3 * v, 1.0, [(0, 0.9), (1, 1.05)]), [(0, 0), (0.3, 1), (1, 0)]), 0.2, 0.6))


@sound("item.enhancement.loose", -14, 3, "Arrows fly together")
def _(R, v):
    return mix((core("swish_b", 0.4, 0.95 + 0.05 * v), 0, 0.8), (core("swish_a", 0.4, 1.1), 0.05, 0.6), (core("swish_c", 0.4, 1.2), 0.1, 0.5), (rec("sing_glass", 1.0, 0.5, 1.3, back=True), 0, 0.3))


@sound("item.enhancement.upfall", -13, 3, "Something falls upward")
def _(R, v):  # the ground gives, and it is gone
    return mix((hit("rocks", v, 0.35, 0.8), 0, 0.6), (hit("concrete_fist", 0, 0.3, 0.6), 0, 0.8), (core("whoosh_long", 0.8, 1.1), 0.03, 0.8), (hits(R, "pebbles", 5, 0.05, 0.12, 1.2), 0.25, 0.3))


@sound("item.enhancement.air_jump", -20, 3, "Jump in the air")
def _(R, v):
    return mix((core("cloth_flap", 0.3, 0.9 + 0.06 * v), 0, 0.7), (core("swish_a", 0.35, 1.05), 0, 0.6), (hit("glass_a", v, 0.3, 1.3), 0.05, 0.15))


@sound("item.enhancement.hush", -20, 3, "Dust swallows a sound")
def _(R, v):
    return mix((lowpass(hit("bedsheet", v, 0.5, 0.8), 1500), 0, 0.9), (highpass(core("sandpaper", 0.5, 1.2, back=True, fade=(0.1, 0.02)), 2500), 0.05, 0.25))


@sound("item.enhancement.take", -22, 3, "Creature takes something")
def _(R, v):
    return mix((hit("velvet_bag", v, 0.3, 1.0), 0, 0.8), (hit("wood_tap", v, 0.12, 1.3), 0.1, 0.35))


@sound("item.enhancement.work", -20, 4, "Scale is worked")
def _(R, v):  # heavy hands rubbing something hard, and it begins to sing
    return mix((core("rock_scrape", 0.7, 0.8 + 0.06 * v, fade=(0.1, 0.2)), 0, 0.6), (hit("ceramic_b", v, 0.3, 0.7), 0.3, 0.5), (shape(rec("bowed_glass", 0.4 + 0.3 * v, 0.8, 0.6), [(0, 0), (0.6, 1), (1, 0)]), 0.1, 0.3))


@sound("item.enhancement.knock", -18, 4, "Something knocks from inside")
def _(R, v):
    return lowpass(mix((hit("ceramic_c", v, 0.2, 0.6 + 0.04 * v), 0, 0.8), (hit("wood_knock", v, 0.2, 0.75), 0, 0.6)), 2600)


@sound("item.enhancement.pinned", -16, 3, "Something can't get away")
def _(R, v):  # it slips out, and is shut in again
    return mix((slip(R, v, 0.5, 0.85), 0, 0.8), (hit("rocks", 1 + v, 0.35, 0.55), 0.42, 0.8), (hit("anvil_b", 0, 0.4, 0.5), 0.42, 0.35))


@sound("item.enhancement.charged", -15, 2, "Something is charged")
def _(R, v):
    return space(R, mix((rec("bowl_hit", 0, 1.4, 1.25 + 0.1 * v), 0, 0.7), (shape(rec("sing_glass", 0.8, 0.9, [(0, 0.8), (1, 1.5)]), [(0, 0), (0.7, 1), (1, 0)]), 0, 0.5), (hit("tiny_chimes_a", v, 0.6, 1.2), 0.15, 0.3)), 1.2, 0.35, 3000)


@sound("item.breath_horn.blow", -9, 3, "Breath Horn sounds")
def _(R, v):  # an old horn, low and cracked, with a dragon's breath rolling under it
    n = 3.0
    tone = lowpass(rec("howler", 0.1, 1.45, [(0, 0.34 + 0.02 * v), (0.15, 0.42 + 0.02 * v), (1, 0.4 + 0.02 * v)]), 1300)
    low = rec("cow_a", 0.05, None, 0.42)
    air = lowpass(rec("whoosh_long", 0.0, None, 0.5), 1800)
    x = mix((shape(tone, [(0, 0), (0.08, 1), (0.8, 0.9), (1, 0)]), 0, 1.0), (shape(low, [(0, 0), (0.12, 1), (0.7, 0.8), (1, 0)]), 0.05, 0.5), (shape(air, [(0, 0), (0.2, 1), (1, 0)]), 0.1, 0.5),
            (shape(rec("lion_breath", 0.0, None, 0.6), [(0, 0), (0.3, 1), (1, 0)]), 0.2, 0.4))
    return space(R, x[:n_of(n)], 2.6, 0.45, 1500)


@sound("item.breath_horn.empty", -22, 2, "Breath Horn is empty")
def _(R, v):
    return shape(lowpass(rec("blown_bottle", 0.3 + 0.4 * v, 0.6, 0.8), 2000), [(0, 0), (0.2, 1), (1, 0)])


@sound("item.goat_horn.void_echo", -22, 3, "The void answers")
def _(R, v):
    return space(R, shape(lowpass(rec("howler", 0.1, 1.4, pick(v, 0.6, 0.54, 0.5)), 900), [(0, 0), (0.4, 1), (1, 0)]), 3.0, 1.0, 1200)


@sound("item.overcharge.start", -14, 2, "Something wakes in the hand")
def _(R, v):
    return mix((rec("piano_rise", 0, 1.3, 0.6, fade=(0.05, 0.3)), 0, 0.5), (shape(rec("sing_glass", 1.0, 1.4, [(0, 0.5), (1, 1.1)]), [(0, 0), (0.8, 1), (1, 0)]), 0, 0.7), (rec("bowl_hit", 0, 1.0, 1.1), 0.9, 0.6))


@sound("item.overcharge.end", -18, 2, "It falls quiet")
def _(R, v):
    return shape(mix((rec("sing_glass", 1.0, 1.4, [(0, 1.0), (1, 0.4)]), 0, 0.8), (rec("bowl_hit", 0, 1.0, 0.6), 0, 0.4)), [(0, 1), (1, 0)])


@sound("void.slip", -15, 4, "Something slips through the void")
def _(R, v):
    return slip(R, v)


# ---- wells and the First

@sound("block.well.answer", -20, 4, "The well answers")
def _(R, v):  # it takes what it was given, and something under it moves
    return space(R, mix((rec("whispers", 0.2 + 0.4 * v, 0.9, 0.55, fade=(0.15, 0.4)), 0, 0.5), (hit("squelch", v, 0.4, 0.5), 0.05, 0.5), (shape(rec("bowl_low", 0.2, 1.8, pick(v, 1.0, 1.12, 0.9, 1.06)), [(0, 0), (0.2, 1), (1, 0)]), 0.1, 0.9)), 1.8, 0.5, 2500)


@sound("block.sculk_catalyst.well_bloom", -18, 3, "Sculk drinks the well's XP")
def _(R, v):
    return space(R, mix((hits(R, "squelch", 4, 0.16, 0.3, 0.55), 0, 0.7), (rec("whispers", 0.3 * v, 1.2, 0.5, fade=(0.3, 0.5)), 0, 0.4), (rec("bowl_low", 0.2, 1.8, 0.85, fade=(0.3, 0.9)), 0.1, 0.6)), 1.6, 0.4, 2200)


@sound("block.well.stir", -23, 4, "The well stirs")
def _(R, v):
    return mix((hits(R, "knuckles", 4, 0.09, 0.12, 0.6), 0, 0.6), (rec("whispers", 0.1 + 0.5 * v, 0.7, 0.6, fade=(0.1, 0.3)), 0, 0.5))


@sound("well.swallow", -14, 1, "The well takes you")
def _(R, v):  # down through it
    return space(R, mix((core("big_gurgle", 2.6, 0.5), 0, 0.8), (rec("whoosh_long", 0.1, 1.6, 0.5, fade=(0.4, 0.4)), 0, 0.6), (rec("bowl_low", 0, 2.0, 0.6), 0.3, 0.6)), 2.0, 0.6, 1600)


@sound("well.surface", -16, 2, "You come up through a well")
def _(R, v):
    return mix((rec("wet_catch", 0, None, 0.6), 0.1, 0.8), (rec("gasp_b", 0, 0.8, 0.6), 0.2, 0.35), (rec("bowl_mid", 0, 1.8, 0.8, fade=(0.02, 0.8)), 0.1, 0.5))


@sound("well.pulse", -18, 2, "A well calls")
def _(R, v):
    return space(R, shape(mix((rec("bowl_low", 0.1, 2.0, 0.7 + 0.05 * v), 0, 1), (lowpass(rec("howler", 0.1, 1.5, 0.4), 500), 0.1, 0.4)), [(0, 0), (0.3, 1), (1, 0)]), 2.6, 0.8, 1400)


@sound("block.first_liquid.spill", -20, 2, "It spreads and settles")
def _(R, v):
    return mix((rec("gurgle_pour", 0.1, 0.9, 0.6), 0, 0.8), (hit("squelch", v, 0.4, 0.45), 0.4, 0.6))


@sound("first.bless", -19, 3, "The First give thanks")
def _(R, v):  # the call's first three notes, on glass
    n = pick(v, 1.0, 1.0, 0.89)
    return ring(R, [("bowl_high", 0.75 * n, 0, 0.7), ("bowl_high", 1.12 * n, 0.22, 0.6), ("bowl_high", 1.0 * n, 0.46, 0.5)], 2.0, 0.6, 5000)


@sound("first.mend", -18, 3, "The First mend it")
def _(R, v):
    return mix((hits(R, "stone_taps", 5, 0.11, 0.12, 0.55), 0, 0.7), (rec("bowl_mid", 0, 1.4, 1.0 + 0.05 * v, fade=(0.02, 0.7)), 0.5, 0.6))


@sound("first.totem.hum", -24, 2, "Totem hums")
def _(R, v):
    return shape(rec("bowl_low", 0.3 + 0.3 * v, 2.4, 0.9), [(0, 0), (0.4, 1), (1, 0)])


@sound("first.totem.end", -18, 1, "Totem falls silent")
def _(R, v):
    return mix((rec("bowl_mid", 0, 1.6, [(0, 0.9), (1, 0.55)], fade=(0.01, 0.8)), 0, 0.8), (hit("stones_c", 1, 0.35, 0.7), 0.05, 0.4))


# ---- altars and the Respawn Anchor

@sound("block.altar.bind", -14, 2, "Void binds to it")
def _(R, v):  # pages of something that is not paper, then the weight of it
    return space(R, mix((rec("whispers", 0.1 + 0.3 * v, 1.2, 0.5, back=True, fade=(0.3, 0.1)), 0, 0.5), (rec("sing_glass", 0.8, 1.2, [(0, 0.4), (1, 0.9)], fade=(0.3, 0.05)), 0, 0.5),
                    (hit("stump_hit", 0, 0.4, 0.5), 1.05, 0.7), (rec("bowl_low", 0, 2.0, 0.8, fade=(0.01, 1.0)), 1.05, 0.9)), 2.0, 0.4, 3000)


@sound("block.end_anchor.charge", -16, 3, "End Respawn Anchor charges")
def _(R, v):
    return mix((rec("bowl_mid", 0, 1.4, pick(v, 0.9, 1.0, 1.12), back=True, fade=(0.4, 0.02)), 0, 0.7), (hit("anvil_b", 0, 0.4, 0.5), 1.2, 0.4), (rec("bowl_mid", 0, 1.2, 1.2, fade=(0.005, 0.6)), 1.2, 0.6))


@sound("block.end_anchor.mote", -18, 2, "End Respawn Anchor takes a mote")
def _(R, v):
    return mix((rec("sing_glass", 0.5 + 0.4 * v, 0.8, [(0, 0.8), (1, 1.1)], fade=(0.1, 0.2)), 0, 0.6), (rec("bowl_high", 0, 0.9, 0.9 + 0.1 * v, fade=(0.005, 0.5)), 0.5, 0.5))


@sound("block.end_anchor.set", -16, 1, "Respawn point set")
def _(R, v):
    return ring(R, [("bowl_low", 0.9, 0, 0.9), ("bowl_mid", 0.9, 0.25, 0.6), ("bowl_high", 0.8, 0.5, 0.4)], 2.4, 0.5, 4000)


@sound("block.end_anchor.ambient", -26, 3, "End Respawn Anchor hums")
def _(R, v):
    return shape(rec("bowl_low", 0.4 + 0.3 * v, 2.6, 0.7), [(0, 0), (0.45, 1), (1, 0)])


@sound("block.end_anchor.deplete", -15, 1, "End Respawn Anchor dims")
def _(R, v):
    return mix((rec("bowl_mid", 0, 1.8, [(0, 0.8), (1, 0.4)], fade=(0.005, 0.9)), 0, 0.8), (hit("stump_hit", 0, 0.4, 0.45), 0, 0.6), (rec("long_breath", 0.2, 1.2, 0.5, fade=(0.1, 0.6)), 0.1, 0.3))


# ---- the Void Anchor

@sound("block.void_anchor.charge", -17, 3, "Void Anchor takes a pearl")
def _(R, v):  # a pearl set down in a slate cage, and the hum it wakes
    return mix((hit("stones_c", v % 2, 0.25, 0.8), 0, 0.5), (rec("sing_glass", 0.4 + 0.3 * v, 0.9, [(0, 0.6), (1, 0.8)], fade=(0.05, 0.4)), 0.05, 0.5),
               (rec("bowl_high", 0, 1.0, pick(v, 0.8, 0.88, 0.96), fade=(0.005, 0.6)), 0.08, 0.5))


@sound("block.void_anchor.catch", -13, 2, "Void Anchor catches a fall")
def _(R, v):  # air dragged backwards, then stone under the feet
    return mix((rec("whoosh_long", 0.2, 0.7, 1.1 + 0.1 * v, back=True, fade=(0.02, 0.05)), 0, 0.7), (rec("bowl_hit", 0, 1.6, 0.7, fade=(0.003, 0.9)), 0.3, 0.6),
               (hit("stump_hit", 0, 0.4, 0.5), 0.32, 0.6))


@sound("block.great_shell.mend", -24, 3, "Great Shell mends")
def _(R, v):  # small claws at work on metal, somewhere in it
    p = pick(v, 0.95, 1.05, 1.15)
    return mix((hit("knuckles", v % 2, 0.12, 1.1 * p), 0, 0.6), (hit("spoons", v % 2, 0.25, 0.9 * p), 0.09, 0.5), (hit("knuckles", (v + 1) % 2, 0.12, 1.2 * p), 0.2, 0.5), (rec("sing_glass", 0.4, 0.6, 1.0 * p, fade=(0.1, 0.3)), 0.15, 0.25))


@sound("block.gathered_heart.beat", -24, 3, "Gathered Heart beats")
def _(R, v):
    p = pick(v, 0.95, 1.0, 1.05)
    return mix((hit("stump_hit", 0, 0.22, 0.4 * p), 0, 0.9), (hit("stump_hit", 0, 0.22, 0.35 * p), 0.2, 0.6), (rec("dying_breath", 0.2 + 0.3 * v, 0.7, 0.8 * p, fade=(0.2, 0.3)), 0.25, 0.25))


@sound("block.gathered_heart.take", -14, 2, "Gathered Heart takes in what somebody left")
def _(R, v):  # drawn in from everywhere at once, and shut
    p = pick(v, 0.95, 1.05)
    return mix((rec("whoosh_long", 0.2, 0.9 * 0.8 * p, 0.8 * p, back=True, fade=(0.1, 0.04)), 0, 0.8), (rec("whispers", 0.6 + v, 0.9 * 0.7 * p, 0.7 * p, fade=(0.3, 0.05)), 0, 0.5), (hit("bones_crunch", v, 0.3, 0.6 * p), 0.88, 0.7),
               (rec("bowl_hit", 0, 1.1, 0.45 * p, fade=(0.003, 1.2)), 0.9, 0.6), (hit("stump_hit", 0, 0.3, 0.4 * p), 0.9, 0.7))


@sound("block.gathered_heart.give", -16, 2, "Gathered Heart gives back")
def _(R, v):
    p = pick(v, 0.95, 1.05)
    return mix((rec("dying_breath", 0.3, 0.9, 0.8 * p, fade=(0.1, 0.5)), 0, 0.6), (rec("bowl_mid", 0, 1.6, 0.6 * p, fade=(0.005, 1.0)), 0.08, 0.5), (rec("bowl_high", 0, 1.4, 0.75 * p, fade=(0.005, 0.9)), 0.24, 0.4), (rec("velvet_bag", 0.1, 0.5, 0.9 * p, fade=(0.02, 0.25)), 0.1, 0.6))


@sound("block.wyrm_star.hum", -28, 3, "Wyrm Star hums")
def _(R, v):
    p = pick(v, 0.95, 1.0, 1.06)
    return mix((rec("bowed_glass", 0.3 + 0.3 * v, 1.0, 0.5 * p, fade=(0.5, 0.9)), 0, 1), (rec("bowl_high", 0, 1.3, 0.5 * p, fade=(0.4, 1.2)), 0.2, 0.5))


@sound("block.wyrm_star.lift", -18, 2, "Ground lets go of you")
def _(R, v):  # up, and the air under one's feet
    p = pick(v, 0.95, 1.05)
    return mix((rec("bowl_high", 0, 1.3, [(0, 0.6 * p), (1, 0.95 * p)], fade=(0.05, 0.8)), 0, 0.7), (rec("whoosh_long", 0.3, 0.9, [(0, 0.7 * p), (1, 1.2 * p)], fade=(0.2, 0.4)), 0, 0.8), (rec("bowed_glass", 0.3, 0.9, [(0, 0.6 * p), (1, 0.9 * p)], fade=(0.2, 0.5)), 0.15, 0.4))


@sound("block.wyrm_star.leave", -20, 2, "Wyrm Star lets go of you")
def _(R, v):
    p = pick(v, 0.95, 1.05)
    return mix((rec("bowl_high", 0, 1.4, [(0, 0.9 * p), (1, 0.5 * p)], fade=(0.02, 1.0)), 0, 0.7), (rec("whoosh_long", 0.3, 0.8, [(0, 1.0 * p), (1, 0.6 * p)], fade=(0.1, 0.5)), 0, 0.7))


@sound("block.upfall.shaft", -24, 3, "A beam carries someone")
def _(R, v):  # short and airy: one hears it at every floor of a tower
    p = pick(v, 0.94, 1.0, 1.07)
    return mix((rec("bowl_high", 0, 0.9, [(0, 0.75 * p), (1, 1.0 * p)], fade=(0.06, 0.6)), 0, 0.5), (rec("whoosh_long", 0.3, 0.7, [(0, 0.9 * p), (1, 1.25 * p)], fade=(0.15, 0.4)), 0, 0.8))


# ---- gates, relays, the Lattice

@sound("rift.travel", -13, 2, "Something passes through a Rift Gate")
def _(R, v):
    return mix((slip(R, v, 0.8, 0.7), 0, 0.9), (rec("bowl_hit", 0, 1.4, [(0, 0.5), (1, 0.8)]), 0.1, 0.5))


@sound("rift.arrive", -14, 2, "A Rift Gate lets something out")
def _(R, v):
    return space(R, mix((rec("whoosh_long", 0.2, 1.0, 0.8, fade=(0.02, 0.6)), 0, 0.6), (rec("bowl_hit", 0, 1.6, 0.75, fade=(0.003, 0.9)), 0, 0.7)), 1.8, 0.5, 3000)


@sound("rift.crack", -10, 2, "A Rift Gate cracks")
def _(R, v):
    return mix((knock("stump_hit", 0, 0.5, 0.45), 0, 0.9), (rec("window_break", 0, 1.4, 0.5), 0.02, 0.7), (rec("bowl_hit", 0, 1.6, 0.4), 0, 0.5), (scatter(R, "rock_bag", 7, 0.1, 0.2, 0.8), 0.3, 0.4))


@sound("rift.unchain", -12, 1, "A Rift Gate's chains fall")
def _(R, v):
    return mix((rec("anvil_b", 0, None, 0.6), 0, 0.5), (rec("chain_drop", 0, None, 0.55), 0.05, 0.9), (hits(R, "chain_ground", 5, 0.17, 0.3, 0.7), 0.4, 0.6))


@sound("rift.place", -14, 1, "Rift Gate stands")
def _(R, v):
    return ring(R, [("stump_hit", 0.45, 0, 0.9), ("bowl_hit", 0.55, 0.02, 0.6), ("bowl_low", 0.8, 0.1, 0.5)], 2.0, 0.4, 2500)


@sound("rift.tune", -17, 2, "Rift Gate finds its note")
def _(R, v):  # two bowls that do not agree, and then do
    return mix((rec("bowl_mid", 0.0, 1.8, [(0, 0.92), (0.7, 1.0), (1, 1.0)], fade=(0.02, 0.8)), 0, 0.7), (rec("bowl_mid", 0.0, 1.8, 1.0, fade=(0.02, 0.8)), 0.05, 0.6))


@sound("rift.wake", -16, 1, "Rift Gate wakes")
def _(R, v):
    return ring(R, [("bowl_low", 1.0, 0, 0.8), ("bowl_mid", 1.0, 0.15, 0.6), ("glass_b", 1.0, 0.35, 0.3)], 2.4, 0.6, 5000)


@sound("rift.recall", -17, 2, "Drawn back")
def _(R, v):
    return slip(R, v, 0.7, 0.85)


@sound("rift.sever", -18, 2, "A thread is cut")
def _(R, v):
    return mix((hit("wine_knock", 0, 0.3, 1.3), 0, 0.6), (rec("cloth_rip", 0.6 + v, 0.3, 0.8), 0.02, 0.5), (rec("sing_glass", 1.0, 0.9, [(0, 1.0), (1, 0.5)], fade=(0.01, 0.5)), 0.05, 0.5))


@sound("block.ender_relay.open", -20, 2, "Ender Relay opens")
def _(R, v):
    return mix((rec("rock_scrape", 0.3, 0.6, 0.6), 0, 0.6), (rec("bowl_mid", 0, 1.0, 1.1 + 0.05 * v, fade=(0.05, 0.5)), 0.1, 0.6))


@sound("block.ender_relay.close", -20, 2, "Ender Relay closes")
def _(R, v):
    return mix((rec("rock_scrape", 0.3, 0.5, 0.55, back=True), 0, 0.5), (hit("stump_hit", 0, 0.25, 0.6), 0.55, 0.8), (rec("bowl_mid", 0, 0.8, 0.85, fade=(0.01, 0.5)), 0.55, 0.35))


@sound("block.threshold_frame.light", -11, 1, "A way opens")
def _(R, v):  # heard a long way off, once
    return space(R, mix((rec("bowl_low", 0, 2.6, 0.6, fade=(0.01, 1.2)), 0.5, 0.9), (rec("thunder_low", 0.5, 2.6, 0.7, fade=(0.5, 1.2)), 0, 0.5), (rec("sing_glass", 0.5, 2.0, [(0, 0.35), (1, 0.8)], fade=(0.4, 0.5)), 0, 0.5)), 3.0, 0.6, 2500)


@sound("lattice.rush", -22, 2, "The road rushes by")
def _(R, v):
    return shape(mix((rec("whoosh_long", 0.1, 1.5, 0.8), 0, 0.7), (rec("sing_glass", 0.6 + v, 1.8, 0.7), 0, 0.5)), [(0, 0), (0.5, 1), (1, 0)])


@sound("lattice.turn", -17, 1, "The road turns aside")
def _(R, v):
    return ring(R, [("bowl_high", 0.8, 0, 0.6), ("bowl_high", 1.2, 0.15, 0.6)], 2.4, 0.9, 7000)


@sound("lattice.let_go", -21, 1, "The road loosens")
def _(R, v):
    return ring(R, [("glass_b", 1.4, 0, 0.8)], 1.6, 0.7, 7000)


@sound("lattice.cold", -31, 2, "A single cold tone")
def _(R, v):
    return space(R, shape(rec("sing_glass", 0.6 + v, 2.4, 0.42), [(0, 0), (0.4, 1), (1, 0)]), 3.0, 1.0, 1600)


# ---- chains

@sound("block.chain.rattle", -18, 5, "Chains rattle")
def _(R, v):
    return mix((hits(R, "chain_ground", 3, 0.13, 0.28, 0.75), 0, 0.8), (hit("chain_down", v, 0.25, 0.7), 0.03, 0.6))


@sound("block.chain.snap", -11, 3, "A chain breaks")
def _(R, v):
    return mix((hit("anvil_b", 0, 0.5, 0.65 + 0.06 * v), 0, 0.8), (rec("chain_drop", 0, None, 0.6), 0.04, 0.9), (hits(R, "chain_ground", 3, 0.16, 0.3, 0.7), 0.35, 0.4))


@sound("block.chain_anchor.fire", -11, 2, "Chain Anchor fires")
def _(R, v):
    return mix((hit("stump_hit", 0, 0.4, 0.5), 0, 0.9), (rec("anvil_b", 0, None, 0.5), 0, 0.6), (hits(R, "chain_small", 8, 0.045, 0.12, 0.75), 0.05, 0.6))


@sound("block.chain_anchor.ready", -19, 1, "Chain Anchor is ready")
def _(R, v):
    return mix((hits(R, "chain_down", 4, 0.1, 0.14, 0.7), 0, 0.6), (hit("anvil_b", 0, 0.5, 0.8), 0.42, 0.5))


@sound("domain.grounded", -10, 2, "A chain drags you down")
def _(R, v):
    return mix((rec("chain_drop", 0, None, 0.42), 0, 0.9), (hit("anvil_b", 0, 0.6, 0.4), 0.03, 0.7), (hit("stump_hit", 0, 0.5, 0.35), 0.03, 0.7), (hits(R, "chain_ground", 6, 0.12, 0.3, 0.55), 0.2, 0.5))


# ---- growing things

@sound("block.chorus.pick", -22, 4, "Chorus is picked")
def _(R, v):
    return mix((hit("celery", 0, 0.2, 1.0 + 0.05 * v), 0, 0.7), (hit("leaves_crumple", 3 * v, 0.2, 1.1), 0.02, 0.6))


@sound("block.chorus.grow", -22, 4, "Chorus grows")
def _(R, v):  # stems stretch, and a joint lets go
    return mix((hit("creak_b", v, 0.7, 1.1, (0.05, 0.2)), 0, 0.6), (hit("leaves_crumple", 2 * v + 1, 0.3, 0.8), 0.1, 0.4), (hit("marimba_c", 0, 0.4, 0.8 + 0.06 * v), 0.4, 0.5))


@sound("block.chorus.wither", -20, 3, "Chorus withers")
def _(R, v):
    return mix((hits(R, "branch_break", 5, 0.09, 0.14, 0.7), 0, 0.7), (rec("leaf_pile", 0.2, 0.8, 0.6), 0.1, 0.6), (rec("dying_breath", 0.1, 0.9, 0.6, fade=(0.1, 0.5)), 0.1, 0.25))


@sound("block.breathbloom.open", -24, 3, "Breathbloom opens")
def _(R, v):
    return mix((hit("wet_cloth", 3 * v, 0.35, 0.7), 0, 0.5), (rec("gasp_a", 0, 0.8, 0.6, fade=(0.15, 0.4)), 0.05, 0.4), (rec("glass_a", 0, 1.0, 1.0 + 0.1 * v, fade=(0.05, 0.6)), 0.15, 0.3))


@sound("block.breathbloom.give", -25, 3, "Breathbloom lets it go")
def _(R, v):
    return ring(R, [("bubble_a", 0.9, 0, 0.5), ("tiny_chimes_a", 0.9 + 0.08 * v, 0.05, 0.6)], 1.2, 0.4)


@sound("block.heartvein.pulse", -19, 2, "Heartvein gives")
def _(R, v):
    return mix((lowpass(hit("pipe_thump", v, 0.4, 0.6), 400), 0, 1), (hit("meat", 4 * v, 0.3, 0.6), 0.02, 0.4), (rec("bowl_mid", 0, 1.2, 0.7, fade=(0.05, 0.7)), 0.05, 0.4))


@sound("block.brood_heart.beat", -23, 3, "Brood Heart beats")
def _(R, v):  # lub, dub, inside a shell: the egg ticks and the crystal answers
    skin = lambda p: lowpass(rec("pipe_thump", 0, 0.4, p), 320)
    return mix(
        (skin(0.6), 0, 1), (hit("eggshell", v, 0.08, 0.7), 0, 0.12), (skin(0.52), 0.26, 0.7), (rec("crystal_bell", 0, 0.9, 0.55 + 0.02 * v, fade=(0.01, 0.6)), 0.02, 0.16))


@sound("block.spore_puff.burst", -18, 3, "Spore Puff bursts")
def _(R, v):
    return mix((hit("foam_cup", 4 * v, 0.2, 0.6), 0, 0.8), (highpass(rec(pick(v, "spray_a", "spray_b", "spray_c"), 0, 0.35, 0.6), 200), 0.02, 0.6))


@sound("item.spore_clump.squash", -21, 3, "Something soft gives")
def _(R, v):
    return mix((hit("slime", v, 0.3, 0.8), 0, 0.8), (hit("foam_cup", 3 * v, 0.2, 0.6), 0, 0.4))


@sound("item.potion_clump.throw", -24, 2, "Splash Clump thrown")
def _(R, v):
    return mix((rec(pick(v, "swish_a", "swish_b"), 0, 0.3, 0.9), 0, 0.8), (hit("slime", v, 0.2, 1.1), 0, 0.5))


@sound("block.nest.harvest", -20, 3, "Nest is cut open")
def _(R, v):
    return mix((hits(R, "straw", 6, 0.05, 0.12, 0.75), 0, 0.7), (hit("cloth_rip", 4 * v, 0.25, 0.8), 0.08, 0.5))


@sound("block.moth_roost.scatter", -20, 3, "Moths take off")
def _(R, v):
    return mix((rec("moth_wings", 0.1, 1.0, 1.0 + 0.1 * v, fade=(0.02, 0.5)), 0, 0.8), (rec("pigeon_wings", 0, 0.7, 1.4, fade=(0.02, 0.4)), 0.05, 0.25))


@sound("block.moth_cocoon.spin", -27, 3, "Moth spins thread")
def _(R, v):
    return mix((rec("moth_wings", (0.02, 0.6, 3.1)[v], 0.6, 1.3, fade=(0.05, 0.3)), 0, 0.5), (hits(R, "velvet_bag", 5, 0.09, 0.12, 1.3), 0.05, 0.6))


@sound("block.moth_cocoon.open", -18, 2, "Moth Cocoon opens")
def _(R, v):
    return mix((hits(R, "straw", 7, 0.07, 0.12, 0.7), 0, 0.5), (hit("cloth_rip", 4 * v, 0.45, 0.6), 0.3, 0.7), (rec("moth_wings", 0.1, 1.2, [(0, 0.5), (1, 0.8)], fade=(0.1, 0.6)), 0.5, 0.9))


@sound("block.moth_cocoon.take", -20, 2, "Wings come loose")
def _(R, v):
    return mix((hit("cloth_rip", 4 * v, 0.2, 0.8), 0, 0.5), (hit("velvet_bag", v, 0.4, 0.7), 0.06, 0.8), (rec("pigeon_wings", 0, 0.5, 0.7, fade=(0.02, 0.3)), 0.1, 0.4))


for _part, _p in (("open", 1.0), ("close", 0.85)):
    @sound(f"block.chorus_wood.{_part}", -20, 3, f"Chorus wood {_part}s")
    def _(R, v, part=_part, p=_p):
        creak, knock = (hit("creak_b", v, 0.35, 1.3 * p), 0, 0.45), (hit("wood_knock", 2 * v, 0.2, 0.75 * p), 0.02 if part == "open" else 0.28, 0.9)
        return mix(creak, knock, (hit("marimba_a", 0, 0.3, 0.6 * p), knock[1], 0.25))


@sound("block.chorus_wood.click", -26, 2, "Click")
def _(R, v):
    return mix((hit("wood_tap", v, 0.1, 1.5), 0, 0.8), (hit("marimba_b", 0, 0.12, 1.1), 0, 0.3))


# ---- coral, shells, frames, and what fails

@sound("block.domain_coral.wake", -18, 3, "Coral wakes")
def _(R, v):
    return mix((core("big_gurgle", 0.6, 1.3 + 0.1 * v), 0, 0.5), (rec("bowl_high", 0, 1.0, 0.8 + 0.08 * v, back=True, fade=(0.3, 0.05)), 0, 0.5))


@sound("block.domain_coral.refuse", -22, 2, "Coral takes nothing")
def _(R, v):
    return mix((scatter(R, "rock_bag", 4, 0.05, 0.09, 1.3), 0, 0.5), (hit("wood_tap", v, 0.12, 0.8), 0, 0.6))


@sound("void.fizzle", -19, 2, "The void lets go")
def _(R, v):
    return mix((core("swoosh", 0.4, 0.8 + 0.08 * v), 0, 0.6), (rec("long_breath", 0.2 + 0.2 * v, 0.7, 0.8, fade=(0.02, 0.5)), 0.05, 0.6))


@sound("block.shell.shed", -16, 2, "A shell comes loose")
def _(R, v):
    return mix((knock("stump_hit", 0, 0.3, 0.8 + 0.08 * v), 0, 0.7), (knock("step_tile", v, 0.25, 0.6), 0.0, 0.5), (knock("step_tile", v + 1, 0.2, 0.7), 0.28, 0.4))


@sound("block.shell_lift.open", -17, 3, "Shell Lift opens")
def _(R, v):  # two shells parting, and the hum of what they kept in
    return mix((knock("step_tile", v, 0.2, 0.65), 0, 0.6), (knock("rock_scrape", v, 0.28, 1.0), 0.02, 0.45), (knock("stump_hit", v, 0.25, 0.85), 0.2, 0.6), (rec("bowl_mid", 0, 1.0, 1.0 + 0.04 * v, back=True, fade=(0.05, 0.4)), 0.05, 0.4))


@sound("block.shell_lift.close", -17, 3, "Shell Lift shuts")
def _(R, v):
    return mix((knock("rock_scrape", v + 1, 0.22, 0.9), 0, 0.4), (knock("stump_hit", v, 0.3, 0.7), 0.17, 0.9), (knock("step_tile", v + 2, 0.2, 0.55), 0.18, 0.6))


@sound("block.shell_lift.lift", -16, 3, "Shell Lift lifts")
def _(R, v):  # breath under the feet, and a note going up with it
    return mix((core("swoosh", 0.7, 0.9 + 0.06 * v), 0, 0.7), (rec("bowl_mid", 0, 1.2, 1.2 + 0.05 * v, back=True, fade=(0.05, 0.4)), 0, 0.5), (hit("tiny_chimes_b", v, 0.8, 1.0), 0.15, 0.35))


@sound("block.threshold_frame.eye", -17, 2, "An eye settles in its socket")
def _(R, v):
    return mix((knock("step_tile", v, 0.2, 0.7), 0, 0.6), (rec("bowl_mid", 0, 1.3, 0.9 + 0.08 * v, fade=(0.005, 0.8)), 0.04, 0.6))


# ---- vaults, trials and what guards them

@sound("block.vault.refuse", -18, 3, "Vault refuses")
def _(R, v):
    return mix((hit("anvil_b", 0, 0.3, 0.5), 0, 0.5), (hit("stump_hit", 0, 0.25, 0.6), 0, 0.8), (hit("stump_hit", 0, 0.25, 0.55), 0.16, 0.6))


@sound("block.vault.open", -15, 2, "Vault opens")
def _(R, v):
    return mix((rec("rock_scrape", 0.2, 0.9, 0.5), 0, 0.7), (rec("metal_creak", 0.1, 0.9, 0.6 + 0.05 * v), 0.05, 0.3), (hit("anvil_b", 0, 0.6, 0.42), 0.95, 0.7), (rec("bowl_low", 0, 1.6, 1.0, fade=(0.02, 0.9)), 1.0, 0.5))


@sound("block.vault.give", -19, 3, "Vault gives something up")
def _(R, v):
    return mix((hit("cork", 0, 0.15, 0.7), 0, 0.6), (rec("bowl_high", 0, 1.0, 0.9 + 0.1 * v, fade=(0.003, 0.6)), 0.02, 0.5))


@sound("block.trial_core.wake", -13, 1, "Trial Core wakes")
def _(R, v):
    return space(R, mix((rec("rock_scrape", 0.2, 1.0, 0.45), 0, 0.5), (rec("bowl_low", 0, 2.0, [(0, 0.6), (1, 0.9)], fade=(0.1, 0.8)), 0.1, 0.8), (hit("stump_hit", 0, 0.5, 0.4), 0.9, 0.9)), 1.6, 0.4, 2500)


@sound("block.trial_core.wake_keyed", -11, 1, "Trial Core wakes in earnest")
def _(R, v):
    return space(R, mix((rec("rock_scrape", 0.2, 1.0, 0.4), 0, 0.5), (rec("bowl_low", 0, 2.4, [(0, 0.5), (1, 0.75)], fade=(0.1, 0.8)), 0.1, 0.8), (rec("low_growl", 0.1, 1.4, 0.5, fade=(0.3, 0.5)), 0.2, 0.4), (hit("stump_hit", 0, 0.6, 0.32), 0.9, 0.9), (hit("stump_hit", 0, 0.6, 0.32), 1.3, 0.8)), 2.0, 0.5, 2000)


@sound("block.trial_core.tick", -20, 2, "Trial Core counts down")
def _(R, v):
    return mix((hit("stone_taps", v, 0.12, 0.6), 0, 0.4), (hit("wood_tap", v, 0.12, 1.1), 0, 0.9))


@sound("block.trial_core.crystal", -11, 3, "Trial crystal breaks")
def _(R, v):  # heard over a fight: a crack, the glass going, a ring left behind
    return mix((hit("ice_a", v, 0.25, 0.9), 0, 0.8), (rec("glass_pane_" + "aba"[v % 3], 0, 1.0, 0.8 + 0.08 * v, fade=(0.002, 0.4)), 0.01, 1.0), (rec("crystal_bell", 0, 1.6, 0.9, fade=(0.003, 1.0)), 0.02, 0.35))


@sound("block.trial_core.wave", -15, 1, "The next wave gathers")
def _(R, v):
    return mix((rec("bowl_mid", 0, 1.4, 0.6, back=True, fade=(0.5, 0.02)), 0, 0.7), (hit("stump_hit", 0, 0.4, 0.45), 1.35, 0.9))


@sound("block.trial_core.cleared", -13, 1, "Trial Core yields")
def _(R, v):
    return ring(R, [("bowl_low", 1.0, 0, 0.8), ("bowl_mid", 1.0, 0.18, 0.7), ("bowl_high", 0.75, 0.36, 0.6), ("bowl_high", 1.0, 0.54, 0.5)], 2.4, 0.5, 6000)


@sound("block.trial_core.close", -15, 1, "Trial Core shuts")
def _(R, v):
    return mix((rec("rock_scrape", 0.2, 0.9, 0.5, back=True), 0, 0.6), (hit("anvil_b", 0, 0.5, 0.4), 0.9, 0.5), (hit("stump_hit", 0, 0.5, 0.42), 0.9, 0.9))


@sound("block.trial_core.summon", -17, 3, "Something arrives")
def _(R, v):
    return slip(R, v, 0.45, 0.65)


@sound("block.trial_core.arrivals", -17, 2, "Something is on its way")
def _(R, v):  # low and rolling, so it is never taken for a trap's rising warning
    return space(R, mix((hit("stump_hit", 0, 0.5, 0.36), 0, 0.8), (hit("stump_hit", 0, 0.5, 0.36), 0.34, 0.9), (rec("low_growl", 0.2 + 0.3 * v, 1.0, 0.5, fade=(0.3, 0.4)), 0.2, 0.4)), 1.2, 0.4, 1500)


@sound("block.trial_core.lead_down", -14, 1, "The rest lose heart")
def _(R, v):  # a heavy fall, then the bowl sinks
    return mix((hit("stump_hit", 0, 0.5, 0.4), 0, 0.9), (scatter(R, "rock_bag", 4, 0.08, 0.14, 0.8), 0.08, 0.3), (rec("bowl_mid", 0, 1.8, [(0, 0.85), (1, 0.6)], fade=(0.01, 0.9)), 0.1, 0.7))


@sound("block.hazard.arm", -16, 3, "Something is about to happen")
def _(R, v):  # a rising warning, always the same shape, so it can be learned
    return mix((rec("sing_glass", 0.5 + 0.5 * v, 1.0, [(0, 0.6), (1, 1.5)], fade=(0.02, 0.08)), 0, 0.7), (hits(R, "stone_taps", 6, 0.12, 0.1, 0.7, 0.8), 0, 0.5))


@sound("block.hazard.lift", -17, 2, "The floor pushes")
def _(R, v):
    return mix((rec("whoosh_long", 0.3, 0.8, 1.0 + 0.08 * v, fade=(0.02, 0.4)), 0, 0.8), (rec("bowl_hit", 0, 0.7, [(0, 0.8), (1, 1.4)]), 0, 0.4))


@sound("block.hazard.crumble", -16, 3, "Stone comes loose overhead")
def _(R, v):
    return mix((rec("rock_scrape", 0.3, 0.7, 0.6), 0, 0.6), (scatter(R, "rock_bag", 7, 0.07, 0.16, 0.9), 0.1, 0.7), (scatter(R, "stump_hit", 3, 0.16, 0.12, 0.9), 0.15, 0.4))


@sound("block.hazard.slam", -11, 3, "Stone slams down")
def _(R, v):
    return mix((hit("stump_hit", 0, 0.5, 0.38 + 0.03 * v), 0, 1), (knock("step_cave", v, 0.4, 0.6), 0, 0.7), (knock("concrete_fist", v, 0.3, 0.6), 0, 0.4), (scatter(R, "rock_bag", 6, 0.06, 0.16, 0.8), 0.06, 0.3))


@sound("block.hazard.gust", -14, 3, "A blast of air")
def _(R, v):
    return mix((hit("stump_hit", 0, 0.3, 0.5), 0, 0.5), (highpass(core("swoosh", 0.6, 0.6 + 0.06 * v), 100), 0, 1), (rec("spray_b", 0, 0.4, 0.45), 0.02, 0.3))


@sound("weather.strike", -9, 3, "Lightning strikes close by")
def _(R, v):  # the crack on the ground, not the thunder
    return mix((rec("branch_break", pick(v, 0.4, 1.5, 2.1), 0.3, 0.5), 0, 0.6), (hit("stump_hit", 0, 0.5, 0.35), 0, 0.9), (rec("window_break", 0, 0.7, 0.7), 0.01, 0.4), (lowpass(rec("thunder_a", 0.2, 1.8, 0.9, fade=(0.005, 0.9)), 1500), 0.02, 0.8))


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
