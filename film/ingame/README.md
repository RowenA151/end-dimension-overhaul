# Filming inside the real game

## The stage (start here)

`film/ingame/stage.py` keeps the game open on a set and films from a short Python file of shots (`film/ingame/films/`, how to write one: top of `studio.py`).
A first time in a new container: `./gradlew runSmokeTest -PsmokeOnly=benchmark` (the world), `film/fresh-fetch.sh` (the player's animations; packs land in
/tmp/packs), a skin at `run-film/film/traveler.png`, and an Iris jar comes by itself with `open iris` (`open iris flat` leaves the 3D item pack out: items as flat as in the bag).

    python3 film/ingame/stage.py open iris                   # once, about 30 s with a warm build
    python3 film/ingame/stage.py draft bench                 # every new or changed shot, small: about 5 s a shot
    python3 film/ingame/stage.py draft bench face            # only that shot, again
    python3 film/ingame/stage.py take bench samples=6        # the real pictures, 1920x1080, only what changed
    python3 film/ingame/stage.py cut bench out.mp4           # pictures, the game's own sounds, music, titles
    python3 film/ingame/stage.py close

1. Write all shots, `draft`, read the list of faults (hidden, cut off, turned away, off the ground, too dark, melts into the background, under the title),
   then look at the one `sheet.jpg` it names. Change, `draft` again: only what changed is filmed.
2. Only when the sheet is right, `take` once. It is the slow step (a second of film: about 40 s at samples=6, without a graphics card), so never use it to look for faults.
3. `cut`. Changing titles, sound or order costs no new pictures, nor does `keep=2.6` on a shot (only its first 2.6 seconds are used).

- Say what a shot shows (`see`, `size`, `start`), not where the camera is: the stage looks for a clear view and logs the side it took. `pin=1` keeps yours.
- **Pictures for showing are taken under Rethinking Voxels** (Rowen's pick, 2026-12-24): `python3 film/ingame/voxels.py` makes `voxels-film` from the pack: lamps that light
  what is round them, bounced light, our main light, and none of the pack's own End (beams, purple fog, stars). `take FILM pack=voxels-film samples=8` on a computer with a graphics card
  (`station.py` does so by itself); without one it takes 10 to 20 s a small picture, so draft with our own pack, which has the same lights in the same places. The edited pack is never passed on.
- How a player moves: Fresh Animations with its Player Extension and Just Expressions (`PLAYER=fm` before `open` for Fresh Moves instead), Better Combat's stances and blows
  (`(1.2, 'traveler', 'attack', 'foe', 'slam')`: right, left, stab, slam, uppercut, wide, back, down, heavy, spin; `BLOWS` in `studio.py`; the blow lands at the time you give).
  An actor keeps the last pose of its last blow until it strikes again: end a fight with `right`, which ends on both feet; after `slam` it stands there with a knee up.
  `(2, 'traveler', 'jump')` is a jump (0.6 s, 1.25 blocks), `(2, 'traveler', 'jump', dict(gravity=.25))` one near a Drift Crystal (2 s, 4 blocks; off a high place it drifts down to whatever `walk` leads to); `(2, 'traveler', 'fall', dict(high=9, back=.35))` a fall that ends there, `back` the share of its speed that soft ground gives back; a height in `walk` is no jump, since a player's feet are always set on the ground.
  Thrown or lifted higher than that: `keys, landing = F.hop(t, from, to, high)` for `walk`, with `off=dict(traveler=[(t, landing)])`, where the heights in `walk` count (`films/pl_duskcap.py`).
  `films/moves.py` shows them: draft it with `fps=12` after a change.
- **Acting** (`acting.py`, over whatever pack moves the player): `act=dict(name=[(1, 'point'), (2, 'mood', 'shocked'), (2.5, 'look', 'dragon'), (3, 'shrug', dict(size=1.5, quick=.15)), (4, 'rest')])`.
  34 gestures with bent elbows and knees, 13 moods, looks, blinks; a gesture may also be a dict of angles. `films/act_gestures.py` shows them all: draft it after a change there.
  Faces come from `face.py`, which takes eyes and mouth off a skin (`F.player(name, skin='ari-deep.png')`: any of the game's nine faces, `-wide` for the broad ones) and draws ones that move.
  Speech: `says=dict(name=[(.3, 'b5_dad')])` is a line of `film/audio/friends` with its voice, any other text only moves the mouth.
- **Creatures on cue**: `F.puppet('mole', 'endoverhaul:shardmole')` walks and looks as a player does, `facts=dict(mole=[(0, 'hold', 'idle'), (1, 'hold', 'dig_in')])` keeps it in a clip (also two at once:
  `'roar+perch_idle'`), `act=dict(mole=[(1, dict(bones=dict(jaw=[30, 0, 0])), dict(quick=.1))])` turns single bones on top. A dragon's height counts from its chest: give `walk` four numbers and `off`
  (`films/act_beast.py`; `films/act_cues.py` for small ones). Give such shots `eye` and `look` yourself: the stage measures a creature by its box, not by its looks.
- **Light within a shot**: `light=dict(over=[(0, dict(exposure=.4)), (2, dict(exposure=1, key=[60, 30]))])` moves any dial; `lamps=[dict(of='traveler', at=[0, 1.5, 1.6], color=[3, 1.6, .6], reach=9, flicker=.2)]`
  are up to two lamps that go along with an actor (`lamp0`, `lamp1` in `over` dim them). `films/act_light.py`. In the End only: in the Overworld the lamps and `key` do nothing under Rethinking Voxels.
- **How much** (Rowen, 2026-12-24: "overblown, overdramatic, and don't really fit"): act small. Moods and settling are toned down by themselves; use the quiet poses (`hand`, `little_shrug`, `tilt`, `nod`, `lean_in`, `turn_away`, `map`),
  one or two a shot, and let people mostly look at who speaks. `Film(..., flair=1)` gives the full cartoon. Creatures do what the game has them do: no `bones` made up for a film.
- **Voices** (`says`): the cut takes the recording room's ring out, puts each voice where its speaker is in the picture and lowers the music under it. Show the speaker's face, or nobody knows whose voice it is: let them look past
  the camera's side of the other one (`TO_BETT` in `films/act_hill.py`). `bed='film/audio/sfx/hill.mp3'` is open air; puppets' steps are given by `sound`.
- **In the Overworld**: `dim='minecraft:overworld'` on a shot; the sun is the game's (`setup=['time set 1500', ...]`), the clouds are the Better Clouds mod's (Rowen, 2026-12-24), and Rethinking Voxels' own are off.
  Drafts in our own pack have a dark sky there: it was made for the End. `films/act_hill.py`.
- Two ways to move in one picture: `F.player('tuck', moves='fm')` goes by Fresh Moves while the others keep Fresh Animations.
- `python3 film/ingame/voxels.py high` makes `voxels-high`: the same with the settings turned up (and less key and sky light, which its stronger bounce would turn to glare on pale ground) (sharper shadows, stronger bounced light, longer rays, relief on blocks). `films/act_compare.py` shows both.
- Pace (blocks a second, the way in `walk` over its time): up to 2.5 is a stroll, from 3.2 the animations jog, from 5 the player sprints. Stroll unless the scene is a chase or a fight.
  The films taken before the evening of 2026-12-24 show a run at any pace: the game was told a far too great speed.
- Things in 3D: the skin's hair, boots and belt are lifted to its outer layer by `skin.py` on every `open` (`traveler-deep.png`), which the 3D Skin Layers mod builds up in cubes. Vanilla items
  come from the MB-3D pack (`ITEMS=name,name` before `open` for other packs in /tmp/packs), our touch-ups to them are in `items/`, and the End's own from our 3D pack.
- Light: every film has a main light that casts shadows, `light='low'` (or `pale`, `deep`), changed for one shot with `light=dict(key=[70, 26])`: where it stands,
  degrees to the right of the camera (0 behind it, 60 to 120 from the side, 150 nearly against it) and degrees up. Low means long shadows. Faces and things in the hand want
  50 to 70. The other dials (`sun`, `sky`, `fill`, `rim`, `shafts`, `haze`, `exposure`) are in `LOOKS` in `studio.py` and `pack/shaders/lib/stage.glsl`.
- Gear: `F.item(tag, 'minecraft:mace[...]', [x, z], turn=90)` is an item by itself in the air (`flat=True`: lying), `F.stand(tag, [x, z], chest='...')` an armor stand,
  both for a shot's `cast`; `F.again('shot', 'shot2', ...)` films the same framing with something else in it. Example: `films/rack.py`.
- Places: `stage.py find duskcap well` prints where the nearest biomes and structures of those names are; a shot takes `at=[x, y, z]` and is filmed there (land that
  was never seen is made first), `see=[dict(at=[0, 4, 0], high=11, wide=16)]` frames the land itself. Example: `films/places.py`. `cut FILM out.mp4 loop=1` makes a loop.
  A place holds only for the land it was found in: a change to world gen moves dungeons and lifts the ground, and the camera then stands in rock ("camera inside a block" in a draft or take; `station.py` names such shots of its run at its end).
  So after pulling one, draft each film once in a new world before its take. The films of 2026-12-24 were found in the land before the rolling hills: to film `dg_upturned`, `dg_keeper`, `dg_fallen_spire`, `dg_hive_spire`,
  `dg_sporehall`, `enderman`, `brewers`, `dustcake`, `ho_uses` or `ho_home` again, first `git revert --no-commit 9780e554` (as long as that applies) and make a new world, or find them new places.
- A shot may ask for more time before it begins (`preroll=6.4` seconds, 1.2 otherwise), for what takes long to come about. Example: the falling crystal in `films/dg_hive_spire.py`.
- In the air: a creature's place with three numbers is exactly there. `F.school('ray', 'endoverhaul:skyray', 14, at, to, base)` makes a school that swims from `at` to `to`; `F.glider('flyer')` is a player on
  open wings whose way is a shot's `fly=dict(flyer=[(time, x, y, z), ...])`; with `beside=dict(flyer='ray0')` those places count from where that creature is as the shot begins (keep the shot's `at` near the
  school, or the first second is lit wrongly). Wild creatures are gone at once when the traveler is more than 128 blocks off: park them near (`walk`). `gametime=40000` for a film keeps the drifting clouds
  the same in every take. A particle within 2.5 blocks of the camera is not drawn. A creature does something of its own by `(t, dict(do='call', tag='veilwing', what='goFeed'))` (a public method of it; `company.visit` is one of what its `company()` gives), and swims to another by `do='go'`. `args=['idle_tend', [x, y, z]]` hands such a method words, whole numbers and places (these, and `pos`, in the world's coordinates); `do='blink', pos=` sends an Enderman elsewhere so that others notice;
  `do='arrow', **{'with': 'traveler'}` shoots at it from there (a sky dragon only rolls away while it hunts: `what='hunt'` first). A chained Stilled tries to blink no sooner than 10 s after it appeared, a Shellward peeks no sooner than 5. Examples: `films/cityfolk.py`, `films/dodge.py`. `ask "flat x y z r"` lists
  level places up there. `far=16` on a shot draws 16 chunks round the camera instead of 9 for as long as it runs, for a view down from the sky (slow in the cloud). One dive through all three layers: `films/trailer_dive.py`.
  `along=dict(flyer='ray0')` in place of `beside` keeps those places counted from the creature all through the shot;
  `watch=dict(traveler='lance')` turns an actor to whichever of lance0, lance1 ... is about to strike; `facing=0` counts the camera's side from that heading instead of the creature's own. Two config keys
  can share a name: write `skyfish.fleeRange`, or the setting lands on another creature. A school keeps to its spot with a small `radius` in `F.school`; what wild creatures do differs a little in each take, so look at every take. Example: `films/eco_sky.py`.
- Other places: `dim='endfilm:old_end'` is the End as the plain game makes it, with its towers, for as long as the stage is open (`films/trailer_old.py`); `dim='minecraft:overworld'` works too, and `stage.py ask "in DIM COMMAND"` runs a command there.
  `dim='endoverhaul:lattice', trip=[x, z, to x, to z, ticks flown]` puts the camera on a real Lattice flight (it ends by itself after about 300 ticks), and `scope=1` looks through a spyglass with First-sight, which names the stars (`films/trailer_stars.py`).
  Film the plain End and the stars with `pack=none`: a light pack paints a sky of its own over them.
- Flights are shot like everything else: `F.glider('flyer', bank=1.2)` on a way of keys leans into every bend by itself, and a camera of the film's own goes along beside it (`eyeOf`, `atOf`) or stands where it passes
  (`flight` in `films/trailer_dive.py`). Rowen does not want the game's own third person in a trailer (2026-12-25), so `F.pilot` below is only for showing how a flight mod plays.
- Several takes in one picture (only in a film that reel.py cuts): `split=[panel, ...]`, each with its box, its take and the moment it slides in (`split()` in `cutting.py`, act `hype` in `films/trailer.py`).
- Flying with Aileron itself: open the stage with `AILERON=1` and use `F.pilot('name', seconds, (x, y, z), ...)`. The game's own player flies past those places (the world's own) by the game's physics and keys, seen by its own
  camera, so Aileron's lean, dash (`dash=[1.2], charges=3`) and campfire launch (`crouch=[-1, 2]`, starting on the fire) are its own; `front=1` looks back at its face. The way only steers it: a flight takes its own time, slows as it climbs, and
  lands on what is in its way. The log says where it is every half second (`FILM pilot`), and `TOUCHES THE LAND`. For a glider on fixed keys `soar=1` leans the picture by Aileron's formula,
  `blast=dict(flyer=[(a, b)])` is the start off a campfire and `trail=` its smoke.
- In the cut only: `gamma=1.4` brightens a night sky, `glass=1` sets the frame of a spyglass round a shot, `count=[(seconds, height), ...]` runs a height along in the corner.
- Several creatures that act together on time: `films/hard_crabs.py` (two trade houses, answer the breath, hide), `hard_chimes.py` (a pack round a player), `hard_veil.py` (a stoop, a catch, two that change places). All they do is the game's own;
  the film only picks the moment, and `generic.movement_speed` 0 in the nbt keeps one from strolling off before it.
- Riding: `F.mount('drifter', 'endoverhaul:void_drifter', nbt='...')` is a creature and the player on its back, seated where the game seats them. Its way is a shot's `fly`, like a glider's; `facts` tells what
  the game would show of it (a charge, a one-off clip), `off` is when the rider is not in the saddle, `heads` turns the rider's head. Only seen: the server knows nothing of them, so cast a real creature for
  feeding and the like. An `off` that reaches before a shot's start hides the rider in the shot before it. Example: `films/ho_riding.py`.
- Rooms and halls: `stage.py ask "halls hollow_pith"` lists the nearest trial dungeons of a look room by room (Trial Core, vaults, ways in), `ask "pieces X Z"` every piece of
  the structures at a place, `ask "undercrofts X Z 40"` the rooms under the 40 End Cities nearest there, `ask "cities X Z 30"` the altar, gravity lifts and End Ship of each of the 30 (`films/pl_city.py`), `ask "sky X Z R"` what hangs in the sky within R blocks (a Roost's crags and nest, Halos, Moults, brood rocks, Shoals), `ask "bells X Z 8"` the Kelp Bells in the 8 squares each way, `ask "endoverhaul locate aerie"` (`observatory`, `skyruin`) the sky's. The stage's search for a camera finds rock in there, so give the camera's
  places: `F.room('store', 4, at=[286, 43, 4430], eye=[(0, -2.5, 2.6, 0), (4, -1, 2.2, 0)], look=[2, 1, -1.5], light=LOOKS['halls'])`. An actor does
  `(1, 'traveler', 'touch', (270, 43, 4430))`: a right-click on that block (coordinates of the world), which wakes a real Trial Core or opens a vault; `ready` in place of `touch` only
  makes that block new, so that a Core rests and a vault shines before it is opened; `heave` on a Core whose trial is under way sends one pulse over the floor,
  `(1, 'traveler', 'lift', {'pos': CORE, 'to': [x, y, z]})` sets off a lift on that spot (`films/dg_upturned.py`). A shot with `after='touch'` goes on
  from the shot of that name: no creature is sent away in between, and the two are filmed again together.
  Example: `films/dg_hollow_pith.py`.
  `(.4, 'traveler', 'gust', {'pos': CORE, 'from': [x, y, z], 'to': [x, y, z], 'warn': 40})` blows a trial's pushing beam along that line while the trial is on (`films/dg_long_road.py`, which also shows how to hold back the trial's own waves).
- `!! traveler WALKS ON AIR (1.0 to 2.5 s)` in a list of faults: a player who stays level with nothing underfoot. The land changed under an old place, or the shot needs `flip`. `ask "heights X Y Z 9 1"` finds the ground;
  `reel.py` will not cut such a shot, nor one with `!! dragon GOES BACKWARDS`. An actor that is a creature looks along its way by itself once it moves, so give it no `aim` for that. `carried=dict(rider=[(.4, 3.6)])` says that a beam does carry them just then, or that they go backwards on purpose (a blast, a dodge). `flip=dict(traveler=[(0, 4)])` has a player hang head-down for that time, feet at the walk's height + 1.8 (a ceiling of Upfall crystals: `films/pl_inverted.py`).
  A player without `floor` falls, never runs, wherever nothing is underfoot; a `F.swimmer` lies flat and swims.
- A player who climbs, jumps or falls: a second actor without `floor` and with `feel=1`, whose path gives every height; the game sees it on the ground only where it stands on
  something, so the pack's climb and fall play. Example: `climber` in `films/pl_kelp.py`.
- `(1.5, 'traveler', 'mine', (x, y, z))` breaks a block with what is held (an urn with a sword spills what is in it); `ask "ribbons X Z R"` lists the Wayposts and wind fins within R blocks. Example: `films/pl_ribbons.py`.
- A Ragwing's nest: `ask "ragnests 5"` lists the nests nearest the spawn; `{"do": "home", "pos": [x, y, z], "state": "living"}` lays the one there new, its Brood Heart `living`, `waiting`
  (its dragon is dead) or `soon` (dead, and the next one nearly due), and keeps the game's own dragon away, so the shot casts its own. Do it before the shot starts. Example: `films/pl_nests.py`.
  `(.4, 'traveler', 'hole', {'pos': CORE, 'to': [x, y, z]})` lays the trial's one blink trap there while the trial is on; whoever stands on it is gone 0.7 s later, so cut the walk there (`films/dg_lantern_crypt.py`).
- Caves: `ask "caves heart 3"` (any part of a cave biome's name) lists the nearest three with their middle, reach, roof, shaft, niche and giant crystals; `ask "plan X Y Z 16"` draws the floor round any place as steps from Y,
  `ask "blocks X Y Z 20 moth_roost"` finds blocks by a part of their name. `F.lifted('rider')` is a player off the ground whose walk's heights count, for whoever rises or sinks. Example: `films/pl_caves.py`.
- The deep void: `ask deep` lists the shoals, lakes, air bell, fall, sunk ring, fallen crags and the Bone Shoals nearest the spawn Eyrie, `ask "open water X Z R"` where there is room to swim,
  `ask "heights X Y Z R STEP"` a map of the ground (s: sculk).
  `F.swimmer('name')` swims along a shot's `fly`; `dict(do='breath', tick=200)` sets the fallen dragon's breath so many ticks into its run (it leaves the jaws at 260);
  `dict(do='charge', pos=[x, y, z])` sends a charge over the sculk from that block to the ring. Example: `films/pl_deep.py`.
- A First well: `ask "wells X Z R"` lists those within R blocks with their age (failing BORDER, COMMON, grand OLD). With the Heart's place: `(-.9, 'traveler', 'well', HEART)` fills it and makes the First of the
  shot its own (one needs `Role:"wellkeeper"`), `asked` puts what the Wellkeeper wants today in the actor's hand and `answer` hands it over; `(.8, 'traveler', 'throw', {'item': ..., 'to': [x, y, z]})` is an offering,
  `sink` (`ticks`, under 30) then `swallow` takes whoever stands in the liquid, `surface` is the coming out. `begin` works for the First's own goals (`VigilGoal`, `RimGoal`). Example: `films/pl_well.py`.
- Another dimension: a shot takes `dim='endoverhaul:dead_lattice'` (everything else as usual). `ask stray` (or `"stray grotto"`, `crystal`, `lantern`, `heart`, `breach`) finds the nearest Stray Doorway
  of each cave, makes the Strayed Hall behind it and lists its platforms, doors, cores and vaults. The halls are only made then, in that order, so a film of them has `first='stray'`. A plain command in `does` runs in the Overworld: put `execute in ... run` before it. Example: `films/dg_strayed_halls.py`.
- A dragon that attacks by itself: `(t, dict(do='assault', tag='dragon', what='STARFALL_DIVE', **{'with': 'traveler'}))` begins one of the Sovereign's own attacks (`BREATH_SWEEP`, `TALON_RAKE` ...) and makes a summoned dragon its domain's own, or it would be gone after five seconds (`films/trailer_own.py`).
  Killing it breaks up the storm over its land for good: film that last, or in a copy of the world.
- One of the First speaks over a shot: `voice=[(second, who, words, file)]`; words on the picture or on black: `card=[(from, to, words, style)]`, `black=1`. A long film out of many others' shots is a plan like `films/trailer.py`, cut by `film/ingame/reel.py`.
- Older land for dungeons and caves whose place has moved: `station.py ... overlay=FOLDER`, or `film/ingame/overlay.py FOLDER` (region files of an older world laid into the film world).
- With a graphics card: `python film/ingame/station.py FILM samples=8` does everything on that computer and packs the pictures.
- `pack='none'` films the plain game, `pack='NAME.zip'` another shader pack from `run-film/shaderpacks`.

## The director underneath

`src/director` is a small client mod (`endfilm`, never part of our jar) that plays a scene file in a real world and writes it out picture by
picture. It holds the game's clock still between pictures, so a slow shader pack costs time, not smoothness. Actors are real entities that only the client
sees: each stands exactly on its curve in every picture while the game (GeckoLib, Fresh Moves) animates it, and the game itself puts items in hands.

- Stage: `python3 film/ingame/fall.py run-film/film/scene.json fps=4 samples=2 width=640 height=360 firstWait=60 wait=10 [firstShot=8 lastShot=9]`,
  then `scripts/director.sh` (software renderer, no shaders, 5 to 25 s a shot). Pictures: `run-film/film/out/sNN_NNNNN.jpg`, `DONE.txt` at the end.
  It needs a world at `run-film/saves/film` (a smoke-test world with the place generated) and `run-film/film/traveler.png` (the traveler's skin).
- Film: `./gradlew directorJar`, put `build/libs/endfilm-*.jar` in a pack's mods and `film/` (`GO`, `scene.json`, skin) in its folder. With `film/GO` there,
  filming starts by itself 3 s after a world opens and the game closes at the end.
- Cut: `python3 film/ingame/cut.py PICTURES FPS OUT.mp4` joins the pictures and adds the film's voices, music and sounds (`film/mixes/g05.json`).

A scene file: `origin`, `fps`, `samples` (pictures averaged into one: motion blur, and rest for a shader's temporal passes), `shutter`, `preroll`, `width`,
`height`, `firstWait` and `wait` (ticks for land to load), `firstShot`, `lastShot`, `setup` (commands), `events` (`[time, command]`), then:
- `actors`: `type`, `nbt`, `skin`, `slim`, `wear`, `from`, `to`, `light` (lamp light that falls on it, as from its lantern), `ground` (time it runs on ground), and
  curves of `[time, values...]`: `path`, `face` (yaw, pitch; otherwise along the path), `spin` (yaw, pitch, roll about its middle), `look` (head).
  `ride` with `rideFrom`, `rideTo`, `rideEase` and `seat` puts it on another actor.
- `shots`: `t`, and curves timed from the shot's start: `eye`, `at`, `fov`, `roll`, `shake`. `eyeOf`/`atOf` count from an actor, `eyeLocal` turns with it,
  `eyeLag` follows it late. For a face on a mount, hang the camera on the mount, not the rider.

What the game itself is to do (since the enhancements film, `film/ingame/enhance.py`, cut by `enhance_cut.py`):
- An actor with `"acts": 1` has an understudy: a fake player on the server in the same place, so creatures see it and its items work. Events for it are
  objects instead of commands: `{"do": "attack", "by": actor, "at": tag}`. Acts: `hold` (`item`, `slot`), `carry` (`item`, `n`), `swing`, `attack`, `give`
  (uses the held item on the entity tagged `at`), `use`, `release`, `stop`, `crouch` (`on`), `airjump`; `"off": 1` for the other hand.
- `{"do": "setting", "name": "moteEatChance", "value": 1}` changes one of the mod's config values for this film only (`feud.everyTicks` where a name stands in two
  groups), for something that happens too seldom to wait for. It is set back when the film ends.
- `{"do": "age", "ticks": 77, "every": 400}` moves the world on to the next age that is 77 ticks past a multiple of 400, for what comes round by it, as a First well's beat does.
  It never goes back, since creatures time their blows by it. Example: `films/pl_margin.py`.
- `aim` is a curve of the place an actor looks at; it turns body, head and shots. Two keys at the same time are a cut.
- Every sound the game plays is written to `out/sounds.tsv` with its scene time, place and the camera's, so the cut can use the game's own.
- The lineup's stills come from the same stage: `only=gear-upfall,charge-moonfish fps=4`.
- Give each shot its own stretch of the clock, and summon creatures on the ground's real height: one block too low and they suffocate, flashing red.
- The game dies a few seconds after it opened, without a crash report (`exit value 132`): the graphics driver's cache was made on another machine. Delete `~/.cache/mesa_shader_cache` and open again with `MESA_SHADER_CACHE_DISABLE=true`.

Credits, wherever a film made with them is shown: Fresh Animations and its Player Extension by FreshLX, Just Expressions by saphire.vt (CC BY-NC-SA 4.0), Fresh Moves by IthanMendoza (CC BY-NC-SA 4.0), Better Combat by ZsoltMolnarrr, MB-3D Items Pack by mbanders (MIT),
Rethinking Voxels by gri573 on Complementary Shaders by EminGT, Better Clouds by Qendolin. No pack files here.
