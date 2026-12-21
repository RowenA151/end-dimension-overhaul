// The abyss round (the Dec 20-21 change plan): a new chapter right after Contents, written as the mod plays with all of it in.
// Sources: the change plan doc (Rowen's decisions, Dec 20-21), the mock-up notes in the project's change-plan-2026-12-20/mockups/,
// and PRs 337-362 (config keys and numbers from their code). Sheets in shots/plan-*.jpg are the round's design sheets.
{
const {I, BI, tb, st, bars, blk, steps} = window.CK;
const D = window.ICONDEF;
D('upfall-cluster','shard',{A:'#f4f0ff',B:'#9c7bff',h:'#ffffff'});
D('upfall-shard','shard',{A:'#e8defc',B:'#b49cff',h:'#ffffff'});
D('gravity-crystal','shard',{A:'#3fe6d2',B:'#0e2a3a',h:'#e8dfae'});
D('trial-core','block',{O:'#0e2a3a',o:'#3fe6d2',G:'#16384a',g:'#e8dfae'});
D('chain-anchor','block',{O:'#0e2a3a',o:'#e8dfae',G:'#1a2f3d',g:'#3fe6d2'});
D('abyss-moss','block',{O:'#0e3a40',o:'#3fe6d2',G:'#0b2b30',g:'#1f7a80'});
D('breathing-slate','block',{O:'#1d1a2e',o:'#7fa9b0',G:'#141222',g:'#c8fff6'});
D('weeping-stone','block',{O:'#3a3456',o:'#9ad8e0',G:'#2a2540',g:'#c8fff6'});
D('moth-roost','block',{O:'#4a3e6e',o:'#e8dfae',G:'#342a52',g:'#f6efc8'});
D('heartvein','block',{O:'#3a1f4e',o:'#d86bf0',G:'#2a143a',g:'#f4c6ff'});
D('spore-puff','bud',{L:'#6a5a9a',l:'#c8b8f0',D:'#3a2f5a',S:'#4a3e6e'});
D('pulse-pod','pod',{T:'#3a1f4e',P:'#7a3a9a',p:'#f4c6ff',D:'#2a143a'});
D('moth-dust','dust',{C:'#b8a86a',c:'#f6efc8'});
D('tearspout','bottle',{L:'#3fe6d2',D:'#1f7a80',l:'#c8fff6'});

const sheet = (f, c) => `<figure class="sheet"><a href="shots/${f}.jpg" target="_blank" rel="noopener"><img src="shots/${f}.jpg" alt="${c.replace(/<[^>]+>/g,'')}" loading="lazy"></a><figcaption>${c} <span class="small">Design sheet; open it full size.</span></figcaption></figure>`;
const B = st('Built');
const sw = (hex, name) => `<span class="swatch" style="background:${hex}"></span><code>${hex}</code> ${name}`;

const P = [
// ===================== Overview =====================
{title:'Into the abyss', html:`
<h2>The abyss round ${B}</h2>
<p class="lede">On Dec 20, 2026 Rowen stopped the build and planned the next round with Claude: a new colour for the End, a deeper End under the islands, dungeons you clear again and again, a real dragon fight, gravity you can turn upside down, and every biome given a landmark and a reason to visit. Rowen walked through every mock-up and biome, one at a time, and then said build. This chapter is that round, in the mod.</p>
${tb(['Area','What changed'],[
['<b>Colour</b>','Abyss cyan is the End’s colour now, with pale star-gold accents. Every biome has its own fog, water and sky'],
['<b>World</b>','The End goes down to y -64. A deep layer of floating slabs hangs over the tear sea, hidden by a fog veil. Biomes can be chosen by height, so caves and the Inverted Shelf are biomes of their own under other islands'],
['<b>Dungeons</b>','One repeatable dungeon system (Trial Core, Trial Vault, three timed waves, a cooldown per player), themed by the biome and life round it. Every offshoot gate leads to a dungeon island'],
['<b>The dragon</b>','A solid body that can’t fly through walls, crystal towers you climb, three phases and fourteen attacks, a drawn chain shot. The arrival room’s gate to the dragon stays sealed until a dungeon gives you the key'],
['<b>Getting around</b>','The First-sight trip (lock a light, pay XP, fly the Lattice, friends and mounts too), constellations that draw the right lines, the Swingline grapple, the Amethyst Spyglass at the smithing table'],
['<b>Gravity</b>','Upfall crystals flip gravity round them; the Gravity Crystal, Lift Pads that push any way, and a Void Drifter that eats berries, leaps and glides'],
['<b>Biomes</b>','Eleven biomes, each with one landmark you can see from far off and finds that all have a job, and five small cave biomes'],
['<b>Small things</b>','The Trial Key is the Threshold Key; one altar per End City; the story of the first ender chest']])}
<p class="small">Rowen’s rules for the round: everything has a use; no new crafting materials or ore unless named; no mob or item that repeats another’s job; a biome never gives an effect by itself (effects come from blocks and items); and never red or orange, the Nether’s colours. New worlds only.</p>`},

{title:'How the round was built', html:`
<h2>Planned on Dec 20, built from Dec 21</h2>
${steps([
['spyglass','Notes and questions','Rowen’s 23 notes went into a plan doc with Claude’s suggestions marked as suggestions, and open questions crossed off one by one'],
['chart','Colour first','Three palettes were mocked up on one scene. Amber was dropped on sight (“red is the Nether’s colour”); abyss cyan was locked'],
['amethyst','Mock-ups for everything','Crystal towers, dungeons, the gravity set, the deeper End, every biome and cave, the dragon’s attacks, the First-sight trip, the Swingline, the Amethyst Spyglass'],
['portal','One at a time','Rowen walked the biomes and caves in order and picked or changed each choice; the decisions are binding'],
['pickaxe','Parallel tracks','Foundations, items, dungeons, the dragon and the trip started at once; surface biomes and the underground followed the foundations. Each PR was reviewed by a separate agent before it merged']])}
${tb(['Track','Pull requests'],[
['Foundations: -64, 3D biomes, palette','340, 345, 346'],
['Items and quick wins','341, 343, 347'],
['Dungeons','342, 349, 351'],
['The dragon','348, 352, 353, 354, 355'],
['First-sight trip','344, 350'],
['Surface biomes','358, 361, 362, and the rest of the walkthrough'],
['Underground','356, 357, 359, 360, and the five caves']])}`},

// ===================== Colour =====================
{title:'Abyss cyan', html:`
<h2>The End’s new colour ${B}</h2>
<p>The End was purple and grey. It now has a colour of its own: <b>abyss cyan</b>, bright and pale-edged so it never reads like the Warped Forest’s dark teal, with a <b>pale star-gold</b> accent for the First and for anything that says “this is yours”. Jade verdigris was the runner-up.</p>
<p>${sw('#3FE6D2','abyss cyan')} · ${sw('#C8FFF6','pale')} · ${sw('#0E2A3A','navy')} · ${sw('#E8DFAE','star-gold')}</p>
${sheet('plan-colour-end-colour-options','The three options on one scene. Amber was struck first: the Nether owns red and orange.')}
<p class="small">Cyan’s home is the Crystal Shelf and the Void Kelp Forest; elsewhere it shows only as glowing tips, lamps and dungeon blocks, so it stays special.</p>`},
{title:'Every biome its own sky', html:`
<h2>Fog, water and sky per biome ${B}</h2>
<p>All ten old biomes shared one water colour and a black sky. Each now has its own (PR 346), and tear pools above the sea take their biome’s water colour, blended at the borders. The sea itself stays near-black violet, so it still reads as the void.</p>
${tb(['Biome','Fog','Water'],[
['Breath Fen',sw('#7FA9B0',''),sw('#3FE6D2','')],['Chorus Grove',sw('#7A5AA6',''),sw('#5A3F8A','')],
['Crystal Shelf',sw('#24606E',''),sw('#3FE6D2','')],['Duskcap Forest',sw('#4A3E6E',''),sw('#3A2F5A','')],
['End Wastes',sw('#6C6890',''),sw('#0E2A3A','')],['First Margin',sw('#8A8478',''),sw('#0E2A3A','')],
['Inverted Shelf',sw('#3A3456',''),sw('#4E4A7A','')],['Obsidian Wastes',sw('#2E2650',''),sw('#18122A','')],
['Ribbons',sw('#5E6A86',''),sw('#0E2A3A','')],['Void Kelp Forest',sw('#163A52',''),sw('#0E2A3A','')],
['Deep layer (deep_shelf)',sw('#0E2A3A',''),sw('#1F7A80','')]])}
<p class="small">A game test fails if two biomes share a fog or any colour is a saturated red or orange.</p>`},
{title:'The biomes in cyan', html:`
${sheet('plan-cyan-biomes-biomes-sheet','Every biome in the new palette, each with one silhouette you can read from 15-30 blocks off.')}
${sheet('plan-cyan-biomes-before-after','Before and after: the same island in the old purple and in abyss cyan.')}`},

// ===================== Deeper End =====================
{title:'The deeper End', html:`
<h2>Down to y -64 ${B}</h2>
<p class="lede">The End now runs from y -64 to 255 (it stopped at -48). The tear sea moved down 16 to y -56, as deep as before, so falling in still sends you home. The islands, keels, caves and structures stayed where they were; the new air between them and the sea is the <b>deep layer</b>.</p>
${tb(['Height','What is there'],[
['255','Build limit (unchanged)'],['127','Top of the island terrain'],
['-6 to 8','The fog veil: from above you see only a faint cyan hint at island rims'],
['-14 and up, under islands','The Inverted Shelf, where a hanging range grows'],
['-15 to -40','Floating Void Slate slabs, Tearspouts, Abyss Moss, Hoard Crystal veins'],
['-56','The tear sea (falling in sends you home)'],['-64','The floor']])}
${sheet('plan-deeper-end-layers','The layers, top to bottom: islands, veil, hanging Shelf, slabs, the sea.')}
<p class="small">New worlds only. A mixin keeps vanilla from filling the bottom of the sea with lava.</p>`},
{title:'The deep layer', html:`
<h2>Slabs over the sea ${B}</h2>
<p>About one lens-shaped Void Slate slab in every five 64-block cells (more under the Kelp Forest and the Shelf, fewer under a domain’s heart), tops between y -15 and -30, never touching an island’s keel. The whole band is the <b>deep_shelf</b> biome: navy fog that closes to 64 blocks, pools of #1F7A80, few Endermen.</p>
${blk('tearspout','Tearspout','Built','A 5-wide column of rising Void Tears through a hole in a wide slab, 30-40 tall. It lifts you (0.6 blocks a tick, half that where the dragons above are dead, never stops), crouch sinks you, and a fall into it is caught at once. Not a fluid, so it never sends you home. A glass bottle in it fills a Bottle of Void Tears.')}
${blk('tearspout','Great Spout','Built','One in about every 640-block region rises from the sea beside a big island’s rim all the way to its top: the way home without pearls.')}
${blk('abyss-moss','Abyss Moss','Built','Grows on slab tops. Light 4 (1 where the dragons are gone), and no monster spawns on it. Cuts fall damage by 80%. Smelts to Cyan Dye. The Wellkeeper asks for 8.')}
${blk('hoard-crystal','Hoard Crystal veins','Built','On slab rims at three times the island rate: the deep layer is where XP-rich crystal is.')}
<p class="small">Seam Crawlers live on the undersides of quiet slabs. Drifters breed down here at twice the rate.</p>`},
{title:'The deep layer', html:`
${sheet('plan-biomes-deep-layer','The deep layer: slabs, a Tearspout, Abyss Moss and the navy fog.')}
${sheet('plan-deeper-end-deep-view','Looking out from a slab towards the islands above the veil.')}`},
{title:'Biomes by height', html:`
<h2>A 3D biome source ${B}</h2>
<p>The End’s biomes were flat: one per column, whatever the height. Now the biome source asks a list of <b>vertical rules</b> first, the way vanilla picks Lush Caves. A rule names the surface biomes it may sit under, a height band, and a cheap test; the first that matches wins. The rules are pure maths on the lattice, so they are safe under C2ME.</p>
${tb(['Rule','Under','Band'],[
['Deep layer (deep_shelf)','everywhere','y -60 to -8'],
['Inverted Shelf','any island with a hanging range','y -14 up to just under the island'],
['Weeping Grotto','End Wastes, Breath Fen, Void Kelp Forest','y 10 to 40'],
['Lantern Hollow','Chorus Grove, Duskcap Forest','y 14 to 50'],
['Crystal Hollow','End Wastes, Obsidian Wastes','inside the island'],
['Deep Breach','big islands, about one per 720 × 720','the keel down to the deep layer'],
['Heart Hollow','the Wastes, and domain rims','inside the island']])}
<p class="small">The surface map never changes for this, so a new cave biome costs nothing above ground. docs/21 has the rule interface.</p>`},

// ===================== Dungeons =====================
{title:'Repeatable dungeons', html:`
<h2>One dungeon system, used everywhere ${B}</h2>
<p class="lede">Built once on the Trial Chamber model: a block you wake, waves against a clock, a vault that pays each fighter once, and a cooldown per player. What fills it comes from where it stands.</p>
${steps([
['trial-core','Wake the Trial Core','Right-click the core in the middle of the arena. Everyone in the arena joins the run'],
['xp-orb','Three waves, one clock','The clock and wave count show on the action bar (no screen). Creatures are kept in the arena and go for the nearest fighter'],
['guarded-vault','The Trial Vault pays','On a clear it opens once for every fighter who is owed, and loot pops out of its face'],
['chart','Cooldown','30 minutes of game time per player at that core. Someone on cooldown can still help, unpaid']])}
${tb(['Run','Creatures','Loot'],[
['Normal','The theme’s three waves','Theme table + the common dungeon table; a Threshold Key 20% of the time'],
['Keyed (hold a Threshold Key when you wake it; the key is used up)','More of them, with more health','Keyed table on top; a key back 50% of the time']])}
<p>Your <b>first clear always pays a Threshold Key</b>: that is the key to the dragon.</p>`},
{title:'Repeatable dungeons', html:`
${sheet('plan-satellite-dungeons-loop','The loop: from the satellite’s waystone through the offshoot gate to a dungeon island, the run, the vault, the cooldown and home.')}`},
{title:'Themes from biome and life', html:`
<h2>The dungeon reads its island ${B}</h2>
<p>Rowen liked the three themed dungeons but wanted them dynamic. So a dungeon has no fixed theme: when a run starts it looks at the biome under the core and at the dragon life there, and picks from a data table (<code>dungeon_themes/*.json</code>). The same island plays differently after its dragon dies.</p>
${tb(['Biome','Alive','Quiet'],[
['Chorus Grove','Hollow Pith: Crawler swarms, a Vaulter-leap arena','Hollow Pith, quiet: a few blink traps and pushing beams that shove you off a drop, onto an enemy or into a side room'],
['Breath Fen','Drowned Cistern','Drained Cistern'],
['Duskcap Forest','Sporehall','Dim Sporehall'],
['End Wastes','Fallen Spire','Fallen Spire, quiet'],
['Obsidian Wastes','Keeper Chain-Forge','Cold Forge'],
['Ribbons','The Long Road: a run along the strip','The Long Road, quiet'],
['Crystal Shelf','Shulker Hive Spire (Undercroft)','Hollow Geode'],
['Void Kelp Forest','Drowned Curtain','(always alive)'],
['First Margin','Sunken First Reliquary','Sunken First Reliquary'],
['Inverted Shelf','Upturned','Upturned'],
['Deep layer','Drowned Reliquary, at a Deep Breach’s landing',''],
['Crystal Hollow','Chime Warren',''],
['anywhere else','Wayfarer Ruin','Wayfarer Ruin']])}
<p class="small">Each theme has its own waves and loot table. Rare vault finds include the Swingline (4%), Voidstep and First-sight books.</p>`},
{title:'Themes from biome and life', html:`
${sheet('plan-satellite-dungeons-themes','Three of the themes in cutaway: the Shulker Hive Spire, the Sunken First Reliquary and the Keeper Chain-Forge.')}`},
{title:'Offshoot dungeon islands', html:`
<h2>Every offshoot gate leads to a dungeon ${B}</h2>
<p>The extra Rift Gates on a satellite’s waystones used to hop 320 blocks to a shrine or crypt. Now each leads to an <b>offshoot dungeon island</b> 1,000 to 1,500 End blocks out: a round arena on its own tapering knot of stone, a pillar ring with End Rods, the Trial Core on a dais, the Trial Vault facing it, and the gate home at the near rim. The arena’s stone follows the biome: obsidian, purpur, First brick, mossy or Void Slate.</p>
<h3>Which portal is which</h3>
${tb(['Gate','How it looks','Where it goes'],[
['The arrival room’s own gate','Chains across it until a Threshold Key opens it; Jade: “Leads to the dragon’s Eyrie”','The Eyrie and the dragon'],
['Dungeon waystones','Cyan sea lanterns on the posts and a lantern post where the arrow lies','A dungeon island far out (“a Trial Core waits there, not the dragon”)'],
['Plain waystones','White End Rods','Wells and other places'],
['The Keeper’s waystone','Blue soul lanterns','The Keeper’s dungeon']])}
<h3>Fewer satellites</h3>
<p>Eight satellites round an Eyrie was too confusing. A cluster now has 3 to 7, almost always 3 to 5 (6 or 7 in about one cluster in twenty).</p>
${bars([['3',22,''],['4',40,'the peak'],['5',22,''],['6',4,''],['7',1,'']])}`},
{title:'The Threshold Key', html:`
<h2>The Trial Key is the Threshold Key ${B}</h2>
<p>The key now does three jobs, all at a threshold: it opens the Keeper’s vault, frees a satellite’s chained Rift Gate, and opens the arrival room’s sealed gate to the dragon. So it was renamed. Items already in the world keep working.</p>
${blk('trial-key','Threshold Key','Built','From the Threshold Keeper, from your first dungeon clear (always), and now and then from a Trial Vault. Held when you wake a Trial Core, it makes the run keyed and is used up. Tagged <code>#endoverhaul:dragon_portal_keys</code>.')}
<h3>Why the dragon waits behind a key</h3>
<p>Rowen wanted players to learn the mechanics before the fight. The arrival room’s gate to the Eyrie is generated sealed; a dungeon key opens it, and once a link has been lit a resummon never seals it again. The dragon’s death opens it too.</p>
<p>The only other way in is a real stronghold End portal, which still drops you straight onto the Eyrie, into the fight. Anyone who skipped the dungeons will likely die.</p>`},

// ===================== Dragon =====================
{title:'A real boss fight', html:`
<h2>The dragon, rebuilt as a fight ${B}</h2>
<p class="lede">Rowen’s notes: more aggressive, a real hit box, no flying through walls, and a real boss fight, with crystal popping kept as phase 1. Then: three to five attacks per phase, some spread wide and some choreographed, all with good effects.</p>
${tb(['Phase','When','What it is about'],[
['1. Tower Watch','While a tower crystal stands','Climb the towers and break the crystals while the dragon guards them. Crystals still heal it'],
['2. The Hunt','Every crystal gone','It hunts: charges, sweeps and chains, with its body solid enough to bait into a tower'],
['3. Unbound','35% health and below','Faster attacks, a Starfall Dive, Chain Anchors to hold it down. It still lands now and then for short ground windows']])}
<p>Every attack has a telegraph of at least a second, a counter, and fair damage. There is no health floor: the dragon is never held at 70% while crystals stand. Purple breath, cyan markers, pale-gold chains: no fire anywhere.</p>
${sheet('plan-crystal-towers-fight-phases','The fight on the nest: climbing the towers, the dragon stopped by a tower, and a ground window.')}`},
{title:'A solid body', html:`
<h2>It can’t fly through walls ${B}</h2>
<p>Vanilla’s dragon is a ghost that clips through anything. Ours has a <b>hull</b>: a chain of boxes along its neck and body (12.5 long, 4.6 wide, 3.6 tall, scaled for wild and old dragons), and every move is clipped against the blocks round it.</p>
${tb(['Rule','What happens'],[
['Look-ahead','Three probes 16 blocks ahead pull it up and slow it before a wall; a second nose probe tells a wall it can climb from one it must turn away from; wing tips tuck in tight spots'],
['Wall stagger','A charge into a wall faster than 0.6 blocks a tick staggers it for 3 s: it recoils, sinks 4 blocks, and takes 1.5× damage. During a charge the probes are off: that is your chance to bait it'],
['Never breaks blocks','Obsidian, End Stone, towers and your base stay whole (one config switch turns breaking back on)'],
['Never trapped','Wedged 2 s it climbs; 4 s and it slips free for 2 s. Landing on and taking off from its own nest use the old ghost body']])}
<p class="small">Wild and Eyrie dragons both have it; young dragons don’t fight.</p>`},
{title:'Crystal towers', html:`
<h2>Climb to the crystal ${B}</h2>
<p>Every crystal pillar is now a tiny structure you climb, on today’s pillars and spacing. The ladder faces the nest, so climbers face the fight.</p>
${tb(['Tower','Share','The climb'],[
['<b>A. Caged Ladder Spire</b>','the standard','A ladder up one face to an iron-bar cage with one doorway over the ladder. It can’t be shot from the ground; someone has to climb, pinned to one face while the dragon dives'],
['<b>B. Ruined Rune Pillar</b>','about 30%','Rune bands every 6 blocks, a broken top, an End Stone Brick stair spiralling up with two missing steps to hop. The crystal is open: the easy one, still bow-able'],
['<b>C. Watchtower</b>','one per Eyrie, the tallest','A ladder to a guarded balcony halfway (two Shulkers hold the walkway), a second ladder round the far side, a cage at the top']])}
<p>A tower’s own crystal blows at power 2, not vanilla’s 6, and breaks no blocks, so whoever climbed survives and the tower stays for cover and anchors. No fire on the tops.</p>
${sheet('plan-crystal-towers-towers','The three towers at block scale, a player beside each.')}`},
{title:'The drawn chain', html:`
<h2>One chain, drawn the whole way ${B}</h2>
<p>Chain Posts looked bad, and grounding happened on the spot. Now a chain is a real thing: a slow projectile drawn all the way back to where it is fixed. It turns at most 3° a tick, so a sharp turn slips it, and a block in its way stops it (cover is a counter). A caught flier has their elytra folded for 5 s and is dragged down with no fall damage.</p>
${tb(['Who shoots it','When'],[
['<b>Chain Posts</b>','At a flier in range; one chain in flight per player. Same post, real chain'],
['<b>Tower crystals (Crystal Ward)</b>','A gold ring spins round the crystal for a second, then it chains a player who is gliding, riding, or more than 4 blocks above it, within 32. Hide, land or drop below it to slip the wind-up'],
['<b>The dragon (Grounding Chain)</b>','Phase 2, at fliers only'],
['<b>Chain Anchors</b>','Yours: see below']])}
${blk('chain-anchor','Chain Anchor','Built','A broken tower crystal leaves one on top beside its seat. In Phase 3, with the dragon within 24, right-click it: a chain holds the dragon low over the anchor for 5 s and it thrashes; its head takes 1.5× damage. Then the anchor is spent for 30 s.')}`},
{title:'Fourteen attacks', html:`
<h2>Phase 1: Tower Watch ${B}</h2>
${tb(['Attack','Tell','Counter'],[
['Breath Strafe','Vanilla’s strafe line','Step out of the line'],
['Storm Call','Cyan rings on the ground, then bolts','Leave the rings (no fire)'],
['Tower Sweep','A wing sweep at climbers 6+ blocks up','The cage shields you; the push is into the tower, not off it'],
['Crystal Ward','A gold ring spins round a crystal','Get below it or behind something']])}
<h2>Phase 2: The Hunt</h2>
${tb(['Attack','Tell','Counter'],[
['Lane Charge','A cyan lane on the ground','Leave the lane, or put a tower in it and stagger it'],
['Breath Sweep','A 120° stream','The blind cone under its chest; purple pools stay a while'],
['Talon Rake','Two strips marked','The safe gap between them'],
['Downdraft','Three wing beats','Crouch: no damage, 20% push; it deflects arrows, then hovers low (your window)'],
['Grounding Chain','The drawn chain','Cover, or a sharp turn']])}`},
{title:'Fourteen attacks', html:`
<h2>Phase 3: Unbound ${B}</h2>
${tb(['Attack','Tell','Counter'],[
['Starfall Dive','A shrinking ring where it will land','Out of the inner ring; a tower in its path staggers it for 4 s. It stays down 2 s after'],
['Abyss Barrage','Rings in order, gold pips number each','Read the order and move with it'],
['Spiral Breath','Two turning arms of breath','The clear centre'],
['Anchor and Thrash','It coils, a purple flash','Use a Chain Anchor first; while bound its head takes 1.5×'],
['Last Breath','From 15% health','Two blocks of cover']])}
<p>One attack at a time, 2 s apart (1.5 s in Phase 3), only while the dragon is provoked and circling. Targets rotate between fighters. Old dragons telegraph faster, but never under a floor.</p>
<h3>Wild dragons</h3>
<p>A subset: strafe, charge, rake and chain, plus Starfall and the Sweep once cornered under 30% health. While hunting for their young they only strafe and charge.</p>
${sheet('plan-dragon-attacks-1','The attack board: fourteen attacks across three phases.')}`},
{title:'Fourteen attacks', html:`
${sheet('plan-dragon-attacks-2','Telegraphs and counters, attack by attack.')}
${sheet('plan-dragon-attacks-3','Phase 3, Unbound: anchors, the dive and the barrage.')}`},

// ===================== Travel =====================
{title:'The First-sight trip', html:`
<h2>Lock a light, pay XP, fly ${B}</h2>
<p class="lede">First-sight used to only show you stars. Now it takes you there. Look through a First-sight spyglass at a well, a gate, an Eyrie or a star, hold it, and the Lattice carries you.</p>
${steps([
['spyglass','Lock (half a second)','The price shows on the action bar and as a pale ghost section on your XP bar; a ring of 8 marks round the view turns gold, or dashed lilac if you can’t afford it'],
['xp-orb','Hold 2 seconds','Your levels drain evenly while the ring fills cyan. Move 1.5 blocks, get hurt or lower the glass and you get everything back'],
['portal','Fly the Lattice','The same flight as a well walk-in. Wells land you on the rim; a target inside a living domain lands you at its storm wall']])}
${tb(['Cost','Levels'],[
['Base','2'],['Per km of trip','+1'],['Per km from the target to its nearest well','+2'],['From the Overworld','+5'],
['A mount you ride','+2'],['Each leashed creature (up to 2)','+1'],['Cap','30']])}
<p>Up to 3 friends join by crouching within 3 blocks while you charge; each pays half from their own XP and lands in a ring round you. 60 s cooldown per player. Walking into a full well, Sealed First Liquid and Dimensional Phase with a lock all stay free.</p>`},
{title:'The First-sight trip', html:`
${sheet('plan-first-sight-trip-1','Through the glass: the lock, the price on the XP bar and the charge ring.')}
${sheet('plan-first-sight-trip-2','Friends crouching in, a mount, and the landing.')}
<p class="small">Your mount and leashed creatures are saved to you before the flight, so a crash or logout loses nothing.</p>`},
{title:'Constellations', html:`
<h2>Lines that mean something ${B}</h2>
<p>The sky used to join every star within 6,000 blocks in a shortest tree, so the lines and their counts were wrong. Now there is <b>one line per real pair</b>: each satellite’s star joins its own Eyrie and nothing else. A gate’s figure in the Lattice has 1 + its real link count of stars, the first at its heart. Wells keep their seeded figures.</p>
<p class="small">Count the lines from an Eyrie’s star and you know how many satellites it has.</p>`},
{title:'The Swingline', html:`
<h2>A grapple that never pulls ${B}</h2>
${blk('string','Swingline','Built','4 String, a Tripwire Hook and a Chorus Pith grip. Durability 192, mended with String (Unbreaking and Mending work). Also a rare vault find (4%).')}
<p>Throw it at any sturdy block face within 24. The rope only <b>holds</b>, up to 32 long: it never reels you in, so you swing.</p>
${tb(['Input','What it does'],[
['Jump','Climb the rope at ladder speed'],['Crouch','Let rope out'],['W A S D','Pump the swing while the rope is taut'],
['Let go in the air','Keep your fling speed for 1.5 s'],['Use while hanging, aimed at a block','Hand over hand: the old rope holds until the new hook bites'],
['Use while hanging, aimed at nothing','Let go']])}
<p>A latch resets your fall distance, so a good throw saves you from a drop. It follows your own gravity, so it works in Drift fields, Upfall flips and with Slow Falling. It slips on glass, ice, slime, honey, leaves, portals and Chain Posts. It never hooks creatures or players, and can’t be used while riding or gliding. Driftvine always bites, costs no wear, and knocks the berries off.</p>`},
{title:'The Swingline', html:`
${sheet('plan-swingline-1','The Swingline: the item, the throw, the swing.')}
${sheet('plan-swingline-2','Hand over hand across a gap, and a catch over the void.')}`},
{title:'The Amethyst Spyglass', html:`
<h2>Made at the smithing table ${B}</h2>
<p>Rowen: no new items, keep it simple. The Amethyst Spyglass is smithed: <b>Amethyst Shard</b> (template) + <b>Spyglass</b> + <b>Amethyst Block</b>. A First-sight enchantment and a custom name carry over. The old crafting recipes are gone. (An empty template slot was tried; 1.21.1 hides such recipes from the book and viewers, so the shard stays.)</p>
<p>The Anchored Upgrade now shows in JEI, EMI and REI too, as worked examples on elytra, netherite tools, a diamond chestplate, a trident, a bow and a shield.</p>
${sheet('plan-amethyst-spyglass','The smithing recipe and the glass.')}`},

// ===================== Gravity =====================
{title:'Upfall', html:`
<h2>Crystals that turn gravity over ${B}</h2>
<p class="lede">The Inverted Shelf used to only look upside down. Now gravity really flips, and it comes from a crystal, not from the biome. Upfall crystals are pearl white with a lilac-pink core (<code>#F4F0FF</code> / <code>#9C7BFF</code>): white means gravity turns, cyan means the Crystal Shelf, everywhere.</p>
${blk('upfall-cluster','Upfall Cluster','Built','Hung from a ceiling, it holds a flip field under it (5 × 10; 12 × 24 at the tip of a prism). Step in and gravity eases over, the camera rolls 180° over 6 ticks, and you walk the ceiling. Players, the mounts they ride and riders flip; mobs never do, and Void Drifters never do. Breaking one gives everything in its field 8 s of Slow Falling; leaving a field gives 2 s. Mined: 2-4 Upfall Shards. In a working field it ripens and you pick 1-2 shards by hand. With Silk Touch it goes home with you as a 3 × 6 field.')}
${blk('upfall-shard','Upfall Crystal','Built','The chandelier prisms, 10 to 24 long. Mined for shards.')}
<p>Falling “up” counts, but a flipped fall never does more than 6 blocks’ worth. At least 2 Driftvine hang within 4 blocks of every grown cluster, long enough to grab past its field, so breaking a crystal is never instant death.</p>`},
{title:'The gravity set', html:`
${blk('gravity-crystal','Gravity Crystal','Built','Upfall Shard + Drift Crystal + Ender Pearl. Use it under a ceiling within 24 blocks to flip yourself: 1 level, then 1 XP every 2 s. Use it again, run out of XP or leave the End and you drop back with 3 s of Slow Falling. End only.')}
${blk('lift-pad','Lift Pads, six ways','Built','Use an Upfall Shard on a Lift Pad to turn it to face the side you clicked. Sideways beams carry you along and hold you up, then ease you to a stop; down beams mirror up. End Rods still add reach. Chain pads to turn corners.')}
${blk('driftberries','Void Drifter: fed, leaping, gliding','Built','A Drifter has 3 Fed pips, shown as sparkles in its core. Hand-feed it Driftberries or Tendril Pods, or steer it under ripe Driftvine to graze. A full charged breach spends a pip and leaps about 20 blocks higher; hold jump at the top and its fins spread into a glide, 1 down for 4 forward, up to 40 blocks. A fed Drifter stranded on land hops off it. It never flips, and neither does its rider.')}
${sheet('plan-gravity-set-gravity-tools','Lift Pads in every direction, the held Gravity Crystal, and the Drifter’s graze, leap and glide.')}`},
{title:'The Inverted Shelf', html:`
<h2>A vertical, cave-like biome ${B}</h2>
<p>“Completely send it.” The Inverted Shelf no longer takes patches of the map. It is a <b>vertical biome</b> under other biomes’ islands: wherever a hanging range grows (under the Wastes, the Fen, Obsidian, Duskcap, a Ribbon or the Shelf), the band from y -14 up to just under the island is the Shelf. From the island’s top you’d never know.</p>
${tb(['What you find','Detail'],[
['<b>Upfall Chandelier</b>','The landmark, under big islands (radius 40+): a 2×2 core prism up to 24 long and a ring of 5-8 shorter pearl prisms tipped with clusters, the two shortest trailing long Driftvine'],
['Upfall Clusters','Scattered under the terraces, each with vines in reach'],
['Driftvine','Hangs everywhere: handholds, Swingline anchors, and berries the Drifters graze'],
['The Upturned dungeon','Its dungeon theme, reached through the flip fields'],
['Caches and ledges','Only reachable upside down']])}
<p class="small">Fields work in domain rims too, since the crystal, not the biome, turns gravity.</p>`},
{title:'The Inverted Shelf', html:`
${sheet('plan-biomes-inverted-shelf','The overhauled Shelf: the chandelier, flip fields, vines and a Drifter gliding under the island.')}
${sheet('plan-gravity-set-shelf-section','Cross-section of one Shelf: island on top, the hanging range, the flip band, the deep layer below.')}`},

// ===================== Biomes =====================
{title:'Every biome, a reason to go', html:`
<h2>Eleven biomes, eleven landmarks ${B}</h2>
<p class="lede">Rowen: the biomes “still need to look much better”, and everything needs to be useful. Every biome now has one landmark you can read from far off, its own fog and water, a dungeon theme, and finds that each have a job. Almost all of it reuses what the End already had.</p>
${tb(['Biome','Landmark','Why go'],[
[BI('grove')+' Chorus Grove','Elder Pith, 26-30 tall, over a joined canopy','Pith wood, Wyrm Eggs, geode amethyst'],
['Breath Fen','Rookery Stack, 18-24 tall','Tears, Grazers, a swim-up tear-fall'],
['Duskcap Forest','Elder Duskcap, 26-30 tall','Bouncing caps, Spore Puffs'],
[BI('wastes')+' End Wastes','Waymark Arches, 18-26 tall','The way to the wells; Liths'],
['Obsidian Wastes','Shard Crown, blades to 18','A low-gravity tip, crystal buds near home'],
['Ribbons','Wayposts, 30-36 tall','A respawn point far out; change layers without pearls'],
[BI('crystal')+' Crystal Shelf','Crystal Cathedral, 22-28 tall','Shelf Crystal, a bud-farm start, a First-sight star'],
[BI('kelp')+' Void Kelp Forest','The Bell, a ring of tendrils','The Drifter’s fuel stop and nursery'],
[BI('margin')+' First Margin','Waymast, 16 tall','The Wellkeeper’s daily ask, at a glance'],
[BI('inverted')+' Inverted Shelf','Upfall Chandelier','Upfall Shards, the Gravity Crystal'],
['Deep layer','Tearspout, 30-40 tall','Hoard veins, Abyss Moss, a lift home']])}
${sheet('plan-cyan-biomes-biome-lineup','The landmarks side by side, to scale.')}`},
{title:'The Wastes share', html:`
<h2>Wastes at 40 to 50% ${B}</h2>
<p>The three plain “Wastes” biomes (End Wastes, Obsidian Wastes and the Ribbons) were about 60% of the End. Together they are now 41 to 51% per seed, and the End Wastes is still the commonest single biome. The Grove fills more of a domain (60%), the Crystal Shelf starts nearer, and the Fen and Duskcap patches are bigger.</p>
${bars([['End Wastes + Obsidian + Ribbons',47,'about 47%'],['Chorus Grove',18,''],['Crystal Shelf and Kelp',17,''],['Breath Fen',8,''],['Duskcap Forest',5,''],['First Margin',5,'']])}
<h3>More Liths</h3>
<p>Liths are commoner everywhere (4 lanes a region, not 3), and a quarter of 512-block regions are <b>Lith-rich</b>: up to 12 lanes over gaps as narrow as 12 blocks, ferrying you across fields of small islands.</p>
<p class="small">The bars are a rough split for a typical seed; only the Wastes share is a tested target.</p>`},
{title:'Chorus Grove', html:`
<h2>Chorus Grove ${B}</h2>
<p><b>Landmark: the Elder Pith.</b> One per pocket, at its deepest point: 26-30 tall on a 3×3 trunk with a flared foot, a geode hollow in the foot every time, and four arms rising into crowns. Round it, a <b>joined Pith Canopy</b> (a tree every 8 blocks, 12-16 tall), with about one cell in five left open as a gap a Vaulter can leap through.</p>
${tb(['Find','Its job'],[
[I('chorus-pith')+' Pith wood','The End’s only wood'],
[I('amethyst')+' Geode amethyst','The Amethyst Spyglass'],
[I('wyrm-egg')+' Wyrm Eggs','They favour the Elder’s crown (4× nearer). And they are good food: 10 hunger, 1.0 saturation. Use in the air to eat, on a block to set it down'],
[I('driftberries')+' Driftberries','Tame Vaulters, feed Drifter pips'],
['Wyrm Clutches','A ring of Pith logs on Breath Moss round 3-5 brood eggs that never hatch, in a domain’s rim band. While one egg remains, the clutch holds life 0.5 out to 40 blocks: a patch that stays alive on its own']])}
<p>When the dragon dies, the grove visibly withers: plain and stabilised chorus turn Unstable, one way, except where a clutch keeps life. Dungeon: Hollow Pith.</p>
${sheet('plan-biomes-chorus-grove','Chorus Grove: the Elder Pith over the joined canopy.')}`},
{title:'Breath Fen', html:`
<h2>Breath Fen ${B}</h2>
<p><b>Landmark: the Rookery Stack.</b> One per fen, an 18-24 block pillar in the deepest of the hollow’s 4-5 terraced rings of pools. Grazers nest on its ledges, and a real tear-fall runs down one side: swim up it as a lift out of the hollow.</p>
${tb(['Find','Its job'],[
[I('void-tears')+' Void Tears, Tear Cubes, Tear Frogs','Bottles, froglights, the frog loop'],
[I('grazer-flank')+' The biggest Grazer herd','Flank and Breath Gel for the Wellkeeper’s asks'],
['Fen Silt','A renewable home tear pond, but only in a living domain or a Heart’s zone']])}
<p>A dead fen goes grey (water #5E6670) and a few Peeled wander in. Dungeon: the Drowned Cistern (Drained when quiet).</p>
${sheet('plan-biomes-breath-fen','Breath Fen: terraced pools round the Rookery Stack.')}`},
{title:'Duskcap Forest', html:`
<h2>Duskcap Forest ${B}</h2>
<p><b>Landmark: the Elder Duskcap.</b> One per patch: 26-30 tall, a cap of radius 10, bracket caps up the stem as bounce steps, and an urn and an End Rod on top. Round it, dense staggered groves you can bounce through cap to cap.</p>
${blk('spore-puff','Spore Puff','Built','The forest’s one new block. Step on it and it lifts you about 9 blocks, then 3 s of Slow Falling. A home puff works anywhere, recharged with Breath Gel.')}
${tb(['Find','Its job'],[
['Lit caps','Bounce with no fall damage, a home bounce pad. Caps bounce only while lit: a dead forest loses its bounce'],
['Duskcap Stew','Night Vision, with a job now in caves and the deep layer'],
['Duskcaps','On the Wellkeeper’s ask list']])}
<p class="small">Vanilla mycelium stays; no new soil. Dungeon: the Sporehall (Dim when quiet).</p>
${sheet('plan-biomes-duskcap-forest','Duskcap Forest: the Elder Duskcap and its bracket caps.')}`},
{title:'End Wastes', html:`
<h2>End Wastes ${B}</h2>
<p>Still the commonest biome, and still the End you know, but it points somewhere now.</p>
<p><b>Landmark: the Waymark Arches.</b> 18-26 tall, about one every 800 blocks, each opening facing the nearest First well, with a lamp and an arrow. Follow the arches to the wells and their causeways.</p>
${tb(['Find','Its job'],[
['Worn End Stone crests','A fed Scutter digs them for Architectural Fragments (2%): renewable, but rare'],
[I('hoard-crystal')+' Exposed Hoard Crystal seams','XP'],
['Liths','More of them, and Lith-rich regions that ferry you across many small gaps']])}
<p class="small">Dungeon: the Fallen Spire.</p>
${sheet('plan-biomes-end-wastes','End Wastes: a Waymark Arch facing its well.')}`},
{title:'Obsidian Wastes', html:`
<h2>Obsidian Wastes ${B}</h2>
<p><b>Landmark: the Shard Crown.</b> An obsidian mound with a near-upright blade of 15-18 (never taller than 18, so the dragon’s pillars stay the tallest dark spikes) and 3-5 blades leaning out round it, veined with crying obsidian.</p>
${tb(['Find','Its job'],[
[I('drift-crystal')+' A grown Drift Crystal on the tallest tip','A real low-gravity pocket, from a block, not the biome; the blade tips’ Shelf Crystal Buds regrow in it. Inside a domain it is a Shelf Crystal Cluster instead'],
['Shardmoles','Here at half their Shelf rate'],
['Crying obsidian','On the Wellkeeper’s ask list (6)'],
[I('lift-pad')+' A dormant Lift Pad','In a quarter of the First’s quarries, under the lift frame: ride out, or take it home']])}
<p class="small">Dungeon: the Keeper Chain-Forge (Cold Forge when quiet).</p>
${sheet('plan-biomes-obsidian-wastes','Obsidian Wastes: a Shard Crown with its low-gravity tip.')}`},
{title:'The Ribbons', html:`
<h2>The Ribbons ${B}</h2>
<p>The strips are wider, more random and filled out: irregular masses, not a single line of blocks. The biome is happy to be mostly empty.</p>
<p><b>Landmark: the Wayposts.</b> 30-36 block stair towers where two strips cross. Climb one to change layers without pearls. On top, a respawn anchor you charge with Sealed First Liquid: a far-out respawn point. Each Waypost is a First-sight star you can travel to.</p>
${tb(['Find','Its job'],[
['Fragment cores','In about 10% of big rubble lumps'],['Mobs under the strips','Peeled and others in the shade'],['Liths','Ferries between strips']])}
<p class="small">No paved road and no speed from it. Dungeon: the Long Road, a moving run along a strip.</p>
${sheet('plan-biomes-ribbons','The Ribbons: a Waypost where two strips cross.')}`},
{title:'Crystal Shelf', html:`
<h2>Crystal Shelf ${B}</h2>
<p>The Shelf mostly ignores the dragon: its crystals look and grow the same whether the cluster’s dragon lives or not. Rim patches are Void Slate.</p>
<p><b>Landmark: the Crystal Cathedral.</b> A 22-28 block cyan spire ringed by 4-6 more, at most one per patch (some have none). Its crown is a First-sight star you can travel to. Under it, the <b>Undercroft</b>: a guaranteed bud-farm start and an urn.</p>
${tb(['Find','Its job'],[
[I('shelf-crystal')+' Shelf Crystal','Drift Crystals, spyglasses, the Drifting Ender Eye'],
[I('shelf-bud')+' Buds','Crystal farms, the Gravity Crystal'],
['Low gravity','Learn the gravity set here; Drifter glides run twice as far']])}
<p class="small">Dungeon: the Shulker Hive Spire (Hollow Geode when quiet).</p>
${sheet('plan-biomes-crystal-shelf','Crystal Shelf: the Cathedral and its Undercroft.')}`},
{title:'Void Kelp Forest', html:`
<h2>Void Kelp Forest ${B}</h2>
<p>Always alive, whatever the dragons do.</p>
<p><b>Landmark: the Bell.</b> A hollow ring of 22-30 block tendrils where Drifters gather and breed (up to 12). Every tendril is a ladder and a soft landing.</p>
${tb(['Find','Its job'],[
[I('tendril-pod')+' Tendril Pods','Each fills one Drifter leap pip: the forest is the ride’s fuel stop'],
['Deep tendrils','Some reach down to the deep layer: a natural ladder between layers'],
['Frogs, froglights, motes','The small-life loop']])}
<p class="small">Dungeon: the Drowned Curtain.</p>
${sheet('plan-biomes-void-kelp-forest','Void Kelp Forest: the Bell, with Drifters gathering.')}`},
{title:'First Margin', html:`
<h2>First Margin ${B}</h2>
<p><b>Landmark: the Waymast.</b> A 16-block mast at each well’s court with a star-gold lamp that reads for you alone: <b>gold</b>, an ask is open for you (the asked item floats over it); <b>cyan</b>, you answered today; <b>dark</b>, the well is dry or its First are gone. At the end of every causeway the next well’s mast shows in the fog, and every fifth causeway stone carries an End Rod.</p>
${tb(['Find','Its job'],[
['The Wellkeeper’s daily ask','Four a day, each sending you down the causeway to the next well'],
['The First’s totem','Grows with answered asks; at full height, +1 reward roll'],
[I('first-liquid')+' First Liquid','Well travel, Rift Gate repairs'],
['Fragment Rubble','At failing border wells']])}
<p class="small">A well drained three days running no longer loses a cairn block. Dungeon: the Sunken First Reliquary.</p>
${sheet('plan-biomes-first-margin','First Margin: the Waymast lamp over a well’s court.')}`},

// ===================== Caves =====================
{title:'Five cave biomes', html:`
<h2>Small biomes under the islands ${B}</h2>
<p class="lede">Rowen asked for a few small cave biomes built like the Inverted Shelf: vertical, inside other biomes’ islands. Each has a landmark, a use, and no more than one or two new pieces.</p>
${tb(['Cave','Under','Landmark','New'],[
['<b>Weeping Grotto</b>','Wastes, Fen, Kelp','The Weeping Stair','Weeping Stone'],
['<b>Lantern Hollow</b>','Grove, Duskcap','The Moth Flue','Moth Roost'],
['<b>Crystal Hollow</b>','End and Obsidian Wastes','The Choir Tree','Chime Crawler, Chime Nest'],
['<b>Deep Breach</b>','Big islands','The Throat','Breathing Slate'],
['<b>Heart Hollow</b>','Wastes, domain rims','The Heart Tree','Heartvein, Pulse Pod']])}
<h3>Seams worth the dark</h3>
<p>Under all of them, the End caves got a way in and something to find (PR 356): seam mouths open from caves up to the sky, sealed caches behind a framed Void Slate mark hold pearls, Fragments, First Liquid and rarer things, and breaking one hatches the Crawler Sacs round it. Light is the counter.</p>`},
{title:'Weeping Grotto', html:`
<h2>Weeping Grotto ${B}</h2>
<p><b>Landmark: the Weeping Stair.</b> 5-7 terraces of still tear pools under dripping stalactites, y 10-40 under the Wastes, the Fen and the Kelp Forest. Pools can be deep, but every floor is sealed stone: tears in the grotto never send you home, so they are safe to swim.</p>
${blk('weeping-stone','Weeping Stone','Built','Drips into a cauldron below it: about one bottle of Void Tears every 7-8 minutes. Renewable tears, and a new Wellkeeper ask.')}
<p>A <b>brood pool</b> buds tiny Tear Cubes for a frog and froglight farm, and works anywhere in the End. Frogs take their host biome’s colour. Froglights keep Crawlers out.</p>
${sheet('plan-biomes-tear-grotto','Weeping Grotto: the stair of pools.')}`},
{title:'Lantern Hollow', html:`
<h2>Lantern Hollow ${B}</h2>
<p><b>Landmark: the Moth Flue.</b> A dome 32-40 wide under the Grove and Duskcap Forest (y 14-50), with 6-10 glowing Moth Roosts and a chorus garden under a chimney. The way down looks natural: a ragged, overgrown mouth with chorus and Duskcaps spilling over the lip, flaring out gradually. At night the moths fly up the chimney as a plume: that is how you find it.</p>
${blk('moth-roost','Moth Roost','Built','Works like a bee nest: shear it for Moth Dust, but only with a calming light near, or the moths scatter and the dust is lost. A full roost is a fuel-free light 10, glowing through pale star-gold seams. Silk Touch keeps the moths inside.')}
<p>Moth Dust is the chorus bone meal (it grows chorus flowers, ripens buds, spreads Breath Moss and Grove Sprouts) and a Wellkeeper ask; here it is farmable at last: up to 5 in a roost, 3 a shearing. The chimney is a ready-made Lift Pad shaft. A quiet hollow comes back if you plant chorus flowers in its garden.</p>
${sheet('plan-biomes-moth-cavern','Lantern Hollow: the dome, the roosts and the chimney.')}`},
{title:'Crystal Hollow', html:`
<h2>Crystal Hollow ${B}</h2>
<p><b>Landmark: the Choir Tree.</b> A 2×2 amethyst trunk floor to roof, with a sealed cache at its foot, inside End Wastes and Obsidian Wastes islands.</p>
${blk('amethyst','Chime Crawler','Built','An amethyst Seam Crawler: hostile, it nests and breeds. Nests are fed 2 Amethyst Shards. Buds regrow only while crawlers live: a movable amethyst farm.')}
<h3>The hush</h3>
<p>Right-click any Amethyst Block or cluster in the Hollow, empty-handed or with anything, to ring it. The chime freezes every Chime Crawler within 8 blocks for 3 s, and that block goes dull and silent for 10 s, so you keep moving to fresh crystal. The Choir Tree’s trunk rings out to 16 blocks, once a minute. Not the Tuning Fork: the amethyst itself.</p>
<p class="small">Amethyst for the Amethyst Spyglass and tinted glass, string, shards and the cache. Dungeon: the Chime Warren.</p>
${sheet('plan-biomes-crystal-hollow','Crystal Hollow: the Choir Tree and its crawlers.')}`},
{title:'Deep Breach', html:`
<h2>Deep Breach ${B}</h2>
<p><b>Landmark: the Throat.</b> About one per 720 × 720 blocks, a cyan-lit bell 20-28 wide opens out of a big island’s keel into the deep layer, its mouth open to the sky. It is the way down with no blind jump: ledges, vines, and a Void Tears catch pool at the bottom.</p>
${blk('breathing-slate','Breathing Slate','Built','Its drafts lift you back up the Throat. Placed, it works only in the Deep Breach and the deep layer.')}
<p>Hoard Crystal at twice the rate. The <b>Drowned Reliquary</b> dungeon sits at the breach’s landing: the breach is its front door.</p>
${sheet('plan-biomes-deep-breach','Deep Breach: the Throat from the island down to the deep layer.')}`},
{title:'Heart Hollow', html:`
<h2>Heart Hollow ${B}</h2>
<p><b>Landmark: the Heart Tree.</b> A natural Dragon Heart in a basket of Heartvein, 20-24 tall, beating every 2 s, in a tiny underground biome full of life. In the Wastes, and on the outer rims of domains (weight 0.3).</p>
${tb(['Find','Its job'],[
[I('dragon-heart')+' The Heart','A Dragon Heart without a fight. Take it and the hollow fades over 3 days; set any Heart back and it relights'],
['A cradled Heart','A life source: 0.5 out to 40 blocks, keeping the island above half alive. A fixed radius, no creeping spread'],
[I('heartvein')+' Heartvein','Build your own cradle: 9 Heartvein woken with 9 Dragon Scales, and a Heart: life 0.5 out to 24'],
[I('pulse-pod')+' Pulse Pods','Regeneration food, Grazer breeding, a Wellkeeper ask']])}
<p class="small">Cradles feed the same life hook as the Grove’s Wyrm Clutches.</p>
${sheet('plan-biomes-heart-hollow','Heart Hollow: the Heart Tree in its basket of Heartvein.')}`},

// ===================== Small things, and later =====================
{title:'Smaller changes', html:`
<h2>Small things ${B}</h2>
${tb(['Change','Detail'],[
['<b>One altar per End City</b>','Each city keeps its single one-time Void Altar on its base floor (later the spent altar serves Overcharge). Vault rooms no longer roll extra altars'],
['<b>The first ender chest</b>','A guide chapter and a fifth Threshold surveyors’ book (survey libraries, map rooms) tell it: a First Relay is obsidian, an Eye of Ender and an Architectural Fragment. Builders who couldn’t cut the First’s geometry set an eighth obsidian where the fragment goes, so their chest opens only onto your own pocket. That is why an ender chest reaches your Relay store, and why a fragment in place of the eighth obsidian crafts a true Ender Relay'],
['<b>The Wellkeeper asks</b>','Every well with a Wellkeeper asks for one everyday End drop a day, up to four; Abyss Moss, Hoard Crystal, crying obsidian, Duskcaps, tears and Pulse Pods joined the list'],
['<b>The First’s causeways</b>','Each well joins its two nearest wells by a bowed chain of stepping-stone islets'],
['<b>Biomes never give effects</b>','Effects come from blocks and items: a Spore Puff, a crystal, a Lift Pad, food']])}`},
{title:'Next: the sky', html:`
<h2>The sky layer ${st('Later')}</h2>
<p>The one thing this round left for later. Rowen: about four biomes high above the domains, too high to see normally, and the place the dragons come from: the sky is the dragons’ origin.</p>
<p>The design so far: the world top raised to y 447, a sky layer at y 320-432 built as structures (not taller terrain noise), hidden under a client-drawn “Starveil” at y 288. First the <b>High Roost</b> over each Eyrie (Breath Thermals while the dragon lives, an Elder Perch, Stormglass), then <b>the Halo</b> (star-lit rings round a Fixed Star you can travel to).</p>
${sheet('plan-biomes-sky-layer','The sky layer above a domain, for a later update.')}
<p class="small">Also later: new ranged weapons and tools for the fight (Rowen: vanilla’s ranged options are mid).</p>`}
];

// Insert the chapter right after Contents (pages render in array order).
const {pages, chapters} = window.BOOK;
let at = -1; pages.forEach((p, k) => { if (p.ch === 'contents') at = k; });
pages.splice(at + 1, 0, ...P.map(p => Object.assign({ch:'abyss'}, p)));
window.BOOK.addChapter('contents', 'abyss', 'What’s new: the abyss round');
}
