# End Dimension Overhaul: notes for agents

NeoForge 1.21.1 mod (mod id `endoverhaul`, package `io.github.rowena151.endoverhaul`), JDK 21, ModDevGradle.
The design plan lives in `docs/` (start with `docs/15-build-order.md`); `docs/FULL-PLAN.md` is the whole design.

**Read `docs/THEME.md` (the theme bible) before any work.** It holds the standing design rules (colour, ground,
biomes, usefulness, scope, compat); reviewers check every PR against it.

## Build and test
- `./gradlew build`: compile + JUnit tests (`src/test`, pure logic: lattice, scaling).
- `./gradlew runGameTestServer`: headless server that runs every `@GameTestHolder("endoverhaul")` test in
  `gametest/` and exits non-zero on failure. Templates live in `src/main/resources/data/endoverhaul/structure/`.
- `./gradlew runSmokeTest`: dedicated server on a fresh normal world (seed 20261214) that runs `gametest/SmokeTest`
  and exits non-zero on failure (`-PsmokeSeed=N` for another seed; `scripts/smoke-seeds.sh` runs the seven CI seeds). Needed for anything the superflat game-test world can't show (End terrain, dimension overrides).
- `scripts/tour.sh [stop-prefix ...]`: screenshot tour under Xvfb (`client/ClientTour`): makes a world with the smoke test, copies it
  to `run-tour/saves/tour`, runs `runTourClient` once per prefix (e.g. `dome rough biome`); shots land in `run-tour/screenshots/`.
- `./gradlew runServer`: dedicated server in `run/` for manual checks (`/endoverhaul ...` admin commands).
- Decompiled Minecraft + NeoForge sources: `build/moddev/artifacts/neoforge-*-sources.jar` after the first build.

## Rules
- Keep pure logic (lattice, scale maths) free of Minecraft types so it unit tests and ports to 26.x cheaply.
- World-gen code must be thread safe (C2ME runs it in parallel) and must not touch `ServerLevel` during noise/feature gen.
- Every number in the design is a config value (`config/EndOverhaulConfig`); lattice/scale are STARTUP config.
- New items get one-line tooltips and never a GUI. The one exception is the guide book (`client/GuideScreen`, Rowen 2026-12-19); its contents are `assets/endoverhaul/guide/guide.json`, and a new info page must be added there too (GuideGameTests checks).
