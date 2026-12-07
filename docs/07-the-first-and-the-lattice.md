# The First and the Lattice

_Part of the [End Dimension Overhaul design](../README.md). Source: consolidated design doc v2, 2026-10-01._

The First are the End's original inhabitants: a diminishing race of tall, elongated beings whose limbs arrive before their bodies, who flicker out of phase between movements, and who are old enough that the player does not register as a threat. They predate the dragons and the corruption. Their biology is dimensional, they are the only thing in the End that grows sculk, and their residue underlies what vanilla leaves unexplained: sculk, Echo Shards, the Ancient Cities. Their full behaviour is in the Bestiary; their role in travel is here.

## Villages and wells

The First live in the Wastes, never inside or adjacent to an active domain, in groups of 2–5 around a Void Well. A village feels like a campsite. The well holds First Liquid, a dark viscous substance that is their biological anchor and the only ingredient for the Potion of Spatial Anchoring; it cannot be manufactured. At the well's center sits the Well Heart, an unmineable, explosion-proof block that refills the well over one in-game day and retaliates when attacked (the exact response is open). A glass bottle on the well drains it completely in one bottle; a glass bottle on the thin cloud that spreads around the well collects slowly and leaves it undisturbed. Repeated draining makes the First drift toward the player more insistently, and then makes the village smaller. The dimension does not punish; it just becomes less.

Wells degrade toward domains: intact in deep First territory, unstable near domain borders, fully decayed to void tears inside domains. The End's history is readable in where the void gathers.

## Offerings

The exchange with the First is the well. Throw an item into it and the First respond: sometimes First Liquid appears, sometimes architectural fragments, sometimes a locating item, sometimes nothing. Energy-dense offerings (nether stars, XP bottles, wither skulls, netherite, Heart of the Sea, resin) get the strongest responses; Ancient Debris reliably yields First Liquid or a First Hub locating item. Goat horns change their receptivity by variant and sound different in End air; note blocks and jukeboxes make them stand still and face the source, some frequencies improving generosity and others causing retreat. There is no exchange rate to learn and no menu. Patterns exist in the code; players who spend time at a well notice them without ever reducing them to a formula. Nothing is ever drawn from a player's inventory.

The First will not enter an active domain. If a dragon is resummoned over a village that colonised a former domain, the colonists convert into Aberrant Endermen, and the First who find a converted kin mourn it in silence and then hunt it. It is their only hostility.

## First Hubs

First Hubs are rare structures in the Wastes between clusters, never within 10,000 blocks of a domain and never gated behind a kill. A Drifting Ender Eye, found in Domain End City vaults, does not shatter and drifts toward the nearest hub instead of a stronghold. Each hub holds a fixed portal to the Lattice. It cannot be widened, replicated or moved. It can be destroyed, sealing that entry permanently; that is deliberate, and players own the consequence. Some deep-Wastes biomes also hold the same portals embedded in terrain rather than in a structure.

## The Lattice

Stepping through a hub portal places the player in a dark void with constellations above and below. Navigation is gaze-based: look toward a constellation and space accelerates that way, to roughly 1,024 End blocks per second; look elsewhere and it slows. Only nearby hubs are visible on entry; committing to a direction resolves more at the edges. The entry constellation is distinctly coloured so the way home is always findable. The Lattice is secretly 8× scaled, so a near-looking constellation may be a hub thousands of blocks away; there is no indicator and players are never told. No menus, no UI, no mobs, no survival mechanics. A single entity stares down from above at (0, 0). It does not move or react, it is never named in any text, tooltip, advancement or design note, and players who notice it find no explanation.

Implementation: the player does not move. They are parked at a fixed point in a tiny void dimension; a virtual position in a data attachment drives a skybox of constellations, and the player is teleported once on arrival. The 8× scale is a constant in the math, other travelers are not rendered, and the view can be reworked without touching travel. Each hub maps to a far-spaced virtual coordinate (End X × 8, Z × 8).

The Lattice is the macro layer. 200,000 Overworld blocks is 1,600,000 End blocks, about 26 minutes in the Lattice; with Spatial Anchoring it is 200,000 End blocks, about 3 minutes, arriving at the true coordinates. That 8× gain is why the potion exists.

## Dead First Space

Every vanilla Ancient City holds a portal placed inside (or beside) the empty frame at its center, left by the First during their escape from the Deep Dark. These are fixed, follow no pair rules, and render in the sky, if at all, as fixed dim grey points. They lead to Dead First Space: isolated pockets of the First's geometry gone cold. No constellations, no navigation, no Eye, a dark still void with remnant architecture, ambient lore, and a small chance of a pre-made Potion of Dimensional Phase or its components. It is a dead end; exit is back through the city portal or by potion. Dead First Space counts as End-tier in the hierarchy, so shifting down lands in the Overworld near the Ancient City. A player-placed pair tuned with an Echo Shard creates a new pocket of its own: a private void room, one per tuned pair. A Dimensional Tear with a portal frame built around it becomes a fixed pocket portal, consuming one half of a pair.
