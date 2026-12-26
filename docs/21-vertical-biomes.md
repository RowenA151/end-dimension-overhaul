# 21. Biomes by height (vertical biomes)

The End's biome source (`worldgen/ClusterBiomeSource`) is 3D: before it gives a quart (a 4x4x4 block cell) the 2D
biome of its column, it asks the registered vertical rules whether one claims that quart, like vanilla's Lush Caves.
This is how cave biomes (Weeping Grotto, Lantern Hollow, Crystal Hollow, Deep Breach, Heart Hollow), the Inverted
Shelf's vertical band and the deep layer's `deep_shelf` get their biome. Registered rules: `under/UnderBiomes` (`deep_shelf`, every zone, y `deepLayer.biomeBottom` -60 to `biomeTop` -8; its floor quart is left to the 2D biome because features placed with no height ask the biome at y -64). `skylayer/SkyBiomes` (`high_roost`, `halo`, `wyrm_cradle`, `starward_shoals`, every zone, y `skyLayer.biomeBottom` 304 up (the cradle from `cradleBottom` 392); listed first in the dimension JSON so `deep_shelf` stays last; docs/22).

## The two halves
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

## How a quart is decided
- The column's 2D zone is worked out as before (`EndBiomes.quartZone`).
- Rules are asked in the order the JSON's `"vertical"` list names them (not registration order); the first rule whose
  hosts contain the zone, whose band holds the quart's centre y (`(qy << 2) + 2`) and whose predicate says yes, wins.
  The End's list must run: the cave biomes (they win inside their own chambers), then `endoverhaul:inverted_shelf`
  (it owns the band under a hanging range down to `invertedShelf.biomeFloor`, -14), then `endoverhaul:deep_shelf` last
  (it lies under everything, up to `deepLayer.biomeTop`, -8; `hanging_waters` and `hushed_shoals` share its band and go just before it, in that order). `TheEndVerticalOrderTest` checks this.
- None: the 2D biome stands. With no `"vertical"` entries the source skips all of this.

## Rules for rule writers
- C2ME runs biome lookups on many threads at once: the predicate may read only its arguments, immutable data and
  config values; caches must be per thread; never touch a level.
- Same seed and position, same answer, every time and on every thread.
- Keep the predicate cheap (it runs for every quart in the band of every host column): reuse the pure terrain maths
  (`TallTerrain`, `InvertedShelf`, ...) and test a band first.
- Things that ask a zone in 2D (`EndBiomes.zone`, features keyed to the surface) are unchanged: a vertical biome
  changes what `level.getBiome(pos)` says at that height, nothing else.
- Unit tests: `VerticalBiomeRulesTest`; game test: `VerticalBiomeGameTests` (a test-only rule, removed afterwards).

## How often the cave biomes turn up (2026-12-22, Rowen: "way too rare", then "cave biomes are still to rare")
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
  All mouths are wider, and those two stand among crags (`mouthCrags*`: Weeping Stone, or amethyst with
  clusters). A pocket's one Elder keeps its place, however near.
- **They fit their island**: a site's floor and height are drawn, then moved to where the island's underside and top leave
  room (`CaveBiomeDensity.room`, which reads the island's own noise through `IslandRock`; no site where there is none).
  Where a dip between the points it reads still bites, the roof sinks with the ground over it and Void Slate foots the floor (`CaveWalls.footing`), so no tree or pool hangs over the void.
- **No geode in the way**: End geodes keep `geodeClearance` 10 from every room and way in (`CaveClearFilter`); a geode's
  shell fills open air, and one had plugged a Crystal Hollow's vent.
- To change how common one is, set the `chance...` keys of its own config section.
- The smoke check "Cave biomes" generates the two nearest of each kind and looks that they are cut whole and open to the sky.

## Inside the caves (2026-12-22, Rowen: "working on every biome")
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
  **Lived in from the start** (2026-12-24): `podCrawlersMin`-`podCrawlersMax` grown Chime Crawlers live before each nest pod when the hollow is made,
  and stay. Before, only the nests' rare hatching brought any, and a first visit met none.
  They fill the nests' own cap (`nestCap`), so a fed nest and a broken cache hatch up to `nestCrowd`.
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
- **Deep Breach** (`under.deepBreach`): from above its mouth was a ring of slate round pale walls and read as a patch of rubble
  (2026-12-24). Now the ground is pale up to the edge, only cracks of slate run out over it (`rimCrackLength`), the shaft's walls are
  slate almost from the top (`slateSolidBelowY`), the mouth is wider (`mouthRadius`), and a fang whose spot lies over a brink moves
  aside, so the ring closes wherever there is land. A Crystal Cathedral keeps off every cave's way in (`CathedralSites`). Below:
  the landing slab's moss is patches (`slabMossCover`), with fangs fallen from the lip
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

## Strayed Halls (2026-12-22, Rowen: "some teleport dungeons in these cave biomes rarely as well")
About one cave in ten holds a **stray doorway** (`strayedHalls.chance`, before the few caves with no level ground for it): a frame of
the First with a lamp in its lintel, built of that cave's stone, whose air streams in. All five cave biomes can have one.
- **Behind it** lies a hall torn out of the End: platforms adrift in the dark of the Dead Lattice, joined only by doors. No two are laid out
  alike (2026-12-23, after Rowen's "vary it up"; `stray/StrayLayout`): `minPlatforms` 2 to `maxPlatforms` 3 lie on the way to the arena,
  after the round one you arrive on each a ring round a hole, two lumps with a neck between them, a floor that climbs three steps, or a round one,
  and they hang left, right, high and low in no order. A platform has three doors. One draws the air in and leads on; the others are still and dim and
  lead back to the first platform, and so does a fall (`fallDepth`). A way out stands at both ends.
- **It was one hall once** (Rowen 2026-12-23: somebody made every dungeon; docs/23, `stray/StrayRooms`): the round platform keeps the seats built round its pillars, the ring the broken kerb of the hall's well,
  the neck the arches of the way between two rooms, the steps two tiers of seats down both sides. Nothing of it stands before a door.
- **Its shell still stands in part** (2026-12-24, `stray/StrayShell`, pure): round outer walls join the doors of a platform, highest by the doors, lit posts and
  windows; ribs of the dome rise from them, and where two or more are whole they still hold the crown with its lamp. One sector is torn off, and its wall and rib drift
  outside. At the last tear before the arena a First stands as sculk with an urn beside it, whoever stayed (`StrayRooms.stayed`). A storeroom has urns on one side
  and on the other what this hall kept (`StrayRooms.stock`): tear troughs, crystals short to long, unhung lamps, spent vessels, dressed stone. No purpur: the halls tore
  loose before the First had it. The urns hold a little (`pots/strayed_hall`).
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

## The deep layer's forms (2026-12-21, Rowen: "too flat and basic")
The deep layer (`terrain/DeepLayer`, config `deepLayer` and `deepLayer.forms`) is no longer flat lens slabs:
- **Shoals**: two to five overlapping lobes strung along an axis, each with its own top, so tops step in terraces,
  roll with a low noise and lean (`tiltMax`) like an old shelf that broke and tipped. Coasts are ragged. Under every
  shoal hangs an inverted mountain (`keelMin`-`keelMax` under its middle) with drip spikes (`dripShare`, `dripLength`);
  a keel near `slabBottomMin` is squeezed, never cut flat. One in `greatShoalChance` is a great shoal, 1.6x the size.
  Under an ordinary island a shoal keeps `keelClearance` under terrain `keelFloor`; only under the Inverted Shelf does
  it sink to clear the Shelf's deeper range.
- **Spans** (2026-12-24): a slim, sagging bridge of slate from one shoal's rim to a near one's (`forms.spanChance` 0.9 of the pairs whose
  rims stand `spanGapMin` 6 to `spanGapMax` 60 apart and are no steeper than `spanSlope` 0.4). About half are broken
  in the middle (`spanBroken`; never where they climb steeply), with a few pieces left hanging near enough to jump, both ways, so the deep can be crossed on foot. Never near a spout, a breach or the Bone
  Shoals; sea stacks stop short under them, shards and needles keep off them. About one for every three shoals. Tour `deepx-span`.
- **Hollows** (2026-12-24): a shoal with room for one (mostly great shoals; `hollowChance` 0.9) holds a chamber `hollowHeightMin` 4 to `hollowHeightMax` 9 high in its middle. A cleft runs down into it from the top, open to the sky
  first and then a tunnel, thick with Abyss Moss, so its glow shows from above. In the middle lies a heap of broken slate with Hoard Crystal in
  it (`hollowHoardShare` 0.4). About one shoal in twenty-five has one, some 700 blocks apart. Never in a shoal with a Tearspout. Tour `deepx-hollow`.
- **Scree** (2026-12-24): `screeCover` 0.16 of the tops lie broken, in patches of Cobbled Void Slate; on the Bone Shoals `brokenCover` 0.3 do, with End
  Cobblestone where the pale dust is.
- **Sea arches** (2026-12-24): two free sea stacks within `archMost` 52 of each other may be joined by an arch (`archChance` 0.45) that climbs `archRise` 0.16 of its length
  over their tops. Only over open sea, clear of Tearspouts and with free air under any shoal above; about one for every seven stacks. Tour `deepx-arch`.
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
  `greatShoalMost` 3 on a great one. Each lies tipped over at the end of the furrow it ploughed, in slate it broke. It broke along flat faces, its layers slant with it
  (seams of End Cobblestone), and it carries what it had up there: its old turf of Chorus Loam with chorus on it (food, and End Stone for more), the corner of a hall of the First with its door still in it (`Crag.hall`) and up to three urns (`pots/fallen_crag`, Ender Pearls
  most often: a way back up), or a split you can walk into, lined with Hoard Crystal. Never in the Hushed Shoals, a lake or a spout.
- **Tearspouts** glow while the dragons above live: ribbons of light climb them and the top blocks (`crown`) break into foam and
  spray, highest in the middle (`spoutCrownDome` 2, light `spoutCrownLight` 12). A quiet one is dark and has no spray.
- **Sound** (`scripts/deep-sounds.py`): each of the three biomes has its own bed and far-off noises; Tearspouts rush and the
  Hanging Waters' falls pour where they stand (`client/DeepSounds`), and a spout is heard when it catches someone falling.
- **Crystal reefs** (`worldgen/TearSpireFeature`, shape `terrain/CrystalReef`, numbers in `configured_feature/tear_spire`; 2026-12-24: the same small cone had
  stood every few chunks over the whole sea). The tears' amethyst grows in beds over `bed_share` 0.25 of the sea, about `bed_scale` 190 across, with bare black sea between. A stand is one
  great six-sided crystal and up to `others` 5 smaller ones leaning out of one foot of obsidian: up to `rise_max` 17 over the tears in a bed's middle, `rise_min` 3 at its edge, shorter under a
  shoal or a lake, never within `spout_clear` of a Tearspout. `budding_on_top` blocks of each are budding. Tour `deepx-reef`.
- A domain's storm clouds hang some 200 blocks over the deep and don't show from inside it (`deepCloudShow` 0, 2026-12-24): they have no fog of their own and
  lay over every view of it as a bright purple ceiling. The clouds of a Dragon Heart set down in the deep still show there.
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

## The Hushed Shoals (2026-12-22, Rowen: "parts of the underground dark biomes where there's more skulk used")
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
  Echo Shards about one time in seven each) and one outside the gap (`pots/sunk_ring_went`: a fragment, a disc shard, rarely a Recovery Compass). From there pale slabs lie a stride apart to the shoal's edge, where they end (`ringTrail` 40 blocks at most; Rowen liked the idea, 2026-12-24). No text says what they are.
  The stones show against the haze from the next shoal.
- **The sculk carries noise to it** (`under/HushCharge`): within `chargeReach` 72 blocks of a ring, a sound a player makes on sculk (what a Sculk Sensor would hear, so no sneaking step)
  sends a charge running over the ground to the ring, and souls rise there. Follow it and you find the ring. It comes from the catalyst in the ring's well, not from the biome: break that and it stops.
- Creatures: the Hushed Scutter and the Hushed Peeled (2026-12-23, docs/12 "Variants").
- Tests: `DeepLayerGameTests.theHushedShoalsTakeTheirOwnColumns`, `sculkCarriesNoiseToTheRing`, smoke `Deep: Hushed Shoals`, tour `hush`.

## The Bone Shoals (2026-12-22, Rowen: "maybe 1 more deep biome ... good distinct and feature filled")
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
- **Rib ends** (2026-12-24; `splinterChance` 0.4 a chunk): out where the skeleton doesn't reach, the ends of ribs that flew off as it struck stand in the plates, `splinterMin` 5 to
  `splinterMax` 11 tall, curving away from the body: bone on the horizon from any edge of the ground. Tour `bones-splinter`.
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
- Few Endermen (2026-12-26): the biome's own `spawn_costs`, as in vanilla's Warped Forest, keep their natural spawns apart, so the Knucklebones stand out:
  about 4 near a player instead of 16, against one to three Knucklebones (`deepwatch`, four places). A data pack can change it.
- Tests: `DragonfallTest`, `BoneShoalsGameTests`, smoke `Deep: Bone Shoals`, tour `bones`. Textures: `scripts/bone-shoals-textures.py`.

## The Hanging Waters (2026-12-22, Rowen: "levitating water that sticks to the bottom of a lot of these islands ... lanes of water are connected to each other. And beneath that is the void")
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
  lintel, where the First who stayed left a Soul Lantern burning under water. Of their five or six urns two stand together in the well's dry mouth and one each at the foot of a stone, a stack in each (`pots/drowned_cairn`).
- **Reef heads** (2026-12-24; `headCell` 34, `headChance` 0.8, `headRadius` 5.5): rocks hung in water deep enough for them, with shelves out to every side one over another, like table coral.
  Half of those with 8 blocks of height or more (`ringShare`) are a ring standing on edge, wide enough to swim through. Moss, tendrils, froglights and Hoard Crystal grow on them as on any reef;
  the flat reefs thin out round them, and they keep clear of bells and cairns. Tour `waters-head`.
- **Air bells** (`bellCell` 60, `bellChance` 0.8, `bellRadius` 8): hollow rocks in the deep lakes, their crowns out of the water, open below, with a door and a lamp over it. Air stands inside
  (`HangingWaters.Column.air`, not part of the held shape, so no water flows in): come up into one to breathe, climb out on its ledge, find Hoard Crystal overhead and, six times in ten, an urn
  (`pots/air_bell`).
- **Light shafts** (Rowen, 2026-12-23: "god rays that are going into the deep end water", from a block where possible): a Void Froglight of any colour with at least 3 blocks of water under it, up to
  6 blocks of air between, casts shafts down through it, in any world (`client/WaterShafts` finds them, `client/LightShafts` draws shafts for anyone; `lightShaftGlow`, `lightShaftLength`). Mine it
  and they are gone. In a `driftLampChance` 0.3 of the chunks with deep water a few Teal Void Froglights lie adrift on the surface.
  Through air alone, 4 blocks or more down to the floor, it casts one broad shaft and two thin ones, nearly upright (`look.airShafts`), past End
  Rods, chains, webs and glass; over a deep drop they fade out: the hanging lamps of the trial halls do.
- **Life** (`under/HangingWatersLife`): Tropical Fish in cyan, blue, purple and black, and Glow Squid, spawned near players. They
  turn back at the water's edge. No Endermen come here by themselves: water burns them (docs/13).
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
