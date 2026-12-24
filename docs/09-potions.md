# Potions

_Part of the [End Dimension Overhaul design](../README.md). Source: consolidated design doc v2, 2026-10-01._

Dimensional potions activate on drinking; no portal is involved. Splash and lingering versions are allowed, and the shift effect should play on both sides of the teleport. Arrival is always a surface: in the Nether the nearest air pocket below Y 120 scanning down from the scaled position, in the End the nearest island surface within 64 blocks or a small end-stone platform.

## Potion of Dimensional Phase

| Step | Input | Ingredient | Output |
| --- | --- | --- | --- |
| 1 | Water Bottle | Nether Wart | Awkward Potion |
| 2 | Awkward Potion | Chorus Fruit | Potion of Shifting |
| 3 | Potion of Shifting | Void Tears | Potion of Dimensional Phase |

Not sneaking shifts up one dimension at ×8; sneaking shifts down at ÷8. Shifting up from the End or down from the Nether fizzles and consumes the potion. Gunpowder and dragon's breath make the splash and lingering forms; only your own potion moves you.

Aimed travel (Rowen, 2026-12-18; replaces the half, double and triple charges, whose Sugar, Glowstone and Amethyst Shard recipes are gone): hold a spyglass carrying First-sight (Starsight until 2026-12-19) on a star in the Overworld sky for the scan time (`sky.spyglassTicks`, `sky.amethystSpyglassTicks`) and that star is locked as your travel target, saved on you (`sky.StarLock`, attachment `endoverhaul:star_lock`); the action bar says "Aimed at <name>, N blocks away". Locking another star replaces it; the lock lapses after `sky.lockMinutes` (10). Drink Dimensional Phase in the Overworld, not sneaking, with a star locked and you land in the End at that star's place (its gate's position for a gate in the End, its End-space place otherwise): the nearest island surface within `endLandingSearchRadius` (64), else a small platform. The lock is spent. With no star locked, or drunk in the End or the Nether, or sneaking, it shifts as above. Any spyglass with First-sight aims, the Amethyst Spyglass from further (its range), and so does a First-sight glass worn in a Curios slot and zoomed with Spyglass Improvements' key. Old worlds: the removed potion and effect ids are aliased to the one Dimensional Phase. Ascent keeps its charge modifiers (`cities.halfCharge`, `doubleCharge`, `tripleCharge` now only stretch Ascent).

## Potion of Spatial Anchoring

Shifts one dimension while preserving absolute X and Z. Requires First Liquid.

| Step | Input | Ingredient | Output |
| --- | --- | --- | --- |
| 1 | Water Bottle | Nether Wart | Awkward Potion |
| 2 | Awkward Potion | Stabilised Chorus Fruit | Potion of Shifting (Anchored) |
| 3 | Potion of Shifting (Anchored) | Void Tears | Potion of Dimensional Phase (Anchored) |
| 4 | Potion of Dimensional Phase (Anchored) | Dragon's Breath | Potion of Phase (Charged) |
| 5 | Potion of Phase (Charged) | First Liquid | Potion of Spatial Anchoring |

The recipe is the First's ecology with no text: a domain (stabilised chorus), a dragon (breath), the void (tears), and the First themselves (liquid). The primary use is to travel 200,000 End blocks through the Lattice and arrive in the Overworld at (200,000, Y, 200,000). There is no extended tier.

## Potion of Ascent

Water Bottle + Nether Wart, then Phantom Membrane (vanilla's Slow Falling), then a second Phantom Membrane. On drinking the player is launched to the cloud layer (at its current tide) plus 40 blocks in whatever dimension they are in, temporary phantom wings deploy (a fall-flying flag, not a fake elytra, so armour stays on), and fall damage is negated for the duration. In a domain this is the fast route above the Chain Posts' reach rather than a separate bypass; descending below the cloud layer re-enters grounding. When Ascent ends while airborne, Slow Falling applies until touchdown. Charge modifiers extend duration rather than coordinates. Wyrms shedding membrane make it self-sustaining for End settlers, and Coral Dust extends it.

## Built (2026-12-16, overnight build)

- Floating (T9): Awkward Potion + Breath Gel brews Floating (3:00); Redstone extends it (8:00), Glowstone makes Floating II (1:30). Floating lowers gravity by 45% a level and cancels fall damage, and it ends Levitation. A Puffwisp gives it to everything near it (T20). An End Brewer outside any living domain brews Breath Gel too; where breath hangs it swells on it instead (2026-12-24).
- Shifting (2026-12-24): the first step of a Phase brew works by itself. Shifting blinks you like the Chorus Fruit in it, Shifting (Anchored) takes you straight ahead like a Stabilised one; Pinning and Pinstone hold against both. The other unfinished brews say what they still need.
- Wyrm Scale (T9) brews Slow Falling from an Awkward Potion as Phantom Membrane does; the Potion of Ascent still takes a Phantom Membrane (a scale crafts into one).
- Golden Chorus Fruit (T16): with one in your inventory, sneak-use a spent Void Altar while holding a potion to overcharge it once (a level up by default, or longer, `overchargeMore.potionBoost`). The boosted potion keeps its name, in gold.
- Every End potion has a name in all four forms (bottle, splash, lingering, arrow) and its brewing steps show in JEI, REI and EMI (they are vanilla brewing mixes).

## Potion of Pinning

Awkward Potion and Pinstone (Rowen, 2026-12-22): 1:30 of Pinned, 4:00 with Redstone. Whoever has it cannot teleport, by any means. Gunpowder and Dragon's Breath make the splash and lingering forms as usual, and the lingering one makes Arrows of Pinning.

An Enderman slips every shot because it teleports. One that can't teleport can't dodge: Pinned, in a Pinstone field (docs/19), a Peeled, or hit by a shot that pins (an Arrow of Pinning, or a Pinned bow, crossbow or trident, docs/24), it takes the arrow like anything else (`pinstone/Dodge`).

## Thrown in a fight (2026-12-22, Rowen: "do the potions or reuse existing")

Three bottles turn a fight without a new brew (`effect.Grounding`, `effect.DazzledEffect`, `sling.ThrownMote`; config `slingshot`):

| Bottle | What it does to mobs | Numbers |
| --- | --- | --- |
| Bottled Void Mote, thrown | Flares where it breaks. Every monster that sees it, and every angry neutral mob, is **Dazzled**: it drops the player it was after, gropes about, and can't pick a player again until it wears off. Endermen forgive. The mote drifts free and can be bottled again, except by a First well, where it pleases the First as before | `dazzleRange` 5 blocks, `dazzleTicks` 80 |
| Splash or lingering Floating | A mob with it takes three times the knockback, from blows and blasts | `floatingKnockback` 3 |
| Splash or lingering Weight | Whatever flies or hovers is dragged down and hurt by the landing, and can't rise again; leaping mobs can't leap | `weightSink` 0.55 blocks a tick, `weightCrashDamage` 1 a block past `weightCrashFree` 3 |

Bosses, dragons, Wyrms and Liths (`#endoverhaul:slingshot_leaves_alone`) are left alone by all three, and a few harmless drifters by Weight (`#endoverhaul:weight_never_grounds`): bringing a dragon down is the Chain Anchors' job. `#endoverhaul:weight_also_grounds` adds mobs that hover without being flyers (Blazes); `#endoverhaul:never_dazzled` lists the blind (the Warden). A Bottled Void Mote used in the hand is now thrown, not let go; on a block it is still a light and crouched it is still a dowser.
