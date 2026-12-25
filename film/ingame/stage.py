#!/usr/bin/env python3
"""The in-game film stage. It stays open, so a new take costs only its own pictures, and it keeps the shots that did not change.

  python3 film/ingame/stage.py open [iris]      starts the game on the stage (once; about two minutes). "iris": with shader packs; "flat": items without our 3D pack
  python3 film/ingame/stage.py draft FILM [shot ...]   a few small pictures a shot, a sheet of them and a list of faults
  python3 film/ingame/stage.py take FILM [shot ...]    the real pictures, only of shots that changed since the last take
  python3 film/ingame/stage.py cut FILM [OUT.mp4]      joins them with the game's own sounds, music and titles (draft=1: the draft's; loop=1: its end runs into its start)
  python3 film/ingame/stage.py find NAME ...            where the nearest biome or structure of that name is (any part of the name)
  python3 film/ingame/stage.py ask "COMMAND"            runs a command in the End and prints what the game says
  python3 film/ingame/stage.py close

FILM is a file in film/ingame/films/ (studio.py tells how to write one). Settings as key=value: samples=8 width=1280 height=720 fps=24 pack=NAME.zip aperture=.05.
It needs a smoke world (./gradlew runSmokeTest -PsmokeOnly=benchmark) for its first opening, and a skin at run-film/film/traveler.png."""
import csv, glob, hashlib, importlib.util, json, math, os, re, shutil, signal, subprocess, sys, time

HERE = os.path.dirname(os.path.abspath(__file__)); ROOT = os.path.abspath(f'{HERE}/../..'); RUN = f'{ROOT}/run-film'; DIR = f'{RUN}/film'
sys.path[:0] = [HERE, f"{HERE}/films"]
LOG = f'{RUN}/stage.log'
DRAFT = dict(width=640, height=360, samples=1, fps=4)


def film(name):
    path = name if os.path.exists(name) else f'{HERE}/films/{name}.py'
    spec = importlib.util.spec_from_file_location('film_' + os.path.basename(path)[:-3], path)
    m = importlib.util.module_from_spec(spec); spec.loader.exec_module(m)
    return m.F


def alive(pid):
    if os.name == 'nt': return str(pid) in subprocess.run(['tasklist', '/FI', f'PID eq {pid}', '/NH'], capture_output=True, text=True).stdout.split()
    try: os.kill(pid, 0); return True
    except OSError: return False


def is_open():
    """The game writes its process number when it is ready, and touches that file as long as it runs."""
    pid = f'{DIR}/game.pid'
    try: return time.time() - os.path.getmtime(pid) < 180 and alive(int(open(pid).read()))
    except (OSError, ValueError): return False


def tail(what, lines=25):
    return '\n'.join(l for l in open(LOG, errors='replace').read().split('\n') if what in l)[-4000:] if what else ''.join(open(LOG, errors='replace').readlines()[-lines:])


def open_stage(iris, flat=False):
    if is_open(): print('open already'); return
    for d in ('saves', 'film', 'resourcepacks', 'shaderpacks', 'config'): os.makedirs(f'{RUN}/{d}', exist_ok=True)
    if not os.path.exists(f'{RUN}/saves/film'): new_world()
    if not os.path.exists(f'{DIR}/traveler.png'): sys.exit('no skin at run-film/film/traveler.png')
    try:
        from skin import deepen; from face import ready; from PIL import Image
        skins = {'traveler': f'{DIR}/traveler.png', **{os.path.basename(p)[:-4]: p for p in glob.glob(f'{os.environ.get("FRESH_DIR", "/tmp/packs")}/mc/assets/minecraft/textures/entity/player/slim/*.png')},
                 **{os.path.basename(p)[:-4] + '-wide': p for p in glob.glob(f'{os.environ.get("FRESH_DIR", "/tmp/packs")}/mc/assets/minecraft/textures/entity/player/wide/*.png')}}
        for name, src in skins.items():  # the traveler, and the game's own nine people (skin='ari-deep.png')
            deep = deepen(Image.open(src)); deep.save(f'{DIR}/{name}-deep.png'); ready(deep, f'{DIR}/{name}')
    except ImportError:
        print('no Pillow here: the skin stays flat'); shutil.copy(f'{DIR}/traveler.png', f'{DIR}/traveler-deep.png')
    packs = []
    for short, name in (('fa', 'fresh-animations.zip'), *[(p, f'{p}.zip') for p in os.environ.get('PLAYER', 'fape,fapeje').split(',')], *[(p, f'{p}.zip') for p in ([] if flat else os.environ.get('ITEMS', 'mb3d').split(','))]):
        src = f'{os.environ.get("FRESH_DIR", "/tmp/packs")}/{short}.zip'
        if os.path.exists(src): shutil.copy(src, f'{RUN}/resourcepacks/{name}'); packs.append(f'file/{name}')
    for p in ['fa', *os.environ.get('PLAYER', 'fape,fapeje').split(','), *([] if flat else os.environ.get('ITEMS', 'mb3d').split(','))]:
        if not os.path.exists(f'{os.environ.get("FRESH_DIR", "/tmp/packs")}/{p}.zip'): print(f'no {p}.zip: run film/fresh-fetch.sh first (animations and 3D items)')
    shutil.copytree(f'{ROOT}/film/ingame/items', f'{RUN}/resourcepacks/stage-items', dirs_exist_ok=True)  # ours, over the item pack: a lantern hangs from the hand
    # Fresh Moves beside the pack above, for actors whose game name begins with "Fresh" (F.player(..., moves='fm')); made here from the pack on this computer, never passed on
    fm = f'{os.environ.get("FRESH_DIR", "/tmp/packs")}/fm/assets/minecraft/optifine/cem'; mix = f'{RUN}/resourcepacks/stage-moves'
    if os.path.exists(fm) and 'fm' not in os.environ.get('PLAYER', ''):
        cem = f'{mix}/assets/minecraft/emf/cem'; os.makedirs(cem, exist_ok=True)
        for kind in ('player', 'player_slim'):
            shutil.copy(f'{fm}/{kind}.jem', f'{cem}/{kind}2.jem')
            with open(f'{cem}/{kind}.properties', 'w') as f: f.write('models.1=2\nname.1=pattern:Fresh*\n')
        with open(f'{mix}/pack.mcmeta', 'w') as f: json.dump(dict(pack=dict(pack_format=34, description='two ways to move')), f)
        packs.append('file/stage-moves')
    packs = ['vanilla', 'mod_resources', *packs] + ([] if flat else ['file/stage-items', 'mod/endoverhaul:resourcepacks/endoverhaul3d'])
    with open(f'{RUN}/options.txt', 'w') as f:
        f.write('onboardAccessibility:false\ntutorialStep:none\nskipMultiplayerWarning:true\nnarrator:0\nrenderDistance:9\nsimulationDistance:6\nmaxFps:260\nfov:0.0\npauseOnLostFocus:false\nshowAutosaveIndicator:false\nguiScale:1\n'
                f'mipmapLevels:0\nentityShadows:true\nresourcePacks:{json.dumps(packs)}\n')
    with open(f'{DIR}/player.txt', 'w') as f: f.write(' '.join(packs))
    # Better Clouds would send what computer this is, and ask to report faults; and by itself its clouds are all but lost in Rethinking Voxels' bright sky. They stand still, so that a draft and a take have the same ones
    with open(f'{RUN}/config/betterclouds-v1.json', 'w') as f:
        json.dump(dict(lastTelemetryVersion=3, issueReportEnabled=False, gpuIncompatibleMessageEnabled=False, cloudsDisabledMessageEnabled=False, selectedPreset=0, travelSpeed=0, yOffset=-24,
                       presets=[dict(title='Film', key=None, editable=True, gamma=1.5, day_brightness=2.4, saturation=.75, opacity=.75)]), f)
    with open(f'{RUN}/config/aileron.json', 'w') as f: json.dump(dict(doCameraRoll=True, cameraRollScale=2.0, cameraRollSpeed=.1), f)  # its lean at twice the usual, for a film
    with open(f'{RUN}/config/iris.properties', 'w') as f: f.write('enableShaders=false\n')
    for old in ('next.json', 'game.pid', 'close', 'ask.txt'):
        if os.path.exists(f'{DIR}/{old}'): os.remove(f'{DIR}/{old}')
    args = [f'{ROOT}/gradlew' + ('.bat' if os.name == 'nt' else ''), 'runFilmClient', '-PwithDirector', '-PfilmStay', '-PwithEmf', '-PwithFilmPacks', '--console=plain'] + (['-PwithIris'] if iris else []) + (['-PwithAileron'] if os.environ.get('AILERON') else [])  # for shots with pilot=
    if os.name != 'nt' and not os.environ.get('DISPLAY'): args = ['xvfb-run', '-a', '-s', '-screen 0 1920x1080x24'] + args
    p = subprocess.Popen(args, cwd=ROOT, stdout=open(LOG, 'w'), stderr=subprocess.STDOUT, start_new_session=True, env=dict(os.environ, ALSOFT_DRIVERS='null'))
    t = time.time()
    while not os.path.exists(f'{DIR}/game.pid'):
        if p.poll() is not None or 'LockException' in open(LOG, errors='replace').read() or time.time() - t > float(os.environ.get('LIMIT', 540)): sys.exit('it did not open:\n' + tail(None))
        time.sleep(1)
    print(f'open after {time.time() - t:.0f} s')


def close():
    if not is_open(): print('not open'); return
    open(f'{DIR}/close', 'w').close(); t = time.time()  # the game goes by itself
    while is_open() and time.time() - t < 60: time.sleep(.5)
    print('closed' if not is_open() else 'it does not answer: process ' + open(f'{DIR}/game.pid').read())


def ask(command, limit=240):
    if not command.strip(): sys.exit('ask what?')
    if not is_open(): sys.exit('the stage is not open')
    if os.path.exists(f'{DIR}/answer.txt'): os.remove(f'{DIR}/answer.txt')
    with open(f'{DIR}/ask.tmp', 'w') as f: number = str(time.time_ns()); f.write(f'{number}\n{command}')
    os.replace(f'{DIR}/ask.tmp', f'{DIR}/ask.txt'); t = time.time()
    while True:
        if os.path.exists(f'{DIR}/answer.txt'):
            said, _, text = open(f'{DIR}/answer.txt').read().partition('\n')
            if said == number: return text.strip()
        if time.time() - t > limit: sys.exit('no answer: is it filming, or still making land?')
        time.sleep(.3)


def find(name):
    data = f'{ROOT}/src/main/resources/data/endoverhaul/worldgen'; hits = 0
    for kind in ('biome', 'structure'):
        for f in sorted(glob.glob(f'{data}/{kind}/**/*.json', recursive=True)):
            i = os.path.relpath(f, f'{data}/{kind}').replace(os.sep, '/')[:-5]
            if name in i: 
                hits += 1; said = ask(f'locate {kind} endoverhaul:{i}'); at = re.search(r'\[(-?\d+), (\S+), (-?\d+)\]', said)
                if not at: print(f'{kind} {i}:', said); continue
                x, y, z = at.groups()
                if kind == 'biome':
                    spot = ask(f'ground {x} {y} {z}').split()
                    print(f'biome {i}:', f'at=[{", ".join(spot)}] stands on open ground' if len(spot) == 3 and '(' not in spot[0] else f'at=[{x}, {y}, {z}], no open ground near it')
                else: print(f'structure {i}: x {x} z {z}, floors there at y', ask(f'ground {x} {z}'))
    if not hits: print('no biome or structure with', name, 'in its name')


def rows(path):
    return [l.split('\t') for l in open(path).read().split('\n') if l] if os.path.exists(path) else []


def new_world():
    shutil.copytree(f'{ROOT}/run-smoke/world', f'{RUN}/saves/film')
    with open(f'{RUN}/saves/film/made.txt', 'w') as f: f.write(str(time.time()))  # another world is another picture: part of every seal


def shoot(F, kind, only, settings):
    """Films the shots that are new or changed; returns the take's folder and the shots filmed."""
    take = f'{DIR}/takes/{F.name}-{kind}'; os.makedirs(take, exist_ok=True)
    seals = json.load(open(f'{take}/seals.json')) if os.path.exists(f'{take}/seals.json') else {}
    names = [s['name'] for s in F.list]
    if len(set(names)) != len(names): sys.exit('two shots with one name')
    # the light pack belongs to the picture too
    look = b''.join(open(f, 'rb').read() for f in sorted(glob.glob(f'{HERE}/pack/shaders/**/*.*', recursive=True))) if settings.get('pack', F.pack) == 'endfilm' else open(f'{RUN}/shaderpacks/{settings.get("pack", F.pack)}/recipe.txt', 'rb').read() if settings.get('pack', F.pack).startswith('voxels-') else b''
    if os.path.exists(f'{RUN}/saves/film/made.txt'): look += open(f'{RUN}/saves/film/made.txt', 'rb').read()
    seal = {n: hashlib.md5(look + json.dumps({k: v for k, v in F.scene(only=[n], alone=True, **settings).items()}, sort_keys=True).encode()).hexdigest() for n in names}
    todo = [n for n in names if (n in only if only else seals.get(n) != seal[n])]
    follows = {s['name']: s['more']['after'] for s in F.list if 'after' in s['more']}
    while more := [n for n in names if n not in todo and (follows.get(n) in todo or any(follows.get(m) == n for m in todo))]: todo = [n for n in names if n in todo + more]
    if not todo: return take, []
    if settings.get('fps', 1) < 1: sys.exit('at least 1 fps')
    if not is_open(): sys.exit('the stage is not open: python3 film/ingame/stage.py open')
    for a in [*([F.first] if F.first else []), *F.asks]:
        said = ask(a); print(f'{a}: {said}')
        if 'none within' in said or 'not understood' in said: sys.exit('no film without that')
    shutil.copytree(f'{HERE}/pack', f'{RUN}/shaderpacks/endfilm', dirs_exist_ok=True)
    mine = f'out-{os.getpid()}-{time.time():.0f}'; out = f'{DIR}/{mine}'  # each run its own: another one may still be filming
    scene = F.scene(only=todo, out=f'film/{mine}', **settings)
    t = time.time(); limit = float(os.environ.get('LIMIT', 3000))
    while os.path.exists(f'{DIR}/next.json'):
        if not is_open() or time.time() - t > limit: sys.exit('the stage does not take a new scene')
        time.sleep(.3)
    with open(f'{DIR}/{mine}.tmp', 'w') as f: json.dump(scene, f)
    os.replace(f'{DIR}/{mine}.tmp', f'{DIR}/next.json')
    while not os.path.exists(f'{out}/DONE.txt'):
        if os.path.exists(f'{out}/FAILED.txt'): sys.exit('FAILED\n' + open(f'{out}/FAILED.txt').read()[:1800])
        if not is_open() or time.time() - t > limit: sys.exit('the stage stopped:\n' + tail(None))
        time.sleep(.3)
    wrong = [l for l in tail('FILM').split('\n') if 'WARN' in l or 'ERROR' in l]
    num = {n: i for i, n in enumerate(names)}
    # shots are kept by name, numbers may move
    for n in todo:
        d = f'{take}/{n}'; shutil.rmtree(d, ignore_errors=True); os.makedirs(d)
        for p in glob.glob(f'{out}/s{num[n]:02d}_*.jpg'): shutil.move(p, d)
        for table in ('marks', 'sounds'):
            with open(f'{d}/{table}.tsv', 'w') as f: f.writelines('\t'.join(r[1:]) + '\n' for r in rows(f'{out}/{table}.tsv') if r[0] == str(num[n]))
        json.dump(next(s for s in scene['shots'] if s['name'] == n), open(f'{d}/shot.json', 'w'))
        got, due = len(glob.glob(f'{d}/s*.jpg')), next(s for s in F.list if s['name'] == n)['dur'] * scene['fps']
        if abs(got - due) < 2: seals[n] = seal[n]
        else: seals.pop(n, None); print(f'{n}: {got} pictures instead of {due:.0f}, it will be filmed again')
    with open(f'{take}/seals.json', 'w') as f: json.dump(seals, f)
    with open(f'{take}/pack.txt', 'w') as f: f.write(scene['pack'] + ' ' + (open(f'{DIR}/player.txt').read() if os.path.exists(f'{DIR}/player.txt') else ''))
    shutil.rmtree(out, ignore_errors=True)
    print(f'{len(todo)} shots in {time.time() - t:.0f} s' + (f' ({", ".join(todo)})' if len(todo) < len(names) else ''))
    for w in sorted(set(wrong))[-4:]: print('  game:', w[-220:])
    return take, todo


# ---- what is wrong with a shot, told from its marks and its pictures

def carried(s, who, t): return any(b <= t <= e for b, e in s['more'].get('carried', {}).get(who, []))


def runs(way):
    """What one actor's marks say, cut where they are missing (out of the picture, carried): no speed is told across a gap."""
    out = []
    for q in way:
        if not out or q[0] - out[-1][-1][0] > .4: out.append([])
        out[-1].append(q)
    return out


def on_air(F, d, s):
    """What nobody can do, however the shot was meant: a player who stays level for over half a second with nothing underfoot (overhead, if they hang head-down).
    From the marks, so from the land it was filmed in: a place found in another world is told too. [(who, from, to)], in the shot's seconds."""
    if not os.path.exists(f'{d}/shot.json'): return []
    t0, got, way = json.load(open(f'{d}/shot.json'))['t'][0], [], {}
    soft = [w[0] for w in s['does'] if len(w) == 4 and w[2] == 'jump']  # by a Drift Crystal one all but hangs at the top of a jump
    for m in rows(f'{d}/marks.tsv'):
        if m[0] == 'camera' or m[3] == 'gone': continue
        a = F.actors.get(m[2], {})
        if m[2] not in s['walk'] or not seen(m) or carried(s, m[2], float(m[1]) - t0): continue  # waits far off, or is out of the picture
        if a.get('type') == 'player' and not {'glide', 'swim', 'ride'} & set(a): way.setdefault(m[2], []).append((float(m[1]) - t0, float(m[9]), float(m[11].split()[1])))
    for who, all in way.items():
        for w in runs(all):
            since = None
            for i in range(len(w) + 1):
                j = i
                while j and (i == len(w) or w[i][0] - w[j][0] < .2): j -= 1  # its speed over a fifth of a second: the heights are told to a tenth of a block
                level = 0 < i < len(w) and min(q[1] for q in w[j:i + 1]) > .45 and abs(w[i][2] - w[j][2]) < 1 * (w[i][0] - w[j][0]) + .05 and w[i][2] > -100 and not any(0 < w[i][0] - k < 2 for k in soft)
                if level: since = w[j][0] if since is None else since
                elif since is not None:
                    if w[i - 1][0] - since > .55: got.append((who, since, w[i - 1][0]))
                    since = None
    return got


def seen(m): return float(m[5]) >= 0 and float(m[3]) <= 1 and float(m[6]) >= 0 and float(m[4]) <= 1


def backwards(F, d, s):
    """Who goes tail first for over half a second: [(who, from, to)]. A player may step back, so for one only a run counts; carried= says that it is meant."""
    if not os.path.exists(f'{d}/shot.json'): return []
    t0, way, got = json.load(open(f'{d}/shot.json'))['t'][0], {}, []
    for m in rows(f'{d}/marks.tsv'):
        if m[0] == 'camera' or m[2] in ('camera', 'place') or m[3] == 'gone' or len(m) < 13 or not seen(m) or carried(s, m[2], float(m[1]) - t0): continue
        x, _, z = map(float, m[11].split()); way.setdefault(m[2], []).append((float(m[1]) - t0, x, z, float(m[12])))
    for who, all in way.items():
        fast = 3.5 if F.actors.get(who, {}).get('type') == 'player' else 1.5
        for w in runs(all):
            since, j = None, 0
            for i in range(1, len(w) + 1):
                wrong = False
                if i < len(w):
                    while w[i][0] - w[j + 1][0] >= .3: j += 1
                    dt, x, z = w[i][0] - w[j][0], w[i][1] - w[j][1], w[i][2] - w[j][2]
                    wrong = math.hypot(x, z) > fast * dt and abs((math.degrees(math.atan2(z, x)) - 90 - w[i][3] + 180) % 360 - 180) > 115
                if wrong: since = w[j][0] if since is None else since
                elif since is not None:
                    if w[i - 1][0] - since > .6: got.append((who, since, w[i - 1][0]))
                    since = None
    return got


def faults(F, take, name):
    import numpy as np
    from PIL import Image
    s = next(s for s in F.list if s['name'] == name); d = f'{take}/{name}'; found = []; first = {}
    pics = sorted(glob.glob(f'{d}/s*.jpg'))
    if not pics: return ['no pictures'], ''
    marks = rows(f'{d}/marks.tsv'); cam = next((m[1] for m in marks if m[0] == 'camera'), ''); marks = [m for m in marks if m[0] != 'camera']
    on = {**s['walk'], **s['more'].get('fly', {})}; away = {a for a, d in F.actors.items() if a not in on and d.get('ride') not in on and a not in s['see']}  # who isn't in this shot can't be missing from it
    stuck = {m[0]: m for m in marks if m[3] != 'gone' and m[10] == 'true'}; every = {m[0] for m in marks}  # told by any mark, also of who isn't in this shot
    marks = [m for m in marks if m[2] not in away]
    t0 = json.load(open(f'{d}/shot.json'))['t'][0]; img = {}
    grab = lambda i: img.setdefault(i, np.asarray(Image.open(pics[min(i, len(pics) - 1)]).convert('L').resize((480, 270)), np.uint8))
    tally = {}
    def say(what, m): tally.setdefault((what, m[2]), []).append(float(m[1]) - t0)
    for m in marks:
        if m[3] == 'gone': say('is not there', m); continue
        x0, y0, x1, y1, seen, face, feet = map(float, m[3:10]); g = grab(int(m[0]))
        lead = m[2] == marks[0][2]
        if x1 < 0 or x0 > 1 or y1 < 0 or y0 > 1: say('out of the picture', m); continue
        if seen < .7: say('hidden by blocks', m)
        if min(x0, 1 - x1) < 0 or min(y0, 1 - y1) < -.03: say('cut off by the edge', m)
        if y1 - y0 < .12 and s['size'] != 'wide': say('small in the picture', m)
        if lead and abs(face) > 115 and s['size'] in ('medium', 'close'): say('turned away', m)
        if m[2] not in s['air'] and m[2] != 'place':
            if feet > .3: say(f'off the ground', m)
            if feet < -.15: say('sunk in the ground', m)
        a, b, c, e = [int(max(0, min(1, v)) * k) for v, k in ((x0, 480), (y0, 270), (x1, 480), (y1, 270))]
        if m[2] != 'place' and c - a > 4 and e - b > 4:
            on = g[b:e, a + (c - a) // 4:c - (c - a) // 4]; w = (c - a) // 2 + 6
            by = np.concatenate([g[b:e, max(0, a - w):a].ravel(), g[b:e, c:c + w].ravel()])
            if on.size and on.mean() < 26: say('too dark to read', m)
            elif by.size and abs(float(on.mean()) - float(by.mean())) < 9 and on.std() < 22: say('melts into what is behind', m)
            if (s['title'] or s['text']) and a < 480 * .5 and c > 480 * .06 and e > 270 * .86 and b > 270 * .55: say('under the title', m)
    for who, a, b in on_air(F, d, s): found.append(f'!! {who} WALKS ON AIR ({a:.1f} to {b:.1f} s): reel.py will not cut it')
    for who, a, b in backwards(F, d, s): found.append(f'!! {who} GOES BACKWARDS ({a:.1f} to {b:.1f} s): reel.py will not cut it')
    n = max(1, len({m[0] for m in marks}))
    for (what, who), ts in tally.items():
        if len(ts) / n >= .2 or what in ('is not there',) and len(ts) > 1: found.append(f'{who} {what}' + (f' ({ts[0]:.1f} to {ts[-1]:.1f} s)' if len(ts) < n else ''))
    if len(stuck) >= .2 * max(1, len(every)) and stuck: found.append('camera inside a block' + (f' (from {float(next(iter(stuck.values()))[1]) - t0:.1f} s)' if len(stuck) < len(every) else ''))
    k = [grab(i) for i in range(0, len(pics), max(1, len(pics) // 8))]
    lum = float(np.mean([p.mean() for p in k]))
    if lum < 22: found.append(f'very dark overall ({lum:.0f} of 255)')
    if max(float((p > 238).mean()) for p in k) > .1: found.append('burnt out')
    if len(k) > 2 and max(float(np.abs(a.astype(np.int16) - b).mean()) for a, b in zip(k, k[1:])) < .6: found.append('nothing moves')
    return found, cam


def sheet(F, take, names, out):
    from PIL import Image, ImageDraw
    W, H, per = 384, 216, 3
    cols = 2 if len(names) > 3 else 1; lines = -(-len(names) // cols)
    im = Image.new('RGB', (cols * per * W, lines * (H + 14)), (16, 16, 20)); d = ImageDraw.Draw(im)
    for i, n in enumerate(names):
        pics = sorted(glob.glob(f'{take}/{n}/s*.jpg')); x, y = i % cols * per * W, i // cols * (H + 14)
        for j in range(per):
            if pics: im.paste(Image.open(pics[round((len(pics) - 1) * (.08 + .42 * j))]).convert('RGB').resize((W - 2, H)), (x + j * W, y + 14))
        d.text((x + 4, y + 1), n, fill=(255, 255, 255))
    im.save(out, quality=86)


def look(F, take, names):
    try: import numpy, PIL
    except ImportError: print('no numpy or Pillow here: faults and the sheet are left out'); return
    for n in names:
        bad, cam = faults(F, take, n)
        print(f'{n}: ' + ('; '.join(bad) if bad else 'ok') + (f'   [{cam}]' if cam else ''))
    if names: sheet(F, take, names, f'{take}/sheet.jpg'); print('sheet:', f'{take}/sheet.jpg')


if __name__ == '__main__':
    args = [a for a in sys.argv[1:] if '=' not in a]
    opts = {k: json.loads(v if v[0] != '.' else '0' + v) if v[0] in '.0123456789[-' else v for k, v in (a.split('=', 1) for a in sys.argv[1:] if '=' in a)}
    if not args: sys.exit(__doc__)
    if args[0] == 'open': open_stage('iris' in args, 'flat' in args)
    elif args[0] == 'close': close()
    elif args[0] == 'ask': print(ask(' '.join(args[1:])))
    elif args[0] == 'find':
        for n in args[1:]: find(n)
    elif args[0] in ('draft', 'take'):
        F = film(args[1]); kind = args[0]
        take, done = shoot(F, kind, args[2:], dict(DRAFT, **opts) if kind == 'draft' else opts)
        look(F, take, done)
    elif args[0] == 'cut':
        import cutting
        F = film(args[1]); kind = 'draft' if opts.pop('draft', 0) else 'take'
        cutting.cut(F, f'{DIR}/takes/{F.name}-{kind}', args[2] if len(args) > 2 else f'{DIR}/{F.name}.mp4', **opts)
    else: sys.exit(__doc__)
