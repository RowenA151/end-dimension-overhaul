# Overnight build tickets (2026-12-16)

Source: the Claude Doc "End Ecosystem: Adjustments and Additions" (https://claude.ai/artifact/3FTs1a9eXKRMfLoiRRWyb2),
Rowen's ask of 2026-12-16 10:04Z ("do everything we have added ... the animations updates and anything else you deem
relevant ... if you finish everything start fleshing out and confirming current systems work"). Mock-ups and model
sources: `/mnt/project-files/ecosystem-qa-2026-12-16/` (mockups-v2/source/models has real Java block models and textures;
mockups-v3 has the ground-block textures and the transition candidates; eyrie-spire/source has the Spire layout).

Calls made without Rowen are logged in `history/decision-log.md` under "2026-12-16: overnight ecosystem build".
Out of scope: the tabled integrations (Spelunkery, Field Guide, Dungeons and Taverns, Farmer's Delight extras, Metal
Bundles), the parked dragon variants, the three undefined domain biomes, Ore, Rift Squall (cut), anything TBD/parked.

Each ticket is one PR: built in its own worktree, reviewed by a separate agent, merged once CI is green.
Status: `todo`, `wip`, `pr #N`, `done #N`.

## Wave 1: fixes

| # | Ticket | Status |
| --- | --- | --- |
| T1 | **Lith**: spawn egg; riders stand on it and move with it (no slip, no fall-through); hitbox and collision rotate with the model (OBB parts or a set of collider boxes turned with yaw). | done #147 |
| T2 | **Portals**: every portal takes you to its pair and lights it; arrival on the portal's stairs or standing on a frame, never in the hole; End portals are always on, so going through lights the Overworld pair at once. Dragon death no longer makes vanilla's 3x3 exit portal; the Eyrie portal grows 2x2 -> 3x3 (and becomes the Spire forecourt's portal in T13). | done #148 |
| T3 | **Sky lights**: every light gets a seeded random name (no more "A satellite link" on all of them); a spyglass scan lets you rename (name tag in hand / anvil-free: crouch-use with a named Name Tag) your own; locked lights for places never visited show only the name or "Unknown light" and no description; constellations move smoothly (interpolated every frame, not in jumps). | done #149 |
| T4 | **Atmosphere**: Void Tears star-field surface becomes a semi-transparent star layer over the normal Tears liquid with much less camera-driven shift; softer fog change between the biome and open void; storm and Eyrie clouds slower (esp. near the centre) and softer, Better Clouds-style (soft layered puffs with shading, no flat pink planes, no black hole). | done #151 |
| T5 | **Small fixes**: every mod potion effect gets its own icon; Draconic Compass gets its own model/texture set; creative tab lists every item once, only in the mod's tab; Void Mote hitbox matches its model; better potion Clump model; Stabilised Chorus Fruit recoloured; the three look-alike vaults made clearly different (texture tint + tooltip/Jade line); Endermen untouched. | done #146 |

## Wave 2: Chorus Grove

| # | Ticket | Status |
| --- | --- | --- |
| T6 | **Ground blocks**: Chorus Loam (dark mauve End soil, tillable for chorus and sprouts), Void Slate (blue-black End deepslate, full stone set: cobbled, polished, bricks, tiles, slabs/stairs/walls), Scorched End Stone (full set; rings around the Roost; dragon fireballs scorch End Stone), Pebbled Loam and Crusted End Stone (the two kept transitions), grove worldgen gradient End Stone -> Crusted/Pebbled -> Loam, Void Slate under the islands. Breath Moss Carpet; Breath Moss spreads with bone meal, is the only block Breathblooms and Grove Sprouts plant on, grows faster near Domain Coral; Breath Moss breathing animation. | done #150 |
| T7 | **Chorus**: right-click a mature bud pops the fruit and the bud regrows (all types). Three chorus types (plain, stable, unstable): own plant/flower/fruit, Grove Sprout, chorus litter (own colour + tag) and two pith-tree shapes each. Unstable chorus: hot pink to near-black, blinks a segment sideways now and then, fruit teleports 3x as far in a random direction and gives Unstable (next hit blinks you away instead of knockback); grows at domain edges and in dying domains. Sprouts grow with bone meal (1 = chorus plant, 2x2 = pith tree). Pith trees: Pith Joint transition blocks, more structure, Driftvine hanging (climbable, Driftberries: 3 hunger + 6 s Slow Falling; shears -> string). Litter full block palette (litter block, bricks, slab/stairs). | done #154 |
| T8 | **Flora and set pieces**: Breathbloom condenses a small XP orb every ~2 min while open (dropped below it); flora models from mockups-v2 (Domain Coral, fans, Breathbloom 3D, Grove Sprout 3D) as the default models; Chain Post overhaul with flickering chain animation; Rift Gate overhaul (single block, End-portal stars in the centre of each face; world gen floats it like a crystal inside a small decorative shrine). | done #153 |
| T9 | **Materials**: Breath Gel (Grazer bulbs drop it, not Dragon's Breath; brewing base for a Floating potion line; Breath Gel Block = bouncy glowing pad that cancels fall damage); Brewer -> Ingestor fed Breath Gel (8); Grazer Flank (raw/cooked like mutton); Wyrm Scale item (iridescent; -> Phantom Membrane; 4 -> leather), Wyrms drop bones; dyes (Breathbloom magenta, living coral fan pink, Driftberry light blue, Void Slate dust black); Breath Moss Carpet as Glow Ink Sac substitute in recipes; 3 litter -> paper. | done #156 |

## Wave 3: creatures and animations

| # | Ticket | Status |
| --- | --- | --- |
| T10 | **Grazer + Wyrm**: Grazer stays high and swoops to graze, drawn to flowers, breeds with a Breathbloom, colour variants (violet 80 / lavender 15 / rose-gold 5; Roost rose-gold 25; First Margin mostly lavender), many more animations (bob up/down, swoop, graze, puff particles). Wyrm: dynamic idles, curls up in small ground hollows to rest, swooping flight, passive until hit then a 1 s anger telegraph before turning hostile. | done #155 |
| T11 | **Tear Frog + Chorus Crawler**: frog remodelled bulbous with sacks, eats Endermites (XP only), idle and active animations, check Tendril Pod / pool spawning. Crawler: teleports only over gaps > 3 or fleeing, climb animation, 6 s cling-and-chew harvest, 20 s weave to stabilise with a crack overlay that keeps progress, nests in pith-trunk hollows, only hive Crawlers stabilise (their own plant). | done #158 |
| T12 | **The Vaulter (Looper)**: chorus inchworm mount on the outer-island Grove; tamed with Driftberries while it is not looking at you; hold jump to charge (spine nubs light), full charge 5x jump; drops husk segments -> Chorus Bales; anims idle, walk, crouch/charge, leap, glide down, land, eat, sit. | done #159 |
| T13a | **Animation overhaul, the rest**: distinct idle and active states and more clips for every other creature (Keeper, Drifter, First, Hollow, Peeled, Aberrant, Mote, Shellless, Lith, Brewer, Seam Crawler, Tear Cube, dragon at rest: stays at the nest, gets up now and then unless attacked). End Brewers spawn naturally in the Grove (few); Ingestor a very rare natural spawn. | done #160 |

## Wave 4: the Eyrie and weather

| # | Ticket | Status |
| --- | --- | --- |
| T13 | **Eyrie**: nest clears trees in a radius and lays Scorched/Worn stone and Loam; pillars pushed out; nest jigsaw (Scorched terraces up to the perch, pillar shards, scale piles on Worn End Stone, crystal cradle alcoves); Enhanced Grove on the main island (~2x trees/blooms/coral, more Grazers and nests); vault under the nest removed; the Eyrie Spire (forecourt with the 3x3 portal and pylons, Void Slate rock, octagonal lower tower, the break, floating leaning upper tower, gravity lift, vault pod with the Eyrie Vault, broken bridge to the perch, chorus overgrowth, debris, no guards). | done #157 |
| T14 | **Domain weather**: weighted by domain age; Dragon Storm (clouds spiral to the Roost, purple lightning on pillars that scorches End Stone, dragon wakes and circles, blooms open, Grazers dive, Wyrms hide), Ember Fall (warm motes, faster growth, brighter coral, Crawlers 2x), Hush (fog lifts, Endermen freeze, dragon sleeps deep), Mote Swarm (night; rivers of motes through the trees, follow players a little; rarer in young domains). | done #163 |

## Wave 5: general list

| # | Ticket | Status |
| --- | --- | --- |
| T15 | **Gravity lift block** (domain- or XP-powered, carries players up/down a column; used by the Spire) and **End Rods** (End Rod light columns, rods mounted on Chain Posts / used as lift beacons). | done #152 |
| T16 | **Overcharge**: trim-like shimmer and particles on overcharged tools; spent altars placed in POIs (cities, First villages, Spire) instead of at random; Golden Chorus Fruit (one-time overcharge of food or a potion). | done #161 |
| T17 | **Mounts and handling**: End saddle (Chorus Saddle) for Drifter/Vaulter, mount smoothing/optimisation; End lead (Tether Lead: works across blinks, holds Drifters/Grazers); a Brewer cage that works. | done #162 |
| T18 | **Void enchantments**: rare loot-only Void enchantments on books, applied at a Void Altar. Scope (Claude's call): three to start. | done #164 |
| T19 | **Sounds and sculk**: updated End ambience and block/mob sounds for everything new; more sculk uses in First areas and a renewable sculk setup. | done #165 |
| T20 | **Balloon mob** (low-gravity floater that lowers your gravity when near/leashed). | done #166 |

## Wave 6: verify and flesh out

| # | Ticket | Status |
| --- | --- | --- |
| T21 | Smoke workflow on main after waves 1-2 and again at the end; fix what fails. | done #167 |
| T22a | Coverage sweep of the whole mod: lang, tooltips, info pages, creative tab, models, loot tables, tool tags, spawn eggs, Jade lines, config comments, advancements for the new content; coverage game tests and a lang unit test; docs/ synced and FULL-PLAN.md regenerated. | done #168 |
| T22 | Sweep: info pages, Jade lines, JEI/EMI, sounds, lang, recipes and loot for everything new; review sweep of existing systems; final zip to `/mnt/project-files/end-mod-builds/`. | todo |
| T22b | Visual pass: look at tonight's visuals in game (client tour `vp`), fix what looks wrong. | done #170 |
| T22c | Systems check (main player loops end to end in game tests) and leftovers from the overnight reports. | done #169 |
| T22d | Polish what T22b left weak: Puffwisp silhouette, Chorus Hive textures, curled Wyrm pose, storm deck and calm/storm contrast, Breath Moss tone, Void Slate value, the Grove's soil gradient in real terrain. | done #171 |
| T22e | Smoke fix: the Chorus Nest check failed on seeds 31337 and 123456789 after T22b-d (a nest in a pith trunk's hollow was taken for a stem-hung nest). | pr #173 |
