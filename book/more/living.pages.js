// Pages for the living area: BOOK.add(chapter, [{title, html}, ...]) using the kit in window.CK.
// Chapters: Biomes, Ecology, The living End. Facts from the mod on main as of Dec 20, 2026: config, lang, code.
{
const {I, BI, tb, st, fig, pfilm, pfig, mfig, mobPage, film, lbars, btn, th, ent, bars, blk, web, tip, steps} = window.CK;

// Icons this area needs that the core set lacks (templates reused, colours from the mod's textures).
window.ICONDEF('popped-chorus','fruit',{S:'#4a7a5a',P:'#b48ee8',p:'#f6ecff',Q:'#7a52b8'});
window.ICONDEF('breath-moss','block',{O:'#5a2a78',o:'#b47ae6',G:'#4e2663',g:'#8a52b8'});
window.ICONDEF('grove-sprout','bud',{L:'#5b3b7b',l:'#8a6aa8',D:'#3a2550',S:'#4a3a5a'});
window.ICONDEF('drift-crystal','shard',{A:'#b3dada',B:'#6fa8b0',h:'#ffffff'});
window.ICONDEF('shelf-crystal','shard',{A:'#90b6bb',B:'#5f8a90',h:'#e6fbff'});
window.ICONDEF('breath-bulb','orb',{A:'#e07fc2',B:'#a8468f',h:'#ffd6f1',p:'#ff9ae6'});
window.ICONDEF('charcoal','dust',{C:'#2a2630',c:'#5a5560'});
window.ICONDEF('glass-bottle','bottle',{L:'#cfe3ea',D:'#9fb8c4',l:'#ffffff'});
window.ICONDEF('void-tendril','pod',{T:'#124046',P:'#124046',p:'#3fd0b0',D:'#0c2f34'});
window.ICONDEF('wyrm-egg','orb',{A:'#3d2650',B:'#22132f',h:'#d86bf0',p:'#9a6cc0'});
window.ICONDEF('chorus-flower','fruit',{S:'#4a7a5a',P:'#d8b8e8',p:'#ffffff',Q:'#a98fbf'});

const sliders = (...rs) => rs.map(([act,label,min,max,val]) => `<label class="rg">${label} <input type="range" data-act="${act}" min="${min}" max="${max}" value="${val}"></label>`).join('');

// ===================== Biomes =====================
window.BOOK.add('biomes', [
{title:'Flying out from the Eyrie', html:`
<h2>What you pass on the way out</h2>
<p>The pages before give the rules. This one puts numbers on them, in the order you meet them if you fly in a straight line out of a domain. Distances are End blocks, for a domain 8,000 blocks in radius (its farthest satellite plus a 250-block margin, times eight). Every number is a config value.</p>
${tb(['From the Eyrie','What the rules make','Config'],[
['0 to 128','End Wastes round every Eyrie: you land in the vanilla look','<code>eyrieWastesRadius</code> 128'],
['128 to 8,000',BI('grove')+' Chorus Grove pockets, noise patches about 224 across, at most 60% of the land where the dragon’s life would be full, and End Wastes between','<code>grovePocketScale</code>, <code>groveCover</code>'],
['from 4,000',BI('inverted')+' Inverted Shelf ranges may hang under islands (half the radius); the Shelf is the band under them','<code>invertedShelf.*</code>'],
['from 5,200',BI('wastes')+' Obsidian Wastes patches may start (0.65 of the radius)','<code>obsidianInner</code>'],
['8,000','The domain’s edge: no Grove pocket crosses it','lattice'],
['8,000 and out',BI('margin')+' First Margins, about 112 round each well (ragged by 30%). Wells stand only out here, at most one to a 256-block square, in 55% of squares','<code>firstMarginRadius</code>, <code>firstWells.*</code>'],
['8,960 to 14,560',BI('crystal')+' The Ribbons, 120 to 820 Overworld blocks past the edge','<code>terrain.ribbons.*</code>'],
['from 13,600',BI('crystal')+' Crystal Shelf patches, thickening to 60% cover at the deep Wastes','<code>crystalShelf</code> 700 OW'],
['from about 16,000',BI('kelp')+' Void Kelp Forest, the deep Wastes; the line wanders 1,200 either way, and 20% of it is still Shelf','<code>deepWastes</code> 1,000 OW']])}
<p>A Breath Fen can turn up anywhere past the Eyrie’s clearing, as often inside a domain as out. Duskcap Forest is rare anywhere in the Wastes.</p>
<h3>The farther out, the rougher</h3>
${bars([['Domains',0,'smooth, so a base is easy to lay out'],['First Margin',25,'roughness 0.25'],['End Wastes and Shelf',60,'0.6'],['Deep Wastes',100,'1.0, and the only craters']])}
<p class="small">Roughness shears, steps, spires and pocks the islands outside the domains (<code>rough.*</code>). Changing any placement number seams an existing world, so set them before you generate.</p>`},
{title:'Flying out from the Eyrie', html:`
${film('living_flyover','A flight from the Eyrie out to the deep Wastes, with the distance in End blocks at the top. Grove pockets with plain Wastes between them, the domain’s edge, a First Margin round its well, a Ribbon, Shelf patches and the Kelp Forest. The scene is squeezed: the real flight is about 20,000 blocks. Drag to look around; pause and scrub with the slider.')}`},

{title:'Lushness and life', html:`
<h2>Two measures of a living domain</h2>
<p>The mod keeps two numbers for how alive a spot is, and they do different jobs.</p>
<p><b>Lushness</b> is for world gen inside a Grove pocket. It is 1 at the nest and falls evenly to 0.35 at the domain’s edge (<code>groveLushnessEdge</code>), and world gen scales the Grove’s flora by it. Breathbloom power follows the same straight line, 15 at the centre to 1 at the edge.</p>
${tb(['Grove feature','Near the nest','At the edge'],[
['Chorus kept, of 8 to 16 tries a chunk','all of them','about a third'],
[I('breath-moss')+' Breath Moss patches a chunk (10 tries each)','0.6','0.2'],
[I('grove-sprout')+' Grove Sprouts a chunk','4','1.4'],
[I('breathbloom')+' Breathbloom patch','50% of chunks','12%'],
[I('coral-fan')+' Domain Coral patch','50% of chunks','4%'],
[I('chorus-pith')+' Pith tree','12% of chunks','5%']])}
<p><b>Life</b> is the live value from every dragon round you. It is full out to 70% of a domain’s radius, halves every 5% after that, and stops past 105%. Haze, ambience, music, breath clouds, growth and spawns follow it, and a kill fades it to nothing over three days.</p>
${bars([['70% of the radius',100,'1.0'],['75%',50,'0.5'],['80%',25,'0.25'],['90%',6,'0.06'],['105%',1,'then nothing']])}
<p class="small">World gen never reads the live value. It uses the life the seeded nests would give alive, so a domain slain before its chunks load still gets its pockets. End Stone stays the ground: Breath Moss comes in small patches, and every bloom and sprout brings its own block of it.</p>`},
{title:'The grove from centre to edge', html:`
${fig('living_lush','One patch of Grove floor, moved from the nest (0%) to the domain’s edge (100%) and past it. Flora thins with lushness; the bloom’s comparator signal and its line of redstone dust shorten. The top line also shows the life value, which stays full until 70%. The moon slider is the Breath Tide.', sliders(['dist','Distance','0','120','0'],['moon','Moon','0','100','50']), 'tall')}`},

{title:'Chorus Grove', html:`
<h3>${BI('grove')} Chorus Grove: pockets near every nest</h3>
<p>The Grove is the dragon’s garden. It comes in noise-shaped pockets, commonest where the dragon’s life would be full, around wild nests as well as the main Eyrie. Down among the chorus a violet haze closes in to about 128 blocks; climb 24 blocks above the ground and it is gone, so get up high to find your way.</p>
<h3>What grows</h3>
<ul>
<li>Chorus of three kinds, thickest toward the nest; unstable chorus at the domain’s edge.</li>
<li>Pith candelabras and stalks (pages in The living End).</li>
<li>Chorus Litter under 35% of the bare columns beside chorus (10% elsewhere).</li>
<li>Chorus Nests on 20% of Grove chunks with chorus, 2 or 3 Crawlers each, hung 2 to 5 blocks up beside a stem or set into a hollow in a pith tree’s trunk (30% of trunks). Out in the rest of the End, 2% of chunks.</li>
<li>Breathblooms, Domain Coral with its fans, Breath Moss and Grove Sprouts.</li>
<li>Small soil patches over the End Stone: Crusted, Pebbled and Loam.</li>
</ul>
<h3>What lives here</h3>
<p>Breath Grazers in herds of up to 3, Wyrms drifting 10 to 24 blocks up with Wyrm Shadows near them, Chorus Crawlers, violet Tear Frogs at the pools, Chorus Moths on the flowers, Vaulter herds on the outer islands, wild End Brewers, and over the oldest domains an Elder Wyrm. Where the dragon is slain, 30% of the Grove’s own creatures (Vaulters, wild Brewers) still spawn.</p>
<p class="small">Ambient: wingbeats and chains far off; rarely the domain theme.</p>`},
{title:'Chorus Grove, alive', html:`
${fig('living_grove','A Grove pocket near its nest, with the mod’s own creature models: Grazers rise into the storm and drift back down, a Wyrm circles a Pith candelabra with an egg on its perch, and Chorus Crawlers move out from their nest to tend chorus. Moss lies in patches; End Stone is still most of the ground.','', 'tall')}`},

{title:'First Margin', html:`
<h3>${BI('margin')} First Margin: round every well</h3>
<p>The Margin is no band at a domain’s edge. It is a ragged ring about 112 blocks round each of the First’s wells, and wells stand only out in the Wastes, clear of every domain, a wild one’s included. The well structure builds at every site (on a small islet where there is no ground), so a Margin always rings a real well and every well has its Margin.</p>
<h3>Round the well</h3>
<p>Cairns and a totem, weathered ruin fragments, worn footpaths and a small chorus crop patch the First have worked. Each step a First takes has a 4% chance to leave sculk, and 30% of that turns the End Stone itself to sculk, so the ground greens where they walk. Void Motes gather, up to 8 within 32 blocks of a well.</p>
<h3>The First and the dragon’s life</h3>
<p>The First recoil from living coral and Breathblooms: a village that sees them offered cools for half a day (generosity −0.4). Bleached coral pleases them (+0.25 for half a day). Three days after a domain dies they begin to come into it: each player standing in the dead domain gets a roll every 2 minutes with an even chance, one colonist round any one spot on day 3 and one more each day up to 4, and no more than 16 ever arrive in one domain. When the dragon returns, colonists caught inside become Aberrant Endermen and their sculk veins recede one face per random tick.</p>
<p class="small">Ambient: sculk creeps, wings far off. Roughness 0.25.</p>`},
{title:'First Margin, alive', html:`
${fig('living_margin','A Margin round its well: the First walking and leaving sculk, Void Motes drifting, Margin chorus at the edge. The sculk front spreads as the First walk and recedes inside a resummoned domain.','', 'tall')}`},

{title:'End Wastes', html:`
<h3>${BI('wastes')} End Wastes: cold, sparse, paid in XP</h3>
<p>The commonest biome (with Obsidian and the Ribbons, 40 to 50% of the End), and every Eyrie and its arrival. Past the domains the islands are smaller and rougher (0.6), with big spires and tear spires rising from the void-tear sea. The tone rule says the Wastes stay cold and sparse: no new flora here, on purpose.</p>
<ul>
<li><b>First wells and villages</b>, at most one to a 256-block square, each with its Margin, Motes and Gatherers carrying stray XP home (within 32 blocks of the well).</li>
<li><b>Decaying End Cities</b>, with feral Brewers and Fragment Rubble.</li>
<li><b>Lith lanes</b> between Moorings of Worn End Stone round a Lodestone; Drifters follow the Lith’s shadow.</li>
<li><b>Dimensional Tears</b> on 0.4% of Wastes and Kelp Forest chunks.</li>
<li>Hollows drifting in (5% a minute near a player, 96 or more blocks from a well), Scutters nosing the dust, Onlookers high overhead, pale Tear Frogs and lone Tear Cubes at the pools.</li>
</ul>
<p class="small">Ambient: something calls, far away. Music: a sparse piano, very rarely (every 20 to 40 minutes).</p>`},
{title:'End Wastes, alive', html:`
${fig('living_wastes','The Wastes: a Lith ferrying between two Moorings with Drifters under its shadow, a Gatherer carrying XP, a Decaying City’s stump, a tear spire and rough small islands.','', 'tall')}`},

{title:'Crystal Shelf', html:`
<h3>${BI('crystal')} Crystal Shelf: crystal islands</h3>
<p>Patches anywhere in the End, in a domain or far out; the Shelf looks the same either way, since its crystals hold their own stillness. Islands read as shelf: their tops crusted with pale Shelf Crystal and teeth of it hanging underneath. A small island (110 land columns or fewer in a chunk) is crusted most, 30% of its top; a chunk that is all land gets 12%. Underside teeth grow on 12% of columns, twice that on small islands.</p>
<p>A Shelf chunk grows up to 3 crystal spires, and one in ten chunks with spires crowns one with a <b>Drift Crystal</b>, whose field reaches 12 blocks: gravity inside is a quarter, and arrows, pearls, eggs, snowballs and thrown potions fall at a quarter too. Each natural field hangs 4 loose clusters of Suspended End Stone, and Shelf Crystal Buds grow on 4% of open spire faces, growing a stage 20% of random ticks inside the field.</p>
<p>Gravity never covers the biome, only the bounded fields. At home a placed Drift Crystal works too, fed XP, set near a placed Dragon Heart or lit by an End Crystal (see The living End). Shardmoles dig about here, and Puffwisps drift over.</p>
<p class="small">Ambient: crystals ring. Tear Cubes bounce higher in a field.</p>`},
{title:'Crystal Shelf, alive', html:`
${fig('living_shelf','A Drift Crystal on its spire with its 12-block field drawn in. Suspended End Stone hangs, buds grow on the spire, Tear Cubes bounce high, a jump floats and an arrow flies flat.','', 'tall')}`},

{title:'Void Kelp Forest', html:`
<h3>${BI('kelp')} Void Kelp Forest: tendrils into the void</h3>
<p>Wide patches anywhere in the End, and always alive: the tendrils feed on the void, not the dragon, so the forest looks the same in a domain and far out. Out past the domains its islands are as rough as the End gets, and only there do craters appear. Void Tendrils hang from every island’s underside, climbable like vines, and 6% of their blocks carry Tendril Pods. Above half the hanging strands the island top is Tendril Mat.</p>
<p>The sea changes too. Elsewhere the void-tear surface is drawn as the End portal’s moving star field; here it is clear, so you look down through the tears to the sea floor far below. That is where the Drifters are thickest: 12 around you instead of 6, and 40% of spawns are the large, rideable kind.</p>
<ul>
<li>Teal Tear Frogs at the pools, and lone Tear Cubes.</li>
<li>Tendril Pods: food (2 hunger), a Drifter lure within 10 blocks, and breeding food for Drifters and Tear Frogs.</li>
<li>Tendril Mat: cuts fall damage by 80%, for jumping down to the tears.</li>
</ul>
<p class="small">Ambient: void tears lap. The Inverted Shelf, the End hung upside down, can hang under any big island, here too (its own page is earlier in this chapter).</p>`},
{title:'Void Kelp Forest, alive', html:`
${fig('living_kelp','A Kelp Forest: tendrils hung with glowing pods, someone climbing down one, large Drifters circling in the clear tears, teal Tear Frogs at a pool, Tendril Mat and a crater.','', 'tall')}`},

{title:'What each biome sounds like', html:`
<h2>Reading a biome without a map</h2>
<p>Every biome has its own air: what you hear, how far you see and what glows. All of it is vanilla sounds re-used and re-pitched, and all of it follows the life value, so a dead place goes quiet.</p>
${tb(['Biome','You hear','You see'],[
[BI('grove')+' Chorus Grove','A soul-sand hum; wingbeats and chains far off; rarely the domain theme','A violet haze among the chorus, gone 24 above the ground; open blooms (light 6), coral fans (4), Breath Moss (3); the storm overhead, heaviest at full moon'],
[BI('margin')+' First Margin','A crimson-forest drone; sculk creeping, wings far off','Sculk where the First walk, cairns and a totem, Motes round the well'],
[BI('wastes')+' End Wastes, Obsidian Wastes, Ribbons','Something calls, far away; very rarely a sparse piano','Small rough islands, tear spires, the star-field sea'],
[BI('crystal')+' Crystal Shelf, Duskcap Forest','A warped-forest hum; crystals ring','Pale crusted islands and spires; Suspended End Stone in the air; glowing caps where dragons live'],
[BI('kelp')+' Void Kelp Forest','An underwater loop; void tears lap','Glowing pods on hanging tendrils, and the sea floor far below through clear tears'],
[BI('grove')+' Breath Fen','Alive: soft breath sounds now and then. Dead: nothing at all','Alive: a thick pale haze. Dead: grey ash falling']])}
<h3>Light without torches</h3>
<p>Open Breathblooms (6), coral fans (4), Tendril Pods (4), Breath Moss (3), and the Void Froglights frogs leave, which Seam Crawlers (they shun light 10 or more) keep away from. A cleared domain has no music at all.</p>`},
{title:'Who lives where', html:`
<h2>Who lives where</h2>
<p>Nothing is kept out of a dragon’s domain: every creature here can spawn inside one, and life decides how many and which look. A few, Grazers and Wyrms, need life and spawn only where it is. Endermen spawn on a domain’s glowing ground up to block light 7, so lighting a base there takes more torches. Counts are per player, spawning no nearer than a quarter (or a third) of the range. Prey spawn at a wild share where there is no life.</p>
${tb(['Creature','Where','Around you'],[
['Breath Grazer','Living domains, a placed Heart’s zone; 1.6 times as many in a living Breath Fen','2 in a new domain, +0.5 a day, up to 8 within 48'],
['Wyrm','Living domains','1, +0.25 a day, up to 4 within 64'],
['Elder Wyrm','Domains alive 10 days, where life is 0.7 or more','1 within 96, a 15% try every 2 minutes'],
['Wyrm Shadow','By Wyrms; never within 32 of a tamed cat','up to 2 within 48'],
['Chorus Crawler','Nests on chorus, mostly Groves; hives','2 or 3 a nest, 3 a hive'],
['Chorus Moth, Vaulter','Chorus Grove, commonest where it is alive','small groups'],
['Scutter, Shardmole','End Wastes; Crystal Shelf, and Obsidian Wastes at half the Shelf rate. Commonest where it is alive','small groups'],
['Puffwisp','Rarely, over the Wastes, the Shelf and the Grove’s edges','rare'],
['Onlooker','High over the islands, domains included; never near a First well','commonest where there is no life'],
['The First, Motes','Round their wells; dead domains after 3 days','up to 8 Motes round a well'],
['Void Drifter','Void-tear seas everywhere','6 within 48; 9 under the Ribbons; 12 in the Kelp Forest'],
['Tear Frog, Tear Cube','Pools; cubes in the Wastes, the Kelp Forest and an alive Breath Fen’s pools','4 frogs within 48, in twos and threes; 3 cubes, alone'],
['Seam Crawler','End caves, 6+ blocks under the surface; Also under a dark Duskcap (a glowing one keeps them off)','up to 4 within 40, plus what sacs hatch'],
['Aberrant Enderman, Shellless Shulker, the Peeled','Aberrants walk into the First Margin (never within 24 of a well); Shellless on the Crystal Shelf (2 at most); the Peeled and the Hollow on the Ribbons, three times as often round a quarry','one roll per player and kind every 5 s, 24 to 48 blocks off; never on Peaceful']])}`}
]);

// ===================== Ecology =====================
window.BOOK.add('ecology', [
{title:'A domain’s life, day by day', html:`
<h2>The spheres keep time</h2>
<p>The three biospheres are not a picture; they are clocks the mod runs on every domain. A domain’s age (since the world began, or since its last resummon) and the time since its dragon died decide who lives there.</p>
${tb(['When','What happens','Sphere'],[
['Day 0','2 Grazers and 1 Wyrm around each player; blooms open and condense XP, coral glows','3'],
['Each day','+0.5 Grazer (to 8) and +0.25 Wyrm (to 4)','3'],
['Day 5','Old enough: two Wyrms sharing a big pith tree lay an egg on its perch','3'],
['Day 10','Elder Wyrms may drift over the domain’s heart','3'],
['The kill','Everything of Sphere 3 is Destabilised; blooms shut on their next check (2 s); the storm clears; the life value starts to fade','3 falls'],
['+5 minutes','Grazers die','3'],
['+1 day','Wyrms fall from the sky','3'],
['+2 days','Ingestors shrink back into Brewers; coral starts to bleach at the Eyrie','3, 2'],
['+3 days','Life has faded to nothing; bleaching reaches the edge; the First begin to colonise','1 arrives'],
['+7 days','Shulkers shed their shells; a wild domain gets a new dragon if no player is within 256 blocks of its nest','2, 3'],
['Resummon','Colonists inside turn Aberrant; sculk veins recede; bleached coral may wake; counts start again','3 returns']])}
<p>A Dragon Egg set on a placed Heart in a slain domain seeds its life back over 5 days, never dipping below what the kill left. Wild domains come back by themselves; the main domain needs you.</p>
<p class="small">“Around each player” because of the ethereal rule, a few pages on. Every grace is a config value in <code>domain.fates</code>, written as mob=ticks:fate; the fade, seeding and return are in <code>life.*</code> and <code>wildDragons.*</code>.</p>`},
{title:'A domain’s life, as a film', html:`
${film('living_life','One domain from its first day to its resummon, eighteen days in a minute. The three columns at the back are how strong each sphere is: teal the Origin, violet the Corruption, pink the Domain.')}`},

{title:'An old domain is a busy one', html:`
<h2>Density reads the domain’s age</h2>
<p>Breath Grazers and Wyrms are counted around each player. A freshly summoned or resummoned domain is quiet; one that has stood for a week or two is crowded.</p>
${bars([['Day 0',2,'2 Grazers · 1 Wyrm'],['Day 4',4,'4 · 2'],['Day 8',6,'6 · 3'],['Day 12+',8,'8 · 4']])}
<p class="small">Grazers: base 2, +0.5 a day, up to 8, counted within 48 blocks, none spawning nearer than 16. Wyrms: 1, +0.25 a day, up to 4, within 64. A spawn attempt runs every 10 s (Grazers, in herds of up to 3) and 20 s (Wyrms).</p>
<h3>Wyrm eggs need an old domain ${st('Built')}</h3>
<p>Wyrms are never bred by hand. Every 30 seconds an adult checks: has its domain stood 5 days? Is there a big pith tree within 12 blocks across and 32 up or down? Is a second adult within 16 blocks of it? If so, one time in four, it lays an egg on the tree’s perch, the short limb just under the top of the centre leader. No tree takes more than 2 nests in 64 blocks at a time.</p>
<p>The egg cracks over a day, but only while it lies in the End in a living domain or a Heart’s zone, and hatches 1 or 2 hatchlings, 0.4 the size of an adult. They coil round their tree, never straying more than 8 blocks, for a day, then grow up and join the adults. Silk Touch moves an egg; breaking one gives nothing.</p>
<h3>Elder Wyrms need an older one ${st('Built')}</h3>
<p>After 10 days, where the life is 0.7 or more, a long pale Elder Wyrm may appear, one within 96 blocks at most. It is the only Wyrm you can ride and tame (in the bestiary).</p>`},
{title:'The census by age', html:`
${fig('living_census','Drag the days a domain has stood. Grazers and Wyrms fill in around you as it ages; on day 5 two Wyrms lay an egg on the candelabra’s perch, on day 6 the hatchlings coil round the trunk, and from day 10 an Elder Wyrm glides high over.', sliders(['age','Days','0','20','0']), 'tall')}`},

{title:'Destabilised', html:`
<h2>What a kill does to Sphere 3</h2>
<p>When a domain’s dragon dies, the ecology that grew for its stability starts to fail. Each kind of creature gets a grace and a fate, read from the config list <code>fates</code>:</p>
${tb(['Creature','Grace','Fate'],[
['Breath Grazer','6,000 ticks (5 min)','dies outright'],
['Wyrm','24,000 (1 day)','falls from the sky'],
['Ingestor','48,000 (2 days)','shrinks back into an End Brewer; a kept one too, reduced, not lost'],
['Shulker','168,000 (7 days)','sheds its shell and becomes a Shellless Shulker']])}
<p>While its grace runs a Destabilised creature moves 30% slower. A pack can add any mob with “mod:mob=ticks:fate”; the fates are die, shed (anything but a shulker just fades), fall and shrink. Grazers and Wyrms in a placed Heart’s zone are sheltered: the Heart is a small domain of its own.</p>
<h3>The ground changes too</h3>
<ul>
<li><b>Breathblooms</b> shut on their next check, every 40 ticks. Any XP they hold stays in them until a player comes close or redstone reaches them.</li>
<li><b>Domain Coral</b> starts to bleach at the Eyrie 2 days after the kill; the bleaching spreads out to the edge over one more day. Bleached coral gives no light.</li>
<li><b>Breath Fens</b> grey: the moss turns to Ashen Moss and crumbles, the pools dry to Fen Silt and ash falls.</li>
<li><b>Grove flora</b> already placed stays. World gen never reads the live state, so new chunks of a slain domain still grow as a living one would.</li>
</ul>
<p class="small">After a resummon, bleached coral comes back to life slowly: 1% a random tick in a fed spot, four times that near a breath cloud.</p>`},
{title:'The fates, one by one', html:`
${pfig('living_fates','What Destabilised looks like for each creature, and for the coral. Each one loops; pick another under the model.')}`},

{title:'The ethereal rule', html:`
<h2>Life is computed, not stored</h2>
<p>No ambient End creature is saved with the world. Each player runs their own spawners: every few seconds the mod counts what is around them, reads the world’s state (biome, the domain’s age, whether it lives, the life value) and adds what is missing, never nearer than a quarter of the range. Walk away and creatures beyond it fade.</p>
${tb(['Spawner','Every','Range','Cap'],[
['Void Drifters','2 s','48','6, or 12 in the Kelp Forest'],
['Void Motes','3 s','32 round a well','8 a well'],
['Grazers','10 s','48','2 to 8 by age'],
['Tear Frogs, Tear Cubes','10 s','48','4 frogs, 3 cubes'],
['Seam Crawlers','10 s','40','4'],
['Wyrms','20 s','64','1 to 4 by age'],
['Wyrm Shadows','30 s, a 25% chance','48','2, none within 32 of a tamed cat'],
['Hollows','1 min, 5%','Wastes, 96+ from a well','no cap'],
['Elder Wyrms','2 min, 15%','96','1']])}
<p>That sidesteps the loaded-chunk problem: density can mean “how old is this domain” without a domain full of saved mobs piling up while nobody is there. It also suits the tone: the End’s life appears when someone is there to see it.</p>
<h3>What you keep stays</h3>
<p>A leashed Grazer, a tamed Drifter, Vaulter or Elder Wyrm, a bred, named or leashed Tear Frog, a fed Scutter while it trusts you, Brewers and Ingestors, Liths, the First, Crawlers in a hive, and Wyrm hatchlings until they grow up. Aberrant Endermen stay where they happened.</p>`},
{title:'The ethereal rule, as a film', html:`
${film('living_ethereal','A player crossing three islands. The gold ring is the spawn range: inside it Drifters, frogs and a Tear Cube fade in; behind, they fade out. The named frog and the leashed Grazer stay.')}`},

{title:'The food web', html:`
<h2>Every block feeds something</h2>
<p>The ecosystem plan’s rule was that almost nothing is just flair: each block ties to a mob, and a mob was added where a niche was empty. The web opposite draws five loops; pick one to see it flow.</p>
<ul>
<li><b>Breath and coral.</b> The dragon breathes; Grazers feed in the clouds and breathe out new ones; coral grows toward breath; a domain’s death bleaches it to bone meal. Grazers eat open blooms and shut them for a day. Wyrm Scales craft into Phantom Membrane, which makes coral surge.</li>
<li><b>Chorus and wood.</b> Chorus drops litter; litter presses into bales, bales into planks; Crawlers in a crafted hive weave chorus into Stabilised Chorus with no dragon at all; Wyrms lay on pith trees.</li>
<li><b>Void pools.</b> Tendril Pods lure and breed Drifters and Tear Frogs; frogs eat small Tear Cubes, small Drifters and Seam Crawler hatchlings and leave Void Froglights.</li>
<li><b>Crystal and gravity.</b> Drift fields grow Shelf buds; their crystal makes Suspended End Stone; a placed Heart powers fields at home, and a Hoard Crystal is a slow battery for one.</li>
<li><b>XP and string.</b> The dragon trails XP; blooms condense and hold it; the Gatherer carries stray XP to the well; Crawler Sacs hatch Seam Crawlers for string.</li>
</ul>`},
{title:'The food web, animated', html:`
${pfig('living_web','The End’s food web. Gold sparks run along each link in the direction things flow. Pick a loop to light it and read its links.')}`},

{title:'Vanilla synergies', html:`
<h2>Built on what Minecraft already does</h2>
<p>The design leans on vanilla habits players already know, so the End’s creatures are easy to read.</p>
${tb(['In the End','Works like'],[
['A Tear Frog eats a small Tear Cube or a small Drifter and leaves a Void Froglight','A frog eating a small magma cube'],
['A frog eats an Endermite: its XP, and one time in four an Ender Pearl','A frog eating a slime'],
['A Void Froglight draws drifting Motes within 8 blocks, two at most, and they linger','Moths round a lamp'],
['A glass bottle on a tiny Tear Cube catches it as a Bottle of Void Tears','A bucket of axolotl'],
['Chorus Fruit on a Stick urges a ridden Drifter','A Warped Fungus on a Stick and a strider'],
['A large Drifter or a tamed Vaulter: hold jump for a charged leap','A horse’s jump bar'],
['A hurt Scutter rolls into a ball; a fed one digs up finds','An armadillo; a sniffer'],
['A Chorus Moth resting on a flower grows it a step, one time in four','A bee over crops'],
['A lead or Chorus Fruit calms a feral Brewer; Brewers lead-link','Llamas in a caravan'],
['Tamed cats keep Wyrm Shadows 32 blocks away','Cats and phantoms'],
['Chorus Hive levels 0 to 5, shears when full, a campfire keeps them calm','A beehive'],
['Void Tendrils climb like vines; pods pick like glow berries','Cave vines'],
['A goat horn in the End echoes back, lower and longer (after 14 ticks, then twice as late)','Nothing: the void answers']])}
`},
{title:'Synergies in motion', html:`
${pfig('living_synergy','Five of the vanilla echoes, animated: a Tear Frog and a vanilla frog eating small Tear Cubes, a Drifter urged on with Chorus Fruit on a Stick, a cat keeping Wyrm Shadows off, a goat horn answered by the void, and a feral Brewer calmed by a lead.')}`}
]);

// ===================== The living End =====================
window.BOOK.add('ecosystem', [
{title:'The Grove in motion', html:`
<h2>Six of the Grove’s loops, animated</h2>
<p>The pages before list the blocks. The six figures that follow show how they work over time, each built block by block from the mod’s own numbers.</p>
<ul>
<li><b>Pith trees.</b> A candelabra rising round its amethyst geode, a stalk beside it, and four sprouts growing a third.</li>
<li><b>Chorus Litter.</b> From a broken plant and a Crawler’s feed to bales, planks, fuel and compost.</li>
<li><b>Chorus Hives.</b> A colony moving from a wild nest into a crafted hive and weaving its plant into Stabilised Chorus.</li>
<li><b>Breathblooms.</b> Power by place, the Breath Tide, a Grazer’s meal, a Heart’s shelter and the XP a bloom holds.</li>
<li><b>Domain Coral.</b> Growing toward breath, harvested, carried out to bleach and ground to bone meal.</li>
<li><b>Tendril Pods.</b> Picked off a tendril and used as food, lure and lamp in the Kelp Forest.</li>
</ul>
<p class="small">Every film can be paused and scrubbed with its slider.</p>`},
{title:'A Pith candelabra grows', html:`
${film('living_tree','A Pith candelabra raised layer by layer: its 3×3 trunk and flared foot, a cut through the 5-block geode with Budding Amethyst in its walls, the centre leader and three side legs crowned with chorus, Driftvine, roots, litter and a Wyrm’s egg on the perch. Then a Pith stalk, four Grove Sprouts growing a new tree, and a log split into planks.')}`},
{title:'Chorus Litter, start to finish', html:`
${film('living_litter','Where Chorus Litter comes from (a broken chorus plant, 20% of blocks or 40% in a domain; a Crawler’s feed, 15%) and what it becomes: nine press into a Chorus Bale, a Bale makes four Chorus Planks, litter burns as fuel and composts.')}`},
{title:'Chorus Hives', html:`
<h3>A colony you keep ${st('Built')}</h3>
<p>A wild nest’s Crawlers only speed plain chorus up. Move them into a crafted <b>Chorus Hive</b> (six Chorus Planks round three Popped Chorus Fruit) and they settle the one plant the hive tends, the nearest within 8 blocks, into Stabilised Chorus with no dragon near.</p>
${tb(['','Number','Config'],[
['Crawlers a hive holds','3','<code>hiveCapacity</code>'],
['Range it draws nest-dwellers from','16 blocks','<code>hiveDrawRange</code>'],
['One feed','6 seconds of clinging and chewing','<code>feedTicks</code> 120'],
['Feeds to a full load, loads to a full hive','4 and 5','<code>feedsToFill</code>, <code>fillLevels</code>'],
['Feeds between weaves; one weave','4; 20 seconds','<code>feedsToStabilise</code>, <code>weaveTicks</code> 400'],
['Shearing a full hive','2 to 4 fruit','<code>shearFruitMin</code>, <code>shearFruitMax</code>'],
['Breath cloud overhead','each feed counts double for a minute','<code>breathBoostTicks</code>, <code>breathBoostFactor</code>'],
['Shearing with no lit campfire beneath','Crawlers scatter for a day','<code>scatterTicks</code>'],
['A nymph (two Crawlers fed a Chorus Flower each)','stays by the hive a day before it works','<code>nymphTicks</code>']])}
<p class="small">Settled stems drop plain fruit: Stabilised Chorus Fruit comes from shearing a full hive whose Crawlers fed on Stabilised Chorus. Unstable chorus is never touched.</p>`},
{title:'Chorus Hives, as a film', html:`
${film('living_hive','A wild Chorus Nest’s three Crawlers move into a crafted hive and walk and climb to the plant it tends. They come home full, weave the plant’s lowest blocks into Stabilised Chorus, speed up under a breath cloud, fill the hive to level 5, are sheared calmly over a campfire, scatter without one, and make a nymph.')}`},
{title:'Breathblooms', html:`
<h3>Lamps that read the dragon ${st('Built')}</h3>
<p>A Breathbloom is open and glowing (light 6) wherever its domain lives. Its comparator signal is its place in the domain: 15 at the centre falling evenly to 1 at the edge, plus up to 2 from the Breath Tide at full moon, never past 15. Outside a domain it is shut. A placed Heart’s zone keeps blooms open but gives them no power.</p>
<p>A Grazer that drifts within 1.5 blocks of an open bloom eats it, and the bloom stays shut for a day. A bottle of dragon’s breath used on a bloom plants a new bud within 3 blocks. Blooms root only in Breath Moss, so a wild bloom brings its own block of it.</p>
<h3>They hold XP ${st('Built')}</h3>
<p>An open bloom condenses the dragon’s presence into XP: one orb’s worth (2 XP) every 4 minutes (it was 2), up to 8 held (16 XP). A packed bed shares: all the blooms in a 9 × 17 × 9 box condense no more than 8 blooms’ worth between them, so a wild patch is untouched and a stacked farm is not endless. A player within 4 blocks, or a redstone signal at the bloom or its soil, makes it let go of everything as one orb. The orb drops under the soil when that space is open, so a hopper or collector under a bed of blooms is a slow XP farm. A shut bloom keeps what it holds.</p>
<p class="small">Config: <code>breathbloom.*</code> (<code>xpTicks</code> 4800, <code>xpAmount</code> 2, <code>xpCrowdShare</code> 8, <code>xpCrowdRadius</code> 4, <code>xpCrowdHeight</code> 8, <code>xpStoreMax</code> 8, <code>xpReleaseRadius</code> 4, <code>spentTicks</code> 24000).</p>`},
{title:'Breathblooms at work', html:`
${fig('living_bloom','Eight blooms on a line from the Eyrie to the domain’s edge, each with a comparator and its dust. Each label shows the signal and the XP held. Slide the moon for the tide, let a Grazer eat one, place a Heart, walk past to take their XP, or kill the dragon and resummon it.', sliders(['moon','Moon','0','100','50'])+btn('graze','A Grazer feeds')+btn('heart','Place a Heart')+btn('release','Walk past')+btn('kill','Kill the dragon')+btn('resummon','Resummon'), 'tall')}`},
{title:'Domain Coral', html:`
${film('living_coral','Domain Coral spreading over bare End Stone toward a Grazer pen’s breath, in patches of no more than 8 within 3 blocks. A bottle of breath grows one at once, a Phantom Membrane three. Shears take a fan for Coral Dust; a fan carried out of the domain bleaches, and bleached coral grinds to bone meal.')}`},
{title:'Tendril Pods', html:`
${film('living_pods','The Kelp Forest’s pods: climbed to and picked like glow berries, eaten (2 hunger), held to draw Drifters within 10 blocks, fed to two Drifters and to Tear Frogs to breed them, hung under a block as a lamp (light 4), and Tendril Mat taking a fall.')}`}
]);
}
