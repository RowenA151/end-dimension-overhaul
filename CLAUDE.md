# End Dimension Overhaul: notes for agents

NeoForge 1.21.1 mod (mod id `endoverhaul`, package `io.github.rowena151.endoverhaul`), JDK 21, ModDevGradle.
The design plan lives in `docs/` (start with `docs/15-build-order.md`); `docs/FULL-PLAN.md` is the whole design (generated).

**Read `docs/THEME.md` (the theme bible) before any work.** It holds the standing design rules (colour, ground,
biomes, usefulness, scope, compat); reviewers check every PR against it.

## Build and test
- `./gradlew build`: compile + JUnit tests (`src/test`, pure logic: lattice, scaling).
- `./gradlew runGameTestServer`: headless server that runs every `@GameTestHolder("endoverhaul")` test in
  `gametest/` and exits non-zero on failure. Templates live in `src/main/resources/data/endoverhaul/structure/`.
- `./gradlew runGameTestServer -PgameTestOnly=text`: only the tests whose name holds the text (several: `text,text`), for a quick local check; CI runs them all.
- `./gradlew runSmokeTest`: dedicated server on a fresh normal world (seed 20261214) that runs `gametest/SmokeTest`
  and exits non-zero on failure (`-PsmokeSeed=N` for another seed, `-PsmokeOnly="text|text"` for only the checks whose name holds a text; `scripts/smoke-seeds.sh` runs the eight CI seeds). Needed for anything the superflat game-test world can't show (End terrain, dimension overrides).
- `./gradlew runSmokeTest -PsmokeOnly=leakwalk`: a player flies 4,000 blocks of fresh End on a ticking server, and it fails if the chunks left behind stay in memory (the other smoke checks run inside one tick, so their heap says nothing about that).
- `scripts/tour.sh [stop-prefix ...]`: screenshot tour under Xvfb (`client/ClientTour`): makes a world with the smoke test, copies it
  to `run-tour/saves/tour`, runs `runTourClient` once per prefix (e.g. `dome rough biome`); shots land in `run-tour/screenshots/`.
- `scripts/tour.sh perf` (or `perf-domain`, `perf-look` (the head turning), `perf-storm`, `perf-sky`, `perf-skyfly`, `perf-beasts` (every dragon and Wyrm at once), `perf-crowd` (four of every smaller creature), `perf-waters`, `perf-fly`): stands in the busiest places and logs a `TOUR PERF` line for each: server tick, frames, entities, particles (`client/PerfTour`). Without a GPU, judge frames by a JFR profile (`-PtourJvmArgs`), not by their time.
- `scripts/tour.sh starfall`: a Starfall from the ground, the sky and the deep void, one star followed down to where it lies (`client/StarfallTour`).
- `scripts/tour.sh citylift`: a real player rides an End City's gravity lifts, up the tower and out to the End Ship, and logs where each ride lands (`client/CityLiftTour`).
- `scripts/tour.sh cityclimb`: a survival player walks and climbs three End Cities from the ground floor to the altar on real keys and logs every fall (`client/CityClimbTour`, the way from `gametest/FootPath`). It keeps the cities it made in `run-tour/saves/tour`: copy a fresh smoke world there after changing a city.
- `scripts/tour.sh halls-<arena>` (or `halls-gate`): every room of the nearest trial dungeon of that look; `-PsmokeOnly="Trial halls"` walks each to every vault (`-PsmokeJvmArgs=-Dendoverhaul.halls=32` for more).
- `scripts/tour.sh st-ragnest`: three Ragwing nests as they lie on their land; `-PsmokeOnly=Ragwing` checks them. A new feature or structure on open land asks `EyrieGen.onWildNest` first.
- `-PsmokeOnly="made all at once"` makes several End Cities at once and checks lifts, altars and a way up on foot; `-PsmokeJvmArgs=-Dendoverhaul.manyCities=8` for eight of each state (also with `-PwithC2me`).
- `python3 scripts/mob-sounds.py [creature ...]`: renders the creatures' sounds (numpy + ffmpeg) and writes sounds.json and subtitles. Build every sound from the CC0 recordings in `scripts/sound-sources/`, not from synthesized tones; a blow's sound hits at 0 s, a charge-up lands when `sound/ChargeSounds` says, big feet and wings are timed by `sound/MotionSounds`; a new recording must be CC0 and get a line in its `CREDITS.md`. A new creature gets its sounds there; borrowing a vanilla creature's fails `SoundAssetsTest`.
- `python3 scripts/models/eyrie_sovereign.py && python3 scripts/models/eyrie_sovereign_anims.py && python3 scripts/dragon-age-textures.py`: the Eyrie Sovereign's body, skin and clips,
  in that order (then `scripts/etf-pack.py`). The Ragwing's are `ragwing.py` and `ragwing_anims.py`, the Veilwing's (`sky_dragon`) `veilwing.py` and `veilwing_anims.py`: both start from the Sovereign's moves and restyle them. The Eyas's (`young_dragon`) are `eyas.py` and `eyas_anims.py`. The Wyrm's are `wyrm.py` and `wyrm_anims.py`, the Elder Wyrm's `elder_wyrm.py` and `elder_wyrm_anims.py` (parts in `serpent_body.py`, clip writer in `serpent_stage.py`): their clips leave the spine alone while they swim, `anim/motion/SerpentMotion` bends it along the path the head took. `dragon_body.py` paints and builds big bodies, `dragon_stage.py` writes clips (feet by IK). In the game `anim/motion/DragonMotion` chooses and
  blends the clips instead of GeckoLib's controllers (`client/DragonPoser`); one-shots go through `ClusterDragon.playAction`. Film it: `scripts/film.sh sovereign` (`wyrmswims` for the Wyrm, `elderrides` for the Elder Wyrm).
- Every creature also breathes, stirs and murmurs between its calls: a row in `sound/SmallTable` (which, how often, its mouth bone) and recipes in `scripts/small_sounds.py`, played by `client/SmallSounds`; `SoundAssetsTest` fails for a new creature without them. Hear one with `PLAY_AUDIO=1 scripts/play.sh mob_<creature>` (or `herd_<creature>`). One-off clips (greet, play, yawn, shake, `idle_*`) sound by the words in their name, timed from their own keys (`sound/ClipTable`); `moments_<creature>` plays some in turn.
- `python3 scripts/world-sounds.py [name-prefix ...]`: the same for biome ambience and weather. Every biome has its own bed and far-off sounds; a new biome gets its recipe there (`SoundAssetsTest` checks).
- `python3 scripts/block-sounds.py [set ...]`: the same for blocks: a break, step, place, hit and fall for each family. A new block goes in `registry/BlockSounds` (or names a `ModSounds` type itself); a vanilla block's sounds fail the game test `everyBlockSoundsLikeTheEnd`.
- `scripts/music/tracks.py [piece ...] | --catalogue`: renders the End's music from recorded instruments (`scripts/music/fetch.py` gets them; numpy, scipy, soundfile, ffmpeg) and writes music.json and sounds.json (docs/16).
- `scripts/tour.sh sling`: the slingshots drawn with the real use key, in the hand and from outside, and what each shot does as it lands (`client/SlingTour`; art and hand models: `scripts/slingshot.py`).
- `scripts/drifter-clip.sh`: films a ridden Void Drifter with the real keys (feeding, glide, plunge, swoop, swimming; `client/DrifterRideTour`) into `run-tour/film/drifter/`. Needs a tour world.
- `scripts/film.sh edge-<crawler>` (`seam chime chainbound chorus nymph hatchling`): a Crawler over a wall, on the brink, over slabs and up a pillar. Its lean and foot holds are `anim/grip` (pure) and `client/CrawlerGrip`, laid over its clips; a climb clip still turns its `root` up the wall, and that turn is taken out there.
- `scripts/play.sh <scene> ...`: a survival bot plays a scene (`arrive`, `fight`, `fighttower`, `fightglide`, `keeper`, `trial_<arena>`, `halls_<arena>` (a trial dungeon from its court, past the side rooms, to the fight), `aerie`, `observatory`, `undercroft`, `stray` (door to loot; `stray_<cave>` for `grotto crystal lantern heart breach`), `cocoon`, `breakcore`, `breakvault`, `skyglide`, `shelfglide`, `torntower` and `mooring` (a sky ruin on foot), `moult`, `boneshoals`, `waters`, `cliffglide`, `cityaltar`, `journey` (arrival court to sky), `eyriebow` and `eyriesword` (attack a resting dragon), `uses_lith`, `uses_chime`, `uses_shadow`, `uses_mole` and `uses_moth` (creatures put to use, mostly in the Overworld; `client/PlayUses`), `fightwhole` (up every tower by its lift, then the dragon killed; about 20 minutes to run), `domain`, a structure's or a biome's name; `_iron` after any of them for iron gear, `_careful` after an arena, `keeper` or a `fight` on the ground to dodge blows; `client/PlayTour`) and logs every sound, hit, dragon attack and Keeper punch with its game time, plus five frames a second, in `run-tour/play/<scene>/`. Needs a tour world in `run-tour/saves/tour`.
- `scripts/dh-check.sh [both|dh|c2me|none ...]`: the End with Distant Horizons and C2ME loaded: a flight over fresh land, then leaving mid-generation. Run it after changes to sky, fog or sheet rendering, or to chunk mixins.
- `scripts/shader-check.sh PACK.zip[+dh] ...`: the screenshot tour under real Iris shader packs (`none` = Iris and Sodium without one), with or without Distant Horizons; look at the shots by eye. Run it after adding a see-through effect or a sky or fog change.
- `-PwithAlexsMobs[=continued|unofficial|neo]` on any run adds that port of Alex's Mobs: `runGameTestServer -PgameTestOnly=alexsmobs` and `runSmokeTest -PsmokeOnly="Alex's Mobs"` check it (without it they pass at once). In a full game-test run with it, six empty-hand tests fail on the book it gives new players: set `giveBookOnStartup` false in `run-gametest/config`. A new surface biome goes in the `alexs_mobs/no_*` biome tags its creatures should stay out of.
- `./gradlew runServer`: dedicated server in `run/` for manual checks (`/endoverhaul ...` admin commands).
- A creature's renderer `implements QuickCubes` (`client/QuickCubes`: GeckoLib's picture in about half the time); `QuickCubesTest` compares every model with GeckoLib's own drawing.
- Decompiled Minecraft + NeoForge sources: `build/moddev/artifacts/neoforge-*-sources.jar` after the first build.

## Rules
- Keep pure logic (lattice, scale maths) free of Minecraft types so it unit tests and ports to 26.x cheaply.
- World-gen code must be thread safe (C2ME runs it in parallel) and must not touch `ServerLevel` during noise/feature gen.
- A new terrain shape is a step of the `endoverhaul:terrain_stack` in `noise_settings/cluster_end.json` and implements `CellFold` (leave a far cell with one test); `-PsmokeOnly="terrain stack"` checks it, `-PsmokeOnly=benchmark` times it (also with `-PwithC2me`).
- Every number in the design is a config value (`config/EndOverhaulConfig`); lattice/scale are STARTUP config.
- An attack's effects must look like part of the creature's ability (docs/THEME.md, Rowen 2026-12-22): pose, gathering glow, breath, dragged dust, broken ground, sound. No drawn rings, discs, lanes or aiming lines: the code that drew them is gone. Smoke and vanilla portal particles vanish in the End's dark: use lit ones (`ModWeather.VOID_SPARK`, `ABYSS_BREATH`) or bits of the real ground block. `fx/Stir` does this from the server (shake, pull, blow, burst, gust, tear, scour, inhale), `ModWeather.BILLOW` is breath big enough to see. Check it with `scripts/tour.sh fx` (no night vision, eye height).
- New items get one-line tooltips and never a GUI. The one exception is the guide book (`client/GuideScreen`, Rowen 2026-12-19); its contents are `assets/endoverhaul/guide/guide.json`, and a new info page must be added there too (GuideGameTests checks).
- A guide page can name a picture (`"picture"` in guide.json, `textures/gui/guide/<name>.png`, made by `scripts/guide-pictures.py`); without one it shows its creature or item large.
- No backward compatibility for now (early beta): no migrations, no old config keys or ids kept for old saves, no old-world tests or caveats. Saving and reloading a current world must still work. (Rowen, 2026-12-21)

## Merging (many branches at once)
- Run `scripts/merge/setup.sh` once per clone. It turns on merge drivers for the files every branch touches (en_us.json, guide.json, sounds.json,
  the config and registration classes, docs): they keep both sides' additions and leave a conflict only where both changed the same thing.
  On a branch from before it: `git fetch origin main && git show origin/main:scripts/merge/setup.sh | bash`.
- `scripts/merge/land.sh <pr>` puts a reviewed PR on the merge train (`.github/workflows/land.yml`, label `land`) and you are done: the train merges
  every waiting PR with main, tests them together once and squashes them. Never merge by hand or merge main in just to land. A PR that conflicts
  or fails loses the label and gets a comment: fix it, push, run it again. Only a PR that changes `.github/` is merged by hand, once its checks pass.
- On the train and main, one to three failed game tests get their run repeated once (`.github/scripts/game_tests.sh`); if it then passes, a warning on it names them. That warning is a bug: fix the test or what it tests. Branch pushes get no repeat.
- Never commit `docs/FULL-PLAN.md`: edit the `docs/NN-*.md` files, and the "Full plan" workflow writes it on main.
- A push to a branch runs one check, `build` (compile, unit and game tests, about 5 minutes). Changes only to book/, docs/, research/, bestiary/, history/, packs/, scripts/, film/ or top-level *.md pass at once; edits to existing
  animations, geo, models and textures skip the game tests (`.github/scripts/ci_scope.py`). Keep the book in its own PR to profit.
- Runners are shared (about 20 jobs at once): push when a piece is done, not every commit. On a branch, run the smoke workflow only for
  world-gen changes, with `seeds` or `only` set where that is enough.
