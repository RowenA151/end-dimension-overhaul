// The First's wells and the gates between islands, filmed at a real well and a real grove (places.js).
{
const {film, place, TH, V3, ss, seg, cl, lerp, hn} = window.TR, T = window.TR, {glide, walk, reach, swap, chest, thing, keep, mood, carry, cottage} = window.KIT, {air, banks} = window.TRSETS;
const WELL = {...window.TRSETS.AIR, biome:'first_margin', haze:'#2f6f86', hazeK:.7, top:'#0a1c30', fog:[28,95], shadow:20, amb:.36, ambCol:'#c4dcff', key:.38, keyCol:'#ffe6cf', keyAt:[14,20,10], rim:.7, rimCol:'#8fc4ff', cave:true, dig:true, motes:4, moteN:12, moteCol:'#9fe8dc', expo:1.2};
const GROVE = {...window.TRSETS.AIR, biome:'chorus_grove', haze:'#3f6e86', hazeK:.7, top:'#0c2036', fog:[36,120], shadow:22, amb:.42, ambCol:'#dfe4ff', key:.42, keyCol:'#fff0e2', keyAt:[16,24,14], rim:.65, rimCol:'#a9c8ff', cave:true, dig:true, motes:4, moteN:10, expo:1.18};
const yaw = (a, b) => Math.atan2(b.x - a.x, b.z - a.z);
// the well's own water: nine blocks that can sink out of sight, and the light over them. level 1 full .. 0 empty
const well = (X, dx=0, dz=0) => { const g = new TH.Group(); X.s.add(g); for (let a=-1;a<=1;a++) for (let b=-1;b<=1;b++) if (a || b) window.TR.blk(g, 'void_well', dx+a, -.5, dz+b); const l = X.lamp(V3(dx,.9,dz), '#86cfff', .3, 9), up = X.shaft(V3(dx,-.4,dz), V3(dx,8,dz), 2.4, '#8ff0e6', 0);
  return (level, glow=0, k='w') => { g.position.y = -.12 - (1 - level)*.92; g.visible = level > .02; l.intensity = (.12 + .25*level) + glow*.7; up.set(V3(dx,-.4,dz), V3(dx,5+6*glow,dz), .3*glow); if (level > .3) X.pour(k, 5 + 30*glow, n => X.emit('end_rod', V3(dx,-.2,dz), {n, r:1.2, flat:true, v:[0,.6+1.8*glow,0], sp:.12, size:.11, life:1.7, col:'#a8fff2'})); }; };
// the well as it is generated, without its water (that moves) and without the three stones that stand in the camera's way
const dry = (x, y, z, b) => b !== 'void_well' && !(y > 0 && y < 5 && (x > 1 && x < 6 && z > 3 && z < 8 || x > -5 && x < -1 && z > 2 && z < 6));
const toss = (m, a, b, u, h=1.3) => { m.visible = u > 0 && u < 1; m.position.copy(a).lerp(b, u); m.position.y += Math.sin(u*Math.PI)*h; m.rotation.y = u*9; };

// ---------- an evening at a well ----------
const ROLES = ['wellkeeper','gatherer','elder','mourner'];
film('fi-well', ['well'], {...WELL, title:'At the well', dur:41, still:9.4,
  set(X){ place(X, 'well', {keep:dry}); air(X, {top:'#0a1c30', haze:'#2f6f86', y:-40, near:70, far:220}); X.w = well(X); X.F = ROLES.map(r => X.mob('the-first@' + r)); X.P = X.player('sunny'); X.sc = X.P.hold('dragon-scale', .04); X.hn = X.P.hold('nw-horn', .045); X.fr = X.P.hold('chorus', .04); X.g1 = thing(X, 'dragon-scale', .04); X.g2 = thing(X, 'nw-trinket', .04); X.jb = X.blk('jukebox', 4, .5, 2); X.jb.visible = false; X.disc = thing(X, 'music-disc', .035); X.ask = thing(X, 'chorus', .03); X.jl = X.lamp(V3(4,1.6,2), '#ffd9a0', 0, 6); },
  upd(t, X){ const P = X.P, H = V3(0,.2,0), [w, g, e, m] = X.F, p0 = P.g.position, giveT = 31;
    const K = [[0,9,0,8.6],[4.4,2.6,0,3.6],[13.6,2.6,0,3.6],[15,3.4,0,5.4],[22,3.4,0,5.4],[23.2,4,0,3.3],[27.8,4,0,3.3],[30,-.4,0,3.7],[41,-.4,0,3.7]];
    const wp = V3(-2.5,0,1.2), jb = V3(4,1,2); X.focus = walk(P, K, t, X, {look:t < 14 ? V3(0,.6,0) : t < 22.4 ? V3(-.5,2.4,-1) : t < 28 ? jb : wp.clone().add(V3(0,2.4,0)), face:t > 4.2 && t < 13.6 ? H : t > 15 && t < 22 ? H : t > 23.2 && t < 27.8 ? jb : t > 30 ? wp : null});
    X.jb.visible = t > 22.2; const horn = seg(t,15.6,16.2)*(1 - seg(t,18.6,19.2)), song = t > 24.4 && t < 29.4, hp = P.g.position.clone(), stand = t > 16.4 && t < 20.6;
    const st = (a, b, c, d, z) => [[0,a],[7.2,'consider',1,1],[10.2,b],[16.3,'listen',1,1],[20.6,c],[24.8,'listen',1,1.2],[27,d,1,1.2],[30.4,c],[36,'bow',1],[38.6,z || c]];
    const look = stand ? hp : t > 24.6 && t < 30 ? jb : t > 30.4 ? hp : H;
    const at = (A, x, z, s) => { const to = look, y = yaw(V3(x,0,z), to), k = A.k0 = A.k0 || {y}; const d = Math.atan2(Math.sin(y-k.y), Math.cos(y-k.y)); k.y += X.dt > 0 ? d*(1 - Math.exp(-X.dt*4)) : d; A.at(V3(x,0,z), k.y); A.seq2(s, t, .45); };
    at(w, wp.x, wp.z, [[0,'idle_wellkeeper_vessel',1,1],[7.2,'consider'],[9.4,'offering'],[13,'idle_wellkeeper_watch'],[16.3,'listen',1,1],[20.6,'idle_wellkeeper_vessel'],[24.8,'listen',1,1],[30.2,'offering',.9],[33.4,'nod'],[36,'bow'],[38.6,'idle_wellkeeper_vessel']]);
    at(g, 3.6, -1.9, st('idle_gatherer_basket','idle_shift','idle_gatherer_forage','idle_sway')); at(e, .4, -3.4, st('idle_elder_rest','idle_hands','idle_elder_rest','idle_sway')); at(m, -3.4, -2.4, st('idle_mourner_vigil','idle_glance','idle_mourner_vigil','idle_sway'));
    const a = V3(2.2,1.5,3), u = seg(t, 5.9, 7.1), gl = seg(t,7.1,7.5)*(1 - seg(t,10.4,12)); X.sc.visible = t > .2 && t < 5.9; reach(P, seg(t,5.2,5.6) - seg(t,6,6.5), 2.2); toss(X.g1, a, V3(0,-.4,.2), u); X.w(1, Math.max(gl, .5*seg(t,36,36.6)*(1-seg(t,39,40.5))));
    const v = seg(t, 9.6, 11.6); X.g2.visible = t > 9.6 && t < 13; X.g2.position.set(lerp(0,2.25,v), lerp(-.2,1.25,v) + Math.sin(v*Math.PI)*1.5, lerp(0,3.05,v)); X.g2.rotation.y = t*2; reach(P, seg(t,10.9,11.5) - seg(t,12.9,13.5), 1.2); if (X.g2.visible) X.pour('tr', 24, n => X.emit('end_rod', X.g2.position, {n, r:.1, sp:.25, size:.1, life:.7, col:'#a8fff2'}));
    X.hn.visible = t > 14.6 && t < 19.6; if (horn > 0){ const r = P.parts.right_arm.rotation; r.x = lerp(r.x, -1.75, horn); r.y = lerp(r.y, -.45, horn); }
    reach(P, seg(t,23.5,24) - seg(t,24.5,25), 1); X.disc.visible = t > 23.8 && t < 24.5; X.disc.position.set(4, lerp(1.7,1.05,seg(t,23.9,24.4)), 2.1); X.jl.intensity = song ? .3 + .12*Math.sin(t*6) : 0; if (song) X.pour('nt', 2.4, n => X.emit('note', V3(4,1.7,2), {n, r:.25, v:[0,.7,0], sp:.2, size:.3, life:1.1, add:false, col:['#7fe8d8','#b48cff','#e6a8f0'][t*3%3|0]}));
    const gv = seg(t, giveT, giveT + 1.1); X.ask.visible = t > 29.6 && t < 32.1; X.fr.visible = t > 29.8 && t < giveT; reach(P, seg(t,30.4,30.9) - seg(t,31.2,31.8), 1.2); X.ask.position.copy(V3(-.6,1.25,3.2)).lerp(V3(-2.2,1.6,1.6), gv); X.ask.visible = t > 28.4 && t < 34; if (t < giveT) X.ask.position.set(-2, 1.75 + Math.sin(t*2)*.05, 1.9); X.ask.rotation.y = t*2; },
  shots:[[0,{on:() => V3(.4,1.2,.6), at:(X, t, u) => V3(lerp(13,11,u), lerp(5.4,4,u), lerp(17,14.4,u)), fov:50}],
    [4.6,{on:() => V3(-.3,.9,-.2), at:(X, t, u) => V3(lerp(5.6,5,u), lerp(3,2.6,u), lerp(6,5.6,u)), fov:54}],
    [9.3,{on:() => V3(.3,1.4,.6), at:(X, t, u) => V3(lerp(-5.4,-4.9,u), lerp(2.6,2.2,u), lerp(5,5.4,u)), fov:54}],
    [14,{on:X => V3(1.2,1.5,2), at:(X, t, u) => V3(lerp(8,7.2,u), lerp(2.6,2.2,u), lerp(8.4,8,u)), fov:52}],
    [17,{on:() => V3(-.4,2,-1.6), at:(X, t, u) => V3(lerp(2.6,2.2,u), lerp(1.9,2.1,u), lerp(5.2,4.6,u)), fov:58}],
    [22.2,{on:() => V3(2.4,1.3,.4), at:(X, t, u) => V3(lerp(8.6,9.2,u), lerp(3.2,3.6,u), lerp(6.6,5.8,u)), fov:50}],
    [28.4,{on:() => V3(-1.6,1.4,2.2), at:(X, t, u) => V3(lerp(1.6,1.2,u), lerp(2.1,2,u), lerp(7.6,7,u)), fov:50}],
    [34.6,{on:() => V3(-.2,1.4,.2), at:(X, t, u) => V3(lerp(7,9.6,u), lerp(2.8,4.6,u), lerp(9,12.4,u)), fov:50}]],
  cues:[[5.9,X => X.snd('player/swing')],[7.1,X => { X.snd('well/swallow'); X.flash(V3(0,.6,0), '#8ff0e6', 1.6, .7); }],[9.6,X => { X.snd('well/answer'); X.emit('end_rod', V3(0,.2,0), {n:30, r:.8, flat:true, v:[0,2.4,0], sp:.4, size:.14, life:1.2, col:'#a8fff2'}); }],[16,X => X.snd('goat_horn/void_echo', .9, 1.5)],[16.7,X => X.snd('goat_horn/void_echo', .5, 1.2)],[17.4,X => X.snd('goat_horn/void_echo', .3, 1)],[24.4,X => X.snd('threshold_frame/light', .3)],[25,X => X.snd('lattice/rush', .25, .8)],[32.1,X => { X.snd('the_first/answer', .8); X.emit('end_rod', V3(-2.4,2,1.4), {n:18, r:.4, sp:.8, size:.12, life:.9, col:'#a8fff2'}); }],[36,X => X.snd('the_first/ambient', .7)]],
  caps:[[.6,'Nobody trades out here. But they answer.'],[4.8,'Throw something precious into the well while they are near.'],[9.5,'Most times something comes back.'],[14.6,'A goat horn stops them all where they stand.'],[22.6,'And they are fond of music. Their own song, above all.'],[28.6,'Once a day the Wellkeeper asks for something small.'],[34.8,'Give over a few days, and they will know you.']]});

// ---------- a bottle too many ----------
film('fi-drain', ['well'], {...WELL, title:'Draining a well', dur:36, still:4,
  set(X){ place(X, 'well', {keep:dry}); air(X, {top:'#0a1c30', haze:'#2f6f86', y:-40, near:70, far:220}); X.w = well(X); X.F = ROLES.map(r => X.mob('the-first@' + r)); X.P = X.player('efe'); X.e = X.P.hold('glass-bottle', .04); X.f = X.P.hold('first-liquid', .04); },
  upd(t, X){ const P = X.P, H = V3(0,.2,0), [w, g, e, m] = X.F, cloud = t > 24.6; let p;
    const lv = 1 - seg(t,2.6,3.6) + seg(t,7.4,11) - seg(t,14.2,15); X.w(cloud ? 1 : lv, cloud ? .12 : 0);
    if (!cloud) p = walk(P, [[0,3.6,0,5.4],[1.6,1.6,0,2.5],[4.6,1.6,0,2.5],[6.4,4.6,0,6],[11,4.6,0,6],[12.8,1.6,0,2.5],[16,1.6,0,2.5],[24.6,1.7,0,2.9]], t, X, {look:t > 16 ? V3(-1,2.6,-1) : H, face:H});
    else p = walk(P, [[24.6,5.2,0,2.6],[36,3.6,0,4.4]], t, X, {look:V3(1,1.4,1), face:H, pace:.6}); X.focus = p;
    const dip = seg(t,2,2.6) - seg(t,3.6,4.2) + seg(t,13.4,14) - seg(t,15,15.6); P.sneak = dip > .5 ? 1 : 0; if (dip > 0) reach(P, dip, .9); if (cloud){ const r = P.parts.right_arm.rotation; r.x = -1.5 + Math.sin(t*3.2)*.3; r.z = Math.cos(t*3.2)*.35; }
    const full = t > 3.2 && t < 5.8 || t > 14.7 && t < 18 || t > 32.6; X.f.visible = full; X.e.visible = !full && (t < 3.2 || t > 11.4 && t < 15 || cloud);
    const cross = seg(t,15.4,17.6), at = (A, x, z, x2, z2, s) => { const c = cloud ? 0 : cross, q = V3(lerp(x,x2,c), 0, lerp(z,z2,c)); A.at(q, yaw(q, cloud ? H : p)); A.g.visible = true; A.seq2(c > 0 && c < 1 ? [[t,'stretch_walk',1e-9,c*1.4]] : s, t, .4); };
    const S = i => [[0,i],[2.8,'consider'],[5.6,'idle_glance'],[8,i],[14.4,'consider'],[17.7,'listen'],[24.6,i]]; at(w, -2.6, 1.2, -2.2, 1.6, S('idle_wellkeeper_watch')); at(g, 3.6, -2, 3.4, -.6, S('idle_gatherer_forage')); at(m, -3.4, -2.4, -2.6, -1.4, S('idle_mourner_vigil'));
    at(e, .4, -3.6, .2, -2.6, [...S('idle_elder_rest').slice(0,-1),[19.6,'phase_out']]); if (t > 22.2) e.g.visible = false; if (t > 19.8 && t < 22.4) X.pour('go', 34, n => X.emit('reverse_portal', V3(.2,1.8,-2.6), {n, r:.7, v:[0,.6,0], sp:.6, size:.18, life:1.2, col:'#a8fff2'}));
    if (cloud || t < 2) X.pour('cl', 44, n => { for (let i=0;i<n;i++){ const a = Math.random()*6.28, r = 3.4 + Math.random()*1.8; X.emit('poof', V3(Math.cos(a)*r, .7 + Math.random()*1.2, Math.sin(a)*r), {n:1, r:.2, v:[-Math.sin(a)*.35,.05,Math.cos(a)*.35], sp:.1, size:1, life:2.6, add:true, op:.24, grow:.5, col:'#8ff0e6'}); } }); if (cloud && t < 32.6) X.pour('in', 14, n => X.emit('end_rod', X.f.visible ? p : X.e.getWorldPosition ? X.e.getWorldPosition(V3(0,0,0)) : p, {n, r:.5, v:[0,.1,0], sp:.3, size:.1, life:.6, col:'#a8fff2'})); },
  shots:[[0,{on:() => V3(.4,.5,.6), at:(X, t, u) => V3(lerp(-3.4,-2.6,u), lerp(3,2.4,u), lerp(5.8,5,u)), fov:54}],
    [5,{on:() => V3(0,.4,0), at:(X, t, u) => V3(lerp(5,6,u), lerp(6.4,7,u), lerp(5.4,4.4,u)), fov:46}],
    [11.8,{on:() => V3(.6,.7,.6), at:(X, t, u) => V3(lerp(4.6,4,u), lerp(2.2,2,u), lerp(5.6,5.2,u)), fov:54}],
    [16,{on:() => V3(0,1.9,-1.2), at:(X, t, u) => V3(lerp(1,.8,u), lerp(2.3,2.2,u), lerp(6.4,5,u)), fov:58}],
    [24.6,{on:() => V3(2.6,1.2,2), at:(X, t, u) => V3(lerp(9.6,8.4,u), lerp(3,2.4,u), lerp(8.4,9.2,u)), fov:50}]],
  cues:[[2.9,X => { X.snd('well/swallow'); X.shake(.2); }],[7.6,X => X.snd('well/pulse', .8)],[9.4,X => X.snd('well/pulse', .8, 1.1)],[14.4,X => { X.snd('well/swallow', .9, .9); X.shake(.3); }],[19.8,X => X.snd('the_first/fade')],[22.2,X => X.snd('the_first/gone')],...[26,28,30,32].map(k => [k, X => X.snd('well/surface', .3, 1.4)])],
  caps:[[.6,'One glass bottle takes the whole well.'],[5.2,'It fills again in a day.'],[12,'They remember it, though.'],[16.4,'And if you keep on, one of them goes, and does not come back.'],[25,'A thin cloud hangs round every well. Wave the bottle through that, and nobody minds.'],[33,'']]});

// ---------- the way under ----------
const FAR = 600, SINK = 7.2, UP = 12.4;
film('fi-travel', ['well'], {...WELL, title:'From well to well', dur:22, still:15.4,
  set(X){ place(X, 'well', {keep:dry}); place(X, 'well', {at:[FAR,0,0], keep:dry}); { const n = X.s.children.length; air(X, {top:'#0a1c30', haze:'#2f6f86', y:-40, near:70, far:220}); X.blue = X.s.children.slice(n); } X.w = well(X); X.w2 = well(X, FAR); X.P = X.player('zuri'); X.F = [X.mob('the-first@elder'), X.mob('the-first@gatherer')]; X.G = [X.mob('the-first@wayfinder'), X.mob('the-first@mender'), X.mob('the-first@mourner')];
    X.tex = window.WK.btex(window.BLK.particles.glow[0]); // the other wells, as the figures of stars they show themselves by
    X.fig = [...Array(10)].map((_, i) => { const g = new TH.Group(); for (let k=0;k<6;k++){ const q = new TH.Sprite(new TH.SpriteMaterial({map:X.tex, color:['#dffcf6','#c9b4ff','#9ff5e6'][i%3], transparent:true, depthWrite:false, blending:TH.AdditiveBlending, fog:false})); q.position.set((hn(i,k,1)-.5)*9, (hn(i,k,2)-.5)*9, 0); q.scale.setScalar(k ? .8 + hn(i,k,3) : 3.2); g.add(q); } g.visible = false; X.s.add(g); g.o = V3(FAR/2 + (i%2 ? 1 : -1)*(8 + hn(i,1,3)*14), 300 + (hn(i,2,3)-.4)*18, -30 - i*24); return g; }); X.void = window.WK.dome(X.s, new TH.Color('#02040c'), new TH.Color('#0b2438')); X.void.visible = false; },
  upd(t, X){ const P = X.P, [e, g] = X.F, [y, m, o] = X.G, under = t > SINK && t < UP; let p;
    if (t < SINK){ p = walk(P, [[0,6,0,7],[2.6,1.4,0,2.4],[3.4,.2,0,.3],[9,.2,0,.3]], t, X, {look:t > 3.6 ? V3(-2,7,-8) : V3(0,.4,0), face:t > 3.2 ? V3(-2,0,-8) : null, ground:t < 2.7}); const d = seg(t,2.7,3.4); if (d) P.g.position.y = -.35*d - 2.4*ss(seg(t,5.2,SINK)); }
    else if (under){ P.g.position.set(FAR/2, 300, 0); P.g.rotation.set(1.35, Math.PI, 0); P.parts.right_arm.rotation.set(-2.9,0,.2 + Math.sin(t*2)*.06); P.parts.left_arm.rotation.set(-.2,0,-.35); P.parts.right_leg.rotation.set(.15 + Math.sin(t*3)*.12,0,0); P.parts.left_leg.rotation.set(-.05 - Math.sin(t*3)*.12,0,0); p = P.g.position; }
    else { P.g.rotation.x = 0; p = walk(P, [[UP,FAR+.2,0,.3],[14.6,FAR+.2,0,.3],[15.6,FAR+1.2,0,2.6],[18,FAR+2.4,0,4.6],[22,FAR+2.5,0,4.8]], t, X, {look:t > 15.6 ? V3(FAR-3,2.4,0) : V3(FAR+6,3,12), ground:t > 15.3, face:t > 18 ? V3(FAR-2,0,0) : t < 14.6 ? V3(FAR+4,0,9) : null}); if (t < 15.3) P.g.position.y = lerp(-2.6, -.35, ss(seg(t,UP,14))) + .35*seg(t,14.7,15.2); }
    X.focus = p; X.w(1, seg(t,4,5.2)*(1 - seg(t,7,7.2))); X.w2(1, seg(t,UP,UP+.6)*(1 - seg(t,14.6,16)), 'w2');
    e.at(V3(-3,0,-1.6), yaw(V3(-3,0,-1.6), V3(.4,0,1))); e.seq2([[0,'idle_elder_rest'],[2.6,'listen',1,1],[5,'nod']], t, .4); g.at(V3(3,0,-3), yaw(V3(3,0,-3), V3(0,0,0))); g.seq2([[0,'idle_gatherer_basket']], t);
    [[y,-3,1.4,'idle_wayfinder_lantern'],[m,-.6,-3.6,'idle_mender_lens'],[o,3.4,-1.8,'idle_mourner_vigil']].forEach(([A, x, z, c], i) => { const q = V3(FAR+x,0,z); A.at(q, yaw(q, p)); A.seq2([[0,c],[UP+.6,'consider'],[15,'listen',1,1],[17+i*.3,'bow'],[20,c]], t, .4); });
    const w = t - SINK; X.blue.forEach(m => { m.visible = !under; }); X.void.visible = under; X.fig.forEach((f, i) => { f.visible = under; const z = f.o.z + w*46; f.position.set(f.o.x, f.o.y, z > 16 ? z - 240 : z); });
    if (under) X.pour('st', 260, n => { for (let i=0;i<n;i++) X.emit('end_rod', V3(FAR/2 + (Math.random()-.5)*26, 300 + (Math.random()-.5)*16, -46), {n:1, r:0, v:[0,0,46], sp:0, size:.24, life:1.5, drag:0, col:Math.random() < .3 ? '#b9a4ff' : '#9ff5e6'}); }); },
  shots:[[0,{on:() => V3(.4,1,.8), at:(X, t, u) => V3(lerp(8,6,u), lerp(3.6,2.8,u), lerp(9.6,7.6,u)), fov:50}],
    [3.6,{on:() => V3(.1,1.1,0), at:(X, t, u) => V3(lerp(-3,-2.2,u), lerp(1.7,2.2,u), lerp(5.4,4.4,u)), fov:52}],
    [SINK,{on:() => V3(FAR/2,300.2,-4), at:(X, t, u) => V3(FAR/2 + lerp(3.2,-2.4,u), 300 + lerp(1.8,1,u), lerp(5.6,4.8,u)), fov:70}],
    [UP,{on:() => V3(FAR,1,.6), at:(X, t, u) => V3(FAR + lerp(6.4,7.4,u), lerp(2.2,3.2,u), lerp(7,9.6,u)), fov:50}]],
  cues:[[2.9,X => X.snd('well/surface')],[5.2,X => X.snd('well/swallow')],[SINK,X => { X.snd('lattice/rush'); X.flash(V3(FAR/2,300,0), '#a8fff2', 1.4, .8); }],[UP,X => { X.snd('well/surface'); X.emit('end_rod', V3(FAR,.2,0), {n:40, r:1, flat:true, v:[0,3,0], sp:.6, size:.15, life:1.3, col:'#a8fff2'}); X.flash(V3(FAR,.8,0), '#8ff0e6', 1.8, .8); }],[17,X => X.snd('the_first/ambient', .7)]],
  caps:[[.6,'A well is a road too. Step in.'],[3.8,'Look the way you want to go, and stand still.'],[SINK+.2,'Every light is another well.'],[UP+.6,'You come up where they have never seen you before.'],[18,'']]});

// ---------- gates ----------
// a placed half: how far it is cracked (0 to 3, -1 when it isn't there) and how brightly the stars in its windows show
const CRACK = ['rift_gate#relay1','rift_gate#relay2','rift_gate#relay3','rift_gate#relay4'];
const half = (X, x, y, z) => { const g = new TH.Group(); X.s.add(g); const b = CRACK.map(n => { const m = window.TR.blk(g, n, x, y - .5, z); m.traverse(q => { q.castShadow = true; }); return m; }), w = [[.506,0,0,'x'],[-.506,0,0,'x'],[0,0,.506,'z'],[0,0,-.506,'z'],[0,.506,0,'up']].map(([a, c, d, f]) => T.stars(X, V3(x + a, y - .5 + c, z + d), .375, .375, f)), l = X.lamp(V3(x, y + .9, z), '#b98cff', 0, 7), at = V3(x, y - .5, z);
  const f = (stage, lit=1) => { b.forEach((m, i) => { m.visible = i === stage; }); w.forEach(m => m.k(stage < 0 ? 0 : lit)); l.intensity = stage < 0 ? 0 : .4*lit; if (stage >= 0 && lit > .3) X.pour('g' + x, 8, n => X.emit('portal', at, {n, r:.7, v:[0,-.1,0], sp:.3, size:.12, life:1.3, col:'#c39bff'})); }; f.at = at; f.l = l; return f; };
const put = (X, g) => { X.snd('rift/place'); X.flash(g.at, '#c9a4ff', 1.4, .5); X.emit('portal', g.at, {n:26, r:.5, sp:1.6, size:.15, life:.8, col:'#d3b4ff'}); }, mine = (X, g) => { X.bits('obsidian', g.at, 16, {sp:2.4, up:2}); X.emit('portal', g.at, {n:16, r:.4, sp:1.4, size:.14, life:.7, col:'#d3b4ff'}); }, cross = (X, p) => { X.snd('rift/travel'); X.emit('portal', p, {n:60, r:.4, v:[0,.6,0], sp:1.8, size:.16, life:.9, col:'#d3b4ff'}); X.flash(p, '#c9a4ff', 1.8, .5); };
const SHELF = 700, both = X => { place(X, 'relay'); place(X, 'shelf', {at:[SHELF,0,0], keep:(x, y) => y > -24}); const n = X.s.children.length; air(X, {top:'#0c2036', haze:'#3f6e86', y:-40, near:80, far:240}); X.skyA = X.s.children.slice(n); const m = X.s.children.length; air(X, {top:'#0a2a3c', haze:'#2f8c96', y:-40, near:80, far:240}); X.skyB = X.s.children.slice(m); };
const side = (X, b) => { X.skyA.forEach(m => { m.visible = !b; }); X.skyB.forEach(m => { m.visible = !!b; }); mood(X, b ? 'shelf' : 'grove', b ? {top:'#0a2a3c', haze:'#2f8c96', fog:[50,170], key:.34, keyCol:'#eaf6ff', amb:.36, ambCol:'#c8ecf4', rim:.7} : {top:'#0c2036', haze:'#3f6e86', fog:[36,120], key:.42, keyCol:'#fff0e2', amb:.42, ambCol:'#dfe4ff', rim:.65}); };
const A = [3,2,10], B = [SHELF-20,-2,-14];

film('nt-gate', ['relay','shelf'], {...GROVE, title:'A pair of Rift Gates', dur:39, still:16,
  set(X){ both(X); X.P = X.player('ari'); X.gi = carry(X, X.P, CRACK[0]); X.pe = X.P.hold('pearl', .03); X.pk = X.P.hold('pickaxe', .05); X.fl = thing(X, 'pearl', .03); X.a = half(X, ...A); X.b = half(X, ...B); X.c = half(X, A[0]-2, A[1], A[2]+1); X.d = half(X, A[0]+2, A[1], A[2]+1.0001); },
  upd(t, X){ const P = X.P, far = t > 5.6 && t < 17.6, a = V3(...A), b = V3(...B); side(X, far); let p;
    if (t < 5.6) p = walk(P, [[0,9.6,1,13],[2.6,4.6,1,11.8],[5.6,4.6,1,11.8]], t, X, {look:X.a.at, face:t > 2.6 ? X.a.at : null});
    else if (far) p = walk(P, [[5.6,SHELF-28.6,-4,-6.4],[9.6,SHELF-18.4,-3,-12],[17.6,SHELF-18.4,-3,-12]], t, X, {look:t < 8 ? V3(SHELF-6,3,-8) : X.b.at, face:t > 9.4 ? X.b.at : null});
    else p = walk(P, [[17.6,3.2,1,11.4],[19.4,4.6,1,13],[21,4.6,1,13.2],[39,4.7,1,13.2]], t, X, {look:t < 20.4 ? V3(-1,3,-1) : t < 26 ? X.a.at : t < 30 ? X.c.at : X.d.at, face:t > 20.4 ? (t < 26 ? X.a.at : t < 30 ? X.c.at : X.d.at) : null});
    X.focus = p; P.g.visible = !(t > 16.1 && t < 17.6);
    const lit = t > 11 ? 1 : 0, m = t < 24.6 ? 0 : t < 28.6 ? 1 : 2; X.a(t > 3.4 && t < 22.4 ? 0 : -1, lit); X.b(t > 10.4 && t < 17.7 ? 0 : -1, lit); X.c(t > 24.6 && t < 27 ? 1 : -1); X.d(t > 28.8 && t < 31 ? 2 : t > 32.4 && t < 36 ? 3 : -1);
    reach(P, seg(t,2.9,3.3) - seg(t,3.6,4.2) + seg(t,9.9,10.3) - seg(t,10.7,11.2) + seg(t,24.2,24.5) - seg(t,24.8,25.2) + seg(t,28.4,28.7) - seg(t,29,29.4) + seg(t,32,32.3) - seg(t,32.6,33), 1.1); if (t > 13.8 && t < 15){ reach(P, seg(t,13.8,14.4) - seg(t,14.7,15), lerp(2.5,1.1,seg(t,14.5,14.8))); }
    for (const k of [21.6,22.1,26.2,26.7,30.2,30.7,35.2,35.7]) if (t > k && t < k + .45) P.swing(t - k, 1);
    X.gi.visible = t < 3.4 || t > 6 && t < 10.4 || t > 22.6 && t < 24.6 || t > 27.1 && t < 28.8 || t > 31.1 && t < 32.4; X.pe.visible = t > 12.6 && t < 14.7; X.pk.visible = t > 21 && t < 22.6 || t > 25.4 && t < 27 || t > 29.6 && t < 31.1 || t > 34.4;
    const u = seg(t,14.7,15.5); X.fl.visible = u > 0 && u < 1; X.fl.position.copy(V3(SHELF-18.6,-1.4,-12.5)).lerp(X.b.at, u); X.fl.position.y += Math.sin(u*3.14)*.5; X.fl.rotation.y = t*9; if (X.fl.visible) X.pour('tr', 40, n => X.emit('portal', X.fl.position, {n, r:.1, sp:.2, size:.12, life:.6, col:'#8fffe0'})); },
  shots:[[0,{on:() => V3(3.4,1.9,10.4), at:(X, t, u) => V3(lerp(-1.6,-.6,u), lerp(3.4,2.9,u), lerp(15.6,14.6,u)), fov:54}],
    [5.6,{on:() => V3(SHELF-15,1,-10), at:(X, t, u) => V3(SHELF + lerp(-37,-31,u), lerp(3.4,.4,u), lerp(-3,-7,u)), fov:56}],
    [9.6,{on:() => V3(SHELF-19.4,-2.1,-13), at:(X, t, u) => V3(SHELF + lerp(-24.6,-24,u), lerp(-.6,-1,u), lerp(-9.6,-10,u)), fov:52}],
    [17.6,{on:() => V3(3,1.9,10.6), at:(X, t, u) => V3(lerp(-1.8,-1.4,u), lerp(3,2.8,u), lerp(15.4,15.8,u)), fov:54}],
    [21,{on:() => V3(3.2,1.8,11.6), at:(X, t, u) => V3(lerp(-1,-.4,u), lerp(3.6,3.3,u), lerp(16.4,15.8,u)), fov:52}],
    [28.6,{on:() => V3(4.9,1.7,11.2), at:(X, t, u) => V3(lerp(6.4,6.2,u), lerp(2.6,2.4,u), lerp(14.8,14.2,u)), fov:50}]],
  cues:[[3.4,X => put(X, X.a)],[10.4,X => put(X, X.b)],[11,X => { X.snd('rift/wake'); X.flash(X.b.at, '#c9a4ff', 2, .8); }],[14.7,X => X.snd('player/swing')],[16.1,X => cross(X, V3(SHELF-18.4,-2,-12))],[17.65,X => { X.snd('rift/arrive'); cross(X, V3(3.2,2.4,11.4)); }],...[[22.4,'a'],[27,'c'],[31,'d']].map(([k, n]) => [k, X => mine(X, X[n])]),...[[24.6,'c'],[28.8,'d'],[32.4,'d']].map(([k, n]) => [k, X => { put(X, X[n]); X.snd('rift/crack', .8); }]),[36,X => { X.snd('rift/crack'); X.snd('rift/sever', .7); mine(X, X.d); X.shake(.4); }]],
  caps:[[.6,'Set down the Anchor where you live.'],[6,'Carry its Tether as far as you like.'],[9.8,'They find each other, wherever that is.'],[13,'Then a pearl, into either one.'],[17.9,'Two islands, one step.'],[21.2,'You can move them. But each move leaves a crack.'],[28.8,'After six of those'],[34.6,'it breaks.']]});

// ---------- the altar that mends ----------
film('nt-mend', ['relay'], {...GROVE, title:'Mending a gate', dur:27, still:12.6, biome:'chorus_grove', fog:[20,60], haze:'#8fb0d8',
  set(X){ const bare = (x, z) => Math.hypot(x, z) < 7; window.TR.meadow(X, 0, {seed:11, flat:11, bare, sky:'#3f6fb0', haze:'#b9c4d8', keyCol:'#fff0d4', key:1.05, fill:.5, trees:[[-10,-7,5],[8,-11,6],[13,1,5],[-13,6,5]]});
    const N = [[1,0],[0,1],[-1,0],[0,-1],[1,1],[-1,1],[-1,-1],[2,0],[0,2],[1,-1],[2,1],[-2,0]]; for (let x=-3;x<=3;x++) for (let z=-3;z<=3;z++) if (Math.hypot(x, z) < 3.4) X.put(x, 0, z, hn(x, z, 4) < .5 ? 'stone' : 'polished_void_slate'); X.put(0, 1, 0, 'xp_altar'); for (const [x, z] of [[-3,-3],[3,-3]]) for (let y=1;y<4 - (x > 0);y++) X.put(x, y, z, y === 1 ? 'polished_void_slate' : 'purpur_pillar');
    X.cells = N.slice(0,11).map(([x, z], i) => { const ring = [[2,0],[2,1],[1,2],[0,2],[-1,2],[-2,1],[-2,0],[-2,-1],[-1,-2],[0,-2],[1,-2]][i]; X.jail = 0; return swap(X, ring[0], .02, ring[1], 'seeped_sculk', 'deepslate'); });
    X.P = X.player('ari'); X.bt = X.P.hold('first-liquid', .04); X.gi = carry(X, X.P, CRACK[3]); X.gj = carry(X, X.P, CRACK[0]); X.g = window.TR.blk(X.s, CRACK[3], 0, 1.7, 0); X.g0 = window.TR.blk(X.s, CRACK[0], 0, 1.7, 0); X.gl = X.lamp(V3(0,2.2,0), '#7ff0e0', 0, 8); X.up = X.shaft(V3(0,1.4,0), V3(0,5,0), .7, '#8ff0e6', 0); },
  upd(t, X){ X.day(); const P = X.P; X.focus = walk(P, [[0,5.6,0,6.4],[2.4,1.8,0,3.6],[8.4,1.8,0,3.6],[9.6,1.1,0,2.5],[22,1.1,0,2.5],[24,3.4,0,5.4],[27,5.6,0,8]], t, X, {look:t < 8 ? V3(1,0,1.6) : t < 22 ? V3(0,1.6,0) : null, face:t > 2.2 && t < 22 ? V3(0,0,0) : null});
    reach(P, seg(t,3,3.5) - seg(t,4.6,5.2), 1.2); reach(P, seg(t,9.8,10.3) - seg(t,10.8,11.3) + seg(t,20.4,20.8) - seg(t,21.4,21.9), 1.3); X.bt.visible = t > .3 && t < 5.4; X.gi.visible = t > 6.6 && t < 10.5; X.gj.visible = t > 21;
    X.cells.forEach((c, i) => { const grow = 4 + i*.32, burn = 11.6 + i*.95; c(t > burn && i < 8); c.m[0].visible = t > grow && !(i < 8 && t > burn); c.m[1].visible = i < 8 && t > burn; if (i < 8 && t > burn - .1 && t < burn + .9){ const q = V3(c.m[0].position.x, 0, c.m[0].position.z), w = seg(t, burn, burn + .8); const [x, z] = [[2,0],[2,1],[1,2],[0,2],[-1,2],[-2,1],[-2,0],[-2,-1]][i]; X.pour('s' + i, 34, n => X.emit('sculk_soul', V3(lerp(x,0,w), .3 + w*1.4 + Math.sin(w*3.1)*.7, lerp(z,0,w)), {n, r:.12, sp:.3, size:.24, life:.6, col:'#9ff5e6'})); } });
    const on = t > 10.5 && t < 21, whole = t > 19.6; const y = 1.7 + (on ? .12 + Math.sin(t*1.8)*.05 : 0); X.g.visible = on && !whole; X.g0.visible = on && whole; for (const m of [X.g, X.g0]){ m.scale.setScalar(.55); m.position.set(0, y + (t < 11 ? .5*(1 - seg(t,10.5,11)) : 0) - .1, 0); m.rotation.y = t*.8; }
    const k = seg(t,11.4,12)*(1 - seg(t,20,21)); X.gl.intensity = .8*k; X.up.set(V3(0,1.4,0), V3(0,5,0), .22*k); if (t > 3.6 && t < 5) X.pour('wt', 40, n => X.emit('splash', V3(1.4,.9,2.6), {n, r:.1, v:[0,-1,0], sp:.5, g:6, size:.14, life:.5, col:'#8ff0e6'})); },
  shots:[[0,{on:() => V3(.4,1,.4), at:(X, t, u) => V3(lerp(-7,-5,u), lerp(4.4,3.4,u), lerp(9,7.4,u)), fov:50}],
    [3.4,{on:() => V3(.2,.4,.8), at:(X, t, u) => V3(lerp(-3,-3.8,u), lerp(2.7,3.4,u), lerp(5.6,5,u)), fov:52}],
    [9.2,{on:() => V3(.2,1.3,.4), at:(X, t, u) => V3(lerp(5,4.2,u), lerp(2.7,2.4,u), lerp(3,2.2,u)), fov:50}],
    [14.6,{on:() => V3(0,1.3,0), at:(X, t, u) => V3(lerp(-3.4,3.2,u), lerp(3.2,2.4,u), lerp(4.8,5,u)), fov:46}],
    [21,{on:X => V3(2,1.4,2.6), at:(X, t, u) => V3(lerp(-3.2,-4.4,u), lerp(2.2,3.4,u), lerp(6.6,8,u)), fov:50}]],
  cues:[[3.8,X => X.snd('first_liquid/spill', .8)],[4.1,X => X.snd('well_sculk/step', .6)],[5.4,X => X.snd('well_sculk/step', .5, 1.1)],[6.8,X => X.snd('well_sculk/step', .5, .9)],[10.6,X => X.snd('threshold_frame/eye', .7)],...[...Array(8)].map((_, i) => [11.7 + i*.95, X => X.snd('well_sculk/break', .5, .9 + i*.06)]),[19.6,X => { X.snd('altar/bind'); X.snd('rift/wake', .8); X.flash(V3(0,2.1,0), '#c9a4ff', 2, .8); X.emit('end_rod', V3(0,2,0), {n:30, r:.3, sp:1.6, size:.14, life:1, col:'#d9c4ff'}); }]],
  caps:[[.6,'Somewhere in the Overworld, or wherever you build it, stands an XP Altar.'],[3.6,'It burns sculk. A bottle of First Liquid grows enough of that.'],[9.6,'Lay the worn gate on it.'],[12.4,'Eight blocks of sculk, and every crack closes.'],[19.8,'As good as new.'],[23.4,'']]});

// ---------- tuned to another world ----------
const HOME = 400, G2 = [HOME+3,1,3];
film('nt-tune', ['relay'], {...GROVE, title:'Tuning a pair', dur:31, still:7.4,
  set(X){ place(X, 'relay'); const n = X.s.children.length; air(X, {top:'#0c2036', haze:'#3f6e86', y:-40, near:80, far:240}); cottage(X, HOME); X.P = X.player('makena'); X.fk = X.P.hold('tuning-fork', .05); X.dm = X.P.hold('diamond', .04, 1); X.gi = carry(X, X.P, CRACK[0]); X.pe = X.P.hold('pearl', .03); X.fl = thing(X, 'pearl', .03); X.a = half(X, ...A); X.b = half(X, ...G2); X.home = X.lamp(V3(HOME,3,-2.4), '#ffd9a0', .7, 9); X.hum = X.lamp(V3(A[0],2.4,A[2]+.8), '#7ff0c8', 0, 7); X.C = X.mob('fox', {s:1}); },
  upd(t, X){ const P = X.P, day = t > 12.6, a = X.a.at, b = X.b.at; let p; if (day) X.day(); if (t < 12.6) mood(X, 'grove0', {top:'#0c2036', haze:'#3f6e86', fog:[36,120], key:.42, keyCol:'#fff0e2', amb:.42, ambCol:'#dfe4ff', rim:.65});
    if (t < 12.6) p = walk(P, [[0,8.6,1,13.6],[2.6,4.4,1,11.7],[12.6,4.4,1,11.7]], t, X, {look:a, face:t > 2.4 ? a : null});
    else p = walk(P, [[12.6,HOME+7,0,9],[15.6,HOME+4.4,0,5],[31,HOME+4.4,0,5]], t, X, {look:b, face:t > 15.4 ? b : null});
    X.focus = p; X.a(0, t > 6 ? 1 : .55); X.b(t > 16.4 ? 0 : -1);
    X.fk.visible = t < 9.4; X.dm.visible = t < 5.7; X.gi.visible = day && t < 16.4; X.pe.visible = t > 18 && t < 20.2; if (t > 3 && t < 5.6) reach(P, 0); { const l = P.parts.left_arm.rotation, k = seg(t,3,3.6) - seg(t,5.8,6.4); l.x = lerp(l.x, -1.1, k); }
    for (const k of [5.2,7.3]) if (t > k - .3 && t < k + .4) P.swing(t, k); reach(P, seg(t,15.9,16.3) - seg(t,16.6,17.2), 1.1); if (t > 19.3 && t < 20.6) reach(P, seg(t,19.3,19.9) - seg(t,20.2,20.6), lerp(2.5,1.1,seg(t,20,20.3)));
    const h = Math.max(0, 1 - Math.abs(t - 6.2)/1.6); X.hum.intensity = h*1.1; if (t > 5.4 && t < 8.6) X.pour('hm', 30, n => X.emit('note', a, {n:n*.25, r:.5, v:[0,.8,0], sp:.6, size:.26, life:1, add:false, col:'#7ff0c8'}));
    const u = seg(t,20.2,21); X.fl.visible = u > 0 && u < 1; X.fl.position.copy(V3(HOME+4.2,1.5,4.6)).lerp(b, u); X.fl.position.y += Math.sin(u*3.14)*.4; X.fl.rotation.y = t*9; P.g.visible = t < 21.4; X.C.g.visible = day; X.C.at(V3(HOME+.6,0,1.4), .8 + Math.sin(t*.7)*.3); X.C.seq2([[0,'idle']], t); },
  shots:[[0,{on:() => V3(3.4,1.9,10.6), at:(X, t, u) => V3(lerp(-1.4,-.2,u), lerp(3.4,2.8,u), lerp(16,14.8,u)), fov:52}],
    [4.2,{on:() => V3(3.3,1.9,10.5), at:(X, t, u) => V3(lerp(.4,1,u), lerp(2.9,2.6,u), lerp(13.4,13.2,u)), fov:50}],
    [12.6,{on:() => V3(HOME+2.4,1.2,2.4), at:(X, t, u) => V3(HOME + lerp(-4.4,-3.4,u), lerp(3.4,2.8,u), lerp(12,10.4,u)), fov:52}],
    [18,{on:() => V3(HOME+3.4,1,3.4), at:(X, t, u) => V3(HOME + lerp(-.8,0,u), lerp(2.2,1.9,u), lerp(7.2,6.8,u)), fov:50}],
    [23.4,{on:() => V3(HOME+1.6,1.4,.6), at:(X, t, u) => V3(HOME + lerp(-3,-7,u), lerp(2.4,4.6,u), lerp(9,14,u)), fov:50}]],
  cues:[[5.3,X => { X.snd('rift/tune'); X.flash(X.a.at, '#7ff0c8', 2, .8); X.shake(.15); }],[7.4,X => X.snd('rift/tune', .4, 1.2)],[16.4,X => put(X, X.b)],[17,X => { X.snd('rift/wake', .8); }],[20.2,X => X.snd('player/swing')],[21.4,X => cross(X, V3(HOME+4.4,1,5))]],
  caps:[[.6,'Out of the workshop a pair only joins two places in the End.'],[4,'Hold a diamond, and strike it with a Tuning Fork.'],[8,'Now one half may stand in the Overworld.'],[13,'By your own front door, say.'],[18.2,'A pearl,'],[21.5,'and that was the way to work.']]});

// ---------- with company ----------
film('nt-leash', ['relay','shelf'], {...GROVE, title:'Through the gate, with company', dur:26, still:14.4,
  set(X){ both(X); X.P = X.player('sunny'); X.pe = X.P.hold('pearl', .03); X.fl = thing(X, 'pearl', .03); X.a = half(X, ...A); X.b = half(X, ...B); X.M = [X.mob('fox'), X.mob('armadillo'), X.mob('cat', {s:.72})]; X.L = [0,1,2].map(() => { const m = X.beam('#5c4a38', .034); m.material.blending = TH.NormalBlending; return m; }); X.co = thing(X, 'pearl', .02); X.cp = thing(X, 'pearl', .02); },
  upd(t, X){ const P = X.P, far = t > 11.6 && t < 21, a = X.a.at, S = SHELF; side(X, far); X.a(0); X.b(0); let p, K;
    if (t < 11.6) p = walk(P, [[0,11.4,1,14.6],[4.4,4.7,1,12],[11.6,4.7,1,12]], t, X, {look:t < 4.4 ? null : a, face:t > 4.2 ? a : null});
    else if (far) p = walk(P, [[11.6,S-18.6,-3,-12.4],[13,S-18.6,-3,-12.4],[17,S-23.4,-3,-8.4],[21,S-26,-4,-6]], t, X, {look:t < 13.4 ? V3(S-24,0,-6) : null, face:t < 13 ? V3(S-24,0,-6) : null}); else p = P.g.position;
    X.focus = far || t < 11.6 ? p : X.M[2].g.position; P.g.visible = t < 10.2 || far;
    // each keeps its own place behind the hand that holds it; the third is left, a pearl short
    const own = [[1.7,1.1],[2.7,-.4],[2.3,2.2]]; X.M.forEach((m, i) => { const left = i === 2; m.g.visible = left ? !far : t < 10.5 + i*.45 || far && t > 12 + i*.45; let q, y; if (far){ const k = i ? .9 : .5, n = glide([[11.6,S-18.6,-3,-12.4],[13,S-18.6,-3,-12.4],[17,S-23.4,-3,-8.4],[21,S-26,-4,-6]], Math.max(11.6, t - k*1.3)); q = V3(n.x + (i ? 1.5 : .4), 0, n.z - (i ? .1 : 1.4)); } else { const n = glide([[0,11.4,1,14.6],[4.4,4.7,1,12],[11.6,4.7,1,12]], Math.max(0, Math.min(t, 11) - .5 - i*.2)); q = V3(n.x + own[i][0], 0, n.z + own[i][1]); if (left && t > 21) q.lerp(V3(4.4,0,11.9), seg(t,22,24)); }
      q.y = window.KIT.ground(X, q.x, q.z, far ? 0 : 3); const o = m.was || q, v = Math.hypot(q.x-o.x, q.z-o.z); if (X.dt > 0) m.spd = lerp(m.spd || 0, v/X.dt, .2); m.was = q.clone(); const want = (m.spd || 0) > .3 && v > .001 ? Math.atan2(q.x-o.x, q.z-o.z) : left && t > 10.4 ? Math.atan2(a.x-q.x, a.z-q.z) : m.y0 ?? -2.4; m.y0 = (m.y0 ?? want) + Math.atan2(Math.sin(want-(m.y0 ?? want)), Math.cos(want-(m.y0 ?? want)))*(X.dt > 0 ? .15 : 1); m.at(q, m.y0); m.seq2([[0, (m.spd || 0) > .3 ? 'walk' : 'idle']], t);
      const on = P.g.visible && m.g.visible && !(left && t > 10.2); X.L[i].visible = on; if (on){ P.g.updateMatrixWorld(true); const h = P.parts.left_arm.localToWorld(V3(0,-.6,0)); X.L[i].set(h, q.clone().add(V3(0,.42,0)), 1); } });
    X.pe.visible = t > 5.4 && t < 9; if (t > 7.8 && t < 9.4) reach(P, seg(t,7.8,8.5) - seg(t,9,9.4), lerp(2.5,1.1,seg(t,8.7,9)));
    const u = seg(t,9,9.8); X.fl.visible = u > 0 && u < 1; X.fl.position.copy(V3(4.5,2.6,11.6)).lerp(a, u); X.fl.position.y += Math.sin(u*3.14)*.4; [X.co, X.cp].forEach((m, i) => { const w = seg(t, 10.3 + i*.45, 10.75 + i*.45); m.visible = w > 0 && w < 1; m.position.copy(V3(4.7,2.2,12)).lerp(a, w); m.rotation.y = t*9; }); X.co.visible = X.co.visible && t < 11.6; },
  shots:[[0,{on:X => X.P.g.position.clone().add(V3(.9,.9,.6)), at:(X, t, u) => V3(lerp(1.4,0,u), lerp(3.4,3,u), lerp(17,15.6,u)), fov:52}],
    [5.2,{on:() => V3(4.4,1.9,11.4), at:(X, t, u) => V3(lerp(-.2,.4,u), lerp(3,2.7,u), lerp(14.6,14.2,u)), fov:54}],
    [11.6,{on:X => X.P.g.position.clone().add(V3(.6,.7,-.3)), at:(X, t, u) => V3(SHELF + lerp(-27,-31,u), lerp(-.8,.4,u), lerp(-8,-3,u)), fov:52}],
    [21,{on:X => X.M[2].g.position.clone().add(V3(-.6,.5,-.4)), at:(X, t, u) => V3(lerp(1,1.8,u), lerp(2.6,2.2,u), lerp(14.4,14,u)), fov:46}]],
  cues:[[9,X => X.snd('player/swing')],[10.2,X => cross(X, V3(4.7,2,12))],[10.5,X => cross(X, V3(6.3,1.5,13))],[10.95,X => cross(X, V3(7.3,1.5,11.7))],[11.65,X => { X.snd('rift/arrive'); cross(X, V3(SHELF-18.6,-2,-12.4)); }],[12,X => cross(X, V3(SHELF-18.2,-2.6,-13.8))],[12.45,X => cross(X, V3(SHELF-17.1,-2.6,-12.5))],[21.2,X => X.emit('poof', V3(6.9,1.4,14), {n:6, r:.2, sp:.4, size:.3, life:.7, add:false, col:'#d9d2c2'})]],
  caps:[[.6,'Whatever is on your lead comes along.'],[5.6,'One pearl for you, and one for each of them.'],[12,'So count your pearls first.'],[17,''],[21.4,'He did not.']]});

// ---------- through First-sight ----------
film('nt-sight', ['relay'], {...GROVE, title:'Through First-sight', dur:27, still:15,
  set(X){ place(X, 'relay'); const n = X.s.children.length; air(X, {top:'#0c2036', haze:'#3f6e86', y:-40, near:80, far:240}); X.plain = X.s.children.slice(n); X.dome = window.WK.dome(X.s, new TH.Color('#1c0a4a'), new TH.Color('#5a2ea6')); X.P = X.player('zuri'); X.sg = X.P.spyglass(); X.tk = X.P.hold('nw-trinket', .04, 1); X.F = X.mob('the-first@wayfinder'); X.a = half(X, ...A); X.b = half(X, 13, 2, -9); X.d = half(X, -7, 1, 3); },
  upd(t, X){ const P = X.P, eye = t > 11.4 && t < 23.4, F = V3(2.4,1,8.4); X.plain.forEach(m => { m.visible = !eye; }); X.dome.visible = eye; mood(X, eye ? 'violet' : 'plain', eye ? {top:'#1c0a4a', haze:'#5a2ea6', fog:[40,150], key:.5, keyCol:'#a06cff', amb:.62, ambCol:'#9a6cff', rim:1} : {top:'#0c2036', haze:'#3f6e86', fog:[36,120], key:.42, keyCol:'#fff0e2', amb:.42, ambCol:'#dfe4ff', rim:.65});
    X.focus = walk(P, [[0,9,1,14.4],[2.6,4.6,1,11.4],[8.6,4.6,1,11.4],[10,5.4,1,13],[27,5.4,1,13]], t, X, {look:t < 8.6 ? F.clone().add(V3(0,2.4,0)) : t < 11.4 ? V3(13,2,-9) : t < 23.4 ? V3(13,2,-9) : V3(A[0],2,A[2]), face:t > 2.6 && t < 8.6 ? F : t > 10 ? V3(13,0,-9) : null});
    X.a(t > 9 ? 0 : -1); X.b(0); X.d(0); X.F.g.visible = !eye; X.F.at(F, yaw(F, P.g.position)); X.F.seq2([[0,'idle_wayfinder_lantern'],[3,'consider'],[5,'offering'],[8.6,'nod'],[10,'idle_wayfinder_lantern']], t, .4);
    X.tk.visible = t < 4.6; { const l = P.parts.left_arm.rotation, k = seg(t,3,3.6) - seg(t,4.8,5.4); l.x = lerp(l.x, -1.3, k); } reach(P, seg(t,3,3.6) - seg(t,7.4,8), 1.1); const up = seg(t,10.4,11.1)*(1 - seg(t,23.6,24.2)); X.sg.up(up); P.g.visible = !eye;
    if (t > 5.2 && t < 7.4) X.pour('en', 34, n => X.emit('enchant', P.g.position.clone().add(V3(-.6,1.5,-.8)), {n, r:.5, v:[0,.4,0], sp:.6, size:.2, life:.8, col:'#c9a4ff'}));
    // what the glass shows: light running out from each gate toward its other half, twelve blocks a second
    if (eye){ const run = (k, a, d, L, col) => X.pour(k, 260, n => { for (let i=0;i<n;i++){ const at = (t*12 + Math.floor(Math.random()*L/2.4)*2.4) % L; X.emit('end_rod', a.clone().addScaledVector(d, at), {n:1, r:.05, v:[d.x*12,d.y*12,d.z*12], sp:.05, size:.42, life:.3, drag:0, col}); } }); const dir = X.b.at.clone().sub(X.a.at), L = dir.length(); dir.normalize(); run('r1', X.a.at, dir, L, '#e6c9ff'); run('r2', X.d.at, V3(0,1,0), 34, '#8ff6ff'); for (const g of [X.a, X.b, X.d]) X.pour('gl' + g.at.x, 16, n => X.emit('end_rod', g.at, {n, r:.6, shell:true, sp:.1, size:.24, life:.6, col:'#f0dcff'})); } },
  shots:[[0,{on:() => V3(3.2,2.3,9.6), at:(X, t, u) => V3(lerp(9.6,8.6,u), lerp(3.4,3,u), lerp(16,15,u)), fov:50}],
    [4.6,{on:() => V3(3.4,2.6,9.8), at:(X, t, u) => V3(lerp(7,6.6,u), lerp(3,2.8,u), lerp(12.8,12.4,u)), fov:50}],
    [8.8,{on:() => V3(5.2,2.6,12.6), at:(X, t, u) => V3(lerp(8.2,7.6,u), lerp(3,2.9,u), lerp(10.4,10,u)), fov:46}],
    [11.4,{on:(X, t) => glide([[11.4,3.6,2.6,9],[14.4,8,3,1],[17.4,10.6,3.4,-5],[18.4,2,3.4,1],[19.6,-6,3.8,3.4],[23.4,-6,6.6,3.4]], t), at:() => V3(5.4,2.62,13), fov:44, fov2:38}],
    [23.4,{on:() => V3(5,2.4,12.4), at:(X, t, u) => V3(lerp(1.6,.4,u), lerp(2.8,3.4,u), lerp(16,18,u)), fov:50}]],
  cues:[[5,X => X.snd('the_first/answer', .8)],[7.2,X => { X.snd('threshold_frame/light', .6); X.flash(V3(4,2.4,10.8), '#c9a4ff', 1.6, .6); }],[11.4,X => X.snd('lattice/cold', .7)],[23.4,X => X.snd('lattice/let_go', .6)]],
  caps:[[.6,'The First give this to a spyglass, and nobody else can.'],[3,'A First Trinket in one hand, the glass in the other.'],[8.8,'Now raise it.'],[11.8,'Light runs from every gate to its other half.'],[18.6,'Straight up means the other half is in another world.'],[23.8,'']]});
}
