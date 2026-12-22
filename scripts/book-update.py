#!/usr/bin/env python3
"""Regenerates the design book's model data for some creatures only (book/creatures/<id>.js and their entry in
index.js), straight from the mod's assets, without touching the other creatures' files.

Usage: python3 scripts/book-update.py the_first hollow ...   (model names as in geo/; the book id swaps _ for -)
"""
import json, os, re, shutil, subprocess, sys, tempfile

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..')
A = os.path.join(ROOT, 'src', 'main', 'resources', 'assets', 'endoverhaul')
BOOK = os.path.join(ROOT, 'book', 'creatures')
SHARES = {'puffwisp_giant': 'puffwisp'}  # a body of its own on another creature's clips and skin

with tempfile.TemporaryDirectory() as tmp:
    src, dst = os.path.join(tmp, 'src'), os.path.join(tmp, 'dst')
    os.makedirs(dst)
    for m in sys.argv[1:]:
        d, own = os.path.join(src, m.replace('_', '-')), SHARES.get(m, m)
        os.makedirs(d)
        shutil.copy(os.path.join(A, 'geo', m + '.geo.json'), d)
        shutil.copy(os.path.join(A, 'animations', own + '.animation.json'), d)
        tex = os.path.join(A, 'textures', 'entity', own + '.png')
        if not os.path.exists(tex): tex = os.path.join(A, 'textures', 'entity', m + '_violet.png')  # the Tear Frog's base
        shutil.copy(tex, os.path.join(d, m + '.png'))
    subprocess.run([sys.executable, os.path.join(ROOT, 'scripts', 'book-creatures.py'), src, dst], check=True)
    with open(os.path.join(dst, 'index.js')) as f:
        new = json.loads(re.search(r'window\.MOBS=(.*);\s*$', f.read(), re.S).group(1))
    path = os.path.join(BOOK, 'index.js')
    with open(path) as f:
        text = f.read()
    head, body = text.split('window.MOBS=', 1)
    man = json.loads(body.rstrip().rstrip(';'))
    for k, v in new.items():
        man[k] = v
        shutil.copy(os.path.join(dst, k + '.js'), os.path.join(BOOK, k + '.js'))
    with open(path, 'w') as f:
        f.write(head + 'window.MOBS=' + json.dumps(man, separators=(',', ':')) + ';\n')
    print('book: updated', ', '.join(new))
