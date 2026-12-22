#!/usr/bin/env python3
"""T19 sound pass: writes the new sound events into assets/endoverhaul/sounds.json and their subtitles into
lang/en_us.json. Every event is one re-pitched vanilla sound (docs/16), so nothing here adds audio files; a resource
pack can replace any event on its own. Weather and the biomes' sounds are scripts/world-sounds.py's.

Run from the repository root: python3 scripts/t19-sounds.py [path/to/vanilla/sounds.json]
With a vanilla sounds.json (from the asset index), every referenced vanilla event is checked to exist.
"""
import json
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
ASSETS = ROOT / "src/main/resources/assets/endoverhaul"
GENERIC = {
    "break": "subtitles.block.generic.break",
    "step": "subtitles.block.generic.footsteps",
    "place": "subtitles.block.generic.place",
    "hit": "subtitles.block.generic.hit",
    "fall": None,  # vanilla's block falls have no subtitle
}

# Block sound sets: (vanilla sound type prefix, pitch, volume). Registered in ModSounds.blockSet(name).
BLOCK_SETS = {
    "void_slate": ("block.deepslate", 0.82, 1.0),
    "polished_void_slate": ("block.polished_deepslate", 0.82, 1.0),
    "void_slate_bricks": ("block.deepslate_bricks", 0.82, 1.0),
    "void_slate_tiles": ("block.deepslate_tiles", 0.82, 1.0),
    "chorus_loam": ("block.rooted_dirt", 0.8, 1.0),
    "scorched_end_stone": ("block.basalt", 0.9, 1.0),
    "breath_gel": ({"break": "block.honey_block.break", "step": "block.slime_block.step", "place": "block.honey_block.place",
                    "hit": "block.slime_block.hit", "fall": "block.slime_block.fall"}, 1.25, 1.0),
    "lift_pad": ("block.lodestone", 0.85, 1.0),
    "pith_joint": ("block.bamboo_wood", 0.75, 1.0),
    "driftvine": ("block.cave_vines", 1.25, 1.0),
    "mote_light": ("block.amethyst_cluster", 1.6, 0.7),
    "brewer_cage": ("block.copper_grate", 0.8, 1.0),
    "scale_pile": ("block.decorated_pot", 1.35, 0.9),
    "chorus_litter": ("block.pink_petals", 0.75, 1.0),
    "unstable_chorus": ("block.nether_wood", 1.3, 1.0),
}


def ev(name, pitch=1.0, volume=1.0, weight=None):
    o = {"name": name if ":" in name else "minecraft:" + name, "type": "event"}
    if volume != 1.0:
        o["volume"] = volume
    if pitch != 1.0:
        o["pitch"] = pitch
    if weight is not None:
        o["weight"] = weight
    return o


def one(name, pitch=1.0, volume=1.0, subtitle=None):
    d = {"sounds": [ev(name, pitch, volume)]}
    if subtitle:
        d["subtitle"] = subtitle
    return d


def main():
    sounds_path, lang_path = ASSETS / "sounds.json", ASSETS / "lang/en_us.json"
    sounds = json.loads(sounds_path.read_text())
    lang = json.loads(lang_path.read_text())
    new, subs = {}, {}

    for name, (src, pitch, volume) in BLOCK_SETS.items():
        for part, sub in GENERIC.items():
            vanilla = src[part] if isinstance(src, dict) else f"{src}.{part}"
            new[f"block.{name}.{part}"] = one(vanilla, pitch, volume, sub)

    def mob(key, vanilla, pitch, text, volume=1.0):
        sub = "subtitles.block.generic.footsteps" if key.endswith(".step") else f"subtitles.endoverhaul.{key}"
        new[key] = one(vanilla, pitch, volume, sub)
        if not key.endswith(".step"):
            subs[sub] = text

    # The First's sculk (T19): a Wellkeeper answering a shrieker; a catalyst fed at the well.
    mob("block.sculk_catalyst.well_bloom", "block.sculk_catalyst.bloom", 0.7, "Sculk drinks the well's XP", 1.5)

    # Steps already there got no subtitle: vanilla's footsteps line.
    for k in ("entity.tear_frog.step", "entity.threshold_keeper.step", "entity.seam_crawler.step"):
        sounds[k]["subtitle"] = "subtitles.block.generic.footsteps"

    if len(sys.argv) > 1:
        vanilla = json.loads(Path(sys.argv[1]).read_text())
        missing = [s["name"] for d in list(new.values()) + list(sounds.values()) for s in d["sounds"]
                   if isinstance(s, dict) and s.get("type") == "event" and s["name"].startswith("minecraft:")
                   and s["name"][len("minecraft:"):] not in vanilla]
        if missing:
            sys.exit("not vanilla events: " + ", ".join(sorted(set(missing))))

    sounds.update(new)
    sounds_path.write_text(json.dumps(sounds, indent=2) + "\n")
    for k, v in subs.items():
        lang[k] = v
    lang_path.write_text(json.dumps(lang, indent=2, ensure_ascii=False) + "\n")
    print(f"{len(new)} events written, {len(subs)} subtitles")


if __name__ == "__main__":
    main()
