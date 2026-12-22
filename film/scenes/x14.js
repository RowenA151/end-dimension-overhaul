// Set check for sets/city.js (x14a, the tower grows from 3 to 7) and sets/ancient.js (x14b).
for (const s of ['kit','blocks','structures','overworld','satellite','city','ancient']) document.write(`<script src="../film/sets/${s}.js"><\/script>`);
{
const {scene, V3} = window.TR, S = window, at = (m, g) => m.at(V3(g[0], g[1], g[2]), g[3] ?? 0);
const A = [['lane',[14,2.5,18]],['laneLow',[13,4,14]],['up',[4,17,5]],['wide',[2,13,12]],['wide',[2,13,12]],['work',[4,17,31]],['wide',[2,13,12]],['ledge',[4,33,4]],['ship',[4,25,-22]],['ender',[13,3,15]]];
scene('x14a', {dur:10, flat:.06, get look(){ return Object.assign({}, S.SETS.city.look); }, set(X){ X.m = S.SETS.city.build(X); X.F = [0,1,2,3,4,5].map(() => X.mob('the-first')); X.E = X.mob('enderman'); },
  upd(t, X){ const m = X.m; X.F.forEach((f, i) => { at(f, i < 5 ? m.builders[i] : m.ledge); f.pose('idle', t+i); }); at(X.E, m.ender); X.ct.build = [0,0,0,0,.4,.6,1,1,1,1][Math.min(9, t|0)]; S.SETS.city.tick(t, X); }, shots:A.map(([c, a], i) => [i, {eye:[X => V3(...X.m.cams[c])], at:[a], fov:56, under:i === 7}])});
const B = [['behind',[13,8,0]],['low',[13,9,0]],['inside',[-8,1.5,0]],['small',[-.5,1,8]],['side',[6,6,3]]];
scene('x14b', {dur:5, flat:.06, cave:true, get look(){ return Object.assign({}, S.SETS.ancient.look); }, set(X){ X.m = S.SETS.ancient.build(X); X.F = [0,1,2].map(() => X.mob('the-first')); },
  upd(t, X){ const g = X.m[t < 1 ? 'threes' : 'stop']; X.F.forEach((f, i) => { at(f, [...g[i], Math.PI/2]); f.pose('idle', t+i); }); S.SETS.ancient.tick(t, X); }, shots:B.map(([c, a], i) => [i, {eye:[X => V3(...X.m.cams[c])], at:[a], fov:58}])});
}
