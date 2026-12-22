#!/usr/bin/env python3
"""Writes book/voices.json: what the First say in the book's trailers, sung in their own language (film/first/README.md).

Usage: python3 scripts/book-voices.py [--first DIR] [trailer ...]   (needs numpy and ffmpeg; DIR holds speak.py, film/first by default)
A trailer lists its lines as  say:[[start, "speaker", "name", "line", seconds], ...]  in book/more/trailers.*.js; the sound is voice/<trailer>-<n>.
"""
import argparse, base64, glob, json, os, re, sys, tempfile
ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..'); OUT = ROOT + '/book/voices.json'
p = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter); p.add_argument('--first', default=ROOT + '/film/first'); p.add_argument('only', nargs='*'); q = p.parse_args()
sys.path.insert(0, q.first); import speak
# the roles the films don't have, in the terms of speak.SPEAKERS
speak.SPEAKERS.update(
    mender=dict(key=1, pace=.95, body=.66, throats=4, color={'horn130': .35}, likes='answer together climb', high=1.),
    wayfinder=dict(key=4, pace=1.1, body=.78, throats=3, color={'cello123': .3}, likes='climb round mutter', high=1.2),
    elder=dict(key=-4, pace=.85, body=.5, throats=6, color={'tuba58': .4, 'bassoon69': .25}, likes='round together long', high=.7))
Q = r'''("(?:[^"\\]|\\.)*"|'(?:[^'\\]|\\.)*')'''; LINE = re.compile(rf'\[\s*[\d.]+\s*,\s*{Q}\s*,\s*{Q}\s*,\s*{Q}\s*,\s*([\d.]+)\s*\]')
bare = lambda q: re.sub(r'\\(.)', r'\1', q[1:-1])
bank = json.load(open(OUT)) if q.only and os.path.exists(OUT) else {}
for f in sorted(glob.glob(ROOT + '/book/more/trailers.*.js')):
    for m in re.finditer(r"^trailer\('([^']+)'(.*?)(?=^trailer\(|\Z)", open(f).read(), re.S | re.M):
        say = re.findall(r'say:(\[\[.*?\]\])', m[2], re.S)
        if not say or q.only and m[1] not in q.only: continue
        said = [(bare(who), bare(line), dur) for b in say for who, _, line, dur in LINE.findall(b)]; lines = sum(len(re.findall(r'\[\s*[\d.]+\s*,', b)) for b in say)
        if len(said) != lines: sys.exit(f'{m[1]}: read {len(said)} of {lines} lines in its say lists; the page would play the wrong voices')
        for i, (who, line, dur) in enumerate(said, 1):
            with tempfile.NamedTemporaryFile(suffix='.mp3') as o:
                speak.write(speak.cue([line], who, i, durs={0: float(dur)})[0], o.name); d = open(o.name, 'rb').read()
            bank[f'voice/{m[1]}-{i}'] = base64.b64encode(d).decode(); print(f'voice/{m[1]}-{i}', who, len(d)//1000, 'KB', line)
json.dump(bank, open(OUT, 'w'), separators=(',', ':'), sort_keys=True)
