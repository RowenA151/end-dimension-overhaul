// Pages for the network area: BOOK.add(chapter, [{title, html}, ...]) using the kit in window.CK.
{
const {I, BI, tb, st, fig, pfilm, pfig, mfig, mobPage, film, lbars, btn, th, ent, bars, blk, web, tip, steps} = window.CK;
const D = window.ICONDEF;
// Icons the network figures use (items from vanilla and the mod that the base set lacks).
D('nw-crying','block',{O:'#1b1426',o:'#3a2050',G:'#120c1c',g:'#9b4bff'});
D('nw-lodestone','block',{O:'#8a8a90',o:'#b0b0b6',G:'#5a5a60',g:'#d0d0d8'});
D('nw-dirt','block',{O:'#7a5a3a',o:'#9a7a5a',G:'#5a4028',g:'#8a6a4a'});
D('nw-netherite','block',{O:'#3a3436',o:'#5a5254',G:'#2a2426',g:'#6a5a5c'});
D('nw-star','shard',{A:'#f2f0e0',B:'#c8c4a8',h:'#ffffff'});
D('nw-shelf-crystal','shard',{A:'#9fe3f0',B:'#5aaec0',h:'#f0ffff'});
D('nw-shell','scale',{S:'#a77ba7',D:'#7a4f7a',h:'#e0c0e0'});
D('nw-skull','head',{H:'#2a2a2e',B:'#2e2e32',E:'#0a0a0c',S:'#26262a',t:'#d8d8d0'});
D('nw-heart-sea','orb',{A:'#3a7ad8',B:'#1f4a9a',h:'#c8e6ff',p:'#0f2a5a'});
D('nw-fragment','cube',{H:'#3a3446',h:'#6a5a7a',D:'#241e2e',A:'#2a2238',a:'#1a1626',c:'#58e2c8'});
D('nw-xp','bottle',{L:'#9ee35a',D:'#5a9a2a',l:'#efffb0'});
D('nw-sealed','bottle',{L:'#0a2422',D:'#041210',l:'#58e2c8',w:'#3a2a1a'});
D('nw-bottle','bottle',{L:'#cfe3ea',D:'#a8c0c8',l:'#ffffff'});
D('nw-sugar','dust',{C:'#f4f4f4',c:'#ffffff'});
D('nw-glowstone','dust',{C:'#f0c040',c:'#fff0a0'});
D('nw-redstone','dust',{C:'#c01818',c:'#ff5a5a'});
D('nw-gunpowder','dust',{C:'#5a5a5a',c:'#9a9a9a'});
D('nw-wart','fruit',{S:'#5a1010',P:'#a02828',p:'#d05050',Q:'#701818'});
D('nw-spider-eye','fruit',{S:'#5a3020',P:'#a0504a',p:'#d08070',Q:'#6a2a2a'});
D('nw-slow-falling','bottle',{L:'#e8e0c8',D:'#b8b098',l:'#ffffff'});
D('nw-leaping','bottle',{L:'#22ff4c',D:'#12a030',l:'#c0ffd0'});
D('nw-drifting','bottle',{L:'#9fe3f0',D:'#5aaec0',l:'#f0ffff'});
D('nw-weight','bottle',{L:'#4e3f66',D:'#2a2040',l:'#a898c8'});
D('nw-trinket','shard',{A:'#58e2c8',B:'#2a7a70',h:'#e0fff8'});
D('nw-end-crystal','orb',{A:'#e8a8ff',B:'#9a4ad0',h:'#ffffff',p:'#5a1a7a'});
D('nw-horn','fruit',{S:'#3a3026',P:'#c8b898',p:'#efe4c8',Q:'#8a7a60'});
D('nw-arrow','nwarrow',{k:'#120d1a',A:'#c8c8d0',S:'#8a6a4a',F:'#e8e8e8'},[],[
'................','..........kkkk..','.........kAAAk..','..........kAAk..','.........kSkAk..','........kSk.kk..','.......kSk......','......kSk.......',
'.....kSk........','....kSk.........','..kkSk..........','.kFFk...........','.kFFFk..........','..kFk...........','...k............','................']);

// ---------- Rift Gates and the sky ----------
window.BOOK.add('portals', [
{title:'Making a Rift Gate', html:`
<h2>A way back, never a way in ${st('Built')}</h2>
<p>You can find Rift Gates in satellites, in the main stronghold’s portal room and in the Eyrie Vault. You can also craft one, but every part of the recipe asks something of the End or of a fight you have already won, so a crafted gate is always a way back to somewhere you have been.</p>
${tb(['Slot','Item','Why it is there'],[
[I('nw-crying','Crying Obsidian')+' ×4','Corners','The respawn anchor’s stone, already half a portal'],
[I('nw-shell','Shulker Shell')+' ×2','Top and bottom middle','Only End Cities give them'],
[I('nw-lodestone','Lodestone')+' ×2','Left and right','A fixed point to come home to'],
[I('nw-star','Nether Star'),'Centre','A Wither, killed']])}
<p>What comes out is one item, a whole pair. It stays one item until you place it. Placing it puts the <b>Anchor</b> into the world and hands you the <b>Tether</b>, the loose half, as an ordinary item you can carry, store, trade or lose.</p>
<p>A pearl thrown at an Anchor whose Tether is still loose does nothing. The pair is only a link when both halves stand somewhere. So the usual first trip goes like this: place the Anchor at home, carry the Tether out to wherever you want the far end, place it there, and from then on a pearl at either half takes you to the other.</p>
<h3>Things worth knowing</h3>
<ul><li>Whichever half you place first is the Anchor; the names only say which one stayed put.</li>
<li>Gates are blast-proof and pistons cannot move them. A diamond pickaxe can.</li>
<li>Frames take dye, so a wall of gates can be told apart at a glance.</li>
<li>Within the End a pair links straight away. To reach another dimension it must be tuned (a few pages on).</li></ul>`},
{title:'Crafting and placing', html:`
${film('network_craft','The recipe filling in, one pair coming out, the Anchor placed and the Tether handed back. A pearl at the Anchor does nothing until the Tether is placed too.')}`},
{title:'Moves and cracks', html:`
<h2>Every half wears out on its own ${st('Built')}</h2>
<p>A Rift Gate can be mined and carried as often as you like, but each half keeps count. Every placement after its first is a <b>move</b>, and moves show on the block as cracks, three stages, the way an anvil shows wear.</p>
${tb(['Moves','The block looks','What it means'],[
['0 to 1','Whole','A new half'],
['2 to 3','Lightly cracked','Stage one'],
['4 to 5','Cracked','Stage two'],
['6','Badly cracked','Stage three: mining it again breaks it'],
['Mined after 6','Broken Rift Gate','Unusable until mended']])}
<p>The count belongs to the half, not the pair. You can leave the Anchor at home for ever and carry the Tether from island to island; only the Tether wears. The limit of six is a config value.</p>
<p>A <b>Broken Rift Gate</b> is never destroyed. It is still that half of that pair, it still shows in the sky, and its partner still knows it. It simply will not take you anywhere until it is mended, at an XP Altar for sculk or at a First well’s Mender for a bottle of First Liquid. Either clears every crack and gives the half six fresh moves. A worn half that is still standing can also be left beside a First well, where its First take the wear off slowly, one move at a time (see The Mender).</p>
<p>Wear has one more cost. Each time anyone crosses there is a chance an Endermite climbs out of the residue where they left: 4% for a whole gate, and 6 points more for each crack stage. Killed by a player, an Endermite drops an Ender Pearl one time in five and, rarely, an Eye of Ender, so a worn gate is noisy as well as fragile.</p>
`},
{title:'One half’s life', html:`
${film('network_moves','One half carried across three islands. Moves are counted on the HUD; cracks deepen at two, four and six, and mining it after the sixth turns it into a Broken Rift Gate.')}`},
{title:'The XP Altar', html:`
<h2>Mending with sculk ${st('Built')}</h2>
<p>The XP Altar is the cheap way to mend a gate. Since Dec 18 it no longer generates (old worlds keep the altars they had), so you craft one: three Architectural Fragments round a Sculk Catalyst, on three Polished Void Slate. Use a Broken Rift Gate, or any worn half, on the altar. It reaches six blocks around itself, draws sculk from the nearest blocks first, and burns eight of them for one repair. Each spent block turns to plain deepslate, so an old altar is ringed with grey.</p>
<p>It mends worn tools, weapons and armour too: one sculk block for every 32 points of durability, as far as the sculk in reach goes.</p>
<p>The altar has no screen. If there is not enough sculk inside its reach it says so, for example “The altar needs more sculk nearby (3 of 8)”, and hands the gate back as it was. Sculk outside the six blocks is not counted, however close it looks.</p>
<h3>Growing sculk where there is none</h3>
<p>The Overworld rarely has sculk lying about near an altar. Bring <b>First Liquid</b> from a Void Well instead and pour a bottle on plain ground inside the altar’s reach. It soaks in and grows <b>Seeped Sculk</b> on eight connected, exposed blocks. A second bottle grows the patch on from the edge of the first.</p>
${tb(['Seeped Sculk','',''],[
['Grows on','Stone, earth, end stone and the like','Plain ground only'],
['Never on','Ores, anything you built, a respawn anchor','It will not eat your base'],
['Away from an altar','A poured bottle does nothing','No reach, no seep'],
['Counts for','The altar’s repairs','Not an End Respawn Anchor’s charges']])}
<p class="small">Altar cost, reach, seep per bottle and durability per sculk are config values (8, 6, 8 and 32).</p>`},
{title:'At the altar', html:`
${pfilm('network_altar','Pick a case: a full repair burning eight sculk, an altar that is three short, and Seeped Sculk grown from bottles of First Liquid.')}`},
{title:'The Mender', html:`
<h2>A First who mends gates ${st('Built')}</h2>
<p>Most First villages have a Mender among their two to five people. Bring it a Broken Rift Gate, or a worn half, with a bottle of First Liquid somewhere in your inventory, and use the gate on it.</p>
<p>The Mender stops, looks at you and makes the offering gesture. Sculk souls rise from it, there is the ring of an anvil, and the half in your hand is whole again with six fresh moves. One bottle of First Liquid is spent and you get the empty glass bottle back. Nothing else is taken and nothing opens.</p>
<p>If you have no First Liquid on you it tells you so in a line of text: “The Mender needs a bottle of First Liquid”. A Mender that is mourning, after an Echo Shard was offered at the well, is not listening and nothing happens until it is done.</p>
<h3>Left beside a well ${st('Built')}</h3>
<p>Since the First’s table was built, a worn half placed within 12 blocks of a well’s heart is mended where it stands: one move of wear off every five minutes, every two and a half with a Mender in the village, for free. The well must be heard (not gone quiet, not emptied by a shriek) and its First about.</p>
${tb(['','XP Altar','Mender','Beside a well'],[
['Where','Crafted (old worlds: the Overworld surface)','Most First wells','Within 12 blocks of a heart'],
['Costs','Eight sculk in six blocks','One First Liquid','Nothing but time'],
['How much','All wear, at once','All wear, at once','One move each 5 min (2.5 with a Mender)'],
['Broken gate','Yes, in hand','Yes, in hand','No: only a placed, worn half']])}
`},
{title:'At the Mender', html:`
${film('network_mender','A Broken Rift Gate brought to a village’s Mender, held over the well and handed back whole, with the bottle of First Liquid kept.')}`},
{title:'Tuning, material by material', html:`
<h2>What the Tuning Fork listens for ${st('Built')}</h2>
<p>A new pair links only within the End. To reach another dimension, stand by either placed half, hold the <b>Tuning Fork</b> in one hand and a dimension’s material in the other, and strike the half. The pair hums, the material is spent, and both halves are tuned at once.</p>
${tb(['Material','Tunes the pair to','Notes'],[
[I('debris','Ancient Debris'),'The Nether','Each half lands in the Nether at its own scaled spot'],
[I('diamond','Diamond'),'The Overworld','The usual base link'],
[I('eye','Eye of Ender'),'The End','Back to plain End use'],
[I('echo-shard','Echo Shard'),'The Dead Lattice','A private room of the pair’s own (see The void, death and respawn)'],
['Anything else','Nothing','The pair stays as it was']])}
<p>Retuning overwrites whatever was there before, so a pair can go from the Overworld to the Nether and back for the price of the materials.</p>
<p>Tuning is a property of the pair, not of the half you struck. Strike the Anchor at home and the Tether out in the Wastes is tuned the same moment, wherever it is.</p>
<h3>An empty hand</h3>
<p>Struck with nothing in the other hand, the fork does something else: it re-pairs orphans. That has its own page next.</p>`},
{title:'Tuning a pair', html:`
${pfilm('network_tune','Pick a material and watch the fork strike: the pair hums in that dimension’s colour, the material is spent, and the far half answers.')}`},
{title:'Orphans and re-pairing', html:`
<h2>Two orphans make a pair ${st('Built')}</h2>
<p>For re-pairing, an <b>orphan</b> is a placed half whose partner is not placed anywhere. The partner might be in a chest, in someone’s pocket, or gone for good: thrown into the void, burned, or severed by a recall. A pearl at an orphan does nothing, because there is nowhere for it to go. In the sky its light flickers while the partner is loose, and turns red once a partner that had stood somewhere is lost.</p>
<p>Two orphans can be joined. Place them side by side, hold the Tuning Fork with nothing in your other hand, and strike one of them. They ring together, “The two orphans ring as one pair”, and from then on they are a pair like any other.</p>
<ul><li>Their old pairs are dissolved. Any Tether still out there that belonged to either of them becomes a Severed Tether.</li>
<li>Each half keeps its own move count and cracks.</li>
<li>The new pair starts untuned, so it links only within the End until you tune it again.</li>
<li>If one of them had a Dead Lattice room, the room goes with the half you struck.</li>
<li>A chained pair, one still held by a living domain, cannot be re-paired.</li></ul>
<p>Re-pairing is what keeps a long game’s network from filling with dead ends. Lose a Tether and the Anchor at home is not wasted: find another orphan, carry one to the other, and strike.</p>
<p>With no orphan beside it, an empty-handed strike reads the half instead: “Still missing: …” lists what the link lacks (its chains, its other half, tuning and the material for it, or a half in the End), or “The fork rings clear: this gate is complete”.</p>
<p class="small">Recall, by contrast, keeps the Anchor and mints a fresh Tether, severing the old one. It is on the Homing Tether page.</p>`},
{title:'Re-pairing orphans', html:`
${film('network_orphan','A lost Tether leaves its Anchor an orphan, red in the sky. A second orphan is carried over, the fork is struck with an empty hand, and the two ring as one pair.')}`},
{title:'Pearls, leads and passengers', html:`
<h2>Who comes with you ${st('Built')}</h2>
<p>Throw an ender pearl at a lit gate and you go through to its partner, arriving just beside it. One pearl takes one player, and a gate will not take another pearl from you for a second.</p>
<h3>Leashed animals</h3>
<p>Animals on a lead within 10 blocks of you come too, one pearl each, taken from your inventory as you go. If you run short, the animals you could not pay for stay behind: their leads drop, and they wait where they were.</p>
<h3>Mobs on their own</h3>
<p>By default passive mobs that wander into a lit gate pass through by themselves and arrive beside the partner. They cannot pass again for five seconds, so a sheep does not bounce back and forth. Monsters do not, unless a server turns that on, and bosses never do.</p>
${tb(['Setting','Who walks through on their own'],[
['PASSIVE (default)','Animals and other non-monsters'],
['ALL','Everything but bosses'],
['NONE','Nothing; leashed mobs still follow their player']])}
<h3>Endermite residue</h3>
<p>Every trip has a chance of leaving an Endermite where you left, 4% at a whole gate and up to 22% at a badly cracked one. They chase thrown pearls within 16 blocks. Killed, one in five drops an Ender Pearl and a few drop an Eye of Ender. Pearls make trips, trips make mites, and mites give pearls back: the network feeds itself, a little.</p>`},
{title:'Through the gate', html:`
${pfilm('network_leash','Pick a case: two animals on leads paying a pearl each, a player one pearl short, sheep walking through by themselves, and Endermites climbing out of a worn gate.')}`},
{title:'How the sky fills in', html:`
<h2>A map that is there from the start ${st('Built')}</h2>
<p>The Overworld night sky shows every Rift Gate in the End, explored or not, the same for every player and seen from wherever they stand. A link nobody has lit yet is there too, as a dim, greyed point, so a new world’s sky already has the shape of the network. Playing lights it up.</p>
${tb(['A star','Looks','When'],[
['Satellite link, or your own pair','Small, white','Lit when its link is freed'],
['Eyrie link','Purple, a little larger','Lit with the cluster’s links'],
['Not lit yet','Dim and grey, in its own colour','A chained or untouched link'],
['Inside a living domain','Tinted grey','Until that domain’s dragon dies'],
['A half set in the Overworld','Tinted green','A pair tuned home, at its spot × 8'],
['An orphan','Tinted red','Its partner was placed once and is lost'],
['A loose partner','Flickers','While the other half is carried']])}
<p>Every gate is exactly one star, a plain glow that differs only in size, brightness and colour. Gates within 256 End blocks of each other share one star, 30% larger and brighter for each doubling of what it holds (it stops growing at 32). The merged star sits on its first gate, so it never moves as more join. An Eyrie, with a link to every satellite of its cluster, is always such a star.</p>
<p>Stars within 6,000 blocks of each other are joined by faint lines along their shortest tree, so a cluster’s satellites draw a constellation round its Eyrie.</p>
<p class="small">Tints rank orphan over Overworld over domain, so a merged star takes the strongest. The Sift’s pink is reserved; nothing in the game makes Sift lights yet. ${st('Planned')}</p>`},
{title:'A sky filling in', html:`
${film('network_skyfill','A season of play in one night: dormant links showing grey from the start, a Threshold Key waking one, the kill lighting the cluster, the Eyrie as one swollen star, a pair tuned home, a carried half flickering, and an orphan turning red.')}`},
{title:'Reading the sky', html:`
<h2>Eye, spyglass, First-sight ${st('Built')}</h2>
<p>By eye the lights are faint, at about a fifth of their full brightness, and reach about one cluster out: 32,000 End blocks from where you stand (your position × 8). A spyglass shows them clearly and further, out to 40,000, and the <b>Amethyst Spyglass</b> further still, 56,000. Every light fades over the last 30% of the range, so the horizon thins out instead of ending on a ring. Lights never move or swell when you zoom.</p>
<p>No plain glass names anything. Only a spyglass carrying <b>First-sight</b>, the Void enchantment the First give for a First Trinket, names the lights in view. Hold it within a degree and a half of one for a second (half a second with an Amethyst Spyglass) and you get its name and distance, and it is <b>aimed at</b> as your travel target for ten minutes.</p>
${tb(['','By eye','Spyglass','First-sight','Amethyst + First-sight'],[
['Reach','32,000','40,000','40,000','56,000'],
['Brightness','Faint','Clear','Clear','Clear'],
['Names','No','No','Yes','Yes'],
['Hold to aim','','','1 s','0.5 s'],
['Filter','','','','Sneak-use: all, satellites, Sift or Eyries']])}
<p>Once you have stood within 32 blocks of a light’s place, its name says what it is too: “Vaelthar: an Eyrie link, set in the Overworld”. Hold a First-sight spyglass on a light with a named Name Tag in the other hand and it takes that name for everyone; only someone who has visited, or an operator, may rename it.</p>
<p>Aiming is what the names are for. A Potion of Dimensional Phase drunk in the Overworld lands you at the aimed star in the End, and a Sealed First Liquid drunk in the End, or a First well stepped into, carries you there through the Lattice.</p>`},
{title:'Through a spyglass', html:`
${fig('network_spy','Stand in the Overworld at night. Switch glasses: by eye, a plain spyglass, one with First-sight, and an Amethyst Spyglass with First-sight (Filter cycles what it shows). Hold the view on a named light to aim at it. Left alone, the view tours the sky. The names here are examples; the game draws each from its gate’s seed.', `<button type="button" data-act="nwspy" data-k="eye">By eye</button><button type="button" data-act="nwspy" data-k="spy">Spyglass</button><button type="button" data-act="nwspy" data-k="fs">First-sight</button><button type="button" data-act="nwspy" data-k="ame">Amethyst</button><button type="button" data-act="nwfil">Filter</button>`, 'tall')}`},
{title:'Height is distance', html:`
<h2>Why near links sit high ${st('Built')}</h2>
<p>Direction in the sky is compass direction in the End. Height is distance: a light’s elevation is the angle whose tangent is 8,000 over its distance from your position × 8. A link right above where you would arrive is at the zenith, one 8,000 blocks off is halfway down the sky, and lights sink toward the horizon as they get further away.</p>
${tb(['End blocks away','Elevation','Seen'],[
['0','90° (zenith)','By eye'],
['8,000','45°','By eye'],
['16,000','27°','By eye'],
['32,000','14°','By eye: the edge (it fades from 22,400 on)'],
['40,000','11°','Through a spyglass'],
['56,000','8°','Through an Amethyst Spyglass'],
['Further','Below every horizon','Not drawn']])}
<p>Stars also grow a little with nearness: one overhead is larger and brighter than one at its halfway distance, and one near the horizon is smaller and dimmer.</p>
<p>All of this is worked out from your own position, so two players in different places see the same network from different angles, like two people in different towns looking at the same stars. The server sends each player the network about once a minute, and at once on every unlock, move or break.</p>
<p class="small">The Lattice Gates had their own, longer halfway distance and amber lights; they were cut on Dec 19 (PR 306), and so were their lights. Halfway distance, the three ranges, the fade, the merge and line distances are config values.</p>`},
{title:'Elevation by distance', html:`
${fig('network_elev','Slide a light from 100 to 1,000,000 End blocks away and watch it sink. Switch glasses to see where each one’s horizon falls and where the light fades out. Left alone, it sweeps by itself.', `<input type="range" data-act="nwdist" min="0" max="1000" value="500" aria-label="Distance"><button type="button" data-act="nwglass" data-k="eye">By eye</button><button type="button" data-act="nwglass" data-k="spy">Spyglass</button><button type="button" data-act="nwglass" data-k="ame">Amethyst Spyglass</button>`, 'tall')}`}
]);

// ---------- The First ----------
window.BOOK.add('first', [
{title:'The guided trip', html:`
<h2>Carried through the Lattice ${st('Built')}</h2>
<p>The Lattice Gates were cut on Dec 19 (PR 306). The Lattice itself stays, with two ways in. <b>Step into a full First well</b> (Dec 20, PR 325), as the First do, or drink a <b>Sealed First Liquid</b> anywhere in the End. Either carries you the way the First travel, whatever you look at, and you never steer.</p>
${tb(['Where it takes you','When'],[
['The star you last aimed at','You held a First-sight spyglass on it in the Overworld within the last ten minutes (the aim is used up)'],
['The well road: the standing well 768 to 3,072 blocks off closest to the way you face, within 35°; else the nearest well 768+ blocks off; never the well you last sank into (Dec 20, PR 326)','No star is aimed'],
['The nearest well out to 12,288 blocks (Dec 20)','A Sealed First Liquid with no road'],
['Nowhere, nothing spent','Outside the End, or no star and no well in reach']])}
<h3>Inside</h3>
<p>You float in a dark void with a faint field of fixed stars. There is no HUD, no hand, no hotbar, no mobs, no hunger and nobody else. Where you are bound is drawn as one amber constellation of four to seven stars, low on the horizon, glowing softly with its name under it. Since Dec 20 passing wells show too. High above the End’s origin, sixty thousand blocks up, hangs the Eye: a violet almond with a teal iris and a slit pupil. It never follows you or reacts, and about every forty seconds it blinks.</p>
${tb(['The trip','Default'],[
['Holding','2 seconds still under the constellations, counted once your game has drawn the Lattice'],
['Flying','One eased flight: 8 seconds, plus a quarter-second per 1,000 blocks, at most 16'],
['Arriving','At a well, on its rim 4 blocks out on the side you came from; at a star, on the nearest island surface (within 64 blocks), else a small obsidian platform at Y 49'],
['Leaving early','Hold crouch 3 seconds: a rising chime, and you step out where you went in. Only a crouch begun in the Lattice counts']])}
<p>48,000 End blocks take 18 seconds, hold and all. The bottle is spent going in; sneak-use unseals it into four First Liquid instead. A well’s liquid goes with you, and the well stands dry for a day.</p>`},
{title:'A guided trip', html:`
${film('network_flight','From inside: a Sealed First Liquid drunk (stepping into a First well opens the same trip), the 2-second hold, the void, the one amber constellation you are bound for, the Eye blinking far above, the cruise whatever you look at, the arrival, and a second trip left early by crouching for three seconds.')}`},
{title:'The road, from inside', html:`
<h2>Passing wells and turning aside ${st('Built')}</h2>
<p>Since Dec 20 (PR 333) the ride shows the road it takes, through sky drawing, sounds and action-bar lines only.</p>
${tb(['What you see','Default'],[
['Passing wells','Standing wells within 1,200 blocks of where you are, refreshed every 10 ticks, at most 24: small dim teal figures of 2 or 3 stars, a quarter the bound figure’s size, at most 20° up'],
['The far end’s signs','Within 384 blocks of it: an End City violet, a Keeper’s hold amber, a quarry deep red, a living domain gold. At most 4 structure starts confirmed, a miss never shown. “First Margin well, by an End City”'],
['Turning aside','Gaze within 6° of a passing well for 10 ticks: it lights, “Jump to come out at this well”. A jump (a rise of 0.4 over the cell’s floor) starts a new leg from where you are, with no new hold. A picked well stays picked 10 ticks after the gaze slips off'],
['Never','A well within 48 blocks of where the trip began or where it is bound, or one farther than where you are bound. At most 2 a trip; no well drained']])}
<p class="small">Config <code>latticeSky</code>: <code>wellRange</code>, <code>maxWells</code>, <code>wellRefreshTicks</code>, <code>glimpseRange</code>, <code>glimpseChecks</code>, <code>divertCone</code>, <code>divertLookTicks</code>, <code>divertGraceTicks</code>, <code>divertRise</code>, <code>divertsPerTrip</code>, <code>divertClear</code>. The parking cell is 3 blocks high so a jump can rise that far. Crouch-to-leave still goes back where the trip began. The film is in Where it stands.</p>`},
{title:'The well is the way in', html:`
<h2>The well is the way in ${st('Built')}</h2>
<p>The First rise out of their wells and sink back into them, and since Dec 20 (PR 325) so can you. Stand in a full well’s liquid, or on its Heart (not the rim), and you sink for 30 ticks, a second and a half: sculk souls rise, the well sounds, you are held slow, and the action bar names the way. Crouch or step out and it stops and starts over, so it never happens by accident. Players only, and only in the End.</p>
<p>The liquid now looks like a way in: it gives underfoot, so you stand shin-deep in it, it is an animated dark teal with glints, and now and then a mote lifts off it.</p>
${tb(['Rule','How it plays'],[
['The cost','The liquid goes with you: the well stands dry until it refills over a day. A dry well takes no one and says it must refill. An overflowing (supercharged) well stays full'],
['The First','They don’t count it as a draining: they travel the same way, and only a bottle is taking'],
['Bounces','No well takes you again within 10 seconds of an entry or of coming out of the Lattice'],
['Where to','A star you locked through First-sight (the lock is spent); else the well road'],
['Landing','At a well, on its rim 4 blocks out on the side you came from, never in its liquid']])}
<h3>The well road (PR 326)</h3>
<p>Among the standing wells 768 to 3,072 blocks off, the road takes the one closest to the way you face, within 35° either side. With none in that fan it takes the nearest well past 768 blocks in any direction, and with none of those the nearest well at all. It never takes the well you last sank into unless that is the only one, so a return trip never leads straight back. The target is picked on the first tick of the sinking and held: step out and turn to pick again. The action bar says it plainly, “The well pulls you east, about 1,240 blocks”, and each puff of souls leans that way. An unaimed Sealed First Liquid follows the same road from where you drink it and says where it is going in one chat line.</p>
<p class="small">A well can’t be used twice in a day, so a string of wells is a one-way road each day: that is how “it cannot sustain them” plays out. Advancement: Into the Well.</p>`},
{title:'The Wayfinder', html:`
<h2>A guide to the next well ${st('Built')}</h2>
<p>Most villages have a <b>Wayfinder</b>, and every Wayfinder stone (crying obsidian over a purpur pillar on obsidian, an End Rod on top) turns its rod toward the nearest First well, ignoring any within 96 blocks so one built by a well points on to the next. Use the stone and it tells you: “The rod swings east: a First well 1,240 blocks that way”. Even without trading you can read a direction off it.</p>
<p>Give the Wayfinder a <b>Bottled Void Mote</b>, in the End. It takes the mote and gives you the empty bottle back, then sets off toward the next well within 4,096 blocks, never its own, and you follow. If there is none it flickers and says “The Wayfinder knows no other well within reach”, and keeps the mote unspent.</p>
<h3>On the way</h3>
<ul><li>It walks the First’s way, limbs first, in long strides.</li>
<li>Where there is void to cross it phases over, as long as you are close.</li>
<li>If you fall more than 14 blocks behind it stops, turns and waits. Cross a gap however you like: bridge it, pearl it or ride.</li>
<li>It never walks or phases into a living domain; a domain in the way ends the walk.</li></ul>
<h3>Arriving, or giving up</h3>
<p>At the well a chime sounds and you see “The Wayfinder has brought you to another well”. Then it phases home. If you leave it more than 96 blocks behind, or the walk runs past two in-game days, it gives up and goes home too.</p>
<p>The other ways to find a well: every arrival court’s Wayfinder stone, a <b>Drifting Ender Eye</b> (thrown, it drifts toward the nearest well and comes back to you), and the well road itself (since Dec 20 the eye looks out to 12,288 blocks and says when the First are far): step into a well, or drink a Sealed First Liquid with no star aimed, and it says which way and how far it is taking you.</p>`},
{title:'Walking with a Wayfinder', html:`
${film('network_wayfinder','A mote handed over, the walk, a hop across the void, a wait while the player builds a bridge, a second hop, the chime at the next well, and the Wayfinder phasing home.')}`},
{title:'Every offering', html:`
<h2>What the well answers ${st('Built')}</h2>
<p>Throw an item into a Void Well with one of the First within 24 blocks and the Wellkeeper at it, and the First answer. Only what a player throws counts; hoppers and droppers get nothing. One item of a stack is taken and the rest floats back. The rarer answer comes one time in five.</p>
${tb(['Offering','Usually','Rarer'],[
[I('debris','Ancient Debris'),'First Liquid','A Drifting Ender Eye'],
[I('nw-star','Nether Star'),'Three First Liquid','An uncharged End Respawn Anchor'],
[I('nw-netherite','Netherite Ingot or Scrap'),'An Architectural Fragment','A Drifting Ender Eye'],
[I('nw-skull','Wither Skeleton Skull'),'An Architectural Fragment','First Liquid'],
[I('nw-heart-sea','Heart of the Sea'),'Sealed First Liquid','A Drifting Ender Eye'],
[I('nw-xp','Bottle o’ Enchanting'),'Nothing','First Liquid (25%), then bottles are refused for a day'],
[I('echo-shard','Echo Shard'),'They mourn for ten seconds','The shard comes back'],
['Anything else','Floats back out','']])}
<p>One accepted offering in twenty brings nothing at all, and that chance shrinks as the First warm to you. The End’s own things have a table of their own two pages on, and the First’s mood after that.</p>`},
{title:'At the well', html:`
${pfilm('network_offer','Pick an offering and throw it in. Gifts rise out of the well; an Echo Shard brings mourning, coral a welcome or a recoil, and dirt simply floats back.')}`},
{title:'The End’s own offerings', html:`
<h2>What the End gives back ${st('Built')}</h2>
<p>Since the First’s table was built, the End’s own things are worth bringing to a well too.</p>
${tb(['Offering','Usually','Rarer'],[
[I('dragon-scale','Dragon Scale'),'An Architectural Fragment (4 a day)','A First Trinket (10%)'],
[I('hoard-crystal','Hoard Crystal'),'Three First Liquid; the catalyst blooms (3 a day per well since Dec 20; the rest float back)','Sealed First Liquid (25%)'],
[I('nw-shelf-crystal','Shelf Crystal Cluster'),'A Bottled Void Mote (6 a day per well since Dec 20)','A Drifting Ender Eye (15%)'],
[I('nw-end-crystal','End Crystal'),'First Liquid','Sealed First Liquid (20%)'],
[I('eye','Eye of Ender'),'Nothing','A Drifting Ender Eye (15%)'],
[I('nw-fragment','Architectural Fragment'),'Nothing; warmer for 2 minutes (16 a day)','A First Trinket (3%)'],
[I('wyrm-scale','Small End things'),'Nothing; warmer for 2 minutes','A Bottled Void Mote (5%)'],
[I('bleached-fan','Bleached coral'),'Taken; kinder for half a day',''],
[I('coral-fan','Living coral, Breathbloom, Pinstone'),'They recoil; cooler for half a day','It floats back']])}
<p>Small End things are a tag: a Wyrm Scale, Breath Gel, a fillet, a shell and the like. Another small gift refreshes the warmth rather than adding to it, and so does another fragment.</p>
<p>A Hoard Crystal’s XP is spent on the village’s sculk catalyst (40 charge), so it feeds the well’s sculk as well as you.</p>`},
{title:'What sways the First', html:`
<h2>Generosity, from −1 to 1 ${st('Built')}</h2>
<p>Every well keeps a mood toward you, its generosity. It moves the rarer answer’s chance by up to fifteen points either way, and shrinks the one-in-twenty chance of nothing as it rises. Everything below adds up and is clamped to −1 and 1: it tilts the odds, it never buys an answer.</p>
${tb(['What','Sway','How long'],[
['Overworld night','+0.3','While it is night'],
['Full moon (new moon)','+0.2 (−0.2)','That night'],
['An Elder in the village','+0.3','Always'],
['A First Trinket in your inventory','+0.5','While you carry it'],
['A Bottled Void Mote released by the well','+0.25','Two minutes'],
['A small End gift','+0.15','Two minutes'],
['An Architectural Fragment given back','+0.1','Two minutes'],
['Bleached coral','+0.25','Half a day'],
['Living coral or a Breathbloom','−0.4','Half a day'],
['A goat horn','−0.3 to +0.4','Two minutes; the last horn counts'],
['Note blocks','Up to ±0.3','A minute after the last note'],
['A jukebox (the disc Lattice)','+0.2 (+0.4)','While it plays'],
['An Aberrant laid to rest where they saw','+0.4','A day'],
['Each draining remembered','−0.15','Three days']])}
<p>The kind ones mostly come from the End itself: things a domain gave up, the First’s own stone handed back, one of their lost ones put to rest. The unkind ones come from the dragons’ life and from taking too much.</p>`},
{title:'Horns, notes and music', html:`
<h2>The First listen ${st('Built')}</h2>
<p>Sound within 24 blocks of a well’s heart reaches its First. When they hear a horn, a note block or a jukebox start, they stop, stand still and face it for three seconds, then carry on.</p>
<h3>Goat horns</h3>
${tb(['Horn','Sway'],[['Dream','+0.4'],['Yearn','+0.35'],['Sing','+0.3'],['Feel','+0.25'],['Ponder','+0.2'],['Seek','+0.1'],['Admire','−0.15: they flicker back'],['Call','−0.3: they flicker back']])}
<p>Only the last horn heard counts, for two minutes: Dream ten times is no better than once, and a Call afterwards undoes it.</p>
<h3>Note blocks</h3>
<p>The First’s note is F♯, the note block’s lowest. Notes in tune with it, the unison and the fifth (C♯), add 0.04 each; fourths and thirds half that; a semitone or the tritone against it (C) takes 0.04 away. Notes build up to 0.3 either way and are forgotten a minute after the last one. A slow tune of F♯ and C♯ is the kindest thing a redstone player can build by a well.</p>
<h3>Jukeboxes</h3>
<p>Any disc playing warms them by 0.2 while it plays and five seconds after. The mod’s own disc, <b>Lattice</b>, a song of their own sky, warms them by 0.4.</p>
<p class="small">Range, every sway, how long each lasts and how long they stand listening are config values in firstTable.</p>`},
{title:'The First’s table', html:`
${pfilm('network_table','Pick one: goat horns and the generosity meter, note blocks in and out of tune with F♯, a jukebox playing Lattice, an Aberrant laid to rest where the First can see, and a worn Rift Gate mended beside the well.')}`},
{title:'Aberrants and worn gates', html:`
<h2>Two things the First do for you ${st('Built')}</h2>
<h3>An Aberrant laid to rest</h3>
<p>An Aberrant Enderman is one of the First that a living domain took back. They mourn it in silence, then hunt it; it is the only thing they ever attack. Kill one yourself within 32 blocks of one of the First who can see it, and:</p>
<ul><li>they turn and bow toward where it fell, the Mourner longest;</li>
<li>half the time it leaves an Echo Shard, what a First leaves when it fades;</li>
<li>every well whose First saw it is kinder to you for a whole day, +0.4.</li></ul>
<p>Aberrants are no easy kill (they blink-strike and shriek Darkness; see the bestiary), which is why the credit is large and lasts.</p>
<h3>A worn gate left by a well</h3>
<p>Place a worn Rift Gate half within 12 blocks of a well’s heart and its First mend it where it stands. Every five minutes one move of wear comes off, with sculk souls and a soft bloom, until it is whole. With a Mender in the village it is every two and a half minutes. Nothing is spent.</p>
<p>It only works while the well is heard: not gone quiet after losing its Wellkeeper, not emptied by a shriek, and with its First about. A Broken Rift Gate cannot be placed, so it still needs the altar or a Mender’s hand. But a Tether you carry from island to island can be rested at a friendly well between trips, and come away whole.</p>
<p class="small">Credit radius, sway, duration and shard chance, and the mend interval and radius, are config values (32, 0.4, a day, 0.5; 6,000 ticks, 12).</p>`},
{title:'A Peeled comes home', html:`
<h2>One more of the First ${st('Built')}</h2>
<p>The Peeled are Endermen unwinding back toward what they used to be: rare, far out in the Wastes (at least 128 blocks from any well), now and then in a domain or the Overworld. Hold a Peeled’s eyes for three seconds and it looks back, frozen, then attacks. Put it on a lead instead and walk it home.</p>
<p>Lead it within three blocks of a village’s Void Well and it steps in. The First gather and turn to watch. Two things follow:</p>
<ul><li><b>The well supercharges.</b> For five minutes it gives six bottles of First Liquid without emptying. That is what you get.</li>
<li><b>A First steps out.</b> Two seconds later a full-grown First rises out of the well with the First’s arrival, the well’s portal sound and its light. That is what the End gets.</li></ul>
<p>The new First takes the village’s next role the way any new one does (Wellkeeper first, then the role pool), except that it never becomes an Elder, so leading Peeled in is not a way to farm generous offerings. It joins for good: counted in the village’s number, kept as a member, never despawned.</p>
${tb(['A village and its Peeled','Default'],[
['Steps in within','3 blocks of the well'],
['Supercharge','5 minutes, 6 bottles'],
['Village ceiling','8 First: at it, the well still supercharges but nothing steps out'],
['Empty or quiet village','Takes no Peeled at all']])}
<p>So a village that lost members can be rebuilt, one Peeled at a time. A restored Hollow still joins too, ceiling or not. And a Custodian left in its tower after its domain dies walks out a Peeled once the city decays: the longest way home in the End.</p>`},
{title:'Into the well', html:`
${film('network_peeled','A Peeled led on a lead to a well, stepping in, the well supercharging, a new First rising out and joining; then a village at its ceiling of eight, where the well supercharges and nothing comes out.')}`},
{title:'A First in the Overworld', html:`
<h2>Pilgrims at night ${st('Built')}</h2>
<p>Some of the First fled the dragons to the Deep Dark and built the Ancient Cities. They still come back to look. Rarely, at night, a lone First comes up on the Overworld surface near one of three places:</p>
${tb(['Near','Within'],[['An Ancient City’s middle','96 blocks across'],['A lit Threshold Stronghold portal','64 blocks across'],['An Ender Relay','48 blocks']])}
<p>Each player gets one roll every five minutes, a 4% chance, and never two visitors within 128 blocks of each other. It appears 16 to 32 blocks from you.</p>
<h3>What it does</h3>
<ul><li>It walks slowly, at about six tenths of a First’s pace, toward the nearest sculk within 8 blocks or the place it came to, and stays once within 4 blocks.</li>
<li>About every twenty seconds it stops for five and stands looking up at the sky.</li>
<li>Mobs take no notice of it and its steps wake no sculk sensor. It has a faint sculk tint, no role, and no village counts it.</li>
<li>Hand it a First Trinket and it gives a gift, once: a Diamond, Emeralds, Ender Pearls, a Golden Apple, Bottles o’ Enchanting, End Rods, a Sealed First Liquid or a Fragment.</li></ul>
<h3>How it leaves</h3>
<p>It stays a day at most, and fades at sunrise if it stands under the open sky: a five-second dissolve that leaves one Echo Shard and a little sculk, about half the ground within two blocks. Hurt it and it simply blinks away, leaving nothing. Wander more than 96 blocks off and it may go too, unless it wears a name tag.</p>
`},
{title:'A pilgrim’s night', html:`
${pfilm('network_pilgrim','Pick one: a night visit by an Ender Relay, with a zombie walking past and a sculk sensor kept silent; a First Trinket handed over for one gift; the fade at sunrise; and a visitor struck, gone with nothing left.')}`},
{title:'The Well Heart’s shriek', html:`
<h2>Striking the Heart ${st('Built')}</h2>
<p>At the centre of every well sits the <b>Well Heart</b>. It cannot be mined, pushed or blown up, it refills the well over a day, and it keeps the village’s count of its people.</p>
<p>Strike it and it shrieks, a pulse like a warden’s. Three things happen at once:</p>
<ul><li>You are given ten seconds of <b>Darkness</b>.</li>
<li>You are phased about 32 blocks away from the well, unharmed. Nothing is taken from you.</li>
<li>Every First of the village is gone, the Wellkeeper with them.</li></ul>
<p>They stay gone until the next morning in the Overworld. Then they come back, the same number as before, and take up their roles again. The village was not destroyed; it was simply not there for a night.</p>
<p>That makes the shriek a deterrent rather than a fight. There is nothing to win by hitting the Heart, and the cost is a whole night of no offerings, no Mender, no Wayfinder and no cloud bottling while the First are away.</p>
<h3>Why it phases you</h3>
<p>The First do not fight. The only thing they ever attack is an Aberrant Enderman, one of their own the domain took back. The Heart’s answer to violence is to put distance between it and you, which is the First’s answer to most things.</p>
${tb(['The shriek','Default'],[['Darkness','200 ticks (10 seconds)'],['Phased','About 32 blocks'],['The First return','Next Overworld morning'],['Village size afterwards','Unchanged']])}`},
{title:'The shriek', html:`
${film('network_shriek','The Heart struck: rings of sound, ten seconds of Darkness, the attacker phased across the island, and the village empty until the Overworld clock reaches morning.')}`},
{title:'Draining or bottling', html:`
<h2>Two ways to take First Liquid ${st('Built')}</h2>
<p>A Void Well holds First Liquid, and there are two ways to get it out. They are very different.</p>
<h3>Draining the well</h3>
<p>Use a glass bottle on the well itself and you take all of it, in one bottle. The surface goes dark and the Heart refills it over one in-game day. The village remembers. Each remembered draining makes offerings meaner (−0.15 of mood each) and is forgotten only after three days.</p>
${tb(['Drainings remembered','What the village does'],[
['1','Nothing you can see; offerings a little meaner'],
['2','The First drift toward whoever is near: they insist'],
['4 and more','Each further draining costs the village one First for good. It phases out and does not come back.'],
['Who goes','Never the Wellkeeper while another could go']])}
<h3>Bottling the cloud</h3>
<p>A thin cloud hangs round the well, out to five blocks. Wave a glass bottle through it, one pass a second, and eight passes fill a bottle with First Liquid. The well is left whole and nobody minds.</p>
<p>The cloud holds two bottles at most and gathers one again every half day. A busy player will find it thin, and the last bottle stays one pass short until the cloud thickens again.</p>
<p>So the cloud is slow, steady and free, and draining is fast and expensive. A village you drain week after week ends up smaller, with a Wellkeeper alone at a well that still refills.</p>
<p class="small">Refill time, drain memory, the insistent and shrinking thresholds, cloud radius, capacity and regrowth are config values.</p>`},
{title:'The well', html:`
${pfilm('network_well','Pick one: draining the well in one bottle and watching it refill, bottling the thin cloud pass by pass, and a village drained again and again until it gets smaller.')}`},
{title:'How the First move', html:`
<h2>Limbs first, body late ${st('Built')}</h2>
<p>A First walks in strides. Its limbs reach ahead first, slowly, for about a second, and then the body follows fast, in a third of a second, as if it arrived late. Between strides it flickers out of phase for a moment. Nothing about it is quick and none of it is hostile.</p>
<h3>Standing in thought</h3>
<p>Between walks a First stands considering, about twelve seconds on average. Sometimes it listens, head turned to something you cannot hear. They are old enough that you do not register as a threat, so you can walk right up to one and it carries on.</p>
<h3>Sculk trails</h3>
<p>The First are the only thing in the End that grows sculk. Now and then, where one steps, it leaves sculk behind: mostly veins, sometimes whole blocks. Their paths show as faint sculk lines between the well, the shelters and the tears.</p>
<h3>Hurt</h3>
<p>Hit a First and it does not fight back. It flinches, flickers and reappears somewhere up to 16 blocks away, then keeps its distance and carries on.</p>
<h3>The pull of a tear</h3>
<p>Dimensional Tears pull at them. About one wander in three heads for a tear within 32 blocks, so tears gather First, and Void Motes gather at tears. A tear in the Wastes is a good sign a village is near.</p>
<h3>Pinstone</h3>
<p>Stability is what unmade them. A First will not walk within six blocks of Pinstone; one caught inside stops flickering and leaves by the shortest way.</p>`},
{title:'Watching the First', html:`
${pfilm('network_firststep','Pick one: the stretch-phase walk with its sculk trail, a First standing in thought, a hurt First phasing away, and the pull of a Dimensional Tear.')}`},
{title:'The Gatherer', html:`
<h2>Stray experience, brought home ${st('Built')}</h2>
<p>A village with a <b>Gatherer</b> slowly cleans up after the players around it. The Gatherer walks out to stray experience orbs within 32 blocks of its well, takes each into its hands, carries it home glowing, and pours it into the well.</p>
<p>It is careful about what counts as stray:</p>
<ul><li>An orb must have lain for two minutes.</li>
<li>No player can be within 8 blocks of it; orbs near a player are theirs.</li>
<li>Nothing inside a living domain.</li>
<li>Never a player’s death drop.</li></ul>
<p>What it brings is the well’s gift back to the village. You will notice it most in one place: a well fed by a Gatherer rests only half as long after answering a Bottle o’ Enchanting, half a day instead of a whole one, before it will take bottles again.</p>
<p>The Gatherer is also the clearest example of how the First treat experience. To players it is a currency; to the First it is energy that belongs in the well, and they collect what everyone else leaves lying about.</p>
${tb(['Gatherer','Default'],[['Search radius','32 blocks from the well'],['Orb must be at least','2 minutes old'],['Keeps away from players','8 blocks'],['Effect on the well','Bottle o’ Enchanting refusal halved']])}`},
{title:'The Gatherer at work', html:`
${film('network_gatherer','The Gatherer walks out to a stray orb, carries it home glowing and pours it into the well, while ignoring an orb near a player and a death drop.')}`}
]);

// ---------- The void and the Dead Lattice ----------
window.BOOK.add('void', [
{title:'The Dead Lattice, closer', html:`
<h2>Cold rooms of the First ${st('Built')}</h2>
<p>Every Ancient City has a great frame in its centre, and the mod leaves it alone. Under it, in a side bay of the lower hall, it adds the First’s <b>small frame</b>: reinforced deepslate round a doorway one wide and two tall. Only cities made after the mod is added have one. Stand in it for a second (a <b>Cold Doorway</b>) and you step through.</p>
<h3>A city’s room</h3>
<p>Each frame leads to that city’s own room, and you arrive just inside its one door. The room is nine blocks wide, seventeen long and five high, in deepslate brick, with two soul lanterns and a little sculk that never spreads. On the far wall is one of three murals: they leave by the frame, a dragon over the island, one kneels at the well. Under it stands a Cracked Vault that opens once for each player, by hand, with no screen: sculk, candles, bones, maybe an Echo Shard, often chorus, void tears or nether wart, and one time in eight or so a Potion of Dimensional Phase. The door takes you back out beside the city’s frame.</p>
<h3>A pair’s room</h3>
<p>Tune a Rift Gate pair with an Echo Shard and a pearl at either half, in the End, takes you into a private room of the pair’s own, built the first time anyone goes in. It has a door in each end wall, each leading back out to its own half, so the room also joins the two. It keeps what you leave in it.</p>
<h3>Shifting out</h3>
<p>A pocket counts as End-tier but has no place of its own in the End, so a Potion of Dimensional Phase drunk inside measures from where you came in. Up fizzles. Sneaking, you shift down as if from the End above that spot: in by a half at End 48,000, −16,000, out at Overworld 6,000, −2,000; in by a city’s frame, out near the city.</p>
<p class="small">Framing a Dimensional Tear in Crying Obsidian no longer opens a pocket: tear pockets were cut with the Lattice Gates (PR 306), since a city’s frame opens the same rooms for free.</p>`},
{title:'Inside the Dead Lattice', html:`
${pfilm('network_dead','Pick one: an Ancient City’s small frame and its room, mural and Cracked Vault; an Echo-tuned pair’s private room joining its two halves; and a Potion of Dimensional Phase drunk inside a pocket.')}`},
{title:'The void-tear ocean', html:`
<h2>An ocean, not a death ${st('Built')}</h2>
<p>Below the islands lies the void-tear sea, its surface at Y −56. Step off an edge and you fall into it. It is not a death: the tears carry you to the Overworld at your End position divided by eight, and you come up on the surface. Your items come with you and nothing is spent.</p>
<p>That landing is the whole price. From End 48,000, −16,000 you arrive at Overworld 6,000, −2,000, a long way from a base at 200, 150, and the walk back is what you lose.</p>
<h3>Who crosses it</h3>
<ul><li>A rider on a <b>large Void Drifter</b> is carried over the tears untouched, as long as their head stays above the surface.</li>
<li>A rider on a small Drifter sits under the surface: head under, taken home like anyone on foot.</li>
<li>Any other mount that wanders in carries its riders down with it, even with their feet dry.</li></ul>
<h3>Shallow seeps</h3>
<p>A Decaying City’s floor seeps void tears in places, one block deep over solid purpur. A pool like that is only wet: there is nothing under it to fall into. Where the floor has fallen away over open void, the tears take you as usual.</p>
<h3>Anchored things</h3>
<p>An item smithed with the <b>Anchored</b> upgrade is never lost to the void. Dropped in, it sinks, then rises back through the tears at a little over a block a second and floats on the surface where you can pick it up. In the End it never despawns.</p>
<p class="small">Void tears can be bottled only in the End; drunk, a bottle sends you to your spawn point at once.</p>`},
{title:'Falling and floating', html:`
${pfilm('network_fall','Pick one: falling into the void and coming up in the Overworld, riding a Drifter over the tears, a shallow seep in a Decaying City, and an Anchored sword rising back to the surface.')}`}
]);

// ---------- Respawn and potions ----------
window.BOOK.add('potions', [
{title:'The anchor in use', html:`
<h2>Charges pay for a death ${st('Built')}</h2>
<p>Use an End Respawn Anchor with an empty hand to wake there. It is a respawn point in any dimension and never explodes. Setting it never touches the sleep timer, so phantoms still come.</p>
<p>Its charges do not pay for waking. They pay for a death. It holds four.</p>
${tb(['Fuel','Gives'],[
['Sculk','One charge a block (Seeped Sculk does not count)'],
['Sneak, empty hand','One charge for 100 experience points'],
[I('first-liquid','First Liquid')+' or '+I('mote','Bottled Void Mote'),'One charge for four bottles; the glass comes back'],
[I('nw-sealed','Sealed First Liquid'),'Fills it at once']])}
<h3>Dying with it charged</h3>
<p>Die anywhere with a charged anchor as your spawn and everything you carried is returned to the anchor, not dropped where you fell. Every charge is spent at once, with the anchor’s depleting sound, and you wake beside your things. They wait there and do not despawn. A grave mod or other handler that keeps your drops wins; the anchor steps aside.</p>
<p>An uncharged anchor protects nothing. You wake there and walk back for your things like anyone else.</p>
<h3>A panic escape</h3>
<p>Far from home and in trouble, drink a bottle of void tears. It sends you to your spawn point, the anchor, at once. It is not a death: nothing is dropped and the anchor keeps every charge.</p>
<p class="small">About a third of First wells (35%) have an anchor at their edge, and the well sometimes answers a Nether Star with one.</p>`},
{title:'Charging and dying', html:`
${pfilm('network_anchor','Pick one: charging the anchor with sculk, XP and First Liquid; dying far off with it charged; dying with it empty; and a bottle of void tears drunk in a hurry.')}`},
{title:'At the brewing stand', html:`
<h2>Every chain, step by step ${st('Built')}</h2>
${tb(['Chain','Steps'],[
['Dimensional Phase','Water + Nether Wart → Awkward; + Chorus Fruit → Shifting; + void tears → Phase'],
['Spatial Anchoring','Awkward + Stabilised Chorus Fruit → Shifting (Anchored); + void tears → Phase (Anchored); + Dragon’s Breath → Phase (Charged); + First Liquid or Sealed First Liquid → Spatial Anchoring'],
['Ascent','Awkward + Phantom Membrane (or a Wyrm Scale) → Slow Falling; + Phantom Membrane → Ascent, 1:30'],
['Ascent’s charges','+ Sugar → 0:45; + Glowstone → 3:00; + Amethyst Shard → 4:30; that + Coral Dust → 6:00'],
['Drifting and Weight','Leaping + Shelf Crystal → Drifting 3:00; + Redstone → 8:00; + Glowstone → Drifting II 1:30; + Fermented Spider Eye → Weight'],
['Forms','+ Gunpowder → splash; + Dragon’s Breath → lingering; lingering round eight arrows → tipped arrows']])}
<p>The Anchoring chain is the End’s history in four steps with no text: a domain (the chorus that only grows there), the void, a dragon and the First.</p>
<p>Phase has no charges any more (Dec 18). Old half, double and triple Phase potions load as plain Phase. You aim it at a star through a First-sight spyglass instead. Charges stay for Ascent, where they stretch only how long it lasts, never how high it lifts.</p>
<p>A Wyrm Scale on Awkward makes Slow Falling too, so Ascent is renewable without phantoms.</p>`},
{title:'Brewing', html:`
${pfilm('network_brew','Pick a chain and watch the stand work through it: Dimensional Phase, Ascent’s charges, Spatial Anchoring, Ascent, Drifting and Weight, and the splash, lingering and arrow forms.')}`},
{title:'Up, down and Anchoring', html:`
<h2>The dimension ladder ${st('Built')}</h2>
<p>The Nether, the Overworld and the End are three rungs, eight times apart. A Potion of Dimensional Phase drunk normally takes you one rung up and multiplies your X and Z by eight; drunk sneaking, one rung down and divides them. Up from the End or down from the Nether there is nothing, so the potion fizzles with smoke and a hiss and is spent.</p>
${tb(['From','Phase up','Phase down (sneaking)'],[
['Nether 125','Overworld 1,000','Fizzles'],
['Overworld 1,000','End 8,000','Nether 125'],
['End 8,000','Fizzles','Overworld 1,000'],
['End 200,000','Fizzles','Overworld 25,000']])}
<p>Drunk in the Overworld with a star aimed through a First-sight spyglass, Phase lands you at that star instead of at ×8.</p>
<p>The Potion of <b>Spatial Anchoring</b> shifts one rung the same way but keeps X and Z. That is its whole point: a locked star and a First well (or a Sealed First Liquid) carry you 200,000 blocks across the End in seconds, and Anchoring down from there lands you at Overworld 200,000, not 25,000. Walking that would take about thirteen hours.</p>
<p>Each Phase or Anchoring jump has a 10% chance of leaving an Endermite where you left.</p>`},
{title:'The ladder', html:`
${film('network_shift','On a log scale, where every ×8 is the same step: up and down the ladder by Phase, two fizzles at the ends, a Lattice trip out to End 200,000, and Spatial Anchoring keeping X and Z on the way down.')}`},
{title:'Ascent in flight', html:`
<h2>Wings above the clouds ${st('Built')}</h2>
<p>Drink a Potion of Ascent and a hidden Levitation lifts you about thirty blocks a second to the cloud layer plus forty: Y 232 in the Overworld, where vanilla’s clouds sit at 192. At the top phantom wings open on your back. They use the same flag an elytra does, so your chestplate stays on. Glide; there is no fall damage while it lasts.</p>
<p>When it runs out in the air, Slow Falling takes over for up to a minute and ends the moment you touch down.</p>
${tb(['Where','What happens'],[
['Under a roof','The launch climbs until it hits, gives up after a second without climbing; you still get the wings'],
['The Nether','It has a ceiling, so no launch at all: wings at once and no fall damage'],
['Over a living domain','The cloud layer is the breath tide, which rises and falls; you go to wherever it is now, plus forty'],
['Above a domain’s clouds','No Chain Post can ground you; drop below within a post’s reach and grounding returns']])}
<p>That last row is what the potion is for in the End: it is the way over a domain whose posts would otherwise pull every flier down.</p>
<p class="small">Duration 1,800 ticks, height above the clouds, lift, stall and landing times are config values.</p>`},
{title:'Four flights', html:`
${pfilm('network_ascent','Pick one: launching from a field to Y 232 and gliding down, a launch under a roof, Ascent in the Nether, and rising above a domain’s breath tide where no Chain Post reaches.')}`},
{title:'Only you', html:`
<h2>Your own potion moves you, and only you ${st('Built')}</h2>
<p>Dimensional Phase and Ascent move only whoever drank, threw or shot them. That rule closes a door that would otherwise be wide open: nothing in the mod can send another player or a mob across dimensions.</p>
<ul><li><b>Splash.</b> Throw one at your own feet with a friend and a mob beside you. It shifts you. They are splashed and stay exactly where they were.</li>
<li><b>Lingering.</b> A lingering cloud of Phase left by you does nothing to a mob or a friend who walks through it. You step in, and it shifts you.</li>
<li><b>Arrows.</b> Shoot an Arrow of Dimensional Phase at a mob and it takes the arrow and nothing else. Shoot one straight up and let it come down on you, and you are shifted.</li></ul>
<p>So the splash and arrow forms are for you at a distance or in a hurry: a splash at your feet while your hands are full, an arrow you can fire into a gap and walk under, a lingering cloud as a door you leave open behind you for yourself.</p>`},
{title:'Splash, cloud, arrow', html:`
${pfilm('network_own','Pick one: a splash at your feet that moves only you, a lingering cloud a mob and a friend walk through untouched, and an arrow that moves only the archer.')}`},
{title:'Where you are set down', html:`
<h2>Always on a surface ${st('Built')}</h2>
<p>A dimensional potion, the Lattice and a fall into the void all set you down on a surface, never inside rock or over a drop.</p>
${tb(['Arriving in','Where you stand'],[
['The End','The nearest island surface within 64 blocks; with none, a small obsidian platform built at Y 49'],
['The Nether','The first open floor found scanning down from Y 120, so never on the roof'],
['The Overworld','The top of whatever is there, tree canopy included']])}
<p>The End’s platform is the one vanilla builds for an arrival, so a far trip into empty space still leaves you somewhere to stand, and somewhere to build from.</p>
<p class="small">The search radius and the platform height are config values (64 and 49).</p>`},
{title:'Landings', html:`
${film('network_land','Where a shift sets you down: the nearest island in the End or an obsidian platform at Y 49, open floor below Y 120 in the Nether, and the treetops in the Overworld.')}`}
]);
}
