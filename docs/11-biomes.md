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

## Built (2026-12-16, overnight build)

- Ground (T6): the Chorus Grove stays End Stone with small soil patches (a Crusted End Stone rim, a Pebbled Loam ring, a Chorus Loam core) that grow commoner further in (2026-12-17: Rowen wanted End Stone dominant), with Breath Moss (the only soil for Breathblooms and Grove Sprouts) and its carpet; Void Slate lies under the islands; Scorched End Stone rings the Roost.
- Chorus (T7): three chorus types. Unstable chorus (hot pink to near-black) grows at domain edges and through dead domains; pith trees come in two shapes per type, with Pith Joints and hanging Driftvine. Tear pools (T11) sit on flat island tops in the Grove, the Wastes, the Margin and the Shelf.
- The Eyrie (T13): the nest is cleared and terraced in Scorched End Stone, the pillars stand further out, and the main island is an Enhanced Grove (about twice the trees, blooms and coral, more Grazers and Wyrm nests). The Eyrie Spire stands between the arrival portal and the perch.
- Domain weather (T14), rolled per living domain and weighted by its age: Dragon Storm (the clouds spiral to the Roost, purple lightning scorches pillars and ground, the dragon wakes and circles), Ember Fall (warm motes, faster growth, Crawlers work twice as fast; likelier on the Eyrie's island), Hush (the fog lifts, sound drops away, the dragon sleeps deep; Endermen are left as vanilla has them) and Mote Swarm (night only, rivers of motes through the trees). `/endoverhaul weather` reads and forces it.
- Creatures by zone: Vaulters (T12) in the Chorus Grove; Puffwisps (T20) over the Wastes, the Crystal Shelf and the Grove's edge; a few feral Brewers, rarely an Ingestor, in the Grove (T13a).
