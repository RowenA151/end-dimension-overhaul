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

const sheet = (f, c) => `<figure class="sheet"><a href="shots/${f}.jpg" target="_blank" rel="noopener"><img src="shots/${f}.jpg" alt="${c.replace(/<[^>]+>/g,'')}" loading="lazy"></a><figcaption>${c} <span class="small">Tap to zoom.</span></figcaption></figure>`;
const B = st('Built');
const sw = (hex, name) => `<span class="swatch" style="background:${hex}"></span><code>${hex}</code> ${name}`;

const P = [
// ===================== Colour =====================
{title:'Abyss cyan', html:`
<h2>The End’s colour</h2>
<p>The End’s colour is <b>abyss cyan</b>, bright and pale-edged so it never reads like the Warped Forest’s dark teal, with a <b>pale star-gold</b> accent for the First and for anything that says “this is yours”. Red and orange belong to the Nether and appear nowhere in the End.</p>
<p>${sw('#3FE6D2','abyss cyan')} · ${sw('#C8FFF6','pale')} · ${sw('#0E2A3A','navy')} · ${sw('#E8DFAE','star-gold')}</p>
${sheet('plan-colour-end-colour-options','One island in purple, in abyss cyan, in cyan with star-gold, and in jade.')}
<p class="small">Cyan’s home is the Crystal Shelf and the Void Kelp Forest; elsewhere it shows only as glowing tips, lamps and dungeon blocks, so it stays special.</p>`},
{title:'Every biome its own sky', html:`
<h2>Fog, water and sky per biome</h2>
<p>Every biome has its own fog, water and sky, and tear pools above the sea take their biome’s water colour, blended at the borders. The sea itself stays near-black violet, so it reads as the void.</p>
${tb(['Biome','Fog','Water','Sky'],[
['Breath Fen',sw('#7FA9B0',''),sw('#3FE6D2',''),sw('#202A2C','')],
['Chorus Grove',sw('#7A5AA6',''),sw('#5A3F8A',''),sw('#1E162A','')],
['Crystal Shelf',sw('#24606E',''),sw('#3FE6D2',''),sw('#09181C','')],
['Duskcap Forest',sw('#4A3E6E',''),sw('#3A2F5A',''),sw('#12101C','')],
['End Wastes',sw('#6C6890',''),sw('#0E2A3A',''),sw('#1B1A24','')],
['First Margin',sw('#8A8478',''),sw('#0E2A3A',''),sw('#22211E','')],
['Inverted Shelf',sw('#3A3456',''),sw('#4E4A7A',''),sw('#0E0D16','')],
['Obsidian Wastes',sw('#2E2650',''),sw('#18122A',''),sw('#0C0A14','')],
['Ribbons',sw('#5E6A86',''),sw('#0E2A3A',''),sw('#181A22','')],
['Void Kelp Forest',sw('#163A52',''),sw('#0E2A3A',''),sw('#060E14','')],
['Deep layer (deep_shelf)',sw('#0E2A3A',''),sw('#1F7A80',''),sw('#030A0E','')],
['Weeping Grotto (cave)',sw('#14363F',''),sw('#1F7A80',''),sw('#14363F','')],
['Lantern Hollow (cave)',sw('#2A2240',''),sw('#1F7A80',''),sw('#2A2240','')],
['Crystal Hollow (cave)',sw('#352A5C',''),sw('#1F7A80',''),sw('#352A5C','')],
['Deep Breach (cave)',sw('#1B4A55',''),sw('#1F7A80',''),sw('#1B4A55','')],
['Heart Hollow (cave)',sw('#2B1D3F',''),sw('#3FBFBF',''),sw('#2B1D3F','')]])}
`},
{title:'The biomes in cyan', html:`
${sheet('plan-cyan-biomes-biomes-sheet','Every biome in abyss cyan, each with one silhouette you can read from 15-30 blocks off.')}
${sheet('plan-cyan-biomes-before-after','The same island in purple and in abyss cyan.')}`},

// ===================== Deeper End =====================
{title:'The deeper End', html:`
<h2>Down to y -64</h2>
<p class="lede">The End runs from y -64 to 255. The tear sea lies at y -56, and falling in sends you home. Between the islands’ keels and the sea is the <b>deep layer</b>.</p>
${tb(['Height','What is there'],[
['255','Build limit'],['127','Top of the island terrain'],
['-6 to 8','The fog veil: from above you see only a faint cyan hint at island rims'],
['-14 and up, under islands','The Inverted Shelf, where a hanging range grows'],
['-15 to -40','Floating Void Slate slabs, Tearspouts, Abyss Moss, Hoard Crystal veins'],
['-56','The tear sea (falling in sends you home)'],['-64','The floor']])}
${sheet('plan-deeper-end-layers','The layers, top to bottom: islands, veil, hanging Shelf, slabs, the sea.')}
`},
{title:'The deep layer', html:`
<h2>Slabs over the sea</h2>
<p>About one lens-shaped Void Slate slab in every five 64-block cells (more under the Kelp Forest and the Shelf, fewer under a domain’s heart), tops between y -15 and -30, never touching an island’s keel. The whole band is the <b>deep_shelf</b> biome: navy fog that closes to 64 blocks, pools of #1F7A80, few Endermen.</p>
${blk('tearspout','Tearspout','Built','A 5-wide column of rising Void Tears through a hole in a wide slab, 30-40 tall. It lifts you (0.6 blocks a tick, half that where the dragons above are dead, never stops), crouch sinks you, and a fall into it is caught at once. Not a fluid, so it never sends you home. A glass bottle in it fills a Bottle of Void Tears.')}
${blk('tearspout','Great Spout','Built','About one in every two 640-block regions rises from the sea beside a big island’s rim all the way to its top: the way home without pearls.')}
${blk('abyss-moss','Abyss Moss','Built','Grows on slab tops. Light 4 (1 where the dragons are gone), and no monster spawns on it. Cuts fall damage by 80%. Smelts to Cyan Dye. The Wellkeeper asks for 8.')}
${blk('hoard-crystal','Hoard Crystal veins','Built','On slab rims at three times the island rate: the deep layer is where XP-rich crystal is.')}
<p class="small">Rare one-deep tear pools sit sealed on slab tops: wet, never a way home.</p>`},
{title:'The deep layer', html:`
${sheet('plan-biomes-deep-layer','The deep layer: slabs, a Tearspout, Abyss Moss and the navy fog.')}
${sheet('plan-deeper-end-deep-view','Looking out from a slab towards the islands above the veil.')}`},
{title:'Biomes by height', html:`
<h2>A 3D biome source</h2>
<p>Under the surface map, biomes are chosen by height too: the biome source asks a list of <b>vertical rules</b> first, the way vanilla picks Lush Caves. A rule names the surface biomes it may sit under, a height band, and a cheap test; the first that matches wins. The rules are pure maths on the lattice, so they are safe under C2ME.</p>
${tb(['Rule','Under','Band'],[
['Deep layer (deep_shelf)','everywhere','y -60 to -8'],
['Inverted Shelf','any island with a hanging range','y -14 up to just under the island'],
['Weeping Grotto','End Wastes, Breath Fen, Void Kelp Forest','y 20 to 44'],
['Lantern Hollow','Chorus Grove, Duskcap Forest','y 18 to 48'],
['Crystal Hollow','End Wastes, Obsidian Wastes','y 20 to 44'],
['Deep Breach','big keeled End Wastes, Obsidian, Duskcap and Fen islands, about one per 720 × 720','the keel down to the deep layer'],
['Heart Hollow','End Wastes, Grove, Fen, Duskcap, Obsidian','y 22 to 54']])}
<p class="small">A cave biome never changes the surface above it.</p>`},

// ===================== Dungeons =====================
{title:'Repeatable dungeons', html:`
<h2>One dungeon system, used everywhere</h2>
<p class="lede">Every offshoot dungeon island runs on the Trial Chamber model: a block you wake, waves against a clock, a vault that pays each fighter once, and a cooldown per player. What fills it comes from where it stands.</p>
${steps([
['trial-core','Wake the Trial Core','Right-click the core in the middle of the arena. Everyone in the arena joins the run'],
['clock','Three waves, one clock','Six minutes for all three waves; the run fails if the clock runs out or the arena is empty for 20 s. The clock and wave count show on the action bar (no screen). Creatures are kept in the arena and go for the nearest fighter'],
['guarded-vault','The Trial Vault pays','On a clear it opens once for every fighter who is owed, and loot pops out of its face'],
['clock','Cooldown','30 minutes of game time per player at that core. Someone on cooldown can still help, unpaid']])}
${tb(['Run','Creatures','Loot'],[
['Normal','The theme’s three waves','Theme table + the common dungeon table; a Threshold Key 20% of the time'],
['Keyed (hold a Threshold Key when you wake it; the key is used up)','1.5× as many, +50% health','Keyed table on top, so a key back 60% of the time']])}
<p>Your <b>first clear always pays a Threshold Key</b>: that is the key to the dragon.</p>`},
{title:'Repeatable dungeons', html:`
${sheet('plan-satellite-dungeons-loop','The loop: from the satellite’s waystone through the offshoot gate to a dungeon island, the run, the vault, the cooldown and home.')}`},
{title:'Themes from biome and life', html:`
<h2>The dungeon reads its island</h2>
<p>A dungeon has no fixed theme: when a run starts it looks at the biome under the core and at the dragon life there, and picks from a data table (<code>dungeon_themes/*.json</code>). The same island plays differently after its dragon dies.</p>
${tb(['Biome','Alive','Quiet'],[
['Chorus Grove','Hollow Pith: Seam Crawlers and endermites, then Aberrants and a Shellward','Hollow Pith, quiet: endermite swarms, Aberrants, then Peeled'],
['Breath Fen','Drowned Cistern','Drowned Cistern (drained)'],
['Duskcap Forest','Sporehall','Dim Sporehall'],
['End Wastes','Fallen Spire','Fallen Spire, quiet'],
['Obsidian Wastes','Keeper Chain-Forge','Cold Forge'],
['Ribbons','The Long Road: a run along the strip','The Long Road, quiet'],
['Crystal Shelf','Shulker Hive Spire (Undercroft)','Hollow Geode'],
['Void Kelp Forest','Drowned Curtain','Wayfarer Ruin'],
['First Margin','Sunken First Reliquary','Sunken First Reliquary'],
['Inverted Shelf','Upturned','Upturned'],
['anywhere else','Wayfarer Ruin','Wayfarer Ruin']])}
<p class="small">Each theme has its own waves and loot table. On top of it every vault rolls the common dungeon table.</p>`},
{title:'Themes from biome and life', html:`
${sheet('plan-satellite-dungeons-themes','Three of the themes in cutaway: the Shulker Hive Spire, the Sunken First Reliquary and the Keeper Chain-Forge.')}`},
{title:'Offshoot dungeon islands', html:`
<h2>Every offshoot gate leads to a dungeon</h2>
<p>The extra Rift Gates on a satellite’s waystones lead to <b>offshoot dungeon islands</b> 1,000 to 1,500 End blocks out: a round arena on its own tapering knot of stone, a pillar ring with End Rods, the Trial Core on a dais, the Trial Vault facing it, and the gate home at the near rim. The arena’s stone follows the biome: obsidian, purpur, First brick, mossy or Void Slate.</p>
<h3>Which portal is which</h3>
${tb(['Gate','How it looks','Where it goes'],[
['The arrival room’s own gate','Chains across it until a Threshold Key opens it; Jade: “Leads to the dragon’s Eyrie”','The Eyrie and the dragon'],
['Dungeon waystones','Teal Void Froglights on the posts and a froglight post where the arrow lies','A dungeon island far out (“a Trial Core waits there, not the dragon”)'],
['The Well waystone','A sculk ring and a First cairn with an End Rod','The rim of a First well'],
['The Keeper’s waystone','Blue soul lanterns','The Keeper’s dungeon']])}
<h3>Satellites per cluster</h3>
<p>A cluster has 3 to 7 satellites, almost always 3 to 5 (6 or 7 in about one cluster in twenty).</p>
${bars([['3',32,''],['4',32,''],['5',32,''],['6',5,''],['7',1,'']])}`},
{title:'The Threshold Key', html:`
<h2>The Threshold Key</h2>
<p>One key, three thresholds: it opens the Keeper’s vault, frees a satellite’s chained Rift Gate, and opens the arrival room’s sealed gate to the dragon (the key is used up).</p>
${blk('trial-key','Threshold Key','Built','From the Threshold Keeper, from your first dungeon clear (always), and now and then from a Trial Vault. Held when you wake a Trial Core, it makes the run keyed and is used up. Tagged <code>#endoverhaul:dragon_portal_keys</code>.')}
<h3>Why the dragon waits behind a key</h3>
<p>Players learn the End’s mechanics before the fight. The arrival room’s gate to the Eyrie is generated sealed; a dungeon key opens it, and once a link has been lit a resummon never seals it again. The dragon’s death opens it too.</p>
<p>The only other way in is a real stronghold End portal, which drops you straight onto the Eyrie, into the fight. Anyone who skipped the dungeons will likely die.</p>`},

// ===================== Dragon =====================
{title:'A real boss fight', html:`
<h2>The fight</h2>
<p class="lede">The Eyrie Dragon is a real boss: aggressive, solid, unable to fly through walls, with three phases of four or five attacks each, some spread wide and some choreographed, every one with a clear tell.</p>
${tb(['Phase','When','What it is about'],[
['1. Tower Watch','While a tower crystal stands','Climb the towers and break the crystals while the dragon guards them. Crystals still heal it'],
['2. The Hunt','Every crystal gone','It hunts: charges, sweeps and chains, with its body solid enough to bait into a tower'],
['3. Unbound','35% health and below','Faster attacks, a Starfall Dive, Chain Anchors to hold it down. It still lands now and then for short ground windows']])}
<p>Every attack has a telegraph of at least a second, a counter, and fair damage. There is no health floor. Purple breath, cyan markers, pale-gold chains: no fire anywhere.</p>
${sheet('plan-crystal-towers-fight-phases','The fight on the nest: climbing the towers, the dragon stopped by a tower, and a ground window.')}`},
{title:'A solid body', html:`
<h2>It can’t fly through walls</h2>
<p>Vanilla’s dragon clips through anything. This one has a <b>hull</b>: a chain of boxes along its neck and body (12.5 long, 4.6 wide, 3.6 tall, scaled for wild and old dragons), and every move is clipped against the blocks round it.</p>
${tb(['Rule','What happens'],[
['Look-ahead','Three probes 16 blocks ahead pull it up and slow it before a wall; a second nose probe tells a wall it can climb from one it must turn away from; wing tips tuck in tight spots'],
['Wall stagger','A charge into a wall faster than 0.6 blocks a tick staggers it for 3 s: it recoils, sinks 4 blocks, and takes 1.5× damage. During a charge the probes are off: that is your chance to bait it'],
['Never breaks blocks','Obsidian, End Stone, towers and your base stay whole (one config switch turns breaking back on)'],
['Never trapped','Wedged 2 s it climbs; 4 s and it slips free for 2 s. Landing on its own nest uses the old ghost body, and it rises straight up out of it before it flies off']])}
<p class="small">Wild and Eyrie dragons both have it; young dragons don’t fight.</p>`},
{title:'Crystal towers', html:`
<h2>Climb to the crystal</h2>
<p>Every crystal pillar is a tiny structure you climb. The ladder faces the nest, so climbers face the fight.</p>
${tb(['Tower','Share','The climb'],[
['<b>A. Caged Ladder Spire</b>','the standard','A ladder up one face to an iron-bar cage with one doorway over the ladder. It can’t be shot from the ground; someone has to climb, pinned to one face while the dragon dives'],
['<b>B. Ruined Rune Pillar</b>','about 30%','Rune bands every 6 blocks, a broken top, an End Stone Brick stair spiralling up with two missing steps to hop. The crystal is open: the easy one, still bow-able'],
['<b>C. Watchtower</b>','one per Eyrie, the tallest','A ladder to a guarded balcony halfway (two Shulkers hold the walkway), a second ladder round the far side, a cage at the top']])}
<p>A tower’s own crystal blows at power 2, not vanilla’s 6, and breaks no blocks, so whoever climbed survives and the tower stays for cover and anchors. No fire on the tops.</p>
${sheet('plan-crystal-towers-towers','The three towers at block scale, a player beside each.')}`},
{title:'The drawn chain', html:`
<h2>One chain, drawn the whole way</h2>
<p>A chain is a real thing: a slow projectile drawn all the way back to where it is fixed. It turns at most 3° a tick, so a sharp turn slips it, and a block in its way stops it (cover is a counter). A caught flier has their elytra folded for 5 s and is dragged down with no fall damage. Over open void with no land under the chain’s fixing, it rattles off and lets you fly.</p>
${tb(['Who shoots it','When'],[
['<b>Chain Posts</b>','At a flier in range; one chain in flight per player'],
['<b>Tower crystals (Crystal Ward)</b>','A gold ring spins round the crystal for a second, then it chains a player who is gliding, riding, or more than 4 blocks above it, within 32. Hide, land or drop below it to slip the wind-up'],
['<b>The dragon (Grounding Chain)</b>','Phase 2, at fliers only'],
['<b>Chain Anchors</b>','Yours: see below']])}
${blk('chain-anchor','Chain Anchor','Built','A broken tower crystal leaves one on top beside its seat. In Phase 3, with the dragon within 24, right-click it: a chain holds the dragon low over the anchor for 5 s and it thrashes; its head takes 1.5× damage. Then the anchor is spent for 30 s.')}`},
{title:'Fourteen attacks', html:`
<h2>Phase 1: Tower Watch</h2>
${tb(['Attack','Tell','Counter'],[
['Breath Strafe','Vanilla’s strafe line','Step out of the line'],
['Storm Call','Cyan rings on the ground, then bolts one after another','Leave the rings (no fire)'],
['Tower Sweep','A wing sweep at climbers 6+ blocks up','The cage shields you; the push is into the tower, not off it'],
['Crystal Ward','A gold ring spins round a crystal','Get below it or behind something']])}
<h2>Phase 2: The Hunt</h2>
${tb(['Attack','Tell','Counter'],[
['Lane Charge','A cyan lane on the ground','Leave the lane, or put a tower in it and stagger it'],
['Breath Sweep','A 120° arc drawn on the ground, a mark running the way the stream will go','The blind cone under its chest; purple pools stay a while'],
['Talon Rake','Two strips marked','The safe gap between them. Below 60% health it turns and rakes again, across the first pass'],
['Downdraft','Three wing beats, a ring closing in on each','Crouch: no damage, 20% push; it deflects arrows, then hovers low (your window)'],
['Grounding Chain','The drawn chain','Cover, or a sharp turn']])}`},
{title:'Fourteen attacks', html:`
<h2>Phase 3: Unbound</h2>
${tb(['Attack','Tell','Counter'],[
['Starfall Dive','A ring that follows you, then locks a second before it lands','Out of the inner ring, then jump the shock that runs out from it; a tower in its path staggers it for 4 s. It stays down 2 s after'],
['Abyss Barrage','Rings in order, gold pips number each','Read the order and move with it'],
['Spiral Breath','Two turning arms of breath','The clear centre'],
['Anchor and Thrash','It coils, a purple flash','Use a Chain Anchor first; while bound its head takes 1.5×'],
['Last Breath','From 15% health','Two blocks of cover']])}
<p>Attacks come in strings: one at a time in Phase 1, two in Phase 2, three in Phase 3, then a rest (2 s, 3.5 s, 4 s) that is your window. It stops to roar as each new phase begins, then opens with that phase’s own attack. Only while the dragon is provoked and circling. Targets rotate between fighters. Old dragons telegraph faster, but never under a floor.</p>
<h3>Wild dragons</h3>
<p>A subset: strafe, charge, rake and chain, plus Starfall and the Sweep once cornered under 30% health. While hunting for their young they only strafe and charge.</p>
${sheet('plan-dragon-attacks-1','The attack board: fourteen attacks across three phases.')}`},
{title:'Fourteen attacks', html:`
${sheet('plan-dragon-attacks-2','Telegraphs and counters, attack by attack.')}
${sheet('plan-dragon-attacks-3','Phase 3, Unbound: anchors, the dive and the barrage.')}`},

// ===================== Travel =====================
{title:'The First-sight trip', html:`
<h2>Lock a light, pay XP, fly</h2>
<p class="lede">First-sight takes you to what you see. Look through a First-sight spyglass at a well, a gate, an Eyrie or a star, hold it, and the Lattice carries you.</p>
${steps([
['spyglass','Lock (half a second)','The price shows on the action bar and as a pale ghost section on your XP bar; a ring of 8 marks round the view turns gold, or dashed lilac if you can’t afford it'],
['xp-orb','Hold 2 seconds','Your levels drain evenly while the ring fills cyan. Move 1.5 blocks, get hurt or lower the glass and you get everything back. After a hit you can’t charge for 5 s'],
['portal','Fly the Lattice','The same flight as a well walk-in. Wells land you on the rim; a target inside a living domain lands you at its storm wall']])}
${tb(['Cost','Levels'],[
['Base','2'],['Per km of trip','+1'],['Per km from the target to its nearest well','+2'],['From the Overworld','+5'],
['A mount you ride','+2'],['Each leashed creature (up to 2)','+1'],['Cap (before mount and leashed creatures)','30']])}
<p>Up to 3 friends join by crouching within 3 blocks while you charge; each pays half from their own XP and lands in a ring round you. 60 s cooldown per player. Walking into a full well, Sealed First Liquid and Dimensional Phase with a lock all stay free.</p>`},
{title:'The First-sight trip', html:`
${sheet('plan-first-sight-trip-1','Through the glass: the lock, the price on the XP bar and the charge ring.')}
${sheet('plan-first-sight-trip-2','Friends crouching in, a mount, and the landing.')}
<p class="small">Your mount and leashed creatures are saved to you before the flight, so a crash or logout loses nothing.</p>`},
{title:'Constellations', html:`
<h2>Lines that mean something</h2>
<p>The sky draws <b>one line per real pair</b>: each satellite’s star joins its own Eyrie and nothing else. A gate’s figure in the Lattice has 1 + its real link count of stars, the first at its heart. Wells keep their seeded figures.</p>
<p class="small">Count the lines from an Eyrie’s star and you know how many satellites it has.</p>`},
{title:'The Swingline', html:`
<h2>A grapple that never pulls</h2>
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
<h2>Made at the smithing table</h2>
<p>The Amethyst Spyglass is smithed: <b>Amethyst Shard</b> (template) + <b>Spyglass</b> + <b>Amethyst Block</b>. A First-sight enchantment and a custom name carry over.</p>
<p>The Anchored Upgrade shows in JEI, EMI and REI as worked examples on elytra, netherite tools, a diamond chestplate, a trident, a bow and a shield.</p>
${sheet('plan-amethyst-spyglass','The smithing recipe and the glass.')}`},

// ===================== Gravity =====================
{title:'Upfall', html:`
<h2>Crystals that turn gravity over</h2>
<p class="lede">Under the Inverted Shelf gravity really flips, and it comes from a crystal, not from the biome. Upfall crystals are pearl white with a lilac-pink core (<code>#F4F0FF</code> / <code>#9C7BFF</code>): white means gravity turns, cyan means the Crystal Shelf, everywhere.</p>
${blk('upfall-cluster','Upfall Cluster','Built','Hung from a ceiling, it holds a flip field under it (radius 5, 10 deep; radius 12, 24 deep at a prism’s tip; two thirds that size where no dragon lives). Step in and gravity eases over, the camera rolls 180° over 6 ticks, and you walk the ceiling. Players, the mounts they ride and riders flip; mobs never do, and Void Drifters never do. Breaking one gives everything in its field 8 s of Slow Falling; leaving a field gives 2 s. Mined: 2-4 Upfall Shards. In a working field it ripens and you pick 1-2 shards by hand. With Silk Touch it goes home with you as a 3 × 6 field, which works in any dimension.')}
${blk('upfall-cluster','Upfall Crystal','Built','The chandelier prisms, 10 to 24 long. Mined for shards.')}
<p>Falling “up” counts, but a flipped fall never does more than 6 blocks’ worth. At least 2 Driftvine hang within 4 blocks of every grown cluster, long enough to grab past its field, so breaking a crystal is never instant death.</p>`},
{title:'The gravity set', html:`
${blk('gravity-crystal','Gravity Crystal','Built','Upfall Shard + Drift Crystal + Ender Pearl. Use it under a ceiling within 24 blocks to flip yourself: 1 level, then 1 XP every 2 s. Use it again, run out of XP or leave the End and you drop back with 3 s of Slow Falling. End only.')}
${blk('lift-pad','Lift Pads, six ways','Built','Use an Upfall Shard on a Lift Pad (the shard is used up) to turn it to face the side you clicked. Sideways beams carry you along and hold you up, then ease you to a stop; down beams mirror up. End Rods add reach. Chain pads to turn corners.')}
${blk('mob-drifter','Void Drifter: fed, leaping, gliding','Built','A Drifter has 3 Fed pips, shown as sparkles in its core. Hand-feed it Driftberries or Tendril Pods, or steer it under ripe Driftvine to graze. A full charged breach spends a pip and leaps about 20 blocks higher, and past the top its fins spread into a glide on their own: 1 down for 4 forward, up to 40 blocks, steered by where it faces. A fed Drifter stranded on land spends a pip to hop off it (about 20 blocks up) and glides the same way. It never flips, and neither does its rider.')}
${sheet('plan-gravity-set-gravity-tools','Lift Pads in every direction, the held Gravity Crystal, and the Drifter’s graze, leap and glide.')}`},
{title:'The Inverted Shelf', html:`
<h2>A vertical, cave-like biome</h2>
<p>The Inverted Shelf is a <b>vertical biome</b> under other biomes’ islands: wherever a hanging range grows (under the Wastes, the Fen, Obsidian, Duskcap, a Ribbon or the Shelf), the band from y -14 up to just under the island is the Shelf. From the island’s top you’d never know.</p>
${tb(['What you find','Detail'],[
['<b>Upfall Chandelier</b>','The landmark, under big islands (radius 40+): a 2×2 core prism up to 24 long and a ring of 5-8 shorter pearl prisms tipped with clusters, the two shortest trailing long Driftvine'],
['Upfall Clusters','Scattered under the terraces, each with vines in reach'],
['Driftvine','Hangs everywhere: handholds, Swingline anchors, and berries the Drifters graze'],
['Ledges','The hanging range’s spire shelves, easiest reached upside down']])}
<p class="small">Fields work in domain rims too, since the crystal, not the biome, turns gravity.</p>`},
{title:'The Inverted Shelf', html:`
${sheet('plan-biomes-inverted-shelf','The Inverted Shelf: the chandelier, flip fields, vines and a Drifter gliding under the island.')}
${sheet('plan-gravity-set-shelf-section','Cross-section of one Shelf: island on top, the hanging range, the flip band, the deep layer below.')}`},

// ===================== Biomes =====================
{title:'Every biome, a reason to go', html:`
<h2>Eleven biomes, eleven landmarks</h2>
<p class="lede">Every biome has one landmark you can read from far off, its own fog and water, a dungeon theme, and finds that each have a job. Most biomes can turn up anywhere in the End, inside a dragon’s domain or far out past it, and the same biome looks and behaves differently by <b>life</b>: lush and busy where a dragon lives, quiet and sparse where none does.</p>
${tb(['Biome','Landmark','Why go'],[
[BI('grove')+' Chorus Grove','Elder Pith, 26-30 tall, over a joined canopy','Pith wood, Wyrm Eggs, geode amethyst'],
['Breath Fen','Rookery Stack, 18-24 tall','Tears, Grazers, a swim-up tear-fall'],
['Duskcap Forest','Elder Duskcap, 26-30 tall','Bouncing caps, Spore Puffs'],
[BI('wastes')+' End Wastes','Waymark Arches, 18-26 tall','The way to the wells; Liths'],
['Obsidian Wastes','Shard Crown, blades to 18','A low-gravity tip, crystal buds near home'],
['Ribbons','The strips, 7-34 wide','Fragment cores, Drifters under the strips'],
[BI('crystal')+' Crystal Shelf','Crystal Cathedral, 22-28 tall','Shelf Crystal, a bud-farm start, a First-sight book'],
[BI('kelp')+' Void Kelp Forest','The Bell, a ring of tendrils','The Drifter’s fuel stop and nursery'],
[BI('margin')+' First Margin','Waymast, 14-16 tall','The Wellkeeper’s daily ask, at a glance'],
[BI('inverted')+' Inverted Shelf','Upfall Chandelier','Upfall Shards, the Gravity Crystal'],
['Deep layer','Tearspout, 30-40 tall','Hoard veins, Abyss Moss, a lift home']])}
${sheet('plan-cyan-biomes-biome-lineup','The landmarks side by side, to scale.')}`},
{title:'The Wastes share', html:`
<h2>How much of each</h2>
<p>The three plain “Wastes” biomes (End Wastes, Obsidian Wastes and the Ribbons) together make up 40 to 50% of the End, and the End Wastes is the commonest single biome. Everything else is scattered through and between them, in domains and out.</p>
${bars([['End Wastes + Obsidian + Ribbons',47,'about 47%'],['Chorus Grove',18,''],['Crystal Shelf and Kelp',17,''],['Breath Fen',8,''],['Duskcap Forest',5,''],['First Margin',5,'']])}
<h3>More Liths</h3>
<p>Liths run 4 lanes a region, and a quarter of 512-block regions are <b>Lith-rich</b>: up to 12 lanes over gaps as narrow as 12 blocks, ferrying you across fields of small islands.</p>
<p class="small">The bars are a rough split for a typical seed; only the Wastes share is a tested target.</p>`},
{title:'Chorus Grove', html:`
<h2>Chorus Grove</h2>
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
<h2>Breath Fen</h2>
<p><b>Landmark: the Rookery Stack.</b> One per fen, an 18-24 block pillar with 3-5 mossy ledges in the deepest of the hollow’s 4 terraced steps. In a living fen a sealed tear-fall runs from its top pool to the foot: it lifts you at 0.3 blocks a tick, and you crouch to sink.</p>
${tb(['Find','Its job'],[
[I('void-tears')+' Void Tears, Tear Cubes, Tear Frogs','Bottles, froglights, the frog loop'],
[I('grazer-flank')+' The biggest Grazer herd','Flank and Breath Gel for the Wellkeeper’s asks'],
['Fen Silt','A renewable home tear pond, but only in a living domain or a Heart’s zone']])}
<p>A dead fen goes grey (Ashen Moss, dry Fen Silt pools, falling ash) and a few Peeled wander in. Dungeon: the Drowned Cistern (drained when quiet).</p>
${sheet('plan-biomes-breath-fen','Breath Fen: terraced pools round the Rookery Stack.')}`},
{title:'Duskcap Forest', html:`
<h2>Duskcap Forest</h2>
<p><b>Landmark: the Elder Duskcap.</b> One per patch: 26-30 tall, a cap of radius 10, bracket caps up the stem as bounce steps, and an urn and an End Rod on top. Round it, dense staggered groves you can bounce through cap to cap.</p>
${blk('spore-puff','Spore Puff','Built','The forest’s one new block. Step on it and it lifts you about 9 blocks, then 3 s of Slow Falling. A home puff works anywhere, recharged with Breath Gel.')}
${tb(['Find','Its job'],[
['Lit caps','Bounce with no fall damage. Caps bounce only while lit: a dead forest loses its bounce'],
['Duskcap Stew','Night Vision, for the caves and the deep layer'],
['Duskcaps','On the Wellkeeper’s ask list']])}
<p class="small">Vanilla mycelium stays; no new soil. Dungeon: the Sporehall (Dim when quiet).</p>
${sheet('plan-biomes-duskcap-forest','Duskcap Forest: the Elder Duskcap and its bracket caps.')}`},
{title:'End Wastes', html:`
<h2>End Wastes</h2>
<p>The commonest biome and the End you know, but it points somewhere.</p>
<p><b>Landmark: the Waymark Arches.</b> 18-26 tall, about one every 4,000 blocks of open Wastes. Where a First well stands within 600 blocks the opening faces it, with a lamp and an arrow. Follow the arches to the wells and their causeways.</p>
${tb(['Find','Its job'],[
['Worn End Stone crests','A fed Scutter digs them for popped chorus, pearls, loam, buds or Pinstone; Fragments (2%) come from any dig'],
[I('hoard-crystal')+' Exposed Hoard Crystal seams','XP'],
['Liths','More of them, and Lith-rich regions that ferry you across many small gaps']])}
<p class="small">Dungeon: the Fallen Spire.</p>
${sheet('plan-biomes-end-wastes','End Wastes: a Waymark Arch facing its well.')}`},
{title:'Obsidian Wastes', html:`
<h2>Obsidian Wastes</h2>
<p><b>Landmark: the Shard Crown.</b> An obsidian mound with a near-upright blade of 15-18 (never taller than 18, so the dragon’s pillars stay the tallest dark spikes) and 3-5 blades leaning out round it, veined with crying obsidian.</p>
${tb(['Find','Its job'],[
[I('drift-crystal')+' A grown Drift Crystal on the tallest tip','A real low-gravity pocket, from a block, not the biome; the blade tips’ Shelf Crystal Buds regrow in it. Inside a domain it is a Shelf Crystal Cluster instead'],
['Shardmoles','Here at half their Shelf rate'],
['Crying obsidian','On the Wellkeeper’s ask list (6)'],
[I('lift-pad')+' A dormant Lift Pad','In a quarter of the First’s quarries, under the lift frame: ride out, or take it home']])}
<p class="small">Dungeon: the Keeper Chain-Forge (Cold Forge when quiet).</p>
${sheet('plan-biomes-obsidian-wastes','Obsidian Wastes: a Shard Crown with its low-gravity tip.')}`},
{title:'The Ribbons', html:`
<h2>The Ribbons</h2>
<p>Wide, irregular strips of End Stone snaking over the void. The biome is mostly empty, and that is the point.</p>
<p><b>Landmark: the strips themselves.</b> 7 to 34 blocks wide, in two layers that stack and cross, read from far off against the void.</p>
${tb(['Find','Its job'],[
['Fragment cores','In about 10% of the big loose lumps off a strip: 2-5 Fragment Rubble buried in the middle'],['Drifters under the strips','Up to 9 in the tear sea below (6 elsewhere)'],['Liths','Ferries between strips']])}
<p class="small">No paved road and no speed from it. Dungeon: the Long Road, a run along a strip.</p>
${sheet('plan-biomes-ribbons','The Ribbons: a Waypost where two strips cross.')}`},
{title:'Crystal Shelf', html:`
<h2>Crystal Shelf</h2>
<p>The Shelf mostly ignores the dragon: its crystals look and grow the same whether the cluster’s dragon lives or not. Rim patches are Void Slate.</p>
<p><b>Landmark: the Crystal Cathedral.</b> A 22-28 block cyan spire ringed by 4-6 more, at most one in each 320-block square (three squares in four), on the thickest Shelf island there. A grown Drift Crystal crowns it. Under it, the <b>Undercroft</b>: a guaranteed bud-farm start and an urn that always holds a First-sight book.</p>
${tb(['Find','Its job'],[
[I('shelf-crystal')+' Shelf Crystal','Drift Crystals, spyglasses, the Drifting Ender Eye'],
[I('shelf-bud')+' Buds','Crystal farms, the Gravity Crystal'],
['Low gravity','Learn the gravity set here']])}
<p class="small">Dungeon: the Shulker Hive Spire (Hollow Geode when quiet).</p>
${sheet('plan-biomes-crystal-shelf','Crystal Shelf: the Cathedral and its Undercroft.')}`},
{title:'Void Kelp Forest', html:`
<h2>Void Kelp Forest</h2>
<p>Always alive, whatever the dragons do.</p>
<p><b>Landmark: the Bell.</b> A hollow ring of 22-30 block tendrils where Drifters gather and breed (up to 12). Every tendril is a ladder and a soft landing.</p>
${tb(['Find','Its job'],[
[I('tendril-pod')+' Tendril Pods','Each fills one Drifter leap pip: the forest is the ride’s fuel stop'],
['Deep tendrils','Some reach down to the deep layer: a natural ladder between layers'],
['Frogs, froglights, motes','The small-life loop']])}
<p class="small">Dungeon: the Drowned Curtain.</p>
${sheet('plan-biomes-void-kelp-forest','Void Kelp Forest: the Bell, with Drifters gathering.')}`},
{title:'First Margin', html:`
<h2>First Margin</h2>
<p><b>Landmark: the Waymast.</b> A 14-block mast at each well’s court (16 at an old well, a lampless 8-block stump at a border well) with a star-gold lamp that reads for you alone: <b>gold</b>, an ask is open for you (the asked item floats over it); <b>cyan</b>, you answered today; <b>dark</b>, the well is dry or its First are gone; <b>plain</b>, nothing asked or your four spent. Every fifth causeway stone carries an End Rod.</p>
${tb(['Find','Its job'],[
['The Wellkeeper’s daily ask','Four a day, each sending you down the causeway to the next well'],
['The First’s totem','Grows with answered asks; at full height, +1 reward roll'],
[I('first-liquid')+' First Liquid','Well travel, Rift Gate repairs'],
['Fragment Rubble','At failing border wells']])}
<p class="small">Dungeon: the Sunken First Reliquary.</p>
${sheet('plan-biomes-first-margin','First Margin: the Waymast lamp over a well’s court.')}`},

// ===================== Caves =====================
{title:'Five cave biomes', html:`
<h2>Small biomes under the islands</h2>
<p class="lede">Five small cave biomes sit inside other biomes’ islands, chosen by height like the Inverted Shelf. Each has a landmark and a use.</p>
${tb(['Cave','Under','Landmark','Finds'],[
['<b>Weeping Grotto</b>','Wastes, Fen, Kelp','The Weeping Stair','Weeping Stone'],
['<b>Lantern Hollow</b>','Grove, Duskcap','The Moth Flue','Moth Roost'],
['<b>Crystal Hollow</b>','End and Obsidian Wastes','The Choir Tree','Chime Crawler, Chime Nest'],
['<b>Deep Breach</b>','Big islands','The Throat','Breathing Slate'],
['<b>Heart Hollow</b>','Wastes, Grove, Fen, Duskcap, Obsidian','The Heart Tree','Heartvein']])}
<h3>Seams worth the dark</h3>
<p>About one cave chamber chunk in seven has a <b>seam mouth</b>, a 2-3 wide shaft up to the sky. A third of the old First carvings are <b>sealed caches</b> behind a framed Void Slate mark: pearls always, and Fragments, First Liquid, Echo Shards, rarer surveys and discs. Breaking one pays once and, under a roof in the End, hatches every Crawler Sac within 8 onto dark faces. Light is the counter.</p>`},
{title:'Weeping Grotto', html:`
<h2>Weeping Grotto</h2>
<p><b>Landmark: the Weeping Stair.</b> 5-7 terraces of one-deep tear pools on Void Slate under dripping stalactites, y 20-44 under the Wastes, the Fen and the Kelp Forest. Tears up to 4 deep on Void Slate or Weeping Stone are sealed: they never send you home, so they are safe to swim. Deeper, or on any other floor, they carry you home as usual.</p>
${blk('weeping-stone','Weeping Stone','Built','Drips into a cauldron below it: about one bottle of Void Tears every 7-8 minutes, a quarter as often where the dragons are gone. Renewable tears, and a Wellkeeper ask. Silk Touch keeps it; otherwise it drops End Stone.')}
<p>A <b>brood pool</b>, a one-deep tear pool within 10 blocks under a Weeping Stone with a size-2 Tear Cube in it, buds tiny cubes (up to 4 within 8) for a frog and froglight farm. Frogs take their host biome’s colour. Froglights keep Crawlers out.</p>
${sheet('plan-biomes-tear-grotto','Weeping Grotto: the stair of pools.')}`},
{title:'Lantern Hollow', html:`
<h2>Lantern Hollow</h2>
<p><b>Landmark: the Moth Flue.</b> A dome 32-40 wide under the Grove and Duskcap Forest (y 18-48), with 6-10 glowing Moth Roosts and a chorus garden under a chimney. The way down looks natural: a ragged, overgrown mouth with chorus and Duskcaps spilling over the lip, flaring out gradually. At night the moths fly up the chimney as a plume: that is how you find it.</p>
${blk('moth-roost','Moth Roost','Built','Works like a bee nest: shear it for Moth Dust, but only with a calming light near, or the moths scatter and the dust is lost. A full roost is a fuel-free light 10, glowing through pale star-gold seams. Silk Touch keeps the moths inside. A roost with 2 or more moths and a chorus flower within 8 hatches a moth about every 2.5 minutes (up to 8 within 16). A calming light is 10 or more within 3 blocks below; shears work only at 5 dust.')}
<p>Moth Dust is the chorus bone meal (it grows chorus flowers, ripens buds, spreads Breath Moss and Grove Sprouts) and a Wellkeeper ask; here it is farmable: up to 5 in a roost, 3 a shearing. The chimney is a ready-made Lift Pad shaft. A quiet hollow’s roosts hold one moth each: get two into one roost near a chorus flower and it hatches again.</p>
${sheet('plan-biomes-moth-cavern','Lantern Hollow: the dome, the roosts and the chimney.')}`},
{title:'Crystal Hollow', html:`
<h2>Crystal Hollow</h2>
<p><b>Landmark: the Choir Tree.</b> A 2×2 amethyst trunk floor to roof, with a sealed cache at its foot, inside End Wastes and Obsidian Wastes islands.</p>
${blk('mob-chime-crawler','Chime Crawler','Built','An amethyst Seam Crawler: hostile, it nests and breeds. A crawler standing on or climbing an Amethyst Block grows a bud stage on it, once a minute per block: a movable amethyst farm. Health 20, armour 4, bite 3; hurt one and every Chime Crawler within 12 turns on you.')}
<p><b>Chime Nests</b>: feed one 2 Amethyst Shards and it lays an egg in 5 minutes, which hatches 2 minutes later (up to 4 crawlers within 24). Silk Touch moves a nest; broken otherwise it gives 1-3 String and 0-2 shards. Breaking the cache at the Choir Tree’s foot hatches every nest within 16.</p>
<h3>The hush</h3>
<p>Right-click any Amethyst Block or cluster, anywhere, empty-handed or with anything, to ring it. The chime freezes every Chime Crawler within 8 blocks for 3 s, and that block goes dull and silent for 10 s, so you keep moving to fresh crystal. Any column of 8 or more Amethyst Blocks, the Choir Tree’s trunk or one you build, rings out to 16 blocks, once a minute.</p>
<p class="small">Amethyst for the Amethyst Spyglass and tinted glass, string, shards and the cache.</p>
${sheet('plan-biomes-crystal-hollow','Crystal Hollow: the Choir Tree and its crawlers.')}`},
{title:'Deep Breach', html:`
<h2>Deep Breach</h2>
<p><b>Landmark: the Throat.</b> About one per 720 × 720 blocks, a cyan-lit bell 20-28 wide opens out of a big island’s keel into the deep layer, its mouth open to the sky. It is the way down with no blind jump: ledges, vines, and a Void Tears catch pool at the bottom.</p>
${blk('breathing-slate','Breathing Slate','Built','Natural vents sit on every ledge, and the draft reaches 12 up. Hold jump to rise (0.35 a tick, 0.25 where the dragons are gone), crouch to sink, otherwise drift down slowly with no fall damage. It carries players, mounts, items and Drifters. Silk Touch takes it (reach 10; stacking adds nothing), otherwise it drops Cobbled Void Slate. Placed, it works only in the Deep Breach and the deep layer.')}
<p>Hoard Crystal at twice the rate. The landing slab keeps a catch pool at the bottom of the fall.</p>
${sheet('plan-biomes-deep-breach','Deep Breach: the Throat from the island down to the deep layer.')}`},
{title:'Heart Hollow', html:`
<h2>Heart Hollow</h2>
<p><b>Landmark: the Heart Tree.</b> A natural Dragon Heart in a basket of Heartvein, 22-26 tall, beating every 2 s, in a tiny underground biome full of life. Under big End Wastes, Grove, Fen, Duskcap and Obsidian islands, never in a domain’s inner half or within 64 blocks of a well, rarer on its outer rim (weight 0.3).</p>
${tb(['Find','Its job'],[
[I('dragon-heart')+' The Heart','A Dragon Heart without a fight. Take it and the hollow fades over 3 days; set any Heart back and it relights'],
['A cradled Heart','A life source: 0.5 out to 40 blocks, keeping the island above half alive. A fixed radius, no creeping spread'],
[I('heartvein')+' Heartvein','Build your own cradle: 9 Heartvein woken with 9 Dragon Scales, and a Heart: life 0.5 out to 24']])}
<p class="small">Cradles feed the same life hook as the Grove’s Wyrm Clutches.</p>
${sheet('plan-biomes-heart-hollow','Heart Hollow: the Heart Tree in its basket of Heartvein.')}`},

// ===================== Small things, and later =====================
{title:'Wells, asks and the first ender chest', html:`
<h2>The daily ask</h2>
<p>Every well with a Wellkeeper asks for one everyday End drop a day, up to four: Husk Segments, fillets, Breath Gel, Abyss Moss, Hoard Crystal, crying obsidian, Duskcaps, tears and the like. Each answered ask sends you on down the causeway, a bowed chain of stepping-stone islets that joins every well to its two nearest neighbours.</p>
<h2>The first ender chest</h2>
<p>A guide chapter and a Threshold surveyors’ book (survey libraries, map rooms) tell it. A First Relay is obsidian, an Eye of Ender and an Architectural Fragment. Builders who couldn’t cut the First’s geometry set an eighth obsidian where the fragment goes, so their chest opens only onto your own pocket. That is why an ender chest reaches your Relay store, and why a fragment in place of the eighth obsidian crafts a true Ender Relay.</p>
<p class="small">Each End City has a single one-time Void Altar on its base floor; once spent it serves Overcharge.</p>`},

{title:'Next: the sky', html:`
<h2>The sky layer</h2>
<p>About four biomes high above the domains, too high to see normally: the place the dragons come from.</p>
<p>The design so far: the world top raised to y 447, a sky layer at y 320-432 built as structures (not taller terrain noise), hidden under a client-drawn “Starveil” at y 288. First the <b>High Roost</b> over each Eyrie (Breath Thermals while the dragon lives, an Elder Perch, Stormglass), then <b>the Halo</b> (star-lit rings round a Fixed Star you can travel to).</p>
${sheet('plan-biomes-sky-layer','The sky layer above a domain.')}
<p class="small">Also coming: new ranged weapons and tools for the dragon fight.</p>`}
];

// Each page goes to the front of its topic chapter (pages render in array order), in the order listed here.
const TO = {
  'Abyss cyan':'biomes','Every biome its own sky':'biomes','The biomes in cyan':'biomes','Every biome, a reason to go':'biomes','The Wastes share':'biomes',
  'Chorus Grove':'biomes','Breath Fen':'biomes','Duskcap Forest':'biomes','End Wastes':'biomes','Obsidian Wastes':'biomes','The Ribbons':'biomes',
  'Crystal Shelf':'biomes','Void Kelp Forest':'biomes','First Margin':'biomes','The Inverted Shelf':'biomes',
  'The deeper End':'caves','The deep layer':'caves','Biomes by height':'caves','Five cave biomes':'caves','Weeping Grotto':'caves','Lantern Hollow':'caves',
  'Crystal Hollow':'caves','Deep Breach':'caves','Heart Hollow':'caves',
  'Repeatable dungeons':'vaults','Themes from biome and life':'vaults','Offshoot dungeon islands':'vaults','The Threshold Key':'vaults',
  'A real boss fight':'dragon','A solid body':'dragon','Crystal towers':'dragon','The drawn chain':'dragon','Fourteen attacks':'dragon',
  'The First-sight trip':'travel','The Swingline':'travel','Upfall':'travel','The gravity set':'travel',
  'Constellations':'portals','The Amethyst Spyglass':'gear','Wells, asks and the first ender chest':'first','Next: the sky':'ahead'};
const {pages, chapters} = window.BOOK;
const groups = {};
P.forEach(p => { const ch = TO[p.title]; if (!ch) return; (groups[ch] = groups[ch] || []).push(Object.assign({ch, nu:1}, p)); });
window.BOOK.addChapter('open', 'ahead', 'Still to come');
for (const [ch, ps] of Object.entries(groups)){
  const at = pages.findIndex(p => p.ch === ch);
  if (at < 0) pages.push(...ps); else pages.splice(at, 0, ...ps);
}
}
