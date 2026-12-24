// Pages the in-game guide has no text for: a first session as a story, the End's past, its sound, other mods, the design.
// guide.pages.js puts them in their chapters.
{
const {tb, show} = window.CK;
const page = (title, html) => ({title, html:`<h2>${title}</h2>${html}`});
const pic = (f, cap) => `<figure class="shot low"><img src="shots/${f}.jpg" alt="${cap}" loading="lazy"><figcaption>${cap}</figcaption></figure>`;
const tunes = L => `<ul class="tunes">${L.map(([f, n, w]) => `<li><button type="button" data-tune="${f}" aria-pressed="false"><span><b>${n}</b> <i>${w}</i></span></button></li>`).join('')}</ul>`; // tunes.js plays them

// a page that opens on a film
const filmed = (id, title, html) => ({title, cls:'filmed', html:`${show(id)}<h2>${title}</h2>${html}`});

window.SESSION = [
  filmed('fs-eye', 'Following the Eye', `<p>You throw an Eye of Ender and follow it. It does not lead to a stronghold. It leads to something smaller, a few hundred blocks short of one: a half-buried stair with pillagers camped round it.</p>`),
  filmed('fs-frame', 'The map and the frame', `<p>In the storeroom below, a chest holds a map: a ring of strongholds. On the other side of the one in the middle, in the End, sleeps a dragon.</p><p>The portal frame next door already has two Eyes in it. You add what is missing and step in.</p>`),
  filmed('fs-arrival', 'A quiet room', `<p>You come out in a roofless room on an island in the dark. A gate in the corner is wrapped in chains. Throw a pearl at it and nothing happens.</p><p>Outside, past the wall, a second gate stands open.</p>`),
  filmed('fs-keeper', 'The Keeper', `<p>The open gate throws you a very long way, to a shaft in an island far out in the Wastes. At the bottom is a tiled hall, and in it a heap of broken stone.</p><p>It gets up. When it is over, it has left a key on the floor.</p>`),
  filmed('fs-kill', 'The kill', `<p>Back in the quiet room the key turns, the chains drop, and the gate opens on the dragon’s island. The dragon lets you be, as long as you let it be. Slow animals graze the clouds with their mouths open.</p><p>You try to glide off the hill, and a post with a chain on it explains why nobody does that. So you come back with friends, and one night you kill it.</p>`),
  filmed('fs-home', 'From home', `<p>Back in the Overworld, people look up and see new lights among the stars. Every one of them is a Rift Gate, hanging where it stands in the End.</p>`),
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
  page('Nobody tells you', `<p class="lede">Nobody tells you any of this. It is lying about for you to find.</p>
<p><b>The First.</b> Pale stone in black air, some chorus, and them, at wells of their own liquid. The islands drifted. It suited them.</p>
<p><b>The egg.</b> It fell from somewhere above, and round it the ground held still. They set it on a stone and kept it. Then what had laid it came looking.</p>
<p><b>The country above.</b> The dragons had a world of their own up there, wet and full of life. Through the hole one of them made, all of it came down into the End. Nearly everything that grazes, hunts or swims here came with it. What did not fit is still up there: the sky layer.</p>
<p><b>What went under.</b> The old islands could not carry a second land. The oldest sank with their wells still lit, and many of the First would not leave them. One of them counted four hundred and twelve from its own stones. Sculk grows where a First fades, so it lies thick down there.</p>
<p><b>The last work.</b> Ground that held still was an illness to the First. Their wells soured into Void Tears and they began to set. Before they finished they built the purpur cities, heavy and square. Then they forgot themselves, and the dragons kept what was left. Those are the Endermen.</p>
<p><b>The way out.</b> All that time some of the First were leaving. They got as far as the Deep Dark and built the Ancient Cities, each round a great door that points somewhere further on. Nobody knows if anyone got through.</p>
<p><b>The builders.</b> Much later people came up from the Overworld, followed the Eyes, drew maps, set a guard, and left.</p>`),
  filmed('lr-arch', 'Reading a ruin', `<p>Look at the shapes and you know who built it.</p>${tb(['Built by','Shapes','Stone and light'],[
    ['The First','Arches that do not quite meet, standing stones','Void Slate, Fragment Rubble, teal light from below'],
    ['The First, near the end','Square and heavy towers','Purpur, End Rods, magenta glass'],
    ['The dragons','Nests, ribs, furrows, nothing square','Bone, crystal, coral, scorched stone'],
    ['The builders','Corridors and chained frames','Stone brick, chains, soul lanterns']])}<p>Mixed shapes always mean something. A city that has started to grow First stone back over its purpur is a city whose dragon is dead.</p>`),
  page('Things that tell it', tb(['Find','What it says'],[
    ['The arrival court','The First came this way long before you, through a door now laid flat in the paving.'],
    ['An Echo Shard','One of the First faded here.'],
    ['Pinstone','A dragon held this island still for so long that the rock forgot how to move.'],
    ['Amethyst on a city','A dragon still holds this place.'],
    ['Tears in a city’s floor','What the wells soured into is rising.'],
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
  page('What you will hear', `<p class="lede">The End should make you turn the volume up.</p><p>Most of it is quiet, so what you do hear means something. Every creature has a voice of its own: a call, a step, a hurt, a death, and a sound for each thing it can do to you. You can tell what is behind you without turning round.</p><p>Under those calls, many of them never fall quite silent. A furnace burns in a dragon’s chest, a storm turns over in a Veilwing’s, water sloshes in a Drifter’s hollow hull.</p><p>Press <b>Sound</b> on any film in this book to hear them.</p>${tb(['Where','What you hear'],[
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
  filmed('sn-horn', 'The horn', `<p>Blow a goat horn in the End and it comes back twice, lower each time. Blow one within 24 blocks of a well and its First stop and turn to face you. They like Dream best, then Yearn and Sing.</p>`)],
mods: [
  page('What it does with other mods', `<p>None of these is needed. Each works better with the End if you have it.</p>${tb(['Mod','What it gets'],[
    ['Jade','A line on every block and creature that has a state worth knowing'],
    ['JEI, REI, EMI','A page for every item, block and creature, the same text as the guide in this book'],
    ['Curios, Accessories','A slot for the Draconic Compass and Amethyst Spyglass; an elytra slot for the Dragonwing Elytra'],
    ['Spyglass Improvements','Its key raises the Amethyst Spyglass, and First-sight works through it'],
    ['Aileron','The Dragonwing Elytra flies by its rules'],
    ['Farmer’s Delight','Cutting board recipes for chorus wood and coral, and the End’s dishes in the Cooking Pot'],
    ['Create','Saws, millstones and crushing wheels take the End’s wood and coral'],
    ['Alex’s Mobs','Its End creatures keep to the lands that suit them, and a Mysterious Worm dropped into the open sea of tears calls the Void Worm'],
    ['Crafting table, furnace and anvil mods','Chorus wood gets its own tables, and an End Furnace takes the first furnace upgrades'],
    ['Quark','Its chests leave End Cities their vaults'],
    ['Enderman Overhaul','Its End Endermen keep to living domains and leave the First alone'],
    ['Map Atlases, Antique Atlas','An icon for each kind of gate, and art for each biome'],
    ['ETF and EMF','Three looks for every creature'],
    ['Field Guide','An entry for every creature'],
    ['C2ME, Distant Horizons, Iris','Tested together: the whole End generates and draws with them on'],
    ['End Remastered','Our small frame takes its eyes instead of Eyes of Ender']])}`)],
design: [
  page('The rules it is built by', `<p class="lede">The End is a place to live in, cross and change. It is not a dungeon.</p>
<p><b>Nothing is locked behind a kill.</b> Killing a dragon pays, and so does leaving it alone.</p>
<p><b>The world shows what changed.</b> Coral bleaches, moss greys, chains fall, a light comes on in the sky. You never need a message to know.</p>
<p><b>No screens.</b> You hardly ever see one out there. You throw things into wells, hang them on crystals, give them to people. Every item says what it does in one line.</p>
<p><b>Finding your way is a skill.</b> Read the clouds, the arches, which way a mote drifts.</p>
<p><b>Everything has a use.</b> If a block or a creature has no job, it is not here.</p>
<p><b>Cold, vast and old.</b> Most of the End is empty on purpose, so that a light in it means something.</p>`),
  page('How big it is', `<p>One block in the Overworld is eight in the End, just as one block in the Nether is eight in the Overworld. Walking it is slow on purpose. Gates, wells and stars are how you cross it.</p>${tb(['One step','is worth'],[['In the Nether','8 blocks of Overworld, 64 of End'],['In the Overworld','8 blocks of End'],['In the End','An eighth of a block at home']])}<p>So the dragons’ islands, a short trip apart on a map of the Overworld, are tens of thousands of blocks apart out here. That distance is the point. It is what makes a road worth building.</p>`),
  page('Where the dragons are', `<end-map view="far"></end-map><p>Every cluster is placed from the world’s seed, in both worlds at once, so the Overworld and the End always agree. A main stronghold (the red X) stands right under its Eyrie, and every Threshold Stronghold under its arrival room.</p><p>Neighbouring dragons live about 4,000 blocks of Overworld apart. In the End that is 32,000.</p>`),
  page('In layers', `${pic('g-sky-storm-over', 'The sky')}${pic('g-land-grove-high', 'The islands')}${pic('g-deep-shoal', 'The deep')}<p>First the islands. Then the dark under them, for anyone who looks for a way down. The sky last, once there is no chain to hold you.</p>`)]};
}
