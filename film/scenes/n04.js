// The friends, trailer 4: Two Hundred and Seven. Hob alone. a the frame stays dark, b the well, c the grove, d the sign.
for (const s of ['blocks','overworld','satellite','arrival','well','grove']) document.write(`<script src="../film/sets/${s}.js"><\/script>`);
{
const {scene, TH, V3, ss, seg, cl, lerp, arc, yaw, hn, friends, eyeOf, place, walk, line} = window.TR, hd = P => P.eyeP(), at = (n, dy=0) => X => X.F.C[n].eyeP().add(V3(0,dy,0)), stand = (P, p, y, t) => P.go([[0,...p],[99,...p]], t, {yaw:y});
const NIGHT = {hemi:.17, key:.8, keyCol:'#b9ccff', hor:'#164a5a', glow:'#4fa3b4', shaft:'#4d8a9a', ex:.95};
// Hob's hammer: 'back' or 'hand'. X.hold(k) moves it
const hammers = X => { const mk = hand => { const g = new TH.Group(), a = X.blk('stripped_oak_log', 0, -.1, 0, {g}), b = X.blk('iron_block', 0, .3, 0, {g}); a.scale.set(.085,.78,.085); b.scale.set(.46,.22,.22); if (hand){ g.position.set(0,-.62,.3); g.rotation.set(Math.PI/2,0,0); X.F.C.hob.parts.right_arm.add(g); } else { g.position.set(.05,-.45,-.24); g.rotation.set(0,0,2.5); X.F.C.hob.parts.body.add(g); } return g; }, B = mk(0), H = mk(1); X.hold = k => { H.visible = !!k; B.visible = !k; }; X.hold(0); };
// the Eye he pulled out, dim now, and the strip of gold cloth from the porch
const eye = X => { X.E = eyeOf(X); X.E.scale.setScalar(.66); X.gl = X.lamp(V3(), '#6df5cf', 0, 6); X.eyeAt = (p, k=1, ry=0) => { X.E.visible = k > 0; X.E.position.copy(p); X.E.rotation.y = ry; X.E.iris.material.color.set('#8dffd9').multiplyScalar(.5 + 1.1*k); X.gl.position.copy(p).add(V3(0,.2,0)); X.gl.intensity = 9*.2*k; }; X.eyeAt(V3(0,-40,0), 0); };
const palm = (P, side='right') => { P.g.updateMatrixWorld(true); return P.parts[side+'_arm'].localToWorld(V3(0,-.8,.12)); };
const cloth = X => { const g = new TH.Group(), m = ['#e0b458','#c2923a'].map(c => new TH.MeshLambertMaterial({color:c})), q = (w, h, x, y, k) => { const b = new TH.Mesh(new TH.BoxGeometry(w,h,.035), m[k]); b.position.set(x,y,0); g.add(b); }; q(.15,.2,0,-.1,0); q(.14,.2,.01,-.29,1); q(.12,.16,-.01,-.46,0); g.visible = false; X.s.add(g); return g; };
// one of the First, turning slowly to what it looks at; sway while it speaks
const face = (X, A, p, look, k=1.3) => { const a = yaw(p, look); if (!A.set || X.dt === 0 || Math.abs(X.dt) > .3){ A.set = 1; A.at(p, a); } else { const d = Math.atan2(Math.sin(a-A.g.rotation.y), Math.cos(a-A.g.rotation.y)); A.at(p, A.g.rotation.y + d*Math.min(1, X.dt*k)); } };
const up = (A, h=2.7) => A.g.position.clone().add(V3(0,h,0));

// ---------- the frame stays dark ----------
scene('n04a', place('arrival', X => { X.F = friends(X, [[1.5,'h_comeon'],[5.2,'h_allright'],[16.6,'h_hello'],[24.2,'h_talking']]); X.F.add('hob', {step:'fx/step_hall'}); hammers(X); eye(X); X.st.lit = 0; X.st.eye.visible = false; X.C = X.mob('seam-crawler', {s:1.7}); X.el = X.lamp(V3(), '#b06cff', .3, 7); X.Y = X.mob('the-first@wayfinder'); X.yl = X.lamp(V3(), '#b9d2ff', 0, 13);
    X.K = walk(X, [[1.7,0,2.1],[1.2,0,3.4],[1,0,5.4],[1,0,9],[.2,0,13]], 29.4, 1.5); },
  {dur:34, flat:.06, tune:NIGHT,
  upd(t, X){ const {hob} = X.F.C, A = X.C, Y = X.Y, sock = V3(...X.m.eyeAt); X.town.tick(t, X); X.st.rl.forEach(l => { l.intensity *= .35; });
    const turn = t > 8.7; if (t < 29.4) stand(hob, [1.7,0,2.1], turn ? -.08 : 2.75, t); else hob.go(X.K, t, {turn:4, step:'fx/step_hall'}); const fight = t > 9 && t < 25.6; X.hold(fight);
    // the Eye goes in; the frame does nothing; he takes it out again
    const out = ss(seg(t,6.8,7.4)), h = hob.g.localToWorld(V3(.28,1.2,.6)); X.eyeAt(sock.clone().lerp(h, out), t < .7 ? .6 : lerp(.5,.28,seg(t,1,4)), hob.g.rotation.y*out); if (t < 8.4) hob.reach(t < 6.8 ? sock : X.E.position, t < 1.2 || t > 6 ? 1 : .0 + (1-seg(t,1.2,1.8)) + seg(t,5.8,6.2), 'left'); if (t >= 8.4){ X.E.visible = t < 8.7; X.gl.intensity = 0; } hob.crouch(t < 8.4 ? 1 - ss(seg(t,7.4,8.2)) : 0);
    // it has come in over the threshold while his back was turned
    const p = line([[0,1,0,9.4],[4,1,0,8.6],[8,1,0,7.2],[9,1,0,6.9],[12.4,1.1,0,5.6],[13.6,1.1,0,5.6],[16.2,.8,0,8.4],[17.4,-1.4,0,11],[19,-6,0,14]], t), p2 = line([[0,1,0,9.4],[4,1,0,8.6],[8,1,0,7.2],[9,1,0,6.9],[12.4,1.1,0,5.6],[13.6,1.1,0,5.6],[16.2,.8,0,8.4],[17.4,-1.4,0,11],[19,-6,0,14]], t+.2); A.at(p, t < 16 ? Math.PI : yaw(p, p2)); A.g.visible = t < 18.9; A.seq2([[0,'stalk'],[8.6,'freeze'],[9.6,'stalk'],[12.2,'freeze'],[13.7,'stalk',-1],[16.1,'walk',1.8]], t, .25); X.el.position.copy(A.g.position).add(V3(0,1.1,-1)); X.el.intensity = 9*.38*seg(t,7,8.6)*(1-seg(t,13.4,16)); X.el.visible = A.g.visible;
    if (t > 9 && t < 24){ hob.parts.right_arm.rotation.x = -1.5 - .12*Math.sin(t*3) + .25*ss(seg(t,21,24)); }
    // and what it does not want to meet
    const yp = t < 28 ? V3(1,0,lerp(13,8.6,ss(seg(t,12.6,16.4)))) : line([[28,1,0,8.6],[34,-.8,0,17]], t); Y.g.visible = t > 12.6; Y.at(yp, t < 27.8 ? Math.PI : Math.PI - Math.min(1, (t-27.8)/1.3)*(Math.PI+.2)); Y.seq2([[0,'stretch_walk',.9],[16.4,'idle_wayfinder_lantern'],[27.9,'stretch_walk',1.1]], t, .5); X.yl.position.copy(Y.g.position).add(V3(.3,2.1,-.5)); X.yl.intensity = 9*.4*ss(seg(t,12.6,15.6));
    hob.idle = t < 5 ? sock : t < 8.6 ? (t < 6.8 ? V3(2.5,.6,-.5) : X.E.position) : t < 15 ? A.g.position.clone().add(V3(0,.9,0)) : up(Y); if (t > 29.8) hob.idle = up(Y, 2.2); if (t > 16.4 && t < 29.4) hob.eyesOn = up(Y); else hob.eyesOn = null; X.F.upd(t); },
  shots:[
    [0, {eye:[[4.4,1.7,2.9],[4.1,1.7,2.8]], at:[[2,1.2,.9],[2,1.25,1]], fov:46, fi:.9, foc:at('hob'), ap:.3}],
    [4.8, {eye:[[3.3,1.55,1],[3.2,1.55,1.1]], at:[[1.7,1.35,2.1],[1.7,1.35,2.1]], fov:44, foc:at('hob')}],
    [8.2, {eye:[[3.4,1.9,.7],[3.2,1.9,.9]], at:[[1.1,1,5.6],[1.1,1,5.2]], fov:50, foc:X => X.C.g.position.clone().add(V3(0,.8,0)), ap:.2}],
    [11.6, {eye:[[1,2.6,8.6],[1,2.4,8.3]], at:[[1.5,1,3.2],[1.5,1.05,3]], fov:50, foc:at('hob'), ap:.2, under:1}],
    [13.8, {eye:[[3.1,2,.4],[3,2.1,.7]], at:[[1,1.6,8],[1,1.9,8]], fov:50, foc:X => up(X.Y,2), ap:.15}],
    [17, {eye:[[.5,1.7,4.6],[.6,1.7,4.4]], at:[[1.7,1.55,2.1],[1.7,1.55,2.1]], fov:42, foc:at('hob')}],
    [20.3, {eye:[[2.1,1.2,5.2],[2,1.25,5.4]], at:[[1,2.5,8.6],[1,2.6,8.6]], fov:44, foc:X => up(X.Y), under:1}],
    [23.9, {eye:[[.6,1.7,4.2],[.65,1.7,4.1]], at:[[1.7,1.55,2.1],[1.7,1.55,2.1]], fov:40, foc:at('hob')}],
    [25.8, {eye:[[4.6,2.5,1],[4.4,2.7,1.2]], at:[[1,1.7,7],[.8,1.7,8]], fov:50, foc:X => up(X.Y,2), ap:.12}],
    [30.6, {eye:[[2.6,2.4,20],[2.2,2.6,20.8]], at:[[.6,1.7,10],[.2,1.7,11]], fov:46, foc:X => up(X.Y,2), ap:.12, fo:1}]],
  cues:[[.75, X => { X.snd('fx/eye_set', .8, .7); X.emit('portal', V3(...X.m.eyeAt), {n:8, r:.15, sp:.5, v:[0,.3,0], size:.1, life:.7}); }], [7, X => X.snd('fx/hook', .7, 1.2)], [8.2, X => X.snd('seam_crawler/ambient', .9, .85)], [9.8, X => X.snd('seam_crawler/step', .8)], [11, X => X.snd('seam_crawler/step', .9)], [12, X => X.snd('seam_crawler/windup', .7, .8)], [13, X => X.snd('the_first/step', .8)], [14.4, X => { X.snd('the_first/step', .9); X.snd('seam_crawler/step', .7); }], [15.6, X => X.snd('the_first/step', .9)], [16.4, X => X.snd('seam_crawler/step', .6)], [28.4, X => X.snd('the_first/step', .9)], [30, X => X.snd('the_first/step', .8)], [31.6, X => X.snd('the_first/step', .7)]]}));

// ---------- the well: counted ----------
scene('n04b', place('well', X => { X.F = friends(X, [[15.6,'h_imhob'],[20,'h_right'],[30.6,'h_getme'],[39.6,'h_dusty'],[43.2,'h_person']]); X.F.add('hob', {step:'fx/step'}); hammers(X); eye(X); X.G = cloth(X); X.R = {}; for (const r of ['wellkeeper','mender','gatherer','mourner','elder','wayfinder']) X.R[r] = X.mob('the-first@'+r); X.wfl = X.lamp(V3(), '#8ff0e0', .3, 9); X.face = X.lamp(V3(), '#d8c8ff', .1, 5);
    X.K = walk(X, [[-1.6,0,19],[-1.4,0,10],[-.5,0,3.5]], -.5, 1.9); },
  {dur:57, tune:{ex:.98},
  upd(t, X){ const {hob} = X.F.C, R = X.R, S = X.m.spots, w = up(R.wellkeeper), h = V3(0,1.6,0); hob.go(X.K, t, {turn:4, step:'fx/step', yaw:t > X.K.end - .3 ? (t < 34.4 || t > 45.4 ? -2.45 : -2.3) : undefined}); X.town.tick(t, X);
    const me = hob.g.position; S.gatherer = [6.2,5.4]; for (const r in S){ const p = V3(S[r][0], 0, S[r][1]); face(X, R[r], p, r === 'wellkeeper' ? (t < 7 ? h : me) : t > 2 + (S[r][0]+6)*.3 ? me : h); }
    R.wellkeeper.seq2([[0,'idle_wellkeeper_vessel'],[7.4,'consider'],[14,'listen'],[17,'idle_reach'],[22.4,'consider'],[29.6,'listen'],[45.8,'idle_reach'],[52,'idle_wellkeeper_watch']], t, .6); R.mender.seq2([[0,'idle_mender_lens'],[5,'idle_glance'],[12,'listen'],[36,'consider'],[44,'idle_halo']], t, .6); R.gatherer.seq2([[0,'idle_gatherer_basket'],[4,'idle_glance'],[12,'listen'],[40,'idle_sway']], t, .6); R.mourner.seq2([[0,'idle_mourner_vigil'],[33.6,'consider'],[40,'idle_mourner_vigil']], t, .8); R.elder.seq2([[0,'idle_elder_rest'],[9,'listen'],[24,'idle_elder_tendrils']], t, .6);
    // the mourner comes round to look at his face
    { const u = ss(seg(t,31.4,35)), v = ss(seg(t,41.4,45.4)), p = V3(-5.4,0,-2.6).lerp(V3(-2.5,0,5.1), u).lerp(V3(-6.2,0,4.4), v), A = R.mourner; if (t > 31.4 && t < 45.4){ face(X, A, p, t < 34 ? V3(-2.5,0,7) : t > 41.4 ? V3(-9,0,4) : me, 4); A.seq2([[0,'idle_mourner_vigil'],[31.4,'stretch_walk'],[34.8,'consider'],[41.4,'stretch_walk'],[45,'idle_mourner_vigil']], t, .5); } else if (t >= 45.4){ face(X, A, p, me, 3); } }
    R.wayfinder.at(V3(3.8,0,1.6), yaw(V3(3.8,0,1.6), me)); R.wayfinder.seq2([[0,'idle_wayfinder_lantern']], t); X.wfl.position.copy(R.wayfinder.g.position).add(V3(-.3,2.1,.2));
    // the Eye, held up to be looked at; the strip of cloth, later
    const e = ss(seg(t,21.2,22.2))*(1-ss(seg(t,29,29.9))); if (e > 0){ hob.reach(w.clone().add(V3(0,-1.1,0)), e, 'right'); X.eyeAt(palm(hob).add(V3(0,.12,0)), e*.45, hob.g.rotation.y); } else X.eyeAt(V3(0,-40,0), 0);
    const c = ss(seg(t,51.2,52.2)); X.G.visible = c > .1; if (c > 0){ hob.reach(hob.g.localToWorld(V3(-.5,1.05,.9)), c, 'right'); X.G.position.copy(palm(hob)); X.G.rotation.set(.08*Math.sin(t*2), hob.g.rotation.y, .06*Math.sin(t*1.6)); }
    X.st.pulse = Math.exp(-Math.pow((t-9.5)/3,2)) + Math.exp(-Math.pow((t-18.4)/1.5,2)) + .5*Math.exp(-Math.pow((t-26)/3,2)) + .7*Math.exp(-Math.pow((t-49)/3,2));
    const mo = up(R.mourner); hob.idle = t < 3 ? h : t < 4.6 ? up(R.gatherer) : t < 6.2 ? up(R.mender) : t < 21 ? w : t < 22.6 ? X.E.position : t < 30.4 ? w : t < 33.6 ? V3(-1.4,1,2.2) : t < 41.6 ? mo : t < 51.4 ? w : X.G.position; hob.eyesOn = t > 30.5 && t < 33.4 ? V3(-1.4,1.05,2.2) : t > 39.8 && t < 41.8 ? V3(-1.6,.95,3) : t > 43 && t < 46 ? w : null; X.F.upd(t);
    X.face.position.copy(hob.eyeP()).lerp(w, .35).add(V3(.3,0,.4)); X.hw = w; X.mo = mo; },
  shots:[
    [0, {eye:[[-8.6,4.6,24],[-6.6,3.6,20]], at:[[-.6,2.4,4],[-.6,2,3]], fov:42, fi:1.2, ap:.08, foc:at('hob')}],
    [4.6, {eye:[[.5,1.6,5.4],[.4,1.7,5.2]], at:[[-1.2,2,1.6],[-1.4,2.1,1.2]], fov:52, foc:X => X.hw, ap:.3}],
    [9.6, {eye:[[-1,1.5,2.5],[-1,1.5,2.4]], at:[[-2.7,2.7,.2],[-2.7,2.75,.2]], fov:46, foc:X => X.hw}],
    [14.4, {eye:[[-1.9,1.9,1.9],[-1.8,1.85,2]], at:[[-.5,1.55,3.5],[-.5,1.55,3.5]], fov:44, foc:at('hob')}],
    [16.7, {eye:[[1,1.9,4.3],[.9,1.9,4.2]], at:[[-1.9,2.2,.9],[-1.9,2.25,.9]], fov:46, foc:X => X.hw, ap:.35}],
    [19.7, {eye:[[-1.8,1.85,2],[-1.75,1.8,2.1]], at:[[-.5,1.5,3.5],[-.5,1.45,3.5]], fov:44, foc:at('hob')}],
    [22.6, {eye:[[1.5,1.5,1.7],[1.3,1.6,1.9]], at:[[-1.5,2.1,2],[-1.5,2.1,1.9]], fov:52, foc:X => X.E.visible ? X.E.position.clone() : X.hw, ap:.3}],
    [26.8, {eye:[[-1.1,1.45,2.7],[-1.1,1.45,2.6]], at:[[-2.7,2.65,.2],[-2.7,2.7,.2]], fov:44, foc:X => X.hw}],
    [30.2, {eye:[[-1.7,1.75,2.2],[-1.65,1.7,2.3]], at:[[-.5,1.5,3.5],[-.5,1.5,3.5]], fov:40, foc:at('hob')}],
    [33.6, {eye:[[1.1,1.4,5.5],[.9,1.5,5.4]], at:[[-1.6,2,4.4],[-1.6,2,4.4]], fov:52, foc:at('hob'), ap:.3}],
    [36.2, {eye:[[-1.2,1.55,3.3],[-1.2,1.6,3.3]], at:[X => X.mo.clone().add(V3(0,-.1,0)), X => X.mo.clone().add(V3(0,-.1,0))], fov:46, foc:X => X.mo}],
    [39.3, {eye:[[-1.7,1.7,2.4],[-1.7,1.7,2.4]], at:[[-.5,1.55,3.5],[-.5,1.55,3.5]], fov:40, foc:at('hob')}],
    [45.8, {eye:[[1.1,1.8,4.2],[.9,1.85,4.1]], at:[[-1.9,2.3,.9],[-1.9,2.35,.9]], fov:46, foc:X => X.hw, ap:.35}],
    [50.8, {eye:[[-1.1,1.75,1.75],[-1.1,1.7,1.85]], at:[[-.85,1.1,3.1],[-.85,1.1,3.1]], fov:52, foc:X => X.G.position.clone()}],
    [54.2, {eye:[[4.6,3,8.4],[5.4,3.6,9.4]], at:[[-.8,1.6,2.6],[-.8,1.6,2.6]], fov:48, ap:.1, foc:at('hob'), fo:1}]],
  cues:[[1.4, X => X.snd('the_first/step', .5)], [4, X => X.snd('the_first/ambient', .3, .8)], [32, X => X.snd('the_first/step', .8)], [33.4, X => X.snd('the_first/step', .8)], [34.8, X => X.snd('the_first/step', .7)], [43, X => X.snd('the_first/step', .5)]]}));

// ---------- the grove: somebody else who came through ----------
const life = X => { X.gr.life = 1; X.egg = window.TR.egg(X, .62); X.egg.position.set(0,1.52,0); X.M = [0,1,2,3,4].map(i => X.mob('chorus-moth', {s:.62+.14*hn(i,3,2)})); X.Gz = X.mob('breath-grazer', {s:.85}); }, live = (t, X, c) => { window.SETS.grove.tick(t, X); X.egg.mt.emissiveIntensity = .9 + .4*Math.sin(t*2.2);
  X.M.forEach((M, i) => { const f = u => { const a = u*(.34+.12*hn(i,1,4))*(i%2?1:-1)+i*1.7, R = 2.2+3*hn(i,5,1); return [c[0]+Math.cos(a)*R, 2.6+1.8*hn(i,7,1)+Math.sin(u*1.5+i*2)*.3, c[1]+Math.sin(a)*R]; }; M.fly([-1,-.5,0,.5,1].map(d => [t+d, ...f(t+d)]), t, {mid:.1, min:.6}); M.seq2([[0,i%2?'drift':'fly'],[12+i,'fly'],[20+i,'drift']], t+i*1.1); }); X.Gz.at(V3(6.4,1+.12*Math.sin(t*1.3),-3.4+t*.02), -1.1+.2*Math.sin(t*.3)); X.Gz.seq2([[0,'feed'],[9,'graze'],[18,'idle_stretch'],[26,'feed']], t, .5); };
const SOFT = {far:130, fog:[24,150], key:1.0, motes:300, hemi:.26, ex:.96};
scene('n04c', place('grove', X => { X.F = friends(X, [[4,'h_tall'],[8.4,'w_careful','hob'],[15.2,'h_yourewren','wren'],[17.4,'w_again','hob'],[19.6,'h_scarf','wren'],[25.6,'w_sunday','hob'],[29.4,'h_ten','wren'],[31.8,'w_ten','hob']]); X.F.add('hob', {step:'fx/step'}); X.F.add('wren', {step:'fx/step'}); hammers(X); life(X); X.G = cloth(X); X.f1 = X.lamp(V3(), '#ffe2c4', .045, 5); X.blk('grove_sprout', 1.3, .3, 6.2).scale.setScalar(.6);
    X.K = walk(X, [[4,21],[3,14],[2,10],[1.4,7.2]], -.6, 1.75); X.W = walk(X, [[-6.4,2.2],[-4.4,3.4],[-2.3,5.4]], 21, 1.5); },
  {dur:37.5, flat:.06, tune:SOFT,
  upd(t, X){ const {hob, wren} = X.F.C, sp = V3(1.3,.2,6.2); hob.go(X.K, t, {turn:t > 11 ? 5 : 3, step:'fx/step', yaw:t > X.K.end - .2 ? (t < 11.6 ? Math.PI + .1 : -2) : undefined}); live(t, X, [0,4]);
    if (t < 21) stand(wren, [-6.4,0,2.2], yaw(V3(-6.4,0,2.2), hob.g.position), t); else wren.go(X.W, t, {turn:4, step:'fx/step', yaw:t > X.W.end - .2 ? yaw(V3(-2.3,0,5.4), hob.g.position) : undefined}); if (t < 11.4){ wren.crouch(.8*(1 - ss(seg(t,9.6,11)))); }
    // one foot in the air over the sprout
    { const k = ss(seg(t,8.8,9.1))*(1-ss(seg(t,11.4,12))); hob.parts.right_leg.rotation.x -= .75*k; }
    const g = 1-ss(seg(t,24.4,25.2)), c = ss(seg(t,20.4,21.2))*g; X.G.visible = c > .1; if (c > 0){ hob.reach(hd(wren).add(V3(0,-.5,0)), c*.9, 'right'); X.G.position.copy(palm(hob)); X.G.rotation.set(0, hob.g.rotation.y, .06*Math.sin(t*1.6)); }
    hob.idle = t < 3.6 ? V3(-4+3*Math.sin(t),5,0) : t < 6 ? V3(0,2,0) : t < 8.4 ? X.M[0].g.position : t < 11.4 ? sp : hd(wren); if (t > 8.5 && t < 11.4) hob.eyesOn = t < 9.2 ? hd(wren) : sp; else hob.eyesOn = null; wren.idle = t < 8 ? V3(-6.2,.2,3.4) : t > 27.6 && t < 29.4 ? X.G.position.clone().setY(1) : t > 30.8 && t < 32.4 ? V3(2,6,9) : hd(hob); wren.eyesOn = t > 32.9 && t < 34.4 ? V3(2,6,9) : null; X.F.upd(t); const a = hd(wren), d = hob.g.position.clone().sub(wren.g.position).setY(0).normalize(); X.f1.position.copy(a).addScaledVector(d, 1.2); },
  shots:[
    [0, {eye:[[6.4,6.6,27],[4.6,4.4,19.6]], at:[[2.4,1.8,10],[1.6,1.8,6]], fov:52, fi:1.2, ap:.1, foc:at('hob')}],
    [3.8, {eye:[[.3,1.75,5.3],[.4,1.7,5.1]], at:[[2,1.4,10],[1.5,1.5,7.6]], fov:42, foc:at('hob')}],
    [8.2, {eye:[[2.9,.55,4.7],[2.8,.55,4.7]], at:[[1.3,.95,7],[1.3,1,7]], fov:52, foc:() => V3(1.3,.5,6.6)}],
    [10.6, {eye:[[2.1,1.9,9],[1.9,1.9,8.8]], at:[[-3.4,1.3,3.4],[-3.7,1.3,3.3]], fov:42, foc:at('wren'), ap:.3}],
    [13.2, {eye:[[-5.1,1.5,3.4],[-5.2,1.5,3.35]], at:[[-6.4,1.5,2.2],[-6.4,1.5,2.2]], fov:42, foc:at('wren')}],
    [15, {eye:[[-.3,1.7,6.2],[-.2,1.7,6.2]], at:[[1.4,1.55,7.2],[1.4,1.55,7.2]], fov:42, foc:at('hob')}],
    [16.8, {eye:[[-5,1.55,3.2],[-5.1,1.55,3.1]], at:[[-6.4,1.5,2.2],[-6.4,1.5,2.2]], fov:38, foc:at('wren')}],
    [19.4, {eye:[[-1.1,1.75,5.5],[-1,1.7,5.6]], at:[[1.2,1.35,7.1],[1.2,1.35,7.1]], fov:46, foc:at('hob'), ap:.3}],
    [22.2, {eye:[[.1,2,11.2],[0,1.9,10.9]], at:[[-.9,1.3,6],[-.7,1.3,6.2]], fov:46, foc:at('hob'), ap:.2}],
    [25.3, {eye:[[-.7,1.65,6.2],[-.8,1.65,6.2]], at:[[-2.3,1.52,5.4],[-2.3,1.52,5.4]], fov:42, foc:at('wren')}],
    [29.2, {eye:[[-.7,1.7,6.2],[-.6,1.7,6.2]], at:[[1.4,1.55,7.2],[1.4,1.55,7.2]], fov:38, foc:at('hob')}],
    [31.4, {eye:[[-.8,1.6,6.3],[-1,1.6,6.2]], at:[[-2.3,1.55,5.4],[-2.3,1.6,5.4]], fov:42, foc:at('wren')}],
    [34.9, {eye:[[-.4,1.2,10.4],[-.4,1.2,11]], at:[[-.5,2.6,5],[-.5,3.4,4]], fov:56, ap:.08, foc:at('wren'), fo:.8}]],
  cues:[[2, X => X.snd('chorus_moth/ambient', .4)], [6.8, X => X.snd('breath_grazer/ambient', .5)], [13.6, X => X.snd('chorus_moth/ambient', .4, 1.2)], [24, X => X.snd('breath_grazer/ambient', .4, 1.1)]]}));

// ---------- the sign ----------
scene('n04d', place('grove', X => { X.F = friends(X, [[2,'w_forge','hob'],[4.7,'h_sign'],[10.2,'w_why','hob'],[12.6,'h_nice'],[16.4,'w_side','hob'],[21.6,'h_bett','wren'],[27.3,'w_sleep','hob']]); X.F.add('hob', {step:'fx/step'}); X.F.add('wren', {step:'fx/step'}); hammers(X); life(X); eye(X); X.set = new TH.Group(); window.WK.blk(X.set, 'lantern', 0, 0, 0, {s:.62}); X.set.position.set(-2.55,.31,3.6); X.s.add(X.set); X.sl = X.lamp(V3(-2.55,.75,3.7), '#ffd09a', .5, 9); },
  {dur:38, flat:.06, tune:{...SOFT, hemi:.13, ex:.95},
  upd(t, X){ const {hob, wren} = X.F.C; stand(hob, [-1.7,.02,2.9], .1, t); stand(wren, [-3.4,.02,2.7], .35, t); live(t, X, [-2.5,3.4]); hob.sit(1); wren.sit(1); X.key.intensity *= .3; X.gr.hl.intensity *= .6; for (const n of ['top','hor','low','glow','shaft']) X.look[n].multiplyScalar(.5); X.sl.intensity = 9*.21*(1+.06*Math.sin(t*11)); const lm = V3(-2.55,.5,3.6), far = V3(4,3,22);
    // he turns the Eye over in his lap while he says it
    X.eyeAt(hob.g.localToWorld(V3(0,.78,.62)), .4, t*.35); hob.reach(X.E.position, .8, 'right'); hob.reach(X.E.position, .8, 'left'); hob.idle = t < 4 ? hd(wren) : X.E.position; hob.eyesOn = t > 4.7 && t < 9.3 ? (t < 7.4 ? V3(-1.8,.3,5.2) : hd(wren)) : t > 12.6 && t < 14.4 ? V3(-2.1,.5,5) : null; wren.idle = t > 13.8 && t < 16 ? hd(hob) : t > 29.4 ? far : hd(hob); if (t > 29.4) hob.idle = V3(-3,14,20); X.F.upd(t); },
  shots:[
    [0, {eye:[[-2.2,1.5,7.6],[-2.3,1.4,7.2]], at:[[-2.5,1.1,2.8],[-2.5,1.1,2.8]], fov:44, fi:1, foc:at('hob',-.5), ap:.2}],
    [4.4, {eye:[[-2.6,1.05,4.9],[-2.5,1.05,4.8]], at:[[-1.7,1,2.9],[-1.7,1,2.9]], fov:42, foc:at('hob',-.55)}],
    [9.4, {eye:[[-2.2,1.1,4.6],[-2.25,1.1,4.6]], at:[[-3.4,1,2.7],[-3.4,1,2.7]], fov:40, foc:at('wren',-.55)}],
    [11.8, {eye:[[-2.4,1.05,4.6],[-2.35,1.05,4.5]], at:[[-1.7,1,2.9],[-1.7,1,2.9]], fov:38, foc:at('hob',-.55)}],
    [15.8, {eye:[[-2,1.15,4.7],[-2.1,1.15,4.7]], at:[[-3.4,1,2.7],[-3.4,1,2.7]], fov:42, foc:at('wren',-.55)}],
    [21.2, {eye:[[-2.6,1.1,4.6],[-2.55,1.1,4.5]], at:[[-1.7,1.02,2.9],[-1.7,1.02,2.9]], fov:38, foc:at('hob',-.55)}],
    [26.9, {eye:[[-1,1.4,5.8],[-1.1,1.4,5.8]], at:[[-2.6,1,2.8],[-2.6,1,2.8]], fov:44, foc:at('wren',-.55), ap:.25}],
    [29.6, {eye:[[-1.6,2,8.4],[1.4,9,21]], at:[[-2.5,1.2,2.8],[-1.6,4.2,1]], fov:52, ap:.06, foc:at('hob',-.5), fo:1.8}]],
  cues:[[1, X => X.snd('chorus_moth/ambient', .35)], [15.2, X => X.snd('breath_grazer/ambient', .35, 1.1)], [29, X => X.snd('chorus_moth/ambient', .3, 1.2)]]}));
}
