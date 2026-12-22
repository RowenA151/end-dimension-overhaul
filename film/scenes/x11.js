// Set check for sets/village.js: x11a late afternoon, x11b dusk, x11c early morning. Stand-ins hold the marks.
for (const s of ['kit','blocks','overworld','village']) document.write(`<script src="../film/sets/${s}.js"><\/script>`);
{
const {scene, V3, hero} = window.TR, S = window;
['village','village_dusk','village_dawn'].forEach((n, k) => scene('x11' + 'abc'[k], {dur:14, flat:.06, get look(){ return Object.assign({}, S.SETS[n].look); },
  set(X){ X.m = S.SETS[n].build(X); X.P = hero(X, {}); X.Q = [0,1,2].map(i => X.player(['#b5523f','#4f8a4a','#c9a23a'][i])); },
  upd(t, X){ const m = X.m, i = Math.min(13, Math.floor(t)), G = [m.green, m.green, m.table, m.table, [m.smith, m.smithyDoor, m.underHook, m.smithyIn], [m.smith, m.smithyDoor, m.underHook, m.smithyIn], m.gateIn, m.hilltop, m.hilltop, m.green, m.path.slice(20,45).filter((_, j) => j%7 === 0), m.green, m.sit, m.green][i], yaw = [Math.PI,Math.PI,0,0,0,0,Math.PI,0,0,0,0,0,0,0][i];
    X.vl.sun(i === 7 || i === 8 || i === 10 ? [4,-50] : [0,-4]); X.P.go([[0,...G[0]],[99,...G[0]]], t, {yaw:G[0][3] ?? yaw}); X.Q.forEach((q, j) => { const g = G[j+1]; q.at(g[0], g[1], g[2], g[3] ?? yaw + j*.4 - .4); }); S.SETS[n].tick(t, X); },
  shots:[['green',[0,1.1,0]],['greenWest',[-6,1.6,1]],['table',X => V3(...X.m.map)],['tableLow',X => V3(...X.m.map)],['smithy',X => V3(...X.m.anvil)],['smithyIn',X => V3(...X.m.forge)],['gate',[0,1.8,-27]],['hill',[0,2,-16]],['hillLow',[0,6,-30]],['wide',[-2,2,0]],['gateOut',[2,3,-40]],['over',[0,0,-12]],['green',[0,1.1,0]],['hooks',X => V3(...X.m.scarf)]].map(([c, a], i) => [i, {eye:[X => V3(...X.m.cams[c])], at:[a], fov:i === 11 ? 62 : 52, under:i === 2 || i === 3 || i === 5 || i === 13}])}));
}
