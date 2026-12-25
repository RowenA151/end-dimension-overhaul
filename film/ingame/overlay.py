"""Lays pieces of an older film world into the present one, for places that a change of the land has moved (dungeons, caves):
    python3 film/ingame/overlay.py FOLDER        with region/, entities/ and poi/ of the End's files (r.X.Z.mca, 512 blocks a side)
The stage must be closed. Where such a piece meets newer land there is a step: only for shots that don't show it."""
import glob, os, shutil, sys, time

RUN = os.path.abspath(os.path.dirname(os.path.abspath(__file__)) + '/../../run-film'); END = f'{RUN}/saves/film/DIM1'
if os.path.exists(f'{RUN}/saves/film/session.lock') and os.path.exists(f'{RUN}/film/game.pid'):
    sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
    from stage import is_open
    if is_open(): sys.exit('a stage is open here: stage.py close first')
pieces = sorted(os.path.basename(f) for f in glob.glob(f'{sys.argv[1]}/region/r.*.mca'))
if not pieces: sys.exit('no region/r.X.Z.mca in there')
for kind in ('region', 'entities', 'poi'):
    os.makedirs(f'{END}/{kind}', exist_ok=True)
    for p in pieces:
        if os.path.exists(f'{sys.argv[1]}/{kind}/{p}'): shutil.copyfile(f'{sys.argv[1]}/{kind}/{p}', f'{END}/{kind}/{p}')
        elif os.path.exists(f'{END}/{kind}/{p}'): os.remove(f'{END}/{kind}/{p}')  # the newer land's creatures don't belong here
with open(f'{RUN}/saves/film/made.txt', 'a') as f: f.write(f' overlay {time.time()}')
print(len(pieces), 'pieces laid in')
