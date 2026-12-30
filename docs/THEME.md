# Theme bible

The standing rules for the End Overhaul's look, feel and design. Read it before you build, and check every PR
against it before review passes. Where a ticket or plan seems to break a rule here, ask before building it.
Rowen's decisions are dated so they can be traced; the fuller reasoning is in `docs/00-philosophy.md` and the
change plans. A rule changes only when Rowen changes it; update this file in the same PR when that happens.

## The feel
- **Cold, vast, lonely, old.** The End is a place to live in, cross and change. It is not a dungeon or a quest.
  It gathers a story instead of telling one (lore = the End was the First's home before the Sift).
  History (Rowen, 2026-12-22): the End was once like the vanilla End; then the dragons' whole dimension merged into it from
  above, bringing the creatures and the stability. Endermen and the End City mobs are the First, regressed and enslaved by the
  dragons. The deep layer's sculk is the First who sank with the oldest islands. Full version: docs/13-lore.md.
- **Austere, not whimsical.** Mojang's Sift (2027) is pastel and crowded; the End wins by contrast. Cut cute
  ideas rather than dress them up. A "mystical" biome is epic and vanilla-feeling, never cartoonish.
- **Vanilla plus.** Everything should look like something Mojang could have shipped, built from vanilla ideas
  (crystals, vaults, leads, buckets, scutes). Keep it simple.
- **No villages, houses or streets in the End** (Rowen 2026-12-22). The First live round a bare Void Well among
  cairns, ruins and worn stone: "they live there but it cannot sustain them". Never build them houses, house shells,
  streets, street or door lamps, or crop plots at world gen. Ruined fragments and cairns are fine. End Cities are
  vanilla's and stay. Player-facing text says "well", never "village".
- **Readable consequences.** When something changes, the world shows it (coral bleaches, moss greys, chains
  crumble). No hidden state the player can't see.

## Colour
- **Abyss cyan `#3FE6D2` is the End's main new colour** (locked 2026-12-20). Keep it bright and pale-edged,
  never Warped's dark teal.
- **Pale star-gold is the accent**, used sparingly. Jade verdigris was the runner-up, not in use.
- **The game looks like its videos** (Rowen 2026-12-22: "look as good and can play as good as these do in the videos").
  Open land is pale and lit from one side, the south-east; the air thickens to teal with distance, and the sky stays dark
  overhead. Caves and the deep layer keep their dark. It is all `client/EndLight` and `look.light`: no light levels change. A dragon's shadow falls
  away from that light (`client/DragonShade`, `look.dragonShade`).
- **Keep red and orange out of new art.** They are the Nether's colours (Rowen: "be very careful"); ask before
  using any warm red or orange. Existing warm touches (Ember Fall, crying obsidian, scorched ground) stay.
  Purples and End Stone tones stay as the base.
  End structures use the First's Urn (`endoverhaul:first_urn`), never vanilla's orange Decorated Pot.
- **No random breath on the ground** (Rowen 2026-12-22). Breath patches come only from a dragon's attacks and the
  breath storm after its death, never as ambient decoration in a domain.
- Exceptions: Inverted Shelf (Upfall) crystals are white-pink, never cyan (Rowen 2026-12-21; built as pearl
  `#F4F0FF` with a lilac core `#9C7BFF`). Unstable chorus keeps its existing hot pink to near-black.

## Ground and biomes
- **Plain End Stone stays the dominant ground everywhere** (2026-12-17). New soils, moss and crust come only
  as small patches and accents, never whole-biome cover. The one exception is sculk in the deep layer's Hushed
  Shoals (Rowen 2026-12-22: "parts of the underground dark biomes where there's more skulk used"): it covers
  about 60% of the dark rock there, below the islands and out of sight of the End Stone.
- **No Overworld kelp in the End** (Rowen 2026-12-22: "no overworld kelp in those end biomes"), nor its other water plants
  (seagrass, sea pickles). What grows there is the End's own: Void Tendrils, Abyss Moss, Driftvines, Domain Coral.
- **Biomes never give effects.** Effects come from items, blocks or a domain's live state (Destabilised,
  Chain Post grounding), never from which biome a spot is. Gravity changes are bounded fields round a block
  (Drift, Shelf or Upfall crystals), never biome-wide.
- **What a place does comes from the things in it** (Rowen 2026-12-23: "making the effects less based on the biome and more based on
  the things in the biome results in the player having more active choice"). Breath, drafts, gravity, light, mist, drifting motes and the
  like need a source a player can mine, move and use elsewhere; take the source away and the effect stops, set it down somewhere else
  and it starts there. Say in the tooltip or guide what the source is. Left to the biome: fog and sky colour, music, background sound, a faint
  fleck in the air, and which creatures spawn. A domain's effects are its dragon's, not its biome's. Sources must be cheap: a scheduled tick or a look at the blocks near the player
  (`client/BlockAir`: add a kind there, don't write another search), never a tick for every block.
- **Biomes are fixed at world gen; life is live.** Biomes are placed by noise and placement rules
  (docs/11), and most can turn up inside or outside a domain. World gen reads only the seeded nests, never
  live domain state. How alive a place looks comes at runtime from the life value (`Domains.life`); after a
  kill it fades over `life.fadeDays` and is never baked into blocks or biomes. Exceptions: the Void Kelp
  Forest is always alive, and the Crystal Shelf ignores dragons.
- **Mobs spawn in dragon domains** as well as out in the Wastes. A domain should feel like the most alive
  part of the End, not a mob-free zone.
- The Wastes biomes (End Wastes, Obsidian, Ribbons) together cover about 40-50% of the End (Rowen
  2026-12-20). Void and emptiness are part of the look.
- Sky layer biomes (where dragons come from) are built, at Rowen's ask (2026-12-20): see `docs/22-sky-layer.md`. Same palette, same rules; the sky's chain lets a player go at their first dragon kill,
  or while they wear a Dragonwing Elytra (Rowen 2026-12-22): the kill is the easiest way, never the only one. Everyone still in the fight when it dies has the kill (built that way, not Rowen's ruling).

## Everything built was built by someone
Rowen, 2026-12-23: "these are dungeons for a player with vaults. But these are not dungeons for the things that made and or lived in them ...
These aren't just boxes to kill creatures. Something at some point in time must have made these and or still inhabits these." This holds for every structure, not only dungeons.
- **Settle four things first**, from docs/13: who made it, what for, what happened, who is there now. Write them down (dungeons: docs/23) before building.
- **The plan follows the use.** Rooms are the rooms its makers needed, in the order they needed them. A room whose only reason is a fight or a chest gets a reason or goes.
- **The fight happens in the place, not the other way round.** The chamber is where the work was done, its creatures are who lives there now, and cover is what the makers left standing.
- **Wear has a cause** (a drained tank leaves a line, a nest leaves webs), and whoever lives there has changed the place to suit itself.
- **Show it, never tell it.** No sign, tooltip or guide page explains it. This is no way round "no villages": nothing in the End is a house or a street, and work rooms, stores, tombs and dens do the telling.

## Scale and travel
- **The End is 8x the Overworld** (1 Nether : 8 Overworld : 64 End). Crossing it on foot is slow on purpose.
- It is a shortcut only through infrastructure (Rift Gates, the First's wells and the Lattice, First-sight)
  or the Potion of Spatial Anchoring's one-time trip. Never make plain traversal fast.
- **Teleports go only where you have been** (Rowen, 2026-12-30: the End felt like "being spoonfed dungeons"). The first trip to a place
  is made on foot, on the wing or in the saddle; after it, gates, wells and the First-sight glass save you the way. A dungeon's gate sleeps until somebody
  wakes it from its far end. Two exceptions: the Sealed First Liquid, the one rare leap to a well you have never seen, and the Eyrie's own links.
  Nothing new may carry a player to a place nobody has found. Large places stand about half as thick as before 2026-12-30: don't add to them lightly.
- **A Lattice ride shows only the sky** (Rowen 2026-12-25): first person, no HUD but the one jump line, no inventory or other menus (Esc stays), and hands
  that place, use and drop nothing. Anything new drawn over the game must stay out of it.
- **Travel is chosen, never taken over** (Rowen 2026-12-22). Using a landmark adds a place you can pick; it never redirects your
  next trip by itself. Only an aim the player takes on purpose (a First-sight scan) sets a target.
- **Choice over gates.** Nothing is locked behind a mandatory kill. Killing a dragon and leaving it alive
  both pay, in different things. The arrival room's dragon portal stays locked until the player
  brings a key from an offshoot dungeon, and it must be clear which portal is which; a real stronghold portal
  still drops you straight into the fight.

## Items, blocks and mobs
- **Everything must be useful.** No new item, block or mob unless it earns its place with a real use.
  Prefer giving an existing thing a job over adding a new one. Dead-end items get cut or given a use.
- **Gear gets new abilities, not new tiers** (Rowen, 2026-12-23). No new weapon or armor sets, nothing above vanilla's
  best, no enchanted books of our own. What the End gives gear is an enhancement: a material a creature charged, put on any
  gear at a smithing table without a template (docs/24). Every kind of
  gear has a design of its own that each one fills with its material, drawn to read on a flat 16-pixel item (Rowen, 2026-12-24:
  one small lump for all was "extremely lazy"), and fine: an inlay, not a crust (Rowen, 2026-12-25: "significantly too thick").
  Nothing charged is found in loot. On armor the metal stays most of what is seen, and with a trim a band of the
  material still tells which enhancement it is (Rowen, 2026-12-24). Players read "enhancement", never "upgrade".
- **Tooltips, never UI.** Items get a one-line tooltip saying what they do (no lore, no numbers), 60 characters at most; a Jade line 42 (Rowen, 2026-12-24: they ran off the page; `LangKeysTest`). Nothing the
  mod adds or generates opens a screen (players may still place vanilla screen blocks). The one exception is the guide book; new info pages go in `guide.json`.
- **No books with text but the guide** (Rowen 2026-12-28: "No books in the mod that have text aside from the guide book"). No written book,
  journal, letter or note as an item, in loot, on a lectern or in a creature's hands. Blank books are fine. What a player needs to know goes in the guide or a
  tooltip; what the builders were is shown by what they left.
- **Anything can be broken, not everything can be taken** (Rowen 2026-12-22: "anything can be broken just not
  everthing taken"). Every block mines in survival. Special ones (vaults, Trial Cores, altars, frames, found Relays)
  take as long as vanilla's vault (`registry/Sturdy`) and drop nothing. Only portal films, which are no blocks,
  stay out of reach.
- **What a creature drops is its own** (Rowen 2026-12-23). One with real flesh drops an End meat, shared by its kin (Voidfish, Skyfin, Shellmeat,
  Knucklebone Claw, Grazer Flank, Drifter Fillet), never a vanilla animal's; fish and many fliers sometimes drop Bone Meal; hollow or esoteric ones drop no meat.
  Plain meat only feeds; each family's dish also has an effect.
- **Every number is a config value.**
- **Every creature has its own sounds** (Rowen 2026-12-22): idle, step, hurt, death and each special move, with
  subtitles, never a vanilla creature's sound however re-pitched. Recipes live in `scripts/mob-sounds.py`.
- **So do blocks, biomes and weather** (2026-12-22): no block, bed or storm of the mod plays a vanilla sound. Made from CC0
  recordings by `scripts/block-sounds.py` and `scripts/world-sounds.py`; nothing loud outside the Roost and the fight.
- **Music is lonely first** (Rowen 2026-12-22): every biome has its own pieces, loosely picked, some of them nearly empty.
  A new biome needs a mood in `scripts/music/tracks.py`. Recorded CC0 instruments, never bare synths.
- **Every creature is alive to what is round it** (Rowen 2026-12-22: "ALIVE ALIVE ALIVE"): its own kind, its hunters, noise,
  the player and a dragon overhead. A new creature gets a line in `alive/Nature` (or its own equal). Animal behaviour
  only: no cartoon gestures. They also show themselves to a player for its own sake (Rowen, 2026-12-24: "custom things they do when they see
  players. Just for flair"): every creature has two or more acts of its own (`alive/antic`), big enough to read at six
  blocks, from what it is, never the same as another's. An act gives nothing and hinders nobody.
- **Left alone they do their own thing** (Rowen, 2026-12-25: "just messing around ... although, don't take it too far"): each has pastimes
  of its own with what its biome holds (`alive/antic/Pastimes`), one at an edge if it walks, and something it does with its own kind. Animals, not actors.
- **Bodies follow the ground** (Rowen, 2026-12-25: over an edge it should "bend its body down like it was going to crawl down"): a new walker gets a row in `client/GroundRig`.
- **Creatures of different kinds deal with each other** (Rowen 2026-12-22): a row a pair in `alive/Encounters`. The less
  likely two are to meet, the more unusual what they do.
- **No more new mobs; make the ones there are worth having** (Rowen 2026-12-22: "stop trying to add more mobs"). The three bosses you call yourself are the exception (Rowen 2026-12-25, docs/25): one for each layer, none like another, and each leaves something useful to anybody. Each should be of some use in
  its own biome, not "so ridiculously niche that most are useless", and worth taking somewhere else for what it does there (`mobUses`, docs/12).
  Keep it mostly within what vanilla would do.
- **Bodies are styled like Minecraft; the detail goes into the movement** (Rowen 2026-12-22: "The models got too detailed", "Styled like
  Minecraft but better animations"). A creature is a few clear, blocky shapes that read at a glance, however big it is: about as many
  parts as it had before PR 639 (some 50 to 170). Add a part only where it moves, never as surface dressing; painted pixels do that. This replaces "the
  bigger the mob the more detail" for bodies. (The dragons and Wyrms keep their bodies for now.) Fresh Animations is the bar for motion: weight,
  follow-through, parts moving in their own time, small idles, and no change of pose that snaps (`anim/motion` plays the dragons;
  `scripts/models/dragon_stage.py` writes their clips).
- **An attack's effects belong to the creature** (Rowen 2026-12-22: "effects should appear as if they are part of the
  mobs ability rather than some drawn attack breaking the like immersion"). Never draw a circle, ring, disc, lane, arrow or
  aiming line to show where a blow will land: warnings are never drawn. The warning is what the creature does or causes: its pose and wind-up, glow gathering in its
  body, breath, spit or sparks coming off it, air and dust dragged toward it, ground that shakes, lifts or cracks,
  and its sound. The fight must stay readable and fair with that alone: if you can't tell what is coming, make the wind-up
  bigger, longer or louder. Colours still say what it is: cyan is breath, gold is a chain.
  **But when the attack is a beam, a chain or a wave, it is shown as one**, whole and unbroken, from the moment it fires until it ends
  (Rowen 2026-12-28: "I meant remove like drawn indicator effects. The beam is the attac"). It runs from the body that sends it to what it
  hits, and nothing of it is seen before it fires.
  This holds inside dungeons too: a creature's blow gets no floor mark. A trap that is part of the room (a blink well, a beam's vent)
  may keep a glow of its own on the block that makes it.
- Ambient End life is computed from the world, appears when observed and is never saved. Only what players
  deliberately keep (leashed, tamed, named, fed, living in a nest they set down; the First) persists. The exceptions: an Onlooker
  that has gathered XP (Rowen, 2026-12-28) stays until that XP is out of it, so nobody's XP vanishes with it; a creature charging somebody's
  material stays till it gives it back, and the Shellless Shulker a Shulker sheds into stays, as Shulkers do (Rowen, 2026-12-29).
- **What has a nest comes back to it, until a player destroys it** (Rowen 2026-12-23: "continue to respawn when their nest", "but give players
  the ability to destroy that"). A wild nest makes up for its dead slowly, about one creature an in-game day; break it and that ends for good.
  A nest a player set down is a beehive: it keeps who lives there and never refills for free (`nest/Nests.KEPT`).
  The great ones (Ragwing, Veilwing, Elder Wyrm) come back by the **Brood Heart** in their nest (`home/`): nothing big appears
  at random. The heart's light and beat say whether its owner lives and how soon the next one comes; no GUI does.
- **What could have young, has young** (Rowen, 2026-12-25). A new living creature gets a baby and a way to breed it, as a state of the same creature
  (`family/`), never as another creature. The made, the dead and the possessed have none, and the First are never young. A dragon's young is raised at
  its Brood Heart, never bred between two dragons.
- **Creatures do not eat a biome away** (Rowen, 2026-12-23, of the Onlookers and sculk): what one feeds on stays or grows back; feeding never thins the ground.
- The First are neutral to players. All roles are still called "the First"; roles show in looks, builds and what they do with their day.
- **The First follow one rule: give to the well, get something back** (Rowen, 2026-12-28: "a bit more similar to a piglin/villager which is good").
  Everything goes in by throwing it into the well, what the Wellkeeper asks for too. What a thing pays is always at the same odds: no time of day, music, mood, carried item, standing or
  role shifts them. What pays nothing floats back. Standing changes only how they greet you; any of them does what one of them does for a player.
- All dungeons share one timed, repeatable system (key, timer, waves, per-player cooldown), themed per place.
- Dungeons are few and far apart, and the first visit is a journey (Rowen, 2026-12-30: "spoonfed ... dungeons at a very high pace"). One dungeon
  gate per arrival room, with a stone road to walk; about half as many cities, Relays and free-standing dungeons; one pays again after four hours.
  A new large place takes the room of another, it does not come on top.

## Scope and compatibility
- **New worlds only.** Old worlds are out of scope: don't build fixes for them.
- **Required:** a creative tab; JEI, REI and EMI recipe views (custom recipe types too); Jade; must work
  with C2ME (world gen thread safe, never touches a level; optional dependency); Distant Horizons renders
  the End.
- **Committed compat:** Aileron, Quark, Curios/Accessories, Farmer's Delight, Create, ETF/EMF, Spyglass
  Improvements, Iris shader packs, Enderman Overhaul, Alex's Mobs, Field Guide, Spelunkery, Metal Bundles, Dungeons and Taverns
  and its standalone overhauls (its End structures stay out of our End, its stronghold stands in as our main one), Sparse Structures, YUNG's Better Strongholds, Map Atlases and Antique Atlas (each kind of portal has its own icon; a new
  kind of portal or End biome needs its art in `scripts/map-icons.py`), the better and extra crafting table, furnace and anvil
  mods (Rowen 2026-12-23; which ones: docs/14, "Crafting tables, furnaces and anvils"). Compat is optional at runtime; GeckoLib is the only required
  library. End Remastered is supported too (Rowen 2026-12-23): our 2x2 frame then takes that mod's eyes, never Eyes of Ender. Nullscape is not supported.
- Never touch the Ancient City's central frame (reserved for the Sift).
- Names are final (docs/14); keep "Rift Gate". Don't use "First" as a modifier in compounds: name the
  First's things after what they are.

## The journey (a guideline, not a gate)
Rowen, 2026-12-21: the mod should read as one journey rather than a pile of systems. Use this as a
general guideline when designing, polishing and reviewing. Don't build hard locks around it.
- **Surface first.** Islands, domains, the First and their wells, dungeons, then the dragon.
- **The deep layer opens through exploration.** Players find their way down through natural entry points:
  caves and Deep Breaches, the Inverted Shelf, vines, creatures, and jumping. Each way in should feel
  earned and be hinted at from above. The deep layer does NOT unlock the sky.
- **The sky is the finale.** The dragon's chain holds players down, so they can't elytra up to the sky early.
- **A dragon never has to be killed** (Rowen, 2026-12-28: "part of the goal was to make them a creature you don't have to kill. Killing
  them though IS the easiest way to get to the sky"). Its death breaks the chain, and that is the easiest way up, not the only one: a Dragonwing
  Elytra, a tamed Elder Wyrm and a Lift Pad pass it with the dragon alive. Never write or build it as "the dragon's death unlocks the sky", and never put anything behind
  a dragon's death that has no other way to it.
- **The sky is the dragons' own** (Rowen, 2026-12-22). Dragons and Wyrms dominate every sky biome: anyone up there should
  soon see one. Other sky life is their prey, or keeps out of their way.
- Every system should feed this path where it naturally can. Polish rounds aim at it.
- Biomes can sit anywhere. Life (domains, Hearts, clutches) decides whether they look alive or quiet, in
  new and already-generated chunks.

## For reviewers
Check each PR for: anything that reads as a village (houses, streets, lamps, plots) in the End; a structure or room nobody would have made (no maker, no use, no sign of who is there now); a new item or mob with no clear use; a biome that applies an effect, or an effect with no block, creature or dragon behind it; vanilla kelp or seagrass in an End biome; whole-biome ground
cover; red/orange in new art; a creature borrowing a vanilla sound; an attack warned of by a drawn shape instead of by what the creature does; a beam, chain or wave that isn't seen as one while it strikes; a book with text that isn't the guide; a new screen; a hard-coded number; world gen touching a level or reading live domain state; code for old
worlds; a recipe missing from JEI/REI/EMI or a block missing a Jade line where it shows state.
