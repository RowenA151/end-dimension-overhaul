// Pages for the entry area: BOOK.add(chapter, [{title, html}, ...]) using the kit in window.CK.
// Stronghold clusters and entry (the Threshold Stronghold, the Keeper's dungeon, the vault and Chart, frames, arrival, the court) and Getting around
// (the Lith, the Drifter, gravity, Dimensional Phase). Figures use the entry_* scenes in entry.scenes.js.
{
const {I, BI, tb, st, fig, pfilm, pfig, mfig, mobPage, film, lbars, btn, th, ent, bars, blk, web, tip, steps} = window.CK;

window.ICONDEF('en-fragment', 'shard', {A:'#5a5468', B:'#2a2238', h:'#3fd0b0'});
window.ICONDEF('en-drifting', 'bottle', {L:'#9fe3f0', D:'#5fb0c8', l:'#ffffff'});
window.ICONDEF('en-weight', 'bottle', {L:'#5a5466', D:'#36303f', l:'#a8a0b8'});
window.ICONDEF('en-lodestone', 'block', {O:'#77767e', o:'#a8a6b0', G:'#3a3a44', g:'#5a5a66'});
window.ICONDEF('en-compass', 'compass', {O:'#77767e', d:'#3a3a44', R:'#d14f4f', W:'#e8e2c8'});
window.ICONDEF('en-bell', 'en-bell', {Y:'#e0b030', y:'#a87818', h:'#fff0a0', w:'#6b4a2e'}, null, [
"................",
"......wwww......",
"......w..w......",
".......kk.......",
"......kYYk......",
".....kYhYYk.....",
"....kYhYYYyk....",
"....kYhYYYyk....",
"....kYYYYYyk....",
"...kYYYYYYYyk...",
"...kYYYYYYYyk...",
"..kYYYYYYYYYyk..",
"..kyyyyyyyyyyk..",
"...kkkkkkkkkk...",
".......kk.......",
"................"]);

const btns = (act, list) => list.map(([k,t]) => `<button type="button" data-act="${act}" data-k="${k}">${t}</button>`).join('');

window.BOOK.add('strongholds', [
{title:'Where the Eyes lead', html:`
${fig('entry_eyes','An Overworld cluster from above. The ground is tinted by which satellite is nearest. Throw an Eye from four places: it always flies to the nearest satellite, never to the main stronghold in the middle.', btns('thr', [['c','Beside the stronghold'],['n','North'],['e','East'],['sw','Far south-west']]), 'tall')}`},
{title:'Following the Eyes', html:`
<h2>The Eye only knows the satellites</h2>
<p>Vanilla’s ring of strongholds is gone. Each cluster in the Overworld is one main stronghold at its centre and 3 to 7 satellites (almost always 3 to 5), 250 to 750 blocks out in a star or a hex, nudged by noise. A cluster is always placed near world spawn, so the first one is never a trek. ${st('Built')}</p>
<p>An Eye of Ender looks only for the satellites, the <b>Threshold Strongholds</b>. However close you stand to the main stronghold, the Eye turns away from it and leads you to whichever satellite is nearest. The safe door is the one you find first.</p>
<ul class="pr">
<li><b>/locate</b> still finds both: the Threshold Strongholds, and the vanilla stronghold at the centre. Admins also have <code>/endoverhaul locate overworld</code>, which lists the nearest of every mod structure with a button that takes you there.</li>
<li>Eyes still shatter or drop as in vanilla, so bring a few. The storeroom chest and the main stronghold’s chest both give some back.</li>
<li>Each satellite maps to its own island in the End, eight times as far out, so the satellite you clear decides where you arrive.</li>
<li>To find the main stronghold, read the Cluster Chart from a satellite’s storeroom. Its red X is the centre.</li>
</ul>
${tb(['Distance','Overworld','End (× 8)'],[
['Main stronghold to a satellite','250–750','2,000–6,000'],
['Satellites per cluster','3–7, almost always 3–5','one island each'],
['Cluster to cluster','~4,000','~32,000']])}
<p class="small">Every distance is a config value (<code>lattice.*</code>, a startup setting). Try the buttons opposite: the line shows the trip the Eye picks.</p>`},

{title:'A Threshold Stronghold, walked', html:`
${film('entry_stronghold','A Threshold Stronghold cut away, from the pillagers’ camp at the stair down to the portal room: corridor, survey library, storeroom, frame, and the four rooms off the main line.')}`},
{title:'The stronghold, room by room', html:`
<h2>A small stronghold that pillagers found first</h2>
<p>Since 1.0.0 every satellite point holds a <b>Threshold Stronghold</b> ${st('Built')}: a small, half-buried stronghold in the classic stone-brick style, mossy and cracked in patches, with cobwebs and roots. It is built in code, so it always fits together, and sits 15 blocks under the surface.</p>
${tb(['Room','What is in it'],[
['The stair','Down from a dug-out gatehouse; a ladder shaft where the ground stands higher'],
['Corridor','The way in, with the guardroom off its west side'],
['Survey library','Shelves and a lectern holding one of the builders’ survey books; the cistern off one side, the map room off the other'],
['Storeroom','The chest with the <b>Cluster Chart</b> and a <b>Keeper’s Survey</b>, a spent Void Altar, the cells beyond'],
['Portal room','The 2×2 frame on a dais between railed lava pools, a silverfish spawner, and a builders’ mural of End stone over the far wall']])}
<h3>Nothing in it is empty (Dec 20)</h3>
<ul class="pr">
<li>Storeroom and cell barrels: bread, golden carrots, torches, arrows, iron, blaze powder, now and then a pearl, obsidian or a Potion of Slow Falling.</li>
<li>Guardroom barrels: arrows, spectral and Slow Falling arrows, nuggets, sometimes a worn crossbow.</li>
<li>Map room barrels: paper, maps, ink, amethyst, a Compass (30%; in the End it points to the nearest living Eyrie), a Spyglass (20%) and a survey book (35%).</li>
<li>Four survey books in the builders’ voice teach the frames and the chart, the chained halves and the Keepers, the First’s wells, and the vaults and fragments.</li>
</ul>
<p><b>The deep kind.</b> One stronghold in four was never found: 56 blocks down, its stair caved in, unlit, decayed and infested, with no camp and no pillagers.</p>
<p class="small">Config: <code>stronghold.*</code> and <code>structureLoot.*</code>. There is no boss in the Overworld any more: the Keeper moved into the End.</p>`},
{title:'The pillagers’ camp', html:`
<h2>A survey camp at the door</h2>
<p>Round the stair’s mouth stands a pillager survey camp: two tents, a campfire with benches, crates, a cartography table and a fletching table, Illager banners, four pillagers who stay by the camp and a captain. Four more hold the rooms inside, kept within 32 blocks of the stronghold’s middle. They are persistent, so they are there when you come back.</p>
<p>Where water lies over the stair’s mouth (a river, a lake or the sea), the camp moves to the nearest dry, level ground within 96 blocks, checked on an 8-block grid, so it never floats.</p>
${tb(['Setting','Default'],[['stronghold.pillagers','4 at the camp'],['stronghold.captain','yes'],['stronghold.campRadius','20'],['stronghold.campSearch / campSearchStep','96 / 8'],['stronghold.insidePillagers / insideRadius','4 / 32'],['stronghold.silverfishSpawner','yes'],['stronghold.deepChance / deepDepth','0.25 / 56']])}
<p class="small">The pillagers came for the same thing you did: the survey. Their charts are in the map room, beside the builders’ own.</p>`},
{title:'Murals that teach', html:`
${fig('entry_murals','The builders’ five murals as the mod builds them, in obsidian, crying obsidian, purpur, end stone and Worn End Stone under a slab sill and a stair lintel: the Eye, a dragon over its island, the cluster, the Keeper in its chains, and the frame with an Eye set in it. Drag to look; the torchlight moves along the wall.','', 'tall')}
<p class="small">${st('Built')} One hangs over each stronghold’s frame and one in its map room; the Keeper’s hall has four, and its corridor one more. Narrow bays get a three-wide version of the same picture.</p>`},

{title:'The Keeper’s dungeon, walked', html:`
${film('entry_dungeon','A Keeper’s dungeon cut out of its island: the broken parapet and the shaft, the corridor and its spawner, the Keeper’s hall with its Shellwards, and the reward room with the vault and four urns.')}`},
{title:'Down to the Keeper', html:`
<h2>The Keeper moved into the End</h2>
<p>The <b>Threshold Keeper</b> ${st('Built')} is end stone and chains animated by one Eye of Ender, left by the stronghold builders to guard their survey. Since 1.0.0 it guards the <b>Keeper’s dungeons</b>, cut into islands far out in the Wastes.</p>
${tb(['Where','Default'],[['At most one per square of','1,536 End blocks'],['From any domain’s edge','384 or more'],['From a First well’s Heart','24 or more'],['Rock over the hall','4 blocks at least']])}
<p>A shaft drops from a broken parapet on the island’s top to a corridor with a Chainbound Crawler spawner in an alcove. Then the hall: 19 by 16, ten high, four banded columns for cover, murals, chains, soul lanterns, and two Shellwards shut at their posts by the way in. Behind it, the reward room: the Keeper’s vault and four builders’ urns, no chests.</p>
<h3>Finding one</h3>
<ul class="pr">
<li>Every Threshold Stronghold’s chest holds a <b>Keeper’s Survey</b>: an End map centred on the nearest dungeon, its hall marked with a red X and the islands round it drawn in.</li>
<li>Every Keeper’s vault holds another that leads to the next dungeon, so one Keeper leads to another.</li>
<li>A satellite’s farthest waystone sometimes hops you straight there: the Keeper’s waystone, banded stone with blue soul lanterns. (Another third of satellites have a Well waystone there instead, to a First well.)</li>
</ul>
<p class="small">Config: <code>keeper.dungeon.*</code>, <code>keeper.companions.perHall</code> (2, up to 3), <code>keeperHunt.*</code>.</p>`},

{title:'Waking the Keeper', html:`
<h2>A tomb first, an arena second</h2>
<p>The Keeper is a three-phase miniboss with 120 health and 8 armour, fought on the real GeckoLib model you see in the film opposite. ${st('Built')}</p>
<p>It starts <b>dormant</b>, sunk into the hall floor, so the dungeon reads as a tomb and you can look around before anything happens. It wakes when a player comes within 8 blocks or strikes it. The waking blow glances off. It rises for 2 seconds, invulnerable, with the sound of a golem being mended and chains being laid, and its Shellwards open their eyes with it.</p>
${tb(['Phase','Health','What changes'],[
['Guard','100% to 60%','Slow heavy melee (12, give or take 15%), the chain pull, the chain sweep and its opening'],
['Unbound','60% to 25%','Sheds its chains. Two sweeps before each opening; the Chain Slam'],
['Bared Eye','below 25%','A quarter faster. Openings last 4.5 s instead of 3. The Eye’s Glare']])}
<p>Each phase change pauses it for one second, invulnerable. No single blow skips a phase: a Guard blow stops just inside Unbound, and an Unbound blow stops at 15%, so the Bared Eye is always fought.</p>
<h3>Fighting it together (Dec 19)</h3>
<p>Its health grows by half for each extra fighter, up to four: players near when it wakes, and anyone who hurts it. It keeps its share of health as fighters join, so the phases still line up.</p>
<p class="small">The boss bar shows only to players who have attacked it, within 24 blocks and 8 above or below, so someone passing over the island never sees it.</p>`},
{title:'The Keeper fight', html:`
${film('entry_keeper_fight','A whole fight on the Keeper’s own model: waking, the pull, the sweep and its opening, the shift to Unbound, the Chain Slam, the Bared Eye and its Glare, and the fall. The bar at the top is the boss bar.')}`},
{title:'Every move, with its numbers', html:`
<h2>Four moves and an opening</h2>
${tb(['Move','When','Tell','Effect','Answer'],[
['<b>Chain pull</b>','Any phase; target 6 to 16 blocks away and in sight','The chain_pull swing, a trail of portal sparks','Yanks you toward it. Every 5 s, every 3.5 s from Unbound','Stay close, or out of sight'],
['<b>Chain sweep</b>','Target within 4.5 blocks','Stands still and rattles for 1.2 s, smoke at its feet','10 damage to everything within 4.5, thrown out. Every 8 s','Step back out of the ring'],
['<b>Double sweep</b>','Unbound and Bared','The second wind-up is half as long','Two sweeps, then the opening','Stay out for both'],
['<b>Chain Slam</b>','Unbound and Bared, target within 7','A ring of portal light on the floor for 1 s, an anvil clank','9 damage and thrown up, only to those on the ground inside 5 blocks. Every 7 s','Jump as it lands, or step out'],
['<b>Eye’s Glare</b>','Bared; target 4.5 to 20 blocks away, in sight','A line of light grows toward you for 1.5 s, a beacon hum','8 damage as magic, only if it still sees you. Every 6 s','Get behind a column'],
['<b>The opening</b>','After every sweep','The vulnerable pose, crit sparks over its head','Every hit does ×2 for 3 s (4.5 s once Bared)','Punish it']])}
<p>Outside an opening, arrows and other projectiles do half damage. That keeps the fight in the hall rather than at the foot of the shaft. Inside an opening, they do full damage, doubled like everything else.</p>
<p class="small">Pick a move under the film opposite to watch it alone.</p>`},
{title:'The Keeper’s moves, one at a time', html:`
${pfilm('entry_keeper_moves','Each of the Keeper’s moves on its own, with its range drawn on the floor: the pull, the sweep, the Chain Slam, the Glare in the open and behind a pillar, and what an opening does to your damage.')}`},
{title:'Every number in the fight', html:`
<h3>The Keeper’s config ${st('Built')}</h3>
${tb(['Setting','Default','Setting','Default'],[
['health','120','armor','8'],
['attackDamage','12','meleeSpread','0.15'],
['leashRadius','10','awakenRange','8'],
['awakenTicks','40 (2 s)','phaseShiftTicks','20 (1 s)'],
['pullMinRange / pullMaxRange','6 / 16','pullCooldown','100 (5 s)'],
['sweepRadius','4.5','sweepDamage','10'],
['sweepWindup','24 (1.2 s)','sweepCooldown','160 (8 s)'],
['vulnerableTicks','60 (3 s)','vulnerableDamageMultiplier','2'],
['slamRadius','5','slamDamage','9'],
['slamWindup','20 (1 s)','slamCooldown','140 (7 s)'],
['glareRange','20','glareDamage','8'],
['glareWindup','30 (1.5 s)','glareCooldown','120 (6 s)'],
['projectileDamageMultiplier','0.5','lastPhaseFloor','0.15'],
['healthPerFighter / maxFighters','0.5 / 4','xp','120'],
['resetTicks','200 (10 s)','bossBarRange / vertical','24 / 8']])}
<h3>What it drops</h3>
<div class="strip">${I('trial-key','A Threshold Key for each fighter')}${I('xp-altar','120 XP')}</div>
<p>A Threshold Key for each player who hurt it and stands within 48 blocks, up to four, each one only its own fighter can pick up; with no fighter near, one key for anyone. Then 2 to 6 chains and 4 to 10 end stone. The body stays for its 4-second death animation, sinking into the floor, and its death breaks every Shellward in the hall.</p>
<p class="small">Combat numbers live in <code>keeper</code> and <code>keeperCombat</code>; keys in <code>keeperHunt</code>.</p>`},
{title:'Walking away', html:`
${film('entry_keeper_reset','Leave the hall and the Keeper gives up: ten seconds with nobody to fight, then it walks home and heals, but only to the top of its current phase.')}`},
{title:'Tactics and fair play', html:`
<h2>Beatable in diamond, if you read it</h2>
<p>The Keeper is meant to be fought by someone who has just found their first diamonds. Every big hit is telegraphed, and every telegraph has a way out.</p>
<ul class="pr">
<li><b>Fight it close.</b> Inside 6 blocks the pull can’t reach you, and the sweep is the only big move it has in Guard.</li>
<li><b>Count the sweeps.</b> In Guard one sweep means the opening comes next. From Unbound it is two, and the second comes in half the time.</li>
<li><b>Jump the slam.</b> The Chain Slam only hits those standing on the ground. A well-timed jump is as good as stepping out.</li>
<li><b>Use the columns.</b> In the last phase, keep a column between you and the Eye while the line grows. The Shellwards’ small Glare works the same way.</li>
<li><b>Deal with the Shellwards first.</b> Shut, they take a fifth of any damage; open after a Glare, they take it all. Hurting the Keeper turns every companion within 24 blocks on you.</li>
<li><b>Resting is allowed, cheating isn’t.</b> Walk out and it heals back to the top of its phase, not to full.</li>
</ul>
<h3>Edge cases</h3>
<ul class="pr">
<li>On Peaceful it stands at its post and never picks a fight, and its Shellwards stand shut instead of vanishing.</li>
<li>It never despawns, because it holds the dungeon’s keys.</li>
<li>It is tagged as a boss, so it never follows you through a Rift Gate.</li>
<li>Only players wake it. A mob bumping into it does not.</li>
<li>Its melee lands within 15% of its attack, never vanilla’s iron-golem roll of half to one and a half.</li>
</ul>`},

{title:'The vault and the Chart', html:`
${film('entry_vault','The reward room: each fighter’s Threshold Key goes into the vault, which hands it back unbound with a Rift Gate and a Survey of the next dungeon. Then the Cluster Chart from a stronghold’s storeroom unfolds into the cluster it maps, Overworld and End.')}`},
{title:'What the vault gives', html:`
<h2>One vault, a share for every fighter</h2>
<p>The Keeper’s vault is a vanilla vault block keyed to the Threshold Key. Each player can open it once; it counts that Keeper’s fight when it stands within 48 blocks of the Keeper’s post.</p>
${tb(['Always','Sometimes'],[
['The Threshold Key back, unbound: the dungeon lies far from any domain, so it frees whichever chained link you choose','1 or 2 rolls: 2 to 5 ender pearls, 1 or 2 Eyes of Ender, 3 to 8 chorus fruit, or a diamond'],
['A Rift Gate, if you fought that Keeper (the fight is saved with the world, keyed by its post)','An enchanted book with a rare Void enchantment (15%)'],
['A Keeper’s Survey that skips this dungeon and leads to the next','The music disc <i>Lattice</i> (8%)']])}
<p>Four builders’ urns stand round the vault, one stack each: pearls, chorus fruit, crying obsidian, chains, gold, XP bottles, now and then a diamond or a book.</p>
<h3>The Cluster Chart ${I('chart')}</h3>
<p>The Chart comes from the other end of the trip, the storeroom chest of every Threshold Stronghold. It is a filled map you read in your hand, at 32:1, centred exactly on the main stronghold.</p>
<ul class="pr">
<li>A <b>red X</b> marks the main stronghold. In the End the Eyrie stands at eight times that point.</li>
<li>A <b>white point</b> marks every satellite, each one an island with an arrival room in the End.</li>
<li>The land is the Overworld’s own biome preview, so you can find your way to the X on foot.</li>
</ul>
<p class="small">With no dungeon within 12,288 End blocks, a Survey is drawn as a Cluster Chart instead. The search reads only the seed and the noise: it never loads or generates a chunk.</p>`},

{title:'Filling the frame', html:`
${pfilm('entry_frame','The 2×2 frame in the stronghold’s portal room. Pick a ring with two, three or four sockets, or watch the trip back through the End’s return frame.')}`},
{title:'The 2×2 frame', html:`
<h2>Always two Eyes to add</h2>
<p>The Threshold frame is not vanilla’s 12-block ring. It is eight blocks around a 2×2 opening, flat on the dais. Each stronghold makes 2, 3 or 4 of the eight into sockets, at most one per side, and fills all but two of them. So every frame you find needs exactly two more Eyes, whatever it looks like. ${st('Built')}</p>
${tb(['Sockets','Already filled','You add'],[['2','0','2'],['3','1','2'],['4','2','2']])}
<ul class="pr">
<li>Only vanilla Eyes of Ender fit. End Remastered is not supported, because it replaces the same stronghold and Eye loop.</li>
<li>Placing an Eye plays vanilla’s socket sound and sparkle. The last one fills the opening with portal.</li>
<li>Frames can’t be mined, crafted or moved, and withers and dragons can’t break them.</li>
</ul>
<h3>Positional, both ways</h3>
<p>Frames work like Nether portals: the Overworld frame takes you to eight times its position, and the return frame brings you back. A Threshold frame always lands in its own satellite’s arrival room. You arrive standing on one of the frame’s blocks facing away from the opening, never in the hole or a wall. Coming home, you come out beside the stronghold’s frame, deep underground, if a lit frame is within 24 blocks of the mapped point. Items and mobs dropping through come out on the surface.</p>`},

{title:'The arrival room', html:`
${film('entry_arrival','Arriving on a satellite island: the roofless arrival room, the return frame, a broken frame, the Rift Gate half, the waystone outside, the Threshold Key, and a pearl through to the Eyrie. Since the abyss round the half is sealed until a key from the dungeons opens it.')}`},
{title:'A quiet room on an island', html:`
<h2>The arrival room</h2>
<p>Every satellite island has one, at its centre: an open, ruined hall of end stone bricks with no roof, so you arrive inside it. ${st('Built')} Since Dec 16 it is no longer a square. Its plan is drawn from the seed: an apse with a reliquary and a pale lamp, or a shallow window bay with a bench; a side chapel off one or both walls (a tomb, a lamp niche, or broken floor with dead chorus); notched or chamfered corners; and a porch before the arched door, a portico, a walled narthex or a portico half fallen.</p>
${tb(['In the room','What it is for'],[
['The return frame','Already lit, four Eyes in alternate sockets. Back home, beside the stronghold’s frame'],
['A broken frame','Two frame blocks, one a socket, and a slab: a hint that frames are only objects'],
['The island’s Rift Gate half','Pre-paired with a half on the Eyrie. Sealed with chains until a Threshold Key opens it (the first dungeon clear pays one); once lit it stays lit, and one pearl takes you to the Eyrie'],
['Nothing hostile','No hostile mob spawns in the room']])}
<p>Outside, 15 blocks out, stands a lit <b>waystone</b>: an extra Rift Gate on a void slate dais, an arrow of slabs pointing where it leads. It hops you to a far shrine, a crypt, a Keeper’s dungeon or, since Dec 20, the rim of a First well past the domain’s edge (the Well waystone: a sculk ring and a First cairn with an End Rod pointing out). Farther out, about 30 blocks, is the <b>arrival court</b> (next pages).</p>
<p>On the dragon’s side the link is chained too: the Eyrie half lets you in, not out. A Threshold Key used on either half frees the way back early, and the dragon’s death frees every link. Until then neither half can be mined, and no mob walks through either way. You are never stranded: the Eyrie’s own 3×3 portal is always lit and goes home to the main stronghold. One pearl per traveller, and a leashed mob within 10 blocks comes along.</p>
<div class="strip">${I('trial-key','Threshold Key')}${I('portal','Rift Gate half')}${I('pearl','One pearl a trip')}</div>`},
{title:'The arrival court', html:`
${film('entry_court','Out from the arrival room to its court: the ledge, the rings of paving, the old frame lying flat where it fell, the First’s standing stones, and the Wayfinder stone whose rod already points to the nearest well, with its urn.')}`},
{title:'Where the First once arrived', html:`
<h2>The arrival court ${st('Built')}</h2>
<p>The Lattice Gates were cut on Dec 19. They had stood in the Wastes as dead ruins nobody could open, so their stones moved to where every player lands. About 30 blocks from each satellite’s arrival room, on the first side whose ground lies within 6 blocks of the room’s floor, stands the court where the First once arrived.</p>
<ul class="pr">
<li><b>A ledge of its own</b> with a ragged rim hanging below it, paved in rings of void slate, end stone bricks and purpur, with an avenue running back toward the room.</li>
<li><b>One of three forms</b> over it: an arch of purpur pylons crowned in ochre light, a henge of trilithons round the court with a ditch and bank, or the ruin of an arch.</li>
<li><b>The old frame</b> lies flat in the paving where it fell, so nothing standing looks like a door. No crying obsidian marks it: crying obsidian opens nothing.</li>
<li><b>A Wayfinder stone</b> at the avenue’s far end: obsidian and crying obsidian with an End Rod already turned toward the nearest First well within 12,288 blocks (with none, toward the Eyrie, never up). It is the first lesson the End teaches.</li>
<li><b>A builders’ urn</b> at its foot: 2 to 4 Architectural Fragments, and often pearls or chorus fruit.</li>
</ul>
<p>Nothing in the court takes anyone anywhere. Standing in it earns the advancement <b>Stones That Waited</b>. The urn’s fragments, with four Shelf Crystals and an Eye of Ender, are enough for a Drifting Ender Eye (see Getting around).</p>
<p class="small">Config: <code>arrivalCourt.enabled</code>, <code>distance</code> 30, <code>maxStep</code> 6, <code>wellSearch</code> 12,288.</p>`},
{title:'The Eyrie’s ring', html:`
${film('entry_eyrie_ring','The Eyrie as a hub: one chained half per satellite in a ring round the portal, each under its own shrine. Since Dec 20 each spoke is open outward from its satellite; a Threshold Key frees one spoke’s way back, and the dragon’s death frees every one left.')}`},
{title:'Keys and spokes', html:`
<h2>Every satellite is one more spoke</h2>
<p>On the Eyrie the portal stands in the Spire’s forecourt: the 3×3 frame where the main stronghold’s portal lands, always lit. Round it lies the landing, a broken ring walk with a path in from each shrine, and in the shrines hang the cluster’s halves, one per satellite, each facing its own island and chained on this side until the dragon dies. ${st('Built')}</p>
${tb(['Shrine','How it looks'],[
['Grand (one or two)','A 5×5 void slate plinth with steps, a purpur arch across it facing the satellite, the half floating under the keystone with its chains, lamps on the corners'],
['Light (the rest)','A 3×3 dais and one slender void slate post whose arm holds the dark keystone the half hangs from, an End Rod at its tip']])}
${tb(['Key','From','Frees'],[
['Nothing','Since Dec 20 (PR 324)','Every satellite’s way out to the Eyrie: one pearl, no key'],
['Threshold Key','The Keeper’s drop, one for each fighter; the vault hands it back unbound','The way back on any one chained link you choose, from either half'],
['The dragon’s death','Killing the Eyrie Dragon','Every link still chained, one after another']])}
<p>So a fresh player reaches the Eyrie from any satellite with a pearl, and comes home by the Eyrie’s lit portal. The player who beats a Keeper can carry its key to any link they like to open the way back to that satellite, and every link freed makes the hub one spoke bigger.</p>
<ul class="pr">
<li>When a half lights, the chain column over it goes.</li>
<li>No crying obsidian stands near a chained half (Dec 19): it read as if crying obsidian opened it. The gate’s Jade line and right-click say what does.</li>
<li>Rift Gates, Threshold frames and their portals are wither- and dragon-proof.</li>
<li>A passive mob that steps onto a lit half walks through to the partner, then waits 5 seconds. Bosses never pass.</li>
</ul>`},
{title:'The main stronghold', html:`
${film('entry_main_portal','The other door: the main stronghold’s portal room, its chest, and a portal that drops you straight onto the Eyrie under the dragon.')}`},
{title:'Two doors compared', html:`
<h2>The safe door and the fast one</h2>
<p>Every cluster has two ways into the End. The Eyes lead to the safe one. The Chart leads to the other.</p>
${tb(['','A Threshold Stronghold','The main stronghold'],[
['How you find it','Throw Eyes of Ender','The Chart’s red X, or /locate'],
['What stands in the way','A pillager camp and a few pillagers inside','Vanilla’s stronghold: silverfish and a maze'],
['Eyes needed','2, always','Up to 12, as vanilla'],
['Where you land','A quiet arrival room on a satellite island','The Eyrie’s portal in the Spire’s forecourt, under the dragon and its storm'],
['What you take with you','The Chart, a Keeper’s Survey, supplies','A loose Rift Gate, 2 to 4 rolls of pearls, Eyes or a Tuning Fork'],
['Risk','Low','High']])}
<p>The stronghold’s portal always lands on its own cluster’s Eyrie. The Eyrie’s portal takes you back. Its ring of halves is still chained on this side, so you can’t pearl out to the satellites until a Threshold Key frees a link or the dragon dies.</p>
<p>No End frame ever plays the credits: going through one marks you as having seen them, because the vanilla dragon fight is gone.</p>`},
{title:'What you see and hear', html:`
<h2>Reading the Keeper by ear</h2>
<p>The fight is written so you can play it with your eyes on the floor and your ears on the Keeper. Every move has its own sound and particles before it lands.</p>
${tb(['Moment','You hear','You see'],[
['It wakes','A golem being mended, chains laid','It rises out of the floor; the Shellwards open'],
['Chain pull','A chain snapping','A trail of portal sparks to you'],
['Sweep wind-up','Chains laid, low','Smoke spreading at its feet'],
['The opening','','Crit sparks over its head; the vulnerable pose'],
['Chain Slam','An anvil set down, then a blast','A ring of portal light on the floor'],
['Eye’s Glare','A beacon’s hum; a guardian’s beam, or a hiss if you hid','A line of end rod light growing toward you'],
['Phase change','Chains breaking; a golem hurt, or an Eye shattering','Smoke, or end rod sparks'],
['It falls','Its own falling sound','It sinks into the floor over 4 s; the Shellwards break'],
['A frame lights','The End portal opening','Portal fills the 2×2']])}
<p>Its steps and its hurt sound are its own, and the subtitles call them “Threshold Keeper clanks” and “Threshold Keeper falls”. The boss bar and the fight music come only to those who have hit it.</p>`}
]);


window.BOOK.add('travel', [
{title:'One gap, every way across', html:`
<h2>Speeds, side by side</h2>
<p>Most trips in the End are short hops between islands over the void-tear ocean. The film opposite races every way of crossing one 120-block gap at once.</p>
${tb(['Way across','Speed','Cost','Catch'],[
['Walking, sprinting','4.3 / 5.6 blocks a second','Free','Only where there is ground'],
['Large Void Drifter','about 8.5 blocks a second','Finding one','Only over tears'],
['Drifter, sprinting','about 13.6 blocks a second','Hunger','Only over tears'],
['Drifter, charged leap','about 111 up and 58 along from a standstill, 120 at a cruise, in 7.4 s','A held jump','Lands back on the tears unless there is ground'],
['The Lith','2 blocks a second, 20 s at each end','Free; a bell calls it','Only on its lane; two riders'],
['Rift Gate pair','Instant','A pearl a trip; a gate','You had to build it'],
['Pearl-hopping','One throw a gap','A pearl a throw','Only where islands are close'],
['Suspended End Stone','Walking','Stone and Shelf Crystal','Only inside a Drift field'],
['Swimming','','Free','You come out in the Overworld at ÷ 8']])}
${lbars([['Lith (with waits)',80,'~1:20'],['Drifter',14,'~14 s'],['Drifter, sprinting',9,'~9 s'],['Rift Gate',.5,'one pearl',1]])}
<p class="small">Drifter speeds follow from its config (speed 0.2, riddenSpeedFactor 0.85 since Dec 18, sprint ×1.6); the Lith’s from its speed (0.1 a tick) and pause (400 ticks).</p>`},
{title:'The race across one gap', html:`
${film('entry_gap','Five travellers leave one island at once for the next, 120 blocks away: two on Drifters, one waiting for the Lith, one with a Rift Gate pair, and one who tries to swim.')}`},

{title:'The Lith ferry', html:`
<h2>A ferry with a timetable</h2>
<p>The <b>Lith</b> ${st('Built')} is a living slab of end stone, 5 blocks across, that ferries up to two riders along a lane between two islands. It never fights, never needs feeding and belongs to nobody. What lasts is the lane: its two ends, its clock and its variant. The Lith you see is only a view of it, put down near players and never saved in a chunk.</p>
${tb(['Setting','Default','What it means'],[
['speed','0.1 a tick','2 blocks a second across the gap'],
['pauseTicks','400','It waits 20 seconds at each end'],
['minGap / maxGap','24 / 160','How wide a gap gets a lane'],
['maxClimb','24','Most height between a lane’s two ends'],
['homeRange','256','A lane, and anything it is pointed at, stays this close to home'],
['regionSize / perRegion','512 / 3','At most three lanes in each 512-block square'],
['viewRange','112','Its Lith is put down within this range of a player'],
['health','100','Armoured: only pickaxes do full damage'],
['regrowDays','5','A dead Lith’s lane grows a new one']])}
<p>Getting off at an end puts you on the shore beside it. Getting off mid-gap is like stepping out of a boat: you go where you are, into the tears. You hear it grind along, dock and cast off.</p>`},
{title:'Riding the Lith', html:`
${film('entry_lith_ride','The Lith on its own model: called with a bell, crossing with Drifters in its shadow, docking, taking two riders, and crossing back. The crossing runs four times faster than in the game.')}`},
{title:'Calling, holding, pointing', html:`
<h2>Moorings run the Lith</h2>
<p>A <b>Lith Mooring</b> is a vanilla Lodestone with ${I('worn-end-stone','Worn End Stone')} on all four sides. Moorings are recorded with whoever built them, so a lane can be pointed at one even in unloaded chunks.</p>
<div class="strip">${I('en-lodestone','Lodestone')}${I('worn-end-stone','Worn End Stone')}${I('en-bell','Bell')}${I('en-compass','Lodestone Compass')}</div>
${tb(['To','Do this'],[
['Call it','Ring a bell within 8 blocks of a Mooring. It finishes any crossing first'],
['Hold it at your end','Give the Lodestone a redstone signal: a daylight sensor, a clock, a button. It waits there while the signal lasts'],
['Know when it is in','A comparator on the frame reads 15 while it is docked'],
['Send it somewhere new','Use a Lodestone Compass linked to a Mooring on the docked Lith. The end it is docked at stays; the far end moves'],
['Stop it','Build across the lane. It holds until the way is clear']])}
<h3>When the compass says no</h3>
${tb(['Message','Why'],[
['Wait until the Lith docks','It has to be docked'],
['That Lodestone is no Lith Mooring','Worn End Stone is missing on a side'],
['Someone else built that Mooring','On a server, only the builder can point a Lith at it'],
['No open void beside that Mooring','It needs a gap to dock in'],
['Too far from where this Lith lives','Outside its 256-block home'],
['Too near, too far or too high','The new gap breaks the 24–160 or the climb rule'],
['Something stands in the way','The line is not clear'],
['Another Lith already docks there','One Lith per Mooring end']])}`},
{title:'Bell, redstone and compass', html:`
${pfilm('entry_lith_modes','Four ways to run a Lith. Pick one: a bell call mid-crossing, a daylight timetable with a comparator lamp, a wall across the lane, or a Lodestone Compass that redraws the lane.')}`},
{title:'Where lanes come from', html:`
<h2>Lanes grow where players go</h2>
<p>Lanes are not placed with the world. Each second, each player in the End has a 5% chance of looking for a new lane nearby: two shores facing each other across 24 to 160 blocks of open void, no more than 24 blocks apart in height. A 512-block square holds at most three. So the Wastes you travel through fill with ferries, and the ones you never visit stay empty.</p>
<p>A Lith takes on what lives along its lane, so no two look alike. All eight are one GeckoLib model, with one group of blocks shown for each.</p>
${tb(['Variant','Where'],[
['Bare','Anywhere: plain pitted end stone, the common one'],
['Grove','Lanes ending in Chorus Groves or Margins'],
['Shelf','The Crystal Shelf'],
['Pooled','Void Kelp Forest edges'],
['Kelp','The Void Kelp Forest'],
['Carved','The First Margin'],
['Ruin','The Wastes, now and then'],
['Pocked','The deep Wastes']])}
<p>Its lanes are Drifter lanes too: wild Drifters within 48 blocks steer to stay under a passing Lith and follow its shadow. A Shellless Shulker that reaches one crawls into one of its two pits and wears it as a shell, taking 40% of the damage it would.</p>`},
{title:'Eight Liths', html:`
${pfig('entry_lith_variants','The Lith’s eight variants on its own model. Pick one and drag to turn it.')}`},
{title:'When a Lith comes down', html:`
<h2>Killable, never cruel</h2>
<p>A Lith has 100 health. Pickaxes do full damage; everything else does a fifth. It never fights back, so bringing one down is a choice, not a fight.</p>
<p>It will not drop its riders into the void. Brought down mid-gap, it limps on to the nearer end before it crumbles, and everyone aboard is put ashore, along with anything lodged in its pits. Whoever brought it down gets end stone, the blocks of its variant and a lot of XP.</p>
<p>The lane stays. Five in-game days later a new Lith grows on it, starting at under a third of full size and reaching full size over a day. Its health is kept with the lane, so a wounded Lith is still wounded when you come back.</p>
${tb(['If','Then'],[
['It dies mid-gap with riders','It limps to the nearer end, then crumbles there'],
['Its lane is taken away under it','Riders and lodgers go to the shore it was last nearest, never the void'],
['You leave it far behind','It stops being drawn; its lane’s clock keeps running'],
['A Mooring end is held by redstone','It waits at that end as long as the signal lasts']])}
<p>Worn End Stone, the Mooring’s frame, is also the block for living out here: dragons and withers can’t break it, and nothing spawns on it, spawners included.</p>`},
{title:'Bringing a Lith down', html:`
${film('entry_lith_down','A Lith brought down with a pickaxe while a friend rides it: it limps to the nearer end, crumbles, and its lane grows a new Lith five days later.')}`},

{title:'Riding a Void Drifter', html:`
<h2>The grounded player’s boat</h2>
<p>The large <b>Void Drifter</b> ${st('Built')} carries a rider over the void-tear ocean like a horse carries one over grass. About two in five of the wild Drifters near a player are the large kind (config largeShare 0.4). Jade tells you which: “Big enough to ride” or “Too small to ride”.</p>
<ul class="pr">
<li><b>No saddle.</b> A large Drifter can always be steered. It turns toward where you look, a little slower than a horse.</li>
<li><b>Speed.</b> About 8.5 blocks a second, near a horse’s pace, and 1.6 times that while you sprint (Dec 18; it was 5.5). A Chorus Fruit on a Stick still gives it a burst.</li>
<li><b>It floats.</b> It rides high enough to keep your feet dry, never dives, and bobs straight back up if pushed under.</li>
<li><b>The tears spare you.</b> Riding it, the void tears never carry you to the Overworld. Ride anything else in and you are thrown clear and carried home.</li>
<li><b>The charged leap.</b> Hold jump to fill the bar, as on a horse. Even a tap leaves the tears, and a full one breaches: it clears about 110 blocks, enough to throw you from the low sea back onto the islands.</li>
</ul>
<p>A Drifter is ethereal: only one someone has made their own is kept: fed, leashed, named or let out of a bucket. You hear one rarely: a low, distant call every 20 seconds or so.</p>
<div class="strip">${I('chorus','Chorus Fruit on a Stick')}${I('tendril-pod','Tendril Pods')}${I('void-tears','Bucket of Void Tears')}</div>`},
{title:'A Drifter ridden', html:`
${film('entry_drifter_ride','A large Drifter on its own model: mounting, steering, sprinting, a burst from a Chorus Fruit on a Stick, then a full charged leap that throws its rider ashore.')}`},
{title:'The charged leap, worked out', html:`
<h2>From a tap to a breach</h2>
<p>The leap is the mod’s own maths (DrifterLeap, unit tested). A held jump scales the launch from 0.4 of it for a tap to all of it for a full bar. A full launch goes up at 3 blocks a tick and forward at 1.25 more than it was already going; then each tick it falls 0.04 faster, the launch’s push fades by 2%, and the speed it left the tears at is kept the whole way (Dec 18).</p>
${tb(['Jump bar','Power','Height','From a standstill','At a cruise','In the air'],[
['A tap','40%','17 blocks','17 blocks','42 blocks','2.9 s'],
['Half','70%','54 blocks','38 blocks','81 blocks','5.2 s'],
['Full','100%','111 blocks','58 blocks','121 blocks','7.4 s']])}
<p>The tears lie at Y −56, far below the islands, so a full leap is what gets you back up. The speed it keeps is capped at its own top speed, so chained leaps can’t bank more, and hitting a wall in the air drops it on that axis. Coming down onto the tears it skims on above its top speed, losing 3% a tick for up to 60 ticks, instead of stopping dead.</p>
<h3>Thrown ashore</h3>
<p>If the leap comes down low over solid ground, the Drifter throws you off forward at 0.8 blocks a tick with 3 seconds of slow falling, then hops back to where it took off and drops to the tears. Solid ground means sturdy blocks within 2 under its middle and under both its sides, so a lone pillar or a bridge over the sea doesn’t count. Get off in mid-air and you get slow falling too.</p>
<p class="small">Config: <code>drifters.breachPower</code> 3.0, <code>leapForward</code> 1.25, <code>leapGravity</code> 0.04, <code>landingGlideTicks</code> 60, <code>flingSpeed</code> 0.8. Height is about the square of the launch over twice the gravity.</p>`},
{title:'The leap, by charge', html:`
${fig('entry_leap','The Drifter’s leap computed tick by tick from the mod’s numbers, from the void-tear sea toward an island 40 blocks above it and 44 blocks out. Pick how long the jump is held, and whether it was already cruising.', btns('lp', [['0','A tap'],['0.5','Half the bar'],['1','A full bar'],['c','Full, at a cruise']]), 'tall')}`},

{title:'Gravity you carry', html:`
<h2>Drifting and Weight</h2>
<p>Two potions change your gravity wherever you are, in any dimension (Rowen, Dec 15). Drifting is Leaping’s End upgrade; Weight is Drifting corrupted.</p>
${steps([['awkward','Potion of Leaping','vanilla'],['en-drifting','Potion of Drifting','+ Shelf Crystal'],['en-weight','Potion of Weight','+ Fermented Spider Eye']])}
${tb(['Effect','Gravity','Jump','Also','Lasts'],[
[I('en-drifting','Drifting'),'−35%','+20%','No fall damage','3:00 (8:00 with redstone)'],
['Drifting II','−70%','+40%','No fall damage','1:30 (glowstone)'],
[I('en-weight','Weight'),'+50%','−15%','+40% knockback resistance; Levitation wears off twice as fast','3:00 (8:00)'],
['Weight II','+100%','−30%','+80% knockback resistance; Levitation three times as fast','1:30']])}
<p>The numbers opposite come from vanilla’s jump (0.42 blocks a tick up, 0.08 gravity, 2% drag a tick) with each effect’s modifiers applied. A sprint-jump on Drifting II clears nearly five times the height of a normal one and hangs for over two seconds.</p>
<p>Weight is the defensive one: shulkers that try to float you off an island get half the time, and a Shellless Shulker’s leap or a sweep’s shove moves you less. An End Brewer fed a Shelf Crystal brews Drifting directly.</p>`},
{title:'One jump, five gravities', html:`
${pfig('entry_gravity','The same sprint-jump with no effect, on Drifting, Drifting II, Weight, and inside a Drift field. Pick one; the label gives its height, reach and time in the air.')}`},
{title:'Gravity you find', html:`
<h2>Drift fields and floating bridges</h2>
<p>Out on the Crystal Shelf, far into the Wastes, some crystal spires are crowned with a <b>Drift Crystal</b> (one in ten spired Shelf chunks). Each holds a sphere of low gravity 12 blocks around it. Gravity is never a biome-wide rule here: it is that sphere and nothing else.</p>
${tb(['In a field','Effect'],[
['You and any living thing','A quarter of normal gravity, no fall damage. A rider gets its mount’s answer'],
['Arrows and thrown items','A quarter of their gravity: snowballs, pearls, potions and arrows arc flatter'],
['Shelf Crystal Buds','Grow, one stage at a time; outside a field they never do'],
[I('suspended-stone','Suspended End Stone'),'Stays exactly where you place it']])}
<p>Suspended End Stone is eight end stone around a Shelf Crystal. Inside a grown crystal’s field it hangs in mid-air, so you can bridge or build a launch pad with no scaffolding. Anywhere else it falls like sand. A random tick rechecks each block, so stone left hanging when its field goes falls a moment later.</p>
<ul class="pr">
<li>A redstone signal on a Drift Crystal switches its field off.</li>
<li>Fields work only in the End, and never inside a dragon’s domain, where the world behaves predictably.</li>
<li>A placed Drift Crystal powered by a placed Dragon Heart or an End Crystal makes a field at home (half the radius). Since Dec 19 a placed field holds Suspended End Stone up too, and grows Shelf Crystal Buds a quarter as fast as a wild one, each grown bud paying 5 XP.</li>
</ul>`},
{title:'A bridge with no scaffolding', html:`
${film('entry_suspended','A Drift field on the Crystal Shelf: a Suspended End Stone bridge out over the void, the block that falls past the field’s edge, a Potion of Drifting for the last gap, and the bridge falling when the crystal is powered.')}`},

{title:'Dimensional Phase, landing', html:`
<h2>Where the potion puts you</h2>
<p>The Potion of Dimensional Phase ${I('potion-phase')} moves you one dimension with no portal: up (× 8) when you drink it, down (÷ 8) when you drink it sneaking. Charges scale the step: Sugar ×4, Glowstone ×16, Amethyst ×24. Since Dec 18, if you last aimed at a star through a First-sight spyglass, it takes you to that star instead.</p>
${tb(['Arriving in','You land'],[
['The End','On the nearest island surface within 64 blocks of the mapped point; failing that, on an obsidian platform at Y 49'],
['The Overworld','On the surface at the mapped point, on the canopy rather than inside a tree'],
['The Nether','Scanning down from Y 120 for two blocks of air over a solid floor; failing that, in a carved pocket'],
['Nowhere (top or bottom of the order)','It fizzles, and the potion is spent']])}
<ul class="pr">
<li>Only you move. Splash and lingering Phase move only the one who threw them, and tipped arrows do nothing.</li>
<li>Every jump can leave an Endermite behind as residue, unless the spot already has a few.</li>
<li>From the Dead Lattice you can only shift down, measured from where you came in.</li>
<li>Void Tears are bottled only in the End, and the potion needs them, so it is never the first way in.</li>
</ul>
<p class="small">The Anchored branch ends in Spatial Anchoring, which keeps your absolute coordinates instead. It is in the Potions chapter.</p>`},
{title:'Dimensional Phase, five landings', html:`
${pfilm('entry_phase','Five Phase landings. Pick one: up onto an island, up over open void, down into the Nether, a triple-charged jump, and a fizzle with its residue.')}`},
{title:'The Drifting Ender Eye', html:`
<h2>An Eye that knows the wells</h2>
<p>The ${I('drifting-eye','Drifting Ender Eye')} ${st('Built')} is the End’s own Eye. Thrown in the End it drifts toward the nearest First well, never a stronghold, slower than a vanilla Eye, and it never shatters. When its flight ends it comes back to you if you are near; otherwise it settles where it stopped, hanging in the air if only void lies below. Since Dec 20 it looks out to 12,288 blocks and says when “the First are far”, so the Eyrie Vault’s eye leads out of the domain. Outside the End, or with no well in reach, it hangs still.</p>
<h3>Making one (Dec 20)</h3>
${tb(['','',''],[[I('shelf-bud','Shelf Crystal'),I('en-fragment','Fragment'),I('shelf-bud','Shelf Crystal')],[I('en-fragment','Fragment'),I('eye','Eye of Ender'),I('en-fragment','Fragment')],[I('shelf-bud','Shelf Crystal'),I('en-fragment','Fragment'),I('shelf-bud','Shelf Crystal')]])}
<p>Four Architectural Fragments round an Eye of Ender, with a Shelf Crystal in each corner. The fragments are easy: an arrival court’s urn holds 2 to 4, so two courts are an Eye. The Shelf Crystals mean a trip to the Crystal Shelf first, which is why the recipe asks for them: on landing alone, the court’s urn would have made the Eye moot.</p>
<h3>Where else they come from</h3>
${tb(['Source','Chance'],[['The Eyrie Vault, after the kill','Always'],['A Domain City vault or the top vault','20%'],['A Rift crypt’s reliquary vault','10%'],['A Shelf Crystal Cluster thrown into a Void Well','Now and then, instead of a Bottled Void Mote']])}
<p class="small">The same job is done for free by the arrival court’s Wayfinder stone and by any End Rod set on crying obsidian over obsidian: the rod swings to point at the nearest well past 96 blocks. The Eye is the one you can carry.</p>`},
{title:'The Drifting Eye, thrown', html:`
${film('entry_drifting_eye','From the arrival court’s urn to a First well: fragments and Shelf Crystals crafted round an Eye, the Eye thrown, drifting slow over the void toward the nearest well, and coming back to the hand.')}`},
{title:'Finding things as an admin', html:`
<h2>The structure locate command ${st('Built')}</h2>
<p>An End 32,000 blocks across can’t be tested by walking, so admins (permission level 2) get <code>/endoverhaul locate</code> (Dec 16).</p>
${tb(['Command','What it does'],[
['<code>/endoverhaul locate overworld</code>','Lists the nearest of every mod structure that can generate in the Overworld, nearest first, each with a click-to-teleport button'],
['<code>/endoverhaul locate end</code>','The same for the End: Keeper’s dungeons, First wells, dungeon islands, cities and the rest'],
['<code>/endoverhaul locate end &lt;structure&gt; [count]</code>','Only that structure, the nearest few, searched as far as vanilla’s /locate'],
['<code>/endoverhaul locate goto &lt;dimension&gt; &lt;x&gt; &lt;z&gt; [structure]</code>','What the button runs: lands you on solid ground at or next to the structure, never in the End’s void']])}
<ul class="pr">
<li>Only structures that can generate in the dimension you pick are offered; asking for another says it “does not generate in that dimension”.</li>
<li>The overview looks 6,000 blocks round you and shares one budget of 2,000 checks across every structure, so it runs in one server tick.</li>
<li>A single structure stops after 6,000 checks, so a rare one can’t stall the server.</li>
<li>The landing looks for ground within 32 blocks of the structure.</li>
</ul>
<p class="small">Other admin commands: <code>/endoverhaul where</code> (the domain and life you stand in), <code>domain set</code>, <code>dragon … spawn|kill|light</code> and <code>weather</code>.</p>`},
{title:'Choosing a way', html:`
<h2>Which way, when</h2>
${tb(['You want to','Best way','Why'],[
['Get into the End the first time','A Threshold Stronghold’s frame','Two Eyes; a quiet arrival room'],
['Reach the Eyrie with no kill','Beat a Keeper, key a satellite’s half','One pearl from the arrival room'],
['Reach the Eyrie now','The main stronghold’s portal','Straight there, under the dragon'],
['Cross one gap, once','A large Drifter, then a leap ashore','Fast and free, if one is near'],
['Cross the same gap every day','The Lith, on a timetable','Free, carries two, calls to a bell'],
['Build where there is no ground','Suspended End Stone in a Drift field','No scaffolding'],
['Find a First well','A Drifting Ender Eye, or the court’s Wayfinder stone','Crafted from the court’s fragments'],
['Get home in a hurry','Drink a bottle of Void Tears','Straight to spawn'],
['Get home to the right place','A Rift Gate pair you built','One pearl, exact'],
['Cross the world','Into a First well (or a Sealed First Liquid) and through the Lattice to a locked star, then Spatial Anchoring','Seconds instead of hours']])}
<p>The End is never a shortcut on foot: it is eight times slower to walk than the Overworld. What makes it fast is what you build or tame on top of it, and every one of those has a catch you can see coming.</p>`}
]);
}
