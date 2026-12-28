# The maybes, reworked

_Part of the [End Dimension Overhaul design](../README.md). Rowen's verdicts of 2026-12-15 on the ideas the plan had left as maybes, and the designs that answer them._

Everything on this page started as design only. Rowen (2026-12-15): "Don't start on ideas only." Since then the Vaulter (2026-12-16), the Inverted Shelf (1.0.0), and on 2026-12-18 at Rowen's word Pinstone, the Peeled's First and the Elder Wyrm, and on 2026-12-19 the Onlooker, the Custodian and First-sight with the violet grade, have been built; each is marked Built below. The rest is still design only. Where a section replaces an earlier proposal in [the ecosystem writeup](../research/end-ecosystem-blocks-v2-2026-12-15.md), this page wins.

| Idea | Verdict | Where it stands now |
| --- | --- | --- |
| Crystal tempering | Cut | Removed from the plan. See below |
| First-sight and the violet grade | Built (2026-12-19) | A spyglass enchant the First gift you: violet view and lines from gates to their pairs ([Open questions settled, Dec 18](20-open-questions-dec18.md), built as in [The portal network](06-portal-network.md)). The notes below are the earlier state |
| A young First from a Peeled | Changed, built (2026-12-18) | A Peeled led into a Void Well comes out a full First |
| The Vaulter (leaping mount) | Brought back, redesigned | A chorus inchworm that arches and snaps straight (Rowen, 2026-12-16: "Maybe F") |
| An End ore | No ore, no gear tier; Pinstone built (2026-12-18) | Pinstone: a rock you mine and use as it is. Since 2026-12-18 also Hoard Crystal, mined for XP only (Rowen: a reason to mine, no gear tier, no pile of new items) |
| The Custodian | Reworked, built (2026-12-19) | A creature: a First the city finished corrupting |
| The Onlooker | Built (2026-12-19), rebuilt (2026-12-23) | Makes Hoard Crystals out of the XP in sculk, guards them with a beam, and covers your death |
| The Elder Wyrm | Unchanged, built (2026-12-18) | As the ecosystem writeup proposed: a rare ridable Wyrm for slow vertical flight in living domains. See below |
| The Inverted Shelf | Built (1.0.0) | Mocked up three ways, the hanging range picked and built ([Biomes](11-biomes.md)) |

## Cut: crystal tempering

The idea was a cradle on each pillar top: put an item in it, hurt the dragon, and the healing beam raises one enchantment a level above max while the crystal shatters. Rowen: the idea is interesting, but as gameplay it would be bad. It asks a player to park their best item on top of a pillar in the middle of a fight and then hurt a dragon on purpose, and it rewards them with something the plan already hands out twice.

Nothing takes its place, because nothing needs to:

- One level above max comes from Void Enchantments and the city altars ([End Cities, loot and storage](10-end-cities-loot-storage.md)).
- Repeatable power past max comes from Overcharge at spent Void Altars.
- Crystals still heal the dragon, and each heal still spills XP around its pillar ([The dragon](05-the-dragon.md)). That is the living dragon's crystal service on its own.

Tempering was never built, so there is no code to remove.

## A Peeled led into a Void Well becomes a First

_Built (2026-12-18)_

The Peeled is an Enderman unwinding back toward what it used to be. The well finishes the job.

- **What happens:** lead a Peeled to a village's Void Well as today. The First gather and turn to watch, it steps in, and a moment later a First steps out: full grown, with nothing young or unsteady about it. It joins that village for good.
- **Every time, not a chance.** The earlier option was a young First about one time in four. Rowen's call is a full First, and a rule that always holds is easier to learn than a roll.
- **The supercharge stays.** The well still overflows for its five minutes, as built. The supercharge is what the player gets; the new First is what the End gets.
- **Roles:** the new First takes its role the way any new villager does (the built order: Wellkeeper first, then the role pool, then repeats), and looks the part. One exception: a First that arrives this way never rolls for Elder, so leading Peeled in is not a way to farm Elders.
- **A village has a ceiling:** eight First (`peeled.villageCap`). At the ceiling the Peeled still steps in and the well still supercharges, but nothing steps out. Villages generate with two to five, so every village has room for at least three. The ceiling is for Peeled only: a restored Hollow is always taken in, as built.
- **Why it matters:** a village could already grow by one when a player restored a Hollow at its well. This is the second way, and the one a player can go looking for: a village that lost members to a hunt or a careless player can be rebuilt, slowly, one Peeled at a time.
- **Unchanged:** a Peeled only steps into a well whose village still has First in it. An empty village stays empty.
- **As built (2026-12-18):** `Peeled.stepIn` supercharges the well and tells its Heart a First is coming (`WellHeartBlockEntity.peeledSteppedIn`). `peeled.stepOutTicks` (60) later the First rises out of a free well block (else open ground beside the well) with the First's arrival animation and the well's portal sound and light, is given the village's next role with the Elder chance set to nothing, and joins through the same `join` a restored Hollow uses: counted in the village's number, kept as a member, never despawned. The ceiling counts the village's number, its living members and any First still to step out; it is checked when the Peeled steps in and again when the First steps out. A First still to come is saved with the Heart; if the well's chunk loads before its First do, it waits for them rather than taking the village for empty. A village that has gone quiet or lost all its First takes no Peeled, as before. Game tests: `PeeledGameTests` (a First steps out and joins, never Elder, the cap, an empty village).

## The Peeled beyond the Wastes, and their stare (2026-12-18, Rowen)

- **Overworld:** a natural Overworld Enderman spawn is a Peeled instead `peeled.overworldChance` of the time (0.02; Rowen asked for 1-3%). It takes the Enderman's spot, despawns like one, and can be leashed home to a First well like any Peeled. Spawners, eggs and commands are never swapped.
- **Dragon domains:** the Peeled used to be kept out of every active domain. Now a roll that lands inside one spawns a Peeled at `peeled.domainSpawnChance` (0.02 a roll, against 0.12 in the Wastes since combat audit 2), on any ground there. The well distance and alone radius still hold.
- **The stare:** a glance still does nothing. Hold its eyes for `peeled.stareTicks` (3 s, tracked with the Enderman stare in `EndermanCalm`) and it stops, turns its head on you with a low mutter and holds the look for `peeled.lookBackTicks` (1.5 s), then attacks. Looking away during the look back is too late. A carved pumpkin or a dragon head hides the gaze; a leashed Peeled pays stares no mind.

## The Vaulter (leaping mount)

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

## Pinstone (something to mine)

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

## The Custodian (a First the city finished corrupting)

_Sphere 2, found in Sphere 3 · Hostile · Built (2026-12-19)_

The earlier Custodian was a construct of purpur and shulker shells standing beside a vault. Rowen liked the idea but wanted a creature, perhaps a hostile evolution or the full corruption of a First. This is that.

**What it is.** When the dragons came, the First who lived inside a domain were held too hard, slowly, until they set and were Endermen. A few would not leave the cities they had just built, and those set harder still: a Custodian is a First that its city closed over. When the city goes, so does what held it, and it walks out already half loose, a Peeled. Until then it is still doing the last thing it meant to do, which is keeping the vault.

**Look.** A First's frame, tall and too long in the limb, gone rigid. Purpur-coloured plates have grown over it the way coral grows over a wreck, and its joints are sealed with the same pale mortar as the city walls. Its head is tipped to one side and fixed there. One forearm has thickened into a slab like a purpur pillar. Violet light leaks from between the plates just before it moves. It still reaches the way the First do, limbs first, but where a First's body follows softly, the Custodian's arrives with a crack.

**Where.** One in each Domain End City, in the tallest tower. It is a creature, so it does not stand at the vault: it walks the tower's upper floors on a slow round, stops at the top vault, stops at the windows, and puts fallen purpur back (a small animation, nothing is really placed). Shulkers do not fire on it. Endermen in the city keep off its floor. It is saved with the city and never fades.

**Temper.** It stands asleep by its vault. It wakes only when somebody comes into its room, strikes it or tries its vault, and one can see it wake: light in its seams, the head up, the slab dragged off the floor. (2026-12-28; before, any chest opened in its tower brought it down the stairs.) It will not follow anyone out of the city. It mends nothing while there is a fight, and all of it once its room has been empty for ten seconds, so a fight can be left and taken up again but not worn down from the stairs.

**How it fights: one rule.** Keep your eyes on it and it is slow and armoured. Look away and it is on you, and open.

- **Watched** (a player's crosshair on it, within 32 blocks): it walks, slowly. Its plates are shut and it takes 30% damage. Its slab is raised overhead for `swingWindup` 16 ticks, trembling, its seams lighting up and grit running off it, then hits hard at arm's length and throws you back (step out of reach and it hits nothing), and that is all it can do.
- **Unwatched** (you turn, or put a wall between you): it blinks. Its limbs arrive beside you first, then the body. For one and a half seconds after it lands its plates stand open with the violet showing, and it takes full damage. Then they shut and it swings.
- So the brave way to fight it is to look away on purpose, turn back as it lands, hit it while it is open, and step out of its reach. The careful way is to never look away and wear it down through the plates. The Enderman taught every player not to look. This teaches the opposite, in the building the Endermen's own people built.
- **Pinning and Pinstone:** a Pinned Custodian cannot blink, and neither can one standing in a Pinstone field. It is reduced to the slow walk, and its plates never open. Safer, and three times as long.
- **Two players:** only the gaze of the player it is after holds it shut (audit 2026-12-19; before, anyone's did, so a group almost never opened it). So one player turns away to bait the blink while the other strikes its open plates. Its health grows with each player who fights it, as the Keeper's and the dragons' do.
- Indoors, under a ceiling, with no levitation and nothing that throws you off the tower.

**Not a boss.** Rowen does not love boss fights, and this still is not one: no boss bar, no phases, no arena, no music change. It has 80 health (`custodian.health`) and one rule.

**Reward.** The top vault opens for each player once its Custodian is dead. An ordinary Guarded Vault takes down the names of the shulkers near it when it is first loaded and opens once 80% of them are gone, or once one is left (two where there were six or more; config `cities.vaultGuard*`, 2026-12-28), so the last one hiding somewhere no longer holds it. One led into the next room still counts, out to `cities.vaultGuardStray` blocks past the vault's own. The top vault reads a flag saved with the city, so luring the Custodian away opens nothing. The city's best table and a guaranteed Void Enchantment, as before. The Custodian itself drops only XP. Killed, it stays dead.

**When the domain dies.** A construct would crumble. A creature gets a better end. Without the dragon holding space still, the Custodian starts to come loose: over the city's ten days of decay its plates fall away, and at the end of them it walks out of the tower as a Peeled. The top vault cracks open with the city's other vaults, as already planned. And a Peeled can be led to a Void Well, where it steps in and a First steps out.

So the kill-or-keep argument gets one more side. Kill the Custodian for the vault while the dragon lives, or kill the dragon, wait out the decay, take the cracked vault for nothing, and walk what the Custodian has become back to a well. Like a Hollow steadied and led to a well, it is something a player can take the whole way home, and it has further to come than anything else in the End.

**Decaying cities** have none. Theirs came loose long ago; some of the Peeled alone in the Wastes are what is left of them.

**Never made, only found.** No Enderman or Aberrant turns into one, however long it stays in a domain. Custodians are the First who stayed: one to a living city, and none is ever replaced.

**Building it, when it is scheduled.** The watched test is the Enderman's stare check reversed, which the mod already adjusts for the stare threshold. The blink reuses the First's limbs-first arrival. The loosening is a timer computed from the domain's clear tick, like every other Destabilised timer. It needs its own model, built on the First's rig so the shared movements match.

**As built (2026-12-19).** `endoverhaul:custodian` (`custodian/Custodian`, a Monster; 0.9 x 3.4, fire immune, not pushable or leashable, never despawns, never changes dimension), with its own GeckoLib model on the First's rig (`scripts/models/custodian.py` and `custodian_anims.py`: idle, a rigid watched idle, tending and window idles, walk, wind-up, limbs-first arrival, open, attack, hurt, and a short waking, and its death; the plates are their own bones). Every number is in the `custodian` config section.
- **Placement:** since 2026-12-28 the wide tower ends in a hall made for it (docs/10, `city/CityHall`). In world gen, when a Domain City's hall (or the game's own top room, if `cityRooms.custodianHall` is lowered) places its top vault (`EndCities.vault`, top only, living city only), one Custodian is added a couple of blocks in front of the vault (beside it or on it if there is no room), with the vault as its home, and the vault saves its UUID. Thread safe: it only uses the gen region. Decaying cities get none. Nothing else ever makes one (the spawn egg is for testing; an egg-spawned one takes where it was spawned as home).
- **Room:** its room is what one can walk from its vault without going through a wall or a door, found once and saved (`custodian/CustodianRoom`), at most `custodian.homeRadius` (11) out and `homeAbove` (8) up, so a larger hall works as it is. It takes a survival player in it as its target and drops them past it plus `leashMargin` (4). Using or striking its own top vault wakes it at that player, and so does a blow. Nothing else opened in its tower does. Once it has been struck it follows the whole tower (`towerDepth`, 48), never out of it.
- **Waking:** for `wakeTicks` (32) it only wakes (clip and sound `wake`), then it hunts.
- **Room for it:** before it is set down a spot with its full height free is looked for. Its hall is high enough to stand up in everywhere. The game's own city rooms have three blocks under the ceiling and it is 3.4 tall, so there it stoops (body, eyes and hitbox 2.9 high) and stands up wherever there is room. Walls do it no harm.
- **Death (2026-12-28, `deathTime` 90):** its plates drop one by one (`FallenPlate`), violet light pours out of the gaps (`GapLightLayer`, `glow.custodianGaps`), it kneels and breaks apart, and the plates lie there for a minute (`plateTicks` 1200) and crumble. Only to look at. Films: `scripts/film.sh custodian-hall custodian-falls`.
- **Watched:** its target's look ray hits its box within `watchRange` (32) with nothing between (other players' gaze does not count; `anyWatcherShuts` (false) restores any player's; with no target, anyone's gaze stills it on its round). Then it walks at `watchedSpeed` (0.35 of its `speed`, 0.28), takes `shutDamage` (0.3), and never blinks.
- **Unwatched:** after `blinkCooldownTicks` (60) and with its target more than `blinkMinDistance` (3.5) away, its plates glow for `blinkWindupTicks` (8), then it blinks to a free, floored spot beside the target on its floors (never into a Pinstone field). Looked at during the wind-up, it stays put. It stands open for `openTicks` (30, the 1.5 s) taking full damage, then shuts and swings if in `reach` (3): `attackDamage` (11), `knockback` (1.4), one swing per `attackCooldownTicks` (30).
- **Pinned or in a Pinstone field:** no wind-up, no blink, plates never open; it walks at the watched speed.
- **Healing:** none in a fight. Once nobody has been in its room or striking it for `healAfterTicks` (200), it heals `healPerSecond` (4).
- **Co-op (audit 2026-12-19):** when it turns on someone it counts every player on its floors (plus `leashMargin`), and anyone who hurts it after; its max health is multiplied by `1 + healthPerFighter (0.5) × (n − 1)`, n at most `maxFighters` (4), keeping its share of health. The count starts afresh once it is whole again with nobody to keep.
- **Peaceful:** it keeps its round and turns on nobody (nor does opening its tower anger it).
- **Neighbours:** Shulker bullets do not hurt it. Every `checkTicks` (20) an Enderman on its floors (not a Peeled) is sent away by a random teleport. 80 `health`, `xp` 40, an empty loot table.
- **The vault:** a top vault with a bound Custodian ignores the guards near it and reads `CustodianRecord` (saved data, the UUIDs of every Custodian killed), so it opens for each player once that Custodian is dead and never for luring it away. Its sealed message says so.
- **Loosening:** it finds its domain from its home (`EndCities.domainKey`, the nearest cluster's cell, as the city's own decay does). Once that domain is slain or abandoned, its plates fall one by one over the city's decay days (`city.decayDays`), shins first and head last, and at the end it becomes a Peeled that stays (persistent). The top vault cracks with the city as before.
- **Look:** the First's body recoloured dark and grey, purpur plates with violet cores and dark rims, End Stone mortar on the joints, a forearm slab, the head tipped and fixed; its bone mask gone to aged stone (a weathered dark purpur-grey, pitted, a faint violet seam glowing down its face); the cores glow. Life layer: neck only, plate twitches. Sounds reuse the First, basalt, the Enderman's teleport, the vault, the iron golem and the shulker, pitched down. Spawn egg, tooltip, info page, Field Guide entry, ETF variants.
- Game tests: `CustodianGameTests` (watched: slow, armoured, never blinks; unwatched: blinks beside you and stands open; Pinned never blinks; the top vault opens on its death, not its absence, and trying the vault wakes it; domain death sheds its plates and makes a Peeled; a Domain City top vault is placed with its Custodian and a decaying one gets none). Audit 2026-12-19: a friend's gaze does not hold it shut and two fighters give it 1.5× health; on Peaceful it turns on nobody. JUnit: `CustodianRulesTest` (also the gaze rule and the co-op multiplier). The smoke test checks any living city's top vault for its Custodian (none of the smoke seeds tried had a fat tower near spawn).

## The Onlooker (seen often, and worth finding)

_Sphere 1 · Neutral · Built (2026-12-19), rebuilt (2026-12-23)_

The Onlooker of 2026-12-19 was an XP bank: hold its gaze to pay levels in, hold it again to draw them out. Rowen, 2026-12-23: "in practice, I don't think it works that well". Their own idea replaced it: the Onlookers work with the First, sweep down into the sculk, draw the XP out and make the crystals. Three versions were filmed and Rowen picked the third, the makers with a beam. The bank, its shared ledger and the gaze are gone.

**Look.** Unchanged: one eye about two blocks across, a violet iris, a pupil that is a hole into the void, no body, a trail of fading lines behind it, a lid that never closes. Full of XP it glows green and sheds green motes.

**1. They make Hoard Crystals.** Every First's well has a crystal bed 9 to 40 blocks off, on its own ground or an islet beside it, with a few eyes over it (`onlooker.makers`, 3). Now and then all of them go down to the sculk by the well and draw the XP out. Then a First walks over and bends to a stone, and the fullest eye pours into it until it sets into a Hoard Crystal. A bed holds up to seven (`bedMost`); mine some and they make more. With all seven there they go on adding charges to them (Rowen 2026-12-28), the poorest first, so a bed left alone grows richer and brighter.

**2. The sculk stays.** Rowen, 2026-12-23: "Make sure they don't destroy the entire fucking biome though of skulk". Feeding never changes a block. A spot that was drawn on has nothing to give for half a day (`sculkRecoverTicks`) and then recovers. A game test keeps twenty hungry eyes over one field for four days and counts every block of it.

**3. They guard what they made.** Start on a crystal of a bed and the eyes that see you stare. Mine it and their pupils close, dust runs up into them, and after a second and a half they fire. The same goes for hitting one: it blinks away, and it and the others that saw it turn on you. The beam pulls levels out of you, one each half second, and only hurts someone who has none left. Ways round it: go in while they are down at the sculk (they see nothing then), keep rock between you and them, raise a shield, run (the beam starts a step behind you and a sprint outruns it), or take the levels' loss and mine the stone they went into. Crystals in rock are nobody's.

**4. Nothing they take is lost.** What a beam pulls out goes into one stone in the bed (or by you, for a wild one). With no ground near, the eye carries it, as much as it can hold, and stays in the world until it is killed or gives it to a crystal; full, it only hurts. Die in the sight of any Onlooker (48 blocks, clear line) and your whole bar is set into a stone where you fell; the respawn message says where. Such a stone glows brighter than any other steeped stone, with green motes rising off it, never sets, takes no more, and gives back every point to whoever breaks it. It is a block, so anyone can take it.

**5. A full one leads you to a well.** The wild ones over the Wastes sweep down on sculk they pass, and some drift in full already. A full one makes for the nearest well within 1,500 blocks, slowly enough to follow when somebody does, and joins its bed if there is room.

**6. One that gathered XP does not vanish.** Rowen, 2026-12-28: "onlookers that have gathered any xp might need to be persistent". What it drew out of sculk, drank as orbs or pulled out of you keeps it in the world: saved with its land, never faded, wild or in a flock. Caught in a living domain it flies straight out instead of being removed. One that only drifted in full, to show the way, may still fade until it gathers some of its own, and one emptied is an ordinary wild one again. They count toward the caps like any other. With more than `crowdMost` (4) of them within `crowdRange` (128 blocks), the one with the least sets its XP into a stone on the ground under it; over the void it gives it to the others. Named and leashed ones are left out of that. Tests: `onlyAnEyeThatGatheredXpIsSavedAndStays`, `inACrowdThePoorestSetsItsXpIntoAStone`, `overTheVoidThePoorestGivesItsXpToTheOthers`.

**Still true.**
- **It warns you.** An Onlooker watching you looks at you. When something hostile comes within 16 blocks of you, it looks at that instead.
- **Endermen** it sees turn and walk away.
- **Stray XP:** orbs that fall in its view with no player within 8 blocks drift up into it. Hit it and it blinks 16 blocks away and spills a quarter; kill it and the rest pours out. That is all it drops.
- **It shadows a Hollow** when one is in range, ahead of watching any player (not one with a bed, or on its way to a well).

**As built.** `onlooker/Onlooker` (the creature, its fight and its work), `onlooker/CrystalBeds` (the beds, kept per well in the End's saved data `endoverhaul_crystal_beds` and driven once a second by the well's Heart while a player is within `bedWakeRange`), `onlooker/KeptXp` (the stones that keep a player's XP: Steeped End Stone at stage 4), `onlooker/XpMath` and `onlooker/BeamMath` (pure, unit tested), `onlooker/OnlookerSpawner` and `config/OnlookerConfig` (every number).
- **A bed** is laid out the first time a player comes near its well, on open End Stone, with `bedStart` (3) crystals in it. Its rounds: `bedWatchTicks` (2,400) over the bed, at most `bedFeedTicks` (700) at the sculk within `feedRange` (24) of the well, then the filling. An eye draws `sculkXp` (20) from a block in `feedTicks` (40) and is full at `fullXp` (160), as much as making a crystal takes. A full bed gets at most `bedTripCharges` (4) charges a trip, as much XP as a new crystal, each paid whole when it goes in (`hoardCrystalChargeXp`, 40). An eye of a bed is saved with the world and never despawns; one that is killed is replaced after `makerReturnTicks` (a day).
- **The beam:** `beamAimTicks` (30), `beamTicks` (40), `beamRestTicks` (50), reach `beamRange` (36), moving `beamStep` (0.19) blocks a tick from where its target stood twelve ticks before. It takes the bar's part-level first, then a level a hit. An eye gives up `angerTicks` (120) after it last saw its target. Creative players, spectators and peaceful worlds are left alone. With `mobGriefing` off they make no new crystals; a stone for a player's XP is still set, or it would be lost. Break the Heart of a well and its bed is given up.
- **Points are exact.** They leave the bar and enter the stone in the same tick. The death cover runs last and does nothing if another mod has already lowered or cancelled the drop (a grave, a soulbound bar) or with keepInventory; a Sculk Catalyst does not get the XP either; over the void it uses the ground under the eye, and with no ground at all vanilla's drop stands.
- **Where:** the Wastes biomes as before, never in an active domain; and low over the sculk of the Hushed Shoals in the deep layer. Wild ones keep `wellDistance` (96) from a well unless they are on their way to it. They are ethereal and not saved, but for those that gathered XP.
- **Model:** `scripts/models/onlooker.py` and `onlooker_anims.py`: idles, watch, warn, aim, beam, draw, pay (pouring), drift, hurt, blink, death. The beam is drawn by `client/OnlookerRenderer`. Tour: `scripts/tour.sh onlooker` (its last stops are a bed: watched, feeding, filling, firing).
- Game tests: `OnlookerGameTests`.

## The Elder Wyrm (built 2026-12-18) and the Inverted Shelf (built)

- **The Inverted Shelf** was mocked up three ways and built in 1.0.0 as a hanging range of spires and shelves under big islands ([Biomes](11-biomes.md)); the gravity flip was dropped for a visual inversion.

### The Elder Wyrm

Rowen (2026-12-18): build the maybes. Built as the ecosystem writeup proposed it, a rare ridable Wyrm for slow vertical flight inside a living domain. It is the live-dragon path's mount, the counterpart of the Dragonwing Elytra (the kill path). The Vaulter does not overlap it; the mount table above shows why.

**Where.** High over the heart of old living domains: the domain must have stood alive `elderWyrm.oldDomainDays` (10) days since the world began or its resummon, and the spot's life must reach `minLife` (0.7). One at a time near a player (`spawnCap` 1), a `spawnChance` (0.15) try every `spawnInterval` (2400) ticks. Never in a slain domain, the Wastes or the Roost, never over the void. Wild ones are ethereal like Wyrms; one that has been ridden or tamed is kept.

**Flight.** It flies only where the breath holds it up: a living domain or a placed Heart's zone (the Grazers' rule). Anywhere else it sinks no faster than `landSpeed` (0.25 blocks a tick; at least 0.05, or the server reads a ridden one as floating), lands and slithers on the ground, and will not take off; neither it nor its rider takes fall damage. A rider who gets off in the air gets `dismountSlowFallTicks` (200) of Slow Falling. Ridden and steered, forward flies where the rider looks (pitch and all) at `flySpeed` (0.2 blocks a tick, 4 a second), a sidestep at half that, jump climbs straight up at `riseSpeed` (0.3); it eases toward the wanted speed (`flyEase` 0.12) and, let go, eases to a hover. It turns at most `turnDegrees` (8) a tick. Slow on purpose: heights, not distance. The rider's third-person camera stands `riderCameraDistance` (9) blocks back so the long body is in view.

**The breath's edge (audit 2026-12-19, `elderWyrmSafety`).** Steered (or left) out past the breath's edge with nothing solid within `edgeDrop` (24) blocks under it, it does not sink into the void: it keeps its flight and turns back to the last place the breath held it, at `edgeReturnSpeed` (0.5) of its fly speed, whatever its rider steers, and its rider reads "The breath thins here" on the action bar (every `messageTicks`, 40). Still without breath after `edgeGraceTicks` (100) (the domain died, the Heart was taken) it makes for the last ground it flew over instead, and settles once there is ground under it. Told to rest in the breath over the void, it goes down onto that last ground too. Over ground past the edge it settles as before. `enabled` (true) turns it off.

**Taming.** Climb on a wild one with an empty hand; it goes its own way, and while it carries someone it makes for the nearest breath cloud, or else climbs to the breath cloud layer. Feed it Coral Dust from its back (use the dust in the air: a rider cannot click their own mount) while it is in breath, inside a breath cloud or within `layerBand` (4) blocks of the cloud layer over a living domain. After `tameFeeds` (3) it takes its feeder as its rider (hearts, and its tame clip). Out of the breath it turns its head away and the dust is kept. A tamed one eats Coral Dust to heal `healPerDust` (6). Its owner's crouch-use with an empty hand has it settle and coil, or rise again.

**Steering.** The rider of a tamed Elder Wyrm steers it with an empty hand, like the Drifter and the Vaulter (2026-12-22: needing the stick left riders unsure how to steer; `riding.elderWyrmNeedsStick`, false, brings that back). The Breathbloom on a Stick (a Fishing Rod and a Breathbloom, 100 uses) is its spur: used in flight it gives a burst, `boostFactor` (1.6) times its speed for `boostTicks` (60), and wears one use.

**Body.** 100 health (`health`), slithers at `walkSpeed` (0.12). Sheds a Wyrm Scale every `shedMinTicks`-`shedMaxTicks` (9000-18000) while nourished, like a Wyrm; drops 3-5 Wyrm Scales on a player kill. Its own model (2026-12-22, scripts/models/elder_wyrm.py), about nine blocks long in 609 parts: moon-pale scales with a faint glow, branching antlers, a mane in long locks, a beard, tufted brows it can lift, two pairs of whiskers, ribbed cheek frills, a sail of thin skin along twenty links of spine, ribbon fins down its sides, four clawed legs and a tail fan. The scales across its shoulders have grown into one plate of dark nacre with a rim of old gold: the saddle. In the air no clip bends its spine: `anim/motion/SerpentMotion` has each link go where its head went, with a swimmer's wave over that, so a turn runs down it to the tail; with a rider it holds its neck and antlers low, out of their sight, sways less and tips no more than 30 degrees. Clips (elder_wyrm_anims.py, all slower and heavier than the Wyrm's): hover, swim, carry, slither, coil, curl, wake, death; look_around, look_back, stretch, preen, rub (its antlers on its flank), nod (it dozes off and starts awake), shake, tail_flick, yawn, hum (with its call), peer (coiled, it lifts its head to whoever comes near without sneaking) and dream in its sleep; eat, refuse, tame, hurt, flinches; plus its life layer. Its voice is the Wyrm's, deeper. ETF variants, a Field Guide entry, Jade lines (wild or tamed, resting, grounded).

**Tests.** `ElderWyrmGameTests`: it won't fly outside a living domain (it settles unhurt, and a ridden climb does not lift it), it flies, climbs and hovers in a Heart's zone, it is tamed only by Coral Dust fed from its back in breath, a tamed one answers its rider bare-handed (a wild one never) and the stick spurs it, the stick's recipe, and steered past a Heart's zone's edge over the void it turns back without sinking (and keeps flying when the Heart is taken), and told to rest after a flight it comes down and its clients know.

## Ideas to expand on

Ideas Rowen likes that are not yet worth building as written. Each needs more design before it can be useful. They stay here until someone does that work.

### First-sight

**Built 2026-12-19** in the form Rowen settled on in [Open questions settled, Dec 18](20-open-questions-dec18.md): a spyglass enchant the First give for a First Trinket, with the violet grade and lines from gates to their pairs while you look through it ([The portal network](06-portal-network.md)). What follows is the earlier state.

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

### The violet grade

**Built 2026-12-19** as First-sight's view (a screen pass: sky deep violet, End Stone dark olive, chorus and crystal cold teal; [The portal network](06-portal-network.md)). The two other uses below are still parked.

A mod clash on Rowen's test install turned the End's sky deep violet and its end stone dark olive, with chorus and crystal reading cold teal against it, and it looked good. It is the look First-sight would use, so it waits with First-sight. Two other uses were proposed and are parked with it, not cut: a rare deep-Wastes biome in that grade, and a sky that shifts violet for a few days after a domain dies. Either could be built without First-sight if Rowen wants the look sooner; both need the sky renderer to take a tint per biome or per domain state.
