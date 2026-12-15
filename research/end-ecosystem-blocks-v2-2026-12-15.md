# End ecosystem: flora, blocks and creatures (v2)

_Design writeup, 2026-12-15. Replaces research/flora-and-blocks-2026-12-15.md (v1). Proposal only: nothing here is built or in the plan yet. A separate agent reviewed it against the plan, the decision log and the code, and its findings are folded in._

v1 proposed blocks biome by biome, and several were decoration. Rowen's notes on it set the rules for this version:

1. **Almost nothing is just flair.** Nearly every block has a use.
2. **New materials are fine, new crafting materials generally aren't.** A chorus wood is fine. Avoid a new ore.
3. **Blocks say what they are, look good and are useful.**
4. **Design from the ecosystem.** Tie blocks to the mobs that are built or planned, give them real interactions, and add mobs where a niche is empty. A leaping mount is wanted.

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
| Shelf Crystal | **Grown from buds** | Crafts Suspended End Stone |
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
- **Why:** Shelf Crystal exists today with no use. This makes it renewable, and the next block gives it a use.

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
  - **Breeding:** pods breed Drifters, as Chorus Fruit already does, and Tear Frogs. It's the food found in their own habitat.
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

## New mobs: the Tear Frog and the Tear Cube

Rowen asked for something frog-like and something like a magma cube. The two are one pair, the way vanilla's frog and magma cube are: the frog eats the small cube and leaves a light. Both live at the void-tear pools and in the Kelp Forest, so they fill the space between the Drifters below and the islands above.

### Tear Frog
_Sphere 2 · Passive · Proposed_ — Frogs that came through a portal long ago and adapted to void tears.

- **Look:** the vanilla frog's build, stretched: longer hind legs, a narrow head, skin like dark glass with the void visible inside (the same trick as the Drifter), and two small Enderman-violet eyes. Three variants by where they hatch: violet (Chorus Grove), teal (Kelp Forest), pale grey (Wastes and Shelf). Not cute: still, watchful, wrong-proportioned.
- **Habitat:** rims of void-tear pools (Wastes pools and the pools in decaying cities) and the Kelp Forest. Small groups of two or three.
- **Behaviour:** sits at pool edges, swims in void tears, and leaps between pool rims. Its tongue takes **Endermites** and **small Tear Cubes**.
- **Uses:**
  - **Void Froglight:** a Tear Frog that eats a small Tear Cube leaves a Void Froglight in its variant's colour, giving three froglights. They're the End's best natural light: no torches, no fuel. (The plan's vanilla-frog route, an Overworld frog eating a small Drifter, stays as a second way.)
  - **Mite control:** Endermites gather at portals and void-tear pools. A frog pond beside a Rift Gate or relay keeps them down.
  - **Breeding:** Tendril Pods. Frogspawn is laid in void tears, and tadpoles go in a Bucket of Void Tears like vanilla tadpoles in water.
- **Drops:** nothing but XP.
- **Persistence:** wild frogs follow the ethereal rule and fade. Bred frogs and bucketed tadpoles persist, the same as tamed Drifters.

### Tear Cube
_Sphere 2 · Hostile · Proposed_ — A hopping cube of void tears that pulled itself out of a pool.

- **Look:** a translucent, dark violet cube with a slowly turning black core, dripping. It stretches when it hops, like a magma cube. Big, medium and small sizes.
- **Habitat:** surfaces of void-tear pools and island edges in the Kelp Forest and the Wastes. Rare and alone, so the Wastes stay quiet.
- **Behaviour:** hops at players and bites on contact. Splits into smaller cubes when killed, like a magma cube. **Its hit can shift you:** a contact hit has a chance (config) to teleport the player to the nearest safe surface within 4 blocks, using the same safe-surface rule as Stabilised Chorus Fruit, so it never drops you into the void. It's a disorienting fight on a narrow island without ever being a cheap death.
- **Drops:** the smallest size drops a Bottle of Void Tears now and then (the existing item), so the cube is a second, small tears source in the End. Larger sizes drop nothing; they split.
- **Ecosystem:** small cubes are Tear Frog food, and that's how Void Froglights are made. Like a magma cube farm, a cube-and-frog setup gives lights.
- **Why it isn't a slime reskin:** the teleporting hit and the void-tear core tie it to the End's rules (dimensional permeability, void tears). Splitting and hopping borrow vanilla's mechanics so players read it at a glance.

## Decaying End Cities keep shulkers, cracked or shellless

Rowen (2026-12-15): decaying cities should still have shulkers, with cracked shells or none. Today they generate with **no** shulkers (decision log, step 26: "shellless shulkers come with the creature pass"), and Shellless Shulkers are never placed by world gen. They only appear when a shulker sheds. The proposal:

- **Placement:** a decaying city's shulker markers keep their shulkers instead of dropping them. Each rolls (config): about half stay shelled (with the existing poor aim outside domains, 37w), and about half spawn as Shellless Shulkers. The cracked shell lies on the floor beside a Shellless one, showing what happened to it.
- **Cracked-shell look:** a shelled shulker in a decaying city wears a cracked shell texture. It's the same entity and behaviour, and the texture shows how close it is to shedding. When it sheds (as built), it drops a Cracked Shulker Shell as it does today.
- **Why:** the decaying city stops being empty, its loot stays guarded, and the shell states tell its age without any text. It's a world-gen change plus one texture, sent to the mod build thread.

### Other gaps checked
- **Void-tear pools:** filled by the Tear Frog and the Tear Cube (above).
- **Crystal Shelf:** no creature lives there. Void Motes already rise around Drift Crystals, and the Vaulter's doubled leap gives the Shelf a reason to visit. No new mob, so the outer Wastes stay empty.
- **End Wastes:** deliberately sparse (the First, Peeled, Hollow, Drifters below). No new mob.
- **Kelp Forest:** the Drifter is the niche. The Tear Frog and Tear Cube live at its edges, and neither hunts Drifters.

## Interactions with existing mobs

Small additions that make the new blocks part of what the mobs already do:
- **Breath Grazers:** breed on an open Breathbloom.
- **Wyrms:** prefer to drift around the crowns of large chorus trees. The membrane they shed collects under the trees, so a grove with big trees is where you look for renewable membrane.
- **The First:** two new well offerings. Bleached coral is welcome, since it means a domain died and their space came back: it improves receptivity. A Breathbloom or living coral makes them recoil: no gift, and the village is cooler for a while. Both follow the existing "no exchange rate" rule.
- **Void Drifters:** lured and bred with Tendril Pods.
- **End Brewer (Rowen, 2026-12-15):** End City ships lose their vanilla brewing stand. In its place stands a caged or held-in-place Brewer, either a block form of the Brewer or the creature fixed where it stands. Queued with the mod build thread.
- **Cluster dragon:** opens Breathblooms as it passes, and can't break Worn End Stone.

## No new gear tier

Rowen decided on 2026-12-15: no Dragonscale gear. It felt wrong, and the Dragonwing Elytra is enough of a dragon reward. Dragon Scales stay what the decision log says: the Anchored upgrade, with no combat stats. If the End ever gets a gear tier, it will be made from an ingot, the way netherite is, and that is a separate design.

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
| (new) | Vaulter, Tear Frog, Tear Cube, shulkers in decaying cities, climbable tendrils, sculk vein recession, First offering responses |

That leaves 10 new blocks plus the chorus wood set and three Void Froglights, and three new mobs. Dragonscale gear was proposed and turned down (above).

## Suggested build order

0. **Decaying city shulkers** (shelled with cracked shells, and Shellless): small, and with the build thread now.
1. **Large chorus trees** (already committed, not built), then Chorus Litter, Chorus Pith and the wood set, and the Vaulter. These change how the End plays the most: wood, fuel and a mount.
2. **Worn End Stone**, then Breathbloom, then Domain Coral fans with the bone meal recipe.
3. **Kelp Forest:** climbable tendrils, Tendril Pods, Tendril Mat.
4. **Shelf:** Shelf Crystal Buds and Suspended End Stone.
5. **Pools:** Tear Cube, then Tear Frog with the three Void Froglights.
6. **Small hooks:** sculk vein recession, First offering responses, Wyrms around chorus crowns.

Each step is its own PR with game tests for each behaviour, a client screenshot tour, and the usual separate-agent review.

## Compatibility

- **JEI / REI:** recipes for the wood set, Chorus Bale, charcoal, bone meal from bleached coral, Worn End Stone (stonecutter), Suspended End Stone. Info pages for Chorus Litter (drops from chorus), Breathbloom (dragon, alarm, Grazer feed), Shelf Crystal Buds (field-only growth), Tendril Pods (lure and breed), the Vaulter (taming and leaping), the Tear Frog (froglights, mites) and the Tear Cube (split, shift hit).
- **Jade:** Breathbloom (open or shut), Shelf Crystal Bud (growing, or stopped outside a field), Vaulter (tame, charge strength).
- **Creative tab:** everything goes in the mod's tab, grouped by biome.
- **Sound (docs/16):** Breathbloom opening, and the Vaulter's charge, leap and landing, each need a cue. Everything else uses vanilla wood, stone and vine sounds.
- **Models:** the Vaulter, Tear Frog and Tear Cube need a proper GeckoLib model and animations (Vaulter: fold, charge, leap, land, graze; frog: sit, leap, swim, tongue; cube: hop, stretch, split), per Rowen's rule that every creature gets a real model.
