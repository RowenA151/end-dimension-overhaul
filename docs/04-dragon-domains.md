# Dragon domains

_Part of the [End Dimension Overhaul design](../README.md). Source: consolidated design doc v2, 2026-10-01._

A domain is the dragon's territory: a circle of \~8,000 End blocks around the Eyrie covering every satellite. It is an ecosystem, not an obstacle, and it is where the End feels most like the vanilla End. Players arriving by any stronghold portal arrive inside one.

## The domain registry

Biomes are baked at worldgen and cannot change when a dragon dies, so domain state lives in a runtime registry, not in biome tags. For each cluster it stores the center, radius, state (active, cleared, resummoned), the tick it was cleared or resummoned, and the Roost's extent. Any biome can carry the domain effect; the registry decides whether it currently does. Every system that cares (grounding, breath generation, Relay scoping, Grazer survival, coral, First spawning, city decay, the Destabilised effect) asks the registry "is this position in an active domain, and how old is it" and nothing else.

## The boundary

The domain is a cloud. Dragon's breath hangs as a cloud layer over the whole region at a mean height of Y 160 (config), visibly denser toward the Eyrie and thickest near the edge. Reaching the cloud is the boundary test.

The cloud breathes. Its height follows a breath tide tied to the moon: highest (Y 176) at full moon, lowest (Y 144) at new moon, sliding between them through the cycle. A low tide brings the Chain Posts' ceiling down and makes climbing out easier; a high tide pushes it up. Players who read the moon plan their crossings around it. Every system that uses the cloud height (grounding, Ascent, breath generation) reads the current tide rather than a constant. A faint dome-like distortion marks the edge from outside, and leaving an active domain fires the advancement "The Air Clears".

## Chain Posts and grounding

Grounding is not a field. It comes from Chain Posts: sculk-sensor-like placed objects scattered through the domain, densest near the Eyrie and along the dragon's routes. When a player fall-flies below the cloud layer within range of a post, its chains animate out with a distinct downward trail, the dragon roars, and the player is dragged to the ground; the advancement "Grounded" fires on the first drag. Short bursts of flight are possible; sustained flight is not. Above the cloud layer there is no grounding, so climbing above the clouds is a skill-based exit, and the Potion of Ascent is the fast route to it rather than a separate bypass.

Posts are breakable. Clear every post in an area and that area is free to fly in, until the dragon replants them on its patrol. This is the middle path between killing the dragon and walking, and it gives the dragon a job. When a domain clears, all posts go inert and crumble. Post range and density are config values and the two main balance levers for the domain.

A grounded player's way across the void is the large Void Drifter: a ridden Drifter crosses the void-tear ocean between islands, inside domains and across the Wastes alike, without triggering Overworld transport. Domain terrain is also denser than vanilla's outer islands, so ender-pearl hopping between neighbors is possible.

## Breath

Breath clouds generate slowly throughout the domain and can be bottled with glass bottles. A player can farm dragon's breath without killing anything, accepting the Chain Posts as the price.

## The Roost

The inner zone around the perch, 64–96 blocks, is Sphere 3 at full strength while the dragon lives: Breath Grazers in herds, Wyrms in the breath, Domain Coral on every surface, Stabilised Chorus, clouds thick enough to bottle by walking through them. Over it an End storm, which vanilla never had: visual-only lightning striking the pillars and the perch, intensifying as crystals fall. The Roost is where the dragon's XP falls, where its scales shed, where the vault sits under the perch, and where the storm collapses into the breath storm when it dies. It is the most dangerous and most valuable place in the cluster, and it is the same place.

## Endermen

Two cheap, lore-bearing changes apply everywhere Endermen exist: eye contact becomes a threshold (about three seconds of sustained staring) rather than an instant trigger, and a dragon head worn as a helmet or held in the offhand makes nearby Endermen treat the player as invisible at standard range. Phased movement is cut. The Enderman language is handled in the sound plan, as reversed First speech, not as a mechanic.
