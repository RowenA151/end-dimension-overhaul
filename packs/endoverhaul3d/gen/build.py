#!/usr/bin/env python3
"""Builds the endoverhaul3d resource pack: 3D inventory and in-hand models for End Overhaul's flat items.

    python3 packs/endoverhaul3d/gen/build.py                 # regenerate packs/endoverhaul3d/pack/
    python3 packs/endoverhaul3d/gen/build.py --zip OUT.zip   # ... and zip it
    python3 packs/endoverhaul3d/gen/build.py --preview OUT.png [--only a,b]   # contact sheet of the models
    python3 packs/endoverhaul3d/gen/build.py --check         # regenerate in memory, fail if pack/ is stale or an item has no model of its own

Which items: every mod item whose model is a flat sprite anywhere it is shown (is_flat), each of its states (compass
frames, a crossbow being drawn), and every spawn egg. Block items that already have a block model are 3D already and left
alone. Each item gets a hand-built model from a module in gen/items/ (MODELS = {item: fn(ctx)}). Without one the sprite is
extruded into rounded pixels (voxel.py), a stand-in that --check refuses. Pack textures drawn by those modules go to
assets/endoverhaul/textures/item/3d/. The output is deterministic, so pack/ is committed and diffs stay readable.
"""
import argparse, importlib, io, json, math, os, pkgutil, shutil, sys, tempfile, zipfile

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
import mc, voxel, render  # noqa: E402
from items import eggs  # noqa: E402

REPO = os.path.abspath(os.path.join(HERE, '..', '..', '..'))
MOD_ASSETS = os.path.join(REPO, 'src/main/resources/assets')
PACK = os.path.join(HERE, '..', 'pack')
MC_VERSION = '1.21.1'
# Vanilla textures some items reuse (Dragon Scale is the phantom membrane): read from Mojang's client jar, which is
# downloaded once into this cache and never committed or shipped.
VANILLA_CACHE = os.path.expanduser(f'~/.cache/endoverhaul3d/minecraft-{MC_VERSION}')
FLAT_PARENTS = {'minecraft:item/goat_horn', 'minecraft:item/tooting_goat_horn', 'minecraft:item/generated', 'item/generated', 'minecraft:item/handheld', 'item/handheld',
                'minecraft:item/handheld_rod', 'item/handheld_rod', 'minecraft:item/crossbow', 'item/crossbow',
                'minecraft:item/bow', 'item/bow', 'minecraft:item/handheld_mace', 'item/handheld_mace'}
# Drawn by a renderer in Java, in 3D already.
SOLID_PARENTS = {'minecraft:item/shield', 'minecraft:item/shield_blocking'}
EGG_PARENTS = {'minecraft:item/template_spawn_egg', 'item/template_spawn_egg'}
PACK_FORMAT = 34  # Minecraft 1.21 - 1.21.1


def split(ref):
    ns, _, path = ref.partition(':')
    return (ns, path) if path else ('minecraft', ns)


class Ctx:
    """What an item module gets: the item's original model and helpers to find textures and make pack textures."""

    def __init__(self, name, original, textures_out):
        self.name, self.original, self._out = name, original, textures_out

    @property
    def layer0(self):
        return self.original.get('textures', {}).get('layer0')

    def tex_path(self, ref):
        return texture_path(ref, self._out)

    def sprite(self, ref=None):
        """Alpha grid of a texture (default: this item's layer0) for voxel.extrude."""
        return voxel.alpha_grid(self.tex_path(ref or self.layer0))

    def image(self, ref=None):
        from PIL import Image
        im = Image.open(self.tex_path(ref or self.layer0)).convert('RGBA')
        return im.crop((0, 0, im.width, im.width)) if im.height > im.width else im

    def save_texture(self, name, im):
        """Adds a pack texture; returns its id (endoverhaul:item/3d/<name>)."""
        ref = 'endoverhaul:item/3d/' + name
        buf = io.BytesIO()
        im.save(buf, 'PNG')
        if ref in self._out:  # shared textures (every spawn egg's shell) may be drawn again, but must match
            assert self._out[ref][0] == buf.getvalue(), f'texture {name} drawn twice, differently'
            return ref
        self._out[ref] = (buf.getvalue(), self.name)
        return ref

    def voxel(self, ref=None, display=None, **kw):
        ref = ref or self.layer0
        return voxel.sprite_model(ref, self.tex_path(ref), display=display, **kw)


def texture_path(ref, pack_textures=None):
    ns, path = split(ref)
    if pack_textures is not None and ref in pack_textures:
        p = os.path.join(tempfile.gettempdir(), 'endoverhaul3d-preview', path.replace('/', '_') + '.png')
        os.makedirs(os.path.dirname(p), exist_ok=True)
        with open(p, 'wb') as f:
            f.write(pack_textures[ref][0])
        return p
    for root in (os.path.join(PACK, 'assets'), MOD_ASSETS):
        p = os.path.join(root, ns, 'textures', path + '.png')
        if os.path.exists(p):
            return p
    if ns == 'minecraft':
        p = os.path.join(vanilla_assets(), 'minecraft', 'textures', path + '.png')
        if os.path.exists(p):
            return p
    return None


def vanilla_assets():
    root = os.path.join(VANILLA_CACHE, 'assets')
    if os.path.isdir(root):
        return root
    import urllib.request
    os.makedirs(VANILLA_CACHE, exist_ok=True)
    get = lambda url: urllib.request.urlopen(url, timeout=60).read()
    manifest = json.loads(get('https://piston-meta.mojang.com/mc/game/version_manifest_v2.json'))
    ver = json.loads(get(next(v['url'] for v in manifest['versions'] if v['id'] == MC_VERSION)))
    jar = zipfile.ZipFile(io.BytesIO(get(ver['downloads']['client']['url'])))
    tmp = root + '.part'
    for n in jar.namelist():
        if n.startswith('assets/minecraft/textures/item/') or n.startswith('assets/minecraft/textures/block/'):
            jar.extract(n, tmp)
    os.rename(os.path.join(tmp, 'assets'), root)
    shutil.rmtree(tmp)
    return root


def mod_item_models():
    """{name: model}; a model in a folder keeps it in its name (sling/slingshot_pull0)."""
    d = os.path.join(MOD_ASSETS, 'endoverhaul/models/item')
    out = {}
    for root, _, fs in os.walk(d):
        for f in fs:
            if f.endswith('.json'):
                path = os.path.join(root, f)
                with open(path) as fh:
                    out[os.path.relpath(path, d).replace(os.sep, '/')[:-5]] = json.load(fh)
    return dict(sorted(out.items()))


def is_flat(name, m, models):
    """Whether an item is a flat sprite anywhere it is shown. Stops at a parent it doesn't know: a new kind of flat item
    must not slip past this pack unseen, as the Chain Crossbow did."""
    if m.get('loader') == 'neoforge:separate_transforms':
        return any(is_flat(name, part, models) for part in [m['base'], *m['perspectives'].values()])
    p = m.get('parent', '')
    if 'elements' in m or p in SOLID_PARENTS:
        return False
    if p in FLAT_PARENTS or p in EGG_PARENTS:
        return True
    ns, path = split(p)
    if path.startswith('block/'):  # a block's own model, unless that one is a sprite in turn
        own = os.path.join(MOD_ASSETS, ns, 'models', path + '.json')
        if not os.path.exists(own):  # vanilla's
            return False
        with open(own) as f:
            block = json.load(f)
        return 'parent' in block and is_flat(name, block, models)
    if ns == 'endoverhaul' and path.startswith('item/') and path[5:] in models:
        return is_flat(path[5:], models[path[5:]], models)
    raise SystemExit(f'{name}: is {p or "a model without a parent"} flat or 3D? Add it to FLAT_PARENTS or SOLID_PARENTS in {__file__}')


def targets(models):
    """item model name -> original model, for every model this pack replaces."""
    return {name: m for name, m in models.items() if is_flat(name, m, models)}


def load_modules():
    from items import __path__ as ipath
    table = {}
    for info in sorted(pkgutil.iter_modules(ipath), key=lambda i: i.name):
        mod = importlib.import_module('items.' + info.name)
        for item, fn in getattr(mod, 'MODELS', {}).items():
            assert item not in table, f'{item} is built by both {table[item][0]} and {info.name}'
            table[item] = (info.name, fn)
    return table


def default_model(ctx):
    """No hand-built model yet: extrude the sprite, to have something to look at. --check does not let it through."""
    extra = sorted(set(ctx.original.get('textures', {})) - {'layer0', 'particle'})
    if extra:  # voxel extrudes layer0 only: a second layer would silently vanish
        raise SystemExit(f'{ctx.name}: textures {extra} are not extruded, give it a model in gen/items/')
    disp = mc.DISPLAY_ITEM
    p = ctx.original.get('parent', '')
    if 'handheld_rod' in p:
        disp = mc.DISPLAY_ROD
    elif 'handheld' in p:
        disp = mc.DISPLAY_TOOL
    return ctx.voxel(display=disp)


def see_through(m, name, pack_tex):
    """Faces that sample only transparent pixels, so the game draws a hole: a sprite was redrawn under a hand-built model."""
    from PIL import Image
    images, out = {}, []
    for i, e in enumerate(m.get('elements', [])):
        for d, f in e['faces'].items():
            ref = m['textures'].get(f['texture'][1:])
            path = ref and texture_path(ref, pack_tex)
            if not path or 'uv' not in f or 'tintindex' in f:  # tinted: an egg's spots lie over its shell
                continue
            if ref not in images:
                images[ref] = Image.open(path).convert('RGBA')
            u0, v0, u1, v1 = f['uv']
            x0, x1, y0, y1 = min(u0, u1), max(u0, u1), min(v0, v1), max(v0, v1)
            k = images[ref].width / 16
            cells = [(x, y) for x in range(int(x0 * k), max(int(x0 * k) + 1, math.ceil(x1 * k)))
                     for y in range(int(y0 * k), max(int(y0 * k) + 1, math.ceil(y1 * k)))]
            if all(images[ref].getpixel((min(x, images[ref].width - 1), min(y, images[ref].height - 1)))[3] < 26 for x, y in cells):
                out.append(f'{name}: element {i} face {d} samples only transparent pixels of {ref}')
    return out


def generate():
    """-> ({relative path: bytes}, {item: (module, model)}) for the whole pack."""
    models = mod_item_models()
    want = targets(models)
    table = load_modules()
    unknown = sorted(set(table) - set(want))
    assert not unknown, f'modules build models for items that are not flat mod items: {unknown}'
    pack_tex = {}
    files, built, errors = {}, {}, []
    for item in sorted(want):
        ctx = Ctx(item, want[item], pack_tex)
        fallback = ('eggs', eggs.egg) if want[item].get('parent') in EGG_PARENTS else ('voxel', default_model)
        src, fn = table.get(item, fallback)
        result = fn(ctx)
        # A module may return several models (e.g. compass frames): {model name: model}.
        many = result if 'elements' not in result and 'parent' not in result else {item: result}
        # The original's overrides (compass needle frames, pulling states) must survive the swap.
        if want[item].get('overrides') and 'overrides' not in many.get(item, {}):
            many[item]['overrides'] = want[item]['overrides']
        for mname, m in many.items():
            if mname != item and mname not in want:
                errors.append(f'{src}: {mname} is not a target model')
            for o in m.get('overrides', []):  # a state left out would show the mod's flat one
                ns, path = split(o['model'])
                if ns == 'endoverhaul' and path[5:] not in models:
                    errors.append(f'{mname}: state {path} has no model')
            errors += mc.validate(m, mname)
            for k, ref in m.get('textures', {}).items():
                if not ref.startswith('#') and texture_path(ref, pack_tex) is None and not ref.startswith('minecraft:'):
                    errors.append(f'{mname}: texture {ref} not found')
            errors += see_through(m, mname, pack_tex)
            files[f'assets/endoverhaul/models/item/{mname}.json'] = mc.dumps(m).encode()
            built[mname] = (src, m)
    missing = sorted(set(want) - set(built))
    errors += [f'{m}: no model generated' for m in missing]
    if errors:
        raise SystemExit('\n'.join(errors))
    for ref, (data, _) in pack_tex.items():
        ns, path = split(ref)
        files[f'assets/{ns}/textures/{path}.png'] = data
    files['pack.mcmeta'] = (json.dumps({'pack': {
        'pack_format': PACK_FORMAT,
        'description': 'End Overhaul 3D items: every flat End Overhaul item in 3D, in the inventory and in hand'}},
        indent=2) + '\n').encode()
    return files, built, pack_tex


def preview_images(built, pack_tex, only=None):
    out = []
    egg_tints = {0: (0.55, 0.35, 0.75), 1: (0.85, 0.95, 0.6)}
    for name in sorted(built):
        if only and name not in only:
            continue
        src, m = built[name]
        res = lambda r: texture_path(r, pack_tex)
        ims = [render.render(m, res, 'gui', tints=egg_tints),
               render.render(m, res, 'side', slot='firstperson_righthand', tints=egg_tints)]
        out.append((f'{name} ({src})' if src != 'voxel' else name, ims))
    return out


def icon(built, pack_tex):
    from PIL import Image
    m = built.get('dragon_scale', next(iter(built.values())))[1]
    im = render.render(m, lambda r: texture_path(r, pack_tex), 'gui', size=128)
    bg = Image.new('RGBA', (128, 128), (24, 16, 34, 255))
    bg.alpha_composite(im)
    buf = io.BytesIO()
    bg.save(buf, 'PNG')
    return buf.getvalue()


def same_file(path, data):
    """PNGs compare by pixels: the encoded bytes depend on the Pillow/zlib build, which differs between machines."""
    if not os.path.exists(path):
        return False
    with open(path, 'rb') as f:
        old = f.read()
    if old == data or not path.endswith('.png'):
        return old == data
    from PIL import Image
    a, b = Image.open(io.BytesIO(old)), Image.open(io.BytesIO(data))
    return a.mode == b.mode and a.size == b.size and a.tobytes() == b.tobytes()


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument('--zip')
    ap.add_argument('--preview')
    ap.add_argument('--only', help='comma separated model names for --preview')
    ap.add_argument('--check', action='store_true')
    a = ap.parse_args()
    files, built, pack_tex = generate()
    files['pack.png'] = icon(built, pack_tex)
    if a.check:
        stale = []
        for rel, data in files.items():
            p = os.path.join(PACK, rel)
            if rel != 'pack.png' and not same_file(p, data):
                stale.append(rel)
        for root, _, fs in os.walk(PACK):
            for f in fs:
                rel = os.path.relpath(os.path.join(root, f), PACK)
                if rel not in files:
                    stale.append(rel + ' (not generated)')
        plain = sorted(n for n, (src, _) in built.items() if src == 'voxel')
        if plain:
            raise SystemExit('no 3D model yet (now a thickened sprite), write one in gen/items/ (see README.md):\n  '
                             + '\n  '.join(plain))
        if stale:
            raise SystemExit('pack/ is stale, rerun build.py:\n  ' + '\n  '.join(sorted(stale)))
        print(f'pack/ up to date: {len(built)} models')
        return
    if os.path.isdir(PACK):
        shutil.rmtree(PACK)
    for rel, data in files.items():
        p = os.path.join(PACK, rel)
        os.makedirs(os.path.dirname(p), exist_ok=True)
        with open(p, 'wb') as f:
            f.write(data)
    by = {}
    for n, (src, _) in built.items():
        by[src] = by.get(src, 0) + 1
    print(f'{len(built)} models: ' + ', '.join(f'{k} {v}' for k, v in sorted(by.items())))
    if a.zip:
        with zipfile.ZipFile(a.zip, 'w', zipfile.ZIP_DEFLATED) as z:
            for rel in sorted(files):
                zi = zipfile.ZipInfo(rel, (2026, 1, 1, 0, 0, 0))
                zi.compress_type = zipfile.ZIP_DEFLATED
                z.writestr(zi, files[rel])
        print('wrote', a.zip)
    if a.preview:
        only = set(a.only.split(',')) if a.only else None
        render.sheet(preview_images(built, pack_tex, only), cols=6).save(a.preview)
        print('wrote', a.preview)


if __name__ == '__main__':
    main()
