// Set check for sets/eyrie.js: x08a the day, x09-style storm as x08b
for (const s of ['kit','eyrie']) document.write(`<script src="../film/sets/${s}.js"><\/script>`);
{
const {scene, V3, hero} = window.TR, mk = (id, n) => scene(id, {dur:8, flat:.06, get look(){ return window.SETS[n].look; },
  set(X){ const m = X.m = window.SETS[n].build(X); X.D = X.mob('cluster-dragon', {s:1.4}); X.P = hero(X, {}); X.P.lantern('lantern', '#ffd9a0', .3, 9); if (n !== 'eyrie') X.ey.strikes = [[.4,-40,-50],[1.45,30,-60],[2.4,10,-58],[3.45,-60,-20],[4.4,30,30],[5.42,-30,-40],[6.4,40,-40]]; },
  upd(t, X){ const m = X.m, i = Math.floor(t), p = [m.path[1], m.path[2], m.cover, m.path[4], m.path[3], m.cover, m.path[4], m.start][i] || m.start; X.P.go([[0,...p],[99,...p]], t, {yaw:Math.PI}); X.D.at(i === 3 || i === 5 ? V3(0,4.3,-.6) : V3(-10,17,-12), .4); X.D.pose(i === 3 || i === 5 ? 'perch_idle' : 'fly', t); X.ey.heat = i === 6 ? Math.max(0, 1-(t-6.1)*3) : 0; window.SETS[n].tick(t, X); const c = m.chains[0]; c.held = i === 6; if (c.held) c.pose({t, tight:1, snap:(t-6.1)*2.6, at:.6, floor:.1, glow:Math.max(0, 2-(t-6.1)*8)}); },
  shots:[[0,{eye:[[3.4,2.2,39]], at:[[0,9,0]], fov:58}],[1,{eye:[[-1,1.1,30]], at:[[3,8,-10]], fov:60}],[2,{eye:[X => V3(...X.m.cams.cover)], at:[[4,3.4,0]], fov:56, foc:X => X.P.chest()}],[3,{eye:[X => V3(...X.m.cams.ground)], at:[[1,5,0]], fov:58}],[4,{eye:[X => V3(...X.m.cams.high)], at:[[2,2,2]], fov:58}],[5,{eye:[X => V3(...X.m.cams.spire)], at:[[0,4,2]], fov:58}],[6,{eye:[[0,2.6,23]], at:[[7.5,2.6,8]], fov:60}],[7,{eye:[[-60,34,96]], at:[[0,8,0]], fov:50}]]});
mk('x08a', 'eyrie'); mk('x08b', 'eyrie_storm');
}
