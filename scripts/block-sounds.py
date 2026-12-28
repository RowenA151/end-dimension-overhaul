#!/usr/bin/env python3
"""The sounds of the mod's blocks: breaking, stepping, placing, hitting and falling, a set for each family of blocks.

Every one is layered from the public-domain recordings in scripts/sound-sources (who made them: CREDITS.md there):
the knock itself, what gives way under it, and what falls after it.

  python3 scripts/block-sounds.py [--dry] [set ...]     all of them, or only those named

Writes assets/endoverhaul/sounds/block/<set>/... and the block.<set>.* entries of sounds.json. To change a sound, change
its line and run this again; never edit the ogg. A new set also needs its line in registry/ModSounds (blockSet).

Each set has 4 breaks and 5 steps. As in vanilla, placing plays the breaks and hitting and falling play the steps; the
game slows a break to 0.8, a fall to 0.75 and a hit to half, so breaks are stored that much faster and the pitches
below are as heard.
"""
import importlib
import json
import sys
import zlib
from concurrent.futures import ProcessPoolExecutor

import numpy as np

from sound_synth import SR, highpass, loudness, lowpass, mix

world = importlib.import_module("world-sounds")

BREAKS, STEPS = 4, 5
SUBTITLES = {"break": "break", "step": "footsteps", "place": "place", "hit": "hit", "fall": None}  # vanilla's block falls have none
SETS = {}
# The same takes heard for another reason, with words of their own: event -> (takes from, subtitle).
SAME = {
    "block.shelf_crystal.ring": ("block.shelf_crystal.place", "Crystals ring in the wind"),
    "block.shell.knock": ("entity.shellward.hurt_shut", "A shell knocks"),
}


def blocks(name, dig, step, db=(-22, -26), dull=(9000, 6000), thin=60):
    """A family of blocks. dig and step are layers: (recording, pitch, gain, seconds, delay), each a single knock or
    step out of it, another one every take; with a count and a gap after that, so many of them falling one after the
    other. db: how loud (break, step). dull: nothing above this (break, step). thin: nothing below this."""
    SETS[name] = (dig, step, db, dull, thin)


# ---- the ground ------------------------------------------------
# End Stone: pale, dry, chalky and a little hollow. A soft knock, then grit.
blocks("end_stone", [("stump_hit", 0.85, 1, 0.16, 0), ("step_tile", 1.5, 0.6, 0.14, 0), ("step_dust", 1.0, 0.35, 0.2, 0.015), ("pebble_beach", 1.1, 0.2, 0.1, 0.06, 4, 0.045)],
       [("step_tile", 1.5, 1, 0.14, 0), ("step_dust", 1.0, 0.6, 0.18, 0)], (-22, -26.5))
blocks("end_stone_bricks", [("wood_tap", 0.8, 0.8, 0.14, 0), ("step_cave", 1.35, 1, 0.16, 0), ("concrete_slap", 1.6, 0.6, 0.12, 0), ("stone_taps", 0.55, 0.12, 0.08, 0.05, 3, 0.05)],
       [("step_cave", 1.4, 1, 0.15, 0), ("step_tile", 1.7, 0.6, 0.12, 0), ("step_dust", 1.2, 0.2, 0.12, 0)], (-22, -26))
# Void slate: heavier, colder, denser than deepslate. Each cut of it rings a little higher and tighter.
blocks("void_slate", [("stump_hit", 0.6, 1, 0.24, 0), ("step_cave", 0.85, 0.8, 0.24, 0), ("concrete_fist", 0.7, 0.4, 0.2, 0), ("rock_scrape", 0.7, 0.25, 0.2, 0.03)],
       [("step_cave", 0.9, 1, 0.22, 0), ("step_tile", 1.05, 0.7, 0.18, 0)], (-23.5, -25), (7000, 5000))
blocks("polished_void_slate", [("stump_hit", 0.75, 1, 0.2, 0), ("step_cave", 1.05, 0.7, 0.2, 0), ("ceramic_b", 0.5, 0.15, 0.25, 0)],
       [("step_cave", 1.1, 1, 0.2, 0), ("wood_tap", 0.8, 0.4, 0.14, 0)], (-23, -25), (7500, 5500))
blocks("void_slate_bricks", [("wood_tap", 0.65, 0.9, 0.18, 0), ("step_cave", 1.0, 1, 0.2, 0), ("concrete_slap", 1.2, 0.5, 0.14, 0), ("concrete_fist", 1.0, 0.2, 0.12, 0.07, 2, 0.06)],
       [("step_cave", 1.0, 1, 0.18, 0), ("step_tile", 1.25, 0.6, 0.14, 0)], (-23, -25), (7500, 5000))
blocks("void_slate_tiles", [("wood_tap", 0.85, 0.9, 0.14, 0), ("step_cave", 1.2, 0.9, 0.18, 0), ("saucers", 0.6, 0.2, 0.14, 0), ("stone_taps", 0.45, 0.12, 0.08, 0.05, 3, 0.05)],
       [("step_cave", 1.25, 1, 0.16, 0), ("wood_tap", 0.9, 0.4, 0.12, 0)], (-23, -25), (8000, 5500))
# Burnt End Stone: it has gone to brick and clinker.
blocks("scorched_end_stone", [("stump_hit", 0.7, 1, 0.18, 0), ("step_gravel_run", 0.9, 0.7, 0.22, 0), ("concrete_fist", 1.1, 0.4, 0.14, 0), ("nutshell", 0.6, 0.15, 0.1, 0.05, 4, 0.045)],
       [("step_tile", 1.25, 1, 0.16, 0), ("step_gravel_run", 0.9, 0.7, 0.2, 0)], (-22.5, -26), (8000, 6000))
blocks("pinstone", [("stump_hit", 0.65, 1, 0.2, 0), ("step_cave", 1.0, 0.7, 0.2, 0), ("stone_taps", 0.5, 0.2, 0.08, 0.02, 6, 0.03)],
       [("step_cave", 1.05, 1, 0.18, 0), ("stone_taps", 0.5, 0.1, 0.08, 0.01)], (-23, -25.5), (9000, 6000))
blocks("crumbled_purpur", [("wood_tap", 0.9, 0.9, 0.14, 0), ("step_tile", 1.5, 0.8, 0.14, 0), ("ceramic_e", 0.55, 0.15, 0.18, 0), ("rock_bag", 1.0, 0.35, 0.14, 0.04, 4, 0.05)],
       [("step_tile", 1.6, 1, 0.14, 0), ("step_gravel_run", 1.1, 0.5, 0.16, 0)], (-22, -26))
# Soils. Loam is roots and damp earth, silt sucks at the foot, ash barely holds.
blocks("chorus_loam", [("step_dirt", 0.8, 1, 0.26, 0), ("ground", 0.8, 0.5, 0.2, 0.01), ("branch_break", 0.8, 0.2, 0.14, 0.04)],
       [("step_dirt", 0.88, 1, 0.22, 0), ("ground", 0.9, 0.25, 0.14, 0.01)], (-22, -26), (6000, 4500))
blocks("fen_silt", [("step_mud", 0.62, 1, 0.3, 0), ("wet_cloth", 0.6, 0.5, 0.25, 0.02), ("slime", 0.8, 0.4, 0.2, 0.04)],
       [("step_mud", 0.7, 1, 0.24, 0), ("wet_cloth", 0.7, 0.3, 0.18, 0.02)], (-20.5, -23), (5000, 4000))
blocks("fen_ash", [("step_snow", 0.62, 1, 0.3, 0), ("sandpaper", 0.6, 0.4, 0.25, 0.03)],
       [("step_snow", 0.68, 1, 0.24, 0), ("sandpaper", 0.7, 0.15, 0.16, 0.02)], (-26, -25), (5000, 3800))
blocks("void_moss", [("leaves_crumple", 0.6, 0.8, 0.26, 0), ("step_snow", 0.55, 0.7, 0.24, 0), ("wet_cloth", 0.55, 0.3, 0.2, 0.02)],
       [("step_snow", 0.6, 0.8, 0.2, 0), ("leaves_crumple", 0.55, 0.5, 0.18, 0.01)], (-27, -29), (9000, 8000))

# ---- crystal, glass and light ----------------------------------
blocks("shelf_crystal", [("glass_b", 1.6, 0.16, 0.6, 0), ("ice_a", 0.9, 1, 0.22, 0), ("stump_hit", 0.9, 0.35, 0.12, 0), ("flasks", 1.1, 0.45, 0.35, 0.02), ("tiny_chimes_a", 1.0, 0.3, 0.3, 0.07, 3, 0.07)],
       [("glass_a", 1.8, 0.1, 0.4, 0), ("step_ice_cubes", 0.9, 1, 0.16, 0), ("tiny_chimes_b", 1.0, 0.25, 0.3, 0), ("step_tile", 1.5, 0.3, 0.12, 0)], (-21, -26), (11000, 8000), 200)
blocks("gravity_crystal", [("bowl_hit", 1.5, 0.6, 0.7, 0), ("ice_a", 0.75, 0.7, 0.24, 0), ("glass_c", 1.25, 0.4, 0.5, 0.03)],
       [("bowl_hit", 1.7, 0.45, 0.4, 0), ("step_ice_cubes", 0.75, 0.8, 0.18, 0)], (-21, -26), (9000, 6500), 120)
blocks("hoard_crystal", [("teacup", 0.9, 0.7, 0.35, 0), ("ice_a", 0.65, 0.8, 0.24, 0), ("crystal_bell", 1.0, 0.3, 0.6, 0.02), ("ceramic_a", 1.1, 0.35, 0.15, 0.06, 4, 0.05)],
       [("teacup", 0.8, 0.5, 0.25, 0), ("step_ice_cubes", 0.7, 0.8, 0.18, 0)], (-20.5, -26), (10000, 7000), 120)
# Stormglass still hums from the strike that made it.
blocks("stormglass", [("window_break", 0.8, 0.7, 0.3, 0), ("sing_glass", 0.8, 0.35, 0.6, 0), ("beaker", 0.7, 0.5, 0.3, 0.02)],
       [("glass_pane_b", 1.6, 0.7, 0.2, 0), ("beaker", 0.65, 0.35, 0.18, 0)], (-21, -26), (9000, 6500), 100)
blocks("lattice_glass", [("glass_pane_a", 0.8, 0.9, 0.5, 0), ("window_break", 0.6, 0.5, 0.35, 0.01), ("wine_glass", 0.6, 0.3, 0.6, 0)],
       [("glass_pane_a", 0.9, 0.8, 0.3, 0), ("glass_pane_b", 1.1, 0.5, 0.2, 0)], (-21, -25.5), (8000, 5500), 50)
blocks("mote_light", [("tiny_chimes_b", 1.2, 0.8, 0.5, 0), ("wine_knock", 2.0, 0.4, 0.15, 0)],
       [("wine_knock", 1.9, 0.7, 0.15, 0), ("tiny_chimes_b", 1.3, 0.3, 0.3, 0.01)], (-25, -29), (12000, 9000), 300)
blocks("void_froglight", [("slime", 0.9, 0.8, 0.26, 0), ("wet_glass", 0.7, 0.35, 0.3, 0), ("foam_cup", 0.8, 0.35, 0.2, 0.02)],
       [("slime", 1.0, 0.8, 0.2, 0), ("wet_glass", 0.8, 0.2, 0.16, 0)], (-22, -26), (6000, 4500))

# ---- the chorus ------------------------------------------------
# Chorus wood is light and full of air, closer to bamboo and cork than to timber.
blocks("chorus_wood", [("wood_knock", 0.8, 1, 0.2, 0), ("marimba_a", 0.65, 0.35, 0.3, 0), ("foam_cup", 0.8, 0.2, 0.16, 0.02)],
       [("wood_knock", 0.75, 1, 0.18, 0), ("marimba_b", 0.6, 0.2, 0.2, 0)], (-23, -23.5), (7500, 5500))
blocks("pith_joint", [("marimba_c", 0.5, 0.8, 0.4, 0), ("creak_a", 0.8, 0.4, 0.3, 0), ("cork", 0.6, 0.7, 0.2, 0.02)],
       [("wood_knock", 0.55, 1, 0.2, 0), ("cork", 0.55, 0.35, 0.16, 0)], (-23, -24), (5500, 4000))
blocks("chorus_fronds", [("leaf_crush", 0.8, 0.8, 0.26, 0), ("leaves_crumple", 0.9, 0.7, 0.26, 0.01), ("swish_a", 0.8, 0.25, 0.25, 0)],
       [("leaves_crumple", 0.85, 1, 0.22, 0), ("step_leaves", 0.8, 0.3, 0.2, 0)], (-24, -27), (8000, 6500), 150)
blocks("chorus_litter", [("step_dry_leaves", 0.75, 1, 0.25, 0), ("leaf_crush", 0.95, 0.5, 0.2, 0.02)],
       [("step_leaves", 0.85, 1, 0.24, 0), ("step_dry_leaves", 0.7, 0.4, 0.18, 0.01)], (-25, -28), (8500, 7000), 150)
blocks("chorus_litter_block", [("leaf_pile", 0.7, 1, 0.35, 0), ("straw", 0.8, 0.5, 0.2, 0.01, 4, 0.05), ("cardboard", 0.7, 0.35, 0.2, 0)],
       [("step_leaves", 0.7, 1, 0.24, 0), ("cardboard", 0.65, 0.3, 0.16, 0)], (-23.5, -26.5), (7000, 5000), 100)
blocks("chorus_litter_bricks", [("wood_tap", 0.7, 1, 0.16, 0), ("step_dirt", 1.0, 0.8, 0.2, 0), ("cardboard", 0.7, 0.3, 0.16, 0)],
       [("step_dirt", 1.05, 0.9, 0.2, 0), ("step_tile", 1.3, 0.6, 0.14, 0)], (-22.5, -25.5), (6500, 5000))
# It is holding itself together, badly.
blocks("unstable_chorus", [("marimba_d", 0.7, 0.5, 0.3, 0), ("balloon", 0.8, 0.35, 0.3, 0), ("branch_break", 0.9, 0.8, 0.2, 0, 4, 0.035)],
       [("wood_knock", 0.95, 0.8, 0.16, 0), ("branch_break", 0.8, 0.45, 0.12, 0.01)], (-22, -24), (8000, 6000))
blocks("driftvine", [("celery", 0.8, 0.7, 0.3, 0), ("leaves_crumple", 1.0, 0.6, 0.2, 0), ("swish_b", 0.7, 0.3, 0.25, 0.01)],
       [("leaves_crumple", 1.1, 0.8, 0.18, 0), ("celery", 0.75, 0.25, 0.16, 0)], (-25, -29), (7000, 5500), 120)
blocks("grove_sprout", [("celery_chew", 1.0, 0.8, 0.16, 0), ("leaf_crush", 1.2, 0.6, 0.2, 0)],
       [("step_leaves", 1.1, 1, 0.18, 0), ("celery_chew", 0.9, 0.2, 0.12, 0)], (-26, -30), (8000, 6000), 150)
blocks("chorus_nest", [("straw", 0.7, 1, 0.2, 0, 5, 0.035), ("branch_break", 0.7, 0.6, 0.18, 0), ("wood_tap", 0.6, 0.4, 0.2, 0)],
       [("straw", 0.65, 1, 0.16, 0, 3, 0.03), ("wood_tap", 0.6, 0.5, 0.16, 0)], (-23, -26), (6500, 5000), 80)

# ---- growing things --------------------------------------------
blocks("duskcap", [("foam_cup", 0.55, 1, 0.26, 0), ("pipe_thump", 1.2, 0.5, 0.2, 0), ("squelch", 0.6, 0.35, 0.25, 0.01)],
       [("foam_cup", 0.5, 0.9, 0.2, 0), ("pipe_thump", 1.3, 0.5, 0.16, 0)], (-24, -26.5), (4500, 3200))
blocks("heartvein", [("meat", 0.6, 1, 0.3, 0), ("squelch", 0.5, 0.6, 0.3, 0.02), ("pipe_thump", 0.9, 0.5, 0.25, 0)],
       [("meat", 0.65, 1, 0.2, 0), ("squelch", 0.55, 0.25, 0.18, 0.01)], (-23, -26), (4500, 3500))
blocks("breathbloom", [("wet_cloth", 0.8, 0.7, 0.22, 0), ("leaf_crush", 0.7, 0.6, 0.24, 0), ("gasp_a", 0.7, 0.3, 0.35, 0.03)],
       [("wet_cloth", 0.85, 0.8, 0.18, 0), ("leaves_crumple", 0.8, 0.4, 0.16, 0)], (-25, -28), (6000, 4500), 100)
# Living coral is a wet click; bleached coral is a dry, empty one.
blocks("domain_coral", [("eggshell", 0.7, 0.8, 0.16, 0, 3, 0.04), ("wet_cloth", 0.65, 0.6, 0.22, 0), ("bones_crunch", 0.8, 0.5, 0.2, 0.01)],
       [("bones_crunch", 0.7, 0.7, 0.16, 0), ("wet_cloth", 0.7, 0.6, 0.18, 0)], (-22, -24), (6500, 5000))
blocks("bleached_coral", [("bones_rattle", 1.0, 0.8, 0.2, 0), ("eggshell_dry", 0.7, 0.7, 0.16, 0, 4, 0.045), ("ceramic_d", 0.8, 0.25, 0.2, 0.02)],
       [("bones_rattle", 1.1, 0.8, 0.16, 0), ("eggshell_dry", 0.65, 0.4, 0.14, 0)], (-22, -24.5), (9000, 7000), 100)
blocks("breath_gel", [("slime", 0.7, 1, 0.3, 0), ("squelch", 0.7, 0.5, 0.3, 0.02), ("bubble_a", 0.8, 0.3, 0.3, 0.04)],
       [("slime", 0.8, 1, 0.24, 0), ("squelch", 0.8, 0.2, 0.2, 0.02)], (-23, -26), (5000, 4000))
# Dragon Slough: a dry, papery hide that gives and settles.
blocks("dragon_slough", [("velvet_bag", 0.8, 1, 0.26, 0), ("cloth_rip", 0.95, 0.45, 0.16, 0.01, 2, 0.05), ("paper", 0.7, 0.3, 0.2, 0.02)],
       [("velvet_bag", 0.95, 1, 0.2, 0), ("leaves_crumple", 0.7, 0.25, 0.14, 0.01)], (-24, -30), (6500, 4000))
blocks("silk", [("cloth_rip", 0.75, 0.8, 0.2, 0, 3, 0.05), ("velvet_bag", 0.7, 0.8, 0.25, 0), ("squelch", 0.7, 0.2, 0.2, 0.03)],
       [("velvet_bag", 0.75, 1, 0.2, 0), ("cloth_rip", 0.7, 0.15, 0.1, 0)], (-25, -28), (5500, 4000))

# A dragon's bone, still wet inside.
blocks("marrow_bone", [("bones_crunch", 0.7, 0.8, 0.22, 0), ("wood_tap", 0.75, 0.8, 0.18, 0), ("squelch", 0.6, 0.35, 0.22, 0.02)],
       [("bones_rattle", 0.85, 0.7, 0.18, 0), ("wood_tap", 0.8, 0.8, 0.16, 0)], (-22, -25), (6500, 5000))
blocks("bone_plume", [("wet_cloth", 1.0, 0.8, 0.18, 0), ("bones_rattle", 1.3, 0.35, 0.12, 0), ("celery_chew", 0.8, 0.4, 0.14, 0)],
       [("wet_cloth", 1.05, 1, 0.16, 0), ("bones_rattle", 1.4, 0.15, 0.1, 0)], (-25, -29), (7000, 5500), 120)

# ---- metal, and what the First left ----------------------------
blocks("end_chain", [("chain_drop", 0.6, 1, 0.45, 0), ("anvil_b", 0.6, 0.3, 0.4, 0), ("chain_ground", 0.8, 0.4, 0.25, 0.06)],
       [("chain_small", 0.6, 1, 0.2, 0), ("chain_down", 0.6, 0.8, 0.2, 0), ("step_tile", 1.1, 0.4, 0.14, 0)], (-20, -22), (8500, 7000), 80)
blocks("brewer_cage", [("pan", 0.8, 0.8, 0.35, 0), ("gate", 1.2, 0.5, 0.3, 0), ("chain_small", 0.6, 0.35, 0.2, 0.03)],
       [("pan", 0.9, 0.7, 0.2, 0), ("chain_small", 0.55, 0.35, 0.16, 0)], (-22, -25), (8000, 6000), 80)
blocks("trial_vault", [("anvil_b", 0.42, 0.5, 0.5, 0), ("stump_hit", 0.6, 1, 0.22, 0), ("gate", 0.7, 0.3, 0.3, 0.02)],
       [("step_cave", 1.0, 1, 0.2, 0), ("anvil_b", 0.5, 0.12, 0.25, 0)], (-21.5, -25), (6500, 5000))
# The First's own work: stone that rings when it is moved.
blocks("rift_gate", [("stump_hit", 0.5, 1, 0.3, 0), ("step_cave", 0.75, 0.8, 0.26, 0), ("bowl_hit", 0.62, 0.3, 0.8, 0)],
       [("step_cave", 0.85, 1, 0.22, 0), ("bowl_hit", 0.7, 0.1, 0.4, 0)], (-21.5, -25), (6500, 4500))
blocks("lift_pad", [("stump_hit", 0.7, 1, 0.22, 0), ("step_cave", 1.0, 0.7, 0.2, 0), ("bowl_hit", 0.95, 0.25, 0.6, 0)],
       [("step_cave", 1.05, 1, 0.2, 0), ("bowl_hit", 1.05, 0.08, 0.35, 0)], (-22, -25), (7000, 5000))
# Shulker shells: hard, hollow, a little like crockery.
blocks("shell_lift", [("step_tile", 0.7, 0.8, 0.22, 0), ("stump_hit", 0.9, 0.9, 0.2, 0), ("clay_pot", 0.7, 0.3, 0.3, 0.01), ("ceramic_e", 0.6, 0.12, 0.16, 0.05, 3, 0.05)],
       [("step_tile", 0.8, 1, 0.18, 0), ("stump_hit", 1.1, 0.4, 0.14, 0), ("clay_pot", 0.8, 0.12, 0.2, 0)], (-21.5, -25.5), (8000, 6000))
blocks("well_sculk", [("squelch", 0.5, 0.8, 0.35, 0), ("sandpaper", 0.45, 0.4, 0.25, 0), ("whispers", 0.6, 0.3, 0.4, 0.02)],
       [("squelch", 0.55, 0.7, 0.24, 0), ("sandpaper", 0.45, 0.4, 0.2, 0)], (-25, -28), (4500, 3500))
blocks("altar", [("stump_hit", 0.55, 1, 0.26, 0), ("step_cave", 0.8, 0.8, 0.24, 0), ("bowl_low", 1.2, 0.2, 0.6, 0)],
       [("step_cave", 0.9, 1, 0.22, 0), ("step_tile", 1.0, 0.5, 0.16, 0)], (-22, -25), (6000, 4500))
blocks("wyrm_egg", [("clay_pot", 0.8, 0.5, 0.5, 0), ("eggshell", 0.45, 1, 0.3, 0.01, 4, 0.06), ("saucers", 0.6, 0.3, 0.2, 0.02)],
       [("clay_pot", 0.9, 0.6, 0.25, 0), ("eggshell", 0.4, 0.4, 0.16, 0)], (-21.5, -25), (7500, 5500))
blocks("scale_pile", [("saucers", 0.8, 0.7, 0.2, 0, 4, 0.05), ("rock_bag", 1.0, 0.5, 0.2, 0.01)],
       [("saucers", 0.75, 0.6, 0.15, 0, 2, 0.05), ("rock_bag", 0.9, 0.7, 0.16, 0)], (-22.5, -26), (9000, 7000), 120)


# ----------------------------------------------------------------

def layers(R, take, of):
    parts = []
    for i, (source, pitch, gain, secs, delay, *many) in enumerate(of):
        pitch *= R.uniform(0.95, 1.06)
        part = world.scatter(R, source, *many, secs, pitch) if many else world.knock(source, take + i, secs, pitch)
        parts.append((part, delay, gain * R.uniform(0.85, 1.1)))
    return mix(*parts)


def render(job):
    name, part, take = job
    dig, step, db, dull, thin = SETS[name]
    R = np.random.default_rng(zlib.crc32(f"{name}/{part}/{take}".encode()))
    broken = part == "break"
    x = highpass(lowpass(layers(R, take, dig if broken else step), dull[not broken]), thin)
    if broken:  # the game plays it at 0.8
        x = np.interp(np.arange(0, len(x) - 1, 1.25), np.arange(len(x)), x)
    x = world.level(world.tidy(x, thin / 2), db[not broken])
    world.write(world.ASSETS / f"sounds/block/{name}/{part}{take + 1}.ogg", x, 2)
    return name, part, x.shape[1] / SR, max(loudness(c) for c in x), float(np.abs(x).max())


def main():
    dry = "--dry" in sys.argv
    only = [a for a in sys.argv[1:] if a != "--dry"] or list(SETS)
    jobs = [(n, p, t) for n in only for p, takes in (("break", BREAKS), ("step", STEPS)) for t in range(takes)]
    with ProcessPoolExecutor() as pool:
        done = list(pool.map(render, jobs, chunksize=3))
    for n in only:
        print(f"{n:22s}" + "".join(f"  {p} {min(r[2] for r in done if r[:2] == (n, p)):.2f}-{max(r[2] for r in done if r[:2] == (n, p)):.2f} s "
                                   f"{np.mean([r[3] for r in done if r[:2] == (n, p)]):6.1f} dB peak {max(r[4] for r in done if r[:2] == (n, p)):.2f}" for p in ("break", "step")))
    if dry:
        return
    book = world.ASSETS / "sounds.json"
    sounds = json.loads(book.read_text())
    for n in SETS:
        for event, files, takes in (("break", "break", BREAKS), ("step", "step", STEPS), ("place", "break", BREAKS), ("hit", "step", STEPS), ("fall", "step", STEPS)):
            e = {"sounds": [f"endoverhaul:block/{n}/{files}{t + 1}" for t in range(takes)]}
            if SUBTITLES[event]:
                e["subtitle"] = f"subtitles.block.generic.{SUBTITLES[event]}"
            sounds[f"block.{n}.{event}"] = e
    words = world.ASSETS / "lang/en_us.json"
    lang = json.loads(words.read_text())
    for name, (of, sub) in SAME.items():
        sounds[name] = {"subtitle": f"subtitles.endoverhaul.{name}", "sounds": sounds[of]["sounds"]}
        lang[f"subtitles.endoverhaul.{name}"] = sub
    words.write_text(json.dumps(lang, indent=2, ensure_ascii=False) + "\n")
    book.write_text(json.dumps(sounds, indent=2, ensure_ascii=False) + "\n")


if __name__ == "__main__":
    main()
