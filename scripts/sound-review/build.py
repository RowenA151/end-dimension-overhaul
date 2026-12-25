#!/usr/bin/env python3
"""Builds the two listening pages from the sounds in the repo: every take on its own, with a mark and a note for each.

    python3 scripts/sound-review/build.py creatures OUT [--beside RECORDINGS ...] [--keep OLD_PAGE] [--redone mob/event ...]
    python3 scripts/sound-review/build.py world OUT

OUT gets index.html, sounds.json and a/*.mp3 (needs numpy, soundfile, ffmpeg). RECORDINGS is a run-tour/play folder that
scripts/play.sh filled with PLAY_AUDIO=1 scenes mob_<creature> and herd_<creature>: they become "In the game". --keep
takes those of a page built earlier for the creatures not recorded again.

A take's key is its file and a hash of what it holds, so a mark stays with the sound it was made for: remake the take, and
the page shows the old note beside the new one as "Changed since you marked it".
"""
import argparse
import glob
import hashlib
import json
import os
import re
import shutil
import subprocess
from concurrent.futures import ThreadPoolExecutor
from pathlib import Path

import numpy as np
import soundfile as sf

HERE = Path(__file__).resolve().parent
RES = HERE.parent.parent / "src/main/resources"
ASSETS = RES / "assets/endoverhaul"
SOUNDS = json.load(open(ASSETS / "sounds.json"))
LANG = json.load(open(ASSETS / "lang/en_us.json"))
SR = 44100

LABELS = dict(bed="Long ambience", ambient="Call", growl="Growl", murmur="Murmur", greet="Greeting", breath="Breath", sleep="Sleeping breath",
              fidget="Small movement", shift="Settling", step="Step", flap="Wingbeat")
FIRST = list(LABELS)


def files(event):
    out = []
    for x in SOUNDS[event]["sounds"]:
        name = (x if isinstance(x, str) else x["name"]).split(":")[1]
        out += files(name)[:2] if isinstance(x, dict) and x.get("type") == "event" else [name]
    return list(dict.fromkeys(out))


def load(name):
    x, sr = sf.read(ASSETS / "sounds" / (name + ".ogg"), dtype="float32")
    x = x.mean(1) if x.ndim > 1 else x
    return x if sr == SR else np.interp(np.arange(int(len(x) * SR / sr)) * sr / SR, np.arange(len(x)), x).astype("float32")


def key(name, *of):
    h = hashlib.sha256()
    for f in of or (name,):
        h.update((ASSETS / "sounds" / (f + ".ogg")).read_bytes())
    return re.sub(r"[^a-z0-9_]+", "_", name.replace("entity/", "")) + "-" + h.hexdigest()[:8]


def bars(x, n=48):
    e = [float(np.abs(c).max()) if len(c) else 0 for c in np.array_split(x, n)]
    m = max(e) or 1
    return "".join(chr(40 + round(v / m * 60)) for v in e)


def subtitle(event):
    s = LANG.get(SOUNDS[event].get("subtitle", ""), "")
    return "" if s == "Block being broken" else s


def mp3(x, path, rate, sr=SR, channels=1):
    subprocess.run(["ffmpeg", "-v", "error", "-y", "-f", "f32le", "-ar", str(sr), "-ac", str(channels), "-i", "-", "-b:a", rate, str(path)],
                   input=np.asarray(x, "float32").tobytes(), check=True)


def digest(*of):
    """Eight hex digits that change when any of these does: bytes, or the keys of takes."""
    return hashlib.sha256(b"|".join(x if isinstance(x, bytes) else x.encode() for x in of)).hexdigest()[:8]


def group(out, gid, name, sounds, rate="80k", **more):
    """sounds: (event, label, subtitle, loops, [(key, samples)]). All takes go in one file, a gap between them."""
    parts, at, rows, seen = [], 0.0, [], set()
    for event, label, sub, loop, takes in sounds:
        row = []
        for k, x in takes:
            while k in seen:  # one recording under two names
                k = "x" + k
            seen.add(k)
            row.append(dict(key=k, at=round(at, 4), len=round(len(x) / SR, 4), bars=bars(x, 120 if loop else 48)))
            gap = np.zeros(int(0.12 * SR), "float32")
            parts += [x, gap]
            at += (len(x) + len(gap)) / SR
        rows.append(dict(h=digest(*(k for k, _ in takes)), e=event, label=label, sub=sub, takes=row, **(dict(loop=True) if loop else {})))
    mp3(np.concatenate(parts), out / "a" / f"{gid}.mp3", rate)
    return dict(id=gid, name=name, **{k: v for k, v in more.items() if v}, sounds=rows)


def write(out, page, legacy, title, intro, search, groups_word, groups):
    head = json.dumps(dict(groups=groups), separators=(",", ":")).replace('{"id":', '\n{"id":')
    (out / "sounds.json").write_text(head)
    html = (HERE / "page.html").read_text()
    for k, v in dict(PAGE=page, LEGACY=json.dumps(legacy), TITLE=title, INTRO=intro, SEARCH=search, GROUPS=groups_word).items():
        html = html.replace(f"%{k}%", v)
    (out / "index.html").write_text(html)
    takes = sum(len(s["takes"]) for g in groups for s in g["sounds"])
    print(len(groups), "groups,", sum(len(g["sounds"]) for g in groups), "sounds,", takes, "takes")


# ---------------------------------------------------------------- creatures

FAMILIES = """chorus_crawler seam_crawler chime_crawler chainbound_crawler
cluster_dragon wild_dragon sky_dragon young_dragon wyrm elder_wyrm wyrm_shadow void_drifter
the_first hollow peeled hushed_peeled aberrant stilled wick yoked
threshold_keeper great_crab the_gathered true_wyrm custodian shellward shellless_shulker lith
end_brewer ingestor breath_grazer vaulter tear_frog tear_cube
scutter gale_scutter hushed_scutter shardmole storm_shardmole knucklebone eggshell_knucklebone rasp chorus_moth
skyray moonfish skylance gloamfish tideray bellfish deepwisp reedlance puffwisp onlooker void_mote""".split()
VARIANTS = "gale_scutter storm_shardmole eggshell_knucklebone hushed_scutter hushed_peeled".split()
NAMES = dict(aberrant="Aberrant Enderman", wild_dragon="Wild Dragon (Ragwing)")


def recordings(src, secs=26.5):
    """What each scene of a recorded play sounded like, and the creature sounds the log heard in it."""
    wav = f"{src}/audio.wav"
    end = int(open(f"{src}/birth").read().split("\n")[1].split()[0]) if os.path.exists(f"{src}/birth") else os.path.getmtime(wav)
    raw = np.fromfile(wav, np.uint8)
    i = bytes(raw[:200]).find(b"data") + 8
    raw = np.frombuffer(raw[i : i + (len(raw) - i) // 8 * 8].tobytes(), np.float32).reshape(-1, 2)
    start, plays = end - len(raw) / 48000, []
    for log in sorted(glob.glob(f"{src}/*/log.tsv")):
        lines = [x.rstrip("\n").split("\t") for x in open(log)]
        clock = [x for x in lines if x[1] == "CLOCK"]
        if not clock:
            continue
        g0, c, ev = int(clock[0][0]), int(clock[0][2]) / 1000, []
        for x in lines:
            m = re.search(r"entity\.(\w+)\.(\w+) .*heard", x[2]) if x[1] == "SOUND" else None
            if m:
                ev.append((round((int(x[0]) - g0) / 20, 2), m[1], m[2]))
        plays.append((os.path.basename(os.path.dirname(log)), c - start, ev))
    level = np.sqrt((raw[: len(raw) // 960 * 960].reshape(-1, 960, 2) ** 2).mean((1, 2)))
    onset = np.minimum(2, np.maximum(0, np.diff(np.log(level + 1e-3))))

    def score(s):  # the sound card's clock runs apart from the game's: take the shift at which sounds start where the log says
        at = np.array([int((o + e[0] + s) * 50) for _, o, ev in plays for e in ev])
        at = at[(at >= 0) & (at < len(onset))]
        return onset[at].sum()

    shift = max(np.arange(-3, 3, 0.02), key=score)
    return {m: (raw[max(0, int((o + shift) * 48000)) : int((o + shift + secs) * 48000)], ev) for m, o, ev in plays}


def beside(out, sources, keep):
    got = {}
    if keep:
        old = json.load(open(Path(keep) / "sounds.json"))
        if "beside" in old:  # the page before this one
            got = {k: dict(id=k, len=v[0], bars="".join(chr(40 + round(b * 0.6)) for b in v[1]), ev=v[2], db=v[3]) for k, v in old["beside"].items()}
        else:
            got = {b["id"]: {k: v for k, v in b.items() if k != "label"} for g in old["groups"] for b in g.get("beside", [])}
        for k in got:
            if Path(keep).resolve() != out.resolve():
                shutil.copy(Path(keep) / "a" / f"beside-{k}.mp3", out / "a")
    for src in sources:
        for scene, (a, ev) in recordings(src).items():
            kind, mob = scene.split("_", 1)
            if kind not in ("mob", "herd") or not len(a) or not ev:
                continue
            gain = min(12, max(1, 0.5 / max(np.percentile(np.abs(a).max(1), 99.7), 1e-4)))  # quiet ones come up, to be judged on a phone
            b = np.tanh(a * gain * 0.9) / 0.9
            mp3(b, out / "a" / f"beside-{scene}.mp3", "96k", 48000, 2)
            got[scene] = dict(id=scene, len=round(len(a) / 48000, 2), bars=bars(np.abs(b).max(1), 120), db=round(20 * np.log10(gain)),
                              ev=[[t, LABELS.get(e, e.replace("_", " ").capitalize())] for t, m, e in ev if m == mob])
    for v in got.values():
        v["ev"] = [[t, LABELS.get(e, e.replace("_", " ").capitalize())] for t, e in v["ev"]]
        v["h"] = digest((out / "a" / f"beside-{v['id']}.mp3").read_bytes())
        v["label"] = ("Eight of them together" if v["id"].startswith("herd") else "Beside one")
    return got


def creatures(out, args):
    mobs = {}
    for k in SOUNDS:
        if k.startswith("entity."):
            _, m, e = k.split(".", 2)
            mobs.setdefault(m, []).append(e)
    assert set(FAMILIES) == set(mobs), set(FAMILIES) ^ set(mobs)
    near = beside(out, args.beside, args.keep)
    redone = {re.sub(r"[^a-z0-9/]+", "_", x) for x in args.redone}
    unknown = redone - {f"{m}/{re.sub(r'[^a-z0-9]+', '_', e)}" for m in mobs for e in mobs[m]}
    assert not unknown, f"--redone names no such sound: {sorted(unknown)}"

    def one(m):
        evs = sorted(mobs[m], key=lambda e: FIRST.index(e) if e in FIRST else 99)
        rows = [(re.sub(r"[^a-z0-9]+", "_", e), LABELS.get(e, e.replace("_", " ").capitalize()), subtitle(f"entity.{m}.{e}"), e == "bed",
                 [(key(f), load(f)) for f in files(f"entity.{m}.{e}")]) for e in evs]
        g = group(out, m, NAMES.get(m) or LANG.get("entity.endoverhaul." + m) or m.replace("_", " ").title(), rows,
                  tag="New" if m in VARIANTS else None, beside=[near[k] for k in (f"mob_{m}", f"herd_{m}") if k in near])
        for s in g["sounds"]:
            if f"{m}/{s['e']}" in redone:
                s["redone"] = True
        return g

    with ThreadPoolExecutor(4) as pool:
        groups = list(pool.map(one, FAMILIES))
    write(out, "creatures", ["redo4"], "End creature sounds",
          "Every take of every sound, one tile each. Press a tile to hear it, then mark it Good or Redo, and use Note for anything wrong in it, such as a click, a hiss or a cut-off end. "
          "The game picks takes at random. With a keyboard: left and right arrows for the next take, G, R and N for the marks.",
          "A soundboard for the creatures of a Minecraft End mod. Pick a creature, hear every take of each of its sounds, mark each take good or to redo, and write a note on it. "
          "Marks and notes are saved. Dark violet page with cyan waveforms. Also a sound library, audio review tool or sound effects preview.", "Creatures", groups)


# ---------------------------------------------------------------- places, weather, blocks and items

FAMILY_GROUPS = dict(
    stone=("Stone", "void_slate polished_void_slate void_slate_bricks void_slate_tiles scorched_end_stone end_stone end_stone_bricks pinstone crumbled_purpur rift_gate altar trial_vault"),
    crystal=("Crystal and glass", "shelf_crystal gravity_crystal hoard_crystal stormglass lattice_glass dimensional_tear void_froglight mote_light lift_pad"),
    plants=("Wood and plants", "chorus_wood chorus_fronds chorus_litter chorus_litter_block chorus_litter_bricks unstable_chorus grove_sprout chorus_nest duskcap heartvein breathbloom driftvine pith_joint domain_coral bleached_coral"))


def world(out, args):
    used, groups = set(), []

    def norm(x, db):
        n = 2048
        k = len(x) // n
        r = np.sqrt((x[: k * n].reshape(k, -1) ** 2).mean(1)) if k else np.array([np.sqrt((x**2).mean())])
        return x * min(10 ** (db / 20) / max(np.percentile(r, 95), 1e-6), 0.9 / max(np.abs(x).max(), 1e-6))

    def seq(parts):
        y = np.zeros(max(int(a * SR) + len(x) for a, x, _ in parts), "float32")
        for a, x, g in parts:
            i = int(a * SR)
            y[i : i + len(x)] += x * g
        return y

    def takes(ev, db=-20):
        return [(key(f), norm(load(f), db)) for f in files(ev)]

    def nice(s):
        s = s.replace("_", " ").replace(".", " ")
        return s[:1].upper() + s[1:]

    def slug(s):
        return re.sub(r"[^a-z0-9]+", "_", s.lower())

    def add(gid, name, rows):
        # the event part is the label, as on the page before this one, so that its marks still fit
        groups.append(group(out, gid, name, [(slug(label), nice(label), sub, loop, t) for label, sub, loop, t in rows], "112k"))

    kinds = dict(loop=("Background", -24), additions=("Now and then", -21), mood=("In the dark", -21))

    def place(gid, evs):
        rows = []
        for e in sorted(evs, key=lambda e: list(kinds).index(e.split(".")[-1])):
            used.add(e)
            k = e.split(".")[-1]
            rows.append((kinds[k][0], subtitle(e), k == "loop", takes(e, kinds[k][1])))
        add(gid, gid.replace("_", " ").title(), rows)

    place("breath_fen", ["ambient.fen.loop", "ambient.fen.additions"])
    for f in sorted((RES / "data/endoverhaul/worldgen/biome").glob("*.json")):
        evs = set(re.findall(r"endoverhaul:(ambient\.[a-z_.]+)", f.read_text()))
        if any(e.endswith(".loop") for e in evs) and f.stem != "breath_fen":
            place(f.stem, evs)

    def rest(gid, name, prefixes):
        rows = []
        for e in [e for p in prefixes for e in SOUNDS if e.startswith(p)]:
            if e in used or "music" in e:
                continue
            used.add(e)
            label = re.sub(r"^(block|item|weather)\.", "", e).replace("_", " ").replace(".", " ")
            rows.append((label, subtitle(e), e.endswith(".loop"), takes(e)))
        add(gid, name, rows)

    rest("weather", "Weather", ["weather."])
    fam = [e[6:-6] for e in SOUNDS if e.startswith("block.") and e.endswith(".break") and e[:-5] + "step" in SOUNDS]
    named = sum((v[1].split() for v in FAMILY_GROUPS.values()), [])
    for gid, (name, fs) in dict(FAMILY_GROUPS, soft=("Soil, silk and metal", " ".join(f for f in fam if f not in named))).items():
        rows = []
        for f in fs.split():
            if f not in fam:
                print("no such family now:", f)
                continue
            used |= {f"block.{f}.{k}" for k in ("break", "step", "hit", "place", "fall")}
            bf, st_f = files(f"block.{f}.break"), files(f"block.{f}.step")
            br, st = [load(x) for x in bf], [load(x) for x in st_f]
            slow = lambda x: np.interp(np.arange(len(x) * 2) / 2, np.arange(len(x)), x).astype("float32")
            mined = [(key(f"mined_{f}_{t + 1}", *bf, *st_f), norm(seq([(i * 0.2, slow(st[(i + t) % len(st)]), 0.35) for i in range(5)] + [(1.05, b, 1)]), -20)) for t, b in enumerate(br)]
            walked = [(key(f"walked_{f}_{t + 1}", *st_f), norm(seq([(i * 0.34, st[(i * 2 + t) % len(st)], [1, 0.88, 1, 0.92, 0.96][i]) for i in range(5)]), -24)) for t in (0, 1)]
            rows += [(f.replace("_", " ") + ", mined", "", False, mined), (f.replace("_", " ") + ", walked on", "", False, walked)]
        add(gid, name, rows)
    rest("gates", "Gates and wells", ["rift.", "well.", "block.well.", "block.first_liquid", "lattice.", "block.end_anchor", "block.ender_relay", "block.threshold_frame", "block.sculk_catalyst"])
    rest("trials", "Vaults, trials and traps", ["block.vault.", "block.trial_core.", "block.hazard.", "block.altar.bind"])
    rest("items", "Items, blessings and places", ["ambient.", "heart_hollow.", "item.", "first.", "sky.", "void.", "domain."])
    rest("living", "Blocks that act", ["block."])
    left = [e for e in SOUNDS if e not in used and e.split(".")[0] not in ("entity", "music", "music_disc")]
    print("on no page:", left)
    write(out, "world", ["world1"], "End world sounds",
          "Every take of every place, weather, block and item, one tile each. Press a tile to hear it, then mark it Good or Redo, and use Note for anything wrong in it, such as a click, a hiss or a bad loop. "
          "Biome backgrounds are louder here than in the game. With a keyboard: left and right arrows for the next take, G, R and N for the marks.",
          "A soundboard for the places, weather, blocks and items of a Minecraft End mod. Pick a biome or a kind of block, hear every take of each sound, mark each take good or to redo, and write a note on it. "
          "Marks and notes are saved. Dark violet page with cyan waveforms. Also a sound library, ambience player or sound effects preview.", "Groups", groups)


if __name__ == "__main__":
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument("page", choices=("creatures", "world"))
    ap.add_argument("out", type=Path)
    ap.add_argument("--beside", nargs="*", default=[])
    ap.add_argument("--keep")
    ap.add_argument("--redone", nargs="*", default=[])
    a = ap.parse_args()
    (a.out / "a").mkdir(parents=True, exist_ok=True)
    globals()[a.page](a.out, a)
