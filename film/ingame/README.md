# Filming inside the real game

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

Credits: Fresh Moves by IthanMendoza (CC BY-NC-SA 4.0) and Fresh Animations by FreshLX must be named wherever a film made with them is shown. No pack files here.
