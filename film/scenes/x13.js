// Set check for sets/arrival.js: dead frame, then lit.
for (const s of ['kit','blocks','overworld','satellite','arrival']) document.write(`<script src="../film/sets/${s}.js"><\/script>`);
{
const {scene, V3, hero} = window.TR, S = window, C = [['room',[2,1,-.6]],['back',[1,1.6,6]],['door',[1,1.8,14]],['outside',[0,2.6,0]],['over',[2,1,0]],['portal',[2,1,-.8]]];
scene('x13a', {dur:6, flat:.06, get look(){ return Object.assign({}, S.SETS.arrival.look); },
  set(X){ X.m = S.SETS.arrival.build(X); X.P = hero(X, {}); X.Q = [0,1,2].map(i => X.player(['#b5523f','#4f8a4a','#c9a23a'][i])); },
  upd(t, X){ const m = X.m, i = Math.min(5, Math.floor(t)), G = [m.landed, m.landed, m.porch, m.porch, m.landed, m.landed][i]; X.P.go([[0,...G[0]],[99,...G[0]]], t, {yaw:i === 0 || i === 5 ? Math.PI : 0}); X.Q.forEach((q, j) => q.at(...G[j+1], j*.4-.4)); X.st.lit = [0,1,1,1,1,1][i]; X.st.eye.visible = X.st.lit > 0; S.SETS.arrival.tick(t, X); },
  shots:C.map(([c, a], i) => [i, {eye:[X => V3(...X.m.cams[c])], at:[a], fov:58}])});
}
