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


The mod replaces the End with a dimension eight times the Overworld's scale, organised into regional clusters: a dragon's island (the Eyrie) ringed by satellite islands, all inside the dragon's domain, with vast Wastes between clusters. Each cluster corresponds to a star-shaped group of strongholds in the Overworld at one eighth the spacing. Two travel networks sit on top. The portal network is player-built: paired physical portals that link satellites to the Eyrie, Eyries to bases, and anything to anything once players start carrying them. The Lattice is ancient: a transit dimension a Sealed First Liquid opens, where a player crosses hundreds of thousands of blocks in seconds to a First well or a star they locked. (The Lattice Gates that once led into it were cut on 2026-12-19; their stones stand as the arrival court beside each satellite's arrival room.)

The dragon is not the point. Leaving it alive keeps a thriving domain that pays out services: falling XP, scales, breath, intact cities. Killing it pays out objects: its heart, head, wings, hoard and scales, and lights every link on its island at once, at the cost of watching the domain die around you. The deeper game is building and maintaining a portal network across many clusters while slowly learning what the First were.

### A first session

You follow Eyes of Ender and they lead you not to a stronghold but to something smaller a few hundred blocks short of one: a trial-chamber-style ruin with an End aesthetic. You clear it. The construct in its last room drops a key. Behind the dragon-motif door the vault ejects a physical map, a 32:1 rendering of an island cluster with a dragon on the central island, and the 2×2 frame in the next room already has two Eyes in it. You add two more.

You arrive in a quiet room on a satellite island. Outside, breath clouds drift at mid-height and the horizon shimmers like the inside of a dome. The map says the Eyrie is to the northeast, and the floating gate in the corner of the room matches a mark on it. You throw a pearl into it and step out onto the Eyrie, beside a twin of the gate hung with chains: there is no going back that way while the dragon lives, only the Eyrie's own portal home. The dragon is overhead. Lightning walks across the pillars. Everything around the perch is alive: slow creatures grazing the clouds with their mouths open, serpents in the breath, glowing growth on every surface. You deploy nothing, because you have no elytra, but you learn fast what the posts with chains do to anyone who tries.

You leave through the link, come back with friends, and one night you kill it. The storm collapses into a fog you can bottle. Every frame on the island snaps its chains and lights in sequence. The vault under the perch opens for each of you once. The heart is in your hand, and everything around you has started to shiver. Back in the Overworld, people look up and see a radial pattern of stars where there was nothing. Your network is visible from home.

## Dimensional scale and geometry


One Nether block is eight Overworld blocks is sixty-four End blocks. The End is 8× the Overworld; this is fixed and everything below derives from it. Moving up the hierarchy (Nether to Overworld to End) multiplies coordinates by 8 at each step; moving down divides. Additional modded dimensions can be inserted anywhere in the hierarchy by config.

The Sift, Mojang's fourth dimension (due in 2027), has a reserved slot: Overworld tier, 1:1 with the Overworld, so Sift-tuned links land at the same X and Z. Its tuning material and sky colour (pink) are config entries that stay empty until the Sift exists on the mod's target version.

The End is therefore eight times slower to cross on foot than the Overworld. It is a shortcut only through the portal network and the Lattice, never by traversal. Two ways to use it for distance: build the network once (a one-time setup that then costs a pearl per trip), or brew Spatial Anchoring for a one-time fast trip.

### The cluster lattice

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


Vanilla ring-based stronghold generation is replaced by a custom structure placement that reads the cluster lattice. Each cluster in the Overworld is one main stronghold at the center and 3–11 satellite structures 250–750 blocks out in a star or hex pattern with noise displacement. The placement implements nearest-structure lookup, so Eyes of Ender and /locate keep working; Eyes fly to the nearest satellite, which makes the safer path the one players find first and the Cluster Chart the way they find the main stronghold.

| Structure | Count per cluster | What it is | Where its portal goes |
| --- | --- | --- | --- |
| Main stronghold | 1 | Full vanilla-style stronghold, with a loose player-owned portal pair in the portal room | Directly onto the Eyrie, inside the dragon's domain. High risk, for players who know what they are doing |
| Satellite structure | 3–11 (most often 5–7) | A small classic stone-brick stronghold (the Threshold Stronghold): stair, corridor, survey library, storeroom with the Cluster Chart, portal room with a 2×2 frame; a pillager survey camp at its door | A quiet arrival room on the matching satellite island |

### Inside a satellite

The Threshold Stronghold (1.0.0, replacing the Threshold Ruin) sits on every satellite point: a half-buried stronghold in the classic stone-brick style. A stair down from a dug-out gatehouse, a corridor, the survey library, a storeroom whose chest holds the Cluster Chart (a 32:1 physical map of the cluster showing the Eyrie and every satellite at accurate relative positions) and a Keeper's Survey (an End map to the nearest Keeper's dungeon, see below) and a spent Void Altar, and the portal room: the 2×2 Threshold frame on a dais between railed lava pools, a silverfish spawner (config), one of the builders' End-stone murals over it. Pillagers have found it first: a survey camp round the stair's mouth (two tents, a campfire, crates, a cartography table, Illager banners) and a few persistent pillagers, a captain among them (`stronghold.*` config). Where water lies round the mouth (a river, lake or sea over the stair), the camp moves to the nearest dry, level ground within `stronghold.campSearch` (96) blocks, on a grid of `stronghold.campSearchStep` (8). There is no boss in the Overworld any more.

The Threshold Keeper is a construct the stronghold builders left to guard their survey: end stone and chains animated by a single Eye of Ender. Slow heavy melee, a telegraphed chain sweep, a chain pull at range that previews domain grounding, and a vulnerable window after the sweep. It drops a Trial Key for each player who fought it. Since 1.0.0 it guards the Keeper's dungeons in the End: far out in the Wastes (at least `keeper.dungeon.domainDistance` past any domain's edge, at most one per `keeper.dungeon.spacing` square, its footprint at least `keeper.dungeon.wellClearance` (24) from a First well's Heart), cut into the stone of an island thick enough to hold it under `keeper.dungeon.cover` blocks of rock. A shaft from a broken parapet on the island's top, a corridor with a spawner alcove (a Chainbound Crawler spawner by default, `keeper.dungeon.spawner*`), the Keeper's hall (four banded columns for cover from the Glare, murals, chains and soul lanterns, and two Shellwards standing guard by default, up to three, `keeper.companions.perHall`) and the reward room: the Keeper's vault takes a Trial Key once from each player and gives it back unbound (the dungeon lies far from any domain, so it opens whichever chained gate the player chooses), with a Rift Gate for each player who fought that Keeper (`keeperHunt.gateNeedsFight`; the fight is saved with the world, keyed by the Keeper's post) and a Keeper's Survey that leads to the next dungeon, beside four of the builders' urns (decorated pots, one stack of loot each). No furniture, no chests or barrels. Extra Rift Gates find them by the structure tag `#endoverhaul:rift_gate_targets` (`KeeperDungeonStructure.arrival` gives the standing spot at the shaft's foot). The 2×2 End frame takes a minimum of two Eyes and a maximum of four, always vanilla Eyes of Ender. End Remastered is not supported, because it replaces the same stronghold and eye loop.

The Keeper's companions (2026-12-17, Rowen asked for "1-3 similarly themed mobs"; config `keeper.companions`):
- Chainbound Crawler: a Seam Crawler the builders yoked into the Keeper's service (an End Stone plate riveted on, a chain collar and a trailing chain, one green Eye among its slits; the Seam Crawler's rig and clips, with its own heavier walk and a chain lash wind-up, lash and yank since 2026-12-18). The dungeon's spawner makes it. It is not afraid of light and moves steadily (no bursts and freezes), has armour from its plate, and at 3–8 blocks rears for a short wind-up (`keeper.companions.lashWindup`) and lashes its chain at a target still in sight and reach: a yank toward it and two seconds of Slowness, a small copy of the Keeper's chain pull. Drops String, sometimes a Chain.
- Shellward: a Shellless Shulker housed by the builders in a box of the Keeper's banded End Stone, bound with chain, on four stubby feet. It stands shut at its post until a player comes within 6 blocks, hurts it, or the Keeper wakes. Shut it takes a fifth of any damage; to fight at range it opens and charges a small Glare (1.5 s) that only lands if the target is still in sight, so the hall's pillars are the counter, then stays open (full damage) for 1.5 s. Up close it shoves with its shell. When one breaks, the Shellless inside crawls out half the time. Drops End Stone Bricks and Chain, sometimes a Cracked Shulker Shell.
- With the Keeper: hurting the Keeper turns every Chainbound Crawler and Shellward within 24 blocks on the attacker (if they aren't already fighting), the Keeper's rising wakes its Shellwards, and its death breaks them all.

The Keeper's fight (decided 2026-12-14) has three phases.

- **Waking.** It stands dormant at its post until a player comes within 8 blocks or strikes it. The waking blow glances off. It rises for two seconds, invulnerable, and only then shows its boss bar, to players in the hall.
- **Guard.** Slow heavy melee, the chain pull at range, and the telegraphed sweep, after which the Eye is exposed.
- **Unbound (below 60%).** It sheds its chains. The sweep comes twice, the second quicker, before the opening. It gains the Chain Slam: a ring marks the floor, then everyone standing inside is hurt and thrown up. Jump or step out.
- **Bared Eye (below 25%).** It moves faster and its openings last half again as long. It gains the Eye's Glare: a line of light grows toward a target at range and burns them only if they are still in sight when it lands. The hall's 2×2 pillars are the cover.

Arrows and other projectiles do half damage unless the Eye is exposed, so the fight is fought in the hall. If its target leaves the hall or no one fights it for ten seconds, it walks home and heals to the top of its current phase; phases never reset. Every number is a config value.

The fight reads true (audit 2026-12-19, config `keeperCombat`): its melee lands within ±15% of its attack (`meleeSpread`; the iron golem's own roll was 50–150%), and no single blow skips a phase: a guard-phase blow stops just inside Unbound and an Unbound blow stops at 15% health (`lastPhaseFloor`), so the Bared Eye is always fought. Its health grows by half for each extra player who fights it (`healthPerFighter` 0.5, up to `maxFighters` 4: players near when it wakes and anyone who hurts it; it keeps its share of health, so phases line up). XP (120), the knockback of the pull, sweep and slam, and the Shellward's and Chainbound Crawler's XP are config values. Shellwards stand shut through Peaceful instead of vanishing. No new phases or bars.

The Keeper hunt (audit 2026-12-19, config `keeperHunt`). A fallen Keeper leaves a Trial Key for each player who hurt it and is within 48 blocks (`keyPerFighter`, at most `maxKeys` 4), each one only its fighter can pick up; with no fighter near it leaves one key for anyone. Every Threshold Stronghold chest holds a **Keeper's Survey** (`strongholdSurveyChance` 1.0): a map of the End centred on the nearest Keeper's dungeon to the chest's End position, a red X on the hall and the islands round it drawn in from the seed (`surveyPreview`). The Keeper's vault holds another that skips its own dungeon (`surveySkipOwn` 160) and leads to the next, so one Keeper leads to another and each pays its fighters a Rift Gate. The search takes the dungeons' candidate chunks from the seed, thins them with the island test, and runs the start's own ground test on the noise for at most `surveyChecks` (8) of the nearest, within `surveySearch` (12,288 End blocks); it generates and loads no chunk. With no dungeon in reach the survey is a Cluster Chart instead.

### End frames

End portal frames are positional and two-way, like Nether portals. The Overworld frame lands you at 8 × its position, and the return frame in the arrival room brings you back. Frames cannot be crafted or moved, so every entry point was placed by the lattice. If the target chunk is void, vanilla's obsidian-platform logic is reused.

The arrival room on a satellite island holds the return frame, the island's own portal half, a broken frame as a visual hint that portals can be moved, and no hostile mobs. The satellite's portal half is pre-paired with a half on the Eyrie. **Chained only on the dragon's side** (w3-portals, 2026-12-20, Rowen: "they should only be locked from the End on the dragon's side ... since the player doesn't have a key"): the satellite's half is lit and open, so a fresh player with no Trial Key throws a pearl into it and crosses straight to the Eyrie; the Eyrie half hangs the chains and will not send anyone back until the link is freed. A Trial Key used on either half frees that one link early (both ways, and a resummon leaves it lit), so every satellite keyed is one more two-way spoke of the hub; the dragon's death frees every remaining link at once. Nobody is stranded on the Eyrie: its own 3x3 portal is always lit and two-way to the main stronghold's portal room (`EyriePortal`), a short walk from the ring of halves, and a void death respawns in the Overworld as ever. While its link is chained neither half can be mined (both are bound) and no mob walks through it, so the free trip out is not a portable Eyrie teleporter or a funnel for strays. Game tests `aKeylessPlayerCrossesOutToTheEyrieButNotBackUntilTheDragonDies`, `aTrialKeyFreesTheWayBackFromTheEyrie`; smoke "a keyless player crosses a satellite's gate to the Eyrie ...".

Routes a fresh player takes (the same table is in the w3-portals PR):

| From | To | How | Key needed |
|---|---|---|---|
| Overworld Threshold Stronghold | its satellite's arrival room | the 2x2 Threshold frame | no |
| Satellite arrival room | Overworld (the same stronghold) | the room's lit return frame | no |
| Satellite arrival room | the Eyrie | the satellite's Rift Gate half, an ender pearl | no |
| Eyrie | that satellite | the Eyrie half of its link | yes, until the dragon dies (a Trial Key frees it early) |
| Eyrie | Overworld main stronghold | the Eyrie's lit 3x3 portal | no |
| Overworld main stronghold | Eyrie | the stronghold's portal room | no |
| Satellite | Keeper's hall / shrine / crypt and back | the waystone's extra gates (never chained) | no |
| Keeper's hall | the satellite's Keeper waystone | the far half of the Keeper gate | no |

The arrival court (2026-12-19; docs/07): `arrivalCourt.distance` (30) End blocks out from a satellite's arrival room, on the first side whose ground is near the room's floor, stand the stones of the cut Lattice Gates: a ledge court in one of three forms, the old frame fallen flat into the paving, the First's standing stones, a Wayfinder stone whose rod already points at the nearest First well (within `arrivalCourt.wellSearch`, 12,288; with none, at the Eyrie, never up), and a builders' urn of Architectural Fragments (a Void Well takes them back: docs/07). It reads as the place the First once arrived. Nothing in it is a portal.

The ruins also teach, without words. Wall murals (painting-sized carved panels) show a pearl thrown through a frame, a frame struck with a fork beside a diamond, debris and an eye, and a chain dragging a winged figure down. Every mod item has a one-line tooltip saying what it does. Advancements name experiences ("Grounded", "The Air Clears"; the whole tree is under Discovery below). Nothing explains the lore.

No player is forced into the arena on first entry. Nobody arrives with elytra, so first arrival is grounded by circumstance; the Chain Posts matter on the return trip and in every cluster after the first.

### Discovery: the advancement tree (2026-12-19)

Gameplay audit ticket E: the mechanics a player would never find without the source code get a way in. The End has its own advancement tab, "The First's Home" (`endoverhaul:root`, earned on first entering the End, End Stone background), with 40 advancements under it; Surveyed (find a Threshold Stronghold) stays under vanilla's Eye Spy, since it happens in the Overworld. The titles name an experience, the descriptions say plainly what to do, and nothing in them explains the lore.

- The First: Stones That Waited (stand in a satellite's arrival court) → Their Village (find a First village) → Something Given (a well takes an offering) → What They Give Back (First Liquid) → Through the Lattice (enter the Lattice with Sealed First Liquid); A Scale for the Well (offer a Dragon Scale); A Keepsake (a First Trinket) → First-sight (look through a First-sight spyglass); A Song for the Well (a goat horn a well hears); Seen to the End (watch a Hollow fade); A Life Kept (bring a steadied Hollow to a well, challenge); Returned (lead a Peeled to a living village's well); Laid to Rest (kill an Aberrant where the First see it). The Whole of Their Home (walk all ten End biomes, challenge) hangs from the arrival court.
- Domains and dragons: Under a Living Dragon (enter a living domain) → Grounded, Above the Chains (the Potion of Ascent's effect), The Air Clears, Borrowed Breath (bottle settled breath), Lighter than Air, Elder Rider (tame an Elder Wyrm), Hush (feed a young dragon by hand), A Wyrm of Your Own (feed Breath Gel to a tended Wyrm), Too Young (kill a young dragon), The Domain Falls (slay a domain's dragon) → The Spire's Hoard, A Heart Set Down, The Dragon's Own Wing (a Dragonwing Elytra), No One's Dragon (slay a wild dragon, challenge).
- The rest: The Keeper Falls → The Custodian Falls (challenge); Through the Rift (a Rift Gate crossing); Stored in the Dark (an Ender Relay deposit); Hoarded (steep a Hoard Crystal) → A Slow Battery (a Hoard Crystal set against a placed Drift Crystal or a Lift Pad); A Garden That Floats (a Shelf Crystal Bud grows in a placed Drift field while you stand in it); What the Scutter Found (a Scutter you fed digs up a find); Kept Count (draw XP back out of an Onlooker); A Patient Rider; From the Void.
- Triggers: vanilla ones wherever they see the thing (location with a structure or biome, inventory_changed, player_killed_entity, tame_animal, using_item, effects_changed, placed_block, changed_dimension), and three of the mod's own, fired server-side by the code that makes the thing happen (`advancement/ModTriggers`, called through `ModAdvancements`; never for a fake player): `endoverhaul:end_moment` with a `moment` (`advancement/Moment`: an unknown moment fails to load), `endoverhaul:well_offering` with an optional item predicate on what the well took (a gift, a small gift or bleached coral; never what floats back), and `endoverhaul:hollow_fate` with `fate` `saved` or `witnessed`. No advancement uses `minecraft:impossible` any more. Goals give 30 XP, challenges 100.
- Jade lines added the same day: a Hollow (how much of it is left, and that a freed mote would steady it; or steadied, lead it to a well), a Peeled (it can be leashed, and where to take it), a Wyrm Egg (its cracks, whether it is warm enough to go on, and whether it was set down by hand), a tended Wyrm, and a young dragon (calm after a meal, or skittish). Recipe viewers get a Hollow page on the Bottled Void Mote and a Cluster Chart page on a Filled Map named for it.
- Tests: `AdvancementGameTests` (every advancement loads, its parent exists, it is in the End tab, its text is in the lang file, no criterion is impossible, every moment has an advancement; each custom trigger through a real hook: bottling breath, a well's offerings, a Hollow witnessed and saved, a young dragon fed, a Hoard battery set, a bud grown in a home field, a fed Scutter's dig; every info page has its text).

## Dragon domains


A domain is the dragon's territory: a circle of \~8,000 End blocks around the Eyrie covering every satellite. It is an ecosystem, not an obstacle, and it is where the End feels most like the vanilla End. Players arriving by any stronghold portal arrive inside one.

### The domain registry

Biomes are baked at worldgen and cannot change when a dragon dies, so domain state lives in a runtime registry, not in biome tags. For each cluster it stores the center, radius, state (active, cleared, resummoned), the tick it was cleared or resummoned, and the Roost's extent. Any biome can carry the domain effect; the registry decides whether it currently does. Every system that cares (grounding, breath generation, Relay scoping, Grazer survival, coral, First spawning, city decay, the Destabilised effect) asks the registry "is this position in an active domain, and how old is it" and nothing else.

### Wild dragons and the life value (1.0.0)

About one cluster in two (`lattice.wildChance`) also holds one or two wild dragons (`lattice.wildMax`) besides the portal dragon on its Eyrie. Each wild nest is a seeded point out past the cluster's own domain (deterministic from the seed, so world gen raises a small island under it, `wildDragons.islandRadius`), clear of every other domain by its own reach and of the line halfway to every neighbouring cluster, so two clusters' wild dragons never share ground. A wild dragon is the cluster dragon in a smaller, weaker form (`wildDragons.renderScale`, `wildDragons.health`; the server sets the scale and syncs it, so the model, the dragon's own box and its head, neck, body, tail and wing hit boxes all shrink by it, the parts placed at vanilla's offsets times the scale, and melee, arrows and its wing knockback hit what is drawn): it rises over its nest when a player first comes within `wildDragons.wakeDistance`, and its nest is a low broken ring of End Stone and Obsidian laid then (the nest bowls are the structures work). It is not the portal fight: no boss bar, no Heart or Head or egg, no links snap, no Free the End or Monsters Hunted credit and none of vanilla's 500 death XP; it drops `wildDragons.membranes` Wing Membranes, `wildDragons.scalesMin..Max` Dragon Scales and `wildDragons.xp` (400, less than an Eyrie dragon's repeat kill; both grow with the fighters, `dragonCombat.*`) XP on its nest. Every wild dragon has a full domain of its own (`lattice.wildRadius`, 150 Overworld blocks): its own registry entry (ACTIVE, SLAIN), Chain Posts and grounding, breath, the storm deck and domain weather, synced to clients like the Eyrie's, and a breath zone round its nest like the Eyrie perch's (48 to 96 blocks, noisy, `eyrie.breathZone*`): no flora, scorched ground, no natural spawns. Wild dragons ignore other dragons. A slain wild domain destabilises like any dead domain (its posts crumble, its coral bleaches, the First colonise it, counted apart from its cluster's own domain) and, having no perch, Heart or pillars, it can never be resummoned. It recovers by itself instead (Claude's design call, 2026-12-18, in line with "after a kill the alive look fades over days"): `wildDragons.returnDays` (7) in-game days after the kill, once no player is within `wildDragons.wakeDistance` of the nest (checked every `wildDragons.returnCheckTicks`), a new wild dragon takes the nest (`ClusterFights.tickReturns`; pure rule `DomainLife.wildReturnDue`). The domain is ACTIVE again from that moment, so its life is full at once, any egg seeding is cleared, its Chain Posts re-stabilise over time (the timed replant and the dragon's own), its coral and Destabilised creatures recover, and the dragon itself rises over the nest the next time a player comes near, as the first one did. A First colony that moved in stays on as neighbours (no conversion, unlike a resummon), though no more colonists arrive. The registry keeps each slain wild domain's cell and nest number (`DomainRegistry.wilds`, saved with it) so the server finds the nest again. `wildDragons.returns` false keeps a slain wild domain dead for good, short of a placed Heart sheltering a patch of it. Game test `aSlainWildDomainGetsANewDragonAfterReturnDays`.

**Young dragons (docs/20, built 2026-12-19).** An old wild nest (its dragon `youngDragons.minAgeStep` age steps old) settles one or two young dragons on islands at the rim of its domain, on the side away from other dragons, each with a small domain of its own (`youngDragons.radiusShare` of a wild one's) that never overlaps another dragon's; no fit, no young. Young domains are kept in the domain registry, not the lattice (world gen never sees them), and the server's domain questions (`Domains.at`, `livingAt`, `sources`, `layerNear`) take them in by the one nearest-edge rule, so they give life, breath, weather and (through the posts the young plant) grounding, and go to clients with the other domains. When the parent dies its young scatter and their domains fade over `life.fadeDays`, then are forgotten. Details in [Open questions settled, Dec 18](#open-questions-settled-dec-18).

Life comes from living dragons. The **life value** (0..1) at a spot is the sum over every dragon's domain, capped at 1: full out to 70% of the domain's radius (`life.full`), halving every 5% of the radius past that (`life.halfStep`), nothing past 105% (`life.cutoff`). When a dragon is killed its domain's life does not vanish: it fades to nothing over `life.fadeDays` (3) in-game days from the kill time the registry keeps. Biomes stay fixed at world gen; the life value decides how alive a place looks and sounds now. The Grove's haze, the breath particles under the cloud, the domain's ambient bed (down to `life.loopFloor`) and its additions (`life.additionsMin`), Breath Moss creeping, breath clouds settling round players (none below `life.breathMin`, more as life rises; the Roost's thick breath only while its dragon lives), the domain music (from `life.musicMin`), and Breath Grazer and Wyrm spawns (none below `life.spawnMin`, fewer as life thins; they keep spawning through the fade, not only in an ACTIVE domain) all follow it, so a killed domain fades over days instead of snapping off, and a domain's edge thins out instead of ending on a line. Server code asks `Domains.life(level, x, z)`; clients get the nearby domains from the domain sync and work out the same sum (0 outside the End, and the list is cleared whenever a player leaves the End, so no haze follows them home). Whether a spot is *in* a domain has one rule for every system (`ClusterLattice.domainAt`): the domain, main or wild, whose edge lies farthest outside it.

**The egg re-seeds a slain domain (audit F, Rowen 2026-12-18).** A vanilla Dragon Egg set on top of a placed Dragon Heart inside a slain domain (main or wild) slowly brings that domain's life back with no dragon and no fight: the domain's strength climbs from whatever its fade has left, evenly, to a living domain's full life over `life.seedDays` (5) in-game days (`domain.DomainSeeding`, counted by the server every `life.seedIntervalTicks`; the pure maths is `DomainLife.seedAdvance`/`seeded`). The seeding is kept in the domain registry beside the kill time, so it is saved and goes to clients with the life sources like any strength; taking the egg or the Heart away stops it and keeps what was won, and putting one back carries on. Only the life comes back (haze, breath, ambience, music, Grazer and Wyrm spawns): the domain stays slain, so its posts do not hold, its storm does not return and Destabilised creatures are not saved by it. Portal particles rise from the egg while it seeds, Jade shows the Heart's progress, and the egg's tooltip says what it does. A resummon (Heart on the perch plus crystals) is the other road: a living domain is never seeded, and a change of state (the resummon, a later kill) clears the seeding, so the two do not stack.

### The boundary

The domain is a cloud. Dragon's breath hangs as a cloud layer over the whole region at a mean height of Y 160 (config), visibly denser toward the Eyrie and thickest near the edge. Reaching the cloud is the boundary test.

The cloud breathes. Its height follows a breath tide tied to the moon: highest (Y 176) at full moon, lowest (Y 144) at new moon, sliding between them through the cycle. A low tide brings the Chain Posts' ceiling down and makes climbing out easier; a high tide pushes it up. Players who read the moon plan their crossings around it. Every system that uses the cloud height (grounding, Ascent, breath generation) reads the current tide rather than a constant. A faint dome-like distortion marks the edge from outside, and leaving an active domain fires the advancement "The Air Clears".

### Chain Posts and grounding

Grounding is not a field. It comes from Chain Posts: sculk-sensor-like placed objects scattered through the domain, densest near the Eyrie and along the dragon's routes. When a player fall-flies below the cloud layer within range of a post, its chains animate out with a distinct downward trail, the dragon roars, and the player is dragged to the ground; the advancement "Grounded" fires on the first drag. Short bursts of flight are possible; sustained flight is not. Above the cloud layer there is no grounding, so climbing above the clouds is a skill-based exit, and the Potion of Ascent is the fast route to it rather than a separate bypass.

Posts are breakable. Clear every post in an area and that area is free to fly in, until the dragon replants them on its patrol. This is the middle path between killing the dragon and walking, and it gives the dragon a job. When a domain clears, all posts go inert and crumble. Post range and density are config values and the two main balance levers for the domain.

A grounded player's way across the void is the large Void Drifter: a ridden Drifter crosses the void-tear ocean between islands, inside domains and across the Wastes alike, without triggering Overworld transport. Domain terrain is also denser than vanilla's outer islands, so ender-pearl hopping between neighbors is possible.

### Breath

Breath clouds generate slowly throughout the domain and can be bottled with glass bottles. A player can farm dragon's breath without killing anything, accepting the Chain Posts as the price.


**The storm deck is drawn from a cached mesh (2026-12-18).** The deck's boxes (up to `deckMaxBoxes`) are worked out a few times a second; each rebuild uploads them to the graphics card once, with every face a box may show before the next rebuild, and a small shader (`storm_deck`) glides them with the drift, heaves and swells them, thins them near the eye and keeps only the faces turned to the camera, exactly as the old per-frame boxes did, before the same see-through layer is laid over the world at `deckLayerOpacity`. `deckCachedMesh` false builds them every frame as before (the same look), and so does a shader that fails to load. With an Iris shader pack in use the deck is drawn after the pack has finished the frame, against the world's depth, built every frame through the same see-through layer as without a pack (`client/PackPass`, `shaderPackPostEffects`; see the Iris row in docs/14); only with that off are the boxes drawn inside the pack's pipeline, straight over the world, each at `deckLayerOpacity`. The deck follows the player's own Clouds setting, not the one a pack reports (Iris turns Clouds to Off for any pack that draws its own clouds, which hid the deck under Complementary, BSL and MakeUp; 2026-12-19). `deckTimingLog` logs what drawing the deck costs per frame.

**The far storm towers (weak spots 2026-12-18).** From 600 blocks and more outside a domain its storm read as a low bank: every far mass was drawn as one flat box as wide as it, and the bank stood a quarter of its height at the rim. Now a lone box standing for a far mass keeps the mass's own proportions (a tower stays a tower), the bank stands half its full height at the rim (`deckWallHeight` 260 at the heart), more of its heaps rise as towers on stems as broad as their heads, and a mass pulled in from past the drawing distance also stands taller than its true height by `deckWallRise` (0.4; 0 is true height), as `deckWallLoom` already made it wider. A tall far mass now takes two or three boxes instead of one, all inside the far wall's share of `deckMaxBoxes` (at most half), drawn by the same cached mesh and per-frame fallback.

**Hearts breathe clouds (1.0.0, V1-F).** A placed Dragon Heart breathes out breath clouds: the server sends every player the Hearts placed in their dimension (`domain.HeartSync`, the nearest `heartClouds.maxHearts`), and the client keeps `heartClouds.cells` storm cells round each, born small at the Heart and drifting out on a slow curl to `heartClouds.radius` (96) blocks over `heartClouds.cycleTicks`, gathering and thinning as they go (`domain.HeartClouds`, pure, a function of world time so every player sees the same breath). They are drawn with the storm deck's see-through boxes. Inside a domain they join the deck at its height and feed it: the deck's own cells near a Heart are shaped at up to `heartClouds.deckFeed` more storm strength, so the deck heaps up round a hearth; elsewhere they gather `heartClouds.height` blocks over the Heart at `heartClouds.density`. The Hearts' cells have their own share of the build (`heartClouds.cellCap`, 512, nearest kept) beside the deck's (`heartClouds.deckCellCap`, 4096), and cells are built nearest first, so many Hearts never crowd out the near deck. The client forgets the Hearts on log out. Clouds Off hides them.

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
| Heal-spill XP | Each crystal heal spills XP around the pillar | Built (2026-12-18): each time a crystal mends the dragon, `dragon.healSpillXp` (3) XP spills as up to three orbs on the ground `dragon.healSpillRadius` (8, three quarters to all of it) from the crystal round its pillar's foot (the crystal itself where that side is void), at most every `dragon.healSpillInterval` (40) ticks per dragon (`ClusterDragon.spillHealXp`, from vanilla's heal via `DragonCrystalRingsMixin`). Game test `aHealingCrystalSpillsXpRoundItsPillar` |
| Farms | Breath Grazers, Wyrm scales, Domain Coral, intact Domain End Cities | Accepted |

Crystal tempering (an item in a pillar-top cradle, raised one enchantment level by the healing beam) was cut on 2026-12-15: interesting on paper, bad to play. Void Enchantments and Overcharge already cover power past max. See [The maybes, reworked](19-maybes-reworked.md).

### What the kill gives

| Object | What it does | Status |
| --- | --- | --- |
| Dragon Heart | One per kill. Required to resummon and not consumed by it. A spare heart placed anywhere projects a \~48-block mini-domain: breath, Grazer survival, coral, stabilised chorus, and it restores Destabilised creatures that reach it | Accepted |
| Dragon Head | Guaranteed drop; the Enderman pacification item becomes a boss reward rather than a lucky ship find | Accepted |
| Dragon Wings | Two wing membranes. Combined with an elytra: the Dragonwing Elytra, which Chain Posts ignore. Base durability 864 (twice an elytra), burned 4× faster inside an active domain, repaired only by wing membrane (50%) or Dragon Scales (25% each). A vanilla Elytra also mends in an anvil with Wing Membrane or Wyrm Scale, besides Phantom Membrane (item tag `endoverhaul:elytra_repair`, mixin `ElytraRepairMixin` on `ElytraItem#isValidRepairItem`, 2026-12-18) | Built (37q) |
| The Eyrie Vault | In the vault pod at the top of the Eyrie Spire (moved from under the perch on 2026-12-16), keyed to a Dragon Scale. Vanilla vault rules: opens once per player, ejects items, no screen. Opens only after that cluster's dragon dies; resummon does not reset it. Loot: always one loose Rift Gate pair and one Drifting Ender Eye, plus two rolls from Void Enchantments, the End trim template and Dragon Scales, and a 12% chance of the music disc "Lattice" | Accepted |
| Dragon Scales | 4–8 per kill | Accepted |
| The breath storm | The Roost's storm and atmosphere collapse inward. For minutes the Eyrie is thick with bottleable clouds; older domains collapse harder | Accepted |
| XP | Vanilla's pattern: a large sum for a cluster's first kill (`kill.firstKillXp` 12000), a small one on repeats (`kill.repeatKillXp` 500). A wild dragon pays less than a repeat kill (`wildDragons.xp` 400, was 1500, which paid more for the lesser fight). Either grows with the fighters (see Fighting fair) | Built (2026-12-19) |
| Every link lit | All Eyrie portals unlock in sequence as the chains snap | Accepted |

### Fighting fair (2026-12-19, audit 2b ticket A)

Rowen does not love boss fights, so this adds no phase and no bar: it closes the sleeping-kill exploit and makes co-op count. Config `dragonCombat` (`config.DragonCombatConfig`); pure sums in `dragon.DragonCombatRules` (unit test `DragonCombatRulesTest`), blame in `dragon.DragonCombat`.

- **No sleeping kills.** Vanilla's dragon only notices a player's own blow, yet lets every explosion through, so a bed, a respawn anchor or dispenser TNT could kill a calm dragon curled on its perch without it ever waking or fighting back, and with no slayer recorded. Now any attack provokes a dragon, Eyrie or wild (`dragonCombat.anyDamageProvokes`): blasts (beds and anchors included), fire and lava, anything shot or thrown (a dispenser's arrow, TNT, a potion), a tamed pet's bite. Not the void or /kill, not its own breath or fireball, not a wild mob. One no player made is blamed on the nearest player (not a spectator, not in creative, never a machine's fake player) within `dragonCombat.blameRange` (32) of where it came from (the bed, the TNT, the arrow; else the dragon's body), as vanilla blames a broken crystal: they join the fight (its boss bar and music), its anger, and hold the kill credit, so the slayer, Free the End and the domain's SLAIN record follow. A machine's fake player (a deployer and the like) counts as no player: its blow is blamed the same way and, with no one near, does nothing, so it cannot farm a dragon unattended (game test `aFakePlayersBlowIsBlamedOnTheRealPlayerNearby`). A Hush's deep sleep still shrugs off its first hits, as it does a player's.
- **Unowned blasts hit softer.** An explosion no player set off does `dragonCombat.unownedExplosionShare` (0.5) of its damage; with no one in range to blame it does none (`dragonCombat.hurtWithNoOneNear` false), it only wakes the dragon. Beds still work as a strategy: awake, and at half strength. The 10-damage blow a broken healing crystal deals stays vanilla's.
- **Young dragons.** A young dragon hurt by such an attack calls its parent on the player blamed, as a player's own blow does.
- **Co-op health.** A dragon's max health is its own times `1 + dragonCombat.healthPerFighter (0.35) x (fighters - 1)`, fighters counted up to `dragonCombat.maxFighters` (4). It grows as each new player joins the fight (an attribute modifier, saved), keeping the share of health it had, so crystals, heal-spill and the bar still read the same; it never shrinks mid fight, and once no fighter is left and it has calmed down it goes back to its own health (same share). A wild dragon, which has no bar, forgets fighters past `dragon.barRange` itself.
- **Co-op rewards.** The kill (Eyrie or wild) pays for the fighters its health was scaled for (or more, if more were fighting at the end): each past the first adds `dragonCombat.xpPerFighter` (0.5) of the XP and `dragonCombat.scalesPerFighter` (1) Dragon Scale.
- Game tests `DragonCombatGameTests`: a bed blast wakes a sleeping dragon, hurts it at the share, makes the bomber a fighter and its slayer; dispenser TNT and arrows provoke and are blamed (the arrow does no damage), its own breath does not; health scales with fighters, survives a save and goes back once the fight is over; an Eyrie dragon's kill pays more than a wild one's, and either pays more in co-op.

### The kill's visible cost: Destabilised

When the domain clears, the registry applies one status effect, Destabilised, to every Sphere 3 creature outside an active domain or a Heart's zone. The look is a strider out of lava: shivering, slowed, texture gone cold and grey, breath particles turned to ash. The timing is a piglin in the Overworld: a timer that ends in something permanent.

| Creature | Grace (in-game time) | Then |
| --- | --- | --- |
| Breath Grazers | 5 minutes | Die |
| Wyrms | 1 day | Fall, scattering their last scales |
| Shulkers | 7 days | Shed their shell and become Shellless; this is how a Domain City becomes a Decaying City |
| Domain Coral | 2 days, front moving outward from the Eyrie | Bleaches |
| Chain Posts | Immediate | Go inert and crumble |
| The dome and the storm | Immediate | Gone |

Like a strider walking back into lava, anything still alive recovers if the domain returns or the creature reaches a placed Heart's zone, so a leashed herd can be walked to a hearth and saved and a quick resummon undoes almost everything. What has already converted stays converted. Domain End Cities decay into Decaying End Cities over the following 10 in-game days; ships rot and the elytra window closes. Every timer is computed from the registry's clear tick, never ticked per block, so an unloaded city or reef is in the right state the moment it loads. Resummon halts further decay but does not rebuild.

### Resummoning

Place the Dragon Heart on the perch pedestal and End Crystals on the obsidian pillars. The heart stays on the pedestal. The dragon is reborn, the domain re-enables, the storm returns, un-travelled links re-chain (links travelled in both directions never shut off), Destabilised creatures recover, and any First who colonised the former domain convert to Aberrant Endermen. A cluster whose heart lies on the pedestal is a cluster anyone can revive; a cluster whose heart someone pocketed is one person's decision. Hearts are farmable through the kill-and-resummon loop at the price of four crystals, the fight, and another round of decay per heart.

The dragon egg is a trophy and a tool rather than a key: crafted with an Eye of Ender it becomes the Draconic Compass pointing at the nearest living dragon, and held in the offhand it pulses faster as you approach one. Set on a placed Dragon Heart in a slain domain it re-seeds the domain's life over `life.seedDays` days, the no-fight alternative to a resummon (see [Dragon domains](04-dragon-domains.md)). A dragon pet is out of scope.

Vanilla instruments in the End (2026-12-18): a plain Compass (not lodestone-bound) points to the nearest Eyrie whose dragon lives (its perch; `DragonSense.nearestLivingEyrie`), which the server sends each player in the End every `egg.eyrieSyncTicks` (40) when it changes (`dragon.EyrieSense`); with none in `senseCells` it spins as before, and a lodestone compass is untouched. A Clock in the End shows the Overworld's time of day (the End's day time follows the Overworld's; `item.EndInstruments`, `client.EndInstrumentsClient`). Both have a tooltip line and switch off with `egg.compassFindsEyrie` / `egg.clockInEnd`.

### Built (2026-12-16, overnight build)

- No exit portal (T2): the nest is not a portal. Nothing lights on the kill and the resummon has nothing to close; one block of bedrock, flush in the floor of the nest's hollow, is the perch and the Heart's pedestal (round 3, 2026-12-17: the post is gone). The crystal pillars scatter loosely between `pillarRingRadius` and `pillarRingMax` (38 to 190 blocks) from the perch, each walked inward off void and other structures, and the dragon heals from any of them.
- The nest (T13): trees cleared round the perch, a rugged massif rather than a dome or a cone (weak spots 2026-12-18; ticket "nest", `dragon.NestMassif`, config `eyrie.massif*`): its footprint stretched along a long axis and lobed by a slow angular noise, one side breaking off as a cliff (End Stone with its Void Slate strata showing) while a long gentle skirt runs out to one side across from it, a sub-peak standing off the hollow higher than its rim with two lower shoulders out to the sides, the whole mass leaning toward the sub-peak, buttress spurs running down the flanks with gullies cut between them from the crown, and broken shelves of ledges (`terraceStep` apart, bare Void Slate risers) in a few sectors only, so its outline changes as you walk round it; and never a lopsided pyramid from any bearing (ticket "nest2", `NestMassif.Relief`, config `eyrie.massifWarp`, `massifCurve`, `massifUndulation`, `massifKnolls`, `massifLedgeWander`, `massifLedgeBreak`, `massifBench`, `massifHorn`, `massifKnobReach` and their scales): the whole massif pushed about by a slow noise so its ridges and spurs wander, each bearing's slope swelling into a rounded brow or sinking into a hollow part way down, mid-frequency swells and hollows over every flank, the sub-peak a crag with a second lower horn beside it, a bench part way down and a sloping shoulder below (never one straight edge from crown to foot), a lower rounded knoll across the hill from it, and the shelves' ledges wandering up and down along their length and broken off each in its own places, unevenly steep (never level stripes); unit tests bound the share of planar flank, straight slopes and straight outline over 200 nests; the north breach and scree spur stay clear of all of it; three to five tors of Obsidian, Void Slate or banded End Stone standing out of the flanks, an uneven lip of single-rock fangs round a clear scorched hollow, the burn fans running down from the rim, and plain End Stone in large patches between (no per-block mix of soils); a scree spur as the stair up to the perch, pillar shards, Scale Piles on Worn End Stone (broken, one gives a single Dragon Scale; Silk Touch takes the pile, 2026-12-18), crystal cradles (an amethyst cluster between End Rods, never a crystal that would heal the dragon). The pillars stand further out with a gap facing the Eyrie Spire. Dragon fireballs scorch End Stone. The Eyrie Spire's back, toward the perch, is worked as its front is (weak spots 2026-12-18): stepped buttresses under the gallery either side of the bridge, slits through the lower wall, the upper tower banded in Void Slate across its back with a corbelled cornice and a row of slits over the mural, a broken balcony hanging on corbels (its fallen end lying on the gallery below), and a corbelled bartizan with a slate cone and an End Rod breaking the upper tower's outline.
- The breath zone (T13, Rowen 2026-12-17): round every perch and every wild dragon's nest (V1-A), in every biome, the dragon's breath hangs too thick for anything to live. Within a radius that wanders round the perch with low noise (48 to 96 blocks, about 64 most often, differing per Eyrie by luck) and fades out across a loose ragged fringe, no trees, chorus, flora, coral, moss, sprouts, Driftvine or void-tendrils grow and no creature spawns naturally (the dragon and its fight's mobs still come). The ground is burnt, and reads as burnt from the air (weak spots 2026-12-18, `dragon.BurnPattern`): a dark core of Scorched End Stone round the perch, burn fans thrown out from it (`burnFans`, up to `burnReach` of the radius) and streaked into rays pointing away from the perch, fading through Crusted End Stone, and a bleached rim of Worn End Stone (`burnRim`) in from the zone's ragged edge, all in large contiguous patches with no lone stray blocks (a column whose four neighbours all differ takes their mark). The Roost's own ground round the hill takes the same pattern, so the fans run on unbroken from the hill out into the zone, and a faint haze of breath motes drifts there, so the ground about a fight is bare. Config `eyrie.breathZone*`.
- The dragon at rest (T13, T13a): unprovoked it sits curled on its perch, stirs, stretches and roars at the sky now and then, gets up quietly to fly its circle or patrol and lands again. A player's hit, a crystal a player breaks, or a step onto the dais wakes it into the fight; it calms after a minute without provocation.
- Weather (T14): a Dragon Storm wakes it to circle, and its lightning strikes the pillars; in a Hush it sleeps deep and shrugs off the first few hits.
- The Eyrie Vault opens with a Dragon Scale once the dragon is dead, as before; opening it earns The Spire's Hoard.
- Age (docs/20, 2026-12-19): a dragon's look and strength follow its domain's age in `dragonAge.steps` steps of `dragonAge.stepDays`: young adults paler, a little smaller and quicker with shorter, lighter breath; old dragons darker and scarred, larger and slower with longer, heavier breath. A resummoned dragon (or a wild one returning) starts young. A wild dragon whose young are hurt comes after the attacker. See [Open questions settled, Dec 18](#open-questions-settled-dec-18).

## The portal network


Rift Gates are the player's portals: paired physical objects. A Rift Gate pair has two halves, the Anchor and the Tether. A portal is a single block with a block entity and a dyeable frame model; it is mined with a diamond pickaxe and carried as an item, so players relocate them, build personal networks, trade them, and connect a base directly to any place they have reached. Portals are blast-proof and piston-immovable; only mining moves them. JADE shows the pickaxe requirement, and satellite arrival rooms contain a broken frame as the narrative hint.

### The Homing Tether

A pair is one item until placed. Placing it puts the Anchor in the world and hands the player the Tether, a normal item with no restrictions: drop it, store it, trade it, die with it. Every pair carries a pair id and a generation number. Sneak + right-click an Anchor whose partner is not placed and it recalls, even if another player is holding the Tether (a public-server config can refuse that): a fresh Tether is minted at the Anchor, the generation increments, and every older Tether with that pair id becomes a Severed Tether, inert, with a tooltip naming the Anchor that reclaimed it. Recall is the only rule; its cost is the walk back to the Anchor, and it never has to fight a death or inventory mod. Whichever half is placed is the Anchor, so mining one side of a placed pair makes the other side the Anchor. Losing both loose halves loses the pair. Two orphaned halves placed adjacent and struck with the Tuning Fork become a new pair. Struck empty-handed on a half with no orphan beside it, the Fork reads it instead: the action bar says what it still lacks (its chains, its other half, the tuning it needs and the material for it, or a half in the End when the halves stand in two worlds), or that it is complete. Its tooltip lists the tuning materials from config. A pair with a loose Tether renders in the sky as a flickering star at the Anchor's position.

One saved-data registry keyed by pair id holds each half's state (placed at dimension and position, or loose with generation). Placement, mining, tuning, recall and death all write to it; the sky, the orphan tint and JADE read from it. The item carries only pair id and generation.

### Activation and travel

Throw an ender pearl through the frame to travel. One pearl per player per trip. Animals and other passive mobs pass (monsters stay out by default, config `rift.mobsPass`); anything leashed to the player passes at one pearl each. Pearls are renewable through Endermen, and Endermites drawn to portal use drop Eyes, so pearls, portals and Eyes form a closed economy.

### Tuning

By default a pair connects only within the End. To use one across dimensions, tune the pair with the Tuning Fork and a dimension material: Ancient Debris for the Nether, a Diamond for the Overworld, an Eye of Ender for the End (the default), an Echo Shard for a Dead Lattice pocket, and (once it exists on the target version) the Sift's tuning material for the Sift. Tuning applies to the pair and can be done on the Anchor block or the Tether item; retuning overwrites and the old material is not returned.

### Degradation and repair

Each mine-and-place after the first on each side adds visible damage, three crack stages like an anvil. After a configurable count (default six moves) the portal becomes a Broken Portal item, unusable until repaired, never destroyed. Repair is the XP Altar, a block that absorbs nearby sculk as fuel. It no longer generates naturally (2026-12-18, Rowen: not in the Overworld; the structure's biome tag `#endoverhaul:has_structure/xp_altar` is empty); since the 2026-12-17 audit it is crafted (Architectural Fragments round a Sculk Catalyst on Polished Void Slate, `recipe/xp_altar`) and drops itself when mined with a diamond pickaxe. A Severed Tether crafts with a Lead into a Tether Lead (`recipe/tether_lead_from_severed_tether`, 2026-12-18; it replaced the Ender Pearl recycle): the lead that blinks a leashed creature after you instead of snapping. Degradation and the altar ship together. The altar also mends any other worn, repairable item used on it (2026-12-17): one sculk block per `rift.altarDurabilityPerSculk` (32) durability, rounded up, as far as the sculk within `altarRadius` goes (a partial mend says so); an item that cannot wear passes through, a sound one costs nothing (game test `theXpAltarMendsAWornPickaxeWithSculk`). Recall is not a placement and adds no damage.

### Supply

Rift Gates come from satellite structures, the main stronghold's portal room and the Eyrie Vault, and they are craftable, but very expensively and never before a first End visit. The recipe ships enabled (config can turn it off): a Nether Star in the centre, two Lodestones as the paired anchors, two Shulker Shells as the End-only ingredient, and four Crying Obsidian. One craft makes one pair. The shells mean a Rift Gate is a way back, never a way in, and the star means each one costs a Wither. Scarcity is what makes placement and degradation matter.

### Permanence

A link travelled in both directions never shuts off again, whatever happens to the dragon. Links never travelled bidirectionally re-chain when a dragon is resummoned. A link is chained only on its Eyrie side (w3-portals): a chained link still carries anyone from the satellite out to the Eyrie, so only the way back waits for the kill or a Trial Key, and the Eyrie's own lit portal is always the way home (docs/03).

### The sky

Every Rift Gate is a light in the Overworld night sky from the start (2026-12-18, audit E): a live map of the whole network, the same for every player, from the viewer's position. Angular position is compass direction in the End; elevation is distance, with the zenith at the viewer's own Overworld position × 8 (nearby links high, distant ones toward the horizon). Portals in tuned dimensions project to End space (Overworld × 8, Nether × 64). Every Rift Gate is exactly one star (1.0.0): gates within about 256 End blocks of each other (config `sky.starMergeBlocks`, worked out in End space) are one star that grows larger and brighter with the number of gates it holds (`sky.starGrowth`, capped at `sky.starGrowthMaxGates`), and stars within `sky.constellationBlocks` (6,000) are joined by faint lines along their shortest tree, so the constellations are the network itself (in practice a cluster's satellites round its Eyrie). Stars have no seeded figures or textures: one plain glow each, differing only in size, brightness and colour. The merge is in world space and cached once per graph on the client, so it never depends on where the viewer stands. Satellite links are small white, Eyrie links medium purple, Sift-tuned links pink. State is colour: green tint moved to the Overworld, dim grey inside an active domain, red tint orphaned, flickering for a loose Tether, and a dim, greyed point for a link not lit yet (dormant). A spyglass zooms to a light; the amethyst-enhanced spyglass filters by type and extends range (built, 37s). The Amethyst Spyglass only adds stars further out; it never moves, merges or splits one.

Every constellation shows, explored or not (Rowen, 2026-12-17): besides the registry's pairs (chained lattice links now show too, dim, instead of nothing), the server works out from the seeded lattice alone (no chunk touched) every satellite-to-Eyrie link and every extra gate of the clusters within `sky.amethystSpyglassRange` of any player and the spawn cluster (`SkySync.clustersInView`, `SkyGraph.dormant`). Under `sky.maxNodes` (4096) the registry's gates come first, then the untouched lattice links and planned extra gates as one list, nearest an online player first in End space (`SkyGraph.fill`, 2026-12-18 review), so the cap only drops the furthest; those within `sky.spyglassRange` of a player always show, so a world whose config still holds the old 2000 cap keeps the sky a player can read. The graph is still one for everyone, rebuilt once a second and sent only when it changed, which now includes a player reaching new clusters (every few thousand Overworld blocks). Once a link is lit it keeps its id, so its name. Gates the Rift network does not hold (a later system's shrines and extra Rift Gates) become stars through `SkySync.addSource`.

Range and brightness (2026-12-18): by eye the lights are faint (`sky.nakedEyeBrightness`, 0.22 of their brightness through a raised glass) and reach `sky.eyeRange` (32,000 End blocks, about one cluster out, so at least 14 degrees up); a held or raised spyglass reaches `sky.spyglassRange` (40,000, 11 degrees) and the Amethyst Spyglass `sky.amethystSpyglassRange` (56,000, 8 degrees). Lights fade out over the last `sky.rangeFade` (0.3) of the range, so the sky thins toward the horizon instead of ending on a ring. These replace `sky.horizon` and the old `sky.amethystRange` multiplier: with every gate shown, the old 64,000 (and 128,000 through the Amethyst Spyglass) piled hundreds of lights below 10 degrees. `SkyRangeTest` counts them over a seeded lattice from 49 viewpoints and holds the band below 15 degrees to a bound at the defaults.

Names (2026-12-18): a plain spyglass shows the lights clearly but names none. Only a spyglass carrying First-sight (the plain one or the Amethyst Spyglass; 2026-12-19 it took over from Starsight, which is gone, and only the First give it; nothing names a light by eye) names the lights in its view, and holding it on one for `sky.spyglassTicks`/`sky.amethystSpyglassTicks` (at most `firstSight.scanTicks`) shows its name and distance and scans it: the server takes a scan only from a raised First-sight glass, so naming a light with a Name Tag needs First-sight too.

Aiming (2026-12-18): a First-sight scan (Starsight's before 2026-12-19) also locks the star as the player's travel target (`sky.StarLock`, saved on the player, `sky.lockMinutes`; the server answers "Aimed at <name>, N blocks away" on the action bar). A Potion of Dimensional Phase drunk in the Overworld then lands at it in the End, and a Sealed First Liquid drunk in the End crosses the Lattice to it (docs/09, docs/07). Both land at the same place, kept 16 blocks inside the End's world border (`StarLock#endBlock`). The server checks a scan before it names or locks anything and drops it quietly otherwise: the player is in the Overworld under open sky, at night as the client decides it (vanilla's star brightness less rain over 0.01; the client draws nothing by day), without Blindness or Darkness, and the star is within reach of the glass `Spyglasses.zoomed` picks (`sky.amethystSpyglassRange` for an Amethyst Spyglass, also one held in either hand as the client's lens has it, else `sky.spyglassRange`), measured as the client does (`SkyMath.inRange`; game test `aScanOfAStarOutOfTheGlassesReachIsRefused`).

Spyglass Improvements (2026-12-18): its key (Z) zooms from a spyglass worn in a Curios slot (its belt slot; the Amethyst Spyglass goes there or in the charm slot) without raising it. That zoom only makes `isScoping()` true on the client and leaves the use item empty, so `sky.Spyglasses.zoomed` works out the glass looked through: the raised one if any, else the worn ones (a First-sight glass first, then an Amethyst Spyglass, `sky.GlassPick`), else in creative one carried, else a bare zoom (glass range, no names). Brightness, range (a worn glass counts as held while Spyglass Improvements is loaded), First-sight's names, scans, grade and gate lines all ask it. A dedicated server cannot see that zoom: the scan packet carries a `hotkey` flag and the server then accepts only a glass the player really wears (or carries, in creative). A mixin also lets the mod's Curios check accept a worn Amethyst Spyglass (it looks only for vanilla's). `-PwithSpyglass -PwithCurios` puts both in the dev runs.

The server sends each player the raw graph and the client renders it in a custom Overworld sky layer drawn after the stars, respecting rain, moon and daylight; the graph updates about once a minute and on unlock, move or destroy events. The End sky does not show the network; inside, you navigate by the Chart.

### Extra Rift Gates (1.0.0, V1-F)

Every satellite sends out one to four extra Rift Gates besides its own chained one (`riftExtras.chances`, default 1.0, 0.55, 0.3, 0.15: each needs the one before it, so each further gate is rarer). They are lit from the start and never chained: they are mobility and stops on the network, not a dragon's reward. Each is a pair whose near half floats over a small waystone (a 3x3 of void slate, slate posts with end rods, a shelf crystal budding under the gate and two slabs pointing the way) on a ring `riftExtras.waystoneRing` (15) End blocks round the satellite's centre, just outside its arrival room on the side it leads to; and whose far half stands further out from the Eyrie (more than one node from the dragon), `riftExtras.distance` (320) End blocks out for the first and `riftExtras.step` (256) further for each after it, within `riftExtras.spread` of straight out, on island ground clear of satellites and Eyries (`riftExtras.clearance`, `riftExtras.tries`). You hop straight there with a pearl, as with any gate. The far ends alternate:

- a shrine: the satellite shrine's canopy, arcade or ring form raised on a stepped 9x9 plinth of End Stone Bricks, purpur obelisks with end rods at its corners (one or two fallen), chorus at its foot; over a gap in the island it hangs on a tapering knot of End Stone. A builders' urn stands on the plinth (decorated pot, loot table `endoverhaul:pots/rift_shrine`: 1-2 Architectural Fragments, a Shelf Crystal, 2-4 Ender Pearls or 1-3 Bottles o' Enchanting), and at `riftExtras.shrineAltarChance` (0.3) a spent Void Altar beside it, so the far end is worth stepping off the gate for and an Overcharge stop;
- a crypt cut into the island: the gate floating in a 9x9 chamber with an obsidian and void slate ring under a void slate keystone, a stair up to the island's top under a purpur arch, a west gallery with shulkers (`riftExtras.cryptShulkers`), an east reliquary of urns (decorated pots, loot table `endoverhaul:pots/rift_crypt`) and a south ossuary with endermites (`riftExtras.cryptEndermites`) and a fallen ceiling. Where the island is too thin it is a shrine instead.

Now and then (`riftExtras.targetChance`, 0.35, the farthest gate, a lone one included, so about a third of satellites) the far end is no structure of its own: the first time the gate is used its far half is set beside where the Keeper's dungeon receives travellers, at the nearest `#endoverhaul:rift_gate_targets` structure within `riftExtras.targetSearch` (8192) of its planned point, on one of `riftExtras.arrivalSpots` (6) spots west and east of it. The target is worked out once from the seed and the structure's placement (a Keeper's dungeon's candidate chunks thinned by `KeeperDungeonStructure.mayStart`, no chunk touched; only the nearest `riftExtras.targetChecks` (8) left have their starts generated) and saved with the Rift registry; a miss is saved too and looked up again after `riftExtras.targetRetryTicks`. Mobs never cross to a target gate's far half before a player has set it. Its waystone is **the Keeper's waystone**, built apart so it reads from afar (gates-say-what-they-are, 2026-12-19): End Stone Bricks round a chiselled heart with obsidian corners, purpur posts with soul lanterns (blue, where every other waystone burns white end rods), and in place of the slab arrow a soul-lit post with a broken chain lying at its foot. Its Jade line says "Reaches toward a Threshold Keeper's hall (it holds a Trial Key)" and a right-click says the link is open to a Keeper's hall; every other extra gate's half says where it leads too (a shrine or crypt further out, or back to the satellite's waystone; `RiftGates.leads`, Jade `rift_gate_leads`). A satellite whose own point has no island ground (`riftExtras.landSolid`, which far ends' sites need too) sends out no extra gates, since its arrival room may not generate. Far ends keep `riftExtras.wellClearance` (64) from First wells; a shrine with no ground hangs at `riftExtras.hangY` (62); a crypt needs `riftExtras.cryptCover` (3) rock over its ceiling.

**Gates that say what they are** (2026-12-19). Crying obsidian no longer stands at any chained half: the satellite shrine's canopy, the Eyrie shrines' keystones and hearts, the crypt's ring and keystone and the Keeper vault's keystone are void slate (the arrival court's fallen frame is obsidian and void slate). A chained gate under a crying obsidian keystone read as "crying obsidian opens it" (Rowen asked why gates you open with crying obsidian exist). A chained half's Jade line and right-click now say what frees it. Since w3-portals (2026-12-20) only the Eyrie half of a lattice link is chained: its Jade line reads "Chained on the dragon's side: it lets you in, not out. A Trial Key frees it; the dragon's death frees all", and the satellite's half (lit, open out to the Eyrie, only bound in place) reads "Open out to the Eyrie; the way back is chained there until the dragon dies or a Trial Key frees it" (its right-click says the same). The block state has `chained` (shows chains, will not send) and `bound` (its pair is chained, so it cannot be mined); `RiftNetwork.Pair.lockedFrom(side)` is the rule and `RiftGates.syncChains` keeps each half's state with it. Crying obsidian keeps its real jobs: the Wayfinder stone under an End Rod, and the Rift Gate's recipe.

Everything is planned from the seed and the lattice (`rift.RiftExtras`, pure; `rift.RiftExtraGates` caches the plans), so world gen on any thread, the registry (which learns a pair the first time either half is touched) and the sky agree on every gate. Each half is a star (`SkySync.addSource`), planned halves included; the tuning fork reads them like the lattice's, and they cannot be tuned to the Dead Lattice.

### First-sight (built 2026-12-19)

The spyglass enchant only the First give ([Open questions settled, Dec 18](#open-questions-settled-dec-18)). It took over everything Starsight did (naming the Overworld sky's lights, reading their distance, naming one with a Name Tag, locking a star for Phase or Sealed First Liquid travel, all as above) and adds what you see while you look through it:

- **The violet grade** (`client/FirstSightClient`, shader `first_sight_grade`): a screen pass after the level copies the frame's colour and depth, then the sky goes deep violet (bright points such as the sun, moon and stars stay bright), End Stone and other pale yellows go dark olive, chorus, purpur and crystal purples go cold teal, and other colours have their shadows pulled toward violet. The depth is left alone, so the gate lines drawn after it are still hidden by terrain and keep their own colours. It eases in and out over a quarter second. `firstSight.gradeStrength` (1.0; 0 turns it off). With an Iris shader pack drawing the world the pass still runs: NeoForge's `AFTER_LEVEL` stage comes after the pack's final pass, onto its finished frame and the world's depth (checked under Complementary, BSL and MakeUp, 2026-12-19). Only with `shaderPackPostEffects` off is the fog tinted violet instead (`firstSight.fallbackFogTint` 0.6) and a violet wash laid over the frame under the HUD (`firstSight.fallbackWash` 0.35: the End's sky ignores fog, so the tint alone barely showed there); the gate lines draw either way (Iris notes in the compatibility table).
- **Gate lines** (`firstsight/FirstSight`, pure `firstsight/GateLine`): every `firstSight.syncTicks` (20) the server sends each player who carries a First-sight glass (a hand, the inventory or a Curios slot, since a dedicated server cannot see Spyglass Improvements' zoom) the gates within `firstSight.gateRange` (160) in loaded chunks, nearest first, at most `firstSight.maxLines` (48). Rift Gates (placed pairs; lattice and extra pairs where generation put the other half, never moved) draw a line toward their pair, `firstSight.lineLength` (64) at most, right to it when nearer (a pair within reach draws one line, not two); a gate whose pair stands in another dimension (a tuned pair, or one tuned to the Dead Lattice) draws one straight up, `firstSight.upLength` (192). End frames and Threshold frames, lit or not (the stronghold portals and the satellites' Overworld entrances, and their End-side pairs), always draw straight up: their pair is across the Overworld/End line. A gate with a loose Tether draws none. The client draws them only while the glass is up: a camera-facing violet (Rift Gate) or pale teal (frame) thread with a wide faint glow, pulses running out toward the pair at `firstSight.pulseSpeed` (12) blocks a second, an up line fading out at its top. Widths (`lineWidth` 0.2, `widthPerBlock` 0.006, `lineAlpha` 0.85) are for an unzoomed view; through the glass they narrow with the zoom, so a line stays a thin thread on screen. No chunk is loaded and nothing is written.
- **Spyglass Improvements:** its Curios slot and Z zoom work as for the sky: the worn First-sight glass is picked first (`sky.GlassPick`), and the grade and lines show through it.

Game tests `aFirstEnchantsASpyglassForATrinket`, `gatesDrawLinesTowardTheirPairs`; the Starsight game tests (aiming, scanning, the hotkey glass) now run on First-sight. JUnit `GateLineTest`. Tour prefix `sight`.

### Built (2026-12-16, overnight build)

- End frames travel to their pair (T2): a satellite's arrival frame and its Threshold Stronghold's frame, the Eyrie portal and its cluster's main stronghold portal room. Going through lights the pair, and you arrive standing on one of its frame blocks, facing away from the opening.
- The Eyrie portal is a 3x3 vanilla End frame, always lit, in the forecourt of the Eyrie Spire (T13), between its pylons.
- The Rift Gate is a single block with End-portal stars in the centre of each face (T8); world gen floats it like a crystal inside a small decorative shrine.
- The Tether Lead (T17) keeps a leashed creature with you through a blink and past ten blocks. Lead + Wyrm Scale, Ender Pearl or Severed Tether.

## The First and the Lattice


The First are the End's original inhabitants: a diminishing race of tall, elongated beings whose limbs arrive before their bodies, who flicker out of phase between movements, and who are old enough that the player does not register as a threat. They predate the dragons and the corruption. Their biology is dimensional, they are the only thing in the End that grows sculk, and their residue underlies what vanilla leaves unexplained: sculk, Echo Shards, the Ancient Cities. Their full behaviour is in the Bestiary; their role in travel is here.

### Wells (1.0.0: no villages)

The First live in the Wastes, never inside or adjacent to an active domain, in groups of 2–5 around a well of First Liquid. Since 1.0.0 there are no villages, houses or standard plans: a First well site is the well itself in a worn, broken rim, a little cracked paving, a few weathered fragments of something older (a broken wall, a fallen purpur pillar, a leaning obsidian slab, a patch of old paving) and one to three starter cairns, the first of them the well's totem. So even a lone well reads as lived in (2026-12-18), it also has a small worked chorus patch (three rows of cut stubs in furrowed End Stone, each row keeping at least its middle stub, `firstWells.cropPatch`; its spot is picked before the ruin fragments', which give way to it, so on open ground every well has one), up to three small markers (a brick pile under a purpur slab, a bone-capped stone, an End Rod waymark; `firstWells.groundMarkers`) and worn footpaths of trodden stone and old paving out from the rim to everything (`firstWells.wornPaths`). "They live there but it cannot sustain them." A well stands at the ground's own height where there is ground (a small islet filling under it where the ground is broken); only over the void does it stand on an islet raised at `firstWells.isletY`.

The well is their portal: the First rise out of it when they come and sink back into it when they leave (drained away, or gone after a shriek). The well holds First Liquid, a dark viscous substance that is their biological anchor and the only ingredient for the Potion of Spatial Anchoring; it cannot be manufactured. At the well's center sits the Well Heart, an unmineable, explosion-proof block that refills the well over one in-game day and answers an attack with a shriek: a warden-like pulse that applies Darkness and phases the attacker about 32 blocks away, and the well's First vanish into it until the next day. It never deals damage; the First are neutral to players and their only hostility stays reserved for their converted kin and their prey. A glass bottle on the well drains it completely in one bottle; a glass bottle on the thin cloud that spreads around the well collects slowly and leaves it undisturbed. Repeated draining makes the First drift toward the player more insistently, and then makes the well's First fewer. The dimension does not punish; it just becomes less.

Where the wells stand is pure seeded maths (`lattice.FirstWellSites`, `EndLattice.wells(seed)`): at most one per 256-block region (`firstWells.region`), at a chunk's middle, in the Wastes at least `first.villageClearance` from every domain (wild dragons' included). World gen, the Wayfinder and biome rules (the First Margin) all ask the same API (`near`, `nearest`, `siteInChunk`, `distanceToNearest`); `first.Wells.stands` also drops a site an End City kept off (the structure set's exclusion zone). Structure ids stay `endoverhaul:first_village`.

**Their days by the well** (`first.WellLife`, `first.Cairns`; all numbers in `firstWells`). The First mostly stay about their well and walk back to it when idle and wandered off. They gather a block nearby and set it on a cairn or a totem, a block at a time: stacks of End Stone, obsidian, purpur, bone and a withered chorus flower, cairns to 4 high, totems to 6, at most 7 stacks a well and 4 blocks a day for the whole well, so they grow over in-game days. Stacks are kept in the level's saved data. A new cairn or crop goes only on one of the well's plots (`firstWells.plots`): seeded columns of the well structure's own natural End ground, taken once when the well is first seen, with air over them and no block entity near, and used only while that ground still stands there; End Stone a player sets down is never a plot. Stacks are raised only within `cairnRadius` of the well, only into air and only on what the First set themselves; a player's build is never touched, the mobGriefing rule and any claim (a cancelled place or destroy event) are obeyed, and `firstWells.cairns` turns building off. A stack whose next spot is blocked (or refused) `firstWells.stackTries` times is left as it stands, so it never stalls the well; world-gen sculk never caps a starter. They plant a few chorus flowers on End Stone near the well, replant one that is gone and harvest one grown past `cropHeight` (its fruit left on the ground; only the plant's own stem comes down, never a block over it, and only where mobGriefing and a claim's destroy event allow; `firstWells.crops` turns it off). Every half day the Elder (or, with none, the Wellkeeper) holds a rite at a grown totem (the well's rite is taken the moment its leader sets out, so two leaders never hold it twice): the others gather round, it glows, and something comes, from `firstWells.riteOutputs` (a Void Mote, bleached coral, a fan, sometimes a First Trinket). They hunt the small prey and also wild Breath Grazers and Void Drifters within reach (never a baby, nor one a player has named, leashed, ridden, Chorus-saddled, bucketed, fed, bred, harvested or owns), and now and then eat a Void Mote that drifts close. Roles show in what each does: the Gatherer builds most and carries the block in its hand, the Mender tends the crops, the Mourner raises a grave cairn, the Elder leads the rites, the Wayfinder walks to the edge of the well's ground and stands looking out toward the next well. Every goal waits out a cooldown between tries; nothing scans the world each tick.

Wells degrade toward domains: intact in deep First territory, unstable near domain borders, fully decayed to void tears inside domains. The End's history is readable in where the void gathers.

### Offerings

The exchange with the First is the well. Throw an item into it and the First respond: sometimes First Liquid appears, sometimes architectural fragments, sometimes a locating item, sometimes nothing. Energy-dense offerings (nether stars, XP bottles, wither skulls, netherite, Heart of the Sea, resin) get the strongest responses; Ancient Debris reliably yields First Liquid or a locating item (a Drifting Ender Eye). Goat horns change their receptivity by variant and sound different in End air; note blocks and jukeboxes make them stand still and face the source, some frequencies improving generosity and others causing retreat (built 2026-12-19, see The First's table below). There is no exchange rate to learn and no menu. Patterns exist in the code; players who spend time at a well notice them without ever reducing them to a formula. Nothing is ever drawn from a player's inventory. Items with no energy in them float back up untouched.

| Offering | Usual response (most of the time) | Sometimes |
| --- | --- | --- |
| Ancient Debris | First Liquid | A Drifting Ender Eye |
| Nether Star | Three First Liquid | An uncharged End Respawn Anchor |
| Netherite Ingot or scrap | An architectural fragment | A Drifting Ender Eye |
| Wither Skull | An architectural fragment | First Liquid |
| Heart of the Sea | A sealed First Liquid | A Drifting Ender Eye |
| Bottle o' Enchanting | Nothing (the First accept it) | First Liquid, about one in four; after one, that well takes no more bottles for a day (config) |
| Resin | Nothing | An architectural fragment |
| Echo Shard | The First go still and mourn | Nothing; the shard is returned |
| Dragon Scale | An architectural fragment | A First Trinket (`firstTable.scaleRareChance`, 0.1); a well takes `scalesPerDay` (4) a day, the rest float back |
| Hoard Crystal | Three First Liquid, and the village's catalyst blooms (`hoardCatalystCharge`, 40) | A sealed First Liquid (`hoardRareChance`, 0.25) |
| Shelf Crystal Cluster | A Bottled Void Mote | A Drifting Ender Eye (`clusterRareChance`, 0.15) |
| End Crystal | First Liquid | A sealed First Liquid (`endCrystalRareChance`, 0.2) |
| Eye of Ender | Nothing (the First accept it) | A Drifting Ender Eye (`enderEyeRareChance`, 0.15) |
| An Architectural Fragment (the First's own stone, given back; 2026-12-19) | Nothing, but the well is warmer: `fragmentGenerosity` (0.1) for `fragmentTicks` (2400), refreshed, never stacked; a well takes `fragmentsPerDay` (16) a day, the rest float back | A First Trinket (`fragmentTrinketChance`, 0.03) |
| A small End gift (`#endoverhaul:first_small_offerings`: Wyrm Scale, Husk Segment, Breath Gel, Moth Dust, Brewer Residue, a Cracked or whole Shulker Shell, Grazer Flank, Drifter Fillet, Phantom Membrane, Popped Chorus Fruit) | Nothing, but the well is warmer: `smallGiftGenerosity` (0.15) for `smallGiftTicks` (2400), refreshed, never stacked | A Bottled Void Mote (`smallGiftMoteChance`, 0.05) |

Goat horn variant, the time of day and how often the well was drained shift every row toward or away from the generous column, and there is always a small chance of nothing. **The First's table** (gameplay audit 2026-12-19, ticket A; `first.WellListening`, pure rules `first.WellMusic`, config `firstTable`, game tests `FirstTableGameTests`): the End's own riches have rows of their own (above), so a Dragonwing owner's spare scales, a Silk-Touched Hoard Crystal (a whole one: one drawn on as an XP battery floats back, `FirstWell`) and a grown Shelf cluster all buy something. Sound near a well (within `musicRange`, 24, of its heart) sways the First, and they stand and face it for `listenTicks` (60): a goat horn by its variant (`hornGenerosity`, `id=value`: Ponder 0.2, Sing 0.3, Seek 0.1, Feel 0.25, Yearn 0.35, Dream 0.4, Admire -0.15, Call -0.3; the last horn counts, for `hornTicks`, 2400; a harsh one makes them flicker back); note blocks note by note by how each sits against the First's F# (the note block's lowest note): unison and fifth `noteStep` (0.04) each, fourths, thirds and sixths half that, a semitone or the tritone against them, building to `noteMax` (0.3) either way and forgotten `noteTicks` (1200) after the last note; a jukebox while it plays `jukeboxGenerosity` (0.2), the disc Lattice `jukeboxLatticeGenerosity` (0.4). An Aberrant a player kills within `aberrantCreditRadius` (32) of any of the First earns each of their wells `aberrantGenerosity` (0.4) for `aberrantCreditTicks` (a day); they bow toward it (the Mourner longest) and it leaves an Echo Shard at `aberrantShardChance` (0.5). All of these add to `FirstWell.generosityFor` and the total is clamped, so stacking them moves the rarer chance by `first.swing` at most. The First also mend a worn Rift Gate placed near their well (bestiary sphere 1, "passive repair"): every `gateMendTicks` (6000; half with a Mender in the village) one move of wear comes off each placed half within `gateMendRadius` (12) of the heart, its cracks shown again, while the well is heard and its First are about (`WellHeartBlockEntity.mendGates`). A Peeled's XP is `peeledDrops.xp` (10). A First Trinket (the keepsake a rite at a totem sometimes brings) carried anywhere in the thrower's inventory adds `first.trinketGenerosity` (0.5) to that player's offerings (audit 2026-12-17; `FirstWell.generosityFor`). Handed to any of the First (use it on one), a trinket is taken and that First gives back one good item rolled from `first.trinketGifts` (`id*count=weight`; default Diamond 3, 4 Emeralds 5, 4 Ender Pearls 5, Golden Apple 4, 4 Bottles o' Enchanting 5, 4 End Rods 4, Sealed First Liquid 3, Architectural Fragment 4), with its offering gesture, a chime and sculk souls; that First then takes no other trinket for `first.trinketGiftCooldownTicks` (6000) (2026-12-18; `first.TrinketOffer`, `first.TrinketGifts`, game test `aFirstTradesATrinketForAGiftThenRests`). Handed over with a spyglass (plain or Amethyst) in the player's other hand, the trinket buys First-sight instead: the First enchants that spyglass and gives no other gift, with the same gesture and rest (2026-12-19, `firstSight.fromTrinket`; game test `aFirstEnchantsASpyglassForATrinket`). It is the only way to get First-sight (docs/06). The First never flee from or turn on a player, trinket or not; they only phase away when struck. A Sealed First Liquid is drunk (2026-12-18): in the End it carries you through the Lattice to the star you locked through a First-sight spyglass, or with none locked to the nearest standing First well at least `first.sealedDrinkIgnoreWithin` (128) away (within `firstWells.wayfinderRange`); see The Lattice. Sneak-used it unseals into `first.sealedLiquidYield` (4) bottles of First Liquid, and used on an End Respawn Anchor it charges it fully.

The First will not enter an active domain. If a dragon is resummoned over a village that colonised a former domain, the colonists convert into Aberrant Endermen, and the First who find a converted kin mourn it in silence and then hunt it. It is their only hostility. The Aberrant hunts in turn (combat audit 2, ticket E; docs/12): any player it sees, with a blink-strike telegraphed on the ground behind you (step aside and it is dazed) and a wailing shriek of Darkness that an Echo Shard in hand, the First's mourning token, wards off.

### A First in the Overworld (2026-12-18)

Some of the First fled the dragons to the Deep Dark and built the Ancient Cities; they still come back to look. Rarely, a lone First comes to the Overworld as a pilgrim (`first.Pilgrims`; all numbers in `firstVisits`). At night only, on the surface, near an Ancient City (within `cityRange` of its middle), a lit Threshold Stronghold portal (within `portalRange`) or an Ender Relay (within `relayRange`), it appears 16–32 blocks from a player (`minDistance`, `maxDistance`). Each player gets one roll every `rollTicks` (6000) at `chance` (4%), and no visitor comes within `aloneRadius` (128) of another; `enabled` turns visits off. The roll stays off the hot path: the dice first, then night, then what is near, all read from what is already loaded (the structure references of loaded chunks for a city, the lattice's seeded maths and the portal's own columns for a stronghold, points of interest for a Relay); it never loads a chunk or searches for a structure.

It is the plain First (no role, no well, no village counts it) with a faint sculk tint. It walks at `walkSpeed` of a First's pace toward the nearest sculk within `sculkRange`, else toward the place it came to (the city's middle, the stronghold's stair, the Relay), and stops within `arriveDistance`. Now and then (`gazeEvery`) it stands looking up at the sky for `gazeTicks`: it is homesick. A player close by draws its look instead. It is neutral, its steps dampen vibrations (no sculk sensor or Warden hears it), it leaves no sculk trail, and mobs never take it as a target. It takes a First Trinket for a gift like any First, but only once.

After `stayTicks` (one Minecraft day), or at sunrise if it stands under the open sky, it fades: a slow dissolve over `fadeTicks` that leaves one Echo Shard and a small patch of sculk where it stood (`sculkPatchRadius`, `sculkPatchShare`; not with mobGriefing off). That is what a First leaves when it finally fades. Hurt by anything, it blinks away and leaves nothing. Left far behind (more than `despawnDistance`, 96 blocks, from every player) it may despawn, unless name-tagged.

### Lattice Gates: cut (2026-12-19)

The Lattice Gates are gone. Since 1.0.0 they had stood in the Wastes as dead ruins of obsidian and crying obsidian with no portal, and players found them by chance, could not open them and asked what they were for (Rowen, 2026-12-19: "why do those exist"). They no longer generate, and with them went the Lattice portal block, gate travel by gaze, gate seals, the amber gate lights in the Overworld sky, the gates' clearance rules (End Cities, relays, Keeper dungeons, wells, big spires) and their config (`latticeGates.travel`, `region`, `clearance`, `driftRange`, `destructible`, `cities.gateClearance`, `firstWells.gateClearance`, `riftExtras.gateClearance`, `sky.latticeHalfway` and the rest). The Lattice itself stays, for the trip a Sealed First Liquid opens.

**The arrival court** (`structure/ArrivalCourtPiece`, `ArrivalCourtForms`, `ArrivalCourtHenge`; config `arrivalCourt`). The gates' stones moved to where every new player lands: beside a satellite's arrival room (not the Eyrie's), `arrivalCourt.distance` (30) End blocks out on the first side (south, east, west, north) whose ground lies within `arrivalCourt.maxStep` (6) of the room's floor and is clear of the extra Rift Gates' waystones. It is a piece of the arrival room's own structure, so it needs no structure set of its own. It reads as the place the First once arrived: a ledge of End Stone with one of the old gate ruin's three forms on it (the court of rings, the henge, the colonnade), the old frame fallen flat into the paving (obsidian, void slate brick at its corners and void slate inside: it lies, it does not stand, so no one takes it for a doorway, and no crying obsidian marks it as a gate), the First's standing stones either side of the way with a light on each, a little sculk where they waited, and at the avenue's far end two useful things. One is a **Wayfinder stone** (an End Rod on crying obsidian on obsidian) whose rod is already turned toward the nearest First well within `arrivalCourt.wellSearch` (12,288; the Wayfinder's own `firstWells.wayfinderRange` first, then out to the full search; pure seeded sites at world generation, no level read, `FirstWellSites.nearestOutward`), and with no well even that far toward its cluster's Eyrie, never straight up (2026-12-19: about 40% of courts had pointed up with the 4,096 reach): the first thing a new player sees in the End teaches the mechanic and points at the First. The other is a **builders' urn** (a decorated pot, loot table `endoverhaul:pots/arrival_court`: 2-4 Architectural Fragments, often Ender Pearls or Chorus Fruit). Nothing in the court takes anyone anywhere. Plain End Stone stays the main material; no Overworld furniture.

The First travel by their wells now, and wayfinding points at wells: a Wayfinder given a Bottled Void Mote walks you to the next well, and an End Rod on a Wayfinder stone swings toward the nearest well (`firstWells.wayfinderRange`, wells nearer than `endRods.wayfinderIgnoreWithin` passed over). A Drifting Ender Eye, found in Domain End City vaults, does not shatter and drifts toward the nearest First well instead of a stronghold. Both ask one pure question (`first.Wells.locate`, seeded sites only, no chunk generated): the nearest standing well.

### The Lattice

A Sealed First Liquid drunk in the End opens the Lattice where you stand (`LatticeTravel.enterGuided`): a dark void with constellations at the horizon, the trip steered to its target (a star you locked through a First-sight spyglass, else the nearest First well) and ending on the nearest island surface there (`PositionalTravel.endLanding`: within 64 blocks, else a platform). The target's constellation is the one drawn; the trip cruises (`latticeTravel.cruiseSeconds`), so any trip takes seconds. Holding crouch (`latticeTravel.leaveTicks`) gets you out where you drank. Drunk outside the End it is not drunk (a hint shows; the Lattice runs under the End only), and with nowhere to go it is not spent either. `LatticeTrip` carries `guided`, `targetX`, `targetZ`. No menus, no UI, no mobs, no survival mechanics. A single entity stares down from above at (0, 0). It does not move or react, it is never named in any text, tooltip, advancement or design note, and players who notice it find no explanation.

Implementation: the player does not move. They are parked at a fixed point in a tiny void dimension; a virtual position in a data attachment drives a skybox of constellations (`lattice/LatticeNav`, pure: speed, easing, arrival), and the player is teleported once on arrival. The 8× scale is a constant in the sky's maths (`latticeTravel.skyApparent`), other travelers are not rendered, and the view can be reworked without touching travel.

### Dead Lattice

Every vanilla Ancient City holds a small First frame beside (never inside) the empty frame at its center, in the lower hall behind it, left by the First on their way out. The mod never touches vanilla's frame: it belongs to whatever Mojang does with it, most likely the Sift. These are fixed, follow no pair rules, and render in the sky, if at all, as fixed dim grey points. They lead to the Dead Lattice: isolated pockets of the First's geometry gone cold. No constellations, no navigation, no Eye: a dark still void and one of a small set of fixed rooms of cold First architecture, with murals for lore, sculk that does not spread, and a small chance of a pre-made Potion of Dimensional Phase or its components in a vault. It is a dead end; exit is back through the city portal or by potion. The Dead Lattice counts as End-tier in the hierarchy, so shifting down lands in the Overworld near the Ancient City. A player-placed pair tuned with an Echo Shard creates a new pocket of its own: a private void room, one per tuned pair.

Tear pockets: cut (2026-12-19). A Dimensional Tear framed in Crying Obsidian used to open, for a fresh Rift Gate, into a Dead Lattice pocket. It cost a whole pair for the same cold rooms an Ancient City's First frame opens for free, and nothing told a player it was there, so it went with the Lattice Gates (`tear/TearFraming`, the `#endoverhaul:tear_frame` tag, `tears.frameMaxHeight`). A framed tear stays a tear.

## The void, death and respawn


### Void tears

The void below the End's islands is not instant death. It is a liquid, void tears, an ocean everywhere whose surface lies low (Y −40, over a floor just below it) and is shaded near-black from above, so from the islands it reads as the vanilla void (Rowen, 2026-12-17), with pools on island undersides, in crevices and as surface features. Falling into it transports the player to the Overworld at scaled coordinates (End ÷ 8), arriving at the surface or the nearest open spot. Riding a large Void Drifter across it does not trigger transport. The scaled landing, often tens of thousands of blocks from home, is the cost of the fall.

Void tears are bottleable with a glass bottle while in the End and cannot be placed outside it. Drinking a bottle returns the player to their spawn point, a panic escape. Void tears are the ingredient that makes the Potion of Dimensional Phase, so that potion is never a first-entry route; strongholds are the only way in the first time.

Where the void gathers tells the End's history: rare and small in deep First territory, more common near domain borders as First Liquid degrades, large and frequent inside abandoned domains.

### Death

Dying in the End triggers void-tear return: the player goes to spawn and items drop at the death location. Beds still explode in the End.

### The End Respawn Anchor

First-origin infrastructure, found at village entry points, mineable from First structures with a diamond pickaxe, obtainable as a rare offering response, and found uncharged in rare End structures. It is also craftable, at a price meant to be felt: a Recovery Compass in the centre (the part that remembers where you died; the Creaking Heart is not in 1.21.1), four Echo Shards and four Crying Obsidian. Fuel is sculk blocks, raw XP, or Bottled Void Motes at low efficiency, which gives First villages ongoing utility.

When a player dies with a charged anchor as their active respawn point, all carried items are returned to the anchor's location and all remaining charges are consumed. An uncharged anchor protects nothing. Keeping it charged is an active resource decision. A Sealed First Liquid used on an anchor charges it fully at once and is spent (audit 2026-12-17). The anchor does not reset sleep timers.

## Potions


Dimensional potions activate on drinking; no portal is involved. Splash and lingering versions are allowed, and the shift effect should play on both sides of the teleport. Arrival is always a surface: in the Nether the nearest air pocket below Y 120 scanning down from the scaled position, in the End the nearest island surface within 64 blocks or a small end-stone platform.

### Potion of Dimensional Phase

| Step | Input | Ingredient | Output |
| --- | --- | --- | --- |
| 1 | Water Bottle | Nether Wart | Awkward Potion |
| 2 | Awkward Potion | Chorus Fruit | Potion of Shifting |
| 3 | Potion of Shifting | Void Tears | Potion of Dimensional Phase |

Not sneaking shifts up one dimension at ×8; sneaking shifts down at ÷8. Shifting up from the End or down from the Nether fizzles and consumes the potion. Gunpowder and dragon's breath make the splash and lingering forms; only your own potion moves you.

Aimed travel (Rowen, 2026-12-18; replaces the half, double and triple charges, whose Sugar, Glowstone and Amethyst Shard recipes are gone): hold a spyglass carrying First-sight (Starsight until 2026-12-19) on a star in the Overworld sky for the scan time (`sky.spyglassTicks`, `sky.amethystSpyglassTicks`) and that star is locked as your travel target, saved on you (`sky.StarLock`, attachment `endoverhaul:star_lock`); the action bar says "Aimed at <name>, N blocks away". Locking another star replaces it; the lock lapses after `sky.lockMinutes` (10). Drink Dimensional Phase in the Overworld, not sneaking, with a star locked and you land in the End at that star's place (its gate's position for a gate in the End, its End-space place otherwise): the nearest island surface within `endLandingSearchRadius` (64), else a small platform. The lock is spent. With no star locked, or drunk in the End or the Nether, or sneaking, it shifts as above. Any spyglass with First-sight aims, the Amethyst Spyglass from further (its range), and so does a First-sight glass worn in a Curios slot and zoomed with Spyglass Improvements' key. Old worlds: the removed potion and effect ids are aliased to the one Dimensional Phase. Ascent keeps its charge modifiers (`cities.halfCharge`, `doubleCharge`, `tripleCharge` now only stretch Ascent).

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

### Built (2026-12-16, overnight build)

- Floating (T9): Awkward Potion + Breath Gel brews Floating (3:00); Redstone extends it (8:00), Glowstone makes Floating II (1:30). Floating lowers gravity by 45% a level and cancels fall damage, and it ends Levitation. A Puffwisp gives it to everything near it (T20).
- Wyrm Scale (T9) brews Slow Falling from an Awkward Potion as Phantom Membrane does; the Potion of Ascent still takes a Phantom Membrane (a scale crafts into one).
- Golden Chorus Fruit (T16): with one in your inventory, sneak-use a spent Void Altar while holding a potion to overcharge it once (a level up by default, or longer, `overchargeMore.potionBoost`). The boosted potion keeps its name, in gold.
- Every End potion has a name in all four forms (bottle, splash, lingering, arrow) and its brewing steps show in JEI, REI and EMI (they are vanilla brewing mixes).

## End Cities, loot and storage


### The No-GUI rule

Nothing that generates in the End opens a screen, and nothing the mod adds opens one anywhere. No chests, including End City chests, no brewing stands, no ender chests, no crafting tables in any generated structure. Chests become vaults (key-locked or opened by structure completion), the brewing stand becomes the End Brewer, the ender chest becomes the Ender Relay. Players may place whatever they like; the rule is about worldgen. The End is a travel and exploration space, not a crafting space. Each vault has its own look (`scripts/vault-visuals.py`); 2026-12-18 the Guarded Vault went to a dark shulker-shell body with dark posts and a magenta seam, and the Top Vault gained a tall gold spire, so the two never read alike at 25 blocks in a purpur city; the Cracked Vault's front keeps one crack and two lost louvres instead of a web of cracks.

### Two city states

Crumbled purpur (block, stairs, slab, pillar) crafted with a Popped Chorus Fruit is restored to its purpur counterpart (audit 2026-12-17).

Domain End Cities generate inside or at the edge of active domains, vanilla in layout and function: shulkers present and hostile, ships with elytra, full loot in vaults. The domain's atmosphere preserves them. Decaying End Cities generate in the Wastes and are what a Domain City becomes once its dragon dies and the days pass: towers truncated, bridges broken, purpur degraded into a crumbled variant, shulkers absent or shellless, ships crashed and mostly stripped, void-tear pools seeping up through the lower levels, First architecture growing on the purpur. Both are one structure set with two processors; the registry picks the state at generation and the Destabilised timers carry a city from one to the other at runtime.

Elytra remain tied to ships, with the distribution widened slightly: Domain City ships at normal rates, and damaged elytra on crashed Decaying City ships, so the kill is the clean route to flight rather than the only one. The Dragonwing Elytra sits above both.

### Loot

Diamond armour and weapons, iron and other basic materials are removed; players reaching End Cities already have that gear. Loot shifts to enhancement and resources: Void Enchantments, smithing templates, energy-dense materials (nether stars rarely, XP bottles, glowstone, redstone, wither skulls, mob heads, breath), End materials (chorus, shulker shells), and First-adjacent materials (sealed First Liquid, architectural fragments). Decaying City loot is in damaged vaults and in fragment blocks on the ground that break into drops, never item entities, and skews toward energy-dense materials and First Liquid.

A Void Enchantment is a physical item for a specific enchantment at a specific level. Right-click it on a held item and that enchantment goes one level above max; the book step is gone because vanilla anvils clamp above-max levels. An allow-list keeps it to enchantments where +1 means something (Sharpness, Efficiency, the Protection family, Unbreaking, Power, Looting, Fortune, Depth Strider, Piercing) and excludes binary ones (Mending, Silk Touch, Infinity, Channeling). Both city types hold a one-time enchanting altar on the same code path: in a Domain City the altar's rune and crystal colour say which enchantment it applies, in a Decaying City the effect is randomised from a weighted pool. One use each. The ceiling is always one above vanilla max, or one above a modded ceiling if a mod raises it, so the altar is always the top option. The repeatable source of power past max is Overcharge at a spent Void Altar; crystal tempering, the earlier answer, was cut on 2026-12-15.

Void enchantments (2026-12-16, T18) are the End's own enchantments: the rare three (Voidstep, boots: a fall into the open void blinks you back to the last ground; First-sight, spyglasses only: the violet view, lines from gates to their pairs, the sky's lights named and aimed at (2026-12-19: it took over from Starsight, which is gone; docs/06); Voidbane, swords and axes: extra damage to End creatures) plus Homing and Pinning. They come only as enchanted books from End vaults (the Eyrie Vault most often), never the table or a villager, except First-sight, which only the First give (a First Trinket handed over with a spyglass in the other hand, docs/07): vault loot rolls from `#endoverhaul:void_rare_loot` (Voidstep and Voidbane), so a roll that once gave Starsight gives one of those, and "From the Void" asks for a Voidstep or Voidbane book (game test `endVaultsDropRareVoidBooksButNeverFirstSight`). Old worlds: Starsight is removed outright, not carried over, so a Starsight spyglass from an older build loses it; and any Void Altar, spent or not, binds one onto the item in the other hand for a few levels without spending the altar. Anvils take them too.

Smithing templates: End trim templates ship. The End upgrade is Anchored (built, 37r), applied with a Dragon Scale and the Anchored template on any tool, weapon or armour piece. An Anchored item cannot be lost to the End: dropped into void tears or the void it floats at the surface instead of vanishing, and it never despawns in the End. It adds no combat stats, so the kill's reward stays an object rather than a power spike.

### Ender Relay and Ender Bundle

The Ender Relay is a naturally generated structure in the Wastes (never in Overworld villages: Rowen, 2026-12-19). Found Relays are unbreakable; players also craft their own (seven Obsidian round an Eye of Ender under a First architectural fragment), a separate block that a diamond pickaxe mines back, so drills and quarries can never take out a generated one (2026-12-18). A crafted Relay joins whatever pool its spot uses. Crouch + right-click deposits the held stack; right-click retrieves the most recently deposited kind (up to a stack); no screen at the Relay itself. A Relay holds items, not stacks: each kind is one line with a count, the newest on top. Inside an active domain every Relay shares one communal store capped at `relay.communalItems` (1728) items (refusals are visible), so a server coordinates; outside, a Relay draws on the player's personal store (`relay.personalItems`, 1728). Communal scoping is a config, on by default for private servers. A domain's clearance turns its Relays personal.

The personal store is its own storage, apart from the ender chest. An ender chest a player places opens its usual grid with a Relay panel on the right (Rowen's 2026-12-15 call, the one deliberate exception to the no-screen rule): click a kind to take a stack to the cursor, shift-click to send it to the inventory, click with an item held to store it.

The Ender Bundle is a craftable complement: the vanilla Bundle recipe plus an Echo Shard and a First architectural fragment, drawing on the same personal store as out-of-domain Relays, with limited capacity and no access to a domain's communal pool. The First used similar resonant containers between their wells. Built in step 37 (crafted rabbit hide and string around the Echo Shard and fragment, since the vanilla Bundle is feature-flagged in 1.21.1; it holds up to `relay.bundleItems` (1152) items of the store).

### Built (2026-12-16, overnight build)

- Overcharge (T16): an overcharged item has its own violet and gold shimmer, a few sparks in the hand and a thin charge bar. Spent Void Altars stand in points of interest: End City rooms beside a vault, First village courts, Threshold Stronghold storerooms and the Eyrie Spire forecourt. A Golden Chorus Fruit (eight gold ingots round a chorus fruit) lets a spent altar overcharge a food or a potion once; eaten, it blinks you a few blocks forward.
- The Eyrie Vault stands in the Eyrie Spire's vault pod (T13); the Spire also holds a cache, a Cracked Vault rolling `chests/eyrie_spire` (Round 3: no chests, barrels or other Overworld furniture in End structures; no Shulker Boxes either, T22c).
- Advancements for the new content (T22a): The Spire's Hoard (open the Eyrie Vault), From the Void (find a rare Void book), A Patient Rider (tame a Vaulter) and Lighter than Air (lead a Puffwisp). Since 2026-12-19 they sit in the End's own advancement tab with the rest of the tree (docs/03, Discovery).

## Biomes


Biomes are fixed at world gen by seeded noise and a few rules (V1-D, 2026-12-17; they replaced the old concentric rings round each domain): End Wastes is the default and most of the End, Chorus Grove pockets gather round the nests, the First Margin rings the First's sites, the Crystal Shelf and the Void Kelp Forest lie far out in the deep Wastes, and Obsidian Wastes and the rare Duskcap Forest lie in patches over the Wastes (V1-I); Inverted Shelf patches from half a domain's radius out, commonest in a living domain's rim and the deep Wastes, hang a range of spires under their big islands (1.0.0; more inside living domains 2026-12-18). Each biome has an alive and a quiet look, decided by the live life value of the dragons round it, not by the biome. Any biome can carry the domain effect; the registry decides whether it does right now. The tonal gradient is a rule: domains are the warm zone (lively, bounded, an ecosystem under a dragon), the Wastes are cold and sparse, the deep Wastes are strange and nearly empty. Every creature and biome is audited against the zone it lives in.

| Biome | Location | Character | Status |
| --- | --- | --- | --- |
| End Wastes | Everywhere between clusters | Sparse floating islands over the void-tear ocean; default biome; First habitat; Decaying Cities | Core |
| Chorus Grove | Noise pockets near nests (main and wild), commoner the more life a dragon gives the spot; never a whole domain | Dense chorus growth, reduced visibility where alive; stabilised near the Roost | Core |
| First Margin | Round the First's sites (a ragged ring, firstMarginRadius) | Transitional; degrading wells, the First venturing in after a clearance | Committed |
| Crystal Shelf | Noise patches far out: from crystalShelf past the nearest domain's edge, thickening toward the deep Wastes and scattered through them | Large crystal formations, low-gravity pockets | Built (step 37) |
| Void Kelp Forest | Deep Wastes: past deepWastes from any domain's edge, with a wandering edge | Void Drifter habitat; tall void-tendrils hanging from islands | Committed |
| The Ribbons | Along long, snaking strips of End Stone in noise regions of the outer Wastes (V1-J) | Strips a few to ~30 blocks wide with crumbled edges, hundreds long, rising and falling, sometimes stacked or crossing; plain End Stone, sparse chorus, quiet | Built (V1-J) |
| Obsidian Wastes | Uncommon noise patches over the End Wastes from a domain's outer rim (`obsidian.innerLimit` 0.65 of its radius) out (V1-I) | End Stone still most of the ground; obsidian patches, outcrops, ridges, leaning shards, rarely a spike's stump; crying obsidian weeps where dragons live | Built (V1-I) |
| Duskcap Forest | Rare noise patches anywhere in the End Wastes, domains included (V1-I) | Giant Duskcaps on pale stems, small stalks, mycelium patches, ground mist; caps glow and spores drift where dragons live, dim and still where none do | Built (V1-I) |
| Inverted Shelf | Noise patches from `invertedShelf.innerLimit` (0.5) of a domain's radius out: common in a living domain's rim (`coverDomain`, 2026-12-18) so the alive look is seen, rare at the edge, commoner toward the deep Wastes (1.0.0) | Big islands keep a plain End Stone top but hang a range under them: flat downward terraces, stepped spires narrowing to needles, shelves jutting out as ledges; Driftvine and End Rod lanterns hang thick and motes fall upward where dragons live, bare stone and rising dust where none do. Visual inversion only (no gravity flip) | Built (1.0.0) |
| Breath Fen | Noise patches anywhere in the End past the Grove, the Margin, the Ribbons and the Inverted Shelf (`breathFen.cover` 0.05 out in the Wastes, `coverDomain` 0.07 inside a domain), never the Eyrie's clearing (2026-12-19) | Low hollows in big islands with Breath Moss floors and tear pools; End Stone stays most of the ground. Alive: the lushest place in the End, Breathblooms, Grazers nesting, a thick pale haze. Dead: the moss greys (Ashen Moss) and crumbles to bare stone, pools dry and crack (Fen Silt), grey ash falls in place of haze, nothing spawns, no sound | Built (2026-12-19) |

Still Reaches (the old Balloon Fields) is cut: the Sift will own the whimsical, alive dimension, and the End's outer Wastes should be emptier, not cuter. Gravity is done with bounded field volumes saved with the generated island group, never a biome-wide rule: an entity inside the volume gets reduced or reversed gravity, outside it nothing changes. Gravity biomes stay out of domains. Within a domain the world behaves predictably; the esoteric biomes are rewards for the open void, they are the most engine-hostile item in the design, and none of them block a playable build. Some deep-Wastes biomes hold Lattice Gate portals embedded in terrain.

### Built (2026-12-16, overnight build)

- Ground (T6): the Chorus Grove stays End Stone with small soil patches (a Crusted End Stone rim, a Pebbled Loam ring, a Chorus Loam core) that grow commoner further in (2026-12-17: Rowen wanted End Stone dominant), with Breath Moss (the only soil for Breathblooms and Grove Sprouts) and its carpet; Void Slate lies under the islands; the breath burns the ground round the Roost in Scorched End Stone fans.
- Chorus (T7): three chorus types. Unstable chorus (hot pink to near-black) grows at domain edges and through dead domains; pith trees come in two shapes per type, with Pith Joints and hanging Driftvine. Tear pools (T11) sit on flat island tops in the Grove, the Wastes, the Margin and the Shelf.
- The Eyrie (T13): the nest is cleared and raised as a rugged massif in a burnt clearing (a cliff side, a long skirt, an off-centre sub-peak, buttresses and gullies), the pillars stand further out, and the Enhanced Grove lies round the main island (`enhancedGroveRadius` 180 End blocks past the Eyrie's vanilla Wastes clearing): the Grove pockets nearest the Eyrie grow about twice the trees, blooms and coral, while the clearing itself stays plain End Stone; the whole area draws more Grazers and Wyrm nests, the Eyrie's sound and Ember Fall. The Eyrie Spire stands between the arrival portal and the perch.
- Domain weather (T14), rolled per living domain and weighted by its age: Dragon Storm (the clouds spiral to the Roost, purple lightning scorches pillars and ground, the dragon wakes and circles), Ember Fall (warm motes, faster growth, Crawlers work twice as fast; likelier on the Eyrie's island), Hush (the fog lifts, sound drops away, the dragon sleeps deep; Endermen are left as vanilla has them) and Mote Swarm (night only, rivers of motes through the trees). `/endoverhaul weather` reads and forces it.
- Drift Crystals (step 37; placed fields 2026-12-17): a grown crystal holds a field of `shelf.fieldRadius` (12) in the End outside every domain. A placed one holds a smaller field (`heartFieldScale` 0.5 of it) for free inside a placed Dragon Heart's zone (the Heart's `heartCrystals` nearest) or with a player-placed End Crystal (one set down from the item, without the bedrock base) within `shelf.endCrystalRange` (4) of it, for as long as that End Crystal stands (2026-12-19; it still explodes if hit, and its XP is not touched; game test `anEndCrystalPowersAPlacedDriftCrystal`), and anywhere else, in any dimension, while it has XP: crouch-use it with an empty hand to feed it `shelf.placedFeedLevels` (1) of your levels, up to `placedMaxStoredXp` (1000) points; while its field is on outside a Heart it uses a point every `placedDrainTicks` (100) and goes out when empty. Breaking it spills what it holds. A redstone signal stills any crystal and stops the drain. The store is a block entity (`shelf/DriftCrystalBlockEntity`, ticking only on placed crystals); whether it has XP is the block state `fueled`, so `DriftFields` still answers from block states alone, gated by an index of fed crystals in loaded chunks. Jade shows the field and what it runs on (Heart, End Crystal, stored XP, or unfed). The crystal checks for an End Crystal once a second with its Heart check and then counts as fed, so field checks stay block states. Game test `aFedPlacedCrystalHoldsItsFieldUntilItsXpRunsOut`.
- Drift fields at home (gameplay audit C, 2026-12-19; `config/ShelfHomeConfig`, section `shelfHome`): a working placed crystal (fed, Heart- or End-Crystal-powered, not stilled) now does what a grown one does, smaller and slower, so the Suspended End Stone recipe and the Shardmole's bud drop have a use away from the Shelf. Its field holds Suspended End Stone up (`placedHoldsStone`, on); stone left hanging falls on its next check once the field goes out. A Shelf Crystal Bud in it grows at `placedBudGrowth` (0.25) of `budGrowthChance`, and each stage costs the crystal `budXp` (5) points from its store; with less stored the bud waits, even when a Heart or End Crystal keeps the field itself up (the End Crystal pays for the field, XP pays for the crystal it grows: they stack). Jade on a bud in a placed field says whether it is growing or waiting for XP. `DriftFields.holdsStone`, `budGrows`, `payingFieldAt`, gated by the same Heart and fed-crystal checks. Game tests `aFedPlacedCrystalGrowsBudsSlowlyAndPaysForEachStage`, `suspendedEndStoneHangsInAFedPlacedFieldAndFallsWhenItGoesOut`, `anEndCrystalFieldHoldsStoneAndBudsGrowOnlyOnStoredXp`.
- Creatures by zone: Vaulters (T12) in the Chorus Grove; Puffwisps (T20) over the Wastes, the Crystal Shelf and the Grove's edge; a few feral Brewers, rarely an Ingestor, in the Grove (T13a).

### Biomes by noise and rules (V1-D, 2026-12-17)

- The rule (`lattice/EndZones`, pure; `worldgen/EndBiomes` feeds it the config and the First's sites): First Margin within `biomes.firstMarginRadius` (112 End blocks, edge ragged by `firstMarginWobble`) of a First well (`worldgen/FirstSites`: every site of `EndLattice.wells(seed)` that the well set's exclusion zone lets stand, no End City placement within 3 chunks, the same test as `first.Wells.stands` but on the seed alone, so Margins and wells always agree; the Margin's chorus and floating islets keep `firstWells.featureClearance` (18) off a well's Heart); End Wastes within `eyrieWastesRadius` (128) of every Eyrie, so the arrival and the nest keep the vanilla look (checked first: a Margin never reaches it); Chorus Grove where a pocket noise (`grovePocketScale` 224) clears a bar that drops as the seeded life rises (`groveCover` 0.45 of the land at full life, falling with the life shape toward a domain's edge, none past the edge of every domain, so a pocket never spills into the life shape's tail where flora, coral and rough ground read "outside"); past the nearest domain's edge (main or wild), Crystal Shelf patches (`shelfPatchScale` 320, `shelfCover` 0.6) start at `crystalShelf` (700 Overworld blocks) and thicken toward `deepWastes` (1000, wandering `deepWastesWobble` 150), past which is the Void Kelp Forest with `shelfDeepCover` (0.2) of it in Shelf patches; everything else is End Wastes (about 60% of the End). Biome ids are unchanged. Inverted Shelf: built in 1.0.0 (below).
- World gen decorates the potential, never the live state: Grove cover, soil, trees, chorus, Breathblooms, coral and stabilised and unstable chorus read only the seeded nests (`DomainLife.Shape` on every main and wild nest at full strength), so a domain slain before its chunks generate is not a patchwork; wild nests now grow Grove flora and coral too. Unstable chorus through a dead domain is no longer placed by world gen (it read the live state); it still grows at domain edges, and a runtime takeover of slain Groves is left for later. Soil patches lie inside the pockets (`groveSoilRamp` now 48 End blocks in from a pocket's edge; 1.0.0: the soil pass reads the pocket depth on a fixed world-aligned 16-block grid, `GroveCoverFeature.soilDepth`, so neighbouring chunks agree on every column and the ramp no longer blurs); trees grow only in pockets; the Grove's bloom buds generate open and their first check shuts them where the dragon is dead.
- Runtime shows alive or quiet from the live life value: Breath Moss spread, bloom power, coral feeding, Grazer, Wyrm and prey spawns (V1-A), and now the Grove's Vaulters and wild Brewers (`quietGroveSpawnShare` 0.3 of them where life is 0) and the Grove's drifting dragon's breath particles (client); the haze, music and ambient bed already followed life.
- A domain's land outside the Grove's pockets is End Wastes by biome but stays smooth (no rough Wastes shears or craters) and grows no big spires; Liths still keep out of domains.
- The biome source caches each worker thread's last chunk of quart columns (`EndBiomes.quartZone`): 16 zone lookups a chunk, not ~1000 (about 1.6 ms down to under 0.1 ms a chunk, `QuartZoneCacheTest`); the rules record is read from config once.
- Tuning: `BIOME_PREVIEW=/tmp/map.png ./gradlew test --tests "*BiomePreviewTest"` draws the biome map round the spawn cluster (`BIOME_HALF`, `BIOME_SEED`, `BIOME_AT=x,z`). The tour's `biome-high` stops look down on Grove pockets from under the breath clouds.

### The Ribbons and more vertical terrain (V1-J, 2026-12-17)

- The Ribbons (`terrain/Ribbons`, pure; part of the noise through `worldgen/TallTerrainDensity`, the router's last `max`): long, snaking strips of End Stone 4.5 to 30 blocks wide (3 to 20 before 2026-12-19; `terrain.ribbons.widthMin`/`widthMax`, changing along a strip every `widthScale` 260 blocks and now and then breaking), hundreds of blocks long, rising and falling `rise` 14 blocks either side of `baseY` 66 over `riseScale` 520, with a `crown` of 4 blocks (3 before 2026-12-19) and a thin keel up to `keel` 10 blocks deep. Its cross-section is a lens (2026-12-18, the stepped edges): the crown's height is `crown` x (1 - (d/w)^2)^`crownShape` (0.1 since 2026-12-19, 0.2 before: a flat walk with a short shoulder) and the keel's depth `keel` x (1 - (d/w)^2)^`keelShape` (2: under the middle), so the strip thins continuously to nothing at its edge instead of ending in a 1-2 block lip over a ragged wall (`Ribbons.profile`, unit tests `theProfileFallsSmoothlyToNothingAtTheEdge`, `aStripRoundsOverAtItsEdges`; on seeds 1-3 the exposed edge face averages 3.1 blocks against 3.9 before and 10% fewer one-block steps across the top). The density is not interpolated, so a narrow strip running diagonally across the block grid still read blocky; the lens only removed the lip and evened the rim (the crumbled edges below answer that). A strip runs along a zero line of a domain-warped simplex field (`ridgeScale` 420: strips lie roughly 200 apart), its width set in blocks by |n| / |grad n|. They gather in noise regions (`regionScale` 1400, `regionCover` 0.35) from `start` 120 Overworld blocks past every domain's edge, growing in over `fade` 120 and dying away again by `end` 820 (short of the deep Wastes at 1000 less their 150 wobble, so the Void Kelp Forest and the open sea between clusters keep their own look and their tear spires); in `stackShare` 0.5 of a region a second, independent layer runs `stackLift` 28 blocks higher, so strips stack and cross. They stay vanilla End Stone through (no Void Slate on them) with a little vanilla chorus (`endoverhaul:ribbon_chorus`, rarer than vanilla's); the sea under them keeps the Wastes' tear spires, cave decor and dimensional tears.
- Wider strips with crumbled edges (2026-12-19, Rowen's pick in [docs/20](20-open-questions-dec18.md#the-ribbons), built): the strips are about half again as wide (`widthMin` 4.5, `widthMax` 30; the spacing and regions are unchanged) with a flatter, slightly thicker crown (`crown` 4, `crownShape` 0.1). A strip's distance and width are now measured through the domain warp (the warp had stretched or squeezed them by up to half, so some strips came out half as wide as their numbers); where the field lies nearly flat (a saddle, where a strip spreads into a slab) the slab keeps a smooth edge. The edge is worn by noise so the grid's steps read as erosion: it wanders in and out by `crumble` 2.2 blocks over `crumbleScale` 10 (plus a finer octave at a third of that), notches bite `notchDepth` 2.4 blocks in where their noise (`notchScale` 8) tops `notchAbove` 0.25, short overhangs run where their noise (`overhangScale` 14) tops `overhangAbove` 0.25 (the rock under the last `overhangReach` 2.5 blocks is cut back, leaving a level shelf `overhangThickness` 2 thick), and loose chunks float just off the edge (only where the strip runs at `chunkStrength` 0.9 or more; reshaped as rubble the same day, see the next point). Narrow stretches crumble less (fully from half width `crumbleFull` 5), a stretch under `minHalfWidth` 1.5 ends bluntly where a strip breaks, and the keel deepens at most `keelEdgeSlope` 1.2 blocks per block in from the edge. No floating dust: each column of rock is chained, face neighbour by face neighbour toward the centre line, to the strip's sound middle (a notch can't cut a speck off), every column holds a 2-block core round the centre line's height (or its shelf's level), and a loose chunk of radius 1.6 or more holds at least 10 blocks (`Ribbons.MIN_CHUNK_BLOCKS`). Unit tests: `theRibbonsAreDeterministicAcrossThreads`, `stripsAreAboutHalfAgainAsWide`, `theCrumbleStaysNearTheEdge` (no rock more than `crumbleReach` past the smooth edge; notches, chunks and shelves all turn up), `noFloatingDustSpecks` (seeds 1-8, block by block: every detached piece is 10+ blocks), `noFloatingDustWhereTheClearanceRamps` (the same round a structure: the chain reads every column it passes through at that column's own past and clearance, `Ribbons.Field`, so it judges it exactly as the column judges itself). A strip skimming an island reaches down into it by its centre line's crown and keel and by `Column.body`, blocks in from the broad line of its edge (2 at least, a narrow strip's middle three columns), so whole cross-sections reach down, never a lone stilt or a one-block fin along the keel. Cost unchanged at about 2 ms a chunk (smoke `world-gen timing`; the Ribbons' own maths about 0.37 ms a chunk in their regions, 0.21 before). Rock covers about 9% of a Ribbon region (5.7% before), the Ribbon biome about 18% (12%); the regions' cover is unchanged.
- Loose chunks as rubble, not boxes (2026-12-19, Rowen: the broken-off chunks read as cubes): each loose chunk is now a lump of rubble (`terrain/Rubble`, pure maths): one to `chunkLobes` 3 overlapping lobes, each a blob with a rounded top and a tapered underside like a tiny floating island (top height `chunkFlatness` 0.5 of the radius falling as (1 - t)^`chunkTopShape` 0.7, underside `chunkDepth` 1.1 of the radius narrowing as (1 - t)^`chunkTaper` 1.5), its outline bulging out past the radius by up to `chunkJag` 0.35 of it (three random harmonics round its middle, plus a random stretch), its high point shifted off the middle by the same share so one side is a long slope and the other a short broken face, its top and underside rolled by two short waves (`chunkRough` 1.6 blocks), and the whole lump tilted by up to `chunkTilt` 0.5 blocks per block. Lumps are bigger and fewer (first lobe radius `chunkMinRadius` 2.5 to `chunkMaxRadius` 4.5, one per `chunkCell` 11 cell at `chunkChance` 0.5), sit `chunkGapMin` 1.5 to `chunkGapMax` 5 blocks of air from the edge measured from their farthest reach, and up to `chunkDrop` 5 below the mid-crown. A lump is always one piece: every lobe column holds a core 1.2 blocks thick round the lobe's tilted middle, and a second lobe's middle sits low inside the first lobe's rock at its own middle column. Plain End Stone only. Unit tests (`RubbleTest`): one piece of 10+ blocks within its reach (also at the smallest radius), footprints fill under 80% of their bounding box, undersides taper, tops stand at several heights, sizes vary five-fold; the Ribbons' crumble and no-dust tests still pass. Tour stops `v1j-ribbons-rubble0..3` frame the lumps close up. Ribbon world-gen cost about the same (smoke: Ribbons + vertical terrain 1.8 ms a chunk in a Ribbon region, 1.7 before).
- The Ribbon biome (`endoverhaul:ribbons`, "The Ribbons"; `EndZones.Zone.RIBBON`) follows them: a column within `biomeMargin` 6 blocks of a strip, past the Grove and the Margin, is Ribbon whatever Shelf or deep Wastes lie round it, and wins over an Obsidian or Duskcap patch (V1-I; the strips are narrow and start 120 past a domain's edge, so both patch biomes stay common: `RibbonsTest.ribbonsLeaveThePatchBiomesReachable`). It is quiet by nature (out past every domain, life about 0): vanilla Wastes sound, Puffwisps drift over it, no Enderman Overhaul hunters; the haze and sound follow the live life value as everywhere.
- Taller islands (`terrain/TallTerrain`, pure; `terrain.vertical`): in noise patches (`liftScale` 380, `liftCover` 0.55) an island's thick middle (island height over `cliffHeight` 46, vanilla units) rises up to `liftMax` 38 blocks over its vanilla top behind near-vertical cliffs, each island its own height; on some a second tier stands on the thickest part (`tierHeight` 70, `tierShare` 0.45 of the first rise), leaving a ledge. The cliff faces wander a little (`overhang` 2.5, `overhangScale` 18) and flare slightly outward toward the top (`flare` 0.04): grooves, ledges and overhangs, not shreds. Only islands of radius `liftMinRadius` 24+ lift (fully from `liftFullRadius` 56), so there are no needles; `ClusterIslandsDensity.height(..., radius)` reports each column's island radius.
- Deep undersides: in `keelCover` 0.6 of the land (`keelScale` 300) an island's underside hangs up to `keelMax` 40 blocks below its vanilla bottom (deeper under lifted islands), deepest under its thickest part, jagged, never below `keelFloor` -30 (the sea is at -40). The keel starts 3 blocks above the vanilla bottom, so the End caves keep their rooms.
- Now and then (`featureCell` 320) a cell holds a floating island stacked over thick land (`stackedIslandChance` 0.2, radius 9-20, 8-18 blocks of air under it) or a weathered stone arch standing on it (`archChance` 0.15, half-span 12-24, rise 14-28, thicker toward its feet).
- Kept as they were: the Eyrie and `eyrieClear` 160 blocks past it, every satellite's and wild nest's island (`satelliteClear` 1.5 radii), the stepping-stone paths (`pathClear` 72 either side), and `structureClearance` 72 blocks round every spot where an End City or Ender Relay could start on land, a Keeper dungeon's planned footprint (the sites its start tries first, seed-only: `worldgen/KeeperDungeonSites`), a rift outpost's far half (waystone, shrine or crypt; `RiftExtraGates.plan`); `wellClearance` 40 round each First well's grounds (ramp `wellRamp` 48; wells are many, so they get a smaller ring) and `spireClearance` 16 past every Big Spire's rock (ramp `spireRamp` 32), so lifted land never buries a spire; in a domain the lift is `domainShare` 0.6 of the Wastes'; the End's origin keeps its profile too (`originClear` 128). The mask ramps in over `clearRamp` 96 blocks, so nothing ends in a seam. Stacked islands and arches need `featureMinMask` 0.85 at their spot and feet and keep their whole reach clear of spires, so no waystone, crypt or well lands on an arch's crown, a stacked top or a cliff lip. Everything only adds rock, so whatever reads the 2D island height still finds land; the rough Wastes leave lifted chunks unsheared and unstepped (their cliffs are the rough ground). Tops stay under `heightCap` 123 (stacked islands `stackedIslandCap` 120, arches `archCap` 121, ribbons `topCap` 122).
- The Ribbons get the same structure clearance (not the lattice mask): they taper to nothing round cities, relays, Keeper dungeons, outposts, gates and wells. A ribbon whose underside would hang within `islandMerge` 8 blocks over an island's top reaches down into it instead, so no strip hovers a block or two over the ground. The End caves carve the lifted rock, keels and ribbons too (the router takes the caves' min after the lift), so a keel or a mesa never plugs a cave. `endoverhaul:ribbons` is in `has_structure/end_city`. Every number above is in `terrain.vertical` / `terrain.ribbons` (noise scales `varietyScale` 150, `tierScale` 240, `topBumpScale` 11, `keelJagScale` 41, `keelJagFine` 6; ribbon ramps `regionRamp` 0.06, `stackRamp` 0.08; arch rib `archThickness` 4 + `archThicknessVariation` 2.5, `archWidth` 4 + `archWidthVariation` 3; spot search `featureEdge` 56, `featureStep` 16, land `stackedIslandLand` 64, `archLand` 72, `archFootLand` 52).
- Cost: the new density keeps a per-thread chunk of columns (island height on the quart grid, the mask on the chunk grid, cached cells) and answers most blocks from a y-range check: about 2-3 ms a chunk on one thread uninterpolated, against 550-1900 ms for the whole final density over the same blocks (the smoke test's `world-gen timing` log). Smoke: `Ribbons (V1-J)` and `vertical terrain (V1-J)` checks. Tour: `scripts/tour.sh v1j`. Tuning: `TERRAIN_PREVIEW=/tmp/dir ./gradlew test --tests "*TerrainPreviewTest"` (`TALL_AT`, `SIDE_Z`, `RIBBON_AT`, `TERRAIN_SEED`).

### The Inverted Shelf (1.0.0, 2026-12-17)

Mock-ups first (Rowen asked for the specifics to be mocked up): three options were drawn as voxel mock-ups, (A) a hanging range under big islands, (B) a ceiling layer of downward-growing islands with gravity-flip columns, (C) an upside-down twin under each island. A was picked: it is what the plan says ("hanging under big islands"), keeps End Stone tops and the vanilla look, is cube-shaped, and fits the terrain system as a few more rock intervals per column; B fights the 128-block noise ceiling and the lifted islands and covers the sky, and a real gravity flip is neither cheap nor robust in Minecraft (no ground contact upward, camera, mobs); C doubles every island's rock. The inversion is visual: the world hangs down and particles under it fall upward. Gravity is unchanged (the Crystal Shelf keeps the low-gravity pockets).

- Placement (`lattice/EndZones.Inverted`, pure; zone `INVERTED`, appended after `MUSHROOM`; config `invertedShelf`): noise patches (`patchScale` 288 End blocks) from `innerLimit` 0.5 of a domain's radius outward, `coverInner` 0.03 of the land at a domain's edge growing to `coverOuter` 0.08 `coverRamp` 900 Overworld blocks past it (the deep Wastes are its home). Past the Grove and a Ribbon strip it wins over End Wastes, the V1-I patches, the Crystal Shelf and the Void Kelp Forest; never the Eyrie's clearing or a Margin. Inside a domain the cover grows from `coverInner` at its edge to `coverDomain` 0.14 `domainBand` 0.35 of its radius in (2026-12-18: the domain-inner allowance; before, the range was so rare inside domains that its alive look was hardly ever seen, none within 80,000 End blocks of spawn on seed 20261214; now the nearest hanging island in a living domain lies ~3,600 End blocks from the spawn Eyrie on 20261214, ~5,000 on seed 1 (its nearest deep-hanging island of any kind is ~57,000 out) and ~5,800 on seed 77, smoke log `nearest hanging Inverted Shelf island inside a living domain`, unit test `invertedShelfIsSeenInsideLivingDomains`). The V1-J clearance mask still keeps it off the Eyrie, satellites, paths, wild nests and structure sites, and a Grove pocket or Margin still wins. The cover fades in from nothing over `innerRamp` 0.05 of a domain's radius past `innerLimit`, and over `clearRamp` 96 End blocks past the Eyrie's clearing and a Margin's farthest edge, so patches thin out toward them rather than ending in a straight cut. Seed 20261214: about 4% of the End; the nearest deep-hanging island lies ~18,800 End blocks from the spawn Eyrie (19,000 to 57,000 on the CI seeds). `/locate biome endoverhaul:inverted_shelf`. The biome source has an optional `inverted` field (`ClusterBiomeSource`); a data pack without it gets no Inverted Shelf, terrain included (`EndBiomes.setInvertedShelf`), and the source still encodes into level.dat without it (game test `aBiomeSourceWithoutTheInvertedShelfStillEncodes`). The chunk-corner cache the range reads is keyed on the placement in use and cleared on server stop.
- The hanging range (`terrain/InvertedShelf`, pure; through `worldgen/TallTerrainDensity`, the router's last `max`): under islands of radius `minIslandRadius` 26+ (fully from `fullIslandRadius` 48), from `rimHeight` 10 in, the underside hangs up to `undersideDepth` 10 blocks below its vanilla bottom in flat terraces `terraceHeight` 4 blocks high at the same heights across the island (the island's ground, mirrored), and spires hang from it: one per `spireCell` 21 at `spireChance` 0.7, top radius `spireMinRadius` 3 to `spireMaxRadius` 8, `spireMinLength` 22 to `spireMaxLength` 56 long (shorter toward the rim and a patch's edge), narrowing tier by tier (`tierHeight` 3) to a one-block needle. `shelfChance` 0.65 of the spires carry shelves every `shelfEvery` 3 tiers, jutting `shelfOut` 3 past their tier (`shelfThickness` 2), so their tops are ledges with air over them. Nothing below `floor` -36. The shape's other numbers: `thicknessExponent` 0.7 (rim to plateau), `thinUndersideShare` 0.25 and `thinSpireShare` 0.45 (what a thin island still hangs), `undersideJagShare` 0.35, `fadeSpireRadiusShare` 0.6 (spire radius left where the range fades), `reachIntoIsland` 3, `shelfTaper` 0.4. The range fades in over `edgeRamp` 0.05 of patch rank from a patch's edge, takes the V1-J clearance mask (none round the Eyrie, satellites, paths, wild nests or structure sites; weaker in a domain) and replaces the V1-J keel's jags where it hangs fully; toward a patch's edge the keel's depth comes back in step (times 1 - the range's strength), so no cliff stands where the range ends. World gen and the predictions (smoke, Void Slate, tour: `TallTerrainDensity.hangingColumn`) build a column through one builder from the same quart-grid island height and corner blends. Each column is one interval plus at most three shelves, answered from a y-range check (the keels' cost). The Void Slate leaves the range End Stone from `slateGap` 2 blocks above the vanilla bottom down (pale spires under a dark core).
- Growth (`patchbiome/InvertedShelfFeature`, by the seeded life): Driftvine on the undersides (`vineQuiet` 0.003 to `vineAlive` 0.012 of underside blocks, `vineMinLength` 2 to `vineMaxLength` 9, tips aged `vineTipAgeMin` 14 to `vineTipAgeMax` 21; ripe in `berryShare` 0.3 of it at full life), End Rod lanterns on the needles' tips (`lanternQuiet` 0.1 to `lanternAlive` 0.6), rare small Shelf Crystal Buds pointing down (`crystalChance` 0.004, `mediumCrystalShare` 0.33 of them medium). The scan starts just under `floor`. Tops stay End Stone (calm: roughness as the Margin's; no rough-Wastes shears in a chunk where the range may hang, since a shear would lift the whole range with its column).
- Alive and quiet (live life, client, `client/PatchBiomeAmbience`): under the rock, glowing motes fall upward (`upfallMotes` 3 a tick at full life); where life is 0 a slow grey dust drifts up instead (`upfallDust` 1.5), within `upfallRange` 24. Fog a deeper violet-grey, faint reverse-portal motes either way.
- Spawns and sound: Wastes land for the Scutter, the Hollow and the Peeled; a few Endermen; Puffwisps drift there; tear pools as in the Wastes; the Wastes' music and ambience. In `is_end`, `is_outer_end_island` and `has_structure/end_city`.
- Tests: `InvertedShelfTest` (hangs below the vanilla bottom and never under the floor, nothing outside a patch or under small islands, flat terraces, spires narrow to a needle, shelves are ledges, density matches), `EndZonesTest` (rare patches past the rim, commoner far out, only over the zones it may take, `NONE` makes none), smoke check `Inverted Shelf (1.0.0)` (`gametest/InvertedShelfSmoke`: biome id, the columns hang as predicted within 2 blocks, deeper only by a vine, lantern or bud no longer than `vineMaxLength` + 2, vines or lanterns hang, End Stone tops). Tour: `scripts/tour.sh inv` (`client/InvertedShelfTour`: side, edge, below, low and ledge views; alive then quiet where a patch lies in a living domain's rim).

### Obsidian Wastes and Duskcap Forest (V1-I, 2026-12-17)

- Placement (`lattice/EndZones.Patches`, pure; config sections `obsidian` and `mushroom`): laid over land the rules would otherwise make End Wastes, never the Eyrie's clearing, a Margin, a Grove pocket, the Shelf or the Kelp Forest. Obsidian: patches (`obsidian.patchScale` 192 End blocks, `cover` 0.14 of the eligible Wastes) from `innerLimit` (0.65 of a domain's radius) outward, so some lie in a living domain's outer ring and most out in the quiet Wastes. Duskcap Forest (the Mushroom biome): rare patches (`mushroom.patchScale` 256, `cover` 0.035) anywhere in the Wastes; it wins where both would be. Seed 20261214: about 7% and 1.5% of the End; the nearest of each lies ~4,600 and ~2,400 End blocks from the spawn Eyrie (smoke check). `/locate biome endoverhaul:obsidian_wastes` / `endoverhaul:duskcap_forest` find them.
- Obsidian Wastes (`patchbiome/ObsidianOutcropFeature`): obsidian ground in patches (`groundShare` 0.1 of island tops; End Stone stays most), at most `outcrops` low lumps, a jagged ridge (`ridgeChance`), `shards` leaning shards and rarely (`spikeChance`) a broken spike's stump per chunk. Crying obsidian is `cryingQuiet` 0.08 of it, rising to `cryingAlive` 0.3 with the seeded life. That share stays as placed (swapping blocks that give light later would mean a light update per block); the live life shows in how hard it weeps instead. Alive: crying obsidian in the End weeps up to `weepBoost` (4x) vanilla's tears with the live life (`mixin/CryingObsidianLifeMixin`, client); faint reverse-portal motes always. Fog a darker violet-grey. Spawns: Endermen; Hollows and Peeled walk it as Wastes; Puffwisps drift over it.
- Duskcap Forest (`patchbiome/DuskcapFeature`): now and then (`giantChance` 0.12 a chunk) a giant Duskcap, a mushroom-stem stalk 15..28 high (2x2 when tall, flared at the foot, leaning up to 3 blocks) under a broad shallow violet cap (radius 5..9) with a drooping rim; up to `stalks` small Duskcaps; mycelium patches (`groundShare` 0.2). The cap is a new block, the Duskcap (`patchbiome/DuskcapBlock`, LIT state, light 11 lit): world gen grows every cap dim; `patchbiome/DuskcapGlow` then switches each whole cap cluster (joined cap blocks, a giant's cap at once) by the live life at its middle against `glowLife` (0.2) when its chunk loads in the End, and again every `glowCheckInterval` (200) ticks, at most `glowChunksPerTick` (4) chunks a tick. No random ticks, so no block-by-block flicker or long trickle of light updates, and a forest goes dim after its dragon dies. Headroom: a Duskcap only grows on tops at least `giantMaxHeight` + 5 blocks under the build limit, so its cap always fits. Alive: glowing caps drop glowing spores, white spores drift and soft light motes rise (`spores` a tick at full life). Quiet: dim caps, still air. A low lilac mist lies among the stalks either way (`mistDistance` 72, `mistDistanceQuiet` 56, gone `mistClear` 20 blocks up; `client/PatchBiomeAmbience`). Spawns: a few Endermen; Puffwisps; Scutters (as in the Wastes, also in the Obsidian Wastes). Music: both patch biomes play the Wastes' music.
- Terrain: Obsidian ground is roughened like the Wastes and Duskcap ground like the Margin (gentler), and big spires use the same roughness; this only applies where the world's End biome source actually places the patch biomes (checked at server start from the End's level stem, `EndBiomes.patches()`); a data pack whose `cluster_biomes` source leaves them out gets End Wastes terrain there too. Old worlds are out of scope: placement seams existing ones.
- Tests: `EndZonesTest` (patches only over Wastes, Obsidian never in a domain's heart, Mushroom rarer, patches coherent), `PatchBiomeGameTests` (a cap dims with no life, small and giant Duskcap shapes), smoke check (both within reach of spawn on seed 20261214, biome ids right, obsidian and Duskcaps grown, End Stone still the commoner top). Tour: `scripts/tour.sh v1i` (alive, then the domain abandoned and quiet).

## Ecology


The End has three biospheres, oldest to newest, that push against each other, and the boundaries are readable. Sphere 1, the Origin: the First, who predate everything, whose biology is dimensional and whose residue is sculk. Sphere 2, the Corruption: things that arrived and were warped, or grew from the void directly; Endermen are corrupted First, Endermites are scavengers, shulkers evolved once space had a reliable inside. Sphere 3, the Dragon Domain: dragons stabilised reality in their territories and an ecology grew for that stability, which degrades without it. Sphere 1 retreats from Sphere 3, Sphere 2 lives in both, and when a domain clears Sphere 3 collapses, Sphere 2 fills in, and over days Sphere 1 approaches the former boundary.

The ethereal rule: no ambient End creature persists. Density is computed from the registry at spawn time (domain age, active state, distance to the dragon's routes), creatures fade in when observed and out when not, and nothing is saved. This sidesteps the loaded-chunk problem that would otherwise make density-as-age meaningless, and it suits the tone. The exceptions are what players deliberately keep: leashed Grazers, tamed Drifters, tamed Vaulters, leashed or fed Puffwisps, Brewers, the First, and Chorus Crawlers living in a crafted hive.

Full entries with plates, behaviours, interaction tables and drops are in the [Bestiary of the End](../bestiary/README.md). The roster and its build status:

| Entity | Sphere | Role in one line | Status |
| --- | --- | --- | --- |
| The First | 1 | Source of First Liquid; the only sculk growers; the well is the exchange | Core |
| Void Mote | 1 | Drifting lights that mark First territory; bottleable | Core |
| The Hollow | 1 | A fading First; save it with Motes and a well, or witness it for an Echo Shard | Core |
| End Brewer | 2 (city-grown) | A living brewing stand grown in the End Cities' brewing rooms (moved from Sphere 1 on 2026-12-15); leashable | Built |
| Chorus Crawler | 2 | Reinstated 2026-12-15: hive colonies that grow chorus and stabilise it outside domains (no taming; trees stay worldgen-only) | Built |
| Void Drifter | 2 | The End's fish; the large one is the grounded player's boat; drops Drifter Fillets | Core |
| The Peeled | 2 | An Enderman unwinding toward First; brought to a well it supercharges it, and a full First steps out and joins that village (up to `peeled.villageCap`, 8; never as Elder; built 2026-12-18) | Core |
| Vaulter | 2 | Leaping mount for island tops, gaps and cliffs: a chorus inchworm that arches and snaps straight; tamed with Driftberries while you are not staring at its face | Built (T12) |
| Puffwisp | 2 | A drifting gas sac over the Wastes and Shelf: lowers gravity round it, and its lead holder falls slowly; pops into Breath Gel | Built (T20) |
| The Custodian | 2 (in Sphere 3 cities) | A First the city finished corrupting; guards the top vault; slow while watched, blinks when not | Built (2026-12-19) |
| The Onlooker | 1 | Drifting eye, common in the Wastes; an XP bank with one shared sight, covers a death, warns of threats | Built (2026-12-19) |
| Aberrant Enderman | 2 | A converted First; hunts on sight with a telegraphed blink-strike and a Darkness shriek; hunted by its kin | Core |
| Endermite | 2 | Drawn to portal use; 2–5% Eye of Ender drop closes the pearl loop; a player kill gives an Ender Pearl 20% of the time | Core |
| Breath Grazer | 3 | Filter feeder; net-positive breath; needs an active domain or a Heart | Core |
| Wyrm | 3 | Wingless lesser draconic; sheds Wyrm Scales (a scale crafts into Phantom Membrane); curls up in ground hollows; warns for a second before it fights back | Core |
| Elder Wyrm | 3 | A rare, long, pale Wyrm of old living domains and the only ridable one: slow vertical flight in breath, lands and slithers outside it; tamed with Coral Dust fed from its back in breath, steered with a Breathbloom on a Stick | Built (2026-12-18) |
| Wyrm-shadow Phantom | 3 | Weaker End phantom; spawns near Wyrms, never from insomnia; cats suppress | Committed |
| Shellless Shulker | 3 | What Destabilised shulkers become; cracked shells | Core |
| Ender Dragon (per cluster) | 3 | Patrols, perches, trails XP, sheds scales, replants posts; see The dragon | Core |
| Threshold Keeper | Overworld | Satellite miniboss construct; drops the Trial Key | Core |
| Chain Post | Feature | The grounding object; breakable; replanted by the dragon | Core |
| Dimensional Tear | Feature | Vertical slash; a First well within \~2,000 blocks; framing it does nothing (tear pockets cut 2026-12-19) | Core |
| Well Heart | Feature | Refills the well over a day; unmineable; retaliates | Committed |
| Domain Coral | Flora | Bioluminescent domain health indicator; bleaches on clearance | Committed |
| Stabilised Chorus | Flora | Directed teleport fruit; Anchoring ingredient; not heritable | Committed |
| Pinstone | Block | Veins of 3-9 in the End caves, thickest under domain islands; iron pickaxe, drops itself; nothing teleports within 6 blocks of it (`pinstone.radius`), in or out; redstone turns it off; no ore, no ingot | Built (2026-12-18) |
| Hoard Crystal | Block | Small veins in island cores (Void Slate); mined it drops only XP (8-16, +3 per Fortune level), Silk Touch keeps it; made by pouring about ten levels into End Stone (crouch-use, empty hand). Its shards are drawn at full light (an emissive overlay in the block model; the block itself gives light 3, `hoardCrystalLight`) so they read as XP, not moss, in the End's dim light; Steeped End Stone's glints are drawn brighter at each of its three stages. A slow XP battery (gameplay audit C, 2026-12-19, `shelfHome`): set touching a placed Drift Crystal or a Lift Pad, it feeds the store `batteryXp` (30) whenever the store is under `batteryLowXp` (10), checked every `batteryTicks` (200), `batteryCharges` (4) times, then turns back to End Stone (block state `drawn`; Silk Touch keeps it via `copy_state`; mined part spent it gives its share of the XP). Hoard-fed XP is used first and never spills when the pad or crystal is broken, so a natural vein can't be turned into orbs; Jade shows the charges left. Game tests `aHoardCrystalFeedsAPlacedDriftCrystalWhenItRunsLowAndItsXpNeverSpills`, `aHoardCrystalUnderALiftPadFeedsItAndThePadSpillsOnlyPlayerXp`, `aPartSpentHoardCrystalKeepsItsChargeUnderSilkTouchAndMinesForItsShare` | Built (2026-12-18; glow from the client pass the same day; battery 2026-12-19) |

Rowen's reworked maybes of 2026-12-15 are all built now: the Vaulter on 2026-12-16; Pinstone, the Peeled's First and the Elder Wyrm on 2026-12-18; the Custodian and the Onlooker on 2026-12-19. Their full designs are in [The maybes, reworked](19-maybes-reworked.md).

Vanilla synergies worth keeping: frogs eat small Void Drifters for a Void Froglight (built 2026-12-19, see Small life below); a large Drifter is ridden like a horse (sprint, and a charged breach that clears about a hundred blocks, up from the low sea onto the islands, and throws its rider ashore when it comes down over land), and Chorus Fruit on a Stick urges it on like a strider; Brewers lead-link like llamas; tamed cats suppress Wyrm-shadows. (An Echo Shard making a Warden hesitate was cut on 2026-12-19: never built.) The Void Shard is cut along with its prismarine conversion: Drifters drop only fillets, and nothing in the End needs another loose material. Large amethyst-cored chorus trees are seeded by worldgen in Chorus Groves and harvest like a geode.

### Built (2026-12-17, feature audit B: drops and the End Furnace)

- Void Drifter: drops a Drifter Fillet (raw cod's food), one from a small Drifter and one or two from a large one, plus Looting, cooked if it died burning. Fillets cook in a furnace, smoker or campfire into a Cooked Drifter Fillet (cooked salmon's food); both are `c:foods` (raw and cooked fish). They are left out of vanilla's cat and ocelot food tags for now.
- Chorus Moth: drops Moth Dust now and then (0-1, plus Looting). Moth Dust is a bone meal for chorus only: a chorus flower of any type grows one step (vanilla and Unstable flowers as a random tick grows them, the moth's own step; a Stabilised flower one step of its shape, or a picked bud ripens), and Breath Moss and Grove Sprouts take it as they take bone meal. On anything else it does nothing and is kept.
- Endermite: a player kill drops an Ender Pearl at `endermites.pearlChance` (0.2; global loot modifier `endoverhaul:endermite_pearl`), on top of the rare Eye of Ender.
- End Furnace: no longer only a furnace in an End Stone look. Chorus fuels (item tag `endoverhaul:chorus_fuel`: the litters, Chorus Bales, chorus wood, planks and their family, Popped Chorus Fruit) burn `materials.endFurnaceChorusBurn` (2.0) times as long, and End foods and End stone (tag `endoverhaul:end_furnace_fast`: Grazer Flank, Drifter Fillet, chorus fruit, End Cobblestone, Cobbled Void Slate, End Stone Bricks) cook in `materials.endFurnaceFastCook` (0.5) of the time.

### Built (2026-12-16, overnight build)

- Breath Grazer (T10): cruises 10-18 blocks up and swoops onto Breathblooms and chorus flowers to graze; breeds on a Breathbloom; violet, lavender and rare rose-gold colours (more rose-gold near the Roost, mostly lavender on the Margin); each orb has its own hitbox. Its bulbs give Breath Gel (T9), never Dragon's Breath, which comes only from the dragon (the 2026-12-17 audit's gel-to-breath recipe was taken back out on 2026-12-18). Grazer Flank is its meat.
- Wyrm (T10, T9): idles, rests curled in one- or two-block ground hollows, swoops; struck, it gives a one-second warning, then bites for a while. Sheds and drops Wyrm Scales and bones instead of Phantom Membrane. The Wyrm Shadow still drops membrane now and then. Wyrm Eggs (laid by two Wyrms in a large chorus crown of an old domain) that a player moves with Silk Touch and sets down are tended (block state `tended`): they hatch only in the End inside a living domain or a Heart's zone, like any egg, but their hatchlings are **tended Wyrms** (`tendedWyrms`, 2026-12-19 gameplay audit ticket B): kept for good (persistent, so a dead domain never takes them), homed on the egg's spot for life, drifting within `tendedWyrms.homeRange` (12) of it when grown and never off after breath (a grown one led on a lead and let go takes that spot as its new home); they never burst at players and never nest. They shed Wyrm Scales there while nourished at `tendedWyrms.shedShare` (0.5) of a wild Wyrm's interval, and a grown one fed Breath Gel sheds one at once, at most once in `tendedWyrms.gelShedCooldownTicks` (6000). Laid hatchlings still grow up into ethereal wild Wyrms. Game tests `anEggSetDownByHandHatchesTendedWyrmsThatStay`, `aTendedWyrmShedsAScaleForBreathGel`.
- Tear Frog and Chorus Crawler (T11): the frog is remodelled with glowing sacs and eats Endermites (experience only). Crawlers walk and climb, phasing only over gaps or when fleeing; they chew a chorus block for six seconds and weave the lowest block of their hive's plant into Stabilised Chorus over twenty seconds. Only Crawlers of a crafted hive stabilise; wild nests, now also in pith-tree trunks, only speed growth.
- Vaulter (T12): the Looper. Hold jump to arch and charge (spine nubs light), a full charge leaps five jumps high and glides about 20 blocks; no fall damage. Drops Husk Segments (four make a Chorus Bale).
- Every other creature (T13a) has idle variations and active states; wild Brewers turn up in the Grove.
- Mounts (T17): the Chorus Saddle (optional by default) makes a Drifter or Vaulter handle better; the Tether Lead holds across blinks and pulls Drifters and Grazers after you; a Brewer's Cage carries a Brewer and lets you use it through the bars.
- Puffwisp (T20): Claude's balloon mob. Floating for everything round it and Floating II for whoever holds its lead; a pulse lifts small creatures; breeds on Breath Gel.

### Uses for one-use items (audit 2026-12-17, ticket A)

- Coral Dust on bleached Domain Coral, a bleached fan or wall fan wakes it at once, only where living coral could live (`DomainCoralBlock.fed`: an active domain or a placed Heart's zone); one dust a use. Elsewhere nothing happens and the action bar says why.
- Shelf Crystal: four round a Breath Gel craft a Drift Crystal; it stands in for amethyst shards in a spyglass, tinted glass (two), a calibrated sculk sensor and the Amethyst Spyglass (`*_from_shelf_crystal`).
- Duskcap Stew (`endoverhaul:duskcap_stew`): Duskcap, Chorus Fruit and a bowl, shapeless; 6 hunger and 7.2 saturation like mushroom stew, `dishes.duskcapStewNightVisionSeconds` (30) of Night Vision; stacks to 1, gives the bowl back; in `c:foods` and `c:foods/soup`.
- Popped Chorus Fruit is furnace fuel, `chorusWood.poppedChorusBurnTicks` (100, a stick).
- Tests: `CoralGameTests.coralDustWakesBleachedCoralOnlyWhereItCanLive`, `EndDishesGameTests.duskcapStewFeedsAndGivesNightVision`, `AuditUsesGameTests` (recipes, the fuel, a placed Relay mines and a generated one does not), `FirstGameTests.aTrinketCarrierIsGreetedMoreKindly`, `AnchorGameTests.sealedFirstLiquidChargesAnAnchorFullyOrUnseals`.

### Small life pulls its weight (gameplay audit 2026-12-19, ticket D)

Every number below is in the STARTUP config section `smallLife` (`config/SmallLifeConfig`).

- Scutter, fed: Chorus Fruit from a player's hand feeds a grown Scutter for `scutterFedTicks` (6000, five minutes). Fed, it stops shying from players, noses the ground about once in `scutterFedForageInterval` (40) ticks, and digs up `scutterDigsPerMeal` (2) finds at least `scutterDigCooldown` (600) ticks apart, sniffer-style: on End Stone ground (block tag `endoverhaul:scutter_digs_in`) loot table `gameplay/scutter_forage` (Popped Chorus Fruit, Pebbled Loam, a Small Shelf Crystal Bud, now and then an Ender Pearl, rarely a Pinstone); on Breath Moss, Ashen Moss or its carpet (`endoverhaul:scutter_moss`) `gameplay/scutter_forage_moss` (Driftberries, Tendril Pods, a Duskcap, Breath Gel, Fen Ash). Any find is instead an Architectural Fragment at `scutterFragmentChance` (0.02), the first renewable Fragment, kept low and a config value so a pen of fed Scutters can't flood the Fragment recipes; refeeding does not skip `scutterDigCooldown`. A fed Scutter that has dug up its meal takes another fruit even on its breeding cooldown; one with finds left takes none. A wild one turns something up at `scutterWildDigChance` (0.005) of its forages. Feeding still breeds it as before.
- Void Froglight lures Void Motes: a mote within `froglightLureRange` (8) of a Void Froglight drifts to it, hangs about its light and fades at `froglightFadeShare` (0.25) of its usual rate; in the End up to `froglightMoteCap` (2) motes gather by a froglight (point of interest `endoverhaul:void_froglight`) as they do by a Void Well. A froglight pond at an End base is a mote lure for the Wayfinder, anchors and Hollow rescues. Perched, swarm and released motes go their own way.
- Frogs eat small Void Drifters (`FrogCanEatMixin`, `frogsEatSmallDrifters`): a small or baby Drifter that is not named, leashed, ridden or from a bucket is frog food; the tongue swallows it whole and it leaves a Void Froglight in the frog's colour (pale for a vanilla frog), as a small Tear Cube does.
- Tear Frog: an Endermite it eats leaves an Ender Pearl at `tearFrogMitePearlChance` (0.25) besides its experience, so frogs kept by a Rift Gate keep its mites down and pay for it.
- Tear Cube: a glass bottle used on a tiny cube catches it as a Bottle of Void Tears (`tearCubeBottling`), in any dimension: the way to carry tears out of the End.
- Ingestor seeds (`#endoverhaul:ingestor_seeds`) gain Moth Dust, Wyrm Scale, Breath Gel, Tendril Pods, Driftberries and Husk Segment, so every small mob's drop can be cultivated.
- Fen Ash: four Fen Ash and a Breath Gel craft two Breath Moss (`breath_moss_from_fen_ash`), Ashen Moss and a Breath Gel craft one (`breath_moss_from_ashen_moss`), and one Fen Ash crafts Light Gray Dye: a dead fen is the stuff of a live one.
- Doc claims settled the same day: the Grazer is not bottled for breath and drops no breath (gel only, the 2026-12-18 decision); the Echo Shard and Warden hesitation is cut; the Threshold Keeper has no Eye of Ender stagger or Eye drop (the Eye in its head is the Trial Key); two Cracked Shells make a Shulker Shell, never a small container. All corrected in the bestiary.
- Tests: `SmallLifeGameTests` (fed Scutter's meal and refill, the moss haul, frogs and small Drifters, the mite pearl, bottling a tiny cube, the froglight lure and gathering, the Ingestor seeds and Fen Ash recipes); `FrogCrawlerGameTests` now allows a pearl from an eaten mite.

### Aberrants hunt (combat audit 2, 2026-12-20, ticket E)

Every Aberrant number is in the STARTUP config section `aberrant` (`config/AberrantConfig`); the rules are pure (`aberrant.AberrantRules`, unit tested), the moves live in `aberrant.Aberrant` and `aberrant.AberrantBlinkGoal`.

- Hunts on sight (`huntBySight`): a player it sees within `sightRange` (16) is enough; it needs no stare. Creative and spectator players are left alone, as monsters leave them.
- Telegraphed blink-strike (`blinkStrike`): with a hunted player `blinkMinRange` (3.5) to `blinkMaxRange` (14) away and in sight, it marks a clear spot `blinkBehind` (1.4) blocks behind them (else turned round them, in front last) with a column of reverse-portal motes and its scream there, crouches with its arms swept back and its head shaking, and holds still for `blinkWindup` (14) ticks. Then it blinks onto the mark and swings for `blinkDamageScale` (1.0) of its hit. A player more than `blinkReach` (2.8) from the mark has dodged: it hits nothing and stands dazed (head lolling, sparks over it) for `dazeTicks` (30), taking `dazeDamageScale` (1.5) times the damage and unable to teleport away from blows. At most one blink every `blinkCooldown` (100) ticks, the first `firstBlinkDelay` (20) after it starts hunting. The blink fires NeoForge's ender teleport event, so a Pinstone field holds it.
- Shriek (`shriek`): every `shriekCooldown` (300) ticks of a hunt, with a player within `shriekRadius` (8) that it would darken, it throws its head back, spreads its arms and wails, rising in pitch, for `shriekWindup` (30) ticks, then shrieks (shrieker rings, sculk souls): Darkness for `shriekTicks` (60) on every player in the radius. A player holding an Echo Shard in either hand (the First's mourning token, which a laid-to-rest Aberrant drops) is spared (`echoShardWards`).
- Peaceful (`keepOnPeaceful`): a persistent Aberrant (every converted First) is no longer deleted on Peaceful; it stands harmless there (no hunt, no blink, no shriek). A summoned one goes as monsters do.
- Sounds: `entity.aberrant.wail` (a low Enderman stare), `entity.aberrant.shriek` (a sculk shrieker), `entity.aberrant.blink` (a low teleport), each with a subtitle.
- Jade: an Aberrant's line names its mood (hunts on sight / marking: step aside / dazed / about to shriek); a Wyrm Shadow's reads "Cast by a fed Wyrm. Cats keep them off".
- Wastes pressure, config only: the Peeled's `peeled.spawnChance` outside domains 0.08 → 0.12, and the Tear Cube `tearPond.cubeCap` 2 → 3.
- Tests: `AberrantRulesTest` (the mark's bearing, the dodge, range, daze damage, cooldowns, the rising wail); `AberrantGameTests` (hunts without a stare, a still player is struck on the mark, a dodge leaves it dazed and taking 1.5x, the shriek darkens a bare-handed player but not one holding an Echo Shard, a hunting Aberrant blinks on its own, a persistent Aberrant stays on Peaceful). Tour stops `anim-aberrant-*`.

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
| The dragon egg, End crystals | Trophy and compass; the crystals heal the dragon, and each heal spills XP around its pillar |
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
| Satellite structures | Threshold Strongholds (pillager camp) | The Threshold Keeper moved to the End's dungeons |
| Cluster map | Cluster Chart | |
| First transit dimension | The Lattice | |
| First transit structure | Lattice Gate (cut 2026-12-19; its stones are the arrival court) | Was First Hub |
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
| JADE | Shows the pickaxe requirement on portals and the Brewer's potion; Steeped End Stone shows the XP it holds of the 160 it needs, a Hoard Crystal what mining it gives and its battery charges left, a Shelf bud in a placed field whether it grows or waits for XP; the End Furnace is a furnace to it; no conflict |
| Entity Texture Features (and EMF) | Optional, client. A bundled pack (on by default with ETF, not offered without it; `scripts/etf-pack.py`) gives every creature random variants: pale, deep (darker, toward the End's dusk violet) and mottled (soft blotches), leaning on the biome a mob is first seen in where it lives in several (Shelf pale, Obsidian Wastes and Kelp Forest deep); Grazer coats and Tear Frog colours keep their hue (mottled and dusk only), bosses keep one look. Glow follows the variant: a GeckoLib glowmask varies in step with its body; other mobs get ETF `_e` emissive layers, which ETF draws only on vanilla models, so `compat/EtfGlowLayer` draws them on our GeckoLib mobs through ETF's API. Domain health can't steer a variant (ETF sees only client-side state). EMF needs nothing. JUnit `EtfPackCoverageTest` fails on a mob texture without variants. `-PwithEtf` for dev runs |
| Field Guide | Optional: a written entry for every End creature (lang `fieldguide.entity.endoverhaul.<id>.description`), with its End biomes, what it gives beyond its loot table, its variants (Grazer colours, Tear Frog colours, First roles) and alignment; the Amethyst Spyglass scans. Data only |
| Quark | Paranoia complements the Wastes, do not duplicate; check Ender Watcher's niche before finalising Enderman changes; End Blossom present by default; Quark frogs are the Froglight source |
| Quark Oddities | Totem of Holding: no conflict now that the Tether is a normal item. Matrix Enchanting: altars and Void Enchantments go one above its ceiling |
| Aileron | Chain Post range tuned against its flight ceiling, not vanilla's |
| Enderman Overhaul | Optional (2.0.3 for NeoForge 1.21.1; no compile dependency). Its End variants (`end_enderman`, `end_islands_enderman`) spawn by our biomes: more End Endermen in living Chorus Groves, no End Islands hunters round the First's wells or over the kelp sea (biome modifiers under `neoforge:mod_loaded`). Their natural spawns lean to living domains (config `endermen.endermanOverhaul.quietSpawnShare` kept where nothing lives). Its always-hostile End variants keep our stare rule inside living domains, and none of its Endermen turn on the First. Being Endermen, the stare threshold and the dragon head already apply to every variant |
| Metal Bundles | An empty Leather Bundle (or vanilla Bundle) crafts with an Echo Shard and a First fragment into the Ender Bundle, the recipe this doc first meant; filled bundles are refused so nothing inside is lost. Its click handling leaves the Ender Bundle alone |
| Spelunkery | Its chisel and blast miner spare the End's set pieces; its grindstone polishes Void Slate, wears End Stone into Worn End Stone and End Cobblestone (and its stairs and slab) smooth into End Stone; Steeped End Stone counts as End base stone; Hoard Crystal is left alone (its chisel takes it as Silk Touch would); salt burns Tear Cubes and Shellless; Breath Gel makes glowsticks. Nothing of it generates in the End |
| Farmer's Delight | Optional. End dishes (Grazer Stew and Driftberry Jelly from its Cooking Pot, Seared Grazer Flank, the Breath-Glazed Grazer feast) carry its Comfort and Nourishment; Grazer meat, Driftberries and Tendril Pods join its ingredient tags; chorus wood and Breathblooms go on its cutting board. Without it the dishes are crafted and give no Farmer's Delight effects |
| Scout | Navigation overlap review; the sky and the Drifting Eye are distinct enough to coexist |
| Supplementaries | Signposts label portal destinations; jars and pedestals may display First Liquid |
| Death and inventory mods | No priority rules needed; recall handles loss |
| Creature, biome, tech mods | Check overlap with the First, Drifters and Endermen variants; biome mods join the domain registry by tag; tech mods may answer the End's economic identity |
| Any mod adding elytra | Loot-table check in the compatibility pass |
| Dungeons and Taverns | Its End Castle, End Lighthouse and End Ship never place in our End (overridden to no biomes; their advancements removed). Overworld and Nether structures untouched; it leaves strongholds alone, so Eyes of Ender still find the Threshold Strongholds. Checked 2026-12-18 against 4.4.4, still its latest for NeoForge 1.21.1: the three End ids match. Its shrines keep clear of `minecraft:strongholds` (our cluster-centre strongholds) but not of the Threshold Strongholds; where one of its Overworld structures overlaps one, ours is placed last (`top_layer_modification`) and carves its rooms and portal room through, so the stronghold always works. Our other 1.0.0 structures are End-only |
| C2ME (Concurrent Chunk Management Engine) | Optional (both sides: singleplayer generates on the client); a hard requirement of the pack. Our world gen runs on its parallel workers with every C2ME module at its default (parallel chunk system, density function compiler, threaded world gen, enforced safe world random access): it reads only the seed's lattice, STARTUP config and immutable snapshots (the domain registry's world-gen view), never a level, and its caches are concurrent or per thread. Nothing to configure for us. Dev check: `./gradlew runSmokeTest -PwithC2me` (build order, C2ME) |
| Iris (and Sodium) | Optional, client. Looked up by reflection (`client/DeckMesh.shaderPackInUse`, Iris's `IrisApi.isShaderPackInUse`), so nothing needs it installed. With Iris but no shader pack nothing changes. With a pack, everything drawn with vanilla's programs inside the pack's pipeline goes through the pack's own gbuffers programs, lit by a lightmap and fogged by the pack's fog: the storm and breath deck, the void sea's shade and the dome's edge (see-through, unlit, drawn at the translucent stage) came out fogged into the pack's sky or washed pale. So under a pack they skip that stage and are drawn again at NeoForge's `AFTER_LEVEL`, which comes after Iris's final pass, onto the finished frame, against the world's depth (Iris draws into the main target's own depth texture), with the translucent stage's matrices and fog (`client/PackPass`, `shaderPackPostEffects` true): the deck and the void sea look as without a pack (the dome's edge goes the same way but was not judged on its own in the shots). The void sea's shade then fades out with distance instead of into vanilla's dark fog, so its edge meets the pack's sky without a black rim. First-sight's violet grade and its gate lines draw at `AFTER_LEVEL` too, so they run as without a pack; with `shaderPackPostEffects` false the old fallback stands (fog tinted violet, `firstSight.fallbackFogTint` 0.6, a violet wash under the HUD, `firstSight.fallbackWash` 0.35; the deck drawn straight over the world inside the pipeline). Iris turns the Clouds option to Off for any pack with clouds of its own (`Options.getCloudsType`): the deck follows the player's own Clouds setting instead (it had vanished under every real pack for that alone). Checked 2026-12-19 under Xvfb (llvmpipe, OpenGL 4.5, 12 chunks, each pack at its default settings) with Iris 1.8.14-beta.1 and Sodium 0.8.13 and three real packs, Complementary Reimagined r5.10.1, BSL v10.1.9 and MakeUp Ultra Fast 9.6b (the `pk` tour stops plus breath, storm, sight, weather, rough and dome): End terrain, the deck from below, above, inside, outside and at its wall, First-sight's grade and lines, the GeckoLib glowmasks and eyes layers (Puffwisp, Seam Crawler, Tear Frog, Vaulter, Shellward, Chorus Crawler, Tear Cube, End Brewer, prey), the Void Mote's emissive body, the Hoard Crystal's glowing flecks, End Rods, Ember Fall and Mote Swarm motes, dragon breath, the End sky and the void sea all draw. Left to the pack by design: its own End sky, fog colour and fog distance (Complementary's End fog washes far terrain pale lavender; BSL's End is grey with shadows), bloom on bright particles (Swarm motes glow large under Complementary), MakeUp's teal night-vision tint. Not checked: Entity Texture Features' glow layer under a pack (it draws with the same eyes render type as the Vaulter's layer, which works), the Overworld sky's lattice lights under a pack, Oculus, real GPUs. `-PwithIris` puts Iris and Sodium in `runClient`/`runTourClient` only (refused with any other task); `TOUR_GRADLE_ARGS='-PwithIris -PtourHeap=3g' scripts/tour.sh pk,storm,sight`; a pack goes in `run-tour/shaderpacks/` (packs are never committed; `scripts/iris-test-pack` is a minimal one) and `run-tour/config/iris.properties` (`shaderPack=`, `enableShaders=true`) |

### Server presets

One config switch picks a preset; every value in it can still be set by hand.

| Setting | Private (default) | Public |
| --- | --- | --- |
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
| 3 | Void tears: ocean below Y −40, pools, touch transports, bottle, drink returns to spawn | 2 | Fall in at End (8000, 8000), surface at Overworld (1000, 1000) |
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
| 15 | Pre-placed satellite-to-Eyrie pairs, chained state, key unlock | 8, 11 | Key on the satellite half lights its Eyrie partner; since w3-portals the chain holds only the Eyrie side (a keyless player crosses satellite to Eyrie) |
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
| 29 | Lattice dimension (fixed position, virtual travel, skybox, the Eye); the gates were cut 2026-12-19 and the Sealed First Liquid opens it | 1 | Cross 200,000 End blocks with no chunk loading |
| 30 | Drifting Ender Eye | 26, 29 | Drifts toward the nearest First well (Lattice Gates cut 2026-12-19) |
| 31 | The First: stretch-phase, voice, well offerings, sculk trail | — | Throw a nether star in the well and something happens |
| 32 | First village, Void Well, Well Heart, First Liquid | 31 | Bottle from the cloud without draining the well |
| 33 | Potion of Spatial Anchoring, real recipe | 18, 32 | Lattice to 200,000, drink, arrive at Overworld 200,000 |
| 34 | End Respawn Anchor | 32 | Die charged, items at the anchor |
| 35 | Dead Lattice: Ancient City side frames, dead dimension, Echo Shard tuning (built last in M5) | 11, 29 | A private void room per tuned pair |
| M6 | Ecology and biomes |  |  |
| 36 | Biome layer (distance rule, Wastes, Chorus Grove, First Margin, Void Kelp Forest); core creatures (Drifter first, then Grazers, Wyrms, Endermites); Domain Coral; Stabilised Chorus | 1, 8, 18 | Biome follows distance; every core loop renewable without a kill |
| 37 | Deferred creatures, one gravity biome, Brewer, Bundle; original sound and music pass; compatibility pass; balance config | all | Eyes-closed zone test passes; balance numbers confirmed in playtest |

### C2ME

C2ME (Concurrent Chunk Management Engine, the NeoForge port, mod id `c2me`) is a hard requirement of the pack, and an optional dependency in our mods.toml (both sides). World gen must stay thread safe and must not touch `ServerLevel` during noise or feature generation (CLAUDE.md):

- Density functions, the biome source and features read only the seed's lattice (`EndLattice`, one volatile reference for the running world, read once per call), STARTUP config and immutable snapshots such as `DomainRegistry.viewOf`. Shared caches are `ConcurrentHashMap`s whose fill never writes the same map; per-chunk memos are per thread and keyed by chunk and by a generation that clearing the caches bumps (at server start and stop: worker threads outlive a world, and the next one may share its seed but not its biome source). RNG is per call from seeds.
- Structure pieces built in code (`BuildPiece`) hold their level and clip in thread-locals only while a piece builds, and clear them after, so a worker thread never keeps a `WorldGenRegion` alive.
- Checks: `ConcurrentGenTest` (JUnit) asks the terrain density functions and biome zones from 12 threads on cold caches and compares them bit for bit with one thread. `./gradlew runSmokeTest -PwithC2me` runs the smoke test with C2ME 0.4.0-alpha.0.124 loaded at its default config (every module on, safe world random access enforced); it passed 83/83 on seeds 20261214 and 77 with no world-gen exceptions. C2ME writes its config to `run-smoke/config/c2me.toml` on the first run. Its `natives_math` module needs Java 25 and switches itself off on Java 21, harmlessly.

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

### Built (2026-12-15 polish pass)

- Every creature has its own sound events and subtitles (`endoverhaul:entity.<mob>.*`), each a re-pitched vanilla sound (one sound per event, so a pack can replace it; mobs with their own voice pitch keep it unchanged): Tear Frog, Tear Cube (and its merge), the Lith (drift, dock, cast off, crack, crumble), Breath Grazer, Wyrm (shed, spit), Wyrm-shadow, The First (voice, arrival), Hollow, Peeled, Aberrant, Threshold Keeper, Void Mote (a faint chime), Shellless Shulker, End Brewer, Void Drifter (call, leap, splash), Chorus Crawler (chitter, phase hop), Seam Crawler (click, step, the drop onto prey).
- Rift Gate place, Tether recall (reel-in snap) and a Tether going dull have their own events.
- Goat horns in End air echo twice through the void, lower and quieter (`sound.hornEcho`).
- Chorus wood uses bamboo's hollow knock.
- Music: the domain theme (low strings), the Wastes piano and the fight track are first-pass tracks synthesized from code (`scripts/music-synth.py`), not recordings. They play by zone through `client/EndMusic`; a cleared domain and the First's margin are silent (the music timer keeps running there, so leaving doesn't start a track at once), and a domain or Wastes track plays out when you leave its zone; `sound.endMusic` off gives vanilla's End music. Replace the three files in `assets/endoverhaul/sounds/music/` (or ship a resource pack) when real tracks exist.
- Music disc "Lattice" (audit F, 2026-12-18): `endoverhaul:music_disc_lattice`, a rare disc playing the jukebox song `endoverhaul:lattice` ("End Overhaul - Lattice", 157 s, comparator 12). Synthesized like the zone tracks (`scripts/music-synth.py <dir> lattice`: cold E-minor string pad, glass chimes, a low breath pulse), written mono so the jukebox places it in the world (`assets/endoverhaul/sounds/records/lattice.ogg`). Found in the Keeper dungeon vault (8%) and the Eyrie Vault (12%); in `#c:music_discs`. Texture: vanilla disc 13 recoloured (`scripts/audit-f-music-disc-texture.py`).

### Built (2026-12-16, T19)

- The overnight build's blocks have sound types of their own (`ModSounds.blockSet`, five events each, re-pitched vanilla): Void Slate (deepslate, lower), Chorus Loam, Scorched End Stone, Breath Gel Block, Lift Pad, Pith Joint, Driftvine, Mote Light, Brewer's Cage, Scale Pile, chorus litter, unstable chorus. The Ingestor has its own voice; the Chorus Crawler its own step.
- Each zone has its own mood sound, the Margin, Shelf and Kelp Forest a low bed, richer additions and a few ambient particles; the Wastes stay near silent. The Enhanced Grove adds far dragon sounds and a crystal hum, played by the server (`sound/EyrieAmbience`).
- Weather: a storm bed with far rumbles, the Hush's muffled onset, Ember Fall's crackle, a Mote Swarm's chimes (`client/WeatherSounds`, `sound.weatherSounds`).
- `scripts/t19-sounds.py` writes these into sounds.json and lang, checking every vanilla event it names.
- The creatures of the overnight build have their own events and subtitles too: the Vaulter (ambient, step, leap, land, eat, refuse, and a rising chime as each spine nub lights), the Puffwisp (breeze air, a pulse, a puffer-fish pop), the Ingestor and the Chorus Crawler's step; the T22a sweep checks every registered sound has a subtitle and every subtitle a lang line.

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


Nothing in the design is open. The last open items (young dragons, First-sight and the violet grade, the rare enchants, the End Crystal, Ribbon edges, domain biomes, dragon variants) were settled on 2026-12-18/19 in [Open questions settled, Dec 18](#open-questions-settled-dec-18). Each former question and its answer:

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
| End Respawn Anchor recipe | Recovery Compass, four Echo Shards, four Crying Obsidian (the Creaking Heart is not in 1.21.1) |
| Large chorus trees | Worldgen-seeded in Chorus Groves; the reinstated Chorus Crawler does not plant them |
| Gravity biomes | Bounded field volumes saved with the island group; still deferred past 1.0 |
| Sound design | See [Sound and music](16-sound.md) |
| Naming | Rift Gate (Anchor and Tether halves), Lattice Gate (cut 2026-12-19), the Dead Lattice; Still Reaches cut |
| Proposed mechanics (heal-spill XP, breath storm, post replanting, Threshold Keeper) | All accepted |
| Crystal tempering | Cut on 2026-12-15: bad to play; Void Enchantments and Overcharge cover it |
| The maybes (First-sight, a young First, the Vaulter, an End ore, the Custodian, the Onlooker) | Settled on 2026-12-15; see [The maybes, reworked](19-maybes-reworked.md) |
| Dragon entity | The vanilla dragon is cut; each cluster has a new dragon entity on the vanilla model |
| Items and text | Mod items may carry a one-line tooltip saying what they do; nothing the mod adds ever opens a screen |
| Existing worlds | Out of scope; new worlds only |
| Teaching without text | Ruin murals, item tooltips and advancements |
| Public servers | Private and public presets (see [Naming and compatibility](14-naming-and-compatibility.md)) |
| Performance | A budget per system (see [Scale and geometry](02-scale-and-geometry.md)) |
| Art | Vanilla-derived until M3, original art per milestone after |
| The Sift | See [The Sift](17-the-sift.md) |

Settled before this and not reopened: 8× scale; key lights one link and the kill lights all; the Homing Tether; grounding from Chain Posts; the domain registry over biome tags; the Heart as the resummon key, not consumed; the egg as trophy and compass; Lattice travel without moving the player; offerings into the well instead of inventory pull; No-GUI; splash and lingering dimensional potions; the void-tear ocean everywhere; the ethereal ecology rule.

## The maybes, reworked


Everything on this page started as design only. Rowen (2026-12-15): "Don't start on ideas only." Since then the Vaulter (2026-12-16), the Inverted Shelf (1.0.0), and on 2026-12-18 at Rowen's word Pinstone, the Peeled's First and the Elder Wyrm, and on 2026-12-19 the Onlooker, the Custodian and First-sight with the violet grade, have been built; each is marked Built below. The rest is still design only. Where a section replaces an earlier proposal in [the ecosystem writeup](../research/end-ecosystem-blocks-v2-2026-12-15.md), this page wins.

| Idea | Verdict | Where it stands now |
| --- | --- | --- |
| Crystal tempering | Cut | Removed from the plan. See below |
| First-sight and the violet grade | Built (2026-12-19) | A spyglass enchant the First gift you: violet view and lines from gates to their pairs ([Open questions settled, Dec 18](#open-questions-settled-dec-18), built as in [The portal network](#the-portal-network)). The notes below are the earlier state |
| A young First from a Peeled | Changed, built (2026-12-18) | A Peeled led into a Void Well comes out a full First |
| The Vaulter (leaping mount) | Brought back, redesigned | A chorus inchworm that arches and snaps straight (Rowen, 2026-12-16: "Maybe F") |
| An End ore | No ore, no gear tier; Pinstone built (2026-12-18) | Pinstone: a rock you mine and use as it is. Since 2026-12-18 also Hoard Crystal, mined for XP only (Rowen: a reason to mine, no gear tier, no pile of new items) |
| The Custodian | Reworked, built (2026-12-19) | A creature: a First the city finished corrupting |
| The Onlooker | Fleshed out, built (2026-12-19) | Common in the Wastes, and an XP bank that covers your death |
| The Elder Wyrm | Unchanged, built (2026-12-18) | As the ecosystem writeup proposed: a rare ridable Wyrm for slow vertical flight in living domains. See below |
| The Inverted Shelf | Built (1.0.0) | Mocked up three ways, the hanging range picked and built ([Biomes](11-biomes.md)) |
| The Breath Fen | Built (2026-12-19) | docs/20: one biome anywhere, alive or extremely dead by the live life ([Biomes](11-biomes.md)) |

### Cut: crystal tempering

The idea was a cradle on each pillar top: put an item in it, hurt the dragon, and the healing beam raises one enchantment a level above max while the crystal shatters. Rowen: the idea is interesting, but as gameplay it would be bad. It asks a player to park their best item on top of a pillar in the middle of a fight and then hurt a dragon on purpose, and it rewards them with something the plan already hands out twice.

Nothing takes its place, because nothing needs to:

- One level above max comes from Void Enchantments and the city altars ([End Cities, loot and storage](10-end-cities-loot-storage.md)).
- Repeatable power past max comes from Overcharge at spent Void Altars.
- Crystals still heal the dragon, and each heal still spills XP around its pillar ([The dragon](05-the-dragon.md)). That is the living dragon's crystal service on its own.

Tempering was never built, so there is no code to remove.

### A Peeled led into a Void Well becomes a First

_Built (2026-12-18)_

The Peeled is an Enderman unwinding back toward what it used to be. The well finishes the job.

- **What happens:** lead a Peeled to a village's Void Well as today. The First gather and turn to watch, it steps in, and a moment later a First steps out: full grown, with nothing young or unsteady about it. It joins that village for good.
- **Every time, not a chance.** The earlier option was a young First about one time in four. Rowen's call is a full First, and a rule that always holds is easier to learn than a roll.
- **The supercharge stays.** The well still overflows for its five minutes, as built. The supercharge is what the player gets; the new First is what the End gets.
- **Roles:** the new First takes its role the way any new villager does (the built order: Wellkeeper first, then the role pool, then repeats), and looks the part. One exception: a First that arrives this way never rolls for Elder, so leading Peeled in is not a way to farm generous offerings.
- **A village has a ceiling:** eight First (`peeled.villageCap`). At the ceiling the Peeled still steps in and the well still supercharges, but nothing steps out. Villages generate with two to five, so every village has room for at least three. The ceiling is for Peeled only: a restored Hollow is always taken in, as built.
- **Why it matters:** a village could already grow by one when a player restored a Hollow at its well. This is the second way, and the one a player can go looking for: a village that lost members to a hunt or a careless player can be rebuilt, slowly, one Peeled at a time.
- **Unchanged:** a Peeled only steps into a well whose village still has First in it. An empty village stays empty.
- **As built (2026-12-18):** `Peeled.stepIn` supercharges the well and tells its Heart a First is coming (`WellHeartBlockEntity.peeledSteppedIn`). `peeled.stepOutTicks` (40) later the First rises out of a free well block (else open ground beside the well) with the First's arrival animation and the well's portal sound and light, is given the village's next role with the Elder chance set to nothing, and joins through the same `join` a restored Hollow uses: counted in the village's number, kept as a member, never despawned. The ceiling counts the village's number, its living members and any First still to step out; it is checked when the Peeled steps in and again when the First steps out. A First still to come is saved with the Heart; if the well's chunk loads before its First do, it waits for them rather than taking the village for empty. A village that has gone quiet or lost all its First takes no Peeled, as before. Game tests: `PeeledGameTests` (a First steps out and joins, never Elder, the cap, an empty village).

### The Peeled beyond the Wastes, and their stare (2026-12-18, Rowen)

- **Overworld:** a natural Overworld Enderman spawn is a Peeled instead `peeled.overworldChance` of the time (0.02; Rowen asked for 1-3%). It takes the Enderman's spot, despawns like one, and can be leashed home to a First well like any Peeled. Spawners, eggs and commands are never swapped.
- **Dragon domains:** the Peeled used to be kept out of every active domain. Now a roll that lands inside one spawns a Peeled at `peeled.domainSpawnChance` (0.02 a roll, against 0.12 in the Wastes since combat audit 2), on any ground there. The well distance and alone radius still hold.
- **The stare:** a glance still does nothing. Hold its eyes for `peeled.stareTicks` (3 s, tracked with the Enderman stare in `EndermanCalm`) and it stops, turns its head on you with a low mutter and holds the look for `peeled.lookBackTicks` (1.5 s), then attacks. Looking away during the look back is too late. A carved pumpkin or a dragon head hides the gaze; a leashed Peeled pays stares no mind.

### The Vaulter (leaping mount)

_Sphere 2 · Passive, tameable · Built (2026-12-16)_

Rowen cut the first Vaulter for its look: it was a gaunt deer, and a deer is an Overworld animal with the colours changed. The job was good. This version keeps the job and starts the body again from things only the End has.

Eight bodies were sketched on 2026-12-16 ([first sheet](../research/maybes-2026-12-16/vaulter-concepts-sheet.png), [second sheet](../research/maybes-2026-12-16/vaulter-concepts-sheet-2.png)). Rowen turned down every one that stood on thin Enderman legs, the tripod first written up here included, and from the second sheet said "Maybe F": the Looper. That is the body below. It is a lean, not a final pick.

**Look.** A fat chorus inchworm about five blocks long and most of a block thick. Its body is a row of husk segments in two alternating chorus violets, thickest in the middle. No legs to speak of: a few stubby dark prolegs under the first two and last two segments, and nothing in between. The front end is blunt and has no face, only one short violet seam. A small pale nub like the tip of an end rod sits on every other segment along its spine, dark at rest. A broad pale plate on the middle segment is where the rider sits. No saddle.

**How it moves.** It inches: the back end walks up to the front, the middle rises into a low hump, and the front reaches out again. To leap it draws its back end up toward its front as the charge builds, until at full charge the body stands in a tight arch about three blocks high with the rider at the top. Then it snaps straight. It lands flat and slides a little.

**Why it reads as the End.** Chorus husk in segments, the banding of an Endermite grown large, end-rod lights. Nothing is borrowed from a horse, a deer or a goat, and nothing stands on Enderman legs.

**Habitat.** The Wastes and the First Margin, in herds of two to four, on the tops of islands. They browse chorus at island edges and move on by leaping. Never in the deep Wastes, where the gaps are too wide for them.

**The leap.**
- Hold jump to charge, release to go: up to 24 blocks forward and 8 up at full charge (`vaulter.leapForward`, `vaulter.leapUp`). Twice as far inside a Drift field.
- **The spine is the charge meter.** Its nubs light one by one from the tail to the head as the charge builds, and all of them are lit at full charge. The arch tightens as they light. No bar on the screen.
- **It will not jump to its death.** If no landing is in range along the way it faces, the nubs stay dark and it will not arch. A dark spine at a cliff edge means "not from here".
- No fall damage for it or its rider, from any height.
- Land with jump still held and the next charge starts half full, so a good rider chains leaps across a broken island.
- On the flat it inches along at about a horse's walking pace. The leap is how it covers ground.

**Taming.** It bolts, one leap away, from anything that looks straight at it within 16 blocks: the Enderman's rule turned inside out. Walk up to it looking somewhere else, or wearing a carved pumpkin or a dragon head, and offer it Popped Chorus Fruit. After a few it flattens its back and holds still for you. A tamed Vaulter no longer minds being looked at, stays where you leave it, takes a lead, and is kept like a tamed Drifter (the ethereal rule does not fade it).

**Breeding.** Popped Chorus Fruit for two tamed ones. The young has the same shape at half size and fewer segments, its nubs unlit until it grows. It cannot be ridden for a day.

**What it tells you for free.** A wild herd only takes gaps it can clear. Watching where a herd crosses shows a route a tamed one can follow.

**If it falls.** A tamed Vaulter knocked into the void tears comes back to the last island it stood on after a minute (`vaulter.returnTicks`), without its rider. Losing a mount to one shulker bullet would make nobody want one.

**Its job, and nobody else's.** Rowen's rule is no two mounts that do nearly the same thing.

| Mount | Where it works | What it cannot do |
| --- | --- | --- |
| Void Drifter | The void-tear ocean, long range, low down | Climb onto or cross the islands |
| Lith | Fixed lanes between islands, to a timetable | Go where no lane goes, or go quickly |
| Elder Wyrm (built) | Straight up, inside a living domain | Leave the domain |
| **Vaulter** | Island tops: across gaps up to 24 blocks, up cliffs, shears and spires | Cross open ocean, or fly |

The End is eight times slower to cross on foot, and the rough Wastes terrain (built) made its islands harder to walk. The Vaulter is the End's answer to a horse, for ground a horse could not manage. It works inside a domain too: a leap is not flight, so Chain Posts do not ground it.

**Drops.** Nothing. It is not livestock.

**Uses for a useless item.** Popped Chorus Fruit has had one job in vanilla, purpur. Taming and breeding give it a second.

**Building it, when it is scheduled.** The steering and charged leap reuse the ridden Drifter's code (PR 108). The landing check is a short arc trace done on the server when the charge starts and again at release. It needs its own GeckoLib model: one bone per segment so the arch is a pose, an inching walk, the arch, the snap, a landing slide, and the nubs' lit stages as a texture strip. The rider's seat follows the middle segment up the arch.

### Pinstone (something to mine)

_Block · Built (2026-12-18)_

Rowen's call on an End ore is a hard no: nothing that upgrades diamond or netherite, no ingot, no gear tier. But something worth mining is wanted. Pinstone is a rock. You mine it, it drops itself, and it is useful the moment you put it down. There is no ore block, no smelting, no ingot, and no item made from it.

**What it is.** Dragons hold space still wherever they roost. Under an island that has had a dragon over it for ages, some of the stone has taken that stillness in. Pinstone is end stone that stopped moving in a way the rest of the End never quite does.

**Look.** Dense, matte stone in a dark steel violet, with a fine straight grain. Everything else in the End glints or drifts; this does neither. The tell is around it: portal particles, grit and spores near Pinstone hang where they are instead of drifting. It says what it is by being the one still thing in the room.

**Where.** In veins of three to nine blocks in the End caves under islands. Thickest under a cluster's central island and its near satellites, thinner toward the domain's edge, rare in the Wastes, absent in the deep Wastes. Getting a lot of it means mining under a dragon's own island. World gen places it by distance from the cluster centre, which is fixed at world creation, so the pass stays thread safe and never reads the live domain.

**Mining.** An iron pickaxe or better. About as slow as deepslate. It drops itself. Fortune does nothing, because there is nothing to multiply.

**What it does.** Nothing teleports within 6 blocks of a Pinstone block (`pinstone.radius`), in or out. It uses the Pinned effect that the Pinning enchantment already applies, as a field around a block instead of a hit from a weapon. Several blocks overlap to cover a larger space. A redstone signal switches a block's field off.

| Who or what | Inside the field |
| --- | --- |
| Endermen, Aberrants | Cannot teleport in, out or away. They still walk in |
| Shulkers | Cannot teleport when hurt, so they stay put (and do not duplicate) |
| Tear Cubes | Their shove does nothing |
| Chorus Crawlers | Walk instead of hopping; a hive works at half speed |
| The Custodian | Cannot blink, and its plates never open (see below) |
| The Onlooker | Cannot blink away when hit |
| Ender Pearls | Thrown out of the field: the pearl lands, the thrower stays. Thrown in from outside: the same. A pearl thrown through a Rift Gate frame is using the door and still works |
| Chorus Fruit, Stabilised Chorus Fruit | Plain food. No teleport |
| Rift Gates, End frames, void tears | Unaffected. Portals are doors, not teleports |
| Potions of Dimensional Phase and Spatial Anchoring | Unaffected. A shift between dimensions is a door too |
| Tethers | Recall still works: a Rift Gate's own rule always wins |

**Uses.**
- **An Enderman-proof room.** A few blocks in the walls and nothing blinks into your base, in the End or at home.
- **Farms.** Endermen that cannot leave, shulkers that hold still. Both become simple to build around.
- **A safe floor at an edge.** Tear Cubes and stray pearls cannot move you off it.
- **Server bases.** Nobody pearls through a Pinstone wall.
- **A way to fight the Custodian** that trades speed for safety.

**The First want nothing to do with it.** Stability is what unmade them. Pinstone thrown into a Void Well is a recoil offering (it joins `#endoverhaul:first_recoil_offerings`). A First will not walk within a Pinstone field, and one caught inside stops flickering and leaves by the shortest way. Nothing punishes the player for it beyond the First staying away, so a village can be walled out by accident and fixed by moving a block.

**Why this and not something else.** It adds one block and no crafting material, which is as close to Rowen's tenets as something minable can get. It gives the End caves a reason to be dug, it rewards going under a living domain, and it makes the Pinning idea something players can build with. Considered and passed over: lodestone veins (they would make Rift Gates cheap, and the price is deliberate), pearl nodes (they would undercut Endermen and the Endermite's Eye of Ender loop), and a stone that gives XP when mined (sculk already does that, and it would be a farm of nothing).

**A second mineral, if one is ever wanted.** Twinstone: a seam that breaks into bonded pairs, one item until placed, like a Rift Gate pair. Two placed halves share a redstone signal across any distance in the same dimension. It is very useful to redstone players and little use to anyone else, so it stays a note rather than a proposal.

**As built (2026-12-18).** One block (`endoverhaul:pinstone`, POWERED by redstone), one world-gen feature (`PinstoneFeature`, added to every End biome in the underground decoration step, before the Void Slate pass) and its field (`pinstone/Pinstone`).
- **World gen:** `pinstone.veinTries` (4) tries a chunk, each setting with a chance by the chunk's distance from its nearest domain's centre as a share of the radius, from the lattice (fixed at world creation, never the live domain): `pinstone.chanceCentre` (0.5) at the centre falling evenly to `chanceEdge` (0.08) at the edge, `chanceWastes` (0.01) outside, none in the deep Wastes (`PinstoneMath.chance`, unit tested). A try that sets finds cave air inside an island the way the cave decoration does, then the End Stone wall, floor or roof beside it, and grows a vein of `veinMin`..`veinMax` (3..9) blocks through End Stone in its own chunk. Thread safe; no ServerLevel. Seed 20261214's smoke run placed 2,147 Pinstone blocks in all, over the thousands of End chunks it generated (most of them Wastes, where veins are rare): at the defaults that is at most about four blocks a chunk under a dragon's own island, fewer than diamond in the Overworld, about one at a domain's edge and almost none outside. Findable where the doc says, not everywhere.
- **Mining:** iron pickaxe or better (`needs_iron_tool`), deepslate's hardness (3), drops itself (survives explosions only), Fortune does nothing.
- **The field:** checked on NeoForge's teleport event, so it covers Endermen and Aberrants through their own teleport, Shulkers (which then cannot duplicate), ender pearls (thrower inside, or landing inside), and every chorus fruit that fires the event (vanilla, Stabilised, Unstable, Golden's blink). Commands, portals, Rift Gates (a pearl on a gate frame is handled before it lands), void tears and the potions never fire it. A Chorus Crawler's hop checks it and walks instead; a hive in a field ticks one time in `pinstone.hiveSlowdown` (2). A Tear Cube's knockback on someone in a field is cancelled. A First checks every `pinstone.firstCheckTicks` (10): in a field it does not flicker, cannot phase, and walks straight out to just past the radius. Pinstone is in `#endoverhaul:first_recoil_offerings`.
- **The index:** instead of a saved per-chunk index, the check reads each nearby chunk section's own block palette (`LevelChunkSection.maybeHas`), so a section with no active Pinstone is skipped without looking at a block. It is the game's own per-chunk index: it also sees Pinstone from world gen, pistons and explosions, which a saved index would have to track, and it only reads loaded chunks. Only a section that does hold one is read block by block, and a plain "is it in a field" stops at the first block in range. The last hit for an entity is kept and checked again with one block read while it stands at the same spot (an Enderman hit by an arrow fires up to 64 teleport events in one tick); a miss is never kept, so a new or switched-on block counts at once. A vanilla chorus fruit whose one roll lands inside a field from outside is eaten without a teleport (vanilla tries no further after a cancelled teleport).
- **Look:** `scripts/pinstone-textures.py`: straight vertical grain in steel violets with a line of pale pins; the powered (off) textures are greyed with the pins dark. While on, a few violet motes hang still beside it.
- **Built with their creatures (2026-12-19):** the Custodian's and the Onlooker's rows. Pinstone's tooltip, info page, Jade/JEI name and creative tab entry come with the block.
- Game tests: `PinstoneGameTests` (Endermen, a Shulker, pearls and chorus fruit stopped in and into a field and working outside it, redstone switches it off, the First leave, mining and drops); the smoke test counts veins round the spawn domain.

### The Custodian (a First the city finished corrupting)

_Sphere 2, found in Sphere 3 · Hostile · Built (2026-12-19)_

The earlier Custodian was a construct of purpur and shulker shells standing beside a vault. Rowen liked the idea but wanted a creature, perhaps a hostile evolution or the full corruption of a First. This is that.

**What it is.** When the dragons came, most of the First caught inside a domain lost their shape and stood up as Endermen. A few would not leave the cities they had just built. Stable space did not unmake those: it set them. A Custodian is a First that the city finished. Where an Enderman is a First that came loose, a Custodian is one that locked. It is the far end of the corruption, past the Aberrant and past the Enderman, and it is still doing the last thing it meant to do, which is keeping the vault.

**Look.** A First's frame, tall and too long in the limb, gone rigid. Purpur-coloured plates have grown over it the way coral grows over a wreck, and its joints are sealed with the same pale mortar as the city walls. Its head is tipped to one side and fixed there. One forearm has thickened into a slab like a purpur pillar. Violet light leaks from between the plates just before it moves. It still reaches the way the First do, limbs first, but where a First's body follows softly, the Custodian's arrives with a crack.

**Where.** One in each Domain End City, in the tallest tower. It is a creature, so it does not stand at the vault: it walks the tower's upper floors on a slow round, stops at the top vault, stops at the windows, and puts fallen purpur back (a small animation, nothing is really placed). Shulkers do not fire on it. Endermen in the city keep off its floor. It is saved with the city and never fades.

**Temper.** It ignores a player in the streets and the lower floors. It turns hostile when one comes onto its floors or opens anything in its tower, and it will not follow anyone out of the city. It cannot be worn down from somewhere it will not go: while whoever is hurting it is off its floors or out of its reach, its plates stay shut and it heals what it loses.

**How it fights: one rule.** Keep your eyes on it and it is slow and armoured. Look away and it is on you, and open.

- **Watched** (a player's crosshair on it, within 32 blocks): it walks, slowly. Its plates are shut and it takes 30% damage. Its slab hits hard at arm's length and throws you back, and that is all it can do.
- **Unwatched** (you turn, or put a wall between you): it blinks. Its limbs arrive beside you first, then the body. For one and a half seconds after it lands its plates stand open with the violet showing, and it takes full damage. Then they shut and it swings.
- So the brave way to fight it is to look away on purpose, turn back as it lands, hit it while it is open, and step out of its reach. The careful way is to never look away and wear it down through the plates. The Enderman taught every player not to look. This teaches the opposite, in the building the Endermen's makers built.
- **Pinning and Pinstone:** a Pinned Custodian cannot blink, and neither can one standing in a Pinstone field. It is reduced to the slow walk, and its plates never open. Safer, and three times as long.
- **Two players:** one watches while the other works. That is the intended easy mode.
- Indoors, under a ceiling, with no levitation and nothing that throws you off the tower.

**Not a boss.** Rowen does not love boss fights, and this still is not one: no boss bar, no phases, no arena, no music change. It has 80 health (`custodian.health`) and one rule.

**Reward.** The top vault opens for each player once its Custodian is dead. Unlike an ordinary Guarded Vault, which counts the guards near it, the top vault reads a flag saved with the city, so luring the Custodian away opens nothing. The city's best table and a guaranteed Void Enchantment, as before. The Custodian itself drops only XP. Killed, it stays dead.

**When the domain dies.** A construct would crumble. A creature gets a better end. Without the dragon holding space still, the Custodian starts to come loose: over the city's ten days of decay its plates fall away, and at the end of them it walks out of the tower as a Peeled. The top vault cracks open with the city's other vaults, as already planned. And a Peeled can be led to a Void Well, where it steps in and a First steps out.

So the kill-or-keep argument gets one more side. Kill the Custodian for the vault while the dragon lives, or kill the dragon, wait out the decay, take the cracked vault for nothing, and walk what the Custodian has become back to a well. Like a Hollow steadied and led to a well, it is something a player can take the whole way home, and it has further to come than anything else in the End.

**Decaying cities** have none. Theirs came loose long ago; some of the Peeled alone in the Wastes are what is left of them.

**Never made, only found.** No Enderman or Aberrant turns into one, however long it stays in a domain. Custodians are the First who stayed: one to a living city, and none is ever replaced.

**Building it, when it is scheduled.** The watched test is the Enderman's stare check reversed, which the mod already adjusts for the stare threshold. The blink reuses the First's limbs-first arrival. The loosening is a timer computed from the domain's clear tick, like every other Destabilised timer. It needs its own model, built on the First's rig so the shared movements match.

**As built (2026-12-19).** `endoverhaul:custodian` (`custodian/Custodian`, a Monster; 0.9 x 3.4, fire immune, not pushable or leashable, never despawns, never changes dimension), with its own GeckoLib model on the First's rig (`scripts/models/custodian.py` and `custodian_anims.py`: idle, a rigid watched idle, tending and window idles, walk, wind-up, limbs-first arrival, open, attack, hurt, and a death that topples like a statue; the plates are their own bones). Every number is in the `custodian` config section.
- **Placement:** in world gen, when a Domain City's fat tower places its top vault (`EndCities.vault`, top only, living city only), one Custodian is added a couple of blocks in front of the vault (beside it or on it if there is no room), with the vault as its home, and the vault saves its UUID. Thread safe: it only uses the gen region. Decaying cities get none. Nothing else ever makes one (the spawn egg is for testing; an egg-spawned one takes where it was spawned as home).
- **Floors:** its floors are a box round its home, `custodian.homeRadius` (11) across, `homeBelow` (14) down and `homeAbove` (8) up. It takes a survival player on them as its target and drops them past the box plus `leashMargin` (4); it never paths outside its home radius. Opening anything in its tower (any block with a block entity, a door, trapdoor or gate, within `towerDepth` (48) below its home) angers it at that player, and an angered one follows the whole tower, never out of it.
- **Watched:** any player's look ray hits its box within `watchRange` (32) with nothing between. Then it walks at `watchedSpeed` (0.35 of its `speed`, 0.28), takes `shutDamage` (0.3), and never blinks.
- **Unwatched:** after `blinkCooldownTicks` (60) and with its target more than `blinkMinDistance` (3.5) away, its plates glow for `blinkWindupTicks` (8), then it blinks to a free, floored spot beside the target on its floors (never into a Pinstone field). Looked at during the wind-up, it stays put. It stands open for `openTicks` (30, the 1.5 s) taking full damage, then shuts and swings if in `reach` (3): `attackDamage` (11), `knockback` (1.4), one swing per `attackCooldownTicks` (30).
- **Pinned or in a Pinstone field:** no wind-up, no blink, plates never open; it walks at the watched speed.
- **Healing:** while its attacker is off its floors, or has no path to within reach (checked every `reachCheckTicks`, 20), it heals `healPerSecond` (4) and keeps its plates shut.
- **Neighbours:** Shulker bullets do not hurt it. Every `checkTicks` (20) an Enderman on its floors (not a Peeled) is sent away by a random teleport. 80 `health`, `xp` 40, an empty loot table.
- **The vault:** a top vault with a bound Custodian ignores the guards near it and reads `CustodianRecord` (saved data, the UUIDs of every Custodian killed), so it opens for each player once that Custodian is dead and never for luring it away. Its sealed message says so.
- **Loosening:** it finds its domain from its home (`EndCities.domainKey`, the nearest cluster's cell, as the city's own decay does). Once that domain is slain or abandoned, its plates fall one by one over the city's decay days (`city.decayDays`), shins first and head last, and at the end it becomes a Peeled that stays (persistent). The top vault cracks with the city as before.
- **Look:** the First's body recoloured dark and grey, purpur plates with violet cores and dark rims, End Stone mortar on the joints, a forearm slab, the head tipped and fixed; its bone mask gone to aged stone (a weathered dark purpur-grey, pitted, a faint violet seam glowing down its face); the cores glow. Life layer: neck only, plate twitches. Sounds reuse the First, basalt, the Enderman's teleport, the vault, the iron golem and the shulker, pitched down. Spawn egg, tooltip, info page, Field Guide entry, ETF variants.
- Game tests: `CustodianGameTests` (watched: slow, armoured, never blinks; unwatched: blinks beside you and stands open; Pinned never blinks; the top vault opens on its death, not its absence, and opening a chest in its tower angers it; domain death sheds its plates and makes a Peeled; a Domain City top vault is placed with its Custodian and a decaying one gets none). JUnit: `CustodianRulesTest`. The smoke test checks any living city's top vault for its Custodian (none of the smoke seeds tried had a fat tower near spawn).

### The Onlooker (seen often, and worth finding)

_Sphere 1 · Passive · Built (2026-12-19)_

The first Onlooker was rare, kept its distance, and helped only a player who happened to die in front of one. Rowen: it seemed rare and not very useful. This version is a regular sight in the Wastes and does four things worth knowing about.

**Look.** Unchanged: one eye about two blocks across, a violet iris, a pupil that is a hole into the void, no body, a thin trail of fading lines behind it, a lid that never closes.

**How many.** Common, not rare. From most islands in the Wastes one is in view, high up; most of the time one is within about 128 blocks of a player there. In the deep Wastes they drift in twos and threes. Still never inside a domain, and still never near a First village. At most two near one player, four in the deep Wastes (`onlooker.cap`, `onlooker.deepCap`).

**One sight between them.** What one Onlooker has seen, all of them have seen. This is the change that makes the rest work: whatever an Onlooker keeps for you, any Onlooker anywhere in the End can give back.

**1. It keeps XP for you.**
- Sneak and hold its gaze for three seconds, within 32 blocks, and it starts to draw your levels, about two a second, for as long as you keep looking (`onlooker.gazeTicks`, `onlooker.gazeRange`).
- Hold its gaze the same three seconds without sneaking and it pays you back at the same rate until you look away or the ledger is empty. A glance does nothing either way.
- The ledger is yours alone and holds up to 50 levels' worth (`onlooker.ledgerCap`, counted in points so it is exact). No fee either way.
- It is the Relay's counterpart: the Relay keeps your items through death, the Onlooker keeps your XP. Between them a player can walk into the Wastes carrying nothing they are afraid to lose.

**2. It covers your death.** Die within its sight (48 blocks, with a clear line to it) and your whole XP bar goes to your ledger, not just the few levels vanilla would have dropped on the ground. Collect it from any Onlooker. Whatever does not fit under the cap is lost as usual. With keepInventory on there is nothing to keep, so nothing changes.

**3. It warns you.** An Onlooker watching you looks at you. When something hostile comes within 16 blocks of you, it looks at that instead. An eye that was on you and is now staring past your shoulder is the warning. No sound, no screen, and it works for anyone who learns to glance up.

**4. It can be kept nearby.** An Onlooker stays within 32 blocks of the last place a player paid into it, for a day (`onlooker.lingerTicks`), and each payment starts the day again. A player who pays in a level now and then keeps one over an outpost, and what that buys is the bank at the door, the death cover, the warning, and ground with no Endermen on it: an Enderman an Onlooker looks at turns and walks away, as before.

**Still true from the first design.**
- **Stray XP:** orbs that fall in its view with no player within 8 blocks drift up into the eye. That pool belongs to the one eye, not to the shared sight. Hit it and it blinks 16 blocks away and spills a quarter; kill it and the rest pours out.
- **Killing one steals nothing.** Ledgers live in the shared sight, so they outlast any single eye.
- **It shadows a Hollow** when one is in range, ahead of watching any player, so an Onlooker drifting in a straight line is a lead to a Hollow.
- **The First and the Onlooker** never look at each other. Gatherers work near villages and Onlookers keep away from them, so they never go for the same orb.
- **Drops:** stray XP only.

**What it replaces in the earlier design.** The per-eye ledger, and the rule that an eye holding someone's XP never fades. With a shared sight, single eyes can come and go under the ethereal rule like everything else; only an eye a player is keeping nearby persists, for its day.

**As built (2026-12-19).** One entity (`endoverhaul:onlooker`, `onlooker/Onlooker`), the ledger (`onlooker/OnlookerLedger`, maths in `onlooker/LedgerMath`, unit tested), a spawner (`onlooker/OnlookerSpawner`) and its config section (`config/OnlookerConfig`, every number below).
- **The shared sight is a player attachment, not saved data.** The ledger is a number of points kept on the player (`endoverhaul:onlooker_ledger`, copied on death), so it is written in the same file as the XP bar it trades with. A crash or a logout can never save one side of a move and not the other, so nothing can be made or lost between the two; a dimension change and a respawn carry it. Any eye reads and writes the same number, which is all "one sight" needs.
- **The gaze:** a player within `gazeRange` (32) whose look ray hits the eye with a clear line, held `gazeTicks` (60) with a grace of a few ticks for a twitch. Then one step every `transferTicks` (10): sneaking pays in, standing draws out, one level a step (the bar's part-level first), so about two levels a second. The step limit is per player across all eyes, so two eyes in view move no more than one. Points are exact both ways; the cap is `ledgerCap` (50) levels' worth in points (5,345). Action-bar text shows the balance; full, empty and no-XP say so.
- **Death cover:** on the XP drop of a player who dies within `deathRange` (48) of an eye that can see them, the whole bar goes into the ledger up to the cap and the drop is what vanilla would have dropped, at most the overflow. It runs last and does nothing if another mod has already lowered or cancelled the drop (a grave or soulbound mod that took any of it), and with keepInventory there is no drop to take. The bar is zeroed as it is banked, so a death and a respawn cannot pay twice. The player is told on respawn.
- **Warning:** it looks at the nearest hostile within `warnRange` (16) of the player it watches (a monster, an angry neutral, or anything hunting them; never a First) and plays its warning pose.
- **Endermen:** every `endermanCheckTicks` (20) an Enderman within `endermanRange` (16) that it has in sight loses its target and walks away from the eye ("an Enderman it looks at" read as any it can see; a Peeled is left alone).
- **Kept nearby:** a payment sets `lingerTicks` (24,000) at that spot; the eye stays within `lingerRange` (32) of it and is saved with the world until the day ends. Otherwise it is ethereal and despawns past `despawnRange` (160).
- **Stray XP:** every `strayCheckTicks` (10) orbs within `strayRange` (24), with no player within `strayPlayerClear` (8), drift into it, up to `strayMax` (1,395, thirty levels). Death drops from players are never taken. A blow from something spills `spillShare` (a quarter) and it blinks `blinkRange` (16) away through the teleport event, so Pinstone and Pinned stop it; a wall or a crowd does not count as a blow. Killed, it drops what is left and nothing else (empty loot table).
- **Where:** the Wastes biomes (End Wastes, Obsidian Wastes, Duskcap Forest, Inverted Shelf, Ribbons, Crystal Shelf) and the deep Wastes (Void Kelp Forest), never in an active domain and never within `wellDistance` (96) of a Void Well; it steers away from one it finds. Every `spawnInterval` (200) ticks, chance `spawnChance` (0.6), `spawnMin`..`spawnMax` (48..112) blocks from a player, high above the ground; at most `cap` (2) within `spawnRange` (128), `deepCap` (4) in the deep Wastes, where they come in `deepGroupMin`..`deepGroupMax` (2..3). It shadows the nearest Hollow within `hollowRange` (64) ahead of any player, and keeps `keepMin`..`keepMax` (12..24) blocks from what it watches.
- **Model:** `scripts/models/onlooker.py` and `onlooker_anims.py`: a round sclera veined toward violet at the back, a ringed iris and a starred pupil on their own bones, two heavy lids that never close, three trails of four segments, a life layer (the eye tracks, the pupil breathes, the trails lag). Five idles, watch, warn, draw, pay, drift, hurt, blink and death. Spawn egg, Field Guide entry, Jade line (its stray XP), ETF variants, sounds.
- Game tests: `OnlookerGameTests` (pay in and draw out, two eyes moving no more than one and a removed player moving nothing, death cover in sight and the ledger through a respawn with no second payout, a death out of sight dropping as usual, the warning, hit and kill).

### The Elder Wyrm (built 2026-12-18) and the Inverted Shelf (built)

- **The Inverted Shelf** was mocked up three ways and built in 1.0.0 as a hanging range of spires and shelves under big islands ([Biomes](11-biomes.md)); the gravity flip was dropped for a visual inversion.

#### The Elder Wyrm

Rowen (2026-12-18): build the maybes. Built as the ecosystem writeup proposed it, a rare ridable Wyrm for slow vertical flight inside a living domain. It is the live-dragon path's mount, the counterpart of the Dragonwing Elytra (the kill path). The Vaulter does not overlap it; the mount table above shows why.

**Where.** High over the heart of old living domains: the domain must have stood alive `elderWyrm.oldDomainDays` (10) days since the world began or its resummon, and the spot's life must reach `minLife` (0.7). One at a time near a player (`spawnCap` 1), a `spawnChance` (0.15) try every `spawnInterval` (2400) ticks. Never in a slain domain, the Wastes or the Roost, never over the void. Wild ones are ethereal like Wyrms; one that has been ridden or tamed is kept.

**Flight.** It flies only where the breath holds it up: a living domain or a placed Heart's zone (the Grazers' rule). Anywhere else it sinks no faster than `landSpeed` (0.25 blocks a tick; at least 0.05, or the server reads a ridden one as floating), lands and slithers on the ground, and will not take off; neither it nor its rider takes fall damage. A rider who gets off in the air gets `dismountSlowFallTicks` (200) of Slow Falling. Ridden and steered, forward flies where the rider looks (pitch and all) at `flySpeed` (0.2 blocks a tick, 4 a second), a sidestep at half that, jump climbs straight up at `riseSpeed` (0.3); it eases toward the wanted speed (`flyEase` 0.12) and, let go, eases to a hover. It turns at most `turnDegrees` (8) a tick. Slow on purpose: heights, not distance. The rider's third-person camera stands `riderCameraDistance` (9) blocks back so the long body is in view.

**Taming.** Climb on a wild one with an empty hand; it goes its own way, and while it carries someone it makes for the nearest breath cloud, or else climbs to the breath cloud layer. Feed it Coral Dust from its back (use the dust in the air: a rider cannot click their own mount) while it is in breath, inside a breath cloud or within `layerBand` (4) blocks of the cloud layer over a living domain. After `tameFeeds` (3) it takes its feeder as its rider (hearts, and its tame clip). Out of the breath it turns its head away and the dust is kept. A tamed one eats Coral Dust to heal `healPerDust` (6). Its owner's crouch-use with an empty hand has it settle and coil, or rise again.

**Steering: the Breathbloom on a Stick.** A Fishing Rod and a Breathbloom (shaped like a Carrot on a Stick); 100 uses. Held in either hand by the rider of a tamed Elder Wyrm it steers it; without it, the Wyrm goes where it likes with its rider aboard. Used in flight it spurs a burst, `boostFactor` (1.6) times its speed for `boostTicks` (60), and wears one use. Tooltip: "Steers a tamed Elder Wyrm; use it to spur one on".

**Body.** 60 health (`health`), slithers at `walkSpeed` (0.12). Sheds a Wyrm Scale every `shedMinTicks`-`shedMaxTicks` (9000-18000) while nourished, like a Wyrm; drops 3-5 Wyrm Scales on a player kill. Its own GeckoLib model, about six blocks long (scripts/models/elder_wyrm.py): a two-part neck that tapers as one smooth surface (slabs tilted along the taper, no rings) from the shoulders into the skull's own rounded cross-section, a collar of scales round the skull's back lapping over the neck and a fairing from the jaw into the throat, so no step shows at the join while the head turns, nods or bites; sixteen short body segments that taper smoothly from the shoulders to the tail fan, each a rounded (bevelled) cross-section sleeved a little into the one in front, with knuckles at the joints, one belly scute per segment and a dorsal ridge and crest frill that run unbroken across the joints, so it reads as one continuous serpent body and no joint opens when it bends (each joint turns at most about 7 degrees in flight; the coil uses the knuckles); swept antler-horns, crest fan, cheek frills, beard and two pairs of whiskers, fin frills, pale iridescent scales and a nacre-violet saddle plate. Clips: hover, ridden, glide, rise, descend, slither, coil, land, death; eat, refuse, tame, hurt, look_around, shake; plus its life layer. Its voice is the Wyrm's, deeper. ETF variants, a Field Guide entry, Jade lines (wild or tamed, resting, grounded).

**Tests.** `ElderWyrmGameTests`: it won't fly outside a living domain (it settles unhurt, and a ridden climb does not lift it), it flies, climbs and hovers in a Heart's zone, it is tamed only by Coral Dust fed from its back in breath, only a rider holding the stick steers a tamed one (a wild one never), and the stick's recipe.

### Ideas to expand on

Ideas Rowen likes that are not yet worth building as written. Each needs more design before it can be useful. They stay here until someone does that work.

#### First-sight

**Built 2026-12-19** in the form Rowen settled on in [Open questions settled, Dec 18](#open-questions-settled-dec-18): a spyglass enchant the First give for a First Trinket, with the violet grade and lines from gates to their pairs while you look through it ([The portal network](#the-portal-network)). What follows is the earlier state.

An effect that lets a player see the End the way the First do: the world takes a violet grade, and things hidden from ordinary eyes show. As proposed, a bottle of First Liquid gave 90 seconds, and it showed four things: the tall body under a cluster of Void Motes (the Bearer), Lith lanes, whether an Onlooker held your XP, and a glimpse through a Dimensional Tear.

Rowen: interesting, but it needs more development to be useful. The honest state of it:

- **The price is wrong for what it shows.** First Liquid is the scarcest thing in the End and is wanted for Spatial Anchoring and the respawn anchor. Ninety seconds of looking around does not compete with either.
- **Two of its four sights have gone.** The shared ledger means an Onlooker never needs checking, and Lith lanes are now set at a Mooring.
- **Nothing exists only in First-sight.** Everything it showed was a hint about something a player could find anyway.

What it needs before it is worth a build step:

- **Things that are only there when you can see them.** The First's architecture is phased and impossible. First-sight is the natural way to make that real: paths, doors and rooms in First ruins and the Dead Lattice that are solid only to someone who can see them. That would make it a key, not a torch.
- **A source that fits how often it is needed.** Either a cheap repeatable one (a way the First lend it to you at a well, or something worn) or a rare one with a long duration. Not a scarce potion with a short one.
- **A decision on the Bearer.** A whole creature that exists only in this view is the best single image in the idea. It needs a reason to follow it that a compass or an Onlooker does not already give.
- **A check against the stare rules.** Seeing as the First see should change how Endermen, Custodians, Vaulters and Onlookers treat your gaze, or it should be said plainly that it does not.

#### The violet grade

**Built 2026-12-19** as First-sight's view (a screen pass: sky deep violet, End Stone dark olive, chorus and crystal cold teal; [The portal network](#the-portal-network)). The two other uses below are still parked.

A mod clash on Rowen's test install turned the End's sky deep violet and its end stone dark olive, with chorus and crystal reading cold teal against it, and it looked good. It is the look First-sight would use, so it waits with First-sight. Two other uses were proposed and are parked with it, not cut: a rare deep-Wastes biome in that grade, and a sky that shifts violet for a few days after a domain dies. Either could be built without First-sight if Rowen wants the look sooner; both need the sky renderer to take a tint per biome or per domain state.


## Open questions settled, Dec 18


Rowen said "build" on 2026-12-19. Sections marked **Built** below are in the game; the rest is still design only.

Some items on the open list were already settled before the Q&A:

- **Crystal tempering:** cut on 2026-12-15 ([The maybes, reworked](#the-maybes-reworked)).
- **The Young First:** became "a Peeled led into a Void Well comes out a full First", built in PR 284.
- **The leaping mount:** this is the Vaulter, the chorus inchworm, built in T12.
- **The feature audit's Later list:** everything was decided and built on 2026-12-18 (compass and clock, Dragon Egg re-seeding, elytra repair, the End disc, Starsight on spyglasses) except the End Crystal, which is answered below.
- **The worldgen review:** its options were overtaken by the 1.0.0 plan (noise biomes, the life value, First wells). What was left of it is the Ribbon edges and the domain biomes, both answered below.

| Question | Decision |
| --- | --- |
| Young dragons | Wildlife at old living nests, each making a small domain of its own. **Built** |
| First-sight | A spyglass enchantment the First gift you. It gives a violet view and draws a line from every gate toward its linked pair. There is no potion. **Built** |
| The rare void enchants | Starsight folds into First-sight. The rare set is Voidstep, Voidbane and First-sight. **Built** |
| End Crystal | A placed End Crystal powers a placed Drift Crystal for free. **Built** |
| The Ribbons' stepped edges | Wider, flatter strips with crumbled edges. **Built** |
| Domain biomes | One new biome, the Breath Fen. It generates anywhere and is extremely dead where there is no life |
| Dragon variants | Shaped by the dragon's age, not by biomes. **Built** |

### Young dragons

Rowen picked "wildlife at old living nests", then added (2026-12-18 23:58Z): "make sure they cause domains as well but smaller. Consider that when spawning them."

- **Where:** only at nests whose dragon has lived a long time (an old domain; age threshold in config). One or two young dragons per such nest.
- **Behaviour:** they glide and perch round the nest, flee players and never fight. Hurting one wakes the nest's adult and sends it after you. (They first dropped nothing; since the gameplay audit of 2026-12-19 they can be fed, see below.)
- **Their own domain:** every young dragon makes a real domain (life, grounding, breath) with the same rules as a wild dragon's, at a smaller radius (config, start at about a third of a wild domain).
- **Spawning respects the domains:** a young dragon settles on an island at the rim of its parent's domain, on the side away from other dragons. Its small domain pushes life outward from the parent and never overlaps another dragon's domain. If no spot fits, it doesn't spawn.
- **When the parent dies:** the young scatter and leave, and their small domains fade with them.
- Since domains are otherwise fixed to their nests, young dragons and placed Dragon Hearts are the two ways life can show up somewhere new.

**Built (2026-12-19).** Young dragons settle round wild nests only (the Eyrie's portal dragon has a perch, not a nest), once a life: the first time a player comes within `youngDragons.settleReach` (1.5) of an old nest's radius while its dragon is at least `youngDragons.minAgeStep` (3) age steps old (see Dragon variants), the nest wants 1..`youngDragons.max` (2) young, by the seed. Each is placed `youngDragons.rimMin..rimMax` (0.95 to 1.2) of the parent's radius out, trying `youngDragons.tries` (24) bearings starting from the one pointing away from every other dragon (nearer edges weigh more), and `youngDragons.rimSamples` (4) distances across the rim on each, its domain (`youngDragons.radiusShare` 0.33 of `lattice.wildRadius`, so 50 Overworld blocks, 400 in the End) kept `youngDragons.clearance` (1.05) times the two radii from every other dragon's domain, other young ones and placed Dragon Hearts included (the parent excepted), and on an island: four of five columns round the spot have ground, read from the terrain noise with no chunk loaded (`lattice.YoungSites`, pure; `young.YoungDragons.settle`). The search runs on a background worker, never the tick thread; the young are recorded back on the server thread, each checked once more against every domain there then. A spot that fits nowhere is left out, so a nest can get fewer young or none. The young domain is kept in the domain registry (`DomainRegistry.Young`, saved with it: parent, number, centre, radius, the dragon's id; and the parent's life it was settled for, so one life settles once) and joins every server domain question (`Domains.at`, `livingAt`, `sources`, `layerNear`) as a domain of its own by the wild rules (its life, breath clouds and Roost breath, weather, its layer and life sent to clients with the rest), but never the lattice world gen reads. The young dragon (`young.YoungDragon`, a new creature) appears on its island when a player comes within `youngDragons.appearDistance` (160) and its chunk is loaded (none is loaded for it), planting `youngDragons.posts` (3) Chain Posts round the island the first time, so its domain grounds fliers. It glides in circles (`circleRadius` 22, `glideHeightMin..Max` 12 to 28 over the ground, `speed` 0.35) for `glideMin..Max` ticks, perches on its island for `perchMin..Max`, flees any player within `fleeDistance` (20) at `fleeSpeed` without straying past `roamRadius` (56), never targets anything. Hurting one (a hurt that lands) sends its parent after the attacker: the parent wakes, takes its fight round the young's island and hunts the attacker for `youngDragons.angerTicks` (900) from the last hurt, then flies home (`ClusterDragon.huntFor`); a parent more than `callDistance` (112) away comes in out of the sky that far from the attacker, and one not loaded has its last chunk loaded for five seconds (as a missing Eyrie dragon is fetched) and answers then. When the parent dies its young scatter (fly off for `leaveTicks` and are gone) and their domains are slain, fade over `life.fadeDays` like any slain domain, and are then forgotten; a young dragon killed fades its domain the same way. The model is the wild dragon's rig and clips at `youngDragons.renderScale` (0.25) with a bigger head, shorter wings and tail, in its own palest hide (`scripts/dragon-age-textures.py`); its box is the Eyrie dragon's body box times that scale. Field Guide entry, spawn egg, ETF variants. Game tests `YoungDragonGameTests` (settles only at old nests and makes a real domain, never overlaps, flees/never fights/drops a scale and XP, fed it calms and sheds a membrane, hurting one sends the parent, the parent's death scatters them and their domains fade and are forgotten); smoke check on real islands; unit tests `YoungSitesTest`.

**Fed young dragons (2026-12-19, gameplay audit ticket B).** Young dragons gave nothing, so they now pay their way without a kill. A player crouching with its food (`#endoverhaul:young_dragon_food`, the Grazer Flank) in either hand never startles one. Used on it, the flank is eaten: the young dragon is calm for `youngDragons.fedCalmTicks` (2400) (it flees no one, a fed perch lasts at least that long) and, if `youngDragons.fedShedTicks` (24000, a day) have passed since its last, sheds one **Wing Membrane**, the Dragonwing Elytra's renewable source that is not a kill. Fed sooner it eats and calms but sheds nothing; a hurt ends its calm. Both times are saved with it. Killed by a player it now gives `youngDragons.xp` (10) and its loot table `entities/young_dragon` (one Dragon Scale, a Wing Membrane at 15%, Looting raises it), and still sends its parent. Tooltips on the spawn egg, Grazer Flank and Wing Membrane say so; JEI pages and the Field Guide too. Game test `aYoungDragonFedAGrazerFlankCalmsAndShedsAWingMembrane`.

### First-sight

Rowen (2026-12-19): "First sight should be an effect and also an enchantment for the spyglass. It modifies your vision making it all purply but it also directly draws lines from portals showing their immediate direction." Then: "don't make it a potion at all the first can gift you with the enchant."

- **What it is:** a spyglass enchantment. While you look through an enchanted spyglass you have the First-sight effect.
- **The view:** the violet grade (sky deep violet, End Stone dark olive, chorus and crystal cold teal), the look parked in [The maybes, reworked](#the-maybes-reworked).
- **Gate lines:** from every gate in view (Rift Gates, extra Rift Gates, Overworld satellite portals), a line is drawn outward toward its linked pair. When the pair is in another dimension, the line goes straight up into the sky.
- **Where it comes from:** only as a gift from the First. You hand a First Trinket to one of the First (as with its other trinket gifts) and it enchants your spyglass. There is no potion and no First Liquid cost.
- **Dropped:** the earlier ideas of paths, doors and rooms in First ruins that only exist while you can see them, and the Bearer.

**Built (2026-12-19).** See [The portal network](#the-portal-network) for the details and config (`firstSight.*`). Notes on how it came out:

- The First-sight "effect" is the view itself while you look through the glass, not a status effect with an icon: there is nothing to drink and nothing to time.
- Handing over a trinket with a spyglass (plain or Amethyst) in the other hand enchants that glass instead of rolling a gift; the First rests afterwards as with any gift. A glass that already has First-sight gets an ordinary gift.
- The grade is a screen pass after the level, so it does not touch the lightmap or fog; it runs under an Iris shader pack too, on the pack's finished frame (only with `shaderPackPostEffects` off are the fog tinted violet and a violet wash laid over the frame instead).
- Gates in view means the gates within 160 blocks in loaded chunks; the server sends them to anyone carrying a First-sight glass and the client draws them only while the glass is up. End frames and Threshold frames count, lit or not, and always point straight up. A Rift Gate pair standing within reach draws one line between its halves.
- Screenshots: `/mnt/project-files/weak-spots-2026-12-18/sight/`.

### The rare void enchants

Starsight folds into First-sight. One spyglass enchant now names stars, locks a star for Phase travel, and gives the violet view and the gate lines. The rare set is **Voidstep, Voidbane and First-sight**. Vault loot that rolled Starsight books rolls one of the other rare books instead, so First-sight only comes from the First.

**Built (2026-12-19).** The `starsight` enchantment is renamed `first_sight`: every Starsight check (names, scans, aiming, the worn-glass pick) is First-sight's now, and the Starsight game tests run on it. Starsight is not kept for old worlds: a spyglass enchanted with it in an older build loses it. Vaults roll their rare book from `#endoverhaul:void_rare_loot` (Voidstep, Voidbane); `#endoverhaul:void_rare` still names the three for tooltips and binding. "From the Void" now asks for a Voidstep or Voidbane book.

### End Crystal and the Drift Crystal

A player-placed End Crystal within 4 blocks of a placed Drift Crystal powers its low-gravity field for free and for good, the same way a Dragon Heart does. The End Crystal still explodes if it's hit.

**Built (2026-12-19).** `shelf.endCrystalRange` (4). An End Crystal set down from the item (no bedrock base) counts; the crystal checks once a second with its Heart check, its stored XP is not touched, and Jade says "Runs on an End Crystal". Game test `anEndCrystalPowersAPlacedDriftCrystal`.

### The Ribbons (Built, 2026-12-19)

The 2026-12-18 lens profile removed the lip, but narrow strips still read blocky where they run diagonally across the block grid. Rowen picked both fixes:

- Strips about 50% wider, with a flatter crown.
- Edges crumbled by noise: notches, loose chunks just off the edge, and short overhangs, so the steps read as erosion.

**Built** (2026-12-19, Rowen said build): strips 4.5 to 30 blocks wide with a flatter crown, edges worn, notched, undercut into short shelves and shedding loose chunks a few blocks out (lumps of rubble with tapered undersides, not boxes), never as floating dust. Every number is in `terrain.ribbons`; details in [Biomes](#the-ribbons-and-more-vertical-terrain-v1-j-2026-12-17).

### Domain biomes: the Breath Fen

Rowen (2026-12-19): add one more biome, but not one that only shows up in domains. "Just make the variant with no life be extra extra extra dead." Rowen's view is that biomes are a crutch and everything should be as dynamic as it can be. A biome exists everywhere, and a dragon nearby should bring any of them back to life to some extent.

- **Breath Fen:** low, misty hollows in big islands, Breath Moss floors and tear pools. Where life is high it is the lushest place in the End: Breathblooms, Grazers nesting, thick haze.
- **With no life:** extremely dead. The moss is grey and crumbles to bare stone, the pools are dry and cracked, there's grey ash in place of haze, nothing spawns and there's no sound.
- **Placement:** noise patches anywhere in the End, so most of them are dead and the few near dragons are alive.
- **General rule this sets:** every biome's look should follow the live life value as far as it can. The biome only decides what is there, and life decides how alive it looks.

### Dragon variants

Variants are shaped by the dragon's age (how long its domain has lived), not by the biome mix:

- **Young:** paler, quicker, shorter breath.
- **Old:** darker, scarred, slower, longer and heavier breath.
- The age shows in steps (config) and is saved with the domain. A resummoned dragon starts young again. Young dragons (above) are the youngest stage and never age into an adult.

**Built (2026-12-19).** A dragon's age is its domain's: since the world began for one never killed, else since its dragon came back (a resummon or a wild return), so a dragon that comes back starts young (`dragon.DragonAge.ageTicks`, the rule the Elder Wyrm's and Grazers' domain age already used, read from the registry's saved times). One step per `dragonAge.stepDays` (8) in-game days up to `dragonAge.steps` (3); the server reads it every `dragonAge.checkTicks` (100) and syncs it with the dragon. Step 0 shows the young look, the last step the old look, the steps between the plain one (`textures/entity/dragon_age/`, made by `scripts/dragon-age-textures.py` from the Eyrie and wild dragon textures: paler and washed out; darker, drawn toward dusk, with pale healed slashes). Size, flying speed, breath length and breath weight ease from `dragonAge.young*` (0.92, 1.15, 0.7, 0.85) to `dragonAge.old*` (1.08, 0.85, 1.5, 1.3) across the steps: size scales the model and every hit box with the kind's own scale, speed scales vanilla's flight push, the perched breath's phase and cloud last vanilla's 200 ticks times the length (`DragonBreathAgeMixin`), and every breath cloud it makes (the perched breath, a fireball's pool) is that much wider, a fireball's pool lasting that much longer (`dragon.DragonBreathAge`). Applies to the Eyrie's dragon and to wild dragons; young dragons are a creature of their own and never age into adults. Outside the End (and as a prop with no AI) a dragon keeps the age it was given. Game test `ageStepsChangeADragonsSizeSpeedAndBreath`; unit tests `DragonAgeTest`.
