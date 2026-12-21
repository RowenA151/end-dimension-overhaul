// Pages for the intro area: BOOK.add(chapter, [{title, html}, ...]) using the kit in window.CK.
// Chapters: Where it stands, Design philosophy, A first session, Scale and geometry. Current at main PR 335 (Dec 20, 2026).
{
const {I, BI, tb, st, fig, pfilm, pfig, mfig, mobPage, film, lbars, btn, th, ent, bars, blk, web, tip, steps} = window.CK;
const story = s => `<p class="story">${s}</p>`;

// ---------------------------------------------------------------- Where it stands
window.BOOK.add('state', [
{title:'Dec 19: the maybes finish, the gates go', html:`
<h2>After pull request 288 ${st('Built')}</h2>
<p class="lede">The pages before this one run to PR 288. These pages carry on to PR 335, as of Dec 20, 2026. First, Dec 19: Rowen’s last design answers were built and the Lattice Gates were cut.</p>
${tb(['PR','What it did'],[
['291','Young dragons and dragon ages. An old wild dragon raises one or two young on islands at the rim of its domain, each with a small domain of its own. They glide, perch and flee, never fight; hurting one sends the parent after you. Dragons age in steps (size, speed, breath, a darker scarred hide), and a resummoned dragon starts young'],
['292','The Breath Fen: low misty hollows in big islands, anywhere in the End, lush near a living dragon and ash-grey and silent where none lives'],
['293','First-sight built, with Starsight folded into it: the First enchant a spyglass for a First Trinket. A player-placed End Crystal powers a placed Drift Crystal'],
['294, 301','The Ribbons’ crumbled edges, half again as wide, with rubble lumps that read as rock'],
['297','Ridden Void Drifters cruise at about 8.5 blocks a second and keep their speed through a leap'],
['299, 303','The Elder Wyrm as one smooth serpent; the Custodian’s mask in aged stone'],
['300, 304','Iris shader packs: the storm deck, the void shade, the dome edge and First-sight drawn after the pack'],
['302, 305','The nest hill as a massif: a cliff side, a long skirt, a sub-peak, buttresses and wandering ledges'],
['306','<b>Lattice Gates cut.</b> Their stones became the arrival court beside every satellite’s arrival room. Tear pockets went with them'],
['296, 308','No Relay plots in Overworld villages and no scaffolding at the pillagers’ camp; smoke and test fixes']])}
<p class="small">Every one passed its game tests and the smoke test on several seeds before merging, and each was reviewed by a separate agent.</p>`},
{title:'Dec 19–20: the gameplay audit', html:`
<h2>Making every mechanic pay its way ${st('Built')}</h2>
<p class="lede">Then Rowen asked for a gameplay audit: anything a player could never find, or that gave nothing back, got a reason to exist. These landed through Dec 20.</p>
${tb(['PR','What it did'],[
['309','The First’s table: Dragon Scales, Hoard Crystals, Shelf clusters and End Crystals are offerings with their own gifts. Goat horns, note blocks and a jukebox sway a well. The First mend a worn Rift Gate set near their well'],
['310','A young dragon fed a Grazer Flank by a crouching player calms and sheds a Wing Membrane. A Wyrm Egg you set down hatches a tended Wyrm that stays home and sheds for Breath Gel'],
['311','A placed Drift field holds Suspended End Stone and grows Shelf buds for XP; a Hoard Crystal beside it or a Lift Pad is a slow XP battery'],
['312','Fed Scutters dig up finds, Void Froglights lure motes, frogs eat small Drifters'],
['313','An End advancement tab, “The First’s Home”: 42 advancements counting its root and Surveyed, with custom triggers'],
['314','Dragons fight fair: any attack wakes them and is blamed on someone, unowned blasts hit softer, and health and rewards grow with every fighter'],
['315','The Keeper hunt: a Keeper’s Survey in every Threshold Stronghold chest, a Threshold Key and a vault Rift Gate for each fighter'],
['316','Every extra gate says where it leads; a blue-lit Keeper’s waystone at about a third of satellites; no crying obsidian at chained gates'],
['317','The <b>Wayfarer’s Guide to the End</b>, the in-game guide book, and seven creative tabs'],
['318, 319','The Elder Wyrm turns back at the breath’s edge instead of carrying you into the void; the Custodian and the Aberrants hunt fairly in company'],
['320','Nothing generated is empty: barrels and survey books in the stronghold, a reliquary vault in Rift crypts, and an Eye of Ender ringed by four Architectural Fragments and four Shelf Crystals crafts a Drifting Ender Eye']])}`},
{title:'Dec 19–20 in 3D', html:`
${pfilm('intro_dec20','Six of the Dec 19–20 changes as short films: the Keeper hunt, the arrival court, a Drift field at home, a young dragon fed by hand, a fed Scutter digging, and a dragon fight with friends. Pick one; drag to turn the camera.')}`},
{title:'What Dec 20 added', html:`
<h2>The weak-spots work, Dec 20 ${st('Built')}</h2>
<p class="lede">Rowen asked for every weak spot and open item to be fixed. Ten pull requests landed on Dec 20, after the gameplay audit: a way into the Lattice you can walk into, Rift Gates that never strand a new player, and every thin biome given a reason to visit.</p>
${tb(['PR','What it did'],[
['321','<b>Economy.</b> A well drinks at most 3 Hoard Crystals and 6 Shelf Crystal Clusters a day (the rest float back), so an XP farm can’t turn into First Liquid without end. Packed Breathbloom beds share 8 blooms’ worth of XP between them. Blooms pay every 4 minutes, the Roost trail 4 XP: standing under the dragon pays more than a safe bloom patch again (288 against 240 XP an hour). Wyrms give 3 XP, a Lith 30 to 50, and a Wing Membrane crafts into 2 Phantom Membranes'],
['322','<b>Thin biomes get finds and threats.</b> Wayfarer’s urns (a Decorated Pot by a small cairn, its own loot per biome) in the Margin, Kelp Forest, Ribbons and Duskcap Forest. Aberrants walk into the First Margin, Shellless Shulkers sit on the Crystal Shelf, Seam Crawlers come up under dark Duskcaps, the Peeled and the Hollow walk the Ribbons, and Tear Cubes live in an alive fen’s pools'],
['323','<b>Speed.</b> End chunks generate 35 to 55% faster (an exact column cache for the floor noise), and the storm deck rebuilds cheaper. Nothing looks different'],
['324','<b>Rift Gate chains only on the dragon’s side.</b> A satellite’s half is lit: one pearl to the Eyrie, no key. The Eyrie half won’t send you back until the dragon dies or a Threshold Key frees it; the Eyrie’s lit portal always takes you home'],
['325','<b>Into the well.</b> Step into a full First well and you sink through the Lattice to another; the well stands dry for a day. Lattice trips became a 2-second hold and one flight of 8 to 16 seconds, and only a fresh crouch takes you out'],
['326','<b>Well roads.</b> An unaimed trip goes 768 to 3,072 blocks toward a well the way you face, never straight back, and the action bar says which way and how far'],
['327','This book, ten times over, current to PR 320'],
['328','<b>Patch edges fade.</b> Obsidian and Duskcap patches thin out over their last 24 to 30 blocks instead of stopping on a line; Duskcap and Fen patches are bigger'],
['329','<b>The First’s quarries.</b> Terraced obsidian pits in the Obsidian Wastes, with a Cracked Vault in the bottom face and a Peeled to keep it'],
['330','<b>Smoke fixes.</b> Relay shrines keep 64 blocks off every arrival room, court and waystone (<code>relay.satelliteClearance</code>); a wide Seam Crawler fits beside a Duskcap stem; quarry floors always stand on rock. All eight smoke seeds pass']])}
<p class="small">Every one passed the game tests (643 at the end of the day) and the smoke test, 87 checks on each of eight seeds.</p>`},
{title:'What Dec 20 added', html:`
<h3>Into the well, and down the road ${st('Built')}</h3>
<p>Rowen asked how to get into the Lattice now, and answered it: “it was supposed to be walking into the First Liquid”. So it is. Stand in a full well’s liquid (or on its Heart) and you sink for a second and a half: sculk souls rise, the well sounds, you are held slow and the action bar says where it is taking you. Crouch or step out and it stops. A well takes you only once a day, because the liquid goes with you; the First don’t count that as a draining, since they travel the same way.</p>
${tb(['Trip','Before Dec 20','Now'],[
['Way in','A Sealed First Liquid, drunk in the End','Step into a full First well; the Sealed liquid is the portable version'],
['Unaimed, to','The nearest well 128+ blocks off (a median hop of 225 blocks; 62% of wells led straight back)','The well road: 768 to 3,072 blocks, the way you face within 35°, never the well you last sank into'],
['How long','Speed built to 1,024 blocks a second or a third of the way a second, so a well hop was over before the Lattice was drawn','A 2 s hold once your game has drawn the Lattice, then one flight of 8 s plus 0.25 s per 1,000 blocks, at most 16 s'],
['Landing at a well','On top of its Heart','On its rim, 4 blocks out on the side you came from'],
['Leaving early','Hold crouch 3 s (a crouch held from before counted)','Hold crouch 3 s, begun inside the Lattice']])}
<p class="small">New advancement: Into the Well. Config under <code>firstWells</code> (<code>entrySinkTicks</code> 30, <code>entryCooldownTicks</code> 200, <code>entryEmpties</code>, <code>entryLandDistance</code> 4, <code>roadMinHop</code> 768, <code>roadMaxHop</code> 3,072, <code>roadConeDegrees</code> 35, <code>roadSkipLast</code>) and <code>latticeTravel</code> (<code>holdSeconds</code> 2, <code>flightMinSeconds</code> 8, <code>flightSecondsPerThousand</code> 0.25, <code>flightMaxSeconds</code> 16).</p>`},
{title:'The well road, as a film', html:`
${film('intro_wellroad','The well road from above, to scale: the rings at 768 and 3,072 blocks, the 35° fan the way you face, a step into the well, the trip, and the way on that never leads straight back.')}`},
{title:'What Dec 20 added, later', html:`
<h2>The way out, the road shown, wells that age ${st('Built')}</h2>
<p class="lede">Later on Dec 20 the weak-spots work reached the First’s wells: a way out of the domain, a Lattice ride that shows the road, and wells that show their age.</p>
${tb(['PR','What it did'],[
['331','This book, current to PR 330'],
['332','<b>The way out of the domain.</b> A Drifting Ender Eye looks out to 12,288 blocks, so the Eyrie Vault’s eye finds a well 7,000 to 8,000 blocks off; the vault adds a Sealed First Liquid; and about a third of satellites get a <b>Well gate</b> to a First well’s rim'],
['333','<b>The Lattice shows the road.</b> Passing wells are drawn as small teal figures that rise, sweep past and sink. The far end shows a star for each sign near it: “First Margin well, by an End City”. Look at a passing well and jump to come out there (twice a trip at most)'],
['334','<b>Wells of three ages.</b> Border wells near a domain are failing, old wells deep in the Wastes are grand with a reliquary vault. Every one can still be entered'],
['335','<b>Test fixes.</b> The 27 GeckoLib creatures send animations only to players with GeckoLib’s channel (<code>SafeGeoEntity</code>); a well’s footpaths and fallen pillars keep off its cairns']])}
<p class="small">650 game tests and 88 smoke checks pass at day’s end.</p>`},
{title:'What Dec 20 added, later', html:`
<h3>The way out of the domain (PR 332)</h3>
<p>Before, the dragon’s reward could hang still in your hand. The Eyrie Vault’s Drifting Ender Eye looked for a well within 4,096 blocks of where you stood, and a domain’s wells are all farther than that. Now the eye looks on, in rings half again as wide each time, out to <b>12,288 blocks</b>. It checks only seeded sites and loads no chunk. When the well is past 4,096 blocks, the action bar says so. The vault also always gives one <b>Sealed First Liquid</b>, and with no star aimed and no well road it carries you to that far well. The End Rod Wayfinder keeps its short reach.</p>
${tb(['Well gate','Default'],[
['Which gate','A satellite’s farthest extra gate, if it is not a Keeper’s, at <code>riftExtras.wellChance</code> 0.5 (about a third of satellites)'],
['Planned far end','<code>wellBeyond</code> 40 blocks past the domain’s edge, along the satellite’s bearing'],
['Set on first use','On the rim of the nearest standing well within <code>wellSearch</code> 3,000, 4 blocks from the Heart on the side facing the satellite, never in the basin. A miss is saved and tried again'],
['The waystone','A sculk ring and a two-high First cairn with an End Rod pointing out. Jade says “Leads out to a First well”']])}
<h3>Wells of three ages (PR 334)</h3>
<p>docs/07 always said wells decay toward domains; now they look it. A <b>border</b> well, under 1,250 blocks past every domain’s edge, is failing: half its rim gone, tears standing near, rubble to sift. An <b>old</b> well, 5,500 blocks out or more, is grand: a stepped plinth, four to six First columns and a reliquary vault that opens once per player, and offerings there are a step kinder. Every one keeps its basin and Heart. The page The well and its ages, in the Wastes chapter, has the numbers.</p>`},
{title:'Turning aside in the Lattice, as a film', html:`
${film('intro_divert','A trip from above, to scale: the passing wells within 1,200 blocks rise and fall as you go, the far end shows its signs, your gaze holds on a nearer well, and a jump bends the trip to its rim.')}`},
{title:'The second playtest, then and now', html:`
<h2>Rowen’s second playtest, four days on</h2>
<p class="lede">Rowen played on Dec 15 and the fixes landed on Dec 16 in PR 144. Most still stand. Where later work changed a fix, the right-hand column says how it plays at PR 320.</p>
${tb(['Fix','Then (PR 144)','Now (PR 320)'],[
[I('breath-gel','Grazer orbs'),'Three orbs; pop one for a Breath Bulb that crafts Dragon’s Breath','Still three orbs, a 10 s flight after the second, 5 min regrowth while fed. A popped orb now drops <b>Breath Gel</b>, a brewing base; Dragon’s Breath comes only from the dragon (PR 262)'],
['Drifter leap','Rises about 13, carries about 32','A full breach clears about 110 blocks, from the sea at Y −56 up onto the islands, and carries about 60 (PRs 227, 297). The fling ashore and 3 s of Slow Falling stay'],
['The void','A dark violet star field','A near-black shade with no stars by default: the void reads as vanilla’s again (PR 227)'],
['The storm deck','Cells cross in a day to a clear eye','Cells drift in over three days, with no clear eye; up to 80,000 per domain (PR 229 on)'],
['Sky lights','Each light a 4 to 7 star figure','Every Rift Gate is one star, gates within 256 blocks merge, near stars join into constellations; faint by eye, named through First-sight (PRs 238, 261, 293)'],
[I('breathbloom','Breathblooms'),'Power 15 at the centre to 1 at the edge','The same, and they now hold XP and let it go near a player or on redstone (PR 233)'],
['Grove floor, nests','Breath Moss, Grove Sprouts, Chorus Nests','Unchanged; the Grove itself is now noise pockets inside a domain (PR 246)'],
['The First','Buildings on the surface','No villages of houses: they live round a well that is their portal (PR 245)']])}
<p class="small">The next page plays seven of these as films, drawn as the mod is today.</p>`},
{title:'The second playtest in 3D', html:`
${pfilm('intro_fixes','Seven of the second playtest’s fixes, as they play at PR 320. Pick one; drag to turn the camera. The Grazer and the Drifter are the mod’s own models.')}`},
{title:'By the numbers', html:`
<h2>What is in the mod today</h2>
<p>Counted on main at PR 320, Dec 20, 2026, from the language file’s names, the world-gen folders and the sources. The first playtest’s fix page counted 68 blocks and 19 creatures.</p>
${bars([['Blocks',149,'149'],['Items',80,'80, 26 of them spawn eggs'],['Creatures',30,'30'],['Advancements',42,'42'],['Structures',11,'11'],['Biomes',10,'10'],['Status effects',9,'9'],['Enchantments',5,'5'],['Creative tabs',7,'7']])}
<p>Around them: 219 recipes, 250 sound events, 216 recipe-viewer info pages, and a guide book of 13 chapters and 221 pages that reuses that same info text.</p>
<h3>How it is tested</h3>
<p>Pure logic (the cluster lattice, scale maths, the sky’s merging, the nest massif, Ribbon rubble, Keeper rules, the Lattice trip’s easing) has 421 JUnit tests in 96 files that never touch Minecraft. 740 game tests build small worlds on a headless server and check that each mechanic really happens. The smoke test then starts a real server on fresh worlds with eight fixed seeds and walks the End. The screenshot tour flies a client through the same world, now also with Iris shader packs and with C2ME, so a change that looks wrong is caught as well as one that breaks.</p>
<p class="small">Every number in this book is a config value. Lattice and scale values are read once at start-up, before any world loads, because changing them moves every cluster.</p>`},
{title:'Everything in one cluster', html:`
${pfig('intro_map','A cluster as a map, not to scale: the Eyrie and its Spire, satellites with their arrival courts and waystones, the domain’s dome, a wild dragon’s nest past the edge, a First well, a Keeper’s dungeon, a Decaying City, the Crystal Shelf and the Void Kelp Forest. Pick a place to fly there.')}`},
{title:'Every maybe, and every cut', html:`
<h2>What became of the maybes</h2>
<p>On Dec 16 this page listed the maybes as proposed and waiting. By Dec 20 every one was built, and a few things the mod once had were cut.</p>
${tb(['Was','Now',''],[
['The Looper','The <b>Vaulter</b>, a chorus-husk inchworm mount (PR 159)',st('Built')],
['A Peeled returning as a First','A Peeled led into a Void Well steps out a First (284)',st('Built')],
['Pinstone','Veins in cave walls; nothing teleports within 6 blocks (284)',st('Built')],
['The Elder Wyrm','Ridable, tamed with Coral Dust in breath (285, 299, 318)',st('Built')],
['The Custodian','Keeps each living Domain City’s top vault (286, 318)',st('Built')],
['The Onlooker','A drifting eye that keeps up to 50 levels (288)',st('Built')],
['Heal-spill XP','3 XP at a pillar’s foot per heal, every 2 s at most (276)',st('Built')],
['Inverted Shelf, First-sight','A biome (253, 276); a spyglass enchant from the First (293)',st('Built')],
['Lattice Gates','Cut; their stones are the arrival court (306). The Lattice itself stays: step into a First well (325) or drink a Sealed First Liquid',st('Dropped')],
['Tear pockets','Cut with the gates (306)',st('Dropped')],
['Starsight','Folded into First-sight (293)',st('Dropped')],
['Relay plots in villages','Removed at Rowen’s word (296)',st('Dropped')],
['Ore and armour upgrades, Dragonscale gear','Not today',st('Later')],
['Guarded Vaults in Dead Lattice rooms, an air biome, a higher build limit, Alex’s Mobs compat','After the current work',st('Later')]])}
<p class="small">Overcharging a mob is still open in the ecosystem doc (see Where it stands).</p>`},
{title:'Status, as a lineup', html:`
${pfig('intro_status','The mod at PR 320 as a lineup. Pick one: the old maybes, now built and standing solid; the Dec 19–20 newcomers; what was cut, as ghosts that crumble; and what is wanted later.')}`},
]);

// ---------------------------------------------------------------- Design philosophy
window.BOOK.add('philosophy', [
{title:'Choice, things and networks', html:`
<h2>The first three principles, in play</h2>
<h3>Choice over gates</h3>
<p>No part of the mod waits behind a kill. A player who never fights a dragon can still enter every cluster through its satellites, build a Rift Gate network, cross the Lattice through a First well, farm breath and scales, trade with the First and drink every potion. The kill is a fork, not a door: alive, a dragon pays out services that keep coming (XP over the Roost, a scale every perch cycle, bottled breath, Grazer herds, intact Domain Cities); dead, it pays out objects once (the Heart, Head, Wings, the vault, a pile of scales, every link on its island lit). The cost of the kill is a domain that dies where everyone can see it.</p>
<h3>Infrastructure as gameplay</h3>
<p>A Rift Gate is a block you can hold. It is found, won, mined, carried, traded, placed, cracked by moving, broken and repaired. Recall is its one rule: walk back to an Anchor and it mints a fresh Tether, which severs every older one. Nothing about a gate lives in a menu, so losing one, stealing one or leaving one for a friend are all things that happen in the world.</p>
<h3>Two parallel networks</h3>
<p>Your Rift Gates handle the local and regional trips: satellite to Eyrie, Eyrie to base, base to anywhere you have been. The First’s Lattice handles the long ones. Step into a full First well, as the First do, and it carries you, in seconds, to the star you locked through a First-sight spyglass, or with none locked down the well road to a well 768 to 3,072 blocks off the way you face. Neither network needs the other.</p>
<p class="small">The Lattice Gates that once led into it were cut on Dec 19. A well you sink through stands dry for a day, so a string of wells is a one-way road each day. A Sealed First Liquid, from a Void Well (a Heart of the Sea usually brings one) and from city and quarry vaults, does the same anywhere in the End.</p>`},
{title:'Choice, things and networks', html:`
${pfilm('intro_phil_a','Three principles as short films: the same dragon left alive and killed, a Rift Gate’s life from vault to repair, and the two networks side by side.')}`},
{title:'Reading the End', html:`
<h2>Navigation, no screens, vanilla plus</h2>
<h3>Navigation as a skill</h3>
<p>The End does not draw you a waypoint. It leaves cues for players who learn them. Breath clouds thicken toward an Eyrie, and a living domain’s edge shimmers like the inside of a dome. In the End a plain compass points at the nearest living Eyrie. The Cluster Chart shows a cluster at 32:1, and a Keeper’s Survey puts an X on a Keeper. A Drifting Ender Eye drifts toward the nearest First well, and a bottled Void Mote, shaken, feels for one too. The arrival court’s Wayfinder rod already points at one. At home the night sky is the network’s map.</p>
<h3>No screens</h3>
<p>Nothing that generates in the End opens a screen, End City chests included. Interaction is an item, a creature or a structure: you throw an offering into a Void Well, you crouch and use an Ender Relay to hand it something. Items carry a one-line tooltip that says what they do. Rowen made two exceptions: the Relay panel beside an ender chest at home, and the Wayfarer’s Guide to the End (Dec 19), a book every player is handed on first joining.</p>
${tip('Rift Gate',['eA portal pair: place the Anchor, carry the Tether, throw a pearl to cross'])}${tip('Threshold Key',['eOpens the vault behind a Threshold Keeper’s hall'])}${tip('Sealed First Liquid',['eDrink in the End to cross the Lattice to your aimed star or a far well the way you face; sneak-use unseals'])}
<h3>Vanilla plus</h3>
<p>Every mechanic should look like something Mojang could have shipped, so each one leans on something vanilla already has: End Crystals, vaults, leads, striders, piglin conversion, scutes, the sniffer’s dig. A player who knows vanilla can guess how the new thing works before reading anything.</p>`},
{title:'Reading the End', html:`
${pfilm('intro_phil_b','Navigation, no screens, and vanilla plus. Pick one; drag to turn the camera.')}`},
{title:'Consequences, austerity, ethereal life', html:`
<h2>The last three, and the scope</h2>
<h3>Readable consequences</h3>
<p>When something changes, the world shows it. Kill a dragon and its life fades out of the domain over three days. Its coral starts to bleach after two, outward from the Eyrie; its Chain Posts go inert and crumble; its Grazers shiver grey; cities that generate there ten days on are Decaying. Light a link and its star in the Overworld sky, dim while it was chained, burns brighter. Nothing needs a chat message to be understood.</p>
<h3>Austerity</h3>
<p>The End is the cold, lonely dimension. Mojang’s Sift, due in 2027, is pastel, crowded and alive; the End wins by contrast, so whimsy is cut rather than dressed up. The Wastes are mostly empty on purpose, and the void below is black again. A First well is an event. The Lattice Gates were cut partly for this: ruins that did nothing only made noise.</p>
<h3>Ethereal ecology</h3>
<p>Ambient life is computed from the world’s state, around whoever is there to see it. It appears as you arrive, is capped per player, and is never saved. Walk on and it is gone; come back and it is worked out again. Only what players deliberately keep persists: something on a lead, something tamed, a Wyrm hatched from an egg you set down, and the First. That is how a dimension this size stays cheap, and why a herd you leashed is a real thing you can lose.</p>
<h3>Scope</h3>
<p>The mod is for new worlds. A world whose strongholds or End were generated before 1.0.0 is not supported: biomes, wells, nests and strongholds all moved.</p>`},
{title:'Consequences, austerity, ethereal life', html:`
${pfilm('intro_phil_c','Readable consequences, austerity and ethereal ecology as short films. Pick one; drag to turn the camera.')}`},
{title:'The principles at work', html:`
<h2>Decisions the principles made</h2>
<p>The principles are not decoration. These calls in the decision log were made by asking which one applied.</p>
${tb(['Decision','Principle','Outcome'],[
['Crystal tempering','Choice; austerity','Cut. Void Enchantments and Overcharge already cover power past max'],
['An End ore','Vanilla plus','Hard no on anything that beats diamond or netherite. Built instead: Hoard Crystal, which drops only XP, and Pinstone, a rock that stops teleporting'],
['End City chests','No screens','No GUI. Loot comes out of vaults and urns as items'],
['The guide book','No screens','Rowen’s second exception (Dec 19): a book, never a screen in the world'],
['Offerings to the First','No screens','Thrown into the well, never handed over from an inventory'],
['The vanilla dragon','Choice','Cut. Every cluster has its own Eyrie Dragon and its own fight'],
['Grounding','Navigation; consequences','Chain Posts you can see and break, not an invisible rule'],
['Lattice Gates','Austerity','Cut: ruins nobody could open. Their stones stand at the arrival court'],
['Ambient creatures','Ethereal ecology','Never saved; leashed, tamed and tended ones are'],
['Dragons fight fair','Readable consequences','Any attack wakes a dragon and is blamed on someone; a blast nobody owns hits softer'],
['First names','Austerity','One name, “the First”, in every role']])}
<p class="small">The full reasoning, with dates and Rowen’s words, is in history/decision-log.md.</p>`},
{title:'The void must be cheap', html:`
<h2>A performance budget is a design rule</h2>
<p>A dimension eight times the Overworld is only playable if most of it costs nothing. These are build targets, checked in every milestone’s test pass, and they shaped what the mod could ask for.</p>
${tb(['System','Budget'],[
['Void chunks, most of the End','Empty air over the void-tear sea at Y −56. No features, no structure checks beyond the lattice lookup'],
['Lattice and registry lookups','Constant time: position to cluster is arithmetic on the seeded grid plus a 3×3 look round, never a search'],
['Chain Post checks','Only for fall-flying players, at most every 4 ticks, against posts indexed per chunk'],
['Ambient ecology','Spawned from registry state when observed, never saved, capped per player'],
['The sky','At most 4,096 lights sent, merged and drawn on the client'],
['The storm deck','Only cells near you are worked out; the boxes stay on the graphics card between rebuilds (PR 275)'],
['Keeper’s Surveys, wells, targets','Read from the seed and noise; they never generate or load a chunk'],
['Arrivals','Read heightmaps in the target column only; no pregeneration'],
['Distant Horizons','The End renders under DH 3.3.2 at default settings']])}
<p>World generation also has to be thread safe, because C2ME runs it in parallel (it is part of the pack since Dec 18), and it may not touch the live server level while it works. That is why the lattice is pure maths with no Minecraft types in it.</p>`},
{title:'The void must be cheap', html:`
${film('intro_budget','A player crossing the End, one square per chunk. Chunks are generated as you come; most are empty void. The lattice lookup is arithmetic, posts are checked only while you fly, and ambient life is spawned around you and never saved.')}`},
]);

// ---------------------------------------------------------------- A first session
window.BOOK.add('first-session', [
{title:'Act one: the Eye', html:`
<h2>The same session, in seven films</h2>
<p class="lede">The story on the last two pages, told again with what the mod is doing at each step, as it plays at PR 320. Each act has a page of text and a film.</p>
<h3>Act one: the Eye</h3>
${story('You throw an Eye of Ender and follow it. A few hundred blocks on it dives into the ground beside a dug-out stair, and pillagers are camped round it.')}
<p>Vanilla’s ring of strongholds is gone. The Overworld is laid out by the cluster lattice: one main stronghold at each cluster’s centre and 3 to 7 satellites (almost always 3 to 5) 250 to 750 blocks around it. Eyes of Ender, and /locate, find the nearest structure, which is almost always a satellite: a <b>Threshold Stronghold</b>. The safer door is the one players find first.</p>
<p>It is a small classic stronghold, half buried: a stair down from a gatehouse, a corridor, the survey library, a storeroom, four offshoot rooms and the portal room. Pillagers got there first. Their survey camp (two tents, a campfire, a cartography table, banners) sits at the stair’s mouth with four pillagers, a captain among them, and four more hold the rooms. One stronghold in four is the deep kind they never found: 56 blocks down, unlit, decayed and empty of pillagers.</p>
<p>The main stronghold is still out there, and its portal room has a loose Rift Gate pair and a portal straight onto the Eyrie. The Cluster Chart is how you find it.</p>
${steps([['eye','Throw','an Eye leads to the nearest satellite'],['sword','Clear','the camp and the rooms'],['chart','Read','the Chart for the main stronghold']])}`},
{title:'Act one: the Eye', html:`
${film('intro_fs_eye','An Eye of Ender leads to a Threshold Stronghold, a satellite, not to the main stronghold. Pillagers camp at its stair; cut away, it runs stair, corridor, library, storeroom, portal room.')}`},
{title:'Act two: the storeroom and the frame', html:`
<h3>Act two: the storeroom and the frame</h3>
${story('In the storeroom a chest holds two maps: one of an island cluster with a dragon in the middle, one of open void with a red X. In the portal room a frame of four green blocks already holds two Eyes.')}
<p>The storeroom chest holds the <b>Cluster Chart</b>, a 32:1 map drawn round the cluster’s main stronghold with every satellite as a dot (“The stronghold marks where the Eyrie stands; dots are satellites”), and a <b>Keeper’s Survey</b>, an End map centred on the nearest Threshold Keeper’s dungeon with a red X on its hall. A spent Void Altar is there too. Barrels hold supplies, and the map room may hold a compass, a spyglass and one of the builders’ survey books.</p>
<p>The <b>2×2 frame</b> sits on a dais between railed lava pools, beside a silverfish spawner. It takes two Eyes at least and four at most, always vanilla Eyes of Ender, and it lights with two. Frames are positional and two-way, like Nether portals: this one lands you at eight times its position in the End, and the frame in the arrival room brings you back. Frames can’t be crafted or moved.</p>
<p>There is no boss in the Overworld any more. The Keeper waits on the other side.</p>
<div class="strip">${I('chart','Cluster Chart')}${I('chart','Keeper’s Survey')}${I('eye','2 to 4 Eyes')}</div>`},
{title:'Act two: the storeroom and the frame', html:`
${film('intro_fs_vault','The storeroom chest gives up the Cluster Chart and a Keeper’s Survey. The 2×2 frame in the portal room holds two Eyes; add two more and step in.')}`},
{title:'Act three: a quiet room', html:`
<h3>Act three: a quiet room</h3>
${story('You arrive in a ruined purpur hall. Outside, breath clouds drift at mid-height and the horizon shimmers. A small stone stands lit beside the door, and past it, on a ledge, old standing stones ring a court.')}
<p>A frame arrival within 1,024 blocks of an Eyrie or satellite point snaps onto it, so you land on the matching satellite island, 96 blocks across its radius, in its <b>arrival room</b>. No hostile mobs spawn there. It holds the frame home, the island’s own <b>Rift Gate</b> half, dark and chained, and a <b>Broken Rift Gate</b>, there to say that gates move and wear out.</p>
<p>Just outside, 15 blocks from the room’s centre, stand one to four <b>waystones</b> with lit gates. Each hops you straight out into the Wastes, to a small shrine or a crypt, and at about a third of satellites the farthest one is a <b>Keeper’s waystone</b>, purpur posts with blue soul lanterns and a broken chain at its foot, whose gate reaches a Keeper’s hall. At about another third, since Dec 20, the farthest is a <b>Well waystone</b>, a sculk ring and a First cairn with an End Rod pointing out, whose gate opens on the rim of a First well past the domain’s edge.</p>
<p>30 blocks out on a ledge is the <b>arrival court</b>, built from the stones of the cut Lattice Gates: an arch, henge or fallen arch, the old frame lying flat in the paving, a cairn with a builders’ urn of Architectural Fragments, and a Wayfinder stone whose rod already points at the nearest First well. Nothing in it is a portal. It reads as the place the First once arrived.</p>
<p class="note">Nobody arrives with elytra. Stepping-stone islands run toward the Eyrie, one every 64 blocks, but it is 2,000 to 6,000 blocks off. The chained gate is the quick way, and it wants a key.</p>`},
{title:'Act three: a quiet room', html:`
${film('intro_fs_arrival','The arrival room: the frame home, the chained Rift Gate and a broken one. Outside, the waystones and the arrival court with its Wayfinder rod; then the breath clouds, the shimmering horizon and the stepping stones toward the Eyrie.')}`},
{title:'Act four: the Keeper', html:`
<h3>Act four: the Keeper</h3>
${story('Through the blue-lit gate you come out at the foot of a shaft, deep in an island far out in the Wastes. In the last hall something stands at its post: end stone and chains, with one green Eye for a face.')}
<p>The <b>Threshold Keeper</b> guards a dungeon cut into a thick island, at least 384 blocks past any domain’s edge: a shaft from a broken parapet, a corridor with a Chainbound Crawler spawner, the hall with two Shellwards, and the reward room. It has 120 health and 8 armour and stays within 10 blocks of its hall.</p>
${tb(['Phase','What it does','How to answer'],[
['Dormant','Stands still until you come within 8 blocks or strike it, then rises for 2 s, untouchable','Get your footing'],
['Guard','Chain pull from 6 to 16 blocks; a telegraphed sweep, 10 damage in 4.5 blocks after a 1.2 s wind-up','Step out of the sweep, then hit hard: for 3 s after it, it takes double damage'],
['Unbound, at 60%','Sheds its chains: a double sweep and the Chain Slam, 9 damage in 5 blocks','Watch for two sweeps, not one'],
['Bared Eye, at 25%','Faster, longer openings, and the Glare, a 30-tick charged beam of 8 damage','Break line of sight behind the hall’s pillars']])}
<p>Arrows do half damage unless it is exposed. No single blow skips a phase, so the Bared Eye is always fought. Each extra fighter adds half its health, up to four. When it falls it leaves a <b>Threshold Key</b> for each player who fought it, only they can pick up. The vault takes each key once and gives it back, with a Rift Gate for every fighter and a Survey to the next Keeper.</p>`},
{title:'Act four: the Keeper', html:`
${film('intro_fs_keeper','The Threshold Keeper on the mod’s own model and animations: dormant, rising, chain pull, the sweep and its opening, the second phase, the bared Eye and its Glare, then a key for each fighter and the vault’s payout.')}`},
{title:'Act five: the Eyrie', html:`
<h3>Act five: the Eyrie</h3>
${story('Back in the quiet room you throw a pearl through the island’s Rift Gate and step out on the Eyrie. Something huge lies curled in a scorched hollow on a hill, and lets you be.')}
<p>Since the abyss round the satellite’s half is sealed until a dungeon key opens it, and the link is chained on the dragon’s side, so the Eyrie half won’t send you back while the dragon lives, and the Eyrie’s lit portal takes you home instead. On the Threshold Key the tooltip reads “Frees this island’s Rift Gate link both ways, ahead of the dragon”. One key frees one link; the kill frees them all.</p>
<p>The nest stands on a rugged hill 16 blocks high, 56 blocks south of the island’s centre, beside the Eyrie Spire. Ten obsidian pillars with End Crystals are scattered 38 to 190 blocks out, nearer more likely. The dragon’s breath has scoured a lifeless clearing about 64 blocks round the nest. With nobody near it the <b>Eyrie Dragon</b> lies down to rest; it lets you be as long as you leave it alone. Any attack wakes it, and only those who attack see its boss bar.</p>
<p>Within 80 blocks of the perch is the <b>Roost</b>, the ecosystem at full strength. Breath Grazers feed in the clouds with their mouths open, Wyrms coil through the breath, and an End storm throws lightning on the pillars.</p>
<p>Try to fly and you find the <b>Chain Posts</b>. Fall-fly below the breath layer near one and its chains reach out and drag you down at 1.2 blocks a tick: Grounded. Short hops work; sustained flight does not. Above the clouds there is no grounding, and the Potion of Ascent is the quick way up.</p>
${steps([['pearl','One pearl','crosses a lit Rift Gate'],['breath','Bottle','breath from the clouds'],['potion-ascent','Ascent','climbs above the grounding']])}`},
{title:'Act five: the Eyrie', html:`
${film('intro_fs_eyrie','The Eyrie, with the mod’s own dragon model: the key unchains the gate, the dragon rests in its hollow until provoked, the Roost’s Grazers and Wyrms, and a Chain Post grounding a player who tries to glide off the hill.')}`},
{title:'Act six: the kill', html:`
<h3>Act six: the kill</h3>
${story('You come back with friends, and one night you kill it. The storm falls out of the sky as fog. Chains snap all round the island, one after another.')}
<p>The fight is the cluster’s own: crystals first, since each heals the dragon while it stands (and spills 3 XP at its pillar each time), then the dragon itself, which rears up for 1.4 s before it charges and holds its line for a second before it spits. Its health grows by a share for each friend who fights, and so do the XP and scales. Its death roar carries 512 blocks.</p>
<p>When it dies:</p>
<ul class="pr">
<li>The storm collapses into a fog you can bottle; older domains collapse harder.</li>
<li>Every Rift Gate on the island snaps its chains and lights in sequence, 10 ticks apart.</li>
<li>The <b>Eyrie Vault</b>, high in the Spire’s floating pod, opens once for each player with a Dragon Scale: always a Rift Gate, a Drifting Ender Eye and (since Dec 20) a Sealed First Liquid, two rolls of a Void Enchantment, a Spire trim or 2 to 4 scales, half the time a rare Void book, and at 12% the music disc “Lattice”.</li>
<li>The <b>Dragon Heart</b>, the Head, two Wings and 4 to 8 scales; 12,000 XP and the egg on a cluster’s first kill.</li>
</ul>
<p>Then the shiver. The domain’s life fades over three days, and every domain creature outside a living domain or a Heart’s 48-block zone is <b>Destabilised</b>, on a timer like a piglin in the Overworld: Grazers five minutes, Wyrms a day, Ingestors two days, shulkers seven. Coral starts to bleach after two days, and cities that generate there ten days on are Decaying. Walk a leashed herd to a placed Heart and it recovers. Put the Heart on the perch with four crystals on the pillars and the dragon is reborn, young.</p>`},
{title:'Act six: the kill', html:`
${film('intro_fs_kill','The kill, at night: crystals and their heal-spill XP, the dragon’s death, the storm falling as fog, every gate lighting in sequence, the vault and the Heart, and the shiver that follows.')}`},
{title:'Act seven: the sky from home', html:`
<h3>Act seven: the sky from home</h3>
${story('Back in the Overworld, on a clear night, people look up and see that some of the faint stars have brightened: the ones you lit. Your network is visible from home.')}
<p>Every Rift Gate is a star in the Overworld night sky, the same for everyone, explored or not; a chained link shows dim until it is lit. Direction in the sky is compass direction in the End; height is distance, with a light at 8,000 End blocks halfway down the sky and nearer ones higher. Gates within 256 blocks of each other are one star, larger and brighter the more it holds, so an Eyrie with its keyed spokes reads as one bright star with smaller ones round it. Stars within 6,000 blocks join into a constellation by faint lines.</p>
<p>By eye the sky is faint: about a fifth as bright as through a glass. A plain spyglass brightens it and adds lights out to 40,000 blocks; an Amethyst Spyglass reaches 56,000. Only a spyglass enchanted with <b>First-sight</b>, which the First give for a First Trinket, names the stars, and a star held in it stays locked for ten minutes as your travel target: a Potion of Dimensional Phase drunk at home lands you there, and a First well stepped into, or a Sealed First Liquid drunk, in the End crosses the Lattice to it.</p>
<p class="note">The End sky shows nothing of this. Inside, you navigate by the Chart, the Survey and the world.</p>`},
{title:'Act seven: the sky from home', html:`
${film('intro_fs_home','Night at home. Every link is a star, dim until it is lit: your Eyrie as one bright merged star with its satellites round it, joined into a constellation, and another cluster further down. Through First-sight they take names.')}`},
{title:'Or leave it alive', html:`
<h2>The session where nobody kills it</h2>
<p>Act six is optional. Here is the same week with the dragon left alive.</p>
${tb(['Day','What you do','What you get'],[
['1','Clear a stronghold, take the Chart and the Survey, hop a waystone to a Keeper','A Threshold Key, a Rift Gate of your own, and one link to the Eyrie freed both ways'],
['2','Stand in the Roost through a perch cycle or two','Falling XP, a Dragon Scale every 5 to 8 minutes, heal-spill XP if you break nothing'],
['3','Bottle breath from the clouds; pop Grazer orbs','Dragon’s Breath, Breath Gel, Breathbloom XP, no deaths'],
['4','Put a Grazer on a lead, or set down a Wyrm Egg in the domain','A breath farm, or a tended Wyrm that sheds scales for Breath Gel'],
['5','Find a Domain City at the domain’s edge, intact','Its loot, its Brewers, its Void Altar, and a Custodian to outwit'],
['6','Ride a Drifter out over the void to a First well','Offerings, a First Trinket, a Mender for a Broken Rift Gate'],
['7','Trade the trinket for First-sight, lock a star, step into a First well','A Lattice trip across the world in seconds']])}
<p>Nothing on this list needs the kill. What the kill adds is objects: the Heart and its zone, the Head, the Wings for a Dragonwing Elytra, the vault, and every link on the island at once.</p>
<p class="small">The dragon is not the point. Alive, it pays out services; killed, it pays out objects. The deeper game is a Rift Gate network across many clusters, and slowly learning what the First were.</p>`},
]);

// ---------------------------------------------------------------- Scale and geometry
window.BOOK.add('scale', [
{title:'The lattice, from the seed', html:`
${film('intro_sc_lattice','The cluster lattice built step by step from the seed: cells, jittered centres, the spawn cluster near 0, 0, 3 to 7 satellites, domains, and wild dragons’ nests past the edge. Then the End reads the same picture times eight.')}`},
{title:'Roll a seed', html:`
<h2>Same rules, any seed</h2>
<p>The lattice is deterministic: the same seed and settings give the same clusters on every machine, every time, from any thread. That is what lets the Overworld and the End agree without either placing anything on its own.</p>
<h3>The rules</h3>
<ul class="pr">
<li>Cells are <b>4,000</b> Overworld blocks square. One cluster per cell, its centre moved up to <b>0.2</b> of the spacing.</li>
<li>Cell 0, 0 is special: its centre lies <b>600 to 1,200</b> blocks from the world origin.</li>
<li>Each cluster has <b>3 to 7</b> satellites, <b>250 to 750</b> blocks out, peaking at 4; 6 or 7 is about one cluster in twenty (the abyss round cut it from 3 to 11: eight was too confusing).</li>
<li>A domain’s radius is the farthest satellite plus <b>250</b>.</li>
<li>Half the clusters hold <b>1 or 2</b> wild dragon nests just past the domain’s edge, each with a domain of radius <b>150</b>, kept clear of every other domain.</li>
</ul>
<p>Finding your cluster is division: floor(x / spacing) gives the cell, and a 3×3 look at the cells around it gives the nearest cluster exactly. No search of the world is ever needed.</p>
<p>The next page rolls the same rules for any seed. Switch the spacing to the 6,000 alternative for a sparser Overworld, and flip to the End to see it at eight times. The page uses a stand-in for the mod’s generator: the same rules and numbers, not the same random stream, so a seed here will not match a seed in game.</p>`},
{title:'Roll a seed', html:`
${fig('intro_sc_seed','Seven by seven clusters from one seed. Strongholds, satellites and wild nests in the Overworld; Eyries, satellite islands, domains and wild domains in the End.', btn('seed','New seed')+btn('space','Spacing 4,000 / 6,000')+btn('dim','Overworld / End'), 'tall')}`},
{title:'How far is far', html:`
<h2>Distances, and what they cost on foot</h2>
<p>Walking speed is 4.3 blocks a second. In the End every distance below is eight times the Overworld’s, and none of them is meant to be walked twice.</p>
${tb(['From and to','End blocks','On foot'],[
['Across the Roost','80 round the perch','20 seconds'],
['The breath zone round a nest','64 usually, 96 at most','15 seconds'],
['Satellite to its waystones, its court','15, 30','seconds'],
['Stepping stones','one every 64','15 seconds a hop'],
['Satellite to its Eyrie','2,000 to 6,000','8 to 23 minutes'],
['Eyrie to domain edge','up to about 8,000','31 minutes'],
['Edge to a wild dragon’s nest','about 1,300 to 2,500','5 to 10 minutes'],
['Edge to the nearest Keeper’s dungeon','384 at least','a few minutes and up'],
['Edge to the first Crystal Shelf, the Kelp Forest','about 5,600, 8,000','22, 31 minutes'],
['Wastes between domains','about 16,000','an hour'],
['Eyrie to Eyrie','about 32,000','2 hours'],
['A Lattice trip through a First well','any distance','18 seconds at most']])}
<p>The table is the argument for the two networks. Build a Rift Gate pair once and the satellite walk becomes one pearl. Lock a star and step into a well, and the world is seconds wide.</p>
<p class="small">First wells stand at most one to a 256-block square and at least 256 blocks outside every domain. A waystone’s far end lies 320 blocks out for the first gate and 256 more for each after it.</p>`},
{title:'How far is far', html:`
${film('intro_sc_dist','A zoom out from the perch: the Roost, the satellites, the domain and a wild nest past its edge, the Crystal Shelf and the Kelp Forest, the next Eyrie, and a 200,000-block Lattice trip. The walking time grows with it.')}`},
{title:'One place, three dimensions', html:`
<h2>Move the slider, move in three worlds</h2>
<p>One Nether block is eight Overworld blocks is sixty-four End blocks. Moving up the hierarchy multiplies coordinates by 8; moving down divides. Modded dimensions can be slotted in anywhere by config, and the Sift has a slot reserved at the Overworld’s tier, 1:1, for when it exists.</p>
<p>The next page puts one spot in all three. The discs are drawn at one unit per thousand of each dimension’s own blocks, so the same place sits eight times further out in the End and an eighth as far in the Nether.</p>
<h3>Life goes by distance; biomes by noise and rules</h3>
<p>Since 1.0.0 biomes are not rings. The readout gives two things for the spot. First its <b>life value</b>, which living dragons give the land round them: full out to 0.70 of a domain’s radius, halving every 0.05 past that, and nothing past 1.05. Life decides whether a place looks alive or quiet. Second, which biomes the rules allow there:</p>
${tb(['Where','Biomes that can be there'],[
['Round an Eyrie, 128 blocks','End Wastes only, the vanilla look'],
['Inside a domain',BI('grove')+' Chorus Grove pockets, End Wastes, Breath Fen; Obsidian Wastes on the outer rim'],
['Past the edge','End Wastes, Obsidian Wastes, Duskcap Forest, Breath Fen, Inverted Shelf; the Ribbons from about 960'],
['Round a First well',BI('margin')+' First Margin, 112 blocks with a ragged edge'],
['From about 5,600 past',BI('crystal')+' Crystal Shelf patches, thickening outward'],
['From about 8,000 past',BI('kelp')+' Void Kelp Forest, the deep Wastes']])}
<p class="small">Config holds the distances in Overworld blocks (crystalShelf 700, deepWastes 1,000, ribbons start 120) and the End multiplies them by 8.</p>`},
{title:'One place, three dimensions', html:`
${fig('intro_sc_conv','The same spot in the Nether, the Overworld and the End. Drag the sliders to move it; the readout gives the life value there and the biomes the rules allow.', '<label class="rg">X <input type="range" data-act="cx" min="-6000" max="6000" step="50" value="1400" aria-label="Overworld X"></label><label class="rg">Z <input type="range" data-act="cz" min="-6000" max="6000" step="50" value="-900" aria-label="Overworld Z"></label>', 'tall')}`},
{title:'A cluster, end to end', html:`
<h2>A tour at the true scale</h2>
<p>The film on the next page flies one path through a cluster with the distances drawn true (only the islands are drawn larger, so you can see them). The readout gives the distance from where you started and how long it would take on foot.</p>
${tb(['Stop','From the satellite','What you see'],[
['Arrival room','0','Waystones at 15, the arrival court at 30'],
['Stepping stones','64, 128, 192…','Small islands toward the Eyrie'],
['The Eyrie','4,000','The Spire, the nest hill, scattered pillars, the storm deck'],
['Under the storm','4,000 to 9,600','Grove pockets where life is full'],
['Domain edge','12,000','The dome’s shimmer; life fading to nothing'],
['A wild nest','about 13,500','A smaller dragon on its own island, with its own domain'],
['The Wastes','13,000 on','Obsidian patches, Ribbons, Decaying Cities, Lith ferries'],
['A First well','about 14,500','The Margin, cairns, a totem, the First'],
['Crystal Shelf','17,600','Crystal spires and Drift fields'],
['Void Kelp Forest','20,000','Tendrils hanging into the void']])}
<p>Rough terrain follows the life rule: the farther from a dragon, the rougher the islands. Inside a domain the ground is dense enough to pearl-hop; out in the Wastes it thins until a Drifter or a Lith is the only way across.</p>`},
{title:'A cluster, end to end', html:`
${film('intro_sc_tour','One cluster at its true scale: from a satellite over the stepping stones to the Eyrie, out under the storm to the domain’s edge, past a wild nest and a First well, to the Crystal Shelf and the Void Kelp Forest.')}`},
{title:'Every way across', html:`
<h2>Why the End is a shortcut only through its networks</h2>
<p>Take 48,000 End blocks, about an Eyrie and a half, and cross it every way there is.</p>
${tb(['How','Time','Catch'],[
['A placed Rift Gate pair','One pearl','You must have carried the other half there first'],
['The Lattice','18 seconds','A First well or a Sealed First Liquid, and a star locked through First-sight (unaimed, the well road goes only 768 to 3,072 blocks)'],
['Elytra with rockets','About 27 minutes','Chain Posts ground you below the breath layer in every living domain'],
['Sprinting','About 2.4 hours','Hunger, and the gaps between islands'],
['Walking','About 3.1 hours','The same, slower']])}
<p>In the Lattice you stand still in a dark void while constellations slide past at the horizon. You hang still for 2 seconds, then fly one eased flight of set length: 8 seconds plus a quarter-second per 1,000 blocks, never more than 16, so a 48,000-block trip takes 18 seconds in all. You land on the nearest island surface there, or on a well’s rim. Crouch for 3 seconds (a crouch begun inside) and you come out where you went in.</p>
<p class="small">The elytra figure is vanilla’s, with rockets, for comparison; the mod does not change elytra speed.</p>`},
{title:'Every way across', html:`
${film('intro_sc_race','The same 48,000 blocks five ways, on a clock that speeds up as it runs: a Rift Gate, the Lattice through a First well, an elytra, sprinting and walking.')}`},
{title:'Scale in the config', html:`
<h2>Every number is a setting</h2>
<p>The lattice and scale values are start-up config: read once, before any world loads. Changing them under an existing world moves every cluster, so set them before you make one.</p>
${tb(['Setting','Default','Meaning'],[
['clusterSpacing','4,000','Overworld blocks between clusters (6,000 is the sparser option)'],
['jitter','0.2','How far a centre may move, as a share of the spacing'],
['spawnMinDistance, spawnMaxDistance','600, 1,200','The spawn cluster’s distance from 0, 0'],
['minSatellites, maxSatellites','3, 11','Satellites per cluster'],
['satellitePeak, PeakWidth, Falloff','6, 1, 0.5','Counts 5 to 7 weigh fully; each further step halves'],
['satelliteMinDistance, Max','250, 750','Satellite distance from its stronghold'],
['domainMargin','250','Domain radius past the farthest satellite'],
['wildChance, wildMax, wildRadius','0.5, 2, 150','Wild nests per cluster and their domains'],
['endScale','8','End blocks per Overworld block'],
['satelliteIslandRadius, steppingStoneSpacing','96, 64','End blocks'],
['frameSnapDistance','1,024','A frame arrival this close to a satellite or Eyrie point lands on it'],
['arrivalCourt.distance','30','The court beside each arrival room'],
['latticeTravel.holdSeconds, flightMinSeconds, flightSecondsPerThousand, flightMaxSeconds','2, 8, 0.25, 16','The Lattice trip: a hold, then one flight of set length'],
['firstWells.roadMinHop, roadMaxHop, roadConeDegrees','768, 3,072, 35','The well road: how far, and how close to your facing']])}
<p class="small">The dimension hierarchy is a list too: Nether −1, Overworld 0, End 1. A modded dimension is inserted by giving it a tier.</p>`},
]);
}
