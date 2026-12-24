#!/usr/bin/env python3
"""The stage on a computer with a graphics card, all in one go: python film/ingame/station.py FILM[:LOOK] ... [samples=8] [pack=voxels-film] [world=new]
Needs Python 3, git, JAVA_HOME at a JDK 21 and the skin at run-film/film/traveler.png. It makes the world, fetches the player's animations and the
free shader packs (Rethinking Voxels made ready by voxels.py), opens the game, films, closes it, and packs each film's pictures, sounds and times into
station-out/FILM.tar.0, .1 ... of at most 380 MB (put together: cat FILM.tar.*; unpack in run-film/film/takes; then stage.py cut). world=new makes a fresh world from this code first, and keeps the old one beside it.
LOOK sets the variable LOOK for films that read it (films/bench.py). A shader pack that is not fetched here: put it in run-film/shaderpacks."""
from stage import is_open as stage_open
import os, subprocess, sys, tarfile, time, urllib.request

ROOT = os.path.abspath(os.path.dirname(os.path.abspath(__file__)) + '/../..'); os.chdir(ROOT)
FRESH = 'run-film/fresh'; PACKS = 'run-film/shaderpacks'
MODRINTH = 'https://cdn.modrinth.com/data/'
FETCH = {  # downloaded, never committed: as film/fresh-fetch.sh has them
    f'{FRESH}/fape.zip': MODRINTH + 'TAIMVZCL/versions/Wj7NeGjP/FA%2BPlayer-v1.1.zip',
    f'{FRESH}/fapeje.zip': MODRINTH + 'E6UMWeLX/versions/4nucOSHc/FA%2BPlayer_Expressions-v1.2.zip',
    f'{FRESH}/fm.zip': MODRINTH + 'slufHzC2/versions/4uyHvhnf/-1.21.2%20Fresh%20Moves%20v3.1%20%28With%20Animated%20Eyes%29.zip',
    f'{FRESH}/fa.zip': MODRINTH + '50dA9Sha/versions/HC1XRKGD/FreshAnimations_v1.11.2_1.20%2B.zip',
    f'{PACKS}/comp.zip': MODRINTH + 'HVnmMxH1/versions/fokAwHpM/ComplementaryReimagined_r5.10.1.zip'}
OUT = 'station-out'; PART = 380_000_000
films = [a for a in sys.argv[1:] if '=' not in a]; given = dict(a.split('=', 1) for a in sys.argv[1:] if '=' in a)
if not films: sys.exit(__doc__)
os.environ.update(FRESH_DIR=os.path.abspath(FRESH), LIMIT='1800')
fresh = given.pop('world', '') == 'new'
log = open('station-log.txt', 'w')


def run(name, cmd, look='low'):
    t = time.time(); r = subprocess.run(cmd, env=dict(os.environ, LOOK=look), capture_output=True, text=True, errors='replace')
    text = f'{name}: {time.time() - t:.0f} s, exit {r.returncode}\n{r.stdout[-1500:]}{r.stderr[-1500:]}\n'
    print(text, flush=True); log.write(text); log.flush(); return r.returncode


for path, url in FETCH.items():
    os.makedirs(os.path.dirname(path), exist_ok=True)
    if not os.path.exists(path): urllib.request.urlretrieve(url, path + '.part'); os.replace(path + '.part', path)
if run('voxels', [sys.executable, 'film/ingame/voxels.py']): sys.exit('no voxels-film')
gradle = f'{ROOT}/gradlew' + ('.bat' if os.name == 'nt' else '')
if fresh and stage_open(): sys.exit('a stage is open here: stage.py close first')
if fresh and os.path.exists('run-film/saves/film'): os.rename('run-film/saves/film', time.strftime('run-film/film-world-until-%Y%m%d-%H%M%S'))
if fresh or not os.path.exists('run-film/saves/film') and not os.path.exists('run-smoke/world/level.dat'):
    if run('world', [gradle, 'runSmokeTest', '-PsmokeOnly=benchmark', '--console=plain']): sys.exit('no world')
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


for name in dict.fromkeys(names):
    if not os.path.isdir(f'run-film/film/takes/{name}-take'): bad.append(f'{name} (no take)'); continue
    for old in os.listdir(OUT):
        if old.startswith(f'{name}.tar.'): os.remove(f'{OUT}/{old}')
    out = Parts(f'{OUT}/{name}.tar')
    with tarfile.open(fileobj=out, mode='w|') as z:
        z.add(f'run-film/film/takes/{name}-take', f'{name}-take')
    if out.f: out.f.close()
    print(name, out.n, 'parts')
if bad: sys.exit('not filmed: ' + ', '.join(bad))
