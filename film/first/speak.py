#!/usr/bin/env python3
"""The First's speech, for every video: eerie notes from two throats at once, with the meaning left to the caption.

  python3 film/first/speak.py out.wav "We count what comes through the door." [--who wellkeeper] [--dur 3.2] [--seed 1]
  python3 film/first/speak.py --script film/first/script.json --out film/audio/vo      a whole script: one mp3 a cue, and lines.json with the caption times

The same word always has the same notes (LEXICON, and a word that is not in it gets notes from its own letters), so an ear can
learn them. The high throat says the words. The low throat holds what the sentence is about. See README.md for the caption rules.
"""
import argparse, hashlib, json, os, re, subprocess
import numpy as np
SR = 44100; HERE = os.path.dirname(os.path.abspath(__file__))

# speakers: hz = the high throat's resting note, low = how far under it the second throat sits (semitones), body = the size of the throat
# (smaller number, larger throat), breath, glass (the ring on a word's first note), pace (words slower than 1 are drawn out), shake (cents)
SPEAKERS = {
    'wellkeeper': dict(hz=262, low=-19, body=.78, breath=.34, glass=.14, pace=1.0, shake=26, bass=.42),
    'mourner':    dict(hz=330, low=-17, body=.9,  breath=.5,  glass=.18,  pace=.84, shake=38, bass=.3),
    'gatherer':   dict(hz=370, low=-19, body=.95, breath=.28, glass=.2,  pace=1.15, shake=20, bass=.32),
    'keeper':     dict(hz=175, low=-12, body=.62, breath=.4,  glass=.08, pace=.8,  shake=14, bass=.75),
    'young':      dict(hz=440, low=-24, body=1.1, breath=.3,  glass=.3,  pace=1.25, shake=30, bass=.22),
}
# notes in semitones over the speaker's resting note. .5 is a quarter tone: the First's third and seventh sit between ours.
# "we" and "first" open with the call that runs through the End's music (1 5 4 2 1)
LEXICON = {
    'we': [0, 7], 'our': [0, 7], 'first': [0, 7, 5, 2, 0], 'you': [7, 10.5], 'your': [7, 10.5], 'it': [3.5], 'one': [5], 'none': [5, 0], 'no': [3.5, 0], 'not': [3.5, 0], 'nobody': [3.5, 0, 0],
    'well': [7, 5, 2, 0], 'water': [5, 3.5, 5, 2], 'stone': [0, 0], 'ground': [0, 0, 2], 'dragon': [12, 10.5, 0], 'breath': [2, 3.5, 2], 'breathe': [2, 3.5, 2], 'count': [5, 5, 5], 'door': [0, 12],
    'end': [10.5, 0], 'name': [7, 7, 3.5], 'look': [10.5, 12], 'eye': [12, 12], 'down': [7, 3.5, 0], 'below': [5, 2, -2], 'up': [0, 5, 10.5], 'above': [2, 7, 12], 'sky': [7, 12, 14], 'cloud': [12, 10.5, 12],
    'chain': [0, 1, 0, 1], 'sound': [3.5, 7, 3.5], 'note': [7], 'throat': [0, 12, 0], 'hand': [2, 5], 'egg': [2, 2, 7], 'tree': [0, 5, 7], 'moss': [2, 2, 3.5], 'moth': [12, 14, 12], 'crystal': [14, 12, 14],
    'still': [5, 5], 'stop': [7, 0], 'sleep': [3.5, 2, 0], 'close': [5, 3.5], 'keeper': [0, 0, -5], 'here': [2, 0], 'there': [2, 7], 'away': [5, 10.5], 'far': [5, 12], 'home': [5, 2, 0], 'back': [7, 2],
    'rise': [-5, 0, 5], 'pour': [10.5, 7, 3.5, 0], 'fall': [12, 7, 2, -5], 'leave': [5, 7, 10.5], 'bare': [3.5, 3.5], 'island': [0, 0, 5], 'enderman': [10.5, 3.5, 10.5], 'drifter': [3.5, 5, 7, 5], 'rope': [7, 5, 3.5, 2, 0, -2],
}
for i, w in enumerate('two three four five six seven eight nine ten'.split()): LEXICON[w] = [5]*(i % 5 + 2)
LEXICON['hundred'] = [5, 12]; LEXICON['thousand'] = [5, 12, 5]
SMALL = set('a an the and or of to in on at is are be does do that this what as so then with for from by than but its them they all'.split())
SCALE = [-2, 0, 2, 3.5, 5, 7, 10.5, 12]
VOWELS = [(300, 870), (640, 1190), (280, 2150), (500, 980), (420, 1650), (560, 1500)]
h = lambda s, n: int(hashlib.md5(s.encode()).hexdigest()[:8], 16) % n

def stem(w):
    for a in (w, re.sub(r'(es|s)$', '', w), re.sub(r's$', '', w), re.sub(r'ing$', '', w), re.sub(r'ing$', 'e', w), re.sub(r'(ed|d)$', '', w)):
        if a in LEXICON: return a
    return re.sub(r'(ing|es|s)$', '', w) or w
def notes(w):
    w = stem(w)
    if w in LEXICON: return LEXICON[w]
    a = 1 + h(w, len(SCALE)-1); out = [SCALE[a]]
    for i in range(min(3, max(1, len(re.findall('[aeiouy]+', w))))): a = min(len(SCALE)-1, max(0, a + [-2, -1, 1, 2][h(w + str(i), 4)])); out.append(SCALE[a])
    return out

_c = {}
def tone(n):
    if n not in _c: _c[n] = np.frombuffer(subprocess.run(['ffmpeg', '-v', 'error', '-i', f'{HERE}/tone/{n}.ogg', '-ar', str(SR), '-ac', '1', '-f', 'f32le', '-'], capture_output=True, check=True).stdout, 'f4').astype('f8')
    return _c[n]
def smooth(x, sec): n = max(3, int(sec*SR)); k = np.hanning(n+2)[1:-1]; return np.convolve(np.pad(x, (n//2, n-1-n//2), 'edge'), k/k.sum(), 'valid') if n < 600 else _fsmooth(x, k/k.sum())
def _fsmooth(x, k): p = np.pad(x, (len(k)//2, len(k)-1-len(k)//2), 'edge'); n = len(p)+len(k); return np.fft.irfft(np.fft.rfft(p, n)*np.fft.rfft(k, n), n)[len(k)-1:len(k)-1+len(x)]
def loop(n):
    k = n + '~'
    if k not in _c:
        a = tone(n); a = a / (np.sqrt(np.maximum(smooth(a*a, .25), 1e-9)) + 1e-4); f = int(.6*SR); r = np.linspace(0, np.pi/2, f); _c[k] = np.concatenate([a[-f:]*np.cos(r) + a[:f]*np.sin(r), a[f:-f]])
    return _c[k]
def sing(names, f, start=0):
    """one held tone bent along the pitch line f, always from the recording nearest to it"""
    roots = np.array([float(re.sub(r'\D', '', n)) for n in names]); pick = np.argmin(np.abs(np.log(np.median(f)/roots))); a = loop(names[pick]); ph = (start + np.cumsum(f/roots[pick])) % len(a); return np.interp(ph, np.arange(len(a)+1), np.append(a, a[0]))
def mouth(x, F1, F2, body, floor=.14):
    """moves two resonances over a sound, as a throat does over a vowel"""
    N, H = 2048, 512; w = np.hanning(N+1)[:-1]; p = np.pad(x, (N, N)); out = np.zeros(len(p)); fr = np.fft.rfftfreq(N, 1/SR) + 1; lf = np.log2(fr)
    for i in range(0, len(p)-N, H):
        c = min(len(x)-1, max(0, i-N//2)); g = floor + 1.1*np.exp(-((lf-np.log2(F1[c]*body))/.42)**2) + .85*np.exp(-((lf-np.log2(F2[c]*body))/.3)**2) + .3*np.exp(-((lf-np.log2(3100*body))/.25)**2)
        out[i:i+N] += np.fft.irfft(np.fft.rfft(p[i:i+N]*w)*g, N)*w
    return out[N:N+len(x)]/1.5

def phrase(text, dur, who='wellkeeper', seed=1):
    """one line of speech, dur seconds long and a tail after it; mono at 44.1 kHz"""
    S = SPEAKERS[who] if isinstance(who, str) else who; r = np.random.default_rng(h(text + str(seed), 1 << 30)); ask = text.strip().endswith('?')
    W = []; parts = re.split(r'(?<=[,.;:?!])\s+', text.lower())
    for j, p in enumerate(parts):
        for w in re.findall(r"[a-z]+", p.replace("'", '')):
            small = w in SMALL
            if small and W and not W[-1]['small'] and w not in LEXICON: W.append(dict(n=[W[-1]['n'][-1]], small=True, w=w, end=False)); continue
            if not small or w in LEXICON: W.append(dict(n=notes(w), small=False, w=w, end=False))
        if W: W[-1]['end'] = True
    while sum(len(w['n']) for w in W)*.23 > dur and max(len(w['n']) for w in W) > 1:  # a crowded line: long words lose their tails first, so a word is still known by how it starts
        m = max(len(w['n']) for w in W); q = [w for w in W if len(w['n']) == m][-1]; q['n'] = q['n'][:-1]
    # lengths: small words are a breath on the note before; a clause's last note is held and sinks a quarter tone (or lifts, if it asks)
    ev = []; t = 0.
    for i, w in enumerate(W):
        for q, m in enumerate(w['n']):
            last = w['end'] and q == len(w['n'])-1; L = (.45 if w['small'] else 1.) * (1 + .5*r.random()) * (2.9 if last and i == len(W)-1 else 2.1 if last else 1); ev.append([t, L, m, w, q, last]); t += L
        t += .9 if w['end'] and i < len(W)-1 else .22
    k = dur/t; n = int((dur+.9)*SR); X = np.arange(n)/SR; P = np.zeros(n); A = np.zeros(n); F1 = np.full(n, 420.); F2 = np.full(n, 1200.); B = np.zeros(n); ring = np.zeros(n); lowP = np.zeros(n); i0 = 0; g = tone('glass')
    for q, (a, L, m, w, j, last) in enumerate(ev):
        s, e = int(a*k*SR), int((a+L)*k*SR); nx = int(ev[q+1][0]*k*SR) if q+1 < len(ev) else n; P[s:nx] = m; bend = (.9 if ask else -.6) if last else 0; P[s:e] += np.linspace(0, bend, e-s)**1; P[e:nx] = m + bend
        A[s:e] = (.55 if w['small'] else 1.)*(.86+.14*r.random()); d = int(min(.05, .28*(e-s)/SR)*SR); A[max(0, e-d):e] *= .3 if j < len(w['n'])-1 else .02; v = VOWELS[h(stem(w['w'])+str(j), len(VOWELS))]; F1[s:nx], F2[s:nx] = v
        b = int(.075*SR); B[s:min(n, s+b)] += .9 if j == 0 else .35
        if j == 0 and not w['small'] and S['glass']:
            x = np.interp(np.arange(0, len(g)-1, S['hz']*2*2**(m/12)/554.4), np.arange(len(g)), g)[:n-s]; ring[s:s+len(x)] += x*(.7+.3*r.random())
    # the low throat: one note a clause, the first word that matters, moving late
    c0 = 0; heads = []
    for q, e in enumerate(ev):
        if q == 0 or (ev[q-1][5]): heads.append((e[0], next((x[2] for x in ev[q:] if not x[3]['small'] and x[3]['w'] not in ('we', 'our', 'it', 'you', 'your')), e[2])))
    for a, m in heads: lowP[int((a*k+.12)*SR):] = m % 12 if m % 12 < 8 else m % 12 - 12
    wob = lambda sd, sec, amt: _fsmooth(np.repeat(np.random.default_rng(sd).standard_normal(n//int(sec*SR)+2), int(sec*SR))[:n], np.hanning(int(sec*1.6*SR))/np.hanning(int(sec*1.6*SR)).sum())*amt
    line = smooth(P, .07) + wob(3+seed, .35, S['shake']/100) + np.sin(2*np.pi*(4.6*X + .5*np.sin(X*1.3)))*S['shake']/100*.6*smooth(np.gradient(P) == 0, .5) - 1.6*np.exp(-X/.09)
    amp = smooth(A, .035)*(1+wob(9+seed, .2, .1)); fade = np.clip((dur+.12-X)/.32, 0, 1)**1.5; amp *= fade
    F1, F2 = smooth(F1, .12), smooth(F2, .12); hz = S['hz']*2**(line/12); st = r.integers(0, 90000); H = ['high262', 'high441', 'high525', 'high1050']
    hi = sing(H, hz, st) + .55*sing(H, hz*2**(.13/12), st+31000) + .22*sing(H, hz*2**((12+.08)/12), st+7000); lp = smooth(lowP, .3) + S['low'] + wob(21+seed, .5, .22)
    lz = S['hz']*2**(lp/12); la = smooth(np.clip(smooth(A, .3)*1.25, 0, 1), .16)*fade*np.clip((X-.1)/.25, 0, 1); lo = sing(['low73', 'low110', 'low165', 'low208'], lz, st) + .35*sing(['low73', 'low110', 'low165', 'low208'], lz*2**(7.02/12), st+50000)
    air = loop('air'); air = air[(st + np.arange(n)) % len(air)]; ba = (smooth(B, .05) + .32*amp)*S['breath']*fade
    out = mouth(hi*amp*.62 + air*ba*1.5, F1*1.25, F2, S['body']+.25, .3) + mouth(lo*la*(.45+.55*amp), F1, F2, S['body'], .16)*S['bass'] + ring*S['glass']*.9*fade
    # its own small stone room
    m = int(1.7*SR); ir = np.random.default_rng(5).standard_normal(m)*np.exp(-np.arange(m)/SR*4.2); ir = smooth(ir, .00035); ir[:700] = 0; ir /= np.sqrt((ir**2).sum()); N = n+m; w = np.fft.irfft(np.fft.rfft(out, N)*np.fft.rfft(ir, N), N); w[:n] = out + w[:n]*.3; w[n:] *= .3
    w -= _fsmooth(w, np.hanning(1800)/np.hanning(1800).sum())*.6; return w/np.abs(w).max()*.8

read = lambda t: max(1.5, .8 + len(t)/14)  # seconds a line needs to be read
def cue(lines, who='wellkeeper', seed=1, gap=.45, durs=None):
    out = np.zeros(0); T = []; t = .08; pace = (SPEAKERS[who] if isinstance(who, str) else who)['pace']
    for i, s in enumerate(lines): d = (durs or {}).get(i) or read(s)/min(1, pace); a = phrase(s, d*min(1, 1/pace), who, seed); at = int(t*SR); out = np.pad(out, (0, max(0, at+len(a)-len(out)))); out[at:at+len(a)] += a; T.append([round(t, 2), round(t+d, 2), s]); t += d+gap
    return out[:int((T[-1][1]+1.6)*SR)], T
def write(a, path): subprocess.run(['ffmpeg', '-v', 'error', '-y', '-f', 'f32le', '-ar', str(SR), '-ac', '1', '-i', '-', '-af', 'highpass=f=45,loudnorm=I=-20:TP=-2:LRA=9,aresample=44100', path], input=a.astype('f4').tobytes(), check=True)
if __name__ == '__main__':
    p = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter); p.add_argument('file', nargs='?'); p.add_argument('text', nargs='*'); p.add_argument('--who', default='wellkeeper', choices=SPEAKERS); p.add_argument('--dur', type=float); p.add_argument('--seed', type=int, default=1); p.add_argument('--script'); p.add_argument('--out'); p.add_argument('--only', default=''); q = p.parse_args()
    if q.script:
        D = json.load(open(q.script)); f = f'{q.out}/lines.json'; L = json.load(open(f)) if os.path.exists(f) else {}
        for k, v in D.items():
            if k.startswith(q.only): a, L[k] = cue(v['lines'], v.get('who', 'wellkeeper'), v.get('seed', 1)); write(a, f'{q.out}/{k}.mp3'); print(k, L[k][-1][1])
        json.dump(L, open(f, 'w'), indent=1, ensure_ascii=False)
    else: a, T = cue(q.text, q.who, q.seed, durs={0: q.dur} if q.dur else None); write(a, q.file); print(json.dumps(T, ensure_ascii=False))
