// The friends, trailer 1: Nettlecombe. a the green, b Corrie's table, c the forge, d the gate, e the hill.
for (const s of ['blocks','overworld','village']) document.write(`<script src="../film/sets/${s}.js"><\/script>`);
{
const {scene, TH, V3, ss, seg, cl, lerp, friends, eyeOf, animal} = window.TR, S = window, put = (P, p, yaw, t) => P.go([[0,p[0],p[1],p[2]],[99,p[0],p[1],p[2]]], t, {yaw:yaw ?? p[3]});
// place(set, f, scene): the scene's place, looked up when the scene starts (sets load after this file).
// lit [x, z, r] puts out the lamps further away than that: every lamp costs time on every pixel.
const place = (n, f, o) => { Object.defineProperty(o, 'look', {get:() => Object.assign({}, S.SETS[n].look, o.tune), enumerable:true}); return Object.assign(o, {flat:.06, set(X){ X.m = S.SETS[n].build(X); X.V = X.vl; X.town = S.SETS[n]; f(X); X.s.traverse(l => { if (l.isPointLight) l.visible = !(o.lit && l.position.lengthSq() > 1 && Math.hypot(l.position.x - o.lit[0], l.position.z - o.lit[1]) > o.lit[2]); }); }}); };
// a walk over real ground: keys along the points from t0 at so many blocks a second; it eases in and out
const walk = (X, pts, t0, speed, hold=60) => { const P = [], h = (x, z) => { let s = 0; for (const [a, b] of [[0,0],[.5,0],[-.5,0],[0,.5],[0,-.5]]) s += X.floorOf(Math.round(x+a), Math.round(z+b)); return s/5; }; for (let i=0;i+1<pts.length;i++){ const [a, b] = [pts[i], pts[i+1]], n = Math.max(1, Math.round(Math.hypot(b[0]-a[0], b[1]-a[1])/.5)); for (let k=0;k<n;k++) P.push([lerp(a[0],b[0],k/n), lerp(a[1],b[1],k/n)]); } P.push(pts[pts.length-1]); let t = t0; const K = [[t0-hold, P[0][0], h(...P[0]), P[0][1]]]; P.forEach((p, i) => { if (i) t += Math.hypot(p[0]-P[i-1][0], p[1]-P[i-1][1])/(speed*(i < 2 || i > P.length-3 ? .6 : 1)); K.push([t, p[0], h(...p), p[1]]); }); K.push([t+hold, ...K[K.length-1].slice(1)]); K.end = t; return K; };
// the map in Corrie's hands: the village, with a lot of blank paper to the north of it
const mapIn = (X, P) => { const g = new TH.Group(), w = .78; const a = new TH.Mesh(new TH.PlaneGeometry(w, w), X.V.map.material.clone()), b = new TH.Mesh(new TH.PlaneGeometry(w, w), new TH.MeshLambertMaterial({color:'#cdbb8c', roughness:1})); b.rotation.y = Math.PI; b.position.z = -.012; g.add(a, b); g.rotation.x = -2.45; g.position.set(0, -.5, .52); P.parts.body.add(g); g.hands = k => { g.updateMatrixWorld(true); P.reach(g.localToWorld(V3(-.36,.1,0)), k, 'right'); P.reach(g.localToWorld(V3(.36,.1,0)), k, 'left'); }; return g; };
const hd = P => P.eyeP(), at = (n, dy=0) => X => X.F.C[n].eyeP().add(V3(0,dy,0));

// ---------- the green, by the well, late afternoon ----------
scene('n01a', place('village', X => { X.F = friends(X, [[5.3,'b_sheep','hob'],[7.1,'h_half','bett'],[9.1,'b_bet','hob'],[11.7,'h_map','corrie'],[15.7,'c_diff','hob'],[18.1,'b_boat','corrie'],[21.1,'c_trader','bett']]); ['corrie','hob','bett'].forEach(n => X.F.add(n)); X.map = mapIn(X, X.F.C.corrie);
    X.sheep = [animal(X,'sheep',{id:3}), animal(X,'sheep',{id:8})]; X.hens = [1,2,3].map(i => animal(X,'chicken',{id:i})); X.K = walk(X, [[-11,-2],[-7.4,-1.7],[-7.4,3],[-6.7,6],[-4.5,6.7]], 9.6, 2.35); X.H = X.hens.map((h, i) => walk(X, [[[3,7],[1.4,8.6],[2.6,10.4],[5,10]],[[4,9],[2.2,8],[.6,10],[-1,9]],[[-8,8],[-7,10],[-5,10.5],[-3,10]]][i], i*1.3, .8)); }, {lit:[-4, 3, 12], dur:27.5,
  upd(t, X){ const {corrie, hob, bett} = X.F.C, line = window.TR.line; X.town.tick(t, X);
    put(bett, [-5.02,1,4], .12, t); bett.sit(1); put(hob, [-3.86,1,4], -.12, t); hob.sit(1); corrie.go(X.K, t, {yaw:t > X.K.end - .3 ? Math.PI : undefined, turn:5}); X.map.visible = true; X.map.hands(1 - .55*ss(seg(t,20.2,21)));  X.map.rotation.x = -2.45 - .35*ss(seg(t,20.2,21));
    X.sheep[0].at(-2.05, 0, 5.3, -1.05); X.sheep[0].look = t < 11 ? hd(hob) : t < 24.6 ? hd(corrie) : hd(hob); X.sheep[1].at(-8.6, 0, 7.6, .6); X.sheep[1].graze = 1; X.hens.forEach((h, i) => { const p = line(X.H[i], t), q = line(X.H[i], t+.1), d = q.clone().sub(p), s = Math.hypot(d.x, d.z)*10; h.speed = Math.min(1, s*.7); h.at(p.x, p.y, p.z, s > .1 ? Math.atan2(d.x, d.z) : undefined); h.graze = s < .1 ? .5+.5*Math.sin(t*4+i) : 0; });
    bett.idle = t < 5 ? hd(hob) : t > 24.3 ? hd(hob) : t > 11.2 ? hd(corrie) : hd(hob); hob.idle = t < 4.4 ? X.sheep[0].g.position.clone().add(V3(0,1,0)) : t > 25.1 ? hd(bett) : t > 11.2 ? hd(corrie) : hd(bett); corrie.idle = t < 14.6 ? X.map.getWorldPosition(V3()).add(V3(0,-.3,0)) : hd(bett); corrie.eyesOn = t > 19.6 && t < 21 ? X.map.getWorldPosition(V3()) : t > 23 && t < 24.3 ? hd(hob) : null;
    X.F.upd(t); },
  shots:[
    [0, {eye:[[2.4,5.4,27],[.8,3.3,18.6]], at:[[-1,1.8,0],[-2,1.6,2]], fov:46, fi:1.2, ap:.1, foc:() => V3(-4,1.4,4)}],
    [5, {eye:[[-3.1,1.55,8.5],[-3.4,1.5,8]], at:[[-3.9,1.72,4],[-4,1.72,4]], fov:38}],
    [7, {eye:[[-5,2.05,6.6],[-4.95,2.03,6.4]], at:[[-3.8,1.88,4],[-3.8,1.88,4]], fov:34, foc:at('hob')}],
    [9, {eye:[[-3.9,2.05,6.6],[-3.95,2.03,6.4]], at:[[-5.05,1.84,4],[-5.05,1.84,4]], fov:34, foc:at('bett')}],
    [11.3, {eye:[[-4.2,1.95,7.3],[-4.2,1.95,7.2]], at:[[-4.7,1.72,4],[-4.7,1.72,4]], fov:42}],
    [12.8, {eye:[[-3.2,2.5,1.7],[-3.3,2.5,1.8]], at:[[-7.4,1.5,1.4],[-6.4,1.5,5.4]], fov:46, foc:at('corrie')}],
    [14.3, {eye:[[-4.4,2.95,1.5],[-4.42,2.9,1.7]], at:[[-4.48,1.75,6.7],[-4.48,1.75,6.7]], fov:36, foc:at('corrie')}],
    [17.8, {eye:[[-3.9,2.05,6.2],[-4,2.03,6]], at:[[-5.05,1.86,4],[-5.05,1.86,4]], fov:32, foc:at('bett')}],
    [20, {eye:[[-5.2,1.65,4.75],[-5.1,1.62,4.85]], at:[[-4.5,1.42,6.7],[-4.5,1.45,6.7]], fov:42, foc:at('corrie')}],
    [24.3, {eye:[[-3.3,2,7.4],[-3.4,2,7.2]], at:[[-4.4,1.78,4],[-4.4,1.78,4]], fov:36, fo:.7}]]}));

// ---------- Corrie's table, dusk ----------
scene('n01b', place('village_dusk', X => { X.F = friends(X, [[1.6,'h_thatsit','corrie'],[4.5,'b_lambs','corrie'],[8.7,'c_iknow','bett'],[10.8,'c_watch','bett'],[14.6,'b_doing','corrie'],[16.6,'c_same','bett'],[21.9,'h_look','corrie'],[25,'b_there','corrie'],[27,'c_stops','bett'],[31.9,'t_well','bett'],[34,'b_nothere','tuck']]); ['corrie','hob','bett','tuck'].forEach(n => X.F.add(n)); X.E = eyeOf(X); X.el = X.lamp(V3(), '#6df5cf', .12, 4); X.E.scale.setScalar(.66); X.fill = X.lamp(V3(-15.3,2.9,-2.4), '#ffc890', .035, 7); X.V.lamps.forEach(l => { if (l.position.x < -13 && l.position.x > -22 && l.position.z < 3 && l.position.z > -8) l.userData.i *= l === X.V.hearth ? .6 : .38; }); }, {lit:[-17, -2, 9], dur:37.5, tune:{glowK:3.5, hemi:.42},
  upd(t, X){ const {corrie, hob, bett, tuck} = X.F.C, c = V3(-17.5,1.16,-2.5), E = X.E.position; X.town.tick(t, X);
    // the Eye: lies still, lifts, leans north towards Bett; Corrie brings it back and it goes again
    const up = ss(seg(t,12.2,13.6)), a = ss(seg(t,13.2,15.6)), back = ss(seg(t,17.2,18.4)), b = ss(seg(t,18.9,21.6)), go = a*(1-back) + b; E.set(c.x + .06*Math.sin(t*1.3)*up, c.y + up*(.34 + .035*Math.sin(t*2.4)), c.z - .78*go - (t > 21.6 ? .03*Math.max(0, Math.sin(t*3.1)) : 0)); X.E.rotation.set(lerp(-Math.PI/2, -.1, up), lerp(.5, Math.PI + .08*Math.sin(t*1.7), up), 0); X.el.position.copy(E).add(V3(0,.12,0)); X.el.intensity = 9*(.02 + .055*up)*(1 + .1*Math.sin(t*5)); X.E.iris.material.color.set('#8dffd9').multiplyScalar(.7 + 1.1*up);
    put(corrie, [-17.5,.5,-1.05], Math.PI, t); corrie.sit(1); put(bett, [-17.5,.5,-3.95], 0, t); bett.sit(1); put(hob, [-19.15,0,-2.5], Math.PI/2, t); const T = walk(X, [[-11.6,-2],[-14.1,-2]], 29.8, 1.7); T.forEach(k => { k[2] = 0; }); tuck.go(T, t, {yaw:-Math.PI/2, quiet:true}); tuck.g.visible = t > 29;
    const grab = seg(t,16.7,17.2) - seg(t,18.4,18.9); if (grab > 0) corrie.reach(E, grab); const lean = ss(seg(t,14,15)) - ss(seg(t,17.6,18.6)); bett.g.rotation.x = -.16*lean;
    bett.idle = hob.idle = corrie.idle = E.clone(); if (t < 4.3 && t > 3.7) bett.idle = hd(corrie); corrie.eyesOn = t > 7.9 && t < 8.7 ? c : t > 18.8 && t < 21 ? E.clone() : t > 28 && t < 29 ? V3(-17.5,1,-2.95) : null; tuck.idle = E.clone(); corrie.mood = t > 5.5 && t < 8.8 ? 'down' : null; bett.eyesOn = t > 14.6 && t < 15.5 ? E.clone() : null;
    if (t > 33 && t < 34.4 || t > 35.8){ hob.eyesOn = corrie.eyesOn = hd(tuck); } else hob.eyesOn = null; X.pan = P => (P.g.position.x + 17)*.03; X.F.upd(t); if (t > 12.3) X.pour('m', 5*up, n => X.emit('portal', E, {n, r:.18, sp:.25, v:[0,.12,-.25], size:.05, life:.9})); },
  shots:[
    [0, {eye:[[-13.9,2.7,1.2],[-14.5,2.3,.2]], at:[[-17.5,1.25,-2.4],[-17.6,1.3,-2.5]], fov:46, fi:1, under:1, foc:X => X.E.position, ap:.25}],
    [4.2, {eye:[[-16.3,1.6,-1.7],[-16.4,1.58,-1.85]], at:[[-17.5,1.42,-3.95],[-17.5,1.42,-3.95]], fov:38, under:1, foc:at('bett')}],
    [8, {eye:[[-16.3,1.6,-3.3],[-16.4,1.58,-3.15]], at:[[-17.5,1.42,-1.05],[-17.5,1.42,-1.05]], fov:38, under:1, foc:at('corrie')}],
    [12, {eye:[[-15.6,1.35,-2.1],[-15.7,1.5,-2.3]], at:[[-17.5,1.3,-2.5],[-17.5,1.45,-2.8]], fov:42, under:1, foc:X => X.E.position}],
    [16.4, {eye:[[-14.4,1.8,-5.3],[-14.6,1.75,-4.9]], at:[[-17.5,1.35,-2.3],[-17.5,1.35,-2.4]], fov:44, under:1, foc:X => X.E.position, ap:.2}],
    [21.6, {eye:[[-16.9,1.75,-1.9],[-17,1.75,-1.95]], at:[[-19.15,1.55,-2.55],[-19.15,1.55,-2.55]], fov:38, under:1, foc:at('hob')}],
    [24.6, {eye:[[-16.4,1.55,-2],[-16.45,1.55,-2.1]], at:[[-17.5,1.42,-3.95],[-17.5,1.42,-3.95]], fov:36, under:1, foc:at('bett')}],
    [26.7, {eye:[[-16.5,1.65,-3.7],[-16.6,1.62,-3.5]], at:[[-17.5,1.38,-1.2],[-17.5,1.35,-1.4]], fov:40, under:1, foc:at('corrie')}],
    [31.2, {eye:[[-17,1.75,-2.3],[-16.9,1.7,-2.3]], at:[[-14.2,1.15,-2],[-14.2,1.15,-2]], fov:42, under:1, foc:at('tuck')}],
    [33.7, {eye:[[-14.5,1.35,-1.9],[-14.9,1.35,-2]], at:[[-17.6,1.45,-2.5],[-17.6,1.45,-2.5]], fov:50, under:1, fo:.8, ap:.15}]],
  cues:[[12.3, X => X.snd('fx/eye_hum', .9)], [18.8, X => X.snd('fx/eye_hum', .6)]]}));

// ---------- the forge, Hob and his mother ----------
const HITS = [.9,1.95,3,20.6,21.65];
scene('n01c', place('village_dusk', X => { X.F = friends(X, [[4,'m_long','hob'],[6.3,'h_two','mother'],[10.4,'m_wren','hob'],[14.6,'m_told','hob'],[18,'h_tell','mother'],[22.8,'m_hammer','hob']]); X.F.add('hob', {step:'fx/step_hall'}); X.F.add('mother'); const bar = X.blk('iron_block', 18, 1.06, -3); bar.scale.set(.5,.07,.12); X.bar = bar; bar.material = new TH.MeshBasicMaterial({color:'#ff9a40'});
      const tool = o => { const h = X.V.hammer.clone(true); h.rotation.set(0,0,0); h.position.set(0,-.7,.18); h.scale.setScalar(o); h.rotation.x = Math.PI/2; return h; }; X.h1 = tool(.72); X.F.C.mother.parts.right_arm.add(X.h1); X.h2 = tool(1); X.h2.visible = false; X.F.C.hob.parts.right_arm.add(X.h2); X.K1 = walk(X, [[16.3,-4.4],[18.6,-5.2],[20.45,-5]], 24.3, 1.9); X.K2 = walk(X, [[20.45,-5],[18.4,-5.6],[15,-5.4],[12,-3.4],[8,-2.4]], 27.6, 2.1); X.fill = X.lamp(V3(15.6,2.8,-3.4), '#ffb27a', .05, 8); }, {lit:[18, -4, 10], dur:33,
  upd(t, X){ const {hob, mother} = X.F.C; X.town.tick(t, X); X.V.sun([10,-6]); X.V.smith = .8; for (const K of [X.K1, X.K2]) K.forEach(k => { if (k[1] > 13) k[2] = 0; });
    put(mother, [19.05,0,-3], -Math.PI/2, t); const hit = HITS.find(h => t > h - .5 && t < h + .45); if (hit) mother.swing((t - hit + .5)/.95); else if (!(t > 4 && t < 20)) mother.parts.right_arm.rotation.x -= .5; if (hit) mother.busy = true;
    if (t < 27.5) hob.go(X.K1, t, {yaw:t < 24.2 ? 1.05 : t > X.K1.end - .2 ? Math.PI/2 : undefined, turn:5}); else hob.go(X.K2, t, {turn:5}); const hk = V3(21.3,2.05,-5), r = ss(seg(t,25.9,26.5)) - ss(seg(t,26.9,27.5)); if (r > 0) hob.reach(hk, r); X.V.hammer.visible = t < 26.6; X.h2.visible = t >= 26.6;
    const scf = V3(21.4,1.8,-6.1); mother.idle = hit || t < 3.4 || t > 19.8 && t < 22.5 ? V3(18,1,-3) : t > 9.3 && t < 10.4 ? scf : t > 25.5 ? hd(hob) : hd(hob); mother.eyesOn = t > 9.3 && t < 11.2 ? scf : null; mother.gazeK = 1; hob.idle = t > 11 && t < 14 ? scf : t > 24.4 && t < 27.6 ? hk : hd(mother); hob.eyesOn = t > 12.6 && t < 14.2 ? scf : t > 16.6 && t < 18.2 ? V3(17,.2,-3.6) : null; hob.mood = t > 16.6 && t < 19.4 ? 'down' : null; X.pan = P => (P.g.position.x - 18)*.05; X.F.upd(t); },
  shots:[
    [0, {eye:[[9.6,1.7,-.6],[11.4,1.7,-1.4]], at:[[18.4,1.5,-3.4],[18.2,1.5,-3.5]], fov:44, fi:1, ap:.2, foc:at('mother')}],
    [3.8, {eye:[[16,1.75,-5.4],[16.1,1.72,-5.2]], at:[[19.05,1.5,-3],[19.05,1.5,-3]], fov:36, under:1, foc:at('mother')}],
    [6, {eye:[[18.7,1.8,-2.2],[18.6,1.78,-2.35]], at:[[16.3,1.55,-4.4],[16.3,1.55,-4.4]], fov:38, under:1, foc:at('hob')}],
    [9.2, {eye:[[17,1.7,-4.6],[17.1,1.7,-4.5]], at:[[19.05,1.5,-3],[19.05,1.5,-3]], fov:36, under:1, foc:at('mother')}],
    [11.7, {eye:[[18.9,1.85,-5.4],[19.4,1.85,-5.5]], at:[[21.4,1.85,-5.75],[21.4,1.85,-5.8]], fov:38, under:1}],
    [14.3, {eye:[[15.4,1.9,-5.6],[15.5,1.88,-5.5]], at:[[18.2,1.5,-3.5],[18.2,1.5,-3.5]], fov:40, under:1, foc:at('mother')}],
    [17, {eye:[[18.2,1.6,-3.2],[18,1.6,-3.35]], at:[[16.3,1.5,-4.4],[16.3,1.5,-4.4]], fov:38, under:1, foc:at('hob')}],
    [20, {eye:[[15,1.9,-6.4],[15.3,1.9,-6.3]], at:[[18.2,1.4,-3.7],[18.2,1.4,-3.7]], fov:46, under:1, foc:at('mother')}],
    [25.4, {eye:[[18.6,2,-6.6],[18.8,2,-6.5]], at:[[20.9,1.75,-5],[20.9,1.75,-5]], fov:44, under:1, foc:at('hob')}],
    [28.2, {eye:[[18.6,1.85,-5.5],[19.2,1.85,-5.55]], at:[[21.4,1.85,-5.6],[21.4,1.85,-5.8]], fov:40, under:1, fo:1.2}]],
  cues:HITS.map(h => [h, X => { X.snd('fx/anvil', h > 10 ? .7 : 1, .96 + (h % .1)); X.emit('flame', V3(18,1.15,-3), {n:9, r:.05, sp:2.4, v:[-.5,1.2,0], g:7, size:.07, life:.45, col:'#ffc070'}); X.flash(V3(18,1.5,-3), '#ffb060', .5, .18); }]).concat([[26.6, X => X.snd('fx/hook', .7)]])}));

// ---------- the north gate, early morning ----------
scene('n01d', place('village_dawn', X => { X.F = friends(X, [[3.5,'t_wait','bett',.7],[5.4,'t_brought','bett'],[7.7,'b_gohome','tuck'],[10.4,'b_sandwich','tuck'],[13.2,'t_cheese','bett'],[16.6,'h_come','bett']]); ['corrie','hob','bett','tuck'].forEach(n => X.F.add(n)); X.V.hammer.visible = false; const h = X.V.hammer.clone(true); h.visible = true; h.position.set(.05,-.45,-.24); h.rotation.set(0,0,2.5); X.F.C.hob.parts.body.add(h);
      const K = (a, s) => walk(X, a, 0, s, 5); X.K = {corrie:K([[.1,-20.5],[.1,-31.2]], 2.1), hob:K([[-1.2,-18.6],[-1,-24],[-.9,-29.4]], 2.05), bett:K([[1.15,-18.2],[1,-24],[1.25,-29]], 2)}; X.G = {corrie:walk(X, [[.1,-31.2],[1,-33],[5,-36.6],[8,-39.6]], 17.8, 2.2), hob:walk(X, [[-.9,-29.4],[.3,-33],[4,-36.4],[7,-39]], 18.2, 2.1), bett:walk(X, [[1.25,-29],[1.8,-33],[5,-36],[8,-38.4]], 18.6, 2.1)}; X.T = walk(X, [[-.6,-2],[-.3,-12],[.1,-25.9]], 1.6, 4.5); X.T2 = walk(X, [[.1,-25.9],[.4,-32],[3.4,-35.6]], 17.6, 3.1);
      X.pack = new TH.Group(); const b = X.blk('spruce_planks', 0, 0, 0, {g:X.pack}); b.scale.set(.34,.24,.3); const c = X.blk('white_wool', 0, .1, 0, {g:X.pack}); c.scale.set(.36,.1,.32); X.s.add(X.pack); }, {lit:[0, -26, 8], dur:21,
  upd(t, X){ const C = X.F.C, {corrie, hob, bett, tuck} = C; X.town.tick(t, X); X.V.sun([0,-24]); const turn = {corrie:5.1, hob:4.3, bett:4.1}; for (const n in X.K){ const g = X.G[n], P = C[n]; if (t < g[1][0]) P.go(X.K[n], t, {yaw:t > turn[n] + 1.1 ? 0 : undefined, turn:6}); else P.go(g, t, {turn:5}); }
    tuck.go(t < 17.6 ? X.T : X.T2, t, {turn:6}); const run = t < X.T.end - .3; X.pack.position.copy(tuck.g.localToWorld(V3(0, 1.08 + (t > 5.3 && t < 7 ? .12*ss(seg(t,5.3,5.6)) : 0), .42))); X.pack.rotation.y = tuck.g.rotation.y; tuck.reach(X.pack.localToWorld(V3(-.17,0,0)), 1, 'right'); tuck.reach(X.pack.localToWorld(V3(.17,0,0)), 1, 'left');
    for (const P of [corrie, hob, bett]) P.idle = t < 4 ? V3(0,2.4,-60) : t < 17.8 ? hd(tuck) : V3(8,6,-50); tuck.idle = t < 17.6 ? hd(bett) : hd(corrie); bett.eyesOn = t > 9.3 && t < 10.3 ? hd(hob) : t > 17.4 && t < 18.4 ? hd(hob) : null; hob.eyesOn = t > 14.2 && t < 16 ? hd(bett) : null; X.F.upd(t); },
  shots:[
    [0, {eye:[[1.7,1.5,-14.2],[1.5,1.6,-16.6]], at:[[0,1.7,-26],[0,1.7,-29]], fov:44, fi:1, ap:.15, foc:at('hob')}],
    [4.9, {eye:[[.1,1.15,-28.4],[.1,1.15,-28.2]], at:[[-.1,1.3,-18],[.05,1.2,-24]], fov:40, foc:at('tuck'), ap:.3, under:1}],
    [7.4, {eye:[[-.9,1.25,-24.6],[-.7,1.25,-24.9]], at:[[.2,1.75,-29.6],[.2,1.75,-29.6]], fov:42, foc:at('bett'), under:1}],
    [10, {eye:[[.3,1.75,-26.6],[.4,1.75,-26.75]], at:[[1.25,1.75,-29],[1.25,1.75,-29]], fov:38, foc:at('bett'), under:1}],
    [12.9, {eye:[[.7,1.35,-28.3],[.6,1.33,-28.1]], at:[[.1,1.12,-25.9],[.1,1.12,-25.9]], fov:38, foc:at('tuck'), under:1}],
    [16.1, {eye:[[-.1,1.8,-26.9],[-.15,1.8,-27]], at:[[-.8,1.8,-29.4],[-.8,1.8,-29.4]], fov:38, foc:at('hob'), under:1}],
    [17.9, {eye:[[-1.6,1.9,-20.4],[-1.9,3.6,-19.4]], at:[[1,1.8,-31],[3,2.6,-35]], fov:46, ap:.1, foc:at('tuck')}]]}));

// ---------- the hill, a little later ----------
scene('n01e', place('village_dawn', X => { X.F = friends(X, [[2.6,'c_never','bett'],[5.5,'b_loads','corrie'],[9.1,'c_told','bett'],[12.6,'h_listen','corrie'],[16.7,'c_dip','bett'],[21.8,'h_keep']]); ['corrie','hob','bett','tuck'].forEach(n => X.F.add(n)); X.V.hammer.visible = false; const h = X.V.hammer.clone(true); h.visible = true; h.position.set(.05,-.45,-.24); h.rotation.set(0,0,2.5); X.F.C.hob.parts.body.add(h); X.E = eyeOf(X); X.E.scale.setScalar(.8);
      const e = [[3,-57],[4.6,-59]]; X.K = {corrie:walk(X, [[2.2,-54.8],[4,-57.5],[6.1,-59.2]], -2.2, 2.2), hob:walk(X, [[.6,-55.2],[2.6,-58],[4.5,-59.5]], -2, 2.1), bett:walk(X, [[0,-54],[4,-56.6],[7.6,-58.7]], -1.8, 2.6), tuck:walk(X, [[-1,-53.4],[4,-56],[8.6,-57.6]], -1.4, 2.6)};
      X.G = {corrie:walk(X, [[6.1,-59.2],[5.2,-63],[2,-70],[0,-78]], 18.1, 3.9), bett:walk(X, [[7.6,-58.7],[6.6,-63],[3.4,-70],[1.4,-78]], 19.1, 3.6), tuck:walk(X, [[8.6,-57.6],[7,-62.6],[4,-70],[2,-78]], 19, 3.5), hob:walk(X, [[4.5,-59.5],[5.6,-63],[6,-70],[5,-78]], 26.6, 2.6)}; }, {lit:[6, -60, 9], dur:34,
  upd(t, X){ const C = X.F.C, {corrie, hob, bett, tuck} = C; X.town.tick(t, X); X.V.sun([4,-56]); for (const n in C) C[n].go(t < X.G[n][1][0] ? X.K[n] : X.G[n], t, {yaw:t < X.G[n][1][0] && t > X.K[n].end - .4 ? (n === 'hob' && t > 11.6 && t < 21 ? 1.0 : n === 'corrie' && t > 11.8 ? -.5 : 0) : undefined, turn:4.5});
    // the Eye on her palm: it dips towards the ground to the north, twice
    const k = ss(seg(t,10.9,11.7)), hand = corrie.g.localToWorld(V3(-.16,1.2,.56)), dip = Math.max(0, Math.sin(cl((t-15.9)/.55)*Math.PI)) + .7*Math.max(0, Math.sin(cl((t-16.6)/.5)*Math.PI)); X.E.visible = k > .02 && t < 18.15; X.E.position.copy(hand).add(V3(0, .12 + .03*Math.sin(t*2.2) - .2*dip, -.16*dip)); X.E.rotation.set(.5*dip, Math.PI, 0); if (k > 0 && t < 18.3) corrie.reach(hand, k);
    const view = V3(-2,3,-10); for (const n in C) C[n].idle = view; corrie.idle = t > 10.8 ? (t > 15.4 && t < 16.6 ? X.E.position.clone() : t > 12.4 && t < 15.4 ? (t > 14.2 ? X.E.position.clone() : hd(hob)) : t > 18 ? V3(0,12,-90) : view) : view; if (t > 14.2 && t < 16.6) corrie.eyesOn = X.E.position.clone(); else corrie.eyesOn = null; if (t > 8 && t < 10) bett.idle = hd(corrie); bett.idle = t > 18.6 ? V3(0,12,-90) : bett.idle; tuck.idle = t > 5.2 && t < 9 ? hd(corrie) : t > 18.6 ? V3(0,12,-90) : view; hob.idle = t > 11.4 && t < 18.2 ? hd(corrie) : t < 21.2 && t > 18.2 ? V3(0,13,-80) : t > 21.2 && t < 26.4 ? view : t > 26.4 ? V3(0,12,-90) : view; hob.mood = t > 11.2 && t < 12.6 ? 'down' : null; X.F.upd(t); },
  shots:[
    [0, {eye:[X => V3(...X.m.cams.hill).add(V3(1.2,.4,-.6)), X => V3(...X.m.cams.hill).add(V3(.6,0,.6))], at:[[2,8,-34],[2,8,-34]], fov:46, ap:.06, foc:() => V3(4,10,-46)}],
    [5.2, {eye:[X => V3(6.2, X.floorOf(6,-55)+2.2, -54.6), X => V3(6.3, X.floorOf(6,-55)+2.2, -54.9)], at:[[6.2,13.55,-59],[6.2,13.55,-59]], fov:44, foc:at('bett')}],
    [8.8, {eye:[[7.6,13.75,-56.9],[7.45,13.72,-57]], at:[[6.1,13.5,-59.2],[6.1,13.5,-59.2]], fov:38, foc:at('corrie')}],
    [11.9, {eye:[[6.9,13.85,-57.2],[6.7,13.8,-57.35]], at:[[5.1,13.5,-59.4],[5.1,13.5,-59.4]], fov:42, foc:at('hob')}],
    [15.6, {eye:[[5.4,13.5,-57.4],[5.5,13.5,-57.6]], at:[X => X.E.position, X => X.E.position], fov:34, follow:6, foc:X => X.E.position}],
    [17.5, {eye:[[2.6,13.7,-55.6],[2.4,13.7,-55.8]], at:[[6.4,13.3,-60.5],[5,13.2,-63]], fov:46, ap:.12, foc:at('corrie')}],
    [21, {eye:[[5.9,13.75,-57.3],[5.8,13.72,-57.4]], at:[[4.5,13.55,-59.5],[4.5,13.55,-59.5]], fov:36, foc:at('hob')}],
    [24, {eye:[[2.7,14.7,-66.5],[2.2,18.4,-66]], at:[[3.2,12.6,-46],[1.4,12.2,-30]], fov:42, fov2:46, ap:.06, foc:() => V3(4,12,-50), fo:1.8, ease:1}]]}));
}
