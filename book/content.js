// Book content: the End Dimension Overhaul consolidated design (v2, 2026-10-01) set as pages.
{
const I = window.ICON, BI = window.BIOME;
const tb = (h, rows, c='') => `<div class="tw"><table class="${c}"><thead><tr>${h.map(x=>`<th>${x}</th>`).join('')}</tr></thead><tbody>${rows.map(r=>`<tr>${r.map(x=>`<td>${x}</td>`).join('')}</tr>`).join('')}</tbody></table></div>`;
const st = s => `<b class="st s-${s.toLowerCase()}">${s}</b>`;
const fig = (scene, cap, ctl='', tall='') => `<figure class="f3 ${tall}"><div class="v3d${tall==='hero'?' nolab':''}" data-scene="${scene}"><canvas></canvas><div class="lb"></div><span class="hint">Drag to turn · scroll to zoom</span></div>${ctl?`<div class="ctl">${ctl}</div>`:''}<figcaption>${cap}</figcaption></figure>`;
const pfilm = (scene, cap) => `<figure class="f3 tall"><div class="v3d" data-scene="${scene}"><canvas></canvas><div class="lb"></div></div><div class="ctl vc"><button type="button" data-act="play">Pause</button><input type="range" class="seek" min="0" max="1000" value="0" aria-label="Seek"><span class="tc">0:00</span></div><div class="ctl"><span class="pick"></span></div><figcaption>${cap}</figcaption></figure>`;
const pfig = (scene, cap) => `<figure class="f3 tall"><div class="v3d" data-scene="${scene}"><canvas></canvas><div class="lb"></div><span class="hint">Drag to turn · scroll to zoom</span></div><div class="ctl"><span class="pick"></span></div><figcaption>${cap}</figcaption></figure>`;
const mfig = (id, cap) => `<figure class="f3 tall mob"><div class="v3d" data-scene="mob:${id}"><canvas></canvas><div class="lb"></div><span class="hint">Drag to turn · scroll to zoom</span></div><div class="ctl"><span class="pick" aria-label="Animations"></span></div><figcaption>${cap}</figcaption></figure>`;
const MOBS = window.MOBS || {};
const mobPage = (id, name, where, body, url) => { const m = MOBS[id] || {anims:[], cubes:0}; return {ch:'models', title:name, html:`
${mfig(id, `<span class="small">${where}</span><br>${body} <span class="small">${m.cubes} cubes, ${m.anims.length} animations. <a href="${url}" target="_blank" rel="noopener">Open the full viewer</a>.</span>`)}`}; };
const film = (scene, cap) => `<figure class="f3 tall"><div class="v3d" data-scene="${scene}"><canvas></canvas><div class="lb"></div></div><div class="ctl vc"><button type="button" data-act="play">Pause</button><input type="range" class="seek" min="0" max="1000" value="0" aria-label="Seek"><span class="tc">0:00</span></div><figcaption>${cap}</figcaption></figure>`;
const lbars = rows => { const mx = Math.log10(Math.max(...rows.map(r=>r[1]))*1.2); return `<div class="bars">${rows.map(r=>`<div class="br${r[3]?' hi':''}"><span class="bl">${r[0]}</span><span class="bt"><i style="width:${Math.max(2,Math.log10(r[1]*10)/ (mx+1)*100)}%"></i></span><span class="bv">${r[2]}</span></div>`).join('')}</div>`; };
const btn = (act, t) => `<button type="button" data-act="${act}">${t}</button>`;
const th = n => `<canvas class="th" data-thumb="${n}" width="128" height="128"></canvas>`;
const ent = (t, name, kind, s, body, drops) => `<div class="ent">${th(t)}<div><h4>${name} ${st(s)}</h4><p class="k">${kind}</p><p>${body}</p>${drops?`<p class="dr"><b>Drops.</b> ${drops}</p>`:''}</div></div>`;
const bars = rows => { const m = Math.max(...rows.map(r=>r[1])); return `<div class="bars">${rows.map(r=>`<div class="br"><span class="bl">${r[0]}</span><span class="bt"><i style="width:${Math.max(1.2,r[1]/m*100)}%"></i></span><span class="bv">${r[2]}</span></div>`).join('')}</div>`; };
const steps = rows => `<ol class="brew">${rows.map(r=>`<li>${I(r[0])}<span><b>${r[1]}</b><small>${r[2]}</small></span></li>`).join('')}</ol>`;

const pages = [
{ch:'cover', cls:'cover', html:`
<div class="cv">
 <p class="cvk">A design for Minecraft Java Edition · NeoForge 1.21.1</p>
 <h1>End Dimension Overhaul</h1>
 ${fig('domain','The Eyrie under its storm, ringed by satellite islands inside the dragon’s domain.','', 'hero')}
 <p class="cvb">The consolidated design, v2 · Oct 1, 2026 · Rowen</p>
</div>`},

{ch:'contents', title:'Contents', html:`
<h2>Contents</h2>
<p class="lede">Every chapter of the plan, with 3D models you can turn, short films of how travel works, and drawings of the items, potions, creatures and biomes it adds. Turn pages with the corner tabs, arrow keys or a swipe.</p>
<ol class="toc" id="toc"></ol>`},

{ch:'philosophy', title:'Design philosophy', html:`
<h2>The End is a place to live, not a dungeon</h2>
<p>The End is a dimension to inhabit, navigate and reshape, and it is the game’s long-range travel layer: a way to cross the world that is neither an elytra nor a modded waystone. Dragons are environmental features with consequences, portals are player-owned infrastructure, and the scale is deliberate. It should feel vast, lonely and geometrically coherent, and accumulate a story rather than tell one.</p>
<ul class="pr">
<li><b>Choice over gates.</b> Nothing is locked behind a mandatory kill. Killing a dragon is rewarded, and so is leaving it alive.</li>
<li><b>Infrastructure as gameplay.</b> Portals are physical objects players find, own, move, break and repair.</li>
<li><b>Two parallel networks.</b> Player-built portals for local and regional travel; the First’s ancient Lattice for macro travel. Neither gates the other.</li>
<li><b>Navigation as a skill.</b> Read the sky, the clouds, where the void gathers, which way a Mote drifts.</li>
<li><b>No GUIs in the End.</b> Nothing that generates there opens a screen. Interaction is item, mob or structure.</li>
<li><b>Vanilla plus.</b> Built on crystals, vaults, leads, buckets, striders, piglin conversion, scutes.</li>
<li><b>Readable consequences.</b> Coral bleaches, creatures shiver, chains crumble, the sky fills in.</li>
<li><b>Ethereal ecology.</b> Ambient life is computed from the world’s state, appears when observed and is never saved. Only what players keep persists.</li>
</ul>`},

{ch:'first-session', title:'A first session', html:`
<h2>A first session</h2>
<p>The End becomes a dimension eight times the Overworld’s scale, organised into clusters: a dragon’s island, the Eyrie, ringed by satellite islands inside the dragon’s domain, with vast Wastes between. Player-built portals link it together; the First’s ancient Lattice crosses hundreds of thousands of blocks in minutes.</p>
<p class="story">You follow Eyes of Ender and they lead you not to a stronghold but to something smaller a few hundred blocks short of one: a trial-chamber-style ruin with an End aesthetic. The construct in its last room drops a key. Behind the dragon-motif door the vault ejects a map, a 32:1 rendering of an island cluster with a dragon on the central island, and the 2×2 frame in the next room already has two Eyes in it. You add two more.</p>
<div class="strip">${I('eye','Eye of Ender')}${I('trial-key','Trial Key')}${I('chart','Cluster Chart')}</div>
<p class="story">You arrive in a quiet room on a satellite island. Breath clouds drift at mid-height and the horizon shimmers like the inside of a dome. You put the key to the dark chained frame in the corner; it lights, and its partner lights somewhere you can’t see.</p>`},

{ch:'first-session', title:'A first session', html:`
<p class="story">You step through onto the Eyrie. The dragon is overhead. Lightning walks across the pillars. Everything around the perch is alive: slow creatures grazing the clouds with their mouths open, serpents in the breath, glowing growth on every surface. You have no elytra, but you learn fast what the posts with chains do to anyone who tries.</p>
<p class="story">You come back with friends, and one night you kill it. The storm collapses into a fog you can bottle. Every frame on the island snaps its chains and lights in sequence. The vault under the perch opens for each of you once. The heart is in your hand, and everything around you has started to shiver.</p>
<div class="strip">${I('breath','Dragon’s Breath')}${I('dragon-heart','Dragon Heart')}${I('portal','Lit portal')}</div>
<p class="story">Back in the Overworld, people look up and see a radial pattern of stars where there was nothing. Your network is visible from home.</p>
<p class="note">The dragon is not the point. Alive, it pays out services; killed, it pays out objects. The deeper game is building a portal network across many clusters while slowly learning what the First were.</p>`},

{ch:'scale', title:'Scale and geometry', html:`
<h2>One Nether block is eight Overworld blocks is sixty-four End blocks</h2>
<p>The End is 8× the Overworld. This is fixed, and everything derives from it. Moving up the hierarchy multiplies coordinates by 8 at each step; moving down divides. Modded dimensions can be inserted anywhere by config.</p>
<p>The End is therefore eight times slower to cross on foot. It is a shortcut only through the portal network and the Lattice, never by walking: build the network once and pay a pearl per trip, or brew Spatial Anchoring for one fast trip.</p>
<h3>Distances in End blocks</h3>
${bars([['Eyrie to Eyrie',32000,'~32,000'],['Wastes gap between domains',16000,'~16,000'],['Domain radius',8000,'~8,000'],['Satellite to its Eyrie',6000,'2,000–6,000'],['The Roost',96,'64–96']])}
<p class="small">Every number here is a config value. 48,000 / 6,000 is the alternative spacing if the Overworld feels crowded.</p>`},

{ch:'scale', title:'Scale and geometry', html:`
${fig('scale','The same spot in three dimensions: one Nether block, an 8×8 Overworld patch, a 64×64 End plate. The beam is one position, scaled.','', 'tall')}
`},

{ch:'scale', title:'The cluster lattice', html:`
<h2>One seeded lattice, two dimensions</h2>
<p>From the world seed one lattice computes cluster centers and, for each, 4–9 satellite offsets. The Overworld places the main stronghold at the center and satellites at the offsets; the End places the Eyrie at 8 × center and satellite islands at 8 × (center + offset). Neither dimension places on its own. A cluster is guaranteed near world spawn.</p>
${tb(['Feature','End','Overworld'],[
['Dragon island to dragon island','~32,000','~4,000'],
['Satellite to its Eyrie','2,000–6,000','250–750'],
['Domain radius','~8,000','~1,000'],
['The Roost (inner domain)','64–96','—'],
['Wastes gap between domains','~16,000','~2,000'],
['First Hub spacing','one per ~48k × 48k, never within 10k of a domain','—'],
['Esoteric biomes','over 12,000 from any domain center','—']])}
<p class="small">Eyes of Ender lead to the nearest satellite, so the satellite-to-Eyrie distance is the first walk.</p>`},

{ch:'strongholds', title:'Stronghold clusters', html:`
<h2>Eyes lead to the safe door first</h2>
<p>Vanilla’s ring of strongholds is replaced by a placement that reads the cluster lattice: one main stronghold at the center and 4–9 satellite structures 250–750 blocks out in a star or hex, with noise. Nearest-structure lookup keeps Eyes of Ender and /locate working. Eyes fly to the nearest satellite, so the safer path is the one players find first, and the Cluster Chart is how they find the main stronghold.</p>
${tb(['Structure','Per cluster','Its portal leads to'],[
['Main stronghold: full vanilla-style, with a loose portal pair in the portal room','1','Straight onto the Eyrie. High risk'],
['Satellite (Threshold Ruins): trial-chamber style, End aesthetic, miniboss, dragon-motif vault, 2×2 frame','4–9','A quiet arrival room on the matching satellite island']])}
`},

{ch:'strongholds', title:'Stronghold clusters', html:`
${fig('cluster','An Overworld cluster: the main stronghold in the middle, satellites in a star. The Eye flies to the nearest satellite.','', 'tall')}`},

{ch:'strongholds', title:'Inside a satellite', html:`
<h2>Key, chart, frame, and a way in</h2>
<p>The <b>Threshold Keeper</b> ${st('Proposed')} is a construct the stronghold builders left to guard their survey: end stone and chains animated by one Eye of Ender. Slow heavy melee, a telegraphed chain sweep, a chain pull at range that previews domain grounding, and a vulnerable window after the sweep. It drops the Trial Key; the vault takes it and ejects the Cluster Chart, a 32:1 map of the cluster. The 2×2 frame takes two to four Eyes.</p>
<div class="strip">${I('trial-key','Trial Key')}${I('chart','Cluster Chart')}${I('eye','2–4 Eyes')}</div>
<h3>End frames</h3>
<p>Frames are positional and two-way, like Nether portals: the Overworld frame lands you at 8× its position and the return frame brings you back. They can’t be crafted or moved. If the target is void, vanilla’s obsidian platform is reused.</p>
<p>The arrival room holds the return frame, the island’s chained portal half, a broken frame as a hint that portals move, and no hostile mobs. The Trial Key lights that one link to the Eyrie; the dragon’s death lights every link at once. Nobody arrives with elytra, so first arrival is grounded by circumstance.</p>`},

{ch:'travel', title:'Getting around', html:`
<h2>The End is a shortcut only through its networks</h2>
<p>Every dimension measures the same trip differently. One Overworld block is an eighth of a Nether block and eight End blocks, so walking the End is eight times slower than walking home. Its speed comes from what is built on top of it: the portal network for regional trips and the Lattice for crossing the world.</p>
<h3>One trip of 200,000 Overworld blocks</h3>
${lbars([['Walk the End (1.6M blocks)',6200,'~4.3 days'],['Walk the Overworld',774,'~13 h'],['Walk the Nether (25,000)',97,'~1.6 h'],['The Lattice alone',26,'~26 min'],['Lattice + Spatial Anchoring',3.25,'~3 min',1],['A built portal pair',.05,'one pearl',1]])}
<p class="small">Walking at about 4.3 blocks a second; Lattice times from the design (about 1,024 End blocks a second). Bars use a log scale so the short trips stay visible.</p>
<p>The film opposite plays one trip in all three dimensions side by side. Press pause, drag the slider, or drag the scene to look around.</p>`},
{ch:'travel', title:'Same trip, three dimensions', html:`
${film('film_walk','One 1,000-block Overworld trip walked in the Nether, the Overworld and the End, then made with a portal pair.')}`},
{ch:'travel', title:'Every way to move', html:`
<h3>Every way to move</h3>
${tb(['Method','Cost','Best for'],[
[I('eye','Stronghold frame'),'Eyes of Ender; fixed places','The first way in, always to a satellite'],
[I('portal','Portal pair'),'A pearl per trip; carrying and cracking the pair','Base to Eyrie, island to island, cross-dimension once tuned'],
[I('potion-phase','Dimensional Phase'),'Void Tears; arrive at ×8 or ÷8 (or ×4, ×16, ×24 with charge)','Jumping a dimension anywhere, no portal'],
[I('void-tears','Falling into the void'),'Free, but you land at End ÷ 8, far from home','An emergency exit, or a cheap long hop'],
['Void Drifter','Taming and Chorus Fruit on a Stick','Crossing the void while grounded'],
[I('potion-ascent','Potion of Ascent'),'Phantom Membrane','Getting above the cloud layer in a domain'],
[I('drifting-eye','First Hub + Lattice'),'Finding a hub','Crossing hundreds of thousands of blocks'],
[I('potion-anchoring','+ Spatial Anchoring'),'First Liquid, breath, tears, stabilised chorus','Arriving at true Overworld coordinates, 8× faster']])}
<p class="small">Elytra are grounded by Chain Posts below a domain’s clouds; the Dragonwing Elytra ignores them but wears out fast there.</p>`},
{ch:'travel', title:'Crossing the world', html:`
${film('film_cross','The long trip: Overworld to End by potion, a First Hub into the Lattice, then Spatial Anchoring back down at the true coordinates.')}`},
{ch:'travel', title:'Your first way in', html:`
<h2>Your first way in</h2>
<ol class="steps">
<li>${I('eye')}<span>Throw an Eye of Ender. It leads to the <b>nearest satellite</b> of a stronghold cluster, the safe door, not the main stronghold.</span></li>
<li>${I('trial-key')}<span>Beat the Threshold Keeper for the <b>Trial Key</b>; the vault ejects the <b>Cluster Chart</b>.</span></li>
<li>${I('eye')}<span>Fill the 2×2 frame with two to four Eyes and step in. You land at <b>8× your position</b> on the matching satellite island.</span></li>
<li>${I('portal')}<span>The arrival room’s portal half is chained. The Trial Key lights it, and its partner on the Eyrie.</span></li>
<li>${I('dragon-heart')}<span>Kill the dragon and every remaining link on the Eyrie lights at once. Leave it alive and you key the satellites one by one.</span></li>
</ol>
<p class="small">The main stronghold’s own portal goes straight to the Eyrie: high risk, for players who know what they’re doing. Void Tears gate the Dimensional Phase potion, so strongholds are the only way in the first time.</p>`},
{ch:'travel', title:'First way in', html:`
${film('film_entry','From an Overworld satellite to the Eyrie: Eye, key, frame, arrival room, the chained link, and a pearl through.')}`},
{ch:'travel', title:'Falling is a journey', html:`
<h2>Falling is a journey, not a death</h2>
<p>The void under the End is ${I('void-tears','Void Tears')}, an ocean from Y 0 down. Falling in sends you to the Overworld at your End position ÷ 8, at the surface or the nearest open spot. From the End’s outer clusters that can be tens of thousands of blocks from home.</p>
<div class="strip">${I('void-tears','Bottle: back to spawn')}${I('potion-phase','Brew: Dimensional Phase')}</div>
<p>To cross the void on purpose, ride a large Void Drifter: it swims through void tears and never triggers the transport. It works inside domains and across the Wastes, so a grounded player always has a way between islands. Dense domain terrain also lets you pearl-hop between neighbouring islands.</p>
<p class="small">Dying in the End also returns you through the void: you go to spawn and your items drop where you died, unless a charged End Respawn Anchor brings them back.</p>`},
{ch:'travel', title:'Falling and the Drifter', html:`
${film('film_void','Two ways off an island: fall into the void-tear ocean and surface in the Overworld at ÷ 8, or ride a Void Drifter across.')}`},

{ch:'travel', title:'Moving inside the End', html:`
<h2>Moving inside the End</h2>
<p>Inside, the End is islands over the void-tear ocean. None of the ways across is a teleporter; each has a catch.</p>
<div class="strip">${I('pearl','Pearl-hop')}${I('potion-ascent','Ascent')}${I('stabilised-chorus','Stabilised Chorus')}${I('drifting-eye','Drifting Eye')}${I('wing','Dragonwing')}</div>
<ul>
<li><b>Pearl-hopping</b>: domain terrain is dense enough to pearl between islands.</li>
<li><b>Potion of Ascent</b>: launches you above the clouds, out of the Chain Posts’ reach.</li>
<li><b>Void Drifter</b>: ride it through the void tears; steer with Chorus Fruit on a Stick.</li>
<li><b>Stabilised Chorus</b>: grows only in active domains and sends you to the nearest safe surface.</li>
<li><b>Drifting Ender Eye</b>: drifts slowly to the nearest First Hub.</li>
<li><b>Dragonwing Elytra</b>: ignores grounding, but burns durability fast inside domains.</li>
</ul>
<p class="small">Pick one under the film to watch it.</p>`},
{ch:'travel', title:'Moving inside the End', html:`
${pfilm('intravel','Six ways to move between End islands. Pick one; drag to turn the camera.')}`},

{ch:'domains', title:'Dragon domains', html:`
<h2>A domain is an ecosystem under a dragon</h2>
<p>A circle of ~8,000 End blocks around the Eyrie covering every satellite. It is where the End feels most like the End you know, and stronghold portals always arrive inside one.</p>
<h3>The domain registry</h3>
<p>Biomes are baked at worldgen and can’t change when a dragon dies, so domain state lives in a runtime registry: per cluster, its center, radius, state (active, cleared, resummoned), when that changed, and the Roost’s extent. Grounding, breath, Relays, Grazers, coral, the First, city decay and Destabilised all ask one question: is this position in an active domain, and how old is it?</p>
<h3>The boundary is a cloud</h3>
<p>Dragon’s breath hangs as a cloud layer over the whole region at a fixed height (default Y 160), denser toward the Eyrie and thickest near the edge. Reaching the cloud is the boundary test. A faint dome marks the edge from outside; leaving fires the advancement “The Air Clears”.</p>`},

{ch:'domains', title:'Dragon domains', html:`
${fig('domain','The domain: Eyrie and pillars, satellites, Chain Posts, the breath layer. A glider under the clouds near a post is dragged down; one above flies free.','', 'tall')}`},

{ch:'domains', title:'Chain Posts and the Roost', html:`
<h3>Chain Posts and grounding</h3>
<p>Grounding comes from Chain Posts, sculk-sensor-like objects scattered through the domain, densest near the Eyrie and along the dragon’s routes. Fall-fly below the cloud layer in range of one and its chains animate out, the dragon roars, and you are dragged to the ground (“Grounded”). Short bursts of flight work; sustained flight doesn’t. Above the clouds there is no grounding, and the Potion of Ascent is the fast way up.</p>
<p>Posts are breakable: clear an area and it is free to fly in, until the dragon replants them ${st('Proposed')}. When a domain clears they go inert and crumble. Range and density are the two balance levers. A grounded player crosses the void on a large Void Drifter, or pearl-hops between dense islands.</p>
<h3>Breath and the Roost</h3>
<p>Breath clouds generate slowly and can be bottled: farm dragon’s breath without killing anything. The Roost, 64–96 blocks around the perch, is the ecosystem at full strength: Grazer herds, Wyrms, coral on every surface, clouds thick enough to bottle by walking through, and an End storm of lightning on the pillars. The most dangerous and most valuable place in the cluster is the same place.</p>
<h3>Endermen</h3>
<p>Undecided. Recommended: eye contact becomes a few seconds of staring, and a worn or offhand dragon head makes Endermen ignore you.</p>`},

{ch:'dragon', title:'The dragon', html:`
<h2>A server should argue about whether to kill it</h2>
<p>Every cluster has its own dragon and its own fight. Vanilla’s fight is hard-wired to the origin, so the controller is rewritten per cluster: pillars, crystals, a boss bar scoped to the domain, perch, kill, resummon. The dragon entity stays vanilla. It patrols and perches, thickens breath along its routes and replants broken posts ${st('Proposed')}. The living dragon gives services; the kill gives objects.</p>
<h3>What a living dragon gives</h3>
${tb(['Service','How',''],[
['Falling XP','Trails XP orbs while flying over the Roost',st('Accepted')],
[I('dragon-scale')+' Dragon Scales','One per perch cycle (5–8 min); an hour matches a kill',st('Accepted')],
['The Roost','Full density, the storm, breath to bottle',st('Accepted')],
['Crystal tempering','Item in a pillar-top cradle; the healing beam raises one enchantment above max, then the crystal shatters',st('Proposed')],
['Heal-spill XP','Each crystal heal spills XP',st('Proposed')],
['Farms','Grazers, Wyrm scales, coral, intact Domain Cities',st('Accepted')]])}`},

{ch:'dragon', title:'Crystal tempering', html:`
${film('film_temper','Crystal tempering (proposed): an item in a pillar-top cradle is caught in the healing beam and goes one enchantment level above max, then the crystal shatters.')}`},
{ch:'dragon', title:'What the kill gives', html:`
<h3>What the kill gives</h3>
${tb(['Object','What it does'],[
[I('dragon-heart','Dragon Heart'),'One per kill. The resummon key, not consumed. A spare heart projects a ~48-block mini-domain that keeps the ecosystem alive and heals Destabilised creatures'],
[I('dragon-head','Dragon Head'),'Guaranteed. Endermen ignore the wearer'],
[I('wing','Dragon Wings'),'Two membranes. With an elytra: the Dragonwing Elytra, which Chain Posts ignore, but which burns durability fast in an active domain'],
[I('smithing','Eyrie Vault'),'Under the perch; opens once per player after the kill. Void Enchantments, a smithing template, a Drifting Ender Eye, a loose portal pair'],
[I('dragon-scale','4–8 Scales'),'Same scales the living dragon sheds'],
[I('breath','Breath storm'),'The storm collapses into bottleable fog; older domains collapse harder '+st('Proposed')],
[I('portal','Every link lit'),'All Eyrie portals unlock in sequence as the chains snap']])}
<p class="small">Plus vanilla-pattern XP: a large sum for a cluster’s first kill, a small one on repeats. All accepted unless marked.</p>`},

{ch:'dragon', title:'The visible cost', html:`
${fig('roost','The Roost alive, then after the kill: coral bleaches, Grazers shiver grey, Wyrms fall, breath turns to ash. Resummon and what survived recovers.', btn('kill','Kill the dragon')+btn('resummon','Resummon'), 'tall')}`},

{ch:'dragon', title:'Destabilised and resummoning', html:`
<h3>Destabilised</h3>
<p>When a domain clears, every domain creature outside an active domain or a Heart’s zone takes one effect. It looks like a strider out of lava and runs on a timer like a piglin in the Overworld.</p>
${tb(['Creature','Grace','Then'],[
['Breath Grazers','Minutes','Die'],['Wyrms','Hours','Fall, scattering their last membranes'],['Shulkers','Days','Shed their shells; the city starts to decay'],['Domain Coral','Hours','Bleaches outward from the Eyrie'],['Chain Posts','Immediate','Inert, crumble'],['Dome and storm','Immediate','Gone']])}
<p>Anything still alive recovers if the domain returns or it reaches a placed Heart’s zone, so a leashed herd can be walked to a hearth and saved. What has converted stays converted.</p>
<h3>Resummoning</h3>
<p>Place the Dragon Heart on the perch pedestal and End Crystals on the pillars. The heart stays. The dragon is reborn, the domain and storm return, links never travelled both ways re-chain, survivors recover, and First who colonised the old domain become Aberrant Endermen. A heart left on the pedestal is a cluster anyone can revive; a pocketed one is one person’s decision.</p>
<div class="strip">${I('draconic-compass','Draconic Compass')}<span class="small">The egg is a trophy: craft it with an Eye for a compass to the nearest living dragon, or hold it and feel it pulse.</span></div>`},

{ch:'portals', title:'The portal network', html:`
<h2>Portals are objects you carry</h2>
<p>A portal (working name Phase Links; recommended name Tether) is one block with a block entity and a dyeable frame. Mine it with a diamond pickaxe and carry it as an item: relocate it, trade it, connect your base to anywhere you have reached. It is blast-proof and piston-immovable.</p>
<h3>The Homing Tether</h3>
<div class="strip">${I('portal','Anchor')}${I('tether','Tether')}${I('severed-tether','Severed Tether')}</div>
<p>A pair is one item until placed. Placing it puts the <b>Anchor</b> in the world and hands you the <b>Tether</b>, a normal item: drop it, store it, trade it, die with it. Sneak + right-click an Anchor whose partner isn’t placed and it recalls: a fresh Tether is minted, the generation ticks up, and every older Tether becomes a <b>Severed Tether</b> naming the Anchor that reclaimed it. Recall is the only rule, and its cost is the walk back.</p>
<p>Whichever half is placed is the Anchor. Lose both loose halves and the pair is lost. Two orphaned halves placed side by side and struck with the Tuning Fork become a new pair. A loose Tether shows in the sky as a flickering star.</p>`},

{ch:'portals', title:'The Homing Tether', html:`
${film('film_tether','Place a pair, lose the Tether, walk back and recall: a new Tether is minted and the old one becomes a Severed Tether.')}`},
{ch:'portals', title:'The portal block', html:`
${fig('portal','The portal block. Pick a dye for its frame and step through its degradation: three crack stages, then a Broken Portal that only the XP Altar repairs.', `<span class="sw" data-act="dye">${['#a77ba7','#d8d2c0','#3d7fd0','#d04f4f','#3fa35a','#e0a030','#2a2a33'].map(c=>`<button type="button" data-dye="${c}" style="--c:${c}" aria-label="Dye ${c}"></button>`).join('')}</span><label class="rg">Moves <input type="range" id="crack" min="0" max="4" value="0" step="1"></label><output id="crackv">New</output>`, 'tall')}`},

{ch:'portals', title:'Travel, tuning, repair', html:`
<h3>Activation and travel</h3>
<p>Throw an ender pearl through the frame. One pearl per player per trip; mobs pass, and anything leashed passes at a pearl each. Endermites drawn to portal use drop Eyes, so pearls, portals and Eyes make a closed economy.</p>
<h3>Tuning</h3>
<p>A pair links only within the End until tuned with the ${I('tuning-fork','Tuning Fork')} and a dimension material. Retuning overwrites; the material is spent.</p>
<div class="strip">${I('debris','Nether')}${I('diamond','Overworld')}${I('eye','End')}${I('echo-shard','Dead pocket')}</div>
<h3>Degradation and repair</h3>
<p>Each move after the first adds a crack, three stages like an anvil. After six moves (config) it becomes a ${I('broken-portal','Broken Portal')}: never destroyed, unusable until repaired at the ${I('xp-altar','XP Altar')}, a rare structure that burns nearby sculk as fuel. Recall adds no damage.</p>
<h3>Supply and permanence</h3>
<p>Portals come from satellites, the main stronghold’s portal room and the Eyrie Vault. They are craftable, very expensively and never before a first End visit: two Lodestones plus a shulker shell or bottle of breath, so a portal is a way back, never a way in. A link travelled both ways never shuts off again.</p>`},

{ch:'portals', title:'The network', html:`
${fig('network','A cluster’s links. A Trial Key lights one spoke; the kill lights them all in sequence. Pearls travel lit links; the base link is tuned with a diamond to reach the Overworld.', btn('key','Use a Trial Key')+btn('killnet','Kill the dragon')+btn('resetnet','Reset'), 'tall')}`},

{ch:'portals', title:'The sky', html:`
<h2>Your network is visible from home</h2>
<p>As the server unlocks portals, lights appear in the Overworld night sky: a live map of the whole network, the same for everyone, seen from where you stand. Direction in the sky is compass direction in the End; elevation is distance, with the zenith at your own position × 8.</p>
<figure class="sky"><svg viewBox="0 0 320 300" role="img" aria-label="Night sky dome with portal lights placed by direction and distance">
<defs><radialGradient id="skg"><stop offset="0" stop-color="#1d1638"/><stop offset="1" stop-color="#080612"/></radialGradient></defs>
<circle cx="160" cy="150" r="136" fill="url(#skg)"/>
<circle cx="160" cy="150" r="90" fill="none" stroke="#3a3160" stroke-dasharray="2 4"/><circle cx="160" cy="150" r="45" fill="none" stroke="#3a3160" stroke-dasharray="2 4"/>
<g fill="#cbbcf0" font-size="11" text-anchor="middle"><text x="160" y="10">N</text><text x="160" y="298">S</text><text x="308" y="154">E</text><text x="12" y="154">W</text></g>
<circle cx="160" cy="150" r="3" fill="#fff"/><text x="160" y="168" fill="#e8e2ff" font-size="11" text-anchor="middle">zenith: you × 8</text>
<circle cx="196" cy="122" r="2.2" fill="#fff"/><circle cx="130" cy="110" r="2.2" fill="#fff"/><circle cx="148" cy="190" r="2.2" fill="#fff"/>
<text x="200" y="114" fill="#e8e2ff" font-size="11">satellite</text>
<circle cx="232" cy="78" r="4.5" fill="#b77dff"/><text x="240" y="74" fill="#e8e2ff" font-size="11">Eyrie</text>
<circle cx="70" cy="210" r="4" fill="#b77dff"/><circle cx="64" cy="64" r="7" fill="#f0b648"/><text x="75" y="60" fill="#e8e2ff" font-size="11">First Hub</text>
<circle cx="250" cy="200" r="3" fill="#7ce08a"/><text x="232" y="220" fill="#e8e2ff" font-size="11">moved to Overworld</text>
<circle cx="100" cy="150" r="3" fill="#ff6b6b"/><text x="92" y="140" fill="#e8e2ff" font-size="11" text-anchor="end">orphaned</text>
<circle class="flk" cx="205" cy="168" r="3" fill="#fff"/><text x="212" y="180" fill="#e8e2ff" font-size="11">loose Tether</text>
<circle cx="110" cy="236" r="3" fill="#8a8696"/><text x="118" y="250" fill="#e8e2ff" font-size="11">inside a domain</text>
</svg><figcaption>Near links sit high, far ones sink toward the horizon. Nodes within about 2° merge. A spyglass zooms to a light; the amethyst spyglass filters by type.</figcaption></figure>
<p class="small">The server sends each player the raw graph about once a minute and on every unlock, move or break; the client draws it after the stars. The End sky shows nothing: inside, you navigate by the Chart.</p>`},

{ch:'portals', title:'The sky, from home', html:`
${fig('sky','Stand in the Overworld at night and look up. Drag to look around; the spyglass zooms in. Eyries are purple, satellites white, the First Hub amber; colour tints mark moved, orphaned and in-domain links.', btn('spy','Spyglass'), 'tall')}`},
{ch:'first', title:'The First', html:`
<h2>The End’s original people never left</h2>
<p>The First are tall, elongated beings whose limbs arrive before their bodies, who flicker out of phase between movements, and who are old enough that the player doesn’t register as a threat. They predate the dragons. Their biology is dimensional, they are the only thing in the End that grows sculk, and their residue explains sculk, Echo Shards and the Ancient Cities.</p>
<h3>Villages and wells</h3>
<p>They live in the Wastes, never in or beside an active domain, in groups of 2–5 around a Void Well. A village feels like a campsite. The well holds ${I('first-liquid','First Liquid')}, their biological anchor and the only ingredient for Spatial Anchoring; it can’t be manufactured.</p>
<p>At the center sits the <b>Well Heart</b>: unmineable, explosion-proof, refilling the well over a day, and retaliating when attacked. A bottle on the well drains it in one go; a bottle on the thin cloud around it collects slowly and leaves it whole. Drain it again and again and the First drift toward you, then the village gets smaller. The dimension doesn’t punish; it just becomes less.</p>
<p>Wells degrade toward domains: intact deep in First territory, unstable near borders, decayed to void tears inside domains. The End’s history is readable in where the void gathers.</p>`},

{ch:'first', title:'A First village', html:`
${fig('village','A First village in the Wastes: the Void Well and its Heart, the First standing in thought, Motes drifting, a Dimensional Tear nearby and the void-tear ocean below.','', 'tall')}`},

{ch:'first', title:'Offerings and hubs', html:`
<h3>Offerings</h3>
<p>The exchange is the well. Throw an item in and the First respond: sometimes First Liquid, sometimes architectural fragments, a locating item, or nothing. Energy-dense offerings get the strongest answers.</p>
<div class="strip">${I('debris','Ancient Debris')}${I('amethyst','Nether star')}${I('potion-ascent','XP bottle')}${I('dragon-head','Wither skull')}</div>
<p>Ancient Debris reliably yields First Liquid or a hub-locating item. Goat horns change their mood by variant and sound different in End air; note blocks and jukeboxes make them stand and face the source. There is no exchange rate and no menu. Nothing is ever taken from your inventory.</p>
<p>The First won’t enter an active domain. If a dragon is resummoned over a village that colonised a former domain, the colonists become Aberrant Endermen, and their kin mourn in silence and then hunt them. It is their only hostility.</p>
<h3>First Hubs</h3>
<p>Rare structures in the Wastes, never within 10,000 blocks of a domain. A ${I('drifting-eye','Drifting Ender Eye')} from a Domain City vault doesn’t shatter; it drifts toward the nearest hub. Each hub holds a fixed portal to the Lattice that can’t be widened, copied or moved, but can be destroyed, sealing that entry for good. Players own the consequence.</p>`},

{ch:'first', title:'An offering', html:`
${film('film_offer','An offering: Ancient Debris thrown into the Void Well, the First turning to consider it, and First Liquid rising in answer.')}`},
{ch:'first', title:'The Lattice', html:`
<h2>Cross 200,000 blocks by looking where you want to go</h2>
<p>Through a hub you float in a dark void with constellations above and below. Look toward one and space accelerates that way, to about 1,024 End blocks a second; look away and it slows. Only nearby hubs show at first; committing to a direction resolves more at the edges. The entry constellation is coloured so the way home is always findable. The Lattice is secretly 8× scaled, so a near-looking constellation may be thousands of blocks away. No menus, no mobs, no survival mechanics.</p>
<h3>200,000 Overworld blocks</h3>
${bars([['Lattice alone (1.6M End blocks)',26,'~26 min'],['With Spatial Anchoring',3,'~3 min']])}
<p class="small">With the potion you arrive at the true Overworld coordinates. That 8× gain is why the potion exists.</p>
<p>Implementation: the player doesn’t move. They are parked in a tiny void dimension; a virtual position drives a skybox of constellations, and they are teleported once on arrival. Other travellers are not rendered.</p>`},

{ch:'first', title:'The Lattice', html:`
${fig('lattice','Inside the Lattice. Drag to look; hold your gaze and space speeds up. The amber constellation is the way home.','', 'tall')}`},

{ch:'void', title:'Dead First Space and the void', html:`
<h3>Dead First Space</h3>
<p>Every vanilla Ancient City holds a portal in or beside its empty frame, left by the First fleeing the Deep Dark. They lead to cold pockets of First geometry: no constellations, no Eye, remnant architecture, ambient lore, and a small chance of a ready Potion of Dimensional Phase. A dead end; it counts as End-tier, so shifting down lands near the city. A pair tuned with an ${I('echo-shard','Echo Shard')} makes a private void room of its own. A Dimensional Tear framed with a portal becomes a fixed pocket portal.</p>
<h2>The void is an ocean, not a death</h2>
<p>Below the islands lies ${I('void-tears','Void Tears')}, a liquid from Y 0 down, with pools on undersides and in crevices. Fall in and you surface in the Overworld at End ÷ 8, often tens of thousands of blocks from home. That landing is the cost of the fall. A ridden large Void Drifter crosses it safely.</p>
<p>Tears are bottleable only in the End. Drinking a bottle returns you to spawn, a panic escape. They make the Potion of Dimensional Phase, so that potion is never a first way in. Dying in the End sends you to spawn with your items at the death spot; beds still explode.</p>`},

{ch:'potions', title:'Respawn and potions', html:`
<h3>The End Respawn Anchor</h3>
<div class="strip">${I('respawn-anchor','End Respawn Anchor')}${I('mote','Bottled Void Mote')}</div>
<p>First-origin infrastructure: found at village entrances, mineable from First structures with a diamond pickaxe, a rare offering response, uncharged in rare End structures, and craftable at a price meant to be felt. Fuel is sculk, raw XP, or Bottled Void Motes at low efficiency.</p>
<p>Die with a charged anchor as your respawn point and every carried item returns to the anchor, and all charges are spent. An uncharged anchor protects nothing. It doesn’t reset sleep timers.</p>
<h2>Potions</h2>
<p>Dimensional potions work on drinking, no portal needed. Splash and lingering versions are allowed. Arrival is always a surface: in the Nether the nearest air pocket below Y 120, in the End the nearest island within 64 blocks or a small end-stone platform.</p>
<h3>Potion of Dimensional Phase</h3>
${steps([['awkward','Awkward Potion','Water + Nether Wart'],['potion-shifting','Potion of Shifting','+ Chorus Fruit'],['potion-phase','Dimensional Phase','+ Void Tears']])}`},

{ch:'potions', title:'Potions', html:`
<p>Not sneaking shifts up a dimension at ×8; sneaking shifts down at ÷8. Up from the End or down from the Nether fizzles. Charge uses vanilla’s spare modifiers: Sugar for half (×4), Glowstone for double (×16), Amethyst for triple (×24). Players who understand the scaling fine-tune where they land.</p>
<h3>Potion of Spatial Anchoring</h3>
<p>Shifts one dimension and keeps absolute X and Z. The recipe is the First’s ecology with no text: a domain, a dragon, the void, and the First.</p>
${steps([['awkward','Awkward Potion','Water + Nether Wart'],['stabilised-chorus','Shifting (Anchored)','+ Stabilised Chorus Fruit'],['void-tears','Phase (Anchored)','+ Void Tears'],['breath','Phase (Charged)','+ Dragon’s Breath'],['potion-anchoring','Spatial Anchoring','+ First Liquid']])}
<h3>Potion of Ascent</h3>
${steps([['awkward','Awkward Potion','Water + Nether Wart'],['potion-ascent','Potion of Ascent','+ Phantom Membrane']])}
<p>Launches you to the cloud layer plus 40, with temporary phantom wings (armour stays on) and no fall damage. Drop below the clouds in a domain and grounding returns; when it ends mid-air, Slow Falling carries you down. Wyrm membrane makes it renewable, and ${I('coral-dust','Coral Dust')} extends it.</p>`},

{ch:'potions', title:'Charge and landing', html:`
${fig('charge','Where a Potion of Dimensional Phase lands you, drinking at Overworld 1,000. Pick a charge modifier.', [[4,'Sugar ×4'],[8,'Standard ×8'],[16,'Glowstone ×16'],[24,'Amethyst ×24']].map(([k,t])=>`<button type="button" data-act="ch" data-k="${k}">${t}</button>`).join(''), 'tall')}`},
{ch:'cities', title:'End Cities, loot, storage', html:`
<h2>Nothing that generates in the End opens a screen</h2>
<p>No chests, including End City chests, no brewing stands, no ender chests, no crafting tables in any generated structure. Chests become vaults; the brewing stand becomes the End Brewer; the ender chest becomes the Ender Relay. Players may place whatever they like.</p>
<h3>Two city states</h3>
${tb(['Domain End City','Decaying End City'],[
['Inside or at the edge of an active domain','In the Wastes, or what a Domain City becomes days after its dragon dies'],
['Vanilla layout, hostile shulkers','Towers truncated, bridges broken, purpur crumbling'],
['Ships with elytra','Ships crashed and stripped; damaged elytra'],
['Full loot in vaults','Damaged vaults, fragment blocks on the ground, void tears seeping up'],
['—','Shellless shulkers; First architecture growing on the purpur']])}
<p class="small">One structure set, two processors. The registry picks the state at generation, and the Destabilised timers carry a city from one to the other at runtime.</p>`},

{ch:'cities', title:'A city decays', html:`
${fig('cities','One structure, two states. Drag the slider from a living Domain End City to a Decaying End City: towers truncate, purpur crumbles, shulkers shed their shells, the ship crashes, void tears seep up and First geometry grows in.', '<label class="rg">Days since the kill <input type="range" data-act="decay" min="0" max="100" value="0"></label>', 'tall')}`},
{ch:'cities', title:'Loot and storage', html:`
<h3>Loot</h3>
<p>Diamond gear and basic materials are gone; loot shifts to enhancement: Void Enchantments, smithing templates, energy-dense materials, End materials, and sealed First Liquid and fragments.</p>
<div class="strip">${I('void-enchantment','Void Enchantment')}${I('smithing','End trim template')}${I('dragon-scale','Scale upgrade')}</div>
<p>A <b>Void Enchantment</b> is a physical item for one enchantment at one level. Right-click it on a held item and that enchantment goes one above max. Allowed where +1 means something (Sharpness, Efficiency, the Protection family, Unbreaking, Power, Looting, Fortune, Depth Strider, Piercing), never binary ones (Mending, Silk Touch, Infinity, Channeling). Each city has a one-time altar on the same path: fixed in a Domain City, random in a Decaying one.</p>
<p>Smithing: End trims ship; Dragon Scale is the proposed upgrade material (immune to levitation and breath, shorter chain drag). An “Anchored” void-safe upgrade is the fallback.</p>
<h3>Ender Relay and Ender Bundle</h3>
<p>The ${I('ender-relay','Ender Relay')} generates in the Wastes and at village edges. Crouch + right-click deposits the held stack; right-click takes back the latest. Inside an active domain every Relay shares one pool of 27 stacks; outside, it is personal. The Ender Bundle (Bundle + Echo Shard + First fragment) draws on the personal pool; deferred past the first playable.</p>`},

{ch:'structures', title:'Structures', html:`
<h2>Structures</h2>
<p>The plan adds or reworks nine structures, from the stronghold you start in to the First’s infrastructure out in the void.</p>
<p><b>Satellite (Threshold Ruins)</b> and the <b>stronghold portal room</b> are where you enter. The <b>Eyrie</b> is the dragon’s perch, with the vault under it. The <b>arrival room</b> is where a portal lands you. The <b>First Hub</b>, <b>XP Altar</b>, <b>Ender Relay</b> and <b>End Respawn Anchor</b> are First-origin pieces you can find, use, mine or build. <b>Dead First Space</b> is the half-working portal behind an Ancient City.</p>
<p class="small">Pick a structure under the model. Drag to turn it, scroll to zoom.</p>`},
{ch:'structures', title:'Structures', html:`
${pfig('struct','Nine structures in the redesigned End. Pick one to inspect it.')}`},

{ch:'biomes', title:'Biomes', html:`
<h2>The closer to a dragon, the more familiar</h2>
<p>Biomes follow distance from the domain, not noise, so the world is legible: domains are the warm zone, the Wastes are cold and sparse, the deep Wastes are strange and nearly empty. Any biome can carry the domain effect; the registry decides.</p>
${tb(['','Biome','Where','Status'],[
[BI('wastes'),'End Wastes','Everywhere between clusters; First habitat, Decaying Cities',st('Core')],
[BI('grove'),'Chorus Grove','Inside domains; stabilised near the Roost',st('Core')],
[BI('margin'),'First Margin','Domain edges; degrading wells',st('Committed')],
[BI('kelp'),'Void Kelp Forest','Deep Wastes; Drifter habitat, tendrils hang from islands',st('Committed')],
[BI('crystal'),'Crystal Shelf','Outer Wastes; crystals, low-gravity pockets',st('Deferred')],
[BI('reaches'),'Still Reaches','Outer Wastes; slow silent floating forms',st('Deferred')],
[BI('inverted'),'Inverted Shelf','Deep Wastes, rare; islands grow down from a ceiling',st('Deferred')]])}
<p class="small">Gravity biomes stay out of domains; they are the most engine-hostile item in the design and none blocks a playable build.</p>`},

{ch:'biomes', title:'Biomes by distance', html:`
${fig('biomes','Biomes laid out by distance from the Eyrie: grove inside the domain, the margin at its edge, then the Wastes, and the strange biomes deep in the void.','', 'tall')}`},

{ch:'biomes', title:'Biomes up close', html:`
<h2>Biomes up close</h2>
<p>Each biome as a small diorama, built from its signature blocks and the life in it.</p>
<ul>
<li><b>Chorus Grove</b>: inside domains. Dense chorus, low visibility, Stabilised Chorus near the Roost.</li>
<li><b>First Margin</b>: domain edges, where wells decay to void tears and the First venture in after a clearance.</li>
<li><b>End Wastes</b>: sparse islands over the void-tear ocean, with Decaying City stumps.</li>
<li><b>Void Kelp Forest</b>: deep Wastes. Tall void-tendrils hang from islands; Drifters live among them.</li>
<li><b>Crystal Shelf</b>: outer Wastes. Large crystals and low-gravity pockets. Deferred.</li>
<li><b>Still Reaches</b>: outer Wastes. Slow, silent floating forms; atmosphere, not interaction. Deferred.</li>
<li><b>Inverted Shelf</b>: deep Wastes, rare. Islands grow down from a ceiling layer. Deferred.</li>
</ul>
<p class="small">Pick a biome under the model. Drag to turn it.</p>`},
{ch:'biomes', title:'Biomes up close', html:`
${pfig('biome','Seven End biomes as dioramas. Pick one to look at it.')}`},

{ch:'ecology', title:'Ecology', html:`
<h2>Three biospheres push against each other</h2>
<div class="sph">
<div style="--c:#2fa38f"><b>Sphere 1 · The Origin</b><span>The First, who predate everything. Dimensional biology; their residue is sculk.</span></div>
<div style="--c:#7b4f8c"><b>Sphere 2 · The Corruption</b><span>Things that arrived and were warped, or grew from the void. Endermen are corrupted First.</span></div>
<div style="--c:#c9418f"><b>Sphere 3 · The Dragon Domain</b><span>Dragons stabilised reality and an ecology grew for it. It fails without them.</span></div>
</div>
<p>Sphere 1 retreats from Sphere 3, Sphere 2 lives in both. When a domain clears, Sphere 3 collapses, Sphere 2 fills in, and over days Sphere 1 approaches the old boundary.</p>
<h3>The ethereal rule</h3>
<p>No ambient End creature persists. Density is computed from the registry at spawn time (domain age, state, distance to the dragon’s routes); creatures fade in when observed and out when not, and nothing is saved. That sidesteps the loaded-chunk problem and suits the tone. Leashed Grazers, tamed Drifters, Brewers and the First are the exceptions.</p>
<h3>Vanilla synergies</h3>
<p>Frogs eat small Drifters for a Void Froglight; Chorus Fruit on a Stick steers a ridden Drifter; Brewers lead-link like llamas; tamed cats suppress Wyrm-shadows; an Echo Shard near a Warden causes a moment’s hesitation.</p>`},

{ch:'ecology', title:'Three biospheres', html:`
${fig('spheres','The three biospheres side by side: the First at their well; Endermen, Crawlers, Endermites and a Drifter in the void below; and the domain’s Grazers, Wyrm, coral and breath.','', 'tall')}`},
{ch:'bestiary', title:'Bestiary', html:`
${fig('beast','The bestiary’s models. Pick a creature to turn it over.', `<span class="pick" id="pick"></span>`, 'tall')}`},

{ch:'bestiary', title:'Sphere 1 · The Origin', html:`
<h3>Sphere 1 · The Origin</h3>
${ent('first','The First','Creature · Passive','Core','Wastes only, 2–5 around a Void Well. Limbs stretch toward a destination before the body follows. They repair degraded portals placed nearby, leave End Sculk where they walk, colonise a cleared domain over days, and hunt only their own converted kin.','Sculk Catalyst, rarely. Killing one yields almost nothing and the village becomes less.')}
${ent('mote','Void Mote','Creature · Passive','Deferred','Tiny drifting lights near villages, wells and Tears. Bottle one: release it near the First for goodwill, shake it to point at First Liquid, burn it in a Respawn Anchor, or release it by a Hollow to steady it.','Nothing.')}
${ent('hollow','The Hollow','Creature · Passive','Deferred','A First that lost its well, drifting one way and coming apart. Steady it with Motes and lead it to a well to restore it, or witness it fade.','An Echo Shard, only from natural decay.')}
${ent('brewer','End Brewer','First-domesticated · Passive','Deferred','A living brewing stand. Feed it one ingredient and it brews without the awkward base; take a sticky clump by hand or bottle it for longer duration. Leashable, lead-links like llamas.','Brewer Residue.')}`},

{ch:'bestiary', title:'Sphere 2 · The Corruption', html:`
<h3>Sphere 2 · The Corruption</h3>
${ent('drifter','Void Drifter','Creature · Passive','Core','The End’s fish, drifting through void tears. The large one carries a player through the void without Overworld transport, steered with Chorus Fruit on a Stick. Catch small ones in a bucket. Build it first.','Void Shard; a frog that eats a small one gives a Void Froglight.')}
${ent('crawler','Chorus Crawler','Creature · Passive','Deferred','Colonies that phase between chorus stalks. Tamed, it fetches dropped items; fed a pearl, it plants itself and grows a chorus tree with an amethyst core.','Chorus Fruit, Flower, a pearl.')}
${ent('peeled','The Peeled','Enderman variant · Conditional','Deferred','An Enderman alone in the deep Wastes, unwinding toward First. Leashed to a well, it steps in and supercharges it.','High XP, Echo Shard chance, Sculk Sensor.')}
${ent('aberrant','Aberrant Enderman','Enderman variant · Hostile','Committed','A First caught in a resummoned domain. Other First mourn it, then hunt it.','Standard Enderman drops.')}
${ent('endermite','Endermite','Vanilla, changed · Hostile','Core','Feeds on travel residue. Crowds at degrading portals, chases thrown pearls.','Eye of Ender at 2–5%, scaling with Looting.')}`},

{ch:'bestiary', title:'Sphere 3 · The Dragon Domain', html:`
<h3>Sphere 3 · The Dragon Domain</h3>
${ent('grazer','Breath Grazer','Creature · Passive','Core','Slow, mouth always open, filtering breath. A herd exhales more than it takes in: the clearest argument for leaving a dragon alive. Breed with breath, leash it, bottle concentrated breath from it.','Concentrated breath, worth several bottles.')}
${ent('wyrm','Wyrm','Creature · Conditional','Core','Wingless lesser draconics drifting at mid-height. Too close and they puff breath and reposition. They shed scales that become Phantom Membrane.','Phantom Membrane on kill, which ends the renewable source.')}
${ent('shadow','Wyrm-shadow Phantom','Phantom variant · Hostile','Committed','Shadows cast by Wyrms; no insomnia needed. Weaker swoops. Tamed cats keep them away.','Phantom Membrane, reduced.')}
${ent('shellless','Shellless Shulker','Shulker variant · Hostile','Committed','What a shulker becomes when space stops being reliable. Faster, no levitation bullet; cracked shells litter Decaying Cities.','Cracked Shulker Shell; two make a whole one.')}
${ent('dragon','Ender Dragon, per cluster','Vanilla, changed · Boss','Core','One per Eyrie. Patrols and perches, thickens breath, replants posts, roars at elytra. Its death clears the domain and lights every link.','Heart, Head, Wings, 4–8 Scales, the Eyrie Vault.')}`},

{ch:'bestiary', title:'Overworld and placed features', html:`
<h3>Overworld</h3>
${ent('keeper','Threshold Keeper','Construct · Hostile','Proposed','The satellite miniboss: end stone and chains, one Eye for a head. Predictable and beatable in diamond gear; a thrown Eye staggers it. Sinks into the floor when beaten.','Trial Key, Eye of Ender.')}
<h3>Placed features</h3>
${ent('post','Chain Post','Placed feature','Core','Drags fall-flying players down below the clouds. Breakable; the dragon puts it back.','Nothing, or a chain-link block (open).')}
${ent('tear','Dimensional Tear','Placed feature','Committed','A vertical slash with something faint behind it. Walking through skips your coordinates briefly. One within ~2,000 blocks means a village.','None.')}
${ent('wellheart','Well Heart','Placed feature · Conditional','Committed','Refills the Void Well over a day. Unmineable; retaliates when struck (response open).','None.')}
${ent('coral','Domain Coral and Stabilised Chorus','Flora','Committed','Coral glows with domain health and bleaches on clearance; its dust extends Ascent. Stabilised Chorus grows only in domains; its fruit teleports you with intent.','Living Coral, Coral Dust, Stabilised Chorus Fruit.')}`},

{ch:'bestiary', title:'How they behave', html:`
<h2>How they behave</h2>
<p>Each creature is built around a behaviour a player can see and use.</p>
<ul>
<li><b>Breath Grazers</b> filter the breath clouds; a bottle takes concentrated breath and a lead keeps a farm.</li>
<li><b>Wyrms</b> shed scales that land as Phantom Membrane. Their shadows stay away from a tamed cat.</li>
<li>A <b>Hollow</b> can be saved: Void Motes slow it, a Void Well restores it.</li>
<li>Feed a <b>Chorus Crawler</b> a pearl and it plants itself as a chorus tree with an amethyst core.</li>
<li><b>Endermites</b> crowd a degrading portal, and sometimes drop an Eye.</li>
<li>The <b>End Brewer</b> brews from one ingredient, with no screen.</li>
<li>Resummon over settled First and one turns <b>Aberrant</b>. They mourn it, then hunt it.</li>
<li>Lead <b>the Peeled</b> into a Void Well and it supercharges.</li>
</ul>
<p class="small">Pick one under the film to watch it.</p>`},
{ch:'bestiary', title:'How they behave', html:`
${pfilm('beh','Eight creature behaviours, each a short film. Pick one; drag to turn the camera.')}`},

{ch:'models', title:'Creature models', html:`
<h2>Creature models</h2>
<p>Every new creature now has a finished model, texture and set of animations, made in Blockbench for GeckoLib. The pages that follow load the mod’s own files, so what you see here is what the game will draw.</p>
<p>Drag a model to turn it and scroll to zoom. The buttons under each one play its animations: everything the creature does in the design, from idling and walking to feeding, brewing, fading and dying.</p>
<h3>In this chapter</h3>
<ul class="pr">
<li><b>Sphere 1 · Origin:</b> the First, Void Mote, the Hollow, End Brewer.</li>
<li><b>Sphere 2 · Corruption:</b> Void Drifter, the Peeled.</li>
<li><b>Sphere 3 · Dragon Domain:</b> Breath Grazer, Wyrm, Wyrm-shadow, Shellless Shulker, the Cluster Dragon.</li>
<li><b>Overworld:</b> the Threshold Keeper.</li>
</ul>
<p class="small">The Aberrant Enderman stays an Enderman with a new skin, and Endermites keep their vanilla model, as the bestiary says. The Threshold Keeper and Breath Grazer are already in the mod; the rest are waiting to be wired in.</p>`},
mobPage('the-first', 'The First', 'Sphere 1 · Origin', 'Limbs reach toward where it is going before the body follows. Watch <i>stretch walk</i>, <i>mourn</i>, the <i>offering</i> at a well, and <i>phase out</i> and back.', 'https://claude.ai/artifact/A2djQbxrTYnoGmPQ3CkMQH'),
mobPage('void-mote', 'Void Mote', 'Sphere 1 · Origin', 'A bright core in a small turning lattice, with three sparks circling it. It goes into a bottle, comes back out, and fades if left alone.', 'https://claude.ai/artifact/RQYvwU3jh6SgWMMLR9be7m'),
mobPage('hollow', 'The Hollow', 'Sphere 1 · Origin', 'A First that lost its well, coming apart as it drifts. Motes <i>steady</i> it, a well can <i>restore</i> it, or it will <i>fade away</i>.', 'https://claude.ai/artifact/QPD2fWgd1PwMC4AoDypPWQ'),
mobPage('end-brewer', 'End Brewer', 'Sphere 1 · Origin', 'A living brewing stand. Feed it, watch it brew, then take the sticky clump. The potion is painted near-white so the game tints it the brew’s colour.', 'https://claude.ai/artifact/YHN5sJMKyxAHxF2F7KyTsS'),
mobPage('void-drifter', 'Void Drifter', 'Sphere 2 · Corruption', 'A glass-bodied fish: a dark core and pink star flecks show through the shell, with rippling side membranes and a ring of eyes under the jaw. The large one can be <i>ridden</i>, and it <i>boost</i>s when steered.', 'https://claude.ai/artifact/MZKuWqYt2EFK884Mi9nYuk'),
mobPage('peeled', 'The Peeled', 'Sphere 2 · Corruption', 'An Enderman unwinding toward First. It <i>stretch</i>es and glimpses sideways, follows a lead, and steps into a Void Well to supercharge it (<i>step in</i>).', 'https://claude.ai/artifact/2ZfWdQUwKhbJJpXApTVj4o'),
mobPage('breath-grazer', 'Breath Grazer', 'Sphere 3 · Dragon Domain', 'Slow and open-mouthed, filtering the dragon’s breath. Fourteen animations, from <i>feed</i> and <i>rest drift</i> to the <i>pop</i> when a bottle takes its breath.', 'https://claude.ai/artifact/QCoJtLW8s2SZqQ9rMfYn6e'),
mobPage('wyrm', 'Wyrm', 'Sphere 3 · Dragon Domain', 'A long wingless dragon with soft horns, cheek frills and a breath pouch in its throat. It puffs a <i>burst</i> of breath and can <i>shed</i> a back scale that floats away as Phantom Membrane.', 'https://claude.ai/artifact/XiPJsAUrGvKd6z3bZwMFzT'),
mobPage('wyrm-shadow', 'Wyrm-shadow', 'Sphere 3 · Dragon Domain', 'The shadow a Wyrm casts, hunting on its own. It glides, circles and swoops, and recoils from a tamed cat.', 'https://claude.ai/artifact/13nQbynAxWtcSRbZfAXh3U'),
mobPage('shellless-shulker', 'Shellless Shulker', 'Sphere 3 · Dragon Domain', 'A shulker that left its shell. The old lid opens as a biting mouth, and it can walk, leap and squeeze out of a cracked shell.', 'https://claude.ai/artifact/QixHV5agUnTQyU5LisLjs4'),
mobPage('cluster-dragon', 'Cluster Dragon', 'Sphere 3 · Dragon Domain', 'The dragon of each Eyrie: void-black scales, purpur plates down the spine, shingle wings that fold like a cloak when it perches, and a glowing heart behind breastplates that open when a crystal heals it.', 'https://claude.ai/artifact/XcaLgsduCY9a2x27HoLVtz'),
mobPage('threshold-keeper', 'Threshold Keeper', 'Overworld · Threshold Ruins', 'The satellite miniboss: end stone and chains, one Eye for a head. It pulls its chains, sweeps, goes <i>vulnerable</i> when a thrown Eye staggers it, and sinks into the floor when beaten.', 'https://claude.ai/artifact/PdjibmkEw2kAo4TAcrGyiw'),

{ch:'lore', title:'Lore', html:`
<h2>The story is never told; it is accumulated</h2>
<p>Three eras, three architectures. First geometry is phased and impossible, purpur is heavy and stable, dragon-era things are organic. The eras must never blur.</p>
<h3>First, the Origin</h3>
<p>The First lived at wells of their own liquid where space was unreliable, and were fine with it. They grew sculk the way we leave footprints.</p>
<h3>Then the dragons</h3>
<p>Dragons stabilised reality wherever they roosted. For the First it was a slow catastrophe: wells decayed to void tears and they began to lose their shape. Before they finished, they built. The purpur cities are their last work, heavier than their old geometry because they were building in stable space for the first time; the ships carried them between islands under a sky suddenly full of dragons. Then they lost themselves. Endermen are what they became.</p>
<h3>The escape</h3>
<p>Some First reached the Deep Dark and built the Ancient Cities, each with a portal home at its center. It half-worked: the portals reach only Dead First Space. The Ancient Cities are tombs of an attempt; the Warden is residue given shape.</p>
<h3>The builders</h3>
<p>Overworld people found Eyes of Ender, mapped a cluster and left survey stations with a chart and a dragon on the vault door, because they knew what was there. The strongholds are theirs, and the Threshold Keepers are their guards.</p>`},

{ch:'lore', title:'Three architectures', html:`
${fig('eras','Players read architecture before anything else, so the eras never blur: First geometry phased and impossible, purpur heavy and stable, dragon-era things organic.','', 'tall')}`},
{ch:'lore', title:'What vanilla now means', html:`
${tb(['Vanilla','Reading'],[
['Enderman sounds are reversed speech','The old language, degraded; the First speak the original'],
['Endermen hate water, teleport, carry blocks','Phase collapse, void nature, a building instinct that outlived the builder'],
['Ancient City frame, Echo Shards, Recovery Compass','The failed portal home; what a fading First leaves; a First artifact that finds what is lost'],
['Sculk spreads on death; the Warden','First residue; residue given shape'],
['Phantoms, insomnia, cats','Wyrm shadows bleeding through a thinned boundary; cats sense presences'],
['Phantom Membrane repairs elytra','End material repairing End material'],
['Chorus fruit teleports','Dimensional permeability; stabilised in a domain it teleports with intent'],
['Piglins zombify','The First convert inside a resummoned domain'],
['Dragon egg, End crystals','Trophy and compass; crystals heal the dragon and temper what lies beneath them'],
['End gateways','Replaced by the Eyrie’s links'],
['The End Poem','Plays on your first passage through an Eyrie link after a kill']])}`},

{ch:'naming', title:'Naming', html:`
<h2>Names</h2>
<p>Keep “The First” for the race and name their things after what they are; “First” as a modifier reads badly in compounds.</p>
${tb(['Thing','Working','Recommended'],[
['Dragon fight island','Dragon Roost','The Eyrie (adopted)'],
['Inner zone around the perch','—','The Roost'],
['Player-built portals','Phase Links','Tether (Anchor / Tether / Severed)'],
['Satellite structures','Rift Outposts','Threshold Ruins'],
['Cluster map','Dragon Roost Map','Cluster Chart (adopted)'],
['First transit dimension','First Space','The Lattice (adopted)'],
['First transit structure','First Hub','Lattice Gate (open)'],
['Isolated dead pocket','Dead First Space','Dead Lattice (open)'],
['Floating-forms biome','Balloon Fields','Still Reaches'],
['Grounding object','—','Chain Post (open)']])}
<p class="small">Void Tears, Draconic Compass and the three potions keep their names.</p>`},

{ch:'naming', title:'Compatibility', html:`
<h2>Compatibility</h2>
${tb(['Mod','Interaction'],[
['End Remastered','Its loop is hunting custom eyes to fill a frame. Check whether vanilla eyes fill frames under its config; drop it or embrace it. Open'],
['JADE','Shows the pickaxe requirement on portals and the Brewer’s potion'],
['Quark','Paranoia complements the Wastes; check Ender Watcher before Enderman changes; Quark frogs are the Froglight source'],
['Quark Oddities','Totem of Holding fine now the Tether is a normal item; altars go one above Matrix Enchanting’s ceiling'],
['Aileron','Chain Post range tuned against its flight ceiling'],
['Scout','The sky and the Drifting Eye are distinct enough to coexist'],
['Supplementaries','Signposts label portal destinations; jars may hold First Liquid'],
['Death and inventory mods','No rules needed; recall handles loss'],
['Creature, biome, tech mods','Biome mods join the registry by tag; check overlap with the First and Drifters'],
['Mods adding elytra','Loot-table check']])}`},

{ch:'build', title:'Build order', html:`
<h2>Playable with no dragon by M2</h2>
<p>Seven milestones, each testable alone, ordered so nothing waits on an unbuilt system and the riskiest engineering, the per-cluster dragon fight, lands as early as it can. Target: NeoForge 1.21.1. Admin commands and a config for every number are part of M0, because a 32,000-block dimension can’t be tested by walking.</p>
<ol class="ms">
<li style="--n:5"><b>M0 Foundation</b><span>Lattice + registry, coordinate scaling, void tears, Dimensional Phase, positional frames</span></li>
<li style="--n:5"><b>M1 Clusters and entry</b><span>Cluster placement, satellite + Keeper + vault, End worldgen at 8×, arrival room, Chart</span></li>
<li style="--n:6"><b>M2 Portals</b><span>Block, pair registry, recall; pearls; tuning; degradation + altar; keyed satellite links; the sky</span></li>
<li style="--n:9"><b>M3 Dragons and domains</b><span>Per-cluster fight, clouds and Chain Posts, the Roost, kill rewards, Destabilised, resummon, compass, Ascent, Endermen</span></li>
<li style="--n:3"><b>M4 Cities and loot</b><span>Two city states, Void Enchantments and altars, Ender Relay</span></li>
<li style="--n:7"><b>M5 The First</b><span>Hub + Lattice, Drifting Eye, the First, villages and wells, Spatial Anchoring, Respawn Anchor, dead pockets</span></li>
<li style="--n:2"><b>M6 Ecology and biomes</b><span>Distance biomes and core creatures (Drifter first); then deferred creatures, a gravity biome, sound and balance</span></li>
</ol>
<p class="small">Bar length is the number of build steps in each milestone (37 in all).</p>`},

{ch:'open', title:'Open questions', html:`
<h2>Still open</h2>
<ul class="oq">
<li>Cluster spacing: 4,000 or 6,000 Overworld blocks? <i>Recommended 6,000.</i></li>
<li>Enderman stare threshold and head pacification everywhere? <i>Recommended yes.</i></li>
<li>Portal recipe and whether it ships enabled. <i>Two Lodestones + End-only ingredient, behind config.</i></li>
<li>Recall while another online player holds the Tether. <i>Allowed privately, config for public.</i></li>
<li>End Remastered: do vanilla eyes fill frames?</li>
<li>Well Heart retaliation: summon the village, a shriek, or damage?</li>
<li>Offering response table and how much is random.</li>
<li>Dragonwing Elytra numbers (candidate 4× burn in a domain).</li>
<li>Dragon Scale upgrade property, or the “Anchored” fallback.</li>
<li>Eyrie Vault loot; always a loose portal pair?</li>
<li>Destabilised timers and city decay rate.</li>
<li>Spatial Anchoring extended tier: drop, or preserve Y?</li>
<li>Dead pocket contents; Ancient City frame placement.</li>
<li>Void Shard to Prismarine, or drop it.</li>
<li>End Respawn Anchor recipe.</li>
<li>Large chorus trees: worldgen or player-made.</li>
<li>Gravity biome implementation.</li>
<li>Sound pass, and the Lattice’s silence.</li>
<li>Names: Tether or Rift Gate; Lattice Gate or First Hub; Still Reaches.</li>
</ul>
<p class="small">Also open until accepted: everything marked Proposed.</p>`},

{ch:'open', cls:'back', title:'Settled', html:`
<h2>Settled, not reopened</h2>
<ul class="pr">
<li>The 8× scale.</li><li>A key lights one link; the kill lights all.</li><li>The Homing Tether.</li><li>Grounding from Chain Posts.</li><li>The domain registry over biome tags.</li><li>The Heart as resummon key, not consumed.</li><li>The egg as trophy and compass.</li><li>Lattice travel without moving the player.</li><li>First Hubs destroyable.</li><li>Offerings into the well, never from the inventory.</li><li>No GUIs, End City chests included.</li><li>Splash and lingering dimensional potions.</li><li>The void-tear ocean everywhere.</li><li>The ethereal ecology rule.</li>
</ul>
<div class="strip end">${I('dragon-heart')}${I('portal')}${I('drifting-eye')}${I('first-liquid')}</div>
<p class="small">Source: the consolidated design v2, the Bestiary and the decision log in the end-dimension-overhaul repository. Pages condense the plan; the repository has the full text.</p>`}
];

const chapters = [
['contents','Contents'],['philosophy','Design philosophy'],['first-session','A first session'],['scale','Scale and geometry'],['strongholds','Stronghold clusters and entry'],['travel','Getting around'],['domains','Dragon domains'],['dragon','The dragon'],['portals','The portal network'],['first','The First and the Lattice'],['void','The void, death and respawn'],['potions','Potions'],['cities','End Cities, loot, storage'],['structures','Structures'],['biomes','Biomes'],['ecology','Ecology'],['bestiary','Bestiary'],['models','Creature models'],['lore','Lore'],['naming','Naming and compatibility'],['build','Build order'],['open','Open questions']];
window.BOOK = {pages, chapters};
}
