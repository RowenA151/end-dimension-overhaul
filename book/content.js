// Book content: the End Dimension Overhaul design set as pages, matched to the mod as built (main c45f512, PR 170, 2026-12-16).
{
const I = window.ICON, BI = window.BIOME;
const tb = (h, rows, c='') => `<div class="tw"><table class="${c}"><thead><tr>${h.map(x=>`<th>${x}</th>`).join('')}</tr></thead><tbody>${rows.map(r=>`<tr>${r.map(x=>`<td>${x}</td>`).join('')}</tr>`).join('')}</tbody></table></div>`;
const st = s => `<b class="st s-${s.toLowerCase().split(' ').pop()}">${s}</b>`;
const fig = (scene, cap, ctl='', tall='') => `<figure class="f3 ${tall}"><div class="v3d${tall==='hero'?' nolab':''}" data-scene="${scene}"><canvas></canvas><div class="lb"></div><span class="hint">Drag to turn · scroll to zoom</span></div>${ctl?`<div class="ctl">${ctl}</div>`:''}<figcaption>${cap}</figcaption></figure>`;
const pfilm = (scene, cap) => `<figure class="f3 tall"><div class="v3d" data-scene="${scene}"><canvas></canvas><div class="lb"></div></div><div class="ctl vc"><button type="button" data-act="play">Pause</button><input type="range" class="seek" min="0" max="1000" value="0" aria-label="Seek"><span class="tc">0:00</span></div><div class="ctl"><span class="pick"></span></div><figcaption>${cap}</figcaption></figure>`;
const pfig = (scene, cap) => `<figure class="f3 tall"><div class="v3d" data-scene="${scene}"><canvas></canvas><div class="lb"></div><span class="hint">Drag to turn · scroll to zoom</span></div><div class="ctl"><span class="pick"></span></div><figcaption>${cap}</figcaption></figure>`;
const mfig = (id, cap) => `<figure class="f3 tall mob"><div class="v3d" data-scene="mob:${id}"><canvas></canvas><div class="lb"></div><span class="hint">Drag to turn · scroll to zoom</span></div><div class="ctl"><span class="pick" aria-label="Animations"></span></div><figcaption>${cap}</figcaption></figure>`;
const MOBS = window.MOBS || {};
const mobPage = (id, name, where, body, url) => { const m = MOBS[id.split('@')[0]] || {anims:[], cubes:0}; return {ch:'models', title:name, html:`
${mfig(id, `<span class="small">${where}</span><br>${body} <span class="small">${m.cubes} cubes, ${m.anims.length} animations.${url ? ` <a href="${url}" target="_blank" rel="noopener">Open the full viewer</a>.` : ''}</span>`)}`}; };
const film = (scene, cap) => `<figure class="f3 tall"><div class="v3d" data-scene="${scene}"><canvas></canvas><div class="lb"></div></div><div class="ctl vc"><button type="button" data-act="play">Pause</button><input type="range" class="seek" min="0" max="1000" value="0" aria-label="Seek"><span class="tc">0:00</span></div><figcaption>${cap}</figcaption></figure>`;
const lbars = rows => { const mx = Math.log10(Math.max(...rows.map(r=>r[1]))*1.2); return `<div class="bars">${rows.map(r=>`<div class="br${r[3]?' hi':''}"><span class="bl">${r[0]}</span><span class="bt"><i style="width:${Math.max(2,Math.log10(r[1]*10)/ (mx+1)*100)}%"></i></span><span class="bv">${r[2]}</span></div>`).join('')}</div>`; };
const btn = (act, t) => `<button type="button" data-act="${act}">${t}</button>`;
const th = n => `<canvas class="th" data-thumb="${n}" width="128" height="128"></canvas>`;
const ent = (t, name, kind, s, body, drops) => `<div class="ent">${th(t)}<div><h4>${name} ${st(s)}</h4><p class="k">${kind}</p><p>${body}</p>${drops?`<p class="dr"><b>Drops.</b> ${drops}</p>`:''}</div></div>`;
const bars = rows => { const m = Math.max(...rows.map(r=>r[1])); return `<div class="bars">${rows.map(r=>`<div class="br"><span class="bl">${r[0]}</span><span class="bt"><i style="width:${Math.max(1.2,r[1]/m*100)}%"></i></span><span class="bv">${r[2]}</span></div>`).join('')}</div>`; };
const blk = (icon, name, s, body) => `<div class="blk">${I(icon)}<div><h4>${name} ${st(s)}</h4><p>${body}</p></div></div>`;
const web = rows => `<div class="web">${rows.map(([a,v,b,n]) => `<span>${a}</span><i>${v} →</i><span class="${n?'new':''}">${b}</span>`).join('')}</div>`;
const legend = `<div class="legend">${['Built','In progress','Planned','Proposed','Later','Dropped'].map(x=>st(x)).join('')}<span>Built: in the mod on main. In progress: an open pull request. Planned: approved, not built yet. Proposed: designed, not approved to build. Later: wanted, after the current work. Dropped: cut.</span></div>`;
const tip = (name, lines) => `<span class="tip"><span class="n">${name}</span>${lines.map(l=>`<br><span class="${l[0]}">${l.slice(1)}</span>`).join('')}</span>`;
const shots = (rows, one) => `<div class="shots${one?' one':''}">${rows.map(([f,c])=>`<figure><img src="shots/${f}.jpg" alt="${c.replace(/<[^>]+>/g,'')}" loading="lazy"><figcaption>${c}</figcaption></figure>`).join('')}</div>`;
const steps = rows => `<ol class="brew">${rows.map(r=>`<li>${I(r[0])}<span><b>${r[1]}</b><small>${r[2]}</small></span></li>`).join('')}</ol>`;

const pages = [
{ch:'cover', cls:'cover', html:`
<div class="cv">
 <p class="cvk">A design for Minecraft Java Edition · NeoForge 1.21.1</p>
 <h1>End Dimension Overhaul</h1>
 ${fig('domain','The Eyrie under its storm, ringed by satellite islands inside the dragon’s domain.','', 'hero')}
 <p class="cvb">The design and the mod as built · first written Oct 1, 2026, brought up to PR 170 on Dec 16, 2026 · Rowen</p>
</div>`},

{ch:'contents', title:'Contents', html:`
<h2>Contents</h2>
<p class="lede">The End Dimension Overhaul as it plays today, with 3D models you can turn, short films of how travel works, the mod’s own creature models, and drawings of the items, potions and biomes it adds. Turn pages with the corner tabs, arrow keys or a swipe.</p>
<p class="small">Almost everything is built. Where a status is shown, it is as of the evening of Dec 16, 2026 (main through PR 170):</p>${legend}
<ol class="toc" id="toc"></ol>`},

{ch:'state', title:'Where it stands', html:`
<h2>The whole plan is in the mod</h2>
<p class="lede">As of the evening of Dec 16, 2026, every milestone of the plan, both playtests’ fixes, and the whole ecosystem doc are built and merged on main: 170 pull requests. This book describes the mod as it plays.</p>
${tb(['Area','What is in','Status'],[
['<b>Getting in and around</b>','Stronghold clusters, Threshold Ruins and the Keeper, the End at 8×, paired End frames, Rift Gates in their shrines, the void-tear ocean, dimensional potions, the Lattice, the Lith, the Vaulter, Lift Pads, the Tether Lead and Chorus Saddle',st('Built')],
['<b>Dragons and domains</b>','One Eyrie Dragon per cluster that rests on its perch until provoked; the Eyrie Spire and the scorched nest; breath clouds, Chain Posts, the Roost, the dome, domain weather, kill rewards, Destabilised, resummoning',st('Built')],
['<b>Cities and loot</b>','Domain and Decaying Cities, five distinct vaults, Void Enchantments, the rare Void books (Voidstep, Starsight, Voidbane), Overcharge with its shimmer, Golden Chorus Fruit, caged Brewers, Relays',st('Built')],
['<b>The First</b>','Villages around every Lattice Gate, six roles each with its own look, the Void Well, a Sculk Catalyst fed by the well, shriekers that call the Wellkeeper, Mender, Gatherer and Wayfinder, Seeped Sculk',st('Built')],
['<b>The living End</b>','Five biomes, End caves, Grove soils and Void Slate, three chorus types, pith trees, Driftvine, Breath Moss, Breath Gel, Breathblooms that condense XP, coral fans, tear pools, gravity fields',st('Built')],
['<b>Creatures</b>','Twenty creature models, the Vaulter and Puffwisp new this round; all but the Wyrm-shadow have idle variations and active states',st('Built')],
['<b>Polish and compat</b>','Sounds for everything, zone ambience and weather sounds, advancements, Jade, JEI, REI, EMI, a creative tab, Spyglass Improvements, Aileron, Curios and Accessories, Farmer’s Delight, Create, Quark, ETF',st('Built')]])}
<h3>Not built</h3>
${tb(['What','Status'],[
['Heal-spill XP: each crystal heal spills XP at the pillar (accepted, never built)',st('Planned')],
['Overcharging a mob (left open in the ecosystem doc)',st('Planned')],
['The maybes, reworked: Pinstone, the Custodian, the Onlooker, a Peeled returning as a First, the Elder Wyrm (design only)',st('Proposed')],
['The tabled integrations (Spelunkery, Field Guide, Dungeons and Taverns), dragon variants, three more domain biomes, Guarded Vaults in Dead Lattice rooms and caves, the Inverted Shelf, First-sight, Dragonscale gear',st('Later')]])}
<p class="small">Worlds made before Dec 16 keep their old Eyrie, ground and pillar ring: play the new build in a fresh End.</p>`},
{ch:'state', title:'The first playtest in 3D', html:`
${pfig('changes','What Rowen’s first playtest changed, in 3D. Pick one: the reworked Eyrie, where cities may stand, the Drifter rework, and leaving the Lattice. The Eyrie’s full-size portal shown here was replaced on Dec 16 by the Spire’s 3×3 portal.')}`},
{ch:'state', title:'What Dec 16 added', html:`
<h2>The ecosystem build, Dec 16</h2>
<p>Overnight and through the day on Dec 16 the mod took in the whole “End Ecosystem: Adjustments and Additions” doc, the animation overhaul and a sweep of everything else, one pull request per ticket, each reviewed by a separate agent before it merged.</p>
${tb(['PR','What it added'],[
['146–148','Effect icons, Draconic Compass art, one creative tab, five vaults that look different; the Lith carries what stands on it; End frames pair up and land you on the frame; no dragon exit portal; a 3×3 Eyrie portal'],
['149, 151','Every sky light gets a seeded name you can change with a Name Tag; stars over the void tears, softer fog, a slow soft storm'],
['150, 152, 153','Chorus Loam, Void Slate, Scorched End Stone, Breath Moss; the Lift Pad and End Rod light columns; 3D flora, the Chain Post’s flickering chains, Rift Gates floating in shrines, Breathbloom XP'],
['154, 156','Three chorus types, pith trees in two shapes, Driftvine, the litter palette; Breath Gel, the Floating potion, Grazer Flank, Wyrm Scale, new dyes, paper'],
['155, 158, 159, 160','Grazers swoop to graze and come in three colours; Wyrms rest in hollows and warn before they bite; the Tear Frog remodel; Crawlers chew and weave; the Vaulter; new animations for every creature; wild Brewers in the Grove'],
['157','The Eyrie Spire, the scorched nest, the Enhanced Grove, and a dragon that rests until provoked'],
['161–166','Overcharge shimmer and Golden Chorus Fruit; Chorus Saddle, Tether Lead and a Brewer’s Cage you carry; domain weather; Voidstep, Starsight and Voidbane; sounds and sculk; the Puffwisp'],
['167–170','Every smoke seed passing, a coverage sweep, end-to-end system checks and a visual pass in game'],
['188–212','A visual polish pass: amber Crusted End Stone, five vaults with their own faces and shapes, four uses for End Rods, a round Wyrm curl, the storm seen from outside, a woven Chorus Hive']])}`},
{ch:'state', title:'Dec 16 in game', html:`
<h2>Seen in game</h2>
${shots([['ground-blocks','The new ground: Chorus Loam, Pebbled Loam, Crusted End Stone and Breath Moss, with Void Slate sets in front'],['pith-trees','Pith trees, great and fork, in all three chorus types'],['gel-lift-cage','A caged Brewer, a Mote Light, a lit Lift Pad and a Breath Gel Block'],['vaults-scale-piles','Scale Piles, the five vaults and a Wyrm egg'],['tear-frogs','The remodelled Tear Frogs in their three colours'],['grazer-variants','Breath Grazers: violet, lavender and rose-gold']])}
<p class="small">Screenshots from the client tour on seed 20261214, End light, no shaders.</p>`},

{ch:'philosophy', title:'Design philosophy', html:`
<h2>The End is a place to live, not a dungeon</h2>
<p>The End is a dimension to inhabit, navigate and reshape, and it is the game’s long-range travel layer: a way to cross the world that is neither an elytra nor a modded waystone. Dragons are environmental features with consequences, portals are player-owned infrastructure, and the scale is deliberate. It should feel vast, lonely and geometrically coherent, and accumulate a story rather than tell one.</p>
<ul class="pr">
<li><b>Choice over gates.</b> Nothing is locked behind a mandatory kill. Killing a dragon is rewarded, and so is leaving it alive.</li>
<li><b>Infrastructure as gameplay.</b> Portals are physical objects players find, own, move, break and repair.</li>
<li><b>Two parallel networks.</b> Player-built portals for local and regional travel; the First’s ancient Lattice for macro travel. Neither gates the other.</li>
<li><b>Navigation as a skill.</b> Read the sky, the clouds, where the void gathers, which way a Mote drifts.</li>
<li><b>No GUIs in the End.</b> Nothing that generates there opens a screen. Interaction is item, mob or structure, and every item says what it does in a one-line tooltip. The one exception, Rowen’s call: the Relay panel beside the ender chest.</li>
<li><b>Vanilla plus.</b> Built on crystals, vaults, leads, buckets, striders, piglin conversion, scutes.</li>
<li><b>Readable consequences.</b> Coral bleaches, creatures shiver, chains crumble, the sky fills in.</li>
<li><b>Ethereal ecology.</b> Ambient life is computed from the world’s state, appears when observed and is never saved. Only what players keep persists.</li>
</ul>`},

{ch:'first-session', title:'A first session', html:`
<h2>A first session</h2>
<p>The End becomes a dimension eight times the Overworld’s scale, organised into clusters: a dragon’s island, the Eyrie, ringed by satellite islands inside the dragon’s domain, with vast Wastes between. Rift Gates you carry link it together; the First’s ancient Lattice crosses hundreds of thousands of blocks in seconds.</p>
<p class="story">You follow Eyes of Ender and they lead you not to a stronghold but to something smaller a few hundred blocks short of one: a trial-chamber-style ruin with an End aesthetic. The construct in its last room drops a key. Behind the dragon-motif door the vault ejects a map, a 32:1 rendering of an island cluster with a dragon on the central island, and the 2×2 frame in the next room already has two Eyes in it. You add two more.</p>
<div class="strip">${I('eye','Eye of Ender')}${I('trial-key','Trial Key')}${I('chart','Cluster Chart')}</div>
<p class="story">You arrive in a quiet room on a satellite island. Breath clouds drift at mid-height and the horizon shimmers like the inside of a dome. You put the key to the dark chained frame in the corner; it lights, and its partner lights somewhere you can’t see.</p>`},

{ch:'first-session', title:'A first session', html:`
<p class="story">You step out of the 3×3 portal in the Spire’s forecourt. The dragon lies curled on its perch on the scorched hill and lets you be, as long as you keep off its dais. Lightning walks across the pillars. Everything around the perch is alive: slow creatures grazing the clouds with their mouths open, serpents in the breath, glowing growth on every surface. You have no elytra, but you learn fast what the posts with chains do to anyone who tries.</p>
<p class="story">You come back with friends, and one night you kill it. The storm collapses into a fog you can bottle. Every frame on the island snaps its chains and lights in sequence. The Eyrie Vault, high in the Spire’s floating pod, opens for each of you once. The heart is in your hand, and everything around you has started to shiver.</p>
<div class="strip">${I('breath','Dragon’s Breath')}${I('dragon-heart','Dragon Heart')}${I('portal','Lit portal')}</div>
<p class="story">Back in the Overworld, people look up and see a radial pattern of stars where there was nothing. Your network is visible from home.</p>
<p class="note">The dragon is not the point. Alive, it pays out services; killed, it pays out objects. The deeper game is building a Rift Gate network across many clusters while slowly learning what the First were.</p>`},

{ch:'scale', title:'Scale and geometry', html:`
<h2>One Nether block is eight Overworld blocks is sixty-four End blocks</h2>
<p>The End is 8× the Overworld. This is fixed, and everything derives from it. Moving up the hierarchy multiplies coordinates by 8 at each step; moving down divides. Modded dimensions can be inserted anywhere by config.</p>
<p>The End is therefore eight times slower to cross on foot. It is a shortcut only through the Rift Gate network and the Lattice, never by walking: build the network once and pay a pearl per trip, or take the Lattice and drink Spatial Anchoring to land at the true coordinates.</p>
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
['Lattice Gate spacing','one per ~48k × 48k, never within 10k of a domain, each inside a First village','—'],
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
<p>The <b>Threshold Keeper</b> ${st('Built')} is a construct the stronghold builders left to guard their survey: end stone and chains animated by one Eye of Ender. Slow heavy melee, a telegraphed chain sweep, a chain pull at range that previews domain grounding, and a vulnerable window after the sweep. It drops the Trial Key; the vault takes it and ejects the Cluster Chart, a 32:1 map of the cluster. The 2×2 frame takes two to four Eyes.</p>
<div class="strip">${I('trial-key','Trial Key')}${I('chart','Cluster Chart')}${I('eye','2–4 Eyes')}</div>
<h3>End frames</h3>
<p>Frames come in pairs and are two-way: a satellite’s frame and its Threshold Ruin’s, the Eyrie portal and its cluster’s main stronghold. Going through lights the pair, whatever Eyes it holds, and you arrive standing on one of its frame blocks facing away from the opening, never in the hole or a wall. ${st('Built')} They can’t be crafted or moved. Items and mobs still land by position.</p>
<p>The arrival room holds the return frame, the island’s chained portal half, a broken frame as a hint that portals move, and no hostile mobs. The Trial Key lights that one link to the Eyrie; the dragon’s death lights every link at once. Nobody arrives with elytra, so first arrival is grounded by circumstance.</p>`},

{ch:'travel', title:'Getting around', html:`
<h2>The End is a shortcut only through its networks</h2>
<p>Every dimension measures the same trip differently. One Overworld block is an eighth of a Nether block and eight End blocks, so walking the End is eight times slower than walking home. Its speed comes from what is built on top of it: Rift Gates for regional trips and the Lattice for crossing the world.</p>
<h3>One trip of 200,000 Overworld blocks</h3>
${lbars([['Walk the End (1.6M blocks)',6200,'~4.3 days'],['Walk the Overworld',774,'~13 h'],['Walk the Nether (25,000)',97,'~1.6 h'],['The Lattice, then Spatial Anchoring',.3,'~17 s',1],['A built Rift Gate pair',.05,'one pearl',1]])}
<p class="small">Walking at about 4.3 blocks a second. In the Lattice a far gate is approached at up to its whole distance every 3 seconds (config cruiseSeconds), so a trip between neighbouring gates takes about 13 seconds and even the longest well under half a minute. Bars use a log scale so the short trips stay visible.</p>
<p>The film opposite plays one trip in all three dimensions side by side. Press pause, drag the slider, or drag the scene to look around.</p>`},
{ch:'travel', title:'Same trip, three dimensions', html:`
${film('film_walk','One 1,000-block Overworld trip walked in the Nether, the Overworld and the End, then made with a portal pair.')}`},
{ch:'travel', title:'Every way to move', html:`
<h3>Every way to move</h3>
${tb(['Method','Cost','Best for'],[
[I('eye','Stronghold frame'),'Eyes of Ender; fixed places','The first way in, always to a satellite'],
[I('portal','Rift Gate pair'),'A pearl per trip; carrying and cracking the pair','Base to Eyrie, island to island, cross-dimension once tuned'],
[I('potion-phase','Dimensional Phase'),'Void Tears; arrive at ×8 or ÷8 (or ×4, ×16, ×24 with charge)','Jumping a dimension anywhere, no portal'],
[I('void-tears','Falling into the void'),'Free, but you land at End ÷ 8, far from home','An emergency exit, or a cheap long hop'],
['Void Drifter','Taming; ridden like a horse','Crossing the void while grounded; a charged leap throws you ashore'],
['Lith','A bell at a Mooring; free','Riding a fixed lane between Wastes islands, on a timetable you set'],
[I('driftberries','Vaulter'),'Tamed with Driftberries, never under a stare','Island tops, gaps and cliffs: a charged leap of about 20 blocks'],
[I('lift-pad','Lift Pad'),'Free in a living domain, stored XP elsewhere','Straight up a column of End Rod light, and down again'],
[I('breath-gel','Puffwisp on a lead'),'Breath Gel to breed one','Floating II for whoever holds the lead: a slow, safe fall'],
[I('potion-ascent','Potion of Ascent'),'Phantom Membrane','Getting above the cloud layer in a domain'],
[I('drifting-eye','Lattice Gate + Lattice'),'Finding a gate; a Wayfinder walks you there for a Bottled Void Mote','Crossing hundreds of thousands of blocks in seconds'],
[I('potion-anchoring','+ Spatial Anchoring'),'First Liquid, breath, tears, stabilised chorus','Arriving at the true Overworld coordinates instead of ÷ 8']])}
<p class="small">Elytra are grounded by Chain Posts below a domain’s clouds; the Dragonwing Elytra ignores them but wears out fast there.</p>`},
{ch:'travel', title:'Crossing the world', html:`
${film('film_cross','The long trip: Overworld to End by potion, a Lattice Gate into the Lattice, then Spatial Anchoring back down at the true coordinates.')}`},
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
<li><b>Void Drifter</b>: ride it through the void tears like a horse, and leap ashore.</li>
<li><b>Stabilised Chorus</b>: grows only in active domains and sends you to the nearest safe surface.</li>
<li><b>Drifting Ender Eye</b>: drifts slowly to the nearest Lattice Gate.</li>
<li><b>Dragonwing Elytra</b>: ignores grounding, but burns durability fast inside domains.</li>
<li><b>The Lith</b>: a living island that ferries riders along a lane; call it with a bell.</li>
<li><b>Drift fields</b>: low gravity around Shelf Crystals; Suspended End Stone bridges with no scaffolding.</li>
<li><b>The Vaulter</b>: a chorus inchworm you charge and leap from island to island.</li>
<li><b>Lift Pads and End Rods</b>: a column of light that carries you up; a line of three rods softens any fall beside it; in the End, a rod on crying obsidian over obsidian points to the nearest Lattice Gate.</li>
<li><b>Breath Gel</b>: the block cancels fall damage and bounces you; the Floating potion lowers your gravity.</li>
</ul>
<p class="small">Pick one of the first six under the film to watch it. The rest are new since the films were made.</p>`},
{ch:'travel', title:'The Vaulter', html:`
<h2>A mount for island tops</h2>
${ent('vaulter','The Vaulter','Sphere 2 · Passive, tameable','Built','A fat chorus-husk inchworm about four blocks long, nine segments with seven end-rod nubs down its spine. Herds of two to four live on the Chorus Grove’s outer islands, never on the Eyrie’s. It backs away from anyone staring at it, and only takes leaps it can land.','1 to 3 Husk Segments; four make a Chorus Bale.')}
<ul>
<li><b>Taming:</b> Driftberries, a third of a chance each, but only while you are not staring at its face. Under a stare it rears away and stays wary for five seconds. A carved pumpkin is never a stare.</li>
<li><b>Riding:</b> hold jump and it gathers into an arch while its nubs light tail to head; let go and it snaps straight. A tap is one jump high, a full charge five (about 6 blocks up and 20 across), and it glides on the way down. No fall damage for it or you. In a Drift field it goes about twice as far.</li>
<li><b>If it falls</b> into the void or the tears it throws you clear and comes back to its last solid ground a minute later.</li>
</ul>`},
{ch:'travel', title:'Saddles, leads and lifts', html:`
${blk('chorus-saddle','Chorus Saddle','Built','Three Husk Segments over Wyrm Scales or leather. Not needed to ride: on a large Drifter or a tamed Vaulter it adds 15% speed and turns half again as fast. A server can make saddles required. Shears take it off.')}
${blk('tether-lead','Tether Lead','Built','A lead with a Wyrm Scale or an Ender Pearl. It never snaps at 10 blocks: past 12 the creature blinks to a safe spot beside you (a Drifter into the tears, a Grazer into the air) and it snaps only past 64. Built on the vanilla lead, so knots and saving just work.')}
${blk('lift-pad','Lift Pad','Built','Crying obsidian with an End Rod set in it. Throws a column of light 24 blocks up, 8 more for each End Rod on its sides, up to 64. Stand in it to rise, crouch to sink. A column that ends under another pad hops you onto it. Free in a living domain; elsewhere crouch-use it to store a level of XP. The Eyrie Spire’s lift is two of these.')}
${blk('portal','End Rod light columns','Built','Three or more End Rods stacked in a line slow anything falling beside them: a landing light at the foot of a drop.')}
${blk('portal','More uses for End Rods','Built','In the End, an End Rod set on crying obsidian over obsidian (a purpur pillar between counts, as villages build it) is a Wayfinder stone: when placed, it swings to point at the nearest Lattice Gate past 96 blocks and says which way and how far (replace the rod to read again). Void Motes within 6 blocks perch on a rod’s tip and never fade while it stands, three to a rod. A wild Puffwisp drifts about a rod below it, keeping its Floating aura over your landing. Four arrows round an End Rod make four Spectral Arrows.')}
`},
{ch:'travel', title:'Saddled', html:`
${shots([['vaulter-saddle','A tamed Vaulter in a Chorus Saddle'],['drifter-saddle','A large Void Drifter in a Chorus Saddle'],['gel-lift-cage','A lit Lift Pad’s column, between a Mote Light and a Breath Gel Block'],['endrods-close','End Rod uses: a Puffwisp roosting over a rod post, three motes on a rod, a Wayfinder stone’s rod pointing west']])}`},
{ch:'travel', title:'Moving inside the End', html:`
${pfilm('intravel','Six ways to move between End islands. Pick one; drag to turn the camera.')}`},

{ch:'domains', title:'Dragon domains', html:`
<h2>A domain is an ecosystem under a dragon</h2>
<p>A circle of ~8,000 End blocks around the Eyrie covering every satellite. It is where the End feels most like the End you know, and stronghold portals always arrive inside one.</p>
<h3>The domain registry</h3>
<p>Biomes are baked at worldgen and can’t change when a dragon dies, so domain state lives in a runtime registry: per cluster, its center, radius, state (active, cleared, resummoned), when that changed, and the Roost’s extent. Grounding, breath, Relays, Grazers, coral, the First, city decay and Destabilised all ask one question: is this position in an active domain, and how old is it?</p>
<h3>The boundary is a cloud</h3>
<p>Dragon’s breath hangs as a cloud layer over the whole region at a fixed height (default Y 160), denser toward the Eyrie and thickest near the edge. Reaching the cloud is the boundary test. A faint shimmering dome marks the edge from outside; leaving fires the advancement “The Air Clears”. The cloud is a tide: it rises and falls with the moon.</p>`},

{ch:'domains', title:'Dragon domains', html:`
${fig('domain','The domain: Eyrie and pillars, satellites, Chain Posts, the breath layer. A glider under the clouds near a post is dragged down; one above flies free.','', 'tall')}`},

{ch:'domains', title:'Chain Posts and the Roost', html:`
<h3>Chain Posts and grounding</h3>
<p>Grounding comes from Chain Posts, sculk-sensor-like objects scattered through the domain, densest near the Eyrie and along the dragon’s routes. Fall-fly below the cloud layer in range of one and its chains animate out, the dragon roars, and you are dragged to the ground (“Grounded”). Short bursts of flight work; sustained flight doesn’t. Above the clouds there is no grounding, and the Potion of Ascent is the fast way up.</p>
<p>Posts are breakable: clear an area and it is free to fly in, until they are replanted: on a timer, on resummon, and by the dragon in person, which flies to a broken post and sets it back. ${st('Built')} When a domain clears they go inert and crumble. Range and density are the two balance levers. A grounded player crosses the void on a large Void Drifter, or pearl-hops between dense islands.</p>
<h3>Breath and the Roost</h3>
<p>Breath clouds generate slowly and can be bottled: farm dragon’s breath without killing anything. The storm over the Eyrie is soft layered cloud now, spiralling in over three days with no dark eye at its centre. The Roost, 64–96 blocks around the perch, is the ecosystem at full strength: Grazer herds, Wyrms, coral on every surface, clouds thick enough to bottle by walking through, and an End storm of lightning on the pillars. The most dangerous and most valuable place in the cluster is the same place.</p>
<h3>Endermen</h3>
<p>Eye contact has to be held for three seconds before an Enderman takes offence, and a worn dragon head makes them all but ignore you, everywhere. ${st('Built')}</p>`},
{ch:'domains', title:'Domain weather', html:`
<h2>Every domain has weather ${st('Built')}</h2>
<p>Each living domain with a player in it rolls its own weather now and then, with long clear spells between. Older domains get storms and Mote Swarms more often; the Eyrie’s own island leans to Ember Fall.</p>
${tb(['Weather','What happens'],[
['<b>Dragon Storm</b> (2½–5 min)','The storm deck spirals in fast, purple lightning strikes the pillars, the perch and open ground and scorches End Stone where it lands. The resting dragon gets up and circles until it passes. Breathblooms open, Grazers dive, Wyrms hide.'],
['<b>Ember Fall</b> (5–10 min)','Warm amber motes drift down. Chorus, Breath Moss, coral and Driftvine grow faster, Grove Sprouts sometimes grow by themselves, and Chorus Crawlers work twice as fast.'],
['<b>Hush</b> (3–7 min)','The fog lifts and the sound goes: no ambience, no music. The dragon sleeps so deeply that it shrugs off a few hits before it wakes.'],
['<b>Mote Swarm</b> (night, 4–8 min)','Rivers of glowing motes wind through the trees, a few real Void Motes among them that drift toward you. Catch one: set the bottle down as a Mote Light.']])}
<p class="small">The Hush leaves Endermen alone (Rowen: vanilla Endermen stay as they are). Admins can set or clear the weather with <code>/endoverhaul weather</code>.</p>
<p>From outside, the storm no longer vanishes at the deck’s draw range. Past it, a <b>far wall</b> of dark cloud masses stands on a world grid out to 3,000 blocks, heaped toward the domain’s centre, lit only at the crowns and flickering together in a Dragon Storm, so a domain looms on the horizon long before you reach its rim. ${st('Built')}</p>
${shots([['storm-above','The Dragon Storm from above'],['storm-wall-outside','The storm wall seen from 160 blocks outside the domain'],['storm-wall-edge','The storm from the dome’s edge, looking in'],['void-tears','The void-tear sea: a thin violet wash with fixed, twinkling stars']])}`},

{ch:'dragon', title:'The dragon', html:`
<h2>A server should argue about whether to kill it</h2>
<p>Every cluster has its own dragon and its own fight. The vanilla dragon is cut: each Eyrie has an <b>Eyrie Dragon</b>, a new entity with its own model and flight, and a controller per cluster runs its pillars, crystals, a boss bar scoped to the domain, the kill and the resummon. ${st('Built')}</p>
<p>It circles its Roost, banks into turns, and now and then flies a wide patrol loop out over its domain, trailing breath and setting broken Chain Posts back as it goes. It telegraphs its charge with a wind-up and its fireball with a pause. Left alone it is calm: it sits curled on its perch for three to six minutes, gets up now and then to look round, stretch or roar at the sky, flies its circle and settles again. A player standing near no longer wakes it. Hitting it, breaking a crystal or stepping onto the dais does, and it fights until a minute passes with no new provocation. Endermen never pick fights with it. The living dragon gives services; the kill gives objects.</p>
<h3>What a living dragon gives</h3>
${tb(['Service','How',''],[
['Falling XP','Trails XP orbs while flying over the Roost',st('Built')],
[I('dragon-scale')+' Dragon Scales','One per perch cycle (5–8 min); an hour matches a kill',st('Built')],
['The Roost','Full density, the storm, breath to bottle',st('Built')],
['Breathblooms','Open and glow across the living domain, brightest near the Eyrie',st('Built')],
['Heal-spill XP','Each crystal heal spills XP',st('Planned')],
['Farms','Grazers, Wyrm Scales and eggs, coral, intact Domain Cities, Breathbloom XP',st('Built')]])}`},

{ch:'dragon', title:'What the kill gives', html:`
<h3>What the kill gives</h3>
${tb(['Object','What it does'],[
[I('dragon-heart','Dragon Heart'),'One per kill. The resummon key, not consumed. A spare heart projects a ~48-block mini-domain that keeps the ecosystem alive and heals Destabilised creatures'],
[I('dragon-head','Dragon Head'),'Guaranteed. Endermen ignore the wearer'],
[I('wing','Dragon Wings'),'Two membranes. With an elytra: the Dragonwing Elytra, which Chain Posts ignore, but which burns durability fast in an active domain'],
[I('smithing','Eyrie Vault'),'In the Eyrie Spire’s floating pod; a Dragon Scale opens it once per player after the kill. Always a Rift Gate pair and a Drifting Ender Eye, plus two rolls from Void Enchantments, the End trim template and scales'],
[I('dragon-scale','4–8 Scales'),'Same scales the living dragon sheds'],
[I('breath','Breath storm'),'The storm collapses into bottleable fog; older domains collapse harder'],
[I('portal','Every link lit'),'All Eyrie Rift Gates unlock in sequence as the chains snap. There is no exit portal: the way home is the 3×3 portal in the Spire’s forecourt, always lit'],
[I('dragon-heart','Dragon egg'),'A cluster’s first kill only']])}
<p class="small">Plus vanilla-pattern XP: a large sum for a cluster’s first kill, a small one on repeats. The rewards land by the perch. All built.</p>`},
{ch:'dragon', title:'The Eyrie Spire', html:`
<h2>The Eyrie Spire and the nest ${st('Built')}</h2>
<p>Every Eyrie has the same Spire, 18 blocks from the island’s centre toward the perch. You arrive in its forecourt through the 3×3 portal between two pylons. Above an octagonal lower tower of Void Slate and purpur there is a break, and the upper tower floats on, leaning, over the gap. Two Lift Pads carry you up through both. At the top a vault pod holds the Eyrie Vault, and a broken bridge points straight at the perch. The Spire has no guards and no spawners, chorus has grown over it, and the dragon’s body can’t break it.</p>
`},
{ch:'dragon', title:'The Spire in game', html:`
${shots([['spire-far','The Spire through the Grove, the dragon over it'],['spire-court','The forecourt and its portal'],['spire-break','The break between the two towers'],['spire-pod','Inside the vault pod']])}`},
{ch:'dragon', title:'The nest', html:`
<h3>The nest</h3>
<p>Trees and flora stay back 26 blocks from the perch. The hill is cut into Scorched End Stone terraces with a scorched brick stair up to the perch, Scale Piles lie on Worn End Stone, four fallen pillar shards are half sunk in the ground, and crystal cradles hold amethyst between End Rods. The pillar ring sits farther out and leaves a gap that faces the Spire. Around it the main island is an <b>Enhanced Grove</b>: twice the trees, blooms and coral, more Grazers.</p>
${blk('scale-pile','Scale Pile','Built','One to three layers of shed scales on the nest floor. Decoration only: Silk Touch takes it, and it never gives Dragon Scales.')}`},

{ch:'dragon', title:'The visible cost', html:`
${fig('roost','The Roost alive, then after the kill: coral bleaches, Grazers shiver grey, Wyrms fall, breath turns to ash. Resummon and what survived recovers.', btn('kill','Kill the dragon')+btn('resummon','Resummon'), 'tall')}`},

{ch:'dragon', title:'Destabilised and resummoning', html:`
<h3>Destabilised</h3>
<p>When a domain clears, every domain creature outside an active domain or a Heart’s zone takes one effect. It looks like a strider out of lava and runs on a timer like a piglin in the Overworld. Timers are in-game time from the kill (config).</p>
${tb(['What','Grace','Then'],[
['Breath Grazers','5 minutes','Die'],['Wyrms','1 day','Fall, scattering their last scales'],['Ingestors','2 days','Shrink back into Brewers, spilling what they held'],['Domain Coral','2 days','Bleaches outward from the Eyrie'],['Shulkers','7 days','Shed their shells'],['Domain Cities','10 days','Decay: towers truncate, purpur crumbles'],['Chain Posts','Immediate','Inert, crumble'],['Dome and storm','Immediate','Gone']])}
<p>Anything still alive recovers if the domain returns or it reaches a placed Heart’s zone, so a leashed herd can be walked to a hearth and saved. What has converted stays converted.</p>
<h3>Resummoning</h3>
<p>Place the Dragon Heart on the perch pedestal and End Crystals on the pillars. The heart stays. The dragon is reborn, the domain and storm return, links never travelled both ways re-chain, survivors recover, and First who colonised the old domain become Aberrant Endermen. A heart left on the pedestal is a cluster anyone can revive; a pocketed one is one person’s decision.</p>
<div class="strip">${I('draconic-compass','Draconic Compass')}<span class="small">The egg, from a cluster’s first kill, is a trophy: craft it with an Eye for a compass to the nearest living dragon, or hold it and feel it pulse faster as you near one.</span></div>`},

{ch:'portals', title:'The portal network', html:`
<h2>Rift Gates are objects you carry</h2>
<p>A <b>Rift Gate</b> is one block with a dyeable frame and a window of End-portal stars in each face; a chained half has a chain across each window. Where the world makes them, satellite rooms and the Eyrie, each floats over a small shrine of Void Slate and purpur. Mine it with a diamond pickaxe and carry it as an item: relocate it, trade it, connect your base to anywhere you have reached. It is blast-proof and piston-immovable.</p>
<h3>The Homing Tether</h3>
<div class="strip">${I('portal','Anchor')}${I('tether','Tether')}${I('severed-tether','Severed Tether')}</div>
<p>A pair is one item until placed. Placing it puts the <b>Anchor</b> in the world and hands you the <b>Tether</b>, a normal item: drop it, store it, trade it, die with it. Sneak + right-click an Anchor whose partner isn’t placed and it recalls: a fresh Tether is minted, the generation ticks up, and every older Tether becomes a <b>Severed Tether</b> naming the Anchor that reclaimed it. Recall is the only rule, and its cost is the walk back.</p>
<p>Whichever half is placed is the Anchor. Lose both loose halves and the pair is lost. Two orphaned halves placed side by side and struck with the Tuning Fork become a new pair. A loose Tether shows in the sky as a flickering star. Recall works even while another player holds the Tether; the public preset refuses it.</p>`},

{ch:'portals', title:'The Homing Tether', html:`
${film('film_tether','Place a pair, lose the Tether, walk back and recall: a new Tether is minted and the old one becomes a Severed Tether.')}`},
{ch:'portals', title:'The portal block', html:`
${fig('portal','The Rift Gate. Pick a dye for its frame and step through its degradation: three crack stages, then a Broken Rift Gate that the XP Altar or a Mender repairs.', `<span class="sw" data-act="dye">${['#a77ba7','#d8d2c0','#3d7fd0','#d04f4f','#3fa35a','#e0a030','#2a2a33'].map(c=>`<button type="button" data-dye="${c}" style="--c:${c}" aria-label="Dye ${c}"></button>`).join('')}</span><label class="rg">Moves <input type="range" id="crack" min="0" max="4" value="0" step="1"></label><output id="crackv">New</output>`, 'tall')}`},

{ch:'portals', title:'Travel, tuning, repair', html:`
<h3>Activation and travel</h3>
<p>Throw an ender pearl through the frame. One pearl per player per trip; mobs pass, and anything leashed passes at a pearl each. Endermites drawn to portal use drop Eyes, so pearls, portals and Eyes make a closed economy.</p>
<h3>Tuning</h3>
<p>A pair links only within the End until tuned with the ${I('tuning-fork','Tuning Fork')} and a dimension material. Retuning overwrites; the material is spent.</p>
<div class="strip">${I('debris','Nether')}${I('diamond','Overworld')}${I('eye','End')}${I('echo-shard','Dead pocket')}</div>
<h3>Degradation and repair</h3>
<p>Each move after the first adds a crack, three stages like an anvil. After six moves (config) it becomes a ${I('broken-portal','Broken Rift Gate')}: never destroyed, unusable until repaired. Two ways: the ${I('xp-altar','XP Altar')}, a rare structure that eats eight sculk blocks within 6 blocks (pour First Liquid by it to grow Seeped Sculk), or a First village’s Mender, for one bottle of First Liquid. Recall adds no damage.</p>
<h3>Supply and permanence</h3>
<p>Gates come from satellites, the main stronghold’s portal room and the Eyrie Vault. They can be crafted, at a price only the End pays: a Nether Star, two Lodestones, two Shulker Shells and four Crying Obsidian make one pair, so a gate is a way back, never a way in. A link travelled both ways never shuts off again.</p>`},

{ch:'portals', title:'The network', html:`
${fig('network','A cluster’s links. A Trial Key lights one spoke; the kill lights them all in sequence. Pearls travel lit links; the base link is tuned with a diamond to reach the Overworld.', btn('key','Use a Trial Key')+btn('killnet','Kill the dragon')+btn('resetnet','Reset'), 'tall')}`},

{ch:'portals', title:'The sky', html:`
<h2>Your network is visible from home</h2>
<p>As the server unlocks links, lights appear in the Overworld night sky: a live map of the whole network, the same for everyone, seen from where you stand. Direction in the sky is compass direction in the End; elevation is distance, with the zenith at your own position × 8.</p>
<figure class="sky"><svg viewBox="0 0 320 300" role="img" aria-label="Night sky dome with portal lights placed by direction and distance">
<defs><radialGradient id="skg"><stop offset="0" stop-color="#1d1638"/><stop offset="1" stop-color="#080612"/></radialGradient></defs>
<circle cx="160" cy="150" r="136" fill="url(#skg)"/>
<circle cx="160" cy="150" r="90" fill="none" stroke="#3a3160" stroke-dasharray="2 4"/><circle cx="160" cy="150" r="45" fill="none" stroke="#3a3160" stroke-dasharray="2 4"/>
<g fill="#cbbcf0" font-size="11" text-anchor="middle"><text x="160" y="10">N</text><text x="160" y="298">S</text><text x="308" y="154">E</text><text x="12" y="154">W</text></g>
<circle cx="160" cy="150" r="3" fill="#fff"/><text x="160" y="168" fill="#e8e2ff" font-size="11" text-anchor="middle">zenith: you × 8</text>
<circle cx="196" cy="122" r="2.2" fill="#fff"/><circle cx="130" cy="110" r="2.2" fill="#fff"/><circle cx="148" cy="190" r="2.2" fill="#fff"/>
<text x="200" y="114" fill="#e8e2ff" font-size="11">satellite</text>
<circle cx="232" cy="78" r="4.5" fill="#b77dff"/><text x="240" y="74" fill="#e8e2ff" font-size="11">Eyrie</text>
<circle cx="70" cy="210" r="4" fill="#b77dff"/><circle cx="64" cy="64" r="7" fill="#f0b648"/><text x="75" y="60" fill="#e8e2ff" font-size="11">Lattice Gate</text>
<circle cx="250" cy="200" r="3" fill="#7ce08a"/><text x="232" y="220" fill="#e8e2ff" font-size="11">moved to Overworld</text>
<circle cx="100" cy="150" r="3" fill="#ff6b6b"/><text x="92" y="140" fill="#e8e2ff" font-size="11" text-anchor="end">orphaned</text>
<circle class="flk" cx="205" cy="168" r="3" fill="#fff"/><text x="212" y="180" fill="#e8e2ff" font-size="11">loose Tether</text>
<circle cx="110" cy="236" r="3" fill="#8a8696"/><text x="118" y="250" fill="#e8e2ff" font-size="11">inside a domain</text>
</svg><figcaption>Near links sit high, far ones sink toward the horizon; Lattice Gates spread up the sky by distance instead of bunching at the horizon. Nodes within about 2° merge. Through any spyglass a light stays a point and is named; the Amethyst Spyglass reaches further, and Spyglass Improvements’ hotkey raises it.</figcaption></figure>
<p class="small">The server sends each player the raw graph about once a minute and on every unlock, move or break; the client draws it after the stars. The End sky shows nothing: inside, you navigate by the Chart.</p>`},

{ch:'portals', title:'The sky, from home', html:`
${fig('sky','Stand in the Overworld at night and look up. Drag to look around; the spyglass zooms in. Eyries are purple, satellites white, Lattice Gates amber; colour tints mark moved, orphaned and in-domain links.', btn('spy','Spyglass'), 'tall')}`},
{ch:'portals', title:'Lights with names', html:`
<h2>Every light has a name ${st('Built')}</h2>
<p>Each light in the sky has a name drawn from its seed, the same for everyone in the world: <i>Thulir’yx</i>, <i>Vaelthar the Pale</i>, <i>Veil of Lorael</i>. A gate keeps its name wherever it is moved.</p>
<ul>
<li><b>Unknown light:</b> until you have looked at it through a spyglass, a light is just that.</li>
<li><b>Read:</b> once scanned it shows its name.</li>
<li><b>Visited:</b> once you have stood within 32 blocks of the place, the name says what it is: “Vaelthar: an Eyrie link, set in the Overworld”.</li>
<li><b>Naming:</b> hold a spyglass on a light with a named Name Tag in the other hand and it takes that name for everyone. The tag is kept. Only someone who has visited the place, or an operator, can rename it.</li>
<li>Constellations now glide as you walk, and inside the Lattice the gate you lock onto shows its sky name.</li>
</ul>
<p class="small">Starsight, a rare Void enchantment, reads names by eye (see End gear).</p>`},
{ch:'first', title:'The First', html:`
<h2>The End’s original people never left</h2>
<p>The First are tall, elongated beings whose limbs arrive before their bodies, who flicker out of phase between movements, and who are old enough that the player doesn’t register as a threat. They predate the dragons. Their biology is dimensional, they are the only thing in the End that grows sculk, and their residue explains sculk, Echo Shards and the Ancient Cities.</p>
<h3>Villages and wells</h3>
<p>They live in the Wastes, never in or beside an active domain, in groups of 2–5 around a Void Well, and every Lattice Gate stands inside one of their villages. A village feels like a campsite: a paved well court, low half-sunk shelters, a place for each role, sculk along the paths, and no beds, farms or doors, because the First phase. The well holds ${I('first-liquid','First Liquid')}, their biological anchor and the only ingredient for Spatial Anchoring; it can’t be manufactured.</p>
<p>At the center sits the <b>Well Heart</b>: unmineable, explosion-proof, refilling the well over a day, and retaliating when attacked. A bottle on the well drains it in one go; a bottle on the thin cloud around it collects slowly and leaves it whole. Drain it again and again and the First drift toward you, then the village gets smaller. Strike the Heart and it shrieks: Darkness, you are phased about 32 blocks away, and the village’s First are gone for a day. The dimension doesn’t punish; it just becomes less.</p>
<p>Wells degrade toward domains: intact deep in First territory, unstable near borders, decayed to void tears inside domains. The End’s history is readable in where the void gathers.</p>`},

{ch:'first', title:'A First village', html:`
${fig('village','A First village in the Wastes: the Void Well and its Heart, the First standing in thought, Motes drifting, a Dimensional Tear nearby and the void-tear ocean below.','', 'tall')}`},

{ch:'first', title:'Offerings and gates', html:`
<h3>Offerings</h3>
<p>The exchange is the well. Throw an item in and the First answer, while the Wellkeeper stands at it. Each energy-dense item has a usual answer and a rarer one, and there is always a small chance of nothing. Anything with no energy in it floats back. There is no exchange rate and no menu, and nothing is ever taken from your inventory.</p>
${tb(['Offering','Usually','Sometimes'],[
['Ancient Debris','First Liquid','A locating item'],['Nether Star','Three First Liquid','An uncharged End Respawn Anchor'],['Netherite','An architectural fragment','A locating item'],['Wither Skeleton Skull','An architectural fragment','First Liquid'],['Heart of the Sea','Sealed First Liquid','A locating item'],['Bottle o’ Enchanting','Nothing','First Liquid'],['Echo Shard','The First go still and mourn; it comes back',''],['Bleached coral','Welcome: a domain died and their space came back',''],['Living coral, Breathblooms','They recoil','']])}
<p class="small">The time of day and a village’s Elder make the rarer answer likelier. A goat horn blown in the End echoes back through the void, lower and longer.</p>
<p>The First won’t enter an active domain. If a dragon is resummoned over a village that colonised a former domain, the colonists become Aberrant Endermen, and their kin mourn in silence and then hunt them. It is their only hostility.</p>
<h3>Lattice Gates</h3>
<p>Rare structures in the Wastes, never within 10,000 blocks of a domain, each inside a First village. A ${I('drifting-eye','Drifting Ender Eye')} from a vault doesn’t shatter; it drifts toward the nearest gate, and a village’s Wayfinder walks you to one for a Bottled Void Mote. Each gate holds a fixed portal to the Lattice that can’t be widened, copied or moved, but can be destroyed, sealing that entry for good (the public preset makes them unbreakable). Players own the consequence.</p>`},

{ch:'first', title:'An offering', html:`
${film('film_offer','An offering: Ancient Debris thrown into the Void Well, the First turning to consider it, and First Liquid rising in answer.')}`},
{ch:'first', title:'The Lattice', html:`
<h2>Cross 200,000 blocks by looking where you want to go</h2>
<p>Through a gate you float in a dark void. Every other gate is an amber constellation, ringed so it reads apart from plain stars; the gate you came in by is teal, so the way home is always findable. Look anywhere on a constellation, up or down included, and it locks: it flares and chimes, and space speeds that way. A far gate is approached at up to its whole distance every 3 seconds, easing in as it nears, so a trip to a neighbouring gate takes about 13 seconds and even the longest well under half a minute. Look away and you drop back to cruising speed. A low hum rises with speed and a chime marks a lock. There is no HUD, no hand, no menus, no mobs and no survival mechanics. Hold crouch for 3 seconds to leave by the gate you came in.</p>
<h3>200,000 Overworld blocks</h3>
${bars([['Walking the Overworld',774,'~13 h'],['The Lattice (1.6M End blocks)',.4,'~23 s']])}
<p class="small">The Lattice lands you at a gate in the End. Drink Spatial Anchoring there and you arrive at the true Overworld coordinates instead of an eighth of them: that is why the potion exists.</p>
<p>Implementation: the player doesn’t move. They are parked in a tiny void dimension; a virtual position drives a skybox of constellations, and they are teleported once on arrival. Other travellers are not rendered.</p>`},

{ch:'first', title:'The Lattice', html:`
${fig('lattice','Inside the Lattice. Drag to look; hold your gaze and space speeds up. Amber constellations are gates; the teal one is the way home.','', 'tall')}`},

{ch:'void', title:'The Dead Lattice and the void', html:`
<h3>The Dead Lattice</h3>
<p>Every vanilla Ancient City has a side frame beside its empty central frame, never inside it, left by the First fleeing toward the Deep Dark. Its portal leads to cold pockets of First geometry: no constellations, no Eye, remnant architecture, ambient lore, and a small chance of a ready Potion of Dimensional Phase. A dead end; it counts as End-tier, so shifting down lands near the city. A pair tuned with an ${I('echo-shard','Echo Shard')} makes a private void room of its own. A Dimensional Tear framed with a portal becomes a fixed pocket portal.</p>
<h2>The void is an ocean, not a death</h2>
<p>Below the islands lies ${I('void-tears','Void Tears')}, a liquid from Y 0 down, with pools on undersides and in crevices. Fall in and you surface in the Overworld at End ÷ 8, often tens of thousands of blocks from home. That landing is the cost of the fall. A ridden large Void Drifter crosses it safely.</p>
<p>Tears are bottleable only in the End. Drinking a bottle returns you to spawn, a panic escape. They make the Potion of Dimensional Phase, so that potion is never a first way in. Dying in the End sends you to spawn with your items at the death spot; beds still explode. An item with the Anchored upgrade is never lost to the void: it floats back up.</p>`},

{ch:'potions', title:'Respawn and potions', html:`
<h3>The End Respawn Anchor</h3>
<div class="strip">${I('respawn-anchor','End Respawn Anchor')}${I('mote','Bottled Void Mote')}</div>
<p>First-origin infrastructure: found at village entrances, mineable from First structures with a diamond pickaxe, a rare answer to a Nether Star at the well, and craftable at a price meant to be felt: a Recovery Compass, four Echo Shards and four Crying Obsidian. Fuel is sculk, raw XP, or Bottled Void Motes at low efficiency; Seeped Sculk doesn’t count.</p>
<p>Die with a charged anchor as your respawn point and every carried item returns to the anchor, and all charges are spent. An uncharged anchor protects nothing. It doesn’t reset sleep timers.</p>
<h2>Potions</h2>
<p>Dimensional potions work on drinking, no portal needed. Splash, lingering and tipped-arrow versions all exist. Arrival is always a surface: in the Nether the nearest air pocket below Y 120, in the End the nearest island within 64 blocks or a small end-stone platform.</p>
<h3>Potion of Dimensional Phase</h3>
${steps([['awkward','Awkward Potion','Water + Nether Wart'],['potion-shifting','Potion of Shifting','+ Chorus Fruit'],['potion-phase','Dimensional Phase','+ Void Tears']])}`},

{ch:'potions', title:'Potions', html:`
<p>Not sneaking shifts up a dimension at ×8; sneaking shifts down at ÷8. Up from the End or down from the Nether fizzles. Charge uses vanilla’s spare modifiers: Sugar for half (×4), Glowstone for double (×16), Amethyst for triple (×24). Players who understand the scaling fine-tune where they land.</p>
<h3>Potion of Spatial Anchoring</h3>
<p>Shifts one dimension and keeps absolute X and Z. The recipe is the First’s ecology with no text: a domain, a dragon, the void, and the First.</p>
${steps([['awkward','Awkward Potion','Water + Nether Wart'],['stabilised-chorus','Shifting (Anchored)','+ Stabilised Chorus Fruit'],['void-tears','Phase (Anchored)','+ Void Tears'],['breath','Phase (Charged)','+ Dragon’s Breath'],['potion-anchoring','Spatial Anchoring','+ First Liquid']])}
<h3>Potion of Ascent</h3>
${steps([['awkward','Awkward Potion','Water + Nether Wart'],['potion-ascent','Potion of Ascent','+ Phantom Membrane']])}
<p>Launches you to the cloud layer plus 40, with temporary phantom wings (armour stays on) and no fall damage. Drop below the clouds in a domain and grounding returns; when it ends mid-air, Slow Falling carries you down. Wyrm Scales (one crafts into a membrane) make it renewable, and ${I('coral-dust','Coral Dust')} extends it.</p>
<p class="small">Two more, for Drift fields: the Potion of Drifting and the Potion of Weight (see Gravity in The living End).</p>`},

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
['Living amethyst on the purpur','Amethyst crumbled away; shulkers in cracked shells or Shellless; First architecture grown over the purpur'],
['Caged End Brewers in the brewing rooms and on ships','Feral Brewers'],
['Spent Void Altars beside some vaults, charging at full strength','Spent altars charging at the Decaying share'],
['Guarded Vaults and a top vault','Cracked Vaults, Crumbled Purpur and Fragment Rubble']])}
<p class="small">One structure set, two processors. The registry picks the state at generation, and the Destabilised timers carry a city from one to the other at runtime. End Cities start only on a satellite island at a domain’s outer edge, never on the Eyrie.</p>`},

{ch:'cities', title:'A city decays', html:`
${fig('cities','One structure, two states. Drag the slider from a living Domain End City to a Decaying End City: towers truncate, purpur crumbles, shulkers shed their shells, the ship crashes, void tears seep up and First geometry grows in.', '<label class="rg">Days since the kill <input type="range" data-act="decay" min="0" max="100" value="0"></label>', 'tall')}`},
{ch:'cities', title:'Loot and storage', html:`
<h3>Loot</h3>
<p>Diamond gear and basic materials are gone; loot shifts to enhancement: Void Enchantments, smithing templates, energy-dense materials, End materials, and sealed First Liquid and fragments.</p>
<div class="strip">${I('void-enchantment','Void Enchantment')}${I('smithing','End trim template')}${I('dragon-scale','Scale upgrade')}</div>
<p>A <b>Void Enchantment</b> is a physical item for one enchantment at one level. Right-click it on a held item and that enchantment goes one above max. Allowed where +1 means something (Sharpness, Efficiency, the Protection family, Unbreaking, Power, Looting, Fortune, Depth Strider, Piercing), never binary ones (Mending, Silk Touch, Infinity, Channeling). Each city has a one-time altar on the same path: fixed in a Domain City, random in a Decaying one. Rarer still are the Void books (Voidstep, Starsight, Voidbane), bound at any altar; see End gear.</p>
<p>Smithing: End trims ship. Dragon Scales make the <b>Anchored</b> upgrade (an item can’t be lost to the void). End power comes from Overcharge at the spent altars (see End gear), not a new gear tier.</p>
<h3>Ender Relay and Ender Bundle</h3>
<p>The ${I('ender-relay','Ender Relay')} generates in the Wastes and at village edges. Crouch + right-click deposits the held stack; right-click takes back the latest. Inside an active domain every Relay shares one pool; outside, it is personal. The Ender Bundle draws on the personal pool. The Relay keeps its own store of items with counts, read from a panel beside the ender chest grid (next page).</p>`},
{ch:'cities', title:'The Relay and the ender chest', html:`
<h2>The Relay gets its own store</h2>
<p>The one deliberate exception to “no screens in the End” (Rowen, Dec 15). Relays in the world are the way in: crouch and use to deposit. The panel is where you take things back.</p>
<div class="relay"><div class="gr">${Array.from({length:27},(_,i)=>`<span class="sl">${[0,4,9,13,20].includes(i)?I(['diamond','pearl','amethyst','breath','echo-shard'][[0,4,9,13,20].indexOf(i)]):''}</span>`).join('')}</div><div class="rp"><b>Relay</b>${[['dragon-scale','Dragon Scale'],['first-liquid','First Liquid'],['coral-dust','Coral Dust'],['void-tears','Void Tears'],['mote','Bottled Mote']].map(([i,n])=>`<div>${I(i)}<span>${n}</span></div>`).join('')}</div></div>
<p class="small">Mockup. Left: the vanilla ender chest grid, unchanged. Right: the new Relay panel, a list of single items you can take out.</p>
<ul>
<li>The Relay is its own storage, separate from the ender chest inventory.</li>
<li>It stores kinds of item with counts, newest first, up to 1,728 items (config). Each player has a personal store, kept through death, which the panel shows; Relays inside a living domain share a communal one. The Ender Bundle reaches up to 1,152.</li>
<li>The panel opens beside any ender chest, so what you sent from the End can be picked up at home.</li>
</ul>
<p>${st('Built')} The server checks every click against the open menu, and the panel stays clear of JEI, REI and EMI.</p>`},

{ch:'structures', title:'Structures', html:`
<h2>Structures</h2>
<p>Nine of the mod’s structures, from the stronghold you start in to the First’s infrastructure out in the void.</p>
<p><b>Satellite (Threshold Ruins)</b> and the <b>stronghold portal room</b> are where you enter. The <b>Eyrie</b> is the dragon’s perch on its hill (the model here predates the Eyrie Spire and the scorched nest, which are on the Spire page in the dragon chapter). The <b>arrival room</b> is where a frame lands you. The <b>Lattice Gate</b>, <b>XP Altar</b>, <b>Ender Relay</b> and <b>End Respawn Anchor</b> are First-origin pieces you can find, use, mine or build. The <b>Dead Lattice</b> is the half-working portal beside an Ancient City.</p>
<p class="small">Not in the picker: End Cities (next chapter), the Eyrie Spire, Rift Gate shrines, First villages and camps, Lith Moorings, tear pools and tear spires, and the End caves.</p>
<p class="small">Pick a structure under the model. Drag to turn it, scroll to zoom.</p>`},
{ch:'structures', title:'Structures', html:`
${pfig('struct','Nine structures in the redesigned End. Pick one to inspect it.')}`},

{ch:'biomes', title:'Biomes', html:`
<h2>The closer to a dragon, the more familiar</h2>
<p>Biomes follow distance from the domain, not noise, so the world is legible: domains are the warm zone, the Wastes are cold and sparse, the deep Wastes are strange and nearly empty. Any biome can carry the domain effect; the registry decides.</p>
${tb(['','Biome','Where','Status'],[
[BI('wastes'),'End Wastes','Everywhere between clusters; First habitat, Decaying Cities',st('Built')],
[BI('grove'),'Chorus Grove','Inside domains; stabilised near the Roost',st('Built')],
[BI('margin'),'First Margin','Domain edges; degrading wells',st('Built')],
[BI('kelp'),'Void Kelp Forest','Deep Wastes; Drifter habitat, tendrils hang from islands',st('Built')],
[BI('crystal'),'Crystal Shelf','Outer Wastes; crystals, low-gravity Drift fields',st('Built')],
[BI('inverted'),'Inverted Shelf','Deep Wastes, rare; islands grow down from a ceiling',st('Later')]])}
<p class="small">Gravity never covers a whole biome: the Crystal Shelf’s Drift fields are bounded volumes around natural crystals, and around placed crystals a Dragon Heart powers. The farther from a dragon, the rougher the islands. New blocks for each biome are in the chapter The living End.</p>`},

{ch:'biomes', title:'Biomes by distance', html:`
${fig('biomes','Biomes laid out by distance from the Eyrie: grove inside the domain, the margin at its edge, then the Wastes, and the strange biomes deep in the void.','', 'tall')}`},

{ch:'biomes', title:'Biomes up close', html:`
<h2>Biomes up close</h2>
<p>Each biome as a small diorama, built from its signature blocks and the life in it.</p>
<ul>
<li><b>Chorus Grove</b>: inside domains. Dense chorus, low visibility, Stabilised Chorus near the Roost.</li>
<li><b>First Margin</b>: domain edges, where wells decay to void tears and the First venture in after a clearance.</li>
<li><b>End Wastes</b>: sparse, sheared and spired islands over the void-tear ocean, with Decaying City stumps, First villages and Lith lanes.</li>
<li><b>Void Kelp Forest</b>: deep Wastes. Climbable void tendrils hang from islands, with Tendril Pods; Drifters live among them.</li>
<li><b>Crystal Shelf</b>: outer Wastes. Large crystals, low-gravity Drift fields, Shelf Crystal Buds.</li>
<li><b>Inverted Shelf</b>: deep Wastes, rare. Islands grow down from a ceiling layer. Later.</li>
</ul>
<p class="small">Pick a biome under the model. Drag to turn it.</p>`},
{ch:'biomes', title:'Biomes up close', html:`
${pfig('biome','The End’s biomes as dioramas: five built and the Inverted Shelf to come. Pick one to look at it.')}`},

{ch:'ecology', title:'Ecology', html:`
<h2>Three biospheres push against each other</h2>
<div class="sph">
<div style="--c:#2fa38f"><b>Sphere 1 · The Origin</b><span>The First, who predate everything. Dimensional biology; their residue is sculk.</span></div>
<div style="--c:#7b4f8c"><b>Sphere 2 · The Corruption</b><span>Things that arrived and were warped, or grew from the void. Endermen are corrupted First.</span></div>
<div style="--c:#c9418f"><b>Sphere 3 · The Dragon Domain</b><span>Dragons stabilised reality and an ecology grew for it. It fails without them.</span></div>
</div>
<p>Sphere 1 retreats from Sphere 3, Sphere 2 lives in both. When a domain clears, Sphere 3 collapses, Sphere 2 fills in, and over days Sphere 1 approaches the old boundary.</p>
<h3>The ethereal rule</h3>
<p>No ambient End creature persists. Density is computed from the registry at spawn time (domain age, state, distance to the dragon’s routes); creatures fade in when observed and out when not, and nothing is saved. That sidesteps the loaded-chunk problem and suits the tone. Leashed Grazers, tamed Drifters, Brewers, Ingestors, Liths and the First are the exceptions.</p>
<h3>Vanilla synergies</h3>
<p>Tear Frogs eat small Tear Cubes and leave a Void Froglight, as frogs eat magma cubes; a Chorus Fruit on a Stick gives a ridden Drifter a burst; leads calm feral Brewers; tamed cats keep Wyrm-shadows away; Shellless Shulkers crawl into a Lith’s pits as shells; a goat horn echoes through the void.</p>`},

{ch:'ecology', title:'Three biospheres', html:`
${fig('spheres','The three biospheres side by side: the First at their well; Endermen, Crawlers, Endermites and a Drifter in the void below; and the domain’s Grazers, Wyrm, coral and breath.','', 'tall')}`},
{ch:'ecosystem', title:'The living End', html:`
<h2>Almost nothing is just flair</h2>
<p class="lede">The ecosystem plan (Dec 15, 2026) added blocks, flora and creatures from what the End already has, and tied each one to a mob. Rowen: “I like most everything there.” All of it is built.</p>
<ul class="pr">
<li><b>Every block has a use.</b> Decoration with no job was cut.</li>
<li><b>No new crafting material and no new ore.</b> A chorus wood is fine.</li>
<li><b>Blocks say what they are</b>, look good and are useful.</li>
<li><b>Design from the ecosystem.</b> Tie blocks to mobs, and add a mob where a niche is empty.</li>
</ul>
<h3>The food web</h3>
${web([
[I('dragon-head','A living domain'),'keeps open',I('breathbloom','Breathblooms'),1],
[I('breathbloom','Open bloom'),'fed to',I('breath','Grazers breed'),0],
[I('breathbloom','Open bloom'),'condenses',I('xp-orb','XP every 2 min'),1],
[I('breath','Grazer orbs'),'pop into',I('breath-gel','Breath Gel'),1],
[I('breath-gel','Breath Gel'),'grows',I('brewer-cage','A Brewer into an Ingestor'),1],
[I('breath','Grazer breath'),'grows',I('coral-fan','Coral and fans'),1],
[I('bleached-fan','Bleached coral'),'grinds to',I('bone-meal','Bone Meal'),1],
[I('chorus','Chorus plants'),'drop',I('chorus-litter','Chorus Litter'),1],
[I('chorus-litter','Litter'),'makes',I('chorus-bale','Wood, charcoal, fuel'),1],
[I('chorus-hive','Hive Crawlers'),'weave',I('stabilised-chorus','Stabilised Chorus, no dragon'),1],
[I('pith-joint','Pith trees'),'grow',I('driftberries','Driftvine and Driftberries'),1],
[I('driftberries','Driftberries'),'tame',I('husk-segment','Vaulters'),1],
[I('breath-gel','Breath Gel'),'breeds',I('mote','Puffwisps'),1],
[I('tendril-pod','Tendril Pods'),'lure and breed',I('void-tears','Drifters, Tear Frogs'),1],
[I('crawler-sac','Seam Crawler hatchlings'),'eaten by',I('tear-cube','Tear Frogs'),1],
[I('pearl','Endermites'),'eaten by',I('tear-cube','Tear Frogs, for XP'),1],
[I('tear-cube','Small Tear Cube'),'eaten by a frog',I('froglight-violet','Void Froglight'),1],
[I('crawler-sac','Crawler Sac'),'hatches',I('string','Seam Crawlers: string'),1],
[I('mote','Stray XP'),'carried by',I('first-liquid','The Gatherer, to the well'),1],
[I('amethyst','Drift field'),'grows',I('shelf-bud','Shelf Crystal Buds'),1]])}`},
{ch:'ecosystem', title:'The new blocks in 3D', html:`
${pfig('blocks','The new blocks and flora where they live. Pick one: the chorus wood, Breathblooms waking (the old trigger; blooms now open across a living domain), coral fans and bone meal, dragon-proof Worn End Stone, the Shelf, the Kelp Forest’s tendrils, and the frog-and-cube pools.')}`},
{ch:'ecosystem', title:'Chorus Grove', html:`
<h3>${BI('grove')} Chorus Grove, inside domains</h3>
${blk('chorus-litter','Chorus Litter','Built','Carpet of half-popped fruit under chorus. Breaking any chorus plant drops it, so a chorus farm is a litter farm. Burns like a stick and composts. Chorus Crawlers drop it as they feed.')}
${blk('chorus-hive','Chorus Nest and Chorus Hive','Built','Nests grow on chorus and in hollows in pith-tree trunks, with 2 or 3 Chorus Crawlers inside. Wild Crawlers only speed plain chorus. A crafted hive (six Chorus Planks around three Popped Chorus Fruit) tends one chorus plant: every four feeds a Crawler spends 20 seconds weaving its lowest block into Stabilised Chorus, the crack showing its progress, even outside a domain. Crawlers chew a stalk for 6 seconds to feed, and fill the hive (levels 0 to 5). Shear a full hive for 2 to 4 fruit. A campfire under it keeps them calm. The crafted hive is a stepped, woven skep with a bound crown, not a full block; the wild nest stays a block.')}
${blk('chorus-bale','Chorus Bale and Planks','Built','Nine litter press into a bale; a bale makes four Chorus Planks, or smelts to charcoal. The End’s renewable wood and torch fuel.')}
${blk('chorus-pith','Chorus Pith','Built','The trunk of the pith trees (next page). A full wood set: log, stripped, planks, stairs, slab, fence, gate, door, trapdoor, button, plate. No signs (they open a screen).')}
${blk('breathbloom','Breathbloom','Built','A 3D scaly bud that is open and glows (light 6) wherever its domain lives, also over a placed Heart, and roots only in Breath Moss. While open it condenses a small XP orb every 2 minutes, dropped under its soil if there is space there, so a bloom bed over a collector is an XP farm. Its power runs from 15 at the domain’s centre to 1 at the edge, so a comparator beside it points toward the Eyrie; a Dragon Storm opens every bloom fully. It breeds Grazers and makes magenta dye.')}
${blk('coral-fan','Domain Coral fans','Built','3D coral and floor and wall fans. Living fans glow (light 4), craft into Coral Dust, and two make pink dye. Breath Moss spreads four times as fast near coral.')}
${blk('bone-meal','Bleached coral → Bone Meal','Built','Coral bleaches out of a domain or when it clears. A bleached fan or block crafts into three Bone Meal: the End’s only bone meal.')}
${blk('worn-end-stone','Worn End Stone','Built','Stonecutter, 1:1 from end stone. Dragon- and wither-proof, and no mob spawns on it: the block for living inside a domain. It also frames a Lith Mooring.')}`},
{ch:'ecosystem', title:'Grove ground', html:`
<h3>${BI('grove')} The ground under the Grove ${st('Built')}</h3>
<p>Walk into a Grove and the ground changes under you: End Stone, then Crusted End Stone, then Pebbled Loam, then Chorus Loam toward the middle. Under every island lies a core of Void Slate.</p>
${blk('chorus-loam','Chorus Loam, Pebbled Loam, Crusted End Stone','Built','Dark mauve End soil and its two transitions. Crusted End Stone is a baked amber crust of large glazed plates with dark seams, so the Grove’s edge shows as its own band from far off. Chorus of every type roots in all three; sounds like rooted dirt.')}
${blk('breath-moss','Breath Moss and Breath Moss Carpet','Built','A full moss block that breathes in three frames. The only ground Breathblooms and Grove Sprouts plant on. Bone meal spreads it anywhere; inside a living domain it creeps by itself. Its carpet stands in for a Glow Ink Sac: on a sign, or with an item frame.')}
${blk('void-slate','Void Slate','Built','The End’s deepslate, blue-black, from about ten blocks below the surface. Cobbled, polished, bricks and tiles, each with stairs, slab and wall; cobbled smelts back to slate and crafts black dye.')}
${blk('scorched-stone','Scorched End Stone','Built','Rings of it round the perch; dragon fireballs and storm lightning scorch open End Stone. Dragon-proof, with bricks, stairs, slab and wall.')}
${shots([['void-slate','Void Slate and its stairs, slabs and walls'],['crusted-gradient','The Grove edge in the ground set, right to left: End Stone, Crusted End Stone, Pebbled Loam, Chorus Loam and Moss'],['crusted-close','Crusted End Stone’s amber plates beside Pebbled and Chorus Loam']])}`},
{ch:'ecosystem', title:'Three kinds of chorus', html:`
<h3>Three kinds of chorus ${st('Built')}</h3>
<p>Right-click a ripe bud with an empty hand and it pops one or two fruit and grows back. Each kind has its own plant, flower, fruit, Grove Sprout, litter and two tree shapes.</p>
${tb(['Kind','Where','Its fruit'],[
[I('chorus','Plain'),'Everywhere chorus grows','Vanilla’s'],
[I('stabilised-chorus','Stabilised'),'Near the Roost, and from hives','Teleports with intent'],
[I('unstable-chorus','Unstable'),'Hot pink to near-black, at domain edges and in dead domains. Its tips blink a block sideways now and then','Throws you 12 to 24 blocks in a random direction, then gives Unstable: the next hit blinks you away instead of knocking you back']])}
${blk('pith-joint','Pith trees and Pith Joints','Built','Bone meal a Grove Sprout and it grows into a chorus plant; four in a square grow a pith tree. Great trees have an amethyst core and a wide root flare; fork trees lean and split in two. Every branch tip ends in a Pith Joint with chorus on it.')}
${blk('driftberries','Driftvine and Driftberries','Built','Hangs from Pith Joints and branches, climbable, glowing faintly where it bears. Driftberries give 3 hunger and 6 seconds of Slow Falling, tame Vaulters and make light blue dye. Shears give string.')}
${blk('chorus-litter','Litter palette','Built','Each kind’s litter packs into a block and bricks, with stairs, slab and wall: fifteen blocks. Three litter of any kind make three paper.')}
`},
{ch:'ecosystem', title:'Chorus in game', html:`
${shots([['pith-trees','Great and fork trees of each kind'],['pith-joint-driftvine','Pith Joints with chorus on top and Driftvine below'],['unstable-chorus','Unstable trees and chorus'],['litter-palettes','The three litter palettes']])}`},
{ch:'ecosystem', title:'Breath Gel and materials', html:`
<h3>New materials, all from creatures ${st('Built')}</h3>
${blk('breath-gel','Breath Gel','Built','What a Grazer’s orb pops into now, in place of the Breath Bulb. Grazers give no Dragon’s Breath any more. It is the base of the Floating potions, breeds Grazers and Puffwisps, and eight of it grow a Brewer into an Ingestor.')}
${blk('potion-ascent','Potion of Floating','Built','Awkward Potion + Breath Gel: 45% less gravity a level and no fall damage, 3 minutes (8 with redstone, Floating II with glowstone). It ends Levitation.')}
${blk('gel-block','Breath Gel Block','Built','Nine gel. A soft pink jelly that glows, cancels all fall damage and bounces you back up at about 60% of your landing speed; sneak to land without a bounce.')}
${blk('grazer-flank','Grazer Flank','Built','Raw or cooked like mutton, one or two from a Grazer. The End now has meat.')}
${blk('wyrm-scale','Wyrm Scale','Built','Iridescent; what Wyrms shed and drop (with a few bones) instead of Phantom Membrane. One crafts into Phantom Membrane, four into leather, and it brews Slow Falling.')}
${blk('golden-chorus','Golden Chorus Fruit','Built','Eight gold around a chorus fruit. Eaten, it blinks you up to 8 blocks along your look and gives Absorption. At a spent altar it overcharges one food or potion (see End gear).')}
<p class="small">New dyes: magenta from Breathblooms, pink from living coral fans, light blue from Driftberries, black from Cobbled Void Slate.</p>`},
{ch:'ecosystem', title:'Margin, Shelf and Forest', html:`
<h3>${BI('margin')} First Margin</h3>
${blk('first-liquid','Sculk vein recession','Built','After a resummon, the First’s sculk veins recede one face at a time. The edge visibly moves both ways. No new block.')}
<h3>${BI('wastes')} End Wastes</h3>
<p class="small">No new blocks: the Wastes stay cold and sparse.</p>
<h3>${BI('crystal')} Crystal Shelf</h3>
${blk('shelf-bud','Shelf Crystal Buds','Built','Grow in stages only inside a natural Drift Crystal’s field. A full cluster drops a Shelf Crystal.')}
${blk('suspended-stone','Suspended End Stone','Built','Eight end stone around a Shelf Crystal. Stays where you place it inside a field, falls like sand outside: bridges and launch pads with no scaffolding.')}
<h3>${BI('kelp')} Void Kelp Forest</h3>
${blk('tendril-pod','Tendril Pods','Built','Dim teal pods on tendrils: light 4, 2 hunger, and the lure and breeding food for Drifters and Tear Frogs. Void Tendrils themselves become climbable.')}
${blk('tendril-mat','Tendril Mat','Built','Root-matted block on Forest islands, or four tendrils. Cuts fall damage by 80%, the End’s hay bale.')}
<h3>Void-tear pools</h3>
${blk('froglight-teal','Void Froglights','Built','Violet, teal and pale grey, from Tear Frogs eating small Tear Cubes; a frog’s colour follows where it lives. The End’s best natural light, no fuel.')}`},
{ch:'ecosystem', title:'Gravity', html:`
<h3>More gravity play ${st('Built')}</h3>
<p>Rowen (Dec 15): the low-gravity zones are “really fricking cool”. Gravity stays in bounded fields, never biome-wide.</p>
${blk('amethyst','Heart-powered Drift Crystals','Built','A placed Dragon Heart powers the nearest 3 placed Drift Crystals at half-size fields. Crystals go on any face, a redstone signal stills one, and player-built fields work inside domains too: a low-gravity pocket at home for floating builds and easy climbing.')}
${blk('shelf-bud','Any orientation, redstone switch','Built','Crystals go on floors, walls and ceilings. A redstone signal switches a field off: lifts, drop shafts, traps.')}
${blk('potion-ascent','Potion of Drifting','Built','Potion of Leaping + Shelf Crystal. Lighter gravity, no fall damage, longer jumps, in any dimension. A Brewer fed Shelf Crystal brews it directly.')}
${blk('potion-phase','Potion of Weight','Built','Drifting + Fermented Spider Eye. Heavier, resists knockback, shortens levitation: it keeps you on the island when shulkers try to throw you off.')}
${blk('portal','Inverted fields','Later','Crystals of the Inverted Shelf reverse gravity. Natural only, deep Wastes only.')}
<p class="small">Inside a field arrows, pearls and thrown potions arc flatter, and a ridden mount floats with you.</p>`},
{ch:'ecosystem', title:'Farms and interactions', html:`
<h3>Farms at a glance</h3>
${tb(['Farm','Output','Needs'],[
['Wyrm grove','Wyrm Scales (Phantom Membrane, leather), Wyrm eggs','An old live domain; Wyrms nest in big chorus crowns'],
['Breathbloom bed over a collector','XP, a small orb per bloom every 2 minutes','A live domain and Breath Moss'],
['Grazer pen','Breath Gel, Grazer Flank','A live domain or a Heart'],
['Driftvine under pith trees','Driftberries, string','Pith trees anywhere in the End'],
['Coral by a Grazer pen','Coral Dust; Bone Meal when bleached','A domain, then carry out'],
['Chorus farm','Fruit, Litter, wood, charcoal','Anywhere in the End'],
['Chorus hive','Chorus Fruit, Stabilised Chorus Fruit, Litter','A chorus plant within 8 blocks; no dragon needed'],
['Breathbloom bed','Grazer breeding without breath','A live domain'],
['Tear Cube and Frog pond','Three Void Froglights','Void tears'],
['Crawler sac room','String','A dark End cave'],
['Shelf buds','Shelf Crystal','A natural Drift field'],
['Ingestor','Copies of one seed a day, up to 8','A Brewer grown on 8 Breath Gel']])}
<p class="small">Every farm here is built.</p>
<h3>How the mobs join in</h3>
<ul>
<li><b>Breath Grazers</b> cruise high and swoop down to graze over Breathblooms and chorus flowers, and breed on a Breathbloom.</li>
<li><b>Wyrms</b> drift around large chorus crowns, so shed scales collect under the trees, curl up in small hollows to rest, and two that share a tree in an old domain lay an egg in its crown.</li>
<li><b>Tear Frogs</b> eat Endermites for XP, and now have tear pools of their own on the Grove and Wastes islands.</li>
<li><b>Puffwisps</b> lower the gravity of everything near them and lift small animals when they pulse.</li>
<li><b>The First</b> welcome bleached coral (a domain died; their space came back) and recoil from Breathblooms and living coral.</li>
<li><b>Void Drifters</b> follow and breed on Tendril Pods.</li>
<li><b>The dragon</b> keeps Breathblooms open while it lives, and cannot break Worn End Stone.</li>
</ul>
<p class="small">Food stays thin on purpose: the End is a place you bring food to, but Tendril Pods mean you won’t starve on a long trip.</p>`},
{ch:'wastes', title:'The First’s lands run on XP', html:`
<h2>Desolate, strange, and paid in XP</h2>
<p class="lede">Rowen (Dec 15): the First don’t have potions or the things to use them. Their lands run on XP. The Wastes need more creatures, stranger ones, and rougher ground.</p>
<ul>
<li><b>No potions in First villages.</b> The Tender role became the Gatherer.</li>
<li><b>XP is their economy.</b> The well takes Bottles o’ Enchanting for First Liquid. The Mender takes First Liquid, itself bought with XP at the well; the Gatherer carries stray XP to the well, so XP is something you see moving through the Wastes.</li>
<li>First Liquid stays: it is their own substance, not a potion.</li>
</ul>
<h3>Where the End Brewer lives ${st('Built')}</h3>
<p>A city creature (Rowen, Dec 15). Brewers grew in the cities’ brewing rooms from spilled potions and void tears. They stand caged in Domain Cities, where the ship’s brewing stand is now a caged Brewer, and run feral in Decaying Cities. A few feral ones also wander the Chorus Grove (Dec 16). A Brewer brews twice as fast inside a living domain, and one grown huge on Breath Gel becomes the Ingestor.</p>`},
{ch:'wastes', title:'Brewers and the Ingestor', html:`
<h3>Brewer handling ${st('Built')}</h3>
<ul>
<li><b>Emptying:</b> sneak and use an empty hand. A brew in progress is lost; clumps drop.</li>
<li><b>Budding:</b> feed a Brewer its own Brewer Residue and it brews itself: a small Brewer splits off, once a day. One city Brewer becomes a brewing setup at home.</li>
<li><b>In a living domain</b> a Brewer brews twice as fast. Feral ones flee; a lead or Chorus Fruit calms one.</li>
<li><b>Carrying one:</b> the Brewer’s Cage is craftable (iron bars over purpur slabs). Use an empty one on a calm Brewer and it goes into the item whole, brew and all; set it down anywhere and use it through the bars.</li>
</ul>
${ent('ingestor','The Ingestor','Sphere 3 · Passive','Built','A Brewer grown huge on Breath Gel: three blocks of dark violet churning sac on short legs. A few wild ones live near old Roosts, and a rare one wanders the Grove; a Brewer in a living domain or a Heart’s zone fed 8 Breath Gel grows into one. It no longer brews: seed it with one ingredient (Phantom Membrane, Coral Dust, Stabilised Chorus Fruit, Chorus Fruit, Void Tears, Shelf Crystal) and it grows a new copy every day, up to 8. Too big to leash. When the domain clears it shrinks back into a Brewer.','What it holds, and Brewer Residue.')}`},
{ch:'wastes', title:'The Lith', html:`
${ent('lith','The Lith','Sphere 2 · Passive','Built','A living slab of end stone, 5 blocks across, carrying two riders on a lane between islands. Void Drifters follow its shadow along the lane, and a Shellless Shulker that reaches one crawls into a pit and uses it as a shell. Rowen called it “a fantastic idea”.','End stone, its variant’s blocks and a lot of XP.')}
<h3>Strange interactions</h3>
<ul>
<li>Two Tear Cubes of the same size that touch merge into the next size up.</li>
<li>Seam Crawler hatchlings and small Tear Cubes are Tear Frog food.</li>
<li>The Gatherer works only near its village, never near a player and never on death drops.</li>
<li>The Wayfinder never walks you into a living domain.</li>
</ul>
<p class="small">The Onlooker, an XP-keeping eye for the Wastes, is designed but not approved: see the maybes chapter. Riders stand on a moving Lith now and are carried with it; it sways a little as it crosses and turns slowly, and a spawn egg makes one with a short lane of its own.</p>`},
{ch:'wastes', title:'Moorings and variants', html:`
<h3>The Lith: a ferry you can schedule ${st('Built')}</h3>
${blk('worn-end-stone','Lith Mooring','Built','A vanilla Lodestone set in a frame of Worn End Stone, so a Lodestone Compass links to it. Use the linked compass on a docked Lith: the end it is docked at stays, the other moves to that Mooring, if the line is clear and both ends stay within 256 blocks of the Lith’s home. Ring a bell within 8 blocks to call it; it finishes any crossing first. Something built across a lane stops it until the way is clear.')}
${blk('portal','Timetable by redstone','Built','While a Mooring has a signal, the Lith waits there: a daylight sensor, clock or button sets the schedule. A comparator reads 15 while it is docked, so stations can light up when it arrives.')}
${blk('dragon-scale','Killable','Built','100 health, armoured: only pickaxes deal full damage. It never fights back. Dying over the void it limps on to the nearer end before it crumbles, so it can’t drop riders. A lane grows a new Lith after 5 days.')}
<h3>Variants, from the biomes at its lane’s ends</h3>
${tb(['Variant','Look'],[
['Bare','Plain pitted end stone, the common one'],['Grove','A crown of small chorus'],['Shelf','Studded with amethyst clusters'],['Pooled','A crying-obsidian hollow on top'],['Kelp-trailing','Void Tendrils hanging underneath'],['Carved','Worn First carvings, near villages'],['Ruin-bearing','A broken purpur pillar stuck in it'],['Pocked','Craters and sheared edges, deep Wastes']])}
<p class="small">Eight variants (Rowen asked for 5 to 10), all on one GeckoLib model. Nobody owns a Lith. On a public server a Mooring belongs to whoever placed it: only they can point a Lith at it or hold it with redstone.</p>`},
{ch:'wastes', title:'Sculk and village buildings', html:`
<h3>First Liquid makes sculk ${st('Built')}</h3>
<p>The XP Altar repairs a Broken Rift Gate by eating eight sculk blocks within 6 blocks, and today runs dry. Rowen’s idea: sculk is First residue, so pour a bottle of First Liquid near an altar and it grows <b>Seeped Sculk</b> on up to 8 connected blocks: sculk with a faint First-violet sheen. One bottle, one repair’s fuel. Away from an altar the bottle does nothing, so nobody spreads sculk across the world. Seeped Sculk drops nothing, even with Silk Touch, and doesn’t charge the End Respawn Anchor. The liquid comes from the Void Well, some for Bottles o’ Enchanting and some free from its daily cloud, so a village gives a handful of repairs a day.</p>
<div class="strip">${I('first-liquid','First Liquid')}${I('xp-altar','Sculk at the altar')}${I('broken-portal','Gate repaired')}</div>
<h3>First villages get buildings ${st('Built')}</h3>
<h3>Real sculk, at the pace the First take XP ${st('Built')}</h3>
<p>Each village has a Sculk Catalyst in its well court. XP the First take in at the well (a Gatherer’s pour, an answered Bottle o’ Enchanting) blooms it, so real sculk spreads round the village and can be silk-touched. A sculk shrieker near a well calls the Wellkeeper, who phases beside it and watches whoever set it off; no Warden ever comes there.</p>
<p>Low carved end stone and obsidian, half sunk into the island: a Wellkeeper’s well court, a Mender’s alcove with a crying-obsidian bench, a Gatherer’s niche where gathered orbs glow, a Wayfinder’s marker stone whose End Rod points to the nearest Lattice Gate within 64,000 blocks, and low half-sunk shelters of end stone brick with open slab roofs. Every Lattice Gate stands inside a village, with its own camp of standing stones and sculk. No beds, farms or doors, since the First phase. Sculk veins run along their paths, and each First takes up the place that matches its role.</p>`},
{ch:'wastes', title:'Rougher terrain', html:`
<h3>The further from a dragon, the less the islands hold together ${st('Built')}</h3>
<p>Domains stay smooth. The Margin gets rougher edges. Wastes islands are sometimes <b>sheared</b> along a plane with one side shifted 2 to 6 blocks, slopes come out <b>stepped</b>, and some carry jagged <b>spires</b>, the big ones built into the island’s own terrain. The deep Wastes add <b>pocked</b> surfaces: craters with void-tear pools. Ground under structures is left alone.</p>
${fig('wastes','From a domain (left) out to the deep Wastes (right): smooth, rough-edged, sheared and spired, then pocked. A Lith ferries a rider with Drifters following below; the eye over the Hollow is the proposed Onlooker.','', 'tall')}`},
{ch:'wastes', title:'Baby mobs and the Elder Wyrm', html:`
<h3>Baby mobs</h3>
${tb(['Mob','Babies','What the baby adds'],[
['Breath Grazer',st('Built'),'Herd size reads domain age'],
['Void Drifter',st('Built'),'Babies of both fixed sizes; Tendril Pods also breed them'],
['Wyrm',st('Built'),'Eggs in a large chorus crown in an old domain, laid by two Wyrms sharing the tree; hatchlings show a healthy domain'],
['Chorus Crawler',st('Built'),'Nymphs hatch at the hive, half size and pale, and stay near it before they work'],
['Tear Frog','None','Fed Chorus Fruit or Tendril Pods, two make a new frog outright: no frogspawn, no tadpoles'],
['Seam Crawler',st('Built'),'Hatchlings from Crawler Sacs in the dark are Tear Frog food'],
['End Brewer',st('Built'),'Fed its own Brewer Residue it buds a small Brewer, once a day; Ingestors don’t bud'],
['The First','None','Rowen (Dec 15): no young First. Proposed instead: a Peeled led into a well would come out a full First (see the maybes)']])}
<p class="small">Tear Cubes have sizes, not babies. Shellless, Endermites, Motes and the Hollow don’t reproduce.</p>
<h3>The Elder Wyrm ${st('Proposed')}</h3>
<p>Not approved to build. A rare, larger Wyrm in old domains, the only ridable one: slow flight that hovers, for reaching the breath clouds, chorus crowns and Eyrie pillars while the dragon lives. Needs a living domain or a Heart’s zone. Tame it with Coral Dust while riding through a breath cloud; steer with a Breathbloom on a stick. It is the live-dragon path to the sky, as the Dragonwing Elytra is the kill path.</p>`},
{ch:'caves', title:'Under the islands', html:`
<h2>End caves</h2>
<p>Inside the big islands only: each cluster’s central island, the large satellites and the biggest Wastes islands. Small islands stay solid, so a cave is always somewhere you go into, never a hole that drops you out the bottom. Entrances are cracks in the island’s side and underside; the surface keeps its vanilla look. ${st('Built')}</p>
<ul>
<li><b>Shape:</b> tall narrow fissures and a few rounded chambers. No lava, no water. Small void-tear pools in the deepest chambers.</li>
<li><b>In the walls:</b> amethyst geodes shelled in end stone, and obsidian and Crying Obsidian veins. No ore, on purpose. Proposed: veins of <b>Pinstone</b> under domain islands (see the maybes chapter).</li>
<li><b>Old First carvings</b> on the deepest walls: lore only, no sculk, so sculk comes only from the First (their trails, and First Liquid poured at an altar).</li>
<li><b>Seam Crawlers</b> on the walls, hatched from Crawler Sacs in the dark. Light a cave with froglights and it is safe.</li>
</ul>
<p class="small">Noise caves in the island density function, so they stay thread-safe and can see how thick an island is.</p>`},
{ch:'caves', title:'A cave, cut open', html:`
${fig('cave','An island cut in half: fissures from the side, a geode, obsidian veins, Seam Crawlers on the walls, Crawler Sacs, a froglit corner and a void-tear pool at the bottom.','', 'tall')}`},
{ch:'vaults', title:'Vaults and keys', html:`
<h2>Every vault has a way in</h2>
${tb(['Vault','Where','How it opens','Status'],[
['Threshold Ruin vault','Overworld satellite','Trial Key from the Threshold Keeper',st('Built')],
['Eyrie Vault','In the Eyrie Spire’s pod','Dragon Scale from the kill',st('Built')],
[I('guarded-vault')+' Guarded Vault','Every Domain End City vault','Kill its guards: every shulker, shelled or Shellless, within 12 blocks',st('Built')],
['Top vault','The top room of each Domain City’s fat tower','Its guards are dead, like a Guarded Vault. The best table and a sure Void Enchantment. A hook waits for the Custodian',st('Built')],
[I('cracked-vault')+' Cracked Vault','Decaying cities, Dead Lattice rooms','By hand; the front panel hangs open so nobody hunts a key',st('Built')]])}
<p class="small">Each of the five has its own face, frame, glow and shape, not just a colour, and a Jade line saying what opens it. <b>Guarded:</b> violet purpur, a shulker-shell clamp with a magenta seam, louvred sides, chains while sealed. <b>Top:</b> purpur in a thick gold frame, an arched window under a crown, corner spikes and a spire, gold glow. <b>Cracked:</b> dull grey stone and faded purpur, a split shell, no glow, the lid pried up. <b>Eyrie:</b> obsidian and dragon-scale crimson, a dragon eye shut at rest and open violet when active, breath vents, two horns. <b>Ruin:</b> Void Slate bricks bound with verdigris copper, a keyhole lit aqua. Each vault’s loot can hold a rare Void book: 50% in the Eyrie Vault, 25% in a top vault.</p>
${shots([['vaults-guarded-top','Resting: Guarded, Top, Cracked, Eyrie'],['vaults-guarded-open','Active: the Guarded clamp and Top window light up'],['vaults-eyrie-ruin','Resting: Cracked, Eyrie with its eye shut, Ruin'],['vaults-eyrie-ruin-open','Active: the Eyrie eye opens, the Ruin keyhole glows']])}
<h3>The Guarded Vault</h3>
<p>A violet shulker-shell clamp with chains across its face. It stays sealed while any shulker, shelled or Shellless, is within 12 blocks (config); a click tells you how many guards are left. When the last is gone, the chains fall and it opens once per player, by hand. A guard that leaves or unloads stops counting, so no vault stays sealed for good. When the city decays it cracks into a Cracked Vault and remembers who has opened it. Shulker Shells go back to boxes and Rift Gates.</p>
<h3>The Custodian ${st('Proposed')}</h3>
<p>Designed, not approved to build. Reworked Dec 15 from a construct into a creature: a First that stayed in its city and was set rigid by stable space. It walks the tallest tower and keeps the top vault. Not a boss. Kill it and the top vault would open once for each player. When the domain dies it is not destroyed: it comes loose over the city’s decay and walks out as a Peeled, and the top vault cracks open with the rest. The full design is in the maybes chapter.</p>`},
{ch:'vaults', title:'Vaults in 3D', html:`
${pfig('vaults','Pick one: a Guarded Vault opening as its guards fall, the proposed Custodian in its tower, a decaying city’s Cracked Vault with cracked and Shellless shulkers, and the caged Brewer on an End ship.')}`},
{ch:'gear', title:'End gear: Overcharge', html:`
<h2>XP is the End’s currency for power</h2>
<p>Rowen turned down Dragonscale gear and an End ingot, and chose <b>Overcharge</b> at the spent Void Altars (Dec 15). No new material, ore or tier. ${st('Built')}</p>
<div class="strip">${I('xp-altar','Spent Void Altar')}${I('overcharged','Overcharged tool')}${I('void-enchantment','Void Enchantment')}</div>
<p>A city’s Void Altar does its one Void Enchantment and goes dark. Now the dark altar has a second job: hold a tool, weapon or armour piece and sneak-use the altar. Any number of levels works: it drains up to 30 (config, up to 50), and the charge scales with what you put in, so 15 levels give half of the full 500 uses (blocks mined, hits landed or taken). While charged:</p>
<ul>
<li>it spends uses instead of durability (after Unbreaking);</li>
<li>each allow-listed enchantment counts one level higher, Void ones included;</li>
<li>mining speed or attack damage +20%.</li>
</ul>
<p>${tip('Diamond Pickaxe',['eEfficiency VI','eFortune III','oOvercharged 412/500 · enchantments +1, 20% stronger'])} It shimmers with violet and gold bands in place of the enchantment glint, in hand, in frames and as worn armour, sheds gold and violet motes, and shows a thin charge bar. When the charge runs out it is the same item as before.</p>
<p class="small">One Overcharged item per player. Charge counts uses, not minutes. A Decaying City’s altar gives half the uses. Spent altars stand in places now: beside some End City vaults, in First village courts, in every Threshold Ruin’s vault room and in the Spire’s forecourt.</p>
${tb(['Config (voidAltars)','Default','What it does'],[
['overchargeDepth','1 (0–3)','Levels every enchantment counts above its own while charged'],
['overchargeMode','TEMPORARY','PERMANENT: a charge taken at the cap and used up leaves +1 on one enchantment'],
['permanentCap','2 (1–5)','In PERMANENT, the most levels above vanilla’s max']])}`},
{ch:'gear', title:'Overcharged food and potions', html:`
<h3>Golden Chorus Fruit ${st('Built')}</h3>
<p>Tools take XP; food and potions take a <b>Golden Chorus Fruit</b>. Sneak-use a spent altar holding a food or potion with a fruit in your inventory: one item is split off and overcharged, once. An overcharged food gives 6 extra saturation and 10 seconds of Regeneration; an overcharged potion’s effects go up a level (or last half again as long, by config), and its name turns gold.</p>
${shots([['overcharge-hand','An overcharged pickaxe in hand'],['overcharge-altar','A spent Void Altar in a city room']])}`},
{ch:'gear', title:'Homing and Pinning', html:`
<h2>Two End enchantments</h2>
<p>End-only: both come from End City vault books, and Pinning from Void Altar runes too, never a table or a villager. Each solves a problem only the End has. Rowen likes both (Dec 15). ${st('Built')}</p>
<div class="blk">${I('book-homing')}<div><h4>Homing I</h4><p>An item magnet for tools, swords, axes and tridents (thrown ones too). Drops from blocks you break and mobs you kill go straight to your inventory, or your feet if it is full. Nothing falls into the void. Works with Fortune, Looting and Silk Touch; XP drops as normal.</p><p>${tip('Homing',['eDrops come straight to you.'])}</p></div></div>
<div class="blk">${I('book-pinning')}<div><h4>Pinning I–III</h4><p>Swords, axes, bows, crossbows, tridents. A hit stops the target teleporting for 2 s a level: Endermen, the Peeled, Aberrants, shulkers, pearls, chorus, a Tear Cube’s shove. Flight isn’t teleporting, so dragons fly on. On the allow-list, so it can go to IV.</p><p>${tip('Pinning',['eHits stop teleporting for a moment.'])}</p></div></div>
<h3>Considered, not chosen</h3>
${tb(['Option','Why not'],[
['Deeper Void Enchantments at the Eyrie','Permanent power creep that rewards vault luck; a server can get it with overchargeMode PERMANENT'],
['An End ingot from cave ore','No (Dec 15): nothing that upgrades diamond or netherite'],
['Dragonscale armour and tools','Not today; never ruled out']].map((r,i)=>[r[0]+' '+st(i?'Later':'Dropped'),r[1]]))}`},
{ch:'gear', title:'Void books', html:`
<h2>Rare Void books ${st('Built')}</h2>
<p>Three more End enchantments, loot only: never from a table, a villager or a random roll. With Homing and Pinning they make the Void enchantments. A Void book in one hand and the item in the other, used on any Void Altar, spent or not, binds it for 3 levels with no anvil penalty; anvils take them too.</p>
<div class="blk">${I('book-voidstep')}<div><h4>Voidstep I</h4><p>Boots. Fall 8 blocks below the world’s floor and you blink back to the last solid ground you stood on, within 64 blocks. With no such ground it lifts you up with Slow Falling. Three minutes to recharge; 20 durability a save. The void tears still carry you to the Overworld: Voidstep answers the open void.</p></div></div>
<div class="blk">${I('book-starsight')}<div><h4>Starsight I</h4><p>Helmets and spyglasses. Overworld sky lights near your look are named under their figures, even unscanned ones; hold the look and their distance shows. A glance never counts as a scan.</p></div></div>
<div class="blk">${I('book-voidbane')}<div><h4>Voidbane I–III</h4><p>Swords and axes. Smite for the End: +2.5 a level against Endermen, Endermites, shulkers, Aberrants, the Peeled, Seam Crawlers, Shellless, Tear Cubes, Wyrms and Ingestors. Never dragons. Exclusive with Sharpness, Smite and Bane.</p></div></div>
<p class="small">Where they drop: Eyrie Vault 50%, top vault 25%, Threshold Ruin vault 15%, Domain City vault 8%, Decaying vault 5%. Tidebound was dropped from the list: the Anchored upgrade already brings back what falls into the void.</p>`},
{ch:'maybes', title:'Rowen’s verdicts', html:`
<h2>The maybes, settled</h2>
<p class="lede">On Dec 15 Rowen went through the ideas the plan had left as maybes. This chapter is the answer to each. Only the Vaulter has been built since (Dec 16, see Getting around); the rest is design only.</p>
${tb(['Idea','Verdict','Status'],[
['Crystal tempering','Cut. Interesting, but it would be bad to play',st('Dropped')],
['First-sight and the violet grade','Needs more design before it is useful; parked at the end of this chapter',st('Later')],
['A young First from a Peeled','A Peeled led into a Void Well comes out a full First',st('Proposed')],
['The Vaulter','Back as a chorus inchworm, and built on Dec 16',st('Built')],
['An End ore','No ore and no gear tier. Pinstone: a rock you mine and use as it is',st('Proposed')],
['The Custodian','A creature: a First the city finished corrupting',st('Proposed')],
['The Onlooker','Common in the Wastes, and an XP bank that covers your death',st('Proposed')],
['The Elder Wyrm','Unchanged',st('Proposed')],
['The Inverted Shelf','Unchanged; its specifics get a mock-up later',st('Later')]])}
<h3>A Peeled becomes a First ${st('Proposed')}</h3>
<p>Lead a Peeled to a village’s Void Well as today. It steps in, the well supercharges as built, and a full First steps out and joins the village, every time. It takes a role like any new villager. A village tops out at eight this way. Restoring a Hollow was the one way a village could grow; this is the second.</p>`},
{ch:'maybes', title:'Pinstone', html:`
<h2>Something to mine</h2>
${blk('worn-end-stone','Pinstone','Proposed','Rowen: a hard no on an End ore, but something worth mining is wanted. Pinstone is a rock. You mine it, it drops itself, and it works the moment you put it down. No ore block, no smelting, no ingot, nothing crafted from it.')}
<p>Dragons hold space still where they roost, and under an island that has had a dragon over it for ages some of the stone has taken that stillness in. It is matte, dark steel violet, and the particles near it hang in the air instead of drifting.</p>
<ul>
<li><b>Where:</b> veins of three to nine blocks in the End caves, thickest under a cluster’s central island, rare in the Wastes, absent in the deep Wastes. Iron pickaxe or better.</li>
<li><b>What it does:</b> nothing teleports within 6 blocks of a placed block, in or out. A redstone signal switches it off.</li>
</ul>
${tb(['Inside the field',''],[
['Endermen, Aberrants','Cannot teleport in, out or away'],
['Shulkers','Stay put when hurt'],
['Tear Cubes','Their shove does nothing'],
['Ender Pearls, Chorus Fruit','The pearl lands and you stay; the fruit is plain food'],
['The Custodian','Cannot blink'],
['Rift Gates, Lattice Gates, Tethers','Unaffected: portals are doors, not teleports']])}
<p><b>Uses:</b> an Enderman-proof room, farms where Endermen and shulkers hold still, a safe floor at an island’s edge, walls nobody pearls through. The First will not walk into its field: stability is what unmade them.</p>`},
{ch:'maybes', title:'The Custodian', html:`
${ent('custodian','The Custodian','Sphere 2 · Hostile, not a boss','Proposed','When the dragons came, most First caught in a domain came loose and stood up as Endermen. A few would not leave the cities they had just built, and stable space set them rigid. Purpur plates have grown over a First’s long frame, its head is fixed to one side, and one forearm has thickened into a slab. It walks the tallest tower of each living city and still keeps the vault.','XP. Its death opens the top vault.')}
<h3>One rule</h3>
<p>Keep your eyes on it and it is slow and armoured. Look away and it is on you, and open.</p>
<ul>
<li><b>Watched:</b> it walks slowly with its plates shut and takes 30% damage.</li>
<li><b>Unwatched:</b> it blinks to you, limbs first. For a second and a half its plates stand open and it takes full damage.</li>
<li><b>Pinning or Pinstone</b> stops the blink: safer, and three times as long.</li>
<li>Indoors, 80 health, no boss bar, no phases, no arena. Hurt it from where it will not follow and it heals.</li>
</ul>
<h3>When the domain dies</h3>
<p>It is not destroyed. It comes loose over the city’s ten days of decay and walks out of the tower as a Peeled, and a Peeled can be led to a well and returned as a First. Kill it for the vault while the dragon lives, or kill the dragon, wait, and walk it home.</p>`},
{ch:'maybes', title:'The Onlooker', html:`
${ent('onlooker','The Onlooker','Sphere 1 · Passive','Proposed','Rowen found the first Onlooker rare and not very useful. Now one is in view from most Wastes islands, and they drift in twos and threes in the deep Wastes. What one Onlooker has seen, all of them have seen, so anything one keeps for you any other can give back.','Only stray XP.')}
<ul>
<li><b>It keeps XP for you.</b> Sneak and hold its gaze for three seconds to pay levels in; hold it standing to take them back. Up to 50 levels, yours alone, from any Onlooker. The Relay keeps your items; this keeps your XP.</li>
<li><b>It covers your death.</b> Die in its sight and your whole XP bar goes to your ledger, not the few levels vanilla drops.</li>
<li><b>It warns you.</b> An eye that was on you and is now staring past your shoulder has seen something hostile within 16 blocks.</li>
<li><b>It can be kept nearby.</b> It stays a day within 32 blocks of where it was last paid, and Endermen leave the ground it watches.</li>
</ul>
<p class="small">Still true: stray XP drifts into it, it shadows a Hollow, killing it steals nothing, and it never enters a domain or goes near a First village.</p>`},
{ch:'maybes', title:'Ideas to expand on', html:`
<h2>Not ready yet</h2>
<p class="lede">Ideas Rowen likes that need more design before they are worth building.</p>
<h3>First-sight ${st('Later')}</h3>
<p>See the End the way the First do, in a violet grade, with hidden things showing. As written it cost a bottle of First Liquid for 90 seconds of hints about things you could find anyway. It needs:</p>
<ul>
<li><b>Things that are only there when you can see them:</b> phased First paths, doors and rooms that are solid only to someone in First-sight.</li>
<li><b>A source that fits how often it is used,</b> not a scarce potion with a short timer.</li>
<li><b>A decision on the Bearer,</b> the tall creature whose lights are the Void Motes.</li>
<li><b>A check against the stare rules</b> of Endermen, Custodians, Vaulters and Onlookers.</li>
</ul>
<h3>The violet grade ${st('Later')}</h3>
<p>The deep violet sky and dark olive stone from a mod clash on Rowen’s install. It is the look First-sight would use, so it waits with it. A violet deep-Wastes biome, or a sky that turns violet after a domain dies, could be built sooner if wanted.</p>`},
{ch:'bestiary', title:'Bestiary', html:`
${fig('beast','The bestiary’s models. Pick a creature to turn it over.', `<span class="pick" id="pick"></span>`, 'tall')}`},

{ch:'bestiary', title:'Sphere 1 · The Origin', html:`
<h3>Sphere 1 · The Origin</h3>
${ent('first','The First','Creature · Passive','Built','Wastes only, 2–5 around a Void Well, each in one of six roles. Limbs stretch toward a destination before the body follows. They leave sculk where they walk, colonise a cleared domain over days, and hunt only their own converted kin.','Sculk Catalyst, rarely. Killing one yields almost nothing and the village becomes less.')}
${ent('mote','Void Mote','Creature · Passive','Built','Tiny drifting lights near villages, wells and Tears. Bottle one: release it near the First for goodwill, shake it to point at First Liquid, burn it in a Respawn Anchor, or release it by a Hollow to steady it.','Nothing.')}
${ent('hollow','The Hollow','Creature · Passive','Built','A First that lost its well, drifting one way and coming apart. Steady it with Motes and lead it to a well to restore it, or witness it fade.','An Echo Shard, only from natural decay.')}
`},

{ch:'bestiary', title:'Sphere 2 · The Corruption', html:`
<h3>Sphere 2 · The Corruption</h3>
${ent('drifter','Void Drifter','Creature · Passive','Built','The End’s fish, drifting through void tears. The large one carries a player through the void without Overworld transport, ridden like a horse: steer with the keys, sprint, hold jump for a charged leap that throws you ashore. No saddle needed (a Chorus Saddle makes it faster and quicker to turn); a Chorus Fruit on a Stick still gives a burst. Catch small ones in a bucket. Lured and bred with Tendril Pods or Chorus Fruit, and it follows a Lith’s shadow.','Nothing.')}
${ent('crawler','Chorus Crawler','Creature · Passive','Built','Brought back by Rowen (Dec 15) as a colony animal that works chorus like bees work flowers. Hand-sized, many-legged, it walks and climbs the stalks and only phases over real gaps or when it flees. It clings and chews to feed, and hive Crawlers weave their plant into Stabilised Chorus. Not tameable and fetches nothing.','Killed full: 1 or 2 fruit of what it fed on, plus Chorus Litter.')}
${ent('peeled','The Peeled','Enderman variant · Conditional','Built','An Enderman alone in the deep Wastes, unwinding toward First. Leashed to a well, it steps in and supercharges it.','High XP, Echo Shard chance, Sculk Sensor.')}
${ent('aberrant','Aberrant Enderman','Enderman variant · Hostile','Built','A First caught in a resummoned domain. Other First mourn it, then hunt it.','Standard Enderman drops.')}
${ent('endermite','Endermite','Vanilla, changed · Hostile','Built','Feeds on travel residue. Crowds at degrading portals, chases thrown pearls.','Eye of Ender at 2–5%, scaling with Looting.')}
${ent('brewer','End Brewer','Sphere 2 · Passive','Built','A living brewing stand. Feed it one ingredient and it brews without the awkward base; take a sticky clump by hand or bottle it for longer duration. Caged in Domain City brewing rooms and on ships; feral in Decaying Cities and, a few, in the Chorus Grove, where a lead or Chorus Fruit calms it. Carry a calm one in a Brewer’s Cage. Twice as fast in a living domain. Fed 8 Breath Gel it becomes the Ingestor.','Brewer Residue.')}`},

{ch:'bestiary', title:'Sphere 3 · The Dragon Domain', html:`
<h3>Sphere 3 · The Dragon Domain</h3>
${ent('grazer','Breath Grazer','Creature · Passive','Built','Slow, mouth always open, filtering breath. It cruises 10 to 18 blocks up and swoops down to graze over Breathblooms and chorus flowers, then rises again; herds rest packed at a nest. Violet, lavender (common at the Margin) or rose-gold (near the Roost). Hit an orb to pop it into Breath Gel; it regrows while the Grazer feeds. Breeds on a Breathbloom.','Breath Gel and Grazer Flank.')}
${ent('wyrm','Wyrm','Creature · Conditional','Built','Wingless lesser draconics drifting at mid-height, looking round, stretching, preening, swooping low now and then, and curling up in small ground hollows to rest. Too close and they puff breath and move off. Hit one and it warns for a second, then hunts and bites for half a minute. They shed Wyrm Scales.','Wyrm Scales and a few bones on kill.')}
${ent('shadow','Wyrm-shadow Phantom','Phantom variant · Hostile','Built','Shadows cast by Wyrms; no insomnia needed. Weaker swoops. Tamed cats keep them away.','Phantom Membrane, reduced.')}
${ent('shellless','Shellless Shulker','Shulker variant · Hostile','Built','What a shulker becomes when space stops being reliable. Faster, no levitation bullet. Decaying Cities place them, beside shulkers with cracked shells.','Cracked Shulker Shell; two make a whole one.')}
${ent('dragon','Eyrie Dragon, one per cluster','New entity, own model · Boss','Built','One per Eyrie. Circles its Roost, flies patrols over its domain, replants Chain Posts, telegraphs its charge and fireball, roars at elytra, and rests curled on its perch hill. Its death clears the domain and lights every link. Calm until provoked: it rests on its perch, gets up to look round, and circles through a storm.','Heart, Head, Wings, 4–8 Scales, the Eyrie Vault; the egg on a first kill.')}
${shots([['wyrm-curled','A Wyrm curled at rest: one round coil, tail wrapped outside, head laid over the front'],['wyrm-curled-hollow','A Wyrm coiled in its hollow']])}`},

{ch:'bestiary', title:'Overworld and placed features', html:`
<h3>Overworld</h3>
${ent('keeper','Threshold Keeper','Construct · Hostile','Built','The satellite miniboss: end stone and chains, one Eye for a head. Three phases: at 60% it sheds its chains for a double sweep and the Chain Slam, at 25% it bares its Eye. Predictable and beatable in diamond gear; a thrown Eye staggers it. Leave its hall and it walks home and heals. Sinks into the floor when beaten.','Trial Key, 2 to 6 Chains, 4 to 10 End Stone.')}
<h3>Placed features</h3>
${ent('post','Chain Post','Placed feature','Built','Drags fall-flying players down below the clouds. Breakable; the dragon flies out and puts it back.','1 to 3 Chains.')}
${ent('tear','Dimensional Tear','Placed feature','Built','A vertical slash with something faint behind it. Walking through skips your coordinates briefly. One within ~2,000 blocks means a village.','None.')}
${ent('wellheart','Well Heart','Placed feature · Conditional','Built','Refills the Void Well over a day. Unmineable; when struck it shrieks: Darkness, the attacker phased away, the village gone for a day.','None.')}
${ent('coral','Domain Coral and Stabilised Chorus','Flora','Built','Coral glows with domain health and bleaches on clearance; its dust extends Ascent. Stabilised Chorus grows only in domains; its fruit teleports you with intent.','Living Coral, Coral Dust, Stabilised Chorus Fruit.')}`},

{ch:'bestiary', title:'Ecosystem creatures', html:`
<h3>New in the ecosystem plan</h3>
<p class="small">All built, with their own models (see Creature models). The Vaulter is in Getting around; the Lith and the Ingestor are in the chapter on the Wastes. The Custodian is designed, not approved (see the maybes).</p>
${ent('tearfrog','Tear Frog','Sphere 2 · Passive','Built','Frogs that came through a portal long ago: a round body of dark glass with the void inside, a big throat sac and three soft glowing sacs on its back. Violet in the Chorus Grove, teal in the Kelp Forest, pale elsewhere. They sit at void-tear pools, eat small Tear Cubes (leaving a Void Froglight), Seam Crawler hatchlings and Endermites (XP only).','XP only. Breeds on Chorus Fruit or Tendril Pods, straight into a new frog.')}
${ent('puffwisp','Puffwisp','Sphere 3 · Passive','Built','A translucent pale-violet gas sac with a glowing heart and five trailing tendrils, drifting a block a second over the Wastes, the Shelf and the Grove’s edge. Everything within 4 blocks gets Floating; whoever holds its lead gets Floating II, a slow safe fall, and it rides above their head. Every five seconds it pulses and lifts small animals. Breeds on Breath Gel; pops when it dies.','1 or 2 Breath Gel.')}
${ent('tearcube','Tear Cube','Sphere 2 · Hostile','Built','A hopping cube of void tears with a turning black core. Splits like a magma cube. Its hit can shove you 2 to 4 blocks sideways through open air, never through a wall or off an edge.','The smallest size sometimes drops a Bottle of Void Tears.')}
${ent('crawlerseam','Seam Crawler','Sphere 2 · Hostile','Built','A pale six-legged crawler on the walls of End caves. It moves in jerky bursts, waits at the top of fissures and drops on players. It will not enter light 10 or brighter. Crawler Sacs on cave walls hatch it in the dark.','String, 0 to 2: the End’s string farm.')}
${shots([['puffwisp','Puffwisps, lit from within'],['crawlers','Chorus Crawlers chewing by their hive'],['chorus-hive','The crafted Chorus Hive: a woven skep with its entrance']])}`},
{ch:'bestiary', title:'The First: roles', html:`
<h3>The First get roles</h3>
<p>One entity, six roles, like villager professions. Each role wears its own model pieces and texture, and Jade names it; all are still called the First. ${st('Built')}</p>
${tb(['Role','Look','What changes for you'],[
['<b>Wellkeeper</b>','Tallest, carries a bowl of First Liquid','Offerings only count while it stands at the well. If it dies or turns Aberrant, the well is quiet for a day'],
['<b>Mender</b>','Hands stained crying-obsidian purple','Repairs a Broken Rift Gate for one bottle of First Liquid instead of the altar’s eight sculk: the same price as seeping sculk at an altar, paid at the village'],
['<b>Gatherer</b>','Stooped, a green shimmer of XP orbs at its hands','Carries stray XP orbs about to expire (never near a player, never death drops) to the well; halves the well’s Bottle o’ Enchanting cooldown'],
['<b>Wayfinder</b>','Thin, restless, faces outward','Give it a Bottled Void Mote and it walks you to the nearest Lattice Gate'],
['<b>Mourner</b>','Dark-marked, stands apart','Leads the hunt when an Aberrant appears'],
['<b>Elder</b>','Longest limbs, motes around it; big villages only','Offerings in its village roll one step more generous']])}`},
{ch:'bestiary', title:'The First: roles', html:`
${fig('roles','The six roles side by side at a Void Well, left to right: Wellkeeper, Mender, Gatherer, Wayfinder, Mourner, Elder. The mod’s own role models are in the Creature models chapter.','', 'tall')}`},

{ch:'bestiary', title:'How they behave', html:`
<h2>How they behave</h2>
<p>Each creature is built around a behaviour a player can see and use.</p>
<ul>
<li><b>Breath Grazers</b> filter the breath clouds; a hit pops an orb into Breath Gel, and a lead keeps a farm.</li>
<li><b>Wyrms</b> shed Wyrm Scales, and warn for a second before they bite. Their shadows stay away from a tamed cat.</li>
<li>A <b>Hollow</b> can be saved: Void Motes slow it, a Void Well restores it.</li>
<li><b>Endermites</b> crowd a degrading portal, and sometimes drop an Eye.</li>
<li>The <b>End Brewer</b> brews from one ingredient, with no screen.</li>
<li>Resummon over settled First and one turns <b>Aberrant</b>. They mourn it, then hunt it.</li>
<li>Lead <b>the Peeled</b> into a Void Well and it supercharges.</li>
</ul>
<p class="small">Pick one under the film to watch it.</p>`},
{ch:'bestiary', title:'How they behave', html:`
${pfilm('beh','Seven creature behaviours, each a short film. Pick one; drag to turn the camera.')}`},

{ch:'models', title:'Creature models', html:`
<h2>Creature models</h2>
<p>Every creature in the mod has a finished model, texture and set of animations for GeckoLib. The pages that follow load the mod’s own files from main (PR 202, Dec 17), so what you see here is what the game draws. Drag a model to turn it and scroll to zoom; the bold buttons under it play each state the way the game chains it (idle into its variations, land into perch into take-off), and the row under a state drills into any one clip on a loop.</p>
<h3>In this chapter</h3>
<ul class="pr">
<li><b>Sphere 1 · Origin:</b> the First and its six roles, Void Mote, the Hollow.</li>
<li><b>Sphere 2 · Corruption:</b> End Brewer, Tear Frog, Tear Cube, Chorus Crawler, Seam Crawler, the Lith, Void Drifter, the Peeled, the Vaulter.</li>
<li><b>Sphere 3 · Dragon Domain:</b> Ingestor, Breath Grazer, Puffwisp, Wyrm, Wyrm-shadow, Shellless Shulker, the Eyrie Dragon.</li>
<li><b>Overworld:</b> the Threshold Keeper.</li>
</ul>
<p class="small">Twenty models, all in the mod. The Aberrant Enderman stays on the vanilla Enderman model, now with its own idles and a lurching walk drawn in code, and Endermites keep their vanilla model. With ETF installed, twelve mobs also get a pale and a deep colour variant and glow layers.</p>`},
{ch:'models', title:'Fresh animations', html:`
<h2>Every creature brought to life (Dec 16–17)</h2>
<p>A second pass took all twenty models to the standard of the best animation resource packs, as the mod’s own work. Every clip is now made by a script per creature (<code>scripts/models/&lt;creature&gt;_anims.py</code>), and a <b>life layer</b> runs on top of every clip in game: heads turn to look at you, chests breathe faster when the creature exerts itself, eyes blink, tails, tendrils and filaments lag and overshoot after turns, fliers bank into curves, and ears and antennae flick now and then. Walks and swims play at the speed the creature actually moves, so feet stay planted. The book shows the clips only; the life layer is code.</p>
${tb(['Creature','Clips','Highlights (PR)'],[
['Breath Grazer','25','uneven wingbeat, stretch, preen, loll, exhale; turns wired; blinking eyes (175)'],
['Void Drifter','17','body-wave swim, leap and fall, splash, dip (179)'],
['Wyrm','21','travelling-wave flight, coil then curl, scratch, shake, bite wind-up (183, 199)'],
['Wyrm-shadow','14','ray flight, circles both ways, climb, four glide idles (185)'],
['Void Mote','11','gyre, peer, play, startle; its lattice spins without unwinding (187)'],
['Puffwisp','12','jellyfish stroke, twirl, stretch, sink, inhale before a lift (191)'],
['Chorus Crawler','18','wave-gait walk, tetrapod scurry, turns, tap, settle (176)'],
['Tear Frog','16','planted hops, a fast hop, landing, croak and tongue (180)']])}`},
{ch:'models', title:'Fresh animations', html:`
${tb(['Creature','Clips','Highlights (PR)'],[
['Vaulter','15','inchworm walk with planted ends, a gallop when ridden (182)'],
['Seam Crawler','15','tripod burst, slow stalk, turns, freeze (184)'],
['Shellless Shulker','12','trot, bounding run, jelly squash, lid snap on a bite (192)'],
['Tear Cube','10','crouch before every hop, fall, wobbling land (197)'],
['The Lith','10','lagging chunks and kelp, docking thud, undock heave, crumble (202)'],
['The First','33','planted walk, a mannerism set for each of the six roles (177)'],
['The Hollow','12','drifting idles that return to rest, trailing legs (178)'],
['The Peeled','16','walk, run and led gaits with planted feet, flapping peels (181)'],
['Threshold Keeper','22','guard, vigil and keystone idles, stride, over its hand-made clips (186)'],
['End Brewer','15','peg-tripod waddle, flee by speed (189)'],
['Ingestor','13','four-beat walk, stamp, yawn (194)'],
['Eyrie Dragon','31','S-curved neck, staged wing folds, heavy landing, crouched take-off (196)']])}
<p class="small">Also new since PR 170: Crusted End Stone has glazed amber plates that read at a distance (188), the five vaults each look their own (190), End Rods have uses (Wayfinder stones, mote perches, Puffwisp roosts, spectral arrows; 193), the curled Wyrm is one round coil (199), the storm shows as a far wall from outside (205), and the Chorus Hive is a woven skep (212).</p>`},
{ch:'models', title:'The animation overhaul', html:`
<h2>The first overhaul (Dec 16, PR 160)</h2>
<p>On Dec 16 every creature but one got new clips: idle variations that take turns on a timer (the same on every player’s screen, no syncing), and active states for what it is doing. 79 clips were added across 17 existing models, and the Vaulter and Puffwisp arrived with 20 of their own.</p>
${tb(['Creature','Clips','New on Dec 16'],[
['Threshold Keeper','9 → 18','idle scan, idle chains, idle shift, combat stance, stalk, run, slam, glare, phase shift'],
['Wyrm','8 → 18','look around, stretch, preen, tail flick, curl, wake, swoop, anger, hunt, bite'],
['Breath Grazer','14 → 21','hover bob, cruise, swoop, graze, rise, orb flinch, breed'],
['Eyrie Dragon','26 → 31','perch breathe, perch look, perch wing stretch, perch tail sweep, perch roar'],
['Void Drifter','9 → 14','drift roll, drift yawn, drift filaments, swim, leap'],
['The First','13 → 17','idle halo, idle sway, idle hands, stalk'],
['End Brewer','9 → 13','idle look, idle stir, idle bubble, flee'],
['The Lith','5 → 9','drift roll, drift stir, drift tendrils, limp'],
['Seam Crawler','8 → 12','idle groom, idle taste, idle twitch, climb'],
['Shellless Shulker','7 → 11','idle look, idle curl, idle shiver, cling'],
['Tear Cube','3 → 7','idle wobble, idle swirl, idle settle, hop'],
['Void Mote','4 → 8','drift pulse, drift spin, drift flutter, follow']])}`},
{ch:'models', title:'The animation overhaul', html:`
${tb(['Creature','Clips','New on Dec 16'],[
['Chorus Crawler','9 → 12','chew, weave, groom'],
['Tear Frog','8 → 11','look, sac puff, eat (and a new model)'],
['Ingestor','8 → 11','idle look, idle swirl, idle gulp'],
['The Hollow','7 → 10','drift reach, drift look, drift curl'],
['The Peeled','10 → 13','idle look, idle pick, idle twitch'],
['Vaulter','new, 11','idle, walk, charge, leap, glide, land, eat, refuse, sit, hurt, death'],
['Puffwisp','new, 9','idle, idle pulse, idle curl, drift, tethered, pulse, breed, hurt, pop'],
['Wyrm-shadow','8, unchanged','It is a Phantom variant and kept its clips'],
['Aberrant Enderman','code only','four idles, a lurching walk and reaching arms on the vanilla Enderman model']])}
<p class="small">Old clips that only existed in the files now play too: the Hollow’s restore and fade away, the First’s attack and convert. The Keeper’s slam and glare finally have telegraphs of their own (new clips). Transitions blend over 3 to 8 ticks.</p>`},
mobPage('the-first', 'The First', 'Sphere 1 · Origin', 'Limbs reach toward where it is going before the body follows. Watch <i>stretch walk</i>, <i>mourn</i>, the <i>offering</i> at a well, and <i>phase out</i> and back. New: three idles (<i>halo</i>, <i>sway</i>, <i>hands</i>) and <i>stalk</i>, when it hunts an Aberrant. The next six pages show the same model in each role’s pieces and colours.', 'https://claude.ai/artifact/A2djQbxrTYnoGmPQ3CkMQH'),
mobPage('the-first@wellkeeper', 'The First: Wellkeeper', 'Sphere 1 · Origin · role', 'The tallest, carrying a bowl of First Liquid. Offerings only count while it stands at the well; if it dies or turns Aberrant, the well is quiet for a day.'),
mobPage('the-first@mender', 'The First: Mender', 'Sphere 1 · Origin · role', 'Hands stained crying-obsidian purple. For one bottle of First Liquid it mends a Broken Rift Gate.'),
mobPage('the-first@gatherer', 'The First: Gatherer', 'Sphere 1 · Origin · role', 'Stooped, with a green shimmer of XP at its hands. It carries stray orbs about to expire to the well and halves the well’s rest between Bottles o’ Enchanting.'),
mobPage('the-first@wayfinder', 'The First: Wayfinder', 'Sphere 1 · Origin · role', 'Thin and restless, facing outward. Give it a Bottled Void Mote and it walks you to the nearest Lattice Gate, never through a living domain.'),
mobPage('the-first@mourner', 'The First: Mourner', 'Sphere 1 · Origin · role', 'Dark-marked, standing apart. When a kinsman turns Aberrant it leads the hunt.'),
mobPage('the-first@elder', 'The First: Elder', 'Sphere 1 · Origin · role', 'Longest limbs, a halo of motes, only in big villages. Offerings in its village roll one step more generous.'),
mobPage('void-mote', 'Void Mote', 'Sphere 1 · Origin', 'A bright core in a small turning lattice, with three sparks circling it. It goes into a bottle, comes back out, and fades if left alone. New: it <i>pulse</i>s, <i>spin</i>s and <i>flutter</i>s while it drifts, and <i>follow</i>s on a lead.', 'https://claude.ai/artifact/RQYvwU3jh6SgWMMLR9be7m'),
mobPage('hollow', 'The Hollow', 'Sphere 1 · Origin', 'A First that lost its well, coming apart as it drifts. Motes <i>steady</i> it, a well can <i>restore</i> it, or it will <i>fade away</i>. New: it <i>reach</i>es, <i>look</i>s and <i>curl</i>s as it drifts.', 'https://claude.ai/artifact/QPD2fWgd1PwMC4AoDypPWQ'),
mobPage('end-brewer', 'End Brewer', 'Sphere 2 · Corruption', 'A living brewing stand. Feed it, watch it brew, then take the sticky clump. The potion is painted near-white so the game tints it the brew’s colour. New: idles that <i>look</i>, <i>stir</i> and <i>bubble</i>, and a fast <i>flee</i> when feral.', 'https://claude.ai/artifact/YHN5sJMKyxAHxF2F7KyTsS'),
mobPage('ingestor', 'Ingestor', 'Sphere 3 · Dragon Domain', 'A Brewer grown huge on Breath Gel: a heavy glass sac on four thick legs, its liquid tinted with the culture it grows and the seed turning inside. The four-lipped mouth opens to <i>feed</i>; it <i>cultivate</i>s, <i>give</i>s its stock and can be <i>pour</i>ed out. New: it <i>look</i>s round, <i>swirl</i>s and <i>gulp</i>s at rest.'),
mobPage('tear-frog', 'Tear Frog', 'Sphere 2 · Corruption', 'Remodelled on Dec 16: a round body of dark glass, a sagging belly, a wide flat head with domed glowing eyes, a big throat sac and three soft sacs on its back. It <i>leap</i>s between pool rims, <i>croak</i>s with its sacs answering, takes small Tear Cubes and Endermites with its <i>tongue</i> and gulps them (<i>eat</i>). New: <i>look</i> and <i>sac puff</i>. Violet; the next page is teal.'),
mobPage('tear-frog@teal', 'Tear Frog, teal', 'Sphere 2 · Corruption · Kelp Forest', 'The same frog in the Void Kelp Forest’s teal. A pale one lives everywhere else.'),
mobPage('tear-cube', 'Tear Cube', 'Sphere 2 · Corruption', 'A translucent cube of void tears round a slowly turning black core, dripping. In game it stretches as it hops, like a magma cube, and comes in three sizes. New: it <i>wobble</i>s, <i>swirl</i>s and <i>settle</i>s at rest and <i>hop</i>s in the air.'),
mobPage('chorus-crawler', 'Chorus Crawler', 'Sphere 2 · Corruption', 'A hive creature in a popped-chorus husk, its joints glowing faintly violet, no eyes to speak of. It <i>tend</i>s chorus, <i>climb</i>s stalks, and its abdomen swells when it carries a load. New: it <i>chew</i>s a stalk to feed, <i>weave</i>s it into Stabilised Chorus with its abdomen curled under, and <i>groom</i>s. Nymphs <i>hatch</i> half size and pale.'),
mobPage('seam-crawler', 'Seam Crawler', 'Sphere 2 · Corruption (End caves)', 'A flat body the colour of end stone in shadow on six long legs jointed twice, with a row of faint violet slits for eyes. It moves in bursts and <i>freeze</i>s between them, <i>leap</i>s or drops from a wall, and <i>spin</i>s a sac while it waits. New: it <i>groom</i>s, <i>taste</i>s the air, <i>twitch</i>es and <i>climb</i>s walls.'),
mobPage('lith', 'Lith', 'Sphere 2 · The Wastes', 'A living slab of pitted end stone five blocks across, drifting its lane between islands, crying obsidian seams breathing along its flanks. Shown with a Grove crown; each lane gives it its own (crystal, a crying pool, trailing tendrils, First carvings, a purpur ruin or craters), all on this one model. It <i>drift</i>s, <i>dock</i>s against a shore, and <i>crumble</i>s when brought down. New: it <i>roll</i>s, <i>stir</i>s and trails its <i>tendrils</i> while crossing, and <i>limp</i>s when hurt.'),
mobPage('void-drifter', 'Void Drifter', 'Sphere 2 · Corruption', 'A glass-bodied fish: a dark core and pink star flecks show through the shell, with rippling side membranes and a ring of eyes under the jaw. The large one can be <i>ridden</i>, and it <i>boost</i>s when steered. New: it <i>roll</i>s, <i>yawn</i>s and ripples its <i>filaments</i> as it drifts, <i>swim</i>s when hurrying and holds a <i>leap</i> pose in the air.', 'https://claude.ai/artifact/MZKuWqYt2EFK884Mi9nYuk'),
mobPage('vaulter', 'Vaulter', 'Sphere 2 · Chorus Grove', 'New on Dec 16: the chorus inchworm mount. It <i>walk</i>s as an inchworm, gathers into a <i>charge</i> arch, <i>leap</i>s straight, <i>glide</i>s and <i>land</i>s, <i>eat</i>s, <i>refuse</i>s food under a stare and <i>sit</i>s when told to stay. In game its spine nubs light with the charge.'),
mobPage('peeled', 'The Peeled', 'Sphere 2 · Corruption', 'An Enderman unwinding toward First. It <i>stretch</i>es and glimpses sideways, follows a lead, and steps into a Void Well to supercharge it (<i>step in</i>). New: it <i>look</i>s, <i>pick</i>s at itself and <i>twitch</i>es.', 'https://claude.ai/artifact/2ZfWdQUwKhbJJpXApTVj4o'),
mobPage('breath-grazer', 'Breath Grazer', 'Sphere 3 · Dragon Domain', 'Slow and open-mouthed, filtering the dragon’s breath. Twenty-one animations, from <i>feed</i> and <i>rest drift</i> to the <i>pop</i> when an orb is struck. New: <i>hover bob</i>, <i>cruise</i>, the <i>swoop</i> down to <i>graze</i> and <i>rise</i> again, <i>orb flinch</i> and <i>breed</i>. Violet; the next page is rose-gold.', 'https://claude.ai/artifact/QCoJtLW8s2SZqQ9rMfYn6e'),
mobPage('breath-grazer@rose_gold', 'Breath Grazer, rose-gold', 'Sphere 3 · Dragon Domain · colour', 'One in twenty Grazers, one in four near the Roost. Lavender is the third colour, most common at the First Margin.'),
mobPage('puffwisp', 'Puffwisp', 'Sphere 3 · Wastes, Shelf, Grove edge', 'New on Dec 16: a gas sac with a glowing heart and five tendrils. It <i>drift</i>s leaning with its tendrils streaming, pulls taut when <i>tethered</i>, <i>pulse</i>s to lift small animals, and <i>pop</i>s when it dies. Idles: <i>idle pulse</i> and <i>idle curl</i>.'),
mobPage('wyrm', 'Wyrm', 'Sphere 3 · Dragon Domain', 'A long wingless dragon with soft horns, cheek frills and a breath pouch in its throat. It puffs a <i>burst</i> of breath and can <i>shed</i> a Wyrm Scale. New, the most of any creature: idles (<i>look around</i>, <i>stretch</i>, <i>preen</i>, <i>tail flick</i>), the <i>swoop</i>, resting (<i>curl</i>, <i>wake</i>) and its temper (<i>anger</i>, <i>hunt</i>, <i>bite</i>).', 'https://claude.ai/artifact/XiPJsAUrGvKd6z3bZwMFzT'),
mobPage('wyrm-shadow', 'Wyrm-shadow', 'Sphere 3 · Dragon Domain', 'The shadow a Wyrm casts, hunting on its own. It glides, circles and swoops, and recoils from a tamed cat.', 'https://claude.ai/artifact/13nQbynAxWtcSRbZfAXh3U'),
mobPage('shellless-shulker', 'Shellless Shulker', 'Sphere 3 · Dragon Domain', 'A shulker that left its shell. The old lid opens as a biting mouth, and it can walk, leap and squeeze out of a cracked shell. New: it <i>look</i>s, <i>curl</i>s and <i>shiver</i>s, and <i>cling</i>s inside a Lith’s pit.', 'https://claude.ai/artifact/QixHV5agUnTQyU5LisLjs4'),
mobPage('cluster-dragon', 'Eyrie Dragon', 'Sphere 3 · Dragon Domain', 'The dragon of each Eyrie: void-black scales, purpur plates down the spine, shingle wings that fold in stages along its flanks, and a glowing heart behind breastplates that open when a crystal heals it. New in the mod: <i>bank left</i> and <i>right</i>, <i>fly lazy</i>, <i>soar</i>, the <i>charge windup</i> tell, and its rest: <i>lie down</i>, <i>rest curled</i> with its head under a wing, and <i>wake up</i>. New: what it does when it gets up on its perch: <i>perch breathe</i>, <i>perch look</i>, <i>perch wing stretch</i>, <i>perch tail sweep</i> and a <i>perch roar</i> to the sky.', 'https://claude.ai/artifact/XcaLgsduCY9a2x27HoLVtz'),
mobPage('threshold-keeper', 'Threshold Keeper', 'Overworld · Threshold Ruins', 'The satellite miniboss: end stone and chains, one Eye for a head. It pulls its chains, sweeps, goes <i>vulnerable</i> when a thrown Eye staggers it, and sinks into the floor when beaten. New: three idles (<i>scan</i>, <i>chains</i>, <i>shift</i>), a <i>combat stance</i>, <i>stalk</i> and <i>run</i>, and telegraphs for its <i>slam</i>, <i>glare</i> and <i>phase shift</i>.', 'https://claude.ai/artifact/PdjibmkEw2kAo4TAcrGyiw'),

{ch:'lore', title:'Lore', html:`
<h2>The story is never told; it is accumulated</h2>
<p>Three eras, three architectures. First geometry is phased and impossible, purpur is heavy and stable, dragon-era things are organic. The eras must never blur.</p>
<h3>First, the Origin</h3>
<p>The First lived at wells of their own liquid where space was unreliable, and were fine with it. They grew sculk the way we leave footprints.</p>
<h3>Then the dragons</h3>
<p>Dragons stabilised reality wherever they roosted. For the First it was a slow catastrophe: wells decayed to void tears and they began to lose their shape. Before they finished, they built. The purpur cities are their last work, heavier than their old geometry because they were building in stable space for the first time; the ships carried them between islands under a sky suddenly full of dragons. Then they lost themselves. Endermen are what they became.</p>
<h3>The escape</h3>
<p>Some First reached the Deep Dark and built the Ancient Cities, each with a portal home at its center. It half-worked: the portals reach only the Dead Lattice. The Ancient Cities are tombs of an attempt; the Warden is residue given shape.</p>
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
['Dragon egg, End crystals','Trophy and compass; crystals heal the dragon and spill XP as they do'],
['End gateways','Replaced by the Eyrie’s links'],
['The End Poem','No longer plays on leaving the End; it belongs to your first passage through an Eyrie link after a kill (not built yet)']])}`},

{ch:'lore', title:'The Sift', html:`
<h2>The Sift, Mojang’s next dimension</h2>
<p>Shown at Minecraft Live on Sep 26, 2026 and due in Java in 2027: a pastel pink dimension with shifting tides, hazardous blocks, red sculk flora, and a portal found deep underground. How it is entered has not been shown. The mod uses it five ways.</p>
<ul class="pr">
<li><b>The lore points at it without naming it.</b> The End was the First’s home; the Ancient City frames were their door onward, and the Sift’s red sculk reads as First residue changed by souls.</li>
<li><b>The Ancient City’s central frame is never touched.</b> The Dead Lattice uses a side frame beside it.</li>
<li><b>The hierarchy keeps a slot</b> at Overworld tier, 1:1, with its own tuning material and a pink sky colour, empty until the Sift exists.</li>
<li><b>Tides as a rule:</b> the domain’s breath cloud rises and falls with the moon.</li>
<li><b>Tone by contrast.</b> The Sift will be whimsical and crowded, so the End is the austere one.</li>
</ul>
<p class="small">The mod stays on NeoForge 1.21.1; a port waits until the Sift’s entry is known.</p>`},

{ch:'sound', title:'Sound and music', html:`
<h2>Silence is a resource</h2>
<p>The design allows almost no words, so tone lives in sound. Every zone has a sound you can know with your eyes closed, nothing is loud outside the Roost and the fight, and every sound starts from a vanilla one so it belongs. Every sound has a subtitle. ${st('Built')}</p>
${tb(['Zone','Music'],[
['Living domain','The domain theme, rare: low strings over the vanilla End drone'],
['The Roost and the fight','None while the dragon rests; the fight has its own track'],
['Cleared domain, First village','Silence'],
['The Wastes','Very rare, sparse piano'],
['The Lattice','Nothing at all, except a hum that rises with speed and a chime when a gate locks']])}
<ul>
<li>Every creature has its own sound events, each a re-pitched vanilla sound one resource pack can replace.</li>
<li>Rift Gates have their own place and recall sounds: a reel-in snap at the Anchor, a dull click from a Severed Tether.</li>
<li>A goat horn blown in the End echoes back twice through the void, lower and quieter.</li>
<li>Chorus wood knocks hollow, like bamboo.</li>
<li>Every new block has its own sound set (Dec 16): Void Slate as deepslate, the loams as rooted dirt, Scorched End Stone as basalt, Breath Gel as honey and slime, Scale Piles as clinking pottery, the Brewer’s Cage as a rattled copper grate.</li>
<li>Each biome has its own mood sound; the Margin, the Shelf and the Kelp Forest got low loops, while the Wastes stay near silent. The Eyrie’s island adds far growls, wingbeats and chains.</li>
<li>Weather is heard: a storm’s low bed and far rumbles, the Hush’s one soft muffle and then silence, Ember Fall’s crackle, a Mote Swarm’s chimes.</li>
</ul>
<p class="small">The three music tracks are first-pass tracks synthesized from code, not recordings; replacing three files swaps them. Music off in the config gives vanilla’s End music. Every new sound this round is a re-pitched vanilla one, so the pack grew by no audio at all.</p>`},

{ch:'naming', title:'Naming', html:`
<h2>Names</h2>
<p>Every name is final. “The First” is kept for the race, and their things are named after what they are, since “First” as a modifier reads badly in compounds.</p>
${tb(['Thing','Name','Was'],[
['Dragon fight island','The Eyrie','Dragon Roost'],
['Its dragon','The Eyrie Dragon','Cluster dragon'],
['Inner zone around the perch','The Roost','—'],
['Player-built paired portals','Rift Gate: the placed Anchor and the carried Tether; a recalled old half is a Severed Tether','Phase Links'],
['Satellite structures','Threshold Ruins','Rift Outposts'],
['Cluster map','Cluster Chart','Dragon Roost Map'],
['First transit dimension','The Lattice','First Space'],
['First transit structure','Lattice Gate','First Hub'],
['Isolated dead pocket','The Dead Lattice','Dead First Space'],
['First pool','Void Well','—'],
['Grounding object','Chain Post','—'],
['The leaping mount','Vaulter (the body is called the Looper in the design notes)','—'],
['The balloon mob','Puffwisp','—'],
['The Eyrie’s tower','The Eyrie Spire','Eyrie Keep (a mock-up)'],
['Floating-forms biome','Cut','Balloon Fields, Still Reaches']])}
<p class="small">The vanilla stronghold portal keeps its name. Void Tears, the Draconic Compass and the potions keep theirs.</p>`},

{ch:'naming', title:'Compatibility', html:`
<h2>Compatibility</h2>
<p>Rowen’s calls (Dec 15): the mod must support JEI, REI, EMI and Jade and have a creative tab, and the other integrations are committed, not maybes. All are built. Each optional mod is a soft dependency: the mod runs the same without it.</p>
${tb(['Mod','What it gets'],[
['<b>Jade</b>','Rift Gate pickaxe tier, the Brewer’s potion, a First’s role, Breathbloom open or shut, Shelf bud growing or stopped, Lith lane and timetable, hive fill, Overcharge uses, a Wyrm’s mood, a Void Altar spent or not, a vault’s key, a cage’s Brewer, a saddle, and a line for every new block and creature'],
['<b>JEI</b>, <b>REI</b>, <b>EMI</b>','Information pages for every item, block and mob; Void Enchantments and Potion Clumps per kind; the Relay panel kept clear of their overlays'],
['<b>Creative tab</b>','Every End Overhaul item and block'],
['<b>Spyglass Improvements</b>','Its hotkey raises the Amethyst Spyglass; sky lights stay points through any zoom, and the plain spyglass names them too'],
['<b>Aileron</b>','The Dragonwing Elytra counts as an elytra: its flight physics, Cloudskipper and Smokestack, campfire launches'],
['<b>Curios</b> and <b>Accessories</b>','Charm slots for the Draconic Compass and Amethyst Spyglass; with Elytra Slot, the Dragonwing Elytra flies from the back slot and still burns in domains'],
['<b>Farmer’s Delight</b>','Cutting board recipes for the chorus wood, Chorus Bales and Domain Coral; Stabilised Chorus Fruit counts as fruit'],
['<b>Create</b>','Saw recipes for the chorus wood; millstone and crushing wheel recipes for coral, bleached coral and Chorus Bales; deployers count as players for drops'],
['<b>Quark</b>','Its variant chests no longer stop End Cities getting their vaults; the full smoke test passes with it loaded'],
['<b>ETF</b> (and EMF)','A bundled pack, on only with ETF: a pale and a deep variant and glow layers for twelve mobs'],
['End Remastered','Not supported: it replaces the same stronghold and Eye loop, so frames take vanilla Eyes only']])}
<h3>Server presets</h3>
${tb(['Setting','Private (default)','Public'],[
['Lattice Gates destructible','Yes','No'],['Recall while another player holds the Tether','Allowed','Refused'],['Dragon Heart removable from the pedestal','Yes','Only by that dragon’s killer'],['Communal Relay pool in domains','On','Off']])}
<p class="small">One config switch picks a preset; every value can still be set by hand. Every number in the design is a config value.</p>`},

{ch:'build', title:'How it was built', html:`
<h2>Seven milestones, then everything after</h2>
<p>The plan was built in order, each milestone testable on its own, so nothing waited on an unbuilt system. All seven are on main, followed by two playtests’ fixes, the ecosystem plan and the Dec 16 ecosystem build.</p>
<ol class="ms">
<li style="--n:5"><b>M0 Foundation ${st('Built')}</b><span>Lattice + registry, scaling, void tears, Dimensional Phase, positional frames</span></li>
<li style="--n:5"><b>M1 Clusters and entry ${st('Built')}</b><span>Clusters, satellite + Keeper + vault, End at 8×, arrival room, Chart</span></li>
<li style="--n:6"><b>M2 Rift Gates ${st('Built')}</b><span>Gate pairs, recall, tuning, repair at the altar, the sky</span></li>
<li style="--n:9"><b>M3 Dragons and domains ${st('Built')}</b><span>Per-cluster fight, clouds and Chain Posts, Roost, rewards, Destabilised, resummon, compass, Ascent</span></li>
<li style="--n:3"><b>M4 Cities and loot ${st('Built')}</b><span>Two city states, Void Enchantments and altars, Ender Relay</span></li>
<li style="--n:7"><b>M5 The First ${st('Built')}</b><span>Lattice Gates, Drifting Eye, villages and wells, Anchoring, Respawn Anchor, Dead Lattice</span></li>
<li style="--n:9"><b>M6 Ecology and biomes ${st('Built')}</b><span>Biomes, every creature, Crystal Shelf, sound, presets, Jade</span></li>
</ol>
<p class="small">Every change is its own pull request with game tests and a review by a separate agent; worldgen changes also run a dedicated server on several seeds, and visual ones a screenshot tour.</p>`},
{ch:'build', title:'After the milestones', html:`
<h2>After the milestones</h2>
${tb(['Batch','What it added','Status'],[
['First playtest (Dec 15)','No fight fog, grove haze lifted, fuller islands, the Lattice in seconds, the Eyrie Dragon’s look and rest, cities at the domain edge in amethyst, the Roost on a hill, the full-size exit portal (removed Dec 16), the Relay panel, Drifter riding, the alien void-tear sea, the sky through a spyglass',st('Built')],
['Cities and gear','Caged and feral Brewers, the Ingestor, Guarded and top vaults, cracked and Shellless shulkers, First architecture over decaying purpur, Overcharge, Homing, Pinning',st('Built')],
['The living End','Chorus trees and wood, hives, Breathblooms, coral fans, Kelp Forest tendrils and pods, Shelf buds, Suspended End Stone, gravity fields and potions, Tear Frogs and Tear Cubes, End caves and Seam Crawlers, rough Wastes and spires, sculk recession, the Lith',st('Built')],
['The dragon','Flight with banking and telegraphed attacks, patrols, perch cycle, posts replanted in person, breath trail, storm fog, Wyrm eggs',st('Built')],
['The First','Village buildings, Lattice Gates inside villages, six roles with their own looks, Mender, Gatherer, Wayfinder, coral offerings, Seeped Sculk',st('Built')],
['Polish','Every creature on a final model, sounds and music, Jade lines and info pages, JEI, REI, EMI, creative tab, balance pass, all the compat',st('Built')],
['Second playtest (Dec 16)','Grazer orbs, Drifter leap, Breathbloom range, storm clouds, void floor, sky constellations, nests on chorus stems',st('Built')],
['The ecosystem build (Dec 16)','Paired frames, sky names, Grove ground, three chorus types, Breath Gel, the Eyrie Spire, the resting dragon, weather, Lift Pads, the Vaulter, the Puffwisp, Void books, mounts and leads, sounds and sculk, new animations for every creature, then stability, coverage and a visual pass (PRs 145 to 170)',st('Built')],
['Visual polish (Dec 16–17)','Crusted End Stone reads at a distance, five distinct vaults, End Rod uses (Wayfinder stones, mote perches, Puffwisp roosts, spectral arrows), the Wyrm’s round curl, a far storm wall, the woven Chorus Hive (PRs 188 to 212)',st('Built')],
['Heal-spill XP','Crystal heals spill XP at the pillar',st('Planned')],
['The maybes, reworked','Pinstone, the Custodian, the Onlooker, a Peeled made whole, the Elder Wyrm: design only',st('Proposed')],
['Further out','Guarded Vaults in Dead Lattice rooms, caves and ruins; the Inverted Shelf; First-sight and the violet grade; Dragonscale gear',st('Later')]])}`},

{ch:'open', title:'What was cut', html:`
<h2>What was cut or put off</h2>
<div class="strip">${I('dragon-scale','Dragonscale gear (not now)')}${I('diamond','End ore (no)')}${I('void-enchantment','Crystal tempering (cut)')}</div>
${tb(['Item','Why','Status'],[
['Dragonscale armour and tools','Not now: the Dragonwing Elytra is enough and scales stay the Anchored upgrade. Rowen (Dec 15): not never, just not today.',st('Later')],
['An End ingot, ore or gear tier','Rowen (Dec 15): a hard no on anything that upgrades diamond or netherite. Overcharge is the End’s power path; Pinstone, a rock you mine and use as it is, is proposed in its place.',st('Dropped')],
['Crystal tempering','Rowen (Dec 15): interesting, but it would be bad to play. Void Enchantments and Overcharge cover power past max.',st('Dropped')],
['The vanilla Ender Dragon','Replaced by one Eyrie Dragon per cluster.',st('Dropped')],
['Still Reaches (and the Void Shard)','The floating-forms biome had no interaction; the shard had no job.',st('Dropped')],
['Tear Glass, Tear Seep, Drifter Roe','Plain glass already blocks the stare; bottling tears is End-only; small Drifters already spawn.',st('Dropped')],
['Void Lichen, Weathered End Stone, Brittle Chorus, Shelf Glass, Cracked End Stone Bricks','Flair with no use.',st('Dropped')],
['The deer-like Vaulter, then the three-legged one','Rowen didn’t like either body. The leaping mount came back as a chorus inchworm and was built on Dec 16.',st('Dropped')],
['The Breath Bulb','Replaced by Breath Gel; Grazers give no Dragon’s Breath now.',st('Dropped')],
['The dragon’s exit portal and the vault under the perch','Rowen: “the nest is not a portal”. The way home is the Spire’s 3×3 portal; the vault moved to the Spire.',st('Dropped')],
['Tidebound','The Anchored upgrade already returns what falls into the void; Voidbane took its place.',st('Dropped')],
['Rift Squall','Cut from the weather list.',st('Dropped')],
['Spatial Anchoring’s extended tier, the Hush column (the name now belongs to a weather), phased Enderman movement','No job the rest of the design needed; reasons in the decision log.',st('Dropped')]])}
<h3>What replaced vanilla</h3>
${tb(['Vanilla','Now'],[
['Ender Dragon and the origin fight','An Eyrie Dragon and its own fight in every cluster'],
['End gateways','The Eyrie’s Rift Gate links'],
['End City chests','Vaults: Guarded Vaults, a top vault, Cracked Vaults'],
['Brewing stand on End ships','A caged End Brewer'],
['End City ender chest','Ender Relay'],
['The ring of strongholds','Stronghold clusters with Threshold Ruins']])}`},

{ch:'open', title:'Resolved questions', html:`
<h2>Nothing is open</h2>
<p>Every open question was closed on Dec 14, 2026; the reasons are in the decision log.</p>
${tb(['Question','Decision'],[
['Cluster spacing','4,000 Overworld (32,000 End); 6,000 as a config option'],
['Endermen','Three seconds of staring before they take offence; a worn dragon head pacifies them'],
['Destabilised timers','Grazers 5 minutes, Wyrms 1 day, Ingestors and coral 2 days, shulkers 7 days, cities 10 days'],
['Rift Gate recipe','Ships enabled: Nether Star, two Lodestones, two Shulker Shells, four Crying Obsidian'],
['Well Heart retaliation','A shriek: Darkness, the attacker phased away, the village gone for a day'],
['Dragonwing Elytra','864 durability, 4× drain in a domain, membrane and scale repair'],
['Dragon Scale upgrade','Anchored: never lost to the void'],
['Eyrie Vault loot','A Rift Gate pair and a Drifting Eye, plus two rolls'],
['End Respawn Anchor','Recovery Compass, four Echo Shards, four Crying Obsidian'],
['Large chorus trees','World gen in Groves; the Chorus Crawler came back as a hive creature'],
['End power','Overcharge at spent Void Altars, plus Homing and Pinning; no ore, no gear tier'],
['The maybes','Settled Dec 15 and 16; see the maybes chapter'],
['Breath Gel to grow an Ingestor','8 (the doc left it open)'],
['The Spire’s five shulker boxes','Barrels, so nothing valuable is free before the fight'],
['The “Incubator”','Nothing by that name exists; read as the Wyrm Egg, no change made'],
['Names','Rift Gate, Lattice Gate, the Dead Lattice; Still Reaches cut'],
['The vanilla dragon','Cut; each cluster has its own Eyrie Dragon'],
['Screens','None, and every item gets a one-line tooltip. One exception came later, from the Dec 15 playtest: the Relay panel on the ender chest'],
['Existing worlds','Out of scope']])}`},

{ch:'open', cls:'back', title:'Settled', html:`
<h2>Settled, not reopened</h2>
<ul class="pr">
<li>The 8× scale.</li><li>A key lights one link; the kill lights all.</li><li>The Homing Tether.</li><li>Grounding from Chain Posts.</li><li>The domain registry over biome tags.</li><li>The Heart as resummon key, not consumed.</li><li>The egg as trophy and compass.</li><li>Lattice travel without moving the player.</li><li>Lattice Gates destroyable.</li><li>Offerings into the well, never from the inventory.</li><li>No GUIs, End City chests included.</li><li>Splash and lingering dimensional potions.</li><li>The void-tear ocean everywhere.</li><li>The ethereal ecology rule.</li><li>XP is the End’s power currency; no End ore.</li><li>The First keep their name in every role.</li>
</ul>
<div class="strip end">${I('dragon-heart')}${I('portal')}${I('drifting-eye')}${I('first-liquid')}</div>
<p class="small">Sources: the design (docs/ and docs/FULL-PLAN.md), the decision log, the research notes and the mod’s own code, config and models in the end-dimension-overhaul repository, as of main on Dec 16, 2026. Pages condense; the repository has the full text and every number.</p>`}
];

const chapters = [
['contents','Contents'],['state','Where it stands'],['philosophy','Design philosophy'],['first-session','A first session'],['scale','Scale and geometry'],['strongholds','Stronghold clusters and entry'],['travel','Getting around'],['domains','Dragon domains'],['dragon','The dragon'],['portals','Rift Gates and the sky'],['first','The First and the Lattice'],['void','The void, death and respawn'],['potions','Potions'],['cities','End Cities, loot, storage'],['structures','Structures'],['biomes','Biomes'],['ecology','Ecology'],['ecosystem','The living End'],['wastes','The Wastes and the XP economy'],['caves','Under the islands'],['vaults','Vaults and keys'],['gear','End gear'],['maybes','The maybes, reworked'],['bestiary','Bestiary'],['models','Creature models'],['lore','Lore and the Sift'],['sound','Sound and music'],['naming','Naming and compatibility'],['build','How it was built'],['open','Cut and resolved']];
window.BOOK = {pages, chapters};
}
