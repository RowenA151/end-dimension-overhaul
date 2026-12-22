// The friends, trailer 3: Run. a the far side, b no sea, c a cow, d the frame, e the back of the line.
for (const s of ['blocks','overworld','satellite','arrival']) document.write(`<script src="../film/sets/${s}.js"><\/script>`);
{
const {scene, TH, V3, ss, seg, cl, lerp, arc, yaw, friends, eyeOf, place, walk, line} = window.TR, hd = P => P.eyeP(), at = (n, dy=0) => X => X.F.C[n].eyeP().add(V3(0,dy,0)), stand = (P, p, y, t) => P.go([[0,...p],[99,...p]], t, {yaw:y}), ALL = ['corrie','hob','bett','tuck'];
const cast = (X, say) => { X.F = friends(X, say); ALL.forEach(n => X.F.add(n)); };
// Hob's hammer: across the back, or in the hand
const hammer = (X, hand) => { const g = new TH.Group(), a = X.blk('stripped_oak_log', 0, -.1, 0, {g}), b = X.blk('iron_block', 0, .3, 0, {g}); a.scale.set(.085,.78,.085); b.scale.set(.46,.22,.22); if (hand){ g.position.set(0,-.62,.3); g.rotation.set(Math.PI/2,0,0); X.F.C.hob.parts.right_arm.add(g); } else { g.position.set(.05,-.45,-.24); g.rotation.set(0,0,2.5); X.F.C.hob.parts.body.add(g); } return g; };
// thrown out of the frame at t0: up through the hole, over the rim, down at p; k tips them over on the way
const thrown = (P, t, t0, from, p, o={}) => { const u = seg(t, t0, t0+.85); if (t < t0){ P.go([[0,...from],[99,...from]], t, {yaw:0, quiet:true}); P.g.visible = false; return; } P.g.visible = true; const a = arc(V3(...from), V3(...p), u, 1.9), y = o.yaw ?? 0;
  if (u < 1){ P.go([[t-1,...a.toArray()],[t+1,...a.toArray()]], t, {yaw:y, quiet:true}); P.g.rotation.x = -(o.tip ?? .5)*Math.sin(u*Math.PI); P.parts.left_arm.rotation.z = 1.9; P.parts.right_arm.rotation.z = -1.9; P.parts.left_leg.rotation.x = .7; P.parts.right_leg.rotation.x = -.6; } else { stand(P, p, y, t); P.crouch(1 - ss(seg(t, t0+(o.down ?? 1.1), t0+(o.down ?? 1.1)+.7))); } };
const out = (X, t0) => [t0, X => { X.snd('fx/portal', .45, 1.4); X.emit('reverse_portal', V3(2.5,1.1,-.5), {n:34, r:.7, flat:true, v:[0,3,0], sp:1.4, size:.12, life:1.1, col:'#a9c4ff'}); }], thud = (t, p, s=.6) => [t, X => { X.snd('fx/land', s, 1.15); X.emit('poof', V3(...p), {n:8, flat:true, v:[0,.2,0], sp:1.5, r:.2, size:.28, life:.5, col:'#cfc9a0', add:false, op:.4}); }];
const NIGHT = {hemi:.17, key:.8, keyCol:'#b9ccff', hor:'#164a5a', glow:'#4fa3b4', shaft:'#4d8a9a', ex:.95};

// ---------- the far side: they come up out of the frame, one after another ----------
const L = {corrie:[2.4,0,3], bett:[1.1,0,3.9], tuck:[3.8,0,3.5], hob:[-.2,0,3]}, S0 = [2.5,-.4,-.5];
scene('n03a', place('arrival', X => { cast(X, [[6.3,'b_hurt','corrie'],[7.7,'c_no','bett'],[10.7,'b_ever','corrie'],[14.6,'t_again','bett'],[18.6,'h_landed','bett']]); hammer(X); X.F.C.bett.lantern('lantern', '#ffc98c', .2, 8); X.st.lit = 1; X.st.eye.visible = true; },
  {dur:22, flat:.06, tune:NIGHT,
  upd(t, X){ const {corrie, hob, bett, tuck} = X.F.C; X.st.power = .55 + .8*Math.max(0, ...[1,5,13.2,16.6].map(q => t > q ? Math.exp(-(t-q)*2.2) : 0)); X.town.tick(t, X);
    thrown(corrie, t, 1, S0, L.corrie, {yaw:t < 5.8 ? 0 : -1.0, down:1.4}); thrown(bett, t, 5, S0, L.bett, {yaw:t < 5.9 ? 0 : 2.18, down:.15}); thrown(tuck, t, 13.2, S0, L.tuck, {yaw:-.6, down:.3, tip:-1}); thrown(hob, t, 16.6, S0, L.hob, {yaw:1.75, down:3.4, tip:1.6});
    if (t > 17.4){ const k = 1 - ss(seg(t,20,21)); hob.sit && k > 0 && hob.sit(1); hob.g.position.y = .02 + (k > 0 ? .1 : 0); if (t > 17.8) hob.reach(hob.g.localToWorld(V3(-.2,.9,-.35)), .8*k); }
    const sky = V3(-14,16,26); corrie.idle = t < 5.2 ? (t < 3 ? V3(2.4,.3,6) : sky) : hd(bett); bett.idle = hd(corrie); tuck.idle = hd(bett); hob.idle = V3(.6,.5,4.4); if (t > 5.6 && t < 7.4) bett.reach(corrie.chest().add(V3(-.2,.15,0)), seg(t,5.8,6.1)*(1-seg(t,7,7.4))); if (t > 13.3 && t < 14.5){ corrie.idle = bett.idle = hd(tuck); } if (t > 16.7){ for (const P of [corrie, bett, tuck]) P.idle = hd(hob); } X.F.upd(t); },
  shots:[
    [0, {eye:[[4.9,2.6,4.6],[4.7,2.3,4.7]], at:[[2.3,1.3,-.2],[2.4,1,2.4]], fov:52, fi:1.1, foc:() => V3(2.5,1,1)}],
    [2.9, {eye:[[2.7,1.1,5],[2.6,1,5.1]], at:[[2.4,1.75,3],[2.4,1.75,3]], fov:46, foc:at('corrie')}],
    [4.8, {eye:[[-1.9,2.2,5],[-1.6,2,5.1]], at:[[2.2,1.2,1.6],[1.7,1.3,3.2]], fov:48, foc:at('corrie')}],
    [7.5, {eye:[[1.5,1.7,5],[1.55,1.7,4.9]], at:[[2.4,1.55,3],[2.4,1.55,3]], fov:42, foc:at('corrie')}],
    [10.5, {eye:[[1.65,1.75,2.1],[1.6,1.75,2.2]], at:[[1.1,1.55,3.9],[1.1,1.55,3.9]], fov:40, foc:at('bett')}],
    [13, {eye:[[1.3,1.5,5.4],[1.6,1.5,5.4]], at:[[2.9,1.7,0],[3.3,1.2,2.6]], fov:50, foc:() => V3(3.2,1.2,2.4), ap:.25}],
    [16.4, {eye:[[-2.8,1.9,5],[-2.5,1.6,4.9]], at:[[1.6,1.8,.2],[.2,1,2.6]], fov:50, foc:() => V3(.2,1,2.8), ap:.25}],
    [18.4, {eye:[[1.35,1.25,2.3],[1.3,1.35,2.35]], at:[X => X.F.C.hob.eyeP().add(V3(0,0,0)), X => X.F.C.hob.eyeP().add(V3(0,.12,0))], fov:48, foc:at('hob'), fo:.7}]],
  cues:[out(0,1), thud(1.85,L.corrie), out(0,5), thud(5.85,L.bett), out(0,13.2), thud(14.05,L.tuck,.4), out(0,16.6), [17.45, X => { X.snd('fx/bodyfall', .9); X.snd('fx/anvil', .18, 1.3); X.shake(.35); }]]}));

// ---------- outside: there isn't a sea ----------
const ROW = {tuck:[-.5,0,9.8], corrie:[.7,0,10.4], bett:[1.9,0,10.1], hob:[3.1,0,9.6]};
const strip = X => { const g = new TH.Group(), m = ['#e0b458','#c2923a'].map(c => new TH.MeshLambertMaterial({color:c})); const b = (w, h, d, x, y, z, k, r=0) => { const q = new TH.Mesh(new TH.BoxGeometry(w,h,d), m[k]); q.position.set(x,y,z); q.rotation.z = r; q.castShadow = true; g.add(q); return q; }; b(1.06,.14,1.06,0,0,0,0); g.tail = b(.14,.6,.04,.2,-.3,.55,1,.12); g.tail2 = b(.12,.42,.04,.03,-.22,.56,0,-.1); g.position.set(3,1.62,8); X.s.add(g); return g; };
scene('n03b', place('arrival', X => { cast(X, [[4.6,'t_sun','hob'],[7.6,'c_sea'],[10.4,'b_wrong','corrie'],[15,'h_birds','bett'],[19,'c_minute','hob'],[21.8,'h_one','corrie']]); hammer(X); X.F.C.bett.lantern('lantern', '#ffc98c', .2, 8); X.st.lit = 1; X.st.eye.visible = true; X.G = strip(X);
    const W = (a, b) => walk(X, [[1,0,4],[1,0,6.6],[a[0],0,a[2]]], b, 1.5); X.K = {corrie:W(ROW.corrie,-1.6), tuck:W(ROW.tuck,-1), bett:W(ROW.bett,-.4), hob:W(ROW.hob,1.2)}; X.K2 = walk(X, [[3.1,0,9.6],[3.35,0,9.15]], 24, .8); },
  {dur:29.5, flat:.06, tune:NIGHT,
  upd(t, X){ const C = X.F.C, {corrie, hob, bett, tuck} = C, far = V3(-20,3,60); X.town.tick(t, X); for (const n in C){ const K = n === 'hob' && t > 23.6 ? X.K2 : X.K[n]; C[n].go(K, t, {turn:4, step:'fx/step', yaw:t > K.end - .3 ? (K === X.K2 ? Math.PI : 0) : undefined}); C[n].idle = far; }
    tuck.idle = t < 4.4 ? V3(4,24,20) : t > 12 ? V3(-13,3,9) : far; bett.idle = t > 9.6 && t < 13.6 ? hd(corrie) : V3(30,2,60); hob.idle = t > 14.4 && t < 18 ? hd(bett) : t > 23.8 ? V3(3,1.4,8.5) : V3(20,6,50); corrie.idle = t > 12 && t < 14 ? hd(bett) : far; X.G.tail.rotation.x = .1*Math.sin(t*1.7); X.G.tail2.rotation.x = .1*Math.sin(t*1.7+.6); if (t > 25.4) hob.reach(V3(3.15,1.4,8.72), ss(seg(t,25.4,26.4))); X.F.upd(t); },
  shots:[
    [0, {eye:[[1.4,2.3,3.6],[1.2,2.5,5.4]], at:[[1,1.9,12],[1,2.3,16]], fov:54, fi:.8, ap:.06, foc:() => V3(1,1.5,10), lin:1}],
    [4.4, {eye:[[-1.3,1.25,12],[-1.2,1.25,11.9]], at:[[-.4,1.35,9.8],[-.4,1.35,9.8]], fov:44, foc:at('tuck')}],
    [6.9, {eye:[[.1,1.75,12.4],[.2,1.75,12.2]], at:[[.8,1.6,10.4],[.8,1.6,10.4]], fov:40, foc:at('corrie')}],
    [10.2, {eye:[[-.6,1.8,12.1],[-.5,1.8,12]], at:[[1.6,1.5,10.2],[1.6,1.5,10.2]], fov:42, foc:at('bett')}],
    [14.4, {eye:[[1.5,1.8,11.7],[1.6,1.8,11.6]], at:[[3.1,1.6,9.6],[3.1,1.6,9.6]], fov:40, foc:at('hob')}],
    [18, {eye:[[1.4,2.7,7.6],[1.3,3.1,7.4]], at:[[.9,2.2,16],[.8,2.8,16]], fov:56, ap:.05, foc:() => V3(1,1.5,10)}],
    [23.8, {eye:[[1.6,1.7,8.9],[1.75,1.68,8.85]], at:[[3.2,1.6,8.7],[3.2,1.55,8.6]], fov:44, foc:() => V3(3.1,1.6,8.6), fo:1}]]}));

// ---------- something with a lot of legs ----------
scene('n03c', place('arrival', X => { cast(X, [[3,'t_cow','bett'],[5.2,'b_cows','tuck'],[8.2,'t_legs','bett'],[13.4,'b_walk'],[18.4,'b_run']]); hammer(X); X.F.C.bett.lantern('lantern', '#ffc98c', .2, 8); X.st.lit = 1; X.st.eye.visible = true; strip(X); X.C = X.mob('seam-crawler', {s:1.7}); X.el = X.lamp(V3(), '#b06cff', .3, 7);
    X.K = {tuck:walk(X, [[-2.6,0,9.6],[-.4,0,8.9],[.6,0,8.3]], 15.7, 1), bett:walk(X, [[-.4,0,10],[.4,0,9.2],[.9,0,8.8]], 15.6, 1), corrie:walk(X, [[1.6,0,11.4],[1.6,0,9.8]], 15.8, 1), hob:walk(X, [[3.1,0,9.8],[2.1,0,9]], 15.9, .9)}; X.R = {tuck:walk(X, [[.6,0,8.3],[1,0,6.4],[1.3,0,2.8]], 18.9, 5), bett:walk(X, [[.9,0,8.8],[1.1,0,6.4],[1.4,0,2.8]], 19.1, 5), corrie:walk(X, [[1.6,0,9.8],[1.3,0,6.6],[1.2,0,2.8]], 19.2, 5), hob:walk(X, [[2.1,0,9],[1.2,0,6.8],[1,0,2.8]], 19.6, 4.6)}; },
  {dur:22.5, flat:.06, tune:NIGHT,
  upd(t, X){ const C = X.F.C, {corrie, hob, bett, tuck} = C, A = X.C, lair = V3(-13.4,0,12.4); X.town.tick(t, X); const crowd = V3(0,1,9);
    for (const n in C) C[n].go(t < 18.8 ? X.K[n] : X.R[n], t, {turn:t > 18.8 ? 11 : 5, step:'fx/step', yaw:t < X.K[n].start ? (n === 'tuck' ? -1.35 : n === 'bett' ? (t > 10.6 ? -1.3 : .5) : n === 'corrie' ? (t > 11.4 ? -1.4 : 0) : t > 11.6 ? -1.4 : .3) : t < 18.8 ? -1.45 : undefined});
    { const k = 1 - ss(seg(t,11.4,12)); if (k > 0){ corrie.sit(k); corrie.g.position.y += .06*k; } } tuck.idle = V3(-13,1.4,12); bett.idle = t > 10.6 ? V3(-13,1.6,12) : t > 5 && t < 7 ? hd(tuck) : V3(8,1,40); corrie.idle = t > 11.4 ? V3(-13,1.6,12) : V3(1.6,.1,12.2); hob.idle = t > 11.6 ? V3(-13,1.6,12) : V3(20,4,50);
    // it has been folded up in the chorus all along
    A.fade(1); if (t < 16.4){ const p = lair.clone().lerp(V3(-9.6,0,11.4), ss(seg(t,11.8,15))); A.at(p, yaw(p, crowd)); A.seq2([[0,'freeze'],[8.6,'idle_taste'],[11.8,'stalk'],[15,'freeze']], t); } else { const p0 = V3(-9.6,0,11.4); if (t < 19){ A.at(p0, yaw(p0, crowd)); A.g.position.x += Math.sin(t*46)*.014*seg(t,17,18.6); A.seq2([[15,'freeze'],[16.6,'pounce_windup',.4]], t, .3); } else { const u = seg(t,19,19.7), q = V3(-3.4,0,10.2); if (u < 1) A.at(arc(p0, q, u, 2), yaw(p0, q)); else { const r = line([[19.7,-3.4,0,10.2],[20,-3.2,0,10.1],[21.6,.6,0,8.4],[23,1,0,6.6]], t), r2 = line([[19.7,-3.4,0,10.2],[20,-3.2,0,10.1],[21.6,.6,0,8.4],[23,1,0,6.6]], t+.1); A.at(r, yaw(r, r2)); } A.seq2([[19,'leap',1.2],[19.72,'walk',2]], t, .12); } }
    X.el.position.copy(A.g.position).add(V3(1,1,-.4)); X.el.intensity = 9*(.06 + .3*seg(t,8.4,9.6) + .5*seg(t,16.6,18.6)); X.F.upd(t); },
  shots:[
    [0, {eye:[[6.2,2.2,13.6],[5.6,2.1,13.4]], at:[[-.6,1,9.6],[-1,1,9.8]], fov:48, fi:.5, ap:.12, foc:at('corrie')}],
    [2.8, {eye:[[-4.2,1.35,10.9],[-4.1,1.35,10.8]], at:[[-2.6,1.3,9.6],[-2.6,1.3,9.6]], fov:42, foc:at('tuck')}],
    [5, {eye:[[-1.5,1.7,11.5],[-1.45,1.7,11.4]], at:[[-.4,1.55,10],[-.4,1.55,10]], fov:42, foc:at('bett')}],
    [7.6, {eye:[[-1.6,1.6,8.8],[-2,1.6,8.9]], at:[[-12,1.6,12],[-12.6,1.4,12.2]], fov:40, fov2:22, foc:() => V3(-13,1,12.2), ap:.2}],
    [10.7, {eye:[[-3.2,1.6,11.6],[-3,1.6,11.4]], at:[[-.6,1.5,10],[-.3,1.5,10]], fov:46, foc:at('bett'), ap:.25}],
    [14.4, {eye:[[-12,.7,14.8],[-11.6,.7,14.6]], at:[[-7,1,10.8],[-6,1,10.6]], fov:50, foc:X => X.C.g.position.clone().add(V3(0,.7,0)), ap:.2}],
    [17, {eye:[[-7,.7,10.2],[-7.4,.65,10.3]], at:[[-9.6,.9,11.4],[-9.6,.8,11.4]], fov:46, foc:X => X.C.g.position.clone().add(V3(0,.7,0))}],
    [18.8, {eye:[[3.8,2.2,13.6],[3.2,2.2,13.2]], at:[[-3,1.2,9.8],[0,1.2,8]], fov:54, ap:.08, foc:() => V3(-1,1,9)}],
    [20.6, {eye:[[-.3,2.2,1.4],[-.4,2,1.2]], at:[[1,1.2,6.6],[1,1,5.6]], fov:52, under:1, foc:() => V3(1,1,6.4), ap:.12, fo:.15}]],
  cues:[[8.7, X => X.snd('seam_crawler/ambient', .7)], [12.4, X => X.snd('seam_crawler/step', .5)], [13.6, X => X.snd('seam_crawler/step', .6)], [14.8, X => X.snd('seam_crawler/step', .7)], [16.7, X => X.snd('seam_crawler/windup', 1, .7)], [19, X => X.snd('seam_crawler/pounce', 1.1, .85)], [19.7, X => { X.snd('fx/land', .9); X.shake(.9); X.emit('poof', V3(-3.4,.1,10.2), {n:16, flat:true, v:[0,.25,0], sp:2.4, r:.4, size:.4, life:.7, col:'#cfc9a0', add:false, op:.5}); X.bits('end_stone', V3(-3.4,.1,10.2), 9, {sp:3}); }], [20.5, X => X.snd('seam_crawler/step', .9)], [21, X => X.snd('seam_crawler/step', 1)], [21.5, X => X.snd('seam_crawler/step', 1.1)]]}));

// ---------- one at a time ----------
scene('n03d', place('arrival', X => { cast(X, [[1.2,'b_first','tuck'],[5.1,'c_follow','bett'],[8.6,'h_behind','corrie'],[15.4,'h_out','corrie'],[18.6,'c_doing','hob'],[22,'h_tellmum','corrie']]); X.hm = hammer(X, 1); X.st.lit = 1; X.st.eye.visible = true; X.C = X.mob('seam-crawler', {s:1.7}); X.el = X.lamp(V3(), '#b06cff', .3, 8); X.E = eyeOf(X); X.E.scale.setScalar(.66); X.gl = X.lamp(V3(), '#6df5cf', 0, 6); X.F.C.bett.lantern('lantern', '#ffc98c', .2, 8);
    const W = (p, t0, v) => walk(X, p, t0, v); X.K = {tuck:W([[1.2,0,3.6],[2.7,0,2.4],[2.8,.95,1.3]], -.8, 3), bett:W([[1.1,0,4.6],[3.4,0,3]], -1, 3), corrie:W([[1,0,5.4],[3.9,0,2.2],[3.5,0,1.9]], -.9, 3), hob:W([[1,0,6],[1.4,0,3.4]], -.7, 3), bett2:W([[3.4,0,3],[3.1,0,2.2],[3,.95,1.3]], 8.7, 2.6), corrie2:W([[3.5,0,1.9],[3.1,.95,1.25]], 13, 1.8), hob2:W([[1.4,0,3.4],[1.6,0,2.2]], 14, 2)}; },
  {dur:31, flat:.06, tune:NIGHT,
  upd(t, X){ const {corrie, hob, bett, tuck} = X.F.C, A = X.C, dn = V3(1,0,6.2), eye = V3(...X.m.eyeAt), hole = V3(2.5,.4,-.5); const pull = 26, lit = 1 - ss(seg(t,pull+.15,pull+.7)); X.st.lit = lit; X.st.eye.visible = t < pull; X.town.tick(t, X); X.st.rl.forEach(l => { l.intensity *= .3 + .7*lit; });
    const jump = (P, K, t0, y=Math.PI) => { if (t < t0){ P.go(K, t, {turn:8, step:'fx/step_hall', yaw:t > K.end - .15 ? y : undefined}); return; } const u = seg(t,t0,t0+.7), a = arc(P.j || (P.j = V3(...K[K.length-1].slice(1))), V3(2.5,-.6,-.5), u, 1.1); P.go([[t-1,...a.toArray()],[t+1,...a.toArray()]], t, {yaw:Math.PI, quiet:true}); P.parts.left_arm.rotation.z = 1.7; P.parts.right_arm.rotation.z = -1.7; if (u >= .82) P.g.visible = false; };
    jump(tuck, X.K.tuck, 3.2); jump(bett, t < 8.6 ? X.K.bett : X.K.bett2, 10.6, t < 8.6 ? -2.4 : Math.PI); jump(corrie, t < 13 ? X.K.corrie : X.K.corrie2, 21.5, t < 13 ? -.6 : t < 14.6 ? Math.PI : -1.05);
    hob.go(t < 14 ? X.K.hob : X.K.hob2, t, {turn:8, step:'fx/step_hall', yaw:t < X.K.hob.end - .1 || t > 14 && t < X.K.hob2.end - .1 ? undefined : t < 13.6 ? -.15 : t < 21 ? 2.6 : t < 27 ? 2.75 : 0});
    // it comes at the door, gets the hammer in the face, and comes again
    if (t < 11){ const K = [[0,1,0,13],[3,1,0,10],[6,1,0,8.6],[9.6,1,0,7.6],[11,1,0,7.6]], p = line(K, t); A.at(p, Math.PI); A.seq2([[0,'walk',1.4],[2.6,'stalk'],[9.4,'pounce_windup',.8]], t); } else if (t < 11.5) { const u = seg(t,11,11.45); A.at(arc(V3(1,0,7.6), V3(1.25,0,5), u, .8), Math.PI); A.seq2([[11,'leap',1.6]], t, .1); } else if (t < 27.6){ const p = line([[11.5,1.25,0,5],[11.8,.9,0,7],[12.6,.8,0,8.2],[20,.8,0,8.4],[23.6,.9,0,7.4],[27.6,1,0,6.4]], t); A.at(p, Math.PI); A.hurt(t < 11.9 ? 1 : 0); A.seq2([[11.45,'hurt'],[11.9,'sprawl',.9],[14.5,'freeze'],[20,'stalk'],[23.6,'freeze'],[25,'stalk']], t, .12); } else { A.hurt(0); const p = line([[27.6,1,0,6.4],[30.5,1.2,0,4.6],[32,1.2,0,4.4]], t); A.at(p, Math.PI); A.seq2([[27.6,'stalk']], t); }
    hob.swing(seg(t,11.05,11.9)); if (t < 11 || t > 12 && t < 14) hob.parts.right_arm.rotation.x = -1.5 - .15*Math.sin(t*3);
    // the Eye, out of the frame and into his hand
    const h = hob.g.localToWorld(V3(.28,1.25,.6)); X.E.visible = t >= pull; X.E.position.copy(eye).lerp(h, ss(seg(t,pull+.1,pull+.8))); X.E.rotation.y = hob.g.rotation.y; X.E.iris.material.color.set('#8dffd9').multiplyScalar(1.7); X.gl.position.copy(X.E.position).add(V3(0,.2,0)); X.gl.intensity = 9*.22*seg(t,pull,pull+.6); if (t > 24.4) hob.reach(t < pull ? eye : X.E.position, seg(t,24.4,25), 'left'); if (t > 24.6 && t < pull) { hob.g.position.x += .012*Math.sin(t*50); } hob.crouch(t > 24.2 ? 1 - seg(t,26.4,27) : 0);
    X.el.position.copy(A.g.position).add(V3(0,1.1,-1)); X.el.intensity = 9*(.3 + .35*seg(t,27,28.5));
    corrie.idle = t < 14 ? hd(bett) : hd(hob); if (t < 5) corrie.idle = hd(tuck); bett.idle = t < 3.8 ? hd(tuck) : t < 8.6 ? dn.clone().add(V3(0,1,0)) : hole; tuck.idle = hole; hob.idle = t < 14 ? A.g.position.clone().add(V3(0,.9,0)) : t < 17.6 ? eye : t < 21.8 ? hd(corrie) : t < 24.2 ? hole : t < 27 ? X.E.visible ? X.E.position : eye : A.g.position.clone().add(V3(0,.9,0)); if (t > 20.9 && t < 21.7) hob.reach(corrie.chest(), seg(t,20.9,21.3)*(1-seg(t,21.5,21.7)), 'right'); X.F.upd(t); },
  shots:[
    [0, {eye:[[4.5,2.5,-2.6],[4.3,2.4,-2.4]], at:[[2,1.2,3.4],[2.2,1.2,2.6]], fov:52, ap:.12, foc:at('tuck')}],
    [4.6, {eye:[[2.3,1.75,3.7],[2.35,1.75,3.6]], at:[[3.45,1.5,1.9],[3.45,1.5,1.9]], fov:46, foc:at('corrie')}],
    [8.3, {eye:[[2.6,1.7,1.6],[2.5,1.7,1.7]], at:[[1.3,1.4,4],[1.2,1.3,5]], fov:46, foc:at('hob'), ap:.3}],
    [10.3, {eye:[[4.6,2.2,3.2],[4.3,2.1,3.2]], at:[[1.6,1.3,3.8],[1.2,1.2,4.6]], fov:54, ap:.1, foc:() => V3(1.4,1,4)}],
    [13.6, {eye:[[4.2,1.8,3.4],[4,1.8,3.3]], at:[[1.7,1.3,1.9],[1.7,1.3,1.9]], fov:44, foc:at('hob')}],
    [18.2, {eye:[[2.2,1.65,3.4],[2.25,1.65,3.3]], at:[[3.1,2.3,1.25],[3.1,2.3,1.25]], fov:44, foc:at('corrie')}],
    [20.8, {eye:[[4.9,3,3.1],[4.7,2.8,3]], at:[[2.4,1.7,.9],[2.1,1.3,1.2]], fov:50, ap:.14, foc:at('hob')}],
    [24.3, {eye:[[3.2,1.5,2.3],[3,1.45,2.2]], at:[[1.9,1.05,1.2],[1.8,1.2,1.5]], fov:42, foc:() => V3(1.9,1.1,1.2)}],
    [26.9, {eye:[[3.2,2,.2],[3.3,2.1,-.5]], at:[[1.5,1.2,3.8],[1.4,1.2,4]], fov:52, ap:.2, foc:at('hob'), fo:.25}]],
  cues:[[3.2, X => X.snd('fx/whoosh', .4, 1.3)], [3.8, X => X.snd('fx/fall', .5)], [6.4, X => X.snd('seam_crawler/step', .5)], [9.5, X => X.snd('seam_crawler/windup', .9, .8)], [10.6, X => X.snd('fx/whoosh', .4, 1.2)], [11, X => X.snd('seam_crawler/pounce', 1.1, .85)], [11.32, X => { X.snd('fx/hit', 1.1, .8); X.snd('fx/anvil', .35, .8); X.shake(1.2); X.emit('crit', V3(1.25,1.1,4.6), {n:18, sp:3.6, v:[0,1.4,0], size:.2, life:.5, g:5}); }], [11.6, X => X.snd('seam_crawler/hurt', 1, .85)], [21.5, X => X.snd('fx/whoosh', .5, 1.1)], [22.1, X => X.snd('fx/fall', .6)], [24.3, X => X.snd('seam_crawler/ambient', .8, .8)], [26, X => { X.snd('fx/snap', .7, .8); X.snd('fx/eye_set', .8, .7); X.shake(.8); X.emit('portal', V3(...X.m.eyeAt), {n:20, r:.2, sp:1.2, v:[0,.6,0], size:.13, life:.8}); }], [28.4, X => X.snd('seam_crawler/step', .9)], [29.6, X => X.snd('seam_crawler/step', 1)]]}));

// ---------- home, three of them ----------
scene('n03e', place('satellite', X => { cast(X, [[5,'b_hob'],[7.4,'b_put','corrie'],[11.6,'c_bits','bett'],[16.2,'t_where','bett'],[20.6,'t_back','bett']]); X.F.C.hob.g.visible = false; X.F.C.bett.lantern('lantern', '#ffc27a', .24, 9); X.st.power = .55; X.sh = [0,1,2,3,4,5].map(i => { const m = new TH.Mesh(new TH.BoxGeometry(.09 + .04*(i%3),.05,.08 + .03*(i%2)), new TH.MeshLambertMaterial({color:['#2c9275','#1d6a56','#46bd97'][i%3]})); m.position.set(-.25 + (i%3)*.24, .98, 40.75 + (i%2)*.2); m.rotation.y = i*1.3; X.s.add(m); return m; }); },
  {dur:29, flat:.06, cave:true, tune:{hemi:.15},
  upd(t, X){ const {corrie, hob, bett, tuck} = X.F.C, eye = V3(...X.m.eyeAt), brk = 3.6; hob.g.visible = false; X.st.lit = .92*(1 - ss(seg(t,brk,brk+.45))); X.st.eye.visible = t < brk; X.sh.forEach(m => { m.visible = t > brk; }); X.town.tick(t, X);
    stand(tuck, [2.6,0,38.6], t < 5 ? .1 : -.5, t); stand(bett, [-1.3,0,38.5], .45, t); thrown(corrie, t, .9, [.5,-.4,42.5], [.9,0,38.4], {yaw:t < 3 ? Math.PI : 0, down:1.3, tip:1}); tuck.sit(1 - ss(seg(t,15,15.8))); if (t < 15) tuck.g.position.y = .1;
    const c = V3(.4,.9,41); if (t > 5.7){ bett.go(X.kb = X.kb || walk(X, [[-1.3,0,38.5],[-.2,.9,39.75]], 5.7, 2.6), t, {turn:6, step:'fx/step_hall', yaw:t > 7 && t < 10 ? 2.5 : .15}); } if (t > 9.8){ corrie.go(X.kc = X.kc || walk(X, [[.9,0,38.4],[.85,.9,39.75]], 9.8, 1.7), t, {turn:5, step:'fx/step_hall', yaw:-.1}); corrie.crouch(seg(t,11,11.6)); if (t > 11.2) corrie.reach(V3(.35,1,40.7), seg(t,11.2,11.8)*(1-seg(t,18,19))); }
    corrie.idle = t < 11 ? c : t > 15 ? V3(.4,.7,40.7) : V3(.3,.9,40.7); bett.idle = t > 7 && t < 9.4 ? hd(corrie) : t > 11.4 && t < 16 ? V3(.2,.9,40.8) : c; tuck.idle = t < 15 ? c : hd(bett); if (t > 17.4){ bett.idle = hd(tuck); corrie.mood = 'down'; } if (t > 19.6) tuck.idle = V3(.4,.8,42); X.F.upd(t); },
  shots:[
    [0, {eye:[[4.6,3.4,37.9],[4.3,3.2,37.9]], at:[[.4,1.4,41],[.6,1.1,40]], fov:52, fi:.25, ap:.12, foc:() => V3(.6,1,40.4), under:1}],
    [4.8, {eye:[[.7,1.9,42.2],[.6,1.85,41.9]], at:[[-1,1.6,38.8],[-.4,2.1,39.6]], fov:46, foc:at('bett'), under:1}],
    [7.2, {eye:[[.3,1.75,37.2],[.25,1.8,37.4]], at:[[-.15,2.3,39.7],[-.15,2.3,39.7]], fov:42, foc:at('bett'), under:1}],
    [10.2, {eye:[[-1.3,2.6,41.5],[-1.1,2.4,41.4]], at:[[.6,1.8,39.8],[.6,1.7,39.8]], fov:44, foc:at('corrie'), under:1}],
    [15.4, {eye:[[1.5,1.5,40.9],[1.5,1.5,40.8]], at:[[2.6,1.2,38.6],[2.6,1.2,38.6]], fov:42, foc:at('tuck'), under:1}],
    [17.6, {eye:[[1.1,2.3,42.3],[1,2.3,42.1]], at:[[.2,2,39.7],[.2,2,39.7]], fov:44, foc:at('bett'), under:1}],
    [20, {eye:[[1.6,1.45,40.7],[1.7,1.45,40.5]], at:[[2.6,1.2,38.6],[2.6,1.2,38.6]], fov:40, foc:at('tuck'), under:1}],
    [23, {eye:[[.5,5.4,45.6],[.5,6.2,46.4]], at:[[.5,.8,40.6],[.5,.8,40.6]], fov:50, ap:.06, foc:() => V3(.5,1,40), under:1, fo:1.6}]],
  cues:[[.9, X => X.snd('fx/portal', .5, 1.3)], [1.75, X => X.snd('fx/bodyfall', .9)], [3.6, X => { X.snd('fx/crack', 1); X.snd('fx/snap', .8, 1.3); X.shake(1); X.emit('portal', V3(...X.m.eyeAt), {n:26, r:.2, sp:2, v:[0,1,0], size:.13, life:.8}); }]]}));
}
