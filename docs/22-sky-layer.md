# 22. The sky layer

Rowen, 2026-12-21: build the air / sky biomes; raising the End's build height is required ("It should be doable").
The sky is the finale of the journey (docs/THEME.md) and where the dragons come from. Mock-up and first notes:
`mockups/biomes/sky_layer/` in the change-plan folder.

## Heights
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

## Biomes by height (docs/21)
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

## Islands (features, not noise)
`skylayer/SkyLayerFeature` (placed feature `endoverhaul:sky_layer`, the top-layer step, the only feature of the
sky biomes) fills each chunk from pure shape maths (`skylayer/SkyShapes`), inside that chunk only: no neighbour, no
level state, C2ME safe. It runs last, so no earlier feature's heightmap sees the sky. A chunk with nothing overhead
costs a few hash lookups (`SkyLayout.shapesNear`); an empty sky section stays a single-value palette and is never meshed.
- **Crags** (6-14 a Roost, never within `roostPerchClear` 64 of the Eyrie). They stand as one broken mass: the main crag
  first, then each new one `cragGapMin`-`cragGapMax` (10-20) off one already there, its top at most `cragStep` 0.6 of that
  gap over or under it. Four in five (`cragCauseways`) are joined to that neighbour by a broken causeway, a run of End
  Stone with a missing step here and there, so the Roost can be crossed on foot. Each crag: End Stone with one dark course of obsidian under its rim, a lumpy, spurred hanging
  keel, wind grooves every fourth layer on the rims, storm-cut ridges up to 3 high across the wind on the tops (the
  main crag's middle stays flat for the perch and bones), loose boulders, Stormglass clusters (1-3 tall) on the windward rim, small Breath Moss patches in the lee.
- **Elder Perch** on the main crag: a 30-block twisted spire, broad at its foot, three obsidian buttresses winding up it; on
  top a nest of End Stone Bricks (radius 5) lined with Breath Moss, seven tusks round its lip and `nestScalePiles` 4 Scale
  Piles in it (a Dragon Scale each: a first offering, and a hint at what the nest takes). **Old Bones** across the crag
  from it: a whole dragon lying down, its backbone rising from the tail over six pairs of curved ribs (some snapped) and
  down the neck to a horned skull with dark eye sockets and teeth.
- **Halo**: 2-3 broken rings of End Stone over ragged Void Slate undersides (radius 22 to about 57, 20-30% missing, broken
  pieces still drifting in the gaps, a few End Rod lamps on top; between its gaps a ring swells by up to `haloSwell` 6 blocks into islets with a low back, moss and a deep keel, strung on it like beads), stepped up and down by at most 5, a one-block spoke from the inner ring to a platform under the **Fixed Star**, which hangs in a crown of
  End Rods.
- **Brood rocks** (Wyrm Cradle): small rocks shaped as a nest: a bowl lined with Breath Moss, a woven lip of End Stone
  Bricks with long bones laid askew through it, curved tusks closing over 3-5 natural Wyrm Eggs. The feature lays them `fresh`: an egg's first tick starts its clock (world gen skips
  `onPlace`). They hatch up there whatever the domain below does ("The dragons' sky").
- **Ways** (`SkyWays`, Wyrm Cradle): two neighbouring brood rocks are joined (`wayChance` 0.9, where their sky is clear and the climb
  gentle) by a ridge of End Stone over Void Slate that winds from rim to rim like a Wyrm swimming, up to 8 blocks wide, with pairs
  of curved ribs along it (`wayRibSpacing` 8), Breath Moss with Breathblooms (`wayBreathbloomChance` 0.12), Driftvines under it, a cot for a
  Wyrm half way and up to `wayBreaks` 3 breaks where it runs level, a leap each. It leaves a nest past the cots round it. So the Cradle is a net of nests you can walk, not lone rocks. A
  wandering Lith's loop calls at nests in every other try only, and among the islets passes under them.
- **Stairs** (`SkyStairs`, Wyrm Cradle): the way up from the Shoals on foot. What crumbled off a brood rock hangs under it as it broke away: 30 to 120 stones, a hop and
  at most a step up from each to the next, that coil from an islet round the nest and in over its lip. Every `stairRest` 11th is wide, with moss, Breathblooms and Driftvines. `stairChance` 0.7 where an islet lies 18-72 blocks off and the coil stays clear of ways, cots, ruins and other islets: about one nest in ten, some hundreds over a
  whole domain. `SkyStairsTest` climbs them from islet to eggs. Tour: `skyx-stair`.
- **Shoals chains** (`shoals`): at most one per `shoalCell` 144 square at `shoalChance` 0.6, each 5-9 islets
  (`shoalChainMin/Max`) a hop of `shoalGapMin`-`shoalGapMax` (4-9) blocks apart, winding, one or two large among stepping
  stones. Outside the dragon domains (where a Drift Crystal lies still) a chain's first and largest islet carry a natural
  Drift Crystal, the others at `shoalCrystalChance` 0.35: its field makes the hops easy. `DriftFields.nearShelf` counts the whole sky.
  An islet is long and leaning, like a fish: a blunt raised nose, a back that slopes down to a narrow tail, a slate fin under it. Every one
  noses toward the nearest Halo's star (`SkyLayout.starward`), so a chain looks like a shoal under way and shows the way to a Fixed Star. A large one
  has an End Rod alight on its nose and trails broken stones behind it.
  They don't lie evenly: `shoalDrift` 0.8 bends the chance over stretches of some 800 blocks (`SkyLayout.crowd`), from a fifth of it to nearly twice, so there are crowded
  skies and wide empty ones, and as many islets as before on the whole.
- **Great Shoals** (`skylayer/SkyGreat`, config `skyLayer.greatShoals`): what the others are splinters of, and the thing to head for in the Shoals. At most one per `greatCell` 640
  square at `greatChance` 0.6, clear of Roosts, Halos and Moults: 92-120 blocks long, 36-46 wide, nose toward the star like the rest. A hump
  before, a long back, a ragged tail; ledges on its weather side, a smooth slope on its lee; a furrowed belly of Void Slate. No chain or ruin lies within a hop of it.
  - *The cave*: in at the mouth under its nose, a chamber with `greatHoardVeins` 4 of Hoard Crystal, and an Upfall Cluster on the floor whose beam (24 blocks) goes up the
    vent over it: it carries a walker out on to the back and throws a glider into the sky. Mined, it is gone, and what is left is a shaft to fall down.
  - *Its back*: broken blades of rock behind the vent (seen from far off), a tear pool, up to `greatChorus` 8 chorus plants, Breath Moss on the lee, and a bare flat by the
    tail that dragons circle and may nest on (it is one of `SkyLayout.landmarks`). Three slits in each flank glint with Shelf Crystal.
  - *Its stones*: up to `greatStones` 4 small islets off each flank, a hop apart, some with a Drift Crystal.
  - `/endoverhaul locate greatshoal`, tour `skyx-great`. `SkyGreatTest` walks from the flat to the vent and from the mouth to the beam in four worlds.

## The Moult (`skylayer/SkyMoult`, config `skyLayer.moult`)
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

## On the islands (`skylayer/SkyDressing`, config `skyLayer.dressing`)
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
  one they share, high strings and far cries ([Sound and music](16-sound.md)).
- **Advancements**: Where Dragons Go (enter the sky), All the Sky (all four biomes), The Nest Was Not Empty (break a guarded
  egg), A Star That Stays (use a Fixed Star).

## The dragons' sky (`skylife/`, config `skyLife`)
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
  **Brood Heart** ([The dragon](05-the-dragon.md)): `homes.veilwingReturnDays` (20) in-game days later it calls another, unless a player has broken it.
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
  - **It leads you home** (2026-12-24; a nest is 500 blocks off on average, and nothing pointed to it): once it has looked a player over or eaten, and now and then
    besides (`dragonHomeChance` 0.15), it calls and flies straight to its nest. It keeps some `dragonHomeLead` 32 blocks ahead of a player who comes after it, up to `dragonHomeSpeed` 1.4, and slows
    for one who lags; one who falls `dragonHomeFollow` 128 behind, or never sets off, sees it wheel round and come back. It flies in from that side too, so its way always tells where
    the nest lies. Rising from its own nest of its own accord it leaves a scale more often (`dragonHomeShedChance` 0.5); sent up from there by a player, none.
  - It harms nobody who leaves it alone. Hurt, it hunts its attacker for `dragonAngerTicks`: it circles, and every
    `dragonAttackInterval` it draws breath (air streams into its jaws and its glow swells) and spits a dragon's fireball, whose breath lies thinner and shorter than vanilla's (`dragonBreathTicks` 160, `dragonBreathSpread` 4.5), for the islands are small. An arrow on its way to it while it circles
    makes it roll up and over out of the line, at most every `dragonSlipInterval` 90 ticks: shoot as it draws breath, rears up or labours. After `dragonBreathsPerStoop` 2 of them it
    rears up, hangs there roaring for `dragonRearTicks`, and stoops for `dragonDamage` 8 at the spot its quarry stood on, the wind of its fall beating the ground up there (over open air, rushing past them): get clear and it
    misses, then labours back up for `dragonMissTicks`, slow and near. Below `dragonFuryBelow` half its health it stoops twice in a row. It gives up on whoever drops out of the sky.
  - Killed by a player: 1-2 Dragon Scales, 25% a Wing Membrane, at the killer's feet (it dies in
    mid-air), and no other comes to the players who were near for `dragonKillCooldown` (10 minutes): no farm. No boss bar, no gates opened, no domain. Ethereal: gone
    past `dragonDespawnDistance`, never saved unless named.
- **Over an empty Eyrie** (Rowen, 2026-12-24; `skylife/Mourning`, config `mourning`): from `after` 2,400 ticks after a cluster's dragon is slain and for `days` 3, the Veilwing that lives in the sky above (or
  a neighbour, if that one is dead) circles high over the empty perch while a player is within `range` 112 of it. It is kin come to look, never a rival and never an avenger: every `callInterval` 700 ticks it
  comes lower and calls, and gets no answer. It leaves everyone alone who leaves it alone, and fights as ever if hurt. When its days are over, a new dragon sits there or nobody is about any more, it goes back up. Check: `-PsmokeOnly=mournwatch`.
- **Wyrms** come in skeins of up to `wyrmSkein` 3 and swim through the open air (`wyrmSkySpeed`), fed as in a living
  domain: they shed, never starve or fall, and Wyrm Shadows gather by them (one somebody looks at never vanishes by chance). A Wyrm in the sky is never Destabilised.
  **Strike one and its kin come too** (`skylife/Skein`): the nearest within `wyrmKinRange` 32, `wyrmKin` 3 after you at once, snaking at you fast through the open air (`wyrmSkyRush`, `wyrmSkyWeave`). After a kill no more come to you for `wyrmKillCooldown` (2 minutes): no shooting gallery.
  Now and then (`wyrmChaseChance`) one chases a skyfish through its school, for play: it never gets it.
- **Elder Wyrms** fly there without breath, ridden or not, so a tamed one is a way round the sky over a dead domain too. They take Coral Dust from their rider up there as they do in breath. A wild
  one goes its rounds from island to island about you, in no hurry (`elderWyrmSkyDriftChance` 8), and the Wyrms it passes fall in beside
  it (`elderTrainChance` 0.6). In the sky a Wyrm curls up less than on the ground (`wyrmSkyRest` 0.3 of `wyrm.restChance`), and a sleeping one no longer sends the others to sleep.
  Strike it and those beside it turn on you, as they do for each other, while it comes over to blow you off your island.
- **Nothing up there goes out like a lamp**: Wyrms (those over the ground excepted), Elder Wyrms and Rasps are let go only from 128 blocks off (vanilla lets a creature go by chance from 32 on, in plain sight in a clear sky). Those with a box much smaller than their body have a distance of their own from which they are drawn (client: Wyrms `wyrmSeenFrom` 128, Wyrm Shadows `wyrmShadowSeenFrom` 80, Rasps `raspSeenFrom` 72, skyfish `seenFrom` 112).
- **Who meets whom up there** (2026-12-24, config `skyMeetings`; nobody is hurt and nothing is gained by it):
  - *Moonfish and giant Puffwisps*: with a dragon after them, a school makes for a giant within `shelterRange` 48 and hides among its tendrils (`shelterTicks` 160 past their fright, `shelterMost` 500 in all, then not for `shelterRest` 1,600).
    The dragon pulls out before them with an empty snap, and the giant swells and lights. From a Wyrm, which only plays, they scatter as ever.
  - *Skyrays and Liths*: a school with a Lith going by (`bowRange` 48) comes and plays before its bow like dolphins, from side to side, for `bowTicks` 700. Best seen from its deck.
  - *Wyrms and Veilwings*: a Veilwing that comes within `mobRange` 44 of a brood rock is mobbed, as small birds mob a hawk: up to `mobWyrms` 4 fly at it in turn, close past its back, hissing. After `mobPasses` 10 it has had
    enough, roars and goes, and is left alone for `mobRest`. Sent off its perch like that it leaves no scale.
  - *Onlookers and dragons*: a flock's eyes all follow a Veilwing or an Elder Wyrm within `eyesRange` 56, unless a player is nearer.
  - Code: `skylife/School`, `BowPlay`, `BroodWatch`; tests `SkyMeetingGameTests`; films `scripts/film.sh sky-shelter sky-bow sky-mob`.
- `SkyHold` is the one rule for all of it: the End, from `biomeBottom` up.

## New blocks (all have a use)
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

## Runtime (`skylayer/SkyRuntime`)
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

## Ground below the veil (`skylayer/SkyGround`)
Heightmaps now see the sky's islands. Every run-time heightmap user (spawners, wyrm and elder wyrm heights, dragon
perches, patrols, lightning, chain drags, landings, First and Pilgrims, tours, the smoke test) goes through
`SkyGround.height` / `heightmapPos` / `chunkHeight`: in the End, a heightmap over `groundCeiling` is scanned down from the
ceiling; elsewhere it is the heightmap. World-gen scans that started at the build top (rough Wastes, Keeper dungeons,
Rift outposts) start at the ceiling. Structure placement reads the noise (`getBaseHeight`), which never sees the sky. Features and structure pieces that read
a live heightmap (`WORLD_SURFACE`, `OCEAN_FLOOR`) go through `SkyGround` too, since a neighbour chunk may already hold its
sky islands. Natural spawning (`mixin/NaturalSpawnerSkyCapMixin`) picks its y under the ground ceiling in the End, so
islands overhead neither thin the ground's spawns nor get any (the sky has its own spawner, `skylife/SkySpawner`); chunk-gen creatures read the ground's biome
(`mixin/ChunkGenSpawnBiomeMixin`), not the sky biome at the build top.

## Hiding it: the Starveil (`client/Starveil`, `mixin/LevelRendererSkyCullMixin`)
- Under `veilBottom`: chunk sections from `biomeBottom` up are not drawn (optional mixins, one for the vanilla renderer and one for Sodium), and a faint
  navy sheet (`veilOpacityBelow`) at `veilY` tints the sky. Where the cull can't run (Embeddium, or `veilCull`
  off) the terrain fog turns round under the veil and ends short of `biomeBottom` overhead (never nearer than
  `veilFallbackFogMin` 96), so the islands fade out and Sodium's fog occlusion drops their sections (checked with the
  tour under `-PwithIris`).
- In the band: the fog closes to `bandFogEnd` 32 in navy #0E2A3A, thickest at the sheet. The sky takes the same colour with it, so
  nothing stands before it as a flat shape. The cull and the faint sheet last until that fog has closed (two thirds of the way from `veilBottom` to `veilY`), so
  on the way up the islands come out of the fog over the sheet, never all at once at its foot (tour `skyx-veil-rise`).
- Over it: a sea of pale cloud (`veilOpacityAbove` 0.7) in low swells (`veilSwell` 5), its patches fixed in the world. It
  runs out to `veilReach` 720 (or the far plane), climbs to the horizon and thins upward into the sky, and the air takes its
  haze colour (`veilAirHaze` 0.8), so it has no rim; the islands below show dimly. Under a shader pack it thins into the pack's own sky instead.
- The storm deck from over the veil lies under it (`Starveil.registerOver` draws the sheet after the deck): clouds within
  `veilCloudClear` 40 of the sheet, and far wall masses near the horizon, thin away, the rest show as one violet glow at
  `veilStormShow` 0.55. From below the deck looks as it always did. In the band it fades with the eye's height and is
  gone in the thick of it (`BreathSky.throughVeil`; tour `skyx-veil-dive`). In any other close fog it draws in toward the eye by degrees (`StormBoxes.reach`).

## The drifting storm (`domain/SkyBanks`, `client/SkyStorms`)
Rowen, 2026-12-22: the dragon domain's clouds in the sky biomes too, at random, moving through all of the layers.
- Banks of the domain deck's own storm cloud, 4-14 storm cells heaped into a thunderhead `bankTallness` 1.7 times as tall as the deck's.
  `winds` 3 cross the sky at about `windSpeed` 0.07 b/t, each with at most one bank per `bankCell` 350 square at `bankChance` 0.75.
- Each bank also climbs and sinks through the whole layer (foot at y 308-412, `bankClimbTicks` 24000 up and back), so banks
  hang at every height; it gathers and thins away over `bankLifeTicks` 36000 and is rolled again elsewhere.
- **The storm sea** (Rowen, 2026-12-22: "domain clouds up top even when not in a domain, its the land of the dragons"): the domain's
  storm deck under every sky biome, over a living domain or not. The same banks, broad and close (`seaCell` 150 at `seaChance` 0.95),
  their feet at y 298-306 and their towers standing up among the lowest islands, with rents that show the veil. Its blocks grow
  coarser from `seaFineness` 0.65 of the drifting banks' distance on, at most `seaBanksMax` 72 banks are drawn, and `sea` turns it off.
- A pure function of game time, the same for every player, nothing sent. The server can ask `SkyBanks.density(x, y, z, time, params)`.
- They touch nothing (no effect, no damage); inside one the storm's violet fog closes to `bankFogDistance` 88. Seen only from
  over the Starveil. Clouds: Off hides them, Fast thins them.
- **They never wall off the islands**: boxes within `bankClearing` 64 blocks of the eye shrink away, so none stands as a flat face before
  you, and islands and creatures up to half of `bankLandShows` 280 blocks off show through a bank with `bankLandLeft` 0.4 of it left.
- A bank is one cloud of small see-through blocks, as the domain's (docs/04, `domain/CloudForm`), and turns from one level of detail to the next over
  half a second.
- Cost: a bank's boxes go to the graphics card once and are only moved; two banks a frame at most are made, or made again as the
  eye goes round them (`deckTimingLog` logs it). Under a shader pack they are built every frame, as the deck is. Config: `skyLayer.storms`. Tour: `scripts/tour.sh skyx-storms`; film: `scripts/tour.sh skyx-film` (frames in `run-tour/film/sky-*`).

## Shadows (Rowen's question)
The End has no skylight (`has_skylight` false), so nothing in the sky casts a shadow on the land below; light there is
block light only. A fake shadow was weighed: darkening the ground under islands at world gen bakes a shadow that stays
when the island is mined, and a client decal needs the seed (the client has none) or a server sync, plus a ground ray per
island, for a shadow that would be very soft 150-250 blocks down and is hidden under the storm deck over every Roost
anyway. Not built.

## Life in the open air (`skylife`, Rowen 2026-12-22)
Creatures that need no land, each group in its own patch of air (`SkyHome`). `SkySpawner` places them near players over the
veil, with a cap per sky biome, clear air round them and 48 blocks from an Elder Perch. Every number is in `SkyFlyersConfig`.
Schools keep up with a player who flies on (Rowen, 2026-12-28; `skySpawns.moving`, `Heading`): at a glide they are tried for twice as often, two
in three of the tries ahead, and a school more than 48 blocks behind no longer counts toward the cap (never more than twice the cap about in all).
Look at it with `-PsmokeOnly=skywatch -PsmokeJvmArgs=-Dendoverhaul.skyFly=1.2`: the `SKYWATCH FISH` lines.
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
- **Onlooker flocks**: one full-size eye and small ones (0.4 to 0.7) circling together. They stay with their flock: no beds and no sculk, but a death in their sight is set into a stone, and hit one and the flock fires. One that drank orbs stays, as over the Wastes (docs/19).
- **Puffwisp drifts**: 6 to 10, the plain ones 0.5 to 1.3 in size, 75% with one or two giants (`giantChance`, `giantsMax`), 5 to 9 times the size. A giant throws up what lands on it (sneak to sink through) and any glider
  who flies into its sac, still gliding (`glideBounce`, Rowen: "big jellys let you elyra bounce"; about 30 blocks up), spares
  the fall, and pops into 8 more Breath Gel. No lead, no breeding. A giant has clips of its own (`giant_*` in `scripts/models/puffwisp_anims.py`): it swims a slow stroke of the sac at a time, takes three seconds to come about, and hanging still it winds up its tendrils, rolls on its side or swells and lights.
- **Wandering Liths** (`lith/LithRoute`, `SkyRoutes`): the sky is cut into 448-block squares, most with one Lith, on a
  closed winding loop about 1100 to 1700 blocks round that calls at 2 to 5 islands and climbs over the rest. Planned from the
  seed alone, off the server thread. Ride it; brought down with a rider aboard, it lasts to its next island.

## The Elder Aerie
The High Roost's dungeon (Rowen 2026-12-22: "some structures or dungeons up in the sky are necessary", and of its three
shapes "maybe all of those"). `skylayer/SkyAerie`, config `skyLayer.elderAerie`; one beside the main crag of every Roost by
default, over a broken causeway, clear of the other crags, the thermals and the Eyrie. `/endoverhaul locate aerie`.
- **Hanging Ribcage**: an elder's ribs hung under a crag. Its backbone is the stair: from tusks on the crag's top, or from
  the causeway halfway down, past two smaller nests (one with the hoard, one with the eggs) to the great nest, whose vault stands in the elder's jaws.
- **Hollow Crag**: a rock worn into the coils of the elder that lay wound round it (`SkyAerie.coils`: one long groove, a line of obsidian laid bare in it, and the turns between stand out up to three blocks, so it shows from every side).
  In it a hall behind a mouth of teeth, ribs along its walls and two dens dug out of its sides, each a domed nest with a woven rim under bent ribs, one with the eggs and one for the hoard. A back door cut square through the rock leads to the haulers' yard in its outer face. A Driftvine hangs down a shaft in the roof, on either side, under an arch of bone.
- **Claw Crown**: an open nest in nine great claws, two broken and one never finished, with bone bridges to six perches, the ones with something in them woven nests; which hold
  the eggs, the yard and the hoard changes, and the bridge to an empty one has sometimes fallen.

No two of a form are laid out alike (Rowen 2026-12-22: "vary it up"): the seed picks which nest or den holds what. Three in
four (`aerieHoardChance` 0.75) keep a hoard, a cracked vault with the trial halls' modest loot, in a den, a nest or on a perch, with a small heap of plunder round it (scales, Hoard Crystals, city purpur) that is there without the vault too.

Who made it and who was made to: [docs/23](23-dungeon-makers.md). Every Aerie has the haulers' yard (`SkyAerie.yard`: paved, square to the world, a gantry
and its last load, the urns), and by `aerieCaptiveChance` (0.6) one of the Yoked still in it, held by the domain the Roost hangs over.

The arena floor lies one of three ways in any form (`SkyVolume.relief`, up to `aerieRelief` 3 blocks, a block a step): wallows
worn either side of the core, furrows raked in from the way in and past it, or the ridge an elder pushed up lying coiled. A
gust passes over a hollow two deep.

The Trial Core stands in the great nest and the Trial Vault across from the way in. Themes `elder_aerie_alive` (Wyrms, gusts
and updrafts) and `elder_aerie_quiet` (Seam and Chime Crawlers and Endermites, falling bone); the Stormglass there is bright or dim with the domain. A
Wyrm in a wave is provoked by the core (a calm one has a target and does nothing). Its vault always holds a Dragon Scale or two beside the rest. It pays no Threshold Keys.
The whole Aerie is worked out once as a small block volume and cached; each chunk writes its share. Everything in it stays
above y 325, out of the storm's foot. `SkyAerieTest` walks each form from the main crag to its core, vault, hoard, eggs and urns.
A causeway of the Roosts never misses a slab where the leap over it would be up or down more than a block. Where it ends, feet have worn a way down through
the crag's rim, a step a block with sloping sides and nothing lying in it, so every one can be walked both ways.

## Ruins in the Shoals
`skylayer/SkyRuins`, config `skyLayer.ruins`; `/endoverhaul locate skyruin`. A chain of islets has a ruin a few stepping stones
off its largest one by `ruinChance` (0.105, where there is room: about one every 750 blocks; a quarter of what it was, Rowen 2026-12-30), never in a Roost or a Halo.
- **Torn Tower**: three storeys of an End City tower on the ground it tore loose with, each slid a block off the one under it,
  its far corner ripped open and drifting beside it in lumps. Stairs wind up inside to where the tower's own vault stood, cracked by the fall. By `vaultChance` (0.4) it is still there, with a city's treasure on the open top
  floor (`chests/torn_tower`); else one of the First's Urns stands in its place, here and in a Stranded Ship. two Shulkers (`tornTowerShulkers`) wait on the way, and by `tornTowerWickChance` (0.5) a Wick is still chained at the top, which
  only a hand opens. In two of three (`tornTowerTurretChance`, 0.65) the foot of the next tower still hangs two steps of air past the bridge's end, with one of the
  First's Urns in it (`pots/slipped_mooring`). Inside lies what fell when the corner went. Claw marks run down the wall by the tear, a bridge's stub sticks out of the middle floor, and what stands on that floor shows its use.
- **Slipped Mooring**: an islet a great chain once held. The chain hangs from a pin through a shaft in it, its last link still
  clenched round a piece of what it was tied to. A Driftvine is the way down and back up; two of the First's Urns
  (`mooringUrns`, `pots/slipped_mooring`) and Hoard Crystals lie there, in what is left of a well. A landing stage points at the nearest fixed star. A brick ledge square to the vine's top is the way back out. Only on islets high enough for three links.
- **Stranded Ship** (`skylayer/SkyShipwreck`): an End Ship run up on a small islet, its bow pushed into the ground and its stern over the void, leaning to one
  side. 29 blocks long, laid as whole blocks sheared by the lean, so its deck and floors still walk. In by the hole in its side, half closed with End Cobblestone: the hold with
  two Shulkers (`strandedShipShulkers`), two of the First's Urns (`strandedShipUrns`) and a sculk place in the bow; up the steps under the open hatch to the deck, down into the
  cabin with the ship's vault (`chests/stranded_ship`: a city's treasure, and a Star Chart or rockets; by the same `vaultChance`). The torn sail is moth wing, the anchor hangs from the stern, and every wing husk is
  empty. By `strandedShipMenderChance` (0.5) one of the Stilled stands free by the hole. A third of the ruins (`strandedShipWeight`).
Like the Aerie, a ruin is worked out whole once (`SkyVolume`), cached, and each chunk writes its share. `SkyRuinsTest` walks from
the islet to each vault and urn and back. Tour: `skyx-ruins`, `skyx-ship`.

## The Starward Observatory
`skylayer/SkyObservatory`, config `skyLayer.observatory`; the Halo's dungeon, one under every Fixed Star by default
(`observatoryChance`). `/endoverhaul locate observatory`. The First read the sky here. A stepped bowl hangs inside the inner ring, 19
blocks under the platform: its floor is a star map (constellations of Shelf Crystal joined by slate), twelve pillars stand round
the rim for the hours, one side has broken away. Underneath it is as carefully built: rings stepping down to a hub, eight ribs,
one course of slate, and a crystal plumb bob on a chain that points straight down at the hole. Two broken bands of an armillary
sphere and four worlds stand round the star overhead. A stair winds down from the spoke, so a trip to a Fixed Star lands a player
on the way in.
The floor lies one of three ways (up to `observatoryRelief`, 3): a dial, each hour a step higher from the glass round both sides
and down again; orbits, a ring of raised floor and one of sunken round the core; or benches that climb toward the glass.
Two or three side rooms (`observatoryMinRooms`, `observatoryMaxRooms`, 0 to 3) are cut into the bowl's tiers behind arches. The first is
the chart room, with the sky in crystal on one wall, a count of dragons in obsidian on the other and a cracked vault (the trial halls' modest loot);
the second is where the watchers stood, a niche each round a dry well, with a free Stilled in one by `observatoryWatcherChance` (0.8), which keeps within `stilled.watcherRadius` (3) so it stays out of the fight; in the third lies a star
that fell through its outer wall, Hoard Crystal in its rock. Why: [docs/23](23-dungeon-makers.md). Where they open varies a little.
The Trial Core stands on the map and the Trial Vault under the great glass, across from the stair; it always holds a First Trinket or a Star Chart, a map to one of the two nearest Elder Aeries (`loot/StarChartFunction`, `starChartScale`, `starChartAmong`). One theme,
`starward_observatory` (Halos lie outside every domain, so there is no alive and quiet): Shellless Shulkers (not Shulkers: their bullets float a player out of the open bowl and the trial fails) and the Stilled who kept its watch,
a Shellward last; crystal falls from the sphere. Its Glare can only be hidden from, so four sighting stones stand on the map, each notched
where a star was lined up, a few steps from nearly anywhere in the fight (`SkyObservatoryTest`). It pays no
Threshold Keys. `SkyObservatoryTest` walks from the landing to the core, vault and urns and back up. Tour: `skyx-observatory`.

## Not built yet
Wing Membrane shedding at the Roost,
Stormglass as a Wellkeeper ask / well offering, and seeing the Fixed Star through the veil with First-sight.

## Tests
Unit: `SkyMoultTest`, `SkyLayoutTest` (biomes by height, crags in their footprint and clear of the Eyrie, shapes stay in their chunk and in
the sky band, all that hangs, stands or is poured on an island is held there, Halos only in the wild Wastes, an empty chunk costs nothing). `MigrationMapTest` (every route is open air, runs on from leg to leg and is the same each time). `SkyRoutesTest` (loops are open air end to end and call at real ground). Game tests: `MoultGameTests`, `SkyLayerGameTests`, `SkyFlyersGameTests`. Smoke: the
sky layer check in `SmokeTest`. The dragons' sky: `SkyLifeGameTests`, and the slain-domain smoke check (a Wyrm in the sky is spared), `-PsmokeOnly=skywatch` (who shows up in each sky biome, how soon, what they do) and `-PsmokeOnly=skyfollow` (a player follows Veilwings home).
Tour: `scripts/tour.sh skyx` (`skyx-life`: who a player finds in each sky biome; `skyx-fly`: skyfish, flocks, drifts and Liths up close; `skyx-dress`: what is on the islands; `skyx-migrate`: the routes, their schools and a ride on one; `skyx-moult`: the Moult, whole, walked and shed in; `skyx-aerie`: the Elder Aerie in each form).
