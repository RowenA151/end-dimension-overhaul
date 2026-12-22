// The bestiary: one page a creature, each with its trailer (trailers*.js). The index is a wall of portraits cut from
// shots/beasts.png, drawn from the real models by scripts/book-portraits.js in the order below.
{
const {tb, web} = window.CK;
// a bestiary page: the creature's trailer (more/trailers*.js), what it does, then its facts as [label, text] rows
const beast = (id, name, where, body, facts, key) => ({ch:'bestiary', beast:key || id, title:name, html:`
<p class="k">${where}</p><h2>${name}</h2>
<figure class="f3 trailer"><div class="v3d nolab" data-scene="trailer_${key || id}"><canvas></canvas><div class="lb"></div><div class="tbtn"><button type="button" data-act="sound" aria-pressed="false">Sound</button><button type="button" data-act="play">Pause</button><button type="button" data-act="full" aria-label="Full screen" title="Full screen (or double-click)">⛶</button></div></div></figure>
${body.map(p => `<p>${p}</p>`).join('')}
${tb(['',''], facts, 'facts')}`});
const WALL = [['Of the Origin',[['The First',0],['The Hollow',1],['Void Mote',2],['The Onlooker',3],['The Peeled',4],['Aberrant Enderman',5]]],
 ['Of the Wastes and the Shelf',[['Scutter',6],['The Lith',7],['End Brewer',8],['The Ingestor',9],['Shardmole',10],['Puffwisp',11]]],
 ['Of the groves and pools',[['Chorus Crawler',12],['Breath Grazer',13],['Chorus Moth',14],['The Vaulter',15],['Tear Frog',16],['Tear Cube',17],['Void Drifter',18]]],
 ['Of the dragons',[['Eyrie Sovereign',19],['Ragwing',20],['Eyas',21],['Veilwing',22],['Wyrm',23],['Elder Wyrm',24],['Wyrm Shadow',25]]],
 ['Of the sky',[['Skyray',26],['Moonfish',27]]],
 ['Of the caves, the dungeon and the cities',[['Seam Crawler',28],['Chime Crawler',29],['Chainbound Crawler',30],['Shellward',31],['Threshold Keeper',32],['Shellless Shulker',33],['The Custodian',34]]]];
const N = WALL.reduce((n, g) => n + g[1].length, 0), COLS = 8, ROWS = Math.ceil(N/COLS);
const tileOf = (n, i) => `<button type="button" data-page="${n}"><i style="background-size:${COLS*100}% ${ROWS*100}%;background-position:${i%COLS/(COLS-1)*100}% ${(i/COLS|0)/(ROWS-1)*100}%"></i><span>${n}</span></button>`;
const AT = Object.fromEntries(WALL.flatMap(g => g[1])); window.BEASTTILE = n => { if (!(n in AT)) console.error('no creature called', n); return tileOf(n, AT[n]); }; // a portrait that opens its page, for any other page
window.BOOK.add('bestiary', [
{ch:'bestiary', title:'Bestiary', html:`
<h2>Bestiary</h2>
<p>Everything that lives in the End. Tap one to see it.</p>
${WALL.map(([g, L]) => `<h4 class="wh">${g}</h4><div class="wall">${L.map(([n, i]) => tileOf(n, i)).join('')}</div>`).join('')}
<p class="small">The players in these trailers wear <a href="https://modrinth.com/resourcepack/tras-fresh-player" target="_blank" rel="noopener">Fresh Moves</a> by IthanMendoza (<a href="https://creativecommons.org/licenses/by-nc-sa/4.0/" target="_blank" rel="noopener">CC BY-NC-SA 4.0</a>; its player model and skins, repacked for this page). In the six filmed ones, Endermen, shulkers and the cat wear <a href="https://modrinth.com/resourcepack/fresh-animations" target="_blank" rel="noopener">Fresh Animations</a> by FreshLX.</p>`},

// ---- Of the Origin ----
beast('the-first', 'The First', 'A Void Well in the Wastes, far from any living domain', ['Tall, quiet, and here before the dragons. Two to five of them keep a well. They leave you alone unless you hurt one, and they answer offerings dropped at the well.', 'Each has a role. It shows in what they carry, and it changes what they will do for you.'], [
 ['Health','20 hearts'],
 ['Prey','They hunt Scutters, Chorus Moths and Shardmoles.'],
 ['Their own','One that turns Aberrant is mourned first, then hunted.'],
 ['Drops','A Sculk Catalyst one time in ten. The well becomes less for it.']]),
{ch:'bestiary', title:'Six roles at a well', html:`
<h2>Six roles at a well</h2>
${tb(['Role','You know it by','What it does for you'],[
['<b>Wellkeeper</b>','The tallest, with a bowl of First Liquid','Offerings count only while it stands at the well.'],
['<b>Mender</b>','Hands stained crying-obsidian purple','Mends a Broken Rift Gate for one bottle of First Liquid.'],
['<b>Gatherer</b>','Stooped, with a green shimmer at its hands','Carries stray XP to the well, and halves the wait between Bottles o’ Enchanting.'],
['<b>Wayfinder</b>','Thin, restless, facing outward','For a Bottled Void Mote, walks you to the next well, never through a living domain.'],
['<b>Mourner</b>','Dark-marked, standing apart','Leads the hunt for an Aberrant and raises its cairn.'],
['<b>Elder</b>','The longest limbs, a halo of motes, only at big wells','Offerings at its well roll one step kinder.']])}
<p>If the Wellkeeper dies or turns, the well is quiet for a day. Another of them takes up the role a well needs most.</p>`},
beast('hollow', 'The Hollow', 'Drifting across the Wastes', ['One of the First that lost its well, coming apart as it goes. Left alone it fades, and if you are there to see it, it leaves an Echo Shard.', 'Give it a Bottled Void Mote and it steadies. Lead it to a well and it is one of the First again.'], [
 ['Health','10 hearts'],
 ['Drops','Nothing, if you kill it']]),
beast('void-mote', 'Void Mote', 'Near wells, tears and Void Froglights', ['A small bright core in a turning lattice. It drifts, and it goes into a glass bottle.', 'A Bottled Void Mote is a gift the First understand. It pays a Wayfinder, steadies a Hollow, points at First Liquid when you shake it, and burns in a Respawn Anchor.'], [
 ['Light','They gather round a Void Froglight and stay a while.']]),
beast('onlooker', 'The Onlooker', 'High over most islands; in flocks up in the sky biomes', ['A great eye that keeps your experience. Crouch and hold its gaze for three seconds to pay levels in. Stand and hold it to take them back, from this one or any other.', 'Die in its sight and your whole XP bar goes to the bank. If it is staring past you, turn round.'], [
 ['Health','10 hearts'],
 ['It keeps','Up to 50 levels, yours alone'],
 ['Pay one','It stays near for a day and turns Endermen away.'],
 ['Hit one','It blinks 16 blocks off and spills some of the stray XP it has drunk.']]),
beast('peeled', 'The Peeled', 'Deep in the Wastes, rarely in a domain, and now and then among Overworld Endermen', ['An Enderman unwinding toward what the First are. It minds its own business until you hold its eyes. Then it freezes, looks back, and comes for you.', 'Put it on a lead instead and take it to a Void Well. It steps in, the well runs over for five minutes, and one of the First steps out.'], [
 ['Health','15 hearts'],
 ['Hide your gaze','Wear a Carved Pumpkin or a Dragon Head.'],
 ['A supercharged well','Fills up to six bottles without emptying.'],
 ['Drops','A Sculk Sensor half the time, rarely an Echo Shard']]),
beast('enderman@aberrant', 'Aberrant Enderman', 'Where a dragon was brought back over settled First', ['One of the First, twisted when a dead domain came alive again. It hunts any player it sees.', 'It marks the ground behind you before it blinks there. Step aside and it lands dazed. An Echo Shard in your hand wards off its shriek of Darkness.'], [
 ['Lay it to rest','Where the First can see, and their well is kinder to you for a day.'],
 ['Drops','Up to 1 Ender Pearl']], 'enderman-aberrant'),

// ---- Of the Wastes and the Shelf ----
beast('scutter', 'Scutter', 'The End Wastes', ['A small plated forager that noses the dust in groups. It runs from anyone who is not crouching, and rolls into a ball when hurt.', 'Feed it a Chorus Fruit. For five minutes it stops shying and digs up two finds.'], [
 ['Health','3 hearts'],
 ['From End Stone','Popped Chorus Fruit, Pebbled Loam, crystal buds, sometimes an Ender Pearl, rarely an Architectural Fragment or Pinstone'],
 ['From Breath Moss','Berries, pods, Duskcaps, Breath Gel or Fen Ash'],
 ['Drops','Up to 1 Chorus Fruit']]),
beast('lith', 'The Lith', 'The Wastes, on a lane between two islands; wandering in the sky biomes', ['A living slab of End Stone, five blocks across. It ferries you between islands and waits at each end.', 'Step on, or use it to sit. There are two seats. Up in the sky it follows a long loop and calls at a few islands.'], [
 ['Health','50 hearts, and only a pickaxe really hurts it'],
 ['Moorings','A Lith Mooring calls it, holds it with redstone, and can be set as its new shore.'],
 ['Its crown','Chorus, crystal, a crying pool, tendrils, First carvings, a purpur ruin or craters: each lane has its own.'],
 ['Drops','24 to 40 End Stone, once it has crumbled']]),
beast('end-brewer', 'End Brewer', 'Caged on Domain City ships, feral in Decaying Cities', ['A brewing stand that lives. Feed it one ingredient and it brews with no base. Take the clump by hand, or in a bottle for a longer potion.', 'Crouch with an empty hand to empty it.'], [
 ['Health','6 hearts'],
 ['Leavings','Feed it its own Brewer Residue and it buds a small one.'],
 ['Grow it','Eight Breath Gel in a living domain make it an Ingestor.'],
 ['Drops','1 or 2 Brewer Residue']]),
beast('ingestor', 'The Ingestor', 'Wherever you grow one, in a living domain', ['A Brewer grown huge. It no longer brews. Give it one thing to grow, and it makes one more each day, up to eight.', 'Take them with an empty hand. Crouch to empty it.'], [
 ['Health','30 hearts'],
 ['It will grow','Phantom Membrane, Coral Dust, Chorus Fruit, Stabilised Chorus Fruit, Void Tears, Shelf Crystal, Moth Dust, Wyrm Scale, Breath Gel, Tendril Pods, Driftberries or Husk Segments'],
 ['Drops','3 to 6 Brewer Residue']]),
beast('shardmole', 'Shardmole', 'The Crystal Shelf', ['A low digger with the Shelf growing out of its back. Walk up without crouching and it buries itself until only the crystals show.', 'Buried, it takes a quarter of the damage. Leave it six quiet seconds and up it comes.'], [
 ['Health','5 hearts'],
 ['Drops','A Small Shelf Crystal Bud, about one time in three']]),
beast('puffwisp', 'Puffwisp', 'Over the Wastes and the Shelf, and in the sky biomes', ['A gas sac with a glowing heart. Everything near it floats. Hold it on a lead and you fall as slowly as it does.', 'In the sky there is sometimes a giant. Land on one and it throws you back up. Crouch to sink through.'], [
 ['Health','2 hearts, or 20 for a giant'],
 ['Breed','On Breath Gel'],
 ['Drops','1 or 2 Breath Gel, and far more from a giant']]),

// ---- Of the groves and pools ----
beast('chorus-crawler', 'Chorus Crawler', 'Chorus Groves, in nests and hives', ['The grove’s keeper, a jointed centipede in popped-chorus husk that twines up stalks. It works chorus as bees work flowers and never attacks.', 'Hurt one and those near it swell for a second, then puff. Whoever is close finds themselves up to six blocks away, unhurt.'], [
 ['Health','3 hearts'],
 ['Use','Only hive Crawlers weave chorus into Stabilised Chorus. A swollen, glowing one drops the fruit it carries.'],
 ['Breed','A Chorus Flower each makes a nymph'],
 ['Drops','1 or 2 Chorus Litter']]),
beast('breath-grazer', 'Breath Grazer', 'Living domains, in herds', ['It drifts with its mouth open, straining the dragon’s breath out of the air, and swoops low over Breathblooms to feed.', 'Hit an orb and it pops for Breath Gel. With two gone it flees. They grow back while it feeds.'], [
 ['Health','8 hearts'],
 ['Coral','Domain Coral grows faster near a herd.'],
 ['Colours','Violet, pale lavender at the Margin, and rose-gold near the Roost'],
 ['Breed','On a Breathbloom. Hold one on a lead for a farm.'],
 ['Drops','1 or 2 Grazer Flank']]),
beast('chorus-moth', 'Chorus Moth', 'The Chorus Grove and Lantern Hollows', ['Pale and fuzzy, with a chorus-flower eye on each wing. It flutters low and settles on End Rods and chorus flowers.', 'A flower it rests on sometimes grows a step.'], [
 ['Health','1½ hearts'],
 ['Hunted by','The First, who can only catch it while it rests'],
 ['Drops','Up to 1 Moth Dust, which works like bone meal on the grove’s plants']]),
beast('vaulter', 'The Vaulter', 'The outer Chorus Groves, in herds of two to four', ['A fat, shy inchworm. It backs away from a stare, so come from the side, or wear a Carved Pumpkin, and feed it Driftberries.', 'Ride it with an empty hand. Hold jump and its spine lights from tail to head. Let go and it leaps, then glides you down unhurt.'], [
 ['Health','15 hearts'],
 ['Full leap','Five jumps high and about 20 blocks across'],
 ['Chain it','Land with jump held and the next charge starts half full.'],
 ['Stay','Crouch and use it. Two breed on Driftberries.'],
 ['Drops','1 to 3 Husk Segments']]),
beast('tear-frog', 'Tear Frog', 'The rims of tear pools, in twos and threes', ['Dark glass with the void inside, and a sac that glows. It eats small Tear Cubes and small Void Drifters, and leaves a Void Froglight in its own colour.', 'It eats Endermites and Crawler hatchlings too, so one by a Rift Gate keeps the mites down.'], [
 ['Colours','Violet in the Chorus Grove, teal in the Kelp Forest, pale everywhere else'],
 ['Breed','On Chorus Fruit or Tendril Pods. Bred, named and leashed frogs stay.']]),
beast('tear-cube', 'Tear Cube', 'Tear pools of the Wastes and the Kelp Forest', ['Void tears that hold together and hop. They look for each other and join, whatever their sizes. A big one drinks the pool it stands in, and gives it back when it bursts.', 'Cut one and it splits. Its shove can push you sideways through open air.'], [
 ['A tiny one','Fits in a glass bottle: a Bottle of Void Tears.'],
 ['An empty bucket','Draws out what it drank.'],
 ['Eaten by','Tear Frogs, who leave a froglight']]),
beast('void-drifter', 'Void Drifter', 'The tear seas', ['A great glass-bodied fish that swims the void and carries two: two players, or you and an animal you are leading. It needs no saddle.', 'Hold jump for a leap from the sea up over the islands. Then it glides: look down to dive, sprint to fold its fins and plunge, and look up to turn that speed into a swoop. It swims in water too, and its riders keep their breath. On land it only creeps.'], [
 ['Health','6 hearts'],
 ['Feed it','Driftberries or Tendril Pods, for up to three pips. A leap with a pip goes about 25 blocks higher.'],
 ['Chorus Saddle','Makes it quicker, and closer in its turns and braking.'],
 ['Small ones','Fit in a bucket. Frogs eat them unless they are named or leashed.'],
 ['Drops','1 or 2 Drifter Fillets']]),

// ---- Of the dragons ----
beast('cluster-dragon', 'Eyrie Sovereign', 'The Eyrie at the middle of every living domain', ['One to an Eyrie, crowned with horns, with spiked shoulders and a tail like a mace. It rounds its towers, mends from any End Crystal still standing, and drops to its perch to breathe.', 'Its heart brightens before a charge, so get off its line. Break the crystals, chain it down, and fight it on the ground.'], [
 ['Health','See the dragon chapter: it grows with its cluster'],
 ['Ages','Young adults wear a paler hide. An old one is darker, scarred, a little larger and slower, with longer, heavier breath.'],
 ['Its death','Opens the way to the sky, and ends the domain until it is woken again.']]),
beast('wild-dragon', 'Ragwing', 'A nest of its own, out past a cluster’s domain', ['Hatched outside the Eyries and bound to none. Lean and weathered, with a ram’s horns, a mane of quills and wings torn to rags.', 'It scans the ground as it flies and is never still on its nest. It has no heart plates, so it spits instead of mending.'], [
 ['Size','A little over half the Eyrie Sovereign'],
 ['Ages','An old one goes dark and scarred. Only an old Ragwing raises young, one or two, on islets at the rim of its domain.'],
 ['Shed scales','While it is home and you are near, a Dragon Scale falls at its nest now and then.'],
 ['Drops','Dragon Scales, but no Dragon Heart']]),
beast('young-dragon', 'Eyas', 'Islets at the rim of an old Ragwing’s domain', ['A quarter of an Eyrie Sovereign’s size and all in down, with big eyes and stubs for wings. It keeps a small domain of its own, flees from players and never fights.', 'Hurt it, and its parent comes for you.'], [
 ['Health','12 hearts'],
 ['If its parent dies','It turns to where the old one fell and calls, then leaves for good.'],
 ['Feed it','Crouch with a Grazer Flank and feed it on its perch. At most once a day it sheds a Wing Membrane.'],
 ['Drops','A Dragon Scale, and sometimes a Wing Membrane']]),
beast('sky-dragon', 'Veilwing', 'Every sky biome', ['A grown dragon of the open sky, storm-blue and slender, with long wings, a second small pair behind them and a tail that ends in streamers. It circles crags, Halos and islets, comes down to perch, and flies over to look you over.', 'Leave it alone and it does the same. Hurt it and it hunts you, spitting breath and diving, until it calms or you drop out of the sky.'], [
 ['Health','40 hearts'],
 ['Dive','4 hearts'],
 ['Stand still','While it circles you, on level ground, and it lands beside you, lowers its head and sniffs. Run and it is off.'],
 ['The peaceful way','One that leaves its perch sometimes leaves a Dragon Scale there. The nest on the Elder Perch is a favourite.'],
 ['Drops','1 or 2 Dragon Scales, and a Wing Membrane a quarter of the time. No other comes near you for ten minutes.']]),
beast('wyrm', 'Wyrm', 'Living domains and the sky biomes', ['Wingless dragon-kin with soft horns, cheek frills and a breath pouch in its throat. In a domain it curls up in small hollows; in the sky it flies in skeins.', 'It is peaceful. Strike it and it rears up for a second, then fights.'], [
 ['Health','12 hearts'],
 ['Shedding','Well fed, it sheds Wyrm Scales: one makes a Phantom Membrane, four make leather. One you raised from an egg sheds twice as often, and at once for Breath Gel.'],
 ['Drops','1 or 2 Wyrm Scales and up to 2 Bones']]),
beast('elder-wyrm', 'Elder Wyrm', 'Old living domains, the High Roost and the Wyrm Cradle', ['Longer and paler than a Wyrm, with antler horns, a beard and a saddle plate behind its neck. It is the only one you can ride.', 'Climb on with an empty hand. Up in the breath, feed it Coral Dust from its back a few times to tame it. You steer it bare-handed: forward flies where you look, jump climbs. A Breathbloom on a Stick only gives it a short burst of speed.'], [
 ['Health','30 hearts'],
 ['Where it flies','In breath, or anywhere up in the sky biomes. Elsewhere it settles and slithers.'],
 ['Rest','Crouch and use it. Neither of you takes fall damage.'],
 ['Drops','3 to 5 Wyrm Scales and 1 to 3 Bones']]),
beast('wyrm-shadow', 'Wyrm Shadow', 'Near Wyrms, in the dark', ['The End’s weaker Phantom. Shadows gather where Wyrms fly, never because you have not slept, and one at a time they fold and swoop.'], [
 ['Keep them off','A tamed cat, as with Phantoms'],
 ['Drops','Up to 1 Phantom Membrane']]),

// ---- Of the sky ----
beast('skyray', 'Skyray', 'Open sky, a school to each patch of air', ['Small rays with starlit backs. Glide with three or more close by and their slipstream carries you, no rockets needed.', 'The school closes in round you until you leave its air. Dragons and Wyrms scatter it.'], [
 ['Drops','A Phantom Membrane, about one time in three. It mends an Elytra.']]),
beast('moonfish', 'Moonfish', 'The sky biomes, thickest at the Halos', ['Living bubbles that hang in schools. Glide in among three or more and they buoy you up.', 'They pop when they die.'], [
 ['Drops','A Phantom Membrane, about one time in three. It mends an Elytra.']]),

// ---- Of the caves, the dungeon and the cities ----
beast('seam-crawler', 'Seam Crawler', 'End caves, dim Duskcaps and the deep layer', ['The stalker, gaunt on high needle legs, with violet slits for eyes. It creeps up on you and holds still while you look at it, but only for about three seconds, and never within three blocks.', 'Its crouch lasts under a second, then it pounces at the spot where you stood. Step aside and it lies sprawled for just over a second, open to a hit. If it lands, you are slowed and it runs back into the dark.'], [
 ['Health','8 hearts'],['Bite','1.5 hearts'],['Light','It never steps into light of 10 or more. One torch or Void Froglight makes a cave safe.'],['Nest','Crawler Sacs on dark cave walls hatch a small one now and then while a player is near. Shear a full one for 2 to 4 String, over a campfire if you want its eggs to stay quiet.'],['Drops','0 to 2 String. Tear Frogs eat the hatchlings.']]),
beast('chime-crawler', 'Chime Crawler', 'Crystal Hollows, round a Chime Nest', ['The brood, heavy and slow, with amethyst grown through its back. Hurt one and every one within 12 blocks turns on you: two bite while the rest circle.', 'Now and then one rings its crystals for a second and a half. When the note breaks it hurts everything within 4 blocks, and more with others close by. Get clear, or hit it hard enough to kill the note.'], [
 ['Health','10 hearts, with a little armour'],['Bite','1.5 hearts'],['Burst','2 hearts, plus half a heart for each other Chime Crawler near, up to three'],['Quiet them','Right-click an Amethyst Block and every one within 8 blocks freezes for 3 seconds. That block then rests for 10.'],['Use','Climbing an Amethyst Block, it grows buds there, so a dark pen of amethyst is an amethyst farm. Two Amethyst Shards make a nest lay.'],['Drops','0 to 2 String, and an Amethyst Shard half the time']]),
beast('chainbound-crawler', 'Chainbound Crawler', 'The Keeper’s dungeon, from a Bound Cocoon', ['A Seam Crawler yoked by the Keeper’s builders: low and plated, with one green Eye and a trailing chain. It does not fear light.', 'Arrows from the front glance off, except while it rears to lash. The lash hauls you in and slows you.'], [
 ['Health','10 hearts'],
 ['Bound Cocoon','Hangs from the dungeon’s ceiling, stirs for two seconds with a player within 16 blocks, then drops one. It keeps at most 4, and rests between them. Break it to stop them.'],
 ['Drops','0 to 2 String, and a Chain one time in five']]),
beast('shellward', 'Shellward', 'The Keeper’s hall', ['A Shellless Shulker housed in a chained stone box. Shut, it is hard to hurt, and up close it shoves.', 'It opens to charge a small Glare. Step behind a pillar, then strike while the lid is still up.'], [
 ['Health','12 hearts'],
 ['Drops','1 to 3 End Stone Bricks, up to 2 Chains, and now and then a Cracked Shulker Shell']]),
beast('threshold-keeper', 'Threshold Keeper', 'A dungeon far out in the Wastes', ['End stone and chains, with one Eye for a head. It hauls you in, slams the floor, sweeps, and lights a Glare you have to break the line of.', 'After its sweep the Eye lies bare for a moment. That is when it can really be hurt.'], [
 ['Slam','It lifts its fists for a second and drags the dust in toward its feet. Be five blocks away when they come down.'],
 ['Glare','Put a pillar between you before it fires.'],
 ['Helpers','Hurt the Keeper and every Chainbound Crawler near it attacks. When it dies the Shellwards break.'],
 ['Drops','2 to 6 Chains and 4 to 10 End Stone']]),
beast('shellless-shulker', 'Shellless Shulker', 'Decaying Cities and the Crystal Shelf', ['When a domain dies its shulkers shed their shells. What gets out walks, runs, leaps and bites.', 'It has no bullet and no armour.'], [
 ['Health','6 hearts'],
 ['The shell','A Cracked Shulker Shell stays behind. Two make a whole one.'],
 ['Drops','Up to 1 Cracked Shulker Shell']]),
beast('custodian', 'The Custodian', 'The tallest tower of a living Domain City', ['One of the First, set rigid by the space it stands in, still guarding the top vault.', 'While the player it hunts is watching, it is slow and its plates stay shut. Look away and it blinks to you and stands open. That is the moment to hit it.'], [
 ['Health','40 hearts'],
 ['Pinning or Pinstone','Stops the blink, and its plates never open.'],
 ['Its death','Opens the top vault.'],
 ['When the domain dies','It comes loose, and walks out as a Peeled.']]),
{ch:'bestiary', title:'Who eats, follows and hunts whom', html:`
<h2>Who eats, follows and hunts whom</h2>
<p>None of these creatures stands alone.</p>
${web([
['Tear Frog','eats','small Tear Cube',1],['Tear Frog','eats','Seam Crawler hatchling',1],['Tear Cube eaten','leaves','Void Froglight'],
['Void Froglight','lights','a cave, so Crawlers keep away',1],['Void Drifter','follows','a Lith’s shadow',1],['Shellless Shulker','lodges in','a Lith’s pit',1],
['Gatherer','carries','stray XP to the well',1],['Mourner and the First','hunt','an Aberrant',1],['Bottled Void Mote','steadies','a Hollow'],
['Chorus Crawler','tends','chorus into Stabilised Chorus',1],['The First nearby','empty','a Chorus Hive'],['Peeled at a well','supercharges','it'],
['Tear Frog','eats','an Endermite, sometimes for a pearl',1],['The First','hunt','Scutters and Shardmoles',1],['Fed Scutter','digs up','finds, now and then a fragment',1]])}
<p class="small">Bold: a creature from this chapter acting on another. The rest are items or blocks in between.</p>`}
]);
}
