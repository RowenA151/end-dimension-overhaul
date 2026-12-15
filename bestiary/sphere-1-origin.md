# Sphere 1 · The Origin

The oldest layer. The First predate the dragons and the End's corruption. Their biology is dimensional; they exist in slightly more dimensions than the player, and their residue underlies sculk, echo shards and the Ancient Cities.

## The First
_Creature · Passive · **Core**_ — The original inhabitants of the End. Tall, elongated, and older than the dragons.

**Habitat.** End Wastes only. Never inside or adjacent to an active domain. Small groups of 2–5 around a central Void Well; a village feels like a campsite, not a settlement.

**Field notes.** Limbs elongate toward a destination before the rest of the form follows. Between movements they stand still or flicker briefly out of phase. The voice is deeper and more distorted than an Enderman's, but recognisably the same language family. They are ancient enough that the player does not register as a threat. They are the source of First Liquid, the only path to the Potion of Spatial Anchoring, and the only thing in the End that grows sculk.

**Behaviours**
- Stretch-phase movement: limbs first, body follows, brief out-of-phase flicker at rest.
- Long standing periods, as if considering something.
- Congregate near Dimensional Tears; temporarily anchored to placed First Liquid.
- Passively repair a degraded portal placed nearby over time.
- Leave a trail of End Sculk and Sculk Vein while walking (high XP on harvest).
- Retreat from active domains; slowly colonise a former domain over days once it clears (built: first/Colonies).
- Mourn a converted kin (gather in silence), then hunt it. This is their only hostility; they never attack players.
- Convert to an Aberrant Enderman if a dragon is resummoned over them.

| Input | Response |
| --- | --- |
| Item thrown into the Void Well | The offering. Response varies by item; no exchange rate to learn |
| Ancient Debris offered | Strong recognition; reliably yields First Liquid or a hub-locating item |
| Goat Horn played | Receptivity changes per horn variant; horns sound different in End air |
| Note block / jukebox | Stand still and face the source; some frequencies improve generosity, others cause retreat |
| Bottled Void Motes released | Improved receptivity |
| The Peeled brought to the well | Well supercharge: excess First Liquid for a short window |
| Degraded portal placed nearby | Passive repair over time |

**Drops.** Sculk Catalyst (rare). Killing one yields almost nothing and the village becomes less.

**Design notes**
- Decision 2026-09-27: the inventory Taking is replaced by throwing offerings into the well.
- Model needs a stretch rig: limbs lead, torso interpolates. This is the hardest animation in the mod.
- Open: the exact response table for offerings and how much is deliberately random.

## Void Mote
_Creature · Passive · **Core**_ — Tiny drifting lights that mark First territory.

**Habitat.** Clusters near First villages, Void Wells, Dead Lattice entrances and Dimensional Tears.

**Field notes.** Too simple to have been warped by the End's corruption. Their presence reliably indicates First territory; a player who learns to read motes never needs a compass to find a village.

**Behaviours**
- Drift slowly in loose clusters; no reaction to players.
- Despawn if not bottled.

| Input | Response |
| --- | --- |
| Glass bottle | Catches one (Bottled Void Mote) |
| Bottled Mote released near the First | Improved receptivity |
| Bottled Mote shaken | Orients toward the nearest First Liquid source |
| Bottled Mote as fuel | Low-efficiency End Respawn Anchor fuel |
| Bottled Mote released near a Hollow | Brief stabilisation window |

**Drops.** Nothing.

**Design notes**
- Deferred past the first playable; needs the First and the Hollow to mean anything.
- Cheapest entity in the mod: a particle-like ambient with a bottle interaction.

## The Hollow
_Creature · Passive · **Core**_ — A First that lost its well and has not yet finished fading.

**Habitat.** Alone, far from any Void Well, drifting in one direction through the Wastes.

**Field notes.** Does not stretch-phase. Does not respond to offerings, items or proximity. It is not dying so much as coming apart, and the player can choose whether to watch or to help. Its Echo Shard drop is the retroactive explanation for the vanilla Recovery Compass: a First artifact that finds what was lost.

**Behaviours**
- Drifts slowly one way; form gradually loosens.
- Fades completely if left alone.
- Stabilises briefly when Bottled Void Motes are released nearby: form tightens, movement slows.
- If led to a Void Well inside the window, restores to a full First. No drop; a life preserved.

| Input | Response |
| --- | --- |
| Bottled Void Motes released nearby | Stabilisation window |
| Stabilised Hollow reaches a Void Well | Restored to First |
| Natural decay witnessed | Echo Shard drops when fully faded |
| Killing it | Nothing |

**Drops.** Echo Shard, only from natural decay.

**Design notes**
- Spawn rate must be rare enough to feel significant and common enough to be findable. Tune in testing.
- Deferred; needs the First model and villages first.

## End Brewer
_Creature (First-domesticated) · Passive · **Deferred**_ — A living brewing stand the First keep near their wells.

**Habitat.** Only near First villages. Found nowhere the First are not.

**Field notes.** Transparent and liquid-filled; bubbles visibly while processing. The First tend to them. It is the End's answer to the No-GUI rule: brewing is a creature, not a block with a screen.

**Behaviours**
- Bubbles while brewing; temporarily exhibits a potion's effect as a living demonstration.
- Leashable and relocatable; lead-links like llamas for a caravan.

| Input | Response |
| --- | --- |
| Single ingredient fed | Begins brewing, skipping the awkward-potion base entirely |
| Empty-hand right-click while brewing | A sticky potion clump, usable directly |
| Glass bottle on a clump | Bottled potion with extended duration |
| JADE hover | Current potion and approximate volume in mL |

**Drops.** Brewer Residue, a minor crafting component. Killing one removes infrastructure from a village.

**Design notes**
- Model, size and animation pending.
- Deferred; villages first.
