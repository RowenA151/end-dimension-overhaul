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
| The Onlooker | Fleshed out, built (2026-12-19) | Common in the Wastes, and an XP bank that covers your death |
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
- **Roles:** the new First takes its role the way any new villager does (the built order: Wellkeeper first, then the role pool, then repeats), and looks the part. One exception: a First that arrives this way never rolls for Elder, so leading Peeled in is not a way to farm generous offerings.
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

**The First want nothing to do with it.** Stability is what unmade them. Pinstone thrown into a Void Well is a recoil offering (it joins `#endoverhaul:first_recoil_offerings`). A First will not walk within a Pinstone field, and one caught inside stops flickering and leaves by the shortest way. Nothing punishes the player for it beyond the First staying away, so a village can be walled out by accident and fixed by moving a block.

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

**What it is.** When the dragons came, most of the First caught inside a domain lost their shape and stood up as Endermen. A few would not leave the cities they had just built. Stable space did not unmake those: it set them. A Custodian is a First that the city finished. Where an Enderman is a First that came loose, a Custodian is one that locked. It is the far end of the corruption, past the Aberrant and past the Enderman, and it is still doing the last thing it meant to do, which is keeping the vault.

**Look.** A First's frame, tall and too long in the limb, gone rigid. Purpur-coloured plates have grown over it the way coral grows over a wreck, and its joints are sealed with the same pale mortar as the city walls. Its head is tipped to one side and fixed there. One forearm has thickened into a slab like a purpur pillar. Violet light leaks from between the plates just before it moves. It still reaches the way the First do, limbs first, but where a First's body follows softly, the Custodian's arrives with a crack.

**Where.** One in each Domain End City, in the tallest tower. It is a creature, so it does not stand at the vault: it walks the tower's upper floors on a slow round, stops at the top vault, stops at the windows, and puts fallen purpur back (a small animation, nothing is really placed). Shulkers do not fire on it. Endermen in the city keep off its floor. It is saved with the city and never fades.

**Temper.** It ignores a player in the streets and the lower floors. It turns hostile when one comes onto its floors or opens anything in its tower, and it will not follow anyone out of the city. It cannot be worn down from somewhere it will not go: while whoever is hurting it is off its floors or out of its reach, its plates stay shut and it heals what it loses.

**How it fights: one rule.** Keep your eyes on it and it is slow and armoured. Look away and it is on you, and open.

- **Watched** (a player's crosshair on it, within 32 blocks): it walks, slowly. Its plates are shut and it takes 30% damage. Its slab is raised overhead for `swingWindup` 16 ticks, trembling, its seams lighting up and grit running off it, then hits hard at arm's length and throws you back (step out of reach and it hits nothing), and that is all it can do.
- **Unwatched** (you turn, or put a wall between you): it blinks. Its limbs arrive beside you first, then the body. For one and a half seconds after it lands its plates stand open with the violet showing, and it takes full damage. Then they shut and it swings.
- So the brave way to fight it is to look away on purpose, turn back as it lands, hit it while it is open, and step out of its reach. The careful way is to never look away and wear it down through the plates. The Enderman taught every player not to look. This teaches the opposite, in the building the Endermen's makers built.
- **Pinning and Pinstone:** a Pinned Custodian cannot blink, and neither can one standing in a Pinstone field. It is reduced to the slow walk, and its plates never open. Safer, and three times as long.
- **Two players:** only the gaze of the player it is after holds it shut (audit 2026-12-19; before, anyone's did, so a group almost never opened it). So one player turns away to bait the blink while the other strikes its open plates. Its health grows with each player who fights it, as the Keeper's and the dragons' do.
- Indoors, under a ceiling, with no levitation and nothing that throws you off the tower.

**Not a boss.** Rowen does not love boss fights, and this still is not one: no boss bar, no phases, no arena, no music change. It has 80 health (`custodian.health`) and one rule.

**Reward.** The top vault opens for each player once its Custodian is dead. Unlike an ordinary Guarded Vault, which counts the guards near it, the top vault reads a flag saved with the city, so luring the Custodian away opens nothing. The city's best table and a guaranteed Void Enchantment, as before. The Custodian itself drops only XP. Killed, it stays dead.

**When the domain dies.** A construct would crumble. A creature gets a better end. Without the dragon holding space still, the Custodian starts to come loose: over the city's ten days of decay its plates fall away, and at the end of them it walks out of the tower as a Peeled. The top vault cracks open with the city's other vaults, as already planned. And a Peeled can be led to a Void Well, where it steps in and a First steps out.

So the kill-or-keep argument gets one more side. Kill the Custodian for the vault while the dragon lives, or kill the dragon, wait out the decay, take the cracked vault for nothing, and walk what the Custodian has become back to a well. Like a Hollow steadied and led to a well, it is something a player can take the whole way home, and it has further to come than anything else in the End.

**Decaying cities** have none. Theirs came loose long ago; some of the Peeled alone in the Wastes are what is left of them.

**Never made, only found.** No Enderman or Aberrant turns into one, however long it stays in a domain. Custodians are the First who stayed: one to a living city, and none is ever replaced.

**Building it, when it is scheduled.** The watched test is the Enderman's stare check reversed, which the mod already adjusts for the stare threshold. The blink reuses the First's limbs-first arrival. The loosening is a timer computed from the domain's clear tick, like every other Destabilised timer. It needs its own model, built on the First's rig so the shared movements match.

**As built (2026-12-19).** `endoverhaul:custodian` (`custodian/Custodian`, a Monster; 0.9 x 3.4, fire immune, not pushable or leashable, never despawns, never changes dimension), with its own GeckoLib model on the First's rig (`scripts/models/custodian.py` and `custodian_anims.py`: idle, a rigid watched idle, tending and window idles, walk, wind-up, limbs-first arrival, open, attack, hurt, and a death that topples like a statue; the plates are their own bones). Every number is in the `custodian` config section.
- **Placement:** in world gen, when a Domain City's fat tower places its top vault (`EndCities.vault`, top only, living city only), one Custodian is added a couple of blocks in front of the vault (beside it or on it if there is no room), with the vault as its home, and the vault saves its UUID. Thread safe: it only uses the gen region. Decaying cities get none. Nothing else ever makes one (the spawn egg is for testing; an egg-spawned one takes where it was spawned as home).
- **Floors:** its floors are a box round its home, `custodian.homeRadius` (11) across, `homeBelow` (14) down and `homeAbove` (8) up. It takes a survival player on them as its target and drops them past the box plus `leashMargin` (4); it never paths outside its home radius. Opening anything in its tower (any block with a block entity, a door, trapdoor or gate, within `towerDepth` (48) below its home) angers it at that player, and an angered one follows the whole tower, never out of it.
- **Watched:** its target's look ray hits its box within `watchRange` (32) with nothing between (other players' gaze does not count; `anyWatcherShuts` (false) restores any player's; with no target, anyone's gaze stills it on its round). Then it walks at `watchedSpeed` (0.35 of its `speed`, 0.28), takes `shutDamage` (0.3), and never blinks.
- **Unwatched:** after `blinkCooldownTicks` (60) and with its target more than `blinkMinDistance` (3.5) away, its plates glow for `blinkWindupTicks` (8), then it blinks to a free, floored spot beside the target on its floors (never into a Pinstone field). Looked at during the wind-up, it stays put. It stands open for `openTicks` (30, the 1.5 s) taking full damage, then shuts and swings if in `reach` (3): `attackDamage` (11), `knockback` (1.4), one swing per `attackCooldownTicks` (30).
- **Pinned or in a Pinstone field:** no wind-up, no blink, plates never open; it walks at the watched speed.
- **Healing:** while its attacker is off its floors, or has no path to within reach (checked every `reachCheckTicks`, 20), it heals `healPerSecond` (4) and keeps its plates shut.
- **Co-op (audit 2026-12-19):** when it turns on someone it counts every player on its floors (plus `leashMargin`), and anyone who hurts it after; its max health is multiplied by `1 + healthPerFighter (0.5) × (n − 1)`, n at most `maxFighters` (4), keeping its share of health. The count starts afresh once it is whole again with nobody to keep.
- **Peaceful:** it keeps its round and turns on nobody (nor does opening its tower anger it).
- **Neighbours:** Shulker bullets do not hurt it. Every `checkTicks` (20) an Enderman on its floors (not a Peeled) is sent away by a random teleport. 80 `health`, `xp` 40, an empty loot table.
- **The vault:** a top vault with a bound Custodian ignores the guards near it and reads `CustodianRecord` (saved data, the UUIDs of every Custodian killed), so it opens for each player once that Custodian is dead and never for luring it away. Its sealed message says so.
- **Loosening:** it finds its domain from its home (`EndCities.domainKey`, the nearest cluster's cell, as the city's own decay does). Once that domain is slain or abandoned, its plates fall one by one over the city's decay days (`city.decayDays`), shins first and head last, and at the end it becomes a Peeled that stays (persistent). The top vault cracks with the city as before.
- **Look:** the First's body recoloured dark and grey, purpur plates with violet cores and dark rims, End Stone mortar on the joints, a forearm slab, the head tipped and fixed; its bone mask gone to aged stone (a weathered dark purpur-grey, pitted, a faint violet seam glowing down its face); the cores glow. Life layer: neck only, plate twitches. Sounds reuse the First, basalt, the Enderman's teleport, the vault, the iron golem and the shulker, pitched down. Spawn egg, tooltip, info page, Field Guide entry, ETF variants.
- Game tests: `CustodianGameTests` (watched: slow, armoured, never blinks; unwatched: blinks beside you and stands open; Pinned never blinks; the top vault opens on its death, not its absence, and opening a chest in its tower angers it; domain death sheds its plates and makes a Peeled; a Domain City top vault is placed with its Custodian and a decaying one gets none). Audit 2026-12-19: a friend's gaze does not hold it shut and two fighters give it 1.5× health; on Peaceful it turns on nobody. JUnit: `CustodianRulesTest` (also the gaze rule and the co-op multiplier). The smoke test checks any living city's top vault for its Custodian (none of the smoke seeds tried had a fat tower near spawn).

## The Onlooker (seen often, and worth finding)

_Sphere 1 · Passive · Built (2026-12-19)_

The first Onlooker was rare, kept its distance, and helped only a player who happened to die in front of one. Rowen: it seemed rare and not very useful. This version is a regular sight in the Wastes and does four things worth knowing about.

**Look.** Unchanged: one eye about two blocks across, a violet iris, a pupil that is a hole into the void, no body, a thin trail of fading lines behind it, a lid that never closes.

**How many.** Common, not rare. From most islands in the Wastes one is in view, high up; most of the time one is within about 128 blocks of a player there. In the deep Wastes they drift in twos and threes. Still never inside a domain, and still never near a First well. At most two near one player, four in the deep Wastes (`onlooker.cap`, `onlooker.deepCap`).

**One sight between them.** What one Onlooker has seen, all of them have seen. This is the change that makes the rest work: whatever an Onlooker keeps for you, any Onlooker anywhere in the End can give back.

**1. It keeps XP for you.**
- Sneak and hold its gaze for three seconds, within 32 blocks, and it starts to draw your levels, about two a second, for as long as you keep looking (`onlooker.gazeTicks`, `onlooker.gazeRange`).
- Hold its gaze the same three seconds without sneaking and it pays you back at the same rate until you look away or the ledger is empty. A glance does nothing either way.
- The ledger is yours alone and holds up to 50 levels' worth (`onlooker.ledgerCap`, counted in points so it is exact). No fee either way.
- It is the Relay's counterpart: the Relay keeps your items through death, the Onlooker keeps your XP. Between them a player can walk into the Wastes carrying nothing they are afraid to lose.

**2. It covers your death.** Die within its sight (48 blocks, with a clear line to it) and your whole XP bar goes to your ledger, not just the few levels vanilla would have dropped on the ground. Collect it from any Onlooker. Whatever does not fit under the cap is lost as usual. With keepInventory on there is nothing to keep, so nothing changes.

**3. It warns you.** An Onlooker watching you looks at you. When something hostile comes within 16 blocks of you, it looks at that instead. An eye that was on you and is now staring past your shoulder is the warning. No sound, no screen, and it works for anyone who learns to glance up.

**4. It can be kept nearby.** An Onlooker stays within 32 blocks of the last place a player paid into it, for a day (`onlooker.lingerTicks`), and each payment starts the day again. A player who pays in a level now and then keeps one over an outpost, and what that buys is the bank at the door, the death cover, the warning, and ground with no Endermen on it: an Enderman an Onlooker looks at turns and walks away, as before.

**Still true from the first design.**
- **Stray XP:** orbs that fall in its view with no player within 8 blocks drift up into the eye. That pool belongs to the one eye, not to the shared sight. Hit it and it blinks 16 blocks away and spills a quarter; kill it and the rest pours out.
- **Killing one steals nothing.** Ledgers live in the shared sight, so they outlast any single eye.
- **It shadows a Hollow** when one is in range, ahead of watching any player, so an Onlooker drifting in a straight line is a lead to a Hollow.
- **The First and the Onlooker** never look at each other. Gatherers work near villages and Onlookers keep away from them, so they never go for the same orb.
- **Drops:** stray XP only.

**What it replaces in the earlier design.** The per-eye ledger, and the rule that an eye holding someone's XP never fades. With a shared sight, single eyes can come and go under the ethereal rule like everything else; only an eye a player is keeping nearby persists, for its day.

**As built (2026-12-19).** One entity (`endoverhaul:onlooker`, `onlooker/Onlooker`), the ledger (`onlooker/OnlookerLedger`, maths in `onlooker/LedgerMath`, unit tested), a spawner (`onlooker/OnlookerSpawner`) and its config section (`config/OnlookerConfig`, every number below).
- **The shared sight is a player attachment, not saved data.** The ledger is a number of points kept on the player (`endoverhaul:onlooker_ledger`, copied on death), so it is written in the same file as the XP bar it trades with. A crash or a logout can never save one side of a move and not the other, so nothing can be made or lost between the two; a dimension change and a respawn carry it. Any eye reads and writes the same number, which is all "one sight" needs.
- **The gaze:** a player within `gazeRange` (32) whose look ray hits the eye with a clear line, held `gazeTicks` (60) with a grace of a few ticks for a twitch. Then one step every `transferTicks` (10): sneaking pays in, standing draws out, one level a step (the bar's part-level first), so about two levels a second. The step limit is per player across all eyes, so two eyes in view move no more than one. Points are exact both ways; the cap is `ledgerCap` (50) levels' worth in points (5,345). Action-bar text shows the balance; full, empty and no-XP say so.
- **Death cover:** on the XP drop of a player who dies within `deathRange` (48) of an eye that can see them, the whole bar goes into the ledger up to the cap and the drop is what vanilla would have dropped, at most the overflow. It runs last and does nothing if another mod has already lowered or cancelled the drop (a grave or soulbound mod that took any of it), and with keepInventory there is no drop to take. The bar is zeroed as it is banked, so a death and a respawn cannot pay twice. The player is told on respawn.
- **Warning:** it looks at the nearest hostile within `warnRange` (16) of the player it watches (a monster, an angry neutral, or anything hunting them; never a First) and plays its warning pose.
- **Endermen:** every `endermanCheckTicks` (20) an Enderman within `endermanRange` (16) that it has in sight loses its target and walks away from the eye ("an Enderman it looks at" read as any it can see; a Peeled is left alone).
- **Kept nearby:** a payment sets `lingerTicks` (24,000) at that spot; the eye stays within `lingerRange` (32) of it and is saved with the world until the day ends. Otherwise it is ethereal and despawns past `despawnRange` (160).
- **Stray XP:** every `strayCheckTicks` (10) orbs within `strayRange` (24), with no player within `strayPlayerClear` (8), drift into it, up to `strayMax` (1,395, thirty levels). Death drops from players are never taken. A blow from something spills `spillShare` (a quarter) and it blinks `blinkRange` (16) away through the teleport event, so Pinstone and Pinned stop it; a wall or a crowd does not count as a blow. Killed, it drops what is left and nothing else (empty loot table).
- **Where:** the Wastes biomes (End Wastes, Obsidian Wastes, Duskcap Forest, Inverted Shelf, Ribbons, Crystal Shelf) and the deep Wastes (Void Kelp Forest), never in an active domain and never within `wellDistance` (96) of a Void Well; it steers away from one it finds. Every `spawnInterval` (200) ticks, chance `spawnChance` (0.6), `spawnMin`..`spawnMax` (48..112) blocks from a player, high above the ground; at most `cap` (2) within `spawnRange` (128), `deepCap` (4) in the deep Wastes, where they come in `deepGroupMin`..`deepGroupMax` (2..3). It shadows the nearest Hollow within `hollowRange` (64) ahead of any player, and keeps `keepMin`..`keepMax` (12..24) blocks from what it watches.
- **Model:** `scripts/models/onlooker.py` and `onlooker_anims.py`: a round sclera veined toward violet at the back, a ringed iris and a starred pupil on their own bones, two heavy lids that never close, three trails of four segments, a life layer (the eye tracks, the pupil breathes, the trails lag). Five idles, watch, warn, draw, pay, drift, hurt, blink and death. Spawn egg, Field Guide entry, Jade line (its stray XP), ETF variants, sounds.
- Game tests: `OnlookerGameTests` (pay in and draw out, two eyes moving no more than one and a removed player moving nothing, death cover in sight and the ledger through a respawn with no second payout, a death out of sight dropping as usual, the warning, hit and kill).

## The Elder Wyrm (built 2026-12-18) and the Inverted Shelf (built)

- **The Inverted Shelf** was mocked up three ways and built in 1.0.0 as a hanging range of spires and shelves under big islands ([Biomes](11-biomes.md)); the gravity flip was dropped for a visual inversion.

### The Elder Wyrm

Rowen (2026-12-18): build the maybes. Built as the ecosystem writeup proposed it, a rare ridable Wyrm for slow vertical flight inside a living domain. It is the live-dragon path's mount, the counterpart of the Dragonwing Elytra (the kill path). The Vaulter does not overlap it; the mount table above shows why.

**Where.** High over the heart of old living domains: the domain must have stood alive `elderWyrm.oldDomainDays` (10) days since the world began or its resummon, and the spot's life must reach `minLife` (0.7). One at a time near a player (`spawnCap` 1), a `spawnChance` (0.15) try every `spawnInterval` (2400) ticks. Never in a slain domain, the Wastes or the Roost, never over the void. Wild ones are ethereal like Wyrms; one that has been ridden or tamed is kept.

**Flight.** It flies only where the breath holds it up: a living domain or a placed Heart's zone (the Grazers' rule). Anywhere else it sinks no faster than `landSpeed` (0.25 blocks a tick; at least 0.05, or the server reads a ridden one as floating), lands and slithers on the ground, and will not take off; neither it nor its rider takes fall damage. A rider who gets off in the air gets `dismountSlowFallTicks` (200) of Slow Falling. Ridden and steered, forward flies where the rider looks (pitch and all) at `flySpeed` (0.2 blocks a tick, 4 a second), a sidestep at half that, jump climbs straight up at `riseSpeed` (0.3); it eases toward the wanted speed (`flyEase` 0.12) and, let go, eases to a hover. It turns at most `turnDegrees` (8) a tick. Slow on purpose: heights, not distance. The rider's third-person camera stands `riderCameraDistance` (9) blocks back so the long body is in view.

**The breath's edge (audit 2026-12-19, `elderWyrmSafety`).** Steered (or left) out past the breath's edge with nothing solid within `edgeDrop` (24) blocks under it, it does not sink into the void: it keeps its flight and turns back to the last place the breath held it, at `edgeReturnSpeed` (0.5) of its fly speed, whatever its rider steers, and its rider reads "The breath thins here" on the action bar (every `messageTicks`, 40). Still without breath after `edgeGraceTicks` (100) (the domain died, the Heart was taken) it makes for the last ground it flew over instead, and settles once there is ground under it. Told to rest in the breath over the void, it goes down onto that last ground too. Over ground past the edge it settles as before. `enabled` (true) turns it off.

**Taming.** Climb on a wild one with an empty hand; it goes its own way, and while it carries someone it makes for the nearest breath cloud, or else climbs to the breath cloud layer. Feed it Coral Dust from its back (use the dust in the air: a rider cannot click their own mount) while it is in breath, inside a breath cloud or within `layerBand` (4) blocks of the cloud layer over a living domain. After `tameFeeds` (3) it takes its feeder as its rider (hearts, and its tame clip). Out of the breath it turns its head away and the dust is kept. A tamed one eats Coral Dust to heal `healPerDust` (6). Its owner's crouch-use with an empty hand has it settle and coil, or rise again.

**Steering.** The rider of a tamed Elder Wyrm steers it with an empty hand, like the Drifter and the Vaulter (2026-12-22: needing the stick left riders unsure how to steer; `riding.elderWyrmNeedsStick`, false, brings that back). The Breathbloom on a Stick (a Fishing Rod and a Breathbloom, 100 uses) is its spur: used in flight it gives a burst, `boostFactor` (1.6) times its speed for `boostTicks` (60), and wears one use.

**Body.** 60 health (`health`), slithers at `walkSpeed` (0.12). Sheds a Wyrm Scale every `shedMinTicks`-`shedMaxTicks` (9000-18000) while nourished, like a Wyrm; drops 3-5 Wyrm Scales on a player kill. Its own model (2026-12-22, scripts/models/elder_wyrm.py), about nine blocks long in 609 parts: moon-pale scales with a faint glow, branching antlers, a mane in long locks, a beard, tufted brows it can lift, two pairs of whiskers, ribbed cheek frills, a sail of thin skin along twenty links of spine, ribbon fins down its sides, four clawed legs and a tail fan. The scales across its shoulders have grown into one plate of dark nacre with a rim of old gold: the saddle. In the air no clip bends its spine: `anim/motion/SerpentMotion` has each link go where its head went, with a swimmer's wave over that, so a turn runs down it to the tail; with a rider it holds its neck and antlers low, out of their sight, sways less and tips no more than 30 degrees. Clips (elder_wyrm_anims.py, all slower and heavier than the Wyrm's): hover, swim, carry, slither, coil, curl, wake, death; look_around, look_back, stretch, preen, rub (its antlers on its flank), nod (it dozes off and starts awake), shake, tail_flick, yawn, hum (with its call), peer (coiled, it lifts its head to whoever comes near without sneaking) and dream in its sleep; eat, refuse, tame, hurt, flinches; plus its life layer. Its voice is the Wyrm's, deeper. ETF variants, a Field Guide entry, Jade lines (wild or tamed, resting, grounded).

**Tests.** `ElderWyrmGameTests`: it won't fly outside a living domain (it settles unhurt, and a ridden climb does not lift it), it flies, climbs and hovers in a Heart's zone, it is tamed only by Coral Dust fed from its back in breath, a tamed one answers its rider bare-handed (a wild one never) and the stick spurs it, the stick's recipe, and steered past a Heart's zone's edge over the void it turns back without sinking (and keeps flying when the Heart is taken), and told to rest after a flight it comes down and its clients know.

## Ideas to expand on

Ideas Rowen likes that are not yet worth building as written. Each needs more design before it can be useful. They stay here until someone does that work.

### First-sight

**Built 2026-12-19** in the form Rowen settled on in [Open questions settled, Dec 18](20-open-questions-dec18.md): a spyglass enchant the First give for a First Trinket, with the violet grade and lines from gates to their pairs while you look through it ([The portal network](06-portal-network.md)). What follows is the earlier state.

An effect that lets a player see the End the way the First do: the world takes a violet grade, and things hidden from ordinary eyes show. As proposed, a bottle of First Liquid gave 90 seconds, and it showed four things: the tall body under a cluster of Void Motes (the Bearer), Lith lanes, whether an Onlooker held your XP, and a glimpse through a Dimensional Tear.

Rowen: interesting, but it needs more development to be useful. The honest state of it:

- **The price is wrong for what it shows.** First Liquid is the scarcest thing in the End and is wanted for Spatial Anchoring and the respawn anchor. Ninety seconds of looking around does not compete with either.
- **Two of its four sights have gone.** The shared ledger means an Onlooker never needs checking, and Lith lanes are now set at a Mooring.
- **Nothing exists only in First-sight.** Everything it showed was a hint about something a player could find anyway.

What it needs before it is worth a build step:

- **Things that are only there when you can see them.** The First's architecture is phased and impossible. First-sight is the natural way to make that real: paths, doors and rooms in First ruins and the Dead Lattice that are solid only to someone who can see them. That would make it a key, not a torch.
- **A source that fits how often it is needed.** Either a cheap repeatable one (a way the First lend it to you at a well, or something worn) or a rare one with a long duration. Not a scarce potion with a short one.
- **A decision on the Bearer.** A whole creature that exists only in this view is the best single image in the idea. It needs a reason to follow it that a compass or an Onlooker does not already give.
- **A check against the stare rules.** Seeing as the First see should change how Endermen, Custodians, Vaulters and Onlookers treat your gaze, or it should be said plainly that it does not.

### The violet grade

**Built 2026-12-19** as First-sight's view (a screen pass: sky deep violet, End Stone dark olive, chorus and crystal cold teal; [The portal network](06-portal-network.md)). The two other uses below are still parked.

A mod clash on Rowen's test install turned the End's sky deep violet and its end stone dark olive, with chorus and crystal reading cold teal against it, and it looked good. It is the look First-sight would use, so it waits with First-sight. Two other uses were proposed and are parked with it, not cut: a rare deep-Wastes biome in that grade, and a sky that shifts violet for a few days after a domain dies. Either could be built without First-sight if Rowen wants the look sooner; both need the sky renderer to take a tint per biome or per domain state.
