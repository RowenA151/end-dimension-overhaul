// Set check for sets/keeper.js: node film/shoot.js x07a stills 0.5,1.5,... (one camera a second, stand-in cast)
for (const s of ['kit','keeper']) document.write(`<script src="../film/sets/${s}.js"><\/script>`);
{
const {scene, V3, hero} = window.TR, S = () => window.SETS.keeper;
scene('x07a', {dur:9, cave:true, flat:.06, get look(){ return S().look; },
  set(X){ const m = X.m = S().build(X); X.K = X.mob('threshold-keeper'); X.w = m.wards.map((p, i) => { const w = X.mob('shellward'); w.at(V3(...p), m.wardFace[i]); return w; }); X.P = hero(X, {}); X.P.lantern('lantern', '#ffd9a0', .3, 9); },
  upd(t, X){ const m = X.m, p = t < 2 ? m.step : t < 4 ? m.hide[3] : t < 5 ? m.floor : m.hide[2]; X.K.at(V3(0,0,0), 0); X.K.pose('idle', t); X.w.forEach(w => w.pose('idle', t)); X.P.go([[0,...p],[99,...p]], t, {yaw:t < 2 || t > 4 && t < 5 ? Math.PI : t < 4 ? -2.4 : 2.4}); X.kp.wake = t > 3 ? 1 : 0; m.pillars[1].pose(t > 6 ? t-6 : 0, [-.6,.8]); m.pillars[0].pose(t > 7 ? 3 : 0, [.6,.8]); S().tick(t, X); },
  shots:[[0,{eye:[[.9,4.1,18]], at:[[0,3.4,0]], fov:50, foc:X => X.P.chest(), ap:.2}],[1,{eye:[[2.4,1,6.5]], at:[[-.6,3.4,-2]], fov:56}],[2,{eye:[X => V3(...X.m.cams[3])], at:[[0,2.2,0]], fov:58}],[3,{eye:[[-3.4,1.1,4.5]], at:[[.8,2.7,-4]], fov:50}],[4,{eye:[[-1.2,2.6,-8]], at:[[.3,1.9,4]], fov:50}],[5,{eye:[[-3,10.5,9.5]], at:[[.5,.8,-1]], fov:60, ap:.2}],[6,{eye:[[1,1.2,5]], at:[[7,3.4,-4]], fov:56}],[7,{eye:[[1.5,2.2,9]], at:[[-1,2.2,-5]], fov:60}],[8,{eye:[[-5,1.6,8]], at:[[-9,1.8,11.5]], fov:50}]]});
}
