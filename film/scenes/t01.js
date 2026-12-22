{ const {scene, TH, V3, hero, SET, cl, seg} = window.TR;
scene('t01', {dur:14, biome:'end_wastes', set(X){ SET.isle(X, 14, {hill:0}); X.P = hero(X); X.sw = X.P.hold('sword', .045); },
 upd(t, X){ const P = X.P; P.go([[0,-6,0,0],[3,0,0,0],[5,0,0,0],[7,4,0,0],[8.2,-3,0,1],[9,-3,0,1],[14,-3,0,1]], t, {yaw:t > 3.3 && t < 5 ? .5 : t > 9 ? .3 : undefined}); P.crouch(seg(t,10,10.4)*(1-seg(t,11.6,12))); P.swing(seg(t,12.2,13)); P.gaze(t > 4 && t < 5 ? V3(3,3,3) : V3(0,1.4,9)); },
 shots:[[0, {on:X => X.P.chest(), a:[60,8,4], fov:40}],[3.4, {on:X => X.P.eyeP(), a:[25,4,2], fov:40}],[5.5,{on:X => X.P.chest(), a:[20,8,4.5], fov:40}],[9.4,{on:X => X.P.chest(), a:[40,8,4], fov:40}]]}); }
