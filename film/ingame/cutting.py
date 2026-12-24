"""Joins a take's shots into a film (stage.py cut): the game's own sounds where and when they played, music, a bed of air, titles and credits.
In a film: music='grove_grown_thick' (a file of assets/endoverhaul/sounds/music), bed='ambient/domain/loop'; a shot's title, text, and in its {more}:
keep=2.6 (only the take's first seconds), fade=(in, out) seconds, slow=2 (half speed), sound=[(time, 'endoverhaul:sounds/...ogg', loudness)], quiet=1 (without the game's sounds)."""
import csv, glob, json, math, os, shutil, subprocess, tempfile, zipfile
import numpy as np
import acting

HERE = os.path.dirname(os.path.abspath(__file__)); ROOT = f'{HERE}/../..'; RATE = 48000
ASSETS = os.environ.get('ASSETS', os.path.expanduser('~/.gradle/caches/neoformruntime/assets'))
# the game's own noises that only say "a scene is being set up"
SKIP = ('/music/', 'empty', 'armor/equip', 'entity.item.pickup')


def index():
    return {k: v['hash'] for f in glob.glob(f'{ASSETS}/indexes/*.json') for k, v in json.load(open(f))['objects'].items()}


def cut(F, take, out, crf=18, height=None, music=1.0, only=None, wide=0, loop=0):
    idx = index(); work = tempfile.mkdtemp(); shots = [s for s in F.list if (not only or s['name'] in only.split(',')) and glob.glob(f'{take}/{s["name"]}/s*.jpg')]
    lost = [s['name'] for s in F.list if s not in shots]
    if lost and not only: print('without the shots not filmed yet:', ', '.join(lost))
    fps = None; begin, length, pics = [], 0.0, []
    for s in shots:
        p = sorted(glob.glob(f'{take}/{s["name"]}/s*.jpg')); each = s['dur'] * float(s['more'].get('slow', 1)) / len(p)
        fps = fps or round(len(p) / s['dur']); p = p[:round(len(p) * s['more'].get('keep', s['dur']) / s['dur'])]; begin.append(length); pics += [(q, each) for q in p]; length += each * len(p)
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

    missing = set()
    for s, b, e in zip(shots, begin, ends):
        d = f'{take}/{s["name"]}'; t0 = json.load(open(f'{d}/shot.json'))['t'][0]; slow = float(s['more'].get('slow', 1))
        rows = [] if s['more'].get('quiet') else list(csv.reader(open(f'{d}/sounds.tsv'), delimiter='\t'))
        for t, path, vol, pitch, rel, reach, x, y, z, ex, ey, ez, lx, lz, name in rows:
            t = (float(t) - t0) * slow
            if t < -.05 or t >= e - b or any(k in path or k in name for k in SKIP): continue
            file = where(path)
            if not file or not os.path.exists(file): missing.add(path); continue
            vol, pitch = float(vol), min(2, max(.5, float(pitch))); gain, pan = min(vol, 1), 0
            if rel != 'true':
                v = [float(a) - float(c) for a, c in zip((x, y, z), (ex, ey, ez))]; lx, lz = float(lx), float(lz)
                # a close shot hears what it shows: a camera with a long lens stands far off
                gain *= max(.15 if math.dist(v, (0, 0, 0)) < 24 else 0, 1 - math.dist(v, (0, 0, 0)) / (float(reach) * max(vol, 1))); h = math.hypot(lx, lz) * math.hypot(v[0], v[2])
                if h > .01: pan = .6 * (lx * v[2] - lz * v[0]) / h
            if (path, pitch) not in cache: cache[path, pitch] = load(file, pitch)
            lay(b + t, cache[path, pitch], gain * math.sqrt((1 - pan) / 2) * 1.3, gain * math.sqrt((1 + pan) / 2) * 1.3, e)
        for t, path, g in s['more'].get('sound', []): lay(b + t, load(where(path)), g, g, length)
        for said in s['more'].get('says', {}).values():
            for t, what, *_ in said:
                if what in acting.lines(): x = load(f'{acting.VOICES}/{what}.mp3'); x = x * (.16 / max(.01, float(np.sqrt((x[np.abs(x) > .02] ** 2).mean())))); lay(b + t, x, 1, 1, length)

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
    if F.bed: mix += under(where(f'endoverhaul:sounds/{F.bed}.ogg'), .35)
    if F.music and music:
        m = under(where(f'endoverhaul:sounds/music/{F.music}.ogg'), .7 * music, skip=F.more.get('musicfrom', 0))
        # the music gives way while something is heard
        k = RATE // 20; n = len(mix) // k; loud = np.sqrt((mix[:n * k].mean(1).reshape(n, k) ** 2).mean(1)); loud = np.convolve(loud, np.ones(9) / 9, 'same')
        m *= np.interp(np.arange(len(m)), np.arange(n) * k, 1 - .5 * np.clip(loud / .08, 0, 1)).astype(np.float32)[:, None]; mix += m
    np.tanh(mix[:int(length * RATE)] * .9).astype(np.float32).tofile(f'{work}/m.f32')
    if missing: print('sounds not found:', *sorted(missing)[:6])

    T = lambda t: f'{int(t // 3600)}:{int(t % 3600 // 60):02d}:{t % 60:05.2f}'
    style = lambda n, size, align, side, up: f'Style: {n},Cormorant Garamond,{size},&H00FFFFFF,&H0,&H18301020,&H60200A18,-1,0,0,0,100,100,1,0,1,3.4,2.5,{align},{side},{side},{up},1\n'
    ass = '[Script Info]\nPlayResX: 1920\nPlayResY: 1080\n[V4+ Styles]\nFormat: Name, Fontname, Fontsize, PrimaryColour, SecondaryColour, OutlineColour, BackColour, Bold, Italic, Underline, StrikeOut, ScaleX, ScaleY, Spacing, Angle, BorderStyle, Outline, Shadow, Alignment, MarginL, MarginR, MarginV, Encoding\n'
    ass += style('S', 84, 1, 90, 60) + style('K', 28, 8, 60, 30) + '[Events]\nFormat: Layer, Start, End, Style, Name, MarginL, MarginR, MarginV, Effect, Text\n'
    say = lambda a, b, st, text: f'Dialogue: 0,{T(a)},{T(b)},{st},,0,0,0,,{{\\fad(350,300)}}{text}\n'
    black = []
    for s, b, e in zip(shots, begin, ends):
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
    if any(s['more'].get('dim') == 'minecraft:overworld' for s in F.shots): thanks += '. Clouds: Better Clouds by Qendolin'
    if any('Fresh ' in a.get('called', '') for a in F.actors.values()) and 'fm.zip' not in used: thanks += '. Also Fresh Moves by IthanMendoza (CC BY-NC-SA 4.0)'
    if F.actors or 'voxels' in used: ass += say(max(0, length - 3), length - .1, 'K', thanks)
    open(f'{work}/t.ass', 'w', encoding='utf-8').write(ass); shutil.copytree(f'{ROOT}/film/fonts', f'{work}/fonts')  # ffmpeg's filters can't read a path with a drive in it
    size = f'scale=-2:{height}:flags=lanczos,' if height else ''
    bars = "drawbox=0:0:iw:ih*0.118:black:fill,drawbox=0:ih*0.882:iw:ih*0.118:black:fill," if wide else ''
    vf = f"fps={fps},{size}{bars}{''.join(b + ',' for b in black)}ass=t.ass:fontsdir=fonts,{'' if loop else f'fade=t=in:d=0.4,fade=t=out:st={length - .6:.3f}:d=0.6,'}format=yuv420p"
    subprocess.run(['ffmpeg', '-v', 'error', '-y', '-f', 'concat', '-safe', '0', '-i', f'{work}/p.txt', '-f', 'f32le', '-ar', str(RATE), '-ac', '2', '-i', f'{work}/m.f32', '-vf', vf, '-af', 'loudnorm=I=-16:TP=-1.5', '-ar', '48000',
                    '-c:v', 'libx264', '-preset', 'medium', '-crf', str(crf), '-c:a', 'aac', '-b:a', '192k', '-movflags', '+faststart', '-t', f'{length:.3f}', f'{work}/whole.mp4' if loop else os.path.abspath(out)], check=True, cwd=work)
    if loop:  # the first moments come in over the last ones, and the film begins after them
        d = min(.8, length / 4)
        subprocess.run(['ffmpeg', '-v', 'error', '-y', '-i', f'{work}/whole.mp4', '-filter_complex', f'[0:v]split[p][q];[p]trim=start={d},setpts=PTS-STARTPTS[a];[q]trim=end={d},setpts=PTS-STARTPTS[b];[a][b]xfade=duration={d}:offset={length - 2 * d:.3f}[v];'
                        f'[0:a]asplit[m][n];[m]atrim=start={d},asetpts=PTS-STARTPTS[x];[n]atrim=end={d},asetpts=PTS-STARTPTS[y];[x][y]acrossfade=d={d}[w]', '-map', '[v]', '-map', '[w]',
                        '-c:v', 'libx264', '-preset', 'medium', '-crf', str(crf), '-pix_fmt', 'yuv420p', '-c:a', 'aac', '-b:a', '160k', '-movflags', '+faststart', os.path.abspath(out)], check=True)
        length -= d
    print(out, f'{length:.1f} s, {len(shots)} shots,', os.path.getsize(out) // 1024, 'KB')
