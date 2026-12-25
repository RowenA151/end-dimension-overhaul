"""Real recordings for scripts/mob-sounds.py: cut, slowed or sped like tape, bent, cleaned and layered.

The recordings are in scripts/sound-sources (public domain, CC0; who recorded each is in its CREDITS.md). A creature's
voice is a real throat changed until it is no animal you know: slower is bigger, backwards is stranger.
"""
import subprocess
from functools import lru_cache
from pathlib import Path

import numpy as np

from sound_synth import SR, curve, n_of, unit

SOURCES = Path(__file__).resolve().parent / "sound-sources"


@lru_cache(maxsize=None)
def recording(name):
    out = subprocess.run(["ffmpeg", "-v", "error", "-i", str(SOURCES / f"{name}.ogg"), "-f", "f32le", "-ac", "1", "-ar", str(SR), "-"], capture_output=True, check=True)
    return clean(np.frombuffer(out.stdout, np.float32).astype(float))


def clean(x, floor=0.12):
    """Takes the room's steady hiss out: each frequency's quietest tenth is what the room does alone."""
    w, h = 1024, 256
    if len(x) < 4 * w:
        return x
    pad = np.pad(x, w)
    idx = np.arange(0, len(pad) - w, h)[:, None] + np.arange(w)
    win = np.hanning(w)
    S = np.fft.rfft(pad[idx] * win, axis=1)
    mag = np.abs(S)
    hiss = np.percentile(mag[4:-4], 8, axis=0)
    keep = np.clip(1 - 1.5 * hiss / (mag + 1e-9), floor, 1)
    keep = (keep + np.roll(keep, 1, 0) + np.roll(keep, -1, 0)) / 3
    y, norm = np.zeros(len(pad)), np.zeros(len(pad))
    for i, f in zip(idx[:, 0], np.fft.irfft(S * keep, w, axis=1)):
        y[i : i + w] += f * win
        norm[i : i + w] += win**2
    return (y / np.maximum(norm, 0.1))[w:-w]


def rec(name, at=0.0, dur=None, pitch=1.0, back=False, fade=(0.008, 0.06)):
    """A stretch of a recording. pitch changes speed and pitch together, as tape does: a number, or [(place, pitch), ...]."""
    x = recording(name)
    if dur is not None and (at + dur) * SR > len(x) + 0.03 * SR:
        raise ValueError(f"{name}: asked for {at:.2f} to {at + dur:.2f} s of {len(x) / SR:.2f} s")
    x = x[n_of(at) if at else 0 : None if dur is None else n_of(at) + n_of(dur)]
    if np.abs(x).max() < 0.035 * np.abs(recording(name)).max():
        raise ValueError(f"{name}: only room noise at {at:.2f} s, and evening out its level would play it loud")
    if back:
        x = x[::-1]
    if np.isscalar(pitch):
        pos = np.arange(0, len(x) - 1, pitch)
        if pitch > 1:
            x = soften(x, 0.46 / pitch)
    else:
        top = max(p for _, p in pitch)
        if top > 1:
            x = soften(x, 0.46 / top)
        c = curve(pitch, len(x))
        pos, p = [], 0.0
        while p < len(x) - 1:
            pos.append(p)
            p += c[int(p)]
        pos = np.array(pos)
    y = np.interp(pos, np.arange(len(x)), x)
    a, b = min(len(y) // 2, n_of(fade[0])), min(len(y) // 2, n_of(fade[1]))
    y[:a] *= np.linspace(0, 1, a)
    y[len(y) - b :] *= np.linspace(1, 0, b) ** 1.5
    return unit(y)


def soften(x, cut):
    """Low-pass at cut (of the sample rate), so nothing folds back when sped up."""
    f = np.fft.rfft(x)
    f[int(cut * len(x)) :] = 0
    return np.fft.irfft(f, len(x))


def cry(name, at, dur, k=1.0, lift=1.2, fall=0.75, **kw):
    """A stretch of voice that jumps up and falls away: a hurt or a call."""
    return rec(name, at, dur, [(0, 0.92 * k), (0.2, lift * k), (1, fall * k)], **kw)


def shape(x, pts):
    return x * curve(pts, len(x))


@lru_cache(maxsize=None)
def onsets(name):
    """Where each separate hit in a recording starts (s): a step, a knock, a click."""
    x = np.abs(recording(name))
    h = n_of(0.005)
    e = x[: len(x) // h * h].reshape(-1, h).max(axis=1)
    out = []
    for i in range(len(e)):
        before = e[max(0, i - 8) : i]
        if e[i] > 0.16 * e.max() and (len(before) == 0 or e[i] > 2.2 * before.mean()) and (not out or i - out[-1] > 14):
            out.append(i)
    return [max(0, i * h / SR - 0.006) for i in out]


def hit(name, i, dur=0.25, pitch=1.0, fade=(0.002, 0.08)):
    """The i-th separate hit of a recording (it wraps round), so a step or a knock never lands on the gap between two."""
    at = onsets(name)
    start = at[i % len(at)]
    return rec(name, start, min(dur, len(recording(name)) / SR - start), pitch, fade=fade)


def hits(R, name, count, gap, dur=0.12, pitch=1.0, slow=1.0, spread=0.08):
    """Several hits one after the other, never quite even: legs, clicks, shards."""
    parts, t = [], 0.0
    for _ in range(count):
        parts.append((hit(name, int(R.integers(1000)), dur, pitch * R.uniform(1 - spread, 1 + spread)), t, R.uniform(0.5, 1)))
        t += gap * R.uniform(0.65, 1.35)
        gap *= slow
    return unit(sum_(parts))


# Glass that rings one clean note: where a stroke starts in the recording (s), how long it lasts, its note (Hz). The bowl rings
# two, and its note is an octave under the upper one: so the lower one falls on the scale as well.
BELLS = {"tiny_chimes_a": (0.42, 1.6, 3871), "water_glass": (1.4, 2.9, 1035), "bowl_high": (0.025, 5.5, 1879 / 2)}
FIVE = (0, 2, 4, 7, 9)


def key(i):
    """The i-th note (Hz) of the Chime Crawlers' scale, five notes an octave from A4: whichever of them sound at once, they are a chord."""
    return 440 * 2 ** ((12 * (i // 5) + FIVE[i % 5]) / 12)


def bell(name, i, dur=0.6, back=False, fade=None):
    """A stroke of real glass, re-pitched to the i-th note of key(). dur: seconds as heard."""
    at, most, hz = BELLS[name]
    pitch = key(i) / hz
    return rec(name, at, min(most, dur * pitch), pitch, back, fade or ((dur * 0.8, 0.02) if back else (0.004, dur * 0.8)))


def sum_(parts):
    out = np.zeros(max(len(s) + int(t * SR) for s, t, _ in parts))
    for s, t, g in parts:
        out[int(t * SR) : int(t * SR) + len(s)] += s * g
    return out


def prompt(x, by=0.06):
    """A hurt sound answers the blow at once: if it only swells to its full level later, its start is lifted to meet it."""
    level = np.sqrt(np.convolve(x ** 2, np.ones(n_of(0.01)) / n_of(0.01), "same"))
    full, early = 0.75 * level.max(), level[: n_of(by)].max()
    if early >= full:
        return x
    loud = max(int(np.argmax(level >= full)), n_of(by) + 1)
    lift = min(3.5, full / max(early, 1e-6))
    gain = np.interp(np.arange(len(x)), [0, n_of(by), loud], [lift, lift, 1])
    return x * gain
