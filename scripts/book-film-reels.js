// Writes the clip list for the design book's films (client/BookFilmTour) from the book's own data: every state of every
// creature in book/creatures/states.js, its clips in game order, with each clip's length and the camera distance.
// Usage: node scripts/book-film-reels.js run-tour/bookfilm/reels.json   (scripts/book-films.sh runs it)
const fs = require('fs'), path = require('path');
const root = path.join(__dirname, '..'), C = path.join(root, 'book/creatures'), A = path.join(root, 'src/main/resources/assets/endoverhaul/animations');
global.window = {};
require(path.join(C, 'states.js')); require(path.join(C, 'index.js'));
// Drawn bigger or smaller than its model, or with parts that swing far out of its rest pose: factor on the camera distance.
const ZOOM = {'lith': 1, 'void-drifter': 1.5, 'cluster-dragon': 1.1, 'wild-dragon': .75, 'wild-dragon-young': .5, 'sky-dragon': .9, 'puffwisp': 1.15, 'shellless-shulker': 1.2, 'void-mote': 1.3};
const REELS = {'wild-dragon-young': ['wild-dragon', 'wild-dragon@young'], 'sky-dragon': ['wild-dragon', null]};
const SKY = [
  ['Soaring', 'Wide circles round a crag, a Halo or an islet', ['soar', 'glide', 'bank_left', 'soar', 'bank_right']],
  ['Perching', 'Comes down, sits, looks about, rises, sometimes leaving a Dragon Scale', ['land', 'perch_idle', 'perch_look', 'perch_wing_stretch', 'takeoff']],
  ['Hunting', 'Hurt: it roars, spits breath and stoops at its attacker', ['roar', 'hover', 'spit', 'charge']],
  ['Hurt and death', '', ['hurt', 'death']]];
const out = {};
const sizeOf = id => {
  delete window.MOBD; delete require.cache[require.resolve(path.join(C, id + '.js'))]; require(path.join(C, id + '.js'));
  const D = window.MOBD[id], lo = [1e9, 1e9, 1e9], hi = [-1e9, -1e9, -1e9];
  for (const e of D.els) for (let k = 0; k < 3; k++){ lo[k] = Math.min(lo[k], e.f[k]); hi[k] = Math.max(hi[k], e.t[k]); }
  const [w, h, l] = lo.map((v, k) => (hi[k] - v) / 16);
  return Math.max(Math.hypot(w, h, l) * 1.05, h * 1.9);
};
const ids = Object.keys(window.MOBSTATES).filter(k => !k.includes('@')).concat(Object.keys(REELS));
for (const id of ids){
  const [model, key] = REELS[id] || [id, id], info = window.MOBS[model], file = model.replace(/-/g, '_');
  const names = Object.keys(JSON.parse(fs.readFileSync(path.join(A, file + '.animation.json'))).animations), clips = [];
  for (const [state, why, list] of key ? window.MOBSTATES[key] : SKY){
    if (state === 'Never in game') continue;
    for (const clip of list){
      if (clips.some(c => c.state === state && c.clip === clip)) continue; // back to the main idle between variations: seen once is enough
      const a = info.anims.find(x => x[0] === clip), name = names.find(n => n.endsWith('.' + clip));
      if (!a || !name){ console.error('no clip', id, clip); process.exitCode = 1; continue; }
      const loop = a[2] === 'loop';
      clips.push({state, why, clip, name, loop, secs: loop ? Math.ceil(2.2 / a[1]) * a[1] : a[1] + (a[2] === 'hold' ? .8 : .25)});
    }
  }
  out[id] = {dist: +Math.max(2.4, sizeOf(model) * (ZOOM[id] || 1)).toFixed(1), clips};
}
fs.mkdirSync(path.dirname(process.argv[2]), {recursive: true});
fs.writeFileSync(process.argv[2], JSON.stringify(out));
console.log(Object.entries(out).map(([k, v]) => `${k} ${v.dist}b ${v.clips.reduce((s, c) => s + c.secs, 0).toFixed(0)}s`).join('\n'));
