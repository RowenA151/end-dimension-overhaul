# Overworld

Entities that belong to the End's reach into the Overworld: the stronghold clusters and what guards them.

## Threshold Keeper
_Creature · Hostile · **Core**_ — The satellite miniboss. A stronghold construct that holds the trial key.

**Habitat.** The final chamber of every satellite structure in a stronghold cluster. One per structure; does not respawn.

**Field notes.** The original design doc names a miniboss but never designs it. A construct the stronghold builders left to guard their survey, end stone and chains animated by a single Eye of Ender set in its head. It is Overworld-built with End material, which is exactly what a satellite structure is. It should feel like a trial-chamber fight, not a dragon: predictable, learnable, beatable in diamond gear.

**Behaviours**
- Slow, heavy melee; chain sweep with telegraph.
- Chain-drag pull toward itself at range (a preview of domain grounding).
- Vulnerable window after the sweep.
- Sinks into the floor when defeated; the Eye drops as the key.

| Input | Response |
| --- | --- |
| Defeated | Trial Key for the dragon-motif vault |

**Drops.** Trial Key (guaranteed: the Eye in its head becomes the key), chains and End Stone. (An Eye of Ender drop and an Eye-thrown stagger were in the first design and never built; taken out of the doc 2026-12-19.)

**Design notes**
- Accepted 2026-12-14.
- Reuses the Chain Post animation rig for its sweep.
