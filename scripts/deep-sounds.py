#!/usr/bin/env python3
"""The deep layer's own ambience (docs/16-sound.md, docs/21): its beds, what is heard far off in it, and the rush of its
Tearspouts and falls. Same tools and rules as scripts/mob-sounds.py.

  python3 scripts/deep-sounds.py [name-prefix ...]   writes sounds/ambient/deep/*.ogg, sounds.json and the subtitles

Beds (`.loop`) close on themselves: the end is faded into the start, so the game can play them round and round.
"""
import importlib
import json
import os
import sys
import zlib
from pathlib import Path

os.environ.setdefault("OMP_NUM_THREADS", "1")
sys.path.insert(0, str(Path(__file__).resolve().parent))
from sound_synth import *  # noqa: E402,F403
from sound_samples import hit, rec  # noqa: E402

world = importlib.import_module("world-sounds")

ASSETS = Path(__file__).resolve().parent.parent / "src/main/resources/assets/endoverhaul"
BED, SEAM = 24.0, 3.0
SOUNDS = {}


def sound(name, db, takes, subtitle=None):
    def add(fn):
        SOUNDS[name] = (db, takes, subtitle, fn)
        return fn

    return add


def air(R, dur, lo, hi, rate, depth=0.6):
    """A band of air that swells and sinks, slowly."""
    x = unit(band(noise(R, dur), lo, hi))
    return x * (1 - depth / 2 + depth / 2 * wander(R, len(x), rate))


def far(R, x, secs=2.6, wet=0.9, dark=1400):
    """Heard across a great empty space: dull, and mostly its own echo."""
    return space(R, lowpass(unit(x), dark * 1.6, 1), secs, wet, dark)


# ---------------------------------------------------------------- the beds

@sound("ambient.deep.loop", -40, 1)
def _(R, v):  # a hollow, slow breath under everything, and one low note that beats against itself
    d = BED + SEAM
    return mix((air(R, d, 40, 150, 0.15), 0, 1.0), (air(R, d, 220, 620, 0.12, 0.9), 0, 0.16), (tone(d, 55, amp=1.0, partials=((1, 1), (1.5, 0.35)), beat=0.13), 0, 0.7))


@sound("ambient.hushed.loop", -42, 1)
def _(R, v):  # the same dark with the air gone out of it: nothing but a slow, dull pulse in the sculk
    d = BED + SEAM
    beats = [(lowpass(thump(R, 46, 0.7, 0.8, 0.0), 160), 0.6 + k * 4.0 + g, a) for k in range(7) for g, a in ((0, 1.0), (0.42, 0.55)) if 0.6 + k * 4.0 + g < d - 0.8]
    return mix((air(R, d, 35, 95, 0.1), 0, 0.8), *[(b * 6, at, a) for b, at, a in beats], (air(R, d, 700, 1500, 0.2, 1.0), 0, 0.03))


@sound("ambient.waters.loop", -39, 1)
def _(R, v):  # still water lapping at nothing, over the deep's own breath
    d = BED + SEAM
    laps = [(whoosh(R, R.uniform(0.9, 1.8), R.uniform(380, 800), 1.0) , R.uniform(0, d - 2), R.uniform(0.25, 0.7)) for _ in range(26)]
    return mix((air(R, d, 40, 150, 0.15), 0, 0.7), *laps, (bubbles(R, d, 34, 260, 900), 0, 0.5))


@sound("ambient.bones.loop", -40, 1)
def _(R, v):  # wind over the open ends of great hollow bones: slow, low, breathy notes that come and go, no two together
    n = n_of(BED + SEAM)
    wind = [world.air(name, n, at, pitch) for name, at, pitch in (("air_cold", 0.0, 0.7), ("air_desert", 0.3, 0.6), ("air_arctic", 0.6, 0.8), ("long_breath", 0.1, 0.5))]
    notes = []
    for x, f, a in zip(wind, (73.4, 110.0, 146.8, 165.0), (1.0, 0.7, 0.5, 0.35)):
        swell = np.clip(wander(R, n, 0.13), -1, 1) * 0.5 + 0.5
        notes.append(((unit(band(x, f * 0.98, f * 1.02, 2)) + 0.25 * unit(band(x, f * 1.96, f * 2.04, 2))) * swell**2, 0, a))
    return mix((lowpass(wind[0], 260), 0, 0.6), (lowpass(wind[3], 700) * world.swell(R, n, 0.12, 1), 0, 0.25), *notes)


# ---------------------------------------------------------------- far off

@sound("ambient.deep.mood", -24, 3, "Something shifts in the deep")
def _(R, v):  # a shoal settling: stone under a great weight, a long way away
    d = 4.5
    grind = rec(("rock_scrape", "creak_b", "rock_scrape")[v], pitch=(0.33, 0.28, 0.25)[v])
    return far(R, mix((rumble(R, d, 28, 120), 0, 1.0), (lowpass(unit(grind), 700), 0.5, 0.6), (thump(R, 38, 1.0, 0.7, 0.0) * 4, 1.6, 0.8)), 3.2, 0.8, 900)


@sound("ambient.deep.additions", -27, 5, "The deep echoes")
def _(R, v):
    if v < 2:  # a drop falls, and falls
        return far(R, mix(*[(bubble(R, R.uniform(700, 1300), 0.07, 1.5), t, a) for t, a in ((0, 1.0), (R.uniform(0.35, 0.6), 0.45))]), 3.0, 1.1, 2600)
    if v < 4:  # a pebble goes off an edge, ticking down the rock
        return far(R, grit(R, 1.8, 9, 700, 2100, fall=0.4), 2.4, 0.9, 2000)
    return far(R, whoosh(R, 4.0, [(0, 180), (0.5, 420), (1, 160)], 0.6, ((0, 0), (0.5, 1), (1, 0))), 2.5, 0.6, 1200)  # a draught through the keels


@sound("ambient.hushed.additions", -30, 4, "Sculk creeps")
def _(R, v):  # dry little clicks running through it, and once in a while a breath drawn in
    run = mix(*[(tick(R, R.uniform(420, 900), 0.03), t, R.uniform(0.3, 1)) for t in np.cumsum(R.uniform(0.03, 0.16, 12))])
    if v < 2:
        return far(R, run, 1.4, 0.7, 1800)
    return far(R, mix((lowpass(unit(rec("whispers", at=R.uniform(0, 1), dur=1.6, pitch=0.5, back=True)), 1300), 0, 0.8), (unit(run), 1.6, 0.4)), 2.0, 0.8, 1300)


@sound("ambient.waters.additions", -27, 4, "Water stirs overhead")
def _(R, v):
    if v < 2:  # a string of bubbles going up
        return far(R, bubbles(R, 1.6, 14, 320, 1100, rise=1.5), 1.6, 0.6, 2400)
    return far(R, rec("big_gurgle", at=(0.2, 2.4)[v - 2], dur=2.0, pitch=0.55), 2.2, 0.7, 1500)  # the whole lake turning over


@sound("ambient.bones.additions", -28, 5, "Old bones settle")
def _(R, v):
    if v < 3:  # a rib knocks against its neighbour, twice or three times, and rings hollow
        knocks = [(mix((hit("bones_rattle", v + 2 * k, 0.3, 0.42), 0, 1.0), (hit("wood_knock", v + k, 0.35, 0.5), 0, 0.9)), t, a)
                  for k, (t, a) in enumerate(((0, 1.0), (R.uniform(0.3, 0.5), 0.5), (R.uniform(0.75, 1.0), 0.25))[: 2 + v % 2])]
        return far(R, mix(*knocks), 2.6, 0.9, 1800)
    return far(R, mix((lowpass(unit(rec("creak_b", dur=1.3, pitch=(0.42, 0.34)[v - 3])), 900), 0, 0.8), (lowpass(unit(rec("whoosh_long", dur=2.2, pitch=0.5)), 600), 0, 0.5)), 2.8, 0.8, 1100)


# ---------------------------------------------------------------- heard where they are

@sound("ambient.bones.creak", -21, 4, "Marrow stirs")
def _(R, v):  # the light going through a bone: it creaks, and something in it hums
    hum = fit(lowpass(unit(rec("sing_glass", at=0.3 * v, dur=0.6, pitch=(0.25, 0.28, 0.31, 0.33)[v])), 900), 1.6) * curve(((0, 0), (0.35, 1), (1, 0)), n_of(1.6))
    creak = rec(("creak_b", "tree_creak")[v % 2], at=(0.0, 1.0, 0.5, 4.0)[v], dur=0.8, pitch=(0.5, 0.45, 0.6, 0.55)[v])
    return space(R, mix((lowpass(unit(creak), 1500), 0, 0.9), (hum, 0.1, 0.7), (hit("bones_rattle", v, 0.3, 0.55), 0.05, 0.35)), 1.6, 0.45, 1800)


@sound("ambient.bones.inhale", -20, 1, "Dragon bones draw a breath")
def _(R, v):  # a very long breath in, over the teeth
    d = 2.3
    up = curve(((0, 0), (0.75, 1), (0.95, 0.8), (1, 0)), n_of(d))
    return space(R, mix((lowpass(fit(unit(rec("long_breath", dur=1.2, pitch=0.45, back=True)), d), 1600) * up, 0, 1.0), (lowpass(fit(unit(rec("whoosh_long", dur=1.4, pitch=0.6)), d), 1100) * up, 0, 0.7),
                        (rumble(R, d, 30, 120, ((0, 0), (0.9, 1), (1, 0))), 0, 0.6)), 1.6, 0.35, 1400)


@sound("ambient.bones.breath", -14, 2, "Dragon bones breathe out")
def _(R, v):  # and all of it let go: a roar with no voice left in it
    d = 4.2
    down = curve(((0, 0.5), (0.05, 1), (0.35, 0.75), (1, 0)), n_of(d))
    return space(R, mix((lowpass(fit(unit(rec("dying_breath", pitch=(0.6, 0.52)[v], dur=2.4)), d), 1500) * down, 0, 1.0), (lowpass(fit(unit(rec("lion_breath", pitch=(0.5, 0.45)[v])), d), 1200) * down, 0, 0.8),
                        (lowpass(fit(unit(rec("gale", at=0.5 * v, dur=2.4, pitch=0.55)), d), 1300) * down, 0, 0.7), (rumble(R, d, 28, 130, ((0, 0.5), (0.05, 1), (1, 0)), 9), 0, 0.8)), 2.6, 0.5, 1500)


@sound("block.bone_plume.shut", -28, 4, "Bone Plume draws in")
def _(R, v):  # a quick wet flick, and the lid of it
    return mix((lowpass(unit(hit("wet_cloth", v, 0.16, 1.3)), 4500), 0, 0.8), (lowpass(unit(hit("swish_a", v, 0.16, 1.4)), 5000), 0, 0.5),
               (hit("bones_rattle", v, 0.08, 1.7), 0.09, 0.4))


@sound("block.bone_plume.open", -32, 4, "Bone Plume unfurls")
def _(R, v):  # a slow, damp unrolling
    return mix((lowpass(unit(rec("velvet_bag", at=0.1 * v, dur=0.6, pitch=0.9)), 3500) * curve(((0, 0), (0.5, 1), (1, 0)), len(rec("velvet_bag", at=0.1 * v, dur=0.6, pitch=0.9))), 0, 0.8), (bubbles(R, 0.5, 5, 900, 1900), 0.1, 0.25))


@sound("block.marrow_bone.scoop", -20, 3, "Marrow is scooped out")
def _(R, v):
    return mix((lowpass(unit(rec("squelch", at=0.05 * v, dur=0.4, pitch=(0.75, 0.68, 0.82)[v])), 4000), 0, 1.0), (hit("bones_rattle", v, 0.2, 0.9), 0, 0.5),
               (lowpass(unit(rec("sing_glass", at=0.4 * v, dur=0.8, pitch=0.6)), 1800), 0.05, 0.3))


@sound("block.marrow_bone.fill", -20, 2, "Bone drinks breath")
def _(R, v):
    return mix((lowpass(unit(rec("gurgle_pour", at=0.2 * v, dur=1.0, pitch=0.7)), 2600), 0, 0.8), (lowpass(unit(rec("gasp_a", pitch=0.55)), 2200), 0.2, 0.4),
               (lowpass(unit(rec("sing_glass", at=0.5 * v, dur=1.2, pitch=0.4)), 1200), 0.3, 0.45))


@sound("item.dragon_marrow.fed", -20, 3, "Beast eats marrow")
def _(R, v):  # it cracks, is licked up, and warms
    return mix((unit(hit("bones_crunch", v, 0.45, 0.85)), 0, 0.7), (lowpass(unit(rec("squelch", dur=0.35, pitch=0.9)), 3500), 0.35, 0.5),
               (lowpass(unit(rec("sing_glass", at=0.3 * v, dur=1.0, pitch=0.5)), 1500), 0.45, 0.35))


@sound("block.tearspout.rush", -23, 3, "Tearspout rushes")
def _(R, v):  # it goes up: every bubble and the air itself climb
    d = 2.6
    amp = ((0, 0), (0.25, 1), (0.7, 0.9), (1, 0))
    return mix((whoosh(R, d, [(0, 420), (1, 1150)], 1.1, amp), 0, 1.0), (bubbles(R, d * 0.85, 40, 240, 950, rise=1.8), 0.1, 0.9), (rumble(R, d, 50, 190, amp), 0, 0.5))


@sound("block.tearspout.catch", -17, 3, "Tearspout catches")
def _(R, v):  # a body falls in and is borne up
    return mix((thump(R, 85, 0.35, 0.5, 0.4) * 3, 0, 1.0), (unit(rec("gurgle_pour", at=R.uniform(0, 0.6), dur=1.1, pitch=0.75)), 0.03, 0.8), (whoosh(R, 1.1, [(0, 350), (1, 1400)], 1.0, ((0, 0.2), (0.3, 1), (1, 0))), 0.1, 0.8))


@sound("block.hanging_waters.pour", -22, 3, "Water falls")
def _(R, v):  # a sheet of water coming down on water
    d = 3.0
    amp = ((0, 0), (0.2, 1), (0.75, 1), (1, 0))
    body = unit(band(noise(R, d), 260, 2600, 1)) * (0.85 + 0.15 * wander(R, n_of(d), 9)) * curve(amp, n_of(d))
    return mix((body, 0, 0.8), (rumble(R, d, 60, 240, amp), 0, 0.6), (bubbles(R, d * 0.85, 60, 300, 1500), 0.1, 0.7), (unit(rec("gurgle_pour", dur=2.0, pitch=0.8)), 0.4, 0.25))


@sound("block.void_tears.pour", -24, 3, "Tears fall")
def _(R, v):  # a thin, clear stream into a still pool under a stone roof, each drop with a little glass in it
    d = 3.0
    amp = ((0, 0), (0.2, 1), (0.75, 1), (1, 0))
    body = unit(band(noise(R, d), 700, 3200, 1)) * (0.7 + 0.3 * wander(R, n_of(d), 6)) * curve(amp, n_of(d))
    wet = mix((body, 0, 0.45), (bubbles(R, d * 0.85, 70, 500, 2400), 0.1, 0.9), (unit(rec("gurgle_pour", at=0.15 * v, dur=2.0, pitch=1.15)), 0.35, 0.35),
              (lowpass(unit(rec("sing_glass", at=0.4 * v, dur=2.2, pitch=(1.0, 0.9, 1.12)[v])), 3000) * curve(amp, len(rec("sing_glass", at=0.4 * v, dur=2.2, pitch=(1.0, 0.9, 1.12)[v]))), 0.3, 0.16))
    return space(R, wet, 1.4, 0.35, 3200)


@sound("block.void_tears.drip", -27, 3, "Tears drip into a cauldron")
def _(R, v):  # one drop into an iron pot
    return mix((unit(rec("plop", 0.0, 0.3, (1.3, 1.5, 1.7)[v])), 0, 1.0), (lowpass(unit(rec("bowl_high", dur=0.7, pitch=(0.8, 0.88, 0.95)[v])), 2600), 0.02, 0.18))


@sound("block.void_tears.land", -31, 4, "Tears drip")
def _(R, v):  # one drop on wet stone, and the hollow it falls in
    return space(R, lowpass(unit(rec("plop", 0.0, 0.25, (1.5, 1.7, 1.9, 2.1)[v])), 5200), 0.9, 0.3, 2600)


# ---------------------------------------------------------------- a Deep Breach breathing (under/BreachBreath)

@sound("block.deep_breach.inhale", -21, 2, "Deep Breach draws breath")
def _(R, v):  # the whole shaft drawing in, over stone, and small stones going with it
    d = 2.6
    up = curve(((0, 0), (0.8, 1), (0.96, 0.7), (1, 0)), n_of(d))
    pull = lowpass(fit(unit(rec("long_breath", at=0.4 * v, dur=1.5, pitch=0.5, back=True)), d), 1500)
    return space(R, mix((pull * up, 0, 1.0), (lowpass(fit(unit(rec("gale", at=1.2 * v, dur=1.8, pitch=0.6, back=True)), d), 1000) * up, 0, 0.7),
                        (rumble(R, d, 30, 110, ((0, 0), (0.9, 1), (1, 0))), 0, 0.5), (lowpass(fit(unit(rec("pebbles", dur=0.6, pitch=0.7)), d), 2200) * up, 0.2, 0.12)), 1.8, 0.4, 1400)


@sound("block.deep_breach.exhale", -18, 2, "Deep Breach breathes out")
def _(R, v):  # let go through a long stone throat: air, and the low note a big bottle gives
    d = 4.2
    down = curve(((0, 0), (0.08, 1), (0.5, 0.8), (1, 0)), n_of(d))
    note = lowpass(fit(unit(rec("blown_bottle", at=0.4 * v, dur=2.0, pitch=(0.36, 0.32)[v])), d), 700)
    return space(R, mix((lowpass(fit(unit(rec("gale", at=1.0 * v, dur=2.4, pitch=0.6)), d), 1500) * down, 0, 1.0), (note * down, 0, 0.55),
                        (rumble(R, d, 30, 130, ((0, 0), (0.1, 1), (1, 0))), 0, 0.6)), 2.4, 0.45, 1500)


@sound("block.deep_breach.hiss", -22, 3, "Stopped vent hisses")
def _(R, v):  # breath squeezed out round the foot of a block
    d = 0.95
    jet = highpass(fit(unit(rec(("spray_a", "hiss", "spray_b")[v], dur=0.8, pitch=0.8)), d), 700)
    down = curve(((0, 0), (0.06, 1), (0.4, 0.6), (1, 0)), n_of(d))
    return mix((lowpass(jet, 5200) * down, 0, 0.9), (hit("stones_a", v, 0.2, 0.8), 0, 0.5))


@sound("block.deep_breach.strain", -17, 1, "Deep Breach holds its breath")
def _(R, v):  # the rock taking the strain: a groan that climbs, stones knocking faster and faster
    d = 5.4
    up = curve(((0, 0.15), (0.9, 1), (0.98, 1), (1, 0)), n_of(d))
    knocks, at, gap = [], 0.3, 0.55
    while at < d - 0.3:
        knocks.append((hit("stones_a", len(knocks), 0.25, 0.6), at, 0.2 + 0.5 * at / d))
        at, gap = at + gap, max(0.09, gap * 0.88)
    return space(R, mix((lowpass(fit(unit(rec("groan", dur=2.4, pitch=0.5)), d), 900) * up, 0, 0.8), (rumble(R, d, 28, 140, ((0, 0.1), (0.95, 1), (1, 0)), 14), 0, 1.0),
                        (whoosh(R, d, [(0, 160), (1, 620)], 1.0, ((0, 0.1), (0.95, 1), (1, 0))), 0, 0.4), *knocks), 1.6, 0.35, 1500)


@sound("block.deep_breach.blow", -10, 1, "Deep Breach blows")
def _(R, v):  # the crack of it, then everything it held rushing out, and stones coming down after
    d = 4.6
    down = curve(((0, 1), (0.35, 0.9), (0.6, 0.6), (1, 0)), n_of(d))
    return space(R, mix((lowpass(unit(rec("blast", pitch=0.55)), 2200), 0, 1.0), (thump(R, 44, 0.9, 1.0, 0.1), 0, 0.9), (lowpass(fit(unit(rec("gale", dur=3.0, pitch=0.8)), d), 2400) * down, 0, 1.0),
                        (lowpass(fit(unit(rec("tube_roar", pitch=0.6)), d), 1200) * down, 0, 0.6), (rumble(R, d, 26, 140, ((0, 1), (0.5, 0.8), (1, 0)), 10), 0, 0.8),
                        (lowpass(unit(rec("rocks", dur=1.7, pitch=0.8)), 2600), 2.2, 0.3)), 2.4, 0.4, 1800)


def closed(x):
    """Fades the last SEAM seconds into the first: the join is as even as the rest."""
    n, s = n_of(BED), n_of(SEAM)
    x = fit(x, BED + SEAM)
    t = np.linspace(0, np.pi / 2, s)
    out = x[:n].copy()
    out[:s] = x[:s] * np.sin(t) + x[n : n + s] * np.cos(t)
    return out


def path(name, take):
    return ASSETS / "sounds/ambient/deep" / f"{name.removeprefix('ambient.').removeprefix('block.').removeprefix('item.').replace('.', '_')}{take + 1}.ogg"


def main():
    only = sys.argv[1:]
    book, words = ASSETS / "sounds.json", ASSETS / "lang/en_us.json"
    sounds, lang = json.loads(book.read_text()), json.loads(words.read_text())
    for name, (db, takes, sub, fn) in SOUNDS.items():
        loop = name.endswith(".loop")
        for t in range(takes):
            if only and not any(name.startswith(o) for o in only):
                continue
            R = np.random.default_rng(zlib.crc32(f"{name}/{t}".encode()))
            x = fn(R, t)
            if loop:  # no trimming or rounding of the ends: they meet
                x = closed(highpass(lowpass(x, 9000), 30))
                x *= 10 ** ((db - loudness(x)) / 20)
            else:
                x = finish(x, db)
            write(path(name, t), x)
            print(f"{path(name, t).name:34s} {len(x) / SR:5.2f} s  {loudness(x):.1f} dB  peak {np.abs(x).max():.2f}")
        files = [f"endoverhaul:ambient/deep/{path(name, t).stem}" for t in range(takes)]
        sounds[name] = {"sounds": [{"name": f, "stream": True} if loop else f for f in files]}
        if sub:
            sounds[name]["subtitle"] = f"subtitles.endoverhaul.{name}"
            lang[f"subtitles.endoverhaul.{name}"] = sub
    book.write_text(json.dumps(sounds, indent=2, ensure_ascii=False) + "\n")
    words.write_text(json.dumps(lang, indent=2, ensure_ascii=False) + "\n")


if __name__ == "__main__":
    main()
