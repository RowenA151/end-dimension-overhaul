"""Joins the director's pictures of the enhancements film, gives them the sounds the game played (sounds.tsv), a bed, music and titles:
python3 film/ingame/enhance_cut.py run-film/film/out run-film/film/scene.json OUT.mp4   (CRF=20, ASSETS=the client's assets folder)"""
import csv, glob, json, math, os, subprocess, sys, tempfile
import numpy as np

pics, scene, out = sys.argv[1:4]
here = os.path.dirname(os.path.abspath(__file__)); root = f'{here}/../..'
S = json.load(open(scene)); fps = S['fps']; RATE = 48000
A = os.environ.get('ASSETS', os.path.expanduser('~/.gradle/caches/neoformruntime/assets'))
index = {k: v['hash'] for f in glob.glob(f'{A}/indexes/*.json') for k, v in json.load(open(f))['objects'].items()}
work = tempfile.mkdtemp()

# the pictures, shot after shot
files, begin = [], []
for n, s in enumerate(S['shots']):
    begin.append(len(files) / fps); files += sorted(glob.glob(f'{pics}/s{n:02d}_*.jpg'))
length = len(files) / fps; ends = begin[1:] + [length]
with open(f'{work}/pics.txt', 'w') as f:
    for p in files: f.write(f"file '{os.path.abspath(p)}'\nduration {1 / fps:.6f}\n")

# ---- sound
def where(path):
    """An ogg of ours, or one of the game's own."""
    space, p = path.split(':', 1)
    if space == 'endoverhaul': return f'{root}/src/main/resources/assets/endoverhaul/{p}'
    h = index.get(f'{space}/{p}'); return h and f'{A}/objects/{h[:2]}/{h}'
def load(file, pitch=1.0, ch=1):
    r = subprocess.run(['ffmpeg', '-v', 'error', '-i', file, '-af', f'aresample={RATE},asetrate={RATE * pitch:.0f},aresample={RATE}', '-ac', str(ch), '-f', 'f32le', '-'], capture_output=True, check=True)
    return np.frombuffer(r.stdout, np.float32).reshape(-1, ch)
mix = np.zeros((int((length + 1) * RATE), 2), np.float32)
def lay(at, x, left, right, stop=None, tail=.35):
    """{x} from {at} on; faded out soon after {stop}, the cut to the next shot."""
    i = max(0, int(at * RATE)); n = min(len(x), len(mix) - i)
    if stop is not None: n = min(n, int((stop + tail - at) * RATE))
    if n <= 0: return
    y = x[:n] * np.ones((1, 2), np.float32)
    k = min(n, int(tail * RATE))
    if stop is not None and n < len(x): y[-k:] *= np.linspace(1, 0, k, dtype=np.float32)[:, None]
    mix[i:i+n] += y * np.array([left, right], np.float32)
cache = {}
for shot, t, path, vol, pitch, rel, reach, x, y, z, ex, ey, ez, lx, lz, name in csv.reader(open(f'{pics}/sounds.tsv'), delimiter='\t'):
    n = int(shot); s = S['shots'][n]; t = float(t) - s['t'][0]
    if t < -.05 or '/music/' in path or 'empty' in path or name.endswith('death') or 'ember' in name: continue
    file = where(path)
    if not file or not os.path.exists(file): print('no sound', path); continue
    vol, pitch = float(vol), min(2, max(.5, float(pitch)))
    gain, pan = min(vol, 1), 0
    if rel != 'true':
        d = [float(a) - float(b) for a, b in zip((x, y, z), (ex, ey, ez))]; far = math.dist(d, (0, 0, 0)); lx, lz = float(lx), float(lz)
        gain *= max(0, 1 - far / (float(reach) * max(vol, 1))) ; h = math.hypot(lx, lz) * math.hypot(d[0], d[2])
        if h > .01: pan = .6 * (lx * d[2] - lz * d[0]) / h  # right of where the camera looks
    if 'thunder' in name or 'lightning' in name: gain *= .7
    if (path, pitch) not in cache: cache[path, pitch] = load(file, pitch)
    lay(begin[n] + t, cache[path, pitch], gain * math.sqrt((1 - pan) / 2) * 1.3, gain * math.sqrt((1 + pan) / 2) * 1.3, ends[n] if ends[n] < length else None)
def bed(file, gain, start=0, fade=(1.5, 3)):
    x = load(file, ch=2)[int(start * RATE):][:len(mix)]
    if len(x) < len(mix): x = np.tile(x, (len(mix) // len(x) + 1, 1))[:len(mix)]
    e = np.ones(len(x), np.float32); a, b = int(fade[0] * RATE), int(fade[1] * RATE)
    e[:a] = np.linspace(0, 1, a); e[int(length * RATE) - b:int(length * RATE)] = np.linspace(1, 0, b); e[int(length * RATE):] = 0
    mix[:] += x * (e * gain)[:, None]
bed(where('endoverhaul:sounds/ambient/domain/loop.ogg'), .35)
bed(where('endoverhaul:sounds/music/grove_grown_thick.ogg'), .8, 8)
mix = np.tanh(mix * .9)
mix[:int(length * RATE)].astype(np.float32).tofile(f'{work}/mix.f32')

# ---- titles: (shot, from, to, big, small)
NAME = dict(open=('Enhancements', 'New things for the gear you already have'), shardmole=(None, 'A Storm Shardmole charges an Upfall Shard with its own lightning'),
    table=(None, 'One charged material, any weapon, at the smithing table'), mace=('Upfall', 'A mace throws its target into the air'),
    enderman=(None, 'An Enderman tries to teleport away with a Pinstone, and charges it'), bow=('Drift', 'Crouch and the arrows hang. The next shot sends them all'),
    bite=(None, 'A Chainbound Crawler bites the chain, and charges it'), crossbow=('Chained', 'The arrow reels in whoever it hits'),
    shield=('Rebound', 'What you block goes back'), jumps=('Upfall, worn', 'Each piece adds a jump in the air, up to three'))
T = lambda t: f'{int(t // 3600)}:{int(t % 3600 // 60):02d}:{t % 60:05.2f}'
ass = '''[Script Info]
PlayResX: 1920
PlayResY: 1080
[V4+ Styles]
Format: Name, Fontname, Fontsize, PrimaryColour, SecondaryColour, OutlineColour, BackColour, Bold, Italic, Underline, StrikeOut, ScaleX, ScaleY, Spacing, Angle, BorderStyle, Outline, Shadow, Alignment, MarginL, MarginR, MarginV, Encoding
Style: B,Cormorant Garamond,92,&H00FFFFFF,&H0,&H18301020,&H60200A18,-1,0,0,0,100,100,2,0,1,4,3,1,110,110,130,1
Style: S,Cormorant Garamond,50,&H00F4F0F2,&H0,&H18301020,&H60200A18,-1,0,0,0,100,100,.5,0,1,3.4,2.5,1,112,110,72,1
Style: N,Cormorant Garamond,58,&H00FFFFFF,&H0,&H18301020,&H60200A18,-1,0,0,0,100,100,1,0,1,4,3,2,60,60,150,1
Style: K,Cormorant Garamond,28,&H20F0F2E8,&H0,&H18301020,&H60200A18,-1,0,0,0,100,100,.3,0,1,2.4,1.5,3,60,60,34,1
[Events]
Format: Layer, Start, End, Style, Name, MarginL, MarginR, MarginV, Effect, Text
'''
def say(a, b, style, text, how=''): return f'Dialogue: 0,{T(a)},{T(b)},{style},,0,0,0,,{{\\fad(350,300){how}}}{text}\n'
for n, s in enumerate(S['shots']):
    a, b = begin[n] + .25, ends[n] - .1
    if s['name'] in NAME:
        big, small = NAME[s['name']]
        if big: ass += say(a, b, 'B', big)
        ass += say(a + (.35 if big else 0), b, 'S', small)
    if s['name'] == 'row':  # each name while its piece is before the camera: that goes from -4.4 to 4.4, the pieces hang 1.45 apart
        for i, w in enumerate(['Anchored', 'Drift', 'Upfall', 'Chained', 'Pinned', 'Rebound', 'Hushed']):
            u = (((i - 3) * 1.45 + 4.4) / 8.8) * (s['t'][1] - s['t'][0]) + begin[n]
            ass += say(max(a - .2, u - .47), min(b, u + .47), 'N', w, '\\fad(120,120)').replace('\\fad(350,300)', '')
        ass += say(a, b, 'K', 'Player animation: Fresh Moves by IthanMendoza (CC BY-NC-SA 4.0)')
open(f'{work}/t.ass', 'w').write(ass)
subprocess.run(['ffmpeg', '-v', 'error', '-y', '-f', 'concat', '-safe', '0', '-i', f'{work}/pics.txt', '-f', 'f32le', '-ar', str(RATE), '-ac', '2', '-i', f'{work}/mix.f32',
                '-vf', f"scale=1920:1080,fps=24,ass={work}/t.ass:fontsdir={here}/../fonts,fade=t=in:d=0.6,fade=t=out:st={length - .8}:d=0.8,format=yuv420p", '-af', 'loudnorm=I=-16:TP=-1.5', '-ar', '48000',
                '-c:v', 'libx264', '-preset', 'medium', '-crf', os.environ.get('CRF', '19'), '-c:a', 'aac', '-b:a', '192k', '-movflags', '+faststart', '-t', f'{length:.3f}', out], check=True)
print(out, f'{length:.1f} s', os.path.getsize(out) // 1024, 'KB')
