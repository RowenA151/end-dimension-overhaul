# End Overhaul — design review summary and decision log (2026-09-27, updated 2026-09-30)

Full review: [design-review-2026-09-27-full.md](design-review-2026-09-27-full.md) (archived copy). Consolidated design: [docs/](../docs/).
Bestiary: [bestiary/](../bestiary/).

## Settled by Rowen (foundations)
- End scale is 8× the Overworld (64× the Nether). Non-negotiable; everything derives from it.
- Dragon islands ~4,000 Overworld blocks apart = ~32,000 End blocks (Rowen unsure if this is too dense in the Overworld; 6,000 / 48,000 proposed as alternative).
- A vault key lights one Eyrie portal; the dragon kill lights all of them.
- The End speeds up travel only through the portal network (one-time setup) or the Lattice + Spatial Anchoring potion (one-time fast trip).

## Decisions from the review pass (Rowen's answers)
Entry and clusters
- Custom StructurePlacement for stronghold clusters. Eyes of Ender lead to the nearest satellite.
- Safe entry room = a room with no immediate mobs. Stronghold End frames are two-way like Nether portals.
- All End biomes can take the domain effect via a runtime flag (domain registry), not biome tags.

Dragons and domains
- Per-cluster dragon fight controller required.
- A grounded player traverses the domain with an End mob or another non-elytra method.
- Chain-drag comes from placed objects (sculk-sensor-like) with a real animation; players can destroy them all to remove the grounding effect.
- Domain boundary = a cloud-based breath effect over the whole region; reaching the cloud is the boundary test.
- Dragon head pacification at standard range. Dual hitbox cut. Enderman behavior rework: undecided.
- Dragon egg: trophy / Draconic Compass / egg pulse. No longer the resummon key (see Heart).
- Vanilla end gateways retired.

Portals
- Homing Tether (Anchor / Tether / recall) accepted.
- Portals craftable but very, very expensive. Single block, dyeable, not multi-block.
- Animals and mobs pass through portals; anything leashed passes at one pearl each. Pearls renewable via Endermen.
- Tuning as designed; retuning overwrites. Degradation + XP Altar ship together.
- Sky: server-wide network everyone built; raw graph sent per player, rendered client-side, updated about once a minute. Projection and rendering as reviewed.

The First and the Lattice
- Lattice: player moves extremely rapidly; the fixed-position/virtual-travel approach accepted; view can be reworked; no need to render other players.
- First Hub portals CAN be destroyed — deliberate player agency.
- The Taking to be rethought — possibly the player throws items into the Void Well instead of inventory pull.
- Void Well refills in one day, from an unmineable block that aggros/kills if attacked. Player can empty it.
- Resummoning a dragon over First colonists converts them.
- Dead First Space is End-tier. Player-tuned portal to it creates a new private void pocket.
- Ancient City frame placement: to be worked out.
- End Respawn Anchor: craftable but really expensive.

Potions
- Charge modifiers: sugar / glowstone / amethyst.
- Splash and lingering dimensional potions allowed; effect should appear on both sides of the teleport if possible.
- Void tears gating (Phase never a first-entry route) is intended. Arrival rules: surface.

Cities, loot, storage
- No-GUI: no naturally spawning block has a GUI; End City chests removed too.
- Void Enchantments and altars: apply via mixin or direct right-click on the held item. Smithing templates TBD.
- Elytra can be distributed a bit more widely than ships only.
- Communal domain relay pool caps at 27. Ender Bundle "security" line removed.

Ecology
- Void tear ocean goes everywhere; riding a Drifter does not trigger transport.
- Void Shard ↔ Prismarine TBD (integrate what fits).
- Breath Grazers require an active domain or die/decay.
- End phantoms are a weaker variant and do not depend on insomnia.
- Sculk: only the First carry/grow it. Endermite Eye drop 2–5%.
- Ecology should be somewhat ethereal: ambient life appears and changes rapidly on the spot rather than persisting (loaded-chunk problem with density-as-age).

## Dragon: live-or-kill design (2026-09-30)
Problem stated by Rowen: dragons are too static and the kill is the obvious choice; the kill must still be rewarded (no vanilla "only the living mob gives things").

Living dragon gives services:
- Crystal tempering (proposed): cradle on each pillar top; item in cradle, hurt the dragon, its heal beam through the crystal raises one enchant +1 above max, crystal shatters (vanilla explosion damages dragon). One temper per item. Crystals craftable → repeatable.
- Passive XP: the dragon drops XP orbs while flying inside the Roost (accepted). Heal events also spill XP (proposed).
- Dragon Scales shed on perch, ~1 per perch cycle; 30–60 min of farming ≈ a kill's worth (accepted).
- The Roost (accepted): the inner zone around the dragon's perch/vault projects a very strong Sphere 3 — dense Grazers, Wyrms, coral, stabilised chorus, thick breath — plus an End storm with lightning in the sky (visual-only lightning entities, intensifies as crystals fall).
- Farms: Grazers, Wyrms, coral; cities stay intact.

Kill gives objects:
- Dragon Heart (accepted, revised): 1 per kill. REQUIRED to resummon (heart on the pedestal + 4 crystals) and NOT consumed by it — hearts are farmable through the kill/resummon loop; cost per heart = 4 crystals + the fight + the decay clock. Spare hearts placed elsewhere project a ~48-block mini-domain (breath, Grazer survival, coral, stabilised chorus) and restore Destabilised creatures that reach them.
- Dragon Head guaranteed drop (accepted).
- Dragon Wings (accepted with caveat): 2 wing membranes → Dragonwing Elytra, ignores Chain Posts, but burns durability much faster inside an active domain (~4×); repairable only with wing membrane or scales.
- Eyrie Vault (accepted): vanilla 1.21 vault semantics (per-player once, ejects items, no GUI), the dragon's perch is its lid — the dragon sits on its hoard. Opens only after that cluster's dragon dies; resummon does not reset it. Loot: Void Enchantments, template, Drifting Eye, a loose portal pair.
- Dragon Scales in bulk: 4–8 per kill (accepted).
- Breath storm (proposed): the Roost's storm/atmosphere collapses inward on death; minutes of bottleable clouds at the Eyrie; bigger for older domains.
- XP: vanilla pattern — big first-kill XP per cluster, small on repeats.

Kill's visible cost — Destabilised (accepted in principle, 2026-09-30):
- One status effect applied by the domain registry to every Sphere 3 creature outside an active domain or Heart zone. Visual model: strider out of lava (shiver, slow, cold/desaturated texture, grey breath particles). Conversion model: piglin in the Overworld (timer → permanent change).
- Grazers: minutes, then die. Wyrms: hours, then fall (final membranes). Shulkers: days, then shed → Shellless (permanent, part of city decay). Coral bleaches outward from the Eyrie over hours. Chain Posts crumble, dome and storm go.
- Reversible for anything still alive if the domain returns (resummon) or the creature reaches a placed Heart's zone — like a strider walking back into lava. Conversions are not reversible.
- Domain End Cities decay into Decaying End Cities over the following days (ships rot, elytra window closes). Resummon halts further decay but does not rebuild.

Explicitly out: dragon pet; anything the kill would gate that the design promised never to gate (cross-dim tuning, First access).

## Key recommendations still standing from the review
- One seeded cluster lattice is the source of truth for both dimensions; satellites 250–750 Overworld blocks from the main stronghold.
- Satellites 2,000–6,000 End blocks out; domain radius ~8,000; ~16,000 of Wastes between domains.
- Per-cluster dragon fight is the riskiest engineering item; build early.
- Lore addition: the First, mid-corruption inside newly stabilised domains, built the End Cities before becoming Endermen.
- Build order: 37 increments in 7 milestones (M0–M6); M0–M2 are playable with no dragon.

## Final decisions (2026-12-14)

Rowen reviewed the plan against Mojang's Sift (announced 2026-09-26, due 2027) and decided the first group below. Rowen then asked Claude to make every remaining decision in line with the theme and finalize the plan; the second group is those calls, each with its reason. Nothing in the design is open now ([resolved questions](../docs/18-resolved-questions.md)).

Decided by Rowen
- Cut the vanilla dragon; each cluster has a new dragon entity on the vanilla model. Reason: vanilla's dragon AI and fight are hard-wired to (0, 0).
- Accept the Sift risk to the Ancient City lore. The End becomes the First's home before they moved on, and the Ancient City frame is their door onward (likely the Sift).
- Mod items may carry tooltips but nothing ever opens a screen.
- Existing worlds are out of scope.
- Accept all review picks (4k spacing settled, Enderman stare threshold and head pacification, crystal tempering, Threshold Keeper, Anchored scale upgrade, Ancient City work built last, the Sift ideas), except the name: keep Rift Gate. Rift Gate is the player portal; Anchor and Tether name its halves.
- Add a sound plan.

Decided by Claude on Rowen's instruction (reason after each)
- The mod never touches the Ancient City's central frame; the Dead Lattice portal is a side frame beside it. Leaves Mojang's frame free so the Sift can't break the mod.
- Lore never names the Sift. Keeps it true whatever Mojang does.
- Rift Gate recipe ships enabled: Nether Star, two Lodestones, two Shulker Shells, four Crying Obsidian, one pair. "Very, very expensive" means a Wither per gate; shells keep it a way back, never a way in.
- Recall works even while another player holds the Tether; public preset refuses. Recall is the one rule and should not have exceptions by default.
- Private and public server presets (gate destruction, recall, Heart removal, communal Relay). Player agency stays the default without letting one player seal a gate for a public server.
- End Remastered not supported. It replaces the same stronghold and eye loop.
- Well Heart shriek: Darkness and a phase-away, the village's First gone for a day, no damage. "The dimension does not punish; it just becomes less", and the First's only hostility stays reserved for Aberrants.
- Offering table written down with usual and occasional responses and hidden modifiers. Lets it be built and tuned while players still only see patterns.
- Dragonwing Elytra: 864 durability, 4× domain drain, membrane 50%, scale 25%. Twice an elytra outside, half an elytra's life inside a domain.
- Dragon Scale upgrade is Anchored (items can't be lost to the void) with no combat stats. Keeps the kill's reward an object, not a power spike.
- Eyrie Vault always has a Rift Gate pair and a Drifting Ender Eye, plus two rolls. The kill should always open the network and the Lattice path.
- Destabilised timers in in-game time (Grazers 5 min, Wyrms 1 day, coral 2 days, shulkers 7 days, cities 10 days), computed from the clear tick. Readable in one play session for Grazers, a week for cities; correct even in unloaded chunks.
- Spatial Anchoring extended tier dropped; Void Shard and its prismarine conversion cut; Chorus Crawler cut; Still Reaches cut; large chorus trees worldgen-only. Fewer items and less whimsy; the Sift will own whimsy.
- End Respawn Anchor recipe: Creaking Heart, four Echo Shards, four Crying Obsidian. Echoes vanilla's anchor and the "remembers you" idea.
- Gravity done with bounded field volumes; still deferred. Contains the most engine-hostile feature.
- Enderman phased movement cut; their language lives in the sound plan.
- Breath tide: the domain cloud rises and falls with the moon (Y 144–176). Borrows the Sift's tides as a navigation skill.
- Sift slot reserved at Overworld tier with its own tuning material and a pink sky colour. Ready the day it ships.
- Names final: Lattice Gate (was First Hub), the Dead Lattice (was Dead First Space), Threshold Ruins.
- Teaching through ruin murals, one-line tooltips and advancements. No text explains lore.
- Performance budget per system added. A 32,000-block dimension has to make the void cheap.
- Releases: M0–M2 ship as a travel release; the sky moves to the end of M3. Art is vanilla-derived until M3, then original per milestone. Build on NeoForge 1.21.1 through M3, then decide on a port once the Sift's entry is known.

## Build decisions, 2026-12-14 (audit of M0 + M1)

- Default cluster spacing is 4,000 in code too, as docs/18 settled. The spawn cluster's neighbours re-roll their jitter so domains never touch at that spacing.
- Phase charges are separate potions and effects rather than a data component: vanilla shows a potency numeral for amplifiers (the half charge read "IV"), and separate effects keep splash, lingering and tipped arrows working with no extra code.
- The Eyrie gets an arrival room with a lit return frame, so the main stronghold's portal is two-way like every other frame.
- Murals, void-tear pools, ruin variants and an End-drawn Cluster Chart are increment 10a, after M1's core and before M2 ships.

## Build decisions, 2026-12-14 (M2, Rift Gates)

- The ruin vault hands the Trial Key back along with its loot, and the loot always includes a Rift Gate. The key is the only thing that unchains the arrival room's lattice half, and the design says satellites supply the first gates.
- A Rift Gate travels by pearl only; there is no walk-in surface. One pearl per traveler, and a leashed mob within 10 blocks follows for one more pearl.
- "Moves" count placements after the first. Cracks show at one third, two thirds and the full limit (6 by default); the seventh placement drops a Broken Rift Gate.
- ~~The XP Altar spends levels and eight sculk blocks around it per repair~~ (superseded 2026-12-15: it spends sculk only, see "Seeped Sculk"), turning them to deepslate, so an altar runs dry unless the player feeds it sculk.
- The Eyrie's lattice halves stand on purpur plinths in a ring 9 blocks out from the centre, one per satellite, each facing its satellite.
- XP Altars generate on the Overworld surface for now; moving them to the deep dark waits for the M4 loot pass.

## Build decisions, 2026-12-14 (Rowen's playtest and review sweep 1)

- A stronghold's End portal always lands on its cluster's Eyrie room, and a Threshold frame always lands in its satellite's arrival room, however far the portal room sits from the lattice point. Frames only exist at lattice points, so there is no distance limit.
- Right-clicking a Rift Gate half with an Ender Pearl spends the pearl and crosses, the same as throwing one at it. Only an empty hand reads the gate (describe, or recall when sneaking); any other item does its own thing.
- The Threshold Keeper's boss bar shows only to players within 24 blocks of it and 8 above or below (config), not to everyone in tracking range.
- The Threshold Ruin has no dragon heads. The head is the dragon's own drop (docs/05).
- The ruin vault gives its Rift Gate, and hands back the Trial Key, to the first opener only. That returned key is bound to its satellite and lights only that island's Eyrie link. A key straight from the Keeper is unbound and lights any one link.
- Rift Gates, Threshold frames and portals and the XP Altar are wither- and dragon-immune.
- The chain column over a lattice half goes when the half is lit.

## Build decisions, 2026-12-14 (review sweep 1, P2; Rowen asleep, calls made by Claude)

- Dimensional Phase affects only whoever drinks it. The splash, lingering and tipped-arrow variants vanilla makes for every potion are inert, so Phase can't move another player or a mob between dimensions.
- A player riding anything is thrown clear when they fall into void tears and carried home like anyone else. Only a ridden Void Drifter (later) will float.
- The Threshold Keeper counts as an enemy. On Peaceful it stands its post without fighting, and it never despawns, because it holds the ruin's only key.
- A mob that steps onto a lit Rift Gate half walks through to the partner for free (docs/06: "animals and mobs pass"). It then waits 5 seconds before it can pass again. Players still pay a pearl, leashed mobs still go with their player, and bosses never pass.
- Follow-up after review: a mob steps out beside the partner half rather than on top of it, so it doesn't walk straight back. The Keeper is tagged `c:bosses`, so it never walks through a gate with the ruin's key. Village golems now treat the Keeper as an enemy, which is fine: they never come down into the ruin.

## Build decisions, 2026-12-14 (Threshold Keeper as a boss; Rowen asked for it, calls made by Claude)

- Three phases by health on top of docs/03's moves. Guard has the melee, pull and sweep. Unbound (below 60%) has a double sweep and the Chain Slam. Bared Eye (below 25%) is faster, has longer openings and the Eye's Glare, a charged beam you dodge by breaking line of sight. Each new move teaches the next zone: the slam previews the domain's grounding, and the Glare previews reading the dragon's breath.
- It is dormant until approached or struck, and the bar shows only once it wakes. The ruin then reads as a tomb, not an arena, and players can look around first.
- Projectiles do half damage unless the Eye is exposed, which stops the fight being cheesed from the stair.
- Reset: with no target in its hall for 10 seconds it walks home and heals to the top of its current phase. Phases never reset.
- The hall's four pillars are now 2×2 so they give real cover from the Glare.
- Art stays the recoloured golem until Rowen's Blockbench model is final. The sweep and slam play the golem's swing.

## Build decisions, 2026-12-14 (M3 step 17, one dragon per cluster; calls made by Claude)
- The cluster dragon is vanilla's dragon (model, sounds, breath, phases) flown around its own perch: its flight nodes, landing and takeoff are shifted from (0, 0) to the perch, and it counts the crystals on its own pillars. The "new AI" of docs/05 (moving centre, patrol route, perch cycle) comes with step 18, the domain runtime it depends on.
- The perch sits 56 blocks south of the Eyrie center, clear of the arrival room and its ring of Rift Gate halves. Ten obsidian pillars ring it at 30 blocks; the two shortest are caged, as in vanilla.
- A cluster has one recorded dragon. A new one rises only when none is recorded (first visit, or the old one was discarded by an admin). A recorded dragon that wandered into an unloaded chunk is fetched by loading the chunk it was last seen in, never replaced; any other dragon of that cluster leaves on its own. The kill counts only for the recorded dragon.
- The boss bar shows to players inside the dragon's domain only, so two fights never share a bar.
- On a kill, every Eyrie link of the cluster is lit in the registry at once; the gate blocks in loaded chunks drop their chains one by one (10 ticks apart), and halves in unloaded chunks drop theirs when their chunk loads. A kill never loads or generates chunks out at the satellites.
- End gateways stay retired: there is no vanilla fight, so none are made.
- Known for later: the dragon can still break unprotected Eyrie blocks (purpur, end stone bricks) like vanilla's; and the client draws the head pose during landing as if the perch were at (0, 0). Both wait for the custom model and the step 18 runtime.

## Build decisions, 2026-12-14 (M3 step 18, domain runtime; calls made by Claude)
- The breath cloud layer's height follows the moon: 176 at full moon, 144 at new moon, 160 mean (config), as docs/04 says. The client draws it as a drifting band of dragon's breath around the player, only inside an active domain; only an "in domain" flag is sent, and the client works out the tide from its own day time.
- Chain Posts are a block placed by world gen on domain land, at most one per chunk, likelier toward the Eyrie (25% at the Eyrie, 6% at the edge, config). They are points of interest, so finding the nearest is cheap. A post's reach (48, config) is horizontal: a flier high above a post is still held, as long as they are under the cloud.
- Grounding allows a short burst: a survival player fall-flying under the cloud within a post's reach for two seconds (config) is dragged down. The drag folds the elytra, pulls down at 1.2 blocks a tick, draws a chain trail from the post and plays the dragon's roar. Over a void gap it pulls across toward the post's island instead of down into the void. There is no fall damage until the player next stands on something, and logging out mid-drag does not escape it. Creative and spectator players are never held.
- Posts break with a pickaxe and drop one to three chains. A post in a slain domain holds no one; crumbling them on a kill waits for the Destabilised timers (step 21).
- Breath: harmless dragon's-breath clouds settle on land near players in an active domain every 15 seconds at 40% chance at the edge, up to 60% at the Eyrie, at most four within 32 blocks (config). A glass bottle fills from them as from the dragon's own; each fill thins the cloud.
- Chain Posts are dragon-immune: the dragon's wings don't clear its own anchors.
- The client draws the cloud layer from the server's mean and amplitude, so what players see is where grounding stops.
- "Grounded" fires on the first drag; "The Air Clears" fires on leaving a living dragon's domain (not when the dragon dies around you). Both sit in the End advancement tab.
- Deferred: the dragon replanting broken posts along its patrol (needs the patrol AI), posts thickening along the dragon's routes, the Dragonwing Elytra's exemption (the item comes with step 20), and the dome-like edge distortion seen from outside.

## Build decisions, 2026-12-14 (M3 step 19, the Roost; calls made by Claude)
- The Roost is the circle of 80 blocks (config) around the perch, while its dragon lives.
- Falling XP: flying (not perched) over the Roost with someone standing in it, the dragon drops a 2-point orb every 5 seconds (config), about 1,400 XP an hour of flight. A repeat kill pays 500, so an hour under the dragon is worth more than killing it again but far less than a first kill.
- Dragon Scales: one is shed every 5 to 8 minutes (docs/05's perch cycle; config), onto the perch or under the dragon if it is over the Roost, only while someone is in the Roost. A scale lasts 10 minutes on the ground (twice an item's life) and no more are shed while 16 lie loose (config), so an empty Roost never piles up. That is 7 to 12 an hour, so 30 to 60 minutes matches a kill's 4 to 8. Until the patrol AI exists the cycle is a timer. The scale is an item for now; its uses (Anchored, Dragonwing repairs) come with step 20.
- The storm: lightning on a random pillar top or the perch, every 30 seconds while all crystals stand, quickening to every 5 seconds once all have fallen (config); a falling crystal quickens it at once. The bolt is only shown to players within 256 blocks and never exists on the server, so it has no fire, damage, mob conversions, lightning-rod pulses, copper scraping or advancements, and the thunder stays in and around the Roost.
- Breath in the Roost settles four times as often, at a 60% chance, and up to four times as many clouds may hang there (config), so it can be bottled by walking.
- The Roost runs only while a player stands in it and the perch is loaded. Its timers live in memory, so a restart starts a new perch cycle.
- Deferred: Sphere 3 creatures at full density (the ecology steps), the crystal hum and storm rumble sounds (the sound pass).

## Build decisions, 2026-12-14 (M3 step 20, kill rewards; calls made by Claude)
- Every object of docs/05 drops on the perch floor beside the bedrock post when a cluster's dragon dies: one Dragon Heart, one Dragon Head, two Wing Membranes and 4 to 8 Dragon Scales (config). The Heart and Head never despawn (the Heart is the only way to resummon); the rest last 10 minutes. The objects drop whatever doMobLoot says; only the XP follows it.
- XP is paid on the perch: 12,000 for a cluster's first kill, 500 for each later one (vanilla's pattern, config), under doMobLoot. Vanilla's death-animation XP is switched off for the cluster dragon so it is not paid twice.
- The breath storm: the Roost's air collapses onto the Eyrie as 12 bottleable clouds plus one per in-game day the domain lived (at most 40), hanging for 5 minutes (config). Older domains collapse harder.
- The Eyrie Vault is a vanilla vault in a chamber under the dais, reached by a ladder shaft from its south rim. Its key is a Dragon Scale: the dragon's own shed scale opens its hoard. It stays sealed while the dragon lives (a right-click says "The dragon sits on its hoard") and then follows vanilla rules: once per player, items ejected, no screen; a resummon does not reset it.
- Vault loot: always one Rift Gate, plus two rolls from an enchanted book (standing in for Void Enchantments until they exist), the Spire armour trim template (the End trim) and 2 to 4 Dragon Scales. The Drifting Ender Eye joins it when that item is built.
- The Heart's resummon and its mini-domain, and the Dragonwing Elytra and Anchored upgrade, come with steps 21, 22 and a later crafting step; the items carry neutral tooltips until then.

## Build decisions, 2026-12-14 (M3 step 21, Destabilised and the Heart's shelter; calls made by Claude)
- Destabilised is a harmful effect: 30% slower (config), shedding white ash. It is applied only to creatures with a fate in config that stand in a dead domain (slain or abandoned) and outside a placed Heart's zone, and lasts exactly the grace left; the fate is met by the system, not by the effect ending. Creatures of the Wastes and of living domains are never touched, so vanilla End Cities' shulkers in the Wastes are safe.
- Fates (config, "type=grace:fate"): Breath Grazers 5 minutes then die, Wyrms 1 day then fall, Shulkers 7 days then shed their shell. Until the Shellless exists, a shulker that sheds drops its shell and fades; the Grazer and Wyrm lines wait for those mobs (M6).
- The clock starts at the domain's death (the registry's clear tick) and is stored on the creature, so a creature unloaded for days meets its fate the moment it loads; a clock from before a resummon never runs ahead of the latest death. In shelter it recovers and the clock is cleared. A named creature (or a kept, non-shulker one) is never taken: it stays Destabilised until a Heart or a resummon saves it.
- A Dragon Heart is now a placeable block (it was an item). Placed anywhere, it shelters 48 blocks around it (config) and breathes like a domain's edge. Placed Hearts are kept in a small registry, so shelter is a distance check. It is dragon- and wither-immune, fluids can't wash it away, and it drops itself.
- Chain Posts standing in a dead domain crumble as players come within a post's reach of them, rather than all at once across 8,000 blocks of mostly unloaded land; a post that never crumbles holds no one anyway.
- Deferred: the shiver and the cold grey texture (need a client renderer hook), coral bleaching and city decay (with coral and cities, M4 and M6).

## Build decisions, 2026-12-14 (M3 step 22, the resummon; calls made by Claude)
- The pedestal is the block on top of the perch's bedrock post. A slain (or abandoned) cluster resummons when a Dragon Heart stands there and 4 of its pillars (config, at most the pillar count; "the price of four crystals") each carry an End Crystal a player set, with a player near the perch. Crystals left standing from the fight never pay, and four crowded onto one pillar count once. Players must clear the pillar fire to set a crystal on the cap, as in vanilla.
- The resummon consumes the crystals placed and crowns every pillar with a fresh one, like vanilla's respawn rebuilding the pillars. Pillars still crowned keep their crystal. The Heart stays on the pedestal; the dragon lands, takes off and dies on the post under it, never on the Heart. If no dragon can rise, nothing is spent. Anyone can take the Heart off afterwards; it changes nothing until the next death.
- The domain is active again from that tick: Destabilised creatures recover on their next check, posts hold again, breath and the Roost storm return. The Eyrie Vault seals again while the new dragon lives, but its per-player record is kept (vanilla rules, docs/05).
- Re-chaining (docs/06, Permanence): each lattice link of the cluster re-chains, with its chains hung again, unless it was travelled in both directions. Two more stay lit: a link a player lit with a Trial Key (the key's reward is not undone by someone else's resummon), and one whose half a player has mined and carried off (it is that player's now). Lattice links lit before this build carry no key or taken mark; existing worlds are out of scope. Halves in unloaded chunks show the change when their chunk loads.
- A later kill drops another Heart and pays repeat-kill XP; the first-kill XP is paid once per cluster. Hearts are farmable through the kill-and-resummon loop, as designed.
- Deferred: colonist conversion of the First into Aberrant Endermen (needs the First, M6).

## Build decisions, 2026-12-14 (M3 step 23, the egg pulse and the Draconic Compass; calls made by Claude)
- With the vanilla dragon cut, the egg comes from each cluster's first kill (config): one egg per cluster, ever. It drops beside the post with the Heart and Head and never despawns. It is not set on the post as vanilla does, because the post's top is the Heart's pedestal and a touched egg teleports, which on a perch island can mean the void.
- Both the egg and the compass find the nearest living dragon within 2 lattice cells (config): the dragon itself if it is loaded, else over its perch. A cluster's dragon lives while its domain is active, including clusters no one has reached yet. They work only in the End; elsewhere the compass spins and the egg is still.
- The egg, held in the offhand, pulses for its holder alone: a heartbeat and a puff of reverse-portal particles, every 8 ticks within 64 blocks of a dragon, slowing to every 80 ticks at 16,000 blocks (half a cell) and beyond (config), so it quickens over a whole journey between clusters.
- The Draconic Compass is the egg and an Eye of Ender, shapeless; the egg is spent. It turns like a lodestone compass and reuses the compass art until the art pass. It updates once a second while carried; one left in a chest or frame keeps its last bearing.

## Build decisions, 2026-12-14 (M3 step 24, the Potion of Ascent; calls made by Claude)
- Brewing: Awkward + Phantom Membrane stays vanilla's Slow Falling, so Ascent is Slow Falling (or long Slow Falling) + a second Phantom Membrane. Charges stretch the duration, as docs/09 says: Sugar half, Glowstone double, Amethyst triple (the Phase charge values). A standard potion lasts 90 seconds (config). Coral Dust extends it when coral exists.
- Drinking launches the drinker to the cloud layer plus 40 blocks (config): in the End the breath tide's current height, elsewhere vanilla's cloud height 192 (config). The launch is a hidden Levitation at about 30 blocks a second, so the client and the server move the player together. It stops at the height, after 20 ticks without climbing (a roof), or after 20 seconds (config). A dimension with a ceiling (the Nether) gives the wings but no launch.
- Only the drinker launches (a potion of their own: drunk, or a splash, lingering cloud or arrow of theirs). Ascent from someone else gives wings and fall immunity but never throws a player into the sky. Mobs are never launched. Drinking again while it lasts launches again.
- At the top, phantom wings open: the fall-flying flag with no elytra, so a chestplate stays on. An elytra worn as well wears as usual. Rockets boost the wings as they would an elytra. Wings can be reopened with jump as with an elytra. Below the cloud layer in a domain, Chain Posts ground a winged player like any flier.
- No fall damage while Ascent lasts (flying into a wall still hurts). If it ends in the air (or is drunk away with milk), Slow Falling carries the player down and ends the moment they touch down; Slow Falling of their own is stretched to the ground and never taken away. Death, logout or a change of dimension end a launch (a new dimension aims again).
- The hidden Levitation of the launch earns vanilla's "Great View From Up Here"; that fits.
- Deferred: the wings' look (a phantom-wing layer on the player model, the art pass), Wyrm membranes (M6), Coral Dust (M4).

## Build decisions, 2026-12-14 (M3 step 25, Enderman stare and dragon-head pacification; calls made by Claude)
- Everywhere, not just the End: an Enderman takes offence only after 3 seconds (60 ticks, config) of unbroken eye contact, measured with vanilla's own gaze test on every tick of the player. A flicker off its eyes of up to 4 ticks (config) still counts as unbroken; looking away for longer starts the count again. Only the first offence waits: an Enderman already after the player freezes and dodges under a look at once, as in vanilla. Hitting an Enderman still angers it at once. One Enderman (the nearest in the gaze) is tracked per player at a time.
- A dragon head worn on the head or held in the offhand calms Endermen: no stare angers them, and they see the player as vanilla sees an unarmoured invisible player (visibility 0.07, config), so they don't seek the player out. A provoked Enderman still fights back, but once it loses the player it can only find them again within about 4 blocks, so the head is also an escape. It hides the player from Endermen only, not from other mobs. A carved pumpkin keeps its vanilla effect.
- The Dragon Head is a guaranteed drop of every cluster kill (step 20), so pacification is a boss reward, as docs/05 intends.

## Build decisions, 2026-12-14 (M3 step 16, the sky; calls made by Claude)
- One light per placed half of every lit pair, in End space (Overworld × 8, Nether × 64). Chained lattice halves show nothing until lit. A lattice half nobody has visited yet shows where generation put it.
- Kinds: a satellite's half and every player pair are small dim white; the Eyrie's half of a lattice link is medium purple; Lattice Gates (large amber) and Sift links (pink) are ready for when those exist.
- Tints, strongest first: red for an orphaned half (its partner was placed once and is now carried), green for a half set in the Overworld, dim grey inside an active domain. A half whose partner is not placed flickers.
- Elevation: a light d End blocks away sits at atan(8000 / d) above the horizon (config): overhead when near, 45° at 8,000 blocks, sinking toward the horizon. Lights within 2° merge (config); a merged light takes the largest kind and strongest tint among them and grows a little with its count.
- The server rebuilds the graph once a second and sends it to everyone only when it changed, and to each player on joining. The client draws it after the stars, fading with daylight and rain as the stars do, in the Overworld only.
- A spyglass held within 1.5° of a light for a second names it on the action bar, with its state and how many lights it stands for. The amethyst-enhanced spyglass (filter by type, longer range) is deferred to the item pass.
- After review: lights are sized well above stars (satellite 0.55, Sift 0.75, Eyrie 0.95, Lattice 1.4 at 100 blocks, `sky.lightScale`), drawn as a bright core over a soft halo in saturated colours, at full strength at night (vanilla star brightness × 2). Without this they read as ordinary stars and the acceptance test ("a friend at home sees the new link") was not visibly met.
- A merged light flickers if ANY light in it is loose (a loose Tether is the thing worth noticing); each flickers on its own phase, seeded from its position.
- A lattice half nobody has visited stays at its generated spot even after its partner is mined; only a half that was itself mined or vanished (`moved`) leaves the sky. A half whose spot cannot be worked out is neither drawn nor makes its partner look orphaned.
- Over `sky.maxNodes`, the world's lattice links keep their place before players' pairs; the server warns once in the log.
- The server sends its scale, halfway distance and merge angle with the graph, so every client draws the same sky. Positions go as floats. Players without the mod (or a test's mock player) are skipped: the channel is optional.
- The lights hide wherever vanilla hides the stars: lava or powder snow in the eyes, Blindness or Darkness, a foggy biome or a boss's world fog, a non-normal sky. The moon does not dim them (stars ignore it too). Shader packs (Iris) draw their own sky and may hide or restyle these lights; not handled.
- The spyglass also needs open sky above the player, waits `sky.spyglassTicks` (20), and keeps hold of a light while the view stays on it.

## Build decisions, 2026-12-14 (M4 step 26, Domain and Decaying End Cities; calls made by Claude)
- Vanilla End Cities keep vanilla placement (the end_cities structure set) and layout. The state is decided once per city, when its pieces are laid out (structure starts), stamped on every piece and saved with it, so a city whose chunks generate days apart, or that straddles a domain's edge, is one state throughout. Only cities in the End change; one placed elsewhere by command stays vanilla.
- Domain City: within the nearest domain's radius × 1.15 (`cities.domainEdge`, the "edge" in docs/10), and the domain is alive, never recorded, or died less than 10 in-game days ago (`cities.decayDays`). Anything else, including the Wastes and an ABANDONED (fully decayed) domain, is a Decaying City. A resummoned domain counts as alive for cities generated after the resummon: new ground, not rebuilt ground. A city generated in a domain that died recently is still a Domain City; carrying an existing city into decay at runtime is the deferred city-decay timer (step 21 follow-up).
- World gen reads the Overworld game time as of the last server tick, and an immutable copy of the domain registry that is republished on every change and loaded when the Overworld loads, never the live map or the server level (thread safety, C2ME).
- Decaying: tower tops are gone 60% of the time (`topsLost`), each bridge span 30% (`bridgeGaps`); 35% of purpur blocks and pillars become Crumbled Purpur (`crumble`) and 7% fall away (`holes`), with stairs and slabs losing twice that; 70% of end rods and magenta glass are gone (`lightsLost`; stairs and slabs use `trimHolesFactor`); ships decay 1.8× harder (`shipDecay`). A surviving elytra's wall is patched with Crumbled Purpur if it fell away, so the frame never drops it as a loose item. Ladders or rods beside a hole may still pop when a neighbour updates; accepted. Every roll is seeded from the world seed and the block position, so neighbouring chunks agree.
- Decaying: no shulkers (shellless shulkers come with the creature pass, M6); a ship keeps its elytra half the time (`elytraChance`), with about 20% durability left (`elytraDurability`). Domain ships keep vanilla's full elytra.
- Crumbled Purpur is a new building block (original texture, drops itself, pickaxe). Chests in both states stay vanilla until the loot pass (step 27) turns them into vaults.
- Not in this step: void-tear pools seeping through lower levels and First architecture on the purpur (need the First's blocks, M5); "crashed" ships are shown as heavier decay rather than tilted hulls.

## Build decisions, 2026-12-14 (review sweep 2 fixes; calls made by Claude)
- Deferred M3 work is now a tracked row, 16a in docs/15: dragon patrol and perch AI with in-person post replanting and route thickening, Dragonwing Elytra, Anchored upgrade, runtime city and coral decay, dome distortion, amethyst spyglass.
- Chain Posts come back until the patrol exists. Which chunks hold a post is now one fixed per-chunk roll at the feature's density, measured from the chunk centre (`ChainPostFeature.holdsPost`). World gen and replanting share it, so replanting restores the domain and never thickens it. Every 5 minutes (`domain.postReplantInterval`), around each non-spectator player in a living domain, one loaded chunk within 6 chunks that has lost its post gets it back. A resummon replants every lost post in loaded chunks within view of the perch and of players in the End (docs/05: a resummoned domain's posts hold). Chunks out of view catch up through the timer. A lazy restore on chunk load is deferred to the patrol (16a). Replanted posts go only on natural End stone (End stone or air around it), never next to a player or on a mob.
- Phase follows Ascent's rule: your own potion moves you, whether drunk, thrown or left lingering by you. It never moves anyone else. Splash and lingering Phase are no longer duds. Tipped Phase arrows still do nothing: vanilla applies arrow effects as ticking effects, and Phase is instant only. Accepted, since shooting yourself is no way to travel.
- Mobs and gates (`rift.mobsPass`): by default only non-monsters walk through a lit gate on their own (PASSIVE). ALL is docs/06 as written; NONE turns it off. Leashed mobs still follow their player. This narrows docs/06's "animals and mobs pass" so a base gate is not a door for zombies and Endermen. Flagged to Rowen; one config flip restores the original.
- A cluster dragon's death roar carries 512 blocks (`dragon.deathRoarRange`) instead of to every player in every dimension. The vanilla dragon keeps vanilla behaviour.

## Build decisions, 2026-12-14 (M4 step 27a, Void Enchantments and End City vaults; calls made by Claude)
- Step 27 ships in two parts: 27a is Void Enchantments, the loot overhaul and End City chests becoming vaults; 27b is the one-time enchanting altars.
- A Void Enchantment item names one enchantment. Used with the target held in the other hand, it sets that enchantment one level above the enchantment's own maximum (Sharpness VI), so a mod that raises a maximum raises the ceiling too. It is consumed.
  - It refuses books, unsupported items, conflicting enchantments and items already at the ceiling, each with an action-bar line.
  - The allow-list is the enchantment tag `#endoverhaul:void_enchantable`: Sharpness, Efficiency, the four Protections, Unbreaking, Power, Looting, Fortune, Piercing. Modpacks can edit it. Depth Strider is dropped from docs/10's list: its effect caps at level III, so IV would do nothing ("where +1 means something").
  - Hold it in the main hand with the target in the off hand. A refused Void keeps the click, so armour or a bow in the other hand is not used by mistake.
  - Afterwards, an anvil combining the item with the same enchantment clamps it back to the vanilla maximum, and a grindstone strips it. Accepted: the Void and the altars are the only way above max, and anvils stay vanilla.
  - The creative tab lists one Void Enchantment per allowed enchantment.
- No screens in the End: every End City chest becomes a vault.
  - **Domain City:** a vanilla vault keyed with a Shulker Shell (the city's guardians carry its keys), using `vault/end_city`. That table drops Void Enchantments, the spire trim, XP bottles, glowstone, redstone, shulker shells, chorus, pearls, dragon's breath and rarely skulls. A nether star is a separate 3% roll per vault (4% in Decaying vaults). There is no diamond or iron gear.
  - **Decaying City:** a Cracked Vault (new block, vanilla vault art, as hard to break as a vault, drops nothing). Its lock is broken, so it opens by hand once per player. Its `vault/decaying_city` table leans to energy-dense materials, with a rare Void Enchantment.
- The Eyrie Vault's enchanted-book roll is now a Void Enchantment (docs/05).
- Not yet: First Liquid, architectural fragments and ground fragment blocks in Decaying Cities (M5 materials); the Drifting Ender Eye in the Eyrie Vault (M5).

## Build decisions, 2026-12-14 (M4 step 27b, one-time enchanting altars; calls made by Claude)
- Each End City has one Void Altar, in the middle of its first base floor (the start piece; the house towers reuse that template but get none). It replaces nothing but air, and `cities.altars` turns them off.
- **Domain City:** the altar names one enchantment from `#endoverhaul:void_enchantable`, rolled from the world seed and its position, weighted by vanilla enchantment weight. Used with an item, it applies that enchantment one above max, as a Void Enchantment does. It refuses what the Void refuses and stays unspent.
- **Decaying City:** the rune is worn away. Used with an item, it picks among the allowed enchantments that item can take now, weighted the same way. An item nothing fits is refused and the altar stays unspent.
- docs/10's "rune and crystal colour" became a rune read by right-clicking the altar with an empty hand (action-bar line). There is one block model for every enchantment instead of a colour per enchantment. Crystal colours can come with final art.
- One use each, for anyone: a spent altar goes dark (obsidian-topped model, no light, no particles) and is kept as a landmark. It is unbreakable in survival, like a vault, and drops nothing. It takes one item at a time, never a stack.
- Art for now: enchanting-table shape with crying obsidian and the respawn anchor's top; final art is still to come.

## Build decisions, 2026-12-14 (M4 step 28, Ender Relay; calls made by Claude)
- A Relay is a generated block, never crafted. It is unbreakable in survival and drops nothing, like a vault, so a shared drop point cannot be torn out. Its art is placeholder: obsidian with a teal eye slot.
- Crouch and use with an item puts the whole held stack in. Use (or crouch with an empty hand) takes the most recent stack out: into the hand if it is empty, otherwise into the pack. What does not fit stays on top of the pool. Every result is an action-bar line that says whose pool it was and how full it is, so a refusal is visible.
- The pool is a stack of 27 slots. A deposit merges onto the top stack if it is the same item, then takes the slot above it, then any gap.
- **Personal pool:** the player's vanilla ender chest inventory. A player who places their own ender chest sees the same items, and nothing new is stored per player.
- **Communal pool:** inside a living domain, one pool per domain, 27 stacks (`relay.communalStacks`), saved with the Overworld. `relay.communal` (on by default) turns it off: every Relay is then personal, and a domain's Relays still give back what was left in common, as a fallen domain's do. Lowering `relay.communalStacks` limits deposits only, so nothing above the new cap is stranded. Machine fake players (deployers) cannot use Relays. A creative player is handed a stack only into an empty hand.
- **When a dragon dies:** that domain's Relays turn personal at once. Deposits go to the player's own pool. Takes first hand out whatever was left in the common pool, first come, until it is empty, so nothing is stranded. If the domain is resummoned, the common pool is shared again.
- **Where they generate:** on End land as a small end stone brick shrine (5×5 dais, obsidian heart, two end rods), about one per 20×20 chunks, standing on the surface. This covers domains and Wastes islands alike, since a domain needs Relays for the communal pool to mean anything. No shrine within 160 blocks of an Eyrie (`relay.eyrieClearance`), and only on roughly level ground.
- **In villages:** a 3×3 Relay plot joins the houses pool of all five vanilla village types (`relay.villageWeight` 3), so villages build one along a street. "Village edges" is read as "a plot of the village"; a terminator-only placement would be rare and fragile. Overworld Relays are always personal.
- The Ender Bundle stays deferred (docs/10).

## Build decisions, 2026-12-14 (M5 step 29a, Lattice Gates and Lattice travel; calls made by Claude)
- Step 29 ships in two parts. 29a is the gates, the Lattice dimension and travel. 29b is the constellation skybox, what is above, and gates as amber lights in the night sky.
- Where gates stand: at most one gate in each 48,000 × 48,000 End-block region (`lattice.gateRegion`). The gate sits near a point where four clusters meet (the centroid of their centres), nudged up to 3,000 blocks by the seed. Every candidate within 10,000 blocks of any domain's edge is dropped (`lattice.gateClearance`). This is pure and seeded (`LatticeGates`), so world gen, travel and later the sky all agree. About nine regions in ten hold a gate.
- A gate is a small end stone island at y 64 (`lattice.gateFloorY`) with an end stone brick court. A crying obsidian frame holds a fixed 2×3 portal, and ochre froglights crown it (gates are amber in the sky).
- The portal block is unbreakable, but the frame is crying obsidian and can be mined. Break any of it and the portal goes out; the gate is then sealed for good (`LatticeSeals`): never an entry or an arrival again. Only players pass through. A survival player stands in the portal for 1 second (`lattice.portalTicks`); creative is instant.
- In the Lattice the player is parked, alone, in a 1×2 barrier cell in a void dimension (`endoverhaul:lattice`). Each player has their own cell, 1,024 blocks apart and beyond tracking range, so travellers never see each other. Damage is cancelled there except /kill. There is no sound or music. The trip (a virtual End position) is saved with the player, so a logout or a restart resumes it.
- Navigation (`LatticeNav`, pure):
  - Look within 6° of a visible gate (`lattice.aimDegrees`) and the trip accelerates toward it, reaching 1,024 End blocks a second after 4 seconds. Look away and it coasts and slows to a stop in 2 seconds. Looking steeply up or down never steers, so you can look at what is above.
  - On entry, the gates within 120,000 blocks are visible. At half speed or more, gates ahead (within 20° of travel) resolve out to 400,000.
  - You arrive at the gate you are aimed at when you pass within 64 blocks of it. At speed you stream past other gates (they line up on the cluster grid). Once below a quarter of top speed, any gate takes you. The entry gate counts only after you have left it.
  - On arrival you stand three blocks out from the gate's portal, facing away. Only that gate's chunk and the chunk you stand in are loaded; the crossing loads none.
- Smoke check: about 128,000 End blocks crossed in 126 seconds with no End chunk loaded on the way.
- Review fixes for 29a:
  - Water, lava and buckets can't wash a portal out.
  - The wither and the dragon can't break a portal. The same goes for the unbreakable Relay, Void Altar and Cracked Vault (dragon_immune and wither_immune tags).
  - Arrival never drops a traveller into the void: if the court is gone, a 3×3 end stone pad is placed, and the two blocks above are cleared.
  - A way out: crouch for 3 seconds (`latticeGates.leaveTicks`), or find every gate in sight sealed, and the Lattice lets you out at the gate you came in by. If that gate is sealed, you go back to your spawn, without spending a respawn anchor charge.
  - Each traveller gets a free parking cell, so two travellers never share one.
  - Relay shrines keep 96 blocks clear of gates.
  - The config section is `latticeGates`.
- Not yet: End Cities in the Wastes don't avoid gates. That is rare, since a city needs land, and a city over a gate leaves the gate island intact under its own blocks.

## Build decisions, 2026-12-14 (review sweep 3 fixes; calls made by Claude)
- A Relay gives back the latest deposit even from a hand-arranged ender chest. Each pool keeps its deposit order: the personal one on the player (kept through death, like the chest), the communal one with the domain's pool. With no recorded deposits left, a take falls back to the highest slot.
- Post replanting never loads a neighbouring chunk to check the ground; a column on an unloaded edge is skipped.
- M4's deferrals are tracked as row 28a in docs/15.
- The Cracked Vault is unbreakable in survival, like the vault, so one player can't wipe it for everyone. Machine fake players can't open it.
- Relay shrines keep 2 chunks clear of End City placement spots (exclusion zone). That costs about 15% of End shrines, including some in the void where no city stands; 4 chunks would have cost about 42%.
- An altar is only placed into open air.
- Flagged to Rowen, not changed: village Relays give players who have never been to the End their ender chest's 27 slots early. Village Relays can be turned off with `relay.villageWeight` 0.

## Build decisions, 2026-12-14 (M5 step 29b, the Lattice sky; calls made by Claude)
- Inside the Lattice the black sky shows every visible gate as an amber constellation of 4 to 7 soft stars joined by faint threads, set at the gate's true bearing from the traveller's virtual position. Elevation is fixed per gate by its hash, within ±30°, so constellations don't all sit on the horizon and a gate keeps its place in the sky as you fly.
- A constellation's size follows its apparent distance: radius = atan(1,500 / (distance / 8)), clamped to 1.2°–18°. Near gates swell as you close in.
- The gate you came in by is teal. The gate you are aimed at gets a white-hot core, so it is clear what you are steering toward.
- A faint field of 900 fixed white stars gives a sense of turning.
- Every sky number is config (`latticeGates.sky*`) and travels to the client in the view. The elevation band is never more than half of `steerPitch`, so a constellation you can see is one you can steer at.
- What is above the origin (docs/13) is drawn at its true direction from the traveller. In the source it goes by the codename "marker" (`LatticeSky.marker`, config `skyMarker*`), so it cannot leak through names.
- The server sends the client a small view (position, entry, aim, visible gates, sky numbers) whenever it changes, and every 2 seconds regardless. The client glides between views, so constellations don't step at 20 Hz. It draws only what the server says is visible.
- Gates in the night sky: once anyone has passed through a gate (entered or arrived), it joins the Overworld sky graph as an amber light, unless it has been sealed.
- Tour screenshots: research/m5-lattice-2026-12-14/.

## Build decisions, 2026-12-14 (M5 step 30, the Drifting Ender Eye; calls made by Claude)
- Thrown in the End, a Drifting Ender Eye flies like an Eye of Ender toward the nearest Lattice Gate that is not sealed, within 400,000 End blocks (`latticeGates.driftRange`). It never shatters. When its flight ends it goes back into the thrower's inventory if they are within 64 blocks; otherwise it is set down where it stopped, hanging in the air if only void lies below, so it is never lost to the void. A reloaded eye (logout mid-flight) still ends this way. It finds the gate from the seeded gate layout, so no chunk is loaded.
- Outside the End, or with no standing gate in reach, it hangs still: a short action-bar line, a soft chime, nothing spent.
- It is the vanilla eye entity carrying this item, so it looks and sounds like an Eye of Ender; the item art is an amber recolour of the ender eye (gates are amber).
- Stacks to 16, rare. Found: always one in the Eyrie Vault (with the Rift Gate), and a 1 in 5 extra roll in Domain End City vaults. The First's well (later) may also give one.

## Build decisions, 2026-12-14 (M5 step 31, the First and the well's exchange; calls made by Claude)
- Step 31 builds the First, the Void Well surface and the offerings. Villages, the Well Heart, refilling, the shriek, the bottling cloud and draining are step 32.
- The First (`endoverhaul:the_first`): a passive creature, 40 health, 3.4 blocks tall. Stand-in art is the Enderman frame, taller, slate dark with sculk-cyan eyes, until the model pass.
  - Stretch-phase: each stride is a slow 1-second reach and then the body following fast in 0.3 seconds (`first.reachTicks`, `first.followTicks`). The renderer lengthens the body forward through the reach and snaps it back. At rest it now and then slips a little out of phase.
  - It stands considering for long spells between short walks (`first.standTicks`, 240 average).
  - It never attacks a player. Hurt by one, it phases up to 16 blocks away. It is killable; a kill by a player drops a Sculk Catalyst 1 time in 10.
  - It never walks into an active domain, and one that finds itself inside phases out. These checks only read the domain record; a wandering First never creates one.
  - Its voice is the Enderman's at about half pitch (no new audio yet; the reversed-speech sound is for the audio pass).
  - Where it walks it leaves Sculk Vein, and sometimes turns End Stone to Sculk (4% of moving ticks, `first.trailChance`). Only End Stone converts, so a First led into a base marks the floor with veins at most. It respects mobGriefing.
- The Void Well block is the well's dark surface, half a block deep, unbreakable, and immune to the dragon and the Wither. An item a player threw that settles in it is the offering. Items from droppers, dispensers or anything else float back unanswered, so the exchange can't be automated.
- The exchange follows the docs/07 table (`first/Offerings`, pure). A well answers only with a First within 24 blocks (`first.offerRadius`); otherwise everything floats back. One item of a stack is taken at a time; the rest, and every gift, float back up and are never offered again by lying there.
  - The rarer answer has a 20% base chance (Bottle o' Enchanting: 25%), and there is a 5% chance of nothing.
  - Generosity shifts both: night in the Overworld adds 0.3 and the moon adds up to ±0.2 (full kind, new less so). Each point of generosity moves the rarer chance by 0.15 and halves the chance of nothing. Horns, music and draining join in step 32.
  - An Echo Shard makes the First nearby go still and mourn for 10 seconds; the shard comes back.
  - The "Lattice Gate locating item" is the Drifting Ender Eye.
  - Until the End Respawn Anchor exists (step 34), the Nether Star's rarer answer gives three First Liquid like its usual one.
  - Resin is not in 1.21.1, so its row waits for the port.
- New items: First Liquid (stacks to 16), Sealed First Liquid (stoppered; it will count as First Liquid in recipes) and the Architectural Fragment. The well answers with soul particles, a sculk sound and a nearby First speaking.
- Tour screenshots: research/m5-first-2026-12-14/.

## Build decisions, 2026-12-14 (M5 step 32, First villages, the Well Heart and First Liquid; calls made by Claude)
- A First village is a campsite: a 3×3 Void Well round its Well Heart in an end stone brick rim, three or four obsidian standing stones (some topped with crying obsidian), and sculk grown where the First have stood. It stands on dry Wastes land above the void-tear ocean, at least 256 End blocks outside every domain (`first.villageClearance`), clear of Lattice Gates and End Cities. Placement tries every 16 chunks; most tries find no land, so villages sit roughly every few thousand blocks.
- The First arrive when the Heart first ticks: 2 to 5 (`first.villageMin`/`villageMax`). The Heart knows its own First. After a shriek they all come back next morning. A First that dies, or is nowhere to be found once everything around the well is loaded, has left for good, and the village is that much smaller. The First can't be leashed, so they can't be led off to be replaced. A stranger claiming the well is sent away.
- The Well Heart is unmineable, explosion-proof, and immune to the dragon and the Wither. A thin cloud of dark haze and soul motes hangs around it.
- A glass bottle on the well (surface or heart) takes all of its First Liquid in one bottle; the surface shows dry until it refills one in-game day later (`first.wellRefillTicks`).
- A glass bottle waved through the cloud (within 5 blocks, `first.cloudRadius`) gathers slowly: one pass a second, a bottle after 8 passes (`first.cloudPasses`), and the well is left undisturbed. The cloud itself is thin: it holds at most 2 bottles (`first.cloudBottles`) and gathers one back every half day (`first.cloudRegenTicks`), shared by everyone, so First Liquid is never manufactured. A thin cloud leaves the bottle one pass short.
- Draining is remembered, forgetting one every 3 days (`first.drainMemoryTicks`). Each one remembered costs 0.15 generosity at the well. With 2 remembered the First drift toward a survival player near the well. Every drain that brings the memory to 4 or more costs the village one First for good.
- Striking the Heart, or a player hurting one of its First, makes the well shriek: a warden-like pulse with Darkness for 10 seconds, the attacker phased about 32 blocks away, no damage. The village's First vanish until the next Overworld morning. Creative players and machines never set it off; a creative player can remove a Heart, and its well runs dry and its First belong nowhere.
- Killing a First makes the village smaller for good.
- Not yet: goat horns and note blocks or jukeboxes at the well, the First colonising a former domain over days, converting to Aberrant Endermen (with resummon), degraded wells near domain borders (wells decayed to void tears), and First Liquid decaying inside a domain.
- Tour screenshots: research/m5-first-2026-12-14/ (first-village-*).

## Build decisions, 2026-12-14 (M5 step 33, the Potion of Spatial Anchoring; calls made by Claude)
- The brew follows docs/09: Awkward Potion + Stabilised Chorus Fruit → Shifting (Anchored); + Void Tears → Dimensional Phase (Anchored); + Dragon's Breath → Phase (Charged); + First Liquid (or Sealed First Liquid) → Spatial Anchoring. The intermediates do nothing when drunk. Splash and lingering come from vanilla's gunpowder and breath steps on the final potion. There is no extended tier.
- Spatial Anchoring shifts one dimension like Dimensional Phase (up, or down while sneaking) but keeps absolute X and Z: drunk 200,000 blocks out in the End, you arrive 200,000 out in the Overworld. Arrival uses the same safe-surface rules as Phase. Only your own potion moves you.
- Stabilised Chorus Fruit, until its own plant arrives with the biome layer (step 36): a chorus plant or flower broken inside a living domain, or inside a placed Dragon Heart's mini-domain, drops Stabilised Chorus Fruit in place of chorus fruit. Eaten, it takes you to the furthest safe spot straight ahead within 8 blocks (`first.stabilisedChorusReach`), never at random. It must be a spot you can see: it never passes through a wall, so it can't open a sealed vault. It avoids fire, portals, webs, berry bushes, wither roses, powder snow, liquids, magma and campfires. Protection mods can cancel it like vanilla chorus.
- Brew the Anchoring chain as drinkable potions. A splash Phase (Anchored) with Dragon's Breath becomes vanilla's lingering potion, as breath always does to a splash potion.

## Build decisions, 2026-12-14 (M5 step 34, the End Respawn Anchor; calls made by Claude)
- The Creaking Heart isn't in 1.21.1, so the craft takes a Recovery Compass in the centre (it literally remembers where you died), with four Echo Shards and four Crying Obsidian at the corners. That is twelve Echo Shards in all: a price meant to be felt.
- Void Motes aren't built yet, so the low-efficiency fuel is First Liquid, bottled from a well's cloud: four bottles make one charge (`anchor.liquidPerCharge`), and the bottles come back. A sculk block is one charge. Raw XP is a sneaking use with both hands empty: 100 points a charge (`anchor.xpPerCharge`), counted from level and progress. It holds 4 charges (`anchor.maxCharges`).
- It is a respawn point in any dimension and never explodes. Respawning there costs nothing, and an uncharged anchor is still a place to wake. The charges pay only for a death: die with it charged as your spawn and everything you carried appears on top of it, kept from despawning, and every charge is spent. XP is not returned. Under keepInventory nothing is spent. Anyone's death can use a charged anchor that is their spawn, so a shared anchor drains on the first death.
- The drop handler runs at LOW priority, so a grave mod that cancels the drops wins. Items that other mods add later, at LOWEST, stay where the player fell.
- Where it's found: 35% of First villages have one, uncharged, between the first two standing stones (`anchor.villageChance`). Decaying city vaults give one 8% of the time. A Nether Star offering's rare answer is now an anchor rather than three First Liquid. A diamond pickaxe mines it, and a mined anchor drops uncharged.
- The art reuses vanilla's respawn anchor models for now.

## Build decisions, 2026-12-14 (M5 step 35a, Dead Lattice pockets; calls made by Claude)
- Step 35 ships in two parts. 35a is the player-made pockets; 35b is the Ancient City side frames and the fixed cold rooms.
- A Rift Gate pair tuned with an Echo Shard no longer joins its two halves directly. A pearl at either half (in the End) takes you into the pair's own room in `endoverhaul:dead_lattice`, just inside that side's door. Each door leads out to its own side's half; if that half is gone, to the other half; then to where you came in; and last to world spawn. The room joins the two halves and holds whatever you leave in it.
- The room is cold First architecture: a deepslate-brick hall 9 by 17 inside, two reinforced-deepslate doorways, two hanging soul lanterns, and a little sculk that never spreads. A reinforced shell closes it in, so nobody digs or walks out into the void.
- Rooms are laid out on a grid 256 wide in the Dead Lattice dimension, `deadLattice.pocketSpacing` apart (1024 by default). A world keeps the spacing it had when its first pocket was made, so a config change never moves rooms. A room past the world border is refused.
- No mob is carried into a pocket. A world-generated lattice link can't be tuned to one. A pair re-made with the Tuning Fork keeps the struck half's room (or else the other half's) and its tuning.
- Phase and Spatial Anchoring in a pocket shift from where you came in: shifting down lands in the Overworld under that spot, and shifting up fizzles. That is the End-tier rule.
- The sky is the Lattice's black void with no constellations and no Eye, and there's no music. A faint, low shrieker tone plays on arrival as the "single cold tone".

## Build decisions, 2026-12-14 (M5 step 35b, Ancient City frames and city rooms; calls made by Claude)
- Every Ancient City generated with the mod gets the First's small frame. It stands in the side bay of the lower hall, behind and below vanilla's great frame, against the bay's back wall: a one-by-two cold doorway in reinforced deepslate. It is placed only on cells that are empty in all three city-centre templates, so vanilla's frame and the bay's redstone lamp post are untouched. Cities generated before the mod was added have no frame.
- Each city's frame leads to that city's own cold room, one of three designs. A room has a single door back to the city, a mural on the far wall (the First leaving by the frame, a dragon over the island, or one kneeling at a well), columns and a chest. The chest has a 12% chance of a Potion of Dimensional Phase and a 30% chance of its parts (chorus fruit, a Void Tears bottle or nether wart), plus sculk, candles and bones, and rarely an Echo Shard.
- A pocket is End-tier. Phase down measures from the End position above where you came in, so from a city room you land in the Overworld right above the city. Spatial Anchoring keeps the End-tier X and Z, so from a city room it lands eight times farther out. That follows from its rule, and is left as is.
- Shots: research/m5-dead-lattice-2026-12-14/.

## Build decisions, 2026-12-14 (M6 step 36a, the biome layer; calls made by Claude)
- Step 36 ships in slices. 36a is the biome layer; the creatures (Drifter first, then Grazers, Wyrms and Endermites), Domain Coral and the Stabilised Chorus plant follow.
- The End's biome source is now `endoverhaul:cluster_biomes`, which picks a biome by distance from the nearest domain edge (the least of distance minus radius over the neighbouring clusters, since domains differ in size):
  - Chorus Grove: inside a domain.
  - First Margin: within `biomes.marginWidth` (60 Overworld blocks, 480 in the End) either side of the edge.
  - End Wastes: from there out.
  - Void Kelp Forest: past `biomes.deepWastes` (600 Overworld blocks past the edge).
- What each biome looks like:
  - Grove: dense chorus, and the fog closes to `biomes.groveFogDistance` (48 blocks) for reduced visibility.
  - Margin: vanilla's sparse chorus.
  - Wastes: nothing grows.
  - Kelp forest: strands of Void Tendril (a new hanging block; shears collect it) hang under the islands.
  - Fog colour runs from warm purple in the Grove to cold grey-blue in the Wastes and deep teal in the Kelp Forest.
- Existing structures keep spawning: all four biomes are in `#minecraft:is_end` and `#minecraft:has_structure/end_city`, and the three outer ones are in `#c:is_outer_end_island`, for other End mods. End cities can now appear in any of the four.
- The biome layer is fixed per world: changing either distance after a world exists leaves seams.
- Shots: research/m6-biomes-2026-12-14/.

## 2026-12-14: review sweep 4 (M5) fixes

- **Overworld arrivals land on the canopy.** Phase and Spatial Anchoring now read `MOTION_BLOCKING` (leaves count), so a forest arrival stands on the treetops, never inside a trunk. Smoke seed 31337 (forest at 200,000/200,000) joins the CI list.
- **City cold rooms hold a Cracked Vault, not a chest** (docs/18, no GUI). Same `chests/dead_lattice_room` loot, once per player.
- **Relay shrines need dry ground,** through the same `ground` rule villages use (the void-tear ocean counts as void).
- **Pocket arrivals are cleared on entry:** blocks left in the two arrival cells drop as items rather than suffocate the next traveller.
- **The First's sculk needs open ground:** End Stone becomes Sculk only with nothing above it (a heightmap check, since the End has no sky light). Roofed floors, End Stone bases included, get veins at most, which is what the step 31 entry promised.
- **Accepted as is:** XP bottles into the well (a cleric's bottle is about 3 emeralds, so a First Liquid costs about 12: a fair renewable trade, and the cloud stays capped); a reloaded Drifting Eye drifts the wrong way but still lands and returns; a hand-rearranged ender chest can confuse the personal Relay's order (rare, and nothing is lost); a stranded First dropped by a census (low risk at default radii). Revisit if playtests show them.
- **Not carried into existing worlds:** city rooms built before this fix keep their chest (existing worlds are out of scope).

## 2026-12-14: step 36b, the Void Drifter

- **Movement is its own, not fluid physics.** A Drifter finds the tear surface in its column and holds a draft under it (large 0.35, small 1.2), so a rider's feet stay dry. It drifts forward slowly and turns every few seconds, and turns back before it would leave the tears. Out of the tears it falls and dries out after 15 s, like a stranded fish.
- **Riding needs no saddle.** An empty hand mounts a large one; Chorus Fruit on a Stick (fishing rod + chorus fruit, the carrot-on-a-stick recipe) steers and urges it on, costing 1 durability of 100 per use, as the Warped Fungus one does. A rider without the stick just drifts along.
- **The tears let a Drifter's rider be.** VoidTearsBlock skips a Drifter and any player whose root vehicle is one; any other mount still carries riders home. Dismounting over the tears drops you in, and home you go.
- **Ethereal:** wild Drifters are not saved with their chunk and despawn far away. One that was ridden, fed, bred, bucketed, named or leashed is kept.
- **Buckets:** the Bucket of Void Tears is new (fill from any tears source, places anywhere; outside the End the tears do nothing). Used on a small Drifter, it becomes a Bucket of Void Drifter. Large ones can't be bucketed.
- **Breeding:** Chorus Fruit; a pair of the same size makes a baby of that size. Drifters close on each other by themselves, since pathfinding doesn't work in the tears.
- **Spawning** is a per-player spawner, not biome spawn lists: every 40 ticks, up to 6 within 48 blocks (12 in the Void Kelp Forest), 40% large, only in loaded chunks on open tears at least 2 deep. All of it is config (`drifters.*`).
- **Deferred:** the frog eating a small Drifter for a Void Froglight (needs the block); natural lanes between islands (they wander for now). Stand-in art is the salmon model, translucent, ×3 for the large kind.
- **Review fixes (36b):** small Drifters now get their small hitbox from the start, and again on load. The tears spare a rider only when the root mount is a grown large Drifter, so a pig riding one counts but a rider on a small one doesn't. Spawns go through NeoForge's spawn hooks, only into entity-ticking chunks, with the Kelp Forest cap taken from the spawn spot. A bucket keeps a baby's age, the tears make bucket sounds, and kept Drifters take the current speed config. Chorus Fruit on a large Drifter that can't breed now mounts it.

## 2026-12-14: step 36d, Endermites (ahead of Grazers and Wyrms, which need models)

- **Where they come from:** the residue of travel. A Rift Gate crossing leaves one at the half you left 4% of the time, plus 6% per crack stage of that half (up to 22% at stage 3), so a cluster of mites at a gate means it is degrading. A Phase or Spatial Anchoring jump leaves one where the drinker stood 10% of the time. They need doMobSpawning, and go through NeoForge's spawn hooks.
- **Pearls draw them:** a mite goes after the nearest thrown Ender Pearl within 16 blocks and keeps on to where it came down for three seconds, even breaking off a chase for it, so mites can be herded. A player within 4 blocks that it's already targeting comes first.
- **The drop:** an Eye of Ender at 2%, 4/5/6% with Looting I/II/III, from a player kill only (as vanilla rare drops are), so a mob grinder can't make Eyes without a player. It is set in the vanilla loot table `entities/endermite`, which a data pack can change.
- **Residue mites are kept** past vanilla's two-minute lifespan, so they can gather at a gate that keeps degrading.
- **Deferred:** spawning beside void-tear pools (the habitat line), and mites that walk to a degrading gate from elsewhere: crossings leave them at the gate itself, which gives the same warning.

## 2026-12-14: the Threshold Keeper's final model (GeckoLib)

- **GeckoLib 4.9.6** (NeoForge 1.21.1, from its Cloudsmith maven) is now a required dependency; the Grazer and later creatures use it too.
- **Animation states:** a base controller holds the first frame of `emerge` while dormant (a one-frame `dormant` animation added to the file). That frame is the modeller's: the Keeper sunk into the hall floor. So a dormant Keeper is hidden until a player comes close or strikes where it waits, and then it rises. It then then loops `idle` or `walk`, and plays `death` (held) when it dies. The body stays 4 s for it rather than vanilla's 1 s, and the sideways tip is off. Triggered one-shots run on an action controller: `emerge` on waking, `chain_pull` on the pull, `sweep` at each sweep's wind-up (twice when Unbound), `vulnerable` when the Eye opens, and `hurt` on a hit (never over a telegraph or the opening). A kill stops any one-shot so the fall shows. Plain melee hits have no arm swing now (the golem renderer animated those), and the Slam and the Glare have no animation of their own yet and keep their particle telegraphs.
- The phase is synced to clients (dormant pose). The old iron-golem stand-in renderer is gone.
- Also fixed: the End Respawn Anchor's blockstate used `charge` (the property is `charges`), so it showed the missing model.

## 2026-12-14: step 36c, the Breath Grazer (final model v5, GeckoLib)

- **Feeding is net-positive breath.** A Grazer drifts to the nearest breath cloud within 32 blocks and hovers in it. Feeding there in an active domain or a Heart's zone, it breathes out a new cloud every 60 s (`Breath.settle`, allowed up to twice the usual cap). So a herd grows the breath around it, and the clouds stay bounded.
- **The bottle:** a glass bottle on a Grazer gives one Dragon's Breath and doesn't kill it. It then needs 2 minutes to fill again, and a Grazer outside a living domain or a Heart's zone gives nothing. The bestiary's "concentrated breath, worth several bottles" is the drop instead: 2 to 3 Dragon's Breath, plus up to 1 with Looting. There is no new item.
- **Breeding** uses Dragon's Breath, and the bottle comes back. **Lead:** as any animal.
- **Density reads domain age:** a per-player spawner in an active domain allows 2 Grazers, plus 1 per two days the domain has stood, up to 8 within 48 blocks. Herds are 1 to 3, spawned 3 to 7 blocks over land, never over the tear ocean and never in the Roost. A domain that has stood since the world began counts its age from then; a resummoned one counts from the resummon, so it starts sparse. Outside domains they don't spawn. The existing Destabilised fate (`breath_grazer=6000:die`) handles a dead domain.
- **They keep to the land:** they wander only to spots 2 to 6 blocks over dry land in a living domain or a Heart's zone, and never while feeding. They don't drift over the void or into the tear ocean. Feeding resets when a Grazer leaves its cloud. Killing Grazers yields more breath than bottling them, but a domain holds few, and a kill ends that Grazer's output.
- **Ethereal** as the Drifter: kept only once bottled, fed, bred, leashed or named.
- **Animations:** death (held, 3 s), flee (100 ticks after a hit, or while panicking), feed (in a nourishing cloud), drift (moving), rest_drift (leashed and still), idle. One-shots: startled on the first hit and hurt after that; a random pop_left, pop_right or pop_top when bottled; idle_peek now and then at rest. turn_left and turn_right are unused for now.

## 2026-12-14: step 36e, Wyrms and Wyrm-shadow phantoms
- Wyrm: a passive, wingless flyer that drifts 10 to 24 blocks above land (config), toward the nearest breath cloud when fed. It never drifts out over the void or the tear ocean. When a player in survival comes within 2.5 blocks of its side, it lets out a harmless burst of breath that pushes them off, then moves away and up (but never out over the void). The burst has a 5 s cooldown.
- Shed scales are plain Phantom Membrane: one every 5 to 10 minutes while the Wyrm is fed (in an active domain or a Heart's zone). The timer pauses while it is starving. A kill by a player drops 1 to 2 membrane plus Looting. A death without a player drops nothing, so the renewable path is to keep them alive.
- Spawning works like the Grazers' (density grows with the domain's age), but sparser: base cap 1, plus 0.25 a day, at most 4 within 64 blocks. Wyrms come alone or in pairs, never in the Roost (the dragon's ground, the same rule as Grazers).
- Fate FALL: a Wyrm in a dead domain falls once its grace ends, with gravity on and its AI off. It dies where it lands, scattering 1 to 2 last scales. After 10 s of void it dies with nothing.
- Wyrm-shadow phantoms: vanilla Phantoms, tagged, with half the health and bite, and 0.75 scale (the smaller hitbox). They appear only near fed Wyrms (a 25% chance every 30 s per player, at most 2 within 48 blocks), never within 32 blocks of a tamed cat, and never on Peaceful. Each membrane a shadow would drop is kept with 50% chance.
- Deferred art: the Wyrm is a code stand-in (a horned head and six tapering segments in a serpentine wave, about 3 blocks long, research/m6-wyrm-2026-12-14/). The shadows keep the vanilla phantom texture until the art pass, which gives them a darker, translucent one.

## 2026-12-14: step 36f, Domain Coral
- Living Domain Coral (light 5) grows on End Stone only. In a fed spot (an active domain or a Heart's zone) it spreads by random tick (4%, four times as fast within 8 blocks of a breath cloud) and stops where 8 coral already grow within 3 blocks, so it forms patches, not carpets. Light stays low so the End's monster spawning isn't choked.
- A bottle of dragon's breath cultivates one new coral (the bottle comes back). A Phantom Membrane makes three surge. Coral that isn't fed takes neither.
- Bleaching: in a dead domain, coral bleaches 2 days after the clear at the Eyrie, and up to a further 5 minutes toward the edge (outward). Coral anywhere unfed (Wastes, another dimension) bleaches at once. Bleached coral in a fed spot slowly wakes (1% per random tick, four times as fast by breath): the regrowth after a resummon.
- Drops: living coral gives 1 to 2 Coral Dust (Silk Touch gives the coral itself). Bleached coral drops itself (decorative). 4 coral craft a glowing Domain Coral Block (light 12).
- Coral Dust: a triple-charged Ascent plus Dust gives the longest Ascent (4x, never below the triple charge). The spec's "breath linger on splash potions" is deferred.
- World gen: one patch of up to 6 per chunk, with a 50% chance at the Eyrie falling to 4% at the domain edge (the same per-chunk roll as Chain Posts), every coral inside the domain.
- Deferred art: generated stand-in textures.

## 2026-12-14: step 36g, the Stabilised Chorus plant
- The stand-in is gone: ordinary chorus now always drops ordinary fruit. Stabilised Chorus Fruit comes from the Stabilised Chorus Plant, whose stems drop 0 to 1 fruit, as vanilla chorus does.
- Growth rule: a flower in a fed spot (an active domain or a Heart's zone) grows one fixed candelabra. That is a trunk of 4 stems from End Stone, then a crown that puts out 4 arms at once (each goes out 1 block, then up 2 to a ripe flower), or none if anything is in the way. In that case it ripens where it stands and keeps its symmetry. A flower set anywhere but a straight trunk from End Stone ripens at once, so replanting on an arm can't multiply crowns. Each growth step has a 50% chance per random tick.
- The stability is the place's: a stabilised flower planted on End Stone outside a domain turns into an ordinary chorus flower, while one on its own stem waits. An ordinary chorus flower rooted in End Stone becomes stabilised when it grows inside a domain, and that is how a player starts a crop.
- The flower drops only when an entity breaks it (vanilla's rule), so cutting the root doesn't shower flowers.
- World gen: one grown plant per chunk, with a 15% chance at the Eyrie falling to 2% at the domain edge, on End Stone with room to stand. Textures are recoloured vanilla chorus (stand-in art).
- Deferred: the stabilised flower fires no CropGrowEvent of its own.

## 2026-12-14: step 37a, the End Brewer
- A living brewing stand (stand-in model: a glass bulb on three legs, with its liquid in the potion's colour). Feed it one ingredient and it brews at once with no base. The ingredient is mixed into an Awkward Potion, or failing that a Water Bottle (Fermented Spider Eye gives Weakness). Awkward, Mundane and Thick don't count as brews. Modded brewing mixes work.
- A brew takes 20 s (`brewer.brewTicks`). It keeps still and fizzes in the potion's effect colour, which is its living demonstration; it does not apply the effects to itself. It then holds 3 clumps, and an empty hand takes them one at a time.
- Potion Clump: eaten (16 ticks), it works as the potion. A clump plus a glass bottle in a crafting grid gives a Bottled Clump, whose lasting effects last 1.5x as long (`brewer.bottleFactor`). This is the spec's "glass bottle on a clump" without a new GUI. A brewing stand makes the Bottled Clump splash (gunpowder) or lingering (dragon's breath).
- Kept like a pet: saved, never despawns, and out of the spawn cap. It takes a lead (vanilla rules).
- ~~Habitat: each First village's Well Heart places 1 Brewer by the well once (`brewer.villageBrewers`)...~~ Superseded 2026-12-15: Brewers left the villages for the End Cities (see "the Brewer moves to the cities" below). The reason it may outclass a brewing stand still holds: cities are as far out as villages and harder to reach.
- Drops: Brewer Residue (1 to 2). Residue plus a glass bottle gives an Awkward Potion, the minor crafting component.
- Deferred: llama-style caravan lead-links, the JADE hover (current potion and mL), the final model.

## 2026-12-14: balance calls (the coordinator, on Rowen's word "you decide")
- Village Ender Relays keep giving ender chest storage from the start. It is only vanilla ender chest access, so there's nothing to gate.
- Bottle o' Enchanting offerings get a per-well rest. Once a well answers a bottle with First Liquid, it refuses Bottles o' Enchanting for 24000 ticks of game time (`first.bottleCooldownTicks`; 0 turns it off). That is about 20 minutes of the server running; sleeping and `/time` don't shorten it. A refused bottle floats back unspent, and other offerings are still answered. XP farms can't turn into a First Liquid farm, while each village still gives about one First Liquid a day this way (roughly 4 to 5 bottles' worth). The rest is stored on the Well Heart, as the time of the last answer, so a config change applies at once.

## 2026-12-14: step 37b, the Ender Bundle
- A carried Relay on its owner's personal pool, the vanilla ender chest inventory, in the same deposit order as personal Relays (they share it). Crouch + use puts the other hand's stack in; use takes the latest out, into the other hand if it is empty, else the pack. No screen, and never a domain's communal pool, wherever it is used.
- Limited capacity: it starts a new stack only while the ender chest holds fewer than 18 stacks (`relay.bundleStacks`), so the last slots stay for Relays and the chest itself. Topping up the latest stack and taking out always work. 10-tick cooldown between uses (`relay.bundleCooldownTicks`).
- Recipe: string, architectural fragment, string / rabbit hide, Echo Shard, rabbit hide / three rabbit hide. That is the vanilla Bundle's materials rather than a Bundle, because the Bundle is feature-flagged in 1.21.1. The Echo Shard gates it behind an Ancient City.
- Machines' fake players can't use it (their ender chests are never saved). A crouched click on a Relay with the bundle in hand is the bundle's own deposit, so the bundle never goes into the Relay.
- Best held in the main hand: with it in the off-hand, vanilla tries the main hand's item first (tooltip says so). Texture: a recoloured vanilla bundle (stand-in art).

## 2026-12-14: step 37c, the Crystal Shelf (the one gravity biome)
- Where: the outer Wastes, a band from 400 to 600 Overworld blocks past a domain's edge (`biomes.crystalShelf`; at or past `deepWastes` turns it off), between End Wastes and the Void Kelp Forest. It follows the same distance rule as the other biomes, so it is a ring, never noise. Old worlds that add this version get a seam there; existing worlds are out of scope.
- Look: leaning spires of Shelf Crystal (stand-in: recoloured amethyst) on island End Stone, up to 3 a chunk (`shelf.spiresPerChunk`), each checked against the biome so the edge follows the biome, not the chunk.
- Gravity is a bounded field, never a biome rule: 10% of spire chunks crown their tallest spire with a Drift Crystal (`shelf.driftChance`). Within 12 blocks of it (`shelf.fieldRadius`) living things get a quarter of normal gravity (`shelf.fieldGravity`, at least 0.05 so nothing floats away) and take no fall damage while drifting. The field is the crystal's point of interest, saved with its chunk, so it is "saved with the island group". Checked every 10 ticks, and every tick for anything falling fast toward one.
- Only a grown crystal holds a field. Mined and placed again, it is a lamp, so players can't carry low-gravity pads around. Fields work only in the End and never inside a domain.
- Cost: the POI scan runs only for entities within a few blocks of the Shelf band (pure lattice maths first).
- Deferred: riders don't get the field (vanilla fires no tick event for passengers); items and projectiles keep normal gravity; the Inverted Shelf; final crystal art.

## 2026-12-14: review sweep 5 fixes (research/review-sweep-5-2026-12-14.md)
- Residue Endermites are kept (persistent), so travel leaves none where 4 or more are already within 16 blocks (`endermites.localCap`). A busy home gate no longer piles up mites.
- Grazers refuse to breed with 16 or more within 48 blocks (`grazers.breedCap`), so a herd fed by a placed Heart can't grow without end.
- A Wyrm's burst pushes a player only when they stand, aren't sneaking, and there's ground where the push lands. Someone bridging, pillaring, gliding or at an island's edge isn't pushed at all (a mid-air push would also replace their own momentum); the breath and the Wyrm's retreat still happen.
- Grazers spawn by their own rule, as Drifters do (no light or grass rule), now that the spawn-position check is asked.
- Spawners: the Drifter spawner honours a cancelled finalize; the Grazer, Wyrm and shadow spawners now ask NeoForge's spawn-position check, so other mods can veto them.
- Left as noted: ClusterBiomeSource gives all Wastes without a running server (only matters to tools that read the biome source offline). The sweep-2 FIGHTS/SNAPS cleanup and the TODO in Destabilisation stay open.

## 2026-12-14: step 37d, sound pass 1 (docs/16)
- The mod now has its own sound events (registry/ModSounds, assets/endoverhaul/sounds.json), each a re-pitched vanilla sound with its own subtitle. Original recordings and music wait for an audio contributor; nothing here needs new audio files.
- Zone beds, through the biomes' own ambient and additions sounds (so they need no code and fade as vanilla's do): Chorus Grove has a low wind loop (Soul Sand Valley's, pitched down) with far wingbeats and a chain creak now and then; the First Margin keeps only the occasional wingbeat; the End Wastes are near silent, with a rare far call (an Enderman's voice, low); the Crystal Shelf rings with low amethyst; the Void Kelp Forest has void tears lapping. All quiet: "the End should make players turn their volume up".
- Signature sounds now with their own subtitles: chains dragging a flier down (grounding), Rift Gate pull, arrival thrum, cracking and unchaining, the well swallowing an offering and an offering surfacing, the Well Heart's pulse.
- Volumes and chances live in the sound and biome JSON (resource and data packs can change them), not in the mod config: they are mixing, not balance.
- Known limit: the Grove bed is per biome, so it doesn't yet thin as a cleared domain dies (docs/16 "cleared domain"). That needs a client-side ambience driven by the domain state; deferred. (Done in 37l.)

## 2026-12-14: step 37e, server presets (docs/14)
- One switch, `presets.serverPreset`: PRIVATE (default) or PUBLIC. Each setting it covers is PRESET by default and can be forced YES or NO by hand: `latticeGates.destructible`, `rift.recallFromOtherPlayers`, `relay.communal` (both were plain booleans before; an old `true` or `false` is reset to PRESET when the config loads, so a server that had set either to false must set NO again: existing worlds and configs are out of scope), and `dragon.heartRemoval` (PRESET, ANYONE, KILLER_ONLY).
- Public: a Lattice Gate's frame blocks that hold the portal (crying obsidian touching it; the corners don't hold it and aren't guarded) can't be broken by survival players, explosions or griefing mobs, so nobody seals a shared entry. Creative players are never stopped.
- Public: only the Heart's holder may lift it off a perch pedestal. The holder is the player who struck the dragon's killing blow (kept by the dragon through its 10 s death; a machine's fake player never counts), or, once someone sets a Heart on the pedestal to resummon, that player until the next kill. With no holder (the dragon died some other way), anyone may take it. Elsewhere, a placed Heart is ordinary. Mining a guarded block shows the refusal at once.
- Not covered by the guard: mod machines that remove blocks without a player break event.

## 2026-12-14: step 37f, compatibility pass 1 (docs/14)
- Jade: an optional plugin (compat/JadeCompat, found by Jade's annotation; Jade is compileOnly and an optional dependency in mods.toml). Hovering shows the End Brewer's potion with its brewing progress or clumps left, whether a Breath Grazer is fed and when its breath is ready to bottle, and whether a Drift Crystal holds a field. Pickaxe requirements on blocks already show through the vanilla mineable tags.
- Jade is not in the dev runs: it pings every joining player, and game-test mock players have no mod channels, so every test with a mock player would fail. The plugin was checked to load with Jade 15.11.0 by adding Jade to the game-test run once by hand. Brewing progress is worked out on the server (clients don't get STARTUP config), and nothing misleading shows before the server answers.
- Elytra from other mods: Chain Posts ground anything that uses vanilla fall-flying, so modded wings are grounded the same way. Decaying End Cities keep their ships' elytra frames. (Corrected in sweep 6: city chests are the mod's vaults, so loot other mods add to vanilla End City treasure needed a bridge; see below.)

## 2026-12-14: step 37g, Void Motes (bestiary sphere 1)
- Void Motes are tiny full-bright lights (entity `endoverhaul:void_mote`, a billboard with no model) that drift slowly within 6 blocks of where they appeared (`motes.roam`), ignore players, can't be hurt and fade after 5 minutes (`motes.lifetime`) unless bottled. A glass bottle catches one.
- They gather only by Void Wells, for now the wells of First villages: every 3 seconds (`motes.spawnInterval`) each player in the End may add one near the nearest well within 48 blocks (`motes.spawnRange`), up to 8 within 32 blocks of it (`motes.cap`). The well block is a point of interest, so finding it is cheap. Motes by Dead Lattice entrances and Dimensional Tears wait for those places to hold a well or a First presence.
- Bottled Void Mote, used: the mote is set free. Within 16 blocks of a Void Well, the First there become more receptive for 2 minutes (`motes.receptiveTicks`): offerings get +0.25 generosity (`motes.releaseGenerosity`), the same scale as a Peeled-free well's other bonuses.
- Crouch-used, it is shaken: a trail of light only its holder sees leans toward the nearest Void Well within 256 blocks (`motes.senseRange`); with none in range, "The mote lies still". This is the bestiary's "orients toward the nearest First Liquid source": the well is that source. It is a compass that works only near First territory, as the design wants.
- Fuel: four Bottled Void Motes make one End Respawn Anchor charge, as four First Liquid did (First Liquid was the stand-in and still works). Sculk gives a charge per block, so motes stay "low efficiency".
- Deferred: The Hollow's stabilisation window (no Hollow yet); final mote and bottle art.
- After review: a released mote can't be caught again (saved), so one bottle can't be reused to keep a well receptive; the bottle you release from comes back even when it was your last; a shake searches loaded chunks only (no disk reads on the server thread); motes never spawn or drift into solid blocks and can't be leashed. Release range (16), cap radius (32) and shake cooldown (1 s) are config (`motes.releaseRange`, `motes.capRadius`, `motes.shakeCooldown`).

## 2026-12-14: step 37h, The Hollow (bestiary sphere 1)
- A Hollow (entity `endoverhaul:hollow`) is a First that lost its well. Stand-in art: the First's frame, see-through, more so as it fades, swaying and slack unless steadied. It floats, drifts one way through the Wastes (`hollow.driftSpeed`, turning only when it bumps into something) and ignores everything.
- Rare: every minute (`hollow.spawnInterval`) each player in the End has a 5% chance (`hollow.spawnChance`) that one appears 32 to 64 blocks away, only in the End Wastes biome, at least 96 blocks from any Void Well (`hollow.wellDistance`) and with no other Hollow within 128. It arrives part-faded. "Rare enough to feel significant, common enough to be findable": roughly one every 20 minutes spent in the Wastes; tune in playtests.
- It fades over 10 minutes (`hollow.fadeTicks`). When it is gone, a player within 32 blocks (`hollow.witnessRange`) is left an Echo Shard: the Recovery Compass's First origin. Killing one gives nothing, no drops and no experience.
- A Bottled Void Mote set free within 16 blocks steadies it for a minute (`hollow.steadyTicks`): it fades back slowly and drifts after the player who freed the mote (`hollow.followSpeed`). Within 4 blocks of a Void Well (`hollow.restoreRange`) while steadied, it becomes a First that keeps to that well, and stays. More motes renew the window, so a long walk needs several.
- Deferred: final Hollow art and its own sounds.
- After review: a dying or NoAI Hollow neither fades nor restores (no shard from a kill); a steadied or led Hollow never despawns; the witness must be alive and see it; a restored First is set down beside the well, and other mods may veto the change (NeoForge conversion events). Steady range is its own setting (`hollow.steadyRange`). Known limit: the 96-block well rule sees only wells in loaded chunks.

## 2026-12-14: step 37i, The Peeled (bestiary sphere 2)
- The Peeled (entity `endoverhaul:peeled`) is an Enderman with its stare-hunting, block-taking and Endermite-hunting taken out: it wanders alone and fights as an Enderman only when struck. Stand-in art: the Enderman model, a little shorter, washed-out grey, with a brief stretch-phase glimpse now and then.
- Habitat: on ground in the End Wastes biome only, outside every domain, at least 128 blocks from any Void Well (`peeled.wellDistance`, loaded chunks only) and with no other Peeled within 96 (`peeled.aloneRadius`). Every minute each player in the End has an 8% roll (`peeled.spawnChance`) for one 24 to 48 blocks away.
- Unlike an Enderman, it can be leashed while it isn't fighting. "Needs leash-through-portal behaviour to be practical": it doesn't, since villages and the Peeled share the End's Wastes, so it is led on foot or by Drifter.
- Led within 3 blocks of a village's Void Well (`peeled.wellRange`; a well with a Heart), it steps in: the First turn to watch, it is gone, and the well is supercharged. For 5 minutes (`peeled.superchargeTicks`), its next 6 bottles of First Liquid (`peeled.overflowBottles`) leave it full and don't count as drainings, and it ignores its Bottle o' Enchanting cooldown. "Excess First Liquid for a short window", bounded so one Peeled isn't an endless supply. It is the only renewable supercharge.
- Drops when killed by a player: 10 experience (an Enderman gives 5); a Sculk Sensor at 50%; an Echo Shard at 5% (Looting raises both).
- Deferred: the "unique drop" alternative to a supercharge; final art and its own sounds.
- After review: the Peeled no longer teleports at all (projectiles hit it; a leashed one stays leashed), never despawns on a lead or in Peaceful, and steps only into a well whose village still has First. A supercharge fills an empty well at once, and an answered Bottle o' Enchanting comes out of the overflow, so a window is bounded. A second Peeled at a supercharged well resets it rather than stacking. Endermen calm logic ignores the Peeled.

## 2026-12-14: step 37j, Aberrant Endermen (bestiary sphere 2)
- An Aberrant Enderman (entity `endoverhaul:aberrant_enderman`) is an Enderman in every way, drops included, but its skin: seamed with the First's teal so other players can tell the story. It never spawns naturally.
- How a First becomes one: when a dragon is resummoned, every loaded First standing in the reborn domain converts at once (docs/05, docs/07: the colonists). Also, a First that finds itself in an active domain tries to phase out (32 spots, up to 96 blocks away); one with nowhere to phase to, as deep inside a domain, for three checks in a row (`first.caughtChecks`, about 15 s) is closed over and converts. Its village loses that member and the census doesn't replace it. Aberrants never despawn (except as Endermen do in Peaceful): the story stays where it happened.
- The First's only hostility: on first seeing an Aberrant (in sight, not through walls) they stand in silence for 5 s (`first.aberrantMournTicks`), then hunt it with every First within 16 blocks (8 damage a strike; one First alone loses to an Aberrant, two win). They never follow it into an active domain, and ignore every other Enderman. The resummon conversion touches only the reborn cluster's domain.
- Deferred: the First colonising a dead domain over days (so today the resummon conversion only finds First that players brought in), and wells at a domain edge losing their First.

## 2026-12-14: review sweep 6 fixes (research/review-sweep-6-2026-12-14.md)
- Loot other mods add to vanilla's End City treasure (pools injected on load, or global loot modifiers) now reaches the city vaults: a loot modifier on `endoverhaul:vault/end_city` and `vault/decaying_city` rolls the vanilla table once per opening and keeps only items that aren't vanilla's own, so vanilla loot isn't doubled. Items another mod adds to every chest aren't doubled either (anything the vault roll already gave is skipped). Known trade: modded loot made of vanilla items (an enchanted book with another mod's enchantment) is filtered out with vanilla's own.
- Drift fields skip their attribute lookup outside the End (a modifier carried out of it is still cleared within a second).
- Local smoke runs delete the mod's STARTUP config first, as CI starts without one.
- Kept as designed: the End Brewer outclasses a brewing stand for lasting potions (one ingredient, three doses, no fuel or bottles). It is the First's gift and lives only in villages far out in the End; revisit in playtests if it makes brewing stands pointless.
- Still open: the FIGHTS/SNAPS cleanup and the TODO in Destabilisation.

## 2026-12-14: step 37k, Dimensional Tears (placed features)
- A Dimensional Tear (block `endoverhaul:dimensional_tear`) is a three-block vertical slash standing a block over the surface: dark core, violet rim, faint light, drifting particles. It has no body, can't be mined, pushed or blown up, drops nothing and has no item.
- World gen: a 0.4% chance per chunk (`tears.chunkChance`) in the End Wastes and the Void Kelp Forest (over the void-tear pools), so roughly one every 250 blocks. First villages are a few hundred blocks apart across the Wastes, so a tear reliably means one within ~2,000 blocks without the feature having to look for one (world gen stays cheap and thread safe).
- Walking through one shifts a player up to 2 blocks along its face (`tears.skipBlocks`), and 8 ticks later (`tears.correctTicks`) they are put right, both only if there is room.
- Void Motes gather at tears as at Void Wells (the tear is a point of interest), and a shaken bottle still points to wells only.
- Deferred: "the First are drawn to them" (their strolls ignore tears for now); tears beside Lattice Gate portals; a portal frame built round a tear becoming a fixed Dead Lattice pocket portal (needs the Echo-tuned pair rules).
- After review: the dragon and the Wither can't break tears either (immune tags); the feature keeps to its two biomes and stands only on End Stone or over the void-tear pools; a shift never passes through a wall (the whole path must be clear), keeps the player's speed (relative teleport), follows the face of the tear actually touched, and a player just put right isn't shifted again for 2 seconds; nothing is put right across a death, a dimension change or a mount.

## 2026-12-14: step 37l, a cleared domain goes quiet (docs/16)
- The Chorus Grove's additions (far wingbeats, a chain creak now and then) now play only while the player stands in a living domain; in a slain one only the low wind is left. Done on the client from the domain flag the server already sends, so it needs no new data. Closes the sound-pass-1 known limit.
- Review change: "which domain am I in" now uses the nearest-edge rule (least distance minus domain radius), the same one the biome layer uses, instead of the nearest centre. This is for consistency only: domains never overlap, so inside a domain both rules always pick the same cluster (sweep 8 checked 400,000 points on each of ten seeds and found no disagreement). The other nearestCluster().inDomain callers are equivalent and were left alone.

## 2026-12-14: step 37m, Shellless Shulkers (bestiary sphere 3)
- A shulker that sheds (its grace run out in a dead domain, or now and then out in the Wastes) drops a Cracked Shulker Shell and leaves a Shellless Shulker where it sat. The soft body walks, leaps and bites; it has no levitation bullet. It keeps the shulker's persistence, so a city's shulker stays a city's creature. Never spawned naturally.
- Wastes shedding: a 0.05% chance per Destabilisation check (every 100 ticks) for each loaded, unnamed shulker outside every domain and every Heart's zone (not NoAI, not riding), so a decaying city sheds over hours of play (about 2.8 hours loaded per shulker on average). Shulker farms in the Wastes shed too, by design: a Heart beside one, a name tag, or the config at 0 keeps them whole. Config `shellless.wastesShedChance`; `shellless.fromShed` off leaves only the shell.
- Cracked Shulker Shell: the Shellless drops one more half the time (player kills; Looting adds at most one). Two cracked shells craft one whole shell, so a shulker still yields about one shell, as vanilla's 50% drop plus Looting does. The bestiary's other option, a small stackable container, is cut: it would need a GUI.
- Not built at first: shelled shulkers losing accuracy outside domains (built in 37w). The Shellless is a code stand-in (the bare shulker head, squashing as it hops) until the model pass.
- Review fixes: "dead domain" now uses the same nearest-edge lookup as "active domain"; a conversion another mod refuses leaves the shulker whole.

## 2026-12-14: step 37n, a framed Dimensional Tear opens a pocket (bestiary placed features)
- The frame is Crying Obsidian, tight around the tear: both ends of every row along its face, and under and over it with the corners. It is a block tag (`endoverhaul:tear_frame`), so a pack can change it. Crying Obsidian because it already reads as "a portal that went wrong", and it is gettable without the End.
- "One half of a pair" is paid with a fresh Rift Gate used on the framed tear; it is used up. Not a Tether or a Broken gate: each is half of a live pair in the rift registry, which never destroys one (its partner would be orphaned for good). So the tear takes a whole unbound pair, the nearest honest reading. Unframed, the tear refuses and keeps the item, with a one-line message; a player who can't build here (Adventure) can't open one; no tear opens inside the Dead Lattice.
- The frame isn't used up and isn't checked again, so one set of Crying Obsidian can be moved from tear to tear. Tears are rare (0.4% of Wastes chunks) and each opening costs a Rift Gate, so that stays.
- Tallest tear a frame can open: `tears.frameMaxHeight` (8).
- The tear becomes Dead Lattice portal blocks on its own axis and leads to a room of its own with one door back beside it, the same rooms an Ancient City's frame opens (keyed by the portal's base, so the same tear is always the same room). The frame itself is decoration after that: breaking it leaves the portal.

## 2026-12-14: step 37o, the First colonise a dead domain (docs/07, bestiary sphere 1)
- `colonyDays` (3) days after a domain dies, colonists start to arrive around players standing in it: one on the first day, one more each day after, up to `colonyCap` (4) within `colonyRadius` (64) of that spot. A roll every `colonyInterval` (2400 ticks) per player, at `colonyChance` (0.5). They arrive on End Stone or sculk in the dead domain, keep no well, never despawn, and green the stone with sculk as they walk, so a long-dead domain reads as settled.
- Resummon closes over them as it already did any First in the domain: they become Aberrant Endermen and their kin hunt them.
- Review fixes: arrivals are also counted per domain and per death (saved data), up to `colonyDomainCap` (16, again one more per day), so flying across a big domain can't seed it without end. Colonists arrive at least `colonyMinDistance` (24) from any player, never in a Heart's zone, only where entities tick, and settle where they came in. Only colonists count against the local cap, not a nearby village's First.
- Kept simple: no new wells or villages in a colonised domain. The day count runs from the domain's last state change, so a domain that goes from slain to abandoned starts the count again (a little slower to fill, never faster).

## 2026-12-14: sweep 7 fixes (research/review-sweep-7-2026-12-14.md)
- A Peeled takes projectile damage: it no longer teleports, so EnderMan's dodge branch (try to teleport, else refuse the hit) is skipped for it by a small mixin. Arrows hit it, as 37i said.
- A Hollow restored at a village's well joins that village: it keeps to the Heart, is a member and counts one more of them (WellHeartBlockEntity.join; a village not yet counted settles first, so it may end one over its rolled number, which is fine). At a bare well it keeps to the well, as before.
- A Peeled steps into a village well only when First are there to gather: not while the village is hidden after a shriek, nor when none are left (an uncounted Heart or a lost census used to pass).
- The First remember which Aberrant they already mourned across a reload; a colonist remembers where it settled.
- First Liquid fuelling the End Respawn Anchor alongside Bottled Void Motes is intended: the well's liquid is the First's own answer to death, the mote the finer one. Not stand-in code.

## 2026-12-14: step 37p, the First are drawn to Dimensional Tears
- When a First picks somewhere to wander, there's a `first.tearPull` (0.3) chance it heads for a spot two blocks off the face of the nearest loaded tear within `first.tearRange` (32), if there is ground to stand on there, it is within the First's bounds (a village First keeps to its well; a colonist to where it settled) and outside an active domain. So the First gather at tears without leaving home. Only loaded chunks are searched, and like any wander it only happens with a player near (vanilla stroll rule).

## 2026-12-15: step 37q, the Dragonwing Elytra (docs/05 kill rewards; build-order 16a)
- An elytra and two Wing Membranes (one kill's worth) craft it, keeping the elytra's enchantments, name and wear. Durability `dragonwing.durability` 864, twice an elytra's. Fire resistant, as the dragon's drops are.
- Chain Posts don't hold a player gliding on a working one (the Grounding check skips them). The cost: inside a living domain it wears `dragonwing.domainBurn` (4) times as fast, so riding the storm on it is a choice, not a default.
- Mended only by Wing Membrane (half its durability each) or Dragon Scales (a quarter each), both config; a share of 0 turns that item off. Repair cost, renaming and "Too Expensive" follow vanilla's anvil. Unbreaking, Mending and Curse of Binding go on it as on an elytra.
- Drawn as the elytra's shape in the dragon's dark membrane (recoloured vanilla art, final art later), always, even over a player's cape texture; the cape itself still hangs beneath, as for any non-vanilla wings.
- `dragonwing.durability` is a STARTUP value read when the item registers: server and client must use the same number.

## 2026-12-15: step 37r, the Anchored upgrade (docs/10; build-order 16a)
- The Anchored Upgrade template, a Dragon Scale and any item with durability (tools, weapons, armour, elytra, shields) at a smithing table: the same item, marked Anchored, with everything it had. No stats. An item is anchored once.
- Anchored, in the End: a dropped item never despawns (its life is renewed each time it runs out, only while in the End, so one carried out through a portal despawns as usual), rises through void tears instead of sinking, and one that falls into the void comes back up on the surface above where it fell (the sea's top, or land). Over open void with nothing below, it goes back where it last lay; failing that it hangs at the world's floor rather than being lost. Elsewhere it behaves as any item.
- Review fix: the smoke test now sends every mod recipe through the network codec, as a dedicated server does when a player joins (the first version of this recipe would have refused every join).
- The template is in End City vault loot (weight 2 of the pool). Like vanilla's, it copies: seven diamonds and End Stone make two from one.
- A tooltip line marks an Anchored item. Template art is a recoloured netherite template for now.

## 2026-12-15: step 37s, the Amethyst Spyglass (docs/06; build-order 16a)
- A spyglass ringed with four amethyst shards. While it is held (in either hand, so a light aimed at by eye stays put when the glass goes up) the sky's lights are read with twice the halfway distance (`sky.amethystRange`), so far links lift off the horizon, and merge within half the usual angle (`sky.amethystMerge`), so clusters separate. It names a light in half the hold time (`sky.amethystSpyglassTicks`). The vanilla spyglass advancements don't count it (they name the vanilla item).
- It shows one kind of light at a time, or all: sneak and use to step through all, satellite links, Sift links, Eyrie links, Lattice Gates (action-bar line, an amethyst chime; no GUI). The setting lives on the item and shows in its tooltip.
- Only the client's drawing changes; the graph every player shares is the same. Art is a recoloured spyglass; in hand it shows flat, not as the 3D spyglass model (vanilla special-cases its own item).

## 2026-12-15: step 37t, End Cities keep clear of Lattice Gates (build-order 28a)
- An End City doesn't start in a chunk whose middle lies within `cities.gateClearance` (160) End blocks of a Lattice Gate, so no tower walls in, buries or roofs over a gate. Checked as the city looks for its start point, before any terrain is sampled; the gates are pure lattice maths, so it is safe on any world-gen thread. 0 turns it off.
- Only the End's own generator (the cluster biome source) applies it; a city a data pack puts in another dimension is left alone.
- Most land near a gate is open Wastes, so this rarely bites (on the smoke seed only 1 of 1,222 chunks by the nearest four gates has land a city could start on at all). It is a guarantee, not a reshuffle: cities elsewhere are unchanged.

## 2026-12-15: step 37u, altar crystal colours (docs/10; build-order 28a)
- A Void Altar now carries a small crystal on top, tinted by the enchantment its rune names, so a Domain City altar says what it gives before anyone reads the rune. Each allow-listed enchantment has a fixed colour (Sharpness red, Efficiency gold, Protection blue, Fire Protection orange, Blast Protection grey, Projectile Protection teal, Unbreaking brown, Power violet, Looting green, Fortune sky blue, Piercing white); an enchantment from another mod gets a steady colour from its id (`enchant/AltarColours`, pure, unit-tested). A worn rune (a Decaying City's random altar) is a dull grey-violet; a spent altar's crystal goes dark.
- The rune is sent to clients with the block entity's update tag; a coloured dust mote rises from an unspent crystal now and then. The crystal texture is vanilla calcite, tinted, until final art.
- Colours are art, not balance numbers, so they are not config values.

## 2026-12-15: sweep 8 fixes
- A Peeled takes splash potions too: EnderMan.hurt's ThrownPotion test also takes the dodge branch, so a second expression hook skips it for a Peeled. Splash Harming hurts it; a splash of water still does (the plain branch hurts a water-sensitive mob).
- Noted, by design: Wastes shedding slowly turns Decaying City shulkers into Shellless Shulkers, so shell supply is a playtest watch item (two cracked shells make one shell).

## 2026-12-15: step 37v, Fragment Rubble and First materials in city loot (docs/10; build-order 28a)
- Decaying City loot now also lies on its floors as Fragment Rubble: a low heap of crumbled purpur placed by the city's decay on open floor (`cities.rubble`, 1% of open floor spots, rolled from seed and position like the rest of the decay; not on ships). It breaks by hand into one or two of: Architectural Fragment, XP bottles, glowstone, redstone, chorus fruit, rarely dragon's breath or Sealed First Liquid. It never drops itself, so a heap is one-time loot; an explosion usually scatters it to nothing (vanilla explosion odds). Mining its floor away tumbles it and gives its loot once.
- Vaults: Decaying City Cracked Vaults can give Architectural Fragments (weight 4) and Sealed First Liquid (3); Domain City vaults rarely (2 and 1). This is the "First-adjacent materials" line of docs/10.
- Fix found on the way: a Grazer herd member floated over the herd's centre ground, so one spread past a cliff edge could hang 14+ blocks above the land below it. Each member now takes its own ground and skips open void.

## 2026-12-15: step 37w, shulkers lose their aim outside a domain (bestiary sphere 3)
- "Outside a domain shulkers lose accuracy": a bullet fired by an unnamed shulker in the End, outside every living domain and every Heart's zone, loses its lock with chance `shellless.missChance` (0.35) as it is fired. It is flung roughly toward its target, up to about 45 degrees wide with a small upward kick, then falls like any bullet whose target is gone; it can still hit whatever it lands on, but it no longer homes. In a living domain, in a Heart's zone, and outside the End, shulkers aim as vanilla's do; a named shulker keeps its aim, so farms and pets can opt out.
- "Erratic behaviour" is carried by this and by Wastes shedding (37m); no separate movement change.

## 2026-12-15: step 37x, void-tear pools seep through Decaying City floors (docs/10; build-order 28a)
- A Decaying City's base floor holds small void-tear pools: a floor block becomes a tears source when its 2x2 patch rolls `cities.tearPools` (0.12) and it is walled in by floor on four sides, with floor or solid ground under it, so a pool never spills. Rolls are seeded from position. The floor under and around the altar stays dry. Domain Cities have none.
- Shallow tears are only wet. Falling into the tears carries a player home to the Overworld, but one block of tears lying on solid ground (a city seep, a puddle-deep pool) has nothing to fall into, so it no longer does. Deep tears, and tears over the void, carry home as before. (Found in review: without this, every city pool was a trap door to the Overworld in the walkway.)
- Smoke counts the pools in a Decaying City and checks each is a still source; a city whose floor rolled none (about one in five) is logged, not failed. The shallow rule has a game test.

## 2026-12-15: step 37y, standing Domain Cities decay at runtime (docs/10; build-orders 16a and 28a)
- A Domain City that was already generated when its dragon died now decays where it stands, once its domain has been cleared for `cities.decayDays`: every `cities.runtimeInterval` ticks (200) the chunks within `cities.runtimeRadius` (4) of each player in the End are checked, and up to `cities.runtimeChunks` (2) chunks of such a city crumble per check. The rolls are the decay processor's own (seed and position), so a city decayed in place matches one generated decayed: purpur crumbles and falls away, stairs and slabs lose pieces, lights go out.
- Once per chunk (a chunk attachment marks it done). The state is judged at the base floor's template position, the point it was decided at when the city was laid out, so a city at a domain's edge is never judged differently later.
- Blocks an item frame or a shulker hangs on are spared, so a ship's elytra never pops loose and whole. Only cities whose start chunk is loaded are looked at (no disk reads on the server thread). Player builds of purpur inside a Domain City's pieces decay with it.
- Kept simple on purpose (Rowen, 2026-12-15: a block swap on a timer or a percent chance after the death). Not at runtime: whole tower tops and bridge spans dropping, rubble heaps and tear pools (they need the template's layout). Shulkers already meet their fate through Destabilisation; vaults and the altar are left as they are.

## 2026-12-15: Cluster Dragon final model, and the dragon's own entity type
- The Cluster Dragon now renders with its final GeckoLib model and 16 animations (from `assets/cluster-dragon`), replacing the vanilla dragon renderer. The base animation follows the fight phase: glide while holding, strafe and fly, hover on the landing approach, land then perch idle, takeoff, breath and roar while sitting, charge, death. Crystal healing, being hurt, shedding a scale at the Roost, replanting and a resummon play on top. The crystal healing beams are still vanilla's.
- Found while wiring it in: vanilla's EnderDragon constructor passes `EntityType.ENDER_DRAGON` up whatever type it is given, so every Cluster Dragon has been saving as `minecraft:ender_dragon` and syncing to clients as one. Clients drew a vanilla dragon, and a dragon saved with an unloaded chunk came back as a plain vanilla dragon with none of the cluster rules. The Cluster Dragon now puts its own type back after construction (`mixin/EntityTypeFieldAccessor`); game test `aClusterDragonKeepsItsOwnType` saves and reloads one. Worlds from before this change can still hold vanilla dragons saved this way; existing worlds are out of scope.
- With the type fixed, nothing in a world is a vanilla dragon any more, so the Cluster Dragon's slayer is given what vanilla gives for killing one: Free the End (which opens the rest of the End branch) and the dragon's line in Monsters Hunted. Look Into the Dragon's Eyes (spyglass) stays unearnable for now.
- The model is lowered while it flies (the flight animations lift the body) and eased between flight and standing poses over about a second, so landing, takeoff and hovering never jump.

## 2026-12-15: The First's final model
- The First renders with its final GeckoLib model (from `assets/the-first`), replacing the stretched Enderman stand-in. Base pose: the long reaching walk while it moves, mourning while it mourns, listening when a player stands within 5 blocks, and at rest an idle that now and then turns to "considering". One-shots: hurt, phase in after each hop out of phase, an offering when the well takes a gift, and a rare flicker at rest (replacing the stand-in's sideways jitter). Its attack and convert animations are not used: it never attacks, and a converted First is replaced by a new entity. Shared helpers: `anim/Anims` (common) and `client/NamedGeoModel`.

## 2026-12-15: Void Drifter final model
- The Void Drifter renders with its final GeckoLib model (from `assets/void-drifter`), translucent, the large kind at three times the size; it replaces the salmon stand-in. Base pose: stranded out of the tears, boost or ridden while carrying a rider, love for three seconds after the breeding hearts, turn left or right while turning, otherwise drift. A hit plays hurt.

## 2026-12-15: Wyrm final model
- The Wyrm renders with its final GeckoLib model (from `assets/wyrm`); the code stand-in `client/WyrmModel` is gone. Base pose: fall when the sky clears under it, swim through the air at speed, drift when slow, hover when still. One-shots: the defensive burst, shedding a scale, hurt.

## 2026-12-15: Wyrm Shadow final model, and the shadow's own entity type
- A Wyrm's shadow is now its own entity type, `endoverhaul:wyrm_shadow`: a Phantom subclass with every phantom rule, spawned by `WyrmShadows` exactly as before (still tagged, still half health and bite, smaller, membrane thinned). A vanilla phantom's tags never reach the client, so the type is what lets clients draw it with its final GeckoLib model (from `assets/wyrm-shadow`, translucent, no ground shadow). Base pose: unfold on spawn, swoop while diving, circle while turning, otherwise glide; one-shots bite, recoil (hit mid-swoop) and hurt. It keeps the phantom's undead and fall-damage-immune tags and drops like a phantom (0 to 1 membrane, Looting adds, player kills only). Phantoms already spawned as shadows in a world stay vanilla phantoms.

## 2026-12-15: Peeled and Hollow final models
- The Peeled renders with its final GeckoLib model (from `assets/peeled`), replacing the reskinned Enderman. Base pose: led on a lead, run while provoked, walk, idle. One-shots: provoked when it first takes a target, attack on a hit, hurt, and the stretched glimpse where an Enderman would teleport (at most once a second). Its step-in animation is not used: it is removed the moment it steps into the well. It no longer draws a carried block.
- The Hollow renders with its final GeckoLib model (from `assets/hollow`), translucent, its opacity still following how far it has faded (steadied: three quarters). Base pose: steady while a mote holds it, drift, and drift loose past half faded; hurt on a hit. Its restore and fade-away animations are not used yet: both end the entity at once (it becomes a First, or is gone).

## 2026-12-15: Eyrie visibility (Rowen playtest: "This visibility is terrible ... If the dragons breath clouds exist i can't see them", render distance 64)
- The Cluster Dragon's boss bar no longer asks for world fog. Vanilla's fight fog starts at 5% of the render distance and ends at half of min(render distance, 192 blocks), so at 64 chunks an Eyrie closed in to under 100 blocks and the dragon, its pillars and the breath clouds were lost in it. The End now keeps its normal render-distance fog during a fight; the Chorus Grove's own close fog is unchanged.
- Breath clouds (settled Breath and the dragon's own) now give off a rising plume of dragon's-breath particles on the client, drawn as forced particles so they show from up to 96 blocks (vanilla drops cloud particles past 32 blocks, which is why clouds vanished at range); Particles: Minimal turns the plume off. Cloud size and bottle yield are unchanged.
- The Cluster Dragon's name (boss bar, death messages) is "Eyrie Dragon", not "Ender Dragon": every cluster has its own, and the vanilla one is cut.

## 2026-12-15: a fuller island field (Rowen playtest: "sporadic large islands and not really any small or connecting ones")
- Cause: since step 36a the End's biomes are the mod's own, and none carried vanilla's `end_island_decorated`, so the small floating islets of vanilla's small-islands biome were gone; the debris field left was all vanilla-outer-island size (radius 38-89), round and evenly spread.
- Debris now comes in two sizes: two in five keep vanilla's spread, the rest are small (radius 16-38; `terrain.smallDebrisShare` 0.6), and every island's edge is ragged by the same noise as the Eyrie's. Debris is denser: 0.008 per 16-block cell in a domain (was 0.003), 0.0015 in the Wastes (was 0.0006).
- Stepping stones: each Eyrie-to-satellite link gets a loose chain of small islands (radius 7-27) about every 64 blocks (`terrain.steppingStoneSpacing`, 0 turns them off), up to 1.4 spacings off the straight line, one in five missing, so the way out to a satellite reads as an archipelago.
- Every End biome places small floating islets (vanilla's `end_island` feature, `endoverhaul:floating_islets`, y 40-90), about 3 times vanilla's rate, and only over open void (at least 40 blocks above any ground in the column), so none hang over the Eyrie, satellites, structures or landing spots. The debris window widened from vanilla's ±12 to ±15 cells so ragged edges never end in a cut wall.
- `IslandPreviewTest` writes a top-down map of the field when ISLAND_PREVIEW is set (land 13.5% before, 16% after, around the default seed's spawn cluster). Existing worlds keep their old chunks.

## 2026-12-15: End frames return you beside the Overworld frame (Rowen playtest: "threshold frames going back to the overworld dont use the right height")
- Leaving the End by a frame used to put you on the Overworld surface above the mapped point, so a Threshold Ruin's frame, buried deep, was never where you came out. Now the trip back looks for a lit frame (Threshold or vanilla) within `travel.frameReturnSearch` (24) blocks of the mapped point at any depth, and you stand two or three blocks out from its opening on its floor. No frame there (or 0): the surface, as before. Only players get the search (it loads up to 9 chunks); items and mobs dropping through come out on the surface. Smoke checks the satellite's End frame comes back within 2 blocks of the ruin frame's height.

## 2026-12-15: Potion Clumps stack to 64, Ender Relays in End Cities (Rowen playtest)
- Potion Clumps of the same potion stack to 64 (were 16). Bottled Clumps are potions and stack like them (1).
- The ender chest in an End City (vanilla's third_floor_2 room) is laid out as an Ender Relay facing the same way, in Domain and Decaying cities alike (docs/10: the ender chest becomes the Ender Relay). Domain Cities now place through the same processor as Decaying ones, with every decay rate at 0, so the swap is the only change there. Smoke checks no ender chest is left in either city.

## 2026-12-15: the Lattice, made usable (Rowen playtest: "There are tons but I cannot really enter them. Also this area should remove the hotbar")
- Gaze travel worked but was far too slow to notice: gates sit about one per 48,000-block region, so at the design's 1,024 blocks a second the nearest gate was close to a minute away, with no sense of motion. Now a far gate is approached at up to its distance / `latticeGates.cruiseSeconds` (3) a second (never below maxSpeed), accelerating in the same accelSeconds whatever the top speed, and easing in as it nears. A 48,000-block trip takes about 13 seconds, 400,000 blocks about 19 (unit test). Looking away drops back to maxSpeed at once and slows from there, so a glance away never flings a traveller past their gate. The Lattice's secret 8x scale is unchanged.
- Sound cues, the only ones in the otherwise silent Lattice: a beacon's activation when a gaze locks onto a gate from a standstill, a beacon hum that rises with speed (log scale) while moving, and a chime that climbs in pitch while crouching, so a traveller learns crouch takes them home (60 ticks, as before).
- In the Lattice the HUD is gone (hotbar, bars, hand); the crosshair stays to aim with, and chat, titles, the action bar, tab list and debug overlay stay.
- The client tour's Lattice stops deadlocked since stops moved to the server thread (a submit-and-join inside a stop); fixed, and a lattice-travel stop added.

## 2026-12-15: Eyrie Dragon, more natural (Rowen playtest: "needs much more natural animations and flight and queues")
- New animation set from the model thread (branch assets/eyrie-dragon-rest-v2, which replaces -rest and -flight; wings fold in stages along the flanks in every grounded pose): flap-and-glide fly, a figure-eight hover, rebuilt land and takeoff, a strafe wind-up before the spit, an inhale at the start of breath, and new soar, fly_loose, fly_lazy, charge_windup, lie_down, rest_curled and wake_up.
- Wiring: the holding pattern over the Eyrie soars (it rolls by itself); ordinary flight, and the flight after a strafe or takeoff, picks one of three wingbeats, changing about every 30 s, so it never reads as one loop; a charge opens with its 1.4 s wind-up, a visible tell before it commits.
- Banking: the renderer rolls the dragon into its turns by how fast its heading swings (vanilla's own -1.5x rule) (up to 25 degrees, eased off as it lands).
- It rests: with no player (spectators don't count) within `dragon.wakeRadius` (96) of its perch for `dragon.restAfter` (900 ticks), it lands on the perch and curls up (lie_down, then rest_curled), holding vanilla's scan so it never takes off from an empty Eyrie. A player coming near, or any harm a player does it (even an arrow its pose shrugs off, or a crystal shot), wakes it: a growl, wake_up (3.4 s) where it lies, then vanilla's sitting roar and the fight. A resting dragon is saved as resting. `dragon.wakeRadius` never goes inside the Roost. Vanilla circled an empty Eyrie forever.
- Still vanilla underneath: the phase AI (holding pattern, strafe, charge, landing) is vanilla's, now with these cues; a full flight-AI rewrite stays deferred.
- The crystal-heal overlay (head, chest, heart plates) played whenever any End Crystal stood within 32 blocks, which near the pillars is nearly always, since vanilla sets nearestCrystal on the client too whether or not it heals. Laid over every other move it held the head in the healing pose (Rowen: "the dragon seems to play the wrong animations at some times or always"). It now plays only while the dragon is below full health with a crystal beam on it.

## 2026-12-15: the Eyrie fog, second source (Rowen: "the fog seems to still be around in that version")
- PR 81 removed the boss bar's world fog, but the Chorus Grove biome covers every living domain, and its haze clamped the far plane to 48 blocks for anyone inside one: at render distance 64 you saw 48 blocks of a 1,024-block view, the whole Eyrie and its fight included.
- The haze now lives only down among the chorus: full strength with the camera on the ground, thinning (quadratic) to nothing 24 blocks above the ground beneath it, so a flight over the grove, a fight on the dragon's tail or the view from a tall perch has the whole render distance. Its distance is 128 blocks (was 48); the key is renamed `biomes.groveHazeDistance` so a stale 48 in an existing config file does not carry over.
- The client tour logs the terrain fog's far plane with each shot (after every listener, cancelled events included) and has fog-ground / fog-above stops in the domain: 129 blocks on the ground, the full 192 at render distance 12 when 40 blocks up.
- Endermen (and any other mob) no longer turn on the Eyrie Dragon (Rowen: "endermen agro to the dragon they shouldn't"): its breath still hurts them, but a target change onto a Cluster Dragon is cancelled for every non-player (LivingChangeTargetEvent). Game test endermenNeverTargetTheDragon.

## 2026-12-15: Chorus Crawler reinstated (Rowen: "Add the chorus crawler back in. It could do a lot of interesting things")
- Back as a proposal, reworked around the tone cut of 2026-12-14: no taming, no fruit-on-a-stick, no item fetching, no Ender Pearl self-planting. Large chorus trees stay worldgen-only.
- It's a bee-style hive colony, from Rowen's ideas: Crawlers grow chorus, stabilise the chorus they tend into Stabilised Chorus even outside a domain, fill up and fill the hive (shear for Stabilised Chorus Fruit), and a full one killed drops its load. Design in research/end-ecosystem-blocks-v2-2026-12-15.md.

## 2026-12-15: Rowen's notes on the ecosystem writeup (research/end-ecosystem-blocks-v2-2026-12-15.md)
- Lith: kept, now killable (pickaxe-weighted health; dying over the void it limps to the nearer end first; lanes regrow one in 5 days). Players aim it with a Lodestone Compass linked to a new Lith Mooring, and set a timetable with redstone (a powered Mooring holds it; comparator reads docked). 5 to 10 visual variants picked from its lane's biomes; count still open.
- Custodian: no longer a boss (Rowen doesn't love boss fights). An indoor elite guard of the top vault: shells closed while walking, open to fire; no boss bar, phases or re-forming.
- Homing and Pinning approved. An End ore or armour is "not today", not never.
- Vaulter cut: Rowen disliked its look and there are enough mounts; the Lith takes the island-to-island job.
- XP Altar fuel: a bottle of First Liquid used within an XP Altar's radius grows up to 8 Seeped Sculk (Rowen's idea; sculk is First residue). Seeped Sculk fuels the altar only, drops nothing and isn't anchor fuel. Note: the built altar charges sculk only, no levels, though line 145 above says it spends levels.
- First villages need buildings (queued with the build thread).

## 2026-12-15: the Lattice, aiming made plain (Rowen, third report: "still seems to not allow you to properly target a exit constellation or to indicate what is a lattuce as comapred to a standard constilation")
- Cause of the misses: the gaze steered by compass bearing alone, within 6 degrees of a gate's true bearing, while its constellation is drawn up to 30 degrees above or below the horizon and up to 18 degrees across. Looking at a near gate's outer stars, or with any pitch, often locked nothing.
- Aim now uses the constellation as drawn: the look (yaw and pitch) within the constellation's radius plus `latticeGates.aimDegrees` of its centre locks its gate, the snuggest fit first (LatticeNav.aimSky, pure, unit tested). A lock holds while the gaze stays within twice that margin, so it never flickers between neighbours or drops on a glance.
- Seen and heard: every gate's constellation wears a faint ring in its colour (a ringed constellation is a way out; the loose field stars are only sky). The locked one flares: a pulsing white ring, white threads and brighter stars, while every other gate recedes. A new lock sounds a beacon's activation, every time (it was only from a standstill), and the hum rising with speed already follows.
- The gate underfoot and the entry gate (until you have left it) never lock (review: looking at your own entry constellation at the start set a 0/0 heading and bounced you out). A lock is cleared when a trip ends; it wins near-misses but not a look squarely at another constellation.
- Checked from the player's view in the client tour (lattice-lock / lattice-locked): looking at the edge star of an 18-degree constellation 15 degrees above the horizon locks it, and the trip then ends at that gate.

## 2026-12-15: the breath layer you can see, and Grazers that graze it (Rowen playtest: "the dragon clouds above the map ... don't seem to happen or be visible ... grazers should go up and graze on the dragon clouds for long periods then fly back down perhaps to a nest")
- The breath layer over a living domain was only breath-cloud particles near the tide height (about y 160): vanilla culls particles past 32 blocks and the ground sits near y 60, so nobody ever saw it. The client now draws it as two soft violet sheets at the tide height (3.5 blocks apart, drifting value-noise puffs on a world-fixed 12-block grid out to the render distance or 512), fading over the last 64 blocks before the domain's edge and at the view's end, visible from below and above. The server tells the client the nearest live (or unrecorded) domain within `domains.layerViewDistance` (512) in the existing in-domain payload; a cleared domain has no layer, as before.
- Grazers now keep a nest (a herd-mate's within 24 blocks, else the ground they were born over) and live on a cycle by the day clock: `grazer.layerTicks` (6000) up in the layer feeding, then `grazer.nestTicks` (3600) packed close at the nest. A herd shares its nest, so it rises and comes down together; each nest's cycle is offset by a hash, so herds are not in step. Feeding counts in the layer as well as at a cloud. They fly up and across by steering (the layer is far past pathfinding), slip sideways when a canopy holds them under, and path the last 24 blocks home. They do not despawn while up in the layer unless no player is within 128.
- Found while testing: a summoned or reloaded Grazer took gravity back (Entity.load reads NoGravity, false when a summon's tag leaves it out), so it could never climb. Grazers are now always weightless.
- Baby mobs for the first and second tier ecosystems are noted for later, not built here.

## 2026-12-15: sky lights through a spyglass, and Spyglass Improvements (Rowen: "the constellations are broken and all in one corner, this is with my spyglass set to everything. Make sure also the normal spyglass can see but not filter")
- Cause: every light used one halfway distance (8,000 End blocks), fit for Rift links, but Lattice Gates stand about one per 48,000-block region, so every lit gate sat within a few degrees of the horizon, and a route of them merged into one spot ("A Lattice Gate, among 16 lights"). Lattice Gates now use their own `sky.latticeHalfway` (48,000), so the gates around you spread over the sky; any light further than `sky.horizon` (8) times its kind's halfway is below the horizon and not drawn (at least 7 degrees up). The Amethyst Spyglass still multiplies both distances (amethystRange).
- Raised, a spyglass narrows the view to a few degrees and a light would swell to a square filling the glass: lights shrink with the zoom (field-of-view modifier × 3, never below a third), so zoom mods' deeper zoom keeps them points.
- The plain spyglass already sees the network and names a light held in view; it has no filter (only the Amethyst Spyglass's sneak-use cycles one). Checked in the client tour with both glasses raised.
- Spyglass Improvements (optional, Rowen plays with it): its zoom only scales the field of view, which the lights follow. Its hotkey looked only for vanilla's spyglass; a @Pseudo mixin (require 0) points its hotkey tick at the spyglass the player carries (one in hand, else an Amethyst Spyglass in the inventory, else vanilla's), and compat/SpyglassImprovementsCompat puts an Amethyst Spyglass raised from the main inventory back in its slot on release (the mod only puts back vanilla's). Tested with the mod in the client tour (`-PwithSpyglass` adds it to dev runs): hotkey raises the Amethyst Spyglass from slot 20, release returns it there. In creative the mod scopes with no item at all, so the plain lens applies.

## 2026-12-15: End Cities ring a domain's edge, in amethyst (Rowen playtest: "I saw an end city spawn on top of one [an Eyrie] ... force them near the outside only and have them be a special amethyst")
- No End City starts closer to its cluster's centre than `cities.innerLimit` (0.8) of the domain radius, nor within `cities.satelliteClearance` (200) End blocks of a satellite island's edge. Cities ring a domain's outer edge, or stand in the Wastes beyond as Decaying ones; none lands on an Eyrie or among its satellites again.
- A Domain City (a living domain's) is dressed in amethyst: its purpur pillars are amethyst blocks and its magenta glass is purple. (Cities built within decayDays of their dragon's death count as Domain Cities too, as before, so they are amethyst as well.) Decaying Cities keep their crumbling purpur. When a Domain City decays at runtime its amethyst pillars crumble like purpur and its purple glass goes dark, like the magenta; amethyst a player placed inside a city's piece box crumbles with it. Smoke checks the city placement and that a Domain City keeps no purpur pillar.

## 2026-12-15: the Brewer moves to the cities (Rowen chose option A of research/end-ecosystem-blocks-v2-2026-12-15.md, plus the handling he asked for)
- The First's lands run on XP, not potions, so the Well Heart no longer places a Brewer (`brewer.villageBrewers` removed). The Brewer is now bestiary sphere 2: grown in the End Cities from spilled potions and void tears.
- Every End City brewing stand (the ship's) becomes a Brewer's Cage: iron bars on a purpur base, its collision a hollow shell a little taller than a block (like a fence), so the Brewer can't get out. In a Domain City the cage is whole with its Brewer inside; using the cage uses the Brewer, so it brews through the bars. Breaking the cage (a pickaxe; it drops 2 iron bars) frees the Brewer. In a Decaying City the cage is broken open and its Brewer is feral.
- Feral Brewers run from players within `brewer.feralFleeDistance` (8) and won't brew. A Chorus Fruit or a lead calms one for good.
- Inside a living domain a Brewer brews `brewer.domainSpeed` (2) times faster: breath in the air. Only living domains, not Heart zones (Rowen's pick was "a living domain").
- Sneak with an empty hand empties a Brewer. A brew in progress is lost; a ready brew's clumps drop as items.
- Feeding a Brewer its own Brewer Residue makes it brew itself (violet liquid, the usual brew time), and a baby Brewer buds off beside it. It can bud again after `brewer.budCooldownTicks` (24000, once a day); fed Residue before then, it refuses and keeps the Residue. A baby is half size, can't brew or bud, and grows up in `brewer.growTicks` (24000).
- Jade shows feral, young and budding Brewers. Smoke checks every city brewing stand became a cage of the right state with one Brewer of the right temper.
- A bud from a caged Brewer squeezes out between the bars to the first open side with ground under it; with none, it shares the cage, and using the cage always reaches the grown Brewer first. A spawn egg used on a Brewer now gives a baby (vanilla's spawn-egg-on-mob rule, now that Brewers have babies).
- Review calls accepted as they are: a Brewer's Cage can only be got in creative (it drops iron bars), so caging yourself in one is a creative-only oddity; sneak-emptying through the cage, like any sneak-use of a block, needs both hands empty; bud-grow-kill nets about half a Residue a day per Brewer, so Residue stays cheap, as a minor component should.
- Deferred: Jade can't see a caged Brewer through its cage (the crosshair hits the block); a cage block line for Jade comes with the compat pass.
- Not in this change: the Ingestor (Sphere 3 form, next), and the final Brewer model (on its model branch).

## 2026-12-15: the Ingestor, the Brewer's Sphere 3 form (Rowen: "a special variant in 3 that is massive and is like a producer that continues to make an ingredient"; "you can grow a standard brewer to that size by feeding it a ton of dragons breath")
- A Brewer fed Dragon's Breath where breath hangs (a living domain, or a placed Heart's zone) swells a little with each bottle (drawn 6% bigger per bottle; the empty bottle comes back) and at `brewer.ingestorBreath` (16) becomes an Ingestor where it stands. Elsewhere it refuses the bottle. A feral or baby Brewer can't be grown.
- The last bottle needs room: a caged Brewer, or one without space for a 2.5 x 3.4 body, refuses it and keeps its 15. Growing drops any lead and any ride.
- The Ingestor is the Brewer's body about three times over (2.5 x 3.4 blocks, 60 health, slow, knockback-resistant). It takes no lead, so grow it where you want it. It does not brew and does not bud.
- It cultivates one seed from `#endoverhaul:ingestor_seeds`: Phantom Membrane, Coral Dust, Stabilised Chorus Fruit, Chorus Fruit and Bottles of Void Tears. Not Dragon's Breath (the Grazers' job) and not First Liquid (never farmed). Its liquid takes the seed's colour. It grows one more every `brewer.ingestorGrowTicks` (24000) up to `brewer.ingestorStock` (8); a full sac waits, and growing starts again from when room is made, so stock can't be banked past the cap. An empty hand takes all the stock and leaves the seed; the seed it already grows does nothing (so checking on it never wipes the stock); a new seed loses the old culture, but its stock and old seed spill out rather than vanish (a Void Tears seed hands back its bottle); sneak with an empty hand pours out the stock and the seed. Killed, it drops them too (whatever the loot rules), plus 3 to 6 Residue.
- Domain fate: a new destabilised fate kind, SHRINK, default `endoverhaul:ingestor=48000:shrink` (2 days). It applies even to a kept or named Ingestor (unlike the other fates, and only to Ingestors), because shrinking back into a Brewer, with the stock and seed spilled, reduces a player's investment without losing it.
- Wild Ingestors: near the Roost of a domain that has stood for `brewer.ingestorWildDays` (3), just outside the Roost's ring (the dragon's own ground stays its own), up to `brewer.ingestorWildCap` (2) per domain life (counted in saved data, since the far side of a Roost is often unloaded; a resummon starts the count again), tried every `brewer.ingestorInterval` (1200 ticks) near a player within 96 blocks of the ring, only on ground under its whole footprint. They are kept like Brewers.
- A config file written before this change keeps its old fates list; add `endoverhaul:ingestor=48000:shrink` by hand there (old worlds are out of scope).
- The stand-in model is the Brewer's, scaled; Jade shows the culture and stock, and a growing Brewer's breath count. "Shapes floating in its sac" waits for the final model.

## 2026-12-15: Overcharge, Homing and Pinning (Rowen chose Overcharge at spent altars as End gear progression; Homing and Pinning approved; "you should be able to overcharge with any levels amount tbh with 30 or 50 being max")
- A spent Void Altar still takes XP: use a tool, weapon or armour piece (one item, damageable) on it and it drains up to `voidAltars.overchargeCap` (30, configurable to 50) of your levels. The charge is `voidAltars.overchargeUses` (500) uses at the cap, in proportion below (15 levels give 250), and `voidAltars.decayingShare` (0.5) of that at a Decaying City's altar (its rune worn away). Creative players charge in full for free. Heart-powered charging is not built (Rowen: undecided).
- A use is a would-be point of durability: every path of item damage (mining, hitting, being hit in armour, Unbreaking included) ends in `ItemStack.hurtAndBreak`, where an Overcharged item spends a use instead (a mixin). So the charge counts uses, not minutes, and an item left in a chest loses nothing.
- While Overcharged: no durability is spent; each allow-listed enchantment (`#endoverhaul:void_enchantable`) counts `voidAltars.overchargeDepth` (1) higher, Void-enchanted levels included (NeoForge's enchantment-level event, so every vanilla and modded read sees it); mining speed and melee damage are `voidAltars.overchargeBoost` (+20%) higher. The item glints (the vanilla glint: a violet one needs a client render hook, deferred) and its tooltip reads "Overcharged: N uses left".
- One Overcharged item per player: each charge has an id kept on the player; an item whose id isn't its holder's current one is drained (checked once a second), so charging a second item, or handing one to someone else, drains it.
- `voidAltars.overchargeMode` TEMPORARY (default) or PERMANENT: in PERMANENT a charge used up in full leaves the altar's rune enchantment (if the item has it), else the item's highest allow-listed one, one level higher, up to `voidAltars.permanentCap` (2) above its max.
- Homing (tools, swords, axes, tridents; level I): drops of blocks broken and of mobs killed by the player's own hit go into the inventory; what won't fit is left at the player's feet. Runs late (LOW priority) so other mods' drop changes come first. XP orbs drop as normal.
- Pinning (swords, axes, bows, crossbows, tridents; I to III): a damaging hit with a Pinning weapon (an arrow counts, through the weapon that fired it) gives the target Pinned for `voidAltars.pinningTicksPerLevel` (40, 2 s) per level, which cancels every teleport event but commands: Endermen, the Peeled, Aberrants, shulkers, and players' Ender Pearls and Chorus Fruit. On the allow-list, so a Void Enchantment or a rune can take it to IV.
- Both are End-only: not in the enchanting table, villager trades or random loot tags; they come from End City vaults (Homing and Pinning books, weight 2 in Domain City vaults, 1 in Decaying ones) and, for Pinning, Void Altar runes. JEI/REI pages wait for the compat pass; Jade has nothing to add here.
- Review (separate agent) and the calls taken on it:
  - Charging takes levels, so it wants a sneak: a plain use on a spent altar only reads it ("sneak and use an item on it"). Without this a held right-click (it repeats every 4 ticks) on a fresh altar enchanted the item and then spent 30 levels on the next repeat. Vanilla never passes a sneaking use with an item to the block, so the charge is caught in `PlayerInteractEvent.RightClickBlock` on both sides.
  - The item you already hold the charge on can't be charged again (it would take the levels and throw away the uses left); the message says how many uses remain.
  - Uses are spent point for point after Unbreaking (the mixin wraps `processDurabilityChange` inside `hurtAndBreak`), so a shield taking a big hit spends more, Unbreaking stretches a charge, and creative players spend none. The hit that empties a charge still costs no durability.
  - PERMANENT only settles a charge taken at the cap (stored on the charge), or 1-level charges would farm enchantment levels for 2 levels each.
  - The item's own glint override is kept on the charge and put back when it drains.
  - The +20% damage counts only a player's own melee blow (`PLAYER_ATTACK`), so Thorns and mobs holding a stray charged item get nothing. A charged item a mob picks up keeps its deeper enchantment levels; rare and harmless, left.
  - Homing also works through a thrown trident (its own stack). Bow Pinning never lands on Endermen, because arrows don't hit them; that's vanilla and fine.

## 2026-12-15: the ender chest gets a Relay panel; the Relay holds items, not stacks (Rowen: "The ender chest will need a new UI with the chest and a relay portion to the right where you can extract from the relay. Instead of the relay being stacks its just items and its own storage")
- This overrides the no-GUI rule in one place, by Rowen's call: an ender chest's screen keeps vanilla's grid and gains a Relay panel on its right. The Relay itself still opens nothing.
- The Relay is no longer the ender chest's inventory. Each player has a personal Relay store (an attachment kept through death), and each living domain has a communal one, as before. A store keeps kinds of item, one line each with a count, newest on top; depositing a kind already there adds to its count and moves it up. Caps count items: `relay.personalItems` 1728 and `relay.communalItems` 1728 (27 stacks of 64, the old size); the Ender Bundle reaches up to `relay.bundleItems` 1152 of the personal store.
- In the panel: click a line to take a stack of it to the cursor, shift-click to put it in the inventory, click with an item on the cursor to store it. The server checks the menu really is the player's ender chest. The panel scrolls with the wheel and shows the total and cap. It shows the personal store only (a communal store is reached at Relays in its domain).
- Old worlds are out of scope: items in the old personal pool (the ender chest) simply stay in the ender chest; old communal pools (saved under `pools`) are not carried over.
- Review fixes: the panel swallows releases and drags too (vanilla read a release over the panel as outside the window and threw the cursor's stack); it hides on a server without the mod and clears on logout; a click names the kind, not a position, so a store that changed under the panel can't hand out another kind; newest kind shown first; a creative shift-click hands over only what the pack has room for. A store refuses a shulker box or bundle with things inside it and holds at most 256 kinds, so its sync and save stay small; one entry that no longer reads (a removed mod's item) is dropped on load, not the whole store.
- Known: JEI's item list can overlap the panel on narrow windows; an exclusion area comes with the JEI compat pass.

## 2026-12-15: Seeped Sculk, First Liquid feeds the XP Altar (Rowen: "On XP alters and sculk we will need some better way to feed the sculk. One thought is a first wells liquid can create sculk.")
- Use a bottle of First Liquid on a block within an XP Altar's reach (`altarRadius`, 6) and it grows Seeped Sculk on up to `altarSeepedPerBottle` (8, one repair's worth) connected, exposed blocks of plain ground (`#endoverhaul:seeps_into`: stone, deepslate, dirt, end stone, gravel, sand and the like; never ores, storage blocks, builds or an anchor) inside that reach, skipping spawn-protected ones,, spreading outward through the patch already there, so the next bottle carries on past it. The bottle comes back. Anywhere else nothing happens and the bottle is kept, so it can't spread sculk across the world.
- Seeped Sculk is in `#endoverhaul:altar_fuel` and nothing else: it drops nothing (no loot table, so Silk Touch gets nothing either) and has no item, so it can't become End Respawn Anchor charges. It is vanilla sculk tinted First-violet (a block colour), mined fastest with a hoe.
- The call the plan left open: the altar costs sculk only, no levels. The code always did; the decision-log line from M2 said "levels and sculk". First Liquid is already paid for in XP at the well (Bottle o' Enchanting offerings) or with the walk, so charging levels again at the altar would double the price.
- Review: the first draft took any full solid block, so a sneak-use could turn an End Respawn Anchor or a diamond block into sculk; it is now an allow-list tag. Poured on grass or snow it soaks into the block beneath; each block grown fires a block-change game event (sculk sensors hear it).
- Not done: sculk veins along the patch's edges (flair, no use).

## 2026-12-15: Guarded Vault replaces the Shulker Shell lock (Rowen chose it in the v2 ecosystem review; the Custodian stays design-only)
- Every Domain City vault is now a Guarded Vault: vault art with two chains across its face, chained shut while a shulker (a Shellless Shulker counts, so one that sheds is still a guard) lives within `cities.vaultGuardRadius` (12) of it. A right-click while sealed rattles the chains and says how many guards keep it. With none left the chains fall (checked once a second while sealed, and on every click) and it opens by hand, once for each player, ejecting the End City vault loot. No key and no screen; Shulker Shells go back to shulker boxes and Rift Gates.
- The guards are counted live, not recorded at generation: a guard gone any other way (despawned, wandered off) no longer counts, so a vault never stays sealed for good. Nothing is decided while part of the area's entities are unloaded, so a half-loaded room can't open it early.
- When a city decays at runtime its Guarded Vaults become Cracked Vaults, keeping the list of players already rewarded, so a sealed vault can never sit in a dead city with no way in.
- Not built: the Custodian and the top vault (design only, per Rowen); Guarded Vaults in Dead Lattice rooms, caves and ruins (later, when those have guards).

## 2026-12-15: Gravity you make and carry (Rowen approved the gravity section; build order: Heart-powered crystals, then Drifting and Weight)
- **Heart-powered Drift Crystals:** a placed Drift Crystal holds a field when a placed Dragon Heart powers it: inside the Heart's zone (`domain.heartRadius`), and only the `shelf.heartCrystals` (3) placed crystals nearest that Heart. Its field is `shelf.heartFieldScale` (0.5) of a grown one's radius (6 blocks by default). The no-gravity-in-domains rule protects natural domains from surprises; a field a player builds at home with a Heart is exempt. Hearts work in any dimension, so a Heart-kept Overworld base can have a floating-build pocket too.
- **Redstone:** any Drift Crystal, grown or placed, holds no field while it gets a redstone signal (`powered` block state), so one crystal and a lever make a lift, a drop shaft or a trap. Powered crystals still count toward a Heart's three.
- **Any orientation:** Drift Crystals stand on floors, walls and ceilings, pointing away from what they're on, and pop off if that block goes. The field is a sphere either way. Shelf Crystal Buds don't exist yet, so that half waits for them.
- **Potion of Drifting** (Potion of Leaping + Shelf Crystal; Long and Strong from Long and Strong Leaping, or redstone and glowstone): gravity -35% a level, jump +20% of base a level, no fall damage. 3:00, 8:00 long, 1:30 at II. It's Leaping's End upgrade; vanilla Leaping is left as it is.
- **Potion of Weight** (Drifting + Fermented Spider Eye): gravity +50% a level, +0.4 knockback resistance a level, jump -15% of base a level, and Levitation wears off twice as fast (three times at II). It keeps you on an island against shulkers and Endermen.
- Review: each Heart's powered set is worked out at most once a second (and again whenever a crystal or Heart is placed or broken), and other dimensions only look for Heart fields every 10 ticks, so lamps in a mob farm don't cost a POI scan per mob. A crystal placed by a structure or piston next to a live signal starts switched off. Drifting above level II (only by command) can push gravity negative; left. Crystals placed before this version aren't points of interest in sections that already had one, so a Heart can't power them until they're placed again (old worlds are out of scope).
- Follow-up: a Brewer fed a Shelf Crystal brews Drifting with no Leaping base, like every other base it skips: when neither Awkward nor Water takes an ingredient, it tries the plain vanilla potions for one that turns into one of the End's own. The Ingestor does not cultivate Shelf Crystals (they are placeable Drift Crystals' source, and the Crystal Shelf stays the only supply).

## 2026-12-15: the void-tear sea gets a floor and tear spires (Rowen's playtest: the sea "should look more alien")
- The sea had no floor: End terrain is empty below y 4, so the tears ran down to the bottom of the world. A floor now rises out of the depths (around y -38, rolling with surface noise), surfaced in obsidian with patches of amethyst and crying obsidian.
- The tears render nearly opaque, so nothing on the floor can be seen from above. What makes the sea look alien is therefore what breaks its surface: tear spires, squat cones of obsidian banded with amethyst and veined with crying obsidian, rising 5 to 20 blocks above the tears, with an amethyst top (2 budding blocks on its open shell above the tears) and a cluster on the tip. About one open-sea chunk in six has one. They only fill tears and air and skip any spot with an island or build within reach, so they never fuse into islands. Numbers: rarity in placed_feature/tear_spire.json, shape in configured_feature/tear_spire.json; floor depth (gradient -48 to -24) and roll (0.45 x surface noise) in noise_settings/cluster_end.json.
- Use: a spire is renewable End amethyst (budding blocks), and the spires are landmarks and footholds over a sea that carries you home on touch.
- Side effects: mobs and items that sink (players are carried home first) now rest on the floor near y -36 until they despawn, instead of falling out of the world. Chunks generated before this change keep their bottomless sea (old worlds are out of scope; the seams are hidden under the opaque tears).
- Shallow rules unchanged: a single block of tears on solid ground still does not carry anyone home; the deep sea does.

## 2026-12-15: The Eyrie's exit portal (Rowen: "the eerie arena needs a full sized end portal")
- The perch now has an exit portal about vanilla's size around the bedrock post: a bowl of 24 cells (squared radius 8) with a bedrock floor, rimmed in bedrock out to radius 4, the post standing on its obsidian foot in the middle. It is empty while the cluster's dragon lives and fills with End Portal blocks when it dies. Like every End frame it is positional, so it lands you in the Overworld under the Eyrie (x/8, z/8), near the main stronghold.
- A resummon empties the bowl again; the next kill relights it.
- The kill's rewards now drop on the bedrock rim south of the post (4 blocks out, not 2), so nothing falls into the portal and leaves for the Overworld.
- Review: the kill's XP orbs are set down still (vanilla scatters them, and some rolled into the bowl); a Heart broken off the pedestal goes straight into the breaker's inventory instead of popping into the portal; arrivals in the End never land on a lit portal cell. Things standing in the bowl when it lights go through, as in vanilla.
- Still queued from the same playtest: the Roost up high on a generated hill or spire on the Eyrie.

## 2026-12-15: the perch stands on a hill (Rowen: "the dragons roost should maybe be up high on some sort of generated hill tbd on the main island")
- The perch (dais, post, exit portal and the Eyrie Vault under it) now stands `dragon.perchRise` (16) blocks above the ground on a rough cone of end stone: a flat ledge out to radius 9, then stepping out about a block for each block down, with a per-column wobble so its edge isn't a perfect circle. It reaches about 26 blocks out at the default, inside the pillar ring (30), so the pillars still stand on the ground around it, 16 blocks taller than before. A column is only filled where there is ground under it, so the hill never hangs over the void. The Eyrie Vault now sits inside the hill.
- The slope is about 1 block down per block out, so it can be climbed on foot by jumping. `perchRise` 0 puts the perch back on the ground. Smoke checks the hill is there and the floor stands well above the ground beyond it.
- Review: the arena's box now reaches `perchRise` further down (and out, to fit the hill at any rise), so pillar bases and the hill's columns find ground as deep below the old ground level as before; the hill never reaches within 14 blocks of the Eyrie centre (the arrival room), even at the smallest `perchOffset`.

## 2026-12-15: First villages get their places (Rowen: "The first villages still need some form of structures"; direction from research/end-ecosystem-blocks-v2-2026-12-15.md "First villages need structures")
- Round the well, a paved court (the Wellkeeper's). Out on each cardinal side, 12 blocks from the well, a place for a role where the ground allows (dry, and within 3 blocks of the well's level under the whole footprint; checked at structure placement so every chunk agrees): the Wayfinder's marker stone first, then the Mender's alcove, the Gatherer's niche, and a bare shelter, shuffled among the sides that have room.
- Shelters are low and half sunk: 5×5, the floor a block below the ground, end stone brick walls with a few gaps, obsidian corners, a slab roof open to the sky at its middle, and an open doorway facing the well. No doors, beds or farms (the First phase). The Mender's has a crying-obsidian bench along the back wall; the Gatherer's has pearlescent froglights set in the back wall (the gathered orbs) over a sculk floor. The Wayfinder's stone is obsidian under crying obsidian with an End Rod on top pointing toward the nearest Lattice Gate within `first.wayfinderRange` (4096), by its larger axis; up, if none is near. Sculk veins mark the paths out to each place.
- Lattice Gates get a First camp: two standing stones either side of the way through, and sculk on the island. (Villages themselves stay clear of gates, so the gate network is unchanged.)
- The First's roles (Wellkeeper, Mender, Gatherer, Wayfinder) are still only places; the First don't yet take roles. Smoke checks each planned site is built with its role's mark and each shelter has a way in; the client tour has village stops.
- Review: sites are measured from the ground's first air (they were a block too low, burying the doorways); a step of end stone brick leads up to each doorway where the ground falls away; Ender Relays keep 2 chunks clear of any chunk a village may start in, since villages now reach 16 blocks out.


## 2026-12-15: a creative tab, JEI and REI (Rowen: "this NEEDS to support JEI + REI + Jade + Have a createive menu")
- The mod has its own creative tab, "End Dimension Overhaul": every item in registration order, each Void Enchantment, and the End's potions as potion, splash, lingering, tipped arrow and Potion Clump. Items also stay in the vanilla tabs they fit. A game test checks every mod item is in it.
- JEI and REI (both optional, compile-only): each End item with a mechanic gets an information page saying what it is for and where it comes from (`info.endoverhaul.<item>` in the lang file, 37 pages; compat/EndInfo is the shared list). Both keep their overlays off the ender chest's Relay panel. Checked in the client with JEI loaded (`-PwithJei` adds it to dev runs).
- Crafting, smithing and brewing recipes already show in both viewers on their own (they are data recipes and vanilla brewing mixes). The End Brewer's one-ingredient brewing and the Ingestor's cultivation are explained on their pages, not as recipe categories; a category can come later if wanted.
- Fixed on the way: the Ingestor spawn egg had no item model; the Tuning Fork tooltip said the gate holds the material (it goes in your other hand). The tab leaves out lone gate halves (Tether, Severed Tether, Broken Rift Gate) and the Well Heart; JEI lists each Void Enchantment and Potion Clump kind separately.
- The Ingestor now accepts a Shelf Crystal as a seed, as the plan says (it was missing from the seed tag); its liquid turns pale teal.
- Jade was already supported (compat/JadeCompat). EMI later.


## 2026-12-15: Decaying Cities keep their shulkers, cracked or shellless (Rowen: decaying cities should still have shulkers, with cracked shells or none; research/end-ecosystem-blocks-v2-2026-12-15.md)
- A Decaying City's shulker markers spawn again. Each rolls `shellless.decayingCityShellless` (0.5): a Shellless Shulker, already shed, or a shulker with a cracked shell. Both are persistent city creatures. The scuffed floor and the loose shell were left out (no loose items in decaying cities, per docs/10).
- A cracked shell is the same shulker with the same behaviour (its aim is already poor outside domains, and in the Wastes it sheds now and then, as built). It carries a saved `cracked_shell` attachment, and each player who starts seeing it is told, so the client draws a cracks overlay on the shell (its own render layer, using the shulker's z-offset render type or the cracks sink behind the shell). Checked in the client tour (`cracked-shulker` stop).
- Smoke: a Domain City's shulkers are never cracked and it has no Shellless; a Decaying City has some of either, and every shelled one is cracked.
- Review: a Shellless one only where the floor under its marker survived decay (it walks; a shelled one clings anywhere). A cracked shulker drops a Cracked Shulker Shell, not a whole one, so Decaying Cities don't hand out Domain vault keys (two cracked still make one whole). Accepted as they are: a cracked shulker's bullet-clone is whole (vanilla copies only the colour), a Domain City that decays at runtime keeps whole-shelled shulkers (they meet their fate through Destabilisation), and on Peaceful the Shellless, being monsters, are gone.

## 2026-12-15: the large Void Drifter is ridden like a horse (Rowen's playtest: "like the Happy Ghast", bigger hitbox, horse-style riding, jump/rise and sprint, maybe a fling to land)
- Whoever sits on a large Drifter steers it with the movement keys and turns it toward where they look. Chorus Fruit on a Stick is no longer needed to steer; it still gives a burst, as on a strider. Backing up is slow.
- Sprint works while riding (`drifters.sprintFactor` 1.6).
- Jump charges a leap like a horse's jump bar (`drifters.leapPower` 1.0 = about 6 blocks up, `leapForward` 0.9). Even a tap leaves the tears. It only leaps from the tears. A leap that comes down low over solid ground (sturdy ground within 2 blocks under its middle and both flanks, so a lone pillar or bridge does not count) throws the rider ashore (`flingSpeed` 0.8, with a moment of Slow Falling so the landing doesn't hurt), and the Drifter arcs back to where it took off, so it is how you get from the sea onto an island's edge without stranding your mount. Large Drifters breed within their width + 1 of each other (they push each other apart at about their width).
- The large hitbox is now 4 x 1.4 (was 2 x 0.8), closer to the model drawn at three times its size; the small one is 1.4 wide. A large Drifter no longer fits through gaps narrower than 4 blocks.
- Not done: true flight like the Happy Ghast. The Drifter is the End's fish and its boat; the Elder Wyrm idea covers vertical flight in domains, and Rowen wants no duplicate mounts.

## 2026-12-15: the Lith, slice 1 (Rowen: "a fantastic idea", but killable, aimable and timetabled, with 5 to 10 variants)
- Built: lanes, the Lith itself, killing it, regrowth, and its 8 variants. Moorings (compass retargeting, redstone hold, comparator, bell call) are the next slice.
- Lanes are found at runtime, not in world gen: now and then (`lith.findChance` 0.05 a second per player) the game walks out from a loaded island near a player to its shore, across the gap to the next island, and keeps the lane if the gap is 24 to 160 blocks (`minGap`, `maxGap`), the ends differ by at most 24 in height (`maxClimb`) and the whole way is clear for a 5-wide body. Lanes are outside the living domains only, at most 3 per 512-block region (`perRegion`, `regionSize`), and never with ends within 24 blocks of another lane's. Each end sits 3 blocks off its shore with the Lith's back flush with the ground, so you step on and off.
- The lane lasts (saved data `endoverhaul_lith_lanes`); the Lith entity is only its view near a player (`viewRange` 112) and is never saved in a chunk. Its position is a pure function of the lane's clock (LithPath, unit tested): crosses at 0.1 blocks a tick, waits 400 ticks at each end (`speed`, `pauseTicks`). A Lith whose way gets built across stops and waits (its clock is held) until the way is clear.
- Riding: right-click to sit, two seats, nobody steers.
- Killing: 100 health, armour 4; anything but a pickaxe does a fifth of its damage (`otherDamage`). Brought down mid-gap with riders aboard, it limps to the nearer end at half speed and crumbles there. Drops 24 to 40 end stone plus its variant's blocks (chorus fruit, amethyst shards for the Shelf kind since Drift Crystals don't drop loose, crying obsidian, Void Tendrils, end stone bricks, purpur, obsidian) and 30 to 50 XP. No new material.
- Regrowth: the lane grows a new Lith after 5 in-game days (`regrowDays`), small, reaching full size over a day (riders only once full grown).
- Variants (8): Bare, Grove (chorus crown), Shelf (amethyst clusters standing in for crystal shards), Pooled (crying-obsidian hollow), Kelp (trailing Void Tendrils), Carved (end stone bricks and carved stone on its flanks), Ruin (a purpur pillar stuck in it), Pocked (craters and obsidian scars). Picked from the biome at one end (Grove, Margin, Shelf, Kelp Forest), else Pocked in the deep Wastes and now and then Ruin.
- Look: drawn from real End blocks (client/LithRenderer), not a GeckoLib model, so it reads as a piece of the End that moves; a slow heave stands in for breathing. If a proper model is made later it replaces the renderer.
- Admin: `/endoverhaul lith find` looks for a lane near you and puts its Lith down.
- Safety (review): getting off at an end puts you on the shore beside it; a Lith that crumbles, is discarded or loses its lane first sets its riders on the nearer shore, and its drops and XP land there too (XP still goes to whoever brought it down, even after a long limp). A Lith brought back with a rider who logged out on it keeps its lane and the other copy goes. `/kill` still kills a limping Lith.

## 2026-12-15: Lith Moorings and Worn End Stone (the Lith's timetable, slice 2)
- Worn End Stone: end stone rubbed smooth, one to one on a stonecutter. The dragon can't break it (dragon_immune) and no mob spawns on it by the natural spawn rules (SpawnPlacementCheck); the mod's own End spawners (Grazers and Wyrms above the ground, the Peeled and the Hollow on it) refuse a spot whose ground below is Worn End Stone. World-gen patches in the Roost are not done.
- A Lith Mooring is a vanilla Lodestone with Worn End Stone on its four sides, so a vanilla Lodestone Compass links to it. Moorings are registered when built (with who built them) and forgotten when broken.
- Retargeting: use a Lodestone Compass linked to a Mooring on a docked Lith. The end it is docked at stays; the other end moves to the open void beside the Mooring's shore (walking from the Mooring toward the kept end to the first open column), if both ends stay within `lith.homeRange` (256) of the lane's home, the new lane is 8 to maxGap+16 long, climbs no more than maxClimb and the way is clear (chunks on the way are loaded for the check). Only while docked: retargeting a Lith mid-gap would make it jump, so it says to wait. On a PUBLIC server only the Mooring's builder can point a Lith at it. Each refusal says why on the action bar.
- Timetable: while a Mooring's Lodestone has a redstone signal and its Lith is docked there, the Lith waits (only while the Mooring is loaded). A comparator reading a frame block gives 15 while the Lith is docked at that Mooring and 0 while it's away. A bell rung within 8 blocks of a Mooring calls its Lith: if it waits at the far end it leaves at once; if it's crossing it finishes the crossing as usual.
- Review: a retarget checks range before loading any chunk and is limited to one try a second per player; a dock within 8 blocks of another lane's end is refused. Worn End Stone is also wither-immune, and its tooltip says spawners stop working on it. A Mooring keeps its first builder.

## 2026-12-15: the Tear Frog and the Tear Cube (research/end-ecosystem-blocks-v2-2026-12-15.md, "New mobs: the Tear Frog and the Tear Cube")
- The Tear Frog is a vanilla frog underneath (it extends Frog): the same model, brain, hops, long jumps and tongue. It eats what frogs eat, so the Tear Cube joins `minecraft:frog_food` and only the small cubes are taken (vanilla's own size-1 rule). Endermites aren't frog food, so they're left alone with no extra code. It swims in void tears (water-like movement there, rising to the surface) and keeps a vanilla frog's fall-damage reduction.
- Three colours by where it spawns: violet in the Chorus Grove, teal in the Void Kelp Forest, pale everywhere else. A Tear Frog that eats a small Tear Cube leaves a Void Froglight of its colour (dropped as an item, as vanilla's froglights are). A vanilla frog that eats one leaves the pale one (and a Tear Frog that meets an Overworld slime or magma cube eats it as a temperate frog would); a small cube killed any other way drops a Bottle of Void Tears now and then (`tearPond.bottleChance` 0.1). Larger cubes drop nothing; they split. The frog drops only XP.
- Void Froglights: three pillar blocks copied from the Ochre Froglight (light 15, same hardness and sound), any tool. Textures are the vanilla froglight's pattern recoloured per variant; the frog and cube textures are the vanilla frog and slime recoloured into dark glass with void specks (Enderman-violet eyes) and dark violet tears round a black core.
- Breeding is on Chorus Fruit, since there are no Tendril Pods yet (swap the food when they land). Chorus Fruit also tempts them (their own tempting sensor). The frog brain's love-making only looks for vanilla frogs, so a Tear Frog in love walks to a mate within `breedRange` (8) itself. The young is a new grown frog of a parent's colour, kept like a tamed Drifter. **No frogspawn or tadpoles:** a frogspawn block in void tears, a tadpole entity and a Bucket of Void Tears tadpole are a block, an entity and an item more for the same result; left for later if wanted.
- Ethereal: a wild Tear Frog fades when no player is near (a vanilla animal would stay); bred, named or leashed ones are kept. Cubes despawn as monsters do.
- The Tear Cube is a slime underneath (it extends Slime): hops, bites from medium up, splits when killed (2 to 4 pieces of half the size). Two cubes of one size that touch merge into the next size up, 1 to 2 to 4 (`mergeCap` 4), once each has waited `mergeCooldown` (100 ticks) since it spawned or merged. Split pieces wait `splitCooldown` (600), or a killed cube's pieces would fold straight back together. A merge keeps persistence and a name if either had one. It stands on void tears (as a strider on lava), so it hops across pools, and bounces `fieldBounce` (1.3x) higher in a Drift field on top of the field's lower gravity (which already softens its landings).
- Not built: the cube's sideways "shift" hit (2 to 4 blocks through open air, never off an edge). It needs its own edge-safe stepping (open air only, stopping short of any drop), so it's its own small change.
- Spawning (TearPondSpawner, like the Drifter spawner): every `spawnInterval` (200 ticks) per player in the End, up to `spawnTries` (8) columns within `spawnRange` (48) are checked for a column whose top is void tears with air over it. A pool in `cubeBiomes` (Wastes, Kelp Forest) gets a lone cube on its surface (`cubeChance` 0.25, `cubeCap` 2); one in `frogBiomes` (Wastes, Kelp Forest, Grove, Shelf) gets `frogGroupMin` to `frogGroupMax` (2 to 3) frogs on dry footing within `rimReach` (3) blocks of it (`frogChance` 0.5, `frogCap` 4). Loaded, entity-ticking chunks only, and the usual spawn-position checks (so Worn End Stone refuses them).
- Models are vanilla's (FrogModel stretched long and narrow, SlimeModel); a GeckoLib model with sit, leap, swim, tongue / hop, stretch, split can replace either renderer later.
- Spawn eggs, the froglights in the creative tabs, one-line tooltips, and JEI/REI info pages for the frog, the cube and each froglight. Game tests: a teal frog eats a small cube and leaves a teal froglight; only small cubes are frog food and Endermites aren't; two touching cubes merge to size 2; a killed size-2 cube splits into pieces that wait to merge; two frogs in love make a kept frog of their colour and no frogspawn; the spawner finds a pool and its rim.
- Review fixes: a killed Tear Cube always splits into exactly two (vanilla's 2 to 4 pieces made merge-then-kill multiply cubes and froglights); merging keeps both cubes' wounds instead of healing; cubes don't spawn on Peaceful; leashed, ridden or riding cubes never merge; Tear Frogs pass their spawn rules on dark, grassless rims (vanilla frog rules want light or grass, so none spawned in the End).

## 2026-12-15: Drifters follow a Lith's shadow (plan: "Drifters gather under a Lith's shadow and follow it along its lane")
- A wild, unridden Drifter that isn't looking for a mate steers toward the point under the nearest live Lith above it within `drifters.lithShadowRange` (48 blocks across, any height above; 0 turns it off). It keeps checking every tick it has one, and wanders as before once the Lith has gone. Shores and walls still turn it back, so it never beaches chasing a Lith over an island.
- Checked by a game test (a Lith 20 blocks east turns a Drifter east); no tour, as nothing visual changed beyond where Drifters drift.
- Review: wild ones only (not leashed or bucket-released); a shore turn-back holds for 80 ticks so a Lith over an island can't pull the Drifter back into the shore; Liths are looked for once a second, not every tick.

## 2026-12-15: large chorus trees, Chorus Pith and the chorus wood set, Chorus Litter (research/end-ecosystem-blocks-v2-2026-12-15.md, build order step 1; docs/12 "large amethyst-cored chorus trees")
- Large amethyst-cored chorus trees (chorus/ChorusTreeFeature) generate in Chorus Groves only, one roll per chunk, likelier toward the Eyrie (`chorusWood.treeChanceCenter` 0.12, `treeChanceEdge` 0.05), on End Stone with a level footing. A trunk of Chorus Pith 10 to 15 tall (`treeHeightMin`, `treeHeightMax`), 5 wide for its lower 60% and 3 wide above. Its base hides a geode (`treeCoreHeight` 5): an amethyst floor and roof, a cluster on the floor, a hollow, and walls of amethyst with Budding Amethyst (`treeBuddingChance` 0.3, at least one always), sealed in Pith. You chop in from the side to reach it, and the budding walls keep growing buds into the hollow, so a tree is a renewable amethyst seam once found. The crown is 3 to 4 arms of Chorus Wood out and up (`treeArmsMin`, `treeArmsMax`, `treeArmReach` 4) each tipped with vanilla chorus (`treeChorusSpread` 3), plus chorus on the trunk's top, roots of horizontal Pith at the foot and litter round it (`treeLitter` 14). Trees stay world-gen only, as decided earlier: Pith is a finite haul per grove.
- World gen stays thread-safe: the tree uses only the seed's lattice and the region being decorated; its centre is kept 4 blocks inside its chunk and nothing reaches more than 7 out. It is listed in the chorus_grove biome's vegetal step before the grove's chorus.
- Chorus grows on Chorus Pith (and its wood and stripped form) as it does on End Stone (NeoForge's canSustainPlant), which is what holds the crown's chorus on, and lets a player plant chorus on a Pith floor.
- The wood set, as the spec lists it: Chorus Pith (the log), Stripped Chorus Pith (an axe), Chorus Wood, Chorus Planks, stairs, slab, fence, fence gate, door, trapdoor, button, pressure plate. No stripped wood (not asked for), no sign or hanging sign (a screen), no boat. Oak's shapes, sounds and strengths; doors open by hand. Pith and Chorus Wood are in `logs_that_burn` (so `logs`), planks in `planks`, and each shape in its `wooden_*` tag (block and item), so sticks, tables, chests, tools, charcoal, campfires, axe mining and fuel all work as with any wood. Burns like oak.
- Chorus Litter: a carpet-thin layer, four rotations. Breaking any chorus plant block (vanilla's or Stabilised Chorus's) may drop one, through a global loot modifier: `litterDropChance` 0.2, `litterDropChanceDomain` 0.4 inside an active domain. World gen lays it on bare End Stone beside chorus in every End biome after vegetal decoration, thickest in Groves (`litterGenChanceGrove` 0.35, `litterGenChanceElsewhere` 0.1). It burns like a stick (`litterBurnTicks` 100, from config) and composts at 30% (the compostables data map, the one number kept in data, as vanilla keeps it).
- Chorus Bale: nine litter, a hay-like pillar, axe-mined. It crafts into four Chorus Planks and, being in `logs_that_burn`, smelts into charcoal, the End's renewable torch fuel. It is also in `logs` as a result (campfires take it). It does not unpack back into litter.
- Textures are drawn by a script in the End palette: pale lavender fibrous Pith with darker chorus-purple rings on the ends, a lighter, smoother stripped form, muted lavender-grey planks near purpur, chorus-bud windows in the door, dark chorus cords on the bale. JEI/REI information pages for Chorus Pith, Chorus Litter and the Chorus Bale; one-line tooltips on every item.
- Tests: game tests for the trunk and geode, axe stripping and chorus on Pith, litter from broken chorus and litter needing ground, litter fuel, compost, bale, planks and charcoal, and planks in vanilla recipes and tags. Smoke: a tree with its geode in a tree chunk near the spawn cluster's Eyrie (only chunks the seed's roll picks are loaded).
- Not done: the Chorus Crawler and its hive (next in step 1), Wyrms in the crowns (step 13), and a client screenshot tour of the tree.
- Review fixes: the trunk's ground layer replaces only End Stone (never a structure or a neighbour's chorus), and trunk cells never cut a neighbour's chorus; litter only rolls columns whose look-around lies in their own chunk, so it never depends on which neighbour decorated first; Stabilised Chorus counts as chorus for litter.

## 2026-12-15: EMI support (Rowen: JEI, REI, EMI and Jade)
- compat/emi/EndEmiPlugin, found by EMI's `@EmiEntrypoint`, mirrors the JEI and REI plugins: an info page per End item from compat/EndInfo, Void Enchantments and Potion Clumps listed per kind (component comparison), and the ingredient panel kept off the ender chest's Relay panel. Compile-only API dependency (`dev.emi:emi-neoforge:1.1.24+1.21.1:api`); `-PwithEmi` puts EMI in the dev client.
- Checked in a dev client with EMI: the plugin loads with no errors. EMI flagged three item tags without names; they now have lang entries.

## 2026-12-15: The First's roles (research/end-ecosystem-blocks-v2-2026-12-15.md, "The First: roles")
- The Mender mends a Broken Rift Gate (or a worn half) when you use the gate on it with a bottle of First Liquid anywhere in your inventory: the bottle is spent (the glass comes back), the wear is cleared, the same repair the XP Altar makes for its eight sculk. No levels are charged (the altar charges none either). It won't while mourning, and creative players pay nothing.
- The Wayfinder takes a Bottled Void Mote (the glass comes back) and walks you to the nearest Lattice Gate within `first.wayfinderRange` (4096, the same reach as its village's marker stone). It walks in steps toward the gate, stops and turns to wait when you fall more than 14 blocks behind, and where there is no ground to walk (the void between islands) it phases across toward the gate, but only with you within 24 blocks. It gives up if you go 96 blocks away or after `first.wayfinderEscortTicks` (two days), and once there (or given up) it phases home to its well. With no gate in reach it flickers and keeps the mote.
- The Gatherer gathers stray XP orbs within `first.gathererRadius` (32) of its well: an orb is stray once it has lain `first.gathererOrbAge` (2400 ticks, two minutes) with no player within 8 blocks, and never if it was a player's death drop (orbs appearing beside a dying player are tagged). It walks to the orb, takes it (a brighter green shimmer at its hands while it carries), walks back and pours it into the well in a visible stream of green. A village with a Gatherer halves its well's rest after a Bottle o' Enchanting. A Gatherer that dies drops what it carried.
- Two new well offerings, by item tag so the blocks' own PRs can join them: `#endoverhaul:first_welcome_offerings` (bleached coral) is taken with no gift and pleases the First (`first.bleachedCoralGenerosity` 0.25 for `first.bleachedCoralTicks`, half a day): a domain died, their space came back. `#endoverhaul:first_recoil_offerings` (living coral, the coral block, Breathbloom and living fans when they exist) makes them recoil: each First flickers and draws back a few blocks, the item floats back, and the village is cooler (`first.recoilGenerosity` 0.4 off for `first.recoilTicks`). Both need the Wellkeeper at the well, like every offering.
