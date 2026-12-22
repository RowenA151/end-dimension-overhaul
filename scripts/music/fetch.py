#!/usr/bin/env python3
"""Fetches the recorded instruments the End's music is played on into ~/.cache/end-music (or $END_MUSIC_SAMPLES), about 1 GB.

All of them are CC0 1.0 (public domain), so the pieces made from them carry no licence of anyone else's:
- VSCO 2 Community Edition, Versilian Studios (versilian-studios.com/vsco-community): orchestra, piano, harp, bells, organ.
- Glass and Kalimba, FreePats project (freepats.zenvoid.org).

Usage: python3 scripts/music/fetch.py   Needs curl, tar with xz, and 7z or the py7zr package.
"""
import os, shutil, subprocess, sys, zipfile

LIB = os.environ.get('END_MUSIC_SAMPLES', os.path.expanduser('~/.cache/end-music'))
PACKS = {
    'VSCO': 'https://s3.amazonaws.com/VersilianStudios/VSCO-2.1-XRNI-20170216.zip',
    'Glass': 'https://freepats.zenvoid.org/ChromaticPercussion/Glass/Glass-SFZ+FLAC-20191227.7z',
    'Kalimba': 'https://freepats.zenvoid.org/Ethnic/Kalimba/Kalimba-SFZ-20190723.tar.xz',
}

def unpack(file, to):
    if file.endswith('.zip'):
        with zipfile.ZipFile(file) as z:  # every instrument side by side, whatever folders they came in
            for q in z.namelist():
                if q.endswith('.xrni'):
                    with z.open(q) as a, open(os.path.join(to, os.path.basename(q)), 'wb') as b: shutil.copyfileobj(a, b)
    elif file.endswith('.7z'):
        if shutil.which('7z'): subprocess.run(['7z', 'x', '-y', f'-o{to}', file], check=True, stdout=subprocess.DEVNULL)
        else:
            import py7zr
            with py7zr.SevenZipFile(file) as z: z.extractall(to)
    else: subprocess.run(['tar', '-xf', file, '-C', to], check=True)

def main():
    for name, url in PACKS.items():
        to = os.path.join(LIB, name)
        if os.path.isdir(to): print(name, 'is there'); continue
        file, part = os.path.join(LIB, url.rsplit('/', 1)[1]), to + '.part'
        shutil.rmtree(part, ignore_errors=True); os.makedirs(part)
        subprocess.run(['curl', '-fL', '--retry', '3', '-o', file, url], check=True)
        unpack(file, part); os.rename(part, to); os.remove(file); print(name, 'fetched')

if __name__ == '__main__': sys.exit(main())
