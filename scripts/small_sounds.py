"""The small sounds between a creature's calls (Rowen 2026-12-22: "they are just so dead between"), for mob-sounds.py.

Six kinds, played by client/SmallSounds: breath (as the drawn chest falls), sleep (the same asleep), fidget (as an antenna,
a frill or a finger twitches), shift (the body settles) murmur (its voice under its breath)
and greet (a few notes for one of its own; client/ClipSounds times it to the clip, and only the newest have one). Which creature has which,
and how far they carry, is sound/SmallTable.java; a kind it names must have a recipe here and the other way round.

They sit well under the calls: you notice them when it is quiet and you are close. Each keeps to its creature's family (the
voice of its calls, its shell, its cloth), and takes differ by where in a recording they are cut, not by pitch alone.
"""
import re
from functools import lru_cache
from pathlib import Path

import numpy as np

from sound_samples import bell, hit, hits, key, rec, recording
from sound_synth import SR, lowpass, mix, n_of, space

TABLE = Path(__file__).resolve().parent.parent / "src/main/java/io/github/rowena151/endoverhaul/sound/SmallTable.java"
KINDS = ("breath", "sleep", "fidget", "shift", "murmur", "greet")
SMALL, MORE = {}, {}
LIFT = 3  # dB on all of them: near a creature they stand clear of the biome's bed (about -43 to -54)


def reach():
    """Blocks each creature's small sounds carry, from the Java table."""
    return {m[1]: int(m[2]) for m in re.finditer(r'row\("(\w+)", (\d+),', TABLE.read_text())}


@lru_cache(maxsize=None)
def places(name, dur):
    """Where a stretch of dur seconds of a recording is worth hearing: starts whose level is up with the rest of it."""
    x, h = recording(name), n_of(0.05)
    level = np.sqrt(np.convolve(x**2, np.ones(h) / h, "same"))[::h]
    w = max(1, int(dur / 0.05))
    last = int((len(x) / SR - dur) / 0.05)
    if last <= 0:
        return [0.0]
    mean = np.array([level[i : i + w].mean() for i in range(last)])
    loud = np.array([np.abs(x[int(i * 0.05 * SR) : int((i * 0.05 + dur) * SR)]).max() for i in range(last)]) > 0.06 * np.abs(x).max()
    good = np.flatnonzero((mean > 0.45 * np.percentile(mean, 92)) & loud)
    return [i * 0.05 for i in (good if len(good) else [int(mean.argmax())])]


def part(R, v, name, dur, pitch=1.0, of=6, fade=(0.02, 0.08)):
    """The v-th of several different stretches of a recording, spread over all of it."""
    dur = min(dur, len(recording(name)) / SR - 0.02)
    at = places(name, round(dur, 2))
    return rec(name, at[int((v % of + R.uniform(0.2, 0.8)) / of * len(at))], dur, pitch, fade=fade)


def air(R, v, name, dur, pitch=1.0, dark=3000, of=6):
    """A breath out: it swells soon and trails off long."""
    out = dur / (pitch if np.isscalar(pitch) else np.mean([p for _, p in pitch]))
    return lowpass(part(R, v, name, dur, pitch, of, (0.28 * out, 0.6 * out)), dark, 1)


def bend(k, a, b, c):
    return [(0, k * a), (0.4, k * b), (1, k * c)]


def small(mob, **kinds):
    """small("mob", breath=(loudness, takes, recipe), ...)"""
    for kind, (db, takes, fn) in kinds.items():
        SMALL[f"{mob}.{kind}"] = (db + LIFT, takes, None, fn)


def more(event, *recipes):
    """More takes of a call that repeats, each cut from another stretch or another throat than those it has."""
    MORE[event] = recipes


def p(R, by=0.07):
    return R.uniform(1 - by, 1 + by)


# ---------------------------------------------------------------- with lungs

small("breath_grazer",
      breath=(-31, 6, lambda R, v: air(R, v, "pony", 0.9, 0.62 * p(R), 1500)),
      fidget=(-28, 5, lambda R, v: mix((part(R, v, "horse_nose", 0.5, 0.8 * p(R), 5, (0.02, 0.2)), 0, 1), (part(R, v, "cat_chew", 0.25, 0.7), 0.3, 0.35))),
      shift=(-31, 5, lambda R, v: mix((part(R, v, "bedsheet", 0.8, 0.6 * p(R), 5, (0.2, 0.4)), 0, 1), (part(R, v, "creak_b", 0.6, 0.45, 5, (0.15, 0.3)), 0.25, 0.4))),
      murmur=(-31, 6, lambda R, v: space(R, mix((part(R, v, "blown_bottle", 0.7, bend(p(R), 0.8, 0.95, 0.85), fade=(0.2, 0.4)), 0, 0.6), (part(R, v, ["cow_a", "cow_b"][v % 2], 0.45, 0.42 * p(R), fade=(0.2, 0.4)), 0.05, 1)), 0.8, 0.2, 1500)))
small("the_first",
      breath=(-37, 6, lambda R, v: air(R, v, "long_breath", 0.9, 0.75 * p(R), 1800)),
      fidget=(-34, 5, lambda R, v: [part(R, v, "knuckles", 0.3, 0.75 * p(R)), part(R, v, "bedsheet", 0.4, 0.8 * p(R), fade=(0.08, 0.2)), hit("knuckles", 5 + 2 * v, 0.15, 0.8), part(R, v, "leaves_crumple", 0.35, 0.6, fade=(0.08, 0.2)), hit("knuckles", 3 * v, 0.2, 0.65)][v]),
      shift=(-34, 5, lambda R, v: mix((part(R, v, "cloth_flap", 0.7, 0.55 * p(R), 5, (0.2, 0.4)), 0, 0.8), (part(R, v, "bedsheet", 0.8, 0.7, 5, (0.2, 0.4)), 0.15, 0.7))),
      murmur=(-33, 6, lambda R, v: space(R, lowpass(part(R, v, ["murmur_a", "murmur_b", "slow_voice"][v % 3], [0.4, 0.4, 0.8][v % 3], bend([0.5, 0.5, 0.95][v % 3] * p(R), 1, 0.94, 0.8), fade=(0.12, 0.3)), 900, 1), 0.7, 0.2, 1500)))
small("hollow",  # all it has is breath and a dry skin
      breath=(-33, 6, lambda R, v: space(R, mix((air(R, v, "long_breath", 1.1, 0.6 * p(R), 1600), 0, 1), (part(R, v, "whispers", 0.6, 0.55, fade=(0.3, 0.6)), 0.3, 0.3)), 0.8, 0.3, 1500)),
      fidget=(-34, 5, lambda R, v: mix((part(R, v, "paper_b", 0.3, 0.55 * p(R), 5, (0.05, 0.2)), 0, 1), (hit("knuckles", 4 * v, 0.12, 1.1), 0.15, 0.6))),
      shift=(-33, 5, lambda R, v: mix((part(R, v, "leaves_crumple", 0.8, 0.55 * p(R), 5, (0.25, 0.5)), 0, 1), (part(R, v, "creak_b", 0.4, 0.8, 5, (0.1, 0.2)), 0.5, 0.25))))
small("peeled",
      breath=(-32, 6, lambda R, v: mix((air(R, v, "zombie_breath", 0.7, 0.85 * p(R), 2600), 0, 1), (part(R, v, "cat_rasp", 0.4, 0.6, fade=(0.1, 0.4)), 0.1, 0.15))),
      fidget=(-30, 5, lambda R, v: mix((hits(R, "nutshell", 2 + v % 3, 0.06, 0.05, 0.9 * p(R)), 0, 1), (part(R, v, "lips_a", 0.2, 0.7), 0.1, 0.4))),
      shift=(-31, 5, lambda R, v: mix((part(R, v, "wet_cloth", 0.7, 0.75 * p(R), 5, (0.1, 0.3)), 0, 1), (hits(R, "knuckles", 2, 0.16, 0.12, 0.8), 0.2, 0.5))),
      murmur=(-29, 6, lambda R, v: space(R, rec(["murmur_a", "murmur_b", "slow_voice"][v % 3], [0.15, 0.2, 0.3, 0.9, 0.8, 1.6][v], [0.5, 0.5, 0.8][v % 3], [0.72, 0.7, 1.1][v % 3] * p(R), back=True, fade=(0.08, 0.25)), 0.5, 0.15, 2200)))
small("aberrant",  # two chests, never in step
      breath=(-32, 6, lambda R, v: mix((air(R, v, "zombie_breath", 0.7, 0.7 * p(R), 2200), 0, 1), (air(R, v + 3, "kept_breath", 0.6, 0.8, 2600), 0.45, 0.7))),
      fidget=(-30, 5, lambda R, v: mix((hits(R, "knuckles", 2 + v % 2, 0.1, 0.12, 0.7 * p(R)), 0, 1), (part(R, v, "meat", 0.3, 0.7), 0.12, 0.4))),
      shift=(-31, 5, lambda R, v: mix((part(R, v, "wet_cloth", 0.6, 0.6 * p(R), 5, (0.1, 0.3)), 0, 1), (part(R, v, "leaves_crumple", 0.5, 0.6, 5, (0.1, 0.3)), 0.3, 0.4))),
      murmur=(-29, 6, lambda R, v: space(R, mix((rec("murmur_b", [0.15, 0.4, 0.7, 0.95, 0.3, 0.55][v], 0.5, 0.55 * p(R), back=True, fade=(0.1, 0.3)), 0, 1), (rec("murmur_a", [0.9, 0.15, 0.4, 0.6, 1.1, 0.25][v], 0.5, 0.62 * p(R), fade=(0.1, 0.3)), 0.12, 0.8)), 0.5, 0.15, 1800)))
small("stilled",
      breath=(-33, 6, lambda R, v: air(R, v, ["breath_drown", "dying_breath", "long_breath"][v % 3], 0.8, 0.65 * p(R), 1300)),
      fidget=(-33, 5, lambda R, v: part(R, v, "chain_small", 0.3, 0.75 * p(R), 5, (0.01, 0.15))),
      shift=(-31, 5, lambda R, v: mix((part(R, v, "chain_ground", 0.6, 0.7 * p(R), 5, (0.1, 0.3)), 0.1, 0.8), (part(R, v, "bedsheet", 0.7, 0.65, 5, (0.15, 0.4)), 0, 0.7))),
      murmur=(-32, 6, lambda R, v: space(R, lowpass(part(R, v, ["slow_voice", "groan"][v % 2], 0.6, bend(p(R), 0.62, 0.66, 0.5), fade=(0.15, 0.4)), 800, 1), 0.7, 0.2, 1300)))
small("yoked",  # a muzzled ox under a load: its chest, its irons, its baskets
      breath=(-30, 6, lambda R, v: air(R, v, ["horse_blow", "pony"][v % 2], 0.8, 0.55 * p(R), 1300)),
      fidget=(-31, 5, lambda R, v: mix((part(R, v, "chain_small", 0.35, 0.6 * p(R), 5, (0.01, 0.15)), 0, 1), (part(R, v, "horse_nose", 0.35, 0.65, 5, (0.05, 0.2)), 0.12, 0.5))),
      shift=(-29, 5, lambda R, v: mix((part(R, v, "creak_a", 0.7, 0.6 * p(R), 5, (0.15, 0.3)), 0, 1), (part(R, v, "straw", 0.5, 0.7, 5, (0.1, 0.25)), 0.2, 0.5), (part(R, v, "chain_ground", 0.5, 0.55, 5, (0.1, 0.3)), 0.35, 0.35))),
      murmur=(-30, 6, lambda R, v: space(R, lowpass(part(R, v, ["cow_a", "cow_b"][v % 2], 0.5, bend(0.42 * p(R), 1, 1.08, 0.88), fade=(0.15, 0.4)), 900, 1), 0.7, 0.2, 1200)))
small("rasp",
      breath=(-37, 6, lambda R, v: air(R, v, "dog_nose", 0.25, 1.5 * p(R), 4200)),
      fidget=(-33, 5, lambda R, v: hits(R, "mints", 2 + v % 2, 0.05, 0.05, 1.5 * p(R))),
      shift=(-33, 5, lambda R, v: mix((part(R, v, "sandpaper", 0.25, 1.4 * p(R), 5, (0.04, 0.12)), 0, 0.8), (hits(R, "mints", 3, 0.05, 0.05, 1.3), 0.08, 0.7))),
      murmur=(-33, 6, lambda R, v: part(R, v, "gecko", 0.3, 1.1 * p(R), fade=(0.03, 0.12))))
small("wick",
      breath=(-35, 6, lambda R, v: air(R, v, "embers", 0.8, 0.9 * p(R), 2600)),
      fidget=(-33, 5, lambda R, v: mix((hit("embers", 3 * v, 0.12, 1.2 * p(R)), 0, 1), (part(R, v, "bell_charm", 0.25, 0.9, 5, (0.02, 0.2)), 0.05, 0.3))),
      shift=(-33, 5, lambda R, v: mix((part(R, v, "gate", 0.4, 0.8 * p(R), 5, (0.08, 0.25)), 0, 0.45), (part(R, v, "bedsheet", 0.5, 1.0, 5, (0.1, 0.3)), 0.05, 0.7))),
      murmur=(-31, 6, lambda R, v: space(R, part(R, v, ["dove", "pigeons"][v % 2], 0.35, bend(p(R), 1.1, 1.2, 0.95), fade=(0.06, 0.2)), 0.5, 0.18, 2800)))
small("vaulter",
      breath=(-33, 6, lambda R, v: air(R, v, "dog_nose", 0.4, 0.55 * p(R), 2400)),
      sleep=(-32, 5, lambda R, v: air(R, v, "snore", 1.0, 0.9 * p(R), 1500, 5)),
      fidget=(-33, 5, lambda R, v: mix((hit("pencils", 3 * v, 0.1, 1.25 * p(R)), 0, 0.8), (part(R, v, "leaf_pile", 0.15, 1.1, 5, (0.02, 0.08)), 0.03, 0.6))),
      shift=(-31, 5, lambda R, v: mix((part(R, v, ["creak_a", "creak_b"][v % 2], 0.6, 0.75 * p(R), 5, (0.12, 0.3)), 0, 1), (hits(R, "stump_hit", 2, 0.14, 0.12, 0.8), 0.25, 0.35))),
      murmur=(-30, 6, lambda R, v: [part(R, v, "pig_moan", 0.4, bend(p(R), 1.1, 1.3, 1.1), fade=(0.06, 0.2)), part(R, v, "cat_prr", 0.5, 0.8 * p(R), fade=(0.06, 0.2)), part(R, v, "creak_b", 0.4, bend(p(R), 1.2, 1.5, 1.1), fade=(0.05, 0.15))][v % 3]))
small("shardmole",
      breath=(-34, 6, lambda R, v: part(R, v, "dog_nose", 0.28, 1.35 * p(R), fade=(0.03, 0.1))),
      sleep=(-34, 5, lambda R, v: air(R, v, "snore", 0.9, 1.7 * p(R), 2600, 5)),
      fidget=(-32, 5, lambda R, v: mix((part(R, v, "dog_sniff", 0.3, 1.5 * p(R), 5, (0.01, 0.06)), 0, 1), (part(R, v, "dog_sniff", 0.2, 1.65 * p(R), 5, (0.01, 0.06)), 0.24, 0.7))),
      shift=(-33, 5, lambda R, v: mix((hits(R, "pebbles", 3, 0.07, 0.09, 1.4 * p(R)), 0, 0.8), (part(R, v, "sandpaper", 0.4, 1.0, 5, (0.08, 0.2)), 0.05, 0.6))),
      murmur=(-31, 6, lambda R, v: [part(R, v, "pig_grunt", 0.22, 1.5 * p(R)), part(R, v, "rat_b", 0.3, 0.7 * p(R), fade=(0.03, 0.1)), mix((part(R, v, "pig_grunt", 0.16, 1.6 * p(R)), 0, 1), (part(R, v + 2, "pig_grunt", 0.16, 1.75), 0.18, 0.7))][v % 3]))
small("shellless_shulker",
      breath=(-34, 6, lambda R, v: air(R, v, "breath_a", 0.5, 1.25 * p(R), 3000)),
      sleep=(-34, 5, lambda R, v: mix((air(R, v, "long_breath", 0.8, 1.1 * p(R), 1900, 5), 0, 1), (part(R, v, "dog_whine", 0.25, 0.9, 5, (0.08, 0.15)), 0.25, 0.12))),
      fidget=(-33, 5, lambda R, v: part(R, v, ["squid", "slime_b", "lips_a", "squid", "slime"][v], 0.22, 1.2 * p(R))),
      shift=(-31, 5, lambda R, v: part(R, v, ["wet_cloth", "slime_b"][v % 2], 0.6, 0.9 * p(R), 5, (0.1, 0.25))),
      murmur=(-31, 6, lambda R, v: part(R, v, ["dog_whine", "kitten_d", "dog_whine", "kitten_c", "dog_whine", "kitten_a"][v], 0.35, bend(p(R), 0.75, 0.85, 0.65), fade=(0.06, 0.18))))
small("end_brewer",
      breath=(-35, 6, lambda R, v: air(R, v, "kept_breath", 0.6, 1.1 * p(R), 2200)),
      sleep=(-33, 5, lambda R, v: mix((air(R, v, "snore", 1.0, 1.15 * p(R), 1800, 5), 0, 1), (part(R, v, "straw", 0.4, 0.8, 5, (0.1, 0.2)), 0.6, 0.3))),
      fidget=(-34, 5, lambda R, v: mix((hit(["bottle_clink", "glass_strings", "bottles_b"][v % 3], 2 * v, 0.2, 1.1 * p(R)), 0, 1), (part(R, v, "bubble_b", 0.2, 1.2), 0.1, 0.4))),
      shift=(-32, 5, lambda R, v: mix((part(R, v, "water_glass", 0.6, 0.8 * p(R), 5, (0.12, 0.3)), 0, 0.8), (hits(R, "bottles", 2, 0.15, 0.15, 1.1), 0.1, 0.5))),
      murmur=(-31, 6, lambda R, v: [part(R, v, "straw", 0.5, 0.7 * p(R), fade=(0.08, 0.2)), part(R, v, "swallow", 0.35, 0.95 * p(R)), part(R, v, "gargle", 0.45, 0.8 * p(R), fade=(0.08, 0.2))][v % 3]))
small("ingestor",
      breath=(-31, 6, lambda R, v: mix((air(R, v, "zombie_breath", 0.8, 0.6 * p(R), 1500), 0, 1), (part(R, v, "cat_chew", 0.3, 0.55), 0.3, 0.3))),
      fidget=(-30, 5, lambda R, v: part(R, v, ["cat_chew", "lips_a", "chew", "lips_b", "squelch"][v], 0.3, 0.6 * p(R))),
      shift=(-30, 5, lambda R, v: mix((part(R, v, "big_gurgle", 0.6, 0.6 * p(R), 5, (0.12, 0.3)), 0, 0.8), (part(R, v, "wet_cloth", 0.6, 0.55, 5, (0.1, 0.3)), 0.1, 0.7))),
      murmur=(-29, 6, lambda R, v: [part(R, v, "gurgle", 0.6, 0.55 * p(R), fade=(0.12, 0.3)), rec("burp", [0, 0.3, 0, 0, 0.6, 0][v], 0.7, 0.55 * p(R), fade=(0.06, 0.3)), part(R, v, "water_glass", 0.5, 0.45 * p(R), fade=(0.1, 0.3))][v % 3]))
small("tear_frog",
      fidget=(-34, 5, lambda R, v: part(R, v, ["lips_b", "lips_a", "wet_shake_a", "lips_c", "wet_shake_b"][v], 0.18, 1.2 * p(R))),
      shift=(-32, 5, lambda R, v: mix((part(R, v, "step_wet", 0.25, 1.3 * p(R), 5), 0, 1), (part(R, v, "wet_glass", 0.25, 1.1, 5), 0.14, 0.4))),
      murmur=(-31, 6, lambda R, v: [part(R, v, "frog_c", 0.16, 0.75 * p(R)), mix((part(R, v, "frog_c", 0.14, 0.9 * p(R)), 0, 0.7), (rec("frog_b", 0.02, 0.18, 1.0), 0.16, 0.6)), rec("frog", 0, 0.2, 0.62 * p(R))][v % 3]))
small("puffwisp",
      breath=(-36, 6, lambda R, v: air(R, v, ["long_breath", "gale"][v % 2], 0.9, 1.2 * p(R), 2800)),
      sleep=(-36, 5, lambda R, v: mix((air(R, v, "long_breath", 1.1, 0.95 * p(R), 1800, 5), 0, 1), (part(R, v, "blown_bottle", 0.6, 1.5, 5, (0.2, 0.3)), 0.2, 0.25))),
      fidget=(-36, 5, lambda R, v: part(R, v, "cloth_flap", 0.25, 1.3 * p(R), 5, (0.05, 0.15))),
      murmur=(-35, 6, lambda R, v: space(R, part(R, v, "blown_bottle", 0.7, bend(p(R), 2.3, 2.6, 2.0), fade=(0.1, 0.2)), 0.5, 0.25, 3200)))

# ---------------------------------------------------------------- dragons and their like


def great(R, v, k, breath="lion_breath"):
    """A chest you could stand in letting go: air, and the throat it drags over."""
    return mix((air(R, v, breath, 0.9, 0.55 * k, 1300), 0, 1), (air(R, v, "dog_pant_b", 0.6, 0.36 * k, 900), 0.1, 0.6), (part(R, v, "purr_b", 0.4, 0.35 * k, fade=(0.3, 0.6)), 0.2, 0.25))


def leather(R, v, k):
    """A wing folded over: membrane, and the finger bones in it."""
    return mix((part(R, v, "cloth_flap", 0.8, 0.45 * k, 5, (0.25, 0.6)), 0, 1), (part(R, v, "creak_b", 0.5, 0.42 * k, 5, (0.15, 0.4)), 0.3, 0.4), (part(R, v, "velvet_bag", 0.7, 0.5 * k, 5, (0.2, 0.5)), 0.1, 0.5))


small("cluster_dragon",
      breath=(-22, 6, lambda R, v: great(R, v, 0.9 * p(R))),
      fidget=(-24, 5, lambda R, v: mix((part(R, v, "horse_nose", 0.5, 0.42 * p(R), 5, (0.05, 0.4)), 0, 1), (part(R, v, "box_growl", 0.4, 0.5, 5, (0.1, 0.4)), 0.05, 0.4))),
      shift=(-22, 5, lambda R, v: mix((leather(R, v, 0.85 * p(R)), 0, 1), (part(R, v, "rock_bag", 0.7, 0.55, 5, (0.2, 0.5)), 0.2, 0.4))),
      murmur=(-20, 6, lambda R, v: space(R, part(R, v, ["purr_b", "throat_a", "low_growl"][v % 3], [0.9, 0.8, 1.1][v % 3], bend(p(R), 0.5, 0.6, 0.45), fade=(0.3, 0.8)), 0.9, 0.15, 1200)))
small("wild_dragon",  # a torn wing and a sour temper
      breath=(-23, 6, lambda R, v: mix((great(R, v, 1.05 * p(R)), 0, 1), (part(R, v, "cat_rasp", 0.4, 0.5, fade=(0.2, 0.4)), 0.15, 0.25))),
      fidget=(-24, 5, lambda R, v: part(R, v, ["dino_hiss", "horse_nose"][v % 2], 0.45, 0.6 * p(R), 5, (0.05, 0.4))),
      shift=(-23, 5, lambda R, v: mix((leather(R, v, 1.0 * p(R)), 0, 1), (part(R, v, "cloth_rip", 0.4, 0.5, 5, (0.1, 0.3)), 0.35, 0.25))),
      murmur=(-21, 6, lambda R, v: space(R, part(R, v, ["raptor_growl", "throat_b", "cat_growl"][v % 3], 0.8, bend(p(R), 0.65, 0.75, 0.55), fade=(0.2, 0.6)), 0.8, 0.15, 1700)))
small("sky_dragon",
      breath=(-24, 6, lambda R, v: mix((great(R, v, 1.0 * p(R)), 0, 0.8), (part(R, v, "gale", 0.9, 0.7, fade=(0.4, 0.8)), 0, 0.4))),
      fidget=(-26, 5, lambda R, v: part(R, v, "cloth_flap", 0.35, 0.7 * p(R), 5, (0.05, 0.3))),
      shift=(-24, 5, lambda R, v: leather(R, v, 1.15 * p(R))),
      murmur=(-22, 6, lambda R, v: space(R, part(R, v, ["wolf", "purr_b", "howler"][v % 3], 0.8, bend(p(R), 0.42, 0.52, 0.38), fade=(0.4, 0.8)), 1.1, 0.25, 1500)))
small("young_dragon",
      breath=(-30, 6, lambda R, v: air(R, v, "dog_pant", 0.45, 0.8 * p(R), 2600)),
      fidget=(-29, 5, lambda R, v: part(R, v, ["horse_nose", "dog_nose"][v % 2], 0.3, 1.1 * p(R), 5, (0.02, 0.12))),
      shift=(-29, 5, lambda R, v: part(R, v, "cloth_flap", 0.5, 0.95 * p(R), 5, (0.08, 0.25))),
      murmur=(-27, 6, lambda R, v: part(R, v, ["purr_b", "kitten_b", "cat_prr"][v % 3], [0.7, 0.4, 0.6][v % 3], bend(p(R), 0.85, 1.05, 0.8), fade=(0.06, 0.2))))
small("wyrm",
      breath=(-30, 6, lambda R, v: air(R, v, ["dino_hiss", "lion_breath"][v % 2], 0.8, 0.85 * p(R), 3000)),
      fidget=(-31, 5, lambda R, v: part(R, v, "paper_b", 0.3, 0.8 * p(R), 5, (0.05, 0.15))),
      shift=(-29, 5, lambda R, v: mix((part(R, v, "sandpaper", 1.0, 0.6 * p(R), 5, (0.3, 0.6)), 0, 1), (part(R, v, "stones_a", 0.4, 0.8, 5, (0.05, 0.2)), 0.4, 0.3))),
      murmur=(-28, 6, lambda R, v: part(R, v, ["cat_growl", "purr_b", "throat_b"][v % 3], 0.7, bend(p(R), 0.8, 0.95, 0.75), fade=(0.15, 0.4))))
small("elder_wyrm",
      breath=(-25, 6, lambda R, v: great(R, v, 0.95 * p(R), "long_breath")),
      fidget=(-27, 5, lambda R, v: part(R, v, "leaves_crumple", 0.4, 0.45 * p(R), 5, (0.1, 0.4))),
      shift=(-24, 5, lambda R, v: mix((part(R, v, "sandpaper", 1.1, 0.4 * p(R), 5, (0.6, 1.1)), 0, 1), (part(R, v, "rock_bag", 0.8, 0.5, 5, (0.3, 0.6)), 0.5, 0.5))),
      murmur=(-23, 6, lambda R, v: space(R, part(R, v, ["purr_b", "purr", "low_growl"][v % 3], 1.0, bend(p(R), 0.42, 0.48, 0.38), fade=(0.5, 1.0)), 0.8, 0.15, 1100)))
small("wyrm_shadow",  # it is hardly there: air where a throat was
      breath=(-34, 6, lambda R, v: space(R, air(R, v, "gale", 0.9, 0.8 * p(R), 1700), 0.9, 0.35, 1500)),
      fidget=(-34, 5, lambda R, v: part(R, v, "cloth_flap", 0.35, 0.75 * p(R), 5, (0.1, 0.3))),
      murmur=(-32, 6, lambda R, v: space(R, part(R, v, ["howler", "wolf"][v % 2], 0.6, bend(p(R), 0.5, 0.56, 0.42), fade=(0.4, 0.7)), 1.2, 0.5, 1200)))
small("void_drifter",
      breath=(-30, 6, lambda R, v: mix((air(R, v, "long_breath", 0.8, 0.7 * p(R), 1700), 0, 1), (part(R, v, "water_glass", 0.4, 0.7), 0.35, 0.25))),
      fidget=(-31, 5, lambda R, v: part(R, v, ["wet_cloth", "wave_slap", "splash_b", "wet_cloth", "splash_a"][v], 0.3, 0.9 * p(R), 5, (0.03, 0.15))),
      shift=(-30, 5, lambda R, v: part(R, v, "water_basin", 0.8, 0.8 * p(R), 5, (0.2, 0.4))),
      murmur=(-29, 6, lambda R, v: space(R, part(R, v, ["dove", "wolf", "cow_b"][v % 3], [0.4, 0.5, 0.5][v % 3], bend(p(R), 0.5, 0.58, 0.42), fade=(0.15, 0.4)), 1.0, 0.3, 1700)))

# ---------------------------------------------------------------- Crawlers and other small shells


def legs(R, name, k, count=4):
    return hits(R, name, count, 0.075, 0.06, k, slow=1.12)


small("seam_crawler",
      breath=(-37, 6, lambda R, v: air(R, v, "cat_rasp", 0.4, 1.0 * p(R), 3200)),
      sleep=(-36, 5, lambda R, v: air(R, v, "cat_rasp", 0.7, 0.7 * p(R), 2000, 5)),
      fidget=(-33, 5, lambda R, v: hits(R, "stone_taps", 1 + v % 3, 0.06, 0.05, 1.6 * p(R))),
      shift=(-31, 5, lambda R, v: mix((legs(R, "stone_taps", 1.25 * p(R)), 0, 1), (part(R, v, "rainstick", 0.5, 0.9, 5, (0.1, 0.3)), 0.12, 0.35))),
      murmur=(-31, 6, lambda R, v: mix((part(R, v, ["cat_growl", "ground"][v % 2], 0.35, 1.45 * p(R), fade=(0.05, 0.15)), 0, 0.8), (hits(R, "stone_taps", 2, 0.05, 0.05, 1.5), 0.12, 0.6))))
small("chorus_crawler",
      breath=(-38, 6, lambda R, v: air(R, v, "cat_rasp", 0.35, 1.25 * p(R), 2600)),
      sleep=(-37, 5, lambda R, v: mix((air(R, v, "creak_b", 0.7, 0.55 * p(R), 1500, 5), 0, 1), (hit("pencils", 3 * v, 0.08, 0.8), 0.5, 0.3))),
      fidget=(-34, 5, lambda R, v: hits(R, "pencils", 1 + v % 3, 0.055, 0.06, 1.35 * p(R))),
      shift=(-32, 5, lambda R, v: mix((legs(R, "pencils", 0.95 * p(R)), 0, 1), (part(R, v, "leaf_pile", 0.4, 0.9, 5, (0.05, 0.2)), 0.1, 0.35))),
      murmur=(-32, 6, lambda R, v: mix((part(R, v, ["cricket", "purr_b", "ant"][v % 3], 0.3, [0.36, 1.3, 0.8][v % 3] * p(R), fade=(0.05, 0.15)), 0, 0.9), (part(R, v, "creak_a", 0.2, 1.4, fade=(0.03, 0.1)), 0.18, 0.35))))
small("chime_crawler",  # in tune with each other: see its calls in mob-sounds.py
      breath=(-38, 6, lambda R, v: air(R, v, "sing_glass", 0.5, key([3, 5, 2][v % 3]) / 1112, 2600)),
      sleep=(-38, 5, lambda R, v: air(R, v, "sing_glass", 0.9, key([0, 2, 0, 3, 1][v]) / 1112, 1700, 5)),
      fidget=(-35, 5, lambda R, v: mix((bell("tiny_chimes_a", [8, 10, 7, 9, 6][v], 0.25), 0, 1), (hit("flasks", 2 * v, 0.06, 1.3), 0.05, 0.3))),
      shift=(-33, 5, lambda R, v: mix((lowpass(legs(R, "flasks", 1.3), 3200), 0, 1), (bell("water_glass", [5, 3, 6, 5, 7][v], 0.5), 0.1, 0.4))),
      murmur=(-34, 6, lambda R, v: mix(*[(bell("tiny_chimes_a", n, 0.45), 0.14 * i, 1 - 0.3 * i) for i, n in enumerate([(5, 6), (8, 7), (7, 8), (6, 5), (5, 8), (10, 8)][v])])))
small("chainbound_crawler",
      fidget=(-32, 5, lambda R, v: part(R, v, "chain_small", 0.2, 1.05 * p(R), 5, (0.01, 0.1))),
      shift=(-30, 5, lambda R, v: mix((legs(R, "stone_taps", 0.95 * p(R)), 0, 0.8), (part(R, v, "chain_ground", 0.5, 0.95, 5, (0.08, 0.2)), 0.08, 0.7))),
      murmur=(-30, 6, lambda R, v: mix((part(R, v, ["cat_growl", "metal_creak"][v % 2], 0.4, [0.85, 0.8][v % 2] * p(R), fade=(0.08, 0.2)), 0, 1), (hit("chain_small", 3 * v, 0.12, 1.1), 0.25, 0.4))))
small("knucklebone",
      breath=(-38, 6, lambda R, v: mix((air(R, v, "straw", 0.3, 0.8 * p(R), 2600), 0, 1), (hit("bones_rattle", 3 * v, 0.06, 1.3 * p(R)), 0.18, 0.2))),
      fidget=(-35, 5, lambda R, v: hits(R, "nutshell", 2 + v % 2, 0.05, 0.03, 1.7 * p(R))),
      shift=(-32, 5, lambda R, v: mix((legs(R, "nutshell", 1.4 * p(R)), 0, 0.8), (hit("bones_rattle", 3 * v, 0.25, 0.85 * p(R)), 0.12, 0.7), (part(R, v, "rock_scrape", 0.3, 1.3 * p(R), 5, (0.05, 0.15)), 0.08, 0.3))),
      murmur=(-33, 6, lambda R, v: mix((hits(R, ["knuckles", "nutshell"][v % 2], 4 + v % 3, 0.045, 0.04, 1.6 * p(R)), 0, 1), (part(R, v, "creak_a", 0.2, 1.5 * p(R)), 0.1, 0.3))))
small("great_crab",
      breath=(-32, 6, lambda R, v: mix((air(R, v, "horse_blow", 0.7, 0.5 * p(R), 1500), 0, 1), (hit("bones_rattle", 3 * v, 0.1, 0.6 * p(R)), 0.3, 0.2))),
      fidget=(-30, 5, lambda R, v: hits(R, "nutshell", 2 + v % 2, 0.08, 0.04, 0.75 * p(R))),
      shift=(-26, 5, lambda R, v: mix((legs(R, "nutshell", 0.7 * p(R)), 0, 0.7), (hit("bones_rattle", 3 * v, 0.35, 0.5 * p(R)), 0.12, 0.8), (part(R, v, "creak_a", 0.5, 0.55 * p(R), 5, (0.1, 0.2)), 0.1, 0.5))),
      murmur=(-27, 6, lambda R, v: mix((hits(R, ["knuckles", "nutshell"][v % 2], 5 + v % 3, 0.08, 0.05, 0.7 * p(R)), 0, 1), (part(R, v, "pig_grunt", 0.3, 0.5 * p(R), 6, (0.05, 0.15)), 0.15, 0.6))))
small("the_gathered",
      breath=(-30, 6, lambda R, v: mix((air(R, v, "dying_breath", 1.0, 0.5 * p(R), 1700), 0, 1), (air(R, v + 2, "dying_breath", 0.9, 0.62 * p(R), 1700), 0.35, 0.6))),
      fidget=(-29, 5, lambda R, v: hits(R, "knuckles", 3 + v % 3, 0.1, 0.1, 0.65 * p(R))),
      shift=(-26, 5, lambda R, v: mix((hits(R, "knuckles", 6, 0.09, 0.1, 0.55 * p(R)), 0, 0.8), (part(R, v, "creak_b", 0.6, 0.5 * p(R), 5, (0.1, 0.25)), 0.05, 0.6))),
      murmur=(-28, 6, lambda R, v: part(R, v, "whispers", 0.9, 0.62 * p(R), 6, (0.2, 0.35))))
small("true_wyrm",
      breath=(-22, 6, lambda R, v: mix((air(R, v, "long_breath", 2.2, 0.36 * p(R), 1500), 0, 1), (air(R, v, "gale", 1.8, 0.5 * p(R), 1200), 0.2, 0.5))),
      fidget=(-23, 5, lambda R, v: hits(R, "ceramic_c", 3 + v % 3, 0.11, 0.1, 0.55 * p(R))),
      shift=(-20, 5, lambda R, v: mix((hits(R, "ceramic_c", 9, 0.08, 0.1, 0.5 * p(R)), 0, 0.8), (part(R, v, "creak_a", 0.9, 0.36 * p(R), 5, (0.2, 0.4)), 0.05, 0.6))),
      murmur=(-21, 6, lambda R, v: part(R, v, ["cow_b", "purr"][v % 2], 1.0, 0.36 * p(R), 6, (0.3, 0.45))))
small("scutter",
      breath=(-39, 6, lambda R, v: air(R, v, "dog_nose", 0.25, 1.7 * p(R), 4200)),
      sleep=(-38, 5, lambda R, v: air(R, v, "snore", 0.7, 2.1 * p(R), 3200, 5)),
      fidget=(-36, 5, lambda R, v: hits(R, "mints", 2 + v % 2, 0.045, 0.03, 1.7 * p(R))),
      shift=(-34, 5, lambda R, v: hits(R, ["mints", "nutshell"][v % 2], 6, 0.038, 0.035, 1.5 * p(R))),
      murmur=(-34, 6, lambda R, v: [part(R, v, "rat_b", 0.18, 1.05 * p(R)), part(R, v, "gecko", 0.25, 1.3 * p(R)), part(R, v, "rat_a", 0.16, 0.95 * p(R))][v % 3]))
small("chorus_moth",
      breath=(-42, 6, lambda R, v: air(R, v, "moth_wings", 0.35, 0.55 * p(R), 2600)),
      sleep=(-42, 5, lambda R, v: air(R, v, "moth_wings", 0.5, 0.42 * p(R), 1600, 5)),
      fidget=(-39, 5, lambda R, v: part(R, v, "ant", 0.14, 1.5 * p(R), 5, (0.02, 0.05))),
      shift=(-37, 5, lambda R, v: part(R, v, ["cage_wings", "moth_wings"][v % 2], 0.4, 1.15 * p(R), 5, (0.05, 0.2))))

# ---------------------------------------------------------------- in the air

small("skyray",
      fidget=(-33, 5, lambda R, v: part(R, v, "cloth_flap", 0.3, 0.95 * p(R), 5, (0.06, 0.2))),
      shift=(-31, 5, lambda R, v: part(R, v, ["cloth_flap", "whoosh_long"][v % 2], 0.7, 0.75 * p(R), 5, (0.3, 0.5))),
      murmur=(-32, 6, lambda R, v: space(R, part(R, v, ["howler", "dove"][v % 2], 0.4, bend(p(R), 1.0, 1.15, 0.85), fade=(0.1, 0.25)), 0.9, 0.35, 2600)))
small("moonfish",
      fidget=(-35, 5, lambda R, v: part(R, v, ["bubble_a", "bubble_b"][v % 2], 0.2, 1.5 * p(R))),
      shift=(-33, 5, lambda R, v: part(R, v, "fizz", 0.5, 0.7 * p(R), 5, (0.15, 0.3))),
      murmur=(-33, 6, lambda R, v: space(R, mix((part(R, v, "straw", 0.3, 1.2 * p(R), fade=(0.04, 0.12)), 0, 1), (part(R, v, "bell_charm", 0.3, 0.7, fade=(0.08, 0.25)), 0.1, 0.25)), 0.6, 0.25, 3600)))
small("skylance",
      fidget=(-35, 5, lambda R, v: part(R, v, "swish_a", 0.2, 1.6 * p(R), 5, (0.03, 0.1))),
      shift=(-34, 5, lambda R, v: part(R, v, "whoosh_long", 0.6, 1.3 * p(R), 5, (0.15, 0.25))),
      murmur=(-34, 6, lambda R, v: space(R, part(R, v, ["sing_glass", "starling"][v % 2], 0.4, bend(p(R), 1.1, 1.3, 1.0), fade=(0.1, 0.2)), 0.6, 0.25, 4200)))
small("gloamfish",
      fidget=(-35, 5, lambda R, v: part(R, v, ["lips_b", "bubble_b", "lips_c", "bubble_a", "lips_a"][v], 0.2, 0.8 * p(R))),
      shift=(-34, 5, lambda R, v: part(R, v, "water_basin", 0.5, 0.9 * p(R), 5, (0.15, 0.25))),
      murmur=(-33, 6, lambda R, v: space(R, part(R, v, ["straw", "blown_bottle"][v % 2], 0.4, [0.7, 1.1][v % 2] * p(R), fade=(0.1, 0.25)), 0.8, 0.35, 1900)))
# the water sisters: heard through water, so dark and round
small("tideray",
      fidget=(-34, 5, lambda R, v: part(R, v, "wet_cloth", 0.3, 0.75 * p(R), 5, (0.08, 0.2))),
      shift=(-32, 5, lambda R, v: lowpass(part(R, v, ["water_basin", "water_shore"][v % 2], 0.7, 0.62 * p(R), 5, (0.3, 0.5)), 1600, 1)),
      murmur=(-33, 6, lambda R, v: space(R, lowpass(part(R, v, ["howler", "dove"][v % 2], 0.45, bend(p(R), 0.62, 0.72, 0.52), fade=(0.15, 0.35)), 1200, 1), 1.0, 0.35, 1500)))
small("bellfish",
      fidget=(-35, 5, lambda R, v: part(R, v, ["bubble_a", "lips_b"][v % 2], 0.2, 0.9 * p(R))),
      shift=(-33, 5, lambda R, v: lowpass(part(R, v, "water_glass", 0.5, 0.55 * p(R), 5, (0.15, 0.3)), 1800, 1)),
      murmur=(-33, 6, lambda R, v: space(R, mix((part(R, v, "gargle", 0.4, 0.6 * p(R), fade=(0.08, 0.2)), 0, 1), (part(R, v, "sing_glass", 0.5, 0.5, fade=(0.15, 0.3)), 0.1, 0.2)), 0.8, 0.3, 1900)))
small("deepwisp",
      breath=(-35, 6, lambda R, v: lowpass(part(R, v, ["water_basin", "water_shore"][v % 2], 0.9, 0.5 * p(R), fade=(0.35, 0.6)), 1100, 1)),
      fidget=(-35, 5, lambda R, v: part(R, v, ["balloon", "bubble_b"][v % 2], 0.25, 0.7 * p(R), 5, (0.04, 0.12))),
      murmur=(-34, 6, lambda R, v: space(R, mix((part(R, v, "blown_bottle", 0.7, bend(p(R), 0.9, 1.05, 0.8), fade=(0.2, 0.35)), 0, 1), (part(R, v, "bubble_a", 0.2, 0.7), 0.3, 0.25)), 1.0, 0.35, 1700)))
small("reedlance",
      fidget=(-34, 5, lambda R, v: mix((part(R, v, "leaves_crumple", 0.25, 0.7 * p(R), 5, (0.05, 0.15)), 0, 0.7), (part(R, v, "bubble_b", 0.15, 1.1), 0.1, 0.6))),
      shift=(-33, 5, lambda R, v: mix((part(R, v, "water_basin", 0.5, 0.75 * p(R), 5, (0.15, 0.3)), 0, 1), (part(R, v, "creak_a", 0.3, 0.7, 5, (0.08, 0.15)), 0.1, 0.35))),
      murmur=(-34, 6, lambda R, v: space(R, part(R, v, ["creak_b", "tree_creak"][v % 2], 0.35, bend(p(R), 0.8, 0.95, 0.7), fade=(0.08, 0.2)), 0.8, 0.3, 1700)))
small("void_mote",
      fidget=(-42, 5, lambda R, v: part(R, v, "bell_charm", 0.25, 1.35 * p(R), 5, (0.03, 0.18))),
      murmur=(-42, 6, lambda R, v: space(R, part(R, v, ["chime_run", "glass_strings"][v % 2], 0.4, 1.25 * p(R), fade=(0.12, 0.25)), 0.8, 0.4, 5200)))
small("onlooker",
      fidget=(-34, 5, lambda R, v: part(R, v, ["lips_a", "squid", "lips_b", "wet_glass", "lips_c"][v], 0.18, 0.85 * p(R))),
      shift=(-33, 5, lambda R, v: part(R, v, ["balloon", "wet_glass"][v % 2], 0.6, 0.55 * p(R), 5, (0.15, 0.4))),
      murmur=(-33, 6, lambda R, v: space(R, part(R, v, ["blown_bottle", "bowed_glass"][v % 2], 0.7, [0.75, 0.42][v % 2] * p(R), fade=(0.3, 0.5)), 1.0, 0.3, 1900)))

# ---------------------------------------------------------------- stone, iron and jelly


def stone(R, v, k):
    """Stone that takes its weight again: a grind, and grit let go of."""
    return mix((part(R, v, "rock_scrape", 0.45, 0.55 * k, 5, (0.15, 0.4)), 0, 1), (part(R, v, "rock_bag", 0.6, 0.75 * k, 5, (0.1, 0.4)), 0.2, 0.7), (hit("rocks", 2 * v, 0.25, 0.7 * k), 0.05, 0.8), (part(R, v, "pebbles", 0.5, 0.8 * k, 5, (0.05, 0.3)), 0.45, 0.35))


small("threshold_keeper",
      fidget=(-29, 5, lambda R, v: mix((hits(R, "pebbles", 2 + v % 3, 0.09, 0.12, 0.7 * p(R)), 0, 1), (hit("chain_small", 2 * v, 0.2, 0.7), 0.08, 0.4))),
      shift=(-26, 5, lambda R, v: space(R, mix((stone(R, v, 0.85 * p(R)), 0, 1), (part(R, v, "chain_ground", 0.6, 0.6, 5, (0.2, 0.4)), 0.25, 0.5)), 0.6, 0.18, 1800)))
small("custodian",
      fidget=(-30, 5, lambda R, v: mix((hit("ceramic_d", v, 0.25, 0.7 * p(R)), 0, 0.7), (part(R, v, "rainstick", 0.4, 0.8, 5, (0.05, 0.25)), 0.06, 0.6))),
      shift=(-27, 5, lambda R, v: space(R, stone(R, v, 1.0 * p(R)), 0.8, 0.25, 1700)))
small("shellward",
      fidget=(-31, 5, lambda R, v: hits(R, "stones_c", 1 + v % 2, 0.1, 0.12, 1.1 * p(R))),
      shift=(-29, 5, lambda R, v: stone(R, v, 1.35 * p(R))),
      murmur=(-31, 6, lambda R, v: part(R, v, ["tree_creak", "throat_a"][v % 2], 0.5, [0.9, 0.62][v % 2] * p(R), fade=(0.1, 0.3))))
small("lith",
      fidget=(-29, 5, lambda R, v: mix((part(R, v, "rainstick", 0.8, 0.75 * p(R), 5, (0.1, 0.6)), 0, 1), (hits(R, "pebbles", 2, 0.16, 0.12, 0.8), 0.1, 0.5))),
      shift=(-26, 5, lambda R, v: space(R, stone(R, v, 0.72 * p(R)), 0.7, 0.18, 1300)))
small("tear_cube",
      shift=(-32, 5, lambda R, v: part(R, v, ["slime", "slime_b", "squelch", "slime_b", "slime"][v], 0.45, 0.75 * p(R), 5, (0.05, 0.2))),
      murmur=(-32, 6, lambda R, v: part(R, v, ["bubble_a", "plop", "fizz", "bubble_b", "straw", "gurgle"][v], 0.3, 0.7 * p(R), fade=(0.03, 0.12))))

# ---------------------------------------------------------------- more takes of the calls you hear most


def takes(event, *recipes):
    more(event, *[(lambda R, v, fn=fn, i=i: fn(R, i)) for i, fn in enumerate(recipes)])


# ---------------------------------------------------------------- greetings: up in pitch and over soon, warmer than its call

small("stilled", greet=(-28, 5, lambda R, v: space(R, lowpass(part(R, v, ["slow_voice", "groan"][v % 2], 0.7, bend(p(R), 0.62, 0.78, 0.7), 5, (0.1, 0.35)), 1300, 1), 0.7, 0.22, 1600)))
small("wick", greet=(-29, 5, lambda R, v: space(R, mix((part(R, v, ["dove", "pigeons"][v % 2], 0.45, bend(1.15 * p(R), 0.9, 1.1, 1.2), 5, (0.06, 0.2)), 0, 1), (part(R, v, "bell_charm", 0.4, 0.8, 5, (0.05, 0.3)), 0.25, 0.25)), 0.7, 0.25, 3200)))
small("yoked", greet=(-26, 5, lambda R, v: space(R, mix((part(R, v, ["cow_a", "cow_b"][v % 2], 0.6, bend(0.52 * p(R), 0.9, 1.15, 1.0), 5, (0.12, 0.35)), 0, 1), (air(R, v, "horse_blow", 0.4, 0.65, 1700, 5), 0.8, 0.45)), 0.9, 0.24, 1600)))
small("knucklebone", greet=(-28, 5, lambda R, v: mix((hits(R, "bones_rattle", 2 + v % 2, 0.13, 0.03, 1.25 * p(R)), 0, 0.9), (hits(R, "nutshell", 4 + v % 3, 0.05, 0.03, 1.7 * p(R)), 0.18, 0.7))))
small("rasp", greet=(-28, 5, lambda R, v: space(R, mix((rec("gecko", [0.08, 2.68, 0.4][v % 3], 0.16, bend(1.15 * p(R), 0.9, 1.1, 1.2), fade=(0.01, 0.06)), 0, 1), (rec("gecko", [2.68, 0.4, 0.08][v % 3], 0.16, bend(1.35 * p(R), 0.9, 1.1, 1.2), fade=(0.01, 0.06)), 0.17, 0.9)), 0.4, 0.18, 5200)))
small("tideray", greet=(-29, 5, lambda R, v: space(R, lowpass(part(R, v, ["dove", "howler"][v % 2], 0.6, bend(p(R), 0.6, 0.85, 0.78), 5, (0.12, 0.3)), 1700, 1), 1.1, 0.35, 1700)))
small("bellfish", greet=(-29, 5, lambda R, v: space(R, mix((part(R, v, "gargle", 0.3, 0.8 * p(R), 5, (0.04, 0.15)), 0, 0.8), (part(R, v, "crystal_bell", 0.8, 0.5 * p(R), 5, (0.08, 0.6)), 0.12, 0.4)), 1.0, 0.3, 2200)))
small("deepwisp", greet=(-30, 5, lambda R, v: space(R, part(R, v, "blown_bottle", 0.9, bend(p(R), 1.0, 1.35, 1.2), 5, (0.15, 0.35)), 1.1, 0.35, 1900)))
small("reedlance", greet=(-30, 5, lambda R, v: space(R, mix((part(R, v, ["creak_a", "tree_creak"][v % 2], 0.3, bend(p(R), 0.8, 1.1, 1.2), 5, (0.05, 0.12)), 0, 1), (part(R, v, "bubble_a", 0.2, 1.1), 0.25, 0.5)), 0.8, 0.3, 2100)))


def calls(event, n, fn):
    takes(event, *[fn] * n)


calls("seam_crawler.ambient", 4, lambda R, v: mix((hits(R, "stone_taps", 3 + v, [0.05, 0.11, 0.06, 0.09][v], 0.07, 1.2 * p(R), slow=[1.2, 0.8, 1, 1.1][v]), 0, 1), (part(R, v, ["cat_rasp", "raptor_growl"][v % 2], 0.45, 1.5 * p(R), 4, (0.05, 0.2)), [0.25, 0, 0.3, 0.05][v], 0.4)))
calls("chorus_crawler.ambient", 4, lambda R, v: mix((hits(R, ["pencils", "wood_tap"][v % 2], 3 + v, [0.1, 0.06, 0.05, 0.12][v], 0.09, 0.9 * p(R), slow=[0.85, 1.2, 1, 0.9][v]), 0, 1), (part(R, v, ["creak_b", "purr_b"][v % 2], 0.5, [0.95, 1.2][v % 2] * p(R), 4, (0.08, 0.2)), [0.3, 0.1, 0.25, 0][v], 0.45)))
calls("chime_crawler.ambient", 4, lambda R, v: mix(*[(bell(["water_glass", "tiny_chimes_a"][v % 2], n, 0.8), [0.17, 0.1, 0.12, 0.2][v] * i, 0.9 - 0.2 * i) for i, n in enumerate([(3, 6, 5), (10, 8), (5, 3, 2), (7, 10)][v])], (lowpass(hits(R, "flasks", 3 + v % 2, 0.07, 0.06, 1.3, spread=0.02), 3200), 0.1, 0.3)))
calls("chainbound_crawler.ambient", 4, lambda R, v: mix((part(R, v, ["cat_rasp", "metal_creak"][v % 2], 0.7, [0.8, 0.75][v % 2] * p(R), 4, (0.08, 0.3)), 0.05, 0.9), (part(R, v, "chain_small", 0.6, 0.9 * p(R), 4, (0.02, 0.25)), 0, 0.6)))
calls("the_first.ambient", 5, lambda R, v: space(R, mix((rec(["slow_voice", "murmur_a", "slow_voice", "murmur_b", "groan"][v], [1.3, 0.3, 0.8, 0.35, 1.0][v], [1.5, 0.95, 1.6, 0.9, 1.6][v], bend([0.95, 0.5, 1.05, 0.55, 0.8][v] * p(R, 0.04), [1, 0.92, 1.05, 1.08, 0.95][v], [1.1, 1.04, 0.92, 0.95, 1.05][v], [0.84, 0.98, 0.86, 0.84, 0.8][v]), fade=(0.06, 0.3)), 0, 1),
                                                         (rec(["slow_voice", "murmur_a", "slow_voice", "murmur_b", "groan"][v], [1.3, 0.3, 0.8, 0.35, 1.0][v], [1.0, 0.7, 1.1, 0.6, 1.1][v], [0.63, 0.34, 0.7, 0.37, 0.54][v], fade=(0.1, 0.4)), 0.02, 0.5)), 0.9, 0.25, 2000))
calls("hollow.ambient", 3, lambda R, v: space(R, mix((air(R, v, ["dying_breath", "breath_drown", "zombie_breath"][v], 1.3, 0.62 * p(R), 1900, 3), 0, 1), (part(R, v, "whispers", 0.9, 0.6, 3, (0.4, 0.8)), 0.2, 0.4)), 0.9, 0.35, 1900))
calls("peeled.ambient", 4, lambda R, v: space(R, mix((rec(["murmur_b", "slow_voice", "murmur_a", "groan"][v], [0.7, 1.2, 0.35, 2.0][v], [0.9, 1.4, 1.1, 1.2][v], [0.62, 0.95, 0.78, 0.8][v] * p(R), back=True, fade=(0.1, 0.12)), 0, 1), (part(R, v, ["cat_rasp", "whispers"][v % 2], 0.9, 0.7, 4, (0.2, 0.3)), 0.1, 0.45)), 0.6, 0.2, 2600))
calls("aberrant.ambient", 4, lambda R, v: space(R, mix((rec("murmur_a", [0.25, 0.5, 0.15, 0.8][v], 0.95, [0.52, 0.6, 0.48, 0.55][v] * p(R), back=True, fade=(0.08, 0.15)), 0, 1), (rec("slow_voice", [0.4, 1.2, 1.6, 0.8][v], 1.3, [0.85, 0.78, 0.9, 0.7][v] * p(R), fade=(0.1, 0.3)), 0.05, 0.8)), 0.6, 0.2, 2200))
calls("cluster_dragon.growl", 3, lambda R, v: space(R, mix((rec(["throat_a", "lion_a", "throat_b"][v], [0, 0.1, 0][v], [1.0, 1.7, 1.2][v], bend([0.55, 0.6, 0.6][v] * p(R, 0.04), 1, 1.15, 0.8), fade=(0.1, 0.5)), 0, 1), (part(R, v, "purr_b", 0.8, 0.4, 3, (0.3, 0.8)), 0.1, 0.5), (air(R, v, "lion_breath", 1.0, 0.55, 1500, 3), 0.9, 0.4)), 1.2, 0.22, 2000))
calls("wild_dragon.growl", 3, lambda R, v: space(R, mix((rec(["throat_b", "cat_growl", "lion_b"][v], [0, 1.4, 0.1][v], [1.3, 1.4, 1.2][v], bend([0.8, 0.6, 0.85][v] * p(R, 0.04), 1, 1.2, 0.78), fade=(0.05, 0.4)), 0, 1), (part(R, v, "cat_rasp", 0.8, 0.8, 3, (0.1, 0.4)), 0.05, 0.6)), 0.9, 0.2, 2600))
calls("sky_dragon.growl", 3, lambda R, v: space(R, mix((rec(["howler", "wolf", "throat_a"][v], [0.8, 0.8, 0][v], [1.5, 1.6, 1.0][v], bend([0.6, 0.6, 0.65][v] * p(R, 0.04), 1, 1.25, 0.8), fade=(0.2, 0.8)), 0, 1), (part(R, v, "gale", 1.6, 0.9, 3, (0.5, 0.8)), 0, 0.35)), 1.5, 0.3, 2300))
calls("young_dragon.ambient", 4, lambda R, v: space(R, mix((part(R, v, ["cat_prr", "purr_b"][v % 2], 0.7, 1.2 * p(R), 4, (0.05, 0.2)), 0, 0.9), (rec(["kitten_a", "kitten_c", "kitten_b", "kitten_d"][v], 0.02, 0.45, bend(0.72 * p(R), 0.9, 1.1, 0.8), fade=(0.05, 0.15)), [0.4, 0.1, 0.5, 0][v], 0.7)), 0.4, 0.17, 3400))
calls("wyrm.ambient", 4, lambda R, v: space(R, mix((part(R, v, ["dino_hiss", "throat_b"][v % 2], 1.0, bend([1.0, 0.95][v % 2] * p(R), 0.9, 1.1, 0.8), 4, (0.12, 0.4)), 0, 1), (part(R, v, "cat_growl", 0.7, 0.9, 4, (0.1, 0.3)), 0.2, 0.4)), 0.4, 0.14, 3800))
calls("wyrm_shadow.ambient", 3, lambda R, v: space(R, mix((rec(["howler", "wolf", "dove"][v], [2.0, 0.8, 1.5][v], [1.5, 1.6, 0.9][v], bend([0.55, 0.5, 0.38][v] * p(R), 1, 0.9, 1.05), back=v == 1, fade=(0.6, 0.9)), 0, 1), (part(R, v, "gale", 1.8, 0.75, 3, (0.7, 0.9)), 0, 0.45)), 1.7, 0.5, 1500))
calls("elder_wyrm.ambient", 3, lambda R, v: space(R, mix((part(R, v, ["purr_b", "throat_b", "purr_b"][v], 1.2, bend(0.52 * p(R), 1, 1.12, 0.85), 3, (0.3, 0.7)), 0, 1), (air(R, v, "long_breath", 1.0, 0.55, 1500, 3), 0.8, 0.45)), 0.9, 0.22, 1900))
calls("threshold_keeper.ambient", 3, lambda R, v: space(R, mix((stone(R, v, 0.9 * p(R)), 0, 1), (part(R, v, "chain_ground", 0.8, 0.62, 3, (0.1, 0.4)), 0.35, 0.7), (part(R, v, "tree_creak", 0.7, 0.45, 3, (0.4, 0.7)), 0.1, 0.35)), 0.7, 0.2, 2200))
calls("custodian.ambient", 3, lambda R, v: space(R, mix((stone(R, v, 1.0 * p(R)), 0, 1), (rec("groan", [0.6, 1.6, 2.8][v], 0.7, 0.5 * p(R), fade=(0.2, 0.6)), 0.15, 0.4)), 0.9, 0.27, 1700))
calls("shellward.ambient", 3, lambda R, v: mix((stone(R, v, 1.4 * p(R)), 0, 1), (part(R, v, "throat_a", 0.4, 0.7, 3, (0.1, 0.3)), 0.2, 0.35)))
calls("tear_frog.ambient", 3, lambda R, v: space(R, [mix((rec("frog", 0, 0.45, 0.75 * p(R)), 0, 1), (rec("frog_b", 0, 0.4, 0.72 * p(R)), 0.45, 0.8), (rec("frog", 0, 0.4, 0.8), 0.95, 0.5)), rec("frog_c", 1.2, 0.8, 0.8 * p(R)), mix((rec("frog_b", 0, 0.45, 0.7 * p(R)), 0, 1), (rec("frog_b", 0, 0.4, 0.92 * p(R)), 0.3, 0.6))][v], 0.7, 0.22, 2400))
calls("shellless_shulker.ambient", 4, lambda R, v: mix((rec(["kitten_d", "dog_whine", "kitten_c", "dog_whine"][v], [0.02, 1.1, 0.02, 2.2][v], 0.55, bend([0.68, 1.0, 0.62, 0.9][v] * p(R), 0.95, 1.08, 0.8), fade=(0.06, 0.2)), 0, 1), (part(R, v, "squid", 0.3, 0.9, 4), 0.12, 0.25)))
calls("end_brewer.ambient", 4, lambda R, v: mix((part(R, v, ["water_glass", "gargle", "straw", "swallow"][v], 0.7, 0.75 * p(R), 4, (0.08, 0.25)), 0.05, 0.7), (hits(R, ["glass_strings", "bottle_clink", "spoons", "bottles_b"][v], 2, 0.16, 0.25, 0.95 * p(R)), 0, 0.6)))
calls("ingestor.ambient", 4, lambda R, v: mix((part(R, v, ["big_gurgle", "gurgle", "gargle", "gurgle"][v], 1.0, 0.55 * p(R), 4, (0.2, 0.6)), 0, 1), [(rec("burp", 0.1, 1.0, 0.5 * p(R), fade=(0.1, 0.5)), 0.5, 0.8), (part(R, v, "cat_chew", 0.6, 0.55, 4), 0.4, 0.5), (rec("burp", 0.5, 0.7, 0.62, fade=(0.1, 0.3)), 0.2, 0.6), (part(R, v, "swallow", 0.6, 0.55, 4), 0.6, 0.7)][v]))
calls("void_drifter.ambient", 4, lambda R, v: space(R, part(R, v, ["cow_b", "wolf", "howler", "dove"][v], [1.0, 1.1, 1.1, 0.6][v], [[(0, 0.7), (0.5, 0.85), (1, 0.55)], [(0, 0.6), (0.3, 0.8), (0.7, 0.62), (1, 0.8)], [(0, 1.0), (1, 0.6)], [(0, 0.4), (0.5, 0.55), (1, 0.42)]][v], 4, (0.2, 0.5)), 1.5, 0.4, 2200))
calls("breath_grazer.ambient", 4, lambda R, v: space(R, mix((part(R, v, "blown_bottle", 1.4, bend(p(R), [0.8, 1.15, 0.9, 1.0][v], [1.1, 0.9, 0.8, 1.2][v], [0.95, 0.8, 1.05, 0.9][v]), 4, (0.3, 0.7)), 0, 0.7), (part(R, v, ["cow_b", "cow_a"][v % 2], 1.0, bend(0.5 * p(R), 0.95, 1.12, 0.85), 4, (0.3, 0.8)), 0.1, 1), (air(R, v, "pony", 0.7, 0.65, 1600, 4), 1.5, 0.35)), 1.2, 0.3, 1900))
calls("puffwisp.ambient", 3, lambda R, v: space(R, mix((part(R, v, "blown_bottle", 1.2, bend(p(R), [2.0, 2.7, 2.3][v], [2.5, 2.3, 2.8][v], [2.7, 2.0, 2.4][v]), 3, (0.12, 0.25)), 0, 0.8), (air(R, v, "long_breath", 1.0, 1.15, 3200, 3), 0.1, 0.7)), 0.7, 0.26, 3500))
calls("onlooker.ambient", 3, lambda R, v: space(R, mix((part(R, v, "bowed_glass", 1.3, 0.4 * p(R), 3, (0.8, 1.2)), 0, 1), (part(R, v, "balloon", 0.5, 0.5, 3, (0.2, 0.4)), [0.6, 1.4, 1.0][v], 0.4)), 1.4, 0.32, 2200))
calls("scutter.ambient", 4, lambda R, v: mix((hits(R, ["mints", "nutshell"][v % 2], 4 + v, 0.045, 0.04, 1.5 * p(R), slow=[1.15, 0.9, 1, 1.2][v]), 0, 1), (part(R, v, ["rat_b", "gecko"][v % 2], 0.2, [1.0, 1.25][v % 2] * p(R), 4), 0.25, 0.45)))
calls("shardmole.ambient", 4, lambda R, v: mix((part(R, v, "dog_nose", 0.4, 1.35 * p(R), 4, (0.01, 0.08)), 0, 1), (part(R, v, ["rat_a", "pig_grunt"][v % 2], 0.25, [0.75, 1.5][v % 2] * p(R), 4), 0.35, 0.5)))
calls("vaulter.ambient", 4, lambda R, v: mix((part(R, v, ["creak_b", "tree_creak"][v % 2], 0.7, [1.0, 1.2][v % 2] * p(R), 4, (0.04, 0.2)), 0, 0.8), (part(R, v, ["cat_prr", "pig_moan"][v % 2], 0.6, bend(0.85 * p(R), 0.9, 1.2, 0.95), 4, (0.08, 0.25)), 0.15, 0.7), (hit("pencils", 4 * v, 0.12, 0.9), 0.7, 0.4)))
calls("stilled.ambient", 4, lambda R, v: space(R, mix((air(R, v, ["dying_breath", "breath_drown", "long_breath", "breath_drown"][v], 1.2, 0.62 * p(R), 1700, 4), 0, 1), (part(R, v, "groan", 0.8, 0.6 * p(R), 4, (0.15, 0.5)), 0.5, 0.5), (part(R, v, "chain_small", 0.4, 0.7, 4), [1.4, 0.1, 1.2, 0.9][v], 0.15)), 0.8, 0.25, 1900))
calls("wick.ambient", 3, lambda R, v: space(R, mix((part(R, v, "embers", 1.2, 1.2, 3, (0.3, 0.5)), 0, 0.5), (part(R, v, ["pigeons", "dove", "pigeons"][v], 0.8, bend(1.05 * p(R), 1, 0.9, 1.08), 3, (0.08, 0.3)), 0.2, 1)), 0.8, 0.25, 3200))
calls("lith.drift", 3, lambda R, v: mix((part(R, v, "rock_scrape", 0.9, 0.5 * p(R), 3, (0.6, 0.9)), 0, 1), (part(R, v, "rainstick", 1.2, 0.6, 3, (0.4, 0.9)), 0.5, 0.35)))
calls("skyray.ambient", 3, lambda R, v: space(R, part(R, v, "cage_wings", 0.6, 0.95 * p(R), 3, (0.05, 0.25)), 0.5, 0.18, 5000))
calls("moonfish.ambient", 3, lambda R, v: space(R, mix((part(R, v, ["fizz", "straw", "water_glass"][v], 0.5, 1.2 * p(R), 3, (0.05, 0.2)), 0, 1), (part(R, v, "bell_charm", 0.5, 0.9, 3, (0.1, 0.35)), 0.05, 0.2)), 0.6, 0.24, 4500))
calls("chorus_moth.ambient", 3, lambda R, v: part(R, v, "cage_wings", 0.5, 1.2 * p(R), 3, (0.06, 0.2)))
calls("yoked.ambient", 4, lambda R, v: space(R, mix((air(R, v, ["pony", "horse_blow"][v % 2], 0.7, 0.58 * p(R), 1500, 4), 0, 0.8), (part(R, v, ["cow_b", "cow_a", "groan", "cow_b"][v], 0.7, bend([0.44, 0.4, 0.5, 0.47][v] * p(R), 0.95, [1.1, 0.95, 1.05, 0.9][v], 0.85), 4, (0.25, 0.45)), 0.4, 1), (part(R, v, "chain_small", 0.4, 0.6, 4), [1.5, 0.1, 1.2, 0.8][v], 0.15)), 0.9, 0.28, 1700))
calls("rasp.ambient", 4, lambda R, v: space(R, mix(*[(rec("gecko", [0.4, 0.08, 2.68][(v + i) % 3], [0.3, 0.16, 0.17][(v + i) % 3], bend([0.86, 1.2, 1.0, 1.1][v] * p(R), 1.05, [0.9, 1.15, 1.0, 1.2][v], 0.9), fade=(0.01, 0.08)), [0.31, 0.15, 0.4, 0.2][v] * i, 1 - 0.2 * i) for i in range(1 + (v + 1) % 4)]), 0.6, 0.22, 5200))
calls("knucklebone.ambient", 4, lambda R, v: space(R, mix((hits(R, ["knuckles", "nutshell"][v % 2], 3 + v, 0.08, 0.1, [1.5, 1.25][v % 2] * p(R), slow=[1.2, 0.85, 1, 0.9][v]), 0, 0.8), (hit("bones_rattle", 2 * v + 1, 0.25, [0.95, 0.75, 1.1, 0.85][v]), [0.05, 0.4, 0.25, 0.5][v], 0.6), (part(R, v, "creak_a", 0.25, 1.35 * p(R), 4), 0.3, 0.2)), 0.6, 0.2, 5000))
calls("tideray.ambient", 4, lambda R, v: space(R, mix((lowpass(part(R, v, ["water_basin", "water_shore"][v % 2], 1.0, bend(0.6 * p(R), 0.9, 1.2, 0.9), 4, (0.3, 0.5)), 1900, 1), 0, 1), (lowpass(part(R, v, ["howler", "dove"][v % 2], 0.6, bend(p(R), 0.6, [0.72, 0.55][v // 2], 0.5), 4, (0.2, 0.4)), 1200, 1), 0.4, 0.6)), 1.1, 0.33, 1800))
calls("bellfish.ambient", 4, lambda R, v: space(R, mix((part(R, v, ["gargle", "water_glass", "gurgle", "straw"][v], 0.6, 0.6 * p(R), 4, (0.05, 0.25)), 0, 1), (part(R, v, "sing_glass", 0.8, 0.45, 4, (0.3, 0.4)), 0.15, 0.2)), 0.9, 0.3, 2100))
calls("deepwisp.ambient", 4, lambda R, v: space(R, mix((part(R, v, "blown_bottle", 1.2, bend(p(R), [0.9, 1.15, 0.8, 1.05][v], [1.1, 0.9, 1.0, 1.2][v], [0.8, 1.0, 0.9, 0.95][v]), 4, (0.35, 0.6)), 0, 0.9), (lowpass(part(R, v, "water_basin", 0.9, 0.55, 4, (0.3, 0.5)), 1300, 1), 0.2, 0.6)), 1.3, 0.38, 1900))
calls("reedlance.ambient", 4, lambda R, v: space(R, mix((part(R, v, ["tree_creak", "creak_b", "bamboo_chimes", "creak_b"][v], 0.6, [0.7, 0.75, 0.55, 0.65][v] * p(R), 4, (0.1, 0.3)), 0, 0.8), (part(R, v, ["bubble_a", "bubble_b"][v % 2], 0.4, 1.1, 4), [0.4, 0.1, 0.5, 0.3][v], 0.4)), 0.9, 0.3, 1900))
