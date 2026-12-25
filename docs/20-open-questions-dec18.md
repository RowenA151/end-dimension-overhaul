# Open questions settled, Dec 18

_Part of the [End Dimension Overhaul design](../README.md). Rowen's answers of 2026-12-18/19 to the last open design items, from a one-question-at-a-time Q&A._

Rowen said "build" on 2026-12-19. Sections marked **Built** below are in the game; the rest is still design only.

Some items on the open list were already settled before the Q&A:

- **Crystal tempering:** cut on 2026-12-15 ([The maybes, reworked](19-maybes-reworked.md)).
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

## Young dragons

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

**Raised at the nest (2026-12-25).** A player can also have an Eyas raised, by feeding the Brood Heart of a living Ragwing or Veilwing (docs/05). Such a one makes no domain of its own.

## First-sight

Rowen (2026-12-19): "First sight should be an effect and also an enchantment for the spyglass. It modifies your vision making it all purply but it also directly draws lines from portals showing their immediate direction." Then: "don't make it a potion at all the first can gift you with the enchant."

- **What it is:** a spyglass enchantment. While you look through an enchanted spyglass you have the First-sight effect.
- **The view:** the violet grade (sky deep violet, End Stone dark olive, chorus and crystal cold teal), the look parked in [The maybes, reworked](19-maybes-reworked.md).
- **Gate lines:** from every gate in view (Rift Gates, extra Rift Gates, Overworld satellite portals), a line is drawn outward toward its linked pair. When the pair is in another dimension, the line goes straight up into the sky.
- **Where it comes from:** only as a gift from the First. You hand a First Trinket to one of the First (as with its other trinket gifts) and it enchants your spyglass. There is no potion and no First Liquid cost.
- **Dropped:** the earlier ideas of paths, doors and rooms in First ruins that only exist while you can see them, and the Bearer.

**Built (2026-12-19).** See [The portal network](06-portal-network.md) for the details and config (`firstSight.*`). Notes on how it came out:

- The First-sight "effect" is the view itself while you look through the glass, not a status effect with an icon: there is nothing to drink and nothing to time.
- Handing over a trinket with a spyglass (plain or Amethyst) in the other hand enchants that glass instead of rolling a gift; the First rests afterwards as with any gift. A glass that already has First-sight gets an ordinary gift.
- The grade is a screen pass after the level, so it does not touch the lightmap or fog; it runs under an Iris shader pack too, on the pack's finished frame (only with `shaderPackPostEffects` off are the fog tinted violet and a violet wash laid over the frame instead).
- Gates in view means the gates within 160 blocks in loaded chunks; the server sends them to anyone carrying a First-sight glass and the client draws them only while the glass is up. End frames and Threshold frames count, lit or not, and always point straight up. A Rift Gate pair standing within reach draws one line between its halves.
- Screenshots: `/mnt/project-files/weak-spots-2026-12-18/sight/`.

## The rare void enchants

Starsight folds into First-sight. One spyglass enchant now names stars, locks a star for Phase travel, and gives the violet view and the gate lines. The rare set is **Voidstep, Voidbane and First-sight**. Vault loot that rolled Starsight books rolls one of the other rare books instead, so First-sight only comes from the First.

**Since 2026-12-23** Voidstep and Voidbane are gone and vaults hold no enchanted books (docs/24); First-sight stays the First's gift.

**Built (2026-12-19).** The `starsight` enchantment is renamed `first_sight`: every Starsight check (names, scans, aiming, the worn-glass pick) is First-sight's now, and the Starsight game tests run on it. Starsight is not kept for old worlds: a spyglass enchanted with it in an older build loses it. Vaults roll their rare book from `#endoverhaul:void_rare_loot` (Voidstep, Voidbane); `#endoverhaul:void_rare` still names the three for tooltips and binding. "From the Void" now asks for a Voidstep or Voidbane book.

## End Crystal and the Drift Crystal

A player-placed End Crystal within 4 blocks of a placed Drift Crystal powers its low-gravity field for free and for good, the same way a Dragon Heart does. The End Crystal still explodes if it's hit.

**Built (2026-12-19).** `shelf.endCrystalRange` (4). An End Crystal set down from the item (no bedrock base) counts; the crystal checks once a second with its Heart check, its stored XP is not touched, and Jade says "Runs on an End Crystal". Game test `anEndCrystalPowersAPlacedDriftCrystal`.

## The Ribbons (Built, 2026-12-19)

The 2026-12-18 lens profile removed the lip, but narrow strips still read blocky where they run diagonally across the block grid. Rowen picked both fixes:

- Strips about 50% wider, with a flatter crown.
- Edges crumbled by noise: notches, loose chunks just off the edge, and short overhangs, so the steps read as erosion.

**Built** (2026-12-19, Rowen said build): strips 4.5 to 30 blocks wide with a flatter crown, edges worn, notched, undercut into short shelves and shedding loose chunks a few blocks out (lumps of rubble with tapered undersides, not boxes), never as floating dust. Every number is in `terrain.ribbons`; details in [Biomes](11-biomes.md#the-ribbons-and-more-vertical-terrain-v1-j-2026-12-17).

## Domain biomes: the Breath Fen

**Status: Built (2026-12-19).** See [Biomes](11-biomes.md#the-breath-fen-2026-12-19).

Rowen (2026-12-19): add one more biome, but not one that only shows up in domains. "Just make the variant with no life be extra extra extra dead." Rowen's view is that biomes are a crutch and everything should be as dynamic as it can be. A biome exists everywhere, and a dragon nearby should bring any of them back to life to some extent.

- **Breath Fen:** low, misty hollows in big islands, Breath Moss floors and tear pools. Where life is high it is the lushest place in the End: Breathblooms, Grazers nesting, thick haze.
- **With no life:** extremely dead. The moss is grey and crumbles to bare stone, the pools are dry and cracked, there's grey ash in place of haze, nothing spawns and there's no sound.
- **Placement:** noise patches anywhere in the End, so most of them are dead and the few near dragons are alive.
- **General rule this sets:** every biome's look should follow the live life value as far as it can. The biome only decides what is there, and life decides how alive it looks.

## Dragon variants

Variants are shaped by the dragon's age (how long its domain has lived), not by the biome mix:

- **Young:** paler, quicker, shorter breath.
- **Old:** darker, scarred, slower, longer and heavier breath.
- The age shows in steps (config) and is saved with the domain. A resummoned dragon starts young again. Young dragons (above) are the youngest stage and never age into an adult.

**Built (2026-12-19).** A dragon's age is its domain's: since the world began for one never killed, else since its dragon came back (a resummon or a wild return), so a dragon that comes back starts young (`dragon.DragonAge.ageTicks`, the rule the Elder Wyrm's and Grazers' domain age already used, read from the registry's saved times). One step per `dragonAge.stepDays` (8) in-game days up to `dragonAge.steps` (3); the server reads it every `dragonAge.checkTicks` (100) and syncs it with the dragon. Step 0 shows the young look, the last step the old look, the steps between the plain one (`textures/entity/dragon_age/`, made by `scripts/dragon-age-textures.py` from the Eyrie and wild dragon textures: paler and washed out; darker, drawn toward dusk, with pale healed slashes). Size, flying speed, breath length and breath weight ease from `dragonAge.young*` (0.92, 1.15, 0.7, 0.85) to `dragonAge.old*` (1.08, 0.85, 1.5, 1.3) across the steps: size scales the model and every hit box with the kind's own scale, speed scales vanilla's flight push, the perched breath's phase and cloud last vanilla's 200 ticks times the length (`DragonBreathAgeMixin`), and every breath cloud it makes (the perched breath, a fireball's pool) is that much wider, a fireball's pool lasting that much longer (`dragon.DragonBreathAge`). Applies to the Eyrie's dragon and to wild dragons; young dragons are a creature of their own and never age into adults. Outside the End (and as a prop with no AI) a dragon keeps the age it was given. Game test `ageStepsChangeADragonsSizeSpeedAndBreath`; unit tests `DragonAgeTest`.
