"""The synthesizer behind scripts/mob-sounds.py: numpy only, every sound here made from maths (recordings: sound_samples.py).

Everything is mono at SR (a positional Minecraft sound must be mono). A signal is a float array; `R` is a seeded
numpy Generator. A contour ("pts") is a number, or a list of (position 0..1, value) points joined by straight lines.
"""
import subprocess

import numpy as np

SR = 44100
TAU = 2 * np.pi


def n_of(dur):
    return max(1, int(dur * SR))


def curve(pts, n):
    if np.isscalar(pts):
        return np.full(n, float(pts))
    p = np.asarray(pts, float)
    return np.interp(np.linspace(0, 1, n), p[:, 0], p[:, 1])


def wander(R, n, rate):
    """Smooth random movement in -1..1, about `rate` turns a second."""
    k = max(4, int(n / SR * rate) + 3)
    x = np.linspace(0, k - 1, n)
    i = np.minimum(x.astype(int), k - 2)
    t = x - i
    t = t * t * (3 - 2 * t)
    v = R.uniform(-1, 1, k)
    return v[i] * (1 - t) + v[i + 1] * t


def fft_len(n):
    return 1 << (int(n) - 1).bit_length()


def eq(x, gain):
    """Static filter: gain(f) gives the linear gain at each frequency."""
    N = fft_len(len(x) + 2048)
    f = np.fft.rfftfreq(N, 1 / SR)
    return np.fft.irfft(np.fft.rfft(x, N) * gain(f), N)[: len(x)]


def lowpass(x, fc, order=2):
    return eq(x, lambda f: 1 / np.sqrt(1 + (f / fc) ** (2 * order)))


def highpass(x, fc, order=2):
    return eq(x, lambda f: 1 / np.sqrt(1 + (fc / np.maximum(f, 1e-3)) ** (2 * order)))


def band(x, lo, hi, order=2):
    return highpass(lowpass(x, hi, order), lo, order)


def formants(x, forms, floor=0.0):
    """Time-varying resonances. forms: [(centre pts, bandwidth pts, gain pts)]."""
    W, H = 1024, 256
    win = np.sqrt(np.hanning(W + 1)[:W])
    pad = np.concatenate([np.zeros(W), x, np.zeros(W)])
    m = (len(pad) - W) // H + 1
    idx = np.arange(W)[None, :] + H * np.arange(m)[:, None]
    X = np.fft.rfft(pad[idx] * win, axis=1)
    f = np.fft.rfftfreq(W, 1 / SR)[None, :]
    # Contours run over the signal itself, not the padding.
    pos = np.clip((H * np.arange(m) + W / 2 - W) / max(1, len(x)), 0, 1)

    def at(p):
        if np.isscalar(p):
            return np.full((m, 1), float(p))
        p = np.asarray(p, float)
        return np.interp(pos, p[:, 0], p[:, 1])[:, None]

    g = np.full((m, W // 2 + 1), float(floor))
    for c, b, a in forms:
        c, b, a = at(c), at(b), at(a)
        g = g + a / (1 + ((f - c) / (b / 2)) ** 2)
    y = np.fft.irfft(X * g, W, axis=1) * win
    out = np.zeros(len(pad))
    for k in range(4):  # frames four apart never overlap
        s = y[k::4]
        flat = s.reshape(-1)
        out[H * k : H * k + len(flat)] += flat[: len(out) - H * k]
    return out[W : W + len(x)] / 2


def noise(R, dur):
    return R.standard_normal(n_of(dur))


def voice(R, dur, f0, forms, breath=0.15, rough=0.1, tilt=1.1, jitter=0.01, sub=0.0, growl=0.0, growl_rate=28, vib=0.0,
          vib_rate=5.5, drive=0.0, floor=0.01, top=9000):
    """A throat: a pulse train with jitter, shimmer and a cracked sub-octave, plus breath, through moving formants."""
    n = n_of(dur)
    t = np.arange(n) / SR
    f = curve(f0, n) * (1 + jitter * wander(R, n, 60) + 0.012 * wander(R, n, 7) + vib * np.sin(TAU * vib_rate * t + R.uniform(0, 6)))
    ph = np.cumsum(f) / SR + R.uniform(0, 1)
    x = np.zeros(n)
    for k in range(1, int(min(90, top / max(30, f.min()))) + 1):
        amp = k ** -tilt * np.clip((top * 1.15 - f * k) / (top * 0.15), 0, 1)
        x += amp * np.sin(TAU * k * ph + 0.35 * k)
    cyc = np.floor(ph).astype(int)
    cyc -= cyc.min()
    x *= 1 + rough * R.uniform(-1, 1, cyc.max() + 1)[cyc] + sub * np.where(cyc % 2 == 0, 1.0, -1.0)
    if growl:
        g = np.sin(TAU * np.cumsum(growl_rate * (1 + 0.25 * wander(R, n, 9))) / SR)
        x *= 1 - growl * 0.5 * (1 + g)
    pulse = 0.5 + 0.5 * np.cos(TAU * ph)
    x = x / (np.std(x) + 1e-9) * (1 - breath) + R.standard_normal(n) * (0.35 + 0.65 * pulse) * breath
    if drive:
        x = np.tanh(x * drive) / np.tanh(drive)
    return formants(x, forms, floor)


VOWELS = {"a": (700, 1150, 2500), "o": (450, 800, 2500), "u": (320, 700, 2300), "e": (480, 1700, 2500),
          "i": (300, 2100, 2900), "m": (250, 900, 2200), "r": (420, 1250, 1650)}


def vowels(word, scale=1.0, bw=1.0, gains=(1.0, 0.6, 0.25)):
    """Formants gliding through a word's vowels. scale < 1 is a bigger throat."""
    w = [VOWELS[c] for c in word]
    at = np.linspace(0, 1, len(w)) if len(w) > 1 else [0.0]
    return [([(p, v[i] * scale) for p, v in zip(at, w)] if len(w) > 1 else w[0][i] * scale, (90, 130, 200)[i] * bw * (0.6 + 0.4 * scale), gains[i])
            for i in range(3)]


def shaped(x, pts, power=1.0):
    return x * curve(pts, len(x)) ** power


def ad(x, attack=0.005, decay=None, curve_=5.0):
    """Fast rise, exponential fall over the whole length (or `decay` seconds to -60 dB)."""
    n = len(x)
    t = np.arange(n) / SR
    d = decay if decay else n / SR
    return x * np.minimum(1, t / max(attack, 1e-4)) * np.exp(-6.9 * t / d * (curve_ / 5.0))


def modal(R, dur, freqs, t60, amps=None, strike=0.002, spread=0.0):
    """A struck body: decaying partials. t60 in seconds, one for all or one each."""
    n = n_of(dur)
    t = np.arange(n) / SR
    freqs = np.atleast_1d(np.asarray(freqs, float))
    t60 = np.broadcast_to(t60, freqs.shape)
    amps = np.broadcast_to(1.0 if amps is None else amps, freqs.shape)
    out = np.zeros(n)
    for f, d, a in zip(freqs, t60, amps):
        f = f * (1 + spread * R.uniform(-1, 1))
        if f < 16000:
            out += a * np.sin(TAU * f * t + R.uniform(0, TAU)) * np.exp(-6.9 * t / d)
    return out * np.minimum(1, t / strike)


CHITIN = np.array([1.0, 1.62, 2.41, 3.3, 4.7])
GLASS = np.array([1.0, 2.32, 4.25, 6.63, 9.38])
BAR = np.array([1.0, 2.756, 5.404, 8.933])
STONE = np.array([1.0, 1.41, 1.93, 2.62, 3.37, 4.4])
WOOD = np.array([1.0, 2.05, 3.4, 5.1])


def tick(R, f, d=0.02, body=CHITIN, hiss=0.5):
    """One small hard knock: a leg on stone, a mandible, a pebble."""
    x = modal(R, d * 1.6 + 0.01, f * body, d * np.linspace(1, 0.5, len(body)), np.linspace(1, 0.25, len(body)), 0.0004, 0.05)
    nz = ad(R.standard_normal(len(x)), 0.0003, d * 0.5)
    return x + hiss * band(nz, f * 0.7, min(15000, f * 5))


def chain(R, dur=0.35, f=1900, links=6, spread=0.12):
    """Links falling on each other: small bright bars, each struck a little differently."""
    parts = []
    for _ in range(links):
        ff = f * R.uniform(0.75, 1.5)
        parts.append((modal(R, 0.28, ff * np.array([1, 1.51, 2.31, 3.67, 5.2]), R.uniform(0.08, 0.26), [1, .8, .7, .5, .35], 0.0005, 0.04)
                      + 0.5 * ad(highpass(R.standard_normal(n_of(0.28)), 3000), 0.0003, 0.02), abs(R.normal(0, spread)), R.uniform(0.35, 1)))
    return fit(mix(*parts), dur)


def bubble(R, f, d=0.06, rise=1.2):
    """A bubble in liquid: a sine that climbs as it closes."""
    n = n_of(d * 1.4)
    t = np.arange(n) / SR
    ph = np.cumsum(f * (1 + rise * (t / d) ** 1.5)) / SR
    return np.sin(TAU * ph) * np.exp(-6 * t / d) * np.minimum(1, t / 0.002)


def bubbles(R, dur, count, lo, hi, d=(0.03, 0.1), rise=1.2, dens=None):
    parts = [(bubble(R, np.exp(R.uniform(np.log(lo), np.log(hi))), R.uniform(*d), rise * R.uniform(0.4, 1.3)),
              (R.beta(*dens) if dens else R.uniform(0, 1)) * dur * 0.85, R.uniform(0.3, 1)) for _ in range(count)]
    return fit(mix(*parts), dur)


def whoosh(R, dur, centre, width=0.8, amp=((0, 0), (0.4, 1), (1, 0))):
    """Air moving: noise in a band that sweeps. width is the bandwidth over the centre."""
    n = n_of(dur)
    c = centre if np.isscalar(centre) else [(p, v) for p, v in centre]
    w = centre * width if np.isscalar(centre) else [(p, v * width) for p, v in centre]
    return curve(amp, n) ** 1.4 * formants(R.standard_normal(n), [(c, w, 1.0)])


def grit(R, dur, count, lo, hi, d=(0.008, 0.03), body=STONE, dens=None, fall=0.0):
    """Many small knocks: gravel, crumbling, rattling. fall lowers the later ones."""
    parts = []
    for _ in range(count):
        p = R.beta(*dens) if dens else R.uniform(0, 1)
        f = np.exp(R.uniform(np.log(lo), np.log(hi))) * (1 - fall * p)
        parts.append((tick(R, f, R.uniform(*d), body, 0.8), p * dur * 0.92, R.uniform(0.15, 1) ** 1.5))
    return fit(mix(*parts), dur)


def rasp(R, dur, rate, f, body=CHITIN, d=0.008, amp=((0, 0.2), (0.3, 1), (1, 0)), loose=0.12):
    """A file drawn over ridges (an insect's voice): ticks at `rate` a second, ringing at `f`."""
    n = n_of(dur)
    r, fc, a = curve(rate, n), curve(f, n), curve(amp, n)
    out = np.zeros(n + n_of(0.1))
    grains = [tick(R, 1000.0, d * 1000 / 1000, body, 0.7) for _ in range(3)]
    t = 0.0
    while t < dur - 0.002:
        i = int(t * SR)
        g = grains[R.integers(3)]
        k = fc[i] / 1000 * R.uniform(0.96, 1.04)
        m = max(8, int(len(g) / k))
        s = np.interp(np.linspace(0, len(g) - 1, m), np.arange(len(g)), g)
        e = min(len(out), i + m)
        out[i:e] += s[: e - i] * a[i] * R.uniform(0.6, 1)
        t += max(0.0015, (1 + loose * R.normal()) / r[i])
    return out[:n]


def thump(R, f=70, d=0.25, drop=0.6, click=0.3):
    """Weight coming down: a low sine that sags, with a dull knock on top."""
    n = n_of(d * 1.3)
    t = np.arange(n) / SR
    x = np.sin(TAU * np.cumsum(f * (1 + drop * np.exp(-t / (d * 0.15)))) / SR) * np.exp(-6.9 * t / d) * np.minimum(1, t / 0.002)
    return x + click * lowpass(ad(R.standard_normal(n), 0.0006, d * 0.25), 900)


def rumble(R, dur, lo=30, hi=160, amp=((0, 0), (0.3, 1), (1, 0)), churn=14):
    n = n_of(dur)
    x = band(R.standard_normal(n), lo, hi)
    return x / (np.std(x) + 1e-9) * curve(amp, n) * (0.7 + 0.3 * wander(R, n, churn))


def tone(dur, f, amp=((0, 0), (0.2, 1), (1, 0)), partials=((1, 1.0),), beat=0.0, vib=0.0, vib_rate=5):
    """A held pure-ish tone: a hum, a bell without its strike. beat (Hz) adds a second, detuned copy."""
    n = n_of(dur)
    t = np.arange(n) / SR
    ph = np.cumsum(curve(f, n) * (1 + vib * np.sin(TAU * vib_rate * t))) / SR
    x = sum(a * (np.sin(TAU * k * ph) + (np.sin(TAU * (k * ph + beat * k * t) + 1) if beat else 0)) for k, a in partials)
    return x * curve(amp, n)


def mix(*parts):
    """mix(sig, (sig, at seconds), (sig, at, gain), ...)"""
    parts = [p if isinstance(p, tuple) else (p,) for p in parts]
    parts = [(p[0], p[1] if len(p) > 1 else 0.0, p[2] if len(p) > 2 else 1.0) for p in parts]
    out = np.zeros(max(len(s) + int(at * SR) for s, at, _ in parts))
    for s, at, g in parts:
        i = int(at * SR)
        out[i : i + len(s)] += s * g
    return out


def fit(x, dur):
    n = n_of(dur)
    if len(x) < n:
        return np.pad(x, (0, n - len(x)))
    x = x[:n].copy()
    f = min(n, n_of(0.01))
    x[-f:] *= np.linspace(1, 0, f)
    return x


def unit(x):
    """Same average power whatever made it, so gains in a mix mean something."""
    a = np.abs(x)
    live = x[a > a.max() * 0.03] if a.max() > 0 else x
    return x / (np.std(live) + 1e-9)


def repitch(x, k):
    return np.interp(np.arange(0, len(x) - 1, k), np.arange(len(x)), x)


def space(R, x, secs=0.6, wet=0.2, dark=2500):
    """A short hollow tail: the End has no walls near, so it stays faint."""
    n = n_of(secs)
    t = np.arange(n) / SR
    ir = lowpass(R.standard_normal(n) * np.exp(-6.9 * t / secs), dark, 1)
    ir[: n_of(0.012)] = 0
    ir /= np.sqrt((ir**2).sum()) + 1e-9
    N = fft_len(len(x) + n)
    y = np.fft.irfft(np.fft.rfft(x, N) * np.fft.rfft(ir, N), N)[: len(x) + n]
    return np.pad(x, (0, n)) + wet * y


def loudness(x):
    """Loudest 100 ms, in dB, with the ear's weighting roughed in. The same measure is used on vanilla's sounds."""
    w = 4410
    if len(x) < w:
        x = np.pad(x, (0, w - len(x)))
    y = eq(x, lambda f: (f**2 / (f**2 + 60**2)) * (1 + 0.6 * (f**2 / (f**2 + 1700**2))))
    c = np.cumsum(np.r_[0, y * y])
    return 10 * np.log10((c[w:] - c[:-w]).max() / w + 1e-12)


def finish(x, target, low=35):
    """Trim silence, clean the bottom end, bring to the target loudness, and round off any peak over full scale."""
    x = lowpass(highpass(x - x.mean(), low), 15000, 3)
    big = np.flatnonzero(np.abs(x) > np.abs(x).max() * 0.004)
    x = x[max(0, big[0] - 40) : big[-1] + 1].copy()
    a, b = min(len(x), 60), min(len(x), n_of(0.03))
    x[:a] *= np.linspace(0, 1, a)
    x[-b:] *= np.linspace(1, 0, b)
    for _ in range(3):
        x *= 10 ** ((target - loudness(x)) / 20)
        over = np.abs(x) > 0.6
        x[over] = np.sign(x[over]) * (0.6 + 0.32 * np.tanh((np.abs(x[over]) - 0.6) / 0.32))
    return x


def write(path, x):
    path.parent.mkdir(parents=True, exist_ok=True)
    pcm = (np.clip(x, -1, 1) * 32767).astype("<i2").tobytes()
    subprocess.run(["ffmpeg", "-y", "-v", "error", "-f", "s16le", "-ar", str(SR), "-ac", "1", "-i", "-", "-map_metadata", "-1",
                    "-fflags", "+bitexact", "-flags:a", "+bitexact", "-c:a", "libvorbis", "-q:a", "3", str(path)], input=pcm, check=True)
