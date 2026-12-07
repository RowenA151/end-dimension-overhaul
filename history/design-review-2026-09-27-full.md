# End Overhaul Design Review

_Archived copy of the September 2026 design review. Most of its decisions are folded into [docs/](../docs/); where the two disagree, the docs win._

Sep 27, 2026 · @Rowen

The design holds together once three things are fixed as given: the End is 8× the Overworld (non-negotiable), stronghold portals average \~4,000 Overworld blocks apart (\~32,000 End blocks), and a vault key lights one Eyrie portal while the dragon kill lights all of them. Everything below derives from those three decisions.

## Geometry under 8×

With positional portals and 8× scale, the Overworld stronghold pattern must be the End cluster divided by 8, so the doc's "\~8,000-block pattern with \~4,000-block arms" has to shrink to roughly a 2,000-block pattern. The End numbers stay as written; the Overworld numbers derive from them.

| Feature | End blocks | Overworld blocks | Note |
| --- | --- | --- | --- |
| Dragon island to dragon island | \~32,000 | \~4,000 | Your chosen spacing; comparable to vanilla's first stronghold ring |
| Satellite to its dragon island | 2,000–6,000 | 250–750 | Doc says 2,000–8,000; trimming the top end keeps domains from eating the Wastes |
| Domain radius (default) | \~8,000 | \~1,000 | Farthest satellite + \~2,000 End blocks |
| Wastes gap between neighboring domains | \~16,000 | \~2,000 | Where the First, First Hubs, Decaying Cities and esoteric biomes live |
| First Hub spacing | one per \~48,000 × 48,000 region, never within 10,000 of a domain | — | Replace "Woodland Mansion rarity" with End-block numbers; roughly one hub per two or three clusters |
| Esoteric biomes | > 12,000 from any domain center | — | Only exists if the gap above exists |

Three consequences worth writing into the doc. First, one seeded lattice is the source of truth: both dimensions compute cluster centers and satellite offsets from the world seed, the Overworld places strongholds at center + offset, the End places islands at 8 × (center + offset). Neither dimension may place independently or the positional link breaks. Second, satellite structures in the Overworld are now 250–750 blocks from the main stronghold, which is a short walk, so Eye of Ender following should lead to the nearest satellite, not the main stronghold, or players will skip Path B entirely. Third, the 8× expansion means the End on foot is eight times slower than the Overworld; the End is only a shortcut through the portal network and the Lattice, never by traversal, and the doc should say so plainly.

The Overview's "cross 200,000 Overworld blocks in minutes" only holds with Spatial Anchoring. Without it, 200,000 Overworld blocks is 1,600,000 End blocks, about 26 minutes in the Lattice at 1,024 blocks per second. With it, the same trip is 200,000 End blocks, about 3 minutes. That 8× gain is the whole reason the potion exists, and it belongs in the potion's description.

## Portal commitment, redesigned: the Homing Tether

The goal of commitment is that a pair can always be completed. The current design gets there by forbidding things (no drop, no trade, no discard, priority over death mods), which creates edge cases in every direction: chests, lava, /clear, gravestones, a half hanging above a live domain. The alternative is to forbid nothing and instead guarantee recovery: whichever half is placed is the Anchor, and the Anchor can always recall its partner.

How it works. A portal is one item until placed. Placing it puts the Anchor in the world and hands the player the Tether, a normal item with no restrictions: drop it, chest it, trade it, die with it. Every pair carries a pair id and a generation number in its data component. Sneak + right-click an Anchor whose partner is not placed and it recalls: a fresh Tether is minted at the Anchor, the generation increments, and any older Tether stack with that pair id becomes a Severed Tether, an inert item with a tooltip saying which Anchor reclaimed it. Recall is the only rule. It costs the walk back to the Anchor, which is the right cost, and it never fights a death or inventory mod because those mods just hold an item that may later go stale.

| Event | What happens |
| --- | --- |
| Player dies carrying a Tether | It drops like any item; graves and Totem of Holding keep it normally |
| Tether burns, despawns, falls in void, or is /cleared | Nothing happens immediately; the pair shows as unpaired in the sky |
| Sneak + right-click the Anchor | Recall: new Tether minted, old copies severed |
| Both halves placed, one mined | The mined one becomes the Tether; the standing one is now the Anchor |
| Both halves mined | Two loose halves, same pair id; the first placed becomes the Anchor. Losing both loses the pair. Acceptable |
| Placed half destroyed by non-mining | Prevent it: blast-proof, piston-immovable, only a diamond pickaxe drops it. Orphans then only come from world edits |
| Two orphaned halves | Place adjacent, apply the Tuning Fork, they become a new pair |

What this changes elsewhere. The doc's "returns to the End as a flickering light above the origin cluster" becomes purely a sky display: a pair with a loose Tether renders as a flickering star at the Anchor's position, no physical item in the void, no retrieval flight above a domain. Recall is not a placement, so it does not add degradation, and first placement of each side should be free of degradation so a wrong first placement is not punished twice. Recall pulls the Tether out of another player's inventory too, which on a 5–10 player server is a feature and a story; if it worries you, make recall fail while an online player holds it and say so on the Anchor.

Implementation shape: one PortalNetwork saved-data registry keyed by pair id holding each half's state (placed at dim/pos, or loose with generation). Placement, mining, tuning, recall and death all write to it, and the sky renderer, the orphan tint and JADE tooltips all read from it. The item stack only carries pair id and generation; the registry is the truth.

## Entry and strongholds

The entry design is sound; the gaps are about what "completing a satellite" hands out and what the Eye of Ender points at once satellites are close together.

| Where | Issue | Fix |
| --- | --- | --- |
| Section 3, pattern size | 4,000-block arms are 32,000 End blocks; contradicts 2,000–8,000 satellite spacing | Arms of 250–750 Overworld blocks (see Geometry) |
| Section 3, Eye of Ender | Vanilla eyes fly to the nearest structure start; with satellites 250–750 from the main stronghold, that is almost always a satellite | Make that the rule: eyes lead to the nearest satellite, so Path B is the natural first route and the Cluster Chart is how you find the main stronghold. The main stronghold stops being what eyes find and becomes what the map reveals |
| Section 3, placement | Star and hex patterns cannot be expressed with vanilla concentric-ring or random-spread placement | A custom StructurePlacement reading the cluster lattice. It must also implement nearest-structure lookup or eyes and /locate break |
| Section 5, "unlocks a portal item and the local portal" | Conflates three things: the fixed 2×2 End frame, the satellite's Eyrie pair, and a player-owned pair | Split them: the frame is a fixed positional End portal (Overworld ↔ End, two-way like a Nether portal); each satellite island has a pre-placed portal half whose partner sits chained on the Eyrie; the vault holds the Cluster Chart and the trial key; the key is used on the satellite island's own portal half, which lights its Eyrie partner without visiting the Eyrie. A loose player-owned pair (Anchor + Tether) is a separate reward, best placed in the main stronghold's portal room so the first player-built link is earned by the harder path |
| Section 4, arrival | "Safe entry room" is undefined | A small arrival structure at 8 × the stronghold position: the return frame, the chained portal half, the broken-frame hint, and nothing hostile inside. Reuse vanilla's obsidian-platform logic if the target chunk is void |
| Section 4, return trip | No stated way back through a stronghold frame | The End-side frame in the arrival room is the return portal, positional both ways. Without it, first-arrival players have only void tears and death |
| First Session vignette | "There is no elytra" and "you deploy elytra and get Grounded" both appear in first-arrival text | First arrival is grounded by circumstance, not suppression. Say that suppression is for the return trip and the second cluster; it reads as honest rather than as a plot hole |

One thing to keep exactly as written: no player-craftable End frame. Positional entry only works if every Overworld entry point was placed by the lattice.

## Domains, suppression, dragon

The domain is the best-defined system in the doc. The risks are engineering, not design: vanilla assumes exactly one dragon fight per End, at the origin, and everything here needs many.

| Where | Issue | Fix |
| --- | --- | --- |
| Section 5, dragon fight | Vanilla's EndDragonFight is a singleton in the End's level data, hard-wired to (0,0): pillars, crystals, boss bar, exit portal, respawn logic all assume it | Write a per-cluster fight controller from the start. The vanilla dragon entity can be reused; the fight state machine, crystal tracking, boss bar (scoped to players inside the domain) and resummon ritual cannot. This is the riskiest engineering item in the mod and belongs in the first milestone that touches dragons, not later |
| Section 5, movement inside a domain | Nothing says how a grounded player crosses 2,000–6,000 End blocks of void from satellite to Eyrie | The keyed portal is the answer and should be stated as the intended route. Also make domain terrain denser than vanilla outer islands so pearl-hopping between neighbors is possible: island chains and chorus reefs, not open void |
| Section 5, suppression | Chain-drag is described by feel, not by rule | Define: fall-flying inside an active domain and below the cloud layer (fixed Y, e.g. 160) applies a downward pull every 3–5 s; above the cloud layer no pull. Ascent then launches above the layer, so it is not a bypass, it is the fast route to the exit you already designed. One rule, and the balance worry about Ascent mostly disappears |
| Section 5, entry grab | "Falling into the domain from above are grabbed immediately" conflicts with "above the cloud layer exits suppression" | The grab fires on crossing the cloud layer downward, not on crossing the domain edge from above |
| Section 5, Enderman changes | "Affects entire End dimension" leaves Overworld and Nether Endermen on the old rule | Apply the stare threshold and the dragon-head pacification everywhere. It is a change to the mob, the lore is about the mob, and one behavior is less surprising than two |
| Section 5, dragon head pacification | No range, no slot cost stated | 16-block range; helmet slot or offhand, both valid. Wearing it forfeits a helmet, which is the cost |
| Section 5, phase dual hitbox | Hardest fight-code change in the doc, smallest payoff; the vanilla dragon already has multi-part hitboxes | Cut it |
| Section 5, domain state vs biome | "Domain – X" biomes are baked at worldgen and cannot change when a dragon dies | Two layers: biome tags mark geometry (inside a cluster's footprint), a runtime domain registry marks state (active, cleared, cleared-on-date, resummoned). Suppression, Relay scoping, Grazer survival, coral bleaching, First spawn rules all query the registry, never the biome |
| Section 11, dragon egg | Every kill drops an egg and every use consumes it, so the trophy egg is gone | Fine, but say it: the egg is a consumable in this mod. Consider the Draconic Compass not consuming the egg (crafted with it, returns it) so one egg can both locate and resummon |
| Section 5, gateways | Vanilla end gateways still spawn on dragon death | Retire them in the same milestone as the Eyrie unlock; they are the vanilla version of what the Eyrie now does |

Keep exactly as written: portal permanence after bidirectional use, the resummon ritual requiring deliberate effort, and "The Air Clears" as the advancement that marks leaving a domain. Those three are doing real work.

## Portal network, tuning, degradation, sky

The network is the mod's spine and the sky is its face. The open decisions are supply (are portals craftable?), what a broken portal becomes, and a few rules the doc implies but never states.

| Where | Issue | Fix |
| --- | --- | --- |
| Section 6 and Item Integrations | Portals are "found in satellite structures" in one place and have Lodestone as a crafting component in another | Decide supply. Recommendation: loot-only at first (each cluster yields 5–10 pairs; clusters every 4,000 Overworld blocks is ample), with a late recipe gated on a First architectural fragment held behind config until playtesting says scarcity is wrong. Scarcity is what makes placement and degradation matter |
| Section 6, degradation | Ships in Stage 2, repair (XP Altar) is deferred; a broken portal is destroyed | Ship degradation and repair together or ship degradation config-off. A portal that breaks becomes a Broken Portal item, unusable until repaired, never lost. Three visible crack stages, first placement of each side free, break after a configurable count (default 6 moves) |
| Section 6, block form | "Block structures" implies multi-block, which makes mining, carrying and pairing much harder | One block entity with a multi-block model (a 3×3 frame rendered from a single block, the way a beacon or conduit reads bigger than it is). Everything about pairing, tuning and the registry then keys on one position |
| Section 6, activation | Pearl-per-trip is implied, not stated; whether mobs, items or leashed animals pass is unstated | State it: one pearl per player per trip, players only. Renewable through Endermen, so it is a toll, not a wall |
| Section 6, tuning | Both halves start in the End; the Tether must be carried out as an item before it can be placed elsewhere | Tuning applies to the pair and can be done on either the Anchor block or the Tether item. Retuning overwrites without refund, as written |
| Section 6, sky | "As players unlock portals" leaves scope open: per-player or server-wide | Server-wide. The endgame image is a road system everyone built; per-player sky would hide it. Sync a graph delta to clients on change plus a 20 s tick, render client-side |
| Section 6, sky projection | Portals in tuned dimensions have no stated sky position | Project every half to End space: Overworld position × 8, Nether position × 64. The zenith is the viewing player's own Overworld position × 8 |
| Section 6, sky rendering | Vanilla sky is drawn by the dimension's special-effects renderer, not a place mods usually hook | Register a custom sky layer for the Overworld that draws after stars and respects rain, daylight and the moon. Merge nodes below about 2° apart. The End sky should not show the network; from inside, you navigate by the Chart |
| Section 6, death rule | Now handled by recall (see Homing Tether) | Delete the death rule and the Totem of Holding priority note |

Spyglass zoom showing portal type, the amethyst-enhanced spyglass, JADE's pickaxe tooltip and the broken-frame hint in satellites are all fine as written.

## The First, the Lattice, Dead pockets

The First are the doc's most original material and mostly need protecting from implementation shortcuts. The Lattice (First Space) needs one architectural decision made early: the player does not move.

| Where | Issue | Fix |
| --- | --- | --- |
| Section 7, Lattice travel | Moving an entity at 1,024 End blocks per second (8,192 dimension blocks per second with the hidden scale) cannot be chunk-loaded; elytra at 30 already strains servers | Park the player at a fixed point in a tiny void dimension, keep a virtual position in a data attachment, render the constellations as a skybox driven by that position, teleport once on arrival. The design already says no WASD, no terrain, no mobs; it is a UI state wearing a dimension. The 8× hidden scale becomes a constant, the Eye at (0,0) becomes a skybox object, and other travelers can render as faint moving lights for free |
| Section 7, Lattice on servers | With one fixed point every traveler stands in the same spot | Offset each player by a hash of their UUID, or make them invisible to each other and show them as lights in the constellation. The second is better and cheaper |
| Section 7, F3 in Galactic Alphabet | Needs a client mixin on the debug overlay; with a fixed position the numbers are meaningless anyway | Keep as flavor if cheap; drop without regret |
| Section 7, First Hub portal | "Can be destroyed, sealing access permanently" is a permanent loss on a shared server from one creeper or one grief | Indestructible. Hubs that generate already sealed carry the same lore without the risk |
| Section 7, The Taking | Pulling from the whole inventory reads as theft, especially for an AFK player; also fights inventory mods | Only the held item and offhand are drawn. The ritual survives intact (stand still, let it happen, or drop deliberately) and intent is never ambiguous |
| Section 7, Void Well refill | Refill rate undefined; direct bottling drains a well completely | State a rate (one in-game day to full) so depopulation is a consequence of repeated greed, not a single bottle |
| Section 17, domain conversion | The First never enter domains, so conversion as written never fires | It fires on resummon: a dragon resummoned over a First-colonized former domain converts the colonists. Say so; it is the strongest consequence in the doc and the best argument for thinking before resummoning |
| Section 8, Dead pockets | Dead First Space has no place in the dimension hierarchy, so Dimensional Phase from inside it is undefined | Treat it as End-tier: shifting down lands in the Overworld at pocket ÷ 8, which puts you near the Ancient City if pockets are placed at 8 × the city's position in the dead dimension |
| Section 8, player tuning | "Tuning a portal to Dead First Space" has no defined destination since pockets are per-city | Make it create a new pocket: a private void room with First architecture, one per tuned pair. Tuning material: Echo Shard, which already comes from The Hollow and already carries the lore. That closes the open question and turns a loose end into a feature |
| Section 8, Ancient City frame | Inserting a portal into the existing central frame conflicts with the city's structure pieces | Do it with a structure processor or a post-generation pass on the city's center piece; the doc's "may spawn nearby" fallback is right to keep |
| Section 9 vs Item Integrations | End Respawn Anchor is "not craftable" and also has five crafting components listed | Keep it relocate-only. Drop the component lines or turn them into upgrades applied to a found anchor (Creaking Heart as the anchor that "remembers" is a good upgrade, not a recipe) |

Keep exactly as written: the Drifting Ender Eye gated on Domain End City vaults (a domain visit, not a kill), First Liquid as the only path to Spatial Anchoring, and The Hollow as the source of Echo Shards.

## Potions

The three potions are well separated: Phase moves you with scaling, Anchoring moves you without it, Ascent moves you up. The fixes are about modifier collisions with vanilla brewing and about what happens when an effect ends in the air.

| Where | Issue | Fix |
| --- | --- | --- |
| Section 10, charge modifiers | Gunpowder is vanilla's splash modifier and redstone is duration; using gunpowder as "triple charge" removes splash Phase potions and collides with every brewing mod | Half = sugar, double = glowstone (vanilla "strong"), triple = amethyst shard. Redstone is a no-op on a one-shot potion, so leave it alone. Gunpowder stays splash |
| Section 10, splash and lingering | Unaddressed; a splash Phase potion sends other players across dimensions | Allow splash (it is fun and consensual on a small server), forbid lingering. Say it |
| Section 10, arrival rules | "Surface level or nearest open spot" is undefined in the Nether, where the surface is bedrock | Nether arrival: nearest air pocket below Y 120 scanning down from the scaled position. End arrival: nearest island surface within 64 blocks, else a small end-stone platform, as vanilla does for the entry platform |
| Section 10, first use | Phase needs void tears, which are bottled only in the End | Good gating, worth stating: Phase is never a first-entry route. Strongholds are the only way in the first time |
| Section 10, Ascent height | Y \~310 in the End; the End is 0–256 | Launch relative to the cloud layer (cloud layer + 40) rather than to a fixed Y, in every dimension. That also makes the suppression exit rule and Ascent the same rule |
| Section 10, Ascent expiry | A 2–3 minute flight that ends at height is a death | When Ascent ends while airborne, apply Slow Falling until touchdown. Fall immunity covers the potion; slow falling covers the landing |
| Section 10, Ascent flight | "Phantom wings" needs a flight state without an elytra in the chest slot | Implement as fall-flying granted by an attribute or a synced flag, not a fake elytra item, so armor stays on and Aileron-style mods do not fight it |
| Section 10, Anchoring extended | "+ Eye of Ender" for an extended version has no stated effect since Anchoring is a one-shot | Either drop the extended tier or give it a meaning: extended keeps Y as well as X/Z (useful for arriving on a First Hub island at height), or allows one shift in each direction before it is spent |
| Section 19, Stabilised Chorus | Listed as Anchoring's base ingredient, while Section 10 uses plain chorus fruit | Make Stabilised Chorus Fruit the step-2 ingredient of the Anchoring branch only. Phase keeps plain chorus. Anchoring then needs a domain (stabilised chorus), a dragon (breath), the void (tears) and the First (liquid), which is the recipe-as-lore idea done fully |

The Potion of Ascent as the primary End exploration tool is the right call, and Wyrms shedding membrane makes it self-sustaining for settlers. Keep it. The balance lever is duration, not whether it exists.

## End Cities, loot, storage

The two-state city idea is strong and cheap to build (one structure set, two processors). The problems are in the enchantment items and in one compatibility note that is probably wrong.

| Where | Issue | Fix |
| --- | --- | --- |
| Section 12, No-GUI | "Zero items that open a GUI when placed" reads as a ban on players placing chests in the End | State the scope: no GUI blocks in generated End structures. Players build what they like |
| Section 13, Void Enchantments | "Efficiency IV becomes V, above vanilla max" is wrong (V is max); and vanilla anvils clamp combined levels to the enchantment's max, so an above-max book cannot be applied without a mixin | Drop the book step. A Void Enchantment is applied directly to the held item by right-click, which also fits No-GUI. Keep an allow-list of enchantments where +1 means something (Sharpness, Efficiency, Protection family, Unbreaking, Power, Looting, Fortune, Depth Strider, Piercing) and exclude binary ones (Mending, Silk Touch, Infinity, Channeling) |
| Section 13, altars | Same clamp problem as above | Same fix: altar applies to the held item directly. Altar and Void Enchantment then share one code path |
| Section 13, smithing templates | A diamond-to-End upgrade with no new ore has no stated benefit, and netherite already sits above diamond | Give an End upgrade a property, not a stat: Anchored gear does not drop into void tears on death and is returned with the player. That is on-theme and does not compete with netherite. Otherwise ship trim templates only |
| Section 13, decaying city loot | "Special First drops on the ground" as item entities despawn in five minutes | Make them blocks: a fragment block that breaks into the drop, like an amethyst bud |
| Section 13, elytra | "Exclusive to End ships" is only true if no other mod injects elytra | Add a loot-table check to the compatibility pass and note that elytra repair by membrane stays vanilla |
| Section 14, Ender Relay | Communal pool inside a domain has no capacity or overflow rule | Cap it (27 stacks), refuse deposits when full with a visible cue, LIFO retrieval as written. On a 5–10 player server communal is a feature; on a public server it would be griefing, so make communal scoping a config |
| Section 14, Ender Bundle | "No inter-dimensional security advantage over a regular bundle" is unclear | Delete the line; the limits above it say what matters |
| Compatibility, End Remastered | Described as cosmetic. As far as I know its whole loop is hunting its custom eye types to fill a frame, which conflicts with "2 eyes minimum, average 4" | Check its config for whether vanilla eyes can fill frames. If not, either drop it from the pack or embrace it: each satellite frame wants specific eye types, which makes the Overworld hunt part of the cluster |
|  |  |  |

Keep as written: diamond gear removed from loot, energy-dense materials added, one-time altars with known versus randomized effect by city type, and the Ender Relay's deposit and retrieve gestures.

## Ecology

The three-sphere structure is the reason the End will feel authored. The risk is volume: fourteen new creatures and plants, several with movement nobody has animated before. Four of them carry mechanics the rest of the mod needs; the others are texture and can arrive later.

Load-bearing: The First (Anchoring depends on them), Breath Grazers (the argument for a live dragon), Wyrms (renewable membrane, so Ascent is sustainable), Endermites repositioned (the renewable Eye loop). Everything else is ecology for its own sake, which is a fine reason, but not a blocking one.

| Where | Issue | Fix |
| --- | --- | --- |
| Section 9 and 18, the void | "The void below is a liquid" and "pools generate on undersides and crevices" are both stated; Void Drifters need a medium to swim in | Both: a void-tear ocean from Y 0 down to the floor everywhere, plus surface pools. Falling into the ocean transports you; riding a Drifter across it does not. The void becomes a sea with islands in it, which is what the design has been describing all along |
| Section 18, Void Shard ↔ Prismarine | Reversible conversion makes guardian farms pointless | One way, lossy: Void Shard to Prismarine Shard only. Or drop prismarine and let the Froglight be the shard's payoff |
| Section 18, The Peeled | Must be "brought alive" to a Void Well across 10,000+ blocks of wastes, and portals are players-only | Let anything leashed to a player pass through a portal with them (one pearl each). This also serves Grazers, Brewers and Drifters and overrides the players-only line in the portal section |
| Section 19, Domain Coral | Bleached coral listed as a Respawn Anchor crafting component | Delete; the anchor is not craftable. Bleached coral is decorative |
| Section 19, Breath Grazers | Net-positive breath is an infinite farm | That is the intent. Bound it by requiring an active domain and a leash, as written, and by a slow exhale rate; the farm's real cost is living under suppression |
| Section 20, phantoms | Phantoms in the End spawn from insomnia with sky access; the End has sky everywhere, so settlers get swarmed | Fine as a pressure, but make the End's phantoms the Wyrm-shadow variant visually so the lore lands, and confirm tamed cats suppress spawns in a radius large enough to cover a base |
| Section 17, sculk trails | The First growing sculk as they walk is a strong signature but sculk in the End has no vanilla precedent | Keep it; it is the visual proof of the sculk-is-First-residue claim. Use a distinct End Sculk block so it does not attract Overworld sculk-mod behavior |
| Section 18, Endermite Eyes | Drop rate unspecified; a high rate trivializes Eyes | 5–10% with Looting scaling. Enough to be a loop, not a faucet |
| Sections 17–19, domain age | Grazer and Wyrm density "indicate domain age" | Needs the domain registry to store a cleared-at and resummoned-at tick. Cheap if planned, awkward if retrofitted |

Keep exactly as written: The Hollow (a life preserved, no drop), First mourning and hunting converted kin as their only hostility, Stabilised Chorus being non-heritable, and the Warden's hesitation at an Echo Shard with no mechanical exploit.

## The accessibility ladder

The End opens one rung at a time, each rung costing something real and none of them a mandatory boss. This is the answer to "more accessible without too accessible": the first rung is a trial-chamber dungeon, the top rung needs four ecosystems, and the dragon sits in the middle as an accelerator rather than a gate.

| Rung | What you can now do | What it costs | Gate type |
| --- | --- | --- | --- |
| 0. Find | Eyes of Ender lead to the nearest satellite stronghold | Blaze powder, pearls | Vanilla |
| 1. Enter | Arrive on a satellite island, grounded, inside a domain | Clear one satellite structure: miniboss, key, vault, 2–4 eyes | Dungeon |
| 2. Reach the hub | The key lights that satellite's Eyrie link; the Eyrie is usable as a hub between keyed satellites | One key per link; Overworld exploration of the pattern | Exploration |
| 3. Fly | All Eyrie links open; elytra from Domain End City ships; suppression lifts | The dragon | Boss, optional |
| 4. Own a link | Mine a portal, tune it with a diamond, place the Anchor in your base and the Tether on the Eyrie | Diamond pickaxe, one diamond, a pearl per trip | Materials |
| 5. Leave the cluster | Cross the Wastes to a neighbor cluster, a Decaying City or a First Hub | Ascent potions (membrane), a Drifter, patience | Consumables |
| 6. Macro travel | Lattice plus Anchoring: 200,000 blocks in three minutes, arriving at true coordinates | First Liquid, breath, stabilised chorus, void tears: a village, a dragon, a domain, the void | Ecosystem |

Why this is a travel system and not a waystone. A waystone is a menu: any point to any point, free per trip, instant to build. Here every link is a physical object that is scarce, degrades, and has to be carried to where it goes, so the map of links is a map of where players have actually been. Every trip costs a pearl. The topology is player-built and everyone can see it in the sky. And the range tiers are separated by different systems: local links are portal pairs, regional travel is the cluster hub, macro travel is the ancient network with a potion you can only brew after touching every part of the dimension.

The everyday commute, in vanilla terms. A base at Overworld (10,000, 10,000) has an Overworld-tuned Anchor. Its Tether sits on the nearest Eyrie. From the Eyrie, any keyed satellite is one pearl away, and each satellite's arrival room has a return frame to its own Overworld stronghold. That is base to a point 2,000–4,000 Overworld blocks away for two pearls and no potions, and it does not obsolete the Nether: the Nether still hauls minecarts, mobs and hopper lines, and portals here carry only players and what they lead.

The guardrails that keep it from being too accessible, all already in the design: no craftable End frames, so entry is always through a stronghold; portals as loot; the pearl toll; degradation with a rare repair; suppression on every return to a live domain; no crafting blocks generated in the End; and Anchoring locked behind four ecosystems. If playtesting says it is still too easy, the levers are portal supply and degradation rate, not new gates.

## Theme review

The doc promises one tone and mostly delivers it: vast, cold, patient, geometrically coherent, a place that explains itself through what you see and hear rather than what you read. The line "the End did not have a story, it accumulated one" is the thesis, and the systems that serve it best are the ones with no words: the sky, chains snapping across the Eyrie, breath thickening toward a boundary, the First's limbs arriving before the rest of them, the Hollow fading, the Eye nobody mentions.

The tonal gradient is already in the design and should be named as a rule: domains are the warm zone (lively, bounded, almost pastoral, an ecosystem under a dragon), the Wastes are cold and sparse, the deep Wastes are strange. Each creature and biome should be audited against the zone it lives in. Grazers and Wyrms drifting through breath are right for a domain. The deep Wastes should have almost nothing in them, and what is there should be unsettling.

Where features drift from the tone, it is nearly always toward whimsy, and it accumulates: Balloon Fields, tameable Chorus Crawlers on a fruit-on-a-stick, frogs making froglights, Brewer caravans on llama logic, a bundle made of rabbit hide. Each is a sound mechanic. Together they make the Wastes read as a petting zoo, and the vanilla End's whole power is austerity. The fix is presentation, not removal: Crawlers are not cute, Drifters are wrong to look at (void visible inside them), the Brewer is tended livestock rather than a pet, and Balloon Fields needs a colder name and silent, slow forms rather than balloons. Keep the vanilla-parallel mechanics (lead-linking, fruit-on-a-stick) because familiarity is a virtue; just do not let the skin follow the mechanic.

Sound is where this theme will actually live and the doc has no section for it. Enderman language, First voices, goat horns changed by biome, the chain snap, the roar on elytra deploy are all already specified; add per-zone ambient loops (domain: breath and distant wingbeats; Wastes: near silence with the occasional First call; Lattice: nothing at all) and treat silence as a resource. A player should be able to tell which zone they are in with their eyes closed.

Text discipline is good and should be held. Advancements are the only sanctioned words ("Grounded", "The Air Clears") and they name the experience without explaining it; add a few more in that voice for the First and the Lattice, and keep the rule that the Eye gets none. JADE tooltips are the one leak (millilitres in a Brewer is charming but it is an explanation); acceptable because JADE is the player's choice, not the mod's.

The player-choice principle survived review with one casualty: the old commitment mechanic was the only coercive rule in the doc, and recall replaces it with a guarantee. The Taking is the model for how the End should ask things of players: it offers, it never demands, and it stays partly unknowable. Any future utility in the End should follow the Brewer's pattern, a creature or a place rather than a block with a screen.

## Lore review

The design's best lore moves are retroactive: they make things vanilla never explained (sculk, the Ancient City frame, Echo Shards, phantoms and cats, Enderman water weakness) into consequences of one story. That is the right way to add lore to Minecraft, which has almost none on the page and a great deal in the environment. The one gap is that the doc has three eras but names only two peoples, and End Cities fall between them.

The missing piece: who built End Cities. The doc says the First predate "the collapse of the End's civilization" and that Endermen are corrupted First, but purpur cities with shulkers and dragon-headed ships are neither First architecture nor dragon work. The cleanest reading uses what is already there: when the dragons stabilised the domains, the First inside them lost their wells and began to change. Before they finished becoming Endermen they built the cities, cruder and heavier than their old geometry because they were building in stable space for the first time, and they built ships to move between islands under a sky that now had dragons in it. Then they lost themselves. That single addition explains why Domain Cities survive (built for stability, kept by it), why Decaying Cities crumble outside domains, why Endermen haunt cities and still pick up blocks (a residual building instinct), why the ships carry dragon heads (the thing they built under), why First fragments grow on purpur (the older people reclaiming their last work), and why shulkers are there (the domain-evolved defenders left behind). Two architectures, one people, two stages.

| Vanilla element | What vanilla gives you | This design's reading | Verdict |
| --- | --- | --- | --- |
| Strongholds with libraries and a portal room | Overworld builders, unnamed, who knew how to reach the End | Overworld people who mapped a cluster and built entry points around it; satellites are survey stations, the Cluster Chart is their survey, the dragon motif on the vault means they knew what was there | Fits; state it in the doc |
| Eyes of Ender (pearl + blaze powder) | Point to strongholds | Enderman residue bound with Nether fire; the Drifting Eye is the same idea bound to something older | Fits |
| Enderman sounds are reversed speech | Unexplained | A degraded First language; the First speak the older form | Fits, and the Peeled unwinding is a good beat |
| Endermen hurt by water, teleport, carry blocks | Unexplained | Phase-collapse, void-nature, building instinct | Fits with the city addition above |
| Ancient City central frame, Echo Shards, Recovery Compass | An unused portal-shaped frame, a shard, a compass to your last death | The First's failed escape; an artifact that finds what is lost | The strongest retcon in the doc |
| Sculk spreads on death, Warden is sculk | Unexplained | First residue; the Warden as residue given shape; hesitation at an Echo Shard | Fits; the music disc story of something hunting in the dark still works |
| Phantoms from insomnia, cats hiss at them, membrane repairs elytra | Unexplained | Wyrm shadows bleeding through a thinned boundary; cats sense presences; membrane is End material | Fits. One stretch: vanilla phantoms are undead (Smite works). Leave that alone; "a shadow is not alive" is close enough |
| Chorus fruit teleports | Unexplained | Dimensional permeability | Fits |
| Piglins zombify in the Overworld | A conversion by wrong environment | The First converting inside a resummoned domain | Fits; a direct parallel players will recognise |
| Dragon egg, End crystals, resummon | First kill drops the egg; crystals resummon | Egg per kill, egg consumed to resummon | Changes vanilla; acceptable because clusters are many |
| End gateways | Post-kill shortcuts to outer islands | Replaced by the Eyrie's links | Retire cleanly; the Eyrie is the same promise done better |
| The End Poem | Plays on first exit | Play on the first passage through an Eyrie link after a kill. The poem's "long dream" reads better when the End is somewhere you live | Keep; it is the one text vanilla put here |
| Lodestone, Creaking Heart, resin, Heart of the Sea | Anchoring, ancient, old-growth, deep-sea items | Anchors, memory, ancient offerings | Fits as flavour; Creaking as "ancient entity" is thin, so keep it to one item |

Two cautions. First, the Eye at (0,0) must never be explained in the design doc either, or it will leak through a tooltip, an advancement or a changelog; give it a codename in code and no lore entry anywhere. Second, keep the three eras strictly ordered in every asset: First geometry is phased and impossible, purpur is heavy and stable, dragon-era things are organic. Players read architecture before they read anything else, and the eras only work if the styles never blur.

## Build order

The doc's six stages are the right shape but Stage 1 is half the mod. Below is the same content as 37 increments, each testable on its own, ordered so that nothing waits on an unbuilt system and the riskiest engineering (the per-cluster dragon fight) lands as early as its dependencies allow. Milestones M0–M2 are playable with no dragon at all: enter the End through a cluster, travel by portals, come home by the void. That is the smallest version in which the philosophy is visible.

| # | Mechanic | Depends on | Done when |
| --- | --- | --- | --- |
| M0 | Foundation |  |  |
| 1 | Cluster lattice + domain registry (saved data, pos-to-cluster lookup, debug command) | — | A command dumps every cluster and answers "which domain is this position in, and is it active" |
| 2 | Coordinate scaling library (dimension hierarchy from config, ×8 up, ÷8 down) | — | Unit tests pass for every dimension pair, including modded inserts |
| 3 | Void tears: ocean below Y 0, surface pools, touch transports, bottle, drink returns to spawn | 2 | Fall in at End (8000, 8000), surface at Overworld (1000, 1000) |
| 4 | Potion of Dimensional Phase + charge components (sugar, glowstone, amethyst) | 2, 3 | Drink in each dimension, arrive at the right place; Nether ceiling and End void edge cases handled |
| 5 | Positional End frames: stronghold frame lands at ×8, return frame comes back, arrival platform if void | 2 | A vanilla stronghold portal lands you at 8× its position and the return frame brings you back |
| M1 | Clusters and entry |  |  |
| 6 | Stronghold cluster placement (custom StructurePlacement from the lattice, nearest lookup for Eyes and /locate) | 1 | Eyes lead to the nearest satellite; /locate finds main and satellites |
| 7 | Satellite structure: trial-style rooms, miniboss, trial key, dragon-motif vault, 2×2 frame | 6 | Clear, key, vault opens, frame activates with 2–4 eyes |
| 8 | End cluster worldgen: Eyrie and satellite islands at exactly 8× the stronghold positions, dense domain terrain | 1 | Every Overworld entry lands on an island, never in void |
| 9 | Arrival room on satellite islands (return frame, chained portal half, broken-frame hint) | 5, 8 | Path B end to end without a dragon |
| 10 | Cluster Chart item (32:1 rendering of the cluster) | 1, 7 | Map matches the sky and the terrain |
| M2 | Portals |  |  |
| 11 | Portal block entity + item + pair registry (Anchor/Tether, recall, orphan re-pair) | 1 | Place, mine, carry, lose, recall, all round-trip with no dupes |
| 12 | Pearl activation and travel (players and leashed entities) | 11 | One pearl per trip; leashed Grazer follows |
| 13 | Tuning Fork, Nether and Overworld tuning, retune overwrites | 11 | Base-to-Eyrie link works |
| 14 | Degradation, Broken Portal item, XP Altar repair, shipped together | 11 | Six moves cracks, seventh breaks, altar repairs |
| 15 | Pre-placed satellite-to-Eyrie pairs, chained state, key unlocks one | 8, 11 | Key on the satellite half lights its Eyrie partner |
| 16 | Sky visualization: graph sync, Overworld sky layer, tier and state colors, merging, spyglass | 11 | A friend at home sees your new link appear |
| M3 | Dragons and domains |  |  |
| 17 | Per-cluster dragon fight controller: pillars, crystals, scoped boss bar, kill unlocks all, egg drops, gateways retired | 8, 15 | Two clusters can have two live dragons and two independent fights |
| 18 | Domain runtime: suppression by cloud-layer rule, breath clouds, boundary shimmer, Grounded and The Air Clears | 1, 17 | Fly under the layer and get pulled; climb above it and don't |
| 19 | Resummon ritual and portal permanence rule | 17 | Resummon re-chains only never-bidirectional links |
| 20 | Egg pulse and Draconic Compass | 17 | Both point at a live dragon |
| 21 | Enderman stare threshold, phased movement, calls, dragon-head pacification (all dimensions) | — | Can be built any time; no dependencies |
| 22 | Potion of Ascent: fall-flying flag, launch to cloud layer + 40, slow-fall on expiry | 18 | Full flight in a live domain, safe landing when it ends |
| M4 | Cities and loot |  |  |
| 23 | Domain and Decaying End City variants via processors | 1 | Same city, two states, chosen by domain registry at generation |
| 24 | Loot overhaul, Void Enchantments applied to held item, one-time altars | 23 | Sharpness VI on a sword by right-click; Mending excluded |
| 25 | Ender Relay (domain-scoped communal, else personal) and Ender Bundle | 1 | Two players in one domain share a pool; step outside and they don't |
| M5 | The First |  |  |
| 26 | First Hub structure + Lattice dimension (fixed position, virtual travel, skybox constellations, origin color, the Eye) | 1 | Cross 200,000 End blocks with no chunk loading |
| 27 | Drifting Ender Eye from Domain City vaults | 23, 26 | Drifts toward the nearest hub |
| 28 | The First entity: stretch-phase movement, voice, Taking from held/offhand, Ancient Debris response, sculk trail | — | Stand still holding a nether star and something happens |
| 29 | First village, Void Well, First Liquid (both methods), End Brewer | 28 | Bottle from the cloud without draining the well |
| 30 | Potion of Spatial Anchoring with its real recipe (stabilised chorus, breath, tears, liquid) | 18, 29 | Lattice to 200,000, drink, arrive at Overworld 200,000 |
| 31 | End Respawn Anchor: found, relocated, sculk/XP fuel, items return on death | 29 | Die charged, items at the anchor |
| 32 | Dead pockets: Ancient City portal, dead dimension, Echo Shard tuning creates a pocket | 11, 26 | A private void room per tuned pair |
| 33 | The Hollow, Void Motes, The Peeled, First conversion and mourning, colonization over time | 29, registry age | A resummon over colonists converts them |
| M6 | Ecology and biomes |  |  |
| 34 | Biome layer: distance-from-domain distribution, domain tags, Wastes, Chorus Grove, one esoteric gravity biome | 1, 8 | Biome follows distance, never noise |
| 35 | Core four: Breath Grazers, Wyrms with shedding, Endermites near portals dropping Eyes | 18 | All three loops renewable without a kill |
| 36 | The rest: Chorus Crawlers, Void Drifters, shulker variants, Domain Coral, Stabilised Chorus, Void Froglight | 34 | Each in its zone, presentation cold |
| 37 | Sound pass, compatibility pass, balance config | all | Eyes-closed zone test passes; every open question below has an answer |

## Open questions to add to the design doc

These are new since the doc's own Open Questions list, or are existing ones this review proposes an answer for. Each has a recommendation; the decision is yours.

- [ ] Portal supply: loot-only, or a late recipe gated on First fragments? Recommended: loot-only until playtesting, recipe behind config.
- [ ] Recall while another online player holds the Tether: allowed, or refused with a message on the Anchor? Recommended: allowed on a private server, config for public.
- [ ] Cloud layer height per dimension for the suppression and Ascent rule. Recommended: Y 160 in the End.
- [ ] Satellite spacing top end: 6,000 or 8,000 End blocks? Recommended: 6,000, to keep a 16,000-block Wastes gap.
- [ ] Eyes of Ender target: nearest satellite (recommended) or nearest main stronghold?
- [ ] Draconic Compass consumes the egg or returns it? Recommended: returns it.
- [ ] Charge modifiers: sugar / glowstone / amethyst (recommended) versus the doc's sugar / redstone / gunpowder, which collides with vanilla splash.
- [ ] Spatial Anchoring extended tier: drop it, or make it preserve Y as well?
- [ ] End City builders: adopt the "First in their final phase built the cities" reading, or name a separate people?
- [ ] End Poem trigger: first Eyrie link after a kill (recommended), or never.
- [ ] End Remastered: confirm whether vanilla eyes can fill frames under its config; drop or embrace accordingly.
- [ ] Ender Relay communal scoping as a config default: on for private servers, off for public.
- [ ] Void Shard to Prismarine: one-way lossy (recommended), or drop prismarine.
- [ ] Dead First Space tuning material: Echo Shard, creating a new pocket per tuned pair (recommended, closes the doc's open question).
- [ ] Balloon Fields: new name and colder presentation. Candidates: Drift Fields, The Slow, Still Reaches.
- [ ] "First" as a noun in compound names: keep The First for the race, rename their things (First Space to The Lattice, First Liquid to Well Water or Anchor, First Hub to Lattice Gate).
- [ ] Sound design section: per-zone ambient loops and the silence rule for the Lattice.

Already settled by you and carried through this review: 8× scale is fixed; \~4,000 Overworld / \~32,000 End between dragon islands; a key lights one Eyrie link and the kill lights all.
