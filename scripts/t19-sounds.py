#!/usr/bin/env python3
"""T19 sound pass: writes the new sound events into assets/endoverhaul/sounds.json and their subtitles into
lang/en_us.json. Every event is one re-pitched vanilla sound (docs/16), so nothing here adds audio files; a resource
pack can replace any event on its own. Ambient pools (additions) keep several vanilla sounds, as the older ones do.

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
    o = {"name": "minecraft:" + name, "type": "event"}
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

    # Creatures without a full set: the Ingestor (it had the Brewer's voice) and the Chorus Crawler's feet.
    mob("entity.ingestor.ambient", "block.bubble_column.whirlpool_ambient", 0.5, "Ingestor churns", 0.7)
    mob("entity.ingestor.hurt", "entity.slime.hurt", 0.5, "Ingestor hurts")
    mob("entity.ingestor.death", "block.glass.break", 0.5, "Ingestor shatters")
    mob("entity.ingestor.step", "block.honey_block.step", 0.6, None, 0.8)
    mob("entity.chorus_crawler.step", "entity.silverfish.step", 1.3, None)

    # Weather (T14's kinds): a storm bed and rumbles, the Hush's onset, embers, the swarm's chimes.
    new["weather.storm.loop"] = one("ambient.basalt_deltas.loop", 0.6, 0.5)
    mob("weather.storm.rumble", "entity.lightning_bolt.thunder", 0.5, "Storm rumbles over the Roost", 0.25)
    mob("weather.hush.onset", "ambient.underwater.enter", 0.6, "The End hushes", 0.6)
    mob("weather.ember.crackle", "block.campfire.crackle", 1.3, "Embers crackle", 0.5)
    mob("weather.swarm.chime", "block.amethyst_block.chime", 1.7, "Motes chime", 0.4)

    # Zone beds (docs/16): each biome its own mood, loops where a zone has a bed, richer additions.
    new["ambient.domain.mood"] = one("ambient.warped_forest.mood", 0.7, 0.6, "subtitles.endoverhaul.ambient.mood")
    new["ambient.margin.mood"] = one("ambient.soul_sand_valley.mood", 0.6, 0.6, "subtitles.endoverhaul.ambient.mood")
    new["ambient.wastes.mood"] = one("ambient.cave", 0.5, 0.5, "subtitles.endoverhaul.ambient.mood")
    new["ambient.shelf.mood"] = one("ambient.basalt_deltas.mood", 0.8, 0.5, "subtitles.endoverhaul.ambient.mood")
    new["ambient.kelp.mood"] = one("ambient.underwater.loop.additions.rare", 0.6, 0.6, "subtitles.endoverhaul.ambient.mood")
    subs["subtitles.endoverhaul.ambient.mood"] = "Something stirs in the void"
    new["ambient.margin.loop"] = one("ambient.crimson_forest.loop", 0.5, 0.25)
    new["ambient.shelf.loop"] = one("ambient.warped_forest.loop", 0.8, 0.25)
    new["ambient.kelp.loop"] = one("ambient.underwater.loop", 0.7, 0.3)
    sounds["ambient.domain.additions"]["sounds"] = [
        ev("entity.ender_dragon.flap", 0.6, 0.15, 3),
        {"name": "minecraft:block/chain/break1", "volume": 0.06, "pitch": 0.5, "weight": 1},
        ev("block.chorus_flower.grow", 0.6, 0.12, 1),
        ev("entity.breeze.idle_air", 0.5, 0.1, 2),
    ]
    sounds["ambient.margin.additions"]["sounds"] = [
        ev("entity.ender_dragon.flap", 0.6, 0.12, 2),
        ev("block.sculk.spread", 0.5, 0.15, 2),
        ev("block.sculk_sensor.clicking", 0.6, 0.08, 1),
    ]
    sounds["ambient.margin.additions"]["subtitle"] = "subtitles.endoverhaul.ambient.margin"
    subs["subtitles.endoverhaul.ambient.margin"] = "Sculk creeps; wings far off"
    sounds["ambient.wastes.additions"]["sounds"] = [
        ev("entity.enderman.ambient", 0.5, 0.12, 3),
        ev("block.amethyst_block.chime", 0.3, 0.1, 1),
    ]
    sounds["ambient.shelf.additions"]["sounds"] = [
        ev("block.amethyst_block.resonate", 0.6, 0.35, 2),
        ev("block.amethyst_block.chime", 0.5, 0.9, 2),
        ev("block.beacon.ambient", 1.5, 0.2, 1),
    ]
    sounds["ambient.kelp.additions"]["sounds"] = [
        ev("ambient.underwater.loop.additions", 0.5, 0.3, 3),
        ev("block.bubble_column.upwards_ambient", 0.6, 0.2, 1),
    ]
    # The Enhanced Grove (the Eyrie's own island): played by the server (sound/EyrieAmbience) on top of the grove's.
    new["ambient.eyrie.additions"] = {"sounds": [
        ev("entity.ender_dragon.growl", 0.6, 0.08, 1),
        ev("entity.ender_dragon.flap", 0.7, 0.25, 3),
        ev("block.amethyst_block.resonate", 0.5, 0.3, 2),
        ev("block.chain.step", 0.5, 0.2, 1),
    ], "subtitle": "subtitles.endoverhaul.ambient.eyrie"}
    subs["subtitles.endoverhaul.ambient.eyrie"] = "The Eyrie stirs"

    # The First's sculk (T19): a Wellkeeper answering a shrieker; a catalyst fed at the well.
    mob("entity.the_first.answer", "block.sculk_shrieker.shriek", 0.6, "A Wellkeeper answers the shriek", 0.5)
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
