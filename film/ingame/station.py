#!/usr/bin/env python3
"""The stage on a computer with a graphics card, all in one go: python film/ingame/station.py FILM[:LOOK] ... [samples=8] [pack=voxels-film] [world=new|copy] [overlay=FOLDER] [give=cut|take|none]
Needs Python 3, git, JAVA_HOME at a JDK 21 and the skin at run-film/film/traveler.png. It makes the world, fetches the player's animations and the
free shader packs (Rethinking Voxels made ready by voxels.py), opens the game, films, closes it, and packs each film's pictures, sounds and times into
station-out/FILM.tar.0, .1 ... of at most 380 MB (put together: cat FILM.tar.*; unpack in run-film/film/takes; then stage.py cut). world=new makes a fresh world from this code first, and keeps the old one beside it.
world=copy films in a fresh copy of the world made last, for films that change the land. overlay=FOLDER lays pieces of an older world into it (overlay.py). give=none leaves the pictures in run-film/film/takes. give=cut (needs ffmpeg and numpy) hands over the finished film
station-out/FILM.mp4 and a sheet of its pictures, station-out/FILM.jpg, in place of the pictures themselves, which stay in run-film/film/takes.
At its end it names the shots filmed in this run whose camera stood inside a block (with numpy and Pillow there; else nothing is looked at).
LOOK sets the variable LOOK for films that read it (films/bench.py). A shader pack that is not fetched here: put it in run-film/shaderpacks."""
from stage import is_open as stage_open, new_world
import glob, os, shutil, subprocess, sys, tarfile, time, urllib.request, zipfile

ROOT = os.path.abspath(os.path.dirname(os.path.abspath(__file__)) + '/../..'); os.chdir(ROOT)
FRESH = 'run-film/fresh'; PACKS = 'run-film/shaderpacks'
MODRINTH = 'https://cdn.modrinth.com/data/'
FETCH = {  # downloaded, never committed: as film/fresh-fetch.sh has them
    f'{FRESH}/fape.zip': MODRINTH + 'TAIMVZCL/versions/Wj7NeGjP/FA%2BPlayer-v1.1.zip',
    f'{FRESH}/fapeje.zip': MODRINTH + 'E6UMWeLX/versions/4nucOSHc/FA%2BPlayer_Expressions-v1.2.zip',
    f'{FRESH}/mb3d.zip': MODRINTH + 'jZM0fp9Q/versions/R3DwT9zu/MB-3D%20Items%20Pack%202.5.0.zip',
    f'{FRESH}/fm.zip': MODRINTH + 'slufHzC2/versions/4uyHvhnf/-1.21.2%20Fresh%20Moves%20v3.1%20%28With%20Animated%20Eyes%29.zip',
    f'{FRESH}/fa.zip': MODRINTH + '50dA9Sha/versions/HC1XRKGD/FreshAnimations_v1.11.2_1.20%2B.zip',
    f'{PACKS}/comp.zip': MODRINTH + 'HVnmMxH1/versions/fokAwHpM/ComplementaryReimagined_r5.10.1.zip'}
OUT = 'station-out'; PART = 380_000_000
films = [a for a in sys.argv[1:] if '=' not in a]; given = dict(a.split('=', 1) for a in sys.argv[1:] if '=' in a)
if not films: sys.exit(__doc__)
os.environ.update(FRESH_DIR=os.path.abspath(FRESH), LIMIT='1800')
world = given.pop('world', ''); fresh = world == 'new'; give = given.pop('give', 'take'); overlay = given.pop('overlay', '')
if world not in ('', 'new', 'copy') or give not in ('take', 'cut', 'none'): sys.exit(__doc__)
if give == 'cut' and not shutil.which('ffmpeg'): sys.exit('give=cut needs ffmpeg')
log = open('station-log.txt', 'w')


moved = []  # shots whose camera stands in rock: this land isn't the one their places were found in


def run(name, cmd, look='low'):
    t = time.time(); r = subprocess.run(cmd, env=dict(os.environ, LOOK=look), capture_output=True, text=True, errors='replace')
    text = f'{name}: {time.time() - t:.0f} s, exit {r.returncode}\n{r.stdout[-1500:]}{r.stderr[-1500:]}\n'
    moved.extend(f'{name} {l.split(":")[0]}' for l in r.stdout.split('\n') if 'camera inside a block' in l)
    print(text, flush=True); log.write(text); log.flush(); return r.returncode


for path, url in FETCH.items():
    os.makedirs(os.path.dirname(path), exist_ok=True)
    if not os.path.exists(path): urllib.request.urlretrieve(url, path + '.part'); os.replace(path + '.part', path)
if not os.path.isdir(f'{FRESH}/fm'):
    with zipfile.ZipFile(f'{FRESH}/fm.zip') as z: z.extractall(f'{FRESH}/fm.part')
    os.replace(f'{FRESH}/fm.part', f'{FRESH}/fm')
for how in ([], ['high']):
    if run('voxels', [sys.executable, 'film/ingame/voxels.py', *how]): sys.exit('no Rethinking Voxels')
gradle = f'{ROOT}/gradlew' + ('.bat' if os.name == 'nt' else '')
if world and stage_open(): sys.exit('a stage is open here: stage.py close first')
if world and os.path.exists('run-film/saves/film'): os.rename('run-film/saves/film', time.strftime('run-film/film-world-until-%Y%m%d-%H%M%S'))
if fresh or not os.path.exists('run-film/saves/film') and not os.path.exists('run-smoke/world/level.dat'):
    if run('world', [gradle, 'runSmokeTest', '-PsmokeOnly=benchmark', '--console=plain']): sys.exit('no world')
if overlay:
    if not os.path.exists('run-film/saves/film'): new_world()
    if run('overlay', [sys.executable, 'film/ingame/overlay.py', overlay]): sys.exit('no overlay')
# the game's own nine faces, for people beside the traveler
for jar in glob.glob('build/moddev/artifacts/*.jar') if not os.path.isdir(f'{FRESH}/mc') else []:
    with zipfile.ZipFile(jar) as z: z.extractall(f'{FRESH}/mc.part', [n for n in z.namelist() if n.startswith('assets/minecraft/textures/entity/player/')])
if os.path.isdir(f'{FRESH}/mc.part'): os.replace(f'{FRESH}/mc.part', f'{FRESH}/mc')
stage = [sys.executable, 'film/ingame/stage.py']
if run('open', [*stage, 'open', 'iris']): sys.exit('it did not open: see run-film/stage.log')
bad = []; names = []
for f in films:
    name, _, look = f.partition(':')
    settings = [f'{k}={v}' for k, v in dict(dict(samples=8, **({} if look else {'pack': 'voxels-film'})), **given).items()]  # a LOOK brings its own pack
    # a film may name itself by its LOOK
    names.append(subprocess.run([sys.executable, '-c', f'import sys; sys.path[:0] = ["film/ingame", "film/ingame/films"]; print(__import__({name!r}).F.name)'], env=dict(os.environ, LOOK=look or 'low'), capture_output=True, text=True).stdout.strip())
    bad += [f] * bool(run(f, [*stage, 'take', name, *settings], look or 'low'))
run('close', [*stage, 'close'])
os.makedirs(OUT, exist_ok=True)


class Parts:
    """A file that goes on in the next one when it is full."""
    def __init__(self, path): self.path, self.n, self.room, self.f = path, 0, 0, None
    def write(self, b):
        b = memoryview(b); done = len(b)
        while len(b):
            if not self.room:
                if self.f: self.f.close()
                self.f = open(f'{self.path}.{self.n}', 'wb'); self.n += 1; self.room = PART
            k = min(len(b), self.room); self.f.write(b[:k]); b = b[k:]; self.room -= k
        return done


for name, (f, look) in dict(zip(names, [(f.partition(':')[0], f.partition(':')[2]) for f in films])).items():
    if not os.path.isdir(f'run-film/film/takes/{name}-take'): bad.append(f'{name} (no take)'); continue
    if give == 'none': continue
    for old in os.listdir(OUT):
        if old.startswith(f'{name}.tar.'): os.remove(f'{OUT}/{old}')
    if give == 'cut':
        if run(f'{name} cut', [*stage, 'cut', f, f'{OUT}/{name}.mp4'], look or 'low'): bad.append(f'{name} (not cut)'); continue
        subprocess.run(['ffmpeg', '-v', 'error', '-y', '-i', f'{OUT}/{name}.mp4', '-vf', 'fps=1/1.5,scale=480:-1,tile=6x8', '-frames:v', '1', '-update', '1', f'{OUT}/{name}.jpg'])
        continue
    out = Parts(f'{OUT}/{name}.tar')
    with tarfile.open(fileobj=out, mode='w|') as z:
        z.add(f'run-film/film/takes/{name}-take', f'{name}-take')
    if out.f: out.f.close()
    print(name, out.n, 'parts')
if moved: print('camera inside a block (has the land changed since these places were found? See "Places" in README.md): ' + ', '.join(moved))
if bad: sys.exit('not filmed: ' + ', '.join(bad))
if moved: sys.exit(1)
