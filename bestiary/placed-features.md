# Placed features

Not creatures, but things in the world with behaviour of their own. They read as part of the ecology and several of them are what the creatures orbit.

## Chain Post
_Placed feature · Inert · **Core**_ — The thing that grounds you. Breakable, and the dragon puts it back.

**Habitat.** Scattered through every active domain, densest near the Eyrie and along the dragon's routes. Absent once a domain clears.

**Field notes.** Grounding is not a field; it comes from these. When a player fall-flies below the cloud layer within range of a post, its chains animate out and drag the player down. Destroy every post in an area and you can fly there, until the dragon replants them. This gives players a middle path between "kill the dragon" and "walk", and gives the dragon a job.

**Behaviours**
- Detects fall-flying players below the cloud layer in range.
- Chain animation with a distinct downward trail; roar cue from the dragon.
- Breakable by players; regrown by the dragon on patrol.
- Fires the Grounded advancement on first drag.

| Input | Response |
| --- | --- |
| Player fall-flying in range | Chain drag to the ground |
| Broken | Local grounding lifted until replanted |
| Domain cleared | All posts go inert and crumble |

**Drops.** Nothing, or a chain-link decorative block (open).

**Design notes**
- Decision 2026-09-27: suppression comes from placed objects with a real animation, sculk-sensor-like.
- Range and density are the two balance numbers; both in config.

## Dimensional Tear
_Placed feature · Inert · **Committed**_ — A vertical slash in reality that points toward the First.

**Habitat.** Near void-tear pools and Lattice Gate portals. One within ~2,000 End blocks reliably means a First village.

**Field notes.** Faintly shows something on the other side. Does not move or react. Walking through shifts the player's coordinates slightly before correcting. The First are drawn to them.

**Behaviours**
- Static; faint view of the other side.
- Brief coordinate skip on walkthrough.
- Attracts the First and Void Motes. (Built: motes gather at tears; the First wander to them, 37p.)

| Input | Response |
| --- | --- |
| Portal frame built around a Tear | Becomes a fixed portal to a Dead Lattice pocket (consumes one half of a pair) |

_Built:_ the frame is Crying Obsidian (block tag `endoverhaul:tear_frame`) tight around the tear, corners included; the half of a pair is paid with a fresh Rift Gate used on the tear (a Tether or Broken gate belongs to a live pair and is refused).

**Drops.** None.

**Design notes**
- Cheap: a block entity with a shader-ish render and a proximity rule.

## Well Heart
_Placed feature · Conditional · **Committed**_ — The block that refills a Void Well, and defends it.

**Habitat.** The center of every First village's Void Well.

**Field notes.** The well can be emptied by direct bottling; the Heart refills it over one in-game day. It cannot be mined or kept. Attack it and it responds, and the village responds with it.

**Behaviours**
- Refills the well to full over one day.
- Cannot be mined; explosion-proof.
- Aggros or kills when attacked (decision 2026-09-27; exact response open).
- Surface cloud of First Liquid spreads around it for bottling without touching the well.

| Input | Response |
| --- | --- |
| Glass bottle on the well | Drains it completely, one bottle |
| Glass bottle on the surface cloud | Slow yield, well undisturbed |
| Offering thrown in | The First respond |
| Attacked | Retaliation |

**Drops.** None.

**Design notes**
- Open: what "aggros or kills" means concretely. Options: summons the village, a warden-like shriek, or direct damage.

## Domain Coral
_Flora · Inert · **Committed**_ — Bioluminescent growth that reads domain health at a glance.

**Habitat.** End Stone surfaces inside active domains. Denser closer to the dragon.

**Field notes.** Feeds on breath particulate. Bleaches and dies when the domain clears; regrows slowly after a resummon. It is a passive domain health and proximity indicator with no UI.

**Behaviours**
- Grows toward breath density.
- Bleaches on domain clear; regrows on resummon.

| Input | Response |
| --- | --- |
| Dragon's breath bottle applied | Cultivation |
| Phantom Membrane applied | Accelerated growth |

**Drops.** Living Coral block (decorative, glowing). Coral Dust: extends Ascent, adds a breath linger to splash potions. Bleached Dead Coral: decorative only.

**Design notes**
- Bleached coral is no longer an anchor component.
- Cultivation rate is a balance number.

## Stabilised Chorus
_Flora · Inert · **Committed**_ — Chorus that grew up in stable space, and teleports like it.

**Habitat.** Inside active domains only. Seeds taken outside grow ordinary chorus.

**Field notes.** Branches orderly, visually settled by stable reality. The stability is environmental, not heritable. Its fruit teleports you to the nearest safe surface in range, predictable and directed, a real upgrade over wild chorus.

**Behaviours**
- Symmetric branching in domains.
- Flowers grow only normal chorus outside a domain.

| Input | Response |
| --- | --- |
| Stabilised Chorus Fruit eaten | Directed teleport to nearest safe surface |
| Stabilised Chorus Fruit in brewing | Step-2 ingredient of the Spatial Anchoring branch |

**Drops.** Stabilised Chorus Fruit, Stabilised Chorus Flower.

**Design notes**
- Anchoring now needs a domain (this), a dragon (breath), the void (tears) and the First (liquid).
