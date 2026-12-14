# Sphere 2 · The Corruption

Things that arrived in the End and were warped by it, or grew from the void directly. Endermen are corrupted First. Shulkers evolved once space was stable enough to have an inside.

## Chorus Crawler
_Creature · Passive · **Cut** (2026-12-14)_ — Colony creatures that live on chorus and phase between stalks. Cut for tone; kept here for the record. Large chorus trees are now worldgen-only.

**Habitat.** In and around chorus growths, in loose colonies around established plants. Present in domains and wastes.

**Field notes.** Moves between stalks by phasing: erratic flickers, an imprecise absorption of the chorus plant's dimensional adjacency. Feeds on chorus flowers. Presentation should stay cold; these are not pets even when tamed.

**Behaviours**
- Form colonies around established chorus; tend a large tree once one exists.
- Phase to nearby dropped items and return them to a tamed owner (a limited anti-void-loss mechanic).
- Fed an Ender Pearl, digs in and plants itself, sacrificing itself to grow a large chorus tree with an amethyst core.

| Input | Response |
| --- | --- |
| Chorus Fruit | Taming |
| Chorus Flower | Breeding |
| Ender Pearl fed | Self-planting: large chorus tree with amethyst core; clusters grow and are harvestable like a geode |
| Chorus Fruit on a Stick | Commands a tamed Crawler to climb and harvest a nearby tree |

**Drops.** Chorus Fruit, Chorus Flower, Ender Pearl (the pearl that would have rooted it).

**Design notes**
- Amethyst-adjacent colouring; model pending. Colony size and spacing rules undefined.
- Open: are large trees worldgen-seeded or player-made only?
- Deferred; a renewable amethyst loop is nice, not necessary.

## Void Drifter
_Creature · Passive · **Core**_ — The End's fish. The large one is how a grounded player crosses the void.

**Habitat.** The void-tear ocean below every island, densest in the Void Kelp Forest and around large surface pools. Present inside domains as well as the Wastes.

**Field notes.** Partially transparent; the void is visible inside them. They drift rather than swim, adjusting direction slowly. Void tears are their medium the way water is a fish's. The large variant is the load-bearing creature of the first playable: with the void ocean everywhere, a ridden Drifter is a boat that works inside domains and across the Wastes, and it is the non-elytra answer to being grounded.

**Behaviours**
- Drift on void currents; natural lanes between islands.
- Large variant carries a player (and anything leashed) through void tears without triggering Overworld transport.
- Small variant is edible by frogs (Void Froglight).

| Input | Response |
| --- | --- |
| Bucket of Void Tears | Catches a small one, like a fish bucket |
| Chorus Fruit | Breeding |
| Chorus Fruit on a Stick | Steers a ridden large Drifter (strider logic) |
| Player mounts a large one | Void-tear transit with no Overworld transport |

**Drops.** None. Frog eats a small Drifter: Void Froglight. (The Void Shard was cut on 2026-12-14.)

**Design notes**
- Build before any other creature; it is rung 1 of the accessibility ladder.
- Reuses vanilla strider and fish-bucket behaviour almost entirely.
- Presentation: wrong to look at, not cute.

## The Peeled
_Vanilla variant (Enderman) · Conditional · **Deferred**_ — An Enderman far from every anchor, unwinding back toward something older.

**Look.** Vanilla Enderman model, slightly shorter, desaturated texture; occasional stretch-phase glimpse instead of a full teleport.

**Habitat.** Deep wastes only, far from both domains and First villages. Always alone.

**Field notes.** Non-hostile unless provoked. Occasionally shows a stretch-phase flicker rather than a teleport, as if remembering how it used to move. It is the only renewable source of a well supercharge.

**Behaviours**
- Wanders alone; no eye-contact aggression.
- Standard Enderman combat if provoked.
- Brought alive to a Void Well: the First gather, it steps into the well, the well supercharges.

| Input | Response |
| --- | --- |
| Led (leashed) to a First village Void Well | Well supercharge or a unique drop |
| Provocation | Standard Enderman combat |

**Drops.** Higher XP than a standard Enderman; Echo Shard (small chance); Sculk Sensor.

**Design notes**
- Needs leash-through-portal behaviour to be practical.
- Deferred; villages first.

## Aberrant Enderman
_Vanilla variant (Enderman) · Hostile · **Committed**_ — What a First becomes when a domain closes over it.

**Look.** Vanilla Enderman model with a distinct texture so other players can tell the story; otherwise identical behaviour.

**Habitat.** Only where a First was caught inside a resummoned domain, or lost its well at a domain edge.

**Field notes.** The form compresses, stretch-phase collapses into ordinary teleportation, and what stands up is an Enderman with no memory of being First. Other First mourn it, then hunt it.

**Behaviours**
- Standard Enderman behaviour toward players.
- Hunted by the First; the only entity they attack.

| Input | Response |
| --- | --- |
| Approached by the First | They gather in silence, then attack it |

**Drops.** Standard Enderman drops.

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
