# End Dimension Overhaul Design

_The complete End Dimension Overhaul design in one file, unabridged: design doc v2 (2026-10-01) with the final decisions of 2026-12-14 folded in. The same text is split by feature area in [docs/](./). The Bestiary has the per-entity detail: [bestiary/](../bestiary/README.md)._

Dec 14, 2026 · @Rowen

This is the final design for the End Dimension Overhaul as of Dec 14, 2026: the original design document with every decision from the September review and the December finalization folded in, including the custom per-cluster dragon, the Sift strategy and the sound plan. Nothing is open; former questions and their answers are under Resolved questions. The illustrated entity reference lives in the [Bestiary of the End](../bestiary/README.md), the reasons for each decision in the [decision log](../history/decision-log.md), and the review that produced most of the September decisions in [End Overhaul Design Review](../history/design-review-2026-09-27-full.md).

## Design philosophy

The End is not a dungeon and not a quest. It is a dimension to inhabit, navigate and reshape, and it is the game's long-range travel layer: a way to cross the world that is neither an elytra nor a modded waystone. Dragons are environmental features with consequences, portals are player-owned infrastructure, and the dimension's scale is deliberate. It should feel vast, lonely and geometrically coherent, and it should accumulate a story rather than tell one.

The principles every system answers to:

- Choice over gates. Nothing is locked behind a mandatory kill. Killing a dragon is rewarded, and so is leaving it alive; the two paths give different kinds of things.
- Infrastructure as gameplay. Portals are physical objects players find, own, move, break and repair.
- Two parallel networks. Player-built portals handle local and regional travel; the First's ancient Lattice handles macro travel. Neither gates the other.
- Navigation as a skill. The dimension rewards players who learn to read it: the sky, the clouds, where the void gathers, which way a Mote drifts.
- No GUIs, ever. Nothing the mod adds opens a screen, whether it generates or is crafted, and nothing that generates in the End opens one either. Interaction is item, mob or structure. Players may still place vanilla blocks with screens where they like. Items may carry a one-line tooltip that says what they do, never lore, never numbers.
- Vanilla plus. Every mechanic should look like something Mojang could have shipped: built on crystals, vaults, leads, buckets, striders, piglin conversion, scutes.
- Readable consequences. When something changes, the world shows it. Coral bleaches, creatures shiver, chains crumble, the sky fills in.
- Austerity. The End is the cold, lonely dimension. Mojang's Sift (2027) is pastel, crowded and alive; the End wins by contrast, so whimsy is cut rather than dressed up.
- Ethereal ecology. Ambient End life is computed from the world's state, appears when observed, and is never persisted. Only what players deliberately keep (leashed, tamed, the First) persists.

Scope: the mod is for new worlds. Worlds whose strongholds or End were generated before it are not supported.

## Overview and a first session

The mod replaces the End with a dimension eight times the Overworld's scale, organised into regional clusters: a dragon's island (the Eyrie) ringed by satellite islands, all inside the dragon's domain, with vast Wastes between clusters. Each cluster corresponds to a star-shaped group of strongholds in the Overworld at one eighth the spacing. Two travel networks sit on top. The portal network is player-built: paired physical portals that link satellites to the Eyrie, Eyries to bases, and anything to anything once players start carrying them. The Lattice is ancient: a transit dimension reached through rare Lattice Gates in the Wastes, where a player crosses hundreds of thousands of blocks in minutes and, with the right potion, arrives in the Overworld at the same coordinates.

The dragon is not the point. Leaving it alive keeps a thriving domain that pays out services: tempering, falling XP, scales, breath, intact cities. Killing it pays out objects: its heart, head, wings, hoard and scales, and lights every link on its island at once, at the cost of watching the domain die around you. The deeper game is building and maintaining a portal network across many clusters while slowly learning what the First were.

### A first session

You follow Eyes of Ender and they lead you not to a stronghold but to something smaller a few hundred blocks short of one: a trial-chamber-style ruin with an End aesthetic. You clear it. The construct in its last room drops a key. Behind the dragon-motif door the vault ejects a physical map, a 32:1 rendering of an island cluster with a dragon on the central island, and the 2×2 frame in the next room already has two Eyes in it. You add two more.

You arrive in a quiet room on a satellite island. Outside, breath clouds drift at mid-height and the horizon shimmers like the inside of a dome. The map says the Eyrie is to the northeast, and the dark chained frame in the corner of the room matches a mark on it. You put the key to the frame; it lights, and its partner lights somewhere you can't see. You step through onto the Eyrie. The dragon is overhead. Lightning walks across the pillars. Everything around the perch is alive: slow creatures grazing the clouds with their mouths open, serpents in the breath, glowing growth on every surface. You deploy nothing, because you have no elytra, but you learn fast what the posts with chains do to anyone who tries.

You leave through the link, come back with friends, and one night you kill it. The storm collapses into a fog you can bottle. Every frame on the island snaps its chains and lights in sequence. The vault under the perch opens for each of you once. The heart is in your hand, and everything around you has started to shiver. Back in the Overworld, people look up and see a radial pattern of stars where there was nothing. Your network is visible from home.

## Dimensional scale and geometry

One Nether block is eight Overworld blocks is sixty-four End blocks. The End is 8× the Overworld; this is fixed and everything below derives from it. Moving up the hierarchy (Nether to Overworld to End) multiplies coordinates by 8 at each step; moving down divides. Additional modded dimensions can be inserted anywhere in the hierarchy by config.

The Sift, Mojang's fourth dimension (due in 2027), has a reserved slot: Overworld tier, 1:1 with the Overworld, so Sift-tuned links land at the same X and Z. Its tuning material and sky colour (pink) are config entries that stay empty until the Sift exists on the mod's target version.

The End is therefore eight times slower to cross on foot than the Overworld. It is a shortcut only through the portal network and the Lattice, never by traversal. Two ways to use it for distance: build the network once (a one-time setup that then costs a pearl per trip), or brew Spatial Anchoring for a one-time fast trip.

### The cluster lattice

One seeded lattice is the source of truth for both dimensions. From the world seed it computes cluster centers and, for each cluster, 4–9 satellite offsets. The Overworld places the main stronghold at the center and satellite structures at the offsets; the End places the Eyrie at 8 × center and satellite islands at 8 × (center + offset). Neither dimension places independently. A cluster is guaranteed within reach of world spawn, the way vanilla guarantees its first stronghold ring.

| Feature | End blocks | Overworld blocks | Note |
| --- | --- | --- | --- |
| Dragon island to dragon island | \~32,000 | \~4,000 | Default; 48,000 / 6,000 as a config alternative if the Overworld feels crowded |
| Satellite to its Eyrie | 2,000–6,000 | 250–750 | Eyes of Ender lead to the nearest satellite, so this is the first walk |
| Domain radius | \~8,000 | \~1,000 | Farthest satellite plus \~2,000 End blocks |
| The Roost (inner domain) | 64–96 | — | Around the perch; Sphere 3 at full strength |
| Wastes gap between neighboring domains | \~16,000 | \~2,000 | Where the First, Lattice Gates, Decaying Cities and esoteric biomes live |
| Lattice Gate spacing | one per \~48,000 × 48,000 region, never within 10,000 of a domain | — | Roughly one gate per two or three clusters |
| Esoteric biomes | more than 12,000 from any domain center | — | Deferred past 1.0 |

Every number in this table is a config value, and every system that depends on one reads it from config rather than hard-coding it. The default spacing is 4,000 Overworld blocks (32,000 End); 6,000 / 48,000 is a config alternative only.

### Performance budget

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

## Overworld stronghold clusters and End entry

Vanilla ring-based stronghold generation is replaced by a custom structure placement that reads the cluster lattice. Each cluster in the Overworld is one main stronghold at the center and 4–9 satellite structures 250–750 blocks out in a star or hex pattern with noise displacement. The placement implements nearest-structure lookup, so Eyes of Ender and /locate keep working; Eyes fly to the nearest satellite, which makes the safer path the one players find first and the Cluster Chart the way they find the main stronghold.

| Structure | Count per cluster | What it is | Where its portal goes |
| --- | --- | --- | --- |
| Main stronghold | 1 | Full vanilla-style stronghold, with a loose player-owned portal pair in the portal room | Directly onto the Eyrie, inside the dragon's domain. High risk, for players who know what they are doing |
| Satellite structure | 4–9 | Smaller, modular, trial-chamber style with an End aesthetic; a miniboss (the Threshold Keeper), a dragon-motif vault, a 2×2 frame | A quiet arrival room on the matching satellite island |

### Inside a satellite

The Threshold Keeper is a construct the stronghold builders left to guard their survey: end stone and chains animated by a single Eye of Ender. Slow heavy melee, a telegraphed chain sweep, a chain pull at range that previews domain grounding, and a vulnerable window after the sweep. It drops the Trial Key. The vault behind the dragon-motif door takes the key and ejects the Cluster Chart, a 32:1 physical map of the cluster showing the Eyrie and every satellite at accurate relative positions. The 2×2 End frame takes a minimum of two Eyes and a maximum of four, always vanilla Eyes of Ender. End Remastered is not supported, because it replaces the same stronghold and eye loop.

The Keeper's fight (decided 2026-12-14) has three phases.

- **Waking.** It stands dormant at its post until a player comes within 8 blocks or strikes it. The waking blow glances off. It rises for two seconds, invulnerable, and only then shows its boss bar, to players in the hall.
- **Guard.** Slow heavy melee, the chain pull at range, and the telegraphed sweep, after which the Eye is exposed.
- **Unbound (below 60%).** It sheds its chains. The sweep comes twice, the second quicker, before the opening. It gains the Chain Slam: a ring marks the floor, then everyone standing inside is hurt and thrown up. Jump or step out.
- **Bared Eye (below 25%).** It moves faster and its openings last half again as long. It gains the Eye's Glare: a line of light grows toward a target at range and burns them only if they are still in sight when it lands. The hall's 2×2 pillars are the cover.

Arrows and other projectiles do half damage unless the Eye is exposed, so the fight is fought in the hall. If its target leaves the hall or no one fights it for ten seconds, it walks home and heals to the top of its current phase; phases never reset. Every number is a config value.

### End frames

End portal frames are positional and two-way, like Nether portals. The Overworld frame lands you at 8 × its position, and the return frame in the arrival room brings you back. Frames cannot be crafted or moved, so every entry point was placed by the lattice. If the target chunk is void, vanilla's obsidian-platform logic is reused.

The arrival room on a satellite island holds the return frame, the island's own portal half (chained until keyed), a broken frame as a visual hint that portals can be moved, and no hostile mobs. The satellite's portal half is pre-paired with a chained half on the Eyrie; using the Trial Key on it lights that one link, so a player who clears a satellite can reach the Eyrie without the dragon dying, and every satellite keyed is one more spoke of the hub. The dragon's death lights every remaining link at once.

The ruins also teach, without words. Wall murals (painting-sized carved panels) show a pearl thrown through a frame, a frame struck with a fork beside a diamond, debris and an eye, and a chain dragging a winged figure down. Every mod item has a one-line tooltip saying what it does. Advancements name experiences ("Grounded", "The Air Clears"). Nothing explains the lore.

No player is forced into the arena on first entry. Nobody arrives with elytra, so first arrival is grounded by circumstance; the Chain Posts matter on the return trip and in every cluster after the first.

## Dragon domains

A domain is the dragon's territory: a circle of \~8,000 End blocks around the Eyrie covering every satellite. It is an ecosystem, not an obstacle, and it is where the End feels most like the vanilla End. Players arriving by any stronghold portal arrive inside one.

### The domain registry

Biomes are baked at worldgen and cannot change when a dragon dies, so domain state lives in a runtime registry, not in biome tags. For each cluster it stores the center, radius, state (active, cleared, resummoned), the tick it was cleared or resummoned, and the Roost's extent. Any biome can carry the domain effect; the registry decides whether it currently does. Every system that cares (grounding, breath generation, Relay scoping, Grazer survival, coral, First spawning, city decay, the Destabilised effect) asks the registry "is this position in an active domain, and how old is it" and nothing else.

### The boundary

The domain is a cloud. Dragon's breath hangs as a cloud layer over the whole region at a mean height of Y 160 (config), visibly denser toward the Eyrie and thickest near the edge. Reaching the cloud is the boundary test.

The cloud breathes. Its height follows a breath tide tied to the moon: highest (Y 176) at full moon, lowest (Y 144) at new moon, sliding between them through the cycle. A low tide brings the Chain Posts' ceiling down and makes climbing out easier; a high tide pushes it up. Players who read the moon plan their crossings around it. Every system that uses the cloud height (grounding, Ascent, breath generation) reads the current tide rather than a constant. A faint dome-like distortion marks the edge from outside, and leaving an active domain fires the advancement "The Air Clears".

### Chain Posts and grounding

Grounding is not a field. It comes from Chain Posts: sculk-sensor-like placed objects scattered through the domain, densest near the Eyrie and along the dragon's routes. When a player fall-flies below the cloud layer within range of a post, its chains animate out with a distinct downward trail, the dragon roars, and the player is dragged to the ground; the advancement "Grounded" fires on the first drag. Short bursts of flight are possible; sustained flight is not. Above the cloud layer there is no grounding, so climbing above the clouds is a skill-based exit, and the Potion of Ascent is the fast route to it rather than a separate bypass.

Posts are breakable. Clear every post in an area and that area is free to fly in, until the dragon replants them on its patrol. This is the middle path between killing the dragon and walking, and it gives the dragon a job. When a domain clears, all posts go inert and crumble. Post range and density are config values and the two main balance levers for the domain.

A grounded player's way across the void is the large Void Drifter: a ridden Drifter crosses the void-tear ocean between islands, inside domains and across the Wastes alike, without triggering Overworld transport. Domain terrain is also denser than vanilla's outer islands, so ender-pearl hopping between neighbors is possible.

### Breath

Breath clouds generate slowly throughout the domain and can be bottled with glass bottles. A player can farm dragon's breath without killing anything, accepting the Chain Posts as the price.

### The Roost

The inner zone around the perch, 64–96 blocks, is Sphere 3 at full strength while the dragon lives: Breath Grazers in herds, Wyrms in the breath, Domain Coral on every surface, Stabilised Chorus, clouds thick enough to bottle by walking through them. Over it an End storm, which vanilla never had: visual-only lightning striking the pillars and the perch, intensifying as crystals fall. The Roost is where the dragon's XP falls, where its scales shed, where the vault sits under the perch, and where the storm collapses into the breath storm when it dies. It is the most dangerous and most valuable place in the cluster, and it is the same place.

### Endermen

Two cheap, lore-bearing changes apply everywhere Endermen exist: eye contact becomes a threshold (about three seconds of sustained staring) rather than an instant trigger, and a dragon head worn as a helmet or held in the offhand makes nearby Endermen treat the player as invisible at standard range. Phased movement is cut. The Enderman language is handled in the sound plan, as reversed First speech, not as a mechanic.

## The dragon

Every cluster has its own dragon and its own fight. Vanilla's dragon fight is a singleton hard-wired to the End's origin, so the fight controller is rewritten per cluster from the start: pillars, crystals, a boss bar scoped to players inside the domain, the perch, the kill, the resummon. The vanilla dragon is cut. Its pathing and phases are hard-wired around (0, 0), so every cluster's dragon is a new entity: the vanilla model, textures, sounds and attack set (strafe, charge, breath, perch) on an AI written for a moving centre, a patrol route and a perch cycle. The vanilla dragon never spawns in this End. The fight is vanilla-style with the domain and crystal mechanics layered on, and it is never required to use the Eyrie as a hub; keys do that one link at a time. The dragon is not static: it patrols and perches on a cycle, its flyovers thicken the breath along its routes, and it replants broken Chain Posts, one every few minutes along its route.

The design goal is that a server argues about whether to kill it. The living dragon gives services; the kill gives objects. Neither is the wrong answer.

### What a living dragon gives

| Service | How | Status |
| --- | --- | --- |
| Falling XP | While flying inside the Roost the dragon trails XP orbs. Standing in the most dangerous part of the domain is paid for | Accepted |
| Dragon Scales | Shed one per perch cycle (every 5–8 minutes). 30–60 minutes of farming matches a kill's drop | Accepted |
| The Roost | Sphere 3 at full density, the storm, breath thick enough to bottle by walking | Accepted |
| Crystal tempering | A cradle on each pillar top. Place an item, hurt the dragon; when it heals from that crystal the beam runs through the item and raises one enchantment a level above max. The crystal shatters with its vanilla explosion and damages the dragon. One temper per item; crystals are craftable so it repeats | Accepted |
| Heal-spill XP | Each crystal heal spills XP around the pillar | Accepted |
| Farms | Breath Grazers, Wyrm scales, Domain Coral, intact Domain End Cities | Accepted |

### What the kill gives

| Object | What it does | Status |
| --- | --- | --- |
| Dragon Heart | One per kill. Required to resummon and not consumed by it. A spare heart placed anywhere projects a \~48-block mini-domain: breath, Grazer survival, coral, stabilised chorus, and it restores Destabilised creatures that reach it | Accepted |
| Dragon Head | Guaranteed drop; the Enderman pacification item becomes a boss reward rather than a lucky ship find | Accepted |
| Dragon Wings | Two wing membranes. Combined with an elytra: the Dragonwing Elytra, which Chain Posts ignore. Base durability 864 (twice an elytra), burned 4× faster inside an active domain, repaired only by wing membrane (50%) or Dragon Scales (25% each) | Accepted |
| The Eyrie Vault | Under the perch; the dragon sits on its hoard. Vanilla vault rules: opens once per player, ejects items, no screen. Opens only after that cluster's dragon dies; resummon does not reset it. Loot: always one loose Rift Gate pair and one Drifting Ender Eye, plus two rolls from Void Enchantments, the End trim template and Dragon Scales | Accepted |
| Dragon Scales | 4–8 per kill | Accepted |
| The breath storm | The Roost's storm and atmosphere collapse inward. For minutes the Eyrie is thick with bottleable clouds; older domains collapse harder | Accepted |
| XP | Vanilla's pattern: a large sum for a cluster's first kill, a small one on repeats | Accepted |
| Every link lit | All Eyrie portals unlock in sequence as the chains snap | Accepted |

### The kill's visible cost: Destabilised

When the domain clears, the registry applies one status effect, Destabilised, to every Sphere 3 creature outside an active domain or a Heart's zone. The look is a strider out of lava: shivering, slowed, texture gone cold and grey, breath particles turned to ash. The timing is a piglin in the Overworld: a timer that ends in something permanent.

| Creature | Grace (in-game time) | Then |
| --- | --- | --- |
| Breath Grazers | 5 minutes | Die |
| Wyrms | 1 day | Fall, scattering their last membranes |
| Shulkers | 7 days | Shed their shell and become Shellless; this is how a Domain City becomes a Decaying City |
| Domain Coral | 2 days, front moving outward from the Eyrie | Bleaches |
| Chain Posts | Immediate | Go inert and crumble |
| The dome and the storm | Immediate | Gone |

Like a strider walking back into lava, anything still alive recovers if the domain returns or the creature reaches a placed Heart's zone, so a leashed herd can be walked to a hearth and saved and a quick resummon undoes almost everything. What has already converted stays converted. Domain End Cities decay into Decaying End Cities over the following 10 in-game days; ships rot and the elytra window closes. Every timer is computed from the registry's clear tick, never ticked per block, so an unloaded city or reef is in the right state the moment it loads. Resummon halts further decay but does not rebuild.

### Resummoning

Place the Dragon Heart on the perch pedestal and End Crystals on the obsidian pillars. The heart stays on the pedestal. The dragon is reborn, the domain re-enables, the storm returns, un-travelled links re-chain (links travelled in both directions never shut off), Destabilised creatures recover, and any First who colonised the former domain convert to Aberrant Endermen. A cluster whose heart lies on the pedestal is a cluster anyone can revive; a cluster whose heart someone pocketed is one person's decision. Hearts are farmable through the kill-and-resummon loop at the price of four crystals, the fight, and another round of decay per heart.

The dragon egg is a trophy and a tool rather than a key: crafted with an Eye of Ender it becomes the Draconic Compass pointing at the nearest living dragon, and held in the offhand it pulses faster as you approach one. A dragon pet is out of scope.

## The portal network

Rift Gates are the player's portals: paired physical objects. A Rift Gate pair has two halves, the Anchor and the Tether. A portal is a single block with a block entity and a dyeable frame model; it is mined with a diamond pickaxe and carried as an item, so players relocate them, build personal networks, trade them, and connect a base directly to any place they have reached. Portals are blast-proof and piston-immovable; only mining moves them. JADE shows the pickaxe requirement, and satellite arrival rooms contain a broken frame as the narrative hint.

### The Homing Tether

A pair is one item until placed. Placing it puts the Anchor in the world and hands the player the Tether, a normal item with no restrictions: drop it, store it, trade it, die with it. Every pair carries a pair id and a generation number. Sneak + right-click an Anchor whose partner is not placed and it recalls, even if another player is holding the Tether (a public-server config can refuse that): a fresh Tether is minted at the Anchor, the generation increments, and every older Tether with that pair id becomes a Severed Tether, inert, with a tooltip naming the Anchor that reclaimed it. Recall is the only rule; its cost is the walk back to the Anchor, and it never has to fight a death or inventory mod. Whichever half is placed is the Anchor, so mining one side of a placed pair makes the other side the Anchor. Losing both loose halves loses the pair. Two orphaned halves placed adjacent and struck with the Tuning Fork become a new pair. A pair with a loose Tether renders in the sky as a flickering star at the Anchor's position.

One saved-data registry keyed by pair id holds each half's state (placed at dimension and position, or loose with generation). Placement, mining, tuning, recall and death all write to it; the sky, the orphan tint and JADE read from it. The item carries only pair id and generation.

### Activation and travel

Throw an ender pearl through the frame to travel. One pearl per player per trip. Animals and other passive mobs pass (monsters stay out by default, config `rift.mobsPass`); anything leashed to the player passes at one pearl each. Pearls are renewable through Endermen, and Endermites drawn to portal use drop Eyes, so pearls, portals and Eyes form a closed economy.

### Tuning

By default a pair connects only within the End. To use one across dimensions, tune the pair with the Tuning Fork and a dimension material: Ancient Debris for the Nether, a Diamond for the Overworld, an Eye of Ender for the End (the default), an Echo Shard for a Dead Lattice pocket, and (once it exists on the target version) the Sift's tuning material for the Sift. Tuning applies to the pair and can be done on the Anchor block or the Tether item; retuning overwrites and the old material is not returned.

### Degradation and repair

Each mine-and-place after the first on each side adds visible damage, three crack stages like an anvil. After a configurable count (default six moves) the portal becomes a Broken Portal item, unusable until repaired, never destroyed. Repair is the XP Altar, a rare naturally generated structure that absorbs nearby sculk as fuel. Degradation and the altar ship together. Recall is not a placement and adds no damage.

### Supply

Rift Gates come from satellite structures, the main stronghold's portal room and the Eyrie Vault, and they are craftable, but very expensively and never before a first End visit. The recipe ships enabled (config can turn it off): a Nether Star in the centre, two Lodestones as the paired anchors, two Shulker Shells as the End-only ingredient, and four Crying Obsidian. One craft makes one pair. The shells mean a Rift Gate is a way back, never a way in, and the star means each one costs a Wither. Scarcity is what makes placement and degradation matter.

### Permanence

A link travelled in both directions never shuts off again, whatever happens to the dragon. Links never travelled bidirectionally re-chain when a dragon is resummoned.

### The sky

As the server unlocks portals, lights appear in the Overworld night sky: a live map of the whole network, the same for every player, from the viewer's position. Angular position is compass direction in the End; elevation is distance, with the zenith at the viewer's own Overworld position × 8 (nearby links high, distant ones toward the horizon). Portals in tuned dimensions project to End space (Overworld × 8, Nether × 64). Nodes within about 2° merge. Satellite links are small dim white, Eyrie links medium purple, Lattice Gates large amber, Sift-tuned links pink. State is colour: green tint moved to the Overworld, dim grey inside an active domain, red tint orphaned, flickering for a loose Tether. A spyglass zooms to a light and may reveal its type; the amethyst-enhanced spyglass filters by type and extends range.

The server sends each player the raw graph and the client renders it in a custom Overworld sky layer drawn after the stars, respecting rain, moon and daylight; the graph updates about once a minute and on unlock, move or destroy events. The End sky does not show the network; inside, you navigate by the Chart.

## The First and the Lattice

The First are the End's original inhabitants: a diminishing race of tall, elongated beings whose limbs arrive before their bodies, who flicker out of phase between movements, and who are old enough that the player does not register as a threat. They predate the dragons and the corruption. Their biology is dimensional, they are the only thing in the End that grows sculk, and their residue underlies what vanilla leaves unexplained: sculk, Echo Shards, the Ancient Cities. Their full behaviour is in the Bestiary; their role in travel is here.

### Villages and wells

The First live in the Wastes, never inside or adjacent to an active domain, in groups of 2–5 around a Void Well. A village feels like a campsite. The well holds First Liquid, a dark viscous substance that is their biological anchor and the only ingredient for the Potion of Spatial Anchoring; it cannot be manufactured. At the well's center sits the Well Heart, an unmineable, explosion-proof block that refills the well over one in-game day and answers an attack with a shriek: a warden-like pulse that applies Darkness and phases the attacker about 32 blocks away, and the village's First vanish until the next day. It never deals damage; the First's only hostility stays reserved for their converted kin. A glass bottle on the well drains it completely in one bottle; a glass bottle on the thin cloud that spreads around the well collects slowly and leaves it undisturbed. Repeated draining makes the First drift toward the player more insistently, and then makes the village smaller. The dimension does not punish; it just becomes less.

Wells degrade toward domains: intact in deep First territory, unstable near domain borders, fully decayed to void tears inside domains. The End's history is readable in where the void gathers.

### Offerings

The exchange with the First is the well. Throw an item into it and the First respond: sometimes First Liquid appears, sometimes architectural fragments, sometimes a locating item, sometimes nothing. Energy-dense offerings (nether stars, XP bottles, wither skulls, netherite, Heart of the Sea, resin) get the strongest responses; Ancient Debris reliably yields First Liquid or a Lattice Gate locating item. Goat horns change their receptivity by variant and sound different in End air; note blocks and jukeboxes make them stand still and face the source, some frequencies improving generosity and others causing retreat. There is no exchange rate to learn and no menu. Patterns exist in the code; players who spend time at a well notice them without ever reducing them to a formula. Nothing is ever drawn from a player's inventory. Items with no energy in them float back up untouched.

| Offering | Usual response (most of the time) | Sometimes |
| --- | --- | --- |
| Ancient Debris | First Liquid | A Lattice Gate locating item |
| Nether Star | Three First Liquid | An uncharged End Respawn Anchor |
| Netherite Ingot or scrap | An architectural fragment | A Drifting Ender Eye |
| Wither Skull | An architectural fragment | First Liquid |
| Heart of the Sea | A sealed First Liquid | A Lattice Gate locating item |
| Bottle o' Enchanting | Nothing (the First accept it) | First Liquid, about one in four; after one, that well takes no more bottles for a day (config) |
| Resin | Nothing | An architectural fragment |
| Echo Shard | The First go still and mourn | Nothing; the shard is returned |

Goat horn variant, the time of day and how often the well was drained shift every row toward or away from the generous column, and there is always a small chance of nothing.

The First will not enter an active domain. If a dragon is resummoned over a village that colonised a former domain, the colonists convert into Aberrant Endermen, and the First who find a converted kin mourn it in silence and then hunt it. It is their only hostility.

### Lattice Gates

Lattice Gates are rare structures in the Wastes between clusters, never within 10,000 blocks of a domain and never gated behind a kill. A Drifting Ender Eye, found in Domain End City vaults, does not shatter and drifts toward the nearest Lattice Gate instead of a stronghold. Each gate holds a fixed portal to the Lattice. It cannot be widened, replicated or moved. It can be destroyed, sealing that entry permanently; that is deliberate, and players own the consequence. Some deep-Wastes biomes also hold the same portals embedded in terrain rather than in a structure.

### The Lattice

Stepping through a Lattice Gate places the player in a dark void with constellations above and below. Navigation is gaze-based: look toward a constellation and space accelerates that way, to roughly 1,024 End blocks per second; look elsewhere and it slows. Only nearby gates are visible on entry; committing to a direction resolves more at the edges. The entry constellation is distinctly coloured so the way home is always findable. The Lattice is secretly 8× scaled, so a near-looking constellation may be a gate thousands of blocks away; there is no indicator and players are never told. No menus, no UI, no mobs, no survival mechanics. A single entity stares down from above at (0, 0). It does not move or react, it is never named in any text, tooltip, advancement or design note, and players who notice it find no explanation.

Implementation: the player does not move. They are parked at a fixed point in a tiny void dimension; a virtual position in a data attachment drives a skybox of constellations, and the player is teleported once on arrival. The 8× scale is a constant in the math, other travelers are not rendered, and the view can be reworked without touching travel. Each gate maps to a far-spaced virtual coordinate (End X × 8, Z × 8).

The Lattice is the macro layer. 200,000 Overworld blocks is 1,600,000 End blocks, about 26 minutes in the Lattice; with Spatial Anchoring it is 200,000 End blocks, about 3 minutes, arriving at the true coordinates. That 8× gain is why the potion exists.

### Dead Lattice

Every vanilla Ancient City holds a small First frame beside (never inside) the empty frame at its center, in the lower hall behind it, left by the First on their way out. The mod never touches vanilla's frame: it belongs to whatever Mojang does with it, most likely the Sift. These are fixed, follow no pair rules, and render in the sky, if at all, as fixed dim grey points. They lead to the Dead Lattice: isolated pockets of the First's geometry gone cold. No constellations, no navigation, no Eye: a dark still void and one of a small set of fixed rooms of cold First architecture, with murals for lore, sculk that does not spread, and a small chance of a pre-made Potion of Dimensional Phase or its components in a vault. It is a dead end; exit is back through the city portal or by potion. The Dead Lattice counts as End-tier in the hierarchy, so shifting down lands in the Overworld near the Ancient City. A player-placed pair tuned with an Echo Shard creates a new pocket of its own: a private void room, one per tuned pair. A Dimensional Tear with a portal frame built around it becomes a fixed pocket portal, consuming one half of a pair.

## The void, death and respawn

### Void tears

The void below the End's islands is not instant death. It is a liquid, void tears, an ocean from Y 0 down to the floor everywhere, with pools on island undersides, in crevices and as surface features. Falling into it transports the player to the Overworld at scaled coordinates (End ÷ 8), arriving at the surface or the nearest open spot. Riding a large Void Drifter across it does not trigger transport. The scaled landing, often tens of thousands of blocks from home, is the cost of the fall.

Void tears are bottleable with a glass bottle while in the End and cannot be placed outside it. Drinking a bottle returns the player to their spawn point, a panic escape. Void tears are the ingredient that makes the Potion of Dimensional Phase, so that potion is never a first-entry route; strongholds are the only way in the first time.

Where the void gathers tells the End's history: rare and small in deep First territory, more common near domain borders as First Liquid degrades, large and frequent inside abandoned domains.

### Death

Dying in the End triggers void-tear return: the player goes to spawn and items drop at the death location. Beds still explode in the End.

### The End Respawn Anchor

First-origin infrastructure, found at village entry points, mineable from First structures with a diamond pickaxe, obtainable as a rare offering response, and found uncharged in rare End structures. It is also craftable, at a price meant to be felt: a Creaking Heart in the centre (the part that remembers the player), four Echo Shards and four Crying Obsidian. Fuel is sculk blocks, raw XP, or Bottled Void Motes at low efficiency, which gives First villages ongoing utility.

When a player dies with a charged anchor as their active respawn point, all carried items are returned to the anchor's location and all remaining charges are consumed. An uncharged anchor protects nothing. Keeping it charged is an active resource decision. The anchor does not reset sleep timers.

## Potions

Dimensional potions activate on drinking; no portal is involved. Splash and lingering versions are allowed, and the shift effect should play on both sides of the teleport. Arrival is always a surface: in the Nether the nearest air pocket below Y 120 scanning down from the scaled position, in the End the nearest island surface within 64 blocks or a small end-stone platform.

### Potion of Dimensional Phase

| Step | Input | Ingredient | Output |
| --- | --- | --- | --- |
| 1 | Water Bottle | Nether Wart | Awkward Potion |
| 2 | Awkward Potion | Chorus Fruit | Potion of Shifting |
| 3 | Potion of Shifting | Void Tears | Potion of Dimensional Phase |

Not sneaking shifts up one dimension at ×8; sneaking shifts down at ÷8. Shifting up from the End or down from the Nether fizzles and consumes the potion. Charge scaling uses vanilla's unused modifiers so gunpowder stays splash: Sugar for half charge (×4 or ÷4), nothing for standard, Glowstone for double (×16 or ÷16), Amethyst Shard for triple (×24 or ÷24). Half charge going down from the End lands further out in the Overworld relative to your End position; triple lands closer to origin. Players who understand the scaling fine-tune where they arrive. Each charge is its own potion and effect (Dimensional Phase, Half Charge, Double Charge, Triple Charge), so the tooltip names the charge instead of showing a potency numeral; the multipliers are config values.

### Potion of Spatial Anchoring

Shifts one dimension while preserving absolute X and Z. Requires First Liquid.

| Step | Input | Ingredient | Output |
| --- | --- | --- | --- |
| 1 | Water Bottle | Nether Wart | Awkward Potion |
| 2 | Awkward Potion | Stabilised Chorus Fruit | Potion of Shifting (Anchored) |
| 3 | Potion of Shifting (Anchored) | Void Tears | Potion of Dimensional Phase (Anchored) |
| 4 | Potion of Dimensional Phase (Anchored) | Dragon's Breath | Potion of Phase (Charged) |
| 5 | Potion of Phase (Charged) | First Liquid | Potion of Spatial Anchoring |

The recipe is the First's ecology with no text: a domain (stabilised chorus), a dragon (breath), the void (tears), and the First themselves (liquid). The primary use is to travel 200,000 End blocks through the Lattice and arrive in the Overworld at (200,000, Y, 200,000). There is no extended tier.

### Potion of Ascent

Water Bottle + Nether Wart, then Phantom Membrane (vanilla's Slow Falling), then a second Phantom Membrane. On drinking the player is launched to the cloud layer (at its current tide) plus 40 blocks in whatever dimension they are in, temporary phantom wings deploy (a fall-flying flag, not a fake elytra, so armour stays on), and fall damage is negated for the duration. In a domain this is the fast route above the Chain Posts' reach rather than a separate bypass; descending below the cloud layer re-enters grounding. When Ascent ends while airborne, Slow Falling applies until touchdown. Charge modifiers extend duration rather than coordinates. Wyrms shedding membrane make it self-sustaining for End settlers, and Coral Dust extends it.

## End Cities, loot and storage

### The No-GUI rule

Nothing that generates in the End opens a screen, and nothing the mod adds opens one anywhere. No chests, including End City chests, no brewing stands, no ender chests, no crafting tables in any generated structure. Chests become vaults (key-locked or opened by structure completion), the brewing stand becomes the End Brewer, the ender chest becomes the Ender Relay. Players may place whatever they like; the rule is about worldgen. The End is a travel and exploration space, not a crafting space.

### Two city states

Domain End Cities generate inside or at the edge of active domains, vanilla in layout and function: shulkers present and hostile, ships with elytra, full loot in vaults. The domain's atmosphere preserves them. Decaying End Cities generate in the Wastes and are what a Domain City becomes once its dragon dies and the days pass: towers truncated, bridges broken, purpur degraded into a crumbled variant, shulkers absent or shellless, ships crashed and mostly stripped, void-tear pools seeping up through the lower levels, First architecture growing on the purpur. Both are one structure set with two processors; the registry picks the state at generation and the Destabilised timers carry a city from one to the other at runtime.

Elytra remain tied to ships, with the distribution widened slightly: Domain City ships at normal rates, and damaged elytra on crashed Decaying City ships, so the kill is the clean route to flight rather than the only one. The Dragonwing Elytra sits above both.

### Loot

Diamond armour and weapons, iron and other basic materials are removed; players reaching End Cities already have that gear. Loot shifts to enhancement and resources: Void Enchantments, smithing templates, energy-dense materials (nether stars rarely, XP bottles, glowstone, redstone, wither skulls, mob heads, breath), End materials (chorus, shulker shells), and First-adjacent materials (sealed First Liquid, architectural fragments). Decaying City loot is in damaged vaults and in fragment blocks on the ground that break into drops, never item entities, and skews toward energy-dense materials and First Liquid.

A Void Enchantment is a physical item for a specific enchantment at a specific level. Right-click it on a held item and that enchantment goes one level above max; the book step is gone because vanilla anvils clamp above-max levels. An allow-list keeps it to enchantments where +1 means something (Sharpness, Efficiency, the Protection family, Unbreaking, Power, Looting, Fortune, Depth Strider, Piercing) and excludes binary ones (Mending, Silk Touch, Infinity, Channeling). Both city types hold a one-time enchanting altar on the same code path: in a Domain City the altar's rune and crystal colour say which enchantment it applies, in a Decaying City the effect is randomised from a weighted pool. One use each. The ceiling is always one above vanilla max, or one above a modded ceiling if a mod raises it, so the altar is always the top option. Crystal tempering is the repeatable source and lives with the dragon.

Smithing templates: End trim templates ship. The End upgrade is Anchored, applied with a Dragon Scale and the Anchored template on any tool, weapon or armour piece. An Anchored item cannot be lost to the End: dropped into void tears or the void it floats at the surface instead of vanishing, and it never despawns in the End. It adds no combat stats, so the kill's reward stays an object rather than a power spike.

### Ender Relay and Ender Bundle

The Ender Relay is a naturally generated structure in the Wastes and at village edges, not a craftable block. Crouch + right-click deposits the held stack; right-click retrieves the most recently deposited kind (up to a stack); no screen at the Relay itself. A Relay holds items, not stacks: each kind is one line with a count, the newest on top. Inside an active domain every Relay shares one communal store capped at `relay.communalItems` (1728) items (refusals are visible), so a server coordinates; outside, a Relay draws on the player's personal store (`relay.personalItems`, 1728). Communal scoping is a config, on by default for private servers. A domain's clearance turns its Relays personal.

The personal store is its own storage, apart from the ender chest. An ender chest a player places opens its usual grid with a Relay panel on the right (Rowen's 2026-12-15 call, the one deliberate exception to the no-screen rule): click a kind to take a stack to the cursor, shift-click to send it to the inventory, click with an item held to store it.

The Ender Bundle is a craftable complement: the vanilla Bundle recipe plus an Echo Shard and a First architectural fragment, drawing on the same personal store as out-of-domain Relays, with limited capacity and no access to a domain's communal pool. The First used similar resonant containers between their wells. Built in step 37 (crafted rabbit hide and string around the Echo Shard and fragment, since the vanilla Bundle is feature-flagged in 1.21.1; it holds up to `relay.bundleItems` (1152) items of the store).

## Biomes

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

## Ecology

The End has three biospheres, oldest to newest, that push against each other, and the boundaries are readable. Sphere 1, the Origin: the First, who predate everything, whose biology is dimensional and whose residue is sculk. Sphere 2, the Corruption: things that arrived and were warped, or grew from the void directly; Endermen are corrupted First, Endermites are scavengers, shulkers evolved once space had a reliable inside. Sphere 3, the Dragon Domain: dragons stabilised reality in their territories and an ecology grew for that stability, which degrades without it. Sphere 1 retreats from Sphere 3, Sphere 2 lives in both, and when a domain clears Sphere 3 collapses, Sphere 2 fills in, and over days Sphere 1 approaches the former boundary.

The ethereal rule: no ambient End creature persists. Density is computed from the registry at spawn time (domain age, active state, distance to the dragon's routes), creatures fade in when observed and out when not, and nothing is saved. This sidesteps the loaded-chunk problem that would otherwise make density-as-age meaningless, and it suits the tone. The exceptions are what players deliberately keep: leashed Grazers, tamed Drifters, Brewers, the First, and Chorus Crawlers living in a hive (proposed 2026-12-15).

Full entries with plates, behaviours, interaction tables and drops are in the [Bestiary of the End](../bestiary/README.md). The roster and its build status:

| Entity | Sphere | Role in one line | Status |
| --- | --- | --- | --- |
| The First | 1 | Source of First Liquid; the only sculk growers; the well is the exchange | Core |
| Void Mote | 1 | Drifting lights that mark First territory; bottleable | Core |
| The Hollow | 1 | A fading First; save it with Motes and a well, or witness it for an Echo Shard | Core |
| End Brewer | 1 (domesticated) | A living brewing stand the First tend; leashable | Deferred |
| Chorus Crawler | 2 | Reinstated 2026-12-15: hive colonies that grow chorus and stabilise it outside domains (no taming; trees stay worldgen-only) | Proposed |
| Void Drifter | 2 | The End's fish; the large one is the grounded player's boat | Core |
| The Peeled | 2 | An Enderman unwinding toward First; brought to a well it supercharges it | Core |
| Aberrant Enderman | 2 | A converted First; hunted by its kin | Core |
| Endermite | 2 | Drawn to portal use; 2–5% Eye of Ender drop closes the pearl loop | Core |
| Breath Grazer | 3 | Filter feeder; net-positive breath; needs an active domain or a Heart | Core |
| Wyrm | 3 | Wingless lesser draconic; sheds Phantom Membrane | Core |
| Wyrm-shadow Phantom | 3 | Weaker End phantom; spawns near Wyrms, never from insomnia; cats suppress | Committed |
| Shellless Shulker | 3 | What Destabilised shulkers become; cracked shells | Committed |
| Ender Dragon (per cluster) | 3 | Patrols, perches, trails XP, sheds scales, replants posts; see The dragon | Core |
| Threshold Keeper | Overworld | Satellite miniboss construct; drops the Trial Key | Core |
| Chain Post | Feature | The grounding object; breakable; replanted by the dragon | Core |
| Dimensional Tear | Feature | Vertical slash; a village within \~2,000 blocks; pocket portal if framed | Core (framing deferred) |
| Well Heart | Feature | Refills the well over a day; unmineable; retaliates | Committed |
| Domain Coral | Flora | Bioluminescent domain health indicator; bleaches on clearance | Committed |
| Stabilised Chorus | Flora | Directed teleport fruit; Anchoring ingredient; not heritable | Committed |

Vanilla synergies worth keeping: frogs eat small Void Drifters for a Void Froglight; a large Drifter is ridden like a horse (sprint, and a charged leap that throws its rider ashore when it comes down over land), and Chorus Fruit on a Stick urges it on like a strider; Brewers lead-link like llamas; tamed cats suppress Wyrm-shadows; an Echo Shard near a Warden causes a moment of hesitation with no mechanical exploit. The Void Shard is cut along with its prismarine conversion: Drifters drop nothing, and nothing in the End needs another loose material. Large amethyst-cored chorus trees are seeded by worldgen in Chorus Groves and harvest like a geode.

## Lore

The End's story is never told; it is accumulated. Three eras, three architectures, and every unexplained thing in vanilla becomes a consequence of one of them. Players read architecture before anything else, so the eras must never blur: First geometry is phased and impossible, purpur is heavy and stable, dragon-era things are organic.

### Three eras

First, the Origin. The First lived at wells of their own liquid in a dimension where space was not reliable, and they were fine with that; they exist in slightly more dimensions than we do. They grew sculk the way we leave footprints.

Then the dragons. Dragons stabilised reality wherever they roosted. For the First inside a new domain this was a slow catastrophe: their wells decayed to void tears and they began to lose their shape. Before they finished, they built. The purpur cities are the First's last work, cruder and heavier than their old geometry because they were building in stable space for the first time, and the ships were how they moved between islands under a sky that suddenly had dragons in it. Then they lost themselves. Endermen are what they became: the stretched form compressed, the phase-walk collapsed into teleportation, the water weakness, the picking up of blocks as a residual building instinct, the speech that is the old language played backwards. Shulkers are the domain-evolved defenders left behind in the cities, and the cities survive only where the stability that shaped them survives.

The escape. The End was the First's home. When the dragons took it, some of them left. They reached the Deep Dark of the Overworld and built the Ancient Cities, and at the center of each they built a great frame pointing onward, somewhere further than the End: the place the souls go, which Mojang will open as the Sift. The story never says whether any First arrived. Beside each great frame they kept a small frame of their own, and those reach only the Dead Lattice, cold pockets of their own geometry, and no further. The Ancient Cities are waystations of an exodus, and the End is the home they left behind. Sculk in the Overworld is their residue; the Warden is residue given shape, which is why it hesitates at an Echo Shard; Echo Shards are what a First leaves when it finally fades, which is why a Recovery Compass finds what was lost.

The builders. Overworld people found Eyes of Ender and learned where they pointed. They mapped a cluster, built entry points around it, and left survey stations with a chart of the islands and a dragon on the vault door, because they knew what was there. The strongholds are theirs, and the Threshold Keepers are the guards they left.

### What vanilla gave us and what it now means

| Vanilla | Reading |
| --- | --- |
| Enderman sounds are reversed speech | The old language, degraded; the First speak the original |
| Endermen hate water, teleport, carry blocks | Phase collapse, void nature, a building instinct that outlived the builder |
| The Ancient City frame, Echo Shards, the Recovery Compass | The First's door onward (vanilla's to open, likely to the Sift); what a fading First leaves; a First artifact that finds what is lost |
| Sculk spreads on death; the Warden is sculk | First residue; residue given shape |
| Phantoms, insomnia, cats | Wyrm shadows bleeding through a thinned boundary; cats sense presences; in the End the shadows need no insomnia |
| Phantom Membrane repairs elytra | End material repairing End material |
| Chorus fruit teleports | Dimensional permeability; stabilised in a domain, it teleports with intent |
| Piglins zombify in the Overworld | The First convert inside a resummoned domain |
| The dragon egg, End crystals | Trophy and compass; the crystals heal the dragon and, through a cradle, temper what you put beneath them |
| End gateways | Replaced by the Eyrie's links, the same promise made physical |
| The End Poem | Plays on a player's first passage through an Eyrie link after a kill; its long dream reads better in an End you live in |

The Eye above the Lattice has no lore, here or anywhere, and gets a codename in the source so it cannot leak through a tooltip, an advancement or a changelog.

### The Sift

The lore is written so that Mojang's Sift (2027) confirms it rather than breaks it. The Sift's flora grows from red sculk and its story is about souls and a portal found deep underground; in this mod's reading the red sculk is First residue changed by souls, and the Sift is where the First were going. Nothing in the mod's text names the Sift. If Mojang opens the Ancient City frame to somewhere else, the reading still holds: the frame was their door onward, and the End was home.

## Naming and compatibility

### Names

Every name is final. Keep "The First" for the race and name their things after what they are, since "First" as a modifier reads badly in compounds.

| Thing | Name | Note |
| --- | --- | --- |
| Dragon fight island | The Eyrie | |
| Inner zone around the perch | The Roost | |
| Player-built paired portals | Rift Gate (halves: Anchor and Tether; a recalled old half is a Severed Tether) | "Rift" fits a door torn between places; the Tether names the bound pair |
| Satellite structures | Threshold Ruins | Pairs with the Threshold Keeper |
| Cluster map | Cluster Chart | |
| First transit dimension | The Lattice | |
| First transit structure | Lattice Gate | Was First Hub |
| Isolated dead pocket | The Dead Lattice | Was Dead First Space |
| First pool | Void Well | |
| Grounding object | Chain Post | |
| Retargeting item | Tuning Fork | |
| Outer Wastes floating-forms biome | Cut | Was Balloon Fields, then Still Reaches |

The vanilla stronghold portal keeps its vanilla name. Void Tears, Draconic Compass, Potion of Dimensional Phase, Potion of Spatial Anchoring and Potion of Ascent are as named.

### Compatibility

| Mod | Interaction |
| --- | --- |
| End Remastered | Not supported. It replaces the same stronghold and eye loop; the satellite frames take vanilla Eyes of Ender only |
| The Sift (vanilla, 2027) | Reserved hierarchy slot at Overworld tier, a tuning material and a pink sky colour, all empty until the Sift exists on the target version. The mod never alters the Ancient City's central frame |
| JADE | Shows the pickaxe requirement on portals and the Brewer's potion; no conflict |
| Quark | Paranoia complements the Wastes, do not duplicate; check Ender Watcher's niche before finalising Enderman changes; End Blossom present by default; Quark frogs are the Froglight source |
| Quark Oddities | Totem of Holding: no conflict now that the Tether is a normal item. Matrix Enchanting: altars and Void Enchantments go one above its ceiling |
| Aileron | Chain Post range tuned against its flight ceiling, not vanilla's |
| Scout | Navigation overlap review; the sky and the Drifting Eye are distinct enough to coexist |
| Supplementaries | Signposts label portal destinations; jars and pedestals may display First Liquid |
| Death and inventory mods | No priority rules needed; recall handles loss |
| Creature, biome, tech mods | Check overlap with the First, Drifters and Endermen variants; biome mods join the domain registry by tag; tech mods may answer the End's economic identity |
| Any mod adding elytra | Loot-table check in the compatibility pass |

### Server presets

One config switch picks a preset; every value in it can still be set by hand.

| Setting | Private (default) | Public |
| --- | --- | --- |
| Lattice Gates destructible | Yes | No |
| Recall while another player holds the Tether | Allowed | Refused |
| Dragon Heart removable from the perch pedestal | Yes | Only by the player who killed that dragon |
| Ender Relay communal pool inside domains | On | Off |

## Build order

Seven milestones, each testable on its own, ordered so nothing waits on an unbuilt system and the riskiest engineering (the per-cluster dragon fight) lands as early as its dependencies allow. M0 through M2 are playable with no dragon: enter the End through a cluster, travel by portal, come home by the void. Target platform is NeoForge 1.21.1. An admin command set (dump the lattice, teleport to cluster N, force a domain state, light every link, spawn a portal at a crack stage) and a config surface for every number in this document are part of M0, because a 32,000-block dimension cannot be tested by walking.

Releases follow the milestones. M0 to M2 ship on their own as the travel release: clusters, entry, Rift Gates and the void, with no dragon and no sky. The sky map (increment 16) moves to the end of M3, after the dragon fight, because it is a big rendering job that the travel loop does not need to be fun. M3 adds dragons and the sky, and each later milestone is its own update.

Art and sound are produced in two passes. Until M3, every new block, item and mob uses retinted and recombined vanilla textures and layered, re-pitched vanilla sounds, so nothing waits on art. From M3 on, each milestone carries its own original pixel art and sound work before release, following the sound plan.

The Sift checkpoint: build on NeoForge 1.21.1 through M3. When Mojang shows how the Sift is entered, decide whether to port before M4. The Dead Lattice (increment 35) is built last in M5 so the Ancient City work follows whatever vanilla does with that frame.

| # | Increment | Depends on | Done when |
| --- | --- | --- | --- |
| M0 | Foundation |  |  |
| 1 | Cluster lattice + domain registry, admin commands, config | — | A command dumps every cluster and answers "which domain is this position in, is it active, how old" |
| 2 | Coordinate scaling library | — | Unit tests pass for every dimension pair including modded inserts |
| 3 | Void tears: ocean below Y 0, pools, touch transports, bottle, drink returns to spawn | 2 | Fall in at End (8000, 8000), surface at Overworld (1000, 1000) |
| 4 | Potion of Dimensional Phase + charge components | 2, 3 | Correct arrival in every dimension; Nether ceiling and End void handled |
| 5 | Positional End frames, two-way, arrival platform | 2 | A vanilla stronghold portal lands at 8× and the return frame comes back |
| M1 | Clusters and entry |  |  |
| 6 | Stronghold cluster placement + nearest lookup | 1 | Eyes lead to the nearest satellite; /locate finds all; a cluster near spawn |
| 7 | Satellite structure, Threshold Keeper, vault, 2×2 frame | 6 | Clear, key, vault ejects the Chart, frame lights with 2–4 eyes |
| 8 | End cluster worldgen at exactly 8×, dense domain terrain | 1 | Every Overworld entry lands on an island |
| 9 | Arrival room | 5, 8 | Path B end to end with no dragon |
| 10 | Cluster Chart | 1, 7 | Map matches terrain and sky |
| 10a | M1 follow-ups (from the 2026-12-14 audit) | 3, 7, 10 | Ruin wall murals that teach the frame and the key; void-tear pools on island undersides, in crevices and on the surface; ruin layout variants and satellites in oceans or rivers handled; the Cluster Chart drawn as the End island cluster (dragon on the central island) instead of an Overworld map |
| M2 | Portals |  |  |
| 11 | Portal block + item + pair registry, recall, re-pair | 1 | Place, mine, carry, lose, recall; no dupes |
| 12 | Pearl activation; mobs and leashed entities pass | 11 | One pearl per traveler; a leashed mob follows |
| 13 | Tuning Fork, Nether and Overworld tuning | 11 | Base-to-Eyrie link works |
| 14 | Degradation, Broken Portal, XP Altar | 11 | Sixth move cracks, seventh breaks, altar repairs |
| 15 | Pre-placed satellite-to-Eyrie pairs, chained state, key unlock | 8, 11 | Key on the satellite half lights its Eyrie partner |
| M3 | Dragons and domains |  |  |
| 17 | Custom dragon entity (vanilla model, new AI) + per-cluster fight controller, scoped boss bar, kill unlocks all, gateways retired | 8, 15 | Two clusters, two live dragons, two independent fights |
| 18 | Domain runtime: boundary cloud, Chain Posts, breath, Grounded and The Air Clears | 1, 17 | Fly under the layer near a post and get pulled; above it, don't; break the posts and fly |
| 19 | The Roost: density, storm, falling XP, scale shedding | 17, 18 | Standing in the Roost for an hour pays |
| 20 | Kill rewards: Heart, Head, Wings, Eyrie Vault, bulk scales, first-kill XP | 17 | Every object drops; vault opens once per player |
| 21 | Destabilised effect and city decay timers; Heart zones restore | 1, 17 | Kill, watch Grazers shiver; walk one to a Heart and it recovers |
| 22 | Resummon with the Heart; permanence rule; colonist conversion | 17 | Heart stays on the pedestal; un-travelled links re-chain |
| 23 | Egg pulse and Draconic Compass | 17 | Both find a live dragon |
| 24 | Potion of Ascent | 18 | Flight above the layer; safe landing on expiry |
| 25 | Enderman stare threshold and dragon-head pacification | — | No dependencies |
| 16 | Sky: graph sync, Overworld sky layer, colours, merging, spyglass (built last in M3) | 11 | A friend at home sees the new link |
| 16a | M3 follow-ups (deferred while building M3; see history/decision-log.md) | 17–24 | The dragon's new AI: a moving centre, patrol route and perch cycle, replanting posts in person and thickening them along its routes (until then the domain replants posts on a timer and on resummon); the Dragonwing Elytra and its exemption from grounding; the Anchored upgrade and template; runtime decay of already generated cities and coral (step 21 timers); dome edge distortion; the amethyst-enhanced spyglass for the sky |
| M4 | Cities and loot |  |  |
| 26 | Domain and Decaying city variants via processors | 1 | Same city, two states, chosen by registry |
| 27 | Loot overhaul, Void Enchantments on held item, one-time altars | 26 | Sharpness VI by right-click; Mending excluded |
| 28 | Ender Relay with domain scoping | 1 | Two players in one domain share a pool; outside they don't |
| 28a | M4 follow-ups (deferred while building M4; see history/decision-log.md) | 26–28 | Decaying Cities: void-tear pools, First architecture, First Liquid, architectural fragments and ground fragment blocks in their loot, shellless shulkers, tilted ships; runtime decay of already generated Domain Cities; altar crystal colours per enchantment; the Ender Bundle; the Drifting Ender Eye in the Eyrie Vault (with step 30); End Cities keeping clear of Lattice Gates |
| M5 | The First |  |  |
| 29 | Lattice Gate + Lattice dimension (fixed position, virtual travel, skybox, the Eye) | 1 | Cross 200,000 End blocks with no chunk loading |
| 30 | Drifting Ender Eye | 26, 29 | Drifts toward the nearest Lattice Gate |
| 31 | The First: stretch-phase, voice, well offerings, sculk trail | — | Throw a nether star in the well and something happens |
| 32 | First village, Void Well, Well Heart, First Liquid | 31 | Bottle from the cloud without draining the well |
| 33 | Potion of Spatial Anchoring, real recipe | 18, 32 | Lattice to 200,000, drink, arrive at Overworld 200,000 |
| 34 | End Respawn Anchor | 32 | Die charged, items at the anchor |
| 35 | Dead Lattice: Ancient City side frames, dead dimension, Echo Shard tuning (built last in M5) | 11, 29 | A private void room per tuned pair |
| M6 | Ecology and biomes |  |  |
| 36 | Biome layer (distance rule, Wastes, Chorus Grove, First Margin, Void Kelp Forest); core creatures (Drifter first, then Grazers, Wyrms, Endermites); Domain Coral; Stabilised Chorus | 1, 8, 18 | Biome follows distance; every core loop renewable without a kill |
| 37 | Deferred creatures, one gravity biome, Brewer, Bundle; original sound and music pass; compatibility pass; balance config | all | Eyes-closed zone test passes; balance numbers confirmed in playtest |

## Sound and music

Sound is where the End's tone lives, because the design allows almost no words. The rules: every zone has a sound you can recognise with your eyes closed, silence is a resource, and every new sound starts from a vanilla one so it feels like it belongs. Every sound has a subtitle, as vanilla does.

### Zones

| Zone | Ambient bed | Music |
| --- | --- | --- |
| Active domain | Low breath wind, distant wingbeats, chain creak near posts; denser toward the Eyrie | The domain theme, rare, low strings over the vanilla End drone |
| The Roost | Storm rumble, lightning cracks on the pillars, crystal hum | None while the dragon lives; the boss fight uses its own track |
| Cleared domain | The bed thins over days as the ecology dies; wind without breath | None |
| The Wastes | Near silence; an occasional far First call; void-tear lapping near the ocean | Very rare, sparse piano |
| First village | Low resonance from the Well Heart, First voices nearby | None |
| The Lattice | Nothing at all. No ambient, no music, no footsteps | None |
| The Dead Lattice | A single cold tone, barely there | None |
| Ancient City side frame | The Deep Dark's own ambience, untouched | Vanilla |

### Signature sounds

| Event | Sound | Built from |
| --- | --- | --- |
| Chain Post drag | Chains whip out, a falling drag, the dragon's roar far off | Chain, anvil, dragon growl |
| Eyrie links lighting after a kill | Chains snapping one by one in sequence across the island | Chain break, amethyst chime |
| Rift Gate travel | A pearl throw pulled into a low thrum | Ender pearl, beacon, portal |
| Tether recall | A sharp reel-in snap at the Anchor; a dull click on the Severed Tether | Fishing reel, lodestone |
| Rift Gate cracking | Anvil-like stress at each crack stage | Anvil |
| Breath tide | The domain wind rises with the moon | Wind, breath |
| Destabilised creature | A shiver and a thin, cold exhale | Strider, glass |
| The First | Speech forward: the source of the Enderman's reversed voice. Limbs arriving before the body have their own soft whoosh | Enderman sounds reversed and re-pitched |
| Well Heart shriek | A muffled warden-like pulse | Sculk shrieker |
| Offering accepted / refused | A deep swallow / a soft surfacing splash | Bubble column, water |
| Goat horn in End air | Each variant plays longer and lower, with a void echo | Goat horns |
| Void-tear fall | A sudden muffle, then Overworld air rushing in | Underwater, wind |
| The End Poem | Plays on a player's first passage through an Eyrie link after a kill | Vanilla |

### Rules for mixing

- Nothing loud outside the Roost and the fight. The End should make players turn their volume up, not down.
- Ambient creatures fade in with their sounds and fade out the same way, in keeping with the ethereal rule.
- The Eye above the Lattice has no sound.
- Until M3 every sound is a layered, re-pitched vanilla sound; original recordings and the music tracks come with each later milestone.

## The Sift

The Sift is Mojang's fourth dimension, shown at Minecraft Live on 2026-09-26, playable in Minecraft Dungeons II and due in Java and Bedrock in 2027. What is known: a pastel, pink look; "shifting tides" that affect players; hazardous blocks; friendly and hostile mobs; biomes including Singer's Meadow, where flora grows from red sculk, and Carapace. Dungeons II tells of souls, rifts between dimensions and a portal found deep underground. Mojang has not said how it is entered in Minecraft.

The mod uses the Sift five ways.

1. The lore points at it without naming it. The End was the First's home; the Ancient City frames were their door onward. The Sift's red sculk reads as First residue changed by souls. See [Lore](13-lore.md).
2. The mod never touches the Ancient City's central frame. Its Dead Lattice portals sit in a side frame beside it, and they are built last, after Mojang shows its hand.
3. The hierarchy reserves a slot. The Sift sits at Overworld tier, 1:1, with its own tuning material and a pink sky colour, all filled in once it exists on the target version.
4. The breath tide borrows the idea of tides as a dimension rule: the domain cloud rises and falls with the moon. See [Dragon domains](04-dragon-domains.md).
5. Tone by contrast. The Sift will be the whimsical, crowded, living dimension, so the End is the austere one, and whimsy is cut rather than dressed up.

Version plan: build on NeoForge 1.21.1 through M3, then decide on a port once the Sift's entry is known.

Sources: [Xbox Wire](https://news.xbox.com/en-us/2026/09/26/minecraft-new-dimension-sift-dungeons-2/amp/), [PC Gamer](https://www.pcgamer.com/games/survival-crafting/minecraft-is-getting-its-first-new-dimension-in-15-years-and-it-is-riotously-pink/), [Beebom](https://beebom.com/minecraft-dungeons-2-lore-confirmed-by-mojang-in-latest-stream/).

## Resolved questions

Nothing in the design is open. Each former question and its answer:

| Question | Decision |
| --- | --- |
| Overworld cluster spacing | 4,000 Overworld (32,000 End) by default; 6,000 / 48,000 is a config alternative only |
| Enderman changes | Stare threshold and dragon-head pacification everywhere; phased movement cut; language handled in the sound plan |
| Rift Gate recipe | Ships enabled: Nether Star, two Lodestones, two Shulker Shells, four Crying Obsidian; one pair per craft |
| Recall while another online player holds the Tether | Allowed; the public preset refuses it |
| End Remastered | Not supported; frames take vanilla Eyes only |
| Well Heart retaliation | A warden-like shriek: Darkness, the attacker phased about 32 blocks away, the village's First gone for a day; no damage |
| Offering responses | A fixed table of usual and occasional responses, shifted by horn, time and draining; non-energy items float back |
| Dragonwing Elytra numbers | 864 durability, 4× drain in an active domain, membrane repairs 50%, a scale 25% |
| Dragon Scale upgrade | Anchored: items cannot be lost to the void or void tears; no combat stats |
| Eyrie Vault loot | Always a Rift Gate pair and a Drifting Ender Eye, plus two rolls from Void Enchantments, the trim template and scales |
| Destabilised timers | Grazers 5 minutes, Wyrms 1 day, coral 2 days, shulkers 7 days, cities 10 days (in-game), all computed from the clear tick |
| Spatial Anchoring extended tier | Dropped |
| Dead pocket contents and Ancient City placement | A small set of fixed cold First rooms; a side frame beside vanilla's central frame, never inside it; built last |
| Void Shard to Prismarine | The Void Shard is cut |
| End Respawn Anchor recipe | Creaking Heart, four Echo Shards, four Crying Obsidian |
| Large chorus trees | Worldgen-seeded in Chorus Groves; the reinstated Chorus Crawler does not plant them |
| Gravity biomes | Bounded field volumes saved with the island group; still deferred past 1.0 |
| Sound design | See [Sound and music](16-sound.md) |
| Naming | Rift Gate (Anchor and Tether halves), Lattice Gate, the Dead Lattice; Still Reaches cut |
| Proposed mechanics (crystal tempering, heal-spill XP, breath storm, post replanting, Threshold Keeper) | All accepted |
| Dragon entity | The vanilla dragon is cut; each cluster has a new dragon entity on the vanilla model |
| Items and text | Mod items may carry a one-line tooltip saying what they do; nothing the mod adds ever opens a screen |
| Existing worlds | Out of scope; new worlds only |
| Teaching without text | Ruin murals, item tooltips and advancements |
| Public servers | Private and public presets (see [Naming and compatibility](14-naming-and-compatibility.md)) |
| Performance | A budget per system (see [Scale and geometry](02-scale-and-geometry.md)) |
| Art | Vanilla-derived until M3, original art per milestone after |
| The Sift | See [The Sift](17-the-sift.md) |

Settled before this and not reopened: 8× scale; key lights one link and the kill lights all; the Homing Tether; grounding from Chain Posts; the domain registry over biome tags; the Heart as the resummon key, not consumed; the egg as trophy and compass; Lattice travel without moving the player; Lattice Gates destroyable; offerings into the well instead of inventory pull; No-GUI; splash and lingering dimensional potions; the void-tear ocean everywhere; the ethereal ecology rule.
