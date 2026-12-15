# End ecosystem: flora, blocks, a mount and a top-tier gear path (v2)

_Design writeup, 2026-12-15. Replaces research/flora-and-blocks-2026-12-15.md (v1). Proposal only: nothing here is built or in the plan yet. A separate agent reviewed it against the plan, the decision log and the code, and its findings are folded in._

v1 proposed blocks biome by biome, and several were decoration. Rowen's notes on it set the rules for this version:

1. **Almost nothing is just flair.** Nearly every block has a use.
2. **New materials are fine, new crafting materials generally aren't.** A chorus wood is fine. Avoid a new ore.
3. **Blocks say what they are, look good and are useful.**
4. **Design from the ecosystem.** Tie blocks to the mobs that are built or planned, give them real interactions, and add mobs where a niche is empty. A leaping mount is wanted. A netherite alternative is welcome.

The earlier rules still hold: the vanilla End palette (end stone, purpur, chorus, obsidian, black void), the tonal gradient (domains lively, Wastes cold and sparse, deep Wastes strange), nothing cute (the Sift owns that), behaviour shows state with no GUI, one-line tooltips, world gen thread-safe, every number in config.

## The food web

Each line links something that exists to something this writeup adds. **Bold** marks the new part.

| Source | What happens | Who uses it |
| --- | --- | --- |
| Cluster dragon | Flies and perches over its domain | **Breathblooms** open and glow when it's near, and feed Grazers |
| Breath Grazers | Puff breath clouds as they feed (built) | Domain Coral already grows toward those clouds, so a Grazer pen is already a coral farm |
| Domain Coral | **Fans** glow and give Coral Dust; coral bleaches when moved out of a domain | Potion of Ascent (dust); **bleached coral grinds to bone meal** |
| Chorus plants | **Drop Chorus Litter when broken** | **Vaulters** eat it and breed on it; players press it into **Chorus Planks** and charcoal |
| Large chorus trees | Trunk of **Chorus Pith**, amethyst core | The End's only log; **Wyrms coil in their crowns**, so shed membrane collects under them |
| Void tears | The Drifters' medium | Void Tendrils hang into it and **become climbable**; **Tendril Pods** lure Drifters and breed them |
| Drift Crystal field | Low gravity | **Shelf Crystal Buds** grow only here; **Suspended End Stone** floats only here; **Vaulters** leap twice as far |
| Shelf Crystal | **Grown from buds** | Duplicates the **Dragonscale** template; crafts Suspended End Stone |
| Dragon Scales | Shed on perch, dropped on kill | Anchored (built) and the **Dragonscale** gear tier |
| Cluster dragon and End mobs | The dragon breaks blocks it flies through; Endermen spawn on any End surface | **Worn End Stone** is dragon-proof and nothing spawns on it |
| The First | Judge offerings at the well | **New offering responses** for coral and blooms |

## Chorus Grove (inside domains)

### Chorus Litter
- **Look:** a carpet-height layer of dropped, half-popped chorus fruit and dry husk in the vanilla chorus purples. Several rotations so it doesn't tile.
- **Where:** world gen lays it under chorus in every biome, thickest in Groves. It is renewable because **breaking any chorus plant block also drops Chorus Litter** (chance in config, higher inside an active domain). Vanilla chorus doesn't random-tick, so a drop on break is the cheap hook. A chorus farm becomes a litter farm.
- **Uses:**
  - **Fuel:** burns like a stick in a furnace.
  - **Wood:** nine litter press into one **Chorus Bale** (a hay-like block, axe-mined). A bale crafts into four Chorus Planks, so the End has a renewable wood source.
  - **Charcoal:** a bale smelts into charcoal (it goes in `logs_that_burn`), the End's renewable torch fuel.
  - **Breeding:** Vaulters eat it and breed on it (see Vaulter).
  - **Compost:** 30%, like grass.
- **Drops:** itself.
- **Why:** a base in the End today has no wood, no fuel and no torches without trips home. Litter fixes that from the plant the End already has.

### Chorus Pith and the chorus wood set
- **Look:** pale lavender, fibrous, like the inside of popped chorus, with darker growth rings on the end faces. Stripped Pith is smoother and lighter. Chorus Planks are a muted lavender-grey board, close enough to purpur to sit beside it and clearly wood.
- **Where:** the trunks of the large amethyst-cored chorus trees the plan already seeds in Groves. Those trees aren't built yet, so they come first. Trees stay worldgen-only, so Pith is a big finite haul per grove and Litter is the slow renewable route.
- **Uses:** a full wood set: log, stripped log, wood, planks, stairs, slab, fence, fence gate, door, trapdoor, button and pressure plate. It goes in the vanilla `logs`, `logs_that_burn` and `planks` tags, so tables, chests, sticks, tools and charcoal all work. No sign or hanging sign, because editing one opens a screen. The amethyst core harvests like a geode, as the plan already says.
- **Why:** Rowen's "chorus wood is fine". It's the End's own building wood, and finding it means a grove under a live dragon.

### Breathbloom
- **Look:** a small, closed, scaly bud on a short stem in dark purple. Open, it splays into four pointed leaves around a deep violet core. Closed it gives no light; open it gives light 6.
- **Where:** Grove floors, denser toward the Eyrie.
- **Behaviour:** it opens when its cluster dragon comes within 48 blocks (config) and closes when it leaves. Random ticks (about once a minute) are too slow for that. Instead each bloom is a point of interest, and the dragon checks for blooms near it once a second and opens them, like the existing Chain Post and Drift Crystal POIs. It also opens over a placed Dragon Heart's zone, so it works in a player's own Heart-kept area. It stays shut anywhere else.
- **Uses:**
  - **Light when the dragon is near** (Rowen's suggestion). A grove lights up in a wave as the dragon passes over.
  - **Dragon alarm:** a comparator next to an open bloom reads a signal that rises as the dragon gets closer. A base in a domain can ring a bell, shut a door or light a lamp when the dragon comes near.
  - **Grazer feed:** an open bloom fed to a Breath Grazer breeds it, in place of a bottle of Dragon's Breath. A player can start a Grazer herd before they own any breath, and the bloom closes for a day afterward.
  - **Spreading:** a bottle of Dragon's Breath used on a bloom plants a new bud nearby. Bone meal does nothing.
- **Drops:** itself.

### Domain Coral fans (living and bleached)
Domain Coral is built and already grows toward breath clouds, including the ones Grazers puff. Fans add floor and wall variants with the same states as the `domain_coral` plant.
- **Living fans:** glow faintly (light 4). Shears take the fan, and a fan crafts into Coral Dust (the existing item, which extends Ascent).
- **Bleached fans and coral:** coral bleaches when its domain clears, or when it's moved out of a domain (already built). A bleached fan or block crafts into three Bone Meal. The End has no bone meal source otherwise, and coral is skeleton, so the lore holds. In practice the source is a farm: grow living coral by a Grazer pen, carry it out of the domain, and grind what bleaches. A cleared domain gives a one-time haul of it.
- **Why:** coral already tells you how a domain is doing. Fans make it a light source and a bone meal source as well.

### Worn End Stone
- **Look:** end stone rubbed smooth and slightly glossy, with faint long scores, as if something heavy has landed on it again and again.
- **How you get it:** a **stonecutter** turns end stone into Worn End Stone, one to one. World gen also lays patches of it in the Roost around the dragon's perch.
- **Uses:**
  - **Dragon-proof:** it goes in the dragon-immune block tag, so a cluster dragon flying through a base doesn't tear it apart. Today the dragon breaks purpur and end stone bricks like vanilla's (decision log, step 17). This is the building block for living inside a domain.
  - **Spawn-proof:** no End mob spawns on it. That covers vanilla Endermen and the mod's own spawners, which each need a surface check added: Grazer, Wyrm, Drifter, Endermite, Shellless.
- **Drops:** itself.
- **Why:** Rowen's "worn end stone, generalised, with a way to make it", and it answers the first question anyone building in a domain asks: how do I keep the dragon from wrecking it?
- **Dropped:** v2's first draft added Cracked End Stone Bricks. They had no use, so they're out.

## First Margin (domain edges)

The Margin is where domains killed First wells and where the First creep back after a clearance. The First already leave vanilla sculk veins as they walk (step 31), and colonists already green the stone of a dead domain (37o). One addition:

### Sculk vein recession
After a resummon, sculk veins inside the domain recede one face per random tick (config). The edge visibly moves both ways. No new block.

The Tear Seep from earlier drafts is cut. Bottling Void Tears is deliberately End-only (`VoidTearsEvents`), so a seep in the Overworld would break that. Inside the End the bucket already moves tears anywhere, so a seep there has no use.

## End Wastes (between clusters)

No new blocks. The Wastes stay the vanilla End, cold and sparse. Tear Glass from earlier drafts is cut: its use was hiding you from an Enderman's stare, and plain glass already does that, because the stare check needs line of sight.

## Crystal Shelf (outer Wastes, low gravity)

### Shelf Crystal Buds
- **Look:** small, medium and large buds shaped like amethyst buds, in the Shelf crystal's pale cyan-white.
- **Where:** on the faces of the big Shelf formations.
- **Behaviour:** grow one stage at a time, but only inside a natural Drift Crystal's field. Anywhere else they stop. The field does the job of a budding block, so none is needed.
- **Drops:** a full cluster drops one Shelf Crystal block (config). Smaller buds drop nothing unless mined with Silk Touch.
- **Why:** Shelf Crystal exists today with no use. This makes it renewable, and the next block and the Dragonscale tier give it uses.

### Suspended End Stone
- **Look:** end stone with a faint cyan rim, as if lit from beneath.
- **Where:** hanging in loose clusters inside every Drift field. Also crafted: eight end stone around one Shelf Crystal make eight.
- **Behaviour:** inside a natural Drift Crystal's field it stays where it's placed. Anywhere else it falls like sand.
- **Use:** building in mid-air inside a field: bridges, stepping stones and floating platforms with no scaffolding. Vaulters use them as launch pads (below).
- **Drops:** itself.

## Void Kelp Forest (deep Wastes)

The Forest belongs to the Drifters. Everything here serves them or gets the player down to them.

### Void Tendrils become climbable
The tendrils hang from island undersides down toward the void-tear ocean. Making them climbable like vines gives a way down to the Drifters without jumping. No new block.

### Tendril Pods
- **Look:** small dim teal pods in a short chain on a tendril, laid out like glow berries.
- **Where:** sparse, on tendrils in the Forest.
- **Uses:**
  - **Lure:** Drifters follow a player holding a pod, the way cows follow wheat. That's how you lead a large Drifter to a dock or a pen.
  - **Breeding:** pods breed Drifters, as Chorus Fruit already does. It's the food found in their own habitat.
  - **Light:** light 4, a faint glow, so the deep Wastes stay dark. Shears take the chain as a hangable block.
- **Note:** small and large Drifters are fixed kinds in the code, so pods don't grow a small one into a large one.

### Tendril Mat
- **Look:** a dense, root-matted block in dark teal.
- **Where:** on the top surfaces of Forest islands, above where tendrils hang below. Also crafted from four Void Tendrils.
- **Use:** a soft landing: it cuts fall damage by 80%, the same as a hay bale. Hay needs wheat from home; the mat is the End's own.
- **Drops:** itself.

The Drifter Roe from earlier drafts is cut. Small Drifters already spawn and can be caught in a bucket, and wild ones fade away (the ethereal rule), so roe added nothing.

## New mob: the Vaulter (the leaping mount)

Rowen asked for a leaping mount, something like the Booflo in Endergetic Expansion. This is an original take that fits the End's tone. It doesn't inflate, bounce or float. It is a gaunt leaper built for the gaps between islands.

_Sphere 2 · Passive, tameable · Proposed_ — A long-legged chorus browser that crosses the void between islands one leap at a time.

- **Look:** a narrow, deer-sized body of purple-black chitin on four long, jointed legs that fold under it like chorus stalks, the hind pair heavier. A small head with two pale Enderman-violet eyes. Wrong-looking, not cute. It folds low before a leap and unfolds mid-air.
- **Habitat:** Chorus Groves and the bigger islands around clusters, in small herds of two to four. Being Sphere 2, it lives inside and outside domains, like the Drifter.
- **Wild behaviour:** grazes Chorus Litter and leaps between nearby islands and debris. It never leaps unless it can see a landing in range.
- **Taming:** feed it Chorus Litter until it accepts you, like a horse with wheat. Saddle it. A tamed or saddled Vaulter persists; it joins the exceptions to the ethereal rule, with leashed Grazers and tamed Drifters.
- **Riding:** hold jump to charge, as with a horse. A full charge throws it in a long, flat arc of up to 32 blocks forward and 6 up (config). It lands without fall damage to itself or the rider. Inside a Drift field the leap is twice as long, and Suspended End Stone gives a further boost (config), so players can build launch pads. If no landing lies within range, a tamed Vaulter balks. Sneak+jump overrides the balk, at the rider's risk.
- **Gaps it can cross:** the stepping-stone islands from PR 82 sit 64 blocks apart by default, too far for one leap. Two options, to settle when building it: bring `steppingStoneSpacing` down to about 40 so a full leap clears most gaps, or leave the stones as they are and let Vaulters cross the debris field around them. Either way the Vaulter's range and the island spacing are tuned together.
- **Domains:** a Vaulter is ground travel, so Chain Posts don't drag it. In a domain, where elytras are grounded, it's a renewable way between satellites. The Potion of Ascent also gets you up and over, but costs two Phantom Membranes a trip.
- **Breeding:** Chorus Litter.
- **Drops:** nothing but XP. It's a mount, not a resource.
- **Where it fits:** the accessibility ladder is Drifter (cross the void ocean), then Vaulter (cross island gaps), then Potion of Ascent and Dragonwing Elytra (fly). The Vaulter is the middle rung and gives Chorus Litter its living purpose.

### Other gaps checked
- **Crystal Shelf:** no creature lives there. Void Motes already rise around Drift Crystals, and the Vaulter's doubled leap gives the Shelf a reason to visit. No new mob, so the outer Wastes stay empty.
- **End Wastes:** deliberately sparse (the First, Peeled, Hollow, Drifters below). No new mob.
- **Kelp Forest:** the Drifter is the niche. A predator would make the Drifter loop fiddlier for no gain.

## Interactions with existing mobs

Small additions that make the new blocks part of what the mobs already do:
- **Breath Grazers:** breed on an open Breathbloom.
- **Wyrms:** prefer to drift around the crowns of large chorus trees. The membrane they shed collects under the trees, so a grove with big trees is where you look for renewable membrane.
- **The First:** two new well offerings. Bleached coral is welcome, since it means a domain died and their space came back: it improves receptivity. A Breathbloom or living coral makes them recoil: no gift, and the village is cooler for a while. Both follow the existing "no exchange rate" rule.
- **Void Drifters:** lured and bred with Tendril Pods.
- **Cluster dragon:** opens Breathblooms as it passes, and can't break Worn End Stone.

## A netherite alternative: Dragonscale gear

Rowen is open to an End counterpart to netherite. **This reverses a decision from 2026-12-14:** the decision log says the Dragon Scale upgrade is Anchored, "with no combat stats", to keep the kill's reward an object rather than a power spike. Anchored stays as it is. Dragonscale is a second, separate use of scales, and it only goes ahead if Rowen wants it.

- **Making it:** smithing table: **Dragonscale Upgrade Smithing Template** + a diamond tool, weapon or armour piece + **four Dragon Scales** = the Dragonscale version. It's a sidegrade from diamond, not a step after netherite: an item is diamond, netherite or Dragonscale, never two at once. Anchored can still go on top.
- **Cost:** four scales a piece is in line with netherite's four scrap. A full armour set is 16 scales: about two kills' drops, or roughly two hours of collecting shed scales from a living dragon.
- **The template:** one in every Eyrie Vault (after a kill), rare in Domain End City vaults. It duplicates like vanilla templates: template + seven diamonds + **one Shelf Crystal** gives two. Gear needs a dragon's scales; copying the template needs a trip to the outer Wastes.
- **What it does differently** (all numbers config):
  - **Armour:** netherite's armour and toughness. In place of netherite's knockback resistance, each piece cuts fall damage by 10% (40% for a full set). The cut doesn't stack with Feather Falling; the bigger of the two applies. Each piece also cuts dragon's breath damage by 10%, at most 40% with a full set, never immunity, so the dragon and the Roost stay dangerous.
  - **Tools and weapons:** netherite's speed and damage, and they mine end stone, purpur and obsidian half again as fast.
  - **Durability:** netherite's, repaired with Dragon Scales on an anvil. It doesn't survive lava.
- **Why it fits:** netherite is the Nether's reward for digging into it. Dragonscale is the End's reward for living with a dragon. It's built for falling and breath, the End's two ways to die, where netherite is built for fire and knockback. Collecting shed scales from a living dragon is a slow, steady route to it, which strengthens the case for leaving the dragon alive.
- **Not recommended:** a tier above netherite (netherite + scale). It adds power creep and makes the End a mandatory grind.

## What changed from v1

| v1 block | v2 |
| --- | --- |
| Chorus Litter | Kept. Now fuel, wood, charcoal, compost and Vaulter food; drops from broken chorus |
| Breathbloom | Kept. Now light and a redstone alarm when the dragon is near, and Grazer feed |
| Perch-worn End Stone | Now Worn End Stone: stonecutter-made, dragon-proof and spawn-proof |
| Chorus Pith | Kept, now a full chorus wood set |
| Coral fans and bleached drift | Fans kept; bleached coral grinds to bone meal |
| Shelf Crystal Buds, Suspended End Stone | Kept. Shelf Crystal now has uses |
| Tendril Pods, Tendril Mat | Kept. Pods lure and breed Drifters |
| Void Lichen, Weathered End Stone, Brittle Chorus, Shelf Glass | **Cut:** flair with no use |
| Tear Glass, Tear Seep, Drifter Roe | **Cut** after review: vanilla or built features already covered their uses |
| (new) | Vaulter, climbable tendrils, Dragonscale gear, sculk vein recession, First offering responses |

That leaves 10 new blocks plus the chorus wood set, one mob and one gear tier.

## Suggested build order

1. **Large chorus trees** (already committed, not built), then Chorus Litter, Chorus Pith and the wood set, and the Vaulter. These change how the End plays the most: wood, fuel and a mount.
2. **Worn End Stone**, then Breathbloom, then Domain Coral fans with the bone meal recipe.
3. **Kelp Forest:** climbable tendrils, Tendril Pods, Tendril Mat.
4. **Shelf:** Shelf Crystal Buds and Suspended End Stone.
5. **Dragonscale gear and template**, if Rowen confirms it over the 2026-12-14 decision.
6. **Small hooks:** sculk vein recession, First offering responses, Wyrms around chorus crowns.

Each step is its own PR with game tests for each behaviour, a client screenshot tour, and the usual separate-agent review.

## Compatibility

- **JEI / REI:** recipes for the wood set, Chorus Bale, charcoal, bone meal from bleached coral, Worn End Stone (stonecutter), Suspended End Stone, the Dragonscale upgrade and template duplication. Info pages for Chorus Litter (drops from chorus), Breathbloom (dragon, alarm, Grazer feed), Shelf Crystal Buds (field-only growth), Tendril Pods (lure and breed) and the Vaulter (taming and leaping).
- **Jade:** Breathbloom (open or shut), Shelf Crystal Bud (growing, or stopped outside a field), Vaulter (tame, charge strength).
- **Creative tab:** everything goes in the mod's tab, grouped by biome, with gear last.
- **Sound (docs/16):** Breathbloom opening, and the Vaulter's charge, leap and landing, each need a cue. Everything else uses vanilla wood, stone and vine sounds.
- **Models:** the Vaulter needs a proper GeckoLib model and animations (fold, charge, leap, land, graze), per Rowen's rule that every creature gets a real model.
