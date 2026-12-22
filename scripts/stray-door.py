#!/usr/bin/env python3
"""Draws the Stray Doorway's animated texture (docs/21): strands of abyss cyan that sway in the dark, tiling both
ways and looping over its frames, and the dim standing texture of a doorway that leads nowhere new.  python3 scripts/stray-door.py"""
import json
import math
from pathlib import Path

import numpy as np
from PIL import Image

OUT = Path(__file__).resolve().parent.parent / "src/main/resources/assets/endoverhaul/textures/block/stray_door.png"
N, FRAMES = 16, 16
RAMP = [(6, 20, 30), (10, 38, 50), (18, 70, 82), (30, 118, 122), (48, 178, 170), (63, 230, 210), (168, 250, 238)]


def frame(t, still=False):
    y, x = np.mgrid[0:N, 0:N] / N * math.tau
    bend = 0.5 * np.sin(y + t) + 0.3 * np.sin(x * 2 - y + t)
    # upright strands that lean and part, close enough together that the 16 px tile does not show
    v = 0.55 * np.sin(3 * x + 2 * bend + 0.6 * np.sin(2 * y - t)) + 0.3 * np.sin(5 * x - y + bend + t) + 0.25 * np.sin(2 * x + 3 * y - 2 * t)
    v = (v + 1.1) / 2.2
    v = np.clip(0.12 + 0.95 * v ** 1.7, 0, 0.999) * (0.5 if still else 0.84)
    out = np.zeros((N, N, 4), np.uint8)
    out[..., :3] = np.array(RAMP)[(v * len(RAMP)).astype(int)]
    out[..., 3] = 225
    return out


Image.fromarray(np.vstack([frame(i / FRAMES * math.tau) for i in range(FRAMES)])).save(OUT)
OUT.with_name(OUT.name + ".mcmeta").write_text(json.dumps({"animation": {"frametime": 3, "interpolate": True}}) + "\n")
# a still doorway: the same light, dimmed and standing
Image.fromarray(frame(2.0, True)).save(OUT.with_name("stray_door_still.png"))
