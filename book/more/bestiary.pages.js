// The bestiary: one page a creature, each with its trailer (trailers*.js). The index is a wall of portraits cut from
// shots/beasts.png, drawn from the real models by scripts/book-portraits.js in the order below.
{
const {tb, web, show} = window.CK;
// a bestiary page: the creature's trailer (more/trailers*.js), what it does, then its facts as [label, text] rows
// shot: a picture from the game (shots/g-<id>.jpg) until its trailer is made
const beast = (id, name, where, body, facts, key, shot) => ({ch:'bestiary', beast:key || id, title:name, html:`
<p class="k">${where}</p><h2>${name}</h2>
${shot ? `<figure class="shot"><img src="shots/g-${id}.jpg" alt="${name}" loading="lazy"></figure>` : `<figure class="f3 trailer"><div class="v3d nolab" data-scene="trailer_${key || id}"><canvas></canvas><div class="lb"></div><div class="tbtn"><button type="button" data-act="sound" aria-pressed="false">Sound</button><button type="button" data-act="play">Pause</button><button type="button" data-act="full" aria-label="Full screen" title="Full screen (or double-click)">⛶</button></div></div></figure>`}
${body.map(p => `<p>${p}</p>`).join('')}
${tb(['',''], facts, 'facts')}`});
const WALL = [['Of the Origin',[['The First',0],['The Hollow',1],['Void Mote',2],['The Onlooker',3],['The Peeled',4],['Aberrant Enderman',5]]],
 ['Of the Wastes and the Shelf',[['Scutter',6],['The Lith',7],['End Brewer',8],['The Ingestor',9],['Shardmole',10],['Puffwisp',11]]],
 ['Of the groves and pools',[['Chorus Crawler',12],['Breath Grazer',13],['Chorus Moth',14],['The Vaulter',15],['Tear Frog',16],['Tear Cube',17],['Void Drifter',18]]],
 ['Of the dragons',[['Eyrie Sovereign',19],['Ragwing',20],['Eyas',21],['Veilwing',22],['Wyrm',23],['Elder Wyrm',24],['Wyrm Shadow',25]]],
 ['Of the sky and the deep void',[['Skyray',26],['Moonfish',27],['The Rasp',44],['Skylance',35],['Gloamfish',36],['Knucklebone',45]]],
 ['Changed by where they live',[['Gale Scutter',46,'Changed by the sky'],['Storm Shardmole',47,'Changed by the sky'],['Eggshell Knucklebone',48,'Changed by the sky'],['Hushed Scutter',49,'Changed by the deep'],['Hushed Peeled',50,'Changed by the deep']]],
 ['Of the Hanging Waters',[['Tideray',40],['Bellfish',41],['Deepwisp',42],['Reedlance',43]]],
 ['Of the caves, the dungeon and the cities',[['Seam Crawler',28],['Chime Crawler',29],['Chainbound Crawler',30],['Shellward',31],['Threshold Keeper',32],['Shellless Shulker',33],['The Custodian',34],['The Stilled',37],['The Wick',38],['The Yoked',39]]]];
const N = WALL.reduce((n, g) => n + g[1].length, 0), COLS = 8, ROWS = Math.ceil(N/COLS);
const tileOf = (n, i, at=n) => `<button type="button" data-ch="bestiary" data-page="${at}"><i style="background-size:${COLS*100}% ${ROWS*100}%;background-position:${i%COLS/(COLS-1)*100}% ${(i/COLS|0)/(ROWS-1)*100}%"></i><span>${n}</span></button>`;
const AT = Object.fromEntries(WALL.flatMap(g => g[1]).map(([n, ...r]) => [n, r])); window.BEASTTILE = n => { if (!(n in AT)) console.error('no creature called', n); return tileOf(n, ...(AT[n] || [])); }; window.BEASTTILE.has = t => t in AT || Object.values(AT).some(r => r[1] === t); // a portrait that opens its page, for any other page
window.BEASTWALL = WALL.map(([g, L]) => `<h4 class="wh">${g}</h4><div class="wall">${L.map(q => tileOf(...q)).join('')}</div>`).join('');
window.BOOK.add('bestiary', [
{ch:'bestiary', title:'How to watch them', html:`
<h2>How to watch them</h2>
<p>Come slowly. Nearly every creature out here starts at a noise or a stranger, and most of them go back to what they were doing if you crouch and wait.</p>
<p>Then you see the rest. They greet their own kind when they pass. Fish start games that the whole school joins. A dragon’s shadow makes the small ones look up, or duck.</p>
<p>And they turn on each other. Step aside so that one creature’s blow lands on another, and they forget about you.</p>
<p class="small">The players in these trailers wear <a href="https://modrinth.com/resourcepack/tras-fresh-player" target="_blank" rel="noopener">Fresh Moves</a> by IthanMendoza (<a href="https://creativecommons.org/licenses/by-nc-sa/4.0/" target="_blank" rel="noopener">CC BY-NC-SA 4.0</a>; its player model and skins, repacked for this page). In the filmed ones, Endermen, shulkers and the cat wear <a href="https://modrinth.com/resourcepack/fresh-animations" target="_blank" rel="noopener">Fresh Animations</a> by FreshLX.</p>`},

{ch:'bestiary', title:'Worth taking along', html:`
<h2>Worth taking along</h2>
<p>Many of these creatures are of use far from home. Once you have led a peaceful one on a Lead, or carried it in a Boat or a Minecart, it stays where you let it go.</p>
<figure class="shot"><img src="shots/g-use-lead.jpg" alt="Three Moonfish on leads" loading="lazy"><figcaption>Three Moonfish on leads</figcaption></figure>
<h4 class="wh">For a farm</h4><table class="facts"><tr><td>Chorus Moth</td><td>Makes crops grow by night, as bees do by day.</td></tr><tr><td>Chorus Crawler</td><td>A hive beside a Chest harvests Sugar Cane and Bamboo.</td></tr><tr><td>Shardmole</td><td>Fed an Amethyst Shard, it finds buried ore.</td></tr><tr><td>Scutter</td><td>Fed a Chorus Fruit, it digs in soil, sand, gravel and Nether ground too.</td></tr><tr><td>Knucklebone</td><td>Hoards what the place it lives in has.</td></tr><tr><td>Reedlance</td><td>Fits in a Water Bucket too, and catches wild fish for you.</td></tr><tr><td>Chime Crawler</td><td>Tuned with an Amethyst Shard, it rings when a monster comes near. Kept on Amethyst Blocks, it grows buds, and a tuned one does not need the dark.</td></tr><tr><td>The Rasp</td><td>Scrapes tarnished copper clean, and takes scutes off Armadillos.</td></tr></table><h4 class="wh">To get about</h4><table class="facts"><tr><td>Skyray, Moonfish, Skylance</td><td>Three let go in one place help whoever glides by.</td></tr><tr><td>The Lith</td><td>Two Moorings and Dragon’s Breath grow a ferry over any water or chasm.</td></tr><tr><td>Bellfish, Tideray</td><td>Fit in a Water Bucket, and bring air or a tow to any water.</td></tr><tr><td>Gloamfish</td><td>Three slow a fall in the deep void.</td></tr><tr><td>Deepwisp</td><td>A small one in a bucket makes a way out of a pool, or a moat that stings.</td></tr></table><h4 class="wh">To keep you safe</h4><table class="facts"><tr><td>Tear Frog</td><td>Eats Silverfish, Endermites and small Magma Cubes.</td></tr><tr><td>End Brewer</td><td>Four Gunpowder make it a walking splash potion: a harmful one runs at monsters, a helpful one to you when you are hurt.</td></tr><tr><td>The Stilled</td><td>Freed, led home and let go, it rebuilds what a Creeper blows up.</td></tr><tr><td>Wyrm Shadow</td><td>Caught in a Glass Bottle, it is a Potion of Invisibility.</td></tr><tr><td>Shellless Shulker</td><td>Given a Shulker Shell, it is a Shulker again.</td></tr></table>
<div class="shots">${[['use-mole','A Shardmole dug in over ore, throwing up bits of it'],['use-moths','Chorus Moths at work in a field']].map(([f, c]) => `<figure><img src="shots/g-${f}.jpg" alt="${c}" loading="lazy"><figcaption>${c}</figcaption></figure>`).join('')}</div>`},
{ch:'bestiary', ...window.FILMPAGE(window.CHAINS, '', window.CHAINS.scenes.filter(s => s.who).map(s => `<h4 class="wh">${s.n}</h4><div class="wall">${s.who.map(window.BEASTTILE).join('')}</div>`).join('') + `<h4 class="wh">And besides</h4>${tb(['',''],[['Tear Frog','Eats a small Tear Cube'],['Tear Frog','Eats a Seam Crawler hatchling'],['Void Drifter','Follows a Lith’s shadow'],['Shellless Shulker','Lodges in a Lith’s pit'],['Mourner and the First','Hunt an Aberrant'],['A crafted hive’s Crawlers','Turn chorus stable or unstable, then charge its buds'],['The First nearby','Empty a Chorus Hive'],['Tear Frog','Eats an Endermite, sometimes for a pearl'],['The First','Hunt Scutters and Shardmoles'],['Reedlance','Eats small fish'],['The Rasp','Rides a Skyray’s back'],['Seam Crawler','Drums on a Knucklebone’s house'],['Bellfish','Hides in a Deepwisp’s threads']], 'facts')}`)},

// ---- Of the Origin ----
beast('the-first', 'The First', 'A Void Well in the Wastes, far from any living domain', ['Tall, quiet, and here before the dragons. Two to five of them keep a well. They leave you alone unless you hurt one, and something comes back for what you throw into the well.', 'Each has a role. It shows in what they carry and how they spend the day. Any of them does the same for you.'], [
 ['Health','20 hearts'],
 ['Left alone','They look up when a dragon goes over, and greet one another. They still know a Hollow, and greet it too.'],
 ['Prey','They hunt Scutters, Chorus Moths and Shardmoles.'],
 ['Their own','One that turns Aberrant is mourned first, then hunted.'],
 ['Drops','A Sculk Catalyst one time in ten. The well becomes less for it.']]),
{ch:'bestiary', title:'Six roles at a well', html:`
<h2>Six roles at a well</h2>
${tb(['Role','You know it by','What you see it do'],[
['<b>Wellkeeper</b>','The tallest, with a bowl of First Liquid','Stands at the well and holds up what it asks for today.'],
['<b>Mender</b>','Hands stained crying-obsidian purple','Repairs things round the well. Any of them mends a Rift Gate for a bottle of First Liquid.'],
['<b>Gatherer</b>','Stooped, with a green shimmer at its hands','Carries stray XP to the well.'],
['<b>Wayfinder</b>','Thin, restless, facing outward','Usually the one that leads you to the next well for a Bottled Void Mote, never through a living domain.'],
['<b>Mourner</b>','Dark-marked, standing apart','Leads the hunt for an Aberrant and raises its cairn.'],
['<b>Elder</b>','The longest limbs, a halo of motes, only at big wells','Keeps to the totem by its well. The others bow to it.']])}
<p>If the Wellkeeper dies or turns, the well is quiet for a day. Another of them takes up the role a well needs most.</p>`},
beast('hollow', 'The Hollow', 'Drifting across the Wastes', ['One of the First that lost its well, coming apart as it goes. For a few days after a dragon dies more of them drift over its land, and in the deep below it. Left alone it fades, and if you are there to see it, it leaves an Echo Shard.', 'Give it a Bottled Void Mote and it steadies. Lead it to a well and it is one of the First again.'], [
 ['Health','10 hearts'],
 ['Left alone','It still greets the First.'],
 ['Drops','Nothing, if you kill it']]),
beast('void-mote', 'Void Mote', 'Near wells and Void Froglights', ['A small bright core in a turning lattice. It drifts, and it goes into a glass bottle.', 'A Bottled Void Mote is a gift the First understand. For one, they lead you to the next well. It also steadies a Hollow, points at First Liquid when you shake it, and burns in a Respawn Anchor.'], [
 ['Light','They gather round a Void Froglight and stay a while.']]),
beast('onlooker', 'The Onlooker', 'Over a crystal bed by every First\'s well, high over the Wastes, and in flocks up in the sky biomes', ['A great eye that draws the experience out of sculk and, with a First, sets it into Hoard Crystals. The sculk stays, and fills again. One that glows green is full: follow it to a well.', 'Mine a bed in its sight and its pupil shrinks to a point. Then it fires, and pulls your levels out before it hurts you. Go in while they are down at the sculk, or keep rock or a shield between you.'], [
 ['Health','10 hearts'],
 ['Die in its sight','All your XP waits in a glowing stone where you fell. Break it to have it back.'],
 ['What a beam takes','Lies in a glowing stone in its bed, or near you if it has none.'],
 ['Left alone','If it is staring past you, turn round: something hostile is near. Endermen walk away from it.'],
 ['Hit one','It blinks 16 blocks off, spills a quarter of its XP, and it and its kin fire on you.']]),
beast('peeled', 'The Peeled', 'Deep in the Wastes, rarely in a domain, and now and then among Overworld Endermen', ['An Enderman unwinding toward what the First are. It minds its own business until you hold its eyes. Then it freezes, looks back, and comes for you.', 'Put it on a lead instead and take it to a Void Well. It steps in, the well runs over for five minutes, and one of the First steps out.'], [
 ['Health','15 hearts'],
 ['Hide your gaze','Wear a Carved Pumpkin or a Dragon Head.'],
 ['A supercharged well','Fills up to six bottles without emptying.'],
 ['Drops','A Sculk Sensor half the time, rarely an Echo Shard']]),
beast('enderman@aberrant', 'Aberrant Enderman', 'Where a dragon was brought back over settled First', ['One of the First, twisted when a dead domain came alive again. It hunts any player it sees.', 'It marks the ground behind you before it blinks there. Step aside and it lands dazed. An Echo Shard in your hand wards off its shriek of Darkness.'], [
 ['Lay it to rest','Where the First can see, and they remember it well of you.'],
 ['Drops','Up to 1 Ender Pearl']], 'enderman-aberrant'),

// ---- Of the Wastes and the Shelf ----
beast('scutter', 'Scutter', 'The End Wastes and the Void Kelp Forest', ['A small plated forager that noses the dust in groups. It runs from anyone who is not crouching, and rolls into a ball when hurt.', 'Feed it a Chorus Fruit. For five minutes it stops shying and digs up two finds. A Vaulter Husk buys two minutes and one find.'], [
 ['Health','3 hearts'],
 ['From End Stone','Popped Chorus Fruit, Pebbled Loam, crystal buds, sometimes an Ender Pearl, rarely an Architectural Fragment or Pinstone'],
 ['From Breath Moss','Berries, pods, Duskcaps, Breath Gel or Fen Ash'],
 ['Away from the End','Seeds, roots and vegetables from soil, flint, clay and nuggets from sand and gravel, quartz, gold and Nether Wart from Nether ground'],
 ['A Fox','Noses it once it has rolled up, listens to it with its head on one side, and trots off.'],
 ['Drops','1 Raw Shellmeat']]),
beast('lith', 'The Lith', 'The Wastes, on a lane between two islands; wandering in the sky biomes', ['A living slab of End Stone, five blocks across. It ferries you between islands and waits at each end.', 'Step on, or use it to sit. There are two seats. Up in the sky it follows a long loop and calls at a few islands.'], [
 ['Health','50 hearts, and only a pickaxe really hurts it'],
 ['Its manners','It waits a little for a player on the way to it, gives under your step, and bows to another Lith in passing. With nobody aboard it plays dead when a dragon flies over.'],
 ['Moorings','Ring a bell near a Lith Mooring and its Lith comes. Redstone on the Mooring holds it there, and a Lodestone Compass linked to one sets it as the Lith’s new shore.'],
 ['Grow your own','Set two Moorings facing each other over open air or water, in any dimension, and pour Dragon’s Breath on one. A small Lith takes shape and is full grown in a day, or sooner with more breath. The block under the Mooring’s Lodestone picks its kind. It carries animals too.'],
 ['Brush it','Once a day a Brush brings loose what has gathered in its pits.'],
 ['Its crown','Chorus, crystal, a crying pool, tendrils, First carvings, a purpur ruin or craters: each lane has its own.'],
 ['Drops','24 to 40 End Stone, once it has crumbled']]),
beast('end-brewer', 'End Brewer', 'In small groups in the Chorus Grove, the Duskcap Forest and living Breath Fens; caged in city rooms and on End Ships; loose in Decaying Cities', ['A brewing stand that lives. Feed it one ingredient and it brews with no base. Take the clump by hand, or in a bottle for a longer potion.', 'Crouch with an empty hand to empty it.'], [
 ['Health','6 hearts'],
 ['Gunpowder','While a calm one brews or holds a potion, one Gunpowder makes its clumps splash ones, to be thrown.'],
 ['Overfull','The fourth Gunpowder is too much. With a harmful potion it runs at monsters, with a helpful one it runs to you when you are hurt, and there it swells and bursts with its potion. Some wild ones are Overfull already and run at you: sprint away, shoot it, or settle it with a Chorus Fruit.'],
 ['What you hold','It begs for what it can use, sniffs at what it can’t, and shrinks from a blade.'],
 ['Budding','Feed it Duskcap Sprouts or a Brown Mushroom and it buds a small one, once a day.'],
 ['Grow it','Eight Breath Gel in a living domain make it an Ingestor.'],
 ['Drops','The Potion Clump it was brewing. Most wild ones hold one already. An empty one leaves an Awkward Clump, which a glass bottle turns into an Awkward Potion. An Overfull one bursts when it is killed and leaves nothing.']]),
beast('ingestor', 'The Ingestor', 'Living Breath Fens, now and then the Chorus Grove, near the Roost of a dragon some days old, or wherever you grow one', ['A Brewer grown huge. It no longer brews. Give it one thing to grow, and it makes one more each day, up to eight.', 'Take them with an empty hand. Crouch to empty it.'], [
 ['Health','30 hearts'],
 ['It will grow','Phantom Membrane, Coral Dust, Chorus Fruit, Stabilised Chorus Fruit, Void Tears, Shelf Crystal, Moth Dust, Wyrm Scale, Breath Gel, Tendril Pods, Driftberries or Vaulter Husks'],
 ['Drops','What it was growing, and 2 to 4 Breath Gel']]),
beast('shardmole', 'Shardmole', 'The Crystal Shelf', ['A low digger with the Shelf growing out of its back. Walk up without crouching and it buries itself until only the crystals show.', 'Buried, it takes a quarter of the damage. Leave it six quiet seconds and up it comes.'], [
 ['Health','5 hearts'],
 ['Finds ore','Feed it an Amethyst Shard, in any dimension. It walks to the nearest buried ore within about ten blocks, points at the ground like a hunting dog, digs in, and throws up bits of that ore. Dig straight down there.'],
 ['Another shard','Finds another ore. With none below, it shakes itself and you keep the shard.'],
 ['Breed','On Duskcaps'],
 ['Drops','A Small Shelf Crystal Bud, about one time in three']]),
beast('puffwisp', 'Puffwisp', 'Over the Wastes, the Shelf and the Void Kelp, and in the sky biomes', ['A gas sac with a glowing heart. Everything near it floats. Hold it on a lead and you fall as slowly as it does.', 'In the sky they drift in groups of six to ten, most of them round a giant or two. Land on a giant, or glide into it, and it throws you back up with your wings still open. Crouch to pass through.'], [
 ['Health','2 hearts, or 20 for a giant'],
 ['Breed','On Breath Gel'],
 ['Drops','1 or 2 Breath Gel, and far more from a giant']]),

// ---- Of the groves and pools ----
beast('chorus-crawler', 'Chorus Crawler', 'Chorus Groves, in nests and hives', ['The grove’s keeper, a jointed centipede in popped-chorus husk that twines up stalks. It works chorus as bees work flowers and never attacks.', 'Hurt one and those near it swell for a second, then puff. Whoever is close finds themselves up to six blocks away, unhurt.'], [
 ['Health','3 hearts'],
 ['A hive on a farm','The Crawlers of a crafted hive also cut Sugar Cane and Bamboo within 8 blocks, and carry it to a Chest or Barrel that touches the hive.'],
 ['Use','Only a crafted hive’s Crawlers change chorus: they seed a plain plant stable or unstable, then charge its buds, for fruit eaten in half the time with no wait before the next. A swollen, glowing one drops the fruit it carries.'],
 ['A Vaulter Husk','Use one on a crafted hive. A Crawler comes out, chews it up in front of you and goes back to work: its next block turns, or its next bud charges, in a tenth of the time.'],
 ['Their nest','A wild one makes up for a lost Crawler in about a day, until you break it. Silk Touch takes it with whoever is home.'],
 ['Breed','A Chorus Flower each makes a nymph'],
 ['Drops','1 or 2 Chorus Litter']]),
beast('breath-grazer', 'Breath Grazer', 'Living domains, in herds', ['It drifts with its mouth open, straining the dragon’s breath out of the air, and swoops low over Breathblooms to feed.', 'Hit an orb and it pops for Breath Gel. With two gone it flees. They grow back while it feeds.', 'Strike one and its herd packs up. They bunch together, swell and suck you in. When the dust starts to stir toward them, step aside or put a block between you, or hit one so that it chokes. One that you have fed never turns on you.'], [
 ['Health','8 hearts'],
 ['Coral','Domain Coral grows faster near a herd.'],
 ['Colours','Violet, pale lavender at the Margin, and rose-gold near the Roost'],
 ['Breed','On a Breathbloom. Hold one on a lead for a farm.'],
 ['Drops','1 or 2 Grazer Flank. Bone Meal one time in four.']]),
beast('chorus-moth', 'Chorus Moth', 'The Chorus Grove and Lantern Hollows', ['Pale and fuzzy, with a chorus-flower eye on each wing. It flutters low and settles on End Rods and chorus flowers.', 'A flower it rests on sometimes grows a step. Feed one eight Stabilised Chorus Fruit by hand and it hangs itself on a wall and turns into an Elytra. It follows the fruit in your hand, so you can lead it to a wall.'], [
 ['Health','1½ hearts'],
 ['It leads','Moths come to a light in your hand. When three circle you they lead: to a Lantern Hollow’s hidden niche, then to the nearest kind of cave you have not stood in.'],
 ['In a field','By night it settles on growing crops, berry bushes and Nether Wart, and most it rests on grow a step.'],
 ['Hunted by','The First, who can only catch it while it rests'],
 ['Breed','On Driftberries'],
 ['Drops','Up to 1 Moth Dust, which works like bone meal and grows chorus flowers too']]),
beast('vaulter', 'The Vaulter', 'The outer Chorus Groves, in herds of two to four', ['A fat, shy inchworm. It backs away from a stare, so come from the side, or wear a Carved Pumpkin, and feed it Driftberries.', 'Ride it with an empty hand. Hold jump and its spine lights from tail to head. Let go and it leaps, then glides you down unhurt.'], [
 ['Health','15 hearts'],
 ['Full leap','Five jumps high and about 20 blocks across'],
 ['Chain it','Land with jump held and the next charge starts half full.'],
 ['Strike a wild one','It draws into its arch, lights up from tail to head, and butts you away once, then runs. With a calf near, it stays and butts again. Step aside when every nub is lit and it lies flat for a moment.'],
 ['Stay','Crouch and use it. Two breed on Driftberries.'],
 ['Drops','1 to 3 Vaulter Husks']]),
beast('tear-frog', 'Tear Frog', 'The rims of tear pools, in twos and threes', ['Dark glass with the void inside, and a sac that glows. It eats small Tear Cubes and small Void Drifters, and leaves a Void Froglight in its own colour.', 'It eats Endermites and Crawler hatchlings too, so one by a Rift Gate keeps the mites down.'], [
 ['Colours','Violet in the Chorus Grove, teal in the Kelp Forest, pale everywhere else'],
 ['Away from the End','It eats Silverfish, which leave a little experience, and the smallest Magma Cubes, which leave a Void Froglight.'],
 ['Breed','On Chorus Fruit or Tendril Pods. Bred, named and leashed frogs stay.']]),
beast('tear-cube', 'Tear Cube', 'Tear pools of the Wastes and the Kelp Forest', ['Void tears that hold together and hop. They look for each other and join, whatever their sizes. A big one drinks the pool it stands in, and gives it back when it bursts.', 'Cut one and it splits. Its shove can push you sideways through open air.'], [
 ['Left alone','It hops over to look at a noise, and runs out into a puddle to sleep, so you can sneak past. A small one rides on a big one’s back. When a dragon flies over it lies flat.'],
 ['A tiny one','Leaves you alone until you strike it, and fits in a glass bottle: a Bottle of Void Tears.'],
 ['An empty bucket','Draws out what it drank.'],
 ['Eaten by','Tear Frogs, who leave a froglight']]),
beast('void-drifter', 'Void Drifter', 'The tear seas', ['A great glass-bodied fish that swims the void and carries two: two players, or you and an animal you are leading. It needs no saddle.', 'Hold jump for a leap from the sea up over the islands. Then it glides: look down to dive, sprint to fold its fins and plunge, and look up to turn that speed into a swoop. It swims in water too, and its riders keep their breath. On land it only creeps.'], [
 ['Health','6 hearts'],
 ['Strike one of a pod','The rest make off, but a large one near you turns, rears up out of the tears and slams down. Be more than five blocks from its side by then. One on its own only flees, and so does any you ever rode or fed.'],
 ['Feed it','Driftberries or Tendril Pods, for up to three pips. A leap with a pip goes about 25 blocks higher.'],
 ['Chorus Saddle','Makes it quicker, and closer in its turns and braking.'],
 ['Small ones','Fit in a bucket. Frogs eat them unless they are named or leashed.'],
 ['Drops','1 or 2 Drifter Fillets. Bone Meal one time in four.']]),

// ---- Of the dragons ----
beast('cluster-dragon', 'Eyrie Sovereign', 'The Eyrie at the middle of every living domain', ['One to an Eyrie, crowned with horns, with spiked shoulders and a tail like a mace. It rounds its towers, mends from any End Crystal still standing, and drops to its perch to breathe.', 'Its heart brightens before a charge, so get off its line. Break the crystals, chain it down, and fight it on the ground.'], [
 ['Health','See the dragon chapter: it grows with its cluster'],
 ['A visitor','While it is calm it wakes, watches you, and lies down again if you do no harm. Come right up and it stands over you and growls. Sneak and it notices you later.'],
 ['Ages','Young adults wear a paler hide. An old one is darker, scarred, a little larger and slower, with longer, heavier breath.'],
 ['Its death','Opens the way to the sky, and ends the domain until it is woken again.']]),
beast('wild-dragon', 'Ragwing', 'A nest of its own, out past a cluster’s domain', ['Hatched outside the Eyries and bound to none. Lean and weathered, with a ram’s horns, a mane of quills and wings torn to rags.', 'It scans the ground as it flies and is never still on its nest. It has no heart plates, so it spits instead of mending.'], [
 ['Size','A little over half the Eyrie Sovereign'],
 ['Killed','Another takes the nest about seven days later, unless you break the Brood Heart that lies in it.'],
 ['Ages','An old one goes dark and scarred. Only an old Ragwing raises young, one or two, on islets at the rim of its domain.'],
 ['Nest','A rim of chorus boughs and bones, with its loot from the cities heaped inside.'],
 ['Shed scales','While it is home and you are near, a Dragon Scale falls at its nest now and then.'],
 ['Feed its nest','Lay six Grazer Flank or raw fish on the Brood Heart while it lives, and in about a day there is an Eyas.'],
 ['Drops','Dragon Scales, but no Dragon Heart']]),
beast('young-dragon', 'Eyas', 'Islets at the rim of an old Ragwing’s domain, or a nest whose Brood Heart you fed', ['A quarter of an Eyrie Sovereign’s size and all in down, with big eyes and stubs for wings. It keeps a small domain of its own, flees from players and never fights.', 'Hurt it, and its parent comes for you.'], [
 ['Health','12 hearts'],
 ['Left alone','It pounces at small creatures in play and hurts none. Come near and it freezes and stares before it bolts. Once fed, it comes down beside you.'],
 ['If its parent dies','It turns to where the old one fell and calls, then leaves for good.'],
 ['Feed it','Crouch with a Grazer Flank or any raw fish and feed it on its perch. At most once a day it sheds a Wing Membrane.'],
 ['Drops','A Dragon Scale, up to 2 Bones, and sometimes a Wing Membrane']]),
beast('sky-dragon', 'Veilwing', 'Every sky biome', ['A grown dragon of the open sky, storm-blue and slender, with long wings, a second small pair behind them and a tail that ends in streamers. It circles crags, Halos and islets, comes down to perch, and flies over to look you over.', 'Leave it alone and it does the same. Hurt it and it hunts you, spitting breath and diving, until it calms or you drop out of the sky.'], [
 ['Health','60 hearts'],
 ['Dive','4 hearts'],
 ['Shoot it','While it draws breath, rears up or climbs back. At other times it rolls out of an arrow’s way now and then.'],
 ['Over an empty Eyrie','For a few days after you slay the dragon there, a Veilwing circles over the empty perch and calls. It leaves you alone if you leave it alone.'],
 ['Its nest','One for each stretch of sky, on an island, with a Brood Heart in it. Kill the owner, or both of a pair, and another comes in about 20 days. Break the heart and none does.'],
 ['Prey','Skyrays, Moonfish and Skylances. It stoops on a school for one pass, and what it catches it carries off in its jaws and eats on the wing.'],
 ['On its perch','It raises its head at whoever comes near and growls. Sneak and you get closer before it sees you. Come right up and it throws its wings up over you: back off within two and a half seconds and it lets you be, or it takes off.'],
 ['Stand still','While it circles you, on level ground, and it lands beside you, lowers its head and sniffs. Run and it is off.'],
 ['The peaceful way','One that leaves its perch sometimes leaves a Dragon Scale there. The nest on the Elder Perch is a favourite.'],
 ['Its young','Lay six Grazer Flank or raw fish on its Brood Heart while it lives, and in about a day it has an Eyas, in pale blue down.'],
 ['Drops','2 to 4 Bones, 1 or 2 Dragon Scales, and a Wing Membrane a quarter of the time.']]),
beast('wyrm', 'Wyrm', 'Living domains and the sky biomes', ['Wingless dragon-kin with soft horns, cheek frills and a breath pouch in its throat. In a domain it curls up in small hollows; in the sky it flies in skeins.', 'It is peaceful. Strike it and it rears up for a second, then fights. In the sky two of its kin may come to its help.'], [
 ['Health','12 hearts'],
 ['By its nest','A Veilwing that comes too close is mobbed: up to four Wyrms fly at it in turn, hissing, until it gives up and goes.'],
 ['Left alone','It sleeps curled up, best beside another. A far noise makes it lift its head; walk up and it flies. Two that meet in the air spiral up round each other, and some play at chasing skyfish, which always get away.'],
 ['Shedding','Well fed, it sheds Wyrm Scales: one makes a Phantom Membrane, four make leather. One you raised from an egg sheds twice as often, and at once for Breath Gel.'],
 ['One you tend','It comes down and circles you when you have been gone a while.'],
 ['Breed','Feed two you raised from eggs any raw fish, and they lay an egg by their home.'],
 ['Drops','1 or 2 Wyrm Scales and up to 2 Bones']]),
beast('elder-wyrm', 'Elder Wyrm', 'Old living domains, the High Roost and the Wyrm Cradle', ['Longer and paler than a Wyrm, with branching antlers, a mane, a beard and a sail along its back. The scales across its shoulders have grown into a saddle. It is the only one you can ride.', 'Climb on with an empty hand. Up in the breath, feed it Coral Dust from its back a few times to tame it. You steer it bare-handed: forward flies where you look, jump climbs. A Breathbloom on a Stick only gives it a short burst of speed.'], [
 ['Health','50 hearts'],
 ['Strike a wild one in the air','It comes over, draws one long breath and throws you about ten blocks back, and your arrows with you. In the sky the Wyrms at its side turn on you too. It stops turning just before, so get out of its line, or behind something.'],
 ['Its nest','In a large chorus tree of an old domain, or on the Elder Perch. There is one Elder Wyrm to each. Once it is killed or tamed, the Brood Heart brings another in about 20 days.'],
 ['Where it flies','In breath, or anywhere up in the sky biomes. Elsewhere it settles and slithers.'],
 ['Rest','Crouch and use it. Neither of you takes fall damage.'],
 ['Its young','Lay six Grazer Flank or raw fish on the Brood Heart of a living one, and in about a day there is a Wyrm Egg.'],
 ['Drops','3 to 5 Wyrm Scales and 1 to 3 Bones']]),
beast('wyrm-shadow', 'Wyrm Shadow', 'Near Wyrms, in the dark', ['The End’s weaker Phantom. Shadows gather where Wyrms fly, never because you have not slept, and one at a time they fold and swoop.'], [
 ['Bottle it','Hold up a Glass Bottle as it swoops and it goes in, as a Potion of Invisibility.'],
 ['Where it leads','With nobody to hunt it circles the Wyrm that cast it, and shows you the way there.'],
 ['On your side','The shadows of a Wyrm you have tended leave people alone and go for monsters that hunt you.'],
 ['Keep them off','A tamed cat, as with Phantoms'],
 ['Drops','Up to 1 Phantom Membrane']]),

// ---- Of the sky ----
beast('rasp', 'The Rasp', 'The Moult, up in the sky', ['A flat gliding lizard that clings to any face of rock or skin, runs round the corners and leaps from needle to needle on a fan of ribs. Where a Veilwing rests, one or two come down on its back and scrape the loose skin off.', 'Walk up to one and it leaps away. Sneak, or hold out Dragon Slough, and it lets you come. Feed it one and it is yours: it rides on your back and mends the Elytra you wear, even in the air.'], [
 ['Health','4 hearts'],
 ['Its work','A Veilwing they have finished with always leaves a Dragon Scale beside its skin.'],
 ['Mending','120 points of an Elytra for each Dragon Slough, up to four ahead. With it on your back, use Slough in the open air to feed it.'],
 ['Company','Two on one rock face show off push-up for push-up, and then play tag. Now and then two doze side by side, or one rides a while on a passing Skyray’s back.'],
 ['Let off','It stays near, scrapes tarnished copper clean unless it is waxed, and now and then takes a scute off an Armadillo.'],
 ['On your back','It comes along wherever you go. Crouch and look straight up to let it off, and use it with an empty hand to take it back.'],
 ['Breed','On Vaulter Husks. The young one knows who raised it, and climbs on them once it is grown.'],
 ['Drops','A Dragon Slough half the time. Bone Meal one time in four.']]),
beast('skyray', 'Skyray', 'The open sky, in packs of a dozen or more', ['Small rays with starlit backs. A pack flies one behind the other in a wide V and turns as one.', 'Glide with three or more close by and they give you Slipstream: it drives you on the way you look, no rockets needed. They have their own way to go and won’t follow you. Dragons and Wyrms scatter them.'], [
 ['Slipstream','Lasts about eight seconds after you leave them'],
 ['At play','When a Lith drifts by, a pack comes and plays before its bow like dolphins. Best seen from its deck.'],
 ['On a lead','It swims beside you. Let three go in one place, in any dimension, and they school there: a push for whoever glides by. While led they carry nobody.'],
 ['Breed','On Moth Dust. The young one stays where it was fed.'],
 ['Drops','1 Raw Skyfin. A Phantom Membrane about one time in three, which mends an Elytra. Bone Meal one in four.']]),
beast('moonfish', 'Moonfish', 'The sky biomes, thickest at the Halos', ['Living bubbles that hang in schools. Glide in among three or more and they give you Buoyancy, which lifts you.', 'They pop when they die.'], [
 ['Buoyancy','Lasts about eight seconds after you leave them'],
 ['With a dragon behind them','A school makes for a giant Puffwisp and hides among its tendrils. The dragon pulls out with an empty snap.'],
 ['On a lead','It swims beside you. Let three go in one place, in any dimension, and they school there: a lift for whoever glides by. While led they carry nobody.'],
 ['Breed','On Moth Dust. The young one stays where it was fed.'],
 ['Drops','A Phantom Membrane about one time in three, which mends an Elytra. Bone Meal one in four.']]),
beast('skylance', 'Skylance', 'High in the sky biomes, round the High Roosts and Wyrm Cradles', ['Long silver fish with a tall sail and a long bill. A school flies in ranks, every bill pointing the same way.', 'Glide up among three or more and the climb costs you no speed. They scatter from dragons and Wyrms.'], [
 ['Health','3 hearts'],
 ['Strike a school','Three or more wheel round you, and one after another each stops, sets its bill on you and comes in a straight line. Step aside with a wall behind you and it sticks there by the bill. A shield bounces it. Then they scatter.'],
 ['Climbs','They swim loops that rise from an islet to a Skyray flyway. Join one there and you reach the flyway with no rockets.'],
 ['On a lead','It swims beside you. Let three go in one place, in any dimension, and they school there: a drive upward for whoever glides by. While led they carry nobody.'],
 ['Breed','On Moth Dust. The young one stays where it was fed.'],
 ['Drops','1 Raw Skyfin. A Phantom Membrane about one time in three, which mends an Elytra. Bone Meal one in four.']]),
beast('gloamfish', 'Gloamfish', 'The deep void, low over the tear sea', ['Small dark fish that carry their own light. With three or more close by, you fall slowly.', 'Their schools drift along the undertows. An undertow catches anyone who falls into it, Elytra or not, and carries them round over a shoal. Sneak there and it lets you down.'], [
 ['Health','3 hearts'],
 ['Jumping','A jump on the shoal is left alone.'],
 ['On a lead','It swims beside you and stays where you let it go. Three under a bridge in the deep void slow whoever falls off.'],
 ['Breed','On Moth Dust. The young one stays where it was fed.'],
 ['Drops','1 Raw Voidfish. A Glow Ink Sac about one time in three, Bone Meal one in four.']]),
beast('knucklebone', 'Knucklebone', 'The Bone Shoals', ['A small dark crab with gold eyes that wears a loose bone of the fallen dragon. Walk up to it and it shuts itself in, and you see a bone like any other. Sneak, and it looks out again.', 'Hold out a Bone Block or a Skeleton Skull and it comes to you. Give it one and it moves house, and leaves behind what it had hoarded in the old one.'], [
 ['Health','7 hearts. Shut in, it takes only about a seventh of a blow.'],
 ['Its hoard','Dragon Marrow six times in ten, and two or three more things: bones, Hoard Crystal, an Ender Pearl, Bone Plumes, gold nuggets, amethyst, or an Architectural Fragment. It needs a day to hoard again.'],
 ['Away from the End','It hoards what the place has: shells and prismarine by the sea, quartz and gold in the Nether, nuggets, arrows and lapis in the rest of the Overworld.'],
 ['Pinch','1½ hearts'],
 ['Hurt one','And every other within 14 blocks gets up, knocks on its house and comes for you.'],
 ['Company','Two that meet raise their claws, and may walk out of their houses and into each other’s. When the breath runs through the marrow they knock on theirs, one after another. Crouch and keep still, and one comes to look at you and waves.'],
 ['Afraid of','A dragon overhead or a Seam Crawler close by. It shuts itself in, and the Crawler drums on the bone, listens, and gives up.'],
 ['Breed','On any raw fish. One shut in its house looks out for it.'],
 ['Drops','1 Raw Knucklebone Claw, up to 2 Bones, and its house if that was a Bone Block or a Skeleton Skull']]),
// ---- Of the Hanging Waters: the water sisters of the sky's four ----
beast('tideray', 'Tideray', 'The Hanging Waters, low over the reefs', ['Cousin to the Skyray: one kind took to the air, the other to the water. It is a flat, dark disc, and a ripple running round its edge drives it on.', 'A few trail one another over the reefs, then lie down on the rock. Come close and one shakes off its silt and swims away. Crouch and it stays.'], [
 ['Health','4 hearts'],
 ['Strike one','Its tail comes up over its back and lashes forward, once, with a little Poison. Back off, or get behind it.'],
 ['A tow','Swim in its wake and you get Dolphin’s Grace, and it swims faster for you.'],
 ['In a bucket','A Water Bucket catches it, and it tows you in any water you let it go in. Dolphins race it.'],
 ['Breed','On Moth Dust. A young one kept in a bucket stays young.'],
 ['Drops','1 Raw Voidfish. A Prismarine Shard about one time in three, Bone Meal one in four.']]),
beast('bellfish', 'Bellfish', 'The Hanging Waters', ['Cousin to the Moonfish. Its skin has gone dark but for a clear brow, and the brow is full of air round a gold heart.', 'Run short of breath near one and it comes to you and gives you all it has. Then its brow hangs slack, until it has been up to the surface to gulp it full again.'], [
 ['Health','3 hearts'],
 ['Has it air to give?','If you can see its gold heart high in a round brow, it has.'],
 ['In danger','It hides among a Deepwisp’s threads, which don’t sting it.'],
 ['In a bucket','A Water Bucket catches it. Let it go by an Ocean Monument and it brings you air there.'],
 ['Breed','On Moth Dust. A young one kept in a bucket stays young.'],
 ['Drops','1 Raw Voidfish. Bone Meal one time in four.']]),
beast('deepwisp', 'Deepwisp', 'The Hanging Waters', ['Cousin to the Puffwisp, with no gas to float on. It clenches its bell to rise, and sinks between strokes.', 'Swim over the bell and it throws you up, out of the water if the surface is near. Crouch and it lets you be. Don’t swim under it: its long threads sting and slow you.'], [
 ['Health','5 hearts'],
 ['In a bucket','A Water Bucket catches a small one, but the big ones don’t fit. In a pool it throws you up and out. In a moat its threads sting whatever wades in.'],
 ['Breed','On Moth Dust. A young one kept in a bucket stays young.'],
 ['Drops','1 or 2 Breath Gel']]),
beast('reedlance', 'Reedlance', 'The Hanging Waters, in stands of Void Tendrils', ['Cousin to the Skylance. There is no room to race down here, so it waits instead, upright and nose down, with leafy fins that pass for more tendrils.', 'When a small fish comes by it draws back into an S and strikes. It leaves you alone unless you strike it, and slips away if you come close without crouching.'], [
 ['Health','6 hearts'],
 ['Strike one','It draws into the same S and bites you, once. Leave its line, or the water.'],
 ['In a bucket','A Water Bucket catches it. One you keep leaves the wild fish it strikes for you, so it feeds you where fish come by themselves, such as a river mouth. It leaves your own bucketed fish alone.'],
 ['Breed','On Moth Dust. A young one kept in a bucket stays young.'],
 ['Drops','1 or 2 Raw Voidfish. Bone Meal one time in four.']]),

// ---- Of the caves, the dungeon and the cities ----
beast('seam-crawler', 'Seam Crawler', 'End caves, dim Duskcaps and the deep layer', ['The stalker, gaunt on high needle legs, with violet slits for eyes. It creeps up on you and holds still while you look at it, but only for about three seconds, and never within three blocks.', 'Its crouch lasts under a second, then it pounces at the spot where you stood. Step aside and it lies sprawled for just over a second, open to a hit. If it lands, you are slowed and it runs back into the dark.'], [
 ['Health','8 hearts'],['Bite','1.5 hearts'],['Light','Unless a Trial Core called it, it never steps into light of 10 or more. One torch or Void Froglight makes a cave safe.'],['Nest','Crawler Sacs on dark cave walls hatch a small one now and then while a player is near. Shear a full one for 2 to 4 String, over a campfire if you want its eggs to stay quiet.'],['Its web','While it lies sprawled after a miss, Shears take a Cobweb off it. It takes about five minutes to spin more.'],['Drops','0 to 2 String. Tear Frogs eat the hatchlings.']]),
beast('chime-crawler', 'Chime Crawler', 'Crystal Hollows, round a Chime Nest', ['The brood, heavy and slow, with amethyst grown through its back. They hunt as a pack: hurt one and every one within 12 blocks turns on you, and two bite while the rest circle.', 'Now and then one rings its crystals for a second and a half: it glints, and the ground round it shivers harder and harder. The others give it room. When the note breaks it hurts everything within 4 blocks, and more with others close by. Get clear, or hit it hard enough to kill the note, and the pack scatters.'], [
 ['Health','10 hearts, with a little armour'],['Bite','1.5 hearts'],['Burst','2 hearts, plus half a heart for each other Chime Crawler near, up to three'],['Quiet them','Right-click an Amethyst Block and every one within 8 blocks freezes for 3 seconds. That block then rests for 10. The Choir Tree’s song puts them to sleep for a minute. A hit wakes only the one you strike.'],['Tune it','Give one an Amethyst Shard while it is frozen and it is yours. It hunts nobody, bears the light, takes a lead and comes to amethyst you ring within 32 blocks. When it sees a monster it rings, and every monster it sees glows.'],['Use','Climbing an Amethyst Block, it grows buds there, so a dark pen of amethyst is a slow amethyst farm, in any dimension. Name one to keep it. Two Amethyst Shards make a nest lay.'],['Drops','0 to 2 String, and an Amethyst Shard half the time']]),
beast('chainbound-crawler', 'Chainbound Crawler', 'The Keeper’s dungeon, from a Bound Cocoon', ['A Seam Crawler yoked by the Keeper’s builders: low and plated, with one green Eye and a trailing chain. It does not fear light.', 'Arrows from the front glance off, except while it rears to lash. The lash hauls you in and slows you.'], [
 ['Health','10 hearts'],
 ['Bound Cocoon','Hangs from the dungeon’s ceiling, stirs for two seconds with a player within 16 blocks, then drops one. It keeps at most 4, and rests between them. Break it to stop them.'],
 ['Drops','0 to 2 String, and a Chain one time in five']]),
beast('shellward', 'Shellward', 'The Keeper’s hall', ['A Shellless Shulker housed in a chained stone box. Shut, it is hard to hurt, and up close it shoves. Turn your back on a sleeping one and the lid creeps up to look at you.', 'It opens to charge a small Glare. Step behind a pillar, then strike while the lid is still up.'], [
 ['Health','12 hearts'],
 ['Left alone','Asleep it knocks about in its box and turns over, and it stirs at a noise. Awake, it greets its Keeper.'],
 ['Elsewhere','Some vaults in End Cities have one standing by.'],
 ['Guests','A Shellless that got out of a broken Keeper squeezes in with it. Break the box and it comes out again.'],
 ['Drops','1 to 3 End Stone Bricks, up to 2 Chains, and rarely a Shulker Shell']]),
beast('threshold-keeper', 'Threshold Keeper', 'A dungeon far out in the Wastes', ['End stone and chains, with one Eye for a head. It hauls you in, slams the floor, sweeps, and lights a Glare you have to break the line of.', 'After its sweep the Eye lies bare for a moment. That is when it can really be hurt.'], [
 ['Slam','It lifts its fists for a second and drags the dust in toward its feet. Be five blocks away when they come down.'],
 ['Glare','Put a pillar between you before it fires.'],
 ['Who moves it','Four Shellless Shulkers. One gets out at each new phase, and that arm hangs slack for a moment.'],
 ['Helpers','Hurt the Keeper and every Chainbound Crawler near it attacks. When it dies the Shellwards break.'],
 ['Drops','2 to 6 Chains and 4 to 10 End Stone']]),
beast('shellless-shulker', 'Shellless Shulker', 'Decaying Cities and the Crystal Shelf', ['When a domain dies its shulkers shed their shells. What gets out walks, runs, leaps and bites.', 'It has no bullet and no armour.'], [
 ['Health','6 hearts'],
 ['The shell','It mostly breaks up. One in four is left whole.'],
 ['A new shell','Use a Shulker Shell on one. It lies flat, pulls the shell on, and is a Shulker again, there to stay.'],
 ['Drops','Rarely a Shulker Shell']]),
beast('custodian', 'The Custodian', 'The tallest tower of a living Domain City', ['One of the First, set rigid by the space it stands in, still guarding the top vault. Left in peace it goes its rounds, mends the walls and looks out of the window.', 'While the player it hunts is watching, it is slow and its plates stay shut. Look away and it blinks to you and stands open. That is the moment to hit it.'], [
 ['Health','40 hearts'],
 ['Meet its eye','While it has nothing against you, it stops after about two seconds and holds your look. After seven it has seen enough of you.'],
 ['Pinning or Pinstone','Stops the blink, and its plates never open.'],
 ['Left alone','In the rare case that it meets a Peeled, it salutes.'],
 ['Its death','Opens the top vault.'],
 ['When the domain dies','It comes loose, and walks out as a Peeled.']]),
beast('stilled', 'The Stilled', 'The rooms of the End Cities', ['An Enderman the dragons held still for so long that it can’t blink. It is chained in their cities to keep the walls: it lifts a block of purpur, carries it over, sets it and rests. When it sees an Enderman blink it tries to do the same. Sparks gather, and it stays where it is.', 'It leaves you alone until you strike it. Then it fights, and so does every other within 16 blocks. When its fists go up, grit sifts off them; be elsewhere when they come down.'], [
 ['Health','15 hearts'],
 ['Its work','About half a minute after you break city blocks near one, it starts putting them back, one at a time.'],
 ['Set free','Its dragon’s death drops its irons, one piece after another. Then you can lead it, and where you let it go it makes crumbled purpur whole and rebuilds what a Creeper or a Ghast blows up nearby.'],
 ['Company','In irons it ducks when a dragon goes over. It greets a Wick or a Yoked it passes.'],
 ['Drops','Up to 3 Purpur Blocks, and a Chain half the time if it was still chained']]),
beast('wick', 'The Wick', 'The rooms of the End Cities', ['A small, gentle kin of the Endermen, hollowed out to hold a light and caged as a lamp.', 'Use it to open the cage. It walks about three blocks ahead of you and lights the way, and at a long drop it stops and holds an arm across your path. Crouch and it lets you by.'], [
 ['Health','10 hearts'],
 ['As a lamp','Use it again and it sits down where it is.'],
 ['Left behind','It blinks to your side.'],
 ['In danger','It folds up over its lamp near a hunting monster, and the light dims. It never fights.'],
 ['Company','Caged, it ducks when a dragon goes over. Free, it is glad when you come home after a couple of minutes away.'],
 ['Light','Dim in its cage (7), as bright as a torch once it is free (14)'],
 ['Drops','An End Rod']]),
beast('yoked', 'The Yoked', 'Level ground at the foot of an End City', ['Kin of the Endermen, as big as a wagon, that hauled purpur up from below until it went down on all fours and stayed there. A yoke of its own bone has grown over its neck, with a basket on either end.', 'Use a pickaxe on it three times and its irons break. The purpur slides off its back, it lows, and from then on it follows you at a trot and carries your things.'], [
 ['Health','30 hearts, and it mends by itself'],
 ['Load it','Use it with something in your hand. It holds 27 stacks, and picks up more of what it already carries.'],
 ['Take it back','Crouch and use it with an empty hand: a stack at a time.'],
 ['Unload it','Use it with an empty hand and it kneels. Beside chests, barrels or shulker boxes it puts everything away. Use it again and it gets up.'],
 ['Company','In irons it ducks when a dragon goes over. Free, it is glad when you come home after a couple of minutes away.'],
 ['Struck','It never fights. It draws itself in under its load, and little gets through.'],
 ['Left behind','It blinks to your side.'],
 ['When the domain dies','Its irons fall by themselves, and it follows the first to use it.'],
 ['Drops','2 to 5 Bones, and everything it carries']]),
{ch:'bestiary', title:'Changed by the sky', html:`
<h2>Changed by the sky</h2>${show('variants-sky')}
<p>Three creatures of the islands got up into the sky somehow, stayed, and are no longer quite what they were.</p>
${tb(['',''],[
['Gale Scutter','Its plates spread like sails. Frightened, it rolls up and the wind carries it and its neighbours over to another island. Sneak, or hold a Chorus Fruit, and it stays. Out of a Pith Slingshot it flies straight, and farther than other cargo. Starward Shoals, Halos, the Moult.'],
['Storm Shardmole','Its rods of Stormglass draw the lightning, at home in a thunderstorm too, and it does the mole no harm. For two minutes it holds the charge, and whoever hits it gets it. An Amethyst Shard makes it shed its rods. They grow back in a day. Starward Shoals and High Roosts.'],
['Eggshell Knucklebone','It lives in half a Wyrm Egg, so the Wyrms take it for one of theirs. Strike it and they come for you. Give it a Bone Block or a Skeleton Skull and it moves house, and leaves you the egg and its hoard. Wyrm Cradles.']], 'facts')}`},
{ch:'bestiary', title:'Changed by the deep', html:`
<h2>Changed by the deep</h2>${show('variants-deep')}
<p>In the Hushed Shoals the sculk has grown over whatever stood still too long.</p>
${tb(['',''],[
['Hushed Scutter','Blind, with very good ears. When a monster comes near it rolls up and rattles, and for 14 blocks round you are warned. A Sculk Sensor hears the rattle as well, so one led home makes an alarm for your base.'],
['Hushed Peeled','It has no eyes to meet, so stare all you like. The first noise you make turns its head and it comes to look. Make a second and it attacks. Sneak or stand still and it forgets, or throw something far away and it goes there. Led to a well the First still keep, it supercharges the well.']], 'facts')}`},
{ch:'bestiary', title:'Out of their depth', html:`
<h2>Out of their depth</h2>${show('swimming')}
<p>Eighteen creatures that were made for dry ground, in water. None of them sinks. The Crawlers pull two legs and two legs in turn, the First keep their chins up, and a Brewer bobs like the bottle it is. So a lake between you and home is no reason to leave a creature behind.</p>`},
]);
}
