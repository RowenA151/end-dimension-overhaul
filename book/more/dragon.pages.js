// Pages for the dragon area: BOOK.add(chapter, [{title, html}, ...]) using the kit in window.CK.
// Dragon domains and the Eyrie Dragon, in depth. Numbers are the mod's config defaults (config/EndOverhaulConfig).
{
const {I, BI, tb, st, fig, pfilm, pfig, mfig, mobPage, film, lbars, btn, th, ent, bars, blk, web, tip, steps} = window.CK;

// icons for this area
window.ICONDEF('dragon-egg', 'egg', {k:'#0a0610', E:'#1a0f24', p:'#b05ad8'}, [], [
"................","......kkkk......",".....kEEEEk.....","....kEEpEEEk....","....kEEEEEEk....","...kEEEEEpEEk...","...kEpEEEEEEk...","..kEEEEEEEEEEk..",
"..kEEEEpEEEEEk..","..kEEEEEEEEpEk..","..kEpEEEEEEEEk..","..kEEEEEEEEEEk..","...kEEEEpEEEk...","....kEEEEEEk....",".....kkkkkk.....","................"]);
window.ICONDEF('chain-post', 'cpost', {p:'#8f638f', P:'#a77ba7', g:'#c58cff', k:'#0d0912', O:'#1b1426', c:'#8a8a98'}, [], [
"................",".....pppppp.....","....pPPPPPPp....","....gggggggg....",".....kOOOOk.....","...c.kOOOOk.c...","...c.kOOOOk.c...","..c..kOOOOk..c..",
"..c..kOOOOk..c..","..c..kOOOOk..c..",".c...kOOOOk...c.",".....kOOOOk.....","....kOOOOOOk....","...kkkkkkkkkk...","................","................"]);
window.ICONDEF('end-crystal', 'crystal', {c:'#ffd0f4', P:'#ff7ad9', p:'#c04fa0', W:'#ffffff', k:'#1a1a1a', b:'#3a3a3a'}, [], [
"................","......cccc......",".....cPPPPc.....","....cPpppPPc....","...cPpPPPpPPc...","...cPpPWPpPPc...","...cPpPPPpPPc...","....cPpppPPc....",
".....cPPPPc.....","......cccc......","................","....kkkkkkkk....","...kbbbbbbbbk...","...kbbbbbbbbk...","....kkkkkkkk....","................"]);

window.BOOK.add('domains', [
{title:'The domain registry', html:`
<h2>One question, asked everywhere</h2>
<p class="lede">Almost every system in the End asks the same thing before it acts: is this spot inside an active domain, and how long has that been true?</p>
<p>The answer lives in the domain registry, one entry per cluster. Each holds the domain’s centre (the Eyrie), its radius (the farthest satellite plus a margin), its state, the game time that state began, and where its Roost is. Biomes can’t change after world gen, so the registry is what changes when a dragon dies or comes back.</p>
${tb(['State','What it means'],[
['<b>Active</b>','The dragon lives. Posts hold, breath settles, the dome and storm are up, domain creatures thrive.'],
['<b>Slain</b>','The dragon is dead. Its creatures are Destabilised, its cities start to decay, its posts crumble.'],
['<b>Abandoned</b>','Fully decayed: a state the registry has room for. A kill sets Slain; an admin can set either.']])}
<h3>Who asks</h3>
${tb(['System','The question'],[
[I('chain-post','Chain Posts'),'May I ground this flier? Only in an active domain.'],
[I('breath','Breath clouds'),'May a cloud settle here, and how often?'],
[I('breathbloom','Breathblooms'),'How strong am I? 15 at the centre, 1 at the edge, 0 in a dead domain.'],
[I('coral-fan','Domain Coral'),'Do I glow, or start to bleach, and how far from the Eyrie am I?'],
[I('ender-relay','Relays'),'Do I share the communal pool? Only in a living domain, on the private preset.'],
['Destabilised','Is this creature outside every active domain and every Heart’s zone?']])}
<p class="small">Admins can read and set it: <code>/endoverhaul where</code>, <code>/endoverhaul domain set &lt;i&gt; &lt;j&gt; &lt;state&gt;</code>.</p>`},

{title:'The breath tide', html:`
<h2>A cloud that follows the moon</h2>
<p>The breath layer over a living domain is not at one fixed height. It is a tide, and the moon pulls it. At full moon it stands highest; at new moon it lies lowest; between them it slides smoothly through Minecraft’s eight-day lunar cycle. ${st('Built')}</p>
${tb(['Moon','Layer height','Storm deck'],[
['Full','Y 176 (mean 160 + 16)','Full strength'],
['Quarter','Y 160','About 60%'],
['New','Y 144 (mean 160 − 16)','A quarter (deckCalm 0.25)']])}
<h3>Why it matters</h3>
<p>The layer is the line Chain Posts care about. Fall-flying under it in a post’s reach gets you grounded; above it you are free. So the same altitude can be safe on one night and dangerous a few nights later. A base built at Y 170 sits in clear sky at new moon and under the cloud at full.</p>
<p>The tide also feeds the domain: at a high tide every Breathbloom gains up to +2 power (never past 15), and the storm deck over the domain is thickest at full moon, with more of its cells flashing from inside.</p>
<h3>Reading it</h3>
<p>You can see the layer from up to 2,048 blocks outside the domain’s edge. Look at the moon, or at how high the cloud hangs against an Eyrie pillar, and you know where the safe sky starts tonight.</p>
<p class="small">Config: <code>domain.cloudMean</code> 160, <code>domain.tideAmplitude</code> 16, <code>domain.layerViewDistance</code> 2048, <code>blooms.tideBonus</code> 2.</p>`},

{title:'The breath tide', html:`
${film('dragon_tide','Eight days in 24 seconds. The moon wanes and waxes, the breath layer sinks from Y 176 to Y 144 and climbs back, and the storm thins and thickens with it. The glider never changes height. Drag to turn.')}`},

{title:'Grounding, tick by tick', html:`
<h2>How a Chain Post takes you down</h2>
<p>A Chain Post is an iron-bound anchor with a beating heart crystal and four chains. The chains sway, stir and lean toward you when you come within 10 blocks, and strain toward anyone flying in its reach with every link lit, which is the warning before it grounds them. It is a block, generated per chunk of land in a living domain, and it only cares about fliers. ${st('Built')}</p>
${steps([
['chain-post','In reach','Within 48 blocks of a post across the ground, under the breath layer, in an active domain'],
['wing','A short burst','You may fall-fly there for 40 ticks (2 s) first'],
['dragon-head','Chains','The post shoots a drawn chain (1.2 blocks a tick, turning at most 3° a tick, one in flight per player; a sharp turn or cover slips it). If it catches you, the dragon roars and your elytra stay folded for 5 s'],
['potion-anchoring','The drag','Pulled down at 1.2 blocks a tick, for at most 100 ticks'],
['bone-meal','Safe','No fall damage until you next stand on something']])}
<h3>The rules around it</h3>
<ul class="pr">
<li>Only survival players who are fall-flying count. Walking, pearling, riding a Drifter and creative flight are never grounded.</li>
<li>Above the cloud there is no grounding at all, whatever is below you.</li>
<li>Logging out mid-drag does not shake the chains: the drag picks up again when you return.</li>
<li>Your first drag earns the advancement <b>Grounded</b>.</li>
<li>The <b>Dragonwing Elytra</b> ignores posts, but wears 4 times as fast while gliding in a living domain.</li>
</ul>
<p>Range and density are the two balance levers. A server that wants more flight can shrink the reach; one that wants the domain to be a walking place can raise the per-chunk chance.</p>
<p class="small">Config: <code>domain.postRange</code> 48, <code>groundingDelay</code> 40, <code>dragTicks</code> 100, <code>dragSpeed</code> 1.2.</p>`},

{title:'A Chain Post at work', html:`
${film('dragon_ground','A glider held, chained and dragged down; another passing above the cloud; a post mined so the sky over it is free; and a Potion of Ascent straight up through the layer.')}`},

{title:'Posts come back', html:`
<h2>Clear the sky, then hold it</h2>
<p>Posts are thickest where the dragon lives: a 25% chance per chunk of land at the Eyrie, thinning to 6% at the domain’s edge. Each one grounds a circle 48 blocks across the ground, so near the Eyrie the circles overlap into one sheet and near the edge there are gaps you can glide through.</p>
<p>Mine a post and its circle goes. Clear an area and it is yours to fly in, for a while. Posts come back three ways. ${st('Built')}</p>
${tb(['How','When','Where'],[
['The domain’s timer','Every 6,000 ticks (5 min)','One chunk within 6 chunks of each player that has lost its post'],
['The dragon in person','At most once per 2,400 ticks (2 min)','A chunk within 32 blocks of where it flies'],
['A resummon','At once','Every loaded chunk of the domain in view of a player or the perch']])}
<p>If the dragon replanted recently, the timer skips that domain, so the two never stack. Setting <code>postReplantInterval</code> to 0 stops both, which turns cleared ground into permanent free sky.</p>
<h3>Restored, never filled</h3>
<p>Which chunks hold a post is fixed by world gen. Replanting puts a post back where one stood; it never adds one where there wasn’t. A carefully cleared corridor stays a corridor shape when it closes again.</p>
<h3>In a dead domain</h3>
<p>Nothing replants. Posts go inert, and crumble as players come near them.</p>
<p class="small">Config: <code>domain.postChanceCenter</code> 0.25, <code>postChanceEdge</code> 0.06, <code>postReplantInterval</code> 6000, <code>postReplantChunks</code> 6, <code>dragon.replantReach</code> 32, <code>replantInterval</code> 2400.</p>`},

{title:'Posts come back', html:`
${film('dragon_posts','A stretch of domain from above. Posts thin out away from the Eyrie; a player clears a patch; the timer brings one back, the dragon another; and after a kill they all crumble.')}`},

{title:'The dome and the edge', html:`
<h2>You can see a domain from outside</h2>
<p>A living domain is marked by a dome: a faint, shimmering wall standing on its edge. It rises from the ground, fading in over its first 48 blocks, climbs to the breath layer, and curves 48 blocks inward over it. From the Wastes it reads as a pale bubble of light on the horizon with weather inside. ${st('Built')}</p>
<p>From inside the wall is drawn at 40% of its outside strength, so it frames the sky without getting in the way. It is purely visual: there is no barrier and nothing stops you crossing.</p>
<h3>Crossing</h3>
<ul class="pr">
<li>Going in: the breath layer, the storm deck and the Chain Posts start to matter. Crossing the edge shows no boss bar: that appears only once you attack the dragon.</li>
<li>Going out: the advancement <b>The Air Clears</b> fires the first time, and the sky over the Wastes is yours.</li>
<li>Stronghold portals always arrive inside a domain, so every player meets this edge from the inside first.</li>
</ul>
<h3>When it goes</h3>
<p>The dome, the layer and the storm deck all belong to the living dragon. The moment it dies they go together, and from the Wastes a dead domain looks like any other stretch of islands.</p>
<p class="small">Config (client): <code>domain.domeEdge</code> on, <code>domeStrength</code> 0.22, <code>domeInside</code> 0.4, <code>domeBottom</code> 0, <code>domeCurve</code> 48.</p>`},

{title:'The dome from outside', html:`
${film('dragon_dome','Fly in from the Wastes, through the dome, under the storm, and out again. At the end the dragon dies and the dome, layer and storm go with it.')}`},

{title:'The storm deck', html:`
<h2>Weather that drains toward the Eyrie</h2>
<p>Above the breath layer a living domain carries its own weather: bodies of cloud that gather at the rim and drift in toward the centre at one even pace, spiralling a little as they go. They thin out as they near the Eyrie and are gone at its centre, but there is no clear eye any more: an open hole in the deck read as a black hole from below. ${st('Built')}</p>
${tb(['Part','Default'],[
['A cell’s trip, rim to centre','72,000 ticks: three in-game days'],
['Speed','Even all the way in'],
['Spiral','Sideways at 0.35 of its inward speed, never faster inside 220 blocks'],
['Clear eye','None (radius 0); cells thin to nothing over the last 140 blocks'],
['Gathering at the rim','Over 110 blocks'],
['Spacing in a full storm','A cell every 56 blocks'],
['Strength at new moon','0.25 of full, and paler and thinner'],
['Flashes','5% chance per cell every 2 s in the strongest storm'],
['Haze inside the deck','96 blocks of sight'],
['Drawn out to','1,536 blocks']])}
<h3>The far wall</h3>
<p>Past where its cells are drawn, the storm is still there as a wall. From a domain’s rim, or from out in the Wastes, you see it on the horizon, heaped higher toward the domain’s heart (up to 260 blocks over the deck in a full storm) and lit from inside now and then. It shows within 700 blocks of the rim and outside it, out to 3,000 blocks. Deep inside the domain the cells themselves fill the sky instead.</p>
<p>It obeys the vanilla Clouds setting: Off hides it and Fast draws half the cells. Only the cells near you are worked out, so a domain 8,000 blocks across costs the same as a small one.</p>
<h3>The breath storm</h3>
<p>When the dragon dies the deck goes, and the Roost’s air collapses onto the Eyrie as a breath storm instead: bottleable clouds round the perch and a thick violet fog for five minutes. Older domains collapse harder: one more cloud and two blocks less sight for each day the domain lived.</p>
<p class="small">Config (client): <code>domain.deckDriftTicks</code> 72000, <code>deckInwardCurve</code> 1, <code>deckSpiral</code> 0.35, <code>deckSwirlCore</code> 220, <code>deckEyeRadius</code> 0, <code>deckCentreFade</code> 140, <code>deckWallInner</code> 700, <code>deckWallReach</code> 3000, <code>deckWallHeight</code> 260.</p>`},

{title:'The storm deck', html:`
${pfig('dragon_deck','The deck at full and new moon, the thinning overhead seen from the perch (no clear eye), the far wall seen from outside, and the breath storm a kill leaves: 12 clouds and 48 blocks of sight for a young domain, 40 clouds and 16 blocks for an old one.')}`},

{title:'Breath clouds', html:`
<h2>Dragon’s breath without a fight</h2>
<p>Harmless clouds of dragon’s breath settle over the land of a living domain on their own. A glass bottle fills from one just as it would from the dragon’s own breath, so a player can farm it without killing anything. The price is the Chain Posts: the clouds are where the grounding is. ${st('Built')}</p>
${tb(['Where','How often','Most hanging'],[
['Domain edge','40% chance every 15 s','4 within 32 blocks'],
['At the Eyrie','60% (1.5× the edge)','4 within 32 blocks'],
['The Roost','4× as often, 60% each time','16 within 32 blocks'],
['A placed Heart’s zone','The edge rate','4 within 32 blocks']])}
<p>Each cloud hangs for 1,200 ticks (a minute) and then thins away. Every player gets their own chance, so a group exploring together sees more clouds than one player alone.</p>
<h3>Other sources</h3>
<ul class="pr">
<li><b>The dragon’s trail.</b> Flying over its domain it may leave a cloud behind it: every 80 ticks a 35% chance, unless three already hang within 24 blocks.</li>
<li><b>Breath Grazers.</b> Right-click one with a bottle for concentrated breath, worth several bottles.</li>
<li><b>The breath storm.</b> After a kill, 12 to 40 clouds collapse round the perch.</li>
</ul>
<p>In the Roost the clouds come thick enough to fill bottles just by walking through them with one in hand.</p>
<p class="small">Config: <code>domain.breathInterval</code> 15 s, <code>breathChance</code> 0.4, <code>breathMaxNearby</code> 4, <code>breathDuration</code> 1200, <code>roost.roostBreathFactor</code> 4, <code>roostBreathChance</code> 0.6.</p>`},

{title:'Where breath settles', html:`
${pfig('dragon_clouds','One interval a second, a cloud’s minute as four seconds. Compare the edge, the Eyrie and the Roost, then walk through the Roost with a bottle.')}`},

{title:'The Roost storm', html:`
<h2>The most dangerous, most valuable place</h2>
<p>The Roost is the circle 80 blocks round the dragon’s perch. While the dragon lives and somebody stands in it, it is the ecosystem at full strength, and it has its own storm. ${st('Built')}</p>
<h3>Lightning on the pillars</h3>
<p>Bolts strike the pillar tops and the perch. With every crystal standing they come about every 600 ticks (30 s); with every crystal broken, every 100 ticks (5 s), sliding between as crystals fall. Each wait is randomised from half to one and a half times that. Breaking crystals makes the fight louder and brighter.</p>
<p>The bolts are shown only to players near the Roost and do nothing: no fire, no damage, no charged creepers, no copper or rod effects. They are weather, not a weapon.</p>
<h3>What falls in the Roost</h3>
${tb(['What','How much'],[
['XP orbs from the flying dragon','4 XP every 100 ticks (5 s)'],
[I('dragon-scale','Dragon Scale'),'One per perch cycle (every 6,000 to 9,600 ticks), unless 16 lie loose already'],
[I('breath','Breath clouds'),'4× as often and 4× as many as elsewhere'],
['Grazer herds, Wyrms, coral on every surface','Densest here']])}
<p>A patient player can sit in the Roost and leave with levels, scales and bottles without striking the dragon once. An hour there matches the scales of a kill.</p>
<p class="small">Config: <code>roost.roostRadius</code> 80, <code>stormCalm</code> 600, <code>stormWild</code> 100, <code>xpTrailInterval</code> 100, <code>xpTrailValue</code> 4, <code>maxLooseScales</code> 16.</p>`},

{title:'The Roost storm', html:`
${fig('dragon_roost','The Roost with its dragon circling. Break crystals and the storm speeds up, from a strike every 30 s to one every 5 s (shown 20× faster here). XP falls from the dragon and a scale drops now and then.', btn('crystal','Break a crystal')+btn('crown','Crown the pillars'), 'tall')}`},

{title:'Endermen: the stare', html:`
<h2>A glance is not a challenge</h2>
<p>Two changes apply to Endermen everywhere, not only in domains. ${st('Built')}</p>
<h3>Three seconds of eye contact</h3>
<p>In vanilla, meeting an Enderman’s eyes for a moment is enough. Here a clock runs while you look it in the eye, and it only takes offence after 60 ticks (three seconds) of sustained staring. Look away sooner and the clock resets.</p>
<p>The clock forgives a slip of up to 4 ticks, so a twitch of the mouse doesn’t reset it, and it is tracked every tick on your side, so lag on the Enderman’s side doesn’t change the count. It works out to 64 blocks, the Enderman’s follow range.</p>
<p>The threshold only delays the first offence. One that is already angry at you freezes and dodges under your gaze at once, as in vanilla.</p>
<h3>The dragon head</h3>
<p>Wear a dragon head, or hold one in the offhand, and Endermen treat you as all but invisible: like a carved pumpkin, it hides your gaze entirely, and your visibility to them drops to 0.07. Every kill guarantees a head, so the first fight pays for calm Endermen everywhere.</p>
<h3>And the dragon</h3>
<p>Endermen never pick fights with the Eyrie Dragon. A domain full of them is not a domain at war with itself.</p>
<p class="small">Config: <code>endermen.stareTicks</code> 60, <code>stareRange</code> 64, <code>stareGraceTicks</code> 4, <code>dragonHeadVisibility</code> 0.07.</p>`},

{title:'Endermen: the stare', html:`
${film('dragon_stare','The meter over the Enderman is the 60-tick clock. Looking away resets it; a 4-tick slip doesn’t. Then the same stare with a dragon head on.')}`},

{title:'Living in a domain', html:`
<h2>Getting on with your neighbour</h2>
<p>Most players will spend more time inside domains than anywhere else in the End. A few things make that easier.</p>
<ul class="pr">
<li><b>Watch the moon.</b> At new moon the breath layer is 32 blocks lower than at full. Plan long glides for the dark nights and fly above the layer.</li>
<li><b>Fly high, not long.</b> Under the cloud, keep glides near posts to short hops under two seconds. Above it, fly as far as you like.</li>
<li><b>Clear a corridor.</b> Mine the posts along a route you use and it stays free until the timer or the dragon finds the gap. Check it after a patrol.</li>
<li><b>Carry Ascent.</b> One Potion of Ascent puts you 40 blocks above the cloud from anywhere.</li>
<li><b>Bottle on the way.</b> Breath clouds hang a minute. Keep glass bottles in your hotbar.</li>
<li><b>Mind the Roost.</b> Its rewards come without a fight, but it is where the dragon circles, and where a wind-up turns into a charge.</li>
<li><b>Wear the head.</b> After the first kill, a dragon head makes every Enderman calm.</li>
<li><b>Know a dead domain.</b> No dome on the horizon, no cloud overhead, grey coral: posts have crumbled and the sky is free, but the Grazers are gone and the cities are rotting.</li>
</ul>
<div class="strip">${I('potion-ascent','Ascent')}${I('breath','Bottled breath')}${I('dragon-head','Dragon head')}${I('chain-post','Chain Post')}${I('coral-dust','Coral Dust')}</div>`},

{title:'Every domain number', html:`
<h2>Domain settings</h2>
<p class="small">Defaults from the mod’s config. Server owners can change all of them.</p>
${tb(['Setting','Default','What it does'],[
['domain.cloudMean','160','Mean height of the breath layer'],
['domain.tideAmplitude','16','Tide above and below the mean'],
['domain.layerViewDistance','2048','Layer drawn this far outside the edge'],
['domain.postRange','48','Reach of a Chain Post'],
['domain.postChanceCenter / Edge','0.25 / 0.06','Posts per chunk of land'],
['domain.groundingDelay','40','Ticks of flight allowed in reach'],
['domain.dragTicks / dragSpeed','100 / 1.2','Longest drag, blocks per tick'],
['domain.postReplantInterval','6000','Timer replant (0: none)'],
['domain.postReplantChunks','6','Timer reach round a player'],
['domain.breathInterval / Chance','15 s / 0.4','Cloud chance at the edge'],
['domain.breathMaxNearby / Duration','4 / 1200','Cloud cap and life'],
['domain.domeStrength / domeInside','0.22 / 0.4','Dome opacity outside, share inside'],
['domain.domeCurve','48','Curve over the layer'],
['domain.deckDriftTicks','72000','Rim to centre, ticks (three days)'],
['domain.deckEyeRadius / deckCalm','0 / 0.25','Clear eye (none), new-moon strength'],
['domain.deckWallReach','3000','The storm’s far wall drawn this far'],
['roost.roostRadius','80','The Roost round the perch'],
['roost.stormCalm / stormWild','600 / 100','Strike interval, all crystals / none'],
['roost.roostBreathFactor','4','Clouds as often and as many'],
['endermen.stareTicks','60','Stare before offence']])}`}
]);

window.BOOK.add('dragon', [
{title:'How it flies', html:`
<h2>One body, many moves</h2>
<p>The Eyrie Dragon keeps vanilla’s fight logic underneath (its phases, its flight nodes, its attacks) and wears the mod’s own GeckoLib model on top: 279 cubes, 40 bones and 26 animations. Each phase of the fight plays its own animation, so you can read what it is about to do from how it moves. ${st('Built')}</p>
${tb(['It is…','You see'],[
['Circling its Eyrie','<b>soar</b>: a slow glide that rolls by itself'],
['Flying anywhere else','<b>fly</b>, <b>fly loose</b> or <b>fly lazy</b>, changing every half minute or so'],
['Turning hard','<b>bank left</b> or <b>bank right</b>'],
['Coming in to land','<b>hover</b>, then <b>land</b>'],
['On its perch','<b>perch idle</b>, <b>breath</b>, <b>roar</b>'],
['About to charge','<b>charge windup</b>, then <b>charge</b>'],
['Lining up a fireball','<b>strafe</b>, then <b>spit</b>'],
['Being healed by a crystal','<b>crystal heal</b> over any pose'],
['Resting','<b>lie down</b>, <b>rest curled</b>, <b>wake up</b>'],
['Leaving','<b>takeoff</b>']])}
<h3>Banking</h3>
<p>It banks by how sharply its heading swings. A swing of 12° or more over five ticks tips it into a bank; it levels out once the swing drops below 6°. A steady circle over the Eyrie swings about 5°, so it stays level there and banks only in real turns.</p>
<p>Its boss bar and the fight music show only to players who have attacked it: a hit, a shot or a broken crystal. Die, or go more than 200 blocks from it, and you have to attack it again to see them. Its death roar carries 512 blocks rather than across the whole End.</p>`},

{title:'How it flies', html:`
${pfig('dragon_moves','The mod’s own dragon model. Pick a move: circling, banking through a figure of eight, its three wingbeats side by side, hovering to land, a crystal heal, and shedding a scale. Drag to turn.')}`},

{title:'The patrol', html:`
<h2>It goes out to look at its domain</h2>
<p>A dragon that only circled its pillars would be a fight you choose to visit. This one comes out. ${st('Built')}</p>
<p>When there are players in its domain and none in its Roost or within 96 blocks of its perch, then every 3,600 to 7,200 ticks (3 to 6 minutes) it flies a patrol. If it was resting, it wakes for it.</p>
${tb(['Step','Detail'],[
['Plan','A loop of 8 waypoints on a circle 120 to 200 blocks round its perch, in a random direction'],
['Stay inside','Any waypoint past the edge is pulled in to 24 blocks inside the domain'],
['Height','28 blocks above the ground under each waypoint'],
['Only loaded land','It keeps only one unbroken run of waypoints over ticking chunks, so it never hangs at an unloaded edge'],
['Trail breath','Every 80 ticks, a 35% chance of a cloud behind it'],
['Replant','Over a chunk that lost its post, within 32 blocks, it sets one back'],
['Give up','A loop not done in 4,800 ticks (4 min) is abandoned'],
['Home','A last leg to the nearest node of its outer ring, then its circle again']])}
<p>A player in its Roost cuts a patrol short, and being hurt stops it from starting one. So a patrol is something you see from a distance: a dark shape crossing the storm, a trail of pink cloud, and a Chain Post standing where you mined one.</p>
<p class="small">Config: <code>dragon.patrol</code> on, <code>patrolEveryMin/Max</code> 3600/7200, <code>patrolRadiusMin/Max</code> 120/200, <code>patrolWaypoints</code> 8, <code>patrolHeight</code> 28, <code>patrolMargin</code> 24, <code>patrolMaxTicks</code> 4800.</p>`},

{title:'The patrol', html:`
${film('dragon_patrol','One patrol from above: out from its circle, round eight waypoints (the gold one pulled in from past the edge), trailing breath, dipping to replant a lost post, and home again.')}`},

{title:'Charge and fireball', html:`
<h2>Every attack has a tell</h2>
<p>Vanilla’s dragon charges the instant it picks you out and spits after five ticks of aim. That is fair against one dragon in one arena. With a dragon in every cluster, each one fought by players who may be meeting it for the first time, both attacks give warning. ${st('Built')}</p>
<h3>The charge</h3>
<ol class="steps">
<li>${I('dragon-head')}<span>Sitting on its perch, it scans. A player more than 20 blocks away can become a charge target.</span></li>
<li>${I('wing')}<span>It rears up off the perch, rising 8 blocks straight up, turns to face you and growls. This wind-up lasts 28 ticks (1.4 s), the length of its <b>charge windup</b> animation.</span></li>
<li>${I('sword')}<span>It charges at the spot where you stood when the wind-up began. Like vanilla’s, the charge never re-aims. Move during the wind-up and it flies past you.</span></li>
</ol>
<p>A knock out of the wind-up (landing, death, a crystal resetting the fight) cancels it, and each charge winds up only once.</p>
<h3>The fireball</h3>
<p>When it strafes, it has to hold its line on you for 20 ticks (a full second) before it spits, breath gathering at its jaws. The first tick of every new line growls. Hear the growl, change direction, and the line has to start again.</p>
<p class="small">Config: <code>dragon.chargeWindup</code> 28 (0 charges at once, as vanilla), <code>strafeAim</code> 20 (vanilla 5).</p>`},

{title:'Charge and fireball', html:`
${film('dragon_attack','The wind-up marks where you stood; step aside and the charge goes past. Then a strafe: a second of held aim with breath at its jaws, a growl, and a fireball that bursts into a lingering cloud.')}`},

{title:'Perch, rest and waking', html:`
<h2>A dragon with a daily life</h2>
<p>A dragon nobody has provoked is calm, and a calm dragon does not care who is near. ${st('Built')}</p>
<h3>Calm</h3>
<p>It sits curled in the hollow of its nest hill for 3,600 to 7,200 ticks (three to six minutes), the hollow 16 blocks above the ground round it and 56 blocks south of the Eyrie’s centre. Then it gets up and flies a circle over its Roost for 600 to 1,200 ticks (half a minute to a minute) and settles again. Now and then it stirs where it lies, looks round, stretches or roars at the sky. A player walking up to the nest does not wake it, and a calm dragon never charges or strafes.</p>
<p>Its domain’s weather reaches it too. A Dragon Storm gets it up at once and it circles while the storm lasts; in a Hush it sleeps deeply and does not even stir.</p>
<h3>Provoked</h3>
<p>Three things provoke it: a hit (any damage at all, see A fair fight), a broken crystal, and a trespass, which is a player stepping within 7 blocks of the bedrock socket in its hollow. It wakes where it lies, uncurling for 68 ticks (3.4 s) still sitting, so you see it coming, then roars and fights. It stays provoked until 1,200 ticks (a minute) pass with no new provocation, then it is calm again.</p>
<h3>While it fights</h3>
<p>Under the calm, the fight rules still run. An awake dragon comes down to its perch at least every 6,000 to 9,600 ticks, and one left with nobody within 96 blocks for 900 ticks lands and curls up. The Roost sheds one Dragon Scale every 6,000 to 9,600 ticks either way, unless 16 already lie loose there.</p>
${tb(['Setting','Default'],[
['Calm: sitting','3,600 to 7,200 ticks'],['Calm: a flight','600 to 1,200 ticks'],['Calm again after the last provocation','1,200 ticks'],['Trespass','7 blocks round the socket'],['Awake: perch every','6,000 to 9,600 ticks'],['Awake: rest after alone','900 ticks, nobody within 96 blocks'],['Perch height','16 blocks above the ground'],['Perch offset','56 blocks south of the centre'],['Arena kept loaded','256 blocks round the perch']])}
<p class="small">Config: <code>eyrie.dragonAtRest</code> on, <code>sitMinTicks</code> 3600, <code>sitMaxTicks</code> 7200, <code>flightMinTicks</code> 600, <code>flightMaxTicks</code> 1200, <code>calmAfterTicks</code> 1200, <code>trespassRadius</code> 7.</p>`},

{title:'Perch, rest and waking', html:`
${film('dragon_rest','A calm dragon’s day: a circle, landing in the nest, a scale shed, sitting and lying down; a player walks right up without waking it, then steps into the hollow, and it wakes, roars and takes off.')}`},

{title:'Fighting it', html:`
<h2>Reading the fight</h2>
<p>The fight is vanilla’s at heart: pillars, crystals that heal, charges, fireballs, breath on the perch. What changed is that everything it does shows first. ${st('Built')}</p>
${tb(['You see or hear','It means','Do'],[
['It rises off the perch, growling','A charge in 1.4 s, at where you stand now','Move sideways'],
['A growl while it flies straight at you','It is lining up a fireball: one second','Change direction'],
['Pink light at its jaws','The fireball is close','Keep moving'],
['Heart plates open on its chest','A crystal is mending a wound','Break that crystal'],
['Lightning getting faster','Crystals are falling','Keep going'],
['It hovers low over the bowl','Landing approach','Get under it, or away'],
['It sits and breathes','Breath attack on the perch','Stay out of the cloud'],
['It is curled in the hollow','Calm: nobody has provoked it','Leave it, or step in and it wakes slowly']])}
<h3>The things around it</h3>
<ul class="pr">
<li>Ten obsidian pillars stand scattered round the nest, each crowned with an End Crystal: each at its own distance from 38 to 190 blocks, nearer likelier, with the side toward the Spire left open.</li>
<li>Each time a crystal mends it, 3 XP spill round that pillar’s foot, at most every 40 ticks.</li>
<li>The boss bar and the fight music show only to players who have attacked it, out to 200 blocks.</li>
<li>A player within 256 blocks of the perch keeps the arena loaded. A dragon missing for 10 seconds while players wait at its perch has its last chunk loaded to fetch it home.</li>
<li>Chain Posts still ground fliers during the fight. The Dragonwing Elytra comes after it, not before.</li>
</ul>
<div class="strip">${I('end-crystal','End Crystal')}${I('chain-post','Chain Post')}${I('dragon-scale','Scale')}${I('dragon-heart','Heart')}</div>`},

{title:'A fair fight', html:`
<h2>No sleeping kills, and bigger fights for bigger groups</h2>
<p>Two rules keep a dragon fight honest. They cover the Eyrie Dragon and the wild dragons alike, and add no new boss bars. ${st('Built')}</p>
<h3>Any damage provokes it</h3>
<p>Vanilla’s dragon only reacts to a player’s own blow, which let a resting dragon be bombed to death with beds. Here any attack wakes and provokes it: beds and respawn anchors going off, dispenser TNT and arrows, lava, a tamed pet. Whatever it was is blamed on the nearest player within 32 blocks (not a spectator, not in creative), who joins the fight as if they had struck it.</p>
<ul class="pr">
<li>An explosion no player set off does half its damage. Beds still work, but against an awake dragon and at half strength.</li>
<li>With nobody within 32 blocks to blame, the attack only wakes it, so a machine far from anyone can never wear a dragon down.</li>
</ul>
<h3>More fighters, more dragon</h3>
<p>Every fighter past the first adds 35% of its own health, up to four fighters, and it keeps the share of health it had when someone joins. It never shrinks in the middle of a fight; once no fighter is left and it has calmed down, it goes back to its own size of health. The rewards grow with it.</p>
${tb(['Fighters','Health','Kill XP (Eyrie, later kill)','Extra scales'],[
['1','×1','500','0'],['2','×1.35','750','1'],['3','×1.7','1,000','2'],['4 or more','×2.05','1,250','3']])}
<p>The first-kill XP and a wild dragon’s 400 grow by the same half per fighter.</p>
<p class="small">Config: <code>dragonCombat.anyDamageProvokes</code> on, <code>blameRange</code> 32, <code>unownedExplosionShare</code> 0.5, <code>hurtWithNoOneNear</code> off, <code>healthPerFighter</code> 0.35, <code>maxFighters</code> 4, <code>xpPerFighter</code> 0.5, <code>scalesPerFighter</code> 1.</p>`},

{title:'Ages and young, in numbers', html:`
<h2>How a dragon grows old</h2>
<p>Every Eyrie and wild dragon ages with its domain, counted from the world’s start or from its resummon or return. ${st('Built')}</p>
${tb(['','Young adult (step 0)','Old (step 3)'],[
['Reached after','A new domain','24 in-game days (3 steps of 8)'],
['Size','0.92 of its kind','1.08 of its kind'],
['Flying speed','1.15 of its kind','0.85 of its kind'],
['Breath clouds last','0.7 of vanilla’s','1.5 of vanilla’s'],
['Breath clouds spread','0.85 of vanilla’s','1.3 of vanilla’s'],
['Look','Paler','Darker and scarred']])}
<p>The steps between ease from one end to the other.</p>
<h3>Young dragons</h3>
<p>A wild dragon at the last age step raises one or two young. They settle when a player first comes within one and a half domain radii of the nest, each on an island 0.95 to 1.2 of its parent’s radius out, on the side away from other dragons. A young domain is a third of a wild one across, and plants three Chain Posts round its island when its dragon first appears.</p>
${tb(['A young dragon','Default'],[
['Size, health','A quarter of the Eyrie Dragon, 24 health'],
['Shows up','When a player comes within 160 blocks'],
['Flight','Circles 22 blocks round its island, 12 to 28 above the ground, for 20 to 60 s; then perches 15 to 45 s'],
['Flees','Anyone within 20 blocks, at about twice its gliding speed, never past 56 blocks from home'],
['Fed a Grazer Flank','Calm for 2,400 ticks; sheds a Wing Membrane at most once a day'],
['Hurt','Its parent hunts you for 900 ticks after the last hurt, coming in from the sky if it is over 112 blocks away'],
['Killed','10 XP and its loot'],
['Parent killed','It flies off and is gone in 200 ticks']])}
<p class="small">Config: <code>dragonAge.stepDays</code> 8, <code>steps</code> 3, and the <code>youngDragons</code> section (<code>minAgeStep</code> 3, <code>max</code> 2, <code>radiusShare</code> 0.33, <code>appearDistance</code> 160, <code>health</code> 24, <code>fleeDistance</code> 20, <code>fedCalmTicks</code> 2400, <code>fedShedTicks</code> 24000, <code>angerTicks</code> 900).</p>`},

{title:'The kill, in order', html:`
<h2>What happens when it dies</h2>
<p>The death runs ten seconds over the perch. Then, in order: ${st('Built')}</p>
${steps([
['dragon-heart','Rewards','Heart, head, 2 Wing Membranes, 4 to 8 scales and the XP, by the perch'],
['dragon-egg','The egg','A cluster’s first kill only'],
['breath','Breath storm','The Roost’s air collapses'],
['tether','Links','Every Eyrie link snaps its chains'],
['guarded-vault','Vault','The Eyrie Vault in the Spire’s pod unseals']])}
<p>There is no exit portal. The way home is the 3×3 portal in the Spire’s forecourt, which is lit all along.</p>
<h3>The XP</h3>
<p>12,000 for a cluster’s first kill, as vanilla’s first dragon; 500 for every later kill of that cluster’s dragon. Each fighter past the first, up to four in all, adds half that again and one more Dragon Scale.</p>
<h3>The links</h3>
<p>Every Eyrie Rift Gate link in the cluster snaps its chains one after another, 10 ticks apart, so a player watching the sky sees the cluster’s lights come on in a ripple. A link half that was unloaded shows its new state the next time its chunk loads.</p>
<h3>The breath storm</h3>
<p>12 clouds over the perch for a young domain, plus one for every day it lived, up to 40, spread over 32 blocks. Inside it a violet fog cuts sight to 48 blocks, 2 less per day the domain lived, down to 16, for 6,000 ticks (5 minutes). The fog gathers and clears over 10 seconds.</p>
<h3>The Eyrie Vault</h3>
<p>The vault in the Spire’s floating pod is sealed while the dragon lives. After the kill a Dragon Scale opens it once per player: always a Rift Gate pair, a Drifting Ender Eye and a Sealed First Liquid, plus two rolls from Void Enchantments, the Spire armour trim template and two to four scales, a rare Void book half the time, and the music disc Lattice 12% of the time.</p>`},

{title:'The kill', html:`
${film('dragon_kill','The death, the rewards landing by the perch, the egg on a first kill, no exit portal, the breath storm falling, the cluster’s links lighting one by one, and the vault in the Spire’s pod.')}`},

{title:'Destabilised, day by day', html:`
<h2>The cost runs on a clock</h2>
<p>The moment a domain dies, every creature of that domain standing outside an active domain and outside a placed Heart’s zone is Destabilised. It turns grey and shivers like a strider out of lava, and moves 30% slower. Its clock started at the kill, so a creature in an unloaded chunk is in the right state the moment it loads. ${st('Built')}</p>
${tb(['Creature','Grace','Fate'],[
['Breath Grazer','6,000 ticks (5 min)','Dies'],
['Wyrm','24,000 ticks (1 day)','Falls, scattering its last membranes'],
['Ingestor','48,000 ticks (2 days)','Shrinks back to an End Brewer, spilling what it held'],
['Shulker','168,000 ticks (7 days)','Sheds its shell'],
['Domain Coral','From 48,000 ticks','Bleaches from the Eyrie out to the edge over 24,000 more'],
['Domain Cities','240,000 ticks (10 days)','Standing ones crumble chunk by chunk as players come near: purpur falls away, lights go out, Guarded Vaults crack'],
['Chain Posts, dome, storm','At once','Inert and crumbling; gone']])}
<h3>Saving what you can</h3>
<p>A placed Dragon Heart shelters everything within 48 blocks of it. A Grazer on a lead walked into that zone stops being Destabilised and its clock is cleared. A Heart’s zone breathes too: clouds settle there at the domain edge’s rate.</p>
<p>A creature that has not met its fate recovers the moment its domain is active again. One that has converted stays converted: a Shellless Shulker does not grow its shell back.</p>
<p class="small">Config: <code>destabilised.fates</code> (entity = grace : die, shed, fall or shrink), <code>heartRadius</code> 48, <code>slow</code> 0.3, <code>coral.bleachTicks</code> 48000, <code>bleachSpreadTicks</code> 24000, <code>cities.decayDays</code> 10.</p>`},

{title:'Kill to day ten', html:`
${film('dragon_destab','Ten days after a kill in 44 seconds. Grazers die, Wyrms fall, the Ingestor shrinks, coral bleaches outward, shulkers lose their shells and the city tower rots. The Grazer on a lead in the Heart’s zone lives.')}`},

{title:'Resummoning, step by step', html:`
<h2>Bringing it back</h2>
<p>A dead domain is not the end of a cluster. Anyone with its Heart can bring the dragon back. ${st('Built')}</p>
${steps([
['dragon-heart','The Heart','On the block of bedrock in the floor of the nest’s hollow'],
['end-crystal','Four crystals','Placed by a player on pillar tops'],
['dragon-scale','Reborn','The dragon rises out of the Heart']])}
<h3>What comes back</h3>
<ul class="pr">
<li>The crystals placed are used up, and every pillar is crowned afresh.</li>
<li>The domain is active again: its dome, layer and storm return, its posts in view are replanted at once, and its Destabilised survivors recover.</li>
<li>Bleached coral in fed spots slowly comes back to life.</li>
<li>The cluster’s links re-chain one by one, except any link you travelled through both ways and any half you took up. Those stay open.</li>
<li>First who colonised the dead domain become Aberrant Endermen.</li>
<li>The new dragon rises from the Heart for 80 ticks before it flies.</li>
</ul>
<h3>The Heart stays</h3>
<p>The Heart is a key, not a fuel. It stays on its socket after the resummon. Who may lift it off again depends on the server preset: anyone on a private server, only that dragon’s killer on a public one.</p>
<p>A Heart left on its socket is a cluster anyone can revive. A Heart in your pocket is a cluster that only comes back when you decide. A spare Heart placed elsewhere projects a 48-block mini-domain that keeps creatures alive.</p>
<p class="small">Config: <code>kill.resummonCrystals</code> 4, <code>dragon.heartRemoval</code> PRESET, <code>dragon.spawnHeight</code> 60.</p>`},

{title:'The resummon', html:`
${film('dragon_resummon','A dead Eyrie revived: the Heart on its bedrock socket, four crystals, the dragon rising from the Heart, the storm and posts returning, links re-chaining, and a First turned Aberrant.')}`},

{title:'The egg and the compass', html:`
<h2>Finding a living dragon</h2>
<p>A cluster’s first kill drops the dragon egg. It is a trophy, and it is also a sense. ${st('Built')}</p>
<h3>The egg pulses</h3>
<p>Hold the egg in your offhand in the End and you feel it pulse, faster as you near a living dragon. The pulse is felt only by the one holding it.</p>
${tb(['Nearest living dragon','Pulse every'],[
['Within 64 blocks','8 ticks (0.4 s)'],['2,000 blocks','about 17 ticks'],['8,000 blocks','about 44 ticks'],['16,000 blocks or more','80 ticks (4 s)'],['None, or not in the End','No pulse']])}
<p>The far end is about half a lattice cell, so the pulse quickens steadily over a whole journey rather than jumping at the end.</p>
<h3>The Draconic Compass</h3>
<p>Craft the egg with an Eye for a <b>Draconic Compass</b>: “Points to the nearest living dragon in the End.” It wears in a charm slot with Curios or Accessories.</p>
<p>Both search two lattice cells round you. A living dragon is where it flies if its chunk is loaded, and over its perch if not. Outside the End the compass spins and the egg is still. A dead dragon is invisible to both: they lead you to fights you can still have.</p>
<div class="strip">${I('dragon-egg','Dragon egg')}${I('eye','Eye')}${I('draconic-compass','Draconic Compass')}</div>
<p class="small">Config: <code>egg.firstKillEgg</code> on, <code>senseCells</code> 2, <code>pulseNear</code> 64, <code>pulseFar</code> 16000, <code>pulseFastest</code> 8, <code>pulseSlowest</code> 80.</p>`},

{title:'The egg and the compass', html:`
${film('dragon_compass','A journey of 16,000 blocks toward a living dragon, compressed. The needle swings to the dragon and the egg’s pulse speeds from once in 4 seconds to a fast heartbeat. In the Overworld both go dead.')}`},

{title:'The Eyrie Dragon model', html:`
${mfig('cluster-dragon','<span class="small">The mod’s own model, as the game draws it.</span><br>Every animation the Eyrie Dragon has, from its three wingbeats and banks to the wind-up, the rest curl, the replant, the death and the resummon. Pick one to play it.')}`},

{title:'Every dragon number', html:`
<h2>Dragon settings</h2>
<p class="small">Defaults from the mod’s config. Server owners can change all of them.</p>
${tb(['Setting','Default','What it does'],[
['dragon.perchOffset / perchRise','56 / 16','Where the perch hill stands, how high'],
['dragon.pillarCount','10','Crystal pillars'],
['dragon.pillarRingRadius / pillarRingMax','38 / 190','Nearest and farthest a pillar stands'],
['dragon.barRange','200','Boss bar and music, for attackers only'],
['dragon.healSpillXp / Interval','3 / 40','XP a crystal heal spills, ticks apart'],
['eyrie.sitMin / MaxTicks','3600 / 7200','A calm dragon sitting'],
['eyrie.calmAfterTicks / trespassRadius','1200 / 7','Calm again; trespass round the socket'],
['dragon.arenaRadius','256','Kept loaded round the perch'],
['dragon.linkDelay','10','Ticks between links lighting'],
['dragon.spawnHeight','60','A new dragon rises this high'],
['dragon.restAfter / wakeRadius','900 / 96','Alone before rest; wake distance'],
['dragon.chargeWindup / strafeAim','28 / 20','Ticks of warning'],
['dragon.perchEveryMin / Max','6000 / 9600','Perch cycle'],
['dragon.patrolEveryMin / Max','3600 / 7200','Between patrols'],
['dragon.patrolRadiusMin / Max','120 / 200','Patrol loop size'],
['dragon.replantReach / Interval','32 / 2400','Replanting in person'],
['dragon.breathTrailInterval / Chance','80 / 0.35','Its breath trail'],
['dragon.deathRoarRange','512','How far the death roar carries'],
['kill.scalesMin / Max','4 / 8','Scales from a kill'],
['kill.firstKillXp / repeatKillXp','12000 / 500','XP from a kill'],
['kill.breathStormClouds / PerDay / Max','12 / 1 / 40','The breath storm'],
['kill.resummonCrystals','4','Crystals to resummon'],
['dragonCombat.healthPerFighter / maxFighters','0.35 / 4','Co-op health'],
['dragonCombat.xpPerFighter / scalesPerFighter','0.5 / 1','Co-op rewards'],
['destabilised.heartRadius','48','A Heart’s shelter'],
['egg.pulseNear / pulseFar','64 / 16000','Pulse range']])}
<p class="small">Admin: <code>/endoverhaul dragon &lt;i&gt; &lt;j&gt; spawn|kill|light</code>.</p>`}
]);
}
