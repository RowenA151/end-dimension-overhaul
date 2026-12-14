# Potions

_Part of the [End Dimension Overhaul design](../README.md). Source: consolidated design doc v2, 2026-10-01._

Dimensional potions activate on drinking; no portal is involved. Splash and lingering versions are allowed, and the shift effect should play on both sides of the teleport. Arrival is always a surface: in the Nether the nearest air pocket below Y 120 scanning down from the scaled position, in the End the nearest island surface within 64 blocks or a small end-stone platform.

## Potion of Dimensional Phase

| Step | Input | Ingredient | Output |
| --- | --- | --- | --- |
| 1 | Water Bottle | Nether Wart | Awkward Potion |
| 2 | Awkward Potion | Chorus Fruit | Potion of Shifting |
| 3 | Potion of Shifting | Void Tears | Potion of Dimensional Phase |

Not sneaking shifts up one dimension at ×8; sneaking shifts down at ÷8. Shifting up from the End or down from the Nether fizzles and consumes the potion. Charge scaling uses vanilla's unused modifiers so gunpowder stays splash: Sugar for half charge (×4 or ÷4), nothing for standard, Glowstone for double (×16 or ÷16), Amethyst Shard for triple (×24 or ÷24). Half charge going down from the End lands further out in the Overworld relative to your End position; triple lands closer to origin. Players who understand the scaling fine-tune where they arrive. Each charge is its own potion and effect (Dimensional Phase, Half Charge, Double Charge, Triple Charge), so the tooltip names the charge instead of showing a potency numeral; the multipliers are config values.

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
