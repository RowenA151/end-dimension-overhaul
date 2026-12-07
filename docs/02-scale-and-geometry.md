# Dimensional scale and geometry

_Part of the [End Dimension Overhaul design](../README.md). Source: consolidated design doc v2, 2026-10-01._

One Nether block is eight Overworld blocks is sixty-four End blocks. The End is 8× the Overworld; this is fixed and everything below derives from it. Moving up the hierarchy (Nether to Overworld to End) multiplies coordinates by 8 at each step; moving down divides. Additional modded dimensions can be inserted anywhere in the hierarchy by config.

The End is therefore eight times slower to cross on foot than the Overworld. It is a shortcut only through the portal network and the Lattice, never by traversal. Two ways to use it for distance: build the network once (a one-time setup that then costs a pearl per trip), or brew Spatial Anchoring for a one-time fast trip.

## The cluster lattice

One seeded lattice is the source of truth for both dimensions. From the world seed it computes cluster centers and, for each cluster, 4–9 satellite offsets. The Overworld places the main stronghold at the center and satellite structures at the offsets; the End places the Eyrie at 8 × center and satellite islands at 8 × (center + offset). Neither dimension places independently. A cluster is guaranteed within reach of world spawn, the way vanilla guarantees its first stronghold ring.

| Feature | End blocks | Overworld blocks | Note |
| --- | --- | --- | --- |
| Dragon island to dragon island | \~32,000 | \~4,000 | Default; 48,000 / 6,000 as a config alternative if the Overworld feels crowded |
| Satellite to its Eyrie | 2,000–6,000 | 250–750 | Eyes of Ender lead to the nearest satellite, so this is the first walk |
| Domain radius | \~8,000 | \~1,000 | Farthest satellite plus \~2,000 End blocks |
| The Roost (inner domain) | 64–96 | — | Around the perch; Sphere 3 at full strength |
| Wastes gap between neighboring domains | \~16,000 | \~2,000 | Where the First, First Hubs, Decaying Cities and esoteric biomes live |
| First Hub spacing | one per \~48,000 × 48,000 region, never within 10,000 of a domain | — | Roughly one hub per two or three clusters |
| Esoteric biomes | more than 12,000 from any domain center | — | Deferred past 1.0 |

Every number in this table is a config value, and every system that depends on one reads it from config rather than hard-coding it.
