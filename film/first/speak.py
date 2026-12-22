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

# Who speaks. key = semitones from the resting note, pace (lower is slower), body = the size of the mouth (smaller number, bigger), throats = how many,
# color = what stands in the throats beside the singing (recordings in tone/ and how loud), likes = the ways of speaking it falls into most (WAYS), high = more or fewer higher tones
SPEAKERS = {
    'wellkeeper': dict(key=0, pace=1.0, body=.62, throats=5, color={'cello82': .25}, likes='together round answer together', high=1.),
    'mourner':    dict(key=-2, pace=.84, body=.56, throats=4, color={'bassoon69': .5, 'cello123': .2}, likes='sink answer long sink', high=1.3),
    'gatherer':   dict(key=3, pace=1.1, body=.74, throats=4, color={'tuba77': .3}, likes='mutter climb round mutter', high=.9),
    'keeper':     dict(key=-5, pace=.8, body=.46, throats=6, color={'tuba58': .6, 'fog105.5': .3}, likes='long together sink long', high=.4),
    'young':      dict(key=5, pace=1.15, body=.84, throats=2, color={'cello147': .3}, likes='climb mutter answer climb', high=1.5),
}
# How a line is said. One way is drawn for every line (never the way of the line before): gap = seconds between one throat's entry and the next,
# slide = how slowly the notes change, up/down = how a word swells and dies, beat = the throat's pulse on a word (times a second)
WAYS = {
    'together': dict(gap=.02, slide=.30, up=.16, down=.35, beat=0),      # all the throats at once
    'round':    dict(gap=.24, slide=.24, up=.22, down=.40, beat=0),      # each comes in after the last with the same notes
    'answer':   dict(gap=.05, slide=.28, up=.14, down=.30, beat=0),      # one says a word alone, the rest say it back
    'climb':    dict(gap=.38, slide=.40, up=.50, down=.45, beat=0),      # from the lowest throat upward, building
    'sink':     dict(gap=.06, slide=.75, up=.40, down=.90, beat=0),      # every word slides down and out
    'long':     dict(gap=.12, slide=.55, up=.60, down=.70, beat=2.6),    # held, with a slow shudder in it
    'mutter':   dict(gap=.04, slide=.12, up=.07, down=.16, beat=6.5),    # quick and low, half under the breath
}
STACKS = [(-12, -5, 0), (-12, 0, -5), (-12, -7, 0), (0, -12, -5), (-5, -12, 0), (-12, -8.5, 0), (-12, -5, 3.5)]   # which throats lead, and how they stand to each other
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
def song(text, dur, r):
    """the words of a line that are sounded: (word, start, length, its low notes)"""
    W = [stem(w) for w in re.findall('[a-z]+', text.lower().replace("'", '')) if w not in SMALL] or [stem(w) for w in re.findall('[a-z]+', text.lower())]; W = [w for w in W if w not in ('we', 'one')] or W
    W = W[-max(1, min(6, round(dur/r.choice([.85, 1.1, 1.4])))):]; N = [[m % 12 for m in notes(w)[:3]] for w in W]
    if not text.strip().endswith('?'): N[-1] = N[-1][:2] + [0]   # a statement comes to rest; a question is left hanging
    L = np.array([(1 + .35*len(n))*r.uniform(.65, 1.5) + (r.uniform(.4, 1.6) if i == len(W)-1 else 0) for i, n in enumerate(N)]); L = L/L.sum()*dur; return [(w, L[:i].sum(), L[i], N[i]) for i, w in enumerate(W)]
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

def throats(o, n, K, dr, S, way, r):
    """the voice: low throats a little apart, a bowl under some of the words, and a few higher tones, all of it placed anew for every line"""
    Y = WAYS[way]; c = steps(o, n, Y['slide']); x = np.zeros(n); X = np.arange(n)/SR; stack = STACKS[r.integers(len(STACKS))]; T = [stack[i % 3] + (0 if i < 3 else r.uniform(-.16, .16)) for i in range(S['throats'])]; odd = [w for i, w in enumerate(o) if i % 2 == 0]
    if way == 'climb': T.sort()
    if way == 'sink': c = c - sum(np.where((X >= t) & (X < t+d), np.clip((X-t)/d, 0, 1)**2*r.uniform(2, 4.5), 0) for _, t, d, _ in o)
    for i, iv in enumerate(T):
        g = [.95, .7, .7, .5, .45, .4][i]*r.uniform(.8, 1.2); q = int((Y['gap']*i + r.uniform(0, .05))*SR); own = o if way != 'answer' else [(w, t, d*.5, nt) if i == 0 else (w, t + d*.42, d*.6, nt) for w, t, d, nt in o]
        a = swell(own, n, Y['up'], Y['down']); a *= 1 - (.62 if Y['beat'] else 0)*(.5 + .5*np.sin(2*np.pi*Y['beat']*r.uniform(.85, 1.15)*(X + .12*np.sin(X*2.3+i)) + i))
        z = K*2**((np.concatenate([np.full(q, c[0]), c])[:n] + iv + dr(30+i, .18))/12); y = held('throat57.5', z, i*17000)
        for k, v in S['color'].items(): y = y + v*held(k, z, i*9000) if i < 3 else y
        x += g*np.concatenate([np.zeros(q), y*a])[:n]
    x = mouth(x, o, S['body']*r.uniform(.88, 1.14), .3); x /= rms(x); b = tone('bowl'); ring = r.choice(['all', 'first', 'last', 'some'], p=[.3, .2, .25, .25])
    for i, (_, t, d, nt) in enumerate(o):
        if ring == 'all' or ring == 'first' and i == 0 or ring == 'last' and i == len(o)-1 or ring == 'some' and r.random() < .5:
            y = band(np.interp(np.arange(0, len(b)-1, K*2**((nt[0] + r.choice([0, 0, -5, -12]))/12)/107.), np.arange(len(b)), b), 40, 700); i = int(t*SR); y = y[:n-i]; x[i:i+len(y)] += y/np.abs(y).max()*r.uniform(1.6, 2.8)*np.exp(-np.arange(len(y))/SR*.5)
    q = size(n+SR); x = np.fft.irfft(np.fft.rfft(band(x, 38, 800), q)/np.sqrt(1 + (np.fft.rfftfreq(q, 1/SR)/190)**2.6), q)[:n]; x /= rms(x)   # the weight goes to the bottom of each note
    # the higher tones: a throat, a bowed string or both rises over the rest, late, somewhere new each time, and sinks back into them
    for i in sorted(r.permutation(len(o))[:max(1, min(len(o), int(r.choice([1, 2, 2, 3])*S['high'] + .5)))]):
        _, t, d, nt = o[i]; m = int(d*r.uniform(.7, 1.15)*SR); at = int((t + d*r.uniform(.02, .4))*SR); m = min(m, n-at); u = np.arange(m)/m; turn = [(0, -2, -2), (0, 2, 2), (0, 3.5, 0), (-2, 0, -5), (0, 0, 0), (5, 3.5, 0), (0, 5, 7)][r.integers(7)]
        top = nt[0] + 12 + r.choice([0, 0, 5, 7]); top = top - 12 if top > 22 else top; line = smooth(np.interp(u, [0, .35, .36, .68, .69, 1], [turn[0], turn[0], turn[1], turn[1], turn[2], turn[2]]), min(.25, d/6))
        z = K*2**((top + line - r.uniform(.3, 3)*np.exp(-u*12) + r.uniform(.05, .3)*np.sin(2*np.pi*r.uniform(3, 5.2)*u*m/SR)*u)/12); mix = r.uniform(.15, .85)
        y = band(mix*held('cello147', z, 9000) + (1-mix)*held('throat57.5', z, 4000), 90, 620)*np.sin(np.clip(np.minimum(u/r.uniform(.15, .5), (1-u)/.45), 0, 1)*np.pi/2)**2; x[at:at+m] += y/rms(y)*HIGH*r.uniform(.7, 1.15)
    return x
HIGH = .6   # how loud the higher tones are beside the low throats
def phrase(text, dur, who='wellkeeper', seed=1, last=None):
    """one line of speech, dur seconds long and a tail after it; mono at 44.1 kHz. Returns it and the way it was said"""
    S = SPEAKERS[who] if isinstance(who, str) else who; n = int((dur+.8)*SR); sd = h(text + str(seed), 1 << 20); r = np.random.default_rng(sd); o = song(text, dur, r); dr = lambda s, a: smooth(np.repeat(np.random.default_rng(sd+s).standard_normal(n//11025+2), 11025)[:n], .6)*a
    way = r.choice([w for w in S['likes'].split()*2 + list(WAYS) if w != last]); x = throats(o, n, KEY*2**((S['key'] + r.choice([-2, 0, 0, 0, 3, 5]))/12), dr, S, way, r); return x/rms(x)*r.uniform(.85, 1.1), way
def under(n, key):
    """the lower tones behind: a bowed bass and a horn held an octave under, breathing in and out, and the wash of a great gong"""
    X = np.arange(n)/SR; w = lambda f, s: .6 + .4*np.sin(2*np.pi*f*X + s); a = np.full(n, KEY*2**(key/12-1)); g = tone('gong')
    y = band(held('cello82', a), 30, 170)*w(.11, 0) + .6*band(held('tuba58', a*1.003, 5000), 30, 170)*w(.07, 2) + .4*band(held('bassoon69', a*2**(7/12), 900), 30, 170)*w(.09, 4)
    g = band(np.interp(np.arange(0, len(g)-1, .6), np.arange(len(g)), g), 35, 200); g = g/(np.sqrt(np.maximum(smooth(g*g, 1.), 1e-9)) + 1e-3); g = np.resize(g, n); return y/rms(y) + .22*g/rms(g)

read = lambda t: max(1.5, .8 + len(t)/14)  # seconds a line needs to be read
def cue(lines, who='wellkeeper', seed=1, gap=.6, durs=None):
    """a run of lines with their caption times. A line is a text, or [speaker, text] when several of the First talk to each other"""
    out = np.zeros(0); T = []; ways = {}; t = .08
    for i, s in enumerate(lines):
        w, s = (who, s) if isinstance(s, str) else s; d = (durs or {}).get(i) or read(s)/min(1, (SPEAKERS[w] if isinstance(w, str) else w)['pace']); a, ways[str(w)] = phrase(s, d, w, seed + i, ways.get(str(w))); at = int(t*SR)
        out = np.pad(out, (0, max(0, at+len(a)-len(out)))); out[at:at+len(a)] += a; T.append([round(t, 2), round(t+d, 2), s]); t += d + gap*(1 if len(s) > 9 else .8)
    who = who if isinstance(lines[0], str) else lines[0][0]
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
