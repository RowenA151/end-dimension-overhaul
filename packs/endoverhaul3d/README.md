# endoverhaul3d

An optional resource pack for End Overhaul: every flat item (food, tools, gear, materials, plants, spawn eggs, every
Draconic Compass frame) gets a 3D model in the inventory and in hand. Items that already place as a block keep their
block model. Load it above the mod's resources; it changes nothing else.

- `pack/` is the generated pack (committed so changes diff). Do not edit it by hand.
- `gen/build.py` writes `pack/`; `--zip OUT.zip` also zips it, `--preview OUT.png [--only a,b]` draws a contact sheet
  (inventory view and first-person view), `--check` fails if `pack/` is stale, a model is invalid or a face samples only transparent pixels,
  which happens when a sprite is redrawn under a hand-built model (CI runs it).
- Items with a hand-built model are in `gen/items/<group>.py` (`MODELS = {item: fn(ctx)}`). Anything else is the
  item's own sprite extruded into rounded pixels (`gen/voxel.py`), so a new mod item is covered the moment it has a
  flat item model: rerun `build.py`.
- `gen/mc.py` has the model helpers (boxes, faces, display presets, validation), `gen/render.py` the preview renderer.
- Two items reuse vanilla textures (phantom membrane); the build reads them from Mojang's 1.21.1 client jar, downloaded
  once to `~/.cache/endoverhaul3d/`. Nothing vanilla is committed or shipped.
- In game: copy `pack/` to `run-tour/resourcepacks/endoverhaul3d`, add `resourcePacks:["vanilla","mod_resources","file/endoverhaul3d"]`
  to `run-tour/options.txt`, then `scripts/tour.sh pack3d`: every mod item in the inventory, a dozen held in first
  person, and vanilla items held the same way to compare sizes (`client/Pack3dTour`).
