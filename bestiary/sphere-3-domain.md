# Sphere 3 · The Dragon Domain

The newest layer. Dragons stabilised reality in their territories and an ecology grew for that stability. It collapses when the dragon dies and returns when one is resummoned. Outside an active domain or a placed Dragon Heart's zone, these creatures take the **Destabilised** effect (see [docs/05-the-dragon.md](../docs/05-the-dragon.md)).

## Breath Grazer
_Creature · Passive · **Core**_ — Filter feeders that turn a live dragon into a breath farm.

**Habitat.** Active domains only, densest in old undisturbed domains and along the dragon's usual routes. Sparse after a fresh resummon.

**Field notes.** Slow-floating, mouth permanently open, filtering the atmosphere. A herd carries breath with it: Domain Coral and Chorus Hives near one grow and work faster. It breathes out a puff that thins away in the air and leaves nothing on the ground (2026-12-22). They are the clearest argument in the mod for leaving a dragon alive. Outside an active domain they distress visibly and then decay.

**Behaviours**
- Float slowly through the breath layer overhead.
- Die or decay outside an active domain.
- Density reads domain age.

| Input | Response |
| --- | --- |
| Dragon's breath bottle | Breeding |
| Lead | Leashable; keep at a farm location |
| Placed dragon egg nearby (proposed, superseded by the Dragon Heart zone) | Kept alive in a small radius outside a domain; no breeding, no net gain |

**Drops.** Grazer Flank, sometimes Bone Meal; its bulbs pop into Breath Gel. Dragon's Breath comes only from the dragon and the Breathblooms its presence opens (2026-12-18, 2026-12-22), so it is neither bottled from a Grazer nor dropped by one.

**Design notes**
- Ethereal spawning: computed from the domain registry, never persisted, unless leashed.
- Model pending: filter-feeder, slow, open-mouthed.

## Wyrm
_Creature · Conditional · **Core**_ — Lesser wingless draconics. Phantoms are their shadows.

**Habitat.** Mid-height inside active domains, drifting through the breath layer. Large-fish-sized.

**Field notes.** Serpentine and wingless. Passive unless the player gets very close, then a defensive breath burst and a reposition; no damage intended. They periodically shed Wyrm Scales that drift to the ground; a scale crafts into Phantom Membrane, which is where renewable membrane comes from. Lore: Phantoms are the Overworld's imperfect rendering of a Wyrm, bleeding through when exhaustion thins the boundary. That explains membrane in the Potion of Ascent, why cats unsettle phantoms, and why End phantoms need no insomnia.

**Behaviours**
- Drift through breath; density reads domain age.
- Defensive breath burst at close range, then reposition.
- Shed scales periodically.
- Spawn Wyrm-shadow phantoms nearby at low density.

| Input | Response |
| --- | --- |
| Player very close | Defensive burst, repositioning |
| Scales on the ground | Wyrm Scales (crafted into Phantom Membrane), renewable without combat |
| Hatched from an egg a player set down (tended) | Kept for good, stays round the egg's spot, sheds there twice as often; sheds a scale at once for Breath Gel |

**Drops.** Wyrm Scales and a few bones on kill, which ends the renewable source.

**Design notes**
- Size needs visual confirmation so it reads as lesser-draconic, not as a fish.
- Core: makes the Potion of Ascent self-sustaining for settlers.

## Elder Wyrm
_Creature · Passive · **Built (2026-12-18)**_ — An old Wyrm, long and pale, and the only one that will carry a rider.

**Habitat.** High over the heart of old living domains: a domain must have stood alive `elderWyrm.oldDomainDays` (10) days, and the spot's life must reach `minLife` (0.7). Rare: one at a time near a player (`spawnCap` 1, `spawnChance` 0.15 a try every two minutes). Never in a slain domain, the Wastes or the Roost.

**Look.** About nine blocks from snout to tail fan, moon-pale with a faint glow: branching antlers, a mane in long locks, a beard, two pairs of long whiskers and ribbed cheek frills, a sail of thin skin along twenty links of spine, ribbon fins down its sides, four clawed legs, and a saddle of dark nacre rimmed in old gold grown from the scales of its shoulders. In the air its body follows the path its head took (`anim/motion/SerpentMotion`). Hanging about it looks round, stretches, preens, rubs its antlers on its flank, nods off and starts awake; it hums as it calls; at rest it lies coiled and lifts its head to whoever comes near. Its own model and clips (scripts/models/elder_wyrm.py, elder_wyrm_anims.py).

**Field notes.** It flies only where the breath holds it up, a living domain or a Heart's zone; anywhere else it settles to the ground (never drops) and slithers, and will not take off. Slow: built for heights (the breath cloud layer, chorus crowns, the Eyrie's pillars), not distance. A wild one lets you climb on and goes its own way, making for breath while it carries you: that ride is how it is tamed. Feed it Coral Dust from its back while you are in breath (a breath cloud, or the cloud layer overhead); after `tameFeeds` (3) it takes you as its rider. Out of the breath it turns its head away and the dust is kept.

**Behaviours**
- Drifts slowly 14-40 blocks over land, toward breath; never past the breath's edge or out over the void.
- Tamed, it is steered bare-handed: forward flies where the rider looks, jump climbs straight up, let go it hovers. A Breathbloom on a Stick, used, spurs a short burst.
- Untamed, it goes its own way with the rider aboard.
- Outside the breath it sinks at `landSpeed` and slithers; neither it nor its rider takes fall damage. Off its back in the air, a rider gets Slow Falling.
- Sheds Wyrm Scales now and then, like any Wyrm. Crouch-use (owner, empty hand) has it settle and coil.

| Input | Response |
| --- | --- |
| Empty hand | Climb on (wild or tamed) |
| Coral Dust, fed from its back in breath | Taming (three); heals a tamed one |
| Breathbloom on a Stick | Steers a tamed one; used, a burst of speed |

**Drops.** Wyrm Scales (3-5 on a player kill) and bones.

**Design notes**
- The live-dragon path's mount, the counterpart of the Dragonwing Elytra (the kill path). It does nothing the Vaulter, Drifter or Lith do: straight up, inside a living domain.
- Every number is in the `elderWyrm` config section.

## Wyrm-shadow Phantom
_Vanilla variant (Phantom) · Hostile · **Committed**_ — The End's phantom: weaker, and untethered from sleep.

**Look.** Vanilla Phantom model; darker, more translucent texture; smaller hitbox and health.

**Habitat.** Near Wyrms inside domains, at low density. Nowhere else in the End.

**Field notes.** In the End, phantoms do not care about insomnia. They are literal shadows cast by Wyrms, and they spawn only where Wyrms are.

**Behaviours**
- Standard phantom swoops, reduced damage.
- Suppressed by tamed cats in a base-sized radius.

| Input | Response |
| --- | --- |
| Tamed cat nearby | No spawns in radius |

**Drops.** Phantom Membrane (reduced).

**Design notes**
- Replaces the insomnia rule with a Wyrm-proximity rule; one fewer system, one more lore beat.

## Shellless Shulker
_Derived variant (Shulker) · Hostile · **Core**_ — What a shulker becomes when the space around it stops being reliable.

**Look.** Derived from the vanilla Shulker; shed-shell form, more mobile, no levitation bullet.

**Habitat.** Decaying End Cities outside domains. Emerges when an erratic shulker sheds its shell.

**Field notes.** A shell only makes sense when space consistently has an inside and an outside. Outside a domain shulkers lose accuracy, behave erratically and occasionally shed. A shed shell mostly breaks up; now and then one is left whole.

**Behaviours**
- More aggressive and mobile than a shelled shulker.
- No levitation projectile.

| Input | Response |
| --- | --- |
| A shulker sheds, or a Decaying City's cracked shulker dies | The shell comes off whole one time in four (`shellless.shellChance`) |

**Drops.** Rarely a Shulker Shell (12%, 3% more per Looting level).

**Design notes**
- Committed with the Decaying City work; needs a model without the shell.

## Ender Dragon (per cluster)
_New entity on the vanilla model · Boss · **Core**_ — One per cluster. An environmental feature with consequences, not a quest.

**Look.** The vanilla Ender Dragon's model and textures on a new entity with its own AI, its own per-cluster fight controller and its domain behaviours. The vanilla dragon never spawns in this End.

**Habitat.** The Eyrie at the center of every cluster. Its domain covers all satellites plus ~2,000 End blocks beyond.

**Field notes.** The fight is vanilla-style with domain and crystal mechanics layered on. It is never required to use the Eyrie as a hub, only to light every link at once and to lift the grounding. The dragon has a job in its ecosystem. It patrols and perches, its flyovers thicken breath along its routes, and it replants Chain Posts that players have broken.

**Behaviours**
- Patrol and perch cycle over the Eyrie and its satellites.
- In a fight it lands on open ground near a fighter between its runs of attacks, often once its towers are down, and strikes back there: jaws ahead, tail behind, wings to its sides.
- Replants broken Chain Posts slowly.
- Roars when a player deploys elytra inside the domain.
- On death: domain clears, every Eyrie link unlocks in sequence, gateways do not spawn.
- Resummon: see [docs/05-the-dragon.md](../docs/05-the-dragon.md). Since 2026-09-30 the Dragon Heart on the pedestal plus crystals on the pillars is the resummon key, and the heart is not consumed; the egg is a trophy and compass.

| Input | Response |
| --- | --- |
| Dragon head worn or in offhand | Nearby Endermen ignore the player, standard range |
| Egg in offhand | Pulses faster near a live dragon |
| Egg + Eye of Ender | Draconic Compass toward the nearest live dragon |

**Drops.** Per the live-or-kill design: Dragon Heart, Dragon Head, Dragon Wings, 4–8 Dragon Scales, the Eyrie Vault opens, first-kill XP. See [docs/05-the-dragon.md](../docs/05-the-dragon.md).

**Design notes**
- Per-cluster fight controller is the riskiest engineering item; build in M3, not later.
- Boss bar scoped to players inside the domain.

## Ingestor
_Creature · Passive · **Built** 2026-12-15 (Rowen's request)_ — A Brewer grown huge on dragon's breath. It no longer brews potions; it cultivates one ingredient, endlessly.

**Habitat.** A few wild ones just outside the Roost of an old domain, where breath is thickest, in living Breath Fens, and now and then in the Chorus Grove. Or grown: a Brewer fed eight Breath Gel in a living domain or a Heart's zone swells with each one and becomes one.

**Field notes.** The Brewer's body about three times over, slow and heavy; its liquid takes the colour of what it cultivates. Too big for a lead: it stays where it grew.

| Input | Response |
| --- | --- |
| A seed (Phantom Membrane, Coral Dust, Stabilised Chorus Fruit, Chorus Fruit, Bottle of Void Tears, Shelf Crystal, and since 2026-12-19 Moth Dust, Wyrm Scale, Breath Gel, Tendril Pods, Driftberries, Vaulter Husk) | Starts a culture; another seed loses the old one |
| Time | One more of the seed a day, up to 8 |
| Empty hand | Takes the stock, leaves the seed |
| Sneak + empty hand | Pours out the stock and the seed |
| JADE hover | The culture and its stock |

**Domain fate.** Two days after its domain clears it shrinks back into an ordinary Brewer, spilling its stock and seed.

**Drops.** Its stock and seed, and 2 to 4 Breath Gel.
- Look (Rowen 2026-12-22: "maybe remove the weird clockwork"): the pressure gauge on its front is gone. A shut chorus bud grows there, throbs with every jolt and shines with what the sac holds.
- The change (2026-12-22): the Brewer's brew fills with breath light, brighter with each swell; it swallows its own bulb, whose collar becomes the Ingestor's mouth, and goes pale over the swap. Shrinking back, a flare leaves with each heave. Both have a few glinting texels (`scripts/models/brewer_glow.py`).
