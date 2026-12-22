// Draws book/shots/beasts.png, the sheet of portraits on the bestiary's first page, from the book's own models.
// Usage: NODE_PATH=$(npm root -g) node scripts/book-portraits.js   (needs Playwright's Chromium)
// The order and the 8 columns must match WALL in book/more/bestiary.pages.js.
const {chromium} = require('playwright'), http = require('http'), fs = require('fs'), path = require('path');
const root = path.join(__dirname, '../book'), types = {'.js':'text/javascript', '.html':'text/html', '.png':'image/png'};
// [model, clip]
const LIST = [['the-first'],['hollow'],['void-mote'],['onlooker'],['peeled'],['enderman@aberrant','idle_aberrant'],
  ['scutter'],['lith'],['end-brewer'],['ingestor'],['shardmole'],['puffwisp'],
  ['chorus-crawler'],['breath-grazer'],['chorus-moth'],['vaulter'],['tear-frog'],['tear-cube'],['void-drifter'],
  ['cluster-dragon','perch_idle'],['wild-dragon','perch_idle'],['young-dragon','perch_idle'],['sky-dragon','perch_idle'],['wyrm'],['elder-wyrm'],['wyrm-shadow'],
  ['skyray'],['moonfish'],
  ['seam-crawler'],['chime-crawler'],['chainbound-crawler'],['shellward'],['threshold-keeper'],['shellless-shulker'],['custodian'],
  ['skylance'],['gloamfish'],['stilled'],['wick'],['yoked','free_idle'],
  ['tideray'],['bellfish'],['deepwisp'],['reedlance'],['rasp'],['knucklebone']];
const server = http.createServer((q, r) => fs.readFile(path.join(root, decodeURIComponent(q.url.split('?')[0]).replace(/\/$/, '/index.html')), (e, d) => {
  if (e){ r.writeHead(404); return r.end(); }
  r.writeHead(200, {'content-type': types[path.extname(q.url.split('?')[0]) || '.html'] || 'application/octet-stream'}); r.end(d);
})).listen(0, async () => {
  const browser = await chromium.launch(), page = await browser.newPage();
  page.on('pageerror', e => console.log('page error:', e.message));
  await page.route(/fonts\.g/, r => r.abort());
  await page.goto(`http://localhost:${server.address().port}/`);
  await page.waitForFunction(() => window.WORLD);
  const url = await page.evaluate(async LIST => {
    const W = window.WK, S = 192, cols = 8, out = document.createElement('canvas');
    out.width = cols*S; out.height = Math.ceil(LIST.length/cols)*S;
    const g = out.getContext('2d'), wait = ms => new Promise(f => setTimeout(f, ms));
    for (let i = 0; i < LIST.length; i++){
      const [id, clip] = LIST[i], k = 'portrait' + i;
      const clips = (window.MOBS[id.split('@')[0]] || {anims:[]}).anims.map(a => a.n || a[0] || a);
      W.BEASTS[k] = [id, () => W.mobG(id, {clip: clip || ['idle','fly','swim','drift','float'].find(c => clips.includes(c)) || clips[0]})];
      const cv = await new Promise(f => window.WORLD.thumb(k, f));
      await wait(900);
      // trim to the creature and let it fill its tile
      const d = cv.getContext('2d').getImageData(0, 0, S, S).data; let a = S, b = S, c = 0, e = 0;
      for (let y = 0; y < S; y++) for (let x = 0; x < S; x++) if (d[(y*S + x)*4 + 3] > 40){ a = Math.min(a, x); b = Math.min(b, y); c = Math.max(c, x + 1); e = Math.max(e, y + 1); }
      const w = c - a, h = e - b, k2 = Math.min(1.7, (S - 20)/Math.max(w, h));
      g.drawImage(cv, a, b, w, h, i%cols*S + (S - w*k2)/2, (i/cols|0)*S + (S - h*k2)/2, w*k2, h*k2);
    }
    return out.toDataURL('image/png');
  }, LIST);
  fs.writeFileSync(path.join(root, 'shots/beasts.png'), Buffer.from(url.split(',')[1], 'base64'));
  await browser.close(); server.close();
});
