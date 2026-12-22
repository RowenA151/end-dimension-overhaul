#!/usr/bin/env python3
"""Fresh Moves' player for the book's trailers: book/packs/fresh-moves/player.js, from the unpacked resource pack.

  python3 scripts/book-fresh-moves.py [folder with the unpacked pack, default /tmp/packs/fm]

Fresh Moves by IthanMendoza is CC BY-NC-SA 4.0, so its player may be shown in the book with credit (the licence note is
book/packs/fresh-moves/LICENSE.md). Fresh Animations may not be redistributed: never add its files here."""
import base64, json, pathlib, sys

pack = pathlib.Path(sys.argv[1] if len(sys.argv) > 1 else '/tmp/packs/fm') / 'assets/minecraft'
out = pathlib.Path(__file__).resolve().parent.parent / 'book/packs/fresh-moves/player.js'
rig = json.loads((pack / 'optifine/cem/player.jem').read_text(encoding='utf-8'))
skins = {'wide/' + f.stem: 'data:image/png;base64,' + base64.b64encode(f.read_bytes()).decode()
         for f in sorted((pack / 'textures/entity/player/wide').glob('*.png'))}
data = json.dumps({'player': rig, 'tex': skins, 'mobs': {}, 'jpm': {}}, separators=(',', ':'))
out.write_text('// Fresh Moves by IthanMendoza, https://modrinth.com/resourcepack/tras-fresh-player, CC BY-NC-SA 4.0 (LICENSE.md beside this file).\n'
               '// Its player model, animations and skins, repacked as one script by scripts/book-fresh-moves.py; this file keeps that licence.\n'
               f'window.FRESH = window.FRESH || {data};\n', encoding='utf-8')
print(out, out.stat().st_size, 'bytes,', len(skins), 'skins')
