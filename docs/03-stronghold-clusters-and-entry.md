# Overworld stronghold clusters and End entry

_Part of the [End Dimension Overhaul design](../README.md). Source: consolidated design doc v2, 2026-10-01._

Vanilla ring-based stronghold generation is replaced by a custom structure placement that reads the cluster lattice. Each cluster in the Overworld is one main stronghold at the center and 3–11 satellite structures 250–750 blocks out in a star or hex pattern with noise displacement. The placement implements nearest-structure lookup, so Eyes of Ender and /locate keep working; Eyes fly to the nearest satellite, which makes the safer path the one players find first and the Cluster Chart the way they find the main stronghold.

| Structure | Count per cluster | What it is | Where its portal goes |
| --- | --- | --- | --- |
| Main stronghold | 1 | Full vanilla-style stronghold, with a loose player-owned portal pair in the portal room | Directly onto the Eyrie, inside the dragon's domain. High risk, for players who know what they are doing |
| Satellite structure | 3–11 (most often 5–7) | Smaller, modular, trial-chamber style with an End aesthetic; a miniboss (the Threshold Keeper), a dragon-motif vault, a 2×2 frame | A quiet arrival room on the matching satellite island |

## Inside a satellite

The Threshold Keeper is a construct the stronghold builders left to guard their survey: end stone and chains animated by a single Eye of Ender. Slow heavy melee, a telegraphed chain sweep, a chain pull at range that previews domain grounding, and a vulnerable window after the sweep. It drops the Trial Key. The vault behind the dragon-motif door takes the key and ejects the Cluster Chart, a 32:1 physical map of the cluster showing the Eyrie and every satellite at accurate relative positions. The 2×2 End frame takes a minimum of two Eyes and a maximum of four, always vanilla Eyes of Ender. End Remastered is not supported, because it replaces the same stronghold and eye loop.

The Keeper's fight (decided 2026-12-14) has three phases.

- **Waking.** It stands dormant at its post until a player comes within 8 blocks or strikes it. The waking blow glances off. It rises for two seconds, invulnerable, and only then shows its boss bar, to players in the hall.
- **Guard.** Slow heavy melee, the chain pull at range, and the telegraphed sweep, after which the Eye is exposed.
- **Unbound (below 60%).** It sheds its chains. The sweep comes twice, the second quicker, before the opening. It gains the Chain Slam: a ring marks the floor, then everyone standing inside is hurt and thrown up. Jump or step out.
- **Bared Eye (below 25%).** It moves faster and its openings last half again as long. It gains the Eye's Glare: a line of light grows toward a target at range and burns them only if they are still in sight when it lands. The hall's 2×2 pillars are the cover.

Arrows and other projectiles do half damage unless the Eye is exposed, so the fight is fought in the hall. If its target leaves the hall or no one fights it for ten seconds, it walks home and heals to the top of its current phase; phases never reset. Every number is a config value.

## End frames

End portal frames are positional and two-way, like Nether portals. The Overworld frame lands you at 8 × its position, and the return frame in the arrival room brings you back. Frames cannot be crafted or moved, so every entry point was placed by the lattice. If the target chunk is void, vanilla's obsidian-platform logic is reused.

The arrival room on a satellite island holds the return frame, the island's own portal half (chained until keyed), a broken frame as a visual hint that portals can be moved, and no hostile mobs. The satellite's portal half is pre-paired with a chained half on the Eyrie; using the Trial Key on it lights that one link, so a player who clears a satellite can reach the Eyrie without the dragon dying, and every satellite keyed is one more spoke of the hub. The dragon's death lights every remaining link at once.

The ruins also teach, without words. Wall murals (painting-sized carved panels) show a pearl thrown through a frame, a frame struck with a fork beside a diamond, debris and an eye, and a chain dragging a winged figure down. Every mod item has a one-line tooltip saying what it does. Advancements name experiences ("Grounded", "The Air Clears"). Nothing explains the lore.

No player is forced into the arena on first entry. Nobody arrives with elytra, so first arrival is grounded by circumstance; the Chain Posts matter on the return trip and in every cluster after the first.
