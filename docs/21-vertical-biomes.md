# 21. Biomes by height (vertical biomes)

The End's biome source (`worldgen/ClusterBiomeSource`) is 3D: before it gives a quart (a 4x4x4 block cell) the 2D
biome of its column, it asks the registered vertical rules whether one claims that quart, like vanilla's Lush Caves.
This is how cave biomes (Weeping Grotto, Lantern Hollow, Crystal Hollow, Deep Breach, Heart Hollow), the Inverted
Shelf's vertical band and the deep layer's `deep_shelf` get their biome. Registered rules: `under/UnderBiomes` (`deep_shelf`, every zone, y `deepLayer.biomeBottom` -60 to `biomeTop` -8; its floor quart is left to the 2D biome because features placed with no height ask the biome at y -64).

## The two halves
1. **Java: a rule** (`lattice/VerticalBiomeRule`, pure: no Minecraft types). Register it during mod construction:

   ```java
   VerticalBiomeRules.GLOBAL.register(VerticalBiomeRule.of(
           "endoverhaul:weeping_grotto",              // id, as the dimension JSON names it
           EnumSet.of(EndZones.Zone.WASTES, EndZones.Zone.FEN, EndZones.Zone.DEEP), // host zones (2D biomes)
           10, 40,                                     // block y band, inclusive
           (lattice, x, y, z) -> Grotto.inside(lattice.seed(), x, y, z)));       // pure per-position predicate
   ```
   Or implement `VerticalBiomeRule` directly when the band comes from config (`minY()`/`maxY()` are read on every call).
2. **Data: the pairing.** In `data/minecraft/dimension/the_end.json`, under the biome source:

   ```json
   "vertical": [ { "rule": "endoverhaul:weeping_grotto", "biome": "endoverhaul:weeping_grotto" } ]
   ```
   The biome must exist in `worldgen/biome`. Listed biomes join the source's possible biomes, so their features place.

## How a quart is decided
- The column's 2D zone is worked out as before (`EndBiomes.quartZone`).
- Rules are asked in the order the JSON's `"vertical"` list names them (not registration order); the first rule whose
  hosts contain the zone, whose band holds the quart's centre y (`(qy << 2) + 2`) and whose predicate says yes, wins.
  The End's list must run: the cave biomes (they win inside their own chambers), then `endoverhaul:inverted_shelf`
  (it owns the band under a hanging range down to `invertedShelf.biomeFloor`, -14), then `endoverhaul:deep_shelf` last
  (it lies under everything, up to `deepLayer.biomeTop`, -8). `TheEndVerticalOrderTest` checks this.
- None: the 2D biome stands. With no `"vertical"` entries the source skips all of this.

## Rules for rule writers
- C2ME runs biome lookups on many threads at once: the predicate may read only its arguments, immutable data and
  config values; caches must be per thread; never touch a level.
- Same seed and position, same answer, every time and on every thread.
- Keep the predicate cheap (it runs for every quart in the band of every host column): reuse the pure terrain maths
  (`TallTerrain`, `InvertedShelf`, ...) and test a band first.
- Things that ask a zone in 2D (`EndBiomes.zone`, features keyed to the surface) are unchanged: a vertical biome
  changes what `level.getBiome(pos)` says at that height, nothing else.
- Unit tests: `VerticalBiomeRulesTest`; game test: `VerticalBiomeGameTests` (a test-only rule, removed afterwards).
