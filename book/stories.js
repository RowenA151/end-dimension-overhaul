// The three stories, in story order. A scene without `f` is still being made and shows as a plain line.
// To add one: put its mp4 (H.264, under 32 MB, moov first) in films/ with a poster of the same name (.jpg), and fill in
// f (the name) and t (its length). more/stories.pages.js draws the pages, player.js plays them. Videos stay out of git.
window.STORIES = [
  {id:'traveler', title:'The Same Door', lede:'One traveler goes through a door in the ground, and stays.', scenes:[
    {n:'The Same Door', f:'traveler-01', t:'1:12'}, {n:'Far Shore', f:'traveler-02', t:'1:13'}, {n:'The Well', f:'traveler-03', t:'1:06'}, {n:'Below'}, {n:'The Fall'}, {n:'The Grove'}, {n:'The Keeper'}, {n:'The Eyrie'}, {n:'The Chain Breaks'}, {n:'The Sky'}]},
  {id:'friends', title:'The Four Friends', lede:'Ten years later, four friends from Nettlecombe find the same door.', scenes:[
    {n:'Nettlecombe', f:'friends-01', t:'2:33'}, {n:'Under the Hill'}, {n:'Run'}, {n:'Two Hundred and Seven'}, {n:'What We Owe'}, {n:'The Keeper'}, {n:'The Second Chain'}]},
  {id:'lore', title:'What Happened Here', lede:'Long before either of them. One of the First tells it.', scenes:[
    {n:'Loose Ground', f:'lore-01', t:'1:16'}, {n:'The Egg'}, {n:'The Country Above'}, {n:'What Went Under'}, {n:'The Last Work'}, {n:'Ten Steps'}]}];
