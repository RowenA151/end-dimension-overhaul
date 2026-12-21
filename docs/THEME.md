# Theme bible

The standing rules for the End Overhaul's look, feel and design. Read it before you build, and check every PR
against it before review passes. Where a ticket or plan seems to break a rule here, ask before building it.
Rowen's decisions are dated so they can be traced; the fuller reasoning is in `docs/00-philosophy.md` and the
change plans. A rule changes only when Rowen changes it; update this file in the same PR when that happens.

## The feel
- **Cold, vast, lonely, old.** The End is a place to live in, cross and change. It is not a dungeon or a quest.
  It gathers a story instead of telling one (lore = the End was the First's home before the Sift).
- **Austere, not whimsical.** Mojang's Sift (2027) is pastel and crowded; the End wins by contrast. Cut cute
  ideas rather than dress them up. A "mystical" biome is epic and vanilla-feeling, never cartoonish.
- **Vanilla plus.** Everything should look like something Mojang could have shipped, built from vanilla ideas
  (crystals, vaults, leads, buckets, scutes). Keep it simple.
- **Readable consequences.** When something changes, the world shows it (coral bleaches, moss greys, chains
  crumble). No hidden state the player can't see.

## Colour
- **Abyss cyan `#3FE6D2` is the End's main new colour** (locked 2026-12-20). Keep it bright and pale-edged,
  never Warped's dark teal.
- **Pale star-gold is the accent**, used sparingly. Jade verdigris was the runner-up, not in use.
- **No red or orange.** That is the Nether's colour (Rowen: "be very careful"). Purples and End Stone
  tones stay as the base.
- Exceptions Rowen set: Inverted Shelf (Upfall) crystals are pearl `#F4F0FF` with a lilac core `#9C7BFF`,
  never cyan. Unstable chorus keeps its hot pink to near-black.

## Ground and biomes
- **Plain End Stone stays the dominant ground everywhere** (2026-12-17). New soils, moss and crust come only
  as small patches and accents, never whole-biome cover.
- **Biomes never give effects.** Only items and blocks do (a broken Upfall crystal gives Slow Falling; a
  gravity field comes from a crystal, not the biome).
- **Biomes are fixed at world gen; life is live.** A biome's look depends on the life value (living dragons'
  domains), so most biomes can sit anywhere, alive or dead, and show it. When a dragon dies its domain's
  life fades over days; it is never baked into the biome.
- **Mobs spawn in dragon domains** as well as out in the Wastes. A domain should feel like the most alive
  part of the End, not a mob-free zone.
- The Wastes biomes (End Wastes, Obsidian, Ribbons) are together most of the End; void and emptiness are
  part of the look.
- Sky layer biomes are a future update (where dragons come from). Don't build them unless Rowen asks.

## Scale and travel
- **The End is 8x the Overworld** (1 Nether : 8 Overworld : 64 End). Crossing it on foot is slow on purpose.
- It is a shortcut only through infrastructure: Rift Gates, the First's wells and the Lattice, First-sight.
  Never make plain traversal fast.
- **Choice over gates.** Nothing is locked behind a mandatory kill. Killing a dragon and leaving it alive
  both pay, in different things. Players progress through dungeons to earn the key to the dragon portal;
  a real stronghold portal still drops you straight into the fight.

## Items, blocks and mobs
- **Everything must be useful.** No new item, block or mob unless it earns its place with a real use.
  Prefer giving an existing thing a job over adding a new one. Dead-end items get cut or given a use.
- **Tooltips, never UI.** Items get a one-line tooltip saying what they do (no lore, no numbers). Nothing the
  mod adds opens a screen. The one exception is the guide book; new info pages go in `guide.json`.
- **Every number is a config value.**
- Ambient End life is computed from the world, appears when observed and is never saved. Only what players
  deliberately keep (leashed, tamed, the First) persists.
- The First are neutral to players. All roles are still called "the First"; roles show in looks and builds.
- New dungeons share one timed, repeatable system (key, timer, waves, per-player cooldown), themed per place.

## Scope and compatibility
- **New worlds only.** Old worlds are out of scope: don't build fixes for them.
- **Required:** a creative tab; JEI, REI and EMI recipe views (custom recipe types too); Jade; C2ME
  (world gen thread safe, never touches a level); Distant Horizons renders the End.
- **Committed compat:** Aileron, Quark, Curios/Accessories, Farmer's Delight, Create, ETF/EMF, Spyglass
  Improvements, Iris shader packs, Enderman Overhaul, Field Guide, Spelunkery, Dungeons and Taverns (its End
  structures stay out of our End). Compat is optional at runtime: no hard dependency.
- Never touch the Ancient City's central frame (reserved for the Sift).

## For reviewers
Check each PR for: a new item or mob with no clear use; a biome that applies an effect; whole-biome ground
cover; red/orange in new art; a new screen; a hard-coded number; world gen touching a level; code for old
worlds; a recipe missing from JEI/REI/EMI or a block missing a Jade line where it shows state.
