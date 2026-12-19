# Open questions settled, Dec 18

_Part of the [End Dimension Overhaul design](../README.md). Rowen's answers of 2026-12-18/19 to the last open design items, from a one-question-at-a-time Q&A._

All of this is design only. Nothing here gets built until Rowen says to build it.

Some items on the open list were already settled before the Q&A:

- **Crystal tempering:** cut on 2026-12-15 ([The maybes, reworked](19-maybes-reworked.md)).
- **The Young First:** became "a Peeled led into a Void Well comes out a full First", built in PR 284.
- **The leaping mount:** this is the Vaulter, the chorus inchworm, built in T12.
- **The feature audit's Later list:** everything was decided and built on 2026-12-18 (compass and clock, Dragon Egg re-seeding, elytra repair, the End disc, Starsight on spyglasses) except the End Crystal, which is answered below.
- **The worldgen review:** its options were overtaken by the 1.0.0 plan (noise biomes, the life value, First wells). What was left of it is the Ribbon edges and the domain biomes, both answered below.

| Question | Decision |
| --- | --- |
| Young dragons | Wildlife at old living nests, each making a small domain of its own |
| First-sight | A spyglass enchantment the First gift you. It gives a violet view and draws a line from every gate toward its linked pair. There is no potion |
| The rare void enchants | Starsight folds into First-sight. The rare set is Voidstep, Voidbane and First-sight |
| End Crystal | A placed End Crystal powers a placed Drift Crystal for free |
| The Ribbons' stepped edges | Wider, flatter strips with crumbled edges |
| Domain biomes | One new biome, the Breath Fen. It generates anywhere and is extremely dead where there is no life. **Built** (2026-12-19) |
| Dragon variants | Shaped by the dragon's age, not by biomes |

## Young dragons

Rowen picked "wildlife at old living nests", then added (2026-12-18 23:58Z): "make sure they cause domains as well but smaller. Consider that when spawning them."

- **Where:** only at nests whose dragon has lived a long time (an old domain; age threshold in config). One or two young dragons per such nest.
- **Behaviour:** they glide and perch round the nest, flee players, never fight, and drop nothing. Hurting one wakes the nest's adult and sends it after you.
- **Their own domain:** every young dragon makes a real domain (life, grounding, breath) with the same rules as a wild dragon's, at a smaller radius (config, start at about a third of a wild domain).
- **Spawning respects the domains:** a young dragon settles on an island at the rim of its parent's domain, on the side away from other dragons. Its small domain pushes life outward from the parent and never overlaps another dragon's domain. If no spot fits, it doesn't spawn.
- **When the parent dies:** the young scatter and leave, and their small domains fade with them.
- Since domains are otherwise fixed to their nests, young dragons and placed Dragon Hearts are the two ways life can show up somewhere new.

## First-sight

Rowen (2026-12-19): "First sight should be an effect and also an enchantment for the spyglass. It modifies your vision making it all purply but it also directly draws lines from portals showing their immediate direction." Then: "don't make it a potion at all the first can gift you with the enchant."

- **What it is:** a spyglass enchantment. While you look through an enchanted spyglass you have the First-sight effect.
- **The view:** the violet grade (sky deep violet, End Stone dark olive, chorus and crystal cold teal), the look parked in [The maybes, reworked](19-maybes-reworked.md).
- **Gate lines:** from every gate in view (Rift Gates, extra Rift Gates, Overworld satellite portals), a line is drawn outward toward its linked pair. When the pair is in another dimension, the line goes straight up into the sky.
- **Where it comes from:** only as a gift from the First. You hand a First Trinket to one of the First (as with its other trinket gifts) and it enchants your spyglass. There is no potion and no First Liquid cost.
- **Dropped:** the earlier ideas of paths, doors and rooms in First ruins that only exist while you can see them, and the Bearer.

## The rare void enchants

Starsight folds into First-sight. One spyglass enchant now names stars, locks a star for Phase travel, and gives the violet view and the gate lines. The rare set is **Voidstep, Voidbane and First-sight**. Vault loot that rolled Starsight books rolls one of the other rare books instead, so First-sight only comes from the First.

## End Crystal and the Drift Crystal

A player-placed End Crystal within 4 blocks of a placed Drift Crystal powers its low-gravity field for free and for good, the same way a Dragon Heart does. The End Crystal still explodes if it's hit.

## The Ribbons

The 2026-12-18 lens profile removed the lip, but narrow strips still read blocky where they run diagonally across the block grid. Rowen picked both fixes:

- Strips about 50% wider, with a flatter crown.
- Edges crumbled by noise: notches, loose chunks just off the edge, and short overhangs, so the steps read as erosion.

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
