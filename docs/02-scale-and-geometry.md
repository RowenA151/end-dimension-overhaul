# Dimensional scale and geometry

_Part of the [End Dimension Overhaul design](../README.md). Source: consolidated design doc v2, 2026-10-01._

One Nether block is eight Overworld blocks is sixty-four End blocks. The End is 8× the Overworld; this is fixed and everything below derives from it. Moving up the hierarchy (Nether to Overworld to End) multiplies coordinates by 8 at each step; moving down divides. Additional modded dimensions can be inserted anywhere in the hierarchy by config.

The Sift, Mojang's fourth dimension (due in 2027), has a reserved slot: Overworld tier, 1:1 with the Overworld, so Sift-tuned links land at the same X and Z. Its tuning material and sky colour (pink) are config entries that stay empty until the Sift exists on the mod's target version.

The End is therefore eight times slower to cross on foot than the Overworld. It is a shortcut only through the portal network and the Lattice, never by traversal. Two ways to use it for distance: build the network once (a one-time setup that then costs a pearl per trip), or brew Spatial Anchoring for a one-time fast trip.

## The cluster lattice

One seeded lattice is the source of truth for both dimensions. From the world seed it computes cluster centers and, for each cluster, 3–11 satellite offsets (weighted toward 5–7: `lattice.satellitePeak`, `satellitePeakWidth`, `satelliteFalloff`). The Overworld places the main stronghold at the center and satellite structures at the offsets; the End places the Eyrie at 8 × center and satellite islands at 8 × (center + offset). Neither dimension places independently. A cluster is guaranteed within reach of world spawn, the way vanilla guarantees its first stronghold ring.

| Feature | End blocks | Overworld blocks | Note |
| --- | --- | --- | --- |
| Dragon island to dragon island | \~32,000 | \~4,000 | Default; 48,000 / 6,000 as a config alternative if the Overworld feels crowded |
| Satellite to its Eyrie | 2,000–6,000 | 250–750 | Eyes of Ender lead to the nearest satellite, so this is the first walk |
| Domain radius | \~8,000 | \~1,000 | Farthest satellite plus \~2,000 End blocks |
| The Roost (inner domain) | 64–96 | — | Around the perch; Sphere 3 at full strength |
| Wastes gap between neighboring domains | \~16,000 | \~2,000 | Where the First, Decaying Cities and esoteric biomes live |
| Esoteric biomes | more than 12,000 from any domain center | — | Deferred past 1.0 |

Every number in this table is a config value, and every system that depends on one reads it from config rather than hard-coding it. The default spacing is 4,000 Overworld blocks (32,000 End); 6,000 / 48,000 is a config alternative only.

## Performance budget

A dimension this size is only playable if the void is cheap. These are build targets, checked in every milestone's test pass.

| System | Budget |
| --- | --- |
| Void chunks (most of the End) | Generate as empty air plus the void-tear ocean; no features, no structure checks beyond the lattice lookup |
| Lattice and registry lookups | Constant time: position to cluster is arithmetic on the seeded grid, never a search |
| Chain Post checks | Only for fall-flying players, at most every 4 ticks, against posts indexed per chunk |
| Ambient ecology | Spawned from registry state at observation, never saved, capped per player |
| Sky graph | Sent raw, merged on the client, capped at 2,000 drawn nodes |
| Void-tear and potion landings | Arrival search reads heightmaps in the target column only; no pregeneration required |
| Distant Horizons | The End must render under DH 3.3.2 at default LOD settings without custom handling |
| End terrain noise | A 2D term in the final density is worked out once per block column (`endoverhaul:column_cache`), never per block; a 2D term under `interpolated` sits in `cache_2d` |
| Storm deck rebuild | At a big domain's heart only the cells the box budget draws get their growth, strength and glow worked out, taken nearest first from a heap |

Measured 2026-12-20 (weak spots w3-perf, `/mnt/project-files/weak-spots-2026-12-18/w3-perf/perf.md`): the floor noise in `final_density` sat under `cache_2d`, which holds only the last column, while the final density is filled a cell at a time (each block a new column), so it was sampled for every one of a column's 176 blocks and took about half of all End chunk generation. Under `endoverhaul:column_cache` (exact values) 81 End chunks generate 35 to 55% faster. The server tick in a busy Eyrie, a First village and the Overworld by the Threshold Stronghold spends under 3% in this mod; the storm deck's rebuild at a domain's heart is about a quarter cheaper on the CPU.
