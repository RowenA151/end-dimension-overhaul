#!/usr/bin/env python3
"""The Peeled's back, added to its hand-made Blockbench model (geo/peeled.geo.json) and its texture:

  - the split down its back gets lips, where the skin has curled away from what is under it, and the spine in it gets
    side processes and spurs; a shoulder blade shows bare in the split, the other still pushes up under the skin;
  - loose skin bunched in folds round its waist and hips, at the elbows and behind the knees, like a sleeve slipping;
  - a second split up the back of its skull, bone in it, and folds at the nape.

Safe to run again: everything it adds is painted from texture row 64 down (free in the original), and it takes out what
it added before it starts. Nothing else on the sheet moves. Run scripts/etf-pack.py when its colours change.

Usage: python3 scripts/models/peeled_touchup.py
"""
from hollow_touchup import dress

# tones: top, upper edge, side, lower edge, underside
FOLD = ((128, 104, 158), (100, 80, 126), (66, 52, 85), (42, 33, 55), (20, 16, 28))
SKIN = ((78, 63, 98), (60, 48, 76), (42, 33, 54), (28, 22, 37), (15, 12, 21))
BONE = ((226, 218, 194), (206, 197, 173), (178, 168, 146), (134, 123, 108), (92, 82, 76))
RAW = ((30, 96, 92), (22, 72, 71), (15, 50, 51), (11, 37, 39), (8, 26, 29))
BG = (21, 17, 26, 255)  # the sheet's own ground
IN = ("north",)  # the face against its back


def build(add, bone, sheet):
    # The spine in the split.
    for i, y in enumerate((37.1, 35.0, 32.9, 30.8)):
        add("torso", ((.06, -.06)[i % 2], y, 2.12), (1.7 - .1 * i, .5, .4), BONE, skip=IN)
        add("torso", (0, y - .1, 2.55), (.5, .6, .7), BONE, rot=(-26, 0, 0), pivot=(0, y, 2.2), skip=IN)
    # The lips of it: skin curled back on itself, in lengths that don't line up.
    for x, y, h, w, turn, tilt in ((-1.05, 36.5, 3.4, .7, 24, 3), (-1.2, 33.2, 3.6, .8, 30, -4), (-1.0, 30.4, 2.3, .6, 20, 5),
                                   (3.05, 34.6, 3.9, .6, -20, 2), (3.0, 31.3, 3.0, .7, -26, -4)):
        add("torso", (x, y, 2.12), (w, h, .65), FOLD, rot=(0, turn, tilt), skip=IN)
    add("torso", (1.8, 29.75, 2.05), (2.7, .7, .7), FOLD, rot=(0, 0, -5), skip=IN)
    # One shoulder blade bare, one under the skin with its ridge.
    add("torso", (2.35, 35.9, 2.2), (1.2, 2.2, .35), BONE, rot=(0, -10, -14), skip=IN)
    add("torso", (-2.35, 36.0, 2.0), (1.9, 3.4, .7), SKIN, rot=(3, 12, 12), skip=IN)
    add("torso", (-2.3, 37.0, 2.4), (2.1, .55, .45), FOLD, rot=(3, 12, 22), skip=IN)
    # Its skin slipping: folds round the waist and the hips, each askew to the last.
    for b, y, z, w, h, tilt in (("torso", 29.35, 1.85, 6.6, .75, 3), ("pelvis", 28.5, 1.75, 6.2, .8, -4), ("pelvis", 27.55, 1.75, 5.6, .7, 3),
                                ("pelvis", 26.7, 1.6, 4.4, .6, -5)):
        add(b, (0, y, z), (w, h, .6), FOLD if b == "torso" or y > 28 else SKIN, rot=(0, 0, tilt), skip=IN)
    # Arms and legs: a slipped cuff at each elbow, creases behind the knees.
    for s, side in ((1, "left"), (-1, "right")):
        add("forearm_" + side, (s * 4.4, 25.0, .05), (2.1, .9, 2.2), SKIN, rot=(4, 0, s * 5))
        add("forearm_" + side, (s * 4.4, 24.0, .1), (1.95, .6, 2.05), SKIN, rot=(-3, 0, s * -4))
        add("shin_" + side, (s * 1.85, 13.3, .25), (2.2, .8, 2.2), SKIN, rot=(-6, 0, 0))
        add("shin_" + side, (s * 1.85, 12.2, .35), (2.05, .6, 1.9), SKIN, rot=(5, 0, 0))
    # The back of the skull: split from the crown, bone in it.
    add("head", (-.7, 45.0, 3.3), (1.3, 3.8, .25), RAW, skip=IN)
    add("head", (-.7, 45.7, 3.45), (.7, 2.0, .3), BONE, skip=IN)
    add("head", (-.7, 43.9, 3.45), (.5, 1.0, .3), BONE, skip=IN)
    add("head", (-1.6, 44.9, 3.45), (.7, 4.5, .6), FOLD, rot=(0, 22, 4), skip=IN)
    add("head", (.25, 45.2, 3.45), (.6, 3.9, .6), FOLD, rot=(0, -20, -5), skip=IN)
    add("head", (.1, 41.6, 3.35), (4.8, .8, .5), SKIN, rot=(0, 0, 3), skip=IN)
    add("head", (-.2, 40.75, 3.15), (3.6, .7, .5), SKIN, rot=(0, 0, -4), skip=IN)


if __name__ == "__main__":
    dress("peeled", 64, build, bg=BG)
