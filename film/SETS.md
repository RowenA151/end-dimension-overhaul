# The Same Door: how the film is built, and what each set needs

Stage: `film.html` loads look.js, ../book/world.js, ../book/more/actors.js, stage.js, hero.js, post.js, then `scenes/<sNN>.js`. See `scenes/s01.js` for a whole scene.
Look: `export NODE_PATH=$(npm root -g); node shoot.js s01b stills 1.5,7,16` writes /tmp/film/s01b.jpg (seconds). Film: `python3 render.py s01b`.

A set is `film/sets/<name>.js`: `window.SETS = window.SETS || {}; SETS.name = {look:{...}, build(X){ ...; return marks; }, tick(t, X){ optional: flicker, drift }};`
- `build` only places scenery and standing lights (X.put, X.land, SET.*, X.lamp). The scene places the cast, camera, sounds and story effects.
- `look` holds sky, fog, key light, shaft, bloom (defaults: LOOK in stage.js; keyAt sets where the shadows and shafts come from).
- marks are block positions `[x,y,z]` where y is the ground's top: hero start and path, creature spots, camera spots with clear lines of sight.
- Blocks are centred on whole numbers in x and z, and a block put at y fills y-1 to y. X.lamp strength is multiplied by 9, so .3 is a lantern.
- Screen is 1280x576 (2.22:1). Keep a clear lane for a low camera; tall things near the lane hide the hero. Subjects lighter or darker than what is behind them.
- Colours: teal sky, pale End Stone, violet and star-gold accents, no red or orange beyond torches.

| Set | Scene | Needs |
| --- | --- | --- |
| deep | 5 The Fall | Island's broken rim seen from beside and below; a long drop of drifting shards and hanging tethers (hero falls 120+ blocks, camera beside); deep shoals with sculk below, almost black, small cyan lights; two or three Hanging Waters (floating lakes) to fly through and past. Loneliest place in the film. |
| keeper | 7 The Keeper | The stronghold's threshold hall: round arena about 26 across, Shellward alcoves, dead great portal at the back, raised step at the entrance, pillars the hero can hide behind (four, breakable). Cold light from above at the centre; frames' eyes as teal practicals. |
| eyrie | 8 and 9 | The dragon's island: five Spires with gravity crystals and End Crystals (heights 24 to 44), chains from the Chain Posts to the centre, a scarred open ground about 60 across, the storm wall round the horizon. 8 is bright and cold with cloud racing; 9 the same place, storm closed in, near dark, lit by lightning and by the breaking chain. Give 9 as a second look and a `tick`. |
| sky | 10 The Sky | Above the cloud deck at first light, the one warm scene: roost crags, halo isles, cloud banks to fly between, long lanes about 200 blocks. And the grove at the Heart, dim, that comes back to life at the end (two states). |

## The player and vanilla mobs: Fresh Moves
Run `film/fresh-fetch.sh` once (packs go to /tmp/packs or $FRESH_DIR, never into the repo). `film/fresh.js` is a small CEM player: `FRESHRIG(jem, material, {skip})` builds the pack's model and compiles its own formulas; `run(env, pose)` takes the vanilla pose (game units and axes) and gives back the pack's. `hero.js` shows the whole hook-up: scenes set the vanilla pose on `P.parts`, `fresh()` runs last in the frame. Eyes, blinks, breathing, walk and sprint come from the pack. `P.raw = true` keeps a hand-made body pose (falling, riding) and still runs the eyes.
Credits every video needs: Fresh Moves by IthanMendoza (CC BY-NC-SA 4.0), Fresh Animations by FreshLX.
Narration: `audio/vo/lines.json` holds each line's captions and their times. No "not X but Y", lists of three, dramatic fragments or neat closing sayings (Rowen, 2026-12-22): the narrator is one particular old wellkeeper with bad knees who counts visitors.

## Overworld sets (the friends' series)
`sets/blocks.js` adds vanilla blocks and block states the book does not have (stairs by direction, doors, beds, chests, crops). It is made by `film/blocks.py <unzipped 1.21.1 client>`; load it after kit.js.
`sets/village.js`: Nettlecombe. `SETS.village` (late afternoon), `SETS.village_dusk`, `SETS.village_dawn` are one place in three lights, so marks are the same in all. Test scene: `scenes/x11.js`.
- `X.vl.hammer.visible`, `X.vl.scarf.visible`: the two hooks in the smithy. `X.vl.night` 0 to 1 lights windows and lanterns; `X.vl.smith` the forge.
- `X.vl.sun([x, z])` moves the sun's shadows; call it with [4,-50] for the hill, [0,-4] for the green, [0,-20] for the gate.
`sets/overworld.js`: trees, far hills, clouds, water and plant light for any Overworld set; load after blocks.js.
`sets/satellite.js` (test scene `scenes/x12.js`): the mod's stronghold. x is the game's x less 11, z the same; z- is out, z+ is in.
- `SETS.satellite_out`, `SETS.satellite_out_dusk`: the hillside, gatehouse and pillager camp, ground at y 0. Set `X.noCamp = true` before build to leave the camp out.
- `SETS.satellite`: every room, floors at y 0, the ground outside at y 14. Use `cave:true`. Shoot the mouth from outside with satellite_out.
- `X.st.lit` 0 to 1 lights the frame, `X.st.eye.visible` is its last Eye, `X.st.fire` 0 to 1 all torches and lanterns.
- `marks.run`: 40 points from the frame's step to daylight. Doorways and corridor are 3 wide: run two by two, or use `marks.lanes` (x offsets) in single file through doors.
`sets/arrival.js` (test scene `scenes/x13.js`): the room on the End side, same frame switches. Needs satellite.js.

## The lore saga: `city.js` and `ancient.js`
Both use `sets/structures.js`, the game's own structure templates (made by `film/blocks.py`; `SET.tpl(X, name, x, y, z, {keep, into})` in kit.js places one). Load: kit, blocks, structures, overworld, satellite (its small frame, for ancient), then the set. Test scenes: `x14a`, `x14b`.

**`SETS.city`**: the End City going up in the clear purple End. Towers and ship seen from +x, everything runs along z.
- Marks: `lane` (two ends, 24 long, walk along z at x 15), `builders` (five places, facing the towers), `stacks` (tops of the block piles), `ender` (8 blocks out from the lane), `ledge` (the finished tower's roof), `openTop` (middle of the lowest open course), `doorA`, `doorB`, `bridge`, `ship`. `cams`: lane, laneLow, up (looking up the tall tower), ender, wide, ledge, work (level with the open courses), ship.
- `X.ct.build` 0 to 1 lifts the last courses into place one at a time. `X.ct.set` is the course that landed in this frame, else -1: hang the sound on it.

**`SETS.ancient`**: the game's Ancient City centre with its great empty frame, nearly black. Walk in along +x.
- Marks: `walk` (16 long, z 0), `threes` and `stop` (where the three start and end), `frame` (its middle), `sill`, `small` and `atSmall` (the First's lit frame beside the way). `cams`: behind, low, inside (from the great frame looking back), small, side.
- `X.st.lit` is the small frame, 0 to 1. `X.an.wake` 0 to 1 stirs the sculk and the light behind the frame. Use `cave:true` on the scene.
