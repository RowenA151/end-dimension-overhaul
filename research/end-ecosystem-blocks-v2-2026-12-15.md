# End ecosystem: flora, blocks, creatures, caves, keys and the Wastes (v2)

_Design writeup, 2026-12-15. Replaces research/flora-and-blocks-2026-12-15.md (v1). Proposal only: nothing here is built or in the plan yet. A separate agent reviewed it against the plan, the decision log and the code, and its findings are folded in._

v1 proposed blocks biome by biome, and several were decoration. Rowen's notes on it set the rules for this version:

1. **Almost nothing is just flair.** Nearly every block has a use.
2. **New materials are fine, new crafting materials generally aren't.** A chorus wood is fine. Avoid a new ore for now (Rowen, 2026-12-15: don't rule out an End ore or armour forever, just not today).
3. **Blocks say what they are, look good and are useful.**
4. **Design from the ecosystem.** Tie blocks to the mobs that are built or planned, give them real interactions, and add mobs where a niche is empty. A leaping mount was wanted; the Vaulter that answered it was cut later (below).

The earlier rules still hold: the vanilla End palette (end stone, purpur, chorus, obsidian, black void), the tonal gradient (domains lively, Wastes cold and sparse, deep Wastes strange), nothing cute (the Sift owns that), behaviour shows state with no GUI, one-line tooltips, world gen thread-safe, every number in config.

## The food web

Each line links something that exists to something this writeup adds. **Bold** marks the new part.

| Source | What happens | Who uses it |
| --- | --- | --- |
| Cluster dragon | Flies and perches over its domain | **Breathblooms** open and glow when it's near, and feed Grazers |
| Breath Grazers | Puff breath clouds as they feed (built) | Domain Coral already grows toward those clouds, so a Grazer pen is already a coral farm |
| Domain Coral | **Fans** glow and give Coral Dust; coral bleaches when moved out of a domain | Potion of Ascent (dust); **bleached coral grinds to bone meal** |
| Chorus plants | **Drop Chorus Litter when broken** | Players press it into **Chorus Planks** and charcoal |
| **Chorus Crawler hives** | Crawlers grow chorus, turn it into Stabilised Chorus outside domains, fill the hive and drop litter | Players shear Stabilised Chorus Fruit and collect the litter; **Tear Frogs** eat nymphs |
| Large chorus trees | Trunk of **Chorus Pith**, amethyst core | The End's only log; **Wyrms coil in their crowns**, so shed membrane collects under them |
| Void tears | The Drifters' medium | Void Tendrils hang into it and **become climbable**; **Tendril Pods** lure Drifters and breed them |
| Drift Crystal field | Low gravity | **Shelf Crystal Buds** grow only here; **Suspended End Stone** floats only here |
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
- **Use:** building in mid-air inside a field: bridges, stepping stones and floating platforms with no scaffolding.
- **Drops:** itself.

### Gravity

Rowen (2026-12-15): the low-gravity zones are "really fricking cool", and more gravity play could be great: things that change it, and maybe a potion, possibly tied into Jump Boost. Today gravity is one mechanic: a natural Drift Crystal on the Shelf holds a sphere where living things get reduced `generic.gravity` and take no fall damage. A placed crystal is only a lamp. docs/11's rule is that gravity comes in bounded volumes, never biome-wide, and stays out of domains.

#### Places: fields you can make
- **Heart-powered Drift Crystals** (Rowen's idea): a placed Dragon Heart powers placed Drift Crystals within its zone, so they hold a field there too. A player's own Heart-kept base gets a low-gravity pocket for floating builds (with Suspended End Stone) and easy climbing. **Rule clash to settle:** docs/11 keeps gravity out of domains, and a Heart's zone is a small domain. The way through: the rule protects natural domains from surprises; a field a player built on purpose, at home, isn't a surprise. Open questions: how many crystals one Heart powers (suggest 3, config), and a smaller field than a natural one (suggest half the radius).
- **Any orientation** (Rowen, 2026-12-15): Drift Crystals and Shelf Crystal Buds place on floors, walls and ceilings, facing out from the block they're on, like amethyst buds and end rods. A crystal's field is a sphere either way, so orientation is about building, not behaviour.
- **Redstone control:** a powered Drift Crystal, natural or Heart-powered, switches its field off while it gets a redstone signal. Lifts, drop shafts and traps built from one crystal and a lever.
- **Inverted fields** (the deferred Inverted Shelf biome): its crystals reverse gravity instead of reducing it. Natural only, deep Wastes only, so reversed gravity stays a thing you find, not a thing you build.

#### Potions: gravity you carry
Two potions, brewed from things that already exist, so no new material:

| Potion | Brew | Effect | Why it's useful |
| --- | --- | --- | --- |
| **Potion of Drifting** | Potion of Leaping + Shelf Crystal | Gravity reduced (about a third at level I, more at II), no fall damage while it lasts, higher and longer jumps. Works in every dimension | A portable Drift field: crossing gaps, climbing, building at height, escaping a fall |
| **Potion of Weight** | Potion of Drifting + Fermented Spider Eye | Gravity increased, knockback resisted, levitation shortened. You fall faster and can't jump as high | The End's knockback and levitation are what throw you off islands: shulkers, the Custodian, Endermen near edges. Weight keeps you on the ground |

- **Tied into Jump Boost, not replacing it:** Drifting is brewed from Leaping, so it's Jump Boost's End upgrade. Replacing Jump Boost outright would change vanilla brewing for everyone and break other mods' recipes, so that's not recommended.
- **The Brewer and the Ingestor:** a Brewer fed a Shelf Crystal brews Drifting directly (its usual one-ingredient rule). An Ingestor can be seeded with Shelf Crystal to cultivate it.
- **Overlap with existing potions:**
  - *Slow Falling* (vanilla, Phantom Membrane) only slows falls. Drifting also lightens jumps and movement.
  - *Potion of Ascent* (built) is travel: one launch to the cloud layer, then glide. Drifting is moving and building around where you are. They stack: Ascent up, Drifting to land soft.
  - *Dimensional Phase* moves you between dimensions; no overlap.
  - *Levitation* (shulkers) forces you up. Weight shortens it; Drifting doesn't.

#### Mobs and gravity
- **Tear Cube:** bounces higher in a field and lands softly, so cube fights there are wilder.
- **Lith:** rides through fields unchanged; it's how you reach an island too far to drift to.
- **Projectiles:** arrows and thrown items arc flatter inside a field. Long shots across a Shelf pocket work. This needs its own code (projectiles don't use the gravity attribute).

**Recommendation:** build in this order: Heart-powered crystals with the redstone switch (small, uses what's built), then the Potion of Drifting and the Potion of Weight, then the Inverted Shelf when that biome is built. Projectile gravity last, if a playtest shows it's missed.

### A violet colour grade (Rowen likes it, undecided)
_Rowen, 2026-12-15 (later): First-sight needs more design to be useful. It and the violet grade are parked under "Ideas to expand on" in [docs/19-maybes-reworked.md](../docs/19-maybes-reworked.md)._

A mod clash on Rowen's test install turned the End's sky deep violet and its end stone a dark olive, with the chorus and crystals reading cold teal against it. It was a bug, but it looked good. Two ways to use it on purpose:
- **A rare deep-Wastes biome**, the far edge of the tonal gradient: violet sky and fog, and a darker, olive-tinted end stone variant as the ground. The strangest-looking place in the End, where the Onlooker and the Lith are most common. Needs the mod's sky renderer to take a per-biome tint, plus one retextured end stone block.
- **A domain-state grade:** the sky shifts toward that violet when a domain has just died, before the First come back, then fades over days. It reads the domain's state at a glance with no UI, like the coral does.

- **First-sight** (Rowen's extension): an effect that lets the player see the End the way the First do. The world takes the violet grade, and things hidden from ordinary eyes show:
  - **Source:** drinking a bottle of First Liquid gives 90 seconds (config). First Liquid is scarce and needed for Spatial Anchoring and the respawn anchor, so every look costs something real. A Bottled Void Mote released while you have it extends it.
  - **What it shows:**
    - **Void Motes are the lights of something bigger.** A drifting cluster of motes is the glowing tips of one tall, thin creature, the **Bearer**, walking slowly through the Wastes. Out of First-sight you see only its lights. In it you see the whole body, and that it walks toward the nearest First Liquid source, so following a Bearer is following the way to a well.
    - **Lith lanes** show as faint lines between islands, so you can find a ferry's route before it arrives.
    - **What an Onlooker holds** for you shows as a dim glow in the eye.
    - **Dimensional Tears** show a glimpse of the Dead Lattice room they'd open, before you spend a Rift Gate on one.
  - **Use:** finding things. Wells, lanes, which tear is worth framing, and whether an Onlooker still holds your XP. Nothing in First-sight is combat power.
  - **Cost to build:** a client post-process tint, a client-only render of the Bearer's body around existing motes, and the reveal flags on a few renderers. No new server mob: the Bearer is the Mote cluster, drawn differently.

All three are cheap next to new creatures. Rowen's call; nothing's decided.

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
  - **Food:** edible like glow berries (2 hunger).
- **Note:** small and large Drifters are fixed kinds in the code, so pods don't grow a small one into a large one.

### Tendril Mat
- **Look:** a dense, root-matted block in dark teal.
- **Where:** on the top surfaces of Forest islands, above where tendrils hang below. Also crafted from four Void Tendrils.
- **Use:** a soft landing: it cuts fall damage by 80%, the same as a hay bale. Hay needs wheat from home; the mat is the End's own.
- **Drops:** itself.

The Drifter Roe from earlier drafts is cut. Small Drifters already spawn and can be caught in a bucket, and wild ones fade away (the ethereal rule), so roe added nothing.

## Cut: the Vaulter (leaping mount)
_Rowen, 2026-12-15 (later): the idea is wanted back with a body that belongs to the End. The new Vaulter (three legs, no head) is in [docs/19-maybes-reworked.md](../docs/19-maybes-reworked.md)._

Rowen (2026-12-15): "The vaulter is a solid idea but I don't like its visuals at all rewor[k] it entirely or remove it we have a lot of ridable things." It's removed. The mounts that are left each have a job no other mount has. The Drifter crosses the void ocean, the Lith carries you on set routes between islands (and now runs to a timetable), and the Elder Wyrm, if it's built, flies you up inside a domain. The island-to-island gap the Vaulter filled is the Lith's now. If a leaping mount comes back later, it should be a new design rather than a reskin of this one.

## Reinstated mob: the Chorus Crawler (the chorus hive)
_Sphere 2 · Passive · Proposed (reinstated 2026-12-15)_. Rowen brought it back: "it could do a lot of interesting things".

**Why it was cut, and how this version answers it.** The plan cut it on 2026-12-14 (decision log) for tone: a tameable pet on a fruit-on-a-stick that fetched your dropped items read as whimsy, and its Ender Pearl self-planting added items and a tree loop. This version keeps the creature and drops all of that. It can't be tamed, has no stick, fetches nothing and plants no trees, so large chorus trees stay worldgen-only. What's left is a cold, insect-like colony animal that works chorus the way bees work flowers, and it gives players something the End doesn't have yet: a way to farm chorus without cutting it down, and Stabilised Chorus outside a domain.

**Look.** Hand-sized, segmented and many-legged, with a husk the pale purple of popped chorus and a faint violet glow along its joints. It doesn't walk between plants; it flickers from stalk to stalk in short chorus-fruit hops (up to 8 blocks), with the vanilla chorus teleport sound turned down. When it's carrying a load its abdomen swells and glows brighter. Never cute: no eyes to speak of, and it ignores players.

**Lore fit.** The original field notes already said its phasing is "an imprecise absorption of the chorus plant's dimensional adjacency". This version takes that literally: a Crawler eats the instability out of chorus. That's why a plant it tends settles down, the same as chorus does in a dragon's stable space.

### The hive (Rowen's idea: "a hive like bees")
- **Chorus Nest (natural):** a hollow knot of chorus husk that generates on chorus plants in Chorus Groves and, more rarely, in the Wastes, with 2 or 3 Crawlers inside. It's how players find them.
- **Chorus Hive (crafted):** six Chorus Planks around three Popped Chorus Fruit. No new crafting material. Placed within 16 blocks of chorus, it draws in Crawlers from a nest or a wild colony nearby.
- **Capacity:** 3 Crawlers (config). Like bees, they live in it and persist, which makes a hive one of the exceptions to the ethereal rule, along with leashed Grazers and tamed Drifters (docs/12 updated). A nest's Crawlers are stored in its block entity, never as saved entities: they come out only while a player is near and fade like other ambient End creatures if they wander off. Wild Crawlers with no hive fade too.
- **Moving one:** Silk Touch takes a nest or hive with its Crawlers inside, as with bee nests.

### What a Crawler does all day
Rowen offered four ideas, and they fit together as one cycle:
1. **It fertilises chorus.** A Crawler leaves the hive, hops to a chorus plant in range, and feeds. Each feed counts as a growth step for a chorus flower on that plant, the way a bee grows crops. A hive makes chorus grow much faster.
2. **It stabilises chorus.** Every few feeds (4, config) on the same plant, one block of it turns into Stabilised Chorus, working up from the base. Converted flowers come out ripe, since the built Stabilised flower grows a fixed candelabra from End Stone and can't continue a wild shape. New stable growth comes only from a chorus flower planted on End Stone within a hive's range: while the hive tends it, it grows as Stabilised Chorus with no domain. Untended for 3 days (config), it stops growing; it doesn't revert. This is new: today Stabilised Chorus only grows inside an active domain or a Heart's zone. Converted stems carry a `tended` state and drop plain Chorus Fruit when broken, so the only way to get Stabilised Chorus Fruit outside a domain is to shear the hive. Otherwise a converted wild plant could be chopped down for a pile of fruit.
3. **It fills up.** Each feed fills the Crawler a little. Full, it swells and glows, hops home and deposits its load, which raises the hive's fill level (0 to 5, shown by the hive's texture, like a beehive's honey level).
4. **It drops what it chews.** It drops Chorus Litter under the plants it feeds on now and then, so a hive keeps a carpet of litter around it to collect for fuel and planks.

### Harvesting
- **Full hive, shears:** 2 to 4 chorus fruit. They come out as **Stabilised Chorus Fruit** if the Crawlers filled up on Stabilised Chorus blocks, otherwise as plain Chorus Fruit. What counts is the block they fed on, not where the hive stands. The hive drops to level 0. Reliable teleport fruit is the real reward, and it no longer needs a dragon alive.
- **Calming:** harvest while Crawlers are home and they phase out and scatter to the nearest chorus, not coming back for a day (config). A lit campfire under the hive keeps them calm, much as it keeps bees from getting angry. Charcoal from Chorus Litter makes that campfire in the End.
- **Killing for the haul (Rowen's idea):** a full Crawler killed drops what it was carrying, 1 or 2 fruit of whichever kind it fed on, plus Chorus Litter. Killing an empty one gives litter only. It's a choice: the quick haul now, or the hive's steady output.

### Breeding and young
- Feed two Crawlers a Chorus Flower each and they make a **nymph**: small, pale and slow to phase, it stays near the hive for a day before it works. A hive with room takes it in.
- Tear Frogs eat nymphs, the same as Seam Crawler hatchlings, so a pond near a hive is a mistake.

### Ties to the rest of the ecosystem
- **Chorus Litter and wood:** a hive is a litter source that doesn't need anyone to break chorus. Hives are crafted from Chorus Planks, and the campfire that calms them burns litter charcoal.
- **Gravity:** inside a Drift field a Crawler's hop doubles (16 blocks), so one hive covers the scattered chorus on Shelf islands. (Chorus can't root on Suspended End Stone, so there are no floating gardens without an extra End Stone tag; not proposed.)
- **Breath Grazers:** Crawlers fill up twice as fast for a minute after a Grazer's breath cloud drifts over the hive. A Grazer pen beside the hive speeds it up, and that's one more reason to keep a herd.
- **The First:** Crawlers are Sphere 2, corruption. They never settle within a First village's range, and they leave if a First comes within 8 blocks of the hive. The First's own chorus stays wild, which fits their bare lands.
- **Endermen:** Endermen that pick up chorus never take a block a Crawler is feeding on.
- **The dragon:** inside a domain, flowers planted on End Stone already grow stabilised, so a hive there mostly speeds growth (old wild chorus in a domain is still plain chorus until the hive converts it). Hives are worth most in the Wastes, which keeps them from being a domain-only farm.

### Why this isn't a repeat of other mobs
Nothing else grows chorus, and nothing makes Stabilised Chorus outside a domain. The Brewer makes potions. The Ingestor can also cultivate Stabilised Chorus Fruit, but only inside a domain and from a seed; the hive is the slow route out in the Wastes, so both stay. The Seam Crawler is a cave spider and makes string. The names are close, so the Seam Crawler could be renamed (for example, Seam Stalker) if that bothers Rowen.

### Config
`crawler.hiveCapacity` 3, `crawler.hopRange` 8 (doubled in Drift fields), `crawler.feedsToStabilise` 4, `crawler.untendedDays` 3, `crawler.fillLevels` 5, `crawler.scatterTicks` 24000, `crawler.villageRange` (the village's own range), `crawler.nestChanceGrove` / `nestChanceWastes`.

### Building it
- A `ChorusHiveBlock` and `ChorusHiveBlockEntity` modelled on vanilla's `BeehiveBlock` and `BeehiveBlockEntity`: occupants are stored as NBT, released and taken back. Fill level is a block state.
- Stabilising works by swapping chorus plant and chorus flower blocks for the existing `StabilisedChorusPlantBlock` and `StabilisedChorusFlowerBlock`, keeping their connections. The flower's domain check also passes for a flower tended within the last `untendedDays` (one timestamp on a chunk attachment, so there's no ticking per block).
- Nests are their own placed feature that runs after vanilla's chorus (`ChorusPlantFeature` has no tree decorators), staying inside the chunk being generated. Occupants go into block-entity NBT and no entities spawn during world gen, so it's C2ME safe.
- Model: GeckoLib, with idle cling, feed, phase out and in, swollen state, and a nymph. Tooltip for the hive: "Chorus Crawlers live here. Shears when full."

## New mobs: the Tear Frog and the Tear Cube

Rowen asked for something frog-like and something like a magma cube. The two are one pair, the way vanilla's frog and magma cube are: the frog eats the small cube and leaves a light. Both live at the void-tear pools and in the Kelp Forest, so they fill the space between the Drifters below and the islands above.

### Tear Frog
_Sphere 2 · Passive · Proposed_ — Frogs that came through a portal long ago and adapted to void tears.

- **Look:** the vanilla frog's build, stretched: longer hind legs, a narrow head, skin like dark glass with the void visible inside (the same trick as the Drifter), and two small Enderman-violet eyes. Three variants by where they hatch: violet (Chorus Grove), teal (Kelp Forest), pale grey (Wastes and Shelf). Not cute: still, watchful, wrong-proportioned.
- **Habitat:** rims of void-tear pools (Wastes pools and the pools in decaying cities) and the Kelp Forest. Small groups of two or three.
- **Behaviour:** sits at pool edges, swims in void tears, and leaps between pool rims. Its tongue takes **small Tear Cubes**. It leaves Endermites alone: a cluster of mites at a gate is the built warning that the gate is wearing out, and mites are the renewable Eye of Ender source.
- **Uses:**
  - **Void Froglight:** a Tear Frog that eats a small Tear Cube leaves a Void Froglight in its variant's colour, giving three froglights. They're the End's best natural light: no torches, no fuel. (The plan's vanilla-frog route, an Overworld frog eating a small Drifter, stays as a second way and gives the pale froglight.)
  - **Breeding:** Tendril Pods. Frogspawn is laid in void tears, and tadpoles go in a Bucket of Void Tears like vanilla tadpoles in water.
- **Drops:** nothing but XP.
- **Persistence:** wild frogs follow the ethereal rule and fade. Bred frogs and bucketed tadpoles persist, the same as tamed Drifters.

### Tear Cube
_Sphere 2 · Hostile · Proposed_ — A hopping cube of void tears that pulled itself out of a pool.

- **Look:** a translucent, dark violet cube with a slowly turning black core, dripping. It stretches when it hops, like a magma cube. Big, medium and small sizes.
- **Habitat:** surfaces of void-tear pools and island edges in the Kelp Forest and the Wastes. Rare and alone, so the Wastes stay quiet.
- **Behaviour:** hops at players and bites on contact. Splits into smaller cubes when killed, like a magma cube. **Its hit can shift you:** a contact hit has a chance (config) to shove the player 2 to 4 blocks sideways in a straight line, through open air only: never through a wall, and it stops short of any edge, so it never drops you into the void. It's a disorienting fight on a narrow island without ever being a cheap death.
- **Drops:** the smallest size drops a Bottle of Void Tears now and then (the existing item), so the cube is a second, small tears source in the End. Larger sizes drop nothing; they split.
- **Ecosystem:** small cubes are Tear Frog food, and that's how Void Froglights are made. Like a magma cube farm, a cube-and-frog setup gives lights.
- **Why it isn't a slime reskin:** the teleporting hit and the void-tear core tie it to the End's rules (dimensional permeability, void tears). Splitting and hopping borrow vanilla's mechanics so players read it at a glance.

## Decaying End Cities keep shulkers, cracked or shellless

Rowen (2026-12-15): decaying cities should still have shulkers, with cracked shells or none. Today they generate with **no** shulkers (decision log, step 26: "shellless shulkers come with the creature pass"), and Shellless Shulkers are never placed by world gen. They only appear when a shulker sheds. The proposal:

- **Placement:** a decaying city's shulker markers keep their shulkers instead of dropping them. Each rolls (config): about half stay shelled (with the existing poor aim outside domains, 37w), and about half spawn as Shellless Shulkers. Where a Shellless one sits, the floor beside it is scuffed purpur, with no loose shell: dropped items despawn, and decaying-city loot is never item entities (docs/10).
- **Cracked-shell look:** a shelled shulker in a decaying city wears a cracked shell texture. It's the same entity and behaviour, and the texture shows how close it is to shedding. When it sheds (as built), it drops a Cracked Shulker Shell as it does today.
- **Why:** the decaying city stops being empty, its loot stays guarded, and the shell states tell its age without any text. It's a world-gen change plus one texture, sent to the mod build thread.

### Other gaps checked
- **Void-tear pools:** filled by the Tear Frog and the Tear Cube (above).
- **Crystal Shelf:** no creature lives there. Void Motes already rise around Drift Crystals,, and Shelf Crystal Buds give the Shelf a reason to visit. No new mob, so the outer Wastes stay empty.
- **End Wastes:** deliberately sparse (the First, Peeled, Hollow, Drifters below). No new mob.
- **Kelp Forest:** the Drifter is the niche. The Tear Frog and Tear Cube live at its edges, and neither hunts Drifters.

## Under the islands: End caves and the Seam Crawler

Rowen (2026-12-15) asked for End caves with amethyst and other ores, and spider-like creatures crawling around them.

### End caves
- **Where:** inside the big islands only, cut as noise caves in the island density function wherever an island is thick enough (thread-safe, no `ServerLevel`): each cluster's central island, the large satellites, and the biggest Wastes islands. Small and ragged islands stay solid, so a cave is always something you go into, never a hole that drops you out the bottom. Entrances are cracks in the island's side and underside, so the surface keeps its vanilla look.
- **Shape:** narrow, tall fissures and a few rounded chambers, quieter and darker than Overworld caves. No lava, no water, no aquifers. The floors of the deepest chambers hold small void-tear pools.
- **What's in the walls** (all existing materials, no new ore):
  - **Amethyst geodes** with end stone shells instead of smooth basalt: the vanilla geode, reshelled. The End's amethyst source, alongside the core of the large chorus trees.
  - **Obsidian and Crying Obsidian veins.** Crying Obsidian frames Dimensional Tears and goes into the Rift Gate recipe. It stays gettable without the End (ruined portals), and the caves add a source inside it.
  - **Old First carvings** on the walls of the deepest chambers: a lore beat only, no sculk. Natural sculk would undercut two rules, that sculk comes only from the First (their trails, and First Liquid poured near an XP Altar) and that the XP Altar runs dry unless players feed it sculk.
- _2026-12-15 (later): Pinstone, a rock mined and used as it is, is designed for these caves; see [docs/19-maybes-reworked.md](../docs/19-maybes-reworked.md)._
- **No new ore, on purpose.** Rowen's rule is no new ore unless it's needed, and End-stone versions of iron or gold would make the End feel like the Overworld. If the End ever gets an ingot gear tier, these caves are where its ore would go, and nowhere else.
- **Engine note:** noise caves rather than carvers, because carvers come from biome lists and can't see island thickness. The island generator work (PR 82) owns that density function, so this lands after it.

### Seam Crawler
_Sphere 2 · Hostile · Proposed_ — A pale, long-legged crawler that waits on the walls of End caves.

- **Look:** a flat body the colour of end stone in shadow, on six long legs jointed twice, too thin for its size. No visible eyes; a row of faint violet slits along the front. Moves in short, jerky bursts and freezes between them. An insect more than a spider, so it doesn't step on the Sift's fossil-desert look. Creepy, never cute.
- **Habitat:** End caves only. Never on the surface.
- **Behaviour:**
  - **Wall climber:** climbs walls like a vanilla spider and waits at the top of fissures, then drops onto players passing below. No phasing: that's a First trait, and engine-hostile.
  - **Light-shy:** it won't enter light level 10 or brighter. Void Froglights and torches make a cave safe, which ties back to the Tear Frog.
- **Farming:**
  - **Crawler Sacs** are a block found stuck to cave walls. A sac hatches a Seam Crawler now and then (config) while it's dark and a player is near: a natural spawner. Breaking it gives nothing; Silk Touch moves it.
  - **Drops:** String, 0 to 2. The End has no string source today, and string means bows, crossbows, wool and fishing rods without trips home. A dark sac room is the End's string farm.
- **Interactions:** Tear Frogs take newly hatched Crawlers while they're small. Void Motes avoid caves, so motes are never a lit path down.

## Keys for the vaults

Rowen noted that structures have vaults but no keys. The code (2026-12-15) shows:

| Vault | Where | Key today | Problem |
| --- | --- | --- | --- |
| Threshold Ruin | Overworld satellite ruin | Trial Key, from the Threshold Keeper | Works |
| Eyrie Vault | Under each dragon's perch | Dragon Scale, from the kill | Works |
| Domain End City vaults (every city chest) | Live domains | **Shulker Shell** | Nothing says a shell is the key. Shulkers drop a shell half the time (plus Looting), and the vaults give some shells back, but a big city has more vaults than its shulkers give keys, and every shell used is one not spent on a shulker box or a Rift Gate |
| Cracked Vault | Decaying cities, Dead Lattice rooms | None: opens by hand | Looks like a locked vault, so players assume it needs a key |

So the real gap is the Domain End City. docs/10 already allows a vault to be "opened by structure completion", but nothing in the code does that yet. Rowen asked for it (2026-12-15): a vault that opens once you've killed the mobs around it. That becomes the fix, with a tough elite guard (the Custodian, not a boss) on the city's best vault.

### Guarded Vault (clear the guards, the vault opens)
- **What:** a new vault block on vanilla vault art, with chains across its face while sealed. When it generates, it records the hostile mobs placed near it (in a city, the shulkers in its room). While any of them lives, it stays sealed and a right-click only rattles the chains.
- **Opening:** when the last guard dies, the chains fall and it opens: once for each player, by hand, ejecting its loot like a vault. No key and no screen. It stays open after that, so a second player, or one who comes later, gets their roll too.
- **Guards that leave:** a guard that sheds into a Shellless Shulker still counts as a guard. One that's gone some other way, unloaded or despawned, stops counting, so a vault can never stay sealed for good.
- **Where:** every Domain End City vault, in place of the Shulker Shell lock, so shells go back to shulker boxes and Rift Gates. The same block suits any later structure with guards: Dead Lattice rooms, End caves, ruins.
- **Code-ready:** this one is small and sits on the vault and Cracked Vault code already built. It's queued with the build thread.

### The Custodian (city elite, not a boss)
_Superseded 2026-12-15: Rowen wanted a creature, not a construct. The Custodian is now a First the city finished corrupting; see [docs/19-maybes-reworked.md](../docs/19-maybes-reworked.md). The vault rules below still hold._

Rowen (2026-12-15) doesn't love boss fights. So the Custodian isn't one: no boss bar, no phases, no arena, no cutscene. It's a high-level guard, a tough version of what the city already has, and the top vault's only guard.

- **What:** a construct of purpur and shulker shell, built by the First as part of their last work, like the city itself. Not a dragon and not a shulker.
- **Where:** one per Domain City, in the room at the top of the city's tallest tower, standing beside the city's **top vault** (a Guarded Vault whose guard is the Custodian). Indoors, so a fight never happens on an open roof over the void.
- **Look:** a tall, narrow figure whose torso is a stack of four shulker shells. Purpur limbs, end rods for fingers, no head; a slow-turning shulker eye in the top shell.
- **How it fights:** one clear rule a player can read. Its shells are closed while it walks toward you, and closed shells take almost no damage from the front. When it stops to fire, its shells open, and it fires a short burst of shulker bullets (levitation, but indoors with a ceiling, so it's never a death sentence). Hit it while it's open, or flank it. It's slow, has a lot of health (80, config), and drops its guard at close range, so a shield and patience win. Pinning does nothing special to it: it doesn't teleport.
- **Once per city:** killed, it stays dead; the top vault then opens once for each player, like every Guarded Vault. The trial-chamber re-forming from the earlier draft is gone with the boss framing.
- **Reward:** the top vault, with the city's best table and a guaranteed Void Enchantment.
- **When a domain dies:** runtime city decay (built) leaves vaults and the altar as they are today, so this is new work: when a city decays, its Guarded Vaults (the top one included) swap to Cracked Vaults that open by hand, and the Custodian crumbles. Without that a sealed vault could sit in a dead city with no way in.
- **Decaying cities:** no Custodian. Cracked Vaults get a visible broken lock (the front panel hanging open) so nobody hunts for a key.
- **No new key item.** An earlier draft had Spire Keys; the Guarded Vault does the job with less.
- **Not recommended:** a separate trial-chamber structure for keys. A key from one structure that opens another is a fetch chore, and the city already has a story to tell.
- **If Rowen wants an arena later:** the same Custodian could anchor one, but the recommendation is to keep it an elite.

## The First: roles

The First are one entity today, with every behaviour on every member. Rowen asked for variants with pseudo-specialised roles. Each village rolls its roles from a pool; the model is shared, and the role shows in markings, posture and what the First carries. Role is visible in Jade.

| Role | Look | What it does | What changes for the player |
| --- | --- | --- | --- |
| **Wellkeeper** (one per village) | Tallest; carries a bowl of First Liquid | Stands at the Void Well and judges offerings; the Well Heart answers to it | Offerings only count while a Wellkeeper is at the well. If it dies or turns Aberrant, the well goes quiet for a day (config) until another First takes the role |
| **Mender** | Hands stained with crying-obsidian purple | A second place to repair a Broken Rift Gate, besides the XP Altar | Costs one bottle of First Liquid instead of the altar's eight sculk, so it's the same price as seeping sculk at an altar, just paid at the village. The repair still costs, so the altar keeps its job |
| **Gatherer** | Stooped, a faint green shimmer of orbs around its hands | Gathers stray XP orbs near the village that are about to expire (never within 8 blocks of a player, never a player's death drop) and carries them to the well | The well's cooldown on Bottle o' Enchanting offerings is halved. XP is the First's economy (see "The First's lands run on XP") |
| **Wayfinder** | Thin, restless, always facing outward | Walks to Dimensional Tears and Lattice Gates and back | Give it a Bottled Void Mote and it walks you to the nearest Lattice Gate, then returns home |
| **Mourner** | Dark-marked, stands apart | Leads the hunt when an Aberrant appears (today all First hunt) | The Aberrant fight starts with this one; others follow |
| **Elder** (rare, big villages only) | Longest limbs, slowest phase, dim motes always around it | Nothing visible | Offerings in its village roll one step more generous |

The existing rule holds: the First never attack players, and killing any of them makes the village less.

## The First's lands run on XP

Rowen (2026-12-15): the First's lands are desolate. They don't have potions or the things to use them; they run on XP. The Wastes need more creatures, and stranger ones: a gazing eye, odd interactions between mobs, and terrain that's sometimes rougher than normal.

### What changes for the First
- **No potions in First villages.** The End Brewer leaves the First's ecosystem (next section), and the First get a **Gatherer** role instead of a Brewer-keeper (roles table above).
- **XP is their economy.** It already shows: the well takes Bottles o' Enchanting as offerings and answers with First Liquid (with a per-well cooldown). The proposed Mender charges levels, and the Gatherer and the Onlooker (below) make XP something you see moving through the Wastes, not only a number on the hotbar.
- First Liquid stays. It's the First's own substance, not a potion, and it's needed for Spatial Anchoring and the End Respawn Anchor.

### Feeding the XP Altar: First Liquid makes sculk
The XP Altar (built, step 14) repairs a Broken Rift Gate by taking eight sculk or sculk catalyst blocks within 6 blocks of it (`altarSculkCost`, `altarRadius`) and turning them to deepslate. In the code it charges **no levels**, though decision-log line 145 says it "spends levels"; the build thread should settle which is right. Today the only ways to feed it are to dig sculk out of the deep dark or run a vanilla sculk catalyst farm, so an altar runs dry. Rowen's idea (2026-12-15) fits the lore exactly: sculk is First residue, so **First Liquid makes sculk**.
- **How:** use a bottle of First Liquid on a block within an XP Altar's radius. It soaks in and grows **Seeped Sculk** on up to 8 connected solid blocks (config), with sculk veins along the edges. That's one repair's worth of fuel per bottle. Used anywhere else, the bottle does nothing, so it can't spread sculk across the world.
- **Seeped Sculk** is the one new block: it looks like sculk with a faint First-violet sheen, counts as fuel for the altar, and drops nothing when broken, even with Silk Touch. It isn't in the `sculk` fuel list for the End Respawn Anchor, so it can't be turned into anchor charges (sculk gives 1 charge a block, while First Liquid takes 4 bottles a charge, and seeped sculk would otherwise be a 32x shortcut).
- **Where the liquid comes from:** the Void Well. Some of it is paid for in XP (Bottle o' Enchanting offerings, with a cooldown), and some is free: the well refills once a day and its cloud fills a few glass bottles. So a village gives a handful of repairs a day. That's fine for a repair that only comes after six moves of a gate, and the walk between a First village in the End and an altar in the Overworld is the real cost. The bottle count is config (`altar.seepedPerBottle`).
- **What doesn't change:** the First still leave sculk veins as they walk (built). Natural End caves still have no sculk (the caves section). The Mender's repair for one bottle of First Liquid stays, as the shortcut for players already at a village.
- **Building it:** First Liquid's use-on-block hook checks for an altar within radius and places the patch with a small flood fill inside the altar's radius. One new block (Seeped Sculk) and its tag entry in the altar's fuel list.

### First villages need structures
Rowen (2026-12-15): First villages still need buildings. Today they're a Void Well, a Well Heart and the First themselves. The build work is queued with the build thread; this writeup only sets the direction. The buildings should fit a people with no potions, who live on XP and are fading. Low carved end stone and obsidian, half sunk into the island. Places for the roles: the Wellkeeper's well court, a Mender's alcove with a crying-obsidian bench, a Gatherer's niche where the gathered orbs glow. A Wayfinder's marker stone pointing to the nearest Lattice Gate or tear. No beds, no farms and no doors, since the First phase. Sculk veins run along the paths they walk.

### Where the End Brewer goes

| Option | What it means | For | Against |
| --- | --- | --- | --- |
| **A. Corruption tier, a city creature (recommended)** | Brewers are Sphere 2: things that grew from the void. They grew in the End Cities' brewing rooms from spilled potions and void tears. Domain Cities keep them **caged** (Rowen's ship request: the ship's brewing stand becomes a caged Brewer); Decaying Cities have **feral** ones wandering free, their cages broken | Cities already hold potions and brewing loot; matches the caged-ship ask; keeps the First's lands empty of potions | Brewers get harder to find early: you need to reach a city |
| B. Dragon-domain tier | Brewers are Sphere 3 and need a live domain, brewing with breath in the air | Ties brewing to keeping a dragon alive | Destabilised rules would kill them when a domain clears, and a player's leashed Brewer would die outside one |
| C. Neutral End mob | Wanders anywhere in the End at low density | Easy to find | No home and no story; dilutes the Wastes' emptiness |

**Rowen chose (2026-12-15): mostly A, plus a massive Sphere 3 variant that produces an ingredient instead of potions** (the Ingestor, below). The recommendation as written up:

**A, with one hook from B.** Brewers live in cities, caged in Domain Cities and feral in Decaying ones. A Brewer inside a living domain brews twice as fast (breath in the air). Feral Brewers are skittish: they flee, and a lead or a Chorus Fruit calms one so it can be led home. The caged ones in Domain City ships and brewing rooms stay where they are, with the cage as a block (iron bars and purpur) that a player can break to free one.

**A recorded decision this touches:** the decision log (step 37a) let the Brewer outclass a brewing stand because it "lives only in villages far out". Cities are just as far out and harder to reach (a domain to cross, or a decaying city to find), so that reasoning still holds; the decision's wording needs updating.

**Build-thread changes (A is picked):** stop the Well Heart placing a Brewer at each village (`WellHeartBlockEntity`, `brewer.villageBrewers`). Place caged Brewers in Domain City ships (replacing the brewing stand) and brewing rooms, and feral ones in Decaying Cities. Move the Brewer's bestiary entry from Sphere 1 to Sphere 2.

### Brewer handling (Rowen, 2026-12-15)
- **Emptying:** sneak and right-click a Brewer with an empty hand to empty it. A brew in progress is poured out and lost, and any clumps it holds drop. On an Ingestor, the same action drops its stock and its seed, ready for a new culture.
- **Reproducing:** one recipe makes a Brewer bud. Feed it **Brewer Residue** (its own drop) and instead of a potion it brews itself: after the brew a small Brewer splits off beside it. Once per in-game day per Brewer (config). The budded Brewer is a baby that grows up in a day. So one Brewer from a city can become a brewing setup at home, and the Residue has a use beyond Awkward Potions.
- **Ingestors don't bud.** A domain's Ingestors only come from wild ones or from Brewers grown on breath.

### The Ingestor (the Brewer's Sphere 3 form)
_Sphere 3 · Passive · Proposed (Rowen's request)_ — A Brewer grown huge on dragon's breath. It no longer brews potions; it cultivates an ingredient, endlessly.

- **Look:** the Brewer's body scaled up to about three blocks tall and wide: a heavy, translucent sac on short, thick legs, its liquid dark violet and slowly churning with breath. A wide mouth on top that opens to take things in. It moves rarely and slowly.
- **Where it comes from:**
  - **Wild:** a few in old domains, near the Roost, where breath is thickest.
  - **Grown (Rowen's idea):** a Brewer kept in a living domain (or a Heart's zone) and fed a lot of Dragon's Breath, 16 bottles by default (config), grows into an Ingestor. It swells a little with each bottle, so progress shows. This is the link between the two forms, and a reason to bring a city Brewer home to a domain.
- **What it produces:** it **cultivates one ingredient**. Feed it one of an End brewing ingredient, the seed, and it keeps that ingredient growing inside it: one new copy every in-game day (config), up to 8, visible as shapes floating in its sac. An empty hand takes them out, leaving the seed. Feed it something else and the old culture is lost. Seeds it accepts: Phantom Membrane, Coral Dust, Stabilised Chorus Fruit, Chorus Fruit, Bottles of Void Tears and Shelf Crystals. Not Dragon's Breath (that's the Grazers' job) and not First Liquid (the First's own, never farmed).
- **Why that design:** the Brewer already brews from one ingredient with no base (step 37a), so what End brewing runs short of is the ingredients themselves. The Ingestor is a slow, steady source of whichever one a player needs most, and it lives where the ingredients come from: under a dragon.
- **Not a Grazer:** Grazers turn breath into more breath. The Ingestor turns one ingredient into a slow supply of it, and needs breath only to grow up and stay alive.
- **Domain fate:** when the domain clears it's Destabilised like the other Sphere 3 creatures. Its fate (config): after 2 in-game days it shrinks back into an ordinary Brewer rather than dying, so a player's investment isn't lost, just reduced.
- **Leash:** too big for a lead. A grown Ingestor stays where it grew, so grow it where you want it.
- **Drops:** whatever it holds, and Brewer Residue like a Brewer.

### New creatures for the Wastes

These are for the First's lands: cold, sparse and strange. Each is rare, alone, and does something no other mob does.

#### The Onlooker (the gazing eye)
_Superseded 2026-12-15: Rowen found it rare and not very useful. The fleshed-out Onlooker (common, one shared ledger, an XP bank) is in [docs/19-maybes-reworked.md](../docs/19-maybes-reworked.md)._

_Sphere 1 · Passive · Proposed_ — A great drifting eye that watches, and keeps what it sees.

- **Look:** a single eye about two blocks across, with a violet iris and a pupil that's a hole into the void. No body. A thin trail of fading lines behind it, like a nerve that leads nowhere. Its lid never closes.
- **Habitat:** the Wastes and the deep Wastes, never in a domain, and it keeps away from First villages. Usually alone, drifting high.
- **Who it watches:** a Hollow first, if one is within range; otherwise the nearest player, from 12 to 24 blocks away. It never comes closer, and turns as its target moves.
- **What it keeps:**
  - **Stray XP:** orbs that drop in its view with no player within 8 blocks drift up into the eye instead of lying there to expire. Orbs near a player are left alone, so XP farms and normal fights are unaffected.
  - **Death XP:** if you die in its sight, it takes the XP you'd have dropped (vanilla's amount, not your whole bar) and holds it for you on a per-player ledger. Stare back at it for three seconds and it pays your ledger out, and the ledger is emptied. With keepInventory on, nothing drops, so there's nothing to hold.
  - **Safekeeping:** while it holds anyone's XP it persists (it doesn't fade under the ethereal rule). If it dies, each player's held XP goes straight back to that player, at once if online or on their next login. Nobody else can take it, so killing an Onlooker steals nothing.
  - Hit it and it blinks away 16 blocks, spilling a quarter of its stray XP. Kill it and the stray XP pours out.
- **Uses:** a safety net in the Wastes for a player who learns its rule, and a store of stray XP for one who'd rather fight. An Onlooker drifting in a straight line is following a Hollow, so it's also a lead to one.
- **Drops:** only stray XP.
- **Name:** "Onlooker", not "Watcher" (Quark's Ender Watcher, docs/14) or "Witness" (the Hollow's built witness mechanic).

#### The Lith (the living island)
_Sphere 2 · Passive · Proposed_ — A slab of end stone that's alive, drifting between islands on old routes. Rowen (2026-12-15): "a fantastic idea", but it must be killable, and players need a way to aim it and set its timetable.

- **Look:** a rough, pitted slab of end stone 5 blocks across, with a jagged underside trailing grit and a slow grinding sound. Faint violet seams open and close along its edges, like breathing.
- **Variants (count to settle, 5 to 10):** a Lith takes on what lives along its lane, so no two lanes look alike. Each is the same body with a different back and underside:
  - **Bare:** plain pitted end stone, the common one.
  - **Grove:** a crown of small chorus on its back (Chorus Groves and Margins).
  - **Shelf:** studded with Drift Crystal shards that catch the light (Crystal Shelf).
  - **Pooled:** a shallow void-tear pool in a hollow on top; Drifters surface in it (Kelp Forest edges).
  - **Kelp-trailing:** Void Tendrils hanging from its underside (Void Kelp Forest).
  - **Carved:** worn First carvings on its flanks (near First villages).
  - **Ruin-bearing:** a broken purpur fragment stuck in it, half a city wall (near Decaying cities).
  - **Pocked:** craters and stepped, sheared edges (deep Wastes, matching the rough terrain).
  The variant is picked from the biome at both ends of its lane, so it says where it goes.
- **Habitat:** the deep Wastes, on lanes between islands. A few per region.
- **Behaviour:** it drifts slowly from one end of its lane to the other and back, pausing at each end. Its position is worked out from the game time plus any hold time (below), so it's always where it should be even after its chunks were unloaded. It carries up to two riders on seats on its back, like a boat. Standing on a moving entity is unreliable in Minecraft, so riding is the safe way.

**Aiming it and setting a schedule (no screen):**
- **Lith Mooring** (new block): a vanilla Lodestone set in a frame of Worn End Stone, so a vanilla Lodestone Compass links to it as usual (the compass only links to `minecraft:lodestone`). Moorings are kept in a saved-data registry, not looked up by POI, so a Lith can find a Mooring that's 128 to 256 blocks away in unloaded chunks.
- **Home range:** each Lith has a home: the midpoint of the lane it was born on. Both of its ends must stay within 256 blocks of home (config). Players can redraw its route around the region it lives in, but they can't walk it across the map onto someone's base one hop at a time.
- **Retargeting:** use a Lodestone Compass linked to a Mooring on a Lith. The end the Lith is at, or last left, stays. The other end moves to that Mooring, if it's in range of home and the straight line between the two ends is clear of blocks. It travels the new lane from then on.
- **Blocked lanes:** a Lith doesn't pass through blocks. If something is built across its lane later, it stops in front of it and waits, with riders free to get off, until the way is clear or it's retargeted.
- **Calling it:** a bell rung within 8 blocks of a Mooring calls the Lith whose lane ends there. It finishes any crossing it's in the middle of, then comes to that end. It never turns around mid-gap.
- **Timetable:** while a Mooring has a redstone signal, the Lith waits there. A daylight sensor, a clock circuit or a button then sets its schedule: "leave at dusk", "wait until someone presses the button", "shuttle every two minutes". A comparator on a Mooring reads 15 while its Lith is docked and 0 while it's away, so stations can light up or open gates when it arrives. Holds only count while the Mooring is loaded; an unloaded Mooring can't be read, so the Lith runs its plain timetable there.
- **Ownership:** none for wild Liths. On a public server (`presets.serverPreset PUBLIC`), a Mooring belongs to whoever placed it: only they can point a Lith at it, and only they can power-hold it. Nobody owns the Lith itself.
- **Riders:** getting off mid-gap is like stepping out of a boat over the void. That's the rider's choice, not the Lith's doing.

**Killing it (Rowen: it needs to be killable):**
- High health (100, config) and armoured: only pickaxes deal full damage, like breaking rock. It doesn't fight back; it grinds and sheds grit.
- **Dying mid-gap:** a Lith that hits 0 health over the void doesn't drop its riders. It limps on to the nearer end and crumbles there, so killing one can't be used to drop someone into the void.
- **Drops:** a pile of end stone (24 to 40) and the blocks of its variant (chorus fruit, Drift Crystal shards that don't hold a field, tendrils, a few purpur blocks), plus a lot of XP. No new material.
- **Coming back:** a lane with no Lith grows a new one after 5 in-game days (config), starting small and reaching full size over a day. A Mooring keeps the lane, so a player-made lane comes back too.

- **Uses:** a slow, free ferry across gaps, and now a timetabled one: a player can build a small transit line out of Moorings and redstone. Its lanes are the "natural lanes between islands" the Drifter design left deferred: **Drifters follow under a Lith's shadow**, so Lith lanes are Drifter lanes too.
- **Building it:** the lane (two ends, home, hold offset, variant, health) lives in saved data, not on the entity. The Lith entity is placed from the lane when its chunk loads and written back when it unloads, so it's never left behind saved in an old chunk. Its position along the lane is a pure function of game time plus held time (unit-testable). Moorings are in the same saved-data registry. Model: one GeckoLib body with each variant's top and underside as bone groups, toggled per variant, plus a breathing animation on the seams.

#### Considered and cut: the Hush
A drifting column that silenced all sound around it. Cut: muting is client-side work (sounds, music, subtitles), an unkillable entity could be dragged onto other players' bases, and it had no use beyond being a hazard.

### Strange interactions

Odd behaviour between mobs, so the Wastes feel like an ecosystem nobody explained:
- **Endermen and the Onlooker:** an Enderman that the Onlooker looks at turns away and walks off. Endermen never stand in its gaze, so the ground under an Onlooker is oddly empty of them.
- **Onlooker and Hollow:** an Onlooker shadows a Hollow, a few blocks behind and above it, until the Hollow fades. The Hollow's Echo Shard still goes to the player who watched it fade, as built.
- **Shellless and Lith:** a Shellless Shulker that reaches a Lith crawls into one of its pits and stays there, using it as a shell. Riding a Lith past one can be a surprise.
- **Tear Cubes:** two cubes of the same size that touch merge into the next size up.
- **Drifters and Lith:** Drifters gather under a Lith's shadow and follow it along its lane.
- **The First and the Onlooker:** the First never look at an Onlooker, and an Onlooker never looks at the First. That's why it keeps away from villages.
- **Gatherers and Onlookers:** both want stray XP. A Gatherer only works near its village and an Onlooker keeps away from villages, so they never compete for the same orb.

### Rougher terrain in the Wastes

Rowen asked for terrain that's sometimes less smooth than normal. It fits the lore exactly: dragons stabilise space, so the further from a domain, the less the islands hold together.

- **Domains:** smooth, as now. Stable space.
- **First Margin:** slightly rougher edges.
- **Wastes:** islands are sometimes **sheared**: split along a plane with one side shifted 2 to 6 blocks up or across, as if space slipped. Slopes come out **stepped** instead of smooth, and some islands carry jagged **spires**, with hanging ones underneath.
- **Deep Wastes:** all of that, stronger, plus **pocked** surfaces: craters with void-tear pools at the bottom.
- **How:** the island density function is interpolated over cells several blocks wide, so it would blur sharp shears and steps. Broad spires can come from the density function, scaled by distance from the nearest domain (the existing nearest-edge zone rule). Shears, steps and craters are a feature pass after the islands are shaped, working on the chunk being generated only, so they stay thread-safe with no `ServerLevel`. That pass skips the ground under structures (cities, Lattice Gates, First villages, Eyries), since a city has already been seen spawning on bad ground. The island generation code belongs to the build thread, so this goes there as a request.

## Baby mobs

Rowen (2026-12-15): the first- and second-tier ecosystems will need baby mobs eventually. Today two mobs breed and have babies: the **Void Drifter** and the **Breath Grazer**, both vanilla `AgeableMob`s. The rest, built or proposed, are below. A baby is only worth building where it does something: shows a herd is healthy, gives a reason to breed, or ties two mobs together.

| Mob | Sphere | Babies? | How it reproduces | What the baby adds |
| --- | --- | --- | --- | --- |
| Breath Grazer | 3 | Built | Dragon's breath (or an open Breathbloom, proposed) | Herd size reads domain age; calves stay low while adults go up to graze clouds |
| Wyrm | 3 | **Yes** | Lays an egg in the crown of a large chorus tree when two Wyrms share a grove in an old domain; no player breeding | Hatchlings coil around the tree for a day, then join the adults. A tree with hatchlings shows a healthy, old domain |
| Void Drifter | 2 | Built | Chorus Fruit or Tendril Pods | Small and large stay fixed kinds; babies of either |
| End Brewer | 2 | **Yes** (buds) | Fed its own Brewer Residue, once a day | A budded baby grows up in a day; how a player builds a brewing setup |
| Tear Frog | 2 | **Yes** (tadpoles) | Tendril Pods; frogspawn in void tears | Tadpoles carried in a Bucket of Void Tears, as in vanilla |
| Tear Cube | 2 | Sizes, not babies | Splits when killed, merges when two touch | Small cubes are frog food |
| Seam Crawler | 2 | Hatchlings | Crawler Sacs | Hatchlings are what Tear Frogs eat |
| Chorus Crawler | 2 | **Yes** (nymphs) | A Chorus Flower each for two Crawlers | Nymphs fill a hive; Tear Frogs eat them |
| Shellless Shulker | 2/3 | No | Only by shedding | A shulker is a shulker; vanilla shulker cloning stays as is |
| Endermite | 2 | No | Spawned by travel residue and pearls | |
| The First | 1 | **Option** (below) | | |
| Void Mote, Hollow, Onlooker | 1 | No | They don't reproduce: they're remnants, not populations | |

_Rowen, 2026-12-15 (later): not a young First. A Peeled led into a well comes out a full First, every time; see [docs/19-maybes-reworked.md](../docs/19-maybes-reworked.md)._

**The First, an option for Rowen:** the First are ancient and don't breed, and that's part of their tone. One way to give Sphere 1 young without breaking it: a Peeled led into a Void Well could, some of the time, come out as a **young First**, small and unsteady, finishing the unwinding from Enderman back to First. Today the well turns a Peeled into a supercharge (built), so this would be a second outcome, about 1 in 4 (config). It's the only way the First's numbers ever grow, and the player causes it. Not recommended for the first pass, since it changes a built mechanic, but it's the one baby that would mean something.

## A ridable Wyrm?

Rowen left this open, with a firm rule: no mobs that do nearly the same thing. The transport ladder today:

| Mount or method | Where | Speed and range | Built? |
| --- | --- | --- | --- |
| Void Drifter (large) | The void-tear ocean, everywhere | Fast, long range, low down | Built |
| Lith | Island to island, on routes players can set | Slow, timetabled | Proposed |
| Potion of Ascent | Anywhere | Up to the cloud layer, then glide | Built |
| Dragonwing Elytra | Anywhere, ignores Chain Posts | Full flight; burns durability 4× in a domain | Built (needs a kill) |
| Elytra | Outside domains, or with posts broken | Full flight | Vanilla |

The gap: **slow, controlled flight inside a living domain, without killing the dragon.** Elytras are grounded there, the Dragonwing Elytra needs a kill, and Ascent is one launch and a glide. A Wyrm is the domain's own creature, so Chain Posts don't drag it.

**Proposal: the Elder Wyrm.** A rare, larger Wyrm in old domains, the only one that can be ridden. It's slow and hovers in place, built for reaching heights rather than distance: the breath cloud layer where Grazers graze and breath can be bottled, the tops of chorus trees where Wyrms nest, and the Eyrie's pillars. It needs a living domain or a Heart's zone; outside one it lands and won't fly. Tame it by feeding Coral Dust while riding through a breath cloud on it. Steer with a Breathbloom on a stick.

**Recommendation:** worth building, because its job (slow vertical flight in a living domain, for players who keep the dragon alive) belongs to nothing else. It also makes "leave the dragon alive" pay. If Rowen feels it overlaps the Dragonwing Elytra, drop it: the Elytra is the kill path, the Elder Wyrm the live-dragon path, and only one of them is essential.

## Farms at a glance

Rowen wants a few more farmable things while keeping it creature-first. With this writeup the End's farms are:

| Farm | Output | Needs |
| --- | --- | --- |
| Breath Grazer pen (built) | Concentrated dragon's breath | A live domain or a Heart |
| Wyrm grove (built, plus chorus crowns) | Phantom Membrane | A live domain |
| Coral by a Grazer pen | Coral Dust; bone meal when bleached | A live domain, then carry out |
| Chorus farm | Chorus Fruit, Chorus Litter (wood, charcoal) | Anywhere in the End |
| Chorus hive | Stabilised Chorus Fruit (in the Wastes too), Chorus Litter, faster chorus | Chorus and a Chorus Hive |
| Breathbloom bed | Grazer breeding without breath | A live domain |
| Drifter pen (built) | Rides (frog food in the vanilla route is still deferred) | Void tears |
| Tear Cube and Tear Frog pond | Void Froglights in three colours | Void tears |
| Crawler sac room | String | A dark End cave |
| Shelf Crystal buds | Shelf Crystal | A natural Drift field |

**Food** is still thin (chorus fruit and whatever players bring), so Tendril Pods also become edible, like glow berries (2 hunger). The End stays a place you bring food to, but you won't starve on a long trip.

## Interactions with existing mobs

Small additions that make the new blocks part of what the mobs already do:
- **Breath Grazers:** breed on an open Breathbloom. Their breath clouds speed up a Chorus Crawler hive.
- **Wyrms:** prefer to drift around the crowns of large chorus trees. The membrane they shed collects under the trees, so a grove with big trees is where you look for renewable membrane.
- **The First:** two new well offerings. Bleached coral is welcome, since it means a domain died and their space came back: it improves receptivity. A Breathbloom or living coral makes them recoil: no gift, and the village is cooler for a while. Both follow the existing "no exchange rate" rule.
- **Void Drifters:** lured and bred with Tendril Pods.
- **End Brewer (Rowen, 2026-12-15):** End City ships lose their vanilla brewing stand. In its place stands a caged Brewer. Queued with the mod build thread. If the Brewer moves to the cities ("Where the End Brewer goes"), Domain Cities have caged Brewers and Decaying Cities have feral ones.
- **Cluster dragon:** opens Breathblooms as it passes, and can't break Worn End Stone.

## End gear progression

Rowen turned down Dragonscale gear (2026-12-15), then reopened the question: a custom ore or ingot feels off-theme, and the high-level Void Enchantments already work like End progression. Something in that direction, such as overcharging a tool with XP in a city to push its stats past the max for a while, could fit. Three options were weighed. **Rowen chose Overcharge at spent altars (2026-12-15)**, with a config option for deeper enchantments and one or two custom End enchantments.

Where things stand: Void Enchantments (built) put one enchantment one level above max, permanently. Each city's Void Altar (built) does it once and then goes dark for good. Anchored (built) keeps an item from being lost to the void. Dragon Scales stay Anchored-only. Dragonscale gear is out.

### Chosen: Overcharge at the spent altars
- **How:** a Void Altar that has been used, the dark one each city keeps "as a landmark", gets a second job. Hold a tool, weapon or armour piece and use the altar. **Any number of levels works** (Rowen, 2026-12-15): the altar drains up to a cap of 30 levels (config, up to 50), and the charge scales with what you put in, so 15 levels give half the uses of 30. The item becomes **Overcharged**.
- **What Overcharged does:** for its next 500 uses (blocks mined, hits landed or hits taken; config), every stat goes past the max:
  - durability isn't spent;
  - each allow-listed enchantment counts `overchargeDepth` levels higher (default 1), Void-enchanted ones included, so a Void Efficiency VI works as VII;
  - mining speed or attack damage +20%.

  The item glows violet, and its tooltip shows one line: "Overcharged: 412 uses left". When the charge runs out it's the same item as before. By default nothing is permanent, so there's nothing to grind toward.
- **Limits:** one Overcharged item per player at a time (charging a second one drains the first), so it's a deliberate choice of which tool gets the push. Charge counts uses, not minutes, so an Overcharged pickaxe left in a chest loses nothing.
- **Domains:** a Domain City's altar charges at full strength. A Decaying City's altar gives half the uses: the place is dying, and so is the charge.
- **Why:** it's Rowen's idea, it uses what's built (altars, XP, Void Enchantments), it gives every spent altar a reason to come back to, and it adds no material, ore or tier. XP becomes the End's currency for power, which fits the XP Altar, the Roost's falling XP and the First's XP-bottle trades.

### Overcharge depth (config)
Rowen asked for altars to be able to charge enchantments deeper, set by config. Three settings in the `voidAltars` config section:

| Setting | Default | Range | What it does |
| --- | --- | --- | --- |
| `overchargeDepth` | 1 | 0 to 3 | How many levels every enchantment counts above its current level while Overcharged. 0 turns the enchantment boost off, leaving the durability and speed boosts |
| `overchargeMode` | `TEMPORARY` | `TEMPORARY`, `PERMANENT` | `TEMPORARY`: the boost lasts the charge, as above. `PERMANENT`: when a charge is used up in full, one allow-listed enchantment on the item (the altar's rune, or the highest one if the rune is worn) keeps +1, up to `permanentCap` |
| `permanentCap` | 2 | 1 to 5 | In `PERMANENT` mode, the most levels above vanilla's max an enchantment can reach. Void Enchantments count toward it, so with the default a Void-enchanted item gains one more step at most |

The defaults keep the End's power temporary. A server that wants a long-term goal (Option B below) turns on `PERMANENT` and needs no new code path. Only allow-listed enchantments (`#endoverhaul:void_enchantable`) are ever pushed, so Mending, Silk Touch and the like stay binary.

### Two End enchantments
Both are End-only: they come from Void Altar runes and End vault loot, never from an enchanting table or a villager. Each solves a problem only the End has.

**Homing** (tools and melee weapons, level I). **Approved by Rowen (2026-12-15)**: "basically an item magnet".
- **What it does:** drops from blocks you break and mobs you kill go straight into your inventory, or drop at your feet if it's full. They never fall into the void.
- **Why the End:** mining an island's edge or killing a mob over the void loses the drops today. Homing makes edge mining and void-side fights pay.
- **Rules:** not on the allow-list (it's binary), works with Fortune, Looting and Silk Touch. Experience orbs still drop as normal.
- **Tooltip:** "Drops come straight to you."

**Pinning** (approved by Rowen, 2026-12-15) (swords, axes, bows, crossbows and tridents, levels I to III)
- **What it does:** a hit stops the target from teleporting for 2 seconds per level. That covers Endermen, the Peeled, Aberrants and shulkers, and also players using Ender Pearls or Chorus Fruit, and the Tear Cube's shove.
- **Why the End:** End mobs dodge by teleporting. Pinning lets a fighter finish an Enderman or a Peeled instead of chasing it. It also makes a bow useful against Endermen (they still dodge arrows: Pinning applies only once an arrow lands).
- **Rules:** on the allow-list, so a Void Enchantment or an altar can take it to IV. Doesn't stop vanilla's dragon or the Cluster Dragon from flying; flight isn't teleporting.
- **Tooltip:** "Hits stop teleporting for a moment."

Both are data-driven enchantments (1.21 enchantment JSON plus a small hook each: Homing on block and entity drops, Pinning as a short mob effect that cancels the teleport event). Neither needs a mixin beyond what's built.


### Considered and not chosen

#### Option B: deeper Void Enchantments
- **How:** a second step above max. A Void Enchantment used on an item already at max+1 takes it to max+2, but only at the Eyrie after that cluster's dragon is dead (the dragon's breath is gone, and the stabilised space lets the step hold), and only for the allow-list's numeric enchantments.
- **Pros:** permanent, extends a system players already know, and ties the top step to the dragon kill.
- **Cons:** permanent power creep on top of vanilla's caps, and Void Enchantments come from loot, so it rewards vault luck more than play. Covered by `overchargeMode = PERMANENT` for servers that want it.

#### Option C: an End ingot (not now, not never)
_Rowen, 2026-12-15 (later): a hard no on an ore that upgrades diamond or netherite. Something minable and useful is wanted instead: Pinstone, in [docs/19-maybes-reworked.md](../docs/19-maybes-reworked.md)._

An ore in the new End caves, smelted to an ingot, upgrading diamond like netherite does. It's the familiar shape, but Rowen already feels it's off-theme, it adds the new crafting material and ore the tenets avoid, and it makes the End a mining trip rather than a place with its own rules. Rowen (2026-12-15): an End ore or armour isn't ruled out for good, just not today. If it comes back, the caves section says where its ore would go.

## What changed from v1

| v1 block | v2 |
| --- | --- |
| Chorus Litter | Kept. Now fuel, wood, charcoal and compost; drops from broken chorus |
| Breathbloom | Kept. Now light and a redstone alarm when the dragon is near, and Grazer feed |
| Perch-worn End Stone | Now Worn End Stone: stonecutter-made, dragon-proof and spawn-proof |
| Chorus Pith | Kept, now a full chorus wood set |
| Coral fans and bleached drift | Fans kept; bleached coral grinds to bone meal |
| Shelf Crystal Buds, Suspended End Stone | Kept. Shelf Crystal now has uses |
| Tendril Pods, Tendril Mat | Kept. Pods lure and breed Drifters |
| Void Lichen, Weathered End Stone, Brittle Chorus, Shelf Glass | **Cut:** flair with no use |
| Tear Glass, Tear Seep, Drifter Roe | **Cut** after review: vanilla or built features already covered their uses |
| (new) | Chorus Crawler and Chorus Hive (reinstated), Gravity (Heart-powered crystals, redstone switch, Potions of Drifting and Weight), Ingestor, Baby mobs plan, Elder Wyrm (open), Brewer moves to the cities (proposed), Onlooker, Lith (killable, with Moorings and a redstone timetable, 5 to 10 variants), First Liquid makes sculk for the XP Altar, First village buildings (direction only), rough Wastes terrain, Overcharge at spent altars (chosen), Homing and Pinning enchantments, Tear Frog, Tear Cube, Seam Crawler, Custodian (elite, not a boss), Guarded Vault, End caves, First roles, shulkers in decaying cities, climbable tendrils, sculk vein recession, First offering responses |

That leaves 10 new blocks plus the chorus wood set and three Void Froglights, Crawler Sacs, the Chorus Nest and Hive, and five new mobs (Tear Frog, Tear Cube, Seam Crawler, Custodian, Lith) plus the reinstated Chorus Crawler, with the Lith Mooring, plus First roles. The Vaulter was cut. Dragonscale gear was proposed and turned down (above).

## Suggested build order

0. **Decaying city shulkers** (shelled with cracked shells, and Shellless): small, and with the build thread now.
1. **Large chorus trees** (already committed, not built), then Chorus Litter, Chorus Pith and the wood set, then the Chorus Crawler and its hive. These change how the End plays the most: wood, fuel and farmed chorus.
2. **Worn End Stone**, then Breathbloom, then Domain Coral fans with the bone meal recipe.
3. **Kelp Forest:** climbable tendrils, Tendril Pods, Tendril Mat.
4. **Shelf:** Shelf Crystal Buds and Suspended End Stone.
5. **Pools:** Tear Cube, then Tear Frog with the three Void Froglights.
6. **Vaults:** the Guarded Vault in Domain Cities (code-ready, with the build thread), then the Custodian and the top vault.
7. **First roles.**
8. **Caves and the Seam Crawler**, after the island generator work.
9. **Brewers:** move to cities (chosen), then the Ingestor.
10. **Wastes:** the Onlooker, the rough-terrain request, then the Lith.
11. **Overcharge** at spent Void Altars with its depth config, then **Homing** and **Pinning** (code-ready, with the build thread).
12. **Gravity:** Heart-powered crystals and the redstone switch, then Potions of Drifting and Weight.
13. **Small hooks:** sculk vein recession, First offering responses, Wyrms around chorus crowns.

Each step is its own PR with game tests for each behaviour, a client screenshot tour, and the usual separate-agent review.

## Compatibility

- **JEI / REI:** recipes for the wood set, Chorus Bale, charcoal, bone meal from bleached coral, Worn End Stone (stonecutter), Suspended End Stone. Info pages for Chorus Litter (drops from chorus), Breathbloom (dragon, alarm, Grazer feed), Shelf Crystal Buds (field-only growth), Tendril Pods (lure and breed), the Lith and Lith Mooring (retargeting, redstone hold, comparator), the Tear Frog (froglights, mites), the Tear Cube (split, shift hit), the Seam Crawler and Crawler Sacs, the Chorus Crawler and Chorus Hive (fill level, calming, Stabilised Chorus), the Custodian, and the Guarded Vault (what it's waiting on). Jade also shows a First's role.
- **Jade:** Chorus Hive (Crawlers inside, fill level), Breathbloom (open or shut), Shelf Crystal Bud (growing, or stopped outside a field), Lith (variant, lane ends, docked or moving), Lith Mooring (Lith docked or away).
- **Creative tab:** everything goes in the mod's tab, grouped by biome.
- **Sound (docs/16):** Breathbloom opening, and the Lith's grinding drift, docking and crumbling, each need a cue. Everything else uses vanilla wood, stone and vine sounds.
- **Models:** the Lith (with its variant bone groups), Tear Frog, Tear Cube, Seam Crawler, Chorus Crawler and Custodian need a proper GeckoLib model and animations (Lith: drift, breathe, dock, crumble; frog: sit, leap, swim, tongue; cube: hop, stretch, split; Seam Crawler: crawl, freeze, phase, drop; Chorus Crawler: cling, feed, phase, swollen, nymph; Custodian: walk shelled, open and fire, close, crumble), and the First roles need texture variants, per Rowen's rule that every creature gets a real model.
