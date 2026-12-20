// Pages for the wastes area: BOOK.add(chapter, [{title, html}, ...]) using the kit in window.CK.
{
const {I, BI, tb, st, fig, pfilm, pfig, mfig, mobPage, film, lbars, btn, th, ent, bars, blk, web, tip, steps} = window.CK;
ICONDEF('xp-bottle','bottle',{L:'#9ee35a',D:'#4f8a2a',l:'#efffb0'});
ICONDEF('xp-orb','orb',{A:'#c6ff6a',B:'#6aa82a',h:'#ffffff',p:'#efffb0'});
ICONDEF('glass-bottle','bottle',{L:'#d8eef4',D:'#a9c7d2',l:'#ffffff'});
ICONDEF('sugar','dust',{C:'#f4f4f4',c:'#ffffff'});
ICONDEF('lodestone-compass','compass',{O:'#6a6a72',d:'#2a2a30',R:'#d14f4f',W:'#e8e2c8'});
ICONDEF('seeped-sculk','block',{O:'#0d3a3f',o:'#2b5a66',G:'#9a6bff',g:'#d8c2ff'});
const hear = xs => `<p class="small"><b>What you hear:</b> ${xs.map(x => `“${x}”`).join(', ')}.</p>`;

BOOK.add('wastes', [
{title:'The XP economy, end to end', html:`
<h2>Experience you can watch move</h2>
<p class="lede">The First have no potions and no trades. Experience is the one thing that flows through their lands, and every step of the flow is something you can see.</p>
${steps([['xp-bottle','Bottle o’ Enchanting','thrown into a Void Well'],['first-liquid','First Liquid','1 in 4, then a day’s rest'],['broken-portal','Mender','one bottle, one repair'],['seeped-sculk','Seeped Sculk','8 blocks at an altar'],['xp-altar','XP Altar','eats 8 sculk a repair']])}
<p>The well is the bank. A thrown Bottle o’ Enchanting is usually just taken; one time in four the well answers with a bottle of First Liquid. After that answer it rests for a full day and floats any more bottles back out, so an XP farm can’t turn into a liquid farm.</p>
<p>The Gatherer is the street sweeper. Orbs that lie unclaimed for 2,400 ticks within 32 blocks of its well, with no player within 8 blocks and never from a player’s death, are carried home in its hands and poured into the well in a green stream. A well with a Gatherer rests only half a day after a bottle.</p>
<p>First Liquid is what you spend. One bottle buys a Mender’s repair of a Broken Rift Gate, or grows 8 Seeped Sculk beside an XP Altar, which is exactly one repair’s fuel. The altar is one you craft and set down yourself: since Dec 18 none generate. Four bottles also charge an End Respawn Anchor once, though 100 experience points poured straight in does the same far more cheaply.</p>
${tb(['Number','Value','Config'],[['Bottle answers with First Liquid','25% (±15% with generosity)','first.bottleChance'],['Well rests after that answer','24,000 ticks','first.bottleCooldownTicks'],['Gatherer reach, orb age','32 blocks, 2,400 ticks','first.gathererRadius, gathererOrbAge'],['Seeped Sculk per bottle','8','rift.altarSeepedPerBottle'],['Sculk per altar repair, reach','8, within 6','rift.altarSculkCost, altarRadius']])}`},
{title:'Watch the XP move', html:`
${film('wastes_xp','One well, one afternoon: a bottle goes in, First Liquid comes out, the Gatherer sweeps up stray orbs, and the liquid is spent at the Mender and at an XP Altar. Drag to turn the camera; the clock at the top left follows the well.')}`},
{title:'What the well answers', html:`
<h3>Offerings are rolls, not prices ${st('Built')}</h3>
<p>Each item the well knows has a usual answer and a rarer one. Generosity, from −1 to +1, moves the chance of the rarer one by up to 15 points either way, and can halve the 5% chance that nothing comes back at all. Only what a player throws counts: droppers and hoppers get nothing, and with no First at the well everything floats back.</p>
${tb(['Offering','Usual answer','Rarer answer'],[
[I('xp-bottle','Bottle o’ Enchanting'),'Nothing','First Liquid (25%)'],
[I('debris','Ancient Debris'),'First Liquid','A Drifting Ender Eye'],
['Nether Star','Three First Liquid','An uncharged End Respawn Anchor'],
['Netherite Ingot or Scrap','A fragment','A Drifting Ender Eye'],
['Wither Skeleton Skull','A fragment','First Liquid'],
['Heart of the Sea','Sealed First Liquid','A Drifting Ender Eye'],
[I('echo-shard','Echo Shard'),'They go still and mourn for 200 ticks','The shard comes back']])}
<p class="small">The End’s own riches (a Dragon Scale, a Hoard Crystal, a Shelf Crystal Cluster, an End Crystal, an Eye of Ender), small End gifts, returned fragments, and horns, note blocks and jukeboxes played near the well have rows of their own in the chapter on the First.</p>
<h3>Things they react to</h3>
<ul>
<li><b>Bleached coral</b> pleases them: a domain died and their space came back. +0.25 generosity for 12,000 ticks.</li>
<li><b>Living coral or a Breathbloom</b>, the domains’ own life, makes them recoil out of phase. The gift floats back and the well stays cool, −0.4, for 12,000 ticks.</li>
<li><b>A Bottled Void Mote</b> freed within 16 blocks of the well makes them receptive: +0.25 for 2,400 ticks.</li>
</ul>
${hear(['Well swallows an offering','Offering surfaces','Well Heart pulses'])}`},
{title:'Draining a well', html:`
<h3>A bottle on the well itself ${st('Built')}</h3>
<p>Use a glass bottle on the well and you take all of its First Liquid at once, in one bottle. It works, and the First remember it.</p>
<ul>
<li>The well fills again over one day.</li>
<li>Each draining the well remembers costs 0.15 generosity. One is forgotten every 72,000 ticks, three in-game days.</li>
<li>At 2 remembered, the First drift toward whoever is near. It is the closest they come to asking you to stop.</li>
<li>At 4 remembered, every further draining costs the well one First, for good. Never the Wellkeeper while anyone else could go.</li>
</ul>
<h3>The kind way: the well’s cloud</h3>
<p>A thin cloud, 5 blocks across, hangs round every well. Wave an empty bottle through it, one pass a second, and after 8 passes it is full. The cloud holds 2 bottles and gathers one back every half day. Nobody minds.</p>
<p class="small">A Peeled led into the well supercharges it for 6,000 ticks: 6 bottles that neither empty it nor count as drainings, and every Bottle o’ Enchanting answered.</p>`},
{title:'Drained, and the cloud', html:`
${film('wastes_drain','Four drainings in a row, sped up: the pool goes dark and refills, the First press in on you, and one leaves for good. Then the same liquid, taken through the cloud a pass at a time.')}`},
{title:'A First well’s day', html:`
<h3>What they do when you aren’t asking anything ${st('Built')}</h3>
<p>A well keeps between 2 and 5 First within 16 blocks of it. The Wellkeeper comes first; a big well (5 or more) may get an Elder; then each ordinary role once, in a shuffled order, then repeats. The well is their portal: they rise out of it when they come and sink back into it when they leave.</p>
<p>Idle and more than 10 blocks out, a First walks back. Between times they gather a block nearby and set it on a cairn or the totem, a block at a time, at most 4 blocks a day for the whole well, so the stacks grow over days (cairns to 4 high, the totem to 6). The Mender plants and tends a few chorus flowers. Every half day the Elder, or the Wellkeeper if there is none, holds a rite at a totem at least 3 high: the others gather, it glows, and something comes, a Void Mote, bleached coral or a bleached fan, now and then a First Trinket. They also hunt small prey and wild Breath Grazers and Void Drifters, and eat a Void Mote that drifts close.</p>
<p>They stand and consider for about 240 ticks at a time, then walk. A step is a reach and a follow: the limbs stretch toward the destination at 0.3 speed for 20 ticks, then the body catches up at 2.4 for 6. From a distance it looks like something being pulled along on threads.</p>
<p>Every moving tick there is a 4% chance of sculk where they step, 30% of it a full block and the rest veins. Over days their paths show as dark lines between the well, the cairns and the tears. Three wanders in ten head for a Dimensional Tear within 32 blocks, if it lies within their bounds, so a tear near a well gathers the First.</p>
<p>They keep Overworld time. After dark they are kinder (+0.3), and the moon adds up to 0.2 more at full and takes as much at new. The End’s sky never changes, so the only sign is in what the well gives.</p>
<p>A First hurt by a player phases up to 16 blocks away. Kill one and the well is simply one fewer. They never touch a player’s build: a cairn goes only on the well’s own seeded plots of natural ground, and mobGriefing and claims are obeyed.</p>
${hear(['The First speaks','The First arrives'])}`},
{title:'A day, sped up', html:`
${film('wastes_day','Forty seconds for one Overworld day, with the mod’s own role models: the Gatherer’s orbs, a rite at the totem, the Mender at the chorus patch and one more block on the totem. Watch the sculk trail grow behind the walkers and the sun and moon turn over the well.')}`},
{title:'Six roles at work', html:`
<h3>One body, six jobs ${st('Built')}</h3>
${tb(['Role','What it does','Numbers'],[
['<b>Wellkeeper</b>','Stays by the well. Offerings only count while it is there. If it dies or turns Aberrant the well is quiet, and then another takes over','Within 5 blocks; quiet 24,000 ticks'],
['<b>Mender</b>','Repairs a Broken Rift Gate or a worn half when you hand it the gate with a bottle of First Liquid on you. Tends the chorus, and halves the time the well takes to mend a placed gate near it','1 bottle, the altar’s 8 sculk'],
['<b>Gatherer</b>','Takes stray orbs to the well and pours them in; halves the well’s rest after a bottle. Builds most of the cairns','32 blocks; orbs 2,400 ticks old; none within 8 of a player'],
['<b>Wayfinder</b>','For a Bottled Void Mote, walks you to the next First well (never its own), waits if you fall behind, phases over gaps, then goes home. Otherwise it stands at the edge of its ground looking toward the next well','Within 4,096 blocks; waits past 14; gives up past 96 or after 48,000 ticks'],
['<b>Mourner</b>','Leads the hunt of an Aberrant; the others wait for it. Raises a grave cairn','Within 24 blocks'],
['<b>Elder</b>','Big wells only. Offerings come out one step kinder, and it leads the rites','5+ First, 40% of them; +0.3 generosity']])}
<p>The Wayfinder never leads you into a living domain: its path finder treats one as a wall, and it gives up rather than cross it. It counts as there within 6 blocks of the well, then phases home. Wells nearer than 96 blocks are passed over, so it always takes you somewhere new. With no well in reach it flickers and keeps the mote. The Wayfinder stone at every arrival court points the same way, with an End Rod.</p>
<p class="small">Pick a role under the next film to watch it. The Elder’s film works the generosity sum out live.</p>`},
{title:'The roles, filmed', html:`
${pfilm('wastes_roles','Six short films, one per role, on the mod’s own models: what the Wellkeeper’s death does to the well, the Mender’s repair, the Gatherer’s rules, a Wayfinder escort across the void, the Mourner’s hunt and the Elder’s arithmetic.')}`},
{title:'Generosity, in numbers', html:`
<h3>How kind a well is today</h3>
<p>Every offering adds up the well’s mood and clamps it between −1 and +1. That one number moves two chances: the rarer answer, by 0.15 × generosity, and the 5% chance of nothing, by half of it.</p>
${tb(['What','Generosity','How long'],[
['Night (Overworld time)','+0.3','While it lasts'],['Full moon / new moon','+0.2 / −0.2','The moon phase'],
['A mote freed within 16 blocks of the well','+0.25','2,400 ticks'],['Bleached coral offered','+0.25','12,000 ticks'],
['An Elder at the well','+0.3','Always'],['Each draining remembered','−0.15','72,000 ticks each'],
['Living coral or a Breathbloom offered','−0.4','12,000 ticks'],
['A First Trinket in the thrower’s inventory','+0.5','While carried'],
['An Aberrant you lay to rest within 32 blocks of the First','+0.4','24,000 ticks'],
['A returned Architectural Fragment / a small End gift','+0.1 / +0.15','2,400 ticks, refreshed'],
['A goat horn, note blocks, a jukebox','−0.3 to +0.4','While heard, then a while']])}
${bars([['Even (0)',25,'25%'],['Night (+0.3)',29.5,'29.5%'],['Night, full moon (+0.5)',32.5,'32.5%'],['Night, full moon, Elder (+0.8)',37,'37%'],['All of that and a mote (+1)',40,'40%']])}
<p class="small">Bars: the chance a Bottle o’ Enchanting brings First Liquid. A well drained four times sits at −0.6, which puts the same bottle at 16%.</p>`},
{title:'A well site, as built', html:`
<h3>No houses, only a well ${st('Built')}</h3>
<p>Since 1.0.0 the First have no villages. A First well site is the well itself and what the First have done round it. It reads as lived in, but it could never sustain anyone, and that is the point. The structure id stayed <code>endoverhaul:first_village</code>.</p>
${tb(['Part','What to look for'],[
['The well','A 3 by 3 Void Well round its Heart, on an obsidian floor, in a rim of end stone bricks with stones missing and a few stubs still standing'],
['The apron','Worn End Stone, cracked paving and a little void slate, fraying out to 5 blocks'],
['Starter cairns','One to three stacks 5 to 9 blocks out; the first is the totem, which the rites need'],
['Chorus patch','Three rows of cut stubs in furrowed End Stone, about 7 to 9 blocks out; on open ground every well has one'],
['Fragments','Up to 4 pieces of something older: a broken wall, a fallen purpur pillar, an obsidian slab leaning on crying obsidian, a patch of old paving'],
['Markers','Up to 3: a brick pile under a purpur slab, a bone-capped stone, an End Rod waymark'],
['Footpaths','Trodden stone and old paving from the rim out to everything (never over a cairn), and sculk where they have stood']])}
<p>Where the site has ground, the well sits at the ground’s own height. Only over the void does it stand on a small ragged islet raised at Y 62. There is at most one well in each 256-block region, 55% of regions in the Wastes have one, and none is closer than 256 blocks to a domain. The First Margin’s chorus and floating islets keep 18 blocks from the Heart.</p>
<p class="small">The old village plan (shelters, the Mender’s alcove, the Gatherer’s niche, an End Respawn Anchor at the edge, a Sculk Catalyst in the court) went with 1.0.0. The Wayfinder stone moved to the arrival court.</p>
<div class="strip">${I('worn-end-stone','Worn End Stone')}${I('first-liquid','First Liquid')}${I('seeped-sculk','Seeped Sculk')}</div>`},
{title:'The well and its ages', html:`
<h3>Wells of three ages ${st('Built')}</h3>
<p>Since Dec 20 (PR 334) a well’s age tells how deep into the Wastes it stands: End blocks past every domain’s edge, plus a seeded jitter of 600 so the ages don’t lie in rings. Going deeper pays.</p>
${tb(['Age','Where','What you find'],[
['Border: failing','Under 1,250 blocks out (about 12%)','Half the rim stones gone, 40% of the paving, half the sculk. One or two Dimensional Tears 6 to 10 blocks off; one to three heaps of Fragment Rubble in the broken rim'],
['Common','Between','As before'],
['Old: grand','5,500 blocks out or more (about 35%)','A stepped plinth: void slate paving and a slab curb. Four to six First columns (void slate, purpur, an End Rod) 11 to 12 blocks out. A void slate reliquary niche 10 blocks out with a Cracked Vault. On an islet, a wider islet']])}
<p>Every age keeps the full 3 by 3 basin and its Heart, so every well can be entered and stays on the well roads. The old vault opens once per player: 1 to 3 fragments and 1 to 2 First Liquid, a Sealed First Liquid 25%, an Echo Shard 15%, a First Trinket 10%. Offerings at an old well are a step kinder (+0.1). Jade on the Heart says “An old well” or “A failing well”.</p>
<p class="small">Config <code>wellAges</code> (a border well’s <code>borderRefillFactor</code> is 1, so it refills as fast as any). Wells made before Dec 20 read as common.</p>`},
{title:'Brewers in depth', html:`
<h3>A living brewing stand ${st('Built')}</h3>
<p>No base potion and no screen. Feed an End Brewer one ingredient and it brews for 400 ticks, 200 inside a living domain, then holds 3 sticky potion clumps. The End’s own potions start from a brewed vanilla one and need no base either.</p>
<ul>
<li><b>Take a clump</b> with an empty hand: it is eaten like food.</li>
<li><b>Bottle a clump</b> with a glass bottle and its lasting effects run 1.5 times longer.</li>
<li><b>Empty it</b> by sneaking with an empty hand. A brew in progress is lost; clumps it holds drop.</li>
<li><b>Bud it</b> with its own Brewer Residue. It brews itself and a baby splits off, once every 24,000 ticks. The baby grows up in a day.</li>
<li><b>Calm a feral one</b> from a Decaying City with a lead or a Chorus Fruit. Until then it runs from anyone within 8 blocks.</li>
</ul>
<p>Domain Cities keep Brewers caged in their brewing rooms, and the ship’s brewing stand is a caged Brewer now. Well sites don’t have them: the First have no potions.</p>
${hear(['End Brewer bubbles','End Brewer shatters'])}
<p class="small">The next page films each of these, and the Ingestor that a Brewer can grow into.</p>`},
{title:'Brewers and the Ingestor, filmed', html:`
${pfilm('wastes_brew','Six films on the mod’s own Brewer and Ingestor models: a brew from feed to bottle, budding, a feral Brewer calmed, a Brewer fed 16 bottles of breath, the Ingestor’s culture, and its shrinking back when the domain dies.')}`},
{title:'The Ingestor in depth', html:`
<h3>A cultivator, not a brewer ${st('Built')}</h3>
<p>A Brewer fed 16 bottles of Dragon’s Breath where breath hangs, in a living domain or a Dragon Heart’s zone, swells with each and on the last becomes an Ingestor. The last bottle needs room for what it grows into, and no cage round it. A few grow wild too: up to 2 near the Roost of a domain that has stood unbroken for 3 days.</p>
<p>It no longer brews, so potion ingredients do nothing. Right-click it with a seed and it grows another of that seed every day, up to 8.</p>
<div class="strip">${I('phantom-membrane','Phantom Membrane')}${I('coral-dust','Coral Dust')}${I('chorus','Chorus Fruit')}${I('stabilised-chorus','Stabilised Chorus Fruit')}${I('void-tears','Void Tears')}${I('shelf-bud','Shelf Crystal')}</div>
<ul>
<li>Anything else it turns down, and says what it does take. Clicking with the seed it already grows never wipes the stock.</li>
<li>An empty hand takes what it grew. Sneaking with an empty hand pours out the stock and the seed.</li>
<li>A different seed starts a new culture. What it grew and the old seed spill out; nothing vanishes.</li>
<li>Too big for a lead, it stays where it grew. Out of a living domain or a Heart’s zone for long, it shrinks back into a Brewer and spills its stock.</li>
<li>Ingestors never bud.</li>
</ul>
${tip('Ingestor',[['e','Cultivating: Phantom Membrane (5/8)'],['o','Right-click it with a seed to cultivate']])}`},
{title:'A Lith’s lane', html:`
<h3>The lane is the creature ${st('Built')}</h3>
<p>A Lith is a view of its lane. The lane keeps a clock, and wherever you are, the Lith is put where the clock says it should be, within 112 blocks of a player. It is never saved in a chunk, so it can’t be lost, duplicated or stranded.</p>
${tb(['Lane rule','Value'],[['New lanes looked for','5% a second per player'],['Most lanes','3 in each 512-block region'],['Gap between shores','24 to 160 blocks'],['Climb between ends','24 blocks at most'],['Home range','Both ends within 256 blocks of the lane’s middle'],['Speed','2 blocks a second'],['Wait at each end','400 ticks']])}
<p>Two players can ride, like a boat. Void Drifters swimming in the tears below follow its shadow along the lane, so a Lith crossing is also where you go to catch a Drifter. A Shellless Shulker within 16 blocks that sees a free pit on its back makes for it and lodges there: one per pit, 2 pits a Lith. Lodged, it takes 40% of damage, a hit of 4 knocks it out, and its bite reaches a block further. Knocked out or put ashore, it waits 200 ticks before trying again.</p>
<p>Something built across a lane stops the Lith in front of it until the way is clear.</p>
${hear(['Lith grinds along','Lith docks','Lith casts off'])}`},
{title:'The Lith crossing', html:`
${film('wastes_lane','A full crossing at real speed: docked, boarded, across with Drifters following below, docked at the far end, and a Shellless Shulker lodging in a pit for the trip back.')}`},
{title:'Eight Liths', html:`
${pfig('wastes_lithvars','The eight variants on the mod’s one GeckoLib model, each beside a scrap of the shore it comes from. A lane’s variant follows the biomes at its two ends. Pick one; drag to turn it.')}`},
{title:'Brought down, grown back', html:`
${film('wastes_lithlife','A Lith hit with pickaxes mid-gap: it limps to the nearer shore at half speed instead of dropping its riders, crumbles, and five days later its lane grows a new one from 0.3 of full size.')}`},
{title:'Moorings in practice', html:`
${film('wastes_mooring','Building a Mooring, pointing a lane at it with a Lodestone Compass, calling the Lith with a bell, and holding it with redstone while a comparator lights the station.')}`},
{title:'Station ideas', html:`
<h3>Making a Lith run to a timetable ${st('Built')}</h3>
<p>A Mooring is a vanilla Lodestone with Worn End Stone on all four sides, beside open void for the Lith to dock in. Point a lane at it with a linked Lodestone Compass while the Lith is docked: the end it is docked at stays and the other end moves. The move is refused, with a reason, if the way is blocked, the gap is too near, too far or too steep, the Mooring is too far from the Lith’s home, or another Lith already docks there.</p>
<ul>
<li><b>Call button.</b> A bell within 8 blocks of the Mooring calls the Lith. It finishes any crossing first.</li>
<li><b>Timetable.</b> While a Mooring has a redstone signal the Lith waits there. A daylight sensor makes a day ferry; a clock circuit makes a shuttle.</li>
<li><b>Arrival board.</b> A comparator reads 15 while the Lith is docked: lamps, a note block, or a door that only opens when it is there.</li>
<li><b>Dragon-proof.</b> Worn End Stone can’t be broken by the dragon and nothing spawns on it, spawners included, so a station keeps its shape and stays quiet.</li>
</ul>
<p>Nobody owns a Lith. On a public server a Mooring belongs to whoever placed it: only they can point a Lith at it or hold one there with redstone.</p>
${tip('Worn End Stone',[['e','Dragon-proof and nothing spawns on it (spawners too); four around a Lodestone make a Lith Mooring']])}`},
{title:'How rough, and where', html:`
<h3>The further from a dragon, the less the islands hold together ${st('Built')}</h3>
<p>Each zone has a roughness from 0 to 1, and every chance below is multiplied by it. Ground under structures is left alone, and big spires keep 80 blocks from anywhere a city or relay could start, and from every First well.</p>
${tb(['Zone','Roughness'],[['Living domain','0 (smooth)'],['First Margin','0.25'],['End Wastes, Crystal Shelf','0.6'],['Deep Wastes (Void Kelp Forest)','1']])}
${tb(['Shape','At full roughness'],[
['<b>Shear</b>: a straight cut, one side slipped up','45% of 96-block cells; rise 2 to 6; reach 72'],
['<b>Steps</b>: slopes cut to the step below','Half the land; 3-block steps'],
['<b>Spire</b>: jagged, on the surface','25% of chunks; 7 to 20 tall'],
['<b>Hanging spire</b>: under a spired island','60% of spired islands'],
['<b>Big spire</b>: part of the island itself','80% of 192-block cells; base radius 7 to 13; 34 to 62 tall'],
['<b>Crater</b>: a bowl with a void-tear pool','Deep Wastes only; 20% of chunks; 4 deep']])}
<p class="small">The next pages show each shape on its own, then the same six islands rolled in each zone.</p>`},
{title:'Each shape on its own', html:`
${pfig('wastes_rough','Six cross-sections, cut open so you can see the profile. Each one loops: the shear slips, the slope steps, the spires and the big spire rise, the craters open. Pick one; drag to turn it.')}`},
{title:'The same islands, four zones', html:`
${fig('wastes_roughdial','Six islands with the same dice rolls, multiplied by each zone’s roughness. In a domain nothing happens; out in the deep Wastes most of them are sheared, stepped or spired, and only there do craters open.', [0,1,2,3].map(i => btn('zone'+i, ['Domain','Margin','Wastes','Deep Wastes'][i])).join(''), 'tall')}`},
{title:'Small life, and the eye above', html:`
<h3>What the small creatures give ${st('Built')}</h3>
<p>The Wastes’ small creatures each give something to a player who deals with them (PR 312). None of it needs a screen; you feed, watch or bottle.</p>
${tb(['Creature','What it gives','Numbers (config smallLife, prey)'],[
['<b>Scutter</b>','A small plated forager in groups. Fed Chorus Fruit it stops shying from you, noses the ground and digs up finds: on End Stone, Popped Chorus Fruit, Pebbled Loam, Small Shelf Crystal Buds, now and then an Ender Pearl, rarely an Architectural Fragment or Pinstone; on Breath Moss, Driftberries, Tendril Pods, Duskcaps, Breath Gel or Fen Ash','Fed 6,000 ticks; 2 finds a meal, 600 ticks apart; a fragment 2% of finds, the only renewable one; rolled up when hurt, 80 ticks at 40% damage'],
['<b>Void Froglight</b>','Draws drifting Void Motes to it, and they linger in its light','Within 8 blocks; up to 2; they fade at a quarter of the usual rate'],
['<b>Tear Frog</b>','Eats Endermites, which leave their XP and sometimes an Ender Pearl; frogs also eat small Void Drifters for a froglight','A pearl 25% of the time; never a named, leashed, ridden or bucketed Drifter'],
['<b>Tiny Tear Cube</b>','A glass bottle catches it as a Bottle of Void Tears','Any dimension'],
['<b>Shardmole</b>','On the Crystal Shelf it digs in when you come near, and sometimes drops a Small Shelf Crystal Bud','Digs in within 7 blocks unless you sneak; 25% damage while dug in']])}
<p>The First hunt the small prey: a Scutter, a Shardmole above ground, a Chorus Moth at rest. A First that is not an Elder or a Mourner looks for some about every 400 ticks, and prey that gets away (a moth takes off, a Shardmole digs in) is let go.</p>
<h3>The Onlooker</h3>
<p>High over the Wastes drifts a great eye. All Onlookers share one sight: sneak and hold one’s gaze to pay your levels in, stand and hold it to draw them out, from any of them. Die where one can see and it keeps your whole bar. It never comes inside a living domain or within 96 blocks of a First well. The maybes chapter has its ledger in full.</p>
<div class="strip">${I('pearl','Ender Pearl')}${I('froglight-violet','Void Froglight')}${I('tear-cube','Tear Cube')}${I('mote','Void Mote')}${I('pinstone','Pinstone')}</div>`},
{title:'Baby mobs, in 3D', html:`
${pfig('wastes_babies','The mod’s own models at baby size, beside their parents: Grazer calves, Drifter fry, a Wyrm egg in a chorus crown, Crawler nymphs, a Brewer bud and Seam Crawler hatchlings, and the Tear Frogs, which skip being young altogether.')}`},
]);

BOOK.add('caves', [
{title:'How a cave is cut', html:`
<h3>Noise in the island’s own density ${st('Built')}</h3>
<p>Caves are carved by the noise router while the island is shaped, so they are thread safe and can tell how thick the island is. That is why they only appear inside big islands: a cave needs room for its roof and floor.</p>
${tb(['Rule','Value'],[['Big enough','Height value 0 at the shore to 80 on a plateau; caves need enough of it'],['Kept from the edge of “big”','24 blocks'],['Solid roof over a cave','10 blocks; the surface is never holed'],['Solid floor under a cave','4 blocks, so a few cracks reach the underside'],['Height','Between Y 6 and Y 50'],['Fissures','About 44 blocks apart, 0.055 of that wide, 3 times taller than long, in half of a big island'],['Chambers','About 22 blocks, threshold 0.62'],['Wall roughness','0.45']])}
<p>After the shape comes the decoration. In each chunk 24 spots are tried. A chamber floor at or below Y 26 counts as deep: a floor spot there gets a small void-tear pool 25% of the time, and a wall spot an old First carving 6% of the time. Any cave wall spot gets a Crawler Sac 8% of the time.</p>
<p class="small">Changing these only affects chunks not yet generated.</p>`},
{title:'A cave, layer by layer', html:`
${pfig('wastes_cavegen','The same island cut open five times, each with one rule lit: where caves may go, the roof and floor they keep, fissures, chambers, and what decorates them. Pick a layer; drag to turn.')}`},
{title:'Into a cave', html:`
${film('wastes_cavefly','In by a crack in the island’s side, down a fissure, past a geode and the obsidian veins, into a deep chamber with its pool and carvings. A Crawler drops, a sac hatches, and a froglight sends them back into the dark.')}`},
{title:'What you find, and where', html:`
<h3>A checklist for a cave ${st('Built')}</h3>
${tb(['Thing','Where','Why it matters'],[
['Side and underside cracks','Island flanks and bottom','The only ways in; the top keeps its vanilla look'],
['Fissures','Through half of a big island','Tall and narrow: Seam Crawlers wait at the top'],
['Chambers','Round, about 22 blocks','Room to build a light'],
[I('amethyst','Amethyst geodes'),'In the walls, shelled in end stone','Amethyst for spyglasses and shelf work'],
['Obsidian and Crying Obsidian veins','In the walls','Crying Obsidian frames Dimensional Tears'],
['Void-tear pools','Deep chamber floors','Tear Frogs, Tear Cubes and a Bottle of Void Tears'],
['Old First carvings','Deep chamber walls','Lore only: end stone bricks, no sculk'],
[I('crawler-sac','Crawler Sacs'),'Any cave wall','A natural spawner for String'],
[I('hoard-crystal','Hoard Crystal'),'Small veins in the Void Slate of island cores','The End’s one thing worth mining: XP, nothing else'],
[I('pinstone','Pinstone'),'Veins of 3 to 9 in the cave band, thickest under a domain’s central island','Nothing teleports within 6 blocks of a placed block']])}
<p>No lava and no water, on purpose, and nothing that upgrades diamond or netherite. Sculk comes only from the First, along their trails and from First Liquid poured at an altar, so finding sculk in a cave means someone was there.</p>`},
{title:'Mining in the End', html:`
<h3>Two kinds of rock, one crystal ${st('Built')}</h3>
<p>The islands are End Stone on top and Void Slate in their cores and undersides, some ten blocks under any open surface. Cave floors stay End Stone. Both follow the Overworld’s stone path: mined without Silk Touch, End Stone drops End Cobblestone and Void Slate drops Cobbled Void Slate, and each smelts back. End Cobblestone makes stone tools, its own stairs, slabs and walls, and with Breath Moss a mossy cobble.</p>
<p>Eight End Cobblestone in a ring make an <b>End Furnace</b>. It smelts what a furnace smelts on the same fuel, with two End perks: chorus fuels (Chorus Litter, Chorus Bales, chorus wood and planks, Popped Chorus Fruit) burn twice as long, and End foods and End stone (Grazer Flank, Drifter Fillet, chorus fruit, End Cobblestone, Cobbled Void Slate, End Stone Bricks) cook twice as fast.</p>
<p><b>Hoard Crystal</b> is XP the dragons trailed over the islands for ages that sank into the rock and set. A vein sits in about one 16-block cube in five, up to 1.5 blocks across with 60% of it crystal, and only where the rock would be Void Slate. It glows faintly (light 3). Mine it with an iron pickaxe or better: 8 to 16 XP a block and 3 more for each level of Fortune, and nothing else. Silk Touch keeps the block, and a whole one thrown into a Void Well usually brings three First Liquid. You can also make one: crouch-use End Stone with an empty hand to pour in a level at a time, and at 160 points it sets.</p>
<p><b>Pinstone</b> is end stone that took in a dragon’s stillness. Each chunk gets four tries in its cave band. A try sets a vein half the time under a domain’s central island, falling to 8% at the domain’s edge, 1% in the Wastes and never in the deep Wastes. Mine it with an iron pickaxe or better and it drops itself. The maybes chapter shows what its field stops.</p>
${tb(['Number','Value','Config'],[['Hoard veins','1 cube in 5 (16 blocks); radius 1 to 1.5; 60% filled','ground.hoardCrystalChance, Cell, VeinRadius, VeinFill'],['Hoard XP','8 to 16, +3 per Fortune level','hoardCrystalXpMin, XpMax, FortuneXp'],['Poured to make one','160 points','hoardCrystalSteepXp'],['Pinstone veins','3 to 9 blocks; 4 tries a chunk; 50% / 8% / 1%','pinstone.*']])}
<div class="strip">${I('hoard-crystal','Hoard Crystal')}${I('pinstone','Pinstone')}</div>`},
{title:'Light, sacs and the Seam Crawler', html:`
<h3>Light is the whole defence ${st('Built')}</h3>
<p>A Seam Crawler never steps into light of 10 or more. Its paths treat lit blocks as walls, it won’t leap or drop onto anyone standing in such light, and one caught in light, say by a torch you just placed, runs for the nearest dark spot within 8 blocks before it does anything else.</p>
<p>Crawler Sacs follow the same rule. A sac hatches only while the face it opens onto is darker than 10, a player is within 16 blocks, and fewer than 3 crawlers are within 8 blocks of it. Then each random tick it has a 20% chance. Light the face and it stops.</p>
${fig('wastes_light','A torch at the left of a cave passage. Its light falls by one a block; cells at 10 or more glow. Crawlers keep to the dark end, and the sac only hatches while its face is dark.', `<label class="rg">Torch light <input type="range" data-act="light" min="0" max="15" value="14" aria-label="Torch light"></label>`)}`},
{title:'A string farm', html:`
<h3>The End’s own string</h3>
<p>Seam Crawlers drop 0 to 2 String. Because a sac hatches only with a player near and the room dark, a sac room is a string farm you run by standing in it.</p>
<ul>
<li><b>Find sacs</b> on any cave wall. Silk Touch moves one; breaking it otherwise gives nothing.</li>
<li><b>Keep the room dark</b> but stand within 16 blocks. Light yourself instead of the room, or stand behind glass.</li>
<li><b>Mind the cap:</b> a sac waits while 3 crawlers are within 8 blocks, so clear them as they come.</li>
<li><b>Hatchlings</b> are 0.45 the size with 8 health. A frog’s bite does 10, so Tear Frogs and vanilla frogs eat them until they grow up, 12,000 ticks later.</li>
<li><b>Safety</b>: grown crawlers have 16 health and bite for 3. They fall 8 blocks before a fall hurts them, so they will drop on you from a fissure top.</li>
</ul>
<p>Natural spawns are separate: up to 4 crawlers within 40 blocks, on dark cave floors at least 6 blocks under the surface, never on it.</p>
${hear(['Seam Crawler clicks','Seam Crawler drops'])}`},
]);

BOOK.add('bestiary', [
{title:'More behaviours', html:`
<h2>The newer creatures, filmed</h2>
<p>The films a few pages back cover the first set of creatures. These cover the ones that came later, each built around something a player can see and use.</p>
<ul>
<li><b>Tear Cube</b>: the shove, the split, the merge, frog food and froglights.</li>
<li><b>Seam Crawler</b>: bursts and freezes, the drop from a wall, flight from light, string.</li>
<li><b>Chorus Crawler</b>: the nest’s eyes, hops, feeds, tended chorus and the full hive.</li>
<li><b>Shellless Shulker</b>: shedding, the cracked shell, and bullets that lose their lock.</li>
<li><b>Aberrant hunt</b>: a blink-strike to step out of, a shriek an Echo Shard wards off, and the First’s own hunt of their kin.</li>
<li><b>Hollow fading</b>: coming loose, the Echo Shard for a witness, and the rescue.</li>
</ul>
<p>The Ingestor, the Lith and baby mobs have their own films in the chapter on the Wastes, and the roles of the First have one each there too.</p>
<p class="small">Every film uses the mod’s own GeckoLib model and its animations where it has one.</p>`},
{title:'The newer creatures', html:`
${pfilm('wastes_beasts','Six behaviour films. Pick one; drag to turn the camera; the slider scrubs.')}`},
{title:'Pools and caves, in numbers', html:`
<h3>Tear Frog and Tear Cube ${st('Built')}</h3>
${tb(['','Value'],[['Where','Void-tear pools in the Wastes and Void Kelp Forest'],['Frogs near a player','Up to 4, in groups of 2 or 3'],['Cubes near a player','Up to 2, rare and alone'],['Cube sizes','1, 2, 4; a kill always splits in two'],['Merge','Two of one size touching; 100 ticks after spawning, 600 after a split'],['Bottle of Void Tears','10% from a small cube killed, never eaten; or catch a tiny cube in a glass bottle'],['In a Drift field','Bounces 1.3× higher'],['Endermites','Tear Frogs eat them: their XP, and an Ender Pearl 25% of the time'],['Void Froglight','Draws up to 2 Void Motes within 8 blocks; they fade at a quarter speed']])}
<h3>Seam Crawler ${st('Built')}</h3>
${tb(['','Value'],[['Health, bite','16, 3 (hatchling: 8 health, 0.45 size)'],['Burst, freeze','16 ticks moving, 10 still'],['Drop','Onto a target up to 3 blocks aside and 2 or more below'],['Light limit','Never into light 10+; flees up to 8 blocks'],['Spawns','Up to 4 within 40 blocks, 6+ blocks under the surface'],['Drops','0 to 2 String']])}`},
{title:'Colonies and shells, in numbers', html:`
<h3>Chorus Crawler ${st('Built')}</h3>
${tb(['','Value'],[['Per nest or hive','3'],['Hop','Up to 8 blocks (doubled in a Drift field, halved for a nymph)'],['Feed','60 ticks clinging; 100 ticks between'],['Tended chorus','4 feeds turn the plant’s lowest block Stabilised'],['Full','After 4 feeds it goes home; 5 deposits fill a hive'],['Shearing a full hive','2 to 4 fruit; scatter for 24,000 ticks unless a lit campfire is under it'],['Breath cloud over a hive','Feeds count double for 1,200 ticks'],['Nests','20% of grove chunks with chorus, 2% elsewhere; 2 or 3 Crawlers']])}
<h3>Shellless Shulker ${st('Built')}</h3>
<p>A shulker sheds when space stops holding: unnamed shulkers in the Wastes now and then, and those in a dead domain when their grace runs out. Some of a Decaying City’s shulkers have already shed when it generates; the rest keep cracked shells and always drop Cracked Shulker Shells. Two cracked shells make one whole one.</p>
${hear(['Shellless Shulker lurks','Chorus Crawler phases'])}`},
{title:'Sphere 1 and the hunt, in numbers', html:`
<h3>The Hollow ${st('Built')}</h3>
${tb(['','Value'],[['Appears','5% a minute near a player in the Wastes, at least 96 blocks from any Void Well'],['Drift','0.04 blocks a tick, one way'],['Fades','Over 12,000 ticks; flakes off past halfway'],['Steadied','By a mote freed within 16 blocks, for 1,200 ticks; follows you at 0.12'],['Restored','Within 4 blocks of a Void Well inside that window'],['Witness','An Echo Shard for anyone within 32 blocks when it fades']])}
<h3>The Aberrant hunt ${st('Built')}</h3>
${tb(['','Value (config aberrant.*, firstTable.*)'],[['Conversion','A First held inside an active domain for 3 checks (100 ticks apart)'],['Hunts','Any player it sees within 16 blocks; no stare needed'],['Blink-strike','3.5 to 14 blocks away: marks a spot 1.4 behind you for 14 ticks, then lands and swings; 100 ticks between'],['Dodged','More than 2.8 from the mark: dazed 30 ticks, takes 1.5× damage'],['Shriek','30 ticks of wail, then 60 ticks of Darkness within 8 blocks, every 300 ticks; an Echo Shard in either hand wards it off'],['Silence','The First stand still 100 ticks on first seeing it'],['Leader','With a Mourner within 24 blocks the others wait for it'],['Drops','0 to 1 Ender Pearl, as an Enderman'],['Laid to rest','Killed within 32 blocks of the First: their well +0.4 for a day, an Echo Shard half the time']])}
${hear(['Hollow falls apart','Aberrant Enderman screams'])}`},
{title:'Who eats, follows and hunts whom', html:`
<h3>The Wastes as a web</h3>
<p>None of these creatures stands alone. Each arrow is a behaviour in the mod.</p>
${web([
['Tear Frog','eats','small Tear Cube',1],['Tear Frog','eats','Seam Crawler hatchling',1],['Tear Cube eaten','leaves','Void Froglight'],
['Void Froglight','lights','a cave, so Crawlers keep away',1],['Void Drifter','follows','a Lith’s shadow',1],['Shellless Shulker','lodges in','a Lith’s pit',1],
['Gatherer','carries','stray XP to the well',1],['Mourner and the First','hunt','an Aberrant',1],['Bottled Void Mote','steadies','a Hollow'],
['Chorus Crawler','tends','chorus into Stabilised Chorus',1],['The First nearby','empty','a Chorus Hive'],['Peeled at a well','supercharges','it'],
['Tear Frog','eats','an Endermite, sometimes for a pearl',1],['The First','hunt','Scutters and Shardmoles',1],['Fed Scutter','digs up','finds, now and then a fragment',1]])}
<p class="small">Bold: a creature from this chapter acting on another. The rest are items or blocks in between.</p>`},
]);
}
