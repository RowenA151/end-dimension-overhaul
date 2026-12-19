# The dragon

_Part of the [End Dimension Overhaul design](../README.md). Source: consolidated design doc v2, 2026-10-01._

Every cluster has its own dragon and its own fight. Vanilla's dragon fight is a singleton hard-wired to the End's origin, so the fight controller is rewritten per cluster from the start: pillars, crystals, a boss bar scoped to players inside the domain, the perch, the kill, the resummon. The vanilla dragon is cut. Its pathing and phases are hard-wired around (0, 0), so every cluster's dragon is a new entity: the vanilla model, textures, sounds and attack set (strafe, charge, breath, perch) on an AI written for a moving centre, a patrol route and a perch cycle. The vanilla dragon never spawns in this End. The fight is vanilla-style with the domain and crystal mechanics layered on, and it is never required to use the Eyrie as a hub; keys do that one link at a time. The dragon is not static: it patrols and perches on a cycle, its flyovers thicken the breath along its routes, and it replants broken Chain Posts, one every few minutes along its route.

The design goal is that a server argues about whether to kill it. The living dragon gives services; the kill gives objects. Neither is the wrong answer.

## What a living dragon gives

| Service | How | Status |
| --- | --- | --- |
| Falling XP | While flying inside the Roost the dragon trails XP orbs. Standing in the most dangerous part of the domain is paid for | Accepted |
| Dragon Scales | Shed one per perch cycle (every 5–8 minutes). 30–60 minutes of farming matches a kill's drop | Accepted |
| The Roost | Sphere 3 at full density, the storm, breath thick enough to bottle by walking | Accepted |
| Heal-spill XP | Each crystal heal spills XP around the pillar | Built (2026-12-18): each time a crystal mends the dragon, `dragon.healSpillXp` (3) XP spills as up to three orbs on the ground `dragon.healSpillRadius` (8, three quarters to all of it) from the crystal round its pillar's foot (the crystal itself where that side is void), at most every `dragon.healSpillInterval` (40) ticks per dragon (`ClusterDragon.spillHealXp`, from vanilla's heal via `DragonCrystalRingsMixin`). Game test `aHealingCrystalSpillsXpRoundItsPillar` |
| Farms | Breath Grazers, Wyrm scales, Domain Coral, intact Domain End Cities | Accepted |

Crystal tempering (an item in a pillar-top cradle, raised one enchantment level by the healing beam) was cut on 2026-12-15: interesting on paper, bad to play. Void Enchantments and Overcharge already cover power past max. See [The maybes, reworked](19-maybes-reworked.md).

## What the kill gives

| Object | What it does | Status |
| --- | --- | --- |
| Dragon Heart | One per kill. Required to resummon and not consumed by it. A spare heart placed anywhere projects a \~48-block mini-domain: breath, Grazer survival, coral, stabilised chorus, and it restores Destabilised creatures that reach it | Accepted |
| Dragon Head | Guaranteed drop; the Enderman pacification item becomes a boss reward rather than a lucky ship find | Accepted |
| Dragon Wings | Two wing membranes. Combined with an elytra: the Dragonwing Elytra, which Chain Posts ignore. Base durability 864 (twice an elytra), burned 4× faster inside an active domain, repaired only by wing membrane (50%) or Dragon Scales (25% each). A vanilla Elytra also mends in an anvil with Wing Membrane or Wyrm Scale, besides Phantom Membrane (item tag `endoverhaul:elytra_repair`, mixin `ElytraRepairMixin` on `ElytraItem#isValidRepairItem`, 2026-12-18) | Built (37q) |
| The Eyrie Vault | In the vault pod at the top of the Eyrie Spire (moved from under the perch on 2026-12-16), keyed to a Dragon Scale. Vanilla vault rules: opens once per player, ejects items, no screen. Opens only after that cluster's dragon dies; resummon does not reset it. Loot: always one loose Rift Gate pair and one Drifting Ender Eye, plus two rolls from Void Enchantments, the End trim template and Dragon Scales, and a 12% chance of the music disc "Lattice" | Accepted |
| Dragon Scales | 4–8 per kill | Accepted |
| The breath storm | The Roost's storm and atmosphere collapse inward. For minutes the Eyrie is thick with bottleable clouds; older domains collapse harder | Accepted |
| XP | Vanilla's pattern: a large sum for a cluster's first kill, a small one on repeats | Accepted |
| Every link lit | All Eyrie portals unlock in sequence as the chains snap | Accepted |

## The kill's visible cost: Destabilised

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

## Resummoning

Place the Dragon Heart on the perch pedestal and End Crystals on the obsidian pillars. The heart stays on the pedestal. The dragon is reborn, the domain re-enables, the storm returns, un-travelled links re-chain (links travelled in both directions never shut off), Destabilised creatures recover, and any First who colonised the former domain convert to Aberrant Endermen. A cluster whose heart lies on the pedestal is a cluster anyone can revive; a cluster whose heart someone pocketed is one person's decision. Hearts are farmable through the kill-and-resummon loop at the price of four crystals, the fight, and another round of decay per heart.

The dragon egg is a trophy and a tool rather than a key: crafted with an Eye of Ender it becomes the Draconic Compass pointing at the nearest living dragon, and held in the offhand it pulses faster as you approach one. Set on a placed Dragon Heart in a slain domain it re-seeds the domain's life over `life.seedDays` days, the no-fight alternative to a resummon (see [Dragon domains](04-dragon-domains.md)). A dragon pet is out of scope.

Vanilla instruments in the End (2026-12-18): a plain Compass (not lodestone-bound) points to the nearest Eyrie whose dragon lives (its perch; `DragonSense.nearestLivingEyrie`), which the server sends each player in the End every `egg.eyrieSyncTicks` (40) when it changes (`dragon.EyrieSense`); with none in `senseCells` it spins as before, and a lodestone compass is untouched. A Clock in the End shows the Overworld's time of day (the End's day time follows the Overworld's; `item.EndInstruments`, `client.EndInstrumentsClient`). Both have a tooltip line and switch off with `egg.compassFindsEyrie` / `egg.clockInEnd`.

## Built (2026-12-16, overnight build)

- No exit portal (T2): the nest is not a portal. Nothing lights on the kill and the resummon has nothing to close; one block of bedrock, flush in the floor of the nest's hollow, is the perch and the Heart's pedestal (round 3, 2026-12-17: the post is gone). The crystal pillars scatter loosely between `pillarRingRadius` and `pillarRingMax` (38 to 190 blocks) from the perch, each walked inward off void and other structures, and the dragon heals from any of them.
- The nest (T13): trees cleared round the perch, a rugged massif rather than a dome or a cone (weak spots 2026-12-18; ticket "nest", `dragon.NestMassif`, config `eyrie.massif*`): its footprint stretched along a long axis and lobed by a slow angular noise, one side breaking off as a cliff (End Stone with its Void Slate strata showing) while a long gentle skirt runs out to one side across from it, a sub-peak standing off the hollow higher than its rim with two lower shoulders out to the sides, the whole mass leaning toward the sub-peak, buttress spurs running down the flanks with gullies cut between them from the crown, and broken shelves of ledges (`terraceStep` apart, bare Void Slate risers) in a few sectors only, so its outline changes as you walk round it; the north breach and scree spur stay clear of all of it; three to five tors of Obsidian, Void Slate or banded End Stone standing out of the flanks, an uneven lip of single-rock fangs round a clear scorched hollow, the burn fans running down from the rim, and plain End Stone in large patches between (no per-block mix of soils); a scree spur as the stair up to the perch, pillar shards, Scale Piles on Worn End Stone (broken, one gives a single Dragon Scale; Silk Touch takes the pile, 2026-12-18), crystal cradles (an amethyst cluster between End Rods, never a crystal that would heal the dragon). The pillars stand further out with a gap facing the Eyrie Spire. Dragon fireballs scorch End Stone. The Eyrie Spire's back, toward the perch, is worked as its front is (weak spots 2026-12-18): stepped buttresses under the gallery either side of the bridge, slits through the lower wall, the upper tower banded in Void Slate across its back with a corbelled cornice and a row of slits over the mural, a broken balcony hanging on corbels (its fallen end lying on the gallery below), and a corbelled bartizan with a slate cone and an End Rod breaking the upper tower's outline.
- The breath zone (T13, Rowen 2026-12-17): round every perch and every wild dragon's nest (V1-A), in every biome, the dragon's breath hangs too thick for anything to live. Within a radius that wanders round the perch with low noise (48 to 96 blocks, about 64 most often, differing per Eyrie by luck) and fades out across a loose ragged fringe, no trees, chorus, flora, coral, moss, sprouts, Driftvine or void-tendrils grow and no creature spawns naturally (the dragon and its fight's mobs still come). The ground is burnt, and reads as burnt from the air (weak spots 2026-12-18, `dragon.BurnPattern`): a dark core of Scorched End Stone round the perch, burn fans thrown out from it (`burnFans`, up to `burnReach` of the radius) and streaked into rays pointing away from the perch, fading through Crusted End Stone, and a bleached rim of Worn End Stone (`burnRim`) in from the zone's ragged edge, all in large contiguous patches with no lone stray blocks (a column whose four neighbours all differ takes their mark). The Roost's own ground round the hill takes the same pattern, so the fans run on unbroken from the hill out into the zone, and a faint haze of breath motes drifts there, so the ground about a fight is bare. Config `eyrie.breathZone*`.
- The dragon at rest (T13, T13a): unprovoked it sits curled on its perch, stirs, stretches and roars at the sky now and then, gets up quietly to fly its circle or patrol and lands again. A player's hit, a crystal a player breaks, or a step onto the dais wakes it into the fight; it calms after a minute without provocation.
- Weather (T14): a Dragon Storm wakes it to circle, and its lightning strikes the pillars; in a Hush it sleeps deep and shrugs off the first few hits.
- The Eyrie Vault opens with a Dragon Scale once the dragon is dead, as before; opening it earns The Spire's Hoard.
- Age (docs/20, 2026-12-19): a dragon's look and strength follow its domain's age in `dragonAge.steps` steps of `dragonAge.stepDays`: young adults paler, a little smaller and quicker with shorter, lighter breath; old dragons darker and scarred, larger and slower with longer, heavier breath. A resummoned dragon (or a wild one returning) starts young. A wild dragon whose young are hurt comes after the attacker. See [Open questions settled, Dec 18](20-open-questions-dec18.md).
