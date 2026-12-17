# Dragon domains

_Part of the [End Dimension Overhaul design](../README.md). Source: consolidated design doc v2, 2026-10-01._

A domain is the dragon's territory: a circle of \~8,000 End blocks around the Eyrie covering every satellite. It is an ecosystem, not an obstacle, and it is where the End feels most like the vanilla End. Players arriving by any stronghold portal arrive inside one.

## The domain registry

Biomes are baked at worldgen and cannot change when a dragon dies, so domain state lives in a runtime registry, not in biome tags. For each cluster it stores the center, radius, state (active, cleared, resummoned), the tick it was cleared or resummoned, and the Roost's extent. Any biome can carry the domain effect; the registry decides whether it currently does. Every system that cares (grounding, breath generation, Relay scoping, Grazer survival, coral, First spawning, city decay, the Destabilised effect) asks the registry "is this position in an active domain, and how old is it" and nothing else.

## Wild dragons and the life value (1.0.0)

About one cluster in two (`lattice.wildChance`) also holds one or two wild dragons (`lattice.wildMax`) besides the portal dragon on its Eyrie. Each wild nest is a seeded point out past the cluster's own domain (deterministic from the seed, so world gen raises a small island under it, `wildDragons.islandRadius`), clear of every other domain by its own reach and of the line halfway to every neighbouring cluster, so two clusters' wild dragons never share ground. A wild dragon is the cluster dragon in a smaller, weaker form (`wildDragons.renderScale`, `wildDragons.health`): it rises over its nest when a player first comes within `wildDragons.wakeDistance`, and its nest is a low broken ring of End Stone and Obsidian laid then (the nest bowls are the structures work). It is not the portal fight: no boss bar, no Heart or Head or egg, no links snap, no Free the End or Monsters Hunted credit and none of vanilla's 500 death XP; it drops `wildDragons.membranes` Wing Membranes, `wildDragons.scalesMin..Max` Dragon Scales and `wildDragons.xp` XP on its nest. Every wild dragon has a full domain of its own (`lattice.wildRadius`, 150 Overworld blocks): its own registry entry (ACTIVE, SLAIN), Chain Posts and grounding, breath, the storm deck and domain weather, synced to clients like the Eyrie's. Wild dragons ignore other dragons. A slain wild domain destabilises like any dead domain (its posts crumble, its coral bleaches, the First colonise it, counted apart from its cluster's own domain) and, having no perch, Heart or pillars, it can never be resummoned: it stays dead for good, short of a placed Heart sheltering a patch of it.

Life comes from living dragons. The **life value** (0..1) at a spot is the sum over every dragon's domain, capped at 1: full out to 70% of the domain's radius (`life.full`), halving every 5% of the radius past that (`life.halfStep`), nothing past 105% (`life.cutoff`). When a dragon is killed its domain's life does not vanish: it fades to nothing over `life.fadeDays` (3) in-game days from the kill time the registry keeps. Biomes stay fixed at world gen; the life value decides how alive a place looks and sounds now. The Grove's haze, the breath particles under the cloud, the domain's ambient bed (down to `life.loopFloor`) and its additions (`life.additionsMin`), Breath Moss creeping, breath clouds settling round players (none below `life.breathMin`, more as life rises; the Roost's thick breath only while its dragon lives), the domain music (from `life.musicMin`), and Breath Grazer and Wyrm spawns (none below `life.spawnMin`, fewer as life thins; they keep spawning through the fade, not only in an ACTIVE domain) all follow it, so a killed domain fades over days instead of snapping off, and a domain's edge thins out instead of ending on a line. Server code asks `Domains.life(level, x, z)`; clients get the nearby domains from the domain sync and work out the same sum (0 outside the End, and the list is cleared whenever a player leaves the End, so no haze follows them home). Whether a spot is *in* a domain has one rule for every system (`ClusterLattice.domainAt`): the domain, main or wild, whose edge lies farthest outside it.

## The boundary

The domain is a cloud. Dragon's breath hangs as a cloud layer over the whole region at a mean height of Y 160 (config), visibly denser toward the Eyrie and thickest near the edge. Reaching the cloud is the boundary test.

The cloud breathes. Its height follows a breath tide tied to the moon: highest (Y 176) at full moon, lowest (Y 144) at new moon, sliding between them through the cycle. A low tide brings the Chain Posts' ceiling down and makes climbing out easier; a high tide pushes it up. Players who read the moon plan their crossings around it. Every system that uses the cloud height (grounding, Ascent, breath generation) reads the current tide rather than a constant. A faint dome-like distortion marks the edge from outside, and leaving an active domain fires the advancement "The Air Clears".

## Chain Posts and grounding

Grounding is not a field. It comes from Chain Posts: sculk-sensor-like placed objects scattered through the domain, densest near the Eyrie and along the dragon's routes. When a player fall-flies below the cloud layer within range of a post, its chains animate out with a distinct downward trail, the dragon roars, and the player is dragged to the ground; the advancement "Grounded" fires on the first drag. Short bursts of flight are possible; sustained flight is not. Above the cloud layer there is no grounding, so climbing above the clouds is a skill-based exit, and the Potion of Ascent is the fast route to it rather than a separate bypass.

Posts are breakable. Clear every post in an area and that area is free to fly in, until the dragon replants them on its patrol. This is the middle path between killing the dragon and walking, and it gives the dragon a job. When a domain clears, all posts go inert and crumble. Post range and density are config values and the two main balance levers for the domain.

A grounded player's way across the void is the large Void Drifter: a ridden Drifter crosses the void-tear ocean between islands, inside domains and across the Wastes alike, without triggering Overworld transport. Domain terrain is also denser than vanilla's outer islands, so ender-pearl hopping between neighbors is possible.

## Breath

Breath clouds generate slowly throughout the domain and can be bottled with glass bottles. A player can farm dragon's breath without killing anything, accepting the Chain Posts as the price.


**Hearts breathe clouds (1.0.0, V1-F).** A placed Dragon Heart breathes out breath clouds: the server sends every player the Hearts placed in their dimension (`domain.HeartSync`, the nearest `heartClouds.maxHearts`), and the client keeps `heartClouds.cells` storm cells round each, born small at the Heart and drifting out on a slow curl to `heartClouds.radius` (96) blocks over `heartClouds.cycleTicks`, gathering and thinning as they go (`domain.HeartClouds`, pure, a function of world time so every player sees the same breath). They are drawn with the storm deck's see-through boxes. Inside a domain they join the deck at its height and feed it: the deck's own cells near a Heart are shaped at up to `heartClouds.deckFeed` more storm strength, so the deck heaps up round a hearth; elsewhere they gather `heartClouds.height` blocks over the Heart at `heartClouds.density`. Clouds Off hides them.

## The Roost

The inner zone around the perch, 64–96 blocks, is Sphere 3 at full strength while the dragon lives: Breath Grazers in herds, Wyrms in the breath, Domain Coral on every surface, Stabilised Chorus, clouds thick enough to bottle by walking through them. Over it an End storm, which vanilla never had: visual-only lightning striking the pillars and the perch, intensifying as crystals fall. The Roost is where the dragon's XP falls, where its scales shed, where the vault sits under the perch, and where the storm collapses into the breath storm when it dies. It is the most dangerous and most valuable place in the cluster, and it is the same place.

## Endermen

Two cheap, lore-bearing changes apply everywhere Endermen exist: eye contact becomes a threshold (about three seconds of sustained staring) rather than an instant trigger, and a dragon head worn as a helmet or held in the offhand makes nearby Endermen treat the player as invisible at standard range. Phased movement is cut. The Enderman language is handled in the sound plan, as reversed First speech, not as a mechanic.
