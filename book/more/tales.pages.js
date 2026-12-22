// Pages the in-game guide has no text for: a first session as a story, the End's past, its sound, other mods, the design.
// guide.pages.js puts them in their chapters.
{
const {tb, film, pfilm, fig} = window.CK;
const page = (title, html) => ({title, html:`<h2>${title}</h2>${html}`});
const reel = (scene, title, cap, pick) => ({title, html:(pick ? pfilm : film)(scene, cap)});
const pic = (f, cap) => `<figure class="shot low"><img src="shots/${f}.jpg" alt="${cap}" loading="lazy"><figcaption>${cap}</figcaption></figure>`;
const tunes = L => `<ul class="tunes">${L.map(([f, n, w]) => `<li><button type="button" data-tune="${f}" aria-pressed="false"><span><b>${n}</b> <i>${w}</i></span></button></li>`).join('')}</ul>`; // tunes.js plays them

window.SESSION = [
  page('A first session', `<p class="lede">What the first few nights look like, if you do not read the rest of this book.</p>
<p>You throw an Eye of Ender and follow it. It does not lead to a stronghold. It leads to something smaller, a few hundred blocks short of one: a half-buried stair with pillagers camped round it.</p>
<p>In the storeroom below, a chest holds a map of islands with a dragon in the middle. The portal frame next door already has two Eyes in it. You add two more and step in.</p>
<p>You come out in a quiet, roofless room on an island in the dark. One gate in the corner is wrapped in gold chain. The others are lit.</p>`),
  reel('intro_fs_eye', 'Following the Eye', 'Not to a stronghold, but to something smaller in front of it.'),
  reel('intro_fs_vault', 'The map and the frame', 'The storeroom’s two maps, and the last two Eyes.'),
  reel('intro_fs_arrival', 'A quiet room', 'The arrival room, the chained gate, and the island outside.'),
  page('The key', `<p>One of the lit gates throws you a very long way, to a shaft in an island far out in the Wastes. At the bottom is a tiled hall, and something standing in it that you took for a statue.</p><p>It gets up.</p><p>When it is over it has left a key on the floor. Back in the quiet room the key turns, the chains drop, and the gate in the corner opens on the dragon’s island.</p>`),
  reel('intro_fs_keeper', 'The Keeper', 'Dormant, rising, and what it does once it has seen you.'),
  page('The dragon’s island', `<p>The dragon is curled up asleep and lets you be, as long as you let it be. Nothing grows close to it. Past that, everything does: slow animals grazing the clouds with their mouths open, serpents turning in the breath, light on every surface.</p><p>You try to glide off the hill. A post with a chain on it explains why nobody does that.</p><p>You come back with friends, and one night you kill it.</p>`),
  reel('intro_fs_kill', 'The kill', 'The storm falls out of the sky as fog, and the chains on the island snap one after another.'),
  reel('intro_fs_home', 'From home', 'Back in the Overworld, people look up and see lights that were not there yesterday.'),
  page('Or leave it alone', `<p>Nobody has to do the last part. Here is the same week with the dragon left alive.</p>${tb(['Day',''],[
    ['1','A Keeper’s key, a Rift Gate of your own, and one road to the Eyrie.'],
    ['2','An afternoon near the sleeping dragon. Experience falls out of the air, and now and then a scale.'],
    ['3','Dragon’s Breath, bottled from flowers. No fight.'],
    ['4','A Breath Grazer on a lead, or a Wyrm’s egg set down to hatch.'],
    ['5','A city at the domain’s edge, still whole, with its shulkers still awake.'],
    ['6','A Void Drifter ridden out over nothing to a First well.'],
    ['7','A star locked through a spyglass, a step into the well, and the far side of the world.']])}<p>Alive, a dragon pays in things that keep coming. Dead, it pays once, and very well.</p>`)];

window.TALES = {
lore: [
  page('What happened here', `<p class="lede">Nobody tells you any of this. It is lying about for you to find.</p>
<p><b>The First.</b> Pale stone in black air, some chorus, and them, at wells of their own liquid. The islands drifted. It suited them.</p>
<p><b>The egg.</b> It fell from somewhere above, and round it the ground held still. They set it on a stone and kept it. Then what had laid it came looking.</p>
<p><b>The country above.</b> The dragons had a world of their own up there, wet and full of life. Through the hole one of them made, all of it came down into the End. Nearly everything that grazes, hunts or swims here came with it. What did not fit is still up there: the sky layer.</p>
<p><b>What went under.</b> The old islands could not carry a second land. The oldest sank with their wells still lit, and four hundred and twelve of the First would not leave them. Sculk grows where a First fades, so it lies thick down there.</p>
<p><b>The last work.</b> Ground that held still was an illness to the First. Their wells soured into Void Tears and they began to set. Before they finished they built the purpur cities, heavy and square. Then they forgot themselves, and the dragons kept what was left. Those are the Endermen.</p>
<p><b>The way out.</b> Some of them got as far as the Deep Dark and built the Ancient Cities, each round a great door that points somewhere further on. Nobody knows if anyone got through.</p>
<p><b>The builders.</b> Much later people came down from the Overworld, followed the Eyes, drew maps, set a guard, and left.</p>`),
  reel('lore_history', 'The same, as a film', 'Five ages in a minute and a half.'),
  page('Reading a ruin', `<p>Look at the shapes and you know who built it.</p>${tb(['Built by','Shapes','Stone and light'],[
    ['The First','Arches that do not quite meet, standing stones','Void Slate, Fragment Rubble, teal light from below'],
    ['The First, near the end','Square and heavy towers','Purpur, End Rods, magenta glass'],
    ['The dragons','Ribs, pillars, growth','Obsidian, crystal, coral'],
    ['The builders','Corridors and chained frames','Stone brick, chains, soul lanterns']])}<p>Mixed shapes always mean something. A city that has started to grow First stone back over its purpur is a city whose dragon is dead.</p>`),
  reel('lore_arch', 'Three architectures', 'The same blocks, built three ways.'),
  page('Things that tell it', tb(['Find','What it says'],[
    ['The arrival court','The First came this way long before you, through a door now laid flat in the paving.'],
    ['An Echo Shard','One of the First faded here.'],
    ['Pinstone','A dragon held this island still for so long that the rock forgot how to move.'],
    ['Amethyst on a city','A dragon still holds this place.'],
    ['Tears in a city’s floor','The wells are coming back.'],
    ['The Custodian','One of them would not leave.'],
    ['A Keeper’s Survey','The builders kept a close eye on their own guards.']])),
  page('Vanilla, reread', `<p>Nothing about the old game changes. It just turns out to have had reasons.</p>${tb(['You always knew','Why'],[
    ['Enderman sounds are speech played backwards','It was a language. The First still speak it forwards.'],
    ['Endermen carry blocks','The dragons had them carry stone. Nobody has told them to stop.'],
    ['Phantom Membrane mends an elytra','Both came from here. Phantoms are the shadows of Wyrms.'],
    ['Endermen attack when you look at them','Looking is how the First ask a name, and an Enderman has none.'],
    ['Cats keep phantoms off','Cats can see them properly.'],
    ['Chorus fruit moves you at random','Space is loose. Grown where a dragon holds it still, the fruit goes straight.'],
    ['Sculk, and the Warden','What the First leave behind them, and what became of a lot of it.']])}`)],
sound: [
  page('Sound and music', `<p class="lede">The End should make you turn the volume up.</p><p>Most of it is quiet, so what you do hear means something. Every creature has a voice of its own: a call, a step, a hurt, a death, and a sound for each thing it can do to you. You can tell what is behind you without turning round.</p><p>The bestiary’s trailers play them. Press <b>Sound</b> under any one.</p>${tb(['Where','What you hear'],[
    ['A living domain','A low bed that swells with the life round you, wingbeats, chains a long way off'],
    ['A cleared domain','Almost nothing'],
    ['A First well','Sculk, and them talking'],
    ['The Wastes','Now and then, something calling'],
    ['Crystal Shelf','The crystals ring'],
    ['Void Kelp Forest','Tears lapping under the islands'],
    ['The Lattice','A hum that climbs as you go faster']])}`),
  page('The End’s music', `<p>It has its own music: more than thirty pieces, and one tune of five notes runs through all of it, the call of the First. Some pieces are nearly empty on purpose.</p><p>The land picks what plays. A living domain blends its own in, a fight takes over, and now and then a creature close by brings in a phrase of its own.</p>${tunes([
    ['wastes_far_shore','Far Shore','The Wastes, on slow piano'], ['alone_no_one_here','No One Here','The Wastes, with almost nothing in it'], ['margin_they_remember','They Remember','The First Margin'],
    ['grove_grown_thick','Grown Thick','The Chorus Grove'], ['kelp_slow_water','Slow Water','The Void Kelp Forest'], ['shelf_held_in_air','Held in Air','The Crystal Shelf, on glass'],
    ['inverted_upfall','Upfall','The Inverted Shelf: the tune upside down'], ['cave_small_lights','Small Lights','A Lantern Hollow'], ['deep_no_floor','No Floor','The deep layer'],
    ['domain_wingbeat','Wingbeat','A living dragon’s land, on horns'], ['fight_the_chain_breaks','The Chain Breaks','A dragon fight'], ['sky_unchained','Unchained','The sky']])}`),
  reel('sound_horn', 'The horn', 'Blow a goat horn in the End and it comes back twice, lower each time.')],
mods: [
  page('With other mods', `<p>None of these is needed. Each works better with the End if you have it.</p>${tb(['Mod','What it gets'],[
    ['Jade','A line on every block and creature that has a state worth knowing'],
    ['JEI, REI, EMI','A page for every item, block and creature, the same text as the guide in this book'],
    ['Curios, Accessories','A slot for the Draconic Compass and Amethyst Spyglass; an elytra slot for the Dragonwing Elytra'],
    ['Spyglass Improvements','Its key raises the Amethyst Spyglass, and First-sight works through it'],
    ['Aileron','The Dragonwing Elytra flies by its rules'],
    ['Farmer’s Delight','Cutting board recipes for chorus wood and coral'],
    ['Create','Saws, millstones and crushing wheels take the End’s wood and coral'],
    ['Quark','Its chests leave End Cities their vaults'],
    ['Enderman Overhaul','Its End Endermen keep to living domains and leave the First alone'],
    ['Map Atlases, Antique Atlas','An icon for each kind of gate, and art for each biome'],
    ['ETF and EMF','Three looks for every creature'],
    ['Field Guide','An entry for every creature'],
    ['C2ME, Distant Horizons, Iris','Tested together: the whole End generates and draws with them on']])}<p class="small">End Remastered is not supported. It replaces the same strongholds and Eyes.</p>`),
  reel('compat_mods', 'Together', 'A few of them at work in the End.')],
design: [
  page('How it is designed', `<p class="lede">The End is a place to live in, cross and change. It is not a dungeon.</p>
<p><b>Nothing is locked behind a kill.</b> Killing a dragon pays, and so does leaving it alone.</p>
<p><b>The world shows what changed.</b> Coral bleaches, moss greys, chains fall, a light comes on in the sky. You never need a message to know.</p>
<p><b>No screens.</b> You hardly ever see one out there. You throw things into wells, hang them on crystals, give them to people. Every item says what it does in one line.</p>
<p><b>Finding your way is a skill.</b> Read the clouds, the arches, which way a mote drifts.</p>
<p><b>Everything has a use.</b> If a block or a creature has no job, it is not here.</p>
<p><b>Cold, vast and old.</b> Most of the End is empty on purpose, so that a light in it means something.</p>`),
  page('How big it is', `<p>One block in the Overworld is eight in the End, just as one block in the Nether is eight in the Overworld. Walking it is slow on purpose. Gates, wells and stars are how you cross it.</p>${tb(['One step','is worth'],[['In the Nether','8 blocks of Overworld, 64 of End'],['In the Overworld','8 blocks of End'],['In the End','An eighth of a block at home']])}<p>So the dragons’ islands, a short trip apart on a map of the Overworld, are tens of thousands of blocks apart out here. That distance is the point. It is what makes a road worth building.</p>`),
  {title:'One spot, three worlds', html:fig('scale','A Nether block, an 8x8 patch of Overworld, a 64x64 plate of End.','', 'tall')},
  reel('intro_sc_lattice', 'Where the dragons are', 'Every cluster is placed from the seed, so the Overworld and the End always agree.'),
  {title:'Roll a seed', html:fig('intro_sc_seed', 'Seven by seven clusters from one seed.', '<button type="button" data-act="seed">New seed</button><button type="button" data-act="space">Spacing 4,000 / 6,000</button><button type="button" data-act="dim">Overworld / End</button>', 'tall')},
  page('In layers', `${pic('g-sky-storm-over', 'The sky')}${pic('g-land-grove-high', 'The islands')}${pic('g-deep-shoal', 'The deep')}<p>First the islands. Then the dark under them, for anyone who looks for a way down. The sky last, once there is no chain to hold you.</p>`)]};
}
