#!/usr/bin/env python3
"""Mix one film scene: python3 mix.py mixes/s01.json out.wav

The mix file holds: dur; clips [{id, at}] whose rendered cue logs (<OUT>/<id>.json) are placed at `at`;
vo [[file, at, gain_db]]; beds [[file, from, to, gain_db, fade_in, fade_out]]; sfx {name: [file, gain_db, start, length]}; music likewise."""
import json, os, random, subprocess, sys
import numpy as np
SR = 44100; HERE = os.path.dirname(os.path.abspath(__file__)); OUT = os.environ.get('OUT', '/tmp/film'); MUSIC = os.environ.get('MUSIC', '/mnt/project-files/end-music-2026-12-22/film/')
cache = {}
def load(f, rate=1.0):
    k = (f, round(rate, 3))
    if k not in cache:
        p = f if f.startswith('/') else next((q for q in (f'{HERE}/audio/{f}', f'{HERE}/../book/sounds/{f}', MUSIC + f, f'{HERE}/../src/main/resources/assets/endoverhaul/sounds/entity/' + f[:-4].replace('-', '/', 1) + '1.ogg') if os.path.exists(q)), None)
        if not p: print('missing sound', f); cache[k] = np.zeros((1, 2), 'f4'); return cache[k]
        af = ['-af', f'asetrate={int(SR*rate)},aresample={SR}'] if abs(rate-1) > .004 else []
        raw = subprocess.run(['ffmpeg', '-v', 'error', '-i', p, '-ar', str(SR), '-ac', '2', *af, '-f', 'f32le', '-'], capture_output=True, check=True).stdout
        cache[k] = np.frombuffer(raw, 'f4').reshape(-1, 2).copy()
    return cache[k]
db = lambda g: 10 ** (g / 20)
def level(a, target, most=20):
    """a piece of music brought to one loudness: quiet stretches come up, by `most` dB at the outside, so it is never lost under a scene"""
    k = SR//4; e = np.sqrt(np.maximum((a[:len(a)//k*k]**2).mean(1).reshape(-1, k).mean(1), 1e-12)); w = np.hanning(17); e = np.sqrt(np.convolve(np.pad(e**2, 8, 'edge'), w/w.sum(), 'valid')); g = np.clip(target - 20*np.log10(e), -12, most)
    return a * (10**(np.interp(np.arange(len(a)), np.arange(len(g))*k + k/2, g)/20))[:, None].astype('f4')
def main(cfg, out):
    M = json.load(open(cfg)); N = int(M['dur'] * SR); fx, mus, vo = (np.zeros((N, 2), 'f4') for _ in range(3)); rnd = random.Random(7)
    def add(bus, a, at, g=1.0, pan=0.0):
        i = int(at * SR)
        if i < 0: a = a[-i:]; i = 0
        n = min(len(a), N - i)
        if n > 0: bus[i:i+n] += a[:n] * g * np.array([min(1, 1-pan), min(1, 1+pan)], 'f4')
    def cut(a, s, l, fi=.01, fo=.05):
        b = a[int(s*SR):int((s+l)*SR)].copy(); k = max(1, min(len(b), int(fi*SR))); b[:k] *= np.linspace(0, 1, k)[:, None]; k = max(1, min(len(b), int(fo*SR))); b[-k:] *= np.linspace(1, 0, k)[:, None]; return b
    def bed(bus, f, t0, t1, g, fi, fo, skip=0, even=None):
        a = load(f)[int(skip*SR):]; a = level(a[:int((t1-t0+1)*SR)], even) if even is not None else a; L = int((t1-t0)*SR); x = int(1.5*SR)
        while len(a) < L:   # loop with a crossfade
            r = np.linspace(0, 1, x)[:, None]; a = np.concatenate([a[:-x], a[-x:]*np.sqrt(1-r) + a[:x]*np.sqrt(r), a[x:]])
        add(bus, cut(a, 0, t1-t0, fi, fo), t0, db(g))
    for f, t0, t1, g, fi, fo, *s in M.get('beds', []): bed(fx, f, t0, t1, g, fi, fo, *s)
    for f, t0, t1, g, fi, fo, *s in M.get('music', []): bed(mus, f, t0, t1, M.get('music_gain', 0), fi, fo, *(s or [0]), even=M.get('music_db', -22))
    S = dict(json.load(open(f'{HERE}/sfx.json')), **M.get('sfx', {}))
    for c in M['clips']:
        for t, name, vol, rate in json.load(open(f"{OUT}/{c['id']}.json")):
            at = t + c['at'] - c.get('from', 0)
            if at < 0 or at > c['at'] + c['len']: continue
            if name in S:
                d = S[name]
                if d is None: continue
                if isinstance(d[0], list): d = rnd.choice(d)
                f, g, s, l = (d + [0, 0, 60])[:4] if len(d) < 4 else d; a = load(f, rate or 1); a = cut(a, s, min(l, len(a)/SR - s), .004, .06 if l < 3 else .5)
            elif name.startswith('fx/'): print('no sound for', name); continue
            else: a = load(name.replace('/', '-') + '.mp3', rate or 1); g = M.get('mob_db', -4)
            add(fx, a, at, db(g) * (vol if vol is not None else 1), rnd.uniform(-.18, .18))
    for f, at, *g in [] if os.environ.get('NOVOICE') else M.get('vo', []):
        a = load(f'vo/{f}.mp3'); rms = np.sqrt((a**2).mean()); add(vo, a / max(rms, 1e-4) * db(M.get('vo_db', -25)), at, db(g[0] if g else 0))
    # a hall for the voice's tail and the effects, and room for the voice: the music and beds dip under it
    env = np.abs(vo).max(1); k = SR // 100; e = env[:len(env)//k*k].reshape(-1, k).max(1); d = np.zeros(len(e)); v = 0.
    for i, q in enumerate(e): tgt = 1. if e[max(0, i-3):i+25].max() > .02 else 0.; v += (tgt - v) * (.09 if tgt > v else .022); d[i] = v
    duck = np.interp(np.arange(N), np.arange(len(d))*k, d)[:, None].astype('f4')
    ir = np.random.default_rng(3).standard_normal((int(SR*2.6), 2)).astype('f4') * np.exp(-np.arange(int(SR*2.6))/SR*2.6)[:, None]; ir[:400] = 0
    def low(a, c): F = np.fft.rfft(a, axis=0); f = np.fft.rfftfreq(len(a), 1/SR); return np.fft.irfft(F / np.sqrt(1 + (f/c)**4)[:, None], len(a), axis=0).astype('f4')
    ir = low(ir, 3800); ir /= np.sqrt((ir**2).sum(0)); n = N + len(ir); conv = lambda a: np.fft.irfft(np.fft.rfft(a, n, axis=0) * np.fft.rfft(ir, n, axis=0), n, axis=0)[:N].astype('f4')
    # blows that land together are held to one ceiling, eased in and out, instead of being cut flat
    k = SR//200; e = np.abs(fx).max(1); e = np.array([e[max(0, i-4)*k:(i+5)*k].max() for i in range(N//k+1)]) if N else e; g = np.minimum(1, .6/np.maximum(e, 1e-6)); w = np.hanning(9); g = np.convolve(np.pad(g, 4, 'edge'), w/w.sum(), 'valid'); fx = fx * np.interp(np.arange(N), np.arange(len(g))*k, g)[:, None].astype('f4')
    mix = vo + conv(vo) * db(M.get('vo_verb', -17)) + fx * (1 - .2*duck) + conv(fx) * db(M.get('verb', -16)) + mus * (1 - .28*duck)
    if os.environ.get('LEVELS'):  # the layers as they stand in the mix, second by second
        lv = lambda x, i: 20*np.log10(np.sqrt((x[i*SR:(i+1)*SR]**2).mean())+1e-9)
        for i in range(N//SR): print(f'{i:3d}s  voice {lv(vo, i):6.1f}  effects {lv(fx*(1-.2*duck), i):6.1f}  music {lv(mus*(1-.28*duck), i):6.1f}')
    fi, fo = M.get('fade', [.05, .6]); k = int(fi*SR); mix[:k] *= np.linspace(0, 1, k)[:, None]; k = int(fo*SR); mix[-k:] *= np.linspace(1, 0, k)[:, None]
    p = np.abs(mix).max(); mix = np.tanh(mix * 1.05) / np.tanh(1.05) if p > .8 else mix
    print(f'peak {p:.2f}  vo {20*np.log10(np.sqrt((vo**2).mean())+1e-9):.1f}  fx {20*np.log10(np.sqrt((fx**2).mean())+1e-9):.1f}  music {20*np.log10(np.sqrt((mus**2).mean())+1e-9):.1f} dB')
    subprocess.run(['ffmpeg', '-v', 'error', '-y', '-f', 'f32le', '-ar', str(SR), '-ac', '2', '-i', '-', '-af', 'loudnorm=I=-17:TP=-1.2:LRA=14,aresample=44100', out], input=mix.astype('f4').tobytes(), check=True)
main(*sys.argv[1:3])
