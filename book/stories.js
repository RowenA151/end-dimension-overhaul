// The three stories, in story order. A scene without `f` is still being made and shows as a plain line.
// To add one: scripts/book-film.sh puts its mp4 and poster in films/; the live book may hold 256 MiB in all. Once that is
// full, upload the mp4 to the book's artifact as an asset and give its address in u. Then fill in
// f (the name) and t (its length). FILMPAGE below draws the pages, player.js plays them. Videos stay out of git.
window.STORIES = [
  {id:'traveler', title:'The Same Door', lede:'One traveller goes through a door in the ground, and stays.', scenes:[
    {n:'The Same Door', f:'traveler-01', t:'1:12'}, {n:'Far Shore', f:'traveler-02', t:'1:13'}, {n:'The Well', f:'traveler-03', t:'1:06'}, {n:'Below', f:'traveler-04', t:'1:13'}, {n:'The Fall', f:'traveler-05', t:'1:02'}, {n:'The Grove', f:'traveler-06', t:'0:40'}, {n:'The Keeper', f:'traveler-07', t:'1:40'}, {n:'The Eyrie', f:'traveler-08', t:'1:40'}, {n:'The Chain Breaks', f:'traveler-09', t:'1:19'}, {n:'The Sky', f:'traveler-10', t:'1:41'}]},
  {id:'friends', title:'The Four Friends', lede:'Ten years later, four friends from Nettlecombe find the same door.', scenes:[
    {n:'Nettlecombe', f:'friends-01', t:'3:02'}, {n:'Under the Hill', f:'friends-02', t:'2:08', u:'/_blob/1ccc18d902aa7b61139bc2c83884b350'}, {n:'Run', f:'friends-03', t:'1:39', u:'/_blob/9dd7f0fda13c3ba1cd61c6d56c269022'}, {n:'Two Hundred and Seven', f:'friends-04', t:'2:50', u:'/_blob/00b93458815472d607612227a9106db3'}, {n:'What We Owe', f:'friends-05', t:'2:02', u:'/_blob/4d6e592009b8d20f94b460da25bec6bd'}, {n:'The Keeper', f:'friends-06', t:'2:02', u:'/_blob/610d29a9c92199bb26cf5f745349ca8d'}, {n:'The Second Chain', f:'friends-07', t:'2:25', u:'/_blob/364246102ee2b8bc21a47d0cd79bb472'}]},
  {id:'lore', title:'What Happened Here', lede:'Long before either of them. One of the First tells it.', scenes:[
    {n:'Loose Ground', f:'lore-01', t:'1:03'}, {n:'The Egg', f:'lore-02', t:'0:55'}, {n:'The Country Above', f:'lore-03', t:'1:53'}, {n:'What Went Under', f:'lore-04', t:'1:11'}, {n:'The Last Work', f:'lore-05', t:'1:47'}, {n:'Ten Steps', f:'lore-06', t:'1:30'}]}];

// Who eats whom, one film a chain; the bestiary opens with them.
window.CHAINS = {id:'chains', title:'Who eats whom', lede:'What feeds what, one stretch of the End at a time.', scenes:[
    {n:'The Chorus Grove', f:'chain-breath', t:'0:56', u:'/_blob/17c9283dcd5054b94b3d1413fc3d4c8d', who:['Eyrie Sovereign','Breath Grazer','Chorus Moth','Chorus Crawler','The First']},
    {n:'A tear pool', f:'chain-tears', t:'0:53', u:'/_blob/5cc009fc99a1d29567bec98cc636380a', who:['Tear Cube','Tear Frog','Void Mote','The First']},
    {n:'The Obsidian Wastes', f:'chain-stone', t:'1:02', u:'/_blob/292cfa3f7b30fb27f603e6e222e9d89c', who:['Scutter','Seam Crawler','Shardmole','The First']}, {n:'The open sky', f:'chain-sky', t:'0:48', u:'/_blob/8dbd1044bc3600172f4a13cfbaf8b118', who:['Skyray','Moonfish','Skylance','Wyrm','Veilwing','Rasp']}]};

{
const row = (s, i) => s.f ? `<li><button type="button" data-film="${s.f}"${s.u ? ` data-src="${s.u}"` : ''} aria-pressed="false"><b>${i + 1}. ${s.n}</b><i>${s.t}</i></button></li>` : `<li class="soon"><span><b>${i + 1}. ${s.n}</b><i>In the making</i></span></li>`;
// a list of films as a page: a player on top, the films below; `note` stands under them
window.FILMPAGE = (S, note = 'Scenes play on one after another. Players and animals move with Fresh Moves by IthanMendoza and Fresh Animations by FreshLX.', more = '') => { const first = S.scenes.find(s => s.f);
  return {title:S.title, html:`<h2>${S.title}</h2><p class="lede">${S.lede}</p>${first ? `<div class="story"><video playsinline preload="none" poster="films/${first.f}.jpg" aria-label="${S.title}"></video><button type="button" class="big" aria-label="Play">\u25B6</button><p class="wait" role="status"></p></div>` : ''}
<ol class="scenes">${S.scenes.map(row).join('')}</ol>${more}${first && note ? `<p class="small">${note}</p>` : ''}`}; };
}
