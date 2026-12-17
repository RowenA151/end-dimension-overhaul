# The portal network

_Part of the [End Dimension Overhaul design](../README.md). Source: consolidated design doc v2, 2026-10-01._

Rift Gates are the player's portals: paired physical objects. A Rift Gate pair has two halves, the Anchor and the Tether. A portal is a single block with a block entity and a dyeable frame model; it is mined with a diamond pickaxe and carried as an item, so players relocate them, build personal networks, trade them, and connect a base directly to any place they have reached. Portals are blast-proof and piston-immovable; only mining moves them. JADE shows the pickaxe requirement, and satellite arrival rooms contain a broken frame as the narrative hint.

## The Homing Tether

A pair is one item until placed. Placing it puts the Anchor in the world and hands the player the Tether, a normal item with no restrictions: drop it, store it, trade it, die with it. Every pair carries a pair id and a generation number. Sneak + right-click an Anchor whose partner is not placed and it recalls, even if another player is holding the Tether (a public-server config can refuse that): a fresh Tether is minted at the Anchor, the generation increments, and every older Tether with that pair id becomes a Severed Tether, inert, with a tooltip naming the Anchor that reclaimed it. Recall is the only rule; its cost is the walk back to the Anchor, and it never has to fight a death or inventory mod. Whichever half is placed is the Anchor, so mining one side of a placed pair makes the other side the Anchor. Losing both loose halves loses the pair. Two orphaned halves placed adjacent and struck with the Tuning Fork become a new pair. Struck empty-handed on a half with no orphan beside it, the Fork reads it instead: the action bar says what it still lacks (its chains, its other half, the tuning it needs and the material for it, or a half in the End when the halves stand in two worlds), or that it is complete. Its tooltip lists the tuning materials from config. A pair with a loose Tether renders in the sky as a flickering star at the Anchor's position.

One saved-data registry keyed by pair id holds each half's state (placed at dimension and position, or loose with generation). Placement, mining, tuning, recall and death all write to it; the sky, the orphan tint and JADE read from it. The item carries only pair id and generation.

## Activation and travel

Throw an ender pearl through the frame to travel. One pearl per player per trip. Animals and other passive mobs pass (monsters stay out by default, config `rift.mobsPass`); anything leashed to the player passes at one pearl each. Pearls are renewable through Endermen, and Endermites drawn to portal use drop Eyes, so pearls, portals and Eyes form a closed economy.

## Tuning

By default a pair connects only within the End. To use one across dimensions, tune the pair with the Tuning Fork and a dimension material: Ancient Debris for the Nether, a Diamond for the Overworld, an Eye of Ender for the End (the default), an Echo Shard for a Dead Lattice pocket, and (once it exists on the target version) the Sift's tuning material for the Sift. Tuning applies to the pair and can be done on the Anchor block or the Tether item; retuning overwrites and the old material is not returned.

## Degradation and repair

Each mine-and-place after the first on each side adds visible damage, three crack stages like an anvil. After a configurable count (default six moves) the portal becomes a Broken Portal item, unusable until repaired, never destroyed. Repair is the XP Altar, a rare naturally generated structure that absorbs nearby sculk as fuel; since the 2026-12-17 audit it is also crafted (Architectural Fragments round a Sculk Catalyst on Polished Void Slate, `recipe/xp_altar`) and drops itself when mined with a diamond pickaxe. A Severed Tether crafts back into an Ender Pearl. Degradation and the altar ship together. Recall is not a placement and adds no damage.

## Supply

Rift Gates come from satellite structures, the main stronghold's portal room and the Eyrie Vault, and they are craftable, but very expensively and never before a first End visit. The recipe ships enabled (config can turn it off): a Nether Star in the centre, two Lodestones as the paired anchors, two Shulker Shells as the End-only ingredient, and four Crying Obsidian. One craft makes one pair. The shells mean a Rift Gate is a way back, never a way in, and the star means each one costs a Wither. Scarcity is what makes placement and degradation matter.

## Permanence

A link travelled in both directions never shuts off again, whatever happens to the dragon. Links never travelled bidirectionally re-chain when a dragon is resummoned.

## The sky

As the server unlocks portals, lights appear in the Overworld night sky: a live map of the whole network, the same for every player, from the viewer's position. Angular position is compass direction in the End; elevation is distance, with the zenith at the viewer's own Overworld position × 8 (nearby links high, distant ones toward the horizon). Portals in tuned dimensions project to End space (Overworld × 8, Nether × 64). Every Rift Gate is exactly one star (1.0.0): gates within about 256 End blocks of each other (config `sky.starMergeBlocks`, worked out in End space) are one star that grows larger and brighter with the number of gates it holds (`sky.starGrowth`, capped at `sky.starGrowthMaxGates`), and stars within `sky.constellationBlocks` (6,000) are joined by faint lines along their shortest tree, so the constellations are the network itself (in practice a cluster's satellites round its Eyrie). Stars have no seeded figures or textures: one plain glow each, differing only in size, brightness and colour. The merge is in world space and cached once per graph on the client, so it never depends on where the viewer stands. Satellite links are small white, Eyrie links medium purple, Lattice Gates large amber, Sift-tuned links pink. State is colour: green tint moved to the Overworld, dim grey inside an active domain, red tint orphaned, flickering for a loose Tether. A spyglass zooms to a light and may reveal its type; the amethyst-enhanced spyglass filters by type and extends range (built, 37s). The Amethyst Spyglass only adds the stars past the naked-eye horizon; it never moves, merges or splits one. Gates the Rift network does not hold (a later system's shrines and extra Rift Gates) become stars through `SkySync.addSource`.

The server sends each player the raw graph and the client renders it in a custom Overworld sky layer drawn after the stars, respecting rain, moon and daylight; the graph updates about once a minute and on unlock, move or destroy events. The End sky does not show the network; inside, you navigate by the Chart.

## Extra Rift Gates (1.0.0, V1-F)

Every satellite sends out one to four extra Rift Gates besides its own chained one (`riftExtras.chances`, default 1.0, 0.55, 0.3, 0.15: each needs the one before it, so each further gate is rarer). They are lit from the start and never chained: they are mobility and stops on the network, not a dragon's reward. Each is a pair whose near half floats over a small waystone (a 3x3 of void slate, slate posts with end rods, a shelf crystal budding under the gate and two slabs pointing the way) on a ring `riftExtras.waystoneRing` (15) End blocks round the satellite's centre, just outside its arrival room on the side it leads to; and whose far half stands further out from the Eyrie (more than one node from the dragon), `riftExtras.distance` (320) End blocks out for the first and `riftExtras.step` (256) further for each after it, within `riftExtras.spread` of straight out, on island ground clear of satellites, Eyries and Lattice Gates (`riftExtras.clearance`, `riftExtras.tries`). You hop straight there with a pearl, as with any gate. The far ends alternate:

- a shrine: the satellite shrine's canopy, arcade or ring form raised on a stepped 9x9 plinth of End Stone Bricks, purpur obelisks with end rods at its corners (one or two fallen), chorus at its foot; over a gap in the island it hangs on a tapering knot of End Stone;
- a crypt cut into the island: the gate floating in a 9x9 chamber with an obsidian and crying-obsidian ring, a stair up to the island's top under a purpur arch, a west gallery with shulkers (`riftExtras.cryptShulkers`), an east reliquary of urns (decorated pots, loot table `endoverhaul:pots/rift_crypt`) and a south ossuary with endermites (`riftExtras.cryptEndermites`) and a fallen ceiling. Where the island is too thin it is a shrine instead.

Now and then (`riftExtras.targetChance`, the farthest of two or more) the far end is no structure of its own: the first time the gate is used its far half is set beside where the Keeper's dungeon receives travellers, at the nearest `#endoverhaul:rift_gate_targets` structure within `riftExtras.targetSearch` (8192) of its planned point, on one of `riftExtras.arrivalSpots` (6) spots west and east of it. The target is worked out once from the seed and the structure's placement (a Keeper's dungeon's candidate chunks thinned by `KeeperDungeonStructure.mayStart`, no chunk touched; only the nearest `riftExtras.targetChecks` (8) left have their starts generated) and saved with the Rift registry; a miss is saved too and looked up again after `riftExtras.targetRetryTicks`. Mobs never cross to a target gate's far half before a player has set it. A satellite whose own point has no island ground (`riftExtras.landSolid`, which far ends' sites need too) sends out no extra gates, since its arrival room may not generate. Far ends keep `riftExtras.gateClearance` (128) from Lattice Gates and `riftExtras.wellClearance` (64) from First wells; a shrine with no ground hangs at `riftExtras.hangY` (62); a crypt needs `riftExtras.cryptCover` (3) rock over its ceiling.

Everything is planned from the seed and the lattice (`rift.RiftExtras`, pure; `rift.RiftExtraGates` caches the plans), so world gen on any thread, the registry (which learns a pair the first time either half is touched) and the sky agree on every gate. Each half is a star (`SkySync.addSource`), planned halves included; the tuning fork reads them like the lattice's, and they cannot be tuned to the Dead Lattice.

## Built (2026-12-16, overnight build)

- End frames travel to their pair (T2): a satellite's arrival frame and its Threshold Stronghold's frame, the Eyrie portal and its cluster's main stronghold portal room. Going through lights the pair, and you arrive standing on one of its frame blocks, facing away from the opening.
- The Eyrie portal is a 3x3 vanilla End frame, always lit, in the forecourt of the Eyrie Spire (T13), between its pylons.
- The Rift Gate is a single block with End-portal stars in the centre of each face (T8); world gen floats it like a crystal inside a small decorative shrine.
- The Tether Lead (T17) keeps a leashed creature with you through a blink and past ten blocks.
