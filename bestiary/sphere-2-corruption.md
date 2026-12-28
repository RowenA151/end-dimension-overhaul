# Sphere 2 · The Corruption

Things that arrived in the End and were warped by it, or grew from the void or the End Stone itself. Endermen are corrupted First. Shulkers got up out of the End Stone, small and soft, and grew a shell once there were rooms to live in. Most of what arrived came down with the dragons' dimension when it merged into the End: see [13-lore](../docs/13-lore.md).

## Chorus Crawler
_Creature · Passive · **Proposed** (reinstated 2026-12-15; cut 2026-12-14)_ — A colony creature that lives in hives on chorus, grows it, and eats the instability out of it so it settles into Stabilised Chorus. Full design: [research/end-ecosystem-blocks-v2-2026-12-15.md](../research/end-ecosystem-blocks-v2-2026-12-15.md), "Reinstated mob: the Chorus Crawler".

**Habitat.** Chorus Nests on chorus plants in Chorus Groves, more rarely in the Wastes; player-made Chorus Hives anywhere near chorus. Never within a First well's range.

**Field notes.** Hand-sized, segmented, many-legged, pale chorus purple. It hops stalk to stalk by phasing, an imprecise absorption of the chorus plant's dimensional adjacency: it eats the instability, so the plants it tends settle as they do in a dragon's stable space. Presentation stays cold: it can't be tamed and it ignores players.

**Behaviours**
- Lives in a hive (3 per hive) and persists like bees; wild ones fade under the ethereal rule.
- Feeds on chorus in range: grows chorus flowers, and from a crafted hive seeds a plain plant stable or unstable, then charges its ripe buds, for Charged Chorus Fruit, drops Chorus Litter.
- Fills up while feeding and deposits at the hive (fill level 0 to 5).
- Scatters for a day if its hive is harvested while it's home, unless a campfire burns under the hive.

| Input | Response |
| --- | --- |
| Shears on a full hive | 2-4 chorus fruit: of the kind the colony mostly fed on (stabilised, unstable or plain) |
| Chorus Flower (two Crawlers) | Breeding: a nymph |
| Killed while full | Drops its load (1-2 fruit) plus Chorus Litter |
| Grazer breath cloud over the hive | Fills twice as fast for a minute |
| Drift field | Hop range doubles |

**Drops.** Chorus Litter; chorus fruit when full.

**Design notes**
- Was cut for whimsy (taming, fruit-on-a-stick, item fetching, Ender Pearl self-planting). All of that is gone; large chorus trees stay worldgen-only.
- Tear Frogs eat nymphs. Model: GeckoLib (cling, feed, phase, swollen, nymph).

## Void Drifter
_Creature · Passive · **Core**_ — The End's fish. The large one is how a grounded player crosses the void.

**Habitat.** The void-tear ocean below every island, densest in the Void Kelp Forest and around large surface pools. Present inside domains as well as the Wastes.

**Field notes.** Partially transparent; the void is visible inside them. They drift rather than swim, adjusting direction slowly. Void tears are their medium the way water is a fish's. The large variant is the load-bearing creature of the first playable: with the void ocean everywhere, a ridden Drifter is a boat that works inside domains and across the Wastes, and it is the non-elytra answer to being grounded.

**Behaviours**
- Drift on void currents; natural lanes between islands.
- Large variant carries a player (and anything leashed) through void tears without triggering Overworld transport.
- Small (and baby) Drifters no one keeps are frog food: a frog's tongue swallows one whole and it leaves a Void Froglight in the frog's colour (built 2026-12-19, `FrogCanEatMixin`, `smallLife.frogsEatSmallDrifters`). Named, leashed, bucketed or ridden ones are safe.

| Input | Response |
| --- | --- |
| Bucket of Void Tears | Catches a small one, like a fish bucket |
| Chorus Fruit | Breeding |
| Chorus Fruit on a Stick | Steers a ridden large Drifter (strider logic) |
| Player mounts a large one | Void-tear transit with no Overworld transport |

**Drops.** Drifter Fillets. Frog eats a small Drifter: Void Froglight. (The Void Shard was cut on 2026-12-14.)

**Design notes**
- Build before any other creature; it is rung 1 of the accessibility ladder.
- Reuses vanilla strider and fish-bucket behaviour almost entirely.
- Presentation: wrong to look at, not cute.

## The Peeled
_Vanilla variant (Enderman) · Conditional · **Core**_ — An Enderman far from every anchor, unwinding back toward something older.

**Look.** Vanilla Enderman model, slightly shorter, desaturated texture; occasional stretch-phase glimpse instead of a full teleport.

**Habitat.** Deep wastes only, far from both domains and the First's wells. Always alone.

**Field notes.** Non-hostile unless provoked. Occasionally shows a stretch-phase flicker rather than a teleport, as if remembering how it used to move. It is the only renewable source of a well supercharge.

**Behaviours**
- Wanders alone; no eye-contact aggression.
- Standard Enderman combat if provoked.
- Brought alive to a Void Well: the First gather, it steps into the well, the well supercharges.
- Built 2026-12-18: a moment later a full First steps out of the well with the First's arrival and joins that well (its next role, never Elder), up to eight First at one well (`peeled.villageCap`); at eight the well still supercharges but no one steps out. See [docs/19-maybes-reworked.md](../docs/19-maybes-reworked.md).

| Input | Response |
| --- | --- |
| Led (leashed) to one of the First's wells | Well supercharge, and a full First steps out to join it (below its ceiling of eight) |
| Provocation | Standard Enderman combat |

**Drops.** Higher XP than a standard Enderman (`peeledDrops.xp`, 10; an Enderman gives 5); Echo Shard (small chance); Sculk Sensor.

**Design notes**
- Built. A leashed Peeled crosses a Rift Gate with its holder (leashed mobs within `rift.leashRadius` travel along, an Ender Pearl each), so one found in the deep Wastes can be walked home. How a player learns of it (gameplay audit ticket E, 2026-12-19): a Jade line (it can be leashed; take it to a living village's well) and the advancement Returned.

## Aberrant Enderman
_Vanilla variant (Enderman) · Hostile · **Core**_ — What a First becomes when a domain closes over it.

**Look.** Vanilla Enderman model with a distinct texture so other players can tell the story; otherwise identical behaviour.

**Habitat.** Only where a First was caught inside a resummoned domain, or lost its well at a domain edge.

**Field notes.** The form compresses, stretch-phase collapses into ordinary teleportation, and what stands up is an Enderman with no memory of being First. Other First mourn it, then hunt it.

**Behaviours**
- Standard Enderman behaviour toward players.
- Hunted by the First; the only entity they attack.

| Input | Response |
| --- | --- |
| Approached by the First | They gather in silence, then attack it |
| Killed by a player within `firstTable.aberrantCreditRadius` (32) of any of the First | Each of their wells holds the player in better regard (`firstRegard.aberrant`); they bow toward it, the Mourner longest (built 2026-12-19, `first.WellListening`) |

**Drops.** Standard Enderman drops; laid to rest where the First saw it, an Echo Shard at `firstTable.aberrantShardChance` (0.5), what a First leaves when it fades.

**Design notes**
- Committed because it is the consequence of resummoning; cheap to build once the First exist.

## Endermite
_Vanilla, behaviour changed · Hostile · **Core**_ — Dimensional scavengers, now the End's renewable Eye source.

**Look.** Vanilla Endermite; no model change, new spawn rules and a new drop.

**Habitat.** Near active portals, void-tear pools, and after potion use. A dense cluster at a portal means it is degrading.

**Field notes.** They feed on residual phase energy from dimensional travel. Pearls, Endermites and Eyes form a closed loop: pearls activate portals, portal use draws Endermites, Endermites drop Eyes.

**Behaviours**
- Congregate at degrading portals (a visual repair warning).
- Attracted to thrown pearls; can be herded and farmed.

| Input | Response |
| --- | --- |
| Thrown Ender Pearl | Attraction |
| Degrading portal nearby | Passive congregation |

**Drops.** Eye of Ender at 2–5%, scaling with Looting.

**Design notes**
- Core: it closes the pearl economy and needs no new assets.

## The Custodian
_Creature (a First set rigid) · Hostile, not a boss · **Built** (2026-12-19)_ — A First the city finished corrupting, still keeping the top vault of its Domain End City.

**Look.** The First's long frame gone rigid: purpur plates grown over it like coral on a wreck, pale mortar sealing the joints, one forearm thickened into a purpur slab, the head tipped to one side and fixed. Violet light shows between the plates when they open.

**Habitat.** One in the tallest tower of each living Domain End City, placed with the top vault and saved with the city. Decaying cities have none. Never made, only found.

**Field notes.** Asleep by its vault; now and then it makes a slow round of its room, tends fallen purpur, stops at a window. Wakes, and takes a moment to, when a player enters its room, strikes it or tries its vault. Never leaves the tower. Shulkers do not hurt it; Endermen keep off its floor.

**Behaviours**
- Watched (a crosshair on it within 32 blocks): slow, plates shut, takes 30% damage.
- Unwatched: its plates glow, it blinks beside you limbs first, stands open for 1.5 s taking full damage, then swings.
- Pinned, or in a Pinstone field: never blinks, never opens.
- Heals nothing in a fight; mends once its room has been empty for ten seconds.
- Killed, its plates drop one by one with violet light out of the gaps, it kneels and breaks apart, and the plates lie there a while.
- When its domain dies its plates fall over the city's ten days of decay, and it walks out as a Peeled.

| Input | Response |
| --- | --- |
| Watched | Slow walk, armoured |
| Looked away from | Blinks to you and stands open |
| Killed | The top vault opens once for each player; it stays dead |
| Lured away | Nothing: the vault reads its death, not its absence |
| Domain dies | Comes loose and becomes a Peeled |

**Drops.** XP only.

**Design notes**
- Full design and as-built notes: [docs/19-maybes-reworked.md](../docs/19-maybes-reworked.md). Every number is in the `custodian` config section.

## The Stilled
_Creature (an Enderman come to rest) · Neutral · **Built** (2026-12-22)_ — An Enderman the dragons held so long that it can no longer blink, chained in their cities to keep the walls.

**Look.** An Enderman's frame bowed until its hands nearly reach the floor, thick at the wrists, eyes gone dim and narrow. An iron collar with a broken length of chain, shackles, a hod of purpur on its back, a rag at its waist. Freed, it wears none of it and stands a head taller.

**Habitat.** The rooms of End Cities, at most one to a room. Held in Domain Cities, already free in Decaying ones.

**Field notes.** Lifts a block, carries it to a wall, sets it, leans on it until it holds. It does this whether or not the wall needs it.

**Behaviours**
- Pays players no mind, stares included.
- Remembers city blocks broken near it, and puts them back.
- Struck, it turns on you with every other one in earshot: a shove, and a slow two-fisted slam that cracks the floor before it.
- Angry, it comes up to 32 blocks from its place, a little faster than you walk, until 20 seconds after your last blow.
- Its domain's dragon dies: the irons fall off, and it is free.

| Input | Response |
| --- | --- |
| A city block broken nearby | Put back half a minute later, same shape, same way round |
| Struck | It and its fellows fight |
| Dragon slain | Freed: stands up, looks at its hands, then at the sky |
| Freed and led on a lead | Stays where it is let go and makes crumbled purpur there whole |
| Freed, and a First, an Iron Golem or a Chorus Moth comes by | The First bows, the golem holds out a flower, the moth settles on its head; it holds still for each |

**Drops.** Purpur; a chain if it still wears its own.

**Design notes**
- As-built notes and config: [docs/12-ecology.md](../docs/12-ecology.md).

## The Wick
_Creature (Enderman-kin, hollowed out for a light) · Passive · **Built** (2026-12-22)_ — A small one the dragons caged round a flame and stood in their cities as a lamp.

**Look.** Slight, no taller than you. Its ribs are the bars of a cage with a white flame in it, shut by an iron door whose latch is on the outside. A lamp's iron cap on its head, a second light on a pole in its hand, a chain on one foot.

**Habitat.** A room here and there in an End City. Caged in Domain Cities, already open in Decaying ones.

**Field notes.** Lifts its lamp to lights that aren't there. Looks down through its own bars and taps at the latch.

**Behaviours**
- Follows whoever opens it, from a few steps ahead, and looks back to see that they come.
- Lights the ground round it.
- Stands at the edge of a long drop with its arm across the way.
- Folds up over its light near a monster on the hunt. Never fights.

| Input | Response |
| --- | --- |
| Used, caged | The door falls; it straightens, and its flame stands tall |
| Used again by its friend | Sits down with its pole upright, a lamp; used once more, it comes along |
| Its friend walks toward a drop | Lamp out over the edge, two bell strokes |
| Left far behind | Blinks to its friend's side |
| Open, and a First or a cat comes by | The First bows to it; the cat lies down by its light and purrs |
| Dragon slain | The cage opens by itself; it follows the first who uses it |

## The Knucklebone
_Creature (a crab of the deep) · Neutral · **Built** (2026-12-22)_ — A crab that wears a loose bone of the dragon that fell in the Bone Shoals.

**Look.** A dragon's knuckle on six slate-blue legs, one great claw, two gold eyes on stalks. Some wear a Bone Block; one that was given a skull looks out from under it.

**Habitat.** The Bone Shoals, among the bones it looks like.

**Field notes.** Sifts the dust with its small claw. A bone that was not there a moment ago is probably one of these.

**Behaviours**
- Shuts itself in when a player walks up, and looks out once they sneak or go.
- Hoards what it finds in its house.
- When one is hurt, the others get up and come.

| Input | Response |
| --- | --- |
| Offered a Bone Block or a Skeleton Skull | Climbs out, goes over the new house and moves in; the old one falls apart round its hoard |
| Hit while shut in | Hardly feels it, and wakes the rest |
| Hit alone | Rears, claw wide open, and pinches |
| Found by a wolf | Tugged at like any bone, until it gets up and clacks |

## The Yoked
_Creature (Enderman-kin, bent to a beast of burden) · Neutral in its irons, passive once free · **Built** (2026-12-22)_ — It carried the End Cities' stone up the towers, block by block, until it went down on all fours and stayed there.

**Look.** As big as a wagon. A hump of shoulders, ribs showing, big pale hands for forefeet. A yoke of its own bone has grown out over its neck with a basket on either end. Muzzle, leash and four shackles of iron; a stack of purpur strapped on its back.

**Habitat.** The yard before an End City's door, or level ground at its foot, chained. Free in some Decaying ones.

**Field notes.** Falls asleep on its feet and catches itself. Heaves its load higher up its back. Free, it puts its nose up into the wind.

**Behaviours**
- Follows whoever breaks its irons and carries what they give it.
- Picks up what lies about if it already carries some.
- Kneels beside a chest and puts its whole load away.
- Struck in its irons, it swings its load at whoever did it, or stamps and throws them back, as far as its chain reaches. Badly hurt, it draws itself in under its load.
- Free, it never fights: struck, it draws itself in.

| Input | Response |
| --- | --- |
| A pickaxe on its irons, three times | They fall, the purpur slides off its back, and it stands up and lows |
| Used with something in hand | Takes it, and looks round to see what it was |
| Used crouching, empty hand | Gives a stack back |
| Used with an empty hand | Kneels with both baskets on the ground; again, and it gets up |
| Left far behind, or falling out of the world | Blinks to its friend's side |
| Dragon slain | Its irons fall by themselves; it follows the first who uses it |

## End Brewer
_Creature (city-grown) · Passive · **Built** (moved from Sphere 1 on 2026-12-15)_ — A living brewing stand grown in the End Cities' brewing rooms from spilled potions and void tears.

**Habitat.** End Cities. A Domain City keeps its Brewer caged where the ship's brewing stand stood, and on the table of many a top room (a Brewer's Cage: iron bars on purpur). A Decaying City's cage is broken open and its Brewer has gone feral. Small groups live wild in the Chorus Grove, the Duskcap Forest and living Breath Fens. Never in the First's villages: their lands run on XP, not potions.

**Field notes.** Transparent and liquid-filled; bubbles in the potion's colour while it works. It is the End's answer to the No-GUI rule: brewing is a creature, not a block with a screen. Breath in a living domain's air makes it brew twice as fast.

**Behaviours**
- Most feral ones (`brewer.wildBrewChance`, 0.75) already hold one clump of a spilled potion (potion tag `wild_brews`), in its colour. An empty hand takes it, if you can catch one.
- Feral ones flee players; a lead or a Chorus Fruit calms one for good.
- Leashable and relocatable. Breaking its cage frees a caged one; using the cage uses the Brewer through the bars.

| Input | Response |
| --- | --- |
| Single ingredient fed | Begins brewing, skipping the awkward-potion base entirely |
| Empty-hand right-click when ready | A sticky potion clump, usable directly |
| Sneak + empty-hand right-click | Empties it: a brew in progress is lost, ready clumps drop |
| Duskcap Sprouts or a Brown Mushroom (item tag `brewer_bud_food`) | It ferments and brews itself: a baby Brewer buds off (once a day); the baby grows up in a day |
| Glass bottle on a clump (crafting) | Bottled potion with extended duration |
| JADE hover | Current potion and progress; feral, young or budding |

**Drops.** The Potion Clump it was brewing; every clump it holds, if it was ready; an Awkward Clump (an Awkward Potion with a glass bottle), if it was empty. A young one leaves nothing.

**Design notes**
- Final model on its model branch; the stand-in is a glass bulb on legs.
- Its Sphere 3 form, the Ingestor (grown huge on Dragon's Breath, cultivates one ingredient), is next.

