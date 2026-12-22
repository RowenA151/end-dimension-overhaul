// The three stories, in story order. A scene without `f` is still being made and shows as a plain line.
// To add one: scripts/book-film.sh puts its mp4 and poster in films/; the live book may hold 256 MiB in all. Then fill in
// f (the name) and t (its length). more/stories.pages.js draws the pages, player.js plays them. Videos stay out of git.
window.STORIES = [
  {id:'traveler', title:'The Same Door', lede:'One traveler goes through a door in the ground, and stays.', scenes:[
    {n:'The Same Door', f:'traveler-01', t:'1:12'}, {n:'Far Shore', f:'traveler-02', t:'1:13'}, {n:'The Well', f:'traveler-03', t:'1:06'}, {n:'Below', f:'traveler-04', t:'1:13'}, {n:'The Fall', f:'traveler-05', t:'1:02'}, {n:'The Grove', f:'traveler-06', t:'0:40'}, {n:'The Keeper', f:'traveler-07', t:'1:40'}, {n:'The Eyrie', f:'traveler-08', t:'1:40'}, {n:'The Chain Breaks', f:'traveler-09', t:'1:19'}, {n:'The Sky', f:'traveler-10', t:'1:41'}]},
  {id:'friends', title:'The Four Friends', lede:'Ten years later, four friends from Nettlecombe find the same door.', scenes:[
    {n:'Nettlecombe', f:'friends-01', t:'2:33'}, {n:'Under the Hill'}, {n:'Run'}, {n:'Two Hundred and Seven'}, {n:'What We Owe'}, {n:'The Keeper'}, {n:'The Second Chain'}]},
  {id:'lore', title:'What Happened Here', lede:'Long before either of them. One of the First tells it.', scenes:[
    {n:'Loose Ground', f:'lore-01', t:'1:16'}, {n:'The Egg', f:'lore-02', t:'1:09'}, {n:'The Country Above', f:'lore-03', t:'2:02'}, {n:'What Went Under', f:'lore-04', t:'1:32'}, {n:'The Last Work', f:'lore-05', t:'1:41'}, {n:'Ten Steps', f:'lore-06', t:'1:50'}]}];
