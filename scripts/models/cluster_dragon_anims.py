#!/usr/bin/env python3
"""The Cluster Dragon's clips. Every clip is written here; the earlier clips (hand-written JSON with no script, and
creature_anims.py's perch idles) are replaced deliberately, keeping their names, lengths and the root offsets the game
relies on (flight poses ride 28-30 px up on the root, perched poses stand on the ground, the curl sinks the body 33 px).

Personality: old, vast and unhurried. It moves like something that weighs as much as a hill: every wingbeat is a heave
that lifts the whole body a beat after the downstroke, the long neck keeps the head steady through it in an S-curve
that coils and uncoils, the tail rows behind as a wave travelling to the fin. Its wings fold and unfold in overlapping
stages (the arm leads, the forearm follows, the hand-tip comes last), it lands heavily (hind feet first, the forefeet
slamming down, the legs taking the weight, a whiplash through the neck and tail), and on its perch it sits like a cat
on a wall: breathing slow, looking round, stretching, curling up to sleep.

Conventions (GeckoLib JSON, right side; the left mirrors with Y and Z negated): wing Z + raises a wing segment,
wing arm Y + sweeps it back, fore Z - and tip Z + fold the hand back along the arm; neck X + bends down; legs X +
swings a hanging limb back.

Usage: python3 scripts/models/cluster_dragon_anims.py
"""
import math

from animlib import write
from posekit import TAU, arrive, check_loop, clamp, clip, pos, rot, scl, settle, sst, window

M = "cluster_dragon"
NECK = ("neck_1", "neck_2", "neck_3", "neck_4")
TAIL = tuple("tail_%d" % i for i in range(1, 9)) + ("tail_fin",)
FLY_Y = 30.0  # the root's lift in flight poses
FLY_NECK = 10.0  # the whole-neck pitch in flight: reaching forward and a little down
CURL_Y = -33.0  # the body's drop when curled up asleep

# folded wings (right side), as it sits on its perch
FOLD_ARM, FOLD_FORE, FOLD_TIP = (-52.0, 70.0, 56.0), (2.0, 1.0, -162.0), (-4.0, 22.0, 178.0)


def lerp3(a, b, w):
    return [x + (y - x) * w for x, y in zip(a, b)]


def wing(p, side_r, arm=(0, 0, 0), fore=(0, 0, 0), tip=(0, 0, 0)):
    """Adds a wing pose given for the right wing; side_r True for the right wing, False for its mirror."""
    for bone, v in (("wing_arm", arm), ("wing_fore", fore), ("wing_tip", tip)):
        if side_r:
            rot(p, bone + "_right", v[0], v[1], v[2])
        else:
            rot(p, bone + "_left", v[0], -v[1], -v[2])


def both(p, arm=(0, 0, 0), fore=(0, 0, 0), tip=(0, 0, 0)):
    wing(p, True, arm, fore, tip)
    wing(p, False, arm, fore, tip)


def folded(p, fa=1.0, ff=1.0, ft=1.0, side=None):
    """Wings folded by stage: fa the arm, ff the forearm, ft the tip (0 spread .. 1 folded). Overlap comes from giving
    the stages different timings."""
    for s in ((True, False) if side is None else (side,)):
        wing(p, s, lerp3((0, 0, 0), FOLD_ARM, fa), lerp3((0, 0, 0), FOLD_FORE, ff), lerp3((0, 0, 0), FOLD_TIP, ft))


def staged(w, lead=0.0, d=0.18):
    """Three overlapping stage weights for a fold or unfold driven by w (0..1): the arm leads, the fore and tip follow."""
    def st(k):
        return clamp((w - k * d) / (1 - 2 * d) if w > 0 else 0.0)
    return st(0), st(1), st(2)


def neck_s(p, base=0.0, s=1.0, yaw=0.0, lift=0.0):
    """The neck's S-curve: the base bends down (+X), the upper neck rises (-X) to bring the head level; s scales the
    S, base adds a whole-neck pitch, lift raises the head end, yaw turns along the neck (more toward the head)."""
    for i, (n, k) in enumerate(zip(NECK, (6.0, 3.0, -4.0, -6.0))):
        rot(p, n, base * (1.0 - 0.2 * i) + s * k - lift * (0.25 + 0.15 * i), yaw * (0.12 + 0.06 * i), 0)


def tail_wave(p, t, period, yaw=4.0, pitch=1.5, droop=0.0, lag=0.45, grow=0.12):
    """The tail rowing: a wave travelling from the hips to the fin, growing toward the tip; droop bends it down."""
    for i, n in enumerate(TAIL):
        a = 1 + grow * i
        rot(p, n, droop + pitch * a * math.sin(TAU * t / period - lag * i), yaw * a * math.sin(TAU * t / period - lag * i + 0.6), 0)


def tucked(p, k=1.0):
    """Legs drawn up under it in flight (k 0 standing .. 1 tucked)."""
    for s in ("right", "left"):
        rot(p, "foreleg_upper_" + s, 68 * k, 0, 0)
        rot(p, "foreleg_lower_" + s, -94 * k, 0, 0)
        rot(p, "forefoot_" + s, 30 * k, 0, 0)
        rot(p, "hindleg_upper_" + s, 62 * k, 0, 0)
        rot(p, "hindleg_lower_" + s, -40 * k, 0, 0)
        rot(p, "hindfoot_" + s, -50 * k, 0, 0)


def crouch(p, d, fore=1.0, hind=1.0):
    """Standing legs bent so the body sinks d px with the feet still planted: forelegs fold elbow-back, hind legs
    knee-forward (two equal 20 px segments each)."""
    a = math.degrees(math.acos(clamp(1 - d / 40.0, -1, 1)))
    for s in ("right", "left"):
        rot(p, "foreleg_upper_" + s, a * fore, 0, 0)
        rot(p, "foreleg_lower_" + s, -2 * a * fore, 0, 0)
        rot(p, "forefoot_" + s, a * fore, 0, 0)
        rot(p, "hindleg_upper_" + s, -a * hind, 0, 0)
        rot(p, "hindleg_lower_" + s, 2 * a * hind, 0, 0)
        rot(p, "hindfoot_" + s, -a * hind, 0, 0)
    pos(p, "body", 0, -d, 0)


def beat(p, ph, amp=26.0, bias=18.0, sweep=8.0, upfold=22.0, flex=16.0, heave=2.0, g=1.0):
    """One wingbeat at phase ph (radians; ph = pi/2 the wings at the top). The arm leads, the forearm and hand follow a
    beat later each and flex under load on the downstroke; on the upstroke the hand half folds back so the wing slips
    up through the air. The body heaves up a beat after the downstroke and the neck steadies the head against it. g fades
    the whole beat in or out (0 adds nothing)."""
    q = {}
    _beat(q, ph, amp, bias, sweep, upfold, flex, heave)
    for b, ch in q.items():
        for c, v in ch.items():
            (pos if c == "position" else rot)(p, b, *[g * x for x in v])


def _beat(p, ph, amp, bias, sweep, upfold, flex, heave):
    up = max(0.0, math.cos(ph))  # rising
    arm = (0.0, -sweep * math.cos(ph + 0.3), bias + amp * math.sin(ph))
    fore = (0.0, upfold * up, 0.55 * amp * math.sin(ph - 0.7) - flex * max(0.0, -math.cos(ph - 0.5)))
    tip = (0.0, 1.3 * upfold * max(0.0, math.cos(ph - 0.4)), 0.5 * amp * math.sin(ph - 1.3) - 0.6 * flex * max(0.0, -math.cos(ph - 0.9)))
    both(p, arm, fore, tip)
    h = -math.cos(ph - 0.5 * math.pi - 0.6)  # + a beat after the downstroke
    pos(p, "root", 0, heave * h, 0)
    rot(p, "body", -1.2 * h, 0, 0)
    rot(p, "neck_1", 1.8 * h, 0, 0)
    rot(p, "neck_3", -1.2 * h, 0, 0)
    rot(p, "head", -1.6 * math.cos(ph - 0.5 * math.pi - 1.0), 0, 0)
    for i, n in enumerate(TAIL[:6]):
        rot(p, n, 0.6 * (1 + 0.3 * i) * math.sin(ph - 0.5 * math.pi - 1.0 - 0.4 * i), 0, 0)


def flight_base(p):
    pos(p, "root", 0, FLY_Y, 0)
    tucked(p)
    neck_s(p, base=FLY_NECK, s=1.0)
    rot(p, "head", -12, 0, 0)


# ---------------------------------------------------------------- flight loops
def flap_loop(L, beats, glide=0.0, amp=26.0, bias=18.0, heave=2.0, sway=4.0, tail_period=None):
    """A flight loop of L s: `beats` wingbeats, then (glide) a share of the loop held with the wings set and spread,
    the body rolling slowly; starts and ends with the wings at the top of a beat."""
    def fn(t):
        p = {}
        flight_base(p)
        flap_T = L * (1 - glide)
        if t < flap_T or not glide:
            ph = 0.5 * math.pi + TAU * beats * t / flap_T
            w = 1.0
            if glide > 0:  # ease out of the last beat into the glide
                w = 1 - sst(flap_T - flap_T / beats * 0.5, flap_T, t)
            q = {}
            beat(q, ph, amp * (0.3 + 0.7 * w), bias, heave=heave * (0.3 + 0.7 * w))
            for b, ch in q.items():
                for c, v in ch.items():
                    pos(p, b, *v) if c == "position" else rot(p, b, *v)
            set_w = 1 - w
        else:
            back = sst(L - 0.12 * L, L, t)  # back toward the top of a full beat at the loop's end
            set_w = 1 - back
            k = 0.3 + 0.7 * back
            q = {}
            beat(q, 0.5 * math.pi + TAU * (t - flap_T) / (L - flap_T), amp * k, bias, heave=heave * k)  # one slow trim
            for b, ch in q.items():
                for c, v in ch.items():
                    pos(p, b, *v) if c == "position" else rot(p, b, *v)
        if glide:
            # the set wings in the glide: level, the hands spread and a little raised at the tips
            both(p, (0, 0, -bias * 0.8 * set_w), (0, 0, 2 * set_w), (0, 0, -6 * set_w))
        rot(p, "body", 0, 0, sway * math.sin(TAU * t / L))
        rot(p, "head", 0, -0.5 * sway * math.sin(TAU * t / L - 0.6), -0.8 * sway * math.sin(TAU * t / L - 0.3))
        tail_wave(p, t, tail_period or L / max(1, beats // 2 or 1), yaw=3.0)
        return p
    return fn


def glide(t):
    """Gliding (8 s): wings set and spread wide, only small corrections at the tips; the body rolls a little each way
    and the tail steers against it."""
    L = 8.0
    p = {}
    flight_base(p)
    pos(p, "root", 0, 1.0 * math.sin(TAU * t / L), 0)
    roll = 3.0 * math.sin(TAU * t / L)
    rot(p, "body", 0.8 * math.sin(TAU * t / L * 2), 0, roll)
    both(p, (0, -2 * math.sin(TAU * t / L * 2), 6 + 1.5 * math.sin(TAU * t / L * 2)), (0, 0, 2 * math.sin(TAU * t / L * 2 - 0.5)),
         (0, 0, -8 + 3 * math.sin(TAU * t / L * 4 - 1.0)))
    rot(p, "head", 0, 0, -0.8 * roll)
    tail_wave(p, t, L / 2, yaw=3.0, pitch=0.8)
    return p


def soar(t):
    """Soaring its circle (10 s): set wings, a long slow roll one way and the other with one lazy beat between, the
    neck and head turning into the circle and the tail sweeping wide."""
    L = 10.0
    p = {}
    flight_base(p)
    roll = 14.0 * math.sin(TAU * t / L)
    rot(p, "body", 0, 0, roll)
    pos(p, "root", 0, 3.0 * math.sin(TAU * t / L + 0.5 * math.pi), 0)
    lazy = window(t, 4.0, 4.4, 5.4, 6.0)
    q = {}
    beat(q, 0.5 * math.pi + TAU * clamp((t - 4.0) / 2.0), 22.0 * lazy, 0.0, heave=1.5 * lazy)
    for b, ch in q.items():
        for c, v in ch.items():
            pos(p, b, *v) if c == "position" else rot(p, b, *v)
    # the inner wing (the side it rolls toward) dips, the outer lifts; tips flex with it
    wing(p, True, (0, 0, 6 + 0.25 * roll), (0, 0, 1), (0, 0, -6 + 0.2 * roll))
    wing(p, False, (0, 0, 6 - 0.25 * roll), (0, 0, 1), (0, 0, -6 - 0.2 * roll))
    neck_s(p, yaw=-0.6 * roll)
    rot(p, "head", 0, -0.4 * roll, -0.5 * roll)
    tail_wave(p, t, L / 2, yaw=6.0, pitch=1.0)
    for i, n in enumerate(TAIL):
        rot(p, n, 0, 0.25 * roll * (i + 1) / len(TAIL), 0)
    return p


def bank(side):
    """Banking (4 s): rolled hard into the turn, the inner wing low and the outer high and still beating slowly, the
    neck and head turned into the turn and the head held toward the horizon; the tail sweeps out to steer."""
    s = 1 if side == "left" else -1  # + rolls to the left (+Z drops the left side)

    def fn(t):
        L = 4.0
        p = {}
        flight_base(p)
        roll = 26.0 * s
        rot(p, "body", 0, 4 * s, roll)
        ph = 0.5 * math.pi + TAU * 2 * t / L
        q = {}
        beat(q, ph, 14.0, 12.0, heave=1.2)
        for b, ch in q.items():
            for c, v in ch.items():
                pos(p, b, *v) if c == "position" else rot(p, b, *v)
        inner, outer = (False, True) if s > 0 else (True, False)
        wing(p, inner, (0, 4, -8), (0, 6, -6), (0, 0, -4))
        wing(p, outer, (0, -4, 8), (0, 0, 4), (0, 0, 6))
        neck_s(p, yaw=10 * s)
        rot(p, "head", 0, 8 * s, -0.7 * roll)
        tail_wave(p, t, L / 2, yaw=3.0)
        for i, n in enumerate(TAIL):
            rot(p, n, 0, -3.0 * s * (1 + 0.1 * i), 0)
        return p
    return fn


def hover(t):
    """Hovering (1.4 s, one beat): body reared steeply up, the wings driving full and deep forward-and-back strokes, the
    hands folding hard on the upstroke; legs hanging forward, the tail hanging and swinging with each beat."""
    L = 1.4
    p = {}
    pos(p, "root", 0, FLY_Y, 0)
    rot(p, "body", -25, 0, 0)
    ph = 0.5 * math.pi + TAU * t / L
    beat(p, ph, 40.0, 12.0, sweep=22.0, upfold=34.0, flex=22.0, heave=2.6)
    neck_s(p, base=22.0, s=1.2)
    rot(p, "head", 8, 0, 0)
    swing = math.sin(ph - 1.6)
    for s in ("right", "left"):
        rot(p, "foreleg_upper_" + s, -18 + 4 * swing, 0, 0)
        rot(p, "foreleg_lower_" + s, -20 - 3 * swing, 0, 0)
        rot(p, "forefoot_" + s, 2 + 8 * math.sin(ph - 2.2), 0, 0)
        rot(p, "hindleg_upper_" + s, 6 + 7 * swing, 0, 0)
        rot(p, "hindleg_lower_" + s, -10, 0, 0)
        rot(p, "hindfoot_" + s, -24 + 6 * math.sin(ph - 2.2), 0, 0)
    tail_wave(p, t, L, yaw=2.0, pitch=1.5, droop=7.0)
    return p


def charge(t):
    """Charging (1 s loop): wings swept back half folded into a dive, small fast flicks at the tips, the neck driven
    straight out, jaw a little open, the tail streamlined and quivering."""
    L = 1.0
    p = {}
    flight_base(p)
    rot(p, "body", 14, 0, 0)
    both(p, (0, 38, 14 + 3 * math.sin(TAU * t / L * 2)), (0, 20, -10 + 4 * math.sin(TAU * t / L * 2 - 0.8)), (0, 18, 6 + 6 * math.sin(TAU * t / L * 2 - 1.6)))
    for n, v in zip(NECK, (14, -2, -6, -8)):
        rot(p, n, v, 0, 0)
    rot(p, "head", -6, 0, 0)
    rot(p, "jaw", 8 + 2 * math.sin(TAU * t / L * 4), 0, 0)
    tail_wave(p, t, L / 2, yaw=1.5, pitch=0.8)
    return p


def charge_windup(t):
    """Charge wind-up (1.4 s): it rears back in the air, wings flaring high and wide, the neck coiling back into a tight
    S like a striking snake; a held beat; then the coil starts to release into the dive."""
    p = {}
    flight_base(p)
    rear = sst(0.0, 0.6, t) * (1 - sst(1.1, 1.4, t))
    rel = sst(1.1, 1.4, t)
    pos(p, "root", 0, 4.0 * rear, 0)
    rot(p, "body", -20 * rear + 14 * rel, 0, 0)
    both(p, (0, -10 * rear + 38 * rel, 30 * rear + 14 * rel), (0, 0, 20 * rear - 10 * rel), (0, 8 * rear + 18 * rel, 20 * rear + 6 * rel))
    for n, v in zip(NECK, (10, 22, -22, -26)):
        rot(p, n, v * rear, 0, 0)
    rot(p, "neck_1", 14 * rel, 0, 0)
    rot(p, "head", 8 * rear * math.sin(TAU * t / 0.25) * 0.15 - 6 * rel, 0, 0)
    rot(p, "jaw", 18 * window(t, 0.4, 0.6, 1.0, 1.2) + 8 * rel, 0, 0)
    for i, n in enumerate(TAIL):
        rot(p, n, 4 * rear, 3 * rear * math.sin(TAU * t / 0.7 - 0.4 * i), 0)
    return p


def strafe(t):
    """A strafing pass (2.4 s): it drops a wing and slides down across its target, the neck snaking out to aim, the
    jaw snapping open to spit, then it pulls up with two hard beats."""
    p = {}
    flight_base(p)
    dive = sst(0.0, 0.5, t) * (1 - sst(1.4, 1.9, t))
    aim = window(t, 0.5, 0.8, 1.2, 1.5)
    pull = sst(1.4, 2.4, t)
    rot(p, "body", 10 * dive - 8 * window(t, 1.5, 1.8, 2.0, 2.4), 0, 14 * dive * math.sin(TAU * t / 2.4))
    both(p, (0, 30 * dive, -10 * dive), (0, 14 * dive, 0), (0, 12 * dive, 0))
    if t > 1.4:
        q = {}
        beat(q, 0.5 * math.pi + TAU * 2 * (t - 1.4) / 1.0, 30.0, 18.0, heave=2.0, g=pull)
        for b, ch in q.items():
            for c, v in ch.items():
                pos(p, b, *v) if c == "position" else rot(p, b, *v)
    for n, v in zip(NECK, (-6, -4, 2, 4)):
        rot(p, n, v * aim, 0, 0)
    rot(p, "head", 10 * aim, 0, 0)
    rot(p, "jaw", 30 * window(t, 0.9, 1.0, 1.15, 1.4), 0, 0)
    tail_wave(p, t, 1.2, yaw=3.0)
    return p


# ---------------------------------------------------------------- perched
def perch_base(p, t=0.0, L=8.0, breath=1.0):
    """Perched: standing square on its four legs, wings folded along its sides, the neck in a raised S with the head
    level, the tail lying in a lazy curve; a slow breath."""
    folded(p)
    neck_s(p, base=-6.0, s=1.6, lift=4.0)
    rot(p, "head", 6, 0, 0)
    b = 0.5 - 0.5 * math.cos(TAU * t / (L / 2))
    scl(p, "chest", 1 + 0.03 * b * breath, 1 + 0.025 * b * breath, 1)
    pos(p, "body", 0, 0.4 * b * breath, 0)
    rot(p, "heart_plate_left", 0, 0, -4 * b * breath)
    rot(p, "heart_plate_right", 0, 0, 4 * b * breath)
    rot(p, "neck_1", -1.5 * b * breath, 0, 0)
    for i, n in enumerate(TAIL):
        rot(p, n, 1.0, 2.5 + 2.5 * math.sin(TAU * t / L - 0.35 * i), 0)
    # the folded wings settle and lift a fraction with each breath, the tips last
    wing(p, True, (0, 0, 1.5 * b * breath), (0, 0, 0), (0, 0, 1.0 * math.sin(TAU * t / (L / 2) - 1.2) * breath))
    wing(p, False, (0, 0, 1.5 * b * breath), (0, 0, 0), (0, 0, 1.0 * math.sin(TAU * t / (L / 2) - 1.2) * breath))


PL = 8.0


def perch_idle(t):
    """Its perch idle: breathing slow, its weight easing from the forelegs to the hind and back, the head drifting."""
    p = {}
    perch_base(p, t, PL)
    sh = math.sin(TAU * t / PL)
    crouch(p, 0.0)
    pos(p, "body", 0, 0, 0.6 * sh)
    rot(p, "body", 0.8 * sh, 0, 1.0 * math.sin(TAU * t / PL - 0.8))
    rot(p, "head", 0, 8 * math.sin(TAU * t / PL - 1.2), 2 * math.sin(TAU * t / PL - 1.5))
    neck_s(p, s=0.15 * sh, yaw=6 * math.sin(TAU * t / PL - 0.9))
    return p


def perch_breathe(t):
    """Deep breaths: three great ones, the chest swelling and the heart plates lifting, the neck rising with each
    in-breath, a curl of breath at the jaw on each out-breath."""
    p = {}
    perch_base(p, t, PL, breath=2.4)
    for k in range(4):
        rot(p, "jaw", 7 * math.exp(-((t - (2.2 + 2.0 * k)) % PL / 0.25 - 1.5) ** 2), 0, 0)
    b = 0.5 - 0.5 * math.cos(TAU * t / (PL / 2))
    neck_s(p, lift=3 * b)
    return p


def perch_look(t):
    """It looks round: the head leads, the neck following in a travelling turn and the shoulders last; a long hold one
    side with a tilt of the head, a quicker turn to the other, back."""
    p = {}
    perch_base(p, t, PL)
    a = arrive(t, 0.6, 1.8, 0.08) * 1.0 - arrive(t, 3.6, 4.4, 0.1) * 1.9 + arrive(t, 5.8, 7.0, 0.06) * 0.9
    late = arrive(t, 0.9, 2.2, 0.05) * 1.0 - arrive(t, 3.9, 4.8, 0.05) * 1.9 + arrive(t, 6.0, 7.4, 0.04) * 0.9
    rot(p, "head", -4 * abs(a), 24 * a, 12 * a)
    neck_s(p, yaw=40 * late)
    rot(p, "body", 0, 6 * late, 0)
    rot(p, "chest", 0, 4 * late, 0)
    return p


def perch_wing_stretch(t):
    """A wing stretch: the folded wings lift and open in stages (the arm, then the forearm, then the hand snapping
    open), spread wide and high and held, a shake that runs out to the tips; they fold again, the hands first tucking
    in, then the arms drawing back; it rises on its legs as it stretches."""
    p = {}
    perch_base(p, t, PL)
    folded(p, -1, -1, -1)  # undo the folded pose so the stages control the wings
    up = sst(0.6, 2.4, t)
    down = sst(4.8, 6.8, t)
    a1, f1, t1 = staged(up)
    a2, f2, t2 = staged(down)  # refolding: the tip leads, the arm last
    fa = 1 - a1 + t2
    ff = 1 - f1 + f2
    ft = 1 - t1 + a2
    folded(p, clamp(fa), clamp(ff), clamp(ft))
    spread = window(t, 1.8, 2.6, 4.6, 5.4)
    both(p, (-20 * spread, 18 * spread, 34 * spread), (0, 0, -8 * spread), (0, 0, 10 * spread))
    shake = window(t, 3.4, 3.6, 4.2, 4.5)
    for k, bone in enumerate(("arm", "fore", "tip")):
        v = 5 * shake * math.sin(TAU * t / 0.22 - 0.9 * k)
        args = {"arm": (0, 0, v), "fore": (0, 0, 0), "tip": (0, 0, 0)}
        args[bone] = (0, 0, v)
        both(p, *(args[x] for x in ("arm", "fore", "tip")))
    rise = window(t, 1.2, 2.4, 4.8, 6.0)
    pos(p, "body", 0, 1.5 * rise, 0)
    rot(p, "body", -6 * rise, 0, 0)
    neck_s(p, base=-8 * rise, lift=4 * rise)
    rot(p, "head", -10 * rise, 0, 0)
    rot(p, "jaw", 16 * window(t, 2.6, 3.0, 3.3, 3.8), 0, 0)
    return p


def perch_tail_sweep(t):
    """A long lazy sweep of the tail across the perch and back, the wave travelling out to a flick of the fin, the head
    turning to watch it go."""
    p = {}
    perch_base(p, t, PL)
    e = sst(0.4, 1.6, t) * (1 - sst(6.4, 7.6, t))
    for i, n in enumerate(TAIL):
        rot(p, n, -1.0 * e, (5 + 2.0 * i) * e * math.sin(TAU * t / (PL / 1.5) - 0.35 * i), 0)
    rot(p, "tail_fin", 0, 18 * e * math.sin(TAU * t / (PL / 1.5) - 3.6), 0)
    rot(p, "head", 0, -14 * e * math.sin(TAU * t / (PL / 1.5) - 0.8), 0)
    neck_s(p, yaw=-14 * e * math.sin(TAU * t / (PL / 1.5) - 0.5))
    rot(p, "hips", 0, 3 * e * math.sin(TAU * t / (PL / 1.5)), 0)
    return p


def perch_roar(t):
    """A calm roar at its perch (3 s): it draws back and up, chest swelling, wings half lifting in stages; the neck
    uncoils high and the roar goes up to the sky, the jaw trembling; it settles back down."""
    p = {}
    perch_base(p, t, 3.0, breath=0.0)
    draw = sst(0.0, 0.7, t)
    out = sst(2.2, 3.0, t)
    e = draw * (1 - out)
    pos(p, "body", 0, 3 * e, 2 * e)
    rot(p, "body", -14 * e, 0, 0)
    scl(p, "chest", 1 + 0.06 * e, 1 + 0.05 * e, 1)
    crouch(p, 0.0)
    rot(p, "foreleg_upper_right", -16 * e, 0, 0)
    rot(p, "foreleg_upper_left", -16 * e, 0, 0)
    folded(p, -0.4 * e, -0.25 * window(t, 0.3, 0.9, 1.9, 2.6), -0.15 * window(t, 0.5, 1.1, 1.8, 2.5))
    neck_s(p, base=-18 * e, s=1 - 0.6 * e, lift=6 * e)
    trem = window(t, 0.8, 1.0, 2.0, 2.3) * math.sin(TAU * t / 0.15)
    rot(p, "head", -20 * e + 1.5 * trem, 0, 0)
    rot(p, "jaw", 42 * window(t, 0.6, 0.9, 2.0, 2.4) + 2 * trem, 0, 0)
    return p


# ---------------------------------------------------------------- landing, takeoff, rest
def land(t):
    """Landing (2.6 s, then perched): it flares, rearing up with the wings driving forward to brake and the hind legs
    reaching down; drops; the hind feet strike first and the forefeet slam down after, the legs bending deep under the
    weight; the jolt whips through the neck and slaps the tail; the wings shudder and fold in overlapping stages."""
    p = {}
    flare = sst(0.0, 0.5, t) * (1 - sst(1.0, 1.3, t))
    drop = sst(0.3, 1.0, t)  # 0 in the air .. 1 down
    strike = 1.0
    hind_down, fore_down = 1.0, 1.2
    pos(p, "root", 0, FLY_Y * (1 - drop), 0)
    # pitch: reared to brake, rocking forward onto the forefeet, an overshoot nose-down, settle
    pitch = -26 * flare + 7 * sst(1.0, 1.2, t) * math.exp(-max(0.0, t - 1.2) * 4)
    rot(p, "body", pitch, 0, 0)
    # legs: tucked in the air, reaching down before touching, then the impact crouch and recovery
    tuck = 1 - sst(0.0, 0.5, t)
    tucked(p, tuck)
    reach = sst(0.2, 0.8, t) * (1 - sst(hind_down, hind_down + 0.25, t))
    for s in ("right", "left"):
        rot(p, "hindleg_upper_" + s, -24 * reach, 0, 0)
        rot(p, "hindleg_lower_" + s, 10 * reach, 0, 0)
        rot(p, "foreleg_upper_" + s, -30 * reach * (1 - sst(fore_down - 0.1, fore_down, t)), 0, 0)
    impact = (settle(t, fore_down, 1.0, 1.3, 3.5) if t > fore_down else 0.0)
    squat = 7.0 * sst(hind_down, fore_down + 0.08, t) * math.exp(-max(0.0, t - fore_down - 0.08) * 2.2)
    crouch(p, max(0.0, squat + 2.0 * impact) * sst(hind_down - 0.05, hind_down, t))
    scl(p, "chest", 1 + 0.04 * max(0.0, impact), 1 - 0.03 * max(0.0, impact), 1)
    # wings: braking strokes during the flare, a shudder at impact, then fold (arm, fore, tip)
    if t < 1.1:
        q = {}
        beat(q, 0.5 * math.pi + TAU * 1.6 * t, 36.0, 14.0, sweep=-18.0, upfold=26.0, heave=0.0, g=1 - sst(0.8, 1.1, t))
        for b, ch in q.items():
            for c, v in ch.items():
                rot(p, b, *v) if c == "rotation" else None
    both(p, (0, -20 * flare, 0), (0, 0, 0), (0, 0, 0))
    shud = window(t, fore_down, fore_down + 0.05, fore_down + 0.25, fore_down + 0.45) * math.sin(TAU * t / 0.18)
    both(p, (0, 0, 6 * shud), (0, 0, 4 * shud), (0, 0, -5 * shud))
    fa, ff, ft = staged(sst(1.3, 2.4, t), d=0.16)
    folded(p, fa, ff, ft)
    # the neck takes the jolt like a whip: base, middle and head each a little later
    perch_neck = sst(1.0, 2.2, t)
    neck_s(p, base=FLY_NECK * (1 - perch_neck) - 6 * perch_neck, s=1 + 0.6 * perch_neck, lift=4 * perch_neck)
    for k, n in enumerate(NECK):
        rot(p, n, 7 * (settle(t, fore_down + 0.04 * k, 1.0, 1.5, 3.2) if t > fore_down + 0.04 * k else 0.0), 0, 0)
    rot(p, "head", -12 * (1 - perch_neck) + 6 * perch_neck - 8 * (settle(t, fore_down + 0.2, 1.0, 1.5, 3.0) if t > fore_down + 0.2 else 0.0), 0, 0)
    rot(p, "jaw", 14 * window(t, fore_down, fore_down + 0.08, fore_down + 0.2, fore_down + 0.5), 0, 0)
    # the tail swings down and slaps the ground, the wave running to the fin
    for i, n in enumerate(TAIL):
        tt = t - fore_down - 0.05 * i
        rot(p, n, 6 * flare + (-6 * settle(tt, 0.0, 1.0, 1.4, 3.0) if tt > 0 else 0.0) + 1.0 * perch_neck, 2.5 * perch_neck, 0)
    # end exactly on the perch idle's first pose
    end = sst(2.2, 2.6, t)
    q = perch_idle(0.0)
    if end > 0:
        cur = {b: {c: list(v) for c, v in ch.items()} for b, ch in p.items()}
        keys = set(cur) | set(q)
        out = {}
        for b in keys:
            for c in set(cur.get(b, {})) | set(q.get(b, {})):
                rest = [1.0] * 3 if c == "scale" else [0.0] * 3
                a, z = cur.get(b, {}).get(c, rest), q.get(b, {}).get(c, rest)
                out.setdefault(b, {})[c] = lerp3(a, z, end)
        return out
    return p


def takeoff(t):
    """Takeoff (2.2 s, then a wingbeat): it crouches deep and raises its wings high and back (anticipation), springs,
    the wings coming down in a huge first stroke as the legs push off and trail; two more beats climbing, the legs
    tucking up and the neck reaching out into flight."""
    p = {}
    unfold = sst(0.0, 0.5, t)
    fa, ff, ft = staged(unfold, d=0.15)
    folded(p, 1 - fa, 1 - ff, 1 - ft)
    crouch_d = 8.0 * sst(0.0, 0.45, t) * (1 - sst(0.5, 0.65, t))
    air = sst(0.55, 2.2, t)
    crouch(p, crouch_d)
    pos(p, "root", 0, FLY_Y * air ** 0.8, 0)
    rot(p, "body", 6 * sst(0.0, 0.45, t) * (1 - sst(0.5, 0.6, t)) - 18 * window(t, 0.5, 0.7, 1.0, 1.8), 0, 0)
    raise_w = sst(0.15, 0.5, t) * (1 - sst(0.5, 0.65, t))
    both(p, (0, 20 * raise_w, 60 * raise_w), (0, 0, 20 * raise_w), (0, 0, 10 * raise_w))
    if t > 0.5:
        k = sst(0.5, 0.7, t)
        q = {}
        beat(q, 0.5 * math.pi + TAU * 3 * (t - 0.5) / 1.7, 44 - 14 * sst(1.0, 2.2, t), 18.0, heave=0.0, g=k)
        for b, ch in q.items():
            for c, v in ch.items():
                rot(p, b, *v) if c == "rotation" else None
    trail = window(t, 0.55, 0.7, 1.0, 1.5)
    for s in ("right", "left"):
        rot(p, "hindleg_upper_" + s, 30 * trail, 0, 0)
        rot(p, "hindfoot_" + s, -30 * trail, 0, 0)
    tucked(p, sst(1.0, 1.8, t))
    neck_s(p, base=FLY_NECK * air - 6 * (1 - air) - 10 * window(t, 0.0, 0.4, 0.5, 0.7), s=1.6 - 0.6 * air, lift=4 * (1 - air))
    rot(p, "head", -12 * air + 6 * (1 - air), 0, 0)
    for i, n in enumerate(TAIL):
        tt = t - 0.6 - 0.05 * i
        rot(p, n, 4 * (settle(tt, 0.0, 1.0, 1.0, 2.0) if tt > 0 else 0.0), 0, 0)
    return p


def lie_down(t):
    """Lying down to sleep (4.2 s, then curled): it turns round once on the spot like a dog, lowers its hindquarters,
    then the forequarters, the neck sweeping round along its side and the tail curling the other way to meet it, the
    wings settling over it like a blanket."""
    w = sst(1.0, 3.6, t)
    turn = window(t, 0.0, 0.5, 0.9, 1.3)
    hind = sst(1.0, 2.2, t)
    fore = sst(1.8, 3.0, t)
    p = blend(perch_idle(0.0), rest_pose(0.0), w)
    rot(p, "body", -10 * hind * (1 - fore) + 0, 18 * turn, 0)
    pos(p, "body", 0, -4 * hind * (1 - w), 0)
    return p


def rest_pose(t, L=10.0):
    """Curled up asleep: legs folded under, neck round along its left side with the head on its forelegs, the tail round
    the other way, the wings folded low over its back; slow deep breaths, a puff at the nostrils, a twitch of the fin."""
    p = {}
    pos(p, "body", 0, CURL_Y, 0)
    for s, k in (("right", -1), ("left", 1)):
        rot(p, "foreleg_upper_" + s, 90, 0, 0)
        rot(p, "foreleg_lower_" + s, -154, 0, 0)
        rot(p, "forefoot_" + s, 64, 0, 0)
        rot(p, "hindleg_upper_" + s, -85, 0, 20 * k)
        rot(p, "hindleg_lower_" + s, 170, 0, 0)
        rot(p, "hindfoot_" + s, -90, 0, 0)
    for n, v in zip(NECK, ((70, -28), (22, -38), (-1, -42), (-10, -36))):
        rot(p, n, v[0], v[1], 0)
    rot(p, "head", 28, -14, 84)
    rot(p, "tail_1", 16, 19, 0)
    rot(p, "tail_2", 10, 19, 0)
    for n in TAIL[2:-1]:
        rot(p, n, 2, 19, 0)
    rot(p, "tail_fin", 0, 22, 0)
    both(p, (-103, 72, 42), (8, 18, -167), (-4, 22, -165))
    b = 0.5 - 0.5 * math.cos(TAU * t / (L / 2))
    scl(p, "chest", 1 + 0.04 * b, 1 + 0.03 * b, 1)
    pos(p, "body", 0, 0.5 * b, 0)
    rot(p, "neck_1", 1.5 * b, 0, 0)
    both(p, (0, 0, 1.5 * b), (0, 0, 0), (0, 0, -1.0 * b))
    rot(p, "jaw", 4 * math.exp(-((t % (L / 2)) - 4.4) ** 2 / 0.02), 0, 0)
    rot(p, "tail_fin", 0, 10 * math.exp(-((t - 7.3) / 0.12) ** 2) - 6 * math.exp(-((t - 7.6) / 0.12) ** 2), 0)
    rot(p, "wing_tip_right", 0, 0, -4 * math.exp(-((t - 2.8) / 0.1) ** 2))
    return p


def rest_curled(t):
    return rest_pose(t, 10.0)


def wake_up(t):
    """Waking (3.4 s, then perched): an eye opens (the head lifts off its forelegs), a long blink of a stillness, the head
    rises on the neck uncoiling round, a shake that runs from the head down the neck; it pushes up onto its forelegs,
    then its hind legs, the wings resettling."""
    lift = sst(0.4, 1.4, t)
    up = sst(1.6, 2.8, t)
    p = blend(rest_pose(0.0), perch_idle(0.0), up)
    rot(p, "head", -20 * lift * (1 - up), 0, -30 * lift * (1 - up))
    rot(p, "neck_4", -12 * lift * (1 - up), 0, 0)
    rot(p, "neck_3", -8 * lift * (1 - up), 0, 0)
    shake = window(t, 1.2, 1.3, 1.6, 1.8)
    for k, n in enumerate(("head", "neck_4", "neck_3", "neck_2")):
        rot(p, n, 0, 0, 10 * shake * math.sin(TAU * t / 0.25 - 0.8 * k))
    pos(p, "body", 0, 0, 0)
    rot(p, "body", -18 * window(t, 1.6, 2.0, 2.2, 2.8), 0, 0)
    rot(p, "jaw", 24 * window(t, 0.9, 1.1, 1.2, 1.5), 0, 0)
    return p


def blend(a, b, w):
    out = {}
    for bone in set(a) | set(b):
        for c in set(a.get(bone, {})) | set(b.get(bone, {})):
            rest = [1.0] * 3 if c == "scale" else [0.0] * 3
            out.setdefault(bone, {})[c] = lerp3(a.get(bone, {}).get(c, rest), b.get(bone, {}).get(c, rest), w)
    return out


def breath(t):
    """Breathing fire from its perch (3.6 s, then perched): it draws back, the chest and throat swelling and the heart
    plates flaring as it inhales; the head lowers and the jaw drops, and it sweeps the breath slowly across, the neck
    leading the head; it closes its jaw and settles."""
    p = {}
    perch_base(p, t, 3.6, breath=0.0)
    inhale = sst(0.0, 0.9, t) * (1 - sst(1.0, 1.2, t))
    blast = sst(1.0, 1.25, t) * (1 - sst(3.0, 3.5, t))
    scl(p, "chest", 1 + 0.08 * inhale, 1 + 0.06 * inhale, 1)
    scl(p, "neck_4", 1 + 0.1 * inhale, 1 + 0.1 * inhale, 1)
    rot(p, "heart_plate_left", 0, 0, -16 * inhale)
    rot(p, "heart_plate_right", 0, 0, 16 * inhale)
    pos(p, "body", 0, 1.5 * inhale, 2.0 * inhale)
    rot(p, "body", -8 * inhale + 6 * blast, 0, 0)
    crouch(p, 3.0 * blast)
    sweep = math.sin(math.pi * clamp((t - 1.2) / 1.9) - 0.5 * math.pi) * blast
    neck_s(p, base=-12 * inhale + 20 * blast, s=1 - 0.5 * blast, yaw=24 * sweep, lift=-4 * blast)
    rot(p, "head", -12 * inhale + 18 * blast, 10 * sweep, 0)
    rot(p, "jaw", 40 * blast + 2 * blast * math.sin(TAU * t / 0.12), 0, 0)
    folded(p, -0.15 * inhale, 0, 0)
    for i, n in enumerate(TAIL):
        rot(p, n, 0, -6 * sweep * (1 + 0.1 * i), 0)
    return p


def roar(t):
    """Roaring at an intruder from its perch (2 s, then perched): it rears with the wings half thrown open (arm first,
    then hand), the neck lashing forward with the roar and the jaw wide, the tail lashing; back down."""
    p = {}
    perch_base(p, t, 2.0, breath=0.0)
    e = sst(0.0, 0.5, t) * (1 - sst(1.6, 2.0, t))
    pos(p, "body", 0, 3 * e, 3 * e)
    rot(p, "body", -20 * e, 0, 0)
    crouch(p, 0.0)
    rot(p, "foreleg_upper_right", -22 * e, 0, 0)
    rot(p, "foreleg_upper_left", -22 * e, 0, 0)
    a, f, tp = staged(e, d=0.12)
    folded(p, -0.55 * a, -0.45 * f, -0.4 * tp)
    lash = window(t, 0.5, 0.7, 1.3, 1.6)
    neck_s(p, base=-10 * e + 18 * lash, s=1 - 0.4 * lash)
    rot(p, "head", -16 * e + 10 * lash, 0, 0)
    rot(p, "jaw", 46 * lash, 0, 0)
    for i, n in enumerate(TAIL):
        rot(p, n, 0, 12 * e * math.sin(TAU * t / 0.8 - 0.5 * i), 0)
    return p


# ---------------------------------------------------------------- overlays and one-shots
def crystal_heal(t):
    """Healing by a crystal's beam (2 s overlay on any pose): the heart plates open wide and the chest pulses."""
    p = {}
    b = 0.5 - 0.5 * math.cos(TAU * t / 1.0)
    rot(p, "heart_plate_left", 0, 0, -22 - 6 * b)
    rot(p, "heart_plate_right", 0, 0, 22 + 6 * b)
    scl(p, "chest", 1 + 0.04 * b, 1 + 0.03 * b, 1)
    return p


def spit(t):
    """Spitting a fireball (0.9 s overlay): the neck draws back, then lunges, the jaw snapping open at the end of the
    lunge and the head kicking up with the recoil."""
    p = {}
    back = window(t, 0.0, 0.25, 0.3, 0.4)
    lunge = window(t, 0.3, 0.42, 0.5, 0.9)
    rot(p, "neck_1", 14 - 10 * back + 10 * lunge, 0, 0)
    rot(p, "neck_3", -4 + 8 * back - 10 * lunge, 0, 0)
    rot(p, "head", -10 - 8 * back + 10 * lunge - 10 * window(t, 0.45, 0.5, 0.55, 0.8), 0, 0)
    rot(p, "jaw", 44 * window(t, 0.38, 0.45, 0.55, 0.8), 0, 0)
    return p


def hurt(t):
    """Hit (0.55 s overlay): the head snaps aside and the jaw gapes; a flinch through the chest (only the head, jaw and
    chest are keyed, so it lays over flight or perch alike)."""
    p = {}
    h = settle(t, 0.0, 1.0, 2.2, 6.0)
    rot(p, "head", -14 * h, 12 * h, 10 * h)
    rot(p, "jaw", 30 * max(0.0, window(t, 0.0, 0.06, 0.15, 0.45)), 0, 0)
    rot(p, "chest", 3 * h, 0, -4 * h)
    return p


def shed_scale(t):
    """Shedding a scale (1.8 s overlay): a shudder runs down its side from the shoulder to the tail, the scale lifting,
    tearing free and falling away (shed_scale is keyed to scale 0 at the end); the head turns to look."""
    p = {}
    sh = window(t, 0.1, 0.3, 0.7, 1.0) * math.sin(TAU * t / 0.12)
    rot(p, "chest", 0, 0, 2.0 * sh)
    rot(p, "head", 6 * window(t, 0.2, 0.6, 1.2, 1.6), -30 * window(t, 0.2, 0.6, 1.2, 1.6), 0)
    lift = sst(0.2, 0.8, t)
    fall = sst(0.8, 1.5, t)
    rot(p, "shed_scale", 0, 0, -40 * lift - 80 * fall)
    pos(p, "shed_scale", -2 * fall, -26 * fall ** 2, 0)
    s = max(0.01, 1 - sst(1.3, 1.6, t))
    scl(p, "shed_scale", s, s, s)
    return p


def replant(t):
    """Replanting a Chain Post (2.6 s overlay while it flies): the neck curls down to look at the ground below, the
    jaw opens and breath streams down to drive the post in, a nod as it rings home, the neck uncoiling back."""
    p = {}
    look = sst(0.0, 0.7, t) * (1 - sst(2.0, 2.6, t))
    neck_s(p, base=FLY_NECK, s=1.0)  # the flight neck it starts and ends on (this clip replaces the neck's pose)
    for n, v in zip(NECK, (22, 14, 6, 4)):
        rot(p, n, v * look, 0, 0)
    rot(p, "head", -12 + 26 * look + 8 * window(t, 1.6, 1.7, 1.75, 1.9), 0, 0)
    rot(p, "jaw", 30 * window(t, 0.8, 1.0, 1.6, 1.8), 0, 0)
    return p


def death(t):
    """Death (10 s, held): rising slowly into the air (as the old dragon does), it convulses, wings thrashing then
    hanging, the neck arching back with a last long roar, the tail lashing then going slack; it ends limp."""
    p = {}
    pos(p, "root", 0, FLY_Y + 40 * sst(0.5, 10.0, t), 0)
    thrash = window(t, 0.0, 0.4, 3.0, 5.0)
    limp = sst(4.0, 7.0, t)
    tucked(p, 1 - 0.6 * limp)
    for s in ("right", "left"):
        rot(p, "foreleg_upper_" + s, 20 * limp, 0, 0)
        rot(p, "hindleg_upper_" + s, 10 * limp, 0, 0)
    q = {}
    beat(q, 0.5 * math.pi + TAU * t / 0.9, 30 * thrash, 10 * thrash, heave=0)
    for b, ch in q.items():
        for c, v in ch.items():
            rot(p, b, *v) if c == "rotation" else None
    both(p, (0, 0, -40 * limp), (0, 0, -20 * limp), (0, 0, -10 * limp))
    arch = window(t, 1.0, 2.0, 5.0, 7.0)
    neck_s(p, base=FLY_NECK * (1 - arch) - 20 * arch + 40 * limp, s=1 - 0.8 * arch, lift=8 * arch)
    rot(p, "head", -30 * arch + 30 * limp + 3 * arch * math.sin(TAU * t / 0.2), 0, 0)
    rot(p, "jaw", 46 * window(t, 1.2, 1.8, 5.0, 6.5) + 14 * limp, 0, 0)
    rot(p, "body", 10 * limp, 0, 3 * thrash * math.sin(TAU * t / 1.3))
    rot(p, "heart_plate_left", 0, 0, -20 * arch)
    rot(p, "heart_plate_right", 0, 0, 20 * arch)
    for i, n in enumerate(TAIL):
        rot(p, n, 8 * limp, 10 * thrash * math.sin(TAU * t / 1.1 - 0.5 * i), 0)
    return p


def resummon(t):
    """Reborn on the Heart (4 s, then flying): it rises out of the Heart curled in a ball, wings wrapped round it; the
    neck uncoils, the wings burst open in stages (arm, forearm, hand), a roar, and the first wingbeat."""
    p = {}
    pos(p, "root", 0, FLY_Y, 0)
    pos(p, "body", 0, -12 * (1 - sst(0.0, 2.0, t)), 0)
    curl = 1 - sst(1.2, 2.4, t)
    tucked(p, 1.0)
    fa, ff, ft = staged(sst(1.6, 2.8, t), d=0.14)
    folded(p, 1 - fa, 1 - ff, 1 - ft)
    both(p, (0, 0, 30 * window(t, 2.2, 2.7, 3.0, 3.6)), (0, 0, 0), (0, 0, 0))
    neck_s(p, base=FLY_NECK, s=1 + curl, lift=-6 * curl)
    for i, n in enumerate(NECK):  # it uncoils from the base outward: the neck rises before the head comes up
        rot(p, n, 50 * (1.0 - 0.2 * i) * (1 - sst(1.0 + 0.2 * i, 2.0 + 0.2 * i, t)), 0, 0)
    rot(p, "head", -12 + 40 * curl - 20 * window(t, 2.6, 2.9, 3.2, 3.6), 0, 0)
    rot(p, "jaw", 44 * window(t, 2.6, 2.9, 3.2, 3.6), 0, 0)
    for i, n in enumerate(TAIL):
        rot(p, n, 12 * curl, 14 * curl, 0)
    rot(p, "heart_plate_left", 0, 0, -20 * window(t, 0.0, 0.5, 2.0, 3.0))
    rot(p, "heart_plate_right", 0, 0, 20 * window(t, 0.0, 0.5, 2.0, 3.0))
    if t > 3.2:
        q = {}
        beat(q, 0.5 * math.pi + TAU * (t - 3.2) / 0.8 * 0.5, 26.0, 18.0, heave=0, g=sst(3.2, 3.4, t))
        for b, ch in q.items():
            for c, v in ch.items():
                rot(p, b, *v) if c == "rotation" else None
    return p


# ---------------------------------------------------------------- the face
SHUT = 0.12  # a shut eye's height: a bright line under the brow


def eyes(p, left, right=None):
    """The eyes, 0 wide open .. 1 shut (the life layer's blinks go on top)."""
    for side, v in (("left", left), ("right", left if right is None else right)):
        if v:
            scl(p, "eye_" + side, 1, 1 - (1 - SHUT) * clamp(v), 1)


# How shut the eyes are through each clip (left, right): a narrowing before it strikes, a wince when hit, sleep. In the
# sleeping loop one eye opens a crack, looks, and shuts again.
EYES = {
    "lie_down": lambda t: (0.35 * window(t, 0.6, 1.4, 2.6, 3.0) + sst(2.8, 4.0, t),) * 2,
    "rest_curled": lambda t: (1 - 0.6 * window(t, 6.2, 6.5, 8.0, 8.5), 1),
    "wake_up": lambda t: (1 - 0.7 * window(t, 0.1, 0.35, 0.7, 0.9) - sst(1.0, 1.25, t),
                          1 - sst(1.0, 1.25, t)),
    "charge_windup": lambda t: (0.45 * window(t, 0.1, 0.4, 1.4, 1.5),) * 2,
    "charge": lambda t: (0.45,) * 2,
    "breath": lambda t: (0.4 * window(t, 0.5, 1.0, 2.8, 3.4),) * 2,
    "roar": lambda t: (0.5 * window(t, 0.4, 0.6, 1.4, 1.8),) * 2,
    "perch_roar": lambda t: (0.5 * window(t, 0.6, 0.9, 2.0, 2.5),) * 2,
    "hurt": lambda t: (window(t, 0.0, 0.05, 0.25, 0.5),) * 2,
    "perch_breathe": lambda t: (0.55 * window(t, 2.0, 3.2, 5.0, 6.0),) * 2,
    "perch_wing_stretch": lambda t: (0.7 * window(t, 1.6, 2.4, 4.4, 5.4),) * 2,
    "death": lambda t: (0.6 * window(t, 0.0, 0.4, 3.0, 4.5) + sst(5.5, 8.5, t),) * 2,
    "resummon": lambda t: (1 - sst(1.8, 2.3, t),) * 2,
}


def tongue(p, t, period=0.9):
    """The tongue lies in the jaw while it is shut and lifts off it as the jaw drops, its tip curling and trembling."""
    gape = p.get("jaw", {}).get("rotation", (0, 0, 0))[0]
    k = clamp((gape - 8) / 34.0)
    if k > 0:
        rot(p, "tongue", -13 * k, 4 * k * math.sin(TAU * t / period), 0)
        rot(p, "tongue_tip", (16 + 5 * math.sin(TAU * t / 0.16)) * k, 7 * k * math.sin(TAU * t / period - 0.9), 0)


def faced(name, fn):
    """A clip with its face: eyes by EYES, the tongue following the jaw."""
    def g(t):
        p = fn(t)
        if name in EYES:
            eyes(p, *EYES[name](t))
        tongue(p, t)
        return p
    return g


def main():
    clips = {
        "fly": clip(4.0, faced("fly", flap_loop(4.0, 3)), fps=20),
        "fly_loose": clip(4.8, faced("fly_loose", flap_loop(4.8, 3, glide=0.35, amp=28.0, sway=6.0)), fps=20),
        "fly_lazy": clip(6.0, faced("fly_lazy", flap_loop(6.0, 2, glide=0.55, amp=24.0, sway=7.0)), fps=16),
        "glide": clip(8.0, faced("glide", glide), fps=10),
        "soar": clip(10.0, faced("soar", soar), fps=10),
        "bank_left": clip(4.0, faced("bank_left", bank("left")), fps=16),
        "bank_right": clip(4.0, faced("bank_right", bank("right")), fps=16),
        "hover": clip(1.4, faced("hover", hover), fps=30),
        "charge": clip(1.0, faced("charge", charge), fps=24),
        "charge_windup": clip(1.4, faced("charge_windup", charge_windup), loop=False, fps=24),
        "strafe": clip(2.4, faced("strafe", strafe), loop=False, fps=24),
        "perch_idle": clip(PL, faced("perch_idle", perch_idle), fps=8),
        "perch_breathe": clip(PL, faced("perch_breathe", perch_breathe), fps=12),
        "perch_look": clip(PL, faced("perch_look", perch_look), fps=12),
        "perch_wing_stretch": clip(PL, faced("perch_wing_stretch", perch_wing_stretch), fps=16),
        "perch_tail_sweep": clip(PL, faced("perch_tail_sweep", perch_tail_sweep), fps=12),
        "perch_roar": clip(3.0, faced("perch_roar", perch_roar), loop=False, fps=20),
        "land": clip(2.6, faced("land", land), loop=False, fps=30),
        "takeoff": clip(2.2, faced("takeoff", takeoff), loop=False, fps=30),
        "lie_down": clip(4.2, faced("lie_down", lie_down), loop=False, fps=16),
        "rest_curled": clip(10.0, faced("rest_curled", rest_curled), fps=10),
        "wake_up": clip(3.4, faced("wake_up", wake_up), loop=False, fps=20),
        "breath": clip(3.6, faced("breath", breath), loop=False, fps=20),
        "roar": clip(2.0, faced("roar", roar), loop=False, fps=24),
        "crystal_heal": clip(2.0, faced("crystal_heal", crystal_heal), fps=12),
        "spit": clip(0.9, faced("spit", spit), loop=False, fps=30),
        "hurt": clip(0.55, faced("hurt", hurt), loop=False, fps=30),
        "shed_scale": clip(1.8, faced("shed_scale", shed_scale), loop=False, fps=24),
        "replant": clip(2.6, faced("replant", replant), loop=False, fps=20),
        "death": clip(10.0, faced("death", death), loop="hold", fps=12),
        "resummon": clip(4.0, faced("resummon", resummon), loop=False, fps=20),
    }
    for n, c in clips.items():
        if c.get("loop") is True:
            check_loop(n, c)
    write(M, clips)


if __name__ == "__main__":
    main()
