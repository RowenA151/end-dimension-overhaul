"""Joins a take's shots into a film (stage.py cut): the game's own sounds where and when they played, music, a bed of air, titles and credits.
In a film: music='grove_grown_thick' (a file of assets/endoverhaul/sounds/music), bed='ambient/domain/loop' (or a file of ours: 'film/audio/sfx/hill.mp3'; bedloud=.35); a shot's title, text, and in its {more}:
keep=2.6 (only the take's first seconds), fade=(in, out) seconds, slow=2 (half speed), sound=[(time, 'endoverhaul:sounds/...ogg', loudness)], quiet=1 (without the game's sounds), hush=.5 (them, but softer).
For a film joined out of others' takes (reel.py), also: skip=1.5 (without the take's first seconds; every other time in the shot counts from there), dir='...' (where its take lies), card=[(from, to, words, style)] (lettering in the
middle of the picture; Style lines below), count=[(t, number), ...] (a height that runs along in the corner, 'Y 421'), wind=(from, loudness) (the air round open wings), gamma=1.8 (its picture brighter by that power, for a night sky) and glass=1 (seen through a spyglass, with the game's own
frame round it), split=[panel, ...] (several takes at once, each in its own part of the picture; see split()), voice=[(time, who, words, file)] (somebody of the picture speaks, with the words under it), a shot without a see and an eye, black=1 (nothing), and of the film
score=[(piece, at, skip, length, loudness, in, out)] (several pieces of music, each with its own way in and out) and credits=1 (it writes its credits itself, on a card)."""
import csv, glob, json, math, os, shutil, subprocess, tempfile, zipfile
import numpy as np
import acting

HERE = os.path.dirname(os.path.abspath(__file__)); ROOT = f'{HERE}/../..'; RATE = 48000
ASSETS = os.environ.get('ASSETS', os.path.expanduser('~/.gradle/caches/neoformruntime/assets'))
# the game's own noises that only say "a scene is being set up"
SKIP = ('/music/', 'empty', 'armor/equip', 'entity.item.pickup')


def index():
    return {k: v['hash'] for f in glob.glob(f'{ASSETS}/indexes/*.json') for k, v in json.load(open(f))['objects'].items()}


def dry(x, tail=.5):
    """A voice without the room it was recorded in: takes away, tone by tone, what is only the ring of 50 ms before. {tail}: how long the room rings, in seconds."""
    n, hop = 2048, 512; w = np.hanning(n + 1)[:-1].astype(np.float32); y = np.pad(x[:, 0], n); frames = (len(y) - n) // hop + 1
    S = np.fft.rfft(np.stack([y[i * hop:i * hop + n] for i in range(frames)]) * w); P = np.abs(S) ** 2; late = np.zeros_like(P); back = round(.05 * RATE / hop); fall = 10 ** (-6 * back * hop / RATE / tail)
    for i in range(back, frames): late[i] = fall * np.maximum(P[i - back], late[i - back])
    g = np.sqrt(np.clip(1 - 1.4 * late / np.maximum(P, 1e-12), .015, 1)); g[:, 1:-1] = (g[:, :-2] + g[:, 1:-1] + g[:, 2:]) / 3
    out = np.zeros(len(y), np.float32); s = np.fft.irfft(S * g, n) * w
    for i in range(frames): out[i * hop:i * hop + n] += s[i]
    return (out / 1.5)[n:n + len(x), None].astype(np.float32)


def spoken_for(x):
    """Where the words of a line end and only its hall goes on, in samples: a little after the last tenth of a second that is half as loud as the loudest."""
    n = RATE // 10; loud = np.sqrt((x[:len(x) // n * n, 0].reshape(-1, n) ** 2).mean(1)); return min(len(x), int((np.flatnonzero(loud > .4 * loud.max())[-1] + 1) * n + .5 * RATE))


def graded(pics, to, lift=1.0, glass=None):
    """Copies of these pictures, brighter and with the frame of a raised spyglass (the plain game draws it with the rest of what a film leaves out)."""
    from PIL import Image
    os.makedirs(to); out = []; table = [round(255 * (i / 255) ** (1 / lift)) for i in range(256)] * 3; ring = None
    for i, p in enumerate(pics):
        im = Image.open(p).convert('RGB')
        if lift != 1: im = Image.fromarray(np.clip(np.asarray(im, np.int16) + np.random.default_rng(i).integers(-1, 2, (im.height, im.width, 1)), 0, 255).astype(np.uint8))  # a little grain, or a dark glow shows its steps
        im = im.point(table)
        if glass:
            if ring is None:
                jar = (glob.glob(f'{ROOT}/build/moddev/artifacts/*client-extra*.jar') + glob.glob(os.path.expanduser('~/.gradle/caches/neoformruntime/artifacts/minecraft_*_client.jar')))[0]
                with zipfile.ZipFile(jar) as z: scope = Image.open(z.open('assets/minecraft/textures/misc/spyglass_scope.png')).convert('RGBA')
                W, H = im.size; ring = Image.new('RGBA', (W, H), (0, 0, 0, 255)); side = round(H * .84); scope.putalpha(scope.getchannel('A').point(lambda a: 255 if a > 250 else 0)); ring.paste(scope.resize((side, side), Image.NEAREST), ((W - side) // 2, (H - side) // 2))
            im.paste(ring, (0, 0), ring)
        out.append(f'{to}/s{i:05d}.jpg'); im.save(out[-1], quality=95)
    return out


BAND = (.118, .882)  # what the cinema bars leave of the picture's height


def split(panels, length, to, rate=24):
    """The pictures of a split shot. A panel is a dict: dir (its take), dur (the take's seconds), box (left, top, right, bottom, as parts of the picture between the bars), when (it slides in, bright for a moment), skip (without the
    take's first seconds), centre (what of the take stays in the middle, from 0 to 1), high (how much of the take's height is seen), way (it comes from: 1 below, -1 above). Later panels lie over earlier ones."""
    from concurrent.futures import ThreadPoolExecutor
    from PIL import Image
    os.makedirs(to); takes = [sorted(glob.glob(f'{q["dir"]}/s*.jpg')) for q in panels]
    with Image.open(takes[0][0]) as im: W, H = im.size
    top, tall, gap = H * BAND[0], H * (BAND[1] - BAND[0]), max(1, round(H * .0037))

    def draw(i):
        t = i / rate; page = Image.new('RGB', (W, H))
        for q, pics in zip(panels, takes):
            old = t - q.get('when', 0)
            if old < 0: continue
            a, b, c, d = q['box']; x0, x1 = round(a * W) + gap * (a > 0), round(c * W) - gap * (c < 1); y0, y1 = round(top + b * tall) + gap * (b > 0), round(top + d * tall) - gap * (d < 1); w, h = x1 - x0, y1 - y0
            im = Image.open(pics[min(len(pics) - 1, int((old + q.get('skip', 0)) * len(pics) / q['dur']))]).convert('RGB')
            ch = min(H * q.get('high', 1), W * h / w); cw = ch * w / h; cx, cy = q.get('centre', (.5, .5)); cx = min(max(cx * W, cw / 2), W - cw / 2); cy = min(max(cy * H, ch / 2), H - ch / 2)
            im = im.resize((w, h), Image.LANCZOS, (max(0, cx - cw / 2), max(0, cy - ch / 2), min(W, cx + cw / 2), min(H, cy + ch / 2))); glow = 1 + .9 * max(0, 1 - old / .3)
            if glow > 1: im = im.point([min(255, round(v * glow)) for v in range(256)] * 3)
            page.paste(im, (x0, y0 + round(q.get('way', 1) * tall * max(0, 1 - old / .16) ** 2)))
        page.save(f'{to}/s{i:05d}.jpg', quality=95); return f'{to}/s{i:05d}.jpg'
    with ThreadPoolExecutor() as many: return list(many.map(draw, range(round(length * rate))))


def cut(F, take, out, crf=18, height=None, music=1.0, only=None, wide=0, loop=0):
    folder = lambda s: s['more'].get('dir') or f'{take}/{s["name"]}'
    idx = index(); work = tempfile.mkdtemp(); shots = [s for s in F.list if (not only or s['name'] in only.split(',')) and (s['more'].get('black') or s['more'].get('split') or glob.glob(f'{folder(s)}/s*.jpg'))]
    lost = [s['name'] for s in F.list if s not in shots]
    if lost and not only: print('without the shots not filmed yet:', ', '.join(lost))
    fps = None; begin, length, pics = [], 0.0, []
    if any(s['more'].get('black') for s in shots):
        some = next(sorted(glob.glob(f'{folder(s)}/s*.jpg'))[0] for s in shots if not s['more'].get('black') and not s['more'].get('split'))
        subprocess.run(['ffmpeg', '-v', 'error', '-i', some, '-vf', 'lutyuv=y=0:u=128:v=128', '-q:v', '2', f'{work}/black.jpg'], check=True)  # as large as the others, or the join breaks
    for s in shots:
        if s['more'].get('black'): n = round(s['dur'] * 24); begin.append(length); pics += [(f'{work}/black.jpg', 1 / 24)] * n; length += n / 24; continue
        if s['more'].get('split'): p = split(s['more']['split'], s['dur'], f'{work}/{len(begin)}'); fps = max(fps or 0, 24); begin.append(length); pics += [(q, 1 / 24) for q in p]; length += len(p) / 24; continue
        p = sorted(glob.glob(f'{folder(s)}/s*.jpg')); each = s['dur'] * float(s['more'].get('slow', 1)) / len(p); skip = s['more'].get('skip', 0)
        fps = max(fps or 0, round(len(p) / s['dur'])); p = p[round(len(p) * skip / s['dur']):round(len(p) * (skip + s['more'].get('keep', s['dur'])) / s['dur'])]
        if s['more'].get('gamma') or s['more'].get('glass'): p = graded(p, f'{work}/{len(begin)}', s['more'].get('gamma', 1), s['more'].get('glass'))
        begin.append(length); pics += [(q, each) for q in p]; length += each * len(p)
    ends = begin[1:] + [length]
    with open(f'{work}/p.txt', 'w', encoding='utf-8') as f:
        for q, e in pics: f.write(f"file '{os.path.abspath(q)}'\nduration {e:.6f}\n")

    def where(path):
        space, p = path.split(':', 1)
        if space == 'endoverhaul': return f'{ROOT}/src/main/resources/assets/endoverhaul/{p}'
        h = idx.get(f'{space}/{p}')
        if h or space == 'minecraft': return h and f'{ASSETS}/objects/{h[:2]}/{h}'
        kept = f'{work}/{space}-{p.replace("/", "-")}'
        if not os.path.exists(kept):  # another mod's, out of its jar
            for jar in glob.glob(os.path.expanduser('~/.gradle/caches/modules-2/files-2.1/maven.modrinth/*/*/*/*.jar')):
                with zipfile.ZipFile(jar) as z:
                    if f'assets/{space}/{p}' in z.namelist():
                        with open(kept, 'wb') as f: f.write(z.read(f'assets/{space}/{p}'))
                        break
        return kept

    def load(file, pitch=1.0, ch=1):
        r = subprocess.run(['ffmpeg', '-v', 'error', '-i', file, '-af', f'aresample={RATE},asetrate={RATE * pitch:.0f},aresample={RATE}', '-ac', str(ch), '-f', 'f32le', '-'], capture_output=True, check=True)
        return np.frombuffer(r.stdout, np.float32).reshape(-1, ch)

    mix = np.zeros((int((length + 2) * RATE), 2), np.float32); cache = {}

    def lay(at, x, left, right, stop):
        i = max(0, int(at * RATE)); n = min(len(x), len(mix) - i, max(0, int((stop + .4 - at) * RATE)))
        if n <= 0: return
        y = x[:n] * np.ones((1, 2), np.float32); k = min(n, int(.4 * RATE))
        if n < len(x): y[-k:] *= np.linspace(1, 0, k, dtype=np.float32)[:, None]
        mix[i:i + n] += y * np.array([left, right], np.float32)

    missing = set(); spoken = []
    for s, b, e in zip(shots, begin, ends):
        for t, path, g in s['more'].get('sound', []): lay(b + t, load(where(path)), g, g, length)
        if s['more'].get('wind'):  # the game's own sound of open wings, which starts silent and so is in no list of sounds; it runs round, each round laid over the end of the last
            t, g = s['more']['wind']; air = load(where('minecraft:sounds/item/elytra/elytra_loop.ogg')); k = int(.5 * RATE); n = int((e - b - t + .4) * RATE); long = np.zeros((n + len(air), *air.shape[1:]), np.float32)
            up = np.linspace(0, 1, k, dtype=np.float32).reshape(-1, *[1] * (air.ndim - 1)); one = air.copy(); one[:k] *= np.sqrt(up); one[-k:] *= np.sqrt(up[::-1])
            for i in range(0, n, len(one) - k): long[i:i + len(one)] += one[:len(long) - i]
            lay(b + t, long, g, g, e - .3)
        if s['more'].get('black') or s['more'].get('split'): continue
        d = folder(s); hush = s['more'].get('hush', 1); t0 = s['more'].get('skip', 0) + json.load(open(f'{d}/shot.json'))['t'][0]; slow = float(s['more'].get('slow', 1))
        rows = [] if s['more'].get('quiet') else list(csv.reader(open(f'{d}/sounds.tsv'), delimiter='\t'))
        for t, path, vol, pitch, rel, reach, x, y, z, ex, ey, ez, lx, lz, name in rows:
            t = (float(t) - t0) * slow
            if t < -.05 or t >= e - b or any(k in path or k in name for k in SKIP): continue
            file = where(path)
            if not file or not os.path.exists(file): missing.add(path); continue
            vol, pitch = float(vol), min(2, max(.5, float(pitch))); gain, pan = min(vol, 1) * hush, 0
            if rel != 'true':
                v = [float(a) - float(c) for a, c in zip((x, y, z), (ex, ey, ez))]; lx, lz = float(lx), float(lz)
                # a close shot hears what it shows: a camera with a long lens stands far off
                gain *= max(.15 if math.dist(v, (0, 0, 0)) < 24 else 0, 1 - math.dist(v, (0, 0, 0)) / (float(reach) * max(vol, 1))); h = math.hypot(lx, lz) * math.hypot(v[0], v[2])
                if h > .01: pan = .6 * (lx * v[2] - lz * v[0]) / h
            if len(cache) > 400: cache.clear()
            if (path, pitch) not in cache: cache[path, pitch] = load(file, pitch)
            lay(b + t, cache[path, pitch], gain * math.sqrt((1 - pan) / 2) * 1.3, gain * math.sqrt((1 + pan) / 2) * 1.3, e)
        # a voice stands where its mouth is in the picture, softer and duller the smaller that person is
        seen = {}
        if os.path.exists(f'{d}/marks.tsv'):
            for m in csv.reader(open(f'{d}/marks.tsv'), delimiter='\t'):
                if m[0] != 'camera' and m[3] != 'gone': seen.setdefault(m[2], []).append(((float(m[1]) - t0) * slow, *map(float, m[3:7])))
        said = [(t, who, f'{acting.VOICES}/{what}.mp3', 1) for who, all in s['more'].get('says', {}).items() for t, what, *_ in all if what in acting.lines()]
        for t, who, file, ring in said + [(t, who, f'{ROOT}/{file}', 2) for t, who, _, file in s['more'].get('voice', [])]:
            x = load(file); x = dry(x, 1.2 if ring > 1 else .5)
            if ring > 1: x = x[:min(spoken_for(x), int((min([v[0] for v in s['more']['voice'] if v[0] > t], default=99) + .2 - t) * RATE))]; k = min(len(x), int(.6 * RATE)); x[len(x) - k:] *= np.linspace(1, 0, k, dtype=np.float32)[:, None]  # one of the First: the words, without the hall after them
            x = x * (.17 / max(.01, float(np.sqrt((x[np.abs(x) > .02] ** 2).mean())))); pan, far = 0, 0
            if who in seen:
                _, x0, y0, x1, y1 = min(seen[who], key=lambda m: abs(m[0] - t)); pan = max(-.5, min(.5, (x0 + x1 - 1) * .55)); far = max(0, min(1, (.75 - (y1 - y0)) / .6))
            if far: k = 1 + int(far * 6); x = (1 - .4 * far) * np.convolve(x[:, 0], np.ones(k, np.float32) / k, 'same')[:, None]
            spoken.append((b + t, b + t + len(x) / RATE)); lay(b + t, x, math.sqrt(1 - pan), math.sqrt(1 + pan), length)

    # nobody listens before it is shown: say which shots have nothing of their own to hear, and which are far too loud
    level = {s['name']: float(np.sqrt((mix[int(b * RATE):int(e * RATE)] ** 2).mean())) for s, b, e in zip(shots, begin, ends)}
    still = [n for n, v in level.items() if v < .002]; loud = [n for n, v in level.items() if v > .35]
    if still: print('no sound of their own:', ', '.join(still))
    if loud: print('very loud:', ', '.join(loud))

    def under(file, gain, a=1.2, z=2.5, skip=0):
        x = load(file, ch=2)[int(skip * RATE):]
        if 0 < len(x) < min(4 * RATE, len(mix)) or not x.any(): x = np.resize(x, (len(mix), 2))  # a few notes, or silence: only repeated
        elif len(x) < len(mix):
            # round again without a hole: the quiet end goes, and the next round comes in under the last seconds of this one
            n = len(x) // RATE; heard = np.sqrt((x[:n * RATE].reshape(n, -1) ** 2).mean(1)); x = x[:(np.flatnonzero(heard > .25 * np.median(heard))[-1] + 1) * RATE]
            k = min(4 * RATE, len(x) // 4); r = np.linspace(0, 1, k, dtype=np.float32)[:, None]; turn = x[k:].copy(); turn[-k:] = turn[-k:] * (1 - r) + x[:k] * r
            x = np.concatenate([x[:k]] + [turn] * (len(mix) // len(turn) + 1))
        x = x[:len(mix)]; e = np.ones(len(x), np.float32); i, o, n = int(a * RATE), int(min(z, length / 2) * RATE), int(length * RATE)
        if not loop: e[:i] = np.linspace(0, 1, i); e[n - o:n] = np.linspace(1, 0, o)
        e[n:] = 0
        return x * (e * gain)[:, None]
    if F.bed: mix += under(f'{ROOT}/{F.bed}' if F.bed.startswith('film/') else where(f'endoverhaul:sounds/{F.bed}.ogg'), F.more.get('bedloud', .35))
    m = None
    if F.more.get('score'):
        m = np.zeros_like(mix)
        for piece, at, skip, lasts, gain, a, z in F.more['score']:
            x = load(where(f'endoverhaul:sounds/music/{piece}.ogg'), ch=2)[int(skip * RATE):int((skip + lasts) * RATE)]; i = min(len(m), int(at * RATE)); x = x[:len(m) - i] * gain * .7
            if a: k = min(len(x), int(a * RATE)); x[:k] *= np.linspace(0, 1, k, dtype=np.float32)[:, None]
            if z: k = min(len(x), int(z * RATE)); x[-k:] *= np.linspace(1, 0, k, dtype=np.float32)[:, None]
            m[i:i + len(x)] += x
    elif F.music and music: m = under(where(f'endoverhaul:sounds/music/{F.music}.ogg'), .7 * music, skip=F.more.get('musicfrom', 0))
    if m is not None:
        # the music gives way while something is heard
        k = RATE // 20; n = len(mix) // k; loud = np.sqrt((mix[:n * k].mean(1).reshape(n, k) ** 2).mean(1)); loud = np.convolve(loud, np.ones(9) / 9, 'same')
        m *= np.interp(np.arange(len(m)), np.arange(n) * k, 1 - .5 * np.clip(loud / .08, 0, 1)).astype(np.float32)[:, None]
        # and much more under words, from a little before the first to a little after the last: no swelling in between them
        t = np.arange(len(m)) / RATE; low = np.zeros(len(m), np.float32)
        for a, z in spoken: low = np.maximum(low, np.clip(np.minimum((t - a + .5) / .4, (z + .9 - t) / .8), 0, 1).astype(np.float32))
        m *= (1 - .6 * low)[:, None]; mix += m
    np.tanh(mix[:int(length * RATE)] * .9).astype(np.float32).tofile(f'{work}/m.f32')
    # one loudness for the whole film: ffmpeg's own second by second one lifts the music and every breath between two words
    told = subprocess.run(['ffmpeg', '-hide_banner', '-f', 'f32le', '-ar', str(RATE), '-ac', '2', '-i', f'{work}/m.f32', '-af', 'ebur128', '-f', 'null', '-'], capture_output=True, text=True).stderr
    heard = [float(w.split()[1]) for w in told.splitlines() if w.strip().startswith('I:')]; lift = min(24, -16 - heard[-1]) if heard and heard[-1] > -60 else 0
    if missing: print('sounds not found:', *sorted(missing)[:6])

    T = lambda t: f'{int(t // 3600)}:{int(t % 3600 // 60):02d}:{t % 60:05.2f}'
    style = lambda n, size, align, side, up: f'Style: {n},Cormorant Garamond,{size},&H00FFFFFF,&H0,&H18301020,&H60200A18,-1,0,0,0,100,100,1,0,1,3.4,2.5,{align},{side},{side},{up},1\n'
    ass = '[Script Info]\nPlayResX: 1920\nPlayResY: 1080\n[V4+ Styles]\nFormat: Name, Fontname, Fontsize, PrimaryColour, SecondaryColour, OutlineColour, BackColour, Bold, Italic, Underline, StrikeOut, ScaleX, ScaleY, Spacing, Angle, BorderStyle, Outline, Shadow, Alignment, MarginL, MarginR, MarginV, Encoding\n'
    ass += style('S', 84, 1, 90, 60) + style('K', 28, 8, 60, 30)
    big = lambda n, size, align, up, gap, ink, italic=0: f'Style: {n},Cormorant Garamond,{size},&H00FFFFFF,&H0,&H{ink}181010,&H60200A18,{0 if italic else -1},{-italic},0,0,100,100,{gap},0,1,{2 if italic else 1.6},{2 if italic else 0},{align},160,160,{up},1\n'
    # of a trailer: C plain words in the middle, L the same low in a picture, T the title, U small under it, W what somebody of the picture says, E the credits of the end
    ass += big('C', 92, 5, 0, 3, '60') + big('L', 88, 2, 165 if wide else 90, 2, '10') + big('T', 270, 5, 0, 46, '60') + big('U', 50, 5, 0, 14, '60') + big('W', 70, 2, 150 if wide else 80, 1, '20', 1) + big('E', 34, 5, 0, 1, 'FF') + big('P', 40, 2, 0, 2, '20') + big('N', 64, 3, 150 if wide else 70, 2, '20') + '[Events]\nFormat: Layer, Start, End, Style, Name, MarginL, MarginR, MarginV, Effect, Text\n'
    say = lambda a, b, st, text: f'Dialogue: 0,{T(a)},{T(b)},{st},,0,0,0,,{{\\fad(350,300)}}{text}\n'
    black = []; SOFT = r'\blur3\bord4\3a&H50&'
    for s, b, e in zip(shots, begin, ends):
        for f, z, words, st in s['more'].get('card', []):
            soft = SOFT if st == 'L' else ''; ass += f'Dialogue: 1,{T(b + f)},{T(b + z)},{st},,0,0,0,,{{\\fad(500,400){soft}}}{words}\n'
        for q in s['more'].get('split', []):  # its name, low in its own part of the picture
            if q.get('name'): x, y = (q['box'][0] + q['box'][2]) * 960, 1080 * (BAND[0] + q['box'][3] * (BAND[1] - BAND[0])) - 16; ass += f'Dialogue: 1,{T(b + q.get("when", 0) + .16)},{T(b + q.get("until", e - b))},P,,0,0,0,,{{\\pos({x:.0f},{y:.0f})\\fad(120,0)}}{q["name"]}\n'
        way = s['more'].get('count')
        if way:  # a tenth of a second each
            ts, vs = zip(*way); steps = [ts[0] + i * .1 for i in range(int((ts[-1] - ts[0]) * 10))]
            for t in steps: ass += f'Dialogue: 0,{T(b + t)},{T(b + t + .1)},N,,0,0,0,,Y {round(float(np.interp(t, ts, vs)))}\n'.replace('Y -', 'Y −')
        talk = s['more'].get('voice', [])
        for i, (t, _, words, file) in enumerate(talk):
            till = min(t + max(1.3, spoken_for(dry(load(f'{ROOT}/{file}'), 1.2)) / RATE), talk[i + 1][0] - .1 if i + 1 < len(talk) else e - b)  # one line at a time
            ass += f'Dialogue: 0,{T(b + t)},{T(b + till)},W,,0,0,0,,{{\\fad(200,250)}}{words}\n'
        # one block: a long line may take two rows, and then the title moves up. Large, for a phone held upright shows a film 6 cm wide
        said = ([r'{\fs118}' + s['title'] + r'{\fs84}'] if s['title'] else []) + ([s['text']] if s['text'] else [])
        if said: ass += say(b + .25, e - .1, 'S', r'\N'.join(said))
        i, o = s['more'].get('fade', (0, 0))
        if i: black.append(f"fade=t=in:st={b:.3f}:d={i}:enable='between(t,{b:.3f},{b + i:.3f})'")
        if o: black.append(f"fade=t=out:st={e - o:.3f}:d={o}:enable='between(t,{e - o:.3f},{e:.3f})'")
    used = open(f'{take}/pack.txt').read() if os.path.exists(f'{take}/pack.txt') else ''
    thanks = ['Fresh Moves by IthanMendoza (CC BY-NC-SA 4.0)'] if 'fm.zip' in used else ['Fresh Animations: Player Extension by FreshLX, Just Expressions by saphire.vt (CC BY-NC-SA 4.0)', 'Better Combat by ZsoltMolnarrr']
    if 'mb3d.zip' in used: thanks.append('Items: MB-3D by mbanders')
    thanks = ('Player: ' + ', '.join(thanks) + '. ' if F.actors else '') + 'Vanilla creatures: Fresh Animations by FreshLX' + ('. Light: Rethinking Voxels by gri573, edited, on Complementary by EminGT' if 'voxels' in used else '')
    if any(s['more'].get('dim') == 'minecraft:overworld' for s in shots): thanks += '. Clouds: Better Clouds by Qendolin'
    if any('Fresh ' in a.get('called', '') for a in F.actors.values()) and 'fm.zip' not in used: thanks += '. Also Fresh Moves by IthanMendoza (CC BY-NC-SA 4.0)'
    if (F.actors or 'voxels' in used) and 'credits' not in F.more: ass += say(max(0, length - 3), length - .1, 'K', thanks)
    open(f'{work}/t.ass', 'w', encoding='utf-8').write(ass); shutil.copytree(f'{ROOT}/film/fonts', f'{work}/fonts')  # ffmpeg's filters can't read a path with a drive in it
    size = f'scale=-2:{height}:flags=lanczos,' if height else ''
    # the frames are full range pictures, and the boxes' black is that of a film: painted on them before this step it would come out dark grey
    bars = f"scale=out_range=tv,format=yuv420p,drawbox=0:0:iw:ih*{BAND[0]}:black:fill,drawbox=0:ih*{BAND[1]}:iw:ih*0.13:black:fill," if wide else ''
    vf = f"fps={fps},{size}{bars}{''.join(b + ',' for b in black)}ass=t.ass:fontsdir=fonts,{'' if loop else f'fade=t=in:d=0.4,fade=t=out:st={length - .6:.3f}:d=0.6,'}format=yuv420p"
    subprocess.run(['ffmpeg', '-v', 'error', '-y', '-f', 'concat', '-safe', '0', '-i', f'{work}/p.txt', '-f', 'f32le', '-ar', str(RATE), '-ac', '2', '-i', f'{work}/m.f32', '-vf', vf, '-af', f'volume={lift:.2f}dB,alimiter=limit=.84:level=0', '-ar', '48000',
                    '-c:v', 'libx264', '-preset', 'medium', '-crf', str(crf), '-c:a', 'aac', '-b:a', '192k', '-movflags', '+faststart', '-t', f'{length:.3f}', f'{work}/whole.mp4' if loop else os.path.abspath(out)], check=True, cwd=work)
    if loop:  # the first moments come in over the last ones, and the film begins after them
        d = min(.8, length / 4)
        subprocess.run(['ffmpeg', '-v', 'error', '-y', '-i', f'{work}/whole.mp4', '-filter_complex', f'[0:v]split[p][q];[p]trim=start={d},setpts=PTS-STARTPTS[a];[q]trim=end={d},setpts=PTS-STARTPTS[b];[a][b]xfade=duration={d}:offset={length - 2 * d:.3f}[v];'
                        f'[0:a]asplit[m][n];[m]atrim=start={d},asetpts=PTS-STARTPTS[x];[n]atrim=end={d},asetpts=PTS-STARTPTS[y];[x][y]acrossfade=d={d}[w]', '-map', '[v]', '-map', '[w]',
                        '-c:v', 'libx264', '-preset', 'medium', '-crf', str(crf), '-pix_fmt', 'yuv420p', '-c:a', 'aac', '-b:a', '160k', '-movflags', '+faststart', os.path.abspath(out)], check=True)
        length -= d
    print(out, f'{length:.1f} s, {len(shots)} shots,', os.path.getsize(out) // 1024, 'KB')
