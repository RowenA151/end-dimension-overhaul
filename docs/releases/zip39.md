commit: 52d426928219320507d38c3caf92896d354e4d7b

**Download the zip under Assets below.** Put both jars from its `mods` folder into yours. If you already have GeckoLib, leave that jar out.

- Minecraft 1.21.1 with NeoForge 21.1.251 or later, and Java 21.
- **Make a new world.** Worlds from an older build are not supported.
- This is an early beta. Settings start fresh with every build: your old ones are moved to `config/endoverhaul-old/`. To keep yours, put an empty file named `endoverhaul-keep-config.txt` in `config/`.

## New since zip 38

**The First and travel**

- The First follow one rule: give to the well, get something back. Any of the First mends a Rift Gate or leads the way.
- With friends at one well, everybody who gives gets an answer of their own, and nobody can take another's reward.
- The Dimensional Tear block is gone.
- Coming home from the End no longer drops you on lava, cactus or powder snow.

**The sky**

- Sky islands stay hidden until you are through the Starveil, instead of popping up overhead. The storm fades by degrees, and its clouds no longer flicker or jump as you fly past.
- Under shader packs the sky islands are brighter, and the void sea has no hard edge.
- Wyrms, their shadows and Rasps can be seen from farther off. A Wyrm killed in the sky drops its loot by you, not into the void.
- Leaving a Wyrm Star's reach high up, or quitting while you fly by it, no longer ends in a deadly fall.

**Creatures**

- Scutters come to food you hold out.
- Crawlers no longer choke in narrow passages. Endermen no longer pile up around you when you come back to the End.
- Ridden Vaulters and Elder Wyrms no longer sink and drown in water.
- Creatures carried home in a Pith Slingshot stay.

**Light and sound**

- With More Darkness the End is dark, but no longer pitch black.
- White blobs no longer float right before your eyes in the crystal biomes.
- Quieter Void Motes and Weeping Grotto, and no wind in closed caves.

**Tools and blocks**

- Any mod's shears work on nests, coral and vines. A pickaxe speeds up Stormglass, a hoe Crawler Sacs.
- Dispensers pour the mod's buckets. Bane of Arthropods works on Crawlers.
- Blocks with a side turn along when a build is turned or mirrored.

And many smaller fixes.

## Known problems

- With BadOptimizations the End's dragon is drawn as vanilla's black one, unless you set `enable_entity_renderer_caching: false` in `config/badoptimizations.txt`. Fixed in zip 40.
- A Custodian is too tall for the room at the top of an End City's fat tower, and slowly dies there.
- Each trip to the End and back keeps some memory in large packs, about 43 MB in the one we measured, also without this mod.
- Better Voxels is slow where many blocks glow.
- The Dungeons and Taverns stronghold stops the server for 6 to 8 seconds the first time it is made.
- It was tested by bots and automatic checks. No group of people has played it together over the internet yet.
