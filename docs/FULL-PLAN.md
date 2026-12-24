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
| Distant Horizons | The End must render under DH 3.4.1 at default LOD settings without custom handling |
| End terrain noise | A 2D term in the final density is worked out once per block column (`endoverhaul:column_cache`), never per block; a 2D term under `interpolated` sits in `cache_2d` |
| Storm deck rebuild | At a big domain's heart only the cells the box budget draws get their growth, strength and glow worked out, taken nearest first from a heap |

Measured 2026-12-20 (weak spots w3-perf, `/mnt/project-files/weak-spots-2026-12-18/w3-perf/perf.md`): the floor noise in `final_density` sat under `cache_2d`, which holds only the last column, while the final density is filled a cell at a time (each block a new column), so it was sampled for every one of a column's 176 blocks and took about half of all End chunk generation. Under `endoverhaul:column_cache` (exact values) 81 End chunks generate 35 to 55% faster. The server tick in a busy Eyrie, a First village and the Overworld by the Threshold Stronghold spends under 3% in this mod; the storm deck's rebuild at a domain's heart is about a quarter cheaper on the CPU.

## Overworld stronghold clusters and End entry

Vanilla ring-based stronghold generation is replaced by a custom structure placement that reads the cluster lattice. Each cluster in the Overworld is one main stronghold at the center and 3–11 satellite structures 250–750 blocks out in a star or hex pattern with noise displacement. The placement implements nearest-structure lookup, so Eyes of Ender and /locate keep working; Eyes fly to the nearest satellite, which makes the safer path the one players find first and the Cluster Chart the way they find the main stronghold.

| Structure | Count per cluster | What it is | Where its portal goes |
| --- | --- | --- | --- |
| Main stronghold | 1 | Full vanilla-style stronghold, with a loose player-owned portal pair in the portal room | Directly onto the Eyrie, inside the dragon's domain. High risk, for players who know what they are doing |
| Satellite structure | 3–11 (most often 5–7) | A small classic stone-brick stronghold (the Threshold Stronghold): stair, corridor, survey library, storeroom with the Cluster Chart, portal room with a 2×2 frame, and four offshoots (guardroom, cistern, map room, cells); a pillager survey camp at its door and pillagers holding the rooms. One in four (`stronghold.deepChance`) is the deep kind they never found: `stronghold.deepDepth` below the surface, stair caved in, unlit, decayed and infested, no camp, no pillagers | A quiet arrival room on the matching satellite island |

### Inside a satellite

The Threshold Stronghold (1.0.0, replacing the Threshold Ruin) sits on every satellite point: a half-buried stronghold in the classic stone-brick style. A stair down from a dug-out gatehouse, a corridor, the survey library, a storeroom whose chest holds the Cluster Chart (a 32:1 physical map of the cluster showing the Eyrie and every satellite at accurate relative positions) and a Keeper's Survey (an End map to the nearest Keeper's dungeon, see below) and a spent Void Altar, and the portal room: the 2×2 Threshold frame on a dais between railed lava pools, a silverfish spawner (config), one of the builders' End-stone murals over it. Pillagers have found it first: a survey camp round the stair's mouth (two tents, a campfire, crates, a cartography table, Illager banners) and a few persistent pillagers, a captain among them (`stronghold.*` config). Where water lies round the mouth (a river, lake or sea over the stair), the camp moves to the nearest dry, level ground within `stronghold.campSearch` (96) blocks, on a grid of `stronghold.campSearchStep` (8). There is no boss in the Overworld any more.

Nothing in it is empty (2026-12-20, structure audit ticket D; config `structureLoot`, chances and counts in the loot tables): the storeroom's and cells' barrels roll `chests/threshold_supplies` (bread, golden carrots, torches, arrows, iron, blaze powder, now and then a pearl, a carved pumpkin, obsidian or a Potion of Slow Falling; often little), the guardroom's `chests/threshold_guardroom` (arrows, spectral and Slow Falling arrows, nuggets, sometimes a worn crossbow), and the map room's two barrels (deep strongholds too) `chests/threshold_survey`: paper, empty maps, ink, amethyst, a Compass at 0.3 (in the End it points to the nearest living Eyrie), a Spyglass at 0.2 (the First give it First-sight) and one of the builders' survey books at 0.35. The survey library's and map room's lecterns each hold a survey book (`lecternBookChance`, 1.0): four short written volumes in the builders' voice (`structure/ThresholdLore`, pages in the lang file, loot function `endoverhaul:threshold_lore`) that teach the frames and the chart, the chained halves and the Keepers, the First's wells, and the builders' vaults and fragments.

The Threshold Keeper is a construct the stronghold builders left to guard their survey: end stone and chains, moved by a crew walled up inside it, with a single Eye of Ender to steer by. Slow heavy melee, a telegraphed chain sweep, a chain pull at range that previews domain grounding, and a vulnerable window after the sweep. It drops a Threshold Key for each player who fought it. Since 1.0.0 it guards the Keeper's dungeons in the End: far out in the Wastes (at least `keeper.dungeon.domainDistance` past any domain's edge, at most one per `keeper.dungeon.spacing` square, its footprint at least `keeper.dungeon.wellClearance` (24) from a First well's Heart), cut into the stone of an island thick enough to hold it under `keeper.dungeon.cover` blocks of rock. A shaft from a broken parapet on the island's top, a corridor with a spawner alcove (a Chainbound Crawler spawner by default, `keeper.dungeon.spawner*`), the Keeper's hall (four banded columns for cover from the Glare, murals, chains and soul lanterns, and two Shellwards standing guard by default, up to three, `keeper.companions.perHall`) and the reward room: the Keeper's vault takes a Threshold Key once from each player and gives it back unbound (the dungeon lies far from any domain, so it opens whichever chained gate the player chooses), with a Rift Gate for each player who fought that Keeper (`keeperHunt.gateNeedsFight`; the fight is saved with the world, keyed by the Keeper's post) and a Keeper's Survey that leads to the next dungeon, beside four of the builders' urns (First's Urns, one stack of loot each). No furniture, no chests or barrels. The Keeper sleeps whole under its floor and climbs out when a player comes near; one put down by a spawn egg or `/summon` climbs out at once, or it would seem not to be there. What moves the construct is a crew of four Shellless Shulkers walled in by its builders ([docs/12](#ecology), "The Keeper's crew"). Extra Rift Gates find them by the structure tag `#endoverhaul:rift_gate_targets` (`KeeperDungeonStructure.arrival` gives the standing spot at the shaft's foot). The 2×2 End frame takes a minimum of two Eyes and a maximum of four, always vanilla Eyes of Ender. With End Remastered installed it takes that mod's eyes instead: random ones, no two alike, already stand in all its sockets but `stronghold.endRemasteredEmpty` (1), and the player adds one of a kind it doesn't hold (docs/14).

The dungeon's look and pace (2026-12-22): a broken arch with a hung lantern stands over the shaft's mouth, so the way down shows from across the island. The corridor asks for a choice: the cocoon's alcove on one side, and across from it the binders' cell, where the Keepers were chained, with two urns to reach past what hatches. The hall sits on two courses of void slate; the Eye is laid in the wall over the far door the Keeper guards, and snapped chains are slung between its columns over its post. The four columns stay as the Glare's cover. The vault's own rolls are 2-3 of Hoard Crystals, a Void Enchantment, Sealed First Liquid, diamonds, pearls or, about one opening in five, the anchored upgrade template.

The Keeper's companions (2026-12-17, Rowen asked for "1-3 similarly themed mobs"; config `keeper.companions`):
- Chainbound Crawler: a Seam Crawler the builders yoked into the Keeper's service (an End Stone plate riveted on, a chain collar and a trailing chain, one green Eye among its slits; the Seam Crawler's rig and clips, with its own heavier walk and a chain lash wind-up, lash and yank since 2026-12-18). The dungeon's spawner makes it. It is not afraid of light and moves steadily (no bursts and freezes), has armour from its plate, and at 3–8 blocks rears for a short wind-up (`keeper.companions.lashWindup`) and lashes its chain at a target still in sight and reach: a yank toward it and two seconds of Slowness, a small copy of the Keeper's chain pull. Drops String, sometimes a Chain.
- Shellward: a Shellless Shulker housed by the builders in a box of the Keeper's banded End Stone, bound with chain, on four stubby feet. It stands shut at its post until a player comes within 6 blocks, hurts it, or the Keeper wakes. Shut it takes a fifth of any damage; to fight at range it opens and charges a small Glare (1.5 s) that only lands if the target is still in sight, so the hall's pillars are the counter, then stays open (full damage) for 1.5 s. Up close it shoves with its shell. When one breaks, the Shellless inside crawls out half the time. Drops End Stone Bricks and Chain, rarely a Shulker Shell. Some stand by End City vaults too ([docs/12](#ecology), "Endermen and Shulkers").
- With the Keeper: hurting the Keeper turns every Chainbound Crawler and Shellward within 24 blocks on the attacker (if they aren't already fighting), the Keeper's rising wakes its Shellwards, and its death breaks them all.

The Keeper's fight (decided 2026-12-14) has three phases.

- **Waking.** It stands dormant at its post until a player comes within 8 blocks or strikes it. The waking blow glances off. It rises for two seconds, invulnerable, and only then shows its boss bar, to players in the hall.
- **Guard.** Slow heavy melee (its fist is drawn back 8 ticks before it lands, on whoever is still in reach), the chain pull at range, and the sweep (its chain burns gold as it winds back, and loose ground jumps all through its reach), after which the Eye is exposed: until it shuts, the Keeper stands still and does nothing. For the pull its chain lights up, then it throws the chain itself at where its target stands; it stays there for what is left of the last 9 ticks, then hauls them in if they are still by it: step aside, or put a pillar in its way and it stops there. Nothing in the fight is drawn on the floor (Rowen, 2026-12-22): the warning is always its body, its chain, its Eye or the ground giving way.
- **Unbound (below 60%).** It sheds its chains. The sweep comes twice, the second quicker, before the opening. Every second pull that catches is followed straight by the sweep. It gains the Chain Slam: both arms go up and the floor round it shakes loose, then everyone standing there is hurt and thrown up. Jump or step out.
- **Bared Eye (below 25%).** It moves faster and its openings last half again as long. It gains the Eye's Glare: the Eye burns brighter as air streams into it, then lets it all go at a target at range and burns them only if they are still in sight when it lands. The hall's 2×2 pillars are the cover.

One move at a time, with a rest between that shortens by phase (`restGuard` 30, `restUnbound` 24, `restBared` 16 ticks).

Arrows and other projectiles do half damage unless the Eye is exposed, so the fight is fought in the hall. If its target leaves the hall or no one fights it for ten seconds, it walks home and heals to the top of its current phase; phases never reset. Every number is a config value.

The fight reads true (audit 2026-12-19, config `keeperCombat`): its melee lands within ±15% of its attack (`meleeSpread`; the iron golem's own roll was 50–150%), and no single blow skips a phase: a guard-phase blow stops just inside Unbound and an Unbound blow stops at 15% health (`lastPhaseFloor`), so the Bared Eye is always fought. Its fist is drawn back for 12 ticks (`punchWindup`; at 8, 21 of 22 punches hit a bot that stepped back on sight, at 12 only 5 of 22, and it won). It has 400 health and its blow does 16 (`health`, `attackDamage`; 120 and 12 until 2026-12-22, when a bot in diamond that never dodged beat it in 17 to 20 seconds): long enough to show its three phases, and standing still in front of it should lose. Its health grows by half for each extra player who fights it (`healthPerFighter` 0.5, up to `maxFighters` 4: players near when it wakes and anyone who hurts it; it keeps its share of health, so phases line up). XP (120), the knockback of the pull, sweep and slam, and the Shellward's and Chainbound Crawler's XP are config values. Shellwards stand shut through Peaceful instead of vanishing. No new phases or bars.

The Keeper hunt (audit 2026-12-19, config `keeperHunt`). A fallen Keeper leaves a Threshold Key for each player who hurt it and is within 48 blocks (`keyPerFighter`, at most `maxKeys` 4), each one only its fighter can pick up; with no fighter near it leaves one key for anyone. Every Threshold Stronghold chest holds a **Keeper's Survey** (`strongholdSurveyChance` 1.0): a map of the End centred on the nearest Keeper's dungeon to the chest's End position, a red X on the hall and the islands round it drawn in from the seed (`surveyPreview`). The Keeper's vault holds another that skips its own dungeon (`surveySkipOwn` 160) and leads to the next, so one Keeper leads to another and each pays its fighters a Rift Gate. The search takes the dungeons' candidate chunks from the seed, thins them with the island test, and runs the start's own ground test on the noise for at most `surveyChecks` (8) of the nearest, within `surveySearch` (12,288 End blocks); it generates and loads no chunk. With no dungeon in reach the survey is a Cluster Chart instead.

### End frames

End portal frames are positional and two-way, like Nether portals. The Overworld frame lands you at 8 × its position, and the return frame in the arrival room brings you back. Frames cannot be crafted or moved, so every entry point was placed by the lattice. If the target chunk is void, vanilla's obsidian-platform logic is reused.

The arrival room on a satellite island holds the return frame, the island's own portal half, a broken frame as a visual hint that portals can be moved, and no hostile mobs. Each satellite's room also tells one of three stories of the Overworld's builders who used the First's old hall (`structure/ArrivalStory`, docs/23): the masons, the surveyors (the room's own cluster is laid out in the floor, a stone for each satellite on about the side it lies) or the ones who waited. Tour `st-arrival`, game test `anArrivalRoomShowsWhatTheBuildersDidThere`. The satellite's portal half is pre-paired with a half on the Eyrie. **Chained only on the dragon's side** (w3-portals, 2026-12-20, Rowen: "they should only be locked from the End on the dragon's side ... since the player doesn't have a key"): the satellite's half was lit and open, so a fresh player with no Threshold Key threw a pearl into it and crossed straight to the Eyrie (since the arrival room's seal below, on by default, that half stays shut until a Threshold Key or the dragon's death); the Eyrie half hangs the chains and will not send anyone back until the link is freed. A Threshold Key used on either half frees that one link early (both ways, and a resummon leaves it lit), so every satellite keyed is one more two-way spoke of the hub; the dragon's death frees every remaining link at once. Nobody is stranded on the Eyrie: its own 3x3 portal is always lit and two-way to the main stronghold's portal room (`EyriePortal`), a short walk from the ring of halves, and a void death respawns in the Overworld as ever. While its link is chained neither half can be mined (both are bound) and no mob walks through it, so the free trip out is not a portable Eyrie teleporter or a funnel for strays. Game tests `aKeylessPlayerCrossesOutToTheEyrieButNotBackUntilTheDragonDies`, `aTrialKeyFreesTheWayBackFromTheEyrie`; smoke "a keyless player crosses a satellite's gate to the Eyrie ...".

**The arrival room's seal** (change plan 2026-12-20, Rowen: the way to the dragon "is locked until the player gets a key from one of the offshoot dungeons, so players learn the mechanics first"; `dragonPortal.lock`, on). With the lock on, the satellite's half to the Eyrie is generated sealed: it shows chains, refuses a pearl ("Sealed: this gate leads to the dragon's Eyrie"), and opens for good when a player uses an item tagged `#endoverhaul:dragon_portal_keys` on it (one is spent; the tag ships empty and the dungeons add the key). A Threshold Key or the dragon's death opens it too, and once a link has been lit a resummon never seals it again. Jade and a right-click name it the way to the dragon's Eyrie, so it never reads like the extra gates on the waystones outside. The main stronghold's End portal still drops players straight onto the Eyrie (`EyriePortal`). Game test `theGateToTheDragonIsSealedUntilAPortalKey`; JUnit `RiftNetworkTest.theArrivalRoomSealHoldsOnlyAChainedLinksSatelliteHalfUntilAPortalKey`.

Routes a fresh player takes (the same table is in the w3-portals PR):

| From | To | How | Key needed |
|---|---|---|---|
| Overworld Threshold Stronghold | its satellite's arrival room | the 2x2 Threshold frame | no |
| Satellite arrival room | Overworld (the same stronghold) | the room's lit return frame | no |
| Satellite arrival room | the Eyrie | the satellite's Rift Gate half, an ender pearl | yes: a Threshold Key (from an offshoot dungeon) takes the chains off, or the dragon's death (with `dragonPortal.lock` off: no) |
| Eyrie | that satellite | the Eyrie half of its link | yes, until the dragon dies (a Threshold Key frees it early) |
| Eyrie | Overworld main stronghold | the Eyrie's lit 3x3 portal | no |
| Overworld main stronghold | Eyrie | the stronghold's portal room | no |
| Satellite | Keeper's hall / shrine / crypt and back | the waystone's extra gates (never chained) | no |
| Keeper's hall | the satellite's Keeper waystone | the far half of the Keeper gate | no |

The arrival court (2026-12-19; docs/07): `arrivalCourt.distance` (30) End blocks out from a satellite's arrival room, on the first side whose ground is near the room's floor, stand the stones of the cut Lattice Gates: a ledge court in one of three forms, the old frame fallen flat into the paving, the First's standing stones, a Wayfinder stone whose rod already points at the nearest First well (within `arrivalCourt.wellSearch`, 12,288; with none, at the Eyrie, never up), and a builders' urn of Architectural Fragments (a Void Well takes them back: docs/07). It reads as the place the First once came back to from the Lattice. Nothing in it is a portal.

The ruins also teach, without words. Wall murals (painting-sized carved panels) show a pearl thrown through a frame, a frame struck with a fork beside a diamond, debris and an eye, and a chain dragging a winged figure down. Every mod item has a one-line tooltip saying what it does. Advancements name experiences ("Grounded", "The Air Clears"; the whole tree is under Discovery below). Nothing explains the lore.

No player is forced into the arena on first entry. Nobody arrives with elytra, so first arrival is grounded by circumstance; the Chain Posts matter on the return trip and in every cluster after the first.

### Discovery: the advancement tree (2026-12-19)

Gameplay audit ticket E: the mechanics a player would never find without the source code get a way in. The End has its own advancement tab, "The First's Home" (`endoverhaul:root`, earned on first entering the End, End Stone background), with 40 advancements under it; Surveyed (find a Threshold Stronghold) stays under vanilla's Eye Spy, since it happens in the Overworld. The titles name an experience, the descriptions say plainly what to do, and nothing in them explains the lore.

- The First: Stones That Waited (stand in a satellite's arrival court) → Their Well (find a First well) → Something Given (a well takes an offering) → What They Give Back (First Liquid) → Through the Lattice (enter the Lattice with Sealed First Liquid); A Scale for the Well (offer a Dragon Scale); A Keepsake (a First Trinket) → First-sight (look through a First-sight spyglass); A Song for the Well (a goat horn a well hears); Seen to the End (watch a Hollow fade); A Life Kept (bring a steadied Hollow to a well, challenge); Returned (lead a Peeled to a well the First still live by); Laid to Rest (kill an Aberrant where the First see it). The Whole of Their Home (walk all ten End biomes, challenge) hangs from the arrival court.
- Domains and dragons: Under a Living Dragon (enter a living domain) → Grounded, Above the Chains (the Potion of Ascent's effect), The Air Clears, Borrowed Breath (bottle an open Breathbloom's breath), Lighter than Air, Elder Rider (tame an Elder Wyrm), Hush (feed a young dragon by hand), A Wyrm of Your Own (feed Breath Gel to a tended Wyrm), Too Young (kill a young dragon), The Domain Falls (slay a domain's dragon) → The Spire's Hoard, A Heart Set Down, The Dragon's Own Wing (a Dragonwing Elytra), No One's Dragon (slay a wild dragon, challenge).
- The rest: The Keeper Falls → The Custodian Falls (challenge); Through the Rift (a Rift Gate crossing); Stored in the Dark (an Ender Relay deposit); Hoarded (steep a Hoard Crystal) → A Slow Battery (a Hoard Crystal set against a placed Drift Crystal or a Lift Pad); What the Moth Became (take the wings from an open Moth Cocoon); A Garden That Floats (a Shelf Crystal Bud grows in a placed Drift field while you stand in it); What the Scutter Found (a Scutter you fed digs up a find); Kept Count (break a stone in which the Onlookers kept your XP); A Patient Rider; From the Void.
- Triggers: vanilla ones wherever they see the thing (location with a structure or biome, inventory_changed, player_killed_entity, tame_animal, using_item, effects_changed, placed_block, changed_dimension), and three of the mod's own, fired server-side by the code that makes the thing happen (`advancement/ModTriggers`, called through `ModAdvancements`; never for a fake player): `endoverhaul:end_moment` with a `moment` (`advancement/Moment`: an unknown moment fails to load), `endoverhaul:well_offering` with an optional item predicate on what the well took (a gift, a small gift or bleached coral; never what floats back), and `endoverhaul:hollow_fate` with `fate` `saved` or `witnessed`. No advancement uses `minecraft:impossible` any more. Goals give 30 XP, challenges 100.
- Jade lines added the same day: a Hollow (how much of it is left, and that a freed mote would steady it; or steadied, lead it to a well), a Peeled (it can be leashed, and where to take it), a Wyrm Egg (its cracks, whether it is warm enough to go on, and whether it was set down by hand), a tended Wyrm, and a young dragon (calm after a meal, or skittish). Recipe viewers get a Hollow page on the Bottled Void Mote and a Cluster Chart page on a Filled Map named for it.
- Tests: `AdvancementGameTests` (every advancement loads, its parent exists, it is in the End tab, its text is in the lang file, no criterion is impossible, every moment has an advancement; each custom trigger through a real hook: bottling breath, a well's offerings, a Hollow witnessed and saved, a young dragon fed, a Hoard battery set, a bud grown in a home field, a fed Scutter's dig; every info page has its text).

## Dragon domains

A domain is the dragon's territory: a circle of \~8,000 End blocks around the Eyrie covering every satellite. It is an ecosystem, not an obstacle, and it is where the End feels most like the vanilla End. Players arriving by any stronghold portal arrive inside one.

### The domain registry

Biomes are baked at worldgen and cannot change when a dragon dies, so domain state lives in a runtime registry, not in biome tags. For each cluster it stores the center, radius, state (active, cleared, resummoned), the tick it was cleared or resummoned, and the Roost's extent. Any biome can carry the domain effect; the registry decides whether it currently does. Every system that cares (grounding, breath generation, Relay scoping, Grazer survival, coral, First spawning, city decay, the Destabilised effect) asks the registry "is this position in an active domain, and how old is it" and nothing else.

### Wild dragons and the life value (1.0.0)

About one cluster in two (`lattice.wildChance`) also holds one or two wild dragons (`lattice.wildMax`) besides the portal dragon on its Eyrie. Each wild nest is a seeded point out past the cluster's own domain (deterministic from the seed, so world gen raises a small island under it, `wildDragons.islandRadius`), clear of every other domain by its own reach and of the line halfway to every neighbouring cluster, so two clusters' wild dragons never share ground. A wild dragon is the cluster dragon in a smaller, weaker form (`wildDragons.renderScale`, `wildDragons.health`; the server sets the scale and syncs it, so the model, the dragon's own box and its head, neck, body, tail and wing hit boxes all shrink by it, the parts placed at vanilla's offsets times the scale, and melee, arrows and its wing knockback hit what is drawn): it rises over its nest when a player first comes within `wildDragons.wakeDistance`, and its nest is laid then (`dragon/WildNest`, its shape in the pure `dragon/RagwingNest`, 2026-12-22): a rim of whole chorus boughs and long bones (`wildDragons.nestRadius`, `nestBones`) laid over each other, higher behind the dragon and one course low where it comes and goes, a few ends sticking out, leaning with the hillside it lies on; chorus litter and scales inside, a bare middle, and what it stole from the cities (`nestSpoils`: Hoard Crystal, purpur pillars, an End Rod, one urn with `pots/ragwing_nest`). Its fire is smaller than an Eyrie's (2026-12-23): the burnt ground lies under the nest and runs out before its low side, `wildDragons.nestBurn` (0.5) of an Eyrie's reach, so the island stays End Stone (it used to be dark from edge to edge). Where it comes down hard and drags to a stop, always before the low side, its claws tore `wildDragons.nestLandings` (2) sets of three furrows a block deep (`RagwingNest.furrow`, laid with the burn by `worldgen/BreathScourFeature`). World gen keeps that ground free (`EyrieGen.onWildNest`): no city, Cathedral, crystal spire, Relay, arena, cave mouth or Chain Post stands on it. It is not the portal fight: no boss bar, no Heart or Head or egg, no links snap, no Free the End or Monsters Hunted credit and none of vanilla's 500 death XP; it drops `wildDragons.membranes` Wing Membranes, `wildDragons.scalesMin..Max` Dragon Scales and `wildDragons.xp` (400, less than an Eyrie dragon's repeat kill; both grow with the fighters, `dragonCombat.*`) XP on its nest. While it and a player are both within `roostRadius` of its nest it sheds a Dragon Scale there now and then, as often and up to as many as the Eyrie's dragon (`scaleShedMin..Max`, `maxLooseScales`). Every wild dragon has a full domain of its own (`lattice.wildRadius`, 150 Overworld blocks): its own registry entry (ACTIVE, SLAIN), Chain Posts and grounding, breath, the storm deck and domain weather, synced to clients like the Eyrie's, and a breath zone round its nest like the Eyrie perch's (48 to 96 blocks, noisy, `eyrie.breathZone*`): no flora, no natural spawns, and burnt ground near the nest. Wild dragons ignore other dragons. A slain wild domain destabilises like any dead domain (its posts crumble, its coral bleaches, the First colonise it, counted apart from its cluster's own domain) and, having no perch, Heart or pillars, it can never be resummoned. It recovers by itself instead (Claude's design call, 2026-12-18, in line with "after a kill the alive look fades over days"): `wildDragons.returnDays` (7) in-game days after the kill, once no player is within `wildDragons.wakeDistance` of the nest (checked every `wildDragons.returnCheckTicks`), a new wild dragon takes the nest, as long as its Brood Heart lies there ([The dragon](#the-dragon); broken, that nest is empty for good and never laid again) (`ClusterFights.tickReturns`; pure rule `DomainLife.wildReturnDue`). The domain is ACTIVE again from that moment, so its life is full at once, any egg seeding is cleared, its Chain Posts re-stabilise over time (the timed replant and the dragon's own), its coral and Destabilised creatures recover, and the dragon itself rises over the nest the next time a player comes near, as the first one did. A First colony that moved in stays on as neighbours (no conversion, unlike a resummon), though no more colonists arrive. The registry keeps each slain wild domain's cell and nest number (`DomainRegistry.wilds`, saved with it) so the server finds the nest again. `wildDragons.returns` false keeps a slain wild domain dead for good, short of a placed Heart sheltering a patch of it. Game test `aSlainWildDomainGetsANewDragonAfterReturnDays`.

**Young dragons (docs/20, built 2026-12-19).** An old wild nest (its dragon `youngDragons.minAgeStep` age steps old) settles one or two young dragons on islands at the rim of its domain, on the side away from other dragons, each with a small domain of its own (`youngDragons.radiusShare` of a wild one's) that never overlaps another dragon's; no fit, no young. Young domains are kept in the domain registry, not the lattice (world gen never sees them), and the server's domain questions (`Domains.at`, `livingAt`, `sources`, `layerNear`) take them in by the one nearest-edge rule, so they give life, breath, weather and (through the posts the young plant) grounding, and go to clients with the other domains. When the parent dies its young scatter and their domains fade over `life.fadeDays`, then are forgotten. Details in [Open questions settled, Dec 18](#open-questions-settled-dec-18).

Life comes from living dragons. The **life value** (0..1) at a spot is the sum over every dragon's domain, capped at 1: full out to 70% of the domain's radius (`life.full`), halving every 5% of the radius past that (`life.halfStep`), nothing past 105% (`life.cutoff`). When a dragon is killed its domain's life does not vanish: it fades to nothing over `life.fadeDays` (3) in-game days from the kill time the registry keeps. Biomes stay fixed at world gen; the life value decides how alive a place looks and sounds now. The Grove's haze, the breath particles under the cloud, the domain's ambient bed (down to `life.loopFloor`) and its additions (`life.additionsMin`), Breath Moss creeping, the domain music (from `life.musicMin`), and Breath Grazer and Wyrm spawns (none below `life.spawnMin`, fewer as life thins; they keep spawning through the fade, not only in an ACTIVE domain) all follow it, so a killed domain fades over days instead of snapping off, and a domain's edge thins out instead of ending on a line. Server code asks `Domains.life(level, x, z)`; clients get the nearby domains from the domain sync and work out the same sum (0 outside the End, and the list is cleared whenever a player leaves the End, so no haze follows them home). Whether a spot is *in* a domain has one rule for every system (`ClusterLattice.domainAt`): the domain, main or wild, whose edge lies farthest outside it.

**The egg re-seeds a slain domain (audit F, Rowen 2026-12-18).** A vanilla Dragon Egg set on top of a placed Dragon Heart inside a slain domain (main or wild) slowly brings that domain's life back with no dragon and no fight: the domain's strength climbs from whatever its fade has left, evenly, to a living domain's full life over `life.seedDays` (5) in-game days (`domain.DomainSeeding`, counted by the server every `life.seedIntervalTicks`; the pure maths is `DomainLife.seedAdvance`/`seeded`). The seeding is kept in the domain registry beside the kill time, so it is saved and goes to clients with the life sources like any strength; taking the egg or the Heart away stops it and keeps what was won, and putting one back carries on. Only the life comes back (haze, breath, ambience, music, Grazer and Wyrm spawns): the domain stays slain, so its posts do not hold, its storm does not return and Destabilised creatures are not saved by it. Portal particles rise from the egg while it seeds, Jade shows the Heart's progress, and the egg's tooltip says what it does. A resummon (Heart on the perch plus crystals) is the other road: a living domain is never seeded, and a change of state (the resummon, a later kill) clears the seeding, so the two do not stack.

### The boundary

The domain is a cloud. Dragon's breath hangs as a cloud layer over the whole region at a mean height of Y 160 (config), visibly denser toward the Eyrie and thickest near the edge. Reaching the cloud is the boundary test.

The cloud breathes. Its height follows a breath tide tied to the moon: highest (Y 176) at full moon, lowest (Y 144) at new moon, sliding between them through the cycle. A low tide brings the Chain Posts' ceiling down and makes climbing out easier; a high tide pushes it up. Players who read the moon plan their crossings around it. Every system that uses the cloud height (grounding, Ascent, breath generation) reads the current tide rather than a constant. A faint dome-like distortion marks the edge from outside, and leaving an active domain fires the advancement "The Air Clears".

### Chain Posts and grounding

Grounding is not a field. It comes from Chain Posts: sculk-sensor-like placed objects scattered through the domain, densest near the Eyrie and along the dragon's routes. When a player fall-flies below the cloud layer within range of a post, its chains animate out with a distinct downward trail, the dragon roars, and the player is dragged to the ground; the advancement "Grounded" fires on the first drag. Short bursts of flight are possible; sustained flight is not. Above the cloud layer there is no grounding, so climbing above the clouds is a skill-based exit, and the Potion of Ascent is the fast route to it rather than a separate bypass.

Posts are breakable. Clear every post in an area and that area is free to fly in, until the dragon replants them on its patrol. This is the middle path between killing the dragon and walking, and it gives the dragon a job. When a domain clears, all posts go inert and crumble. Post range and density are config values and the two main balance levers for the domain.

A grounded player's way across the void is the large Void Drifter: a ridden Drifter crosses the void-tear ocean between islands, inside domains and across the Wastes alike, without triggering Overworld transport. Domain terrain is also denser than vanilla's outer islands, so ender-pearl hopping between neighbors is possible.

### Breath

No breath settles on the ground of a living domain (Rowen, 2026-12-22: the random patches looked bad; the ambient clouds, the dragon's flight trail and the Grazers' clouds are gone). A glass bottle on an open Breathbloom fills with dragon's breath and shuts the bloom for `breathbloom.spentTicks` (a day; broken and replanted it stays shut, a newly planted bud opens after the same day, and a Dragon Storm opens them all early), so a player can still farm breath without killing anything, accepting the Chain Posts as the price. Breath on the ground now means the dragon's own attacks, or the breath storm after its death.

**The storm deck is drawn from a cached mesh (2026-12-18).** The deck's boxes (up to `deckMaxBoxes`) are worked out a few times a second; each rebuild uploads them to the graphics card once, with every face a box may show before the next rebuild, and a small shader (`storm_deck`) glides them with the drift, heaves and swells them, thins them near the eye and keeps only the faces turned to the camera, exactly as the old per-frame boxes did, before the same see-through layer is laid over the world at `deckLayerOpacity`. `deckCachedMesh` false builds them every frame as before (the same look), and so does a shader that fails to load. With an Iris shader pack in use the deck is drawn after the pack has finished the frame, against the world's depth, from the same mesh and through the same see-through layer as without a pack (`client/PackPass`, `shaderPackPostEffects`; see the Iris row in docs/14); only with that off are the boxes drawn inside the pack's pipeline, straight over the world, each at `deckLayerOpacity`. The deck follows the player's own Clouds setting, not the one a pack reports (Iris turns Clouds to Off for any pack that draws its own clouds, which hid the deck under Complementary, BSL and MakeUp; 2026-12-19). `deckTimingLog` logs what drawing the deck costs per frame.

**The clouds are lit by their own shape (2026-12-22, Rowen: "improving cloud visuals a bit").** The boxes are drawn as flat faces, and laid over the world like that they read as panes of coloured glass. When the layer is laid (`client/CloudLight`, shader `cloud_layer`), each pixel is now lit by the layer's depth round it: folds between heaps go dark (`look.clouds.folds`), crests catch a pale light (`crests`, `crestColour`), soft patches break up the faces (`billows`), and the cracks where two soft-edged faces meet are closed. A cloud is solid inside and soft at its edge (`body`), each box is darker at its foot (`footShade`), the boxes' edges run into each other over a few blocks, so a heap reads as one (`soften`, `softenSize`), far clouds melt into whatever sky is behind them (`airDistance`), land the fog has hidden hides no cloud behind it (it stood there as a hole of the sky's colour; not in the deep layer, under a fluid or to the blind), and a cloud thins where it meets the land instead of ending in a line (`contact`). It works on the picture, so it costs the same for any number of boxes, and it is the same for the domain's deck, the sky layer's banks and the storm sea, with or without a shader pack or Distant Horizons. `light` 0 lays the clouds flat as before. The green now comes in whole crowns with a few strays, not strewn evenly. The nearest masses of the far wall get smaller heaps on their shoulders, as many as the box budget leaves room for, so a storm seen from outside its domain stands up in heads, not pillars. What stands within 32 blocks of the eye (half of `look.clouds.nearLand`) shows through a cloud before it (`nearLeft`, 0.15 of the cloud stays), and less so out to 64: a storm bank that drifted through the Starward Observatory's arena hid the whole fight.

**The far storm towers (weak spots 2026-12-18).** From 600 blocks and more outside a domain its storm read as a low bank: every far mass was drawn as one flat box as wide as it, and the bank stood a quarter of its height at the rim. Now a lone box standing for a far mass keeps the mass's own proportions (a tower stays a tower), the bank stands half its full height at the rim (`deckWallHeight` 260 at the heart), more of its heaps rise as towers on stems as broad as their heads, and a mass pulled in from past the drawing distance also stands taller than its true height by `deckWallRise` (0.4; 0 is true height), as `deckWallLoom` already made it wider. A tall far mass now takes two or three boxes instead of one, all inside the far wall's share of `deckMaxBoxes` (at most half), drawn by the same cached mesh and per-frame fallback.

**The storm fills the sky over the Eyrie (2026-12-22).** Every cell of the deck drifts in to the centre, so over the Eyrie they stood ten and more times as close as anywhere else, the box budget was spent a hundred blocks from the eye, and the stronger the storm the smaller its patch of cloud: from the ground a Dragon Storm looked like clear sky. Cells are now thinned as they come in, to at most `deckCrowd` (1.6) times the domain's mean, and the more cells are in view the nearer in they turn to fewer, bigger boxes, so the same `deckMaxBoxes` reach the horizon.

**The storm breaks when its dragon dies (2026-12-22).** It used to vanish in one frame. Now a hole opens over the Eyrie and widens until it passes the rim (`domain.stormBreak.breakSeconds`, 180), its torn edge flickering with lightning, and the stars show through; behind it hang pale scraps of cloud that thin away as the domain's life fades (`life.fadeDays`). The dome at the edge goes when the hole reaches it. A dragon that rises again (a resummon, a wild return, a young dragon settling) closes the storm from the rim in to its Eyrie (`gatherSeconds`, 120). A storm turned round half way goes on from where its hole stood, and the scraps come back a little at a time. Pure maths in `domain/StormBreak`, a function of the kill or rise time the registry keeps, which goes to clients with the layer (`DomainSync.Storm`); only the look lasts, nothing else counts a breaking storm as a living domain (`Domains.stormSeen` against `layerNear`).

**A Dragon Storm on the ground (2026-12-22).** Wind lifts dust off the land in gusts that roll in toward the Eyrie, so in a storm the dust shows the way there (`weather/StormWind`, `client/StormGround`, `weather.stormGround.*`). Each purple strike is told `strikeWarnTicks` (30) ahead: violet sparks climb from the spot and the cloud over it lights up, then the bolt lands with a burst of sparks and dust and the dark land flares violet for a moment (not with Hide Lightning Flashes on). The strikes still hurt nothing.

**Hearts breathe clouds (1.0.0, V1-F).** A placed Dragon Heart breathes out breath clouds: the server sends every player the Hearts placed in their dimension (`domain.HeartSync`, the nearest `heartClouds.maxHearts`), and the client keeps `heartClouds.cells` storm cells round each, born small at the Heart and drifting out on a slow curl to `heartClouds.radius` (96) blocks over `heartClouds.cycleTicks`, gathering and thinning as they go (`domain.HeartClouds`, pure, a function of world time so every player sees the same breath). They are drawn with the storm deck's see-through boxes. Inside a domain they join the deck at its height and feed it: the deck's own cells near a Heart are shaped at up to `heartClouds.deckFeed` more storm strength, so the deck heaps up round a hearth; elsewhere they gather `heartClouds.height` blocks over the Heart at `heartClouds.density`. The Hearts' cells have their own share of the build (`heartClouds.cellCap`, 512, nearest kept) beside the deck's (`heartClouds.deckCellCap`, 4096), and cells are built nearest first, so many Hearts never crowd out the near deck. The client forgets the Hearts on log out. Clouds Off hides them.

### The Roost

The inner zone around the perch, 64–96 blocks, is Sphere 3 at full strength while the dragon lives: Breath Grazers in herds, Wyrms in the breath, Domain Coral on every surface, Stabilised Chorus. Over it an End storm, which vanilla never had: visual-only lightning striking the pillars and the perch, intensifying as crystals fall. The Roost is where the dragon's XP falls, where its scales shed, where the vault sits under the perch, and where the storm collapses into the breath storm when it dies. It is the most dangerous and most valuable place in the cluster, and it is the same place.

### Endermen

Two cheap, lore-bearing changes apply everywhere Endermen exist: eye contact becomes a threshold (about a second and a half of staring, `endermen.stareHoldTicks`) rather than an instant trigger: an Enderman that feels your stare stops and looks back at you, and if you keep looking it attacks, and a dragon head worn as a helmet or held in the offhand makes nearby Endermen treat the player as invisible at standard range. Phased movement is cut. The Enderman language is handled in the sound plan, as reversed First speech, not as a mechanic.

## The dragon

Every cluster has its own dragon and its own fight. Vanilla's dragon fight is a singleton hard-wired to the End's origin, so the fight controller is rewritten per cluster from the start: pillars, crystals, a boss bar scoped to players inside the domain, the perch, the kill, the resummon. The vanilla dragon is cut. Its pathing and phases are hard-wired around (0, 0), so every cluster's dragon is a new entity: the vanilla model, textures and attack set (strafe, charge, breath, perch), with its own voice, on an AI written for a moving centre, a patrol route and a perch cycle. In a fight it breathes twice on its perch, not vanilla's four times, before it takes off again (`dragonAttacks.perchBreaths`; 2026-12-22: four kept it sitting 48 seconds at a time, two about 28). The vanilla dragon never spawns in this End. The fight is vanilla-style with the domain and crystal mechanics layered on, and it is never required to use the Eyrie as a hub; keys do that one link at a time. The dragon is not static: it patrols and perches on a cycle, its flyovers thicken the breath along its routes, and it replants broken Chain Posts, one every few minutes along its route.

The design goal is that a server argues about whether to kill it. The living dragon gives services; the kill gives objects. Neither is the wrong answer.

### The four dragons (Rowen, 2026-12-22)

Each kind has a name, a silhouette and a manner of its own, on one shared set of bones (`scripts/models/dragon_rig.py`).
Ids and config keys keep the old words.

| Name | In the code | Told apart by | Manner |
|---|---|---|---|
| Eyrie Sovereign | `cluster_dragon` | Crown of tines, spiked shoulders, a mace on its tail; black and purpur | Vast and unhurried |
| Ragwing | `cluster_dragon`, `isWild()`; model `wild_dragon` | Ram's horns, frills, a mane of quills, torn wings; sand grey and violet | Quick, wary, always looking |
| Veilwing | `sky_dragon` | Very long narrow wings, a second small pair at the hips, one tall sail of a crest, two long tail ribbons; storm blue | Calm, seldom beats its wings, aloof on a perch |
| Eyas (a Ragwing's young) | `young_dragon` | Round and bare-bellied in loose white down, great dark eyes, big ears, a nestling's pale gape, egg tooth, wings too short; cream and lilac (`eyas.py`, `eyas_anims.py`) | Too fast, too big or late: practises its wings, chases its tail, sneezes, begs, slips in its glide, naps |

#### Where they come from: the Brood Heart (Rowen, 2026-12-23)

"Continue to respawn when their nest", "but give players the ability to destroy that". Ragwings, Veilwings and Elder Wyrms each
live by a nest, and in it, against the hoard or the rim, lies a **Brood Heart** (`home/`, art `scripts/brood-heart.py`): a pale
egg broken open over a cluster of cyan crystal. The Eyrie Sovereign has none; it is resummoned.

- **Its owner lives**: bright, a slow beat (`homes.beatLiving`).
- **Its owner is dead or tamed**: dim, a beat that quickens until the next one comes: a Ragwing after `wildDragons.returnDays` (7) in-game
  days, a Veilwing after `homes.veilwingReturnDays` (20), an Elder Wyrm after `homes.elderWyrmReturnDays` (20). Of a pair, both must be gone.
- **Broken**: nothing ever comes to that nest again. A living owner goes for whoever did it (`homes.heartAngerTicks`) and stays until it is killed.
- **Silk Touch** takes it along. Set down within `homes.heartReach` (8) blocks of another empty nest of its kind it brings that nest to life, and the wait
  starts anew. No explosion, dragon or Wither breaks it.
- Homes are saved with the world (`Homes`, pure state in `HomeState`): everyone meets the same creature, and its wounds last.
- An old domain without a large chorus tree near has an Elder Wyrm but no nest, until a player comes near one that will do.
- Checks: `BroodHeartGameTests`, `HomeStateTest`, `-PsmokeOnly="Brood Hearts"`, `scripts/tour.sh st-brood`.

### What a living dragon gives

| Service | How | Status |
| --- | --- | --- |
| Falling XP | While flying inside the Roost the dragon trails XP orbs. Standing in the most dangerous part of the domain is paid for: `roost.xpTrailValue` (4) every `xpTrailInterval` (100) ticks, about 290 an hour, the steadiest XP in the End (2026-12-20) | Accepted |
| Dragon Scales | Shed one per perch cycle (every 5–8 minutes). 30–60 minutes of farming matches a kill's drop | Accepted |
| The Roost | Sphere 3 at full density, the storm | Accepted |
| Heal-spill XP | Each crystal heal spills XP around the pillar | Built (2026-12-18): each time a crystal mends the dragon, `dragon.healSpillXp` (3) XP spills as up to three orbs on the ground `dragon.healSpillRadius` (8, three quarters to all of it) from the crystal round its pillar's foot (the crystal itself where that side is void), at most every `dragon.healSpillInterval` (40) ticks per dragon (`ClusterDragon.spillHealXp`, from vanilla's heal via `DragonCrystalRingsMixin`). Game test `aHealingCrystalSpillsXpRoundItsPillar` |
| Farms | Breath Grazers, Wyrm scales, Domain Coral, intact Domain End Cities | Accepted |

Crystal tempering (an item in a pillar-top cradle, raised one enchantment level by the healing beam) was cut on 2026-12-15: interesting on paper, bad to play. Void Enchantments and Overcharge already cover power past max. See [The maybes, reworked](#the-maybes-reworked).

### What the kill gives

| Object | What it does | Status |
| --- | --- | --- |
| Dragon Heart | One per kill. Required to resummon and not consumed by it. A spare heart placed anywhere projects a \~48-block mini-domain: breath, Grazer survival, coral, stabilised chorus, and it restores Destabilised creatures that reach it | Accepted |
| Dragon Head | Guaranteed drop; the Enderman pacification item becomes a boss reward rather than a lucky ship find | Accepted |
| Dragon Wings | Two wing membranes. Combined with an elytra: the Dragonwing Elytra, which Chain Posts and the sky chain (docs/22) ignore. Base durability 864 (twice an elytra), burned 4× faster inside an active domain, repaired only by wing membrane (50%) or Dragon Scales (25% each). A vanilla Elytra also mends in an anvil with Wing Membrane or Wyrm Scale, besides Phantom Membrane (item tag `endoverhaul:elytra_repair`, mixin `ElytraRepairMixin` on `ElytraItem#isValidRepairItem`, 2026-12-18) | Built (37q) |
| The Eyrie Vault | In the vault pod at the top of the Eyrie Spire (moved from under the perch on 2026-12-16), keyed to a Dragon Scale. Vanilla vault rules: opens once per player, ejects items, no screen. Opens only after that cluster's dragon dies; resummon does not reset it. Loot: always one loose Rift Gate pair, one Drifting Ender Eye and one Sealed First Liquid (w5 audit ticket A, 2026-12-20: the dragon's reward leads out of the domain; the eye finds a well past `firstWells.wayfinderRange` and the drink carries its drinker 7-8 km out to the nearest one, docs/07), plus two rolls from Void Enchantments, the End trim template and Dragon Scales, and a 12% chance of the music disc "Lattice" | Accepted |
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

The dragon egg is a trophy and a tool rather than a key: crafted with an Eye of Ender it becomes the Draconic Compass pointing at the nearest living dragon, and held in the offhand it pulses faster as you approach one. Set on a placed Dragon Heart in a slain domain it re-seeds the domain's life over `life.seedDays` days, the no-fight alternative to a resummon (see [Dragon domains](#dragon-domains)). A dragon pet is out of scope.

Vanilla instruments in the End (2026-12-18): a plain Compass (not lodestone-bound) points to the nearest Eyrie whose dragon lives (its perch; `DragonSense.nearestLivingEyrie`), which the server sends each player in the End every `egg.eyrieSyncTicks` (40) when it changes (`dragon.EyrieSense`); with none in `senseCells` it spins as before, and a lodestone compass is untouched. A Clock in the End shows the Overworld's time of day (the End's day time follows the Overworld's; `item.EndInstruments`, `client.EndInstrumentsClient`). Both have a tooltip line and switch off with `egg.compassFindsEyrie` / `egg.clockInEnd`.

### Built (2026-12-16, overnight build)

- No exit portal (T2): the nest is not a portal. Nothing lights on the kill and the resummon has nothing to close; one block of bedrock, flush in the floor of the nest's hollow, is the perch and the Heart's pedestal (round 3, 2026-12-17: the post is gone). The crystal pillars scatter loosely between `pillarRingRadius` and `pillarRingMax` (38 to 190 blocks) from the perch, each walked inward off void and other structures, and the dragon heals from any of them.
- The nest (T13): trees cleared round the perch, a rugged massif rather than a dome or a cone (weak spots 2026-12-18; ticket "nest", `dragon.NestMassif`, config `eyrie.massif*`): its footprint stretched along a long axis and lobed by a slow angular noise, one side breaking off as a cliff (End Stone with its Void Slate strata showing) while a long gentle skirt runs out to one side across from it, a sub-peak standing off the hollow higher than its rim with two lower shoulders out to the sides, the whole mass leaning toward the sub-peak, buttress spurs running down the flanks with gullies cut between them from the crown, and broken shelves of ledges (`terraceStep` apart, bare Void Slate risers) in a few sectors only, so its outline changes as you walk round it; and never a lopsided pyramid from any bearing (ticket "nest2", `NestMassif.Relief`, config `eyrie.massifWarp`, `massifCurve`, `massifUndulation`, `massifKnolls`, `massifLedgeWander`, `massifLedgeBreak`, `massifBench`, `massifHorn`, `massifKnobReach` and their scales): the whole massif pushed about by a slow noise so its ridges and spurs wander, each bearing's slope swelling into a rounded brow or sinking into a hollow part way down, mid-frequency swells and hollows over every flank, the sub-peak a crag with a second lower horn beside it, a bench part way down and a sloping shoulder below (never one straight edge from crown to foot), a lower rounded knoll across the hill from it, and the shelves' ledges wandering up and down along their length and broken off each in its own places, unevenly steep (never level stripes); unit tests bound the share of planar flank, straight slopes and straight outline over 200 nests; the north breach and scree spur stay clear of all of it; two or three tors of Obsidian or Void Slate standing out of the flanks, an uneven lip of single-rock fangs round a clear scorched hollow, and one clean rock from afar (2026-12-23; five blocks in patches had made it a speckled heap): End Stone with beds of Void Slate two thick and ten apart that the hill's skin follows, so each is one level dark line all round it, a crown of slate at the lip and tongues of scorched rock running down from it; the breath zone's own burn begins only past the hill's foot (`EyrieArenaPiece.roost`); great ribs (`eyrie.nestRibs`, 9; one in four snapped) standing round the hollow and curling in over it, open at the breach and over the socket, and the dragon's hoard (`eyrie.nestSpoils`, 11: Hoard Crystals, First's Urns with loot `pots/eyrie_nest`, purpur drums and carved stones of the End Cities) heaped against the back wall, across from the breach, so a thief has to pass the sleeper (2026-12-22); the stair the First climbed to serve the dragon (2026-12-23; `EyrieArenaPiece.stair`, maker: docs/23), from the ground under the Spire's broken bridge up to the north breach: End Stone Brick treads five wide between Purpur kerbs, a block a step, cut into the hill where it stands higher, its treads and kerb worn away in places and clawed across once down to the slate (the hill also slopes down to the Spire's ground now; it used to be cut off there in a wall, with the way up ending at its top), pillar shards, Scale Piles on Worn End Stone (broken, one gives a single Dragon Scale; Silk Touch takes the pile, 2026-12-18), crystal cradles (an amethyst cluster between End Rods, never a crystal that would heal the dragon). The pillars stand further out with a gap facing the Eyrie Spire. Dragon fireballs scorch End Stone. The Eyrie Spire's lower tower is pale End Stone Brick over a Void Slate root with its ribs dark on it, and its door, steps, pylons and forecourt are pale too, stained by old fire (2026-12-22: it was one black mass against the sky). The Eyrie Spire's back, toward the perch, is worked as its front is (weak spots 2026-12-18): stepped buttresses under the gallery either side of the bridge, slits through the lower wall, the upper tower banded in Void Slate across its back with a corbelled cornice and a row of slits over the mural, a broken balcony hanging on corbels (its fallen end lying on the gallery below), and a corbelled bartizan with a slate cone and an End Rod breaking the upper tower's outline.
- The breath zone (T13, Rowen 2026-12-17): round every perch and every wild dragon's nest (V1-A), in every biome, the dragon's breath hangs too thick for anything to live. Within a radius that wanders round the perch with low noise (48 to 96 blocks, about 64 most often, differing per Eyrie by luck) and fades out across a loose ragged fringe, no trees, chorus, flora, coral, moss, sprouts, Driftvine or void-tendrils grow and no creature spawns naturally (the dragon and its fight's mobs still come). The ground is burnt, and reads as burnt from the air (weak spots 2026-12-18, `dragon.BurnPattern`): a dark core of Scorched End Stone round the perch, burn fans thrown out from it (`burnFans`, up to `burnReach` of the radius) and streaked into rays pointing away from the perch, fading through Crusted End Stone, and a bleached rim of Worn End Stone (`burnRim`) in from the zone's ragged edge, all in large contiguous patches with no lone stray blocks (a column whose four neighbours all differ takes their mark). The Roost's own ground round the hill takes the same pattern, so the fans run on unbroken from the hill out into the zone, and a faint haze of breath motes drifts there, so the ground about a fight is bare. Config `eyrie.breathZone*`.
- Arrival (Rowen, 2026-12-22): a new dragon (portal or wild) appears in open sky `dragon.arrivalHeight` over its nest, under the breath cloud, circling clear of every tower and hill. It waits there until a player has it in sight, then turns in from the side where the nest's rim leaves it most room and settles on its perch. It comes only once the land round the nest has loaded, since its height is read from it. Hit on its circle, or on the way down while still well above its perch, it breaks off and fights from where it is.
- Landing and dying: every landing goes over the nest's hill, not through it, then sinks straight down (`dragon.glideClearance`, `dragon.settleSpeed`); one begun under an overhang slides out from under it first (`dragon.overhangReach`). A dragon killed in the air flies home the same way to die over its nest; nothing (an anchor's chain, a stagger, the end of a hunt) puts it back in the fight at 1 health, and after `dragon.deathFlightTicks` it dies where it is.
- The dragon at rest (T13, T13a): unprovoked it sits curled on its perch, stirs, stretches and roars at the sky now and then, gets up quietly to fly its circle or patrol and lands again. A player's hit, a crystal a player breaks, or a step onto the dais wakes it into the fight; it calms after a minute without provocation.
- Its temper (Rowen, 2026-12-22: the dragons' behaviour must read as a big animal's): calm on its perch it notices a player within `dragonMood.watchRadius` (sneaking, `sneakShare` of that): asleep it gets up, watches them for `noticeTicks` and lies down again if they do no harm; one within `warnRadius` it stands over and growls at every `warnEveryTicks`, until they back off or step onto the dais. None of that is a fight. Every dragon (Sovereign, Ragwing, Veilwing, Eyas) turns its head to what it has its eye on: whom it fights, hunts, warns or visits, else now a player, now another creature, now nothing (`dragonMood.glance*`, `youngDragons.watchDistance`; `dragon.Gaze`, `dragon.DragonMood`).
- What its blows do (2026-12-22): in diamond with Protection III the biggest of a whole test fight took 1.6 health, so none was worth dodging. At Normal, before armour: Starfall Dive 16 where it lands and 7 in its shock (were 10 and 4), Tower Sweep 14 (8), Talon Rake 13 (8), a thrash 9 (6), a Downdraft beat 3 (2). Its breath armour does not stop (only Protection does), so it rises less: Breath Sweep 7 a second (6), an Abyss orb 5 (4), a spiral arm 5 (4). Each has its wind-up and its way out; a Ragwing does `wildDamageScale` of them.
- The body does the blow (2026-12-23): where a hit lands is where a part of the dragon is seen to land, at that moment. For a Tower Sweep it rushes in (`rushSpeed`) to `towerSweep.strikeDistance` of the tower's middle, or as near as a thick tower lets it, and spins its tail through the climbers, then backs off. In a Talon Rake it runs low with its claws in the ground; a Downdraft is thrown by one full beat of its wings each time; a Starfall Dive ends with it down on its belly in the crater, getting up while the shock runs out; on a chain it thrashes with its whole body (clips `tail_swipe`, `rake`, `downbeat`, `crash`, `thrash`). Its threat on the ground brings the tail down at 0.95 s and the forefeet at 0.72 s, with a thud and dust at the part itself (`anim/motion/Landfall`, `client/ClipFalls`; a unit test holds both to the model's real shape). The Ragwing and Veilwing share these. Film: `scripts/film.sh dragonblows ragwingblows`.
- A Talon Rake begins in open air (2026-12-23): of twelve ways over its target it takes one whose start has room for its whole body, with the least rock along the pass, the nearest to its own way first. With rock at every start it picks another attack. On the First's stair it used to pick a start inside the hill and bob above it for up to 14 seconds.
- A charge off the perch (2026-12-23): where rock stands over its nest it takes off first and charges from the air. It used to wind up against that rock and hang in it for seconds (seed 42).
- Between its attacks (2026-12-22; `dragon.DragonAttacks.Beat`): before a string it now and then hangs in the air, its eyes on whoever it goes for next, growling (`dragonAttacks.sizeUpTicks`, `sizeUpChance`; it takes no time from the player's window, being its last part), and once in a while thinks better of it and rests again (`secondThoughtChance`). Heavy blows then (`recoilShare` of its health within two seconds) throw it off its line before it catches itself on its wings, at most every `recoilEveryTicks`; an attack under way is never cut short. Having killed someone it flies over them and roars (`gloatTicks`; from where it is, if they fell farther off than `gloatReach`), and with none of its fighters left it calms and goes home. None of these is an attack. A fight never goes back a phase, even if a crystal heals the dragon, so one in its third phase can still be chained.
- No lulls (2026-12-22; from a whole fight played by the survival bot): in a fight it flies straight to its perch when it comes down to land; its way round the towers first took 12 seconds or more in which nothing happened. A climber is on a tower only for moments, so while the towers stand it breaks off a strafe or a rest to sweep one it can reach in the sweep's wind-up, and the band it will sweep follows them on their way up (ahead of one a lift carries, at most to the tower's top) until `towerSweep.lockTicks` before the blow. A fighter up one of its towers keeps it from calming down, or it went to rest under them when a climb took over a minute.
- Weather (T14): a Dragon Storm wakes it to circle, and its lightning strikes the pillars; in a Hush it sleeps deep and shrugs off the first few hits.
- The landing's court (`structure/EyrieLanding`, 2026-12-23: its paving couldn't be seen, so the gates looked scattered): a round walk of worn End Stone Brick through every gate shrine, kerbed in purpur, a path in from each to the portal, and three claw furrows across it on the side away from the Spire. `paving` is pure in the seed and the gates' places; tour `st-landing`.
- The Spire's three variants each tell what the First did there for the dragon (`structure/SpireStory`, docs/23): the tenders, the held or the builders. A 5 by 6 yard beside the forecourt (`eyrie.spireYard`; where the landing's shrines leave no room there, beside the tower instead; it lies level with its own ground, up to 4 blocks above or below the Spire's) and the two tower rooms show it. Urns there roll `pots/eyrie_nest`. Tour `st-spire`.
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

A link travelled in both directions never shuts off again, whatever happens to the dragon. Links never travelled bidirectionally re-chain when a dragon is resummoned. A link is chained only on its Eyrie side (w3-portals): a chained link still carries anyone from the satellite out to the Eyrie, so only the way back waits for the kill or a Threshold Key, and the Eyrie's own lit portal is always the way home (docs/03).

### The sky

Every Rift Gate is a light in the Overworld night sky from the start (2026-12-18, audit E): a live map of the whole network, the same for every player, from the viewer's position. Angular position is compass direction in the End; elevation is distance, with the zenith at the viewer's own Overworld position × 8 (nearby links high, distant ones toward the horizon). Portals in tuned dimensions project to End space (Overworld × 8, Nether × 64). Every Rift Gate is exactly one star (1.0.0): gates within about 256 End blocks of each other (config `sky.starMergeBlocks`, worked out in End space) are one star that grows larger and brighter with the number of gates it holds (`sky.starGrowth`, capped at `sky.starGrowthMaxGates`), and stars within `sky.constellationBlocks` (6,000) are joined by faint lines along their shortest tree, so the constellations are the network itself (in practice a cluster's satellites round its Eyrie). Stars have no seeded figures or textures: one plain glow each, differing only in size, brightness and colour. The merge is in world space and cached once per graph on the client, so it never depends on where the viewer stands. Satellite links are small white, Eyrie links medium purple, Sift-tuned links pink. State is colour: green tint moved to the Overworld, dim grey inside an active domain, red tint orphaned, flickering for a loose Tether, and a dim, greyed point for a link not lit yet (dormant). A spyglass zooms to a light; the amethyst-enhanced spyglass filters by type and extends range (built, 37s). The Amethyst Spyglass only adds stars further out; it never moves, merges or splits one.

Every constellation shows, explored or not (Rowen, 2026-12-17): besides the registry's pairs (chained lattice links now show too, dim, instead of nothing), the server works out from the seeded lattice alone (no chunk touched) every satellite-to-Eyrie link and every extra gate of the clusters within `sky.amethystSpyglassRange` of any player and the spawn cluster (`SkySync.clustersInView`, `SkyGraph.dormant`). Under `sky.maxNodes` (4096) the registry's gates come first, then the untouched lattice links and planned extra gates as one list, nearest an online player first in End space (`SkyGraph.fill`, 2026-12-18 review), so the cap only drops the furthest; those within `sky.spyglassRange` of a player always show, so a world whose config still holds the old 2000 cap keeps the sky a player can read. The graph is still one for everyone, rebuilt once a second and sent only when it changed, which now includes a player reaching new clusters (every few thousand Overworld blocks). Once a link is lit it keeps its id, so its name. Gates the Rift network does not hold (a later system's shrines and extra Rift Gates) become stars through `SkySync.addSource`.

Range and brightness (2026-12-18): by eye the lights are faint (`sky.nakedEyeBrightness`, 0.22 of their brightness through a raised glass) and reach `sky.eyeRange` (32,000 End blocks, about one cluster out, so at least 14 degrees up); a held or raised spyglass reaches `sky.spyglassRange` (40,000, 11 degrees) and the Amethyst Spyglass `sky.amethystSpyglassRange` (56,000, 8 degrees). Lights fade out over the last `sky.rangeFade` (0.3) of the range, so the sky thins toward the horizon instead of ending on a ring. These replace `sky.horizon` and the old `sky.amethystRange` multiplier: with every gate shown, the old 64,000 (and 128,000 through the Amethyst Spyglass) piled hundreds of lights below 10 degrees. `SkyRangeTest` counts them over a seeded lattice from 49 viewpoints and holds the band below 15 degrees to a bound at the defaults.

Names (2026-12-18): a plain spyglass shows the lights clearly but names none. Only a spyglass carrying First-sight (the plain one or the Amethyst Spyglass; 2026-12-19 it took over from Starsight, which is gone, and only the First give it; nothing names a light by eye) names the lights in its view, and holding it on one for `sky.spyglassTicks`/`sky.amethystSpyglassTicks` (at most `firstSight.scanTicks`) shows its name and distance and scans it: the server takes a scan only from a raised First-sight glass, so naming a light with a Name Tag needs First-sight too.

Aiming (2026-12-18): a First-sight scan (Starsight's before 2026-12-19) also locks the star as the player's travel target (`sky.StarLock`, saved on the player, `sky.lockMinutes`; the server answers "Aimed at <name>, N blocks away" on the action bar). A Potion of Dimensional Phase drunk in the Overworld then lands at it in the End, and a Sealed First Liquid drunk in the End crosses the Lattice to it (docs/09, docs/07). Both land at the same place, kept 16 blocks inside the End's world border (`StarLock#endBlock`). The server checks a scan before it names or locks anything and drops it quietly otherwise: the player is in the Overworld under open sky, at night as the client decides it (vanilla's star brightness less rain over 0.01; the client draws nothing by day), without Blindness or Darkness, and the star is within reach of the glass `Spyglasses.zoomed` picks (`sky.amethystSpyglassRange` for an Amethyst Spyglass, also one held in either hand as the client's lens has it, else `sky.spyglassRange`), measured as the client does (`SkyMath.inRange`; game test `aScanOfAStarOutOfTheGlassesReachIsRefused`).

Spyglass Improvements (2026-12-18): its key (Z) zooms from a spyglass worn in a Curios slot (its belt slot; the Amethyst Spyglass goes there or in the charm slot) without raising it. That zoom only makes `isScoping()` true on the client and leaves the use item empty, so `sky.Spyglasses.zoomed` works out the glass looked through: the raised one if any, else the worn ones (a First-sight glass first, then an Amethyst Spyglass, `sky.GlassPick`), else in creative one carried, else a bare zoom (glass range, no names). Brightness, range (a worn glass counts as held while Spyglass Improvements is loaded), First-sight's names, scans, grade and gate lines all ask it. A dedicated server cannot see that zoom: the scan packet carries a `hotkey` flag and the server then accepts only a glass the player really wears (or carries, in creative). A mixin also lets the mod's Curios check accept a worn Amethyst Spyglass (it looks only for vanilla's). `-PwithSpyglass -PwithCurios` puts both in the dev runs.

The server sends each player the raw graph and the client renders it in a custom Overworld sky layer drawn after the stars, respecting rain, moon and daylight; the graph updates about once a minute and on unlock, move or destroy events. The End sky does not show the network; inside, you navigate by the Chart.

### Extra Rift Gates (1.0.0, V1-F)

Every satellite sends out one to four extra Rift Gates besides its own chained one (`riftExtras.chances`, default 1.0, 0.55, 0.3, 0.15: each needs the one before it, so each further gate is rarer). They are lit from the start and never chained: they are mobility and stops on the network, not a dragon's reward. Each is a pair whose near half floats over a waystone (below) on a ring `riftExtras.waystoneRing` (15) End blocks round the satellite's centre, just outside its arrival room on the side it leads to; and whose far half stands further out from the Eyrie (more than one node from the dragon), `riftExtras.distance` (320) End blocks out for the first and `riftExtras.step` (256) further for each after it, within `riftExtras.spread` of straight out, on island ground clear of satellites and Eyries (`riftExtras.clearance`, `riftExtras.tries`). You hop straight there with a pearl, as with any gate. The far ends alternate:

- a shrine: the satellite shrine's canopy, arcade or ring form raised on a stepped 9x9 plinth of End Stone Bricks, purpur obelisks with end rods at its corners (one or two fallen), chorus at its foot; over a gap in the island it hangs on a tapering knot of End Stone. A builders' urn stands on the plinth (a First's Urn, loot table `endoverhaul:pots/rift_shrine`: 1-2 Architectural Fragments, a Shelf Crystal, 2-4 Ender Pearls or 1-3 Bottles o' Enchanting), and at `riftExtras.shrineAltarChance` (0.3) a spent Void Altar beside it, so the far end is worth stepping off the gate for and an Overcharge stop;
- a crypt cut into the island: the gate floating in a 9x9 chamber with an obsidian and void slate ring under a void slate keystone, a stair up to the island's top under a purpur arch, a west gallery of the First's own niches with shulkers in some (`riftExtras.cryptShulkers`), an east reliquary: a Cracked Vault (loot table `endoverhaul:vault/rift_crypt`, opened by hand once per player: one or two of a Void Enchantment, the Anchored template, Sealed First Liquid, 2-4 Architectural Fragments, shulker shells or Bottles o' Enchanting, plus pearls, First Liquid or popped chorus, a Drifting Ender Eye at 0.1 and a rare Void book at 0.05; `structureLoot.cryptVault`, 2026-12-20, structure audit ticket D) between two urns (First's Urns, loot table `endoverhaul:pots/rift_crypt`), so the shulker gallery pays and a south ossuary with endermites (`riftExtras.cryptEndermites`) and a fallen ceiling. Where the island is too thin it is a shrine instead.

Now and then (`riftExtras.targetChance`, 0.35, the farthest gate, a lone one included, so about a third of satellites) the far end is no structure of its own: the first time the gate is used its far half is set beside where the Keeper's dungeon receives travellers, at the nearest `#endoverhaul:rift_gate_targets` structure within `riftExtras.targetSearch` (8192) of its planned point, on one of `riftExtras.arrivalSpots` (6) spots west and east of it. The target is worked out once from the seed and the structure's placement (a Keeper's dungeon's candidate chunks thinned by `KeeperDungeonStructure.mayStart`, no chunk touched; only the nearest `riftExtras.targetChecks` (8) left have their starts generated) and saved with the Rift registry; a miss is saved too and looked up again after `riftExtras.targetRetryTicks`. Mobs never cross to a target gate's far half before a player has set it. Its waystone is the Keeper's stand (below). Its Jade line says "Reaches toward a Threshold Keeper's hall (it holds a Threshold Key)" and a right-click says the link is open to a Keeper's hall; every other extra gate's half says where it leads too (a shrine or crypt further out, or back to the satellite's waystone; `RiftGates.leads`, Jade `rift_gate_leads`). A satellite whose own point has no island ground (`riftExtras.landSolid`, which far ends' sites need too) sends out no extra gates, since its arrival room may not generate. **Well gates** (w5 audit ticket A, 2026-12-20: nothing inside a domain led out, and the extra gates ended 3-3.5 km short of the nearest well). A satellite whose farthest extra gate is not a Keeper's makes it a Well gate at `riftExtras.wellChance` (0.5; about a third of satellites, 1-3 a cluster). Its planned far point lies `riftExtras.wellBeyond` (40) Overworld blocks past the domain's edge along the satellite's bearing (seed only, as a Keeper gate's); the first time a player uses the gate its far half is set on the rim of the standing First well nearest that point within `riftExtras.wellSearch` (3,000; `FirstSites.standing`, seeded sites only, no chunk touched to find it), `firstWells.entryLandDistance` (4) from the Heart on the side facing the satellite, else the next side round, never in the basin (`RiftExtraGates.placeAtWell`, `setAtWell`). The well is saved with the Rift registry like a Keeper target; a miss is looked up again after `riftExtras.targetRetryTicks`, and mobs never cross before a player has set it. Its waystone is the First's ring (below). Jade and a right-click say "Leads out to a First well" (`leads` `well`, its far half `well_back`); its far star shows once set. It is lit from the start like every extra gate (mobility, not a dragon's reward). After the kill the route reads: Eyrie link, satellite, Well waystone, a well, the well roads. Game tests `aWellGateSetsItsFarHalfOnTheRim`, `theWellWaystoneShows`, `aWellGateSaysWhereItLeads`; JUnit `RiftExtrasTest.wellGatesAreTheFarthestOnSatellitesWithNoKeeperGate`; smoke checks the spawn cluster's first Well gate lands beside a standing well's Heart. Far ends keep `riftExtras.wellClearance` (64) from First wells; a shrine with no ground hangs at `riftExtras.hangY` (62); a crypt needs `riftExtras.cryptCover` (3) rock over its ceiling.

**The waystones** (`structure/Waystones`, rebuilt 2026-12-23: they were 3x3 pads with two stubs, one dark shape for every gate). Each reaches 5 blocks from its gate and is founded down to the island, with steps on the side a traveller comes from where the ground falls away. The three are told apart by their outline from across the island, and each shows who raised it (docs/23):

- **The way out** (a dungeon gate's): a 7x7 stage of End Stone Brick under a tall buttressed arch, Teal Void Froglights hung either side of the gate and set on the crowns, a lit post on the side it leads to and a stone for each party that went. A gate to a shrine or crypt (only with `riftExtras.dungeons` off) has the same arch with pale lamps.
- **The Keeper's stand**: a wall behind the gate with an empty niche of a Keeper's size, obsidian pillars, soul lanterns (blue, the only blue ones), one chain still hanging whole and the other torn and dragged toward the gate.
- **The First's ring** (a Well gate's): a well's rim with sculk in it, four ribs of brick and purpur bent in over the gate with an End Rod on each, and a two-high cairn whose rod lies the way it leads.

By `riftExtras.waystoneRuinShare` (0.45) one has partly come down: the lintel dropped, a pier snapped, a rib broken. By `riftExtras.waystoneUrnChance` (0.35) an urn stands by it (`endoverhaul:pots/waystone`: Ender Pearls, which the gates take, or chorus fruit or a lead). Tour `st-waystone`.

**Gates that say what they are** (2026-12-19). Crying obsidian no longer stands at any chained half: the satellite shrine's canopy, the Eyrie shrines' keystones and hearts, the crypt's ring and keystone and the Keeper vault's keystone are void slate (the arrival court's fallen frame is obsidian and void slate). A chained gate under a crying obsidian keystone read as "crying obsidian opens it" (Rowen asked why gates you open with crying obsidian exist). A chained half's Jade line and right-click now say what frees it. Since w3-portals (2026-12-20) only the Eyrie half of a lattice link is chained: its Jade line reads "Chained on the dragon's side: it lets you in, not out. A Threshold Key frees it; the dragon's death frees all", and the satellite's half (lit, open out to the Eyrie, only bound in place) reads "Open out to the Eyrie; the way back is chained there until the dragon dies or a Threshold Key frees it" (its right-click says the same). The block state has `chained` (shows chains, will not send) and `bound` (its pair is chained: mined, slowly, it drops nothing; once the pair is freed the other half can call it back); `RiftNetwork.Pair.lockedFrom(side)` is the rule and `RiftGates.syncChains` keeps each half's state with it. Crying obsidian keeps its real jobs: the Wayfinder stone under an End Rod, and the Rift Gate's recipe.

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

### Wells (no villages)

The First live in the Wastes, never inside or adjacent to an active domain, in groups of 2–5 around a well of First Liquid. There are no villages, houses, streets or crops (Rowen, 2026-12-22: the house shells of PR 410 were taken out the day they went in): a First well site is the well itself in a worn, broken rim, a little cracked paving, a few weathered fragments of something older (half an arch, a fallen purpur pillar, a leaning obsidian slab, a patch of old paving) and one to three starter cairns, the first of them the well's totem. A common well's curb stands at its corners, one of them a taller broken column, and its sides are open; sculk creeps out from the rim in a few tongues (2026-12-22). So that even a lone well reads as lived in (2026-12-18), it also has up to three small markers (a brick pile under a purpur slab, a bone-capped stone, an End Rod waymark; `firstWells.groundMarkers`) and worn footpaths of trodden stone and old paving out from the rim to everything (`firstWells.wornPaths`). "They live there but it cannot sustain them." A well stands at the ground's own height where there is ground (a small islet filling under it where the ground is broken); only over the void does it stand on an islet raised at `firstWells.isletY`.

The well is their portal: the First rise out of it when they come and sink back into it when they leave (drained away, or gone after a shriek). The well holds First Liquid, a dark viscous substance that is their biological anchor and the only ingredient for the Potion of Spatial Anchoring; it cannot be manufactured. At the well's center sits the Well Heart, an explosion-proof block (slow to mine, and it drops nothing) that refills the well over one in-game day and answers an attack with a shriek: a warden-like pulse that applies Darkness and phases the attacker about 32 blocks away, and the well's First vanish into it until the next day. It never deals damage; the First are neutral to players and their only hostility stays reserved for their converted kin and their prey. A glass bottle on the well drains it completely in one bottle; a glass bottle on the thin cloud that spreads around the well collects slowly and leaves it undisturbed. Repeated draining makes the First drift toward the player more insistently, and then makes the well's First fewer. The dimension does not punish; it just becomes less. It is theirs to travel and, since 2026-12-20, yours (Rowen: "it was supposed to be walking into the first liquid"; `first.WellSink`, config `firstWells.entry*`, game tests `WellEntryGameTests`): while it holds First Liquid the surface gives underfoot (you stand shin-deep in it, its collision 4/16 against the 8/16 it shows; dry, it is the floor it looks), and a player who stands in the basin (its liquid or on the Heart, not the rim) for `entrySinkTicks` (30) sinks into it: sculk souls rise, the well sounds, they are held slow (`entrySinkSlowness`, 2) and an action-bar line names where the well pulls them and says to crouch or step out to stay (`well_entry.sinking_to`: "The well pulls you east, about 1,240 blocks", a compass word of eight from the bearing, the distance to tens), while a sculk soul in each puff drifts off toward it (`roadParticleLean`, 0.6). Crouching or stepping out cancels the sinking and it starts over, so it is never an accident. Then the Lattice takes them on the same guided trip a Sealed First Liquid opens, reckoned from the Heart (their locked First-sight star, spent, else the **well road** they face). Well roads (w4 audit ticket A, 2026-12-20; pure `lattice.WellRoute`, `first.Wells.road`, JUnit `WellRouteTest`): the nearest well was a short hop (median 225 blocks, about 40 s on foot) and for most wells led straight back, so the way out follows the traveller's facing when the sinking begins (held while it lasts; stepping out and turning picks again): among the standing wells `roadMinHop` (768) to `roadMaxHop` (3072) blocks away, the one closest in angle to the facing line within `roadConeDegrees` (35); with none in the cone, the nearest at `roadMinHop` or more in any direction; with none of those, the nearest standing well at least `first.sealedDrinkIgnoreWithin` away within `wayfinderRange`, as before. It never leads to the well the player last sank into (`roadSkipLast`, on; persistent `endoverhaul_well_from`, set on entry) unless that is the only one, so a trip and its return never ping-pong. `road` (on) turns it all off for the old nearest-well rule. A trip that ends at a well sets them down on its rim, `entryLandDistance` (4) out from its Heart on the side they came from, never in its liquid (crouching out of the Lattice too). It cannot sustain them: the liquid goes with the traveller (`entryEmpties`, on), leaving the well dry until it refills over `first.wellRefillTicks`, but the First do not count it as a draining (`entryCountsAsDrain`, off: they travel the same way; a bottle is taking). A dry well takes no one (a hint says it must refill), and no well takes a player again within `entryCooldownTicks` (200) of an entry or of coming out of the Lattice, so an arrival is never bounced on. Players only, never mobs, and only in the End (wells are only there). It earns Into the Well (`end_moment` `well_entered`). The surface is a dark teal liquid that stirs (an animated texture and now and then a mote lifting off it); dry, it is a plain dull floor.

Where the wells stand is pure seeded maths (`lattice.FirstWellSites`, `EndLattice.wells(seed)`): at most one per 256-block region (`firstWells.region`), at a chunk's middle, in the Wastes at least `first.villageClearance` from every domain (wild dragons' included). World gen, the Wayfinder and biome rules (the First Margin) all ask the same API (`near`, `nearest`, `siteInChunk`, `distanceToNearest`); `first.Wells.stands` also drops a site an End City kept off (the structure set's exclusion zone). The structure is `endoverhaul:first_well`.

**Their days by the well** (`first.WellLife`, `first.Cairns`; all numbers in `firstWells`). The First mostly stay about their well and walk back to it when idle and wandered off. They gather a block nearby and set it on a cairn or a totem, a block at a time: stacks of End Stone, obsidian, purpur, bone and a withered chorus flower, cairns to 4 high, totems to 6, at most 7 stacks a well and 4 blocks a day for the whole well, so they grow over in-game days. Stacks are kept in the level's saved data. A new cairn or crop goes only on one of the well's plots (`firstWells.plots`): seeded columns of the well structure's own natural End ground, taken once when the well is first seen, with air over them and no block entity near, and used only while that ground still stands there; End Stone a player sets down is never a plot. Stacks are raised only within `cairnRadius` of the well, only into air and only on what the First set themselves; a player's build is never touched, the mobGriefing rule and any claim (a cancelled place or destroy event) are obeyed, and `firstWells.cairns` turns building off. A stack whose next spot is blocked (or refused) `firstWells.stackTries` times is left as it stands, so it never stalls the well; world-gen sculk never caps a starter. They plant a few chorus flowers on End Stone near the well, replant one that is gone and harvest one grown past `cropHeight` (its fruit left on the ground; only the plant's own stem comes down, never a block over it, and only where mobGriefing and a claim's destroy event allow; `firstWells.crops` turns it off). Every half day the Elder (or, with none, the Wellkeeper) holds a rite at a grown totem (the well's rite is taken the moment its leader sets out, so two leaders never hold it twice): the others gather round, it glows, and something comes, from `firstWells.riteOutputs` (a Void Mote, bleached coral, a fan, sometimes a First Trinket). They hunt the small prey and also wild Breath Grazers and Void Drifters within reach (never a baby, nor one a player has named, leashed, ridden, Chorus-saddled, bucketed, fed, bred, harvested or owns), and now and then eat a Void Mote that drifts close. Roles show in what each does: the Gatherer builds most and carries the block in its hand, the Mender tends the crops, the Mourner raises a grave cairn, the Elder leads the rites, the Wayfinder walks to the edge of the well's ground and stands looking out toward the next well. Every goal waits out a cooldown between tries; nothing scans the world each tick.

**Their own day, and each other** (2026-12-22, Rowen: "i want these mobs to feel ALIVE"; pure `first.FirstDay`, `first.FirstDays`, config `firstDays`, game tests `FirstDaysGameTests`, `scripts/film.sh well`). The End has no sun, so each well keeps its own time, seeded by where it stands: a day of `dayTicks` (9600, eight minutes) is work, then a *vigil* (`vigilTicks`, 1200), then *stillness* (`stillTicks`, 2400). In the vigil all of them stand in a ring round the well facing in, and one gesture passes from each to the next (`vigilRoundTicks`, 240, once round), a thread of light going from its hands into the liquid and each voice a little higher than the last; offerings are kinder while it lasts (`vigilGenerosity`, 0.15), and a well that has lost its Wellkeeper stands it bowed. In stillness each keeps to a place of its own: the Mourner grieves at its grave cairn, the Elder stands at the totem, the Gatherer at a cairn, the Mender by the chorus, the Wellkeeper at the rim, the Wayfinder points out over the void. While they work, the Wellkeeper goes round the rim stopping at each side to draw its hands over the liquid (`rimIntervalTicks`), one walks over to another and they bow in turn, an Elder bowed to first (`meetIntervalTicks`), and a Mender goes to hurt kin and mends `mendHealth` (8). What each is busy with shows as a pose (`TheFirst.Doing`, synced): bent over a stone it is chipping loose or the chorus it tends, hands out to its kin, pointing. A First whose hunted Shardmole digs itself in walks to the spot, bends over it and searches the ground with its hands before it gives up (`searchTicks`, 140). When a player lets a Void Mote out of its bottle by the well, those about turn to watch it rise and the nearest nods (`moteWatchTicks`, 80). When one dies, its kin who see it stop, turn to where it fell and mourn it (`kinMournTicks`, 240; the Mourner twice as long).

**How they hold you** (2026-12-22; pure `first.Regard`, config `firstRegard`, kept by the Well Heart for each player). Gifts raise a well's regard: an offering it takes 1, a trinket 2, an answered ask or an Aberrant laid to rest 3, at most `perDay` (4) a day, so friendship takes days. Striking one of them wipes out any good regard and costs 4, killing one 10, all at once, and always leaves that player wronged, friend or not. Either way it fades by `fadePerDay` (0.5). It shows in how they meet you as you come within `greetRange` (8), once each `greetCooldownTicks` (3600): a *stranger* one of them stops and watches; one they *know* (3) is bowed to; to a *friend* (9) it walks over and bows, and the rest turn and bow one after another. From one who *wronged* them (-3) each turns its back for as long as they stay near. They still never flee or strike, and still take that player's gifts, which, with a few days' fading, is the way back. It moves that player's offerings too (-0.3, 0, 0.05, 0.15), and Jade says "Knows you", "Trusts you" or "Turns from you".

Wells have three ages by how far they stand into the Wastes (w5 ticket C, `wellAges.*`; the age is pure lattice maths, `FirstWellSites.age`: End blocks past every domain's edge plus a seeded jitter of 600). A *border* well (under 1,250 blocks out, about 12% of wells) is failing: half its rim stones gone, thin paving and sculk, one or two Dimensional Tears standing near and one to three heaps of Fragment Rubble in the broken rim to sift. An *old* well (5,500 blocks out or more, about 35%) is grand: its basin sits in a stepped plinth (void slate paving and a slab curb), four to six standing First columns (void slate base, purpur, an End Rod) ring the court, and a void slate reliquary niche holds one Cracked Vault (`vault/first_well_old`: fragments and First Liquid every time, a Sealed First Liquid one time in four, now and then a First Trinket or an Echo Shard; it opens once for each player). The First at an old well are a step kinder to offerings (`oldGenerosity` 0.1); a border well can be set to refill slower (`borderRefillFactor`, 1 by default). Every well of every age keeps its full 3x3 basin and Heart, so every one can be entered and every one stays on the well roads. Jade on a Well Heart says "An old well" or "A failing well". Inside domains there are no wells; the void tears there are the decay's last stage. The End's history is readable in where the void gathers.

**The First's causeways** (w6 A): each standing well is joined to its two nearest standing neighbours (within 400 blocks) by a bowed chain of small stepping-stone islands, so the Wastes carry readable lines from well to well and an arrival can hop on to the next well. The stones keep 18 blocks off either Heart, stay out of domains and off End City placements; see Biomes, "The First's causeways" (`terrain.causeways`).

### Offerings

The exchange with the First is the well. Throw an item into it and, if it is one they have an answer to, it is held up over the liquid in a closing ring of light for `firstDays.offeringHoldTicks` (50) while the First stop and turn to it (2026-12-22, `FirstWell.receive`); then the well answers and the gesture passes from the nearest outward. The First respond: sometimes First Liquid appears, sometimes architectural fragments, sometimes a locating item, sometimes nothing. Energy-dense offerings (nether stars, XP bottles, wither skulls, netherite, Heart of the Sea, resin) get the strongest responses; Ancient Debris reliably yields First Liquid or a locating item (a Drifting Ender Eye). Goat horns change their receptivity by variant and sound different in End air; note blocks and jukeboxes make them stand still and face the source, some frequencies improving generosity and others causing retreat (built 2026-12-19, see The First's table below). There is no exchange rate to learn and no menu. Patterns exist in the code; players who spend time at a well notice them without ever reducing them to a formula. Nothing is ever drawn from a player's inventory. Items with no energy in them float back up untouched.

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
| Hoard Crystal | Three First Liquid, and the village's catalyst blooms (`hoardCatalystCharge`, 40) | A sealed First Liquid (`hoardRareChance`, 0.25); a well takes `hoardsPerDay` (3) a day, the rest float back |
| Shelf Crystal Cluster | A Bottled Void Mote | A Drifting Ender Eye (`clusterRareChance`, 0.15); a well takes `clustersPerDay` (6) a day |
| End Crystal | First Liquid | A sealed First Liquid (`endCrystalRareChance`, 0.2) |
| Eye of Ender | Nothing (the First accept it) | A Drifting Ender Eye (`enderEyeRareChance`, 0.15) |
| An Architectural Fragment (the First's own stone, given back; 2026-12-19) | Nothing, but the well is warmer: `fragmentGenerosity` (0.1) for `fragmentTicks` (2400), refreshed, never stacked; a well takes `fragmentsPerDay` (16) a day, the rest float back | A First Trinket (`fragmentTrinketChance`, 0.03) |
| A small End gift (`#endoverhaul:first_small_offerings`: Wyrm Scale, Vaulter Husk, Breath Gel, Moth Dust, a Potion Clump, a Shulker Shell, Grazer Flank, Drifter Fillet, Raw Voidfish, Raw Skyfin, Raw Shellmeat, Raw Knucklebone Claw, Phantom Membrane, Popped Chorus Fruit) | Nothing, but the well is warmer: `smallGiftGenerosity` (0.15) for `smallGiftTicks` (2400), refreshed, never stacked | A Bottled Void Mote (`smallGiftMoteChance`, 0.05) |

Goat horn variant, the time of day and how often the well was drained shift every row toward or away from the generous column, and there is always a small chance of nothing. **The First's table** (gameplay audit 2026-12-19, ticket A; `first.WellListening`, pure rules `first.WellMusic`, config `firstTable`, game tests `FirstTableGameTests`): the End's own riches have rows of their own (above), so a Dragonwing owner's spare scales, a Silk-Touched Hoard Crystal (a whole one: one drawn on as an XP battery floats back, `FirstWell`) and a grown Shelf cluster all buy something. Sound near a well (within `musicRange`, 24, of its heart) sways the First, and they stand and face it for `listenTicks` (60): a goat horn by its variant (`hornGenerosity`, `id=value`: Ponder 0.2, Sing 0.3, Seek 0.1, Feel 0.25, Yearn 0.35, Dream 0.4, Admire -0.15, Call -0.3; the last horn counts, for `hornTicks`, 2400; a harsh one makes them flicker back); note blocks note by note by how each sits against the First's F# (the note block's lowest note): unison and fifth `noteStep` (0.04) each, fourths, thirds and sixths half that, a semitone or the tritone against them, building to `noteMax` (0.3) either way and forgotten `noteTicks` (1200) after the last note; a jukebox while it plays `jukeboxGenerosity` (0.2), the disc Lattice `jukeboxLatticeGenerosity` (0.4). An Aberrant a player kills within `aberrantCreditRadius` (32) of any of the First earns each of their wells `aberrantGenerosity` (0.4) for `aberrantCreditTicks` (a day); they bow toward it (the Mourner longest) and it leaves an Echo Shard at `aberrantShardChance` (0.5). All of these add to `FirstWell.generosityFor` and the total is clamped, so stacking them moves the rarer chance by `first.swing` at most. The First also mend a worn Rift Gate placed near their well (bestiary sphere 1, "passive repair"): every `gateMendTicks` (6000; half with a Mender in the village) one move of wear comes off each placed half within `gateMendRadius` (12) of the heart, its cracks shown again, while the well is heard and its First are about (`WellHeartBlockEntity.mendGates`). A Peeled's XP is `peeledDrops.xp` (10). A First Trinket (the keepsake a rite at a totem sometimes brings) carried anywhere in the thrower's inventory adds `first.trinketGenerosity` (0.5) to that player's offerings (audit 2026-12-17; `FirstWell.generosityFor`). Handed to any of the First (use it on one), a trinket is taken and that First gives back one good item rolled from `first.trinketGifts` (`id*count=weight`; default Diamond 3, 4 Emeralds 5, 4 Ender Pearls 5, Golden Apple 4, 4 Bottles o' Enchanting 5, 4 End Rods 4, Sealed First Liquid 3, Architectural Fragment 4), with its offering gesture, a chime and sculk souls; that First then takes no other trinket for `first.trinketGiftCooldownTicks` (6000) (2026-12-18; `first.TrinketOffer`, `first.TrinketGifts`, game test `aFirstTradesATrinketForAGiftThenRests`). Handed over with a spyglass (plain or Amethyst) in the player's other hand, the trinket buys First-sight instead: the First enchants that spyglass and gives no other gift, with the same gesture and rest (2026-12-19, `firstSight.fromTrinket`; game test `aFirstEnchantsASpyglassForATrinket`). It is the only way to get First-sight (docs/06). The First never flee from or turn on a player, trinket or not; they only phase away when struck. A Sealed First Liquid is drunk (2026-12-18): in the End it carries you through the Lattice to the star you locked through a First-sight spyglass, or with none locked along the well road the drinker faces (a far well that way, `firstWells.road*`; with none, the nearest standing First well at least `first.sealedDrinkIgnoreWithin` (128) away within `firstWells.wayfinderRange`; with none of those, deep in a domain, the nearest out to `firstWells.locateFar`, so the one the Eyrie Vault gives carries its drinker 7-8 km out to the First); see the well and The Lattice. Sneak-used it unseals into `first.sealedLiquidYield` (4) bottles of First Liquid, and used on an End Respawn Anchor it charges it fully.

**The Wellkeeper asks** (w6 audit, ticket B; pure rules `first.WellAsks`, `first.WellAskOffer`, config `firstAsks`, game tests `WellAskGameTests`). Every well with its Wellkeeper about asks for one of the End's everyday drops a day, so the drops that pile up at hour five have a repeat sink and a player has a reason to visit the next well. The ask is picked from `firstAsks.table` (`id*count=weight`; default 3 Dragon Scales 3, 6 Wyrm Scales 3, 4 Vaulter Husks 2, 16 Chorus Litter 2, 6 Duskcap Sprouts 2, 4 Cooked Drifter Fillets 2, 4 Cooked Voidfish 2, 4 Cooked Shellmeat 1, 4 Cooked Skyfin 2, 4 Cooked Knucklebone Claws 2, 4 Cooked Grazer Flanks 2, 8 Breath Gel 2, 8 Tendril Pods 1, 8 Moth Dust 1, 4 Shelf Crystals 2, 2 Phantom Membranes 1, 4 Ender Pearls 2) from the seed, the Heart's column and the ask-day, so it is the same for everyone, and each well turns its ask over at its own seeded hour (`dayTicks`, 24000, counted in game time so neither sleep nor `/time set` rerolls it). An old well asks `oldCountFactor` (1.5, rounded up) as many and rolls its reward `oldRewardRolls` (2) times; a border well asks `borderCountFactor` (0.5) as many. It is shown, not told: the Wellkeeper holds one of the asked item (never dropped), Jade on the Wellkeeper says "Asks for 4 more Vaulter Husks" or "Answered today" for the player looking, and there is no GUI and no chat. Using the asked item on the Wellkeeper hands over up to what is still asked (the rest stays in hand; nothing given can be taken back) with an action-bar count; the whole count rolls `rewardLoot` (`endoverhaul:first/well_ask`: First Liquid 1-2 w6, Bottled Void Mote w3, Architectural Fragment w2, Drifting Ender Eye, Sealed First Liquid, First Trinket w1 each) into the player's hands, earns "Asked and Answered", and warms that well's offerings by `favourGenerosity` (0.1) for `favourTicks` (24000), refreshed, never stacked (a `tableGenerosity` term, so it adds once beside the old-well and small-gift terms). Bounds: each player counts toward an ask alone (two players never split one) and answers each well's ask once an ask-day; a player answers at most `perPlayerPerDay` (4) asks a day across all wells, kept in the player's persisted data so death does not reset it; a machine's fake player is refused; there is no XP in or out. With no Wellkeeper (quiet after one is lost, a pre-role village, a well emptied by a shriek) there is no ask. The ask never goes through the well, so it is never also an offering.

The First will not enter an active domain. If a dragon is resummoned over a village that colonised a former domain, the colonists convert into Aberrant Endermen, and the First who find a converted kin mourn it in silence and then hunt it. It is their only hostility. The Aberrant hunts in turn (combat audit 2, ticket E; docs/12): any player it sees, with a blink-strike telegraphed on the ground behind you (step aside and it is dazed) and a wailing shriek of Darkness that an Echo Shard in hand, the First's mourning token, wards off.

### A First in the Overworld (2026-12-18)

Some of the First fled the dragons to the Deep Dark and built the Ancient Cities; they still come back to look. Rarely, a lone First comes to the Overworld as a pilgrim (`first.Pilgrims`; all numbers in `firstVisits`). At night only, on the surface, near an Ancient City (within `cityRange` of its middle), a lit Threshold Stronghold portal (within `portalRange`) or an Ender Relay (within `relayRange`), it appears 16–32 blocks from a player (`minDistance`, `maxDistance`). Each player gets one roll every `rollTicks` (6000) at `chance` (4%), and no visitor comes within `aloneRadius` (128) of another; `enabled` turns visits off. The roll stays off the hot path: the dice first, then night, then what is near, all read from what is already loaded (the structure references of loaded chunks for a city, the lattice's seeded maths and the portal's own columns for a stronghold, points of interest for a Relay); it never loads a chunk or searches for a structure.

It is the plain First (no role, no well, no village counts it) with a faint sculk tint. It walks at `walkSpeed` of a First's pace toward the nearest sculk within `sculkRange`, else toward the place it came to (the city's middle, the stronghold's stair, the Relay), and stops within `arriveDistance`. Now and then (`gazeEvery`) it stands looking up at the sky for `gazeTicks`: it is homesick. A player close by draws its look instead. It is neutral, its steps dampen vibrations (no sculk sensor or Warden hears it), it leaves no sculk trail, and mobs never take it as a target. It takes a First Trinket for a gift like any First, but only once.

After `stayTicks` (one Minecraft day), or at sunrise if it stands under the open sky, it fades: a slow dissolve over `fadeTicks` that leaves one Echo Shard and a small patch of sculk where it stood (`sculkPatchRadius`, `sculkPatchShare`; not with mobGriefing off). That is what a First leaves when it finally fades. Hurt by anything, it blinks away and leaves nothing. Left far behind (more than `despawnDistance`, 96 blocks, from every player) it may despawn, unless name-tagged.

### Lattice Gates: cut (2026-12-19)

The Lattice Gates are gone. Since 1.0.0 they had stood in the Wastes as dead ruins of obsidian and crying obsidian with no portal, and players found them by chance, could not open them and asked what they were for (Rowen, 2026-12-19: "why do those exist"). They no longer generate, and with them went the Lattice portal block, gate travel by gaze, gate seals, the amber gate lights in the Overworld sky, the gates' clearance rules (End Cities, relays, Keeper dungeons, wells, big spires) and their config (`latticeGates.travel`, `region`, `clearance`, `driftRange`, `destructible`, `cities.gateClearance`, `firstWells.gateClearance`, `riftExtras.gateClearance`, `sky.latticeHalfway` and the rest). The Lattice itself stays, for the trip a Sealed First Liquid opens.

**The arrival court** (`structure/ArrivalCourtPiece`, `ArrivalCourtForms`, `ArrivalCourtHenge`; config `arrivalCourt`). The gates' stones moved to where every new player lands: beside a satellite's arrival room (not the Eyrie's), `arrivalCourt.distance` (30) End blocks out on the first side (south, east, west, north) whose ground lies within `arrivalCourt.maxStep` (6) of the room's floor and is clear of the extra Rift Gates' waystones. It is a piece of the arrival room's own structure, so it needs no structure set of its own. It reads as the place the First once came back to from the Lattice: a ledge of End Stone with one of the old gate ruin's three forms on it (two tall pylons over the avenue, one whole and one snapped, that show from far off; a ring of standing stones about a taller trilithon; a collapsed pair of pylons), all of End Stone Brick with purpur faces and slate only in footings and lintels, so the first ruin a new player meets stands out pale in the dark (2026-12-22), the old frame fallen flat into the paving (obsidian, void slate brick at its corners and void slate inside: it lies, it does not stand, so no one takes it for a doorway, and no crying obsidian marks it as a gate), the First's standing stones either side of the way with a light on each, a little sculk where they waited, and at the avenue's far end two useful things. One is a **Wayfinder stone** (an End Rod on crying obsidian on obsidian) whose rod is already turned toward the nearest First well within `arrivalCourt.wellSearch` (12,288; the Wayfinder's own `firstWells.wayfinderRange` first, then out to the full search; pure seeded sites at world generation, no level read, `FirstWellSites.nearestOutward`), and with no well even that far toward its cluster's Eyrie, never straight up (2026-12-19: about 40% of courts had pointed up with the 4,096 reach): the first thing a new player sees in the End teaches the mechanic and points at the First. The other is a **builders' urn** (a First's Urn, loot table `endoverhaul:pots/arrival_court`: 2-4 Architectural Fragments, often Ender Pearls or Chorus Fruit). Nothing in the court takes anyone anywhere. Plain End Stone stays the main material; no Overworld furniture.

The First travel by their wells now, and wayfinding points at wells: a Wayfinder given a Bottled Void Mote walks you to the next well, and an End Rod on a Wayfinder stone swings toward the nearest well (`firstWells.wayfinderRange`, wells nearer than `endRods.wayfinderIgnoreWithin` passed over). A Drifting Ender Eye, found in Domain End City vaults and always in the Eyrie Vault, does not shatter and drifts toward the nearest First well instead of a stronghold. Both ask one pure question (`first.Wells.locate`, seeded sites only, no chunk generated): the nearest standing well. The eye (and an unaimed Sealed First Liquid with no well road) asks it wider (w5 audit ticket A, 2026-12-20; `first.Wells.locateFar`): wells stand past every domain's edge, 7,000-8,000 blocks from an Eyrie, so the dragon's own reward hung still where the player got it. With no standing well within `firstWells.wayfinderRange` (4,096) it looks on in widening rings out to `firstWells.locateFar` (12,288, matching `arrivalCourt.wellSearch`), seeded sites filtered by `stands`, once per use, and the action bar says "The eye drifts east: the First are far, about 7,000 blocks" (`drifting_eye.far`). The End Rod Wayfinder keeps the short range. Game test `theEyrieEyeFindsAWellPastTheWayfindersReach`; smoke checks the spawn Eyrie's eye has a target.

### The Lattice

A Sealed First Liquid drunk in the End opens the Lattice where you stand (`LatticeTravel.enterGuided`): a dark void with constellations at the horizon, the trip steered to its target (a star you locked through a First-sight spyglass, else the well road the drinker faces, as for a well walked into, `firstWells.roadForSealed`, on; a chat line names the way and the distance, `sealed_liquid.bound`) and ending on the nearest island surface there (`PositionalTravel.endLanding`: within 64 blocks, else a platform). The target's constellation is the one drawn; the trip is a flight of set length: you hang still a moment once your game has loaded the Lattice (`latticeTravel.holdSeconds`, 2 s), then fly 8 to 16 s (`flightMinSeconds`, `flightSecondsPerThousand`, `flightMaxSeconds`), eased in and out. Holding crouch (`latticeTravel.leaveTicks`) gets you out where you drank, but only a crouch begun in the Lattice: one held from before must be let go first (2026-12-20: trips used to end behind the loading screen). Drunk outside the End it is not drunk (a hint shows; the Lattice runs under the End only), and with nowhere to go it is not spent either. `LatticeTrip` carries `guided`, `targetX`, `targetZ`, `flown`, `total`. No menus, no UI, no mobs, no survival mechanics. A single entity stares down from above at (0, 0). It does not move or react, it is never named in any text, tooltip, advancement or design note, and players who notice it find no explanation. Walking into a full First well opens the same trip from the well (see the well, above): the well is the way in, the sealed bottle the same way carried anywhere in the End.

**The Lattice shows the road** (w5 audit ticket B, 2026-12-20; pure `lattice.LatticeGlimpse` and `LatticeSky.wells`, server `travel.LatticeRoad`, config `latticeSky`, JUnit `LatticeGlimpseTest`, `LatticeSkyTest`, game test `LatticeDivertGameTests`, tour stops `lattice-ride*`). The ride is a view of the network, with one choice in it, and still no menu, GUI or mob. *Passing wells*: every `wellRefreshTicks` (10) the server takes the standing wells (seeded sites, `FirstSites.standing`) within `wellRange` (1,200) of the virtual position, nearest first, at most `maxWells` (24; a view carries at most 64), leaving out any within `divertClear` (48) of where the trip began or where it is bound, and sends them in `LatticeView`. Each is a small dim teal figure of `wellStarsMin..Max` (2..3) stars, `wellScale` (0.25) the size the bound figure would have at its distance, standing higher the nearer it is (up to `wellBand`, 20 degrees), so wells rise from the horizon, sweep past and sink behind. *Glimpse*: once per far end the server looks at what lies within `glimpseRange` (384) of it: its biome, whether a standing well is there, a living domain, and the nearest End City, Keeper's hold and obsidian quarry starts from seeded placement candidates, at most `glimpseChecks` (4) confirmed with `checkStructurePresence` (a miss is left out, never guessed). Each sign adds one bright star of its own colour to the bound figure (city violet, Keeper amber, quarry deep red, living domain gold), and the label reads "%s well, by %s" (the biome and the nearest sign; `sky.endoverhaul.lattice.glimpse.*`). *Turning aside*: holding the gaze within `divertCone` (6 degrees) of a passing well's figure for `divertLookTicks` (10) lights it (a glow and a broken ring) and puts "Jump to come out at this well" on the action bar; a jump (the server sees a fresh rise of `divertRise`, 0.4, over the cell's floor) then turns the trip aside from where it is: a new leg, timed afresh by the flight rule from the virtual position, with no new hold (`LatticeTrip.leg`, saved). The well stays picked for `divertGraceTicks` (10) after the gaze slips, since passing wells sweep fast mid-flight. It never happens by accident or to skip a rule: a well whose figure lies within the bound figure (plus the cone) can never be picked, so watching where you are bound and jumping does nothing; only a well nearer than where the trip is bound can be picked (a divert only shortens a trip); never the well it began at; at most `divertsPerTrip` (2) a trip (0 turns it off). It drains no well, the arrival rests the traveller as any arrival does (`entryCooldownTicks`), and the landing is on that well's rim on the side the last leg came from. Crouch-to-leave is unchanged and still goes back where the trip began. *Fixed Stars* (2026-12-22, [The sky layer](#22-the-sky-layer)): the same gaze and jump comes out at a Halo. The Fixed Stars nearest the way, and any the traveller has used, show the whole trip as white four-rayed stars above the wells (`starHeight` 24 degrees up, `starSpread` 8; `LatticeSky.fixedStars`), rising over the bound figure where they would meet it, so all of them always show. They may lie farther than where the trip is bound (not on a First-sight trip, which is priced by its way), count toward `divertsPerTrip`, and until picked change nothing about the trip. The sky is drawn in the same pass and blending as the rest of the Lattice sky (position-colour after the sky stage), so it shows the same with or without Iris.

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

First-origin infrastructure, found by some First wells, mineable from First structures with a diamond pickaxe, obtainable as a rare offering response, and found uncharged in rare End structures. It is also craftable, at a price meant to be felt: a Recovery Compass in the centre (the part that remembers where you died; the Creaking Heart is not in 1.21.1), four Echo Shards and four Crying Obsidian. Fuel is sculk blocks, raw XP, or Bottled Void Motes at low efficiency, which gives First wells ongoing utility.

When a player dies with a charged anchor as their active respawn point, all carried items are returned to the anchor's location and all remaining charges are consumed. An uncharged anchor protects nothing. Keeping it charged is an active resource decision. A Sealed First Liquid used on an anchor charges it fully at once and is spent (audit 2026-12-17). The anchor does not reset sleep timers.

### Living here

Rowen, 2026-12-23, asked for blocks that make a player want to stay and build in the End. They are made of End materials, work only in the End (config `home`) and have no screen. With the End Respawn Anchor above and Pinstone ([docs/19](#the-maybes-reworked)), which keeps Endermen from teleporting in, they cover what makes a home here hard: the edge, the creatures and the bare rock.

- **Void Anchor** (`void_anchor`): holds four Ender Pearls (use one on it; a lit pin for each). A player who has fallen `anchorMinFall` (20) blocks, is `anchorMinBelow` (8) below a charged one and within `anchorRadius` (48) of it is set down beside it for one pearl, without fall damage. Sneaking, gliding, riding, Slow Falling, Levitation and water mean the fall was meant, and players in Creative are left alone. It catches anyone, needs an open spot to stand beside it, gives its pearls back when broken and drives a comparator. It is a pull, not a teleport: a Pinstone field doesn't stop it. With no charged anchor near, the fall ends in the void tears as before (`home/VoidCatch`).
- **Ward Lantern** (`ward_lantern`): while lit, no hostile creature spawns by itself within `wardRadius` (24) blocks, whatever the light, also through walls. The mod's own spawners ask the same position check as vanilla's, so they obey too (`home/Wards`). Spawners, sacs, trials, dragons and Wyrms, peaceful creatures and whatever walks in are not its business. A redstone signal puts it out.
- **Living Loam** (`living_loam`): a soil a player sets down. By random ticks it turns bare End Stone beside it, `loamReach` (6) steps at most with a ragged edge, and never under a wall, a floor or a pool; bone meal hurries it. It is dirt to plants, and in the End crops grow on it as on wet farmland without hoe or water. World gen never places it and Endermen don't carry it off, so End Stone stays the ground everywhere a player hasn't planted (docs/THEME.md). A fed Scutter finds in it what it finds in dirt.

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

### Potion of Pinning

Awkward Potion and Pinstone (Rowen, 2026-12-22): 1:30 of Pinned, 4:00 with Redstone. Whoever has it cannot teleport, by any means. Gunpowder and Dragon's Breath make the splash and lingering forms as usual, and the lingering one makes Arrows of Pinning.

An Enderman slips every shot because it teleports. One that can't teleport can't dodge: Pinned, in a Pinstone field (docs/19), a Peeled, or hit by a shot that pins (an Arrow of Pinning, or a Pinned bow, crossbow or trident, docs/24), it takes the arrow like anything else (`pinstone/Dodge`).

### Thrown in a fight (2026-12-22, Rowen: "do the potions or reuse existing")

Three bottles turn a fight without a new brew (`effect.Grounding`, `effect.DazzledEffect`, `sling.ThrownMote`; config `slingshot`):

| Bottle | What it does to mobs | Numbers |
| --- | --- | --- |
| Bottled Void Mote, thrown | Flares where it breaks. Every monster that sees it, and every angry neutral mob, is **Dazzled**: it drops the player it was after, gropes about, and can't pick a player again until it wears off. Endermen forgive. The mote drifts free and can be bottled again, except by a First well, where it pleases the First as before | `dazzleRange` 5 blocks, `dazzleTicks` 80 |
| Splash or lingering Floating | A mob with it takes three times the knockback, from blows and blasts | `floatingKnockback` 3 |
| Splash or lingering Weight | Whatever flies or hovers is dragged down and hurt by the landing, and can't rise again; leaping mobs can't leap | `weightSink` 0.55 blocks a tick, `weightCrashDamage` 1 a block past `weightCrashFree` 3 |

Bosses, dragons, Wyrms and Liths (`#endoverhaul:slingshot_leaves_alone`) are left alone by all three, and a few harmless drifters by Weight (`#endoverhaul:weight_never_grounds`): bringing a dragon down is the Chain Anchors' job. `#endoverhaul:weight_also_grounds` adds mobs that hover without being flyers (Blazes); `#endoverhaul:never_dazzled` lists the blind (the Warden). A Bottled Void Mote used in the hand is now thrown, not let go; on a block it is still a light and crouched it is still a dowser.

## End Cities, loot and storage

### The No-GUI rule

Nothing that generates in the End opens a screen, and nothing the mod adds opens one anywhere. No chests, including End City chests, no brewing stands, no ender chests, no crafting tables in any generated structure. Chests become vaults (key-locked or opened by structure completion), the brewing stand becomes the End Brewer, the ender chest becomes the Ender Relay. Players may place whatever they like; the rule is about worldgen. The End is a travel and exploration space, not a crafting space. Each vault has its own look (`scripts/vault-visuals.py`); 2026-12-18 the Guarded Vault went to a dark shulker-shell body with dark posts and a magenta seam, and the Top Vault gained a tall gold spire, so the two never read alike at 25 blocks in a purpur city; the Cracked Vault's front keeps one crack and two lost louvres instead of a web of cracks.

### Two city states

Crumbled purpur (block, stairs, slab, pillar) crafted with a Popped Chorus Fruit is restored to its purpur counterpart (audit 2026-12-17).

Domain End Cities generate inside or at the edge of active domains, vanilla in layout and function: shulkers present and hostile, ships with elytra, full loot in vaults. The domain's atmosphere preserves them. Decaying End Cities generate in the Wastes and are what a Domain City becomes once its dragon dies and the days pass: towers truncated, bridges broken, purpur degraded into a crumbled variant, shulkers absent or shellless, ships crashed and mostly stripped, void-tear pools seeping up through the lower levels, First architecture growing on the purpur. Both are one structure set with two processors; the registry picks the state at generation and the Destabilised timers carry a city from one to the other at runtime.

How many (Rowen 2026-12-22: "at least somewhat reasonable spawn counts in domain. Actually more than outside one"): about 1.1 to every 1000x1000 End blocks of a domain, some two dozen in one domain, and 0.2 outside. They may start anywhere but within `cities.eyrieClearance` (500 blocks) of an Eyrie's centre and `cities.satelliteClearance` (200) of a satellite's or wild nest's island, on ground at `cities.minSurface` (56) or higher; before, they kept to a domain's outer fifth and to vanilla's 60, which most of our land lies just under, and a domain had one or two. The smoke check "End Cities are common" counts them (`gametest/CityCensus`).

The way up: a city has no wooden ladders, only Chorus Ladders (Rowen 2026-12-22: "no laddes in end cities at least not overworld ones"). Its Void Altar stands on the roof of its highest tower, among four lit posts that show from below (in a ruin some have broken off, one always stands) ("void alters go in the top of end cities"); a hatch and a Chorus Ladder lead out to it. That tower and the whole way to it from the city's foot (the houses, towers and bridges it was built onto) never break off or lean, and its towers and bridges lose no floors, in a Decaying City or as a city decays, so the altar can always be reached on foot (`city/CityTops`). Vanilla's own pieces can't be climbed without blocks or an Elytra (3 of 4 cities had a gap nobody can jump), so `city/CityClimb` adds what each lacks: a slim tower's steps wind on where two lay one over the other, a fat tower has a ladder up one corner and a gallery at the height of its doors, a tower's first ladder has a landing at each end, and a ruin's stairs stay, worn. A tower whose lower part is on the way breaks only above it (`city/CityLeanPiece`), and no city stands where a Crystal Cathedral will (`shelf/CathedralSites.meets`). The smoke check "End Cities made all at once" walks every city it makes from its ground floor to its altar (`gametest/FootPath`), and `scripts/tour.sh cityclimb` does it with a real player's keys.

Gravity lifts (Rowen 2026-12-22: "sometimes use the gravvity lifts to push you up or out to the boat"), `city/CityLiftPiece`, in some cities only. Beside the altar's tower, where there is clear ground for one, a crystal in a small floor lifts you past the roof (`cities.towerLifts`). In a Domain City with an End Ship, more than half the time (`cities.shipLifts` 0.6) the bridge the ship lies off ends in a jetty: its crystal lifts you to a second one on a mast that lies on its side, and that beam carries you across and sets you down on the ship's stern. A beam on its side (`gravity/Push`) doesn't flip you: it carries you along the way its crystal points at `gravity.pushSpeed`, holds you to its middle and slows to a drift at its end, so you always land where it was aimed. Only players on their own feet; an Elytra goes through it. A lift is built only where nothing else of the city stands in its beam. `scripts/tour.sh citylift` rides them with a real player. Trees, Shelf Crystal and floating islets keep out of the beams (`city/LiftBeams`).

#### The rooms

**End Ships** (`city/CityShip`, docs/23) are fitted out too, every one: a sail of thin glass shaped like a moth's wings under a long yard, a spare spar and bales on deck, lamps astern, a cable let go under the bow, a table and two places to lie in the cabin. The hold says what the ship was for: half are hung with the husks of the cocoons its wings came out of (`moth_husk`, which breaks into String), a quarter are loaded with stone for the next city, a quarter fitted with places for those who could not walk aboard. A wreck's sail hangs in tatters. The stern deck stays clear for riders of the gravity lift. Tour: `scripts/tour.sh st-ship`.

**No city is cut off.** World gen builds a structure only within 8 chunks of its start; about 1 city in 115 reached further, and lost the end of its ship. Such a layout is now rolled again (`cities.layoutTries`).

Vanilla's rooms are bare. Nine in ten (`cities.roomsFurnished`) now show what the First were doing in them as they came to rest (docs/23), by `city/CityRooms`, along the walls only: the stairs, ladders, doors, chests and the spot where a Stilled or a Wick stands stay free. On the ground floor, beside the door: masons' stock (purpur in courses, a pillar lying, a stub of wall), what a ship brought in (tendril bales, chain) or a shelf of the First's Urns. On the second floor: standing places between purpur pillars, a mark in the floor of each, some walled up, some empty with a chain hanging from the lintel, one or two with an urn. On the third: a chorus bed under the west windows, and on a table opposite an End Brewer in its cage between urns, which worked the bed's chorus (`cities.stillRooms`, six in ten; in a Decaying City it has broken out and is feral, where table and cage still stand), or else a model of the next tower. Under a wide tower's roof: bales, spare masts and a cable strung under the ceiling. They are places of work, not homes: no beds, no lamps. The two rooms built round their treasure stay as they are. Half the urns hold a little (`cities.roomUrnChance`, `pots/city_room`). In a Decaying City it is crumbled and partly gone. `scripts/tour.sh st-cityrooms` shows them.

#### Roofs and bridges

What the First did on top of the houses shows from afar (`city/CityTerraces`, docs/23). On most roofs (`cities.roofsUsed`, 0.85) stands one of three things: chorus beds with grown plants; the first courses of a storey nobody finished, a window already glazed, and the crane with the next stone still on its chain; or a mooring mast with a small sail to know it by, bales, and seats that look out. Four in five level stretches of bridge (`cities.bridgesDressed`) carry an arch, whole or begun and never closed; one still walks through, three high. In a Decaying City the mast is a stump with its yard beside it, the crane's arm lies on the roof and the chorus has lost its crowns; a living city that dies later loses whatever no longer stands on anything. A lift's beam keeps clear of them. Tour: `scripts/tour.sh st-roof`.

#### The undercroft

Some End Cities have an undercroft (Rowen 2026-12-22: "one repeatable vault room with a trial chamber they can have sometimes"; later that day, of every trial dungeon: "They need to be like small jigsaw dungeons"). A stair winds down round a post through the middle of the base floor, thirteen blocks into the island, to a few rooms of the city's own purpur and End Stone Brick, laid out by the trial dungeons' planner (docs/11, "Trial dungeons are small jigsaws"): halls and galleries, one to three side rooms and one chamber, now and then two. The way to the chamber leads through the **masons' yard**, where purpur was cut for the city: courses stacked ready, a pillar half sawn on its trestles, a stub of wall (docs/23). Side rooms: storerooms, shrines and cells with a Cracked Vault, a pool, a **roost** (niches in the walls, a Shulker asleep in one, a Cracked Vault) and a **nursery** (a Moth Cocoon among growing chorus). Chambers: the **hall** (the old one: a Trial Core among four pillars), the **dry dock** (a half-built End Ship over the fight), the **garden** (chorus beds under glass), and the trial dungeons' crossing and pit.

Each chamber's Trial Core runs like any other: three waves, then the vault pays everyone who fought, and each player can fight for it again after the usual cooldown. As in every trial, a wave grows with the group: each player in the arena past the first as it is called brings half of every squad again (`dungeons.partyMobFactor` 0.5, for up to `partyMost` 4 players; a leader still comes alone, a lone creature marked `fixed` is joined by a second only from the third player on, and over `waveCap` the biggest squads give way first). The core pays no Threshold Key, so a city is no short cut to the dragon. The city's own creatures come: Shellless, Stilled that have broken their irons, and in a living city one big Shulker to lead the last wave (a Stilled leads it in a Decaying City). In a Decaying City the rooms are worn, their panes broken, partly fallen in, and the waves lean on the Shellless.

It is laid out with the city, so it only stands where the island is solid enough to hold every room (`undercroft.solidGround`), and then only in some cities (`undercroft.chance`, 0.55; with the ground, about a third to half of the cities end up with one). `undercroft.minSideRooms`, `maxSideRooms`, `secondChamberChance` and `layoutTries` set its size, `roostShulkers` the sleepers. It keeps clear of quarries, wells, relays and cave biomes, and of trial dungeons, which keep to their own half of the ground between. Its two fights are `dungeon_themes/city_undercroft_alive.json` and `_quiet.json`. No other Shulker comes to a fight: more than one keeps a fighter floating under the ceiling, out of reach of everything (played 2026-12-22). Admins find one with `/endoverhaul locate undercroft`. Code: `structure/CityUndercroft` (the plan) and `CityUndercroftPiece` (a room). Checks: `-PsmokeOnly=undercroft` (`-PsmokeJvmArgs=-Dendoverhaul.allUndercrofts=true` for all it finds); looks: `scripts/tour.sh st-under`; played: `scripts/play.sh undercroft`.

Elytra come from Chorus Moths (2026-12-22, docs/12 "Moth Cocoon"). An End Ship carries one that has already happened: in place of vanilla's item frame an open cocoon hangs on the same wall with the finished wings out of it (`EndCities.wings`), whole on a Domain City's ship at vanilla's rate, damaged (`cities.elytraDurability`) on half the crashed Decaying ships. Use it or break it for the wings; a decaying city never crumbles the cocoon or the block it hangs on. A player who finds no city can raise a moth instead, so neither a city nor a kill is the only route to flight. The Dragonwing Elytra sits above both. Each city keeps its own count of ships while it is laid out (`mixin/EndCityBridgeMixin`): vanilla shares one, so cities laid out on several threads could lose theirs or get two.

### Loot

Diamond armour and weapons, iron and other basic materials are removed; players reaching End Cities already have that gear. Loot shifts to resources and strength: Void Enchantments, smithing templates, energy-dense materials (nether stars rarely, XP bottles, glowstone, redstone, wither skulls, mob heads, breath), End materials (chorus, shulker shells), and First-adjacent materials (sealed First Liquid, architectural fragments). Decaying City loot is in damaged vaults and in fragment blocks on the ground that break into drops, never item entities, and skews toward energy-dense materials and First Liquid.

A Void Enchantment is a physical item for a specific enchantment at a specific level. Right-click it on a held item and that enchantment goes one level above max; the book step is gone because vanilla anvils clamp above-max levels. An allow-list keeps it to enchantments where +1 means something (Sharpness, Efficiency, the Protection family, Unbreaking, Power, Looting, Fortune, Depth Strider, Piercing) and excludes binary ones (Mending, Silk Touch, Infinity, Channeling). Both city types hold a one-time enchanting altar on the same code path: in a Domain City the altar's rune and crystal colour say which enchantment it applies, in a Decaying City the effect is randomised from a weighted pool. One use each. The ceiling is always one above vanilla max, or one above a modded ceiling if a mod raises it, so the altar is always the top option. The repeatable source of power past max is Overcharge at a spent Void Altar; crystal tempering, the earlier answer, was cut on 2026-12-15.

The End has no enchanted books of its own (Rowen, 2026-12-23): Voidstep, Voidbane, Homing, Pinning and Rebound became enhancements (docs/24), and vaults that held their books give Void Enchantments or uncharged materials instead. The one enchantment left is First-sight, on spyglasses only: the violet view, lines from gates to their pairs, the sky's lights named and aimed at (docs/06). Only the First give it, for a First Trinket handed over with a spyglass in the other hand (docs/07); there is no book of it.

Smithing templates: End trim templates ship. There is no upgrade template: gear is enhanced with a material a creature charged (docs/24).

### Ranged gear and shields

Rowen, 2026-12-22 (from the mock-ups; the disc was dropped). Four ways to fight the End's jumpers, fliers and shooters, each made from vanilla things and useful outside the End. Numbers in the config under `gear`.

| Gear | Made by | What it does |
| --- | --- | --- |
| Chained Arrow | 4 Arrows round a Chain, for 4 | Hurts like an arrow and drops sooner. Its chain stakes what it hits to the ground for 5 seconds, with 2 blocks of slack; a flier is wound down to it first. With no ground within 24 blocks the chain hangs and drags it down. A teleport snaps it, unless the target is also Pinned |
| Chained (docs/24) | An enhancement, on any bow, crossbow or slingshot | Its shot runs out on 20 blocks of chain and reels in the creature it hits, up to 3 seconds, less its knockback resistance. One at a time; Multishot's middle arrow has the chain; putting the weapon away lets go |
| Rebound (docs/24) | An enhancement, on any shield | A shot that arrives in the half second after you start to raise it (longer at II and III) flies back to its shooter and counts as yours. The shield must have been down for a second (`restTicks`), so tapping it blindly only blocks (playtest, 2026-12-23). A Blaze's fireball, whose fire can't hurt it, lands as a plain blow of 2 hearts. Arrows, shulker bullets, fireballs (`#endoverhaul:rebounds`); not tridents, Piercing bolts, bottles or breath |

Dragons, bosses, shulkers and Liths shrug chains off (`#endoverhaul:shrugs_off_chains`): bringing a dragon down stays the Chain Anchors' job. Pinning Arrows and why they hit Endermen: docs/09. See it all with `scripts/tour.sh gear`; the art is made by `scripts/gear-textures.py` from vanilla's.

### Ender Relay and Ender Bundle

The Ender Relay is a naturally generated structure in the Wastes (never in Overworld villages: Rowen, 2026-12-19). Its shrines keep `relay.eyrieClearance` (256) End blocks off an Eyrie and `relay.satelliteClearance` (64) off a satellite's arrival room, so none stamps over the room, its arrival court or its waystones. Nor does one stand where a nearby End City's towers or bridges reach (`city/CityGround`). Found Relays break slowly and drop nothing (`registry/Sturdy`); players also craft their own (seven Obsidian round an Eye of Ender under a First architectural fragment), a separate block that a diamond pickaxe mines back, so drills and quarries can never take out a generated one (2026-12-18). A crafted Relay joins whatever pool its spot uses. Crouch + right-click deposits the held stack; right-click retrieves the most recently deposited kind (up to a stack); no screen at the Relay itself. A Relay holds items, not stacks: each kind is one line with a count, the newest on top. Inside an active domain every Relay shares one communal store capped at `relay.communalItems` (1728) items (refusals are visible), so a server coordinates; outside, a Relay draws on the player's personal store (`relay.personalItems`, 1728). Communal scoping is a config, on by default for private servers. A domain's clearance turns its Relays personal.

The shrine (`structure/EnderRelayPiece`, `relayShrine` in the startup config; rebuilt 2026-12-23, it was a small dark box that looked the same every time) is a paved round of End Stone Brick with purpur rays and a purpur kerb, steps in on the side the Relay faces, and over it one of three shapes: a **claw** of `clawRibs` (5) purpur ribs `clawHeight` (11) high that close over the Relay, one of them snapped; a **needle** `needleHeight` (14) high with the Relay in its eye and its broken tip hanging above; or a **fallen needle**, one leg standing and the shaft lying in two pieces on the ground beside it (it falls to the more level side). A First's Urn stands by `urnChance` (0.6) of them with a few pearls, fruit, rods or arrows. Tour `st-relay`.

A Relay shows how full its store is, to each player their own (Rowen, 2026-12-22): it is a glass tank in an obsidian frame, and light stands in it as high as the store is full, with an Eye of Ender riding on top that watches the viewer. Cyan light is the viewer's own store, violet a store everybody shares here (a living domain's, or what a fallen one left). Four lamps on the collar light one by one with each quarter, and turn gold with the eye when the store is full. Empty, the eye lies shut on the floor and the lamps are out.

The personal store is its own storage, apart from the ender chest. An ender chest a player places opens its usual grid with a Relay panel on the right (Rowen's 2026-12-15 call, the one deliberate exception to the no-screen rule): click a kind to take a stack to the cursor, shift-click to send it to the inventory, click with an item held to store it.

The Ender Bundle is a craftable complement: the vanilla Bundle recipe plus an Echo Shard and a First architectural fragment, drawing on the same personal store as out-of-domain Relays, with limited capacity and no access to a domain's communal pool. The First used similar resonant containers between their wells. Built in step 37 (crafted either from leather or rabbit hide and string around the Echo Shard and fragment, or from any empty bundle, vanilla (feature-flagged in 1.21.1, so survival needs the bundle experiment or a mod) or Metal Bundles, plus an Echo Shard and fragment; it holds up to `relay.bundleItems` (1152) items of the store).

Another Fragment sink (2026-12-20, structure audit ticket D): four Architectural Fragments and four Shelf Crystals round an Eye of Ender craft a Drifting Ender Eye (`recipe/drifting_ender_eye`), the reusable eye that drifts toward the nearest First well, so the fragments from arrival courts' urns turn into a way to find the First. The Shelf Crystals (Rift shrines' urns, the Crystal Shelf) keep it a reward for a first trip out rather than something crafted on landing, since an arrival court's urns alone hold enough fragments.

### Built (2026-12-16, overnight build)

- Overcharge (T16): an overcharged item has its own violet and gold shimmer, a few sparks in the hand and a thin charge bar. Spent Void Altars stand in points of interest: End City rooms beside a vault, First well courts, Threshold Stronghold storerooms and the Eyrie Spire forecourt. A Golden Chorus Fruit (eight gold ingots round a chorus fruit) lets a spent altar overcharge a food or a potion once; eaten, it blinks you a few blocks forward.
- The Eyrie Vault stands in the Eyrie Spire's vault pod (T13); the Spire also holds a cache, a Cracked Vault rolling `chests/eyrie_spire` (Round 3: no chests, barrels or other Overworld furniture in End structures; no Shulker Boxes either, T22c).
- Advancements for the new content (T22a): The Spire's Hoard (open the Eyrie Vault), From the Void (find a rare Void book), A Patient Rider (tame a Vaulter) and Lighter than Air (lead a Puffwisp). Since 2026-12-19 they sit in the End's own advancement tab with the rest of the tree (docs/03, Discovery).

## Biomes

Biomes are fixed at world gen by seeded noise and a few rules (V1-D, 2026-12-17; they replaced the old concentric rings round each domain): End Wastes is the default and most of the End, Chorus Grove pockets gather round the nests, the First Margin rings the First's sites, the Crystal Shelf and the Void Kelp Forest lie far out in the deep Wastes, and Obsidian Wastes and the rare Duskcap Forest lie in patches over the Wastes (V1-I); Inverted Shelf patches from half a domain's radius out, commonest in a living domain's rim and the deep Wastes, hang a range of spires under their big islands (1.0.0; more inside living domains 2026-12-18). Each biome has an alive and a quiet look, decided by the live life value of the dragons round it, not by the biome. Any biome can carry the domain effect; the registry decides whether it does right now. The tonal gradient is a rule: domains are the warm zone (lively, bounded, an ecosystem under a dragon), the Wastes are cold and sparse, the deep Wastes are strange and nearly empty. Every creature and biome is audited against the zone it lives in.

| Biome | Location | Character | Status |
| --- | --- | --- | --- |
| End Wastes | Everywhere between clusters | Sparse floating islands over the void-tear ocean; fields of wind-worn stacks (Dec 22); default biome; First habitat; Decaying Cities | Core |
| Chorus Grove | Noise pockets anywhere past the Eyrie's clearing (`groveCover` 0.1, Dec 21: "most biomes can be anywhere"); alive in a living domain, withered (Unstable chorus) and quiet where life is low | Dense chorus growth, reduced visibility where alive; stabilised near the Roost | Core |
| First Margin | Round the First's sites (a ragged ring, firstMarginRadius) | Transitional; degrading wells, the First venturing in after a clearance; a pulse of light running out from the well, way cairns whose capstones point at the well (Dec 22) | Committed |
| Crystal Shelf | Noise patches anywhere past the Eyrie's clearing (`shelfCover`, Dec 21: "most biomes can be anywhere"); ignores life | Clusters of leaning, tapering crystals (Dec 22), low-gravity pockets | Built (step 37) |
| Void Kelp Forest | Noise patches anywhere past the Eyrie's clearing (`kelpCover`, Dec 21); always alive | Void Drifter habitat; tall void-tendrils hanging from islands; on top groves of tall, wind-bent kelp to climb (2026-12-23, below) and Kelp Crowns (2026-12-22), leaning stalks of Tendril Mat with a ragged weeping crown, and kelp hanging over the rims (`worldgen/KelpCrownFeature`; `kelpBell.crownsPerChunk`, `crownMin`/`crownMax`, `crownMat`, `fringe*`) | Committed |
| The Ribbons | Along long, snaking strips of End Stone in noise regions of the outer Wastes (V1-J) | Strips a few to ~30 blocks wide with crumbled edges, hundreds long, rising and falling, sometimes stacked or crossing; plain End Stone with a worn track, windward edges curled up (Dec 22), sparse chorus, wind | Built (V1-J) |
| Obsidian Wastes | Uncommon noise patches over the End Wastes anywhere past the Eyrie's clearing (`obsidian.innerLimit` 0 since Dec 21; was 0.65 of a domain's radius) (V1-I) | End Stone still most of the ground; obsidian patches, outcrops, ridges, fans of leaning shards, glowing cracks (Dec 22), rarely a spike's stump; crying obsidian weeps where dragons live | Built (V1-I) |
| Duskcap Forest | Rare noise patches anywhere in the End Wastes, domains included (V1-I) | Giant Duskcaps on pale stems, small stalks, mycelium patches, ground mist; caps glow and spores drift where dragons live, dim and still where none do | Built (V1-I) |
| Inverted Shelf | Rare noise patches anywhere past the Eyrie's clearing (Dec 21: `innerLimit` 0 and one cover, 0.12 since Dec 22, in and out of domains; before, from half a domain's radius out, commoner far out) (1.0.0) | Big islands keep a plain End Stone top but hang a range under them: flat downward terraces, stepped spires narrowing to needles, shelves jutting out as ledges; Driftvine and End Rod lanterns hang thick and motes fall upward where dragons live, bare stone and rising dust where none do. Reworked 2026-12-22: the Shelf is the underside of ordinary islands, walked head-down in its crystals' fields (below) | Built (1.0.0) |
| Breath Fen | Noise patches anywhere in the End past the Grove, the Margin, the Ribbons and the Inverted Shelf (`breathFen.cover` 0.05 out in the Wastes, `coverDomain` 0.07 inside a domain), never the Eyrie's clearing (2026-12-19) | Low hollows in big islands with Breath Moss floors and tear pools; End Stone stays most of the ground. Alive: the lushest place in the End, Breathblooms, Grazers nesting, a thick pale haze. Dead: the moss greys (Ashen Moss) and crumbles to bare stone, pools dry and crack (Fen Silt), grey ash falls in place of haze, nothing spawns, no sound | Built (2026-12-19) |

Still Reaches (the old Balloon Fields) is cut: the Sift will own the whimsical, alive dimension, and the End's outer Wastes should be emptier, not cuter. Gravity is done with bounded field volumes saved with the generated island group, never a biome-wide rule: an entity inside the volume gets reduced or reversed gravity, outside it nothing changes. Gravity biomes stay out of domains. Within a domain the world behaves predictably; the esoteric biomes are rewards for the open void, they are the most engine-hostile item in the design, and none of them block a playable build.

### Biomes anywhere (Rowen, Dec 21)

"Most biomes can be anywhere; life decides alive vs quiet; mobs spawn in domains." No biome placement rule reads the distance from a dragon's domain any more: Chorus Grove (`biomes.groveCover` 0.1), Crystal Shelf (`shelfCover` 0.16), Void Kelp Forest (`kelpCover` 0.12), Obsidian, Duskcap, Inverted Shelf and Breath Fen are all noise patches with one cover in a domain and out past it, past the Eyrie's clearing. How alive one looks is the live life value's business (Grove withering and quiet spawn share, moss, blooms, caps, fen); the Kelp Forest is always alive and the Shelf ignores dragons. The Kelp Bell's deep tendrils lie anywhere in the Kelp Forest too (`kelpBells.deepPast` removed). Unit test `WastesShareTest` samples the map as the smoke test does (±200,000 End blocks, five seeds): the Wastes trio stays 40-50% (about 47%; the smoke log line `biome shares` measures the same way).

Kept on purpose, since they are not biome placement: the First Margin rings the First's wells, which stand out in the Wastes (`FirstWellSites`, the First live away from the dragons; wells age toward the domains); the Ribbons follow the strip terrain, which starts past the domains' edges (moving them is terrain work); Drift Crystal fields work only outside main domains (a mechanic); Onlookers stay out of a living domain (a live-state spawn rule: they come in once its dragon is slain); world-gen decoration density (trees, moss, coral) still grows with the seeded life toward a nest, and Wyrm Clutches sit in a domain's rim (they hold its life).

### Life catch-up: generated land follows the live life (Rowen, Dec 21)

"Make sure that it's not lazy and that the life works... existing chunks are much harder. I don't care. Find a way." World gen decorates for the dragons alive (the seeded life) and never reads live state; before this, already-generated land changed only by random ticks near players (slow, and never in a chunk nobody stood in for long). Now every loaded End chunk is brought to the life of the moment and kept there (`life/LifeCatchup`, config section `lifeCatchup`, STARTUP).

- **One rule set** (`life/LifeRules`), shared by catch-up, the blocks' random ticks and world gen: Breath Moss greys to Ashen Moss where dead (in a fen: the dead floor, `LifeRules.layDeadFenFloor`, the same call `FenFeature` uses at gen: bare End Stone on the `crumbleShare` spots, each remembered on its chunk (`life/Crumbled`, 2026-12-22) and grown back with its carpet or bud when life returns, unless something was built there, so revived land ends as full as land born alive; Ashen Moss with Fen Ash on the `ashShare` spots; outside a fen in the End only greying, `mossGreysEverywhere`), Ashen Moss greens and its ash blows off where alive; fen pools dry or fill whole; Grove chorus withers to Unstable below `chorusGrove.witherLife` (whole plant, litter, sprouts) and turns plain again at or above `groveReviveLife` 0.3 (`groveRevives`); Domain Coral (plants, fans, wall fans) bleaches unfed on its domain's clock (`DomainCoralBlock.bleachAt`, the chunk is looked at again when that clock runs out) and wakes fed; Abyss Moss, Tearspouts and Breathing Slate vents go quiet or wake (world gen now lays them with the quiet look the seeded life asks for, `LifeRules.deepLook`); a Breathbloom showing the wrong state gets its own scheduled tick; Duskcap caps light or dim a whole cap at once by the live look at the cap's middle (`LifeRules.settleCap`; world gen grows them by the seeded life, so a new forest needs no catch-up). Each rule is idempotent. Left to their own systems: crying obsidian's share (kept as placed by design; its weeping follows life), bloom power.
- **Looks** (`life/LifeLook`, pure): a spot's look is a few fields (moss dead/between/alive by `breathFen.deadLife`/`aliveLife`; grove withered/between/plain; fed: an active domain or a Heart's zone; deep awake by `deepLayer.aliveLife`). "Between" never asks for a change. The live life is the dragons' (`Domains.life`, with Wyrm Clutches and Heart Hollows through `LifeSpots`) or a placed Heart's zone (`breathFen.heartLife`).
- **Backend state**: each chunk stores the look its blocks show (`ChunkLife`, attachment `endoverhaul:chunk_life`, saved with the chunk: a 9-point signature, its life key, a catch-up's target and progress so an unloaded chunk resumes where it stopped, a redo time). A chunk with no record shows what gen laid (the signature of the seeded life).
- **Staleness**: a chunk is checked when it loads, and loaded chunks are swept round-robin (`sweepPerTick` 32) for a changed *life key*: each nearby domain's state, kill time and fading strength (steps of `strengthStep` 0.0625; the per-domain epoch, read straight off the registry, so a kill, a resummon, an abandonment, a wild dragon's return or a young dragon's domain all show), the life-spot epoch (`LifeEpoch`, bumped when a Heart is set down or taken, a brood egg taken, a Heart Hollow's Heart moved or a vein woken) and a slow clock (`spotRecheckTicks` 2400) for spots that fade by time. A check (`checksPerTick` 8) samples the live look at 9 points; if the chunk shows another, a catch-up starts.
- **Gradual, budgeted catch-up** (like a seasons mod's snow, but bounded): the change crosses loaded land as a ragged front (`life/LifeFront`, 2026-12-22; before, every chunk changed at once in a scatter that read as noise): in from the rim toward the Eyrie as life goes, out from the Eyrie (or a placed Heart) as it returns, at `frontSpeed` 0.6 blocks a second, a new front every `frontSpan` 160 blocks so no loaded chunk waits longer than about four and a half minutes. A chunk's 256 columns are visited in the order the front reaches them, paced over `dieMinutes` 1.5 (dying) or `reviveMinutes` 2. A chunk that loads after the change, or with no dragon or Heart as its cause, takes a fixed shuffle at once (`CatchupPace.order`). While a catch-up has a chunk in hand, waiting for its front or under way, the blocks' own random ticks leave their look alone (`LifeCatchup.holds`), or they would turn at random ahead of it. A column is read from its surface (heightmap) down, only in sections whose palette may hold a block that follows life (a chunk with none is done at once, unread); each such block gets the look of the nearest of the chunk's 9 samples (no life sum per column; the chunk ends showing exactly the signature it records). Every tick stops at `budgetMicros` 500, `blocksPerTick` 64 or `readsPerTick` 8192; jobs share the tick round-robin. A block that changes under open air gives off a wisp (`particles`, `particleChance` 0.6, seen from `particleRange` 80 blocks: flakes of ash that lift and sink where it dies, violet motes that climb where it wakes; `client/LifeParticle`). Server thread only; unloaded chunks are never loaded or touched.
- **New chunks** are born at the life of the moment: on first load, a chunk whose gen look differs from the live one (a slain domain, a Heart's zone, a Grove out in the Wastes, which gen grows plain) is converted at `newChunkMinutes` 0 (as fast as the budget allows); one that matches is only recorded.
- Admin: `/endoverhaul life` (this chunk's applied life and catch-up, the tick stats), `/endoverhaul life recheck`.
- Tests: unit `LifeCatchupMathTest` (looks, merge, gen look, the shuffle spreads, the pace, the budget) and `LifeFrontTest` (the front's direction, its longest wait, its ragged edge); game tests `LifeCatchupGameTests` (a slain dragon's patch greys gradually, part grey half way; a Heart revives a quiet patch through the epoch; a 27x27x6 patch keeps `blocksPerTick` every tick and the time near the budget; the record survives a save and load; a new chunk is born at the live life, and one already matching starts no catch-up; a Grove withers and recovers); smoke check `Life catch-up (Dec 21)` (`gametest/LifeSmoke`: the nearest alive fen on real terrain greys in place when its domain is set slain and greens when it returns, and the run's worst catch-up tick is logged). Tour: `scripts/tour.sh life` (`client/LifeTour`).

### Built (2026-12-16, overnight build)

- Ground (T6): the Chorus Grove stays End Stone with small soil patches (a Crusted End Stone rim, a Pebbled Loam ring, a Chorus Loam core) that grow commoner further in (2026-12-17: Rowen wanted End Stone dominant), with Breath Moss (the only soil for Breathblooms and Grove Sprouts) and its carpet; Void Slate lies under the islands; the breath burns the ground round the Roost in Scorched End Stone fans.
- Chorus (T7): three chorus types. Unstable chorus (hot pink to near-black) grows at domain edges and through dead domains; pith trees come in two Parasol shapes per type, with hanging Driftvine. Tear pools (T11) sit on flat island tops in the Grove, the Wastes, the Margin and the Shelf.
- The Eyrie (T13): the nest is cleared and raised as a rugged massif in a burnt clearing (a cliff side, a long skirt, an off-centre sub-peak, buttresses and gullies), the pillars stand further out, and the Enhanced Grove lies round the main island (`enhancedGroveRadius` 180 End blocks past the Eyrie's vanilla Wastes clearing): the Grove pockets nearest the Eyrie grow about twice the trees, blooms and coral, while the clearing itself stays plain End Stone; the whole area draws more Grazers and Wyrm nests, the Eyrie's sound and Ember Fall. The Eyrie Spire stands between the arrival portal and the perch.
- Domain weather (T14), rolled per living domain and weighted by its age: Dragon Storm (the clouds spiral to the Roost, purple lightning scorches pillars and ground, the dragon wakes and circles), Ember Fall (warm motes, faster growth, Crawlers work twice as fast; likelier on the Eyrie's island), Hush (the fog lifts, sound drops away, the dragon sleeps deep; Endermen are left as vanilla has them) and Mote Swarm (night only, rivers of motes through the trees). `/endoverhaul weather` reads and forces it.
- Starfall (2026-12-22, Rowen: "more like a rare weather event"; `starfall/`, section `starfall`): the one weather of the whole End at once. Each day of world time has a 15% chance (`chance`) of holding one, 2 to 4 minutes long, worked out from the seed and the clock, so nothing is saved. While it lasts:
  - Streaks cross the sky, all out of one quarter of it, and stars fall far off in front of the clouds and past the islands (`skyStreaks`, `farStars`; only drawn, `client/StarfallView`).
  - Every 10 to 22 seconds one real star (`FallingStar`) passes 28 to 88 blocks from each player on its way down from y 440, singing as it nears their height. Two in three make for ground in the player's own layer; the rest (`strayChance`) come down anywhere, often past the edge into the deep void.
  - A star that lands scorches a little End Stone, lights the place, rings, startles creatures near it, and burns out after a minute. It hurts nothing. One that falls into tears or water is gone.
  - Whoever touches it has it: 25 experience and a roll of `gameplay/fallen_star_{sky,islands,deep}`, richer in the deep void, all of things the End already has. Caught before it lands it is rolled twice, with the advancement "Before It Lands".
  - `/endoverhaul starfall [start [seconds] | stop | star]` reads, forces and ends it (one of the seed's own comes back if the server restarts while it would still be on). Pictures: `scripts/tour.sh starfall`. Not the dragon's Starfall Dive, which is an attack.
- Drift Crystals (step 37; placed fields 2026-12-17): a grown crystal holds a field of `shelf.fieldRadius` (12) in the End outside every domain. A placed one holds a smaller field (`heartFieldScale` 0.5 of it) for free inside a placed Dragon Heart's zone (the Heart's `heartCrystals` nearest) or with a player-placed End Crystal (one set down from the item, without the bedrock base) within `shelf.endCrystalRange` (4) of it, for as long as that End Crystal stands (2026-12-19; it still explodes if hit, and its XP is not touched; game test `anEndCrystalPowersAPlacedDriftCrystal`), and anywhere else, in any dimension, while it has XP: crouch-use it with an empty hand to feed it `shelf.placedFeedLevels` (1) of your levels, up to `placedMaxStoredXp` (1000) points; while its field is on outside a Heart it uses a point every `placedDrainTicks` (100) and goes out when empty. Breaking it spills what it holds. A redstone signal stills any crystal and stops the drain. The store is a block entity (`shelf/DriftCrystalBlockEntity`, ticking only on placed crystals); whether it has XP is the block state `fueled`, so `DriftFields` still answers from block states alone, gated by an index of fed crystals in loaded chunks. Jade shows the field and what it runs on (Heart, End Crystal, stored XP, or unfed). The crystal checks for an End Crystal once a second with its Heart check and then counts as fed, so field checks stay block states. Game test `aFedPlacedCrystalHoldsItsFieldUntilItsXpRunsOut`. Look (Rowen, 2026-12-22: Shelf and Drift Crystals must be easy to tell apart; `scripts/drift-crystal.py`): a star-gold gem floats over a cradle of Shelf Crystal stubs with loose shards circling it (`client/DriftCrystalRenderer`) while it holds a field, and lies dull in the cradle when it doesn't; the block state `heart` says a Dragon Heart powers it, for the look only. Shelf Crystals stay upright, icy clusters.
- Drift fields at home (gameplay audit C, 2026-12-19; `config/ShelfHomeConfig`, section `shelfHome`): a working placed crystal (fed, Heart- or End-Crystal-powered, not stilled) now does what a grown one does, smaller and slower, so the Suspended End Stone recipe and the Shardmole's bud drop have a use away from the Shelf. Its field holds Suspended End Stone up (`placedHoldsStone`, on); stone left hanging falls on its next check once the field goes out. A Shelf Crystal Bud in it grows at `placedBudGrowth` (0.25) of `budGrowthChance`, and each stage costs the crystal `budXp` (5) points from its store; with less stored the bud waits, even when a Heart or End Crystal keeps the field itself up (the End Crystal pays for the field, XP pays for the crystal it grows: they stack). Jade on a bud in a placed field says whether it is growing or waiting for XP. `DriftFields.holdsStone`, `budGrows`, `payingFieldAt`, gated by the same Heart and fed-crystal checks. Game tests `aFedPlacedCrystalGrowsBudsSlowlyAndPaysForEachStage`, `suspendedEndStoneHangsInAFedPlacedFieldAndFallsWhenItGoesOut`, `anEndCrystalFieldHoldsStoneAndBudsGrowOnlyOnStoredXp`.
- Creatures by zone: Vaulters (T12) in the Chorus Grove; Puffwisps (T20) over the Wastes, the Crystal Shelf and the Grove's edge; small groups of feral Brewers in the Grove, the Duskcap Forest and alive Breath Fens, some with an Ingestor: often in a fen, now and then in the Grove (T13a; `brewer/WildBrewerSpawner`, config `wildBrewers`; see docs/12).

### Biomes by noise and rules (V1-D, 2026-12-17)

- The rule (`lattice/EndZones`, pure; `worldgen/EndBiomes` feeds it the config and the First's sites): First Margin within `biomes.firstMarginRadius` (112 End blocks, edge ragged by `firstMarginWobble`) of a First well (`worldgen/FirstSites`: every site of `EndLattice.wells(seed)` that the well set's exclusion zone lets stand, no End City placement within 3 chunks, the same test as `first.Wells.stands` but on the seed alone, so Margins and wells always agree; the Margin's chorus and floating islets keep `firstWells.featureClearance` (18) off a well's Heart); End Wastes within `eyrieWastesRadius` (128) of every Eyrie, so the arrival and the nest keep the vanilla look (checked first: a Margin never reaches it); Chorus Grove where a pocket noise (`grovePocketScale` 224) clears a bar that drops as the seeded life rises (`groveCover` 0.45 of the land at full life, falling with the life shape toward a domain's edge, none past the edge of every domain, so a pocket never spills into the life shape's tail where flora, coral and rough ground read "outside"); past the nearest domain's edge (main or wild), Crystal Shelf patches (`shelfPatchScale` 320, `shelfCover` 0.6) start at `crystalShelf` (700 Overworld blocks) and thicken toward `deepWastes` (1000, wandering `deepWastesWobble` 150), past which is the Void Kelp Forest with `shelfDeepCover` (0.2) of it in Shelf patches; everything else is End Wastes (about 60% of the End). Biome ids are unchanged. Inverted Shelf: built in 1.0.0 (below).
- World gen decorates the potential, never the live state: Grove cover, soil, trees, chorus, Breathblooms, coral and stabilised and unstable chorus read only the seeded nests (`DomainLife.Shape` on every main and wild nest at full strength), so a domain slain before its chunks generate is not a patchwork; wild nests now grow Grove flora and coral too. Unstable chorus through a dead domain is no longer placed by world gen (it read the live state); it still grows at domain edges, and a runtime takeover of slain Groves is left for later. Soil patches lie inside the pockets (`groveSoilRamp` now 48 End blocks in from a pocket's edge; 1.0.0: the soil pass reads the pocket depth on a fixed world-aligned 16-block grid, `GroveCoverFeature.soilDepth`, so neighbouring chunks agree on every column and the ramp no longer blurs); trees grow only in pockets; the Grove's bloom buds generate open and their first check shuts them where the dragon is dead.
- Runtime shows alive or quiet from the live life value: Breath Moss spread, bloom power, coral feeding, Grazer, Wyrm and prey spawns (V1-A), and now the Grove's Vaulters and wild Brewers (`quietGroveSpawnShare` 0.3 of them where life is 0) and the Grove's drifting dragon's breath particles (client); the haze, music and ambient bed already followed life.
- A domain's land outside the Grove's pockets is End Wastes by biome but stays smooth (no rough Wastes shears or craters) and grows no big spires; Liths still keep out of domains.
- The biome source caches each worker thread's last chunk of quart columns (`EndBiomes.quartZone`): 16 zone lookups a chunk, not ~1000 (about 1.6 ms down to under 0.1 ms a chunk, `QuartZoneCacheTest`); the rules record is read from config once.
- Tuning: `BIOME_PREVIEW=/tmp/map.png ./gradlew test --tests "*BiomePreviewTest"` draws the biome map round the spawn cluster (`BIOME_HALF`, `BIOME_SEED`, `BIOME_AT=x,z`). The tour's `biome-high` stops look down on Grove pockets from under the breath clouds.

### The Ribbons and more vertical terrain (V1-J, 2026-12-17)

- The Ribbons (`terrain/Ribbons`, pure; part of the noise through `worldgen/TallTerrainDensity`, the router's last `max`): long, snaking strips of End Stone 4.5 to 30 blocks wide (3 to 20 before 2026-12-19; `terrain.ribbons.widthMin`/`widthMax`, changing along a strip every `widthScale` 260 blocks and now and then breaking), hundreds of blocks long, rising and falling `rise` 14 blocks either side of `baseY` 66 over `riseScale` 520, with a `crown` of 4 blocks (3 before 2026-12-19) and a thin keel up to `keel` 10 blocks deep. Its cross-section is a lens (2026-12-18, the stepped edges): the crown's height is `crown` x (1 - (d/w)^2)^`crownShape` (0.1 since 2026-12-19, 0.2 before: a flat walk with a short shoulder) and the keel's depth `keel` x (1 - (d/w)^2)^`keelShape` (2: under the middle), so the strip thins continuously to nothing at its edge instead of ending in a 1-2 block lip over a ragged wall (`Ribbons.profile`, unit tests `theProfileFallsSmoothlyToNothingAtTheEdge`, `aStripRoundsOverAtItsEdges`; on seeds 1-3 the exposed edge face averages 3.1 blocks against 3.9 before and 10% fewer one-block steps across the top). The density is not interpolated, so a narrow strip running diagonally across the block grid still read blocky; the lens only removed the lip and evened the rim (the crumbled edges below answer that). A strip runs along a zero line of a domain-warped simplex field (`ridgeScale` 420: strips lie roughly 200 apart), its width set in blocks by |n| / |grad n|. They gather in noise regions (`regionScale` 1400, `regionCover` 0.35) from `start` 120 Overworld blocks past every domain's edge, growing in over `fade` 120 and dying away again by `end` 820 (short of the deep Wastes at 1000 less their 150 wobble, so the Void Kelp Forest and the open sea between clusters keep their own look and their tear spires); in `stackShare` 0.5 of a region a second, independent layer runs `stackLift` 28 blocks higher, so strips stack and cross. They stay vanilla End Stone through (no Void Slate on them) with a little vanilla chorus (`endoverhaul:combed_chorus`, rarer than vanilla's); the sea under them keeps the Wastes' tear spires, cave decor and dimensional tears.
- Wider strips with crumbled edges (2026-12-19, Rowen's pick in [docs/20](#the-ribbons), built): the strips are about half again as wide (`widthMin` 4.5, `widthMax` 30; the spacing and regions are unchanged) with a flatter, slightly thicker crown (`crown` 4, `crownShape` 0.1). A strip's distance and width are now measured through the domain warp (the warp had stretched or squeezed them by up to half, so some strips came out half as wide as their numbers); where the field lies nearly flat (a saddle, where a strip spreads into a slab) the slab keeps a smooth edge. The edge is worn by noise so the grid's steps read as erosion: it wanders in and out by `crumble` 2.2 blocks over `crumbleScale` 10 (plus a finer octave at a third of that), notches bite `notchDepth` 2.4 blocks in where their noise (`notchScale` 8) tops `notchAbove` 0.25, short overhangs run where their noise (`overhangScale` 14) tops `overhangAbove` 0.25 (the rock under the last `overhangReach` 2.5 blocks is cut back, leaving a level shelf `overhangThickness` 2 thick), and loose chunks float just off the edge (only where the strip runs at `chunkStrength` 0.9 or more; reshaped as rubble the same day, see the next point). Narrow stretches crumble less (fully from half width `crumbleFull` 5), a stretch under `minHalfWidth` 1.5 ends bluntly where a strip breaks, and the keel deepens at most `keelEdgeSlope` 1.2 blocks per block in from the edge. No floating dust: each column of rock is chained, face neighbour by face neighbour toward the centre line, to the strip's sound middle (a notch can't cut a speck off), every column holds a 2-block core round the centre line's height (or its shelf's level), and a loose chunk of radius 1.6 or more holds at least 10 blocks (`Ribbons.MIN_CHUNK_BLOCKS`). Unit tests: `theRibbonsAreDeterministicAcrossThreads`, `stripsAreAboutHalfAgainAsWide`, `theCrumbleStaysNearTheEdge` (no rock more than `crumbleReach` past the smooth edge; notches, chunks and shelves all turn up), `noFloatingDustSpecks` (seeds 1-8, block by block: every detached piece is 10+ blocks), `noFloatingDustWhereTheClearanceRamps` (the same round a structure: the chain reads every column it passes through at that column's own past and clearance, `Ribbons.Field`, so it judges it exactly as the column judges itself). A strip skimming an island reaches down into it by its centre line's crown and keel and by `Column.body`, blocks in from the broad line of its edge (2 at least, a narrow strip's middle three columns), so whole cross-sections reach down, never a lone stilt or a one-block fin along the keel. Cost unchanged at about 2 ms a chunk (smoke `world-gen timing`; the Ribbons' own maths about 0.37 ms a chunk in their regions, 0.21 before). Rock covers about 9% of a Ribbon region (5.7% before), the Ribbon biome about 18% (12%); the regions' cover is unchanged.
- Loose chunks as rubble, not boxes (2026-12-19, Rowen: the broken-off chunks read as cubes): each loose chunk is now a lump of rubble (`terrain/Rubble`, pure maths): one to `chunkLobes` 3 overlapping lobes, each a blob with a rounded top and a tapered underside like a tiny floating island (top height `chunkFlatness` 0.5 of the radius falling as (1 - t)^`chunkTopShape` 0.7, underside `chunkDepth` 1.1 of the radius narrowing as (1 - t)^`chunkTaper` 1.5), its outline bulging out past the radius by up to `chunkJag` 0.35 of it (three random harmonics round its middle, plus a random stretch), its high point shifted off the middle by the same share so one side is a long slope and the other a short broken face, its top and underside rolled by two short waves (`chunkRough` 1.6 blocks), and the whole lump tilted by up to `chunkTilt` 0.5 blocks per block. Lumps are bigger and fewer (first lobe radius `chunkMinRadius` 2.5 to `chunkMaxRadius` 4.5, one per `chunkCell` 11 cell at `chunkChance` 0.5), sit `chunkGapMin` 1.5 to `chunkGapMax` 5 blocks of air from the edge measured from their farthest reach, and up to `chunkDrop` 5 below the mid-crown. A lump is always one piece: every lobe column holds a core 1.2 blocks thick round the lobe's tilted middle, and a second lobe's middle sits low inside the first lobe's rock at its own middle column. Plain End Stone only. Unit tests (`RubbleTest`): one piece of 10+ blocks within its reach (also at the smallest radius), footprints fill under 80% of their bounding box, undersides taper, tops stand at several heights, sizes vary five-fold; the Ribbons' crumble and no-dust tests still pass. Tour stops `v1j-ribbons-rubble0..3` frame the lumps close up. Ribbon world-gen cost about the same (smoke: Ribbons + vertical terrain 1.8 ms a chunk in a Ribbon region, 1.7 before).
- The Ribbon biome (`endoverhaul:ribbons`, "The Ribbons"; `EndZones.Zone.RIBBON`) follows them: a column within `biomeMargin` 6 blocks of a strip, past the Grove and the Margin, is Ribbon whatever Shelf or deep Wastes lie round it, and wins over an Obsidian or Duskcap patch (V1-I; the strips are narrow and start 120 past a domain's edge, so both patch biomes stay common: `RibbonsTest.ribbonsLeaveThePatchBiomesReachable`). It is quiet by nature (out past every domain, life about 0): vanilla Wastes sound, Puffwisps drift over it, no Enderman Overhaul hunters; the haze and sound follow the live life value as everywhere.
- Taller islands (`terrain/TallTerrain`, pure; `terrain.vertical`): in noise patches (`liftScale` 380, `liftCover` 0.55) an island's thick middle (island height over `cliffHeight` 46, vanilla units) rises up to `liftMax` 38 blocks over its vanilla top behind near-vertical cliffs, each island its own height; on some a second tier stands on the thickest part (`tierHeight` 70, `tierShare` 0.45 of the first rise), leaving a ledge. The cliff faces wander a little (`overhang` 2.5, `overhangScale` 18) and flare slightly outward toward the top (`flare` 0.04): grooves, ledges and overhangs, not shreds. Only islands of radius `liftMinRadius` 24+ lift (fully from `liftFullRadius` 56), so there are no needles; `ClusterIslandsDensity.height(..., radius)` reports each column's island radius.
- Deep undersides: in `keelCover` 0.6 of the land (`keelScale` 300) an island's underside hangs up to `keelMax` 40 blocks below its vanilla bottom (deeper under lifted islands), deepest under its thickest part, jagged, never below `keelFloor` -30 (the sea is at -40). The keel starts 3 blocks above the vanilla bottom, so the End caves keep their rooms.
- Seams worth the dark (w6, 2026-12-20): the End caves had no way in and nothing to keep, so the Seam Crawler guarded nothing. Now a chunk whose cave decor found a chamber cuts a **seam mouth** with `caves.mouthChance` 0.15: a shaft `mouthWidthMin`..`mouthWidthMax` (2..3) wide from the chamber straight up to the sky, inside the chunk, never within `mouthClear` 16 blocks of a structure (no structure reference in the chunks round it), never over a cave biome's room or way in, never by an arch (it would hole the arch and cut its bench), never through a block entity or a fluid. Its rim is ragged: `mouthRubble` 0.4 of the rim's top blocks become cracked or plain end stone bricks (the First's broken lip) and `mouthLip` 0.35 crumble a block or two into the shaft. So the roof rule (`roofThickness` 10) now reads "the surface is holed only at a mouth": a dark 2-3 block hole in a big island is the tell. `caves.cacheShare` 0.35 of the old First carvings are **sealed caches**: a 3x3 frame of end stone bricks (some cracked) round a Polished Void Slate mark (not obsidian), set on the wall block the decor looked at so the mark always faces open cave, with a First's Urn sealed in the solid stone behind it (loot table `endoverhaul:chests/seam_cache`: Ender Pearls 1-3 always, Architectural Fragment 0.30, First Liquid 1-2 at 0.35, Echo Shard 0.12, a Keeper's Survey 0.06, the Lattice disc 0.02) and `cacheSacsMin`..`cacheSacsMax` (2..3) more Crawler Sacs on the cave walls within `cacheSacReach` 6. The pot is tagged in its block entity (`endoverhaul:seam_cache`); the tag never goes onto the item, so a pot picked up and set down is an ordinary pot. Breaking it pays the whole table to the breaker (the pot's one slot would keep a single stack; a sealed cache refuses items put in) and, in the End under a cave roof, **the crawlers answer**: every Crawler Sac within `seamCrawler.alarmRange` 8 hatches at once (`crawler/SeamCaches`, through `CrawlerSacBlock.hatch`, so each still needs a dark face and stays under `hatchCap` and `spawnCap`; light still holds them back, so a lit approach is the counterplay). The alarm sounds once per cache. A Crawler Sac broken without Silk Touch now drops `seamCrawler.sacStringMin`..`sacStringMax` (1..3) string. All world gen is chunk-local and seed-random (C2ME safe). Tests: `gametest/SeamCacheGameTests` (a cache carving seals a tagged pot behind its mark and the table always pays; the alarm hatches in the dark and not in light, a cache pays once; sac string; a mouth reaches from a built chamber to the sky) and the smoke check `seams worth the dark (w6)` (a mouth open to the sky and a cache sealed behind its mark near spawn; seed 20261214 cut 23 mouths and 6 caches round the Eyrie, seed 9001 22 and 7; 2-3 mouths in 25 are later capped by another feature's block). Tour: `scripts/tour.sh seam` (`seam-mouth`, `seam-cache`, from fresh chunks round the next cluster's Eyrie).
- Now and then (`featureCell` 320) a cell holds a floating island stacked over thick land (`stackedIslandChance` 0.2, radius 9-20, 8-18 blocks of air under it) or a weathered stone arch standing on it (`archChance` 0.15, half-span 12-24, rise 14-28, thicker toward its feet).
- Kept as they were: the Eyrie and `eyrieClear` 160 blocks past it, every satellite's and wild nest's island (`satelliteClear` 1.5 radii), the stepping-stone paths (`pathClear` 72 either side), and `structureClearance` 72 blocks round every spot where an End City or Ender Relay could start on land, a Keeper dungeon's planned footprint (the sites its start tries first, seed-only: `worldgen/KeeperDungeonSites`), a rift outpost's far half (waystone, shrine or crypt; `RiftExtraGates.plan`); `wellClearance` 40 round each First well's grounds (ramp `wellRamp` 48; wells are many, so they get a smaller ring) and `spireClearance` 16 past every Big Spire's rock (ramp `spireRamp` 32), so lifted land never buries a spire; in a domain the lift is `domainShare` 0.6 of the Wastes'; the End's origin keeps its profile too (`originClear` 128). The mask ramps in over `clearRamp` 96 blocks, so nothing ends in a seam. Stacked islands and arches need `featureMinMask` 0.85 at their spot and feet and keep their whole reach clear of spires, so no waystone, crypt or well lands on an arch's crown, a stacked top or a cliff lip. Everything only adds rock, so whatever reads the 2D island height still finds land; the rough Wastes leave lifted chunks unsheared and unstepped (their cliffs are the rough ground). Tops stay under `heightCap` 123 (stacked islands `stackedIslandCap` 120, arches `archCap` 121, ribbons `topCap` 122).
- The Ribbons get the same structure clearance (not the lattice mask): they taper to nothing round cities, relays, Keeper dungeons, outposts, gates and wells. A ribbon whose underside would hang within `islandMerge` 8 blocks over an island's top reaches down into it instead, so no strip hovers a block or two over the ground. The End caves carve the lifted rock, keels and ribbons too (the router takes the caves' min after the lift), so a keel or a mesa never plugs a cave. `endoverhaul:ribbons` is in `has_structure/end_city`. Every number above is in `terrain.vertical` / `terrain.ribbons` (noise scales `varietyScale` 150, `tierScale` 240, `topBumpScale` 11, `keelJagScale` 41, `keelJagFine` 6; ribbon ramps `regionRamp` 0.06, `stackRamp` 0.08; arch rib `archThickness` 4 + `archThicknessVariation` 2.5, `archWidth` 4 + `archWidthVariation` 3; spot search `featureEdge` 56, `featureStep` 16, land `stackedIslandLand` 64, `archLand` 72, `archFootLand` 52).
- Cost: the new density keeps a per-thread chunk of columns (island height on the quart grid, the mask on the chunk grid, cached cells) and answers most blocks from a y-range check: about 2-3 ms a chunk on one thread uninterpolated, against 550-1900 ms for the whole final density over the same blocks (the smoke test's `world-gen timing` log). Smoke: `Ribbons (V1-J)` and `vertical terrain (V1-J)` checks. Tour: `scripts/tour.sh v1j`. Tuning: `TERRAIN_PREVIEW=/tmp/dir ./gradlew test --tests "*TerrainPreviewTest"` (`TALL_AT`, `SIDE_Z`, `RIBBON_AT`, `TERRAIN_SEED`).

### The Inverted Shelf (1.0.0, 2026-12-17)

**Reworked 2026-12-22 (Rowen: "on the bottom of standard End islands, almost like a cave biome"). Where this part and the 1.0.0 notes under it differ, this part holds.**

- Shape (`terrain/InvertedShelf`): the underside of an ordinary island is the land, a rolling End Stone ground turned upside down with spires hanging from it. Its depth and spires grow from nothing at the rim to full by `fullHeight` 34, so toward the island's edge only a bare lip is left: that is where you step off and flip over. Cover is 0.12 (`lattice/EndZones.Inverted`).
- Crystals (`patchbiome/InvertedShelfFeature.crystalSpot`, pure): one Upfall Cluster per `crystalCell` 9 (12 until Rowen asked for more, 2026-12-22) with short prisms round it (`crystalStubs`, `crystalStubLength`) and a Driftvine by it (up to `guardVineLength`), so the fields join up over the whole ceiling and out past the edge.
- Fields (`gravity/Upfall`, `gravity/FlipMath`, config `gravity`): a round column running the way the crystal points, whatever block face it sits on, with nothing beside or behind it. Radius and length: grown 14 by 40, a chandelier's tip 20 by 48, placed 8 by 24; `quietFieldShare` 0.85 where no dragon gives life. Veins (Rowen 2026-12-22, `gravity/UpfallVeins`): a cluster grows glowing pearl veins into the bare End Stone within `veinReach` 3 of its foot (Veined End Stone; wild ones start with 4-9, `veinSpreadChance` 0.5 a random tick adds one), and each makes the field wider and longer, up to `veinBoost` 0.35 more at `veinsFull` 12. Break the crystal and they fade back to End Stone. Beams never change. Someone already walking a ceiling is still held up to `ceilingReach` 8 behind a grown crystal, as the ground rolls. The biome itself never flips anything.
- No death by flinging: nobody rises faster than `riseSpeed` 0.9 blocks a tick, and a fast faller loses `fallBrake` 0.4 of their speed a tick, so a field catches a long drop and, with no ceiling over it, bobs you at its top. Both are applied by the side that moves the entity (`Upfall.steady`, a player's own client): the server only sees a player's position in bursts. Leaving gives `leaveSlowFall` 240 ticks of Slow Falling and a guarded fall: until you land, no fall counts for more than `guardFallCap` 4 blocks. Both end once you have stood on something for `landTicks` 10, so a ledge you only brush on the way down does not drop you (2026-12-22). While you are within `renewReach` 12 blocks of a field the Slow Falling starts over at `slowFallRenewAt` 0.5 of its time (Rowen 2026-12-22), so it never runs low at the Shelf; away from them it runs out.
- Elytra (Rowen 2026-12-22): a field pulls a glider up too. The glide is vanilla's turned upside down (`FlipMath.glide`): looking up gathers speed, looking down spends it to sink, and nothing they brought in is taken off them. The field itself lifts a glider no faster than `glideRiseSpeed` 1.6 blocks a tick. The view stays upright in flight; touching the ceiling is the landing, where the wings fold and you stand on it head-down. Jump off and open them again to leave. A glider who flies out gets the guarded fall but no Slow Falling (it would make the glide endless), and opening wings ends the field's Slow Falling. Standing up on a ceiling, a player's own client moves them down to make room (`Upfall.sink`) and the server waits for that position. An Elytra held in either hand doesn't get in the way of using a Drift Crystal, an Upfall Cluster or the Gravity Crystal (`gravity/WingsInHand`), and each can be used while gliding. The same holds for the Gravity Crystal and the dragon towers' beams, whose chain wards still go for gliders. Drift Crystals already lighten a glide by lowering gravity.
- Beams: world gen can set a cluster's `span` state (1-15, 4 blocks each) for a thin field (`beamFieldWidth` 2.5) up something to climb. The Upturned's arena uses them, so most of its floor stays the right way up. During a trial nobody can sit a wave out up there: after `dungeons.hangSeconds` (6) head-down a fighter loses their hold and drifts down, and nothing flips them for `hangRestSeconds` (8).
- Upfall Shard trim (`gravity/UpfallTrim`, Rowen's pick 2026-12-22; the mod's only armor trim material): pearl with lilac, on any pattern and any trimmable armor (`client/UpfallTrimLook`). Each piece adds `trimSafeFall` 1 block of safe fall; four halve the fall damage left (`trimSetFallDamage` 0.5). It never touches gravity, jumps or flight.
- Tests: `UpfallTrimGameTests`, `FlipMathTest`, `InvertedShelfTest`, `GravityGameTests`, and smoke `Inverted Shelf` (at least 95% of the ceiling and 85% of the step off the edge lie in a field). Tour: `inv-walk` and `inv-rim` play it as a survival player and log position, gravity and health.

#### As built in 1.0.0

Mock-ups first (Rowen asked for the specifics to be mocked up): three options were drawn as voxel mock-ups, (A) a hanging range under big islands, (B) a ceiling layer of downward-growing islands with gravity-flip columns, (C) an upside-down twin under each island. A was picked: it is what the plan says ("hanging under big islands"), keeps End Stone tops and the vanilla look, is cube-shaped, and fits the terrain system as a few more rock intervals per column; B fights the 128-block noise ceiling and the lifted islands and covers the sky, and a real gravity flip is neither cheap nor robust in Minecraft (no ground contact upward, camera, mobs); C doubles every island's rock. The inversion is visual: the world hangs down and particles under it fall upward. Gravity is unchanged (the Crystal Shelf keeps the low-gravity pockets).

- Placement (`lattice/EndZones.Inverted`, pure; zone `INVERTED`, appended after `MUSHROOM`; config `invertedShelf`): noise patches (`patchScale` 288 End blocks) from `innerLimit` 0.5 of a domain's radius outward, `coverInner` 0.03 of the land at a domain's edge growing to `coverOuter` 0.08 `coverRamp` 900 Overworld blocks past it (the deep Wastes are its home). Past the Grove and a Ribbon strip it wins over End Wastes, the V1-I patches, the Crystal Shelf and the Void Kelp Forest; never the Eyrie's clearing or a Margin. Inside a domain the cover grows from `coverInner` at its edge to `coverDomain` 0.14 `domainBand` 0.35 of its radius in (2026-12-18: the domain-inner allowance; before, the range was so rare inside domains that its alive look was hardly ever seen, none within 80,000 End blocks of spawn on seed 20261214; now the nearest hanging island in a living domain lies ~3,600 End blocks from the spawn Eyrie on 20261214, ~5,000 on seed 1 (its nearest deep-hanging island of any kind is ~57,000 out) and ~5,800 on seed 77, smoke log `nearest hanging Inverted Shelf island inside a living domain`, unit test `invertedShelfIsSeenInsideLivingDomains`). The V1-J clearance mask still keeps it off the Eyrie, satellites, paths, wild nests and structure sites, and a Grove pocket or Margin still wins. The cover fades in from nothing over `innerRamp` 0.05 of a domain's radius past `innerLimit`, and over `clearRamp` 96 End blocks past the Eyrie's clearing and a Margin's farthest edge, so patches thin out toward them rather than ending in a straight cut. Seed 20261214: about 4% of the End; the nearest deep-hanging island lies ~18,800 End blocks from the spawn Eyrie (19,000 to 57,000 on the CI seeds). `/locate biome endoverhaul:inverted_shelf`. The biome source has an optional `inverted` field (`ClusterBiomeSource`); a data pack without it gets no Inverted Shelf, terrain included (`EndBiomes.setInvertedShelf`), and the source still encodes into level.dat without it (game test `aBiomeSourceWithoutTheInvertedShelfStillEncodes`). The chunk-corner cache the range reads is keyed on the placement in use and cleared on server stop.
- The hanging range (`terrain/InvertedShelf`, pure; through `worldgen/TallTerrainDensity`, the router's last `max`): under islands of radius `minIslandRadius` 26+ (fully from `fullIslandRadius` 48), from `rimHeight` 10 in, the underside hangs up to `undersideDepth` 10 blocks below its vanilla bottom in flat terraces `terraceHeight` 4 blocks high at the same heights across the island (the island's ground, mirrored), and spires hang from it: one per `spireCell` 21 at `spireChance` 0.7, top radius `spireMinRadius` 3 to `spireMaxRadius` 8, `spireMinLength` 22 to `spireMaxLength` 56 long (shorter toward the rim and a patch's edge), narrowing tier by tier (`tierHeight` 3) to a one-block needle. `shelfChance` 0.65 of the spires carry shelves every `shelfEvery` 3 tiers, jutting `shelfOut` 3 past their tier (`shelfThickness` 2), so their tops are ledges with air over them. Nothing below `floor` -36. The shape's other numbers: `thicknessExponent` 0.7 (rim to plateau), `thinUndersideShare` 0.25 and `thinSpireShare` 0.45 (what a thin island still hangs), `undersideJagShare` 0.35, `fadeSpireRadiusShare` 0.6 (spire radius left where the range fades), `reachIntoIsland` 3, `shelfTaper` 0.4. The range fades in over `edgeRamp` 0.05 of patch rank from a patch's edge, takes the V1-J clearance mask (none round the Eyrie, satellites, paths, wild nests or structure sites; weaker in a domain) and replaces the V1-J keel's jags where it hangs fully; toward a patch's edge the keel's depth comes back in step (times 1 - the range's strength), so no cliff stands where the range ends. World gen and the predictions (smoke, Void Slate, tour: `TallTerrainDensity.hangingColumn`) build a column through one builder from the same quart-grid island height and corner blends. Each column is one interval plus at most three shelves, answered from a y-range check (the keels' cost). The Void Slate leaves the range End Stone from `slateGap` 2 blocks above the vanilla bottom down (pale spires under a dark core).
- Growth (`patchbiome/InvertedShelfFeature`, by the seeded life): Driftvine on the undersides (`vineQuiet` 0.003 to `vineAlive` 0.012 of underside blocks, `vineMinLength` 2 to `vineMaxLength` 9, tips aged `vineTipAgeMin` 14 to `vineTipAgeMax` 21; ripe in `berryShare` 0.3 of it at full life), End Rod lanterns on the needles' tips (`lanternQuiet` 0.1 to `lanternAlive` 0.6), rare small Shelf Crystal Buds pointing down (`crystalChance` 0.004, `mediumCrystalShare` 0.33 of them medium). The scan starts just under `floor`. Tops stay End Stone (calm: roughness as the Margin's; no rough-Wastes shears in a chunk where the range may hang, since a shear would lift the whole range with its column).
- Alive and quiet (live life, client, `client/PatchBiomeAmbience`): under the rock, glowing motes fall upward (`upfallMotes` 3 a tick at full life); where life is 0 a slow grey dust drifts up instead (`upfallDust` 1.5), within `upfallRange` 24. They fall to the Upfall Crystals and Clusters hanging there (2026-12-23), so a shelf mined bare is still. Fog a deeper violet-grey, faint reverse-portal motes either way.
- Spawns and sound: Wastes land for the Scutter, the Hollow and the Peeled; a few Endermen; Puffwisps drift there; tear pools as in the Wastes; the Wastes' music and ambience. In `is_end`, `is_outer_end_island` and `has_structure/end_city`.
- Tests: `InvertedShelfTest` (hangs below the vanilla bottom and never under the floor, nothing outside a patch or under small islands, flat terraces, spires narrow to a needle, shelves are ledges, density matches), `EndZonesTest` (rare patches past the rim, commoner far out, only over the zones it may take, `NONE` makes none), smoke check `Inverted Shelf (1.0.0)` (`gametest/InvertedShelfSmoke`: biome id, the columns hang as predicted within 2 blocks, deeper only by a vine, lantern or bud no longer than `vineMaxLength` + 2, vines or lanterns hang, End Stone tops). Tour: `scripts/tour.sh inv` (`client/InvertedShelfTour`: side, edge, below, low and ledge views; alive then quiet where a patch lies in a living domain's rim).

### The Breath Fen (2026-12-19)

docs/20: one biome that exists everywhere, the dragon's life decides how alive it looks. Most fens are out in the Wastes and dead; the few near living dragons are the lushest place in the End.

- Placement (`lattice/EndZones.Fen`, pure; zone `FEN`, appended after `INVERTED`; config `breathFen`): noise patches (`patchScale` 240 End blocks; 144 before the w4 audit, when a patch ran ~58 blocks across, too small for its hollows; now ~90) over land the rules would otherwise make Wastes, Shelf, Kelp Forest, Obsidian or Duskcap; `cover` 0.05 of it outside domains, `coverDomain` 0.07 over the inner `domainBand` 0.5 of a domain's radius; never the Eyrie's clearing (fades in over `clearRamp` 96 End blocks), a Margin, a Grove pocket, a Ribbon strip or the Inverted Shelf. `EndZones.fenDepth` gives the depth into a patch (negative outside) for the terrain. Seed 20261214: nearest fen ~1,400 End blocks from the spawn Eyrie (~4,900 before the w4 audit's bigger patches), and alive (smoke `SMOKE nearest Breath Fen` / `nearest alive Breath Fen`). `/locate biome endoverhaul:breath_fen`. The biome source has an optional `fen` field (`ClusterBiomeSource`); without it no fen (`EndBiomes.setFen`).
- Hollows (`fen/FenFeature`, lakes step, chunk-local, pure shape maths in `terrain/BreathFen`): only in big islands (`minIslandRadius` 28 to `fullIslandRadius` 56, island height `rimHeight` 24 to `fullHeight` 60), up to `hollowDepth` 5 blocks below the island's top, deepening over `edgeRamp` 0.045 from a patch's edge, shaped by basin noise (`basinScale` 44, `basinShare` 0.6), kept off thin rock (`solidBelow` 6), off non-End-Stone tops and by the V1-J clearance mask off the Eyrie, satellites, paths, wild nests and structure sites. The floors get moss in ragged patches (`mossShare` 0.31 of a deep floor and less toward the edge so plain End Stone stays dominant, `mossNoiseScale` 11): Breath Moss with carpets (`carpetShare` 0.1) and Breathbloom buds (`bloomChance` 0.025) where the seeded life is at least `aliveGenLife` 0.2; elsewhere Ashen Moss, bare crumbled stone (`crumbleShare` 0.35) and Fen Ash (`ashShare` 0.3). Tear pools in about half the chunks (`poolChance` 0.7; their shapes are under "The growing biomes, alive"), lined with Fen Silt: wet where generated alive, dry and cracked where dead.
- Runtime follows the live life (`fen/FenLife`: the domain life, or `heartLife` 1.0 inside a Heart's zone), dead below `deadLife` 0.1, alive above `aliveLife` 0.3: Breath Moss in a dead fen greys to Ashen Moss (`greyChance` 0.25 a random tick); Ashen Moss recovers where alive (`recoverChance` 0.25 x life) and in a dead fen crumbles on its share of spots (`crumbleChance` 0.08) or gathers Fen Ash (`ashSettleChance` 0.05), which clears again where alive (`ashClearChance` 0.3). A pool's Fen Silt dries or refills its whole joined pool at once (`poolChangeChance` 0.2, at most `poolMaxBlocks` 256), the tears gone or back to the depth each silt block remembers. Breathblooms bud on living moss (`bloomGrowChance` 0.01 x life, `bloomSpacing` 3).
- Spawns: nothing spawns naturally in a fen with live life under `spawnLife` 0.1 (spawn eggs and spawners still work); Grazers nest in an alive fen (herd cap x `grazerFactor` 1.6).
- Client (`client/FenAmbience`): thick pale haze where alive (`hazeDistance` 36, gone `hazeClear` 14 blocks above the floor, `hazeMotes`), grey ash fog and falling ash where dead (`ashDistance` 64, `ashFall`), blended by life; tear bubbles and the domain's sound bed by life, silence where dead (music too). The haze comes from the wet Fen Silt near you and the ash air from Fen Ash, Ashen Moss and dry silt (2026-12-23, `blockAir`), not from the biome: dig them out and the air clears.
- Blocks: Ashen Moss, Fen Ash, Fen Silt (textures from `scripts/fen-textures.py`), one-line tooltips, loot, tags, the creative tab and info pages.
- Tests: `BreathFenZonesTest`, `BreathFenTest` (placement and shape maths), `FenGameTests` (moss greys and greens, crumbling share, a Heart's zone gives life, a pool dries and refills whole, nothing spawns when dead), smoke check `Breath Fen (docs/20)`. Tour: `fen` (alive, dying, dead, generated dead). Old worlds are out of scope.

### Obsidian Wastes and Duskcap Forest (V1-I, 2026-12-17)

- Placement (`lattice/EndZones.Patches`, pure; config sections `obsidian` and `mushroom`): laid over land the rules would otherwise make End Wastes, never the Eyrie's clearing, a Margin, a Grove pocket, the Shelf or the Kelp Forest. Obsidian: patches (`obsidian.patchScale` 192 End blocks, `cover` 0.14 of the eligible Wastes) from `innerLimit` (0.65 of a domain's radius) outward, so some lie in a living domain's outer ring and most out in the quiet Wastes. Duskcap Forest (the Mushroom biome): rare patches (`mushroom.patchScale` 448, `cover` 0.045; 256 and 0.035 before the w4 audit, when a patch was ~75 blocks across and too small to read as a place: now the mean straight run across one is ~115-127 blocks and the share ~2.4-3.3% of the map over eight seeds, unit test `duskcapAndFenAreBigEnoughToReadAsPlaces`) anywhere in the Wastes; it wins where both would be. Seed 20261214: about 7% and 2.8% of the End; the nearest of each lies ~4,600 and ~900 End blocks from the spawn Eyrie (smoke check; Duskcap was ~2,400 before the w4 audit). `/locate biome endoverhaul:obsidian_wastes` / `endoverhaul:duskcap_forest` find them.
- Obsidian Wastes (`patchbiome/ObsidianOutcropFeature`): obsidian ground in patches (`groundShare` 0.1 of island tops; End Stone stays most), at most `outcrops` low lumps, a jagged ridge (`ridgeChance`), `shards` leaning shards and rarely (`spikeChance`) a broken spike's stump per chunk. Crying obsidian is `cryingQuiet` 0.08 of it, rising to `cryingAlive` 0.3 with the seeded life. That share stays as placed (swapping blocks that give light later would mean a light update per block); the live life shows in how hard it weeps instead. Alive: crying obsidian in the End weeps up to `weepBoost` (4x) vanilla's tears with the live life (`mixin/CryingObsidianLifeMixin`, client); faint reverse-portal motes always. Fog a darker violet-grey. Spawns: Endermen; Hollows and Peeled walk it as Wastes; Puffwisps drift over it.
- Duskcap Forest (`patchbiome/DuskcapFeature`): now and then (`giantChance` 0.12 a chunk) a giant Duskcap, a mushroom-stem stalk 15..28 high (2x2 when tall, flared at the foot, leaning up to 3 blocks) under a broad shallow violet cap (radius 5..9) with a drooping rim; up to `stalks` small Duskcaps; mycelium patches (`groundShare` 0.2). The cap is a new block, the Duskcap (`patchbiome/DuskcapBlock`, LIT state, light 11 lit): world gen grows each cap lit or dim by the seeded life over its chunk against `glowLife` (0.2); life catch-up (`life/LifeRules.settleCap`, Dec 21) then switches each whole cap cluster (joined cap blocks, a giant's cap at once) by the live life at its middle when the life over its chunk changes, in catch-up's budget (`glowCheckInterval` and `glowChunksPerTick` are gone). No random ticks, so no block-by-block flicker or long trickle of light updates, and a forest goes dim after its dragon dies. Headroom: a Duskcap only grows on tops at least `giantMaxHeight` + 5 blocks under the build limit, so its cap always fits. Alive: glowing caps drop glowing spores, white spores drift and soft light motes rise (`spores` a tick at full life). Quiet: dim caps, still air. A low lilac mist lies among the stalks either way (`mistDistance` 72, `mistDistanceQuiet` 56, gone `mistClear` 20 blocks up; `client/PatchBiomeAmbience`), as thick as there are Duskcap blocks near (`blockAir.duskcaps`, 2026-12-23): felled, it clears. Spawns: a few Endermen; Puffwisps; Scutters (as in the Wastes, also in the Obsidian Wastes). Music: both patch biomes play the Wastes' music.
- Soft edges (w4 audit B1, 2026-12-20): the cover no longer stops dead on the biome's quart line. `EndZones.patchDepth` (pure; `EndBiomes.patchDepth` with the config) gives how far into an Obsidian or Duskcap patch a column lies in patch-rank units, positive inside and smooth across the edge; it fades out before whatever cuts the patch (a Duskcap patch for Obsidian, a domain's inner limit, a Grove pocket, an Inverted Shelf or Fen patch). Each feature samples it on a 4-block grid per chunk (25 asks, shared at the seams) and: ramps the ground share from `spillShare` (0.25) of full at the edge to full at `edgeRamp` in (`obsidian.edgeRamp` 0.08, about 24 blocks; `mushroom.edgeRamp` 0.025, about 30 blocks at patchScale 448); spills scattered specks of the same cover onto the End Wastes next door, thinning from `spillShare` at the edge to none at `edgeSpill` out (`obsidian.edgeSpill` 0.05, `mushroom.edgeSpill` 0.015, both ~15-20 blocks; `PatchLand.withSpill` reads the Wastes columns, one biome read per quart as before); and thins every outcrop, ridge, shard, spike, stalk and giant roll by the same fade at its foot, so the dense middle stays and the edge thins out. All of it is seed and position maths per column (C2ME safe); structure chunks are still left alone (`PatchLand.free`). Unit tests `patchDepthIsPositiveExactlyInThePatch`, `patchCoverFadesInFromTheEdge`. Old worlds are out of scope.
- Terrain: Obsidian ground is roughened like the Wastes and Duskcap ground like the Margin (gentler), and big spires use the same roughness; this only applies where the world's End biome source actually places the patch biomes (checked at server start from the End's level stem, `EndBiomes.patches()`); a data pack whose `cluster_biomes` source leaves them out gets End Wastes terrain there too. Old worlds are out of scope: placement seams existing ones.
- Tests: `EndZonesTest` (patches only over Wastes, Obsidian never in a domain's heart, Mushroom rarer, patches coherent), `PatchBiomeGameTests` (a cap dims with no life, small and giant Duskcap shapes), smoke check (both within reach of spawn on seed 20261214, biome ids right, obsidian and Duskcaps grown, End Stone still the commoner top). Tour: `scripts/tour.sh v1i` (alive, then the domain abandoned and quiet).

### Duskcap Forest rework (change plan Dec 20)

- Config section `duskcapForest` (`config/DuskcapConfig`, STARTUP). New chunks only; old worlds are out of scope.
- Bouncy caps (`DuskcapBlock.fallOn` / `updateEntityAfterFallOn`): a lit cap takes the whole fall and turns it back up (`capBounceFactor` 0.85 of the speed, landings slower than `capBounceMinSpeed` 0.2 just land; crouch to land). A dim cap, so a dead forest, is stiffer: it gives back `dimCapBounceFactor` 0.55 and lets `dimCapFallDamage` half the damage through (2026-12-22, after Rowen asked why Duskcaps don't bounce; a plain block before). `capBounce` turns both off. On an Elytra (Rowen, 2026-12-22, `CapGlide`) coming down on a cap throws you up by at least `glideBounceLift` 0.8 of your speed (never under `glideBounceMin` 0.9 blocks a tick; both times the cap's factor), still gliding; into a cap's low step you skip on, off a wall of cap you turn back, only the way you were stopped (`glideBounceBack` 0.5), and no cap hurts to fly into. The biome itself gives nothing.
- Elder Duskcap (`patchbiome/ElderDuskcap`): one per patch, in the chunk whose patch depth (at chunk middles, cached) is the deepest within `elderSpacingChunks` 4 and at least `elderMinDepth` 0.015 (patch-rank units, about 18 blocks in; a patch peaks at `mushroom.cover` 0.045). A 3x3 stem 26-30 tall (`elderHeightMin/Max`) on a flared 5x5 foot, `elderBrackets` 2 bracket caps (radius `bracketRadiusMin/Max` 3-4) at a third and two thirds of the height on opposite sides (lit, they are the bounce steps up), a radius-10 cap (`elderCapRadius`), and on its crown a Wayfarer's urn (`pots/wayfarer_duskcap_forest`) with an End Rod beside it. The Elder's chunk grows no other giants.
- Groves (`DuskcapFeature.grove`): deeper than `groveMinDepth` 0.005 into a patch (about 6 blocks), `groveGiants` 2 more giant rolls a chunk at `groveGiantChance` 0.6, each foot `groveSpacing` 7 from any other, heights staggered `groveHeightMin..Max` 10-22 so caps step up and down. No new mycelium block.
- Spore Puff (`patchbiome/SporePuffBlock`, the one new block): `puffsMin..Max` 2-4 tries a chunk on open mycelium. Walk into it or hit it: everything within `puffReach` 1 gets Levitation `puffLiftAmplifier` 7 for `puffLiftTicks` 17 (about 9 blocks) then Slow Falling for `puffSlowFallTicks` 60 more. A burst puff regrows after `puffRegrowTicks` 600 where the spot is alive (life over `mushroom.glowLife`, or a placed Heart's zone); anywhere else Breath Gel gives it `puffGelCharges` 8 regrowths (the home puff). Silk Touch only.
- Duskcaps join the Wellkeeper's asks (`first.asks.table`: `endoverhaul:duskcap*12=2`).
- Tests: `DuskcapGameTests` (Elder shape and urn, lit caps bounce high and dim ones lower, puff lift, gel regrowth, no drop without Silk Touch); smoke check "Duskcap Forest rework" (an Elder with its urn near the nearest patch; Spore Puffs grown).

### Something to find and something to fear (w3-biomes, 2026-12-20)

The combat audit (audit 2b) found that the open End had almost no threat: in all ten biomes the only natural monster was the vanilla Enderman. Several biomes also had nothing to take home. This change gives every thin biome at least one find and one threat. It adds no new mob or model: each threat is a mob the End already has, given a natural spawn where its story already puts it. Config section `biomeLife` (`config/BiomeLifeConfig`), STARTUP.
- **Stray tendrils** (`worldgen/StrayTendrilsFeature`, biome tag `endoverhaul:stray_tendrils`; Rowen, 2026-12-22): here and there an ordinary island hangs one small clump of Void Tendrils from its very underside, never in a cave: about one island chunk in thirteen (`kelpBell.strayChance` 0.2 tries, up to `strayStrands` 4 strands of `strayMin` 3 to `strayMax` 11). The Void Kelp Forest stays the one place they grow thick.
- **Wayfarers' urns** (`biomelife/WayfarerUrnFeature`, placed feature `endoverhaul:wayfarer_urn`, last in the vegetal step of the biomes that list it): a First's Urn on an open End Stone (or mycelium) top beside a small cairn of End Cobblestone, End Stone Bricks or cracked ones and an End Stone Brick wall post, `urnCairnHeight` 3 at most, with a fallen slab or two. `urnMarkerChance` 0.5 of cairns carry an End Rod that shows from afar. Where there are three blocks of level ground beside it (`halt`), something shows what whoever left the urn did while they rested there: a two-wide End Stone Brick seat on the Ribbons, a stack of Tendril Mats in the Void Kelp Forest, a bed of Duskcap Sprouts on mycelium in the Duskcap Forest, and in the First Margin smaller cairns in a row, one for each who walked along. `urns` sets the biomes and each one's share of chunks: Ribbons 0.05, Void Kelp Forest 0.03, Duskcap Forest 0.04, First Margin 0.03. Each biome's urn draws from its own loot table, `endoverhaul:pots/wayfarer_<biome>`, one stack: Ribbons (old roads): pearls, chorus, a Fragment, rarely a Drifting Ender Eye. Kelp: tendril pods, void tears, pearls, a Shelf Crystal, rarely a First Trinket. Duskcap: Duskcap Stew, Moth Dust, End Rods, pearls. Margin: First Liquid, a Bottled Void Mote, a Fragment, rarely an Echo Shard. Experience bottles go in all four. Urns keep off chunks with a structure on or by them. The feature reads only the chunk being decorated (thread safe). `UrnRules` (pure) parses the list; `UrnRulesTest` covers it.
- **Biome spawns** (`biomelife/BiomeSpawns`: every `spawnInterval` 100 ticks, each player and each kind rolls; then up to `spawnTries` 4 columns at `spawnRangeMin` 24 to `spawnRangeMax` 48 blocks; caps count within `capRange` 64; never on Peaceful or with doMobSpawning off; ticking chunks only; natural-spawn events apply, so a dead Breath Fen and the breath zone still refuse):
  - First Margin: **Aberrant Endermen** (`marginAberrantChance` 0.05, `marginAberrantCap` 1, never within `marginAberrantWellDistance` 24 of a Void Well). These are Firsts lost from their wells. The First hunt them, and one laid to rest near them is a kindness to their well (docs/07, firstTable). Natural ones are not persistent.
  - Crystal Shelf: **Shellless Shulkers** (`shelfShelllessChance` 0.06, `shelfShelllessCap` 2, groups up to `shelfShelllessGroup` 2). They are shulkers that shed far out where a shell makes no sense, and a Drift field makes their leaps long.
  - Duskcap Forest: **Seam Crawlers** come up into the shade under a **dim** cap: ground End Stone or mycelium with a cap block at most `duskcapCapReach` 32 straight above, block light under `duskcapCrawlerLight` 6 (`duskcapCrawlerChance` 0.2, `duskcapCrawlerCap` 3, which also counts cave crawlers, groups up to `duskcapCrawlerGroup` 2). A glowing cap refuses them, so a forest under a living dragon is safe and a dead one is not.
  - The Ribbons: **the Peeled and the Hollow** walk the strips as they walk the End Wastes (`ribbonWanderers`, on; `HollowSpawner.wastes`).
  - Breath Fen: **Tear Cubes** (and Tear Frogs) at an alive fen's pools. `breath_fen` was added to `tearPond.cubeBiomes` and `frogBiomes`; a dead fen still spawns nothing.
- Left as they were, since each already has a find and a threat: End Wastes (cities, wells, Hollow; Peeled, Tear Cubes), Chorus Grove (the warm zone: chorus, Brewers, Moths; angered Wyrms and their Shadows), Obsidian Wastes and Inverted Shelf (obsidian, End Rods and Driftvine; the Peeled), and the domains. The inventory per biome is in the w3-biomes report (`biomes.md`).
- Tests: the smoke check `Thin biomes (w3-biomes)` (`gametest/BiomeLifeSmoke`). It checks that every urn biome lists the feature and takes an urn with its own loot table on its ground (natural urns near the spots are counted in the log). An Aberrant stands on Margin ground and a Shellless on Shelf ground. A Seam Crawler comes up under a dim Duskcap, and lighting that cap refuses the spot. A Peeled stands on a Ribbon strip, and a Tear Cube sits on an alive fen's pool. Tour: `scripts/tour.sh bl` (`client/BiomeLifeTour`).

### The First's quarries (w4 ticket C, 2026-12-20)

The Obsidian Wastes are the third-largest biome on land but held nothing to draw a player in. Now they hold the First's old quarries: terraced pits the First cut into an island for their cut blocks.
- **Where** (`structure/ObsidianQuarryStructure`, structure `endoverhaul:obsidian_quarry`, set placement `endoverhaul:obsidian_quarry` = `worldgen/QuarryPlacement`): a random spread, one start per `quarry.spacing` (32) chunks square, `separation` 12, linear, keeping 2 chunks off End Cities. The patches are small, so a start looks up to `searchChunks` (3) chunks out, nearest first, for a spot whose middle and four points toward its corners lie in a biome of `#endoverhaul:has_structure/obsidian_quarry` (the Obsidian Wastes), at least `wellClearance` (128, the Peeled's own distance from wells) from every First well, `eyrieClearance` (320) from the nearest Eyrie and out of its breath-cleared ground, and 2 chunks clear of every spot an Ender Relay shrine could start. It tests at most `maxTries` (6) such spots: the ground under the footprint must be dry and level to within `maxStep` (3), and the island solid under the deepest cut. Big Spires keep off any place a quarry could stand (`ObsidianQuarryStructure.mayStandNear`, a seed-only check by the lattice zone, in `worldgen/BigSpireDensity`). Seed maths, the biome source and noise columns only: C2ME safe.
- **The pit** (`structure/QuarryLayout`, pure and unit tested; `structure/ObsidianQuarryPiece`): a rounded, slightly long rectangle `radius` (10) blocks out with ragged edges, cut in `tiersMin`..`tiersMax` (2..3) terraces `stepHeight` (3) high. Faces and floors are obsidian, crying obsidian at the biome's own `obsidian.cryingQuiet`..`cryingAlive` share by the seeded life, under a lip of the island's End Stone; chips of cobbled void slate in the floors, and pale End Stone Bricks along the brink of each bench so the pit reads as steps from afar, not as a black hole (2026-12-22). A two-wide haul stair of End Stone Brick runs from the rim down to the floor, a block a step. On the rim: spoil (`spoilShare` 0.18) and the First's lift frame, a purpur mast (`mastHeight` 8) on a pale foot whose boom (`boomReach` 5) still holds a cut block on its chain over the pit, a counterweight behind; its fellow lies fallen across the outer terrace, its end crumbled, a broken chain beside it. Behind the vault lies the stone they never fetched (`leftStoneLength` 9): a finished pillar of obsidian on purpur rollers, one end squared and carved, the other rough. Up to `stacks` (5) stacks of cut obsidian on the terraces and rim, up to `rubble` (2) heaps of Fragment Rubble, and a sculk scar (`sculkRadius` 3) on the floor where they worked.
- **Reward**: one Cracked Vault in the bottom face, framed in End Stone Brick under a carved lintel with two end rods before it, facing the stair; it opens by hand once for each player. `vault/obsidian_quarry` (`vaultLoot`): crying obsidian 3-8, obsidian 4-12, 1-3 Architectural Fragments, Echo Shard 0.15, Sealed First Liquid 0.10, Void Enchantment 0.05.
- **Threat**: the Peeled hold quarries. One persistent Peeled stands on the floor when it generates (`guard`), and natural Peeled spawns within `peeledRange` (32) of a quarry roll at `peeledFactor` (3x) (`structure/QuarryGuard`, one line in `peeled/PeeledSpawner`; loaded chunks only).
- No GUI: the guide's Cities and Vaults chapter and the Cracked Vault, Fragment Rubble and Architectural Fragment pages name it. Old worlds are out of scope.
- Tests: JUnit `QuarryLayoutTest` (terraces, the stair a block a step to the floor, the vault in the bottom face with a floor before it, the plan pure). Game tests `QuarryGameTests` (the piece cut into End Stone: open terraces, obsidian faces and End Stone lip, stair, vault on its table, one persistent Peeled; the table's payout; the registration). Smoke: `a First quarry` (one within 12000 blocks of the spawn Eyrie on seed 20261214, in the Obsidian Wastes, cut, obsidian floors, vault, guard, no Overworld furniture, seen by the Peeled spawner). Tour: `quarry`.
### Wayposts on the Ribbons (2026-12-21)

The Ribbons' landmark (change plan Dec 21, "Biome decisions": the Ribbons stay mostly empty, with Wayposts, mobs under the strips and Liths; no paved road, no Speed). A Waypost is a stair tower where a lower and an upper strip cross.
- **Where** (`worldgen/WaypostSites`, seed maths only, cached per square; structure `endoverhaul:waypost` = `structure/WaypostStructure`, set placement `endoverhaul:waypost` = `worldgen/WaypostPlacement`, biome tag `has_structure/waypost` = the Ribbons): one per `waypost.spacing` (384) square at most, `chance` 0.6. The middle `searchShare` (0.6) of the square is searched on a `searchStep` (6) grid, nearest its middle first, for a point where both layers' raw strips run; each is checked against the strips as world gen builds them (`TallTerrainDensity.ribbonColumn`): both strips under the 5x5 footprint, each walk level to `maxStep` (3), `minGap` (4) of air under the upper strip and a rise of `minRise`..`maxRise` (10..44), and both doors opening onto their strip's walk (the seeded wall first, then round). The placement names the chunk the crossing is in, so /locate walks the squares and finds the tower. The Ribbons already taper away round every other structure and well, so a crossing is always clear of them. C2ME: no level access, a `ConcurrentHashMap` per square.
- **Who made it** (Rowen, 2026-12-23: every structure was made by someone; docs/23): the First, once their paths stopped ending in air and could be walked twice. Where one strip of their long road passed over another they raised a stair, kept a light on top so the next walker would find it, and set a rod to point at the next well. It starts careful and ends rough, because their hands were closing. Endermen still walk the road and have carried some of it off.
- **The tower** (`structure/WaypostLayout`, pure and unit tested; `structure/WaypostPiece`; rebuilt 2026-12-23, its walls were dark slate and read as holes): 5x5 End Stone Brick walls with purpur corners and string courses and a Chiseled band every 6; cracked brick and End Cobblestone come in patches, hardly any at the foot, more and more toward the top. Inside, a stair winds round a middle column lit by Pale Void Froglights, one block up per cell, from the bottom door on the lower walk, past a door onto the upper strip (the shaft is cut through it), to the lantern `lanternLift` (5) over the upper walk. A horizontal End Rod juts from under the lantern toward the nearest First well within `wellRange` (3,000).
- **How it ended**, one of three: **lit** (a hipped purpur roof, a Pale Void Froglight and End Rods on top, soul lanterns round the anchor); **dark** (`darkShare` 0.35: the lamp's cage is empty, the upper half's lights are out, one corner of the roof has fallen in and lies on the upper strip); **unfinished** (`unfinishedShare` 0.25: the lantern's posts stand at different heights with one beam up, and the purpur for the roof is still stacked by the upper door; the light went up first).
- **Round it**: steps from each landing down (or up) to the strip, then a worn track that thins out (`trackLength` 12 in all; Worn End Stone and a few bedded stones, no paved road); at the foot the halt, a bench against the wall with a stone light and at times (`urnChance` 0.5) a First's Urn left for whoever came next (`pots/waypost`, sometimes Sealed First Liquid for the anchor); a hole or two high in the wall, and the blocks Endermen took out of it standing by the track. The lie of the land is worked out from the seed when the piece is made (`WaypostSites.walk`). Doors open where the strip runs on for 9 blocks, if any wall allows it.
- **Use**: change layers without pearls; the lantern's End Respawn Anchor is generated with `fixed=true` (a new block state, never on a placed anchor): it drops nothing when mined and can't be blown up or pushed (`anchorFixed`), and charges as any anchor (Sealed First Liquid fills it), so it is a rest stop and respawn point far out on the strips. Each Waypost is a First-sight star (`FirstSightTrip.Kind.WAYPOST`, within `starRange` 2,000 and the glass's range): lock it and the trip lands on the upper walk by the door.
- Guide page `waypost` (on the End Respawn Anchor in EndInfo), lang `trip.endoverhaul.kind.waypost`. Tests: JUnit `WaypostLayoutTest`, `WaypostSitesTest`; game tests `WaypostGameTests`; smoke "a Waypost ..."; tour stop `waypost` (one tower of each ending).

### The First's causeways (w6 A, 2026-12-20)

The Wastes were void with rocks in it, and every well floated alone about 230 blocks from the next (the w6 audit: 86% of neighbour links touched no land). Now each standing well is joined to its nearest neighbours by a loose chain of small stepping-stone islands, so the Wastes carry lines that lead from well to well, and the walk from a Lattice arrival to the next well is a run of hops and short bridges.

- **Links** (`lattice/WellCauseways`, pure and unit tested; wired by `worldgen/CausewayStones`): a well links to its `terrain.causeways.links` (2) nearest standing neighbours within `maxLength` (400, Heart to Heart); a link exists when either end picks the other (about 2.4 a well). Standing is `FirstSites.standing`, so a causeway never leads to a site an End City kept off. Links and their stones are cached per well region (cleared past 16,384).
- **Stones**: one about every `spacing` (24) blocks, the chain bowed to one side by up to `bow` (0.1) of its length and each stone pushed off it by up to `stray` (0.2) of the spacing; radius `radiusMin`..`radiusMax` (6..12, leaning small), stretched up to `stretch` (1.8) along the chain, peaked at `peakMin`..80 (lower is a thinner, domed stone), with a pebble beside it at `pebbleChance` (0.35). One in `gapChance` (0.08) is left out: a break to pearl or bridge. A stone's ragged edge keeps `courtGap` (18) off either Heart, so the court and islet stay clear; none stands in a domain (main or wild) or within `cityClear` (3) chunks of an End City placement chunk, so no city starts on one.
- **Terrain**: `ClusterIslandsDensity.height` adds the stones after the domain stepping stones, outside domains only, with the vanilla island profile and the same ragged edge. The stone's radius is reported to the V1-J gate, so a stone is never lifted, tiered or caved, and a Big Spire never takes one (its rim wants more land than a stone has). Rift extra gates check their far end with `heightWithoutCauseways`, so a gate never lands on a stone. Keeper dungeons need land over 22 x 42 and quarries keep 128 from wells: neither changes. Seed and lattice only, C2ME safe; chunk-gen time is unchanged within noise (the per-column cost is a 3x3 region look-up and bounding-box rejects, beside the debris loop's 961 cells).
- **Census** (`WellCausewaysTest`, seeds 20261214, 1, 42): the longest void run along a link's line falls from a median of about 225 blocks to 26 (p90 37; a run that long is a left-out stone). Wastes land share near wells rises from about 5.8% to 6.5%.
- **Road** (`worldgen/CausewayWaymarkFeature`, 2026-12-22: from afar the stones looked like any other islets): one bridge once ran from well to well. `margin.causewayRoadShare` (0.8) of the stones still carry a span of it, End Stone Brick paving three wide between two purpur kerbs (they are what shows from afar), along the way from the last stone to the next, worn through in patches, a kerb stone here and there, and each end snapped off up to `causewayRoadOverhang` blocks out over the void. Every `causewayWaymarkEvery`-th (5) stone has a milestone beside the road: a carved foot, a purpur shaft and an End Rod. Ruins of a road only: no lamps, houses or crossings.
- **Pylons and arches** (2026-12-23: from the side the chain still read as loose islets): two purpur pylons (`margin.causewayPylonHeight`, 6) face each other over the road on every stone that carries it, their caps level, about a third of them broken; a milestone stands instead on every fifth. Each end of a span is now the foot of the arch that once sprang to the next stone, `causewayArchDepth` (5) deep where it leaves the ground and up to `causewayRoadOverhang` (now 7) long. No wind-worn stack stands on the road any more (`CausewayStones.onRoad`). The ground of these stones stays level (no shears or steps, `CausewayStones.levelled`), and each chunk lays its own columns of a span from the seed's heights, so it comes out alike from whichever side you arrive.
- **Look** (tour `scripts/tour.sh causeway`): from elytra height behind a well the chain reads as a bowed line of small islands of mixed size and height running on to the next well, among the Margin's floating islets. Old chunks keep their void (old worlds are out of scope).
- Smoke: the standing well nearest the origin has a causeway with End Stone at a stone's centre within `firstWells.isletY` ± 12.

### Chorus Grove rework (change plan, Dec 20-21)

Rowen's Grove decisions, built (config `chorusGrove.*`, STARTUP):

- **Parasol trees** (Rowen's pick from four mock-ups, 2026-12-22; `chorus/ParasolTree`): Chorus Pith trunks whose thin Pith Limbs carry flat tiers of Chorus Fronds, a few in bloom, with a little Driftvine at the rims. Slim ones (`slimShare` 65%) have a one-wide leaning trunk; great ones (17-21 tall) stand straight round the amethyst geode. Fronds carry the tree's chorus type, never decay, and turn with the grove.
- **Spacing**: deeper than `canopyMinDepth` (10 blocks) into a pocket, one tree per `treeSpacing` (14) cell, `treeGapShare` (12%) of cells left open, so the ground stays walkable and lit. Nearer a pocket's edge sparse single trees stand. Plain chorus is thin between them (at most one plant a chunk).
- **Elder Pith**: one per pocket, in the chunk whose pocket depth is the deepest within `elderSpacingChunks` (4) chunks and at least `elderMinDepth` (20). 30-33 tall: a flared foot round the geode hollow (always there), a two-wide trunk, five long limbs with crowns and the widest crown over them. Its trunk's top shows through that crown, where a Wyrm lays; a nesting Wyrm counts an Elder's crown as `elderEggPreference` (4x) nearer than a plain tree's.
- **Wyrm Clutches**: at most one per `clutchSpacing` (320) cell, kept where its seeded spot falls in a domain's rim band (0.45-1.2 of the radius) and its chunk has land: a ring of Pith logs on Breath Moss round 3-5 brood Wyrm Eggs (block state `brood=true`, never hatch). It lies in its Wyrm's bed (2026-12-23, `chorus/ClutchBed`): she lay coiled once round it, pressed a trough a block deep into the ground and shouldered the stone up outside (`clutchBank`), and her trail winds off where she left (`clutchTrail`); the nest goes on the most level ground of its chunk's middle, so there is room for her. Tour `st-clutch`. While one brood egg lies there the clutch holds life `clutchLife` (0.5) out to `clutchRadius` (40) blocks through `domain/LifeSpots` (a provider list `Domains.life` takes the max of; the Heart Hollow's cradled Heart can register its own). So a slain domain keeps green patches round its clutches. Taking the eggs ends it. Client-side life (particles) does not see clutches.
- **Slain groves wither**: every `witherInterval` ticks, `witherTries` columns round each player in the End; a Chorus Grove column under `witherLife` (0.1) live life turns its first plain or stabilised chorus (a plant or a crown) Unstable, the whole joined plant at once, and its litter and sprouts. One way only.
- **Wyrm Eggs are food**: 10 hunger, 1.0 saturation; eaten by using it in the air (on a block it is set down).
- The quiet Hollow Pith dungeon has a few blink traps and a pushing beam. An arena's traps (`dungeon/DungeonHazards`) are things the room does, never marks drawn on it: a blink trap is a ragged hole with the void in it, a beam is a gust that raises dust the way it will sweep you, a pulse is the floor heaving out from the core, a fall is a loose block shaking overhead, a lift makes the ground's grit float up first.
- **One trial, one side** (Rowen 2026-12-23: "spawners in trial chambers need to not spawn mobs that are going to fight each other. They need to be more themed"). Every creature of a trial, over all its waves, is on one side, whose members never turn on each other (docs/12, "Turned on each other"); the game test `everyTrialIsOnOneSide` checks every theme:
  - Crawlers and Endermites: Chain Forge (quiet), Chime Warren, Hollow Geode, Drowned Curtain, Hollow Pith (alive), Lantern Crypt (alive), Sporehall (both), Wayfarers' Ruin (quiet), Elder Aerie (quiet), the Strayed Crystal and Lantern Hollows
  - Endermen, Aberrant, Peeled and a few plain: Drowned Cistern (quiet), Drowned Reliquary, Hollow Pith (quiet), Lantern Crypt (quiet), Long Road (both), Sunken Reliquary, the Strayed Deep Breach
  - the cities' own, with shells, without, in armour, and the Stilled: City Undercroft, Fallen Spire, Shulker Hive, Upturned, Starward Observatory, Wayfarers' Ruin (alive), the Strayed Heart Hollow
  - the Threshold Keeper's Chainbound Crawlers and Shellwards: Chain Forge (alive)
  - Wyrms and their shadows: Elder Aerie (alive)
  - Tear Cubes alone: Drowned Cistern (alive), the Strayed Weeping Grotto
- **Trial dungeons are small jigsaws** (Rowen 2026-12-22: "They need to be like small jigsaw dungeons that can spawn with 1 to 2 chambers, generally one. Some shitty vaults ... it's still fine to have some fighting pedestals, but vary it up"). `dungeon/TrialHalls` (pure) grows the rooms: a ruined court with a stair (FLIGHT) or a winding shaft (WELL) 15 blocks down, corridors, galleries, steps and junctions, three to five side rooms (fewer where the use needed fewer kinds, or the rock is short), one chamber, and a second at `dungeons.halls.secondChamberChance` (0.3, fewer in practice: it must fit). Storerooms, shrines and cells hold a **Cracked Vault** with modest loot (`vault/trial_halls`); a pool and a fallen hall hold none. Chambers: PIT, PLATFORM (the old pedestal), NAVE, ROTUNDA, CROSSING, TERRACE, CAVERN. Their stone, lamps and growth are their biome's (`structure/HallsLook`).
- **Each was made for something and is lived in by something** (Rowen 2026-12-23, "These aren't just boxes to kill creatures"; the briefs are docs/23). `dungeon/HallsPurpose` says, for each ground, what the place was for, who lives there now (alive and quiet), and which side rooms and chambers that use needed; no side room comes twice. The way in always leads through the **work room**, and the Trial chamber opens out of it: bays of the work (`structure/HallsWork`: grafting benches and a press, tanks, racks of duskcap, a fallen tower's stair and window, a hearth and an unfinished Keeper, benches and cairns, a survey laid out in the floor, raw and cut crystal, posts strung with cable, niches, furniture on the ceiling, hung chimes, biers, a masons' yard) stand down its walls, and again along the chambers', where the pillars, stairs and doors leave room (`TrialHalls.bays`). The second side room is the **den** (`structure/HallsDen`) of whoever lives there now, with `dungeons.halls.denDwellers` (1) of them at home, and they leave webs or blocks set down out of place in the other rooms. Walls keep what happened: a water line, soot, crumbled purpur. Look at them with `scripts/tour.sh halls-use`.
- `structure/TrialHallsPlan` looks for the place: four ways the stair can lead, a few plans each, up to `courtSpots` courts for a free-standing dungeon, and the plan deepest in rock wins. It reads only noise (safe under C2ME) and takes 0.3 s a dungeon on average and up to a second or so where the ground is poor, once. Every room must lie within 8 chunks of the structure's own chunk, or the game leaves it out. Behind a gate over the void the halls hang in an End Stone knot of their own. `openArenaShare` (0.15), and islands too thin for halls, keep the open arena below. Only a gate's first chamber pays Threshold Keys. Halls keep clear of quarries, wells, cities, other outposts, arrival rooms and cave biomes (their rooms and ways in, the entrance's court by ten blocks), and two dungeons near each other, or a dungeon and an End City that may have an undercroft, each keep to their own half of the ground between. `TrialHallsPiece.near` keeps geodes and most Void Tendrils (`dungeons.halls.tendrils` 0.1 get in) out; anything new that grows underground should ask it too. Checks: `-PsmokeOnly="Trial halls"` (`-Dendoverhaul.halls=N` for more).
- Every open arena's floor lies its own way (`dungeon/ArenaGround`, up to `dungeons.arenaRelief` 3 blocks up or down, a step at a time), so each is fought differently: casting plates with lanes between (Chain Forge), a valley between two crystal ridges (Chime Warren), a drained stepwell (Drowned Cistern), troughs across the sea bed (Drowned Curtain), cracks (Fallen Spire), combs of every height (Shulker Hive), rising growth rings with the creatures over you (Hollow Pith), open graves (Lantern Crypt), a causeway between ditches (Long Road), swelling caps (Sporehall), a half gone down in shelves (Sunken Reliquary), pits and heaps (Upturned), a slump and a heave (Wayfarers' Ruin). The core, the vault, the way in and the rim stay level. A gust sweeps over raised ground but passes over a trench two deep; a heaving floor reaches everywhere. A trial's Seam Crawlers mind no light, and a wave has at most `dungeons.shulkersPerWave` (1) Shulker, any more coming without shells: two would keep a fighter in the air. Levitation lets go of a fighter `dungeons.levitationTop` (7) blocks over the Core, as an open arena has no ceiling.

### Breath Fen rework (change plan, Dec 20-21)

Rowen's Fen decisions, built (config `breathFen.*`):

- **Terraces**: a hollow is cut to `terraceSteps` (4) whole steps of `terraceHeight` (2) blocks (`hollowDepth` now 8), so it reads as rings stepping down; a terrace's lip (a column beside a deeper one) is always moss. Up to `terracePools` (2) tear pools per chunk, each on its own terrace.
- **Rookery Stack, one per fen**: in the chunk where the hollow the fen would sink is the deepest within `rookerySpacingChunks` (4). An End Stone pillar 18-24 tall from the deepest hollow column, radius 3 to 2, 3-5 mossy ledges (Ashen Moss in a dead fen) where Grazers nest, a 3x3 pool on Fen Silt on top. Built by FenFeature inside its own chunk.
- **Tear-fall**: where the fen generates alive, a one-wide column of still Void Tears runs from the top pool down one side into a sealed pool at the foot. Tears are *sealed* when their column ends on solid ground above the tear sea (`fen/VoidTearsLift`): sealed tears never carry you home, and a sealed fall (tears with no still tears beside them) at least `tearLiftColumn` (3) tall lifts what is in it at `tearLiftSpeed` (0.3; crouch to sink). A pool, however deep, doesn't lift: you swim in it as in water, sprint-swimming included (Rowen, 2026-12-22), though nobody drowns in tears and mobs still sink. The lift comes from the block, not the biome.
- **Home tear pond**: `homePondMin` (4) or more joined Fen Silt set down by hand, with tears poured over some of it, fills the rest now and then (`homePondRefillChance`) only where the fen's life is alive (a living domain or a Heart's zone).
- **Dead fens spawn a few Peeled** (`deadPeeledChance`, `deadPeeledCap`, `deadPeeledGroup`, through BiomeSpawns); every other natural spawn stays refused in a dead fen.
- Not built: a Grazer spawn bias toward the Stack's ledges (they spawn on moss as before).

### The open biomes' land and wind (Dec 22)

The End Wastes, First Margin, Ribbons, Obsidian Wastes and Crystal Shelf each got a shape of their own. All of it is plain rock the biome already had, and what you would tune is under `openLand` in the startup config (`config/OpenLandConfig`); the shapes' own proportions stay in their maths classes. The shapes are pure maths in `terrain/` and `patchbiome/BladeFan`; the features write at most a chunk past their own.

- One wind blows over the whole End, toward `stacks.windDegrees` (25: a little south of east). Everything below follows it.
- Floating islets (`worldgen/IsletFeature`, in place of vanilla's `end_island` plate, in every biome that has `floating_islets`): lumps of one to three lobes (the Ribbons' `Rubble`), a quarter of them thin tilted shards, a quarter with a tapering root, undersides darkening to Void Slate (obsidian over the Obsidian Wastes).
- End Wastes: wind stacks (`terrain/WindStack`, placed by `RoughWastesFeature`) in place of the stepped spires: a flared foot, a thin waist and a cap that juts out downwind, level beds of Worn End Stone, and a scour behind. They gather in fields (`fieldScale`, `fieldCover`) and are rare between them.
- End Wastes: wind ridges (`terrain/WindRidge`, pure; drawn by `RoughWastesFeature`; `openLand.ridges`; Dec 22, eighth round). The floor between the stacks was a smooth table with stray one-block steps. Now low ridges lie along the wind in loose trains, as in a desert the wind has carved: a sheer blunt nose into the wind (`minHeight` 1.5 to `maxHeight` 4 blocks), a long back that runs out downwind over End Stone slabs, worn beds in the sides and a scoop a block deep round the nose. They lie in fields (`cover` 0.6 of the land, `scale` 120) with open flats between. All End Stone. A ridge stands only wholly in the Wastes and clear of structures, nests and cave mouths, decided from the seed and the structure starts, so every chunk it crosses agrees; it follows the ground, and an island's thin rim stays as it was.
- Ribbons (`worldgen/RibbonEdgeFeature`, `terrain/RibbonCurl`, `terrain/RibbonField`): along stretches of a strip the windward edge has curled up and the walk sweeps up into it like the wall of a half pipe; a worn track wanders down the middle.
- End Wastes' Waymark Arches (`terrain/TallTerrain.Arch` with `waymark`; the First's work on them `worldgen/WaymarkArchWork`, Dec 23; maker: docs/23; config `waymark*`): an arch whose opening faces the nearest First well within `waymarkWellRange`. Purpur collars stand a block proud of the rock at the crown and on both shoulders, so it shows from afar that somebody worked on it; a lamp hangs on a chain in the opening where nothing fills it; a worn strip of End Stone Brick runs `waymarkPaving` blocks out to either side, with a purpur arrow in it that points at the well, and the same arrow lies over the crown for whoever comes by air. In the shelter of one leg stand a bench and an urn (`pots/waymark_arch`). Before, the lamp and the arrow lay on top of the crown and could not be seen from the ground. Each chunk lays only its own columns from the arch's own maths, so chunk order doesn't matter; every End biome runs the feature (biome modifier `add_waymark_arches`), or an arch at the Wastes' edge would be cut off. The bench goes on the first level ground by the leg, laid whole by one chunk, and is left out where there is none. Tall growth of the patch biomes keeps off an arch (`PatchLand.crowded`). Tour `st-arch-`; smoke `-PsmokeOnly=Waymark`.
- First Margin (`worldgen/MarginCairnFeature`): way cairns, thicker on the ground and taller nearer the well; the step under each capstone juts toward it. Some have fallen, some carry an End Rod.
- Obsidian Wastes: shards stand in fans that lean one way over a patch (`BladeFan.row`), and thin cracks (`terrain/Cracks`) of obsidian with crying obsidian in it run over the End Stone.
- Crystal Shelf: clusters (`BladeFan.cluster`), one tall crystal with shorter ones splayed round it, instead of straight columns.
- The Crystal Cathedral (`shelf/CrystalCathedralFeature`, `shelf/CathedralSites`; config `cathedral`; rebuilt Dec 23; maker and story: docs/23): the Crystal Shelf's landmark, at most one per `cell`. A great crystal (`spireMin` to `spireMax`, and six more inside the hall) with a grown Drift Crystal on its tip stands in a round hall of End Stone Brick with purpur ribs and tall crystal lights, seats round its foot facing it. The seats on the inner side have crystal grown over them, and one side of the wall has burst where a crystal came out through it. The door faces the way the ground falls soonest, onto a paved landing with steps down. From there a stair on arches winds up outside to the roof, and treads go on round the crystal to its tip, Suspended End Stone near the top. The urn stands across from the door under a second grown crystal, whose field grows the buds inside (`budChance`). Against a hill, the hill is cut back for the roof and the stair; under more than 14 blocks of rock above the roof, or with a cliff on all four sides, none is built. The Shelf's own crystal clusters keep clear of it (`CathedralSites.near`). Tour `st-cathedral`; game tests `cathedral`; smoke `-PsmokeOnly=Cathedral` walks the twelve nearest from the ground to the urn and the crown.
- The Obsidian Wastes' islets (`terrain/SplitStone`, pure; `openLand.islets.split*`, `trail*`; Dec 22, third round): a third of them (`splitShare`) have burst in two. The halves stand `splitGap` apart, gaping upward and all but closed underneath, one sunk a little; the broken faces are obsidian and mostly crying obsidian, so they glow across the dark, and a few Hoard Crystals (`splitHoard`) sit in the middle of them. Most of the others (`trailShare`) have flung a trail of up to `trailMost` flat-topped glass splinters the way that part of the patch leans (`BladeFan.flow`), each a jump from the last, so one can hop out from an islet. All inside the area a feature may write.
- The Obsidian Wastes' ground, second round (`terrain/MeltedGlass`, pure; `obsidian.glass*`; Dec 22, seventh round): the obsidian patches lay on the pale stone like flat black stickers. Now each sheet looks melted in: Scorched End Stone thins out round it (`glassScorch`), its rim stands a block high in broken arcs (`glassRim`, `glassRimShare`), its heart lies a block lower (`glassHeart`), and crying obsidian runs over it in veins (`glassVein*`) and gathers in the deepest part instead of lying about in specks. More of the veins glow where a dragon gives life. The broken spikes' stumps are whole from the ground up (their tips used to float) and none hangs over an islet's rim.
- Crystal Shelf, second round (Dec 22): Shelf Crystal used to be one stony texture, so a cluster read as grey pillars. Now the block knows its part (`shelf/ShelfCrystalBlock`, read off the blocks over and under it): a rough crust in the ground, and stood on end or hung a dark foot, smooth long faces and a stepped point that glows and gives light 9 (the rest 4). A leaning crystal's shoulder is no tip. It works the same for one a player builds; world gen, which tells no neighbours, fits each feature's crystal once it all stands (`CrystalShelfFeature.fit`). A gust rings the standing crystals it passes, wherever they are: the tip flares and sounds a soft note, taller ones lower (`openLand.gusts.ringTries`, `ringGap`, `ringVolume`; client, looks and sound only).
- The wind itself (`client/OpenAir`, looks and sound only; `openLand.gusts`): gust fronts cross the land downwind (`terrain/Gusts`), streaming pale dust over the ground and off the edges (dark ash over the Obsidian Wastes), and the sound of the wind rises and falls with the gust the player stands in (on the Ribbons their own ambient loop does, so there is one wind, not two; the gusts elsewhere play the same recording, about 8 dB over a bed at the height of a gust in the Wastes). Hardest on the Ribbons, then the Wastes, the Obsidian Wastes and the Margin. Shelf Crystals glint.

Second round (Dec 22, after filming all nine surface biomes; the First Margin and the Ribbons looked weakest):

- **First Margin: great cairns.** Its land is broken into small islands (about a fifteenth of the ground near a well), so shapes in the ground don't read there (rings of ripples round the well were tried and dropped); what stands up does. Cairns are over twice as common (`cairns.chance` 0.7), and `greatShare` 0.3 of the standing ones are great cairns up to `greatHeight` 13: three blocks wide at the foot, an arm two blocks long pointing at the well, an End Rod on the head, to be seen from the next island.
- **The well's pulse** (`first/WellPulse`, `openLand.pulse`): every `period` 400 ticks a standing well beats, and the beat runs out at `speed` 0.7 blocks a tick to `range` 150, a little cyan light lifting off the ground and a flare off each cairn's head as it passes, with a low beat from the well's side as it reaches you. It runs away from the well, so walk against it to find one. Looks and sound only.
- **Ribbons: wind fins** (`terrain/WindFin`, in `RibbonEdgeFeature`): tall blades of rock edge-on to the wind, worn back upwind and swept out downwind like a shark's fin, `ribbons.finMinHeight` 9 to `finMaxHeight` 17 (less on a narrow strip). None by a structure or a well, and never a cut one: every chunk a fin crosses decides it alike. `finChance` 0.17 of chunks try one; it stands only with both ends of its foot on the strip.
- **Wind lift** (`lift/WindLift`, `openLand.lift`): where the wind meets a wall of rock at least 4 blocks high it is turned upward, and an Elytra gliding along the wall is carried (`push` 0.05 a tick, never climbing faster than `climb` 0.35, up to `reach` 28 blocks over the top), harder in a gust. It carries them on the way they look too, up to `carry` 0.7 (`carryPush` 0.03 a tick, none once they climb faster than `climb`): wings make their speed by falling, and a glider only held up would slow to a stop. It comes from the rock, not the biome: a Ribbon's curled edge, an island's windward cliff and a wall a player built all do it, in any biome alike. Dust streaming up the face shows where.
- **Unstable chorus in thickets** (`openLand.unstableThickets`): it was spread evenly round every domain's edge and hid the land there; now `cover` 0.22 of that land has it at twice the density and the rest nearly none, so there is about half as much of it in all.
- Wisps of wind dust fade out close to the eye (one passing it was a beam across the view). Obsidian Wastes: lilac motes in place of the magenta portal specks.
- Tests: `OpenLandTest`, `WindLiftGameTests`.

Pictures: `scripts/tour.sh open` (`client/OpenBiomesTour`); `open-go,open-lift` glides along a Ribbon's windward edge and logs height and lift.

### The growing biomes, alive (2026-12-22)
Rowen: improve every biome, "ALIVE". Filmed first (`scripts/tour.sh grow`, or `grow-grove`, `grow-kelp`, `grow-duskcap`, `grow-fen`: `client/GrowthTour`, which also logs the creatures round the spot after 30 seconds): nothing in them moved, the Fen was flat, the Duskcaps' floor bare.

- **Movement.** Void Tendrils and Driftvine sway (16-frame textures, `scripts/living-textures.py`) and tendril pods glow. Blossom falls from Chorus Fronds in the crown's own colour, thickest off fronds in bloom (`growth.petalBloomChance` 0.8, `petalChance` 0.2, a withered crown `petalWitheredChance` 0.25). Anything moving through a tendril or Driftvine stirs it: a few motes and a rustle (`stirChance`, `stirSpeed`, at most once every `stirCooldown` 30 ticks a creature, `stirMotes`, `stirSoundShare`). Particles `endoverhaul:petal` and `drift_mote` (`registry/ModGrowth`) take a colour.
- **Void Kelp Forest**: cyan motes drift up through the air (`kelpMotes` 2.5, `kelpMoteRange` 24, `client/KelpAmbience`) off the Void Tendrils and Tendril Mats near you in place of the magenta portal specks. From above and from its floor it is a forest (2026-12-23; before, about fifteen Kelp Crowns all of a height stood scattered on a bare table): **tall kelp** stands in groves (`kelpBell.groveShare` 0.55 of the forest, `groveScale` 56), `towersPerChunk` 5 tries a chunk (about two find room), `towerMin` 12 to `towerMax` 26 high with a few far over the rest. Every stalk bends the way the End's wind blows (`openLand.windDegrees`), with blades streaming off it on alternate sides and a ragged crown trailing downwind, and one tendril runs from a frond over the crown through a hole in it to the ground, clear of the blades: by it one climbs onto the crown. The Kelp Crowns stand thick under them and few in the clearings (`clearingCrowns` 0.3), where the ground is plain End Stone. Shape: `terrain/KelpTower` (pure); placing: `worldgen/KelpCrownFeature.tower`, which keeps each inside its own chunk and leaves out one that would run into anything. Smoke check "kelp groves"; pictures: `scripts/tour.sh grow-go,grow-kelp`.
- **Duskcap Forest**: a cap's spots are an overlay in three sizes scattered over the cap, and pulse where it is lit, its gills glowing; a landing throws up spores (`bounceSpores`); lilac spores fall in place of white rod sparks. A giant stands among little Duskcaps (`duskcapForest.giantCluster` 5); a tall one has up to `giantBrackets` 2 bracket caps and often a veil under its cap (`giantVeilChance` 0.6). No mycelium on a top with a lower neighbour in its chunk (its brown side banded the steps).
- **Duskcap Forest from the ground** (Dec 22, later): the small Duskcaps were cubes on posts, the stalks vanilla mushroom stem and the floor bare. Now **Duskcap Sprouts** (`patchbiome/DuskcapSproutBlock`, one to three little mushrooms a block, lit or dim with the caps by life catch-up) stand in clumps (`duskcapForest.sproutPatches` 4 a chunk, `sproutPatchSize` 7) and in a broken ring round each giant's foot (`sproutRing` 0.7). Bone Meal thickens a clump, then grows a full one into a Duskcap (`sproutGrowChance` 0.4, `sproutHeightMin..Max` 5-13, lower or not at all where a wall or roof is in the way; `sproutRingGrown` 0.15 gives a few sprouts back), so bounce caps can be farmed in any dimension; they go into Duskcap Stew. The stalks are the mod's own **Duskcap Stem** (three in a row make paper). Every small Duskcap has a stepped cap; `giantCluster` (now 2) counts the young ones round a giant.
- **Breath Fen**: **willows** (`chorus/FenWillow`), low Pith trunks stooping over the tear pools (`breathFen.willowChance` 0.75: the chance a pool is given room for one, so rather fewer have one; `willowStrayChance` 0.2 a chunk away from one, `willowHeightMin..Max` 5-7) under one broad crown of pale Stabilised fronds, Driftvines trailing nearly to the water (`willowVines` 0.55): a living fen is where stable fruit and sprouts are found. A dead fen's are withered and bare of vines; the live life turns the crown either way, back to pale (its fronds only: plain fronds and chorus a player set down stay). Cyan and lilac motes in place of green spores. The Rookery Stack stays End Stone all the way up (Void Slate banded it).
- **Breath Fen, the pools** (Dec 22, later): they were square holes three blocks wide in bare End Stone. Now `terrain/FenPool` (pure) draws each as a lobed pond (`breathFen.poolRadiusMin..Max` 3.5-6.5, at least `poolMinColumns` 14) that follows its terrace: it laps at the foot of a higher one (digging away at most `poolLevel` 1), stops short of a drop, goes round a willow's foot and may hold an islet (`poolIsletChance` 0.45). One deep along the shore, up to `poolDepth` 3 in the middle, so it dries to a stepped bed. `poolShoreMoss` 0.75 of the shore is moss, with Breathblooms (`poolShoreBloom` 0.1): a fen's blooms and its breath are found by the tears. Each pool keeps inside its chunk, with solid ground all round and under it, so it never spills. No new plant: the shore uses what the fen has. Tests: `FenPoolTest`, `FenReworkGameTests`.
- Tests: `GrowthGameTests`, `LifeCatchupGameTests.aFenWillowsCrownFollowsTheLife`.

Tenth round (Dec 23): the First Margin again. The well, the heart of it, stood on a flat disc 24 blocks across with nothing round it.

- **A well island** (`ClusterIslandsDensity.wellIsland`, `margin.wellIslandRadius` 46): every standing well has an island under it, raised in the island field like the causeways, so the disc islet is only used where the config takes the island away. Nothing tall is raised on it.
- **Ripples** (`terrain/WellRipples`, `worldgen/WellLandFeature`, `margin.ripple*`): the beat has run out through the End Stone for so long that it lies in three low rings round the well, lower outward, worn away in arcs, in End Stone and its slabs. They are open where a causeway comes in. Ripples were tried and dropped in the second round for want of land; now there is some.
- **A ring of wild chorus** on the crest of the second ripple, where the beat lets the spores fall (`ringChorusGap` 7, `ringChorusShare` 0.65), so a well is seen from islands away. Nobody planted it: the First keep no fields.
- **Small life**: Chorus Moths and Scutters live in the Margin too, at `margin.preyShare` 0.6 of their rate at home.
- Checks: `WellRipplesTest`, smoke "land round the wells", tour `village-wide`, `-over`, `-far`, `-ring`.

Eleventh round (Dec 23, after filming all nine again; the Ribbons were the plainest). They stay sparse; what stands on them now shows the wind:

- **Eyes in the fins** (`terrain/WindFin`): `ribbons.finEyes` 0.65 of the fins 10 blocks tall and over have been bored through, the rim worn smooth (Worn End Stone).
- **Drifts** (`WindFin.drift`, `ribbons.finDrifts`): in the lee of every fin a tail of End Stone and its slabs, up to 2.5 blocks deep at the blade and running out downwind, with Chorus Litter blown onto its open ground (`driftLitter` 0.3).
- **Combed chorus** (`terrain/CombedChorus`, `worldgen/CombedChorusFeature`, in place of vanilla's straight plants): a short stem, then a crown that climbs away downwind, now and then forked, dead flowers at the tips like vanilla's. It stands in loose groups (`chorusCover` 0.45 of the strips, `chorusStand` 3 tries a chunk) with open strip between (`chorusLone` 0.25). Every joint is one vanilla chorus holds, so nothing drops when a neighbour changes.
- **Scutters** live there at `ribbons.scutterShare` 0.5 of the Wastes' rate; the worn track was already their best digging ground, but none came.
- Checks: smoke "wind fins" (eyes open, drifts there) and "Ribbon chorus" (every plant holds, and leans); `-PsmokeOnly=lifewatch` also stands on two Ribbons. Tour: `open-ribbons` (`-fin -fin-near -lee -fin-far`).

Twelfth round (Dec 23): the Duskcap Forest, whose giants were all one shape on straight square stems over a flat, even floor.

- **Stems** of tall wild giants bow on the way up and stand on ribs that run up their sides to uneven heights. Every giant's stem (the Elder's too) now runs up into its cap; before, the cap hung up to three blocks clear of it.
- **Caps**: besides the broad dome, `duskcapForest.bellShare` 0.25 of the wild giants hang down as a bell and `cupShare` 0.2 have turned up into a shallow cup. They bounce like any cap. Giants grown with Bone Meal keep the dome, whose room is checked.
- **Fallen giants** (`patchbiome/DuskcapFloor`, `fallenChance` 0.14 of the grove chunks, where the ground is level enough): a torn stump, a hollow stem two blocks wide and high inside to walk into, its roof fallen in here and there, the cap on its edge at the end, and sprouts all over it.
- **Fairy rings** (`fairyRingChance` 0.14): sprouts in a circle on mycelium, Spore Puffs in the middle.
- Both take the place of their chunk's giants, so light falls between the caps there, and lie whole in their own chunk. Checks: game tests `everyShapeOfGiantHoldsTogether` and `aFallenDuskcapIsHollow`, smoke "Duskcap Forest floor" (`gametest/DuskcapFloorSmoke`). Tour: `grow-duskcap` (`-fallen-N`, `-ring-N`).

Thirteenth round (Dec 23): the Breath Fen, whose moss lay in single blocks like a chequerboard on a flat floor with few pools.

- **Moss** lies in whole patches with a slightly worn edge (`GroundMath.patchRank`), about as much of it as before.
- **Hummocks** (`fen/FenGrowth`, up to `breathFen.hummocks` 4 tried a chunk): mounds a block or two high with moss on top, carpet on the moss round them, grey where the fen is dead. They keep to one terrace.
- **Pools** come more often (`poolChance` 0.7, was 0.5), and an old willow trunk lies across some (`trunkChance` 0.35), from bank to bank, a dry way over.
- All lie whole in their own chunk. Checks: game test `anOldTrunkBridgesAPool`, smoke "Breath Fen". Tour: `fen`, `grow-fen` (`-trunk-N`).

Fourteenth round (Dec 23): the Chorus Grove, whose trees were all of one age over a floor of scattered single tiles.

- **Moss beds**: each patch of Breath Moss, each group of Grove Sprouts (two to four together) and each patch of Breathblooms has one joined bed of moss (`GroveCoverFeature.bed`), not a block of moss under each plant.
- **Young Parasols** (`chorus/GroveUndergrowth`, `chorusGrove.youngPerChunk` 1.6): three to six blocks to one small crown on a thin, bent stem.
- **Fallen Parasols** (`fallenChance` 0.35 of the chunks deep in a grove, where the ground is level and clear): the torn stump with the geode open in it, the trunk with the geode's other half in its broken end, the crown stove in, and more young trees in the light it left.
- All lie in their own chunk, but for a little litter round a fallen one. Checks: game tests `aYoungParasolHoldsTogether` and `aFallenParasolShowsItsGeode`, smoke "Chorus Grove floor" (`gametest/GroveFloorSmoke`). Tour: `grow-grove` (`-fallen-N`, `-young-N`).

Fifteenth round (Dec 23): the floor of the Void Kelp Forest, bare End Stone between the stalks.

- **Runners** (`worldgen/KelpFloor`, `kelpBell.runnersPerChunk` 0.6 tried): the stems the kelp spreads by, each one wide arch of Tendril Mat four or five high going downwind, in the ground at both ends, with a curtain of tendrils to walk through.
- **Young kelp** (`youngPerChunk` 0.6 clumps, more in the clearings): stalks three or four blocks high in twos and threes, hung round with tendrils.
- All lie whole in their own chunk. Checks: game test `kelpOnTheFloorHoldsTogether`, smoke "kelp groves". Tour: `grow-kelp` (`-runner-N`).

Sixteenth round (Dec 23): the Obsidian Wastes, where every formation was one dark lump against a dark sky.

- **Frozen waves** (`terrain/GlassWave`, pure; `obsidian.waveChance` 0.12 a chunk, `waveMinHeight`..`waveMaxHeight` 5.5..8): the ground melted, broke like a wave and froze. The back is still End Stone, burnt at the crest, so it has an outline; the inside is obsidian, and the lip and the foot of the hollow are crying obsidian. One end rises out of the ground, the other is broken off and shows the curl. It breaks the way the shards near it lean, needs level ground, has its chunk to itself and keeps inside it.
- **The glow is gathered**: shards, spikes, ridges, outcrops and Shard Crowns weep at the foot and are dark above (`cooled`), instead of crying obsidian scattered all through them.
- Checks: JUnit `GlassWaveTest` (every block joined, room to walk under), smoke "frozen glass". Tour: `open-obsidian-wastes-1-wave`; a longer prefix now films only the stops that start with it.

### The air comes from blocks (2026-12-23, Rowen: "making the effects less based on the biome and more based on the things in the biome")
- `air/BlockSpots` looks through the 125 chunk sections round the camera, `blockAir.sectionsPerTick` 4 a tick, passing over those whose palette holds nothing of interest; `client/BlockAir` names the kinds (kelp, Duskcaps, Upfall Crystals, fen pools, fen ash, moth roosts, amethyst, Breathing Slate, Shelf Crystals). An effect asks how much of its kind is near (`blockAir.*`: the number for the whole effect, a block counting less with distance) and which block to come from.
- Dust over the ground comes off loose ground only (tag `sheds_dust`; the dust up a wall shows where a glider is lifted, whatever the wall is made of), as dark ash where obsidian or scorched stone (tag `sheds_ash`) lies upwind (`gustAshReach` 24). Natural Drift Crystals show their field wherever they stand.
- Left to the biome: fog and sky colour, music, background sound, the faint flecks in a biome's file, which creatures spawn, and how open to the wind a place is. The Grove's haze and falling blossom follow the dragon's life and the fronds.

## Ecology

The End has three biospheres, oldest to newest, that push against each other, and the boundaries are readable. Sphere 1, the Origin: the First, who predate everything, whose biology is dimensional and whose residue is sculk. Sphere 2, the Corruption: things that arrived and were warped, or grew from the void directly; Endermen are corrupted First, Endermites are scavengers, shulkers came down small and soft, and grew a shell once there were rooms to live in. Sphere 3, the Dragon Domain: dragons stabilised reality in their territories and the life that came down with them settled in that stability, and degrades without it. How it got here, the dragons' whole dimension merging into the End from above, is in [13-lore](#lore). Sphere 1 retreats from Sphere 3, Sphere 2 lives in both, and when a domain clears Sphere 3 collapses, Sphere 2 fills in, and over days Sphere 1 approaches the former boundary.

The ethereal rule: no ambient End creature persists. Density is computed from the registry at spawn time (domain age, active state, distance to the dragon's routes), creatures fade in when observed and out when not, and nothing is saved. This sidesteps the loaded-chunk problem that would otherwise make density-as-age meaningless, and it suits the tone. The exceptions are what players deliberately keep: leashed Grazers, tamed Drifters, tamed Vaulters, leashed or fed Puffwisps, Brewers, the First, and Chorus Crawlers living in a crafted hive.

Creatures are aware of each other (2026-12-22, `alive/`, config `mobLife`). Which kind does what is one table, `alive/Nature`:

- **Hearing.** A block broken, a door, a landing or a blast (game event tag `startling`) turns the heads of every creature in range, the near ones first. Sneaking is silent.
- **Alarm.** Hurt one of a herd, or let a hunter turn on it, and the rest bolt in a wave outward from it.
- **Dread.** A dragon passing over (entity tag `overhead_terror`) stills small life: it watches, a Scutter curls up, a Shardmole digs in, a Void Drifter lies still and folds itself up. A few minutes must pass before the next one does, so a herd under a nest still lives.
- **Sleep.** Left in peace they lie down near each other and sleep; in a herd of three or more one stays awake. Noise, or a player who is not sneaking, wakes them.
- **Company.** Herds follow the one that leads, call and answer, and greet face to face; wild groups now have young, which chase each other. Shellless Shulkers greet and sleep too. Vaulters, Brewers, Puffwisps and Chorus Crawlers come to look at a player who stands still, and shy from a sudden move.
- **Stared down** (2026-12-22, as its video shows). A Seam Crawler holds dead still while the player it stalks looks its way. After about three seconds its nerve
  breaks and it comes on for a while, watched or not; within three blocks a look never holds it (`crawlerCombat.seam.gaze*`). Chime and Chainbound Crawlers don't mind being watched.
- **Crawlers.** Seam Crawlers with nobody near greet and chase each other, grown ones too. They sleep only while one of them keeps watch, and Chime Crawlers only at a Chime Nest. A sleeper sees nobody, so a sneaking player can pass it; a noise, a blow or the watch wakes it. Chorus Crawler nymphs play.
- **Hunting.** A Seam Crawler with no player about stalks Scutters and Shardmoles (entity tag `crawler_prey`), then is fed for five minutes.
- **Light.** Chorus Moths come to a light held in the hand and circle it. A moth that settles on a flower or an End Rod with nobody about may sleep there (`mothDozeChance` 0.35, likelier beside one that sleeps), one to a perch; a noise or somebody coming sends it up.
- **Brewers.** As one swells the others look on; when it bursts out as an Ingestor those within `duckRange` 10 duck for `duckTicks` 32, then look up at it. When it has shrunk again the nearest comes to greet it. Hurt one and the rest look round, as any creature does that keeps no herd.

- **Those the dragons keep.** The Yoked, the Wick and the Stilled start at a stranger who walks up, not sneaking (`folkNoticeRange` 8). A dragon goes over: in irons they duck, free they look up at it. Two that stand near each other greet, of whatever kind; in irons, so that nobody else would see. A freed Yoked or Wick whose friend has been gone for `folkMissTicks` 2400 is glad when they come home, on its feet or where it was told to wait. Code `alive/FolkCompany`, tests `FolkCompanyGameTests`.
- **Those that keep no herd.** The First, the Hollow, the Peeled, the Custodian, the Threshold Keeper and its Shellwards, and the Onlookers start at a noise, or (not the First, who have their own greeting) at a stranger who walks up without sneaking (`mannersNoticeRange` 12). They look up at a dragon that goes over. Two of a kind greet (not the Peeled), a Shellward its Keeper, and a Hollow and a First still know each other. The Custodian gives the Peeled its old salute. A Shellward asleep at its post knocks, peeks and turns over inside, and at a noise its lid starts up on the Eye. Code `alive/Manners`, tests `MannersGameTests`.
- **On the tears.** Void Drifters swim as a pod the way the one they go by is going, a ridden one before all. When one leaps clear of the tears the rest follow it up, and under a passing Lith they do it often. Hurt one and the pod makes off. Two draw up head to head and greet; two small ones play, by turns, then swing round and leap one after the other. Tear Frogs answer each other's croaks; they hush, and the wild ones dive in, when somebody walks up without sneaking.
- **Tear Cubes** (2026-12-22, `alive/CubeCompany`). One that hunts nobody turns to a noise and hops over to see. Left in peace it runs out into a puddle and sleeps; then it sees nobody, so a sneaking player can pass it, until a noise or somebody walking up wakes it. Cubes that can join still do; two that can't keep company: they lean on each other, small ones leap by turns, and one half the size of another or less climbs on its back and rides about (`cubeRideTicks` 700). Under a dragon a cube looks up, then lies flat. Dungeon cubes do none of it.
- **Wyrms** (2026-12-22, `alive/WyrmRounds`). Curled in its nook a Wyrm sleeps. A far noise, or somebody sneaking close, makes it lift its head and look; somebody walking up, or a second noise, sends it up and away. It likes the hollow nearest to one that already sleeps, never the same one. Two that meet in the air sometimes spiral up round each other, breath trailing off them, and part (`wyrmDanceTicks` 320). A tended Wyrm that has seen nobody for a while (`wyrmWelcomeAfter` 2400) comes down to whoever comes home and circles them.
- **Liths** (2026-12-22, `lith/LithManners`). About to leave a shore, a Lith waits for a player on the way to it, up to `lithWaitTicks` 160, seen from `lithWaitRange` 14; one who stops coming is not waited for. It gives under whoever steps up. Two that pass bow to each other, their loose stones lifting off them. With nobody aboard it plays dead under a dragon: seams shut, stones drawn in, a rock like any other. Waiting only holds its lane's clock. Under way with nobody aboard it swims: its loose corner rocks paddle in turn, and now and then it peers about, shakes itself or banks. With anyone on its back it keeps level (`Lith.laden`).
- **In the air.** Every Onlooker in range turns to a noise, and looks a long while at the place where a great creature died (entity tag `watched_over`). Void Motes are flung about by a runner, and hang over sleepers.

Different kinds that meet do something together (Rowen 2026-12-22; `alive/Encounters`, one row a pair). **The rarer the meeting, the more unusual what comes of it, and the likelier it is to happen**, so whoever comes on such a pair sees it. Nobody is hurt and nothing is gained.

| Meeting | What happens | How rare |
|---|---|---|
| Scutter, Breath Grazer (`wake`) | the Scutter keeps under it, picking over what it shakes off; the Grazer greets it at the end | neighbours |
| Chorus Moth, Breath Grazer (`orbs`) | the moth circles it, and the Grazer looks up | neighbours |
| Chorus Moth, brewing End Brewer (`brew`) | it circles, breathes too much of the brew and flies off anything but straight, in the potion's colour | neighbours |
| Chorus Crawler, resting Chorus Moth (`creep`) | it steals up a step at a time; the moth is always gone in time, and it stares after it | neighbours |
| Vaulter, Breath Grazer (`vault`) | it squares up and leaps clean over; the Grazer perks up, and greets it once it is down | seldom |
| young Vaulter, small Tear Cube (`pounce`) | it pounces, the cube hops out from under it; the last time the cube springs and the Vaulter hops back | seldom |
| Chorus Moth, Tear Frog (`snap`) | two snaps of the tongue, both a miss; then the moth sits down on the frog's own head, where no tongue reaches | where Grove and pools meet |
| Scutter, Puffwisp (`bob`) | the Scutter hops under it, the Puffwisp puffs, and up it floats and comes down slowly | where Wastes and Shelf meet |
| young Vaulter, Shardmole (`whack`) | it springs, the mole is in the ground and comes up somewhere else, three times over | seldom |
| Seam Crawler, Knucklebone (`prod`) | it prods the bone; once it has gone the crab clacks after it | led somewhere |
| Shellless Shulker, Shulker (`shell`) | it presses up against the shell; the lid lifts a crack | hardly ever |
| Shellless Shulker, Knucklebone (`house`) | the same with a bone, but there is somebody in it already: the crab drums on its house | hardly ever |
| Peeled, Enderman (`regard`) | face to face; the Enderman stops, looks back, and two times in three sets down what it carried and is gone, as the other can't be any more | hardly ever |
| Custodian, Peeled (`remember`) | what it was and what it became, face to face, and the old salute | hardly ever |
| Chorus Moth, the Wick (`lamp`) | round and round the lamp | once one was led there |
| Chorus Moth, a freed Stilled (`settle`) | it settles on its bowed head, and the one that was kept still for so long keeps still for it | once one was led there |
| Scutter, a kneeling Yoked (`lean`) | it lies down to sleep in the lee of it | once one was led there |
| The First, a freed Stilled or an open Wick (`kin`, `kin_lamp`) | the First bows to what the dragons made of its own, and is answered | once one was led there |
| Fox, Scutter (`nose`) | the fox steals up, the Scutter rolls up; the fox noses the ball, may bat it once, and trots off | Overworld |
| Cat, Chorus Moth (`stalk`) | the cat stalks a moth at rest, always in vain, and chatters after it | Overworld |
| Cat, an open Wick (`hearth`) | the cat lies down by the lamp and purrs | Overworld |
| Wolf, Knucklebone (`fetch`) | a bone! It tilts its head, tugs three times, and the bone gets up and clacks; a yelp, and a lap round it | Overworld |
| Chicken, Scutter (`brood`) | she sits on the ball until it unrolls | Overworld |
| Armadillo, Scutter (`mirror`) | both roll up, both peep out, both roll up again | Overworld |
| Bee, Chorus Moth (`waltz`) | the one of the day and the one of the night go up round each other | Overworld |
| Iron Golem, a freed Stilled (`flower`) | one made to stand guard holds out a flower to one that was | Overworld |
| Frog, Tear Frog (`duet`) | they croak turn and turn about | Overworld |
| young Vaulter, small Slime (`slime`) | as with a Tear Cube | Overworld |
| Dolphin, Tideray (`race`) | they race | Overworld |

The other of the two stops for it as long as it has nothing better to do (`Meet.hold`), and answers with whatever moods it has (`Encounters.answer`). Vanilla's
creatures look for nobody while none of the End's that they could meet are loaded in their level. A tame one told to sit, or whose owner has gone ten blocks off, does none
of it. The acts of the rare pairs are in `alive/FarMeetings`, tests `FarMeetingGameTests`, films `scripts/film.sh meet-<name>`.

**Weather and hours** (2026-12-23, `alive/Moods`). Taken where it rains, those that doze (but the Crawlers that keep watch) look up at the first drops (`rainLookTicks` 60), then go and stand under the nearest roof.
At sunrise they stop and look at it for a while (`sunriseTicks` 160): where they come from there is none. One that wants to sleep lies down by a lit campfire within `campfireRange` 8.

A creature's mood reaches clients as its pose (sitting: asleep, sniffing: alert), and the life layer shows it: eyes shut and slow breath, or head up and quick. The models' own mood clips (`doze`, `wake`, `perk`, `look_up`, `cower`, `greet`, `play`; `Anims.moods`) do the rest.

While no Scutter, Chorus Moth or Shardmole is near a player, a group is four times likelier to turn up (`mobLife.firstComerBoost`), so new ground is not left to the Endermen for long.

Full entries with plates, behaviours, interaction tables and drops are in the [Bestiary of the End](../bestiary/README.md). The roster and its build status:

| Entity | Sphere | Role in one line | Status |
| --- | --- | --- | --- |
| The First | 1 | Source of First Liquid; the only sculk growers; the well is the exchange | Core |
| Void Mote | 1 | Drifting lights that mark First territory; bottleable | Core |
| The Hollow | 1 | A fading First; save it with Motes and a well, or witness it for an Echo Shard | Core |
| End Brewer | 2 (city-grown) | A living brewing stand grown in the End Cities' brewing rooms (moved from Sphere 1 on 2026-12-15); leashable | Built |
| Chorus Crawler | 2 | Reinstated 2026-12-15: hive colonies that grow chorus, seed it stable or unstable and charge its fruit (no taming; trees stay worldgen-only) | Built |
| Void Drifter | 2 | The End's fish; the large one is the grounded player's boat; drops Drifter Fillets | Core |
| The Peeled | 2 | An Enderman unwinding toward First; brought to a well it supercharges it, and a full First steps out and joins that village (up to `peeled.villageCap`, 8; never as Elder; built 2026-12-18) | Core |
| Vaulter | 2 | Leaping mount for island tops, gaps and cliffs: a chorus inchworm that arches and snaps straight; tamed with Driftberries while you are not staring at its face | Built (T12) |
| Puffwisp | 2 | A drifting gas sac over the Wastes and Shelf: lowers gravity round it, and its lead holder falls slowly; pops into Breath Gel | Built (T20) |
| The Custodian | 2 (in Sphere 3 cities) | A First the city finished corrupting; guards the top vault; slow while watched, blinks when not | Built (2026-12-19) |
| The Stilled | 2 (in Sphere 3 cities) | An Enderman held so long it came to rest; chained in the cities to keep their walls; leaves you alone unless struck; free when its dragon dies, and can be led | Built (2026-12-22) |
| The Wick | 2 (in Sphere 3 cities) | A small Enderman-kin hollowed out to hold a light, caged in the cities as a lamp; open it and it walks ahead of you, lights your way and stops you at drops; never fights | Built (2026-12-22) |
| The Knucklebone | Deep layer (Bone Shoals), sky biomes | A crab that wears a loose bone of a dead dragon. Hides when you walk up; give it a better house and it leaves its hoard; hurt one and the others get up. See docs/21 | Built (2026-12-22) |
| Gale Scutter, Storm Shardmole, Eggshell Knucklebone | Sky biomes | Variants: a Scutter the wind carries to the next island, a Shardmole whose glass draws lightning, a Knucklebone in half a Wyrm Egg that Wyrms guard. See "Variants" | Built (2026-12-23) |
| Hushed Scutter, Hushed Peeled | Deep layer (Hushed Shoals) | Variants, blind under sculk: a Scutter that is a living alarm, a Peeled that hunts by sound. See "Variants" | Built (2026-12-23) |
| The Yoked | 2 (at Sphere 3 cities) | Huge Enderman-kin on all fours that hauls purpur, chained at a city's foot; break its irons with a pickaxe and it follows you, carries 27 stacks and unloads into chests; never fights | Built (2026-12-22) |
| The Onlooker | 1 | Drifting eye, common in the Wastes; draws XP out of sculk (never a block of it) and makes Hoard Crystals by the First's wells, guards them with a beam that pulls levels, sets a death in its sight into a stone, warns of threats | Built (2026-12-19), rebuilt (2026-12-23) |
| The Rasp | Sky (the Moult) | A flat gliding lizard that clings to the needles and scrapes the loose skin off resting Veilwings, so that a scale is sure to come with it; fed Dragon Slough it rides on your back and mends your Elytra | Built (2026-12-22) |
| Aberrant Enderman | 2 | A converted First; hunts on sight with a telegraphed blink-strike and a Darkness shriek; hunted by its kin | Core |
| Endermite | 2 | Drawn to portal use; 2–5% Eye of Ender drop closes the pearl loop; a player kill gives an Ender Pearl 20% of the time | Core |
| Breath Grazer | 3 | Filter feeder; Domain Coral and Chorus Hives near it grow and work faster; needs an active domain or a Heart | Core |
| Wyrm | 3 | Wingless lesser draconic; sheds Wyrm Scales (a scale crafts into Phantom Membrane); curls up in ground hollows; warns for a second before it fights back | Core |
| Elder Wyrm | 3 | A rare, long, pale Wyrm of old living domains, one to each, its Brood Heart in the crown of a large chorus tree there, and the only ridable one: slow vertical flight in breath, lands and slithers outside it; tamed with Coral Dust fed from its back in breath, steered bare-handed, spurred with a Breathbloom on a Stick | Built (2026-12-18) |
| Wyrm-shadow Phantom | 3 | Weaker End phantom; spawns near Wyrms, never from insomnia; cats suppress | Committed |
| Shellless Shulker | 3 | What Destabilised shulkers become; seldom leaves a whole shell | Core |
| Ender Dragon (per cluster) | 3 | Patrols, perches, trails XP, sheds scales, replants posts; see The dragon | Core |
| Threshold Keeper | Overworld | Satellite miniboss construct; drops the Threshold Key | Core |
| Chain Post | Feature | The grounding object; breakable; replanted by the dragon | Core |
| Dimensional Tear | Feature | Vertical slash; a First well within \~2,000 blocks; framing it does nothing (tear pockets cut 2026-12-19) | Core |
| Well Heart | Feature | Refills the well over a day; drops nothing if mined; retaliates | Committed |
| Domain Coral | Flora | Bioluminescent domain health indicator; bleaches on clearance | Committed |
| Stabilised Chorus | Flora | Directed teleport fruit; Anchoring ingredient; not heritable | Committed |
| Pinstone | Block | Veins of 3-9 in the End caves, thickest under domain islands; iron pickaxe, drops itself; nothing teleports within 6 blocks of it (`pinstone.radius`), in or out; redstone turns it off; no ore, no ingot | Built (2026-12-18) |
| Hoard Crystal | Block | Small veins in island cores (Void Slate); mined it drops only XP (20-40, +8 per Fortune level, never more than steeping one costs), Silk Touch keeps it; made by pouring about ten levels into End Stone (crouch-use, empty hand). Its shards are drawn at full light (an emissive overlay in the block model; the block itself gives light 3, `hoardCrystalLight`) so they read as XP, not moss, in the End's dim light; Steeped End Stone's glints are drawn brighter at each of its three stages. A slow XP battery (gameplay audit C, 2026-12-19, `shelfHome`): set touching a placed Drift Crystal or a Lift Pad, it feeds the store `batteryXp` (30) whenever the store is under `batteryLowXp` (10), checked every `batteryTicks` (200), `batteryCharges` (4) times, then turns back to End Stone (block state `drawn`; Silk Touch keeps it via `copy_state`; mined part spent it gives its share of the XP). Hoard-fed XP is used first and never spills when the pad or crystal is broken, so a natural vein can't be turned into orbs; Jade shows the charges left. Game tests `aHoardCrystalFeedsAPlacedDriftCrystalWhenItRunsLowAndItsXpNeverSpills`, `aHoardCrystalUnderALiftPadFeedsItAndThePadSpillsOnlyPlayerXp`, `aPartSpentHoardCrystalKeepsItsChargeUnderSilkTouchAndMinesForItsShare` | Built (2026-12-18; glow from the client pass the same day; battery 2026-12-19) |

Rowen's reworked maybes of 2026-12-15 are all built now: the Vaulter on 2026-12-16; Pinstone, the Peeled's First and the Elder Wyrm on 2026-12-18; the Custodian and the Onlooker on 2026-12-19. Their full designs are in [The maybes, reworked](#the-maybes-reworked).

Vanilla synergies worth keeping: frogs eat small Void Drifters for a Void Froglight (built 2026-12-19, see Small life below); a large Drifter is ridden like a horse and seats two (two players, or a player and a creature); it sprints, its charged breach rises about 125 blocks, from the low sea up over the islands, tearing the hanging vines in its way, every fall is a small elytra-like glide steered by the rider's look, and on blocks it creeps very slowly, like a boat on land (Rowen, 2026-12-22; its dives, swimming and looks are under "Riding the Void Drifter" below), and Chorus Fruit on a Stick urges it on like a strider; Brewers lead-link like llamas; tamed cats suppress Wyrm-shadows. (An Echo Shard making a Warden hesitate was cut on 2026-12-19: never built.) The Void Shard is cut along with its prismarine conversion: Drifters drop only fillets and now and then Bone Meal, and nothing in the End needs another loose material. Large amethyst-cored chorus trees are seeded by worldgen in Chorus Groves and harvest like a geode.

### Built (2026-12-17, feature audit B: drops and the End Furnace)

- Void Drifter: drops a Drifter Fillet (raw cod's food), one from a small Drifter and one or two from a large one, plus Looting, cooked if it died burning. Fillets cook in a furnace, smoker or campfire into a Cooked Drifter Fillet (cooked salmon's food); both are `c:foods` (raw and cooked fish). Raw ones are in vanilla's cat and ocelot food tags since 2026-12-23.
- **The creatures' own meats** (Rowen 2026-12-23: a creature with flesh, "some sort of fish or, you know, something that's less hollow", drops a meat of its own instead of vanilla's; many fish and flying creatures drop Bone Meal). Four meats, shared by kin, not one each (split by family the same day, see Common goods below):
  - **Voidfish** (cod's food raw and cooked; `#minecraft:fishes`, cat, ocelot and Eyas food): Gloamfish, Tideray, Bellfish 1, Reedlance 1-2 (it was Raw Cod, and the Bellfish's Pufferfish is gone).
  - **Skyfin** (the same food and tags): Skyray, Skylance 1.
  - **Shellmeat** (rabbit's food, eaten in half the time; `#minecraft:meat`): every Scutter (it was Chorus Fruit).
  - **Knucklebone Claw** (`#minecraft:meat`; 2 hunger raw, 6 cooked): both Knucklebones, beside their Bones.
  - All plus Looting, cooked if it died burning; furnace, smoker, campfire, and twice as fast in an End Furnace. The First take them raw as small gifts and wells ask for them cooked. Textures `scripts/creature-meat-textures.py`.
  - **Bone Meal** at 25% (+10% a level of Looting): all of the fish above, the Moonfish, the Void Drifter, the Breath Grazer and the Rasp. **Bones** from the big fliers: Veilwing 2-4, Eyas 0-2 (Wyrms had them already).
  - None from what is hollow or no flesh: Moonfish (all air, so no meat), Puffwisp, Deepwisp, Onlooker, Lith, Tear Cube, Vaulter (a husk), Chorus Moth, the shadows, the constructs and everything that was once a First. The Shardmole keeps its crystals, the Tear Frog, like vanilla's frog, leaves nothing. Game tests `CreatureDropGameTests`.
- Moths in a Lantern Hollow (2026-12-22, `under/RoostLife`, config `under.lanternHollow`): while a player is within `mothCompanyRange` 64 the roosts keep `mothsOutAlive` 18 moths fluttering in the dome day and night (`mothsOutQuiet` 5 in a quiet one), each out for `mothStayTicks` 2400 to twice that. By day a roost makes up for a moth that strayed about every `roostRestockTicks` 600 (one killed or taken: a day, below): up to 3 where `Domains.life` is at least `alivePotential` or a chorus flower stands below it, one moth in `quietRoostShare` of the roosts elsewhere. Under a roof a moth flutters up to `mothCaveHeight` 12 over the floor. Crawler Sacs sit in the walls: `quietSacs` 5, `aliveSacs` 2.
- Moth Roosts and Crawler Sacs work like beehives (Rowen 2026-12-22, `nest/Nests`). What is inside shows on the block: a shadow on the
  roost's paper for each moth, Moth Dust caking it up to 5; an egg or a torn husk on the sac (3 eggs, ripe ones with a lit slit). Their items
  and Jade say the counts, a comparator reads them.
  - Shears (a dispenser's too) on a full one: 3 Moth Dust, or `seamCrawler.sacShearMin`-`sacShearMax` 2-4 String. Not calmed, the roost's dust
    is lost and its moths scatter for `roostScatterTicks`; the sac's eggs hatch at whoever cut it.
- **Nests come back slowly, and only wild ones** (Rowen 2026-12-23: creatures keep coming back to their nest, "but give players the ability to
  destroy that"; config `homes`). A wild nest makes up for about one creature an in-game day while it stands: a Chorus Nest
  (`crawler.nestRegrowTicks`), a Crawler Sac's egg (`sacEggTicks`), a roost's killed or taken moth (`mothReturnTicks`, counted in
  `under/RoostLosses`), a Chime Nest every three days or so. Break it and nothing more comes from it. A nest a player set down has the block state `kept`
  (`nest/Nests.KEPT`): it holds who lives there like a beehive, saves them while they are out, and never gets new ones for free. They are
  bred: Chorus Flowers for Crawlers, a chorus flower near for moths (`mothHatchTicks`), raw meat for a sac's egg, Amethyst Shards for a Chime Nest.
- **What a player named or fed stays** (2026-12-23): a fed Chorus Crawler or Tear Frog is kept like its young, a named moth never goes into a
  roost (which only counts moths), and a Lith's lane keeps its name.
  - Smoke of a campfire within 5 blocks below calms both (a bright light does too): no hatching, and a roost keeps its moths in at night.
  - Fire beside one drives the moths out, or burning hatchlings (`sacBurnTicks`), and it burns away. A burning arrow lights it.
- Amethyst in the End (vanilla's block, buds and cluster) has a slow full-bright lilac glow on its facets (`client/AmethystGlow`): looks only, no light.
- Chorus Moth: drops Moth Dust now and then (0-1, plus Looting). Moth Dust works on all that Bone Meal does (Rowen 2026-12-23), by hand, from a Dispenser and out of a slingshot, and alone on chorus flowers: one of any type grows one step (vanilla and Unstable flowers as a random tick grows them, the moth's own step; a Stabilised flower one step of its shape, or a picked bud ripens). Where it would do nothing it is kept.
- Moth Cocoon (2026-12-22, `moth/MothCocoonBlock`, config `cocoon`): the Elytra's second source, with no End City in it. A Chorus Moth eats Stabilised Chorus Fruit from the hand (`#endoverhaul:moth_food`), one every `mealRest` 60 ticks, and swells with each. It comes to the fruit in a hand as it does to a light (`alive/MothLight`), and so does a full one until it sees a wall, so it can be led to one. Its `meals` 8th sends it to a wall within `wallSearch` 10, where it spins for `spinTicks` 80 and becomes the block. The cocoon grows through three stages by random ticks, about `growthTicks` 36000 (30 minutes with a player within about 128 blocks) where `Domains.life` is at least `lifeNeeded` 0.3, and there it glows; in dead ground it is dim and `quietSlow` 3 times slower. Then it opens on the wings: use it or break it for an Elytra. Broken early, the moth flies off still full and will spin again; Silk Touch moves the cocoon. A fed moth is never hunted, never despawns and doesn't go home to a roost. A side of a Lantern Hollow has one of its own at `hollowChance` 0.05 (about one hollow in five has any), lately spun. One moth makes one Elytra, so a server's players never compete for ships. Game tests `MothCocoonGameTests`, tour prefix `cocoon`, textures and models `scripts/moth-cocoon.py` (the open wings use the game's own Elytra texture, so a resource pack changes them too).
- Endermite: a player kill drops an Ender Pearl at `endermites.pearlChance` (0.2; global loot modifier `endoverhaul:endermite_pearl`), on top of the rare Eye of Ender.
- End Furnace: no longer only a furnace in an End Stone look. Chorus fuels (item tag `endoverhaul:chorus_fuel`: the litters, Chorus Bales, chorus wood, planks and their family, Popped Chorus Fruit) burn `materials.endFurnaceChorusBurn` (2.0) times as long, and End foods and End stone (tag `endoverhaul:end_furnace_fast`: Grazer Flank, Drifter Fillet, Raw Voidfish, Raw Skyfin, Raw Shellmeat, Raw Knucklebone Claw, chorus fruit, End Cobblestone, Cobbled Void Slate, End Stone Bricks) cook in `materials.endFurnaceFastCook` (0.5) of the time.

### Common goods (Rowen 2026-12-23, "Send the weak end items changes. Make sure these creatures can actually briefly interact")

The drops that pile up get a use, config `commonGoods` (`config/CommonGoodsConfig`), game tests `CommonGoodsGameTests`.

- **Vaulter Husk** (was Husk Segment: too close to vanilla's Husk). Used on a crafted Chorus Hive with chorus in reach, one of its Crawlers comes out (or comes back), takes the husk in its jaws, chews it by the hive for `huskCrawlerChewTicks` 40 and goes to weave: the next weave is due at once and goes `huskWeaveSpeed` 10 times as fast. One husk at a time; refused (and kept) with nothing to weave or nobody home. A Scutter eats one from the hand: fed `huskScutterFedTicks` 2400 with `huskScutterDigs` 1 find, no breeding. Burns `huskBurnTicks` 100 (chorus fuel in an End Furnace), composts at 0.5. With Farmer's Delight it stands in for Tree Bark in Organic Compost.
- **Void Tendril**: `block/TendrilLift`. A strand hanging from anything with an item handler on its underside passes items up at `tendrilLiftSpeed` 3 blocks a second, curl to curl, and into it; full, they wait under it. A tendril with a redstone signal is limp and lets nothing by. A tendril used on a hanging one lets it down a block (as Slough Tatters). Two make Farmer's Delight's Rope. A snare for monsters was left for later.
- **Dust Cake** (`prey/DustCakeBlock`): nine Moth Dust. Every `dustCakeLayerTicks` 600 a layer (of 8) sifts off its underside and grows up to `dustCakePlants` 3 plants a step, within `dustCakeRange` 4 to each side and `dustCakeDrop` 8 down, the first thing met in each column. No grass, no tall flowers. Nothing to grow, or a redstone signal: it keeps its dust. Hands-free farming that runs out.
- **A dish for each family**: plain meat only feeds, a dish does something. At any crafting table, and with Farmer's Delight from raw meat in the Cooking Pot too: Shellmeat Skewer (fast, Haste 30 s), Claw Boil with Duskcap (Resistance 15 s), Skyfin Roll with Popped Chorus (Slow Falling 90 s), Voidfish Soup with Tendril Pods (Water Breathing 60 s), Smoked Fillet with Driftberries (Speed 20 s). The Grazer has its stew, seared flank and feast.

### Built (2026-12-16, overnight build)

- Breath Grazer (T10): cruises 10-18 blocks up and swoops onto Breathblooms and chorus flowers to graze; breeds on a Breathbloom; violet, lavender and rare rose-gold colours (more rose-gold near the Roost, mostly lavender on the Margin); each orb has its own hitbox. Its bulbs give Breath Gel (T9), never Dragon's Breath, which comes only from the dragon (the 2026-12-17 audit's gel-to-breath recipe was taken back out on 2026-12-18). Grazer Flank is its meat.
- Wyrm (T10, T9): about 370 parts since 2026-12-22. Its long body goes where its head went, so a turn, a climb or a roll runs down it link by link, over a swimmer's wave; its side fins ripple, its back scales open on a bend and stand up in anger. Hanging in the air it looks about, stretches, preens, scratches, snaps and yawns; asleep it dreams. It rests curled in one- or two-block ground hollows, swoops; struck, it gives a one-second warning, then bites for a while. Sheds and drops Wyrm Scales and bones instead of Phantom Membrane. The Wyrm Shadow still drops membrane now and then. Wyrm Eggs (laid by two Wyrms in a large chorus crown of an old domain) that a player moves with Silk Touch and sets down are tended (block state `tended`): they hatch only in the End inside a living domain or a Heart's zone, like any egg, but their hatchlings are **tended Wyrms** (`tendedWyrms`, 2026-12-19 gameplay audit ticket B): kept for good (persistent, so a dead domain never takes them), homed on the egg's spot for life, drifting within `tendedWyrms.homeRange` (12) of it when grown and never off after breath (a grown one led on a lead and let go takes that spot as its new home); they never burst at players and never nest. They shed Wyrm Scales there while nourished at `tendedWyrms.shedShare` (0.5) of a wild Wyrm's interval, and a grown one fed Breath Gel sheds one at once, at most once in `tendedWyrms.gelShedCooldownTicks` (6000). Laid hatchlings still grow up into ethereal wild Wyrms. Game tests `anEggSetDownByHandHatchesTendedWyrmsThatStay`, `aTendedWyrmShedsAScaleForBreathGel`.
- Tear Frog and Chorus Crawler (T11): the frog is remodelled with glowing sacs and eats Endermites (experience only). Crawlers walk and climb, phasing only over gaps or when fleeing; they chew a chorus block for six seconds and weave the lowest block of their hive's plant into special chorus over twenty seconds (stable or unstable, see Charged chorus below). Only Crawlers of a crafted hive do; wild nests, now also in pith-tree trunks, only speed growth.
- Charged chorus (Rowen, 2026-12-23, `chorus/ChargedChorus`): a crafted hive tends the nearest plant of any type, in a domain or out. A plain one its Crawlers turn, a block a weave, stable or unstable: the type of the special chorus nearest its root within `crawler.tendRange`, carried over as bees carry pollen, else a roll (`crawler.seedUnstableChance` 0.5). With no plain block left, each weave charges one ripe bud: it glows (cyan or pink) and, picked, gives a Charged Stabilised or Charged Unstable Chorus Fruit, eaten in `chorus.chargedEatShare` (0.5) of the time with a `chorus.chargedCooldownTicks` (0) cooldown. There is no charged plain fruit. A stabilised bud Crawlers made still gives plain fruit until charged. A hive's shears give the fruit its Crawlers mostly fed on.
- Vaulter (T12): the Looper. Hold jump to arch and charge (spine nubs light), a full charge leaps five jumps high and glides about 20 blocks; no fall damage. Drops Vaulter Husks (four make a Chorus Bale; see Common goods).
- Every other creature (T13a) has idle variations and active states; wild Brewers turn up in the Grove, the Duskcap Forest and alive Breath Fens.
- Meeting Brewers (2026-12-23, Rowen: "in game i've barely seen any of the brewers family of mobs"): before, a wild one came at one try in four a minute, at one spot that often lay over an edge or in another biome, only in the Grove, and left again within a minute or two of standing 32 blocks off. Five walks of three minutes through Groves met none. Now a try every `wildBrewers.interval` 400 ticks looks at `spots` 6 places, likelier while none is near (`mobLife.firstComerBoost`); a group is up to `group` 3, the cap 4; and a wild one stays while a player is within `stayWithin` 96 blocks. Dead fens get none. Caged ones stood only on End Ships, so half the cities had none: now most furnished top rooms keep one too (docs/10). `-PsmokeOnly=brewerwatch` walks a player through every place they live and logs what they met.
- Riding the Void Drifter (Rowen, 2026-12-22: "more control with a saddle", "more controls on diving", "swim normally while in the water as if aquatic"):
  - In the air: look down to dive; sprint while looking down folds the fins for a plunge (level, sprint does nothing: a rider who sprinted up to the leap still holds it) (`drifterTuckSpeed` 1.7 times a dive's speed); looking up after either spends the extra speed on a swoop back up (`drifterSwoop`, never the whole height); back spreads the fins and brakes (`drifterGlideBrake`). A Chorus Saddle makes it answer 1.7 times closer (`mounts.saddleControlMultiplier`): turning, sideways, backing and braking.
  - In water it swims any way its rider looks, floats when let go at the top and hangs still when let go deeper. Its riders keep their breath (`drifterKeepsBreath`), it never drowns, and a wild one wanders up and down. A charged jump from the top is the great leap; deep down it is one strong stroke (`drifterWaterSurge`). On the Void Tears it still floats: under them is the way home.
  - Looks (`look.drifter`, all client side): two thin trails off the fins and a few sparks in a glide, a small wing on each side that unfolds from under the fins in a glide and folds away after (`wingSize`), a small flare of the fins as it starts to glide and now and then after, a pulse of light, a ring of sparks and crumbs when it is fed. In third person the camera follows an upward look only part way (`riding.drifterCameraRise`), so its body does not hide the rider.
  - With Aileron installed (Rowen, 2026-12-22: "handling a bit more like its elytra when installed") a ridden glide leans 35% (`drifterAileronLean`, at most 0.7 so that repeated dives never climb) towards an elytra's: it sinks less, keeps more of a dive's speed and trades more of it for height, though never all of the dive's; the view tilts in turns by Aileron's own settings; and lit campfires lift it by Aileron's own reach. Braking stays its own. Not carried over: the Smokestack and Cloudskipper enchantments, which belong to the worn Elytra. Without Aileron nothing changes (`compat/AileronCompat`; dev run with `-PwithAileron`).
- Mounts (T17): the Chorus Saddle (optional by default) makes a Drifter or Vaulter handle better; the Tether Lead holds across blinks and pulls Drifters and Grazers after you; a Brewer's Cage carries a Brewer and lets you use it through the bars.
- Riding (2026-12-22, config `riding`): a rider learns each control on the action bar, one line at a time and with their own keys' names, until they have done it once; then never again (`mount/RidingLessons`, kept with the player through death). A line also says why a mount is not answering (a wild Elder Wyrm, thin breath). No GUI; the guide book's Riding chapter holds it all. The third-person camera eases back to fit the creature, the view widens a little with speed, wind rises in the air, and a Vaulter's charge fills the jump bar. A ridden Vaulter's glide follows its rider's look (`vaulterGlideSteer`). Check it with `scripts/tour.sh mounts` and `ride` (real keys).
- Puffwisp (T20): Claude's balloon mob. Floating for everything round it and Floating II for whoever holds its lead; a pulse lifts small creatures; breeds on Breath Gel.

### Uses for one-use items (audit 2026-12-17, ticket A)

- Coral Dust on bleached Domain Coral, a bleached fan or wall fan wakes it at once, only where living coral could live (`DomainCoralBlock.fed`: an active domain or a placed Heart's zone); one dust a use. Elsewhere nothing happens and the action bar says why.
- Shelf Crystal: four round a Breath Gel craft a Drift Crystal; it stands in for amethyst shards in a spyglass, tinted glass (two), and a calibrated sculk sensor (`*_from_shelf_crystal`). The Amethyst Spyglass is smithed: Amethyst Shard + spyglass + Amethyst Block (change plan 2026-12-21).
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
- Tear Cubes work as slimes do, and join and drink (Rowen 2026-12-22; config `tearCube` and `tearPond`, `pond/TearCube`). They spawn on a pool in groups of `groupMin` to `groupMax` (2 to 3) small ones. A cube ready to join hops to the nearest other within `seekRange` (12), even in a fight if that cube is nearer than its prey, over footing only (`pond/TearCubeSeekGoal`). Any two sizes join and add up, to `mergeCap` (6); a burst cube leaves two pieces that add up to it (`pond/CubeMass`), and they can join again after `splitCooldown` (200 ticks).
- A cube touching a source block of Void Tears or water drinks it every `drinkTicks` (400), a size and its health each, up to size `drinkCap` (4); hunting nobody, it hops to liquid within `drinkRange` (8). Half water or more turns it cyan. An empty bucket draws a block back out. A burst or despawning cube's liquid goes back where it was drunk; if that spot is taken, it rests where the cube burst (Void Tears only in a hollow that holds them, so no fall can carry a player home). A piece that is all drunk liquid drops nothing else, no froglight, bottle or experience. A block of tears with `closesOver` (3) sources beside it closes over. Off with the mobGriefing rule or `drinks` false; a dungeon's cubes and their pieces never drink, and no cube drinks a brood pool (tears under Weeping Stone), whose buds stay their own for `budJoinTicks` (6000).
- Ingestor seeds (`#endoverhaul:ingestor_seeds`) gain Moth Dust, Wyrm Scale, Breath Gel, Tendril Pods, Driftberries and Vaulter Husk, so every small mob's drop can be cultivated.
- Gunpowder in an End Brewer (Rowen 2026-12-22: "you'd have to overfill them with gunpowder", "up to 4 because they need to be able to brew with gunpowder"; `brewer/Overfull`, config `overfull`). On one that brews or holds a potion the first makes its clumps splash clumps (component `splash`): thrown they work as a splash potion, and a glass bottle makes one of them. The next only fill it, hissing higher and bulging. The fourth (`gunpowder`) makes it **Overfull**, a state of the Brewer and not another creature: its own swollen body, 1.9 blocks tall. It needs the room, and a closed cage keeps it from tipping over.
  - With a harmful potion it runs at monsters the potion works on within `range` (16) and at whatever struck it, never at Endermen that keep their peace, dragons or the Keeper. With any other potion it waits near and runs to the player who filled it once they are hurt. A wild one (`wildChance` 0.12 of the Grove's and the Decaying Cities') holds Poison, Slowness, Weakness or Harming and is after players; it is slower than a sprint. On a lead or in a boat it does nothing, and a wild one led off takes to whoever leads it.
  - Within `swellDistance` (3) it stops, swells and blinks for `fuseTicks` (30), letting go past `callOffDistance` (6); one that a player filled lets go as soon as its burst would no longer reach, and runs on. Its burst lands the potion on all within `radius` (4) as a splash potion would, less through walls and further out, and shoves; it does no damage of its own, breaks no block and throws no player off an edge. Killed, it bursts at once, credited to its killer. It leaves nothing. A Chorus Fruit, fed or slung, settles it, and its splash clumps can be taken.
- Ingestor liquids (Rowen 2026-12-22: a block it pours into "that can be bottled", so it "can duplicate any brewable item"; the bottled liquids are "used in place of standard materials"). Besides its seeds it takes any brewing ingredient, vanilla's or a mod's, and any potion (`brewer/Cultures`). Those grow at the same one a day, up to 8, but only as a liquid: it pours a dose into a plain cauldron at most 5 blocks off, at most every `ingestorPourInterval` (200) ticks, and a glass bottle takes one of the cauldron's three levels. An empty End Brewer within `brewer.ingestorPourRange` (8) it calls over first, and pours a dose, seed or liquid, straight into it to brew. With no cauldron to fill it pours into an open Breathbloom instead (Rowen 2026-12-22: it "also needs to pour into some end item that spawns naturally"): the bloom brims with one tinted dose (`culture_bloom`), drops any XP it held, and is itself again once bottled, its own breath untouched. A potion comes out as itself; one that is already a bottled liquid (Dragon's Breath, Void Tears) as itself too, good for all it is good for; any other ingredient as its bottled form (`endoverhaul:bottled_culture`), which a brewing stand and an End Brewer take for the real one and give the bottle back. The bottled form works in brewing only, so time (one a day for each Ingestor) is the cost and Blaze Powder for Eyes of Ender can't be multiplied. Seeds are only ever taken by hand, never poured, and a bottled one is turned down, so no liquid turns solid. Emptied, it spits out what it was fed and loses the liquid. Tests: `IngestorPourGameTests`.
- Fen Ash: four Fen Ash and a Breath Gel craft two Breath Moss (`breath_moss_from_fen_ash`), Ashen Moss and a Breath Gel craft one (`breath_moss_from_ashen_moss`), and one Fen Ash crafts Light Gray Dye: a dead fen is the stuff of a live one.
- Doc claims settled the same day: the Grazer is not bottled for breath and drops no breath (gel only, the 2026-12-18 decision); the Echo Shard and Warden hesitation is cut; the Threshold Keeper has no Eye of Ender stagger or Eye drop (the Eye in its head is the Threshold Key); a shulker's shed shell is never a small container. All corrected in the bestiary.
- Tests: `SmallLifeGameTests` (fed Scutter's meal and refill, the moss haul, frogs and small Drifters, the mite pearl, bottling a tiny cube, the froglight lure and gathering, the Ingestor seeds and Fen Ash recipes); `FrogCrawlerGameTests` now allows a pearl from an eaten mite.

### Worth taking along (2026-12-22, Rowen: "maybe worth taking out of that biome and introducing into a different environment")
Config `mobUses`; tests `MobUsesGameTests`; films `scripts/film.sh uses meet-nose led own work gather`.

| Creature | At home | Taken somewhere else |
|---|---|---|
| Shardmole | a Small Shelf Crystal Bud now and then; fed an Amethyst Shard (`shardmole_food`) it finds Hoard Crystals | finds any buried ore (block tag `shardmole_finds`, `#c:ores`) within `shardmoleOreRange` (10) and `shardmoleOreDepth` (12): walks over it, stands pointing at it like a hunting dog (`shardmoleOreStanceTicks`, 50), digs in, throws up bits of it. Ore open to the air doesn't count; the last 12 it showed are skipped, and with each the ore of that kind within `shardmoleOreVein` (4), so the next shard finds another vein; no ore below it, no shard eaten; one it can't reach, and it spits the shard out |
| Scutter | digs in End Stone and moss | also soil, sand and gravel, Nether ground (block tags and loot tables `scutter_soil`, `_sand`, `_nether`). Fragments only from the End's own ground |
| Chorus Moth | pollinates chorus | by night settles on growing crops, berry bushes and Nether Wart (`moth_tends`) and grows most a step (`mothCropChance` 0.6), then goes on to the next after `mothCropRest` (80) ticks; no nap on the job |
| Knucklebone | hoards bones and marrow | the hoard fits the biome where it filled up (biome tags `knucklebone_hoards_sky`, `_sea`, `_nether`, `_overworld`) |
| Tear Frog | Endermites, tiny Tear Cubes, small Drifters | Silverfish (experience), the smallest Magma Cubes (a Void Froglight) |
| Shellless Shulker | hunts, sheds nothing | a Shulker Shell used on it makes it a Shulker again, to stay |
| Skyray, Moonfish, Skylance, Gloamfish | a school carries a glider in the sky biomes (Gloamfish slow a fall in the deep void) | a Lead holds one (`skyfishTakeLeads`). It swims by its holder, and where it is let go it makes a patch of air (`skyfishKeptPatch`, 12) over the spot. Three of a kind there carry gliders as any school does: a launch place over a base. On the lead they carry nobody, so there is still no flight that follows you |
| Deepwisp | throws swimmers out of the Hanging Waters | a small one (`deepwispBucketSize`, 1.1) fits in a Water Bucket: a way up out of a pool, or a moat that stings |
| Seam Crawler | String | sprawled after a missed pounce, Shears take a Cobweb off it, once per `crawlerWebTicks` (6000) |
| Chime Crawler | grows buds on Amethyst Blocks; hushed, an Amethyst Shard tunes it | a tuned one is kept, hunts nobody, bears light, takes a lead, keeps within `tunedChimeHome` (10) of its place and comes right up to amethyst a player rings within `tunedChimeCall` (32). At a monster in sight within `tunedChimeWatch` (16) it rings (a Sculk Sensor hears it) and every one it sees glows `tunedChimeGlowTicks` (80); never at named ones, nor at kept ones or `chime_crawler_lets_pass` that hunt nobody. Golems leave it alone, and it lets you sleep. Still a slow amethyst farm |
| Wyrm Shadow | with nobody to hunt it circles the Wyrm that cast it, so it shows the way there; swooping at somebody holding a Glass Bottle it goes in (or used on one in reach; not a dungeon's), a Potion of Invisibility (`shadowBottling`) | a tended Wyrm's shadows go for monsters that hunt a player (`tendedShadowGuard`, 24), never for people. By a Dragon Heart in the Overworld Wyrms cast them by night, and they burn off by day |
| Lith | a Brush brings loose what gathered in its pits, once per `lithBrushTicks` (24000), by its variant (loot tables `gameplay/lith_brushing/*`) | Moorings work in every dimension. Dragon's Breath poured on one (`mooringsGrowLiths`) grows a Lith on a lane to the nearest free Mooring it can reach, small at first; each further bottle saves `lithBreathGrowth` (6000) of 24000 ticks. The block under the Lodestone picks its variant. It crosses water with its back `lithFreeboard` (0.4) over a shore at the water, breaks thin ice in its way (`lithBreaksIce`, with the mobGriefing rule), needs 8 blocks between docks, says what stands in the way if something does and marks it with a wisp of breath, and doesn't grow back once a Mooring is gone. Breath on a Mooring whose Lith was killed brings it back at once. A small one drops nothing |
| Stilled | puts back the city blocks you break; freed, makes crumbled purpur whole | where you let a freed one off its lead it builds up again what a monster blows up within `stilledBlastMends` (16): it gathers the blocks (they don't drop, so nothing is made twice) and sets them back from the lowest up, showing each in its hands, `stilledBlastRest` (10) ticks between. At most `stilledBlastMost` (96) at a time. Not what a player blows up (lit TNT), nor chests, doors, leaves, TNT or whatever only hangs on a wall. Killed, or led off, it lets fall what it had left. Needs mobGriefing |
| Chorus Crawler | those of a crafted hive turn their plant stable or unstable, then charge its buds | also cut Sugar Cane and Bamboo (block tag `chorus_crawler_cuts`) within `crawler.tendRange` (8), over the lowest block, and carry it to a container that touches the hive (else it falls by it). By turns with chorus, where there is both. Looked for every `hiveCutTicks` (100). Silk Touch takes hive and Crawlers along |
| Rasp | mends worn Elytra for Dragon Slough | your own, let off your back, stays within `raspHome` (16), goes to tarnished copper within `raspCopperRange` (8) and scrapes it a stage cleaner in `raspScrapeTicks` (80); waxed copper it leaves. Every `raspScuteTicks` (12000), before the next copper, it climbs on an Armadillo that isn't rolled up and scrapes a scute off |
| Bellfish, Tideray, Reedlance | the Hanging Waters | a Water Bucket catches them. Air by a monument, a tow anywhere, and a kept Reedlance leaves the small wild fish it strikes (never one out of a bucket, or a named one) |

A creature that was led on a lead, or rode in a boat or minecart, is kept from then on (`mobUses.keepLed`, `alive/Keeping`); before, most were gone once
you let go and walked off. Monsters are not, but for a tuned Chime Crawler.

### Aberrants hunt (combat audit 2, 2026-12-20, ticket E)

Every Aberrant number is in the STARTUP config section `aberrant` (`config/AberrantConfig`); the rules are pure (`aberrant.AberrantRules`, unit tested), the moves live in `aberrant.Aberrant` and `aberrant.AberrantBlinkGoal`.

- Hunts on sight (`huntBySight`): a player it sees within `sightRange` (16) is enough; it needs no stare. Creative and spectator players are left alone, as monsters leave them.
- Telegraphed blink-strike (`blinkStrike`): with a hunted player `blinkMinRange` (3.5) to `blinkMaxRange` (14) away and in sight, it picks a clear spot `blinkBehind` (1.4) blocks behind them (else turned round them, in front last) and pours itself across: sparks stream off its body and pile up into its shape there, with its scream. Meanwhile it crouches with its arms swept back and its head shaking, and holds still for `blinkWindup` (14) ticks. Then it blinks onto the spot and swings for `blinkDamageScale` (1.0) of its hit. A player more than `blinkReach` (2.8) from the spot has dodged: it hits nothing and stands dazed (head lolling, sparks over it) for `dazeTicks` (30), taking `dazeDamageScale` (1.5) times the damage and unable to teleport away from blows. At most one blink every `blinkCooldown` (100) ticks, the first `firstBlinkDelay` (20) after it starts hunting. The blink fires NeoForge's ender teleport event, so a Pinstone field holds it.
- Shriek (`shriek`): every `shriekCooldown` (300) ticks of a hunt, with a player within `shriekRadius` (8) that it would darken, it throws its head back, spreads its arms and wails, rising in pitch, for `shriekWindup` (30) ticks, then shrieks (shrieker rings, sculk souls): Darkness for `shriekTicks` (60) on every player in the radius. A player holding an Echo Shard in either hand (the First's mourning token, which a laid-to-rest Aberrant drops) is spared (`echoShardWards`).
- Peaceful (`keepOnPeaceful`): a persistent Aberrant (every converted First) is no longer deleted on Peaceful; it stands harmless there (no hunt, no blink, no shriek). A summoned one goes as monsters do.
- Sounds: `entity.aberrant.wail` (a low Enderman stare), `entity.aberrant.shriek` (a sculk shrieker), `entity.aberrant.blink` (a low teleport), each with a subtitle.
- Jade: an Aberrant's line names its mood (hunts on sight / marking: step aside / dazed / about to shriek); a Wyrm Shadow's reads "Cast by a fed Wyrm. Cats keep them off".
- Wastes pressure, config only: the Peeled's `peeled.spawnChance` outside domains 0.08 → 0.12, and the Tear Cube `tearPond.cubeCap` 2 → 3 (5 since 2026-12-22, when they began to spawn in groups).
- Tests: `AberrantRulesTest` (the mark's bearing, the dodge, range, daze damage, cooldowns, the rising wail); `AberrantGameTests` (hunts without a stare, a still player is struck on the mark, a dodge leaves it dazed and taking 1.5x, the shriek darkens a bare-handed player but not one holding an Echo Shard, a hunting Aberrant blinks on its own, a persistent Aberrant stays on Peaceful). Tour stops `anim-aberrant-*`.

### Economy (balance pass 2026-12-20, ticket w3-economy)

Rule of thumb: the living dragon pays the steadiest XP, and only to whoever stands where it is dangerous; everything
made from XP (Hoard Crystals, crystal buds) can be spent, but not turned back into the First's riches without limit.

- XP an hour at default config: the Roost under a flying dragon about 290 (`roost.xpTrailValue` 4, was 2), heal-spill up to 270 mid-fight, a Breathbloom 30 (`breathbloom.xpTicks` 4800, was 2400), so a wild patch of up to eight about 240. Kills: Eyrie dragon 12000 first, 500 repeat; wild dragon 400; Threshold Keeper 120 (`keeperCombat.xp`), Custodian 40; Lith 30 to 50 (`lith.xpMin`/`xpMax`); Wyrm 3 (`wyrms.xp`, was 0).
- Crowded blooms share: blooms in one 9 x 9 column, the whole height (`breathbloom.xpCrowdRadius` 4, `xpCrowdHeight` 512; only chunk sections that may hold a bloom are read) condense no more than `breathbloom.xpCrowdShare` (8) blooms' worth between them, so a packed or stacked bed of placed blooms is no bigger farm than a wild patch. A stacked bed in a living domain or a Heart's zone was an unbounded AFK farm (about 150,000 XP an hour a chunk column).
- Wells take only so much of the End's XP-made riches a day: `firstTable.hoardsPerDay` (3) Hoard Crystals and `clustersPerDay` (6) Shelf Crystal Clusters per well, the rest float back for tomorrow, as Dragon Scales (4) and Fragments (16) already did. A Hoard Crystal can be steeped from any XP, so without the cap an XP farm poured out First Liquid without limit, round the Bottle o' Enchanting's one-a-day cooldown.
- Wing Membranes piled up once a player had a Dragonwing Elytra: one now crafts into two Phantom Membranes.
- Checked and left: Drift Crystal and Lift Pad feeding store exactly the level taken and spill only what players fed; Steeped End Stone gives back what was poured; a part-drawn Hoard Crystal floats back at a well; the Onlooker's death cover skips keepInventory and grave mods; a resummon farm costs four End Crystals and a full fight per kill.
- Tests: `DailyTallyTest`, `BloomXpTest.aCrowdedBedCondensesNoMoreThanItsShare`, `FirstTableGameTests.aWellDrinksOnlySoManyHoardCrystalsAndClustersADay`, `BloomGameTests.aPackedBloomBedSharesTheDragonsPresence`.

### Those the cities keep (2026-12-22)

Rowen, 2026-12-22: End City mobs, "another enderman that has been further and further stabilized", "the people the dragons regressed and eventually enslaved". Endermen are what most of the First became when the dragons stilled the ground under them. The Stilled were held longest.

- Where: at most one in each room of an End City (`stilled.roomChance`, 0.5), placed with the room; code `city/CityFolk`. In a Decaying City they are already free (`decayedRoomChance`). One may stand free among the watchers' niches of a Starward Observatory (docs/22).
- What it does: it lifts a block of purpur, carries it to a wall, sets it, rests, and does it again. Break a city block near it (block tag `endoverhaul:stilled_mends`) and in half a minute it comes and puts that block back, the same shape and the same way round. That makes a slow source of purpur: at most `mendPerDay` (16) blocks a day each, and machines' breaks don't count. It needs the mobGriefing rule.
- What falls off it (`stilled/CastOff`, from its trailer; model `scripts/models/stilled_irons.py`): struck, it lets the block in its hands fall; freed, its collar, hod and shackles drop off one after another. They lie on the floor for a minute (`castOffTicks`) and crumble. Only to look at. Film: `scripts/film.sh stilled-irons`.
- Struck, it puts its load down, and every other one within 16 blocks comes with it. They never follow far out of their rooms.
- Freed: its domain's dragon dies, its irons fall, it stands up straight and looks at the sky. A free one can be led. Where you let it go it stays, makes crumbled purpur round it whole, and builds up again what monsters blow up ("Worth taking along").
- It cannot blink any more, water does nothing to it, and staring at it does nothing. Vanilla Endermen can still do all of it (what they gained: "Endermen and Shulkers").
- Numbers: STARTUP section `stilled` (`config/StilledConfig`), blows in `mobCombat`. Model and clips: `scripts/models/stilled.py`, `stilled_anims.py`, `city_moods.py`. Tests: `StilledGameTests`; the smoke test counts them in both kinds of city.

The Wick (Rowen picked it from three ideas, 2026-12-22: small, gentle, "a kept light: leads the way"):

- Where: a room the Stilled left empty (`wick.roomChance`, 0.18), chained by the foot, giving a dim light. In a Decaying City its cage is already open (`decayedRoomChance`). One is still at its lamp on top of every other Torn Tower in the sky (docs/22).
- Near a monster on the hunt it folds up over its lamp; the lamp dims and the light round it sinks to `cowerLight` (3). Film: `scripts/film.sh wick-cower`.
- The latch is on the outside. Use it and the door falls; it is yours. Its domain's dragon dying opens it too, and then it takes the first person who uses it.
- It walks about `leadBy` (3) blocks ahead of you with a real light round it: an invisible block, `wick_glow`, that moves with it and puts itself out if it is ever left behind.
- Walk toward a drop of `warnDrop` (8) blocks or more and it stands at the edge with its arm across your way. Crouch and it stands aside.
- Use it again and it sits down as a lamp until you come back. Left more than `blinkRange` (18) behind, it blinks to you. While you are out of its world it waits about where it last saw you, and nobody else's lead takes it.
- It never fights. Near a monster on the hunt it folds up over its light. Your own swings don't hurt it, and you walk through it.
- Numbers: STARTUP section `wick` (`config/WickConfig`). Model and clips: `scripts/models/wick.py`, `wick_anims.py`, `city_moods.py`. Tests: `WickGameTests`. Film: `scripts/film.sh wick wick-walk`.

The Yoked (Rowen picked it from the same three, 2026-12-22: "a beast of burden: carries your goods"):

- Where: on level ground outside a city's lowest room, one at most (`yoked.cityChance`, 0.75; a Decaying City's is already free, `decayedCityChance`, 0.35). Chained, it paces within 5 blocks under its load. Another may stand in the haulers' yard of an Elder Aerie (docs/22).
- Lore: its people hauled the cities' stone up the towers until they went down on all fours. The bone of its shoulders has grown into the yoke; that it cannot put down. The muzzle and shackles are only iron.
- Three strokes of a pickaxe (`strikes`) break the irons, or its dragon's death does. The purpur slides off its back (`loadDrops`, 16 blocks) and it is yours.
- It follows a few blocks behind. Use it with something in your hand and it takes the stack; crouch with an empty hand and it gives one back. No screen: the sacks on its back, one to three, and Jade show how full it is.
- It picks up dropped things of a kind it already carries (`gatherRange`).
- Use it with an empty hand and it kneels. Within `unloadRange` (2) of a chest, barrel or shulker box (block tag `yoked_unloads_into`) it puts its load away, a stack at a time.
- It never fights. Struck, it draws itself in under its load for four seconds, and blows do about a third (`hunkerDamage`).
- Left more than `blinkRange` (24) behind, or falling out of the world, it blinks to you. Killed, it drops all it carries.
- What it shares with the Wick (freeing, a friend, blinking, waiting for one who is gone) is `city/CityKin`.
- Numbers: STARTUP section `yoked` (`config/YokedConfig`). Model and clips: `scripts/models/yoked.py`, `yoked_anims.py`, `city_moods.py`. Tests: `YokedGameTests`. Films: `scripts/film.sh yoked yoked-freed yoked-pack yoked-moods` (also `wick-moods`, `stilled-moods`).

### Fights you can read (2026-12-22)

Rowen, 2026-12-22: "attacks are reasonably choreographed", "i want these mobs to feel ALIVE". No common creature bites on touch any more. Numbers are in the STARTUP config section `mobCombat` (`config/MobCombatConfig`); the code is the package `combat/` (`SwingGoal`, `LeapGoal`, `Turns`).

- A blow has three parts: a wind-up pose with its own sound, still turning with you; a commit, where it stops turning, steps in and strikes along that line; and an ending. A blow that lands is followed by a short breath. One you step out of, back away from or catch on a shield leaves it stumbling, open, two to three times as long. A flinch never wipes a wind-up pose, so no blow comes from nothing. The strike is seen coming down on the tick it hurts: its clip is sent off three ticks early, the time a client needs to show it (`Anims.SEEN_AFTER`).
- Groups take turns: at most `attackersEasy`/`Normal`/`Hard` (1/2/3) attack one target at a time, and no two of their blows start or land closer than `attackGap` ticks (nearer than that, vanilla swallows the second). The others prowl round the target at `ringRadius`, each away from its nearest fellow. Pounces, lashes, bursts, blinks and Glares take a turn too. A boss's own attacks do not, so its helpers can't hold it back.
- Crawlers: rear with forelegs up, then lunge; a miss skids on its face. The pounce and drop, burst and lash of `crawlerCombat` are as they were, now in turns.
- Shellless Shulker: leans back with its lid gaping, then snaps. From a few blocks it squashes flat, its feet dig in and throw the ground out behind it, and it springs at where you stood (`shelllessLeap`): it bounces off you, or splats.
- The Peeled: a right-arm swipe, and if that lands a left backhand. Keep your distance and its arm stretches back, sparks running into it, and whips out over three blocks; a miss drags it to one knee.
- The Stilled: a two-handed shove, and, less often, both chained fists hauled overhead, grit sifting off them, and brought down in a line that cracks the floor; it hits only what stands in that line, so one step to the side is enough. Nothing is drawn on the ground (Rowen 2026-12-22: effects are part of the creature); a miss leaves it bent over them for a second and a half.
- Aberrant Enderman: rakes with one arm, then the other, between its blinks.
- Shellward: rocks back on its hind feet, then shoves; a miss tips it over its front ones. Glares come one after another.
- The First: the blow falls when its raised arm comes down, not before.
- Wyrm (`wyrmDive`): angered, it circles you a little above. In its turn it rears, neck drawn back into an S, hissing, the air streaming into its mouth; then it dives in a straight line through where you stood, jaws wide and claws out all the way down, bites once as it passes (the jaws clap shut, the stop runs back down its length, it shakes what it holds and flings it off) and climbs away. A dive you step out of or block leaves it reeling in the air, open to a blow. It bites no other way. It waits for a moment when nobody else's blow lands in the `diveGapTicks` (30) before its dive, so there is time to step out of it; after `diveWaitTicks` (60) without one it dives anyway.
- Wyrm-shadow (`shadowFlare`): before each swoop it stops dead in the air, upright, wings spread and trembling, for `flareTicks` or until it has its turn. Hurt it then and the swoop is off. Its jaws come open a moment before it reaches you and shut as it bites (it worries what it caught); step aside and they clap on nothing.
- Tear Cube (`tearCubeSlam`): size 3 and up sinks into a wide crouch, tears squeezed up out of it and the ground grinding out from under it, then springs and comes down on everyone round it, then lies splatted for a moment. Every cube's touch hurts only as it hops into you (and `contactTicks` after), never while it merely stands against you.
- Breath Grazer (`grazerPack`, Rowen 2026-12-22): peaceful until a player strikes one. Then it bellows and the herd in earshot (two at least, `packMax` at most) bunches up `distance` blocks off, facing them. They empty themselves and swell, mouths opening while the first dust stirs toward them, and breathe in together: grit off the ground and breath stream to the mouths, and whoever is in that rush is dragged to the mouths, harder the more there are, and is gulped and spat out. Step out of the rush, put a block between, or strike one (it chokes, and with fewer than `packMin` left the breath breaks). After each breath they hang winded. They never drag anyone over a drop. One that loses its second orb flees as ever, and a Grazer never turns on a player who has fed it or bred its parents, so a kept herd is safe to harvest. Tests: `GrazerPackGameTests`; film: `scripts/film.sh grazerpack`.
- Tests: `TurnsTest`, `MobCombatGameTests`, `FlyerCombatGameTests` (the last three). Film a fight with `scripts/film.sh fight-<mob>`: one on a still villager, one on a villager that sidesteps, then three at once.

### Turned on each other (2026-12-22)

Rowen, 2026-12-22, on the mock-up page "Fighting in the End": a mob hit by another mob's shot or swing turns on whoever did it, for every End mob; kills drop loot and XP if you started it; dragons and the Threshold Keeper ignore it; no new item. Code: `fray/` (`Frays`, `Strays`, `FrayRules`). Numbers: STARTUP section `fray` (`config/FrayConfig`).

- **Who.** Every creature is in one of three entity tags, and `FrayGameTests.everyCreatureHasATemper` fails for one that isn't. `fray/fights`: struck by another, it goes for it in its own way of fighting, and no player distracts it. `fray/timid`: it flees or calls, as ever (the First step out of the world, unless it was an Aberrant). `fray/apart`: dragons and the Keeper, who neither turn on anyone nor are turned on. A creature forgives its own kind and its own side.
- **Sides** (Rowen, 2026-12-23: fighting "fleshed out", and trials that don't fight themselves). Creatures that share one of the tags `fray/side/*` never fight each other: `crawlers` (the four Crawlers, Endermites), `endermen` (Enderman, Aberrant, Peeled), `city` (Shulker, Shellless, Shellward, Stilled, Custodian), `keepers_own` (Chainbound Crawler, Shellward), `wyrms`. A kind may be on two; Tear Cubes, Grazers and Knucklebones are on none. Code asks `Frays.kin`. One struck by another side has up to `aidMost` (2) of its own within `aidRange` come to its help, if they have nobody to fight; whoever had a hand in the one's fight has a hand in theirs. Nobody helps against the First, a player's own, an Overworld creature or one clinging to a back, nor into or out of a trial's wave.
- **Who notices.** Where a fight breaks out, herds within `witnessRange` bolt and the rest look round (`Minds.commotion`).
- **Quarrels** (`fray/Feuds`, config `fray.feud`), with nobody setting them on: an Enderman or a Peeled and a Tear Cube (water burns them), a Shellless and an Enderman (a head is nearly a shell), a Seam Crawler and an Enderman (too near its dark), a Knucklebone and an Enderman (too near its house). They stop and face each other, one goes for the other, and at `yieldHealth` (0.4) the loser gives way and runs, an Enderman by teleporting. **Nobody dies of a quarrel**: the last blow is spared, no knock carries one over an edge, and nobody else is drawn in; both mend afterwards, and neither quarrels again for five minutes; only with a player within `watchedRange`, and never between creatures that are kept or persistent. Hit either and it is a fight like any other.
- **How long.** Until one is dead, a player strikes it (then it is you again), or 10 s go by without a blow between them. It stays with one foe while they trade blows, so a crowd doesn't have it spinning. The winner gets its breath for 2 s, then remembers the player it was after. One it gave up on it leaves be until that one strikes again. A Grazer pack is the exception: when it is done with one, the herd goes back to grazing.
- **How each fights.** They wait `pace` (0.4) times as long between two blows as they would against you, a Tear Cube's hops and a Wyrm Shadow's circling too. The Chorus Crawler is `timid`: it has no attack, and its colony puffs whoever struck it away. Crawlers, Shellless, Peeled, Aberrants, Stilled, Knucklebones and Shellwards with every attack they have for you, the Aberrant's blink too. A Tear Cube with its touch and its slam. A Wyrm warns first, then dives. Grazers pack up and breathe the culprit in. A Shulker opens to shoot back, and is beaten while it is open. An Enderman blinks away from a shot and, a second and a half later (`endermanBlinkTicks`), back beside whoever fired it, if it can teleport at all; a Chainbound Crawler turns the shot aside and comes for them too. An Aberrant does that only from beyond the reach of its own blink. A Custodian fights on its own floors only, and since only its target's gaze keeps its plates shut, a mob on its hands leaves them open for you.
- **How you bring it about.** An attack hits what is there, not only whom it was meant for: another creature between you and a blow takes it (one tall enough to cover you: a tall creature's swipe passes over a Scutter, and its whip hits both), and so does one standing where you stepped aside (swings, whips and slams along their line, pounces, dives, swoops, blinks, Glares, the Grazers' breath, a Shulker's bullet). Knocked away at `crashSpeed` or faster (a sprinting hit with Knockback), a creature hurts itself and whichever it flies into, and they blame each other.
- **What is spared.** A stray blow passes over the attacker's own kind, bosses, and what is yours: tame, named, on a lead or ridden, a tended Wyrm and its guarding shadow. A Wyrm and the shadows it casts are kin. Animals and villagers from elsewhere too.
- **What it is worth.** Loot, experience and the kill are yours if you hit either in the last 10 s, and only then: stepping aside costs you nothing and earns you nothing until you land a blow yourself, so nobody farms a fight by watching it. Advancement: Not Your Fight.
- **For other code.** `Frays.setOn`, `dazzle` (it forgets you and strikes at the nearest, its own kind too), `fling` (thrown, it may crash), `stir` (a player had a hand in it), `foe`. A new attack asks `Strays` who else it meets.
- Tests: `FrayRulesTest`, `FrayGameTests`. Films: `scripts/film.sh fray-bullet fray-dodge fray-bowl fray-herd fray-custodian fray-side fray-quarrel fray-cube fray-house`.

### Struck, they strike back (2026-12-23)

Rowen, 2026-12-23: some of the creatures that do nothing when attacked "probably could be hostile"; which ones was left open. Code: `combat/FightBack` (who may answer whom), `config/FightBackConfig` (STARTUP section `fightBack`). They stay peaceful until struck, answer once in the way their body can, warn first, and then go back to fleeing. None of them hunts anybody.

| Creature | What it does | How to get out of it |
| --- | --- | --- |
| Vaulter | Draws into its arch, nubs lighting from tail to head, and springs at you with the leap it carries riders with: a hard shove, once, then it runs. With a calf near it doesn't run: it comes to you and butts again every couple of seconds, until 10 s after the last blow, and a struck calf brings every grown one near it | Step aside once every nub is lit: it lies flat for a moment, open to a blow |
| Skylance | A school of three or more wheels round you; one after another hangs still with its sail up and its bill on you, then comes in a straight line. Each comes once, then they scatter | Step aside; before a wall it sticks there by the bill. A blow on a poised one spoils its aim, a shield bounces it, and nobody follows you indoors |
| Reedlance | Slips off a little, draws into an S and lunges with the bite it hunts with, once | Leave the water, or its line |
| Tideray | Its tail comes up over its back and lashes forward: a sting with a little Poison | Its reach is short, and only in front of it: back off or get behind it |
| Elder Wyrm (wild, in the air) | Too old to bite: it comes over in its own time, hangs before you, draws one long breath with its throat swelling, and blows you 10 blocks away. Little harm, a long throw, once in a while | It stops turning before it blows: get out of its line or behind something |
| Void Drifter (its pod) | Strike one and the pod makes off, but the nearest large grown one turns on you, rears up out of the tears with its fins spread and slams down flat. The wave throws you up and hurts. Then it goes after its pod. One on its own only flees | Be more than 5 blocks from its side, or slip round behind it (it stops turning before it comes down); well back from the shore it can't reach you |

- **Mercy.** Tame, named, leashed, ridden and bucket-kept ones never do it, nor does a Drifter anybody ever rode, fed or bred, and nobody strikes back at a creative player or on Peaceful. The shove never carries you over an edge, or into tears that would take you home.
- **They stay `fray/timid`**: struck by another creature they answer once, as with you, and don't stay for a fight.
- **Who stays peaceful, and why.** Scutters, Chorus Moths, Tear Frogs, Shardmoles and Rasps are small prey, and hiding, curling up and digging in are their answers. Moonfish, Gloamfish, Skyrays and Bellfish have nothing to strike with. A Deepwisp stings whoever touches it already, and a Puffwisp is a bag of gas. A Lith hardly notices a blow. Onlookers blink away. Yoked and Wicks are servants who never learned to, the Hollow notices nothing. The First step away. Brewers have their Overfull burst, the Chorus Crawler its colony.
- Tests: `FightBackGameTests`. Films: `scripts/film.sh back-vaulter back-dodge back-calf back-lances back-stuck back-reed back-ray back-elder back-pod`.

### Off their feet (2026-12-22)

- Walkers have a clip for where their legs find no ground (`anim/GaitController`, clips by `scripts/models/edge_clips.py`): `fall` when dropped, lifted by a beam or hung from a lead, `paddle` in water and void tears. Carried in a boat or a cart they sit still instead of walking on the spot. A new walker gets a row in the script's `MODELS`, its poses in `scripts/models/thrown.py` (`MOVES`, or `HEAVY`) and its name in `GaitController.EDGES`; `AnimationClipsGameTests` checks the clips are there. Run `edge_clips.py <model>` again after the creature's idle stance changes.
- The tall ones (Stilled, Wick, Yoked, Custodian, Peeled, the First, Brewers) swim chest deep (`getFluidJumpThreshold`); the usual 0.4 blocks stood them on the water.
- A change of gait waits until it's meant (`anim/ClipHold`): speeds reach the client in steps, and a creature near the line between walk and run used to flick between the two.
- The dying lie on the floor, not in it (`scripts/models/lie_down.py`, run by `animlib.write`).
- How a blow throws a walker depends on the walker and on the blow (Rowen 2026-12-23: the shared throws of the day before were lazy). `anim/Throws` reads it off the speed the blow sends it at, so its weight counts by itself. A plain hit: `stagger`, then `regain`. A sprinting hit, Knockback and the like (0.45 blocks a tick and up): `reel` in the air, then `recover`, down and up again its own way. From behind: `pitch`, then `land`. All are keyed mob by mob in `scripts/models/thrown.py`.
- One that is put down stays down for 16 ticks where it lands and neither walks nor strikes nor begins to (`anim/Floored`, config `thrown`), and can't be put down again for 80. A blow in the middle of its wind-up doesn't put it down (`combat/WindUp`).
- Yoked, Custodian, Ingestor and Shellward are too heavy to throw: a blow of 4 health or more (`rockFromHealth`) goes through them where they stand (`rock`). A Shellward or Custodian that is shut takes less, so it rarely does. Vaulters (0.4) and End Brewers (0.15) resist some of the knock.
- Those that fly, swim or cling have three clips of their own as well, each a whole one that ends upright (`stagger`, `reel`, `pitch` in `scripts/models/tossed.py`): the Breath Grazer, Chorus Moth, Puffwisp, Deepwisp, Onlooker, Rasp, Void Drifter and the seven fish. They steer every tick, which used to eat the knock, so a blow takes the steering from them (`anim/Tossed`, asked by each in `isImmobile`): `pushTicks` (8) for a plain one, `tumbleTicks` (24) for a hard one, from behind too, in which they can't strike either. One on a lead is held by it. It breaks off an Onlooker's aim or beam, which then rests first; a plain one doesn't move an Onlooker that is firing, nor any blow a Skylance with its bill in a wall. A new one gets its poses in the script, its name in `GaitController.FLYERS` and the same `isImmobile`.
- Left to the usual red flash and their own flinch: Tear Cubes (they are slimes), Void Motes, the Hollow, Wyrm Shadows, and the ones no blow should throw (giant Puffwisps, Liths, the Threshold Keeper, Wyrms and dragons, whose flinches already go through the whole body).
- Coming down more than 1.35 blocks a walker takes the landing in its legs (`land`). Hopping up a block or running down steps is no fall: there has to be a drop below it.
- Dazzled (a flash in its eyes), every creature with a life profile sways, rolls its head, shakes it now and then to clear it, and squints (`LifeInput.DAZED`). A client isn't told a mob's effects, so it goes by the colour of the sparkles (`DazzledEffect.shows`).
- Films: `scripts/film.sh footing-small footing-folk footing-first footing-beasts footing-crawlers footing-odd footing-steps throws tosses` (`throws`, and `tosses` for the flyers and swimmers: each alone, hit three ways (the heavy ones once); its name and frame are in the log as "FILM LABEL").

### The Slingshots (2026-12-22, Rowen: "make sure slingshot can shoot potions or the brewers like balls")

Code in `sling/`, config `slingshot`, game tests `SlingGameTests`, art `scripts/slingshot.py`, screenshots `scripts/tour.sh sling`.

**Slingshot** (three Sticks, two String, a Leather; mended with String): a day-one weapon, drawn faster than a bow (`drawTicks` 12) and weaker. Flint, Snowballs and Eggs come out of the inventory (`#endoverhaul:slingshot_plain_ammo`); anything else is shot from the other hand, as a crossbow does a rocket. What can be thrown flies as itself, about twice as far as by hand, other mods' throwables too.

| Shot | What it is for |
| --- | --- |
| Flint | 3 damage; knocks a flyer or a leaping mob out of the air for half as much again; breaks chorus flowers and pots; most of it can be picked up |
| Snowball, Egg, Wind Charge, Fire Charge, Bottle o' Enchanting | As thrown or dispensed, further |
| Ender Pearl | About twice the reach, with the pearl's own wait |
| Splash and lingering potions | About twice the reach; a Bottled Void Mote too |
| Potion Clump | The whole potion on the one creature it hits; a miss can be picked up. A splash clump bursts as a splash potion |
| Chorus Fruit, Unstable Chorus Fruit | Teleports what it hits, as if it had eaten it. The plain one settles an Overfull End Brewer and calms a feral one, as from the hand |
| Moth Dust | Grows the chorus flower it hits, however high up |

**Pith Slingshot** (a smithing table: Breath Gel, Slingshot, Pith Limb): the same, a little further, and its pouch holds one small creature (`#endoverhaul:slingshot_mobs`, of the cubes only the smallest; never another player's pet or a trial's mob). Crouch-use loads it, crouch-use on a block sets it down unharmed.

| Creature | Landing |
| --- | --- |
| Endermite, Silverfish | Hold on to the mob for `clingShakeOffTicks` (160) and bite, where it can't strike them; then it shakes them off alive. Endermen go for the Endermite, and their blows land on its host |
| Scutter | A ball: bounces off walls and floors, `scutterKnockback` 2, unhurt |
| Tiny Tear Cube | Bursts and soaks everything within 4 blocks: hurts Endermen and Blazes, puts out fires |
| Tiny Slime, tiny Magma Cube | Slows; burns |
| Knucklebone | Bites on from where it lands |

### Variants (2026-12-23, Rowen: "a tree of evolution for the sky", rather than more distinct creatures)
Five of the End's creatures changed by where they live. Rowen picked all five from the mockups. Each extends its parent's class (package `variant`), plays its
parent's clips on a body of its own (`scripts/models/variants.py` makes all five from the parents' scripts), and has the parent's calls changed by one treatment
each (`kin` in `scripts/mob-sounds.py`; `variant/Voice` picks them). Config `variants`; tests `VariantGameTests`, `-PsmokeOnly="variants of"`; films
`scripts/film.sh galescutter hushedscutter stormmole eggcrab hushedpeeled variant-gale variant-under variant-storm variant-egg variant-alarm`.
- **Gale Scutter** (Starward Shoals 6, Halo 3, Moult 3): plates spread like sails. Frightened or hurt it rolls up and the wind takes it and its neighbours over the
  gap to other ground 7 to 28 blocks off, never to ground it could walk to. It sinks slowly, takes no harm from a fall, and off an edge drifts back to land. Fed
  or lured it stays. Slung, it flies straight for 30 ticks.
- **Storm Shardmole** (Starward Shoals 3, High Roost 2, by Stormglass if it can): rods of Stormglass. An uncharged one within 24 blocks draws a bolt that nobody
  called down on something, a dragon's storm included, unhurt; charged for two minutes, it shocks (5) whoever strikes it. A shard of amethyst sheds the rods for
  1 to 3 Stormglass (a day to grow back, or the next bolt); so it finds no ore. Dug in on ground up to 10 thick it goes right through and walks the underside until all is quiet.
- **Eggshell Knucklebone** (Wyrm Cradle 3): always comes in half a Wyrm Egg. Wild Wyrms drift round it, and a player's blow to it in the egg sets them on that player,
  as breaking a brood egg does. A better house takes it out of the egg, and out of their care.
- **Hushed Scutter** (Hushed Shoals 4): blind. A monster within 14 blocks (one that bears a grudge, or a Hushed Peeled) has it roll up and rattle, at most every
  4 seconds; a Sculk Sensor hears it, so one led home is an alarm.
- **Hushed Peeled** (Hushed Shoals 2): no eyes to meet, so no stare. It hears what a Sculk Sensor would within 20 blocks: the first noise turns its head and brings it, a
  second after 30 ticks, or one within 3.5 blocks, sets it on you; 100 ticks without a sound and it has lost you. A thrown thing that lands sends it there and gives nobody away. Wool dampens steps for it as for a sensor.

### Endermen and Shulkers (2026-12-23)

Rowen, 2026-12-23: the vanilla Endermen and Shulkers in the End get "new interactions", compatible with packs like Fresh Animations; Shulkers, Shellless Shulkers and Shellwards are "kind of siblings of the same species, and some of their interactions should identify that". This replaces the older rule that vanilla Endermen are left alone. Only in the End, never in a Trial, no new mob. Code: `endfolk/`. Numbers: STARTUP section `endFolk` (`config/EndFolkConfig`).

- **An Enderman throws the ground.** A foe it has no way to, 4 to 20 blocks off: it bends, tears out the block in front of it (`enderman_tears`), lifts it over its head and throws it (`hurlWindupTicks` 36, `hurlDamage` 6). A shield stops it. The block lies where it lands, so a pillar you hide on gets steps. With `mobGriefing` off the ground stays whole and it throws rubble. Where it may set nothing down, a block it brought with it is left as an item.
- **It bows back.** Stare until it looks back (`EndermanCalm`), then lower your eyes for `bowTicks`: it bows, and for `peaceTicks` your stare doesn't offend it. Hurting one ends that.
- **It swaps.** A calm one takes a block it could carry out of your hand and gives what it held, or once a day something it found (loot table `gameplay/enderman_offering`).
- **It cowers** while a dragon passes over: it was theirs once.
- **A Shulker snaps shut** on whoever stands against it, after gaping and shivering for `snapWindupTicks`; then it stays shut a moment.
- **One family.** A Shellless below `shelterHealth` runs for a Shulker, which opens for it; it heals inside and comes out when it is well, when its time is up or when the Shulker dies. A Shulker Shell a player throws down draws a Shellless off a fight, to put it on. A Shulker lifts its lid for kin passing by. A Shellless knocks on a sleeping Shellward's box and the lid opens. Hurt one, and those within `kinAlarmRange` turn on you.
- **Shellwards beyond the Keeper's hall.** Some End City vaults have one (`shellwardCityChance`): the same housed guard, set to mind a store. Away from a Keeper it wakes when you come close, hurt it, or use a chest or vault near it (block tag `shellward_minds`). Other places put one with `Shellward.place`.
- **The Keeper's crew.** Rowen, 2026-12-23, picked this from three ideas for what sits inside the Threshold Keeper. Four Shellless work it: one in each arm, one at the legs, one at the chain, and the Eye gives the orders. Below its floor they knock and shift about. Awake, its limbs jerk each in its own time (`anim/motion/CrewMotion`). At each new phase one breaks out through the plate of an arm and runs; the arm hangs slack and the Keeper stands open for `crewOpening` (34) ticks until the others have it, and the hole stays (`scripts/keeper-broken.py`). When it falls the last two climb out of the rubble. They fight nobody, keep away from players, and squeeze in with the nearest Shellward (`crewPerBox`, two at most) or Shulker within `crewRange` (24); a Shellward that breaks lets them out again. In its own hall the Shellwards break with the Keeper, so the last two find no box there and just keep their distance. `crewGetsOut` false turns it off. Numbers: section `keeperCombat`. Code: `entity/KeeperCrew`. No text in the game says any of this: players find it by watching.
- **Animation packs.** Poses are laid over whatever moves the model: at the end of `EndermanModel.setupAnim`, or with Entity Model Features and a pack (Fresh Animations) after the pack's own animation (`compat/EmfPoses`), so its walk, idle and face stay. The Shulker's snap uses vanilla's own lid value, which a pack reads too. No pack file is in the mod.
- Tests: `EndermanPoseTest`, `EndFolkGameTests`, `CrewMotionTest`, `KeeperCrewGameTests`. Films: `scripts/film.sh folk-hurl folk-bow folk-swap folk-cower folk-snap folk-shelter folk-shell folk-knock`, and for the crew `folk-crew folk-crewlast folk-crewfall`, also with `TOUR_GRADLE_ARGS=-PwithEmf` and the pack in `run-tour/resourcepacks` (never commit it).

## Lore

from everything the mod, the guide, the design book and the films already said. Lines marked **[R]** are Rowen's decisions; everything else is Claude's and open to change._

Nothing in the game tells the End's story; players put it together from places. No tooltip, sign or guide page should explain it, though a creature's page may hint at what was done to it (the strongholds' survey books are the one exception, and they only know what their writers knew).
Players read a place before they read anything else, so each place has to be true to this page. Who made which structure is in [docs/23](#who-made-the-dungeons-and-who-lives-in-them-now). Outside the game
the films "What Happened Here" tell it (`film/scenes/l01.js` to `l06.js`); the films and this page must agree.

### The one rule under all of it

**Space in the End does not hold still by itself. Something has to hold it.**

The First are the End's own people. A dragon's *domain* is the ground it holds, round the *Eyrie* where it lies. To *set* is to be held so hard that you stop being able to change.

- **Held too little, one of the First comes apart and fades. Held too much, it sets.** Most of what has gone wrong in the End is one or the other.
- **A well holds a First.** First Liquid holds a body in place.
- **A dragon holds ground.** Where one lies down the ground stops moving, for a long way round.
- **Holding costs, and it wears out whatever does it.** What it costs is experience, the thing a life gives off: a placed Drift Crystal burns it, a dragon's crystals spill it, and the First ask for things that are full of it.
  A dragon that holds ground is spending itself. A well lasts while somebody brings it something, and a dragon close by wears it out faster.

Not everything needs this. The rain, the hunters and the people from below have nothing to do with holding, and a new creature or block should not be given a hold to make it fit.

### What happened

1 to 3 happened in that order. 4 to 8 overlap: the sinking and the leaving went on all through them, and dragons were already fighting while towers still went up. 9 is long after.

**1. Loose ground.** The End was close to what the vanilla End still looks like: pale End Stone in black air, chorus, no sky, and nothing alive but the First, whose home it was **[R]**, and the few things that need no ground: the
Void Mote, the Hollow and the Onlooker. The islands drifted. A path laid between two wells ended in air the next time anyone looked. The First lived with that. They came up out of their wells, they could step
in directions we do not have (the phase-walk), and they left a little sculk where they walked. Whoever stood on a stone when it swung away was gone, perhaps for good, and one that was away from its well for too long became a Hollow.
This was happening before there were dragons.

**2. The egg.** A dragon egg fell through from somewhere above. Such an egg holds ground, as its dragon does. Where this one was laid there was too little ground to hold, and it fell. Round it, down here, things kept still, for the first
time. The First put it by a well and raised it on a stand. Far stones came in and stayed. The dragon that had laid it came looking, and tore the hole wide coming through. It could not lift the egg, because by now the egg held all the ground round it. So the dragon lay down there.

**3. The merging.** The dragons had a country of their own, above. It was solid, wet and full of life, and it was already coming down. The hole that one dragon had torn was enough, and that whole dimension came down through it into the End **[R]**. It brought
**the stability**, since a dragon now lay down wherever there was room, and **the creatures** **[R]**. It came down as rain. The rain burned the First, and some of what fell in it got up and hunted them.

**4. What did not fit, and what went under.** Not all of it has landed yet. What is still up there is **the sky**, and it is still coming down, too slowly to see. And the old islands could not carry a second land on their backs. The oldest went down, slowly, over as long as all the rest of this took,
with their wells still lit. That is **the deep** **[R]**. Many of the First stepped across to another stone. Many would not; the teller of the films counts four hundred and twelve from its own stones alone. Down there no dragon held
the ground, nobody came by with anything to give a well, and one after another the wells wore out. So they faded, and where they faded sculk grew until the patches met.

**5. Coming in out of the rain.** Nobody was taken, at first. What hunted the First kept away from the dragons, so the First moved in close. The ground there kept still. A path could be walked twice, and a wall stood
where it was put. For a while it was the best time they ever had: roads, gardens, halls, light. And all the time they were being held too hard. A First's hands had always got there a little before the rest of it. Now they arrived together. Later some of them could not open their hands.

**6. The last work.** While they still could, they built. The purpur cities are theirs: heavy and square, because they had never built on ground that kept still, and tall, because space is looser higher up and up
there a hand would still open. They raised moths for their wings and ships to go between the islands. And they worked for the dragons, who
have no hands: they carried stone up, tended nests, cut obsidian and stood the towers round every Eyrie. At first they did it for shelter. Later nobody remembers agreeing to it. The last of them to work there wore irons.
By then they were the people the dragons had regressed and enslaved **[R]**: the **Endermen**.

**7. The ones who left.** In small parties, from the first rain to the last, some of the First went down through the bottom of the End into the Overworld, to the dark under it, where it does not rain. They built the Ancient Cities there, and in the middle of each a great
frame pointing onward. It is their door onward **[R]**. Beside each they kept a small frame of their own, which reaches only the **Dead Lattice**: cold rooms, cut in the same dark stone.
Three of the last to go called through a great frame and heard nothing. Now and then one still comes up in the Overworld at night to look, and is gone by morning.

**8. Too many dragons.** The dragons' own country had been large. Now they were crowded, and each wanted more ground for itself. They fought, for ages, and most of them lost. Every Decaying City stood in the domain of one that did. The
Obsidian Wastes are where the ground melted under two of them. Some of the great skeletons of the deep fell from those fights. **Most of what is now the Wastes was held once.**

When a dragon dies the ground lets go again. Paths that had met for ages end in air, and the next well is a step further off than it was. What came down with the dragons goes white or dark, all but the kelp, which hangs from the stone and never needed it to keep still; and the purpur crumbles. The First who are only a little set
get their looseness back at once, and need a well at once, and near a dragon there is hardly a good one left. Some reached one. Some came apart on the way. The ones that got through went as far from the dragons as they could and built there, last of all, with what they had learned: that is why the farthest wells are the grandest.
Those are the First you meet, and they will not go into a living domain again. Some days after a dragon dies a few of them walk back into its land, to look for whoever did not reach a well. If a dragon returns then, they are the ones it catches. (The one that tells the films had stayed in, too set to walk, until you killed its dragon.)

**9. The people from below.** Overworld people learned that a burnt Ender Pearl (an Eye of Ender) looks for the way home, and followed it. The frames they found were the First's old doors down. They built strongholds over them, and sent up parties: some to count the islands, some to trade for stone, some to find
out what a dragon guards. They came long after the fighting. They used the First's halls for their own ends, set trials in them, took their gates and their relays apart and made poorer copies. They could not make stone walk, so they
walled four Shellless Shulkers into each stone body, and left the Threshold Keepers. Some went home. Some went further, up and down, and are not in any book. The strongholds were shut behind them.

**10. You.** Whoever comes now finds a few dragons left, wide stretches that let go long ago, and the First, at the wells that still have liquid.

### Killing or keeping

Neither is right, and no place, creature or line may say that one is. Both sides have to be visible.

- **Alive**, its ground stays. The roads meet, the coral glows, everything that came down has somewhere to live, and the people in it go on setting.
- **Dead**, its irons fall open and whoever can still move is loose, on ground that is leaving, with the nearest good well a long way off. Its Grazers die, its Wyrms fall out of the air and its Shulkers lose their shells. A kill does not give anyone back a name; that takes distance, years and a well.
- The First at the wells thank nobody for either. They count the steps to the next one again.

### The three layers are one event

| Layer | What it is | What a player learns there | What it must never show (in the game) |
| --- | --- | --- | --- |
| **Surface** | Where the two lands met. Held where a dragon lives, let go where one died | The ground keeps still here, and somebody was put in irons for it. Killing the dragon looks like the answer | A First inside a living domain; a domain with no trace of the work done for its dragon |
| **Deep** | What could not bear the weight. The oldest ground of all, and nothing has held it since. A living dragon far above still lights its moss and drives its spouts, and gives it no footing | What happens to the ones no dragon held. The wells are dry, there is sculk where they stood, and the irons no longer look like the worst of it | A well with liquid in it; one of the First living there; fresh stonework |
| **Sky** | What has not come down yet. The last of the dragons' own country | The dragons had somewhere to be, once. The ones that stayed up there hurt nobody who leaves them alone. What was killed was not born a jailer | Halls for the First's own daily life (they came up only to work, to count and to look for a way past); a well with liquid in it |
| Under it all, **the tear sea** | Everything that has stopped holding | I fall through this | |
| Under that, **the Overworld** | Where the ones who left went | The same people were here | |

The deep and the sky work in either order: after a kill, the deep shows what the ones just let loose may be going to.

The caves are the inside of the surface: they show what the ground did when it was held and let go (hearts, seams, breaths, halls torn loose).

### The First, and what became of them

One people. How hard it was held decides which one you meet.

| | Held | What it is |
| --- | --- | --- |
| **Void Mote** | | The light a well gives off, with nobody poured round it. They gather at wells, a First nods when one is let go, and one set free beside a Hollow steadies it for a while. Whether it is alive is not known |
| **Hollow** | too little | One of the First that lost its well. It comes apart, and leaves nothing or, if somebody is there to the end, an Echo Shard |
| **The First** | by a well, and no more | Limbs arrive before the body. It asks a name by looking |
| **Peeled** | less than it was | An Enderman that is coming loose, as a rule far from any dragon. Now and then one comes loose under a living dragon, or in the Overworld, and nobody can say why. A well finishes it, and one of the First steps out **[R]** |
| **Enderman** | hard | Set. It takes ages, and then it happens between one step and the next. The phase-walk has shrunk to a blink. It has no name left, so it cannot bear to be asked. It carries blocks; its people once carried stone for the dragons. Water burns it as the first rain burned all of them: what sets stays as it was. The First have long got over it |
| **Aberrant Enderman** | hard, all at once | One of the First caught when a dragon came back over it, or whose well failed at a domain's edge. It happened at once, and it has not stopped screaming. It walks back toward the wells, which is why one is met in the First Margin. The First mourn it and then hunt it |
| **Stilled** | harder | Kept so long that even the blink left it **[R: "further and further stabilized"]**. It mends walls that need no mending |
| **Yoked, Wick** | harder | A Yoked carried until it went down on four feet. A Wick was hollowed out and lit; its own kind built the cage |
| **Custodian** | hard, by the city | It would not leave the city it had built, and the city closed over it. It was the city that held it, so when the dragon dies and the city crumbles its plates fall off, and what walks out is already half loose: a Peeled |

- Setting runs backward once a dragon is gone, but slowly: out in the Wastes now and then one of the Peeled goes by, and most Endermen there are Endermen still.
- The deep is full of sculk; the cities are full of Stilled. Where a place has both (the Observatory, the Spire), there was a hold and no well that still had liquid.
- Sculk is what is left of a First: a little where one walks, all of it where one fades by its own well or its own stone. A Hollow, which has neither, leaves none. It listens, and it drinks experience.
- They tend and they do not farm: a chorus flower by the well, never a field. They hunt small things. No houses, streets or crops at the wells **[R]**.

### The dragons and what came with them

- They are all one kind. **Eyrie Sovereigns** (vanilla's Ender Dragon is one of them) came down and hold ground; holding is heavy work, and one that has lain down seldom gets far from its perch. **Ragwings** lost their fights and hold a small patch, or an old one's leavings; the **Eyas** is their young.
  **Veilwings** never came down: they hold nothing and guard nothing but their nests, which is why they let you be. **Wyrms** are the lesser, wingless kin that went wherever the big ones did.
- What a well is to the First, a crystal is to a dragon. The held First built each Eyrie its towers out of quarry obsidian, with an End Crystal on top, for a thing that spends itself holding ground.
- **The irons.** Nobody has found iron in the End's ground. There is a great deal of it in the chains. The held First forged them, for the gates, the posts and at last for each other; nobody remembers who asked for those. A living dragon's hold keeps them shut, and its breath raises
  a broken post again. When it dies they fall open. What had been carried out of its reach stays shut until a hand opens it (a Wick in a torn-off tower), and the chains of the people from below never answered to a dragon at all.
- **A Dragon Heart** goes on holding for a while with no dragon round it. Set down, it shelters what is near. Those that sank into the rock after the old fights rooted there, and are the Heart Hollows.
- The dragons' own work is round, raked, woven and worn. Where a nest has a brick in it, one of the First laid it.

### Where every living thing is from

1. **From before**: the First **[R]**, the Void Mote, the Hollow, the Onlooker. Chorus too, though no beast; and the **Lith**, though it is a stone: a piece of the drifting End that never was held, still going back and forth between islands.
2. **Came down with the dragons' country**: whatever grazes, hunts, crawls, flies or swims **[R]**, and with it the moss, coral, kelp, mushrooms and storms. One stock often parted and each part kept to its layer: skyfish above and their water cousins in the Hanging Waters **[R]**; Scutters with a sky and a deep kind,
   Shardmoles and Knucklebones with one in the sky, a Crawler for every sort of cave.
3. **Began here, after**, out of what was spilled: **Tear Cubes** (a well's liquid gone bad, and got up), **End Brewers** (potions spilled in the cities' brewing rooms; an Ingestor is one that a dragon's breath made huge), **Endermites** (what crossing leaves behind).

**Shulkers, Shellless Shulkers and Shellwards** are one species **[R]**. They came down with the rain as something small and soft that needs a hollow to live in, and the End had none: nothing there had an inside that stayed the same from one day to the next. Then came cities full of rooms. They moved in, grew a shell to match the walls, and guard it as their own. Nobody posted them. A Shellless
one has lost its house and will take another: a pit in a Lith, a stone box somebody made for it (a Shellward), or the works of a **Threshold Keeper**, four to each **[R]**.

**The Onlooker** looks at everything, and looking is how a name is asked. Endermen attack a player who asks; from this they turn and walk away. It was always at home among the First. It draws the experience out of sculk, and one of the First helps it set that in stone by a well.

### What things are

| Thing | Reading |
| --- | --- |
| **First Liquid** | What holds a First. Nobody made it. The wells are one liquid that comes up in many places |
| **Void Tears** | First Liquid that has held for too long and worn out. It holds nothing, so what falls in drops straight through to the next place down. There was always a little under everything; the souring of the wells made it a sea |
| **The Lattice** | The End with the ground taken away: only the wells, and how far each is from the next. Nobody built it. The First find their way by it because islands never could be trusted to stay |
| **Rift Gates** | The First's, from when they could no longer step through by themselves: a door cut in the Lattice and stood in a frame. The people from below learned to pair and carry them |
| **Ender Relays, Ender Chests** | A pocket of the dark between wells, with a piece of the First's geometry to keep it open. An Ender Chest is a copy made without that piece |
| **Architectural Fragments** | Pieces of First building. Count the corners twice and you get two numbers |
| **Shelf, Drift and Upfall Crystal** | Drift Crystal holds up what is near it. Upfall Crystal grew on the undersides of islands, and things near it fall up. The Crystal Shelf never needed a dragon: its crystals hold it. Inside a domain a grown Drift Crystal lies idle, because the ground is held already, while Upfall Crystal pulls hardest there |
| **Pinstone** | End Stone that lay under a dragon for so long that it forgot how to move. The First keep away from it |
| **Fixed Star** | One of the sky's stars, which the First made fast so that something up there would keep still to be measured by. What is loose up there turns toward it. Starfall is what still comes down through the hole from time to time |
| **Purpur** | Popped chorus: the first thing the First built with that was heavy. It belongs wherever ground was once held and wherever the First who had learned it went afterwards, and it crumbles when the hold goes. Never in anything older than the egg |
| **Obsidian** | Ground that melted under dragons; later quarried for the Eyries' towers. The last pillar lies on its rollers because the dragon it was for had died |
| **The Void Altar** | On the highest roof of a city, where space is loosest: a thing can still be made a little more than it is there |
| **Trial Cores, Trial Vaults, Threshold Keys** | The people from below set them, in the First's old halls and wherever else they got to. What they were testing for is not written down |
| **The Hanging Waters** | The last of the dragons' lakes to come down. They closed over sunk islands, wells and all. What keeps them up is not known; some have a dry well at the bottom |
| **The Ribbons** | Ground drawn out thin when the holds on either side of it let go. The road on them was laid while it was held |
| **The fens** | A hold presses sour liquid up through low ground. When the dragon dies the pools sink back |
| **Experience** | What a life gives off, and what holding costs. A Hoard Crystal is some of it set in stone: spilled by a dragon, or drawn out of sculk |

### Who built what

Three hands, never blurred (materials and rooms: docs/23).

1. **The First.** Before the dragons: their own geometry, rooms that do not add up, End Stone Brick and Void Slate, never purpur (the Strayed Halls). On held ground: careful, square, purpur, then rougher and rougher.
2. **The dragons.** Round. They build nothing; they lie on it.
3. **The people from below.** Plain and practical, stone brick at home; in the End whatever was lying about, which is mostly the First's own End Stone Brick and purpur. Chains, Eyes, charts, spare parts. The Keepers are End Stone and chain, and some of that stone was a dead well's rim: the First look at one and know the stone.

"The people from below" is a name for this page only. In player-facing text they never name themselves; docs/23 calls them the Overworld's builders, always in full: "the builders" alone could mean the First.

### What vanilla gave us and what it now means

| Vanilla | Reading |
| --- | --- |
| Enderman sounds are reversed speech | The old language, degraded; the First speak the original |
| Endermen hate water, teleport, carry blocks | The first rain; what is left of the phase-walk; stone for the dragons |
| Endermen attack when looked at | Looking is how the First ask a name, and an Enderman has none |
| Endermen in the Overworld | A blink that went through the floor. A few are Peeled, since no dragon holds them there |
| The vanilla End's bare ground and black sky | The ground as it was before the dragons' country came down on it |
| The Ancient City frame, Echo Shards, the Recovery Compass | The First's door onward **[R]** (vanilla's to open); what a First leaves when it finally fades; made of such shards, it finds what somebody lost |
| Sculk takes up a death near it; the Warden is sculk | What is left of them goes on listening |
| Phantoms, insomnia, cats | Wyrm shadows bleeding through a thinned boundary; cats sense presences; in the End the shadows need no insomnia |
| Elytra on End Ships | The city builders raised Chorus Moths for their wings; the last cocoons opened with nobody left to take them |
| Chorus fruit teleports | A plant that grew up on loose ground. On held ground it goes where you mean it to |
| The dragon egg | The small end of a dragon: it holds ground, so on a Heart it brings a domain back |
| End crystals | A dragon's wells |
| End gateways | Replaced by the Eyrie's links |
| Silverfish in strongholds, and the pillagers this mod adds | What got in after they were shut; people who have seen the charts and want what is on them |
| The End Poem | Meant for a player's first passage through an Eyrie link after a kill. Not built: today it never plays |

### Left open on purpose

Don't answer these in the game, the book or a film. Leave the evidence and stop.

- Whether any of the First arrived, and where the great frames lead. Nothing in the mod's text names the Sift. The mod's own reading is that the frames point there **[R]**; if Mojang opens them to somewhere else, the page still holds.
- Where the first egg is now, and which of the great skeletons, if any, is the one that lay down round it.
- What the Warden is, why nothing answers the shriekers of the Hushed Shoals, and what cats see.
- What breathes in the Deep Breaches, and why Upfall Crystal pulls up.
- Who asked for the last irons, and where the iron came from.
- What the dragons' country was falling from, and what is above the sky.
- Who the people from below were. No name, no portrait.
- The Eye above the Lattice has no lore, here or anywhere, and gets a codename in the source so it cannot leak through a tooltip, an advancement or a changelog.

### The Sift

The lore is written so that Mojang's Sift (2027) confirms it rather than breaks it. Its story is about souls and a portal found deep underground, and its flora grows from red sculk. The mod never says whose sculk that is.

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
| End Remastered | Optional (Rowen 2026-12-23: "we will not take normal ender eyes. A random will be placed and they will require one"; checked with 6.3.0, alone and with End Remastered Expanded 1.1.2 and ProMax 1.0.5). With it, a Threshold Stronghold's 2x2 frame refuses Eyes of Ender. Random eyes of that mod stand in its sockets, no two alike, all but `stronghold.endRemasteredEmpty` (1), and the player adds any one of its eyes the frame doesn't hold yet. Refused eyes stay in the hand. The arrival room's frame, and a frame lit by a trip back, hold its eyes too. The main stronghold's portal is vanilla's frame, so it follows that mod's own rule (twelve different eyes); the block it swaps in still counts as the frame a trip back from the Eyrie finds. If its setting lets Eyes of Ender into frames, ours take them too. The guide's "Getting there" and the builders' book have a text for it. `compat/EndRemastered`; `-PwithEndRemastered[=pack]`, `runGameTestServer -PgameTestOnly=endremastered`, `runSmokeTest -PsmokeOnly="satellite stronghold"` |
| The Sift (vanilla, 2027) | Reserved hierarchy slot at Overworld tier, a tuning material and a pink sky colour, all empty until the Sift exists on the target version. The mod never alters the Ancient City's central frame |
| JADE | Shows the pickaxe requirement on portals and the Brewer's potion; Steeped End Stone shows the XP it holds of the 160 it needs, a Hoard Crystal what mining it gives and its battery charges left, a Shelf bud in a placed field whether it grows or waits for XP; the End Furnace is a furnace to it; no conflict |
| Entity Texture Features (and EMF) | Optional, client. A bundled pack (on by default with ETF, not offered without it; `scripts/etf-pack.py`) gives every creature random variants: pale, deep (darker, toward the End's dusk violet) and mottled (soft blotches), leaning on the biome a mob is first seen in where it lives in several (Shelf pale, Obsidian Wastes and Kelp Forest deep); Grazer coats and Tear Frog colours keep their hue (mottled and dusk only), bosses keep one look. Glow follows the variant: a GeckoLib glowmask varies in step with its body; other mobs get ETF `_e` emissive layers, which ETF draws only on vanilla models, so `compat/EtfGlowLayer` draws them on our GeckoLib mobs through ETF's API. Domain health can't steer a variant (ETF sees only client-side state). EMF with a model pack such as Fresh Animations: our Enderman poses go on after the pack's animation, through EMF's API (`compat/EmfPoses`); `-PwithEmf` for dev runs. JUnit `EtfPackCoverageTest` fails on a mob texture without variants. `-PwithEtf` for dev runs |
| 3D items (resource pack) | Bundled, off until the player picks "End Overhaul: 3D items" under Resource Packs. Gives every flat item of the mod, in each of its states, a 3D model in the inventory and in hand (`packs/endoverhaul3d`). Always up to date (Rowen, 2026-12-23): the build puts the current pack in the jar, and the `build` check fails when an item has no 3D model of its own. |
| Field Guide | Optional: a written entry for every End creature (lang `fieldguide.entity.endoverhaul.<id>.description`), with its End biomes, what it gives beyond its loot table, its variants (Grazer colours, Tear Frog colours, First roles) and alignment; the Amethyst Spyglass scans. Data only |
| Map Atlases | Optional: every portal a player sees (within `mapMarks.sightRange`, 24) gets its own icon on the maps of the atlas they carry, with its name (and where a satellite's gate leads) in the atlas's list: Rift Gate, chained Rift Gate, a satellite's gate to the Eyrie, Threshold Portal, Eyrie Portal, Cold Doorway and Void Well. The icon changes when a gate's chains fall and goes when a player looks and the portal is gone. The marks are Moonlight markers saved on the map (`data/endoverhaul/moonlight/map_marker/`), and a locked atlas is left alone. The Lattice and Dead Lattice aren't mapped, so a trip uses no empty maps. `-PwithMapAtlases` for dev runs |
| Antique Atlas 4 | Optional, a Fabric mod run through Sinytra Connector with Surveyor and Forgified Fabric API: the same seven portals as ink markers with the portal's colour (Surveyor landmarks, `textures/atlas/marker/portal/`), its own drawings for each End biome, with the deep layer as faint stipple under the islands (`atlas/biome/`), and markers for the First wells and Eyrie Spires found. Hidden structures get none. `scripts/map-icons.py` draws the art for both map mods; `scripts/tour.sh maps` shows it; for Antique Atlas put the four jars in `run-tour/mods` and pass `-PtourJvmArgs=-Dconnector.clean.path=<the rename_*_output.jar in ~/.gradle/caches/neoformruntime/intermediate_results>`, which Connector needs in a dev run |
| Quark | Paranoia complements the Wastes, do not duplicate; check Ender Watcher's niche before finalising Enderman changes; End Blossom present by default; Quark frogs are the Froglight source |
| Quark Oddities | Totem of Holding: no conflict now that the Tether is a normal item. Matrix Enchanting: altars and Void Enchantments go one above its ceiling |
| Aileron | Chain Post range tuned against its flight ceiling, not vanilla's; a ridden Void Drifter's glide leans towards an elytra's (docs/12) |
| Enderman Overhaul | Optional (2.0.3 for NeoForge 1.21.1; no compile dependency). Its End variants (`end_enderman`, `end_islands_enderman`) spawn by our biomes: more End Endermen in living Chorus Groves, no End Islands hunters round the First's wells or over the kelp sea (biome modifiers under `neoforge:mod_loaded`). Their natural spawns lean to living domains (config `endermen.endermanOverhaul.quietSpawnShare` kept where nothing lives). Its always-hostile End variants keep our stare rule inside living domains, and none of its Endermen turn on the First. Being Endermen, the stare threshold and the dragon head already apply to every variant |
| End's Phantasm | Optional (1.0.3; no compile dependency). It moves every player who enters the End to 1280 65 0 and builds every obsidian platform at vanilla's spawn point: with us a portal, a Phase or a Lattice trip still ends where it leads (config `keepArrivals`), and our landing platforms are our own. Dev runs `-PwithPhantasm`. |
| Alex's Mobs | Optional, and any of its three NeoForge 1.21.1 ports (Alex's Mobs Continued, the Unofficial Port, AlexsMobsNeo: one mod id, one set of ids; no compile dependency). Without us its End creatures would spawn in all ten of our surface biomes and its Farseer in our monster lists. Endergrades keep to the Chorus Grove, Duskcap Forest and Breath Fen; Cosmic Cod to the kelp sea, the Ribbons and the Inverted Shelf; Cosmaws to the kelp sea, the Ribbons and the Wastes; Spectres to the Wastes, the Ribbons and the Crystal Shelf; Enderiophages to the Duskcap Forest and the Obsidian Wastes; Farseers stay out (biome modifiers under `neoforge:mod_loaded`, tags `alexs_mobs/no_*`). Fewer come where nothing lives. Its Void Worm leaves the dragon alone, and none of its creatures hurt the First. A Mysterious Worm that falls in the open tear sea calls the Void Worm. The worm keeps to the islands' height as over vanilla's void (it took the sea floor for its ground, stayed under the islands and never saw the player), unless its prey is in the deep. Its Spectres, worm portals and Dimensional Carver trips take the islands for the ground, not a sky island. A Dimensional Carver opened in the End by a player who never slept leads to the world's spawn. A tamed Cosmaw catches an owner who falls towards open tears before they do. Its Void Portals don't move our dragons, Wyrms and Keepers. Its Transmutation Table refuses our hard-won items and its Mimicream can't copy a Dragonwing Elytra (item tags `alexs_mobs/not_transmuted`, `not_copied`). End Cities with its Mimicubes keep their Endermen. Its Chorus on a Stick takes the same two items as our Chorus Fruit on a Stick, so with it ours takes a second fruit. Config `alexsMobs`; dev runs `-PwithAlexsMobs=continued|unofficial|neo`. The bot plays the worm fight: `TOUR_GRADLE_ARGS=-PwithAlexsMobs scripts/play.sh voidworm`. |
| Metal Bundles | Any empty bundle, Leather to Netherite (as vanilla's does without the mod), crafts with an Echo Shard and a First fragment into the Ender Bundle, the recipe this doc first meant; filled bundles are refused so nothing inside is lost. Its click handling leaves the Ender Bundle alone |
| Spelunkery | Its chisel and blast miner spare the End's set pieces; its grindstone polishes Void Slate, wears End Stone into Worn End Stone and End Cobblestone (and its stairs and slab) smooth into End Stone; Steeped End Stone counts as End base stone; Hoard Crystal is left alone (its chisel takes it as Silk Touch would); salt burns Tear Cubes and Shellless; Breath Gel makes glowsticks. Nothing of it generates in the End |
| Farmer's Delight | Optional. End dishes (Grazer Stew and Driftberry Jelly from its Cooking Pot, Seared Grazer Flank, the Breath-Glazed Grazer feast) carry its Comfort and Nourishment; Grazer meat, Driftberries and Tendril Pods join its ingredient tags; chorus wood and Breathblooms go on its cutting board. Without it the dishes are crafted and give no Farmer's Delight effects |
| Scout | Navigation overlap review; the sky and the Drifting Eye are distinct enough to coexist |
| Supplementaries | Signposts label portal destinations; jars and pedestals may display First Liquid |
| Death and inventory mods | No priority rules needed; recall handles loss |
| Creature, biome, tech mods | Check overlap with the First, Drifters and Endermen variants; biome mods join the domain registry by tag; tech mods may answer the End's economic identity |
| Any mod adding elytra | Loot-table check in the compatibility pass |
| Dungeons and Taverns | Optional, the main mod and its ten standalone overhauls for NeoForge 1.21.1 (checked 2026-12-23; the main one is 4.4.4). Its End Castle, End Lighthouse and End Ship never place in our End, whether they come from the main mod or the standalone End Castle (overridden to no biomes; their advancements removed). Its Stronghold Overhaul redefines `minecraft:stronghold` as a jigsaw round its portal room and brings vanilla's rings back: our stronghold set loads after it, so its stronghold stands at every cluster's centre, in the middle of the satellites, its portal leads to that cluster's Eyrie and back, and its portal room holds the Rift Gate chest. With `tavernLibraryKey` on (off by default, since the first key comes from a dungeon) one chest on the top gallery of its great library holds a Threshold Key. Its pieces keep within 128 blocks of the centre and the nearest satellite stands 250 out, so by default the two never meet; Eyes of Ender still find the satellites. With YUNG's Better Strongholds installed too, YUNG's stands there. The first time one of its strongholds is laid out the server stalls for some seconds (its author warns of it). With its Ancient City Overhaul the First's small frame stands three blocks further along the hall's wall, clear of the loot chest it keeps there. The other overhauls (Pillager Outpost, Woodland Mansion, Swamp Hut, Ocean Monument, Jungle and Desert Temple, Nether Fortress) share no file with ours. Its shrines keep clear of the main strongholds but not of the Threshold Strongholds; where one of its Overworld structures overlaps one, ours is placed last (`top_layer_modification`) and carves its rooms and portal room through, so the stronghold always works. As data packs in a world folder, not mods, its files can still win over ours: the log says so when the strongholds are moved. Dev check: `runSmokeTest -PwithDnt=all` (`-PwithDnt` the main mod, `=stronghold` that one) |
| Sparse Structures | Optional. It changes every structure set's spacing and salt as the sets load (twice as rare by default), so End Cities and Ender Relays move and thin out. The terrain and biome rules keep clear of those spots, and the First's wells and Margins of End Cities, by the loaded sets' own numbers (`worldgen/StructureSpots`, read at server start), never by numbers written in code; the same goes for a data pack that moves them. What the lattice places (strongholds, Eyries, arrival rooms, wells, dungeons) stays as our config says. Dev check: `runSmokeTest -PwithSparse` |
| Crafting tables, furnaces and anvils | Optional (`compat/workstations`, Rowen 2026-12-23). Tested with More Crafting Tables, More Furnace Variants and More Chest Variants (LieOnLion), More Crafting Tables!, Every Compat, Sawmill, FastWorkbench, Visual Workbench, Iron Furnaces, Better Furnaces Reforged, FastFurnace, Easy Anvils, Easy Magic, Enchanting Infuser, Grind Enchantments, Anvil Never Too Expensive, Fixed Anvil Repair Cost and Apothic Enchanting. The table and chest variant mods narrow vanilla's recipes to oak, so Chorus Planks bring recipes of their own; with Every Compat (through Moonlight's wood list) chorus gets its own variant instead, and the Sawmill cuts it. An End Furnace turns into a plain furnace in the grid, the way into every furnace upgrade, smoker and blast furnace. Iron Furnaces' and Better Furnaces' first upgrades (tag `endoverhaul:furnace_upgrades`) also work on a placed End Furnace, as on a plain one (`FurnaceUpgrades`). Mending a Dragonwing Elytra keeps to Easy Anvils' prices, and to no limit where a mod lifts "Too Expensive". The End Furnace keeps its quicker cooking under FastFurnace. Test: `runGameTestServer -PgameTestOnly=workstations -PwithWorkstations=SET` (sets in build.gradle). |
| YUNG's Better Strongholds | Optional. It stops every vanilla stronghold, our main ones with them, and scatters its own. A bundled data pack (`resourcepacks/better_strongholds`, on whenever it is installed) puts its stronghold at every cluster's centre in place of vanilla's, in any Overworld biome, and shuts off its own spread, so each still leads to its Eyrie and back and holds the Rift Gate chest in its portal room. Eyes of Ender still find the Threshold Strongholds; `/locate structure betterstrongholds:stronghold` finds the main ones. Dev check: `runSmokeTest -PwithStrongholds` |
| Nullscape | Not supported: it replaces the whole End (Rowen 2026-12-22) |
| Veil | Optional, client (it comes inside Sable). It reads and rewrites every core shader, ours too, and gives up on a bare `return;` and drops the brackets of a `(a ? b : c)` inside a larger expression, so ours have neither (`ShaderSourceTest`) (checked in the pack, 2026-12-23, Veil 4.3.2) |
| C2ME (Concurrent Chunk Management Engine) | Optional (both sides: singleplayer generates on the client); a hard requirement of the pack. Our world gen runs on its parallel workers with every C2ME module at its default (parallel chunk system, density function compiler, threaded world gen, enforced safe world random access): it reads only the seed's lattice, STARTUP config and immutable snapshots (the domain registry's world-gen view), never a level, and its caches are concurrent or per thread. Nothing to configure for us. Dev check: `./gradlew runSmokeTest -PwithC2me` (build order, C2ME) |
| Distant Horizons | Optional, client. It takes the vanilla fog away by pushing its planes 4.2e14 blocks out, so nothing of ours may size a mesh or a loop by the shader fog: `client/FogReach` gives the planes to build to (2026-12-22: the Starveil crashed the game on entering the End). Checked with 3.4.1 in both generator modes, alone and with C2ME, by `scripts/dh-check.sh` (`-PwithDh`, `-PwithC2me`): a flight over fresh End, then leaving with the land half made. Its far land is drawn before ours into its own colour and depth, and only the colour reaches the frame, so the void sea, the storm deck, the Starveil and the Hanging Waters' sheen painted straight over it (a far island was cut off flat at y 0). `client/FarLand` now writes its depth into the frame's wherever nothing nearer was drawn, and `client/PackPass` draws our see-through effects after its last pass. It also throws every fog away, ours with it: under the deep layer the Void Tears stood out as a pale floor. `FarLand.fog` gives our own closing fogs back (deep layer, Starveil band, storm bank) and leaves its far view alone elsewhere. The sky layer's far islands are taken out of its picture while the player is under the Starveil. So are its far Void Tears, which stood as a pale floor over the void sea's shade, and the deep layer's fog bank covers its land out to the game's far plane (4 render distances). (Not under a shader pack, which draws the far land into buffers of its own.) `compat/dh/DistantHorizonsBridge` is the only class that names its API (compile only, looked up at runtime). Looks checked with the `distant-look` tour stops: `scripts/shader-check.sh none+dh`. Air (2026-12-22, Rowen: it "looks terrible in the end because of how fog and other things function"): it draws the far land crisp for hundreds of blocks and its own fog only at the rim, so in the End its fog is off and `far_air` lays ours over near and far land by true distance, into the very sky `abyss_sky` drew behind each pixel (`look.endSky.farAir*`); the void sea and the cloud ceiling thin out over the same distance (`FogReach`). Where a fog of ours closes in (a storm's, the Starveil's, a grove's or fen's haze), land lost in it goes into the sky that still shows over it (`far_air`, `Shut`) and lets the clouds behind it through (`lost_land.glsl`), or islands stood there as flat purple shapes (2026-12-23). It keeps 6 layers a spot by default and fills the air between more (thin End Stone columns up to the sky islands), so its Vertical Quality is raised to High in the End, for the session only (`look.endSky.farLayers`). It turns vanilla's Clouds setting Off at its start, which hid every storm: with it, Off counts as Fancy. It clears our request to keep the game's fog in every frame it draws, so that is asked again every frame. Look at it with the tour's `distant-shot` stops, in a world whose far land is already made (a fresh one has none). Under a shader pack with Distant Horizons the pack's own fog rules, and small far sky islands can show faintly from the ground. |
| Iris (and Sodium) | Optional, client. Looked up by reflection (`client/DeckMesh.shaderPackInUse`, Iris's `IrisApi.isShaderPackInUse`), so nothing needs it installed. With Iris but no shader pack nothing changes. With a pack, everything drawn with vanilla's programs inside the pack's pipeline goes through the pack's own gbuffers programs, lit by a lightmap and fogged by the pack's fog: the storm and breath deck, the void sea's shade and the dome's edge (see-through, unlit, drawn at the translucent stage) came out fogged into the pack's sky or washed pale. So under a pack they skip that stage and are drawn again at NeoForge's `AFTER_LEVEL`, which comes after Iris's final pass, onto the finished frame, against the world's depth (Iris draws into the main target's own depth texture), with the translucent stage's matrices and fog (`client/PackPass`, `shaderPackPostEffects` true): the deck and the void sea (and, not checked yet, the sheen on the deep layer's Hanging Waters, `client/WaterSheen`) look as without a pack (the dome's edge goes the same way but was not judged on its own in the shots). The void sea's shade then fades out with distance instead of into vanilla's dark fog, so its edge meets the pack's sky without a black rim. First-sight's violet grade and its gate lines draw at `AFTER_LEVEL` too, so they run as without a pack; with `shaderPackPostEffects` false the old fallback stands (fog tinted violet, `firstSight.fallbackFogTint` 0.6, a violet wash under the HUD, `firstSight.fallbackWash` 0.35; the deck drawn straight over the world inside the pipeline). Iris turns the Clouds option to Off for any pack with clouds of its own (`Options.getCloudsType`): the deck follows the player's own Clouds setting instead (it had vanished under every real pack for that alone). Checked 2026-12-19 under Xvfb (llvmpipe, OpenGL 4.5, 12 chunks, each pack at its default settings) with Iris 1.8.14-beta.1 and Sodium 0.8.13 and three real packs, Complementary Reimagined r5.10.1, BSL v10.1.9 and MakeUp Ultra Fast 9.6b (the `pk` tour stops plus breath, storm, sight, weather, rough and dome): End terrain, the deck from below, above, inside, outside and at its wall, First-sight's grade and lines, the GeckoLib glowmasks and eyes layers (Puffwisp, Seam Crawler, Tear Frog, Vaulter, Shellward, Chorus Crawler, Tear Cube, End Brewer, prey), the Void Mote's emissive body, the Hoard Crystal's glowing flecks, End Rods, Ember Fall and Mote Swarm motes, dragon breath, the End sky and the void sea all draw. Left to the pack by design: its own End sky, fog colour and fog distance (Complementary's End fog washes far terrain pale lavender; BSL's End is grey with shadows), bloom on bright particles (Swarm motes glow large under Complementary), MakeUp's teal night-vision tint. Not checked: Entity Texture Features' glow layer under a pack (it draws with the same eyes render type as the Vaulter's layer, which works), the Overworld sky's lattice lights under a pack, Oculus, real GPUs. `-PwithIris` puts Iris and Sodium in `runClient`/`runTourClient` only (refused with any other task); `TOUR_GRADLE_ARGS='-PwithIris -PtourHeap=3g' scripts/tour.sh pk,storm,sight`; a pack goes in `run-tour/shaderpacks/` (packs are never committed; `scripts/iris-test-pack` is a minimal one) and `run-tour/config/iris.properties` (`shaderPack=`, `enableShaders=true`). The sky under the Hanging Waters and the shoals was the pack's own (Complementary's bright purple aurora behind black rock): where our own fog closes round the player (deep layer, Starveil band, storm bank) `client/CloseFog` lays that fog over the pack's finished frame and sky, keeping bright motes. In the Hanging Waters only the colour of the pack's water changes, to the End's teal (`shaderPackWaterTint` 0.8). Sheets that lie on the tears or the water are drawn a hair nearer after a pack (`PackPass.lay`): its anti-aliasing shakes the depth. A pack whose whole sky flashes (Bliss's magenta lightning) no longer lights up the deep void: only what is brighter than its surroundings counts as a mote, and that hot pink light on near water and rock turns to the End's own colour there (`shaderPackDeepHush` 0.9, under Bliss alone). Many packs leave land without light wholly black, so in our deep fog they are told of a little night vision (`shaderPackDeepLight` 0.6, `mixin/IrisNightVisionMixin`, looked up by name). On the surface the pack keeps its sky. Under Sodium the sky islands are culled from below by `mixin/SodiumSkyCullMixin` (looked up by name, skipped when Sodium's class is not there). `scripts/shader-check.sh PACK.zip[+dh] ...` runs the tour once per pack, with or without Distant Horizons. Looked at 2026-12-22: Complementary Reimagined and Unbound r5.10.1, Bliss 2.1.2, Super Duper Vanilla, AstraLex 93, Miniature 2.19, Insanity 1.650, Mellow 3.5.1 (the last and Bliss keep the deep layer's unlit land near black whatever they are told), Nostalgia 5.1 (it draws the world smaller and scales the picture up, as Photon and Bliss can by a setting, but its depth stays small, so what we lay over it by depth sat askew: `client/PackScale` reads the scale from the pack's options and stretches the depth to match), BSL 10.1.10, Photon 1.4 (the End; its Overworld needs more shader memory than the test machine's software renderer has), MakeUp Ultra Fast 9.6b and Solas 3.10. Added light (`RenderType.eyes`) that hangs in the open air is painted over by a pack's sky, because it has no depth: the light in a Wyrm's jaws waits for `PackPass` instead (`client/MawLight`), and so does an Onlooker's beam, which vanilla draws as lightning: Complementary made a thick white dotted column of it. Any new light in the open air goes through `client/WaitingLight`, which also keeps the clouds' depth for that frame, so that they hide what is behind them. The shafts of light in the deep's water look about twice as strong over a pack's frame, so `look.airShafts.underPack` 0.6 takes them down. How strongly packs draw such light differs; `look.glow.packBoost` raises ours, and `look.glow.underBsl`, `underSolas` and `underBliss` take it down under the packs that made a Void Drifter one flat block of light. Packs have no program for the End portal's star field (`RenderType.endPortal`) and draw nothing there: draw it through `client/StarField`, which draws a picture of it (`scripts/void-stars.py`) under a pack (blink trap holes, Rift Gate windows; 2026-12-22). Photon lays `RenderType.eyes` over what is behind by its alpha where others add it, so a faint halo turned the Trial Core's crystals dark: under a pack `TrialModels.glow` puts the light's strength in its alpha, not its colour. `client/CloseFog` lays our fogs over a pack's frame only as far as they hide the sky too (the deep layer, a storm bank, the Starveil's band): laid over the land alone, a haze such as the Grove's or the Fen's stood the far trees as flat teal shapes before the pack's purple sky (Better Voxels on Rowen's desktop, 2026-12-23; tour `distant-spot`). Under a pack those hazes (the Duskcaps' mist too) are the pack's own air, and what we draw after it (sea shade, deep veil, clouds) goes by the plain fog there (`CloseFog.met`). Eyes under Void Tears count as closed in all round. Packs that trace every glowing block as a lamp of its own (Rethinking Voxels, Better Voxels) are slow where the End glows in sheets: without the 1,565 crying obsidian of one view of the Obsidian Wastes, Better Voxels went from 15 to 50 frames a second (Rowen's desktop, 2026-12-23). Under a pack with "voxel" in its name, in the End, fewer blocks are lamps (`client/SharedLamps`, `client/LampPick`, `mixin/SodiumSharedLampsMixin`, looked up by name). The blocks themselves look as before; the glow round them is a little weaker. Crying obsidian: for each section, the light every block of it would throw on the ground within 11 blocks is worked out, and blocks are picked one by one, always the one that gives most to ground that has lost most, until the next would add too little (`look.lamps.groundLight`; light on obsidian counts 3 in 100, `obsidianCounts`; a section's best one always shines). Those stay lamps; the others are told to the pack by a number it draws the same but doesn't trace, also where Iris looks the number up again for each side of a block. This mod's glowing blocks: a block and those round it that glow as brightly and open to the same side or touch share one lamp, which may also stand in the open place between them (berries on a Driftvine). Only a Tearspout's top, whose spray is too high for it, keeps its own. A Duskcap Forest's caps go one step further (`look.lamps.gatherCaps`), because sharing alone left about 4,000 lamps in one view: one lamp stands for up to seven of a cap's within 3 blocks that shine out of a common side, and is told as so much brighter (18 at most, `strongestCap`) that it lights the ground as they did together; the other caps are told a light of 5, under the 7 from which the packs trace. A block that is no lamp is a wall to these packs' light, though, while a lamp lets it through: caps as walls shut each other in (the ground under them a third darker, and slower too, since every ray creeps along them; Rowen's desktop, 2026-12-23). So each face of such a cap names the place before it as its block, which the packs take for the inside of a hull and leave out. That view has about 1,470 lamps now, and with nearly as few it went from 11.6 to 17.7 frames a second, 13.5 to 23.1 under the caps (Rowen's desktop; there one stood for up to ten, and at a light of 20 a few steps right beside a lamp stood out white), and the caps look the same, since these packs in their usual mode (`RP_MODE` 1, their own materials) draw a glowing block by its picture alone; in their other modes the caps only share. In the first view 1,449 crying obsidian in sight became about 600 lamps, and it went from 15 to 25 frames a second with every pool of light still there; a cluster of 204 Upfall Crystals became 52, and its view went from 23 to 33 frames a second (44 without the crystals; measured with 61). The land round a High Roost went from 2,842 lamps to 1,116 when Tearspouts and Driftvines joined in, the Breath Fen from 1,477 to 416 (tour `distant-lamps`, which counts them in every biome and structure: `client/LampCount`). `look.lamps.shared` 0 turns it off. |

#### Versions

The mod starts beside any version of an optional mod: none has a lowest version in `neoforge.mods.toml`, and support that can't work with the one installed is switched off with a line in the log (`compat/OptionalMod`). Needed are NeoForge 21.1.251 and GeckoLib 4.9.3, the versions of Rowen's modpack (1.2.15), or later.

Checked in that whole pack without a change to it (2026-12-23, 468 mods, client): it starts, makes a world, reaches the End and opens the saved world again. That is with Moonlight 3.6.8, Map Atlases 6.7.3 (portal icons work), Field Guide 1.18.0, Distant Horizons 3.3.2 and Veil 4.3.2. BetterTrims 3.2.8 crashes the pack's client on leaving a world (duplicate attribute `carmot_shield`), after the world is saved; it does so without this mod too.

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
| 32 | First well site, Void Well, Well Heart, First Liquid | 31 | Bottle from the cloud without draining the well |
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

Sound is where the End's tone lives, because the design allows almost no words. The rules: every zone has a sound you can recognise with your eyes closed, silence is a resource, and every creature has a voice of its own: nothing the mod adds may borrow a vanilla creature's sound (Rowen, 2026-12-22). Biomes and weather have their own too. Blocks and signature moments may still start from a vanilla sound. Every sound has a subtitle, as vanilla does.

### Zones

| Zone | Ambient bed | Music |
| --- | --- | --- |
| Active domain | Low breath wind, distant wingbeats, chain creak near posts; denser toward the Eyrie | The domain's own pieces (low strings, horns), mixed two to one into the biome's |
| The Roost | Storm rumble, lightning cracks on the pillars, crystal hum | As any living domain until you strike the dragon; then the fight's own two pieces, and one more when it dies |
| Cleared domain | The bed thins over days as the ecology dies; wind without breath | The biome's pieces alone. A withered Grove has its own, rare; a dead Breath Fen none |
| The Wastes | Near silence; an occasional far First call; void-tear lapping near the ocean | Sparse piano, bowed glass, long gaps |
| The sky biomes | Thin high wind; wings at the Roost, ringing at a Halo, Wyrms at the Cradle, hung skins filling and falling slack at the Moult, sighing air over the Shoals | Each sky biome its own, over a shared one of high strings and far cries |
| First well | Low resonance from the Well Heart, First voices nearby | The Margin's own, very rare |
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
| The First | Speech forward: the source of the Enderman's reversed voice. Limbs arriving before the body have their own soft whoosh | Made from code: one throat, two voices a fifth apart |
| Well Heart shriek | A muffled warden-like pulse | Sculk shrieker |
| Offering accepted / refused | A deep swallow / a soft surfacing splash | Bubble column, water |
| Goat horn in End air | Each variant plays longer and lower, with a void echo | Goat horns |
| Void-tear fall | A sudden muffle, then Overworld air rushing in | Underwater, wind |
| The End Poem | Not built. Meant to play on a player's first passage through an Eyrie link after a kill | Vanilla |

### Rules for mixing

- Nothing loud outside the Roost and the fight. The End should make players turn their volume up, not down.
- Ambient creatures fade in with their sounds and fade out the same way, in keeping with the ethereal rule.
- The Eye above the Lattice has no sound.
- A new sound sits beside vanilla's: its loudest tenth of a second matches the same kind of vanilla sound (`db` in `scripts/mob-sounds.py`).

### Built (2026-12-15 polish pass)

- Every creature has its own sound events and subtitles (`endoverhaul:entity.<mob>.*`; the sounds themselves were replaced on 2026-12-22, below): Tear Frog, Tear Cube (and its merge), the Lith (drift, dock, cast off, crack, crumble), Breath Grazer, Wyrm (shed, spit), Wyrm-shadow, The First (voice, arrival), Hollow, Peeled, Aberrant, Threshold Keeper, Void Mote (a faint chime), Shellless Shulker, End Brewer, Void Drifter (call, leap, splash), Chorus Crawler (chitter, phase hop), Seam Crawler (click, step, the drop onto prey).
- Rift Gate place, Tether recall (reel-in snap) and a Tether going dull have their own events.
- Goat horns in End air echo twice through the void, lower and quieter (`sound.hornEcho`).
- Chorus wood uses bamboo's hollow knock.
- Music: replaced on 2026-12-22, see "The End's music" below.
- Music disc "Lattice" (audit F, 2026-12-18): `endoverhaul:music_disc_lattice`, a rare disc playing the jukebox song `endoverhaul:lattice` ("End Overhaul - Lattice", 157 s, comparator 12). Synthesized (`scripts/music-synth.py <dir> lattice`: cold E-minor string pad, glass chimes, a low breath pulse), written mono so the jukebox places it in the world (`assets/endoverhaul/sounds/records/lattice.ogg`). Found in the Keeper dungeon vault (8%) and the Eyrie Vault (12%); in `#c:music_discs`. Texture: vanilla disc 13 recoloured (`scripts/audit-f-music-disc-texture.py`).

### Built (2026-12-16, T19)

- The overnight build's blocks have sound types of their own (`ModSounds.blockSet`, five events each; re-recorded on 2026-12-22, below): Void Slate (deepslate, lower), Chorus Loam, Scorched End Stone, Breath Gel Block, Lift Pad, Pith Joint, Driftvine, Mote Light, Brewer's Cage, Scale Pile, chorus litter, unstable chorus. The Ingestor has its own voice; the Chorus Crawler its own step.
- Each zone has a mood sound and a few ambient particles (the beds were replaced on 2026-12-22, below). The Enhanced Grove adds far dragon sounds and a crystal hum, played by the server (`sound/EyrieAmbience`).
- Weather: a storm bed with far rumbles, the Hush's muffled onset, Ember Fall's crackle, a Mote Swarm's chimes (`client/WeatherSounds`, `sound.weatherSounds`). Rock within 24 blocks overhead shuts out the embers and motes and leaves a fifth of a storm (`roofReach`, `stormUnderRoof`). A Starfall's stars sing lower and lower as they fall, thud and ring where they land, ring softly every few seconds while they lie (that is how to find one) and chime when taken (`weather.starfall.*`).
- The creatures of the overnight build have their own events and subtitles too: the Vaulter (ambient, step, leap, land, eat, refuse, and a rising chime as each spine nub lights), the Puffwisp (a sigh, a pulse, a pop), the Ingestor and the Chorus Crawler's step; the T22a sweep checks every registered sound has a subtitle and every subtitle a lang line.

### Built (2026-12-22): every creature has its own sounds

Rowen: "Everything needs custom effects." Until now every creature event was a re-pitched vanilla sound. All of them are now the mod's own, with no vanilla audio in them.

Rowen marked 28 of the first, fully synthesized set to redo ("do better"): the voices, the wet sounds and the glass sounded electronic. Those, and then (same day) all the others, are now built the way vanilla's are, from real recordings that are layered, re-pitched, bent and reversed. The recordings are public domain (CC0) and listed in `scripts/sound-sources/CREDITS.md`.

- `scripts/mob-sounds.py` holds one short recipe per event (length, takes, loudness, subtitle); `scripts/sound_samples.py` cuts and re-pitches the recordings and `scripts/sound_synth.py` mixes and filters them. `python3 scripts/mob-sounds.py [creature ...]` renders `assets/endoverhaul/sounds/entity/<creature>/<event><take>.ogg` and writes sounds.json and the subtitles. To change a sound, edit its recipe and rerun; never edit the ogg.
- Two to six takes per event, mono so they place in the world.
- **In time with the picture** ("making sure sounds and effects make sense", Rowen, 2026-12-22):
  - A blow's sound hits in its first hundredths of a second and is played on the tick the damage lands. Hurt sounds answer at once.
  - A charge-up (Keeper sweep, chain, raise and Glare, Shellward Glare, Seam Crawler and Chainbound wind-ups, Chime hum, Chorus swell) lands at a set time, and `sound/ChargeSounds.pitch` plays it faster or slower so that it lands with the blow whatever the wind-up is set to.
  - Each of the dragon's scripted attacks but the Grounding Chain (a rattle of chain) has its own call: a voice at the start that says which one comes, then a build-up that is fullest as it goes off (`ChargeSounds`). A new phase has a bigger roar, and five rising notes count down to the Last Breath.
  - A dragon's weight has its own two sounds (2026-12-23): a slam when a tail, foot or belly comes down, and a gouge for claws dragged through the ground, in place of vanilla's explosion and anvil.
  - Footsteps of the Keeper, Custodian, Peeled, First, Shellward and Ingestor, and the wingbeats of dragons and Wyrm-shadows, follow the model: `sound/MotionSounds` reads the legs and wings as drawn and sounds each as it comes down, in any clip at any speed; a glide is silent. For one behind you they go by ground covered and by the clock.
- What each family is made of:

| Family | Heard as |
| --- | --- |
| Crawlers | Dry chitin ticks and rasps. Chorus: woody and hollow, spores puffing. Seam: stone clicks, near silent before the pounce. Chime: thin glass. Chainbound: a rattling iron chain |
| The First, Hollow, Peeled, Aberrant | One throat, at four stages: soft backward vowels; breath with no voice; a raw mutter and scream; two voices out of step |
| Dragons and Wyrms | Deep chest growls. The Eyrie Sovereign is the largest, the Ragwing the same throat torn (higher, quicker, a rasp over all of it; `sound/DragonVoice` picks it), the Veilwing higher with storm wind in it, the Eyas a chirring small one, the Wyrm mostly hiss, the Elder Wyrm a slow rumble, the Wyrm-shadow only air |
| The Stilled | A slow, worn-out throat under iron and stone: breath let out, never drawn in until it is roused. Freed, the same throat starts on a tune |
| The Wick | A dove's throat over a small flame, with glass that sings when it is glad. It warns of an edge by striking its lamp twice like a bell |
| The Knucklebone | Dry legs ticking inside a hollow bone. Shut in, nothing; the others wake to its claw knocking twice on its own house |
| The Yoked | A cow's chest a storey deep, breathing through iron; bone creaks and baskets knock with every step. Freed, it lows with its mouth open for the first time |
| Threshold Keeper, Shellward, Custodian, Lith | Stone on stone. Chain for the Keeper, shell plates for the Shellward, a cracked bell for the Custodian |
| Tear Frog, Tear Cube, Void Drifter, Shellless Shulker | Wet: croaks, squish, long low calls, whimpers |
| End Brewer, Ingestor | Glass, bubbles and a cauldron's gulp |
| Skyray, Moonfish | Quick soft wingbeats; bubbles in glass |
| Rasp | Its tongue: a dry, quick scrape. Between, a gecko's chirps and clicks, and the snap of its fans opening |
| Skylance, Gloamfish | Wind singing over a taut sail; a slow gulp and a glassy hum that goes out |
| Tideray, Bellfish, Deepwisp, Reedlance | Ripples in a basin and sliding silt; slow burbles, one long gulp and a rush of bubbles; a stretching bell over a glass rim; creaking wood, a rush and a gulp |
| Breath Grazer, Puffwisp, Void Mote, Onlooker, Vaulter, prey | Hums, sighs, faint chimes, and small clicks, flutters and snuffles |

- Sounds that vanilla's own code plays through a creature built on a vanilla mob (Enderman teleport and stare, dragon flap, growl and fireball, phantom flap and bite, frog jump and tongue, golem damage) are swapped by small mixins (`mixin/*VoiceMixin`) and `sound/TearFrogVoice`. A vanilla Enderman, dragon, phantom or frog keeps its own.
- Still vanilla on purpose: blocks a creature handles (chains, cages, anvils), buckets and bottles, saddles and shears, the dragon's fireball blast, a tethered mob's recall (the ender pearl's sound), and the splashes and falls every vanilla mob shares.
- `SoundAssetsTest` fails if a creature event names a vanilla sound; `CreatureVoiceGameTests` listens as every creature calls, takes a blow and is killed, and checks the swapped sounds.

### Built (2026-12-22): creatures sound alive between their calls

Rowen: the calls are not bad, "they are just so dead between". So every creature now makes small sounds of its own as well, quieter than its calls and only heard close by (8 to 40 blocks, by its size).

| Kind | What it is | When |
| --- | --- | --- |
| `breath` | A breath out | As the drawn chest falls; quicker and louder after a run or a blow |
| `sleep` | The same asleep, a snore where it has the nose for it | In place of `breath` while it sleeps |
| `fidget` | An antenna, fang, frill, finger or fin stirs | With that twitch on the model, at that bone |
| `shift` | Coils, plates, feet or folded wings settle | As it comes to rest or turns about, and now and then |
| `murmur` | Its voice under its breath | Now and then; not in a fight, asleep, alert or just after a call |
| `greet` | A few notes of welcome | As its greeting clip lifts the head. The newest nine have one; the others greet with a murmur, or a small movement if they have no voice |

A creature's one-off moments are heard too: greeting, play, yawns, sniffs, a look up, grooming, a shake, a stretch and the
variants of its idle. `sound/ClipTable` picks the sound by the words in the clip's name, and `sound/ClipPeaks` finds the
clip's own strongest movements to time it by, so an animator who changes a clip has nothing to retime (`client/ClipSounds`).
A yawn goes by the jaw or lips. A quiet look about stays quiet, and so does a creature behind you: these sounds go with the picture. The dragons' and Wyrms' own habits come from `anim/motion` (`BodyMotion.begun`). Poses that go round
and attacks are left out. `PLAY_AUDIO=1 scripts/play.sh moments_<creature>` plays some of them one after the other; idle
variants come round by themselves.

- `sound/SmallTable` has a row per creature: which kinds it has, how often, how far they carry, and the bone that is its mouth. The Keeper, Custodian and Lith have no lungs or voice: only their stone moves. An alert creature holds still, so a herd that goes quiet has heard something.
- `client/SmallSounds` plays them, on the client only. The life layer says when a breath turns or a twitch starts; one behind you, with no picture to go by, keeps its own time.
- A herd is a few animals near you, never a wall of noise: only the seven nearest creatures make small sounds, three of a kind, each softer than the one before, and creatures of a kind call at least 8 ticks apart (one waits its turn, no call is lost). All of it is in the client config, `look.smallSounds`.
- Calls come from the mouth, not from between the feet, and the same take never plays twice running. Each creature's call has three to five more takes than before.
- Recipes are in `scripts/small_sounds.py` (`mob-sounds.py` renders them with the rest). `SoundAssetsTest` fails for a creature without them. They show no subtitle: they would fill the list and hide the calls that matter.
- To hear one in the game: `PLAY_AUDIO=1 scripts/play.sh mob_wyrm herd_scutter` stands beside it for half a minute and logs each sound.

### Built (2026-12-23): a long sound under the short ones

Rowen: "longer ambient sounds that get layered over others for some of these creatures". Until now only biomes, storms and the wind had sounds that go on; a creature was a string of short ones with silence between. 34 creatures now have a long one of their own (`entity.<creature>.bed`, 12 to 20 seconds, looped without a seam, two takes, stored at 22 kHz because the game keeps them whole in memory; a creature keeps its take and its pitch for life):

- **Dragons and Wyrms:** the furnace in a dragon's chest, the storm in a Veilwing's, the scales and the hum of a Wyrm. The Void Drifter's hollow hull and its water.
- **Stone, iron and crystal:** Threshold Keeper, Custodian, Lith, Chime Crawler, Onlooker, Void Mote, Storm Shardmole.
- **Pots, bellies and jelly:** Ingestor, End Brewer, Breath Grazer, Tear Cube.
- **Fliers and swimmers:** Skyray, Tideray, Moonfish, Bellfish, Puffwisp, Deepwisp, Chorus Moth. Theirs swells with their speed; a moth that sits is nearly silent.
- **Those that were people, or carry something:** the First, Hollow, both Peeled, Aberrant, Stilled, Wick, Yoked.

Small dry animals (Scutters, most Crawlers, Knucklebones, the Shardmole, the frog) have none on purpose: the quiet between their steps is what they sound like.

- **How it sits:** by the ear's own measure (A-weighted) a bed is at -36 to -55 dB, 5 to 12 dB under the same creature's small sounds. It swells as the creature gets going (only the First's murmur sinks when they walk), halves while it listens, gives way while it calls, and is softer asleep. It fades in and out over two seconds.
- **How many:** the five nearest creatures, two of a kind, the second softer. One that sounds already is preferred, so a herd doesn't swap about.
- **Where:** `sound/LongTable` (who, how far, how it follows their moving), `client/LongSounds` (plays it, client only), `scripts/long_sounds.py` (how each is made: grains of the recordings woven together, with a few small things now and then). Settings: `look.longSounds`.

### Built (2026-12-22): the deep layer's own sounds

`scripts/deep-sounds.py` makes them all (same tools as the creatures'), into `sounds/ambient/deep/`. Beds are 24 s and close on themselves.

- `ambient.deep.*`: a slow hollow breath and one low beating note; far off, a shoal settles, a drop falls, a pebble ticks down a keel.
- `ambient.hushed.*`: the same dark with a slow double pulse in the sculk; dry clicks run through it.
- `ambient.waters.*`: laps and bubbles; now and then the lake turns over.
- `ambient.bones.*` (Bone Shoals): wind over the open ends of hollow bones, breathy notes that come and go; a rib knocks on its neighbour. As the
  light passes, `creak`; then the skull's `inhale` and `breath`, heard far across the biome (`boneshoals/BoneBreath`).
- `block.bone_plume.shut` and `.open`, `block.marrow_bone.scoop` and `.fill`, `item.dragon_marrow.fed`.
- `block.tearspout.rush`, `block.tearspout.catch` and `block.hanging_waters.pour` are heard where they stand (`client/DeepSounds`, `deepWaterSoundReach`).

### Built (2026-12-22): every block has its own sounds

Every block the mod adds now breaks, steps, places, hits and falls with sounds made for it: 45 families, 4 breaks and 5 steps each, layered from public-domain recordings. No block plays a vanilla block's any more, and vanilla's own End Stone, End Stone Bricks and chorus plants have sets too, so the whole ground of the End sounds like one place.

| Family | Heard as |
| --- | --- |
| End Stone, its bricks | A dry, chalky knock and a little grit; the bricks tighter |
| Void Slate and its cuts | Heavier and colder; tiles the tightest |
| Scorched End Stone, Pinstone, crumbled purpur | Clinker; pins ticking; broken ceramic |
| Loam, Fen Silt, Fen Ash, mosses | Roots and earth; sucking mud; powder; damp and quiet |
| Shelf, gravity and Hoard Crystal, Stormglass, lattice glass | Ice and glass that ring in different keys; a hum; a heavy pane |
| Chorus wood, pith, litter, fronds, unstable chorus | Hollow, light, close to bamboo; dry leaves; wood holding itself together badly |
| Duskcap, Heartvein, Breathbloom, corals, gel, silk | Cork; flesh; a wet sigh; wet clicks living and dry ones bleached; slime; torn cloth |
| Chains, vaults, Rift Gate, Lift Pad, altars, well sculk | Iron; iron on stone; stone that rings when it moves; something damp that whispers |

- `scripts/block-sounds.py` makes them, one line a family. `registry/BlockSounds` says which block has which. Shelf Crystal buds play the crystal's, higher the younger they are.
- A block has one set of sounds wherever it stands, so End Stone and chorus built into an Overworld base sound like this too.
- The game test `everyBlockSoundsLikeTheEnd` fails for a block with a vanilla block's sounds; `SoundAssetsTest` checks the files. Loudness matches the vanilla block each stands closest to.

### Built (2026-12-22): gates, wells, altars, vaults and items have their own sounds

About 75 events for what things do, from the same recordings (`scripts/world-sounds.py`). They replace some 150 places that played an amethyst chime, a beacon, a sculk catalyst or a chorus teleport, so that a sound now means one thing:

| Heard | Means |
| --- | --- |
| Air drawn in backwards and a snap of cloth (`void.slip`) | Something slipped through the void: chorus fruit, tears, Void Phase, Blink, a hive's Crawlers, a tethered mount |
| Singing bowls | The First's work: Rift Gates, relays, the Respawn Anchor, thresholds. Low is waking, high is done |
| A bowl, a whisper and something wet | A well answers; without the bowl, it only stirs |
| A whisper drawn in, then a weight set down | The void binds to an item: Void and XP Altars, Void Enchantments |
| One clear glass note | A star answers: Star Lock, First-sight |
| A note that rises while stone ticks faster (`block.hazard.arm`) | A dungeon trap is about to go off. The same shape every time, so it can be learned, and pitched to end as the hit lands (`ModSounds.armPitch`) |
| Two low thuds and a growl (`block.trial_core.arrivals`) | A wave is on its way. Kept apart from the trap's warning |
| A heavy fall and a bowl that sinks (`block.trial_core.lead_down`) | The wave's leader is down, and the rest lose heart |
| Iron | Chains: they rattle, they snap, an anchor fires |

- Vanilla's sounds stay for vanilla's own acts: bottles, buckets, books, saddles, shears, eating, picking things up, and the End Furnace's fire (it is vanilla's furnace in End Stone).
- `SoundAssetsTest.nothingBorrowsAVanillaSound` fails if any event of the mod points at a vanilla sound.

### Built (2026-12-22): every biome has its own sound

Before this most biomes borrowed a re-pitched Nether loop or another zone's, and the caves were silent. Now each has a bed of its own (a 32 s stereo loop), its own far-off sounds, and a mood for standing too long in the dark (shared by neighbours: the caves have one, the sky one, the bare ground one). All of it, and the weather, is built from public-domain recordings of wind, water, ice, wood, stone, bowls and glass, slowed and layered: `scripts/world-sounds.py`, one short recipe an event.

| Biome | Bed | Far-off sounds |
| --- | --- | --- |
| End Wastes | Almost nothing: dry air | A few stones let go, sand moves, wind over a hole; a far First |
| Obsidian Wastes | Colder and lower, the glass humming | Black glass cracking as it cools |
| Ribbons | Wind with nothing in its way | It moans through the arches |
| First Margin | The well, felt more than heard | Voices under the stone, a ring that rises |
| Crystal Shelf | Crystal rubbed by the wind | Single notes |
| Chorus Grove | Something very large breathing, far off; fades with the life there | Limbs creak, stems knock, chains, wings |
| Void Kelp Forest | A slow swell, as if under water | Slow bubbles, fronds sliding |
| Duskcap Forest | Close, damp, still; fades with the life there | Spores puff, stalks lean, a drip |
| Breath Fen | Thick wet air, only while alive (`client/FenAmbience`) | Pools bubble where there is a pool |
| Inverted Shelf | Wind that runs backwards | Stones fall upward |
| Weeping Grotto | Water finding its way through rock | Drips, a trickle |
| Crystal Hollow | A closed room ringing on | A chime |
| Lantern Hollow | Small wings everywhere | A flutter close by, a glass note |
| Heart Hollow | Low and alive, under the Heart's beat | The hollow settles |
| Deep Breach | The draught out of the deep | It breathes; stones go down |
| High Roost, Halo, Wyrm Cradle, Moult, Starward Shoals | Hard high wind; still air ringing; wind softened by nests; wind over hung skins; air rolling in like slow surf | Thunder and gusts; bells; twigs and feathers; a sheet filling, the draught down the hollow hide; sighs |

- **The music comes first.** While music plays, a bed drops to `sound.bedUnderMusic` of its volume over `sound.bedEaseSeconds`, and comes back after it (`client/AmbientBeds`). The Hush shuts beds off, as before.
- Levels: a bed carries about as far as a Nether biome's (-54 to -57 dB, A-weighted; the Wastes -60, a storm -47).
- `SoundAssetsTest` fails if an ambient or weather event names a vanilla sound, if two biomes share a bed, or if a biome has none.

### Built (2026-12-22): the End's music

Rowen: "make a ton of ambient and biome dependent end music or maybe item/mob dependent with some looseness to it", and then: "in some cases a bit more end a bit more alone". 37 pieces of about three minutes and 21 short phrases.

- **One idea in all of it**: five notes, the First's call (1 5 4 2 1). Slow piano in the Wastes, upside down on the Inverted Shelf, on glass over the Crystal Shelf, horns where a dragon lives.
- **Some are nearly empty.** The `alone_*` and `hushed_*` pieces are a few notes, a great deal of hall and long waits. The barren biomes (Wastes, Ribbons, Obsidian Wastes, Margin, the deep) draw on them; living ones rarely do.
- **Loose, not fixed.** Every biome has a mood, every mood a weighted list of pieces, several shared with its neighbours. Chance picks, never one of the last three while another is left (`noRepeat`), and never the same piece twice running. A living domain blends its own pieces in (`domainShare`). Leave a biome and its piece plays on for 45 s, then fades. The Margin, the withered Grove and the Hushed Shoals wait longer between pieces.
- **Fights.** Two pieces for the dragon and one for the Threshold Keeper, wherever its hall is; as the boss bar, only for players who struck it. When the dragon dies its fight fades and After the Fall begins (`afterDelay`): one cello finishing the call.
- **Phrases.** Now and then a creature within 32 blocks, or what you hold or glide on, brings in a phrase of about 15 s. Phrases are written on the white notes, and the game shifts each one into the key of the piece that is playing, which steps back under it.
- Silent on purpose: the Lattice, the Dead Lattice, the Hush, a dead Breath Fen. `sound.endMusic` off gives vanilla's End music. Numbers: `sound.music` in the config.
- **Code**: `client/EndMusic` (when), `sound/MusicPicker` (which, pure), `client/EndTrack` (fades), `assets/endoverhaul/music.json` (moods, keys, phrases). A resource pack can replace any `sounds/music/*.ogg`, or music.json itself.
- **To change or add a piece**: edit `scripts/music/tracks.py`, run it with the piece's name, then with `--catalogue`, which rewrites music.json and the `music.end.*` entries of sounds.json. Never edit those by hand. `MusicTest` and the game test `theMusicBookNamesRealThings` check them. `scripts/tour.sh music` walks through it in game.
- **Instruments** are recordings, all CC0 (public domain): VSCO 2 Community Edition by Versilian Studios, and Glass and Kalimba from the FreePats project. `scripts/music/fetch.py` downloads them.

## The Sift

The Sift is Mojang's fourth dimension, shown at Minecraft Live on 2026-09-26, playable in Minecraft Dungeons II and due in Java and Bedrock in 2027. What is known: a pastel, pink look; "shifting tides" that affect players; hazardous blocks; friendly and hostile mobs; biomes including Singer's Meadow, where flora grows from red sculk, and Carapace. Dungeons II tells of souls, rifts between dimensions and a portal found deep underground. Mojang has not said how it is entered in Minecraft.

The mod uses the Sift five ways.

1. The lore points at it without naming it. The End was the First's home; the Ancient City frames were their door onward. The Sift's red sculk can be read as what is left of the First, changed by souls (the mod never says whose sculk it is). See [Lore](#lore).
2. The mod never touches the Ancient City's central frame. Its Dead Lattice portals sit in a side frame beside it, and they are built last, after Mojang shows its hand.
3. The hierarchy reserves a slot. The Sift sits at Overworld tier, 1:1, with its own tuning material and a pink sky colour, all filled in once it exists on the target version.
4. The breath tide borrows the idea of tides as a dimension rule: the domain cloud rises and falls with the moon. See [Dragon domains](#dragon-domains).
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
| End Remastered | Supported since 2026-12-23 (was: not supported): with it the 2x2 frames take its eyes, not Eyes of Ender (docs/14) |
| Well Heart retaliation | A warden-like shriek: Darkness, the attacker phased about 32 blocks away, the village's First gone for a day; no damage |
| Offering responses | A fixed table of usual and occasional responses, shifted by horn, time and draining; non-energy items float back |
| Dragonwing Elytra numbers | 864 durability, 4× drain in an active domain, membrane repairs 50%, a scale 25% |
| Dragon Scale upgrade | Anchored: items cannot be lost to the void or void tears; no combat stats. Since 2026-12-23 one of seven enhancements (docs/24) |
| Eyrie Vault loot | Always a Rift Gate pair and a Drifting Ender Eye, plus two rolls from Void Enchantments, the trim template and scales |
| Destabilised timers | Grazers 5 minutes, Wyrms 1 day, coral 2 days, shulkers 7 days, cities 10 days (in-game), all computed from the clear tick |
| Spatial Anchoring extended tier | Dropped |
| Dead pocket contents and Ancient City placement | A small set of fixed cold First rooms; a side frame beside vanilla's central frame, never inside it; built last |
| Void Shard to Prismarine | The Void Shard is cut |
| End Respawn Anchor recipe | Recovery Compass, four Echo Shards, four Crying Obsidian (the Creaking Heart is not in 1.21.1) |
| Large chorus trees | Worldgen-seeded in Chorus Groves; the reinstated Chorus Crawler does not plant them |
| Gravity biomes | Bounded field volumes saved with the island group; still deferred past 1.0 |
| Sound design | See [Sound and music](#sound-and-music) |
| Naming | Rift Gate (Anchor and Tether halves), Lattice Gate (cut 2026-12-19), the Dead Lattice; Still Reaches cut |
| Proposed mechanics (heal-spill XP, breath storm, post replanting, Threshold Keeper) | All accepted |
| Crystal tempering | Cut on 2026-12-15: bad to play; Void Enchantments and Overcharge cover it |
| The maybes (First-sight, a young First, the Vaulter, an End ore, the Custodian, the Onlooker) | Settled on 2026-12-15; see [The maybes, reworked](#the-maybes-reworked) |
| Dragon entity | The vanilla dragon is cut; each cluster has a new dragon entity on the vanilla model |
| Items and text | Mod items may carry a one-line tooltip saying what they do; nothing the mod adds ever opens a screen |
| Existing worlds | Out of scope; new worlds only |
| Teaching without text | Ruin murals, item tooltips and advancements |
| Public servers | Private and public presets (see [Naming and compatibility](#naming-and-compatibility)) |
| Performance | A budget per system (see [Scale and geometry](#dimensional-scale-and-geometry)) |
| Art | Vanilla-derived until M3, original art per milestone after |
| The Sift | See [The Sift](#the-sift) |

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
| The Onlooker | Built (2026-12-19), rebuilt (2026-12-23) | Makes Hoard Crystals out of the XP in sculk, guards them with a beam, and covers your death |
| The Elder Wyrm | Unchanged, built (2026-12-18) | As the ecosystem writeup proposed: a rare ridable Wyrm for slow vertical flight in living domains. See below |
| The Inverted Shelf | Built (1.0.0) | Mocked up three ways, the hanging range picked and built ([Biomes](#biomes)) |

### Cut: crystal tempering

The idea was a cradle on each pillar top: put an item in it, hurt the dragon, and the healing beam raises one enchantment a level above max while the crystal shatters. Rowen: the idea is interesting, but as gameplay it would be bad. It asks a player to park their best item on top of a pillar in the middle of a fight and then hurt a dragon on purpose, and it rewards them with something the plan already hands out twice.

Nothing takes its place, because nothing needs to:

- One level above max comes from Void Enchantments and the city altars ([End Cities, loot and storage](#end-cities-loot-and-storage)).
- Repeatable power past max comes from Overcharge at spent Void Altars.
- Crystals still heal the dragon, and each heal still spills XP around its pillar ([The dragon](#the-dragon)). That is the living dragon's crystal service on its own.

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
- **As built (2026-12-18):** `Peeled.stepIn` supercharges the well and tells its Heart a First is coming (`WellHeartBlockEntity.peeledSteppedIn`). `peeled.stepOutTicks` (60) later the First rises out of a free well block (else open ground beside the well) with the First's arrival animation and the well's portal sound and light, is given the village's next role with the Elder chance set to nothing, and joins through the same `join` a restored Hollow uses: counted in the village's number, kept as a member, never despawned. The ceiling counts the village's number, its living members and any First still to step out; it is checked when the Peeled steps in and again when the First steps out. A First still to come is saved with the Heart; if the well's chunk loads before its First do, it waits for them rather than taking the village for empty. A village that has gone quiet or lost all its First takes no Peeled, as before. Game tests: `PeeledGameTests` (a First steps out and joins, never Elder, the cap, an empty village).

### The Peeled beyond the Wastes, and their stare (2026-12-18, Rowen)

- **Overworld:** a natural Overworld Enderman spawn is a Peeled instead `peeled.overworldChance` of the time (0.02; Rowen asked for 1-3%). It takes the Enderman's spot, despawns like one, and can be leashed home to a First well like any Peeled. Spawners, eggs and commands are never swapped.
- **Dragon domains:** the Peeled used to be kept out of every active domain. Now a roll that lands inside one spawns a Peeled at `peeled.domainSpawnChance` (0.02 a roll, against 0.12 in the Wastes since combat audit 2), on any ground there. The well distance and alone radius still hold.
- **The stare:** a glance still does nothing. Hold its eyes for `peeled.stareTicks` (3 s, tracked with the Enderman stare in `EndermanCalm`) and it stops, turns its head on you with a low mutter and holds the look for `peeled.lookBackTicks` (1.5 s), then attacks. Looking away during the look back is too late. A carved pumpkin or a dragon head hides the gaze; a leashed Peeled pays stares no mind.

### The Vaulter (leaping mount)

_Sphere 2 · Passive, tameable · Built (2026-12-16)_

Rowen cut the first Vaulter for its look: it was a gaunt deer, and a deer is an Overworld animal with the colours changed. The job was good. This version keeps the job and starts the body again from things only the End has.

Eight bodies were sketched on 2026-12-16 ([first sheet](../research/maybes-2026-12-16/vaulter-concepts-sheet.png), [second sheet](../research/maybes-2026-12-16/vaulter-concepts-sheet-2.png)). Rowen turned down every one that stood on thin Enderman legs, the tripod first written up here included, and from the second sheet said "Maybe F": the Looper. That is the body below. It is a lean, not a final pick.

**Look.** A fat chorus inchworm about five blocks long and most of a block thick. Its body is a row of husk segments in two alternating chorus violets, thickest in the middle. No legs to speak of: a few stubby dark prolegs under the first two and last two segments, and nothing in between. The front end is blunt: a dark face under a husk hood, with two violet slit eyes, small mandibles and two short feelers. A small pale nub like the tip of an end rod sits on every other segment along its spine, dark at rest. A broad pale plate on the middle segment is where the rider sits. No saddle.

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
| Endermen, Aberrants | Cannot teleport in, out or away, nor dodge an arrow (docs/09, Potion of Pinning). They still walk in |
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

**The First want nothing to do with it.** Being held too hard is what set them. Pinstone thrown into a Void Well is a recoil offering (it joins `#endoverhaul:first_recoil_offerings`). A First will not walk within a Pinstone field, and one caught inside stops flickering and leaves by the shortest way. Nothing punishes the player for it beyond the First staying away, so a village can be walled out by accident and fixed by moving a block.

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

**What it is.** When the dragons came, the First who lived inside a domain were held too hard, slowly, until they set and were Endermen. A few would not leave the cities they had just built, and those set harder still: a Custodian is a First that its city closed over. When the city goes, so does what held it, and it walks out already half loose, a Peeled. Until then it is still doing the last thing it meant to do, which is keeping the vault.

**Look.** A First's frame, tall and too long in the limb, gone rigid. Purpur-coloured plates have grown over it the way coral grows over a wreck, and its joints are sealed with the same pale mortar as the city walls. Its head is tipped to one side and fixed there. One forearm has thickened into a slab like a purpur pillar. Violet light leaks from between the plates just before it moves. It still reaches the way the First do, limbs first, but where a First's body follows softly, the Custodian's arrives with a crack.

**Where.** One in each Domain End City, in the tallest tower. It is a creature, so it does not stand at the vault: it walks the tower's upper floors on a slow round, stops at the top vault, stops at the windows, and puts fallen purpur back (a small animation, nothing is really placed). Shulkers do not fire on it. Endermen in the city keep off its floor. It is saved with the city and never fades.

**Temper.** It ignores a player in the streets and the lower floors. It turns hostile when one comes onto its floors or opens anything in its tower, and it will not follow anyone out of the city. It cannot be worn down from somewhere it will not go: while whoever is hurting it is off its floors or out of its reach, its plates stay shut and it heals what it loses.

**How it fights: one rule.** Keep your eyes on it and it is slow and armoured. Look away and it is on you, and open.

- **Watched** (a player's crosshair on it, within 32 blocks): it walks, slowly. Its plates are shut and it takes 30% damage. Its slab is raised overhead for `swingWindup` 16 ticks, trembling, its seams lighting up and grit running off it, then hits hard at arm's length and throws you back (step out of reach and it hits nothing), and that is all it can do.
- **Unwatched** (you turn, or put a wall between you): it blinks. Its limbs arrive beside you first, then the body. For one and a half seconds after it lands its plates stand open with the violet showing, and it takes full damage. Then they shut and it swings.
- So the brave way to fight it is to look away on purpose, turn back as it lands, hit it while it is open, and step out of its reach. The careful way is to never look away and wear it down through the plates. The Enderman taught every player not to look. This teaches the opposite, in the building the Endermen's own people built.
- **Pinning and Pinstone:** a Pinned Custodian cannot blink, and neither can one standing in a Pinstone field. It is reduced to the slow walk, and its plates never open. Safer, and three times as long.
- **Two players:** only the gaze of the player it is after holds it shut (audit 2026-12-19; before, anyone's did, so a group almost never opened it). So one player turns away to bait the blink while the other strikes its open plates. Its health grows with each player who fights it, as the Keeper's and the dragons' do.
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
- **Watched:** its target's look ray hits its box within `watchRange` (32) with nothing between (other players' gaze does not count; `anyWatcherShuts` (false) restores any player's; with no target, anyone's gaze stills it on its round). Then it walks at `watchedSpeed` (0.35 of its `speed`, 0.28), takes `shutDamage` (0.3), and never blinks.
- **Unwatched:** after `blinkCooldownTicks` (60) and with its target more than `blinkMinDistance` (3.5) away, its plates glow for `blinkWindupTicks` (8), then it blinks to a free, floored spot beside the target on its floors (never into a Pinstone field). Looked at during the wind-up, it stays put. It stands open for `openTicks` (30, the 1.5 s) taking full damage, then shuts and swings if in `reach` (3): `attackDamage` (11), `knockback` (1.4), one swing per `attackCooldownTicks` (30).
- **Pinned or in a Pinstone field:** no wind-up, no blink, plates never open; it walks at the watched speed.
- **Healing:** while its attacker is off its floors, or has no path to within reach (checked every `reachCheckTicks`, 20), it heals `healPerSecond` (4) and keeps its plates shut.
- **Co-op (audit 2026-12-19):** when it turns on someone it counts every player on its floors (plus `leashMargin`), and anyone who hurts it after; its max health is multiplied by `1 + healthPerFighter (0.5) × (n − 1)`, n at most `maxFighters` (4), keeping its share of health. The count starts afresh once it is whole again with nobody to keep.
- **Peaceful:** it keeps its round and turns on nobody (nor does opening its tower anger it).
- **Neighbours:** Shulker bullets do not hurt it. Every `checkTicks` (20) an Enderman on its floors (not a Peeled) is sent away by a random teleport. 80 `health`, `xp` 40, an empty loot table.
- **The vault:** a top vault with a bound Custodian ignores the guards near it and reads `CustodianRecord` (saved data, the UUIDs of every Custodian killed), so it opens for each player once that Custodian is dead and never for luring it away. Its sealed message says so.
- **Loosening:** it finds its domain from its home (`EndCities.domainKey`, the nearest cluster's cell, as the city's own decay does). Once that domain is slain or abandoned, its plates fall one by one over the city's decay days (`city.decayDays`), shins first and head last, and at the end it becomes a Peeled that stays (persistent). The top vault cracks with the city as before.
- **Look:** the First's body recoloured dark and grey, purpur plates with violet cores and dark rims, End Stone mortar on the joints, a forearm slab, the head tipped and fixed; its bone mask gone to aged stone (a weathered dark purpur-grey, pitted, a faint violet seam glowing down its face); the cores glow. Life layer: neck only, plate twitches. Sounds reuse the First, basalt, the Enderman's teleport, the vault, the iron golem and the shulker, pitched down. Spawn egg, tooltip, info page, Field Guide entry, ETF variants.
- Game tests: `CustodianGameTests` (watched: slow, armoured, never blinks; unwatched: blinks beside you and stands open; Pinned never blinks; the top vault opens on its death, not its absence, and opening a chest in its tower angers it; domain death sheds its plates and makes a Peeled; a Domain City top vault is placed with its Custodian and a decaying one gets none). Audit 2026-12-19: a friend's gaze does not hold it shut and two fighters give it 1.5× health; on Peaceful it turns on nobody. JUnit: `CustodianRulesTest` (also the gaze rule and the co-op multiplier). The smoke test checks any living city's top vault for its Custodian (none of the smoke seeds tried had a fat tower near spawn).

### The Onlooker (seen often, and worth finding)

_Sphere 1 · Neutral · Built (2026-12-19), rebuilt (2026-12-23)_

The Onlooker of 2026-12-19 was an XP bank: hold its gaze to pay levels in, hold it again to draw them out. Rowen, 2026-12-23: "in practice, I don't think it works that well". Their own idea replaced it: the Onlookers work with the First, sweep down into the sculk, draw the XP out and make the crystals. Three versions were filmed and Rowen picked the third, the makers with a beam. The bank, its shared ledger and the gaze are gone.

**Look.** Unchanged: one eye about two blocks across, a violet iris, a pupil that is a hole into the void, no body, a trail of fading lines behind it, a lid that never closes. Full of XP it glows green and sheds green motes.

**1. They make Hoard Crystals.** Every First's well has a crystal bed 9 to 40 blocks off, on its own ground or an islet beside it, with a few eyes over it (`onlooker.makers`, 3). Now and then all of them go down to the sculk by the well and draw the XP out. Then a First walks over and bends to a stone, and the fullest eye pours into it until it sets into a Hoard Crystal. A bed holds up to seven (`bedMost`); mine some and they make more.

**2. The sculk stays.** Rowen, 2026-12-23: "Make sure they don't destroy the entire fucking biome though of skulk". Feeding never changes a block. A spot that was drawn on has nothing to give for half a day (`sculkRecoverTicks`) and then recovers. A game test keeps twenty hungry eyes over one field for four days and counts every block of it.

**3. They guard what they made.** Start on a crystal of a bed and the eyes that see you stare. Mine it and their pupils close, dust runs up into them, and after a second and a half they fire. The same goes for hitting one: it blinks away, and it and the others that saw it turn on you. The beam pulls levels out of you, one each half second, and only hurts someone who has none left. Ways round it: go in while they are down at the sculk (they see nothing then), keep rock between you and them, raise a shield, run (the beam starts a step behind you and a sprint outruns it), or take the levels' loss and mine the stone they went into. Crystals in rock are nobody's.

**4. Nothing they take is lost.** What a beam pulls out goes into one stone in the bed (or by you, for a wild one). With no ground near, the eye carries it, as much as it can hold, and stays in the world until it is killed or gives it to a crystal; full, it only hurts. Die in the sight of any Onlooker (48 blocks, clear line) and your whole bar is set into a stone where you fell; the respawn message says where. Such a stone glows brighter than any other steeped stone, with green motes rising off it, never sets, takes no more, and gives back every point to whoever breaks it. It is a block, so anyone can take it.

**5. A full one leads you to a well.** The wild ones over the Wastes sweep down on sculk they pass, and some drift in full already. A full one makes for the nearest well within 1,500 blocks, slowly enough to follow when somebody does, and joins its bed if there is room.

**Still true.**
- **It warns you.** An Onlooker watching you looks at you. When something hostile comes within 16 blocks of you, it looks at that instead.
- **Endermen** it sees turn and walk away.
- **Stray XP:** orbs that fall in its view with no player within 8 blocks drift up into it. Hit it and it blinks 16 blocks away and spills a quarter; kill it and the rest pours out. That is all it drops.
- **It shadows a Hollow** when one is in range, ahead of watching any player (not one with a bed, or on its way to a well).

**As built.** `onlooker/Onlooker` (the creature, its fight and its work), `onlooker/CrystalBeds` (the beds, kept per well in the End's saved data `endoverhaul_crystal_beds` and driven once a second by the well's Heart while a player is within `bedWakeRange`), `onlooker/KeptXp` (the stones that keep a player's XP: Steeped End Stone at stage 4), `onlooker/XpMath` and `onlooker/BeamMath` (pure, unit tested), `onlooker/OnlookerSpawner` and `config/OnlookerConfig` (every number).
- **A bed** is laid out the first time a player comes near its well, on open End Stone, with `bedStart` (3) crystals in it. Its rounds: `bedWatchTicks` (2,400) over the bed, at most `bedFeedTicks` (700) at the sculk within `feedRange` (24) of the well, then the filling. An eye draws `sculkXp` (20) from a block in `feedTicks` (40) and is full at `fullXp` (160), as much as one crystal takes. An eye of a bed is saved with the world and never despawns; one that is killed is replaced after `makerReturnTicks` (a day).
- **The beam:** `beamAimTicks` (30), `beamTicks` (40), `beamRestTicks` (50), reach `beamRange` (36), moving `beamStep` (0.19) blocks a tick from where its target stood twelve ticks before. It takes the bar's part-level first, then a level a hit. An eye gives up `angerTicks` (120) after it last saw its target. Creative players, spectators and peaceful worlds are left alone. With `mobGriefing` off they make no new crystals; a stone for a player's XP is still set, or it would be lost. Break the Heart of a well and its bed is given up.
- **Points are exact.** They leave the bar and enter the stone in the same tick. The death cover runs last and does nothing if another mod has already lowered or cancelled the drop (a grave, a soulbound bar) or with keepInventory; a Sculk Catalyst does not get the XP either; over the void it uses the ground under the eye, and with no ground at all vanilla's drop stands.
- **Where:** the Wastes biomes as before, never in an active domain; and low over the sculk of the Hushed Shoals in the deep layer. Wild ones keep `wellDistance` (96) from a well unless they are on their way to it. They are ethereal and not saved.
- **Model:** `scripts/models/onlooker.py` and `onlooker_anims.py`: idles, watch, warn, aim, beam, draw, pay (pouring), drift, hurt, blink, death. The beam is drawn by `client/OnlookerRenderer`. Tour: `scripts/tour.sh onlooker` (its last stops are a bed: watched, feeding, filling, firing).
- Game tests: `OnlookerGameTests`.

### The Elder Wyrm (built 2026-12-18) and the Inverted Shelf (built)

- **The Inverted Shelf** was mocked up three ways and built in 1.0.0 as a hanging range of spires and shelves under big islands ([Biomes](#biomes)); the gravity flip was dropped for a visual inversion.

#### The Elder Wyrm

Rowen (2026-12-18): build the maybes. Built as the ecosystem writeup proposed it, a rare ridable Wyrm for slow vertical flight inside a living domain. It is the live-dragon path's mount, the counterpart of the Dragonwing Elytra (the kill path). The Vaulter does not overlap it; the mount table above shows why.

**Where.** High over the heart of old living domains: the domain must have stood alive `elderWyrm.oldDomainDays` (10) days since the world began or its resummon, and the spot's life must reach `minLife` (0.7). One at a time near a player (`spawnCap` 1), a `spawnChance` (0.15) try every `spawnInterval` (2400) ticks. Never in a slain domain, the Wastes or the Roost, never over the void. Wild ones are ethereal like Wyrms; one that has been ridden or tamed is kept.

**Flight.** It flies only where the breath holds it up: a living domain or a placed Heart's zone (the Grazers' rule). Anywhere else it sinks no faster than `landSpeed` (0.25 blocks a tick; at least 0.05, or the server reads a ridden one as floating), lands and slithers on the ground, and will not take off; neither it nor its rider takes fall damage. A rider who gets off in the air gets `dismountSlowFallTicks` (200) of Slow Falling. Ridden and steered, forward flies where the rider looks (pitch and all) at `flySpeed` (0.2 blocks a tick, 4 a second), a sidestep at half that, jump climbs straight up at `riseSpeed` (0.3); it eases toward the wanted speed (`flyEase` 0.12) and, let go, eases to a hover. It turns at most `turnDegrees` (8) a tick. Slow on purpose: heights, not distance. The rider's third-person camera stands `riderCameraDistance` (9) blocks back so the long body is in view.

**The breath's edge (audit 2026-12-19, `elderWyrmSafety`).** Steered (or left) out past the breath's edge with nothing solid within `edgeDrop` (24) blocks under it, it does not sink into the void: it keeps its flight and turns back to the last place the breath held it, at `edgeReturnSpeed` (0.5) of its fly speed, whatever its rider steers, and its rider reads "The breath thins here" on the action bar (every `messageTicks`, 40). Still without breath after `edgeGraceTicks` (100) (the domain died, the Heart was taken) it makes for the last ground it flew over instead, and settles once there is ground under it. Told to rest in the breath over the void, it goes down onto that last ground too. Over ground past the edge it settles as before. `enabled` (true) turns it off.

**Taming.** Climb on a wild one with an empty hand; it goes its own way, and while it carries someone it makes for the nearest breath cloud, or else climbs to the breath cloud layer. Feed it Coral Dust from its back (use the dust in the air: a rider cannot click their own mount) while it is in breath, inside a breath cloud or within `layerBand` (4) blocks of the cloud layer over a living domain. After `tameFeeds` (3) it takes its feeder as its rider (hearts, and its tame clip). Out of the breath it turns its head away and the dust is kept. A tamed one eats Coral Dust to heal `healPerDust` (6). Its owner's crouch-use with an empty hand has it settle and coil, or rise again.

**Steering.** The rider of a tamed Elder Wyrm steers it with an empty hand, like the Drifter and the Vaulter (2026-12-22: needing the stick left riders unsure how to steer; `riding.elderWyrmNeedsStick`, false, brings that back). The Breathbloom on a Stick (a Fishing Rod and a Breathbloom, 100 uses) is its spur: used in flight it gives a burst, `boostFactor` (1.6) times its speed for `boostTicks` (60), and wears one use.

**Body.** 60 health (`health`), slithers at `walkSpeed` (0.12). Sheds a Wyrm Scale every `shedMinTicks`-`shedMaxTicks` (9000-18000) while nourished, like a Wyrm; drops 3-5 Wyrm Scales on a player kill. Its own model (2026-12-22, scripts/models/elder_wyrm.py), about nine blocks long in 609 parts: moon-pale scales with a faint glow, branching antlers, a mane in long locks, a beard, tufted brows it can lift, two pairs of whiskers, ribbed cheek frills, a sail of thin skin along twenty links of spine, ribbon fins down its sides, four clawed legs and a tail fan. The scales across its shoulders have grown into one plate of dark nacre with a rim of old gold: the saddle. In the air no clip bends its spine: `anim/motion/SerpentMotion` has each link go where its head went, with a swimmer's wave over that, so a turn runs down it to the tail; with a rider it holds its neck and antlers low, out of their sight, sways less and tips no more than 30 degrees. Clips (elder_wyrm_anims.py, all slower and heavier than the Wyrm's): hover, swim, carry, slither, coil, curl, wake, death; look_around, look_back, stretch, preen, rub (its antlers on its flank), nod (it dozes off and starts awake), shake, tail_flick, yawn, hum (with its call), peer (coiled, it lifts its head to whoever comes near without sneaking) and dream in its sleep; eat, refuse, tame, hurt, flinches; plus its life layer. Its voice is the Wyrm's, deeper. ETF variants, a Field Guide entry, Jade lines (wild or tamed, resting, grounded).

**Tests.** `ElderWyrmGameTests`: it won't fly outside a living domain (it settles unhurt, and a ridden climb does not lift it), it flies, climbs and hovers in a Heart's zone, it is tamed only by Coral Dust fed from its back in breath, a tamed one answers its rider bare-handed (a wild one never) and the stick spurs it, the stick's recipe, and steered past a Heart's zone's edge over the void it turns back without sinking (and keeps flying when the Heart is taken), and told to rest after a flight it comes down and its clients know.

### Ideas to expand on

Ideas Rowen likes that are not yet worth building as written. Each needs more design before it can be useful. They stay here until someone does that work.

#### First-sight

**Built 2026-12-19** in the form Rowen settled on in [Open questions settled, Dec 18](#open-questions-settled-dec-18): a spyglass enchant the First give for a First Trinket, with the violet grade and lines from gates to their pairs while you look through it ([The portal network](#the-portal-network)). What follows is the earlier state.

An effect that lets a player see the End the way the First do: the world takes a violet grade, and things hidden from ordinary eyes show. As proposed, a bottle of First Liquid gave 90 seconds, and it showed four things: the tall body under a cluster of Void Motes (the Bearer), Lith lanes, whether an Onlooker held your XP, and a glimpse through a Dimensional Tear.

Rowen: interesting, but it needs more development to be useful. The honest state of it:

- **The price is wrong for what it shows.** First Liquid is the scarcest thing in the End and is wanted for Spatial Anchoring and the respawn anchor. Ninety seconds of looking around does not compete with either.
- **Two of its four sights have gone.** An Onlooker no longer keeps XP for anyone, and Lith lanes are now set at a Mooring.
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
| Domain biomes | One new biome, the Breath Fen. It generates anywhere and is extremely dead where there is no life. **Built** (2026-12-19) |
| Dragon variants | Shaped by the dragon's age, not by biomes. **Built** |

### Young dragons

Rowen picked "wildlife at old living nests", then added (2026-12-18 23:58Z): "make sure they cause domains as well but smaller. Consider that when spawning them."

- **Where:** only at nests whose dragon has lived a long time (an old domain; age threshold in config). One or two young dragons per such nest.
- **Behaviour:** they glide and perch round the nest, flee players and never fight. Hurting one wakes the nest's adult and sends it after you. (They first dropped nothing; since the gameplay audit of 2026-12-19 they can be fed, see below.)
- **Their own domain:** every young dragon makes a real domain (life, grounding, breath) with the same rules as a wild dragon's, at a smaller radius (config, start at about a third of a wild domain).
- **Spawning respects the domains:** a young dragon settles on an island at the rim of its parent's domain, on the side away from other dragons. Its small domain pushes life outward from the parent and never overlaps another dragon's domain. If no spot fits, it doesn't spawn.
- **When the parent dies:** the young turn to where it fell and call to it (`youngDragons.mournTicks` 110), then scatter and leave, and their small domains fade with them.
- Since domains are otherwise fixed to their nests, young dragons and placed Dragon Hearts are the two ways life can show up somewhere new.

**Built (2026-12-19).** Young dragons settle round wild nests only (the Eyrie's portal dragon has a perch, not a nest), once a life: the first time a player comes within `youngDragons.settleReach` (1.5) of an old nest's radius while its dragon is at least `youngDragons.minAgeStep` (3) age steps old (see Dragon variants), the nest wants 1..`youngDragons.max` (2) young, by the seed. Each is placed `youngDragons.rimMin..rimMax` (0.95 to 1.2) of the parent's radius out, trying `youngDragons.tries` (24) bearings starting from the one pointing away from every other dragon (nearer edges weigh more), and `youngDragons.rimSamples` (4) distances across the rim on each, its domain (`youngDragons.radiusShare` 0.33 of `lattice.wildRadius`, so 50 Overworld blocks, 400 in the End) kept `youngDragons.clearance` (1.05) times the two radii from every other dragon's domain, other young ones and placed Dragon Hearts included (the parent excepted), and on an island: four of five columns round the spot have ground, read from the terrain noise with no chunk loaded (`lattice.YoungSites`, pure; `young.YoungDragons.settle`). The search runs on a background worker, never the tick thread; the young are recorded back on the server thread, each checked once more against every domain there then. A spot that fits nowhere is left out, so a nest can get fewer young or none. The young domain is kept in the domain registry (`DomainRegistry.Young`, saved with it: parent, number, centre, radius, the dragon's id; and the parent's life it was settled for, so one life settles once) and joins every server domain question (`Domains.at`, `livingAt`, `sources`, `layerNear`) as a domain of its own by the wild rules (its life, weather, its layer and life sent to clients with the rest), but never the lattice world gen reads. The young dragon (`young.YoungDragon`, a new creature) appears on its island when a player comes within `youngDragons.appearDistance` (160) and its chunk is loaded (none is loaded for it), planting `youngDragons.posts` (3) Chain Posts round the island the first time, so its domain grounds fliers. It glides in circles (`circleRadius` 22, `glideHeightMin..Max` 12 to 28 over the ground, `speed` 0.35) for `glideMin..Max` ticks, perches on its island for `perchMin..Max`, flees any player within `fleeDistance` (20) at `fleeSpeed` without straying past `roamRadius` (56), never targets anything. Hurting one (a hurt that lands) sends its parent after the attacker: the parent wakes, takes its fight round the young's island and hunts the attacker for `youngDragons.angerTicks` (900) from the last hurt, then flies home (`ClusterDragon.huntFor`); a parent more than `callDistance` (112) away comes in out of the sky that far from the attacker, and one not loaded has its last chunk loaded for five seconds (as a missing Eyrie dragon is fetched) and answers then. When the parent dies its young scatter (fly off for `leaveTicks` and are gone) and their domains are slain, fade over `life.fadeDays` like any slain domain, and are then forgotten; a young dragon killed fades its domain the same way. The model is a nestling's own body and clips (`scripts/models/eyas.py`, `eyas_anims.py`) at `youngDragons.renderScale` (0.25); its box is the Eyrie dragon's body box times that scale. Field Guide entry, spawn egg, ETF variants. Game tests `YoungDragonGameTests` (settles only at old nests and makes a real domain, never overlaps, flees/never fights/drops a scale and XP, fed it calms and sheds a membrane, hurting one sends the parent, the parent's death scatters them and their domains fade and are forgotten); smoke check on real islands; unit tests `YoungSitesTest`.

**Alive (2026-12-22).** The Eyas freezes and stares at whoever comes near its perch (`youngDragons.startleTicks`) before it bolts, unless they are within half `fleeDistance`; one who sneaks it notices later (`dragonMood.sneakShare`). In play it pounces at small creatures by its perch (`pounceChance`, `pounceRange`) and hurts none of them: it crouches first, its rump in the air, and leaps. Left alone, or beside one it trusts, it curls up and naps (`napChance`, `napTicks` at most), until its food is held out or whoever fed it walks off; it begs from whoever holds its food near. It leaves pets, named and leashed animals alone, and does not stray past its island for it. Fed, it comes down beside whoever fed it, and moves after them, while it is calm. Film: `scripts/film.sh eyasplays`.

**Fed young dragons (2026-12-19, gameplay audit ticket B).** Young dragons gave nothing, so they now pay their way without a kill. A player crouching with its food (`#endoverhaul:young_dragon_food`: Grazer Flank, and since 2026-12-23 Raw Voidfish and Raw Skyfin) in either hand never startles one. Used on it, the flank is eaten: the young dragon is calm for `youngDragons.fedCalmTicks` (2400) (it flees no one, a fed perch lasts at least that long) and, if `youngDragons.fedShedTicks` (24000, a day) have passed since its last, sheds one **Wing Membrane**, the Dragonwing Elytra's renewable source that is not a kill. Fed sooner it eats and calms but sheds nothing; a hurt ends its calm. Both times are saved with it. Killed by a player it now gives `youngDragons.xp` (10) and its loot table `entities/young_dragon` (one Dragon Scale, a Wing Membrane at 15%, Looting raises it; since 2026-12-23 also 0-2 Bones), and still sends its parent. Tooltips on the spawn egg, Grazer Flank and Wing Membrane say so; JEI pages and the Field Guide too. Game test `aYoungDragonFedAGrazerFlankCalmsAndShedsAWingMembrane`.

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

**Since 2026-12-23** Voidstep and Voidbane are gone and vaults hold no enchanted books (docs/24); First-sight stays the First's gift.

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

**Status: Built (2026-12-19).** See [Biomes](#the-breath-fen-2026-12-19).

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

## 21. Biomes by height (vertical biomes)

The End's biome source (`worldgen/ClusterBiomeSource`) is 3D: before it gives a quart (a 4x4x4 block cell) the 2D
biome of its column, it asks the registered vertical rules whether one claims that quart, like vanilla's Lush Caves.
This is how cave biomes (Weeping Grotto, Lantern Hollow, Crystal Hollow, Deep Breach, Heart Hollow), the Inverted
Shelf's vertical band and the deep layer's `deep_shelf` get their biome. Registered rules: `under/UnderBiomes` (`deep_shelf`, every zone, y `deepLayer.biomeBottom` -60 to `biomeTop` -8; its floor quart is left to the 2D biome because features placed with no height ask the biome at y -64). `skylayer/SkyBiomes` (`high_roost`, `halo`, `wyrm_cradle`, `starward_shoals`, every zone, y `skyLayer.biomeBottom` 304 up (the cradle from `cradleBottom` 392); listed first in the dimension JSON so `deep_shelf` stays last; docs/22).

### The two halves
1. **Java: a rule** (`lattice/VerticalBiomeRule`, pure: no Minecraft types). Register it during mod construction:

   ```java
   VerticalBiomeRules.GLOBAL.register(VerticalBiomeRule.of(
           "endoverhaul:weeping_grotto",              // id, as the dimension JSON names it
           EnumSet.of(EndZones.Zone.WASTES, EndZones.Zone.FEN, EndZones.Zone.DEEP), // host zones (2D biomes)
           10, 40,                                     // block y band, inclusive
           (lattice, x, y, z) -> Grotto.inside(lattice.seed(), x, y, z)));       // pure per-position predicate
   ```
   Or implement `VerticalBiomeRule` directly when the band comes from config (`minY()`/`maxY()` are read on every call).
2. **Data: the pairing.** In `data/minecraft/dimension/the_end.json`, under the biome source:

   ```json
   "vertical": [ { "rule": "endoverhaul:weeping_grotto", "biome": "endoverhaul:weeping_grotto" } ]
   ```
   The biome must exist in `worldgen/biome`. Listed biomes join the source's possible biomes, so their features place.

### How a quart is decided
- The column's 2D zone is worked out as before (`EndBiomes.quartZone`).
- Rules are asked in the order the JSON's `"vertical"` list names them (not registration order); the first rule whose
  hosts contain the zone, whose band holds the quart's centre y (`(qy << 2) + 2`) and whose predicate says yes, wins.
  The End's list must run: the cave biomes (they win inside their own chambers), then `endoverhaul:inverted_shelf`
  (it owns the band under a hanging range down to `invertedShelf.biomeFloor`, -14), then `endoverhaul:deep_shelf` last
  (it lies under everything, up to `deepLayer.biomeTop`, -8; `hanging_waters` and `hushed_shoals` share its band and go just before it, in that order). `TheEndVerticalOrderTest` checks this.
- None: the 2D biome stands. With no `"vertical"` entries the source skips all of this.

### Rules for rule writers
- C2ME runs biome lookups on many threads at once: the predicate may read only its arguments, immutable data and
  config values; caches must be per thread; never touch a level.
- Same seed and position, same answer, every time and on every thread.
- Keep the predicate cheap (it runs for every quart in the band of every host column): reuse the pure terrain maths
  (`TallTerrain`, `InvertedShelf`, ...) and test a band first.
- Things that ask a zone in 2D (`EndBiomes.zone`, features keyed to the surface) are unchanged: a vertical biome
  changes what `level.getBiome(pos)` says at that height, nothing else.
- Unit tests: `VerticalBiomeRulesTest`; game test: `VerticalBiomeGameTests` (a test-only rule, removed afterwards).

### How often the cave biomes turn up (2026-12-22, Rowen: "way too rare", then "cave biomes are still to rare")
Measured over six seeds, 9,000 blocks a side round the first Eyrie (`CaveCensusTest` guards a smaller count): median blocks from a
random spot of land in the first dragon's domain to the nearest way in.

| | At first | First raise | Now |
|---|---|---|---|
| Any cave biome | 1,310 | 210 | 100 |
| Weeping Grotto | 2,560 | 430 | 320 |
| Crystal Hollow | 1,890 | 490 | 290 |
| Lantern Hollow | 5,220 | 530 | 410 |
| Deep Breach | 2,920 | 720 | 460 |
| Heart Hollow | 7,990 | 1,690 | 970 |

Far out in the Wastes, with less than half as much land, the nearest of any kind is about 190 off (400 after the first raise).
What counts is how often someone who is exploring sees one. After the first raise a straight walk passed a way in close enough to
notice (30 blocks) about every 5,300 blocks; now it passes one within sight of its landmark (100 blocks) about every 770.
- **Landmarks** (`under/CaveLandmarks`, `landmarkHeightMin`-`Max`, `landmarkThickness`): over every way in stands something 12 to 17
  blocks tall, dark on the pale ground: a hooked slate horn that ends in Weeping Stone (grotto), giant amethyst (Crystal Hollow),
  a root arch (Lantern Hollow), a ring of slate fangs (Deep Breach), a tall cage of Heartvein (Heart Hollow).
  Planned from the seed, hills included, and rooted `ROOT` 9 down since shears and terraces move the real ground; the smoke check
  "Cave biomes" follows each from its top to the ground. A Rookery Stack, a wind-worn stack or an islet never stands in a way in. In a Grove or
  a Duskcap Forest the trees stand `mouthTreeClearance` 8 back, so the way in lies in a glade.
- **Which islands hold one**: over a third of a domain's land is thick enough for a room. The real rock decides
  (`CaveBiomeDensity.room`), so the island need only reach `caves.minIslandHeight` (`hostHeightExtra` 0, `hostRimHeightExtra` -8);
  each cell tries `siteTries` 100 spots. Crystal Shelves and First Margins hold some now too.
- **Rarest first**: where two kinds would share an island the rarer keeps it (Heart Hollow, Breach, Lantern, Crystal, Grotto).
- **Finding one by command**: `/locate biome` looks at heights 64 blocks apart and stepped over nearly every room.
  `ClusterBiomeSource.findClosestBiome3d` answers from the planned sites.
- **Anywhere in a domain**: the rule against a domain's inner half (some 3,300 blocks round the first nest) is gone.
  They keep `eyrieClearance` 480 from an Eyrie, `satelliteClearance` 96 from an arrival room and `structureClearance` 12
  from cities, relays, Keeper dungeons, rift outposts, wells and Big Spires, and `wildNestClearance` 64 from a wild nest. No Breach breaks an Inverted Shelf. Heart Hollows still stay out of a domain's inner half and are thin in its rim.
- **The way in is easier to see**: Weeping Grottos and Crystal Hollows opened by a hole three blocks wide in flat ground.
  All mouths but the Deep Breach's are wider, and those two stand among crags (`mouthCrags*`: Weeping Stone, or amethyst with
  clusters). A pocket's one Elder keeps its place, however near.
- **They fit their island**: a site's floor and height are drawn, then moved to where the island's underside and top leave
  room (`CaveBiomeDensity.room`, which reads the island's own noise through `IslandRock`; no site where there is none).
  Where a dip between the points it reads still bites, the roof sinks with the ground over it and Void Slate foots the floor (`CaveWalls.footing`), so no tree or pool hangs over the void.
- **No geode in the way**: End geodes keep `geodeClearance` 10 from every room and way in (`CaveClearFilter`); a geode's
  shell fills open air, and one had plugged a Crystal Hollow's vent.
- To change how common one is, set the `chance...` keys of its own config section.
- The smoke check "Cave biomes" generates the two nearest of each kind and looks that they are cut whole and open to the sky.

### Inside the caves (2026-12-22, Rowen: "working on every biome")
Shapes that cross chunks (limbs, leaning crystals, cones, pillars) come from `under/CaveShapes`: pure maths, planned whole from
the site's seed; each chunk sets only its own columns.
- **Heart Hollow** (`under.heartHollow`): a fluted trunk, `branches` limbs arching to the roof with Driftvine on them
  (`limbThickness`), roots winding over the real floor (`rootThickness`), ribs bent in over the mouth. Its own veins
  (`natural`) live while its Heart is in the cradle, however far off they are; before, all past `veinReach` 8 went grey
  within about twenty minutes. Each beat sends a ring of light out through the living wood (`client/HeartPulse`, `beatWave*`), by a
  block event so the light starts with the thump; it runs through a player's own cradle and joined veins too.
  The Heart itself (`scripts/dragon-heart.py` makes its textures and models) is a blocky cyan crystal breaking out of a dark,
  cracked shell, boxes and pixels only; in a cradle it is larger (`heartSize`), hangs in four strands, and each beat throws its
  loose shell pieces outward.
- **Crystal Hollow** (`under.crystalHollow`): `crystalsMin`-`crystalsMax` giant six-sided amethyst crystals lean in from the walls'
  foot, some from the roof (`crystalHangShare`); a higher room; little amethyst left in the walls, so the crystals stand out.
  **The choir** (`under/CrystalChoir`, `choir*`, drawn by `client/CrystalSong`): every giant crystal rings a note of its own, the
  longest the lowest, so each hollow has its own tune. Touch one or shoot it (some hang out of reach): light runs out through it
  and it glows for `choirHold`. While `choirShare` of them ring at once the Choir Tree sings them all in turn: Chime Crawlers
  sleep for `choirSleep` (a blow wakes one), the cache can be broken without waking the nests, every bud on the crystals
  and the tree opens into a cluster and `choirBuds` new ones grow. Then the tree rests for `choirRest` (saved). Left alone, a crystal now and then hums and its neighbour answers.
- **Weeping Grotto** (`under.weepingGrotto`): thick stalactites with stalagmites under the longest, `pillarsMin`-`pillarsMax`
  pillars, wet runs in long streaks. A Void Tear is heard where it is seen to land.
  **The Weep** (`weepFalls`): tears well out of the tip of the horn over the way in and fall down the shaft into the pools, seen
  from across the island. It is a sealed tear-fall: it carries you up and out, lets you down softly, and crouching sinks. Its one
  source sits closed in the stone of the tip, so the fall heals itself; take the source and it dries.
  **Cascades** (`cascades` a terrace, `cascadeWidth`): the tears run over each lip into the pool below; the Cistern lies behind the lowest.
  **What lives there**: up to `cubesMost` Tear Cubes come up in the pools while a player is near (before, only pools under the open
  sky got any, so no grotto ever had one). The drip buds tiny ones off them (`broodChance`) and the frogs eat those, each leaving a
  Void Froglight. Frogs come back where a grotto's own have gone. Void Tendrils mostly hang under a cave now, not into its room
  (`roomTendrils`, all the cave biomes).
- **Lantern Hollow** (`under.lanternHollow`): great chorus roots arch from the roof to the foot of the walls (`rootsMin`-`rootsMax`),
  rootlets between them, never in a Moth Roost's column; the walls are calmer.
  **Moths lead** (2026-12-23, `under/MothLead`, from the goal that brings them to a light, `alive/MothLight`): `leadMoths` 3 moths
  that have circled a light in a hand for `leadAfter` ticks stream ahead of it with sparks off their wings, others joining up to
  `leadMost`, and wait for its bearer. In a hollow they show its niche while that is sealed; opened, or passed by, they go up
  the flue and over the land to the nearest cave of a kind the bearer has not stood in (counted by the advancement "every dark
  room"), within `leadRange`. Wild moths lead to a Lantern Hollow first. The light put away, they only flutter.
  **The way out on foot** (`flueVine`, `under/FlueVine`): a Driftvine hangs down the middle of the flue into the garden, from the
  crook of a chorus root that lies over the mouth, level with the land. Climb it, step off onto the root and walk ashore.
  **The niche** is planned in the wall itself (`nichePoint`), whichever chunk that is: until 2026-12-23 it was only looked for in
  the middle's own chunk, and most hollows had none. The Weeping Grotto's Cistern had the same fault (`cisternSpot`).
- **Deep Breach** (`under.deepBreach`): the landing slab's moss is patches (`slabMossCover`), with fangs fallen from the lip
  standing round the pool (`fallenFangs*`), clear of the way into the Drowned Reliquary (docs/23). Down the shaft a rib of Void Slate winds from ledge to
  ledge (`ribWidth`, `ribMoss`) and Abyss Moss lights the wall round each vent (`ventMossRadius`), so the next ledge can be seen.
  **It breathes** (2026-12-23, `under/BreachBreath`, `client/BreachAir`): every `breathEvery` ticks it draws breath, then lets it go
  and carries up whoever is in the air in the shaft and doesn't crouch. A full block on a natural vent stops it: it hisses, higher
  the more are stopped, and the breaths grow harder (`breathHarder`). With every vent stopped, on the ledges and the rim
  (`blowLeastVents` at least), it holds its breath for `blowStrainTicks`, shaking, and **blows**: the stoppers fly off as drops,
  everyone in the shaft is thrown out of the mouth and let down with Slow Falling, and what it had swallowed (loot table
  `gameplay/breach_swallowed`) rains round the rim. Clearing a vent in time ends it in a sigh. Then it is spent for `blowRest`
  (kept over a restart) and breathes faintly. Containers and more slate don't stop a vent. A vent broken off is gone: the rest are enough
  while `blowLeastVents` are left. Whoever rides a breath or a blow lands softly (`Upfall.soften`), riders and mounts too.
- **Air** (`client/CaveAir`, `under.caveAir`): motes lift round Moth Roosts with moths in them and glints run over amethyst, both by the
  live life value; the draft of Breathing Slate carries flecks up. All come from those blocks (`client/BlockAir`), not the biome, so they do the same at home in the End.
- Tests: `CaveShapesTest`, `HeartHollowGameTests.theBeatRunsOutAlongLivingVeinsOnly`, the caves' smoke checks. Tour `cvf-<cave>`, `cvf-choir`, `cvf-breach`.

### Strayed Halls (2026-12-22, Rowen: "some teleport dungeons in these cave biomes rarely as well")
About one cave in ten holds a **stray doorway** (`strayedHalls.chance`, before the few caves with no level ground for it): a frame of
the First with a lamp in its lintel, built of that cave's stone, whose air streams in. All five cave biomes can have one.
- **Behind it** lies a hall torn out of the End: platforms adrift in the dark of the Dead Lattice, joined only by doors. No two are laid out
  alike (2026-12-23, after Rowen's "vary it up"; `stray/StrayLayout`): `minPlatforms` 2 to `maxPlatforms` 3 lie on the way to the arena,
  after the round one you arrive on each a ring round a hole, two lumps with a neck between them, a floor that climbs three steps, or a round one,
  and they hang left, right, high and low in no order. A platform has three doors. One draws the air in and leads on; the others are still and dim and
  lead back to the first platform, and so does a fall (`fallDepth`). A way out stands at both ends.
- **It was one hall once** (Rowen 2026-12-23: somebody made every dungeon; docs/23, `stray/StrayRooms`): the round platform keeps the seats built round its pillars, the ring the broken kerb of the hall's well,
  the neck the arches of the way between two rooms, the steps two tiers of seats down both sides. Nothing of it stands before a door.
- **Side rooms**: `minSideRooms` 1 to `maxSideRooms` 2 of the still doors lead to a storeroom of the First instead: broken walls, urns and a cracked vault with the trial
  dungeons' modest loot (`vault/trial_halls`). Its one door leads back to where you left the way. So a wrong door is worth trying.
- **A second arena** stands behind the first in one hall in five (`secondArenaChance`), with a core and a vault of its own.
  A hall's shape is rolled from its seed when its doorway is first used and saved with it, and a hall is built only once: what was
  broken or looted in it stays so.
- **An arena** has a Trial Core and Vault. Its two side doors lead to each other, blink traps throw a fighter about and gusts sweep them toward
  the edge. Each cave has its own three waves (`dungeon_themes/strayed_*.json`, ground `endoverhaul:strayed/<cave>`) and all share
  one loot table (`dungeon/strayed_hall`). Like a free-standing arena, a core here pays no Threshold Keys
  (`wildPaysKeys`).
- **Each cave's hall looks and lies its own way** (2026-12-22): `stray/StrayGround` shapes the arena's floor by up to
  `strayedHalls.relief` 3 blocks, a step at a time, and level round the core, the vault, the doors and the pillars; `stray/StrayDressing` adds
  what clung to the rock. Grotto: sunk basins with tears standing round the lamps. Crystal: tilted plates, amethyst growing at the rim.
  Lantern: one great root winding under the floor, moth roosts under the lit pillars. Heart: four sunk chambers, its grey vessels along the walls between
  them. Breach: torn across, one side heaved up, Breathing Slate in the tear and moss on the rim.
- **No gravity crystal over a doorway**: a deep shoal's Upfall Cluster (field 14 wide, 40 long) used to pull whoever walked to one in
  six or so of the Breach's doorways up past it. World gen asks `StrayDoors.pulls` and hangs none there.
- **One hall for each doorway**, shared by everyone who uses it, built on the server thread the first time and kept
  (`StrayHalls.Halls`). Halls lie `hallSpacing` apart at negative z, on the far side of the players' pockets.
- **Placing** (`stray/StrayDoors`): a pure function of the cave's site. The whole doorway fits one chunk, which alone reads its ground and
  builds it, so it is safe under C2ME. It keeps off nest pods and, where it can, giant crystals; its height is read on the bare floor,
  before a hollow grows anything. Where the island's own rock fills that part of the room to over head height, a passage (`strayedHalls.passage` 10
  blocks) is cut from it toward the middle.
- `/endoverhaul locate doorway` finds the nearest. Tests: `StrayLayoutTest`, `StrayHallGameTests`, the smoke check "Stray doorways"
  (looks at the nearest three of each cave and walks a whole hall). `scripts/play.sh stray_<cave>[_iron]` fights one. Tour `stray` or `stray-<cave>` (`grotto`, `crystal`, `lantern`,
  `heart`, `breach`). The doorway's texture: `scripts/stray-door.py`.

### The deep layer's forms (2026-12-21, Rowen: "too flat and basic")
The deep layer (`terrain/DeepLayer`, config `deepLayer` and `deepLayer.forms`) is no longer flat lens slabs:
- **Shoals**: two to five overlapping lobes strung along an axis, each with its own top, so tops step in terraces,
  roll with a low noise and lean (`tiltMax`) like an old shelf that broke and tipped. Coasts are ragged. Under every
  shoal hangs an inverted mountain (`keelMin`-`keelMax` under its middle) with drip spikes (`dripShare`, `dripLength`);
  a keel near `slabBottomMin` is squeezed, never cut flat. One in `greatShoalChance` is a great shoal, 1.6x the size.
  Under an ordinary island a shoal keeps `keelClearance` under terrain `keelFloor`; only under the Inverted Shelf does
  it sink to clear the Shelf's deeper range.
- **Sea stacks** (`stackCell`, `stackChance`) rise out of the tear sea with bulging ledges and a broken top. Under a
  shoal most (`tetherChance`) climb into it as **tethers**, flaring into its keel.
- **Shards**: small spinning-top rocks floating higher (`shardTopMin`-`shardTopMax`), in open void only, never resting
  on a shoal.
- Nothing stands in a Tearspout's or a Great Spout's column.
- Dressing (`under/DeepLayerFeature`): Abyss Moss only in patches (`abyssMossCover` 0.22, thicker within
  `sprayMossReach` of a spout: the moss grows where the spray falls); slate needles on flat tops; End Rods on drip tips;
  Driftvine (thicker with seeded life) and now and then an Upfall Cluster on undersides; Hoard veins and tear pools as before.
  Moss creeps over `keelMossCover` 0.2 of the undersides too, up to `keelMossClimb` 4 blocks up a drip spike, so a keel's shape
  shows from below (2026-12-22: they were plain black).
- **Fallen crags** (2026-12-23, Claude's design; the tops had nothing to find; `under/FallenCrags`, shape `terrain/Crag`, config
  `deepLayer.crags`): pale pieces of the islands above on `chance` 0.6 of the ordinary shoals at least `shoalMin` 12 in radius, up to
  `greatShoalMost` 3 on a great one. Each lies tipped over at the end of the furrow it ploughed, in slate it broke, and carries what
  it had up there: chorus (food, and End Stone for more), a stump of the First's wall with up to three urns (`pots/fallen_crag`, Ender Pearls
  most often: a way back up), or a split you can walk into, lined with Hoard Crystal. Never in the Hushed Shoals, a lake or a spout.
- **Tearspouts** glow while the dragons above live: ribbons of light climb them and the top blocks (`crown`) break into foam and
  spray, highest in the middle (`spoutCrownDome` 2, light `spoutCrownLight` 12). A quiet one is dark and has no spray.
- **Sound** (`scripts/deep-sounds.py`): each of the three biomes has its own bed and far-off noises; Tearspouts rush and the
  Hanging Waters' falls pour where they stand (`client/DeepSounds`), and a spout is heard when it catches someone falling.
- Crystal spires (`worldgen/TearSpireFeature`) stand on the sea floor wherever there is open air over the tears, also (shorter) under a
  shoal or a lake, never within `spout_clear` of a Tearspout.
- The deep fog reaches `deepFogEnd` 128 blocks (was 64), starting at `deepFogStart` 0.3 of it.
- The veil is one bank of navy fog between `veilBottom` and `veilTop`, worked out per pixel from the frame's depth
  (`shaders/core/deep_veil`, `veilSamples` 8), so it thickens smoothly down a pillar that stands in it; the flat sheets it
  was drawn as before each cut a line across the Inverted Shelf.
- Inside the deep layer the sky is the fog's own colour, so far rock fades out instead of standing as cut-outs. The tear sea
  is the black void there too, as from the islands (Rowen 2026-12-22: the blue sea it had for a day "removes the normal
  void everywhere"). A faint glow lifts unlit rock a little
  (`deepLight` 0.4, `deepLightColor`). All of it eases in over `deepBlend` 6 blocks under the veil.
  Under a shader pack the same fog is laid over the pack's sky (`client/CloseFog`). With `look.endSky` off the sky is not
  ours, so far rock can still stand out against it.

### The Hushed Shoals (2026-12-22, Rowen: "parts of the underground dark biomes where there's more skulk used")
A second deep biome, `hushed_shoals`, in `deep_shelf`'s band (`under/HushedShoals`, config `deepLayer.hushed`): `share` 0.25 of
the deep, in stretches about `scale` 190 across.
- Sculk covers `sculkCover` 0.62 of the rock there on every side (shoals, keels, shards and sea stacks), with veins at the patches'
  edges and Sensors, Catalysts and Shriekers on the tops. The shriekers never call a Warden. It takes the place of the Abyss
  Moss, End Rods and Driftvine, so there is no moss light.
- Life (all of the deep, config `deepLayer.life`): Seam Crawlers spawn on its rock and sculk where there is no block light at all (moss keeps them off); up to `drifterCap` 12 Void Drifters near a
  player down there. **The Peeled** walk its shoals (Rowen, 2026-12-23: "some Peeled spawn down there, in higher numbers"), up to `peeledCap` 5 round a player and `peeledApart` 18 blocks from one
  another, so they stand as single figures on far shoals; they still only turn on whoever stares. **Tear Frogs** (teal) come to the shoals' tear pools (`poolChance` 0.35, sunk into hollows of the tops; before 2026-12-23 they hardly ever found level ground), up to `frogCap` 3 (`under/DeepSpawner`, smoke `Deep: the Peeled`).
- **Sunk rings** (`under/SunkRing`, `ringChance` 0.7 of its shoals at least `ringShoalMin` 11 in radius, level and without a Tearspout): where the First who sank
  with the oldest islands last stood together (docs/23). A stepped hollow round a dry well laid in pale End Stone Brick, a tall stone of Void Slate Brick leaning in for each of the
  seven, some broken off, and before each the sculk that is left of whoever stood there. One place is bare, its stone fallen in. Urns stand by the places (`pots/sunk_ring`:
  Echo Shards about one time in seven each) and one outside the gap (`pots/sunk_ring_went`: a fragment, a disc shard, rarely a Recovery Compass). The stones show against the haze from the next shoal.
- **The sculk carries noise to it** (`under/HushCharge`): within `chargeReach` 72 blocks of a ring, a sound a player makes on sculk (what a Sculk Sensor would hear, so no sneaking step)
  sends a charge running over the ground to the ring, and souls rise there. Follow it and you find the ring. It comes from the catalyst in the ring's well, not from the biome: break that and it stops.
- Creatures: the Hushed Scutter and the Hushed Peeled (2026-12-23, docs/12 "Variants").
- Tests: `DeepLayerGameTests.theHushedShoalsTakeTheirOwnColumns`, `sculkCarriesNoiseToTheRing`, smoke `Deep: Hushed Shoals`, tour `hush`.

### The Bone Shoals (2026-12-22, Rowen: "maybe 1 more deep biome ... good distinct and feature filled")
A fourth deep biome, `bone_shoals`: where a great dragon fell through the deep layer and struck. It is a whale fall: something vast came
down, and the deep has been living off it since. The design is Claude's (Rowen left it open). Config `deepLayer.boneShoals`.

- **Where.** One at most in each 640-block cell (`cell`, `chance` 0.9), over open void only (no surface island above, no breach near). The deep
  layer's shoals and the Hanging Waters keep off it. Shape: `terrain/Dragonfall` (pure), density step `endoverhaul:dragonfall`.
- **The ground** is one shelf of Void Slate shattered into tilted plates, with cracks to the void between them, a trough where the body struck
  and the ground thrown up on both sides of it; the plates at the edge have partly fallen away. Pale End Stone dust and lumps lie on it in
  patches; they settle after every other feature (`dragonfall_dust`), and `EyrieGen.clear` keeps the surface's plants off, so nothing of the islands grows there.
- **The skeleton** (`terrain/DragonBones`, pure) is about 185 blocks from horns to tail, one of a kind each time: walk up the
  tail, through the ribs like a nave, along the neck to the skull. The ground under the head is pressed flat and whole, the chin has sprung open along its seam, and the tongue bone runs from the ground between the jaws up into the brain case, the way in on foot. One wing's fingers bridge the cracks; the other is broken. Some ribs are
  snapped. In the brain case stand six First Urns: the First who had served this dragon came down after it and kept what was left of it as they keep their own (Claude, 2026-12-23). The middle one holds its Marrow (`pots/dragonfall_marrow`), the others a stack each (`pots/dragonfall`: wing membrane, now and then a Dragon Scale).
- **The breath still in it** (`boneshoals/BoneBreath`). While someone is there, every `breathTicks` 3600 a pale star-gold light runs through the Marrow
  Bones from the tail to the skull in `travelTicks` 260, creaking as it goes. The eyes light; the jaws draw air in and breathe out, `blowReach` 18
  blocks, and push whoever stands before them. A little of the marrow swells full (`fullMost` 10), and pistons do not move it. The time comes from the game's clock and the seed, so nothing is saved.
- **Breath Bones** (`boneshoals/BreathBoneBlock`, Rowen 2026-12-23: "breath bones that produce that you could mine"). The breath comes from six of them in
  each dragon (`DragonBones.lungs`): four along the breastbone, two on the tongue bone, their open ends up. The share that is left sets how hard the dragon breathes; with none it never does, and
  one put back starts it again. Any pickaxe takes one. Set down anywhere it breathes by itself about every `breathBone.every` 1200 ticks, or on a redstone signal (which holds
  its breath while it stays on), pushing whatever is within `reach` 8 blocks of its open end. The breath runs through up to `marrow` 64 bones that touch it and
  lights the Marrow Bones; a breath of its own now and then (`fullChance` 0.15) fills one. No block entity and no steady tick (`boneshoals/BreathBones`).
- **Dragon Marrow** (`boneshoals/DragonMarrow`), scooped by hand out of full Marrow Bone: fed to a beast of your own it heals 20 and adds 4 health for good, five
  times. Pets with an owner, tamed horses and `#endoverhaul:takes_dragon_marrow` (Void Drifter, Yoked, Wick, young dragon) take it; whatever has eaten it no longer despawns, and a Drifter keeps it in its bucket. A Marrow Bone taken
  home with Silk Touch is filled again by a bottle of Dragon's Breath.
- **Bone Plumes** (`boneshoals/BonePlumeBlock`): tube worms with cyan crowns in colonies on the bones. They draw in when a player comes within 4.5 blocks (1.4
  sneaking) or something brushes them; a comparator reads 15 out, 0 in, so one is a hidden proximity sensor. Picked while out; drawn in, only by shears.
- **The Knucklebone** (`boneshoals/Knucklebone`, config `knucklebone`): a crab with gold eyes that wears a loose knuckle of the dragon (one in five a Bone
  Block). A player who walks within `shyRange` 6 sees only a bone: it shuts itself in, solid, `shutDamage` 0.15 of any blow reaching it. Sneak, or hold out a house, and
  it looks out. A Bone Block or a Skeleton Skull makes it move house: it leaves the old one with its hoard (`gameplay/knucklebone_hoard`, marrow six times in ten) and hoards
  again for `hoardTicks`, a day. Hurt one and the rest within `rouseRange` 14 get up, knock on their houses and come for you; one alone fights for itself.
  `KnuckleboneSpawner` brings them out near a player, `spawnCap` 7 to a skeleton. Model: `scripts/models/knucklebone.py`, `knucklebone_anims.py`. Film: `scripts/film.sh knucklebone`.
  - **Among themselves** (`boneshoals/CrabCompany`): two at peace walk up to each other (`meetRange` 9) and greet, claws high. If their houses are of different kinds they mostly
    (`tradeChance` 0.7) trade: both walk out, bare tails and all, pass each other on the right, try the other's house and back in. Only for show: house and hoard stay where
    they are, since two crabs look alike. The clip fits one distance (`CrabCompany.GAP` 2.4 blocks), so they shuffle to it first; no trade on uneven ground, nor by one with a name.
  - **In the sky** too since 2026-12-23: see docs/22, "Life in the open air".
  - **As the breath goes by** in the marrow within `drumRange` 10, each knocks on its house, one after another along the skeleton; one that is shut in knocks from inside.
  - Sneak and keep still for `curiousTicks` 60 and one within `curiousRange` 9 comes to look at you, and waves. A dragon overhead: it follows it with its eyes, then hides.
  - A **Seam Crawler** within `seamRange` 5 makes it hide. The Crawler has seen that bone walk: it drums on it with its forelegs, listens, drums again, and gives up (`Encounters`, "prod").
    Films: `scripts/film.sh crabs meet-prod`.
- **Its look**: a pale grey haze of bone dust in place of the deep's teal (`fogColor`), white flecks sinking. Sounds and music: docs/16.
- Tests: `DragonfallTest`, `BoneShoalsGameTests`, smoke `Deep: Bone Shoals`, tour `bones`. Textures: `scripts/bone-shoals-textures.py`.

### The Hanging Waters (2026-12-22, Rowen: "levitating water that sticks to the bottom of a lot of these islands ... lanes of water are connected to each other. And beneath that is the void")
Rowen picked "4 or 5" of five mock-ups (lakes and lanes, or two levels with falls): this is 4, with 5 in places. Biome
`hanging_waters`, every column with water in it. Shape: `terrain/HangingWaters` (pure), config `deepLayer.hangingWaters`; the world
is fed to it by `worldgen/HangingWatersSource`.
- **Where**: `share` 0.55 of the deep, in stretches about `scale` 420 across; about a fifth of the deep has water in it, the
  rest is open void. It thins out toward Tearspouts, Great Spouts, Deep Breaches and the Inverted Shelf, and never covers them.
- **Lakes and lanes**: lakes up to `lakeDepth` 15 deep, joined by lanes about 12 wide and 7 deep. Their surface drifts between about
  y -33 and -25, so it lies round the shoals' middles and hangs from their undersides.
- **Two levels** (`upperShare` 0.35): there the main water sinks by `lowerDrop` 9 and a second net of rivers runs `upperRise` 8 over
  the middle height, always with at least 3 blocks of air between. **Falls** (`fallCell`, `upperFallChance`, `voidFallChance`) run
  from the upper rivers to the lower water, and now and then from a lake into the void.
- **It stays up**: real vanilla water, put there by the aquifer hook (`mixin/TearSeaNoLavaMixin`). `mixin/HeldWaterMixin` lets
  water inside the shape flow anywhere inside it and never out of it, so a hole dug in a lake fills up and the lake never
  pours out. Water a player pours anywhere else is vanilla's. `holdWater` false turns that off.
- **Reefs** of Void Slate hang in the deep parts, with Abyss Moss, Teal Void Froglights, Void Tendrils (waterlogged; they rise from
  the tops and hang from the undersides, no vanilla kelp: Rowen 2026-12-22; kept thin, in small stands, `tendrilStands` 0.3 and `tendrilChance` 0.2, after Rowen asked for fewer the same day) and Hoard Crystal underneath (`under/HangingWatersDressing`). In a `cairnCell` 160 grid, a deep lake may hold a broad reef with a drowned
  cairn: the marker stones of a First well that sank with their island. Tall Void Slate stones round the well's low curb, some broken, one fallen in, and a gate of two that still carry their
  lintel, where the First who stayed left a Soul Lantern burning under water. Their five or six urns stand together in the well's dry mouth, a stack in each (`pots/drowned_cairn`).
- **Air bells** (`bellCell` 60, `bellChance` 0.8, `bellRadius` 8): hollow rocks in the deep lakes, their crowns out of the water, open below, with a door and a lamp over it. Air stands inside
  (`HangingWaters.Column.air`, not part of the held shape, so no water flows in): come up into one to breathe, climb out on its ledge, find Hoard Crystal overhead and, six times in ten, an urn
  (`pots/air_bell`).
- **Light shafts** (Rowen, 2026-12-23: "god rays that are going into the deep end water", from a block where possible): a Void Froglight of any colour with at least 3 blocks of water under it, up to
  6 blocks of air between, casts shafts down through it, in any world (`client/WaterShafts` finds them, `client/LightShafts` draws shafts for anyone; `lightShaftGlow`, `lightShaftLength`). Mine it
  and they are gone. In a `driftLampChance` 0.3 of the chunks with deep water a few Teal Void Froglights lie adrift on the surface.
  Through air alone, 4 blocks or more down to the floor, it casts one broad shaft and two thin ones, nearly upright (`look.airShafts`), past End
  Rods, chains, webs and glass; over a deep drop they fade out: the hanging lamps of the trial halls do.
- **Life** (`under/HangingWatersLife`): Tropical Fish in cyan, blue, purple and black, and Glow Squid, spawned near players. They
  turn back at the water's edge.
- **Water kin** (`waterkin/`, Rowen 2026-12-22: "variants of the flying air mobs for the water ... like a species that evolved for two
  different environments"): sisters of the sky's creatures (docs/22). Same ancestor, same first idea of a body; water changed the rest.
  They come near players by their own spawner (`WaterKinSpawner`, config `deepLayer.waterKin`), steer themselves, and turn before the
  water ends.
  - They notice you and one another (`alive/FishCompany`, shared with the sky's fish, docs/22): clips `scripts/models/fish_moods.py`.
  - **Tideray** (the Skyray's): a round, rippling disc instead of wings. A few trail one another low over the reefs and lie down on
    them; come close without sneaking and one lifts off in a cloud of silt. Its wake tows a swimmer (Dolphin's Grace), as the
    Skyrays' slipstream carries a glider. Raw Voidfish; Bone Meal or a Prismarine Shard, sometimes.
  - **Bellfish** (the Moonfish's): the clear skin is left only over the brow, a store of air round its gold heart, on a dark fish that
    tapers to two veils (a barreleye; Rowen sent a first, plated one back). It comes to a swimmer under `breathBelow` 0.6 of their
    air and gives it all, once; the brow hangs slack until it has gulped at the surface. It looks at the silt a Tideray stirs up,
    flees a Reedlance's strike, and hides from what hurts it among a Deepwisp's threads, unstung. Raw Voidfish; Bone Meal, sometimes.
  - **Deepwisp** (the Puffwisp's): no gas to float on, so a bell that clenches to rise and sinks between strokes. It throws up what
    swims over it (sneak and it doesn't), and its long threads sting and slow what swims under it. Breath Gel.
  - **Reedlance** (the Skylance's): no room to race, so it waits upright and nose down among Void Tendrils, draws back into an S and
    strikes at small fish (`#endoverhaul:reedlance_prey`; never a kept or named one). It never goes for a player who hasn't struck it (docs/12). One or two Raw Voidfish; Bone Meal, sometimes.
- **Look**: `client/WaterSheen` shades the open faces, runs slow light over them and bright streaks down the falls (`fallGlow`), with spray where they land; under water the fog is `waterFogColor`.
- Tests: `HangingWatersTest`, `DeepLayerGameTests.hangingWaterNeverFlowsOutOfItsShape`, smoke `Deep: Hanging Waters`
  (stirs every open face of a lake), tour `waters` (`waters-kin` for the water kin, `waters-bell` for an air bell, `waters-lamp` for the light shafts), `WaterKinGameTests`.

## 22. The sky layer

Rowen, 2026-12-21: build the air / sky biomes; raising the End's build height is required ("It should be doable").
The sky is the finale of the journey (docs/THEME.md) and where the dragons come from. Mock-up and first notes:
`mockups/biomes/sky_layer/` in the change-plan folder.

### Heights
| What | y | Where |
|---|---|---|
| End build range | -64 to 447 (`height` 512, `logical_height` 512) | `data/endoverhaul/dimension_type/the_end.json` |
| Terrain noise | -64 to 127, unchanged (raising it would triple noise work everywhere) | `worldgen/noise_settings/cluster_end.json` |
| Ground ceiling | 255: the highest y "ground" is ever looked for at | `skyLayer.groundCeiling` |
| Starveil band | 256-304, sheet at 288 | `skyLayer.veilBottom/veilY/veilTop` |
| Sky biomes | 304 up (`biomeBottom`) | `skylayer/SkyBiomes` |
| High Roost crags | tops 352-392, keels to about 312; the Elder Perch's nest about 30 over the main crag | `roost*`, `crag*` |
| Halo rings | about 364 (`haloY`) ±5 steps, Fixed Star 5 over the platform | `halo*` |
| Wyrm Cradle band | 392 up (`cradleBottom`), brood rocks 402-436 | `cradle*` |
| Shoals islets | tops 324-380 | `shoal*` |

### Biomes by height (docs/21)
Five `VerticalBiomeRule`s over every surface zone, listed first in `the_end.json`'s `"vertical"` list (their band lies over
every other rule's). `SkyLayout.biomeAt` decides a quart from y and its column, cached per thread by quart column:
- **High Roost** (`high_roost`): the column lies within the Roost's footprint over an Eyrie (radius `roostRadiusShare` 0.45
  of the domain radius, capped at `roostRadiusMax` 320). From `biomeBottom` to the top.
- **The Halo** (`halo`): within `haloRadius` 64 of a Halo's star. One per `haloCell` 1536 square at `haloChance` 0.35,
  only out past `haloDomainClear` 1.15 times every domain's radius (the wild Wastes).
- **The Moult** (`moult`): within `moultRadius` 92 of a Moult's great needle, at every height. One per `moultCell` 1152 square at `moultChance` 0.5,
  clear of every Roost and Halo by its radius and 24 blocks more; no brood rock or shoal stands in it.
- **Wyrm Cradle** (`wyrm_cradle`): from `cradleBottom` 392 up, over any dragon domain (main or wild), the Roost aside.
  The top of the sky over the dragons' lands: where Wyrms are born.
- **Starward Shoals** (`starward_shoals`): every other sky quart.

Below `biomeBottom` the column's own biome stands. The biomes give no effects; their fog is navy-cyan.

### Islands (features, not noise)
`skylayer/SkyLayerFeature` (placed feature `endoverhaul:sky_layer`, the top-layer step, the only feature of the
sky biomes) fills each chunk from pure shape maths (`skylayer/SkyShapes`), inside that chunk only: no neighbour, no
level state, C2ME safe. It runs last, so no earlier feature's heightmap sees the sky. A chunk with nothing overhead
costs a few hash lookups (`SkyLayout.shapesNear`); an empty sky section stays a single-value palette and is never meshed.
- **Crags** (6-14 a Roost, never within `roostPerchClear` 64 of the Eyrie). They stand as one broken mass: the main crag
  first, then each new one `cragGapMin`-`cragGapMax` (10-20) off one already there, its top at most `cragStep` 0.6 of that
  gap over or under it. Four in five (`cragCauseways`) are joined to that neighbour by a broken causeway, a run of End
  Stone with a missing step here and there, so the Roost can be crossed on foot. Each crag: End Stone with obsidian bands, a lumpy hanging
  keel, wind grooves every fourth layer on the rims, storm-cut ridges up to 3 high across the wind on the tops (Void Slate
  cores at their steps; the main crag's middle stays flat for the perch and bones), loose boulders, Stormglass clusters (1-3 tall) on the windward rim, small Breath Moss patches in the lee.
- **Elder Perch** on the main crag: a 30-block twisted spire, broad at its foot, three obsidian buttresses winding up it; on
  top a nest of End Stone Bricks (radius 5) lined with Breath Moss, seven tusks round its lip and `nestScalePiles` 4 Scale
  Piles in it (a Dragon Scale each: a first offering, and a hint at what the nest takes). **Old Bones** across the crag
  from it: a whole dragon lying down, its backbone rising from the tail over six pairs of curved ribs (some snapped) and
  down the neck to a horned skull with dark eye sockets and teeth.
- **Halo**: 2-3 broken rings of End Stone over ragged Void Slate undersides (radius 22 to about 48, 20-30% missing, broken
  pieces still drifting in the gaps, a few End Rod lamps on top), stepped up and down by at most 5, a one-block spoke from the inner ring to a platform under the **Fixed Star**, which hangs in a crown of
  End Rods.
- **Brood rocks** (Wyrm Cradle): small rocks shaped as a nest: a bowl lined with Breath Moss, a woven lip of End Stone
  Bricks with a course of obsidian along its foot and long bones laid askew through it, curved tusks closing over 3-5 natural Wyrm Eggs. The feature lays them `fresh`: an egg's first tick starts its clock (world gen skips
  `onPlace`). They hatch up there whatever the domain below does ("The dragons' sky").
- **Ways** (`SkyWays`, Wyrm Cradle): two neighbouring brood rocks are joined (`wayChance` 0.9, where their sky is clear and the climb
  gentle) by a ridge of End Stone over Void Slate that winds from rim to rim like a Wyrm swimming, up to 8 blocks wide, with pairs
  of curved ribs along it (`wayRibSpacing` 8), Breath Moss with Breathblooms (`wayBreathbloomChance` 0.12), Driftvines under it, a cot for a
  Wyrm half way and up to `wayBreaks` 3 breaks where it runs level, a leap each. It leaves a nest past the cots round it. So the Cradle is a net of nests you can walk, not lone rocks. A
  wandering Lith's loop calls at nests in every other try only, and among the islets passes under them.
- **Shoals chains** (`shoals`): at most one per `shoalCell` 144 square at `shoalChance` 0.6, each 5-9 islets
  (`shoalChainMin/Max`) a hop of `shoalGapMin`-`shoalGapMax` (4-9) blocks apart, winding, one or two large among stepping
  stones. Outside the dragon domains (where a Drift Crystal lies still) a chain's first and largest islet carry a natural
  Drift Crystal, the others at `shoalCrystalChance` 0.35: its field makes the hops easy. `DriftFields.nearShelf` counts the whole sky.
  An islet is long and leaning, like a fish: a blunt raised nose, a back that slopes down to a narrow tail, a slate fin under it. Every one
  noses toward the nearest Halo's star (`SkyLayout.starward`), so a chain looks like a shoal under way and shows the way to a Fixed Star. A large one
  has an End Rod alight on its nose and trails broken stones behind it.

### The Moult (`skylayer/SkyMoult`, config `skyLayer.moult`)
Where the sky's dragons come to rub off their old skins (Rowen, 2026-12-22: one more air biome, "good distinct and feature filled").
What it has that the others don't: height instead of ground, a floor that is soft and hung, and a dragon you walk through.
- **Needles**: 9-13 tall End Stone needles over a Void Slate heart, leaning down one wind, a dark groove wound round each by dragons'
  flanks. Every one but the great needle hangs within a skin's length of another. `brokenNeedles` 3 are broken off flat, 15-19 across: the dragons' seats.
- **Skins**: every needle wears a collar of Dragon Slough; swags sag from collar to collar and can all be walked (never steeper than a
  step a block, never worn through along the middle). Torn sheets stream from the tips, Slough Tatters hang from the undersides.
- **The Great Skin**: one dragon's whole hide wound `greatSkinTurns` 3 times up the great needle, hollow. In at the tail from the collar, up
  inside it, past its spread wings, out between the jaws of the empty head some 35 blocks up. First's Urns (`pots/moult`: Second Skins,
  scales, slough) stand in its throat, Scale Piles along the way.
- A stand is worked out once (about 30 ms) as a volume and cached; each chunk writes its share. `SkyMoultTest` walks 40 stands from
  every seat to the tail, the jaws and each urn.
- **Shedding**: a Veilwing in a Moult perches far more often (`moultPerchChance` 0.8) and rubs itself on the rock, flakes coming away.
  Having sat `moultTicks` 200, it leaves its skin when it rises: slough grows back wherever the Moult's own skins were cut within `skinRenewReach` 48,
  nearest first, `skinRenewBlocks` 96 at most, and a Dragon Scale half the time. So the skins can be harvested for good, by
  leaving dragons in peace. Scared off early, it keeps its skin.
- **Dragon Slough**: soft (no fall damage from any height, `sloughSpring` 0.35 of the speed given back), and hushed like wool (steps on it reach no
  sculk; it stops vibrations). **Slough Tatters**: a climbable rope let down from above, a block for each one used on it.
- **Second Skin** (7 slough round a Dragon Scale make 2): slip out of your skin. It stands where you stood (`EmptySkin`) for
  `secondSkinTicks` 200, and whoever hunted you, or would, goes for it; your fire and every harmful effect milk cures stay with it. One you hit sees through it, and
  so do the great ones (tag `not_fooled_by_skins`). Then it can't be done again for `secondSkinCooldown` 600 ticks.
- **The Rasp** (`rasp/`, config `rasp`): the Moult's own creature, a flat lizard with a rough tongue and folding side fans.
  - It clings to any face, up to `cap` 8 of them round a player, runs over it and round its corners (`Holds`), and glides from
    needle to needle on a course checked for rock first. It has no pathfinding: a hold is the block under its belly, and one that loses it opens its fans and circles down.
  - A player within `waryRange` 5 sends it off, and the others near it (`alarmRange` 6). Sneak and it stays; hold Dragon Slough
    and one within `temptRange` 12 glides down to a hold within reach of you (`temptClose` 3).
  - **It grooms dragons**: up to two (`groomers`) glide to a perched Veilwing and scrape the loose skin from its back. Each second is worth
    `groomHelp` 40 ticks of the dragon's own rubbing, so it leaves its skin even if scared off early, and one groomed for a whole
    moult's worth always leaves a Dragon Scale with it (`groomedShedChance` 1; else half the time).
  - **With its own kind** (`rasp/RaspCompany`): two on one face go nose to nose and show off, push-up for push-up with the throat flag out, until one bolts and the other is after
    it: tag, `tags` 4 catches, round where it began. Now and then one lies down beside another and both doze, tails curled round (`napTicks` 700); a scare wakes both.
    When a dragon goes over it lays its head on one side to watch. Now and then one leaps onto a passing Skyray (`rideRange` 24) and rides on its back,
    fans half open, until there is a hold in reach to glide to after `rideTicks` 500. Films: `scripts/film.sh rasps raspride`.
  - **It keeps your wings**: fed one Dragon Slough it is your friend; bare-handed you lift it onto your back, where it mends the Elytra you wear
    (chest or a Curios back slot), a point each `mendTicks` 30, `mealMends` 120 points a slough, `mealMax` 480 ahead. Feed it in the air by
    using slough. It comes with you through portals and log-outs, and lets go if you die. Crouch and look straight up and it climbs off.
- Life: Rasps, Veilwings and up to three Wyrms, Skyrays, Skylances and Onlookers; no Moonfish or Puffwisps. `/endoverhaul locate moult`, tour `skyx-moult`.

### On the islands (`skylayer/SkyDressing`, config `skyLayer.dressing`)
Rowen, 2026-12-22: the sky biomes "need to get fleshed out". Existing blocks, each with a use up there; pure maths from the
island's seed, inside one chunk only, like the islands themselves.
- **High Roost**: the marks of its dragons. Fans of Scorched End Stone on the crags (`scorchPerCrag` 2), veins of Hoard Crystal in
  their undersides (`hoardVeinsPerCrag` 3: the reason to look under one), the bones of a dragon's meal on some
  (`preyBonesChance` 0.45), Driftvines hanging from the keels to climb and pick (`driftvineChance` 0.03, up to `driftvineLength` 9).
- **Halo**: a natural Drift Crystal on either brink of the gaps in its rings, wherever there is ring enough to stand on
  (`haloCrystalsPerRing` 10 at most), so a player can leap
  the gaps; Shelf Crystal spires with a cluster at the tip hang under the rings (`haloSpireChance` 0.05).
- **Wyrm Cradle**: 2-4 **cots** round each brood rock (`cotsMin/Max`): small stones with a ringed, moss-lined hollow and a rib
  curling over it, each a nook a Wyrm curls up in (`WyrmNook`); Breathblooms on the brood rock's moss (`breathbloomChance` 0.12).
- **Starward Shoals**: large islets carry chorus (`chorusShare` 0.45) or a tear pool (`poolShare` 0.3); a small one with no Drift
  Crystal may carry a Spore Puff (`sporePuffShare` 0.3), which throws you to the next. Large ones differ in shape, so a chain reads
  from afar (`SkyDressing.Form`): a wind-worn arch hung with Driftvines (`archShare` 0.35, one in three broken), leaning needles with
  an End Rod alight on each (`needleShare` 0.3), or a cleft with Shelf Crystal along its floor (`cleftShare`). Broken stones trail behind them (`pebbles` 5).
- **The brood is guarded** (`WyrmEggBlock.guard`): break a wild Wyrm Egg in the sky and the nearest wild Wyrms within
  `skyLife.eggGuardRange` 32, `eggGuards` 4 at most, give their warning and turn on you. Wyrms near a brood rock keep coming back
  to it (`broodDrawChance` 0.4). Eggs a player set down, and Wyrms tended, named or leashed, stay out of it; so does Peaceful.
- **Sound**: each biome's own wind and far-off sounds, one mood sound for all four (`ambient.sky.mood`); a piece of music for each biome and
  one they share, high strings and far cries ([Sound and music](#sound-and-music)).
- **Advancements**: Where Dragons Go (enter the sky), All the Sky (all four biomes), The Nest Was Not Empty (break a guarded
  egg), A Star That Stays (use a Fixed Star).

### The dragons' sky (`skylife/`, config `skyLife`)
Rowen, 2026-12-22: the sky biomes should be dominated by dragons, with Wyrms flying up there; "all the sky biomes are the
dragon's domain". Every sky biome has both, seen as soon as a player is up there. It is their home, not a dragon domain in
the rules' sense: no breath, grounding or life value comes of it, and it does not depend on the domain below (the first
kill opens the sky, so a sky that emptied with its domain would be empty when players first see it).

| Most near a player | High Roost | Halo | Wyrm Cradle | Shoals | Moult |
|---|---|---|---|---|---|
| Veilwings (`sky_dragon`), by their nest | 1 or 2 | 1 or 2 | 1 or 2 | 1 or 2 | 1 or 2 |
| Wyrms | 5 | 4 | 8 | 4 | 3 |
| Elder Wyrms (rare), from the Elder Perch | 1 | 0 | 1 | 0 | 0 |

- **How rare a dragon is** (Rowen, 2026-12-22: "fewer dragons"; 2026-12-23: they come from a nest a player can destroy): no Veilwing appears at
  random any more. Each stretch of sky (`homes.veilwingStretch`, 1,024 blocks) holds one nest (`home/SkyHomes`), laid on one of its islands
  once that land is loaded: never the Elder Perch, a Halo or the Wyrms' brood rocks. One Veilwing lives there, or a pair
  (`dragonCoupleChance` 0.15). It is the same one each time: its wounds last, and tamed or slain it is gone. In the nest lies its
  **Brood Heart** ([The dragon](#the-dragon)): `homes.veilwingReturnDays` (20) in-game days later it calls another, unless a player has broken it.
- **The Elder Wyrm of the sky** is the one of the nearest Elder Perch, met about there and in the Cradle, with a heart of its own in the Perch and the same rule (`homes.elderWyrmReturnDays`, 20).
- **Veilwing** (`sky_dragon`, `SkyDragon`): a grown dragon at `dragonScale` 0.8 of the Eyrie dragon (a wild one is 0.6),
  with its own model (`scripts/models/veilwing.py`: a storm-blue hide, stars in its wings) and moves (`veilwing_anims.py`: heron-still on a perch, wide quiet glides). It appears 48-144 blocks off, the farthest ticking spot first, so it flies in rather than pops up.
  - It circles an island (`SkyLayout.landmarks`: crags, the Elder Perch, Halos, brood rocks, the larger islets), rolling
    into its turns, then moves to the next one near the player.
  - `dragonPerchChance`: it comes down and perches, the Elder Perch's nest most of all (`dragonNestChance`),
    one dragon to a perch. When it rises it sometimes
    (`dragonShedChance` 0.25) leaves a **Dragon Scale**: the peaceful way to earn from it, and what the nest's offering takes.
  - `dragonFeedChance`: it stoops on a school of skyfish (`#endoverhaul:sky_prey`), one pass. What it catches it carries off in its
    jaws (`dragonCarryTicks`) and eats on the wing; what gets away gets away, its jaws snapping shut on nothing.
  - `dragonPairChance`: it falls in off another's shoulder, and they fly together for `dragonPairTicks`, the one crossing over the other;
    half way through they change places, the leader rolling away over the other.
  - `dragonSleepChance`: on its perch it curls up and sleeps (`dragonSleepTicks`), until a player comes near.
    Awake, it raises its head at a player within `dragonNoticeDistance` (28) of its side, growls once and watches them; one who sneaks gets nearer unseen. Asleep, it lifts its head at them and opens an eye.
  - `dragonEscortChance`: it goes to look a player over, circling them. So does a perched one a player walks up to
    (`dragonWaryDistance`), once it has stood over them with its wings up and its beak clapping (`dragonWarnTicks` 50): back off and it lets you be. Stand still while it circles you (`dragonVisitStillTicks` 100, on level ground) and it comes down beside you,
    lowers its head and sniffs, for `dragonVisitTicks`; run and it is off. It leaves no scale after a visit.
  - It harms nobody who leaves it alone. Hurt, it hunts its attacker for `dragonAngerTicks`: it circles, and every
    `dragonAttackInterval` it draws breath (air streams into its jaws and its glow swells) and spits a dragon's fireball. After `dragonBreathsPerStoop` 2 of them it
    rears up, hangs there roaring for `dragonRearTicks`, and stoops for `dragonDamage` 8 at the spot its quarry stood on, the wind of its fall beating the ground up there (over open air, rushing past them): get clear and it
    misses, then labours back up for `dragonMissTicks`, slow and near. Below `dragonFuryBelow` half its health it stoops twice in a row. It gives up on whoever drops out of the sky.
  - Killed by a player: 1-2 Dragon Scales, 25% a Wing Membrane, at the killer's feet (it dies in
    mid-air), and no other comes to the players who were near for `dragonKillCooldown` (10 minutes): no farm. No boss bar, no gates opened, no domain. Ethereal: gone
    past `dragonDespawnDistance`, never saved unless named.
- **Wyrms** come in skeins of up to `wyrmSkein` 3 and swim through the open air (`wyrmSkySpeed`), fed as in a living
  domain: they shed, never starve or fall, and Wyrm Shadows gather by them. A Wyrm in the sky is never Destabilised.
  Now and then (`wyrmChaseChance`) one chases a skyfish through its school, for play: it never gets it.
- **Elder Wyrms** fly there without breath, ridden or not, so a tamed one is a way round the sky over a dead domain too.
- `SkyHold` is the one rule for all of it: the End, from `biomeBottom` up.

### New blocks (all have a use)
- **Dragon Slough**, **Slough Tatters**: see "The Moult".
- **Stormglass** (`stormglass`): a lit, slanted crystal; under more glass or a Lift Pad a straight shaft (`tip` false); light 9 while the domain below lives, 2 when quiet (any light keeps hostiles off in the
  End); natural clusters grow a block on a random tick at `stormglassGrowChance` while the domain lives, never past 3 tall.
  A Lift Pad set on Stormglass reaches `skyLiftReach` 320 (the Sky Lift: a permanent player-built way up). Drops itself.
- **Fixed Star** (`fixed_star`): slow to break, light 15, no drop. A stop you may choose, never one you are sent to
  (Rowen, 2026-12-22: it "FORCES you to go to them", so using one no longer sets a `StarLock`). Every Lattice trip shows the
  `latticeSky.maxStars` 6 nearest its way (`SkyLayout.halosAlong`, within `starRange`), white with four rays; look at one and
  jump to come out on the Halo's inner ring (`SkyLayout.haloLanding`), the only landing allowed on a sky island
  (`PositionalTravel.standable`). Using a star adds it to the ones the Lattice shows you from any distance (`KnownStars`, kept
  through death). Before the first dragon kill only a star you have used can be come out at (the sky chain); the others show dim.

### Runtime (`skylayer/SkyRuntime`)
- **Veil catch** (`veilCatch`): a fall through `veilY` faster than `veilCatchSpeed` 0.8 is held to `veilCatchFall` 1.0 b/t
  and lands with no fall damage. No effect is given (THEME: effects come from items and blocks).
- **The sky chain** (`skyChain`, `chainFloor` 256): the journey guideline, as a light touch on the existing chain. A
  survival player without `minecraft:end/kill_dragon` (slay any cluster dragon, or be one of its
  fighters when it dies) who glides above the floor is caught by
  the dragon's chain (`Grounding.chainGround`: elytra folded, drawn down, no fall damage) and the veil catch; a thermal
  only buoys them at the floor. Elder Wyrm riders and Lift Pads are not held: they are earned. Nor is
  anyone wearing a working Dragonwing Elytra, kill or no kill (Rowen 2026-12-22: guests in a shared world were pulled down on it).
- **Breath Thermals** (`thermals`): beside up to `thermalsMax` of the Roost's satellite crags, off the rim where no crag or causeway blocks the way up, 3 x 3 columns from
  `thermalBottom` 176 (the storm deck's top) to 4 over the crag. They look like a signal campfire's smoke (Rowen,
  2026-12-22: the first version, tall shafts of cyan light, looked bad and not vanilla): `ThermalSync` tells players within
  `thermalViewDistance` 288 of a Roost where they stand and which way they blow, and `client/ThermalView` keeps
  `thermalPuffs` pale puffs drifting up each. While the domain's dragon lives they lift anyone on foot by vanilla
  Levitation at about `thermalRise` 0.5 b/t, then Slow Falling (`thermalSoftTicks` at a time, renewed until they land or glide). While it
  fights (hurt within `thermalFightTicks`) the smoke sinks and they lift nobody: Slow Falling brings you down. Levitation
  doesn't move gliders and mounts, so those are pushed up at `thermalRise`, or down at `thermalDowndraft` 0.6 in a fight.
- **The Elder Perch's offering** (`nestOffering`): `nestScales` 3 Dragon Scales used on the nest (within `nestReach`)
  call the nearest wild Elder Wyrm, or the one that lives by this nest from wherever it is, to the offerer, tamed for
  `nestRideTicks` (a day), then it goes its own way. Nobody comes (and nothing is taken) while the nest is empty. The Dragon Scale sink the audit asked for.

### Ground below the veil (`skylayer/SkyGround`)
Heightmaps now see the sky's islands. Every run-time heightmap user (spawners, wyrm and elder wyrm heights, dragon
perches, patrols, lightning, chain drags, landings, First and Pilgrims, tours, the smoke test) goes through
`SkyGround.height` / `heightmapPos` / `chunkHeight`: in the End, a heightmap over `groundCeiling` is scanned down from the
ceiling; elsewhere it is the heightmap. World-gen scans that started at the build top (rough Wastes, Keeper dungeons,
Rift outposts) start at the ceiling. Structure placement reads the noise (`getBaseHeight`), which never sees the sky. Features and structure pieces that read
a live heightmap (`WORLD_SURFACE`, `OCEAN_FLOOR`) go through `SkyGround` too, since a neighbour chunk may already hold its
sky islands. Natural spawning (`mixin/NaturalSpawnerSkyCapMixin`) picks its y under the ground ceiling in the End, so
islands overhead neither thin the ground's spawns nor get any (the sky has its own spawner, `skylife/SkySpawner`); chunk-gen creatures read the ground's biome
(`mixin/ChunkGenSpawnBiomeMixin`), not the sky biome at the build top.

### Hiding it: the Starveil (`client/Starveil`, `mixin/LevelRendererSkyCullMixin`)
- Under `veilBottom`: chunk sections from `biomeBottom` up are not drawn (optional mixins, one for the vanilla renderer and one for Sodium), and a faint
  navy sheet (`veilOpacityBelow`) at `veilY` tints the sky. Where the cull can't run (Embeddium, or `veilCull`
  off) the terrain fog turns round under the veil and ends short of `biomeBottom` overhead (never nearer than
  `veilFallbackFogMin` 96), so the islands fade out and Sodium's fog occlusion drops their sections (checked with the
  tour under `-PwithIris`).
- In the band: the fog closes to `bandFogEnd` 32 in navy #0E2A3A, thickest at the sheet.
- Over it: a sea of pale cloud (`veilOpacityAbove` 0.7) in low swells (`veilSwell` 5), its patches fixed in the world. It
  runs out to `veilReach` 720 (or the far plane), climbs to the horizon and thins upward into the sky, and the air takes its
  haze colour (`veilAirHaze` 0.8), so it has no rim; the islands below show dimly. Under a shader pack it thins into the pack's own sky instead.
- The storm deck from over the veil lies under it (`Starveil.registerOver` draws the sheet after the deck): clouds within
  `veilCloudClear` 40 of the sheet, and far wall masses near the horizon, thin away, the rest show as one violet glow at
  `veilStormShow` 0.55. From below the deck looks as it always did.

### The drifting storm (`domain/SkyBanks`, `client/SkyStorms`)
Rowen, 2026-12-22: the dragon domain's clouds in the sky biomes too, at random, moving through all of the layers.
- Banks of the domain deck's own storm cloud, 4-14 storm cells heaped into a thunderhead `bankTallness` 1.7 times as tall as the deck's.
  `winds` 3 cross the sky at about `windSpeed` 0.07 b/t, each with at most one bank per `bankCell` 350 square at `bankChance` 0.75.
- Each bank also climbs and sinks through the whole layer (foot at y 308-412, `bankClimbTicks` 24000 up and back), so banks
  hang at every height; it gathers and thins away over `bankLifeTicks` 36000 and is rolled again elsewhere.
- **The storm sea** (Rowen, 2026-12-22: "domain clouds up top even when not in a domain, its the land of the dragons"): the domain's
  storm deck under every sky biome, over a living domain or not. The same banks, broad and close (`seaCell` 150 at `seaChance` 0.95),
  their feet at y 300-310 and their towers standing up to about 360 among the islands, with rents that show the veil. Its boxes grow
  coarser from `seaDetail` 0.35 of the drifting banks' distance on, at most `seaDrawMax` 28 banks are drawn, and `sea` turns it off.
- A pure function of game time, the same for every player, nothing sent. The server can ask `SkyBanks.density(x, y, z, time, params)`.
- They touch nothing (no effect, no damage); inside one the storm's violet fog closes to `bankFogDistance` 88. Seen only from
  over the Starveil. Clouds: Off hides them, Fast thins them.
- **They never wall off the islands**: boxes within `bankClearing` 64 blocks of the eye shrink away, so none stands as a flat face before
  you, and islands and creatures up to half of `bankLandShows` 280 blocks off show through a bank with `bankLandLeft` 0.4 of it left.
- Cost: a bank's boxes go to the graphics card once and are only moved; two banks a frame at most are made, or made again as the
  eye goes round them (`deckTimingLog` logs it). Under a shader pack they are built every frame, as the deck is. Config: `skyLayer.storms`. Tour: `scripts/tour.sh skyx-storms`; film: `scripts/tour.sh skyx-film` (frames in `run-tour/film/sky-*`).

### Shadows (Rowen's question)
The End has no skylight (`has_skylight` false), so nothing in the sky casts a shadow on the land below; light there is
block light only. A fake shadow was weighed: darkening the ground under islands at world gen bakes a shadow that stays
when the island is mined, and a client decal needs the seed (the client has none) or a server sync, plus a ground ray per
island, for a shadow that would be very soft 150-250 blocks down and is hidden under the storm deck over every Roost
anyway. Not built.

### Life in the open air (`skylife`, Rowen 2026-12-22)
Creatures that need no land, each group in its own patch of air (`SkyHome`). `SkySpawner` places them near players over the
veil, with a cap per sky biome, clear air round them and 48 blocks from an Elder Perch. Every number is in `SkyFlyersConfig`.
- **Skyray** (`Skyfish`, `School`): a small manta, in packs of 12 to 16 that fly as one V, `skyraySpacing` apart: each follows the path the first one took, so a turn runs back through the pack; the V narrows where islands crowd it and closes up when one is lost. **Moonfish**: a see-through bubble with a small
  fish in it, in round clouds. A school swims a loop of its patch, turns from islands, and scatters from anything in
  `#endoverhaul:skyfish_flee` (dragons, Wyrms) or when one is hit. These and the Skylance are in `#endoverhaul:sky_prey`. Raw Skyfin (not the Moonfish, which is all air); Bone Meal or a Phantom Membrane, sometimes.
- **The Moonfish plays** (Rowen 2026-12-22: "a more whimsical death effect and probably idle"): between swims it blows a
  bubble of its own, rolls belly up, chases its streamers dizzy, or the small fish in it swims laps. Hurt past holding, it
  hiccups up until it pops into a ring of little bubbles (`sky_bubble`); the small fish blinks, swims up and is a star.
  Clips: `scripts/models/skyfish_moods.py`; film: `scripts/film.sh moonfish`.
- **Skylance** (Rowen 2026-12-22: "maybe one more high and low fish type"): the high one. A silver blade with a long bill and a tall sail,
  in ranks, commonest at the High Roost and the Wyrm Cradle.
- **Gloamfish**: the low one. Small, near-black, with a pale lamp on a stalk; only in the deep void, only along its undertows. Raw Voidfish; Bone Meal or a Glow Ink Sac, sometimes.
- **Knucklebone** (`boneshoals/SkyCrabs`, config `knucklebone.sky`; Rowen 2026-12-23: "the sky biomes should have those little crab guys"): the Bone
  Shoals' crab, on the islands. The one kind here that needs ground, and the one that may live by an Elder Perch: `groundTries` 40 spots round its patch of air, and one with bone in the same
  16-block cube wins, since its house is a dragon's bone. So most live by the Old Bones and the meals of the High Roost and among the Wyrm Cradle's
  nests (`capRoost`, `capCradle` 6), fewer elsewhere (Moult and Shoals 3, Halo 2). Its hoard is of the sky (`gameplay/knucklebone_hoard_sky`:
  slough, membranes, Stormglass, a Dragon Scale one time in five). It looks up at each dragon that goes over, then shuts itself in.
- **Variants** (2026-12-23): the Gale Scutter, Storm Shardmole and Eggshell Knucklebone live on the islands too (`variant/VariantSpawner`; docs/12 "Variants").
- **Company** (`alive/FishCompany`, Rowen 2026-12-22: "i want these mobs to feel ALIVE"): a skyfish starts when you come near without
  sneaking, looks up at what passes over it, greets one beside it, and now and then starts a game that those round it join.
  It only shows, and never steers. Numbers: `mobLife.fish*`. Clips: `scripts/models/skyfish_moods.py`, `fish_moods.py`; films:
  `scripts/film.sh fish-skyray shoal-skyray` (any skyfish or water kin but the Moonfish).
- **What a school is for** (`Slipstream`): glide with three or more within 9 blocks and Skyrays push you on, Moonfish lift you,
  Skylances push you on while you look up. Three Gloamfish slow a fall in the deep void, gliding or not.
  It shows (Rowen, 2026-12-22: "give an effect so its obvious"): Skyrays give **Slipstream** and Moonfish **Buoyancy**, status effects that last
  `carryTicks` past the school, and `client/CarryView` draws threads of light off your wingtips and theirs, or their bubbles streaming up
  round you, with a sound as they take hold and, for Slipstream, a wider view (`carryView`).
  A school lives its own life (Rowen: "the damn mentas just follow you"): it never turns after a glider. One flying its way
  within `escortRange` it hurries along beside, on its own loop, for `companyTicks` 120 at most, then not again for `companyRest` 900.
- **Migration** (`migration/`, config `migration`, Rowen 2026-12-22: "long distance migration patterns baked into the map so the
  player can use those (for the rays) the fish can have shorter ones"). Routes come from the seed alone (`MigrationMap`), planned
  off the server thread and bent clear of every island (`RouteFinder`, dynamic programming over places beside and over the line).
  - *Flyways* (Skyrays): one east-west and one north-south line through every `flywayCell` 3072 square, for ever. Each runs one
    way, its neighbours the other. The two of a square cross at a waypoint: over a Halo's Fixed Star, off a High Roost's rim, or
    in the open; `flywayY` 398 there, dipping toward the islets between. Five skeins of 18-27 share each stretch.
  - *Rounds* (Moonfish): a closed loop of 340 to 650 blocks round a group of islets, in most `roundCell` 640 squares with any.
  - *Climbs* (Skylances): up to `climbs` 4 to each stretch of flyway, a loop of 340 to 590 blocks with its foot 9 blocks over an
    islet and its head on the flyway, running the same way there. The way onto a flyway without rockets.
  - *Undertows* (Gloamfish): in most `undertowCell` 384 squares with an open shoal, a loop of 240 to 560 blocks at about y -42 that comes
    up over one shoal (`DeepAir`: the deep layer's own maths, no island overhead, clear of Tearspouts and the Hanging Waters). It
    catches whoever falls into it (from `catchFall` 0.65 a tick, so a jump on the shoal is left alone) and bears them round until they land; sneak and it lets go, and for `wakeDepth` 26 blocks under it they fall gently, unhurt.
  - *Schools*: where each is comes from the world's clock, so they travel unseen; `Migrations` brings one into the world 48 to
    128 blocks from a player and lets it go at the ticking world's edge. Nothing is saved. They fall in beside a glider going their way.
  - *The current*: within `currentRadius` a glider looking along it is pushed on (1.0 b/t on a flyway, about 20 blocks a
    second: slower than rockets, but free), held at its height and drawn gently in. Skyrays by you push on to 1.5. Mounts are not carried.
    Through a First-sight glass `client/MigrationView` draws all of it
    as pale streaks; the bare eye gets only a small puff of wind now and then within `puffRange` 22 (Rowen 2026-12-22: "make sure migration
    routes arent visible without first sight", "maybe some tiny effects ... but not the whole path"). `/endoverhaul locate migration` finds the nearest.
- **Onlooker flocks**: one full-size eye and small ones (0.4 to 0.7) circling together. They stay with their flock: no beds and no sculk, but a death in their sight is set into a stone, and hit one and the flock fires.
- **Puffwisp drifts**: 6 to 10, the plain ones 0.5 to 1.3 in size, 75% with one or two giants (`giantChance`, `giantsMax`), 5 to 9 times the size. A giant throws up what lands on it (sneak to sink through) and any glider
  who flies into its sac, still gliding (`glideBounce`, Rowen: "big jellys let you elyra bounce"; about 30 blocks up), spares
  the fall, and pops into 8 more Breath Gel. No lead, no breeding. A giant has clips of its own (`giant_*` in `scripts/models/puffwisp_anims.py`): it swims a slow stroke of the sac at a time, takes three seconds to come about, and hanging still it winds up its tendrils, rolls on its side or swells and lights.
- **Wandering Liths** (`lith/LithRoute`, `SkyRoutes`): the sky is cut into 448-block squares, most with one Lith, on a
  closed winding loop about 1100 to 1700 blocks round that calls at 2 to 5 islands and climbs over the rest. Planned from the
  seed alone, off the server thread. Ride it; brought down with a rider aboard, it lasts to its next island.

### The Elder Aerie
The High Roost's dungeon (Rowen 2026-12-22: "some structures or dungeons up in the sky are necessary", and of its three
shapes "maybe all of those"). `skylayer/SkyAerie`, config `skyLayer.elderAerie`; one beside the main crag of every Roost by
default, over a broken causeway, clear of the other crags, the thermals and the Eyrie. `/endoverhaul locate aerie`.
- **Hanging Ribcage**: an elder's ribs hung under a crag. Its backbone is the stair: from tusks on the crag's top, or from
  the causeway halfway down, past two smaller nests (one with the hoard, one with the eggs) to the great nest, whose vault stands in the elder's jaws.
- **Hollow Crag**: a hall behind a mouth of teeth, ribs along its walls and two dens dug out of its
  sides, one with the eggs and one for the hoard. A back door cut square through the rock leads to the haulers' yard in its outer face. A Driftvine hangs down a shaft in the roof, on either side, under an arch of bone.
- **Claw Crown**: an open nest in nine great claws, two broken and one never finished, with bone bridges to six perches; which hold
  the eggs, the yard and the hoard changes, and the bridge to an empty one has sometimes fallen.

No two of a form are laid out alike (Rowen 2026-12-22: "vary it up"): the seed picks which nest or den holds what. Three in
four (`aerieHoardChance` 0.75) keep a hoard, a cracked vault with the trial halls' modest loot, in a den, a nest or on a perch, with a small heap of plunder round it (scales, Hoard Crystals, city purpur) that is there without the vault too.

Who made it and who was made to: [docs/23](#who-made-the-dungeons-and-who-lives-in-them-now). Every Aerie has the haulers' yard (`SkyAerie.yard`: paved, square to the world, a gantry
and its last load, the urns), and by `aerieCaptiveChance` (0.6) one of the Yoked still in it, held by the domain the Roost hangs over.

The arena floor lies one of three ways in any form (`SkyVolume.relief`, up to `aerieRelief` 3 blocks, a block a step): wallows
worn either side of the core, furrows raked in from the way in and past it, or the ridge an elder pushed up lying coiled. A
gust passes over a hollow two deep.

The Trial Core stands in the great nest and the Trial Vault across from the way in. Themes `elder_aerie_alive` (Wyrms, gusts
and updrafts) and `elder_aerie_quiet` (Crawlers and Endermites, falling bone); the Stormglass there is bright or dim with the domain. A
Wyrm in a wave is provoked by the core (a calm one has a target and does nothing). It pays no Threshold Keys.
The whole Aerie is worked out once as a small block volume and cached; each chunk writes its share. Everything in it stays
above y 325, out of the storm's foot. `SkyAerieTest` walks each form from the main crag to its core, vault, hoard, eggs and urns.
A causeway of the Roosts never misses a slab where the leap over it would be up or down more than a block. Where it ends, feet have worn a way down through
the crag's rim, a step a block with sloping sides and nothing lying in it, so every one can be walked both ways.

### Ruins in the Shoals
`skylayer/SkyRuins`, config `skyLayer.ruins`; `/endoverhaul locate skyruin`. A chain of islets has a ruin a few stepping stones
off its largest one by `ruinChance` (0.33, where there is room: about one every 420 blocks), never in a Roost or a Halo.
- **Torn Tower**: three storeys of an End City tower on the ground it tore loose with, each slid a block off the one under it,
  its far corner ripped open and drifting beside it in lumps. Stairs wind up inside to the tower's own vault, cracked by the fall, with a city's treasure on the open top
  floor (`chests/torn_tower`); two Shulkers (`tornTowerShulkers`) wait on the way, and by `tornTowerWickChance` (0.5) a Wick is still chained at the top, which
  only a hand opens. Claw marks run down the wall by the tear, a bridge's stub sticks out of the middle floor, and what stands on that floor shows its use.
- **Slipped Mooring**: an islet a great chain once held. The chain hangs from a pin through a shaft in it, its last link still
  clenched round a piece of what it was tied to. A Driftvine is the way down and back up; two of the First's Urns
  (`mooringUrns`, `pots/slipped_mooring`) and Hoard Crystals lie there, in what is left of a well. A landing stage points at the nearest fixed star. A brick ledge square to the vine's top is the way back out. Only on islets high enough for three links.
Like the Aerie, a ruin is worked out whole once (`SkyVolume`), cached, and each chunk writes its share. `SkyRuinsTest` walks from
the islet to each vault and urn and back. Tour: `skyx-ruins`.

### The Starward Observatory
`skylayer/SkyObservatory`, config `skyLayer.observatory`; the Halo's dungeon, one under every Fixed Star by default
(`observatoryChance`). `/endoverhaul locate observatory`. The First read the sky here. A stepped bowl hangs inside the inner ring, 19
blocks under the platform: its floor is a star map (constellations of Shelf Crystal joined by slate), twelve pillars stand round
the rim for the hours, one side has broken away. Two broken bands of an armillary sphere and four worlds stand round the star
overhead. A stair winds down from the spoke, so a trip to a Fixed Star lands a player on the way in.
The floor lies one of three ways (up to `observatoryRelief`, 3): a dial, each hour a step higher from the glass round both sides
and down again; orbits, a ring of raised floor and one of sunken round the core; or benches that climb toward the glass.
Two or three side rooms (`observatoryMinRooms`, `observatoryMaxRooms`, 0 to 3) are cut into the bowl's tiers behind arches. The first is
the chart room, with the sky in crystal on one wall, a count of dragons in obsidian on the other and a cracked vault (the trial halls' modest loot);
the second is where the watchers stood, a niche each round a dry well, with a free Stilled in one by `observatoryWatcherChance` (0.8), which keeps within `stilled.watcherRadius` (3) so it stays out of the fight; in the third lies a star
that fell through its outer wall, Hoard Crystal in its rock. Why: [docs/23](#who-made-the-dungeons-and-who-lives-in-them-now). Where they open varies a little.
The Trial Core stands on the map and the Trial Vault under the great glass, across from the stair. One theme,
`starward_observatory` (Halos lie outside every domain, so there is no alive and quiet): Shellless Shulkers (not Shulkers: their bullets float a player out of the open bowl and the trial fails) and the Stilled who kept its watch,
a Shellward last; crystal falls from the sphere. Its Glare can only be hidden from, so four sighting stones stand on the map, each notched
where a star was lined up, a few steps from nearly anywhere in the fight (`SkyObservatoryTest`). It pays no
Threshold Keys. `SkyObservatoryTest` walks from the landing to the core, vault and urns and back up. Tour: `skyx-observatory`.

### Not built yet
A First-sight map from the Halo, Wing Membrane shedding at the Roost,
Stormglass as a Wellkeeper ask / well offering, and seeing the Fixed Star through the veil with First-sight.

### Tests
Unit: `SkyMoultTest`, `SkyLayoutTest` (biomes by height, crags in their footprint and clear of the Eyrie, shapes stay in their chunk and in
the sky band, all that hangs, stands or is poured on an island is held there, Halos only in the wild Wastes, an empty chunk costs nothing). `MigrationMapTest` (every route is open air, runs on from leg to leg and is the same each time). `SkyRoutesTest` (loops are open air end to end and call at real ground). Game tests: `MoultGameTests`, `SkyLayerGameTests`, `SkyFlyersGameTests`. Smoke: the
sky layer check in `SmokeTest`. The dragons' sky: `SkyLifeGameTests`, and the slain-domain smoke check (a Wyrm in the sky is spared).
Tour: `scripts/tour.sh skyx` (`skyx-life`: who a player finds in each sky biome; `skyx-fly`: skyfish, flocks, drifts and Liths up close; `skyx-dress`: what is on the islands; `skyx-migrate`: the routes, their schools and a ride on one; `skyx-moult`: the Moult, whole, walked and shed in; `skyx-aerie`: the Elder Aerie in each form).

## Who made the dungeons, and who lives in them now

dungeons for the things that made and or lived in them ... These aren't just boxes to kill creatures. Something at some point in time must
have made these and or still inhabits these."_

Every dungeon answers four questions before it is built: **who made it, what for, what happened, who is there now**. Its rooms, its wear and its
fight follow from the answers. None of it is told in the game: no sign, book or tooltip explains it (the strongholds' survey books excepted). A player who only
looks should be able to say "they hung their lamps to dry here, and something else nests in it now". The history is [docs/13](#lore);
this page only says what each place adds to it. The deep layer's and the sky's dungeons have their own sections, written by whoever builds them.

### How a place shows it

- **The work room.** One room on the way in, where the thing the place was for was done: its benches, tanks, racks or moulds, some still loaded. You walk
  through it, so nobody misses it.
- **The Trial chamber is that work at its largest**, not an arena: the propagating beds, the casting floor, the long hall of niches. What stands along its
  walls is the same work again. The middle stays open, because that is where they worked too, and because a fight needs it.
- **The side rooms fit.** A forge has cells, for what it chained. A ropewalk has a store and no cells. A shrine stands only where the First or the city builders kept something of their own, never in a workshop of the Overworld's builders.
- **What happened** is in the walls: a water line, soot, one end dropped, a lid pushed aside.
- **Who is there now** has a den of its own, and leaves its traces all over: webs and Crawler Sacs, blocks set down out of place, puddles. The fight's
  creatures are always the ones that live there (one side a trial, docs/11).
- **Alive or quiet** (docs/11) is another chapter of the same place, not a palette: where the dragon still holds the ground the work looks laid down an hour ago; where it is
  gone the place has dried out or gone dark, and somebody else may have moved in.

### The makers

| Maker | Where one sees it | What they left |
| --- | --- | --- |
| **The First, while they were setting** | End Stone Brick and Void Slate under the islands, purpur where they learned it. Early work in ground that held still, made by hands that were beginning to stay shut: it starts careful and ends rough | what they needed to go on (a cistern, gardens, light, rope, a road) and places to put what they lost |
| **The city builders** (the same First, later) | purpur, amethyst, purple glass | what a city needs under and round it |
| **The Overworld's builders** | stone brick at home; in the End whatever lay about: End Stone Brick, purpur and well rims taken from the First's work, with chain, obsidian and Eyes of their own | survey shelters, the Keepers, the Shellwards, and the Trial Cores and Vaults they set in the First's halls |

Who lives there now: **Crawlers** (they came down with the dragons and take any dark place with a wall to hang from), **Endermen** (they made the place, and
come back to it without knowing why; they still carry things in and set them down), **Shulkers** (they moved in once a place had walls, and guard it as their own; nobody posted them), **the Keepers' own**
(still at their posts), **Tear Cubes** (the First's liquid, gone bad and got up).

### The trial dungeons

| Dungeon, ground | Made by, for | What happened | Now | So |
| --- | --- | --- | --- | --- |
| **Hollow Pith**, Chorus Grove | The First, to graft chorus until it would stay where it grew: the first wood that could be built with | Their hands closed on the knife and would not open. The last grafts grew on by themselves | Alive: Crawlers, in the beds. Quiet: Endermen, standing over beds that no longer need them | Grafting benches of moss behind pith rims, a press; stock laid by |
| **Drowned Cistern**, Breath Fen | The First, to settle their own liquid before it went to the wells | Nobody came to draw it off. It held too long and wore out to void tears in the tanks | Alive: the tears got up (Tear Cubes). Quiet: the tanks have mostly drained; Endermen come to the empty tanks | Settling tanks, a water line round every wall, moss to the line and dry stone over it |
| **Sporehall**, Duskcap Forest | The First, to grow light: duskcaps on racks in the dark, for halls that had none | Nobody came to pick them. The racks overflowed and the floor went to mycelium | Crawlers and Endermites, fed by it | Racks of mycelium two high, sprouts spilling off them, stems for pillars |
| **Fallen Spire**, End Wastes | The city builders: the footing and guardroom of a tower | The ground let go under it once, and the tower came down into its own cellar | Shulkers that moved into the guardroom, and the Stilled, still there | Purpur thrown about, half a stair up a wall, a round window lying in the rubble |
| **Keeper Chain-Forge**, Obsidian Wastes | The Overworld's builders, to make the Threshold Keepers where the obsidian was | They left when their count of the islands was done. One Keeper was never finished | Alive: Shellwards and Chainbound Crawlers at their posts. Quiet: Chainbound Crawlers nobody unyoked, and the wild ones that came in to them | Cold hearths under soot, a quenching trough, chains from the ceiling, a Keeper's body hung in its chains with no Eye in it; cells for what they yoked |
| **The Long Road**, Ribbons | The First, once their paths stopped ending in air and could be walked twice: a halt between two wells | They kept walking it after they had forgotten where to | Endermen of every kind, still walking it | Benches along the way, a cairn with a light for each stage, an urn left for whoever came next |
| **Wayfarers' Ruin**, any other ground | The Overworld's builders: a survey shelter | The survey moved on, or did not come back | Alive: Shulkers that lost their city, and their shells. Quiet: Crawlers | The cluster laid out in the floor in stone, a reading stand with its book gone, stores against one wall |
| **Shulker Hive Spire**, Crystal Shelf | The city builders: where shelf crystal was cut for a city's lamps | The city stopped sending for it. Shulkers moved into the empty niches and bred | Shulkers, a niche each. Where the dragon is gone (**Hollow Geode**) the crystal has grown over the works, and Chime Crawlers and Endermites have it | Raw crystal stacked by the wall, cutting blocks, cut lamps set aside |
| **Drowned Curtain**, Void Kelp Forest | The First: a ropewalk. Tendrils twisted into cable, to moor what still drifted past the edge of the held ground | Then that ground held too, without it | Crawlers, who have strung it with their own | Posts down a long room with the last cable still on them, coils and bales of tendril |
| **Sunken Reliquary**, First Margin | The First: where they set down what their hands could no longer use, each its own niche | They forgot which was whose. Then they forgot the place | Endermen, who look for something in it | Walls of niches, some sealed, some with a light, some emptied and what was in them set on the floor |
| **Upturned**, Inverted Shelf | The city builders, to learn building where up is down before they trusted a city to it | They learned enough and left it as it was | Shulkers, who never minded which way up they are | A room laid out on its ceiling: benches, lamps and a paved way overhead, and a floor trimmed like a ceiling |
| **Chime Warren**, a Crystal Hollow | The First: a tuning hall. They sang the crystal until it held a note, and the wells answered it | They lost the voice for it | Crawlers, who hunt by what they feel through the crystal | Chimes on chains, from long to short, stands of calcite, crystal grown over the ones left standing |
| **Lantern Crypt**, a Lantern Hollow | The First who could still walk, for the ones who had set for good | The one who laid out the last had nobody to lay them out | Alive: Crawlers. Quiet: Endermen; one bier is open and empty | Biers in rows, a light at each head, the last ones plain |

In the Chain-Forge, the Wayfarers' Ruin and the City Undercroft a Shellward may still mind the store (`dungeons.halls.storeWardChance`, 0.5): the
Overworld's builders made them, and left them wherever they set a trial. So a Shellward may stand in any trial place on or above the islands, but not in
the Strayed Halls or the Drowned Reliquary: they carried their Cores that far, and left no guard.

**The trials are later than the halls.** The Overworld's builders set the Trial Core and the Trial Vaults, whoever built the place round them. Where the
hall is the First's, the Core may look like what it is: something put down in the middle of another people's work.

### The other dungeons on and in the islands

| Dungeon | Made by, for | What happened | Now | So |
| --- | --- | --- | --- | --- |
| **End City rooms** (no dungeon; docs/10) | The city builders, for as long as they could still work: a yard, a loft, and at the last a place to be stood in | They set one by one, and whoever still could stood the others in their places and walled some up | The Stilled, the Wicks, the Shulkers, sometimes a Shellward by the treasure | Stock for walls nobody built; places between pillars, some closed, some empty with the irons left hanging; a chorus bed at the windows, with the caged Brewer that worked its chorus or a model of the next tower; a ship's spare masts and cable |
| **End City roofs and bridges** (no dungeon; docs/10) | The city builders: chorus tended in beds, the next storey, a mast for the ships that came | They stopped between one stone and the next. No ship tied up again | Nobody; the chorus grows on | Chorus in brick beds; walls that step down to a single course, and a crane with the stone for it still hanging; seats that look out from under a mast |
| **End Ship** (no dungeon; docs/10) | The city builders: to carry their wings, their stone and those who could not walk any more from one city to the next | Each came to one city too many. The last cocoon opened with nobody left to take the wings | Shulkers; a Brewer, still in its cage | A sail like a moth's wings, a cable let go; and the hold: a row of split husks and one cocoon untaken, or courses for a wall nobody met it to build, or standing places with their irons |
| **City Undercroft** | The city builders: the yards under a city, where its ships, gardens and moths were raised | The last ship was never finished, and the last wings opened with nobody left to take them | Shulkers; the Stilled, who come down in the trial and still cannot stop | A masons' yard: purpur half sawn on its trestles, courses stacked ready for a wall nobody needs (docs/10) |
| **Eyrie Spire** (no dungeon; docs/05) | The First, for the dragon that held them. Shelter at first; later nobody remembered agreeing | It tore the tower in two; its upper half never came down | The dragon, on its nest behind it | A yard beside the forecourt and the two rooms tell one of three stories (`structure/SpireStory`), below |
| its three stories | **The tenders** gathered what it shed. **The held** stood in irons at its door. **The builders** were still at work on the horn | They left the rows half sorted. One faded where they stood, one broke loose. The stone was never set | Nobody | Scales in rows by size, the best on a stand with an urn; three posts with an iron each, sculk at the second, the third chain broken; purpur in stacks, the horn's curve set out on the paving, one pylon three courses high |
| **The Eyrie's landing** (no dungeon; docs/05) | The First: a court where every gate of the cluster came in. They laid it in the good years, beside a dragon that was already there | It raked the court and had them chain the gates | The dragon, over it | One walk through all the gates, kerbed in purpur, a path in from each to the portal; three furrows of its claws through the paving, scorched at the bottom |
| **The dragon's hill** (no dungeon; docs/05) | The First: a stair up to the nest, to tend what lay there and carry its hoard in | The bridge from their tower to the stair broke with the tower, and nobody mended the stair after them | The dragon | Treads between purpur kerbs from the ground to the breach, worn, three claw furrows across them; the broken bridge ends right over it |
| **Crystal Cathedral**, Crystal Shelf (no dungeon; docs/11) | The First, round a crystal that already stood there, to sit by its light and learn to see by it | They sat too long. The crystal went on growing, over the ones who stayed and out through the wall | Nobody one can still see | Seats round the crystal's foot, all facing it; those by the door left empty, the inner ones under crystal; one side of the wall burst outward; a stair so they could look from the top too |
| **Waymark Arch**, End Wastes (no dungeon; docs/11) | The First: a sign on an arch that stood there already, so that whoever had gone out could find the way to a well | The ones it was for stopped going out. The paving wore away from its ends inward; most of the lamps still burn | Nobody | Purpur collars round living rock, a lamp hung in the opening, an arrow that points at the well both on the ground and on the crown; a bench and an urn by one leg |
| **Wayfarers' urns**, four thin biomes (no dungeon; docs/11) | Ones of the First who had gone out, each for the next who came by | They rested, left something and walked on | Nobody | The urn and its cairn, and what they did while they sat there: a seat on the Ribbons, tendril mats stacked in the Void Kelp Forest, a bed of sprouts in the Duskcap Forest, and in the Margin a row of smaller cairns, one for each who walked along |
| **The bridges from well to well** (no dungeon; docs/11) | The First: one road over the void, so that a beat heard at one well could be answered at the next | It broke span by span, and nobody was left to mend it | Nobody | Pylons in pairs, caps level from stone to stone; paving between purpur kerbs; at each end the foot of an arch, broken off |
| **Waypost**, Ribbons (no dungeon; docs/11) | The First: a stair and a light where one strip of their road passed over another | Some they never finished; in others the light went out and nobody lit it again | Endermen, still walking the road, who carry off its stones | Careful at the foot, rough at the top; a bench and an urn for whoever came next; roof stones still stacked, or lying where they fell |
| **Waystone, the way out** (no dungeon; docs/06) | The Overworld's builders: where they sent parties off to the trial grounds | The parties went, one stone set up for each; nobody came to take the stones down | Nobody. The lamps still burn | A stage under an arch, meant to be seen from the arrival room; stones along its front edge |
| **Waystone, the Keeper's stand** | The Overworld's builders: where a Keeper stood chained until its post was ready | It went through the gate, one chain torn off and trailing | Nobody. The Keeper is at the other end | An empty niche of its size, one chain whole, one lying toward the gate |
| **Waystone, the First's ring** | The First: a door to a well, with a well's rim laid round it | They went home by it, the ones who still could | Sculk where they stood | A rim, ribs bent over it in their late stone, a cairn pointing the way |
| **Keeper's dungeon** | The Overworld's builders: a strongroom for the Rift Gates, and a post for one Keeper | They never came for the gates | The Keeper and what it was given | The way a guard would lay it out: one door, a cell, a hall, the vault behind the Keeper's back (docs/03) |
| **Rift Crypt** | The First: a tomb round a gate, for the ones who set for good, or died, on the way to it | The gate stayed lit | Shulkers and Endermites | They were laid with their heads toward the gate |
| **Threshold Stronghold** (Overworld) | The Overworld's builders: a survey station | They went through and did not come back; the deep ones were sealed first | Pillagers, who want what the charts show; silverfish in the deep ones | Survey rooms in the order the work was done (docs/03) |
| **Strayed Halls** | The First, before the dragons: a hall in their own geometry, where a door led wherever they meant it to | When the ground set it tore loose, and its doors lead nowhere anyone means | Whatever the cave it hangs from let in | Rooms that were one hall, with a use each: the store, the way, the hall itself (docs/21) |
| **Arrival rooms** (no dungeon; docs/03) | The First: a hall to come in by. Then the Overworld's builders, who set their return frame in its floor and used the hall for what they needed | The builders went on or went home, and left what they had been doing (`structure/ArrivalStory`, one story a room), below | Nobody. It should feel like that | The First's pilasters, apse and medallion, and among them the builders' plain work, always off the way from the frame to the door and the gate |
| its three stories | **The masons** took down the First's pilasters for stone and were lifting a second frame. **The surveyors** measured the cluster from here. **The ones who waited** kept the packs of a party that had gone on | They stopped with the chain still down over a frame stone. They took the book and left the rest. Nobody came back for the packs | Nobody | A post and arm over the broken frame, stock and pillar drums, a frame stone on the bench; the cluster laid out in the floor with a light under this island, a stand without its book, a sighting staff; packs on stones by the door, one stone empty, a light for each who went and one never stood up, a grave |
| **First's quarry**, Obsidian Wastes (no dungeon; docs/11) | The First, held: obsidian cut for the towers round the Eyries | The dragon the last pillar was for died | One of the Peeled, on the floor | Terraces and a stair, a purpur mast to lift by, a finished pillar still on its rollers |
| **The towers round an Eyrie** (no dungeon; docs/05) | The First, held: quarry obsidian with an End Crystal on top, for a dragon that spends itself holding ground | They stand while the dragon does | Nobody | Plain shafts, square to the world; a crystal is to a dragon what a well is to them |
| **Ender Relay shrine**, Wastes (no dungeon; docs/10) | The First: a pocket of the dark between two wells, to leave a thing in at one and take it out at the next | They stopped going from well to well | Nobody | One Relay on obsidian in a round of pale brick and purpur, two lamps before it and often an urn somebody left |
| **A well's court** (no dungeon; docs/07) | The First at that well, still at it | Nothing yet. Near the domains it is failing; far out it is the grandest thing they have | The First | Standing stones, cairns and a rim. No house, no street |
| **Arrival courts** (docs/03, docs/07) | The First: where they came back to from the Lattice, by a gate once they could no longer step through by themselves | The gate fell flat and nobody raised it | Nobody | Standing stones, sculk where they waited, the frame lying in the paving |

### The deep layer

Islands that could not carry the second land sank with their wells still lit, and some of the First would not leave them (docs/13). That much is the
history. What each place below adds to it is Claude's choice (2026-12-23), made to fit it.

| Place | Made by, for | What happened | Now | So |
| --- | --- | --- | --- | --- |
| **Drowned Reliquary**, at every Deep Breach's landing | The First who stayed on one sinking island: a niche for each of them that faded, with a patch of their sculk and a light | There were fewer hands for each niche, until one was cut that nobody was left to be put in. Long after, the Breach broke in at that end | Alive: Endermen, of the people who made it: those who stepped across to another stone, and come looking for the ones who stayed. They set End Stone down before the empty niches. Quiet: Crawlers have moved in too | You walk in at the last day and on to the first |
| **Sunk rings**, Hushed Shoals | The First: a stone each, round the well that had sunk with them | They stood by it until they faded. One went away | Sculk, which still carries every sound to the well | Seven places, six filled |
| **Drowned cairns**, Hanging Waters | The First, to mark a well | The well's island sank and the water closed over it | Fish. The light still burns, and their urns still stand in the well's mouth | Cairns round a well with urns in its mouth; other marker stones far out in the water, round no well |
| **The skull**, Bone Shoals | The First who had served this dragon, who kept what was left of it as they keep their own dead | It fell, and they came down after it. They stopped coming long ago | Knucklebones, and the last breath in the bones | Six urns stand close together in the brain case, the middle one with what they took from the marrow |
| **Fallen crags**, deep shoals (nobody built them; docs/21) | Pieces of the islands above | They broke off when a hold let go | Whatever came down on them | Ground that does not match the stone it lies on |

**The Drowned Reliquary, room by room** (`under/ReliquaryPlan` where things are, `under/ReliquaryBuild` what they are made of, `under/DrownedReliquary`
placement; config `deepBreach.reliquary`):

- **The broken end.** The gallery's newest bays, open to the landing: a roof torn off, a fang from the Throat through the floor. The last niches
  here are only marked out on the wall, the ones before them cut and empty, some with an End Stone block an Enderman set down.
- **The gallery**, `galleryBaysMin` 5 to `galleryBaysMax` 7 bays of niches in two rows. The pale stone they had brought down from the island's top ran out: by the well all of it is
  End Stone Brick and purpur, outward it goes over to Void Slate a few courses at a time, and the carving gets plainer. Candles grow fewer with it. One bay's roof has often come down (`roofFall`).
- **The carvers' room**, off the gallery: the last pale stone in a stack, sills nobody set, a niche front half cut, a shelf of candles and urns meant for niches. A Cracked Vault stands among them.
- **The well hall**, where they began (`hallRadius` 11): ribs and what is left of a dome (`domeLeft`) over the well, a taller niche for each of the first four, small ones all round.
  The Trial Core stands where the well's heart was and the Trial Vault in the first niche of all. Its floor lies one of three ways: in steps they sat on, sunk on one
  side, or with a channel of Void Tears let into it.
- **The last ones' room**, off the hall: cut from bare rock, since by then nobody built. Seven seats in a ring. Sculk sits on six. A Cracked Vault holds what they had with them.
- **The old front door**, across from it: a court with two pylons, and the stair down from the island's top. The island is gone and the stair ends in the air.
- `sink` 3 blocks under the landing slab it lies on its own keel of rock, so it hangs in the void like the shoals do.
- The fight is for iron gear: most squads that name one creature keep to one (`"fixed"`), and the pairs come late in a wave. The bot, which never dodges, died 12 times in iron before that and 6 and 7 times after.
- Checks: smoke `Deep: Drowned Reliquary` (one with each floor, every room on foot from the catch pool), tour `deepx-rel`, bot `scripts/play.sh reliquary`.

### The sky

Up there two hands show side by side and are never mixed. **The dragons' own work is round**: raked, worn and woven, with nothing square in it. **The
First's is square** to the world, level and coursed, even where it was built for a dragon. How they are built: [docs/22](#22-the-sky-layer). The
Observatory's story and the mooring's are Claude's (2026-12-23), open to change.

| Place | Made by, for | What happened | Now | So |
| --- | --- | --- | --- | --- |
| **Elder Aerie**, High Roost | An elder Wyrm, for its brood, by claw and weight. The stone it could not grow was hauled up by the First it held | The elder went on or died; its kin kept the nest. Most of the haulers faded where they stood | Alive: Wyrms. Quiet: Crawlers and Endermites. In the yard, sometimes, one of the Yoked nobody let go (its irons open when the domain's dragon dies, or to a pickaxe) | Nests with rims of woven bone, a midden, scorched floor, cots where Wyrms lie. Beside them the haulers' square yard: a gantry with the last load on its chain, stone stacked and never used, their urns |
| its three shapes | **Hollow Crag**: where one lay so long that the rock is its shape. **Claw Crown**: claws the First built for it, course by course. **Hanging Ribcage**: where an elder died | In the Crown two claws broke and one was never finished | In the Ribs the living still lay their scales at the dead one's jaws | In the Hollow Crag the haulers cut a back door, one of them wide and three high, and stood in four stalls with a shackle in each; in one somebody faded |
| **Starward Observatory**, Halo | The city builders, once the dragons' country had come down: to count what came through the hole, and to find a way out past it | They fixed one star so that something up there would hold still to be measured by. It held them still too. They found the way; the ones who were watching could not take it | Shulkers that moved in and lost their shells, a Shellward the Overworld's builders left, and the Stilled who kept the watch. One may stand free in its niche | A chart room with the stars in one wall and the count in the other: a column of obsidian for each watch, 0, 1, 1, 2, 3, 4. A room of standing niches with no bed or bench, and a dry well. Sculk at the hours where a watcher faded; glass cut for the great glass and never set |
| **Torn Tower**, Shoals | The city builders: one tower of a city. A masons' floor, a loft where skins dried for wings, or a lamp room | Two dragons fought over the city and tore it out | The Shulkers that had moved in, and were torn loose with it; sometimes the Wick that lit its top, still chained to its lamp, that nobody came down for | Four claws drawn down through the wall by the tear, burned ground, the stub of a bridge to a tower that is not there |
| **Slipped Mooring**, Shoals | The First who built the ships: a stone chained to the island under it, to mark the way up | The island let go and sank. The chain came up with a piece of it: a well's rim | Nobody | A landing stage out toward the nearest fixed star, with posts and one lamp still lit; at the chain's end the broken well, its bed dry, sculk where those who kept it stayed |

## 24. Enhancements

Rowen, 2026-12-23, after ten mocked-up weapons and armor sets: no new sets, nothing above vanilla's best, no item with one tiny use. What the End gives gear instead is an **enhancement**: something new it can do. It goes on any weapon, tool, bow, shield, armor or Elytra, other mods' too. It is not a tier; netherite stays the one that is. It took the place of the Anchored Upgrade, the Chain Crossbow, the Shell Shield and the End's enchanted books (Voidstep, Voidbane, Homing, Pinning, Rebound), all gone.

Enchantments make gear better at what it does. Enhancements change what it does. First-sight, the First's gift on a spyglass, is the one enchantment the End has left; the Void Altar and the Void Enchantment only take vanilla's past their limit.

### How it works

1. **A creature charges the material.** One material, handed to one creature, comes back charged (`enhance/Charging`). It glints and can't be set down or strewn by mistake. Nothing charged is found.
2. **The smithing table** takes the gear and one charged material, with the template slot empty: a template makes a new item, this keeps the one it was given. Enchantments, trim, wear and name stay, and the enhancements stay when the item becomes netherite (`enhance/EnhanceRecipe`).
3. **Slots.** Weapons, tools and shields hold three (`slots.held`), one piece of armor or an Elytra holds one (`slots.worn`). The same one again is that one at II, then III. On armor the same one on several pieces adds up, III at most. A full item takes a new one in place of its oldest; one that would change nothing is refused, so no material is wasted.

Only the list of enhancements is stored on the item (`endoverhaul:enhancements`), never an attribute: BetterTrims rebuilds a trimmed armor item's attributes from its defaults and would lose it.

### The seven

| Enhancement | Material, creature and what it does with it | Weapon or tool | Bow, crossbow, trident, slingshot | Shield | Armor |
| --- | --- | --- | --- | --- | --- |
| Anchored | Dragon Scale; a freed Stilled works it in its hands | Drops of what it breaks and kills go to the inventory; the experience too from II | Arrows that missed come back | Keeps the arrows it blocks; from II draws in loose items while raised | Falling into the void, back to the last ground stood on, or lifted with Slow Falling where there is none. Costs 20 durability, rests 3, 2 or 1 minutes |
| Drift | Drift Crystal; a Moonfish takes it into its bubble, the others swim round it | A full swing leaves the target hanging for 1, 1.5 or 2 seconds | Arrows fly straight for 4 seconds; shot while crouching they hang (5, 7, 9 at once) and the next shot sends them all where you look, and every one of them hurts | A blocked attacker hangs | Hold jump to fall slowly |
| Upfall | Upfall Shard; a Storm Shardmole calls lightning down on it | A full swing throws the target up: 3 blocks, an axe 6, a mace 10; more with each level | A full draw throws it up 6 | A blocked attacker is thrown up | One, two or three jumps in the air |
| Chained | Chain; a Chainbound Crawler bites the chain held out to it and not you | A full swing chains the target to the ground for 3 to 5 seconds | Reels in what it hits, up to 20 blocks | A blocked attacker is chained | Knockback is 40, 70 or 100 percent less; at III nothing lifts or drags the wearer |
| Pinned | Pinstone; a calm Enderman tries three times to teleport with it | What it hits can't teleport for 4 to 8 seconds | The same, and an Enderman can't dodge it | A blocked attacker can't teleport | No creature within 4, 6 or 8 blocks teleports |
| Rebound | Shulker Shell; a Knucklebone tries it for a house and knocks from inside | A shot met by a rested swing flies back | Shots bounce off 1 to 3 walls | A shot met by a shield just raised flies back | While crouching, a shot glances off every 2 to 1 seconds |
| Hushed | Moth Dust; a Hushed Scutter rolls in it | The first blow on something that is after nobody does 1.5 to 2 times the damage | Silent, and the target doesn't learn who shot | A blocked attacker loses sight of you | Noticed from 50, 35 or 20 percent of the distance; steps make no sound |

A weapon, tool or shield with Anchored III stays with its owner through death. Anything with Anchored on it is never lost to the End: it doesn't despawn there, and comes up out of the void and the tears.

The great creatures (`#endoverhaul:shrugs_off_chains`, bosses) can be Pinned but not thrown, hung or chained. Knockback resistance takes its share off a throw. A target can be thrown again after 3 seconds. Every number is in the startup config under `enhancements` (`config/EnhanceConfig`), the chain's under `gear.shotChain`.

A creature at work stops what it was doing, looks at whoever gave the thing, and throws it back to them. One that dies halfway drops what it was given, uncharged.

### How it looks

Rowen, 2026-12-24, on the first try (one small lump per slot): "extremely lazy". Every kind of gear needs its own picture, made for flat items.

**On items.** There is a picture for each enhancement on each kind of gear: sword, pickaxe, axe, shovel, hoe, bow (also drawn), crossbow, trident, mace, slingshots, shield, helmet, chestplate, leggings, boots and Elytra. They read in the bag at 16 pixels, and in the hand their pixels stand off the item by a depth of their own. The first slot changes the blade or head, the second the guard or binding, the third the grip: level III covers the whole thing, and three different ones each have their place. Part of the head always stays bare, so diamond still looks like diamond.

| | |
|---|---|
| Anchored | black dragon scales with violet rims, bone claws, a lit eye |
| Drift | gold crystal set in teal, chips hovering beside it |
| Upfall | pearl shards that all grow up, whichever way the item lies |
| Chained | chain wound round it, loose ends hanging |
| Pinned | bands of Pinstone with white nails driven through |
| Rebound | shulker shell with the pale seam showing |
| Hushed | moth fluff with the eyes of a moth's wing |

**On other mods' gear.** The picture goes by what the item is and only if its outline is close enough to the one the picture was drawn for. Any other shape gets its edge lined in the enhancement's colours, in the same three places. A solid model of unknown shape gets the binding and the grip.

**On worn armor.** Each piece is painted, and has parts that stand off it: horns and a spine, a ring of crystals round the head, a crown, hanging chain, nails, shell pauldrons, feelers and moth wings. They follow the body and move a little. Babies wear only the paint, and so does anyone more than 40 blocks away; armor that another mod draws with a model of its own gets only the parts.

**With a trim.** A trim on armor takes the place of all that, on the body and in the bag: the wearer chooses the look, the enhancement works either way. Now and then the trim's own lines glimmer in the enhancement's colour. Weapons always show theirs.

`client/EnhanceLook` draws it (`mixin/ItemRendererEnhanceMixin`, `HumanoidArmorEnhanceMixin`, `ElytraLayerEnhanceMixin`), `client/EnhanceArt` reads the pictures. They are written as text in `scripts/enhancement/`; `scripts/enhancements.py` makes the textures and `enhancement/gear.json` from them.

### The Breath Horn

The one new item: a Goat Horn, a Breath Gel and a Breath Bone at a smithing table. Held, it breathes a dragon's breath in a cone 5 blocks long, 3 damage twice a second through armor, and pushes back what it meets. It is loud: heard for 64 blocks, and by sculk. A bottle of Dragon's Breath from the inventory fills it for 12 breaths and comes back empty.

### To check it

`runGameTestServer -PgameTestOnly=enhance_,charge_` (every effect, every creature), `scripts/tour.sh enh` (each look, each creature at work, the smithing table).
