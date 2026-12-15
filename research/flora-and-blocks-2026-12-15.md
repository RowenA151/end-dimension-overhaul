# New flora and blocks for the End biomes

_Design writeup, 2026-12-15. Proposal only: nothing here is built or committed to the plan yet. Written against docs/11-biomes.md, docs/12-ecology.md, docs/13-lore.md, bestiary/ and the five biomes built in M6 (step 36–37)._

Rowen's brief: "I still want it to look like the End but it can definitely have some added."

## What the biomes have today

| Biome | Zone | Built features | How it reads in game |
| --- | --- | --- | --- |
| Chorus Grove | Inside domains | Dense chorus, Stabilised Chorus, Domain Coral | Purple and alive, but the floor is bare end stone |
| First Margin | Domain edges | Vanilla chorus only | Indistinguishable from the Wastes |
| End Wastes | Between clusters | Dimensional Tears | Vanilla End, as intended, but every island underside is blank |
| Crystal Shelf | Outer Wastes | Shelf Crystal formations, Drift Crystal field | Strong silhouette, nothing small around the crystals |
| Void Kelp Forest | Deep Wastes | Void Tendrils hanging from islands | Strong teal look (see research/m6-biomes-2026-12-14/), tendrils are the only thing there |

The big structures carry each biome. What is missing is the small layer: ground cover, undersides, things that grow, react and tell you where you are. That layer is what this writeup adds.

## Rules every proposal follows

1. **End stone, purpur, chorus, obsidian and black void stay the palette.** New blocks are retints or close cousins of vanilla End textures. No grass, no leaves, no planks, no flowers with petals in the overworld sense. Domains may glow; the Wastes stay dark.
2. **The tonal gradient holds.** Domains get the most new life (warm zone), the Wastes get the least (cold and sparse), the deep Wastes get the strangest (Kelp Forest, Shelf). If a block would make the Wastes feel busier, it goes in a domain instead or gets cut.
3. **Not cute.** The Sift owns the whimsical, pastel, alive dimension. Nothing pink, nothing with a face, nothing that bounces. Red or pink flora is off the table so the Sift's red sculk keeps its identity.
4. **No new loose materials.** The plan already cut the Void Shard on this principle. Every proposal is a block you place, or it drops something that already exists (chorus fruit, void tears, phantom membrane, vanilla chain, shelf crystal). Two exceptions are flagged where they occur.
5. **Every block says what it is.** Behaviour shows the state (a closed bud, a bleached colour, a drip), never a GUI. One-line tooltips on the item, per the project rule.
6. **Engine-friendly.** Growth is random-tick or world-gen only. World-gen placement never touches `ServerLevel` (C2ME). Every rate and range is a config value.

## Chorus Grove (inside domains, the warm zone)

The grove is where the End is most alive under a dragon. It already has height (chorus) and colour (coral). It needs a floor, an underside and something that reacts to the dragon's breath.

### Chorus Litter
- **Look:** a carpet-height layer of dropped, half-popped chorus fruit and dried husk, purple and grey-violet, using the vanilla chorus fruit palette. Several random rotations so it doesn't tile.
- **Where:** under chorus plants in the grove, thinning with distance from each plant.
- **Behaviour:** inert decoration. Breaks instantly. Re-forms slowly under chorus plants inside an active domain (random tick).
- **Drops:** nothing normally; shears give the litter block; 5% chance of a Chorus Fruit.
- **Fit:** makes the grove floor read as "something has been growing here for a long time", which is the whole point of a domain ecology.

### Breathbloom
- **Look:** a small, closed, scaly bud on a short stem, dark purple. When open, it splays into four pointed leaves with a magenta glow at the centre, the colour of dragon's breath. Light level 0 closed, 7 open.
- **Where:** Chorus Grove floors, densest along the dragon's routes and below Breath Tide clouds.
- **Behaviour:** opens while a Breath cloud or the Breath Tide moon cloud is overhead, closes when it passes. Never opens outside an active domain; placed outside one, it stays shut and slowly greys. Bone meal does nothing; a bottle of dragon's breath used on it spawns a new bud nearby.
- **Drops:** itself. Crafts into magenta dye.
- **Fit:** a living breath-tide gauge with no UI, in line with Domain Coral as a domain health gauge. A player learns to read a field of open blooms as "the dragon has been here".

### Perch-worn End Stone
- **Look:** end stone polished smooth in patches, with long parallel claw scores. A slightly paler, glossier retint of end stone.
- **Where:** natural on the Eyrie pillars, the Roost, and on outcrops along the dragon's patrol routes where it perches.
- **Behaviour:** inert. Drops plain end stone unless mined with Silk Touch.
- **Drops:** end stone; itself with Silk Touch.
- **Fit:** environmental storytelling of the dragon's habits. Following a line of scored outcrops leads you to its usual perches.

### Chorus Pith (from the large amethyst-cored chorus trees)
- **Look:** the trunk material of the large chorus trees the plan already seeds in groves. Pale lavender, fibrous, like the inside of popped chorus. The amethyst core stays vanilla amethyst.
- **Where:** only as the trunk of large chorus trees (worldgen-only, as already decided).
- **Behaviour:** axe-mined block. Crafts into Polished Chorus Pith, stairs, slabs and walls. Does not regrow: trees are worldgen-only, so the supply is finite per domain, which keeps purpur as the main End building block.
- **Drops:** itself.
- **Fit:** gives the End one natural building set that isn't purpur, without inventing End wood or planks. Exception to rule 4: it is a new block set, not a loose material.

### Domain Coral additions
Domain Coral is committed already. Two small additions round it out:
- **Coral Fans** (floor and wall variants), same bleach and regrow states as the coral block.
- **Bleached Coral Drift**: when a domain clears, bleached fans break into a grey carpet that blows into piles against walls over a few days. Decorative; dropped as itself with shears.

## First Margin (domain edges, the transition)

The Margin is where the plan's ecology is most visible: when a domain clears, Sphere 3 collapses and Sphere 1 creeps back over days. Right now the biome only places vanilla chorus. It should show that push and pull.

### Sculk Veins (First residue)
- **Look:** thin, dark teal-black veins crawling across end stone, with the vanilla sculk pulse texture at very low opacity. Not sculk blocks, and not plants. A face-attached overlay, like glow lichen.
- **Where:** First Margin only, on the Wastes side of the domain boundary.
- **Behaviour:** where the First have walked after a clearance, veins appear (spawned by a First entity standing on end stone, rate in config). While the domain is cleared, they spread slowly toward the old boundary. After a resummon they recede one face per random tick until gone. This is the "Sphere 1 approaches the former boundary" rule made visible.
- **Drops:** nothing, not even with Silk Touch. Only the First grow sculk, and only the First can keep it.
- **Fit:** lore reads as "sculk is First residue" without a word of text. Deliberately not a sculk plant, so it doesn't collide with the Sift's flora-from-red-sculk.

### Brittle Chorus
- **Look:** chorus plant and flower in grey and faded violet, visibly thinner than grove chorus.
- **Where:** the Margin replaces vanilla chorus with this. A Stabilised Chorus that ends up in the Margin after a domain shrinks turns brittle over time.
- **Behaviour:** the stability is fading. Touching it (walking through, or any entity collision) can snap a branch off, popping it into Chorus Fruit. Its fruit teleports like wild chorus but twice the range: unreliable, the opposite of Stabilised Chorus.
- **Drops:** Chorus Fruit; the flower drops a vanilla Chorus Flower (it grows normal chorus elsewhere).
- **Fit:** the three chorus kinds now read as the three spheres. Stabilised (dragon), Brittle (decaying), wild (void).

### Tear Seep
- **Look:** cracked end stone with a dark, wet crack down the middle and a slow drip of void-tear particles from its underside.
- **Where:** the Margin, at the sites of decayed First wells; also rarely in the Wastes near void-tear pools.
- **Behaviour:** like pointed dripstone over a cauldron: a cauldron placed under a Tear Seep fills with Void Tears over time (rate in config). The seep itself never runs dry and can't be moved: mining it leaves plain end stone.
- **Drops:** end stone; nothing else, even with Silk Touch.
- **Fit:** a slow, renewable Void Tears source for a base that can't sit next to a pool. Uses a vanilla mechanic players already know. It is the visible remains of a dead well, per the lore that wells decay to void tears.

### Bleached Coral at the edge
No new block: the Margin is where bleached Domain Coral and Bleached Coral Drift (above) collect after a clearance. Placement only.

## End Wastes (between clusters, the cold zone)

The Wastes should stay the vanilla End: sparse islands, the default biome. Three additions only, and all of them sit where players rarely look closely (undersides, edges, pool rims), so the surface stays empty.

### Void Lichen
- **Look:** flat, pale grey-violet lichen, the colour of end stone in shadow. Non-glowing. Face-attached, like glow lichen.
- **Where:** island undersides and the shaded faces of overhangs, never on top surfaces.
- **Behaviour:** inert. Spreads very slowly in darkness on end stone. Shears harvest it.
- **Drops:** itself with shears; nothing otherwise.
- **Fit:** an island seen from below or from the side stops looking like a flat-shaded blob. It's the cheapest possible change that makes the Wastes read as old.

### Tear Glass
- **Look:** a dark, smoky violet translucent crust, like tinted glass with tiny bubbles. A retint of tinted glass.
- **Where:** around the rims of void-tear pools, where tears dried and crusted.
- **Behaviour:** blocks light like tinted glass. Breaks like glass.
- **Drops:** nothing without Silk Touch; itself with Silk Touch. Also crafted by smelting a Void Tears bucket in a furnace (returns the bucket).
- **Fit:** a building glass that tells you where it came from. The Wastes' only decorative block.

### Weathered End Stone
- **Look:** pitted, slightly darker end stone. Retint.
- **Where:** exposed island edges and the rims of the void-tear ocean, in a band one to three blocks deep.
- **Behaviour:** inert. Crafts back into end stone bricks like end stone.
- **Drops:** itself.
- **Fit:** gives edges a visible rim so the shape of an island reads from a distance, which also helps navigation over the void.

## Crystal Shelf (outer Wastes, low gravity)

The Shelf already has a strong look: big crystal formations and a Drift Crystal at the heart of each low-gravity pocket. It needs a small scale and something that uses the gravity field.

### Shelf Crystal Buds
- **Look:** small, medium and large crystal buds, the same as amethyst buds in shape but in the Shelf crystal's pale cyan-white.
- **Where:** on the faces of large Shelf formations.
- **Behaviour:** grow one stage per random tick chance, but only inside a natural Drift Crystal's field. Outside a field they stop growing. The field is the "budding" condition, so no new budding block is needed.
- **Drops:** a fully grown cluster drops 1–2 Shelf Crystal (the existing block); smaller buds drop nothing without Silk Touch.
- **Fit:** the amethyst geode mechanic, but tied to the place, so farming it means building near a wild Drift Crystal in the outer Wastes.

### Suspended End Stone
- **Look:** end stone with a faint cyan rim, as if lit from below.
- **Where:** generated hovering in mid-air inside every Drift field, in small loose clusters around the crystal.
- **Behaviour:** falls like sand anywhere else. Inside a natural Drift Crystal's field it hangs in place where it is placed. The tooltip says so in one line.
- **Drops:** itself.
- **Fit:** makes the low-gravity pocket visible from a distance before you fly into it, and gives builders a reason to build floating things at a Shelf without a mod-wide "floating block".

### Shelf Glass building set
- **Look:** clear glass with a faint prism edge in the Shelf crystal's colour.
- **Where:** crafted only: four Shelf Crystal make four Shelf Glass; panes as usual.
- **Behaviour:** like glass, but light passing through casts no shade (light level not reduced), so it suits Shelf builds.
- **Drops:** itself without Silk Touch (unlike glass), because the crystal is finite.
- **Fit:** the payoff for farming buds. Exception to rule 4: a new block set.

## Void Kelp Forest (deep Wastes, the strange zone)

The Forest already reads well: teal tendrils hanging from the undersides of islands. What's missing is the Drifters' side of it. The Forest is their habitat, so the new blocks are about them.

### Drifter Roe
- **Look:** a cluster of dark, glassy teal spheres with a faint pale point of light in each, clinging to a tendril.
- **Where:** on the lower ends of Void Tendrils, wherever they dip into void tears.
- **Behaviour:** if the roe is in or touching void tears, it hatches into one to three small Void Drifters over a few in-game days. Out of void tears, it slowly dries and then pops into nothing. Small Drifters fed to frogs make Void Froglights, which closes the loop the plan already describes.
- **Drops:** itself with Silk Touch; nothing otherwise.
- **Fit:** gives the End's "fish" a life cycle a player can farm, without a new breeding item.

### Tendril Pods
- **Look:** small, glowing teal pods hanging in a short chain from a tendril. The cave-vines glow berry layout, in the tendril palette.
- **Where:** on Void Tendrils in the Forest, sparse.
- **Behaviour:** light level 10. Shears take the whole chain as a block that can be hung from any ceiling. Not edible.
- **Drops:** itself with shears.
- **Fit:** the only natural light source in the deep Wastes, so the Forest glows teal in the black from far off, matching its biome fog.

### Tendril Mat
- **Look:** a dense, root-like matted block in the tendrils' dark teal.
- **Where:** where tendrils root on the underside of islands in the Forest.
- **Behaviour:** like a hay bale for falls: landing on it cuts fall damage by 80%. Axe-mined, flammable.
- **Drops:** itself.
- **Fit:** the deep Wastes are where a player is most likely to fall. A soft block there is a small mercy that reads as part of the ecology, and it lets builders make safe landings for their own island bases.

## Domain features that already exist

Two loose ends from the bestiary are resolved here so they don't need their own decision later.

- **Chain Post drops** (bestiary: "Nothing, or a chain-link decorative block (open)"): a broken post drops one to three vanilla Chains. No new block. A domain clearing crumbles posts into nothing, so this only happens when a player breaks one.
- **Well Heart**: unchanged. No new blocks around the well; Tear Seep covers a well that has died.

## Inverted Shelf (deferred biome)

No new blocks until the biome is built. When it is, it reuses Void Lichen on its ceiling side, Suspended End Stone (which here hangs in an inverted field), and Tendril Pods growing upward. Nothing new should be needed.

## Summary

| Biome | New blocks | Drops something new? |
| --- | --- | --- |
| Chorus Grove | Chorus Litter, Breathbloom, Perch-worn End Stone, Chorus Pith set, Coral Fans, Bleached Coral Drift | No (Pith set is blocks) |
| First Margin | Sculk Veins, Brittle Chorus, Tear Seep | No |
| End Wastes | Void Lichen, Tear Glass, Weathered End Stone | No |
| Crystal Shelf | Shelf Crystal Buds, Suspended End Stone, Shelf Glass set | No (Glass set is blocks) |
| Void Kelp Forest | Drifter Roe, Tendril Pods, Tendril Mat | No |
| Domain features | Chain Post drops vanilla chains | No |

18 new blocks, two of which are small building sets (Chorus Pith and Shelf Glass, each with stairs, slabs, walls or panes). No new items beyond the blocks themselves.

## Suggested build order

Cheapest and most visible first, so each step changes how the world reads:

1. **Undersides and edges:** Void Lichen, Weathered End Stone, Tendril Pods. Retints and world-gen only; every biome looks better from below.
2. **Grove floor:** Chorus Litter, Perch-worn End Stone, Coral Fans.
3. **Behaviour blocks:** Breathbloom (reads breath clouds), Brittle Chorus, Tear Seep (cauldron fill).
4. **Ecology loops:** Sculk Veins (First movement), Drifter Roe (Drifter hatching), Shelf Crystal Buds and Suspended End Stone (Drift fields).
5. **Building sets:** Chorus Pith, Tear Glass, Shelf Glass, Tendril Mat.
6. **Chain Post drops:** a loot table change.

Each step is a self-contained PR with a game test per behaviour block and a client screenshot tour of the biome, like the M6 tours.

## Compatibility notes

- **JEI / REI:** Tear Glass smelting, Shelf Glass, the Chorus Pith set and the cauldron fill under a Tear Seep need recipe or info entries. Breathbloom's bottle-of-breath spread and Drifter Roe hatching get an info page each.
- **Jade:** Breathbloom (open or closed and why), Drifter Roe (hatch progress or drying), Shelf Crystal Buds (growing or stopped: outside a field) and Sculk Veins (spreading or receding) each get a one-line Jade tip. That is the only place any state is shown as text.
- **Creative tab:** all of it goes in the mod's existing tab, grouped by biome.
- **Sound:** docs/16-sound.md applies. Breathbloom opening and Drifter Roe hatching each need a short cue; everything else uses vanilla stone, glass, lichen and vine sounds.
