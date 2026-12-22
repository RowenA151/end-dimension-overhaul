#!/usr/bin/env python3
"""Mix a scene in which people talk to each other: python3 talk.py mixes/n01a.json out.wav (finish.py picks this one when a clip has a "room"; mix.py is for the First and the narrator)

The mix file holds: dur; clips [{id, at}] whose rendered cue logs (<OUT>/<id>.json) are placed at `at`;
vo [[file, at, gain_db]]; beds [[file, from, to, gain_db, fade_in, fade_out]]; sfx {name: [file, gain_db, start, length]}; music likewise.
A clip's "room" says where it plays: "out" (no reverb at all), "room" (a small furnished one), "stone" (a cellar). Without one it gets the big hall,
which is for the narrator: people talking to each other sound like a swimming bath in it."""
# length of the tail in seconds, how loud it is under the voices and under the effects (dB), how dark
ROOMS = {'out': None, 'room': (.28, -25, -22, 4200), 'stone': (.7, -24, -18, 3000)}
import json, os, random, subprocess, sys
import numpy as np
SR = 44100; HERE = os.path.dirname(os.path.abspath(__file__)); OUT = os.environ.get('OUT', '/tmp/film'); MUSIC = os.environ.get('MUSIC', '/mnt/project-files/end-music-2026-12-22/film/')
MOB = f'{HERE}/../src/main/resources/assets/endoverhaul/sounds/entity/'  # the creatures' own sounds: threshold_keeper-slam.mp3 is threshold_keeper/slam1.ogg
cache = {}
def load(f, rate=1.0):
    k = (f, round(rate, 3))
    if k not in cache:
        p = f if f.startswith('/') else next((q for q in (f'{HERE}/audio/{f}', f'{HERE}/../book/sounds/{f}', MOB + f[:-4].replace('-', '/', 1) + '1.ogg', MOB + f[:-4].replace('-', '/', 1) + '.ogg', MUSIC + f) if os.path.exists(q)), None)
        if not p: print('missing sound', f); cache[k] = np.zeros((1, 2), 'f4'); return cache[k]
        af = ['-af', f'asetrate={int(SR*rate)},aresample={SR}'] if abs(rate-1) > .004 else []
        if f.startswith('friends/') and '/home_' not in f: af = ['-af', 'agate=threshold=.022:ratio=3:range=.04:attack=2:release=70:knee=4,equalizer=f=190:t=q:w=.8:g=1.5']   # close up: what the recording room adds after a word goes
        raw = subprocess.run(['ffmpeg', '-v', 'error', '-i', p, '-ar', str(SR), '-ac', '2', *af, '-f', 'f32le', '-'], capture_output=True, check=True).stdout
        cache[k] = np.frombuffer(raw, 'f4').reshape(-1, 2).copy()
    return cache[k]
db = lambda g: 10 ** (g / 20)
def level(a):   # the gain that brings a mix to -17 LUFS
    e = subprocess.run(['ffmpeg', '-hide_banner', '-f', 'f32le', '-ar', str(SR), '-ac', '2', '-i', '-', '-af', 'ebur128', '-f', 'null', '-'], input=a.astype('f4').tobytes(), capture_output=True).stderr.decode(); return -17 - float(e.rsplit('I:', 1)[1].split()[0])
def main(cfg, out):
    M = json.load(open(cfg)); N = int(M['dur'] * SR); fx, mus, vo = (np.zeros((N, 2), 'f4') for _ in range(3)); near = {r: (np.zeros((N, 2), 'f4'), np.zeros((N, 2), 'f4')) for r in {c['room'] for c in M['clips'] if c.get('room')}}; rnd = random.Random(7); said = []
    def add(bus, a, at, g=1.0, pan=0.0):
        i = int(at * SR)
        if i < 0: a = a[-i:]; i = 0
        n = min(len(a), N - i)
        if n > 0: bus[i:i+n] += a[:n] * g * np.array([min(1, 1-pan), min(1, 1+pan)], 'f4')
    def cut(a, s, l, fi=.01, fo=.05):
        b = a[int(s*SR):int((s+l)*SR)].copy(); k = max(1, min(len(b), int(fi*SR))); b[:k] *= np.linspace(0, 1, k)[:, None]; k = max(1, min(len(b), int(fo*SR))); b[-k:] *= np.linspace(1, 0, k)[:, None]; return b
    def bed(bus, f, t0, t1, g, fi, fo, skip=0):
        a = load(f)[int(skip*SR):]; L = int((t1-t0)*SR); x = int(1.5*SR)
        while len(a) < L:   # loop with a crossfade
            r = np.linspace(0, 1, x)[:, None]; a = np.concatenate([a[:-x], a[-x:]*np.sqrt(1-r) + a[:x]*np.sqrt(r), a[x:]])
        add(bus, cut(a, 0, t1-t0, fi, fo), t0, db(g))
    for f, t0, t1, g, fi, fo, *s in M.get('beds', []): bed(fx, f, t0, t1, g, fi, fo, *s)
    for f, t0, t1, g, fi, fo, *s in M.get('music', []): bed(mus, f, t0, t1, g, fi, fo, *s)
    S = dict(json.load(open(f'{HERE}/sfx.json')), **M.get('sfx', {}))
    for c in M['clips']:
        bv, bf = near.get(c.get('room'), (vo, fx))
        for t, name, vol, rate in json.load(open(f"{OUT}/{c['id']}.json")):
            at = t + c['at'] - c.get('from', 0)
            if at < 0 or at > c['at'] + c['len']: continue
            if name.startswith('vo/'):   # a line spoken in the scene (friends.js)
                a = load(f'friends/{name[3:]}.mp3'); rms = np.sqrt((a**2).mean()); said.append((name[3:], bv, a / max(rms, 1e-4) * db(-21) * vol, at, max(-.35, min(.35, (rate or 1) - 1)))); continue
            if name in S:
                d = S[name]
                if d is None: continue
                if isinstance(d[0], list): d = rnd.choice(d)
                f, g, s, l = (d + [0, 0, 60])[:4] if len(d) < 4 else d; a = load(f, rate or 1); a = cut(a, s, min(l, len(a)/SR - s), .004, .06 if l < 3 else .5)
            elif name.startswith('fx/'): print('no sound for', name); continue
            else: a = load(name.replace('/', '-') + '.mp3', rate or 1); g = M.get('mob_db', -4)
            add(bf, a, at, db(g) * (vol if vol is not None else 1), rnd.uniform(-.18, .18))
    for f, at, *g in M.get('vo', []):
        a = load(f'vo/{f}.mp3'); rms = np.sqrt((a**2).mean()); said.append((f, vo, a / max(rms, 1e-4) * db(-21 + (g[0] if g else 0)), at, 0))
    # every line is kept `vo_over` dB above the rest, where small speakers can play it (140 to 1500 Hz): the voice comes up by 4 dB at the most, and the rest gives way for what is left
    def heard(a): F = np.fft.rfft(a.mean(1)); q = np.fft.rfftfreq(len(a), 1/SR); F[(q < 140) | (q > 1500)] = 0; return 10*np.log10((np.fft.irfft(F, len(a))**2).mean() + 1e-12)
    rest = fx + mus + sum(b[1] for b in near.values()); hold = np.zeros(N//SR*100 + 200)
    for f, bus, a, at, pan in said:
        o = rest[int(at*SR):int(at*SR)+len(a)]
        if not len(o): continue
        need = M.get('vo_over', 6) - heard(a) + heard(o); up = min(4, max(0, need)); add(bus, a, at, db(up), pan); h = min(12, need - up); q = slice(max(0, int((at-.15)*100)), int((at+len(a)/SR+.1)*100))
        if h > 0: hold[q] = np.maximum(hold[q], h)
        if need > 0: print(f'{f} at {at:.1f}: voice +{up:.1f} dB, the rest -{max(0, h):.1f} dB')
    # a hall for the voice's tail and the effects, and room for the voice: the music and beds dip under it
    env = np.abs(vo + sum(b[0] for b in near.values())).max(1); k = SR // 100; e = env[:len(env)//k*k].reshape(-1, k).max(1); d = np.zeros(len(e)); v = 0.
    for i, q in enumerate(e): tgt = 1. if e[max(0, i-3):i+25].max() > .02 else 0.; v += (tgt - v) * (.09 if tgt > v else .022); d[i] = v
    duck = np.interp(np.arange(N), np.arange(len(d))*k, d)[:, None].astype('f4')
    w = np.hanning(31); give = db(-np.interp(np.arange(N), np.arange(len(hold))*SR/100, np.convolve(np.pad(hold, 15, 'edge'), w/w.sum(), 'valid')))[:, None].astype('f4'); fx *= give; mus *= give
    for _, b in near.values(): b *= give
    def low(a, c): F = np.fft.rfft(a, axis=0); f = np.fft.rfftfreq(len(a), 1/SR); return np.fft.irfft(F / np.sqrt(1 + (f/c)**4)[:, None], len(a), axis=0).astype('f4')
    def conv(a, tail=2.6, dark=3800):   # tail: seconds until it has all but gone
        L = int(SR*tail); ir = np.random.default_rng(3).standard_normal((L, 2)).astype('f4') * np.exp(-np.arange(L)/L*6.8)[:, None]; ir[:400] = 0; ir = low(ir, dark); ir /= np.sqrt((ir**2).sum(0)); n = N + L
        return np.fft.irfft(np.fft.rfft(a, n, axis=0) * np.fft.rfft(ir, n, axis=0), n, axis=0)[:N].astype('f4')
    mix = vo + conv(vo) * db(M.get('vo_verb', -17)) + fx * (1 - .35*duck) + conv(fx) * db(M.get('verb', -16)) + mus * (1 - .45*duck)
    for r, (v, f) in near.items():
        q = ROOMS[r]; mix += v + f * (1 - .35*duck)
        if q: mix += conv(v, q[0], q[3]) * db(q[1]) + conv(f, q[0], q[3]) * db(q[2])
        vo += v; fx += f
    fi, fo = M.get('fade', [.05, .6]); k = int(fi*SR); mix[:k] *= np.linspace(0, 1, k)[:, None]; k = int(fo*SR); mix[-k:] *= np.linspace(1, 0, k)[:, None]
    p = np.abs(mix).max(); mix = np.tanh(mix * 1.05) / np.tanh(1.05) if p > .8 else mix
    print(f'peak {p:.2f}  vo {20*np.log10(np.sqrt((vo**2).mean())+1e-9):.1f}  fx {20*np.log10(np.sqrt((fx**2).mean())+1e-9):.1f}  music {20*np.log10(np.sqrt((mus**2).mean())+1e-9):.1f} dB')
    subprocess.run(['ffmpeg', '-v', 'error', '-y', '-f', 'f32le', '-ar', str(SR), '-ac', '2', '-i', '-', '-af', 'loudnorm=I=-17:TP=-1.2:LRA=14,aresample=44100' if not near else f'volume={level(mix):.2f}dB,alimiter=limit=.87:attack=3:release=60:level=0', out], input=mix.astype('f4').tobytes(), check=True)
main(*sys.argv[1:3])
