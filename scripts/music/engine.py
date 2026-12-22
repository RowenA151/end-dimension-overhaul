"""The End's music engine: plays recorded instruments (all CC0, see fetch.py), hall reverb, stretched and reversed
textures, mixing and mastering. The pieces are in tracks.py. Needs numpy, scipy, soundfile, ffmpeg."""
import io, os, re, subprocess, zipfile, functools
import xml.etree.ElementTree as ET
import numpy as np, soundfile as sf
from scipy.signal import fftconvolve, butter, sosfilt, sosfiltfilt
from scipy.ndimage import map_coordinates, uniform_filter1d

SR = 44100
LIB = os.environ.get('END_MUSIC_SAMPLES', os.path.expanduser('~/.cache/end-music'))

def hz(m): return 440.0 * 2 ** ((m - 69) / 12)

NOTE = {'c': 0, 'd': 2, 'e': 4, 'f': 5, 'g': 7, 'a': 9, 'b': 11}
def n(name):
    """'d4' 'f#3' 'bb2' -> midi number (c4 = 60)."""
    if not isinstance(name, str): return name
    m = re.fullmatch(r'([a-g])(#|b)?(-?\d)', name)
    return 12 * (int(m[3]) + 1) + NOTE[m[1]] + {'#': 1, 'b': -1, None: 0}[m[2]]

def filt(x, kind, f, order=2, zero=False):
    s = butter(order, np.array(f) / (SR / 2), kind, output='sos')
    return (sosfiltfilt if zero else sosfilt)(s, x, axis=0)

def stereo(x): return np.repeat(x[:, None], 2, 1) if x.ndim == 1 else x[:, :2]

def f0(x, guess):
    """Measured pitch near a guessed one, in cents off it, and how sure (0-1)."""
    x = x.mean(1) if x.ndim > 1 else x
    a = np.argmax(np.convolve(np.abs(x[::50]), np.ones(200), 'same')) * 50
    w = x[a:a + SR]
    if len(w) < SR // 3: return 0, 0
    w = w * np.hanning(len(w)); N = 1 << 18
    S = np.abs(np.fft.rfft(w, N)); fr = SR / N; best = []
    for k in range(1, 7):  # the partials vote, each weighted by its strength
        c = guess * k
        if c > 9000: break
        lo, hi = int(c * 2 ** (-70 / 1200) / fr), int(c * 2 ** (70 / 1200) / fr) + 1
        i = lo + int(np.argmax(S[lo:hi])); best.append((1200 * np.log2(i * fr / c), S[i] / np.sqrt(k), lo < i < hi - 1))
    good = [(c, w) for c, w, ok in best if ok]
    if not good: return 0, 0
    c = np.array([g[0] for g in good]); w = np.array([g[1] for g in good]); m = np.average(c, weights=w)
    return float(m), float(w[np.abs(c - m) < 15].sum() / (S.max() * 1.5))

class Inst:
    """A sampled instrument: zones of recorded notes, each evened in loudness and corrected in pitch."""
    def __init__(self, src, tune=True, trim=True, roots=None):
        self.z = []; self.tune = tune; self.trim = trim; self.cache = {}
        if src.endswith('.xrni'):
            zf = zipfile.ZipFile(f'{LIB}/VSCO/{src}'); names = sorted(q for q in zf.namelist() if q.startswith('SampleData/'))
            for q, s in zip(names, ET.fromstring(zf.read('Instrument.xml')).iter('Sample')):
                m = s.find('Mapping')
                if m is None: continue
                g = lambda k: int(m.findtext(k))
                self.z.append((g('BaseNote') - float(s.findtext('Transpose')) - float(s.findtext('Finetune')) / 128, g('NoteStart'), g('NoteEnd'), g('VelocityStart'), g('VelocityEnd'),
                               functools.partial(lambda zf, q: io.BytesIO(zf.read(q)), zf, q)))
        else:
            path = f'{LIB}/{src}'; txt = open(path).read(); base = os.path.dirname(path); glob = {}; group = {}
            txt = re.sub(r'//.*', '', txt)
            for tag, body in re.findall(r'<(\w+)>([^<]*)', txt):
                o = {k: v.strip() for k, v in re.findall(r'(\w+)=(.*?)(?=\s+\w+=|\s*$)', body, re.S)}
                if tag == 'global': glob = o
                elif tag == 'group': group = o
                elif tag == 'region':
                    o = {**glob, **group, **o}
                    if 'sample' not in o or o.get('trigger') == 'release': continue
                    k = o.get('key'); num = lambda v: int(v) if re.fullmatch(r'-?\d+', v) else n(v.lower())
                    lo, hi, b = num(o.get('lokey', k or '0')), num(o.get('hikey', k or '127')), num(o.get('pitch_keycenter', k or '60'))
                    self.z.append((b - float(o.get('tune', 0)) / 100, lo, hi, int(o.get('lovel', 0)), int(o.get('hivel', 127)),
                                   functools.partial(lambda p: p, f"{base}/{o.get('default_path', '')}{o['sample']}".replace('\\', '/'))))
        assert self.z, src
        if roots: self.tune = False; self.z = [(roots[z[1]], *z[1:]) for z in self.z]  # measured pitches, by each zone's lowest key
        self.rr = 0
    def load(self, i):
        if i in self.cache: return self.cache[i]
        b, *_, get = self.z[i]
        x, sr = sf.read(get(), dtype='float32', always_2d=True); x = stereo(x if x.shape[1] > 1 else x[:, 0]).astype(np.float64)
        if sr != SR: x = resample(x, sr / SR)
        x = filt(x, 'highpass', 25)
        e = np.sqrt(np.maximum(0, uniform_filter1d((x ** 2).mean(1), 441))); on = np.argmax(e > e.max() * 0.03)
        if self.trim: x = x[max(0, on - 300):]
        end = len(e) - np.argmax(e[::-1] > e.max() * 0.002); x = x[:max(end - on + 300, 2000)]
        w = min(len(x), SR // 2); r = np.sqrt(uniform_filter1d((x ** 2).mean(1), w, mode='constant').max())
        x = x * (0.1 / r)
        if self.tune:
            c, sure = f0(x, hz(b))
            if abs(c) < 60 and sure > 0.12: b += c / 100
        self.cache[i] = (b, x); return self.cache[i]
    def pick(self, m, v):
        c = [i for i, z in enumerate(self.z) if z[1] <= m <= z[2]] or [min(range(len(self.z)), key=lambda i: abs(self.z[i][0] - m))]
        near = [i for i in c if self.z[i][3] <= v <= self.z[i][4]] or [min(c, key=lambda i: abs((self.z[i][3] + self.z[i][4]) / 2 - v))]
        self.rr += 1; return near[self.rr % len(near)]
    def note(self, m, dur=None, vel=60, a=0.0, r=0.5, slow=1.0, cents=0.0):
        """One note. dur None = let it ring. slow 2 = the recording an octave up, played at half speed (dark, long)."""
        i = self.pick(m + 12 * np.log2(slow), vel); b, x = self.load(i)
        x = resample(x, 2 ** ((m + cents / 100 - b) / 12))
        if dur is not None:
            L = int((dur + r) * SR); x = sustain(x, L)[:L]
        L = len(x); e = np.ones(L); A = int(a * SR)
        if A > 1: k = min(A, L); e[:k] = np.sin(np.linspace(0, np.pi / 2, k)) ** 2
        else: e[:60] = np.linspace(0, 1, 60)
        R = min(int(r * SR), L); e[-R:] *= np.cos(np.linspace(0, np.pi / 2, R)) ** 2
        return x * e[:, None]

def resample(x, ratio):
    if abs(ratio - 1) < 1e-5: return x
    if ratio > 1.02: x = filt(x, 'lowpass', min(0.48 * SR / ratio, 0.49 * SR), 4)
    at = np.arange(int((len(x) - 1) / ratio)) * ratio
    return np.stack([map_coordinates(x[:, c], [at], order=3, mode='nearest', prefilter=True) for c in range(x.shape[1])], 1)

def sustain(x, L):
    """Hold a recorded note longer than it was played: its middle comes round again, back and forth, in long crossfades."""
    if len(x) >= L: return x
    lo, hi = int(len(x) * 0.25), int(len(x) * 0.8); mid = x[lo:hi]; X = min(int(0.6 * SR), len(mid) // 3)
    out = x[:hi].copy(); up = np.sin(np.linspace(0, np.pi / 2, X))[:, None]; dn = up[::-1]; back = True
    while len(out) < L:
        m = mid[::-1] if back else mid; back = not back
        out[-X:] = out[-X:] * dn + m[:X] * up; out = np.concatenate([out, m[X:]])
    return out

def stretch(x, k, win=0.35, seed=1):
    """Extreme slow-down that turns any phrase into a drifting cloud of its own notes (random-phase overlap-add)."""
    x = stereo(x); W = int(win * SR) // 2 * 2; H = W // 2; w = np.hanning(W + 1)[:W] ** 0.5; rng = np.random.default_rng(seed)
    x = np.concatenate([np.zeros((H, 2)), x, np.zeros((W, 2))]); steps = int((len(x) - W) * k / H); out = np.zeros((steps * H + W, 2))
    for s in range(steps):
        p = int(s * H / k); S = np.abs(np.fft.rfft(x[p:p + W] * w[:, None], axis=0))
        ph = rng.uniform(0, 2 * np.pi, (len(S), 1)) + rng.uniform(-0.6, 0.6, (len(S), 2))
        out[s * H:s * H + W] += np.fft.irfft(S * np.exp(1j * ph), W, axis=0) * w[:, None]
    return out

def octave(x, semis=12): return resample(x, 2 ** (semis / 12))

@functools.lru_cache(None)
def hall(rt=6.0, dark=3500, pre=0.03, seed=7):
    """A made impulse response: a sparse first second of echoes thickening into a tail whose highs die first."""
    dark = max(dark, 1100); rng = np.random.default_rng(seed); L = int(rt * 1.1 * SR); t = np.arange(L) / SR; out = np.zeros((L, 2))
    for lo, hi, mul in ((30, 250, 1.0), (250, 1000, 1.05), (1000, dark, 0.8), (dark, 9000, 0.42)):
        b = filt(rng.standard_normal((L, 2)), 'bandpass', (lo, min(hi, 15000)), 2)
        out += b * np.exp(-6.9 * t / (rt * mul))[:, None] * (1.0 if hi <= dark else 0.35) * np.sqrt(1000 / (hi - lo)) ** 0.5
    out *= np.minimum(1, t / 0.09)[:, None] ** 1.3
    for _ in range(26):  # first reflections
        i = int(rng.uniform(0.012, 0.13) * SR); out[i:i + 40, rng.integers(2)] += rng.choice((-1, 1)) * np.hanning(40) * 0.35 * np.exp(-i / SR * 9)
    out = np.concatenate([np.zeros((int(pre * SR), 2)), out]); return out / np.sqrt((out ** 2).sum(0).mean())

def wet(x, rt=6.0, dark=3500, pre=0.03): 
    h = hall(rt, dark, pre); return np.stack([fftconvolve(x[:, c], h[:, c]) for c in (0, 1)], 1)

def pan(x, p):
    """p -1 left .. 1 right; keeps some of the recording's own width."""
    x = stereo(x); th = (p + 1) * np.pi / 4; return x * np.array([np.cos(th), np.sin(th)]) * 1.4142

def swell(L, *pts):
    """Gain curve from (share of length, gain) points, eased."""
    u = np.linspace(0, 1, L); return np.interp(u, [p[0] for p in pts], [p[1] for p in pts])[:, None]

def wow(x, cents=9, seconds=5.3, seed=3):
    """An old tape: the pitch wanders slowly."""
    t = np.arange(len(x)) / SR; rng = np.random.default_rng(seed); a, b = rng.uniform(0, 6, 2); d = cents / 1200 * np.log(2) / 2
    at = np.arange(len(x)) + SR * d * (seconds / 6.283 * np.sin(6.283 * t / seconds + a) + seconds * 2.7 / 6.283 * np.sin(6.283 * t / seconds / 2.7 + b))
    return np.stack([np.interp(at, np.arange(len(x)), x[:, c]) for c in (0, 1)], 1)

def wind(seconds, lo=180, hi=700, seed=1):
    """Air moving over a great deal of nothing."""
    rng = np.random.default_rng(seed); L = int(seconds * SR); x = filt(rng.standard_normal((L, 2)), 'bandpass', (lo, hi), 1); k = int(seconds / 3) + 3
    g = np.stack([np.interp(np.arange(L), np.linspace(0, L, k), rng.uniform(.15, 1, k) ** 1.6) for _ in (0, 1)], 1); return x * g * 0.03

class Song:
    scale = None  # the seven notes allowed (pitch classes); set for each piece, so a wrong note fails the render
    def __init__(self, seconds, seed=1):
        self.L = int(seconds * SR); self.rng = np.random.default_rng(seed); self.bus = {}
    def b(self, name): return self.bus.setdefault(name, np.zeros((self.L + 12 * SR, 2)))
    def add(self, bus, x, at, gain=1.0, p=0.0):
        b = self.b(bus); i = int(max(at, 0) * SR); x = pan(x, p); e = min(len(x), len(b) - i)
        if e > 0: b[i:i + e] += x[:e] * gain
    def play(self, bus, inst, m, at, dur=None, vel=60, gain=1.0, p=0.0, loose=0.03, shape=None, **k):
        assert k.pop('free', False) or Song.scale is None or n(m) % 12 in Song.scale, f'{m} is outside the piece'
        k.setdefault('cents', self.rng.uniform(-3, 3)); x = inst.note(n(m), dur, vel, **k)
        if shape: x = x * swell(len(x), *shape)
        self.add(bus, x, at + self.rng.uniform(-loose, loose), gain * self.rng.uniform(0.92, 1.06), p)
    def mix(self, spec, lufs=-23.0, fade_in=1.5, fade_out=6.0, low=32):
        """spec: bus -> dict(dry, wet, rt, dark, lp, hp, shimmer). Loudness by BS.1770, true peaks kept under -2 dB."""
        out = np.zeros((self.L + 30 * SR, 2))
        for k, x in self.bus.items():
            s = {'dry': 0.5, 'wet': 0.5, 'rt': 6.0, 'dark': 3500, **spec.get(k, {})}
            if 'lp' in s: x = filt(x, 'lowpass', s['lp'])
            if 'hp' in s: x = filt(x, 'highpass', s['hp'])
            if 'wow' in s: x = wow(x, s['wow'])
            out[:len(x)] += x * s['dry']
            send = x
            if s.get('shimmer'): 
                up = stretch(resample(x, 2.0), 2.0, 0.18); up = filt(up[:len(x)], 'lowpass', 6000); send = x.copy(); send[:len(up)] += up * s['shimmer']
            w = wet(send, s['rt'], s['dark']); e = min(len(w), len(out)); out[:e] += w[:e] * s['wet']
        out = filt(out[:self.L], 'highpass', low)
        a, z = int(fade_in * SR), int(fade_out * SR)
        out[:a] *= np.linspace(0, 1, a)[:, None] ** 1.5; out[-z:] *= np.cos(np.linspace(0, np.pi / 2, z))[:, None] ** 1.5
        import pyloudnorm; g = lufs - pyloudnorm.Meter(SR).integrated_loudness(out); out *= 10 ** (g / 20)
        return limit(out, 10 ** (-2.5 / 20))

def limit(x, ceil):
    pk = np.abs(x).max(1); 
    if pk.max() <= ceil: return x
    from scipy.ndimage import maximum_filter1d
    g = np.minimum(1, ceil / np.maximum(uniform_filter1d(maximum_filter1d(pk, 4411), 2205), 1e-9)); g = np.minimum(g, 1)
    return np.clip(x * g[:, None], -ceil, ceil)

def write(path, x, q=3):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    subprocess.run(['ffmpeg', '-y', '-loglevel', 'error', '-f', 'f32le', '-ar', str(SR), '-ac', '2', '-i', '-', '-map_metadata', '-1', '-fflags', '+bitexact', '-flags:a', '+bitexact',
                    '-c:a', 'libvorbis', '-q:a', str(q), path], input=x.astype(np.float32).tobytes(), check=True)
