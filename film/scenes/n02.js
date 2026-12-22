// The friends, trailer 2: Under the Hill. a the ridge, b the sandwich, c the stair, d the chart, e the lantern, f the frame.
for (const s of ['blocks','overworld','satellite']) document.write(`<script src="../film/sets/${s}.js"><\/script>`);
{
const {scene, TH, V3, ss, seg, cl, lerp, hn, friends, eyeOf, animal, place, walk, line} = window.TR, hd = P => P.eyeP(), at = (n, dy=0) => X => X.F.C[n].eyeP().add(V3(0,dy,0)), stand = (P, p, yaw, t) => P.go([[0,...p.slice(0,3)],[99,...p.slice(0,3)]], t, {yaw}), ALL = ['corrie','hob','bett','tuck'];
const cast = (X, say) => { X.F = friends(X, say); ALL.forEach(n => X.F.add(n)); };
// Hob's hammer across the back
const hammer = X => { const g = new TH.Group(), a = X.blk('stripped_oak_log', 0, -.1, 0, {g}), b = X.blk('iron_block', 0, .3, 0, {g}); a.scale.set(.085,.78,.085); b.scale.set(.46,.22,.22); g.position.set(.05,-.45,-.24); g.rotation.set(0,0,2.5); X.F.C.hob.parts.body.add(g); };
const follow = (A, K, t) => { const p = line(K, t), d = line(K, t+.12).sub(line(K, t-.12)), s = Math.hypot(d.x, d.z)/.24; A.speed = Math.min(1, s*.32); A.at(p.x, p.y, p.z, s > .1 ? Math.atan2(d.x, d.z) : undefined); return s; };
const EYE = (X, s=.66) => { X.E = eyeOf(X); X.E.scale.setScalar(s); X.el = X.lamp(V3(), '#6df5cf', .06, 5); X.el.userData.keep = 1; };

// ---------- the ridge above the camp, late in the day ----------
scene('n02a', place('satellite_out', X => { cast(X, [[5.4,'b_people','corrie'],[9.1,'t_guard','bett'],[11.1,'c_map','tuck'],[15.3,'h_go','corrie'],[17.8,'b_what','hob'],[19.8,'h_door','bett']]); hammer(X); X.H = X.m.hide; X.P = [1,2,3,4].map(i => animal(X, 'pillager', {id:i}));
    X.W = [walk(X, [[-3,-3],[-3.5,-7],[-5,-12],[-3,-15],[1,-16]], 0, 1.3), walk(X, [[6,-6],[4,-4],[-1,-3.6],[-2,-6]], 1, 1.2), walk(X, [[1,-19],[1.5,-13],[4,-12],[5,-9]], 2, 1.2)]; },
  {lit:[0,-9,14], dur:25, flat:.06,
  upd(t, X){ const {corrie, hob, bett, tuck} = X.F.C, G = {corrie:0, bett:1, hob:2, tuck:3}, camp = V3(0,1,-7); X.town.tick(t, X);
    for (const n in G){ const h = X.H[G[n]], P = X.F.C[n]; stand(P, h, Math.atan2(camp.x - h[0], camp.z - h[2]) + (n === 'hob' ? .25 : 0), t); P.crouch(1); P.idle = camp; }
    X.W.forEach((K, i) => follow(X.P[i], K, t)); X.P[3].at(-1.6, 0, -10.6, .8); X.P[3].look = V3(0,1,-9);
    tuck.idle = t > 7.5 && t < 8.9 ? hd(bett) : camp; hob.idle = t > 14.2 && t < 15.3 ? hd(corrie) : t > 23.2 ? hd(bett) : camp; bett.idle = t > 23.4 ? hd(hob) : camp; corrie.idle = t > 23.8 ? hd(hob) : camp; X.F.upd(t); },
  shots:[
    [0, {eye:[[19,16,-35],[14,11,-30]], at:[[0,1.5,-6],[0,1.5,-6]], fov:46, fi:1.2, ap:.08, foc:() => V3(0,1,-8)}],
    [5, {eye:[X => V3(...X.H[1]).add(V3(-2.6,2.2,-2.6)), X => V3(...X.H[1]).add(V3(-2.4,2.1,-2.3))], at:[[-6,1.8,-13],[-6,1.8,-13]], fov:44, foc:at('bett'), ap:.25, ex:.8}],
    [8.8, {eye:[X => V3(...X.H[0]).add(V3(2.6,1.25,1.9)), X => V3(...X.H[0]).add(V3(2.4,1.25,1.8))], at:[X => V3(...X.H[0]).add(V3(-.1,1.2,-1.1)), X => V3(...X.H[0]).add(V3(-.1,1.2,-1.1))], fov:46, foc:at('corrie'), ap:.25}],
    [15, {eye:[X => V3(...X.H[2]).add(V3(.35,1.4,1.75)), X => V3(...X.H[2]).add(V3(.35,1.4,1.65))], at:[X => X.F.C.hob.eyeP(), X => X.F.C.hob.eyeP()], fov:38, foc:at('hob')}],
    [17.5, {eye:[X => V3(...X.H[1]).add(V3(1.3,1.35,1.9)), X => V3(...X.H[1]).add(V3(1.2,1.35,1.8))], at:[X => X.F.C.bett.eyeP(), X => X.F.C.bett.eyeP()], fov:38, foc:at('bett')}],
    [19.5, {eye:[X => V3(...X.H[0]).add(V3(2.9,1.3,1.7)), X => V3(...X.H[0]).add(V3(2.7,1.3,1.6))], at:[X => V3(...X.H[0]).add(V3(-.3,1.2,-1.1)), X => V3(...X.H[0]).add(V3(-.3,1.2,-1.1))], fov:44, foc:at('hob'), ap:.2, fo:.7}]]}));

// ---------- the same place after dark: a sandwich ----------
scene('n02b', place('satellite_out_dusk', X => { cast(X, [[1.6,'b_give','tuck'],[3.7,'t_now','bett'],[4.7,'b_butter','tuck'],[14.2,'t_dinner','bett']]); hammer(X); X.H = X.m.hide; X.P = [1,2,4].map(i => animal(X, 'pillager', {id:i}));
    X.W = [walk(X, [[-2.4,-2.6],[-1,-5],[2.6,-9],[8.4,-14.4]], 9.7, 2.2), walk(X, [[2.4,-3],[4.6,-7],[9.6,-13.4]], 10.3, 2.2), walk(X, [[-4,-10],[1,-13.4],[7.2,-15.6]], 10.6, 2.1)];
    const f = X.m.floor || 0, path = i => [[-11 - i*.4, -17.5 - i*.6],[-8.6,-12 - i*.3],[-7.4,-5.6],[-3.4,-3.4],[-.3,-1.9]]; X.R = {}; ['corrie','bett','tuck','hob'].forEach((n, i) => { X.R[n] = walk(X, path(i), 15.6 + i*.6, 4.2); });
    X.S = new TH.Group(); for (const [y, c] of [[.05,'#d9a860'],[0,'#f4e2a0'],[-.05,'#d9a860']]){ const m = new TH.Mesh(new TH.BoxGeometry(.3,.05,.26), new TH.MeshLambertMaterial({color:c})); m.position.y = y; X.S.add(m); } X.s.add(X.S); X.key.intensity *= 1.6; X.fl = X.lamp(V3(), '#ffb27a', .3, 9); X.moon = X.lamp(V3(), '#9db8f0', .16, 9); },
  {lit:[0,-9,14], dur:24.4, flat:.06, tune:{hemi:.55},
  upd(t, X){ const C = X.F.C, {corrie, hob, bett, tuck} = C, G = {corrie:0, bett:1, hob:2, tuck:3}, camp = V3(0,1,-5); X.town.tick(t, X); const land = V3(9.4,.4,-15.2), from = V3(...X.H[1]).add(V3(.3,1.7,.4)), u = cl((t-7.5)/1.25);
    for (const n in G){ const P = C[n], h = X.H[G[n]]; if (t < 15.5) stand(P, h, Math.atan2(camp.x - h[0], camp.z - h[2]), t); else P.go(X.R[n], t, {turn:7, vol:.6}); P.crouch(t < 15.5 ? (n === 'bett' ? 1 - ss(seg(t,6.7,7.1)) + ss(seg(t,8.3,8.8)) : 1) : .55); P.idle = t < 9.4 ? (n === 'bett' ? land : camp) : t < 15.5 ? V3(4,1,-9) : V3(0,.8,2); }
    // over it goes: out of Tuck's hands, into Bett's, and across the camp into the bushes
    X.S.visible = t > 3.3 && t < 8.72; const th = V3(...X.H[3]).add(V3(.25,.85,.5)), bh = from; if (t < 7.5) X.S.position.copy(th).lerp(bh, ss(seg(t,5.9,6.5))); else { X.S.position.copy(from).lerp(land, u); X.S.position.y += 4.6*u*(1-u); X.S.rotation.set(u*9, u*4, 0); }
    if (t > 3.2 && t < 6.2) tuck.reach(th, seg(t,3.2,3.6) - seg(t,5.9,6.2)); if (t > 5.8 && t < 7.4) bett.reach(bh, seg(t,5.8,6.2)); if (t > 7.1 && t < 7.9) bett.parts.right_arm.rotation.x = lerp(-3, -.6, ss(seg(t,7.35,7.65)));
    if (t > 3 && t < 6.4){ tuck.idle = X.S.position.clone(); bett.idle = hd(tuck); } if (t > 7.5 && t < 8.8) for (const n in C) C[n].idle = X.S.position.clone(); if (t > 13 && t < 14.2) tuck.idle = land;
    X.fl.position.copy(V3(...X.H[1]).add(V3(3.4,2.2,3.2))); X.moon.position.copy(V3(...X.H[3]).add(V3(.4,2.6,2.6)));
    X.W.forEach((K, i) => { const s = follow(X.P[i], K, t); if (s < .1 && t < 10) X.P[i].g.rotation.y = [2.6,-2.8,.4][i]; X.P[i].look = t > 8.9 && t < 12 || t > 13 ? land : null; }); X.F.upd(t); },
  shots:[
    [0, {eye:[X => V3(...X.H[1]).add(V3(1.9,1.3,1.7)), X => V3(...X.H[1]).add(V3(1.8,1.3,1.6))], at:[X => V3(...X.H[1]).add(V3(-.5,1.15,-.8)), X => V3(...X.H[1]).add(V3(-.5,1.15,-.8))], fov:46, fi:.6, foc:at('bett'), ap:.25}],
    [6.6, {eye:[X => V3(...X.H[1]).add(V3(-2.2,2.3,-2.4)), X => V3(...X.H[1]).add(V3(-2.1,2.4,-2.2))], at:[[-5,1.6,-13],[-4,1.6,-13.4]], fov:46, ap:.1, foc:() => V3(-6,1,-15)}],
    [8.95, {eye:[[-3.6,1.5,-6.4],[-3.2,1.5,-6.6]], at:[[0,1.5,-4.4],[2.6,1.4,-8]], fov:48, ap:.15, foc:() => V3(0,1.5,-5)}],
    [13, {eye:[X => V3(...X.H[3]).add(V3(1.3,1.1,1.6)), X => V3(...X.H[3]).add(V3(1.2,1.1,1.5))], at:[X => X.F.C.tuck.eyeP(), X => X.F.C.tuck.eyeP()], fov:38, foc:at('tuck')}],
    [15.5, {eye:[X => V3(...X.H[1]).add(V3(3.5,1.2,3.3)), X => V3(...X.H[1]).add(V3(3.4,1.1,3.2))], at:[X => V3(...X.H[1]).add(V3(.1,.9,.3)), X => V3(...X.H[1]).add(V3(.5,.8,.9))], fov:50, foc:at('bett'), ap:.15}],
    [18.6, {eye:[[1.9,2.2,-6.6],[1.4,1.9,-5.4]], at:[[-.6,1,-1.6],[-.1,.7,0]], fov:46, ap:.12, foc:() => V3(-.4,1,-2), fo:1}]],
  cues:[[7.4, X => X.snd('fx/whoosh', .35, 1.5)], [8.7, X => { X.snd('fx/bodyfall', .3, 1.6); X.emit('poof', V3(9.4,.5,-15.2), {n:5, r:.3, size:.2, life:.5, col:'#8aa070', add:false, op:.4}); }]]}));

// ---------- down the stair, into the dark ----------
scene('n02c', place('satellite', X => { cast(X, [[5.6,'h_back','bett'],[7.3,'b_dark','hob'],[9.4,'h_feet','bett'],[12.8,'t_sleeve','hob'],[14.8,'h_goon','tuck']]); hammer(X); EYE(X); X.lt = X.F.C.bett.lantern('lantern', '#ffc27a', .3, 10); const S = [[0,14,-1]]; for (let z=0;z<=13;z++) S.push([0,14-z,z]);
    const stair = (x, z1) => S.map(p => [x, p[1], p[2]]).concat([[x,0,14.4],[x,0,z1]]); X.K = {corrie:walk(X, stair(-.35, 17.2), -6, 2.8), bett:walk(X, stair(.45, 15.9), -5.6, 2.75), tuck:walk(X, stair(-.5, 14.9), -5.2, 2.7), hob:walk(X, S.slice(0, 15).map(p => [.2, p[1], p[2]]), -5, 2.3)};
    X.G = {corrie:walk(X, [[-.35,0,17.2],[0,0,22],[1.4,0,25]], 14, 1.9), bett:walk(X, [[.45,0,15.9],[.5,0,21],[-.6,0,24.4]], 14.3, 1.9), tuck:walk(X, [[-.5,0,14.9],[-.3,0,20.5],[-.2,0,23]], 14.7, 1.8), hob:walk(X, [[.2,1,13],[.35,0,14],[.45,0,20],[.6,0,22.7]], 14.3, 1.75)}; X.st.fire = .5; },
  {dur:23.2, flat:.06, cave:true, tune:{key:1.1, keyCol:'#9fbcf0', hemi:.1, top:'#0b1c3c', glow:'#6484c4'},
  upd(T, X){ const C = X.F.C, {corrie, hob, bett, tuck} = C, t = T - 2.2; X.town.tick(T, X); for (const n in C) C[n].go(t < X.G[n].start ? X.K[n] : X.G[n], t, {turn:4.5, step:'fx/step_hall', yaw:n !== 'corrie' && t > X.K[n].end - .2 && t < X.G[n].start ? (n === 'hob' ? 0 : Math.PI) : undefined});
    const h = corrie.g.localToWorld(V3(-.2,1.25,.6)); X.E.position.copy(h).add(V3(0,.03*Math.sin(t*2.3),0)); X.E.rotation.y = corrie.g.rotation.y; X.el.position.copy(X.E.position); corrie.reach(h, 1); X.E.iris.material.color.set('#8dffd9').multiplyScalar(1.6);
    corrie.idle = t > 15.5 ? V3(-1,3.5,30) : V3(0,1.4,40); bett.idle = t > 15.6 ? V3(-3,3.6,28) : t > 2.6 ? hd(hob) : V3(0,1,20); tuck.idle = t > 15.6 ? V3(3,4,28) : t > 9 ? hd(hob) : V3(0,1,20); hob.idle = t > 15.8 ? V3(0,4.6,27) : t > 8.9 && t < 10.6 ? hob.g.position.clone().add(V3(0,.1,.6)) : hd(bett); if (t > 13.4 && t < 20){ hob.reach(tuck.g.localToWorld(V3(.34,1.1,0)), seg(t,13.4,14.1)*(1 - seg(t,18.6,19.4))); } X.F.upd(T); },
  shots:[
    [0.0, {eye:[[.9,1.1,17.4],[.8,1.2,17]], at:[[0,5,7],[0,3.4,9]], fov:48, fi:1, foc:at('bett'), ap:.2}],
    [5.3, {eye:[[.55,1.8,15.1],[.5,1.8,14.95]], at:[[.2,2.5,13],[.2,2.5,13]], fov:42, foc:at('hob')}],
    [7.1, {eye:[[.35,1.95,14],[.35,1.93,14.08]], at:[[.45,1.5,15.9],[.45,1.5,15.9]], fov:42, foc:at('bett')}],
    [9.2, {eye:[[.65,1.9,14.8],[.6,1.9,14.6]], at:[[.2,2.45,13],[.2,2.45,13]], fov:42, foc:at('hob')}],
    [12.4, {eye:[[.6,1.55,13.95],[.55,1.55,14]], at:[[-.45,1.2,14.9],[-.45,1.2,14.9]], fov:44, foc:at('tuck')}],
    [14.4, {eye:[[-1.1,1.5,16.4],[-1,1.5,16.2]], at:[[-.1,2,13.3],[-.1,1.8,13.6]], fov:44, foc:at('hob')}],
    [17.6, {eye:[[5.7,3.1,28],[5.1,2.8,27.4]], at:[[-.4,1.6,22],[-.4,1.6,23]], fov:52, ap:.15, foc:at('corrie'), fo:.8}]]}));

// ---------- somebody else's chart ----------
const chart = X => { const cv = document.createElement('canvas'); cv.width = 200; cv.height = 96; const c = cv.getContext('2d'); c.fillStyle = '#c9b88a'; c.fillRect(0,0,200,96); for (let i=0;i<1500;i++){ c.fillStyle = `rgba(90,66,30,${hn(i,1,2)*.16})`; c.fillRect(hn(i,2,3)*200|0, hn(i,3,4)*96|0, 2, 2); } c.strokeStyle = '#6b5430'; c.lineWidth = 3; c.strokeRect(3.5,3.5,193,89);
  // on the left the country they know: hills, the river, the village as a dot. On the right the far islands and what lives there
  c.fillStyle = 'rgba(94,120,62,.55)'; for (let a=0;a<70;a++) for (let b=0;b<78;b++) if (Math.hypot((a-34)/34, (b-39)/38) + hn(a>>2,b>>2,6)*.25 < 1) c.fillRect(8+a, 9+b, 1, 1); c.fillStyle = '#4c6f96'; for (let i=0;i<78;i++){ const x = 30 + Math.sin(i*.09)*12 + Math.sin(i*.23)*3; c.fillRect(x|0, 9+i, 3, 1); } c.fillStyle = '#5a4526'; for (const [x, y] of [[52,22],[58,26],[64,21],[20,66],[26,70]]) for (let k=0;k<5;k++) c.fillRect(x-k, y+k, k*2+1, 1); c.fillStyle = '#7a1f16'; c.fillRect(44,52,4,4); c.fillStyle = '#2a1c10'; c.fillRect(57,34,5,5);
  const isle = (x, y, r) => { c.fillStyle = '#8f8a5a'; for (let a=-r;a<=r;a++) for (let b=-r;b<=r;b++) if (Math.hypot(a,b*1.4) < r - hn(a+x,b+y,3)*1.6) c.fillRect(x+a, y+b, 1, 1); }; const sat = [[108,22],[180,20],[104,66],[186,66],[132,82],[164,84]]; c.strokeStyle = 'rgba(74,46,92,.75)'; c.lineWidth = 1; c.setLineDash([3,2]); for (const [x, y] of [...sat, [60,36]]){ c.beginPath(); c.moveTo(146,48); c.lineTo(x, y); c.stroke(); } c.setLineDash([]); sat.forEach(([x, y]) => isle(x, y, 7)); isle(146,52,18);
  c.fillStyle = '#1d1226'; const D = ['..#.............#..','.###...........###.','#####...#.#...#####','.######.###.######.','..###############..','....###########....','......#######......','.......#####.......','........###........','........##.........','.......##..........','......##...........']; D.forEach((r, y) => [...r].forEach((q, x) => { if (q === '#') c.fillRect(127+x*2, 30+y*2, 2, 2); })); c.fillStyle = '#c86bff'; c.fillRect(143,36,2,2); c.fillRect(147,36,2,2);
  const tx = new TH.CanvasTexture(cv); tx.magFilter = TH.NearestFilter; const m = new TH.Mesh(new TH.PlaneGeometry(5.4,2.6), new TH.MeshLambertMaterial({map:tx})); m.position.set(17,2.75,21.53); X.s.add(m); const eyes = X.eyes = [144,148].map(x => { const e = new TH.Mesh(new TH.PlaneGeometry(.055,.055), new TH.MeshBasicMaterial({color:'#c86bff'})); e.position.set(17 + (x/200-.5)*5.4, 2.75 + (.5-37/96)*2.6, 21.55); X.s.add(e); return e; }); X.on = (x, y) => V3(17 + (x/200-.5)*5.4, 2.75 + (.5-y/96)*2.6, 21.56); };
scene('n02d', place('satellite', X => { cast(X, [[2.8,'c_draw'],[5.8,'b_where','corrie'],[7.7,'c_river'],[12.2,'c_island'],[17.3,'t_dragon'],[19.4,'b_damp','tuck'],[21.4,'t_eyes','bett']]); hammer(X); chart(X); X.lt = X.F.C.bett.lantern('lantern', '#ffc27a', .3, 10); X.K = {corrie:walk(X, [[12.5,0,28],[15.4,0,25.6],[15.2,0,22.9]], -2.6, 2), bett:walk(X, [[11.8,0,27.8],[14.4,0,26],[14.2,0,24.5]], -1.8, 2), tuck:walk(X, [[11,0,28.2],[16,0,27],[18.9,0,24.2]], -2.2, 2), hob:walk(X, [[10.4,0,28],[15,0,27],[17,0,25.5]], -1.4, 1.9)}; X.dust = X.lamp(V3(17,3.4,24.4), '#ffd9a0', .1, 7); },
  {lit:[17,26,9], dur:24.5, flat:.06, cave:true,
  upd(t, X){ const C = X.F.C, {corrie, hob, bett, tuck} = C, ch = X.on(100, 48); X.town.tick(t, X); for (const n in C) C[n].go(X.K[n], t, {turn:5, step:'fx/step_hall', yaw:t > X.K[n].end - .3 ? Math.PI : undefined});
    // she finds the river with a finger, then the village, then follows the dashes across to where there is nothing she knows
    const f = V3(15.2,2.1,22.6).copy(X.on(32,40)).lerp(X.on(46,54), ss(seg(t,9.8,10.4))).lerp(X.on(96,50), ss(seg(t,12.4,14.6))), k = ss(seg(t,7.5,8)) - ss(seg(t,16.6,17.4)); if (k > 0) corrie.reach(f, k);
    for (const n in C) C[n].idle = k > .3 ? f : ch; tuck.idle = t > 11.5 ? X.on(146, 40) : tuck.idle; if (t > 18.6 && t < 19.4) bett.idle = X.on(146,40); if (t > 20.9 && t < 21.4) tuck.idle = X.on(146,36); if (t > 23.1){ corrie.idle = hob.idle = bett.idle = X.on(146,36); } X.eyes.forEach(e => e.material.color.set('#c86bff').multiplyScalar(.7 + 2.6*ss(seg(t,20.4,22.4)))); X.F.upd(t); },
  shots:[
    [0, {eye:[[20.2,3.3,29.4],[19.6,3,28.6]], at:[[16.6,2,23],[16.6,2.1,22.6]], fov:50, fi:.6, ap:.15, foc:at('corrie')}],
    [5.5, {eye:[[13.3,1.9,22.3],[13.35,1.9,22.4]], at:[[14.5,1.55,24.6],[14.5,1.55,24.6]], fov:46, under:1, foc:at('bett')}],
    [7.4, {eye:[[17.3,1.9,24.2],[16.9,2,24]], at:[[15.2,2.4,21.6],[15.35,2.45,21.6]], fov:42, under:1, foc:X => X.on(40,46)}],
    [12, {eye:[[16.6,2,24.3],[17.6,2.2,24.3]], at:[[16.1,2.35,21.6],[17.6,2.7,21.6]], fov:42, under:1, foc:X => X.on(110,46)}],
    [17, {eye:[[17.6,1.7,22.4],[17.7,1.7,22.4]], at:[[18.9,1.35,24.2],[18.9,1.35,24.2]], fov:40, under:1, foc:at('tuck')}],
    [19.1, {eye:[[15.2,1.9,22.4],[15.1,1.9,22.5]], at:[[14.2,1.55,24.5],[14.2,1.55,24.5]], fov:38, under:1, foc:at('bett')}],
    [21.2, {eye:[[18.4,2.7,23.6],[18.3,2.85,22.6]], at:[[18.25,3,21.5],[18.25,3.02,21.5]], fov:42, under:1, fo:.7, foc:X => X.on(146,40)}]]}));

// ---------- the storeroom: a lantern Hob knows ----------
scene('n02e', place('satellite', X => { cast(X, [[4,'h_made','bett'],[6.2,'b_tell','hob'],[8.2,'h_handle'],[11.8,'b_here','hob'],[15.6,'h_wren']]); hammer(X); X.lt = X.F.C.bett.lantern('lantern', '#ffc27a', .28, 9);
    // his mother's work: a plain lantern under a handle meant for a bigger hand
    const L = X.L = new TH.Group(); X.blk('lantern', 0, .5, 0, {g:L}); const mt = new TH.MeshLambertMaterial({color:'#4a4a52', roughness:.6}); for (const [w, h, x, y] of [[.035,.4,-.17,.72],[.035,.4,.17,.72],[.375,.035,0,.92]]){ const m = new TH.Mesh(new TH.BoxGeometry(w, h, .035), mt); m.position.set(x, y, 0); L.add(m); } X.s.add(L); X.ll = X.lamp(V3(), '#ffb868', 0, 6); X.K = walk(X, [[.8,0,32.6],[-.4,0,33.6],[-1.75,0,34.4]], -1.6, 1.7); },
  {lit:[0,34,6], dur:21, flat:.06, cave:true,
  upd(t, X){ const {corrie, hob, bett, tuck} = X.F.C, box = V3(-2.85,1,34.1); X.town.tick(t, X); hob.go(X.K, t, {turn:5, step:'fx/step_hall', yaw:t > X.K.end - .3 ? -Math.PI/2 : undefined}); stand(bett, [-.55,0,35.5], -1.95, t); stand(corrie, [2.4,0,33.6], -.6, t); stand(tuck, [1.3,0,32.8], .5, t);
    const up = ss(seg(t,2.2,3.4)), hold = hob.g.localToWorld(V3(-.16,.5,.62)); X.L.position.copy(box).lerp(hold, up); X.L.rotation.set(0, lerp(.4, hob.g.rotation.y + Math.sin(t*.5)*.25*up, up), .05*Math.sin(t*1.7)*up); if (t > 1.5) hob.reach(X.L.position.clone().add(V3(0,.92,0)), seg(t,1.5,2.2)); if (t > 8.9 && t < 11) hob.reach(X.L.position.clone().add(V3(0,.92,.13)), seg(t,8.9,9.3)*(1-seg(t,10.6,11)), 'left');
    X.ll.position.copy(hob.g.localToWorld(V3(-.7,1.3,1.5))); X.ll.intensity = .5*seg(t,1.5,3); hob.idle = hob.g.localToWorld(V3(0,.75,1.5)); bett.idle = t > 13.4 && t < 17 ? hd(hob) : t > 5 && t < 6 ? X.L.position.clone() : t > 9.5 ? X.L.position.clone().add(V3(0,.5,0)) : hd(hob); corrie.idle = V3(3,1.4,37); tuck.idle = V3(3,1.2,33); if (t > 16.4){ corrie.idle = tuck.idle = hd(hob); } X.F.upd(t); },
  shots:[
    [0, {eye:[[2.4,2,36.2],[1.8,1.9,36]], at:[[-1.8,1.2,34.1],[-2,1.2,34.1]], fov:46, fi:.6, foc:at('hob'), ap:.2, under:1}],
    [3.6, {eye:[[-3.7,1.75,34.9],[-3.6,1.75,34.9]], at:[[-1.8,1.35,34.4],[-1.8,1.35,34.4]], fov:44, foc:at('hob'), under:1}],
    [6, {eye:[[-2,1.75,36.1],[-1.95,1.75,36.05]], at:[[-.55,1.55,35.5],[-.55,1.55,35.5]], fov:40, foc:at('bett'), under:1}],
    [8, {eye:[[-3.7,1.5,34.85],[-3.6,1.5,34.8]], at:[X => X.L.position.clone().add(V3(0,.6,0)), X => X.L.position.clone().add(V3(0,.7,0))], fov:38, foc:X => X.L.position.clone().add(V3(0,.5,0)), under:1}],
    [11.5, {eye:[[-3.7,1.75,34.6],[-3.6,1.7,34.6]], at:[[-1.2,1.35,34.9],[-1.3,1.35,34.8]], fov:44, foc:at('bett'), under:1}],
    [14.6, {eye:[[-3.2,1.6,34.6],[-2.95,1.6,34.55]], at:[[-1.8,1.5,34.45],[-1.8,1.5,34.45]], fov:40, foc:at('hob'), under:1, fo:1.2}]]}));

// ---------- the frame ----------
scene('n02f', place('satellite', X => { cast(X, [[4,'c_missing'],[6.6,'h_leave','corrie'],[8.4,'c_fits','hob'],[17.6,'t_sky','bett'],[20.4,'b_home','corrie'],[25,'c_never2','bett'],[32.9,'b_know','corrie'],[34.9,'c_since','bett'],[36.7,'b_sea','corrie'],[41.6,'h_corrie','corrie'],[43,'c_look','bett'],[45.6,'b_shout']]); hammer(X); EYE(X); X.lt = X.F.C.bett.lantern('lantern', '#ffc27a', .24, 9); X.st.power = .55;
    X.K = walk(X, [[.5,0,36.4],[.4,0,38.2]], -1, 1.6); X.K2 = walk(X, [[.4,0,38.2],[.05,.95,39.75]], 9.2, 1.3); X.K3 = walk(X, [[.05,.95,39.75],[-.05,.95,39.6]], 24, .5); },
  {dur:50, flat:.06, cave:true, tune:{hemi:.17},
  upd(t, X){ const {corrie, hob, bett, tuck} = X.F.C, eye = V3(...X.m.eyeAt), c = V3(.5,1,42.9); const lit = seg(t,14.6,16.4); X.st.lit = lit; X.st.eye.visible = t >= 13.9; X.town.tick(t, X);
    if (t < 43.4) corrie.go(t < 9 ? X.K : t < 24 ? X.K2 : X.K3, t, {turn:4, step:'fx/step_hall', yaw:t < X.K.end - .2 || t > 9 && t < X.K2.end - .2 ? undefined : t > 24.2 && t < 40.4 ? -2.45 : 0});
    else { const a = seg(t,43.4,44.4), b = Math.max(0, t - 44.9); corrie.go([[43.4,-.05,.95,39.6],[43.9,.1,1.45,40.6],[44.5,.4,1.95,41.5],[44.9,.5,1.95,41.9],[45.25,.5,1.9,42.4],[45.7,.5,-1.2,42.6],[60,.5,-20,42.6]], t, {yaw:0, quiet:true}); if (b > .45) corrie.g.visible = false; }
    stand(hob, [2.3,0,38.8], -.25, t); stand(bett, [-1.75,0,38.5], .3, t); const pk = ss(seg(t,16.6,17.4)) - ss(seg(t,20.6,21.6)); tuck.go([[0,3.1,0,37.7],[15.6,3.1,0,37.7],[16.9,1.3,0,38.95],[99,1.3,0,38.95]], t, {turn:5, step:'fx/step_hall', yaw:t > 16.8 || t < 15.6 ? -.1 : undefined}); if (t > 45.7){ const r = X.r = X.r || {b:walk(X, [[-1.75,0,38.5],[-.3,.9,39.7]], 45.75, 3.4)}; bett.go(r.b, t, {turn:8, step:'fx/step_hall', yaw:.25}); }
    // the Eye tugs all the way across the room, and goes home
    const h = corrie.g.localToWorld(V3(-.2,1.25,.62)), set = ss(seg(t,12.6,13.9)); X.E.visible = t < 13.9; X.E.position.copy(h).add(V3(0,.03*Math.sin(t*2.6),.05*Math.max(0,Math.sin(t*4)))).lerp(eye.clone().add(V3(0,.25*(1-seg(t,13.5,13.9)),0)), set); X.E.rotation.set(-Math.PI/2*set, Math.PI*(1-set), 0); X.el.position.copy(X.E.position); X.el.visible = X.E.visible; X.E.iris.material.color.set('#8dffd9').multiplyScalar(1.6 + set*2); if (t < 14.4) corrie.reach(X.E.position, 1 - seg(t,14,14.4)); if (set > 0 && t < 14.6) corrie.g.rotation.x = .18*ss(seg(t,12.6,13.6))*(1-seg(t,14,14.6));
    for (const P of [corrie, hob, bett, tuck]) P.idle = c; corrie.idle = t < 13 ? eye : t > 24.4 && t < 39.8 ? hd(bett) : c; if (t > 25 && t < 32 && !(t > 25.2 && t < 27.4)) corrie.eyesOn = V3(-1.2,.6,38.2); else corrie.eyesOn = null; corrie.mood = t > 27.4 && t < 32.4 ? 'down' : null; hob.idle = t > 5.4 && t < 13 ? hd(corrie) : t > 24.6 && t < 44 ? hd(corrie) : c; bett.idle = t > 19.6 && t < 45 ? hd(corrie) : c; tuck.idle = t > 26 && t < 40 ? hd(corrie) : c; if (t > 39.2 && t < 40.2) corrie.eyesOn = V3(-1.75,1.5,38.5); if (t > 45){ for (const P of [hob, bett, tuck]) P.idle = c.clone().add(V3(0,-1,0)); } X.F.upd(t); },
  shots:[
    [0, {eye:[[3.6,3.6,47.2],[2.8,3.1,46.6]], at:[[.2,1.4,39.6],[.2,1.4,39.4]], fov:50, fi:.8, ap:.12, foc:at('corrie')}],
    [3.7, {eye:[[1.5,2.1,41.4],[1.3,2.05,41.1]], at:[[.4,1.5,38.2],[.4,1.5,38.2]], fov:42, foc:at('corrie'), under:1}],
    [6.3, {eye:[[.9,1.9,40.4],[1,1.9,40.3]], at:[[2.3,1.55,38.8],[2.3,1.55,38.8]], fov:42, foc:at('hob'), under:1}],
    [8.1, {eye:[[2.4,2.6,41.2],[2,2.7,41.4]], at:[[.1,1.7,38.8],[0,2.1,39.6]], fov:44, foc:at('corrie'), under:1}],
    [12.3, {eye:[[1.7,1.95,42],[1.5,1.9,41.9]], at:[X => V3(...X.m.eyeAt).add(V3(0,.3,0)), X => V3(...X.m.eyeAt)], fov:42, foc:X => X.E.visible ? X.E.position : V3(...X.m.eyeAt), under:1}],
    [14.4, {eye:[[-3.4,4,46.6],[-2.2,3.2,46.2]], at:[[.4,1.2,40.6],[.4,1.4,40]], fov:52, ap:.12, foc:() => V3(.4,1.3,40), under:1}],
    [17.3, {eye:[[1.5,1.6,41.2],[1.5,1.55,41]], at:[[1.3,1.25,39],[1.3,1.25,39]], fov:42, foc:at('tuck'), under:1}],
    [20, {eye:[[-.7,1.8,40.5],[-.75,1.8,40.4]], at:[[-1.75,1.55,38.5],[-1.75,1.55,38.5]], fov:40, foc:at('bett'), under:1}],
    [23.6, {eye:[[-1.9,1.9,37.6],[-1.75,1.95,37.75]], at:[[0,2.35,39.65],[0,2.35,39.65]], fov:42, foc:at('corrie'), under:1, ap:.3}],
    [32.5, {eye:[[-.65,2.1,40],[-.7,2.05,39.95]], at:[[-1.75,1.55,38.5],[-1.75,1.55,38.5]], fov:38, foc:at('bett'), under:1}],
    [34.6, {eye:[[-1.6,2.1,38.1],[-1.55,2.1,38.15]], at:[[0,2.4,39.65],[0,2.4,39.65]], fov:36, foc:at('corrie'), under:1}],
    [36.4, {eye:[[-.6,2,39.9],[-.65,2,39.85]], at:[[-1.75,1.55,38.5],[-1.75,1.55,38.5]], fov:36, foc:at('bett'), under:1}],
    [39.2, {eye:[[1.4,2.7,41.9],[1.3,2.7,41.7]], at:[[0,2.35,39.6],[0,2.35,39.6]], fov:42, foc:at('corrie'), under:1}],
    [43.2, {eye:[[4.2,3.6,37.6],[3.9,3.5,37.5]], at:[[.1,1.5,41],[.1,1.2,41.4]], fov:50, foc:at('corrie'), ap:.12, under:1}],
    [45.75, {eye:[[.5,6.8,41.4],[.5,8.2,41.8]], at:[[.2,.8,41.2],[.2,.8,41.4]], fov:50, ap:.06, under:1, fo:1.6}]],
  cues:[[13.9, X => { X.snd('fx/eye_set', 1); X.emit('portal', V3(...X.m.eyeAt), {n:16, r:.15, sp:.7, v:[0,.5,0], size:.12, life:.7}); }], [14.5, X => X.snd('fx/portal', 1)], [15.2, X => { X.shake(.5); X.emit('reverse_portal', V3(.5,1.2,42.5), {n:50, r:.9, flat:true, v:[0,3.4,0], sp:1.4, size:.11, life:1.5, col:'#8ff4ee'}); }], [45.3, X => { X.snd('fx/fall', .9); X.emit('reverse_portal', V3(.5,1.1,42.5), {n:40, r:.6, sp:1.6, v:[0,2.2,0], size:.14, life:1.1, col:'#8ff4ee'}); }]]}));
}
