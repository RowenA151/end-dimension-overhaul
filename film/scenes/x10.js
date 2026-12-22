// Set check for sets/sky.js (x10a) and sets/grove.js (x10b: 0-2 dim, 3 half, 4-6 alive)
for (const s of ['kit','sky','grove']) document.write(`<script src="../film/sets/${s}.js"><\/script>`);
{
const {scene, V3, hero, line} = window.TR, S = window;
scene('x10a', {dur:8, flat:.06, air:true, get look(){ return S.SETS.sky.look; },
  set(X){ const m = X.m = S.SETS.sky.build(X); X.D = X.mob('wild-dragon@sky', {s:1.2}); X.P = hero(X, {}); },
  upd(t, X){ const m = X.m, i = Math.floor(t), c = i === 2 ? m.cragTop : m.edge; X.P.go([[0,...c],[99,...c]], t, {yaw:Math.PI*.8}); const at = m.lane[[1,2,3,3,4,5,3,2][i]]; X.D.at(V3(...at), Math.PI); X.D.pose('glide', t); S.SETS.sky.tick(t, X); },
  shots:[[0,{eye:[X => V3(...X.m.cams.start)], at:[[0,8,0]], fov:58}],[1,{eye:[[9,10,44]], at:[[-2,9,0]], fov:56}],[2,{eye:[X => V3(...X.m.cams.crag)], at:[[-6,4,-34]], fov:58, foc:X => X.P.chest()}],[3,{eye:[X => V3(...X.m.cams.over)], at:[[-6,4,-34]], fov:56}],[4,{eye:[[7,15,-32]], at:[[0,15,-110]], fov:54}],[5,{eye:[X => V3(...X.m.cams.halo)], at:[[2,15,-124]], fov:58}],[6,{eye:[X => V3(...X.m.cams.lip)], at:[[0,9,-60]], fov:52, foc:X => X.P.chest()}],[7,{eye:[[-12,-24,20]], at:[[-14,2,-20]], fov:58}]]});
scene('x10b', {dur:7, flat:.06, get look(){ return Object.assign({}, S.SETS.grove.look); },
  set(X){ const m = X.m = S.SETS.grove.build(X); X.P = hero(X, {}); X.P.lantern('lantern', '#ffd9a0', .3, 9); }, upd(t, X){ const i = Math.floor(t), c = i === 0 ? X.m.path[0] : X.m.stand; X.P.go([[0,...c],[99,...c]], t, {yaw:Math.PI}); X.gr.life = [0,0,0,.42,1,1,1][i] ?? 1; X.gr.heart.visible = i > 0; S.SETS.grove.tick(t, X); },
  shots:[[0,{eye:[[6,2.2,24]], at:[[0,4,0]], fov:52}],[1,{eye:[X => V3(...X.m.cams.low)], at:[[-.6,3.2,-2]], fov:54}],[2,{eye:[X => V3(...X.m.cams.over)], at:[[0,1,-2]], fov:54}],[3,{eye:[X => V3(...X.m.cams.over)], at:[[0,1,-2]], fov:54}],[4,{eye:[X => V3(...X.m.cams.over)], at:[[0,1,-2]], fov:54}],[5,{eye:[X => V3(...X.m.cams.low)], at:[[-.6,3.2,-2]], fov:54}],[6,{eye:[X => V3(...X.m.cams.up)], at:[[-.6,3.2,-3]], fov:56}]]});
}
