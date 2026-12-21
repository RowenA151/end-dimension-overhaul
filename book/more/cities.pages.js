// Pages for the cities area: BOOK.add(chapter, [{title, html}, ...]) using the kit in window.CK.
// Chapters: cities (End Cities, loot, storage), structures, vaults (Vaults and keys), gear (End gear).
// Facts from the mod on main (Dec 20, 2026, PR 320): config defaults, loot tables, lang strings and the code itself.
{
const {I, BI, tb, st, fig, pfilm, pfig, mfig, mobPage, film, lbars, btn, th, ent, bars, blk, web, tip, steps} = window.CK;

// ---------- icons this area adds (prefixed ct- so they never clash) ----------
const D = window.ICONDEF;
D('ct-crumbled', 'block', {O:'#857684', o:'#a596a4', G:'#6f6270', g:'#9a8a98'}, [[2,2,'.'],[3,2,'.'],[13,13,'.'],[12,13,'.'],[13,12,'.'],[1,7,'k']]);
D('ct-rubble', 'dust', {C:'#7a6a78', c:'#2fa38f'});
D('ct-fragment', 'shard', {A:'#5a5468', B:'#2a2238', h:'#3fd0b0'});
D('ct-xpbottle', 'bottle', {L:'#9ee35a', l:'#efffb0', D:'#5a9a2a', g:'#cfe3ea'});
D('ct-glowstone', 'dust', {C:'#f2c230', c:'#fff0a0'});
D('ct-redstone', 'dust', {C:'#c0281e', c:'#ff7060'});
D('ct-sugar', 'dust', {C:'#f2f2f2', c:'#ffffff'});
D('ct-clump', 'orb', {A:'#e07fc2', B:'#a63d86', h:'#ffd6f1', p:'#ff9ad8'});
D('ct-residue', 'dust', {C:'#8a5a6e', c:'#e07fc2'});
D('ct-potion', 'bottle', {L:'#e07fc2', l:'#ffd6f1', D:'#a63d86'});
D('ct-anchored', 'template', {T:'#1f4a48', t:'#3fd0b0'});
D('ct-elytra', 'wing', {M:'#8f8aa6', m:'#c9c4dc'});
D('ct-shell', 'shell', {S:'#9a6a9a', s:'#c9a0c9', D:'#6a4a6a'}, [], [
"................",
"................",
"....kkkkkkkk....",
"...kSSSSSSSSk...",
"..kSsSSSSSSsSk..",
"..kSSSSSSSSSSk..",
"..kSSSSSSSSSSk..",
"..kDDDDDDDDDDk..",
"..kSSSSSSSSSSk..",
"..kSsSSSSSSsSk..",
"..kSSSSSSSSSSk..",
"...kDDDDDDDDk...",
"....kkkkkkkk....",
"................",
"................",
"................"]);
D('ct-cracked-shell', 'shell', {S:'#8a6e8a', s:'#b090b0', D:'#5a455a'}, [[6,3,'k'],[6,4,'k'],[7,5,'k'],[7,6,'k'],[8,8,'k'],[8,9,'k'],[9,10,'k'],[4,9,'k'],[5,9,'k'],[11,4,'k']]);
D('ct-bundle', 'bundle', {B:'#1f3a3a', b:'#2a5a55', G:'#3fd0b0', w:'#8a5a34'}, [], [
"................",
"......wwww......",
".....w....w.....",
"......wwww......",
".....kbbbbk.....",
"....kBBBBBBk....",
"...kBBbBBBBBk...",
"..kBBBBBBBGBBk..",
"..kBBBBBBGGGBk..",
"..kBBBBBBBGBBk..",
"..kBBBBBBBBBBk..",
"..kBbBBBBBBBBk..",
"...kBBBBBBBBk...",
"....kkkkkkkk....",
"................",
"................"]);
D('ct-void-altar', 'altar', {A:'#2a2238', a:'#4a3d5e', R:'#e0383e', r:'#ffb0b0'}, [], [
"................",
".......kk.......",
"......kRrk......",
"......kRRk......",
".......kk.......",
".......aa.......",
"......kaak......",
"..kkkkkkkkkkkk..",
"..kaaaaaaaaaak..",
"..kAAAAAAAAAAk..",
"..kAAAaAAAaAAk..",
"..kAAAAAAAAAAk..",
"..kAAaAAAAaAAk..",
"..kAAAAAAAAAAk..",
"..kkkkkkkkkkkk..",
"................"]);
D('ct-spent-altar', 'altar', {A:'#2a2238', a:'#4a3d5e', R:'#2b2433', r:'#3a3046'});
D('ct-worn-altar', 'altar', {A:'#2a2238', a:'#4a3d5e', R:'#8a7f99', r:'#b4aac2'});
D('ct-cage', 'cage', {I:'#8f8f96', P:'#a77ba7', B:'#e07fc2', b:'#ffd6f1'}, [], [
"................",
"..kkkkkkkkkkkk..",
"..kIkkIkkIkkIk..",
"..kI..I..I..Ik..",
"..kI..IbbI..Ik..",
"..kI.bBBBBb.Ik..",
"..kI.BBbBBB.Ik..",
"..kI.BBBBBB.Ik..",
"..kI.BBBBbB.Ik..",
"..kI.bBBBBb.Ik..",
"..kI..I..I..Ik..",
"..kI..I..I..Ik..",
"..kPPPPPPPPPPk..",
"..kkkkkkkkkkkk..",
"................",
"................"]);
D('ct-book', 'book', {B:'#7a3a8a', b:'#c9a3e0', R:'#e8d24a', r:'#fff3b0'});
D('ct-pinned', 'orb', {A:'#2a1f33', B:'#120d1a', h:'#c58cff', p:'#49f2e1'});

const B = (n, l) => I(n, l);
const pct = rows => bars(rows.map(([a,v]) => [a, v, v + '%']));

// =====================================================================
// END CITIES, LOOT, STORAGE
// =====================================================================
window.BOOK.add('cities', [
{title:'Where a city stands', html:`
<h2>Cities ring a domain, and fill the Wastes</h2>
<p class="lede">An End City never starts on an Eyrie or among its satellites. Cities stand at a domain’s outer edge and out in the Wastes beyond, and where one stands decides which kind it is.</p>
${tb(['Distance from the domain centre','What generates'],[
['Inside 0.8 × the domain radius','No city at all (cities.innerLimit)'],
['0.8 to 1.15 × the radius, the outer edge','A Domain End City while the dragon lives, and for 10 days after (cities.domainEdge, cities.decayDays)'],
['Beyond 1.15 × the radius','A Decaying End City, always'],
['Within 200 blocks of a satellite island’s edge','Nothing (cities.satelliteClearance)']])}
<p>A First well site keeps clear of cities rather than the other way round: where a city has already taken the ground, that well site is dropped.</p>
<p>The state is decided once, where the city is laid out, from the lattice and the domain registry. It is stamped on every piece, so a city whose chunks generate over several visits is still one city in one state. Every roll after that comes from the world seed and the block’s position, which means two players exploring the same city from opposite ends see the same holes in the same places.</p>
<p>With a domain radius of about 8,000 blocks, the band where Domain Cities can stand runs from about 6,400 to 9,200 blocks out from the Eyrie. That puts the living cities near the domain’s cloud boundary, a long way past the satellites a stronghold frame lands you on.</p>
<p class="small">Each of these is a config value under <code>cities</code>. Set innerLimit to 0 and cities may stand on Eyries again; set it at or above domainEdge and there are no Domain Cities at all.</p>`},
{title:'Where a city stands', html:`
${film('cities_where','One domain from above, at 1 unit to 400 blocks. Watch where cities may start, what kind each is, and how the band changes once the dragon is dead.')}`},

{title:'A Domain City, walked through', html:`
<h2>Vanilla’s city, dressed for a living domain</h2>
<p>A Domain City keeps vanilla’s layout: the base floor, towers with their rooms and tops, bridges, and the ship. The mod changes what is in it, and the way it looks.</p>
<ul>
<li><b>Amethyst.</b> Its purpur pillars are amethyst blocks and its magenta glass is purple. A living city reads as violet from a long way off.</li>
<li><b>The Void Altar</b> stands in the open middle of the base floor. Its crystal glows in its rune’s colour. It works once (End gear chapter).</li>
<li><b>Guarded Vaults</b> take the place of every chest. Each stays chained while any shulker, shelled or not, lives within 12 blocks of it.</li>
<li><b>The top vault</b> sits in the top room of the fat tower, the tallest tower a city has. It has the best table in the city and always holds a Void Enchantment. A Custodian keeps it (next pages).</li>
<li><b>A caged End Brewer</b> stands wherever vanilla put a brewing stand, ship included. You brew through the bars.</li>
<li><b>The ship’s elytra</b> hangs in its frame, whole, as in vanilla.</li>
<li><b>Shulkers aim true.</b> Inside a living domain a shulker is the vanilla shulker, and every one of them is a vault guard.</li>
</ul>
<p>Any ender chest a city would place becomes an Ender Relay facing the same way. There are no chests, no brewing stands and no ender chests left: nothing the city generates opens a screen.</p>
<p class="small">The film opposite walks a Domain City from the altar to the ship. The near walls are cut away so you can see in.</p>`},
{title:'A Domain City, walked through', html:`
${film('cities_tour','A Domain City while its dragon lives: altar, a Guarded Vault, the top vault in the fat tower, the caged Brewer and the elytra on the ship.')}`},

{title:'Ten days after the kill', html:`
<h2>What a dead domain does to its city</h2>
<p>Kill the dragon and the domain is dead at once. A Domain City standing in it does not fall down that day. Several clocks start instead, and each one carries part of the city over.</p>
${tb(['When','What happens','Config'],[
['Day 0','The domain is dead. Shulkers there are Destabilised: 30% slower','destabilised.slow'],
['From day 0','Unnamed shulkers outside a living domain lose their aim: 35% of bullets lose their lock and fall away','shellless.missChance'],
['Day 7','Each shulker’s grace (168,000 ticks) runs out: it sheds a Cracked Shulker Shell and leaves a Shellless Shulker','destabilised.fates'],
['Day 10','The city decays where it stands, a chunk at a time, when a player comes near','cities.decayDays'],
['After day 10','New cities in the band generate already decayed','cities.decayDays']])}
<p>The runtime decay is careful. Every 10 seconds it looks at the chunks within 4 chunks of each player in the End and decays at most 2 of them per check, only where the city’s first chunk is loaded. It uses exactly the rolls a city generated decayed would have used, so a city that decays in place ends up looking as if it had been born that way.</p>
<p>What it does to the blocks: 35% of purpur (amethyst included) becomes Crumbled Purpur in the same shape, 7% falls away, purpur stairs and slabs fall away twice as often, and 70% of end rods and stained glass goes. The ship decays 1.8 times as hard. First stonework grows over 15% of the purpur in whole 4-block patches. Guarded Vaults and the top vault rust through into Cracked Vaults. The altar is left alone, and so is any block an item frame or a shulker hangs on.</p>
<p class="small">A named shulker is never Destabilised, and a placed Dragon Heart shelters every shulker within 48 blocks. A domain brought back by resummoning stops the clocks. A crumbled block crafted with Popped Chorus Fruit is purpur again, each of the four shapes back to its own.</p>`},
{title:'Ten days after the kill', html:`
${film('cities_decay','A city across the days after its dragon dies, then a city that generates after day 10. The day counter is top left.')}`},

{title:'Two ways to become a ruin', html:`
<h2>Born decayed, or decayed in place</h2>
<p>There are two kinds of Decaying City, and they are not quite the same. A city that generates in the Wastes, or in a dead domain more than 10 days on, is placed through the decay processor piece by piece. A Domain City that was already standing when its dragon died is decayed afterwards, chunk by chunk, by the runtime pass. Some things only happen when a city is laid out.</p>
${tb(['','Generated decayed','Decayed in place'],[
['Purpur crumbles / falls away','35% / 7%','35% / 7%'],
['Stairs and slabs fall away','14%','14%'],
['End rods and stained glass lost','70%','70%'],
['Ship','1.8 × as hard','1.8 × as hard'],
['First stonework','15% of 4-block patches, with sculk veins','15% of patches'],
['Tower tops','60% lost; in ruined quarters towers snap off along a slant','Stand'],
['Broken towers','30% lean on their stump, 45% lie fallen beside it with rubble, the rest are gone','Stand'],
['Holes','Purpur over a hole follows it down 45% of the time; 55% of what fell lies in heaps below','None'],
['Overgrowth','Breath Moss, Chorus Litter and Driftvine where light comes in','None'],
['Bridge spans','30% gone','Stand'],
['Void tear pools','12% of 2×2 base floor patches','None'],
['Fragment Rubble','1% of open floor spots','None'],
['Shulkers','Cracked shells; half already Shellless','Shed on day 7'],
['Vaults','Cracked Vaults','Rust through into Cracked Vaults'],
['Ship’s elytra','Half the time, about 20% durability','Stays as it was'],
['Brewers','Broken cage, feral Brewer','Caged Brewer stays caged'],
['Altar','Worn rune: picks at random','Keeps its rune']])}
<p class="small">An unloaded chunk is never read from disk on the server thread to do this: the pass waits for the city’s start chunk to be loaded and tries again later.</p>`},

{title:'What decay leaves lying about', html:`
<h2>Blocks of a dead city</h2>
${blk('ct-crumbled','Crumbled Purpur, Pillar, Stairs, Slab','Built','Purpur left too long without a dragon. Each of the four purpur shapes has a crumbled twin that keeps its shape, so a ruined stair is still a stair. They mine and build like any block, and a stonecutter makes the pillar, stairs and slab from the block. Craft any of them with a Popped Chorus Fruit and it is purpur again.')}
${blk('ct-rubble','Fragment Rubble','Built','A low heap on a Decaying City floor. Break it for one or two rolls of what the city left: Architectural Fragments, XP bottles, glowstone, redstone, chorus, now and then breath or sealed First Liquid. It needs floor under it; knock the floor away and it tumbles, giving its loot once. An explosion gets nothing.')}
${blk('void-tears','Void tear pools','Built','Void tears seeping up through the base floor, in 2×2 patches, only where the floor around and below holds them. Bottle them for Dimensional Phase, or step in and see where you surface.')}
${blk('ct-cracked-shell','Cracked Shulker Shell','Built','What a shulker sheds where space stopped holding. Decaying shulkers with cracks across their shells drop it instead of a whole shell, and so do the shulkers they split into. Two make one whole Shulker Shell.')}
${blk('ct-fragment','First stonework','Built','End Stone Bricks, obsidian and crying obsidian over whole 4-block patches of purpur, with sculk veins on the floor where the First walked. What they built has no holes in it.')}
<p class="small">Pick a short film under the next page’s view to see each one up close.</p>`},
{title:'Decay up close', html:`
${pfilm('cities_bits','Decay up close. Pick one: Fragment Rubble, tear pools, First stonework, shells cracking and shedding, and the Crumbled Purpur family.')}`},

{title:'Caged and feral Brewers', html:`
<h2>The brewing stand became a creature</h2>
<p>Wherever vanilla put a brewing stand in a city, the mod puts a Brewer’s Cage with an End Brewer in it. A Brewer is a living brewing stand: feed it one ingredient and it brews, with no awkward base and no blaze powder.</p>
${tb(['','Domain City','Decaying City'],[
['The cage','Whole: iron bars on a purpur base','Broken open'],
['The Brewer','Inside, brewing through the bars','Feral, wandered off'],
['Using it','Use the cage: it uses the Brewer inside','Calm it first']])}
${steps([['ct-sugar','Feed one','an ingredient'],['ct-cage','400 ticks','20 s; 10 s in a domain'],['ct-clump','3 clumps','an empty hand takes one'],['ct-potion','Bottle a clump','effects last 1.5×']])}
<h3>Feral Brewers</h3>
<p>A feral Brewer runs from any player within 8 blocks and will not take an ingredient. A Chorus Fruit calms it on the spot, and it shows off its bulb to whoever calmed it. Leading it home on a lead calms it too. After that it is an ordinary Brewer you can keep.</p>
<h3>More Brewers</h3>
<p>Every brew leaves Brewer Residue. With a glass bottle that is an Awkward Potion; fed back to a Brewer it brews itself and buds a baby beside it, at most once a day (budCooldownTicks 24,000). The baby grows up in a day. Breaking a whole cage frees its Brewer, and a Brewer fed Dragon’s Breath where breath hangs swells toward an Ingestor, which is the bestiary’s story.</p>`},
{title:'Caged and feral Brewers', html:`
${pfilm('cities_brewer','End Brewers in the cities. Pick one: caged on a Domain City ship, feral in a Decaying City, and budding.')}`},

{title:'Loot, table by table', html:`
<h2>What the vaults hold</h2>
<p>Each vault rolls its own table for each player who opens it. The numbers below are the chance of getting at least one of a thing from one opening, worked out from the mod’s loot tables.</p>
<h3>Domain City vault (2 or 3 rolls)</h3>
${pct([['XP bottles ×3–6',31.3],['Void Enchantment',24.2],['Glowstone, redstone ×4–10',24.2],['Ender Pearls ×1–3',20.4],['Chorus Fruit ×3–8',20.4],['Shulker Shell ×1–2',16.6],['Spire trim template',12.6],['Dragon’s Breath ×1–2',12.6],['Homing book',8.5],['Pinning I–III book',8.5],['Anchored Upgrade template',8.5],['Architectural Fragment',8.5],['Sealed First Liquid',4.3]])}
<p class="small">Plus, on their own: a Drifting Ender Eye 20% of the time, a randomly enchanted book 8%, a Nether Star 3%. A wither skeleton skull or creeper head 4.3% each.</p>
<h3>Top vault (a sure Void Enchantment, then 3 to 5 rolls)</h3>
<p>The same table as a Guarded Vault, rolled more: a second Void Enchantment 35.6% of the time, XP bottles 45%, Homing and Pinning books 13.3% each, and an enchanted book on its own 25% of the time. It stays chained while its Custodian lives.</p>`},
{title:'Loot, table by table', html:`
<h3>Cracked Vault in a Decaying City (1 or 2 rolls)</h3>
${pct([['XP bottles ×2–5',29.7],['Glowstone ×3–8',24.1],['Redstone ×3–8',24.1],['Chorus Fruit ×2–6',15.4],['Dragon’s Breath ×1–2',12.4],['Architectural Fragment',12.4],['Sealed First Liquid',9.4],['Void Enchantment',6.3],['Homing or Pinning book',3.2]])}
<p class="small">Plus an End Respawn Anchor 8% of the time, an enchanted book 5% and a Nether Star 4%. No pearls, no templates, no shulker shells.</p>
<h3>Fragment Rubble (1 or 2 rolls)</h3>
${pct([['XP bottles ×1–3',33.1],['Architectural Fragment',28],['Glowstone ×2–4',28],['Redstone ×2–5',22.7],['Chorus Fruit ×1–3',17.3],['Dragon’s Breath',5.9],['Sealed First Liquid',5.9]])}
<h3>Elsewhere</h3>
<p>The <b>Eyrie Vault</b> always gives a Rift Gate, a Drifting Ender Eye and a Sealed First Liquid (Dec 20), then two rolls among Void Enchantment, Dragon Scales ×2–4 and the spire trim, a rare Void book 50% of the time and the music disc Lattice 12%. The <b>Keeper’s vault</b> gives a Keeper’s Survey, the Threshold Key back unbound and a Rift Gate, then a roll or two of pearls, an Eye, chorus or a diamond, a rare Void book 15% and the disc 8%. A <b>crypt’s reliquary</b> is on the next page.</p>
<p class="small">Diamond gear and basic materials are gone from End loot. The loot is enhancement: Void Enchantments, templates, End enchantment books, energy-dense materials, sealed First things.</p>`},
{title:'Loot, table by table', html:`
<h3>A crypt’s reliquary (1 or 2 rolls, then one sure roll)</h3>
<p>The far end of a satellite’s extra Rift Gate is sometimes a crypt cut into an island. Its east room is a reliquary: a dais under a mural, and a Cracked Vault between two urns. It opens by hand once per player. ${st('Built')}</p>
${pct([['XP bottles ×3–6',34.4],['Void Enchantment',26.4],['Architectural Fragments ×2–4',26.4],['Shulker Shell ×1–2',26.4],['Sealed First Liquid',18],['Anchored Upgrade template',9.2]])}
<p>Then one of Ender Pearls ×2–4 (43%), First Liquid ×1–2 (29%) or Popped Chorus Fruit ×3–6 (29%). On their own, a Drifting Ender Eye 10% of the time and an enchanted book 5%.</p>
<p class="small">The urns hold a little each: pearls, chorus, popped chorus, XP bottles, crying obsidian, amethyst or now and then a shulker shell. The crypt’s west gallery has two shulkers clinging in it and its south ossuary three endermites.</p>`},
{title:'Loot in 3D', html:`
${pfig('cities_loot','Every table as a fountain out of its vault. Pick a vault; the labels give the chance of at least one of each thing per opening.')}`},

{title:'The Custodian', html:`
<h2>A First its city set rigid</h2>
<p>Every Domain City’s top vault has a keeper: the <b>Custodian</b>, a First who stayed in its city until stable space set it hard. It is not a boss: no bar, no phases, no arena. It walks its tower’s upper floors, stopping now and then at the top vault, at a window, or to put fallen purpur back. ${st('Built')}</p>
<h3>One rule</h3>
<p>While the player it is after watches it, it is slow and armoured: its plates stay shut, it walks at about a third of its speed and takes 30% of any damage. Look away and violet light leaks from its plates for 8 ticks; look back in time and it stays put. Miss that and it blinks to you, lands with its plates open for 30 ticks, taking full damage, then shuts them and swings its slab arm.</p>
<p>Only its quarry’s gaze holds it shut, so in a group one player watches while a friend strikes the open plates. For each player on its floors when it turns on someone, up to four, it has half its health again.</p>
${tb(['','Default'],[
['Health','80, plus half per extra player'],
['Slab arm','11 damage, 3 blocks reach, every 30 ticks, knocks you back'],
['Blink','Only to a target 3.5 blocks or more away, at most every 60 ticks'],
['Its floors','11 blocks round the top vault, 14 below and 8 above'],
['What angers it','Opening anything in its tower, up to 48 blocks below the top vault'],
['Out of its reach','Hurt from where it will not go, it keeps its plates shut and heals 4 a second'],
['Drops','40 XP, nothing else']])}
<p>The top vault reads “Chained shut: its Custodian still keeps it” until it falls. When its domain dies it comes loose as the city decays and walks out as a Peeled, which can be led to a well and given back to the First.</p>
<p class="small">Config: the <code>custodian</code> section (<code>health</code> 80, <code>watchedSpeed</code> 0.35, <code>shutDamage</code> 0.3, <code>attackDamage</code> 11, <code>blinkWindupTicks</code> 8, <code>openTicks</code> 30, <code>healthPerFighter</code> 0.5, <code>xp</code> 40). The model and its moves are in the models chapter.</p>`},
{title:'The Custodian', html:`
${film('cities_custodian','The Custodian on its own model in a top room: tending its vault, slow while watched, the glow, the blink and the open plates, a friend’s blow, its slab arm, and the chains falling when it crumbles.')}`},

{title:'Relays out in the world', html:`
<h2>One in, one out, no screen</h2>
<p>An <b>Ender Relay</b> is where the End lets you send things home. It never opens a screen at the Relay itself: crouch and use it with a stack in hand to put the stack in, use it without crouching to take back up to a stack of the most recent kind.</p>
<h3>Where Relays are</h3>
<ul>
<li>As shrines on End land, in domains and in the Wastes: a 5×5 dais of End Stone Bricks with the Relay on an obsidian heart and two end rods to find it by. None within 256 blocks of an Eyrie (relay.eyrieClearance), and since Dec 20 none within 64 of a satellite’s arrival room, court or waystones (relay.satelliteClearance), so a shrine never stamps over an arrival court.</li>
<li>Wherever an End City would have put an ender chest.</li>
<li>Wherever you put one: seven Obsidian round an Eye of Ender, with an Architectural Fragment on top, make an Ender Relay of your own. It works like a found one and mines back with a diamond pickaxe.</li>
</ul>
<p>Overworld villages no longer build a Relay plot (Rowen, Dec 19).</p>
<h3>Whose store it is</h3>
${tb(['Where the Relay is','Which store','Holds'],[
['Inside a living domain','The domain’s communal store, shared by everyone there','1,728 items'],
['Anywhere else, or a fallen domain','Your own store, kept through death','1,728 items'],
['A fallen domain, taking out','The domain’s leftovers first, then your own','']])}
<p>A store keeps kinds of item with counts, not slots: no stack sizes, up to 256 kinds. Putting in a kind it already has moves that kind to the top, which is what the next plain use hands back. It will not take a shulker box or bundle with anything inside.</p>
<p class="small">Communal Relays are the PRESET choice (yes on private servers). relay.communal = NO makes every Relay personal.</p>`},
{title:'Relays in 3D', html:`
${pfilm('cities_relay','Relays at work. Pick one: a Relay in the Wastes, a shared one in a living domain, a fallen domain, the panel beside your ender chest at home, and the Ender Bundle.')}`},
{title:'The Ender Bundle', html:`
<h2>A Relay you carry</h2>
<div class="blk">${I('ct-bundle')}<div><h4>Ender Bundle ${st('Built')}</h4><p>${tip('Ender Bundle',['eHold in main hand. Crouch + use: off-hand stack into your Relay; use: take the latest out'])}</p></div></div>
<p>The Ender Bundle works on your own Relay store, wherever you are, in any dimension. Hold it in your main hand. Crouch and use it to put in the stack in your other hand; use it to take back up to a stack of the latest kind, into the other hand if it is empty or into your pack.</p>
${tb(['Rule','Default'],[
['Puts in while your store holds fewer than','1,152 items (relay.bundleItems)'],
['Takes out','Always, however full the store is'],
['Time between uses','10 ticks, half a second (relay.bundleCooldownTicks)'],
['Reaches a domain’s communal store','Never'],
['A Relay crouch-used with the bundle in hand','Is left alone, so the bundle works beside a Relay']])}
<p>The lower cap is the point. A Relay can fill your store to 1,728; the bundle stops at 1,152, so it can never take the last third that Relays leave for what you find in the field. Mining over the void with a Homing pickaxe and an Ender Bundle, nothing you dig up has to come home in your pack.</p>
<h3>Messages you will see</h3>
<p>${tip('',['eInto your Relay (1,104 items, the bundle fills it to 1,152)'])} ${tip('',['eThe bundle can’t put more in (1,152 items, fills to 1,152)'])} ${tip('',['eHold something in your other hand to put in'])}</p>`}
]);

// ---------------------------------------------------------------- structures
window.BOOK.add('structures', [
{title:'The Threshold Stronghold', html:`
<h2>A satellite is a stronghold with a camp at its door</h2>
<p class="lede">Follow an Eye of Ender and it leads you to the nearest satellite of a stronghold cluster. Since 1.0.0 what you dig into there is a <b>Threshold Stronghold</b>: a small stronghold of its own, built in stone bricks with an End frame at the back. It replaced the old Threshold Ruin, and the Keeper moved out to the End. ${st('Built')}</p>
${tb(['Part','Where, front to back','What is in it'],[
['The stair','Down from the surface','The way in, with a pillagers’ survey camp round its mouth'],
['The corridor','At the stair’s foot','A guardroom off its west side'],
['The library','The long room','Shelves and lecterns with the Keeper’s Survey books; a cistern to the west, a map room to the east'],
['The storeroom','Behind the library','The chest with the Cluster Chart; cells to the east'],
['The portal room','The far end','The 2×2 End frame, a mural of the frame and its Eye over it']])}
<h3>Who is there</h3>
<p>Four pillagers camp round the stair within 20 blocks, one of them a captain with the banner, and four more stray through the rooms. The portal room has a silverfish spawner, as old strongholds do. One stronghold in four is the deep kind the pillagers never found: sealed 56 blocks underground, unlit and decayed, with no camp and nobody in it.</p>
<h3>What it holds</h3>
<p>The storeroom chest always has the <b>Cluster Chart</b> and a <b>Keeper’s Survey</b>, plus three to six rolls of supplies. The barrels hold supplies and the guardroom’s kit, and every lectern carries one of the builders’ four survey books. The Survey itself is a map of the End with a red X on the nearest Keeper’s dungeon.</p>
<p class="small">Two to four Eyes light the frame. Step in and you land at 8× this position, in the arrival room on the matching satellite island in the End. Getting into the End has the full walk-through.</p>`},
{title:'The Threshold Stronghold', html:`
${film('struct_ruin','A Threshold Stronghold cut open from the side: the camp at the stair, the corridor and guardroom, the library and its lecterns, the storeroom chest, and the frame room at the back.')}`},

{title:'The Keeper’s dungeon', html:`
<h2>Far out in the Wastes, under a broken parapet</h2>
<p>The Threshold Keeper guards its own dungeon now, cut into a thick End island far out past every domain: at most one in each region 1,536 blocks square, at least 384 blocks from any domain’s edge and 24 from any well, under at least 4 blocks of rock. ${st('Built')}</p>
${tb(['Part','What is in it'],[
['The shaft','Down from a broken parapet on the island’s top'],
['The corridor','A Chainbound Crawler spawner in its alcove'],
['The hall','Ten blocks high, banded columns, Shellward posts, and the Keeper asleep'],
['The reward room','Four urns and the Keeper’s vault, which takes the Threshold Key']])}
<p>The Keeper still has 120 health, the sweep, the chain pull, the Chain Slam and the Eye’s Glare. It grows by half its health for each extra fighter up to four, and drops a Threshold Key for each of them and 120 XP. Its vault gives a Keeper’s Survey (so the hunt goes on to the next dungeon), the key back unbound, and a Rift Gate.</p>
<p class="small">A stronghold’s Survey marks the nearest dungeon, a vault’s the next one along. A satellite’s farthest extra Rift Gate leads to one now and then. Getting into the End has every move of the fight.</p>`},

{title:'The Eyrie', html:`
<h2>The nest, the pillars and the Spire</h2>
<p class="lede">Every cluster’s centre island is an Eyrie. It is where the dragon lives, and since 1.0.0 it has a nest and a tower rather than a dais and a bowl. ${st('Built')}</p>
<ul>
<li><b>The nest.</b> A rough, natural hill 16 blocks high, 56 blocks south of the centre, with terraces, shoulders and rock tors. On top is a hollow three deep with a scorched floor, Scale Piles and one block of bedrock, flush: the dragon lies there, and a Heart set on it resummons.</li>
<li><b>The pillars.</b> Ten obsidian pillars with End Crystals, scattered from 38 to 190 blocks out, nearer likelier, with the side toward the Spire left open. The two shortest are caged.</li>
<li><b>The breath zone.</b> Round the nest, 48 to 96 blocks across its lobes, nothing grows and nothing spawns. Past it lies the Enhanced Grove.</li>
<li><b>The Spire.</b> 18 blocks from the centre toward the nest: a slate root, a gap, and the upper tower floating on its keel round a column of Lift Pads. Its forecourt holds the Eyrie portal, a 3×3 that is always lit.</li>
<li><b>The Eyrie Vault.</b> In the Spire’s floating pod. Sealed while the dragon lives: “The dragon sits on its hoard”.</li>
<li><b>The ring.</b> Round the forecourt hang the Eyrie’s halves of every satellite’s Rift Gate, in shrines: one or two grand arches, the rest low posts.</li>
</ul>
<h3>After the kill</h3>
<p>The rewards land by the perch: the Heart, the head, two Wing Membranes, four to eight scales and the XP. There is no exit portal; the forecourt’s portal is the way home all along. A Dragon Scale then opens the vault once for each player: a Rift Gate, a Drifting Ender Eye, a Sealed First Liquid, two rolls of Void Enchantments, scales and the spire trim, a book half the time and now and then the music disc.</p>`},
{title:'The Eyrie', html:`
${film('struct_eyrie','An Eyrie from the cloud line down: the nest and its socket, the scattered pillars, the Spire and its always-lit portal, the kill, and the vault in the Spire’s pod.')}`},

{title:'Where you land', html:`
<h2>The arrival room and the arrival court</h2>
<h3>The arrival room ${st('Built')}</h3>
<p>A frame drops you at 8× its Overworld position, which is always the middle of a satellite island. There you stand in an open, ruined room with no roof, so you can never land inside a wall. No hostile mob spawns in it.</p>
<p>In the room are the lit 2×2 frame you came through, which is the way back; a broken frame in a corner, as a hint that frames are things that can move; and the island’s half of a Rift Gate link, sealed until you open it with a Threshold Key from the dungeons; then one pearl takes you to the Eyrie. The link is chained on the Eyrie’s side too, so the way back waits until a Threshold Key frees it (one key, one link) or the dragon dies (all of them). Outside, 15 blocks out, waystones carry the satellite’s extra Rift Gates, already lit.</p>
<h3>The arrival court ${st('Built')}</h3>
<p>The Lattice Gates were cut on Dec 19, and their stones moved here. About 30 blocks from the room, on ground near the room’s height, stands the court where the First once arrived: rings of paving, an avenue back to the room, and an arch, a henge or the ruin of an arch over it. The old frame lies flat in the paving. At the avenue’s end a <b>Wayfinder stone</b> holds an End Rod already turned toward the nearest First well, and a builders’ urn at its foot holds two to four Architectural Fragments. Nothing in the court takes anyone anywhere.</p>
<p class="small">The Lattice itself is reached by stepping into a First well, or with a Sealed First Liquid, now. Its own chapter has the rest.</p>`},
{title:'Where you land', html:`
${pfilm('struct_more','Two places by the arrival. Pick one: the arrival room a frame drops you in, and the arrival court beside it with its Wayfinder stone.')}`},

{title:'Three small First pieces', html:`
<h2>The altar, the anchor and the cold doorway</h2>
<p>Two of these are things you make now, not things you find.</p>
<div class="blk">${I('xp-altar')}<div><h4>The XP Altar ${st('Built')}</h4><p>Crafted from three Architectural Fragments round a Sculk Catalyst on three Polished Void Slate. Since Dec 18 it no longer generates in the Overworld (Rowen); old worlds keep the ones they had. A Rift Gate moved six times breaks. Use the Broken Rift Gate on the altar and it burns 8 sculk blocks within 6 blocks of itself, nearest first, and the wear is gone. Any other worn tool, weapon or armour piece used on it is mended too, 32 durability for each sculk block. Burnt sculk turns to plain deepslate. Short of fuel, it tells you how short: “The altar needs more sculk nearby (5 of 8)”. A bottle of First Liquid poured near it seeps in and grows 8 Seeped Sculk.</p></div></div>
<div class="blk">${I('respawn-anchor')}<div><h4>The End Respawn Anchor ${st('Built')}</h4><p>A First-made respawn point that works in every dimension and never explodes. It holds up to 4 charges: a block of sculk is one, four bottles of First Liquid or Bottled Void Motes are one, or crouch with an empty hand to pour in 100 XP points. Charges don’t pay for waking there. They pay for a death: charged, it pulls everything you carried back to itself, and that spends every charge. It never touches the sleep timer, so phantoms still come. Craft it from four Crying Obsidian, four Echo Shards and a Recovery Compass, or get one now and then from a Void Well or a Decaying City’s Cracked Vault (8%). The First’s well sites no longer have one standing.</p></div></div>
<div class="blk">${I('echo-shard')}<div><h4>The Dead Lattice frame ${st('Built')}</h4><p>Every Ancient City generated with the mod gets one more frame: the First’s small one, one block wide and two tall, against the back wall of a side bay in the lower hall behind vanilla’s great frame. It is a Cold Doorway. Step through and you are in that city’s cold room, with candles, bones, sculk and the odd echo shard. Three times in ten there is chorus, a bottle of Void Tears or nether wart, and about one room in eight holds a Potion of Dimensional Phase.</p></div></div>`},
{title:'Three small First pieces', html:`
${pfilm('struct_small','Three small pieces. Pick one: a crafted XP Altar mending a gate, the End Respawn Anchor charging and catching a death, and the Dead Lattice frame in an Ancient City.')}`},

{title:'Structures at a glance', html:`
<h2>What each one is for</h2>
${tb(['Structure','Where','What you go there for'],[
['Threshold Stronghold','Overworld, on each satellite point','The Cluster Chart, a Keeper’s Survey, a frame into the End'],
['Arrival room','The middle of each satellite island','The way home, a Rift Gate half open out to the Eyrie, waystones'],
['Arrival court','Beside each arrival room','A Wayfinder stone, a builders’ urn of fragments'],
['Keeper’s dungeon','The Wastes, past every domain','The Keeper, its vault, Threshold Keys, the next Survey'],
['Shrines and crypts','Far ends of a satellite’s extra gates','A spent altar now and then; a crypt’s reliquary vault'],
['Eyrie','The centre island of each cluster','The dragon, the Spire and its portal, the Eyrie Vault'],
['Domain End City','A living domain’s outer edge','Guarded Vaults, the Custodian’s top vault, the Void Altar, a caged Brewer'],
['Decaying End City','Past the edge, and the Wastes','Cracked Vaults, rubble, feral Brewers, Shellless shulkers'],
['First well site','The Wastes and Margins','The First and their well; First Liquid, which sealed opens the Lattice'],
['Ender Relay','Cities, End shrines, or crafted','Storage that follows you across dimensions'],
['XP Altar','Crafted (old worlds: the Overworld surface)','Mending a Broken Rift Gate, and worn gear'],
['End Respawn Anchor','Crafted, a Void Well, a Decaying City vault','A respawn point that brings your things back'],
['Dead Lattice frame','Every Ancient City','A cold room, and the Dead Lattice']])}
<p class="small">Every placement number above (spacing, clearance, chance) is a config value. The 3D picker two chapters back shows the shapes at rest; the films in this chapter show them in use.</p>`},
]);
}
