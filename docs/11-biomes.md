# Biomes

_Part of the [End Dimension Overhaul design](../README.md). Source: consolidated design doc v2, 2026-10-01._

Biomes follow a distance-from-domain rule rather than noise, which makes the world legible: the closer to a dragon the more the End looks like the End you know, the further into the void the stranger it gets. Any biome can carry the domain effect; the registry decides whether it does right now. The tonal gradient is a rule: domains are the warm zone (lively, bounded, an ecosystem under a dragon), the Wastes are cold and sparse, the deep Wastes are strange and nearly empty. Every creature and biome is audited against the zone it lives in.

| Biome | Location | Character | Status |
| --- | --- | --- | --- |
| End Wastes | Everywhere between clusters | Sparse floating islands over the void-tear ocean; default biome; First habitat; Decaying Cities | Core |
| Chorus Grove | Inside domains | Dense chorus growth, reduced visibility; stabilised near the Roost | Core |
| First Margin | Domain edges | Transitional; degrading wells, the First venturing in after a clearance | Committed |
| Crystal Shelf | Outer Wastes | Large crystal formations, low-gravity pockets | Built (step 37) |
| Void Kelp Forest | Deep Wastes | Void Drifter habitat; tall void-tendrils hanging from islands | Committed |
| Inverted Shelf | Deep Wastes, rare | Gravity reversed locally; islands grow down from a ceiling layer | Deferred |

Still Reaches (the old Balloon Fields) is cut: the Sift will own the whimsical, alive dimension, and the End's outer Wastes should be emptier, not cuter. Gravity is done with bounded field volumes saved with the generated island group, never a biome-wide rule: an entity inside the volume gets reduced or reversed gravity, outside it nothing changes. Gravity biomes stay out of domains. Within a domain the world behaves predictably; the esoteric biomes are rewards for the open void, they are the most engine-hostile item in the design, and none of them block a playable build. Some deep-Wastes biomes hold Lattice Gate portals embedded in terrain.
