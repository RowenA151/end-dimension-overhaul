# End Dimension Overhaul

A planned Minecraft Java Edition mod that rebuilds the End as a dimension to live in, navigate and reshape, and turns it into the game's long-range travel layer. **Target platform: NeoForge 1.21.1.**

> **Status: design final (2026-12-14); M0, M1 and M2 (the travel release) in code** (see [Building and testing](#building-and-testing)). Mod id `endoverhaul`, NeoForge 21.1.251 or later, Java 21. Every open question is resolved; see [docs/18-resolved-questions.md](docs/18-resolved-questions.md).
>
> **The full plan:** [docs/FULL-PLAN.md](docs/FULL-PLAN.md) is the complete design, unabridged, in one file (design doc v2 of 2026-10-01 plus the final decisions of 2026-12-14). The files below carry the same complete text split by feature area, not summaries. The [Bestiary](bestiary/README.md) and the [September review](history/design-review-2026-09-27-full.md) are in full too.

## Download

Get the newest zip from the [Releases page](https://github.com/RowenA151/end-dimension-overhaul/releases/latest).

## Building and testing

- `./gradlew build` builds `build/libs/endoverhaul-<version>.jar` and runs the unit tests.
- `./gradlew runGameTestServer` runs the in-game tests on a headless server.
- `./gradlew runSmokeTest [-PsmokeSeed=N]` generates a fresh normal world (default seed 20261214) and checks the End, strongholds and ruins; `scripts/smoke-seeds.sh` runs it on the seven seeds CI uses.
- `./gradlew runClient` / `runServer` to play. Use a **new world**: the End is replaced at world creation.

What M0 + M1 give you in game: the vanilla End, dragon fight and ring strongholds are gone. Strongholds sit at cluster
centers; Eyes of Ender lead to the nearest **Threshold Ruin** (beat the Threshold Keeper, use its Trial Key on the vault
for the **Cluster Chart**, add two Eyes to the 2×2 frame). End frames are positional (×8 in, ÷8 back) and land you in the
satellite island's arrival room. Below the islands is an ocean of **void tears** that drops you back in the Overworld at
End ÷ 8; bottle it to brew the **Potion of Dimensional Phase**.

What M2 adds: **Rift Gates**, a player-built pair of blocks. Place both halves, throw an Ender Pearl at one and
you step out at the other, with any mob on your lead. The first gate comes from a satellite's vault,
the main stronghold's portal room, or a costly recipe (Nether Star, Lodestones, Shulker Shells, Crying Obsidian). Mining
a half gives its **Tether**; every move after the first wears it (cracks at the sixth, a **Broken Rift Gate** at the
seventh) and an **XP Altar**, crafted (it no longer generates in the world), repairs it with nearby sculk. Sneak-use recalls
your other half to you. A **Tuning Fork** with a material in the off hand tunes a pair (diamond: Overworld, ancient debris:
the Nether, ender eye: the End). Every satellite arrival room holds a chained half pre-paired with one on the Eyrie's ring;
a Trial Key lights both.

Admin commands (op): `/endoverhaul where`, `/endoverhaul lattice dump [radius]`, `/endoverhaul tp <i> <j> [satellite] [overworld]`,
`/endoverhaul domain set <i> <j> <active|slain|abandoned>`. Every number lives in `config/endoverhaul-startup.toml`.
When a different build of the mod starts, it moves the old config file to `config/endoverhaul-old/<date>/` and writes fresh
defaults, so old numbers never linger (the log says so). To keep your own config across updates, put an empty file named
`endoverhaul-keep-config.txt` in `config/`.

## The pitch

The End becomes eight times the Overworld's scale, organised into regional clusters: a dragon's island (the **Eyrie**) ringed by satellite islands inside the dragon's **domain**, with vast **Wastes** between clusters. Each cluster mirrors a star-shaped group of Overworld strongholds at one eighth the spacing.

Two travel networks sit on top. The **portal network** is player-built: paired physical portals you find, carry, place, break and repair. The **Lattice** is ancient: a transit dimension a Sealed First Liquid opens, where a player crosses hundreds of thousands of blocks in seconds.

The dragon is not the point. Leaving it alive pays out services (XP, scales, breath, intact cities). Killing it pays out objects (heart, head, wings, hoard) and lights every link on its island, at the cost of watching its domain die around you.

## Goals

- Make the End a core part of the game, not a one-time boss arena.
- Make it more accessible, but not too accessible, and more useful.
- Give vanilla a long-range travel system that isn't an elytra, a waystone or a teleporter.

## Fixed foundations (not up for debate)

- **The End is 8× the Overworld** (64× the Nether). Everything derives from this.
- Dragon islands are ~4,000 Overworld blocks apart, so ~32,000 End blocks (6,000 / 48,000 is a config alternative only).
- **A vault key lights one Eyrie portal; the dragon kill lights all of them.**
- The End only speeds up travel through the portal network (one-time setup) or the Lattice plus the Potion of Spatial Anchoring (one-time fast trip), never by walking.

## Design docs

Each file is the full text of that section of the design doc. Prefer one file? Read [FULL-PLAN.md](docs/FULL-PLAN.md).

| # | Area | What's in it |
| --- | --- | --- |
| 00 | [Design philosophy](docs/00-philosophy.md) | The principles every system answers to: choice over gates, No-GUI, vanilla plus, ethereal ecology |
| 01 | [Overview and a first session](docs/01-overview-and-first-session.md) | The whole mod in two paragraphs, then a first playthrough |
| 02 | [Scale and geometry](docs/02-scale-and-geometry.md) | 8× scaling, the seeded cluster lattice, the number table |
| 03 | [Stronghold clusters and entry](docs/03-stronghold-clusters-and-entry.md) | Overworld clusters, satellite structures, Threshold Keeper, End frames, arrival rooms |
| 04 | [Dragon domains](docs/04-dragon-domains.md) | Domain registry, cloud boundary, Chain Posts and grounding, breath, the Roost, Endermen |
| 05 | [The dragon](docs/05-the-dragon.md) | Custom per-cluster dragon and fight, live-or-kill rewards, the Destabilised effect, resummoning with the Heart |
| 06 | [Portal network](docs/06-portal-network.md) | Homing Tether, pearl travel, tuning, degradation, supply, permanence, the sky map |
| 07 | [The First and the Lattice](docs/07-the-first-and-the-lattice.md) | Wells, offerings, the arrival court, the Lattice, Dead Lattice |
| 08 | [Void, death and respawn](docs/08-void-death-respawn.md) | Void tears ocean, death rules, the End Respawn Anchor |
| 09 | [Potions](docs/09-potions.md) | Dimensional Phase, Spatial Anchoring, Ascent; charge modifiers |
| 10 | [End Cities, loot and storage](docs/10-end-cities-loot-storage.md) | No-GUI rule, Domain vs Decaying cities, Void Enchantments, Ender Relay and Bundle |
| 11 | [Biomes](docs/11-biomes.md) | Distance-from-domain biome rule and the biome list |
| 12 | [Ecology](docs/12-ecology.md) | The three spheres, the ethereal rule, the full roster with status |
| 13 | [Lore](docs/13-lore.md) | The canon: one rule, what happened, what each layer shows, and how vanilla's loose ends are explained |
| 14 | [Naming and compatibility](docs/14-naming-and-compatibility.md) | Working vs recommended names; mod compatibility notes |
| 15 | [Build order](docs/15-build-order.md) | 37 increments in milestones M0–M6 |
| 16 | [Sound and music](docs/16-sound.md) | Zone ambience, signature sounds, mixing rules |
| 17 | [The Sift](docs/17-the-sift.md) | How the plan uses Mojang's 2027 dimension |
| 18 | [Resolved questions](docs/18-resolved-questions.md) | Every former open question and its final answer |
| 19 | [The maybes, reworked](docs/19-maybes-reworked.md) | Rowen's 2026-12-15 verdicts: tempering cut, the Vaulter, Pinstone, the Custodian and the Onlooker redesigned, First-sight parked for more design |
| 20 | [Open questions settled, Dec 18](docs/20-open-questions-dec18.md) | Young dragons with small domains, First-sight as the First's spyglass gift (Starsight folded in), End Crystal fuel, Ribbon edges, the Breath Fen, dragon age variants |
| 23 | [Who made the dungeons](docs/23-dungeon-makers.md) | Who made each dungeon, what for, what happened to it and who lives there now, and how its rooms show it |

## Bestiary

[bestiary/](bestiary/README.md) has one entry per entity (behaviours, interactions, drops, design notes), grouped by sphere: [Origin](bestiary/sphere-1-origin.md), [Corruption](bestiary/sphere-2-corruption.md), [Dragon Domain](bestiary/sphere-3-domain.md), [Overworld](bestiary/overworld.md) and [Placed features](bestiary/placed-features.md).

## History

- [Decision log](history/decision-log.md): what Rowen settled in the September 2026 review, the 2026-09-30 live-or-kill dragon design, and the final decisions of 2026-12-14 with their reasons.
- [Full design review, 2026-09-27](history/design-review-2026-09-27-full.md): archived. Where it disagrees with `docs/`, the docs win.

## Status vocabulary

**Accepted / Core** is in the design and needed for the first playable build. **Committed** is designed and scheduled later. **Deferred** is designed but pushed past 1.0. **Cut** was dropped and is kept in the bestiary for the record. Nothing is open.

## Milestones at a glance

M0 Foundation (lattice, registry, scaling, void tears, Phase potion, End frames) → M1 Clusters and entry → M2 Rift Gates → M3 Dragons, domains and the sky → M4 Cities and loot → M5 The First → M6 Ecology and biomes. M0–M2 are playable with no dragon and ship together as the travel release. Details in [Build order](docs/15-build-order.md).
