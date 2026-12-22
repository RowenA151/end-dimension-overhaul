# Build order

_Part of the [End Dimension Overhaul design](../README.md). Source: consolidated design doc v2, 2026-10-01._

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

## C2ME

C2ME (Concurrent Chunk Management Engine, the NeoForge port, mod id `c2me`) is a hard requirement of the pack, and an optional dependency in our mods.toml (both sides). World gen must stay thread safe and must not touch `ServerLevel` during noise or feature generation (CLAUDE.md):

- Density functions, the biome source and features read only the seed's lattice (`EndLattice`, one volatile reference for the running world, read once per call), STARTUP config and immutable snapshots such as `DomainRegistry.viewOf`. Shared caches are `ConcurrentHashMap`s whose fill never writes the same map; per-chunk memos are per thread and keyed by chunk and by a generation that clearing the caches bumps (at server start and stop: worker threads outlive a world, and the next one may share its seed but not its biome source). RNG is per call from seeds.
- Structure pieces built in code (`BuildPiece`) hold their level and clip in thread-locals only while a piece builds, and clear them after, so a worker thread never keeps a `WorldGenRegion` alive.
- Checks: `ConcurrentGenTest` (JUnit) asks the terrain density functions and biome zones from 12 threads on cold caches and compares them bit for bit with one thread. `./gradlew runSmokeTest -PwithC2me` runs the smoke test with C2ME 0.4.0-alpha.0.124 loaded at its default config (every module on, safe world random access enforced); it passed 83/83 on seeds 20261214 and 77 with no world-gen exceptions. C2ME writes its config to `run-smoke/config/c2me.toml` on the first run. Its `natives_math` module needs Java 25 and switches itself off on Java 21, harmlessly.
