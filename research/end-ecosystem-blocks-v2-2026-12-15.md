# End ecosystem: flora, blocks, a mount and a top-tier gear path (v2)

_Design writeup, 2026-12-15. Replaces research/flora-and-blocks-2026-12-15.md (v1). Proposal only: nothing here is built or in the plan yet._

v1 proposed blocks biome by biome, and several were decoration. Rowen's notes on it set the rules for this version:

1. **Almost nothing is just flair.** Nearly every block has a use.
2. **New materials are fine, new crafting materials generally aren't.** A chorus wood is fine. Avoid a new ore.
3. **Blocks say what they are, look good and are useful.**
4. **Design from the ecosystem.** Tie blocks to the mobs that are built or planned, give them real interactions, and add mobs where a niche is empty. A leaping mount is wanted. A netherite alternative is welcome.

The earlier rules still hold: the vanilla End palette (end stone, purpur, chorus, obsidian, black void), the tonal gradient (domains lively, Wastes cold and sparse, deep Wastes strange), nothing cute (the Sift owns that), behaviour shows state with no GUI, one-line tooltips, world gen thread-safe, every number in config.

## The food web

Each line is a link between something that exists or is planned and something this writeup adds. **New** marks a new block, mob or interaction.

| Source | What happens | Who uses it |
| --- | --- | --- |
| Cluster dragon | Flyovers and perches leave breath clouds | Breath Grazers filter it; **Breathblooms** open and fill with it |
| Breath Grazers | Exhale concentrated breath as they feed | **Domain Coral (and its new fans) spreads toward Grazer herds**, so a Grazer pen is also a coral farm |
| Domain Coral | Living fans glow and give Coral Dust; bleached fans grind to bone meal | Potion of Ascent (dust); End farms (**bone meal**) |
| Chorus plants | Shed **Chorus Litter** under themselves | **Vaulters** eat and breed on it; players press it into **Chorus Planks** and charcoal |
| Large chorus trees | Trunk of **Chorus Pith**, amethyst core | The End's only log; Wyrms coil in their crowns (**new**: shed membrane collects under the trees) |
| Void tears | The Drifters' medium | Void Tendrils hang into it; **Tendril Pods** feed Drifters; **Drifter Roe** hatches in it |
| Dead First wells | Decay into **Tear Seeps** at the domain edge | A cauldron under a seep fills with Void Tears, anywhere, including the Overworld |
| Drift Crystal field | Low gravity | **Shelf Crystal Buds** grow only here; **Suspended End Stone** floats only here; **Vaulters** leap twice as far |
| Shelf Crystal | Grown from buds | Duplicates the **Dragonscale** template; crafts Suspended End Stone |
| Dragon Scales | Shed on perch, dropped on kill | Anchored (built) and the **Dragonscale** gear tier |
| Endermen | Pick up blocks, aggro on a stare | **Tear Glass** blocks the stare; **Worn End Stone** can't be picked up |
| The First | Judge offerings at the well | **New offering responses** for coral and blooms (below) |

## Chorus Grove (inside domains)

### Chorus Litter
- **Look:** a carpet-height layer of dropped, half-popped chorus fruit and dry husk in the vanilla chorus purples. Several rotations so it doesn't tile.
- **Where:** under chorus plants anywhere, thickest in groves. It re-forms under chorus on a random tick, faster inside an active domain (config).
- **Uses:**
  - **Fuel:** burns like a stick in a furnace.
  - **Wood:** nine litter press into one **Chorus Bale** (a hay-like block, axe-mined). A bale crafts into four Chorus Planks, so the End has a renewable wood source.
  - **Charcoal:** a bale smelts into charcoal, the End's renewable torch fuel.
  - **Breeding:** Vaulters eat it and breed on it (see Vaulter).
  - **Compost:** 30%, like grass.
- **Drops:** itself, with or without shears.
- **Why:** a base in the End today has no wood, no fuel and no torches without trips home. Litter fixes that from the plant the End already has, and gives the Grove's floor a reason to be looked at.

### Chorus Pith and the chorus wood set
- **Look:** pale lavender, fibrous, like the inside of popped chorus, with darker growth rings on the end faces. Stripped Pith is smoother and lighter. Chorus Planks are a muted lavender-grey board, close enough to purpur to sit beside it and clearly wood.
- **Where:** the trunks of the large amethyst-cored chorus trees the plan already seeds in Groves. Those trees aren't built yet, so this needs them first. Trees stay worldgen-only, so Pith is a big finite haul per grove and Litter is the slow renewable route.
- **Uses:** a full wood set: log, stripped log, wood, planks, stairs, slab, fence, fence gate, door, trapdoor, button and pressure plate. It sits in the vanilla `logs` and `planks` tags, so tables, chests, sticks and tools all work. No sign or hanging sign, because editing one opens a screen. The amethyst core harvests like a geode, as the plan already says.
- **Why:** Rowen's "chorus wood is fine". It's the End's own building wood, and it costs a dragon-protected grove to find.

### Breathbloom
- **Look:** a small, closed, scaly bud on a short stem in dark purple. Open, it splays into four pointed leaves around a deep violet core. Closed it gives no light; open it gives light 6.
- **Where:** Grove floors, denser toward the Eyrie.
- **Behaviour:** on each random tick it checks for its cluster dragon within 48 blocks or a dragon's breath cloud within 8 blocks (both config). If either is there it opens and glows; if not, it closes. Outside an active domain it stays shut.
- **Uses:**
  - **Dragon alarm:** a comparator next to an open bloom reads a signal that rises as the dragon gets closer, so a base in a domain can ring a bell, shut a door or light a lamp when the dragon comes near.
  - **Breath store:** an open bloom that has sat open for a while (config, about one in-game hour) holds one bottle of Dragon's Breath. Using a glass bottle on it takes the bottle, and the bloom stays shut for a day. This is a slow breath source for a player who has no Grazers yet. Grazers stay the real farm.
  - **Spreading:** a bottle of Dragon's Breath used on a bloom plants a new bud nearby. Bone meal does nothing.
- **Drops:** itself.
- **Why:** it does what Rowen suggested (light when the dragon is near) and is also a redstone sensor and a first rung on the breath ladder.

### Domain Coral fans (living and bleached)
Domain Coral is built. Fans add floor and wall variants with the same states as the `domain_coral` plant.
- **Living fans:** glow faintly (light 4) and grow toward breath. **New:** a Breath Grazer within 6 blocks counts as breath, so coral spreads around a Grazer pen. Shears take the fan, and a fan crafts into Coral Dust (the existing item: extends Ascent, adds breath linger to splash potions).
- **Bleached fans:** when the domain clears they bleach, as the coral already does. A bleached fan or block crafts into three Bone Meal. The End has no bone meal source otherwise, and coral is skeleton, so the lore holds. Bone meal on bleached coral inside a living domain (after a resummon) brings it back faster.
- **Why:** the coral already tells you how a domain is doing. Fans tie it to the Grazer farm and make a dead domain worth something too.

### Worn End Stone and Cracked End Stone Bricks
- **Look:** Worn End Stone is end stone rubbed smooth and slightly glossy, with faint long scores. Cracked End Stone Bricks are what the name says, filling a gap vanilla left (stone, deepslate, nether and polished blackstone bricks all have a cracked form; end stone bricks don't).
- **How you get it:** use a **Brush** on end stone to wear it, one block per use. Smelt end stone bricks for the cracked bricks, the vanilla way. World gen lays worn patches in the Roost around the dragon's perch, where it lands.
- **Uses:** **Endermen can't pick Worn End Stone up, and no End mob spawns on it.** That makes it the floor you lay around an End base to keep it spawn-proof and keep Endermen from carving holes in it.
- **Drops:** itself.
- **Why:** Rowen's "worn end stone, generalised, with a way to make it", with a job beyond looks.

## First Margin (domain edges)

The Margin is where domains killed First wells and where the First creep back after a clearance. The First already leave vanilla sculk veins as they walk (step 31), and colonists already green the stone of a dead domain (37o). One proposal adds to that, plus one new block.

### Sculk vein recession
After a resummon, sculk veins inside the domain recede one face per random tick (config). The edge visibly moves both ways. No new block.

### Tear Seep
- **Look:** cracked end stone with a dark, wet split down the middle, dripping void-tear particles from its underside.
- **Where:** in the Margin, on the undersides of islands where a First well once stood. Later, also at decayed wells, once those are built.
- **Uses:** like pointed dripstone over a cauldron. A cauldron under a seep slowly fills with Void Tears (rate in config). That needs a new **Void Tears Cauldron**, which bottles and buckets like a water cauldron. **Silk Touch moves the seep**, so a player can take one home and get Void Tears in the Overworld, where the Dimensional Phase potions are brewed.
- **Drops:** end stone, or itself with Silk Touch.
- **Why:** the lore says wells decay into void tears, and this is that decay as a block, with a practical payoff for a brewer.

## End Wastes (between clusters)

The Wastes stay the vanilla End. One block, and it lives at the rims of the void-tear pools, not on the island surfaces.

### Tear Glass
- **Look:** smoky dark violet glass with tiny bubbles, like a crust of dried void tears.
- **Where:** naturally around the rims of void-tear pools. Crafted from eight Glass around a Bucket of Void Tears, which gives eight Tear Glass and hands the empty bucket back.
- **Use:** **an Enderman seen through Tear Glass doesn't count as stared at.** End bases can have windows. It also blocks light like tinted glass.
- **Drops:** itself with Silk Touch, nothing otherwise.
- **Why:** the only reason to want glass in the End is to see out, and the End's first danger is looking at the wrong thing.

## Crystal Shelf (outer Wastes, low gravity)

### Shelf Crystal Buds
- **Look:** small, medium and large buds shaped like amethyst buds, in the Shelf crystal's pale cyan-white.
- **Where:** on the faces of the big Shelf formations.
- **Behaviour:** grow one stage at a time, but only inside a natural Drift Crystal's field. Anywhere else they stop. The field does the job of a budding block, so none is needed.
- **Drops:** a full cluster drops one or two Shelf Crystal. Smaller buds drop nothing unless mined with Silk Touch.
- **Why:** Shelf Crystal exists today with no use. This makes it renewable, and the next two blocks and the Dragonscale tier give it uses.

### Suspended End Stone
- **Look:** end stone with a faint cyan rim, as if lit from beneath.
- **Where:** hanging in loose clusters inside every Drift field. Also crafted: eight end stone around one Shelf Crystal make eight.
- **Behaviour:** inside a natural Drift Crystal's field it stays where it's placed. Anywhere else it falls like sand.
- **Use:** building in mid-air inside a field: bridges, stepping stones and floating platforms, with no scaffolding. Vaulters use them as launch pads (below).
- **Drops:** itself.

## Void Kelp Forest (deep Wastes)

The Forest belongs to the Drifters. Everything here serves them or gets the player down to them.

### Void Tendrils become climbable
The tendrils hang from island undersides down toward the void-tear ocean. Making them climbable like vines gives a way down to the Drifters without jumping. No new block.

### Tendril Pods
- **Look:** small dim teal pods in a short chain on a tendril, laid out like glow berries.
- **Where:** sparse, on tendrils in the Forest.
- **Uses:**
  - **Lure:** Drifters follow a player holding a pod, the way cows follow wheat.
  - **Growth:** feeding a pod to a small Drifter grows it toward the large, rideable size faster.
  - **Light:** light 4, a faint glow, so the deep Wastes stay dark. Shears take the chain as a hangable block.
- **Why:** Drifters breed on Chorus Fruit today, but nothing in their own habitat feeds them. Pods are their food and the player's tool for herding them.

### Drifter Roe
- **Look:** clusters of dark, glassy teal spheres with a pale point inside each, clinging low on tendrils.
- **Behaviour:** roe touching void tears hatches into one to three small Drifters over a few days. Out of tears it dries up.
- **Use:** a wild nursery. A player can get small Drifters without catching adults. Small Drifters are also what frogs eat for the Void Froglight, so roe matters most once that's built (it's still deferred).
- **Drops:** itself with Silk Touch.

### Tendril Mat
- **Look:** a dense, root-matted block in dark teal.
- **Where:** on the top surfaces of Forest islands, above where tendrils hang below. Also crafted from four Void Tendrils.
- **Use:** like a hay bale for falls, but stronger: landing on it cuts fall damage by 80%. In the region of the End where falling is likeliest, it's the safe landing pad for a base or a Vaulter route.
- **Drops:** itself.

## New mob: the Vaulter (the leaping mount)

Rowen asked for a leaping mount, something like the Booflo in Endergetic Expansion. This is an original take that fits the End's tone. It doesn't inflate, bounce or float. It is a gaunt leaper built for the gaps between islands.

_Sphere 2 · Passive, tameable · Proposed_ — A long-legged chorus browser that crosses the void between islands one leap at a time.

- **Look:** a narrow, deer-sized body of purple-black chitin, with four long, jointed hind-heavy legs that fold under it like chorus stalks. A small head with two pale Enderman-violet eyes. Wrong-looking, not cute. Folds low before a leap and unfolds mid-air.
- **Habitat:** Chorus Groves and the scattered islet fields around clusters, the small stepping-stone islands added in PR 82. Being Sphere 2, it lives inside and outside domains, like the Drifter. Small herds of two to four.
- **Wild behaviour:** grazes Chorus Litter. Leaps from islet to islet when it moves, and never leaps unless it can see a landing within range. A player can follow a herd across a gap field to learn where the stepping stones are.
- **Taming:** feed it Chorus Litter until it accepts you, like a horse with wheat. Saddle it.
- **Riding:** hold jump to charge, as with a horse. A full charge throws it up to 12 blocks forward and 4 up (config). It lands without fall damage to itself or the rider. Inside a Drift field the leap is twice as long. Off Suspended End Stone the leap gets a further boost (config), so players can build launch pads. If no landing lies within range, a tamed Vaulter balks and won't jump. Sneak+jump overrides the balk, at the rider's risk.
- **Domains:** a Vaulter is ground travel, so Chain Posts don't drag it. In a domain, where elytras get grounded, it's the fast way between satellites short of killing the dragon.
- **Breeding:** Chorus Litter.
- **Drops:** nothing but XP. It's a mount, not a resource.
- **Where it fits:** the accessibility ladder is Drifter (cross the void ocean), then Vaulter (cross island gaps), then Potion of Ascent and Dragonwing Elytra (fly). The Vaulter fills the middle rung and gives Chorus Litter its living purpose.

### Other gaps checked
- **Crystal Shelf:** no creature lives there yet. Void Motes already rise around Drift Crystals, and the Vaulter's doubled leap gives the Shelf a reason to visit. No new mob, so the outer Wastes stay empty.
- **End Wastes:** deliberately sparse (the First, Peeled, Hollow, Drifters below). No new mob.
- **Kelp Forest:** the Drifter is the niche. Pods and Roe deepen it, and a predator would make the Drifter loop fiddlier for no gain.

## Interactions with existing mobs

Small additions that make the new blocks part of what the mobs already do:
- **Breath Grazers:** count as breath for Domain Coral, so coral spreads around a pen.
- **Wyrms:** prefer to drift around the crowns of large chorus trees. The membrane they shed collects under the trees, so a grove with big trees is where you look for renewable membrane.
- **The First:** two new well offerings. Bleached coral is welcomed, since it means a domain died and their space came back: it improves receptivity. A Breathbloom or living coral makes them recoil: no gift, and the village is cooler for a while. Both follow the existing "no exchange rate" rule.
- **Endermen:** Tear Glass hides you from their stare. Worn End Stone is off their pick-up list.
- **Void Drifters:** lured and grown by Tendril Pods, hatched from Roe.
- **End Brewer:** accepts Coral Dust like any other single ingredient, with no new recipe.
- **Cluster dragon:** Breathblooms open for it, and worn patches show where it lands.

## A netherite alternative: Dragonscale gear

Rowen is open to an End counterpart to netherite. The design below needs no new ore and no new crafting material. It reuses Dragon Scales (already shed on perch and dropped on kill) and Shelf Crystal (already in the world).

- **Making it:** smithing table, **Dragonscale Upgrade Smithing Template** + a diamond tool, weapon or armour piece + **one Dragon Scale** = the Dragonscale version. It's a sidegrade from diamond, not a step after netherite: an item is diamond, netherite or Dragonscale, never two at once.
- **The template:** one in every Eyrie Vault (after a kill), rare in Domain End City vaults. It duplicates like vanilla templates: template + seven diamonds + **one Shelf Crystal** gives two templates. Making gear needs a dragon's scales, and copying the template needs a trip to the outer Wastes.
- **What it does differently:**
  - **Armour:** same armour and toughness as netherite. Instead of netherite's knockback resistance, each piece cuts fall damage by 12.5% (50% for a full set) and damage from dragon's breath by 25% (all four pieces: immune). It doesn't survive lava; it floats up out of void tears the way Anchored items do.
  - **Tools and weapons:** netherite speed and damage, and mine end stone, purpur and obsidian half again as fast (config).
  - **Durability:** netherite's, repaired with Dragon Scales on an anvil.
- **Why it fits:** netherite is the Nether's reward for digging into it. Dragonscale is the End's reward for living with a dragon. One kill pays for a few pieces, and letting the dragon live and collecting shed scales pays for the rest, so the "leave it alive" argument gets stronger. It's built for falling and breath, the End's two ways to die, where netherite is built for fire and knockback.
- **Alternative, not recommended:** a tier above netherite (netherite + scale). It adds power creep and turns the End into a mandatory grind, so I'd stay with the sidegrade.

## What changed from v1

| v1 block | v2 |
| --- | --- |
| Chorus Litter | Kept. Now fuel, wood, charcoal, compost, and Vaulter food |
| Breathbloom | Kept. Now a dragon alarm, a redstone sensor and a slow breath source |
| Perch-worn End Stone | Became Worn End Stone (made with a Brush; spawn-proof and Enderman-proof) plus Cracked End Stone Bricks |
| Chorus Pith | Kept, now a full chorus wood set |
| Coral fans and bleached drift | Fans kept; bleached coral now grinds to bone meal |
| Tear Seep | Kept. Silk Touch moves it, so it gives Void Tears anywhere |
| Tear Glass | Kept. It now hides you from Endermen's stare |
| Shelf Crystal Buds, Suspended End Stone | Kept. Shelf Crystal now has uses |
| Tendril Pods, Drifter Roe, Tendril Mat | Kept. Pods lure and grow Drifters |
| Void Lichen, Weathered End Stone, Brittle Chorus, Shelf Glass | **Cut**: flair with no use |
| (new) | Vaulter, climbable tendrils, Dragonscale gear, sculk vein recession, First offering responses |

## Suggested build order

1. **Large chorus trees** (already committed, not built), then Chorus Litter, Chorus Pith and the wood set, and the Vaulter. These are the biggest change to how the End plays: wood, fuel and a mount.
2. **Domain Coral fans** (living and bleached, bone meal), Breathbloom, Worn End Stone and Cracked End Stone Bricks.
3. **Kelp Forest:** climbable tendrils, Tendril Pods, Tendril Mat, then Drifter Roe.
4. **Shelf:** Shelf Crystal Buds and Suspended End Stone.
5. **Dragonscale gear and template.**
6. **Margin and Wastes:** Tear Seep with the Void Tears Cauldron, Tear Glass, sculk recession, First offering responses.

Each step is its own PR with game tests for each behaviour, a client screenshot tour, and the usual separate-agent review.

## Compatibility

- **JEI / REI:** recipes for the wood set, Chorus Bale, charcoal, bone meal from bleached coral, Tear Glass, Suspended End Stone, the Dragonscale template and its duplication. Info pages for Breathbloom (opening and bottling), Tear Seep (cauldron fill), Shelf Crystal Buds (field-only growth), Drifter Roe, Tendril Pods (lure and growth) and the Vaulter (taming and leaping).
- **Jade:** Breathbloom (open or shut, and whether it holds breath), Tear Seep (filling the cauldron below), Shelf Crystal Bud (growing, or stopped outside a field), Drifter Roe (hatching or drying), Vaulter (tame, charge strength).
- **Creative tab:** everything in the mod's tab, grouped by biome, gear last.
- **Sound (docs/16):** Breathbloom opening, the Vaulter's charge, leap and landing, and Roe hatching each need a cue. Everything else uses vanilla wood, glass, stone and vine sounds.
- **Models:** the Vaulter needs a proper GeckoLib model and animations (fold, charge, leap, land, graze), per Rowen's rule that every creature gets a real model.
