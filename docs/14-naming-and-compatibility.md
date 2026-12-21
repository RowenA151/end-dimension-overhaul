# Naming and compatibility

_Part of the [End Dimension Overhaul design](../README.md). Source: consolidated design doc v2, 2026-10-01._

## Names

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

## Compatibility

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
| Iris (and Sodium) | Optional, client. Looked up by reflection (`client/DeckMesh.shaderPackInUse`, Iris's `IrisApi.isShaderPackInUse`), so nothing needs it installed. With Iris but no shader pack nothing changes. With a pack, everything drawn with vanilla's programs inside the pack's pipeline goes through the pack's own gbuffers programs, lit by a lightmap and fogged by the pack's fog: the storm and breath deck, the void sea's shade and the dome's edge (see-through, unlit, drawn at the translucent stage) came out fogged into the pack's sky or washed pale. So under a pack they skip that stage and are drawn again at NeoForge's `AFTER_LEVEL`, which comes after Iris's final pass, onto the finished frame, against the world's depth (Iris draws into the main target's own depth texture), with the translucent stage's matrices and fog (`client/PackPass`, `shaderPackPostEffects` true): the deck and the void sea (and, not checked yet, the deep layer's own sea, `client/DeepSea`) look as without a pack (the dome's edge goes the same way but was not judged on its own in the shots). The void sea's shade then fades out with distance instead of into vanilla's dark fog, so its edge meets the pack's sky without a black rim. First-sight's violet grade and its gate lines draw at `AFTER_LEVEL` too, so they run as without a pack; with `shaderPackPostEffects` false the old fallback stands (fog tinted violet, `firstSight.fallbackFogTint` 0.6, a violet wash under the HUD, `firstSight.fallbackWash` 0.35; the deck drawn straight over the world inside the pipeline). Iris turns the Clouds option to Off for any pack with clouds of its own (`Options.getCloudsType`): the deck follows the player's own Clouds setting instead (it had vanished under every real pack for that alone). Checked 2026-12-19 under Xvfb (llvmpipe, OpenGL 4.5, 12 chunks, each pack at its default settings) with Iris 1.8.14-beta.1 and Sodium 0.8.13 and three real packs, Complementary Reimagined r5.10.1, BSL v10.1.9 and MakeUp Ultra Fast 9.6b (the `pk` tour stops plus breath, storm, sight, weather, rough and dome): End terrain, the deck from below, above, inside, outside and at its wall, First-sight's grade and lines, the GeckoLib glowmasks and eyes layers (Puffwisp, Seam Crawler, Tear Frog, Vaulter, Shellward, Chorus Crawler, Tear Cube, End Brewer, prey), the Void Mote's emissive body, the Hoard Crystal's glowing flecks, End Rods, Ember Fall and Mote Swarm motes, dragon breath, the End sky and the void sea all draw. Left to the pack by design: its own End sky, fog colour and fog distance (Complementary's End fog washes far terrain pale lavender; BSL's End is grey with shadows), bloom on bright particles (Swarm motes glow large under Complementary), MakeUp's teal night-vision tint. Not checked: Entity Texture Features' glow layer under a pack (it draws with the same eyes render type as the Vaulter's layer, which works), the Overworld sky's lattice lights under a pack, Oculus, real GPUs. `-PwithIris` puts Iris and Sodium in `runClient`/`runTourClient` only (refused with any other task); `TOUR_GRADLE_ARGS='-PwithIris -PtourHeap=3g' scripts/tour.sh pk,storm,sight`; a pack goes in `run-tour/shaderpacks/` (packs are never committed; `scripts/iris-test-pack` is a minimal one) and `run-tour/config/iris.properties` (`shaderPack=`, `enableShaders=true`) |

## Server presets

One config switch picks a preset; every value in it can still be set by hand.

| Setting | Private (default) | Public |
| --- | --- | --- |
| Recall while another player holds the Tether | Allowed | Refused |
| Dragon Heart removable from the perch pedestal | Yes | Only by the player who killed that dragon |
| Ender Relay communal pool inside domains | On | Off |
