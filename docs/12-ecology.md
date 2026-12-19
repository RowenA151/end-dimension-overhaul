# Ecology

_Part of the [End Dimension Overhaul design](../README.md). Source: consolidated design doc v2, 2026-10-01._

The End has three biospheres, oldest to newest, that push against each other, and the boundaries are readable. Sphere 1, the Origin: the First, who predate everything, whose biology is dimensional and whose residue is sculk. Sphere 2, the Corruption: things that arrived and were warped, or grew from the void directly; Endermen are corrupted First, Endermites are scavengers, shulkers evolved once space had a reliable inside. Sphere 3, the Dragon Domain: dragons stabilised reality in their territories and an ecology grew for that stability, which degrades without it. Sphere 1 retreats from Sphere 3, Sphere 2 lives in both, and when a domain clears Sphere 3 collapses, Sphere 2 fills in, and over days Sphere 1 approaches the former boundary.

The ethereal rule: no ambient End creature persists. Density is computed from the registry at spawn time (domain age, active state, distance to the dragon's routes), creatures fade in when observed and out when not, and nothing is saved. This sidesteps the loaded-chunk problem that would otherwise make density-as-age meaningless, and it suits the tone. The exceptions are what players deliberately keep: leashed Grazers, tamed Drifters, tamed Vaulters, leashed or fed Puffwisps, Brewers, the First, and Chorus Crawlers living in a crafted hive.

Full entries with plates, behaviours, interaction tables and drops are in the [Bestiary of the End](../bestiary/README.md). The roster and its build status:

| Entity | Sphere | Role in one line | Status |
| --- | --- | --- | --- |
| The First | 1 | Source of First Liquid; the only sculk growers; the well is the exchange | Core |
| Void Mote | 1 | Drifting lights that mark First territory; bottleable | Core |
| The Hollow | 1 | A fading First; save it with Motes and a well, or witness it for an Echo Shard | Core |
| End Brewer | 1 (domesticated) | A living brewing stand the First tend; leashable | Core |
| Chorus Crawler | 2 | Reinstated 2026-12-15: hive colonies that grow chorus and stabilise it outside domains (no taming; trees stay worldgen-only) | Built |
| Void Drifter | 2 | The End's fish; the large one is the grounded player's boat; drops Drifter Fillets | Core |
| The Peeled | 2 | An Enderman unwinding toward First; brought to a well it supercharges it, and a full First steps out and joins that village (up to `peeled.villageCap`, 8; never as Elder; built 2026-12-18) | Core |
| Vaulter | 2 | Leaping mount for island tops, gaps and cliffs: a chorus inchworm that arches and snaps straight; tamed with Driftberries while you are not staring at its face | Built (T12) |
| Puffwisp | 2 | A drifting gas sac over the Wastes and Shelf: lowers gravity round it, and its lead holder falls slowly; pops into Breath Gel | Built (T20) |
| The Custodian | 2 (in Sphere 3 cities) | A First the city finished corrupting; guards the top vault; slow while watched, blinks when not | Designed, not scheduled |
| The Onlooker | 1 | Drifting eye, common in the Wastes; an XP bank with one shared sight, covers a death, warns of threats | Built (2026-12-19) |
| Aberrant Enderman | 2 | A converted First; hunted by its kin | Core |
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
| Hoard Crystal | Block | Small veins in island cores (Void Slate); mined it drops only XP (8-16, +3 per Fortune level), Silk Touch keeps it; made by pouring about ten levels into End Stone (crouch-use, empty hand). Its shards are drawn at full light (an emissive overlay in the block model; the block itself gives light 3, `hoardCrystalLight`) so they read as XP, not moss, in the End's dim light; Steeped End Stone's glints are drawn brighter at each of its three stages | Built (2026-12-18; glow from the client pass the same day) |

The two rows marked "Designed, not scheduled" are Rowen's reworked maybes of 2026-12-15 (the Vaulter was built on 2026-12-16, Pinstone, the Peeled's First and the Elder Wyrm on 2026-12-18). Their full designs are in [The maybes, reworked](19-maybes-reworked.md); none is queued to build.

Vanilla synergies worth keeping: frogs eat small Void Drifters for a Void Froglight (built 2026-12-19, see Small life below); a large Drifter is ridden like a horse (sprint, and a charged breach that clears about a hundred blocks, up from the low sea onto the islands, and throws its rider ashore when it comes down over land), and Chorus Fruit on a Stick urges it on like a strider; Brewers lead-link like llamas; tamed cats suppress Wyrm-shadows. (An Echo Shard making a Warden hesitate was cut on 2026-12-19: never built.) The Void Shard is cut along with its prismarine conversion: Drifters drop only fillets, and nothing in the End needs another loose material. Large amethyst-cored chorus trees are seeded by worldgen in Chorus Groves and harvest like a geode.

## Built (2026-12-17, feature audit B: drops and the End Furnace)

- Void Drifter: drops a Drifter Fillet (raw cod's food), one from a small Drifter and one or two from a large one, plus Looting, cooked if it died burning. Fillets cook in a furnace, smoker or campfire into a Cooked Drifter Fillet (cooked salmon's food); both are `c:foods` (raw and cooked fish). They are left out of vanilla's cat and ocelot food tags for now.
- Chorus Moth: drops Moth Dust now and then (0-1, plus Looting). Moth Dust is a bone meal for chorus only: a chorus flower of any type grows one step (vanilla and Unstable flowers as a random tick grows them, the moth's own step; a Stabilised flower one step of its shape, or a picked bud ripens), and Breath Moss and Grove Sprouts take it as they take bone meal. On anything else it does nothing and is kept.
- Endermite: a player kill drops an Ender Pearl at `endermites.pearlChance` (0.2; global loot modifier `endoverhaul:endermite_pearl`), on top of the rare Eye of Ender.
- End Furnace: no longer only a furnace in an End Stone look. Chorus fuels (item tag `endoverhaul:chorus_fuel`: the litters, Chorus Bales, chorus wood, planks and their family, Popped Chorus Fruit) burn `materials.endFurnaceChorusBurn` (2.0) times as long, and End foods and End stone (tag `endoverhaul:end_furnace_fast`: Grazer Flank, Drifter Fillet, chorus fruit, End Cobblestone, Cobbled Void Slate, End Stone Bricks) cook in `materials.endFurnaceFastCook` (0.5) of the time.

## Built (2026-12-16, overnight build)

- Breath Grazer (T10): cruises 10-18 blocks up and swoops onto Breathblooms and chorus flowers to graze; breeds on a Breathbloom; violet, lavender and rare rose-gold colours (more rose-gold near the Roost, mostly lavender on the Margin); each orb has its own hitbox. Its bulbs give Breath Gel (T9), never Dragon's Breath, which comes only from the dragon (the 2026-12-17 audit's gel-to-breath recipe was taken back out on 2026-12-18). Grazer Flank is its meat.
- Wyrm (T10, T9): idles, rests curled in one- or two-block ground hollows, swoops; struck, it gives a one-second warning, then bites for a while. Sheds and drops Wyrm Scales and bones instead of Phantom Membrane. The Wyrm Shadow still drops membrane now and then. Wyrm Eggs (laid by two Wyrms in a large chorus crown of an old domain) that a player moves with Silk Touch and sets down are tended (block state `tended`): they hatch only in the End inside a living domain or a Heart's zone, like any egg, but their hatchlings are **tended Wyrms** (`tendedWyrms`, 2026-12-19 gameplay audit ticket B): kept for good (persistent, so a dead domain never takes them), homed on the egg's spot for life, drifting within `tendedWyrms.homeRange` (12) of it when grown and never off after breath (a grown one led on a lead and let go takes that spot as its new home); they never burst at players and never nest. They shed Wyrm Scales there while nourished at `tendedWyrms.shedShare` (0.5) of a wild Wyrm's interval, and a grown one fed Breath Gel sheds one at once, at most once in `tendedWyrms.gelShedCooldownTicks` (6000). Laid hatchlings still grow up into ethereal wild Wyrms. Game tests `anEggSetDownByHandHatchesTendedWyrmsThatStay`, `aTendedWyrmShedsAScaleForBreathGel`.
- Tear Frog and Chorus Crawler (T11): the frog is remodelled with glowing sacs and eats Endermites (experience only). Crawlers walk and climb, phasing only over gaps or when fleeing; they chew a chorus block for six seconds and weave the lowest block of their hive's plant into Stabilised Chorus over twenty seconds. Only Crawlers of a crafted hive stabilise; wild nests, now also in pith-tree trunks, only speed growth.
- Vaulter (T12): the Looper. Hold jump to arch and charge (spine nubs light), a full charge leaps five jumps high and glides about 20 blocks; no fall damage. Drops Husk Segments (four make a Chorus Bale).
- Every other creature (T13a) has idle variations and active states; wild Brewers turn up in the Grove.
- Mounts (T17): the Chorus Saddle (optional by default) makes a Drifter or Vaulter handle better; the Tether Lead holds across blinks and pulls Drifters and Grazers after you; a Brewer's Cage carries a Brewer and lets you use it through the bars.
- Puffwisp (T20): Claude's balloon mob. Floating for everything round it and Floating II for whoever holds its lead; a pulse lifts small creatures; breeds on Breath Gel.

## Uses for one-use items (audit 2026-12-17, ticket A)

- Coral Dust on bleached Domain Coral, a bleached fan or wall fan wakes it at once, only where living coral could live (`DomainCoralBlock.fed`: an active domain or a placed Heart's zone); one dust a use. Elsewhere nothing happens and the action bar says why.
- Shelf Crystal: four round a Breath Gel craft a Drift Crystal; it stands in for amethyst shards in a spyglass, tinted glass (two), a calibrated sculk sensor and the Amethyst Spyglass (`*_from_shelf_crystal`).
- Duskcap Stew (`endoverhaul:duskcap_stew`): Duskcap, Chorus Fruit and a bowl, shapeless; 6 hunger and 7.2 saturation like mushroom stew, `dishes.duskcapStewNightVisionSeconds` (30) of Night Vision; stacks to 1, gives the bowl back; in `c:foods` and `c:foods/soup`.
- Popped Chorus Fruit is furnace fuel, `chorusWood.poppedChorusBurnTicks` (100, a stick).
- Tests: `CoralGameTests.coralDustWakesBleachedCoralOnlyWhereItCanLive`, `EndDishesGameTests.duskcapStewFeedsAndGivesNightVision`, `AuditUsesGameTests` (recipes, the fuel, a placed Relay mines and a generated one does not), `FirstGameTests.aTrinketCarrierIsGreetedMoreKindly`, `AnchorGameTests.sealedFirstLiquidChargesAnAnchorFullyOrUnseals`.

## Small life pulls its weight (gameplay audit 2026-12-19, ticket D)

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
