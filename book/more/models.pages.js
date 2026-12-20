// Pages for the models area: habitat films of the mod's own GeckoLib models (scenes in models.scenes.js),
// and how the models, their states, the life layer, variants and sounds work. Facts as of Dec 20, 2026 (main, PR 320).
{
const {I, tb, st, film, pfig, fig, bars} = window.CK;
const MOBS = window.MOBS || {};
const NAMES = {'breath-grazer':'Breath Grazer','chainbound-crawler':'Chainbound Crawler','chorus-crawler':'Chorus Crawler','chorus-moth':'Chorus Moth','cluster-dragon':'Eyrie Dragon','custodian':'Custodian','elder-wyrm':'Elder Wyrm','end-brewer':'End Brewer','hollow':'Hollow','ingestor':'Ingestor','lith':'Lith','onlooker':'Onlooker','peeled':'Peeled','puffwisp':'Puffwisp','scutter':'Scutter','seam-crawler':'Seam Crawler','shardmole':'Shardmole','shellless-shulker':'Shellless Shulker','shellward':'Shellward','tear-cube':'Tear Cube','tear-frog':'Tear Frog','the-first':'The First','threshold-keeper':'Threshold Keeper','vaulter':'Vaulter','void-drifter':'Void Drifter','void-mote':'Void Mote','wild-dragon':'Wild Dragon','wyrm':'Wyrm','wyrm-shadow':'Wyrm Shadow'};
const ids = Object.keys(NAMES).filter(k => MOBS[k]);
const byCubes = ids.slice().sort((a,b) => MOBS[b].cubes - MOBS[a].cubes);
const half = Math.ceil(byCubes.length/2);
const cubeBars = list => bars(list.map(k => [NAMES[k], MOBS[k].cubes, `${MOBS[k].cubes} cubes · ${MOBS[k].anims.length} clips`]));

window.BOOK.add('models', [
{title:'Habitat films', html:`
<h2>The models where they live</h2>
<p>The pages before show each model on its own, one clip at a time. The films that follow put the same models back where they live and play their clips in the order the game plays them, beside the blocks and the players that set them off. Every creature in them is the mod’s own GeckoLib model, loaded from the same files as the viewer, posed with its own keyframes; only the dioramas round them are book blocks.</p>
<h3>How a film poses a creature</h3>
<p>Each creature in a film has a schedule: at 3 seconds play <i>croak</i>, at 4 <i>leap</i>, and so on. The film samples the clip at the film’s own clock, the same Catmull-Rom curve GeckoLib uses, and blends a new clip in over a third of a second, as the game blends its transitions over 3 to 8 ticks. Because the pose is worked out from the clock rather than run frame by frame, you can scrub the slider back and forth and the creature is always exactly where it would be.</p>
<p>The label over a creature names the clip it is playing right now, so you can match a step of the story to the animation that shows it. A one-shot clip (a <i>pop</i>, a <i>tongue</i>, a <i>death</i>) holds its last frame until the next one starts; a looping clip (a <i>drift</i>, a <i>walk</i>) keeps cycling.</p>
<h3>What is shortened</h3>
<p>Times in the captions are the game’s, from the config. The films squeeze them: a Grazer herd’s 6,000 ticks in the breath layer pass in a few seconds, and distances between a Hollow and its well are a few blocks, not 96. The order of things and what each creature does are as built.</p>
<p class="small">Twenty-three films: nineteen from the first pass, now matched to main as of Dec 20 (PR 320), and four new ones for the Onlooker, the Custodian, the Elder Wyrm and the three prey. The lineup at the end stands all twenty-nine models side by side, to scale.</p>`},

{title:'Breath Grazers, a day in the herd', html:`
${film('models_grazer','A Breath Grazer herd’s cycle: rest at the nest (<i>idle</i>, <i>idle peek</i>), rise to the breath layer (<i>drift</i>), <i>feed</i> and breathe out a new cloud, drift home, then a player pops two orbs into Breath Gel (<i>pop left</i>, <i>pop right</i>): the others are <i>startled</i> and the hit Grazer <i>flee</i>s. Press play, or drag the slider to any moment.')}`},
{title:'A Wyrm sheds a scale', html:`
${film('models_wyrm','A Wyrm hovering 10 to 24 blocks up (<i>hover</i>), drifting to breath and swimming when it hurries, then the <i>shed</i>: a Wyrm Scale rocks down like a leaf. A player on a spire within 2.5 blocks of its side sets off its harmless <i>burst</i> of breath, which pushes them away; it can burst again after 100 ticks.')}`},
{title:'Tear Frogs at the pools', html:`
${film('models_frog','Tear Frogs at a void-tear pool: <i>croak</i> with the sacs answering, <i>leap</i> from rim to rim, <i>swim</i> in the tears, and the <i>tongue</i> that takes a small Tear Cube and leaves a Void Froglight in the frog’s colour. Two cubes of a size that touch merge into the next size up.')}`},
{title:'A Seam Crawler in the caves', html:`
${film('models_seam','A Seam Crawler on a cave wall (<i>idle</i>, <i>spin</i>), moving in 16-tick bursts and 10-tick <i>freeze</i>s, then the drop on a player below (<i>leap</i>, <i>attack</i>, 3 damage). A torch goes down: light 10 or more and it runs for the dark.')}`},
{title:'Chorus Crawlers at work', html:`
${film('models_chorus','A Chorus Crawler leaves its nest, <i>climb</i>s a stalk, <i>tend</i>s a flower until its abdomen swells, <i>hop</i>s over a gap it can’t walk and goes home (<i>enter hive</i>). A nymph <i>hatch</i>es half size and pale.')}`},
{title:'An End Brewer brews', html:`
${film('models_brewer','A caged End Brewer in a Domain City ship: <i>feed</i> it one ingredient, watch <i>brewing</i> loop for 400 ticks (twice as fast in a living domain), and <i>take clump</i> three times. Then a feral one in a Decaying City walks away until a lead calms it (<i>demonstrate</i>).')}`},
{title:'An Ingestor grows a seed', html:`
${film('models_ingestor','An Ingestor near an old domain’s Roost: it <i>walk</i>s, takes a seed through its four lips (<i>feed</i>), <i>cultivate</i>s one more copy a day up to 8, <i>give</i>s them to an empty hand and can be <i>pour</i>ed out.')}`},

{title:'How a model is built', html:`
<h2>Bones, cubes and one sheet</h2>
<p>Every creature is a GeckoLib model: a tree of named <b>bones</b>, each a pivot that carries boxes (<b>cubes</b>) and child bones. A clip only ever turns, moves or scales bones; the cubes ride along. The Elder Wyrm’s body is sixteen segments with a knuckle each, so a wave can run down it, and its neck, whiskers and beard are bones of their own. The Chorus Moth gets by on 48 cubes.</p>
<p>Each model has one texture sheet. Things that glow (the First’s markings, a Grazer’s orbs, the Onlooker’s iris and nerve threads, the Custodian’s violet seam) are painted again on a <b>glowmask</b> drawn at full brightness over the body.</p>
<h3>One model, many looks</h3>
<ul>
<li><b>Hidden bones.</b> The Lith carries all eight crowns as bones named <code>var_grove</code>, <code>var_shelf</code> and so on, and shows only its lane’s. The First carries every role’s pieces (bowl, basket, lantern, tendrils) and shows only its own.</li>
<li><b>Other sheets.</b> A role, a Grazer coat, a frog’s colour or a dragon’s age is a second texture on the same bones.</li>
<li><b>Scaled bones.</b> The Young Dragon is the Wild Dragon’s model at a quarter of the Eyrie Dragon’s size, its head scaled by 1.4, its wings by 0.78 and its tail by 0.85.</li>
</ul>
<p class="small">The models are made by script (<code>scripts/models/</code>), like their clips, so a change to a creature is a change to its script and the files are rebuilt. The bars opposite count every model’s cubes and clips, read from the files this book loads.</p>`},
{title:'Every model by its cubes', html:`
<h3>The biggest half</h3>
${cubeBars(byCubes.slice(0, half))}
<h3>The smaller half</h3>
${cubeBars(byCubes.slice(half))}`},

{title:'A Lith ferries a rider', html:`
${film('models_lith','A Lith waiting docked (<i>dock</i>, 400 ticks), a rider stepping on, the crossing at 2 blocks a second with its seams breathing (<i>breathe</i> under <i>drift</i>), Void Drifters keeping under its shadow, then the far dock, a pickaxe, <i>hurt</i> and <i>crumble</i>.')}`},
{title:'Eight Lith crowns', html:`
${fig('models_liths','All eight Lith crowns on the one model, each lane’s Lith showing only its own <code>var_</code> bone, and what each drops when it crumbles. Drag to turn the ring; they all <i>drift</i>, a little out of step.','', 'tall')}`},
{title:'The Eyrie Dragon at its perch', html:`
${film('models_dragon','The Eyrie Dragon’s day without a fight: <i>soar</i>ing its holding pattern, banking, the perch cycle (<i>hover</i>, <i>land</i>, <i>perch idle</i>), a <i>shed scale</i>, then with no player near for 900 ticks it lies down and rests curled; a player comes within 96 blocks and it <i>wake</i>s <i>up</i>, <i>roar</i>s and takes off.')}`},
{title:'The Threshold Keeper wakes', html:`
${film('models_keeper','The Keeper in its hall in the End: <i>dormant</i> at its post, <i>emerge</i> as a player comes within 8 blocks, <i>walk</i>, <i>chain pull</i>, the telegraphed <i>sweep</i> and its 60 ticks <i>vulnerable</i>, the shed chains and double sweeps of its second phase, and its <i>death</i>.')}`},

{title:'States, idles and the life layer', html:`
<h2>Why no two creatures move alike</h2>
<h3>States, not clips</h3>
<p>The game never plays a clip at random. Each creature’s code picks a <b>state</b> (idle, flying, feeding, hurt) and the state picks the clip: a Chorus Moth that lands plays <i>land</i>, then <i>rest</i>, and a <i>dust puff</i> if it pollinated. The viewer’s bold buttons are those states. Transitions blend over 3 to 8 ticks.</p>
<h3>Idles take turns</h3>
<p>Standing still, a creature cuts time into slots of 200 ticks. In each slot it plays its main idle four times in ten, else one of its variations, and never the same variation twice running. The pick is worked out from the world clock and the creature’s own seed, so every player sees the same clip without the server sending anything, and a herd never changes together.</p>
<h3>Walks that keep their feet</h3>
<p>A walk or a swim plays at the speed the creature is really moving, and the clip only ever runs faster or slower, never jumps, so feet stay planted. The First keep their strides on the server’s rhythm.</p>
<h3>The life layer</h3>
<p>On top of every clip, the client adds small motions from a profile per creature (29 of them): heads that turn to look at you, split down a neck; chests that breathe faster after effort; eyes that blink, sometimes twice; tails, tendrils, filaments and antennae that trail the body through springs, so a turn or a stop ripples down them; fliers that lean into curves; ears that flick now and then. It runs only in the client and costs the server nothing.</p>
${tb(['Setting','Default','What it does'],[
['<code>animation.idleSlotTicks</code>','200','How long each idle pick lasts'],
['<code>animation.idleMainShare</code>','0.4','Chance a slot plays the main idle'],
['<code>animation.lifeLayer</code>','on','The life layer (client)'],
['<code>animation.lifeStrength</code>','1.0','0.5 calmer, 2 exaggerated']])}
<p class="small">The films in this book play the clips only; the life layer is code and is not drawn here.</p>`},

{title:'The First at their well', html:`
${film('models_first','A First village round its Void Well: the six roles on one model, each with its own pieces. They <i>idle</i> and <i>consider</i>, the Gatherer carries stray XP in its <i>stretch walk</i>, one <i>flicker</i>s, they answer an offering together (<i>offering</i>), turn to <i>listen</i> to a player within 5 blocks and stand mourning for 200 ticks over an Echo Shard (<i>mourn</i>).')}`},
{title:'Void Motes, bottled and set free', html:`
${film('models_mote','Void Motes round a well (<i>drift</i>), one caught in a bottle (<i>bottled</i>) and shaken to feel for the nearest well, another left alone to <i>fade</i>, and the bottled one let go by the well (<i>released</i>): the First turn to <i>listen</i>, receptive for 2,400 ticks.')}`},
{title:'A Hollow brought home', html:`
${film('models_hollow','A Hollow far from any well (<i>drift</i>, then <i>drift loose</i> as it fades), steadied by a released mote (<i>steady</i>), led to a well and made a First again (<i>restore</i>, and the First’s <i>phase in</i>). Another one that no one steadies plays <i>fade away</i> and leaves an Echo Shard.')}`},
{title:'A Peeled led to a well', html:`
${film('models_peeled','A Peeled alone in the Wastes: it half blinks (<i>stretch glimpse</i>), stares back when stared at (<i>provoked</i>), follows a lead unsteadily (<i>led</i>) and <i>step</i>s <i>in</i>to a village’s well. Two seconds later a full First <i>phase</i>s <i>in</i> beside it and the well runs over with First Liquid.')}`},
{title:'Variants: one creature, several looks', html:`
<h2>Colours, roles and ages</h2>
<p>Many creatures come in more than one look, and almost always the look says something about where it lives or what it is.</p>
${tb(['Creature','Looks','What decides it'],[
['Breath Grazer','violet, pale lavender, rose-gold','Where it spawns: lavender 15% and rose-gold 5% in the Grove, rose-gold 25% within 160 blocks of the perch, lavender 85% in the First Margin'],
['Tear Frog','violet, teal, pale','Its biome: violet in the Chorus Grove, teal in the Void Kelp Forest, pale elsewhere. Its froglights match'],
['The First','six roles','Its job at the well: Wellkeeper, Mender, Gatherer, Wayfinder, Mourner, Elder'],
['Lith','eight crowns','Its lane: bare, grove, shelf, pooled, kelp, carved, ruin, pocked'],
['Eyrie and Wild Dragon','young adult, adult, old','The domain’s age, in three steps of eight days: young adults paler and quicker, old ones darker, scarred, 8% larger and slower'],
['Young Dragon','its own palest hide','Only round an old wild nest'],
['Chorus Crawler','adult, nymph','A nymph hatches half size and pale']])}
<h3>With Entity Texture Features</h3>
<p>The mod ships an optional pack for ETF that gives every creature three more random looks: <b>pale</b> (bleached, the Shelf’s and the Wastes’ worn look), <b>deep</b> (darker, drawn a fifth of the way to the End’s dusk violet, for the Obsidian Wastes and the Kelp Forest) and <b>mottled</b> (soft blotches, so a herd isn’t stamped from one mould). Grazer coats and frog colours keep their hue; bosses keep one look. The glow follows the variant.</p>`},

{title:'A Shellless Shulker finds a Lith', html:`
${film('models_shellless','A shulker in a Decaying City sheds its cracked shell (<i>emerge</i>), <i>walk</i>s on its stubby feet, <i>leap</i>s and <i>bite</i>s, then makes for a passing Lith within 16 blocks and lodges in a pit on its back (<i>cling</i>), where it takes 40% of the damage and bites a block further.')}`},
{title:'A Wyrm Shadow and a cat', html:`
${film('models_shadow','A Wyrm’s shadow unfolds and lifts off (<i>spawn</i>), <i>glide</i>s and <i>circle</i>s, <i>swoop</i>s on a player and <i>bite</i>s, climbs away, then dives on a player with a tamed cat and <i>recoil</i>s: no shadow appears within 32 blocks of a tamed cat.')}`},
{title:'Riding a Void Drifter', html:`
${film('models_drifter','Void Drifters in the Kelp Forest’s tears (<i>drift</i>, <i>turn left</i>, <i>turn right</i>), one following a player’s Tendril Pods, the large one <i>ridden</i>, urged on with a Chorus on a Stick (<i>boost</i>), the charged <i>leap</i> out of the tears, the rider flung ashore while it is stranded, and two fed Drifters in love.')}`},

{title:'What they sound like', html:`
<h2>Every creature has a voice</h2>
<p>The mod’s 136 creature sounds are vanilla sounds, re-pitched and layered, so they sit in the game’s own soundscape. A few of the choices:</p>
${tb(['Creature','Sound','Made from'],[
['Breath Grazer','ambient · orb pop','Phantom · pufferfish blowing out, lower'],
['Wyrm · Elder Wyrm','ambient','The Ender Dragon’s, the Elder’s at 0.62 pitch'],
['Lith','drift','A grindstone at half pitch'],
['Void Mote','ambient','An amethyst chime, high'],
['Void Drifter','all','A dolphin’s; leap and splash lower'],
['The First','answer at the well','A sculk shrieker, low'],
['Peeled · Aberrant','ambient · scream','The Enderman’s at 0.7 and 0.6'],
['Scutter','curl','An armadillo rolling up, higher'],
['Shardmole','burrow · emerge','A sniffer digging · an amethyst cluster breaking'],
['Chorus Moth','ambient','A parrot’s wings, high'],
['Puffwisp','ambient · pop','A breeze idling · a pufferfish blowing up'],
['Chainbound Crawler','lash','A chain breaking'],
['Shellward','glare','A beacon choosing its power'],
['Onlooker','ambient · pay · draw','Amethyst resonance over a beacon’s hum · an XP pickup, high to pay in, low to draw out'],
['Custodian','ambient · open','The First’s voice at 0.55 · a vault’s shutter']])}
<p class="small">The End Brewer bubbles and breaks like glass; the Ingestor sounds like a whirlpool. Every sound has a subtitle.</p>`},

{title:'The Onlooker keeps your XP', html:`
${film('models_onlooker','An Onlooker over the End Wastes: it idles (<i>idle scan</i>), <i>watch</i>es the nearest player, takes levels in while they sneak and hold its gaze (<i>pay</i>) and gives them back while they stand (<i>draw</i>), turns to <i>warn</i> of a hostile, gathers stray orbs, and when hit spills a quarter of them, <i>hurt</i>, and <i>blink</i>s 16 blocks away.')}`},
{title:'The Custodian of the top vault', html:`
${film('models_custodian','The Custodian on its round (<i>idle tend</i>, <i>idle window</i>), shut while its target watches (<i>idle watched</i>, a slow <i>walk</i>), its plates leaking light when the player looks away (<i>windup</i>), the blink (<i>blink out</i>, <i>arrive</i>), plates <i>open</i> for 30 ticks of full damage, the slab arm’s <i>attack</i>, and at last its <i>death</i> and the top vault opening.')}`},
{title:'Taming an Elder Wyrm', html:`
${film('models_elder','An Elder Wyrm in an old living domain: <i>hover</i>, <i>look around</i> and <i>shake</i>; fed Coral Dust in the breath (<i>eat</i>), turning it down out of it (<i>refuse</i>), <i>tame</i>d after three, then <i>ridden</i> through the breath, boosted, turned back at the breath’s edge over the void, and settling where there is no breath (<i>descend</i>, <i>land</i>, <i>slither</i>, <i>coil</i>).')}`},
{title:'Three prey', html:`
${film('models_prey','The First’s prey, one per biome. A Scutter forages, <i>curl</i>s <i>in</i> when hit and lies <i>curled</i> for four seconds, then <i>eat</i>s from a player’s hand and digs up finds. A Chorus Moth <i>land</i>s on a flower, <i>rest</i>s, shakes off a <i>dust puff</i>, <i>startle</i>s and <i>take</i>s <i>off</i>. A Shardmole <i>dig</i>s <i>in</i> till only its crystals show (<i>burrowed</i>) and <i>dig</i>s <i>out</i>.')}`},

{title:'The lineup', html:`
<h2>Everyone, to scale</h2>
<p>Every model in the mod on one End Stone floor, at the size the game draws it: the Void Mote at a hand’s width, the Eyrie Dragon filling the far end, the Wild Dragon at 0.6 of it and the Young Dragon at a quarter. Each label gives the creature’s height in blocks in the clip it is playing.</p>
<p>The buttons set what they are all doing at once:</p>
<ul>
<li><b>Resting</b>: each one’s main idle (a perch for the dragons, a hover for the Wyrms, a rest for the moth).</li>
<li><b>Moving</b>: its walk, drift, flight or glide.</li>
<li><b>Doing</b>: the thing it is for. The Grazer feeds, the Frog uses its tongue, the Brewer brews, the Shardmole digs in, the Onlooker takes XP, the Custodian swings.</li>
<li><b>Hurt</b> and <b>Death</b>: its flinch and its end (the Scutter curls in when hurt, the Puffwisp pops, the Lith crumbles).</li>
</ul>
<p class="small">The rows run small to large from the front: prey and companions at the front, then the cubes, frogs and crawlers, the First and the Keeper, then the Wyrms and the three dragons at the back. The Aberrant Enderman keeps the vanilla Enderman model and Endermites theirs, so neither stands here.</p>`},
{title:'The lineup', html:`
${pfig('models_lineup','All twenty-nine models side by side on a block grid, to scale. Pick a state under the model to set what they all do; drag to walk round them and scroll in close.')}`}
]);
}
