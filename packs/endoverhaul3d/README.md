# endoverhaul3d

An optional resource pack for End Overhaul: every flat item (food, tools, gear, materials, plants, spawn eggs, every
Draconic Compass frame and crossbow state) gets a 3D model in the inventory and in hand. Items that already place as a
block keep their block model. It ships inside the mod's jar (`build.gradle` copies `pack/` in, `compat/EtfPack` offers it):
players turn on "End Overhaul: 3D items" under Options, Resource Packs. It changes nothing else.

It must always match the mod (Rowen, 2026-12-23). The `build` check on every push and the merge train run
`build.py --check`, which fails when an item has no 3D model of its own or `pack/` is stale.

## A new or changed item

1. Write its model in `gen/items/<group>.py`: a function that returns `mc.model(...)`, and a line in `MODELS`. Give every
   state of it (`overrides`) one too.
2. `python3 packs/endoverhaul3d/gen/build.py --preview /tmp/p.png --only <item>` (needs numpy and pillow), and look at it.
3. Commit `pack/` with it. A sprite or item model changed? Run `build.py` again and look at the item again.

## How it works

- `pack/` is the generated pack (committed so changes diff). Do not edit it by hand.
- `gen/build.py` writes `pack/`; `--zip OUT.zip` also zips it, `--preview OUT.png [--only a,b]` draws a contact sheet
  (inventory view and first-person view), `--check` fails if `pack/` is stale, an item has no model of its own, a model is invalid or a face
  samples only transparent pixels, which happens when a sprite is redrawn under a hand-built model.
- Without a hand-built model an item is its own sprite extruded into rounded pixels (`gen/voxel.py`): something to look at
  while you work, but `--check` refuses it.
- An item whose parent model `build.py` doesn't know stops it: say there whether that parent is flat or 3D.
- `gen/mc.py` has the model helpers (boxes, faces, display presets, validation), `gen/render.py` the preview renderer.
- Two items reuse vanilla textures (phantom membrane); the build reads them from Mojang's 1.21.1 client jar, downloaded
  once to `~/.cache/endoverhaul3d/`. Nothing vanilla is committed or shipped.
- In game: add `resourcePacks:["vanilla","mod_resources","mod/endoverhaul:resourcepacks/endoverhaul3d"]` to
  `run-tour/options.txt`, with `onboardAccessibility:false` if the file is new (any tour, film or play scene then has it), then `scripts/tour.sh pack3d`: every mod item in the inventory, a dozen held in first
  person, and vanilla items held the same way to compare sizes (`client/Pack3dTour`).
