// Book content: the End Dimension Overhaul consolidated design (v2, 2026-10-01) set as pages.
{
const I = window.ICON, BI = window.BIOME;
const tb = (h, rows, c='') => `<div class="tw"><table class="${c}"><thead><tr>${h.map(x=>`<th>${x}</th>`).join('')}</tr></thead><tbody>${rows.map(r=>`<tr>${r.map(x=>`<td>${x}</td>`).join('')}</tr>`).join('')}</tbody></table></div>`;
const st = s => `<b class="st s-${s.toLowerCase().split(' ').pop()}">${s}</b>`;
const fig = (scene, cap, ctl='', tall='') => `<figure class="f3 ${tall}"><div class="v3d${tall==='hero'?' nolab':''}" data-scene="${scene}"><canvas></canvas><div class="lb"></div><span class="hint">Drag to turn · scroll to zoom</span></div>${ctl?`<div class="ctl">${ctl}</div>`:''}<figcaption>${cap}</figcaption></figure>`;
const pfilm = (scene, cap) => `<figure class="f3 tall"><div class="v3d" data-scene="${scene}"><canvas></canvas><div class="lb"></div></div><div class="ctl vc"><button type="button" data-act="play">Pause</button><input type="range" class="seek" min="0" max="1000" value="0" aria-label="Seek"><span class="tc">0:00</span></div><div class="ctl"><span class="pick"></span></div><figcaption>${cap}</figcaption></figure>`;
const pfig = (scene, cap) => `<figure class="f3 tall"><div class="v3d" data-scene="${scene}"><canvas></canvas><div class="lb"></div><span class="hint">Drag to turn · scroll to zoom</span></div><div class="ctl"><span class="pick"></span></div><figcaption>${cap}</figcaption></figure>`;
const mfig = (id, cap) => `<figure class="f3 tall mob"><div class="v3d" data-scene="mob:${id}"><canvas></canvas><div class="lb"></div><span class="hint">Drag to turn · scroll to zoom</span></div><div class="ctl"><span class="pick" aria-label="Animations"></span></div><figcaption>${cap}</figcaption></figure>`;
const MOBS = window.MOBS || {};
const mobPage = (id, name, where, body, url) => { const m = MOBS[id] || {anims:[], cubes:0}; return {ch:'models', title:name, html:`
${mfig(id, `<span class="small">${where}</span><br>${body} <span class="small">${m.cubes} cubes, ${m.anims.length} animations.${url ? ` <a href="${url}" target="_blank" rel="noopener">Open the full viewer</a>.` : ''}</span>`)}`}; };
const film = (scene, cap) => `<figure class="f3 tall"><div class="v3d" data-scene="${scene}"><canvas></canvas><div class="lb"></div></div><div class="ctl vc"><button type="button" data-act="play">Pause</button><input type="range" class="seek" min="0" max="1000" value="0" aria-label="Seek"><span class="tc">0:00</span></div><figcaption>${cap}</figcaption></figure>`;
const lbars = rows => { const mx = Math.log10(Math.max(...rows.map(r=>r[1]))*1.2); return `<div class="bars">${rows.map(r=>`<div class="br${r[3]?' hi':''}"><span class="bl">${r[0]}</span><span class="bt"><i style="width:${Math.max(2,Math.log10(r[1]*10)/ (mx+1)*100)}%"></i></span><span class="bv">${r[2]}</span></div>`).join('')}</div>`; };
const btn = (act, t) => `<button type="button" data-act="${act}">${t}</button>`;
const th = n => `<canvas class="th" data-thumb="${n}" width="128" height="128"></canvas>`;
const ent = (t, name, kind, s, body, drops) => `<div class="ent">${th(t)}<div><h4>${name} ${st(s)}</h4><p class="k">${kind}</p><p>${body}</p>${drops?`<p class="dr"><b>Drops.</b> ${drops}</p>`:''}</div></div>`;
const bars = rows => { const m = Math.max(...rows.map(r=>r[1])); return `<div class="bars">${rows.map(r=>`<div class="br"><span class="bl">${r[0]}</span><span class="bt"><i style="width:${Math.max(1.2,r[1]/m*100)}%"></i></span><span class="bv">${r[2]}</span></div>`).join('')}</div>`; };
const blk = (icon, name, s, body) => `<div class="blk">${I(icon)}<div><h4>${name} ${st(s)}</h4><p>${body}</p></div></div>`;
const web = rows => `<div class="web">${rows.map(([a,v,b,n]) => `<span>${a}</span><i>${v} →</i><span class="${n?'new':''}">${b}</span>`).join('')}</div>`;
const legend = `<div class="legend">${['Built','In progress','Planned','Proposed','Later','Dropped'].map(x=>st(x)).join('')}<span>Built: in the mod on main. In progress: an open pull request. Planned: approved, not started. Proposed: designed or recommended, not approved to build. Later: after the current content (compat is committed; Dragonscale gear is “not today”).</span></div>`;
const tip = (name, lines) => `<span class="tip"><span class="n">${name}</span>${lines.map(l=>`<br><span class="${l[0]}">${l.slice(1)}</span>`).join('')}</span>`;
const steps = rows => `<ol class="brew">${rows.map(r=>`<li>${I(r[0])}<span><b>${r[1]}</b><small>${r[2]}</small></span></li>`).join('')}</ol>`;

const pages = [
{ch:'cover', cls:'cover', html:`
<div class="cv">
 <p class="cvk">A design for Minecraft Java Edition · NeoForge 1.21.1</p>
 <h1>End Dimension Overhaul</h1>
 ${fig('domain','The Eyrie under its storm, ringed by satellite islands inside the dragon’s domain.','', 'hero')}
 <p class="cvb">The consolidated design, v2 · Oct 1, 2026, updated Dec 15, 2026 with the ecosystem plan and the first playtest · Rowen</p>
</div>`},

{ch:'contents', title:'Contents', html:`
<h2>Contents</h2>
<p class="lede">Every chapter of the plan, with 3D models you can turn, short films of how travel works, and drawings of the items, potions, creatures and biomes it adds. Turn pages with the corner tabs, arrow keys or a swipe.</p>
<p class="small">Every feature carries a status as of Dec 15, 2026:</p>${legend}
<ol class="toc" id="toc"></ol>`},

{ch:'new', title:'What’s new', html:`
<h2>What changed since the first playtest</h2>
<p class="lede">Rowen played the build on Dec 15, 2026. These are the changes that came out of it, and where each one stands.</p>
${tb(['Change','Status'],[
['<b>No more fight fog.</b> The dragon fight’s world fog is gone, and breath clouds show from 96 blocks away.',st('Built')],
['<b>Grove haze lifts.</b> The Chorus Grove haze that covered every Eyrie stays near the ground and fades out 24 blocks up.',st('Built')],
['<b>Fuller islands.</b> Small and ragged debris, stepping-stone islands from the Eyrie to each satellite, floating islets over the void.',st('Built')],
['<b>The Lattice in seconds.</b> Trips take seconds, not a minute (about 13 s to a typical gate), with hum, chime and crouch sound cues and no HUD. Hold crouch for 3 s to leave by the gate you came in.',st('Built')],
['<b>Aim at any star of a gate.</b> Look anywhere on a gate’s constellation, pitch included, to lock it. Gates are ringed so they read apart from plain stars, and a locked gate flares and chimes.',st('Built')],
['<b>Eyrie Dragon.</b> The cluster dragon has a name, and new flight, banking, charge wind-up, landing and curled-rest animations. It rests on its perch when nobody is near. Endermen no longer pick fights with it.',st('Built')],
['<b>Cities stay off the Eyrie.</b> End Cities start only on a satellite island at a domain’s outer edge, never on the Eyrie. Living Domain Cities are dressed in amethyst, which crumbles when the city decays.',st('Built')],
['<b>The Roost on a hill.</b> The dragon’s perch stands on a generated hill on the Eyrie’s main island.',st('Built')],
['<b>A full-size End portal</b> in the Eyrie arena: a vanilla-sized bowl around the perch post, empty while the dragon lives and lit when it dies. Kill rewards land on the rim.',st('Built')],
['<b>Relays and the ender chest.</b> The Relay is its own store of items with counts (personal, kept through death; communal per living domain), read from a panel beside the vanilla ender chest grid.',st('Built')],
['<b>Void Drifter rework.</b> Ridden like a horse on a full-grown Drifter: steer with the keys, sprint, and hold jump for a charged leap. A leap that comes down over land throws you ashore with a moment of Slow Falling. Its hitbox now matches the model.',st('Built')],
['<b>An alien void-tear sea.</b> The sea now has a floor of obsidian, amethyst and crying obsidian, and squat tear spires rise 5 to 20 blocks out of it, topped with amethyst and budding blocks: renewable End amethyst.',st('Built')],
['<b>First villages get structures.</b> A paved well court, up to four role places (Wayfinder stone, Mender’s alcove, Gatherer’s niche, a half-sunk shelter) joined by sculk paths, and a First camp at every Lattice Gate. The First don’t take the roles yet.',st('Built')],
['<b>Feeding sculk.</b> A bottle of First Liquid poured near an XP Altar grows Seeped Sculk, one repair’s worth of fuel for the altar.',st('Built')],
['<b>A breath layer you can see.</b> Two soft violet cloud sheets at the tide height over every living domain, seen from below and above. Grazers rise to graze it for long stretches, then rest packed at a nest.',st('Built')],
['<b>Frames return beside the real portal</b> at the ruin’s depth; potion clumps stack to 64; End Cities carry Ender Relays.',st('Built')],
['<b>The sky through a spyglass.</b> Lattice Gates spread up the sky by distance instead of bunching on the horizon, lights stay points through any spyglass, and Spyglass Improvements’ hotkey raises the Amethyst Spyglass.',st('Built')]])}`},
{ch:'new', title:'What’s new', html:`
${pfig('changes','The playtest changes in 3D. Pick one: the reworked Eyrie, where cities may stand, the Drifter rework, and leaving the Lattice.')}`},
{ch:'new', title:'The Relay and the ender chest', html:`
<h2>The Relay gets its own store</h2>
<p>The one deliberate exception to “no screens in the End” (Rowen, Dec 15). Relays in the world stay the way in: crouch and use to deposit. What changes is where it goes and how you take it back.</p>
<div class="relay"><div class="gr">${Array.from({length:27},(_,i)=>`<span class="sl">${[0,4,9,13,20].includes(i)?I(['diamond','pearl','amethyst','breath','echo-shard'][[0,4,9,13,20].indexOf(i)]):''}</span>`).join('')}</div><div class="rp"><b>Relay</b>${[['dragon-scale','Dragon Scale'],['first-liquid','First Liquid'],['coral-dust','Coral Dust'],['void-tears','Void Tears'],['mote','Bottled Mote']].map(([i,n])=>`<div>${I(i)}<span>${n}</span></div>`).join('')}</div></div>
<p class="small">Mockup. Left: the vanilla ender chest grid, unchanged. Right: the new Relay panel, a list of single items you can take out.</p>
<ul>
<li>The Relay is its own storage, separate from the ender chest inventory.</li>
<li>It stores kinds of item with counts, newest first, up to 1,728 items (config). Each player has a personal store, kept through death, which the panel shows; Relays inside a living domain share a communal one. The Ender Bundle reaches up to 1,152.</li>
<li>The panel opens beside any ender chest, so what you sent from the End can be picked up at home.</li>
</ul>
<p>${st('Built')} The server checks every click against the open menu.</p>`},
{ch:'new', title:'Dropped and replaced', html:`
<h2>What was dropped or put off</h2>
<div class="strip">${I('dragon-scale','Dragonscale gear (not now)')}${I('diamond','End ore (no)')}${I('void-enchantment','Crystal tempering (cut)')}</div>
${tb(['Item','Why','Status'],[
['Dragonscale armour and tools','Not now: the Dragonwing Elytra is enough and scales stay the Anchored upgrade. Rowen (Dec 15): not never, just not today.',st('Later')],
['An End ingot, ore or gear tier','Rowen (Dec 15): a hard no on anything that upgrades diamond or netherite. Overcharge is the End’s power path. Pinstone, a rock you mine and use as it is, is designed in its place.',st('Dropped')],
['Crystal tempering','Rowen (Dec 15): interesting, but it would be bad to play. Void Enchantments and Overcharge already cover power past max.',st('Dropped')],
['Tear Glass, Tear Seep, Drifter Roe','Plain glass already blocks the stare; bottling tears is End-only; small Drifters already spawn.',st('Dropped')],
['Void Lichen, Weathered End Stone, Brittle Chorus, Shelf Glass, Cracked End Stone Bricks','Flair with no use.',st('Dropped')],
['The deer-like Vaulter','Rowen (Dec 15) didn’t like its look. The leaping mount is back as a chorus inchworm; see the maybes chapter.',st('Dropped')],
['Still Reaches, Void Shard','Closed in the resolved questions: the biome name is cut, the shard had no job.',st('Dropped')],
['Chorus Crawler','Cut on Dec 14, then brought back by Rowen on Dec 15 as a chorus-hive creature (see the bestiary).',st('Proposed')]])}
<h3>What replaced vanilla</h3>
${tb(['Vanilla','Now','Status'],[
['Brewing stand on End ships','A caged End Brewer stands in its place','Built'],
['End City chests','Vaults; Guarded Vaults in Domain Cities','Built'],
['End City ender chest','Ender Relay','Built'],
['Ender dragon','Eyrie Dragon, one per cluster','Built']].map(r=>[r[0],r[1],r[2].split(' · ').map(st).join(' ')]))}`},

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
<p>The <b>Threshold Keeper</b> ${st('Built')} is a construct the stronghold builders left to guard their survey: end stone and chains animated by one Eye of Ender. Slow heavy melee, a telegraphed chain sweep, a chain pull at range that previews domain grounding, and a vulnerable window after the sweep. It drops the Trial Key; the vault takes it and ejects the Cluster Chart, a 32:1 map of the cluster. The 2×2 frame takes two to four Eyes.</p>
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
<li><b>Void Drifter</b>: ride it through the void tears like a horse, and leap ashore.</li>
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
<p>Posts are breakable: clear an area and it is free to fly in, until they are replanted: on a timer and on resummon today ${st('Built')}, by the dragon in person later ${st('Planned')}. When a domain clears they go inert and crumble. Range and density are the two balance levers. A grounded player crosses the void on a large Void Drifter, or pearl-hops between dense islands.</p>
<h3>Breath and the Roost</h3>
<p>Breath clouds generate slowly and can be bottled: farm dragon’s breath without killing anything. The Roost, 64–96 blocks around the perch, is the ecosystem at full strength: Grazer herds, Wyrms, coral on every surface, clouds thick enough to bottle by walking through, and an End storm of lightning on the pillars. The most dangerous and most valuable place in the cluster is the same place.</p>
<h3>Endermen</h3>
<p>Undecided. Recommended: eye contact becomes a few seconds of staring, and a worn or offhand dragon head makes Endermen ignore you.</p>`},

{ch:'dragon', title:'The dragon', html:`
<h2>A server should argue about whether to kill it</h2>
<p>Every cluster has its own dragon and its own fight. Vanilla’s fight is hard-wired to the origin, so the controller is rewritten per cluster: pillars, crystals, a boss bar scoped to the domain, perch, kill, resummon. The dragon entity stays vanilla. Its own patrol route and perch cycle, thickening breath and posts along its routes and replanting broken posts in person, is ${st('Planned')}. The living dragon gives services; the kill gives objects.</p>
<h3>What a living dragon gives</h3>
${tb(['Service','How',''],[
['Falling XP','Trails XP orbs while flying over the Roost',st('Accepted')],
[I('dragon-scale')+' Dragon Scales','One per perch cycle (5–8 min); an hour matches a kill',st('Accepted')],
['The Roost','Full density, the storm, breath to bottle',st('Accepted')],
['Heal-spill XP','Each crystal heal spills XP',st('Proposed')],
['Farms','Grazers, Wyrm scales, coral, intact Domain Cities',st('Accepted')]])}`},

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
<p>Smithing: End trims ship. Dragon Scales make the <b>Anchored</b> upgrade (an item can’t be lost to the void) ${st('Built')}. Dragonscale gear was dropped; End power comes from Overcharge instead.</p>
<h3>Ender Relay and Ender Bundle</h3>
<p>The ${I('ender-relay','Ender Relay')} generates in the Wastes and at village edges. Crouch + right-click deposits the held stack; right-click takes back the latest. Inside an active domain every Relay shares one pool; outside, it is personal. The Ender Bundle draws on the personal pool ${st('Built')}. The Relay keeps its own store of items with counts, read from a panel beside the ender chest grid ${st('Built')} (see What’s new).</p>`},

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
[BI('wastes'),'End Wastes','Everywhere between clusters; First habitat, Decaying Cities',st('Built')],
[BI('grove'),'Chorus Grove','Inside domains; stabilised near the Roost',st('Built')],
[BI('margin'),'First Margin','Domain edges; degrading wells',st('Built')],
[BI('kelp'),'Void Kelp Forest','Deep Wastes; Drifter habitat, tendrils hang from islands',st('Built')],
[BI('crystal'),'Crystal Shelf','Outer Wastes; crystals, low-gravity Drift fields',st('Built')],
[BI('reaches'),'Still Reaches','Outer Wastes; slow silent floating forms',st('Dropped')],
[BI('inverted'),'Inverted Shelf','Deep Wastes, rare; islands grow down from a ceiling',st('Later')]])}
<p class="small">Gravity biomes stay out of domains and past 1.0. The Crystal Shelf’s Drift fields are bounded volumes around natural crystals, and around placed crystals a Dragon Heart powers. New blocks for each biome are in the chapter The living End.</p>`},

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
<p>Frogs eat small Drifters for a Void Froglight; a Chorus Fruit on a Stick gives a ridden Drifter a burst; Brewers lead-link like llamas; tamed cats suppress Wyrm-shadows; an Echo Shard near a Warden causes a moment’s hesitation.</p>`},

{ch:'ecology', title:'Three biospheres', html:`
${fig('spheres','The three biospheres side by side: the First at their well; Endermen, Crawlers, Endermites and a Drifter in the void below; and the domain’s Grazers, Wyrm, coral and breath.','', 'tall')}`},
{ch:'ecosystem', title:'The living End', html:`
<h2>Almost nothing is just flair</h2>
<p class="lede">The ecosystem plan (Dec 15, 2026) adds blocks, flora and creatures from what the End already has, and ties each one to a mob. Rowen: “I like most everything there.” Its parts are marked Planned; the ones still waiting on a call are marked Proposed.</p>
<ul class="pr">
<li><b>Every block has a use.</b> Decoration with no job was cut.</li>
<li><b>No new crafting material and no new ore.</b> A chorus wood is fine.</li>
<li><b>Blocks say what they are</b>, look good and are useful.</li>
<li><b>Design from the ecosystem.</b> Tie blocks to mobs, and add a mob where a niche is empty.</li>
</ul>
<h3>The food web</h3>
${web([
[I('dragon-head','Cluster dragon'),'flies over',I('breathbloom','Breathblooms open'),1],
[I('breathbloom','Open bloom'),'fed to',I('breath','Grazers breed'),0],
[I('breath','Grazer breath'),'grows',I('coral-fan','Coral and fans'),1],
[I('bleached-fan','Bleached coral'),'grinds to',I('bone-meal','Bone Meal'),1],
[I('chorus','Chorus plants'),'drop',I('chorus-litter','Chorus Litter'),1],
[I('chorus-litter','Litter'),'makes',I('chorus-bale','Wood, charcoal, fuel'),1],
[I('chorus-hive','Chorus Crawlers'),'tend and stabilise',I('stabilised-chorus','Stabilised Chorus, no dragon'),1],
[I('tendril-pod','Tendril Pods'),'lure and breed',I('void-tears','Drifters, Tear Frogs'),1],
[I('tear-cube','Small Tear Cube'),'eaten by a frog',I('froglight-violet','Void Froglight'),1],
[I('crawler-sac','Crawler Sac'),'hatches',I('string','Seam Crawlers: string'),1],
[I('mote','Stray XP'),'drifts into',I('eye','The Onlooker'),1],
[I('amethyst','Drift field'),'grows',I('shelf-bud','Shelf Crystal Buds'),1]])}`},
{ch:'ecosystem', title:'The new blocks in 3D', html:`
${pfig('blocks','The new blocks and flora where they live. Pick one: the chorus wood, Breathblooms waking as the dragon passes, coral fans and bone meal, dragon-proof Worn End Stone, the Shelf, the Kelp Forest’s tendrils, and the frog-and-cube pools.')}`},
{ch:'ecosystem', title:'Chorus Grove', html:`
<h3>${BI('grove')} Chorus Grove, inside domains</h3>
${blk('chorus-litter','Chorus Litter','Planned','Carpet of half-popped fruit under chorus. Breaking any chorus plant drops it, so a chorus farm is a litter farm. Burns like a stick and composts. Chorus Crawlers drop it as they feed.')}
${blk('chorus-hive','Chorus Nest and Chorus Hive','Proposed','Nests grow on chorus in Groves with 2 or 3 Chorus Crawlers inside. A hive is six Chorus Planks around three Popped Chorus Fruit. Its Crawlers grow chorus faster, turn it into Stabilised Chorus even outside a domain, and fill the hive (levels 0 to 5). Shear a full hive for 2 to 4 fruit, Stabilised if they fed on Stabilised Chorus. A campfire under it keeps them calm.')}
${blk('chorus-bale','Chorus Bale and Planks','Planned','Nine litter press into a bale; a bale makes four Chorus Planks, or smelts to charcoal. The End’s renewable wood and torch fuel.')}
${blk('chorus-pith','Chorus Pith','Planned','The trunk of the large amethyst-cored chorus trees, seeded in Groves. A full wood set: log, stripped, planks, stairs, slab, fence, gate, door, trapdoor, button, plate. No signs (they open a screen).')}
${blk('breathbloom','Breathbloom','Planned','A scaly bud that opens and glows (light 6) when its dragon comes within 48 blocks, also over a placed Heart. A comparator reads it as a dragon alarm. An open bloom breeds a Grazer. A bottle of breath plants a new bud.')}
${blk('coral-fan','Domain Coral fans','Planned','Floor and wall fans on the built coral. Living fans glow (light 4) and craft into Coral Dust.')}
${blk('bone-meal','Bleached coral → Bone Meal','Planned','Coral bleaches out of a domain or when it clears (built). A bleached fan or block crafts into three Bone Meal: the End’s only bone meal.')}
${blk('worn-end-stone','Worn End Stone','Built','Stonecutter, 1:1 from end stone. Dragon- and wither-proof, and no mob spawns on it: the block for living inside a domain. Patches around the Roost perch come later.')}`},
{ch:'ecosystem', title:'Margin, Shelf and Forest', html:`
<h3>${BI('margin')} First Margin</h3>
${blk('first-liquid','Sculk vein recession','Planned','After a resummon, the First’s sculk veins recede one face at a time. The edge visibly moves both ways. No new block.')}
<h3>${BI('wastes')} End Wastes</h3>
<p class="small">No new blocks: the Wastes stay cold and sparse.</p>
<h3>${BI('crystal')} Crystal Shelf</h3>
${blk('shelf-bud','Shelf Crystal Buds','Planned','Grow in stages only inside a natural Drift Crystal’s field. A full cluster drops a Shelf Crystal.')}
${blk('suspended-stone','Suspended End Stone','Planned','Eight end stone around a Shelf Crystal. Stays where you place it inside a field, falls like sand outside: bridges and launch pads with no scaffolding.')}
<h3>${BI('kelp')} Void Kelp Forest</h3>
${blk('tendril-pod','Tendril Pods','Planned','Dim teal pods on tendrils: light 4, 2 hunger, and the lure and breeding food for Drifters and Tear Frogs. Void Tendrils themselves become climbable.')}
${blk('tendril-mat','Tendril Mat','Planned','Root-matted block on Forest islands, or four tendrils. Cuts fall damage by 80%, the End’s hay bale.')}
<h3>Void-tear pools</h3>
${blk('froglight-teal','Void Froglights','Planned','Violet, teal and pale grey, from Tear Frogs eating small Tear Cubes. The End’s best natural light, no fuel.')}`},
{ch:'ecosystem', title:'Gravity', html:`
<h3>More gravity play ${st('Built')}</h3>
<p>Rowen (Dec 15): the low-gravity zones are “really fricking cool”. Gravity stays in bounded fields, never biome-wide. Approved to build.</p>
${blk('amethyst','Heart-powered Drift Crystals','Built','A placed Dragon Heart powers the nearest 3 placed Drift Crystals at half-size fields. Crystals go on any face, a redstone signal stills one, and player-built fields work inside domains too: a low-gravity pocket at home for floating builds and easy climbing.')}
${blk('shelf-bud','Any orientation, redstone switch','Built','Crystals go on floors, walls and ceilings. A redstone signal switches a field off: lifts, drop shafts, traps.')}
${blk('potion-ascent','Potion of Drifting','Built','Potion of Leaping + Shelf Crystal. Lighter gravity, no fall damage, longer jumps, in any dimension. A Brewer fed Shelf Crystal brews it directly.')}
${blk('potion-phase','Potion of Weight','Built','Drifting + Fermented Spider Eye. Heavier, resists knockback, shortens levitation: it keeps you on the island when shulkers try to throw you off.')}
${blk('portal','Inverted fields','Later','Crystals of the Inverted Shelf reverse gravity. Natural only, deep Wastes only.')}
<p class="small">Tear Cubes, once built, bounce higher in a field; arrows may arc flatter (later).</p>`},
{ch:'ecosystem', title:'Farms and interactions', html:`
<h3>Farms at a glance</h3>
${tb(['Farm','Output','Needs'],[
['Breath Grazer pen '+st('Built'),'Concentrated breath','A live domain or a Heart'],
['Wyrm grove '+st('Built'),'Phantom Membrane','A live domain; Wyrms will coil around big chorus crowns'],
['Coral by a Grazer pen','Coral Dust; Bone Meal when bleached','A domain, then carry out'],
['Chorus farm','Fruit, Litter, wood, charcoal','Anywhere in the End'],
['Chorus hive','Chorus Fruit, Stabilised Chorus Fruit, Litter','Chorus within 16 blocks; no dragon needed'],
['Breathbloom bed','Grazer breeding without breath','A live domain'],
['Tear Cube and Frog pond','Three Void Froglights','Void tears'],
['Crawler sac room','String','A dark End cave'],
['Shelf buds','Shelf Crystal','A natural Drift field']])}
<h3>How the mobs join in</h3>
<ul>
<li><b>Breath Grazers</b> breed on an open Breathbloom.</li>
<li><b>Wyrms</b> drift around large chorus crowns, so shed membrane collects under the trees.</li>
<li><b>The First</b> welcome bleached coral (a domain died; their space came back) and recoil from Breathblooms and living coral.</li>
<li><b>Void Drifters</b> follow and breed on Tendril Pods.</li>
<li><b>The dragon</b> opens Breathblooms and cannot break Worn End Stone.</li>
</ul>
<p class="small">Food stays thin on purpose: the End is a place you bring food to, but Tendril Pods mean you won’t starve on a long trip.</p>`},
{ch:'wastes', title:'The First’s lands run on XP', html:`
<h2>Desolate, strange, and paid in XP</h2>
<p class="lede">Rowen (Dec 15): the First don’t have potions or the things to use them. Their lands run on XP. The Wastes need more creatures, stranger ones, and rougher ground.</p>
<ul>
<li><b>No potions in First villages.</b> The Tender role becomes the Gatherer ${st('Planned')}.</li>
<li><b>XP is their economy.</b> The well already takes Bottles o’ Enchanting for First Liquid. The proposed Mender takes First Liquid, itself bought with XP at the well; the Gatherer and the Onlooker make XP something you see moving through the Wastes.</li>
<li>First Liquid stays: it is their own substance, not a potion.</li>
</ul>
<h3>Where the End Brewer goes ${st('Built')}</h3>
<p>Rowen chose (Dec 15): mostly option A, plus a huge Sphere 3 form, the Ingestor.</p>
${tb(['Option','What it means'],[
['<b>A. A city creature (chosen)</b>','Sphere 2: Brewers grew in the cities’ brewing rooms from spilled potions and void tears. Caged in Domain Cities (the ship’s brewing stand becomes a caged Brewer), feral in Decaying Cities. Twice as fast inside a living domain. A lead or Chorus Fruit calms a feral one'],
['B. Dragon-domain tier','Needs a live domain; dies with it'],
['C. Neutral End mob','Anywhere at low density; no home, no story']])}`},
{ch:'wastes', title:'Brewers and the Ingestor', html:`
<h3>Brewer handling ${st('Built')}</h3>
<ul>
<li><b>Emptying:</b> sneak and use an empty hand. A brew in progress is lost; clumps drop.</li>
<li><b>Budding:</b> feed a Brewer its own Brewer Residue and it brews itself: a small Brewer splits off, once a day. One city Brewer becomes a brewing setup at home.</li>
<li><b>In a living domain</b> a Brewer brews twice as fast. Feral ones flee; a lead or Chorus Fruit calms one.</li>
</ul>
${ent('ingestor','The Ingestor','Sphere 3 · Passive','Built','For now it wears a scaled-up Brewer model. A Brewer grown huge on dragon’s breath: three blocks of dark violet churning sac on short legs. A few wild ones live near old Roosts; a Brewer in a living domain or a Heart’s zone fed 16 bottles of breath grows into one. It no longer brews: seed it with one ingredient (Phantom Membrane, Coral Dust, Stabilised Chorus Fruit, Chorus Fruit, Void Tears, Shelf Crystal) and it grows a new copy every day, up to 8. Too big to leash. When the domain clears it shrinks back into a Brewer.','What it holds, and Brewer Residue.')}`},
{ch:'wastes', title:'The Onlooker and the Lith', html:`
${ent('onlooker','The Onlooker','Sphere 1 · Passive','Proposed','Reworked Dec 15; the full design is in the maybes chapter. A drifting eye two blocks across, its pupil a hole into the void, now a common sight in the Wastes. All Onlookers share one sight, so any of them can pay out what another took in: sneak and stare to bank XP, stare to take it back, and dying in sight of one banks your whole XP bar. It looks past you at a threat, and stays a day where it was last paid.','Only stray XP.')}
${ent('lith','The Lith','Sphere 2 · Passive','Built','A living slab of end stone, 5 blocks across, carrying two riders on a lane between islands. Later, Drifters follow its shadow. Rowen called it “a fantastic idea”; see the next page for its variants, Moorings and timetables.','End stone, its variant’s blocks and a lot of XP.')}
<h3>Strange interactions</h3>
<ul>
<li>Endermen turn away from an Onlooker’s gaze; the ground under one is empty of them.</li>
<li>An Onlooker shadows a Hollow until it fades. The First and Onlookers never look at each other.</li>
<li>Later: a Shellless Shulker that reaches a Lith crawls into a pit and uses it as a shell.</li>
<li>Two Tear Cubes of the same size that touch merge into the next size up.</li>
<li>Gatherers work only near villages, Onlookers keep away from them: they never compete for an orb.</li>
</ul>
<p class="small">Considered and cut: the Hush, a column that silenced sound.</p>`},
{ch:'wastes', title:'The Lith', html:`
<h3>The Lith: a ferry you can schedule ${st('Built')}</h3>
${blk('worn-end-stone','Lith Mooring','Built','A vanilla Lodestone set in a frame of Worn End Stone, so a Lodestone Compass links to it. Use the linked compass on a docked Lith: the end it is docked at stays, the other moves to that Mooring, if the line is clear and both ends stay within 256 blocks of the Lith’s home. Ring a bell within 8 blocks to call it; it finishes any crossing first. Something built across a lane stops it until the way is clear.')}
${blk('portal','Timetable by redstone','Built','While a Mooring has a signal, the Lith waits there: a daylight sensor, clock or button sets the schedule. A comparator reads 15 while it is docked, so stations can light up when it arrives.')}
${blk('dragon-scale','Killable','Built','100 health, armoured: only pickaxes deal full damage. It never fights back. Dying over the void it limps on to the nearer end before it crumbles, so it can’t drop riders. A lane grows a new Lith after 5 days.')}
<h3>Variants, from the biomes at its lane’s ends</h3>
${tb(['Variant','Look'],[
['Bare','Plain pitted end stone, the common one'],['Grove','A crown of small chorus'],['Shelf','Studded with amethyst clusters'],['Pooled','A crying-obsidian hollow on top'],['Kelp-trailing','Void Tendrils hanging underneath'],['Carved','Worn First carvings, near villages'],['Ruin-bearing','A broken purpur pillar stuck in it'],['Pocked','Craters and sheared edges, deep Wastes']])}
<p class="small">Eight variants (Rowen asked for 5 to 10). Drawn from real End blocks; a GeckoLib model may replace that later. Nobody owns a Lith. On a public server a Mooring belongs to whoever placed it: only they can point a Lith at it or hold it with redstone.</p>`},
{ch:'wastes', title:'Sculk and village buildings', html:`
<h3>First Liquid makes sculk ${st('Built')}</h3>
<p>The XP Altar repairs a Broken Rift Gate by eating eight sculk blocks within 6 blocks, and today runs dry. Rowen’s idea: sculk is First residue, so pour a bottle of First Liquid near an altar and it grows <b>Seeped Sculk</b> on up to 8 connected blocks: sculk with a faint First-violet sheen. One bottle, one repair’s fuel. Away from an altar the bottle does nothing, so nobody spreads sculk across the world. Seeped Sculk drops nothing, even with Silk Touch, and doesn’t charge the End Respawn Anchor. The liquid comes from the Void Well, some for Bottles o’ Enchanting and some free from its daily cloud, so a village gives a handful of repairs a day.</p>
<div class="strip">${I('first-liquid','First Liquid')}${I('xp-altar','Sculk at the altar')}${I('broken-portal','Gate repaired')}</div>
<h3>First villages get buildings ${st('Built')}</h3>
<p>Low carved end stone and obsidian, half sunk into the island: a Wellkeeper’s well court, a Mender’s alcove with a crying-obsidian bench, a Gatherer’s niche where gathered orbs glow, a Wayfinder’s marker stone whose End Rod points to the nearest Lattice Gate within 4,096 blocks, and low half-sunk shelters of end stone brick with open slab roofs. Every Lattice Gate gets a First camp: two standing stones and sculk. No beds, farms or doors, since the First phase. Sculk veins run along their paths. The places are built; the First taking up their roles is the next step.</p>`},
{ch:'wastes', title:'Rougher terrain', html:`
<h3>The further from a dragon, the less the islands hold together ${st('Proposed')}</h3>
<p>Domains stay smooth. The Margin gets rougher edges. Wastes islands are sometimes <b>sheared</b> along a plane with one side shifted 2 to 6 blocks, slopes come out <b>stepped</b>, and some carry jagged <b>spires</b>. The deep Wastes add <b>pocked</b> surfaces: craters with void-tear pools. A feature pass after the islands are shaped, skipping ground under structures.</p>
${fig('wastes','From a domain (left) out to the deep Wastes (right): smooth, rough-edged, sheared and spired, then pocked. An Onlooker shadows a Hollow, and a Lith ferries a rider with Drifters following below.','', 'tall')}`},
{ch:'wastes', title:'Baby mobs and the Elder Wyrm', html:`
<h3>Baby mobs</h3>
${tb(['Mob','Babies','What the baby adds'],[
['Breath Grazer',st('Built'),'Herd size reads domain age'],
['Void Drifter',st('Built'),'Babies of both fixed sizes; Tendril Pods also breed them'],
['Wyrm',st('Proposed'),'Eggs in a large chorus crown in an old domain; hatchlings show a healthy domain'],
['Chorus Crawler',st('Proposed'),'Two fed a Chorus Flower make a nymph; Tear Frogs eat nymphs'],
['Tear Frog',st('Proposed'),'Tadpoles in a Bucket of Void Tears'],
['Seam Crawler',st('Proposed'),'Hatchlings from sacs are Tear Frog food'],
['End Brewer',st('Built'),'Fed its own Brewer Residue it buds a small Brewer, once a day; Ingestors don’t bud'],
['The First','None','Rowen (Dec 15): no young First. A Peeled led into a well comes out a full First, every time']])}
<p class="small">Tear Cubes have sizes, not babies. Shellless, Endermites, Motes, the Hollow and the Onlooker don’t reproduce.</p>
<h3>The Elder Wyrm ${st('Proposed')}</h3>
<p>A rare, larger Wyrm in old domains, the only ridable one: slow flight that hovers, for reaching the breath clouds, chorus crowns and Eyrie pillars while the dragon lives. Needs a living domain or a Heart’s zone. Tame it with Coral Dust while riding through a breath cloud; steer with a Breathbloom on a stick. It is the live-dragon path to the sky, as the Dragonwing Elytra is the kill path.</p>`},
{ch:'caves', title:'Under the islands', html:`
<h2>End caves</h2>
<p>Inside the big islands only: each cluster’s central island, the large satellites and the biggest Wastes islands. Small islands stay solid, so a cave is always somewhere you go into, never a hole that drops you out the bottom. Entrances are cracks in the island’s side and underside; the surface keeps its vanilla look. ${st('Planned')}</p>
<ul>
<li><b>Shape:</b> tall narrow fissures and a few rounded chambers. No lava, no water. Small void-tear pools in the deepest chambers.</li>
<li><b>In the walls:</b> amethyst geodes shelled in end stone, and obsidian and Crying Obsidian veins. No ore, on purpose. Designed Dec 15: veins of <b>Pinstone</b> under domain islands (see the maybes chapter).</li>
<li><b>Old First carvings</b> on the deepest walls: lore only, no sculk, so sculk comes only from the First (their trails, and First Liquid poured at an altar).</li>
<li><b>Seam Crawlers</b> on the walls, hatched from Crawler Sacs in the dark. Light a cave with froglights and it is safe.</li>
</ul>
<p class="small">Built as noise caves in the island density function, after the island generator work, so they stay thread-safe and can see how thick an island is.</p>`},
{ch:'caves', title:'A cave, cut open', html:`
${fig('cave','An island cut in half: fissures from the side, a geode, obsidian veins, Seam Crawlers on the walls, Crawler Sacs, a froglit corner and a void-tear pool at the bottom.','', 'tall')}`},
{ch:'vaults', title:'Vaults and keys', html:`
<h2>Every vault has a way in</h2>
${tb(['Vault','Where','How it opens','Status'],[
['Threshold Ruin vault','Overworld satellite','Trial Key from the Threshold Keeper',st('Built')],
['Eyrie Vault','Under each perch','Dragon Scale from the kill',st('Built')],
[I('guarded-vault')+' Guarded Vault','Every Domain End City vault','Kill its guards: every shulker, shelled or Shellless, within 12 blocks',st('Built')],
['Top vault','The tallest tower','Its Custodian is dead',st('Proposed')],
[I('cracked-vault')+' Cracked Vault','Decaying cities, Dead Lattice rooms','By hand; the front panel hangs open so nobody hunts a key',st('Built')]])}
<h3>The Guarded Vault</h3>
<p>Vanilla vault art with chains across its face. It stays sealed while any shulker, shelled or Shellless, is within 12 blocks (config); a click tells you how many guards are left. When the last is gone, the chains fall and it opens once per player, by hand. A guard that leaves or unloads stops counting, so no vault stays sealed for good. When the city decays it cracks into a Cracked Vault and remembers who has opened it. Shulker Shells go back to boxes and Rift Gates.</p>
<h3>The Custodian ${st('Proposed')}</h3>
<p>Reworked Dec 15 from a construct into a creature: a First that stayed in its city and was set rigid by stable space. It walks the tallest tower and keeps the top vault. Not a boss. Kill it and the top vault opens once for each player. When the domain dies it is not destroyed: it comes loose over the city’s decay and walks out as a Peeled, and the top vault cracks open with the rest. The full design is in the maybes chapter.</p>`},
{ch:'vaults', title:'Vaults in 3D', html:`
${pfig('vaults','Pick one: a Guarded Vault opening as its guards fall, the Custodian in its tower, a decaying city’s Cracked Vault with cracked and Shellless shulkers, and the caged Brewer on an End ship.')}`},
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
<p>${tip('Diamond Pickaxe',['eEfficiency VI','eFortune III','oOvercharged: 412 uses left'])} It glows violet. When the charge runs out it is the same item as before.</p>
<p class="small">One Overcharged item per player. Charge counts uses, not minutes. A Decaying City’s altar gives half the uses.</p>
${tb(['Config (voidAltars)','Default','What it does'],[
['overchargeDepth','1 (0–3)','Levels every enchantment counts above its own while charged'],
['overchargeMode','TEMPORARY','PERMANENT: a charge taken at the cap and used up leaves +1 on one enchantment'],
['permanentCap','2 (1–5)','In PERMANENT, the most levels above vanilla’s max']])}`},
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
{ch:'maybes', title:'Rowen’s verdicts', html:`
<h2>The maybes, settled</h2>
<p class="lede">On Dec 15 Rowen went through the ideas the plan had left as maybes. This chapter is the answer to each. It is design only: Rowen said not to start on ideas, so nothing here is queued to build.</p>
${tb(['Idea','Verdict','Status'],[
['Crystal tempering','Cut. Interesting, but it would be bad to play',st('Dropped')],
['First-sight and the violet grade','Needs more design before it is useful; parked at the end of this chapter',st('Later')],
['A young First from a Peeled','A Peeled led into a Void Well comes out a full First',st('Proposed')],
['The Vaulter','Back, with a body that belongs to the End',st('Proposed')],
['An End ore','No ore and no gear tier. Pinstone: a rock you mine and use as it is',st('Proposed')],
['The Custodian','A creature: a First the city finished corrupting',st('Proposed')],
['The Onlooker','Common in the Wastes, and an XP bank that covers your death',st('Proposed')],
['The Elder Wyrm','Unchanged',st('Proposed')],
['The Inverted Shelf','Unchanged; its specifics get a mock-up later',st('Later')]])}
<h3>A Peeled becomes a First ${st('Proposed')}</h3>
<p>Lead a Peeled to a village’s Void Well as today. It steps in, the well supercharges as built, and a full First steps out and joins the village, every time. It takes a role like any new villager. A village tops out at eight this way. Restoring a Hollow was the one way a village could grow; this is the second.</p>`},
{ch:'maybes', title:'The Vaulter', html:`
${ent('vaulter','Vaulter','Sphere 2 · Passive, tameable','Proposed','The first Vaulter was a gaunt deer, and a deer is an Overworld animal. Rowen then turned down every body on thin Enderman legs and, from eight sketches, said “Maybe F” (Dec 16). So for now it is a fat chorus inchworm about five blocks long: husk segments in two violets, stubby prolegs at each end, a blunt faceless front, and a pale plate in the middle to sit on. It inches along, and to leap it pulls into a high arch and snaps straight.','Nothing. Breeds on Popped Chorus Fruit.')}
<ul>
<li><b>The leap:</b> hold jump to charge. Up to 24 blocks forward and 8 up, twice as far in a Drift field. No fall damage for it or its rider.</li>
<li><b>The spine is the charge meter.</b> Small end-rod nubs along its back light from tail to head. If there is no landing in range they stay dark and it will not arch.</li>
<li><b>Taming:</b> it bolts from anything that looks straight at it, the Enderman’s rule turned inside out. Walk up looking elsewhere, or in a carved pumpkin or dragon head, and offer Popped Chorus Fruit.</li>
<li><b>Wild herds</b> of two to four live on island tops in the Wastes and the First Margin. They only take gaps they can clear, so a herd shows you a route.</li>
<li><b>If it falls</b> into the void tears, a tamed one comes back to its last island after a minute.</li>
</ul>
${tb(['Mount','Where it works','What it cannot do'],[
['Void Drifter','The void-tear ocean','Climb onto the islands'],
['Lith','Fixed lanes, to a timetable','Go where no lane goes'],
['Elder Wyrm','Straight up, in a living domain','Leave the domain'],
['<b>Vaulter</b>','Island tops, gaps, cliffs and spires','Cross open ocean, or fly']])}`},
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
${ent('first','The First','Creature · Passive','Built','Wastes only, 2–5 around a Void Well. Limbs stretch toward a destination before the body follows. They repair degraded portals placed nearby, leave End Sculk where they walk, colonise a cleared domain over days, and hunt only their own converted kin.','Sculk Catalyst, rarely. Killing one yields almost nothing and the village becomes less.')}
${ent('mote','Void Mote','Creature · Passive','Built','Tiny drifting lights near villages, wells and Tears. Bottle one: release it near the First for goodwill, shake it to point at First Liquid, burn it in a Respawn Anchor, or release it by a Hollow to steady it.','Nothing.')}
${ent('hollow','The Hollow','Creature · Passive','Built','A First that lost its well, drifting one way and coming apart. Steady it with Motes and lead it to a well to restore it, or witness it fade.','An Echo Shard, only from natural decay.')}
`},

{ch:'bestiary', title:'Sphere 2 · The Corruption', html:`
<h3>Sphere 2 · The Corruption</h3>
${ent('drifter','Void Drifter','Creature · Passive','Built','The End’s fish, drifting through void tears. The large one carries a player through the void without Overworld transport, ridden like a horse: steer with the keys, sprint, hold jump for a charged leap that throws you ashore. No saddle; a Chorus Fruit on a Stick still gives a burst. Catch small ones in a bucket. Planned: lured and bred with Tendril Pods.','A frog that eats a small one gives a Void Froglight.')}
${ent('crawler','Chorus Crawler','Creature · Passive','Proposed','Brought back by Rowen (Dec 15) as a colony animal that works chorus like bees work flowers. Hand-sized, many-legged, it hops stalk to stalk. It lives in a Chorus Nest or a crafted Hive, grows chorus faster, turns tended chorus into Stabilised Chorus without a dragon, and fills the hive. Not tameable and fetches nothing.','Killed full: 1 or 2 fruit of what it fed on, plus Chorus Litter.')}
${ent('peeled','The Peeled','Enderman variant · Conditional','Built','An Enderman alone in the deep Wastes, unwinding toward First. Leashed to a well, it steps in and supercharges it.','High XP, Echo Shard chance, Sculk Sensor.')}
${ent('aberrant','Aberrant Enderman','Enderman variant · Hostile','Built','A First caught in a resummoned domain. Other First mourn it, then hunt it.','Standard Enderman drops.')}
${ent('endermite','Endermite','Vanilla, changed · Hostile','Built','Feeds on travel residue. Crowds at degrading portals, chases thrown pearls.','Eye of Ender at 2–5%, scaling with Looting.')}
${ent('brewer','End Brewer','Sphere 2 · Passive','Built','A living brewing stand. Feed it one ingredient and it brews without the awkward base; take a sticky clump by hand or bottle it for longer duration. Caged in Domain City brewing rooms and on ships; feral in Decaying Cities, where a lead or Chorus Fruit calms it. Villages no longer spawn it. Twice as fast in a living domain. Grown on breath it becomes the Ingestor.','Brewer Residue.')}`},

{ch:'bestiary', title:'Sphere 3 · The Dragon Domain', html:`
<h3>Sphere 3 · The Dragon Domain</h3>
${ent('grazer','Breath Grazer','Creature · Passive','Built','Slow, mouth always open, filtering breath. A herd exhales more than it takes in: the clearest argument for leaving a dragon alive. Herds rise to graze the breath layer for long stretches, then rest packed at a nest. Breed with breath, leash it, bottle concentrated breath from it.','Concentrated breath, worth several bottles.')}
${ent('wyrm','Wyrm','Creature · Conditional','Built','Wingless lesser draconics drifting at mid-height. Too close and they puff breath and reposition. They shed scales that become Phantom Membrane.','Phantom Membrane on kill, which ends the renewable source.')}
${ent('shadow','Wyrm-shadow Phantom','Phantom variant · Hostile','Built','Shadows cast by Wyrms; no insomnia needed. Weaker swoops. Tamed cats keep them away.','Phantom Membrane, reduced.')}
${ent('shellless','Shellless Shulker','Shulker variant · Hostile','Built','What a shulker becomes when space stops being reliable. Faster, no levitation bullet. Decaying Cities place them, beside shulkers with cracked shells.','Cracked Shulker Shell; two make a whole one.')}
${ent('dragon','Eyrie Dragon, one per cluster','New entity on the vanilla body · Boss','Built','One per Eyrie. Flies vanilla’s phases for now (its own patrol and perch cycle is planned), roars at elytra, and rests curled on the Roost when alone, with new flight and rest animations. Its death clears the domain and lights every link.','Heart, Head, Wings, 4–8 Scales, the Eyrie Vault.')}`},

{ch:'bestiary', title:'Overworld and placed features', html:`
<h3>Overworld</h3>
${ent('keeper','Threshold Keeper','Construct · Hostile','Built','The satellite miniboss: end stone and chains, one Eye for a head. Predictable and beatable in diamond gear; a thrown Eye staggers it. Sinks into the floor when beaten.','Trial Key, Eye of Ender.')}
<h3>Placed features</h3>
${ent('post','Chain Post','Placed feature','Built','Drags fall-flying players down below the clouds. Breakable; the dragon puts it back.','Nothing, or a chain-link block (open).')}
${ent('tear','Dimensional Tear','Placed feature','Built','A vertical slash with something faint behind it. Walking through skips your coordinates briefly. One within ~2,000 blocks means a village.','None.')}
${ent('wellheart','Well Heart','Placed feature · Conditional','Built','Refills the Void Well over a day. Unmineable; retaliates when struck (response open).','None.')}
${ent('coral','Domain Coral and Stabilised Chorus','Flora','Built','Coral glows with domain health and bleaches on clearance; its dust extends Ascent. Stabilised Chorus grows only in domains; its fruit teleports you with intent.','Living Coral, Coral Dust, Stabilised Chorus Fruit.')}`},

{ch:'bestiary', title:'New creatures', html:`
<h3>New in the ecosystem plan</h3>
<p class="small">Four go ahead. The Vaulter and the Custodian were redesigned on Dec 15 (the maybes chapter has both in full). The Tear Frog, Tear Cube and Seam Crawler wait for their build step; the Vaulter and the Custodian are designed and not scheduled. Each needs a GeckoLib model. The Onlooker and the Lith are in the chapter on the Wastes. Pick any of them in the model viewer at the start of this chapter.</p>
${ent('vaulter','Vaulter','Sphere 2 · Passive, tameable','Proposed','Redesigned Dec 15 and 16. A fat chorus inchworm about five blocks long, in husk segments with stubby prolegs at each end and no face. It pulls into a high arch and snaps straight to leap: up to 24 blocks forward and 8 up, no fall damage. Nubs along its spine light as the leap charges and stay dark when there is no landing. It bolts from a direct look, so walk up with your eyes elsewhere and offer Popped Chorus Fruit.','Nothing. Breeds on Popped Chorus Fruit.')}
${ent('tearfrog','Tear Frog','Sphere 2 · Passive','Planned','Frogs that came through a portal long ago: glass skin with the void inside, violet eyes. Violet, teal and pale grey by where they hatch. They sit at void-tear pools and eat small Tear Cubes, leaving a Void Froglight. They leave Endermites alone.','XP only. Breeds on Tendril Pods; tadpoles go in a Bucket of Void Tears.')}
${ent('tearcube','Tear Cube','Sphere 2 · Hostile','Planned','A hopping cube of void tears with a turning black core. Splits like a magma cube. Its hit can shove you 2 to 4 blocks sideways through open air, never through a wall or off an edge.','The smallest size sometimes drops a Bottle of Void Tears.')}
${ent('crawlerseam','Seam Crawler','Sphere 2 · Hostile','Planned','A pale six-legged crawler on the walls of End caves. It moves in jerky bursts, waits at the top of fissures and drops on players. It will not enter light 10 or brighter. Crawler Sacs on cave walls hatch it in the dark.','String, 0 to 2: the End’s string farm.')}
${ent('custodian','The Custodian','Sphere 2 · Hostile, not a boss','Proposed','Reworked Dec 15. A First that stayed in its city and was set rigid: purpur plates grown over a First’s long frame, head fixed to one side, one arm thickened into a slab. One rule: keep your eyes on it and it is slow and armoured; look away and it blinks to you, and for a moment its plates stand open. Pinning or Pinstone stops the blink. 80 health, no boss bar. When its domain dies it comes loose and walks out as a Peeled.','XP. Its death opens the top vault.')}`},
{ch:'bestiary', title:'The First: roles', html:`
<h3>The First get roles</h3>
<p>One model, one entity; the role shows in markings, posture and what the First carries, and Jade names it. ${st('Planned')}</p>
${tb(['Role','Look','What changes for you'],[
['<b>Wellkeeper</b>','Tallest, carries a bowl of First Liquid','Offerings only count while it stands at the well. If it dies or turns Aberrant, the well is quiet for a day'],
['<b>Mender</b>','Hands stained crying-obsidian purple','Repairs a Broken Rift Gate for one bottle of First Liquid instead of the altar’s eight sculk: the same price as seeping sculk at an altar, paid at the village'],
['<b>Gatherer</b>','Stooped, a green shimmer of XP orbs at its hands','Carries stray XP orbs about to expire (never near a player, never death drops) to the well; halves the well’s Bottle o’ Enchanting cooldown'],
['<b>Wayfinder</b>','Thin, restless, faces outward','Give it a Bottled Void Mote and it walks you to the nearest Lattice Gate'],
['<b>Mourner</b>','Dark-marked, stands apart','Leads the hunt when an Aberrant appears'],
['<b>Elder</b>','Longest limbs, motes around it; big villages only','Offerings in its village roll one step more generous']])}`},
{ch:'bestiary', title:'The First: roles', html:`
${fig('roles','The six roles side by side at a Void Well, left to right: Wellkeeper, Mender, Gatherer, Wayfinder, Mourner, Elder.','', 'tall')}`},

{ch:'bestiary', title:'How they behave', html:`
<h2>How they behave</h2>
<p>Each creature is built around a behaviour a player can see and use.</p>
<ul>
<li><b>Breath Grazers</b> filter the breath clouds; a bottle takes concentrated breath and a lead keeps a farm.</li>
<li><b>Wyrms</b> shed scales that land as Phantom Membrane. Their shadows stay away from a tamed cat.</li>
<li>A <b>Hollow</b> can be saved: Void Motes slow it, a Void Well restores it.</li>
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
<li><b>Sphere 1 · Origin:</b> the First, Void Mote, the Hollow.</li>
<li><b>Sphere 2 · Corruption:</b> Void Drifter, the Peeled, End Brewer.</li>
<li><b>Sphere 3 · Dragon Domain:</b> Breath Grazer, Wyrm, Wyrm-shadow, Shellless Shulker, the Cluster Dragon.</li>
<li><b>Overworld:</b> the Threshold Keeper.</li>
</ul>
<p class="small">The Aberrant Enderman stays an Enderman with a new skin, and Endermites keep their vanilla model. In the mod on Dec 15: the Threshold Keeper, Breath Grazer, Eyrie Dragon, the First, Void Drifter, Wyrm, Wyrm-shadow, the Peeled and the Hollow. Still stand-ins: Shellless Shulker, End Brewer, Void Mote. Still to model: the Tear Frog, Tear Cube, Seam Crawler, Custodian, Chorus Crawler, Onlooker and Ingestor. The Lith is drawn from real blocks for now.</p>`},
mobPage('the-first', 'The First', 'Sphere 1 · Origin', 'Limbs reach toward where it is going before the body follows. Watch <i>stretch walk</i>, <i>mourn</i>, the <i>offering</i> at a well, and <i>phase out</i> and back.', 'https://claude.ai/artifact/A2djQbxrTYnoGmPQ3CkMQH'),
mobPage('void-mote', 'Void Mote', 'Sphere 1 · Origin', 'A bright core in a small turning lattice, with three sparks circling it. It goes into a bottle, comes back out, and fades if left alone.', 'https://claude.ai/artifact/RQYvwU3jh6SgWMMLR9be7m'),
mobPage('hollow', 'The Hollow', 'Sphere 1 · Origin', 'A First that lost its well, coming apart as it drifts. Motes <i>steady</i> it, a well can <i>restore</i> it, or it will <i>fade away</i>.', 'https://claude.ai/artifact/QPD2fWgd1PwMC4AoDypPWQ'),
mobPage('end-brewer', 'End Brewer', 'Sphere 2 · Corruption', 'A living brewing stand. Feed it, watch it brew, then take the sticky clump. The potion is painted near-white so the game tints it the brew’s colour.', 'https://claude.ai/artifact/YHN5sJMKyxAHxF2F7KyTsS'),
mobPage('ingestor', 'Ingestor', 'Sphere 3 · Dragon Domain', 'A Brewer grown huge on dragon’s breath: a heavy glass sac on four thick legs, its liquid tinted with the culture it grows and the seed turning inside. The four-lipped mouth opens to <i>feed</i>; it <i>cultivate</i>s, <i>give</i>s its stock and can be <i>pour</i>ed out.'),
mobPage('tear-frog', 'Tear Frog', 'Sphere 2 · Corruption', 'Narrow and long, with hind legs too long for it folded under its body and skin of dark glass with the void showing through. It <i>leap</i>s between pool rims, <i>croak</i>s, and takes small Tear Cubes with its <i>tongue</i>. Violet here; teal and pale skins too.'),
mobPage('tear-cube', 'Tear Cube', 'Sphere 2 · Corruption', 'A translucent cube of void tears round a slowly turning black core, dripping. In game it stretches as it hops, like a magma cube, and comes in three sizes.'),
mobPage('chorus-crawler', 'Chorus Crawler', 'Sphere 2 · Corruption', 'A hive creature in a popped-chorus husk, its joints glowing faintly violet, no eyes to speak of. It <i>tend</i>s chorus, flickers between stalks in a <i>hop</i>, and its abdomen swells when it carries a load. Nymphs <i>hatch</i> half size and pale.'),
mobPage('seam-crawler', 'Seam Crawler', 'Sphere 2 · Corruption (End caves)', 'A flat body the colour of end stone in shadow on six long legs jointed twice, with a row of faint violet slits for eyes. It moves in bursts and <i>freeze</i>s between them, <i>leap</i>s or drops from a wall, and <i>spin</i>s a sac while it waits.'),
mobPage('lith', 'Lith', 'Sphere 2 · The Wastes', 'A living slab of pitted end stone five blocks across, drifting its lane between islands, crying obsidian seams breathing along its flanks. Shown with a Grove crown; each lane gives it its own (crystal, a crying pool, trailing tendrils, First carvings, a purpur ruin or craters). It <i>drift</i>s, <i>dock</i>s against a shore, and <i>crumble</i>s when brought down.'),
mobPage('void-drifter', 'Void Drifter', 'Sphere 2 · Corruption', 'A glass-bodied fish: a dark core and pink star flecks show through the shell, with rippling side membranes and a ring of eyes under the jaw. The large one can be <i>ridden</i>, and it <i>boost</i>s when steered.', 'https://claude.ai/artifact/MZKuWqYt2EFK884Mi9nYuk'),
mobPage('peeled', 'The Peeled', 'Sphere 2 · Corruption', 'An Enderman unwinding toward First. It <i>stretch</i>es and glimpses sideways, follows a lead, and steps into a Void Well to supercharge it (<i>step in</i>).', 'https://claude.ai/artifact/2ZfWdQUwKhbJJpXApTVj4o'),
mobPage('breath-grazer', 'Breath Grazer', 'Sphere 3 · Dragon Domain', 'Slow and open-mouthed, filtering the dragon’s breath. Fourteen animations, from <i>feed</i> and <i>rest drift</i> to the <i>pop</i> when a bottle takes its breath.', 'https://claude.ai/artifact/QCoJtLW8s2SZqQ9rMfYn6e'),
mobPage('wyrm', 'Wyrm', 'Sphere 3 · Dragon Domain', 'A long wingless dragon with soft horns, cheek frills and a breath pouch in its throat. It puffs a <i>burst</i> of breath and can <i>shed</i> a back scale that floats away as Phantom Membrane.', 'https://claude.ai/artifact/XiPJsAUrGvKd6z3bZwMFzT'),
mobPage('wyrm-shadow', 'Wyrm-shadow', 'Sphere 3 · Dragon Domain', 'The shadow a Wyrm casts, hunting on its own. It glides, circles and swoops, and recoils from a tamed cat.', 'https://claude.ai/artifact/13nQbynAxWtcSRbZfAXh3U'),
mobPage('shellless-shulker', 'Shellless Shulker', 'Sphere 3 · Dragon Domain', 'A shulker that left its shell. The old lid opens as a biting mouth, and it can walk, leap and squeeze out of a cracked shell.', 'https://claude.ai/artifact/QixHV5agUnTQyU5LisLjs4'),
mobPage('cluster-dragon', 'Eyrie Dragon', 'Sphere 3 · Dragon Domain', 'The dragon of each Eyrie: void-black scales, purpur plates down the spine, shingle wings that fold in stages along its flanks, and a glowing heart behind breastplates that open when a crystal heals it. New in the mod: <i>bank left</i> and <i>right</i>, <i>fly lazy</i>, <i>soar</i>, the <i>charge windup</i> tell, and its rest: <i>lie down</i>, <i>rest curled</i> with its head under a wing, and <i>wake up</i>.', 'https://claude.ai/artifact/XcaLgsduCY9a2x27HoLVtz'),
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
['Dragon egg, End crystals','Trophy and compass; crystals heal the dragon and spill XP as they do'],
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
<p>Rowen’s calls (Dec 15): the mod must support JEI, REI and Jade, and have a creative tab. Every integration in the table except End Remastered is committed, not a maybe; “Later” only means it comes after the content is done.</p>
${tb(['Mod','What it gets','Status'],[
['<b>Jade</b>','Portal pickaxe tier, the Brewer’s potion, a First’s role, Breathbloom open or shut, Shelf bud growing or stopped, Lith lane and timetable, hive fill level, Overcharge uses',st('Built')+' '+st('Planned')],
['<b>JEI</b> and <b>REI</b>','Information pages for the mod’s items, blocks and mobs (both), JEI subtypes for Void Enchantments and Potion Clumps, the Relay panel kept clear of both overlays',st('Built')+' Recipes for new blocks as they land '+st('Planned')],
['<b>Creative tab</b>','Every End Overhaul item and block',st('Built')],
['<b>Spyglass Improvements</b>','Its hotkey raises the Amethyst Spyglass (from either hand or the inventory; sneaking still takes the vanilla one). Sky lights stay points through any zoom, and the plain spyglass names them too',st('Built')],
['<b>Aileron</b>','The Dragonwing Elytra works with its flight physics, Cloudskipper and Smokestack, and campfire launches',st('Later')],
['<b>Quark</b>','Check its End content, chorus, shulker and endermite tweaks and End generation against ours',st('Later')],
['<b>Create</b>','Processing recipes for our materials (crushing, milling, mixing) and mob-drop automation',st('Later')],
['<b>ETF / EMF</b>','Mob variants and “aliveness”, maybe as a resource pack',st('Later')],
['<b>EMI</b>','The same information pages as JEI and REI',st('Later')],
['<b>Curios / Accessories</b>','Slots for the Dragonwing Elytra (back), compasses, the spyglass and charms',st('Later')],
['<b>Farmer’s Delight</b>','Cutting board and cooking recipes for End foods',st('Later')],
['End Remastered','Not supported; frames take vanilla Eyes only',st('Dropped')]])}`},

{ch:'build', title:'Build order', html:`
<h2>M0 to M6 are built</h2>
<p>The seven milestones of the plan are all in the mod on main, along with Jade support, server presets, the sound pass and most of the creature models. Rowen’s first playtest is being worked through now.</p>
<ol class="ms">
<li style="--n:5"><b>M0 Foundation ${st('Built')}</b><span>Lattice + registry, scaling, void tears, Dimensional Phase, positional frames</span></li>
<li style="--n:5"><b>M1 Clusters and entry ${st('Built')}</b><span>Clusters, satellite + Keeper + vault, End at 8×, arrival room, Chart</span></li>
<li style="--n:6"><b>M2 Rift Gates ${st('Built')}</b><span>Gate pairs, recall, tuning, repair at the altar, the sky</span></li>
<li style="--n:9"><b>M3 Dragons and domains ${st('Built')}</b><span>Per-cluster fight, clouds and Chain Posts, Roost, rewards, Destabilised, resummon, compass, Ascent</span></li>
<li style="--n:3"><b>M4 Cities and loot ${st('Built')}</b><span>Two city states, Void Enchantments and altars, Ender Relay</span></li>
<li style="--n:7"><b>M5 The First ${st('Built')}</b><span>Lattice Gates, Drifting Eye, villages and wells, Anchoring, Respawn Anchor, Dead Lattice</span></li>
<li style="--n:9"><b>M6 Ecology and biomes ${st('Built')}</b><span>Biomes, every creature, Crystal Shelf, sound, presets, Jade, items 37a–37y</span></li>
</ol>`},
{ch:'build', title:'What comes next', html:`
<h2>Next: the playtest, then the living End</h2>
${tb(['Step','Status'],[
['Playtest batch, done: fog, Eyrie Dragon, cities at the edge in amethyst, sky lights, Lattice aim, visible breath layer, Grazer nests',st('Built')],
['Playtest batch, second round, done: full-size Eyrie portal, Relay panel and item store, alien void-tear sea',st('Built')],
['Playtest batch, third round, done: Roost hill, Drifter riding',st('Built')],
['Caged Brewers in city brewing rooms and ships, feral in Decaying Cities',st('Built')],
['Decaying Cities keep their shulkers: each rolls a cracked shell or Shellless (about half each); cracked ones drop a Cracked Shulker Shell',st('Built')],
['Guarded Vaults in Domain Cities',st('Built')],
['Overcharge, Homing and Pinning',st('Built')],
['Large chorus trees, Chorus Litter, the chorus wood set',st('Planned')],
['Chorus Crawler hives',st('Proposed')],
['The Lith with Moorings, timetables, Worn End Stone and 8 variants',st('Built')],
['Drifters following a Lith’s shadow; Shellless using its pits as shells',st('Planned')],
['First Liquid makes sculk (Seeped Sculk)',st('Built')],
['First village buildings and Lattice Gate camps',st('Built')],
['Breathbloom, coral fans and bone meal (Worn End Stone came with the Lith)',st('Planned')],
['Kelp Forest: climbable tendrils, Tendril Pods, Tendril Mat',st('Planned')],
['Shelf: Crystal Buds, Suspended End Stone',st('Planned')],
['Pools: Tear Cube, Tear Frog, Void Froglights',st('Planned')],
['Brewers move to the cities, then the Ingestor',st('Built')],
['Wastes: rougher terrain',st('Built')],
['The reworked maybes (design only, not queued): the Vaulter, Pinstone, the Custodian, the Onlooker, a Peeled returning as a First',st('Proposed')],
['Gravity: Heart-powered crystals, any orientation, redstone switch, Potions of Drifting and Weight',st('Built')],
['First roles: the First take up the village places',st('Planned')],
['End caves and the Seam Crawler',st('Planned')],
['Small hooks: sculk recession, offering responses, Wyrms in chorus crowns',st('Planned')],
['JEI and REI information pages; creative tab',st('Built')],
['Eyrie Dragon flight AI: a patrol route and perch cycle, replanting Chain Posts in person and thickening breath and posts along its routes',st('Planned')],
['Lattice Gates inside First villages (today a camp stands at each gate)',st('Planned')],
['Decaying Cities: First architecture grown over the purpur',st('Planned')],
['Gravity follow-ups: flatter arrows and riders in Drift fields',st('Planned')],
['Jade lines, JEI/REI recipes and sound cues for each new block and creature as it lands',st('Planned')],
['Guarded Vaults in Dead Lattice rooms, caves and ruins',st('Later')],
['Dome edge distortion at the domain edge',st('Planned')],
['Final models: Shellless Shulker, End Brewer and Ingestor, Void Mote, and every new creature',st('Planned')],
['The Elder Wyrm, baby mobs, heal-spill XP, breath-storm fog',st('Proposed')],
['First-sight and the violet grade: need more design first',st('Later')],
['Inverted Shelf',st('Later')],
['Dragonscale gear: not today, not ruled out',st('Later')],
['Compat after the content: Aileron, Quark, EMI, Curios/Accessories, Farmer’s Delight, Create, ETF/EMF (committed)',st('Later')]])}
<p class="small">Each step is its own pull request with game tests, a client screenshot tour and a review by a separate agent.</p>`},

{ch:'open', title:'Resolved questions', html:`
<h2>Nothing is open</h2>
<p>Every open question was closed on Dec 14, 2026; the reasons are in the decision log.</p>
${tb(['Question','Decision'],[
['Cluster spacing','4,000 Overworld (32,000 End); 6,000 as a config option'],
['Rift Gate recipe','Ships enabled: Nether Star, two Lodestones, two Shulker Shells, four Crying Obsidian'],
['Well Heart retaliation','A shriek: Darkness, the attacker phased away, the village gone for a day'],
['Dragonwing Elytra','864 durability, 4× drain in a domain, membrane and scale repair'],
['Dragon Scale upgrade','Anchored: never lost to the void'],
['Eyrie Vault loot','A Rift Gate pair and a Drifting Eye, plus two rolls'],
['End Respawn Anchor','Creaking Heart, four Echo Shards, four Crying Obsidian'],
['Large chorus trees','World gen in Groves (the Chorus Crawler later came back as a hive creature)'],
['Names','Rift Gate, Lattice Gate, the Dead Lattice; Still Reaches cut'],
['The vanilla dragon','Cut; each cluster has its own Eyrie Dragon'],
['Screens','None. One exception came later, from the Dec 15 playtest: the Relay panel on the ender chest'],
['Existing worlds','Out of scope']])}`},

{ch:'open', cls:'back', title:'Settled', html:`
<h2>Settled, not reopened</h2>
<ul class="pr">
<li>The 8× scale.</li><li>A key lights one link; the kill lights all.</li><li>The Homing Tether.</li><li>Grounding from Chain Posts.</li><li>The domain registry over biome tags.</li><li>The Heart as resummon key, not consumed.</li><li>The egg as trophy and compass.</li><li>Lattice travel without moving the player.</li><li>First Hubs destroyable.</li><li>Offerings into the well, never from the inventory.</li><li>No GUIs, End City chests included.</li><li>Splash and lingering dimensional potions.</li><li>The void-tear ocean everywhere.</li><li>The ethereal ecology rule.</li><li>XP is the End’s power currency; no End ore today.</li>
</ul>
<div class="strip end">${I('dragon-heart')}${I('portal')}${I('drifting-eye')}${I('first-liquid')}</div>
<p class="small">Source: the consolidated design v2, the Bestiary, the decision log and research/end-ecosystem-blocks-v2-2026-12-15.md in the end-dimension-overhaul repository. Pages condense the plan; the repository has the full text.</p>`}
];

const chapters = [
['contents','Contents'],['new','What’s new'],['philosophy','Design philosophy'],['first-session','A first session'],['scale','Scale and geometry'],['strongholds','Stronghold clusters and entry'],['travel','Getting around'],['domains','Dragon domains'],['dragon','The dragon'],['portals','The portal network'],['first','The First and the Lattice'],['void','The void, death and respawn'],['potions','Potions'],['cities','End Cities, loot, storage'],['structures','Structures'],['biomes','Biomes'],['ecology','Ecology'],['ecosystem','The living End'],['wastes','The Wastes and the XP economy'],['caves','Under the islands'],['vaults','Vaults and keys'],['gear','End gear'],['maybes','The maybes, reworked'],['bestiary','Bestiary'],['models','Creature models'],['lore','Lore'],['naming','Naming and compatibility'],['build','Build order'],['open','Resolved questions']];
window.BOOK = {pages, chapters};
}
