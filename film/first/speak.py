#!/usr/bin/env python3
"""The First's speech, for every video: ancient, slow and very low, a little musical, over even lower tones; the caption carries the meaning.

  python3 film/first/speak.py out.wav "We count what comes through the door." [--who wellkeeper] [--dur 5] [--seed 1]
  python3 film/first/speak.py --script film/first/script.json --out film/audio/vo      a whole script: one mp3 a cue, and lines.json with the caption times

Only the words that carry a line are sounded, about one a second. The same word always has the same notes and the same sound (LEXICON,
and a word that is not in it gets notes from its own letters), so an ear can learn them. See README.md for the caption rules.
"""
import argparse, hashlib, json, os, re, subprocess
import numpy as np
SR = 44100; HERE = os.path.dirname(os.path.abspath(__file__)); KEY = 73.4  # the note everything rests on, a low D

# speakers: key = semitones from the resting note, pace (lower is slower)
SPEAKERS = {'wellkeeper': dict(key=0, pace=1.0), 'mourner': dict(key=-2, pace=.84), 'gatherer': dict(key=3, pace=1.1), 'keeper': dict(key=-5, pace=.8), 'young': dict(key=5, pace=1.15)}
# notes in semitones over the speaker's resting note, all folded into one low octave. .5 is a quarter tone: the First's third and seventh sit between ours.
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
def size(n): k = 1 << max(0, int(np.ceil(np.log2(n)))-3); return -(-n//k)*k   # a length the transforms are quick at
rms = lambda x: np.sqrt((x**2).mean() + 1e-12)
def tone(n):
    if n not in _c: _c[n] = np.frombuffer(subprocess.run(['ffmpeg', '-v', 'error', '-i', f'{HERE}/tone/{n}.ogg', '-ar', str(SR), '-ac', '1', '-f', 'f32le', '-'], capture_output=True, check=True).stdout, 'f4').astype('f8')
    return _c[n]
def smooth(x, sec): n = max(3, int(sec*SR)); k = np.hanning(n+2)[1:-1]; return np.convolve(np.pad(x, (n//2, n-1-n//2), 'edge'), k/k.sum(), 'valid') if n < 600 else _fsmooth(x, k/k.sum())
def _fsmooth(x, k): p = np.pad(x, (len(k)//2, len(k)-1-len(k)//2), 'edge'); n = size(len(p)+len(k)); return np.fft.irfft(np.fft.rfft(p, n)*np.fft.rfft(k, n), n)[len(k)-1:len(k)-1+len(x)]
def band(x, lo, hi): n = size(len(x)+SR); f = np.fft.rfftfreq(n, 1/SR); return np.fft.irfft(np.fft.rfft(x, n)/np.sqrt(1 + (f/hi)**4)/np.sqrt(1 + (lo/np.maximum(f, 1))**6), n)[:len(x)]
def held(n, hz, start=0):
    """one recorded note, evened out and looped without a seam, bent along the pitch line hz; the note it was recorded at is in its name"""
    k = n + '~'
    if k not in _c: a = tone(n); a = a/(np.sqrt(np.maximum(smooth(a*a, .3), 1e-10)) + 1e-5); f = int(.4*SR); r = np.linspace(0, np.pi/2, f); _c[k] = np.concatenate([a[-f:]*np.cos(r) + a[:f]*np.sin(r), a[f:-f]])
    a = _c[k]; return np.interp((start + np.cumsum(hz/float(re.sub('[a-z]', '', n)))) % len(a), np.arange(len(a)+1), np.append(a, a[0]))
def song(text, dur):
    """the words of a line that are sounded: (word, start, length, its low notes)"""
    W = [stem(w) for w in re.findall('[a-z]+', text.lower().replace("'", '')) if w not in SMALL] or [stem(w) for w in re.findall('[a-z]+', text.lower())]; W = [w for w in W if w not in ('we', 'one')] or W; W = W[-max(1, min(4, round(dur/1.25))):]
    N = [[m % 12 for m in notes(w)[:3]] for w in W]
    if not text.strip().endswith('?'): N[-1] = N[-1][:2] + [0]   # a statement comes to rest; a question is left hanging
    L = np.array([1 + .35*len(n) + (.9 if i == len(W)-1 else 0) for i, n in enumerate(N)]); L = L/L.sum()*dur; return [(w, L[:i].sum(), L[i], N[i]) for i, w in enumerate(W)]
def swell(o, n, up, down, floor=0.):
    a = np.full(n, 0.)
    for _, t, d, _ in o: i = int(t*SR); u = np.arange(int(d*SR))/SR; e = np.sin(np.clip(u/up, 0, 1)**1.3*np.clip((d-u)/down, 0, 1)*np.pi/2)[:n-i]; a[i:i+len(e)] = np.maximum(a[i:i+len(e)], floor + (1-floor)*e)
    return a
def steps(o, n, slide):
    c = np.full(n, float(o[0][3][0]))
    for _, t, d, nt in o:
        for i, m in enumerate(nt): c[int((t + d*[0, .42, .7][i])*SR):] = m
    return smooth(c, slide)
def mouth(x, o, body, floor):
    """two slow resonances, set by the word, far lower than a person's"""
    F1, F2 = np.full(len(x), 300.), np.full(len(x), 800.)
    for w, t, d, _ in o:
        for i in range(3): q = int((t + d*i*.33)*SR); F1[q:], F2[q:] = [(280, 620), (430, 820), (520, 1000), (330, 700), (600, 1150), (260, 900)][h(w + str(i), 6)]
    F1, F2 = smooth(F1, .35), smooth(F2, .35); N, H = 4096, 1024; w = np.hanning(N+1)[:-1]; p = np.pad(x, (N, N)); out = np.zeros(len(p)); lf = np.log2(np.fft.rfftfreq(N, 1/SR) + 1)
    for i in range(0, len(p)-N, H): c = min(len(x)-1, max(0, i-N//2)); g = floor + 1.1*np.exp(-((lf-np.log2(F1[c]*body))/.42)**2) + .85*np.exp(-((lf-np.log2(F2[c]*body))/.3)**2); out[i:i+N] += np.fft.irfft(np.fft.rfft(p[i:i+N]*w)*g, N)*w
    return out[N:N+len(x)]/1.5

def throats(o, n, K, dr):
    """the voice: five low throats a little apart, a bowl struck on each word, and a few higher tones"""
    c = steps(o, n, .33); x = np.zeros(n); A = swell(o, n, .16, .35); b = tone('bowl')
    for i, (iv, g, late) in enumerate([(-12, .9, 0), (-12.12, .6, .09), (-5, .6, .05), (0, .75, .02), (.13, .5, .13)]): q = int(late*SR); x += g*np.concatenate([np.zeros(q), held('throat57.5', K*2**((np.concatenate([np.full(q, c[0]), c])[:n] + iv + dr(30+i, .18))/12), i*17000)*A])[:n]
    x = mouth(x, o, .62, .3); x /= rms(x)
    for _, t, d, nt in o: y = band(np.interp(np.arange(0, len(b)-1, K*2**(nt[0]/12)/107.), np.arange(len(b)), b), 40, 700); i = int(t*SR); y = y[:n-i]; x[i:i+len(y)] += y/np.abs(y).max()*2.6*np.exp(-np.arange(len(y))/SR*.5)
    q = size(n+SR); x = np.fft.irfft(np.fft.rfft(band(x, 38, 800), q)/np.sqrt(1 + (np.fft.rfftfreq(q, 1/SR)/190)**2.6), q)[:n]; x /= rms(x)   # the weight goes to the bottom of each note
    # a few higher tones, on one word or two in a line: a single throat with a bowed string in it rises an octave over the rest, late, and sinks back into them
    hi = [i for i in range(len(o)) if i == h(o[0][0] + o[-1][0], len(o)) or (len(o) > 2 and i == len(o)-1)]
    for i in hi:
        _, t, d, nt = o[i]; m = int(d*1.05*SR); at = int((t + d*.12)*SR); m = min(m, n-at); u = np.arange(m)/m; top = 12 + nt[0] + (12 if nt[0] < 1 and i != len(o)-1 else 0); top = top - 12 if top > 23 else top
        z = K*2**((top + smooth(np.where(u < .5, 0., -2. if i == len(o)-1 else 2.), .3) - 1.5*np.exp(-u*12) + .22*np.sin(2*np.pi*4*u*m/SR)*u)/12); y = band(.6*held('cello147', z, 9000) + .5*held('throat57.5', z, 4000), 90, 620)*np.sin(np.clip(np.minimum(u/.35, (1-u)/.45), 0, 1)*np.pi/2)**2
        x[at:at+m] += y/rms(y)*HIGH
    return x
HIGH = .6   # how loud the higher tones are beside the low throats
def phrase(text, dur, who='wellkeeper', seed=1):
    """one line of speech, dur seconds long and a tail after it; mono at 44.1 kHz"""
    S = SPEAKERS[who] if isinstance(who, str) else who; n = int((dur+.8)*SR); o = song(text, dur); sd = h(text + str(seed), 1 << 20); dr = lambda s, a: smooth(np.repeat(np.random.default_rng(sd+s).standard_normal(n//11025+2), 11025)[:n], .6)*a
    x = throats(o, n, KEY*2**(S['key']/12), dr)
    return x/rms(x)
def under(n, key):
    """the lower tones behind: a bowed bass and a horn held an octave under, breathing in and out, and the wash of a great gong"""
    X = np.arange(n)/SR; w = lambda f, s: .6 + .4*np.sin(2*np.pi*f*X + s); a = np.full(n, KEY*2**(key/12-1)); g = tone('gong')
    y = band(held('cello82', a), 30, 170)*w(.11, 0) + .6*band(held('tuba58', a*1.003, 5000), 30, 170)*w(.07, 2) + .4*band(held('bassoon69', a*2**(7/12), 900), 30, 170)*w(.09, 4)
    g = band(np.interp(np.arange(0, len(g)-1, .6), np.arange(len(g)), g), 35, 200); g = g/(np.sqrt(np.maximum(smooth(g*g, 1.), 1e-9)) + 1e-3); g = np.resize(g, n); return y/rms(y) + .22*g/rms(g)

read = lambda t: max(1.5, .8 + len(t)/14)  # seconds a line needs to be read
def cue(lines, who='wellkeeper', seed=1, gap=.6, durs=None):
    out = np.zeros(0); T = []; t = .08; pace = (SPEAKERS[who] if isinstance(who, str) else who)['pace']
    for i, s in enumerate(lines): d = (durs or {}).get(i) or read(s)/min(1, pace); a = phrase(s, d, who, seed); at = int(t*SR); out = np.pad(out, (0, max(0, at+len(a)-len(out)))); out[at:at+len(a)] += a; T.append([round(t, 2), round(t+d, 2), s]); t += d+gap
    N = int((T[-1][1]+3.4)*SR); x = np.pad(out, (0, max(0, N-len(out))))[:N]; key = (SPEAKERS[who] if isinstance(who, str) else who)['key']; X = np.arange(N)/SR
    m = int(5.5*SR); ir = band(np.random.default_rng(8).standard_normal(m)*np.exp(-np.arange(m)/SR*1.25), 60, 700); ir[:1500] = 0; ir /= np.sqrt((ir**2).sum()); q = size(N+m); w = np.fft.irfft(np.fft.rfft(x, q)*np.fft.rfft(ir, q), q)[:N]  # a great stone room
    b = under(N, key); x = (x + w*.38 + b/rms(b)*rms(x[np.abs(x) > 1e-3])*10**(-4.5/20)*np.clip(X/1.2, 0, 1))*np.clip((N/SR-X)/2.6, 0, 1); x = band(x, 32, 3000); return np.tanh(x/np.abs(x).max()*1.2)*.8, T
def write(a, path): subprocess.run(['ffmpeg', '-v', 'error', '-y', '-f', 'f32le', '-ar', str(SR), '-ac', '1', '-i', '-', '-af', 'highpass=f=34,loudnorm=I=-20:TP=-2:LRA=9,aresample=44100', path], input=a.astype('f4').tobytes(), check=True)
if __name__ == '__main__':
    p = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter); p.add_argument('file', nargs='?'); p.add_argument('text', nargs='*'); p.add_argument('--who', default='wellkeeper', choices=SPEAKERS); p.add_argument('--dur', type=float); p.add_argument('--seed', type=int, default=1); p.add_argument('--script'); p.add_argument('--out'); p.add_argument('--only', default=''); q = p.parse_args()
    if q.script:
        D = json.load(open(q.script)); f = f'{q.out}/lines.json'; L = json.load(open(f)) if os.path.exists(f) else {}
        for k, v in D.items():
            if k.startswith(q.only): a, L[k] = cue(v['lines'], v.get('who', 'wellkeeper'), v.get('seed', 1)); write(a, f'{q.out}/{k}.mp3'); print(k, L[k][-1][1])
        json.dump(L, open(f, 'w'), indent=1, ensure_ascii=False)
    else: a, T = cue(q.text, q.who, q.seed, durs={0: q.dur} if q.dur else None); write(a, q.file); print(json.dumps(T, ensure_ascii=False))
