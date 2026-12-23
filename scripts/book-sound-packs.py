#!/usr/bin/env python3
"""Cuts the book's sounds.json and beds.json into one small file a creature and a biome, so that a reader who turns the
sound on loads only what that film needs and not all 13 MB.

  scripts/book-sound-packs.py OUT_DIR           writes the packs and lists those that are not uploaded yet
  scripts/book-sound-packs.py OUT_DIR ID...     (NAME=ID) writes the addresses into book/more/places.js (SOUND_AT)
  scripts/book-sound-packs.py --check           fails when a pack in SOUND_AT no longer holds what the two files hold

The packs are uploaded beside the live book (/_blob/<id>). Their names hold a hash of what is in them. The two whole files
stay where they are: a sound that no pack holds is taken from there. Run it again after sounds.json or beds.json changes.
"""
import collections, hashlib, json, pathlib, re, sys

BOOK = pathlib.Path(__file__).resolve().parent.parent / 'book'
ALONE = 40_000  # a smaller group shares the pack "small"
PLACES = BOOK / 'more/places.js'


def packs():
    sounds, beds = (json.loads((BOOK / f).read_text()) for f in ('sounds.json', 'beds.json'))
    size = collections.Counter()
    for name, data in sounds.items():
        size[name.split('/')[0]] += len(data)
    out = collections.defaultdict(dict)
    for name, data in sounds.items():
        group = name.split('/')[0]
        out[group if size[group] > ALONE else 'small'][name] = data
    for name, bed in beds.items():
        out['bed-' + name][name] = bed
    texts = {n: json.dumps(p, separators=(',', ':'), sort_keys=True) for n, p in out.items()}
    return {n: (hashlib.sha256(t.encode()).hexdigest()[:8], t) for n, t in texts.items()}


def known():
    m = re.search(r'window\.SOUND_AT = .*? : (\{.*?\});', PLACES.read_text())
    return {n: v.split('#') for n, v in re.findall(r"'([\w-]+)':'([^']+)'", m[1])} if m else {}


def main(args):
    now, at = packs(), known()
    stale = [n for n in now if n not in at or at[n][1] != now[n][0]]
    if args == ['--check']:
        if stale:
            sys.exit('packs that no longer match sounds.json or beds.json: ' + ' '.join(stale))
        return
    out = pathlib.Path(args[0])
    out.mkdir(parents=True, exist_ok=True)
    for a in args[1:]:
        n, i = a.split('=')
        at[n] = ['/_blob/' + i, now[n][0]]
    if args[1:]:
        text = ', '.join(f"'{n}':'{u}#{h}'" for n, (u, h) in sorted(at.items()) if n in now)
        s, k = re.subn(r'(window\.SOUND_AT = .*? : )\{.*?\};', lambda m: m[1] + '{' + text + '};', PLACES.read_text())
        assert k == 1, 'no SOUND_AT line in places.js'
        PLACES.write_text(s)
        return
    for n in stale:
        (out / f'{n}-{now[n][0]}.json').write_text(now[n][1])
        print(out / f'{n}-{now[n][0]}.json', len(now[n][1]))


main(sys.argv[1:])
