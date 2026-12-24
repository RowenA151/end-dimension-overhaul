# Sphere 1 · The Origin

The oldest layer. The First predate the dragons and the End's corruption. Their biology is dimensional; they exist in slightly more dimensions than the player, and their residue underlies sculk, echo shards and the Ancient Cities.

## The First
_Creature · Passive · **Core**_ — The original inhabitants of the End. Tall, elongated, and older than the dragons.

**Habitat.** End Wastes only. Never inside or adjacent to an active domain. Small groups of 2–5 around a central Void Well; a well feels like a campsite, not a settlement.

**Field notes.** Limbs elongate toward a destination before the rest of the form follows. Between movements they stand still or flicker briefly out of phase. The voice is deeper and more distorted than an Enderman's, but recognisably the same language family. They are ancient enough that the player does not register as a threat. They are the source of First Liquid, the only path to the Potion of Spatial Anchoring, and the only thing in the End that grows sculk.

**Behaviours**
- Stretch-phase movement: limbs first, body follows, brief out-of-phase flicker at rest.
- Long standing periods, as if considering something.
- Congregate near Dimensional Tears.
- Passively mend a worn Rift Gate placed near their well: one move of wear every `firstTable.gateMendTicks` (6000; half with a Mender), within `gateMendRadius` (12), while the well is heard (built 2026-12-19, `WellHeartBlockEntity.mendGates`).
- Leave a trail of End Sculk and Sculk Vein while walking (high XP on harvest).
- Retreat from active domains; slowly colonise a former domain over days once it clears (built: first/Colonies).
- Mourn a converted kin (gather in silence), then hunt it. This is their only hostility; they never attack players.
- Convert to an Aberrant Enderman if a dragon is resummoned over them.

| Input | Response |
| --- | --- |
| Item thrown into the Void Well | The offering. Response varies by item; no exchange rate to learn |
| Ancient Debris offered | Strong recognition; reliably yields First Liquid or a hub-locating item |
| Goat Horn played | Receptivity changes per horn variant (Dream, Yearn and Sing kindest; Call and Admire cool them); horns sound different in End air |
| Note block / jukebox | Stand still and face the source; notes in tune with F# (unison, fifth) improve generosity, a semitone or the tritone sours it and they flicker back; a jukebox warms them while it plays, the disc Lattice most |
| Dragon Scale, Hoard Crystal, Shelf Crystal Cluster, End Crystal, Eye of Ender offered | Rows of their own in the table (docs/07) |
| Small End things offered (Wyrm Scale, Breath Gel, a fillet, a shell...) | Taken as gifts: kinder for a while, now and then a Bottled Void Mote |
| A player kills an Aberrant they saw | Their well is kinder for a day; they bow; sometimes an Echo Shard |
| Bottled Void Motes released | Improved receptivity |
| The Peeled brought to the well | Well supercharge: excess First Liquid for a short window |
| Worn Rift Gate placed near the well | Mended a move at a time |

**Drops.** Sculk Catalyst (rare). Killing one yields almost nothing and the well has one fewer.

**Design notes**
- Decision 2026-09-27: the inventory Taking is replaced by throwing offerings into the well.
- Model needs a stretch rig: limbs lead, torso interpolates. This is the hardest animation in the mod.
- Open: the exact response table for offerings and how much is deliberately random.

## Void Mote
_Creature · Passive · **Core**_ — Tiny drifting lights that mark First territory.

**Habitat.** Clusters by Void Wells (so near the First) and Dimensional Tears, near players in the End (`mote/MoteSpawner`).

**Field notes.** Too simple to have been warped by the End's corruption. Their presence reliably indicates First territory; a player who learns to read motes never needs a compass to find a well.

**Behaviours**
- Drift slowly in loose clusters; no reaction to players.
- Fade after a while if not bottled (a mote perched on an End Rod's tip does not).

| Input | Response |
| --- | --- |
| Glass bottle | Catches one (Bottled Void Mote) |
| Bottled Mote released near the First | Improved receptivity |
| Bottled Mote shaken | Its light leans toward the nearest Void Well |
| Bottled Mote as fuel | Low-efficiency End Respawn Anchor fuel |
| Bottled Mote released near a Hollow | It steadies for a while and follows the one who let it go |
| A Void Froglight within 8 blocks | Drifts to it and lingers, fading at a quarter of the rate; in the End a couple gather by one (built 2026-12-19) |

**Drops.** Nothing.

**Design notes**
- Built (T14 and after): catch, light, shake, release, anchor fuel, Hollow rescue.
- Cheapest entity in the mod: a particle-like ambient with a bottle interaction.

## The Hollow
_Creature · Passive · **Core**_ — A First that lost its well and has not yet finished fading.

**Habitat.** Alone, far from any Void Well, drifting in one direction through the Wastes, or through a domain whose dragon is dead: for a few days after the death far more often, and in the deep below it too.

**Field notes.** Does not stretch-phase. Does not respond to offerings, items or proximity. It is not dying so much as coming apart, and the player can choose whether to watch or to help. Its Echo Shard drop is the retroactive explanation for the vanilla Recovery Compass: a First artifact that finds what was lost.

**Behaviours**
- Drifts slowly one way; form gradually loosens.
- Fades completely if left alone.
- Steadies for `hollow.steadyTicks` (1200) when a Bottled Void Mote is released nearby: its form draws back together, it stops fading (it recovers a little) and it follows the player who let the mote go.
- Brought within reach of a Void Well while steady, it is a full First again, keeping to that well. No drop; a life preserved.

| Input | Response |
| --- | --- |
| Bottled Void Motes released nearby | Steadied for a while; follows the one who let it go |
| Stabilised Hollow reaches a Void Well | Restored to First |
| Natural decay witnessed | Echo Shard drops when fully faded |
| Killing it | Nothing |

**Drops.** Echo Shard, only from natural decay.

**Design notes**
- Built: `hollow/Hollow`, `hollow/HollowSpawner` (rare, far from wells). How a player learns of it (gameplay audit ticket E, 2026-12-19): a Jade line on the Hollow (how far gone, and that a freed mote would steady it), a recipe-viewer page on the Bottled Void Mote, and the advancements Seen to the End (watch one fade) and A Life Kept (bring one home).

_The End Brewer moved to [Sphere 2](sphere-2-corruption.md#end-brewer) on 2026-12-15: it lives in the End Cities now, not by the First's wells._

## The Onlooker
_Creature · Neutral · **Built** (2026-12-19, rebuilt 2026-12-23)_ — A drifting eye that draws XP out of sculk and makes Hoard Crystals with the First.

**Habitat.** A crystal bed by every First's well, a few eyes to each. Wild ones high over the Wastes, in twos and threes in the deep Wastes, low over the sculk of the Hushed Shoals, and in flocks in the sky. Never inside an active domain.

**Field notes.** One eye about two blocks across, a violet iris, a pupil that is a hole into the void, heavy lids that never close and a trail of fading lines. Full of XP it glows green.

**Behaviours**
- Goes down to sculk and draws the XP out. The sculk stays, and has XP again after half a day.
- With a First, fills a stone by the well until it sets into a Hoard Crystal.
- Full and wild, it makes for the nearest well: follow it.
- Watches the nearest player; looks past them at a threat within 16 blocks of them instead (the warning).
- A wild one shadows a Hollow ahead of any player.
- Endermen it sees turn and walk away.
- Draws in stray orbs with no player within 8 blocks.

| Input | Response |
| --- | --- |
| Mine a crystal of its bed in its sight | Its pupil closes for a second and a half, then it fires: a level each half second, and hurt only with none left |
| The same while it feeds | Nothing: it sees only sculk |
| Rock between you, a raised shield, or a sprint | The beam misses or is stopped |
| You die in its sight (48 blocks) | Your whole bar is set into a glowing stone where you fell |
| Break a glowing stone | Every point in it comes back |
| Hit it | Spills a quarter of its XP, blinks 16 away (not in a Pinstone field), and it and its kin that saw it fire |
| Kill it | The rest of its XP pours out; its bed gets another eye after a day |

**Drops.** The XP it carries.

**Design notes**
- Full design and as-built notes: [docs/19-maybes-reworked.md](../docs/19-maybes-reworked.md#the-onlooker-seen-often-and-worth-finding).
