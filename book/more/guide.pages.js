// The book, laid out round the in-game guide's own texts (guide.js, made by scripts/book-guide.py), real in-game shots
// (shots/g-*.jpg) and the older films that still show the game as it is. This file decides every chapter and its order;
// the bestiary (bestiary.pages.js) and the pages without guide text (tales.pages.js) are the only pages written elsewhere.
{
const {tb, fig, pfilm, pfig, film} = window.CK, {entries:E, icons} = window.GUIDE;
Object.keys(icons).forEach(k => { window.TEX.big['g:' + k] = icons[k]; });
const seen = new Set(['chime_crawler_spawn_egg','abyss_moss','fixed_star','stormglass']), ic = k => window.ICON('g:' + E[k].i);
// a guide text as HTML: blank lines part paragraphs; a run of "Name: what it is" lines becomes a table
const text = x => x.replace(/\n\nClick a name to open[^]*$/, '').split('\n\n').map(p => {
  const L = p.split('\n'), row = L.map(l => l.match(/^([^:.]{2,40}): (.+)$/)), n = row.filter(Boolean).length;
  if (n < 3) return `<p>${L.join('<br>')}</p>`;
  const at = row.findIndex(Boolean); return (at ? `<p>${L.slice(0, at).join(' ')}</p>` : '') + tb(['',''], row.filter(Boolean).map(r => [r[1], r[2]]), 'facts');
}).join('');
const pic = (f, cap, low) => `<figure class="shot${low ? ' low' : ''}"><img src="shots/${f}.jpg" alt="${cap || ''}" loading="lazy">${cap ? `<figcaption>${cap}</figcaption>` : ''}</figure>`;
// one page for one guide entry. o.shot: an in-game shot in place of the guide's own picture; o.who: creatures to link to
const one = (k, o={}) => { const e = E[k]; if (!e){ console.error('guide.pages: no entry', k); return null; } seen.add(k);
  const low = e.x.length + (o.who ? 260 : 0) + (o.more ? 500 : 0) > 850, im = o.shot ? pic('g-' + o.shot[0], o.shot[1], low) : e.p && !o.bare ? pic('guide/' + e.p) : '';
  return {title:o.title || e.t, html:`<h2>${im ? '' : ic(k) + ' '}${o.title || e.t}</h2>${im}${o.pre || ''}${text(e.x)}${o.more || ''}${o.who ? who(o.who) : ''}`}; };
// several entries as cards, as many pages as they need
const cards = (title, ks, lead) => { const L = ks.filter(k => E[k] || console.error('guide.pages: no entry', k)), wt = k => E[k].x.length + 90, all = L.reduce((n, k) => n + wt(k), lead ? lead.length + 60 : 0);
  const full = all/Math.ceil(all/1700), out = []; let cur = [], n = lead ? lead.length + 60 : 0; // spread evenly, so the last page is never one lonely card
  for (const k of L){ seen.add(k); if (cur.length && n + wt(k)*.55 > full){ out.push(cur); cur = []; n = 0; } cur.push(k); n += wt(k); }
  if (cur.length) out.push(cur);
  return out.map((c, i) => ({title, html:`${i ? '' : `<h2>${title}</h2>${lead ? `<p>${lead}</p>` : ''}`}${c.map(k => `<div class="blk">${ic(k)}<div><h4>${E[k].t}</h4>${E[k].x.split('\n\n').map(p => `<p>${p.replace(/\n/g, '<br>')}</p>`).join('')}</div></div>`).join('')}`})); };
// blocks that come in a family: one text, then the shapes it comes in
const family = (title, sets) => { const out = []; for (let i=0;i<sets.length;i+=3) out.push({title, html:`${i ? '' : `<h2>${title}</h2>`}${sets.slice(i, i+3).map(([k, ...rest]) => { [k, ...rest].forEach(q => seen.add(q)); return `<div class="blk">${ic(k)}<div><h4>${E[k].t}</h4><p>${E[k].x}</p></div></div>${rest.length ? `<div class="fam">${rest.map(q => `<span title="${E[q].t}">${ic(q)}<small>${E[q].t.replace(E[k].t.replace(/s$/, ''), '').trim() || E[q].t}</small></span>`).join('')}</div>` : ''}`; }).join('')}`}); return out; };
const shape = (b, L='stairs slab wall') => [b, ...L.split(' ').map(s => b.replace(/s$/, m => /bricks|tiles/.test(b) ? '' : m) + '_' + s)].filter(k => E[k]);
// films: [scene, title, caption]; a scene with its own cases gets its buttons (pfilm, pfig)
const reel = (scene, title, cap, kind) => ({title, html:(kind === 'pick' ? pfilm : kind === 'cases' ? pfig : kind === 'plain' ? (s, c) => fig(s, c, '', 'tall') : film)(scene, cap)});
const tile = window.BEASTTILE, who = L => `<h4 class="wh">Who you meet</h4><div class="wall five">${L.map(tile).join('')}</div>`;
const page = (title, html) => ({title, html:`<h2>${title}</h2>${html}`});
// a biome: its shot, what it is like, and the landmark's own guide entry
const land = (name, shot, cap, body, mark, facts, folk) => { if (mark) seen.add(mark); return {title:name, html:`<h2>${name}</h2>${pic('g-' + shot, cap)}<p>${body}</p>${mark ? `<h4 class="wh">${E[mark].t}</h4>${text(E[mark].x)}` : ''}${facts ? tb(['',''], facts, 'facts') : ''}${who(folk)}`}; };

seen.add('below').add('the_sky'); // told by 'Caves of the End' and 'Getting up there'

const CH = [
['start', 'Welcome to the End', () => [
  one('welcome', {}),
  one('the_road', {}),
  {title:'A cluster', html:fig('domain','The Eyrie under its storm, ringed by satellite islands inside the dragon’s domain.','', 'tall')},
  page('From the sea to the sky', `<p>The End is stacked in layers, and each is a different kind of place.</p>${tb(['Height','What is there'],[
    ['304 to 447','<b>The sky.</b> The dragons’ own islands above the Starveil: High Roosts, Halos, Wyrm Cradles, Starward Shoals.'],
    ['about 145 to 175','<b>The breath clouds</b> over a living domain. They rise and sink with the moon.'],
    ['20 to 130','<b>The islands.</b> Ten biomes, cities, wells, dungeons and dragons.'],
    ['under the islands','<b>Caves</b> cut through the big ones, and the <b>Inverted Shelf</b>, a land that hangs upside down.'],
    ['-14 to -50','<b>The deep layer.</b> Dark shoals, sculk and water that floats.'],
    ['the bottom','<b>The sea of Void Tears.</b> Fall in and you come out in the Overworld.']])}`),
  ...cards('What to carry', ['end_guide','cluster_chart','keeper_survey','trial_key','draconic_compass','drifting_ender_eye','amethyst_spyglass','architectural_fragment','music_disc_lattice'])]],
['first-session', 'A first session', () => window.SESSION],
['strongholds', 'Getting there', () => [
  one('getting_there', {shot:['arrival', 'An arrival room among the chorus']}),
  reel('cluster', 'A stronghold cluster', 'The main stronghold in the middle, Threshold Strongholds round it. An Eye flies to the nearest.', 'plain'),
  reel('entry_stronghold', 'Inside a Threshold Stronghold', 'From the pillagers’ camp at the stair down to the portal room.'),
  reel('entry_murals', 'The murals', 'The builders left pictures for whoever came next: the frame, the key, the wells.'),
  reel('entry_frame', 'Filling the frame', 'The 2x2 frame, with two, three or four sockets and always two Eyes missing, and the trip home.', 'pick'),
  reel('entry_arrival', 'The arrival room', 'A roofless hall on a satellite island: the frame home, and the gates.'),
  page('The arrival court', `${pic('g-arrival-court', 'The court, pale against the plain')}<p>About thirty blocks from most arrival rooms lies a small ruin of pale brick and purpur. The First came this way long before you. Their old doorway lies flat in the paving, and it takes nobody anywhere now.</p><p>It has one of three shapes: two tall pylons, a ring of standing stones about a taller gate, or a pair of pylons that has come down.</p><p>At the far end stand two things worth the walk. One is an End Rod on dark stone, which nearly always points to the nearest well of the First. The other is an urn, with Architectural Fragments in it and often Ender Pearls or Chorus Fruit.</p>`),
  page('The way to the Eyrie', `${pic('g-arrival-gate', 'A Rift Gate still held by the dragon’s chains')}<p>The arrival room’s Rift Gate goes to the dragon’s island. Its chains come off in one of two ways: use a <b>Threshold Key</b> on it, or kill the dragon. A freed gate stays free, even if the dragon returns.</p><p>The other lit gates in the room lead to dungeon islands. Look at any gate and it tells you where it goes.</p>`),
  page('The Threshold Keeper', `${pic('g-keeper-hall', 'The Keeper risen in its hall')}<p>A Keeper’s Survey marks its hall with a red X, far out in the Wastes. A waystone on a satellite island may take you straight there.</p><p>Stand near it and it wakes. Break its line with the pillars, hit it when it opens up after a sweep, and watch for its Eye. It leaves each fighter a Threshold Key, and its vault holds a Rift Gate and a map to the next dungeon.</p>${who(['Threshold Keeper','Shellward','Chainbound Crawler'])}`),
  reel('entry_main_portal', 'The main stronghold', 'The other door. Its portal drops you on the Eyrie, right under the dragon.')]],
['biomes', 'The islands', () => [
  one('biomes', {shot:['land-grove-high', 'A Chorus Grove, with an Eyrie’s towers behind it']}),
  page('A land that lives and dies', `<p>Every biome knows whether a dragon lives near. The same place is lush under a living one and grey once it is gone, and it changes slowly, even where you have already walked.</p><div class="shots">${[['life-1','Alive'],['life-2','Dying'],['life-3','Dead'],['life-4','Coming back']].map(([f, c]) => `<figure><img src="shots/g-${f}.jpg" alt="${c}" loading="lazy"><figcaption>${c}</figcaption></figure>`).join('')}</div><p>Moss turns to ash, pools dry up, coral bleaches, Duskcaps dim and stop bouncing you. A reborn dragon or a placed Dragon Heart brings it all back.</p><p>Two places do not care: the Crystal Shelf and the Void Kelp Forest.</p>`),
  land('End Wastes', 'land-wastes', 'Open Wastes, with a waymark arch', 'The commonest land, and the quietest: End Stone, scattered islands, a little chorus. It is where Ragwings nest and where the First live.', 'waymark_arches', null, ['Scutter','The Lith','Ragwing','The Hollow','The Onlooker']),
  land('Obsidian Wastes', 'land-obsidian', 'Black glass over End Stone', `Dark and jagged. The First quarried here, and their old lift frames still stand over the pits.</p>${pic('g-land-islet', 'An islet burst in two', 1)}<p>About a third of its small islets have burst in two, with glowing glass on the broken faces and Hoard Crystals in the split. From others a trail of splinters leads off, a jump apart.`, 'shard_crown', null, ['Shardmole','The Peeled','Scutter','The Onlooker']),
  land('The Ribbons', 'land-ribbons', 'Strips of stone in two layers, crossing over the void', 'Long, wide strips of End Stone that cross above and below one another, with almost nothing on them. Void Drifters run in the tears beneath.', 'waypost', null, ['Void Drifter','The Lith','Puffwisp']),
  page('Riding the wind', `${pic('g-wind-fin', 'A wind fin on a Ribbon')}<p>The wind in the End always blows the same way, and it has worn the rock of the Ribbons into tall fins that stand edge-on to it.</p><p>Where it meets a wall of rock at least four blocks high it has to go up, and it takes you with it. Glide an Elytra along the face and the wind holds you up and carries you on the way you look, hardest in a gust. Dust streaming up the rock shows you where. An island’s cliff works in any biome, and so does a wall you build yourself.</p>`),
  {title:'A Waypost', html:`<h2>A Waypost</h2>${pic('g-land-waypost', 'The upper door: walk in below, come out on the strip above')}${pic('g-land-arch', 'A Waymark Arch in the Wastes, its opening toward a well')}`},
  land('Chorus Grove', 'land-grove', 'Under the Parasols', 'Tall leaning pith trees with broad flat crowns, and all three kinds of chorus below. The only wood in the End comes from here.', 'elder_pith', null, ['Chorus Crawler','The Vaulter','Chorus Moth','Wyrm','Aberrant Enderman']),
  land('Breath Fen', 'land-fen', 'Tear pools at the foot of a Rookery Stack', 'A mossy hollow that steps down to ponds of Void Tears, some with an islet in the middle. Breathblooms grow along the shore, so look for a fen’s breath by its tears. The biggest herds of Breath Grazers feed here. When its dragon dies the ponds dry out and the Peeled wander in.', 'rookery_stack', null, ['Breath Grazer','Tear Frog','Tear Cube','Void Mote','The Peeled']),
  land('Duskcap Forest', 'land-duskcap', 'Lit caps over a floor of sprouts', 'Giant glowing mushrooms. A lit cap throws you up and takes your fall, so you cross the forest by jumping from one to the next. In a dead land they go dark, throw you lower and take only half the fall.', 'elder_duskcap', null, ['Puffwisp','Wyrm Shadow','Seam Crawler','Breath Grazer']),
  land('Crystal Shelf', 'land-shelf', 'Spires on a high shelf', 'Cyan crystal in tall spires with glowing points, which ring when a gust passes. Near a natural Drift Crystal everything falls slowly, and Shelf Crystal grows on every face.', 'crystal_cathedral', null, ['Shardmole','The Onlooker','Shellless Shulker','The Lith']),
  land('Void Kelp Forest', 'land-kelp', 'Tendrils hanging from the islands’ edges', 'Long glowing tendrils hang from every island, all of them ladders. Their pods feed Void Drifters, so this is where to come for a ride.', 'kelp_bell', null, ['Void Drifter','Tear Frog','Void Mote','Tear Cube']),
  land('First Margin', 'land-well', 'A well with its Waymast', 'Quiet ground kept clear round the First’s wells. Causeways run out from each one toward the next.', 'waymast', null, ['The First','Void Mote','Aberrant Enderman']),
  page('Finding a well', `${pic('g-margin-cairns', 'Great cairns on the islands round a well', 1)}<p>The First’s cairns stand thicker and taller the closer you are to a well, and the step or arm near the top of each one points to it. A great cairn can be seen from the next island. One that has fallen points nowhere.</p>${pic('g-margin-cairn', 'A lit cairn as the beat goes by', 1)}<p>Every 20 seconds the well beats. A little cyan light lifts off the ground and runs outward, and flares at the head of each cairn it passes. It reaches about 150 blocks, and it always runs away from the well, so walk toward where it came from.</p>`),
  one('inverted_shelf', {shot:['shelf-edge', 'Caught at the edge, just before you flip'], who:['Void Drifter','Seam Crawler','Puffwisp']}),
  one('upfall_chandelier', {shot:['shelf-chandelier', 'The chandelier from right below'], more:pic('g-shelf-walk', 'Walking the ceiling, with End Rods below you')})]],
['caves', 'Under the islands', () => [
  page('Caves of the End', `${pic('g-cave-marks', 'Over a Lantern Hollow, a Deep Breach, a Weeping Grotto and a Heart Hollow')}<p>Many islands are hollow. Something tall stands over every way in, and each kind of cave has its own, so you can tell from across the land what is below.</p>${tb(['Look for','Below'],[
    ['A hooked horn of dark slate','A <b>Weeping Grotto</b>, for Void Tears and frogs'],
    ['An arch of pale roots, and moths at night','A <b>Lantern Hollow</b>, for Moth Dust and chorus'],
    ['Giant amethyst round a vent','A <b>Crystal Hollow</b>, for amethyst, and trouble'],
    ['A ring of tall slate fangs','A <b>Deep Breach</b>, the way down'],
    ['A cage of Heartvein','A <b>Heart Hollow</b>, with a Dragon Heart in a tree']])}`),
  one('weeping_grotto', {shot:['cave-weeping', 'Pools stepping down in the dim'], who:['Tear Frog','Tear Cube','Void Mote','Seam Crawler']}),
  one('lantern_hollow', {shot:['cave-moths', 'A Lantern Hollow by night, moths out over the garden'], who:['Chorus Moth','Seam Crawler']}),
  one('crystal_hollow', {shot:['cave-crystal', 'The Choir Tree'], who:['Chime Crawler']}),
  page('Making the tree sing', `<p>Every giant crystal in a hollow rings a note of its own, and the longest rings lowest. Left alone, one hums now and then and its neighbour answers.</p><div class="shots one low">${[['choir-still','At rest'],['choir-ring','Touched or shot, a crystal lights up and rings for a minute'],['choir-song','With three in four ringing, the Choir Tree sings them all in turn']].map(([f, c]) => `<figure><img src="shots/g-${f}.jpg" alt="${c}" loading="lazy"><figcaption>${c}</figcaption></figure>`).join('')}</div>`),
  one('heart_hollow', {shot:['cave-heart', 'The Heart Tree']}),
  {title:'The Heart Tree', html:`<h2>In its cradle</h2>${pic('g-cave-cradle', 'The Dragon Heart in the trunk')}${text(E.pulse_pod.x)}${pic('g-cave-pods', 'Pulse Pods, ripe', 1)}`, k:seen.add('pulse_pod')},
  one('deep_breach', {shot:['cave-breach', 'The mouth of a Deep Breach'], more:pic('g-cave-breach-pool', 'The pool at the bottom, there to catch you', 1)}),
  ...cards('What the caves grow', ['weeping_stone','moth_roost','chime_nest','breathing_slate','heartvein'])]],
['void', 'The deep layer', () => [
  one('deep_layer', {shot:['deep-shoal', 'A shoal, moss on its back and the fog below']}),
  page('On a shoal', `${pic('g-deep-top', 'Abyss Moss is light enough to keep the dark things off')}<p>The deep is dim but not dangerous where the moss glows. Look on the rims for Hoard Crystal, and underneath for the long keels of stone that hang toward the sea.</p>${text(E.abyss_moss.x)}`),
  one('hanging_waters', {shot:['waters-lake', 'A lake with nothing under it'], who:['Void Drifter','Tideray','Bellfish','Deepwisp','Reedlance']}),
  page('Swimming in the air', `${pic('g-waters-swim', 'Void Tendrils grow up from a lake’s bed', 1)}${pic('g-waters-cairn', 'A drowned cairn of the First, one light still burning', 1)}${pic('g-waters-below', 'From below, light comes through the water', 1)}`),
  one('hushed_shoals', {who:['Seam Crawler']}),
  one('bone_shoals', {shot:['bones-ribs', 'Inside the ribs, looking up the neck'], who:['Knucklebone']}),
  page('The breath still in it', `${pic('g-bones-breath', 'The skull breathes out')}<p>The light sets out from the tail every three minutes while someone is there, and takes about 13 seconds to reach the skull. Follow it. Bones that stay bright behind it are full of marrow.</p><div class="shots"><figure><img src="shots/g-bones-tail.jpg" alt="The way in, up the tail" loading="lazy"><figcaption>The way in, up the tail</figcaption></figure><figure><img src="shots/g-bones-light.jpg" alt="The light goes by" loading="lazy"><figcaption>The light goes by</figcaption></figure></div><p>The bone lying in your way may be somebody’s house.</p>${pic('g-knucklebone-house', 'Two Knucklebones that were given Skeleton Skulls, and what they left behind', 1)}`),
  ...cards('What the bones give', ['marrow_bone','dragon_marrow','bone_plume']),
  one('drowned_reliquary', {shot:['dg-reliquary', 'The Trial Core on the dais']}),
  page('The way back up', `<p>There are five ways out of the deep, and none of them needs an Ender Pearl.</p>${tb(['',''],[
    ['A Deep Breach','Ride its Breathing Slates from ledge to ledge.'],['A Great Spout','Stand in it and it carries you to the top of a big island.'],['Void Tendrils','Some of the Kelp Forest’s reach all the way down. Climb.'],['A Void Drifter','Leaps from the sea to a low island.'],['The sea','Fall in, and you are home in the Overworld.']], 'facts')}${who(['Void Drifter','Tear Cube','Seam Crawler'])}`)]],
['sky', 'The sky', () => [
  one('sky_layer', {shot:['sky-roost', 'A High Roost']}),
  page('Getting up there', `<p>Until you have killed a cluster dragon, its chain drags you back if you try to glide up. So the first trip is on something else.</p>${tb(['',''],[
    ['A living Eyrie','Something rises by the Roost while its dragon is calm. Step in and it lifts you to just under the veil. Once you have killed a dragon it takes you all the way.'],
    ['An Elder Wyrm','Tame one with Coral Dust and ride it up. No chain holds its rider.'],
    ['Stormglass','A Lift Pad set on it reaches 320 blocks: a road you build once.'],
    ['A Fixed Star','On a trip through the Lattice, look at one and jump to come out on its Halo.'],
    ['Wings','After your first kill, the sky is open. Fly.']], 'facts')}${pic('g-sky-glass', 'Stormglass on a Roost’s rim', 1)}${text(E.stormglass.x)}<p>To come down, jump. The veil catches you.</p>`),
  one('elder_perch', {shot:['sky-perch', 'The nest on its twisted spire'], who:['Elder Wyrm','Veilwing','Wyrm']}),
  one('elder_aerie', {shot:['aerie-nest', 'The great nest, with its Trial Core'], more:`<div class="shots">${[['aerie-crag','A hollow crag'],['aerie-claw','A crown of claws'],['aerie-ribs','A hanging ribcage']].map(([f, c]) => `<figure><img src="shots/g-${f}.jpg" alt="${c}" loading="lazy"><figcaption>${c}</figcaption></figure>`).join('')}</div>`, who:['Wyrm','Elder Wyrm']}),
  page('The Halo', `${pic('g-sky-halo', 'Broken rings, with Drift Crystals to leap the gaps', 1)}<p>Two or three rings of stone round a pale core, far out over the Wastes. The rings are broken, and the Drift Crystals at the breaks let you leap across to the middle.</p>${pic('g-sky-star', 'The Fixed Star, held in its cage of End Rods', 1)}${text(E.fixed_star.x)}`),
  one('starward_observatory', {shot:['obs-outside', 'The bowl under its star, seen from outside the Halo'], more:`${pic('g-obs-inside', 'The Trial Core on the star map')}${tb(['',''], [['In the vault','First Liquid, Stormglass, Shulker Shells, Architectural Fragments and maps, sometimes an Anchored Upgrade'],['No Threshold Key','It never holds one.']], 'facts')}`, who:['Shellless Shulker','Aberrant Enderman','Wyrm Shadow','Shellward']}),
  page('Floors up in the sky', `<p>The sky’s dungeons are fought on ground of their own too. In the ribcage and the crag, a gust passes over you in a hollow two blocks deep.</p><div class="shots">${[['sf-ribs','Hanging ribcage: wallows worn on either side of the jaws'],['sf-crag','Hollow crag: furrows raked in from the mouth'],['sf-claw','Crown of claws: the ridge an elder pushed up as it lay coiled'],['sf-dial','Starward Observatory: a dial that climbs a step an hour and comes down again']].map(([f, c]) => `<figure><img src="shots/g-${f}.jpg" alt="${c}" loading="lazy"><figcaption>${c}</figcaption></figure>`).join('')}</div>`),
  page('The Wyrm Cradle', `${pic('g-sky-cot', 'A nest woven of long bones, on its rock above the storm', 1)}<p>High over a dragon’s domain, rocks with nests woven of long bones on top. Wyrm Eggs lie in them, and the Wyrms that laid them are never far.</p>${pic('g-sky-eggs', 'A clutch in its nest', 1)}<p>Take one and they come for you. Set it in a domain and it hatches yours.</p>${pic('g-sky-way', 'A ribbed ridge from one nest to the next', 1)}<p>Winding ridges lead from nest to nest under ribs of bone. Leap the gaps, and bottle the Breathblooms on the way.</p>${who(['Wyrm','Elder Wyrm','Veilwing'])}`),
  one('the_moult', {shot:['moult', 'The needles and the skins slung between them'], more:`<div class="shots">${[['moult-walk','A walk of skins to the tallest needle'],['moult-tail','Into the Great Skin at its tail'],['moult-dragon','A Veilwing on its seat']].map(([f, c]) => `<figure><img src="shots/g-${f}.jpg" alt="${c}" loading="lazy"><figcaption>${c}</figcaption></figure>`).join('')}</div>`, who:['Veilwing','The Rasp','Skyray','Skylance','The Onlooker','Wyrm']}),
  ...cards('What the Moult gives', ['dragon_slough','slough_tatters','second_skin']),
  page('The Starward Shoals', `${pic('g-sky-shoals', 'A shoal of islets over the storm, all nosing the same way')}<p>Everywhere else up here: long leaning islets that hang together like a shoal of fish, some with a stand of chorus, some with a pool. All of them nose toward the nearest Halo, so follow them to its star. A Spore Puff on one throws you to the next.</p><div class="shots"><figure><img src="shots/g-sky-pool.jpg" alt="An islet with a tear pool" loading="lazy"><figcaption>A tear pool</figcaption></figure><figure><img src="shots/g-sky-chorus.jpg" alt="An islet with chorus" loading="lazy"><figcaption>A stand of chorus</figcaption></figure></div>${who(['Skyray','Moonfish','Puffwisp','The Onlooker','The Lith'])}`),
  page('Ruins in the sky', `<p>About three in ten chains of islets carry a ruin, a few stepping stones off the largest.</p>${pic('g-sky-tower', 'The Torn Tower', 1)}<p><b>The Torn Tower.</b> Three storeys of an End City tower, still on the ground it tore loose with. Climb the stairs inside, past two shulkers, to a chest on the open top floor. It holds a city’s treasure.</p>${pic('g-sky-mooring', 'The Slipped Mooring', 1)}<p><b>The Slipped Mooring.</b> An islet that a great chain once held. The chain hangs through a shaft in it, its last link still clenched round a piece of what it was tied to. A Driftvine takes you down and back up, to a brick ledge at the top. Two of the First’s Urns lie there, with Hoard Crystals.</p>${who(['Skyray','Moonfish','Veilwing'])}`),
  page('Carried by the schools', `${pic('g-sky-slip', 'Slipstream, from a pack of Skyrays')}<p>Glide among three or more of the sky’s small swimmers and they help you along.</p>${tb(['',''],[['Skyrays','Slipstream: you are driven on the way you look.'],['Moonfish','Buoyancy: you are lifted.'],['Skylances','A climb costs you no speed.'],['A giant Puffwisp','Fly into it and it throws you up about thirty blocks, still gliding.']], 'facts')}<p>Threads of light off your wings, or bubbles streaming up round you, show that they have you. Slipstream and Buoyancy stay with you for a few seconds after you leave the school.</p><p>A Lead holds a Skyray, a Moonfish or a Skylance. Let three of a kind go over your base and you have a school of your own there.</p>${who(['Skyray','Moonfish','Skylance','Puffwisp'])}`),
  one('migration', {who:['Skyray','Moonfish']}),
  page('The storm sea', `${pic('g-sky-sea', 'The storm under the islands')}<p>This is the dragons’ land, and their storm lies under all of it, whether the domain below still lives or not. Its towers stand up among the islands, and through the rents you see the veil.</p><p>For all that, the dragons themselves are seldom seen. A Veilwing comes by every couple of minutes, nearly always alone.</p>${who(['Veilwing','Wyrm'])}`),
  page('Storms adrift', `${pic('g-sky-storm', 'Rain falling from a drifting bank')}<p>Pieces of the storm break off and wander, at every height. From outside one is a slow violet mountain. Inside you see almost nothing, and neither does whatever is following you.</p>${pic('g-sky-storm-over', 'A bank from above')}`),
  one('starfall', {})]],
['dragon', 'Dragons and their domains', () => [
  one('domains'),
  reel('dragon_tide', 'The breath tide', 'Eight days in 24 seconds. The clouds sink and climb with the moon.'),
  reel('dragon_ground', 'A Chain Post at work', 'Glide under the clouds near one and it brings you down. Break it and that sky is yours.'),
  one('the_dragon', {shot:['fight-hover', 'An Eyrie Sovereign over its own island'], who:['Eyrie Sovereign','Ragwing','Eyas','Veilwing','Wyrm']}),
  one('dragon_fight', {shot:['fight-breath', 'The breath sweep: a thick stream of it, from one side to the other']}),
  page('Reading its attacks', `<p>Watch the dragon itself. Its lines blaze as it gathers a blow, its wind tears at the path it will take, and the ground shakes loose where the blow will fall.</p><div class="shots">${[['fight-breathe','It turns its head to one side and breathes in: get under its chest'],['fight-wind','Wind along its path: the rake comes next'],['fight-rake','The rake, two furrows wide: stand between them'],['fight-tremble','The ground trembles where it will dive'],['fight-starfall','…and it lands'],['fight-tower','Chips fly off the part of a tower it will sweep'],['fight-crystal','A crystal’s chain rears: land, or get behind something'],['fight-ground','On the ground: your turn']].map(([f, c]) => `<figure><img src="shots/g-${f}.jpg" alt="${c}" loading="lazy"><figcaption>${c}</figcaption></figure>`).join('')}</div>`),
  one('crystal_towers', {shot:['tower-foot', 'The caged ladder, a gravity crystal at its foot']}),
  page('Three ways up', `<div class="shots one low">${[['tower-stair','A ruined stair, seen from its foot'],['tower-top','A watchtower’s top, its crystal caged'],['tower-far','The ring of towers round the Eyrie']].map(([f, c]) => `<figure><img src="shots/g-${f}.jpg" alt="${c}" loading="lazy"><figcaption>${c}</figcaption></figure>`).join('')}</div>`),
  one('chain_anchor'),
  reel('dragon_kill', 'The kill', 'The storm comes down as fog, and every chain on the island falls.'),
  reel('dragon_destab', 'Ten days after', 'What happens to a domain once its dragon is gone.'),
  reel('dragon_resummon', 'Bringing it back', 'The Heart in the nest, crystals on the towers, and the dragon rises again.'),
  page('The Sovereign’s nest', `${pic('g-eyrie-nest', 'The nest, with the Eyrie Spire behind it', 1)}<p>The Eyrie Sovereign sleeps on a crag near the middle of its island, in a scorched hollow under the ribs of something far bigger. One side of the hollow is open, and that is the way in.</p>${pic('g-eyrie-hoard', 'Ribs round the hollow, and the hoard at the back', 1)}<p>Its hoard is heaped against the back, so a thief has to pass the sleeper. There are Hoard Crystals and pieces of the End Cities, and up to two urns that can hold Architectural Fragments, a Hoard Crystal, a Dragon Scale, a Shulker Shell, a diamond or an Echo Shard.</p>`),
  page('The Eyrie Spire', `${pic('g-eyrie-spire', 'The Spire, pale below and purpur above')}<p>A broken tower near the nest. Its lower half is End Stone Brick on a dark slate root. The upper half has come away and floats over the break.</p><p>In its forecourt lies the portal home, always lit, and a spent Void Altar stands by. The Eyrie Vault is in the small pod that floats beside the upper half, across a short bridge. It opens for a Dragon Scale, once for each player, after the dragon has died.</p>`),
  page('A Ragwing’s nest', `<p>A Ragwing has no Eyrie, so it builds. It drags whole chorus boughs and long bones into a rim, and beds the inside with chorus litter and its own scales. One side is trodden low, where it comes and goes.</p>${pic('g-nest-above', 'The nest from above, on ground its breath has burnt', 1)}<div class="shots">${[['nest-way','The low side'],['nest-in','What it carried off']].map(([f, c]) => `<figure><img src="shots/g-${f}.jpg" alt="${c}" loading="lazy"><figcaption>${c}</figcaption></figure>`).join('')}</div><p>Against the high side lies what it stole from the cities: Hoard Crystal, purpur, an End Rod and an urn. The urn can hold Architectural Fragments, a Hoard Crystal, a Dragon Scale, a Shulker Shell or a diamond.</p>`),
  ...cards('What a dragon leaves', ['dragon_heart','dragon_scale','scale_pile','wing_membrane','dragonwing_elytra','anchored_upgrade_smithing_template','chain_post','wyrm_egg'])]],
['first', 'The First', () => [
  one("the_first", {shot:["well-near", "A well and the First who keep it"], who:['The First','The Hollow','Void Mote','Aberrant Enderman','The Peeled']}),
  {title:'Six roles at a well', html:window.BOOK.pages.find(p => p.title === 'Six roles at a well').html},
  reel('network_offer', 'At the well', 'Pick an offering and throw it in.', 'pick'),
  reel('wastes_xp', 'Watch the XP move', 'One well, one afternoon.'),
  reel('network_well', 'Draining a well', 'One bottle takes it all. Do it too often and they remember.', 'pick'),
  reel('network_table', 'What they like to hear', 'Goat horns, note blocks and a jukebox by the well.', 'pick'),
  reel('network_peeled', 'Back into the well', 'Lead a Peeled to a well and one of the First comes out.'),
  reel('network_wayfinder', 'Walking with a Wayfinder', 'Give it a Bottled Void Mote and it walks you to the next well.'),
  reel('network_pilgrim', 'A pilgrim’s night', 'Now and then one of them visits the Overworld.', 'pick'),
  one('ender_chest'),
  ...cards('Things of the First', ['void_well','well_heart','first_liquid','sealed_first_liquid','first_trinket','end_respawn_anchor','first_urn','hollow','bottled_void_mote','fragment_rubble'])]],
['cities', 'Cities and vaults', () => [
  one('cities_and_vaults', {shot:['city-far', 'A living city over its island'], who:['Shellless Shulker','End Brewer','The Custodian','The Ingestor']}),
  reel('cities_tour', 'A city, walked through', 'While its dragon lives: the altar, the vaults, the caged Brewer, the ship.'),
  reel('cities_decay', 'Ten days after the kill', 'The same city coming apart.'),
  reel('cities_brewer', 'Caged and feral Brewers', 'On a city’s ship, loose in a ruin, and budding.', 'pick'),
  page('Up the tower and out to the ship', `${pic('g-city-altar-far', 'The tallest tower, with the altar’s posts lit on its roof', 1)}<p>The Void Altar stands on the roof of the tallest tower, among four lit posts that show from below. Climb the tower and take the Chorus Ladder out of its top room. In a ruin that tower still stands, so you can always reach the altar on foot.</p><div class="shots">${[['city-altar-roof','The roof'],['city-lift-foot','A lift beside the tower']].map(([f, c]) => `<figure><img src="shots/g-${f}.jpg" alt="${c}" loading="lazy"><figcaption>${c}</figcaption></figure>`).join('')}</div><p>Most cities have a quicker way. A gravity crystal at the tower’s foot lifts you past the roof. In a living domain a bridge may end in a jetty: its crystal lifts you to a mast, and the crystal there lies on its side and carries you across to the End Ship, where it sets you down on the stern. An Elytra flies straight through the beam.</p><div class="shots">${[['city-lift-jetty','The jetty and its mast'],['city-lift-ship','Across to the ship']].map(([f, c]) => `<figure><img src="shots/g-${f}.jpg" alt="${c}" loading="lazy"><figcaption>${c}</figcaption></figure>`).join('')}</div>`),
  page('The undercroft', `${pic('g-city-undercroft', 'The hall under a living city, from the foot of the stair')}<p>Some cities have a trial hall under them. In the middle of the ground floor an End Rod stands on a post, and a stair winds down round it into the island.</p><p>Below, a Trial Core waits among four pillars, with a Trial Vault on the dais behind it. Three waves come, and they are the city’s own creatures: Shellless Shulkers, and Stilled that have broken their irons. A Shulker leads the last wave, or in a Decaying City a Stilled. From the second wave on, blocks of purpur drop from the ceiling. The vault pays everyone who fought, and you can do it again after half an hour.</p><div class="shots">${[['city-under-vault','The vault under its window'],['city-under-worn','Under a Decaying City']].map(([f, c]) => `<figure><img src="shots/g-${f}.jpg" alt="${c}" loading="lazy"><figcaption>${c}</figcaption></figure>`).join('')}</div>${tb(['',''], [['In the vault','Shulker Shells, Hoard Crystals, Architectural Fragments, amethyst, sometimes an Anchored Upgrade'],['In a Decaying City','The hall is worn and partly fallen in. Fewer Stilled come, with Endermites and one of the Peeled beside them, and the vault holds Echo Shards in place of amethyst.'],['No Threshold Key','A city is no short cut to the dragon.']], 'facts')}${who(['Shellless Shulker','The Stilled','The Peeled'])}`),
  one('enchanting', {shot:['city-altar', 'A Void Altar. The crystal’s colour names its rune.']}),
  ...cards('Void enchantments', ['void_altar','void_enchantment','enchantment.voidstep','enchantment.first_sight','enchantment.voidbane','enchantment.homing','enchantment.pinning','enchantment.rebound','golden_chorus_fruit']),
  ...cards('Shots and shields', ['shell_shield','chain_crossbow','chained_arrow','slingshot','pith_slingshot']),
  page('Vaults', `${pic('g-city-vault', 'A Guarded Vault, still chained')}<p>Most loot out here sits in vaults. It comes out as items, once for each player, and no screen opens.</p>`),
  ...cards('Vaults and relays', ['guarded_vault','top_vault','cracked_vault','eyrie_vault','ruin_vault','ender_relay','crafted_ender_relay','ender_bundle','hoard_crystal']),
  reel('cities_relay', 'Relays', 'Your ender chest, out in the End.', 'pick')]],
['vaults', 'Dungeons', () => [
  one('dungeons', {shot:['dg-real', 'A Trial Core waiting in its arena'], title:'Dungeons'}),
  page('Every arena has its own ground', `<p>No two kinds of arena are fought the same way. The ridges and steps give you the high side.</p><div class="shots">${[['ar-forge','Keeper Chain-Forge: casting plates with lanes between them'],['ar-chime','Chime Warren: a valley between two crystal ridges'],['ar-cistern','Drowned Cistern: a drained stepwell'],['ar-curtain','Drowned Curtain: troughs across the sea bed'],['ar-spire','Fallen Spire: a cracked floor'],['ar-hive','Shulker Hive Spire: combs of every height']].map(([f, c]) => `<figure><img src="shots/g-${f}.jpg" alt="${c}" loading="lazy"><figcaption>${c}</figcaption></figure>`).join('')}</div>`),
  page('More arenas', `<p>The core, the vault and the way in always stand on level ground. A trench two blocks deep keeps you out of a gust.</p><div class="shots">${[['ar-pith','Hollow Pith: growth rings that rise round you'],['ar-crypt','Lantern Crypt: open graves'],['ar-road','The Long Road: a causeway between ditches'],['ar-spore','Sporehall: swelling caps'],['ar-sunken','Sunken First Reliquary: half of it gone down in shelves'],['ar-upturned','Upturned: pits and heaps']].map(([f, c]) => `<figure><img src="shots/g-${f}.jpg" alt="${c}" loading="lazy"><figcaption>${c}</figcaption></figure>`).join('')}</div>`),
  page('The room fights too', `<p>Many arenas have traps, and each kind stirs before it strikes. In some rooms the floor heaves outward from the Trial Core, and you jump that. Where the ground’s grit floats up, a lift is about to throw you.</p><div class="shots one low">${[['dg-hole','A ragged hole with the void in it blinks you across the room. Step round it.'],['dg-gust','Dust runs along the floor, and then a gust sweeps the same way. Get out of its path.'],['dg-fall','A loose block shakes overhead before it drops.']].map(([f, c]) => `<figure><img src="shots/g-${f}.jpg" alt="${c}" loading="lazy"><figcaption>${c}</figcaption></figure>`).join('')}</div>`),
  page('Each dungeon’s own prize', `<p>About three vaults in ten also pay a prize that suits their dungeon.</p><table>${[['Chime Warren','Chime Nest or Tuning Fork'],['Drowned Cistern','Tether Lead or Pulse Pods'],['Drowned Curtain','Chorus Saddle'],['Drowned Reliquary','First Trinket or Bottled Void Motes'],['Fallen Spire','End Respawn Anchor or Ender Bundle'],['Hollow Geode','Amethyst Spyglass'],['Hollow Pith, quiet','Golden Chorus Fruit'],['Lantern Crypt','Moth Roost'],['The Long Road','Ender Relay or Draconic Compass'],['Shulker Hive Spire','Ender Bundle'],['Sporehall','Spore Puffs or Chorus Saddle'],['Sunken First Reliquary','First Trinket'],['Upturned','Gravity Crystals or Lift Pads'],['Wayfarer Ruin, living','Draconic Compass'],['Wayfarer Ruin, quiet','Amethyst Spyglass']].map(([a, b]) => `<tr><td>${a}</td><td>${b}</td></tr>`).join('')}</table><p>If a dungeon with two prizes has a quiet form, that form pays only the first. A living Lantern Crypt pays its Moth Roost half as often.</p>`),
  one('strayed_halls', {shot:['stray-door', 'A stray doorway in a Crystal Hollow'], more:`<div class="shots">${[['stray-platform','Three doors: one of them leads on'],['stray-arena','The arena at the end']].map(([f, c]) => `<figure><img src="shots/g-${f}.jpg" alt="${c}" loading="lazy"><figcaption>${c}</figcaption></figure>`).join('')}</div><p>Each cave has shaped its own arena. The Grotto’s has sunk basins of tears, the Crystal Hollow’s tilted plates with amethyst at the rim, and a great root winds through the Lantern Hollow’s. The Heart Hollow’s has four sunk chambers, and the Deep Breach’s is torn in two, one side heaved up.</p>`}),
  one('dungeon_themes', {bare:1}),
  ...cards('The core and the vault', ['trial_core','trial_vault'])]],
['travel', 'Getting about', () => [
  one('rift_gates'),
  reel('network_moves', 'One half’s life', 'Every move cracks it. It survives six, and breaks when you mine it after that.'),
  reel('network_altar', 'Mending a gate', 'An XP Altar burns sculk to make it whole.', 'pick'),
  reel('network_tune', 'Tuning a pair', 'Strike the fork with a material in your other hand, and the far end moves to that dimension.', 'pick'),
  reel('network_leash', 'Through the gate', 'With animals on leads, short of pearls, or with something following you.', 'pick'),
  {title:'Your network, from home', html:fig('sky','Every Rift Gate is a light in the Overworld’s night sky. Drag to look round.','<button type="button" data-act="spy">Spyglass</button>', 'tall')},
  ...cards('Gates and their tools', ['rift_gate','rift_tether','broken_rift_gate','severed_tether','tuning_fork','xp_altar']),
  one('far_travel', {bare:1}),
  reel('network_shift', 'The ladder', 'One step up the dimensions, one step down, on a scale where each step is eight times the last.'),
  one('first_sight_trip'),
  reel('maybe_firstsight', 'Through First-sight', 'What the glass shows that your eyes do not.', 'pick'),
  page('What you can ride', `${pic('g-ride-drifter', 'Void Drifters at rest under the Inverted Shelf')}${tb(['',''],[
    ['Void Drifter','Swims the tears and leaps from them. Hold jump to charge the leap. Feed it Tendril Pods.'],
    ['The Vaulter','A looping climber. Tame one and it goes where you look. A Chorus Saddle makes it quicker and sharper to turn.'],
    ['Elder Wyrm','Flies in a living domain’s breath and anywhere in the sky biomes. Steer it bare-handed. A Breathbloom on a Stick gives a burst of speed.'],
    ['The Lith','You do not steer it. Get on, and see where it goes.']], 'facts')}${who(['Void Drifter','The Vaulter','Elder Wyrm','The Lith'])}`),
  one('gravity_set'),
  reel('entry_gravity', 'One jump, five gravities', 'The same sprint and jump each time.', 'cases'),
  reel('entry_suspended', 'A bridge with no scaffolding', 'Suspended End Stone hangs inside a Drift Crystal’s field.'),
  one('moth_cocoon', {shot:['cocoon-stages', 'From right to left: lately spun, growing, nearly ready, open. The upper row is in living land'], more:`<div class="shots">${[['cocoon-feed','Two moths being fed'],['cocoon-ship','The one on an End Ship']].map(([f, c]) => `<figure><img src="shots/g-${f}.jpg" alt="${c}" loading="lazy"><figcaption>${c}</figcaption></figure>`).join('')}</div>`, who:['Chorus Moth']}),
  one('swingline', {bare:1}), one('upfall_cluster', {shot:['shelf-glide', 'Gliding up under the Inverted Shelf']}),
  ...cards('Tools for the void', ['lift_pad','drift_crystal','suspended_end_stone','upfall_crystal','upfall_shard','veined_end_stone','gravity_crystal','shelf_crystal','void_tears_bottle','void_tears_bucket'])]],
['ecosystem', 'What grows here', () => [
  ...cards('Chorus and its woods', ['chorus_pith','pith_limb','pith_joint','chorus_fronds','grove_sprout','stable_grove_sprout','unstable_grove_sprout','stabilised_chorus_plant','stabilised_chorus_flower','unstable_chorus_plant','unstable_chorus_flower','chorus_litter','stable_chorus_litter','unstable_chorus_litter'], 'Chorus grows three ways: plain, stable where a dragon holds space still, and unstable at the edges and in dying lands.'),
  reel('living_litter', 'Chorus Litter, start to finish', 'Husk off the ground, pressed into bales, planks and paper.'),
  one('breathbloom'),
  reel('living_hive', 'A Chorus Hive', 'Chorus Crawlers move in and tend one plant for you.'),
  ...cards('Moss, coral and soil', ['breath_moss','breath_moss_carpet','domain_coral','domain_coral_fan','domain_coral_block','bleached_domain_coral','bleached_domain_coral_fan','chorus_loam','pebbled_loam','crusted_end_stone','fen_silt','ashen_moss','fen_ash']),
  page('A Duskcap of your own', `<p>Little Duskcap Sprouts stand on the forest’s floor in clumps, and often in a ring round a giant’s foot. They glow while a living dragon is near.</p>${pic('g-sprouts', 'Sprouts round a giant’s foot', 1)}<p>Plant them in any dimension. Bone Meal thickens a clump, and a clump of three can grow into a Duskcap on a stalk up to 13 blocks tall. That gives you bounce caps where you want them, though a cap far from any living dragon is dim and throws you lower.</p>${pic('g-sprouts-over', 'The same floor from above', 1)}<p>Three stems in a row make three sheets of paper, and sprouts go into Duskcap Stew.</p>`),
  ...cards('Caps, crystals and tendrils', ['duskcap','duskcap_stem','duskcap_sprouts','spore_puff','small_shelf_crystal_bud','medium_shelf_crystal_bud','large_shelf_crystal_bud','shelf_crystal_cluster','void_tendril']),
  one('frays', {}),
  ...cards('From the creatures', ['chorus_nest','chorus_hive','crawler_sac','seam_cache','bound_cocoon','brewer_cage','coral_dust','moth_dust','wyrm_scale','husk_segment','void_drifter_bucket','tideray_bucket','bellfish_bucket','reedlance_bucket','deepwisp_bucket','chorus_saddle','chorus_fruit_on_a_stick','breathbloom_on_a_stick','tether_lead'])]],
['potions', 'Food and brewing', () => [
  one('food_and_brewing'),
  reel('network_brew', 'Brewing', 'Pick a chain and watch the stand work through it.', 'pick'),
  ...cards('Food', ['tendril_pods','driftberries','driftberry_jelly','drifter_fillet','cooked_drifter_fillet','grazer_flank','cooked_grazer_flank','seared_grazer_flank','breath_glazed_grazer','breath_glazed_grazer_block','grazer_stew','duskcap_stew','stabilised_chorus_fruit','unstable_chorus_fruit']),
  ...cards('For the stand and the fire', ['breath_gel','breath_gel_block','potion_clump','bottled_culture','end_furnace']),
  reel('living_pods', 'Tendril Pods', 'Picked like glow berries, and good for more than eating.')]],
['gear', 'Building', () => [
  one('building'),
  ...family('Stone', [shape('end_cobblestone'), shape('mossy_end_cobblestone'), ['worn_end_stone','end_stone_stairs','end_stone_slab','cracked_end_stone_bricks','chiseled_end_stone_bricks'], shape('mossy_end_stone_bricks'), ['scorched_end_stone'], shape('scorched_end_stone_bricks')]),
  ...family('Void Slate', [['void_slate'], shape('cobbled_void_slate'), shape('polished_void_slate'), shape('void_slate_bricks'), shape('void_slate_tiles')]),
  ...family('Wood and purpur', [['chorus_planks','chorus_stairs','chorus_slab','chorus_fence','chorus_fence_gate','chorus_door','chorus_trapdoor','chorus_button','chorus_pressure_plate','chorus_ladder'], ['chorus_wood','stripped_chorus_pith','chorus_bale'], ['crumbled_purpur','crumbled_purpur_stairs','crumbled_purpur_slab','crumbled_purpur_pillar']]),
  ...family('Litter bricks', ['', 'stable_', 'unstable_'].map(p => [p + 'chorus_litter_block', ...shape(p + 'chorus_litter_bricks')])),
  ...cards('Lamps and oddities', ['violet_void_froglight','teal_void_froglight','pale_void_froglight','tendril_mat','pinstone']),
  reel('maybe_pinstone', 'Pinstone', 'Nothing teleports past it.')]],
['bestiary', 'Bestiary', () => window.BOOK.pages.filter(p => p.ch === 'bestiary' && p.title !== 'Six roles at a well')],
['stories', 'Three stories', () => window.TALES.stories],
['lore', 'What happened here', () => window.TALES.lore],
['sound', 'Sound and music', () => window.TALES.sound],
['naming', 'With other mods', () => window.TALES.mods],
['philosophy', 'How it is designed', () => window.TALES.design],
];
const cover = window.BOOK.pages.slice(0, 2), pages = [...cover], chapters = [['contents', 'Contents']];
for (const [ch, name, make] of CH){ const L = make().filter(Boolean).map(p => ({...p, ch})); if (!L.length) continue; chapters.push([ch, name]); pages.push(...L); }
// a guide entry nobody placed is a page someone forgot: say so, and give it one at the end of the items it belongs with
const left = Object.keys(E).filter(k => !seen.has(k)); if (left.length) console.warn('guide.pages: not placed yet:', left.join(' '));
window.BOOK.pages.splice(0, 1e9, ...pages); window.BOOK.chapters.splice(0, 1e9, ...chapters);
}
