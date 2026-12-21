// Pages for the lore area: BOOK.add(chapter, [{title, html}, ...]) using the kit in window.CK.
// Chapters: the maybes (all built now), lore and the Sift, sound, naming and compatibility, how it was built, cut and resolved.
// As of Dec 20, 2026, main through PR 330.
{
const {I, BI, tb, st, fig, pfilm, pfig, mfig, mobPage, film, lbars, btn, th, ent, bars, blk, web, tip, steps} = window.CK;
const B = st('Built');
// a Jade-style tooltip and a JEI/EMI-style information panel, drawn in HTML
const jade = (name, lines, icon) => `<div style="display:inline-flex;gap:.5em;align-items:center;background:#1b1b22ee;border:1px solid #3d3d4a;border-radius:4px;padding:.35em .6em;margin:.2em .3em .2em 0;color:#eee;font:500 .82em/1.3 'Pixelify Sans',sans-serif;vertical-align:top">${icon ? I(icon) : ''}<span><span style="color:#fff">${name}</span>${lines.map(l => `<br><span style="color:#b9b9c4">${l}</span>`).join('')}<br><span style="color:#5b8cff;font-style:italic">End Overhaul</span></span></div>`;
const info = (icon, name, text) => `<div style="background:#c6c6c6;border:3px solid #555;border-radius:4px;padding:.5em .6em;margin:.4em 0 .7em;color:#3f3f3f;font:500 .82em/1.35 'Atkinson Hyperlegible',sans-serif"><div style="display:flex;gap:.5em;align-items:center;font:700 1.05em 'Pixelify Sans',sans-serif;color:#2a2a2a;border-bottom:2px solid #8b8b8b;padding-bottom:.3em;margin-bottom:.35em">${I(icon)}<span>${name}</span><span style="margin-left:auto;font-size:.8em;color:#555">Information</span></div>${text}</div>`;

// =====================================================================
// THE MAYBES, BUILT
// =====================================================================
window.BOOK.add('maybes', [
{title:'Every maybe, built', html:`
<h2>From maybe to main</h2>
<p class="lede">Every idea this chapter once held as a maybe is now in the mod on main. The pages that follow go through each one as it was built, with the numbers from its config section. The films are drawn in the book’s style from those numbers; they are not recordings of the game.</p>
${tb(['Idea','What was built','PR','Config'],[
['<b>Vaulter</b>','A chorus-husk inchworm mount for island tops, tamed with Driftberries','159, 182','vaulter'],
['<b>Pinstone</b>','A rock under domain islands: nothing teleports within 6 blocks of it','284','pinstone'],
['<b>A Peeled made whole</b>','A Peeled led into a well comes out a full First, up to eight','284','peeled'],
['<b>Elder Wyrm</b>','The rare, ridable Wyrm of old domains; turns back at the breath’s edge','285, 299, 303, 318','elderWyrm, elderWyrmSafety'],
['<b>Custodian</b>','A First set rigid, keeping each Domain City’s top vault','286, 303, 318','custodian'],
['<b>Onlooker</b>','A drifting eye over the Wastes that keeps your XP','288','onlooker'],
['<b>First-sight</b>','A spyglass enchant only the First give; Starsight folded into it','293','firstSight'],
['<b>Inverted Shelf</b>','A hanging range under big islands, then living-domain patches','253, 276','invertedShelf'],
['<b>Heal-spill XP</b>','A healing End Crystal spills 3 XP round its pillar','276','dragon.healSpillXp']])}
<p class="small">Still not today: Dragonscale gear and any ore or armour upgrade, ${st('Later')} (see Cut and resolved). Rowen (Dec 15): “Don’t start on ideas only”, so each of these waited for its own build thread and tests.</p>`},

{title:'The Vaulter in motion', html:`
${pfilm('maybe_vaulter','The Vaulter in six short films: the charged leap, a wild one checking its landing, chained leaps, taming with Driftberries, a herd on the Grove tops, and what happens if it falls.')}`},

{title:'The Vaulter: a rider’s notes', html:`
<h2>Hold, arch, snap ${B}</h2>
<p>Rowen’s “Maybe F” of Dec 16 became the Vaulter the same day (PR 159), and got its fresh animations that night (PR 182): a fat chorus-husk inchworm, nine segments with seven end-rod nubs down its spine. It inches on the flat and leaps to get anywhere. The core page in Getting around has the outline; these are the numbers.</p>
${tb(['','Value (config vaulter.*)'],[
['Charge','Hold jump: 30 ticks to full (chargeTicks); the nubs light one by one, tail to head'],
['Full leap','Five normal jumps high, about 6 blocks (leapJumpMultiple 5), at 0.5 blocks a tick forward: about 20 across'],
['A tap','One normal jump, a quarter of the forward speed'],
['The way down','A glide: it falls no faster than 0.16 blocks a tick (glideFallSpeed); no fall damage for it or its rider'],
['Chained leap','Land with jump held and the next charge starts half full (chainCharge 0.5)'],
['In a Drift field','Forward speed ×1.4, and with the low gravity it carries about twice as far'],
['On the flat','Speed 0.2, about a horse’s walk; health 30'],
['Falls into the void','Throws you clear and is back on its last solid ground after 1,200 ticks (returnTicks)']])}
<h3>Taming</h3>
<ol class="oq"><li>Stay out of its face. A stare is a player in front of it (within 80° of its heading) looking at its face (within 25°), within 16 blocks, with a clear line.</li><li>Offer Driftberries. Each one has a third of a chance to tame it. Offered food under a stare it turns away and refuses everything for five seconds.</li><li>A carved pumpkin is never a stare.</li></ol>
<p class="small">Herds of two to four on the outer islands’ Chorus Grove, never the Enhanced Grove; at most six wild ones within 48 blocks of a player. A Chorus Saddle is optional and makes it quicker (×1.15) and sharper to turn (×1.5). Drops 1 to 3 Husk Segments. Built differently from docs/19: Driftberries rather than Popped Chorus Fruit, and no herd routes.</p>`},

{title:'The Custodian in motion', html:`
${pfilm('maybe_custodian','The Custodian on its tower floor: watched, the blink and its violet warning, two players (only its quarry’s gaze counts), Pinning and Pinstone, hurting it from where it will not follow, and coming loose when its domain dies.')}`},

{title:'Fighting the Custodian', html:`
<h2>One rule, three ways to use it ${B}</h2>
<p>Built on Dec 19 (PR 286), masked in aged purpur-grey stone (PR 303), and made fair in company (PR 318). Keep its quarry’s eyes on it and it is slow and armoured. Look away and it is on you, and open.</p>
${tb(['Its state','What it does','Damage it takes'],[
['Watched by its quarry (crosshair on it, 32 blocks, clear line)','Walks at 35% of its pace; its slab hits for 11 at 3 blocks and throws you back, every 30 ticks','30%'],
['Unwatched','Violet light leaks from its plates for 8 ticks; look back in time and it stays. Then it blinks, limbs first','None in the blink'],
['Just landed','Plates open, violet showing, for 30 ticks; then they shut and it swings','100%'],
['Pinned, or in a Pinstone field','No blink at all, only the slow walk; plates never open','30%'],
['Hurt from off its floors','Plates shut; heals 4 health a second','None that sticks']])}
<ul class="pr">
<li><b>The careful way:</b> never look away, and wear its 80 health down through the plates.</li>
<li><b>The brave way:</b> look away on purpose, turn back as it lands, hit it while it is open, step out of reach.</li>
<li><b>Two players:</b> only the gaze of the one it hunts holds it shut, so one baits the blink and the other strikes the open plates. Its health grows by half for each extra fighter on its floors, counted up to four.</li>
</ul>
<p class="small">It blinks only to someone 3.5 blocks or more away, at most once every 60 ticks. Its floors reach 11 blocks round the top vault, 14 below and 8 above; opening anything in the 48 blocks of tower below the vault angers it. It drops 40 XP and nothing else, and its death opens the top vault (a flag saved with the city). It does not target players on Peaceful.</p>`},

{title:'The Onlooker in motion', html:`
${pfilm('maybe_onlooker','The Onlooker: paying XP in and out, the death cover, the warning look, keeping one over an outpost, and the stray XP that is its own.')}`},

{title:'The Onlooker’s ledger', html:`
<h2>One sight between all of them ${B}</h2>
<p>Built on Dec 19 (PR 288). What one Onlooker has seen, all of them have seen, so whatever one keeps for you any other can give back. The ledger is kept on the player beside their XP bar, so nothing is made or lost between the two.</p>
${tb(['','Value (config onlooker.*)'],[
['Start paying in or out','Hold its gaze 60 ticks (3 s) within 32 blocks; sneak to pay in, stand to draw out'],
['Rate','A level every 10 ticks, about two a second, both ways'],
['Ledger','Yours alone, up to 50 levels, counted in points so it is exact; no fee'],
['Death cover','Die within 48 blocks with a clear line to it: the whole bar goes to the ledger (not with keepInventory, where nothing drops)'],
['Warning','A hostile creature within 16 blocks of you takes its gaze'],
['Kept nearby','Stays within 32 blocks of where you last paid, for 24,000 ticks; Endermen within 16 blocks of it turn away'],
['Stray XP','Orbs within 24 blocks with no player within 8 drift into the eye, up to 1,395 points; a hit spills a quarter and it blinks 16 blocks'],
['How many','At most 2 near a player, 4 in the deep Wastes, where they drift in twos and threes; 20 health']])}
<h3>A trip into the Wastes</h3>
<p class="story">You pay thirty levels into the eye over your outpost and leave your best gear in the Relay. Three islands out, a Seam Crawler drops on you. You lose a few minutes. You do not lose your levels: the eye that watched you fall has already written them down, and the next eye you find pays them back.</p>
<p class="small">Never inside a living domain, never within 96 blocks of a First well. Killing one steals nothing, because ledgers live in the shared sight.</p>`},

{title:'Pinstone in motion', html:`
${pfilm('maybe_pinstone','Pinstone: Endermen held in place, pearls that leave you behind, portals that still work, a redstone switch, the First keeping away, and where the veins run.')}`},

{title:'Building with Pinstone', html:`
<h2>A rock that stopped moving</h2>
${blk('pinstone','Pinstone','Built','Built on Dec 18 (PR 284). Dense, matte, dark steel violet, with a fine straight grain and a line of pale pins. Mine it with iron or better and it drops itself, about as slowly as deepslate. Fortune does nothing, because there is nothing to multiply. Nothing teleports within 6 blocks of a placed block (pinstone.radius), in or out; a redstone signal turns a block’s field off.')}
<h3>Where it sets</h3>
${tb(['Where','Chance per try (4 tries a chunk)'],[['A domain’s centre, its dragon’s own island','0.5'],['Falling off evenly to the domain’s edge','0.08'],['The Wastes outside any domain','0.01'],['The deep Wastes','None']])}
<p class="small">Veins of 3 to 9 blocks in the cave band. World gen reads the domain layout fixed at world creation, never the live domain, so it stays thread safe under C2ME.</p>
<h3>What players build</h3>
<ul class="pr">
<li><b>An Enderman-proof room:</b> a few blocks in the walls, and nothing blinks into your base, in the End or at home.</li>
<li><b>Farms:</b> Endermen that cannot leave, and shulkers that hold still (and so cannot duplicate). A Chorus Crawler hive in the field works at half speed.</li>
<li><b>A safe edge</b> where Tear Cubes and stray pearls cannot move you, and walls nobody pearls through.</li>
<li><b>A slower, safer Custodian fight.</b></li>
</ul>
<p class="small">Passed over on the way: Lodestone veins (cheap Rift Gates), pearl nodes, an XP stone (the Hoard Crystal later took that job, PR 266) and Twinstone.</p>`},

{title:'The Elder Wyrm', html:`
${film('maybe_elderwyrm','The Elder Wyrm, drawn with the mod’s own model: tamed with Coral Dust in the breath, steered with a Breathbloom on a Stick, rising to the cloud layer, the chorus tops and the pillars, and settling to the ground once it leaves the domain.')}`},

{title:'The Elder Wyrm, and the two skies', html:`
<h2>Slow, and straight up ${B}</h2>
<p>Built on Dec 18 (PR 285): a rare, larger, paler Wyrm and the only one that can be ridden. Its body became one smooth serpent (PR 299) with a neck that tapers into its skull (PR 303), and since Dec 20 (PR 318) it turns back at the breath’s edge over the void instead of sinking into it.</p>
${tb(['','Value (config elderWyrm.*)'],[
['Where','Old living domains (alive 10 days or more), where life is 0.7 or more; one within 96 blocks of a player at most; drifts 14 to 40 blocks up'],
['Taming','Ride it through breath and feed it Coral Dust from its back: 3 dust (tameFeeds); each heals it 6'],
['Flying','0.2 blocks a tick forward (4 a second), 0.3 up while you hold jump; it eases in and out and hovers when let go'],
['Boost','A Breathbloom on a Stick’s burst: ×1.6 for 60 ticks'],
['Its limit','Flies only in a living domain or a Heart’s zone; elsewhere it settles at 0.25 a tick and slithers'],
['Getting off in the air','200 ticks of Slow Falling'],
['Health','60; sheds a scale every 9,000 to 18,000 ticks when nourished']])}
<h3>Two ways into the sky</h3>
${tb(['','Dragonwing Elytra','Elder Wyrm'],[
['How you get it','Kill the dragon: two Wing Membranes','Keep the dragon alive ten days, and tame one'],
['Where it flies','Anywhere; wears four times faster in a living domain','Only in a living domain or a Heart’s zone'],
['How it flies','Fast and far','Slow, hovering, vertical'],
['Status',B,B]])}
<p class="small">Its job belongs to nothing else, and it makes “leave the dragon alive” pay.</p>`},

{title:'A Peeled made whole', html:`
${film('maybe_peeled','A Peeled led into a Void Well: the First gather, the well supercharges, and two seconds later a full First steps out. Count the well’s First up to the ceiling of eight.')}`},

{title:'The long way home', html:`
<h2>Every time, not a chance ${B}</h2>
<p>Built on Dec 18 (PR 284). The earlier option was a young First about one time in four. Rowen’s call was a full First, every time: a rule that always holds is easier to learn than a roll.</p>
${tb(['','Value (config peeled.*)'],[
['Steps in','Led on a lead to within 3 blocks of a well whose First still live (wellRange)'],
['The supercharge','6,000 ticks (five minutes), giving up to 6 bottles of First Liquid without emptying'],
['A First steps out','40 ticks later (stepOutTicks), with the First’s own arrival'],
['Ceiling','8 First (villageCap); at eight the well still supercharges but nothing comes out'],
['Its role','The one the well needs next, like any new First, but never Elder']])}
<ul class="pr">
<li><b>A restored Hollow is always taken in,</b> ceiling or not. A well with no First left takes no Peeled at all.</li>
<li><b>Where to find one:</b> deep in the Wastes at least 128 blocks from any well, rarely in a living domain, and as a stand-in for 2% of the Overworld’s Endermen (PR 264). Hold its eyes 60 ticks and it looks back, then attacks.</li>
</ul>
<h3>The Custodian’s road</h3>
${steps([['dragon-heart','Kill the dragon','the domain dies'],['debris','Ten days','its plates fall away'],['eye','A Peeled','walks out of the tower'],['first-liquid','A Void Well','a First steps out']])}
<p class="small">Like a Hollow steadied and led to a well, it is something a player can take the whole way home, and it has further to come than anything else in the End.</p>`},

{title:'First-sight in motion', html:`
${film('maybe_firstsight','First-sight: a First enchants a spyglass for a Trinket, and through it the End takes on the violet grade and every gate sends a line toward its pair.')}`},

{title:'First-sight, as built', html:`
<h2>A spyglass only the First give ${B}</h2>
<p>Settled in docs/20 and built on Dec 19 (PR 293). It is a spyglass enchant, not a potion: hold a spyglass in one hand and give one of the First a First Trinket with the other, and instead of a gift they enchant the spyglass. That is the only way to get it. It also took over Starsight, which is gone as an enchantment of its own.</p>
${tb(['Through the glass','Value (config firstSight.*)'],[
['The violet grade','Sky deep violet, End Stone dark olive, chorus and crystal cold teal (gradeStrength 1)'],
['Gate lines','Every Rift Gate, End frame and Threshold frame within 160 blocks, in loaded chunks; at most 48 lines, nearest first'],
['A pair in the same dimension','The line runs right to it, or 64 blocks of the way if it is further'],
['A pair in another dimension','Straight up, 192 blocks'],
['Pulses','Run out along each line at 12 blocks a second'],
['Sky lights','Named at once; hold 10 ticks on one to read its distance and lock it as your travel target'],
['Under an Iris shader pack','The grade cannot run, so the fog is tinted violet instead (0.6)']])}
<p>A locked star is where a Potion of Dimensional Phase drunk in the Overworld aims you, and where a First well or a Sealed First Liquid carries you through the Lattice. With Spyglass Improvements, a First-sight spyglass worn in a Curios slot zooms with its key and does all of this too.</p>
<p class="small">Still open from the old design: phased paths and rooms, the Bearer, and the stare checks.</p>`},

{title:'Four mounts, four jobs', html:`
${fig('maybe_mounts','Rowen’s rule: no two mounts that do nearly the same thing. The Void Drifter crosses the void ocean, the Lith runs its lane to a timetable, the Vaulter leaps island tops, and the Elder Wyrm climbs inside a living domain. All four are built.','','tall')}`}
]);

// =====================================================================
// LORE AND THE SIFT
// =====================================================================
window.BOOK.add('lore', [
{title:'A history in five eras', html:`
<h2>What happened, and what is left</h2>
<p class="lede">The End’s story is never told in words. It is left lying around, and every era left something you can still walk into.</p>
${tb(['Era','What happened','What you find today'],[
['<b>I · The Origin</b>','The First live at wells of their own liquid, where space is loose. Sculk grows where they walk.','Void Wells and the First who still live round them, the Lattice under the End, the arrival courts, Seeped Sculk'],
['<b>II · The dragons</b>','Dragons arrive and space holds still wherever they roost. Wells decay into void tears; the First begin to lose their shape.','Eyries, domains, breath clouds, void-tear pools and the void-tear sea, Pinstone under the oldest islands'],
['<b>III · The last work</b>','The First build the purpur cities and their ships in stable space, then come loose as Endermen. A few lock instead.','End Cities, ships, shulkers, the Custodian in each living city’s tallest tower; Decaying Cities with First architecture grown back over the purpur'],
['<b>IV · The escape</b>','Some reach the Deep Dark and build the Ancient Cities, with a great frame pointing onward and a small one of their own.','Ancient Cities, sculk, the Warden, Echo Shards, the Dead Lattice, and now and then a First on pilgrimage at night'],
['<b>V · The builders</b>','Overworld people learn where Eyes of Ender point, map a cluster and leave survey stations.','Threshold Strongholds, the Keepers in their halls in the Wastes, the Cluster Chart and the Keeper’s Survey']])}
<p class="small">The film on the next page plays the five in order. The Eye above the Lattice belongs to none of them: it has no lore, here or anywhere, and a codename in the source so nothing can leak through a tooltip, an advancement or a changelog.</p>`},
{title:'The history, as a film', html:`
${film('lore_history','The End’s history in five eras: the Origin, the dragons, the purpur cities and the Endermen, the escape to the Deep Dark, and the Overworld builders.')}`},

{title:'Reading a ruin', html:`
<h2>Tell the era before you open the door</h2>
<p>Players read architecture before anything else, so the three architectures must never blur. Each era has its own shapes, its own materials and its own light.</p>
${tb(['','The First','Purpur','Dragon era','The builders'],[
['Shape','Phased arches that do not quite meet; standing stones; pieces skip sideways and back','Square, heavy, finished','Organic: pillars, ribs, growth','Stone corridors, chained frames'],
['Material','Fragment Rubble, Void Slate, First Liquid','Purpur, end rods, magenta glass','Obsidian, crystals, coral, chorus','Stone brick, end stone, chains'],
['Light','Teal, from below','End rods','Pink crystals, glowing coral','The Eye of Ender’s green, soul lanterns'],
['Sound','The First’s forward speech','Shulkers','Wingbeats, chains, breath','The Keeper’s heavy step'],
['Built when','Before the dragons','As the dragons came','With the dragons','Long after']])}
<p>Mixed eras happen, and they always mean something. A Decaying City shows First geometry growing back over its purpur, because the dragon that held it still is gone. A Domain City wears amethyst. A void-tear pool seeping up through a city floor is the Origin’s wells, returning. Since Dec 20 (PR 316) no gate structure uses Crying Obsidian: chained keystones are Void Slate or obsidian, so a gate reads as the era that set it.</p>
<p class="small">The film on the next page morphs one set of blocks through all three End architectures.</p>`},
{title:'Three architectures, one set of blocks', html:`
${film('lore_arch','The same 180 blocks as First geometry, as a purpur tower, and as dragon-era growth, morphing from one to the next.')}`},

{title:'The arrival court', html:`
<h2>The First’s old landing</h2>
<p>Until Dec 19 the First’s Lattice Gates stood out in the Wastes as dead ruins: since 1.0.0 nothing could open them, so they were scenery that looked like a promise. PR 306 cut them. Their stones were not thrown away. They were moved to where the story wants them: beside every satellite’s arrival room, where a traveller first steps into the End.</p>
${tb(['In the court','What it says'],[
['A paved court on a ledge of its own, about 30 blocks from the arrival room’s centre','Someone arrived here long before you did'],
['A ceremonial arch, a henge or a fallen arch over its avenue','The old gate shapes, kept as architecture'],
['The old frame laid flat in the paving','A door that will not open again'],
['A Wayfinder stone, its rod already turned','Toward the nearest First well within 12,288 blocks, or toward the Eyrie if there is none; never straight up'],
['A cairn with a builders’ urn','Architectural Fragments, which the First take back at a well, and which craft a Drifting Ender Eye with an Eye and four Shelf Crystals']])}
<p>Nothing in it takes anyone anywhere (config arrivalCourt). The Lattice itself is still there, under the End: since Dec 20 you cross it by stepping into a full First well, or anywhere in the End by drinking a Sealed First Liquid: either takes the guided trip to the star you locked through a First-sight spyglass or, with none locked, down the well road to a far well the way you face.</p>
<p class="small">The tear pockets, a Dimensional Tear framed in Crying Obsidian, were cut in the same PR.</p>`},

{title:'What vanilla now means, in play', html:`
${pfilm('lore_vanilla','Five things vanilla always did, read through this End: reversed speech, carried blocks, Echo Shards, phantoms and cats, and chorus fruit.')}`},
{title:'Vanilla, reread', html:`
<h2>Each reading has a mechanic behind it</h2>
<p>The lore table earlier in this chapter says what vanilla means now. Here is what in the mod makes each reading true.</p>
${tb(['The reading','What the mod does',''],[
['The First speak the original of the Endermen’s reversed speech','The First’s voice is built from the Enderman’s own sound',B],
['Endermen are First who came loose','Three seconds of staring before they take offence, a worn dragon head pacifies them, and they never turn on an Eyrie Dragon',B],
['Echo Shards are what a fading First leaves','A Hollow left to fade leaves one to a player within 32 blocks; a visiting First fades into one at dawn; offered at a well, a shard sets the First mourning',B],
['An Echo Shard still carries the First','Held in either hand, it spares you an Aberrant’s shriek of Darkness (PR 319)',B],
['Phantoms are Wyrm-shadows','They gather near fed Wyrms, never from insomnia, and a tamed cat keeps them off',B],
['Phantom Membrane is End material','Wyrms shed Wyrm Scales, which craft into Phantom Membrane: renewable, no fight',B],
['Chorus fruit is dimensional permeability','Stabilised Chorus Fruit, grown where a dragon holds space still, moves you straight ahead',B],
['The First convert as piglins zombify','Resummon a dragon over settled First and one becomes an Aberrant; the others mourn it, then hunt it',B],
['End crystals heal the dragon and spill XP','Each heal spills 3 XP round the pillar’s foot, at most every 40 ticks, 6 to 8 blocks out (PR 276)',B],
['The End Poem belongs to your first passage through an Eyrie link after a kill','Not built yet',st('Planned')]])}`},

{title:'The ladder and the empty slot', html:`
${film('lore_sift','The dimension ladder with its tuning materials, the slot held open at Overworld tier for the Sift, and the Ancient City’s two frames.')}`},
{title:'The Sift’s slot', html:`
<h2>Room left on the ladder</h2>
<p>The mod’s dimensions sit on one hierarchy, and a Rift Gate is retargeted along it by a tuning material. The Sift gets a reserved place, empty until it exists on the mod’s version.</p>
${tb(['Dimension','Tier','One block here is','Tuning material'],[
['The Nether','Below the Overworld','8 Overworld blocks','Ancient Debris'],
['The Overworld','The base','1 Overworld block','Diamond'],
['<i>The Sift (reserved)</i>','<i>Overworld tier</i>','<i>1 Overworld block</i>','<i>Not chosen yet; a pink sky colour waits</i>'],
['The End','Above the Overworld','1/8 of an Overworld block','Eye of Ender'],
['The Dead Lattice','Its own pockets','A private room per tuned pair','Echo Shard']])}
<p class="small">The tuning list is a config value (rift.tuningMaterials), so modded dimensions slot in the same way.</p>
<h3>Five ways the Sift shapes the mod</h3>
<ol class="oq">
<li><b>The lore points at it without naming it.</b> The Ancient City frames were the First’s door onward, and the Sift’s red sculk reads as First residue changed by souls. If Mojang opens the frame somewhere else, the reading still holds.</li>
<li><b>The central frame is never touched.</b> The Dead Lattice uses a side frame beside it, one of the Cold Doorways.</li>
<li><b>The hierarchy keeps a slot.</b></li>
<li><b>Tides as a rule:</b> the breath tide, on the next pages.</li>
<li><b>Tone by contrast.</b> The Sift will be whimsical and crowded, so the End is the austere one, and whimsy is cut rather than dressed up.</li>
</ol>`},

{title:'The breath tide', html:`
${film('lore_tide','A living domain’s breath layer and storm deck over one lunar month, with the Breathblooms’ tide bonus.')}`},
{title:'Tides as a rule', html:`
<h2>The moon moves the domain</h2>
<p>Mojang’s Sift has “shifting tides” that affect players. The End borrowed the idea and made it its own: the breath cloud over a living domain rises and falls with the moon. ${B}</p>
${tb(['','New moon','Full moon','Config'],[
['Breath layer','16 blocks below its mean','16 blocks above','domain.tideAmplitude 16'],
['Storm deck','A quarter of its strength, and thin','Full strength','domain.deckCalm 0.25'],
['Breathbloom power','No bonus','Up to +2, never past 15','breathbloom.tideBonus 2']])}
<h3>What follows the layer</h3>
<ul class="pr">
<li><b>Breath Grazers</b> keep a nest and live on a cycle by the day clock: up in the layer feeding for a stretch (6,000 ticks), then back down.</li>
<li><b>Chain Posts</b> ground fliers under the layer, so the moon changes how high you can fly near a post.</li>
<li><b>The Elder Wyrm</b> counts riding within 4 blocks of the layer as riding through breath, so a taming trip follows the tide too.</li>
<li><b>The Potion of Ascent</b> lifts you above the cloud layer; in the End that layer is the breath tide.</li>
</ul>
<p class="small">The tide is one of the few things in the End that runs on a clock everyone shares, so a group can plan around it: a full-moon taming flight, a new-moon crossing under a calm deck.</p>`},

{title:'Things that tell the story', html:`
<h2>The story is in the objects</h2>
<p>No lore tablets, no voiced lines. The Wayfarer’s Guide to the End (PR 317) says how things work, not what happened. The nearest thing to words are the four survey books on Threshold lecterns (PR 320), “On the Frames”, “The Chained Halves”, “The Wells Beyond” and “What the Builders Left”, signed by a Threshold surveyor: practical notes in the builders’ voice, never a history. Each era speaks through what it left behind.</p>
${tb(['Object','What it says'],[
[I('chart','Cluster Chart'),'Someone mapped this cluster at 32:1, round the main stronghold under the Eyrie. They knew'],
['Keeper’s Survey','An End map with a red X on the nearest Keeper’s hall: the builders kept track of their guards'],
[I('trial-key','Threshold Key'),'The builders locked their survey and set a guard on it'],
['Threshold murals and survey books','The builders taught the next visitor how the frame, the key and the wells work'],
['The arrival court','The First landed here first, through a door now laid flat in the paving'],
[I('echo-shard','Echo Shard'),'A First faded here'],
[I('first-liquid','First Liquid'),'The Origin’s wells still run, where the First remain'],
['Fragment Rubble and builders’ urns','First materials left in ruins: the old geometry, broken, which the First will take back'],
['Seeped Sculk','First Liquid near an XP Altar seeps into plain ground: their residue, still feeding'],
[I('pinstone','Pinstone'),'A dragon held this island still for so long that the rock forgot how to move'],
['Amethyst in a Domain City','A dragon still holds this city still'],
['The Custodian','A First that would not leave the city it had just built'],
['Void-tear pools in a city floor','The wells are coming back now that the dragon is gone']])}
<p class="small">Players piece it together in any order. The rule for every new feature: if it carries story, the story must be readable from the thing itself.</p>`}
]);

// =====================================================================
// SOUND AND MUSIC
// =====================================================================
window.BOOK.add('sound', [
{title:'Walking the zones', html:`
${film('sound_walk','A listener walks from a living domain through the Roost, a cleared domain, the Wastes and a First well, into the Lattice and the Dead Lattice. Gold bars are music, teal the ambient bed, violet the one-shot sounds.')}`},

{title:'Zone by zone: the domains and the First', html:`
<h2>A sound you can know with your eyes closed</h2>
${tb(['Zone','Ambient bed','One-shots on top','Music'],[
['Living domain (Chorus Grove)','A soul sand valley loop at pitch 0.7. Its volume follows the life round you: 35% where life is 0, full where it is 1','“Wingbeats and chains far off”: a dragon’s flap, a chain, chorus growing, a breeze; quiet where life is under 0.25','The domain theme where life is 0.25 or more, 12,000 to 36,000 ticks apart'],
['The Eyrie’s own island','The same bed','“The Eyrie stirs”: a far growl, wingbeats, a crystal hum or chains, a 0.06 chance a second','The same'],
['The Roost and the fight','The same','Storm rumbles in a Dragon Storm','None while the dragon rests; the fight track only for players who have attacked it, within 200 blocks'],
['Cleared domain','The bed at its floor','Quieted','Silence'],
['First Margin (a well)','A crimson forest loop at pitch 0.5','“Sculk creeps; wings far off”','Silence'],
['Breath Fen','None of its own','Soft pools and far wings, a 0.02 chance a tick at full life; a dead fen is silent','The domain theme where it lives, silence where it is dead']])}
<p class="small">“Silence” is a real track: an event with no sounds. Playing nothing that way stops whatever was playing and lets the usual End delay run on, so stepping out of a silent zone does not start music at once. A domain or Wastes track that is playing when you leave its zone plays out rather than being cut. Each biome also has a mood sound, “Something stirs in the void”.</p>`},

{title:'Zone by zone: the open End', html:`
<h2>Quiet, quieter, nothing</h2>
${tb(['Zone','Ambient bed','One-shots on top','Music'],[
['The Wastes','None','“Something calls, far away”: an Enderman at pitch 0.5, an amethyst chime at 0.3','Sparse piano, 24,000 to 48,000 ticks apart'],
['Obsidian Wastes, Inverted Shelf','None','The Wastes’ call, a little more often','The Wastes piano'],
['Duskcap Forest','The Shelf’s warped-forest loop','“Crystals ring”, half as often as the Shelf','The Wastes piano'],
['The Ribbons','None','The Wastes’ call, rarest of all','Vanilla’s End music'],
['Crystal Shelf','A warped forest loop at pitch 0.8','“Crystals ring”: amethyst resonance and chimes, a high beacon hum','Vanilla’s End music'],
['Void Kelp Forest','An underwater loop at pitch 0.7','“Void tears lap”: underwater additions, a bubble column','Vanilla’s End music'],
['The Lattice','Nothing','Only the travel cues','Nothing'],
['The Dead Lattice','Nothing','One cold tone on arrival','Nothing']])}
<h3>Weather is heard</h3>
<p>A Dragon Storm brings a basalt-deltas bed at pitch 0.6 and far thunder at half pitch (a 0.008 chance a tick at full strength). The Hush starts with one soft muffle, then turns the beds down to nothing. Ember Fall crackles (0.03 a tick), and a Mote Swarm chimes (0.02).</p>`},

{title:'How rare is rare', html:`
<h2>Silence is a resource</h2>
<p>Nothing is loud outside the Roost and the fight. The End should make players turn their volume up, not down. These are the gaps the config and the biomes set.</p>
<h3>Music: minutes between plays</h3>
${bars([['Domain theme',20,'10–30 min'],['Wastes piano',30,'20–40 min'],['Silence’s own timer',12.5,'5–20 min'],['Vanilla End music elsewhere',12.5,'5–20 min']])}
<h3>One-shots: average seconds between</h3>
${bars([['Void Kelp Forest',8.3,'~8 s'],['Chorus Grove',12.5,'~13 s'],['Crystal Shelf',12.5,'~13 s'],['Duskcap Forest',25,'~25 s'],['First Margin',33,'~33 s'],['Obsidian Wastes, Inverted Shelf',62.5,'~63 s'],['The Wastes',83,'~83 s'],['The Ribbons',125,'~125 s']])}
<p class="small">A biome’s one-shot plays each tick with a small chance (0.006 in the Kelp Forest down to 0.0004 on the Ribbons), so these are averages and real gaps vary a lot. Music delays: sound.domainMusicMinDelay and MaxDelay (12,000 to 36,000 ticks), sound.wastesMusicMinDelay and MaxDelay (24,000 to 48,000). sound.endMusic off gives vanilla’s End music everywhere; life.musicMin (0.25) sets where the domain theme starts.</p>`},

{title:'The horn echo', html:`
${film('sound_horn','A goat horn in End air, slowed four times: the call, the first echo with its amethyst ring at 14 ticks, the second at 28. Then the same horn in the Overworld.')}`},
{title:'Two echoes, through the void', html:`
<h2>The void answers</h2>
<p>A goat horn blown in the End comes back twice, each echo lower and quieter than the call. ${B}</p>
${tb(['When','What plays','Volume','Pitch'],[
['Tick 0','The call, as anywhere','The horn’s own','The horn’s own'],
['Tick 14','The same horn','Half','0.8'],
['Tick 14','“Horn echoes through the void”: amethyst resonance','0.4 of the call','0.5 (the sound’s own pitch)'],
['Tick 28','The same horn again','A quarter','0.65']])}
<ul class="pr">
<li><b>Where:</b> the echoes sound where the horn was blown, not where you are when they arrive. Ride away and you hear them behind you.</li>
<li><b>Which horns:</b> any instrument item, so every goat horn variant gets its own echo.</li>
<li><b>Which slider:</b> it plays on the Jukebox/Note Blocks volume, like the horn itself.</li>
<li><b>Only in the End.</b> In the Overworld and the Nether a horn is just a horn.</li>
<li><b>At a well</b> the First hear the call too, and each variant sways them differently (see What the First hear).</li>
</ul>
<p class="small">Config: sound.hornEcho (on) and sound.hornEchoDelay (14 ticks; the second echo comes twice as late).</p>`},

{title:'What the First hear, in motion', html:`
${pfilm('sound_well','The First’s table (PR 309): goat horns, note blocks and a jukebox near a well, and an Aberrant laid to rest where they can see. The bar over the well is their generosity.')}`},
{title:'What the First hear', html:`
<h2>Music at a well ${B}</h2>
<p>Since Dec 19 (PR 309) the First listen. A goat horn, a note block or a jukebox within 24 blocks of a well’s heart is heard (firstTable.musicRange), and they stop and face it for 3 seconds. What they hear sways how generous the well is with offerings.</p>
${tb(['Sound','Sway','How long'],[
['Dream Goat Horn','+0.4','2 minutes (hornTicks 2,400); the last horn heard counts'],
['Yearn, Sing, Feel','+0.35, +0.3, +0.25','The same'],
['Ponder, Seek','+0.2, +0.1','The same'],
['Admire, Call','−0.15, −0.3: the war horn cools them','The same'],
['Note blocks','±0.04 a note, up to ±0.3','Forgotten a minute after the last note'],
['A jukebox','+0.2 while it plays','Lingers 5 seconds'],
['The disc “Lattice”','+0.4 instead: a song of their own sky','The same']])}
<p>Notes are judged against the First’s own note, F sharp: the note itself and its fifth count fully, fourths and thirds by half, and a semitone against it or the tritone counts against them. No horn can sway them more than 0.5 either way (hornMax).</p>
<p class="small">The same PR made an Aberrant laid to rest where a well’s First see it (within 32 blocks) worth +0.4 for a day at every such well, with its Mourner bowing and a one-in-two chance of an Echo Shard. A sculk shrieker within 24 blocks of a well calls its Wellkeeper instead of a Warden: “A Wellkeeper answers the shriek”.</p>`},

{title:'Signature sounds', html:`
${pfilm('sound_sig','The sounds that mark big moments, each with its subtitle: a Chain Post’s drag, the Eyrie’s links lighting, Rift Gate travel, offerings at a well, the Well Heart’s pulse, and a Tether’s recall.')}`},
{title:'Built from vanilla', html:`
<h2>Every sound starts from one you know</h2>
<p>Each event is a re-pitched vanilla sound, so it belongs, and one resource pack entry can replace it. Every one has a subtitle. There are 250 sound events in all (89 at PR 144); only the three music tracks and the disc are new audio.</p>
${tb(['Event','Subtitle','Built from','Pitch'],[
['A Chain Post grounds a flier','Chains drag a flier down','Chain breaking','0.5'],
['Eyrie links light after a kill','Rift Gate chains fall away','Chain breaking','0.8'],
['Placing a Rift Gate','Rift Gate set','Respawn anchor set spawn','1'],
['Throwing a pearl into a gate','Rift Gate pulls','Ender pearl throw','0.6'],
['Arriving','Rift Gate thrums','Beacon activate','1.6'],
['A gate cracks','Rift Gate cracks','Anvil destroyed','0.6'],
['Tether recall · severed','Tether reels in · Tether goes dull','Bobber retrieve · lodestone hit','0.7 · 0.6'],
['An offering accepted · refused','Well swallows an offering · Offering surfaces','Bubble column inside · bubble pop','0.5 · 0.6'],
['The Well Heart struck','Well Heart pulses','Sculk shrieker','0.6'],
['A catalyst blooms at a well','Sculk drinks the well’s XP','—','—'],
['A Custodian blinks · opens','Custodian blinks · Custodian opens','Enderman teleport · vault shutter','0.55 · 0.6'],
['An Onlooker draws · pays · keeps','Onlooker draws XP · pays XP · keeps a fallen player’s XP','XP pickup · XP pickup · anchor set','0.6 · 1.3 · 0.8'],
['An Aberrant’s shriek','Aberrant Enderman shrieks','Sculk shrieker','0.8'],
['An Elder Wyrm tamed','Elder Wyrm trusts you','Amethyst resonance and a dragon’s call','0.6, 1'],
['A horn echo','Horn echoes through the void','Amethyst resonance','0.5']])}
<p class="small">Chorus wood knocks hollow, like bamboo. Every new block has its own sound set: Void Slate as deepslate, the loams as rooted dirt, Scorched End Stone as basalt, Breath Gel as honey and slime, Scale Piles as clinking pottery.</p>`},

{title:'The creatures’ voices', html:`
<h2>Every creature, one source each</h2>
${tb(['Creature','Its call','Built from','Pitch'],[
['The First · the Peeled','The First speaks · Peeled mutters','Enderman ambient','1 · 0.7'],
['Aberrant Enderman','Aberrant Enderman vwoops; wails before a shriek','Enderman ambient · Enderman stare','0.6 · 0.7'],
['The Custodian','Custodian grinds','The First’s own voice','0.55'],
['The Onlooker','Onlooker hums','Amethyst resonance and a beacon’s hum','0.5, 0.6'],
['The Hollow, fading','Hollow falls apart','Sculk shrieker breaking','0.5'],
['Breath Grazer','Breath Grazer hums','Phantom ambient','1'],
['Wyrm · Elder Wyrm','Wyrm hisses · Elder Wyrm rumbles','Ender dragon ambient','1 · 0.62'],
['Wyrm-shadow','Wyrm-shadow screeches','Phantom ambient','0.5'],
['Vaulter','Vaulter rustles; charges with a chime; lands with a squish','Chorus flower growing','0.7'],
['Void Drifter','Void Drifter calls','Dolphin in water','1'],
['Void Mote','Void Mote chimes','Amethyst chime','1.6'],
['Tear Frog · Tear Cube','Tear Frog croaks · Tear Cube squishes','Frog ambient · slime squish','0.8 · 0.7'],
['The Lith','Lith grinds along · Lith docks','Grindstone · lodestone placed','0.5 · 0.6'],
['End Brewer · Ingestor','End Brewer bubbles · Ingestor churns','Bubble column · whirlpool','0.7 · 0.5'],
['Puffwisp','Puffwisp sighs','Breeze idle in air','1.4'],
['Chorus Crawler · Seam Crawler','Chorus Crawler chitters · Seam Crawler clicks','Silverfish · spider','1 · 0.8'],
['Scutter · Chorus Moth · Shardmole','Scutter clicks · Chorus Moth flutters · Shardmole snuffles','Silverfish · parrot flight · armadillo','1.6 · 1.7 · 1.1'],
['Threshold Keeper · Shellward · Chainbound','Its step · a shulker’s voice · a spider’s','Iron golem step · shulker · spider','0.7 · 0.7 · 0.65']])}
<p class="small">Each creature also has hurt and death sounds of its own. The Custodian’s voice is the First’s own sound pitched down: what it used to be, locked.</p>`},

{title:'The Lattice, and the music', html:`
<h2>Nothing at all, on purpose</h2>
<p>The Lattice is crossed only on the guided trip a First well or a Sealed First Liquid opens (since the Lattice Gates were cut, PR 306). In it every sound is stopped except the travel cues: a beacon hum every 30 ticks that rises in pitch and volume with your speed, and a chime that climbs while you hold crouch, so a traveller learns that crouching takes them back out where they drank. Menus still click. Music is off in both the Lattice and the Dead Lattice.</p>
<p>The Dead Lattice has one sound of its own: as you arrive, a sculk shrieker at half pitch and 15% volume. A single cold tone, barely there.</p>
<h3>Four tracks, made from code</h3>
${tb(['Track','Where','What it is'],[
['Domain theme','A living domain, rarely','Low strings over the vanilla End drone'],
['Wastes piano','The Wastes, very rarely','Sparse piano notes in a long reverb'],
['The fight','For players who have attacked the dragon (or a Keeper) since PR 234','6/8 at 132 beats a minute: a low string figure on D, drums and brass-like stabs, about 70 seconds'],
['Music disc “Lattice”','A jukebox; found in Keeper dungeon and Eyrie vaults (PR 261)','A slow ambient track of cold strings and glass chimes; comparator output 12']])}
<p>All four are first-pass tracks synthesized by a script (scripts/music-synth.py), not recordings. They live as files in the mod’s sounds folder; replace them, or ship a resource pack, and real tracks take their place with no code change.</p>`}
]);

// =====================================================================
// NAMING AND COMPATIBILITY
// =====================================================================
window.BOOK.add('naming', [
{title:'Every name was something else', html:`
${film('naming_names','The final names, each shown first as what it used to be called.')}`},
{title:'Why these names', html:`
<h2>A name should say what the thing is</h2>
${tb(['Name','Was','Why'],[
['The Eyrie','Dragon Roost','An eyrie is a nest on a height. “The Roost” moved inward, to the zone around the perch'],
['The Eyrie Dragon','Cluster dragon','Every cluster has its own; named for where it lives, and never “Ender Dragon”, which is cut'],
['Rift Gate','Phase Links','“Rift” fits a door torn between places'],
['Anchor and Tether','—','The placed half stays; the carried half is bound to it'],
['Severed Tether','—','What an old Tether becomes when its Anchor calls a new one home'],
['Threshold Stronghold','Rift Outposts, then Threshold Ruins','Pairs with the Threshold Keeper, and they are the threshold of the End; a stronghold since 1.0.0'],
['Cluster Chart','Dragon Roost Map','It charts a cluster'],
['Lattice Gate','First Hub','“The First” stays for the race. Cut on Dec 19 (PR 306); its stones are the arrival court'],
['The Dead Lattice','Dead First Space','The same Lattice geometry, gone cold'],
['Cold Doorway','—','An Ancient City’s First frame, or a Dead Lattice room’s door: the doors that still open'],
['Void Well, Chain Post, Tuning Fork','—','Plain words for plain objects'],
['Still Reaches','Balloon Fields','Cut, with the biome']])}
<p class="small">Kept from vanilla: the stronghold portal, Eyes of Ender. Kept as first named: Void Tears, the Draconic Compass, the potions of Dimensional Phase, Spatial Anchoring and Ascent.</p>`},

{title:'Names since 1.0.0', html:`
<h2>What the maybes were called when they were built</h2>
${tb(['In the game','In the design notes','Why the game name'],[
['Vaulter','The Looper (“Maybe F”)','It vaults; the Looper was the body, a chorus inchworm, not the job'],
['Pinstone','—','It pins things in place, and its grain is a line of pale pins'],
['Custodian','—','It still keeps the vault it was set to keep'],
['Onlooker','—','It watches, and what it sees all of them have seen'],
['Elder Wyrm','—','An old Wyrm of an old domain'],
['First-sight','First-sight potion, then Starsight','Seeing as the First do; Starsight was folded into it (PR 293)'],
['Hoard Crystal','—','The dragons’ hoard of XP, set in the rock'],
['Wayfarer’s Guide to the End','—','The in-game guide book (PR 317), handed to every player on first join'],
['Keeper’s Survey','—','A builders’ map to a Keeper’s hall (PR 315)'],
['Arrival court','The Lattice Gates','Where the gates’ stones were laid down (PR 306)'],
['Young Dragon, old dragons','—','Dragon ages (PR 291): a wild dragon’s age shows in its hide']])}
<p class="small">The First keep their name in every role: a Wellkeeper is still one of the First. “Village” survives in a few config keys and Jade lines (peeled.villageCap), but since 1.0.0 the First live round a well, not in a village of houses.</p>`},

{title:'The integrations in motion', html:`
${pfilm('compat_mods','Optional mods, each in a short film: Aileron, Curios and Accessories, Create, Farmer’s Delight and Jade. Every one is a soft dependency.')}`},

{title:'Jade, line by line', html:`
<h2>What Jade tells you</h2>
<p>Look at anything new and Jade names it, with the line that matters right now. These are the mod’s own lines.</p>
<div>
${jade('End Brewer',['Brewing: 62%','Clumps: 3'],'potion-shifting')}
${jade('Breath Grazer',['Orbs: 2 / 3','Next orb in 140 s'],'breath')}
${jade('Rift Gate',['Cracks: 2/6'],'portal')}
${jade('Rift Gate',['Chained on the dragon’s side: it lets you in, not out. A Threshold Key frees it; the dragon’s death frees all'],'portal')}${jade('Rift Gate',['Open out to the Eyrie; the way back is chained there until the dragon dies or a Threshold Key frees it'],'portal')}
${jade('Rift Gate',['Reaches toward a Threshold Keeper’s hall (it holds a Threshold Key)'],'portal')}
${jade('Breathbloom',['Holding 12 XP'],'breathbloom')}
${jade('The First',['Wellkeeper: judges the well’s offerings'],'first-liquid')}
${jade('Vaulter',['Wild: feed it Driftberries where it can’t see you looking'],'driftberries')}
${jade('Elder Wyrm',['No breath here: it will not fly'],'coral-dust')}
${jade('Onlooker',['Sneak and hold its gaze to pay XP in; stand and hold it to draw XP out','Holds 40 stray XP'],'xp-orb')}
${jade('Aberrant Enderman',['About to shriek: hold an Echo Shard or back off'],'echo-shard')}
${jade('Hoard Crystal',['Mined: 8 to 16 XP (Silk Touch keeps it)'],'hoard-crystal')}
${jade('Shelf Crystal Bud',['Growing slowly: a placed Drift field, paid in its XP'],'shelf-bud')}
${jade('Threshold Keeper',['Toughened for 2 players'],'trial-key')}
</div>
<p class="small">Each line has its own entry on Jade’s config page, so a server can hide any of them. The old “Not growing: no natural Drift field here” line on Shelf buds was dropped (PR 298), since it showed on nearly every bud. Mock-ups in the book’s style; numbers are examples.</p>`},

{title:'Information pages', html:`
<h2>JEI, REI, EMI, and the guide</h2>
<p>All three recipe viewers get an information page for every item, block and creature, so “what is this for?” has an answer. Since Dec 20 (PR 317) the same pages are in the game itself, in the Wayfarer’s Guide to the End. Here are three as the mod writes them:</p>
${info('portal','Rift Gate','A pair of linked portal blocks. Place the Anchor, carry the Tether, and place it where you want the other end; throw an Ender Pearl into either to cross. Each move cracks the gate a little; after six moves it breaks and needs an XP Altar. Placed within a dozen blocks of a First well, the First slowly mend its cracks.')}
${info('breathbloom','Breathbloom','Grows in the Breath Moss of Chorus Grove floors, thickest toward the Eyrie. It stands open and glows (light 6) wherever its domain lives, and shuts when the dragon is slain. Its power is set by where it stands: 15 at the centre of the domain falling to 1 at its edge, up to 2 more at a high Breath Tide (full moon), and none outside a domain.')}
${info('hoard-crystal','Hoard Crystal','Deep in an island’s core, in the Void Slate, the dragons’ trailed experience set into small veins. Mine one with an iron pickaxe or better and it drops nothing but experience, 8 to 16 points a block and 3 more for each level of Fortune. Silk Touch keeps the block itself.')}
<p class="small">Shortened where long. Seven creative tabs since PR 317: End Building Blocks, End Natural Blocks, End Functional Blocks, End Tools &amp; Travel, End Food &amp; Materials, End Enchanting &amp; Brewing, and End Creatures.</p>`},

{title:'The Wayfarer’s Guide', html:`
<h2>A book in the game, not a screen of numbers</h2>
<p>Every player is handed a Wayfarer’s Guide to the End the first time they join a world, and more are crafted from a Book and an Ender Pearl (PR 317). Its chapters say how the End works, and each is followed by a page for every item, block and creature it touches: the same pages the recipe viewers show. Type on the contents page to search every page by name; it reopens where you left it.</p>
${tb(['Chapter group','What it covers'],[
['Getting Started','What changed, and how to reach the End'],
['Travel','Rift Gates, potions, the Lattice and the void'],
['Dragons and Domains','Living domains, Chain Posts and what a dragon gives'],
['The First','Their wells, offerings and gifts'],
['Cities, Vaults and Enchanting','Vaults, Void Altars, Overcharge and the Relay'],
['Creatures','Everything that lives in the End'],
['The Land','Biomes, plants, crystals and stone'],
['Food and Brewing','What to eat out here, and the End Brewer'],
['Building','Stone, wood and brick of the End']])}
<p class="small">It is the one screen a player opens on purpose, and it carries no lore. With the End advancement tab (PR 313), it is how a player finds the mechanics nobody would guess from the blocks alone.</p>`},

{title:'Recipes for other mods', html:`
<h2>Exact numbers</h2>
<p>These recipes load only when their mod is present.</p>
<h3>Farmer’s Delight: the cutting board</h3>
${tb(['Input','Tool','Output'],[
[I('chorus-bale','Chorus Bale'),'Knife','9 Chorus Litter'],
[I('chorus-pith','Chorus Pith'),'Axe (strips)','Stripped Chorus Pith and Tree Bark'],
['Chorus wood, doors, trapdoors','Axe','Planks, as with any wood set'],
[I('coral-fan','Domain Coral Block'),'Pickaxe','4 Domain Coral']])}
<h3>Create</h3>
${tb(['Machine','Input','Output','Time'],[
['Millstone',I('coral-fan','Domain Coral'),'1 Coral Dust, plus 1 at 50%','100'],
['Millstone',I('bleached-fan','Bleached Domain Coral'),'1 Bone Meal, plus 1 at 25%','100'],
['Millstone',I('chorus-bale','Chorus Bale'),'9 Chorus Litter','150'],
['Crushing wheels','Domain Coral Block','3 Coral Dust, plus 1 at 50%','150'],
['Saw','Chorus Pith','Stripped Chorus Pith','50']])}
<p class="small">Times are Create’s processing time. Deployers count as players for drops. Stabilised Chorus Fruit counts as fruit for Farmer’s Delight, and its End dishes give Comfort and Nourishment only when it is installed.</p>`},

{title:'Soft dependencies', html:`
<h2>Runs the same without any of them</h2>
<p>Every integration is optional. Recipes carry a “mod loaded” condition, Jade, JEI, REI and EMI find the mod through their own plugin hooks, and code that touches another mod only runs when that mod is there.</p>
${tb(['Mod','The detail that matters'],[
['Spyglass Improvements','Its zoom only scales the field of view, which the sky’s lights follow; a spyglass worn in a Curios slot zooms with its key and does everything a raised one does, First-sight included'],
['Iris','Under a shader pack First-sight tints the fog violet instead of grading the screen; the storm deck, void shade and dome edge are drawn after the pack (PRs 300, 304)'],
['C2ME','World gen is thread safe and tested with it loaded (PR 273)'],
['ETF and EMF','A bundled pack, on only with ETF: variants for every creature texture, with glow layers drawn on GeckoLib mobs (PR 283)'],
['Curios, Accessories, Elytra Slot','Charm slots for the compass and spyglass; the back slot for the Dragonwing Elytra, which still burns in domains'],
['Aileron','The Dragonwing Elytra is an elytra to it: flight physics, campfire launches, Cloudskipper and Smokestack'],
['End Remastered','Not supported: it replaces the same stronghold and Eye loop, so frames take vanilla Eyes only']])}
<h3>Private or public</h3>
<p>One switch, presets.serverPreset, picks a set of three values: whether you can recall a Tether someone else holds, who may lift a Dragon Heart off its pedestal, and whether Relays in a living domain share a communal pool. Private is the default; each can still be set by hand (rift.recallFromOtherPlayers, dragon.heartRemoval, relay.communal). A fourth, whether Lattice Gates could be destroyed, went with the gates.</p>`}
]);

// =====================================================================
// HOW IT WAS BUILT
// =====================================================================
window.BOOK.add('build', [
{title:'The second playtest, built', html:`
<h2>PR 144: the Dec 16 fixes</h2>
<p class="lede">Rowen’s second playtest asked for eight things. PR 144 (merged in the early hours of Dec 16, UTC; 184 files) built them. This page is history: what PR 144 itself changed, and where a later PR moved it on.</p>
${tb(['Asked for','What PR 144 changed'],[
['Breathbloom range','Power comes from where a bloom stands: 15 at the domain’s centre to 1 at its edge, up to +2 at a high tide, 0 outside. The dragon-proximity wake is gone. Since PR 233 blooms also store XP'],
['Grazer breath','Three orbs of gathered breath on tethers: a hit pops one; it regrows where the Grazer is fed; two gone and it flees; the last is never taken. The orb dropped a Breath Bulb then; Breath Gel since PR 156'],
['The Drifter’s leap','Fixed and tested; a rider flung ashore from a full leap gets 60 ticks of slow falling. Since PR 227 the breach clears about 110 blocks'],
['More life in domains','Lushness from 1 at the centre to 0.35 at the edge; Breath Moss and Grove Sprout carpet the floor. Since PR 239 the domain’s life value drives it'],
['The storm clouds','A denser storm deck drawn to the view distance, calmer at new moon'],
['The void floor','The void-tear sea drawn as a moving portal surface; since PR 227, near-black, so the void reads as void'],
['Sky and spyglass','Lights never move with a spyglass; every portal light is a constellation of 4 to 7 stars'],
['First buildings','Shelters on the surface, built from End blocks. Since 1.0.0 (PR 245) the First live round a well, with no houses']])}
<p class="small">Also in it: Chorus nests hang beside the stem, Crystal Shelf islands read as shelf, and new unit tests for Grazer orbs, domain life, shelf shapes and the sky.</p>`},
{title:'PR 144 in motion', html:`
${pfilm('build_fixes','Four of PR 144’s fixes as they shipped: Breathbloom power by place, the Grazer’s three orbs, a lush domain, and the Drifter’s leap.')}`},

{title:'Three days of pull requests', html:`
${film('build_timeline','Every merge from PR 92 to PR 144 drawn where it landed in time (UTC), after the milestone run that came before.')}`},
{title:'Dec 15, merge by merge', html:`
<h2>Fifty-three merges in one day</h2>
${tb(['PRs','What landed'],[
['92–94','Sky spread fix and the Spyglass Improvements hotkey; End Cities at the domain edge, Domain Cities in amethyst; an overnight book refresh'],
['95–100','The Brewer moves to the cities and the Ingestor; Overcharge, Homing and Pinning; the Relay panel; Seeped Sculk; Guarded Vaults; gravity and Drift Crystals'],
['101–109','The alien sea floor; the full-size exit portal (removed Dec 16); the perch on a hill; First villages; creative tab and JEI and REI pages; decaying-city shulkers; riding the Drifter; the Lith'],
['112–121','Tear Frog and Tear Cube; Drifters follow the Lith; chorus trees and wood; EMI; hives, caves and the Seam Crawler; First roles; Breathblooms; the Kelp Forest; Aileron; final models'],
['122–140','Coral fans; sounds, music, Jade and the balance pass; Lattice Gates in villages (both gone since); sculk recession; the Shelf; rough Wastes; the dragon’s flight; First architecture over decaying purpur; the top vault; Mender, Gatherer, Wayfinder; the dome; offerings; compat; faster CI; spires; role looks'],
['141–143','Rowen’s verdicts on the maybes; the Vaulter becomes the Looper; the design book overhaul'],
['144','The second playtest’s fixes']])}
<p class="small">PR numbers are GitHub’s, shared with issues, so a few numbers are not merges. Times in the films are UTC.</p>`},

{title:'Four more days', html:`
${film('build_timeline2','Every merge from PR 145 to PR 320, Dec 16 to Dec 20, drawn where it landed (UTC), its height the PR number. Gold marks the big ones: the Vaulter, 1.0.0, the maybes, the Lattice Gate cut, the guide book and PR 320.')}`},
{title:'Dec 16 and 17, merge by merge', html:`
<h2>The ecosystem build, then 1.0.0</h2>
${tb(['PRs','What landed'],[
['145–172','The overnight ecosystem build from tickets T1 to T22: the Lith carries riders, paired frames, sky names, ground blocks, Lift Pads, flora and the Chain Post, three chorus types, Breath Gel, Grazer and Wyrm behaviour, the Eyrie and its Spire, the Vaulter (159), the Puffwisp, domain weather, Void enchantments, sounds for everything new, stability and coverage'],
['174–202','The life layer (breath, blinks, secondary motion) and a fresh-animations pass for every creature, from the First and the Hollow to the Lith'],
['188–220','Visual polish: crusted End Stone, five vaults, End Rod uses, the Wyrm’s curl, a far storm wall, the woven hive; structures rebuilt (First villages, Rift Gate shrines, the Threshold Ruin, XP Altar sites, Lattice Gate islands, the arrival room); compat for Dungeons and Taverns, Metal Bundles, Spelunkery, Field Guide and Farmer’s Delight'],
['221–244','The third playtest: End Cobblestone and the End Furnace, the locate command, End Stone as the ground, Better Clouds-style clouds, a black void, XP in Breathblooms, boss bars for attackers only, the new Chain Post and chorus trees, three prey mobs, the breath zone, the Spire and nest reworks, no Overworld furniture in End structures'],
['239–252','Version 1.0.0: the life value and wild dragons, the Keeper’s dungeon and the Threshold Stronghold, extra Rift Gates, the First’s wells, biomes by noise, Obsidian Wastes, Duskcap Forest and the Ribbons; tagged 1.0.0 in PR 252'],
['253–256','The Inverted Shelf, the Keeper’s companions, two flaky tests fixed']])}
<p class="small">113 merges across the two days (UTC), PR 145 to PR 257.</p>`},
{title:'Dec 18 to 20, merge by merge', html:`
<h2>The audit, the maybes, and the weak spots</h2>
${tb(['PRs','What landed'],[
['257–272','The feature audit: real uses for dead-end items, aimed spyglass travel and the sky rework, the “Lattice” disc, a crafted Ender Relay, remade prey and companion models, rare Peeled, the Hoard Crystal (266), XP Altars out of the Overworld, wild dragon models, the Threshold Stronghold’s rooms'],
['273–284','C2ME, a client check of everything, heal-spill XP and the Inverted Shelf in living domains (276), visual weak spots, the 3D item pack, First pilgrims in the Overworld, ETF for every mob, Pinstone and a Peeled made whole (284)'],
['285–305','The Elder Wyrm, the Onlooker and the Custodian; settled questions (docs/20); young dragons and dragon ages; the Breath Fen; First-sight; the Ribbons’ edges; Relay plots and camp scaffolding removed; faster ridden Drifters; Iris checks; the nest as a massif'],
['306–313','The Lattice Gates cut for the arrival court; the First’s table; young draconics that pay their way; Drift fields and Hoard Crystals at home; small life; the End advancement tab and the doc-truth pass'],
['314–320','Fair fights for dragons, the Keeper and the Aberrants; gates that say where they lead; the Wayfarer’s Guide and seven creative tabs; the Elder Wyrm’s safety at the breath’s edge; and PR 320: nothing generated is empty'],
['321–330','The Dec 20 weak spots: the XP economy closed, finds and threats in every thin biome, faster chunk generation, Rift Gate chains only on the dragon’s side, the First well as the way into the Lattice and its well roads, fading patch edges, the First’s quarries, smoke fixes on every seed']])}
<p class="small">73 merges, Dec 18 to Dec 20. The book’s own catch-up PRs (263, 267, 289, 307, 327) are in the count.</p>`},

{title:'The test pipeline', html:`
${film('build_pipeline','One pull request through the gates: build and unit tests, game tests, the smoke test on eight seeds (one fails, gets fixed, passes), the screenshot tour, review, and main.')}`},
{title:'How a change is checked', html:`
<h2>Four kinds of test, one review</h2>
${tb(['Gate','Command','What it catches'],[
['Unit tests','./gradlew build','Pure logic with no Minecraft types: the lattice, scaling, bloom power, Grazer orbs, Vaulter leaps, Keeper rules, the sky. 421 tests on main (124 at PR 144)'],
['Game tests','./gradlew runGameTestServer','A headless server runs every game test, each in a small structure template, and exits non-zero on a failure. 627 test methods in the source (300 at PR 144)'],
['Smoke test','./gradlew runSmokeTest','A dedicated server on a fresh normal world, for anything superflat cannot show: End terrain, dimension overrides, every structure’s contents'],
['Screenshot tour','scripts/tour.sh','A client under Xvfb flies to named stops and takes pictures; -PwithIris and -PwithC2me runs check the shader and threading cases'],
['Review','—','A separate agent reads every change before it merges']])}
<h3>Speed</h3>
<p>Continuous integration runs once per pushed commit, cancels a run a newer push has replaced, and always finishes on main. The smoke test is too slow for every commit, so it runs on demand after a few large merges: eight seeds (20261214, 4, 1, 77, 9001, −42, 123456789, 31337) in four parallel shards of two, about three minutes each. A smoke failure is fixed in a follow-up PR, as PR 308 did for the Wyrm’s spawn height and the perch hill.</p>
<p class="small">Seed 4 is in the list on purpose: its spawn cluster has satellites outside its own lattice cell.</p>`},
{title:'Rules every change follows', html:`
<h2>The house rules</h2>
<ul class="pr">
<li><b>Pure logic stays pure.</b> The lattice and the scale maths use no Minecraft types, so they unit test and will port to a later version cheaply.</li>
<li><b>World gen is thread safe.</b> C2ME runs it in parallel, so no world-gen code touches the live server level during noise or feature generation. Pinstone places by distance from the cluster centre, fixed at world creation, for exactly this reason, and the Keeper’s Survey finds its dungeon from the seed alone.</li>
<li><b>Every number is a config value.</b> Lattice and scale settings are read at startup; the rest can change on a running server.</li>
<li><b>Tooltips, never screens.</b> Every new item gets a one-line tooltip. The Relay panel (Rowen’s call) and the Wayfarer’s Guide book screen (PR 317) are the two exceptions.</li>
<li><b>Admin commands from day one.</b> A 32,000-block dimension cannot be tested by walking, so /endoverhaul can dump the lattice, jump to a cluster, force a domain state, light every link, and locate any structure.</li>
<li><b>Art and sound in two passes.</b> Re-pitched vanilla first so nothing waits on art, then final models and sounds.</li>
<li><b>The docs say only what is built.</b> A doc promise that was never built is corrected, not left standing (PR 312 struck four).</li>
</ul>
<h3>Decisions are written down</h3>
<p>Every call, whether Rowen’s or one made in his absence, goes into history/decision-log.md with its reason. When a later change overturns one, the old line is struck through, not deleted.</p>`}
]);

// =====================================================================
// CUT AND RESOLVED
// =====================================================================
window.BOOK.add('open', [
{title:'What went over the edge', html:`
${film('open_cut','The cuts in one film, up to PR 320: what was dropped goes into the void, and what was only put off goes on the shelf. The Lattice Gates and tear pockets went over on Dec 19.')}`},
{title:'Why each was cut', html:`
<h2>A cut is a decision, not a loss</h2>
${tb(['Cut','The reason, in full'],[
['An End ore, ingot or gear tier','Anything that upgrades diamond or netherite would make the End a gear treadmill. XP is the End’s power currency: Void Enchantments, Overcharge, Homing and Pinning'],
['Crystal tempering','Parking your best item on a pillar mid-fight and hurting the dragon on purpose is bad play, and it paid out what the plan already gives twice'],
['Still Reaches and the Void Shard','A biome of floating forms with nothing to do, and a shard with no job'],
['Tear Glass','Plain glass already blocks the stare'],
['Tear Seep','Bottling tears is End-only by design'],
['Drifter Roe','Small Drifters already spawn'],
['Void Lichen, Weathered End Stone, Brittle Chorus, Shelf Glass, Cracked End Stone Bricks','Flair with no use'],
['Spatial Anchoring’s extended tier, the Hush, phased Enderman movement','No job the rest of the design needed'],
['The deer and tripod Vaulters','The bodies, not the job: the job came back as the Looper, a chorus-husk inchworm, built in PR 159'],
['The Lattice Gates (PR 306)','They stood in the Wastes as dead ruins nobody could open. Their stones became the arrival court beside each satellite arrival room; the Lattice stays, entered by stepping into a First well (325) or drinking a Sealed First Liquid'],
['Tear pockets (PR 306)','Framing a Dimensional Tear in Crying Obsidian cost a whole Rift Gate pair for the same cold rooms an Ancient City’s First frame opens for free, and nothing told a player it was there. A framed tear stays a tear']])}
<p>The test for keeping something: it needs a job nothing else does, and a reason to exist in this End rather than any other. Dragonscale gear is the exception that proves the rule: it has a job, but the Dragonwing Elytra and the Anchored upgrade do enough of it for now. ${st('Later')}</p>`},

{title:'Cut since PR 144', html:`
<h2>Smaller cuts, Dec 16 to 20</h2>
<p>Not every cut was a whole system. These went in ordinary merges, each with a line in the decision log.</p>
${tb(['What went','PR','What happens instead'],[
['The Breath Bulb','156','Breath Gel replaces it. Grazers give no Dragon’s Breath'],
['First villages','245','Generated villages became First well sites: the well is their portal, and they build cairns and tend chorus around it'],
['XP Altars in the Overworld','268','The altar is crafted. Its structure tag is empty, so a datapack can bring it back'],
['Starsight','293','Folded into First-sight, which names and aims at stars'],
['Relay plots in villages, scaffolding at the stronghold camp','296','Rowen’s call: Relays stay out of Overworld villages, and the pillagers’ survey camp has no scaffolding'],
['The Lattice Gates and tear pockets','306','The arrival court; the Sealed First Liquid trip, then the First well itself (325)']])}
<h3>Promises the docs made and the code never kept</h3>
<p>PR 312 struck four lines from the docs rather than leave them standing.</p>
${tb(['The promise','Now'],[
['Bottling a Grazer’s breath','Not built. Grazers give Breath Gel'],
['Echo Shards doing something to the Warden','Not built'],
['A Keeper Eye that staggers, and its drop','Not built'],
['A container made from a cracked shell','Not built']])}`},

{title:'What replaced vanilla', html:`
${pfilm('open_replaced','Six vanilla things and what stands in their place: the dragon, End gateways, city chests, brewing stands, ender chests and the stronghold ring, now 3 to 11 Threshold Strongholds a cluster.')}`},

{title:'The timers after a kill', html:`
${film('open_timers','The Destabilised timers on a log clock: Grazers, Wyrms, Ingestors and coral, shulkers, and the cities, from the kill to ten days after.')}`},
{title:'Resolved, in numbers', html:`
<h2>The Dec 14 answers, measured</h2>
<h3>Destabilised timers</h3>
${lbars([['Breath Grazers',5,'5 minutes'],['Wyrms',1440,'1 day'],['Ingestors and coral',2880,'2 days'],['Shulkers',10080,'7 days'],['End Cities',14400,'10 days',1]])}
<p class="small">Minutes on a log scale. A Dragon Heart placed in a cleared domain shelters what is in its zone, and a resummoned dragon can wake bleached coral.</p>
${tb(['Question','The number'],[
['Cluster spacing','4,000 Overworld blocks, 32,000 End; 6,000 as the alternative'],
['Enderman stare','Three seconds before they take offence'],
['Rift Gate wear','Six moves crack it; the seventh breaks it'],
['Rift Gate recipe','A Nether Star, two Lodestones, two Shulker Shells, four Crying Obsidian'],
['Dragonwing Elytra','864 durability, worn four times faster in a living domain'],
['End Respawn Anchor','A Recovery Compass, four Echo Shards, four Crying Obsidian'],
['Eyrie Vault','A Rift Gate pair, a Drifting Eye and a Sealed First Liquid, plus two rolls']])}`}
]);

// The back cover stays last: move 'Settled' after the pages added above.
{ const PG = window.BOOK.pages, i = PG.findIndex(p => p.ch === 'open' && p.cls === 'back'), last = PG.map(p => p.ch).lastIndexOf('open');
  if (i >= 0 && last > i){ const [b] = PG.splice(i, 1); PG.splice(last, 0, b); } }
}
